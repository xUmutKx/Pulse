'use strict';
// the four lords of the realms
const bossDmg=v=>v*(1+(G.run?G.run.reg*.06:0));
function mkBoss(i){const B0=BOSSES[i],k=B0.k,heat=G.run.heat,hp=B0.hp*(1+heat*.16);const out=[];
 const base=(x,z,extra)=>({k,boss:true,d:{spd:1,dmg:14},x,z,y:0,yaw:PI/4,r:B0.r,hp,max:hp,st:newSt(),state:'spawn',t:1.4,cd:1.6,clip:null,ct:0,clipDur:1,kx:0,kz:0,flash:0,seed:rnd(9),run:0,ph:0,sc:1,alive:true,last:'',...extra});
 if(k==='alk'){const f=base(-2,-2,{A:mkActor('alk',null),summons:0});out.push(f)}
 else if(k==='serp'){for(const[n,m,x,z]of[[0,'abra',-4,1],[1,'yutpa',1,-4]]){const f=base(x,z,{A:mkActor(m,null),hp:hp/2,max:hp/2,twin:n,trail:[],pts:Array.from({length:SN},(_,j)=>[x,.6,z-j*.5]),lift:.7,cd:1.4+n*1.3,tx:x,tz:z});out.push(f)}}
 else if(k==='yelb'){const f=base(-2,-2,{A:mkActor('yelb',null),called:0});out.push(f)}
 else{const g=G.room.gatePos;const f=base(g.x,g.z,{A:mkActor('gate',null),yaw:g.a,open:0,adds:0,cd:2.2});f.fists=[-1,1].map(s=>{const a=mkActor('fist',null);return{s,a,x:g.x+cos(g.a)*s*3.4+sin(g.a)*1.4,z:g.z-sin(g.a)*s*3.4+cos(g.a)*1.4,y:2.2,hx:0,hz:0,mode:'idle',t:0}});for(const q of f.fists){q.hx=q.x;q.hz=q.z}
   G.room.obs.push({x:g.x,z:g.z,r:2.1,gate:true});out.push(f)}
 G.foes.push(...out);return out}

const later=(f,delay,fn)=>G.haz.push({shape:'none',t:0,wind:delay,from:f,keep:true,fire:()=>{if(f.alive)fn()}});
const hz=(f,o)=>addHaz({from:f,keep:true,col:[1,.25,.2],...o});
const volley=(f,x,z,n,off,speed,dmg,kind,col,life=2.4)=>{for(let i=0;i<n;i++)shoot({side:'f',from:f,x,z,a:off+i/n*TAU,speed,life,dmg,kind,col,r:.3})};
function choose(f,list){let k;do{k=pick(list)}while(list.length>1&&k===f.last);f.last=k;return k}

function updateBoss(f,dt){const p=G.p,s=f.st;f.flash=max(0,f.flash);
 if(f.state==='spawn')return;
 if(s.stun>0)return;const rage=f.hp<f.max*.5,fast=rage?.75:1;
 const dx=p.x-f.x,dz=p.z-f.z,dist=hyp(dx,dz),to=Math.atan2(dx,dz);f.cd-=dt;
 if(f.busy>0){f.busy-=dt;f.ct=min(1,f.ct+dt/f.clipDur);if(f.busy<=0){f.clip=null;f.ct=0}}
 ({alk:bossAlk,serp:bossSerp,yelb:bossYelb,gate:bossGate})[f.k](f,dt,dist,to,rage,fast,p)}
const act=(f,clip,dur,busy)=>{f.clip=clip;f.ct=0;f.clipDur=dur;f.busy=busy||dur};

