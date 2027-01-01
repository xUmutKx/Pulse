/* Coal & Bone: the plain picture. One scene from the sky down to the heart, in big flat dots: the camp stands right on top of the mine and the eye follows the digger.
   The older picture (two windows, lit in gl.js) is kept behind a switch in the settings; FLAT in px.js says which one this is. */
'use strict';
let LOOK=false,lookK=0;
const toCamp=v=>{LOOK=v;if(H.cam)H.cam.classList.toggle('on',v)};
if(FLAT){const wrap=f=>(...a)=>{Px.big++;try{return f(...a)}finally{Px.big--}};
  manPic=wrap(manPic);foePic=wrap(foePic);bossPic=wrap(bossPic);diggerPic=wrap(diggerPic);toolPic=wrap(toolPic);critPic=wrap(critPic);held=wrap(held);campPic=wrap(campPic);wallPic=wrap(wallPic);towerPic=wrap(towerPic);thingPic=wrap(thingPic);plantPic=wrap(plantPic);liqPic=wrap(liqPic)}
const FT=new Map();
/** One cell, 16 dots, drawn in squares of two. v: which of six. */
function tile(b,k,v){const key=b*1000+k*10+v;let c=FT.get(key);if(c)return c;const p=new Px(16,16),B=BIO[b],base=mixc(B.c,'#7c7c88',b<2?.16:.08),q=(x,y,w,h,f)=>p.rect(x*2,y*2,w*2,h*2,f),r=RNG(key+5),up=mixc(base,'#ffffff',.1),dn=mixc(base,'#0c0a18',.16);
  if(k===AIR){const a=mixc(base,'#15111f',.72),d=mixc(a,'#000000',.18);q(0,0,8,8,a);if(v<3){const x=r.i(0,5),y=r.i(0,6);q(x,y,r.i(2,3),1,d);q(x+1,y+1,2,1,d)}}
  else if(k===BED){q(0,0,8,8,'#1b1822');q(r.i(0,4),r.i(0,5),4,2,'#24202c');q(r.i(0,6),r.i(0,6),2,1,'#121018')}
  else if(k===GLASS){q(0,0,8,8,'#2e2744');for(let i=0;i<4;i++)q((v+i*2)%8,i*2,1,2,'#8d78c8')}
  else if(k===BRICK){const a=mixc(base,'#b06a50',.35),d=mixc(a,'#0c0a18',.38);q(0,0,8,8,a);for(const y of[3,7])q(0,y,8,1,d);q(v%2?2:3,0,1,3,d);q(v%2?6:7,4,1,3,d);q(0,0,2,1,mixc(a,'#ffffff',.16))}
  else if(k===HARD){const a=mixc(base,'#181626',.36);q(0,0,8,8,a);q(0,0,8,1,mixc(a,'#ffffff',.14));q(0,7,8,1,mixc(a,'#000000',.28));q(1,2,2,2,mixc(a,'#ffffff',.1));q(5,4,2,2,mixc(a,'#000000',.2))}
  else if(k===LOOSE){q(0,0,8,8,dn);for(let i=0;i<4;i++)q((i%2)*4+(i>1?1:0),(i>>1)*4+1,3,2,i%2?base:up);for(let i=0;i<4;i++)q((i%2)*4+(i>1?1:0),(i>>1)*4+3,3,1,mixc(dn,'#000000',.25))}
  else{q(0,0,8,8,base);const n=v<2?0:v<4?1:2;for(let i=0;i<n;i++){const x=r.i(0,5),y=r.i(0,6),c=i%2?up:dn;q(x,y,r.i(2,3),1,c);if(r.c(.6))q(x+1,y+1,2,1,c)}}
  c=p.cv();FT.set(key,c);return c}
const OT=new Map();
/** What lies in the rock: a few big grains, or one cut stone, in the colour of the element. */
function oreDot(o,v){const key=o*10+v;let c=OT.get(key);if(c)return c;const e=EL[o],p=new Px(16,16),r=RNG(key*7+3),q=(x,y,w,h,f)=>p.rect(x*2,y*2,w*2,h*2,f),d=mixc(e.c,'#0c0818',.45),l=mixc(e.l,'#ffffff',.25);
  if(e.sh==='gem'){const x=2+v%2,y=2+(v>>1);q(x+1,y-1,2,1,e.l);q(x,y,4,2,e.c);q(x+1,y+2,2,1,d);q(x+3,y,1,2,d);q(x+1,y,1,1,l)}
  else for(const[x,y]of[[[1,1],[4,3],[1,5]],[[4,1],[1,3],[5,5]],[[1,2],[5,1],[3,5]],[[3,1],[1,4],[5,4]]][v%4]){const w=r.i(2,3);q(x,y,w,2,e.c);q(x,y,1,1,e.l);q(x+1,y+1,w-1,1,d)}
  c=p.cv();OT.set(key,c);return c}
