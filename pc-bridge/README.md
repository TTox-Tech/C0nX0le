# C0nX0le-Bridge — Companion PC Receiver Daemon

> **Publisher:** [TTox.Tech](https://www.ttox.tech) • `contact@ttox.tech`  
> **Protocols:** C0nX0le Binary UDP v1 (40B + HMAC-SHA256) • Bidirectional `FF_RUMBLE` • Signed `PING`/`PONG` RTT • Avahi mDNS (`_c0nx0le._udp`)

---

## Linux (CachyOS / Arch / SteamOS / Ubuntu) — Zero `pip` Packages Required

`c0nx0le_bridge.py` talks directly to the Linux kernel's `/dev/uinput` interface using Python 3's standard library and exposes a native **Xbox 360 Virtual Controller** with **Force-Feedback Rumble**.

### 1. Run Immediately
```bash
sudo python3 pc-bridge/c0nx0le_bridge.py --pin 482910
```

### 2. Optional: Allow Non-Root `/dev/uinput` Access (Run Once)
```bash
sudo modprobe uinput
echo 'KERNEL=="uinput", MODE="0660", GROUP="input", OPTIONS+="static_node=uinput"' | sudo tee /etc/udev/rules.d/99-c0nx0le-uinput.rules
sudo usermod -aG input "$USER"
sudo udevadm control --reload-rules && sudo udevadm trigger
```
After re-logging in, run without `sudo`:
```bash
python3 pc-bridge/c0nx0le_bridge.py --pin 482910
```

### 3. Connect from C0nX0le on Android
- **Wi-Fi (200 Hz, ~2–3 ms):** Open **C0nX0le → Command Hub → Wi-Fi UDP + HMAC** → tap **mDNS SCAN** (or copy the `c0nx0le://...` URI printed in your terminal and tap **PASTE URI**) → tap **ESTABLISH UDP LINK**.
- **USB Wired / ADB Reverse (~1 ms):**
  ```bash
  adb reverse udp:55100 udp:55100
  ```
  Select **USB Wired Bridge (`127.0.0.1`)** in C0nX0le → tap **ESTABLISH USB LINK**.

### 4. Verify Live Input on Linux
- Terminal: `jstest /dev/input/js0`
- Browser: open `https://hardwaretester.com/gamepad` and press any button/stick (includes a live **Test Vibration** button that sends `FF_RUMBLE` back to your phone!).

---

## Windows (ViGEmBus)
1. Install [ViGEmBus Driver](https://github.com/nefarius/ViGEmBus/releases) and `pip install vgamepad`.
2. Run:
   ```powershell
   python pc-bridge\c0nx0le_bridge.py --pin 482910
   ```
