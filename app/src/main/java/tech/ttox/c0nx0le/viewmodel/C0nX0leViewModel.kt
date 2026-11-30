/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Central MVVM Controller, Sensor Fusion & Hardware Eligibility ViewModel
 */
package tech.ttox.c0nx0le.viewmodel

import android.app.Application
import android.net.Uri
import android.os.Build
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tech.ttox.c0nx0le.data.ProfileRepository
import tech.ttox.c0nx0le.engine.FlickStickProcessor
import tech.ttox.c0nx0le.engine.GyroTransformMath
import tech.ttox.c0nx0le.engine.HardwareProfiler
import tech.ttox.c0nx0le.engine.SensorFusionHub
import tech.ttox.c0nx0le.engine.StickCurveMath
import tech.ttox.c0nx0le.engine.TactileSignature
import tech.ttox.c0nx0le.engine.TiltSteeringMath
import tech.ttox.c0nx0le.engine.VolumetricHapticEngine
import tech.ttox.c0nx0le.model.ControlPlacement
import tech.ttox.c0nx0le.model.ControllerButtons
import tech.ttox.c0nx0le.model.ControllerSkin
import tech.ttox.c0nx0le.model.ControllerSnapshot
import tech.ttox.c0nx0le.model.DeviceCapabilityReport
import tech.ttox.c0nx0le.model.DiscoveredHost
import tech.ttox.c0nx0le.model.EmulationTarget
import tech.ttox.c0nx0le.model.FeatureDescriptor
import tech.ttox.c0nx0le.model.GyroActivationMode
import tech.ttox.c0nx0le.model.HandednessMode
import tech.ttox.c0nx0le.model.HapticTier
import tech.ttox.c0nx0le.model.LayoutProfile
import tech.ttox.c0nx0le.model.LiveSensorReadings
import tech.ttox.c0nx0le.model.MacroBinding
import tech.ttox.c0nx0le.model.PairingUriCodec
import tech.ttox.c0nx0le.model.ResponseCurve
import tech.ttox.c0nx0le.model.RuntimePermissionType
import tech.ttox.c0nx0le.model.TelemetryStats
import tech.ttox.c0nx0le.model.ThermalGuardState
import tech.ttox.c0nx0le.model.TransportMode
import tech.ttox.c0nx0le.transport.TransportManager
import kotlin.math.cos
import kotlin.math.sin

class C0nX0leViewModel(application: Application) : AndroidViewModel(application) {

    private val profiler = HardwareProfiler(application)
    private val repository = ProfileRepository(application)
    private val flickStick = FlickStickProcessor()

    private val _deviceReport = MutableStateFlow(
        DeviceCapabilityReport(
            manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Android" },
            model = Build.MODEL.orEmpty().ifBlank { "Device" },
            androidSdkInt = Build.VERSION.SDK_INT,
            displayRefreshHz = 60,
            hasGyroscope = true,
            hasAccelerometer = true,
            hasLinearAcceleration = true,
            hasGameRotationVector = true,
            hasMagnetometer = false,
            hasBarometer = false,
            hasProximity = false,
            hasAmbientLight = false,
            hasHingeAngleSensor = false,
            hasMicrophone = false,
            hasFrontCamera = false,
            hasBluetoothHidHardware = false,
            hasWifiLowLatencyApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
            vibratorCount = 1,
            hapticTier = HapticTier.AMPLITUDE_CONTROL,
            supportedHapticPrimitives = emptyList(),
            thermalGuardState = ThermalGuardState.OPTIMAL,
            batteryPercent = 100,
            sensorInventory = emptyList(),
            compatibilityScorePercent = 0
        )
    )
    val deviceReport: StateFlow<DeviceCapabilityReport> = _deviceReport.asStateFlow()

    private val _featureMatrix = MutableStateFlow<List<FeatureDescriptor>>(emptyList())
    val featureMatrix: StateFlow<List<FeatureDescriptor>> = _featureMatrix.asStateFlow()