/* ---- what lies behind ---- */
const SKF={day:['#6f93c8','#86a8d4','#a3c0dd','#c9d4dc','#ecd9bd'],dusk:['#3c2f63','#5f4076','#925378','#cb7468','#eda562'],night:['#14132c','#1b1a3a','#252349','#322c57','#413462'],red:['#1a0a18','#2c0e20','#461428','#6a1e2c','#8c2c30']};
const RID=[['#8d84b8','#5b4d86','#2c2450'],['#6a609c','#453a70','#211b40'],['#4b447a','#302858','#17132f']];
function flatSky(s,w,h,ox,gy,dk,red){const e=G.phase==='day'?Math.min(G.tod/9,(DAYLEN-G.tod)/17):0,d=clamp((e-.3)*1.9,0,1),u=clamp(e*3,0,1),k=i=>mixc(mixc(SKF[red?'red':'night'][i],SKF.dusk[i],u),SKF.day[i],d),tp=Math.min(0,gy-210),st=Math.max(18,(gy-tp)/5.4);
  for(let i=0;i<5;i++){s.fillStyle=k(i);const y=Math.round(tp+i*st);s.fillRect(0,i?y:0,w,i===4?h:Math.ceil(st)+1+(i?0:Math.max(0,y)));if(i){for(let x=-(Math.round(ox*.05)%16);x<w;x+=16)s.fillRect(x,y-2,8,2)}}
  if(d<.9){s.fillStyle='#e8e4ff';for(let i=0;i<40;i++){const x=(h2(i,1,5)*w|0)&~1,y=gy-30-(h2(i,2,5)*190|0)&~1;if(Math.sin(FXT*1.4+i*3)>-.6){s.globalAlpha=(1-d)*(.35+h2(i,3,1)*.5);s.fillRect(x,y,2,2)}}s.globalAlpha=1}
  /* sun or moon: a square with cut corners */{const X=Math.round(w*.76-ox*.03+MID*TS*.03),Y=Math.round(gy-(d>.4?128+d*20:140)),c=d>.4?'#fff0c0':red?'#e0604a':'#e9e5d2';s.fillStyle=c;s.fillRect(X-8,Y-12,16,24);s.fillRect(X-12,Y-8,24,16);s.fillRect(X-10,Y-10,20,20);if(d<=.4){s.fillStyle=mixc(c,'#6a6488',.3);s.fillRect(X-4,Y-6,6,4);s.fillRect(X+2,Y+2,4,4)}}
  s.fillStyle=mixc(k(3),'#ffffff',.35);s.globalAlpha=.55;for(let i=0;i<4;i++){const x=Math.round((((i*131+FXT*(1.4+i*.4)-ox*.06)%(w+90))+w+90)%(w+90)-60)&~1,y=Math.round(gy-170+i*26)&~1;s.fillRect(x,y,40+i*4,6);s.fillRect(x+8,y-4,20,4);s.fillRect(x-8,y+2,8,4)}s.globalAlpha=1;
  for(let l=0;l<3;l++){const f=[.08,.16,.28][l],c=mixc(mixc(RID[l][2],RID[l][1],u),RID[l][0],d),x0=Math.floor(ox*f/8);s.fillStyle=red?mixc(c,'#701c28',.35):c;for(let i=0;i<=w/8+1;i++){const q=i+x0,hh=Math.round(([62,42,22][l]+Math.sin(q*.19+l*2)*[16,11,5][l]+Math.sin(q*.067+l)*[14,9,5][l]+(h2(q>>1,l,8)*3|0)*2)/4)*4;s.fillRect(i*8-Math.round(ox*f)%8-(ox<0?8:0),gy-hh,8,hh+2)}
    if(l===2)for(let i=-1;i<=w/40+1;i++){const q=i+Math.floor(ox*f/40),X=i*40-Math.round(ox*f)%40+(h2(q,1,4)*20|0),b=gy-16,hh=18+(h2(q,2,4)*4|0)*4;s.fillRect(X,b-hh,4,hh);s.fillRect(X-6,b-hh+2,16,8);s.fillRect(X-4,b-hh-4,12,8)}}}
