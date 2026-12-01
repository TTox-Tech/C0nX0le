import sys,os; sys.path.insert(0,os.path.dirname(__file__))
from gen import *
out=sys.argv[1]
def w(name,txt): open(os.path.join(out,name),'w').write(txt+"\n")
for nm,fill in [("volt",VOLT),("graphite",GRAPHITE),("chalk",CHALK)]:
    s,sw,sh=symbol(fill); w(f"c0nx0le-symbol-{nm}.svg",svg(s,sw,sh,pad=sh/4))
    s,ww,wh=wordmark(fill,fill); w(f"c0nx0le-wordmark-{nm}.svg",svg(s,ww,wh,pad=12))
s,sw,sh=symbol(VOLT); w("c0nx0le-icon-launcher.svg",svg(f'<g transform="translate({(432-sw*1.15)/2},{(432-sh*1.15)/2}) scale(1.15)">{s}</g>',432,432,bg=GRAPHITE))
