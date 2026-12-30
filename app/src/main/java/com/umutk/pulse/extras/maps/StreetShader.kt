package com.umutk.pulse.extras.maps

/** What the graphics chip runs for the street: every surface is drawn from numbers (plaster, windows, glass, asphalt, leaves, water), lit by one sun with real shadows. */
internal object StreetShader {
    /** Chance and noise worked out on the spot, and the light of the air: the sky low down and the haze far off are one colour, so the land's edge melts into it.
     *  Outdoors all light is added up as light is (twice the light, twice the number) and only [film] at the very end turns it into what a camera would show; indoors has its own simple curve, tone. */
    const val AIR = """
float h1(vec2 p){ p=fract(p*vec2(0.1031,0.1030)); p+=dot(p,p.yx+33.33); return fract((p.x+p.y)*p.x); }
float vn(vec2 p){ vec2 i=floor(p); vec2 f=fract(p); f=f*f*(3.0-2.0*f); return mix(mix(h1(i),h1(i+vec2(1.0,0.0)),f.x),mix(h1(i+vec2(0.0,1.0)),h1(i+vec2(1.0,1.0)),f.x),f.y); }
vec2 rot(vec2 p){ return vec2(p.x*0.8-p.y*0.6,p.x*0.6+p.y*0.8); }
vec3 tone(vec3 x){ return vec3(1.0)-exp(-1.32*x); }
// like a photograph: soft in the darks, a long shoulder in the lights, and what is very bright goes towards white
vec3 film(vec3 x){ float m=max(max(x.r,x.g),x.b); x=mix(x,vec3(m),0.42*smoothstep(1.2,6.0,m))*0.55; return sqrt(clamp((x*(2.43*x+0.05))/(x*(2.43*x+0.62)+0.135),0.0,1.0)); }
vec3 air(vec3 d){ float z=clamp(d.z,0.0,1.0); vec3 c=mix(uLow,uHigh,sqrt(z)*(1.0-0.12*z)); float t=max(0.0,dot(d,uSun)); float h=1.0-z; h*=h; h*=h; return c+uSunC*(vec3(1.0,0.72,0.42)*(0.030*t*h+0.075*t*t*t*h)+vec3(1.0,0.86,0.66)*0.075*pow(t,18.0)); }"""
    /** The lawn's own colour at a place, from two looks at the noise: the ground, and the blades on it, share it. */
    const val TURF = """
vec3 turf(vec4 a,vec4 b){ vec3 c=mix(vec3(0.090,0.180,0.045),vec3(0.180,0.270,0.080),0.60*a.r+0.40*b.g); c=mix(c,vec3(0.300,0.275,0.125),0.62*smoothstep(0.52,0.92,0.62*a.g+0.38*b.r)); c=mix(c,vec3(0.085,0.185,0.060),0.55*smoothstep(0.78,0.94,b.b)); return mix(c,vec3(dot(c,vec3(0.36,0.55,0.09))),0.16)*vec3(1.32,1.36,1.56); }"""
    const val VS = """
uniform mat4 uM; uniform mat4 uLight; uniform vec4 uAt; uniform vec4 uMove; uniform float uZ; uniform float uTime; uniform vec4 uHill[81]; uniform vec4 uGrid; uniform vec3 uEye; uniform vec4 uLean; uniform float uSeed; uniform vec2 uBuild; uniform vec4 uJoint; uniform vec4 uJointY;
attribute vec3 aP; attribute vec4 aN; attribute vec4 aC; attribute vec3 aT;
varying vec4 vC; varying vec3 vT; varying vec3 vP; varying vec3 vN; varying vec4 vL; varying float vG;
// the height of the land at one crossing of its net
float knot(float i){ float r=floor(i/4.0+0.01); vec4 q=uHill[int(r+0.1)]; float c=i-r*4.0; return c<0.5?q.x:c<1.5?q.y:c<2.5?q.z:q.w; }
#ifndef TOWN
// one step of a walk, after how people really go: the thigh, the shin and the foot (toes up is more) at sine s and cosine c of the way through it
vec3 gait(float s,float c){ float s2=2.0*s*c; float c2=c*c-s*s; float s3=s*(3.0-4.0*s*s); float c3=c*(4.0*c*c-3.0); return vec3(0.199+0.366*s+0.011*c+0.057*s2+0.051*c2+0.007*s3+0.016*c3,-0.169+0.364*s-0.315*c+0.103*s2-0.192*c2-0.014*s3-0.035*c3,-0.175+0.261*s-0.301*c+0.173*s2-0.161*c2+0.022*s3-0.015*c3); }
float reach(vec3 g){ return uJoint.y*cos(g.x)+(uJoint.x-uJoint.y-0.085)*cos(g.y)+0.085*cos(g.z)-min(-0.05*sin(g.z),0.115*sin(g.z)); }
#endif
void main(){
  vec3 p=aP*uMove.w; if(aT.z>84.5&&aT.z<85.5) p.y=aP.y*uMove.x; if(aT.z>140.5&&aT.z<141.5){ float o=1.0-aT.y; p.xy+=o*vec2(sin(uTime*0.9+aT.x),cos(uTime*0.7+aT.x*1.7))*vec2(1.9,1.5); } vec3 n=aN.xyz/127.0; float part=aN.w<0.0?aN.w+256.0:aN.w;
  // a body: poses come with a quarter added, so that nothing else that moves is taken for one
#ifndef TOWN
  float pf=fract(uMove.z); bool man=uMove.z>0.0&&uMove.z<16.0&&abs(pf-0.25)<0.01&&part<4.5; bool dance=man&&uMove.z>7.5; float dk=dance?floor(uMove.z-8.0):-1.0; float df=uMove.x; float dq=0.0; float dout=0.0; float go=clamp(length(uMove.xy),0.0,1.3); bool skate=man&&uMove.y>19.0; bool legs=man&&!skate&&(uMove.z<0.5||uMove.z>2.5&&uMove.z<5.5&&uMove.y<8.5); if(!legs) go=0.0; float run=smoothstep(0.95,1.25,go); float idle=man?1.0-min(1.0,go*3.0):0.0;
  float gin=0.0; float gc0=uTime/11.0+uSeed*3.7; float gs=floor(fract(floor(gc0)*0.381966+uSeed*0.73)*10.0); float gl=fract(gc0)*11.0; float gq=man&&pf<0.254&&uMove.z<1.5&&gs>1.5?idle*step(length(uMove.xy),0.05+uMove.z*9.0)*smoothstep(1.6,2.4,gl)*(1.0-smoothstep(8.2,9.2,gl)):0.0; if(gs>2.5&&gs<3.5||gs>6.5||abs(uSeed-3.7)<0.001) gq=0.0;
  // no two of a kind alike: the jaw, the cheeks, the nose, the mouth, the eyes and how stout one is follow from the seed (the player, 3.7, is as chosen)
  bool me=abs(uSeed-3.7)<0.001; bool doll=uJointY.z>0.5; if(man&&!doll){ float W=uMove.w; vec3 b=p/W; vec4 f=fract(uSeed*vec4(7.137,3.713,5.391,9.177)+vec4(0.13,0.57,0.31,0.79))-0.5; vec4 g=fract(uSeed*vec4(2.913,6.271,8.553,4.419)+vec4(0.91,0.23,0.67,0.41))-0.5; float stout=max(0.0,g.w)*2.0; stout=stout*stout*0.50-0.26; float mus=max(0.0,f.w)*1.3; if(me){ f=vec4(0.0); g=vec4(0.0); stout=uBuild.x; mus=uBuild.y; }
    if(part<0.5&&b.z>1.44){ float in0=smoothstep(1.464,1.499,b.z); float hi=smoothstep(1.524,1.574,b.z); b.x*=1.0+in0*(mix(f.x*0.14-0.02+max(0.0,stout)*0.16,f.y*0.10+max(0.0,stout)*0.07,hi)); float fr=smoothstep(0.055,0.085,b.y); float ax=abs(b.x);
      float no=fr*exp(-ax*ax/0.00042); float nz0=(b.z-1.574)/0.020; float ns=no*exp(-nz0*nz0); b.y+=ns*f.z*0.013; b.x*=1.0+ns*f.w*0.55; b.z+=ns*g.x*0.010; b.y+=no*exp(-pow((b.z-1.596)/0.010,2.0))*g.y*0.006;
      float mo=fr*exp(-pow((b.z-1.539)/0.012,2.0)); b.z+=(b.z-1.539)*mo*g.y*0.7; b.x*=1.0+mo*g.x*0.22; float ez=fr*exp(-pow((b.z-1.608)/0.022,2.0)); b.z+=ez*(ax-0.031)*g.z*0.22; b.x*=1.0+ez*f.w*0.09; b.z+=ez*(b.z-1.606)*f.y*0.34;
      b.y+=fr*exp(-pow((b.z-1.496)/0.016,2.0))*exp(-ax*ax/0.0009)*g.z*0.012; b.z=b.z>1.479?1.479+(b.z-1.479)*(1.0+f.z*0.075):b.z; }
    float tr=smoothstep(0.70,0.95,b.z)*(1.0-smoothstep(1.12,1.40,b.z)); if(part<0.5){ if(b.z<1.44){ float ch=exp(-pow((b.z-1.29)/0.075,2.0)); b.x*=1.0+mus*0.09*ch; b.y*=1.0+mus*0.14*ch*step(0.0,b.y); b.x*=1.0+stout*0.30*tr; b.y*=1.0+stout*(b.y>0.0?0.62:0.36)*tr; } else if(b.z<1.50) b.xy*=1.0+max(0.0,stout)*0.16*smoothstep(1.50,1.46,b.z); }
    else if(part>2.5){ float sd=part>3.5?1.0:-1.0; float a0=sd*0.186; float dn=1.0-smoothstep(1.16,1.36,b.z); b.x=a0+(b.x-a0)*(1.0+stout*0.24*dn*smoothstep(0.80,0.95,b.z))+sd*(max(0.0,stout)*0.045+mus*0.012)*dn; float bi=exp(-pow((b.z-1.24)/0.075,2.0))+0.6*exp(-pow((b.z-1.02)/0.06,2.0)); b.x=a0+(b.x-a0)*(1.0+mus*0.30*bi); b.y*=1.0+mus*0.34*bi; }
    else { float sd=part<1.5?-1.0:1.0; float a0=sd*0.086; float up=smoothstep(0.10,0.60,b.z); b.x=a0+(b.x-a0)*(1.0+stout*0.24*up); b.y*=1.0+stout*0.26*up; b.y*=1.0+mus*0.14*(exp(-pow((b.z-0.66)/0.12,2.0))+0.7*exp(-pow((b.z-0.34)/0.08,2.0))); }
    // the frame: how broad the shoulders and the hips are, and how much of the height is leg
    if(!me){ float sw=1.0+f.y*0.11; float hw=1.0+g.y*0.13; float at=part>2.5?1.0:smoothstep(1.02,1.30,b.z); float nk=part>2.5?0.0:smoothstep(1.40,1.47,b.z); float wide=mix(mix(mix(1.0,hw,smoothstep(0.45,0.90,b.z)),sw,at),1.0,nk); if(part>2.5){ float a0=part>3.5?0.186:-0.186; b.x+=a0*(sw-1.0); } else if(part>0.5){ float a0=part<1.5?-0.086:0.086; b.x=a0*mix(1.0,hw,0.7)+(b.x-a0)*wide; } else b.x*=wide;
      float lk=f.z*0.075; b.z+=lk*(b.z<0.90?b.z:0.90*(1.0-smoothstep(0.90,1.36,b.z))); }
    p=b*W; }
  // a modelled body: how far a corner goes with its limb is told by how little its kind falls short of a whole number
  vec3 p0=p; vec3 n0=n; float kind=aT.z; float wt=1.0; if(doll){ kind=floor(aT.z+0.5); wt=1.0-(kind-aT.z)/0.45; if(kind>134.5&&kind<135.5){ bool sit=uMove.z>0.5&&uMove.z<1.5||uMove.z>3.5&&uMove.z<4.5; wt=sit?min(1.0,wt*2.6):wt*0.80*smoothstep(0.0,0.07,abs(aP.x)); } }
  if(part>0.5&&part<14.5&&uMove.w>0.0){
    if(part<4.5){
      float side=(part<1.5||part>3.5)?1.0:-1.0; bool leg=part<2.5;
      float top=(leg?uJoint.x:uJoint.z)*uMove.w; float len=(leg?uJoint.y:uJoint.w)*uMove.w; float jy=(leg?uJointY.x:uJointY.y)*uMove.w; p.y-=jy; float t=doll?top-p.z:max(0.0,top-p.z); float a=min(t,len); float b=t-a; float r1; float r2; float ft=0.0; float rf=0.0;
      float ss=(part<1.5||part>2.5&&part<3.5)?-1.0:1.0;
      // on a board: the knees bent, the feet apart along it, one leg pushing; the arms out or on the bars
      if(skate&&(leg||uMove.z<1.0)){ float sk=floor((uMove.y-20.0)*0.5); float lw=0.22+(uMove.y-20.0-sk*2.0)*0.62; float sa=sk*0.129; if(leg){ float ps=ss>0.0?uMove.x:0.0; r1=lw+ps*0.75; r2=-lw+ps*0.75-max(0.0,ps)*0.5; float k=min(1.0,t/len*0.5); if(uMove.z<1.0){ p.x+=ss*(0.135*sin(sa)-0.055*(1.0-sin(sa)))*k*uMove.w; p.y-=ss*0.135*cos(sa)*k*uMove.w; } else p.y+=ss*0.13*k*uMove.w; } else { r1=0.10+0.25*lw; r2=0.45; p.x+=ss*(t*0.62+0.02); } }
      else if(dance){ // eight ways to dance: knees that give with the beat, a lifted foot, arms each in their own manner
        float hb=df*0.5; float sb=side*sin(hb); float up=0.0; float kick=0.0; dq=0.16+0.13*cos(df*2.0);
        if(dk<0.5) up=0.30*max(0.0,sb); else if(dk<1.5) up=0.18*max(0.0,sb); else if(dk<2.5) up=0.42*max(0.0,sb); else if(dk<3.5) dq=0.42+0.14*cos(df); else if(dk<4.5){ dq=0.18+0.10*cos(df); up=0.95*pow(max(0.0,side*sin(df*0.25)),3.0); } else if(dk<5.5){ up=0.55*max(0.0,side*sin(df)); kick=0.75*up; } else if(dk<6.5) up=0.35*step(0.5,sb); else { dq=0.14+0.05*cos(df*2.0); up=0.16*max(0.0,side*sin(df)); }
        if(leg){ r1=dq+up; r2=-dq-up*1.15+kick*1.7; p.x+=ss*0.055*uMove.w*min(1.0,t/len*0.6)*(dk>2.5&&dk<3.5?1.7:1.0); }
        else { if(dk<0.5){ r1=0.45+0.45*sb; r2=1.65+0.35*sb; dout=0.22; } else if(dk<1.5){ r1=2.75+0.12*sin(df); r2=3.0+0.30*sin(df+side*0.6); dout=0.18+0.16*sin(hb)*side; } else if(dk<2.5){ if(side>0.0){ r1=2.35+0.45*sin(df); r2=2.85+0.45*sin(df); dout=0.15; } else { r1=0.30; r2=1.35; dout=0.42; } } else if(dk<3.5){ r1=0.55+0.55*side*sin(df); r2=1.75+0.40*side*sin(df); dout=0.30; } else if(dk<4.5){ r1=0.25+0.10*sin(hb); r2=0.55+0.15*sin(hb); dout=1.50+0.10*sin(hb*0.5); } else if(dk<5.5){ r1=0.35-0.55*side*sin(df); r2=1.25-0.55*side*sin(df); dout=0.35; } else if(dk<6.5){ float q=floor(fract(df*0.1592+(side>0.0?0.0:0.5))*4.0); r1=q<0.5?0.0:q<1.5?1.57:q<2.5?1.57:0.40; r2=q<0.5?1.57:q<1.5?1.57:q<2.5?3.14:1.57; dout=0.12; } else { r1=0.55+0.12*sin(df+side); r2=2.10+0.25*sin(df*2.0+side*1.2); dout=1.15+0.16*sin(hb+side); } } }
      else if(uMove.z>4.5&&uMove.z<6.5&&!leg){ float g=uMove.z<5.5?0.0:1.0; r1=0.62+g*(0.10+0.42*uMove.x*side*0.35+0.22*uMove.x); r2=1.18+g*0.30*uMove.x; }
      else if(uMove.z<-4.5){ r1=leg?side*uMove.x*0.45:-(uMove.y+side*1.571); r2=leg?r1-0.12:r1+0.25; }
      else if(leg){ if(uMove.z>0.5&&uMove.z<1.5){ r1=1.52; r2=0.05; if(uMove.y>6.0){ float lw=fract(uSeed*4.71+side*0.17); r1=lw>0.45?2.10:1.56; r2=lw>0.45?0.62:1.54; } } else if(uMove.z>3.5&&uMove.z<4.5){ r1=1.02+0.36*side*uMove.x; r2=r1-1.12-0.18*side*uMove.x; } else { bool still=uMove.z>5.5||uMove.z>2.5&&uMove.z<3.5&&uMove.y>8.5; float sw=still?0.0:side*uMove.x; float cw=still?0.0:side*uMove.y; float up=max(0.0,cw*0.92-sw*0.38); r1=sw*(0.38+0.09*run)+0.04*go+0.15*up+0.13*run*max(0.0,sw); r2=r1-up*(0.88+0.24*run)-0.10*max(0.0,-cw)*go-0.03; if(man&&legs&&!still&&go>0.01){ vec3 gt=gait(side*uMove.x/go,side*uMove.y/go)*min(go/0.72,1.15); ft=1.0; rf=mix(gt.z,r2*0.6,run); r1=mix(gt.x,r1,run); r2=mix(gt.y,r2,run); }
        if(man&&!still){ float w=sin(uTime*0.31+uSeed*5.0); r1+=idle*0.05*max(0.0,side*w); r2-=idle*0.13*max(0.0,side*w); } } }
      else { r1=-side*uMove.x*(0.26+0.03*run)+0.03-0.05*run; r2=r1+0.15+0.14*max(0.0,-side*uMove.x)+run*0.62; /* the forearm comes a little after the upper arm */ if(man&&legs) r2+=0.11*side*uMove.y*min(1.0,go); if(man){ r1+=idle*0.022*sin(uTime*0.9+uSeed*3.0+side); float el=fract(uSeed*3.37+(side>0.0?0.0:0.41)); if(!me) r2+=idle*0.10*el; if(doll) r2-=(0.26+0.06*side*sin(uSeed*2.7))*(1.0-run)*(1.0-0.45*min(1.0,go)); } if(uMove.z>0.5&&uMove.z<1.5){ r1=0.30+0.05*side; r2=1.02; gin=0.30; } if(gq>0.0){ // what one does while standing about, each for some seconds: 2 drinks, 3 stretches, 4 folds the arms, 5 looks at the phone, 6 talks with the hands, 7 claps, 8 scratches the head, 9 waves
        float ga=0.0; float s1=r1; float s2=r2; if(gs<2.5){ if(side>0.0){ float sip=smoothstep(-0.2,0.7,sin(gl*1.5)); s1=mix(0.40,1.15,sip); s2=mix(1.65,2.90,sip); ga=mix(0.25,0.75,sip); } } else if(gs<3.5){ s1=2.85+0.08*sin(gl*2.0); s2=3.05+0.10*sin(gl*2.0+side); } else if(gs<4.5){ s1=0.38; s2=1.42+0.10*side; ga=1.02; } else if(gs<5.5){ if(side>0.0){ s1=0.42; s2=1.85+0.03*sin(gl*3.0); ga=0.55; } } else if(gs<6.5){ s1=0.28+0.16*sin(gl*2.3+side*1.3); s2=1.35+0.32*sin(gl*3.1+side*0.9); ga=0.22+0.16*sin(gl*2.7+side); } else if(gs<7.5){ s1=0.80; s2=1.55; ga=0.40+0.22*sin(gl*13.0); } else if(gs<8.5){ if(side>0.0){ s1=1.75; s2=3.10+0.07*sin(gl*11.0); ga=0.55; } } else if(side>0.0){ s1=2.55; s2=2.95+0.32*sin(gl*7.0); ga=-0.35+0.25*sin(gl*7.0); } r1=mix(r1,s1,gq); r2=mix(r2,s2,gq); gin=mix(gin,ga,gq); }
        if(uMove.z>1.5&&uMove.z<2.5){ r1=1.9+0.7*side*uMove.x; r2=2.6; } else if(uMove.z>3.5){ r1=0.80; r2=1.12; } else if(uMove.z>2.5){ if(part<3.5){ r1=0.75+0.18*uMove.x; r2=2.1+0.25*(uMove.y>8.5?uMove.x:uMove.y); } } if(doll) r2-=0.42*smoothstep(0.45,1.40,r2); }
      if(man&&!leg){ float e5=0.055*uMove.w; float d5=t-len; if(abs(d5)<e5){ b=(d5+e5)*(d5+e5)/(4.0*e5); a=t-b; } }
      if(t>0.0||doll){ float y0=p.y; float rn=b>0.0?mix(r1,r2,smoothstep(0.0,0.06*uMove.w,b)):r1; n.yz=vec2(n.y*cos(rn)-n.z*sin(rn),n.z*cos(rn)+n.y*sin(rn)); p.y=y0*cos(r1)+sin(r1)*a+sin(r2)*b; p.z=top-cos(r1)*a-cos(r2)*b+y0*sin(r1); if(legs&&leg&&b>0.0){ p.y=y0*cos(r2)+sin(r1)*a+sin(r2)*b; p.z=top-cos(r1)*a-cos(r2)*b+y0*sin(mix(r2,max(r2,-0.35),0.5)); if(ft>0.5){ /* the foot rolls from heel to toe on its own */ float ta=top-0.085*uMove.w; float q=smoothstep(ta-0.05*uMove.w,ta+0.015*uMove.w,t); float dn=t-ta; float l2=ta-len; p.yz=mix(p.yz,vec2(sin(r1)*len+sin(r2)*l2+y0*cos(rf)+sin(rf)*dn,top-cos(r1)*len-cos(r2)*l2+y0*sin(rf)-cos(rf)*dn),q); } } if(man&&!leg&&b>0.0){ float rb=mix(r1,r2,smoothstep(-0.055*uMove.w,0.055*uMove.w,t-len)); p.y=y0*cos(rb)+sin(r1)*a+sin(r2)*b; p.z=top-cos(r1)*a-cos(r2)*b+y0*sin(rb); } }
      if(dance&&!leg){ float dc=cos(dout); float dn=sin(dout)*ss; float ax=ss*0.17*uMove.w; vec2 q=vec2(p.x-ax,p.z-top); p.x=ax+q.x*dc-q.y*dn; p.z=top+q.y*dc+q.x*dn; n.xz=vec2(n.x*dc-n.z*dn,n.z*dc+n.x*dn); }
      if(gin!=0.0&&!leg){ float gc=cos(gin); float gn=sin(gin)*ss; float ax=ss*0.175*uMove.w; float qx=p.x-ax; p.x=ax+qx*gc-p.y*gn; p.y=p.y*gc+qx*gn; n.xy=vec2(n.x*gc-n.y*gn,n.y*gc+n.x*gn); }
      if(doll&&!leg) p.x+=(dance?0.35:1.0)*ss*((uJointY.z-1.0)*a+uJointY.w*b); p.y+=jy; if(doll){ p=mix(p0,p,wt); n=mix(n0,n,wt); }
    } else if(part<6.5){ p.z+=abs(p.x)*uMove.x*0.75; p.x*=1.0-abs(uMove.x)*0.18; }
    else if(part>9.5){ // a vehicle's own moving parts: 10 rolls, 11 rolls and steers, 12 the steering wheel, 13 a needle, 14 a door's leaf
      float dir=aC.a/255.0; vec3 o=vec3((aC.a-128.0)/60.0,aT.xy); vec3 r=p-o;
      if(part<11.5){ float s=sin(uMove.x); float c=cos(uMove.x); r.yz=vec2(r.y*c+r.z*s,r.z*c-r.y*s); n.yz=vec2(n.y*c+n.z*s,n.z*c-n.y*s); if(part>10.5){ s=sin(uMove.y); c=cos(uMove.y); r.xy=vec2(r.x*c+r.y*s,r.y*c-r.x*s); n.xy=vec2(n.x*c+n.y*s,n.y*c-n.x*s); } p=o+r; }
      else if(part<12.5){ float t=-uMove.y*3.2; vec3 a=vec3(0.0,-0.9075,0.42); float s=sin(t); float c=cos(t); p=o+r*c+cross(a,r)*s+a*dot(a,r)*(1.0-c); n=n*c+cross(a,n)*s+a*dot(a,n)*(1.0-c); }
      else if(part<13.5){ float t=(135.0-uMove.z)*0.01745; float s=sin(t); float c=cos(t); p=o+vec3(r.x*c-r.z*s,r.y,r.x*s+r.z*c); }
      else { p.y+=(dir>0.5?0.62:-0.62)*uMove.z; p.x+=0.07*smoothstep(0.0,0.15,uMove.z); } }
    else { float s=part<7.5?1.0:-1.0; float h=max(0.0,0.24*uMove.w-p.z); p.y+=s*uMove.x*h*0.9; }
  }
  // a creature of the hunt: it blinks, its tail and what is on its head sway, and all of it is pressed together or drawn out
  if(uMove.z>19.5&&uMove.z<20.5){ float W=uMove.w; float t=uTime+uSeed*3.0; if(part>8.5&&part<9.5) p.y-=0.17*W*step(0.955,fract(t*0.31)); if(part>6.5&&part<8.5) p.z+=max(0.0,(part<7.5?1.0:-1.0)*uMove.x)*0.07*W; float tl=1.0-smoothstep(-0.85,-0.32,aP.y); p.x+=tl*0.20*W*sin(t*5.0); p.x+=0.030*W*aP.z*aP.z*sin(t*1.7); p.y+=0.05*W*max(0.0,aP.z-1.05)*sin(t*2.6); p.z*=1.0+uMove.y; p.xy*=1.0-0.5*uMove.y; }
  // standing: the weight is on one leg, so the hip goes out to that side and the shoulders lean the other way
  if(legs&&idle>0.0){ float W=uMove.w; float h=part>2.5?1.36:p.z/W; float k=idle*(fract(uSeed*2.31)>0.5?1.0:-1.0)*(0.5+fract(uSeed*4.13)); float hip=smoothstep(0.10,0.92,h)*(1.0-0.75*smoothstep(0.98,1.40,h)); p.x+=k*W*0.026*hip; float up=smoothstep(1.02,1.34,h)*(1.0-smoothstep(1.42,1.52,h)); p.z-=k*0.085*p.x*up; }
  if(man){ float W=uMove.w; float h=p.z/W; float t=uTime+uSeed*7.0; float chest=smoothstep(0.88,1.36,h); float neck=smoothstep(1.44,1.54,h); bool limb=part>0.5; if(limb&&part>2.5){ chest=1.0; neck=0.0; } if(limb&&part<2.5){ chest=0.0; neck=0.0; }
    // the shoulders turn against the hips, the head keeps looking ahead
    float turn=legs?(uMove.x*0.15*(chest*2.0-1.0)*step(0.86,limb&&part<2.5?0.0:h)-uMove.x*0.13*neck):0.0; if(dance) turn=(dk>2.5&&dk<3.5?0.42:dk>6.5?0.10:0.20)*sin(df*(dk>2.5&&dk<3.5?1.0:0.5))*(chest*1.6-1.0)*smoothstep(0.15,0.85,h); turn+=neck*(0.30*idle+0.07)*sin(t*0.37)*sin(t*0.13+1.0)*1.5; float s=sin(turn); float c=cos(turn); p.xy=vec2(p.x*c+p.y*s,p.y*c-p.x*s); n.xy=vec2(n.x*c+n.y*s,n.y*c-n.x*s);
    float nod=neck*(0.05+0.09*idle)*sin(t*0.29+2.0); p.y+=nod*(p.z-1.50*W); p.z-=nod*p.y;
    if(!limb&&h>1.0&&h<1.42) p.y*=1.0+0.030*(0.5+0.5*sin(t*1.5))*smoothstep(1.0,1.2,h)*step(0.0,p.y);
    // hair and skirts follow a moment later, and the wind is in them
    float hk=aT.z; if((hk>119.5&&hk<120.5||kind>131.5&&kind<132.5)&&!limb){ float ln=smoothstep(1.62,1.30,h); float k=ln*ln; float wv=t*2.3+p.z*9.0; p.x+=W*(k*(0.030*uMove.x*go+0.012*sin(wv)+0.006*sin(wv*2.3+aT.x*4.0))+0.0016*sin(t*5.1+aT.x*11.0)*(0.5+go)); p.y+=W*k*(-0.045*go-0.075*run+0.020*abs(uMove.y)*go+0.010*sin(wv*0.8+1.0)); p.z+=W*k*0.020*run; }
    if((!limb&&h<0.93&&h>0.45)&&!doll){ float k=(0.93-h)*2.2; float a=atan(p.y,p.x); p.x+=W*k*(0.035*uMove.x*go*sin(a*1.0)+0.006*sin(t*2.1+a*2.0)); p.y+=W*k*(0.05*uMove.x*go*cos(a)+0.006*sin(t*1.7+a*3.0)); }
    float lean=(0.012*go+0.040*run)*max(0.0,min(h,1.6)-0.86); if(!(limb&&part<2.5)) p.y+=lean*W;
    // the hips go over the foot that carries, and sink a little with every step
    float bob=0.0; float over=0.0; if(legs){ bob=-0.88*(1.0-cos(uMove.x*(0.40+0.14*run)))*(1.0-0.5*run)+0.05*run*abs(uMove.y); if(go>0.01){ float gw=min(go/0.72,1.15); vec3 gg=gait(uMove.x/go,uMove.y/go)*gw; float ea=reach(gg); gg=gait(-uMove.x/go,-uMove.y/go)*gw; float eb=reach(gg); bob=mix(0.5*(ea+eb+sqrt((ea-eb)*(ea-eb)+0.00006))-uJoint.x,bob,run); } over=-(doll?0.030:0.022)*uMove.y+0.026*idle*sin(uTime*0.31+uSeed*5.0); } if(dance){ bob=-0.90*(1.0-cos(dk<2.5?0.16+0.13*cos(df*2.0):dk<3.5?0.42+0.14*cos(df):dk<4.5?0.18+0.10*cos(df):dk<6.5?0.16+0.13*cos(df*2.0):0.14+0.05*cos(df*2.0))); over=(dk>6.5?0.055*sin(df):dk>3.5&&dk<4.5?0.030*sin(df*0.25):0.040*sin(df*0.5))*(1.0-0.55*smoothstep(1.00,1.40,limb&&part>2.5?1.36:h)); } p.z+=bob*W; p.x+=over*W*smoothstep(0.0,0.9,h); }
  if(uMove.z<-4.5&&part<9.5){ float t=1.40*clamp(-uMove.z-5.0,0.0,1.0); float s=sin(t); float c=cos(t); float h=p.z-1.0; float y=p.y; if(part<0.5&&p.z>1.42) y-=0.0; p.y=y*c+h*s; p.z=1.0+h*c-y*s; n.yz=vec2(n.y*c+n.z*s,n.z*c-n.y*s); }
  if(part<9.5||part>11.5&&part<19.5) p+=vec3(-p.z*uLean.x,-p.z*uLean.y,p.x*uLean.x+p.y*uLean.y);
#endif
  p.z+=p.x*uLean.z+p.y*uLean.w;
  p=vec3(p.x*uAt.w+p.y*uAt.z+uAt.x,-p.x*uAt.z+p.y*uAt.w+uAt.y,p.z+uZ);
  vN=vec3(n.x*uAt.w+n.y*uAt.z,-n.x*uAt.z+n.y*uAt.w,n.z);
  if(aT.z>126.5&&aT.z<127.5){ float h=aT.y; float gust=0.55+0.45*sin(uTime*0.43+p.x*0.05+p.y*0.07); float b=h*h*(0.10+0.16*gust)+h*(0.05*sin(uTime*2.1+aT.x*3.1+p.x*0.8)+0.022*sin(uTime*4.3-h*5.0+aT.x*7.0)); vec2 q=normalize(vec2(0.8,0.6)); float o=dot(vN.xy,q)<0.0?-1.0:1.0; vec2 w=vN.xy*o/max(length(vN.xy),0.01); p.xy+=mix(q,w,0.55)*b*0.75; p.z+=b*b*0.35; }
  if(aT.z>28.5&&aT.z<29.5||aT.z>61.5&&aT.z<63.5) p.xy+=vec2(sin(uTime*1.6+p.x*0.9+p.y*0.4),cos(uTime*1.3+p.y*0.8))*0.05*aT.y; else if(aT.z>14.5&&aT.z<15.5){ p.xy+=vec2(sin(uTime*1.3+p.x*0.7+p.z),cos(uTime*1.1+p.y*0.6+p.z*0.8))*0.022*max(0.0,p.z-0.6); }
  if(part>19.5) p.z+=(part-130.0)*0.04;
  // all of it stands on the land
  vG=uZ; if(uGrid.w>0.5){ vec2 gp=uGrid.w>1.5?mix(uAt.xy,p.xy,1.0-smoothstep(0.03,0.80*max(uMove.w,0.1),p.z)):p.xy; vec2 f=clamp((gp-uGrid.xy)*uGrid.z,0.0,16.999); vec2 i=floor(f); f-=i; float o=i.y*18.0+i.x; float a=knot(o); float b=knot(o+1.0); float c=knot(o+18.0); float d=knot(o+19.0); vG=mix(mix(a,b,f.x),mix(c,d,f.x),f.y); p.z+=vG; if(uZ>20.0) vG+=uZ; if(uGrid.w<1.5) vN.xy-=vec2(mix(b-a,d-c,f.y),mix(c-a,d-b,f.x))*uGrid.z*vN.z; }
  vC=vec4(aC.rgb/255.0,aC.a); vT=aT; if(aT.z>129.4) vT.z=floor(aT.z+0.5); vP=p; vL=uLight*vec4(p+vN*0.05,1.0); gl_Position=uM*vec4(p,1.0);
}"""

