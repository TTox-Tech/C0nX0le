import math, sys
# ---------- design tokens ----------
GRAPHITE="#141815"; VOLT="#B5F45A"; CHALK="#EDF0E6"; CHASSIS="#26312B"; ALLOY="#A8B3A2"
SLANT=12                       # one italic angle for everything
T=math.tan(math.radians(SLANT))
S=22                           # stem weight
R_BIG=46; R_SM=10              # leaf corners: big on TL/BR, tight on TR/BL
DOT=(8,12,13)                  # stick offset x, y and radius

def rrect(x,y,w,h,tl,tr,br,bl):
    return (f"M{x+tl},{y} H{x+w-tr} A{tr},{tr} 0 0 1 {x+w},{y+tr} V{y+h-br} "
            f"A{br},{br} 0 0 1 {x+w-br},{y+h} H{x+bl} A{bl},{bl} 0 0 1 {x},{y+h-bl} "
            f"V{y+tl} A{tl},{tl} 0 0 1 {x+tl},{y} Z")

def leaf(x,y,w,h,s=S,big=R_BIG,sm=R_SM):
    outer=rrect(x,y,w,h,big,sm,big,sm)
    inner=rrect(x+s,y+s,w-2*s,h-2*s,big-s,max(sm-s,3),big-s,max(sm-s,3))
    return outer+" "+inner

def sk(x,y,base):   # skew point about baseline y=base (x' = x + T*(base-y))
    return x+T*(base-y), y

# ---------- the symbol: two identical wells, 180° rotational symmetry ----------
def symbol(fill_a, fill_b=None, dot=None, unit=120):
    fill_b=fill_b or fill_a; dot=dot or fill_a
    W,H=96,120; GAP=16
    s=S; base=H
    g=[]
    for i,(ox,f) in enumerate([(0,fill_a),(W+GAP,fill_b)]):
        g.append(f'<path fill="{f}" fill-rule="evenodd" d="{leaf(ox,0,W,H)}"/>')
    # dot: stick displaced along the travel diagonal; well 2 = well 1 rotated 180°
    cx,cy=W/2,H/2; dx,dy,r=DOT
    p1=sk(cx-dx, cy+dy, base); p2=sk(W+GAP+W-(cx-dx), H-(cy+dy), base)
    paths="\n".join(g)
    wtot=2*W+GAP+T*H
    body=f'<g transform="matrix(1,0,{-T},1,{T*H},0)">{paths}</g>'
    dots=(f'<circle cx="{p1[0]+0:.2f}" cy="{p1[1]}" r="{r}" fill="{dot}"/>'
          f'<circle cx="{p2[0]:.2f}" cy="{p2[1]}" r="{r}" fill="{dot}"/>')
    return body+dots, wtot, H

# ---------- wordmark glyphs (upright, skewed as a group) ----------
CAP=120; XH=92
def glyph_C(x):
    W=96; return W, (f'<path fill-rule="evenodd" d="{leaf(x,0,W,CAP)}"/>',
                     f'<rect x="{x+W/2}" y="{S+20}" width="{W}" height="{CAP-2*S-40}"/>')
def glyph_0(x):
    W=96; return W, (f'<path fill-rule="evenodd" d="{leaf(x,0,W,CAP)}"/>',None)
def glyph_n(x):
    W=88; y=CAP-XH
    outer=rrect(x,y,W,XH,R_SM,R_BIG-4,0,0)
    inner=rrect(x+S,y+S,W-2*S,XH,3,R_BIG-4-S,0,0)   # counter, cut out with a mask
    return W,(f'<path d="{outer}"/>',f'<path d="{inner}"/>')
def glyph_X(x, weave=False, pid="x"):
    W=104; sw=S*1.1
    a=f'x1="{x-8}" y1="{-12}" x2="{x+W+8}" y2="{CAP+12}"'   # the \ stroke
    b=f'x1="{x+W+8}" y1="{-12}" x2="{x-8}" y2="{CAP+12}"'   # the / stroke
    if not weave:
        return W,(f'<g stroke-width="{sw}" stroke="currentColor"><line {a}/><line {b}/></g>', 'CLIP')
    m=(f'<mask id="{pid}xw" maskUnits="userSpaceOnUse" x="-200" y="-200" width="2400" height="600">'
       f'<rect x="-200" y="-200" width="2400" height="600" fill="#fff"/><line {a} stroke="#000" stroke-width="{sw+12}"/></mask>')
    return W,(f'{m}<g stroke-width="{sw}" stroke="currentColor"><line {b} mask="url(#{pid}xw)"/><line {a}/></g>', 'CLIP')
