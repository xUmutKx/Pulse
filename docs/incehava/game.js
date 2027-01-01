'use strict';
/* Thin Air: the climb itself. The room she is in, what is seen of it, and what happens at its edges. */
const $=i=>document.getElementById(i),TR=(navigator.language||'').toLowerCase().startsWith('tr');
let LANG=TR?1:0;const t=(en,tr)=>LANG?tr:en,L_=a=>a[LANG];
const cv=$('cv'),gm=cv.getContext('2d',{alpha:false});
const pc=document.createElement('canvas'),g=pc.getContext('2d',{alpha:false});
const{I:Q,V:EVT,key:KY}=PHY;
let DW=0,DH=0,DPR=1,SC=4,VW=320,VH=180,PH_=0,TOUCH=false,SAFE={t:0,r:0,b:0,l:0};
/* where we are: LV is the chapter side in play, R the room, S its state */
let LV=null,R=null,RI=0,S=null,PLAY=false,FR=0,OLD=null,TRN=0,CAMX=0,CAMY=0,shake=0,SHX=0,SHY=0,DIEF=0,WIPE=0,WFN=null,flash=0,CARRY=null,CLOCK=0,HOLD=0,LASTG=0,HID=null,ORD=[];
let KIN=0,BOT=null,WAITG=0;
const hero={sx:1,sy:1,an:'idle0',f:0,rope:null,braid:new Tail(6,2.1),scarf:new Tail(9,2),scarf2:new Tail(7,1.9),blink:0,step:0,ghost:[],px:0,py:0,look:0,puff:0,dcol:1};
const PT=[],PMAX=260;
const part=(x,y,vx,vy,l,c,o)=>{if(PT.length>=(SET.lite?110:PMAX))PT.shift();PT.push({x,y,vx,vy,l,m:l,c,g:0,s:1,...(o||{})})};
const A_=()=>({inf:SET.aStam||SET.way===0,god:SET.aGod,dash:moreBreath()}),moreBreath=()=>SET.aDash||(SET.way===0?1:0);
const assisted=()=>SET.aStam||SET.aGod||SET.aDash||SET.aSpeed<100||SET.way===0;
/* ---------- rooms made ready */
const unpackRoom=q=>{const r={...q,g:null,cells:GEN.unpack(q.g,q.w,q.h),e:q.e.map(e=>({...e})),x:q.x,dash:q.dash||1,wind:q.wind||null,chase:q.chase||null};PHY.link(r);return r};
const PIC=new Map();let JOB=null;
const shapeOf=(c,s)=>CHAP[c].sec[s].shape;
function picKey(lv,i){return lv.side==='E'?'E'+lv.seed+'.'+i:lv.side+lv.c+'.'+i}
/** The picture of a room: painted in slices ahead of time, or at once when it is needed. */
function picOf(lv,i,now){const k=picKey(lv,i);let p=PIC.get(k);if(p&&p.back)return p;const r=lv.rooms[i];if(!r)return null;if(!p){p={it:paintRoom(r,r.th??lv.c,(r.th??lv.c)*1000+i*13+(lv.side==='B'?500:lv.side==='H'?700:0),r.calm?'half':shapeOf(r.th??lv.c,r.s||0)),k};PIC.set(k,p);while(PIC.size>5){const f=PIC.keys().next().value;if(f===k)break;PIC.delete(f)}}if(now){let z;do z=p.it.next();while(!z.done);Object.assign(p,z.value);p.it=null}return p}
function idleWork(ms){if(!LV)return;const t0=performance.now();const nx=LV.rooms[RI+1];
  
  if(nx){const p=picOf(LV,RI+1);if(!p.back){do{const z=p.it.next();if(z.done){Object.assign(p,z.value);p.it=null;break}}while(performance.now()-t0<ms);return}}
  if(SKYJ){do{const z=SKYJ.it.next();if(z.done){SKYC.set(SKYJ.k,z.value);SKYJ=null;break}}while(performance.now()-t0<ms)}
  else if(nx&&!TRN){const k=skyKey(nx);if(!SKYC.has(k))SKYJ={k,it:mkSky(nx)}}}
const SKYC=new Map();let SKYJ=null,SKY=null,SKYO=null,SKYF=0;
const skyKey=r=>(r.th??LV.c)+'.'+(r.s||0)+'.'+VW+'x'+VH,mkSky=r=>paintSky(r.th??LV.c,r.s||0,VW,VH);
function setSky(r){const k=skyKey(r);let s=SKYC.get(k);if(!s){const it=SKYJ&&SKYJ.k===k?SKYJ.it:mkSky(r);if(SKYJ&&SKYJ.k===k)SKYJ=null;let z;do z=it.next();while(!z.done);s=z.value;SKYC.set(k,s);while(SKYC.size>3)SKYC.delete(SKYC.keys().next().value)}if(SKY&&SKY!==s){SKYO=SKY;SKYF=1}SKY=s}
/* ---------- a chapter begins */
function level(c,side,rooms,o){return{c,side,rooms:rooms.map(unpackRoom),t:0,deaths:0,splits:[],got:{},...(o||{})}}
function startLevel(c,side,at,o){PIC.clear();HID=null;CARRY=null;OLD=null;TRN=0;o=o||{};
  if(side==='E')LV=endlessLevel(o);else LV=level(c,side,side==='B'?ROOMS[c].B:ROOMS[c].A,o);
  RI=at||0;PLAY=true;enter(RI,null);if(o.rp>=0&&RESTS[o.rp]){const q=RESTS[o.rp];spawn({x:q[0],y:q[1],f:q[2]});REST=o.rp;if(SAVE.cur)SAVE.cur.rp=o.rp;camTo(true)}if(o.bh&&R.boss)bossKeep(o.bh);WIPE=-14;A.music(side==='E'?'end':side==='B'?'b':c,LV.rooms[RI].s||0)}
