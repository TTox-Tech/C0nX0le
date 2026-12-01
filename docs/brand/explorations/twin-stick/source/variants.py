import sys,re; sys.path.insert(0,'.')
from gen import *
H=120
SKT=lambda h=H: f'matrix(1,0,{-T},1,{T*h},0)'
BIG='<rect x="-200" y="-200" width="2400" height="600" fill="#fff"/>'
def M(id,inner): return f'<mask id="{id}" maskUnits="userSpaceOnUse" x="-200" y="-200" width="2400" height="600">{BIG}{inner}</mask>'

# ---------- Variant 1: LINKED (woven wells) ----------
LW=116; LOX=62; LGAP=6; LDOT=(14,12,13)
def linked(fill, dotfill=None, pid="L"):
    A=leaf(0,0,LW,H); B=leaf(LOX,0,LW,H)
    clips=(f'<clipPath id="{pid}t"><rect x="-200" y="-200" width="2400" height="{200+H/2}"/></clipPath>'
           f'<clipPath id="{pid}b"><rect x="-200" y="{H/2}" width="2400" height="400"/></clipPath>')
    ko=lambda P,c: f'<g clip-path="url(#{pid}{c})"><path d="{P}" fill="#000" fill-rule="evenodd" stroke="#000" stroke-width="{LGAP*2}"/></g>'
    body=(f'<defs>{clips}{M(pid+"mA",ko(B,"t"))}{M(pid+"mB",ko(A,"b"))}</defs>'
          f'<g transform="{SKT()}" fill="{fill}"><path d="{A}" fill-rule="evenodd" mask="url(#{pid}mA)"/>'
          f'<path d="{B}" fill-rule="evenodd" mask="url(#{pid}mB)"/></g>')
    dx,dy,r=LDOT; cx,cy=LW/2,H/2
    for px,py in [(cx-dx,cy+dy),(LOX+LW-(cx-dx),H-(cy+dy))]:
        X,Y=sk(px,py,H); body+=f'<circle cx="{X:.2f}" cy="{Y}" r="{r}" fill="{dotfill or fill}"/>'
    return body, LOX+LW+T*H, H

# ---------- Variant 2: MACHINED (inline bezel + grooved cap) ----------
INL=3.2
def inline_path(x,y,w,h,big=R_BIG,sm=R_SM):
    o=S/2; return rrect(x+o,y+o,w-2*o,h-2*o,big-o,max(sm-o,2),big-o,max(sm-o,2))
def machined(fill, dotfill=None, pid="Mc", inline=True):
    W=96;GAP=16
    rings=[leaf(0,0,W,H),leaf(W+GAP,0,W,H)]
    lines=[inline_path(0,0,W,H),inline_path(W+GAP,0,W,H)]
    # inline groove breaks at the travel-diagonal corners (TL of A, BR of B) -> reads as a turned bezel
    ko="".join(f'<path d="{l}" fill="none" stroke="#000" stroke-width="{INL}"/>' for l in lines)
    gaps=(f'<g fill="#fff"><circle cx="{21.2}" cy="{21.2}" r="9"/>'
          f'<circle cx="{W+GAP+W-21.2}" cy="{H-21.2}" r="9"/></g>')
    body=(f'<defs>{M(pid+"m",ko+gaps if inline else "")}</defs><g transform="{SKT()}" fill="{fill}" mask="url(#{pid}m)">'
          + "".join(f'<path d="{p}" fill-rule="evenodd"/>' for p in rings) + '</g>')
    dx,dy,r=DOT; cx,cy=W/2,H/2
    for px,py in [(cx-dx,cy+dy),(W+GAP+W-(cx-dx),H-(cy+dy))]:
        X,Y=sk(px,py,H)
        body+=(f'<circle cx="{X:.2f}" cy="{Y}" r="{r-2}" fill="{dotfill or fill}"/>'
               f'<circle cx="{X:.2f}" cy="{Y}" r="{r+2.2}" fill="none" stroke="{dotfill or fill}" stroke-width="2"/>')
    return body, 2*W+GAP+T*H, H

# ---------- wordmarks ----------
def wm_linked(fill, dotfill, pid="WL"):
    """Base wordmark, but the X is woven: the \\ stroke passes over the / stroke with a gap."""
    s,w,h=wordmark(fill,dotfill,pid=pid)
    return s,w,h
def wm_machined(fill, dotfill, pid="WM"):
    s,w,h=wordmark(fill,dotfill,pid=pid)
    return s,w,h
