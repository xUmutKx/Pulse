'use strict';
// Kovan Altı: the hero's movement. The same file runs in the game and in _build/worldgen.js + check.js (node), so what the checker proves is what the player can do.
const T=32,DT=1/120,CW=24,CH=14; // tile size, fixed step, a map cell in tiles
const PH={run:236,g:1900,jump:668,dj:596,fall:640,slide:92,dashV:640,dashT:.2,dashCd:.5,slam:900,buf:.05,coy:.085,hw:9,h:36};
// . air  # rock  - one-way  ^ spikes  h slick wax  s soft floor (auger)  v veil  m spring cap  i ice  c page (crumbles)  w water  b cracked wall  G arena gate  L latched door  t tacky resin
const SOLID={'#':1,h:1,s:1,v:1,m:1,i:1,b:1,G:1,L:1,t:1};
function newBody(x,y){return{x,y,vx:0,vy:0,face:1,gr:0,coy:0,jb:0,db:0,wall:0,wc:0,wl:0,wd:0,dj:0,ad:1,dash:0,dd:1,cd:0,slam:0,drop:0,st:0,hurt:0,ev:0,cut:0,wet:0,safeX:x,safeY:y}}
/* w: {W,H,at(tx,ty)} ; A: {dash,claw,auger,wing,veil}; i: {mx,down,jp,jh,dp,sp} ; p.ev collects: 1 jump 2 double 4 land 8 dash 16 slam hit 32 spring 64 wall jump 128 spikes 256 slam start */
function solidFor(p,c,A){if(!SOLID[c])return 0;if(c==='s'&&p.slam)return 0;if(c==='v'&&((p.dash>0&&A.veil)||p.inV))return 0;return 1}
function step(p,i,w,A,dt){
  p.ev=0;const hw=PH.hw,h=PH.h,sm=A.spd||1;
  p.coy-=dt;p.cd-=dt;p.wl-=dt;p.wc-=dt;p.drop-=dt;p.jb-=dt;p.db-=dt;
  if(i.jp)p.jb=PH.buf+dt;if(i.dp)p.db=PH.buf+dt;
  const mid=w.at(Math.floor(p.x/T),Math.floor((p.y-h*.5)/T));p.wet=mid==='w'?1:0;
  p.inV=0;for(const ox of[-hw,hw])for(const oy of[-2,-h/2,-h+2])if(w.at(Math.floor((p.x+ox)/T),Math.floor((p.y+oy)/T))==='v')p.inV=1;
  if(p.inV&&!(A.veil))p.inV=1;
  const under=w.at(Math.floor(p.x/T),Math.floor((p.y+3)/T));
  if(p.gr){p.coy=PH.coy;p.dj=1;p.ad=1}
  // auger
  if(i.sp&&A.auger&&!p.slam&&p.dash<=0){p.slam=1;p.st=0;p.ev|=256;p.vx=0}
  // dash
  if(p.db>0&&A.dash&&p.dash<=0&&p.cd<=0&&p.ad&&!p.slam){p.db=0;p.dash=PH.dashT*(A.dashLen||1);p.cd=PH.dashT+PH.dashCd*(A.dashCd||1);p.dd=p.wall&&p.wc>0&&!p.gr?-p.wall:(i.mx||p.face);p.face=p.dd;if(!p.gr)p.ad=0;p.ev|=8}
  if(p.dash>0){p.dash-=dt;p.vx=p.dd*PH.dashV;p.vy=0;if(p.dash<=0)p.vx=p.dd*PH.run*sm}
  else if(p.slam){p.st+=dt;p.vx=0;p.vy=p.st<.12?-60:PH.slam}
  else{
    let mx=i.mx,ac=p.gr?(under==='i'?520:3200):2600,top=PH.run*sm*(under==='t'&&p.gr?.62:1)*(p.wet?.8:1);
    if(p.wl>0){mx=p.wd;ac=9e9}
    const tv=mx*top,d=tv-p.vx;p.vx+=Math.sign(d)*Math.min(Math.abs(d),ac*dt);
    if(i.mx&&p.wl<=0)p.face=i.mx;
    const g=p.wet?PH.g*.55:PH.g;p.vy+=g*dt;
    if(p.cut&&!i.jh&&p.vy<-200){p.vy*=.45;p.cut=0}
    if(p.vy>0)p.cut=0;
    const cap=p.wet?300:PH.fall;if(p.vy>cap)p.vy=cap;
    if(p.wall&&A.claw&&!p.gr&&p.vy>PH.slide&&i.mx===p.wall){p.vy=PH.slide;p.sl=1;p.dj=1;p.ad=1}else p.sl=0;
    if(p.jb>0){
      if(p.gr&&i.down&&p.ow){p.drop=.16;p.jb=0;p.gr=0;p.coy=0}
      else if(p.gr||p.coy>0){p.vy=-PH.jump;p.jb=0;p.coy=0;p.gr=0;p.cut=1;p.ev|=1}
      else if(A.claw&&p.wc>0){p.vy=-PH.jump*.93;p.wl=.11;p.wd=-p.wc2;p.vx=p.wd*PH.run*sm;p.face=p.wd;p.jb=0;p.wc=0;p.cut=1;p.dj=1;p.ad=1;p.ev|=64}
      else if(A.wing&&p.dj){p.vy=-PH.dj;p.dj=0;p.jb=0;p.cut=1;p.ev|=2}
      else if(p.wet){p.vy=-430;p.jb=0;p.cut=0;p.ev|=1}
    }
  }
  // x
  p.wall=0;let nx=p.x+p.vx*dt;
  if(p.vx){const s=Math.sign(p.vx),ex=nx+s*hw,tx=Math.floor(ex/T);let hit='';
    for(const oy of[-1,-h*.5,-h+1]){const c=w.at(tx,Math.floor((p.y+oy)/T));if(solidFor(p,c,A)){hit=c;break}}
    if(hit){nx=s>0?tx*T-hw-.01:(tx+1)*T+hw+.01;p.wall=s;p.vx=0;if(p.dash>0&&p.dash<PH.dashT-.02)p.dash=0;
      if(hit!=='h'&&hit!=='G'&&hit!=='v'&&!p.gr){p.wc=.1;p.wc2=s}else if(hit==='h'||hit==='G'||hit==='v')p.wall=0}}
  p.x=nx;
  // y
  let ny=p.y+p.vy*dt;const was=p.gr;p.gr=0;p.ow=0;
  if(p.vy>=0){const ty=Math.floor(ny/T),py=Math.floor((p.y-.02)/T);let land='',only=1;
    for(const ox of[-hw+1,hw-1]){const c=w.at(Math.floor((p.x+ox)/T),ty);
      if(solidFor(p,c,A)){land=c;only=0}
      else if((c==='-'||c==='c')&&ty>py&&p.drop<=0&&!p.slam){if(!land)land=c}}
    if(land){ny=ty*T-.01;p.gr=1;p.ow=only;if(!was&&p.vy>120)p.ev|=4;p.landC=land;
      if(p.slam){p.slam=0;p.ev|=16;p.cd=.1}
      if(land==='m'){p.vy=-1010;p.gr=0;p.dj=1;p.ad=1;p.cut=0;p.ev|=32}else p.vy=0}}
  else{const ty=Math.floor((ny-h)/T);for(const ox of[-hw+1,hw-1]){const c=w.at(Math.floor((p.x+ox)/T),ty);if(solidFor(p,c,A)){ny=(ty+1)*T+h+.01;p.vy=0;p.cut=0;break}}}
  p.y=ny;
  // spikes, with a forgiving box
  for(const ox of[-hw+4,hw-4])for(const oy of[-4,-h+8]){const px=p.x+ox,py=p.y+oy,tx=Math.floor(px/T),ty=Math.floor(py/T);if(w.at(tx,ty)==='^'&&py>ty*T+9)p.ev|=128}
}
if(typeof module!=='undefined')module.exports={T,DT,CW,CH,PH,SOLID,newBody,step,solidFor};
