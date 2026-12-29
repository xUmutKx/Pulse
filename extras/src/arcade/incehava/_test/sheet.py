import sys
from PIL import Image
o=sys.argv[1];c=int(sys.argv[2]);W=int(sys.argv[3]);ims=[Image.open(f).convert('RGB') for f in sys.argv[4:]]
ims=[m.resize((W,int(m.height*W/m.width)),Image.LANCZOS) for m in ims];h=max(m.height for m in ims);r=-(-len(ims)//c)
s=Image.new('RGB',(W*c,h*r))
for i,m in enumerate(ims):s.paste(m,((i%c)*W,(i//c)*h))
s.save(o,quality=88)
