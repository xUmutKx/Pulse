"""Original wallpapers for the Pulse page: layered silk (Windows 11 mood), light beams (10), sky sweep (7), hills and clouds (XP). Everything is computed here; no picture is read."""
import sys,numpy as np
from PIL import Image
W,H=(int(a) for a in sys.argv[2:4]) if len(sys.argv)>3 else (1440,900)
SS=1
def ss(a,b,x):
    t=np.clip((x-a)/(b-a),0,1);return t*t*(3-2*t)
def lerp(a,b,t):return a+(b-a)*t
def hexc(h):return np.array([int(h[i:i+2],16)/255 for i in (0,2,4)])**2.2
def ramp(stops,t):
    xs=[s[0] for s in stops];cs=np.array([hexc(s[1]) for s in stops]);return np.stack([np.interp(t,xs,cs[:,k]) for k in range(3)],-1)
def grid():
    y,x=np.mgrid[0:H,0:W].astype(np.float32);a=W/H;u=(x+.5)/W;v=(y+.5)/H
    # the picture is composed on a 16:10 field; a tall one shows its middle, bigger
    if a<1:X=(u-.5)*a*1.25+.86;Y=v
    else:X=u*1.6;Y=v
    return X,Y,u,v
def silk(back,cols,seed,n=46,ang=-.5,cx=.95,cy=.62,amp=.16,light=1.,gap=.024,rim=.9):
    X,Y,u,v=grid();rng=np.random.RandomState(seed);ca,sa=np.cos(ang),np.sin(ang)
    P=(X-cx)*ca+(Y-cy)*sa;Q=-(X-cx)*sa+(Y-cy)*ca
    img=ramp(back,np.clip(v*.75+u*.25,0,1))
    glow=np.exp(-(((X-cx)/.75)**2+((Y-cy)/.5)**2));img=img+glow[...,None]*hexc(cols[2][1])*.10*light
    ph=rng.uniform(0,6.28,6);tot=np.zeros_like(P)
    for i in range(n):
        t=i/(n-1);off=(t-.42)*n*gap+gap*1.5*np.sin(t*19+seed)*.8+gap*.5*np.sin(t*47+seed*2);off=off if i<n-1 else off+.02
        env=np.exp(-((P+.05)/.95)**2)
        c=off+amp*np.sin(P*2.1+ph[0]+t*2.3)*(1-.35*t)+.085*np.sin(P*4.3+ph[1]-t*3.1)*env+.05*np.sin(P*1.1+ph[2]+t*5.2)
        c=c+(.23*(t-.5))*np.tanh(P*2.2+ph[3]*.2)
        dc=np.gradient(c,axis=1)/np.maximum(np.abs(np.gradient(P,axis=1)),1e-6)*np.sign(np.gradient(P,axis=1)) if False else 0
        slope=amp*2.1*np.cos(P*2.1+ph[0]+t*2.3)*(1-.35*t)+.085*4.3*np.cos(P*4.3+ph[1]-t*3.1)*env
        d=(Q-c)/np.sqrt(1+slope**2)
        px=1.1/H
        m=ss(-px,px,d)
        # soft shadow this sheet throws on the ones behind it
        sh=np.exp(-np.clip(-d,0,None)/.030)*(d<0)*.62*np.clip(env*1.3,0,1)
        img=img*(1-sh[...,None])
        # the sheet itself: lit by how its face turns, bright along the edge, darker as it goes under
        face=.5+.5*np.sin(P*2.1+ph[0]+t*2.3+1.2)*.8+.18*np.sin(P*6+ph[4]+t*9)
        deep=np.exp(-np.clip(d,0,None)/.085)
        k=np.clip(.10+.62*face*deep+.16*deep+.12*t,0,1)
        col=ramp(cols,k)
        edge=np.exp(-(np.clip(d,0,None)/.0035)**1.2)*rim*(.25+.75*np.clip(face,0,1))
        col=col+edge[...,None]*hexc(cols[-1][1])*.55
        fade=ss(-1.25,-.55,P)*(1-ss(.75,1.35,P)*.4)
        m=m*np.clip(fade,0,1)
        img=img*(1-m[...,None])+col*m[...,None]
    return img
def done(img,name,grain=.004,vig=.0):
    X,Y,u,v=grid();img=np.clip(img,0,None);img=img/(1+img*.12)
    if vig:img=img*(1-vig*(((u-.5)*1.4)**2+((v-.5)*1.4)**2))[...,None]
    o=np.clip(img,0,1)**(1/2.2);o=o+np.random.RandomState(1).normal(0,grain,o.shape[:2])[...,None]
    Image.fromarray((np.clip(o,0,1)*255+.5).astype(np.uint8)).save(name)