function ghosts(r,i){const D=chS(LV.c);for(const e of r.e){if(e.k==='n')e.had=LV.side==='E'?false:!!(LV.side==='H'?D.hn[LV.h+'.'+e.i]:D.n[(LV.side==='B'?'B':'')+i]);if(e.k==='n'&&LV.got[i+'.'+e.i])e.gone=1}}
function spawn(at){const r=R;let x=r.sx,y=r.sy,f=r.sf;if(at==='back'){const q=r.x[0];if(q.s!=='U'){x=q.s==='R'?r.w*8-22:14;y=(q.b-1)*8-11;f=q.s==='R'?-1:1}}else if(at&&at.x!==undefined){x=at.x;y=at.y;f=at.f||1}
  r.sp=[x,y,f];S=PHY.fresh(r,x,y,f);S[Q.DASH]=(r.dash||1)+moreBreath();for(const e of r.e)if(e.gone)S[e.s]=1;hero.px=x;hero.py=y;hero.rope=null}
function enter(i,at){RI=i;R=LV.rooms[i];ghosts(R,i);spawn(at);const p=picOf(LV,i,true);R.pic=p;setSky(R);DIEF=0;LASTG=0;HOLD=0;camTo(true);const s=hero;for(const q of[s.braid,s.scarf,s.scarf2])q.put(S[0]+4,S[1]+4);
  if(LV.side==='A'){const D=chS(LV.c);if(i>D.seen)D.seen=i;if(!PRAC){SAVE.cur={c:LV.c,side:'A',i,t:LV.t,d:LV.deaths,gold:LV.gold||0,sp:LV.splits,as:LV.as||0}}}
  else if(LV.side==='B'&&!PRAC){SAVE.cur={c:LV.c,side:'B',i,t:LV.t,d:LV.deaths,gold:LV.gold||0,sp:LV.splits,as:LV.as||0};const D=chS(LV.c);if(i>(D.bseen??-1))D.bseen=i}
  LV.rt=0;LV.rd=0;R.told=0;A.hot(0);restsIn();bossIn();hud();save()}
/** The place of the next room beside this one. */
function offset(a,q,b){if(q.s==='R')return[a.w*8,(q.b-1)*8-(b.sy+11)];if(q.s==='L')return[-b.w*8,(q.b-1)*8-(b.sy+11)];return[Math.round((q.a+q.b)*4-b.sx-4),-b.h*8]}
const fits=(q,b)=>q.s==='U'?b.en==='D':q.s==='R'?b.en==='L'&&b.sx<b.w*4:b.en!=='D'&&b.sx>b.w*4;
function goOut(){const q=R.x[S[Q.WON]-1];bank();const nx=RI+1;
  if(LV.side==='H'){leaveHidden();return}
  if(PRAC==='room'){roomDone();return}
  roomBest();
  if(nx>=LV.rooms.length){if(LV.side==='E'){WAITG=1;return}finish();return}
  if(LV.side!=='E'){const a=LV.rooms[RI].s||0,b=LV.rooms[nx].s||0;if(b!==a||LV.rooms[nx].calm&&LV.rooms[nx].calm>1)split()}
  const o=R,op=R.pic,ox=CAMX,oy=CAMY,n=LV.rooms[nx];
  if(!fits(q,n)||LV.rooms[nx].calm&&(o.s!==n.s)){wipe(()=>enter(nx,null));return}
  const of=offset(o,q,n);const hx=S[0]-of[0],hy=S[1]-of[1];OLD={r:o,p:op,o:of,s:S,cx:ox-of[0],cy:oy-of[1],hx,hy};enter(nx,null);TRN=1;for(const c of[hero.braid,hero.scarf,hero.scarf2])c.put(hx+4,hy+4);A.sfx('go')}
