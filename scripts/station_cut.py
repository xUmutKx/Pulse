"""The space station of the desktops (assets/space/station.webp), cut out of NASA photo S130E012188 (public domain, taken from the shuttle Endeavour in February 2010).
pip install pillow numpy scipy; python3 -I scripts/station_cut.py s130e012188~orig.jpg station.webp check.png"""
import sys,numpy as np
from PIL import Image,ImageFilter
from scipy import ndimage as nd
im=Image.open(sys.argv[1]).convert('RGB');a=np.asarray(im).astype(float);a=a[:int(a.shape[0]*.955)]
bg=np.stack([nd.gaussian_filter(nd.minimum_filter(a[...,i],61),60) for i in range(3)],2)
# the sky is a dark blue: what is warmer or brighter than it belongs to the station
d=np.maximum((a-bg).max(2),0);warm=a[...,0]-a[...,2]*.75
s=nd.gaussian_filter(d,1.0)
core=(s>26)|((warm>16)&(s>12))
core=nd.binary_closing(core,iterations=5);lab,n=nd.label(nd.binary_dilation(core,iterations=6));sz=np.bincount(lab.ravel());sz[0]=0
m=(lab==sz.argmax())&core
# small holes are panels in shade, large ones are sky
inv,k=nd.label(~m);hs=np.bincount(inv.ravel());m|=(hs<2500)[inv]
P=60;mm=np.pad(m,P);m=nd.binary_closing(mm,structure=nd.generate_binary_structure(2,1),iterations=17)[P:-P,P:-P]
inv,k=nd.label(~m);hs=np.bincount(inv.ravel());m|=(hs<4500)[inv]
soft=np.clip((nd.gaussian_filter(m.astype(float),1.1)-.35)/.5,0,1)
al=np.clip(np.maximum(soft*np.clip((s-3)/14,0,1)*0+soft,nd.binary_erosion(m,iterations=3)*1.),0,1)
ys,xs=np.where(al>.2);x0,x1,y0,y1=xs.min(),xs.max(),ys.min(),ys.max();print(x0,x1,y0,y1)
c=(x0+x1)/2;e=(y0+y1)/2;r=max(x1-x0,y1-y0)/2*1.03
rgb=np.clip(a-bg*(1-al[...,None]),0,255)
o=Image.fromarray(np.dstack([rgb,al*255]).astype('uint8'),'RGBA').crop((int(c-r),int(e-r),int(c+r),int(e+r)))
p=np.asarray(o).astype(float);p[...,:3]*=p[...,3:]/255
q=[Image.fromarray(p[...,i].astype('float32')).resize((1024,1024),Image.LANCZOS) for i in range(4)];q=np.dstack([np.asarray(i) for i in q]).clip(0,255);A=np.maximum(q[...,3:],1)
q[...,:3]=np.clip(q[...,:3]*255/A,0,255);o=Image.fromarray(q.astype('uint8'),'RGBA').filter(ImageFilter.UnsharpMask(1,50,2));o.save(sys.argv[2],quality=88,method=6)
t=Image.new('RGB',(2048,1024),(190,200,215));t.paste((10,16,30),(1024,0,2048,1024));t.paste(o,(0,0),o);t.paste(o,(1024,0),o);t.save(sys.argv[3])