def noise(x,y,seed=0):
    xi=np.floor(x).astype(np.int64);yi=np.floor(y).astype(np.int64);xf=x-xi;yf=y-yi
    def h(a,b):
        n=(a*374761393+b*668265263+seed*1274126177)&0xffffffff;n=((n^(n>>13))*1274126177)&0xffffffff;return ((n^(n>>16))&0xffff)/65535.
    s=xf*xf*(3-2*xf);t=yf*yf*(3-2*yf)
    return lerp(lerp(h(xi,yi),h(xi+1,yi),s),lerp(h(xi,yi+1),h(xi+1,yi+1),s),t)
def fbm(x,y,o=6,seed=0):
    r=0;a=.5
    for i in range(o):r=r+a*noise(x,y,seed+i*7);x,y=x*2.03+3.1,y*2.03+1.7;a*=.5
    return r
BLUE=[(0,'020a24'),(.2,'06206b'),(.42,'0a49e6'),(.66,'1f7dff'),(.85,'62b4ff'),(1,'def3ff')]
A={}
A['w11a']=lambda:done(silk([(0,'030a1c'),(.5,'071b46'),(1,'04102e')],BLUE,5),OUT('w11a'),vig=.25)
A['w11b']=lambda:done(silk([(0,'a9c9e6'),(.6,'c5dcee'),(1,'8fb7dc')],[(0,'0a2f9a'),(.25,'0f4fd8'),(.5,'2f7dfb'),(.75,'77b3ff'),(1,'f4faff')],5),OUT('w11b'))
A['w11c']=lambda:done(silk([(0,'0a0416'),(.5,'1c0a35'),(1,'0a0516')],[(0,'180628'),(.25,'5b1290'),(.5,'c0289f'),(.72,'ff6a5a'),(.88,'ffb46b'),(1,'ffeed0')],11,ang=.55),OUT('w11c'),vig=.25)
A['w11d']=lambda:done(silk([(0,'c9cdd2'),(1,'e7e4e0')],[(0,'5a6a6b'),(.3,'86999a'),(.6,'b4c3c2'),(.85,'dde5e3'),(1,'ffffff')],23,ang=-.25,amp=.12),OUT('w11d'))
A['w11e']=lambda:done(silk([(0,'01100f'),(1,'032a2a')],[(0,'02201f'),(.3,'046a63'),(.55,'0eb3a0'),(.8,'76ecd2'),(1,'effff8')],37,ang=.35),OUT('w11e'),vig=.2)
def beams(back,col,hot,seed,cx=1.12,cy=.52):
    X,Y,u,v=grid();img=ramp(back,np.clip(np.hypot((X-cx)/1.3,(Y-cy)/.8),0,1));rng=np.random.RandomState(seed)
    for i in range(26):
        a=rng.uniform(-1.15,1.15)+np.pi*(rng.rand()<.72);w=rng.uniform(.006,.09);s=rng.uniform(.05,.4)
        dx,dy=X-cx,Y-cy;P=dx*np.cos(a)+dy*np.sin(a);Q=-dx*np.sin(a)+dy*np.cos(a)+rng.uniform(-.05,.05)
        f=np.exp(-(Q/(w*(.25+np.clip(P,0,None)*1.1)))**2)*(P>0)*ss(0,.08,P)*np.exp(-np.clip(P,0,None)*rng.uniform(.6,1.7));img=img+f[...,None]*hexc(col)*s
    r=np.hypot(X-cx,(Y-cy)*1.02);img=img+np.exp(-(r/.16)**2)[...,None]*hexc(hot)*.9+np.exp(-(r/.5)**1.3)[...,None]*hexc(col)*.35
    for k,(sx,sy,g) in enumerate([(.9,.0035,.8),(.0032,.6,.5)]):img=img+(np.exp(-np.abs((Y-cy)/sy))*np.exp(-np.abs((X-cx)/sx)*2) if k==0 else np.exp(-np.abs((X-cx)/sx))*np.exp(-np.abs((Y-cy)/sy)*3))[...,None]*hexc(hot)*g
    n=fbm(X*3,Y*3,5,seed);return img*(.88+.24*n)[...,None]
def aero(stops,seed,glow='e9fbff',leaf=0,cx=.8,cy=.46):
    X,Y,u,v=grid();r=np.hypot((X-cx)/1.05,(Y-cy)/.72);img=ramp(stops,np.clip(r,0,1));rng=np.random.RandomState(seed)
    for i in range(11):
        t=i/10;c=.72+.16*np.sin(X*2.0+.6+t*1.5)-.26*t*X+.05*np.sin(X*4.2+t*4);d=Y-c;w=.012+.07*t
        f=np.exp(-np.clip(d,0,None)/w)*ss(-.0016,.0016,d)*(.05+.10*rng.rand());img=img+f[...,None]*hexc(glow)
        g=np.exp(-(d/.0014)**2)*.18*rng.rand();img=img+g[...,None]*hexc('ffffff')
    for i in range(46):
        x,y,q=rng.uniform(0,1.6),rng.uniform(.1,1),rng.uniform(.003,.03)**1.1;rr=np.hypot(X-x,Y-y)
        img=img+(np.exp(-(rr/q)**4)*rng.uniform(.01,.07))[...,None]*hexc('ffffff')
    return img+np.exp(-(r/.42)**2)[...,None]*hexc(glow)*.5
