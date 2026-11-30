/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Authenticated Binary Wire Codec, Cemuhook DSU v1001 Framer & Bluetooth HID Descriptor
 */
package tech.ttox.c0nx0le.transport

import tech.ttox.c0nx0le.model.ControllerButtons
import tech.ttox.c0nx0le.model.ControllerSnapshot
import tech.ttox.c0nx0le.model.EmulationTarget
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.zip.CRC32
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.roundToInt

object BinaryProtocolCodec {
    const val PACKET_SIZE_BYTES = 40
    const val PAYLOAD_SIZE_BYTES = 32
    const val HMAC_TAG_BYTES = 8
    const val MAGIC_0: Byte = 0x43 // 'C'
    const val MAGIC_1: Byte = 0x30 // '0'
    const val PROTOCOL_VERSION: Byte = 0x01
    const val PACKET_TYPE_INPUT: Byte = 0x10
    const val PACKET_TYPE_RUMBLE: Byte = 0x20
    const val PACKET_TYPE_PING: Byte = 0x30
    const val PACKET_TYPE_PONG: Byte = 0x31

    /**
     * Derives a 32-byte HMAC session key from the 6-digit pairing PIN + domain separator.
     */
    fun deriveSessionKey(pin: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("TTox.Tech::C0nX0le::v1::".toByteArray(Charsets.UTF_8))
        digest.update(pin.trim().toByteArray(Charsets.UTF_8))
        return digest.digest()
    }

    /**
     * Encodes ControllerSnapshot into a compact 40-byte frame (32B payload + 8B HMAC-SHA256 tag).
     */
    fun encodeInputFrame(
        snapshot: ControllerSnapshot,
        target: EmulationTarget,
        sessionKey: ByteArray
    ): ByteArray {
        val packet = ByteArray(PACKET_SIZE_BYTES)
        val buf = ByteBuffer.wrap(packet, 0, PAYLOAD_SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)

        buf.put(MAGIC_0)
        buf.put(MAGIC_1)
        buf.put(PROTOCOL_VERSION)
        val modeFlags = ((target.ordinal and 0x03) shl 4) or (PACKET_TYPE_INPUT.toInt() and 0x0F)
        buf.put(modeFlags.toByte())

        buf.putInt(snapshot.sequenceId)
        buf.putInt(snapshot.buttonsMask)

        buf.putShort(floatAxisToInt16(snapshot.leftX))
        buf.putShort(floatAxisToInt16(snapshot.leftY))
        buf.putShort(floatAxisToInt16(snapshot.rightX))
        buf.putShort(floatAxisToInt16(snapshot.rightY))

        buf.put(floatTriggerToUInt8(snapshot.leftTrigger))
        buf.put(floatTriggerToUInt8(snapshot.rightTrigger))

        // Gyro in deg/s scaled by 16 for compact int16 precision (range +/- 2047 deg/s)
        buf.putShort(radPerSecToScaledInt16(snapshot.gyroPitchRadS))
        buf.putShort(radPerSecToScaledInt16(snapshot.gyroYawRadS))
        buf.putShort(radPerSecToScaledInt16(snapshot.gyroRollRadS))

        buf.put((snapshot.touchpadX.coerceIn(0f, 1f) * 255f).roundToInt().toByte())
        buf.put((snapshot.touchpadY.coerceIn(0f, 1f) * 255f).roundToInt().toByte())
        val auxFlags = if (snapshot.touchpadActive) 0x01 else 0x00
        buf.put(auxFlags.toByte())
        buf.put(((snapshot.hingeAngleDeg / 180f).coerceIn(0f, 1f) * 255f).roundToInt().toByte())

        val tag = computeTruncatedHmac(packet, PAYLOAD_SIZE_BYTES, sessionKey)
        System.arraycopy(tag, 0, packet, PAYLOAD_SIZE_BYTES, HMAC_TAG_BYTES)
        return packet
    }

