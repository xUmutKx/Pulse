"""Draws the woven frames, wooden buttons and felt of the pages: python3 frames.py"""
from PIL import Image
import random,os
D=os.path.join(os.path.dirname(__file__),'..','ui');random.seed(4)
def h(c,k=0):
    r,g,b=c>>16&255,c>>8&255,c&255
    f=1+k*.13
    return tuple(max(0,min(255,int(v*f))) for v in(r,g,b))+(255,)
def frame(name,band,gold,dots,fill,N=33,B=10):
    im=Image.new('RGBA',(N,N),(0,0,0,0));p=im.load()
    for y in range(N):
        for x in range(N):
            e=min(x,y,N-1-x,N-1-y)
            if (x<1 or x>N-2) and (y<1 or y>N-2): continue
            along=(x if min(y,N-1-y)<min(x,N-1-x) else y)-B
            if e==0: c=h(0x140a14)
            elif e==1: c=h(gold,1 if y<N/2 else -1)
            elif e==2: c=h(band,-3)
            elif e<=7:
                q=along%13; a=abs(q-6); d=abs(e-5)
                c=h(band,random.choice([0,0,0,-.6]))
                if a+d<=2: c=h(dots)
                if a+d==0: c=h(band,-2)
                if q in(0,12) and e in(4,5,6): c=h(gold,-1)
                if q==0 and e==5: c=h(dots)
            elif e==8: c=h(gold,0)
            elif e==9: c=h(0x140a14)
            else: c=h(fill,random.choice([0,0,.4,-.4]))
            # corners: a square knot
            if min(x,N-1-x)<=8 and min(y,N-1-y)<=8 and e>2:
                cx=min(x,N-1-x);cy=min(y,N-1-y);m=abs(cx-5)+abs(cy-5)
                c=h(gold) if m==3 else h(dots) if m==1 else h(band,-2) if m>3 else h(band)
            p[x,y]=c
    im.save(D+'/'+name+'.png',optimize=True)
frame('frame',0x9a2c34,0xe8b048,0xf4e4c4,0x2a1a2c)
frame('frameb',0x2c4a7c,0xe8b048,0xf4e4c4,0x2a1a2c)
def plank(name,c,N=24,edge=0x140a14):
    im=Image.new('RGBA',(N,N),(0,0,0,0));p=im.load()
    g=[random.choice([0,0,-.5,.5]) for _ in range(N)]
    for y in range(N):
        for x in range(N):
            cor=min(x,N-1-x)+min(y,N-1-y)
            if cor<2: continue
            e=min(x,y,N-1-x,N-1-y)
            if e==0 or cor==2: k=h(edge)
            elif y==1: k=h(c,3)
            elif y==2: k=h(c,1.6)
            elif y>=N-4: k=h(c,-3.4 if y>=N-3 else -2.2)
            elif x==1: k=h(c,1)
            elif x==N-2: k=h(c,-1.6)
            else: k=h(c,g[y])
            if (x,y) in((4,5),(N-5,5),(4,N-7),(N-5,N-7)): k=h(0xe8b048,1)
            if (x,y) in((4,6),(N-5,6),(4,N-6),(N-5,N-6)): k=h(c,-3)
            p[x,y]=k
    im.save(D+'/'+name+'.png',optimize=True)
plank('wood',0x7c4c2c);plank('go',0xc24a22);plank('on',0x9a7424);plank('off',0x4a4048)
# felt for the ground of pages
N=64;im=Image.new('RGB',(N,N));p=im.load()
for y in range(N):
    for x in range(N):
        k=random.choice([0,0,0,.5,-.5]);c=0x241828
        w=(x+y)%16;v=(x-y)%16
        if w==0 or v==0:k+=.7
        if (w,v) in((8,8),(8,0),(0,8)):k+=1.2
        p[x,y]=h(c,k)[:3]
im.save(D+'/felt.png',optimize=True)
