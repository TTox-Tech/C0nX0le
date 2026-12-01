import sys,re,math,base64; sys.path.insert(0,'.')
from gen import *
def sized(t,w=None,h=None):
    a=(f'width="{w}"' if w else '')+(f' height="{h}"' if h else '')
    return re.sub(r'width="\d+" height="\d+">', a+'>', t, count=1)
def SYM(fa=VOLT,dot=None,w=None,h=None): s,sw,sh=symbol(fa,dot=dot); return sized(svg(s,sw,sh),w,h)
n=[0]
def WM(fill=CHALK,dot=None,w=None,h=None):
    n[0]+=1; s,ww,wh=wordmark(fill,dot or fill,pid=f"w{n[0]}"); return sized(svg(s,ww,wh),w,h)
def b64(p): return "data:image/png;base64,"+base64.b64encode(open(p,'rb').read()).decode()
photo=b64('orig/photo.png')

# construction drawing (symbol at 4x with guides)
def construction():
    s,sw,sh=symbol(VOLT)
    k=3.2; pad=60; W=sw*k+2*pad; H=sh*k+2*pad
    g=[]
    # slant guides through the wells' sides
    for x0 in [0,96,112,208]:
        xb=pad+(x0+T*sh)*k-T*sh*k; 
        x_top=pad+(x0+T*sh)*k; x_bot=pad+x0*k
        g.append(f'<line x1="{x_bot - T*40}" y1="{pad+sh*k+40}" x2="{x_top + T*40}" y2="{pad-40}" stroke="{ALLOY}" stroke-width="1" stroke-dasharray="4 5"/>')
    for y in [0,sh]: g.append(f'<line x1="10" y1="{pad+y*k}" x2="{W-10}" y2="{pad+y*k}" stroke="{ALLOY}" stroke-width="1" stroke-dasharray="4 5"/>')
    # centre of rotation
    cx=pad+(sw/2)*k; cy=pad+(sh/2)*k
    g.append(f'<circle cx="{cx}" cy="{cy}" r="9" fill="none" stroke="{CHALK}" stroke-width="1.5"/><line x1="{cx-16}" y1="{cy}" x2="{cx+16}" y2="{cy}" stroke="{CHALK}"/><line x1="{cx}" y1="{cy-16}" x2="{cx}" y2="{cy+16}" stroke="{CHALK}"/>')
    g.append(f'<path d="M{cx+30},{cy-30} A42,42 0 1 1 {cx-30},{cy+30}" fill="none" stroke="{CHALK}" stroke-width="1.2" marker-end="url(#ar)"/>')
    sym=f'<g transform="translate({pad},{pad}) scale({k})" opacity="1">{s}</g>'
    defs=f'<defs><marker id="ar" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 z" fill="{CHALK}"/></marker></defs>'
    return f'<svg viewBox="0 0 {W} {H}" width="{W:.0f}" height="{H:.0f}" xmlns="http://www.w3.org/2000/svg">{defs}{sym}{"".join(g)}</svg>'

