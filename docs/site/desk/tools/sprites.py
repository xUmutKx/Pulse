import os,sys,json,glob
from PIL import Image,ImageFilter,ImageEnhance,ImageChops
sys.path.insert(0,'/tmp/w');from apps import APPS,EXTRA
D={'11':'/home/claude/mainw/app/src/main/assets/icons/win11','7':'/tmp/pk/icons-win7','xp':'/tmp/pk/icons-xp','95':'/tmp/pk/icons-win95'}
def find(pack,key):
    for f in glob.glob(D[pack]+'/**/'+key+'.*',recursive=True):return Image.open(f).convert('RGBA')
    print('MISSING',pack,key);return None
C=96
def fit(im,pixel=False,pad=2):
    bb=im.getchannel('A').point(lambda a:255 if a>12 else 0).getbbox();im=im.crop(bb) if bb else im
    if pixel:
        k=max(1,round((C-pad*2)/max(im.size)*1)) if max(im.size)<=48 else 1;im=im.resize((im.width*k,im.height*k),Image.NEAREST) if k>1 else im
        if max(im.size)>C:im.thumbnail((C,C),Image.NEAREST)
    else:
        s=min((C-pad*2)/im.width,(C-pad*2)/im.height);im=im.resize((max(1,round(im.width*s)),max(1,round(im.height*s))),Image.LANCZOS)
    o=Image.new('RGBA',(C,C),(0,0,0,0));o.alpha_composite(im,((C-im.width)//2,(C-im.height)//2));return o
PAL=[(0,0,0),(128,0,0),(0,128,0),(128,128,0),(0,0,128),(128,0,128),(0,128,128),(192,192,192),(128,128,128),(255,0,0),(0,255,0),(255,255,0),(0,0,255),(255,0,255),(0,255,255),(255,255,255),(255,251,150),(160,160,164),(255,190,120)]
def to95(im):
    """A picture made the way Windows 95 kept one: 32x32, its sixteen colours, a hard black edge at the foot and the right."""
    im=fit(im,pad=0);bg=im.resize((32,32),Image.LANCZOS);a=bg.getchannel('A').point(lambda v:255 if v>110 else 0);rgb=ImageEnhance.Contrast(ImageEnhance.Color(bg.convert('RGB')).enhance(1.7)).enhance(1.25)
    pi=Image.new('P',(1,1));fl=[c for p in PAL for c in p];pi.putpalette(fl+[0]*(768-len(fl)));q=rgb.quantize(palette=pi,dither=Image.Dither.NONE).convert('RGB');o=Image.new('RGBA',(32,32),(0,0,0,0));o.paste(q,(0,0),a);p=o.load();m=a.load()
    for y in range(32):
        for x in range(32):
            if m[x,y] and (x==31 or y==31 or not m[min(31,x+1),y] or not m[x,min(31,y+1)]):p[x,y]=(0,0,0,255)
            elif m[x,y] and (x==0 or y==0 or not m[x-1,y] or not m[x,y-1]):p[x,y]=(128,128,128,255)
    return o.resize((96,96),Image.NEAREST)
def shadow(im,dx,dy,r,al):
    a=im.getchannel('A').filter(ImageFilter.GaussianBlur(r)).point(lambda v:int(v*al));s=Image.new('RGBA',im.size,(0,0,0,0));k=Image.new('RGBA',im.size,(0,0,0,255));k.putalpha(a);s.alpha_composite(k,(dx,dy));s.alpha_composite(im);return s
def toxp(im):
    im=fit(im,pad=5);r=ImageEnhance.Color(im).enhance(1.35);r=ImageEnhance.Brightness(r).enhance(1.04);r.putalpha(im.getchannel('A'));return shadow(r,3,3,2.2,.45)
def to7(im):
    im=fit(im,pad=5);a=im.getchannel('A');g=Image.new('L',(C,C),0);gp=g.load()
    for y in range(C):
        for x in range(C):
            if y<C*.52-((x-C/2)/C)**2*22:gp[x,y]=int(118*(1-y/C*1.1))
    w=Image.new('RGBA',(C,C),(255,255,255,255));w.putalpha(ImageChops.multiply(g,a));o=im.copy();o.alpha_composite(w);return shadow(o,0,3,2.5,.5)
def get(look,key):
    src,k=(key[1:].split(':') if key[0]=='@' else (look,key));im=find(src,k)
    if im is None:return Image.new('RGBA',(C,C))
    if src==look:
        if look!='95':return fit(im)
        n=im if max(im.size)<=48 else im
        # the pack keeps some of its pictures three times as big: back to the pixels they were drawn in
        if im.width%3==0 and im.width>=96:n=im.resize((im.width//3,im.height//3),Image.NEAREST)
        return fit(n,True,0)
    return {'95':to95,'xp':toxp,'7':to7}[look](im)
out=sys.argv[1];order=[a[0] for a in APPS]+[e[0] for e in EXTRA];cols=10
for li,look in enumerate(['11','7','xp','95']):
    keys=[a[4+li] for a in APPS]+[e[1+li] for e in EXTRA];n=len(keys);S=Image.new('RGBA',(cols*C,-(-n//cols)*C),(0,0,0,0))
    for i,k in enumerate(keys):S.alpha_composite(get(look,k),(i%cols*C,i//cols*C))
    S.save(f'{out}/ic-{look}.webp','WEBP',lossless=look=='95',quality=90,method=6)
json.dump(order,open(f'{out}/order.json','w'))
