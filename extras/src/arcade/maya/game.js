/* The game itself: a pinch of dough, what it swallows, how it rises, and who minds. Knows nothing of the page. */
const START_R=.62,GOAL_R=42;
function Game(opt={}){const lv=opt.level??1,bite=[.45,1,1.5][lv],S={r:START_R,x:HOUSE.start[0],z:HOUSE.start[1],yaw:0,vx:0,vz:0,belly:0,t:0,things:layHouse(),eaten:0,count:{},ev:[],mouth:0,hurt:0,warm:0,cold:0,dash:0,cool:0,dx:0,dz:1,stuck:[],riders:{},near:null,done:false,sunT:0,best:START_R,lost:0,wob:0,full:0,first:{}};
  const ev=(k0,o)=>S.ev.push({k0,...o}),H=HOUSE;
  const C=S.cast={ants:[],mouse:{x:H.hole[0],z:H.hole[1],a:0,st:'in',t:9,hop:0},cat:{x:142,z:-36,a:0,st:'nap',t:0,hop:0},robot:{x:182,z:-4,a:-1.6,st:'dock',t:0,turn:0}};
  for(let i=0;i<12;i++)C.ants.push({x:H.nest[0]-i*1.6,z:H.nest[1]+2,a:0,i,st:'walk',t:i*.35,bite:0});
  /* gulping goes straight in the belly; the belly turns into size, fast where it is warm, not at all where it is cold */
  const vol=s=>s*s*s*.28,cap=()=>S.r*S.r*S.r*.9;
  S.cap=cap;
  const sunDir=()=>{const q=Math.sin(S.sunT*.018)*.32;return V.norm([-.30-q,.78,-.52])};S.sun=sunDir;
  /** Is this spot in the sun that falls through the window? */
  S.inSun=(x,z)=>{const s=sunDir(),T=(z+170)/-s[2],a=x+s[0]*T,b=s[1]*T;return a>-130&&a<-20&&b>98&&b<204};
  S.heatAt=(x,z)=>{let w=0;for(const q of H.warm){const d=Math.hypot(x-q.x,z-q.z);if(d<q.r)w=Math.max(w,q.k)}if(S.inSun(x,z))w=Math.max(w,1.15);return w};
  const gulp=(th,o)=>{th.gone=1;th.fly=0;const s=th.k.s;S.belly+=vol(s);S.eaten++;const c=S.count[th.k.id]=(S.count[th.k.id]||0)+1;S.mouth=1;S.pulse=1;S.fly.push({k:th.k.id,x:th.x,z:th.z,y:th.y||0,a:th.a,t:0,s});ev('gulp',{k:th.k,s,first:c===1})};S.fly=[];
  const lose=(f,who)=>{f*=bite;const v=S.r**3,b=Math.min(S.belly,v*f);S.belly-=b;S.r=Math.cbrt(Math.max(START_R**3*.8,v-(v*f-b)*.8));S.hurt=1;S.lost+=f;ev('ouch',{who,f})};
  const inWall=(x,z,m)=>x<H.x0+m||x>H.x1-m||z<H.z0+m||z>H.z1-m||H.walls.some(b=>x>b[0]-m&&x<b[2]+m&&z>b[1]-m&&z<b[3]+m);
  /* out of a round thing; the thing itself gives way a little too, so that nobody is ever shut in */
  const push=(x,z,R,o)=>{const dx=S.x-x,dz=S.z-z,d=Math.hypot(dx,dz),m=R+S.r*.86;if(d>=m)return false;/* never a jump: a table that stops being a roof moves one aside */const k=d>1e-4?Math.min(m-d,S.give)/d:0;S.x+=dx*k;S.z+=dz*k;
    if(o&&k){const g=.5*Math.min(1,(S.r/o.k.s)**2),c=o.k.cr*.8;for(const[u,v]of[[dx,dz],[dx+dz*.8,dz-dx*.8],[dx-dz*.8,dz+dx*.8]]){const nx=o.x-u*k*g,nz=o.z-v*k*g;if(!inWall(nx,nz,c)||inWall(o.x,o.z,c)){o.x=nx;o.z=nz;break}}}return true};
  const nextKind=()=>KINDS.find(k=>k.s*FIT>S.r&&k.id!=='basket'&&S.things.some(o=>!o.gone&&o.k===k)||k.s*FIT>S.r&&(k.id==='ant'||k.id==='mouse'&&!S.riders.mouse||k.id==='robot'));S.next=nextKind;
  S.step=(dt,ix,iz,dash)=>{if(S.done)return;S.t+=dt;S.sunT+=dt;const r=S.r,il=Math.hypot(ix,iz);if(il>1){ix/=il;iz/=il}
    const sp=7.4*Math.pow(r,.76)*(S.cold?.8:1),ac=1-Math.exp(-dt*5.5);S.vx+=(ix*sp-S.vx)*ac;S.vz+=(iz*sp-S.vz)*ac;S.cool=Math.max(0,S.cool-dt);
    if(dash&&S.cool<=0){if(il>.1){S.dx=ix/Math.hypot(ix,iz);S.dz=iz/Math.hypot(ix,iz)}else{S.dx=Math.sin(S.yaw);S.dz=Math.cos(S.yaw)}S.dash=.34;S.cool=1.25;ev('dash')}
    let vx=S.vx,vz=S.vz;if(S.dash>0){S.dash-=dt;const k=sp*2.9*Math.min(1,S.dash*6+.3);vx+=S.dx*k;vz+=S.dz*k}S.x+=(vx+(S.kx||0))*dt;S.z+=(vz+(S.kz||0))*dt;S.kx=(S.kx||0)*Math.exp(-dt*4);S.kz=(S.kz||0)*Math.exp(-dt*4);S.fx=vx;S.fz=vz;
    if(il>.08||S.dash>0){const w=Math.atan2(S.dash>0?S.dx:ix,S.dash>0?S.dz:iz);let d=w-S.yaw;d=Math.atan2(Math.sin(d),Math.cos(d));S.yaw+=d*(1-Math.exp(-dt*9))}
    /* what is near: swallowed, or in the way */
    let close=0;S.give=(sp*4.5+10)*dt;const see=r*2.3;for(const o of S.things){if(o.gone)continue;const dx=o.x-S.x,dz=o.z-S.z,k=o.k,R=r+k.cr*1.2+see;if(dx>R||dx<-R||dz>R||dz<-R)continue;const d=Math.hypot(dx,dz);
      if(k.s*FIT<=r){if(d<r*.98+k.s*.25){if(k.id==='basket'&&C.cat.st==='nap'){C.cat.st='up';C.cat.t=0}gulp(o)}else if(d<r*2.1+k.s)close=Math.max(close,1-(d-r)/(r*1.2+k.s))}
      else{const L=H.legs[k.id];if(L&&r<(k.id==='table'?26:k.id==='chair'?15:10)){const c=Math.cos(o.a),s=Math.sin(o.a);for(const[u,v]of L)push(o.x+u*c+v*s,o.z-u*s+v*c,H.legR[k.id],o)}else if(push(o.x,o.z,k.id==='table'?40:k.cr,o)&&r>.5*k.s)S.bump=o}}
    S.mouth+=((close>0?.25+.6*Math.min(1,close):0)-S.mouth)*(1-Math.exp(-dt*(S.mouth>close?5:12)));
    for(const b of H.walls){const cx=Math.max(b[0],Math.min(b[2],S.x)),cz=Math.max(b[1],Math.min(b[3],S.z)),dx=S.x-cx,dz=S.z-cz,d=Math.hypot(dx,dz),m=r*.9;if(d<m){if(d>1e-4){S.x=cx+dx/d*m;S.z=cz+dz/d*m}else S.z=b[3]+m}}
    S.x=Math.max(H.x0+r*.9,Math.min(H.x1-r*.9,S.x));S.z=Math.max(H.z0+r*.5,Math.min(H.z1-r*.4,S.z));
    /* rising */
    const heat=S.heatAt(S.x,S.z),cd=Math.hypot(S.x-H.cold[0],S.z-H.cold[1])<H.cold[3]&&!heat;S.warm+=(heat-S.warm)*(1-Math.exp(-dt*5));S.cold=cd;
    if(S.belly>0){const rate=heat?1.5*heat:cd?.02:.16,d=Math.min(S.belly,(S.belly*rate+cap()*rate*.12)*dt);S.belly-=d;S.r=Math.cbrt(r*r*r+d*(heat?1.55:1));if(heat&&d>0)S.rise=1}S.rise=Math.max(0,(S.rise||0)-dt*2);
    S.full=Math.min(1.6,S.belly/cap());if(S.full>1&&!S.wasFull){S.wasFull=1;ev('full')}if(S.full<.4)S.wasFull=0;
    if(S.r>S.best)S.best=S.r;S.hurt=Math.max(0,S.hurt-dt*1.8);S.pulse=Math.max(0,(S.pulse||0)-dt*2.6);
    for(const f of S.fly)f.t+=dt*5;const q=S.fly.filter(f=>f.t>=1);if(q.length){for(const f of q){const a=Math.random()*6.283,e=.15+Math.random()*.9;S.stuck.push({k:f.k,s:f.s,d:[Math.cos(a)*Math.cos(e),Math.sin(e),Math.sin(a)*Math.cos(e)],t:0,a:Math.random()*6})}S.fly=S.fly.filter(f=>f.t<1);if(S.stuck.length>26)S.stuck.splice(0,S.stuck.length-26)}for(const s of S.stuck)s.t+=dt*(heat?.5:.16);S.stuck=S.stuck.filter(s=>s.t<1);
    const nx=nextKind();if(nx!==S.nx){if(S.nx&&nx&&nx.i>S.nx.i)ev('tier',{k:S.nx});S.nx=nx}
    ants(dt);mouse(dt);cat(dt);robot(dt);if(S.r>=GOAL_R&&!S.done){S.done=true;ev('end')}};
  const go=(o,x,z,v,dt)=>{const dx=x-o.x,dz=z-o.z,d=Math.hypot(dx,dz);if(d>1e-3){let q=Math.atan2(dx,dz)-o.a;q=Math.atan2(Math.sin(q),Math.cos(q));o.a+=q*(1-Math.exp(-dt*8));const m=Math.min(d,v*dt);o.x+=dx/d*m;o.z+=dz/d*m;o.hop=(o.hop||0)+dt*9}return d};
  const knock=(o,k)=>{const dx=S.x-o.x,dz=S.z-o.z,d=Math.hypot(dx,dz)||1;S.kx=dx/d*k;S.kz=dz/d*k};
  function ants(dt){const A=KIND.ant;for(const a of C.ants){if(a.gone)continue;const d=Math.hypot(S.x-a.x,S.z-a.z);a.bite-=dt;
      if(S.r>=A.s*FIT){if(d<S.r+A.s*.3){a.gone=1;S.count.ant=(S.count.ant||0);gulp({k:A,x:a.x,z:a.z,a:a.a});continue}if(d<S.r*3+2){go(a,a.x*2-S.x,Math.max(H.z0+1,a.z*2-S.z),3.4,dt);a.st='flee';continue}}
      else if(S.t>25&&d<8&&a.bite<=0&&(a.i%3===0||lv===2)){go(a,S.x,S.z,3.9,dt);if(S.dash>0&&d<S.r*3){a.bite=5;continue}if(d<S.r+.55){lose(.05,'ant');a.bite=9}continue}
      a.t+=dt*.5;const u=((a.t*.9+a.i*1.35)%32)/32,p=u<.5?u*2:2-u*2,x=H.nest[0]-p*34+Math.sin(p*9)*1.6,z=H.nest[1]+2.4+p*13+Math.sin(p*14)*1.1;go(a,x,z,2.6,dt)}}
  function mouse(dt){const m=C.mouse,K=KIND.mouse;if(m.st==='ride')return;const d=Math.hypot(S.x-m.x,S.z-m.z);m.t-=dt;if(m.st==='in'){if(m.t<=0&&S.r>1.5&&S.r<K.s*FIT*1.9&&Math.abs(S.x-H.hole[0])<330){m.st='out';m.t=26;ev('mouse')}return}
      if(S.r>=K.s*FIT&&d<S.r+2.4){m.st='ride';S.riders.mouse=1;S.count.mouse=1;S.belly+=vol(K.s);ev('ride',{k:K});return}
      if(m.st==='out'){const big=S.r>=K.s*FIT;if(big&&d<S.r*5){go(m,m.x+(m.x-S.x),Math.max(H.z0+4,Math.min(H.z1-6,m.z+(m.z-S.z))),15,dt);m.x=Math.max(H.x0+5,Math.min(H.x1,m.x))}else go(m,S.x,S.z,big?10:d>70?52:12+S.r*3.4,dt);if(!big&&d<S.r+3.2){lose(.10,'mouse');knock(m,S.r*6);m.st='home'}if(m.t<=0)m.st='home'}
      else if(go(m,H.hole[0],H.hole[1],40,dt)<2){m.st='in';m.t=22+Math.random()*10}}
  function cat(dt){const c=C.cat;if(c.st==='ride')return;c.t+=dt;const d=Math.hypot(S.x-c.x,S.z-c.z);if(c.st==='nap'){if(S.r>3.2&&d<46&&S.r<30||S.r>=17&&d<60){c.st='up';c.t=0;ev('cat')}return}
      if(S.r>=17){go(c,S.x,S.z,46,dt);if(d<S.r+9){c.st='ride';S.riders.cat=1;ev('ride',{k:{id:'cat',name:t('The cat','Kedi')}})}return}
      if(c.st==='up'){if(c.t<.7)return;go(c,S.x,S.z,20+S.r*1.5,dt);if(d<S.r+12){lose(.07,'cat');knock(c,S.r*9+20);c.st='off';c.t=0}if(c.t>9)c.st='off'}
      else{if(go(c,142,-36,26,dt)<1.5&&c.t>7)c.st='nap'}}
  function robot(dt){const o=C.robot,K=KIND.robot;if(o.gone)return;const d=Math.hypot(S.x-o.x,S.z-o.z);if(o.st==='dock'){if(S.r>2.2){o.st='go';ev('robot')}return}
      if(S.r>=K.s*FIT&&d<S.r+K.s*.4){o.gone=1;gulp({k:K,x:o.x,z:o.z,a:o.a});return}o.t-=dt;o.cool=(o.cool||0)-dt;if(o.turn>0){o.turn-=dt;o.a+=o.dir*dt*1.9;return}
      const v=S.r>=K.s*FIT?30:17,nx=o.x+Math.sin(o.a)*v*dt,nz=o.z+Math.cos(o.a)*v*dt,m=17;let hit=nx<H.x0+m||nx>H.x1-m||nz<H.z0+m+1||nz>H.z1-m||H.walls.some(b=>nx>b[0]-m&&nx<b[2]+m&&nz>b[1]-m&&nz<b[3]+m)||S.things.some(q=>!q.gone&&q.k.s>7&&Math.hypot(nx-q.x,nz-q.z)<(q.k.id==='table'?44:q.k.cr)+15&&Math.hypot(nx-q.x,nz-q.z)<Math.hypot(o.x-q.x,o.z-q.z));
      if(hit){o.turn=.5+Math.random()*.9;o.dir=Math.random()<.5?-1:1}else{o.x=nx;o.z=nz}if(S.r<K.s*FIT&&d<S.r*.8+16&&o.cool<=0){lose(.12,'robot');knock(o,S.r*7+40);o.cool=3}}
  /** The save: one letter of hex for every four things. */
  S.pack=()=>{let b='';for(let i=0;i<S.things.length;i+=4){let v=0;for(let j=0;j<4;j++)if(S.things[i+j]&&S.things[i+j].gone)v|=1<<j;b+=v.toString(16)}return{lay:S.things.length,lv,r:+S.r.toFixed(4),belly:+S.belly.toFixed(3),x:+S.x.toFixed(2),z:+S.z.toFixed(2),t:+S.t.toFixed(1),b,c:S.count,e:S.eaten,l:+S.lost.toFixed(3),d:S.riders,a:C.ants.map(a=>a.gone?1:0).join(''),o:C.robot.gone?1:0}};
  S.unpack=p=>{S.r=S.best=p.r;S.belly=p.belly||0;S.x=p.x;S.z=p.z;S.t=S.sunT=p.t||0;S.count=p.c||{};S.eaten=p.e||0;S.lost=p.l||0;S.riders=p.d||{};if(p.lay===S.things.length)for(let i=0;i<S.things.length;i++)if(parseInt(p.b[i>>2]||'0',16)>>(i&3)&1)S.things[i].gone=1;if(p.a)[...p.a].forEach((v,i)=>{if(v==='1'&&C.ants[i])C.ants[i].gone=1});if(p.o)C.robot.gone=1;if(S.riders.cat)C.cat.st='ride';if(S.riders.mouse)C.mouse.st='ride';S.nx=nextKind();return S};
  S.nx=nextKind();return S}