css=f'''
@page{{size:1722px 1056px;margin:0}}
*{{box-sizing:border-box;margin:0}}
body{{font-family:Inter,sans-serif;color:{GRAPHITE}}}
.pg{{width:1722px;height:1056px;position:relative;overflow:hidden;page-break-after:always;background:#EDF0E6;padding:48px 75px}}
.mono{{font-family:'JetBrains Mono',monospace;letter-spacing:.06em}}
.hdr{{display:flex;justify-content:space-between;font-size:16px;padding-bottom:22px;border-bottom:1.5px solid #9aa395}}
.ftr{{position:absolute;left:75px;right:75px;bottom:30px;display:flex;justify-content:space-between;font-size:14px;color:#55604f;border-top:1.5px solid #9aa395;padding-top:18px}}
h1{{font-size:88px;font-weight:600;letter-spacing:-.02em;margin:34px 0 22px}}
.lbl{{font-size:15px;color:#55604f;text-transform:uppercase}}
.dark{{background:{GRAPHITE};color:{CHALK}}}
'''
P1=f'''<section class="pg dark" style="padding:0;display:flex">
 <div style="width:940px;padding:48px 66px;position:relative">
  <div class="hdr mono" style="border-color:#4a544c;color:{ALLOY}"><span>TTox.Tech &nbsp;/&nbsp; Controller design</span><span>STUDY A · v2</span></div>
  <div style="margin-top:130px">{SYM(w=190)}</div>
  <div style="margin-top:84px">{WM(w=808)}</div>
  <div style="position:absolute;left:66px;right:66px;top:698px;border-top:1.5px solid #3a443d;padding-top:26px">
   <div style="font-size:68px;font-weight:600;letter-spacing:-.01em">Twin Stick</div>
   <div style="font-size:23px;color:{ALLOY};margin-top:14px;line-height:1.45">Two identical stick wells, one turned through 180°.<br>The displaced dot is the thumb mid-travel — in the mark and in both zeroes.</div>
  </div>
  <div class="mono" style="position:absolute;left:66px;right:66px;bottom:58px;display:flex;justify-content:space-between;font-size:16px;color:{ALLOY}"><span style="border-left:10px solid {VOLT};padding-left:22px;color:{CHALK}">Android game controller</span><span>A / 01</span></div>
 </div>
 <div style="flex:1;position:relative;background:url({photo}) center/cover"><div class="mono" style="position:absolute;left:0;bottom:0;background:{VOLT};color:{GRAPHITE};padding:30px 32px;width:372px;font-size:16px">THUMBSTICK TRAVEL</div></div>
</section>'''

spec=[("Slant","12°","one italic angle for wells, stems and the X"),("Stroke","22 u","ring weight = stem weight = 18% of height"),("Corners","46 / 10 u","soft on the travel diagonal, tight across it"),("Dot","Ø 26 u","pushed 8 u out, 12 u down — never centred"),("Symmetry","C₂","well B is well A rotated 180° about the centre")]
P2=f'''<section class="pg">
 <div class="hdr mono"><span>C0nX0le &nbsp;/&nbsp; TTox.Tech</span><span>A &nbsp;/&nbsp; Twin Stick &nbsp;·&nbsp; Construction</span></div>
 <h1>One well, turned twice</h1>
 <div style="display:flex;gap:56px">
  <div class="dark" style="width:880px;height:640px;display:flex;align-items:center;justify-content:center;border-radius:4px">{sized(construction(),w=780)}</div>
  <div style="flex:1">
   <div class="lbl mono">Geometry &nbsp;/&nbsp; 120 u grid</div>
   {''.join(f'<div style="display:flex;align-items:baseline;border-bottom:1.5px solid #c9cfc2;padding:17px 0"><div style="width:150px;font-size:22px;font-weight:600">{a}</div><div class="mono" style="width:150px;font-size:19px">{b}</div><div style="flex:1;color:#55604f;font-size:15.5px">{c}</div></div>' for a,b,c in spec)}
   <div class="lbl mono" style="margin-top:34px">Before &nbsp;→&nbsp; after</div>
   <div style="display:flex;gap:16px;margin-top:14px">
    <div class="dark" style="flex:1;height:150px;display:flex;align-items:center;justify-content:center;position:relative"><img src="{b64('orig/old_symbol.png')}" style="height:104px"><span class="mono" style="position:absolute;left:12px;top:10px;font-size:12px;color:{ALLOY}">v1</span></div>
    <div class="dark" style="flex:1;height:150px;display:flex;align-items:center;justify-content:center;position:relative">{SYM(h=88)}<span class="mono" style="position:absolute;left:12px;top:10px;font-size:12px;color:{VOLT}">v2</span></div>
   </div>
  </div>
 </div>
 <div class="ftr mono"><span>C0nX0le &nbsp;/&nbsp; Brand study</span><span>02 / 04</span></div>
</section>'''