function back(){if(RI<=0||LV.side==='H'||LV.side==='E'||R.en==='D'||PRAC==='room')return;const p=LV.rooms[RI-1],q=p.x[0];if(!fits(q,R)&&!R.calm)return;const o=R,of=offset(p,q,R),ox=CAMX,oy=CAMY,op=R.pic,s=S;if(!fits(q,R)){wipe(()=>enter(RI-1,'back'));return}enter(RI-1,'back');OLD={r:o,p:op,o:[-of[0],-of[1]],s,cx:ox+of[0],cy:oy+of[1],hx:s[0]+of[0],hy:s[1]+of[1]};TRN=1}
function wipe(f){if(WFN)return;WIPE=1;WFN=f}
/* the hidden rooms */
function goHidden(e){const D=chS(LV.c);D.found[e.to]=1;const main={lv:LV,i:RI,at:{x:e.x+4,y:e.y+5,f:e.x<S[0]?1:-1}};wipe(()=>{const h=level(LV.c,'H',[ROOMS[LV.c].H[e.to]]);h.h=e.to;h.main=main;h.t=main.lv.t;h.deaths=main.lv.deaths;h.gold=main.lv.gold;LV=h;enter(0,null)});A.sfx('door')}
function leaveHidden(){const m=LV.main,d=LV;wipe(()=>{LV=m.lv;LV.t=d.t;LV.deaths=d.deaths;enter(m.i,m.at)})}
/* notes: they are hers once she stands on firm ground, or leaves the room */
function bank(){if(!CARRY)return;for(const e of CARRY){if(LV.side==='E'){LV.en=(LV.en||0)+1;LV.got[RI+'.'+e.i]=1;continue}LV.got[RI+'.'+e.i]=1;const D=chS(LV.c);e.gone=1;if(PRAC==='room')continue;if(e.jo){if(!D.jo){D.jo=1;toast(t('A joint of the reed: the other side of the chapter is open','Neyin bir boğumu: bölümün öteki yüzü açıldı'),'joint')}A.sfx('joint')}else{if(LV.side==='H')D.hn[LV.h+'.'+e.i]=1;else D.n[(LV.side==='B'?'B':'')+RI]=1;A.sfx('bank')}for(let i=0;i<14;i++)part(S[0]+4,S[1]+2,Math.cos(i*.45)*1.4,Math.sin(i*.45)*1.4,26,i&1?'#ffe070':'#ffffff')}CARRY=null;hud();save()}
/* ---------- one step of the world */
function tick(){FR++;if(LV.side==='E')endlessWork();if(SKYF>0)SKYF=Math.max(0,SKYF-.03);if(shake>0)shake*=.86;if(shake<.3)shake=0;
  if(WIPE){if(WIPE>0){WIPE++;if(WIPE>=14){WIPE=-14;const f=WFN;WFN=null;if(f)f()}}else WIPE++;if(WIPE>0)return}
  if(TRN>0){TRN-=1/20;if(TRN<=0){TRN=0;OLD=null}parts();chains();camTo();return}
  if(DIEF>0){parts();if(++DIEF===12&&!WFN)wipe(()=>{respawn()});return}
  if(TALK){talkTick();parts();chains(1);return}
  if(WAITG){parts();chains();if(LV.rooms[RI+1]){WAITG=0;goOut()}return}
  const k=DEMO?demoKeys():BOT?BOT():input();if(R.calm&&storyTick())return;
  if(!DEMO){LV.t++;LV.rt++;if(!PRAC&&LV.side!=='E')SAVE.time=(SAVE.time||0)+1}
  if(assisted()&&!DEMO)LV.as=1;
  const vy0=S[Q.VY],gr0=S[Q.GR],cl0=S[Q.CLB];PHY.step(R,S,k,DEMO?null:A_());events(S[Q.EV],vy0,k);
  if(DEMO&&(S[Q.DEAD]||S[Q.WON]||DEMO.n>DEMO.k.length+30)){S[Q.DEAD]=0;demoEnd();return}if(S[Q.DEAD]){death();return}if(S[Q.WON]){goOut();return}restTick();
  if(S[Q.GR]&&!S[Q.RIDE]){if(++LASTG>5&&CARRY)bank()}else LASTG=0;
  if(DEMO)HOLD=0;else if(S[0]<=0&&(k&KY.L)&&R.en==='L'||S[0]>=R.w*8-8&&(k&KY.R)&&R.sf<0&&R.en!=='D'){if(++HOLD>14){HOLD=0;back()}}else HOLD=0;
  if(!DEMO)for(const e of R.e)if(e.k==='h'&&PHY.over(e,S[0],S[1],8,11)&&S[Q.GR]&&(k&KY.U)){goHidden(e);return}
  animate(k,gr0,cl0);chains();parts();camTo()}
function events(ev,vy0,k){if(!ev)return;if(R.bs)bossEvents(ev);const x=S[0]+4,y=S[1]+11;
  if(ev&EVT.jump){hero.sx=.72;hero.sy=1.3;for(let i=0;i<5;i++)part(x+(i-2)*2,y,(i-2)*.25,-.1,14,TH[th()].coat[2],{g:.01});A.sfx(ev&EVT.super?'super':ev&EVT.wall?'wall':'jump')}
  if(ev&EVT.land){const v=Math.min(1,LASTVY/160);hero.sx=1+.36*v;hero.sy=1-.3*v;if(v>.5){for(let i=0;i<7;i++)part(x+(i-3)*2,y,(i-3)*.3,-.25-Math.random()*.3,18,TH[th()].coat[2],{g:.03})}A.sfx('land',v)}
  if(ev&EVT.dash){shake=2.2;hero.sx=1.3;hero.sy=.75;A.sfx(S[Q.DASH]>0?'dash2':'dash');buzz(12)}
  if(ev&EVT.spring){hero.sx=.6;hero.sy=1.45;A.sfx('drum');shake=1.5;buzz(10)}if(ev&EVT.refill){A.sfx('curl');for(let i=0;i<12;i++)part(x,y-6,Math.cos(i*.52)*1.3,Math.sin(i*.52)*1.3,20,'#a8f4ff')}
  if(ev&EVT.crumb)A.sfx('crumb');if(ev&EVT.bell){A.sfx('bell');flash=.18}if(ev&EVT.ring){A.sfx('ring');shake=2}if(ev&EVT.dream)A.sfx('dream');if(ev&EVT.undream){A.sfx('undream');hero.sx=.7;hero.sy=1.3;for(let i=0;i<12;i++)part(x,y-6,(Math.random()-.5)*2.4,(Math.random()-.5)*2.4,26,['#ff90d8','#80e0ff','#fff0b0'][i%3])}
  if(ev&EVT.cloud)A.sfx('cloud');if(ev&EVT.basket)A.sfx('basket');if(ev&EVT.note&&!DEMO){const e=R.e.filter(q=>q.k==='n'&&S[q.s]&&!q.gone&&!(CARRY||[]).includes(q));if(e.length){(CARRY=CARRY||[]).push(...e);A.sfx('note')}}}