    private val _profiles = MutableStateFlow(ProfileRepository.builtInPresets())
    val profiles: StateFlow<List<LayoutProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow(_profiles.value.first())
    val activeProfile: StateFlow<LayoutProfile> = _activeProfile.asStateFlow()

    private val _snapshot = MutableStateFlow(ControllerSnapshot())
    val snapshot: StateFlow<ControllerSnapshot> = _snapshot.asStateFlow()

    private val _hostIp = MutableStateFlow("192.168.1.100")
    val hostIp: StateFlow<String> = _hostIp.asStateFlow()

    private val _hostPort = MutableStateFlow(55100)
    val hostPort: StateFlow<Int> = _hostPort.asStateFlow()

    private val _pairingPin = MutableStateFlow("482910")
    val pairingPin: StateFlow<String> = _pairingPin.asStateFlow()

    private val _selectedTransport = MutableStateFlow(TransportMode.WIFI_UDP)
    val selectedTransport: StateFlow<TransportMode> = _selectedTransport.asStateFlow()

    private val _pendingDisclosure = MutableStateFlow<RuntimePermissionType?>(null)
    val pendingDisclosure: StateFlow<RuntimePermissionType?> = _pendingDisclosure.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _oledShiftOffset = MutableStateFlow(0f to 0f)
    val oledShiftOffset: StateFlow<Pair<Float, Float>> = _oledShiftOffset.asStateFlow()

    private val _gyroHistoryRaw = MutableStateFlow<List<Float>>(emptyList())
    val gyroHistoryRaw: StateFlow<List<Float>> = _gyroHistoryRaw.asStateFlow()

    private val _gyroHistoryFiltered = MutableStateFlow<List<Float>>(emptyList())
    val gyroHistoryFiltered: StateFlow<List<Float>> = _gyroHistoryFiltered.asStateFlow()

    private val _isPlaySurfaceActive = MutableStateFlow(false)
    val isPlaySurfaceActive: StateFlow<Boolean> = _isPlaySurfaceActive.asStateFlow()

    private val _stickyLeftTriggerLatched = MutableStateFlow(false)
    val stickyLeftTriggerLatched: StateFlow<Boolean> = _stickyLeftTriggerLatched.asStateFlow()

    private val _stickyRightTriggerLatched = MutableStateFlow(false)
    val stickyRightTriggerLatched: StateFlow<Boolean> = _stickyRightTriggerLatched.asStateFlow()

    private val _gyroRatchetPaused = MutableStateFlow(false)
    val gyroRatchetPaused: StateFlow<Boolean> = _gyroRatchetPaused.asStateFlow()

    private val _desktopMouseMode = MutableStateFlow(false)
    val desktopMouseMode: StateFlow<Boolean> = _desktopMouseMode.asStateFlow()

    private var rightStickTouched = false
    private var macroJob: Job? = null
    private var turboJob: Job? = null

    @Volatile
    private lateinit var haptics: VolumetricHapticEngine
    private lateinit var sensorHub: SensorFusionHub
    private lateinit var transport: TransportManager

    val sensorReadings: StateFlow<LiveSensorReadings>
        get() = sensorHub.readings

    val telemetry: StateFlow<TelemetryStats>
        get() = transport.telemetry

    val discoveredHosts: StateFlow<List<DiscoveredHost>>
        get() = transport.discoveredHosts

    val bondedBtHosts: StateFlow<List<String>>
        get() = transport.bondedBtHosts

    val selectedBtHost: StateFlow<String?>
        get() = transport.selectedBtHost

