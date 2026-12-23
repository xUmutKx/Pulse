package com.umutk.pulse.extras.maps

/** What the graphics chip runs for the street: every surface is drawn from numbers (plaster, windows, glass, asphalt, leaves, water), lit by one sun with real shadows. */
internal object StreetShader {
    const val VS = """
uniform mat4 uM; uniform mat4 uLight; uniform vec4 uAt; uniform vec4 uMove; uniform float uZ; uniform float uTime;
attribute vec3 aP; attribute vec4 aN; attribute vec4 aC; attribute vec3 aT;
varying vec4 vC; varying vec3 vT; varying vec3 vP; varying vec3 vN; varying vec4 vL;
void main(){
  vec3 p=aP*uMove.w; vec3 n=aN.xyz/127.0; float part=aN.w<0.0?aN.w+256.0:aN.w;
  if(part>0.5&&uMove.w>0.0){
    if(part<4.5){
      float side=(part<1.5||part>3.5)?1.0:-1.0; bool leg=part<2.5;
      float top=(leg?0.9:1.37)*uMove.w; float len=(leg?0.44:0.27)*uMove.w; float t=max(0.0,top-p.z); float a=min(t,len); float b=t-a; float r1; float r2;
      if(leg){ if(uMove.z>0.5&&uMove.z<1.5){ r1=1.52; r2=0.05; } else { r1=side*uMove.x*0.5; r2=r1-max(0.0,-side*uMove.y)*0.95*step(0.01,abs(uMove.x)+abs(uMove.y)); } }
      else { r1=-side*uMove.x*0.42; r2=r1+0.3; if(uMove.z>0.5&&uMove.z<1.5){ r1=0.55; r2=1.45; } else if(uMove.z>1.5&&uMove.z<2.5){ r1=1.9+0.7*side*uMove.x; r2=2.6; } else if(uMove.z>2.5){ if(part<3.5){ r1=0.75+0.18*uMove.x; r2=2.1+0.25*uMove.y; } } r1=-r1*-1.0; }
      if(t>0.0){ float y0=p.y; p.y=y0*cos(r1)+sin(r1)*a+sin(r2)*b; p.z=top-cos(r1)*a-cos(r2)*b+y0*sin(r1); }
    } else if(part<6.5){ p.z+=abs(p.x)*uMove.x*0.75; p.x*=1.0-abs(uMove.x)*0.18; }
    else { float s=part<7.5?1.0:-1.0; float h=max(0.0,0.24*uMove.w-p.z); p.y+=s*uMove.x*h*0.9; }
  }
  p=vec3(p.x*uAt.w+p.y*uAt.z+uAt.x,-p.x*uAt.z+p.y*uAt.w+uAt.y,p.z+uZ);
  vN=vec3(n.x*uAt.w+n.y*uAt.z,-n.x*uAt.z+n.y*uAt.w,n.z);
  if(aT.z>28.5&&aT.z<29.5) p.xy+=vec2(sin(uTime*1.6+p.x*0.9+p.y*0.4),cos(uTime*1.3+p.y*0.8))*0.05*aT.y; else if(aT.z>14.5&&aT.z<15.5){ p.xy+=vec2(sin(uTime*1.3+p.x*0.7+p.z),cos(uTime*1.1+p.y*0.6+p.z*0.8))*0.022*max(0.0,p.z-0.6); }
  vC=vec4(aC.rgb/255.0,aC.a); vT=aT; vP=p; vL=uLight*vec4(p+vN*0.05,1.0); gl_Position=uM*vec4(p,1.0);
}"""