let LASTVY=0;const th=()=>R.th??LV.c;
function death(){DIEF=1;CARRY=null;LV.deaths++;LV.rd++;FALLS++;if(!PRAC){SAVE.deaths=(SAVE.deaths||0)+1;const D=chS(LV.c);if(LV.side!=='E')D.deaths=(D.deaths||0)+1}shake=5;A.sfx('die');buzz(30);const x=S[0]+4,y=S[1]+5;for(let i=0;i<18;i++){const a=i/18*6.283;part(x,y,Math.cos(a)*2.2,Math.sin(a)*2.2,24,i%3?'#d8f4ff':'#ffffff',{s:i%3?2:3,d:.92})}hud();if(LV.gold){LV.goldlost=1}if(LV.one){LV.over=1}}
function respawn(){if(LV.over){endlessOver();return}if(LV.goldlost){toast(t('The golden breath went out','Altın soluk söndü'),'gold');const c=LV.c,sd=LV.main?LV.main.lv.side:LV.side;startLevel(c,sd,0,{gold:1});return}const at=R.sp;spawn({x:at[0],y:at[1],f:at[2]});LV.rt=0;DIEF=0;aid();camTo(true);for(const q of[hero.braid,hero.scarf,hero.scarf2])q.put(S[0]+4,S[1]+4);save()}
function retry(all){if(DEMO){demoEnd();return}if(DIEF||WFN||TRN||!PLAY)return;if(all===true&&R){R.sp=[R.sx,R.sy,R.sf];REST=-1;if(R.boss&&!LV.got['boss'+RI])R.bossHits=0;if(SAVE.cur)delete SAVE.cur.rp}CARRY=null;wipe(respawn)}
/* ---------- how she looks */
function animate(k,gr0){const s=S,h=hero;LASTVY=s[Q.VY];h.sx+=(1-h.sx)*.16;h.sy+=(1-h.sy)*.16;h.f=s[Q.FACE]<0?1:0;const vx=Math.abs(s[Q.VX]);let a='idle0';
  if(s[Q.DTM]>0||s[Q.DRM])a='dash';else if(s[Q.ROPE]===1||s[Q.CLB])a=(Math.abs(s[Q.VY])>12?((s[1]>>2)&1):0)?'c1':'c0';else if(!s[Q.GR])a=s[Q.VY]<20?'jump':'fall';
  else if(vx>14){h.step+=vx*.0021*60/16;const n=Math.floor(h.step*2.2)%6;a='r'+n;if((n===0||n===3)&&h.ls!==n){A.sfx('step');if(Math.random()<.5)part(s[0]+4,s[1]+11,-s[Q.FACE]*.3,-.3,12,TH[th()].coat[1],{g:.03})}h.ls=n}
  else{h.ls=-1;if(k&KY.U)a='up';else{const c=FR%150;a=c>144?'blink':(FR>>5)&1?'idle1':'idle0'}}
  h.an=a;h.rope=null;if(s[Q.ROPE]===1)for(const e of R.e)if(e.k==='r'&&PHY.over(e,s[0]+2,s[1],4,9))h.rope=e;
  if(s[Q.SLD]&&FR%4===0)part(s[0]+(h.f?0:8),s[1]+9,0,.3,14,TH[th()].coat[2]);
  if((s[Q.DTM]>0||s[Q.DRM])&&FR%3===0)h.ghost.push({x:s[0],y:s[1],an:a,f:h.f,l:16,c:SCARF[Math.min(3,s[Q.DASH])][0]});
  if(s[Q.STAM]<28&&s[Q.CLB]&&FR%10===0)A.sfx('tired');
  // her breath in the cold
  if(R&&th()>2&&th()!==4&&FR%96===0)for(let i=0;i<3;i++)part(s[0]+4+(h.f?-4:4),s[1]+3,(h.f?-.25:.25)+(Math.random()-.5)*.1,-.1,30,'#ffffff',{a:.35})}
function chains(still){const s=S,h=hero;let x,y;if(TRN&&OLD){const u=ez(1-TRN);x=OLD.hx+(S[0]-OLD.hx)*u;y=OLD.hy+(S[1]-OLD.hy)*u}else{x=s[0];y=s[1]}h.vx=x;h.vy=y;const f=h.f?-1:1,w=PHY.windAt(R,s[Q.T])/90,run=Math.abs(s[Q.VX])/90,bob=h.an==='idle1'?1:0;
  h.braid.move(x+4-f*3,y+2+bob,f,w*.7,0,FR,.62);h.scarf.move(x+4-f*2,y+5+bob,f,w,-run*.24,FR,.38-.22*Math.min(1,run));h.scarf2.move(x+4-f*2,y+5+bob,f*.8,w*.8,-run*.1,FR+9,.5-.22*Math.min(1,run));for(const q of h.ghost)q.l--;while(h.ghost.length&&h.ghost[0].l<=0)h.ghost.shift()}
