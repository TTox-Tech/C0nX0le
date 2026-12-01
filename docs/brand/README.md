# C0nX0le brand: Cross

![C0nX0le](readme-banner.png)

A d-pad turned 45° until it becomes the X in C0nX0le, with the stick at its centre. In the wordmark the mark stands in for the X at twice the cap height.

Full guide: [`C0nX0le-brand-guide.pdf`](C0nX0le-brand-guide.pdf)

## Assets

| Asset | Files |
| :--- | :--- |
| Mark | `mark/c0nx0le-mark-{volt,graphite,chalk}.svg` (¼-height clear space built in, stick well is transparent) |
| Wordmark | `wordmark/c0nx0le-wordmark-on-dark.svg` (Chalk + Volt X), `-on-light.svg`, `-on-volt.svg`, `-mono-white.svg` |
| README banner | `readme-banner.png` |
| Android | `app/src/main/res/drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` (themed icons), legacy `mipmap-*/ic_launcher*.png`, in-app `img_c0nx0le_hero.jpg` |

## Rules

- **Mark:** 100 u box, 30 u arms with 6 u corners at 45°, open stick well r 17 u, stick r 8 u. Keep ¼ of its height clear. Minimum 16 px.
- **Wordmark:** custom caps, 100 u cap height, 19 u stems, 24 u corner cuts at 45°, zeroes slashed parallel to an arm, 22 u letter gap. The X is always the mark at exactly 2× cap height, centred on the letters. Minimum 120 px wide.
- **Colour:** Graphite `#141815` ground, Volt `#B5F45A` accent (the mark), Chalk `#EDF0E6` type on dark, Chassis `#26312B` surfaces, Alloy `#A8B3A2` secondary type. On Volt, use the all-Graphite wordmark.
- **Type in the app:** Inter for UI, JetBrains Mono for telemetry.

## Regenerating

From the repo root:

```bash
python3 docs/brand/source/cross.py
```

```bash
node docs/brand/source/render.js
```

```bash
node docs/brand/source/guide.js
```

`cross.py` writes the SVGs and the Android vector drawables, `render.js` the PNG/JPG rasters (launcher icons, in-app hero, README banner), and `guide.js` the PDF guide. The last two need Node with Playwright.

## Explorations

Earlier directions are kept for reference in [`explorations/`](explorations): the Twin Stick study (v1, v2, Linked and Machined variants) and the minimal concepts (Pivot, Twin, Orbit, Core 3D, Gate).