def hills(seed=3,sky=None,dusk=0):
    X,Y,u,v=grid();horizon=.60
    img=ramp(sky or [(0,'0f4fc4'),(.35,'3b86e8'),(.62,'9fcdf6'),(1,'d9eefb')],np.clip(Y/horizon*.62+.0,0,1))
    # clouds: a plane seen from below, so that they get smaller towards the horizon
    z=1/np.clip(horizon+.02-Y,.02,None);cxx=(X-.8)*z*.55;cy_=z*.50
    n=fbm(cxx*1.1+4,cy_*1.5+seed,7,seed);n2=fbm(cxx*1.1+4.10,cy_*1.5+seed+.13,6,seed)
    den=ss(.50,.74,n);lit=np.clip(.72+(n-n2)*3.4,0,1.15);cl=ramp([(0,'8fa9c9'),(.55,'e6eef8'),(1,'ffffff')],np.clip(lit,0,1)) if not dusk else ramp([(0,'5b3a6a'),(.5,'f08a6a'),(1,'ffe6b8')],np.clip(lit,0,1))
    a=(den*np.clip((horizon-Y)*9,0,1)*.96)[...,None];img=img*(1-a)+cl*a
    far=.605-.018*np.sin(X*3+1)-.010*fbm(X*9,X*0+3,4,9);m=ss(-.001,.001,Y-far);col=(np.array([1,.55,.6]) if dusk else 1)*ramp([(0,'a9cbe2'),(.5,'86b08a'),(1,'5f9a3c')],np.clip((Y-far)*12,0,1));img=img*(1-m[...,None])+col*m[...,None]
    for (base,amp1,p,c0,c1,c2,sc) in [(.66,.045,2.2,'2f7a1e','63b82c','a4dc4e',1.0),(.74,.085,.3,'2a7414','57b01f','9fdc3f',1.8)]:
        h=base-amp1*np.sin(X*2.15+p)-.02*np.sin(X*4.6+p*2);d=Y-h;sl=-amp1*2.15*np.cos(X*2.15+p)-.02*4.6*np.cos(X*4.6+p*2)
        dep=np.clip(d/.4,0,1);k=np.clip(.56-sl*1.5-.35*dep+.10*np.exp(-d/.03),0,1)
        f=90*sc;g1=fbm(X*f,(d.clip(0)**.75)*f*2.2,3,21);g2=fbm(X*f*.12,(d.clip(0)**.75)*f*.35,4,5);cloudsh=fbm(X*1.7+3,d*5+seed,3,31)
        k=np.clip(k+(g1-.45)*.34*(.35+dep)+(g2-.45)*.45-ss(.5,.7,cloudsh)*.30,0,1);col=ramp([(0,c0),(.5,c1),(1,c2)],k)
        if dusk:col=col*np.array([.75,.40,.55])
        m=ss(-.0012,.0012,d+(g1-.45)*.004);img=img*(1-m[...,None])+col*m[...,None]
    return img
def dunes(seed=2):
    X,Y,u,v=grid();img=ramp([(0,'0b1638'),(.35,'2a3270'),(.6,'6a5590'),(.78,'c9788a'),(.92,'f2ab85'),(1,'ffd9a0')],ss(-.25,1.05,np.clip(Y/.62,0,1)));mx,my=1.18,.22;r=np.hypot(X-mx,Y-my);img=img*(1-ss(.052,.049,r)[...,None]*0)+ss(.051,.049,r)[...,None]*hexc('fff2dc')*(.75+.25*fbm(X*22,Y*22,4,3))[...,None]+np.exp(-(r/.12)**1.5)[...,None]*hexc('ffd9b0')*.22
    for i,(b,am,p,f) in enumerate([(.60,.03,.4,3.1),(.67,.06,2.2,2.2),(.78,.09,4.1,1.7)]):
        w=X+.05*np.sin(Y*9);h=b-am*np.abs(np.sin(w*f+p))**.8;sl=np.gradient(h,axis=1)*W/1.6*(1 if W>H else 1);d=Y-h;rip=np.sin((d*150+X*26+6*fbm(X*5,Y*7,3,i))*1.5)*.5+.5
        k=np.clip(.55-sl*1.6+.12*rip*np.clip(d*8,0,1)-.25*np.clip(d,0,1),0,1);col=ramp([(0,'2a0f22'),(.4,'8a3327'),(.75,'e0793a'),(1,'ffc07a')],k);m=ss(-.001,.001,d);img=img*(1-m[...,None])+col*m[...,None]
    return img