function parts(){for(let i=PT.length-1;i>=0;i--){const p=PT[i];p.x+=p.vx;p.y+=p.vy;p.vy+=p.g;if(p.d){p.vx*=p.d;p.vy*=p.d}if(--p.l<=0)PT.splice(i,1)}}
const ez=u=>u<0?0:u>1?1:u*u*(3-2*u);
function camTo(now){let hx=S[0]+4,hy=S[1]+5;if(R.bs){const o=R.bs;if(S[o+1]!==99&&S[o+3])hx+=Math.max(-VW*.2,Math.min(VW*.2,(S[o+3]-hx)*.4))}const W=R.w*8,H=R.h*8,side=TOUCH&&!portrait()&&!BOT?1:0,c=(v,n,sz,a,b)=>sz+a+b<=n?(sz-n)/2:Math.max(-a,Math.min(sz-n+b,v-n/2));let x=c(hx+S[Q.FACE]*18,VW,W,side*50,side*50),y=H<VH?-Math.max((VH-H)/2,VH-H-26):c(hy-(VH>230?0:4)+side*14,VH,H,0,side*30);if(R.chase&&!SET.still){}if(now){CAMX=x;CAMY=y}else{CAMX+=(x-CAMX)*.1;CAMY+=(y-CAMY)*.12}}
/* ---------- the picture */
const WX=[];for(let i=0;i<120;i++)WX.push([Math.random(),Math.random(),Math.random(),Math.random()]);
function weather(front){const w=SKY.S.wx;if(!w)return;const n=(SET.lite?.45:1)*(VW*VH/62000),t0=FR,wind=PHY.windAt(R,S[Q.T]);const cx=CAMX,cy=CAMY;
  const go=(cnt,vx,vy,sway,c,sz,len)=>{cnt=Math.min(120,cnt*n|0);for(let i=front?0:cnt>>1;i<(front?cnt>>1:cnt);i++){const q=WX[i],dp=.5+q[2]*.9,x=((q[0]*VW*1.3+t0*(vx*dp+wind*.012*dp)+Math.sin(t0*.02+i)*sway-cx*dp*.6)%(VW+20)+VW+20)%(VW+20)-10,y=((q[1]*VH*1.3+t0*vy*dp-cy*dp*.6)%(VH+20)+VH+20)%(VH+20)-10;g.fillStyle=typeof c==='string'?c:c[i%c.length];const z=dp>1.1?sz+1:sz;if(len)g.fillRect(x|0,y|0,len*dp|0||1,1);else g.fillRect(x|0,y|0,z,z)}};
  switch(w){case'petal':go(34,.35,.28,12,['#ffb0a0','#ff7a6a','#ffe0b0'],1);break;case'seed':go(40,.5,-.05,14,['#ffffff','#fff0b0'],1);break;case'leaf':go(30,.7,.4,14,['#e8a040','#c85a30','#f0d060'],1);break;case'fly':for(let i=0;i<18;i++){const q=WX[i+(front?0:18)],x=(((q[0]*VW*2+Math.sin(t0*.011+i)*30-cx*.8)%(VW+40))+VW+40)%(VW+40)-20,y=VH*.35+q[1]*VH*.6+Math.cos(t0*.017+i*2)*14,a=Math.max(0,Math.sin(t0*.04+i*3));if(a>.1){g.globalAlpha=a;g.fillStyle='#f8ffa0';g.fillRect(x|0,y|0,1,1);glow(g,x,y,7,'#d8ff70',.5);g.globalAlpha=1}}break;
   case'dust':go(40,.9,.06,8,['#ffd8a0','#e0a068'],1);break;case'dust2':go(80,3.2,.2,8,['#ffd8a0','#e8a868'],1,5);break;case'snow':go(80,.18,.42,10,['#ffffff','#d8ecff'],1);break;case'snow2':go(130,1.2,1,8,['#ffffff','#d8ecff'],1);break;case'glint':go(26,.05,.1,16,['#e0ffff','#ffffff'],1);break;
   case'ember':go(44,.12,-.42,12,['#ffb050','#ff7030','#ffe0a0'],1);break;case'ember2':go(100,.3,-1,12,['#ffb050','#ff5020','#ffe0a0'],1);break;case'ash':go(70,.2,.3,12,['#b0a0a0','#ffb070','#806070'],1);break;case'mote':go(36,.06,-.06,14,['#ffe8c0','#ffd090'],1);break;case'mote2':go(70,.1,-.12,16,['#ffb0f0','#a0e0ff','#ffffff'],1);break;
   case'storm':go(170,-3.4,.7,4,['#ffffff','#dce8ff'],1,6);break;case'storm2':go(210,4.6,1.2,4,['#ffffff','#c8d8f8'],1,8);break}}
function drawSky(K,cx,cy){g.drawImage(K.sky,0,0);const base=Math.min(VH,VH*.5+96),room=R.h*8;for(const l of K.L){let x=-((cx*l.f)%LW);if(x>0)x-=LW;const y=Math.round(base-LH+44+l.y+(room/2-VH/2-cy)*l.f*.3);for(;x<VW;x+=LW)g.drawImage(l.c,Math.round(x),y);if(y+LH<VH){g.fillStyle=K.S.m[3];g.fillRect(0,y+LH,VW,VH-y-LH)}}
  if(K.S.see==='eyes'){const b=(FR%420)<8?.1:1,x=VW*.5+Math.sin(FR*.005)*20-cx*.03,y=VH*.32+Math.sin(FR*.013)*3;for(const d of[-1,1]){glow(g,x+d*34,y,40,'#c8f0ff',.5*b);g.fillStyle='#eaffff';for(let j=-3;j<=3;j++){const w=Math.sqrt(1-j*j/12)*15*b;g.fillRect((x+d*34-w/2+d*j*1.6)|0,(y+j*b)|0,w|0,1)}g.fillStyle='#4a78c0';if(b===1)g.fillRect((x+d*34-1+Math.sign(S[0]-CAMX-VW/2)*3)|0,(y-2)|0,3,5)}}}
