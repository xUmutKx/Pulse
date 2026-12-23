"""Turns the AMOLED launcher bitmaps (git history before the vectors: drawable-nodpi/launch_*, folder in SRC) into line drawings. Needs: pip install potracer numpy pillow"""
import sys,os,glob,numpy as np,potrace
from PIL import Image
from multiprocessing import Pool
R=os.environ.get('SRC','src/')
def f(v): s='%.2f'%v; s=s.rstrip('0').rstrip('.'); return '0' if s in('-0','') else s
def path(mask,size,turd=30,alpha=1.0,opt=.35):
    # mask: bool array in large pixels; the result is in 0..108
    k=108/size; out=[]
    for o in (opt,opt*.8,opt*1.2,opt*.5,.2,.1,0):   # the tracer's curve joining can fail on an exact fit: the next tolerance then
        try: tr=potrace.Bitmap(~np.asarray(mask,bool)).trace(turdsize=turd,alphamax=alpha,opticurve=o>0,opttolerance=o); break
        except ValueError: pass
    for c in tr:
        p=lambda q:f(q.x*k)+','+f(q.y*k); s='M'+p(c.start_point)
        for g in c.segments: s+=('L'+p(g.c)+' '+p(g.end_point)) if g.is_corner else ('C'+p(g.c1)+' '+p(g.c2)+' '+p(g.end_point))
        out.append(s+'Z')
    return ''.join(out)
UP=6
def squircle(m,S):
    ys,xs=np.where(m); k=108/S; x0,x1,y0,y1=xs.min()*k,(xs.max()+1)*k,ys.min()*k,(ys.max()+1)*k
    cx,cy,r=(x0+x1)/2,(y0+y1)/2,((x1-x0)+(y1-y0))/4; yy,xx=np.mgrid[0:S:4,0:S:4]; X=np.abs((xx+.5)*k-cx)/r; Y=np.abs((yy+.5)*k-cy)/r; q=m[0:S:4,0:S:4]
    # one cubic a quarter: the handle that fits the old picture best
    t=np.linspace(0,1,200); best=None
    for h in np.arange(.55,1.0,.01):
        bx=3*(1-t)**2*t*h+3*(1-t)*t*t+t**3; by=(1-t)**3+3*(1-t)**2*t+3*(1-t)*t*t*h; o=np.interp(X.ravel(),bx,by,right=0).reshape(X.shape)>Y; e=(o!=q).sum()
        if best is None or e<best[0]: best=(e,h)
    h=best[1]*r
    if r>53.4 and best[1]<.9: pass
    return 'M%s,%sC%s,%s %s,%s %s,%sC%s,%s %s,%s %s,%sC%s,%s %s,%s %s,%sC%s,%s %s,%s %s,%sZ'%tuple(f(v) for v in (cx,cy-r,cx+h,cy-r,cx+r,cy-h,cx+r,cy,cx+r,cy+h,cx+h,cy+r,cx,cy+r,cx-h,cy+r,cx-r,cy+h,cx-r,cy,cx-r,cy-h,cx-h,cy-r,cx,cy-r))
def big(a):
    h,w=a.shape; return np.asarray(Image.fromarray(a.astype(np.float32),'F').resize((w*UP*192//w,h*UP*192//h),Image.LANCZOS))
def one(fn):
    n=os.path.basename(fn).split('.')[0]; im=np.asarray(Image.open(fn).convert('RGBA')).astype(np.float32); a=im[...,3]; l=im[...,:3].mean(2)*(a/255)
    A=big(a); L=big(l); S=A.shape[0]
    from PIL import ImageFilter
    L=np.asarray(Image.fromarray(np.clip(L,0,255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(2.5 if n!='launch_punk' else 1.5)))
    base='M54,2.25C94.5,2.25 105.75,13.5 105.75,54C105.75,94.5 94.5,105.75 54,105.75C13.5,105.75 2.25,94.5 2.25,54C2.25,13.5 13.5,2.25 54,2.25Z'
    body=squircle(A>127,S)
    # a grey part: its middle only (opened, so the soft edge of the white lines is not taken for one); the rest is white
    G={'launch_books':[(.68,85,205)],'launch_store':[(.8,100,225)],'launch_ttlite':[(.78,170,225),(.45,60,170)]}.get(n,[])
    from PIL import ImageFilter
    layers=[]; rest=L>127
    for o,a0,a1 in G:
        m=Image.fromarray((((L>a0)&(L<=a1))*255).astype(np.uint8)).filter(ImageFilter.MinFilter(17)).filter(ImageFilter.MaxFilter(17)).filter(ImageFilter.GaussianBlur(3)); m=np.asarray(m)>127
        g=np.asarray(Image.fromarray((m*255).astype(np.uint8)).filter(ImageFilter.MaxFilter(5)))>0
        layers.append((o,path(m,S,turd=1200,opt=.8))); rest&=~m
    if G:
        rest=np.asarray(Image.fromarray((rest*255).astype(np.uint8)).filter(ImageFilter.MinFilter(7)).filter(ImageFilter.MaxFilter(7)))>127
    layers.append((1.0,path(rest,S,turd=60 if not G else 400,opt=1.4)))
    return n,body,layers
def grow(p,k):
    import re
    return re.sub(r'(-?[\d.]+),(-?[\d.]+)',lambda m:f(54+(float(m[1])-54)*k)+','+f(54+(float(m[2])-54)*k),p)
def write(r):
    n,body,layers=r
    if n not in('launch_ai','launch_punk'): layers=[(o,grow(p,54/51.75)) for o,p in layers]   # every tile the same size
    body=grow('M54,0C94.5,0 108,13.5 108,54C108,94.5 94.5,108 54,108C13.5,108 0,94.5 0,54C0,13.5 13.5,0 54,0Z',1)
    x='<?xml version="1.0" encoding="utf-8"?>\n<!-- AMOLED launcher icon, drawn as lines and curves: sharp at every size -->\n<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n    <path android:fillColor="#FF000000" android:pathData="%s" />\n'%body
    s='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="512" height="512">\n  <path fill="#000" d="%s"/>\n'%body
    for o,p in layers:
        if not p: continue
        x+='    <path android:fillColor="#%02XFFFFFF" android:pathData="%s" />\n'%(round(o*255),p); s+='  <path fill="#fff"%s d="%s"/>\n'%('' if o==1 else ' fill-opacity="%g"'%o,p)
    open('xml/%s.xml'%n,'w').write(x+'</vector>\n'); open('svg/%s.svg'%n,'w').write(s+'</svg>\n'); return n,len(x)
if __name__=='__main__':
    l=sorted(x for x in glob.glob(R+'launch_*') if 'glass' not in x)
    with Pool(4) as p: print([write(r) for r in p.imap_unordered(one,l)])
