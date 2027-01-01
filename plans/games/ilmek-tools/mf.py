import sys
from fontTools.ttLib import TTFont
from fontTools.merge import Merger
a=sys.argv
fs=[]
for i,f in enumerate(a[3:]):
    t=TTFont(f); t.flavor=None
    for x in('GSUB','GPOS','GDEF','kern'): 
        if x in t and x!='GDEF' : del t[x]
    if 'GDEF' in t: del t['GDEF']
    p=f'/tmp/mf{i}.ttf'; t.save(p); fs.append(p)
m=Merger().merge(fs)
for n in m['name'].names:
    if n.nameID in(1,16,4): n.string=a[1]
m.save(a[2]+'.ttf'); m.flavor='woff2'; m.save(a[2]+'.woff2')
cm=m.getBestCmap(); print(a[1],[c for c in 'ABCabcğüşıöçİĞÜŞÖÇ0123·’' if ord(c) not in cm])
