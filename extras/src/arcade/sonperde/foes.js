/* Son Perde: how the others think. Everyone announces a blow before it lands. */
let FID=1;
function newFoe(id,x,y,o={}){const D=FOE[id],st=RUN.step,df=1+.3*(RUN.wick||0);const hp=Math.round(D.hp*HPK[st]*df*(o.elite?3.4:1));const f={f:1,id2:FID,id:FID++,kind:id,D,x,y,w:D.w,h:D.h,vx:0,vy:0,face:Math.random()<.5?1:-1,hp,max:hp,dm:DMK[st]*(1+.16*(RUN.wick||0))*(o.elite?1.35:1),tm:rnd(0,9),ph:0,st:'idle',t:0,k:0,fx:{},cd:rnd(.2,.8),fly:D.fly,still:D.still,big:D.big||o.elite,shield:D.shield,shell:D.shell,thorn:D.thorn,ambush:D.ambush,ground:!D.fly,pose:{},elite:o.elite,hx:x,hy:y,sc:o.elite?1.28:1,called:o.called};if(o.elite){f.w*=1.2;f.h*=1.24}if(D.fly){f.y-=70;f.hy=f.y}V.foes.push(f);return f}
function foesStep(dt){const h=V.h;for(const f of V.foes){if(f.dead)continue;f.tm+=dt;f.flash=Math.max(0,(f.flash||0)-dt);f.broke=Math.max(0,(f.broke||0)-dt);f.nearWall=Math.max(0,(f.nearWall||0)-dt);f.lost=Math.max(0,(f.lost||0)-dt);f.guardT=Math.max(0,(f.guardT||0)-dt);
  tickFx(f,dt);if(f.dead)continue;if(f.boss){f.brain(f,dt);continue}
  if(Math.abs(f.x-h.x)>760||Math.abs(f.y-h.y)>520){continue}foeStep(f,dt*(f.fx.ice>0?.5:1))}
  V.foes=V.foes.filter(f=>!f.dead)}
function tickFx(f,dt){for(const k in f.fx)if(f.fx[k]>0)f.fx[k]-=dt;f.fxT=(f.fxT||0)+dt;if(f.fxT>.5){f.fxT=0;const p=(3.2+1.3*RUN.step)*(1+.07*(dye('al')+dye('civit')+dye('zer')));if(f.fx.fire>0){harm(f,p*1.5,{dot:1});ember(f.x+rnd(-f.w/2,f.w/2),f.y-rnd(0,f.h),3)}if(!f.dead&&f.fx.bleed>0){harm(f,p*1.25,{dot:1});stuffing(f.x,f.y-f.h/2,2)}if(!f.dead&&f.fx.poison>0){harm(f,p,{dot:1})}}}
const ahead=(f,d,s=1)=>{const v=cell(f.x+d*(f.w/2+6),f.y+6);return hard(v)||v===PLAT||v===ROPE};
function foeStep(f,dt){const D=f.D,h=V.h;f.t+=dt;f.cd-=dt;const tgt=f.lure&&f.lure.t>0?f.lure:h;if(f.lure&&f.lure.t<=0)f.lure=null;const dx=tgt.x-f.x,dy=(tgt.y-tgt.h/2)-(f.y-f.h/2),ad=Math.abs(dx),see=(h.hide<=0&&f.lost<=0||tgt!==h)&&h.st!=='dead';
  if(f.st==='stun'){f.stunT-=dt;f.vx=near(f.vx,0,700*dt);grav(f,dt);if(f.stunT<=0){f.st='idle';f.cd=.3;f.poise=0}return}
  if(f.st==='hurt'){f.kb=(f.kb||0)-dt;if(f.kb<=0)f.vx=near(f.vx,0,900*dt);grav(f,dt);if(f.t>.24){f.st='idle'}return}
  if(f.st==='wind'||f.st==='hit'||f.st==='rec'||f.st==='show')return act(f,dt,tgt);
  /* waiting to be noticed */
  if(!f.awake){if(f.ambush){if(ad<120&&Math.abs(dy)<60&&see)f.awake=1;else return}else{const r=f.fly?300:320;if(see&&ad<r&&Math.abs(dy)<110&&sight(f.x,f.y-f.h*.7,tgt.x,tgt.y-24)){f.awake=1;f.cd=Math.max(f.cd,.35);V.marks.push({k:'saw',f,t:.5})}else{patrol(f,dt);return}}}
  if(!see){patrol(f,dt);return}if(ad>560||Math.abs(dy)>360){f.awake=f.ambush?1:0}
  f.face=ad>4?sgn(dx):f.face;
  /* a blow, if one fits */
  if(f.cd<=0&&f.y-f.h>0){const l=D.a.filter((a,i)=>!a.only&&ad<a.r+tgt.w/2&&(!f['c'+i]||f['c'+i]<f.tm)&&(a.shot||a.dive||f.fly?Math.abs(dy)<230:Math.abs(dy)<(a.leap?120:58))&&(a.heal?V.foes.some(q=>q!==f&&!q.dead&&q.hp<q.max*.7&&dist(q,f)<a.r):1)&&(!(a.shot||a.dive)||sight(f.x,f.y-f.h*.6,tgt.x,tgt.y-24)));if(l.length){const a=pick(l);begin_(f,a);return}}
  walk(f,dt,dx,dy,ad)}