/** The wall behind the camp: bricks, banners, torches, with a wooden walk along the top. It grows with the head frame. */
function backWall(s,g,c,gy){const n=G.b.head,hh=36+Math.min(4,n>>1)*8,x0=c-WALLX+4,w=WALLX*2-8,B='#4a3f58',D='#3b3248',L_='#574b66';s.fillStyle=B;s.fillRect(x0,gy-hh,w,hh);s.fillStyle=D;for(let y=0;y<hh;y+=8){s.fillRect(x0,gy-y-2,w,2);for(let x=(y/8%2)*8;x<w;x+=16)s.fillRect(x0+x,gy-y-8,2,6)}s.fillStyle=L_;for(let i=0;i<14;i++){const y=(h2(i,3,2)*hh/8|0)*8,x=(h2(i,4,2)*(w/16-1)|0)*16+(y/8%2)*8;s.fillRect(x0+x+2,gy-y-8,10,2)}
  s.fillStyle='#8a6140';s.fillRect(x0-4,gy-hh-4,w+8,4);s.fillStyle='#5f4230';s.fillRect(x0-4,gy-hh,w+8,2);for(let x=0;x<w+8;x+=16)s.fillRect(x0-4+x,gy-hh-10,2,6);s.fillRect(x0-4,gy-hh-12,w+8,2);
  for(const[x,k]of[[-42,0],[42,1],[-66,1],[66,0]]){const X=c+x-6,Y=gy-hh+4,A_=k?'#3d6a8c':'#a53c34',h_=18+(n>>2)*4;s.fillStyle=A_;s.fillRect(X,Y,12,h_);s.fillRect(X,Y+h_,4,4);s.fillRect(X+8,Y+h_,4,4);s.fillStyle='#e6c46a';s.fillRect(X,Y,12,2);s.fillRect(X+4,Y+6,4,4);s.fillRect(X+2,Y+8,8,2)}
  for(const x of[-22,22,-54,54]){const X=c+x,Y=gy-26,f=Math.floor(FXT*7+x)%2*2;s.fillStyle='#6a452a';s.fillRect(X-1,Y,2,8);s.fillStyle='#f08a34';s.fillRect(X-2,Y-4,4,4);s.fillStyle='#ffe08a';s.fillRect(X-1,Y-6+f/2,2,4);g.fillStyle='#50280c';g.fillRect(X-4,Y-8,8,10)}}
/** The ground below the camp: grass, then the mine's own cells. */
function flatMine(s,g,w,h,ox,oy,x0,y0,nx,ny){for(let y=Math.max(0,y0);y<y0+ny;y++)for(let x=x0;x<x0+nx;x++){const X=x*TS-ox,Y=y*TS-oy;if(!inW(x,y)){s.drawImage(tile(0,BED,x&3),X,Y);continue}const i=y*WW+x,k=W.t[i],b=W.b[i],sol=SOLID[k],v=h2(x,y,4)*6|0;
    if(!sol&&y<5&&Math.abs(x-MID)<6){s.drawImage(roomTile(x,y),X,Y)}else s.drawImage(tile(b,sol?k:AIR,v),X,Y);
    if(sol){if(W.o[i]&&(W.fog[i]||lightAt(x,y)>.14))s.drawImage(oreDot(W.o[i]-1,h2(x,y,9)*4|0),X,Y);const c=edgeC(b);if(!solid(x,y-1)&&y>0){s.fillStyle=c[0];s.fillRect(X,Y,16,2)}s.fillStyle=c[1];if(!solid(x,y+1))s.fillRect(X,Y+14,16,2);if(!solid(x-1,y))s.fillRect(X,Y,2,16);if(!solid(x+1,y))s.fillRect(X+14,Y,2,16)}
    else if(solid(x,y-1)){s.globalAlpha=.3;s.fillStyle='#000';s.fillRect(X,Y,16,2);s.globalAlpha=1}}
  if(oy<8){const Y=-oy;s.fillStyle='#5f8a46';s.fillRect(0,Y,w,4);s.fillStyle='#82ac58';s.fillRect(0,Y-2,w,2);s.fillStyle='#47693a';for(let x=-(((ox%12)+12)%12);x<w;x+=12)s.fillRect(x,Y+4,4+(h2((x+ox)/12|0,2,2)*3|0)*2,2);s.fillStyle='#8a6140';s.fillRect((MID-6)*TS-ox,Y-2,12*TS+16,6);s.fillStyle='#5f4230';for(let x=0;x<13;x++)s.fillRect((MID-6)*TS-ox+x*16,Y-2,2,6);s.fillRect((MID-6)*TS-ox,Y+4,12*TS+16,2)}}
