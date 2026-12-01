# C0nX0le — Twin Stick identity (Study A · v2)

Refinement of the Twin Stick symbol and wordmark. Full guide: [`Twin-Stick-brand-guide-v2.pdf`](Twin-Stick-brand-guide-v2.pdf).

![Construction](construction.png)

## What changed from v1

| | v1 | v2 |
|---|---|---|
| Wells | Two different shapes (hooked `o` + `D`) | One leaf-shaped well, used twice; well B is well A turned 180° |
| Slant | Mixed angles across symbol and letters | A single 12° italic for wells, stems and the X |
| Stroke | Varies by glyph | 22 u everywhere (18% of cap height) |
| Corners | Ad-hoc | 46 u on the travel diagonal, 10 u across it |
| Dot | Tilted ellipses, different positions | Ø 26 u circle, offset 8 u / 12 u from centre, mirrored through the centre |
| Wordmark zeroes | Close to the symbol | Exactly the symbol's wells, dots included |

## Files

- `c0nx0le-symbol-{volt,graphite,chalk}.svg` — symbol with ¼-height clear space built in
- `c0nx0le-wordmark-{chalk,graphite,volt}.svg` — wordmark
- `c0nx0le-icon-launcher.svg` — 432×432 launcher proof on Graphite
- `source/` — the geometry generator. `python3 source/export.py docs/brand` regenerates every SVG; tune `SLANT`, `S`, `R_BIG`, `R_SM` and `DOT` in `source/gen.py`.

Palette: Graphite `#141815` · Volt `#B5F45A` · Chalk `#EDF0E6` · Chassis `#26312B` · Alloy `#A8B3A2`.

## Variants (exploration)

Two more expressive directions on the same geometry, in [`variants/Twin-Stick-variants.pdf`](variants/Twin-Stick-variants.pdf):

- **01 Linked**: the two wells are woven over–under, keeping the 180° symmetry; the wordmark X is woven the same way. `source/variants.py → linked()`
- **02 Machined**: an inline groove cut like a turned bezel, broken at the travel corner, with a grooved stick cap. Below 48 px use the solid v2 symbol. `source/variants.py → machined()`
