'use strict';
/* Thin Air: how Suna moves. The same file runs in the game, in the room builder and in the solver (node), so what the solver proves is what the player can do.
   One step is 1/60 s. The state is one flat array: a copy of it is a copy of the whole room. */
const PHYF=()=>{
const T=8,DT=1/60,HW=8,HH=11;
let n=0;const I={};
for(const k of ['X','Y','RX','RY','VX','VY','FACE','STAM','DASH','DTM','DWU','DX','DY','DCD','COY','JB','DB','JVT','JVS','WJT','WJD','GR','CLB','SLD','DRM','PREV','T','DEAD','WON','NOTE','LX','LY','LT','EV','RIDE','LAU','ROPE','KEEP'])I[k]=n++;
const E0=n,{X,Y,RX,RY,VX,VY,FACE,STAM,DASH,DTM,DWU,DX,DY,DCD,COY,JB,DB,JVT,JVS,WJT,WJD,GR,CLB,SLD,DRM,PREV,LX,LY,LT,EV,RIDE,LAU,ROPE,KEEP,DEAD,WON,NOTE}=I,TT=I.T;
const L=1,R=2,U=4,D=8,J=16,K=32,G=64;                     // keys: directions, jump, dash, grab
const C={run:92,acc:1000,red:400,air:.65,g:900,half:42,fall:160,fast:240,jump:108,jh:40,jvt:12,wjh:132,wjt:10,dash:240,dt:9,de:160,cu:46,cd:80,st:110};
// events of a step: what the picture and the sound listen to
const V={jump:1,wall:2,dash:4,land:8,spring:16,refill:32,crumb:64,bell:128,ring:256,dream:512,note:1024,die:2048,cloud:4096,undream:8192,super:16384,basket:32768,hit:65536,boom:131072,cue:262144,toll:524288,inh:1048576,down:2097152};
// a guardian's own clockwork is laid in by boss.js
const BH={step:null};
/* things: c crumbling ledge, s drum (d: 0 up, 1 to the right, -1 to the left), o curl of breath, M moving ice, B basket, T toll block (g), b bell, z bronze (g), y bronze that is there until the bell,
   r rope, u rising air (P,on: a geyser), d dream veil, g ring (dx,dy), k cloud, i icicle, f thorns that breathe (P,on,ph), x thistle wheel (path), n note, others: only for the picture */
const SOLIDK={c:1,M:1,B:1,T:1,z:1,y:1,d:1,k:1};
const CODE={'.':0,'#':1,i:2,'=':3,'^':4,v:5,'<':6,'>':7,q:8};
function compile(r){ // r: {w,h,g:[rows],e:[...],x:[exits],wind,chase,dash}
  r.cells=new Uint8Array(r.w*r.h);
  for(let y=0;y<r.h;y++)for(let x=0;x<r.w;x++)r.cells[y*r.w+x]=CODE[r.g[y][x]]||0;return link(r)}
function link(r){r.sol=[];r.act=[];r.bells=[];r.notes=[];r.moving=[];
  r.e.forEach((e,i)=>{e.i=i;e.s=E0+i*2;e.cx=e.x;e.cy=e.y;if(SOLIDK[e.k])r.sol.push(e);if(e.k==='b')r.bells.push(e);if(e.k==='n')r.notes.push(e);if(e.k==='M'||e.k==='B')r.moving.push(e);r.act.push(e)});
  r.size=E0+r.e.length*2;r.bs=0;if(r.boss&&BH.step){r.bs=r.size;r.size+=BH.slots}return r}
function fresh(r,x,y,face){const s=new Float64Array(r.size);s[X]=x??r.sx;s[Y]=y??r.sy;s[FACE]=face||r.sf||1;s[STAM]=C.st;s[DASH]=r.dash||1;s[GR]=1;if(r.bs)BH.init(r,s);return s}
const cell=(r,tx,ty)=>{if(tx<0)tx=0;else if(tx>=r.w)tx=r.w-1;if(ty<0)ty=0;else if(ty>=r.h){const c=r.cells[(r.h-1)*r.w+tx];return c===1||c===2?c:0}return r.cells[ty*r.w+tx]};
const ease=u=>u<.12?0:u>.88?1:(u=(u-.12)/.76,u*u*(3-2*u));
/** Where a thing on a path is at the time t. */
function pathAt(e,t){const u=(((t+(e.ph||0))%e.P)+e.P)%e.P/e.P;if(e.loop){const a=u*Math.PI*2;e.cx=Math.round(e.x+Math.cos(a)*e.dx);e.cy=Math.round(e.y+Math.sin(a)*e.dy)}else{const f=ease(u<.5?u*2:2-u*2);e.cx=Math.round(e.x+e.dx*f);e.cy=Math.round(e.y+e.dy*f)}}
const BW=12,BS=46; // basket: it waits a moment, then goes; and stays a while at the far end
const bN=e=>e.N||(e.N=Math.max(24,Math.round(Math.hypot(e.dx,e.dy)/2.3)));
function basketAt(e,a){const N=bN(e);let f=0;if(a>BW){const q=a-BW;if(q<=N){const u=q/N;f=u*u*.45+u*.55}else if(q<=N+BS)f=1;else f=Math.max(0,1-(q-N-BS)/(N*2))}e.cx=Math.round(e.x+e.dx*f);e.cy=Math.round(e.y+e.dy*f)}
const tollOn=(e,t)=>((Math.floor(t/(e.P||80))&1)===e.g);
const rung=(r,s,e)=>{let on=0;for(const b of r.bells)if((b.g||0)===(e.g||0)&&s[b.s]>on)on=s[b.s];return on};
/** Is this block there now? */
function there(e,s,r){switch(e.k){case'c':return s[e.s]<100;case'M':case'B':return true;case'T':return tollOn(e,s[TT])&&!s[e.s];case'z':return rung(r,s,e)>0&&!s[e.s];case'y':return rung(r,s,e)<=0&&!s[e.s];case'd':return !s[DRM];default:return false}}
const over=(e,x,y,w,h)=>x<e.cx+e.w&&x+w>e.cx&&y<e.cy+e.h&&y+h>e.cy;
let hitE=null,hitC=0;
function solid(r,s,x,y,w,h){w=w||HW;h=h||HH;hitE=null;hitC=0;
  const x0=Math.floor(x/T),x1=Math.floor((x+w-1)/T),y0=Math.floor(y/T),y1=Math.floor((y+h-1)/T);
  for(let ty=y0;ty<=y1;ty++)for(let tx=x0;tx<=x1;tx++){const c=cell(r,tx,ty);if(c===1||c===2){hitC=c;return true}}
  if(y<-40)return true;
  for(const e of r.sol){if(e.k==='k')continue;if(over(e,x,y,w,h)&&there(e,s,r)){hitE=e;return true}}return false}
/** Something to stand on right under the feet, one-way planks and clouds included. */
function floorAt(r,s,x,y){if(solid(r,s,x,y+1))return hitE?2:1;const b=y+HH;
  if(b%T===0){const ty=b/T;for(let tx=Math.floor(x/T);tx<=Math.floor((x+HW-1)/T);tx++)if(ty>=0&&ty<r.h&&cell(r,tx,ty)===3)return 3}
  for(const e of r.sol)if(e.k==='k'&&s[e.s]<100&&b===e.cy&&x<e.cx+e.w&&x+HW>e.cx){hitE=e;return 4}return 0}
function die(s){if(!s[DEAD]){s[DEAD]=1;s[EV]|=V.die}}
const inDream=(r,s)=>{for(const e of r.sol)if(e.k==='d'&&over(e,s[X],s[Y],HW,HH))return true;return false};
const dreamIn=s=>hitE&&hitE.k==='d'&&s[DTM]>0&&(s[DRM]=1,s[EV]|=V.dream,true);
function moveX(r,s,d){s[RX]+=d;let m=Math.round(s[RX]);if(!m)return false;s[RX]-=m;const g=Math.sign(m);
  while(m){if(!s[DRM]&&solid(r,s,s[X]+g,s[Y])){
      if(dreamIn(s)){s[X]+=g;m-=g;continue}
      // a dash that meets a corner slips past it
      if(s[DTM]>0&&!s[DY]&&!s[LAU]){let ok=0;for(let k=1;k<=4&&!ok;k++)for(const q of[-1,1])if(!(q>0&&s[GR])&&!solid(r,s,s[X],s[Y]+q*k)&&!solid(r,s,s[X]+g,s[Y]+q*k)){s[Y]+=q*k;ok=1;break}if(ok)continue}
      s[RX]=0;return true}s[X]+=g;m-=g}return false}
function moveY(r,s,d){s[RY]+=d;let m=Math.round(s[RY]);if(!m)return false;s[RY]-=m;const g=Math.sign(m);
  while(m){if(!s[DRM]){if(g>0){if(floorAt(r,s,s[X],s[Y])){if(dreamIn(s)){s[Y]+=g;m-=g;continue}s[RY]=0;return true}}
      else if(solid(r,s,s[X],s[Y]-1)){if(dreamIn(s)){s[Y]+=g;m-=g;continue}
        // the head slips round a corner
        let ok=0;for(let k=1;k<=4&&!ok;k++)for(const q of s[VX]<0?[-1,1]:[1,-1])if(!solid(r,s,s[X]+q*k,s[Y]-1)&&!solid(r,s,s[X]+q*k,s[Y])){s[X]+=q*k;ok=1;break}if(ok)continue;s[RY]=0;return true}}
    s[Y]+=g;m-=g}return false}
const appr=(v,t,d)=>v<t?Math.min(t,v+d):Math.max(t,v-d);
/** A wall to hold beside her: 0 none, 1 rock, 2 ice (it cannot be held). */
function wallAt(r,s,dir,far){if(!solid(r,s,s[X]+dir*(far||1),s[Y]))return 0;if(hitE)return hitE.k==='M'||hitE.k==='d'?2:1;return hitC===2?2:1}
function lift(s){if(s[LT]>0){s[VX]+=Math.max(-220,Math.min(220,s[LX]));s[VY]+=Math.max(-130,Math.min(0,s[LY]))}}
function slide(r,s,dx,dy){let g=Math.sign(dx);for(;dx&&!solid(r,s,s[X]+g,s[Y]);dx-=g)s[X]+=g;g=Math.sign(dy);for(;dy&&!solid(r,s,s[X],s[Y]+g);dy-=g)s[Y]+=g}
/** Moves a block and what stands on it or holds it. */
function shift(r,s,e,ox,oy){const nx=e.cx,ny=e.cy,dx=nx-ox,dy=ny-oy;if(!dx&&!dy)return;
  if(s[RIDE]===e.i+1){e.cx=-9999;slide(r,s,dx,dy);e.cx=nx;s[LX]=dx/DT;s[LY]=dy/DT;s[LT]=8}
  if(over(e,s[X],s[Y],HW,HH)&&!s[DRM]){ // pushed
    const a=[];if(dx>0)a.push([e.cx+e.w-s[X],0]);if(dx<0)a.push([e.cx-HW-s[X],0]);if(dy>0)a.push([0,e.cy+e.h-s[Y]]);if(dy<0)a.push([0,e.cy-HH-s[Y]]);let ok=0;
    a.sort((p,q)=>Math.abs(p[0]+p[1])-Math.abs(q[0]+q[1]));for(const[px,py]of a)if(!solid(r,s,s[X]+px,s[Y]+py)){s[X]+=px;s[Y]+=py;ok=1;break}if(!ok)die(s)}}
function windAt(r,t){const w=r.wind;if(!w)return 0;if(!w.P)return w.v;const u=((t+(w.ph||0))%w.P)/w.P;return u<(w.on??.55)?w.v:(w.v2||0)}
/** The front of the frost that follows: its edge in px, or null. */
function frontAt(r,t){const c=r.chase;if(!c)return null;const q=Math.max(0,t-(c.wait||50));return c.d==='U'?r.h*T+30-q*c.v/60:c.d==='L'?r.w*T+40-q*c.v/60:-40+q*c.v/60}
const hurtSpike=(c,s,x,y)=>{const px=x*T,py=y*T,hx=s[X],hy=s[Y];switch(c){case 4:return s[VY]>=0&&hy+HH>py+4&&hx+HW>px+1&&hx<px+7;case 5:return s[VY]<=0&&hy<py+4&&hx+HW>px+1&&hx<px+7;case 6:return s[VX]>=0&&hx+HW>px+4&&hy+HH>py+1&&hy<py+7;case 7:return s[VX]<=0&&hx<px+4&&hy+HH>py+1&&hy<py+7}return false};
const airOn=(e,t)=>!e.P||((t+(e.ph||0))%e.P)<e.on;
/** One step. A: {inf: strength never ends, god, dash: extra breaths} */
function step(r,s,k,A){
  s[EV]=0;if(s[DEAD]||s[WON])return;const pv=s[PREV],jp=(k&J)&&!(pv&J),dp=(k&K)&&!(pv&K);s[PREV]=k;const t=++s[TT];
  const maxD=(r.dash||1)+((A&&A.dash)||0);let mx=((k&R)?1:0)-((k&L)?1:0),my=((k&D)?1:0)-((k&U)?1:0);const inX=mx;
  if(jp)s[JB]=7;else if(s[JB]>0)s[JB]--;if(dp)s[DB]=7;else if(s[DB]>0)s[DB]--;
  if(s[COY]>0)s[COY]--;if(s[DCD]>0)s[DCD]--;if(s[LT]>0)s[LT]--;if(s[JVT]>0)s[JVT]--;
  // the room's own clockwork
  for(const e of r.act){const q=e.s;switch(e.k){
    case'c':if(s[q]>0){s[q]++;if(s[q]===26)s[q]=100;else if(s[q]>=230){if(over(e,s[X],s[Y],HW,HH))s[q]--;else s[q]=0}}break;
    case'k':if(s[q]>0){s[q]++;if(s[q]>=220)s[q]=0}break;
    case'o':case's':case'g':case'b':if(s[q]>0)s[q]--;break;
    case'T':if(tollOn(e,t)){if(!tollOn(e,t-1)||s[q])s[q]=over(e,s[X],s[Y],HW,HH)?1:0}else s[q]=0;break;
    case'z':case'y':{const w=(rung(r,s,e)>0)===(e.k==='z');if(w){if(!s[q+1]||s[q])s[q]=over(e,s[X],s[Y],HW,HH)?1:0}else s[q]=0;s[q+1]=w?1:0;break}
    case'i':if(!s[q]){if(s[Y]>e.y&&Math.abs(s[X]-e.x)<(e.rg||14)&&s[Y]-e.y<150)s[q]=1}else if(s[q]<1000){s[q]++;if(s[q]>16){const f=s[q]-16;s[q+1]=Math.round(f*f*.055);const by=e.y+s[q+1]+e.h,c=cell(r,Math.floor((e.x+4)/T),Math.floor(by/T));if(c===1||c===2||by>r.h*T+20)s[q]=1000}}break;
    case'x':pathAt(e,t);break}}
  if(r.moving.length){s[RIDE]=0;for(const e of r.moving){if(e.k==='M')pathAt(e,t-1);else basketAt(e,s[e.s])}
    // whom does she ride?
    if(!s[DRM])for(const e of r.moving){const top=s[Y]+HH===e.cy&&s[X]<e.cx+e.w&&s[X]+HW>e.cx&&s[VY]>=0,side=s[CLB]&&(s[X]+HW===e.cx||s[X]===e.cx+e.w)&&s[Y]<e.cy+e.h&&s[Y]+HH>e.cy;if(top||side){s[RIDE]=e.i+1;if(e.k==='B'&&!s[e.s]){s[e.s]=1;s[EV]|=V.basket}break}}
    for(const e of r.moving){const ox=e.cx,oy=e.cy;if(e.k==='M')pathAt(e,t);else{if(s[e.s]>0&&++s[e.s]>BW+bN(e)*3+BS)s[e.s]=0;basketAt(e,s[e.s])}shift(r,s,e,ox,oy)}}
  if(r.bs)BH.step(r,s,t);
  // ground
  const fl=s[DRM]||s[VY]<0?0:floorAt(r,s,s[X],s[Y]),onE=fl===2||fl===4?hitE:null,was=s[GR],under=fl===1&&hitC===2;s[GR]=fl?1:0;
  if(fl){if(!was&&s[DTM]<=0)s[EV]|=V.land;s[COY]=7;s[STAM]=C.st;if(s[DCD]<=0&&s[DASH]<maxD&&s[DTM]<=0)s[DASH]=maxD;
    if(onE){if(onE.k==='c'&&!s[onE.s]){s[onE.s]=1;s[EV]|=V.crumb}
      if(onE.k==='k'){if(!s[onE.s])s[onE.s]=1;else if(s[onE.s]>14){s[onE.s]=100;const hi=s[JB]>0||(k&J);s[VY]=hi?-168:-150;s[JVT]=hi?14:0;s[JVS]=-168;s[JB]=0;s[COY]=0;s[GR]=0;s[DASH]=Math.max(s[DASH],maxD);s[EV]|=V.cloud}}}}
  if(A&&A.inf)s[STAM]=C.st;
  // rising air
  let air=0;for(const e of r.act)if(e.k==='u'&&over(e,s[X],s[Y],HW,HH)&&airOn(e,t))air=e.v||118;
  // a new dash
  if(s[DB]>0&&s[DASH]>0&&s[DTM]<=0&&s[DCD]<=0&&!s[DRM]){s[DB]=0;s[DASH]--;s[DWU]=3;s[DTM]=C.dt+3;s[DCD]=12;s[LAU]=0;s[JVT]=0;s[ROPE]=0;s[EV]|=V.dash;s[CLB]=0;s[KEEP]=s[VX]}
  if(s[DRM]){ // inside a dream: straight on, until the far side
    const sp=C.dash*DT;s[RX]+=s[DX]*sp;s[RY]+=s[DY]*sp;let m=Math.round(s[RX]);s[RX]-=m;s[X]+=m;m=Math.round(s[RY]);s[RY]-=m;s[Y]+=m;
    if(!inDream(r,s)){s[DRM]=0;s[DTM]=0;s[DASH]=maxD;s[STAM]=C.st;s[COY]=8;s[EV]|=V.undream;s[VX]=s[DX]*C.de;s[VY]=s[DY]*C.de*(s[DY]<0?.8:1);
      if(solid(r,s,s[X],s[Y])){let ok=0;for(let q=1;q<=5&&!ok;q++)for(const[a,b]of[[0,-q],[0,q],[q,0],[-q,0]])if(!solid(r,s,s[X]+a,s[Y]+b)){s[X]+=a;s[Y]+=b;ok=1;break}if(!ok)die(s)}}
    return touch(r,s,maxD,t,A)}
  if(s[DWU]>0&&s[DTM]>0&&!s[LAU]){ // a breath in: the direction is read at its end
    if(--s[DWU]===0){let dx=mx,dy=my;if(!dx&&!dy)dx=s[FACE];const q=dx&&dy?Math.SQRT1_2:1;s[DX]=dx*q;s[DY]=dy*q;if(dx)s[FACE]=dx;if(s[GR]&&dy>0&&dx){s[DX]=dx*1.12;s[DY]=0}s[VX]=s[DX]*C.dash;s[VY]=s[DY]*C.dash;
      if(dx&&Math.sign(s[KEEP])===dx&&Math.abs(s[KEEP])>Math.abs(s[VX]))s[VX]=s[KEEP]}else{s[VX]=0;s[VY]=0;s[DTM]--;return touch(r,s,maxD,t,A)}}
  if(s[DTM]>0){
    s[DTM]--;
    if(s[JB]>0&&s[COY]>0&&!s[DY]&&!s[LAU]){ // a jump out of a flat dash: long and low
      s[DTM]=0;s[JB]=0;s[COY]=0;s[GR]=0;s[VX]=s[FACE]*250;s[VY]=-C.jump;lift(s);s[JVT]=C.jvt;s[JVS]=s[VY];s[EV]|=V.jump|V.super}
    else if(s[JB]>0&&!s[LAU]&&wjump(r,s,k))s[DTM]=0;
    else if(s[DTM]<=0){if(!s[LAU]){s[VX]=s[DX]*C.de;s[VY]=s[DY]*C.de;if(s[DY]<0)s[VY]*=.75}else{s[VX]*=.72;s[VY]*=.7}s[LAU]=0}
    else{if(moveX(r,s,s[VX]*DT)){if(s[LAU])s[DTM]=0;s[VX]=0}
      if(moveY(r,s,s[VY]*DT)){if(s[LAU])s[DTM]=0;else if(s[VY]>0&&s[DX]){s[DX]=Math.sign(s[DX]);s[VX]=s[DX]*C.dash;s[DY]=0}s[VY]=0}
      return touch(r,s,maxD,t,A)}}
  // rope: no strength needed
  let rope=null;for(const e of r.act)if(e.k==='r'&&over(e,s[X]+2,s[Y],HW-4,HH-2)){rope=e;break}
  if(s[ROPE]>1)s[ROPE]--;
  else if(rope&&((k&G)||(k&U)||s[ROPE]===1)&&s[DTM]<=0&&(s[VY]>=-60||(k&G))&&!(s[GR]&&!(k&U))){
    if(s[ROPE]!==1){s[ROPE]=1;s[VX]=0}const tx=rope.x+rope.w/2-4;if(s[X]!==tx){const d=Math.sign(tx-s[X])*Math.min(2,Math.abs(tx-s[X]));if(!solid(r,s,s[X]+d,s[Y]))s[X]+=d}
    s[VX]=0;s[RX]=0;s[STAM]=Math.min(C.st,s[STAM]+2);s[DASH]=Math.max(s[DASH],maxD);if(mx)s[FACE]=mx;s[VY]=appr(s[VY],my<0?-62:my>0?96:0,1400*DT);s[CLB]=0;s[SLD]=0;
    if(my<0&&s[Y]<=rope.y-4)s[VY]=0;
    if(s[JB]>0){s[ROPE]=14;s[JB]=0;s[VY]=-C.jump;s[JVT]=C.jvt;s[JVS]=s[VY];s[VX]=mx*(C.run+C.jh);s[EV]|=V.jump}
    else{moveY(r,s,s[VY]*DT);if(my>0&&floorAt(r,s,s[X],s[Y]))s[ROPE]=0;return touch(r,s,maxD,t,A)}}
  else if(s[ROPE]===1)s[ROPE]=0;
  // walls
  if(s[WJT]>0){s[WJT]--;mx=s[WJD]}else if(mx)s[FACE]=mx;
  let dir=s[FACE];s[SLD]=0;
  if((k&G)&&s[STAM]>0&&s[WJT]<=0){let w=wallAt(r,s,dir);if(!w&&!inX&&(w=wallAt(r,s,-dir)))dir=-dir;
    if(w===1&&(s[VY]>=-46||s[CLB])){const e=hitE;if(!s[CLB]&&s[VY]>0)s[VY]*=.2;s[FACE]=dir;s[VX]=0;let hop=0;
      if(e&&e.k==='c'&&!s[e.s]){s[e.s]=1;s[EV]|=V.crumb}if(e&&e.k==='B'&&!s[e.s]){s[e.s]=1;s[EV]|=V.basket}
      if(s[JB]>0){if(inX===-dir)wjump(r,s,k);else{s[STAM]-=27.5;s[JB]=0;s[VY]=-C.jump;lift(s);s[JVT]=C.jvt;s[JVS]=s[VY];s[GR]=0;s[COY]=0;s[EV]|=V.jump|V.wall}hop=1}
      else{let tv=0;if(my<0){tv=-C.cu;if(!solid(r,s,s[X]+dir,s[Y]-1,HW,6)){s[VY]=-112;s[VX]=dir*84;s[WJT]=9;s[WJD]=mx=dir;s[JVT]=0;hop=1}else if(solid(r,s,s[X],s[Y]-1))tv=0}else if(my>0)tv=C.cd;
        if(!hop){s[VY]=appr(s[VY],air?-air*.6:tv,900*DT);if(!fl)s[STAM]-=(my<0?45:10)*DT;if(moveY(r,s,s[VY]*DT))s[VY]=0;s[CLB]=solid(r,s,s[X]+dir,s[Y])?1:0;return touch(r,s,maxD,t,A)}}}}
  s[CLB]=0;
  // run
  {const top=C.run*(under?1.12:1),ac=fl?(under?.28:1):C.air;s[VX]=appr(s[VX],mx*top,(Math.abs(s[VX])>top&&Math.sign(s[VX])===mx?C.red:C.acc)*ac*DT)}
  // fall
  if(!s[GR]){
    if(air&&!(k&D)){s[VY]=appr(s[VY],-air,(s[VY]>0?1500:1100)*DT);s[COY]=0;s[STAM]=Math.min(C.st,s[STAM]+1)}
    else{let cap=(k&D)?C.fast:C.fall;if(s[VY]>=0&&mx&&!(k&D)){const w=wallAt(r,s,mx);if(w){s[SLD]=w;cap=w===2?90:38}}
      s[VY]=appr(s[VY],cap,(Math.abs(s[VY])<C.half&&(k&J)?.5:1)*C.g*DT)}
    if(s[JVT]>0){if((k&J)||s[JVS]===-186||s[JVS]===-140){if(!air)s[VY]=Math.min(s[VY],s[JVS])}else s[JVT]=0}}
  else{s[VY]=0;if(air&&!(k&D)){s[VY]=-60;s[GR]=0}}
  if(s[JB]>0){
    if((k&D)&&fl===3&&!solid(r,s,s[X],s[Y]+1)){s[Y]+=1;s[JB]=0;s[COY]=0;s[GR]=0;s[VY]=60}
    else if(s[COY]>0){s[JB]=0;s[COY]=0;s[GR]=0;s[VY]=-C.jump;s[VX]+=mx*C.jh;s[JVT]=C.jvt;s[EV]|=V.jump;if(onE&&onE.k==='k'){s[onE.s]=100;s[VY]=-168;s[JVT]=14;s[EV]|=V.cloud}else lift(s);s[JVS]=s[VY]}
    else wjump(r,s,k)}
  if(moveX(r,s,s[VX]*DT))s[VX]=0;const wv=windAt(r,t)+(r.bs?BH.wind(r,s):0);if(wv)moveX(r,s,wv*DT);
  if(moveY(r,s,s[VY]*DT)){if(s[VY]<0)s[JVT]=0;s[VY]=0}
  touch(r,s,maxD,t,A)}
function wjump(r,s,k){for(const d of[s[FACE],-s[FACE]])if(wallAt(r,s,d,3)||wallAt(r,s,d,1)){const e=hitE;s[JB]=0;s[VX]=-d*C.wjh;s[VY]=-C.jump;lift(s);s[JVT]=C.jvt;s[JVS]=s[VY];s[WJD]=-d;s[WJT]=(k&(L|R))?C.wjt:5;s[FACE]=-d;s[CLB]=0;s[COY]=0;s[GR]=0;if(e&&e.k==='c'&&!s[e.s]){s[e.s]=1;s[EV]|=V.crumb}s[EV]|=V.jump|V.wall;return true}return false}
/** What she meets where she now is. */
function touch(r,s,maxD,t,A){const x=s[X],y=s[Y],god=A&&A.god;
  for(const e of r.act){switch(e.k){
    case's':if(!s[e.s]&&over(e,x,y,HW,HH)&&(e.d||s[VY]>=0)&&!s[DRM]){s[e.s]=14;s[DTM]=0;s[DWU]=0;s[LAU]=0;s[JB]=0;s[COY]=0;s[GR]=0;s[STAM]=C.st;s[DASH]=Math.max(s[DASH],maxD);s[EV]|=V.spring;s[ROPE]=0;s[JVT]=12;if(e.d){s[VX]=e.d*236;s[VY]=s[JVS]=-140;s[FACE]=e.d;s[WJT]=10;s[WJD]=e.d}else{s[VX]*=.35;s[VY]=s[JVS]=-186}}break;
    case'o':if(!s[e.s]&&over(e,x,y,HW,HH)&&(s[DASH]<maxD||s[STAM]<28)){s[e.s]=150;s[DASH]=maxD;s[STAM]=C.st;s[EV]|=V.refill}break;
    case'b':if(s[e.s]<(e.N||150)-20&&over(e,x,y,HW,HH)){s[e.s]=e.N||150;s[EV]|=V.bell}break;
    case'g':if(!s[e.s]&&!s[DRM]&&over(e,x,y,HW,HH)){s[e.s]=40;const m=Math.hypot(e.dx,e.dy);const nx=e.x+e.w/2-4,ny=e.y+e.h/2-5;if(!solid(r,s,nx,ny)){s[X]=nx;s[Y]=ny}s[RX]=s[RY]=0;s[DX]=e.dx/m;s[DY]=e.dy/m;s[VX]=s[DX]*270;s[VY]=s[DY]*270;s[DTM]=e.n||14;s[DWU]=0;s[LAU]=1;s[DCD]=6;s[DASH]=Math.max(s[DASH],maxD);s[STAM]=C.st;if(e.dx)s[FACE]=Math.sign(e.dx);s[JVT]=0;s[JB]=0;s[ROPE]=0;s[CLB]=0;s[EV]|=V.ring}break;
    case'n':if(!s[e.s]&&over(e,x,y,HW,HH)){s[e.s]=1;s[NOTE]=1;s[EV]|=V.note}break;
    case'i':if(!god&&s[e.s]>16&&s[e.s]<1000&&x<e.x+7&&x+HW>e.x+1&&y<e.y+s[e.s+1]+e.h&&y+HH>e.y+s[e.s+1])die(s);break;
    case'f':if(!god&&!s[DRM]&&airOn(e,t)&&x<e.x+e.w-1&&x+HW>e.x+1&&y<e.y+e.h-1&&y+HH>e.y+1)die(s);break;
    case'x':if(!god&&!s[DRM]){const dx=x+4-(e.cx+e.w/2),dy=y+5.5-(e.cy+e.h/2),q=e.w/2+3;if(dx*dx+dy*dy<q*q)die(s)}break}}
  if(r.bs&&!s[DRM])BH.touch(r,s,maxD,god);if(s[DEAD])return;const x2=s[X],y2=s[Y],shut=r.bs&&!BH.down(r,s);
  if(!god&&!s[DRM])for(let ty=Math.floor(y2/T);ty<=Math.floor((y2+HH-1)/T);ty++)for(let tx=Math.floor(x2/T);tx<=Math.floor((x2+HW-1)/T);tx++)if(tx>=0&&ty>=0&&tx<r.w&&ty<r.h){const c=r.cells[ty*r.w+tx];if(c>3&&c<8&&hurtSpike(c,s,tx,ty)){die(s);return}}
  const f=frontAt(r,t);if(f!==null&&!god&&(r.chase.d==='U'?y2+HH>f+6:r.chase.d==='L'?x2+HW>f+6:x2<f-6)){die(s);return}
  // out of the room?
  const W=r.w*T,H=r.h*T;for(let i=0;i<r.x.length&&!shut;i++){const q=r.x[i];if(q.s==='R'&&x2>=W-4&&y2+HH>q.a*T&&y2<q.b*T||q.s==='L'&&x2<=-4&&y2+HH>q.a*T&&y2<q.b*T||q.s==='U'&&y2<=-6&&x2+HW>q.a*T&&x2<q.b*T){s[WON]=i+1;return}}
  if(x2<0&&(shut||!r.x.some(q=>q.s==='L'&&y2+HH>q.a*T&&y2<q.b*T))){s[X]=0;s[VX]=Math.max(0,s[VX])}else if(x2>W-HW&&(shut||!r.x.some(q=>q.s==='R'&&y2+HH>q.a*T&&y2<q.b*T))){s[X]=W-HW;s[VX]=Math.min(0,s[VX])}
  if(y2>H+6){if(god){s[VY]=-230;s[Y]=H-2;s[DASH]=maxD;s[STAM]=C.st;s[DTM]=0;s[LAU]=0}else die(s)}}
return{boss:BH,T,DT,HW,HH,I,E0,C,V,CODE,key:{L,R,U,D,J,K,G},compile,link,fresh,step,solid,floorAt,there,tollOn,pathAt,basketAt,windAt,frontAt,airOn,over,cell,bN,BW,BS,get hit(){return hitE}}};
const PHY=PHYF();
if(typeof module!=='undefined')module.exports=PHY;
