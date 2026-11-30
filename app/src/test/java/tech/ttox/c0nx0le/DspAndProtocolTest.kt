/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Unit Tests for Research-Backed DSP Algorithms & Zero-Trust Wire Protocols
 */
package tech.ttox.c0nx0le

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.ttox.c0nx0le.engine.BaroTouchSqueezeDetector
import tech.ttox.c0nx0le.engine.BreathSwitchClassifier
import tech.ttox.c0nx0le.engine.FFittsHitboxCalculator
import tech.ttox.c0nx0le.engine.FlickStickProcessor
import tech.ttox.c0nx0le.engine.GripSenseBackTapDetector
import tech.ttox.c0nx0le.engine.MagGetzTriggerDetector
import tech.ttox.c0nx0le.engine.OneEuroFilter
import tech.ttox.c0nx0le.engine.StickCurveMath
import tech.ttox.c0nx0le.model.ControllerButtons
import tech.ttox.c0nx0le.model.ControllerSnapshot
import tech.ttox.c0nx0le.model.EmulationTarget
import tech.ttox.c0nx0le.model.ResponseCurve
import tech.ttox.c0nx0le.transport.BinaryProtocolCodec
import tech.ttox.c0nx0le.transport.BluetoothHidGamepadSpec
import tech.ttox.c0nx0le.transport.CemuhookDsuCodec
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import kotlin.math.abs

class DspAndProtocolTest {

    @Test
    fun oneEuroFilter_attenuatesHighFrequencyTremorAtRest() {
        val filter = OneEuroFilter(minCutoff = 1.0f, beta = 0.02f)
        var maxFiltered = 0f
        for (i in 0..100) {
            val t = i * 0.005 // 200 Hz IMU sampling
            val noisy = (0.12 * kotlin.math.sin(2.0 * kotlin.math.PI * 10.0 * t)).toFloat()
            val out = filter.filter(noisy, t)
            if (i > 20) maxFiltered = maxOf(maxFiltered, abs(out))
        }
        assertTrue("Expected 10 Hz tremor attenuation below 0.04, got $maxFiltered", maxFiltered < 0.04f)
    }

    @Test
    fun flickStick_pushingDownSnaps180Degrees() {
        val flick = FlickStickProcessor()
        val snapDeg = flick.process(stickX = 0f, stickY = 0.95f)
        assertTrue("Expected ~180 deg snap, got $snapDeg", abs(abs(snapDeg) - 180f) < 2f)
    }

    @Test
    fun stickCurves_respectInnerDeadzoneAndMonotonicity() {
        val (dx, dy) = StickCurveMath.shapeAxis(0.05f, 0.03f, 0.10f, 0.96f, ResponseCurve.DUAL_ZONE)
        assertEquals(0f, dx, 0.0001f)
        assertEquals(0f, dy, 0.0001f)

        val low = StickCurveMath.applyCurve(0.3f, ResponseCurve.DUAL_ZONE)
        val high = StickCurveMath.applyCurve(0.9f, ResponseCurve.DUAL_ZONE)
        assertTrue("Expected monotonic curve output", high > low && high <= 1f)
    }

    @Test
    fun ffittsHitbox_expandsGracefullyWithFingerContact() {
        val base = FFittsHitboxCalculator.effectiveHitRadiusPx(100f, 40f, ffittsEnabled = false)
        val expanded = FFittsHitboxCalculator.effectiveHitRadiusPx(100f, 40f, ffittsEnabled = true)
        assertEquals(100f, base, 0.01f)
        assertTrue("Expected FFitts expansion > 100f, got $expanded", expanded > 105f && expanded <= 142f)
    }

    @Test
    fun gripSenseBackTap_detectsZImpulseAndRejectsRumbleWindow() {
        val detector = GripSenseBackTapDetector()
        // During rumble lockout, impulse must be rejected
        detector.notifyHapticRumble(nowMs = 1000L)
        assertEquals(0, detector.processLinearAccel(0.4f, 0.2f, 7.2f, nowMs = 1050L))
        // After lockout, sharp right-side impulse triggers R4 (2)
        assertEquals(2, detector.processLinearAccel(0.8f, 0.2f, 8.5f, nowMs = 1300L))
    }

    @Test
    fun baroTouchAndMagGetzAndBreathSwitch_classifyThresholds() {
        val baro = BaroTouchSqueezeDetector()
        assertFalse(baro.process(1013.0f).first)
        assertTrue(baro.process(1013.45f).first)

        val mag = MagGetzTriggerDetector()
        mag.zeroBaseline(20f, 30f, 40f)
        assertFalse(mag.process(21f, 30f, 40f).first)
        assertTrue(mag.process(80f, 30f, 40f).first)

        val breath = BreathSwitchClassifier()
        val loudPcm = ShortArray(256) { 12000 }
        var triggered = false
        repeat(5) {
            if (breath.processPcmFrame(loudPcm, loudPcm.size).first) triggered = true
        }
        assertTrue("Expected breath switch activation on airflow burst", triggered)
    }