function bossAlk(f,dt,dist,to,rage,fast,p){
 if(f.air){f.air.t+=dt;const u=clamp(f.air.t/f.air.d);f.x=lerp(f.air.from[0],f.air.to[0],u);f.z=lerp(f.air.from[1],f.air.to[1],u);f.y=sin(u*PI)*3.2;if(u>=1){f.air=null;f.y=0;shake(.35);Snd.play('slam');part({x:f.x,y:.05,z:f.z,life:1.4,s:2.2,spr:S.crack,col:[0,0,0],ground:true})}return}
 const th=f.hp/f.max;if(f.summons<1&&th<.66||f.summons<2&&th<.33){f.summons++;act(f,'raise',1,1.1);Snd.play('roar');for(let i=0;i<(rage?3:2);i++){const q=G.room.spot(.6,p,3.5);mkFoe('albiz',q[0],q[1],{delay:1})}f.cd=2;return}
 if(!(f.busy>0)){f.yaw+=angd(f.yaw,to)*min(1,dt*5);if(dist>2.4){walk(f,to,2.6*(rage?1.25:1),dt);f.run=1;f.ph+=dt*4}else f.run=0}else f.run=0;
 if(f.cd>0||f.busy>0||p.dead)return;const k=choose(f,dist<3.4?['swipe','swipe','lash','leap']:['lash','leap','leap','comb']);
 if(k==='swipe'){const w=.6*fast;f.yaw=to;act(f,'slashR',w*2);hz(f,{shape:'cone',x:f.x,z:f.z,a:to,r:3.6,arc:2.3,wind:w,dmg:bossDmg(16)});if(rage)later(f,w+.25,()=>{const a=Math.atan2(p.x-f.x,p.z-f.z);f.yaw=a;act(f,'slashL',.9);hz(f,{shape:'cone',x:f.x,z:f.z,a,r:3.6,arc:2.3,wind:.45,dmg:bossDmg(16)})});f.cd=1.9*fast}
 else if(k==='lash'){act(f,'nova',1.8,1.5);const n=rage?8:6,off=rnd(TAU);for(let i=0;i<n;i++)hz(f,{shape:'lane',x:f.x,z:f.z,a:off+i/n*TAU,len:11,w:.95,wind:1*fast,dmg:bossDmg(17),col:[1,.2,.1]});if(rage)later(f,.55,()=>{for(let i=0;i<n;i++)hz(f,{shape:'lane',x:f.x,z:f.z,a:off+(i+.5)/n*TAU,len:11,w:.95,wind:.85,dmg:bossDmg(17),col:[1,.5,.1]})});f.cd=2.8*fast}
 else if(k==='leap'){const w=.95*fast;act(f,'leap',w+.3);const h=hz(f,{shape:'disc',x:p.x,z:p.z,r:2.3,wind:w,dmg:bossDmg(22),track:4});later(f,w-.42,()=>{f.air={t:0,d:.42,from:[f.x,f.z],to:[h.x,h.z]}});f.cd=2*fast}
 else{act(f,'cast',1.4,1.2);for(let j=0;j<(rage?3:2);j++)later(f,.45+j*.35,()=>{const a=Math.atan2(p.x-f.x,p.z-f.z);Snd.play('fire');for(let i=-3;i<=3;i++)shoot({side:'f',from:f,x:f.x,z:f.z,a:a+i*.26+j*.1,speed:7.5,life:2,dmg:bossDmg(11),kind:'fire',col:[1,.3,.15],r:.3})});f.cd=2.4*fast}}

function bossSerp(f,dt,dist,to,rage,fast,p){const twin=G.foes.find(o=>o!==f&&o.k==='serp'&&o.alive);rage=rage||!twin;fast=rage?.75:1;
 // the head glides after a wandering point, the body remembers the road
 if(f.lunge){const u=f.lunge;u.t+=dt;f.x+=sin(u.a)*u.v*dt;f.z+=cos(u.a)*u.v*dt;f.yaw=u.a;const hit=G.room.clampIn(f,f.r);if(!u.hit&&hyp(p.x-f.x,p.z-f.z)<1.2)u.hit=hurtPlayer(bossDmg(19),f);if(u.t>u.d||hit)f.lunge=null;return}
 if(f.dive){const u=f.dive;u.t+=dt;if(u.t<.5)f.lift=.7-u.t*5;else if(u.t<u.d){f.lift=-2;f.hidden=true;f.x=u.h.x;f.z=u.h.z}else{if(f.hidden){f.hidden=false;shake(.3);Snd.play('slam');burst(f.x,.4,f.z,20,[.3,.9,.6],S.drop,8,.25)}f.lift+=dt*9;if(f.lift>=.7){f.lift=.7;f.dive=null}}return}
 if(!(f.busy>0)){if(hyp(f.tx-f.x,f.tz-f.z)<1||(f.wt=(f.wt||0)-dt)<=0){const a=Math.atan2(f.x-p.x,f.z-p.z)+(f.twin?1:-1)*rnd(.5,1.4),r=rnd(3.5,5.5),q={x:p.x+sin(a)*r,z:p.z+cos(a)*r};G.room.clampIn(q,1.4);f.tx=q.x;f.tz=q.z;f.wt=rnd(1.2,2.4)}
   const ta=Math.atan2(f.tx-f.x,f.tz-f.z);f.yaw+=angd(f.yaw,ta+sin(G.time*3+f.seed)*.7)*min(1,dt*4);const sp=3.4*(rage?1.35:1);f.x+=sin(f.yaw)*sp*dt;f.z+=cos(f.yaw)*sp*dt;G.room.clampIn(f,f.r)}
 else f.yaw+=angd(f.yaw,to)*min(1,dt*6);
 if(f.cd>0||f.busy>0||p.dead)return;const k=choose(f,['lunge','spit','dive','lunge','spit']);
 if(k==='lunge'){const w=.8*fast;f.busy=w;f.yaw=to;const h=hz(f,{shape:'lane',x:f.x,z:f.z,a:to,len:10,w:1.4,wind:w,quiet:true,fire:()=>{if(f.alive){f.lunge={a:h.a,v:17,t:0,d:.55,hit:false};Snd.play('swing')}}});f.cd=2.4*fast}
 else if(k==='spit'){f.busy=1;const n=rage?5:3;for(let i=0;i<n;i++){const x=p.x+(i?rnd(-3,3):0),z=p.z+(i?rnd(-3,3):0),w=.9+i*.16;part({lob:true,a:[f.x,1.2,f.z],b:[x,0,z],life:w,s:.35,spr:S.drop,col:[.6,1,.4]});hz(f,{shape:'disc',x,z,r:1.4,wind:w,dmg:bossDmg(14),col:[.6,1,.3],fire:h=>{G.haz.push({shape:'pool',side:'f',x:h.x,z:h.z,r:1.1,t:0,wind:0,linger:rage?4:2.5,tick:.3,keep:true,col:[.6,1,.3],dmg:6})}})}f.cd=2.6*fast}
 else{const h=hz(f,{shape:'disc',x:p.x,z:p.z,r:2,wind:1.6*fast,dmg:bossDmg(22),track:3.5,col:[.3,1,.7]});f.dive={t:0,d:1.6*fast,h};f.cd=3*fast}}

