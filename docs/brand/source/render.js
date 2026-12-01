// Renders the raster brand assets (launcher PNGs, in-app hero, README banner).
// Run from the repo root after `python3 docs/brand/source/cross.py`:  node docs/brand/source/render.js
const {chromium} = require('playwright');
const fs = require('fs'), path = require('path');
const R = p => path.resolve(p);
const svg = p => fs.readFileSync(R(p), 'utf8').replace(/width="\d+" height="\d+"/, 'width="100%" height="100%"');
const G = '#141815', V = '#B5F45A', C = '#EDF0E6', CH = '#26312B', A = '#A8B3A2';
const markV = svg('docs/brand/mark/c0nx0le-mark-volt.svg');
const markCh = svg('docs/brand/mark/c0nx0le-mark-graphite.svg').replace(/#141815/g, '#1d2420');
const wmDark = svg('docs/brand/wordmark/c0nx0le-wordmark-on-dark.svg');
const page = (w, h, body) => `<html><body style="margin:0;width:${w}px;height:${h}px;overflow:hidden;background:${G};font-family:Inter">${body}</body></html>`;

(async () => {
  const b = await chromium.launch();
  const shot = async (w, h, html, out, type = 'png', omit = false) => {
    const p = await b.newPage({viewport: {width: w, height: h}});
    await p.setContent(html); await p.waitForTimeout(100);
    await p.screenshot({path: R(out), type, quality: type === 'jpeg' ? 92 : undefined, omitBackground: omit});
    await p.close();
  };
  // legacy launcher icons (pre-API 26): squircle and round
  const sizes = {mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192};
  for (const [d, s] of Object.entries(sizes)) {
    const icon = r => `<html><body style="margin:0;background:transparent"><div style="width:${s}px;height:${s}px;border-radius:${r};background:${G};display:grid;place-items:center"><div style="width:${s*0.62}px;height:${s*0.62}px">${markV}</div></div></body></html>`;
    await shot(s, s, icon('22%'), `app/src/main/res/mipmap-${d}/ic_launcher.png`, 'png', true);
    await shot(s, s, icon('50%'), `app/src/main/res/mipmap-${d}/ic_launcher_round.png`, 'png', true);
  }
  // in-app hero (shown cropped at ~35% opacity behind the hub and about cards)
  await shot(1376, 768, page(1376, 768, `
    <div style="position:absolute;right:-160px;top:-120px;width:760px;height:760px;opacity:.9">${markCh}</div>
    <div style="position:absolute;left:110px;top:300px;width:820px">${wmDark}</div>
    <div style="position:absolute;left:112px;top:520px;font:15px 'JetBrains Mono';letter-spacing:.14em;color:${A}">ANDROID CONTROLLER · BY TTOX.TECH</div>`),
    'app/src/main/res/drawable/img_c0nx0le_hero.jpg', 'jpeg');
  // README banner
  await shot(1600, 560, page(1600, 560, `
    <div style="position:absolute;right:-120px;top:-150px;width:640px;height:640px">${markCh}</div>
    <div style="position:absolute;left:120px;top:170px;width:880px">${wmDark}</div>
    <div style="position:absolute;left:122px;top:410px;font:500 22px Inter;color:${C}">Your phone, as a pro PC controller</div>
    <div style="position:absolute;left:122px;top:448px;font:15px 'JetBrains Mono';letter-spacing:.1em;color:${A}">BLUETOOTH HID · GYRO · HAPTICS · PC LINK</div>
    <div style="position:absolute;left:0;bottom:0;width:100%;height:8px;background:${V}"></div>`),
    'docs/brand/readme-banner.png');
  await b.close();
})();