    /**
     * Verifies HMAC-SHA256 tag in constant time and checks monotonic replay window.
     */
    fun verifyFrameAuthenticity(
        packet: ByteArray,
        sessionKey: ByteArray,
        lastAcceptedSequence: Int = -1
    ): Boolean {
        if (packet.size < PACKET_SIZE_BYTES) return false
        if (packet[0] != MAGIC_0 || packet[1] != MAGIC_1 || packet[2] != PROTOCOL_VERSION) return false

        val expectedTag = computeTruncatedHmac(packet, PAYLOAD_SIZE_BYTES, sessionKey)
        val receivedTag = packet.copyOfRange(PAYLOAD_SIZE_BYTES, PACKET_SIZE_BYTES)
        if (!MessageDigest.isEqual(expectedTag, receivedTag)) return false

        val seq = ByteBuffer.wrap(packet, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        return seq > lastAcceptedSequence
    }

    /**
     * Decodes incoming PC rumble packet [C, 0, v1, 0x20, lowMotorU8, highMotorU8, ...].
     */
    fun decodeRumblePacket(packet: ByteArray, sessionKey: ByteArray): Pair<Float, Float>? {
        if (packet.size < 16) return null
        if (packet[0] != MAGIC_0 || packet[1] != MAGIC_1 || packet[3] != PACKET_TYPE_RUMBLE) return null
        val expected = computeTruncatedHmac(packet, 8, sessionKey)
        val received = packet.copyOfRange(8, 16)
        if (!MessageDigest.isEqual(expected, received)) return null
        val low = (packet[4].toInt() and 0xFF) / 255f
        val high = (packet[5].toInt() and 0xFF) / 255f
        return low to high
    }

    fun encodePingPacket(timestampNs: Long, sessionKey: ByteArray): ByteArray {
        val out = ByteArray(20)
        val buf = ByteBuffer.wrap(out, 0, 12).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(MAGIC_0)
        buf.put(MAGIC_1)
        buf.put(PROTOCOL_VERSION)
        buf.put(PACKET_TYPE_PING)
        buf.putLong(timestampNs)
        val tag = computeTruncatedHmac(out, 12, sessionKey)
        System.arraycopy(tag, 0, out, 12, HMAC_TAG_BYTES)
        return out
    }

    /**
     * Verifies and decodes an authenticated PC PONG packet [C, 0, v1, 0x31, timestampNs(8B), hmac(8B)].
     */
    fun decodePongPacket(packet: ByteArray, sessionKey: ByteArray): Long? {
        if (packet.size < 20) return null
        if (packet[0] != MAGIC_0 || packet[1] != MAGIC_1 || packet[2] != PROTOCOL_VERSION || packet[3] != PACKET_TYPE_PONG) {
            return null
        }
        val expected = computeTruncatedHmac(packet, 12, sessionKey)
        val received = packet.copyOfRange(12, 20)
        if (!MessageDigest.isEqual(expected, received)) return null
        return ByteBuffer.wrap(packet, 4, 8).order(ByteOrder.LITTLE_ENDIAN).long
    }

    fun encodePongPacket(timestampNs: Long, sessionKey: ByteArray): ByteArray {
        val out = ByteArray(20)
        val buf = ByteBuffer.wrap(out, 0, 12).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(MAGIC_0)
        buf.put(MAGIC_1)
        buf.put(PROTOCOL_VERSION)
        buf.put(PACKET_TYPE_PONG)
        buf.putLong(timestampNs)
        val tag = computeTruncatedHmac(out, 12, sessionKey)
        System.arraycopy(tag, 0, out, 12, HMAC_TAG_BYTES)
        return out
    }

    private fun computeTruncatedHmac(data: ByteArray, length: Int, key: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        mac.update(data, 0, length)
        return mac.doFinal().copyOfRange(0, HMAC_TAG_BYTES)
    }

    private fun floatAxisToInt16(v: Float): Short =
        (v.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()

    private fun floatTriggerToUInt8(v: Float): Byte =
        (v.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255).toByte()

    private fun radPerSecToScaledInt16(radS: Float): Short {
        val degS = Math.toDegrees(radS.toDouble())
        return (degS * 16.0).roundToInt().coerceIn(-32767, 32767).toShort()
    }
}

/**
 * Standard Cemuhook DualShock UDP (DSU) v1001 Packet Builder.
 * Directly consumable by Cemu, Dolphin, Yuzu/Ryujinx, Steam/DS4Windows on port 26760.
 */
object CemuhookDsuCodec {
    const val DEFAULT_DSU_PORT = 26760
    const val MSG_VERSION = 0x00100000
    const val MSG_PORT_INFO = 0x00100001
    const val MSG_PAD_DATA = 0x00100002

    fun parseClientMessageType(packet: ByteArray, length: Int): Int? {
        if (length < 20) return null
        if (packet[0] != 'D'.code.toByte() || packet[1] != 'S'.code.toByte() ||
            packet[2] != 'U'.code.toByte() || packet[3] != 'C'.code.toByte()
        ) return null
        return ByteBuffer.wrap(packet, 16, 4).order(ByteOrder.LITTLE_ENDIAN).int
    }

    /**
     * Replies to DSU client MSG_VERSION (0x00100000) handshake with protocol version 1001.
     */
    fun buildVersionResponsePacket(serverId: Int): ByteArray {
        val totalLen = 22
        val packet = ByteArray(totalLen)
        val buf = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)
        buf.put('D'.code.toByte()); buf.put('S'.code.toByte()); buf.put('U'.code.toByte()); buf.put('S'.code.toByte())
        buf.putShort(1001.toShort())
        buf.putShort((totalLen - 16).toShort())
        buf.putInt(0)
        buf.putInt(serverId)
        buf.putInt(MSG_VERSION)
        buf.putShort(1001.toShort())
        stampCrc32(packet)
        return packet
    }

    /**
     * Replies to DSU client MSG_PORT_INFO (0x00100001) reporting Slot 0 as connected Full-Gyro DS4/DS5.
     */
    fun buildPortInfoPacket(serverId: Int, slot: Int = 0, batteryByte: Byte = 0x05): ByteArray {
        val totalLen = 32
        val packet = ByteArray(totalLen)
        val buf = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)
        buf.put('D'.code.toByte()); buf.put('S'.code.toByte()); buf.put('U'.code.toByte()); buf.put('S'.code.toByte())
        buf.putShort(1001.toShort())
        buf.putShort((totalLen - 16).toShort())
        buf.putInt(0)
        buf.putInt(serverId)
        buf.putInt(MSG_PORT_INFO)
        buf.put(slot.toByte())
        buf.put(if (slot == 0) 2.toByte() else 0.toByte()) // Connected on slot 0
        buf.put(if (slot == 0) 2.toByte() else 0.toByte()) // Full gyro model
        buf.put(if (slot == 0) 2.toByte() else 0.toByte()) // Wireless connection
        if (slot == 0) {
            buf.put(byteArrayOf(0xC0.toByte(), 0x00, 0x54, 0x54, 0x4F, 0x58))
        } else {
            repeat(6) { buf.put(0.toByte()) }
        }
        buf.put(if (slot == 0) batteryByte else 0.toByte())
        buf.put(0.toByte()) // Trailing terminator byte
        stampCrc32(packet)
        return packet
    }

