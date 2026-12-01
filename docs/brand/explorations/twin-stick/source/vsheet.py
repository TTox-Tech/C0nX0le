import sys,re; sys.path.insert(0,'.')
from variants import *
def sz(t,w=None,h=None):
    a=(f'width="{w}"' if w else '')+(f' height="{h}"' if h else '')
    return re.sub(r'width="\d+" height="\d+">', a+'>', t, count=1)
n=[0]
def uid(): n[0]+=1; return f"u{n[0]}"
VARS={
 "linked":dict(no="01",name="Linked",fn=linked,
   line="Two wells, woven. The left stick passes over at the top, the right one at the bottom — one gesture, two thumbs.",
   notes=[("Motif","Over–under weave, 180° symmetric"),("Gap","6 u knockout at both crossings"),("Wordmark","The X carries the same weave"),("Small sizes","Holds to 24 px as is")]),
 "machined":dict(no="02",name="Machined",fn=machined,
   line="A turned bezel cut into each well, and a grooved cap riding inside it — the controller's CNC finish, drawn as a line.",
   notes=[("Motif","Inline groove, broken on the travel corner"),("Groove","3.2 u at ½ stroke"),("Wordmark","Both zeroes get the bezel and cap"),("Small sizes","Use the solid v2 symbol below 48 px")]),
}
def page(key):
    v=VARS[key]; f=v["fn"]; st=key
    S_=lambda fill=VOLT,dot=None,**k: sz(svg(*f(fill=fill,dotfill=dot,pid=uid()),pad=0),**k)
    WM_=lambda fill=CHALK,dot=VOLT,**k: sz(svg(*wordmark(fill,dot,pid=uid(),style=st)),**k)
    small = (lambda **k: sz(svg(*symbol(VOLT if k.pop('c',1) else GRAPHITE)),**k)) if key=="machined" else None
    def tiny(fill,w):
        if key=="machined": s,a,b=symbol(fill); return sz(svg(s,a,b),w=w)
        return S_(fill,w=w)
    notes="".join(f'<div style="display:flex;justify-content:space-between;border-top:1.5px solid #3a443d;padding:13px 0;font-size:17px"><span style="color:{ALLOY}">{a}</span><span>{b}</span></div>' for a,b in v["notes"])
    return f'''<section class="pg" style="display:flex;padding:0">
 <div class="dark" style="width:900px;padding:48px 66px;position:relative">
  <div class="hdr mono" style="border-color:#3a443d;color:{ALLOY}"><span>C0nX0le &nbsp;/&nbsp; Twin Stick</span><span>VARIANT {v["no"]}</span></div>
  <div style="height:330px;display:flex;align-items:center;justify-content:center;margin-top:30px">{S_(h=250)}</div>
  <div style="display:flex;justify-content:center;margin-top:6px">{WM_(w=640)}</div>
  <div style="position:absolute;left:66px;right:66px;bottom:48px">
   <div style="font-size:54px;font-weight:600;letter-spacing:-.01em">{v["name"]}</div>
   <div style="font-size:20px;color:{ALLOY};margin:10px 0 22px;line-height:1.45;max-width:700px">{v["line"]}</div>{notes}</div>
 </div>
 <div style="flex:1;padding:48px 66px 48px 48px;display:grid;grid-template-columns:1fr 1fr;grid-template-rows:270px 270px 1fr;gap:16px">
  <div style="background:#d6dbcf;border-radius:14px;display:flex;align-items:center;justify-content:space-around">
    <div style="width:150px;height:150px;border-radius:36px;background:{GRAPHITE};display:flex;align-items:center;justify-content:center">{S_(w=104)}</div></div>
  <div style="background:#d6dbcf;border-radius:14px;display:flex;align-items:center;justify-content:center">
    <div style="width:150px;height:150px;border-radius:50%;background:{GRAPHITE};display:flex;align-items:center;justify-content:center">{S_(w=96)}</div></div>
  <div style="background:{CHALK};border:1.5px solid #c9cfc2;border-radius:14px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:22px">{S_(GRAPHITE,w=190)}<div style="display:flex;gap:22px;align-items:center">{tiny(GRAPHITE,48)}{tiny(GRAPHITE,24)}<span class="mono" style="font-size:12px;color:#55604f">48 / 24 px</span></div></div>
  <div style="background:{VOLT};border-radius:14px;display:flex;align-items:center;justify-content:center">{S_(GRAPHITE,dot=GRAPHITE,w=210)}</div>
  <div style="grid-column:1/3;background:{VOLT};display:flex;align-items:center;padding:0 40px;gap:30px">
    <div style="flex:1">{WM_(GRAPHITE,GRAPHITE,w=420)}<div style="font-size:16px;font-weight:500;margin-top:8px">by TTox.Tech &nbsp;·&nbsp; Android controller</div></div>{S_(GRAPHITE,dot=GRAPHITE,h=70)}</div>
 </div>
</section>'''
css=open('sheet.py').read().split("css=f'''")[1].split("'''")[0]
css=css.replace('{{','{').replace('}}','}')
for k,v in dict(GRAPHITE=GRAPHITE,CHALK=CHALK).items(): css=css.replace('{'+k+'}',v)
html=f'<!doctype html><html><head><meta charset="utf-8"><style>{css}</style></head><body>{page("linked")}{page("machined")}</body></html>'
open('variants.html','w').write(html)
