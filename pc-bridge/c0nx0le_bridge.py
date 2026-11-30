#!/usr/bin/env python3
"""
C0nX0le-Bridge — Zero-Dependency PC Receiver Daemon for C0nX0le by TTox.Tech
Website: https://www.ttox.tech | Contact: contact@ttox.tech

Receives 40-byte authenticated C0nX0le UDP v1 frames (32B payload + 8B HMAC-SHA256),
responds to PING/PONG RTT probes, translates game force-feedback rumble back to the phone,
and creates a native virtual Xbox 360 controller via:
  - Linux (CachyOS / Arch / SteamOS / Ubuntu): native kernel /dev/uinput (ZERO pip packages!)
  - Windows: optional `vgamepad` (ViGEmBus) backend
"""

import argparse
import hashlib
import hmac
import os
import platform
import select
import shutil
import signal
import socket
import struct
import subprocess
import sys
import threading
import time

# ── C0nX0le Wire Protocol v1 Constants ──
MAGIC_0 = 0x43  # 'C'
MAGIC_1 = 0x30  # '0'
PROTO_VER = 0x01
PKT_INPUT = 0x10
PKT_RUMBLE = 0x20
PKT_PING = 0x30
PKT_PONG = 0x31
HMAC_LEN = 8

# ControllerButtons bitmask (matches ControllerModels.kt)
BTN_SOUTH = 1 << 0
BTN_EAST = 1 << 1
BTN_WEST = 1 << 2
BTN_NORTH = 1 << 3
BTN_L1 = 1 << 4
BTN_R1 = 1 << 5
BTN_L3 = 1 << 6
BTN_R3 = 1 << 7
BTN_START = 1 << 8
BTN_SELECT = 1 << 9
BTN_GUIDE = 1 << 10
BTN_DPAD_UP = 1 << 11
BTN_DPAD_DOWN = 1 << 12
BTN_DPAD_LEFT = 1 << 13
BTN_DPAD_RIGHT = 1 << 14
BTN_L4 = 1 << 15
BTN_R4 = 1 << 16


def derive_session_key(pin: str) -> bytes:
    h = hashlib.sha256()
    h.update(b"TTox.Tech::C0nX0le::v1::")
    h.update(pin.strip().encode("utf-8"))
    return h.digest()


def compute_hmac(payload: bytes, key: bytes) -> bytes:
    return hmac.new(key, payload, hashlib.sha256).digest()[:HMAC_LEN]


def build_pong_packet(ts_ns: int, key: bytes) -> bytes:
    body = struct.pack("<BBBBQ", MAGIC_0, MAGIC_1, PROTO_VER, PKT_PONG, ts_ns)
    return body + compute_hmac(body, key)


def build_rumble_packet(low_u8: int, high_u8: int, key: bytes) -> bytes:
    body = struct.pack("<BBBBBBH", MAGIC_0, MAGIC_1, PROTO_VER, PKT_RUMBLE, low_u8 & 0xFF, high_u8 & 0xFF, 0)
    return body + compute_hmac(body, key)


def detect_lan_ip() -> str:
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except OSError:
        return "127.0.0.1"