    fun buildControllerDataPacket(
        snapshot: ControllerSnapshot,
        serverId: Int,
        packetCounter: Int,
        batteryByte: Byte = 0x05 // Full battery
    ): ByteArray {
        val totalLen = 100
        val packet = ByteArray(totalLen)
        val buf = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)

        // Header (16 bytes): "DSUS", protocol 1001, length without header (84), CRC32 placeholder, serverId
        buf.put('D'.code.toByte())
        buf.put('S'.code.toByte())
        buf.put('U'.code.toByte())
        buf.put('S'.code.toByte())
        buf.putShort(1001.toShort())
        buf.putShort((totalLen - 16).toShort())
        buf.putInt(0) // CRC32 filled after body
        buf.putInt(serverId)

        // Message Type
        buf.putInt(MSG_PAD_DATA)

        // Slot metadata (12 bytes)
        buf.put(0.toByte()) // Slot 0
        buf.put(2.toByte()) // State: Connected
        buf.put(2.toByte()) // Model: Full Gyro (DS4/DS5)
        buf.put(2.toByte()) // Connection: Wi-Fi/BT
        // 6-byte synthetic local slot MAC
        buf.put(byteArrayOf(0xC0.toByte(), 0x00, 0x54, 0x54, 0x4F, 0x58))
        buf.put(batteryByte)
        buf.put(1.toByte()) // Is connected

