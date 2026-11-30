/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Real-Time 200Hz Play-Safe Sensor Fusion Hub & Thermal Guard
 */
package tech.ttox.c0nx0le.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tech.ttox.c0nx0le.model.LiveSensorReadings
import tech.ttox.c0nx0le.model.ThermalGuardState
import kotlin.math.abs

class SensorFusionHub(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onRearTapPaddle: (paddleId: Int) -> Unit,
    private val onBaroSqueezeChanged: (active: Boolean) -> Unit,
    private val onMagTriggerChanged: (active: Boolean) -> Unit,
    private val onBreathSwitchChanged: (active: Boolean, level: Float) -> Unit,
    private val onShakeMacroTriggered: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    private val _readings = MutableStateFlow(LiveSensorReadings())
    val readings: StateFlow<LiveSensorReadings> = _readings.asStateFlow()

    @Volatile
    var latestReadings: LiveSensorReadings = LiveSensorReadings()
        private set

    private var sensorThread: HandlerThread? = null
    private var sensorHandler: Handler? = null
    @Volatile
    private var lastUiEmitMs: Long = 0L

    private val gyroFilterX = OneEuroFilter(minCutoff = 1.2f, beta = 0.04f)
    private val gyroFilterY = OneEuroFilter(minCutoff = 1.2f, beta = 0.04f)
    private val gyroFilterZ = OneEuroFilter(minCutoff = 1.2f, beta = 0.04f)

    val backTapDetector = GripSenseBackTapDetector()
    private val baroDetector = BaroTouchSqueezeDetector()
    private val magDetector = MagGetzTriggerDetector()
    private val breathClassifier = BreathSwitchClassifier()

    @Volatile private var biasX = 0f
    @Volatile private var biasY = 0f
    @Volatile private var biasZ = 0f
    @Volatile private var zeroPitchDeg = 0f
    @Volatile private var zeroRollDeg = 0f
    @Volatile private var zeroYawDeg = 0f
    @Volatile private var lastRawPitchDeg = 0f
    @Volatile private var lastRawRollDeg = 0f
    @Volatile private var lastRawYawDeg = 0f
    @Volatile private var calibratingGyro = false
    private var calSamples = 0
    private var calSumX = 0f
    private var calSumY = 0f
    private var calSumZ = 0f

    private var lastMagVec = floatArrayOf(0f, 0f, 0f)
    private var lastShakeMs = 0L
    private var isStarted = false

    private var enableRearTap = true
    private var enableShakeMacro = false
    private var enableBaroSqueeze = false
    private var enableMagTrigger = false

    private var audioJob: Job? = null
    private var thermalListenerRegistered = false

    private val thermalListener: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        PowerManager.OnThermalStatusChangedListener { status ->
            val mapped = HardwareProfiler.mapThermalStatus(status)
            _readings.update { it.copy(thermalGuardState = mapped) }
        }
    } else null

    fun configureTuning(
        oneEuroMinCutoff: Float,
        oneEuroBeta: Float,
        rearTap: Boolean,
        shakeMacro: Boolean,
        baroSqueeze: Boolean,
        magTrigger: Boolean
    ) {
        gyroFilterX.minCutoff = oneEuroMinCutoff
        gyroFilterY.minCutoff = oneEuroMinCutoff
        gyroFilterZ.minCutoff = oneEuroMinCutoff
        gyroFilterX.beta = oneEuroBeta
        gyroFilterY.beta = oneEuroBeta
        gyroFilterZ.beta = oneEuroBeta
        enableRearTap = rearTap
        enableShakeMacro = shakeMacro
        enableBaroSqueeze = baroSqueeze
        enableMagTrigger = magTrigger
    }

    fun start() {
        if (isStarted) return
        isStarted = true
        val sm = sensorManager ?: return

        val thread = HandlerThread("C0nX0leSensorThread", Process.THREAD_PRIORITY_DISPLAY).apply { start() }
        val handler = Handler(thread.looper)
        sensorThread = thread
        sensorHandler = handler

        // Play-safe 200 Hz (5000 us) on background HandlerThread — zero Main Thread starvation
        val playSafePeriodUs = 5_000
        val auxPeriodUs = 50_000

        sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
            sm.registerListener(this, it, playSafePeriodUs, handler)
        }
        sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)?.let {
            sm.registerListener(this, it, playSafePeriodUs, handler)
        }
        (sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER))?.let {
            sm.registerListener(this, it, playSafePeriodUs, handler)
        }
        sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
            sm.registerListener(this, it, auxPeriodUs, handler)
        }
        sm.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
            sm.registerListener(this, it, auxPeriodUs, handler)
        }
        sm.getDefaultSensor(Sensor.TYPE_PRESSURE)?.let {
            sm.registerListener(this, it, auxPeriodUs, handler)
        }
        sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
            sm.registerListener(this, it, auxPeriodUs, handler)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sm.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)?.let {
                sm.registerListener(this, it, auxPeriodUs, handler)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !thermalListenerRegistered) {
            try {
                (thermalListener as? PowerManager.OnThermalStatusChangedListener)?.let {
                    powerManager?.addThermalStatusListener(it)
                    thermalListenerRegistered = true
                }
            } catch (_: Throwable) {
                // Ignore if thermal listener unsupported on emulator
            }
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        sensorManager?.unregisterListener(this)
        sensorHandler = null
        sensorThread?.quitSafely()
        sensorThread = null
        stopBreathMonitor()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListenerRegistered) {
            try {
                (thermalListener as? PowerManager.OnThermalStatusChangedListener)?.let {
                    powerManager?.removeThermalStatusListener(it)
                }
            } catch (_: Throwable) {
            }
            thermalListenerRegistered = false
        }
    }

    private fun commitReading(nowMs: Long, forceUiEmit: Boolean = false, transform: (LiveSensorReadings) -> LiveSensorReadings) {
        val updated = transform(latestReadings)
        latestReadings = updated
        if (forceUiEmit || (nowMs - lastUiEmitMs) >= 33L) {
            lastUiEmitMs = nowMs
            _readings.value = updated
        }
    }

    fun beginGyroBiasCalibration() {
        calibratingGyro = true
        calSamples = 0
        calSumX = 0f
        calSumY = 0f
        calSumZ = 0f
        gyroFilterX.reset()
        gyroFilterY.reset()
        gyroFilterZ.reset()
        commitReading(SystemClock.elapsedRealtime(), forceUiEmit = true) {
            it.copy(
                gyroCalibrated = false,
                calibratingGyro = true,
                gyroCalibrationProgress = 0.05f
            )
        }
    }

    /**
     * Instantly captures the user's current comfortable holding posture as 0° neutral horizon
     * for tilt steering, attitude medallion, and motion telemetry.
     */
    fun recenterOrientation() {
        zeroPitchDeg = lastRawPitchDeg
        zeroRollDeg = lastRawRollDeg
        zeroYawDeg = lastRawYawDeg
        gyroFilterX.reset()
        gyroFilterY.reset()
        gyroFilterZ.reset()
        commitReading(SystemClock.elapsedRealtime(), forceUiEmit = true) {
            it.copy(
                pitchDeg = 0f,
                rollDeg = 0f,
                yawDeg = 0f,
                zeroPitchDeg = zeroPitchDeg,
                zeroRollDeg = zeroRollDeg,
                zeroYawDeg = zeroYawDeg,
                horizonZeroed = true
            )
        }
    }

    fun zeroMagBaseline() {
        magDetector.zeroBaseline(lastMagVec[0], lastMagVec[1], lastMagVec[2])
    }

    fun markBaroSealVerified() {
        baroDetector.reset()
        _readings.update { it.copy(baroSealVerified = true) }
    }

    fun startBreathMonitor() {
        if (audioJob?.isActive == true) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        audioJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16_000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)
            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            } catch (_: Throwable) {
                null
            } ?: return@launch

            val pcm = ShortArray(512)
            try {
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.startRecording()
                    while (isActive) {
                        val read = recorder.read(pcm, 0, pcm.size)
                        if (read > 0) {
                            val (active, rms) = breathClassifier.processPcmFrame(pcm, read)
                            _readings.update { it.copy(breathRmsNormalized = rms) }
                            onBreathSwitchChanged(active, rms)
                        }
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    recorder.stop()
                    recorder.release()
                } catch (_: Throwable) {
                }
                breathClassifier.reset()
            }
        }
    }

    fun stopBreathMonitor() {
        audioJob?.cancel()
        audioJob = null
        _readings.update { it.copy(breathRmsNormalized = 0f) }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val nowSec = event.timestamp / 1_000_000_000.0
        val nowMs = SystemClock.elapsedRealtime()

        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                val rawX = event.values[0]
                val rawY = event.values[1]
                val rawZ = event.values[2]
                if (calibratingGyro) {
                    calSumX += rawX
                    calSumY += rawY
                    calSumZ += rawZ
                    calSamples++
                    val targetSamples = 90
                    if (calSamples >= targetSamples) {
                        biasX = calSumX / calSamples
                        biasY = calSumY / calSamples
                        biasZ = calSumZ / calSamples
                        zeroPitchDeg = lastRawPitchDeg
                        zeroRollDeg = lastRawRollDeg
                        zeroYawDeg = lastRawYawDeg
                        calibratingGyro = false
                        commitReading(nowMs, forceUiEmit = true) {
                            it.copy(
                                gyroCalibrated = true,
                                calibratingGyro = false,
                                gyroCalibrationProgress = 1f,
                                pitchDeg = 0f,
                                rollDeg = 0f,
                                yawDeg = 0f,
                                zeroPitchDeg = zeroPitchDeg,
                                zeroRollDeg = zeroRollDeg,
                                zeroYawDeg = zeroYawDeg,
                                horizonZeroed = true
                            )
                        }
                    } else if (calSamples % 6 == 0) {
                        val progress = (calSamples.toFloat() / targetSamples).coerceIn(0f, 0.99f)
                        commitReading(nowMs, forceUiEmit = true) {
                            it.copy(calibratingGyro = true, gyroCalibrationProgress = progress)
                        }
                    }
                    return
                }
                val cx = rawX - biasX
                val cy = rawY - biasY
                val cz = rawZ - biasZ
                val fx = gyroFilterX.filter(cx, nowSec)
                val fy = gyroFilterY.filter(cy, nowSec)
                val fz = gyroFilterZ.filter(cz, nowSec)
                commitReading(nowMs) {
                    it.copy(
                        rawGyroX = cx,
                        rawGyroY = cy,
                        rawGyroZ = cz,
                        filteredGyroX = fx,
                        filteredGyroY = fy,
                        filteredGyroZ = fz
                    )
                }
            }

            Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                val (rawP, rawR, rawY) = TiltSteeringMath.computeQuaternionEulerDeg(event.values)
                lastRawPitchDeg = rawP
                lastRawRollDeg = rawR
                lastRawYawDeg = rawY
                val relP = TiltSteeringMath.wrapAngleDeg(rawP - zeroPitchDeg)
                val relR = TiltSteeringMath.wrapAngleDeg(rawR - zeroRollDeg)
                val relY = TiltSteeringMath.wrapAngleDeg(rawY - zeroYawDeg)
                commitReading(nowMs) {
                    it.copy(
                        pitchDeg = relP,
                        rollDeg = relR,
                        yawDeg = relY,
                        rawPitchDeg = rawP,
                        rawRollDeg = rawR,
                        rawYawDeg = rawY
                    )
                }
            }

            Sensor.TYPE_LINEAR_ACCELERATION, Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                if (enableRearTap) {
                    val paddle = backTapDetector.processLinearAccel(ax, ay, az, nowMs)
                    if (paddle > 0) {
                        commitReading(nowMs, forceUiEmit = true) { it.copy(rearTapCount = it.rearTapCount + 1) }
                        onRearTapPaddle(paddle)
                    }
                }
                if (enableShakeMacro && nowMs - lastShakeMs > 550L) {
                    val impulse = abs(ax) + abs(ay)
                    if (impulse > 22f) {
                        lastShakeMs = nowMs
                        onShakeMacroTriggered()
                    }
                }
            }

            Sensor.TYPE_PROXIMITY -> {
                val near = event.values[0] < event.sensor.maximumRange.coerceAtMost(4.5f)
                commitReading(nowMs, forceUiEmit = true) { it.copy(proximityNear = near) }
            }

            Sensor.TYPE_LIGHT -> {
                commitReading(nowMs) { it.copy(ambientLux = event.values[0]) }
            }

            Sensor.TYPE_PRESSURE -> {
                val hpa = event.values[0]
                val (squeezed, delta) = baroDetector.process(hpa)
                commitReading(nowMs) { it.copy(pressureHpa = hpa, pressureDeltaHpa = delta) }
                if (enableBaroSqueeze) {
                    onBaroSqueezeChanged(squeezed)
                }
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                lastMagVec = event.values.copyOf(3)
                val (active, delta) = magDetector.process(event.values[0], event.values[1], event.values[2])
                commitReading(nowMs) { it.copy(magneticDeltaUt = delta) }
                if (enableMagTrigger) {
                    onMagTriggerChanged(active)
                }
            }

            Sensor.TYPE_HINGE_ANGLE -> {
                commitReading(nowMs, forceUiEmit = true) { it.copy(hingeAngleDeg = event.values[0]) }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