    init {
        haptics = VolumetricHapticEngine(
            context = application,
            hapticTier = _deviceReport.value.hapticTier,
            onRumbleEmitted = { nowMs ->
                if (::sensorHub.isInitialized) {
                    sensorHub.backTapDetector.notifyHapticRumble(nowMs)
                }
            }
        )

        sensorHub = SensorFusionHub(
            context = application,
            scope = viewModelScope,
            onRearTapPaddle = { paddleId ->
                val prof = _activeProfile.value
                val flag = if (paddleId == 1) prof.paddleL4Mapping else prof.paddleR4Mapping
                pulseVirtualButton(flag, leftSide = paddleId == 1, durationMs = 110L)
            },
            onBaroSqueezeChanged = { active ->
                setButtonState(ControllerButtons.L3, active, TactileSignature.HEAVY_PADDLE_DETENT, leftSide = true)
            },
            onMagTriggerChanged = { active ->
                setButtonState(ControllerButtons.R4_PADDLE, active, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = false)
            },
            onBreathSwitchChanged = { active, level ->
                if (_activeProfile.value.breathSwitchEnabled) {
                    _snapshot.update { snap ->
                        snap.copy(
                            rightTrigger = if (active) level.coerceIn(0.25f, 1f) else snap.rightTrigger
                        )
                    }
                }
            },
            onShakeMacroTriggered = {
                pulseVirtualButton(ControllerButtons.WEST, leftSide = false, durationMs = 90L)
                postStatus("Shake-to-Reload triggered")
            }
        )

        transport = TransportManager(
            context = application,
            scope = viewModelScope,
            onPcRumbleReceived = { low, high -> haptics.playPcRumble(low, high) }
        )
        transport.setSnapshotProvider {
            val base = _snapshot.value
            val live = sensorHub.latestReadings
            val prof = _activeProfile.value
            val gyroAllowed = prof.gyroEnabled &&
                _deviceReport.value.hasGyroscope &&
                !_gyroRatchetPaused.value &&
                when (prof.gyroActivationMode) {
                    GyroActivationMode.ALWAYS_ON -> true
                    GyroActivationMode.TRIGGER_L2 -> base.leftTrigger > 0.25f
                    GyroActivationMode.STICK_TOUCH -> rightStickTouched
                    GyroActivationMode.RATCHET_TOGGLE -> true
                }
            val (gp, gy, gr) = if (gyroAllowed) {
                GyroTransformMath.apply(
                    filteredPitchRadS = live.filteredGyroX,
                    filteredYawRadS = live.filteredGyroY,
                    filteredRollRadS = live.filteredGyroZ,
                    sensitivity = prof.gyroSensitivity,
                    invertPitch = prof.invertGyroPitch,
                    invertYaw = prof.invertGyroYaw,
                    invertRoll = prof.invertGyroRoll
                )
            } else {
                Triple(0f, 0f, 0f)
            }
            base.copy(
                gyroPitchRadS = gp,
                gyroYawRadS = gy,
                gyroRollRadS = gr,
                pitchDeg = if (prof.invertGyroPitch) -live.pitchDeg else live.pitchDeg,
                rollDeg = if (prof.invertTiltSteering || prof.invertGyroRoll) -live.rollDeg else live.rollDeg,
                yawDeg = if (prof.invertGyroYaw) -live.yawDeg else live.yawDeg,
                hingeAngleDeg = live.hingeAngleDeg
            )
        }
        transport.updateEmulationTarget(_activeProfile.value.emulationTarget)

        // Defer all hardware probing, profile disk I/O, and sensor registration off the Main Thread
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = repository.loadProfiles()
            if (loaded.isNotEmpty()) {
                _profiles.value = loaded
                _activeProfile.value = loaded.first()
                transport.updateEmulationTarget(loaded.first().emulationTarget)
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            val report = profiler.inspectDevice()
            _deviceReport.value = report
            _featureMatrix.value = profiler.buildFeatureMatrix(report)
            haptics = VolumetricHapticEngine(
                context = application,
                hapticTier = report.hapticTier,
                onRumbleEmitted = { nowMs -> sensorHub.backTapDetector.notifyHapticRumble(nowMs) }
            )
            syncEngineWithProfile(_activeProfile.value)
            sensorHub.start()
        }

        startSensorToSnapshotBridge()
        startOledBurnInTicker()
    }