        buf.putInt(packetCounter)

        // Buttons bitmask 1: D-Pad + Share/L3/R3/Options
        var b1 = 0
        if (has(snapshot.buttonsMask, ControllerButtons.SELECT)) b1 = b1 or 0x01
        if (has(snapshot.buttonsMask, ControllerButtons.L3)) b1 = b1 or 0x02
        if (has(snapshot.buttonsMask, ControllerButtons.R3)) b1 = b1 or 0x04
        if (has(snapshot.buttonsMask, ControllerButtons.START)) b1 = b1 or 0x08
        if (has(snapshot.buttonsMask, ControllerButtons.DPAD_UP)) b1 = b1 or 0x10
        if (has(snapshot.buttonsMask, ControllerButtons.DPAD_RIGHT)) b1 = b1 or 0x20
        if (has(snapshot.buttonsMask, ControllerButtons.DPAD_DOWN)) b1 = b1 or 0x40
        if (has(snapshot.buttonsMask, ControllerButtons.DPAD_LEFT)) b1 = b1 or 0x80
        buf.put(b1.toByte())

        // Buttons bitmask 2: L2/R2/L1/R1 + Triangle/Circle/Cross/Square
        var b2 = 0
        if (snapshot.leftTrigger > 0.2f) b2 = b2 or 0x01
        if (snapshot.rightTrigger > 0.2f) b2 = b2 or 0x02
        if (has(snapshot.buttonsMask, ControllerButtons.L1)) b2 = b2 or 0x04
        if (has(snapshot.buttonsMask, ControllerButtons.R1)) b2 = b2 or 0x08
        if (has(snapshot.buttonsMask, ControllerButtons.NORTH)) b2 = b2 or 0x10
        if (has(snapshot.buttonsMask, ControllerButtons.EAST)) b2 = b2 or 0x20
        if (has(snapshot.buttonsMask, ControllerButtons.SOUTH)) b2 = b2 or 0x40
        if (has(snapshot.buttonsMask, ControllerButtons.WEST)) b2 = b2 or 0x80
        buf.put(b2.toByte())

        buf.put(if (has(snapshot.buttonsMask, ControllerButtons.GUIDE)) 1 else 0)
        buf.put(if (has(snapshot.buttonsMask, ControllerButtons.TOUCHPAD_CLICK)) 1 else 0)

        // Sticks (0..255, centered at 128)
        buf.put(axisToUInt8Centered(snapshot.leftX))
        buf.put(axisToUInt8Centered(-snapshot.leftY))
        buf.put(axisToUInt8Centered(snapshot.rightX))
        buf.put(axisToUInt8Centered(-snapshot.rightY))

        // Analog D-Pad + Face + Bumpers (10 bytes) + Triggers (2 bytes)
        repeat(10) { buf.put(0.toByte()) }
        buf.put((snapshot.leftTrigger.coerceIn(0f, 1f) * 255f).roundToInt().toByte())
        buf.put((snapshot.rightTrigger.coerceIn(0f, 1f) * 255f).roundToInt().toByte())

        // Two touchpad points (12 bytes total)
        buf.put(if (snapshot.touchpadActive) 1 else 0)
        buf.put(0.toByte())
        buf.putShort((snapshot.touchpadX.coerceIn(0f, 1f) * 1919f).roundToInt().toShort())
        buf.putShort((snapshot.touchpadY.coerceIn(0f, 1f) * 941f).roundToInt().toShort())
        repeat(6) { buf.put(0.toByte()) }

