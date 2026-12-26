# each argument: one quoted view; drawn four at a time, joined below each other into out.png
cd $(dirname $0); o=$1; shift; n=""; for v in "$@"; do set -- $v; n="$n $3"; (timeout 100 bash go.sh $v 2>&1 | grep -E "^at|NEAR|top|gall|inside|hut|plates|ROAD|t [0-9]|Exc|failed|err [1-9]") & done; wait
python3 - $o $n <<'P'
import sys
from PIL import Image
a=[Image.open(f'{n}.png').convert('RGB') for n in sys.argv[2:]]
w=a[0].width; h=a[0].height; c=2 if len(a)>2 else 1; r=(len(a)+c-1)//c
im=Image.new('RGB',(w*c,h*r)); [im.paste(x,(w*(i%c),h*(i//c))) for i,x in enumerate(a)]; im.save(sys.argv[1])
P
