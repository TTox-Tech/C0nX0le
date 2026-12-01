# Virtual Touch Sticks, Deadzones, Response Curves, Touch Targets and Thumb Ergonomics (Landscape Phone-as-Controller)

Research constraint note: in this session www.gamedeveloper.com, research.google.com and web.archive.org could not be reached (network allowlist). Facts from those pages come from search-engine summaries, not full-text reads, and are marked "(via search summary)". The Minimuino GitHub README was read in full. The FFitts equation could not be checked against the PDF; it is marked UNVERIFIED.

Source types: [PEER] = peer-reviewed; [BLOG] = developer blog or README; [GUIDE] = platform guideline; [PATENT] = patent text (a design claim, not evidence).

---

## 1. Deadzone shapes (axial, radial, scaled radial, sloped, hybrid), anti-deadzone, outer deadzone

### Takeaway
Use **scaled radial** as the default inner deadzone, with an **outer saturation ring**. Add **hybrid** (scaled radial, then sloped scaled axial) only for actions that benefit from snapping to cardinal axes, such as menus or 2D platformers. A virtual stick has no mechanical drift, so its inner deadzone exists only to absorb touch jitter and the tiny accidental move when the finger lands. It can be much smaller than a physical stick's 0.2–0.25. Your "anti-deadzone" stage is the right tool for cancelling a *target game's* deadzone when the output goes to a host as an emulated XInput or DS4 pad.