        // Motion timestamp (microseconds)
        buf.putLong(snapshot.timestampMicros)

        // Accelerometer (G units) + Gyroscope (deg/s)
        buf.putFloat(snapshot.accelX / 9.81f)
        buf.putFloat(snapshot.accelY / 9.81f)
        buf.putFloat(snapshot.accelZ / 9.81f)
        buf.putFloat(Math.toDegrees(snapshot.gyroPitchRadS.toDouble()).toFloat())
        buf.putFloat(Math.toDegrees(snapshot.gyroYawRadS.toDouble()).toFloat())
        buf.putFloat(Math.toDegrees(snapshot.gyroRollRadS.toDouble()).toFloat())

        stampCrc32(packet)
        return packet
    }

    private fun stampCrc32(packet: ByteArray) {
        val crc = CRC32()
        crc.update(packet)
        ByteBuffer.wrap(packet, 8, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(crc.value.toInt())
    }

    private fun has(mask: Int, flag: Int): Boolean = (mask and flag) != 0

    private fun axisToUInt8Centered(v: Float): Byte =
        ((v.coerceIn(-1f, 1f) * 127f) + 128f).roundToInt().coerceIn(0, 255).toByte()
}

/**
 * Driverless Composite Bluetooth Classic HID Descriptor & Report Serializer:
 * - Report ID 1 (13B Input): Standardized Linux evdev / Steam / Xbox Gamepad
 *   (16 buttons aligned to BTN_SOUTH..BTN_THUMBR with zero D-Pad bit leakage,
 *   8-way Hat Switch, 4x 16-bit Analog Sticks, 2x 8-bit Analog Triggers)
 * - Report ID 2 (4B Input): Desktop Mouse (Buttons + Relative X/Y + Scroll Wheel)
 * - Report ID 3 (3B Input): Desktop Shortcut Keyboard (Modifiers + Keycode)
 * - Report ID 4 (2B Output): Dual-Motor Force Feedback Rumble [lowU8, highU8]
 */
object BluetoothHidGamepadSpec {
    const val REPORT_ID: Int = 1
    const val MOUSE_REPORT_ID: Int = 2
    const val KEYBOARD_REPORT_ID: Int = 3
    const val RUMBLE_OUTPUT_REPORT_ID: Int = 4
    const val REPORT_SIZE_BYTES: Int = 13
    const val MOUSE_REPORT_SIZE_BYTES: Int = 4
    const val KEYBOARD_REPORT_SIZE_BYTES: Int = 3

    // USB HID Keyboard usage IDs for quick desktop navigation
    const val HID_MOD_LEFT_ALT: Int = 0x04
    const val HID_MOD_LEFT_GUI: Int = 0x08
    const val HID_KEY_ENTER: Int = 0x28
    const val HID_KEY_ESC: Int = 0x29
    const val HID_KEY_TAB: Int = 0x2B
    const val HID_KEY_F11: Int = 0x44