    private fun startSensorToSnapshotBridge() {
        viewModelScope.launch(Dispatchers.Default) {
            combine(sensorHub.readings, _activeProfile) { r, p -> r to p }.collect { (r, profile) ->
                haptics.updateScaling(profile.hapticStrength, r.thermalGuardState)

                val steerAxis = if (profile.tiltSteeringEnabled && _deviceReport.value.hasAccelerometer) {
                    TiltSteeringMath.computeSteering(
                        rollDeg = r.rollDeg,
                        maxLockDeg = profile.tiltSteeringMaxDeg,
                        inverted = profile.invertTiltSteering
                    )
                } else null

                if (steerAxis != null) {
                    _snapshot.update { cur ->
                        if (kotlin.math.abs(cur.leftX - steerAxis) > 0.002f) {
                            cur.copy(leftX = steerAxis)
                        } else cur
                    }
                }

                val yawSign = if (profile.invertGyroYaw) -1f else 1f
                _gyroHistoryRaw.update { (it + (r.rawGyroY * yawSign)).takeLast(60) }
                _gyroHistoryFiltered.update { (it + (r.filteredGyroY * yawSign)).takeLast(60) }
            }
        }
    }

    private fun startOledBurnInTicker() {
        viewModelScope.launch {
            var tick = 0
            while (isActive) {
                delay(15_000L)
                if (_activeProfile.value.oledBurnInShift) {
                    tick++
                    val angle = tick * 0.7
                    _oledShiftOffset.value = (cos(angle).toFloat() * 3.5f) to (sin(angle).toFloat() * 3.5f)
                } else {
                    _oledShiftOffset.value = 0f to 0f
                }
            }
        }
    }

    fun refreshHardwareScan() {
        viewModelScope.launch(Dispatchers.Default) {
            val report = profiler.inspectDevice()
            _deviceReport.value = report
            _featureMatrix.value = profiler.buildFeatureMatrix(report)
            transport.refreshBondedBluetoothHosts()
            postStatus("Hardware fingerprint refreshed (${report.compatibilityScorePercent}% score)")
        }
    }

    fun onPermissionResultUpdated() {
        _featureMatrix.value = profiler.buildFeatureMatrix(_deviceReport.value)
        transport.refreshBondedBluetoothHosts()
        if (_activeProfile.value.breathSwitchEnabled && profiler.hasMicrophonePermission()) {
            sensorHub.startBreathMonitor()
        }
    }

    fun requestPermissionDisclosure(type: RuntimePermissionType) {
        _pendingDisclosure.value = type
    }

    fun dismissDisclosure() {
        _pendingDisclosure.value = null
    }

    fun setPlaySurfaceActive(active: Boolean) {
        _isPlaySurfaceActive.value = active
        if (!active) {
            turboJob?.cancel()
        }
    }

    fun selectTransport(mode: TransportMode) {
        _selectedTransport.value = mode
        if (mode == TransportMode.USB_BRIDGE && _hostIp.value == "192.168.1.100") {
            _hostIp.value = "127.0.0.1"
        }
        if (mode == TransportMode.BLUETOOTH_HID) {
            if (!profiler.hasBluetoothPermission()) {
                _pendingDisclosure.value = RuntimePermissionType.BLUETOOTH_HID
            } else {
                transport.refreshBondedBluetoothHosts()
            }
        }
    }

    fun updateConnectionFields(ip: String, port: Int, pin: String) {
        _hostIp.value = ip
        _hostPort.value = port
        _pairingPin.value = pin.filter { it.isDigit() }.take(6)
        transport.updatePairingConfig(ip, port, _pairingPin.value)
    }

    fun toggleConnection() {
        if (telemetry.value.connected) {
            transport.disconnect()
            postStatus("Disconnected — fail-safe neutral frame sent")
        } else {
            val mode = _selectedTransport.value
            if (mode == TransportMode.BLUETOOTH_HID && !profiler.hasBluetoothPermission()) {
                _pendingDisclosure.value = RuntimePermissionType.BLUETOOTH_HID
                return
            }
            transport.connect(mode, _hostIp.value, _hostPort.value, _pairingPin.value)
            postStatus("Streaming via ${mode.displayName}")
        }
    }

