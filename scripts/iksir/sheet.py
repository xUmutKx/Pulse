import sys
from PIL import Image
o,cols,*f=sys.argv[1:];cols=int(cols);im=[Image.open(x).convert('RGB') for x in f];w=max(i.width for i in im);h=max(i.height for i in im);r=-(-len(im)//cols);s=Image.new('RGB',(w*cols+6*(cols-1),h*r+6*(r-1)),'white')
for n,i in enumerate(im):s.paste(i,((n%cols)*(w+6),(n//cols)*(h+6)))
s.save(o)