    val DESCRIPTOR: ByteArray = byteArrayOf(
        // ── COLLECTION 1: STANDARD GAMEPAD (Report ID 1 Input + Report ID 4 Output Rumble) ──
        0x05, 0x01,             // Usage Page (Generic Desktop)
        0x09, 0x05,             // Usage (Game Pad)
        0xA1.toByte(), 0x01,    // Collection (Application)
        0x85.toByte(), 0x01,    //   Report ID (1)
        // 16 Buttons mapped strictly to Linux/Xbox BTN_GAMEPAD order (2 bytes)
        0x05, 0x09,             //   Usage Page (Button)
        0x19, 0x01,             //   Usage Minimum (Button 1)
        0x29, 0x10,             //   Usage Maximum (Button 16)
        0x15, 0x00,             //   Logical Minimum (0)
        0x25, 0x01,             //   Logical Maximum (1)
        0x75, 0x01,             //   Report Size (1)
        0x95.toByte(), 0x10,    //   Report Count (16)
        0x81.toByte(), 0x02,    //   Input (Data, Var, Abs)
        // 8-Way Hat Switch (4 bits + 4 bits padding = 1 byte)
        0x05, 0x01,             //   Usage Page (Generic Desktop)
        0x09, 0x39,             //   Usage (Hat switch)
        0x15, 0x00,             //   Logical Minimum (0)
        0x25, 0x07,             //   Logical Maximum (7)
        0x35, 0x00,             //   Physical Minimum (0)
        0x46, 0x3B, 0x01,       //   Physical Maximum (315)
        0x65, 0x14,             //   Unit (Eng Rot: Angular Pos)
        0x75, 0x04,             //   Report Size (4)
        0x95.toByte(), 0x01,    //   Report Count (1)
        0x81.toByte(), 0x42,    //   Input (Data, Var, Abs, Null)
        0x75, 0x04,             //   Report Size (4) padding
        0x95.toByte(), 0x01,
        0x81.toByte(), 0x03,    //   Input (Const)
        // 4x 16-bit Analog Sticks: X, Y, Z (Right X), Rz (Right Y) (8 bytes)
        0x05, 0x01,             //   Usage Page (Generic Desktop)
        0x09, 0x30,             //   Usage (X)
        0x09, 0x31,             //   Usage (Y)
        0x09, 0x32,             //   Usage (Z)
        0x09, 0x35,             //   Usage (Rz)
        0x16, 0x01, 0x80.toByte(), // Logical Minimum (-32767)
        0x26, 0xFF.toByte(), 0x7F, // Logical Maximum (32767)
        0x75, 0x10,             //   Report Size (16)
        0x95.toByte(), 0x04,    //   Report Count (4)
        0x81.toByte(), 0x02,    //   Input (Data, Var, Abs)
        // 2x 8-bit Analog Triggers: Rx (Left Trigger), Ry (Right Trigger) (2 bytes)
        0x09, 0x33,             //   Usage (Rx - Left Trigger)
        0x09, 0x34,             //   Usage (Ry - Right Trigger)
        0x15, 0x00,             //   Logical Minimum (0)
        0x26, 0xFF.toByte(), 0x00, // Logical Maximum (255)
        0x75, 0x08,             //   Report Size (8)
        0x95.toByte(), 0x02,    //   Report Count (2)
        0x81.toByte(), 0x02,    //   Input (Data, Var, Abs)
        // Rumble Output Report (Report ID 4: 2 bytes [lowMotor, highMotor])
        0x85.toByte(), 0x04,    //   Report ID (4)
        0x06, 0x00, 0xFF.toByte(), // Usage Page (Vendor Defined 0xFF00)
        0x09, 0x01,             //   Usage (Rumble Motors)
        0x15, 0x00,             //   Logical Minimum (0)
        0x26, 0xFF.toByte(), 0x00, // Logical Maximum (255)
        0x75, 0x08,             //   Report Size (8)
        0x95.toByte(), 0x02,    //   Report Count (2)
        0x91.toByte(), 0x02,    //   Output (Data, Var, Abs)
        0xC0.toByte(),          // End Collection (Gamepad)

        // ── COLLECTION 2: DESKTOP RELATIVE MOUSE (Report ID 2 — 4 bytes) ──
        0x05, 0x01,             // Usage Page (Generic Desktop)
        0x09, 0x02,             // Usage (Mouse)
        0xA1.toByte(), 0x01,    // Collection (Application)
        0x85.toByte(), 0x02,    //   Report ID (2)
        0x09, 0x01,             //   Usage (Pointer)
        0xA1.toByte(), 0x00,    //   Collection (Physical)
        0x05, 0x09,             //     Usage Page (Button)
        0x19, 0x01,             //     Usage Minimum (1)
        0x29, 0x03,             //     Usage Maximum (3)
        0x15, 0x00,             //     Logical Minimum (0)
        0x25, 0x01,             //     Logical Maximum (1)
        0x95.toByte(), 0x03,    //     Report Count (3)
        0x75, 0x01,             //     Report Size (1)
        0x81.toByte(), 0x02,    //     Input (Data, Var, Abs)
        0x95.toByte(), 0x01,    //     Report Count (1)
        0x75, 0x05,             //     Report Size (5) padding
        0x81.toByte(), 0x03,    //     Input (Const)
        0x05, 0x01,             //     Usage Page (Generic Desktop)
        0x09, 0x30,             //     Usage (X)
        0x09, 0x31,             //     Usage (Y)
        0x09, 0x38,             //     Usage (Wheel)
        0x15, 0x81.toByte(),    //     Logical Minimum (-127)
        0x25, 0x7F,             //     Logical Maximum (127)
        0x75, 0x08,             //     Report Size (8)
        0x95.toByte(), 0x03,    //     Report Count (3)
        0x81.toByte(), 0x06,    //     Input (Data, Var, Rel)
        0xC0.toByte(),          //   End Collection (Physical)
        0xC0.toByte(),          // End Collection (Mouse)

        // ── COLLECTION 3: DESKTOP SHORTCUT KEYBOARD (Report ID 3 — 3 bytes) ──
        0x05, 0x01,             // Usage Page (Generic Desktop)
        0x09, 0x06,             // Usage (Keyboard)
        0xA1.toByte(), 0x01,    // Collection (Application)
        0x85.toByte(), 0x03,    //   Report ID (3)
        0x05, 0x07,             //   Usage Page (Keyboard/Keypad)
        0x19, 0xE0.toByte(),    //   Usage Minimum (Left Control)
        0x29, 0xE7.toByte(),    //   Usage Maximum (Right GUI)
        0x15, 0x00,             //   Logical Minimum (0)
        0x25, 0x01,             //   Logical Maximum (1)
        0x75, 0x01,             //   Report Size (1)
        0x95.toByte(), 0x08,    //   Report Count (8)
        0x81.toByte(), 0x02,    //   Input (Data, Var, Abs) — Modifier byte
        0x95.toByte(), 0x01,    //   Report Count (1)
        0x75, 0x08,             //   Report Size (8) — Reserved byte
        0x81.toByte(), 0x03,    //   Input (Const)
        0x95.toByte(), 0x01,    //   Report Count (1)
        0x75, 0x08,             //   Report Size (8) — Single Keycode
        0x15, 0x00,             //   Logical Minimum (0)
        0x25, 0x65,             //   Logical Maximum (101)
        0x05, 0x07,             //   Usage Page (Keyboard/Keypad)
        0x19, 0x00,             //   Usage Minimum (0)
        0x29, 0x65,             //   Usage Maximum (101)
        0x81.toByte(), 0x00,    //   Input (Data, Array)
        0xC0.toByte()           // End Collection (Keyboard)
    )

