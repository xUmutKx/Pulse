import sys
from PIL import Image
o=sys.argv[1];c=int(sys.argv[2]);a=[Image.open(f) for f in sys.argv[3:]];w,h=a[0].size;k=min(1,1900/(w*c));w2,h2=int(w*k),int(h*k);S=Image.new('RGB',(w2*c,h2*(-(-len(a)//c))))
for i,x in enumerate(a):S.paste(x.convert('RGB').resize((w2,h2)),(i%c*w2,i//c*h2))
S.save(o,quality=88)
