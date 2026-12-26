import sys
from PIL import Image
a=[Image.open(f+'.png').convert('RGB') for f in sys.argv[1:]]; w,h=a[0].size
im=Image.new('RGB',(w*len(a),h)); [im.paste(x,(w*i,0)) for i,x in enumerate(a)]; im.save('d.png')