function drawRoom(r,p,s,ox,oy,cam,live){{const b=oy+r.h*8+RM_M;if(b<VH){g.fillStyle=TH[th()].rock[0];g.fillRect(ox-RM_M,b-1,r.w*8+2*RM_M,VH-b+1)}}g.drawImage(p.back,ox-RM_M,oy-RM_M);const T=th();for(const pass of[0,1]){if(pass===1)g.drawImage(p.front,ox-RM_M,oy-RM_M);for(const e of r.e){const bk='ur'.includes(e.k);if((pass===0)!==bk)continue;if(e.k==='P'){continue}const f=EDRAW[e.k];if(!f)continue;const x=ox+(e.k==='M'||e.k==='B'?e.cx:e.x),y=oy+(e.k==='M'||e.k==='B'?e.cy:e.y);if(x>VW+90||y>VH+90||x+e.w<-90||y+e.h<-190)continue;if(e.k==='B'){const X=ox+e.x+e.w/2,Y=oy+e.y-16;g.strokeStyle='#00000066';g.lineWidth=1;g.beginPath();g.moveTo(X,Y+.5);g.lineTo(X+e.dx,Y+e.dy+.5);g.stroke();g.fillStyle='#c8a070';g.fillRect(x+1,y-15,1,15);g.fillRect(x+e.w-2,y-15,1,15);g.fillRect(x+e.w/2-3|0,y-17,6,3);g.fillStyle='#6a4024';for(const[a,b]of[[X,Y],[X+e.dx,Y+e.dy]])g.fillRect(a-2|0,b-3|0,5,6)}
      if(e.k==='n'&&(e.gone||CARRY&&CARRY.includes(e)))continue;f(g,e,s,Math.round(x),Math.round(y),FR,T,r,live?hero:null,cam)}}
  if(r.bs)drawBoss(r,s,ox,oy,live);if(r.lamps&&!SET.lite)for(const[x,y]of r.lamps)glow(g,ox+x,oy+y,34,'#ffc870',.38+.05*Math.sin(FR*.1+x))}
function px(x,y,c,w,h){g.fillStyle=c;g.fillRect(Math.round(x),Math.round(y),w||1,h||1)}
function drawHero(ox,oy,x,y){const s=S,h=hero,al=SET.scarf||0;const full=(R.dash||1)+moreBreath(),n=Math.min(3,s[Q.DASH]);const pal=n===0?SCARF[0]:n===1?SCARF[1]:SCARF[Math.min(3,n)];
  for(const q of h.ghost){g.globalAlpha=q.l/24;g.drawImage(HERO.tint(q.an,q.f,q.c),Math.round(ox+q.x-4),Math.round(oy+q.y-6))}g.globalAlpha=1;
  if(DIEF)return;const X=ox+x,Y=oy+y;
  glow(g,X+4,Y+5,SET.lite?26:44,TH[th()].glow,.2);
  if(s[Q.DRM]){glow(g,X+4,Y+5,16,'#ffffff',.8);const im=HERO.tint('dash',h.f,'#ffffff');g.drawImage(im,Math.round(X-4),Math.round(Y-6));tail(h.scarf,ox,oy,pal,2);return}
  const br=h.braid.p;for(let i=br.length-1;i>=0;i--){const w=i>3?1:2;px(ox+br[i][0]-1,oy+br[i][1]-1,'#1a1228',w+1,w+1)}for(let i=br.length-1;i>=0;i--){const w=i>3?1:2;px(ox+br[i][0]-.5,oy+br[i][1]-.5,i===br.length-1?'#f2c25a':i&1?'#5c3040':'#3a1f2c',w,w)}
  tail(h.scarf2,ox,oy,[pal[1],pal[1],pal[1]],1);tail(h.scarf,ox,oy,pal,2);
  const im=HERO[h.an][h.f],W=17*h.sx,H=17*h.sy;const tired=s[Q.STAM]<28&&s[Q.CLB]&&(FR>>2)&1;g.drawImage(tired?HERO.tint(h.an,h.f,'#ff8a80'):im,Math.round(X+4-W/2),Math.round(Y+11-H+1),Math.round(W),Math.round(H));
  // the wrap of the scarf round her neck
  const f=h.f?-1:1,ny=Y+4+(h.an==='idle1'?1:0)+(1-h.sy)*6;px(X+(f>0?1:2),ny,pal[0],5,2);px(X+(f>0?2:3),ny,pal[2],2,1);
  if(CARRY)CARRY.forEach((e,i)=>{const q=h.scarf2.p[Math.min(6,4+i)];EDRAW.n(g,{...e,had:0},{[e.s]:0},Math.round(ox+q[0]-6-f*4),Math.round(oy+q[1]-12-i*6),FR)})}