    fun scanLanHosts() {
        transport.startLanDiscovery()
        postStatus("Scanning LAN via mDNS (_c0nx0le._udp.)")
    }

    fun applyDiscoveredHost(host: DiscoveredHost) {
        _hostIp.value = host.host
        _hostPort.value = host.port
        _selectedTransport.value = TransportMode.WIFI_UDP
        postStatus("Selected ${host.name} (${host.host}:${host.port})")
    }

    fun selectBondedBtHost(hostName: String) {
        transport.selectBondedBluetoothHost(hostName)
        postStatus("Connecting Bluetooth HID to $hostName")
    }

    fun applyPairingUri(raw: String): Boolean {
        val parsed = PairingUriCodec.parse(raw) ?: run {
            postStatus("Invalid pairing URI — expected c0nx0le://IP:PORT?pin=123456")
            return false
        }
        _hostIp.value = parsed.host
        _hostPort.value = parsed.port
        _pairingPin.value = parsed.pin
        _selectedTransport.value = if (parsed.host == "127.0.0.1") TransportMode.USB_BRIDGE else TransportMode.WIFI_UDP
        transport.updatePairingConfig(parsed.host, parsed.port, parsed.pin)
        postStatus("Paired ${parsed.host}:${parsed.port} — tap ESTABLISH LINK")
        return true
    }

    fun toggleDesktopMouseMode() {
        _desktopMouseMode.update { !it }
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
        postStatus(if (_desktopMouseMode.value) "Desktop HID Mouse & Shortcuts active" else "Gamepad Mode active")
    }

    fun sendDesktopMouse(buttonsMask: Int, deltaX: Int, deltaY: Int, wheel: Int = 0) {
        transport.sendDesktopMouseReport(buttonsMask, deltaX, deltaY, wheel)
    }

    fun sendDesktopKeyTap(modifierMask: Int, keycode: Int, label: String) {
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
        transport.sendDesktopKeyTap(modifierMask, keycode)
        postStatus("Sent PC shortcut: $label")
    }

    fun selectProfile(profile: LayoutProfile) {
        _activeProfile.value = profile
        transport.updateEmulationTarget(profile.emulationTarget)
        syncEngineWithProfile(profile)
        postStatus("Loaded profile: ${profile.name}")
    }

    fun updateActiveProfile(transform: (LayoutProfile) -> LayoutProfile) {
        val updated = transform(_activeProfile.value)
        _activeProfile.value = updated
        var nextToSave: List<LayoutProfile> = emptyList()
        _profiles.update { list ->
            val exists = list.any { it.id == updated.id }
            val next = if (exists) list.map { if (it.id == updated.id) updated else it } else list + updated
            nextToSave = next
            next
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProfiles(nextToSave)
        }
        transport.updateEmulationTarget(updated.emulationTarget)
        syncEngineWithProfile(updated)
    }

    fun switchSkin(skin: ControllerSkin) {
        val target = when (skin) {
            ControllerSkin.XBOX_VELOCITY -> EmulationTarget.XBOX_XINPUT
            ControllerSkin.PLAYSTATION_PULSE -> EmulationTarget.DUALSENSE_PS
            else -> _activeProfile.value.emulationTarget
        }
        updateActiveProfile { it.copy(skin = skin, emulationTarget = target) }
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
    }

    fun switchEmulationTarget(target: EmulationTarget) {
        updateActiveProfile { it.copy(emulationTarget = target) }
    }

    fun updateControlPlacement(id: String, xFraction: Float, yFraction: Float, scale: Float? = null, opacity: Float? = null) {
        updateActiveProfile { prof ->
            prof.copy(
                useCustomPlacements = true,
                placements = prof.placements.map { p ->
                    if (p.id == id) {
                        p.copy(
                            xFraction = xFraction.coerceIn(0.06f, 0.94f),
                            yFraction = yFraction.coerceIn(0.10f, 0.92f),
                            scale = (scale ?: p.scale).coerceIn(0.65f, 1.45f),
                            opacity = (opacity ?: p.opacity).coerceIn(0.35f, 1.0f)
                        )
                    } else p
                }
            )
        }
    }