    // held apart (and joined when the app runs): one text of the compiled app may not be longer than 64 KB
    private val METRO = """// ---- under the ground: every lamp of a station, its tunnels and its trains is reckoned here, for each point; uMet: half the platform, the stairs' foot and head, the hall's back; uCar: the two nearest trains (x, y, half their length, half their width), uCarZ: their ceiling
uniform vec4 uMet; uniform vec4 uCar[2]; uniform float uCarZ;
float tube(vec3 p,vec3 N,float x,float z,float y0,float y1){ vec2 v=vec2(x-p.x,z-p.z); float h=max(length(v),0.22); float a=(y1-p.y)/h; float b=(p.y-y0)/h; float e=0.5*(a/sqrt(1.0+a*a)+b/sqrt(1.0+b*b)); return max(0.0,e)*(max(0.0,dot(N.xz,v/h)+0.10)+0.50*abs(N.y))/h; }
float bulb(vec3 p,vec3 N,vec3 q){ vec3 v=q-p; float d2=dot(v,v); return max(0.0,dot(N,v)/sqrt(d2)*0.9+0.10)/(d2+0.35); }
int aboard(vec3 p){ for(int i=0;i<2;i++){ vec4 c=uCar[i]; if(c.z>0.0&&abs(p.x-c.x)<c.w-0.03&&abs(p.y-c.y)<c.z&&p.z>-0.06&&p.z<uCarZ+0.02) return i; } return -1; }
vec3 metro(vec3 p,vec3 N){ float r=uMet.x; float f=uMet.y; float h=uMet.z; float b=uMet.w; vec3 cool=vec3(0.92,1.0,1.0); vec3 e=vec3(0.0);
  int in0=aboard(p); if(in0>=0){ vec4 c=in0==0?uCar[0]:uCar[1]; float t=tube(p,N,c.x-0.5,uCarZ-0.03,c.y-c.z,c.y+c.z)+tube(p,N,c.x+0.5,uCarZ-0.03,c.y-c.z,c.y+c.z); float lo=smoothstep(-0.1,1.0,p.z); return vec3(1.0,0.97,0.91)*(t*0.29+0.075+0.065*lo)*(0.62+0.38*lo); }
  float ay=abs(p.y); bool up=p.z>5.2&&p.y<h+0.6||p.y<h; // the hall and the way out
  if(up){ float zc=uMet.y*0.0+9.55; float gy=floor((p.y-b-3.0)/5.0+0.5); for(int j=-1;j<2;j++){ float yy=b+3.0+5.0*clamp(gy+float(j),0.0,4.0); for(int i=-1;i<2;i++) e+=vec3(1.0,0.93,0.82)*bulb(p,N,vec3(float(i)*6.0,yy,zc))*1.45; }
    float w=9.0-abs(p.x); float ao=(0.55+0.45*smoothstep(0.0,0.9,w))*(0.72+0.28*smoothstep(6.3,7.3,p.z)); e=e*ao+0.055*ao; float day=smoothstep(b+4.0,b-7.0,p.y); e+=vec3(0.62,0.80,1.0)*(1.0-0.92*uNight)*day*(0.35+0.65*max(0.0,-N.y*0.4+N.z)); return e; }
  if(ay>r-0.02){ float q=ay-r; float s=p.y>0.0?1.0:-1.0; float sx=p.x>0.0?1.0:-1.0; float k=floor(q/12.0)*12.0+6.0; float lx=sx*6.42+1.86; for(int j=-1;j<2;j++) e+=vec3(1.0,0.70,0.36)*bulb(p,N,vec3(lx,s*(r+k+12.0*float(j)),2.26))*0.75; e+=cool*0.20*exp(-max(q,0.0)/4.5)*(0.5+0.5*max(0.0,-N.y*s)); e+=0.006; }
  else { float t=0.0; if(p.y>f-3.0){ t+=tube(p,N,-3.4,4.24,f+1.0,r-1.0)+tube(p,N,3.4,4.24,f+1.0,r-1.0); } float sd=tube(p,N,p.x>0.0?7.9:-7.9,4.04,-r+0.5,r-0.5); if(abs(p.x)<2.76&&p.y<f){ float sl=(f-p.y)/(f-h); float z=4.2+sl*5.4; e+=cool*(tube(p,N,-2.0,z,h,f)+tube(p,N,2.0,z,h,f))*0.55; sd=0.0; }
    float ao=1.0; float pit=smoothstep(-1.15,0.15,p.z); if(abs(p.x)>4.9) ao*=0.22+0.78*pit; 
    if(p.y>f+2.0){ float py=mod(p.y-f-7.0+4.5,9.0)-4.5; if(p.y<r-2.0){ float o=length(vec2(max(abs(p.x)-0.40,0.0),max(abs(py)-0.40,0.0))); if(N.z>0.5) ao*=0.45+0.55*smoothstep(0.0,0.9,o); if(N.z<-0.5&&p.z>3.9) ao*=0.55+0.45*smoothstep(0.0,0.8,o); }
      float by=mod(p.y-f-11.5+9.0,18.0)-9.0; float bo=length(vec2(max(abs(p.x)-0.42,0.0),max(abs(by)-0.95,0.0))); if(N.z>0.5&&p.z<0.1&&p.y<r-8.0) ao*=0.30+0.70*smoothstep(0.0,0.55,bo); }
    float wl=8.7-abs(p.x); ao*=0.70+0.30*smoothstep(0.0,0.8,wl+(abs(N.x)>0.5?9.0:0.0)); if(abs(N.z)<0.4) ao*=(0.70+0.30*smoothstep(4.3,3.7,p.z))*(0.72+0.28*smoothstep(-0.1,0.7,p.z+(abs(p.x)>4.9?1.3:0.0)));
    e+=cool*(t*0.58+sd*0.22)*ao+vec3(0.034,0.038,0.041)*ao; }
  // a lit train throws its windows on what stands beside it
  for(int i=0;i<2;i++){ vec4 c=uCar[i]; if(c.z<=0.0) continue; float dx=abs(p.x-c.x)-c.w; float dy=abs(p.y-c.y)-c.z; if(dy>1.0||dx<-0.02||dx>5.0) { if(dx<0.05&&p.z<0.0&&dy<0.0) e*=0.35; continue; } float w=0.5+0.5*smoothstep(-0.35,0.35,sin((p.y-c.y)*2.1)); float fc=N.z>0.5?0.55:max(0.0,-N.x*sign(p.x-c.x)); e+=vec3(1.0,0.95,0.86)*0.42*w*fc/(0.6+dx*dx*0.9)*smoothstep(3.0,1.6,p.z)*smoothstep(1.0,-0.5,dy); }
  return e; }
// what a smooth face shows of the lamps, looking along R from p; g is how blurred
vec3 lampsIn(vec3 p,vec3 R,float g){ float r=uMet.x; vec3 o=vec3(0.0); int a=aboard(p); if(a>=0){ vec4 c=a==0?uCar[0]:uCar[1]; if(R.z<0.03) return vec3(0.12); float t=(uCarZ-p.z)/R.z; vec2 q=p.xy+R.xy*t; float w=0.10+g*t; float x=abs(abs(q.x-c.x)-0.5); return vec3(1.0,0.97,0.91)*(smoothstep(w,w*0.25,x)*0.10/w*step(abs(q.x-c.x),c.w)*1.4+0.10); }
  if(R.z<0.02) return vec3(0.03);
  if(p.z>5.2&&p.y<uMet.z+0.6){ float t=(9.55-p.z)/R.z; vec2 q=p.xy+R.xy*t; if(abs(q.x)>9.0||q.y<uMet.w||q.y>uMet.z) return vec3(0.10,0.095,0.085); vec2 c=vec2(abs(q.x)>3.0?abs(q.x)-6.0:q.x,mod(q.y-uMet.w-3.0+2.5,5.0)-2.5); float w=0.10+g*t; float l=length(c); return vec3(1.0,0.93,0.82)*(smoothstep(0.62+w,0.62-w,l)*0.62*0.62/((0.62+w)*(0.62+w))*1.8+0.10); }
  float t=(4.2-p.z)/R.z; vec2 q=p.xy+R.xy*t; if(abs(p.y)>r||abs(q.y)>r) return vec3(0.02); if(q.y<uMet.y) return vec3(0.05); float w=0.15+g*t; float x=abs(abs(q.x)-3.4); float s=smoothstep(w,w*0.2,x)*0.15/w*2.2; if(abs(q.x)>8.7) s=0.0; return vec3(0.92,1.0,1.0)*(s+0.07); }
""".trimStart()
    /** The same scans on what has its own places (a board, a sheet of metal, the tiles of a roof), so the grain goes along with the thing and does not swim when it moves. */
    private val SKINS = """// how light surface id is here against its own middle, laid by the thing's own places, size of them wide; 1 where there is none
float skin(float id,float size,float mid){
#if defined(GL_EXT_shader_texture_lod) && defined(GL_OES_standard_derivatives)
  if(uPhoto<1.5) return 1.0; vec2 dx=gTx/size; vec2 dy=gTy/size; float lx=length(dx); float ly=length(dy); float w=1.0-smoothstep(0.05,0.20,sqrt(lx*ly)); if(w<=0.0) return 1.0; float m=min(1.0,0.06/max(min(lx,ly),0.000001))*0.984*0.25; vec2 q=(vec2(mod(id,4.0),floor(id/4.0+0.01))+(fract(vT.xy/size)*504.0+4.0)/512.0)*0.25;
  vec3 t=texture2DGradEXT(uPhA,q,dx*m,dy*m).rgb; vec3 b=texture2DGradEXT(uPhN,q,dx*m,dy*m).rgb*2.0-1.0; return mix(1.0,dot(t,vec3(0.3333))/mid*(1.0+0.45*(b.x+b.y)),w);
#else
  return 1.0;
#endif
}
""".trimEnd()
    private val SKIN_LIT = """  if(uPhoto>1.5&&glow<=0.0){ // wood, sheet metal, roof tiles, boards, cast concrete and what one sees overhead: scanned ones over the drawn
    if(k==18.0) c*=clamp(skin(15.0,1.1,0.241),0.45,1.6); else if(k==23.0) c*=clamp(skin(8.0,1.9,0.485),0.55,1.5); else if(k==17.0) c*=clamp(skin(12.0,2.2,0.305),0.45,1.6); else if(k==16.0) c*=clamp(mix(1.0,skin(9.0,1.4,0.247),0.40),0.75,1.3);
    else if(uMet.x<=0.0&&(k==1.0&&vC.a>59.5&&vC.a<60.5||k==114.0&&mod(floor(vC.a+0.5),6.0)<0.5)){ float pw=surf(10.0,2.8,N,pc,pn); if(pw>0.0) c*=mix(1.0,clamp(dot(pc,vec3(0.3333))/0.609,0.5,1.5),pw*0.9); }
    else if(uIn>0.5&&uMet.x<=0.0&&N.z<-0.6&&(k==1.0||k==0.0||k==27.0)&&dot(c,vec3(0.3333))>0.45){ bool big=uRows.x>0.0; float pw=surf(big?11.0:7.0,big?3.6:2.4,vec3(0.0,0.0,-1.0),pc,pn); if(pw>0.0){ float lm=dot(pc,vec3(0.3333)); c*=mix(1.0,big?lm/0.957*(1.0+0.5*(pn.x+pn.y)):clamp(lm/0.78,0.8,1.15),pw); } } }
""".trimEnd() + "\n"
    private val METRO_LIT = """  if(uMet.x>0.0){ // a station, its tunnels and its trains
    bool flr=k==27.0&&N.z>0.9; if(flr){ vec4 gr=dt(vP.xy*1.9); vec4 g2=dt(vP.yx*5.3); c*=0.80+0.34*gr.r*g2.g*2.0; c*=0.86+0.22*nz(vP.xy*0.13).r; gloss=0.9; }
    bool ride=aboard(vP)>=0||k==20.0||k==75.0; // what moves takes its grain from the thing itself, not from the place it is at
    if(!ride){ vec3 pc; vec3 pn; bool nu=uPhoto>1.5; bool top=N.z<-0.7; float id=nu&&top&&vP.z>9.0&&k!=16.0&&k!=8.0?11.0:nu&&top&&k==1.0?10.0:k==27.0?(flr?(nu&&vP.z>5.2?13.0:4.0):nu&&fract(vC.r*7.3+vC.b*3.1)>0.4?14.0:5.0):k==1.0?7.0:k==26.0?3.0:k==91.0||k==92.0?6.0:k==93.0?5.0:-1.0; if(id>=0.0){ vec3 n0=abs(N.z)>0.7?vec3(0.0,0.0,1.0):abs(N.x)>abs(N.y)?vec3(sign(N.x),0.0,0.0):vec3(0.0,sign(N.y),0.0); float pw=surf(id,id==11.0?3.6:flr?1.35:id==14.0?1.5:k==27.0?1.7:2.0,n0,pc,pn); if(pw>0.0){ float lm=dot(pc,vec3(0.3333))/(id==5.0?0.683:id==4.0?0.42:id==7.0?0.78:id==11.0?0.957:id==13.0?0.739:id==14.0?0.589:id==10.0?0.609:0.40); c*=mix(1.0,clamp(lm,0.55,1.45),pw*(id==5.0?0.45:id==14.0?0.75:0.85)); if(!flr) N=normalize(mix(N,pn,k==27.0?0.25:0.8)); } }
      if(!flr&&abs(N.z)<0.5&&(k==27.0||k==1.0||k==93.0||k==16.0)){ float hz=vP.z>5.2?vP.z-6.3:vP.z; float gr=nz(vec2((vP.x+vP.y)*0.31,vP.z*0.17)).r; c*=1.0-0.30*smoothstep(0.75,0.0,hz)*(0.35+gr); c*=0.93+0.13*nz(vec2((vP.x+vP.y)*0.9,vP.z*0.08)).g; } }
    else if(k==75.0&&N.z>0.8){ vec2 u=vT.xy*vec2(9.0,9.0); vec2 i=floor(u); vec2 f=fract(u)-0.5; float r=h1(i); vec2 o=(vec2(h1(i+3.1),h1(i+7.7))-0.5)*0.6; float dts=smoothstep(0.15,0.10,length(f-o)); vec3 fl=r<0.3?vec3(0.75,0.77,0.76):r<0.6?vec3(0.30,0.42,0.55):vec3(0.16,0.18,0.20); c=mix(c*(0.88+0.24*dt(vT.xy*1.7).r),fl,dts*0.75); c*=0.84+0.26*nz(vT.xy*0.35).r; gloss=0.5; }
    else if(k==75.0||k==20.0||k==16.0||k==8.0){ float br=dt(vec2(vT.x*0.35,vT.y*6.0)).r; c*=0.92+0.16*br; float dm=nz(vec2(vT.x*0.22,vT.y*0.45+0.3)).r; c*=k==20.0||k==8.0?1.0-0.22*smoothstep(0.45,0.85,dm)*smoothstep(2.2,0.3,vP.z+0.6):0.95+0.08*dm; }
    if(k==1.0||k==11.0) c*=0.80+0.36*nz(vP.yz*0.31+vP.xx*0.2).r; if(k==1.0&&abs(vP.y)>uMet.x) c*=0.70+0.45*nz(vec2(vP.y*0.35,vP.z*0.05)).g; // damp runs down the tunnel's wall
    vec3 alb=c*(0.06+0.88*c); vec3 lit=alb*metro(vP+N*0.01,N)*2.05; vec3 R=reflect(-V,N); float nv=max(0.0,dot(V,N)); float sp=k==27.0?1.0:k==16.0||k==8.0||k==20.0?0.75:k==25.0?0.9:0.0;
    if(flr){ R=normalize(R+vec3((dt(vP.xy*0.8).rg-0.5)*0.035,0.0)); } if(sp>0.0){ float fr=0.045+0.70*pow(1.0-nv,5.0); float dirt=flr?0.45+0.75*nz(vP.xy*0.21+0.3).g:0.8; lit+=lampsIn(vP+N*0.02,R,flr?0.045:0.07)*fr*sp*dirt*2.2; }
    if(glow>0.0) lit=mix(lit,c*c*(k==6.0?2.6:0.95),k==6.0?1.0:clamp(glow,0.0,1.0)*(k==4.0?0.55:0.8)); lit=mix(lit,vec3(0.020,0.022,0.024),1.0-exp(-d/210.0)); gl_FragColor=vec4(film(lit),0.0); return; }
""".trimEnd() + "\n"
    private val HALL = """// ---- a hall under skylights, two storeys round an open middle: uHall the middle (x0, x1, y0, y1), uHallZ the gallery's height, the roof's, how wide and how deep it all is, uHallW the ribs' half width (0: no such hall)
uniform vec4 uHall; uniform vec4 uHallZ; uniform float uHallW;
float side(vec3 a,vec3 b,vec3 N){ float t=acos(clamp(dot(a,b),-0.9999,0.9999)); return dot(cross(a,b),N)*t/max(sin(t),0.001); }
// how much of the sky in the roof a face at p sees; under the gallery only what its opening lets through
float skyE(vec3 p,vec3 N){ vec4 o=uHall; if(p.z<uHallZ.x){ float k=(uHallZ.y-p.z)/max(uHallZ.x-p.z,0.05); o.xz=max(o.xz,p.xy+(uHall.xz-p.xy)*k); o.yw=min(o.yw,p.xy+(uHall.yw-p.xy)*k); }
  if(N.x>0.7) o.x=max(o.x,p.x); if(N.x<-0.7) o.y=min(o.y,p.x); if(N.y>0.7) o.z=max(o.z,p.y); if(N.y<-0.7) o.w=min(o.w,p.y); if(o.y-o.x<0.01||o.w-o.z<0.01) return 0.0; float h=max(uHallZ.y-p.z,0.05);
  vec3 a=normalize(vec3(o.x-p.x,o.z-p.y,h)); vec3 b=normalize(vec3(o.y-p.x,o.z-p.y,h)); vec3 c=normalize(vec3(o.y-p.x,o.w-p.y,h)); vec3 d=normalize(vec3(o.x-p.x,o.w-p.y,h)); return max(0.0,(side(a,b,N)+side(b,c,N)+side(c,d,N)+side(d,a,N))/6.2832); }
float inMid(vec2 q,float e){ return smoothstep(uHall.x-e,uHall.x+e,q.x)*smoothstep(uHall.y+e,uHall.y-e,q.x)*smoothstep(uHall.z-e,uHall.z+e,q.y)*smoothstep(uHall.w+e,uHall.w-e,q.y); }
// the ribs between the panes, as wide as they look from where the light comes
float ribs(vec2 q,vec2 lean,float e){ vec2 l=uHall.yw-uHall.xz; vec2 s=l/max(vec2(3.0),floor(l/1.7)); vec2 f=abs(fract((q-uHall.xz)/s+0.5)-0.5)*s; vec2 w=min(vec2(uHallW)+abs(lean)*uHallW*1.6,s*0.40); vec2 m=smoothstep(w-e,w+e,f); return m.x*m.y; }
float sunIn(vec3 p,float px){ if(uSunC.r<0.05) return 0.0; float t=(uHallZ.y-p.z)/uRay.z; if(t<0.02) return 0.0; float e=0.012+t*0.007+px; vec2 q=p.xy+uRay.xy*t; float m=inMid(q,e); if(m<=0.0) return 0.0; if(p.z<uHallZ.x+0.28) m*=inMid(p.xy+uRay.xy*((uHallZ.x+0.28-p.z)/uRay.z),e); return m*ribs(q,uRay.xy/uRay.z,e); }
vec3 skyTone(){ return mix(mix(vec3(0.90,0.98,1.10),uLow*1.05,0.40),vec3(0.018,0.026,0.050),uWet); }
vec3 hall(vec3 p,vec3 N){ float day=1.0-uWet; vec3 e=skyTone()*skyE(p,N)*1.30; vec2 od=max(max(uHall.xz-p.xy,p.xy-uHall.yw),0.0); float near0=exp(-length(od)/3.0); bool low=p.z<uHallZ.x+0.02;
  // what the lit floor and the walls give back, warmer than the sky
  e+=vec3(1.0,0.90,0.78)*(0.055+(low?0.20*near0:0.23))*(0.62+0.38*max(0.0,-N.z)+0.22*abs(N.y)+0.10*N.x)*(day*0.92+0.08)*(1.0+0.22*uSunC.r*step(0.05,uSunC.r));
  vec2 g=uHall.xz; if(low){ float zl=uHallZ.x-0.42; float y0=1.0; float y1=uHallZ.w-1.0; e+=vec3(1.0,0.76,0.48)*(tube(p,N,g.x*0.5,zl,y0,y1)+tube(p,N,uHallZ.z-g.x*0.5,zl,y0,y1))*(0.34+0.30*uWet); }
  // the lamps like bells: a warm round of light under each
  vec2 l=uHall.yw-uHall.xz; vec2 n=max(vec2(2.0),floor(l/5.0+0.5)); vec2 c=l/n; vec2 i0=floor((p.xy-uHall.xz)/c-0.5); for(int a=0;a<2;a++) for(int b=0;b<2;b++){ vec2 i=clamp(i0+vec2(float(a),float(b)),vec2(0.0),n-1.0); vec3 q=vec3(uHall.xz+(i+0.5)*c,4.88+mod(i.x+i.y,2.0)*0.5); vec3 v=q-p; float dn=v.z/max(length(v),0.05); e+=vec3(1.0,0.70,0.40)*bulb(p,N,q)*smoothstep(0.22,0.62,dn)*(1.5+3.6*uWet); }
  if(!low) e+=vec3(1.0,0.72,0.44)*0.16*uWet;
  // darker where walls and floor meet, and round the feet of the columns
  vec2 wd=min(p.xy,uHallZ.zw-p.xy); float ao=1.0; if(abs(N.z)>0.7) ao*=0.55+0.45*smoothstep(0.0,0.9,min(wd.x,wd.y)); else ao*=0.70+0.30*smoothstep(0.0,0.8,p.z); if(N.z<-0.7) ao*=0.80; if(low&&N.z<0.7) ao*=0.78+0.22*smoothstep(0.0,0.7,uHallZ.x-p.z);
  if(N.z>0.7&&p.z<0.1){ vec2 k=(p.xy-uHall.xz)/c; vec2 r=clamp(floor(k+0.5),vec2(0.0),n); if(r.x<0.5||r.x>n.x-0.5||r.y<0.5||r.y>n.y-0.5){ float o=length((k-r)*c)-0.22; ao*=0.45+0.55*smoothstep(-0.05,0.65,o); } }
  return e*ao; }
// what a polished floor shows along R
vec3 hallIn(vec3 p,vec3 R,float g){ if(R.z<0.02) return vec3(0.12); float t=(uHallZ.x-p.z)/R.z; vec2 q=p.xy+R.xy*t; float m=inMid(q,0.10+g*t); vec3 o=vec3(0.13,0.12,0.11)*(1.0-0.75*uWet); float x=min(abs(q.x-uHall.x*0.5),abs(q.x-uHallZ.z+uHall.x*0.5)); float w=0.10+g*t; o+=vec3(1.0,0.76,0.48)*smoothstep(0.75+w,0.75-w,x)*0.8; if(m<=0.0) return o; t=(uHallZ.y-p.z)/R.z; q=p.xy+R.xy*t; float e=0.03+g*t; float s=inMid(q,e*2.0); vec3 up=mix(vec3(0.30,0.28,0.26)*(1.0-0.8*uWet),skyTone()*1.7*mix(0.45,1.0,ribs(q,R.xy/R.z,e)),s); return mix(o,up,m); }
""".trimStart()
    private val HALL_LIT = """  if(uHallW>0.0){ float dv=length(uEye-vP); bool flr=N.z>0.9&&vP.z<0.05&&(k==27.0||k==93.0||k==1.0); if(k==1.0) c*=0.94+0.10*nz(vec2(dot(vP.xy,vec2(N.y+N.z,N.x)),vP.z+vP.y*N.z)*0.23).r; if(flr){ vec4 gr=dt(vP.xy*1.7); c*=0.90+0.20*gr.r; }
    vec3 alb=c*(0.06+0.88*c); vec3 q=vP+N*0.012; vec3 lit=alb*hall(q,N)*mix(1.38,1.75,uWet)*(vP.z>uHallZ.y-0.6&&N.z<0.7?0.62:1.0); float nl=dot(N,uRay); if(nl>0.0) lit+=alb*uSunC*sunIn(q,dv*0.0015)*nl*1.25; if(uSunC.r>0.05) lit+=alb*uSunC*beam(q)*max(0.10,nl)*0.95;
    float nv=max(0.0,dot(V,N)); vec3 R=reflect(-V,N); float sp=flr?1.0:k==5.0||k==16.0||k>20.2&&k<20.8?0.55:k==18.0?0.30:0.0; if(sp>0.0){ if(flr) R=normalize(R+vec3((dt(vP.xy*0.9).rg-0.5)*0.030,0.0)); float fr=0.045+0.62*pow(1.0-nv,5.0); lit+=(R.z>0.0?hallIn(q,R,flr?0.05:0.10):alb*0.5)*fr*sp*(flr?0.55+0.55*nz(vP.xy*0.19).g:0.8)*1.35; }
    if(k>119.5&&k<140.0){ float fr=pow(1.0-nv,3.0); lit+=(alb*0.6+0.02)*fr*(0.5+0.5*N.z)*(1.0-0.6*uWet); }
    // dust in the sun's beams
    if(uFine>0.5&&uSunC.r>0.05){ vec3 st=(vP-uEye)*min(1.0,22.0/max(dv,0.1))/7.0; vec3 at=uEye+st*h1(gl_FragCoord.xy*0.37+0.7); float s=0.0; for(int i=0;i<7;i++){ s+=sunIn(at,0.10); at+=st; } lit+=uSunC*s/7.0*min(dv,22.0)*0.0042; }
    if(glow>0.0) lit=mix(lit,c*c*(k==6.0?2.3:0.95),k==6.0?1.0:clamp(glow,0.0,1.0)*(k==4.0?0.55:0.8)); gl_FragColor=vec4(film(lit),0.0); return; }
""".trimEnd() + "\n"
    /** Scanned surfaces (brick, stone, marble, granite, plaster, paving, asphalt; ambientCG, CC0) laid over what is drawn from numbers, each with its own relief: eight in an atlas of four by two (map3d/albedo.jpg, normal.jpg). */
    val FS = """
#ifdef GL_OES_standard_derivatives
#extension GL_OES_standard_derivatives : enable
#endif
#ifdef GL_EXT_shader_texture_lod
#extension GL_EXT_shader_texture_lod : enable
#endif
precision highp float;
uniform vec3 uEye; uniform vec3 uSun; uniform vec3 uSunC; uniform vec3 uAmb; uniform vec3 uLow; uniform vec3 uHigh; uniform vec3 uTint; uniform vec3 uTint2;
uniform vec2 uFade; uniform float uNight; uniform float uFog; uniform vec2 uFoot; uniform float uTime; uniform float uWet; uniform float uIn; uniform float uShade; uniform float uSnow; uniform float uFine; uniform vec4 uDrift; uniform sampler2D uTex; uniform sampler2D uMap; uniform sampler2D uNoi; uniform sampler2D uDet; uniform sampler2D uDome;
uniform mat4 uLight; uniform vec4 uBoard; uniform vec4 uPane[8]; uniform vec2 uPaneZ[8]; uniform float uPanes; uniform vec3 uRay; uniform float uStorey; uniform vec4 uLamp[8]; uniform float uLamps; uniform float uCosy; uniform vec4 uRows; uniform vec4 uRowsC; uniform sampler2D uGlow; uniform vec3 uGlowAt; uniform float uDeck; uniform vec4 uAt; uniform vec4 uWear; uniform vec4 uBand; uniform vec4 uSlope; uniform vec2 uAlong; uniform float uBandZ;
varying vec4 vC; varying vec3 vT; varying vec3 vP; varying vec3 vN; varying vec4 vL; varying float vG;$AIR$TURF
// the way from this point to the sun, followed out through the windows of the room
float beam(vec3 p){ float s=0.0; for(int i=0;i<8;i++){ if(float(i)>=uPanes) break; vec4 w=uPane[i]; float t=w.x>0.5?(w.y-p.y)/uRay.y:(w.y-p.x)/uRay.x; if(t<0.02||t>40.0) continue; vec3 q=p+uRay*t; float a=w.x>0.5?q.x:q.y; float e=0.012+t*0.010; float m=smoothstep(w.z-e,w.z+e,a)*smoothstep(w.w+e,w.w-e,a)*smoothstep(uPaneZ[i].x-e,uPaneZ[i].x+e,q.z)*smoothstep(uPaneZ[i].y+e,uPaneZ[i].y-e,q.z); float b=abs(a-(w.z+w.w)*0.5); m*=smoothstep(0.018,0.018+e*1.4,b); s=max(s,m); } return s; }
vec4 nz(vec2 p){ return texture2D(uNoi,p); }
${METRO}${HALL}uniform sampler2D uScan; uniform sampler2D uShop; uniform sampler2D uPhA; uniform sampler2D uPhN; uniform float uPhoto; vec3 gPx; vec3 gPy; vec2 gTx; vec2 gTy;
// the scanned surface id at this place, one picture being size metres wide: its colour, the face bent by its relief, and how much of it shows (none far off)
float surf(float id,float size,vec3 n,out vec3 col,out vec3 bent){ col=vec3(0.5); bent=n;
#if defined(GL_EXT_shader_texture_lod) && defined(GL_OES_standard_derivatives)
  if(uPhoto<0.5) return 0.0; vec3 T; vec3 B; if(abs(n.z)<0.6){ T=normalize(vec3(-n.y,n.x,0.0)); B=vec3(0.0,0.0,1.0); } else { T=vec3(1.0,0.0,0.0); B=vec3(0.0,1.0,0.0); }
  vec2 uv=vec2(dot(vP,T),-dot(vP,B))/size; vec2 dx=vec2(dot(gPx,T),-dot(gPx,B))/size; vec2 dy=vec2(dot(gPy,T),-dot(gPy,B))/size;
  float lx=length(dx); float ly=length(dy); float w=1.0-smoothstep(0.04,0.16,sqrt(lx*ly)); if(w<=0.0) return 0.0;
  // never past what the gutter round each picture allows
  float m=min(1.0,0.06/max(min(lx,ly),0.000001)); float rw=uPhoto>1.5?0.25:0.5; if(id>7.5&&uPhoto<1.5) return 0.0; dx*=m*0.984*vec2(0.25,rw); dy*=m*0.984*vec2(0.25,rw);
  vec2 q=(vec2(mod(id,4.0),floor(id/4.0+0.01))+(fract(uv)*504.0+4.0)/512.0)*vec2(0.25,rw);
  col=texture2DGradEXT(uPhA,q,dx,dy).rgb; vec3 t=texture2DGradEXT(uPhN,q,dx,dy).rgb*2.0-1.0; bent=normalize(n*max(t.z,0.3)+(T*t.x+B*t.y)*1.5*w); return w;
#else
  return 0.0;
#endif
}
${SKINS}
vec4 dt(vec2 p){ return texture2D(uDet,p); }
// what stands in the sky that way, its clouds too: glass, paint, puddles and the sea show it
vec3 skyc(vec3 d){ return texture2D(uDome,d.xy/(1.0+abs(d.z))*0.49+0.5).rgb*1.6; } // as a colour among colours
vec3 sky(vec3 d){ vec3 c=skyc(d); return uIn>0.5?c:c*c; } // as light
// a joint or crack of width w at distance x from its middle; e is how much one dot covers there, so far ones fade and do not flicker
float seam(float x,float w,float e){ return (1.0-smoothstep(w,w+e,x))*min(1.0,w*1.6/e); }
// one leaf of a net of them: x over 0 outside it, y and z its own chance, w how far from its middle rib
vec4 leafAt(vec2 q,float s){ vec2 i=floor(q); vec2 f=fract(q)-0.5; float r=h1(i+s); f+=0.22*vec2(r-0.5,h1(i+s+5.0)-0.5); float a=r*6.283; f=vec2(f.x*cos(a)-f.y*sin(a),f.x*sin(a)+f.y*cos(a)); return vec4(abs(f.y)*1.15+f.x*f.x*0.95-0.24-0.07*r,h1(i+3.0+s),h1(i+11.0+s),f.y); }
// ---- the modelled people: their skin, what is painted on it, cloth with its own relief, hair in strands, lace over skin, metal, eyes
uniform float uRoof; uniform vec4 uPeek; uniform float uPeekZ; uniform sampler2D uDoll; uniform vec4 uMk[9];
vec3 lin(vec3 c){ return c*c*(0.18+0.82*c)+0.005*c; }
vec3 dtex(vec2 o,vec2 q){ vec2 f=(o+fract(q)*256.0)/2048.0;
#if defined(GL_EXT_shader_texture_lod) && defined(GL_OES_standard_derivatives)
  return texture2DGradEXT(uDoll,f,dFdx(q)*0.125,dFdy(q)*0.125).rgb;
#else
  return texture2D(uDoll,f,-2.0).rgb;
#endif
}
vec3 dskin(vec3 tx,vec3 tone){ vec3 rt=tx*tx*(0.25+0.75*tx)/vec3(0.40,0.170,0.090); float lu=dot(rt,vec3(0.4,0.4,0.2)); rt=clamp(mix(vec3(lu),rt,0.62),0.0,2.0); return lin(tone)*rt*0.60; }
float dfab(float f,vec2 p){ if(f<0.5||f>7.5&&f<8.5){ vec2 q=p*(f<0.5?vec2(16.0,12.0):vec2(32.0,24.0)); return abs(sin((q.x+0.25*abs(sin(q.y*3.1416)))*3.1416))*0.22; } if(f<1.5) return 0.10*sin((p.x+p.y)*125.0); if(f<2.5){ float n=abs(fract(p.x*4.0)-0.5); float r=fract(p.y*7.0+n*1.1); float e=abs(n*2.0-0.55)*1.6; e*=e; e*=e; return (1.0-min(e,1.0))*(0.55+0.45*sin(r*3.1416))*0.95; }
  if(f<3.5) return pow(abs(sin(p.x*50.265)),0.7)*0.62; if(f<4.5) return 0.12*sin((p.x+2.0*p.y)*125.0)+0.10*dt(p*1.7).r; if(f<6.5){ vec4 a=dt(p*0.55); return (0.62*a.b+0.38*dt(p*1.6+0.3).b)*(f<5.5?0.75:0.30); } return 0.0; }
float unpack(vec4 c){ return dot(c,vec4(1.0,1.0/255.0,1.0/65025.0,1.0/16581375.0)); }
// what the years do to a painted wall: clouds in the paint, streaks the rain drew, damp at the foot; p in metres along and up, hz over the ground
vec3 aged(vec3 c,vec2 p,float hz){ vec4 m=nz(p*0.047); c*=0.92+0.16*m.r; if(uFine>0.5){ c=mix(c,c*vec3(0.88,0.85,0.80),0.14*smoothstep(0.50,0.78,nz(vec2(p.x*0.21,p.y*0.021)).g)); c*=0.97+0.06*dt(p*0.55).r; } return mix(c,c*vec3(0.72,0.69,0.65),0.30*smoothstep(0.30+0.7*m.g,0.0,hz)); }
float hit(vec2 p,float z){ return step(z,unpack(texture2D(uMap,p))); }
float four(vec2 p,float z){ float n=uFine>0.5?2048.0:1024.0; float t=1.0/n; vec2 q=p*n-0.5; vec2 f=fract(q); p=(floor(q)+0.5)*t; return mix(mix(hit(p,z),hit(p+vec2(t,0.0),z),f.x),mix(hit(p+vec2(0.0,t),z),hit(p+vec2(t,t),z),f.x),f.y); }
float sun(float d){ float cl=1.0; if(uDrift.z>0.0) cl=1.0-uDrift.z*smoothstep(uDrift.w,uDrift.w+0.22,nz(vP.xy*0.00045-uDrift.xy*4.0).r); if(uShade<0.01) return cl; vec3 q=vL.xyz*0.5+0.5; vec2 e=abs(vL.xy); if(max(e.x,e.y)>0.98||q.z>0.999) return cl; float z=q.z-0.0010; float s;
  // the soft edge is only worked out in full where it can be seen; further off a few looks do
  if(uFine>0.5&&d<11.0){ const float t=1.0/2048.0; s=0.28*four(q.xy,z)+0.18*(four(q.xy+vec2(1.6,0.7)*t,z)+four(q.xy+vec2(-0.7,1.6)*t,z)+four(q.xy+vec2(-1.6,-0.7)*t,z)+four(q.xy+vec2(0.7,-1.6)*t,z)); } else if(uFine>0.5&&d<32.0){ const vec2 t=vec2(1.1,0.5)/2048.0; s=0.5*(four(q.xy+t,z)+four(q.xy-t,z)); } else s=four(q.xy,z);
  float edge=smoothstep(0.80,0.98,max(e.x,e.y)); return cl*mix(1.0,mix(s,1.0,edge),uShade); }
// how much of the air between the eye and this place the sun shines through: its beams stand in the gaps between houses and leaves
float shafts(float d){ float far=min(d,46.0); vec4 a=uLight*vec4(uEye,1.0); vec4 b=uLight*vec4(uEye+(vP-uEye)*(far/max(d,0.01)),1.0); float n=fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584)))); float s=0.0;
  for(int i=0;i<5;i++){ vec3 q=mix(a.xyz,b.xyz,(float(i)+n)/5.0); vec3 p=q*0.5+0.5; s+=max(abs(q.x),abs(q.y))>0.98?1.0:hit(p.xy,p.z-0.0008); } return s/5.0*(1.0-exp(-far*0.030)); }
// paving stones at g: x how near a joint (1 in it), y the stone's own chance, zw where on the stone
vec4 pave(vec2 g,float ty,float e){ vec2 q; vec2 i; vec2 f; vec2 sz;
  if(ty<0.5){ sz=vec2(0.40); q=g/sz; q.x+=0.5*mod(floor(q.y),2.0); i=floor(q); f=fract(q); }
  else if(ty<1.5){ q=g*10.0; vec2 c=floor(q); f=q-c; float t=mod(c.x-c.y,4.0); i=c; sz=vec2(0.1); vec2 b=t<1.5?vec2(2.0,1.0):vec2(1.0,2.0); if(t>0.5&&t<1.5){ i.x-=1.0; f.x+=1.0; } else if(t>1.5&&t<2.5){ i.y-=1.0; f.y+=1.0; } f/=b; sz*=b; }
  else if(ty<2.5){ sz=vec2(0.20); q=g/sz; i=floor(q); f=fract(q); }
  else if(ty<3.5){ sz=vec2(0.60,0.30); q=g/sz; q.x+=0.37*floor(q.y); i=floor(q); f=fract(q); }
  else { sz=vec2(0.105); q=g/sz; q.x+=0.5*mod(floor(q.y),2.0)+0.22*(vn(g*1.3)-0.5); i=floor(q); f=fract(q); }
  vec2 m=(0.5-abs(f-0.5))*sz; return vec4(seam(ty>3.5?min(m.x,m.y)*0.8+0.2*length(m)-0.003:min(m.x,m.y),ty>3.5?0.007:0.0032,e),h1(i+0.37),f-0.5); }
// a shopping centre by its own lamps: small spots in rows along the galleries, bright shops each in their own colour, the day (or none) down the wells
float spots(vec2 p,float h){ float dx=min(min(abs(p.x-11.5),abs(p.x-32.5)),1.0e3); float dy=(fract((p.y-5.0)/3.2+0.5)-0.5)*3.2; float R=0.20+0.42*h; float a=smoothstep(R,R*0.15,length(vec2(dx,dy)))*step(3.5,p.y)*step(p.y,48.0);
  float mx=min(abs(p.x-18.0),min(abs(p.x-22.0),abs(p.x-26.0))); float my=min(min(abs(p.y-5.0),abs(p.y-12.0)),min(abs(p.y-29.0),abs(p.y-46.0))); return a+smoothstep(R,R*0.15,length(vec2(mx,my))); }
// the colours of things for sale: mostly muted, some pale, some dark, a few strong
vec3 pal(float r){ vec3 k=clamp(abs(fract(r+vec3(0.0,0.667,0.333))*6.0-3.0)-1.0,0.0,1.0); return mix(vec3(1.0),k,0.22+0.48*fract(r*7.3))*(0.28+0.58*fract(r*13.7)); }
// a shop wall covered in brick, boards, tiles, striped paper, boards to the hip, bare plaster
vec3 clad(vec2 s,float f,vec3 w){ if(f<0.5) return w; if(f<1.5){ vec2 q=s/vec2(0.24,0.08); q.x+=0.5*mod(floor(q.y),2.0); vec2 e=fract(q); return (e.x<0.05||e.y<0.13)?w*1.35+0.06:w*(0.78+0.40*h1(floor(q))); } if(f<2.5){ float b=fract(s.x/0.16); return w*(0.78+0.3*h1(vec2(floor(s.x/0.16),3.0)))*(b<0.05?0.5:1.0); }
  if(f<3.5){ vec2 q=fract(s/vec2(0.15,0.15)); return s.y<1.5?((q.x<0.05||q.y<0.05)?vec3(0.70):mix(vec3(0.93),w,0.55)*(0.94+0.1*h1(floor(s/0.15)))):w; } if(f<4.5) return mix(w,vec3(1.0),0.30*step(0.5,fract(s.x*3.2))); if(f<5.5) return s.y<1.05?vec3(0.36,0.23,0.14)*(fract(s.x*2.6)<0.06||s.y>1.0?0.6:1.0)+0.02:w; return w*(0.84+0.28*vn(s*2.3)); }
// what hangs on the wall of a room seen through its window: nothing, a mirror, a clock, or one to four framed pictures; no two rooms alike
vec3 hang(vec2 a,vec2 id,vec3 wall){ float n=floor(h1(id+53.0)*10.0); if(n<1.0) return wall; vec2 p=a-vec2(1.0+0.95*h1(id+43.0),1.78+0.14*h1(id+57.0)); if(abs(p.x)>0.75||abs(p.y)>0.48) return wall;
  float fr=h1(id+59.0); vec3 rim=fr<0.3?vec3(0.07):fr<0.55?vec3(0.34,0.21,0.11):fr<0.75?vec3(0.72,0.55,0.26):vec3(0.92); vec2 b=vec2(0.36,0.26); vec2 cell=vec2(0.0);
  if(n<3.0){ float l=length(p); float R=n<2.0?0.30:0.17; if(l>R) return wall; if(l>R*0.88) return rim; if(n<2.0) return vec3(0.58,0.67,0.72)+0.22*smoothstep(0.02,0.0,abs(p.x-p.y*0.6)-0.04); return p.y>-0.01&&p.y<R*0.7&&abs(p.x)<0.012||p.x>-0.01&&p.x<R*0.5&&abs(p.y)<0.012?vec3(0.08):vec3(0.94); }
  if(n<4.0){ cell.x=clamp(floor(p.x/0.45+0.5),-1.0,1.0); p.x-=cell.x*0.45; b=vec2(0.18,0.25); }
  else if(n<5.0){ cell=step(vec2(0.0),p); p-=(cell-0.5)*vec2(0.50,0.44); b=vec2(0.22,0.18); }
  else if(n<6.0) b=vec2(0.24,0.42);
  else if(n<7.0){ cell.x=step(0.14,p.x); p.x-=mix(-0.20,0.42,cell.x); b=mix(vec2(0.29,0.36),vec2(0.20,0.17),cell.x); }
  else if(n<8.0) b=vec2(0.62,0.25);
  else b=vec2(0.22+0.22*h1(id+67.0),0.18+0.18*h1(id+69.0));
  vec2 q=b-abs(p); float e=min(q.x,q.y); if(e<0.0) return wall; if(e<0.018+0.022*h1(id+73.0)) return rim; if(h1(id+79.0)<0.4&&e<0.075) return vec3(0.93,0.92,0.88);
  vec2 s=id+cell*7.3; vec2 v=p/b; float k=floor(h1(s+61.0)*7.0); vec3 A=pal(h1(s+71.0)); vec3 B=pal(h1(s+83.0)); float o=h1(s+89.0);
  if(k<1.0){ float hill=0.25*sin(v.x*2.6+o*6.0)-0.1; float low=0.16*sin(v.x*4.1+o*9.0)-0.5; return v.y<low?A*0.55:v.y<hill?mix(A,vec3(0.40,0.50,0.52),0.5):mix(vec3(0.90,0.80,0.64),vec3(0.46,0.66,0.84),v.y*0.6+0.4); }
  if(k<2.0){ float sun=length(p-vec2((o-0.5)*b.x,b.y*0.18)); return v.y<-0.15?vec3(0.10,0.30,0.44)*(0.8+0.4*step(0.6,fract(v.y*7.0+v.x))):sun<b.y*0.26?vec3(1.0,0.82,0.42):mix(vec3(0.94,0.56,0.34),vec3(0.36,0.38,0.60),v.y); }
  if(k<3.0){ float w=fract((v.x+v.y*(o*2.0-1.0))*(1.5+3.0*o)); return w<0.33?A:w<0.66?B:vec3(0.90,0.87,0.80); }
  if(k<4.0){ float c1=length(v-vec2(o-0.5,0.2)); float c2=length(v+vec2(o*0.6,0.3)); return c1<0.42?A:c2<0.50?B:vec3(0.92,0.89,0.82); }
  if(k<5.0){ float hd=length((v-vec2(0.0,0.22))*vec2(1.5,1.1)); return hd<0.42?(v.y>0.42?vec3(0.14,0.09,0.06):vec3(0.80,0.60,0.46)):v.y<-0.28-0.5*v.x*v.x?A*0.7:B*0.45; }
  if(k<6.0){ vec2 f=v-vec2(0.0,0.25); float an=atan(f.y,f.x); float pt=0.34+0.14*cos(an*(5.0+floor(o*4.0))); float l=length(f); return l<0.12?vec3(0.94,0.74,0.24):l<pt?A:abs(v.x)<0.05&&v.y<0.0?vec3(0.22,0.42,0.20):vec3(0.90,0.90,0.84); }
  vec2 g=floor((v+1.0)*vec2(1.5,1.0+floor(o*2.0))); float h=h1(s+g*3.7); vec2 fg=fract((v+1.0)*vec2(1.5,1.0+floor(o*2.0))); return min(fg.x,fg.y)<0.06?vec3(0.08):h<0.4?vec3(0.92,0.91,0.86):pal(h); }
// a shop's wall, s in metres along and up, by the trade ty: 0 market, 1 bakery, 2 clothes, 3 books, 4 chemist, 5 electrics, 6 flowers, 7 food
vec3 stock(vec2 s,float ty,float seed,vec3 wall){
  if(s.y<0.12) return wall*0.45;
  // a workroom: pictures on the wall, a rail of light over them, a low cupboard with a few bottles along it
  if(ty>7.5){ vec2 g=vec2(floor(s.x/2.7),seed); vec3 w=hang(vec2(s.x-g.x*2.7+0.12,s.y),g+vec2(0.37,1.71),wall*(0.96+0.04*step(0.02,fract(s.x/1.35)))); if(s.y>2.52&&s.y<2.56) return vec3(1.25,1.12,0.90); if(s.y<0.86&&h1(g+9.0)<0.62){ float f=fract(s.x/0.675); vec3 wd=h1(vec2(seed,41.0))<0.5?vec3(0.42,0.28,0.17):h1(vec2(seed,41.0))<0.75?vec3(0.14,0.14,0.15):vec3(0.86,0.85,0.82); return s.y>0.82?wd*1.4:wd*(f<0.03||s.y<0.18?0.45:abs(f-0.5)<0.09&&abs(s.y-0.72)<0.012?1.9:0.92+0.12*vn(s*vec2(3.0,20.0))); } if(s.y<1.10&&h1(g+9.0)<0.62){ float i=floor(s.x/0.13); float f=abs(fract(s.x/0.13)-0.5); float h=h1(vec2(i,seed)); if(h>0.55&&f<0.24&&s.y<0.86+0.24*h*(f<0.10?1.0:0.72)) return mix(vec3(0.10),pal(h1(vec2(i,seed+4.0))),0.75); } return w; }
  if(s.y>2.36){ if(ty>3.5&&ty<4.5){ vec2 q=vec2(fract(s.x/2.1)*2.1-1.05,s.y-2.66); if(max(abs(q.x),abs(q.y))<0.22&&min(abs(q.x),abs(q.y))<0.07) return vec3(0.10,0.72,0.30); } return wall*(0.9+0.1*step(0.04,fract(s.y*2.0))); }
  if(ty>1.5&&ty<2.5){ float i=floor(s.x/0.12); float f=fract(s.x/0.12); if(s.y>1.93&&s.y<1.97) return vec3(0.75,0.76,0.78); if(s.y<1.93&&s.y>1.93-0.62-0.5*h1(vec2(i,seed))&&f<0.92) return pal(h1(vec2(floor(i/3.0),seed+2.0)))*(0.62+0.38*sin(f*3.14159)); if(s.y<0.5&&fract(s.x*2.4)<0.7&&s.y<0.26+0.1*h1(vec2(floor(s.x*2.4),seed))) return vec3(0.22,0.16,0.12); return wall; }
  if(ty>6.5){ if(s.y<1.05) return (h1(vec2(vC.r*97.0+vC.b*31.0,31.0))<0.35?vec3(0.52,0.33,0.19):h1(vec2(vC.r*97.0+vC.b*31.0,31.0))<0.55?vec3(0.88,0.87,0.84):h1(vec2(vC.r*97.0+vC.b*31.0,31.0))<0.75?vec3(0.13,0.20,0.17):pal(h1(vec2(vC.r*97.0+vC.b*31.0,32.0))))*(0.80+0.20*step(0.05,fract(s.x*5.0)))*(s.y>0.98?1.35:1.0); vec2 b=vec2(fract(s.x*0.62),s.y); if(h1(vec2(vC.r*97.0+vC.b*31.0,33.0))>0.45&&b.y>1.66&&b.y<2.32&&b.x>0.04&&b.x<0.96){ if(b.y<1.70||b.y>2.28||b.x<0.065||b.x>0.935) return vec3(0.30,0.20,0.12); vec3 bd=h1(vec2(seed,34.0))<0.5?vec3(0.10,0.12,0.11):vec3(0.24,0.09,0.07); if(b.y>2.17) return b.y>2.19&&b.y<2.25&&b.x>0.30&&b.x<0.70&&fract(b.x*22.0)<0.72?vec3(0.98,0.80,0.42):bd; if(b.x>0.66){ vec2 c=vec2((b.x-0.80)/0.62,mod(b.y-1.70,0.235)-0.117); float r=length(c); float w=h1(vec2(floor((b.y-1.70)/0.235),seed+floor(s.x*0.62))); return r<0.060?mix(vec3(0.75,0.40,0.16),vec3(0.50,0.60,0.24),step(0.55,vn(c*70.0+w*20.0)))*1.1:r<0.092?vec3(0.92):bd; } float rw=floor(b.y*21.0); float ln=step(0.30,fract(b.y*21.0))*step(fract(b.y*21.0),0.66)*step(0.30,fract(b.x*46.0+rw*0.3)); float wl=0.36+0.16*h1(vec2(rw,seed)); return b.x>0.10&&b.x<wl||b.x>0.56&&b.x<0.62?mix(bd,vec3(0.90,0.86,0.74),ln):bd; } if(s.y>1.22&&s.y<1.25) return vec3(0.28,0.18,0.10); if(s.y>=1.25&&s.y<1.45){ float f=fract(s.x*6.0)-0.5; if(abs(f)<0.28) return mix(vec3(0.95),pal(h1(vec2(floor(s.x*6.0),seed))),step(0.6,h1(vec2(floor(s.x*6.0),seed+1.0)))); } return wall; }
  float rh=ty>4.5&&ty<5.5?0.62:0.42; float row=floor(s.y/rh); float y=s.y-row*rh; if(y<0.045) return ty>3.5&&ty<4.5?vec3(0.86,0.88,0.90):vec3(0.34,0.23,0.14);
  float wd=ty<0.5?0.11:ty<1.5?0.27:ty<3.5?0.05:ty<4.5?0.13:ty<5.5?0.70:0.22; float u=s.x/wd+row*0.37; float i=floor(u); float f=fract(u)-0.5; float r=h1(vec2(i,row+seed)); vec3 back=wall*0.50;
  if(ty>0.5&&ty<1.5){ vec2 q=vec2(f*2.3,(y-0.14)/0.085); float l=length(q); return l<1.0?vec3(0.80,0.52,0.22)*(0.75+0.45*r)*(1.1-0.4*l*l+0.25*step(0.6,fract((f+y)*14.0))):back*1.3; }
  if(ty>5.5){ if(y<0.17&&abs(f)<0.26) return vec3(0.55,0.35,0.24); vec2 c=floor(s*26.0); float q=h1(c+seed); if(y<0.40&&abs(f)<0.44&&q>0.35) return q>0.68?pal(r):vec3(0.16,0.36,0.14); return back; }
  if(ty>4.5){ if(abs(f)<0.44&&y>0.08&&y<0.54) return abs(f)<0.40&&y>0.11&&y<0.51?mix(pal(r),vec3(0.75,0.88,1.0),y*1.4)*(0.7+0.5*vn(s*9.0+r*20.0)):vec3(0.04); return wall*0.75; }
  float hh=ty>2.5&&ty<3.5?0.24+0.12*r:0.15+0.19*r; if(abs(f)>(ty>2.5&&ty<3.5?0.46:0.40)||y>0.045+hh) return back*(0.8+0.4*y/rh);
  vec3 col=pal(h1(vec2(i*3.0,row+seed+5.0))); if(ty>2.5&&ty<3.5) col=mix(mix(col,vec3(dot(col,vec3(0.33))),0.45),vec3(0.36,0.24,0.17),0.35*r); if(ty>3.5) col=mix(vec3(0.93),col,step(0.7,r)*0.8); float lab=step(abs(y-0.045-hh*0.45),hh*0.2); return mix(col,vec3(0.95,0.92,0.84),lab*(ty>2.5&&ty<3.5?0.3:0.65))*(0.78+0.3*(0.5-abs(f)));
}
// a box and a rounded body met by the eye's line from o along r (i = 1/r): how far, and which way its face looks
void bx(vec3 o,vec3 i,vec3 a,vec3 b,vec3 q,inout float t,inout vec3 n,inout vec3 c){ vec3 u=(a-o)*i; vec3 v=(b-o)*i; vec3 lo=min(u,v); vec3 hi=max(u,v); float e=max(lo.x,max(lo.y,lo.z)); float f=min(hi.x,min(hi.y,hi.z)); if(e<f&&e>0.0&&e<t){ t=e; n=step(vec3(e-0.0001),lo)*-sign(i); c=q; } }
void el(vec3 o,vec3 r,vec3 m,vec3 s,vec3 q,inout float t,inout vec3 n,inout vec3 c){ vec3 p=(o-m)/s; vec3 d=r/s; float a=dot(d,d); float b=dot(p,d); float h=b*b-a*(dot(p,p)-1.0); if(h>0.0){ float e=(-b-sqrt(h))/a; if(e>0.0&&e<t){ t=e; n=normalize((p+d*e)/s); c=q; } } }
vec3 tone1(float r){ return r<0.34?vec3(1.0,0.84,0.62):r<0.68?vec3(1.0,0.95,0.88):vec3(0.86,0.94,1.06); }
float shopAt(vec2 p,float st,out vec3 t,out float d){ float u; float i; if(p.y>48.0){ d=p.y-48.0; u=(p.x-8.0)/9.33; i=20.0+floor(u); } else { d=max(8.0-p.x,p.x-36.0); u=(p.y-9.0)/9.5; i=floor(u)+(p.x<22.0?0.0:10.0); } float r=h1(vec2(i+0.5,st*7.0+3.5)); t=tone1(fract(r*13.0)); return r<0.09?0.05:(0.62+0.55*fract(r*7.0)); }
// where they dance every lamp has a colour of its own, and it wanders
vec3 party(vec4 w){ return uCosy<1.8?vec3(1.0):0.45+0.75*cos(6.283*(vec3(0.0,0.33,0.67)+fract(w.x*0.37+w.y*0.21)+uTime*0.06)); }
// a room's light: the sky in at each window, wider and weaker farther from it, and the lamps, warm at night and all but lost by day
// a great house whose lamps hang in rows: the four nearest of them, and what floor and walls throw back
vec3 rows(vec3 P,vec3 N){ vec2 b=(P.xy-uRows.yz)/uRows.x; vec2 ib=floor(b); float e=0.0; for(int i=0;i<4;i++){ float fi=float(i); vec2 o=vec2(mod(fi,2.0),floor(fi*0.5+0.01)); vec3 L=vec3((ib+o-b)*uRows.x,max(uRows.w-P.z,0.12)); float q=dot(L,L)+0.45; float r=inversesqrt(q); e+=max(0.0,dot(N,L)*r)*L.z*r/q; }
  float up=N.z>0.5?0.56:N.z<-0.5?0.90:0.62+0.05*N.x+0.03*N.y; float lz=clamp(P.z,0.0,2.4); if(abs(N.z)<0.5) up*=0.72+0.28*smoothstep(0.0,0.9,lz); return (up*0.92*(1.0-0.22*uWet)*mix(vec3(1.0),uRowsC.rgb,0.55)+min(e,0.42)*3.1*uRowsC.rgb); }
vec3 cosy(vec3 P,vec3 N){ float e=0.0; for(int i=0;i<8;i++){ if(float(i)>=uPanes) break; vec4 w=uPane[i]; float m=(w.z+w.w)*0.5; vec3 C=w.x>0.5?vec3(m,w.y,0.0):vec3(w.y,m,0.0); C.z=(uPaneZ[i].x+uPaneZ[i].y)*0.5; vec3 o=w.y<0.5?vec3(1.0-w.x,w.x,0.0):vec3(w.x-1.0,-w.x,0.0); vec3 v=C-P; float d2=dot(v,v)+0.30; float r=inversesqrt(d2); e+=(w.w-w.z)*(uPaneZ[i].y-uPaneZ[i].x)*max(0.0,dot(N,v)*r*0.72+0.28)*max(0.0,-dot(v,o)*r*0.9+0.10)/d2; }
  vec3 s=vec3(0.90,0.97,1.08)*(1.0-uWet)*(e/(1.0+0.42*e))*0.95; vec3 g=vec3(0.0); for(int i=0;i<8;i++){ if(float(i)>=uLamps) break; vec4 w=uLamp[i]; vec3 v=w.xyz-P; float d2=dot(v,v); g+=party(w)*w.w*max(0.0,dot(N,v)*inversesqrt(d2+0.02)*0.68+0.32)/(0.75+0.42*d2); } g=g/(1.0+0.30*g);
  return s*0.88+vec3(1.24,0.93,0.62)*g*mix(0.80,1.08,uWet); }
/** Windows on a waxed floor, blurred the more the farther they are. */
float sheen(vec3 p,vec3 r){ float s=0.0; for(int i=0;i<8;i++){ if(float(i)>=uPanes) break; vec4 w=uPane[i]; float t=w.x>0.5?(w.y-p.y)/r.y:(w.y-p.x)/r.x; if(t<0.02||t>24.0) continue; vec3 q=p+r*t; float a=w.x>0.5?q.x:q.y; float e=0.05+t*0.10; s=max(s,smoothstep(w.z-e,w.z+e,a)*smoothstep(w.w+e,w.w-e,a)*smoothstep(uPaneZ[i].x-e*2.0,uPaneZ[i].x+e*2.0,q.z)*smoothstep(uPaneZ[i].y+e*2.0,uPaneZ[i].y-e*2.0,q.z)); } return s; }
/** The lamps themselves in the floor, blurred. */
float glint(vec3 p,vec3 r){ float s=0.0; if(r.z<0.05) return 0.0; for(int i=0;i<8;i++){ if(float(i)>=uLamps) break; vec4 w=uLamp[i]; float t=(w.z-p.z)/r.z; vec2 q=p.xy+r.xy*t-w.xy; float e=0.16+t*0.075; s+=w.w*exp(-dot(q,q)/(e*e)); } return min(s,1.4); }
// light on its way through a room's air: a warm cone under each lamp, and the sun in at the windows
vec3 haze(vec3 rd,float d){ vec3 g=vec3(0.0); for(int i=0;i<8;i++){ if(float(i)>=uLamps) break; vec4 w=uLamp[i]; vec3 q=uEye-w.xyz; float b=dot(rd,q); float h=sqrt(max(dot(q,q)-b*b,0.03)); float a=(atan((d+b)/h)-atan(b/h))/h; float t=clamp(-b,0.0,d); vec3 o=q+rd*t; float cs=-o.z/max(length(o),0.05); g+=party(w)*w.w*a*(0.10+0.90*smoothstep(0.55,0.93,cs))*(o.z>0.25?0.3:1.0); }
  vec3 s=vec3(1.0,0.76,0.46)*g/(1.0+0.10*g)*mix(0.075,0.105,uWet); if(uSunC.r>0.05&&uRay.z>0.03){ float e=0.0; float j=fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584)))); float D=min(d,14.0); for(int i=0;i<5;i++) e+=beam(uEye+rd*D*(float(i)+j)/5.0); s+=uSunC*vec3(1.0,0.84,0.58)*e*0.2*(1.0-exp(-D*0.2))*0.62; } return s; }
vec3 mall(vec3 P,vec3 N,float day,float st){ float lz=mod(P.z+0.004,uStorey); float h=4.62-lz; vec3 t; float d; float s=shopAt(P.xy,st,t,d); vec3 o=vec3(0.350,0.335,0.318)*(N.z<-0.5?1.25:1.0);
  bool in0=d>0.0&&P.y>9.0; float face=N.z>0.5?1.0:N.z<-0.5?0.62:0.58;
  if(in0){ float bars=0.72+0.28*cos((d-1.2)*3.307); o+=t*s*(0.98*face*mix(bars,1.0,clamp(1.0-h*0.3,0.0,1.0))+0.10)*(1.0-0.030*d); o*=0.55+0.45*smoothstep(0.0,0.7,lz); }
  else { float sp=spots(P.xy,max(h,0.05)); if(N.z>0.5) o+=vec3(1.0,0.87,0.68)*sp*1.15; else if(N.z>-0.5) o+=vec3(1.0,0.87,0.68)*(0.10+0.42*sp); o+=t*s*0.55*exp(-max(0.0,-d)*0.62)*(N.z>0.5?1.0:0.5)*step(8.0,P.y)*exp(-lz*0.22);
    float w=smoothstep(4.0,0.0,max(abs(P.x-22.0)-7.0,min(abs(P.y-21.5)-5.5,abs(P.y-37.0)-6.0))); o+=mix(vec3(0.05,0.06,0.09),vec3(0.42,0.46,0.52),day)*w*(N.z<-0.5?0.25:0.55+0.45*max(N.z,0.0)); o+=vec3(0.20,0.19,0.17)*smoothstep(9.0,0.0,P.y)*day; }
  return o; }
// tartan: broad bands both ways, darker where they cross, with a thin bright line
vec3 tartan(vec3 c,vec2 g){ vec2 f=fract(g); vec2 b=smoothstep(0.0,0.03,f)*(1.0-smoothstep(0.42,0.45,f)); vec2 l=smoothstep(0.70,0.715,f)*(1.0-smoothstep(0.745,0.76,f)); vec2 t=smoothstep(0.18,0.19,f)*(1.0-smoothstep(0.25,0.26,f)); c*=1.0-0.42*b.x; c*=1.0-0.42*b.y; float br=dot(c,vec3(0.33)); vec3 li=br>0.35?vec3(0.10,0.12,0.20):vec3(0.86,0.70,0.36); c=mix(c,li,0.55*max(l.x,l.y)); return c*(1.0+0.35*(t.x+t.y)); }
void main(){
  float k=floor(vT.z+0.5); if(k==127.0) k=122.0; vec3 c=vC.rgb; vec3 V=uEye-vP; float d=length(V); V/=d; vec3 N=normalize(vN); if(dot(N,V)<0.0) N=-N;
  // looked at from above: a room without its lid and the walls before one; in the street what stands between the eye and the player opens round them
  if(uRoof>0.0&&(vP.z>uRoof||abs(vN.z)<0.3&&vP.z>0.12&&dot(vN,uEye-vP)<0.0&&k<129.5)) discard;
  if(uPeek.w>0.0&&d<uPeek.w&&vP.z>uPeekZ&&distance(gl_FragCoord.xy,uPeek.xy)<uPeek.z*(0.86+0.14*fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584)))))) discard;
  // what is far off comes and goes point by point, where it stands (with the two turned round it is the far one of a pair, which holds the points the near one leaves)
  if(uFade.x!=uFade.y){ float th=0.004+0.992*fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584)))); if(uFade.x>uFade.y) th=1.0-th; if(clamp((uFade.y-distance(vP.xy,uEye.xy))/(uFade.y-uFade.x),0.0,1.0)<th) discard; }
  float glow=0.0; float rec=1.0; float gloss=0.0; float shine=0.0; float flat1=step(0.7,N.z); float fine=clamp(1.0-d/45.0,0.0,1.0); vec2 g=vP.xy; vec3 rfl=vec3(0.0); float rfa=0.0; float dull=0.0; float px=d*0.0011/max(abs(V.z),0.06); vec3 bumpN=N; float bumped=0.0; vec3 pc; vec3 pn; vec2 dots=vec2(px); // dots: how much of the pattern one dot of the picture covers
#ifdef GL_OES_standard_derivatives
  gPx=dFdx(vP); gPy=dFdy(vP); gTx=dFdx(vT.xy); gTy=dFdy(vT.xy); dots=abs(gTx)+abs(gTy);
#endif
  float dgl=0.0; float dex=30.0; float dfz=0.0; float dmt=0.0; float dsk=0.0;
  if(k>129.5){ float close=clamp(1.0-d/7.0,0.0,1.0); float nv=max(0.0,dot(N,V));
    if(k==130.0||k==136.0){ vec3 s=dskin(texture2D(uDoll,vT.xy,-0.6).rgb,uMk[0].rgb); dsk=1.0; dgl=0.16; dex=22.0; vec2 uv=k==136.0?vec2(vT.x+0.12695,1.0-(vT.y+0.17090)):vec2(vT.x*2.0,1.0-vT.y*2.0);
      if(k==136.0){ vec2 q=(uv-vec2(0.690115,0.34793))/vec2(0.3034,0.270475); if(q.x>0.0&&q.x<1.0&&q.y>0.0&&q.y<1.0){ vec2 o=(vec2(q.x*512.0,1030.0+(1.0-q.y)*700.0))/2048.0; vec3 a=texture2D(uDoll,o,-0.8).rgb; vec3 b=texture2D(uDoll,o+vec2(0.251953,0.0),-0.8).rgb;
          if(uMk[6].a>0.0){ vec2 f=floor(uv*620.0); float fk=step(0.965,h1(f+0.5))*smoothstep(0.5,0.1,length(fract(uv*620.0)-0.5))*smoothstep(0.25,0.7,b.b+0.12*step(0.1,b.b)); s*=1.0-fk*uMk[6].a*vec3(0.25,0.42,0.5); }
          s=mix(s,lin(uMk[3].rgb)*(0.4+0.6*s),b.b*uMk[3].a); s=mix(s,lin(uMk[2].rgb),smoothstep(0.03,1.0,a.b)*uMk[2].a); float lu=dot(s,vec3(0.4,0.4,0.2))/max(dot(lin(uMk[0].rgb),vec3(0.4,0.4,0.2)),0.02); float li9=smoothstep(0.10,0.9,a.r); s=mix(s,lin(uMk[1].rgb)*(0.55+0.45*min(lu,1.6)),li9*uMk[1].a); s=mix(s,lin(uMk[4].rgb),smoothstep(0.08,0.62,b.r)*uMk[4].a); s=mix(s,vec3(0.006,0.004,0.006),clamp(a.g*1.15-0.05,0.0,1.0)*uMk[0].a); if(mod(uMk[5].a,2.0)>0.5) s=mix(s,vec3(0.006),smoothstep(0.15,0.8,b.g)); dgl=mix(0.16,0.16+uMk[8].a*0.9,li9*step(0.01,uMk[1].a)); dex=mix(22.0,60.0,li9); }
      } else if(uMk[5].a>1.5){ vec2 q=(uv-vec2(0.575287,0.759923))/vec2(0.07364,0.092304); if(q.x>0.0&&q.x<1.0&&q.y>0.0&&q.y<1.0) s=mix(s,vec3(0.03,0.03,0.04),texture2D(uDoll,vec2(1792.0+q.x*256.0,(1.0-q.y)*256.0)/2048.0).r*0.85); }
      s*=0.95+0.10*nz(uv*9.0).r; s*=mix(vec3(1.0,0.86,0.80),vec3(1.0),vC.r)*vC.r; c=pow(max(s,vec3(0.0)),vec3(0.4545)); }
    else if(k==132.0){ float g=0.62; if(vC.a<0.5){ g=texture2D(uDoll,vT.xy,-0.3).r; if(g<0.13) discard; g=clamp(0.40+g*0.75,0.55,1.0); } else g=0.52+0.30*dt(vec2(vP.x*9.0+vP.y*9.0,vP.z*0.6)).r; float lk=nz(vec2(vP.x*3.1+vP.y*2.3,vP.z*0.35)).r; c*=(0.62+0.34*g*g)*(0.86+0.24*lk); c=mix(c,c*vec3(1.0,0.90,0.78),0.55*(1.0-g)); vec3 t=normalize(vec3(0.0,0.0,-1.0)+N*N.z+vec3(0.02)); vec3 hh=normalize(uSun+V); float th=dot(t,hh)+(g-0.6)*0.25; float a1=pow(max(0.0,1.0-th*th),70.0); float th2=dot(t,normalize(V+vec3(0.0,0.0,0.9)))+(g-0.6)*0.3; dmt=pow(max(0.0,1.0-th2*th2),34.0)*0.16+a1*0.22; dfz=0.10; }
    else if(k==134.0){ dgl=1.0; dex=70.0; }
    else if(k==137.0){ float r=length(vT.xy); float an=atan(vT.y,vT.x); vec3 ir=uMk[5].rgb; vec3 w=mix(vec3(0.90,0.875,0.87),vec3(0.78,0.52,0.50),smoothstep(0.62,1.0,r)); float fb=0.72+0.55*vn(vec2(an*17.0,r*6.0)); vec3 i9=ir*fb*mix(0.62,1.18,smoothstep(0.18,0.46,r)); i9*=1.0-0.72*smoothstep(0.44,0.53,r); c=mix(i9,w,smoothstep(0.50,0.55,r)); c=mix(vec3(0.015),c,smoothstep(0.17,0.20,r)); c*=mix(1.0,0.55,smoothstep(0.05,0.55,vT.y))*mix(1.0,0.68,smoothstep(0.55,0.95,abs(vT.x))); vec2 hl=vT.xy-vec2(-0.16,0.22); c=mix(c,vec3(1.0),smoothstep(0.012,0.004,dot(hl,hl))*0.85); dgl=1.4; dex=160.0; }
    else if(k==133.0){ // lace, net or a thin stocking, and the skin under it
      vec3 s=pow(lin(uMk[0].rgb)*0.60,vec3(0.4545)); float a; if(vC.a<0.5) a=smoothstep(0.10,0.55,dtex(vec2(1792.0,270.0),vT.xy*vec2(0.26,0.23)).r); if(vC.a<0.5) a=mix(a,0.55,smoothstep(1.6,4.6,d)); else if(vC.a<1.5){ vec2 q=vT.xy*vec2(2.0,4.0)*1.25; vec2 e=abs(fract(vec2(q.x+q.y,q.x-q.y))-0.5); float ln=0.5-max(e.x,e.y); a=mix(smoothstep(0.11,0.05,ln),0.42,smoothstep(1.0,3.6,d)); } else a=0.58+0.40*(1.0-nv); c=mix(s,c,clamp(a,0.0,1.0)); dsk=0.5*(1.0-a); dgl=0.06; }
    else { float sl=floor(vC.a/70.0+0.001); float r=vC.a-sl*70.0; float pt=floor(r/10.0+0.001); float f=floor(r-pt*10.0+0.5); vec2 p=vT.xy; vec3 c2=sl<0.5?uMk[6].rgb:sl<1.5?uMk[7].rgb:uMk[8].rgb;
      if(pt>0.5){ if(pt<1.5) c=fract(p.y*2.2)<0.5?c:c2; else if(pt<2.5){ vec2 q=fract(p*vec2(0.25,0.42)*1.6); vec2 b=smoothstep(0.30,0.32,q)*(1.0-smoothstep(0.66,0.68,q)); c=mix(c,c2,0.45*b.x); c=mix(c,c2,0.45*b.y); vec2 l=step(abs(q-0.13),vec2(0.018))+step(abs(q-0.84),vec2(0.018)); c=mix(c,vec3(0.95),0.30*l.x); c=mix(c,vec3(0.95),0.30*l.y); vec2 y9=step(abs(q-0.94),vec2(0.012)); c=mix(c,vec3(0.91,0.75,0.29),0.6*max(y9.x,y9.y)); }
        else if(pt<3.5){ vec3 w=dtex(vec2(1792.0,810.0),p*vec2(0.16,0.27)); float yl=min(w.r,w.b); c=mix(c,vec3(0.36,0.50,0.32),w.g); c=mix(c,c2,max(0.0,w.r-yl)); c=mix(c,vec3(1.0),max(0.0,w.b-yl)); c=mix(c,vec3(0.94,0.76,0.29),yl); }
        else if(pt<4.5) c=mix(c,c2,dtex(vec2(1792.0,540.0),p*vec2(0.5,0.9)).r); else if(pt<5.5){ vec3 w=dtex(vec2(1792.0,1080.0),p*vec2(0.125,0.25)); c=mix(c,c2,w.r); c=mix(c,vec3(0.114),w.g); c=mix(c,vec3(0.55,0.54,0.50),w.b); } else { c=mix(vec3(dot(c,vec3(0.3,0.55,0.15))),c,0.62); c*=0.86+0.30*nz(vec2(p.x*2.1,p.y*0.35)).r; } }
      float h=0.0; 
#ifdef GL_OES_standard_derivatives
      if(close>0.0){ vec2 fw=max(abs(dFdx(p)),abs(dFdy(p))); h=dfab(f,p); close*=1.0-smoothstep(0.004,f<1.5||f>3.5&&f<4.5||f>7.5?0.016:0.07,fw.x+fw.y); }
#endif
      // how soft it falls: long folds and small creases, a coarser look of its threads that is still seen from a few steps off, and what wear and washing leave
      float ff=f<0.5?1.0:f<1.5?0.8:f<2.5?0.55:f<3.5?0.35:f<4.5?0.85:f<5.5?0.65:f<6.5?0.35:f<7.5?1.1:f<8.5?0.45:0.0; float mid=clamp(1.3-d/11.0,0.0,1.0); vec4 n1=nz(p*vec2(0.21,0.075)+f*0.37); vec4 n2=nz(p*vec2(0.62,0.33)+0.21); float fold=(n1.r*0.62+n2.g*0.38)*ff; float th=0.0;
      if(f<0.5) th=(dt(p*2.6).r-0.5)*0.9+(n2.b-0.5)*0.5; else if(f<1.5) th=0.55*sin((p.x+p.y)*52.0)*(0.6+0.8*n2.a)+(dt(p*2.2).g-0.5)*0.5; else if(f>3.5&&f<4.5){ th=0.70*sin((p.x+2.0*p.y)*46.0)*(0.5+n2.a)+(dt(vec2(p.x*3.4,p.y*0.8)).r-0.5)*1.1; c=mix(c,mix(c,vec3(0.60,0.66,0.74),0.50),0.55*smoothstep(0.42,0.78,nz(p*vec2(0.27,0.15)+0.13).g)); } else if(f>4.5&&f<6.5) th=(dt(p*0.9).b-0.5)*(f<5.5?1.1:0.3); else if(f>7.5&&f<8.5) th=0.40*sin(p.x*60.0)*sin(p.y*60.0); else if(f>1.5&&f<3.5) th=(dt(p*2.0).r-0.5)*0.6;
      c*=1.0+mid*0.17*th+0.30*(fold-0.5*ff);

#ifdef GL_OES_standard_derivatives
      if(h!=0.0){ float hs=h*0.0016*close; vec3 r1=cross(gPy,N); vec3 r2=cross(N,gPx); float dd=dot(gPx,r1); N=normalize(abs(dd)*N-sign(dd)*(dFdx(hs)*r1+dFdy(hs)*r2)); if(dot(N,V)<0.0) N=normalize(N-V*dot(N,V)*1.02); }
#endif
#ifdef GL_OES_standard_derivatives
      if(ff>0.0&&mid>0.0){ float hs=(fold*0.0115+th*0.00035)*mid; vec3 r1=cross(gPy,N); vec3 r2=cross(N,gPx); float dd=dot(gPx,r1); if(abs(dd)>1e-12){ vec3 g9=sign(dd)*(dFdx(hs)*r1+dFdy(hs)*r2)/abs(dd); float gl9=length(g9); N=normalize(N-g9*min(1.0,0.5/max(gl9,0.0001))); } }
#endif
      c*=0.90+0.20*min(h*1.3,0.8)*close+0.10*(1.0-close); if(f<0.5){ dfz=0.45; dgl=0.02; } else if(f<1.5){ dfz=0.45; dgl=0.05; } else if(f<2.5){ dfz=0.5; } else if(f<3.5){ dfz=0.3; dgl=0.02; } else if(f<4.5){ dfz=0.1; dgl=0.05; } else if(f<5.5){ dgl=0.30*(0.6+0.8*n2.g); dex=22.0; } else if(f<6.5){ dgl=1.1; dex=80.0; dmt=-1.0; } else if(f<7.5){ dfz=0.5; dgl=0.16*(0.5+n1.r); dex=11.0; } else if(f<8.5){ dfz=0.15; dgl=0.14; dex=14.0; } else { dgl=0.30; dex=40.0; } } }
  if(k==85.0){ float w=1.0-abs(vT.y-0.5)*2.0; float n=nz(vec2(vT.x*1.7,vT.y*0.12)+vC.a).r; float a=w*smoothstep(0.0,0.06,vT.x)*smoothstep(1.0,0.35,vT.x); a*=mix(1.0,smoothstep(0.15,0.75,n+0.35*w),vT.x); gl_FragColor=vec4(film(mix(uLow*0.96+uSunC*0.16,vec3(0.05,0.06,0.09),uNight*0.9)),a*uTint.r); return; }
  if(k==141.0){ float a=(0.25+0.75*vT.y)*(0.22+0.78*pow(abs(dot(normalize(vN),normalize(uEye-vP))),1.4)); float on=0.45+0.55*step(0.35,h1(vec2(floor(uTime*1.7+vT.x*3.0),floor(vT.x*7.0+0.5)))); vec3 q=mix(c,c.gbr,0.5+0.5*sin(uTime*0.23+vT.x)); gl_FragColor=vec4(q*a*on*vC.a/255.0*(0.7+0.6*nz(vP.xz*0.5+uTime*0.03).r)*smoothstep(0.2,2.0,d),0.0); return; }
  if(k==113.0){ float a=vT.y*vT.y*(0.30+0.70*pow(abs(dot(normalize(vN),normalize(uEye-vP))),1.6)); float du=0.75+0.5*nz(vP.xz*0.35+vec2(uTime*0.012,uTime*0.02)).r; gl_FragColor=vec4(c*a*(vC.a>1.5?vC.a/255.0:vC.a)*du*smoothstep(0.6,3.5,d),0.0); return; }
  if(k==7.0||k==21.0){ float a=clamp(1.0-distance(vT.xy,vec2(0.5))*2.0,0.0,1.0); if(k==21.0) gl_FragColor=vec4(0.0,0.0,0.0,a*0.55*(1.0-uNight*0.6)); else gl_FragColor=vec4(c,a*a*0.55*uNight*clamp(1.0-d/140.0,0.0,1.0)); return; }
  if(k>77.5&&k<79.5){ if(k==78.0) gl_FragColor=vec4(0.02,0.02,0.02,vC.a/255.0*0.6*(0.7+0.3*vn(g*9.0))); else { float a=clamp(1.0-distance(vT.xy,vec2(0.5))*2.0,0.0,1.0); a*=0.55+0.75*vn(vT.xy*4.0+uTint2.g*9.0); gl_FragColor=vec4(film(uTint*uTint*(uAmb*1.2+uSunC*0.42)),a*a*uTint2.r); } return; }
  if(k==70.0||k==87.0){ // a pane one sees through: a little dark, the sky or the street in it, more of it the flatter one looks
    vec3 rf=reflect(-V,N); float fr=pow(1.0-abs(dot(V,N)),3.0); vec3 sk=sky(vec3(rf.xy,abs(rf.z)+0.03)); sk=mix(sk,vec3(0.10,0.105,0.10)*(uAmb*0.8+uSunC*0.4),smoothstep(0.10,0.0,rf.z-0.10*vn(rf.xy*7.0))*0.8); vec3 hv=normalize(uSun+V); float sp=pow(max(0.0,dot(N,hv)),260.0)*step(0.02,uSunC.r); float a=0.30+0.55*fr; vec3 o=mix(c*c*0.35,sk,(0.42+0.5*fr)*(1.0-0.55*uNight))+uSunC*sp*1.6; float fx=d/uFog; float fg=clamp(1.0-exp(-3.2*fx*fx*fx-0.22*fx),0.0,1.0); gl_FragColor=vec4(film(mix(o,air(vec3(-V.xy,0.0)),fg)),clamp(a+sp,0.0,1.0)); return; }
  if(k==29.0){ // a tuft: fine bent blades, each from its own root, tall in the middle; their feet have the lawn's colour, so the card is not seen
    float u=fract(vT.x); float env=1.0-pow(abs(u-0.5)*2.0,2.2); float hit=0.0; float r=0.0; float hh=1.0; vec3 fl=vec3(-1.0);
    for(int j=0;j<2;j++){ float fj=float(j); float n=17.0+6.0*fj; float bend=(0.10-0.22*fj)*vT.y*vT.y; float x=(u+bend)*n+fj*0.4; float i=floor(x); float f=fract(x)-0.5; float q=h1(vec2(i+floor(vT.x)*7.0,vC.a+3.0+fj*5.0)); float top=env*(0.30+0.70*q); f+=(q-0.5)*vT.y*1.6; float wd=0.27*(1.0-vT.y/max(top,0.01)); if(q>0.16&&vT.y>0.05*fract(q*17.0)&&vT.y<top&&abs(f)<wd){ hit=1.0; r=q; hh=top; break; } if(vC.a<250.0&&q>0.84&&top>0.45&&length(vec2(f*0.8,(vT.y-top*0.98)*3.4))<0.40){ hit=1.0; fl=vC.a<60.0?vec3(0.86,0.84,0.78):vC.a<150.0?vec3(0.84,0.62,0.10):vec3(0.62,0.18,0.34); break; } }
    if(hit<0.5) discard; if(fl.x>=0.0) c=fl; else { float t=vT.y/max(hh,0.3); c=turf(nz(g*0.0117),nz(rot(g)*0.083))*mix(1.0,(0.72+0.62*t)*(0.80+0.40*r),smoothstep(0.0,0.25,t)); c=mix(c,c*vec3(1.35,1.18,0.70),0.5*t*r); } N=normalize(vec3(N.xy*0.18,1.0)); }
  if(k==62.0){ // standing corn: stalks in two rows, their ears thick on top
    float u=fract(vT.x); float env=1.0-pow(abs(u-0.5)*2.0,2.2); float hit=0.0; float r=0.0; float hh=1.0;
    for(int j=0;j<2;j++){ float fj=float(j); float n=15.0+4.0*fj; float bend=(0.10-0.22*fj)*vT.y*vT.y; float x=(u+bend)*n+fj*0.4; float i=floor(x); float f=fract(x)-0.5; float q=h1(vec2(i+floor(vT.x)*7.0,3.0+fj*5.0)); float top=env*(0.35+0.65*q); f+=(q-0.5)*vT.y*1.5; float wd=vT.y>top*0.74?0.34:0.13; if(vT.y<top&&abs(f)<wd){ hit=1.0; r=q; hh=top; break; } }
    if(hit<0.5) discard; c=vC.rgb*(0.42+0.72*vT.y/max(hh,0.3))*(0.80+0.40*r); N=normalize(vec3(N.xy*0.18,1.0)); }
  if(k==63.0){ // a sunflower on a card: stalk, broad leaves, and on the front one the head
    float x=fract(vT.x)-0.5; float y=vT.y; float s=vC.a*0.37; vec2 q=vec2(x*0.72,(y-0.83)*1.5); float r=length(q); float an=atan(q.y,q.x); float hit=0.0; c=vec3(0.20,0.33,0.09)*(0.6+0.6*y);
    if(vT.x<1.5&&r<0.215*(0.82+0.18*sin(an*15.0+s))){ hit=1.0; c=r<0.095?vec3(0.20,0.11,0.05)*(0.7+0.6*h1(floor(q*90.0))):vec3(0.95,0.66,0.06)*(0.75+1.2*r); }
    else if(abs(x)<0.022&&y<0.84) hit=1.0; else for(int i=0;i<3;i++){ float fi=float(i); float sd=mod(fi+floor(s),2.0)*2.0-1.0; vec2 l=vec2(x*sd*0.72-0.15,(y-0.26-fi*0.17)*1.5-0.05*sin(x*9.0)); if(length(l*vec2(1.0,1.9+x*sd))<0.15){ hit=1.0; c*=1.25-abs(l.y)*3.0; } }
    if(hit<0.5) discard; N=normalize(vec3(N.xy*0.4,1.0)); }
  else if(k==60.0){ // the country far away: fields, woods and slopes, thinner in the haze
    float a=vn(g*0.02+vC.a*0.7); c=mix(c,vec3(0.40,0.45,0.25),0.42); c*=0.62+0.34*a; c=mix(c,vec3(0.24,0.33,0.15),0.8*smoothstep(0.62,0.70,vn(g*0.011+3.0)*0.7+vn(g*0.05)*0.3)); }
  else if(k==61.0){ // a field: its rows run along vT.y, what stands on it is told by the last byte
    float cr=floor(vC.a+0.5); float a=vn(g*0.07); float b=vn(vec2(vT.x*1.7,vT.y*0.31)); float w=clamp(1.0-d/85.0,0.0,1.0); vec3 so=vec3(0.30,0.215,0.135)*(0.8+0.4*vn(g*2.3));
    if(cr<3.5){ c*=0.80+0.22*a+0.20*b; float t=abs(abs(fract(vT.x/14.0)-0.5)*14.0-0.9); c=mix(c,so*1.2,0.55*smoothstep(0.32,0.16,t)); c=mix(c,so,w*0.45); }
    else if(cr<4.5){ float rw=abs(fract(vT.x/0.8)-0.5)*2.0; vec3 gr=vec3(0.22,0.31,0.09); float dt=step(0.50,h1(floor(vec2(vT.x/0.8,vT.y/0.5)))); c=mix(gr,vec3(0.86,0.62,0.09),mix(0.52,dt*(1.0-smoothstep(0.35,0.60,rw)),clamp(1.4-d/70.0,0.0,1.0))*0.85)*(0.80+0.35*a); c=mix(c,mix(so,gr,1.0-rw),w*0.8); }
    else if(cr<5.5){ float rw=0.5+0.5*sin(vT.x*20.0); c*=0.78+0.20*a+0.12*b; c=mix(c,so*1.5,(0.35*rw+0.2*vn(g*5.0))*(0.35+0.65*fine)); }
    else if(cr<6.5){ float rw=0.5+0.5*sin(vT.x*12.6); c*=0.74+0.30*a+0.15*b; c=mix(c,so,(0.25+0.5*rw)*(0.25+0.75*w)*0.7); }
    else if(cr<7.5){ c*=0.78+0.22*a+0.20*vn(g*1.9); c=mix(c,vec3(0.30,0.36,0.10),0.25+w*0.4); }
    else if(cr<8.5){ float fu=sin(vT.x*9.0+0.8*vn(vec2(vT.x*0.7,vT.y*0.4))); c=so*(0.92+0.30*fu*(0.25+0.75*w)+0.35*(a-0.5)); c*=0.88+0.25*vn(g*7.0)*fine; N=normalize(N+vec3(vN.y,vN.x,0.0)*0.0); }
    else { float rw=abs(fract(vT.x/2.8)-0.5)*2.0; c=mix(turf(nz(g*0.0117),nz(rot(g)*0.083))*(0.9+0.3*a),so*1.25,smoothstep(0.55,0.72,rw)); } }
  if((k==15.0||k==0.0&&abs(vC.a-7.0)<0.5)&&uIn<0.5&&d<3.2&&h1(gl_FragCoord.xy)>(d-1.2)*0.5) discard; // never a wall of leaves right before the eye
  if(k==15.0&&vC.a<0.02){ vec2 q=vT.xy*2.0; float sd=abs(fract(q.x/3.0)-0.5)*3.0; float ln=q.y*1.0+sd*0.9; float f=abs(fract(ln*9.0)-0.5); float r=h1(vec2(floor(ln*9.0),floor(q.x/3.0))); if(d<60.0&&sd>0.08&&(f>0.36||sd>0.75+0.75*r)) discard; c*=0.55+0.34*r+0.18*sd; if(sd<0.04) c*=0.7; }
  else if(k==15.0){ // small leaves in two layers, the upper one lit, the one behind it in its shade; the card's edge is ragged so no square shows
    vec2 mid=(fract(vT.xy/3.0)-0.5)*2.0; float rag=length(mid)+0.45*(vn(vT.xy*2.3+vC.a*9.0)-0.5); if(rag>1.0&&d<120.0) discard;
    vec4 l=leafAt(vT.xy*3.3,vC.a); float back=0.0; if(l.x>0.0){ l=leafAt(vT.xy*3.3+vec2(0.47,0.53),vC.a+3.0); back=1.0; if(l.x>0.0){ if(d<60.0) discard; back=1.4; } }
    vec3 bl=c; bool fl=c.r>c.g*1.04&&c.b>c.g*1.02; // blossom keeps its own colour
    c=mix(c,vec3(0.30,0.40,0.17),0.35)*(0.52+0.58*l.y)*(1.0-0.36*back);
    vec2 own=abs(uAt.x)+abs(uAt.y)>0.0?floor(uAt.xy*3.0):floor(vP.xy/6.0); float o1=h1(own+0.5); float o2=h1(own+7.5); c*=mix(vec3(0.80,0.92,0.90),vec3(1.22,1.06,0.72),o1)*(0.80+0.36*o2); c=mix(c,c*vec3(1.45,1.16,0.55),0.42*l.z); c*=1.0-0.28*smoothstep(0.05,0.0,abs(l.w))*clamp(1.0-d/16.0,0.0,1.0); c*=0.80+0.34*vn(vP.xy*0.9+vP.z*0.7); if(fl) c=bl*(0.80+0.36*l.y)*(1.0-0.24*back)*(0.90+0.16*vn(vP.xy*0.9+vP.z*0.7)); }
  else if(k==2.0||k==3.0){
    vec3 T=normalize(vec3(-N.y,N.x,0.0001)); float st=floor(vC.a+0.5); float lookZ=-V.z; float into=max(0.05,dot(V,N)); float along=-dot(V,T);
    if(k==2.0){
      float win=mod(st,4.0); float bal=mod(floor(st/4.0),4.0); float acc=mod(floor(st/16.0),4.0); vec2 id=floor(vT.xy); vec2 f=fract(vT.xy); float r=h1(id*1.7+3.1);
      bool door=bal>0.5&&id.y>0.5&&mod(id.x,bal+1.0)==1.0;
      vec4 b=win<0.5?vec4(0.27,0.30,0.73,0.80):win<1.5?vec4(0.14,0.30,0.86,0.80):win<2.5?vec4(0.30,0.12,0.70,0.82):vec4(0.03,0.12,0.97,0.90); if(door) b=vec4(0.14,0.04,0.86,0.80);
      vec3 pan=acc<0.5?c*0.94:acc<1.5?vec3(0.31,0.33,0.35):acc<2.5?vec3(0.52,0.41,0.31):vec3(0.58,0.37,0.30);
      if(win<2.5&&id.y>0.5&&acc>0.5&&f.x>b.x-0.13&&f.x<b.z+0.13&&(door||mod(id.x,2.0)<0.5)) c=pan;
      float stain=vn(vec2(vT.x*1.1,vT.y*2.3))*0.5+vn(vec2(vT.x*7.0,vT.y*0.7))*0.5; float mt=mod(floor(st/64.0),4.0); vec3 base=c; if(k==2.0&&mt>0.5){ vec2 wp=vec2(vT.x*2.95,vT.y*3.05);
        if(mt<1.5){ vec2 bq=vec2(wp.x*4.2,wp.y*12.5); bq.x+=mod(floor(bq.y),2.0)*0.5; vec2 bf=fract(bq); c*=vec3(0.80,0.58,0.49)*(0.74+0.42*h1(floor(bq))); if(bf.y<0.14||bf.x<0.05) c=mix(c,vec3(0.74,0.71,0.66),0.75*fine); }
        else if(mt<2.5){ vec2 bq=vec2(wp.x*1.05,wp.y*2.1); bq.x+=mod(floor(bq.y),2.0)*0.5; vec2 bf=abs(fract(bq)-0.5); c*=0.92+0.13*h1(floor(bq)); c*=1.0-0.30*smoothstep(0.468,0.5,max(bf.x*1.0,bf.y))*clamp(1.0-d/80.0,0.0,1.0); }
        else { float bd=wp.y*5.4; float jt=smoothstep(0.80,1.0,fract(bd)); vec2 pl=vec2(floor(bd),floor(wp.x/2.4+0.37*floor(bd))); c*=0.86+0.24*h1(pl); c*=0.90+0.20*nz(vec2(wp.x*0.11,wp.y*1.9)).r; c*=1.0-0.42*jt*clamp(1.3-d/70.0,0.0,1.0); } }
      { float id=mt<0.5?7.0:mt<1.5?3.0:mt<2.5?4.0:-1.0; if(id>=0.0){ float pw=surf(id,mt<0.5?2.6:mt<1.5?2.0:2.8,N,pc,pn); if(pw>0.0){ bumpN=pn; bumped=1.0; if(mt<0.5) c*=mix(vec3(1.0),pc*pc/0.69,pw*0.45); else { float bl=max(dot(base,vec3(0.333)),0.05); c=mix(c,pc*mix(vec3(1.0),base/bl,0.45)*(0.55+0.55*bl),pw); } } } }
      c*=0.97+0.05*stain; c=aged(c,vT.xy*vec2(2.95,3.05),vP.z-vG);
      // rain runs off the sills
      c*=1.0-0.11*step(b.x-0.03,f.x)*step(f.x,b.z+0.03)*step(f.y,b.y)*smoothstep(b.y-0.30,b.y,f.y)*smoothstep(0.42,0.62,nz(vec2(vT.x*1.9,id.y*0.37)).g); c*=1.0-0.04*smoothstep(0.55,0.9,vn(vec2(vT.x*5.0,vT.y*0.5)))*smoothstep(0.3,1.0,fract(vT.y));  c*=1.0-0.12*fine*(1.0-smoothstep(0.0,0.012,abs(f.y-0.985)));
      vec2 w=vec2(0.022,0.02); float fr=step(b.x-w.x,f.x)*step(f.x,b.z+w.x)*step(b.y-w.y,f.y)*step(f.y,b.w+w.y); float gl=step(b.x,f.x)*step(f.x,b.z)*step(b.y,f.y)*step(f.y,b.w);
      // the wall is deep there: the side of the opening is seen from aside
      float sh=0.16*along/into/2.95; float sv=0.16*lookZ/into/3.05; vec2 q=f+vec2(sh,sv); float deep=gl*(1.0-step(b.x,q.x)*step(q.x,b.z)*step(b.y,q.y)*step(q.y,b.w));
      float sill=step(b.x-0.04,f.x)*step(f.x,b.z+0.04)*step(b.y-0.05,f.y)*step(f.y,b.y-0.012);
      if(sill>0.5&&!door&&win<2.5) c=vec3(0.80,0.79,0.76); 
      if(fr>0.5&&gl<0.5) c=win>2.5?vec3(0.23,0.25,0.27):acc>0.5&&acc<1.5?vec3(0.17,0.18,0.20):vec3(0.88,0.88,0.86);
      if(gl>0.5&&deep<0.5){ float sn=dot(uSun,N); if(sn>0.02){ vec2 e=q+0.16*vec2(dot(uSun,T)/2.95,uSun.z/3.05)/sn; rec=smoothstep(b.x-0.012,b.x+0.012,e.x)*smoothstep(b.z+0.012,b.z-0.012,e.x)*smoothstep(b.w+0.012,b.w-0.012,e.y); } }
      if(deep>0.5) c*=0.62; else if(gl>0.5){
        vec2 m=(q-b.xy)/(b.zw-b.xy); float n=win<0.5?2.0:win<1.5&&!door?3.0:win>2.5?2.0:2.0; float mx=abs(fract(m.x*n+0.5)-0.5)/n*(b.z-b.x); float bar=step(mx,0.013); if(win>2.5) bar=max(bar,step(abs(m.y-0.62),0.012));
        float lit=step(0.62,r)*uNight; vec3 rf=reflect(-V,N); vec3 sk=skyc(vec3(rf.xy,abs(rf.z)+0.05)); sk=mix(vec3(dot(sk,vec3(0.33))),sk,0.7)*(0.85+0.25*vn(vec2(rf.x*6.0+id.x,rf.z*9.0)));
        // in a narrow street the glass shows the houses across, not the sky
        float opn=texture2D(uGlow,(vP.xy+N.xy*1.5-uGlowAt.xy)*uGlowAt.z+0.5).a; sk=mix(vec3(0.60,0.55,0.49)*(1.0-0.88*uNight)*(0.75+0.5*h1(vec2(floor(rf.x*7.0),id.y))),sk,smoothstep(-0.02,0.10,rf.z-(1.0-clamp(opn*1.6-0.2,0.0,1.0))*0.9*exp(-max(0.0,vP.z-vG)*0.06))); float eve=smoothstep(1.7,2.3,uSunC.r/max(uSunC.b,0.05))*step(0.2,uSunC.r); if(eve>0.0){ vec3 mir=skyc(vec3(rf.xy+0.05*vec2(h1(id)-0.5,h1(id+4.0)-0.5),max(abs(rf.z),0.04))); sk=mix(sk,mir*(0.80+0.30*vn(vec2(rf.x*5.0+id.x,rf.z*8.0+id.y))),eve*smoothstep(0.3,4.5,vP.z-vG)*(0.55+0.45*opn)); } float fres=mix(0.12,0.66,eve*smoothstep(-1.0,6.0,vP.z-vG)*(0.75+0.5*h1(id+23.0)))+0.55*pow(1.0-into,3.0);
        // curtains, blinds or the room behind
        float cs=floor(h1(id+17.0)*5.0); vec3 rm=vec3(0.13,0.125,0.12)*(0.7+0.6*h1(id+31.0)); float cur=0.0; vec3 inr=vec3(0.6);
        if(win<2.5){ if(cs<2.0){ cur=max(step(m.x,0.24+0.12*r),step(0.76-0.12*r,m.x)); } else if(cs<3.0) cur=1.0; else if(cs<4.0) cur=step(1.0-0.55*r,m.y); }
        if(d<(uFine>0.5?52.0:26.0)&&cur<0.5){ // nothing of the room is reckoned behind a drawn curtain
          vec3 rd=vec3(along,lookZ,into); vec3 o0=vec3(q.x*2.95,q.y*3.05,0.0); float tx=rd.x>0.0?(2.95-o0.x)/max(rd.x,0.0001):-o0.x/min(rd.x,-0.0001); float ty=rd.y>0.0?(2.85-o0.y)/max(rd.y,0.0001):(0.05-o0.y)/min(rd.y,-0.0001); float tz=2.4/rd.z; float t=max(0.0,min(tx,min(ty,tz))); vec3 at=o0+rd*t; float hr=h1(id+31.0);
          vec3 wp=hr<0.25?vec3(0.86,0.76,0.58):hr<0.5?vec3(0.56,0.66,0.72):hr<0.75?vec3(0.80,0.58,0.48):vec3(0.84,0.84,0.78);
          if(t==tz){ float kd=h1(id+41.0); inr=hang(at.xy,id,wp*(0.93+0.07*step(0.5,fract(at.x*5.0))));
            if(kd<0.4){ if(at.x>0.35&&at.x<2.3&&at.y<0.95) inr=pal(h1(id+47.0))*0.6*(at.y>0.55&&at.x>0.55&&at.x<2.1?0.8:1.1); }
            else if(kd<0.7){ if(at.x>1.7&&at.x<2.7&&at.y<2.05){ float row=floor(at.y/0.34); inr=fract(at.y/0.34)<0.1?vec3(0.24,0.15,0.08):pal(h1(vec2(floor(at.x*17.0),row)))*0.75; } }
            else { if(at.x>0.5&&at.x<2.1&&at.y<0.55) inr=vec3(0.30,0.19,0.11); if(at.x>0.75&&at.x<1.85&&at.y>0.62&&at.y<1.28) inr=vec3(0.03,0.04,0.05); } }
          else if(t==ty){ if(rd.y<0.0) inr=vec3(0.48,0.32,0.19)*(0.8+0.2*step(0.06,fract(at.x*6.0))); else { inr=vec3(0.90); if(length(vec2(at.x-1.47,at.z-1.2))<0.24) inr=vec3(1.6,1.45,1.1); } }
          else inr=wp*0.74;
          inr*=1.0-0.10*at.z; rm=inr*0.55; }
        vec3 cl=mix(vec3(0.93,0.91,0.86),mix(vec3(0.80,0.74,0.64),vec3(0.60,0.64,0.66),h1(id+2.0)),step(0.7,h1(id+9.0))); cl*=0.88+0.10*sin(m.x*46.0+3.0*sin(m.x*9.0))+0.04*sin(m.x*117.0); if(cs>=3.0) cl=vec3(0.86)*(0.85+0.15*step(0.3,fract(m.y*22.0)));
        rm=mix(rm,cl*(0.62*(1.0-uNight)+0.06),cur*0.9); if(win<2.5&&cs>=2.0&&cs<3.0) rm=mix(vec3(0.16),cl*0.66*(1.0-uNight)+0.05,0.75);
        vec3 warm=mix(vec3(1.0,0.78,0.46),vec3(1.0,0.92,0.76),h1(id+13.0)); rm=mix(rm,mix(inr*warm*1.25,cl*warm*0.75,cur*0.8),lit);
        c=mix(rm,sk,fres*(1.0-0.75*lit)); c=mix(c,win>2.5?vec3(0.2,0.21,0.23):vec3(0.86),bar); glow=lit*(1.0-bar)*0.95; gloss=(1.0-bar)*(1.0-uNight)*0.55; shine=1.0-bar; }
    } else {
      // a shop: the room behind the glass, found by following the eye into a box
      vec3 rd=vec3(-dot(V,T),-V.z,into); float W=4.2; vec2 o=vec2(mod(vT.x+st,W),vT.y); float D=4.6; float H=3.0; float tx=rd.x>0.0?(W-o.x)/rd.x:-o.x/min(rd.x,-0.0001); float ty=rd.y>0.0?(H-o.y)/rd.y:-o.y/min(rd.y,-0.0001); float tz=D/rd.z; float t=min(tx,min(ty,tz)); vec3 at=vec3(o,0.0)+rd*t;
      vec3 mc=floor(vC.rgb*255.0+0.5); vec3 lo=mod(mc,8.0); bool serve=st>211.5; float eat=serve?0.0:mod(floor(st),2.0); float ty0=serve?8.0:mod(floor((st-20.0)*0.5),8.0); vec3 wall=clad(t==tz?at.xy:at.zy,lo.b,(mc-lo)/248.0); float st2=st+floor(mc.r*0.37+mc.b*0.21); vec3 rm;
      if(t==tz) rm=stock(vec2(at.x+st,at.y),ty0,st2,wall);
      else if(t==ty){ if(rd.y>0.0){ rm=lo.r>3.5&&lo.r<4.5||lo.b>5.5?vec3(0.16,0.16,0.17):vec3(0.82,0.81,0.78); vec2 l=fract(at.xz*vec2(0.72,0.65))-0.5; float r=length(l*vec2(1.0,1.1));
          if(lo.r<0.5) rm+=step(abs(l.x),0.3)*step(abs(l.y),0.07)*1.1; else if(lo.r<2.5) rm+=vec3(1.3,1.15,0.9)*step(length(fract(at.xz*1.3)-0.5),0.10); else if(lo.r<3.5) rm+=1.3*step(abs(r-0.30),0.035); else if(lo.r<4.5) rm+=mix(vec3(1.5,0.25,0.7),vec3(0.2,1.0,1.5),step(0.5,h1(vec2(st2,6.0))))*step(abs(abs(at.x-2.1)-1.5),0.04); else if(lo.r<5.5) rm+=vec3(1.4,1.1,0.7)*smoothstep(0.34,0.05,r); else if(lo.r>6.5) rm=fract(at.z*1.1)<0.18?vec3(0.24,0.16,0.10):rm; }
        else { vec2 p=at.xz; vec2 l=floor(p*2.5); float ck=mod(l.x+l.y,2.0);
          if(lo.g<0.5||lo.g>2.5&&lo.g<3.5||lo.g>5.5&&lo.g<6.5){ if(lo.g>5.0) p=vec2(p.x+p.y*(mod(floor(p.x*1.6),2.0)*2.0-1.0),p.y); float b=floor(p.x/0.15); rm=(lo.g>2.0&&lo.g<5.0?vec3(0.24,0.16,0.11):vec3(0.62,0.45,0.28))*(0.78+0.34*h1(vec2(b,floor(p.y*0.7+h1(vec2(b,1.0))*3.0))))*(fract(p.x/0.15)<0.06?0.6:1.0); }
          else if(lo.g<1.5) rm=mix(vec3(0.10),vec3(0.88,0.87,0.84),ck); else if(lo.g<2.5) rm=vec3(0.80,0.76,0.69)*(0.86+0.2*vn(p*2.0+p.yx*1.3)); else if(lo.g<4.5) rm=vec3(0.52,0.52,0.50)*(0.84+0.26*vn(p*1.7)); else if(lo.g<5.5) rm=(h1(vec2(st2,3.0))>0.5?vec3(0.62,0.32,0.22):vec3(0.82,0.83,0.82))*(min(fract(p.x*2.5),fract(p.y*2.5))<0.05?0.7:0.92+0.1*h1(l)); else rm=mix(wall*0.45,vec3(0.30,0.24,0.24),0.5)*(0.9+0.2*vn(p*30.0)); } }
      else if(eat>0.5){ float pn=1.02+0.14*h1(vec2(st2,71.0)); rm=hang(vec2(at.z*0.92+0.05,at.y),vec2(floor(st2)+(rd.x>0.0?3.0:5.0),2.0),clad(vec2(at.z,at.y),lo.b,wall)); if(at.y<pn){ vec3 wd=h1(vec2(st2,8.0))<0.6?vec3(0.40,0.26,0.15):mix(wall,vec3(0.16,0.20,0.18),0.75); float f=abs(fract(at.z*2.0)-0.5); rm=at.y>pn-0.05||at.y<0.10?wd*1.25:wd*(f>0.44?0.7:f>0.40?1.15:0.95); } rm*=0.88; }
       else rm=stock(vec2(at.z,at.y),ty0,st2+7.0,wall)*0.82;
       { vec3 e=min(at,vec3(W,H,D)-at); float mx=max(e.x,max(e.y,e.z)); float mn=min(e.x,min(e.y,e.z)); if(t!=ty||rd.y<0.0) rm*=0.62+0.38*smoothstep(0.0,0.7,e.x+e.y+e.z-mx-mn); }
      // half way in: tables, dress stands, or a stand of goods
      float tm=1.7/rd.z; vec3 mid=vec3(o,0.0)+rd*tm;
       if(eat>0.5){ // four tables with their chairs, those who sit there, what they eat, a lamp over each; the counter across the back
         vec3 O=vec3(o,0.0); vec3 R=vec3(abs(rd.x)<0.0002?0.0002:rd.x,abs(rd.y)<0.0002?0.0002:rd.y,rd.z); vec3 I=1.0/R; float tq=t; vec3 n=vec3(0.0); vec3 q=vec3(0.0); float wk=h1(vec2(st2,8.0)); vec3 wd=wk<0.4?vec3(0.50,0.32,0.17):wk<0.7?vec3(0.80,0.79,0.76):vec3(0.17,0.16,0.16); vec3 ch=pal(h1(vec2(st2,9.0)))*0.8; vec3 lc=lo.r>5.5&&lo.r<6.5?0.5+pal(h1(vec2(st2,3.0))):vec3(1.5,1.25,0.85);
         vec3 cb=h1(vec2(st2,31.0))<0.5?vec3(0.44,0.28,0.16):h1(vec2(st2,31.0))<0.75?vec3(0.15,0.23,0.20):vec3(0.80,0.78,0.74);
         float side=h1(vec2(st2,33.0))<0.5?0.0:1.35; bx(O,I,vec3(0.30+side,0.0,3.45),vec3(2.55+side,1.02,4.05),cb,tq,n,q); bx(O,I,vec3(0.26+side,1.02,3.41),vec3(2.59+side,1.06,4.09),vec3(0.82,0.80,0.76),tq,n,q); float tc=tq; bx(O,I,vec3(0.45+side,1.06,3.50),vec3(1.65+side,1.40,3.95),vec3(0.0),tq,n,q); float gc=tq<tc?1.0:0.0; el(O,R,vec3(2.10+side,1.42,4.28),vec3(0.17,0.38,0.12),mix(pal(h1(vec2(st2,35.0))),vec3(0.35),0.5),tq,n,q); el(O,R,vec3(2.10+side,1.55,4.28),vec3(0.225,0.13,0.11),mix(pal(h1(vec2(st2,35.0))),vec3(0.35),0.5),tq,n,q); el(O,R,vec3(2.10+side,1.82,4.27),vec3(0.10,0.13,0.11),vec3(0.72,0.52,0.40),tq,n,q); el(O,R,vec3(2.10+side,1.87,4.29),vec3(0.11,0.11,0.11),vec3(0.10,0.07,0.05),tq,n,q);
         float shd=1.0; vec3 fp=at; for(int j=0;j<4;j++){ if(d>45.0) break; float fj=float(j); vec2 g=vec2(mod(fj,2.0)<0.5?1.05:3.15,fj<1.5?1.15:2.55); g.x+=0.16*(h1(vec2(st2,fj+40.0))-0.5); float tk=tq; vec3 zn=n; vec3 zq=q; tk=50.0; bx(O,I,vec3(g.x-0.95,0.0,g.y-0.42),vec3(g.x+0.95,2.62,g.y+0.42),vec3(1.0),tk,zn,zq); if(tk>49.0) continue;
           if(t==ty&&rd.y<0.0) shd*=1.0-0.50*smoothstep(0.32,0.0,max(abs(fp.x-g.x)-0.50,abs(fp.z-g.y)-0.20));
           float h=h1(vec2(st2+fj*3.7,51.0)); bx(O,I,vec3(g.x-0.46,0.71,g.y-0.36),vec3(g.x+0.46,0.75,g.y+0.36),wd,tq,n,q); bx(O,I,vec3(g.x-0.04,0.02,g.y-0.04),vec3(g.x+0.04,0.71,g.y+0.04),vec3(0.13),tq,n,q); bx(O,I,vec3(g.x-0.24,0.0,g.y-0.24),vec3(g.x+0.24,0.03,g.y+0.24),vec3(0.13),tq,n,q);
           for(int m=0;m<2;m++){ float s=m==0?-1.0:1.0; float x0=g.x+s*0.40; float x1=g.x+s*0.80; bx(O,I,vec3(min(x0,x1),0.42,g.y-0.20),vec3(max(x0,x1),0.47,g.y+0.20),ch,tq,n,q); bx(O,I,vec3(x1-0.02,0.47,g.y-0.19),vec3(x1+0.02,0.90,g.y+0.19),ch,tq,n,q); for(int l=0;l<2;l++){ float zz=g.y+(l==0?-0.17:0.17); bx(O,I,vec3(x1-0.018,0.0,zz-0.018),vec3(x1+0.018,0.44,zz+0.018),ch*0.6,tq,n,q); bx(O,I,vec3(x0-0.018,0.0,zz-0.018),vec3(x0+0.018,0.44,zz+0.018),ch*0.6,tq,n,q); }
             float w=fract(h*7.0+float(m)*0.43); if(w<0.52){ vec3 cl=pal(fract(w*9.0+h)); cl=mix(cl,vec3(dot(cl,vec3(0.33))),0.45); float sx=g.x+s*0.60; el(O,R,vec3(sx,0.72,g.y),vec3(0.125,0.29,0.155),cl,tq,n,q); el(O,R,vec3(sx+s*0.01,0.95,g.y),vec3(0.105,0.14,0.205),cl,tq,n,q); el(O,R,vec3(sx,1.10,g.y),vec3(0.05,0.08,0.05),vec3(0.62,0.44,0.34),tq,n,q); el(O,R,vec3(sx-s*0.24,0.52,g.y),vec3(0.26,0.085,0.15),vec3(0.11,0.13,0.19),tq,n,q); el(O,R,vec3(sx-s*0.17,0.86,g.y-0.16),vec3(0.20,0.055,0.055),cl*0.9,tq,n,q); el(O,R,vec3(sx-s*0.02,1.22,g.y),vec3(0.10,0.13,0.095),mix(vec3(0.80,0.60,0.47),vec3(0.52,0.34,0.24),fract(w*17.0)),tq,n,q); el(O,R,vec3(sx+s*0.025,1.265,g.y),vec3(0.105,0.115,0.105),fract(w*29.0)<0.6?vec3(0.09,0.06,0.05):vec3(0.42,0.27,0.14),tq,n,q); } }
           el(O,R,vec3(g.x,2.02,g.y),vec3(0.19,0.11,0.19),lc*2.0,tq,n,q); bx(O,I,vec3(g.x-0.006,2.1,g.y-0.006),vec3(g.x+0.006,H,g.y+0.006),vec3(0.05),tq,n,q); }
         rm*=shd; if(tq<t){ vec3 p=O+R*tq; float up=n.y; if(q.r+q.g+q.b>2.6){ rm=q*(0.72+0.28*max(-n.y,0.0)); }
           else { if(gc>0.5&&tq<tc&&q.r+q.g+q.b<0.01){ vec2 u=vec2(p.x-side,p.y-1.06); if(u.y>0.31||u.y<0.02||abs(u.y-0.165)<0.008||n.y>0.5) q=vec3(0.55,0.56,0.57); else { float r0=floor(u.y/0.165); float k0=floor(u.x/0.17); vec2 f=vec2(fract(u.x/0.17)-0.5,mod(u.y,0.165)); float w=h1(vec2(k0,r0+st2)); q=f.y<0.06+0.05*w&&abs(f.x)<0.40?mix(vec3(0.72,0.44,0.18),w<0.5?vec3(0.92,0.80,0.52):vec3(0.55,0.62,0.22),step(0.5,fract(f.x*5.0+w)))*(0.85+0.3*fract(w*9.0)):vec3(0.95,0.88,0.72); q*=1.25; } }
             else if(p.z>3.3&&p.y<1.02&&n.z<-0.5) q*=(fract(p.x*4.0)<0.05?0.55:0.92+0.12*vn(vec2(p.x*3.0,p.y*22.0)))*(p.y<0.10?0.4:1.0);
             else if(up>0.5&&p.y>0.74&&p.y<0.76){ q*=0.94+0.10*vn(p.xz*vec2(4.0,30.0)); vec2 g=vec2(p.x>2.1?3.15:1.05,p.z<1.85?1.15:2.55); for(int m=0;m<2;m++){ vec2 v=p.xz-g-vec2(m==0?-0.24:0.24,0.0); float r=length(v); float w=h1(vec2(st2+floor(g.x)*3.0+floor(g.y)*5.0,float(m)+60.0)); if(r<0.115) q=r<0.072?mix(vec3(0.70,0.36,0.14),vec3(0.45,0.55,0.20),step(0.5,vn(v*60.0+w*9.0)))*(0.8+0.5*w):vec3(0.93); else if(length(v-vec2(0.0,0.19))<0.035) q=vec3(0.75,0.20,0.10); } }
             float l=0.0; vec2 a=vec2(p.x>2.1?3.15:1.05,p.z<1.85?1.15:2.55); vec3 L=vec3(a.x,1.95,a.y)-p; float r2=dot(L,L); l=max(dot(n,L)*inversesqrt(r2),0.0)/(0.55+0.7*r2); rm=q*(0.50+0.16*n.y-0.10*abs(n.x)+0.62*l*vec3(1.1,0.98,0.80)); } }
         else if(t==ty&&rd.y<0.0){ vec2 v=at.xz-vec2(at.x>2.1?3.15:1.05,at.z<1.85?1.15:2.55); rm*=0.78+0.40*exp(-dot(v,v)*1.3); }
         t=min(t,tq); }
       else if(tm<t){
        if(serve){ // a long chair laid back, its foot, a lamp on an arm over it
          float x=mod(mid.x+st*0.37,4.2)-1.6; float y=mid.y; vec3 hide=h1(vec2(st2,9.0))<0.55?vec3(0.07,0.07,0.08):pal(h1(vec2(st2,12.0)))*0.8; float back9=smoothstep(0.20,0.85,x)*0.52; float sh=1.15-0.5*abs(fract(x*2.2)-0.5); if(x>-0.95&&x<0.88&&y>0.56+back9&&y<0.72+back9) rm=hide*sh+0.03; else if(abs(x)<0.05&&y>0.05&&y<0.58||abs(x)<0.34&&y>0.0&&y<0.06) rm=vec3(0.62,0.64,0.66); else if(abs(x-1.25)<0.012&&y>0.0&&y<1.75||abs(y-1.75-(x-1.25)*0.12)<0.012&&x>0.55&&x<1.25) rm=vec3(0.30); else if(length(vec2(x-0.52,(y-1.66)*1.6))<0.13) rm=vec3(1.8,1.65,1.35); else if(x>1.55&&x<2.0&&y<0.50&&y>0.44||abs(x-1.78)<0.02&&y<0.45&&y>0.0) rm=y>0.43?hide+0.05:vec3(0.5); }
        else if(ty0>1.5&&ty0<2.5){ float x=mod(mid.x+st,1.35)-0.67; float y=mid.y; vec3 dc=pal(h1(vec2(floor((mid.x+st)/1.35),st))); if(length(vec2(x,y-1.66))<0.11) rm=vec3(0.85,0.70,0.60); else if(y>0.72&&y<1.52&&abs(x)<0.13+(1.52-y)*0.16) rm=dc*(1.0-1.3*abs(x)); else if(y>0.02&&y<0.72&&abs(x)<0.015) rm=vec3(0.55); }
         else { vec3 O=vec3(o,0.0); vec3 I=1.0/vec3(abs(rd.x)<0.0002?0.0002:rd.x,abs(rd.y)<0.0002?0.0002:rd.y,rd.z); vec3 n; vec3 q; float a=0.55+1.0*h1(vec2(st,4.0)); float tq=t; bx(O,I,vec3(a,0.0,1.55),vec3(a+2.0,1.28,2.10),vec3(1.0),tq,n,q); if(tq<t){ vec3 p=O+rd*tq; rm=n.y>0.5?vec3(0.40,0.28,0.18)*(0.9+0.2*vn(p.xz*vec2(3.0,25.0))):stock(vec2((n.x!=0.0?p.z:p.x)+3.0,p.y),ty0,st2+13.0,vec3(0.62,0.56,0.48))*(n.x!=0.0?0.72:1.0); t=tq; } else if(t==ty&&rd.y<0.0) rm*=1.0-0.45*smoothstep(0.35,0.0,max(abs(at.x-a-1.0)-1.0,abs(at.z-1.82)-0.28)); } }
      rm*=(1.0-0.045*min(t,6.0))*mix(1.05,1.25,uNight); vec3 rf=reflect(-V,N); vec3 sk=skyc(vec3(rf.xy,abs(rf.z)+0.05)); sk=mix(sk,vec3(0.32,0.33,0.33),step(rf.z,0.04+0.10*vn(vec2(rf.x*9.0,rf.y*9.0)))*0.85); float fres=0.05+0.55*pow(1.0-into,3.0);
      c=mix(rm,sk,fres*(1.0-0.7*uNight)); glow=mix(0.80,1.0,uNight); gloss=0.6*(1.0-uNight); shine=1.0; }
  }
  else if(k==4.0){ c=texture2D(uTex,vT.xy,-1.0).rgb; float lh=h1(floor(vT.xy*vec2(4.0,32.0))+3.0); glow=0.12+(lh>0.38?0.88:0.30+0.25*smoothstep(0.55,0.95,max(c.r,max(c.g,c.b))))*max(uNight,uIn); }
  else if(k==5.0){ c=mix(vec3(dot(c,vec3(0.33))),c,0.35)*0.55; vec3 rf=reflect(-V,N); rfl=sky(rf)*mix(0.35,1.0,smoothstep(-0.05,0.12,rf.z)); rfl=mix(vec3(dot(rfl,vec3(0.33))),rfl,0.65); rfa=0.10+0.80*pow(1.0-abs(dot(V,N)),4.0); gloss=0.8; shine=0.7; }
  else if(k==142.0){ vec3 i0=floor(vC.rgb*255.0+0.5); float b=uTime*1.95; float q=h1(vec2(mod(i0.r*3.0+i0.g,97.0)+0.5,mod(floor(b)+i0.b,61.0)+0.5)); vec3 h=0.5+0.5*cos(6.283*(vec3(0.0,0.33,0.67)+floor(q*6.0)/6.0+uTime*0.03)); c=h*mix(0.10,1.0,step(0.42,q)*(1.0-0.55*fract(b))); glow=0.95; gloss=0.4; }
  else if(k==6.0){ glow=0.55+0.45*max(uNight,uIn); }
  else if(k==8.0||k==9.0||k==122.0){ // cloth: its weave close by, soft folds that gather at the waist, elbows and knees, and seams
    if(k<8.5) c*=uTint; else if(k<9.5) c*=uTint2; vec2 q=vec2(vT.x*2.0,vT.y); float fo=nz(vec2(q.x*0.42+q.y*0.16,q.y*0.22)).r*0.65+nz(vec2(q.x*0.9-q.y*0.4,q.y*0.7)+0.3).g*0.35; float ga=(1.0-smoothstep(0.0,0.12,abs(q.y-0.47)))+(1.0-smoothstep(0.0,0.10,abs(q.y-1.08)))+(1.0-smoothstep(0.0,0.10,q.y-0.09)); fo=mix(fo,0.5+0.5*sin(q.y*95.0+7.0*nz(q*vec2(0.8,0.6)).g+q.x*9.0),0.10*clamp(ga,0.0,1.0));
    float wv=floor(uWear.x*0.1+0.01); float wp=uWear.x-wv*10.0; if(k<8.5&&wp>0.5&&(q.y>0.96||wp>4.5&&(wp<5.5||wp>7.5))){ float w=wp; vec3 o=mix(c,dot(c,vec3(0.33))>0.45?vec3(0.10,0.13,0.20):vec3(0.92,0.90,0.85),0.8); float u=q.x*0.5; if(w<1.5) c=mix(c,o,step(0.62,fract(q.y*17.0))); else if(w<2.5) c=mix(c,o,0.30*step(0.5,fract(q.y*11.0))+0.30*step(0.5,fract(u*13.0))); else if(w<3.5) c=mix(c,o,step(1.20,q.y)*step(q.y,1.29)); else if(w<4.5) c=mix(c,o,0.55*step(0.88,fract(u*26.0))); else if(w<5.5) c=mix(c,o,step(length(fract(vec2(u*17.0,q.y*17.0))-0.5),0.20)); else if(w<6.5) c=mix(c,o,step(1.30,q.y)); else if(w>8.5) c=tartan(c,vec2(u*9.0,q.y*8.5)); else if(w>7.5){ vec2 pt=floor(vec2(u*13.0,q.y*12.0)); float r1=fract(sin(dot(pt,vec2(12.9,78.2)))*437.5); vec3 lt=mix(c,vec3(dot(c,vec3(0.4))+0.16),0.55); c=r1<0.34?c*0.38:r1<0.62?lt:r1<0.82?c*0.72:c*1.15; } else c=mix(c,o,0.75*smoothstep(0.55,0.62,nz(q*0.55+uWear.w).r)); }
    if(k>8.5&&k<9.5&&wv>0.5){ float u=q.x*0.5; if(wv<1.5) c=tartan(c,vec2(u*10.0,q.y*9.0)); else if(wv<2.5){ float th=exp(-pow((q.y-0.66)/0.13,2.0))+0.55*exp(-pow((q.y-0.34)/0.10,2.0)); float fr=smoothstep(0.10,0.24,u)*(1.0-smoothstep(0.28,0.42,u)); c=mix(c,mix(c,vec3(0.62,0.68,0.76),0.5),(0.25+0.75*fr)*th*(0.6+0.5*nz(q*vec2(2.0,1.0)).g)); float sm=min(abs(u-0.02),abs(u-0.52)); c*=1.0-0.35*(1.0-smoothstep(0.003,0.008,sm)); c*=0.90+0.20*nz(vec2(u*14.0,q.y*2.0)).r; } else if(wv<3.5) c=mix(c,vec3(0.80,0.78,0.74),0.35*step(0.90,fract(u*22.0))); else if(wv<4.5){ float n1=nz(q*0.55).r; float n2=nz(q*0.62+0.4).g; c=n1>0.56?c*0.42:n2>0.56?mix(c,vec3(0.40,0.34,0.22),0.7):n2<0.42?c*0.75:c*1.12; } else if(wv<5.5) c*=0.80+0.26*smoothstep(0.2,0.8,0.5+0.5*sin(u*420.0)); else { vec2 g=vec2(u*24.0,q.y*26.0); vec2 id=floor(g); vec2 f=fract(g)-0.5+0.24*vec2(sin(id.y*4.1+id.x),cos(id.x*3.7)); float r=length(f); float pe=0.17+0.05*cos(atan(f.y,f.x)*5.0); c=mix(c,mix(vec3(0.90,0.86,0.80),vec3(0.80,0.42,0.40),step(0.5,fract(sin(dot(id,vec2(3.1,7.7)))*91.0))),1.0-smoothstep(pe-0.02,pe+0.02,r)); c=mix(c,vec3(0.80,0.62,0.22),1.0-smoothstep(0.05,0.07,r)); } }
    c*=0.88+0.22*smoothstep(0.15,0.85,fo); N=normalize(N+vec3((fo-0.5)*0.45,(nz(q*0.7+0.7).r-0.5)*0.35,(fo-0.5)*0.3)); float we=clamp(1.0-d/1.7,0.0,1.0); if(we>0.0){ vec2 w=k<8.5?vec2(q.x*600.0,q.y*1500.0):vec2(q.x*420.0+q.y*900.0,q.y*500.0); c*=1.0-0.13*we*(0.5+0.5*sin(w.x)*sin(w.y)); } if(k>8.5&&k<9.5) c*=0.92+0.22*smoothstep(0.35,0.75,nz(q*vec2(0.5,0.3)).b)*step(uTint2.r,uTint2.b); float dk=1.0-smoothstep(0.02,0.12,dot(c,vec3(0.33))); float rm=1.0-abs(dot(N,V)); c+=dk*(vec3(0.034,0.033,0.040)*rm*rm+vec3(0.007)*fo); }
  else if(k==128.0){ // lace: flowers and tendrils on a fine net, open in between
    vec2 g=vT.xy*58.0; g.x+=0.5*mod(floor(g.y),2.0); vec2 f=fract(g)-0.5; float r=length(f); float pe=0.27+0.12*cos(atan(f.y,f.x+0.0001)*5.0+floor(g.y)*1.7); float so=step(r,pe)*step(0.075,r)*(1.0-step(abs(r-pe+0.07),0.02)); so=max(so,step(abs(sin(vT.x*182.0+2.2*sin(vT.y*170.0))),0.17)); vec2 h=fract(vec2(vT.x+vT.y,vT.x-vT.y)*230.0)-0.5; float th=step(0.37,max(abs(h.x),abs(h.y)));
    if(so<0.5&&(d<2.2?th<0.5:h1(gl_FragCoord.xy)>0.42)) discard; c*=so>0.5?1.0+0.5*r:0.75; float rm=1.0-abs(dot(N,V)); c+=vec3(0.020,0.019,0.024)*rm*rm; }
  else if(k==129.0){ c*=uTint; vec2 g=vT.xy*vec2(0.72,1.0)*105.0; float m=sin(g.x+1.9*sin(g.y*0.72+0.6*g.x))*sin(g.y*0.9+1.9*sin(g.x*0.83)); m=smoothstep(0.16,0.24,abs(m))*(1.0-smoothstep(0.74,0.80,abs(m))); c=c*(0.62+0.50*m)+vec3(0.012,0.012,0.015)*m; N=normalize(N+vec3(m-0.5,0.0,m-0.5)*0.12); gloss=0.03+0.10*m; }
  else if(k==124.0){ c*=texture2D(uScan,vT.xy).rgb*1.12; gloss=0.12; }
  else if(k==125.0){ vec4 t=texture2D(uShop,vT.xy,-0.7); if(t.a<0.5) discard; c*=t.rgb/t.a; glow=0.18; }
  else if(k==126.0){ c=texture2D(uShop,vT.xy,-0.9).rgb; glow=0.45; }
  else if(k==120.0&&vC.a<0.5){ float fu=nz(vec2(vT.x*2.3,vT.y*0.9)).r*0.5+dt(vec2(vT.x*0.9,vT.y*0.5)).g*0.5; c*=0.72+0.55*fu; }
  else if(k==120.0){ if(uWear.z>0.0){ float z=uWear.z; vec3 h=z<0.35?mix(vec3(0.07,0.055,0.05),vec3(0.26,0.16,0.10),z/0.35):mix(vec3(0.26,0.16,0.10),vec3(0.74,0.56,0.34),(z-0.35)/0.65); if(c.r+c.g+c.b<1.55) c=mix(c,h,0.85); } float st=nz(vec2(vT.x*2.6,vT.y*0.35)).r*0.55+nz(vec2(vT.x*9.0,vT.y*0.8)).g*0.45; float fs=clamp(1.0-d/2.6,0.0,1.0); if(fs>0.0){ float ft=nz(vec2(vT.x*31.0,vT.y*0.9)).b*0.55+nz(vec2(vT.x*67.0+vT.y*0.7,vT.y*1.6)).r*0.45; st=mix(st,st*0.45+ft*0.62,fs); N=normalize(N+vec3(N.y,-N.x,0.0)*(ft-0.5)*1.5*fs); } c*=0.42+0.98*st; float an=pow(max(0.0,1.0-abs(dot(N,normalize(uSun+V))-0.82)*3.2),2.0); c+=(c*0.75+vec3(0.008,0.007,0.006))*an*st; gloss=0.045; }
  else if(k==121.0||k==116.0){ vec2 sk=vec2(vT.x*0.27,vT.y); if(uWear.y>0.0) c*=mix(vec3(1.0),vec3(0.36,0.29,0.26),uWear.y); float bl=nz(sk*3.4).r; c*=vec3(1.0,0.98+0.03*bl,0.97+0.04*bl); if(k==121.0){ float dn=clamp(1.0-d/3.2,0.0,1.0); if(dn>0.0){ vec2 q=sk; float po=nz(q*41.0).g*0.6+nz(q*97.0).r*0.4; c*=1.0+dn*0.09*(po-0.5); } } float rim=pow(1.0-abs(dot(N,V)),2.0); c=mix(c,c*vec3(1.20,0.88,0.78),0.35*rim); gloss=k==116.0?0.13:0.045; shine=0.0; }
  else if(k==123.0){ float gr=dt(vT.xy*vec2(1.7,2.3)).b; c*=0.80+0.36*gr; gloss=0.20; rfl=sky(reflect(-V,N)); rfa=0.012+0.06*pow(1.0-abs(dot(V,N)),3.0); }
  else if(k==119.0){ // sprayed letters: fat strokes that run into each other, a dark edge, a light one, drops running down
    vec2 q=vec2(vT.x+0.18*vT.y,vT.y+0.05*sin(vT.x*2.1)); vec2 id=floor(vec2(q.x/0.62,0.0)); float r=h1(id+3.7); vec2 f=vec2(fract(q.x/0.62)*0.62-0.31,q.y-0.5)*(1.0+0.16*(r-0.5)); f+=0.03*vec2(vn(q*5.0)-0.5,vn(q*5.0+9.0)-0.5); float e=9.0;
    vec2 a=abs(f); float bl=max(abs(f.x+0.17)-0.02,a.y-0.27); float br=max(abs(f.x-0.17)-0.02,a.y-0.27); float ht=max(a.x-0.17,abs(f.y-0.27)-0.02); float hm=max(a.x-0.17,abs(f.y)-0.02); float hb=max(a.x-0.17,abs(f.y+0.27)-0.02); float dg=max(abs(f.x*0.80+f.y*0.60)-0.02,a.y-0.27); float s0=fract(r*7.0); float s1=fract(r*17.0); float s2=fract(r*31.0);
    if(s0<0.7) e=min(e,bl); if(s1<0.6) e=min(e,br); if(s2<0.65) e=min(e,ht); if(fract(r*43.0)<0.6) e=min(e,hm); if(fract(r*59.0)<0.55) e=min(e,hb); if(e>8.0||fract(r*71.0)<0.3) e=min(e,dg); float dr=max(abs(f.x+0.17*(s1>0.5?1.0:-1.0))-0.008,max(f.y+0.2,-0.30-0.18*s2-f.y)); float edge=e-0.075; if(min(edge-0.045,dr)>0.0) discard;
    vec3 col=mix(c,mix(vec3(1.0),c.gbr,0.35),clamp(0.15+f.y*1.3,0.0,0.8)); col*=0.86+0.24*nz(q*0.9).r; if(edge>0.0) col=edge>0.028?vec3(0.93,0.92,0.88):vec3(0.045,0.04,0.05); else if(edge>-0.030&&f.x-f.y<-0.02) col=mix(col,vec3(1.0),0.6); if(edge>0.045) col=c*0.7; c=mix(col,vec3(0.62,0.59,0.53),0.18+0.25*smoothstep(0.55,0.8,nz(vP.xz*0.6+vP.yy).g)); }
  else if(k==20.0||k==86.0){ // car paint: its own colour under a clear coat that shows the sky, and the street low down
    if(k==86.0||vT.z<20.2){ vec3 c0=c; c*=uTint; if(uBand.w>0.5){ vec2 q=vP.xy-uSlope.xy; float lz=vP.z-uBandZ-dot(q,uSlope.zw); float al=dot(q,uAlong); float on=0.0; float w=uBand.w; if(w<1.5||w>4.5) on=step(lz,0.74); if(w>1.5&&w<2.5) on=step(0.84,lz)*step(lz,1.09); if(w>2.5&&w<3.5) on=step(al,-1.6-lz*0.9); if(w>3.5&&lz>2.45) on=step(lz,2.80); c=mix(c,c0*uBand.rgb,on); } } c*=0.94+0.10*nz(vT.xy*7.0+vP.zz).a*fine; vec3 rf=reflect(-V,N); float el=rf.z+0.05*(nz(rf.xy*0.7).r-0.5); rfl=mix(vec3(0.17,0.17,0.17)*(uAmb*1.2+uSunC*0.35),sky(rf),smoothstep(-0.06,0.10,el)); rfl=mix(rfl,rfl*vec3(0.52,0.54,0.56),smoothstep(0.30,0.04,el)*smoothstep(-0.06,0.03,el)*0.8); rfa=(0.045+0.80*pow(1.0-abs(dot(V,N)),5.0)+0.05*step(0.0,rf.z))*(1.0-0.6*uIn); gloss=1.1; shine=0.0; dull=0.12*smoothstep(0.55,0.15,vP.z); c=mix(c,vec3(0.24,0.21,0.17),dull); dull=9.0; }
  else if(k>70.5&&k<77.5){
    if(k==71.0){ float on=max(step(0.3,uNight),uTint2.r); c=mix(c*0.80,vec3(1.0,0.96,0.86),on); glow=0.30+0.70*on; gloss=0.8; }
    else if(k==72.0){ float on=max(0.42*step(0.3,uNight),uTint2.g); c=mix(c,vec3(1.0,0.11,0.06),on); glow=0.18+0.82*on; gloss=0.7; }
    else if(k<74.5){ float b=uTint2.b; float on=k==73.0?step(0.2,b)*step(b,0.6):step(0.6,b); c=mix(c*0.62,vec3(1.0,0.56,0.08),on); glow=0.1+0.9*on; gloss=0.5; }
    else if(k==75.0){ c*=0.94+0.10*vn(vP.xz*21.0+vP.y*17.0)*fine; glow=vC.a<254.5?vC.a/255.0*max(0.30,uNight):0.0; }
    else if(k==76.0){ c=texture2D(uTex,uBoard.xy+vT.xy,-1.0).rgb; glow=0.55*uNight; }
    else { c=texture2D(uTex,uBoard.zw+vT.xy,-1.0).rgb*1.25; glow=1.0; } }
  else if(k==10.0||k==84.0){ // asphalt: grit, tar seams, mended squares, oil, manholes; 84 is the paint worn off it
    vec4 a=nz(g*0.021); vec4 b=nz(rot(g)*0.17); float gr=mix(dt(g*0.55).g,dt(rot(g)*0.83).g,0.45); vec3 as=mix(vec3(dot(c,vec3(0.333))),c,0.5)*0.49; if(k==84.0) as=vec3(0.178,0.182,0.187);
    as*=(0.80+0.24*a.r+0.16*b.g)*mix(1.0,0.35+1.3*gr,0.35+0.65*fine); vec2 pq=g*0.115+0.35*a.g; vec2 pc=floor(pq); float ph=h1(pc+0.5); vec2 pf=abs(fract(pq)-0.5); vec2 ps=vec2(0.20+0.24*ph,0.42-0.2*fract(ph*7.0)); float bx=max(pf.x-ps.x,pf.y-ps.y); if(ph>0.80){ as*=1.0-0.17*step(bx,0.0); as*=1.0-0.45*seam(abs(bx)*8.7,0.022,px)*fine; }
    float cr=abs(nz(g*0.043+0.31).g-0.5)*3.4; float cz=smoothstep(0.52,0.72,b.r*0.6+a.b*0.4); as*=1.0-0.55*cz*seam(cr,0.010,0.008+px*0.6)*fine; as*=1.0-0.35*smoothstep(0.88,0.97,b.b)*smoothstep(0.5,0.9,a.a); as=mix(as,as*vec3(1.16,1.10,1.0)+0.012,smoothstep(0.55,0.9,a.b));
    if(k==84.0){ float wr=smoothstep(0.60,0.92,0.45*b.g+0.33*b.r+0.45*(1.0-gr)); c=mix(c*(0.46+0.14*gr+0.10*a.g),as,wr); } else { c=as; vec2 mh=fract(g*0.083)-0.5; float mr=length(mh)*12.0; if(h1(floor(g*0.083))>0.62&&mr<0.52&&uFine>-0.5){ vec2 mq=abs(fract((mr<0.36?rot(g):g)*13.0)-0.5); c=mr<0.42?vec3(0.115,0.112,0.11)*(0.75+0.7*step(0.24,max(mq.x,mq.y))*fine):as*0.72; c*=1.0-0.6*seam(abs(mr-0.42),0.012,px); } }
    gloss=0.10+uWet*0.6; }
  else if(k==11.0||k==12.0){ // paving: slabs, interlocking stones laid crosswise, small squares, long slabs; which one is told by the style, else by the colour
    vec4 a=nz(g*0.017+0.2); vec4 b=nz(rot(g)*0.23); vec3 kc=floor(vC.rgb*255.0+0.5); float ty=vC.a<249.5?floor(vC.a+0.5):k==12.0?(kc.r>170.0?1.0:4.0):floor(h1(kc.rg)*3.99); float gr=dt(g*0.9).g; vec4 p=pave(g,ty,px); float far=clamp(1.25-px*(ty<0.5||ty>2.5&&ty<3.5?3.5:9.0),0.0,1.0);
    c=mix(vec3(dot(c,vec3(0.333))),c,ty>3.5?0.55:0.80)*(ty>3.5?0.54:0.55); float r=p.y; c*=1.0+(0.20*(r-0.5)+0.10*step(0.93,fract(r*13.0))-0.13*step(0.94,fract(r*29.0)))*far;
    if(ty>0.5&&ty<1.5){ c=mix(c,c*vec3(1.16,0.80,0.70),0.75*smoothstep(0.42,0.52,nz(floor(g*0.25)*0.13).r)*0.6); } else if(ty>1.5&&ty<2.5){ vec2 w=mod(floor(g*5.0),8.0); if(w.x<1.0||w.y<1.0) c*=mix(vec3(1.0),vec3(0.86,0.74,0.68),far); } else if(ty>3.5){ c*=mix(vec3(1.0),mix(vec3(1.10,0.98,0.90),vec3(0.88,0.94,1.0),fract(r*7.0)),far); }
    if(ty>3.5) N=normalize(N+vec3(p.zw*0.55*far*fine,0.0)); else N=normalize(N+vec3((h1(vec2(r,1.0))-0.5)*0.05,(h1(vec2(r,2.0))-0.5)*0.05,0.0)*far*fine);
    c*=mix(1.0,0.62+0.76*gr,0.25+0.45*fine); c*=0.80+0.22*a.r+0.14*b.g; c*=1.0-0.22*smoothstep(0.80,0.96,b.r)*b.a; float jn=p.x*mix(0.50,1.0,fine); vec3 jc=mix(vec3(0.115,0.105,0.088),vec3(0.10,0.135,0.055),smoothstep(0.62,0.85,a.g*0.6+b.b*0.4)); c=mix(c,jc,jn*0.82);
    if(ty<0.5||ty>2.5&&ty<3.5){ float cr=abs(nz(g*0.11).g-0.5)*1.6; c*=1.0-0.45*step(0.86,fract(r*5.0))*seam(cr,0.003,0.002+px)*fine; }
    vec2 lc=floor(g*1.1); float lh=h1(lc); if(fine>0.25&&lh>0.955){ vec2 lf=(fract(g*1.1)-0.5-0.6*vec2(fract(lh*91.0)-0.5,fract(lh*57.0)-0.5)); float la=lh*400.0; lf=vec2(lf.x*cos(la)-lf.y*sin(la),lf.x*sin(la)+lf.y*cos(la)); if(length(lf*vec2(1.0,1.9)+vec2(0.0,lf.x*lf.x*8.0))<0.045) c=mix(vec3(0.32,0.22,0.07),vec3(0.20,0.23,0.07),fract(lh*300.0))*(0.8+0.4*step(0.0,lf.y)); }
    gloss=(ty>3.5?0.10:0.05)+uWet*0.4; }
  else if(k==13.0||k==28.0){ // lawn, or open ground where grass takes hold by itself
    vec4 a=nz(g*0.0117); vec4 b=nz(rot(g)*0.083); vec4 s=nz(g*0.47); float gr=mix(dt(g*0.83).r,dt(rot(g)*0.61+0.4).r,smoothstep(0.35,0.65,s.r)); float cm=0.6*dt(rot(g)*0.62).a+0.4*dt(g*0.17).a; vec3 so=mix(vec3(0.200,0.158,0.112),vec3(0.272,0.232,0.172),a.g)*(0.50+1.0*cm);
    float bare=k==13.0?smoothstep(0.84,0.97,0.55*b.a+0.25*s.g+0.30*a.b):1.0-smoothstep(0.34,0.58,0.55*a.r+0.30*b.r+0.25*s.g); if(k==28.0&&uIn<0.5) so=mix(so,so*(0.6+0.8*dt(g*0.44).b)*vec3(1.05,1.04,1.02),0.6*b.g); if(k==28.0&&uIn>0.5){ bare=1.0; so=c*(0.6+0.8*cm); }
    vec3 l=turf(a,b)*mix(1.0,0.22+1.56*gr,0.45+0.55*fine)*(0.80+0.40*s.g)*(1.0-0.20*smoothstep(22.0,8.0,d)); l=mix(l,l*vec3(1.45,1.22,0.80),0.30*smoothstep(0.45,0.9,s.b)*gr); c=mix(l,so,clamp(bare*(0.55+0.9*(1.0-gr)),0.0,1.0));
    vec2 q=g*2.4; vec2 cl=fract(q)-0.5; float ch=h1(floor(q)); if(fine>0.2&&ch>0.86&&b.b>0.55){ cl+=0.4*vec2(fract(ch*77.0)-0.5,fract(ch*33.0)-0.5); float an=atan(cl.y,cl.x)+ch*40.0; float rr=length(cl)/(0.060+0.030*abs(cos(an*1.5))); if(rr<1.0) c=mix(c,vec3(0.10,0.235,0.075)*(0.7+0.6*rr),(1.0-bare)*fine); } else if(fine>0.2&&ch<0.030){ float an=ch*900.0; vec2 lf=vec2(cl.x*cos(an)-cl.y*sin(an),cl.x*sin(an)+cl.y*cos(an)); if(length(lf*vec2(1.0,1.9))<0.10) c=mix(vec3(0.33,0.22,0.07),vec3(0.24,0.14,0.05),fract(ch*400.0))*(0.8+0.4*step(0.0,lf.y)); } }
  else if(k==80.0||k==88.0||k==81.0||k==83.0){ // 80 ploughed land, 88 what grows on it (its colour is the corner's), 81 bare soil, 83 gravel; the style turns the rows
    vec4 a=nz(g*0.0117); vec4 b=nz(rot(g)*0.083); float cm=mix(dt(g*0.63).a,dt(rot(g)*0.27).a,0.4); vec3 so=mix(vec3(0.178,0.140,0.104),vec3(0.262,0.218,0.165),0.6*a.r+0.4*b.g)*(0.42+1.16*cm);
    if(k==83.0){ float st=mix(dt(g*0.75).b,dt(rot(g)*1.3).b,0.35); c=mix(vec3(dot(c,vec3(0.333))),c,0.6)*0.60*mix(1.0,0.25+1.5*st,0.4+0.6*fine)*(0.82+0.30*a.r+0.10*b.g); c=mix(c,so,0.55*smoothstep(0.62,0.9,b.r)); }
    else if(k==81.0) c=mix(so,so*(0.5+dt(g*0.6).b),0.4*b.b)*mix(vec3(1.0),c*2.6,0.35);
    else { float an=vC.a/255.0*3.14159; float x=dot(g,vec2(cos(an),sin(an)))+0.05*(b.a-0.5); float y=dot(g,vec2(-sin(an),cos(an))); float sp=k==80.0?0.34:0.30; float w=x/sp; float fr=clamp(1.15-px/sp*3.6,0.0,1.0)*(1.0-smoothstep(18.0,46.0,d)); float ro=0.5+0.5*cos(w*6.2832); if(k==80.0){ c=so*mix(vec3(1.0),c*2.6,0.30)*mix(1.0,0.80+0.32*ro*(0.6+0.8*cm),fr); N=normalize(N+vec3(cos(an),sin(an),0.0)*sin(w*6.2832)*0.20*fr); c=mix(c,c*vec3(0.86,1.12,0.66)+vec3(0.0,0.018,0.0),smoothstep(0.80,0.95,b.b)); }
      else { float pl=smoothstep(0.18,0.62,ro*0.75+0.5*dt(vec2(x,y)*0.7).r+0.20*(b.g-0.5)); vec3 gc=c*0.62*(0.35+1.3*dt(vec2(y*0.42,x*0.8)).r)*(0.78+0.44*a.r)*(0.86+0.28*b.r); c=mix(mix(so*0.8,gc,0.72),mix(so*0.62,gc,pl),fr); } float tr=abs(fract(x/18.0)-0.5)*18.0; tr=min(abs(tr-0.9),abs(tr-0.0+0.0)+1.8); c=mix(c,so*0.8,seam(tr,0.16,px)*0.75); } }
  else if(k==82.0||k==22.0){ // sand: wind ripples, footmarks, a shell here and there; 22 is also the soft floor of a playground
    vec4 a=nz(g*0.02); vec4 b=nz(rot(g)*0.19); float gn=dt(g*0.8).a; float sd=step(0.45,c.b)*step(c.b,c.g)*step(c.g,c.r); if(k==82.0) sd=1.0; float rp=sin((g.x*0.86+g.y*0.5)*24.0+9.0*b.r+14.0*a.r); float am=sd*smoothstep(0.35,0.7,a.g)*clamp(1.2-px*14.0,0.0,1.0); c=mix(c*0.62,c*vec3(0.375,0.340,0.285)/max(0.55,dot(c,vec3(0.36))),sd*0.55); c*=(0.84+0.20*a.r+0.12*b.g)*mix(1.0,0.72+0.56*gn,0.3+0.7*fine)*(1.0+0.07*rp*am); N=normalize(N+vec3(0.86,0.5,0.0)*cos((g.x*0.86+g.y*0.5)*24.0+9.0*b.r+14.0*a.r)*0.16*am);
    c*=1.0-0.16*sd*smoothstep(0.80,0.95,b.b); vec2 sc=floor(g*1.7); float sh=h1(sc); if(sd>0.5&&fine>0.3&&sh>0.95){ vec2 f=fract(g*1.7)-0.5-0.5*vec2(fract(sh*83.0)-0.5,fract(sh*47.0)-0.5); if(length(f*vec2(1.0,1.4))<0.035+0.03*fract(sh*200.0)) c=mix(vec3(0.62,0.58,0.52),vec3(0.36,0.33,0.30),fract(sh*500.0)); } gloss=0.02; }
  else if(k==14.0){ vec2 q=g*0.35; float t=uTime*0.55; float e=0.12; float a=vn(q+t*0.7)+0.5*vn(q*2.3-t)+0.25*vn(q*5.1+t*1.6); float ax=vn(q+vec2(e,0.0)+t*0.7)+0.5*vn((q+vec2(e,0.0))*2.3-t)+0.25*vn((q+vec2(e,0.0))*5.1+t*1.6); float ay=vn(q+vec2(0.0,e)+t*0.7)+0.5*vn((q+vec2(0.0,e))*2.3-t)+0.25*vn((q+vec2(0.0,e))*5.1+t*1.6);
    float s=0.9/(1.0+d*0.012); N=normalize(vec3((a-ax)*s,(a-ay)*s,1.0)); vec3 rf=reflect(-V,N); vec3 sk=sky(vec3(rf.xy,abs(rf.z))); float fr=0.04+0.96*pow(1.0-max(0.0,dot(N,V)),5.0); vec3 body=mix(vec3(0.02,0.10,0.15),vec3(0.07,0.27,0.31),0.35+0.4*a*0.5)*(1.0-0.85*uNight); c=mix(body,sk,clamp(fr,0.0,0.92)); c+=uSunC*pow(max(0.0,dot(rf,uSun)),220.0)*1.4; c+=vec3(0.75)*smoothstep(1.32,1.5,a)*0.35*(1.0-uNight)*fine;
    float fg=d/uFog; fg=clamp(1.0-exp(-3.2*fg*fg*fg-0.22*fg),0.0,1.0); gl_FragColor=vec4(film(mix(c,air(vec3(-V.xy,0.0)),fg)),0.0); return; }
  else if(k==16.0){ vec2 q=vec2(vT.x*0.62,vT.y*1.1); vec2 f=abs(fract(q)-0.5); c*=1.0-0.30*smoothstep(0.485,0.5,max(f.x,f.y))*fine; vec3 rf=reflect(-V,N); vec3 sk=skyc(vec3(rf.xy,abs(rf.z))); c=mix(c,mix(vec3(dot(sk,vec3(0.33))),sk,0.45),0.14); gloss=0.3; }
  else if(k==17.0){ float a=fract(vT.x*3.4); float b=fract(vT.y*2.6+0.5*mod(floor(vT.x*3.4),2.0)*0.0); c*=0.62+0.5*sin(a*3.1416); c*=1.0-0.30*smoothstep(0.86,1.0,b); c*=0.86+0.26*h1(floor(vec2(vT.x*3.4,vT.y*2.6))); }
  else if(k==118.0){ float rg=vn(vec2(vT.x*9.0+2.2*vn(vec2(vT.x*2.0,vT.y*1.7)),vT.y*2.3)); float sm=vn(vec2(vT.x*31.0,vT.y*11.0)); float a=nz(vP.xy*0.9+vP.zz*0.31).r; c*=0.46+0.62*smoothstep(0.22,0.72,rg)+0.16*(sm-0.5)*fine; c=mix(c,vec3(dot(c,vec3(0.33)))*vec3(1.10,1.06,0.96)*1.18,0.45*smoothstep(0.50,0.75,a)); c=mix(c,c*vec3(0.80,1.02,0.66),0.5*smoothstep(1.4,0.1,vP.z-vG)); }
  else if(k==18.0){ float a=vn(vec2(vT.x*2.0,vT.y*26.0+vT.x*0.7)); c*=0.78+0.36*a; float jo=fract(vT.y*5.5); c*=1.0-0.25*seam(min(jo,1.0-jo),0.0175,dots.y*5.5+0.004)*fine; gloss=0.12; }
  else if(k==19.0){ vec2 q=vT.xy; vec2 m=abs(q-0.5)*2.0; float e=max(m.x,m.y); vec3 a=c; vec3 b=vec3(0.86,0.76,0.56); vec3 z=c*0.45; float dm=abs(fract(q.x*5.0)-0.5)+abs(fract(q.y*7.0)-0.5); c=mix(a,b,step(dm,0.22)); c=mix(c,z,step(0.22,dm)*step(dm,0.30)); float md=length((q-0.5)*vec2(1.5,2.0)); c=mix(c,z,step(md,0.42)); c=mix(c,b,step(md,0.38)*step(0.33,md)); c=mix(c,a*1.15,step(md,0.33)); if(e>0.78) c=mix(b,z,step(0.5,fract((m.x>m.y?q.y:q.x)*16.0))); if(e>0.93) c=a*0.7; c*=0.88+0.22*h1(floor(q*150.0)); }
  else if(k==23.0){ vec2 q=vec2(vT.x*1.1+floor(vT.y*7.0)*0.37,vT.y*7.0); vec2 i=floor(q); c*=0.80+0.28*h1(i); c*=0.9+0.14*vn(vec2(q.x*2.0,q.y*9.0)); vec2 f=fract(q); vec2 m=min(f,1.0-f); c*=1.0-0.4*seam(m.y,0.025,dots.y*7.0+0.004)-0.3*seam(m.x,0.0075,dots.x*1.1+0.002); gloss=0.25; }
  else if(k==24.0){ // what lies outside: the sky, hills far off, the town with its windows, the crowns of trees, grass and a street
    vec3 dr=-V; float az=atan(dr.x,dr.y); float el=dr.z; float dl=1.0-0.82*uNight; vec3 air=sqrt(uLow)*0.62; c=skyc(vec3(dr.xy,max(el,0.0))); float hl=0.035+0.05*vn(vec2(az*4.0,3.0)); if(el<hl) c=mix(vec3(0.33,0.40,0.40)*dl,air,0.55);
    float b1=az*17.0; float bi=floor(b1); float bh=-0.015+0.085*h1(vec2(bi,7.0))*step(0.25,h1(vec2(bi,2.0))); if(el<bh){ vec3 wall=mix(vec3(0.74,0.66,0.55),vec3(0.62,0.46,0.38),h1(vec2(bi,4.0))); wall=mix(wall,vec3(0.70,0.72,0.72),step(0.7,h1(vec2(bi,5.0)))); vec2 g=vec2(fract(b1)*5.0,(bh-el)*95.0); vec2 f=fract(g); float w=step(0.28,f.x)*step(f.x,0.72)*step(0.35,f.y)*step(f.y,0.85); vec3 pane=mix(vec3(0.24,0.29,0.33),vec3(1.0,0.78,0.42)*step(0.45,h1(floor(g)+bi)),uNight); c=mix(mix(wall*dl,pane,w),air,0.22); if(bh-el<0.006) c=vec3(0.50,0.27,0.20)*dl; }
    float th=-0.045+0.050*vn(vec2(az*26.0,1.0))+0.018*vn(vec2(az*90.0,5.0)); if(el<th) c=mix(vec3(0.16,0.27,0.12),vec3(0.34,0.44,0.18),vn(vec2(az*70.0,el*160.0)))*dl; if(el<-0.105){ c=mix(vec3(0.30,0.40,0.18),vec3(0.38,0.47,0.22),vn(vec2(az*30.0,el*60.0)))*dl; if(el<-0.17&&el>-0.24) c=vec3(0.27,0.28,0.29)*dl*(1.0+0.8*step(abs(el+0.205),0.002)*step(0.5,fract(az*22.0))); else if(el<-0.155&&el>-0.255) c=vec3(0.60,0.57,0.52)*dl; } glow=1.0; }
  else if(k==25.0){ float a=fract(vT.x*7.5); if(d<60.0&&!(a<0.16||vT.y<0.06||vT.y>0.93)) discard; if(d>=60.0&&vT.y<0.72) discard; }
  else if(k>90.5&&k<105.5){ // old and great buildings
    bool lit=vC.a>199.0&&vC.a<201.0; float w=clamp(1.0-d/160.0,0.0,1.0); vec3 rf=reflect(-V,N); float fl=0.0;
    if(k==91.0||k==92.0){ float old=vn(vec2(vT.x*0.31,vT.y*0.17)); vec2 q=vec2(vT.x/0.98,vT.y/0.44); float brick=0.0; if(k==92.0){ float pr=fract(vT.y/1.25); brick=step(0.56,pr); q=brick>0.5?vec2(vT.x/0.34,vT.y/1.25/0.11):vec2(vT.x/0.72,vT.y/0.35); }
      float rw=floor(q.y); q.x+=0.5*mod(rw,2.0)+0.21*h1(vec2(rw,3.0)); vec2 id=floor(q); vec2 f=abs(fract(q)-0.5); float r=h1(id+0.7); if(k==92.0) c=mix(mix(c,vec3(0.80,0.76,0.68),0.30),vec3(0.62,0.38,0.30),brick*0.48);
      c*=mix(0.97,0.86+0.22*r,0.35+0.65*w); c=mix(c,c*vec3(1.05,0.98,0.87),0.6*h1(id+4.0)); float up=fract(q.y)-0.5; float ed=smoothstep(0.33,0.44,abs(up))*(1.0-smoothstep(0.44,0.47,abs(up))); c*=1.0+(up>0.0?0.20:-0.22)*ed*w*fine; c*=0.90+0.20*vn(q*vec2(2.6,1.9)+r*17.0); float jt=smoothstep(brick>0.5?0.40:0.455,0.5,f.y)+smoothstep(0.47,0.5,f.x); c=mix(c,brick>0.5?vec3(0.70,0.66,0.60):c*0.58,min(1.0,jt)*0.75*w);
      c*=0.84+0.26*old; c*=1.0-0.16*smoothstep(0.45,0.9,vn(vec2(vT.x*1.9,vT.y*0.13))); c*=0.93+0.14*vn(vT.xy*9.0)*fine; fl=1.0; }
    else if(k==93.0){ c*=0.94+0.09*vn(vec2(vT.x*0.7,vT.y*0.35)); c*=1.0-0.07*smoothstep(0.55,0.95,vn(vec2(vT.x*3.1,vT.y*0.2))); gloss=0.12; fl=1.0; }
    else if(k==94.0){ float f=abs(fract(vT.x)-0.5); c*=0.88+0.20*vn(vec2(floor(vT.x)*3.7,vT.y*0.5)); c*=1.0-0.34*smoothstep(0.40,0.5,f)*(0.35+0.65*w); c*=1.0-0.18*smoothstep(0.46,0.5,abs(fract(vT.y/1.9+0.5*mod(floor(vT.x),2.0))-0.5))*w; rfl=sky(vec3(rf.xy,abs(rf.z))); rfa=0.10; gloss=0.35; fl=0.55; }
    else if(k==95.0){ rfl=sky(vec3(rf.xy,abs(rf.z)))*c*1.7; rfa=0.45; gloss=1.2; fl=1.2; }
    else if(k==96.0){ vec2 q=vT.xy*vec2(2.6,2.6); vec2 f=fract(q)-0.5; float o=length(f); if(d<90.0){ if(o<0.34&&o>0.12&&abs(f.x)>0.05&&abs(f.y)>0.05) discard; } else c*=0.8; fl=1.0; }
    else if(k==97.0){ vec2 f=vec2(vT.x,fract(vT.y)); float t=0.035+d*0.000022; float a=min(abs(f.x-f.y),abs(1.0-f.x-f.y)); vec2 q=fract(f*5.0); float b=min(abs(q.x-q.y),abs(1.0-q.x-q.y)); float e=min(min(f.x,1.0-f.x),min(f.y,1.0-f.y)); if(a>t&&e>t*1.3&&(b>0.10||a>0.16&&e>0.12)) discard; fl=1.7; }
    else if(k==98.0) fl=1.7;
    else if(k==99.0){ vec2 q=vT.xy*vec2(3.2,3.2); vec2 f=abs(fract(q)-0.5); float bar=step(0.42,max(f.x,f.y)); float r=h1(floor(vP.xy*0.23)+floor(vP.z*0.2)); vec3 sk=skyc(vec3(rf.xy,abs(rf.z)+0.05)); c=mix(c*0.55,sk*0.7,0.35*(1.0-uNight)); c=mix(c,vec3(1.0,0.74,0.42)*(0.75+0.25*vn(vT.xy*2.0)),uNight*step(0.25,r)); glow=uNight*0.95*step(0.25,r); c*=1.0-0.62*bar*clamp(1.3-d/70.0,0.0,1.0); }
    else if(k==100.0){ glow=0.12+0.88*uNight; }
    else if(k==101.0){ c*=0.82+0.30*vn(vec2(vT.x*2.3,vT.y*0.5)); c=mix(c,vec3(0.30,0.36,0.30),0.34*smoothstep(0.6,0.95,vn(vec2(vT.x*5.0,vT.y*0.35)))); fl=0.75; }
    else if(k==102.0){ vec2 q=vT.xy*vec2(3.4,2.6); vec2 i=floor(q); vec2 f=fract(q)-0.5; float r=h1(i); float o=r<0.35?abs(length(f)-0.26):r<0.7?abs(f.x+f.y*(r-0.5)*3.0):abs(max(abs(f.x),abs(f.y))-0.28); c*=1.0-0.38*smoothstep(0.11,0.04,o)*clamp(1.4-d/60.0,0.0,1.0); c*=0.90+0.14*vn(vT.xy*1.3); fl=1.0; }
    else if(k==103.0){ c=mix(c,vec3(1.0,0.72,0.25),0.6)*(0.9+0.2*vn(vec2(vP.z*1.4-uTime*2.0,vT.x*3.0))); rfl=sky(vec3(rf.xy,abs(rf.z)))*c*1.5; rfa=0.35*(1.0-uNight); glow=0.95*uNight; gloss=1.0; }
    else if(k==104.0){ vec2 p=vec2(vT.x*1.5,vT.y); float cr=step(length(p-vec2(0.5,0.5)),0.25)*step(0.2,length(p-vec2(0.5625,0.5))); vec2 q=p-vec2(0.8208,0.5); float an=atan(q.y,-q.x); float se=1.25664; float aa=abs(mod(an+se*0.5,se)-se*0.5); float rr=length(q); float st=step(rr*cos(aa)+rr*sin(aa)*3.0777*0.325,0.125); if(rr>0.125) st=0.0; c=mix(c,vec3(0.96),max(cr,st)); c*=0.86+0.20*sin(vT.x*7.0-uTime*4.0); glow=0.25*uNight; }
    else { vec2 f=fract(vT.xy*vec2(0.42,0.40)); float in1=step(0.14,f.x)*step(f.x,0.86)*step(0.2,f.y)*step(f.y,0.86); vec3 sk=skyc(vec3(rf.xy,abs(rf.z)+0.05)); c=mix(c,mix(vec3(0.10,0.11,0.12),sk,0.4),in1); c=mix(c,vec3(1.0,0.80,0.5),in1*uNight*0.9); glow=in1*uNight*0.9; fl=0.8*(1.0-in1); }
    if(lit&&fl>0.0){ float up=0.55+0.45*exp(-max(0.0,vP.z-vG)/45.0); vec3 fc2=k==97.0||k==98.0?vec3(1.0,0.70,0.30):vec3(1.0,0.80,0.52); c*=mix(vec3(1.0),fc2*(k==97.0||k==98.0?2.0:1.0),uNight*0.85); glow=max(glow,uNight*min(1.0,0.50*fl)*up*(0.72+0.28*max(0.0,1.0-abs(N.z)))); if(k==97.0||k==98.0){ float sp=step(0.88,fract(uTime/240.0+0.9)); vec3 ic=floor(vP*0.5); float z=h1(ic.xy+ic.z*7.0+floor(uTime*9.0)); if(sp>0.5&&uNight>0.5&&z>0.965){ c=vec3(1.0); glow=1.0; } } } }
  else if(k==112.0){ float v=fract(vT.y*2.5-uTime*3.125); c*=0.55+0.55*smoothstep(0.02,0.16,v); c*=0.80+0.20*step(0.5,fract(vT.x*18.0)); c=mix(c,vec3(0.85,0.70,0.12),step(0.90,v)*0.8); gloss=0.4; }
  else if(k==111.0){ vec3 p=vP*1.6; vec3 w=abs(N); w/=w.x+w.y+w.z; float a=vn(p.yz)*w.x+vn(p.xz)*w.y+vn(p.xy)*w.z; float b=vn(p.yz*4.3)*w.x+vn(p.xz*4.3)*w.y+vn(p.xy*4.3)*w.z; float e=vn(p.yz*15.0)*w.x+vn(p.xz*15.0)*w.y+vn(p.xy*15.0)*w.z;
    c*=0.62+0.42*a+0.24*b+0.16*(e-0.5)*fine; c=mix(c,c*vec3(1.16,1.02,0.80),smoothstep(0.45,0.8,a)*0.6); float ly=vn(vec2(dot(vP.xy,vec2(0.35,0.2))+a*0.7,vP.z*7.0+a*2.0)); c*=0.86+0.24*ly; c*=1.0-0.35*smoothstep(0.30,0.12,e*b*2.0)*fine; c=mix(c,vec3(0.72,0.73,0.62),smoothstep(0.70,0.84,b)*step(0.3,N.z)*0.5);
    float h=vP.z-vG; float wetl=smoothstep(0.34,0.12,h+0.12*(a-0.5)); c=mix(c,mix(vec3(0.13,0.16,0.09),vec3(0.20,0.25,0.10),b),wetl*0.75); c*=1.0-0.25*wetl; gloss=0.08+0.8*wetl; shine=0.4*wetl; N=normalize(N+0.30*vec3(b-0.5,e-0.5,a-0.5)); }
  else if(k>105.5&&k<110.5){
    if(k==106.0){ float st=floor(vC.a+0.5); float ln=floor(st/10.0); bool rail=mod(st,10.0)>0.5; float ax=abs(vT.x); c*=0.90+0.13*vn(vT.xy*vec2(1.3,0.25))+0.05*vn(vT.xy*7.0)*fine; float in0=rail?6.2:1.1; float q=(ax-in0)/3.6; float aa=0.05+d*0.0016; float vis=clamp(0.16/aa,0.0,1.0); float dash=step(fract(vT.y/12.0),0.42); float at=abs(fract(q+0.5)-0.5)*3.6; float id=floor(q+0.5); float l=smoothstep(0.09+aa,0.05,at)*vis; if(id>0.5&&id<ln-0.5) c=mix(c,vec3(0.90),l*dash); if(abs(id)<0.5||abs(id-ln)<0.5) c=mix(c,abs(id)<0.5&&!rail?vec3(0.92,0.76,0.25):vec3(0.90),l);
      if(ax<in0-0.6){ c=rail?vec3(0.40,0.38,0.35)*(0.85+0.3*vn(vT.xy*3.0)):vec3(0.66,0.67,0.67); if(rail){ float r=abs(abs(ax-3.0)-0.72); c=mix(c,vec3(0.62,0.64,0.66),smoothstep(0.10+aa,0.04,r)*vis); c*=1.0-0.3*step(fract(vT.y*1.6),0.35)*step(abs(ax-3.0),1.2)*fine; } }
      c+=vec3(1.0,0.82,0.52)*c*uNight*(1.1*exp(-pow(abs(fract(vT.y/36.0)-0.5)*3.2,2.0))+0.5); glow=uNight*0.35; gloss=0.12; }
    else if(k==107.0){ c*=0.95+0.07*vn(vT.xy*0.6); gloss=0.35; }
    else if(k==108.0){ float st=floor(vC.a+0.5); vec3 f=c; c=st>1.5?vec3(0.72,0.09,0.08):st>0.5?vec3(0.88,0.88,0.86):vec3(0.60,0.63,0.65); c*=0.94+0.08*vn(vP.xz*0.15)-0.10*step(0.975,fract(vP.z/9.0))*clamp(1.4-d/500.0,0.0,1.0); gloss=0.25; c=mix(c,f*(0.62+0.38*vn(vec2(vP.z*0.05,uTime*0.15))),uNight*0.88); glow=uNight*(0.95-0.30*fract(vP.z/70.0)); }
    else if(k==109.0){ vec3 f=c; c=vec3(0.66,0.69,0.71); gloss=0.3; float q=fract((vP.x+vP.y+vP.z)*0.42); float led=mix(smoothstep(0.16,0.05,abs(q-0.5)),0.22,clamp(d/160.0,0.0,1.0)); c=mix(c,vec3(0.030,0.034,0.042)+mix(f,vec3(dot(f,vec3(0.33))),0.35)*led*0.85,uNight); glow=uNight*(0.25+0.6*led); }
    else { float w=clamp(1.0-d/110.0,0.0,1.0); float f=fract(vT.y/0.19); c*=0.95+0.10*h1(vec2(floor(vT.y/0.19),floor(vT.x/2.6)))*w; c*=1.0-0.30*smoothstep(0.80,1.0,f)*w; c*=0.84+0.30*nz(vT.xy*vec2(0.035,0.11)).r; c=mix(c,c*vec3(1.0,0.80,0.55)*1.2,uNight*0.5); glow=uNight*0.16; gloss=0.06; } }
  else if(k==26.0){ vec2 q=vec2(vT.x*4.4,vT.y*13.0); q.x+=mod(floor(q.y),2.0)*0.5; vec2 f=fract(q); c*=0.78+0.34*h1(floor(q)); if(f.y<0.13||f.x<0.05) c=mix(c,vec3(0.76,0.73,0.67),0.7*fine); }
  else if(k==27.0){ vec2 q=vT.xy*1.7; vec2 f=fract(q); c*=0.93+0.09*h1(floor(q)); vec2 m=min(f,1.0-f); c*=1.0-0.24*max(seam(m.x,0.0175,dots.x*1.7+0.003),seam(m.y,0.0175,dots.y*1.7+0.003)); gloss=0.45; }
  else if(k==30.0){ float sty=floor(vC.a+0.5); vec2 q=vT.xy; if(sty<1.5){ c*=0.94+0.12*step(0.5,fract(q.x*4.0)); c=mix(c,vec3(0.93,0.90,0.84),step(fract(q.x*4.0),0.05)*0.7); } else if(sty<2.5){ vec2 p=q*vec2(2.6,2.2); p.x+=mod(floor(p.y),2.0)*0.5; vec2 f=fract(p)-0.5; float a=atan(f.y,f.x); float l=length(f); float o=smoothstep(0.03,0.0,abs(l-0.26-0.09*cos(a*4.0)))+smoothstep(0.09,0.06,l); c=mix(c,c*0.72+0.06,o*0.65); } else if(sty<3.5){ if(q.y<1.02){ float pn=abs(fract(q.x*1.6)-0.5); c=vec3(0.93,0.91,0.87)*(1.0-0.16*step(0.42,pn)*step(pn,0.45)); c*=1.0-0.18*step(0.96,q.y); } } else if(sty<4.5){ vec2 p=q*vec2(5.0,5.0); vec2 f=fract(p)-0.5; float r=h1(floor(p)); c=mix(c,mix(vec3(0.55,0.66,0.45),vec3(0.80,0.52,0.48),r),step(length(f-vec2(r-0.5,0.2)*0.5),0.11+0.06*r)*0.7); } else { vec2 p=vec2(q.x+q.y,q.x-q.y)*3.0; vec2 f=abs(fract(p)-0.5); c*=1.0-0.14*step(0.455,max(f.x,f.y)); c=mix(c,vec3(0.93,0.88,0.74),step(length(fract(p+0.5)-0.5),0.075)*0.8); } c*=0.95+0.07*vn(q*1.4); }
  else if(k==1.0&&vC.a>59.5&&vC.a<60.5){ // raw concrete: the boards it was cast between, their grain, the joints of the panels and the holes of the ties, streaks of rain
    float al=dot(vP.xy,vec2(-N.y,N.x)); vec2 q=abs(N.z)<0.5?vec2(al,vP.z):vP.xy; float bd=q.y*8.5; float fr=clamp(1.5-px*9.0,0.0,1.0); c=mix(vec3(dot(c,vec3(0.33))),c,0.55)*(uIn>0.5?1.20:0.80); c*=0.90+0.16*nz(q*0.11).r; c*=1.0+fr*(0.13*(h1(vec2(floor(bd),floor(q.x/2.4)))-0.5)+0.09*(vn(vec2(q.x*2.2,bd*3.0))-0.5)-0.16*smoothstep(0.90,0.97,fract(bd)));
    vec2 pn=vec2(q.x/2.4,q.y/1.2); vec2 pf=abs(fract(pn)-0.5); c*=1.0-0.28*fine*smoothstep(0.488,0.496,max(pf.x,pf.y)); vec2 ti=(abs(fract(pn*vec2(2.0,1.0))-0.5)-vec2(0.0,0.24))*vec2(1.2,1.2); c*=1.0-0.5*fine*smoothstep(0.024,0.014,length(ti)); if(uIn<0.5&&abs(N.z)<0.5) c*=1.0-0.20*smoothstep(0.52,0.80,nz(vec2(q.x*0.8,q.y*0.05)).g); }
  else if(k==1.0&&uIn>0.5&&N.z>0.9&&vP.z<0.03){ float hi=max(c.r,max(c.g,c.b)); if(hi-min(c.r,min(c.g,c.b))<0.04&&hi>0.45){ // ground and polished concrete, cut into bays
      c*=0.80+0.40*nz(vP.xy*0.11).r; c*=0.90+0.20*nz(vP.xy*0.47+3.1).g; c*=0.94+0.12*nz(vP.xy*3.1).b; vec2 j=abs(fract(vP.xy/2.2)-0.5); c*=1.0-0.38*smoothstep(0.4955,0.4985,max(j.x,j.y)); gloss=0.45; }
    else { vec4 w=nz(vP.xy*4.3); c*=0.74+0.52*w.r; c*=0.92+0.16*nz(vP.xy*0.33).g; } }
  else if(k==1.0){ if(uIn>0.5) c*=0.93+0.10*vn(vec2(vT.x*1.7,vT.y*1.3)); else if(abs(N.z)<0.5) c=vC.a>60.5&&vC.a<61.5?c*(0.95+0.09*nz(vT.xy*0.047).r)*(0.90+0.10*smoothstep(0.0,0.7,vP.z-vG)):aged(c,vT.xy,vP.z-vG); else c*=0.72+0.46*nz(vP.xy*0.061).r; }
  else if(k==114.0){ // a flat roof: bare concrete, rolls of felt, silver sheet, gravel, a paved terrace or paint; water stood on all of them
    float st=floor(vC.a+0.5); float so=mod(st,6.0); float an=st*0.37; vec2 q=vec2(vP.x*cos(an)-vP.y*sin(an),vP.x*sin(an)+vP.y*cos(an)); float w=clamp(1.2-d/90.0,0.0,1.0); vec4 n=nz(q*0.043+st*0.1); vec4 n2=nz(rot(q)*0.017);
    if(so<0.5){ c=vec3(0.56,0.55,0.52); vec2 f=abs(fract(q/3.2)-0.5); c*=1.0-0.22*w*smoothstep(0.488,0.5,max(f.x,f.y)); }
    else if(so<1.5){ float r=floor(q.x); c=vec3(0.27,0.27,0.28)*(0.82+0.36*h1(vec2(r,floor((q.y+r*3.7)/7.0)))); c*=1.0-0.35*w*smoothstep(0.44,0.5,abs(fract(q.x)-0.5)); }
    else if(so<2.5){ float r=floor(q.x); c=vec3(0.52,0.53,0.54)*(0.86+0.22*h1(vec2(r,floor((q.y+r*2.3)/9.0)))); c*=1.0-0.40*w*smoothstep(0.45,0.5,abs(fract(q.x)-0.5)); }
    else if(so<3.5){ c=vec3(0.50,0.47,0.42)*(0.70+0.60*mix(0.5,dt(q*0.9).r,w)); }
    else if(so<4.5){ vec2 g2=q/0.4; vec2 f=abs(fract(g2)-0.5); c=vec3(0.56,0.40,0.32)*(0.86+0.26*h1(floor(g2))*w); c*=1.0-0.30*w*smoothstep(0.44,0.5,max(f.x,f.y)); }
    else c=mix(vec3(0.42,0.43,0.45),vec3(0.46,0.31,0.26),step(0.85,h1(vec2(st,4.0))))*(0.95+0.1*n2.r);
    c*=(0.90+0.18*n.r)*(0.90+0.20*mix(0.5,dt(q*0.35).r,w)); c=mix(c,c*vec3(0.80,0.79,0.76),0.55*smoothstep(0.52,0.80,n2.g+0.25*(n.b-0.5))); c=mix(c,vec3(0.42,0.41,0.39),0.20*smoothstep(0.55,0.85,n2.b+0.25*(n.g-0.5))); }
  else if(k==31.0){ // a stream or canal: the ground is flat, so its bed is looked for along the way one looks: the far bank first, else the water below
    vec2 A=normalize(vN.xy); vec3 r=-V; float dn=max(-r.z,0.015); float du=dot(r.xy,A); bool wild=vC.a<0.5; float D=wild?0.34:1.5; float u=vT.x+du*D/dn; N=vec3(0.0,0.0,1.0); flat1=0.0;
    if(abs(u)>vT.y&&abs(du)>0.0001){ float sd=sign(du); float t=(sd*vT.y-vT.x)/du; float dep=clamp(t*dn/D,0.0,1.0); vec3 q=vP+r*t; float al=dot(q.xy,vec2(-A.y,A.x)); N=normalize(vec3(-A*sd,wild?0.9:0.15)); float ff=clamp(1.0-(d+t)/60.0,0.0,1.0);
      if(wild){ c=mix(vec3(0.34,0.42,0.19),vec3(0.34,0.27,0.18),smoothstep(0.25,0.85,dep+0.35*(vn(vec2(al*1.3,dep*3.0))-0.5)))*(0.65+0.6*vn(vec2(al*3.1,dep*5.0))); }
      else { vec2 b=vec2(al*0.9,dep*D*2.6); b.x+=mod(floor(b.y),2.0)*0.5; vec2 f=abs(fract(b)-0.5); c=vec3(0.60,0.57,0.51)*(0.80+0.30*h1(floor(b)))*(1.0-0.35*smoothstep(0.44,0.5,max(f.x,f.y))*ff)*(0.86+0.2*vn(q.xy*2.0)); c=mix(c,vec3(0.24,0.30,0.18),0.75*smoothstep(0.62,0.95,dep)); }
      c*=1.0-0.45*dep; }
    else { vec3 q=vP+r*D/dn; float t=uTime*0.5; vec2 al=vec2(dot(q.xy,vec2(-A.y,A.x)),u); vec2 p=vec2(al.x*0.7-t,al.y*1.6); float a=vn(p)+0.5*vn(p*2.7-t); float e=vn(p+vec2(0.15,0.0))+0.5*vn((p+vec2(0.15,0.0))*2.7-t); float o=vn(p+vec2(0.0,0.15))+0.5*vn((p+vec2(0.0,0.15))*2.7-t); vec3 w=normalize(vec3((a-e)*0.9,(a-o)*0.9,1.0)); vec3 rf=reflect(r,w); rf.z=abs(rf.z); float fr=0.10+0.75*pow(1.0-max(0.0,dot(-r,w)),3.0);
      float sh=smoothstep(0.0,0.9,vT.y-abs(u)); c=mix(vec3(0.10,0.17,0.13),vec3(0.13,0.29,0.31),sh)*(0.8+0.3*a); c=mix(c,skyc(rf)*mix(0.45,1.0,sh),fr); gloss=0.7; shine=0.45; } }
#ifndef STREET
  if(uIn>0.5&&uStorey>0.0){ float st=floor((vP.z+0.004)/uStorey)+uGlowAt.x; float day=1.0-uWet; vec3 lit=c*mall(vP+N*0.02,N,day,st); float lz=mod(vP.z+0.004,uStorey);
    if(N.z>0.9&&lz<0.06){ // the polished floor carries the lamps and the shops
      vec3 rf=reflect(-V,N); float fr=0.05+0.75*pow(1.0-max(0.0,dot(V,N)),4.0); vec2 q=vP.xy+rf.xy/max(rf.z,0.05)*4.5; vec3 t; float dd; float sh=shopAt(q,st,t,dd); vec2 w=abs(vec2(min(abs(q.x-11.5),abs(q.x-32.5)),(fract((q.y-5.0)/3.2+0.5)-0.5)*3.2)); float lamp=smoothstep(0.55,0.12,max(w.x,w.y))*step(9.0,q.x)*step(q.x,35.0); vec2 q2=vP.xy+rf.xy/max(length(rf.xy),0.05)*min(14.0,1.6/max(rf.z,0.05)); vec3 t2; float d2; float s2=shopAt(q2,st,t2,d2); vec3 rl=vec3(1.0,0.92,0.78)*lamp*1.6+(d2>0.0&&q2.y>9.0?t2*s2*0.55:vec3(0.10)); lit+=rl*fr*(0.75+0.25*nz(vP.xy*0.6).r); }
    c=mix(lit,c*(k==4.0?1.25:1.35),glow); if(k==6.0&&vC.b<0.5) c*=1.0; gl_FragColor=vec4(tone(c),0.0); return; }
  if(uIn>0.5&&k==0.0&&vC.a>61.5&&vC.a<62.5&&abs(N.z)<0.5){ // boards of birch: their grain, and the joints as wide as the eye can still tell them
    float al=dot(vP.xy,vec2(-N.y,N.x)); vec2 q=vec2(al/1.25,(vP.z+0.10)/0.86); vec2 id=floor(q); float r=h1(id); c*=0.93+0.13*r; c*=0.90+0.20*vn(vec2(al*1.3+r*19.0,vP.z*26.0)); c*=0.95+0.10*nz(vec2(al*0.5+r,vP.z*2.0)).g; vec2 f=(0.5-abs(fract(q)-0.5))*vec2(1.25,0.86); float w=0.006+px*0.7; float jn=1.0-smoothstep(w*0.6,w*1.5,min(f.x,f.y)); c*=1.0-0.62*jn*min(1.0,0.012/w); }
$SKIN_LIT$METRO_LIT$HALL_LIT  if(uIn>0.5){ // indoors: lamps from above, the window's light from the side, corners darker
    // walls, columns and stone within carry the grain of the real thing, bent by its relief, or they look like plastic
    bool cut=k==5.0&&vC.b>0.97; if(glow<=0.0&&abs(N.z)<0.5&&(k==1.0||k==93.0||k==26.0||k==91.0||k==92.0)){ bool pl=k==1.0; vec3 n0=abs(N.x)>abs(N.y)?vec3(sign(N.x),0.0,0.0):vec3(0.0,sign(N.y),0.0); float pw=surf(pl?7.0:k==93.0?5.0:k==26.0?3.0:6.0,pl?1.9:2.1,n0,pc,pn); if(pw>0.0){ float lm=dot(pc,vec3(0.3333)); c*=mix(1.0,pl?clamp(0.55+0.45*lm*lm/0.60,0.76,1.10):k==93.0?clamp(0.25+0.75*lm/0.683,0.70,1.15):k==26.0?0.75+0.5*pc.r:0.55+0.45*lm/0.697,pw*0.9); N=normalize(N+(pn-n0)*(pl?0.45:k==93.0?0.10:0.50)); } if(pl){ vec2 w2=vec2(dot(vP.xy,vec2(-n0.y,n0.x)),vP.z); c*=0.96+0.07*nz(w2*0.13).r; float near=1.0-smoothstep(2.0,9.0,d); float r0=vn(w2*vec2(95.0,80.0)); float r1=vn(w2*vec2(95.0,80.0)+vec2(0.35,0.45)); c*=1.0+near*(0.05*(r0-0.5)+0.06*(r0-r1)); c*=0.95+0.10*vn(w2*vec2(2.3,1.1)); } }
    float l=0.84+0.17*N.z+0.16*N.x+0.10*N.y; if(N.z<-0.5) l=0.90; float lz=uStorey>0.0?mod(vP.z+0.004,uStorey):vP.z; if(abs(N.z)<0.3) l*=0.90+0.13*smoothstep(3.0,1.2,lz); l*=0.80+0.20*clamp((uStorey>0.0?mod(vP.z+0.004,uStorey):vP.z)/1.2,0.0,1.0); float keep=clamp(2.0-uCosy,0.0,1.0); if(uCosy>0.5) l*=((N.z<-0.5?0.96:0.72)-0.08*uWet)*keep; vec3 lit=c*l*mix(vec3(1.02,1.00,0.96),vec3(1.12,0.98,0.80),uWet); if(uRows.x>0.0) lit=(k==13.0||k==11.0)?c*mix(1.08,0.40,uWet)*(0.90+0.16*vn(vP.xy*1.7)):c*rows(vP,N); /* a court under the open sky has no lamps over it */ if(uCosy>0.5) lit+=c*c*vec3(0.20,0.175,0.14)*keep*(1.0-0.45*uWet); /* what floor and walls throw at each other */ if(uCosy>0.5) lit+=c*cosy(vP,N); if(uSunC.r>0.05&&uRay.z>0.03){ lit+=c*uSunC*beam(vP+N*0.01)*max(0.12,dot(N,uRay))*0.85; lit+=c*uSunC*0.05; } if(k==23.0||k==27.0){ vec3 rf=reflect(-V,N); lit+=vec3(0.16,0.14,0.11)*pow(max(0.0,rf.z),3.0)*gloss; } if(N.z>0.9&&lz<0.03&&k!=16.0){ float fr=pow(1.0-max(0.0,dot(V,N)),3.0); if(uRows.x>0.0){ vec3 rf=reflect(-V,N); vec2 q=vP.xy+rf.xy/max(rf.z,0.07)*uRows.w; vec2 w=abs(fract((q-uRows.yz)/uRows.x+0.5)-0.5)*uRows.x; float soft=0.10+0.05*d; float lp=uRowsC.a>0.5?smoothstep(0.34+soft,0.30-min(soft,0.28),length(w)):smoothstep(0.62+soft,0.60-soft,w.x)*smoothstep(0.17+soft,0.13-min(soft,0.12),w.y); float df=1.0-smoothstep(16.0,34.0,d); lit=lit*(1.0-0.30*fr)+vec3(0.44,0.45,0.46)*fr*0.42+uRowsC.rgb*lp*df*(0.06+0.70*fr); } else lit=lit*(1.0-0.25*fr)+mix(vec3(0.42,0.38,0.33),uLow,0.3)*fr*0.55;  if(uCosy>0.5&&uWet<0.9){ vec3 rf=reflect(-V,N); lit+=vec3(0.80,0.88,1.0)*(1.0-uWet)*sheen(vP,rf)*(0.05+0.55*fr)*(k==27.0||k==26.0?1.0:0.7)*step(0.01,gloss); } if(uCosy>0.5&&gloss>0.01) lit+=vec3(1.0,0.86,0.64)*glint(vP,reflect(-V,N))*(0.10+0.55*fr)*(0.5+gloss)*mix(0.6,1.0,uWet); } if(cut){ vec3 rf=reflect(-V,N); float q=h1(floor(rf.xy*6.0+3.0)+floor(rf.z*4.0)); lit=mix(vec3(0.46,0.53,0.60),vec3(1.05,1.00,0.92),q)*(0.60+0.55*max(rf.z,0.0))+0.9*step(0.86,q); } if(k==95.0){ vec3 rf=reflect(-V,N); float e=smoothstep(-0.30,0.95,rf.z+0.25*rf.x); lit=lit*(0.62+0.75*e)+c*vec3(1.10,0.92,0.60)*pow(e,5.0)*0.75; } if(k==121.0||k==116.0) lit*=1.06; if(k>129.5){ float nv=max(0.0,dot(N,V)); float fr=pow(1.0-nv,3.0); vec3 lc=mix(vec3(1.0),vec3(1.12,0.98,0.80),uWet); float a1=pow(max(0.0,dot(N,normalize(V+vec3(0.35,0.20,1.0)))),dex); float a2=pow(max(0.0,dot(N,normalize(V+vec3(-0.6,-0.3,0.55)))),dex); lit*=1.0+0.10*N.z; lit+=lc*(a1*0.85+a2*0.35)*dgl*0.62; lit+=(c*0.5+0.10)*fr*dfz*0.75; if(dsk>0.0) lit+=c*vec3(0.55,0.20,0.14)*fr*0.40*dsk; if(k==132.0) lit+=(c*0.9+0.12)*max(dmt,0.0)*lc*1.4; if(k==134.0||dmt<-0.5){ vec3 rf=reflect(-V,N); float e=smoothstep(-0.25,0.85,rf.z)*0.85+0.18*step(0.35,fract(atan(rf.y,rf.x)*1.6)); lit=k==134.0?c*lc*(0.04+0.62*e*e):lit+lc*e*(0.05+0.35*fr); } }
    c=mix(lit,c*(k==24.0?1.0:1.15),glow); if(uCosy>0.5) c+=haze(-V,d); gl_FragColor=vec4(tone(c*(1.0-uNight)),0.0); return; }
#endif
#ifndef ROOM
  // the scanned surfaces on streets, pavements and walls
  if(k==10.0||k==84.0){ float pw=surf(0.0,3.0,N,pc,pn); if(pw>0.0){ c*=mix(1.0,clamp(pc.g/0.265,0.35,2.2),pw*0.9); bumpN=pn; bumped=1.0; } }
  else if(k==11.0||k==12.0){ vec3 kc=floor(vC.rgb*255.0+0.5); float ty=vC.a<249.5?floor(vC.a+0.5):k==12.0?(kc.r>170.0?1.0:4.0):floor(h1(kc.rg)*3.99); bool big=ty<0.5||ty>2.5&&ty<3.5; float pw=surf(big?2.0:1.0,big?2.4:1.6,N,pc,pn); if(pw>0.0){ c=mix(c,pc*mix(vec3(1.0),vC.rgb/max(dot(vC.rgb,vec3(0.333)),0.05),0.3)*(big?0.70:0.82),pw); bumpN=pn; bumped=1.0; gloss=max(gloss,0.12); } }
  else if(k==26.0){ float pw=surf(3.0,2.0,N,pc,pn); if(pw>0.0){ c=mix(c,pc*mix(vec3(1.0),vC.rgb/max(dot(vC.rgb,vec3(0.333)),0.05),0.35),pw); bumpN=pn; bumped=1.0; } }
  else if(k==1.0&&abs(N.z)<0.5){ float pw=surf(7.0,2.6,N,pc,pn); if(pw>0.0){ c*=mix(vec3(1.0),pc*pc/0.69,pw); bumpN=pn; bumped=1.0; } }
  else if(k==93.0){ float pw=surf(5.0,2.2,N,pc,pn); if(pw>0.0){ c*=mix(vec3(1.0),pow(pc/0.683,vec3(1.9)),pw); bumpN=pn; bumped=1.0; } vec3 rf=reflect(-V,N); rfl=sky(vec3(rf.xy,abs(rf.z))); rfa=0.07+0.45*pow(1.0-abs(dot(V,N)),4.0); gloss=0.8; }
  else if(k==91.0||k==92.0){ float pw=surf(6.0,2.3,N,pc,pn); if(pw>0.0){ c*=mix(vec3(1.0),0.55+0.45*pc/0.697,pw*0.9); pn=normalize(mix(N,pn,0.6)); bumpN=pn; bumped=1.0; } }
  else if(k==111.0){ float pw=surf(4.0,2.5,N,pc,pn); if(pw>0.0){ c*=mix(vec3(1.0),pc/0.517,pw*0.8); bumpN=pn; bumped=1.0; } }
  if(bumped>0.5&&glow<=0.0) N=bumpN;
  if(uSnow>0.0&&(k<69.5||k>79.5&&k<129.5)&&k!=4.0&&k!=6.0&&k!=20.0&&k!=86.0&&k!=8.0&&k!=9.0&&k!=0.0||uSnow>0.0&&k==0.0&&N.z>0.8) c=mix(c,vec3(0.84,0.87,0.92),min(1.0,uSnow)*flat1*(0.80+0.20*nz(g*0.4).g)*(k==10.0||k==84.0?0.62+0.30*smoothstep(0.85,1.15,uSnow):1.0)*smoothstep(0.0,0.35,uSnow*1.25-0.5+0.6*nz(g*0.05).r));
  if(uSnow>0.0&&(k==29.0||k==15.0)) c=mix(c,vec3(0.84,0.87,0.92),min(0.95,uSnow*(k==29.0?1.15:0.86*smoothstep(-0.25,0.45,N.z))));
  if(uWet>0.0&&flat1>0.5&&vP.z-vG<0.6){ bool hard=k==10.0||k==84.0||k==11.0||k==12.0; float pud=smoothstep(hard?0.60:0.80,hard?0.72:0.90,0.75*nz(g*0.043).r+0.25*nz(rot(g)*0.31).g)*(k==13.0?0.35:1.0); c*=1.0-(hard?0.45:0.26)*uWet; c=mix(c,c*0.72,pud*uWet); vec2 rp=vec2(0.0); if(fine>0.05){ vec2 q=g*2.6; vec2 ic=floor(q); float r=h1(ic); float ph=fract(uTime*(0.9+0.5*r)+r*9.0); vec2 f=fract(q)-0.5-0.4*vec2(fract(r*71.0)-0.5,fract(r*37.0)-0.5); float l=length(f); rp=f/max(l,0.02)*sin((l-ph*0.45)*52.0)*smoothstep(0.07,0.0,abs(l-ph*0.45))*(1.0-ph)*0.22*fine; }
    vec3 wn=normalize(vec3(N.xy*(1.0-pud)*0.6+rp*pud+0.012*vec2(sin(g.x*9.0+uTime*5.0),sin(g.y*8.0+uTime*4.0))*pud,1.0)); vec3 rf=reflect(-V,wn); float fr=pow(1.0-max(0.0,dot(V,wn)),4.0); rfl=sky(rf); rfa=uWet*mix(hard?0.05+0.42*fr:0.10*fr,0.12+0.80*fr,pud); gloss=max(gloss,uWet*(hard?0.5:0.1)); }
  float nl=dot(N,uSun); if(k==15.0) nl=nl*0.66+0.34; float s=max(0.0,nl); bool sk1=k==121.0||k==116.0||dsk>0.6; if(sk1) s=pow(max(0.0,nl*0.80+0.20),1.25); if(s>0.0&&uSunC.r+uSunC.b>0.02) s*=sun(d)*rec; if(k==75.0) s*=0.38;
  // the open sky over this place (told by the plan of the lamps), what the lit ground throws back, and more light from the sun's side of the sky
  float hz=max(0.0,vP.z-vG); float op=1.0-(1.0-texture2D(uGlow,(vP.xy+N.xy*1.2-uGlowAt.xy)*uGlowAt.z+0.5).a)*exp(-hz*0.075); if(k>105.5&&k<110.5) op=1.0;
  vec3 amb=uAmb*(0.30+0.70*op)*(0.66+0.34*N.z)*(1.0+0.30*dot(N.xy,uSun.xy)); amb*=0.72+0.28*clamp(hz*0.9,0.0,1.0)+0.28*flat1*step(hz,0.3);
  amb+=uSunC*max(uSun.z,0.05)*(vec3(0.100,0.088,0.070)*(0.62-0.38*N.z)*exp(-hz*0.05)*(0.45+0.55*op)+vec3(0.050,0.044,0.036)*(1.0-op)); if(uFine<0.5) amb*=1.04;
  if(abs(vN.z)<0.5) amb*=0.66+0.34*smoothstep(0.0,1.9,hz);
  vec3 li=amb*mix(1.16,0.92,uNight)+uSunC*s*(abs(vN.z)<0.6?1.16-0.42*smoothstep(0.42,0.85,dot(c,vec3(0.30,0.59,0.11))):1.10); if(k==15.0||k==29.0||k==62.0||k==63.0) li+=uSunC*vec3(0.74,0.88,0.20)*pow(max(0.0,dot(-V,uSun)),2.5)*0.42*(0.35+0.65*min(1.0,s*2.0)); float near1=uNight*0.30*exp(-d/7.0); li+=near1*vec3(1.0,0.86,0.66);
  if(uNight>0.02){ vec3 gm=texture2D(uGlow,(vP.xy+N.xy*0.8-uGlowAt.xy)*uGlowAt.z+0.5).rgb; li+=uDeck*uNight*vec3(1.0,0.85,0.62)*(0.55+0.45*max(N.z,0.0)); li+=gm*gm*3.6*uNight*exp(-hz*hz*0.018)*(0.62+0.38*max(N.z,0.0)); li+=vec3(0.135,0.118,0.108)*uNight*exp(-hz*0.03); }
  // pale walls in full sun keep their colour and grain
  // paint and plaster are told as they look; earth, stone, asphalt and leaves by the light they give back
  bool raw=k>9.5&&k<13.5||k==15.0||k==22.0||k>27.5&&k<29.5||k>59.5&&k<63.5||k>79.5&&k<84.5||k==88.0; vec3 al=raw?c*(0.27+0.56*c):c*(0.08+0.86*c);
  if(sk1) li+=uSunC*vec3(0.17,0.040,0.012)*exp(-pow(nl*3.2-0.2,2.0))*(0.35+0.65*min(1.0,s*4.0)); // light that went in under the skin comes out red where the shade begins
  vec3 o=al*li; if(gloss>0.0){ vec3 hv=normalize(uSun+V); o+=uSunC*pow(max(0.0,dot(N,hv)),dull>1.0?260.0:mix(24.0,160.0,shine))*gloss*min(1.0,s*4.0)*0.7; }
  if(k>129.5){ float nv=max(0.0,dot(N,V)); float fr=pow(1.0-nv,3.0); vec3 hv=normalize(uSun+V); o+=uSunC*pow(max(0.0,dot(N,hv)),dex)*dgl*min(1.0,s*3.0)*0.75; o+=(al*0.5+0.02)*li*fr*dfz; o+=amb*pow(max(0.0,dot(N,normalize(V+vec3(0.0,0.0,1.0)))),dex*0.6)*dgl*0.35; if(dsk>0.0) o+=al*li*vec3(0.55,0.20,0.14)*fr*0.40*dsk; if(k==132.0) o+=(al*1.6+0.02)*max(dmt,0.0)*(uSunC*s*2.2+amb*1.3); if(k==134.0||dmt<-0.5){ vec3 rf=reflect(-V,N); vec3 e=rf.z>0.0?sky(rf):mix(sky(vec3(rf.xy,0.02)),amb*0.35,min(1.0,-rf.z*4.0)); e=mix(e,amb*1.2,0.25); o=k==134.0?c*c*e*1.25+o*0.25:o+e*(0.04+0.34*fr); } }
  o=mix(o,rfl,rfa); if(rfa<=0.0||glow>0.0) o=mix(o,c*c*mix(1.0,1.7,uNight),max(glow,shine*0.72*(1.0-uNight)));
  float x=d/uFog; float fog=clamp(1.0-exp(-3.2*x*x*x-0.22*x),0.0,1.0); vec3 vd=-V; float tw=max(0.0,dot(vd,uSun)); vec3 fc=air(vec3(vd.xy,max(vd.z,0.0)*0.6)); fog=max(fog,0.12*tw*tw*smoothstep(12.0,160.0,d)*min(1.0,uSunC.r)*(1.0-uWet)); fog=max(fog,smoothstep(0.80,0.98,x));
  if(uFoot.y>0.0){ float y=d/uFoot.y; float t=max(clamp(1.0-exp(-3.2*y*y*y-0.22*y),0.0,1.0),smoothstep(0.80,0.98,y)); fog=max(fog,t*mix(1.0,0.55,smoothstep(4.0,90.0,vP.z-uFoot.x))); }
  o=mix(o,fc,fog);
  if(uFine>0.5&&uShade>0.5&&uIn<0.5&&uSunC.r>0.08){ float g=max(0.0,dot(vd,uSun)); float sh=0.62*(1.0-exp(-min(d,46.0)*0.030)); if(g>0.25) sh=mix(sh,shafts(d),smoothstep(0.25,0.45,g)); // looked for only towards the sun, where they show
    o+=uSunC*vec3(1.0,0.86,0.64)*sh*(0.014+0.05*g*g+0.13*pow(g,8.0))*(1.0-0.6*uWet)*(1.0-0.7*uNight); }
  if(uNight>0.2&&d>170.0&&abs(N.z)<0.35&&vP.z-vG>1.0){ vec2 w=vec2((vP.x+vP.y)/3.4,(vP.z-vG)/3.0); vec2 q=abs(fract(w)-0.5); float on=step(0.70,h1(floor(w)+7.0))*step(q.x,0.34)*step(q.y,0.34); o+=vec3(1.0,0.74,0.42)*on*0.85*uNight*(1.0-0.8*fog)*smoothstep(170.0,240.0,d)*(1.0-smoothstep(0.86,0.98,x)); }
  gl_FragColor=vec4(film(o),0.0);
#endif
}"""