function bossYelb(f,dt,dist,to,rage,fast,p){
 if(f.charging){const u=f.charging;u.t+=dt;f.x+=sin(u.a)*11*dt;f.z+=cos(u.a)*11*dt;f.run=1;f.ph+=dt*9;const hit=G.room.clampIn(f,f.r);if(!u.hit&&hyp(p.x-f.x,p.z-f.z)<f.r+.6)u.hit=hurtPlayer(bossDmg(26),f);if(u.t>u.d||hit){f.charging=null;if(hit){shake(.5);Snd.play('slam');for(let i=0;i<5;i++){const x=p.x+rnd(-4,4),z=p.z+rnd(-4,4);hz(f,{shape:'disc',x,z,r:1.2,wind:.8+i*.1,dmg:bossDmg(15)})}f.busy=1.1}}return}
 if(!f.called&&f.hp<f.max*.5){f.called=1;act(f,'raise',1.4);Snd.play('roar');shake(.4);for(let i=0;i<3;i++){const q=G.room.spot(.7,p,4);mkFoe('wolf',q[0],q[1],{delay:1.1})}f.cd=2.4;return}
 if(!(f.busy>0)){f.yaw+=angd(f.yaw,to)*min(1,dt*3);if(dist>3.4){walk(f,to,1.7*(rage?1.3:1),dt);f.run=.7;f.ph+=dt*2.6}else f.run=0}else f.run=0;
 if(f.cd>0||f.busy>0||p.dead)return;const k=choose(f,dist<4.5?['stomp','breath','boulder','stomp']:['boulder','charge','breath','stomp']);
 if(k==='stomp'){const w=.95*fast;act(f,'over',w*2,w+.5);hz(f,{shape:'disc',x:f.x,z:f.z,r:3,wind:w,dmg:bossDmg(20),fire:()=>{shake(.5);Snd.play('slam');const ring=(delay)=>later(f,delay,()=>G.haz.push({shape:'ring',x:f.x,z:f.z,t:0,r0:2,r:13,speed:7.5,dmg:bossDmg(14),from:f,keep:true}));ring(.01);if(rage)ring(.6)}});f.cd=3*fast}
 else if(k==='boulder'){act(f,'raise',1.6,1.3);const n=rage?10:6;for(let i=0;i<n;i++){const x=p.x+(i?rnd(-5,5):0),z=p.z+(i?rnd(-5,5):0),w=1+i*.14;part({lob:true,a:[f.x,4,f.z],b:[x,0,z],life:w,s:.6,spr:S.splat,col:[.55,.45,.35]});hz(f,{shape:'disc',x,z,r:1.35,wind:w,dmg:bossDmg(17),fire:h=>{shake(.12);burst(h.x,.3,h.z,8,[.5,.42,.3],S.shard,6,.3)}})}f.cd=2.8*fast}
 else if(k==='breath'){const w=1*fast;f.yaw=to;act(f,'nova',w*2,w+1);const shots=rage?3:2;for(let i=0;i<shots;i++)hz(f,{shape:'cone',x:f.x,z:f.z,a:to+(i-(shots-1)/2)*.75,r:8,arc:.8,wind:w+i*.35,dmg:bossDmg(18),col:[.8,.4,1],fire:h=>{Snd.play('fire');for(let j=0;j<22;j++){const a=h.a+rnd(-.4,.4),v=rnd(8,16);part({x:f.x,y:2,z:f.z,vx:sin(a)*v,vz:cos(a)*v,vy:rnd(-2,0),life:.5,s:.5,spr:S.flame,col:[.8,.5,1],add:true})}}});f.cd=2.7*fast}
 else{const w=.85*fast;f.yaw=to;act(f,'dash',w+.4,w);const h=hz(f,{shape:'lane',x:f.x,z:f.z,a:to,len:13,w:2.6,wind:w,quiet:true,fire:()=>{if(f.alive)f.charging={a:h.a,t:0,d:1,hit:false}}});f.cd=2.6*fast}}