### Cited Findings
- **Notation** (Minimuino): stick vector v=(x,y), each component in [-1,1]; d = deadzone. — [BLOG] [Minimuino/thumbstick-deadzones README](https://github.com/Minimuino/thumbstick-deadzones)
- **Axial:** x' = 0 if |x|<d else x, and the same for y, each axis independently. Produces a "snap to grid" effect. Fine for pure horizontal or vertical motion; feels bad at low input and in 3D. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)
- **Radial:** v' = 0 if |v|<d else v. Fixes the axis snapping because it tests the whole vector's magnitude — [BLOG] [Sutphin, "Doing Thumbstick Dead Zones Right" (via search summary)](https://www.gamedeveloper.com/disciplines/doing-thumbstick-dead-zones-right). It loses precision, though: output jumps from 0 to at least d — [Minimuino](https://github.com/Minimuino/thumbstick-deadzones). A user report puts it this way: with a 20% deadzone, "once you exit the dead zone, the output value of the thumbstick immediately jumps to 20%" — [forum] [Steam community thread](https://steamcommunity.com/app/1675200/discussions/2/3761104682792152736).
- **Scaled radial (Sutphin's recommendation):** v' = 0 if |v|<d; otherwise v' = (v/|v|)·(|v|−d)/(1−d). Code form: `stickInput.normalized * ((stickInput.magnitude - deadzone) / (1 - deadzone))`. Output starts at zero at the deadzone edge, which removes the discontinuity. — [BLOG] [Sutphin via search summary](https://www.gamedeveloper.com/disciplines/doing-thumbstick-dead-zones-right); [Minimuino](https://github.com/Minimuino/thumbstick-deadzones) (`map_range(mag, d, 1, 0, 1)`)
- Sutphin notes that a plain radial deadzone "should be perfectly suitable" for twin-stick shooters. A separate dual-stick article calls elaborate scaled-gradient models possible overkill for some games. — [BLOG] [Sutphin via search summary](https://www.gamedeveloper.com/disciplines/doing-thumbstick-dead-zones-right); [Game Developer, "Everything I learned about dual-stick shooter controls" (via search summary)](https://gamedeveloper.com/design/everything-i-learned-about-dual-stick-shooter-controls)
- **Sloped axial:** d_x = d·|y|, d_y = d·|x|, then axial zeroing with those thresholds. The X deadzone grows when the stick is near vertical, which makes pure vertical input easier. It stays small near center, so there is no snap-to-grid there. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)
- **Sloped scaled axial:** x' = sign(x)·(|x|−d_x)/(1−d_x) if |x|>d_x else 0, and the same for y. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)
- **Hybrid (Minimuino's general recommendation):** (1) if |v|<d return 0; (2) apply scaled radial; (3) apply sloped scaled axial to the result. The order matters: scaled radial must run first "to avoid distortion for low input values". Test results: hybrid passed tests 1–5 of 6 and failed test 6, smooth circular motion. Scaled radial passed 1, 2, 3 and 6. Axial passed only 1 and 4. The README says "there's no golden solution for every situation". Its illustrations use d=0.2, which it calls excessive for high-end pads but needed for cheap ones. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)
- **Outer deadzone / saturation:** if |v| < inner then 0; if |v| > 1−outer then v/|v| (magnitude 1); otherwise (v/|v|)·map(|v|, inner, 1−outer, 0, 1). The README recommends one "if a controller never reaches magnitude 1", or at least making it user-adjustable. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)
- **Per-action deadzones** (different settings for movement, vehicles, camera, aiming) are suggested. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)
- **Non-circular hardware ranges:** if hardware reports a square range, remap the space back to a circle before the deadzone and curve stages (the INVERSUS write-up). That game uses identity remap (y=x) with an Xbox 360 pad as the baseline. — [BLOG] [Game Developer, "Interpreting analog sticks in INVERSUS" (via search summary)](https://gamedeveloper.com/design/interpreting-analog-sticks-in-inversus)
- XInput leaves deadzones to each application, so the same physical position is read differently by different games. This is why an anti-deadzone, which offsets the output to start just past the game's own deadzone, is needed when emulating a pad. — [via search summary of Microsoft XInput guidance; primary page not fetched] [search context](https://gamedeveloper.com/business/doing-thumbstick-dead-zones-right)
- Known pitfall: a response curve applied *inside* the anti-deadzone range cuts off part of the curve (Steam Input bug report). — [forum] [Steam Client Beta discussion (via search summary)](https://steamcommunity.com/groups/SteamClientBeta/discussions/0/1736633446494066526)

### Inferences
- **Recommended pipeline per stick** (synthesised from the sources above): raw touch delta → normalise by stick radius R → (optional) circularise → inner scaled-radial deadzone d_in → outer saturation d_out → response curve f(m) on the magnitude only, keeping direction → anti-deadzone remap m_out = a + (1−a)·f(m) for m>0, where a = the target game's deadzone (elliptical if the game's X and Y deadzones differ). Apply the anti-deadzone **last**, so the curve runs over the full [0,1] input and the pitfall above is avoided.
- Elliptical anti-deadzone: with game deadzones a_x and a_y and unit direction u=(u_x,u_y), the offset radius along u is a(u) = 1/√((u_x/a_x)²+(u_y/a_y)²). Then out = u·(a(u) + (1−a(u))·f(m)). This is the standard ellipse-radius formula, not taken from a cited source.
- On a touch stick, a d_in of about 0.05–0.10 of R (for R ≈ 10 mm, about 0.5–1 mm) should cover typical touch jitter. Validate against measured jitter on target devices, because no primary source for that value was found.

### Gaps
- Could not read Sutphin's original article in full (host blocked). The equations above match the Minimuino README and the search summary.
- No peer-reviewed study of deadzone shapes specifically for *touch* sticks was found.

---

## 2. Response curves (power/exponential, S-curve, dual-zone)

### Takeaway
Apply the curve to the magnitude *after* the scaled deadzone: out = u·f(m), m ∈ [0,1], f(0)=0, f(1)=1. Power curves with n>1 give more precision at low deflection, and n<1 makes the stick faster near the center. S-curves trade off both ends. No peer-reviewed evaluation of curve families for touch sticks was found, so curve choice should be validated with in-app testing.

### Cited Findings
- **Power curve:** v' = (v/|v|)·|v|^n. n>1 gives more precision at low input (fine aiming), n=1 has no effect, 0<n<1 gives more precision at high input, and n<0 "has no sense". It must be combined with a deadzone. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)
- The INVERSUS developer treats the remap curve as an editable function of magnitude, shown as input line against output curve, with baseline y=x. — [BLOG] [INVERSUS write-up (via search summary)](https://gamedeveloper.com/design/interpreting-analog-sticks-in-inversus)
- **Directional adjustment** (a form of aim assist): inputs within `angle_range` of a target direction snap to it, and the rest of the circle is rescaled to fill the gap. It could be applied to the 8-way options of a touch stick. — [BLOG] [Minimuino](https://github.com/Minimuino/thumbstick-deadzones)

### Inferences (math the team can use; not from a single cited source)
- **Exponential (smooth tunable):** f(m) = (e^{k·m} − 1)/(e^{k} − 1), with k>0. The slope at 0 is k/(e^k−1), which is below 1, so the curve is precise near center. k≈3 gives f(0.5)≈0.18.
- **Power:** f(m)=m^n, with typical n between 1.5 and 3. Slope at 0 is 0 for n>1, so a very gentle start. Combine it with a small anti-deadzone, or small deflections feel dead.
- **Hermite S-curve (smoothstep):** f(m)=3m²−2m³. The slope is 0 at both ends and 1.5 at m=0.5. A blended form f=(1−s)·m + s·(3m²−2m³) with s∈[0,1] lets users tune the strength. Note that the zero slope near 1 compresses top speed: users must reach the outer ring to reach full speed.
- **"Dual-zone":** a piecewise-linear curve with knee (m_k, f_k). Below the knee f = (f_k/m_k)·m, a low-gain precision zone. Above it f = f_k + (1−f_k)(m−m_k)/(1−m_k), a high-gain zone. To keep this C0-continuous and avoid a felt "kink", smooth the knee with a short Hermite blend. A common choice is m_k≈0.7–0.8 and f_k≈0.4–0.5. These are illustrative values, not cited.
- On a virtual stick, the effective control-display gain also depends on R in mm. The same curve feels more precise on a larger R, so expose the curve and R together.

### Gaps
- No peer-reviewed comparison of curve families (exponential vs S-curve vs dual-zone) for touch sticks or gamepads was found in this pass.

---

## 3. Virtual joystick design and touch-vs-physical evidence

### Takeaway
Peer-reviewed evidence consistently finds virtual controls slower and more error-prone than physical ones, with the gap attributed mainly to missing tactile feedback. Baldauf et al. (TOMM 2015) found that a fixed d-pad and fixed joystick both "encourage drifting and unintended operations" when users look at a remote screen. A **floating joystick can reduce glances at the device**, though it was unfamiliar to users. This directly supports a floating/dynamic-origin default for a phone-as-controller app where the user looks at the TV or PC.

### Cited Findings
- **Baldauf, Fröhlich, Adegeye, Suette (2015)**, ACM TOMM 12(1s), Art. 22, pp. 1–21. Lab study of four smartphone gamepads: directional buttons, d-pad, floating joystick and tilt. Tasks were a formal control test plus Pac-Man and Super Mario Bros. Findings: directional buttons demand the most attention but are precise for direction-restricted tasks. **D-pad and joystick performed similarly, but both encourage drifting and unintended operations when focus is on the remote screen.** The floating joystick is unfamiliar but can reduce glances at the device. Tilt was not precise or quick enough. — [PEER] [AIT publication page](https://publications.ait.ac.at/en/publications/investigating-on-screen-gamepad-designs-for-smartphone-controlled/); [dblp](https://dblp.org/rec/journals/tomccap/BaldaufFAS15)
- **Zaman, Natapov, Teather (2010)**: iPhone touch controls vs Nintendo DS physical pad in *Assassin's Creed: Altaïr's Chronicles*. Deaths were 150% higher on the iPhone, and level completion was 42% faster on the DS. The touchscreen had a steeper learning curve, and participants strongly preferred physical buttons. — [PEER] [Carleton PDF, fp2010](https://www.csit.carleton.ca/~rteather/pdfs/fp2010.pdf) (via search summary)
- **Zaman & MacKenzie (MobileHCI 2013)**: compared a clip-on "nano-stick" and foam buttons against a soft (on-screen) gamepad and a Wii Remote. Participants praised the nano-stick's comfort and suitability, consistent with tactile feedback helping. — [PEER] [York page](https://www.yorku.ca/mack/mhci2013a.html) (via search summary)
- York University tilt-vs-touch work: virtual controls "perform worse in practice, likely due to the absence of tactile feedback" and "occlude portions of the screen". — [PEER] [Teather & MacKenzie IE2014](https://www.yorku.ca/mack/ie2014.html); [EC2017](https://www.yorku.ca/mack/ec2017.html) (via search summary)
- **HCII 2022 (York)**: 12 participants compared soft joystick, directional buttons, tilt and dual soft joystick on path-following tasks. — [PEER] [York hcii2022a](https://www.yorku.ca/mack/hcii2022a.html) (via search summary; detailed results not retrieved)
- **Wührl et al. (Mensch und Computer 2024)**, DOI 10.1145/3670653.3670676: three smartphone gamepads vs a physical reference. The physical pad was **more efficient**, with **no significant difference in effectiveness**. Smartphones are less ergonomic as a form factor. Earlier work suggests customisable layouts and haptic feedback improve smartphone gamepads. — [PEER] [GI Digital Library](https://dl.gi.de/items/57632f96-8f1f-4cdb-af2b-6a8acb72f024/full); [Regensburg ePub](https://epub.uni-regensburg.de/58775/)
- **Floating vs fixed (design claims only):** patent text says a floating pad "is more responsive than a fixed location (or anchored) directional pad as a user's thumb need not travel as far". Another patent describes thumbs drifting "from the fixed positions of the virtual control sticks and beyond the radial maximums", causing loss of control. — [PATENT] [US 9937416 "Adaptive touch input controls"](https://image-ppubs.uspto.gov/dirsearch-public/print/downloadPdf/9937416)

### Inferences
- Default to **floating origin** (origin = first touch point inside a large activation zone covering the left or right half). Offer **fixed** as an option for users who want muscle-memory placement. Offer a **"follow" (dynamic re-centre)** mode where, if the finger exceeds R, the origin is dragged along the finger direction so that |finger − origin| = R. This directly addresses the drift-beyond-radius failure in the patent text.
- Use relative (delta from origin) input, not absolute screen position, for analog sticks. Absolute positioning makes drift of the hand map directly into unintended input, which is what Baldauf et al. report.
- **Stick radius in mm:** no peer-reviewed value was found. As a starting point, R should be several times the about 9 mm minimum target from Section 4, so that the deadzone plus curve has resolution. R ≈ 10–15 mm (a travel diameter of 20–30 mm) is a reasonable inference to test, not a cited figure.

### Gaps
- No peer-reviewed head-to-head **fixed vs floating** joystick study with quantitative results was found. Baldauf 2015 is the closest; its numeric results were not retrieved.
- Torok et al. was not located in this pass.
- No primary source gives a recommended virtual-stick radius in mm.

---

## 4. Touch target sizing: FFitts law, minimum sizes, perceived input point

### Takeaway
Size buttons to at least about 9–10 mm (Parhi: 9.2 mm discrete; Android: 48 dp ≈ 9 mm, with 8 dp spacing). Model touch error as the sum of a speed-dependent component and a fixed absolute finger-precision component σ_a (FFitts). Expanding hit-boxes beyond the visual size is explicitly endorsed by Android (padding counts toward the target). Systematic offsets between where users aim and where the screen registers the touch are largely due to finger pose (Holz & Baudisch), so per-user offset calibration can recover much of the apparent "fat finger" error.

### Cited Findings
- **Parhi, Karlson, Bederson (MobileHCI 2006)**, pp. 203–210: one-handed thumb use. **9.2 mm (discrete tasks) and 9.6 mm (serial tasks)** are large enough without hurting performance or preference. Error rates did not differ significantly among the larger sizes, while speed improved as targets grew. — [PEER] [Microsoft Research listing](https://www.microsoft.com/en-us/research/?p=155150); [ACM DOI](https://dx.doi.org/10.1145/1152215.1152260)
- **Android:** touch targets of at least **48×48 dp**, separated by **at least 8 dp**. 48 dp ≈ **9 mm** physical "regardless of screen size". Padding around a smaller visual can make up the 48 dp target. Material components auto-pad to 48 dp. — [GUIDE] [Android Accessibility Help: Touch target size](https://support.google.com/accessibility/android/answer/7101858); [Android developers: accessibility](https://developer.android.com/guide/topics/ui/accessibility/apps); [web.dev Accessible tap targets](https://web.dev/articles/accessible-tap-targets)
- An absolute minimum of 24 dp is cited alongside WCAG 2.5.8; 48 dp is the recommended size (secondary reference). — [GUIDE, secondary] [CVS Health Android a11y techniques](https://github.com/cvs-health/android-view-accessibility-techniques/blob/main/doc/basics/MinimumTouchTargetSize.md)
- **FFitts law (Bi, Li, Zhai, CHI 2013, pp. 1363–1372)**: the **dual-distribution hypothesis**. The touch endpoint distribution is the sum of two independent normals. One is relative precision governed by the speed–accuracy tradeoff; the other is **absolute finger-touch precision σ_a**, independent of speed. — [PEER] [Google Research publication page](https://research.google/pubs/ffitts-law-modeling-finger-touch-with-fitts-law/); [PDF](https://research.google.com/pubs/archive/41645.pdf)
- **FFitts equation (UNVERIFIED reconstruction; check against the PDF):** T = a + b·log2( A / √(2πe(σ² − σ_a²)) + 1 ), where σ is the observed SD of touch points. Equivalently the effective width is W_f = √(2πe(σ_obs² − σ_a²)). The second form is as cited by a later paper. — [PEER] [Bi et al. PDF](https://research.google.com/pubs/archive/41645.pdf); [Yamanaka, arXiv 2101.05244](https://arxiv.org/pdf/2101.05244) (via search summary)
- **Holz & Baudisch, "generalized perceived input point model" (CHI 2010)**: touch inaccuracy is largely a *systematic* offset that depends on finger pose (pitch, roll, yaw) and user mental model, not random fat-finger noise. The model explained about **67%** of the inaccuracy previously attributed to the fat finger. Within a fixed finger angle the error is small, but each angle has its own offset. RidgePad (fingerprint-based pose) roughly **doubles** touch accuracy. — [PEER] [Holz talk deck](https://speakerdeck.com/christianholz/the-generalized-perceived-input-point-model-and-how-to-double-touch-accuracy-by-extracting-fingerprints); [HPI RidgePad project](https://hpi.de/baudisch/projects/ridgepad.html)
- **Holz & Baudisch, "Understanding Touch" (CHI 2011)**: their projected-centre model cuts error offsets to **1.6 mm**, versus **4 mm** for the traditional contact-area-centroid model. — [PEER] [HPI project page](https://www.hpi.de/baudisch/projects/understanding-touch.html); [christianholz.net](https://christianholz.net/understanding_touch.html)

### Inferences
- **Hit-box expansion from touchMajor:** in FFitts terms, set the effective hit radius r_hit = max(r_visual, k·σ_total), where σ_total² = σ_rel² + σ_a². Using touchMajor/2 as a per-user proxy for contact size, so that σ_a scales with contact size, is a reasonable heuristic. It is not from the paper; FFitts treats σ_a as a measured constant per population or device. For about 96% capture of a 2D Gaussian, use r = 2.5σ.
- **Resolve overlapping expanded hit-boxes** by nearest-centre (Voronoi) assignment so that expansion never creates dead or ambiguous zones. Keep the 8 dp spacing guidance between *visual* elements.
- **Per-user offset calibration:** because Holz & Baudisch show offsets are systematic per posture, a short calibration (tap 4–6 targets in the landscape grip) can learn a mean (dx,dy) offset per hand or zone and subtract it. This is a low-cost win.
- Convert mm to px using `DisplayMetrics.xdpi/ydpi`, not density buckets, for true physical size. This is engineering practice and was not checked against a cited source here.

### Gaps
- Could not read the FFitts PDF (host blocked), so the exact equation form and the fitted σ_a value (reported in the literature as about 1.5 mm, not verified here) are unconfirmed.
- The exact pitch and roll parameterisation of the generalized perceived input point model was not retrieved.

---

## 5. Thumb reach in landscape two-handed grip; auto-sizing layout by device

### Takeaway
Bergstrom-Lehtovirta & Oulasvirta (CHI 2014) give a **quadratic kinematic model** of the thumb's functional area. It predicts the area from **surface size, hand size and index-finger position on the back**. In two-handed landscape use, each thumb's reachable region is a roughly arc-shaped zone anchored near the lower corners, so controls should cluster there and scale with hand length and device size. Hoober's observational data covers mainly portrait phone holding, not landscape gaming.

### Cited Findings
- **Bergstrom-Lehtovirta & Oulasvirta (CHI 2014, pp. 1991–2000)**: a predictive model of the thumb's functional area, derived as a **quadratic formula** from the kinematics of the gripping hand. Fit was high for 20 participants. Inputs are **surface size, hand size and index-finger position**. It can be used to check layouts, or in reverse to infer the grips a layout assumes. — [PEER] [Univ. Copenhagen portal](https://test01.ku.dk/:obvius/pureproxy/3974268/en/publications/modeling-the-functional-area-of-the-thumb-on-mobile-touchscreen-s); [dblp](https://dblp.dagstuhl.de/rec/conf/chi/Bergstrom-LehtovirtaO14.html)
- A later critique notes the model's studies used a small set of device sizes and a calm setting. — [PEER] [Le/Mayer et al. 2019, "Finding the Sweet Spot"](https://www.medien.ifi.lmu.de/pubdb/publications/pub/mayer2019findingthe/mayer2019findingthe.pdf) (via search summary)
- **Hoober (UXmatters 2013)**: observed more than 1,300 people; three basic grips. Reported figures: 49% one-handed, 36% cradled, about 10–15% two-thumb. 67% of one-handed use is right thumb. No landscape-gaming breakdown was found. — [industry observational study] [UXmatters, "How Do Users Really Hold Mobile Devices?"](https://uxmatters.com/mt/archives/2013/02/how-do-users-really-hold-mobile-devices.php); secondary figures from [Smashing Magazine](https://smashingmagazine.com/2016/09/the-thumb-zone-designing-for-mobile-users)
- Secondary sources disagree on the attribution of the "75% of interactions are thumb-driven" figure (A List Apart credits Hoober; Smashing credits Josh Clark). — [A List Apart](https://alistapart.com/1-2-phone-grips-jpg/); [Smashing](https://smashingmagazine.com/2016/09/the-thumb-zone-designing-for-mobile-users)
- Hoober & Shank: phablet users use both hands about 70% of the time. — [secondary] [Smashing](https://smashingmagazine.com/2016/09/the-thumb-zone-designing-for-mobile-users)

### Inferences
- **Auto-layout recipe:** (1) get the physical screen size in mm from xdpi/ydpi. (2) Assume a grip anchor at each lower corner, offset inward by roughly the palm margin. (3) Model each thumb's comfortable zone as an annulus around that anchor, with inner radius r_min (too close, the thumb is cramped) and outer radius r_max (scaled by user hand length, defaulting to a population median and calibrated by a "sweep your thumb" step). (4) Place the stick centre near the middle of that annulus on the primary side. Place face buttons in an arc at about the same radius on the other side. Enforce at least 9 mm targets and 8 dp gaps. (5) On a tablet, where the screen is wider than two thumb zones, keep the controls anchored to the corners rather than scaling them up proportionally.
- A "sweep your thumb" calibration that records the reached points and fits a quadratic boundary mirrors the B-L & O model structure. This is a practical way to personalise reach without needing their exact coefficients.
- Left/right-handed modes should mirror the anchor geometry, not just swap control positions.

### Gaps
- The model's actual quadratic coefficients were not retrieved (full text not accessed).
- No primary study of thumb functional area specifically in **two-handed landscape** grip was found. Hoober's data is mostly portrait.

---

## 6. Eyes-free use: drift off virtual controls, and remedies

### Takeaway
When users watch a remote screen, thumbs drift off fixed virtual controls and trigger unintended operations. Baldauf et al. observed this in TOMM 2015, and patent text describes it as a known industry problem. Remedies supported by evidence or prototypes include floating or re-centring sticks, physical or tactile cues (laser-engraved screen protectors, back-of-device rings), and haptic feedback, which is most effective when the finger occludes the visual.

### Cited Findings
- D-pad and fixed joystick "encourage drifting and unintended operations when the user is focused on the remote screen". The floating joystick can reduce glances at the device. — [PEER] [Baldauf et al. 2015](https://publications.ait.ac.at/en/publications/investigating-on-screen-gamepad-designs-for-smartphone-controlled/)
- Thumbs drift "from the fixed positions of the virtual control sticks and beyond the radial maximums", reducing accuracy and satisfaction. — [PATENT] [US 9937416](https://image-ppubs.uspto.gov/dirsearch-public/print/downloadPdf/9937416)
- **Kawabata et al. (HCII 2016)**: a holding ring on the back of the device as a tactile reference reduces drift when operating on-screen targets eyes-free. — [PEER] [Tsukuba PDF](https://www.iplab.cs.tsukuba.ac.jp/paper/international/kawabata_hcii2016.pdf) (via search summary)
- **Shirane et al. (OzCHI 2025)**: a detachable, laser-engraved tactile screen protector over a virtual joystick improved users' accuracy in judging the joystick's centre and movement direction. — [PEER] [Tsukuba PDF](https://www.iplab.cs.tsukuba.ac.jp/~thonda/paper/3764687.3769934.pdf) (via search summary)
- Touchscreen haptics are most effective when the task is visually obscured by the finger (CHI 2019, via a course reading list). — [PEER, secondary] [Univie reading list PDF](https://teaching.vda.univie.ac.at/hci/20s/materials/Lit-Tests/4TouchscreenHaptics.pdf) (via search summary)
- Wührl et al. cite earlier work that **haptic feedback and customisable layouts** improve smartphone gamepads. — [PEER] [GI DL](https://dl.gi.de/items/57632f96-8f1f-4cdb-af2b-6a8acb72f024/full)

### Inferences
- **Remedies to implement:**
  - (a) A floating stick by default, plus follow-mode re-centring when the finger passes R.
  - (b) **Button drift tracking:** keep an exponential moving average of each button's recent tap centroids, c ← (1−α)c + α·p with α≈0.05–0.1. Slowly migrate the *hit-box* (not necessarily the visual) toward c, within a bounded leash of about 0.5× target size, so the button never wanders into a neighbour.
  - (c) **Edge haptics:** a short vibration tick when the finger crosses out of a button's hit-box or the stick's outer ring, and a distinct tick on entering a button. Use Android `HapticFeedbackConstants` / `VibrationEffect` primitives, which were not researched here.
  - (d) Optional physical tactile overlays or stickers as an accessory idea, consistent with the Shirane and Kawabata results.
  - (e) A "lost-touch" heuristic: if a touch lands within N mm of a button but outside its hit-box repeatedly, count it as that button and adapt.
- Measure drift in-app (log tap offset from button centre over session time) to tune α and the leash.

### Gaps
- No peer-reviewed quantification of drift *rate* (mm/min) for virtual gamepads was found.
- The CHI 2022 "Eyes-off your fingers" (Bernard et al.) gradual surface-haptics paper surfaced only as a citation; its contents are not verified.
- Android haptic API specifics were not researched here.
