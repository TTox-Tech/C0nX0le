# Tilt Steering and IMU, Barometer, Magnetometer and Microphone Grip/Tap Sensing on Smartphones

> **How these notes were made:** Full-text fetches were blocked in this session. The hosts arxiv.org, research.google, jstage.jst.go.jp and mynkgoel.github.io did not resolve. Every finding below comes from search-engine excerpts of the primary pages: abstracts, lab pages, ResearchGate and ACM listings, and GitHub READMEs. No paper's full methods section was read. Equations marked "derived" are standard math, not cited claims. Our own thresholds (1.15x, 120 ms, 0.28 hPa, 38 µT) were **not found in any source**. Treat them as internal tuning values, not literature values.

## Q1. Tilt steering: roll computation, range, deadzone, recentering, filtering, and user studies

### Takeaway
On Android, compute steering roll from a rotation-vector sensor that does not use the magnetometer (GAME_ROTATION_VECTOR), remapped to the landscape display axes. Add a deadzone, a full-lock angle well below 90°, a center-weighted curve and an explicit recenter. Published tilt-vs-touch racing studies are few, small and mixed: none shows a clear performance win for tilt, and one CHI 2014 study found tilt not significantly more immersive than touch.

### Cited Findings
- `SensorManager.getOrientation()` returns values[0]=azimuth (rotation about Z), values[1]=pitch (about X), values[2]=roll (about Y), in device-natural axes. — [Android SensorManager reference (mirror)](https://www.oschina.net/uploads/doc/android_1_5_r2/reference/android/hardware/SensorManager.html)
- The rotation matrix needs `remapCoordinateSystem()` when the screen is physically rotated, as in landscape. The documentation's landscape example is `remapCoordinateSystem(inR, AXIS_Y, AXIS_MINUS_X, outR)`. The correct mapping depends on `Display.getRotation()` (ROTATION_90 and ROTATION_270 need different mappings). — [Android SensorManager reference](https://www.oschina.net/uploads/doc/android_1_5_r2/reference/android/hardware/SensorManager.html); [Google Codelab: sensor-based orientation](https://codelabs.developers.google.com/codelabs/advanced-android-training-sensor-orientation/index.html?index=../..advanced-android-training); [Android training: sensor-based orientation](https://google-developer-training.github.io/android-developer-advanced-course-practicals/unit-1-expand-the-user-experience/lesson-3-sensors/3-2-p-working-with-sensor-based-orientation/3-2-p-working-with-sensor-based-orientation.html)
- Android's developer guidance recommends `getRotationMatrix()` with `getOrientation()`, or the rotation-vector sensor, for accurate orientation. — [Android training: motion and position sensors](https://google-developer-training.github.io/android-developer-advanced-course-concepts/unit-1-expand-the-user-experience/lesson-3-sensors/3-2-c-motion-and-position-sensors/3-2-c-motion-and-position-sensors.html)
- NVIDIA's mobile accelerometer guidance also stresses mapping sensor axes to display rotation. Games that ignore display rotation steer incorrectly on devices whose natural orientation is landscape. — [NVIDIA GameWorks: Working with Accelerometer Data](https://docs.nvidia.com/gameworks/content/technologies/mobile/accelerometer_working_with_acc_data.htm); [Android Developers Blog, "One Screen Turn Deserves Another" (2010)](https://webarchive.library.unt.edu/web/20160706061529oe_/http://android-developers.blogspot.com/2010/09/one-screen-turn-deserves-another.html)
- Unity's default `Input.acceleration` mapping reaches full deflection only at 90° of tilt. Forum guidance says this is too much for racing games and recommends a smaller range plus calibration to a captured neutral. — [Unity Discussions: Input.acceleration calibration](https://forum.unity.com/threads/input-acceleration-calibration.317121/)
- One gyro and tilt input mapper (PadForge) has these parts:
  - a tilt deadzone subtracted *before* scaling;
  - a separate full-deflection angle, **25° by default**;
  - a response curve;
  - a "recenter" action that re-zeroes the resting grip.

  This is a practitioner reference, not a study. — [PadForge gyro docs](https://padforge.org/docs/guides/gyro/)
- An open-source Unity mobile racing port uses accelerometer tilt with manual recenter, deadzone filtering and a custom response curve. This is a single personal project. — [GitHub: unity-mobile-racing-port](https://github.com/ChristianJ1324/unity-mobile-racing-port)
- Phone tilt drifts slowly because of sensor bias. One vendor guide recommends re-zeroing. This is commercial help content. — [RojX blog](https://rojx.io/blog/how-to-use-phone-as-controller-for-pc)
- Racing-game analog-stick guidance suggests a deadzone of about 8–12% and a relaxed curve for fine low-range control. Larger inner deadzones mask noise but smother micro-corrections. This is for sticks, not phone tilt. — [PulseGeek: deadzones and sensitivity](https://pulsegeek.com/articles/configure-controller-deadzones-and-sensitivity/)
- Android 12+ (API 31+) caps motion-sensor rate at about **200 Hz** via `registerListener()` unless the app declares `HIGH_SAMPLING_RATE_SENSORS`. One measurement found SENSOR_DELAY_GAME gave about **52 Hz** for the accelerometer and gyroscope on Android 12. Some OEMs exceed the cap slightly (206 Hz on a OnePlus device). — [Godot proposals discussion quoting Android docs](https://github.com/godotengine/godot-proposals/discussions/7645); [Expo Sensors docs](https://docs.expo.dev/versions/latest/sdk/sensors/); [ARMOUR US (arXiv 2507.02177)](https://arxiv.org/html/2507.02177v1)
- **User studies:**
  - **Cairns et al., CHI 2014, "The Influence of Controllers on Immersion in Mobile Games".** The study used *Beach Buggy Blitz* and compared touch, tilt and "slip" controls, measuring immersion with IEQ. Slip differed significantly from touch. **Tilt was not significantly more immersive than touch.** The authors call the results "more complicated" than their earlier study. — [Li/Cairns CHI 2014 PDF](https://www-users.york.ac.uk/paul.cairns/pubs/Li_CHI2014.pdf)
  - **Earlier secondary summary (York University) of a Beach Buggy Blitz study.** It reported tilt produced higher immersion and better performance than touch, attributed to the natural steering-wheel mapping. I could not locate this primary study, and it conflicts with the CHI 2014 result above. — [York University (MacKenzie lab) page](https://www.yorku.ca/mack/ie2014.html); [IE2014 PDF](https://www.csit.carleton.ca/~rteather/pdfs/IE2014.pdf)
  - **Suhaib (2018), "Tilt or Touch? An Evaluation of Steering Control of Racing Game on Tablet or Smartphone".** Steering method did not statistically change race results. The authors acknowledge a very small sample. — [ResearchGate PDF](https://www.researchgate.net/profile/Muhammad-Suhaib-6/publication/328127724_Tilt_or_Touch_An_Evaluation_of_Steering_Control_of_Racing_Game_on_Tablet_or_Smartphone/links/5bd95e1492851c6b279b9df9/Tilt-or-Touch-An-Evaluation-of-Steering-Control-of-Racing-Game-on-Tablet-or-Smartphone.pdf)
  - **Teather and MacKenzie, tilt vs touch in non-racing games.** Tilt has a substantial learning effect and touch only a small one (Bit.Trip Beat study). Tilt can supplement touch in some control schemes. — [York: mhci2013h](https://www.yorku.ca/mack/mhci2013h.html); [EC2017 PDF](https://www.csit.carleton.ca/~rteather/pdfs/ec2017.pdf)
  - **Beach Buggy Blitz review.** A game review found the game "plays much better with the precision of touch controls". This is anecdotal. — [Gamezebo review](https://www.gamezebo.com/reviews/beach-buggy-blitz-review/)

### Inferences
- **Roll formulations (derived, not cited):**
  - **Gravity-only, landscape.** With the device's long axis horizontal, let `g = (gx, gy, gz)` be the low-passed accelerometer vector or the TYPE_GRAVITY output. Steering roll about the screen-normal axis is `roll = atan2(gy, gx)` or `atan2(-gx, gy)`, depending on ROTATION_90 vs ROTATION_270.
  - **Why use atan2.** atan2 avoids the asin singularity and works over the full ±180°.
  - **Pitch coupling.** If the player also pitches the phone toward the face, use `roll = atan2(g_lateral, sqrt(g_up² + g_normal²))`. This decouples steering from pitch so it does not collapse as the phone tips toward flat.
  - **Quaternion path.**
    1. Rotate the world-up vector into the device frame.
    2. Apply the same landscape remap.
    3. Take atan2 of the two in-screen-plane components.

    This is equivalent to the gravity path and has no Euler gimbal lock for the steering axis. The singularity only occurs when the phone lies flat (screen-plane gravity components → 0), so fade steering to 0 when `|g_inplane| < ~0.3 g`.
- **Sensor choice:**
  - Prefer GAME_ROTATION_VECTOR, which fuses accelerometer and gyroscope without the magnetometer. Its roll is gravity-referenced and drift-free, while its yaw is unreferenced, which steering doesn't need. It avoids magnetic disturbances, including from our own magnet-trigger feature and from phone speakers.
  - The fused output also rejects lateral acceleration better than raw accelerometer atan2, which matters in a moving car or under hand jerks.
  - Treat this as general Android knowledge; verify against the current Sensor docs.
- **Mapping (derived):**
  - Recommended mapping: `u = clamp((|θ| − θ_dz) / (θ_max − θ_dz), 0, 1)^γ · sign(θ)`.
  - Suggested starting values: θ_dz ≈ 2–3°, θ_max ≈ 25–35°, γ ≈ 1.3–1.8.
  - These are reasonable starting points consistent with the 25° default above and the "90° is too much" guidance. They are not values validated by a study.
  - Use an exponential deadzone (rescaled after subtraction) so there is no jump at the deadzone edge.
- **Filtering:**
  - A 1-pole low-pass at fc ≈ 5–8 Hz on roll adds about 20–30 ms of group delay at 100–200 Hz sampling.
  - A One-Euro filter (adaptive cutoff) is the standard way to trade jitter at rest against lag during fast motion.
  - The One-Euro filter is general HCI knowledge; it was not found in this session's searches.
- **Recentering:** Provide an explicit recenter button or gesture, plus an optional slow auto-recenter when |θ| < θ_dz for more than 2 s. Never auto-recenter while the player is holding a turn.
- **Product implication:** The evidence does not show tilt beats touch or a stick on performance. Tilt is worth offering as an option, but its quality hinges on low lag and a tunable range and curve. Because racing already works over BT HID, the main remaining risk is HID report latency on top of filter lag.

### Gaps
- Could not read full papers for completion times, lap times, sample sizes or simulator-sickness data. No source in this session reported motion-sickness outcomes for tilt steering.
- No peer-reviewed source gave a validated steering range or deadzone for phone tilt specifically.
- Could not fetch the official developer.android.com Sensor page for exact GAME_ROTATION_VECTOR wording.

## Q2. Back-tap detection (GripSense, Quick Tap, McGrath & Li, TapNet), features, and false positives

### Takeaway
**GripSense is not a back-tap detector.** It infers hand posture, and touch pressure or squeeze, by pulsing the vibration motor and measuring gyroscope damping. Naming our Z-impulse back-tap detector "GripSense" misattributes the citation. Production back-tap (Pixel Quick Tap / "Columbus") is ML-based on accelerometer plus gyroscope with per-form-factor models. The research literature (TapNet) says a Z-axis peak is a necessary but **not sufficient** tap signal. This supports our planar-ratio gating idea but implies threshold-only detection will have poor precision.

### Cited Findings
- **GripSense (Goel, Wobbrock, Patel, UIST 2012, pp. 545–554):** uses only built-in sensors. Reported results:
  - table vs in-hand: **99.67%** accuracy;
  - hand posture when in hand: **84.26%**;
  - three pressure levels: **95.1%**;
  - 10 participants.

  — [UW Ubicomp lab page](https://ubicomplab.cs.washington.edu/publications/gripsense/); [GripSense PDF (UW)](https://ubicomplab.cs.washington.edu/pdfs/gripsense.pdf); [researchr](https://researchr.org/publication/GoelWP12)
- **GripSense pressure mechanism:**
  - It pulses the vibration motor during a long-press and measures damping of the gyroscope signal. Greater thumb pressure dampens amplitude more.
  - Squeeze gestures performed best among grip inputs.
  - A follow-on patent describes classifying touches as light, medium or heavy using the gyroscope and vibration motor.

  — [GripSense PDF](https://ubicomplab.cs.washington.edu/pdfs/gripsense.pdf); [ResearchGate](https://www.researchgate.net/publication/262215129_GripSense_Using_built-in_sensors_to_detect_hand_posture_and_pressure_on_commodity_mobile_phones); [US10540083B2](https://patents.google.com/patent/US10540083)
- A 2025 follow-up shows the same vibrometric principle on a Pixel 4. Applied finger force changes the amplitude of high-frequency accelerometer and gyroscope signals during vibration. — [arXiv 2512.03186](https://arxiv.org/pdf/2512.03186)
- **McGrath & Li, UIST 2014, "Detecting Tapping Motion on the Side of Mobile Devices by Probabilistically Combining Hand Postures" (pp. 215–219):**
  - It detects taps on different *sides* of a phone using only built-in motion sensors.
  - It combines per-hand-posture models probabilistically.
  - Accuracy figures were not visible in the excerpts.

  — [Semantic Scholar](https://www.semanticscholar.org/paper/Detecting-tapping-motion-on-the-side-of-mobile-by-McGrath-Li/84c0e80e004c0bfe0a9c8167b3ee807c7f7e2435); [ResearchGate](https://www.researchgate.net/publication/301389126_Detecting_tapping_motion_on_the_side_of_mobile_devices_by_probabilistically_combining_hand_postures)
- **TapNet (Huang et al., CHI 2021, Google):**
  - The paper states that "a peak or valley in the z-axis output is a necessary (high recall) but not sufficient (low precision) signal" for a tap, so the authors use it only as a gating signal.
  - TapNet is a multi-task CNN with phone form factor as an auxiliary input.
  - Accuracy: **94.7%** for 4 gestures in leave-one-participant-out cross-validation, and **90.2%** for 11 gestures in participant-specific evaluation.
  - Dataset: **135,000 samples**.

  — [TapNet arXiv 2102.09087](https://arxiv.org/pdf/2102.09087); [ACM full text](https://dl.acm.org/doi/fullHtml/10.1145/3411764.3445626)
- **Pixel Quick Tap ("Columbus"):**
  - It is an ML model recognizing accelerometer and gyroscope patterns of two rapid back taps, with high-pass and low-pass pre-filtering.
  - It runs on the AP or on the low-power CHRE context hub (Pixel 4a 5G and later).
  - Google's TFLite models were trained per device (Pixel 3 XL, 4, 4 XL). The TapTap port ships **8 models for devices 5.7"–6.3"**, because accuracy depends on form factor.
  - An open-source AOSP reimplementation ships only empty dummy model files.

  — [XDA: Tap, Tap](https://www.xda-developers.com/tap-tap-brings-ios-14-android-11-back-tap-gesture-any-android-device/); [GitHub KieronQuinn/TapTap](https://github.com/KieronQuinn/TapTap); [GitHub crDroid ColumbusService](https://github.com/crdroidandroid/android_packages_apps_ColumbusService); [GitHub TheParasiteProject ColumbusService](https://github.com/TheParasiteProject/packages_apps_ColumbusService)
- Quick Tap reliability problems persisted until a late-2025 Pixel update, reportedly through recalibrated filters and confidence thresholds. This explanation is the outlet's speculation. — [Android Headlines, Dec 2025](https://www.androidheadlines.com/2025/12/android-16-qpr2-google-pixel-quick-tap-double-back-gesture-fix-update.html)
- Related work: Active Edge (CHI 2019, squeeze via edge strain sensing, Pixel 2); SwipeSense (2025, back-of-device swipes via IMU). — [Active Edge ACM](https://dl.acm.org/doi/abs/10.1145/3290605.3300504); [SwipeSense](https://dl.acm.org/doi/full/10.1145/3743734)
- TouchSpeaker (Li's group) reports **95.2%** accuracy using speakers plus accelerometer only. — [Springer](https://link.springer.com/article/10.1007/s11265-017-1302-2)

### Inferences
- **Citation fix:** the "GripSense" name belongs on a vibration-damping pressure or squeeze detector, not a Z-impulse back-tap detector. For back-tap, cite McGrath & Li 2014, TapNet 2021 and Pixel Quick Tap instead.
- **Rumble lockout:** our 120 ms lockout after rumble is the right idea, because GripSense shows vibration couples strongly into the gyroscope. The duration should, however, be tied to the actual rumble envelope plus ring-down, not a fixed constant.
- **Gameplay false positives:** gameplay involves constant grip motion and thumb impacts on the screen, so back taps and screen taps look similar in Z. Expect frequent false positives from:
  - hard thumb taps on the touchscreen;
  - controller rumble;
  - quick steering jerks.

  Mitigations (derived):
  1. Require a double tap within 150–400 ms, as Quick Tap does.
  2. Reject candidates that coincide with a touchscreen down-event within ±30 ms.
  3. Use a high-pass jerk feature (|Δa|/Δt) plus gyroscope agreement.
  4. Keep the planar-ratio filter, but treat it as a gate before a small classifier, not as the decision itself.
- **Sampling ceiling:** the 200 Hz cap limits impulse resolution. Tap impulses last about 10–20 ms, so 50 Hz (SENSOR_DELAY_GAME) is inadequate. Request SENSOR_DELAY_FASTEST and/or HIGH_SAMPLING_RATE_SENSORS.

### Gaps
- No source in this session gave false-positive-per-hour rates for back-tap during active gameplay or walking. The TapNet full text likely has false-positive data but could not be fetched.
- McGrath & Li accuracy numbers were not accessible.
- No published jerk or peak thresholds (in g or m/s³) for back-tap were found. Our 1.15x planar ratio has no literature basis found.

## Q3. Squeeze via barometer ("BaroTouch")

### Takeaway
**BaroTouch is real:** Takada et al., Journal of Information Processing 27 (2019) 106–115, University of Tsukuba. It senses **touch force on the screen or body of a sealed waterproof device**, not specifically a squeeze, though squeezing also raises internal pressure. Google published a parallel CHI 2019 paper on calibrated force estimation. Our ">0.28 hPa" threshold was **not found in any source**. Android limits the barometer to about 25 Hz, which caps responsiveness.

### Cited Findings
- **BaroTouch: A Technique for Touch Force Sensing Using a Waterproof Device's Built-in Barometer** (Takada et al., JIP vol. 27, pp. 106–115, 2019, DOI 10.2197/ipsjjip.27.106):
  - Touching an airtight device deforms the housing and changes the internal air pressure read by the barometer.
  - Force is computed by a simple pressure-to-force conversion with no ML.
  - 15 participants produced **2–6 force levels with >96% accuracy** on each of 2 smartphones and 1 smartwatch.
  - The effect varies with the device's airtightness.
  - A 2016 CHI extended abstract preceded it.

  — [ResearchGate (journal)](https://www.researchgate.net/publication/331106814_BaroTouch_A_Technique_for_Touch_Force_Sensing_Using_a_Waterproof_Device's_Built-in_Barometer); [CiNii](https://cir.nii.ac.jp/crid/1390001288122552832); [DOI](https://doi.org/10.2197/ipsjjip.27.106); [ResearchGate (CHI EA)](https://www.researchgate.net/publication/316613876_A_Technique_for_Touch_Force_Sensing_using_a_Waterproof_Device's_Built-in_Barometer); [Author page](http://rtakada.com/index-e.html)
- **"Estimating Touch Force with Barometric Pressure Sensors"** (Google, CHI 2019):
  - It uses the barometer together with ingress protection (IP sealing).
  - The pressure change is "uncontrolled" and needs a calibration model to map atmospheric and internal pressure to force.
  - It was tested on **4 commercial devices**, with sensitivity **below 1 N**.

  — [Google Research](https://research.google/pubs/estimating-touch-force-with-barometric-pressure-sensors/); [ResearchGate](https://www.researchgate.net/publication/332744830_Estimating_Touch_Force_with_Barometric_Pressure_Sensors)
- **"Barometers Can Hear, and Sense Finger Taps"** (Hafez, Nahid, Khabbazian; arXiv 2008.03872, later journal version 2026):
  - The Android API limits barometer sampling to **25 Hz**, although the LPS22HH chip supports 200 Hz.
  - At 25 Hz they detect touchscreen finger taps at nearly 100% accuracy, but throughput is capped at about 5 taps/s.
  - The effect requires ingress protection; otherwise internal pressure equalizes with the outside.

  — [ar5iv 2008.03872](https://ar5iv.labs.arxiv.org/html/2008.03872); [PMC journal version](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12819426/)
- An early hobbyist demonstration on a Sony Xperia Z3 Compact used barometer readings from screen presses to zoom and pan. The readings were rough, and the reporter expected it not to work on non-waterproof phones. — [Liliputing](https://liliputing.com/who-needs-force-touch-when-youve-got-a-barometer/)
- Waterproof barometer packaging uses vented or gel-membrane designs. Full hermetic sealing cuts off the external atmosphere, so the airtightness that makes BaroTouch work varies by design. — [Murata pressure sensor tech note](https://www.murata.com/en-us/products/sensor/pressure/overview/tech)

### Inferences
- **Confounds (derived physics, not cited):**
  - Altitude changes ambient pressure by about 0.12 hPa per metre near sea level. An elevator, stairs, or a car or train going through a tunnel, or even a door closing or an HVAC change in a room, can produce several tenths of a hPa within seconds.
  - Temperature: a sealed internal volume heats as the SoC warms during gaming. Pressure scales with absolute temperature (about 3.4 hPa per °C at 1013 hPa for a perfectly sealed volume). Real devices leak, so this becomes a slow drift.
  - **Use a high-pass or baseline-tracking detector**, for example a rise of more than X above a 1–3 s rolling baseline with a rise time under 300 ms, not an absolute threshold.
- **Leak decay:** the internal pressure equalizes over time, so a sustained squeeze decays. The detector should fire on onset and cannot reliably measure hold duration.
- **Latency:** 25 Hz gives a 40 ms sample period plus filtering, so expect at least 80–120 ms latency. That is acceptable for a nitro or handbrake toggle, but poor for anything rhythmic.
- **Conflict with gameplay:** heavy thumb presses on the touchscreen during play will also raise internal pressure. A squeeze will be hard to distinguish from aggressive screen presses.
- **Recommendation:** keep this as a lab experiment or opt-in feature, auto-disabled on devices without measurable seal response, with a per-device calibration step.

### Gaps
- No source excerpt gave actual pressure magnitudes (Pa per N) from BaroTouch or the Google paper, so our 0.28 hPa threshold cannot be checked against the literature.
- No data was found on false positives during gameplay, or on how IP68 seals age or degrade after repair.

## Q4. Magnet triggers (MagGetz)

### Takeaway
**MagGetz is real:** Hwang, Ahn, Wohn, *UIST '13*, DOI 10.1145/2501988.2501991. It is about **passive, user-customizable physical widgets (buttons, sliders, toggles) containing magnets, attached on or around the phone and sensed by the built-in magnetometer**. That is consistent with a magnet-trigger accessory. The ">38 µT field change" threshold is **not from any source found**. The magnetometer conflicts with any heading-dependent processing, so use GAME_ROTATION_VECTOR for steering.

### Cited Findings
- **MagGetz (Hwang, Ahn, Wohn, UIST 2013, St Andrews):**
  - "user-customizable passive control widgets … enable tangible interaction on and around mobile devices without requiring power or wireless connections".
  - The widgets are sensed by a single built-in magnetometer.
  - The paper includes a software toolkit and several applications.

  — [researchr](https://researchr.org/publication/HwangAW13-0); [Unpaywall/DOI](https://unpaywall.org/10.1145%2F2501988.2501991); [UIST 2013 slides](https://www.slideshare.net/romanticjay/uist2013-maggetz)
- Later work (MagneTrack, by Hwang and colleagues) describes MagGetz as continuous, simultaneous magnet tracking with one magnetometer. The field difference depends on the magnet–sensor distance. — [MagneTrack (ResearchGate)](https://researchgate.net/publication/354869056_MagneTrack_Magnetic_Field_Separation_Method_for_Continuous_and_Simultaneous_1-DOF_Tracking_of_Two-magnets)
- A magnet-based finger tracker (MagSurface) sampled the magnetometer at 100 Hz. Its dipole equations hold only when the distance exceeds the magnet's size, and participants noticed jitter at slow speeds. — [MagSurface arXiv 2105.00543](https://arxiv.org/html/2105.00543v1)
- Magnetic sensing is cited in later fabrication work (Mixels, UIST 2022) as an established input channel. — [Mixels](https://hcie.csail.mit.edu/research/mixels/mixels.html)

### Inferences
- **Threshold scaling:** Earth's field is about 25–65 µT (general knowledge, uncited here). A 38 µT threshold on |ΔB| relative to a rolling baseline is plausible for a small neodymium magnet within roughly 1–2 cm. The field falls off as 1/r³, so the threshold must scale with accessory geometry; a fixed constant is fragile.
- **Interference:**
  - The phone's own speaker magnet, vibration motor and wireless-charging coils.
  - Steel tables, laptops, and magnetic phone mounts or MagSafe-style rings.
  - Rotating the phone through Earth's field during steering changes the per-axis readings by up to ±2× the Earth's field. A **rotation-compensated** baseline is needed (rotate the expected Earth vector by the GAME_ROTATION_VECTOR quaternion and subtract), or use |B| magnitude, which is rotation-invariant apart from hard-iron offset.
- **Calibration side effects:** Android magnetometer auto-calibration may "learn away" a static magnet. Use TYPE_MAGNETIC_FIELD_UNCALIBRATED.
- **Rate:** the magnetometer rate is typically 50–100 Hz on phones (100 Hz in MagSurface), which is fine for a trigger.

### Gaps
- MagGetz evaluation figures (accuracy, sensing range, rates) were not accessible.
- No sources were found on false-trigger rates for magnet input during handheld gaming.

## Q5. Breath/puff switch via microphone

### Takeaway
No rigorous source was found on microphone-RMS puff switches as game input. Blow-acoustics biometrics papers report high accuracy on their own controlled datasets, but real-world noise robustness is undocumented. RMS-only detection is likely to false-trigger on speech, game audio, wind and handling noise.

### Cited Findings
- **BlowPrint (arXiv 2507.04126):** blow-acoustic user authentication at **99.35% accuracy, 0.42% false acceptance rate** on the authors' dataset. — [arXiv 2507.04126](https://arxiv.org/html/2507.04126)
- **BlowLive (arXiv 2606.25998):** **99.56%** blow-acoustic accuracy, plus liveness detection. — [arXiv 2606.25998](https://arxiv.org/pdf/2606.25998)
- **Smartphone audio distress detection:** reduced false alarms to about **1%** with negligible true-detection loss. This shows the false-alarm floor achievable for audio event detection. — [arXiv 2608.04176](https://arxiv.org/pdf/2608.04176)

### Inferences
- **Breath vs voice:** a puff is broadband, low-frequency-heavy (wind-noise-like) turbulence with no harmonic structure. A better feature set than RMS is:
  - low-band energy ratio (<500 Hz vs total);
  - spectral flatness;
  - absence of pitch;
  - onset rise time.

  Gating on these should cut false positives from speech and music (derived).
- **Game audio leakage:** the phone's own speaker can leak game audio into the mic. Use Android's AEC/VOICE_COMMUNICATION source, or disable the feature when the speaker is active.
- **Permissions:** this requires the RECORD_AUDIO permission and a persistent mic indicator, which is a privacy and UX cost.
- **Recommendation:** treat this as an accessibility or lab feature, not a core one.

### Gaps
- No primary HCI paper on breath or puff input (e.g., "BlowClick", Patel et al. Blui) was retrieved in this session. Accuracy and false-positive data for gameplay noise are missing.

## Q6. Core vs lab: which to keep, given gameplay false positives

### Takeaway
Keep **tilt steering** as core, with GAME_ROTATION_VECTOR, a landscape remap, deadzone, range, curve, recenter and adaptive filtering. Keep **back-tap** as an optional feature: double-tap only, with touch-coincidence rejection and rumble lockout. Move **barometer squeeze, magnet trigger and breath** to lab or experimental status with per-device calibration. Also fix the citation mislabels.

### Cited Findings
- Z-axis peaks give high recall but low precision for taps. — [TapNet](https://arxiv.org/pdf/2102.09087)
- Google ships back-tap only as a double tap with per-form-factor ML models, and it still needed late fixes. — [TapTap](https://github.com/KieronQuinn/TapTap); [Android Headlines](https://www.androidheadlines.com/2025/12/android-16-qpr2-google-pixel-quick-tap-double-back-gesture-fix-update.html)
- Barometer input is limited to 25 Hz, depends on the seal, and needs calibration. — [Barometers Can Hear](https://ar5iv.labs.arxiv.org/html/2008.03872); [Google CHI 2019](https://research.google/pubs/estimating-touch-force-with-barometric-pressure-sensors/); [BaroTouch](https://doi.org/10.2197/ipsjjip.27.106)
- Vibration strongly modulates gyroscope readings, which is the basis of GripSense. — [GripSense](https://ubicomplab.cs.washington.edu/pdfs/gripsense.pdf)

### Inferences
- **Citation audit for our docs:**
  - **GripSense: MISATTRIBUTED.** The real paper is about posture and pressure via motor-plus-gyroscope damping, not Z-axis back-tap impulses. Rename the detector (e.g., BackTapDetector) and cite McGrath & Li 2014 and TapNet 2021. Alternatively, reserve the GripSense name for an actual vibration-damping squeeze detector, which could be a better squeeze method than the barometer because it works on non-sealed phones (95.1% for 3 pressure levels).
  - **BaroTouch: VERIFIED as a real paper.** It is about touch *force* in sealed devices, of which squeeze is a variant. The 0.28 hPa threshold is unverified and ours.
  - **MagGetz: VERIFIED.** Our use for passive magnet accessories is consistent with the paper. The 38 µT threshold is unverified and ours.
- **Suggested ranking:**
  1. Tilt steering is core.
  2. Back-tap (double) is opt-in.
  3. Vibration-damping squeeze (true GripSense) and magnet triggers are experimental.
  4. Barometer squeeze and breath stay in the lab.

### Gaps
- No comparative false-positive data was found for any of these modalities during active racing gameplay. In-house logging will be needed: false triggers per minute across scripted drift-heavy sessions.