def planet(a,b,seed=4):
    X,Y,u,v=grid();cx,cy,R=.8,1.22,.72;r=np.hypot(X-cx,Y-cy);d=r-R;img=np.zeros((H,W,3))+hexc('02030a')
    st=noise(X*340,Y*340,3)**60;img=img+st[...,None]*.7
    n=fbm(X*2.4,Y*2.4,6,seed);img=img+(ss(.45,.85,n)*.10*np.clip(1-Y,0,1))[...,None]*hexc(b)
    img=img+(np.exp(-np.clip(d,0,None)/.05)*.55+np.exp(-np.clip(d,0,None)/.18)*.30)[...,None]*hexc(a)*(d>0)[...,None]
    m=ss(.0012,-.0012,d);inn=ramp([(0,'02030a'),(.45,'160326'),(.8,b),(.96,a),(1,'f4eaff')],np.clip(1+d/.22,0,1)**2.6);return img*(1-m[...,None])+inn*m[...,None]
def lake(seed=8):
    X,Y,u,v=grid();hz=.56
    def scene(Y0):
        sky=ramp([(0,'5e86b8'),(.5,'c5cfe0'),(.8,'f6d9c6'),(1,'ffe9cf')],np.clip(Y0/hz,0,1));im=sky
        for i,(b,a,f,c) in enumerate([(.44,.17,1.5,'8fa2bf'),(.49,.13,2.6,'5f7896'),(.53,.07,4.2,'2f4a5c')]):
            h=b-a*(fbm(X*f+i*7.3,X*0+i*3+1.5,6,seed+i)-.35)*1.5;sn=np.clip(1-(Y0-h)/.09,0,1)*(i<2)*ss(.42,.6,fbm(X*24,Y0*42,4,i));col=hexc(c)*(1-.0)+0*sky;col=col*(1-.35*np.clip((Y0-h)*4,0,1))[...,None]*0+np.broadcast_to(hexc(c),sky.shape)*(1-sn[...,None]*.8)+sn[...,None]*.8*hexc('f4f3f5')
            m=ss(-.001,.001,Y0-h);im=im*(1-m[...,None])+col*m[...,None]
        tr=hz-.012-.030*noise(X*90,X*0,3)**1.3-.012*noise(X*210,X*0+1,5);m=ss(-.001,.001,Y0-tr);return im*(1-m[...,None])+np.broadcast_to(hexc('14272b'),im.shape)*m[...,None]
    top=scene(Y);d=np.clip(Y-hz,0,None);rp=(fbm(X*5,d*120,3,4)-.45)*d*.35;low=scene(np.clip(hz-d*.92+rp,0,hz));low=low*np.array([.62,.80,.86])*(1-.35*np.clip(d*1.6,0,1))[...,None];m=ss(-.0008,.0008,Y-hz);return top*(1-m[...,None])+low*m[...,None]
A['w11f']=lambda:done(planet('7d6bff','d02fb0'),OUT('w11f'))
A['w11g']=lambda:done(lake(),OUT('w11g'))
A['w10a']=lambda:done(beams([(0,'0a5fc8'),(.4,'04306f'),(.8,'01122e'),(1,'010a1c')],'1a8cff','c9ecff',4),OUT('w10a'))
A['w10b']=lambda:done(beams([(0,'0a8f86'),(.4,'044a48'),(.8,'011c1f'),(1,'011013')],'18c9b8','d6fff6',9,cx=.45,cy=.8),OUT('w10b'))
A['w10c']=lambda:done(lake(21),OUT('w10c'))
A['w7a']=lambda:done(aero([(0,'8ee3fb'),(.3,'3fb4ec'),(.65,'1477c4'),(1,'063a80')],6),OUT('w7a'))
A['w7b']=lambda:done(aero([(0,'d9f59a'),(.3,'7fcf4a'),(.7,'1f8a3f'),(1,'074a2c')],14,glow='f6ffd9'),OUT('w7b'))
A['w7c']=lambda:done(dunes(),OUT('w7c'))
A['xpa']=lambda:done(hills(),OUT('xpa'))
A['xpb']=lambda:done(hills(9,[(0,'25225e'),(.4,'8a4a8a'),(.62,'f0906a'),(1,'ffd9a0')],1),OUT('xpb'))
A['xpc']=lambda:done(dunes(),OUT('xpc'))
OUT=lambda n:'/tmp/wp/%s-%d.png'%(n,W)
if __name__=='__main__':
    for n in sys.argv[1].split(','):A[n]()