    const val FS = """
precision highp float;
uniform vec3 uEye; uniform vec3 uSun; uniform vec3 uSunC; uniform vec3 uAmb; uniform vec3 uLow; uniform vec3 uHigh; uniform vec3 uTint; uniform vec3 uTint2;
uniform float uNight; uniform float uFog; uniform float uTime; uniform float uWet; uniform float uIn; uniform float uShade; uniform float uSnow; uniform sampler2D uTex; uniform sampler2D uMap;
uniform vec4 uPane[8]; uniform vec2 uPaneZ[8]; uniform float uPanes; uniform vec3 uRay;
varying vec4 vC; varying vec3 vT; varying vec3 vP; varying vec3 vN; varying vec4 vL;
// the way from this point to the sun, followed out through the windows of the room
float beam(vec3 p){ float s=0.0; for(int i=0;i<8;i++){ if(float(i)>=uPanes) break; vec4 w=uPane[i]; float t=w.x>0.5?(w.y-p.y)/uRay.y:(w.y-p.x)/uRay.x; if(t<0.02||t>40.0) continue; vec3 q=p+uRay*t; float a=w.x>0.5?q.x:q.y; float e=0.012+t*0.010; float m=smoothstep(w.z-e,w.z+e,a)*smoothstep(w.w+e,w.w-e,a)*smoothstep(uPaneZ[i].x-e,uPaneZ[i].x+e,q.z)*smoothstep(uPaneZ[i].y+e,uPaneZ[i].y-e,q.z); float b=abs(a-(w.z+w.w)*0.5); m*=smoothstep(0.018,0.018+e*1.4,b); s=max(s,m); } return s; }
float h1(vec2 p){ p=fract(p*vec2(0.1031,0.1030)); p+=dot(p,p.yx+33.33); return fract((p.x+p.y)*p.x); }
float vn(vec2 p){ vec2 i=floor(p); vec2 f=fract(p); f=f*f*(3.0-2.0*f); return mix(mix(h1(i),h1(i+vec2(1.0,0.0)),f.x),mix(h1(i+vec2(0.0,1.0)),h1(i+vec2(1.0,1.0)),f.x),f.y); }
// the colour of a lawn at a place: the ground and the blades that stand on it share it, so neither stands out
vec3 turf(vec2 g){ float w=vn(g*0.11)*0.6+vn(g*0.47+5.0)*0.4; vec3 c=mix(vec3(0.125,0.235,0.070),vec3(0.230,0.330,0.115),smoothstep(0.25,0.80,w)); return mix(c,vec3(0.36,0.32,0.15),0.45*smoothstep(0.66,0.86,vn(g*0.33+11.0))); }
vec3 tone(vec3 x){ return clamp(x*(1.0+x*0.055)/(1.0+x*0.56)*1.32,0.0,1.0); }
vec3 sky(vec3 d){ return mix(uLow,uHigh,pow(clamp(d.z,0.0,1.0),0.55)); }
// one leaf of a net of them: x over 0 outside it, y and z its own chance, w how far from its middle rib
vec4 leafAt(vec2 q,float s){ vec2 i=floor(q); vec2 f=fract(q)-0.5; float r=h1(i+s); f+=0.22*vec2(r-0.5,h1(i+s+5.0)-0.5); float a=r*6.283; f=vec2(f.x*cos(a)-f.y*sin(a),f.x*sin(a)+f.y*cos(a)); return vec4(abs(f.y)*1.15+f.x*f.x*0.95-0.24-0.07*r,h1(i+3.0+s),h1(i+11.0+s),f.y); }
float unpack(vec4 c){ return dot(c,vec4(1.0,1.0/255.0,1.0/65025.0,1.0/16581375.0)); }
float sun(){ if(uShade<0.01) return 1.0; vec3 q=vL.xyz*0.5+0.5; vec2 e=abs(vL.xy); if(max(e.x,e.y)>0.98||q.z>0.999) return 1.0; float z=q.z-0.0012; float s=0.0; float t=1.0/2048.0;
  s+=step(z,unpack(texture2D(uMap,q.xy+vec2(-0.7,-0.3)*t))); s+=step(z,unpack(texture2D(uMap,q.xy+vec2(0.7,-0.5)*t))); s+=step(z,unpack(texture2D(uMap,q.xy+vec2(0.3,0.8)*t))); s+=step(z,unpack(texture2D(uMap,q.xy+vec2(-0.5,0.6)*t)));
  s*=0.25; float edge=smoothstep(0.80,0.98,max(e.x,e.y)); return mix(1.0,mix(s,1.0,edge),uShade); }
void main(){
  float k=floor(vT.z+0.5); vec3 c=vC.rgb; vec3 V=uEye-vP; float d=length(V); V/=d; vec3 N=normalize(vN); if(dot(N,V)<0.0) N=-N;
  float glow=0.0; float gloss=0.0; float shine=0.0; float flat1=step(0.7,N.z); float fine=clamp(1.0-d/45.0,0.0,1.0); vec2 g=vP.xy;
  if(k==7.0||k==21.0){ float a=clamp(1.0-distance(vT.xy,vec2(0.5))*2.0,0.0,1.0); if(k==21.0) gl_FragColor=vec4(0.0,0.0,0.0,a*0.55*(1.0-uNight*0.6)); else gl_FragColor=vec4(c,a*a*0.55*uNight*clamp(1.0-d/140.0,0.0,1.0)); return; }
  if(k==29.0){ // a tuft: fine bent blades in two rows, tall in its middle and thin at its sides, dark at the root and the colour of the lawn under it
    float u=fract(vT.x); float env=1.0-pow(abs(u-0.5)*2.0,2.2); float hit=0.0; float r=0.0; float hh=1.0; vec3 fl=vec3(-1.0);
    for(int j=0;j<2;j++){ float n=j==0?15.0:19.0; float bend=(j==0?0.10:-0.12)*vT.y*vT.y; float x=(u+bend)*n+float(j)*0.4; float i=floor(x); float f=fract(x)-0.5; float q=h1(vec2(i+floor(vT.x)*7.0,vC.a+3.0+float(j)*5.0)); float top=env*(0.35+0.65*q); f+=(q-0.5)*vT.y*1.5; float wd=0.40*(1.0-vT.y/max(top,0.01)); if(vT.y<top&&abs(f)<wd){ hit=1.0; r=q; hh=top; break; } if(vC.a<0.95&&q>0.84&&top>0.45&&length(vec2(f*0.8,(vT.y-top*0.98)*3.4))<0.40){ hit=1.0; fl=vC.a<0.2?vec3(0.93,0.91,0.86):vC.a<0.5?vec3(0.92,0.72,0.16):vec3(0.72,0.26,0.42); break; } }
    if(hit<0.5) discard; if(fl.x>=0.0) c=fl; else { c=turf(g)*(0.50+0.75*vT.y/max(hh,0.3))*(0.82+0.36*r); c=mix(c,c*vec3(1.35,1.18,0.70),0.5*vT.y*r); } N=normalize(vec3(N.xy*0.18,1.0)); }
  if(k==15.0&&vC.a<0.02){ vec2 q=vT.xy; float sd=abs(fract(q.x/3.0)-0.5)*3.0; float ln=q.y*1.0+sd*0.9; float f=abs(fract(ln*5.5)-0.5); float r=h1(vec2(floor(ln*5.5),floor(q.x/3.0))); if(d<60.0&&sd>0.10&&(f>0.33||sd>1.05+0.45*r)) discard; c*=0.42+0.45*r+0.22*sd; if(sd<0.10) c=vec3(0.24,0.19,0.14); }
  else if(k==15.0){ // small leaves in two layers, the upper one lit, the one behind it in its shade; the card's edge is ragged so no square shows
    vec2 mid=(fract(vT.xy/3.0)-0.5)*2.0; float rag=length(mid)+0.45*(vn(vT.xy*2.3+vC.a*9.0)-0.5); if(rag>1.0&&d<120.0) discard;
    vec4 l=leafAt(vT.xy*2.5,vC.a); float back=0.0; if(l.x>0.0){ l=leafAt(vT.xy*2.5+vec2(0.47,0.53),vC.a+3.0); back=1.0; if(l.x>0.0){ if(d<60.0) discard; back=1.4; } }
    c=mix(c,vec3(0.30,0.40,0.17),0.35)*(0.52+0.58*l.y)*(1.0-0.36*back); c=mix(c,c*vec3(1.45,1.16,0.55),0.42*l.z); c*=1.0-0.28*smoothstep(0.05,0.0,abs(l.w))*clamp(1.0-d/16.0,0.0,1.0); c*=0.80+0.34*vn(vP.xy*0.9+vP.z*0.7); }
  else if(k==2.0||k==3.0){
    vec3 T=normalize(vec3(-N.y,N.x,0.0001)); float st=floor(vC.a+0.5); float lookZ=-V.z; float into=max(0.05,dot(V,N)); float along=-dot(V,T);
    if(k==2.0){
      float win=mod(st,4.0); float bal=mod(floor(st/4.0),4.0); float acc=mod(floor(st/16.0),4.0); vec2 id=floor(vT.xy); vec2 f=fract(vT.xy); float r=h1(id*1.7+3.1);
      bool door=bal>0.5&&id.y>0.5&&mod(id.x,bal+1.0)==1.0;
      vec4 b=win<0.5?vec4(0.27,0.30,0.73,0.80):win<1.5?vec4(0.14,0.30,0.86,0.80):win<2.5?vec4(0.30,0.12,0.70,0.82):vec4(0.03,0.12,0.97,0.90); if(door) b=vec4(0.14,0.04,0.86,0.80);
      vec3 pan=acc<0.5?c*0.94:acc<1.5?vec3(0.24,0.26,0.29):acc<2.5?vec3(0.58,0.41,0.27):vec3(0.66,0.35,0.26);
      if(win<2.5&&id.y>0.5&&acc>0.5&&f.x>b.x-0.13&&f.x<b.z+0.13&&(door||mod(id.x,2.0)<0.5)) c=pan;
      float stain=vn(vec2(vT.x*1.1,vT.y*2.3))*0.5+vn(vec2(vT.x*7.0,vT.y*0.7))*0.5; float mt=mod(floor(st/64.0),4.0); if(k==2.0&&mt>0.5){ vec2 wp=vec2(vT.x*2.95,vT.y*3.05);
        if(mt<1.5){ vec2 bq=vec2(wp.x*4.2,wp.y*12.5); bq.x+=mod(floor(bq.y),2.0)*0.5; vec2 bf=fract(bq); c*=vec3(0.98,0.74,0.62)*(0.78+0.36*h1(floor(bq))); if(bf.y<0.14||bf.x<0.05) c=mix(c,vec3(0.74,0.71,0.66),0.75*fine); }
        else if(mt<2.5){ vec2 bq=vec2(wp.x*1.05,wp.y*2.1); bq.x+=mod(floor(bq.y),2.0)*0.5; vec2 bf=abs(fract(bq)-0.5); c*=0.86+0.22*h1(floor(bq)); c*=1.0-0.36*smoothstep(0.468,0.5,max(bf.x*1.0,bf.y))*clamp(1.0-d/80.0,0.0,1.0); }
        else { c*=0.90+0.10*step(0.12,fract(wp.y*3.2)); c*=1.0-0.18*(1.0-step(0.12,fract(wp.y*3.2)))*fine; } }
      c*=0.90+0.15*stain; c*=1.0-0.14*smoothstep(0.55,0.9,vn(vec2(vT.x*5.0,vT.y*0.5)))*smoothstep(0.3,1.0,fract(vT.y));  c*=1.0-0.12*fine*(1.0-smoothstep(0.0,0.012,abs(f.y-0.985)));
      vec2 w=vec2(0.022,0.02); float fr=step(b.x-w.x,f.x)*step(f.x,b.z+w.x)*step(b.y-w.y,f.y)*step(f.y,b.w+w.y); float gl=step(b.x,f.x)*step(f.x,b.z)*step(b.y,f.y)*step(f.y,b.w);
      // the wall is deep there: the side of the opening is seen from aside
      float sh=0.16*along/into/2.95; float sv=0.16*lookZ/into/3.05; vec2 q=f+vec2(sh,sv); float deep=gl*(1.0-step(b.x,q.x)*step(q.x,b.z)*step(b.y,q.y)*step(q.y,b.w));
      float sill=step(b.x-0.04,f.x)*step(f.x,b.z+0.04)*step(b.y-0.05,f.y)*step(f.y,b.y-0.012);
      if(sill>0.5&&!door&&win<2.5) c=vec3(0.80,0.79,0.76); 
      if(fr>0.5&&gl<0.5) c=win>2.5?vec3(0.23,0.25,0.27):acc>0.5&&acc<1.5?vec3(0.17,0.18,0.20):vec3(0.88,0.88,0.86);
      if(deep>0.5) c*=0.62; else if(gl>0.5){
        vec2 m=(q-b.xy)/(b.zw-b.xy); float n=win<0.5?2.0:win<1.5&&!door?3.0:win>2.5?2.0:2.0; float mx=abs(fract(m.x*n+0.5)-0.5)/n*(b.z-b.x); float bar=step(mx,0.013); if(win>2.5) bar=max(bar,step(abs(m.y-0.62),0.012));
        float lit=step(0.62,r)*uNight; vec3 rf=reflect(-V,N); vec3 sk=sky(vec3(rf.xy,abs(rf.z)+0.05)); sk*=0.8+0.35*vn(vec2(rf.x*6.0+id.x,rf.z*9.0)); float fres=0.22+0.6*pow(1.0-into,3.0);
        // curtains, blinds or the room behind
        float cs=floor(h1(id+17.0)*5.0); vec3 rm=vec3(0.10,0.10,0.11); float cur=0.0;
        if(win<2.5){ if(cs<2.0){ cur=max(step(m.x,0.24+0.12*r),step(0.76-0.12*r,m.x)); } else if(cs<3.0) cur=1.0; else if(cs<4.0) cur=step(1.0-0.55*r,m.y); }
        vec3 cl=mix(vec3(0.93,0.91,0.86),vec3(0.62+0.3*h1(id+2.0),0.60,0.55+0.2*h1(id+5.0)),step(0.7,h1(id+9.0))); cl*=0.80+0.2*sin(m.x*70.0+3.0*sin(m.x*9.0)); if(cs>=3.0) cl=vec3(0.86)*(0.85+0.15*step(0.3,fract(m.y*22.0)));
        rm=mix(rm,cl*(0.42*(1.0-uNight)+0.06),cur*0.85); if(win<2.5&&cs>=2.0&&cs<3.0) rm=mix(vec3(0.16),cl*0.5*(1.0-uNight)+0.05,0.7);
        vec3 warm=mix(vec3(1.0,0.78,0.46),vec3(1.0,0.92,0.76),h1(id+13.0)); rm=mix(rm,mix(warm*(0.55+0.45*m.y),cl*warm*0.75,cur*0.8),lit);
        c=mix(rm,sk,fres*(1.0-0.75*lit)); c=mix(c,win>2.5?vec3(0.2,0.21,0.23):vec3(0.86),bar); glow=lit*(1.0-bar)*0.95; gloss=(1.0-bar)*(1.0-uNight)*0.55; shine=1.0-bar; }
    } else {
      // a shop: the room behind the glass, found by following the eye into a box
      vec3 rd=vec3(-dot(V,T),-V.z,into); float W=4.2; vec2 o=vec2(mod(vT.x+st,W),vT.y); float D=4.6; float H=3.0; float tx=rd.x>0.0?(W-o.x)/rd.x:-o.x/min(rd.x,-0.0001); float ty=rd.y>0.0?(H-o.y)/rd.y:-o.y/min(rd.y,-0.0001); float tz=D/rd.z; float t=min(tx,min(ty,tz)); vec3 at=vec3(o,0.0)+rd*t;
      float eat=mod(floor(st),2.0); vec3 wall=mix(vec3(0.85,0.80,0.70),vec3(0.55,0.60,0.62),h1(vec2(st,1.0))); vec3 rm;
      if(t==tz){ rm=wall; vec2 s=at.xy*vec2(3.2,2.6); vec2 i=floor(s); vec2 f=fract(s); if(eat>0.5){ rm=mix(wall*0.8,vec3(0.46,0.29,0.17),step(at.y,1.05)); vec2 bd=vec2(fract(at.x*0.72),at.y); if(bd.y>1.75&&bd.y<2.45&&bd.x>0.06&&bd.x<0.94){ rm=vec3(0.06,0.07,0.07); float ln=step(0.55,fract(bd.y*11.0))*step(0.14,bd.x)*step(bd.x,0.42+0.4*h1(vec2(floor(bd.y*11.0),floor(at.x*0.72)+st))); rm+=vec3(0.9,0.84,0.66)*ln*0.8; } else if(at.y>1.1&&at.y<1.55){ rm=mix(rm,vec3(1.0,0.86,0.6),0.55); rm=mix(rm,0.3+0.6*vec3(h1(vec2(floor(at.x*9.0),st)),h1(vec2(floor(at.x*9.0),st+2.0)),0.3),step(fract(at.x*9.0),0.6)*step(at.y,1.35)); } } else if(at.y>0.45&&at.y<2.3){ rm=mix(vec3(0.30,0.24,0.2),0.35+0.65*vec3(h1(i+st),h1(i+st+4.0),h1(i+st+8.0)),step(0.16,f.y)*step(0.14,f.x)*step(f.x,0.9)*step(f.y,0.5+0.4*h1(i+2.0))); } }
      else if(t==ty){ if(rd.y>0.0){ rm=vec3(0.86); vec2 l=fract(at.xz*vec2(0.72,0.65)); rm+=step(abs(l.x-0.5),0.2)*step(abs(l.y-0.5),0.1)*0.9; } else { vec2 l=floor(at.xz*2.0); rm=mix(vec3(0.50,0.38,0.27),vec3(0.72,0.70,0.66),step(0.5,h1(vec2(st,3.0))))*(0.9+0.1*mod(l.x+l.y,2.0)); } }
      else rm=wall*0.85;
      // tables and counters as dark shapes half way in
      vec3 mid=vec3(o,0.0)+rd*(1.7/rd.z); float cell=mod(mid.x,1.4); if(1.7/rd.z<t&&mid.y<0.78&&mid.y>0.0&&(mid.y>0.7&&cell<1.05||abs(cell-0.52)<0.04)) rm=eat>0.5?vec3(0.52,0.34,0.19):vec3(0.30,0.21,0.15); if(eat>0.5&&1.7/rd.z<t){ vec2 lp=vec2(mod(mid.x,1.4)-0.52,mid.y-2.15); if(abs(lp.x)<0.18-lp.y*0.6&&abs(lp.y)<0.12) rm=vec3(1.9,1.5,0.9); if(abs(lp.x)<0.008&&lp.y>0.1) rm=vec3(0.1); }
      rm*=(1.0-0.09*min(t,6.0))*mix(0.62,1.25,uNight); vec3 rf=reflect(-V,N); vec3 sk=sky(vec3(rf.xy,abs(rf.z)+0.05)); sk=mix(sk,vec3(0.32,0.33,0.33),step(rf.z,0.04+0.10*vn(vec2(rf.x*9.0,rf.y*9.0)))*0.85); float fres=0.16+0.65*pow(1.0-into,3.0);
      c=mix(rm,sk,fres*(1.0-0.7*uNight)); glow=mix(0.55,1.0,uNight); gloss=0.6*(1.0-uNight); shine=1.0; }
  }
  else if(k==4.0){ c=texture2D(uTex,vT.xy,-1.0).rgb; glow=0.12+0.88*uNight; }
  else if(k==5.0){ vec3 rf=reflect(-V,N); vec3 sk=sky(vec3(rf.xy,abs(rf.z)+0.03)); c=mix(c,sk,0.30+0.55*pow(1.0-abs(dot(V,N)),3.0)); gloss=0.9; shine=1.0; }
  else if(k==6.0){ glow=0.55+0.45*max(uNight,uIn); }
  else if(k==8.0){ c*=uTint; c*=0.93+0.07*sin(vP.z*90.0)*fine; }
  else if(k==9.0) c*=uTint2;
  else if(k==20.0){ c*=uTint; vec3 rf=reflect(-V,N); vec3 sk=sky(vec3(rf.xy,abs(rf.z)*0.9+0.02)); c=mix(c,sk,(0.10+0.55*pow(1.0-abs(dot(V,N)),4.0))*(1.0-0.6*uIn)); gloss=0.8; }
  else if(k==10.0){ float n=vn(g*0.35)*0.5+vn(g*1.7)*0.3+vn(g*0.09)*0.4; c*=0.80+0.28*n; c*=1.0+(h1(floor(g*42.0))-0.5)*0.30*fine; float cr=abs(vn(g*0.8+5.0)-0.5); c*=1.0-0.42*smoothstep(0.012,0.0,cr)*fine; vec2 pq=g*0.13; float patch1=step(0.88,h1(floor(pq)+0.5)); vec2 pf=abs(fract(pq)-0.5); c*=1.0-0.16*patch1*step(max(pf.x,pf.y),0.42)+0.10*patch1*step(abs(max(pf.x,pf.y)-0.42),0.012)*fine; c*=1.0-0.14*smoothstep(0.66,0.85,vn(g*0.55+9.0));
    vec2 mh=fract(g*0.083)-0.5; float mr=length(mh)*12.0; if(h1(floor(g*0.083))>0.55&&mr<0.42){ c=vec3(0.20,0.20,0.21)*(0.8+0.5*step(0.5,fract((g.x+g.y)*9.0))*step(0.5,fract((g.x-g.y)*9.0))); if(mr>0.36) c*=0.55; } gloss=0.12+uWet*0.6; }
  else if(k==11.0){ c*=vec3(0.74,0.75,0.77); vec2 q=g*2.5; vec2 i=floor(q); vec2 f=abs(fract(q)-0.5); float j=smoothstep(0.47,0.5,max(f.x,f.y)); vec2 b6=mod(i,8.0); float zn=h1(floor(g*0.028)+3.0);
    if(b6.x<1.0||b6.y<1.0) c*=vec3(0.80,0.75,0.71); else if(zn>0.72){ vec2 dm=abs(b6-4.5); if(dm.x+dm.y<2.5) c*=vec3(0.95,0.78,0.70); } else if(zn>0.3){ if(mod(b6.x+b6.y,2.0)<1.0) c*=0.84; } else { float cr=length(b6-4.5); if(abs(cr-2.4)<0.6) c*=vec3(0.84,0.88,0.89); }
    c*=0.90+0.20*h1(i); c*=1.0-0.13*smoothstep(0.55,0.8,vn(g*0.9+4.0)); vec2 lf=fract(g*1.3)-0.5; float lh=h1(floor(g*1.3)); if(fine>0.2&&lh>0.93&&length((lf-0.3*(lh-0.96)*10.0)*vec2(1.0,1.8))<0.06) c=mix(vec3(0.55,0.42,0.16),vec3(0.34,0.42,0.16),h1(floor(g*1.3)+4.0)); c*=1.0-0.35*j*fine; c*=0.9+0.16*vn(g*0.7); gloss=0.08+uWet*0.4; }
  else if(k==12.0){ c*=vec3(0.80,0.81,0.82); vec2 q=g*vec2(3.6,5.4); q.x+=mod(floor(q.y),2.0)*0.5; vec2 i=floor(q); vec2 f=abs(fract(q)-0.5); float j=smoothstep(0.42,0.5,max(f.x,f.y)); float r=h1(i); c*=0.80+0.30*r; c=mix(c,c*vec3(1.16,0.86,0.80),step(0.55,vn(g*0.22))*0.8); c*=1.0-0.45*j*fine; gloss=0.06+uWet*0.4; }
  else if(k==13.0){ c=turf(g); float bl=vn(vec2(g.x*46.0+4.0*vn(g*5.0),g.y*13.0)); float b2=vn(vec2(g.x*15.0,g.y*44.0+3.0*vn(g*4.0))); c*=0.86+0.30*(vn(g*2.7)-0.5)+fine*0.75*(0.55*bl+0.45*b2-0.5); c=mix(c,vec3(0.24,0.18,0.11),0.6*smoothstep(0.76,0.88,vn(g*0.9+7.0))*vn(g*6.0)); vec2 cl=fract(g*2.2)-0.5; float ch=h1(floor(g*2.2)); if(ch>0.90&&fine>0.15&&length(cl)<0.17+0.05*sin(atan(cl.y,cl.x)*3.0)) c*=vec3(0.86,1.05,0.88); }
  else if(k==14.0){ vec2 q=g*0.35; float t=uTime*0.55; float e=0.12; float a=vn(q+t*0.7)+0.5*vn(q*2.3-t)+0.25*vn(q*5.1+t*1.6); float ax=vn(q+vec2(e,0.0)+t*0.7)+0.5*vn((q+vec2(e,0.0))*2.3-t)+0.25*vn((q+vec2(e,0.0))*5.1+t*1.6); float ay=vn(q+vec2(0.0,e)+t*0.7)+0.5*vn((q+vec2(0.0,e))*2.3-t)+0.25*vn((q+vec2(0.0,e))*5.1+t*1.6);
    float s=0.9/(1.0+d*0.012); N=normalize(vec3((a-ax)*s,(a-ay)*s,1.0)); vec3 rf=reflect(-V,N); vec3 sk=sky(vec3(rf.xy,abs(rf.z))); float fr=0.04+0.96*pow(1.0-max(0.0,dot(N,V)),5.0); vec3 body=mix(vec3(0.02,0.10,0.15),vec3(0.07,0.27,0.31),0.35+0.4*a*0.5)*(1.0-0.85*uNight); c=mix(body,sk,clamp(fr,0.0,0.92)); c+=uSunC*pow(max(0.0,dot(rf,uSun)),220.0)*1.4; c+=vec3(0.75)*smoothstep(1.32,1.5,a)*0.35*(1.0-uNight)*fine;
    float fg=clamp((d-uFog*0.25)/(uFog*0.75),0.0,1.0); gl_FragColor=vec4(tone(mix(c,uLow,fg*fg)),0.0); return; }
  else if(k==16.0){ vec2 q=vec2(vT.x*0.62,vT.y*1.1); vec2 f=abs(fract(q)-0.5); c*=1.0-0.30*smoothstep(0.485,0.5,max(f.x,f.y))*fine; vec3 rf=reflect(-V,N); c=mix(c,sky(vec3(rf.xy,abs(rf.z))),0.14); gloss=0.3; }
  else if(k==17.0){ float a=fract(vT.x*3.4); float b=fract(vT.y*2.6+0.5*mod(floor(vT.x*3.4),2.0)*0.0); c*=0.62+0.5*sin(a*3.1416); c*=1.0-0.30*smoothstep(0.86,1.0,b); c*=0.86+0.26*h1(floor(vec2(vT.x*3.4,vT.y*2.6))); }
  else if(k==18.0){ float a=vn(vec2(vT.x*2.0,vT.y*26.0+vT.x*0.7)); c*=0.78+0.36*a; c*=1.0-0.25*step(0.965,fract(vT.y*5.5))*fine; gloss=0.12; }
  else if(k==19.0){ vec2 q=vT.xy; vec2 m=abs(q-0.5)*2.0; float e=max(m.x,m.y); vec3 a=c; vec3 b=vec3(0.86,0.76,0.56); vec3 z=c*0.45; float dm=abs(fract(q.x*5.0)-0.5)+abs(fract(q.y*7.0)-0.5); c=mix(a,b,step(dm,0.22)); c=mix(c,z,step(0.22,dm)*step(dm,0.30)); float md=length((q-0.5)*vec2(1.5,2.0)); c=mix(c,z,step(md,0.42)); c=mix(c,b,step(md,0.38)*step(0.33,md)); c=mix(c,a*1.15,step(md,0.33)); if(e>0.78) c=mix(b,z,step(0.5,fract((m.x>m.y?q.y:q.x)*16.0))); if(e>0.93) c=a*0.7; c*=0.88+0.22*h1(floor(q*150.0)); }
  else if(k==22.0){ c*=0.86+0.18*vn(g*1.4)+0.10*h1(floor(g*30.0))*fine; }
  else if(k==23.0){ vec2 q=vec2(vT.x*1.1+floor(vT.y*7.0)*0.37,vT.y*7.0); vec2 i=floor(q); c*=0.80+0.28*h1(i); c*=0.9+0.14*vn(vec2(q.x*2.0,q.y*9.0)); vec2 f=fract(q); c*=1.0-0.4*step(0.95,f.y)-0.3*step(0.985,f.x); gloss=0.25; }
  else if(k==24.0){ vec3 dr=-V; c=dr.z>-0.02+0.09*vn(vec2(atan(dr.x,dr.y)*9.0,1.0))?sky(vec3(dr.xy,max(dr.z,0.0))):mix(uLow*0.62,vec3(0.20,0.23,0.18)*(1.0-0.8*uNight),0.6); glow=1.0; }
  else if(k==25.0){ float a=fract(vT.x*7.5); if(d<60.0&&!(a<0.16||vT.y<0.06||vT.y>0.93)) discard; if(d>=60.0&&mod(gl_FragCoord.x+gl_FragCoord.y,3.0)>1.0) discard; }
  else if(k==26.0){ vec2 q=vec2(vT.x*4.4,vT.y*13.0); q.x+=mod(floor(q.y),2.0)*0.5; vec2 f=fract(q); c*=0.78+0.34*h1(floor(q)); if(f.y<0.13||f.x<0.05) c=mix(c,vec3(0.76,0.73,0.67),0.7*fine); }
  else if(k==27.0){ vec2 q=vT.xy*1.7; vec2 f=fract(q); c*=0.93+0.09*h1(floor(q)); c*=1.0-0.24*step(0.965,max(f.x,f.y)); gloss=0.45; }
  else if(k==28.0){ float wd=smoothstep(0.30,0.52,vn(g*0.13)+0.25*vn(g*1.9)); float bl=vn(vec2(g.x*41.0,g.y*12.0)); c=mix(c*(0.85+0.2*vn(g*7.0)),turf(g)*(0.80+0.40*vn(g*2.6))*(0.72+0.56*bl*fine+0.28*(1.0-fine)),wd*0.94*(1.0-uIn)); c*=0.78+0.22*vn(g*0.4)+0.16*vn(g*2.1)+0.10*(h1(floor(g*24.0))-0.5)*fine; }
  else if(k==30.0){ float sty=floor(vC.a*255.0+0.5); vec2 q=vT.xy; if(sty<1.5){ c*=0.94+0.12*step(0.5,fract(q.x*4.0)); c=mix(c,vec3(0.93,0.90,0.84),step(fract(q.x*4.0),0.05)*0.7); } else if(sty<2.5){ vec2 p=q*vec2(2.6,2.2); p.x+=mod(floor(p.y),2.0)*0.5; vec2 f=fract(p)-0.5; float a=atan(f.y,f.x); float l=length(f); float o=smoothstep(0.03,0.0,abs(l-0.26-0.09*cos(a*4.0)))+smoothstep(0.09,0.06,l); c=mix(c,c*0.72+0.06,o*0.65); } else if(sty<3.5){ if(q.y<1.02){ float pn=abs(fract(q.x*1.6)-0.5); c=vec3(0.93,0.91,0.87)*(1.0-0.16*step(0.42,pn)*step(pn,0.45)); c*=1.0-0.18*step(0.96,q.y); } } else if(sty<4.5){ vec2 p=q*vec2(5.0,5.0); vec2 f=fract(p)-0.5; float r=h1(floor(p)); c=mix(c,mix(vec3(0.55,0.66,0.45),vec3(0.80,0.52,0.48),r),step(length(f-vec2(r-0.5,0.2)*0.5),0.11+0.06*r)*0.7); } else { vec2 p=vec2(q.x+q.y,q.x-q.y)*3.0; vec2 f=abs(fract(p)-0.5); c*=1.0-0.14*step(0.455,max(f.x,f.y)); c=mix(c,vec3(0.93,0.88,0.74),step(length(fract(p+0.5)-0.5),0.075)*0.8); } c*=0.95+0.07*vn(q*1.4); }
  else if(k==1.0){ c*=0.93+0.10*vn(vec2(vT.x*1.7,vT.y*1.3)); }
  else if(k==31.0){ // a stream or canal: the ground is flat, so its bed is looked for along the way one looks: the far bank first, else the water below
    vec2 A=normalize(vN.xy); vec3 r=-V; float dn=max(-r.z,0.015); float du=dot(r.xy,A); bool wild=vC.a<0.5; float D=wild?0.9:1.5; float u=vT.x+du*D/dn; N=vec3(0.0,0.0,1.0); flat1=0.0;
    if(abs(u)>vT.y&&abs(du)>0.0001){ float sd=sign(du); float t=(sd*vT.y-vT.x)/du; float dep=clamp(t*dn/D,0.0,1.0); vec3 q=vP+r*t; float al=dot(q.xy,vec2(-A.y,A.x)); N=normalize(vec3(-A*sd,wild?0.9:0.15)); float ff=clamp(1.0-(d+t)/60.0,0.0,1.0);
      if(wild){ c=mix(vec3(0.34,0.42,0.19),vec3(0.34,0.27,0.18),smoothstep(0.25,0.85,dep+0.35*(vn(vec2(al*1.3,dep*3.0))-0.5)))*(0.65+0.6*vn(vec2(al*3.1,dep*5.0))); }
      else { vec2 b=vec2(al*0.9,dep*D*2.6); b.x+=mod(floor(b.y),2.0)*0.5; vec2 f=abs(fract(b)-0.5); c=vec3(0.60,0.57,0.51)*(0.80+0.30*h1(floor(b)))*(1.0-0.35*smoothstep(0.44,0.5,max(f.x,f.y))*ff)*(0.86+0.2*vn(q.xy*2.0)); c=mix(c,vec3(0.24,0.30,0.18),0.75*smoothstep(0.62,0.95,dep)); }
      c*=1.0-0.45*dep; }
    else { vec3 q=vP+r*D/dn; float t=uTime*0.5; vec2 al=vec2(dot(q.xy,vec2(-A.y,A.x)),u); vec2 p=vec2(al.x*0.7-t,al.y*1.6); float a=vn(p)+0.5*vn(p*2.7-t); float e=vn(p+vec2(0.15,0.0))+0.5*vn((p+vec2(0.15,0.0))*2.7-t); float o=vn(p+vec2(0.0,0.15))+0.5*vn((p+vec2(0.0,0.15))*2.7-t); vec3 w=normalize(vec3((a-e)*0.9,(a-o)*0.9,1.0)); vec3 rf=reflect(r,w); rf.z=abs(rf.z); float fr=0.10+0.75*pow(1.0-max(0.0,dot(-r,w)),3.0);
      float sh=smoothstep(0.0,0.9,vT.y-abs(u)); c=mix(vec3(0.10,0.17,0.13),vec3(0.13,0.29,0.31),sh)*(0.8+0.3*a); c=mix(c,sky(rf)*mix(0.45,1.0,sh),fr); gloss=0.7; shine=0.45; } }
  if(uIn>0.5){ // indoors: lamps from above, the window's light from the side, corners darker
    float l=0.72+0.13*N.z+0.13*N.x+0.07*N.y; if(N.z<-0.5) l=0.80; l*=0.80+0.20*clamp(vP.z/1.2,0.0,1.0); vec3 lit=c*l*mix(vec3(0.98,0.99,1.02),vec3(1.12,0.98,0.80),uWet); if(uSunC.r>0.05&&uRay.z>0.03){ lit+=c*uSunC*beam(vP+N*0.01)*max(0.12,dot(N,uRay))*1.5; lit+=c*uSunC*0.07; } if(k==23.0||k==27.0){ vec3 rf=reflect(-V,N); lit+=vec3(0.16,0.14,0.11)*pow(max(0.0,rf.z),3.0)*gloss; } c=mix(lit,c*(k==24.0?1.0:1.15),glow); gl_FragColor=vec4(tone(c*(1.0-uNight)),0.0); return; }
  if(uSnow>0.0&&k!=4.0&&k!=6.0&&k!=20.0&&k!=8.0&&k!=9.0&&k!=0.0||uSnow>0.0&&k==0.0&&N.z>0.8) c=mix(c,vec3(0.90,0.92,0.95),uSnow*flat1*(0.72+0.28*vn(g*1.3))*(k==10.0?0.62:1.0));
  if(uWet>0.0&&flat1>0.5&&(k==10.0||k==11.0||k==12.0||k==28.0)){ c*=1.0-0.42*uWet; float pud=smoothstep(0.55,0.66,vn(g*0.33)); vec3 rf=reflect(-V,normalize(N+vec3(0.02*sin(g.x*9.0+uTime*7.0),0.02*sin(g.y*8.0+uTime*6.0),0.0)*pud)); c=mix(c,sky(rf),uWet*(0.10+0.55*pud)*(0.12+0.88*pow(1.0-max(0.0,V.z),3.0))); }
  float nl=dot(N,uSun); if(k==15.0) nl=nl*0.66+0.34; float s=max(0.0,nl); if(s>0.0&&uSunC.r>0.02) s*=sun();
  vec3 amb=mix(uAmb*0.62,uAmb,N.z*0.5+0.5); amb*=0.80+0.20*clamp(vP.z*0.8,0.0,1.0)+0.2*flat1*step(vP.z,0.3);
  amb+=uSunC*0.10*(0.5-0.5*N.z)*clamp(1.2-vP.z*0.12,0.0,1.0); vec3 li=amb+uSunC*s; if(k==15.0||k==29.0) li+=uSunC*vec3(0.74,0.88,0.20)*pow(max(0.0,dot(-V,uSun)),2.5)*0.60*(0.35+0.65*min(1.0,s*2.0)); float near1=uNight*0.42*exp(-d/7.0); li+=near1*vec3(1.0,0.86,0.66);
  vec3 o=c*li; if(gloss>0.0){ vec3 hv=normalize(uSun+V); o+=uSunC*pow(max(0.0,dot(N,hv)),mix(24.0,160.0,shine))*gloss*(s>0.0?1.0:0.0)*0.8; }
  o=mix(o,c*(shine>0.5||k==4.0?mix(1.0,1.15,uNight):1.2),max(glow,shine*0.72*(1.0-uNight)));
  float fog=clamp((d-uFog*0.22)/(uFog*0.78),0.0,1.0); fog=fog*fog*(3.0-2.0*fog); float tw=max(0.0,dot(-V,uSun)); vec3 fc=uLow+uSunC*vec3(1.0,0.86,0.62)*(0.16*pow(tw,5.0)+0.06*tw); fog=max(fog,0.30*tw*tw*smoothstep(12.0,140.0,d)*min(1.0,uSunC.r)*(1.0-uWet));
  o=mix(o,fc,fog); gl_FragColor=vec4(tone(o),0.0);
}"""