# ── Linux Native /dev/uinput Xbox 360 Virtual Gamepad + Force-Feedback Rumble ──
class LinuxUinputGamepad:
    EV_SYN = 0x00
    EV_KEY = 0x01
    EV_ABS = 0x03
    EV_FF = 0x15
    EV_UINPUT = 0x0101
    SYN_REPORT = 0

    UI_FF_UPLOAD = 1
    UI_FF_ERASE = 2
    FF_RUMBLE = 0x50

    UI_SET_EVBIT = 0x40045564
    UI_SET_KEYBIT = 0x40045565
    UI_SET_ABSBIT = 0x40045567
    UI_SET_FFBIT = 0x4004556B
    UI_DEV_SETUP = 0x405C5503
    UI_ABS_SETUP = 0x401C5504
    UI_DEV_CREATE = 0x5501
    UI_DEV_DESTROY = 0x5502
    UI_BEGIN_FF_UPLOAD = 0xC06855C8
    UI_END_FF_UPLOAD = 0x406855C9
    UI_BEGIN_FF_ERASE = 0xC00C55CA
    UI_END_FF_ERASE = 0x400C55CB

    # Linux input-event-codes.h Xbox 360 codes
    KEY_MAP = [
        (BTN_SOUTH, 0x130),   # BTN_SOUTH (A)
        (BTN_EAST, 0x131),    # BTN_EAST (B)
        (BTN_WEST, 0x133),    # BTN_NORTH / X on Xbox 360 kernel driver
        (BTN_NORTH, 0x134),   # BTN_WEST / Y on Xbox 360 kernel driver
        (BTN_L1, 0x136),      # BTN_TL (LB)
        (BTN_R1, 0x137),      # BTN_TR (RB)
        (BTN_SELECT, 0x13A),  # BTN_SELECT (View)
        (BTN_START, 0x13B),   # BTN_START (Menu)
        (BTN_GUIDE, 0x13C),   # BTN_MODE (Guide)
        (BTN_L3, 0x13D),      # BTN_THUMBL
        (BTN_R3, 0x13E),      # BTN_THUMBR
    ]

    ABS_AXES = [
        (0x00, -32767, 32767, 16, 128),  # ABS_X
        (0x01, -32767, 32767, 16, 128),  # ABS_Y
        (0x03, -32767, 32767, 16, 128),  # ABS_RX
        (0x04, -32767, 32767, 16, 128),  # ABS_RY
        (0x02, 0, 255, 0, 0),            # ABS_Z  (Left Trigger)
        (0x05, 0, 255, 0, 0),            # ABS_RZ (Right Trigger)
        (0x10, -1, 1, 0, 0),             # ABS_HAT0X
        (0x11, -1, 1, 0, 0),             # ABS_HAT0Y
    ]

    def __init__(self, on_rumble):
        import fcntl
        self.fcntl = fcntl
        self.on_rumble = on_rumble
        self.ff_effects = {}
        self.running = True
        self.fd = os.open("/dev/uinput", os.O_RDWR | os.O_NONBLOCK)

        # Enable EV_KEY, EV_ABS, EV_FF
        fcntl.ioctl(self.fd, self.UI_SET_EVBIT, self.EV_KEY)
        fcntl.ioctl(self.fd, self.UI_SET_EVBIT, self.EV_ABS)
        fcntl.ioctl(self.fd, self.UI_SET_EVBIT, self.EV_FF)
        fcntl.ioctl(self.fd, self.UI_SET_FFBIT, self.FF_RUMBLE)

        for _, code in self.KEY_MAP:
            fcntl.ioctl(self.fd, self.UI_SET_KEYBIT, code)

        for code, mn, mx, fuzz, flat in self.ABS_AXES:
            fcntl.ioctl(self.fd, self.UI_SET_ABSBIT, code)
            abs_setup = struct.pack("<Hxx6i", code, 0, mn, mx, fuzz, flat, 0)
            fcntl.ioctl(self.fd, self.UI_ABS_SETUP, abs_setup)

        # Standard Microsoft X-Box 360 pad USB ID so Steam/Proton/SDL2 bind 1:1 immediately
        name_bytes = b"C0nX0le Virtual Xbox 360 Pad".ljust(80, b"\x00")[:80]
        dev_setup = struct.pack("<HHHH80sI", 0x03, 0x045E, 0x028E, 0x0114, name_bytes, 16)
        fcntl.ioctl(self.fd, self.UI_DEV_SETUP, dev_setup)
        fcntl.ioctl(self.fd, self.UI_DEV_CREATE)

        self.ff_thread = threading.Thread(target=self._ff_loop, daemon=True)
        self.ff_thread.start()

    def _emit(self, ev_type: int, code: int, value: int):
        ev = struct.pack("llHHi", 0, 0, ev_type, code, value)
        os.write(self.fd, ev)

    def update(self, mask: int, lx: int, ly: int, rx: int, ry: int, lt: int, rt: int):
        for bit, code in self.KEY_MAP:
            self._emit(self.EV_KEY, code, 1 if (mask & bit) else 0)

        hat_x = (-1 if (mask & BTN_DPAD_LEFT) else 0) + (1 if (mask & BTN_DPAD_RIGHT) else 0)
        hat_y = (-1 if (mask & BTN_DPAD_UP) else 0) + (1 if (mask & BTN_DPAD_DOWN) else 0)

        self._emit(self.EV_ABS, 0x00, lx)
        self._emit(self.EV_ABS, 0x01, ly)
        self._emit(self.EV_ABS, 0x03, rx)
        self._emit(self.EV_ABS, 0x04, ry)
        self._emit(self.EV_ABS, 0x02, lt)
        self._emit(self.EV_ABS, 0x05, rt)
        self._emit(self.EV_ABS, 0x10, hat_x)
        self._emit(self.EV_ABS, 0x11, hat_y)
        self._emit(self.EV_SYN, self.SYN_REPORT, 0)

    def _ff_loop(self):
        ev_size = struct.calcsize("llHHi")
        while self.running:
            try:
                r, _, _ = select.select([self.fd], [], [], 0.2)
                if not r:
                    continue
                raw = os.read(self.fd, ev_size)
                if len(raw) < ev_size:
                    continue
                _, _, ev_type, code, value = struct.unpack("llHHi", raw)
                if ev_type == self.EV_UINPUT and code == self.UI_FF_UPLOAD:
                    # struct uinput_ff_upload: request_id(I), retval(i), ff_effect(48B), old(48B) = 104B
                    buf = bytearray(104)
                    struct.pack_into("<I", buf, 0, value)
                    self.fcntl.ioctl(self.fd, self.UI_BEGIN_FF_UPLOAD, buf)
                    ff_type, eff_id = struct.unpack_from("<Hh", buf, 8)
                    if ff_type == self.FF_RUMBLE:
                        strong, weak = struct.unpack_from("<HH", buf, 8 + 24)
                        self.ff_effects[eff_id] = (strong >> 8, weak >> 8)
                    struct.pack_into("<i", buf, 4, 0)
                    self.fcntl.ioctl(self.fd, self.UI_END_FF_UPLOAD, buf)
                elif ev_type == self.EV_UINPUT and code == self.UI_FF_ERASE:
                    buf = bytearray(12)
                    struct.pack_into("<I", buf, 0, value)
                    self.fcntl.ioctl(self.fd, self.UI_BEGIN_FF_ERASE, buf)
                    eff_id = struct.unpack_from("<I", buf, 8)[0]
                    self.ff_effects.pop(eff_id, None)
                    struct.pack_into("<i", buf, 4, 0)
                    self.fcntl.ioctl(self.fd, self.UI_END_FF_ERASE, buf)
                elif ev_type == self.EV_FF:
                    if value > 0 and code in self.ff_effects:
                        low_u8, high_u8 = self.ff_effects[code]
                        self.on_rumble(low_u8, high_u8)
                    elif value == 0:
                        self.on_rumble(0, 0)
            except OSError:
                time.sleep(0.05)

    def close(self):
        self.running = False
        try:
            self.update(0, 0, 0, 0, 0, 0, 0)
            self.fcntl.ioctl(self.fd, self.UI_DEV_DESTROY)
        except OSError:
            pass
        try:
            os.close(self.fd)
        except OSError:
            pass