    /** The town's shader for one sort of room only (0 any, 1 a shopping centre's storey, 2 a hall under skylights): what is known beforehand is written in as numbers, so the chip leaves out the sun's shadow, snow, rain, streets and stations; [whole]: for what has no holes, which lets it pass over what is hidden. */
    fun room(sort: Int, whole: Boolean): String { var t = "#define ROOM\n$FS"; fun one(n: String, v: String) { t = t.replace("uniform float $n;", "const float $n=$v;") }
        one("uIn", "1.0"); one("uShade", "0.0"); one("uSnow", "0.0"); one("uNight", "0.0"); if (sort != 1) one("uStorey", "0.0"); if (sort != 2) one("uHallW", "0.0"); t = t.replace("uniform vec4 uMet;", "const vec4 uMet=vec4(0.0);"); return if (whole) t.replace("discard;", "c=c;") else t }

    /** The street as the sun sees it: only how far everything is. */
    const val DEPTH_FS = """
precision highp float; varying vec4 vC; varying vec3 vT; varying vec4 vL;
float h1(vec2 p){ p=fract(p*vec2(0.1031,0.1030)); p+=dot(p,p.yx+33.33); return fract((p.x+p.y)*p.x); }
void main(){ float k=floor(vT.z+0.5); if(k==29.0) discard; if(k==15.0){ vec2 mid=(fract(vT.xy/3.0)-0.5)*2.0; if(length(mid)>1.0) discard; vec2 q=vT.xy*1.7; vec2 i=floor(q); vec2 f=fract(q)-0.5; float r=h1(i+vC.a); if(length(f)>0.40+0.1*r) discard; } if(k==25.0&&fract(vT.x*7.5)>0.3) discard;
  float z=gl_FragCoord.z; vec4 e=fract(z*vec4(1.0,255.0,65025.0,16581375.0)); e-=e.yzww*vec4(1.0/255.0,1.0/255.0,1.0/255.0,0.0); gl_FragColor=e; }"""