    /** The street as the sun sees it: only how far everything is. */
    const val DEPTH_FS = """
precision highp float; varying vec4 vC; varying vec3 vT; varying vec4 vL;
float h1(vec2 p){ p=fract(p*vec2(0.1031,0.1030)); p+=dot(p,p.yx+33.33); return fract((p.x+p.y)*p.x); }
void main(){ float k=floor(vT.z+0.5); if(k==29.0) discard; if(k==15.0){ vec2 mid=(fract(vT.xy/3.0)-0.5)*2.0; if(length(mid)>1.0) discard; vec2 q=vT.xy*1.7; vec2 i=floor(q); vec2 f=fract(q)-0.5; float r=h1(i+vC.a); if(length(f)>0.40+0.1*r) discard; } if(k==25.0&&fract(vT.x*7.5)>0.3) discard;
  float z=gl_FragCoord.z; vec4 e=fract(z*vec4(1.0,255.0,65025.0,16581375.0)); e-=e.yzww*vec4(1.0/255.0,1.0/255.0,1.0/255.0,0.0); gl_FragColor=e; }"""

    const val SKY_VS = "attribute vec2 aQ; uniform mat4 uInv; varying vec3 vD; void main(){ vec4 a=uInv*vec4(aQ,1.0,1.0); vD=a.xyz/a.w; gl_Position=vec4(aQ,0.9999,1.0); }"
    /** The sky: its colours by the hour, the sun or the moon, clouds that drift, stars. */
    const val SKY_FS = """
precision highp float; varying vec3 vD; uniform vec3 uSun; uniform vec3 uSunC; uniform vec3 uLow; uniform vec3 uHigh; uniform float uNight; uniform float uTime; uniform float uCloud; uniform vec3 uMoon;
float h1(vec2 p){ p=fract(p*vec2(0.1031,0.1030)); p+=dot(p,p.yx+33.33); return fract((p.x+p.y)*p.x); }
float vn(vec2 p){ vec2 i=floor(p); vec2 f=fract(p); f=f*f*(3.0-2.0*f); return mix(mix(h1(i),h1(i+vec2(1.0,0.0)),f.x),mix(h1(i+vec2(0.0,1.0)),h1(i+vec2(1.0,1.0)),f.x),f.y); }
float fb(vec2 p){ return vn(p)*0.5+vn(p*2.1+3.0)*0.25+vn(p*4.3+7.0)*0.14+vn(p*8.9+1.0)*0.08; }
void main(){ vec3 d=normalize(vD); float z=max(d.z,0.0); vec3 c=mix(uLow,uHigh,pow(z,0.55)); float sd=max(0.0,dot(d,uSun));
  c+=uSunC*(pow(sd,8.0)*0.10+pow(sd,90.0)*0.35)*(1.0-0.7*uCloud); c+=uSunC*smoothstep(0.99955,0.9998,sd)*6.0*(1.0-uCloud);
  if(uNight>0.05){ vec2 q=vec2(atan(d.x,d.y)*52.0,d.z*66.0); vec2 i=floor(q); float r=h1(i); vec2 f=fract(q)-0.5-0.3*vec2(h1(i+2.0)-0.5,h1(i+5.0)-0.5); c+=vec3(0.9,0.94,1.0)*step(0.88,r)*smoothstep(0.13,0.0,length(f))*uNight*smoothstep(0.02,0.25,z)*(0.6+0.4*sin(uTime*(1.0+3.0*r)+r*50.0))*(1.0-uCloud)*(r-0.86)*7.0;
    float md=dot(d,uMoon); vec3 m=vec3(0.96,0.94,0.86); c+=m*smoothstep(0.99930,0.99945,md)*uNight*(0.82+0.18*vn(d.xz*160.0))*(1.0-0.8*uCloud); c+=m*0.10*pow(max(0.0,md),220.0)*uNight; }
  if(z>0.012){ vec2 p=d.xy/(z+0.14)*1.15+vec2(uTime*0.004,uTime*0.0025); float n=fb(p); float e=fb(p+uSun.xy*0.16); float lo=mix(0.52,0.18,uCloud); float a=smoothstep(lo,lo+0.26,n)*smoothstep(0.012,0.16,z); vec3 li=mix(uLow*1.04,vec3(1.0),0.55*(1.0-uNight)); vec3 dk=mix(uHigh*0.55+uLow*0.32,uLow*0.80,0.5); vec3 cl=mix(dk,li,clamp(0.62+(n-e)*3.2,0.0,1.0)); cl+=uSunC*0.20*pow(sd,5.0); cl=mix(cl,vec3(0.07,0.08,0.11),uNight*0.85); cl*=1.0-0.28*uCloud; c=mix(c,cl,a*0.94); }
  gl_FragColor=vec4(clamp(c*(1.0+c*0.12)/(1.0+c*0.34)*1.16,0.0,1.0),clamp((pow(sd,10.0)*0.30+pow(sd,120.0)*0.7)*min(1.0,uSunC.r)*(1.0-0.8*uCloud),0.0,1.0)); }"""