function bossGate(f,dt,dist,to,rage,fast,p){
 for(const q of f.fists){if(q.mode==='idle'){const x=q.hx+sin(G.time*.9+q.s)*.5,z=q.hz+cos(G.time*.7+q.s)*.5;q.x+=(x-q.x)*min(1,dt*3);q.z+=(z-q.z)*min(1,dt*3);q.y+=(2.3+sin(G.time*1.6+q.s)*.25-q.y)*min(1,dt*3)}
  else if(q.mode==='slam'){q.t+=dt;const h=q.h;if(q.t<q.w-.16){q.x+=(h.x-q.x)*min(1,dt*7);q.z+=(h.z-q.z)*min(1,dt*7);q.y+=(3.6-q.y)*min(1,dt*5)}else if(q.t<q.w){q.x=h.x;q.z=h.z;q.y=max(.3,q.y-dt*24)}else if(q.t<q.w+.7){q.y=.3}else q.mode='idle'}
  else if(q.mode==='sweep'){q.t+=dt;const h=q.h;if(q.t<q.w){q.x+=(h.x-q.x)*min(1,dt*6);q.z+=(h.z-q.z)*min(1,dt*6);q.y+=(.8-q.y)*min(1,dt*6)}else{const u=(q.t-q.w)/.45;q.x=h.x+sin(h.a)*h.len*u;q.z=h.z+cos(h.a)*h.len*u;q.y=.6;if(u>=1)q.mode='idle'}}}
 if(!f.adds&&rage){f.adds=1;Snd.play('roar');shake(.5);for(const k of['nailer','guard','albiz']){const q=G.room.spot(.7,p,4);mkFoe(k,q[0],q[1],{delay:1.2})}}
 if(f.cd>0||p.dead)return;const k=choose(f,['slam','slam','sweep','eyes','spit']);const mx=f.x+sin(f.yaw)*2.3,mz=f.z+cos(f.yaw)*2.3;
 if(k==='slam'){const slam=(q,delay)=>later(f,delay,()=>{const w=1*fast;const h=hz(f,{shape:'disc',x:p.x,z:p.z,r:2.3,wind:w,track:3.2,dmg:bossDmg(24),col:[1,.5,.15],fire:h2=>{shake(.55);Snd.play('slam');part({x:h2.x,y:.05,z:h2.z,life:1.6,s:2.3,spr:S.crack,col:[0,0,0],ground:true});if(rage)G.haz.push({shape:'ring',x:h2.x,z:h2.z,t:0,r0:2,r:7,speed:7,dmg:bossDmg(12),from:f,keep:true})}});q.mode='slam';q.t=0;q.w=w;q.h=h});const a=f.fists[Math.random()<.5?0:1],b=f.fists.find(o=>o!==a);slam(a,.01);slam(b,.7);if(rage)slam(a,1.9);f.cd=(rage?3.6:3.2)*fast+.6}
 else if(k==='sweep'){const q=pick(f.fists),base=f.yaw,side=q.s,x=f.x+sin(base)*3.6+cos(base)*side*7,z=f.z+cos(base)*3.6-sin(base)*side*7,a=Math.atan2(-cos(base)*side,sin(base)*side),w=1*fast;const h=hz(f,{shape:'lane',x,z,a,len:14,w:2.8,wind:w,dmg:bossDmg(22),noFx:true,col:[1,.5,.15]});q.mode='sweep';q.t=0;q.w=w;q.h=h;f.cd=2.6*fast}
 else if(k==='eyes'){const n=rage?3:2;for(let j=0;j<n;j++)later(f,j*.65+.01,()=>{for(const s of[-1,1]){const x=f.x+cos(f.yaw)*s*.95+sin(f.yaw)*.7,z=f.z-sin(f.yaw)*s*.95+cos(f.yaw)*.7,a=Math.atan2(p.x-x,p.z-z);hz(f,{shape:'lane',x,z,a:a+s*(j&1?.16:0),len:17,w:.75,wind:.9*fast,dmg:bossDmg(17),col:[1,.6,.15],fire:()=>Snd.play('zap')})}});f.cd=2.8*fast}
 else{for(let j=0;j<(rage?4:3);j++)later(f,.5+j*.42,()=>{Snd.play('cast');volley(f,mx,mz,rage?18:14,j*.19,5.4,bossDmg(10),'nail',[1,.6,.25],3)});hz(f,{shape:'disc',x:mx,z:mz,r:1.4,wind:.5,quiet:true,dmg:0});f.cd=3.2*fast}}