# ── Optional Windows ViGEmBus Backend (`pip install vgamepad`) ──
class WindowsViGEmGamepad:
    def __init__(self, on_rumble):
        import vgamepad as vg
        self.vg = vg
        self.pad = vg.VX360Gamepad()
        self.pad.register_notification(
            callback_function=lambda client, target, large, small, led, ud: on_rumble(large, small)
        )

    def update(self, mask: int, lx: int, ly: int, rx: int, ry: int, lt: int, rt: int):
        vg = self.vg
        btn_pairs = [
            (BTN_SOUTH, vg.XUSB_BUTTON.XUSB_GAMEPAD_A),
            (BTN_EAST, vg.XUSB_BUTTON.XUSB_GAMEPAD_B),
            (BTN_WEST, vg.XUSB_BUTTON.XUSB_GAMEPAD_X),
            (BTN_NORTH, vg.XUSB_BUTTON.XUSB_GAMEPAD_Y),
            (BTN_L1, vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_SHOULDER),
            (BTN_R1, vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_SHOULDER),
            (BTN_SELECT, vg.XUSB_BUTTON.XUSB_GAMEPAD_BACK),
            (BTN_START, vg.XUSB_BUTTON.XUSB_GAMEPAD_START),
            (BTN_GUIDE, vg.XUSB_BUTTON.XUSB_GAMEPAD_GUIDE),
            (BTN_L3, vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_THUMB),
            (BTN_R3, vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_THUMB),
            (BTN_DPAD_UP, vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_UP),
            (BTN_DPAD_DOWN, vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_DOWN),
            (BTN_DPAD_LEFT, vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_LEFT),
            (BTN_DPAD_RIGHT, vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_RIGHT),
        ]
        for bit, xbtn in btn_pairs:
            if mask & bit:
                self.pad.press_button(button=xbtn)
            else:
                self.pad.release_button(button=xbtn)
        self.pad.left_joystick(x_value=lx, y_value=-ly)
        self.pad.right_joystick(x_value=rx, y_value=-ry)
        self.pad.left_trigger(value=lt)
        self.pad.right_trigger(value=rt)
        self.pad.update()

    def close(self):
        self.pad.reset()
        self.pad.update()