    /** Rain or snow before the eye, in three depths. */
    const val FALL_FS = """
precision highp float; varying vec3 vD; uniform float uTime; uniform float uCloud; uniform float uNight; uniform vec3 uMoon;
float h1(vec2 p){ p=fract(p*vec2(0.1031,0.1030)); p+=dot(p,p.yx+33.33); return fract((p.x+p.y)*p.x); }
void main(){ vec3 d=normalize(vD); float az=atan(d.x,d.y); float a=0.0; for(int i=0;i<3;i++){ float s=float(i); 
    if(uMoon.x<0.5){ vec2 q=vec2(az*(26.0+s*22.0)+d.z*uMoon.y*9.0,d.z*(3.2+s*2.0)+uTime*(5.2-s*0.9)); vec2 g=floor(q); vec2 f=fract(q); float r=h1(g+s*17.0); a+=step(1.0-0.34*uCloud,r)*smoothstep(0.07,0.0,abs(f.x-0.5+0.3*(r-0.9)*8.0))*smoothstep(0.0,0.3,f.y)*smoothstep(1.0,0.5,f.y)*(0.30-s*0.07); }
    else { vec2 q=vec2(az*(9.0+s*8.0)+0.35*sin(uTime*0.8+s+d.z*6.0),d.z*(8.0+s*7.0)+uTime*(1.1-s*0.2)); vec2 g=floor(q); vec2 f=fract(q)-0.5; float r=h1(g+s*13.0); f+=0.35*vec2(h1(g+3.0)-0.5,h1(g+9.0)-0.5); a+=step(1.0-0.5*uCloud,r)*smoothstep(0.12-s*0.02,0.04,length(f))*(0.85-s*0.18); } }
  a*=smoothstep(1.0,0.75,abs(d.z)); vec3 c=uMoon.x<0.5?vec3(0.78,0.84,0.90):vec3(1.0); gl_FragColor=vec4(c*(1.0-0.45*uNight),clamp(a,0.0,0.9)); }"""

