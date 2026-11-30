# C0nX0le — Wire Protocol & HID Specification (`docs/PROTOCOL.md`)

**Publisher:** [TTox.Tech](https://www.ttox.tech) &nbsp;•&nbsp; **Contact:** `contact@ttox.tech` &nbsp;•&nbsp; **Source of Truth:** `BinaryProtocolCodec.kt`

This specification is implementer-ready for building custom PC receivers (Windows ViGEmBus, Linux `uinput`, macOS DriverKit) or debugging emulator motion feeds. All multi-byte fields use **Little-Endian** byte order.

---

## 1. C0nX0le Authenticated Binary UDP Protocol (v1)

### 1.1 Session Key Derivation (6-Digit Pairing PIN)
Both the Android client and the PC receiver derive a shared 32-byte HMAC key from a user-entered 6-digit PIN and fixed domain separator:

```text
sessionKey = SHA-256( UTF8("TTox.Tech::C0nX0le::v1::") || UTF8(pin.trim()) )
```

### 1.2 Packet Type Registry
| Constant | Hex | Direction | Total Size | Purpose |
| :--- | :---: | :---: | :---: | :--- |
| `PACKET_TYPE_INPUT` | `0x10` | Android → PC | **40 bytes** | 200 Hz full controller + 6-axis IMU + touchpad + hinge frame |
| `PACKET_TYPE_RUMBLE` | `0x20` | PC → Android | **16 bytes** | Bidirectional Xbox/DualSense dual-motor rumble command |
| `PACKET_TYPE_PING` | `0x30` | Android → PC | **20 bytes** | Authenticated nanosecond RTT probe |
| `PACKET_TYPE_PONG` | `0x31` | PC → Android | **20 bytes** | RTT echo response |

---

### 1.3 Input Frame Layout — 40 Bytes (`32B Payload + 8B HMAC Tag`)

```text
 0                   1                   2                   3
 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|   MAGIC 'C'   |   MAGIC '0'   |  VERSION 0x01 |  MODE_FLAGS   |  [0..3]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|                      sequenceId (uint32)                      |  [4..7]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|                     buttonsMask (uint32)                      |  [8..11]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|         leftX (int16)         |         leftY (int16)         |  [12..15]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|        rightX (int16)         |        rightY (int16)         |  [16..19]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|  leftTrig u8  | rightTrig u8  |       gyroPitch (int16)       |  [20..23]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|        gyroYaw (int16)        |       gyroRoll (int16)        |  [24..27]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|  touchX (u8)  |  touchY (u8)  | auxFlags (u8) | hingeAng (u8) |  [28..31]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|                HMAC-SHA256 Tag [0..3] (truncated)             |  [32..35]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|                HMAC-SHA256 Tag [4..7] (truncated)             |  [36..39]
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
```

| Byte Offset | Size | Type | Field | Encoding & Scaling |
| :---: | :---: | :---: | :--- | :--- |
| `0` | 1 | `u8` | `MAGIC_0` | Constant `0x43` (`'C'`) |
| `1` | 1 | `u8` | `MAGIC_1` | Constant `0x30` (`'0'`) |
| `2` | 1 | `u8` | `PROTOCOL_VERSION` | Constant `0x01` |
| `3` | 1 | `u8` | `modeFlags` | High nibble `(target.ordinal & 0x03) << 4`; low nibble `PACKET_TYPE_INPUT & 0x0F` |
| `4..7` | 4 | `i32` | `sequenceId` | Monotonically increasing frame counter (replay guard) |
| `8..11` | 4 | `u32` | `buttonsMask` | Bitmask of 20+ controller buttons (A/B/X/Y, D-Pad, L1/R1, L3/R3, Start/Select, Guide, Touchpad Click, L4/R4) |
| `12..13` | 2 | `i16` | `leftX` | `round(clamp(v, -1, 1) * 32767)` |
| `14..15` | 2 | `i16` | `leftY` | `round(clamp(v, -1, 1) * 32767)` |
| `16..17` | 2 | `i16` | `rightX` | `round(clamp(v, -1, 1) * 32767)` |
| `18..19` | 2 | `i16` | `rightY` | `round(clamp(v, -1, 1) * 32767)` |
| `20` | 1 | `u8` | `leftTrigger` | `round(clamp(v, 0, 1) * 255)` |
| `21` | 1 | `u8` | `rightTrigger` | `round(clamp(v, 0, 1) * 255)` |
| `22..23` | 2 | `i16` | `gyroPitch` | `deg/s × 16` (`±2047.9 °/s` full range at `0.0625 °/s` precision) |
| `24..25` | 2 | `i16` | `gyroYaw` | `deg/s × 16` |
| `26..27` | 2 | `i16` | `gyroRoll` | `deg/s × 16` |
| `28` | 1 | `u8` | `touchpadX` | Normalized `0..255` across touchpad width |
| `29` | 1 | `u8` | `touchpadY` | Normalized `0..255` across touchpad height |
| `30` | 1 | `u8` | `auxFlags` | Bit `0` (`0x01`) = `touchpadActive` |
| `31` | 1 | `u8` | `hingeAngle` | Foldable hinge angle mapped `(deg / 180.0) * 255` |
| `32..39` | 8 | `u8[8]` | `hmacTag` | First 8 bytes of `HMAC-SHA256(sessionKey, packet[0..31])` |

#### Receiver Verification Steps (Mandatory)
1. Check `len(packet) >= 40` and `packet[0..2] == [0x43, 0x30, 0x01]`.
2. Compute `expected = HMAC-SHA256(sessionKey, packet[0..31])[0..7]`.
3. Compare `expected` vs `packet[32..39]` in **constant time** (`hmac.compare_digest` / `MessageDigest.isEqual`).
4. Parse `seq = int32_le(packet[4..7])`; reject if `seq <= lastAcceptedSequence`.

---

### 1.4 Incoming PC Rumble Frame — 16 Bytes (`PC → Android`)
| Byte Offset | Size | Type | Field | Description |
| :---: | :---: | :---: | :--- | :--- |
| `0..2` | 3 | `u8[3]` | Header | `'C'`, `'0'`, `0x01` |
| `3` | 1 | `u8` | `packetType` | `0x20` (`PACKET_TYPE_RUMBLE`) |
| `4` | 1 | `u8` | `lowFreqMotor` | Heavy/left motor intensity (`0..255` → `0.0..1.0`) |
| `5` | 1 | `u8` | `highFreqMotor` | Light/right motor intensity (`0..255` → `0.0..1.0`) |
| `6..7` | 2 | `u8[2]` | Reserved | `0x00, 0x00` |
| `8..15` | 8 | `u8[8]` | `hmacTag` | First 8 bytes of `HMAC-SHA256(sessionKey, packet[0..7])` |

---

### 1.5 Authenticated RTT Ping Frame — 20 Bytes
| Byte Offset | Size | Type | Field | Description |
| :---: | :---: | :---: | :--- | :--- |
| `0..3` | 4 | `u8[4]` | Header | `'C'`, `'0'`, `0x01`, `0x30` (`PING`) |
| `4..11` | 8 | `i64` | `timestampNs` | Monotonic sender timestamp in nanoseconds |
| `12..19` | 8 | `u8[8]` | `hmacTag` | First 8 bytes of `HMAC-SHA256(sessionKey, packet[0..11])` |

---

### 1.6 Reference Receiver Verification Snippet (Python 3)
```python
import hashlib, hmac, struct

def derive_key(pin: str) -> bytes:
    return hashlib.sha256(f"TTox.Tech::C0nX0le::v1::{pin.strip()}".encode()).digest()

def parse_input_frame(packet: bytes, key: bytes, last_seq: int = -1):
    if len(packet) < 40 or packet[:3] != b"C0\x01":
        return None
    expected = hmac.new(key, packet[:32], hashlib.sha256).digest()[:8]
    if not hmac.compare_digest(expected, packet[32:40]):
        return None
    seq, buttons, lx, ly, rx, ry, lt, rt, gp, gy, gr, tx, ty, aux, hinge = struct.unpack_from(
        "<IIhhhhBBhhhBBBB", packet, 4
    )
    if seq <= last_seq:
        return None
    return {
        "seq": seq, "buttons": buttons,
        "sticks": (lx / 32767.0, ly / 32767.0, rx / 32767.0, ry / 32767.0),
        "triggers": (lt / 255.0, rt / 255.0),
        "gyro_deg_s": (gp / 16.0, gy / 16.0, gr / 16.0),
        "touch": (tx / 255.0, ty / 255.0, bool(aux & 0x01)),
        "hinge_deg": (hinge / 255.0) * 180.0,
    }
```

---

## 2. Cemuhook DualShock UDP (DSU v1001) Motion Server (`:26760`)

C0nX0le implements standard **Cemuhook DSUS v1001** (`CemuhookDsuCodec`), enabling zero-driver motion & gamepad input on **Cemu, Dolphin, Yuzu/Ryujinx, Steam Input, and DS4Windows**:

| Offset | Size | Field | Value |
| :---: | :---: | :--- | :--- |
| `0..3` | 4 | Magic | `"DSUS"` |
| `4..5` | 2 | Protocol Version | `1001` (`uint16_le`) |
| `6..7` | 2 | Payload Length | `84` (`totalLen - 16`) |
| `8..11` | 4 | CRC32 | IEEE 802.3 CRC32 over all 100 bytes (computed with bytes `8..11` zeroed) |
| `12..15` | 4 | Server ID | Random 32-bit session server ID |
| `16..19` | 4 | Message Type | `0x00100002` (`MSG_PAD_DATA`) |
| `20..31` | 12 | Slot Metadata | Slot `0`, Connected (`2`), Full Gyro (`2`), Wi-Fi/BT (`2`), synthetic MAC `C0:00:54:54:4F:58` (`"TTOX"`), Battery (`0x05`), Connected (`1`) |
| `32..35` | 4 | Packet Counter | Monotonic `uint32_le` |
| `36..39` | 4 | Digital Buttons | Bitmask 1 (D-Pad/Select/Start/L3/R3), Bitmask 2 (L2/R2/L1/R1/Face), Home, Touchpad Click |
| `40..43` | 4 | Analog Sticks | `LX, -LY, RX, -RY` (`uint8` centered at `128`) |
| `44..55` | 12 | Analog Buttons + Triggers | 10B button pressure + 2B `L2/R2` (`0..255`) |
| `56..67` | 12 | Touchpad (2 points) | Point 0 active/id + `X (0..1919)`, `Y (0..941)` + Point 1 zeroed |
| `68..75` | 8 | Motion Timestamp | Microseconds (`int64_le`) |
| `76..87` | 12 | Accelerometer | `accelX/9.81, accelY/9.81, accelZ/9.81` (`float32_le`, in G) |
| `88..99` | 12 | Gyroscope | `pitch, yaw, roll` (`float32_le`, in `deg/s`) |

---

## 3. Bluetooth Classic HID Gamepad Spec (`BluetoothHidGamepadSpec`)

Exposed via Android `BluetoothHidDevice` (`API 28+`) with **Report ID `1`** and **13-byte** payload — zero drivers required on Windows, Linux, macOS, and Steam Deck:

| Byte Offset | Size | HID Usage | Range / Format |
| :---: | :---: | :--- | :--- |
| `0..1` | 2 | Buttons `1..16` | 16-bit button bitmask (`uint16_le`) |
| `2` | 1 | Hat Switch (D-Pad) | Low nibble: `0=N, 1=NE, 2=E, 3=SE, 4=S, 5=SW, 6=W, 7=NW, 8=Null/Center`; high nibble 4-bit padding |
| `3..4` | 2 | Left Stick `X` (`0x30`) | `int16_le` (`-32767..32767`) |
| `5..6` | 2 | Left Stick `Y` (`0x31`) | `int16_le` (`-32767..32767`) |
| `7..8` | 2 | Right Stick `Z` (`0x32`) | `int16_le` (`-32767..32767`) |
| `9..10` | 2 | Right Stick `Rz` (`0x35`) | `int16_le` (`-32767..32767`) |
| `11` | 1 | Left Trigger `Rx` (`0x33`) | `uint8` (`0..255`) |
| `12` | 1 | Right Trigger `Ry` (`0x34`) | `uint8` (`0..255`) |

---

<sub>Copyright © **TTox.Tech** — [www.ttox.tech](https://www.ttox.tech) | `contact@ttox.tech`</sub>