function tail(c,ox,oy,p,w){const P=c.p,n=P.length;for(let k=0;k<2;k++)for(let i=n-1;i>=0;i--){const a=P[i],b=P[Math.max(0,i-1)],z=i<n*.45?w+1:i<n*.8?w:Math.max(1,w-1);for(const u of[0,.5]){const x=ox+a[0]+(b[0]-a[0])*u,y=oy+a[1]+(b[1]-a[1])*u;if(k===0)px(x-z/2-.5,y-z/2-.5,'#1a122899',z+1,z+1);else px(x-z/2,y-z/2,i===n-1?p[2]:i%3===1?p[1]:p[0],z,z)}}}
function drawFront(){const f=PHY.frontAt(R,S[Q.T]);if(f===null)return;const c=R.chase,hot=th()===4,cols=hot?['#3a0c10','#8a2414','#e05a20','#ffc050','#fff0b0']:th()===3?['#5a8ac8','#94c0ec','#cfe8ff','#ffffff','#ffffff']:['#182448','#3a5490','#7aa4e0','#c8ecff','#ffffff'];const ox=-Math.round(CAMX),oy=-Math.round(CAMY);
  const N=c.d==='U'?VW:VH,dir=c.d==='L'||c.d==='U'?-1:1,F=c.d==='U'?oy+f:ox+f;
  for(let q=4;q>=0;q--){const lag=[26,15,8,3,0][q];g.fillStyle=cols[q];g.globalAlpha=q===4?.85:1;for(let i=0;i<N;i+=2){const u=i+(c.d==='U'?CAMX:CAMY),w=Math.abs(Math.sin(u*.045+FR*.05+q*.9))*7+Math.abs(Math.sin(u*.11-FR*.09+q*2))*4+Math.sin(u*.31+FR*.2)*1.2,e=Math.round(F+dir*(w-lag-6));if(c.d==='U'){if(e<VH)g.fillRect(i,Math.max(0,e),2,VH)}else if(dir<0){if(e<VW)g.fillRect(Math.max(0,e),i,VW,2)}else if(e>0)g.fillRect(0,i,e,2)}}g.globalAlpha=1;
  for(let i=0;i<14;i++){const r=((FR*(1.1+i%3*.5)+i*37)%70)/70,x=F-dir*(8+r*60),y=((i*53+FR*.7*(i%2?1:-1))%N+N)%N,z=5+Math.round((1-r)*9);g.globalAlpha=.3*(1-r);g.fillStyle=cols[hot?2:3];const X=c.d==='U'?y:x,Y=c.d==='U'?x:y;g.fillRect(X-z|0,Y-(z>>1)|0,z*2,z);g.fillRect(X-(z>>1)|0,Y-z|0,z,z*2)}g.globalAlpha=1;
  if(FR%2===0){if(c.d==='U')part(CAMX+Math.random()*VW,f,(Math.random()-.5)*.6,-1.6*Math.random()-.4,30,cols[3+(FR&2?1:0)]);else part(f,CAMY+Math.random()*VH,(c.d==='L'?-1:1)*(1+Math.random()*1.6),(Math.random()-.5),30,cols[3+(FR&2?1:0)])}
  if(!hot&&th()!==3){const ex=c.d==='U'?VW/2+Math.sin(FR*.02)*30:ox+f+(c.d==='L'?26:-26),ey=c.d==='U'?oy+f+30:VH*.45+Math.sin(FR*.03)*12;ayazFace(ex,ey,c.d==='L'?-1:1)}}
/** The face in the storm that follows. */
function ayazFace(x,y,d){glow(g,x,y,46,'#a8e0ff',.45);for(const q of[-1,1]){const ex=x+q*9+d*3,ey=y;g.fillStyle='#ffffff';for(let j=-3;j<=2;j++)g.fillRect(Math.round(ex-3+(q*j)*.5),Math.round(ey+j),6-Math.abs(j),1);g.fillStyle='#2a4a9a';g.fillRect(Math.round(ex-1+d*1.5),Math.round(ey-1),2,3)}g.fillStyle='#e8faff';for(let i=-7;i<8;i++)g.fillRect(Math.round(x+i+d*3),Math.round(y+10+Math.sin(i*.9+FR*.1)*1.4),1,2)}
let VIG=null;
function vignette(){if(!VIG||VIG.w!==VW||VIG.h!==VH){const c=document.createElement('canvas');c.width=VW;c.height=VH;const q=c.getContext('2d'),d=q.createRadialGradient(VW/2,VH/2,Math.min(VW,VH)*.42,VW/2,VH/2,Math.hypot(VW,VH)*.56);d.addColorStop(0,'#08041800');d.addColorStop(1,'#08041888');q.fillStyle=d;q.fillRect(0,0,VW,VH);VIG={c,w:VW,h:VH}}g.drawImage(VIG.c,0,0)}
function draw(){if(!R)return;let cx=CAMX,cy=CAMY;const sk=SET.shake?shake:0;if(TRN&&OLD){const u=ez(1-TRN);cx=OLD.cx+(CAMX-OLD.cx)*u;cy=OLD.cy+(CAMY-OLD.cy)*u}if(sk){cx+=(Math.random()-.5)*sk;cy+=(Math.random()-.5)*sk}cx=Math.round(cx);cy=Math.round(cy);
  g.globalAlpha=1;if(SKYO&&SKYF>0){drawSky(SKYO,cx,cy);g.globalAlpha=1-SKYF;drawSky(SKY,cx,cy);g.globalAlpha=1}else drawSky(SKY,cx,cy);
  weather(0);const cam=[cx,cy];if(TRN&&OLD)drawRoom(OLD.r,OLD.p,OLD.s,-cx-OLD.o[0],-cy-OLD.o[1],cam);
  drawRoom(R,R.pic,S,-cx,-cy,cam,1);drawRests(-cx,-cy);if(R.calm)drawPlace(-cx,-cy);
  let x=S[0],y=S[1];if(TRN&&OLD){x=hero.vx;y=hero.vy}drawHero(-cx,-cy,x,y);
  for(const p of PT){g.globalAlpha=(p.a||1)*Math.min(1,p.l/p.m*1.6);g.fillStyle=p.c;g.fillRect(Math.round(p.x-cx),Math.round(p.y-cy),p.s,p.s)}g.globalAlpha=1;
  drawFront();weather(1);vignette();if(flash>0){g.globalAlpha=flash;g.fillStyle='#fff';g.fillRect(0,0,VW,VH);g.globalAlpha=1;flash-=.02}
  drawBossBar();if(WIPE)drawWipe();if(TALK&&TALK.breath)drawBreath()}