pal=[("Graphite",GRAPHITE,"Brand ground"),("Volt",VOLT,"Active input"),("Chalk",CHALK,"Primary type"),("Chassis",CHASSIS,"Control surface"),("Alloy",ALLOY,"Secondary type")]
P3=f'''<section class="pg">
 <div class="hdr mono"><span>C0nX0le &nbsp;/&nbsp; TTox.Tech</span><span>A &nbsp;/&nbsp; Twin Stick &nbsp;·&nbsp; Type &amp; colour</span></div>
 <h1>Type &amp; colour</h1>
 <div style="display:flex;border-top:1.5px solid #9aa395;padding-top:26px">
  <div style="width:860px;padding-right:56px;border-right:1.5px solid #c9cfc2">
   <div class="lbl mono">Type system</div>
   <div style="font-size:116px;font-weight:600;letter-spacing:-.02em;margin-top:18px;line-height:1">Sensor Lab</div>
   <div class="mono" style="color:#55604f;font-size:19px;margin-top:14px">Inter SemiBold 600 &nbsp;/&nbsp; Titles 22 sp</div>
   <div style="border-top:1.5px solid #c9cfc2;margin-top:26px;padding-top:22px;font-size:40px;font-weight:500">Recenter gyro</div>
   <div class="mono" style="color:#55604f;font-size:19px;margin-top:8px">Inter Medium 500 &nbsp;/&nbsp; Controls 14 sp</div>
   <div style="font-size:26px;margin-top:24px">Hold the phone level to set the horizon.</div>
   <div class="mono" style="color:#55604f;font-size:19px;margin-top:8px">Inter Regular 400 &nbsp;/&nbsp; Instructions 14 sp</div>
   <div class="mono" style="font-size:40px;margin-top:22px;display:flex;gap:110px;letter-spacing:0"><span>12 ms</span><span>0.8×</span><span>0°</span></div>
   <div class="mono" style="color:#55604f;font-size:19px;margin-top:8px">JetBrains Mono Regular 400 &nbsp;/&nbsp; Telemetry 12 sp</div>
  </div>
  <div style="flex:1;padding-left:44px">
   <div class="lbl mono">Colour palette &nbsp;/&nbsp; sRGB</div>
   {''.join(f'<div style="display:flex;gap:24px;margin-top:20px;align-items:stretch"><div style="width:160px;height:76px;background:{h};outline:1px solid #c9cfc2"></div><div style="flex:1;border-bottom:1.5px solid #c9cfc2;display:flex;justify-content:space-between;align-items:flex-start;padding-top:6px"><div><div style="font-size:28px;font-weight:600">{nm}</div><div style="color:#55604f;font-size:18px;margin-top:6px">{d}</div></div><div class="mono" style="font-size:19px;padding-top:6px">{h}</div></div></div>' for nm,h,d in pal)}
  </div>
 </div>
 <div class="dark" style="position:absolute;left:75px;right:75px;bottom:94px;height:120px;display:flex;align-items:center;padding:0 32px">
   <div style="width:300px">{WM(h=46)}</div>
   <div style="border-left:1.5px solid #3a443d;height:66px;padding-left:40px;width:560px"><div style="font-size:22px;font-weight:600">Wordmark</div><div style="color:{ALLOY};font-size:19px;margin-top:6px">Zeroes are the symbol's wells. Use from 120 px wide.</div></div>
   <div style="border-left:1.5px solid #3a443d;height:66px;padding-left:40px;display:flex;gap:28px;align-items:center">{SYM(h=40)}<div><div style="font-size:22px;font-weight:600">Symbol</div><div style="color:{ALLOY};font-size:19px;margin-top:6px">Keep a quarter of its height clear.</div></div></div>
 </div>
 <div class="ftr mono"><span>C0nX0le &nbsp;/&nbsp; Brand study</span><span>03 / 04</span></div>
</section>'''