    fun resetPlacementsToDefault() {
        updateActiveProfile {
            it.copy(
                useCustomPlacements = false,
                placements = LayoutProfile.defaultPlacements()
            )
        }
        postStatus("Layout snapped to ergonomic defaults")
    }

    fun addCustomMacro(name: String, buttonMasks: List<Int>, stepDelayMs: Int, turboEnabled: Boolean, turboRateHz: Int) {
        val cleanName = name.trim().ifBlank { "Custom Macro" }
        val steps = buttonMasks.ifEmpty { listOf(ControllerButtons.SOUTH) }
        val binding = MacroBinding(
            id = "macro_${System.currentTimeMillis()}",
            name = cleanName,
            buttonMasks = steps,
            stepDelayMs = stepDelayMs.coerceIn(20, 400),
            turboEnabled = turboEnabled,
            turboRateHz = turboRateHz.coerceIn(2, 30)
        )
        updateActiveProfile { it.copy(macros = it.macros + binding) }
        postStatus("Saved macro: $cleanName")
    }

    fun deleteMacro(macroId: String) {
        updateActiveProfile { it.copy(macros = it.macros.filterNot { m -> m.id == macroId }) }
        postStatus("Removed macro")
    }

    fun exportActiveProfile(uri: Uri) {
        val ok = repository.exportProfileToUri(uri, _activeProfile.value)
        postStatus(if (ok) "Profile JSON exported safely via SAF" else "Could not export profile")
    }

    fun importProfileFromUri(uri: Uri) {
        val imported = repository.importProfileFromUri(uri)
        if (imported != null) {
            val unique = imported.copy(id = "imported_${System.currentTimeMillis()}")
            _profiles.update { list ->
                val next = list + unique
                repository.saveProfiles(next)
                next
            }
            selectProfile(unique)
            postStatus("Imported profile: ${unique.name}")
        } else {
            postStatus("Invalid C0nX0le JSON profile file")
        }
    }

    fun setLeftStick(rawX: Float, rawY: Float, crossedRim: Boolean = false) {
        val p = _activeProfile.value
        val yInput = if (p.invertLeftY) -rawY else rawY
        val (sx, sy) = StickCurveMath.shapeAxis(
            rawX, yInput, p.stickDeadzone, p.outerDeadzone, p.responseCurve, p.curveExponent
        )
        if (crossedRim && p.boundaryDetentsEnabled) {
            haptics.playSignature(TactileSignature.BOUNDARY_TICK, leftSide = true)
        }
        _snapshot.update { it.copy(leftX = sx, leftY = sy) }
    }