    const val POST_VS = "attribute vec2 aQ; varying vec2 vU; void main(){ vU=aQ*0.5+0.5; gl_Position=vec4(aQ,0.0,1.0); }"
    /** The finished picture: smoothed edges, the sun's rays coming past the trees and roofs, a little more colour. */
    const val POST_FS = """
precision mediump float; varying vec2 vU; uniform sampler2D uTex; uniform vec2 uPx; uniform vec3 uSunAt; uniform vec3 uSunC; uniform float uFade;
void main(){ vec3 m=texture2D(uTex,vU).rgb; vec3 l=vec3(0.299,0.587,0.114);
  float a=dot(texture2D(uTex,vU+vec2(-1.0,-1.0)*uPx).rgb,l); float b=dot(texture2D(uTex,vU+vec2(1.0,-1.0)*uPx).rgb,l); float c=dot(texture2D(uTex,vU+vec2(-1.0,1.0)*uPx).rgb,l); float d=dot(texture2D(uTex,vU+vec2(1.0,1.0)*uPx).rgb,l); float e=dot(m,l);
  float lo=min(e,min(min(a,b),min(c,d))); float hi=max(e,max(max(a,b),max(c,d)));
  if(hi-lo>0.06){ vec2 r=vec2(-((a+b)-(c+d)),(a+c)-(b+d)); float q=1.0/(min(abs(r.x),abs(r.y))+max((a+b+c+d)*0.03,0.008)); r=clamp(r*q,-6.0,6.0)*uPx; vec3 s=0.5*(texture2D(uTex,vU-r*0.1667).rgb+texture2D(uTex,vU+r*0.1667).rgb); vec3 t=s*0.5+0.25*(texture2D(uTex,vU-r*0.5).rgb+texture2D(uTex,vU+r*0.5).rgb); float y=dot(t,l); m=(y<lo||y>hi)?s:t; }
  if(uSunAt.z>0.0){ vec2 st=(uSunAt.xy-vU)/14.0; float n=fract(52.98*fract(dot(gl_FragCoord.xy,vec2(0.0671,0.00584)))); vec2 p=vU+st*n; float s=0.0; float w=1.0; for(int i=0;i<13;i++){ vec2 o=step(vec2(0.0),p)*step(p,vec2(1.0)); s+=texture2D(uTex,p).a*w*o.x*o.y; w*=0.93; p+=st; } m+=uSunC*vec3(0.95,0.82,0.58)*s*0.066*uSunAt.z; }
  // what is bright glows a little into what is beside it
  vec3 gl=vec3(0.0); for(int i=0;i<8;i++){ float t=float(i)*0.785+0.4; gl+=max(vec3(0.0),texture2D(uTex,vU+vec2(cos(t),sin(t))*uPx*(i-(i/2)*2==0?5.0:12.0)).rgb-0.78); } m+=gl*vec3(0.17,0.145,0.105);
  float g=dot(m,l); m=clamp(mix(vec3(g),m,1.08),0.0,1.0); m=mix(m,m*m*(3.0-2.0*m),0.22); m*=mix(vec3(0.97,1.0,1.05),vec3(1.035,1.005,0.95),smoothstep(0.15,0.75,g)); vec2 v=vU-0.5; m*=1.0-dot(v,v)*0.34; gl_FragColor=vec4(m*uFade,1.0); }"""
}