def stick(cx,cy,lbl):
    ticks="".join(f'<line x1="{cx+math.cos(math.radians(a))*82}" y1="{cy+math.sin(math.radians(a))*82}" x2="{cx+math.cos(math.radians(a))*(90 if a%30==0 else 87)}" y2="{cy+math.sin(math.radians(a))*(90 if a%30==0 else 87)}" stroke="#55604f" stroke-width="1.5"/>' for a in range(-165,-14,10))
    rings="".join(f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="#3e4a43" stroke-width="1"/>' for r in (22,32,42))
    return f'{ticks}<circle cx="{cx}" cy="{cy}" r="74" fill="{GRAPHITE}" stroke="#4a564e" stroke-width="2"/><circle cx="{cx}" cy="{cy}" r="58" fill="{CHASSIS}" stroke="#55604f" stroke-width="1.5"/>{rings}<text x="{cx}" y="{cy+5}" fill="{ALLOY}" font-size="14" font-family="JetBrains Mono" text-anchor="middle">{lbl}</text>'
sym_s,sw,sh=symbol(VOLT)
ctrl=f'''<svg viewBox="0 0 1086 478" width="1086" xmlns="http://www.w3.org/2000/svg" font-family="JetBrains Mono">
<rect x="2" y="2" width="1082" height="474" rx="48" fill="{GRAPHITE}"/><rect x="12" y="12" width="1062" height="454" rx="40" fill="{CHASSIS}" stroke="#3e4a43" stroke-width="1.5"/>
<rect x="58" y="38" width="146" height="32" rx="7" fill="{GRAPHITE}"/><text x="131" y="59" fill="{ALLOY}" font-size="13" text-anchor="middle">L2</text>
<rect x="882" y="38" width="146" height="32" rx="7" fill="{GRAPHITE}"/><text x="955" y="59" fill="{ALLOY}" font-size="13" text-anchor="middle">R2</text>
<rect x="396" y="40" width="294" height="38" rx="19" fill="{GRAPHITE}"/><circle cx="421" cy="59" r="5" fill="{VOLT}"/><text x="440" y="64" fill="{CHALK}" font-size="14">LINK  /  12 ms</text>
<text x="543" y="118" fill="{ALLOY}" font-size="11" text-anchor="middle" letter-spacing="1.5">TRACKPAD</text>
<rect x="386" y="132" width="316" height="116" rx="10" fill="none" stroke="#55604f" stroke-width="1.5"/>
{''.join(f'<circle cx="{410+i*21.5}" cy="{154+j*23}" r="1.2" fill="#6d7868"/>' for i in range(14) for j in range(4))}
{stick(200,174,"L")}{stick(848,344,"R")}
<circle cx="238" cy="350" r="58" fill="none" stroke="#4a564e" stroke-width="1.5"/><path d="M226,312h24v26h26v24h-26v26h-24v-26h-26v-24h26z" fill="{GRAPHITE}"/>
{''.join(f'<circle cx="{x}" cy="{y}" r="22" fill="{GRAPHITE}" stroke="#4a564e" stroke-width="1.5"/><text x="{x}" y="{y+6}" fill="{VOLT if l=="A" else CHALK}" font-size="16" font-family="Inter" font-weight="600" text-anchor="middle">{l}</text>' for x,y,l in [(888,113,"Y"),(848,153,"X"),(928,153,"B"),(888,193,"A")])}
<rect x="422" y="270" width="56" height="26" rx="13" fill="none" stroke="#55604f" stroke-width="1.5"/><line x1="440" y1="283" x2="460" y2="283" stroke="{ALLOY}" stroke-width="1.5"/>
<rect x="608" y="270" width="56" height="26" rx="13" fill="none" stroke="#55604f" stroke-width="1.5"/><line x1="626" y1="280" x2="646" y2="280" stroke="{ALLOY}" stroke-width="1.5"/><line x1="626" y1="286" x2="646" y2="286" stroke="{ALLOY}" stroke-width="1.5"/>
<circle cx="543" cy="283" r="32" fill="{GRAPHITE}" stroke="#4a564e" stroke-width="1.5"/><g transform="translate({543-sw*0.155/2+1},{283-sh*0.155/2}) scale(0.155)">{sym_s}</g>
<text x="543" y="340" fill="{ALLOY}" font-size="11" text-anchor="middle" letter-spacing="1.5">GUIDE</text>
<rect x="453" y="370" width="180" height="36" rx="7" fill="{GRAPHITE}"/><text x="543" y="393" fill="{CHALK}" font-size="13" text-anchor="middle">GYRO    0°</text>
</svg>'''
P4=f'''<section class="pg">
 <div class="hdr mono"><span>C0nX0le &nbsp;/&nbsp; TTox.Tech</span><span>A &nbsp;/&nbsp; Twin Stick &nbsp;·&nbsp; Applications</span></div>
 <h1 style="margin-bottom:18px">On the device</h1>
 <div style="display:flex;gap:40px">
  <div><div class="lbl mono" style="margin-bottom:14px">Landscape controller &nbsp;/&nbsp; UI concept</div>{ctrl}</div>
  <div style="flex:1"><div class="lbl mono" style="margin-bottom:14px">Launcher &nbsp;/&nbsp; Mask proofs</div>
   <div style="background:#d6dbcf;height:478px;border-radius:14px;padding:30px;display:flex;flex-direction:column;justify-content:space-between">
    <div style="display:flex;justify-content:space-around">
     <div style="text-align:center"><div style="width:150px;height:150px;border-radius:36px;background:{GRAPHITE};display:flex;align-items:center;justify-content:center">{SYM(w=92)}</div><div style="margin-top:12px;color:#55604f;font-size:18px">Squircle</div></div>
     <div style="text-align:center"><div style="width:150px;height:150px;border-radius:50%;background:{GRAPHITE};display:flex;align-items:center;justify-content:center">{SYM(w=88)}</div><div style="margin-top:12px;color:#55604f;font-size:18px">Circle</div></div>
    </div>
    <div style="border-top:1.5px solid #b9c0b1;padding-top:22px;display:flex;align-items:center;gap:22px">{SYM(GRAPHITE,w=34)}{SYM(GRAPHITE,w=24)}<span style="font-size:22px;font-weight:500">24 px symbol proof</span></div>
    <div style="display:flex;gap:8px">
     <div style="flex:1;background:#000;height:72px;display:flex;align-items:center;gap:16px;padding-left:20px">{SYM(CHALK,w=36)}<span class="mono" style="color:{CHALK};font-size:13px">OLED</span></div>
     <div style="flex:1;background:#fff;height:72px;display:flex;align-items:center;gap:16px;padding-left:20px">{SYM("#000",w=36)}<span class="mono" style="font-size:13px">HI-CONTRAST</span></div>
    </div>
   </div></div>
 </div>
 <div class="lbl mono" style="margin-top:30px">GitHub &nbsp;/&nbsp; Readme header</div>
 <div style="background:{VOLT};height:136px;margin-top:14px;display:flex;align-items:center;padding:0 54px">
  <div style="width:720px">{WM(GRAPHITE,h=60)}<div style="font-size:17px;font-weight:500;margin-top:6px">by TTox.Tech</div></div>
  <div style="border-left:1.5px solid #6f8f3a;padding-left:62px;height:84px;flex:1"><div style="font-size:34px;font-weight:600">Android controller</div><div class="mono" style="font-size:15px;margin-top:10px">Gyro aim &nbsp;/&nbsp; Haptics &nbsp;/&nbsp; PC link</div></div>
  {SYM(GRAPHITE,dot=GRAPHITE,h=54)}
 </div>
 <div class="ftr mono"><span>C0nX0le &nbsp;/&nbsp; Brand study</span><span>04 / 04</span></div>
</section>'''
open('sheet.html','w').write(f'<!doctype html><html><head><meta charset="utf-8"><style>{css}</style></head><body>{P1}{P2}{P3}{P4}</body></html>')
