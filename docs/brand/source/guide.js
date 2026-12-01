// Builds docs/brand/C0nX0le-brand-guide.pdf from the generated SVGs.
// Run from the repo root after cross.py and render.js:  node docs/brand/source/guide.js
const {chromium} = require('playwright');
const fs = require('fs'), path = require('path');
const R = p => path.resolve(p);
const svg = (p, rep) => {
  let s = fs.readFileSync(R(p), 'utf8').replace(/width="\d+" height="\d+"/, 'width="100%" height="100%"');
  return rep ? s.replace(/#141815/g, rep) : s;
};
const b64 = p => 'data:image/png;base64,' + fs.readFileSync(R(p)).toString('base64');
const G = '#141815', V = '#B5F45A', C = '#EDF0E6', CH = '#26312B', A = '#A8B3A2';
const mV = svg('docs/brand/mark/c0nx0le-mark-volt.svg');
const mG = svg('docs/brand/mark/c0nx0le-mark-graphite.svg');
const wD = svg('docs/brand/wordmark/c0nx0le-wordmark-on-dark.svg');
const wL = svg('docs/brand/wordmark/c0nx0le-wordmark-on-light.svg');
const box = (w, inner, st = '') => '<div style="width:' + w + 'px;' + st + '">' + inner + '</div>';

const css = `@page{size:1722px 1056px;margin:0}*{box-sizing:border-box;margin:0}body{font-family:Inter;color:${G}}
.pg{width:1722px;height:1056px;position:relative;overflow:hidden;page-break-after:always;background:#EDF0E6;padding:48px 75px}
.mono{font-family:'JetBrains Mono';letter-spacing:.06em}
.hdr{display:flex;justify-content:space-between;font-size:15px;padding-bottom:22px;border-bottom:1.5px solid #9aa395}
.ftr{position:absolute;left:75px;right:75px;bottom:30px;display:flex;justify-content:space-between;font-size:13px;color:#55604f;border-top:1.5px solid #9aa395;padding-top:16px}
h1{font-size:80px;font-weight:600;letter-spacing:-.02em;margin:30px 0 26px}
.lbl{font-size:14px;color:#55604f;text-transform:uppercase}
.row{display:flex;justify-content:space-between;border-bottom:1.5px solid #c9cfc2;padding:13px 0;font-size:18px}
.row span:last-child{font-family:'JetBrains Mono';font-size:16px}
.tile{border-radius:14px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:14px}
.tile>span{font:12px 'JetBrains Mono';letter-spacing:.06em;color:#55604f}`;

const hdr = r => `<div class="hdr mono"><span>C0nX0le &nbsp;/&nbsp; TTox.Tech</span><span>Brand guide &nbsp;·&nbsp; ${r}</span></div>`;
const ftr = n => `<div class="ftr mono"><span>C0nX0le &nbsp;/&nbsp; Cross identity</span><span>${n} / 03</span></div>`;
const rows = list => list.map(([a, b]) => `<div class="row"><span>${a}</span><span>${b}</span></div>`).join('');

const P1 = `<section class="pg" style="background:${G};color:${C}">
 <div class="hdr mono" style="color:${A};border-color:#3a443d"><span>TTox.Tech &nbsp;/&nbsp; Controller design</span><span>BRAND GUIDE</span></div>
 <div style="position:absolute;right:-160px;top:110px;width:720px;height:720px">${svg('docs/brand/mark/c0nx0le-mark-graphite.svg', '#1d2420')}</div>
 ${box(980, wD, 'position:absolute;left:75px;top:330px')}
 <div style="position:absolute;left:75px;right:75px;bottom:70px;border-top:1.5px solid #3a443d;padding-top:26px">
  <div style="font-size:64px;font-weight:600">Cross</div>
  <div style="font-size:22px;color:${A};margin-top:12px;line-height:1.45">A d-pad turned 45° until it becomes the X in C0nX0le, with the stick at its centre.<br>In the wordmark it stands in for the X at twice the cap height.</div>
 </div></section>`;

const spec = [['Mark box', '100 × 100 u'], ['Arm', '30 u wide, 6 u corners, at 45°'], ['Stick well', 'r 17 u, open (transparent)'],
  ['Stick', 'r 8 u, centred'], ['Clear space', '¼ of mark height'], ['Minimum', '16 px mark · 120 px wordmark']];
const wspec = [['Cap height', '100 u'], ['Stem', '19 u'], ['Corner cut', '24 u at 45°'], ['Zero', 'slashed at 45°, parallel to an arm'],
  ['X', 'the mark, 2 × cap height, centred'], ['Letter gap', '22 u']];
const pal = [['Graphite', G, 'Ground'], ['Volt', V, 'Accent · the mark'], ['Chalk', C, 'Type on dark'], ['Chassis', CH, 'Surfaces'], ['Alloy', A, 'Secondary type']];
const swatches = pal.map(([n, h, d]) => `<div style="display:flex;gap:14px;align-items:center;margin-bottom:9px">
  <div style="width:54px;height:40px;background:${h};outline:1px solid #c9cfc2"></div>
  <div style="flex:1"><div style="font-weight:600;font-size:17px">${n}</div><div style="font-size:13px;color:#55604f">${d}</div></div>
  <span class="mono" style="font-size:14px">${h}</span></div>`).join('');

const P2 = `<section class="pg">${hdr('Construction')}<h1>Construction</h1>
 <div style="display:flex;gap:56px">
  <div style="width:430px">
   <div style="background:${G};border-radius:4px;height:360px;display:grid;place-items:center">${box(250, mV, 'height:250px')}</div>
   <div class="lbl mono" style="margin:22px 0 4px">Mark</div>${rows(spec)}
  </div>
  <div style="flex:1">
   <div style="background:${G};border-radius:4px;height:360px;display:grid;place-items:center">${box(700, wD)}</div>
   <div style="display:flex;gap:44px">
    <div style="flex:1"><div class="lbl mono" style="margin:22px 0 4px">Wordmark</div>${rows(wspec)}</div>
    <div style="width:330px"><div class="lbl mono" style="margin:22px 0 10px">Colour · sRGB</div>${swatches}</div>
   </div>
  </div>
 </div>${ftr('02')}</section>`;

const themed = svg('docs/brand/mark/c0nx0le-mark-chalk.svg').replace(/#EDF0E6/g, '#DDFBB0');
const P3 = `<section class="pg">${hdr('Applications')}<h1>On the device</h1>
 <div style="display:grid;grid-template-columns:repeat(4,1fr);grid-template-rows:280px 420px;gap:16px">
  <div class="tile" style="background:#d6dbcf"><img src="${b64('app/src/main/res/mipmap-xxxhdpi/ic_launcher.png')}" width="150"><span>Launcher · squircle</span></div>
  <div class="tile" style="background:#d6dbcf"><img src="${b64('app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png')}" width="150"><span>Launcher · round</span></div>
  <div class="tile" style="background:#d6dbcf"><div style="width:150px;height:150px;border-radius:50%;background:#3c4a2c;display:grid;place-items:center">${box(84, themed, 'height:84px')}</div><span>Themed · monochrome</span></div>
  <div class="tile" style="background:${C};border:1.5px solid #c9cfc2"><div style="display:flex;gap:22px;align-items:center">${box(96, mG, 'height:96px')}${box(32, mG, 'height:32px')}${box(16, mG, 'height:16px')}</div><span>96 / 32 / 16 px</span></div>
  <div class="tile" style="grid-column:1/3;background:${G};padding:0;overflow:hidden"><img src="${b64('docs/brand/readme-banner.png')}" style="width:100%"></div>
  <div class="tile" style="grid-column:3/5;background:${V};align-items:flex-start;padding:0 48px">${box(520, wL)}<span style="color:${G}">ON VOLT · GRAPHITE WORDMARK</span></div>
 </div>${ftr('03')}</section>`;

(async () => {
  const b = await chromium.launch();
  const p = await b.newPage({viewport: {width: 1722, height: 1056}});
  await p.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${css}</style></head><body>${P1}${P2}${P3}</body></html>`);
  await p.waitForTimeout(200);
  await p.pdf({path: R('docs/brand/C0nX0le-brand-guide.pdf'), width: '1722px', height: '1056px', printBackground: true});
  const s = await p.$$('section');
  for (let i = 0; i < s.length; i++) await s[i].screenshot({path: R(`docs/brand/guide-page-${i + 1}.png`)});
  await b.close();
})();