    /**
     * Packs ControllerSnapshot buttons into the exact Linux hid-input / Steam / Xbox HID button layout:
     *  0: BTN_SOUTH (A/Cross)      1: BTN_EAST (B/Circle)     2: BTN_C (L4 Paddle)
     *  3: BTN_NORTH (X/Square)     4: BTN_WEST (Y/Triangle)   5: BTN_Z (R4 Paddle)
     *  6: BTN_TL (L1/LB)           7: BTN_TR (R1/RB)          8: BTN_TL2 (L2 Digital)
     *  9: BTN_TR2 (R2 Digital)    10: BTN_SELECT (View/Crt)  11: BTN_START (Menu/Opt)
     * 12: BTN_MODE (Guide/Home)   13: BTN_THUMBL (L3)        14: BTN_THUMBR (R3)
     * 15: Touchpad Click
     * D-Pad bits are strictly excluded here and emitted exclusively via the 8-way Hat Switch.
     */
    fun packStandardHidButtons(snapshot: ControllerSnapshot): Int {
        val m = snapshot.buttonsMask
        var hid = 0
        if ((m and ControllerButtons.SOUTH) != 0) hid = hid or (1 shl 0)
        if ((m and ControllerButtons.EAST) != 0) hid = hid or (1 shl 1)
        if ((m and ControllerButtons.L4_PADDLE) != 0) hid = hid or (1 shl 2)
        if ((m and ControllerButtons.WEST) != 0) hid = hid or (1 shl 3)
        if ((m and ControllerButtons.NORTH) != 0) hid = hid or (1 shl 4)
        if ((m and ControllerButtons.R4_PADDLE) != 0) hid = hid or (1 shl 5)
        if ((m and ControllerButtons.L1) != 0) hid = hid or (1 shl 6)
        if ((m and ControllerButtons.R1) != 0) hid = hid or (1 shl 7)
        if (snapshot.leftTrigger >= 0.5f) hid = hid or (1 shl 8)
        if (snapshot.rightTrigger >= 0.5f) hid = hid or (1 shl 9)
        if ((m and ControllerButtons.SELECT) != 0) hid = hid or (1 shl 10)
        if ((m and ControllerButtons.START) != 0) hid = hid or (1 shl 11)
        if ((m and ControllerButtons.GUIDE) != 0) hid = hid or (1 shl 12)
        if ((m and ControllerButtons.L3) != 0) hid = hid or (1 shl 13)
        if ((m and ControllerButtons.R3) != 0) hid = hid or (1 shl 14)
        if ((m and ControllerButtons.TOUCHPAD_CLICK) != 0) hid = hid or (1 shl 15)
        return hid
    }