def glyph_l(x):
    W=S+16
    return W,(f'<path d="{rrect(x,0,S,CAP,R_SM,R_SM,0,0)} {rrect(x,CAP-S,W,S,0,0,R_SM,R_SM)}"/>',None)
def glyph_e(x):
    W=90; y=CAP-XH
    ring=leaf(x,y,W,XH,big=R_BIG-6,sm=R_SM)
    bar=f'M{x+S/2},{y+XH/2-S/2+2} H{x+W-S/2} V{y+XH/2+S/2-2} H{x+S/2} Z'
    return W,(f'<path fill-rule="evenodd" d="{ring}"/><path d="{bar}"/>',
              f'<rect x="{x+W/2+4}" y="{y+XH/2+S/2-2}" width="{W}" height="{XH/2-S/2-S+6}"/>')

def wordmark(fill, dotfill, pid='w', style='plain'):
    seq=[glyph_C,glyph_0,glyph_n,glyph_X,glyph_0,glyph_l,glyph_e]
    GAPS=[16,14,10,10,14,8]  # optical spacing
    x=0; parts=[]; defs=[]; zero_centers=[]
    for i,gf in enumerate(seq):
        w,(shape,cut)=gf(x, weave=(style=='linked'), pid=pid) if gf is glyph_X else gf(x)
        if gf is glyph_0 and style=='machined':
            o=S/2; ip=rrect(x+o,o,w-2*o,CAP-2*o,R_BIG-o,2,R_BIG-o,2)
            cut=f'<path d="{ip}" fill="none" stroke="#000" stroke-width="3.2"/>'
        if gf is glyph_0: zero_centers.append((x+w/2, CAP/2, len(zero_centers)))
        if cut=='CLIP':
            cid=f"{pid}c{i}"; defs.append(f'<clipPath id="{cid}"><rect x="{x}" y="0" width="{w}" height="{CAP}"/></clipPath>')
            parts.append(f'<g clip-path="url(#{cid})" color="{fill}">{shape}</g>')
        elif cut:
            mid=f"{pid}m{i}"; defs.append(f'<mask id="{mid}" maskUnits="userSpaceOnUse" x="-50" y="-50" width="2000" height="400"><rect x="-50" y="-50" width="2000" height="400" fill="#fff"/><g fill="#000">{cut}</g></mask>')
            parts.append(f'<g mask="url(#{mid})">{shape}</g>')
        else: parts.append(shape)
        x+=w+(GAPS[i] if i<len(GAPS) else 0)
    total=x
    body=f'<defs>{"".join(defs)}</defs><g fill="{fill}" transform="matrix(1,0,{-T},1,{T*CAP},0)">{"".join(parts)}</g>'
    # dots: the same displaced stick as the symbol (first 0 = well A, second 0 = well B)
    dx,dy,r=DOT
    for cx,cy,k in zero_centers:
        px,py=(cx-dx,cy+dy) if k==0 else (cx+dx,cy-dy)
        X,Y=sk(px,py,CAP)
        if style=='machined':
            body+=f'<circle cx="{X:.2f}" cy="{Y}" r="{r-2}" fill="{dotfill}"/><circle cx="{X:.2f}" cy="{Y}" r="{r+2.2}" fill="none" stroke="{dotfill}" stroke-width="2"/>'
        else: body+=f'<circle cx="{X:.2f}" cy="{Y}" r="{r}" fill="{dotfill}"/>'
    return body, total+T*CAP, CAP

def svg(inner,w,h,pad=0,bg=None):
    W,H=w+2*pad,h+2*pad
    b=f'<rect width="{W}" height="{H}" fill="{bg}"/>' if bg else ''
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W:.2f} {H:.2f}" width="{W:.0f}" height="{H:.0f}">'
            f'{b}<g transform="translate({pad},{pad})">{inner}</g></svg>')