    const val SKY_VS = "attribute vec2 aQ; uniform mat4 uInv; varying vec3 vD; void main(){ vec4 a=uInv*vec4(aQ,1.0,1.0); vD=a.xyz/a.w; gl_Position=vec4(aQ,0.99999,1.0); }"
    /** The sky: its colours by the hour, sun, moon and stars, thin cloud high up, heaped or closed cloud low down that has a height of its own, and the real hills on the horizon. */
    const val SKY = """
uniform vec3 uSun; uniform vec3 uSunC; uniform vec3 uLow; uniform vec3 uHigh; uniform vec3 uSol; uniform vec3 uMoon; uniform vec4 uCov; uniform vec4 uDrift; uniform float uNight; uniform float uTime; uniform float uFine; uniform float uBare; uniform sampler2D uNoi; uniform sampler2D uHill;
$AIR
vec4 nz(vec2 p){ return texture2D(uNoi,p); }
vec2 shell(vec3 d,float h){ float b=34.0*d.z; return d.xy*(sqrt(b*b+68.0*h+h*h)-b); }
float heap(vec2 p){ return 0.62*nz(p*0.052).r+0.25*nz(p*0.16+0.3).b+0.13*nz(p*0.47).b; }
vec4 clouds(vec3 d){ vec4 o=vec4(0.0); float sd=max(0.0,dot(d,uSun)); vec2 w=uDrift.xy; vec3 lit=uLow*0.45+uSunC*0.50; vec3 dark=mix(uHigh*0.45+uLow*0.30,uLow*0.62,uCov.z); lit=mix(lit,uLow*1.12,uCov.z*0.9); dark*=1.0-0.35*clamp(uCov.w,0.0,1.0); vec2 su=normalize(uSun.xy+0.001)*0.30;
  float th=1.02-0.86*uCov.x; float n0=uCov.x>0.01&&uCov.z<0.99?heap(shell(d,1.0)+w):-1.0;
  if(n0>th-0.20){ float occ=heap(shell(d,1.0)+w+su*(1.2-uSun.z)); float jit=uFine>0.5?fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584))))*0.143:0.0;
    for(int i=0;i<7;i++){ float f=float(i)/7.0+jit; if(uFine<0.5&&i>3) break; if(uFine<0.5) f*=1.75; vec2 p=shell(d,1.0+0.20*f)+w; float n=i==0?n0:heap(p); if(uFine>0.5) n+=0.060*(nz(p*1.31).b-0.5)+0.035*(nz(p*3.7).b-0.5); float t=th+0.20*f*f+0.03*f; float a=smoothstep(t,t+0.085,n)*(uFine<0.5?0.85:0.62); float thick=clamp((n0-th)*3.2,0.0,1.0); float br=clamp(0.42+0.75*f-0.52*thick*(1.0-f)+(n-occ)*1.9,0.0,1.0); vec3 c=mix(dark,lit,br); c+=uSunC*(0.42*pow(sd,9.0)*(1.0-thick)+0.05*sd*sd); o.rgb+=c*a*(1.0-o.a); o.a+=a*(1.0-o.a); if(o.a>0.97) break; } }
  // closed cloud has its own soft folds
  if(uCov.z>0.0){ vec2 p=shell(d,0.8)+w; float n=0.55*nz(p*0.047).r+0.30*nz(p*0.15).g+0.15*nz(p*0.41).b; vec3 c=mix(uLow*0.66,uLow*1.08,n)*(1.0-0.42*clamp(uCov.w,0.0,1.0)*(1.0-n)); o=mix(o,vec4(c,1.0),uCov.z); }
  if(uCov.y>0.01){ vec2 p=rot(shell(d,2.6)+w*1.6); float n=nz(p*vec2(0.016,0.040)).r*0.60+nz(p*vec2(0.035,0.110)+0.4+0.02*nz(p*0.06).r).g*0.28+nz(p*vec2(0.11,0.26)).b*0.12; float a=smoothstep(0.92-0.62*uCov.y,1.25-0.45*uCov.y,n)*0.62; vec3 c=mix(uLow*0.70,vec3(0.30),0.3*(1.0-uNight))+uSunC*(0.20+0.35*pow(sd,6.0)); o.rgb+=c*a*(1.0-o.a); o.a+=a*(1.0-o.a); }
  float k=smoothstep(0.0,0.10,d.z); o*=k; o.rgb=mix(o.rgb,air(d)*o.a,0.75*exp(-d.z*9.0)); return o; }
vec3 heaven(vec3 d){ float z=max(d.z,0.0); vec3 c=air(vec3(d.xy,z)); float sd=max(0.0,dot(d,uSun)); vec4 cl=clouds(vec3(d.xy,z)); float open=(1.0-cl.a);
  if(uBare>0.5){ c+=uSunC*(pow(sd,90.0)*0.22+pow(sd,900.0)*0.8)*(0.25+0.75*open)*(1.0-uCov.z); c+=uSunC*smoothstep(0.99990,0.99996,dot(d,uSol))*9.0*open;
    if(uNight>0.05){ vec2 q=vec2(atan(d.x,d.y)*52.0,d.z*66.0); vec2 i=floor(q); float r=h1(i); vec2 f=fract(q)-0.5-0.3*vec2(h1(i+2.0)-0.5,h1(i+5.0)-0.5); c+=mix(vec3(1.0,0.86,0.70),vec3(0.80,0.90,1.0),fract(r*77.0))*step(0.86,r)*smoothstep(0.11,0.0,length(f))*uNight*smoothstep(0.02,0.25,z)*(0.7+0.3*sin(uTime*(1.0+3.0*r)+r*50.0))*open*(r-0.84)*6.0; float mw=nz(rot(d.xz)*0.31).r*smoothstep(0.42,0.0,abs(dot(d,vec3(0.48,0.60,0.64)))); c+=vec3(0.030,0.034,0.046)*mw*mw*uNight*open; }
    float md=dot(d,uMoon); if(md>0.9){ vec3 rx=normalize(cross(uMoon,vec3(0.0,0.0,1.0))); vec3 ry=cross(rx,uMoon); vec2 m=vec2(dot(d,rx),dot(d,ry))/0.0125; float rr=dot(m,m); float up=smoothstep(-0.02,0.05,uMoon.z); if(rr<1.0){ vec3 n=rx*m.x+ry*m.y-uMoon*sqrt(1.0-rr); float ph=smoothstep(-0.05,0.18,dot(n,uSol)); c=mix(c,c+vec3(1.15,1.10,0.98)*(0.68+0.42*nz(m*0.16+0.3).r)*(0.35+0.65*uNight),ph*smoothstep(1.0,0.90,rr)*open*up); } c+=vec3(0.80,0.82,0.80)*0.07*pow(max(0.0,md),420.0)*uNight*up*open; } }
  c=c*open+cl.rgb*(1.0+1.6*max(0.0,uCov.w-1.0)); c=mix(c,uLow*(0.97+0.05*z),clamp(-uCov.w,0.0,1.0));
  if(uBare>0.5&&d.z<0.14){ float az=atan(d.x,d.y)/6.28319; vec4 h=texture2D(uHill,vec2(az,0.5)); float e=h.r*0.125; e*=1.0+0.22*(nz(vec2(az*9.0,0.2)).r-0.5)+0.10*(nz(vec2(az*41.0,0.6)).r-0.5); if(e>0.002){ float a=smoothstep(e+0.0012,e-0.0004,d.z); vec3 g=mix(vec3(0.10,0.13,0.07),vec3(0.17,0.17,0.10),nz(vec2(az*30.0,d.z*14.0)).r)*(uLow*0.45+uSunC*0.25); float thick=clamp(-uCov.w*1.6,0.0,1.0); float hz=max(clamp(0.60+0.40*h.g+0.4*uCov.z,0.0,0.97),thick); vec3 hc=mix(g,air(vec3(d.xy,0.0)),hz*(1.0-0.30*clamp(d.z/max(e,0.001),0.0,1.0)*(1.0-hz))); vec2 q=vec2(az*1400.0,d.z*900.0); hc+=vec3(1.0,0.76,0.42)*step(0.955,h1(floor(q)))*smoothstep(0.5,0.1,length(fract(q)-0.5))*uNight*0.55*(1.0-thick)*smoothstep(e,e*0.2,d.z); hc=mix(hc,uLow*0.97,thick); c=mix(c,hc,a); } }
  return c; }"""
    const val SKY_FS = """
precision highp float; varying vec3 vD;$SKY
void main(){ vec3 d=normalize(vD); float sd=max(0.0,dot(d,uSun)); vec3 c=heaven(d); float m=clamp((pow(sd,10.0)*0.26+pow(sd,120.0)*0.7)*min(1.0,uSunC.r)*(1.0-0.9*uCov.z)*clamp(dot(c,vec3(0.4))-0.1,0.0,1.0),0.0,1.0); gl_FragColor=vec4(film(c)+(h1(gl_FragCoord.xy)-0.5)/200.0,m); }"""
    /** The whole sky in one small round picture, for everything that mirrors it. */
    const val DOME_FS = """
precision highp float; varying vec2 vU;$SKY
void main(){ vec2 p=(vU-0.5)/0.49; float r=min(dot(p,p),1.0); vec3 d=vec3(p*2.0,1.0-r)/(1.0+r); gl_FragColor=vec4(sqrt(heaven(normalize(d)))*0.625,1.0); }"""
    const val MASK_FS = """
precision highp float; varying vec3 vT; varying vec3 vP; uniform sampler2D uNoi; varying vec4 vC;
vec2 rot(vec2 p){ return vec2(p.x*0.8-p.y*0.6,p.x*0.6+p.y*0.8); }
void main(){ float k=floor(vT.z+0.5); float w=0.0; if(k==13.0||k==28.0){ vec2 g=vP.xy; vec4 a=texture2D(uNoi,g*0.0117); vec4 b=texture2D(uNoi,rot(g)*0.083); vec4 s=texture2D(uNoi,g*0.47); w=1.0-(k==13.0?smoothstep(0.84,0.97,0.55*b.a+0.25*s.g+0.30*a.b):1.0-smoothstep(0.34,0.58,0.55*a.r+0.30*b.r+0.25*s.g)); w*=k==13.0?1.0:0.7; } gl_FragColor=vec4(w,w,w,1.0); }"""
    /** The grass round the player: a patch of blades that goes along with the eye but is rooted in the ground, only where [MASK_FS] found lawn. */
    const val GRASS_VS = """
uniform mat4 uM; uniform mat4 uLight; uniform vec4 uMid; uniform vec4 uBlow; uniform float uTime; uniform vec4 uHill[81]; uniform vec4 uGrid;
attribute vec3 aP; attribute vec4 aN; attribute vec4 aC; attribute vec3 aT; varying vec4 vL; varying vec3 vT; varying vec4 vG; varying vec3 vP;
float knot(float i){ float r=floor(i/4.0+0.01); vec4 q=uHill[int(r+0.1)]; float c=i-r*4.0; return c<0.5?q.x:c<1.5?q.y:c<2.5?q.z:q.w; }
float land(vec2 p){ vec2 f=clamp((p-uGrid.xy)*uGrid.z,0.0,16.999); vec2 i=floor(f); f-=i; float o=i.y*18.0+i.x; return mix(mix(knot(o),knot(o+1.0),f.x),mix(knot(o+18.0),knot(o+19.0),f.x),f.y); }
void main(){ vec2 r=mod(aP.xy-uMid.xy+uMid.z,2.0*uMid.z)-uMid.z; float l=length(r)/uMid.z; vec2 w=uMid.xy+r; float up=aP.z*(1.0-smoothstep(0.62,0.98,l))*(1.0-0.75*uMid.w); float gu=sin(dot(w,uBlow.xy)*0.55-uTime*(1.2+1.5*uBlow.z))*0.5+0.5; gu*=0.6+0.4*sin(uTime*0.7+w.x*0.13); vec2 sw=uBlow.xy*(0.03+0.16*uBlow.z*gu)+vec2(sin(uTime*2.3+w.x*3.1+aT.z*9.0),cos(uTime*2.0+w.y*2.7))*0.012; vec3 p=vec3(w+aN.xy/127.0*0.36+sw*aT.y*aT.y,up); p.z+=land(p.xy); vT=aT; vG=vec4(w,l,aC.a); vP=p; vL=uLight*vec4(p,1.0); gl_Position=uM*vec4(p,1.0); }"""
    const val GRASS_FS = """
precision highp float; uniform vec3 uEye; uniform vec3 uSun; uniform vec3 uSunC; uniform vec3 uAmb; uniform vec3 uLow; uniform vec3 uHigh; uniform float uNight; uniform float uShade; uniform float uSnow; uniform vec4 uMask; uniform sampler2D uGround; uniform sampler2D uNoi; uniform sampler2D uMap; uniform sampler2D uGlow; uniform vec3 uGlowAt; varying vec4 vL; varying vec3 vT; varying vec4 vG; varying vec3 vP;$AIR$TURF
float unpack(vec4 c){ return dot(c,vec4(1.0,1.0/255.0,1.0/65025.0,1.0/16581375.0)); }
void main(){ float m=texture2D(uGround,(vP.xy-uMask.xy)*uMask.z+0.5).r; if(m<0.35) discard; float u=vT.x; float env=1.0-pow(abs(u-0.5)*2.0,2.6); float ok=0.0; float r=0.0; float t=0.0;
  for(int j=0;j<2;j++){ float fj=float(j); float n=16.0+7.0*fj; float x=(u+(0.08-0.17*fj)*vT.y*vT.y)*n; float i=floor(x); float q=h1(vec2(i+fj*31.0,vT.z*61.0)); float f=fract(x)-0.5+(q-0.5)*vT.y*1.5; float top=env*(0.28+0.72*q)*(0.55+0.45*m); float w=0.25*(1.0-vT.y/max(top,0.01)); if(vT.y<top&&abs(f)<w){ ok=1.0; r=fract(q*13.0); t=vT.y/max(top,0.25); break; } }
  if(ok<0.5) discard; vec3 c=turf(texture2D(uNoi,vG.xy*0.0117),texture2D(uNoi,rot(vG.xy)*0.083))*mix(0.70,(0.66+0.80*t)*(0.74+0.52*r),smoothstep(0.0,0.35,t)); c=mix(c,c*vec3(1.50,1.24,0.72),0.55*t*r*r); if(uSnow>0.0) c=mix(c,vec3(0.84,0.87,0.92),min(0.9,uSnow));
  float s=max(0.12,uSun.z*0.92); if(uShade>0.0&&max(abs(vL.x),abs(vL.y))<0.97) s*=step(vL.z*0.5+0.4985,unpack(texture2D(uMap,vL.xy*0.5+0.5))); vec3 V=normalize(uEye-vP); vec3 li=uAmb*(0.66+0.34*t)+uSunC*s+uSunC*vec3(0.74,0.88,0.20)*pow(max(0.0,dot(-V,uSun)),2.5)*0.5*t*min(1.0,s*2.0); li+=uNight*0.30*exp(-distance(uEye,vP)/7.0)*vec3(1.0,0.86,0.66); if(uNight>0.02){ vec3 gm=texture2D(uGlow,(vP.xy-uGlowAt.xy)*uGlowAt.z+0.5).rgb; li+=(gm*gm*3.6+vec3(0.135,0.118,0.108))*uNight; } gl_FragColor=vec4(film(c*(0.27+0.56*c)*li),0.0); }"""