const EC={};const edgeC=b=>EC[b]||(EC[b]=[mixc(mixc(BIO[b].c,'#7c7c88',.1),'#ffffff',.3),mixc(BIO[b].c,'#0c0a18',.5)]);
const RT_=[];function roomTile(x,y){const k=(y===4?4:0)+(x&1)+(y&1)*2;if(RT_[k])return RT_[k];const p=new Px(16,16);p.rect(0,0,16,16,'#3a3044').rect(0,6,16,2,'#2f2739').rect(0,14,16,2,'#2f2739').rect(x&1?4:10,0,2,6,'#2f2739').rect(x&1?12:2,8,2,6,'#2f2739');if(y===4)p.rect(0,12,16,4,'#8a6140').rect(0,12,16,2,'#a87a50').rect(x&1?6:14,12,2,4,'#5f4230');return RT_[k]=p.cv()}
/** The shaft: posts, a ladder on one side, the lift's rope, a lamp on every ninth row. */
function flatShaft(s,g,ox,oy,y0,ny,h){const X=(MID-1)*TS-ox;for(let y=Math.max(y0,0);y<=Math.min(W.shaft,y0+ny);y++){const Y=y*TS-oy;s.fillStyle='#6a4a32';s.fillRect(X-2,Y,4,16);s.fillRect(X+46,Y,4,16);if(y%4===0){s.fillRect(X+2,Y+12,44,4);s.fillStyle='#8f6844';s.fillRect(X+2,Y+12,44,2)}s.fillStyle='#a87a50';s.fillRect(X+4,Y,2,16);s.fillRect(X+14,Y,2,16);s.fillRect(X+6,Y+4,8,2);s.fillRect(X+6,Y+12,8,2);if(y%9===6){s.fillStyle='#ffd98a';s.fillRect(X+40,Y+4,4,6);s.fillStyle='#6a4a32';s.fillRect(X+40,Y+2,4,2);g.fillStyle='#402408';g.fillRect(X+36,Y,12,14)}}
  if(inShaft()){s.fillStyle='#c6ccd6';const a=Math.max(0,-oy);s.fillRect(Math.round(G.m.x-ox),a,2,Math.max(0,Math.round(G.m.y-oy)-14-a))}}
/** Dark in whole squares, five steps. */
const DKS=[0,.2,.42,.6,.74,.86];
function flatDark(s,w,h,ox,oy,x0,y0,nx,ny){s.fillStyle='#08060f';for(let j=0;j<ny;j++)for(let i=0;i<nx;i++){if(y0+j<0)continue;const v=lightAt(x0+i,y0+j),k=v>.62?0:v>.4?1:v>.24?2:v>.14?3:v>.06?4:5;if(!k)continue;s.globalAlpha=DKS[k];s.fillRect((x0+i)*TS-ox,(y0+j)*TS-oy,TS,TS)}s.globalAlpha=1}
/** The night over the camp, held off by its lamps, in squares of eight. */
function flatNight(s,w,gy,L,dk,red){const a=(1-dk)*.5;if(a<.06)return;const n=Math.ceil(w/8),m=Math.ceil(Math.min(gy,150)/8);s.fillStyle=red?'#2a0614':'#0a0a26';for(let j=0;j<m;j++)for(let i=0;i<n;i++){let v=0;const x=i*8+4,y=gy-j*8-4;for(const l of L){const q=1-Math.hypot(x-l.x,y-l.y)/(l.r*1.25);if(q>0)v=Math.max(v,q*Math.min(1,Math.max(...l.c)*1.5))}const z=a*(1-Math.min(1,Math.ceil(v*4)/3));if(z>.02){s.globalAlpha=z;s.fillRect(i*8,gy-j*8-8,8,8)}}s.globalAlpha=a;if(gy>150)s.fillRect(0,0,w,gy-m*8);s.globalAlpha=1}
/** Where the eye is. Near the top the camp stays in the picture; the button looks up at it from anywhere. */
function flatEye(dt,w,h){const m=G.m;if(cam.x==null){cam.x=m.x;cam.y=m.y;lookK=LOOK?1:0;cam.first=1}
  if(LOOK&&(Math.abs(IN.x)>.2||Math.abs(IN.y)>.2)&&m.y>h*.45)toCamp(false);
  cam.x+=(m.x+IN.x*18-cam.x)*Math.min(1,dt*6);cam.y+=(m.y+IN.y*18-cam.y)*Math.min(1,dt*(M.lift>.3?12:6));lookK=clamp(lookK+(LOOK||G.demo?dt*3.4:-dt*3.4),0,1);if(G.demo)lookK=1;
  const near=clamp(1-(cam.y-64)/220,0,1),k=near*near*(3-2*near),top=-h*(w>h?.56:.46),vy=lerp(cam.y-h*.52,Math.min(cam.y-h*.52,Math.max(top,cam.y-h*.84)),k),e=lookK*lookK*(3-2*lookK),cx=MID*TS+8;
  let x=lerp(lerp(cam.x,cx,k*clamp(1-Math.abs(cam.x-cx)/120,0,1)*.7),cx,e),y=lerp(vy,-h*(G.demo?.6:.58),e);if(Math.abs(y-vy)>h*1.6&&e>0&&e<1)y=e>.5?-h*.58+(1-e)*h*.7:vy-e*h*.7;
  return[clamp(x-w/2,0,WW*TS-w),Math.min(y,WH*TS-h)]}
