#!/usr/bin/env python3
"""glyphs.js -> hearth.woff2 (10 units an em, 100 font units a pixel)."""
import json,os,subprocess
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
h=os.path.dirname(os.path.abspath(__file__))+'/..'
d=json.loads(subprocess.check_output(['node','-e','const g=require("%s/glyphs.js");const o={};for(const k of [...Object.keys(g.GLY),...Object.keys(g.COMP)])o[k]=g.glyph(k);console.log(JSON.stringify(o))'%os.path.abspath(h)]))
U=100;names=['.notdef','space'];cm={32:'space',160:'space'};gl={};mt={'.notdef':(500,0),'space':(300,0)}
def empty():return TTGlyphPen(None).glyph()
gl['.notdef']=empty();gl['space']=empty()
for ch,g in d.items():
    n='u%04X'%ord(ch);names.append(n);cm[ord(ch)]=n;p=TTGlyphPen(None)
    for y,r in g['rows']:
        x=0
        while x<len(r):
            if r[x]!='#':x+=1;continue
            e=x
            while e<len(r) and r[e]=='#':e+=1
            t=(7-y)*U;b=t-U
            p.moveTo((x*U,b));p.lineTo((x*U,t));p.lineTo((e*U,t));p.lineTo((e*U,b));p.closePath();x=e
    gl[n]=p.glyph();mt[n]=((g['w']+1)*U,0)
fb=FontBuilder(1000,isTTF=True);fb.setupGlyphOrder(names);fb.setupCharacterMap(cm);fb.setupGlyf(gl);fb.setupHorizontalMetrics(mt)
fb.setupHorizontalHeader(ascent=900,descent=-300);fb.setupNameTable({'familyName':'Hearth','styleName':'Regular'});fb.setupOS2(sTypoAscender=900,sTypoDescender=-300,sTypoLineGap=0,usWinAscent=900,usWinDescent=300,sxHeight=500,sCapHeight=700);fb.setupPost()
fb.font.flavor='woff2';fb.save(h+'/hearth.woff2');print(len(names),'glyphs',os.path.getsize(h+'/hearth.woff2'))