    @Test
    fun binaryCodec_authenticatesHmacAndRejectsTamperedOrReplayedPackets() {
        val key = BinaryProtocolCodec.deriveSessionKey("482910")
        val snap = ControllerSnapshot(
            buttonsMask = ControllerButtons.SOUTH or ControllerButtons.R1,
            leftX = 0.75f,
            rightTrigger = 0.9f,
            sequenceId = 42
        )
        val packet = BinaryProtocolCodec.encodeInputFrame(snap, EmulationTarget.XBOX_XINPUT, key)
        assertEquals(BinaryProtocolCodec.PACKET_SIZE_BYTES, packet.size)
        assertTrue(BinaryProtocolCodec.verifyFrameAuthenticity(packet, key, lastAcceptedSequence = 41))
        // Replay check fails if sequence <= lastAccepted
        assertFalse(BinaryProtocolCodec.verifyFrameAuthenticity(packet, key, lastAcceptedSequence = 42))
        // Tampered payload byte must fail HMAC verification
        val tampered = packet.copyOf()
        tampered[10] = (tampered[10].toInt() xor 0xFF).toByte()
        assertFalse(BinaryProtocolCodec.verifyFrameAuthenticity(tampered, key, lastAcceptedSequence = 41))
    }

    @Test
    fun cemuhookDsuPacket_hasValidHeaderAndCrc32() {
        val pkt = CemuhookDsuCodec.buildControllerDataPacket(
            snapshot = ControllerSnapshot(buttonsMask = ControllerButtons.NORTH, leftTrigger = 1f),
            serverId = 0x54544F58,
            packetCounter = 7
        )
        assertEquals(100, pkt.size)
        assertEquals('D'.code.toByte(), pkt[0])
        assertEquals('S'.code.toByte(), pkt[1])
        assertEquals('U'.code.toByte(), pkt[2])
        assertEquals('S'.code.toByte(), pkt[3])

        val storedCrc = ByteBuffer.wrap(pkt, 8, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val verifyCopy = pkt.copyOf()
        verifyCopy[8] = 0; verifyCopy[9] = 0; verifyCopy[10] = 0; verifyCopy[11] = 0
        val crc = CRC32().apply { update(verifyCopy) }.value.toInt()
        assertEquals(storedCrc, crc)
    }

    @Test
    fun bluetoothHidSpec_descriptorAndReportAreWellFormed() {
        assertTrue(BluetoothHidGamepadSpec.DESCRIPTOR.size > 100)
        assertEquals(0xC0.toByte(), BluetoothHidGamepadSpec.DESCRIPTOR.last())
        // Verify D-Pad bits NEVER leak into Buttons 1..16, and standard BTN_GAMEPAD order holds
        val snap = ControllerSnapshot(
            buttonsMask = ControllerButtons.DPAD_UP or ControllerButtons.SOUTH or ControllerButtons.START or ControllerButtons.L3,
            leftX = 1f,
            rightTrigger = 0.8f
        )
        val report = BluetoothHidGamepadSpec.encodeReport(snap)
        assertNotNull(report)
        assertEquals(BluetoothHidGamepadSpec.REPORT_SIZE_BYTES, report.size)
        val btnMask = ByteBuffer.wrap(report, 0, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
        assertTrue("SOUTH must be bit 0", (btnMask and (1 shl 0)) != 0)
        assertTrue("RT digital must be bit 9", (btnMask and (1 shl 9)) != 0)
        assertTrue("START must be bit 11", (btnMask and (1 shl 11)) != 0)
        assertTrue("L3 must be bit 13", (btnMask and (1 shl 13)) != 0)
        assertEquals("Hat switch must report UP (0)", 0, report[2].toInt() and 0x0F)

        // Verify composite Desktop Mouse (Report ID 2) & Keyboard (Report ID 3) reports
        val mouse = BluetoothHidGamepadSpec.encodeMouseReport(0x01, 12, -8, 1)
        assertEquals(BluetoothHidGamepadSpec.MOUSE_REPORT_SIZE_BYTES, mouse.size)
        assertEquals(1, mouse[0].toInt())
        val key = BluetoothHidGamepadSpec.encodeKeyboardReport(
            BluetoothHidGamepadSpec.HID_MOD_LEFT_ALT,
            BluetoothHidGamepadSpec.HID_KEY_TAB
        )
        assertEquals(BluetoothHidGamepadSpec.KEYBOARD_REPORT_SIZE_BYTES, key.size)
        assertEquals(BluetoothHidGamepadSpec.HID_KEY_TAB, key[2].toInt())
    }

    @Test
    fun pingPongHmacAndDsuHandshakeAndPairingUri_validateCorrectly() {
        val key = BinaryProtocolCodec.deriveSessionKey("482910")
        val ts = 9876543210L
        val pong = BinaryProtocolCodec.encodePongPacket(ts, key)
        assertEquals(ts, BinaryProtocolCodec.decodePongPacket(pong, key))
        val badPong = pong.copyOf().also { it[6] = (it[6].toInt() xor 0x0F).toByte() }
        assertEquals(null, BinaryProtocolCodec.decodePongPacket(badPong, key))

        val verResp = CemuhookDsuCodec.buildVersionResponsePacket(0x54544F58)
        assertEquals(22, verResp.size)
        val portResp = CemuhookDsuCodec.buildPortInfoPacket(0x54544F58, slot = 0)
        assertEquals(32, portResp.size)

        val parsed = tech.ttox.c0nx0le.model.PairingUriCodec.parse("c0nx0le://192.168.1.42:55100?pin=482910")
        assertNotNull(parsed)
        assertEquals("192.168.1.42", parsed?.host)
        assertEquals(55100, parsed?.port)
        assertEquals("482910", parsed?.pin)
    }

    @Test
    fun gyroAndTiltInversionAndHorizonWrap_behaveDeterministically() {
        val (pNorm, yNorm, rNorm) = tech.ttox.c0nx0le.engine.GyroTransformMath.apply(
            filteredPitchRadS = 1.0f,
            filteredYawRadS = -2.0f,
            filteredRollRadS = 0.5f,
            sensitivity = 1.5f,
            invertPitch = false,
            invertYaw = false,
            invertRoll = false
        )
        assertEquals(1.5f, pNorm, 0.001f)
        assertEquals(-3.0f, yNorm, 0.001f)
        assertEquals(0.75f, rNorm, 0.001f)

        val (pInv, yInv, rInv) = tech.ttox.c0nx0le.engine.GyroTransformMath.apply(
            filteredPitchRadS = 1.0f,
            filteredYawRadS = -2.0f,
            filteredRollRadS = 0.5f,
            sensitivity = 1.5f,
            invertPitch = true,
            invertYaw = true,
            invertRoll = true
        )
        assertEquals(-1.5f, pInv, 0.001f)
        assertEquals(3.0f, yInv, 0.001f)
        assertEquals(-0.75f, rInv, 0.001f)

        // Opposite-direction tilt steering test
        val steerRightNormal = tech.ttox.c0nx0le.engine.TiltSteeringMath.computeSteering(25f, 45f, inverted = false)
        val steerRightInverted = tech.ttox.c0nx0le.engine.TiltSteeringMath.computeSteering(25f, 45f, inverted = true)
        assertTrue("Expected positive normal steer, got $steerRightNormal", steerRightNormal > 0.3f)
        assertEquals(-steerRightNormal, steerRightInverted, 0.0001f)

        // Horizon wrap across +/-180 boundary
        assertEquals(-170f, tech.ttox.c0nx0le.engine.TiltSteeringMath.wrapAngleDeg(190f), 0.01f)
        assertEquals(170f, tech.ttox.c0nx0le.engine.TiltSteeringMath.wrapAngleDeg(-190f), 0.01f)
    }

    @Test
    fun layoutProfile_roundTripsHandednessAndInversionSettings() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val profile = tech.ttox.c0nx0le.model.LayoutProfile(
            id = "southpaw_pro",
            name = "Southpaw Pro",
            genre = "FPS",
            handedness = tech.ttox.c0nx0le.model.HandednessMode.LEFT_HANDED,
            invertGyroPitch = true,
            invertGyroYaw = true,
            invertTiltSteering = true,
            mouseSensitivity = 2.15f
        )
        val encoded = json.encodeToString(tech.ttox.c0nx0le.model.LayoutProfile.serializer(), profile)
        val decoded = json.decodeFromString(tech.ttox.c0nx0le.model.LayoutProfile.serializer(), encoded)
        assertEquals(tech.ttox.c0nx0le.model.HandednessMode.LEFT_HANDED, decoded.handedness)
        assertTrue(decoded.invertGyroPitch)
        assertTrue(decoded.invertGyroYaw)
        assertTrue(decoded.invertTiltSteering)
        assertEquals(2.15f, decoded.mouseSensitivity, 0.001f)
    }
}