    fun setRightStick(rawX: Float, rawY: Float, touched: Boolean, crossedRim: Boolean = false) {
        rightStickTouched = touched
        val p = _activeProfile.value
        val yInput = if (p.invertRightY) -rawY else rawY
        if (crossedRim && p.boundaryDetentsEnabled) {
            haptics.playSignature(TactileSignature.BOUNDARY_TICK, leftSide = false)
        }
        if (p.flickStickEnabled) {
            val flickYawDeg = flickStick.process(rawX, yInput)
            val normYaw = (flickYawDeg / 90f).coerceIn(-1f, 1f)
            _snapshot.update { it.copy(rightX = normYaw, rightY = 0f) }
            if (touched && kotlin.math.abs(flickYawDeg) > 25f) {
                haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH, leftSide = false)
            }
        } else {
            val (sx, sy) = StickCurveMath.shapeAxis(
                rawX, yInput, p.stickDeadzone, p.outerDeadzone, p.responseCurve, p.curveExponent
            )
            _snapshot.update { it.copy(rightX = sx, rightY = sy) }
        }
    }

    fun setPaddlePressed(isLeft: Boolean, pressed: Boolean) {
        val p = _activeProfile.value
        val targetFlag = if (isLeft) p.paddleL4Mapping else p.paddleR4Mapping
        setButtonState(targetFlag, pressed, TactileSignature.HEAVY_PADDLE_DETENT, leftSide = isLeft)
    }

    fun pulseStickClick(isLeft: Boolean) {
        val flag = if (isLeft) ControllerButtons.L3 else ControllerButtons.R3
        pulseVirtualButton(flag, leftSide = isLeft, durationMs = 110L)
    }

    fun setAnalogTrigger(isLeft: Boolean, value: Float, crossedSlope: Boolean, crossedWall: Boolean) {
        val p = _activeProfile.value
        val clamped = value.coerceIn(0f, 1f)
        if (p.dualStageTriggersEnabled) {
            if (crossedWall) {
                haptics.playSignature(TactileSignature.TRIGGER_WALL_SNAP, leftSide = isLeft)
            } else if (crossedSlope) {
                haptics.playSignature(TactileSignature.TRIGGER_SLOPE_STEP, leftSide = isLeft)
            }
        }
        if (p.stickyTriggerLatchA11y && crossedWall) {
            if (isLeft) {
                val next = !_stickyLeftTriggerLatched.value
                _stickyLeftTriggerLatched.value = next
                _snapshot.update { it.copy(leftTrigger = if (next) 1f else 0f) }
                return
            } else {
                val next = !_stickyRightTriggerLatched.value
                _stickyRightTriggerLatched.value = next
                _snapshot.update { it.copy(rightTrigger = if (next) 1f else 0f) }
                return
            }
        }
        _snapshot.update {
            if (isLeft) it.copy(leftTrigger = if (_stickyLeftTriggerLatched.value) 1f else clamped)
            else it.copy(rightTrigger = if (_stickyRightTriggerLatched.value) 1f else clamped)
        }
    }

    fun setButtonState(
        buttonFlag: Int,
        pressed: Boolean,
        signature: TactileSignature = TactileSignature.SOFT_DOME_FACE,
        leftSide: Boolean = false
    ) {
        val prevPressed = (_snapshot.value.buttonsMask and buttonFlag) != 0
        if (pressed && !prevPressed) {
            haptics.playSignature(signature, leftSide = leftSide)
        }
        _snapshot.update { cur ->
            val nextMask = if (pressed) cur.buttonsMask or buttonFlag else cur.buttonsMask and buttonFlag.inv()
            cur.copy(buttonsMask = nextMask)
        }
    }

    fun setTouchpad(x: Float, y: Float, active: Boolean, clicked: Boolean = false) {
        if (clicked) {
            haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH, leftSide = false)
        }
        _snapshot.update { cur ->
            val mask = if (clicked) cur.buttonsMask or ControllerButtons.TOUCHPAD_CLICK
            else cur.buttonsMask and ControllerButtons.TOUCHPAD_CLICK.inv()
            cur.copy(
                touchpadX = x.coerceIn(0f, 1f),
                touchpadY = y.coerceIn(0f, 1f),
                touchpadActive = active,
                buttonsMask = mask
            )
        }
    }

    fun toggleGyroRatchetPause() {
        _gyroRatchetPaused.update { !it }
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
    }

    fun triggerMacro(macro: MacroBinding) {
        macroJob?.cancel()
        macroJob = viewModelScope.launch {
            if (macro.turboEnabled) {
                val halfPeriodMs = (500L / macro.turboRateHz.coerceIn(2, 30)).coerceAtLeast(16L)
                repeat(6) {
                    val mask = macro.buttonMasks.firstOrNull() ?: ControllerButtons.R1
                    setButtonState(mask, true, TactileSignature.MECHANICAL_MICROSWITCH)
                    delay(halfPeriodMs)
                    setButtonState(mask, false)
                    delay(halfPeriodMs)
                }
            } else {
                for (mask in macro.buttonMasks) {
                    setButtonState(mask, true, TactileSignature.MECHANICAL_MICROSWITCH)
                    delay(macro.stepDelayMs.toLong().coerceIn(20L, 400L))
                    setButtonState(mask, false)
                    delay(20L)
                }
            }
        }
    }

    fun onHardwareKeyEvent(keyCode: Int, isDown: Boolean): Boolean {
        val prof = _activeProfile.value
        if (!_isPlaySurfaceActive.value || !prof.volumeKeysAsBumpers) return false
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                setButtonState(prof.volumeUpMapping, isDown, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = true)
                true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                setButtonState(prof.volumeDownMapping, isDown, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = false)
                true
            }
            else -> false
        }
    }

    fun runGyroCalibration() {
        if (!_deviceReport.value.hasGyroscope) {
            postStatus("Gyroscope hardware not present on this device")
            return
        }
        sensorHub.beginGyroBiasCalibration()
        haptics.playSignature(TactileSignature.BOUNDARY_TICK)
        postStatus("Hold still 1.5s — zeroing gyro bias & neutral horizon...")
    }

    fun recenterGyroHorizon() {
        sensorHub.recenterOrientation()
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
        postStatus("Horizon re-centered to current holding angle (0°)")
    }

    fun toggleHandedness() {
        val next = if (_activeProfile.value.handedness == HandednessMode.RIGHT_HANDED) {
            HandednessMode.LEFT_HANDED
        } else {
            HandednessMode.RIGHT_HANDED
        }
        updateActiveProfile { it.copy(handedness = next) }
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
        postStatus("Ergonomics switched to ${next.displayName}")
    }

    fun setHandedness(mode: HandednessMode) {
        if (_activeProfile.value.handedness == mode) return
        updateActiveProfile { it.copy(handedness = mode) }
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
        postStatus("Ergonomics: ${mode.displayName}")
    }

    fun setMouseSensitivity(sensitivity: Float) {
        updateActiveProfile { it.copy(mouseSensitivity = sensitivity.coerceIn(0.6f, 3.0f)) }
    }

    fun runBaroSealTest() {
        if (!_deviceReport.value.hasBarometer) {
            postStatus("Barometer sensor not present on this device")
            return
        }
        sensorHub.markBaroSealVerified()
        haptics.playSignature(TactileSignature.HEAVY_PADDLE_DETENT)
        postStatus("BaroTouch baseline calibrated — squeeze chassis to test delta")
    }

    fun zeroMagGetzBaseline() {
        if (!_deviceReport.value.hasMagnetometer) {
            postStatus("Magnetometer not present on this device")
            return
        }
        sensorHub.zeroMagBaseline()
        haptics.playSignature(TactileSignature.MECHANICAL_MICROSWITCH)
        postStatus("MagGetz magnetic baseline zeroed")
    }

    fun testHapticSignature(sig: TactileSignature, leftSide: Boolean = true) {
        haptics.playSignature(sig, leftSide = leftSide)
    }

    fun testStereoRumble() {
        haptics.playPcRumble(lowFreqMotor = 0.85f, highFreqMotor = 0.65f)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postStatus(msg: String) {
        _statusMessage.value = msg
    }

    private fun pulseVirtualButton(flag: Int, leftSide: Boolean, durationMs: Long) {
        viewModelScope.launch {
            setButtonState(flag, true, TactileSignature.HEAVY_PADDLE_DETENT, leftSide = leftSide)
            delay(durationMs)
            setButtonState(flag, false)
        }
    }

    private fun syncEngineWithProfile(p: LayoutProfile) {
        sensorHub.configureTuning(
            oneEuroMinCutoff = p.oneEuroMinCutoff,
            oneEuroBeta = p.oneEuroBeta,
            rearTap = p.rearTapPaddlesEnabled && _deviceReport.value.hasAccelerometer,
            shakeMacro = p.shakeToReloadEnabled && _deviceReport.value.hasAccelerometer,
            baroSqueeze = p.baroSqueezeEnabled && _deviceReport.value.hasBarometer,
            magTrigger = p.magTriggerEnabled && _deviceReport.value.hasMagnetometer
        )
        if (p.breathSwitchEnabled && profiler.hasMicrophonePermission()) {
            sensorHub.startBreathMonitor()
        } else {
            sensorHub.stopBreathMonitor()
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorHub.stop()
        transport.stopLanDiscovery()
        transport.disconnect()
    }
}