    fun encodeReport(snapshot: ControllerSnapshot): ByteArray {
        val report = ByteArray(REPORT_SIZE_BYTES)
        val buf = ByteBuffer.wrap(report).order(ByteOrder.LITTLE_ENDIAN)

        buf.putShort((packStandardHidButtons(snapshot) and 0xFFFF).toShort())

        // Compute 8-way hat switch (8 = centered/null)
        val up = (snapshot.buttonsMask and ControllerButtons.DPAD_UP) != 0
        val down = (snapshot.buttonsMask and ControllerButtons.DPAD_DOWN) != 0
        val left = (snapshot.buttonsMask and ControllerButtons.DPAD_LEFT) != 0
        val right = (snapshot.buttonsMask and ControllerButtons.DPAD_RIGHT) != 0
        val hat = when {
            up && right -> 1
            right && down -> 3
            down && left -> 5
            left && up -> 7
            up -> 0
            right -> 2
            down -> 4
            left -> 6
            else -> 8
        }
        buf.put((hat and 0x0F).toByte())

        buf.putShort((snapshot.leftX.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
        buf.putShort((snapshot.leftY.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
        buf.putShort((snapshot.rightX.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
        buf.putShort((snapshot.rightY.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())

        buf.put((snapshot.leftTrigger.coerceIn(0f, 1f) * 255f).roundToInt().toByte())
        buf.put((snapshot.rightTrigger.coerceIn(0f, 1f) * 255f).roundToInt().toByte())
        return report
    }

    fun encodeMouseReport(buttonsMask: Int, deltaX: Int, deltaY: Int, wheel: Int = 0): ByteArray {
        return byteArrayOf(
            (buttonsMask and 0x07).toByte(),
            deltaX.coerceIn(-127, 127).toByte(),
            deltaY.coerceIn(-127, 127).toByte(),
            wheel.coerceIn(-127, 127).toByte()
        )
    }

    fun encodeKeyboardReport(modifierMask: Int, keycode: Int): ByteArray {
        return byteArrayOf(
            (modifierMask and 0xFF).toByte(),
            0x00,
            keycode.coerceIn(0, 0x65).toByte()
        )
    }

    fun decodeRumbleOutputReport(data: ByteArray?): Pair<Float, Float>? {
        if (data == null || data.size < 2) return null
        val low = (data[0].toInt() and 0xFF) / 255f
        val high = (data[1].toInt() and 0xFF) / 255f
        return low to high
    }
}
