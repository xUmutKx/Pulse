"""The Material glass launcher icons as line drawings, eight colours sharing one drawing each. Run after iconvector.py:  python3 glassicons.py <res folder>"""
import re,os,glob,sys,json,numpy as np
from PIL import Image,ImageFilter
from multiprocessing import Pool
import iconvector as T
R=T.R; f=T.f
K=46.125; H=.80*K
SQ='M54,%sC%s,%s %s,%s %s,54C%s,%s %s,%s 54,%sC%s,%s %s,%s %s,54C%s,%s %s,%s 54,%sZ'
def sq(r):
    a=54-r;b=54+r;h=.8*r;p=f(54+h);m=f(54-h);a=f(a);b=f(b)
    return SQ%(a,p,a,b,m,b,b,p,p,b,b,m,b,a,p,a,a,m,m,a,a)
HAND={
 'calc':[(1,'M37,30H71A3,3 0 0 1 74,33V41A3,3 0 0 1 71,44H37A3,3 0 0 1 34,41V33A3,3 0 0 1 37,30Z'+''.join('M%g,%gm-4.6,0a4.6,4.6 0 1 0 9.2,0a4.6,4.6 0 1 0 -9.2,0Z'%(x,y) for x,y in((38.6,53),(54,53),(69.4,53),(38.6,64.5),(54,64.5),(38.6,76),(54,76)))+'M69.4,59.9A4.6,4.6 0 0 1 74,64.5V76A4.6,4.6 0 0 1 64.8,76V64.5A4.6,4.6 0 0 1 69.4,59.9Z')],
 'files':[(.55,'M31,36A6,6 0 0 1 37,30H47.5A6,6 0 0 1 51.8,31.8L56.5,36.5H71A6,6 0 0 1 77,42.5V44H31Z'),(1,'M31,47H77V71A6,6 0 0 1 71,77H37A6,6 0 0 1 31,71Z')],
 'messages':[(.55,'M46,27H58A17,17 0 0 1 74.6,40.5H50A17,17 0 0 0 33.5,57.5A17,17 0 0 1 29,44A17,17 0 0 1 46,27Z'),(1,'M50,43.5H65A14,14 0 0 1 79,57.5A14,14 0 0 1 65,71.5H62.5V80.5A1.5,1.5 0 0 1 60,81.6L49,71.5A14,14 0 0 1 50,43.5Z')],
}
FROMLINE=['books','browser','weather','ttlite','store','punk','ai','noise','keyboard','localsend','panels','rotabul','tcmini','tempmail','ucuzbul','aone']
def num(p,fn):  # the line icon's path (absolute M C L Z only) moved into the smaller glass
    return re.sub(r'(-?[\d.]+),(-?[\d.]+)',lambda m:f(54+(float(m[1])-54)*fn)+','+f(54+(float(m[2])-54)*fn),p)