function begin_(f,a){f.atk=a;f.st='wind';f.t=0;f.k=0;f.blow=a.b;f.did=0;f.seen=0;if(!a.dash&&!a.roll)f.vx=0;f.w0=a.w*(1-.05*Math.min(3,RUN.wick||0));if(a.tele)f.tx=1;V.marks.push({k:'warn',f,t:Math.min(.4,f.w0)});if(a.b==='gun'||a.shot&&a.shot.pic==='saçma')V.marks.push({k:'aim',f,t:f.w0})}
function grav(f,dt){if(f.fly){f.vy=near(f.vy,0,400*dt);f.vx=near(f.vx,0,400*dt);const gx=f.ghost;shift(f,dt);return}f.vy=Math.min(760,f.vy+GRAV*dt);shift(f,dt);f.ph+=Math.abs(f.vx)*dt*.07;if(f.y>L.h*T+100)f.dead=1;if(cell(f.x,f.y-4)===SPIKE_&&f.ground){if(!f.spT||f.spT<f.tm){f.spT=f.tm+.8;harm(f,f.max*.2,{dot:1});f.vy=-420;f.vx=f.face*140}}}
function patrol(f,dt){if(f.still||f.ambush){grav(f,dt);return}if(f.fly){f.vx=near(f.vx,Math.cos(f.tm*.8+f.id)*26,80*dt);f.vy=near(f.vy,(f.hy-f.y)*1.2+Math.sin(f.tm*1.4)*16,120*dt);const o=f.fly;shift(f,dt);if(Math.abs(f.vx)>4)f.face=sgn(f.vx);return}
  f.pt=(f.pt||rnd(1,3))-dt;if(f.pt<0){f.pt=rnd(1,3.5);f.pv=Math.random()<.45?0:Math.random()<.5?-1:1}const s=f.pv||0;if(s){f.face=s;if(f.ground&&(!ahead(f,s)||f.wall===s))f.pv=-s}f.vx=(f.pv||0)*f.D.sp*.4;grav(f,dt)}
function walk(f,dt,dx,dy,ad){const D=f.D,s=sgn(dx),sp=D.sp*(f.elite?1.12:1);if(f.still){grav(f,dt);return}
  if(f.fly){let gx=V.h.x-s*(D.keep||60),gy=V.h.y-(D.keep?96:64);if(D.a[0].die)gx=V.h.x,gy=V.h.y-24;const ex=gx-f.x,ey=gy+Math.sin(f.tm*2+f.id)*14-f.y,d=Math.hypot(ex,ey)||1;f.vx=near(f.vx,ex/d*Math.min(sp,d*3),sp*4*dt);f.vy=near(f.vy,ey/d*Math.min(sp,d*3),sp*4*dt);shift(f,dt);return}
  let want=s;if(D.keep){if(ad<D.keep*.65)want=-s;else if(ad<D.keep*1.15)want=0}else if(ad<26)want=0;if(want&&f.ground&&!ahead(f,want))want=dy>40&&!D.keep&&cell(f.x+want*(f.w/2+8),f.y+T*3)!==0?want:0;
  if(f.ground&&f.wall&&f.wall===want&&!f.big&&!hard(cell(f.x+want*20,f.y-T*2-8))&&!hard(cell(f.x,f.y-f.h-20)))f.vy=-440;f.vx=near(f.vx,want*sp,900*dt);if(dy>50&&ad<70&&f.on===PLAT&&f.ground&&!D.keep){f.dropT=.2}f.dropT=(f.dropT||0)-dt;f.drop=f.dropT>0;if(f.drop&&f.ground)f.y+=2;grav(f,dt)}