/** The change of the picture: a woven band runs across it. */
function drawWipe(){const inn=WIPE>0,u=inn?WIPE/14:1+(WIPE+14)/14,n=16,W=VW+n*2,e=u*W;g.fillStyle='#120a24';for(let y=0;y<VH;y+=n){for(let i=0;i<n;i+=2){const z=i<n/2?i:n-i;if(inn)g.fillRect(0,y+i,e-n+z*2,2);else{const a=(u-1)*W+z*2-n;g.fillRect(a,y+i,VW-a+n*2,2)}}}const ex=inn?e-n:(u-1)*W-n;for(let y=0;y<VH;y+=n)for(let i=0;i<n;i+=2){const z=(i<n/2?i:n-i)*2;g.fillStyle='#c8452e';g.fillRect(ex+z,y+i,4,2);g.fillStyle='#f2c25a';g.fillRect(ex+z+(inn?-5:5),y+i,2,2);g.fillStyle='#2f8f86';g.fillRect(ex+z+(inn?-9:9),y+i,2,2)}}
function present(){gm.imageSmoothingEnabled=false;gm.drawImage(pc,0,0,VW,VH,0,0,VW*SC,VH*SC);if(PH_<DH)drawCloth();drawPads();drawDemo()}
let CLOTH=null;
/** Upright, the lower part of the screen is a woven cloth for the thumbs. */
function drawCloth(){const h=Math.ceil((DH-PH_)/SC),w=VW;if(!CLOTH||CLOTH.width!==w||CLOTH.height!==h){const p=new Pix(w,h),K=['#1a1130','#241842','#c8452e','#f2c25a','#2f8f86','#f0e0b8'].map(hex);for(let y=0;y<h;y++)for(let x=0;x<w;x++){let c=((x>>1)+(y>>1))&1?K[0]:mixc(K[0],K[1],.7);const m=Math.abs(((x+w*8-(w>>1))%24)-12);if(y<14){const j=Math.abs(y-7);c=y===0||y===13?K[3]:y===1||y===12?K[0]:(m+j)%12<3?K[2]:(m+j)%12<5?K[3]:(m+j)%12<8?K[4]:K[0]}else if(y>16){const a=Math.abs(((x-(w>>1))%48+72)%48-24),b=Math.abs((y%48)-24),q=a+b;if(q===20||q===21)c=mixc(K[0],K[2],.5);else if(q===12)c=mixc(K[0],K[3],.32);else if(q<4)c=mixc(K[0],K[4],.5)}p.d[y*w+x]=c}CLOTH=p.out()}gm.drawImage(CLOTH,0,0,w,h,0,VH*SC,w*SC,h*SC)}
/* ---------- size */
function resize(){DPR=Math.min(3,window.devicePixelRatio||1);DW=Math.round(innerWidth*DPR);DH=Math.round(innerHeight*DPR);cv.width=DW;cv.height=DH;const port=DH>DW*1.15;const b=getComputedStyle($('safe'));SAFE={t:parseFloat(b.paddingTop)||0,r:parseFloat(b.paddingRight)||0,b:parseFloat(b.paddingBottom)||0,l:parseFloat(b.paddingLeft)||0};
  PH_=port&&TOUCH?Math.round(DH*.6):DH;SC=port?Math.max(1,Math.floor(DW/196)):Math.max(1,Math.floor(Math.min(DH/180,DW/300)));if(SET&&SET.zoom)SC=Math.max(1,SC+SET.zoom);VW=Math.ceil(DW/SC);VH=Math.ceil(PH_/SC);if(PH_<DH)PH_=VH*SC;pc.width=VW;pc.height=VH;g.imageSmoothingEnabled=false;gm.imageSmoothingEnabled=false;CLOTH=null;SKYJ=null;SKYC.clear();SKYO=null;SKY=null;if(R){setSky(R);camTo(true)}DIRTY=true}
let DIRTY=true,LT_=0,ACC=0,FT=[],IDLE=0;
function frame(now){requestAnimationFrame(frame);let dt=(now-LT_)/1000;LT_=now;if(document.hidden)return;if(dt>.1)dt=.1;if(Math.abs(dt-1/60)<.0035)dt=1/60;
  if(!PLAY||SCREEN||HELD){if(DIRTY||SCREEN==='title'){DIRTY=false;const w=SCREEN==='title';if(w)titleTick(dt);if(R){draw();present()}}return}
  const t0=performance.now();ACC+=dt*(SET.aSpeed/100);let n=0;while(ACC>=1/60-1e-6&&n<4){ACC-=1/60;tick();n++;if(!PLAY||SCREEN)break}if(n>=4)ACC=0;if(n||DIRTY){DIRTY=false;draw();present();if((FR%12)===0)hudTime()}
  const w=performance.now()-t0;FT.push(w);if(FT.length>600)FT.shift();idleWork(w<8?4:w<12?2:.5)}