def glyph(fn):
    n=os.path.basename(fn)[7:-11]
    if n in HAND: return n,HAND[n]
    if n in FROMLINE:
        x=open('xml/launch_%s.xml'%n).read(); l=re.findall(r'fillColor="#(..)FFFFFF" android:pathData="([^"]*)"',x)
        return n,[(round(int(a,16)/255,2),num(p,.86 if n in('ai','punk') else .8817 if n in('books','weather','browser') else .8542)) for a,p in l]
    im=np.asarray(Image.open(fn).convert('RGBA')).astype(np.float32); l=im[...,:3].mean(2)*(im[...,3]/255); yy,xx=np.mgrid[0:192,0:192]
    # the rim is outside the drawing
    q=(np.abs(xx-95.5)/82)**3.2+(np.abs(yy-95.5)/82)**3.2; l[q>.80]=0
    L=T.big(l); L=np.asarray(Image.fromarray(np.clip(L,0,255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(3)))
    p=T.path(L>92,L.shape[0],turd=60,opt=1.4)
    def rim(c): return all((abs(float(x)-54)/46)**3.2+(abs(float(y)-54)/46)**3.2>.74 and float(x)<54 and float(y)<54 for x,y in re.findall(r'(-?[\d.]+),(-?[\d.]+)',c))
    return n,[(1.0,''.join('M'+c for c in p.split('M')[1:] if not rim(c)))]
TONES={'':(0xE0,(19,38,66),(12,23,42),(150,174,220),(128,151,198)),'_purple':(0xE0,(54,42,84),(32,24,54),(214,200,244),(182,164,222)),'_pink':(0xE0,(80,40,62),(50,24,40),(244,200,222),(220,168,196)),
 '_cyan':(0xE0,(26,60,74),(14,38,50),(182,226,238),(146,198,214)),'_green':(0xE0,(30,64,46),(16,40,28),(190,236,204),(154,208,172)),'_amber':(0xE0,(78,60,30),(50,36,16),(244,220,170),(218,188,132)),
 '_navy':(0x93,(32,58,98),(24,46,78),(150,174,220),(128,151,198)),'_sky':(0x93,(42,74,124),(33,60,100),(150,174,220),(128,151,198))}
hx=lambda a,c:'#%02X%02X%02X%02X'%((a,)+tuple(int(v) for v in c))
mid=lambda a,b,t:tuple(round(a[i]+(b[i]-a[i])*t) for i in range(3))
if __name__=='__main__':
    ROOT=sys.argv[1]  # res folder to write into
    for d in('drawable','color','color-v24','values'): os.makedirs(ROOT+'/'+d,exist_ok=True)
    os.makedirs('svg_glass',exist_ok=True)
    A='xmlns:android="http://schemas.android.com/apk/res/android"'; HD='<?xml version="1.0" encoding="utf-8"?>\n'
    strs=[('lg_body',sq(K)),('lg_rim',sq(K-.6))]
    grad={}
    for t,(ba,b0,b1,g0,g1) in TONES.items():
        n=t or '_blue'; rim=mid(b0,(170,192,232),.55)
        for part,(c0,c1,a0,a1) in {'body':(b0,b1,ba,ba),'glyph':(g0,g1,255,255),'soft':(g0,g1,140,140),'rim':(rim,rim,0xA0,0x38)}.items():
            grad[t,part]=(c0,c1,a0,a1); cm=mid(c0,c1,.5)
            open(ROOT+'/color/lg_%s%s.xml'%(part,n),'w').write(HD+'<selector %s><item android:color="%s" /></selector>\n'%(A,hx((a0+a1)//2,cm)))
            open(ROOT+'/color-v24/lg_%s%s.xml'%(part,n),'w').write(HD+'<gradient %s android:type="linear" android:startX="54" android:startY="8" android:endX="54" android:endY="100" android:startColor="%s" android:endColor="%s" />\n'%(A,hx(a0,c0),hx(a1,c1)))
    with Pool(4) as p: gl=sorted(p.map(glyph,sorted(glob.glob(R+'launch_*_glass.*'))))
    for n,ls in gl:
        for i,(o,p) in enumerate(ls): strs.append(('lg_%s%s'%(n,'' if len(ls)==1 else '_%d'%i),p))
        for t in TONES:
            c=t or '_blue'
            x=HD+'<vector %s android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n    <path android:fillColor="@color/lg_body%s" android:pathData="@string/lg_body" />\n    <path android:strokeColor="@color/lg_rim%s" android:strokeWidth="1.2" android:pathData="@string/lg_rim" />\n'%(A,c,c)
            s='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="512" height="512">\n  <defs>'
            for part in('body','glyph','soft','rim'):
                c0,c1,a0,a1=grad[t,part]; s+='<linearGradient id="%s" gradientUnits="userSpaceOnUse" x1="54" y1="8" x2="54" y2="100"><stop stop-color="rgb%s" stop-opacity="%.2f"/><stop offset="1" stop-color="rgb%s" stop-opacity="%.2f"/></linearGradient>'%(part,str(c0).replace(' ',''),a0/255,str(c1).replace(' ',''),a1/255)
            s+='</defs>\n  <path fill="url(#body)" d="%s"/>\n  <path fill="none" stroke="url(#rim)" stroke-width="1.2" d="%s"/>\n'%(sq(K),sq(K-.6))
            for i,(o,p) in enumerate(ls):
                part='glyph' if o>.95 else 'soft'
                x+='    <path android:fillColor="@color/lg_%s%s" android:pathData="@string/lg_%s%s" />\n'%(part,c,n,'' if len(ls)==1 else '_%d'%i); s+='  <path fill="url(#%s)" d="%s"/>\n'%(part,p)
            open(ROOT+'/drawable/launch_%s_glass%s.xml'%(n,t),'w').write(x+'</vector>\n'); open('svg_glass/launch_%s_glass%s.svg'%(n,t),'w').write(s+'</svg>\n')
    open(ROOT+'/values/launch_glass_paths.xml','w').write(HD+'<!-- The drawings of the Material glass launcher icons, one time each: the eight colours share them. Written by tools/glassicons.py -->\n<resources>\n'+''.join('    <string name="%s" translatable="false">%s</string>\n'%s for s in strs)+'</resources>\n')
    print(len(gl),max((len(p),n) for n,p in strs),sum(len(p) for n,p in strs))
