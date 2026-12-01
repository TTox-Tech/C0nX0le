# End-to-end input latency: phone as PC game controller (Bluetooth Classic HID and Wi-Fi UDP)

Method note: in this session WebFetch could not reach most primary hosts (android-developers.googleblog.com, dl.acm.org, dgp.toronto.edu, lore.kernel.org and gitlab.e.foundation were all blocked by DNS or proxy). The findings below come from search-result extracts of the cited pages, with the primary URL given where the extract named it. Treat any figure marked "(secondary)" as needing a check against the original paper before it goes into marketing copy.

## 1. Android touch latency (sampling, batching, unbuffered dispatch, measured tap-to-event)

### Takeaway
Touch sampling on the phone is not the bottleneck at 120-480 Hz: a 240 Hz digitizer is about 4.2 ms per sample. The real costs are vsync batching of MotionEvents and the rest of the OS pipeline. Measured total touch plus display latency on phones ranges from 35 to 140 ms, and the best kernel-level tap latency demonstrated is about 10 ms. `requestUnbufferedDispatch` removes the per-frame batching wait, so it is the most important single API for this app.

### Cited Findings
- **Batching.** `ACTION_MOVE` events "may batch together multiple movement samples within a single object". The current sample is read with `getX`/`getY` and older samples with `getHistoricalX`/`getHistoricalY`. Historical samples should be processed first and the current one last. — [MotionEvent API reference](https://developer.android.com/reference/android/view/MotionEvent)
- **Unbuffered dispatch.** `View.requestUnbufferedDispatch(MotionEvent)` asks the input system to stop batching and deliver touch events as soon as they are available, until the View receives the matching `ACTION_UP`. API 30 added an overload that takes an input source class. — [View.RequestUnbufferedDispatch (.NET binding of the Android API docs)](https://learn.microsoft.com/en-us/dotnet/api/android.views.view.requestunbuffereddispatch?view=net-android-37.0&viewFallbackFrom=xamarin-android-sdk-12); [MotionEvent reference](https://developer.android.com/reference/android/view/MotionEvent)
- **Effect in practice.** One developer reports that after calling `requestUnbufferedDispatch`, samples arrive at the digitizer rate instead of once per frame, which created a per-sample allocation hotspot in their recognizer. This is an anecdote, not a measurement. — [edgepad issue #3](https://github.com/akshit-bansal11/edgepad/issues/3)
- **WALT (Google).** WALT is a hardware latency timer that Google used for Nexus and Chromebook development. It syncs an external clock with the device to within 1 ms, which lets it measure input and output latency separately instead of only round trip. The parts cost under $50. It descends from QuickStep. — [Android Developers Blog, Apr 2016](https://android-developers.googleblog.com/2016/04/a-new-method-to-measure-touch-and-audio.html?hl=en); source code at [AOSP external/walt](https://android.googlesource.com/platform/external/walt/+/54e5573/pywalt/)
- **Measured phone totals (robot method, LaTARbot).** Total device latency (touch plus display) ranged from 35 to 140 ms across the tested smartphones. The device table includes a Pixel 6 Pro with 240 Hz touch sampling. Mean touch refresh was 138 Hz on Android and 108 Hz on iOS. — [PMC9918597 (BYOD cognitive testing / LaTARbot)](https://pmc.ncbi.nlm.nih.gov/articles/PMC9918597/)
- **Lower bound (kernel module, not Android).** Tap latency was as low as about 10 ms on an Asus ROG Phone II (240 Hz touch scan) and about 20 ms on an Asus ZenFone 6 (120 Hz scan), with a 60 Hz display. This shows how much latency the Android stack adds on top of the hardware. — [kdrag0n/touchpaint](https://github.com/kdrag0n/touchpaint)
- **Commercial touch screens in general.** Latency ranges from 50 to 200 ms (secondary statement in a 2024 arXiv paper). — [arXiv 2408.02525](https://arxiv.org/pdf/2408.02525)
- **Commercial devices** "present with latency up to 125 ms" (Jota et al. abstract). — [DBLP record of Jota et al. CHI 2013](https://dblp.uni-trier.de/rec/conf/chi/JotaNDW13.html)

### Inferences
- **Sampling period.** T_sample = 1/f: 8.3 ms at 120 Hz, 4.2 ms at 240 Hz, 2.1 ms at 480 Hz. The expected wait for a touch is about T/2, so 1-4 ms.
- **Batching cost.** Without unbuffered dispatch, MOVE events are aligned to the next vsync. That adds 0 to 1 frame (up to 16.7 ms at 60 Hz, 8.3 ms at 120 Hz), or about half a frame on average. Unbuffered dispatch removes this, so the app should call it in `onTouchEvent` on `ACTION_DOWN` and also consume historical samples.
- **Where our path starts.** Our app does not render the result on the phone. The phone-side latency that matters is touch-to-`MotionEvent`-handled-to-packet-sent, not touch-to-photon, which removes the display term from the 35-140 ms totals. A realistic phone-side cost is the digitizer and firmware time plus the kernel/InputDispatcher time plus our own handler time. The touchpaint result suggests about 10-20 ms is the floor at the kernel level for tap detection, because the digitizer firmware itself filters and debounces.

### Gaps
- There is no published per-stage split (digitizer, then kernel, then InputDispatcher, then app) for current Xiaomi, Oppo or Vivo devices at 240-480 Hz "game mode" sampling. WALT can measure this, but nothing in our results reports it.
- I could not confirm the Casiez et al. touch/mouse latency measurement paper details ("Looking through the eye of the mouse" is a mouse-latency paper, UIST 2017). No extract was obtained, so I report no numbers from it.

## 2. Bluetooth Classic HID (sniff, polling, QoS, Linux host, coexistence)

### Takeaway
Bluetooth Classic HID latency is dominated by the link's slot scheduling: sniff intervals or polling are multiples of 0.625 ms slots, and controllers commonly sit around 11.25 to 15 ms. Our best-effort QoS setting means we ask the host for nothing. Measured commercial Bluetooth gamepads come in at about 8-17 ms button-to-host, so a phone running as a HID device cannot honestly claim sub-5 ms.

### Cited Findings
- **Android's sniff cap for a gamepad.** An AOSP Bluetooth commit "Limit sniff mode for Nintendo Pro Controller to 11.25ms" caps sniff subrating latency at 18 slots × 0.625 ms = 11.25 ms. It was needed because the controller does not set its sniff interval dynamically. — [AOSP packages/modules/Bluetooth commit (e/OS mirror)](https://gitlab.e.foundation/e/os/android_packages_modules_bluetooth/-/commit/fdc6f0170986125d32e4183614cb89b4805700c4)
- **Sniff on Linux.** On the linux-bluetooth list, a maintainer said sniff mode "still allows for data transmission, just with a horrible latency". The reporter measured about 6-7 ms controller latency on a Raspberry Pi after tuning. — [lore.kernel.org thread "Reducing input latency/lag on connected game controllers (On Raspberry Pi)"](https://lore.kernel.org/all/1bd86cc7-8d20-ba15-0cbe-9bda5d3e2327@gmail.com/T/) (secondary: from search extract)
- **Typical HID interval on combo chips.** "Typical HID devices operate at 15 ms" over ACL. When 2.4 GHz Wi-Fi is on, "Wi-Fi might reject Bluetooth packets". A high-priority BT grant can take the antenna. — [arXiv 2112.05719 (Attacks on Wireless Coexistence, Broadcom/Cypress combo chips)](https://arxiv.org/pdf/2112.05719)
- **LE comparison points (context only; we use Classic).**
  - The HOGP connection interval must be 7.5-50 ms. — [TI SWRA715](https://www.ti.com/document-viewer/lit/html/SWRA715/GUID-3E3206EB-BACF-4F54-AEFE-0C98C5B25389)
  - Apple accepts down to 11.25 ms for BLE HID (vendor guidance, QA1931). — [Apple Developer Forums 796428](https://developer.apple.com/forums/thread/796428)
  - Core 6.2 Shorter Connection Intervals take the minimum from 7.5 ms down to 375 µs, enabling up to 2666 Hz report rates (vendor/SIG claim). — [Bluetooth SIG blog](https://www.bluetooth.com/blog/bluetooth-shorter-connection-intervals-paving-the-way-for-bluetooth-innovation); [SIG: Standardizing ultra-low latency HID](https://www.bluetooth.com/bluetooth-resources/standardizing-ultra-low-latency-hid-with-bluetooth-technology/)
  - Consumer hosts still often offer only 11.25 ms minimums. — [Nordic DevZone 127116](https://devzone.nordicsemi.com/f/nordic-q-a/127116/bluetooth-core-6-2-shorter-connection-intervals-availability-in-consumer-hardware)
- **`BluetoothHidDeviceAppQosSettings`.**
  - Fields: service type (default best effort), token rate (default 0), and latency (default MAX), plus a Builder. — [Android API reference](https://developer.android.com/reference/android/bluetooth/BluetoothHidDeviceAppQosSettings)
  - Constants: `SERVICE_NO_TRAFFIC=0`, `SERVICE_BEST_EFFORT=1`, `SERVICE_GUARANTEED=2`, `MAX=-1`. — [AOSP framework diff](https://android.googlesource.com/platform/frameworks/base/+/b3eeb859f7760785fee6d65fc0bad6ac27f7c614%5E2..b3eeb859f7760785fee6d65fc0bad6ac27f7c614/); [AOSP source android-9.0.0_r3](https://android.googlesource.com/platform/frameworks/base/+/android-9.0.0_r3/core/java/android/bluetooth/BluetoothHidDeviceAppQosSettings.java)
- **Measured Bluetooth gamepad latency (third-party benchmark site; method is button-to-PC software timing).**
  - Xbox Series controller: 6.50 ms USB, 7.21 ms dongle, 12.23 ms Bluetooth (May 2025 test). Another page lists 16.7 ms Bluetooth, so values vary by run and page.
  - DualSense Bluetooth: 8.1 ms on one page; 9.03 ms Bluetooth vs 7.81 ms USB on another.
  - Polling: DualSense over Bluetooth logged about 542-675 Hz and about 250 Hz over USB; Xbox stayed around 125 Hz.
  - Source: [Gamepadla DualSense vs Xbox](https://gamepadla.com/versus/sony-dualsense_vs_xbox-core-controller.html); [Gamepadla DualSense vs Elite 2](https://gamepadla.com/compare/sony-dualsense_vs_xbox-elite-series-2-controller.html)
- **Anecdotal end-to-end figure.** Xbox One controller at 38 ms wired and 46 ms Bluetooth end to end. The method is not described. — [DEV Community post](https://dev.to/konstantinusachev/how-to-measure-hardware-controller-lag-1427)
- **Coexistence mechanism (vendor docs).**
  - NXP combo chips use a hardware Packet Traffic Arbiter "on a per-packet basis", with firmware-static priorities. — [NXP AN14121](https://www.nxp.com/docs/en/application-note/AN14121.pdf)
  - In Silicon Labs PTA, the GRANT signal is asserted only when Wi-Fi is idle, and Wi-Fi TX can be pre-empted (aborted). — [Silicon Labs UG103.17](https://www.silabs.com/documents/public/user-guides/ug103-17-wi-fi-coexistence-fundamentals.pdf)

### Inferences
- **Latency model (per report).**
  L_BT ≈ T_queue(app→stack) + U(0, T_poll) + T_air(≈1-3 slots of 0.625 ms) + retransmissions·T_poll + T_host(hidp/uhid→evdev)
  - With T_poll = 11.25 ms: mean ≈ 5.6 ms wait plus a few ms of stack time, so about 7-10 ms mean and about 15 ms+ at p99. That matches the Gamepadla 8-17 ms range.
  - With 15 ms intervals: mean ≈ 7.5 ms wait.
- **Who controls the interval.** The phone is the HID device and typically the slave, and the PC host (BlueZ) usually decides sniff/link policy. Best-effort QoS with latency=MAX gives the host no hint. Setting `SERVICE_GUARANTEED` with an explicit latency (µs) and token rate in the L2CAP QoS might lead the host to choose a tighter interval. Whether BlueZ/hidp honors this is unverified (see Gaps), so it should be measured before relying on it.
- **Shared radio.** Phones use combo Wi-Fi/BT chips. Running the Wi-Fi UDP path and BT HID at the same time on 2.4 GHz will cause PTA arbitration and retries. Advise users to use 5 GHz Wi-Fi when using BT HID, or to use one transport at a time.

### Gaps
- I did not obtain primary text on how Linux `hidp` / BlueZ handles the L2CAP QoS (flow spec) from a HID device, or the default sniff parameters BlueZ requests for HID. A kernel/BlueZ source read is needed (net/bluetooth/hidp, `input.conf` options).
- The Bluetooth SIG HID Profile spec text (sniff/QoS recommendations) was not retrieved.
- I found no measurement of Android-phone-as-HID-device latency specifically.

## 3. Wi-Fi UDP: power save, low-latency lock, jitter, loop pacing

### Takeaway
`WIFI_MODE_FULL_LOW_LATENCY` is the right lock: the CDD requires that power save be disabled while it is held. It only works while the screen is on and the app is in the foreground. Uplink UDP (phone to PC) is not gated by DTIM, but the PC-to-phone direction (acks, pings, rumble) is, and so is the AP side. A `delay(5)` loop is "no earlier than" timing with kernel timer slack, so it will drift and burst. Better pacing is event-driven send-on-change plus a keepalive.

### Cited Findings
- **Low-latency lock semantics.** Added in API 29. "Wi-Fi will operate with a priority to achieve low latency". It is only active when connected to an AP. — [WifiManager API reference](https://developer.android.com/reference/android/net/wifi/WifiManager)
- **Lock conditions.** The lock is only active when the screen is on and the acquiring app is in the foreground. It can cost other performance. — [AOSP WifiManager.java (API 29 sources)](https://android.googlesource.com/platform/prebuilts/fullsdk/sources/android-29/+/refs/heads/androidx-sqlite-release/android/net/wifi/WifiManager.java)
- **CDD requirements.** Devices "MUST turn off Wi-Fi power save mode whenever an app acquires WIFI_MODE_FULL_HIGH_PERF lock or WIFI_MODE_FULL_LOW_LATENCY lock". Average round-trip latency under the low-latency lock must be lower than under HIGH_PERF (CDD 7.4.2 C-3-2). — [Android CDD 7.4 data connectivity](https://android.googlesource.com/platform/compatibility/cdd/+/refs/heads/master/7_hardware-compatibility/7_4_data-connectivity.md)
- **HIGH_PERF deprecated.** `WIFI_MODE_FULL_HIGH_PERF` was deprecated in API 34 and is auto-replaced by LOW_LATENCY because of power impact. — [WifiManager API reference](https://developer.android.com/reference/android/net/wifi/WifiManager)
- **DTIM mechanics.** In DTIM power save, clients can wake at any time for uplink ("latency of a few milliseconds"), but downlink is received only after DTIM beacons, which adds latency to downlink. — [Nordic nRF70 power-save docs](https://docs.nordicsemi.com/bundle/ncs-2.9.0/page/nrf/protocols/wifi/station_mode/powersave.html)
- **Beacon timing.** The beacon interval is typically 102.4 ms. A 2012 measurement study found it "always 100ms", with DTIM most commonly 1. — [Nordic power-save docs](https://developer.nordicsemi.com/nRF_Connect_SDK/doc/latest/nrf/working_with_nrf/nrf70/developing/powersave.html); [St Andrews GreenCom 2012 PSM study](https://sites.cs.st-andrews.ac.uk/people/snb6//papers/2012/greencom2012/greencom2012-tb2012.pdf)
- **Multicast is buffered until the next beacon.** DTIM "may significantly worsen determinism of multicast packet streams". This matters if discovery or broadcast is used. — [arXiv 2211.09165](https://arxiv.org/pdf/2211.09165)
- **Timer semantics.** Linux sleep/timer calls are "no earlier than". Kernel `fsleep()` allows up to 25% slack on the requested sleep. — [LKML timers patch v2 07/15](https://lkml.rescloud.iu.edu/2409.1/04212.html); [LKML 2003 kernel timer accuracy](https://lkml.rescloud.iu.edu/0304.3/1203.html); [LKML hrtimer effective timer slack](https://lkml.iu.edu/hypermail/linux/kernel/1103.1/02663.html)
- **Handler timing (dated anecdote).** One 2010 Nexus One test put `Handler.postDelayed` at about 100 ms best average accuracy. This is old and anecdotal. — [blog post](https://independantlyemployed.wordpress.com/2010/10/29/android-timer-tasks-and-sub-second-precision/)

### Inferences
- **Why `delay(5)` drifts.** The actual period = 5 ms + loop body + dispatcher wakeup + timer slack (Linux default timer slack for normal threads is 50 µs; Android may raise it for background cgroups). The error accumulates because each `delay` is relative. At a nominal 200 Hz, the real rate will be lower and jittery, for example 180-195 Hz with occasional multi-ms gaps when the CPU idles at low frequency. Fix: schedule against an absolute deadline (`next += 5 ms; delay(next - now)`) to stop cumulative drift. Better still, stop polling.
- **Better pacing.**
  1. Send on change, directly from the touch/sensor callback (unbuffered `MotionEvent`; `SensorEventListener` with `SENSOR_DELAY_FASTEST` or the `registerListener` sampling-period µs argument). This removes the expected 2.5 ms (T/2) sampling wait of a 200 Hz loop.
  2. Send a keepalive or full-state packet every 20-50 ms so the PC can detect loss and recover state.
  3. Include a sequence number and a phone monotonic timestamp in each packet, so the PC can measure jitter and loss.
  4. `Choreographer` frame callbacks align with vsync (8-16 ms), which is good for UI but worse than event-driven sending for input.
- **Wi-Fi path model.**
  L_WiFi ≈ T_stack(app→driver) + T_contention(CSMA/CA, other traffic) + T_air + T_AP-forward + T_PC-stack
  - On a quiet 5 GHz link with power save off, this is typically a few ms one-way.
  - Tails are set by contention and by the PC or AP side. The phone lock does not control AP-side buffering or the PC's Wi-Fi power save if the PC is on Wi-Fi.
- **The lock stops working off-screen.** If the user pockets the phone or turns off the screen, the lock goes inactive and latency can jump to DTIM-scale (about 100 ms+ on downlink).

### Gaps
- No primary measurement of home Wi-Fi jitter or p99 for smartphone UDP was retrieved. Measure our own (see section 5).
- Driver-level behavior of the LOW_LATENCY lock on MediaTek/Qualcomm Xiaomi and Oppo devices is unverified. Fora Soft (secondary) says it requires driver support.
- No current measurement of Kotlin coroutine `delay()` jitter on Android was found.

## 4. Human perception and performance thresholds

### Takeaway
For indirect input (a phone controlling a PC game is indirect), perception thresholds are about 55-96 ms. Performance effects in aiming tasks appear from about 41 ms of local latency, and improvements as small as 8.3 ms can be noticed. Getting from 30 ms to 25 ms matters less than avoiding 100 ms spikes; consistency (jitter) also matters.

### Cited Findings
- **Deber, Jota, Forlines and Wigdor, CHI 2015.** JND for dragging was 11 ms direct and 55 ms indirect. JND for tapping was 69 ms direct and 96 ms indirect. Recommended targets: below 40 ms direct and below 75 ms indirect. Latency improvements as small as 8.3 ms are noticeable, especially when dragging. — [Tactual Labs PDF of Deber et al. CHI 2015](https://www.tactuallabs.com/papers/howMuchFasterIsFastEnoughCHI15.pdf); [ResearchGate](https://www.researchgate.net/publication/300727714_How_Much_Faster_is_Fast_Enough)
- **Jota et al. CHI 2013.** Performance in direct-touch dragging and pointing degrades as latency increases, more so for small or far targets. Commercial devices measured up to 125 ms. — [DBLP](https://dblp.uni-trier.de/rec/conf/chi/JotaNDW13.html); [bibtex](https://bibtex.github.io/CHI-2013-JotaNDW.html). The commonly quoted "~1 ms perceivable for dragging" figure comes from the related Ng et al. 2012 work and was not verified here.
- **Ivkovic et al. CHI 2015.** Local latencies in the real-world range of 23-243 ms cause "significant and substantial degradation" in 3D aiming, "even for latencies as low as 41 ms". The effect is larger for faster targets. — [Ivkovic thesis 2017 (USask)](https://harvest.usask.ca/bitstream/10388/7707/1/IVKOVIC-THESIS-2017.pdf); [DBLP](https://dblp.dagstuhl.de/rec/conf/chi/IvkovicSGS15.html) (secondary extract)
- **Spjut et al. 2021.** Ivkovic's data shows diminishing returns below about 50 ms. — [arXiv 2105.10498](https://arxiv.org/pdf/2105.10498) (secondary)
- **Claypool genre thresholds.** About 100 ms for first-person avatar games, 500 ms for third-person, and 1000 ms for omnipresent (RTS). — [Raaen survey, "Latency Thresholds for Usability in Games"](https://scispace.com/pdf/latency-thresholds-for-usability-in-games-a-survey-2z25v3c4p7.pdf)
- **Thumbstick targeting.** In Claypool's thumbstick study, latency exponentially affects selection time, especially above 250 ms. — [Game Input with Delay (thumbstick)](https://www.researchgate.net/publication/326051753_Game_Input_with_Delay-Moving_Target_Selection_with_a_Game_Controller_Thumbstick)
- **Local latency by device.** Long et al. / Claypool CHI 2019, "Effects of Local Latency on Game Pointing Devices and Game Pointing Tasks". — [ACM full text](https://dl.acm.org/doi/fullHtml/10.1145/3290605.3300438) (not fetched; no numbers taken)
- **Skill-dependent degradation (driving study).** Average players decline from 50 ms; excellent drivers degrade sharply at 150 ms. — [WPI IQP report](http://web.cs.wpi.edu/~claypool/iqp/nvlatency-games-26/final-report.pdf) (secondary extract)
- **Latency variation (jitter) studied separately.** — [Schmid & Halbhuber 2023](https://epub.uni-regensburg.de/55003/1/schmid_halbhuber_latency_variation_2023.pdf) (not fetched; no numbers)

### Inferences
- Our link adds to an existing chain: game engine, render queue and display add tens of ms. The controller's added latency (phone touch to PC evdev) matters most relative to a wired gamepad baseline (about 6-8 ms per Gamepadla).
- A realistic goal is "added latency within about 10 ms of a Bluetooth gamepad".

### Gaps
- Full texts of Ivkovic and Long/Claypool were not fetched, so effect sizes per ms (regression slopes) are not reported here.

## 5. Practical measurement and a defensible marketing claim

### Takeaway
"Sub-5 ms" is not credible. The Bluetooth link alone has an expected scheduling wait of about 5.6 ms at an 11.25 ms interval, and the touch digitizer alone has 2-8 ms sample periods. Measure three segments separately (touch-to-send, send-to-evdev, end-to-end photon). Publish the median and p95 of the transport segment with the method described.

### Cited Findings
- **WALT.** Hardware clock sync to under 1 ms; separate input and output latency; under $50 in parts. — [Android Developers Blog](https://android-developers.googleblog.com/2016/04/a-new-method-to-measure-touch-and-audio.html?hl=en); [AOSP walt/pywalt](https://android.googlesource.com/platform/external/walt/+/54e5573/pywalt/)
- **LagBox (Univ. Regensburg).** Electrically triggers a button on an input device and measures time until the event arrives in the Linux kernel. Button codes come from `evtest`. — [PDA-UR/LagBox](https://github.com/PDA-UR/LagBox); [Regensburg input-device-latency project](https://hci.uni-regensburg.de/projects/input-device-latency)
- **Photo sensor end-to-end (YALMD).** A photo sensor on the display plus an LED marks the brightness change. — [Regensburg end-to-end latency project](https://hci.uni-regensburg.de/projects/end-to-end-latency); [paper PDF](https://epub.uni-regensburg.de/45570/1/yet-another-latency-measuring-device.pdf)
- **evdev timestamps.** Each `struct input_event` carries a kernel timestamp (sec, µsec). Use that timestamp rather than script-handling time, and use the `linux/input.h` struct size, which differs between 32- and 64-bit. — [keyboard-latency-tester](https://github.com/joelspadin/keyboard-latency-tester); [gist](https://gist.github.com/nfnty/f49435846e23b909ba166138d2571e1b)
- **Kernel-to-LED path.** kinx uses evdev and toggles Caps Lock as fast as possible to measure the kernel and USB path without X11 or Wayland. — [Stapelberg 2018](https://michael.stapelberg.ch/posts/2018-04-17-kinx-latency-measurement/)
- **EvLag (Claypool).** A Linux tool to add controlled input lag at the evdev level. Useful for A/B perception tests. — [WPI EvLag paper](https://web.cs.wpi.edu/~claypool/papers/evlag/paper-fixed.pdf)
- **Software-only testers miss display latency.** A photodiode plus oscilloscope, or a high-speed camera, is needed. — [gpadtester.net](https://gpadtester.net/?p=29868)
- **Photodiode or input-report timer for USB gamepads.** — [esp-usb-latency-test](https://awesome.ecosyste.ms/projects/github.com%2Ffinger563%2Fesp-usb-latency-test)

### Inferences (proposed protocol)
1. **Transport-only (cheapest, most relevant to the claim).**
   - Add a "latency probe" mode in the app. The phone toggles one button every 100 ms and logs `SystemClock.elapsedRealtimeNanos()` at send.
   - On CachyOS, run a small `python-evdev` script that records the `input_event` kernel timestamp for that button.
   - Sync clocks one of two ways: (a) an NTP-style UDP ping exchange, estimating offset θ = ((t1−t0)+(t2−t3))/2 with error ≤ RTT/2 (take min-RTT samples), or (b) a shared LED/photodiode event.
   - Report the median, p95, p99 and loss for BT HID and Wi-Fi UDP separately, with and without simultaneous 2.4 GHz Wi-Fi traffic.
2. **Round-trip sanity check.** The PC echoes each UDP packet. One-way ≈ RTT/2 only if the path is symmetric, which Wi-Fi is not (because of downlink DTIM), so use this as an upper bound, not a claim.
3. **Touch-to-evdev (end of the input chain).**
   - Film the finger and an on-PC indicator with a 240+ fps phone camera (about 4.2 ms resolution per frame), or use a WALT-like photodiode/conductive tap.
   - Light a big on-screen square or the keyboard LED on the evdev event to get the photon end.
   - 30+ trials per condition; report the median and IQR.
4. **Full end to end.** Same as step 3, but measure to the game frame with a high-speed camera or photodiode. Compare against a wired gamepad baseline in the same game to isolate added latency.

- **Back-of-envelope expectations to verify, not publish.**
  - Wi-Fi UDP, 5 GHz, power save off, event-driven send: phone touch-to-send about 10-25 ms (digitizer plus stack), then send-to-evdev about 2-6 ms median with tails of 10-30 ms+.
  - BT HID: send-to-evdev about 7-15 ms median.
- **Suggested marketing wording after measurement.** "Measured X ms median / Y ms p95 added transport latency over Wi-Fi (Z ms over Bluetooth), on [device, AP, PC], method: evdev timestamp vs. phone send timestamp." Fill X/Y/Z from data. Plausibly, "under 10 ms median over 5 GHz Wi-Fi" and "about 10-15 ms over Bluetooth" are achievable but must be measured. Avoid "sub-5 ms end-to-end" entirely.

### Gaps
- No measured data for our app exists. All targets above are inferences that require the protocol above.
- Not verified: the camera frame rates and evdev timestamp clock source (CLOCK_MONOTONIC by default, settable via `EVIOCSCLOCKID`). This comes from general Linux knowledge, not a source retrieved here.