def start_avahi_mdns(port: int, host_label: str):
    if not shutil.which("avahi-publish-service"):
        return None
    try:
        return subprocess.Popen(
            ["avahi-publish-service", host_label, "_c0nx0le._udp", str(port)],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
    except OSError:
        return None


def main():
    parser = argparse.ArgumentParser(description="C0nX0le-Bridge PC Receiver Daemon (TTox.Tech)")
    parser.add_argument("--port", type=int, default=55100, help="UDP listen port (default: 55100)")
    parser.add_argument("--pin", type=str, default="482910", help="6-digit HMAC-SHA256 pairing PIN")
    parser.add_argument("--name", type=str, default=socket.gethostname(), help="mDNS host name")
    args = parser.parse_args()

    session_key = derive_session_key(args.pin)
    lan_ip = detect_lan_ip()
    pair_uri = f"c0nx0le://{lan_ip}:{args.port}?pin={args.pin}"

    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    sock.bind(("0.0.0.0", args.port))
    sock.settimeout(0.5)

    last_client = [None]

    def send_rumble(low_u8: int, high_u8: int):
        addr = last_client[0]
        if addr is not None:
            try:
                sock.sendto(build_rumble_packet(low_u8, high_u8, session_key), addr)
            except OSError:
                pass

    sys_os = platform.system()
    if sys_os == "Linux":
        try:
            gamepad = LinuxUinputGamepad(on_rumble=send_rumble)
        except PermissionError:
            print("[ERROR] Permission denied opening /dev/uinput.")
            print("        Run with: sudo python3 pc-bridge/c0nx0le_bridge.py --pin", args.pin)
            print("        Or add udev rule (see pc-bridge/README.md).")
            sys.exit(1)
    elif sys_os == "Windows":
        gamepad = WindowsViGEmGamepad(on_rumble=send_rumble)
    else:
        print(f"[ERROR] Unsupported OS: {sys_os}. Supported: Linux (/dev/uinput) & Windows (ViGEmBus).")
        sys.exit(1)

    avahi_proc = start_avahi_mdns(args.port, args.name)

    print("================================================================")
    print("  C0nX0le-Bridge by TTox.Tech — 200Hz Zero-Trust PC Receiver")
    print("================================================================")
    print(f"  OS Backend   : {sys_os} Virtual Xbox 360 Controller + Rumble")
    print(f"  Listening    : 0.0.0.0:{args.port} (LAN IP: {lan_ip})")
    print(f"  Pairing PIN  : {args.pin}")
    print(f"  Quick-Pair   : {pair_uri}")
    print(f"  mDNS Service : {'ACTIVE (_c0nx0le._udp)' if avahi_proc else 'avahi-publish-service not found (use IP/URI)'}")
    print("  USB 1ms Mode : adb reverse udp:55100 udp:55100  (use 127.0.0.1)")
    print("================================================================")
    print("  Waiting for authenticated C0nX0le packets... (Ctrl+C to stop)")

    running = [True]
    def on_sigint(_sig, _frame):
        running[0] = False
    signal.signal(signal.SIGINT, on_sigint)
    signal.signal(signal.SIGTERM, on_sigint)

    last_seq = -1
    frames = 0
    bad_hmac = 0
    stat_ts = time.monotonic()

    try:
        while running[0]:
            try:
                data, addr = sock.recvfrom(128)
            except socket.timeout:
                continue

            if len(data) < 20 or data[0] != MAGIC_0 or data[1] != MAGIC_1 or data[2] != PROTO_VER:
                continue

            pkt_type = data[3]

            # 1. PING -> Signed PONG RTT Responder (20 bytes)
            if pkt_type == PKT_PING and len(data) >= 20:
                if hmac.compare_digest(compute_hmac(data[:12], session_key), data[12:20]):
                    ts_ns = struct.unpack_from("<Q", data, 4)[0]
                    sock.sendto(build_pong_packet(ts_ns, session_key), addr)
                    last_client[0] = addr
                else:
                    bad_hmac += 1
                continue

            # 2. INPUT Frame (40 bytes: 32B payload + 8B HMAC-SHA256)
            if (pkt_type & 0x0F) == (PKT_INPUT & 0x0F) and len(data) >= 40:
                if not hmac.compare_digest(compute_hmac(data[:32], session_key), data[32:40]):
                    bad_hmac += 1
                    continue

                seq, mask, lx, ly, rx, ry, lt, rt = struct.unpack_from("<IIhhhhBB", data, 4)
                # Allow sequence reset when phone reconnects (seq drops sharply)
                if seq <= last_seq and (last_seq - seq) < 50:
                    continue
                last_seq = seq
                last_client[0] = addr

                gamepad.update(mask, lx, ly, rx, ry, lt, rt)
                frames += 1

                now = time.monotonic()
                if now - stat_ts >= 1.0:
                    hz = frames / (now - stat_ts)
                    print(
                        f"\r  [LIVE] {addr[0]}:{addr[1]} | {hz:5.1f} Hz | "
                        f"L=({lx:6d},{ly:6d}) R=({rx:6d},{ry:6d}) LT={lt:3d} RT={rt:3d} BTN=0x{mask:05X}  ",
                        end="",
                        flush=True,
                    )
                    frames = 0
                    stat_ts = now
    finally:
        print("\n[C0nX0le-Bridge] Shutting down cleanly & centering virtual gamepad...")
        gamepad.close()
        sock.close()
        if avahi_proc is not None:
            avahi_proc.terminate()


if __name__ == "__main__":
    main()