    /** Rain or snow before the eye, in three depths. */
    const val FALL_FS = """
precision highp float; varying vec3 vD; uniform float uTime; uniform float uCloud; uniform float uNight; uniform vec3 uMoon;
float h1(vec2 p){ p=fract(p*vec2(0.1031,0.1030)); p+=dot(p,p.yx+33.33); return fract((p.x+p.y)*p.x); }
void main(){ vec3 d=normalize(vD); float az=atan(d.x,d.y); float a=0.0; for(int i=0;i<3;i++){ float s=float(i); 
    if(uMoon.x<0.5){ vec2 q=vec2(az*(26.0+s*22.0)+d.z*uMoon.y*9.0,d.z*(3.2+s*2.0)+uTime*(5.2-s*0.9)); vec2 g=floor(q); vec2 f=fract(q); float r=h1(g+s*17.0); a+=step(1.0-0.34*uCloud,r)*smoothstep(0.07,0.0,abs(f.x-0.5+0.3*(r-0.9)*8.0))*smoothstep(0.0,0.3,f.y)*smoothstep(1.0,0.5,f.y)*(0.30-s*0.07); }
    else { vec2 q=vec2(az*(9.0+s*8.0)+0.35*sin(uTime*0.8+s+d.z*6.0),d.z*(8.0+s*7.0)+uTime*(1.1-s*0.2)); vec2 g=floor(q); vec2 f=fract(q)-0.5; float r=h1(g+s*13.0); f+=0.35*vec2(h1(g+3.0)-0.5,h1(g+9.0)-0.5); a+=step(1.0-0.5*uCloud,r)*smoothstep(0.12-s*0.02,0.04,length(f))*(0.85-s*0.18); } }
  a*=smoothstep(1.0,0.75,abs(d.z)); vec3 c=uMoon.x<0.5?vec3(0.78,0.84,0.90):vec3(1.0); gl_FragColor=vec4(c*(1.0-0.45*uNight),clamp(a,0.0,0.9)); }"""