function act(f,dt,tgt){const a=f.atk,h=V.h,D=f.D;if(!a){f.st='idle';return}
  if(f.st==='wind'){f.k=f.t/f.w0;if(f.k<.75&&!a.roll&&!(a.dash&&f.k>.5))f.face=sgn(tgt.x-f.x)||f.face;f.vx=near(f.vx,0,800*dt);grav(f,dt);
    if(a.tele&&f.k>.45&&f.tx){f.tx=0;puff(f);const side=Math.random()<.6?-tgt.face||1:tgt.face||1;for(const s of[side,-side]){const nx=tgt.x+s*(a.burst?20:120);if(!hard(cell(nx,tgt.y-20))&&!hard(cell(nx,tgt.y-44))){f.x=nx;f.y=f.fly?tgt.y-30:tgt.y-2;f.vy=0;break}}f.face=sgn(tgt.x-f.x);puff(f)}
    if(f.t>=f.w0){f.st='hit';f.t=0;f.k=0;fireFoe(f,a,tgt)}return}
  if(f.st==='hit'){f.k=f.t/a.h;if(a.dash||a.roll){if(!f.fly&&a.dash>0&&!a.roll&&f.ground&&!ahead(f,f.face)&&!a.leap)f.vx=0;if(f.wall&&(a.roll||a.b==='butt')){if(a.roll){f.face*=-1;f.vx=f.face*a.dash}else if(!f.did2){f.did2=1;V.quake(7);A.play('crash');f.vx=-f.face*80;stun(f,1.2);return}}if(a.roll&&f.ground&&!ahead(f,f.face)){f.face*=-1;f.vx=f.face*a.dash}}f.roll=!!a.roll;if(!a.dash&&!a.dive&&!a.leap)f.vx=near(f.vx,0,900*dt);
    if(f.fly&&a.dive){if(f.wall||f.ground)f.t=a.h;f.vy+=(a.dive>500?0:0)*dt;shift(f,dt)}else grav(f,dt);if(f.t>=a.h&&a.leap&&!f.ground&&f.t<1.4){f.t=a.h-.001}
    if(a.box&&(a.multi?(f.mt=(f.mt||0)-dt)<=0:!f.seen)){const q=boxOf(f,a.box);if(touch(q,h)){const r=hurtHero(D.d*f.dm,f,{push:a.push,st:a.st});if(r)f.seen=1;if(a.multi)f.mt=a.multi;if(r==='parry')return}for(const p of V.pets)if(p.k==='hacivat'&&touch(q,p))p.sw=1}
    if(a.trail&&(f.tr=(f.tr||0)-dt)<0){f.tr=.09;V.zones.push({k:'fire',x:f.x,y:f.y,r:16,t:1.6,own:'f',kind:f.kind,D:D.d*f.dm*.5,tk:.2})}
    if(f.t>=a.h){f.roll=0;f.mt=0;if(a.slam||a.leap&&f.big){V.quake(6);dust(f.x,f.y,8)}if(a.slam&&f.ground)for(const s of[-1,1])V.zones.push({k:'wave',x:f.x+s*18,y:f.y,vx:s*230,t:.5,own:'f',kind:f.kind,D:D.d*f.dm*.7,seen:new Set(),r:18});if(a.die){f.dead=0;f.hp=0;V.foes=V.foes.filter(q=>q!==f);f.dead=1;return}if(a.next!=null){const n=D.a[a.next];begin_(f,n);return}f.st='rec';f.t=0;f.vx*=.3}return}
  f.k=f.t/a.c;f.vx=near(f.vx,0,900*dt);grav(f,dt);if(f.t>=a.c){f.st='idle';f.cd=a.cd*rnd(.8,1.25);const i=D.a.indexOf(a);f['c'+i]=f.tm+a.cd;f.atk=null;f.poise=0}}