function poseBoss(f,dt){const A=f.A.a,T=G.time+f.seed;const flash=f.flash>0?[1,1,1,.6]:f.st.stun>0?[.9,.8,.3,.3]:f.st.burn>0?[1,.45,.1,.2]:null;let tint=flash;if(!f.alive)tint=[.05,0,.08,clamp(1-f.t/1.6)*.9];
 for(const it of f.A.it)it.tint=tint;const sink=!f.alive?-max(0,1.6-f.t)*1.4:f.state==='spawn'?-3*clamp(f.t/1.2):0;
 if(f.k==='serp'){const head=[f.x,f.lift+sink+sin(T*2.6)*.14,f.z],tr=f.trail;if(!tr.length||hyp(tr[0][0]-head[0],tr[0][2]-head[2])>.1||abs(tr[0][1]-head[1])>.1){tr.unshift(head.slice());if(tr.length>110)tr.pop()}
  let acc=0,j=1,prev=head;f.pts[0]=head;for(let i=1;i<SN;i++){const want=i*.48;let n;while(j<tr.length){const q=hyp(tr[j][0]-prev[0],tr[j][2]-prev[2]);if(acc+q>=want)break;acc+=q;prev=tr[j];j++}n=tr[j]||[prev[0]-sin(f.yaw)*2,.3,prev[2]-cos(f.yaw)*2];const q=hyp(n[0]-prev[0],n[2]-prev[2])||1,k=clamp((want-acc)/q),y=lerp(prev[1],n[1],k);f.pts[i]=[lerp(prev[0],n[0],k),f.dive?y-i*.02:lerp(y,.28+sin(T*4-i*.7)*.14+sink,clamp(i/5)),lerp(prev[2],n[2],k)]}
  poseSerpent(f.A.a,f.pts,f.lunge||f.busy>0?.75:.18+abs(sin(T*1.4))*.1,1);return}
 if(f.k==='gate'){const a=f.A.a;a.a.fill(0);a.o.fill(0);const talk=f.busy>0||f.cd>2.2;a.set(3,talk?.25+sin(T*8)*.08:.06,0,0);a.set(4,sin(T*1.1)*.03,0,0);a.o[5*3+2]=sin(T*3)*.03;
  if(!f.alive){const u=smooth(clamp(1-f.t/2.4));a.set(1,0,-u*1.5,0);a.set(2,0,u*1.5,0)}
  a.solve(f.x,f.state==='spawn'?-6*clamp(f.t/1.4):0,f.z,f.yaw,1);for(const q of f.fists){const b=q.a.a;b.a.fill(0);b.o.fill(0);const curl=q.mode==='idle'?.35+sin(T*2+q.s)*.15:q.mode==='sweep'?1.2:.05;for(let i=0;i<4;i++){b.set(2+i*2,curl,0,0);b.set(3+i*2,curl*1.2,0,0)}b.set(10,0,0,curl*.6);b.solve(q.x,q.y+sink,q.z,q.mode==='sweep'?q.h.a:f.yaw,q.s<0?1.15:1.15,q.mode==='idle'?-.25:0,q.s*.0);for(const it of q.a.it)it.tint=tint}return}
 poseHuman(A,{t:G.time,run:f.run,phase:f.ph,clip:f.clip,ct:f.ct,seed:f.seed,vf:f.run*3},dt);A.solve(f.x,(f.y||0)+sink,f.z,f.yaw+(A.spin||0),f.sc,A.lean||0,0)}