/** Where on the dough a direction comes to: the same shape as in the painter, without the trembling. */
function skin(S,B,d,k=1){let[x,y,z]=d;const lo=Math.max(0,Math.min(1,(.5-y)/1.2)),s=lo*lo*(3-2*lo);x*=1+.17*s;z*=1+.17*s;y=y<0?y*.46:y;y+=.44;const u=Math.max(0,y);x+=B.lx*(u-.25)*.42;z+=B.lz*(u-.25)*.42;const al=x*B.sx+z*B.sz;x+=B.sx*al*B.st;z+=B.sz*al*B.st;const p=-x*B.sz+z*B.sx;x+=B.sz*p*B.st*.34;z-=B.sx*p*B.st*.34;y*=1-B.st*.26;return[S.x+x*S.r*k,y*S.r*k,S.z+z*S.r*k]}
/** Puts the kitchen and everybody in it before the painter, and says from where to look. */
function viewOf(S,P,o){const{w,h,time}=o,r=S.r,tall=h>w*1.05,B=o.B||(o.B={lx:0,lz:0,sx:0,sz:1,st:0}),dt=o.dt||.016,sp=7.4*Math.pow(r,.76);
  B.lx+=((S.fx||0)/sp*.55-B.lx)*Math.min(1,dt*7);B.lz+=((S.fz||0)/sp*.55-B.lz)*Math.min(1,dt*7);const st=S.dash>0?.55:0;B.st+=(st-B.st)*Math.min(1,dt*(st?20:7));if(S.dash>0){B.sx=S.dx;B.sz=S.dz}
  const R=o.zoom=o.zoom?o.zoom+(r-o.zoom)*Math.min(1,dt*2.4):r,K=(tall?10.6:8.1)*(o.K||1),pt=o.pitch??(.62+.16*Math.min(1,R/40)),eyeD=R*K,yw=o.yaw||0;
  const at=o.at||[S.x+(o.ox||0),R*.75,S.z+(o.oz||0)-(tall?R*.2:0)],eye=o.eye||[at[0]+Math.sin(yw)*Math.cos(pt)*eyeD,at[1]+Math.sin(pt)*eyeD,at[2]+Math.cos(yw)*Math.cos(pt)*eyeD];
  P.clear();const q0=Q.yaw(0);P.put('counter',0,0,0,1,q0);P.put('oven',0,0,0,1,q0);P.put('fridge',0,0,0,1,q0);P.put('walls',0,0,0,1,q0);P.put('heater',0,0,0,1,q0);P.put('door',0,0,0,1,q0);P.put('rug',8,0,20,1,Q.yaw(.06));P.put('mat',182,0,80,1,q0);
  const see=(o.far||eyeD*3.2+60);for(const t of S.things){if(t.gone||o.clear&&Math.abs(t.x-o.clear[0])<o.clear[2]+t.k.cr&&Math.abs(t.z-o.clear[1])<o.clear[3]+t.k.cr||o.clear&&t.k.s>5&&Math.abs(t.x-o.clear[0])<125&&t.z>o.clear[1])continue;const k=t.k,dx=t.x-at[0],dz=t.z-at[2],ax=dx*Math.cos(yw)-dz*Math.sin(yw),az=dx*Math.sin(yw)+dz*Math.cos(yw);if(k.s<R*.045)continue;if(k.s<9&&(Math.abs(ax)>see*(tall?.6:1)+k.s||az<-see-k.s||az>eyeD+k.s))continue;if(k.s<2&&Math.hypot(dx,dz)>k.s*170+R*9)continue;let a=1;const T=H_TALL[k.id];if(T&&!o.still){/* a big thing between the eye and the dough becomes thin */const c=Math.cos(t.a),s=Math.sin(t.a),L=v=>{const x=v[0]-t.x,z=v[2]-t.z;return[x*c-z*s,v[1],x*s+z*c]},A=L(eye),b=L([S.x,r*.8,S.z]);let u=0,v=1;for(const[i,lo,hi]of[[0,-T[0]-R*.4,T[0]+R*.4],[1,0,T[2]+R*.3],[2,-T[1]-R*.4,T[1]+R*.4]]){const d=b[i]-A[i];if(Math.abs(d)<1e-6){if(A[i]<lo||A[i]>hi)u=2;continue}const e=(lo-A[i])/d,f=(hi-A[i])/d;u=Math.max(u,Math.min(e,f));v=Math.min(v,Math.max(e,f))}const on=u<v&&u<.97&&k.s*FIT>r;t.fade=(t.fade??1)+((on?.16:1)-(t.fade??1))*Math.min(1,dt*6);a=t.fade}
    const sh=S.bump===t&&S.t-(t.bt||0)>1?(t.bt=S.t,1):0;P.put(k.id,t.x,t.y||0,t.z,1,Q.yaw(t.a),a)}S.bump=null;
  const c=S.cast,hop=(q,k)=>Math.abs(Math.sin(q.hop||0))*k;for(const a of c.ants)if(!a.gone&&R<14)P.put('ant',a.x,hop(a,.1),a.z,1,Q.yaw(a.a,0,Math.sin((a.hop||0)*1.3)*.09));P.put('nest',H_NEST[0],0,H_NEST[1]+.6,1,q0);
  if(c.mouse.st==='out'||c.mouse.st==='home')P.put('mouse',c.mouse.x,hop(c.mouse,1.2),c.mouse.z,1,Q.yaw(c.mouse.a,Math.sin(c.mouse.hop*2)*.12));
  if(c.cat.st==='nap')P.put('curl',142,2.4,-36,1+.012*Math.sin(time*1.6),Q.yaw(.3));else if(c.cat.st!=='ride')P.put('cat',c.cat.x,hop(c.cat,5),c.cat.z,1,Q.yaw(c.cat.a,0,Math.sin(c.cat.hop||0)*.1));
  if(!c.robot.gone)P.put('robot',c.robot.x,0,c.robot.z,1,Q.yaw(c.robot.a));
  const body={x:S.x,z:S.z,r,lx:B.lx,lz:B.lz,sx:B.sx,sz:B.sz,st:B.st,yaw:S.yaw,pulse:S.pulse||0,fat:Math.min(1.3,S.full),mouth:S.mouth,heat:Math.min(1.2,S.warm),hurt:S.hurt,flat:S.hurt*.3,brown:o.brown||0};
  for(const f of S.fly){const u=f.t,x=f.x+(S.x-f.x)*u,z=f.z+(S.z-f.z)*u;P.put(f.k,x,f.y+Math.sin(u*3.14)*r*.5,z,1-.6*u,Q.yaw(f.a+u*3,u))}
  for(const s of S.stuck){const k=Math.min(1,r*.27/s.s)*(1-s.t*.45),q=skin(S,B,s.d,.97-s.t*.42);P.put(s.k,q[0]-s.d[0]*s.s*k*.45,q[1]-s.d[1]*s.s*k*.45,q[2]-s.d[2]*s.s*k*.45,k,Q.mul(Q.up(s.d),Q.yaw(s.a)))}
  /* two black cumin seeds for eyes */const bl=(time%4.3)<.13?.12:1,ey=S.hurt>.4?.55:1;for(const e of[-1,1]){const a=S.yaw+e*.44,d=V.norm([Math.sin(a),.52,Math.cos(a)]),q=skin(S,B,d,.985);P.put('eye',q[0],q[1],q[2],r*.135*(bl<1?.5:1)*ey,Q.yaw(a,-.45))}
  if(S.riders.cat){const q=skin(S,B,[0,1,0]);P.put('cat',q[0],q[1]-2,q[2],1,Q.yaw(S.yaw*.5,Math.sin(time*2)*.03,B.lx*.1))}if(S.riders.mouse){const d=V.norm([.75,.75,.3]),q=skin(S,B,d);P.put('mouse',q[0],q[1]-1.5,q[2],1,Q.yaw(.5,-.3))}
  if(o.extra)o.extra(P);const sun=S.sun();return P.frame({w,h,eye,at,fov:tall?.86:.74,sun,win:[-130,-20,98,204],t:time,zoom:R,near:R,mid:[at[0],at[2]-R*1.5],reach:Math.max(8,eyeD*(tall?1.35:1.5)),body:o.nobody?null:body,warm:[...HOUSE.warm,{x:HOUSE.start[0],z:HOUSE.start[1],r:0,k:0}],cold:HOUSE.cold,pts:o.pts,sunK:o.sunK??1,rays:o.rays,tint:o.tint,to:o.to})}
const H_TALL=HOUSE.tall,H_NEST=HOUSE.nest;