function fireFoe(f,a,tgt){const h=V.h,s=f.face;if(a.dash)f.vx=s*a.dash;if(a.leap){const g=Math.abs(tgt.x-f.x);f.vx=s*clamp(g*1.5,90,a.leap[0]);f.vy=a.leap[1];f.ground=false}if(a.dive){const an=Math.atan2(tgt.y-24-f.y,tgt.x-f.x);f.vx=Math.cos(an)*a.dive;f.vy=Math.sin(an)*a.dive}
  if(a.wave)V.zones.push({k:'wave',x:f.x+s*30,y:f.y,vx:s*260,t:.9,own:'f',kind:f.kind,D:f.D.d*f.dm*.75,seen:new Set(),r:20});A.play(a.shot?(a.b==='gun'?'bang':'foeshot'):a.burst?'puff':'foeswing');if(a.wave)V.quake(6);
  if(a.burst){blast(f.x,f.y-f.h/2,a.burst*f.sc,f.D.d*f.dm,'f',{kind:f.kind})}
  if(a.heal){for(const q of V.foes)if(q!==f&&!q.dead&&dist(q,f)<a.r){q.hp=Math.min(q.max,q.hp+q.max*a.heal);V.marks.push({k:'leech',x0:f.x,y0:f.y-f.h/2,x1:q.x,y1:q.y-q.h/2,t:.4,c:'#ffd766'})}ringFx(f.x,f.y-24,'#ffd766',90)}
  if(a.shot)shoot(f,a.shot,f.x+s*14,f.y-f.h*.62,tgt,f.D.d*f.dm)}
/* a shot from a figure; lob: aimed so that it falls where you stand */
function shoot(f,q,x,y,tgt,dmg){const h=tgt||V.h,n=q.n||1,dx=h.x-x,dy=(h.y-24)-y;let base=Math.atan2(dy,dx),sp=q.sp;if(q.lob){const s=sgn(dx),tm=clamp(Math.abs(dx)/Math.max(120,q.sp*.72),.35,1.5);const vx=dx/tm,vy=(dy-.5*q.g*tm*tm)/tm;base=Math.atan2(vy,vx);sp=Math.hypot(vx,vy)}
  for(let i=0;i<n;i++){const a=q.ring?i/n*TAU:base+(n>1?(i-(n-1)/2)*(q.sp2||.2)/(n-1)*2:0);const v=sp*(q.lob&&n>1?1+(i-(n-1)/2)*.14:1);V.shots.push({own:'f',kind:f.kind,x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v,g:q.g,r:q.r,life:q.life,pic:q.pic,dmg,boom:q.boom,cloud:q.cloud,fire:q.fire,spin:q.spin||0,bn:q.bounce||0,home:q.home,big:q.big,st:q.st,nowall:q.nowall,t:0,a:0,seen:null})}}
const puff=f=>{for(let i=0;i<10;i++)bit({x:f.x+rnd(-12,12),y:f.y-rnd(0,f.h),vx:rnd(-50,50),vy:rnd(-60,10),r:rnd(5,10),c:'#fbf0cc',t:.5,g:0,fade:1})};
/* ================= the great ones ================= */
function newBoss(id,x,y){const B=BOSS[id],st=RUN.step,hp=Math.round(B.hp*(1+.42*(RUN.wick||0))*(1+.1*Math.max(0,(RUN.pow||0))));const f={f:1,boss:id,id:FID++,kind:id,D:{d:B.d,a:[]},x,y,w:B.w,h:B.h,vx:0,vy:0,face:-1,hp,max:hp,dm:DMK[st]*(1+.16*(RUN.wick||0)),tm:0,ph:0,st:'show',t:0,k:0,fx:{},cd:1.2,ground:true,pose:{},big:1,sc:1,awake:1,phase:1,mv:'',brain:BRAIN[id]};V.foes.push(f);V.boss=f;if(id==='evran'){f.fly=1;f.seg=[];for(let i=0;i<9;i++)f.seg.push({x:x+i*30,y:y});f.y-=120}if(id==='perdeci')f.fly=0;return f}
const bd=(f,k=1)=>f.D.d*f.dm*k;
/* waits, then does: a move is {w wind, h hit, c rest, go(f) at contact, during(f,dt)} */
function moves(f,dt,list,idle){const h=V.h;f.t+=dt;if(f.st==='show'){if(f.t>1.4)f.st='idle';return}if(f.st==='stun'){f.stunT-=dt;f.vx=near(f.vx,0,700*dt);if(!f.fly)grav(f,dt);if(f.stunT<=0){f.st='idle';f.cd=.5}return}
  if(f.st==='wind'){const m=f.m;f.k=f.t/m.w;if(!m.lock||f.k<.6)f.face=sgn(h.x-f.x)||1;if(m.pre)m.pre(f,dt);else{f.vx=near(f.vx,0,900*dt);if(!f.fly)grav(f,dt)}if(f.t>=m.w){f.st='hit';f.t=0;f.k=0;f.seen=0;f.did=0;m.go&&m.go(f)}return}
  if(f.st==='hit'){const m=f.m;f.k=f.t/m.h;if(m.during)m.during(f,dt);else{f.vx=near(f.vx,0,900*dt);if(!f.fly)grav(f,dt)}if(f.t>=m.h&&!(m.till&&!m.till(f)&&f.t<4)){f.st='rec';f.t=0;m.end&&m.end(f)}return}
  if(f.st==='rec'){f.k=f.t/f.m.c;f.vx=near(f.vx,0,900*dt);if(!f.fly)grav(f,dt);if(f.t>=f.m.c){f.st='idle';f.cd=(f.m.cd??.35)*(f.phase>1?.7:1)*rnd(.8,1.2);f.mv=''}return}
  f.cd-=dt;if(f.cd<=0&&h.st!=='dead'){const l=list.filter(m=>(!m.ph||f.phase>=m.ph)&&(m.n!==f.last||list.length<2)&&(!m.ok||m.ok(f)));const m=pick(l.length?l:list);f.m=m;f.last=f.mv=m.n;f.blow=m.b;f.st='wind';f.t=0;f.k=0;V.marks.push({k:'warn',f,t:Math.min(.45,m.w)});m.set&&m.set(f);A.play('warn');return}idle(f,dt)}