/** Where the sun stands and what light it gives, from the sun's own time of day, the day of the year and the weather. */
internal class SLight(val sun: FloatArray, val sunC: FloatArray, val amb: FloatArray, val low: FloatArray, val high: FloatArray, val moon: FloatArray, val night: Float, val cloud: Float, val fog: Float, val wet: Float, val snow: Float, val fall: Int, val power: Float) {
    companion object {
        private fun s(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
        private fun m(a: FloatArray, b: FloatArray, t: Float) = FloatArray(3) { a[it] + (b[it] - a[it]) * t }
        private fun c(vararg v: Double) = FloatArray(v.size) { v[it].toFloat() }
        /** [sky]: 0 clear, 1 some cloud, 2 rain, 3 snow, 4 fog, 5 storm. */
        fun of(hour: Float, day: Int, lat: Float, sky: Int, power: Float): SLight {
            val r = Math.PI / 180; val dec = 23.44 * r * Math.sin(2 * Math.PI * (284 + day) / 365); val h = (hour - 12) * 15 * r; val la = lat * r
            val el = Math.sin(la) * Math.sin(dec) + Math.cos(la) * Math.cos(dec) * Math.cos(h); val east = -Math.cos(dec) * Math.sin(h); val north = Math.cos(la) * Math.sin(dec) - Math.sin(la) * Math.cos(dec) * Math.cos(h); val e = el.toFloat()
            val night = 1 - s(-.16f, .05f, e); val warm = 1 - s(.05f, .66f, e); val day1 = s(-.02f, .22f, e); val grey = when (sky) { 0 -> 0f; 1 -> .25f; else -> 1f }; val up = Math.max(el, .07); val n = Math.sqrt(east * east + north * north + up * up)
            val sunC = m(c(1.92, 1.56, 1.06), c(2.50, 1.24, .46), warm).also { v -> val k = s(-.03f, .07f, e) * (1 - .93f * (if (sky >= 2) 1f else grey * .3f)); for (i in 0..2) v[i] *= k }
            val dusk = c(.37, .35, .46); var amb = m(m(c(.12, .15, .25), dusk, s(-.2f, .02f, e)), c(.31, .40, .58), day1); if (sky >= 2) amb = m(amb, m(c(.14, .16, .22), if (sky == 3) c(.70, .73, .78) else c(.58, .61, .66), day1), .85f)
            var low = m(m(c(.075, .095, .16), c(.98, .62, .40), s(-.18f, .0f, e)), c(.76, .86, .95), s(.03f, .32f, e)); var high = m(m(c(.012, .02, .055), c(.22, .28, .52), s(-.2f, .0f, e)), c(.17, .39, .76), s(.0f, .3f, e))
            if (sky >= 2) { low = m(low, m(c(.09, .10, .14), if (sky == 3) c(.80, .83, .87) else if (sky == 4) c(.74, .76, .78) else c(.63, .67, .71), day1), .92f); high = m(high, m(c(.04, .05, .08), if (sky == 3) c(.62, .66, .72) else if (sky == 4) c(.68, .70, .73) else c(.42, .46, .52), day1), .92f) }
            val a = (hour + 12) % 24; val ma = (a - 12) * 15 * r; val moon = doubleArrayOf(-Math.sin(ma) * .8, -.45, .35 + .5 * Math.cos(ma).coerceAtLeast(0.0)); val mn = Math.sqrt(moon.sumOf { it * it })
            return SLight(floatArrayOf((east / n).toFloat(), (north / n).toFloat(), (up / n).toFloat()), sunC, amb, low, high, FloatArray(3) { (moon[it] / mn).toFloat() }, night, if (sky == 0) .08f else if (sky == 1) .45f else 1f, when (sky) { 4 -> 95f; 2 -> 420f - 160f * power; 5 -> 280f; 3 -> 330f - 130f * power; else -> 1000f }, if (sky == 2 || sky == 5) .55f + .45f * power else 0f, if (sky == 3) .55f + .45f * power else 0f, when (sky) { 2, 5 -> 1; 3 -> 2; else -> 0 }, power)
        }
    }
}