    const val POST_VS = "attribute vec2 aQ; varying vec2 vU; void main(){ vU=aQ*0.5+0.5; gl_Position=vec4(aQ,0.0,1.0); }"
    /** How shut in each place is by what stands round it (worked out from the picture's depth, in half its dots): the corner under a sill, a foot on the ground, the gap under a car. The second channel says how far it is, so the softening does not cross an edge. uLens: how wide a dot looks at one metre (x, y), the near plane, the radius in metres. */
    const val AO_FS = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying vec2 vU; uniform sampler2D uTex; uniform vec2 uPx; uniform vec4 uLens;
float far(vec2 u){ return uLens.z/max(1.0-texture2D(uTex,u).r,0.000001); }
vec3 at(vec2 u){ u=(floor(u/uPx+0.001)+0.5)*uPx; float z=far(u); return vec3((u*2.0-1.0)*uLens.xy,1.0)*z; }
// this picture is half as fine as the depths: each of its dots lies between four of them, and takes the same one every time
void main(){ vec2 c=(floor(vU/uPx+0.25)+0.5)*uPx; vec3 p=at(c); if(p.z>85.0){ gl_FragColor=vec4(1.0); return; }
  vec3 r=at(c+vec2(uPx.x,0.0))-p; vec3 l=p-at(c-vec2(uPx.x,0.0)); vec3 t=at(c+vec2(0.0,uPx.y))-p; vec3 b=p-at(c-vec2(0.0,uPx.y)); vec3 dx=abs(r.z)<abs(l.z)?r:l; vec3 dy=abs(t.z)<abs(b.z)?t:b; vec3 n=normalize(cross(dy,dx)); 
  float an=6.2832*fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584)))); float R=uLens.w*(1.0+p.z*0.045); vec2 s=min(vec2(R/p.z)/uLens.xy*0.5,vec2(0.16)); float o=0.0;
  for(int i=0;i<11;i++){ float k=(float(i)+0.6)/11.0; float a=an+float(i)*2.399; vec3 v=at(c+vec2(cos(a),sin(a))*s*k)-p; float d2=dot(v,v); o+=max(0.0,dot(v,n)-0.012-0.0016*p.z)/(d2+0.012+0.0006*p.z)*max(0.0,1.0-d2/(R*R))*sqrt(d2+0.0004); }
  o=clamp(1.0-o/11.0*2.5,0.0,1.0); gl_FragColor=vec4(mix(o,1.0,smoothstep(50.0,85.0,p.z)),min(1.0,p.z/90.0),0.0,1.0); }"""
    /** The pictures before this one laid under it, each point looked up where it was then: what is thinner than a dot (a wire, a leaf, a hair) is gathered over some pictures and stands still. What has moved or come into sight is told by its neighbours' colours. uRight, uUp, uAhead: the ray through each dot; uBefore: the last picture's look; uWent: how far the eye went since; uKeep: how much of the old stays. */
    const val STEADY_FS = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying vec2 vU; uniform sampler2D uTex; uniform sampler2D uOldTex; uniform sampler2D uDeep; uniform vec2 uPx; uniform vec3 uRight; uniform vec3 uUp; uniform vec3 uAhead; uniform mat4 uBefore; uniform vec3 uWent; uniform float uNear; uniform float uKeep; uniform float uSeed;
vec3 yc(vec3 c){ return vec3(dot(c,vec3(0.25,0.5,0.25)),0.5*(c.r-c.b),dot(c,vec3(-0.25,0.5,-0.25))); }
vec3 rg(vec3 c){ return vec3(c.x+c.y-c.z,c.x+c.z,c.x-c.y-c.z); }
void main(){ vec4 m=texture2D(uTex,vU); if(uKeep<0.01){ gl_FragColor=m; return; }
  vec3 c0=yc(m.rgb); vec3 a=c0; vec3 b=c0*c0; vec3 lo=c0; vec3 hi=c0; float dp=texture2D(uDeep,vU).r;
  for(int i=0;i<8;i++){ float k=i<4?1.0:0.0; float j=float(i); vec2 o=i<4?vec2(mod(j,2.0)*2.0-1.0,floor(j*0.5)*2.0-1.0):i<6?vec2((j-4.0)*2.0-1.0,0.0):vec2(0.0,(j-6.0)*2.0-1.0); vec3 c=yc(texture2D(uTex,vU+o*uPx).rgb); a+=c; b+=c*c; lo=min(lo,c); hi=max(hi,c); if(k>0.5) dp=min(dp,texture2D(uDeep,vU+o*uPx).r); }
  a/=9.0; vec3 dv=sqrt(max(vec3(0.0),b/9.0-a*a)); lo=max(lo,a-dv*1.35); hi=min(hi,a+dv*1.35);
  vec2 e=vU*2.0-1.0; vec3 ray=uAhead+uRight*e.x+uUp*e.y; vec4 q=uBefore*vec4(ray+uWent*((1.0-dp)/uNear),0.0); vec2 u=q.xy/max(q.w,0.0001)*0.5+0.5;
  if(q.w<=0.0||u.x<0.0||u.y<0.0||u.x>1.0||u.y>1.0){ gl_FragColor=m; return; }
  // the old picture is read along a curve, not a straight line, or it would grow softer with every step
  vec2 sz=1.0/uPx; vec2 s=u*sz; vec2 t=floor(s-0.5)+0.5; vec2 f=s-t; vec2 w0=f*(-0.5+f*(1.0-0.5*f)); vec2 w1=1.0+f*f*(-2.5+1.5*f); vec2 w2=f*(0.5+f*(2.0-1.5*f)); vec2 w3=f*f*(-0.5+0.5*f); vec2 w=w1+w2; vec2 p0=(t-1.0)*uPx; vec2 p3=(t+2.0)*uPx; vec2 p1=(t+w2/w)*uPx;
  float g1=w.x*w0.y; float g2=w0.x*w.y; float g3=w.x*w.y; float g4=w3.x*w.y; float g5=w.x*w3.y; vec3 h=(texture2D(uOldTex,vec2(p1.x,p0.y)).rgb*g1+texture2D(uOldTex,vec2(p0.x,p1.y)).rgb*g2+texture2D(uOldTex,p1).rgb*g3+texture2D(uOldTex,vec2(p3.x,p1.y)).rgb*g4+texture2D(uOldTex,vec2(p1.x,p3.y)).rgb*g5)/(g1+g2+g3+g4+g5);
  vec3 o=yc(h); vec3 n=clamp(o,lo,hi); float off=length((o-n)); float go=length((u-vU)*sz); float k=uKeep*(1.0-0.55*smoothstep(0.02,0.25,off))*(1.0-0.12*smoothstep(1.0,18.0,go));
  // the two are weighed by how bright they are, so that a spark does not burn itself in
  float ka=k/(1.0+n.x*1.5); float kb=(1.0-k)/(1.0+c0.x*1.5); vec3 r=rg((n*ka+c0*kb)/(ka+kb)); r+=(fract(52.98*fract(dot(gl_FragCoord.xy+uSeed,vec2(0.0671,0.00584))))-0.5)/255.0; gl_FragColor=vec4(clamp(r,0.0,1.0),m.a); }"""
    /** What shines in the picture, small; then drawn wide, first along, then across. */
    const val SHINE_FS = """
precision mediump float; varying highp vec2 vU; uniform sampler2D uTex; uniform highp vec2 uPx; uniform float uFrom;
vec3 one(highp vec2 u){ vec3 c=texture2D(uTex,u).rgb; float m=max(c.r,max(c.g,c.b)); return c*smoothstep(uFrom,1.0,m); }
void main(){ gl_FragColor=vec4((one(vU+uPx*vec2(-1.0,-1.0))+one(vU+uPx*vec2(1.0,-1.0))+one(vU+uPx*vec2(-1.0,1.0))+one(vU+uPx*vec2(1.0,1.0)))*0.25,1.0); }"""
    const val WIDE_FS = """
precision mediump float; varying highp vec2 vU; uniform sampler2D uTex; uniform highp vec2 uPx;
void main(){ vec3 c=texture2D(uTex,vU).rgb*0.2; for(int i=1;i<5;i++){ float k=float(i)*2.0-0.5; float w=i==1?0.17:i==2?0.12:i==3?0.07:0.04; c+=(texture2D(uTex,vU+uPx*k).rgb+texture2D(uTex,vU-uPx*k).rgb)*w; } gl_FragColor=vec4(c,1.0); }"""
    /** The finished picture: smoothed edges, the sun's rays coming past the trees and roofs, a little more colour. */
    const val POST_FS = """
precision mediump float; uniform float uLite; uniform float uFull; uniform float uGleam; uniform float uStill; uniform sampler2D uAo; uniform sampler2D uShine; varying highp vec2 vU; uniform sampler2D uTex; uniform highp vec2 uPx; uniform vec3 uSunAt; uniform vec3 uSunC; uniform float uFade; uniform float uOld;
void main(){
  vec3 m=texture2D(uTex,vU).rgb; vec3 l=vec3(0.299,0.587,0.114);
  vec3 a3=texture2D(uTex,vU+vec2(-1.0,-1.0)*uPx).rgb; vec3 b3=texture2D(uTex,vU+vec2(1.0,-1.0)*uPx).rgb; vec3 c3=texture2D(uTex,vU+vec2(-1.0,1.0)*uPx).rgb; vec3 d3=texture2D(uTex,vU+vec2(1.0,1.0)*uPx).rgb; float a=dot(a3,l); float b=dot(b3,l); float c=dot(c3,l); float d=dot(d3,l); float e=dot(m,l);
  // a dot unlike all that is round it is no thing but a wire, a seam or a leaf thinner than one dot: it is laid over its neighbours as thinly as it is
  float od=max(min(min(a,b),min(c,d))-e,e-max(max(a,b),max(c,d))); if(od>0.03&&uStill<0.5){ m=mix(m,(a3+b3+c3+d3)*0.25,0.62*smoothstep(0.03,0.14,od)); e=dot(m,l); }
  float lo=min(e,min(min(a,b),min(c,d))); float hi=max(e,max(max(a,b),max(c,d)));
  if(hi-lo>0.06&&uStill<0.5){ vec2 r=vec2(-((a+b)-(c+d)),(a+c)-(b+d)); float q=1.0/(min(abs(r.x),abs(r.y))+max((a+b+c+d)*0.03,0.008)); r=clamp(r*q,-6.0,6.0)*uPx; vec3 s=0.5*(texture2D(uTex,vU-r*0.1667).rgb+texture2D(uTex,vU+r*0.1667).rgb); vec3 t=s*0.5+0.25*(texture2D(uTex,vU-r*0.5).rgb+texture2D(uTex,vU+r*0.5).rgb); float y=dot(t,l); m=(y<lo||y>hi)?s:t; }
  if(uFull>0.5){ vec4 q=texture2D(uAo,vU); float s=q.r; float n=1.0; for(int i=0;i<4;i++){ highp vec2 o=vec2(i<2?-1.0:1.0,i-(i/2)*2==0?-1.0:1.0); vec4 t=texture2D(uAo,vU+o*uPx*2.4); float w=1.0-smoothstep(0.006,0.022+0.05*q.g,abs(t.g-q.g)); s+=t.r*w; n+=w; } s/=n;
    // what shines by itself, and the plain sky, are not darkened; the shade keeps a little of the colour that stands beside it
    float br=max(m.r,max(m.g,m.b)); vec3 k=mix(vec3(s),vec3(1.0),0.16*m*(1.0-s)); m*=mix(vec3(1.0),k,1.0-0.75*smoothstep(0.80,1.0,br)); m+=texture2D(uShine,vU).rgb*vec3(1.0,0.90,0.76)*uGleam*(1.0-m*0.7); }
  if(uSunAt.z>0.0){ float few=uLite>0.5?7.0:14.0; vec2 st=(uSunAt.xy-vU)/few; float n=fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584)))); vec2 p=vU+st*(0.25+0.5*n); float s=0.0; float w=1.0; float dim=uLite>0.5?0.865:0.93; for(int i=0;i<13;i++){ if(uLite>0.5&&i>5) break; vec2 o=step(vec2(0.0),p)*step(p,vec2(1.0)); s+=texture2D(uTex,p).a*w*o.x*o.y; w*=dim; p+=st; } if(uLite>0.5) s*=2.0;
    // the lower the sun, the warmer and the thicker its beams
    float warm=clamp(1.0-uSunC.b/max(uSunC.r,0.01),0.0,1.0); m+=uSunC*mix(vec3(0.95,0.82,0.58),vec3(1.0,0.70,0.36),warm)*min(s,3.4)*(0.020+0.022*warm)*uSunAt.z*mix(0.45,1.0,smoothstep(0.05,0.55,length((vU-uSunAt.xy)*vec2(uPx.y/uPx.x,1.0))));
    // the sun straight into the lens: pale rings and discs on the line through the middle of the picture, a thin streak; gone as soon as something stands before it
    if(uLite<0.5){ vec2 as=vec2(uPx.y/uPx.x,1.0); vec2 sn=uSunAt.xy; vec2 on=smoothstep(vec2(-0.04),vec2(0.06),sn)*smoothstep(vec2(1.04),vec2(0.94),sn); float see=on.x*on.y*uSunAt.z; if(see>0.01){ see*=0.2*(texture2D(uTex,sn).a+texture2D(uTex,sn+vec2(0.012,0.0)).a+texture2D(uTex,sn-vec2(0.012,0.0)).a+texture2D(uTex,sn+vec2(0.0,0.018)).a+texture2D(uTex,sn-vec2(0.0,0.018)).a); vec2 ax=vec2(0.5)-sn; vec3 fl=vec3(0.0);
      float a1=length((vU-sn-ax*0.55)*as)/0.045; float a2=length((vU-sn-ax*1.30)*as)/0.075; float a3=length((vU-sn-ax*1.62)*as)/0.030; float a4=length((vU-sn-ax*2.10)*as)/0.150; fl+=vec3(1.0,0.74,0.42)*smoothstep(1.0,0.75,a1)*0.024; fl+=vec3(0.45,0.85,0.62)*smoothstep(1.0,0.85,a2)*(0.25+0.75*smoothstep(0.4,1.0,a2))*0.020; fl+=vec3(0.95,0.55,0.60)*smoothstep(1.0,0.6,a3)*0.026; fl+=vec3(0.50,0.62,1.0)*smoothstep(1.0,0.92,a4)*smoothstep(0.55,1.0,a4)*0.018;
      vec2 e=(vU-sn)*as; fl+=vec3(1.0,0.86,0.66)*exp(-abs(e.y)*130.0)*exp(-abs(e.x)*4.5)*0.050; float ha=length(e); fl+=mix(vec3(1.0,0.55,0.35),vec3(0.45,0.65,1.0),smoothstep(0.215,0.245,ha))*smoothstep(0.205,0.222,ha)*smoothstep(0.252,0.235,ha)*0.010; m+=fl*uSunC*min(see,1.0); } } }
  // the grain of stone and brick stands out: a little sharpening where no hard edge is
  m=clamp(m+vec3((e-(a+b+c+d)*0.25)*mix(0.34,0.60,uStill)*(1.0-smoothstep(0.05,mix(0.18,0.34,uStill),hi-lo))),0.0,1.0);
  // what is bright glows a little into what is beside it
  if(uLite<0.5&&uFull<0.5){ vec3 gl=vec3(0.0); for(int i=0;i<8;i++){ float t=float(i)*0.785+0.4; gl+=max(vec3(0.0),texture2D(uTex,vU+vec2(cos(t),sin(t))*uPx*(i-(i/2)*2==0?5.0:12.0)).rgb-0.78); } m+=gl*vec3(0.17,0.145,0.105); }
  float g=dot(m,l); m=clamp(mix(vec3(g),m,1.18),0.0,1.0); m=mix(m,m*m*(3.0-2.0*m),0.10); m*=mix(vec3(0.985,1.0,1.02),vec3(1.012,1.002,0.982),smoothstep(0.15,0.75,g)); vec2 v=vU-0.5; m*=1.0-dot(v,v)*(uOld>0.5&&uOld<1.5?0.62:0.34);
  // the picture's own style: like a film, warm and faded, vivid, or drawn
  if(uOld>0.5){ float y=dot(m,l); if(uOld<1.5){ m=mix(m,m*m*(3.0-2.0*m),0.45); m=mix(m*vec3(0.90,1.02,1.12),m*vec3(1.10,1.0,0.86),smoothstep(0.18,0.72,y)); } else if(uOld<2.5){ m=mix(vec3(y),m,0.86)*vec3(1.06,1.0,0.88)*0.94+vec3(0.045,0.035,0.03); } else if(uOld<3.5){ m=mix(vec3(y),m,1.38); m=mix(m,m*m*(3.0-2.0*m),0.30); } else { float q=floor(y*6.0+0.5)/6.0; m=mix(vec3(y),m,1.30)*mix(1.0,(q+0.04)/max(y+0.04,0.05),0.55); m*=1.0-0.62*smoothstep(0.13,0.34,hi-lo); } m=clamp(m,0.0,1.0); }
  gl_FragColor=vec4(m*uFade,1.0); }"""
}

