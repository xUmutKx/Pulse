"""An Android vector drawable as an SVG: python3 vector.py in.xml out.svg"""
import sys,re
import xml.etree.ElementTree as E
A='{http://schemas.android.com/apk/res/android}'
def col(c):
    c=c.lstrip('#')
    if len(c)==3:c=''.join(x*2 for x in c)
    return ('#'+c[2:],int(c[:2],16)/255) if len(c)==8 else ('#'+c,1)
def run(src,dst,pre):
    r=E.parse(src).getroot();n=[0];defs=[]
    def paint(el,name):
        v=el.get(A+name)
        for a in el:
            if a.tag.endswith('attr') and a.get('name')=='android:'+name:
                g=a.find('gradient');n[0]+=1;i=f'{pre}{n[0]}';rad=g.get(A+'type')=='radial'
                st=[(it.get(A+'offset'),it.get(A+'color')) for it in g.findall('item')] or [x for x in (('0',g.get(A+'startColor')),('.5',g.get(A+'centerColor')),('1',g.get(A+'endColor'))) if x[1]]
                s=''.join(f'<stop offset="{o}" stop-color="{col(c)[0]}" stop-opacity="{col(c)[1]:.3g}"/>' for o,c in st)
                defs.append(f'<radialGradient id="{i}" gradientUnits="userSpaceOnUse" cx="{g.get(A+"centerX")}" cy="{g.get(A+"centerY")}" r="{g.get(A+"gradientRadius")}">{s}</radialGradient>' if rad else f'<linearGradient id="{i}" gradientUnits="userSpaceOnUse" x1="{g.get(A+"startX")}" y1="{g.get(A+"startY")}" x2="{g.get(A+"endX")}" y2="{g.get(A+"endY")}">{s}</linearGradient>')
                return f'url(#{i})',1
        return col(v) if v else (None,1)
    def walk(el):
        o=''
        for c in el:
            if c.tag=='group':
                t='';g=lambda k,d='0':c.get(A+k,d)
                if g('translateX')!='0' or g('translateY')!='0':t+=f'translate({g("translateX")} {g("translateY")})'
                if g('rotation')!='0':t+=f'rotate({g("rotation")} {g("pivotX")} {g("pivotY")})'
                if g('scaleX','1')!='1' or g('scaleY','1')!='1':t+=f'translate({g("pivotX")} {g("pivotY")})scale({g("scaleX","1")} {g("scaleY","1")})translate(-{g("pivotX")} -{g("pivotY")})'
                o+=f'<g transform="{t}">{walk(c)}</g>'
            elif c.tag=='path':
                f,fa=paint(c,'fillColor');s,sa=paint(c,'strokeColor');fa*=float(c.get(A+'fillAlpha','1'));sa*=float(c.get(A+'strokeAlpha','1'))
                o+=f'<path d="{c.get(A+"pathData")}" fill="{f or "none"}"'+(f' fill-opacity="{fa:.3g}"' if fa<1 else '')+(' fill-rule="evenodd"' if c.get(A+'fillType')=='evenOdd' else '')
                if s:o+=f' stroke="{s}" stroke-width="{c.get(A+"strokeWidth","0")}"'+(f' stroke-opacity="{sa:.3g}"' if sa<1 else '')+''.join(f' {k}="{c.get(A+a)}"' for k,a in (('stroke-linecap','strokeLineCap'),('stroke-linejoin','strokeLineJoin')) if c.get(A+a))
                o+='/>'
        return o
    b=walk(r);open(dst,'w').write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {r.get(A+"viewportWidth")} {r.get(A+"viewportHeight")}">'+(f'<defs>{"".join(defs)}</defs>' if defs else '')+b+'</svg>')
run(sys.argv[1],sys.argv[2],sys.argv[3] if len(sys.argv)>3 else 'g')
