# cuts the pieces out (black and white picture) -> cut_<id>.png
from PIL import Image,ImageChops
import numpy as np,sys,glob,re
for f in glob.glob('ch/ar_*_0.png'):
    g=re.search('ar_(\w+)_0',f).group(1);a=np.asarray(Image.open(f).convert('RGB')).astype(float);b=np.asarray(Image.open(f.replace('_0.','_1.')).convert('RGB')).astype(float);bg=b[3,600]-a[3,600];al=1-np.clip(((b-a)/bg).mean(2),0,1);al=np.where(al>.97,1,np.where(al<.03,0,al));c=np.where(al[...,None]>0,a/np.maximum(al[...,None],.02),0).clip(0,255);im=Image.fromarray(np.dstack([c,al*255]).astype('uint8'),'RGBA');im.save('ch/cut_%s.png'%g)