/** Where the sun stands and what light it gives, from the sun's own time of day, the day of the year and the weather. [sun] is where the light comes from (the moon's at night), [sol] the sun itself; [cov]: low cloud, high cloud, how closed, how dark. */
internal class SLight(val sun: FloatArray, val sunC: FloatArray, val amb: FloatArray, val low: FloatArray, val high: FloatArray, val moon: FloatArray, val night: Float, val cloud: Float, val fog: Float, val wet: Float, val snow: Float, val fall: Int, val power: Float, val sol: FloatArray = sun, val cov: FloatArray = FloatArray(4), val wind: FloatArray = FloatArray(2)) {
    /** How much a drifting cloud takes off the sun, and from which part of the noise on. */
    val passing: Float get() = if (cov[0] in .12f..(.93f) && night < .5f) .62f else 0f; val passFrom: Float get() = 1.02f - .86f * cov[0]
    /** Sunlight as the rooms take it, whose own curve is a simpler one. */
    val indoor: FloatArray get() = FloatArray(3) { sunC[it] * .66f }
    companion object {
        private fun s(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
        private fun m(a: FloatArray, b: FloatArray, t: Float) = FloatArray(3) { a[it] + (b[it] - a[it]) * t }
        private fun c(vararg v: Double) = FloatArray(v.size) { v[it].toFloat() }
        /** Evenings, as photographs of them are: gold, orange, red, pink, violet. The sun's light, what the sky gives, the sky low down and high up, how high the sun stands (its sine), how many lamps are lit. */
        val EVES = arrayOf(floatArrayOf(3.7f, 2.50f, 1.30f, .74f, .68f, .74f, 1.08f, .80f, .52f, .17f, .32f, .68f, .20f, .05f), floatArrayOf(3.7f, 2.02f, .86f, .72f, .62f, .70f, 1.14f, .64f, .34f, .15f, .25f, .56f, .14f, .12f),
            floatArrayOf(3.5f, 1.50f, .70f, .72f, .56f, .66f, 1.12f, .46f, .30f, .17f, .19f, .48f, .10f, .20f), floatArrayOf(3.3f, 1.80f, 1.35f, .74f, .62f, .78f, 1.12f, .60f, .68f, .26f, .29f, .66f, .12f, .16f), floatArrayOf(2.6f, 1.40f, 1.20f, .64f, .56f, .80f, .92f, .54f, .72f, .17f, .17f, .50f, .085f, .30f))
        /** The hour of the afternoon at which the sun stands as low as evening [mood] wants it. */
        fun evening(mood: Int, day: Int, lat: Float): Float { val r = Math.PI / 180; val dec = 23.44 * r * Math.sin(2 * Math.PI * (284 + day) / 365); val la = lat * r; return (12 + Math.acos(((EVES[mood][12] - Math.sin(la) * Math.sin(dec)) / (Math.cos(la) * Math.cos(dec))).coerceIn(-1.0, 1.0)) / r / 15).toFloat() }
        /** [sky]: 0 clear, 1 some cloud, 2 rain, 3 snow, 4 fog, 5 storm; [at] the whole weather and [moon] where the moon is, when they are known. */
        fun of(hour: Float, day: Int, lat: Float, sky: Int, power: Float, at: SWeather = SWeather.of(sky, power), moon: FloatArray? = null, mood: Int = -1): SLight {
            val r = Math.PI / 180; val dec = 23.44 * r * Math.sin(2 * Math.PI * (284 + day) / 365); val h = (hour - 12) * 15 * r; val la = lat * r
            val el = Math.sin(la) * Math.sin(dec) + Math.cos(la) * Math.cos(dec) * Math.cos(h); val east = -Math.cos(dec) * Math.sin(h); val north = Math.cos(la) * Math.sin(dec) - Math.sin(la) * Math.cos(dec) * Math.cos(h); val e = el.toFloat()
            val night = 1 - s(-.16f, .05f, e); val warm = 1 - s(.05f, .50f, e); val day1 = s(-.02f, .22f, e); val wx = sky >= 2; val grey = if (wx) 1f else s(.72f, 1f, at.low); val up = Math.max(el, .07); val n = Math.sqrt(east * east + north * north + up * up)
            // sunlight as the air lets it through: the lower the sun the more air, and the blue is lost first
            val eh = e.coerceIn(0f, 1f).toDouble(); val air = 1 / (eh + .15 * Math.pow(Math.toDegrees(Math.asin(eh)) + 3.885, -1.253)); val sunC = FloatArray(3) { i -> (floatArrayOf(4.05f, 4.0f, 4.0f)[i] * Math.exp(-doubleArrayOf(.115, .155, .265)[i] * minOf(air, 9.0))).toFloat() * s(-.03f, .07f, e) * (1 - .97f * grey) * (1 - .12f * at.high) }
            var amb = m(m(c(.105, .135, .225), c(.36, .36, .50), s(-.22f, -.01f, e)), c(.60, .69, .86), s(-.01f, .40f, e))
            amb = m(amb, m(c(.10, .115, .16), if (sky == 3) c(1.25, 1.31, 1.40) else if (sky == 5) c(.60, .66, .74) else c(1.22, 1.30, 1.40), day1), .90f * grey)
            var low = m(m(c(.030, .042, .082), c(.70, .54, .48), s(-.18f, .0f, e)), c(.66, .90, 1.24), s(.03f, .36f, e)); var high = m(m(c(.004, .008, .024), c(.095, .150, .34), s(-.2f, .0f, e)), c(.085, .235, .72), s(.0f, .34f, e))
            low = m(low, m(c(.050, .056, .078), if (sky == 3) c(1.12, 1.17, 1.24) else if (sky == 4) c(1.0, 1.04, 1.09) else if (sky == 5) c(.38, .43, .49) else c(.92, .99, 1.08), day1), .94f * grey); high = m(high, m(c(.020, .025, .042), if (sky == 3) c(.62, .67, .74) else if (sky == 4) c(.90, .94, .99) else if (sky == 5) c(.17, .20, .25) else c(.52, .58, .67), day1), .94f * grey)
            // an evening of its own colours, whatever the season makes of it
            val eve = mood in EVES.indices && sky < 2; var dusk = night; if (eve) { val q = EVES[mood]; for (i in 0..2) { sunC[i] = q[i]; amb[i] = q[3 + i]; low[i] = q[6 + i]; high[i] = q[9 + i] }; dusk = q[13] }
            // the eye opens as the light goes
            val eye = Math.pow((5.4 / (sunC[0] * .3 + sunC[1] * .6 + sunC[2] * .1 + 2.2 * amb[1])).coerceIn(1.0, 4.2), .62).toFloat().let { if (eve) 1f else 1f + (it - 1f) * (1f - night) * (1f - .8f * grey) }; for (v in listOf(sunC, amb, low, high)) for (i in 0..2) v[i] *= eye
            val a = (hour + 12) % 24; val ma = (a - 12) * 15 * r; val mo = moon ?: doubleArrayOf(-Math.sin(ma) * .8, -.45, .35 + .5 * Math.cos(ma).coerceAtLeast(0.0)).let { v -> val q = Math.sqrt(v.sumOf { it * it }); FloatArray(3) { (v[it] / q).toFloat() } }
            val sol = floatArrayOf(east.toFloat(), north.toFloat(), e); val sun = if (night > .9f) mo.copyOf().also { if (it[2] < .25f) { val q = kotlin.math.sqrt((1 - .0625f) / (it[0] * it[0] + it[1] * it[1]).coerceAtLeast(1e-4f)); it[0] *= q; it[1] *= q; it[2] = .25f } } else floatArrayOf((east / n).toFloat(), (north / n).toFloat(), (up / n).toFloat())
            // moonlight: a little, by how much of the moon is lit and how high it stands
            if (night > .9f) { val full = .5f - .5f * (sol[0] * mo[0] + sol[1] * mo[1] + sol[2] * mo[2]); val k = s(-.02f, .25f, mo[2]) * full * full * (1 - .9f * grey) * s(.9f, 1f, night); sunC[0] = .10f * k; sunC[1] = .125f * k; sunC[2] = .18f * k }
            return SLight(sun, sunC, amb, low, high, mo, dusk, if (wx) 1f else at.low, at.sight, if (sky == 2 || sky == 5) .55f + .45f * power else at.damp, at.lying, when (sky) { 2, 5 -> 1; 3 -> 2; else -> 0 }, power, sol, floatArrayOf(if (wx) 1f else at.low, at.high, grey, if (sky == 5) 1f else if (sky == 4) -.9f else if (sky == 2) .35f + .3f * power else .15f * grey), floatArrayOf(at.wx, at.wy))
        }
    }
}