const swing=(f,b,k=1,o={})=>{if(f.seen)return;if(touch(boxOf(f,b),V.h)){const r=hurtHero(bd(f,k),f,{push:300,...o});if(r)f.seen=1}};
const waves=(f,sp,k=.7,x=0)=>{for(const s of[-1,1])V.zones.push({k:'wave',x:f.x+s*(30+x),y:f.y,vx:s*sp,t:2.2,own:'f',kind:f.kind,D:bd(f,k),seen:new Set(),r:24});V.quake(12);dust(f.x,f.y,14);A.play('slam')};
const BRAIN={
/* a watchman with a drum that everybody must hear */
davul(f,dt){if(f.phase===1&&f.hp<f.max*.5){f.phase=2;GAME.bossSay(f,1);f.cd=.9;ringFx(f.x,f.y-60,'#ffd766',160);A.play('drum')}
  moves(f,dt,[
   {n:'vur',b:'over',w:.62,h:.16,c:.5,ok:f=>Math.abs(V.h.x-f.x)<150,go:f=>{V.quake(6);A.play('swingH')},during:(f,dt)=>{swing(f,[0,-120,128,122],1);grav(f,dt)}},
   {n:'savur',b:'slash',w:.5,h:.18,c:.35,cd:.15,ok:f=>Math.abs(V.h.x-f.x)<190,go:f=>{f.vx=f.face*240;A.play('swingH')},during:(f,dt)=>{swing(f,[-10,-100,140,86],.9);f.vx=near(f.vx,0,700*dt);grav(f,dt)}},
   {n:'davul',b:'cast',w:.8,h:.9,c:.5,go:f=>{f.dr=0},during:(f,dt)=>{f.dr-=dt;if(f.dr<=0){f.dr=f.phase>1?.24:.34;f.nn=(f.nn||0)+1;ringFx(f.x+f.face*14,f.y-46,'#ffd766',60);A.play('drum');V.quake(4);const n=f.phase>1?7:5,o=(f.nn%2)*.3;for(let i=0;i<n;i++){const a=-Math.PI*(i+.5+o*.5)/n;V.shots.push({own:'f',kind:f.kind,x:f.x,y:f.y-50,vx:Math.cos(a)*230,vy:Math.sin(a)*230,g:120,r:8,life:3,pic:'nota',dmg:bd(f,.6),t:0,a:0,spin:3})}}grav(f,dt)}},
   {n:'zipla',b:'stomp',w:.55,h:.5,c:.6,go:f=>{f.vx=clamp((V.h.x-f.x)*1.35,-420,420);f.vy=-640;f.ground=false;A.play('jump')},during:(f,dt)=>{grav(f,dt);f.vx=f.ground?0:f.vx},till:f=>f.ground,end:f=>{waves(f,f.phase>1?330:260);if(Math.abs(V.h.x-f.x)<70&&V.h.y>f.y-40)hurtHero(bd(f,1.1),f,{push:320})}},
   {n:'yamak',ph:2,b:'cast',w:.7,h:.3,c:.5,cd:.8,ok:()=>V.foes.length<3,go:f=>{for(const s of[-1,1]){const q=newFoe('kulhan',clamp(f.x+s*170,L.x0+40,L.x1-40),f.y,{called:1});q.awake=1;puff(q)}A.play('zurna')}}],
  (f,dt)=>{const d=V.h.x-f.x;f.face=sgn(d)||1;f.vx=near(f.vx,Math.abs(d)>90?sgn(d)*(f.phase>1?120:84):0,500*dt);grav(f,dt)})},
/* everything has its weight */
kantar(f,dt){if(f.phase===1&&f.hp<f.max*.6){f.phase=2;GAME.bossSay(f,1);f.cd=1}if(f.phase===2&&f.hp<f.max*.3){f.phase=3;GAME.bossSay(f,2);f.cd=1}const h=V.h;const want=f.st==='hit'&&f.mv==='kefe'?f.tw:clamp((h.x-f.x)/600,-.22,.22);f.tilt=near(f.tilt||0,want,(f.mv==='kefe'?5:.6)*dt);
  moves(f,dt,[
   {n:'para',w:.7,h:1.1,c:.5,go:f=>{f.dr=0},during:(f,dt)=>{f.dr-=dt;if(f.dr<=0){f.dr=f.phase>1?.09:.13;const x=f.x+rnd(-1,1)*300+(h.x-f.x)*.5;V.shots.push({own:'f',x,y:f.y-330,vx:0,vy:120,g:420,r:7,life:3,pic:'para',dmg:bd(f,.55),spin:9,t:0,a:0});A.play('coin')}}},
   {n:'kefe',w:.75,h:.5,c:.6,go:f=>{f.tw=(h.x>f.x?1:-1)*.72;A.play('swingH')},during:(f,dt)=>{const s=sgn(f.tw),px=f.x+s*Math.cos(f.tilt)*150;if(!f.did&&Math.abs(f.tilt)>.62){f.did=1;V.quake(14);A.play('slam');dust(px,f.y,16);if(Math.abs(h.x-px)<74&&h.y>f.y-70)hurtHero(bd(f,1.25),f,{push:340});for(const q of[-1,1])V.zones.push({k:'wave',x:px+q*30,y:f.y,vx:q*270,t:1.4,own:'f',kind:f.kind,D:bd(f,.7),seen:new Set(),r:22})}}},
   {n:'agirlik',w:.6,h:.8,c:.5,go:f=>{f.dr=0;f.nn=0},during:(f,dt)=>{f.dr-=dt;if(f.dr<=0&&f.nn<(f.phase>1?4:3)){f.dr=.22;f.nn++;shoot(f,{pic:'agirlik',sp:320,g:640,r:13,life:4,lob:1,boom:50,spin:3,sp2:.2},f.x+rnd(-20,20),f.y-120,{x:h.x+rnd(-60,60)+h.vx*.35,y:h.y,h:46},bd(f,.8));A.play('foeshot')}}},
   {n:'zipla',ph:2,w:.6,h:.6,c:.7,go:f=>{f.vx=clamp((h.x-f.x)*1.25,-380,380);f.vy=-680;f.ground=false},during:(f,dt)=>{f.vy+=GRAV*dt;shift(f,dt)},till:f=>f.ground,end:f=>{waves(f,300,.8,20);if(Math.abs(h.x-f.x)<84&&h.y>f.y-40)hurtHero(bd(f,1.2),f,{push:360})}},
   {n:'pazar',ph:3,w:.8,h:.3,c:.5,cd:.6,ok:()=>V.foes.length<3,go:f=>{const q=newFoe('kalkanci',clamp(f.x+(h.x>f.x?-160:160),L.x0+40,L.x1-40),f.y,{called:1});q.awake=1;puff(q);A.play('coin')}}],
  (f,dt)=>{f.vy=0;f.face=sgn(h.x-f.x)||1})},
/* it flies in loops, in and out of the paper waves */
evran(f,dt){if(f.phase===1&&f.hp<f.max*.55){f.phase=2;GAME.bossSay(f,1);f.cd=.8}const h=V.h,cx=(L.x0+L.x1)/2,fl=L.floor;f.jaw=near(f.jaw||0,f.st==='wind'||f.mv==='ates'&&f.st==='hit'?.6:.12,3*dt);
  const go=(x,y,sp,tn)=>{const a=Math.atan2(y-f.y,x-f.x);let d=a-(f.an??Math.PI);while(d>Math.PI)d-=TAU;while(d<-Math.PI)d+=TAU;f.an=(f.an??Math.PI)+clamp(d,-tn*dt,tn*dt);f.vx=Math.cos(f.an)*sp;f.vy=Math.sin(f.an)*sp;f.x+=f.vx*dt;f.y+=f.vy*dt};
  f.lp=(f.lp||0)+dt*(f.phase>1?1.15:.9);const loop=()=>go(cx+Math.cos(f.lp)*(L.x1-L.x0)*.38,fl-190+Math.sin(f.lp*2)*80,f.phase>1?300:240,4.4);
  moves(f,dt,[
   {n:'dalis',lock:1,w:.65,h:1.1,c:.5,pre:(f,dt)=>go(h.x+sgn(f.x-h.x)*160,fl-250,300,6),go:f=>{f.an=Math.atan2(h.y-20-f.y,h.x-f.x);A.play('roar')},during:(f,dt)=>{const a=f.an;f.x+=Math.cos(a)*640*dt;f.y+=Math.sin(a)*640*dt;f.vx=Math.cos(a)*640;f.vy=Math.sin(a)*640;if(f.y>fl-16&&!f.did){f.did=1;V.quake(12);dust(f.x,fl,16);A.play('slam');for(const s of[-1,1])V.zones.push({k:'wave',x:f.x,y:fl,vx:s*280,t:1.6,own:'f',kind:f.kind,D:bd(f,.7),seen:new Set(),r:22})}if(f.y>fl+130||f.x<L.x0-160||f.x>L.x1+160){f.an=-Math.PI/2+rnd(-.5,.5);f.y=Math.min(f.y,fl+129)}if(f.x<L.x0||f.x>L.x1)f.an=Math.PI-f.an}},
   {n:'ates',w:.7,h:1.3,c:.4,pre:(f,dt)=>go(cx+sgn(f.x-cx)*(L.x1-L.x0)*.36,fl-150,320,7),go:f=>{f.dr=0},during:(f,dt)=>{f.an=Math.atan2(h.y-24-f.y,h.x-f.x);f.x+=Math.cos(f.tm*3)*20*dt;f.y+=Math.sin(f.tm*3)*40*dt;f.dr-=dt;if(f.dr<=0){f.dr=.11;const a=f.an+rnd(-.22,.22);V.shots.push({own:'f',kind:f.kind,x:f.x+Math.cos(f.an)*40,y:f.y+Math.sin(f.an)*30,vx:Math.cos(a)*330,vy:Math.sin(a)*330,g:0,r:9,life:1.6,pic:'ates',dmg:bd(f,.5),st:'fire',t:0,a:0});A.play('tick')}}},
   {n:'pul',w:.6,h:.3,c:.4,pre:()=>loop(),go:f=>{A.play('foeshot');for(const s of f.seg){const a=Math.atan2(h.y-24-s.y,h.x-s.x);V.shots.push({own:'f',kind:f.kind,x:s.x,y:s.y,vx:Math.cos(a)*260,vy:Math.sin(a)*260,g:0,r:7,life:3,pic:'pul',dmg:bd(f,.55),spin:6,t:0,a:0})}},during:()=>loop()},
   {n:'cember',ph:2,w:.6,h:2.4,c:.4,pre:(f,dt)=>go(h.x+200,h.y-120,360,8),go:f=>{f.cx=h.x;f.cy=h.y-60;f.ca=Math.atan2(f.y-f.cy,f.x-f.cx)},during:(f,dt)=>{f.cx=near(f.cx,h.x,70*dt);f.ca+=dt*3.6;const r=lerp(200,96,smooth(f.k));go(f.cx+Math.cos(f.ca)*r,Math.min(fl-16,f.cy+Math.sin(f.ca)*r*.75),620,16)}}],()=>loop());
  if(f.st==='stun'||f.st==='show'){if(f.st==='stun'){f.y=near(f.y,fl-30,300*dt)}else loop()}if(f.st==='rec')loop();
  f.face=Math.cos(f.an??Math.PI)<0?-1:1;let px=f.x,py=f.y;for(const s of f.seg){const d=Math.hypot(px-s.x,py-s.y)||1,g=31;if(d>g){s.x=px+(s.x-px)/d*g;s.y=py+(s.y-py)/d*g}px=s.x;py=s.y}
  if(h.inv<=0&&f.st!=='stun'&&f.st!=='show'){for(const s of[{x:f.x,y:f.y},...f.seg])if(Math.hypot(s.x-h.x,s.y-h.y+24)<30){hurtHero(bd(f,.6),{x:s.x,y:s.y,h:0,kind:'evran'},{push:280});break}}},
/* the first figure ever cut */
perdeci(f,dt){const h=V.h,cx=(L.x0+L.x1)/2;if(f.phase===1&&f.hp<f.max*.66){f.phase=2;GAME.bossSay(f,1);f.cd=1;V.curtain=1}if(f.phase===2&&f.hp<f.max*.33){f.phase=3;GAME.bossSay(f,2);f.cd=1;V.dim=1;A.play('lamp')}if(V.dim)V.dimK=near(V.dimK||0,1,dt*.6);
  const rod=(x,own,t0)=>V.zones.push({k:'rod',x,y:L.floor,r:15,t:t0+.35,t0,own:'f',kind:f.kind,D:bd(f,.9),tk:99});
  moves(f,dt,[
   {n:'sopa',w:.55,h:.22,c:.4,ok:f=>Math.abs(h.x-f.x)<210,go:f=>{f.vx=f.face*200;A.play('swingH')},during:(f,dt)=>{swing(f,[-20,-130,170,130],1);f.vx=near(f.vx,0,600*dt);grav(f,dt)}},
   {n:'yagmur',w:.6,h:1.1,c:.5,go:f=>{f.dr=0;f.nn=0},during:(f,dt)=>{f.dr-=dt;const n=f.phase>1?9:6;if(f.dr<=0&&f.nn<n){f.dr=1/n;f.nn++;rod(f.nn%3===0?h.x+h.vx*.3:clamp(h.x+rnd(-230,230),L.x0+20,L.x1-20),0,.55)}grav(f,dt)}},
   {n:'kukla',ph:1,w:.7,h:.3,c:.5,cd:.8,ok:()=>V.foes.length<3,go:f=>{for(const s of[-1,1]){const q=newFoe(pick(f.phase>2?['kor','soytari']:['kukla','kulhan','soytari']),clamp(f.x+s*150,L.x0+40,L.x1-40),L.floor,{called:1});q.hp=q.max=Math.round(q.max*.5);q.awake=1;puff(q);V.marks.push({k:'string',f:q,t:9})}A.play('zurna')}},
   {n:'atla',w:.4,h:.2,c:.15,cd:.05,go:f=>{puff(f);const s=Math.random()<.5?-1:1;f.x=clamp(h.x+s*170,L.x0+50,L.x1-50);f.face=sgn(h.x-f.x);puff(f);A.play('puff')}},
   {n:'perde',ph:2,w:.8,h:1.7,c:.5,go:f=>{f.sw=h.x>cx?1:-1;f.px=f.sw>0?L.x1:L.x0;A.play('wind')},during:(f,dt)=>{f.px-=f.sw*430*dt;V.sweep={x:f.px,t:.1};if(!f.seen&&Math.abs(h.x-f.px)<18&&h.st!=='dodge'&&h.y>L.floor-150){hurtHero(bd(f,1.1),{x:f.px+f.sw*20,y:h.y,h:0},{all:1});f.seen=1}}},
   {n:'cerag',ph:3,w:.9,h:1.6,c:.6,go:f=>{f.dr=0;f.an=rnd(0,TAU)},during:(f,dt)=>{f.dr-=dt;if(f.dr<=0){f.dr=.13;f.an+=.42;for(const o of[0,Math.PI])V.shots.push({own:'f',kind:f.kind,x:f.x,y:f.y-92,vx:Math.cos(f.an+o)*210,vy:Math.sin(f.an+o)*210,g:0,r:9,life:3.4,pic:'ates',dmg:bd(f,.6),st:'fire',nowall:1,t:0,a:0});A.play('tick')}}}],
  (f,dt)=>{const d=h.x-f.x;f.face=sgn(d)||1;f.vx=near(f.vx,Math.abs(d)>150?sgn(d)*96:Math.abs(d)<80?-sgn(d)*60:0,300*dt);grav(f,dt)})}};
/* rods that come down from above: drawn first as a thin line, then the blow */
const _zs=zonesStep;zonesStep=function(dt){for(const z of V.zones)if(z.k==='rod'){z.a=(z.a||0)+dt;if(z.a>=z.t0&&!z.hit){z.hit=1;V.quake(5);A.play('thud');dust(z.x,z.y,6);const h=V.h;if(Math.abs(h.x-z.x)<z.r+h.w/2&&h.y>z.y-420)hurtHero(z.D,{x:z.x-1,y:z.y,h:0},{all:0})}}_zs(dt);if(V.sweep){V.sweep.t-=dt;if(V.sweep.t<=0)V.sweep=null}};