function flatAll(dt){const s=U.s,g=U.g,w=U.w,h=U.h,q=Math.max(cam.shake,-U.oy>40?cam.shB:0)*(OPT.shake?1:0),[vx,vy]=flatEye(dt,w,h),ox=U.ox=Math.round(vx+rr(-q,q)),oy=U.oy=Math.round(vy+rr(-q,q)),gy=-oy;s.setTransform(1,0,0,1,0,0);g.setTransform(1,0,0,1,0,0);g.globalAlpha=s.globalAlpha=1;g.clearRect(0,0,w,h);s.fillStyle='#08060f';s.fillRect(0,0,w,h);
  const dk=dayK(),red=G.fl.lastNight||G.phase==='night'&&B.plan&&B.plan.boss;let L=[];U.camp=gy>40;
  const x0=Math.floor(ox/TS),y0=Math.floor(oy/TS),nx=Math.ceil(w/TS)+1,ny=Math.ceil(h/TS)+1;U.L=lightMine(x0,y0,nx,ny);U.lx=x0;U.ly=y0;
  if(gy>0){flatSky(s,w,h,ox,gy,dk,red);backWall(s,g,Math.round(MID*TS+8-ox),gy)}
  flatMine(s,g,w,h,ox,oy,x0,y0,nx,ny);flatShaft(s,g,ox,oy,y0,ny,h);
  if(U.camp){L=drawCamp(dt).lamps;s.setTransform(1,0,0,1,0,0);g.setTransform(1,0,0,1,0,0)}
  drawMine(dt);flatDark(s,w,h,ox,oy,x0,y0,nx,ny);if(U.camp)flatNight(s,w,gy,L,dk,red);
  s.globalAlpha=.55;s.globalCompositeOperation='lighter';s.drawImage(U.G,0,0);s.globalCompositeOperation='source-over';s.globalAlpha=1;
  if(U.camp)drawWords(U,0,A.cx,gy);drawWords(U,1,-ox,-oy);
  const f=M.hurt>0?['#c81818',M.hurt*.6]:A.fl>0?['#ff3020',A.fl*.3]:M.bolt>0?['#c8e0ff',M.bolt*.25]:null;if(f){s.globalAlpha=Math.min(.6,f[1]);s.fillStyle=f[0];s.fillRect(0,0,w,h);s.globalAlpha=1}
  const x=F2||(F2=$('#c').getContext('2d',{alpha:false}));x.imageSmoothingEnabled=false;x.drawImage(U.S,0,0,w*U.sc,h*U.sc)}
/** The little card that always shows how the camp does: both walls and the head frame. */
function flatHud(force){if(!H.cam)return;const n=[sideHp(-1)/wallMax(),G.core/coreMax(),sideHp(1)/wallMax()].map(v=>Math.round(clamp(v,0,1)*100)),k=n.join()+G.phase;if(!force&&H.last.cm===k)return;H.last.cm=k;const b=H.cam.querySelectorAll('u');if(b.length<3)return;n.forEach((v,i)=>{b[i].style.height=v+'%';b[i].className=v<35?'lo':''});H.cam.classList.toggle('al',G.phase==='night'&&n.some(v=>v<35));document.body.classList.toggle('nt',G.phase==='night')}
