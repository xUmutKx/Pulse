'use strict';
// touch, keys and pads; the loop; what is drawn each frame
let quality=1,slow=0,lastT=0,padPrev=[],stickId=null,stickC=[0,0],keys={};
function stickOff(){stickId=null;const s=$('stick');if(s)s.hidden=true;In.mx=In.mz=0}
function fit(){Cam.zoom=1;G.frameDue=true;if(cv)Glx.size(quality)}

function bindInput(){const pad=$('zone'),stick=$('stick'),knob=$('knob');
 pad.addEventListener('pointerdown',e=>{Snd.wake();In.pad=false;if(stickId!==null)return;stickId=e.pointerId;stickC=[e.clientX,e.clientY];stick.hidden=false;stick.style.left=e.clientX+'px';stick.style.top=e.clientY+'px';knob.style.transform='';try{pad.setPointerCapture(e.pointerId)}catch(_){}});
 pad.addEventListener('pointermove',e=>{if(e.pointerId!==stickId)return;let dx=e.clientX-stickC[0],dy=e.clientY-stickC[1];const d=hyp(dx,dy),R=52;if(d>R){// the stick follows a far thumb
   stickC[0]+=dx*(d-R)/d;stickC[1]+=dy*(d-R)/d;dx*=R/d;dy*=R/d;stick.style.left=stickC[0]+'px';stick.style.top=stickC[1]+'px'}knob.style.transform=`translate(${dx}px,${dy}px)`;const m=clamp((hyp(dx,dy)-7)/34);if(m>0){const w=toWorld(dx,dy),l=hyp(w[0],w[1]);In.mx=w[0]/l*m;In.mz=w[1]/l*m}else In.mx=In.mz=0});
 for(const ev of['pointerup','pointercancel','lostpointercapture'])pad.addEventListener(ev,e=>{if(e.pointerId===stickId)stickOff()});
 for(const[id,k]of[['bAtk','atk'],['bSpec','spec'],['bCast','cast'],['bDash','dash'],['bNara','nara'],['bUse','use']]){const b=$(id);let pid=null,o=[0,0];
  b.addEventListener('pointerdown',e=>{e.preventDefault();Snd.wake();In.pad=false;pid=e.pointerId;o=[e.clientX,e.clientY];try{b.setPointerCapture(pid)}catch(_){}b.classList.add('down');if(k==='atk'){In.atk=true;In.atkP=true}else In[k]=true});
  b.addEventListener('pointermove',e=>{if(e.pointerId!==pid||k==='dash'||k==='use')return;const dx=e.clientX-o[0],dy=e.clientY-o[1];if(hyp(dx,dy)>24){const w=toWorld(dx,dy);In.aim=Math.atan2(w[0],w[1])}});
  for(const ev of['pointerup','pointercancel'])b.addEventListener(ev,e=>{if(e.pointerId!==pid)return;pid=null;b.classList.remove('down');if(k==='atk')In.atk=false;In.aim=null})}
 $('bPause').addEventListener('click',()=>{Snd.wake();UI.pause()});
 $('talk').addEventListener('pointerdown',e=>{e.stopPropagation();Snd.wake();UI.next()});
 $('card').addEventListener('click',e=>{const b=e.target.closest('[data-a]');if(!b||b.disabled||!UI.modal)return;Snd.wake();Snd.play('ui');UI.modal.on(b.dataset.a,b)});
 document.addEventListener('contextmenu',e=>e.preventDefault());
 const move=()=>{const x=(keys.d||keys.arrowright?1:0)-(keys.a||keys.arrowleft?1:0),y=(keys.s||keys.arrowdown?1:0)-(keys.w||keys.arrowup?1:0);if(x||y){const w=toWorld(x,y),l=hyp(w[0],w[1]);In.mx=w[0]/l;In.mz=w[1]/l}else In.mx=In.mz=0};
 addEventListener('keydown',e=>{const k=e.key.toLowerCase();if(k==='escape'){e.preventDefault();UI.back();return}Snd.wake();if(UI.talk){if(k==='enter'||k===' '||k==='j')UI.next();return}if(UI.modal)return;if(e.repeat)return;keys[k]=1;move();if(k==='j'){In.atk=true;In.atkP=true}if(k==='k')In.spec=true;if(k==='l')In.cast=true;if(k===' ')In.dash=true;if(k==='u')In.nara=true;if(k==='e'||k==='enter')In.use=true});
 addEventListener('keyup',e=>{const k=e.key.toLowerCase();delete keys[k];move();if(k==='j')In.atk=false});
 addEventListener('popstate',()=>{history.pushState(1,'');UI.back()});history.pushState(1,'');
 addEventListener('resize',fit);document.addEventListener('visibilitychange',()=>{if(document.hidden){keys={};UI.releaseAll();saveRun();if(G.mode==='room'&&!UI.modal&&!UI.talk)UI.pause()}else{G.frameDue=true;lastT=0}})}

function pollPad(){const g=navigator.getGamepads&&[...navigator.getGamepads()].find(q=>q);if(!g)return;const now=g.buttons.map(b=>b.pressed),hit=i=>now[i]&&!padPrev[i],ax=g.axes[0]||0,ay=g.axes[1]||0,any=now.some(q=>q)||hyp(ax,ay)>.3;
 if(any){In.pad=true;Snd.wake()}
 if(UI.talk){if(hit(0)||hit(2))UI.next()}
 else if(UI.modal){const list=[...$('card').querySelectorAll('button:not(:disabled),summary')];let i=list.indexOf(document.activeElement);const up=hit(12)||hit(14)||(ay<-.6&&!padPrev.u)||(ax<-.6&&!padPrev.l),dn=hit(13)||hit(15)||(ay>.6&&!padPrev.d)||(ax>.6&&!padPrev.r);if(up||dn){i=i<0?0:(i+(dn?1:-1)+list.length)%list.length;list[i]&&list[i].focus()}if(hit(0)&&document.activeElement&&list.includes(document.activeElement))document.activeElement.click();if(hit(1)||hit(9))UI.back()}
 else{if(hyp(ax,ay)>.2){const w=toWorld(ax,ay);const m=min(1,hyp(ax,ay)),l=hyp(w[0],w[1]);In.mx=w[0]/l*m;In.mz=w[1]/l*m;padPrev.moving=1}else if(padPrev.moving){In.mx=In.mz=0}
  if(hit(2)){In.atkP=true}if(hit(2)||padPrev[2]&&!now[2])In.atk=!!now[2];if(hit(3))In.spec=true;if(hit(1))In.cast=true;if(hit(0)){In.dash=true;In.use=!!G.use}if(hit(5)||hit(7))In.nara=true;if(hit(9))UI.pause();
  const rx=g.axes[2]||0,ry=g.axes[3]||0;if(hyp(rx,ry)>.5){const w=toWorld(rx,ry);In.aim=Math.atan2(w[0],w[1]);padPrev.aiming=1}else if(padPrev.aiming){In.aim=null;padPrev.aiming=0}}
 const moving=padPrev.moving&&hyp(ax,ay)>.2,aiming=padPrev.aiming;padPrev=now;padPrev.moving=moving;padPrev.aiming=aiming;padPrev.u=ay<-.6;padPrev.d=ay>.6;padPrev.l=ax<-.6;padPrev.r=ax>.6}

// ---------------- one step of the world
function step(dt){G.time+=dt;const p=G.p,talking=!!UI.talk;
 if(!talking&&p&&G.mode!=='boot'){
  // the use button, or a blow that means "use" when nothing is left to fight
  G.use=null;if(!G.busy&&!p.dead){let bd=1e9;for(const s of G.spots){if(s.used&&s.used())continue;const d=hyp(p.x-s.x,p.z-s.z);if(d<s.r&&d<bd){bd=d;G.use=s}}}
  if(G.use){const s=G.use;if(s.auto){s.fn();G.use=null}else if(In.use||In.atkP&&(G.mode!=='room'||G.cleared)){In.atkP=In.atk=false;In.use=false;s.fn();G.use=null}}
  if(!UI.modal&&!UI.talk){updatePlayer(dt);for(let i=G.foes.length-1;i>=0;i--){const f=G.foes[i];if(!f)continue;updateFoe(f,dt)}updateHaz(dt);updateShots(dt);updateOrbs(dt);updatePet(dt);
   if(G.mode==='room'&&G.run)updateRoom(dt);else if(G.mode==='dawn')updateDawn()}}
 else if(p&&G.mode!=='boot'){const A=p.A.a;poseHuman(A,{t:G.time,run:0,phase:0,style:WEAPONS[p.w].style,seed:1},dt);A.solve(p.x,0,p.z,p.yaw,1);for(const it of p.A.it)it.tint=null}
 In.atkP=In.spec=In.cast=In.dash=In.nara=In.use=false;
 if(G.mode==='room')for(const f of G.foes)f.boss?poseBoss(f,talking?0:dt):f.state!==undefined&&poseFoe(f,talking?0:dt);
 for(const n of G.npcs){const A=n.A.a;if(n.A.kind==='man')poseHuman(A,{t:G.time+n.seed,run:0,phase:0,seed:n.seed},dt);else if(n.A.kind==='quad')poseQuad(A,{t:G.time+n.seed,run:0,phase:0,seed:n.seed},dt);else{A.a.fill(0);A.o.fill(0)}A.solve(n.x,0,n.z,n.yaw,n.model==='erlik'||n.model==='tepe'?.92:1)}
 // things that drift
 const R=G.room;if(R)for(const e of R.emit){if(Math.random()>dt*(e.k==='drip'?5:e.k==='flame'?16:4))continue;
   if(e.k==='flame'||e.k==='candle')part({x:e.x+rnd(-.12,.12),y:e.y,z:e.z+rnd(-.12,.12),vy:rnd(.7,1.4),life:.5,s:e.k==='candle'?.09:.24,spr:S.flame,col:[1,.62,.18]});
   else if(e.k==='spark')part({x:e.x,y:e.y,z:e.z,vx:rnd(-.6,.6),vz:rnd(-.6,.6),vy:rnd(1,3),g:4,life:.8,s:.07,spr:S.ember,col:[1,.7,.25],add:true});
   else if(e.k==='drip')part({x:e.x+rnd(-.4,.4),y:e.y+.7,z:e.z+rnd(-.4,.4),vy:-1,g:6,life:.35,s:.09,spr:S.drop,col:[.6,1,.9]});
   else if(e.k==='steam')part({x:e.x+rnd(-.3,.3),y:e.y,z:e.z+rnd(-.3,.3),vy:.7,life:1.4,s:.22,s1:.5,spr:S.smoke,col:[.8,1,.7],al:.45});
   else part({x:e.x,y:e.y,z:e.z,life:.6,s:.5,spr:S.glow,col:[1,.6,.3],al:.35,add:true})}
 for(let i=G.parts.length-1;i>=0;i--){const q=G.parts[i];q.t+=dt;if(q.t>=q.life){G.parts.splice(i,1);continue}q.x+=q.vx*dt;q.y+=q.vy*dt;q.z+=q.vz*dt;q.vy-=q.g*dt;q.rot+=q.vr*dt;if(q.y<.05&&q.g>0){q.y=.05;q.vy*=-.3;q.vx*=.7;q.vz*=.7}}
 for(let i=G.bolts.length-1;i>=0;i--){const b=G.bolts[i];b.t+=dt;if(b.t>.22)G.bolts.splice(i,1)}
 G.red=max(0,G.red-dt*2.5);Cam.shake=max(0,Cam.shake-dt*1.4)}

// ---------------- drawing
function fxSolid(a,b,c,d,col,al){const e=Fx.cell(S.plus),u=(e[0]+e[2])/2,v=(e[1]+e[3])/2;Fx.raw(a,b,c,d,u,v,u+.0001,v+.0001,col,al)}
function fxBar(x,y,z,w,f,col){const r=Cam.r,u=Cam.u,at=(k,h)=>[x+r[0]*k+u[0]*h,y+r[1]*k+u[1]*h,z+r[2]*k+u[2]*h];const q=(l,rr,h,c,a)=>fxSolid(at(l,-h),at(rr,-h),at(rr,h),at(l,h),c,a);q(-w-.04,w+.04,.085,[0,0,0],.75);if(f>0)q(-w,-w+2*w*f,.05,col,1)}
function drawHaz(){for(const h of G.haz){if(h.shape==='none'||h.delay>0)continue;const col=h.col&&h.side==='f'?h.col:h.side==='p'||h.side==='heal'?h.col:h.side==='c'?[1,.4,.8]:[1,.13,.2],k=h.wind?clamp(h.t/h.wind):1,al=h.side==='f'?.34+.5*k+(k>.82?.25*((G.time*18&1)):0):.4;
 if(h.shape==='disc'){Fx.gnd(S.disc,h.x,h.z,h.r*1.1*(.35+.65*k),col,al*.8);Fx.gnd(S.ring,h.x,h.z,h.r*1.18,col,min(1,al+.15))}
 else if(h.shape==='cone'){const n=max(1,Math.ceil(h.arc/1.04-.1)),s=h.r/1.9;for(let i=0;i<n;i++){const a=h.a+(n===1?0:(i/(n-1)-.5)*(h.arc-1.04));Fx.gnd(S.cone,h.x+sin(a)*s*.97,h.z+cos(a)*s*.97,s,col,al,false,a+PI,0,.05+i*.002)}}
 else if(h.shape==='lane')Fx.gnd(S.lane,h.x+sin(h.a)*h.len/2,h.z+cos(h.a)*h.len/2,h.len/2,col,al*(h.quiet?.75:1),false,h.a-PI/2,h.w*.56,.05);
 else if(h.shape==='ring')Fx.gnd(S.ring,h.x,h.z,h.rr*1.18,col,.95);
 else if(h.shape==='pool'){const f=clamp((h.linger-h.t)*2);Fx.gnd(S.blot,h.x,h.z,h.r*1.25,col,.45*f,false,h.x*3);Fx.gnd(S.ring,h.x,h.z,h.r*1.1,col,.5*f,true,G.time)}}}
function drawParts(){const r=Cam.r;for(const p of G.parts){const k=p.t/p.life,al=p.al*(p.hold?1-k*k*k*k:1-k*k),s=p.s1?lerp(p.s,p.s1,k):p.s;
 if(p.arc){const g=(p.grow||0)*k;Fx.arc(p.x,p.y,p.z,p.r0+g,p.r1+g,p.a0,lerp(p.a0,p.a1,min(1,.45+k*1.6)),p.col,al,p.add,p.row)}
 else if(p.line)Fx.line(p.spr,p.a,p.b,p.w*(1-k*.6),p.col,al,p.add);
 else if(p.num){const h=p.s*(k<.15?1.5-k*3.3:1),n=p.num.length;for(let i=0;i<n;i++){const o=(i-(n-1)/2)*h*1.05;Fx.spr(S.num+ +p.num[i],p.x+r[0]*o,p.y+r[1]*o,p.z+r[2]*o,h,p.col,p.al*(k>.7?(1-k)/.3:1))}}
 else if(p.lob)Fx.spr(p.spr,lerp(p.a[0],p.b[0],k),lerp(p.a[1],p.b[1],k)+sin(k*PI)*3,lerp(p.a[2],p.b[2],k),p.s,p.col,1,false,k*9);
 else if(p.ground)Fx.gnd(p.spr,p.x,p.z,s*(p.s1?1:1),p.col,al,p.add,p.rot,0,p.spr===S.splat||p.spr===S.crack?.022:.06);
 else Fx.spr(p.spr,p.x,p.y,p.z,s,p.col,al,p.add,p.rot)}}
function drawBolts(){for(const b of G.bolts){const a=b.a||[b.x+sin(b.seed)*1.2,b.y0,b.z+cos(b.seed)*1.2],e=b.b||[b.x,0,b.z],al=1-b.t/.22;let prev=a;for(let i=1;i<=5;i++){const k=i/5,j=i<5?.45:0,q=[lerp(a[0],e[0],k)+sin(b.seed*7+i*13+flr(b.t*30))*j,lerp(a[1],e[1],k),lerp(a[2],e[2],k)+cos(b.seed*5+i*7+flr(b.t*30))*j];Fx.line(S.bolt,prev,q,b.b?.2:.34,[.75,.92,1],al,true);prev=q}}}
function drawShots(){for(const s of G.shots){const a=s.yaw!==undefined&&!s.vx?s.yaw:Math.atan2(s.vx,s.vz),r=a-PI/2,y=s.y;
 if(s.kind==='arrow'){Fx.gnd(S.streak,s.x-sin(a)*.5,s.z-cos(a)*.5,.6,s.col,.7,true,r,.1,y);Fx.gnd(S.arrow,s.x,s.z,s.big?.75:.52,s.col,1,false,r,s.big?.5:.34,y)}
 else if(s.kind==='spear'){Fx.gnd(S.arrow,s.x,s.z,1.05,[1,.92,.85],1,false,r+(s.back?0:0),.4,y);Fx.gnd(S.streak,s.x-sin(a),s.z-cos(a),1.1,s.col,.6,true,r,.25,y)}
 else if(s.kind==='soul'){Fx.spr(S.glow,s.x,y,s.z,s.r*2.6,s.col,.8,true);Fx.spr(S.disc,s.x,y,s.z,s.r,[1,1,1],1,false,G.time*6)}
 else if(s.kind==='fire'){Fx.spr(S.glow,s.x,y,s.z,s.r*2.2,s.col,.6,true);Fx.spr(S.flame,s.x,y,s.z,s.r*1.3,s.col,1,false,sin(G.time*20)*.2)}
 else if(s.kind==='nail'){Fx.spr(S.glow,s.x,y,s.z,.5,s.col,.5,true);Fx.gnd(S.nail,s.x,s.z,.42,s.col,1,false,r,.3,y)}
 else if(s.kind==='wave')Fx.gnd(S.wave,s.x,s.z,.8,s.col,.9,true,r,.8,y)}}
function drawThings(){const R=G.room,p=G.p,T=G.time;
 if(p&&G.mode==='room'&&!p.dead){const c=SL.atk?GODS[SL.atk.god].c:[1,.75,.4];Fx.gnd(S.ring,p.x,p.z,.62,c,.45);Fx.gnd(S.streak,p.x+sin(p.yaw)*.75,p.z+cos(p.yaw)*.75,.28,c,.75,false,p.yaw-PI/2,.16)
  if(p.shield>0)Fx.spr(S.ring,p.x,1,p.z,.95,[1,.9,.55],.55,true);
  for(let i=0;i<p.casts;i++){const a=T*2+i/maxCast()*TAU;Fx.spr(S.glow,p.x+sin(a)*.62,.75,p.z+cos(a)*.62,.14,SL.cast?GODS[SL.cast.god].c:[.6,1,.95],.9,true)}
  if(p.act&&p.act.type==='atk'&&p.act.c.kind==='shot'&&p.act.charge>0){const l=2+p.act.charge*3;Fx.gnd(S.lane,p.x+sin(p.yaw)*l/2,p.z+cos(p.yaw)*l/2,l/2,[1,.9,.6],.25+p.act.charge*.4,false,p.yaw-PI/2,.14)}}
 for(const f of G.foes){if(!f.alive||f.state==='spawn'||f.hidden||f.boss)continue;if(f.hp<f.max||f.elite)fxBar(f.x,(f.k==='hawk'?2.4:f.k==='leech'?.9:f.k==='beetle'?1:2.15)*f.sc,f.z,f.elite?.6:.42,clamp(f.hp/f.max),f.st.charm>0?[1,.4,.8]:f.elite?[1,.75,.2]:[.95,.16,.22]);if(f.st.mark>0)Fx.spr(S.drop,f.x,2.5*f.sc,f.z,.16,[1,.4,.75],1,false,PI);if(f.aff)f.aff.forEach((k,i)=>Fx.spr(S.star,f.x+Cam.r[0]*(i-(f.aff.length-1)/2)*.36,2.55*f.sc,f.z+Cam.r[2]*(i-(f.aff.length-1)/2)*.36,.17,AFFIX[k].c,1,false,T*2));if(f.st.weak>0)Fx.spr(S.wave,f.x,2.35*f.sc,f.z,.2,[.8,.6,1],.8,false,-PI/2)}
 for(const o of G.orbs){const y=.55+sin(T*5+o.x)*.12;if(o.k==='akce')Fx.spr(S.coin,o.x,y,o.z,.2,[1,.82,.3]);else{Fx.spr(S.glow,o.x,y,o.z,.5,[.5,1,.6],.8,true);Fx.spr(S.plus,o.x,y,o.z,.2,[.8,1,.8])}}
 for(const s of G.spots){if(s.rune){Fx.gnd(S.rune,s.x,s.z,1.8,[.7,.5,1],.9,true,-T*.6);Fx.spr(S.glow,s.x,1.2,s.z,1.6,[.5,.3,.9],.6,true);Fx.spr(ICELL.chaos,s.x,1.3+sin(T*2)*.15,s.z,.8,[1,1,1])}if(!s.orb)continue;const y=1.25+sin(T*2.4)*.14,c=rewardCol(G.run.cur.reward);Fx.gnd(S.rune,s.x,s.z,1.1,c,.8,true,T);Fx.spr(S.glow,s.x,y,s.z,1.3,c,.55,true);Fx.spr(ICELL[s.icon]||S.star,s.x,y,s.z,.6,[1,1,1])}
 if(G.mode==='home'){for(const s of G.spots){if(s.npc){if(!G.visit[s.npc]){const list=TALK[s.npc],c_=list[SV.talk[s.npc]||0];if(c_&&c_.w<=SV.wins&&c_.r<=SV.runs)Fx.spr(ICELL.talk,s.x,2.75+sin(T*3+s.x)*.08,s.z,.3,[1,1,1])}}else if(ICELL[s.icon]!==undefined&&!s.door)Fx.spr(ICELL[s.icon],s.x,2.5+sin(T*2+s.z)*.07,s.z,.3,[1,1,1],.95)}}
 if(R)for(const s of R.slots){if(!s.d)continue;const x=s.x-s.n[0]*.55,z=s.z-s.n[1]*.55,d=s.d.d,c=rewardCol(d),open=G.cleared,y=2.35+(open?sin(T*3+x)*.1:0);
  if(ICELL[d]!==undefined){Fx.spr(S.disc,x,y,z,.52,[.05,0,.08],.85);Fx.spr(ICELL[d],x,y,z,.48,[1,1,1],open?1:.6)}
  if(open){Fx.gnd(S.disc,x-s.n[0]*.35,z-s.n[1]*.35,1.05,c,.35+.15*sin(T*4),true);Fx.spr(S.glow,x,y,z,1,c,.35,true)}}}
const rewardCol=d=>GODS[d]?GODS[d].c:{hammer:[1,.7,.4],chaos:[.75,.55,1],skull:[1,.35,.3],crown:[1,.8,.25],coin:[1,.85,.3],night:[.65,.75,1],nail:[.8,.85,.95],key:[.55,1,.8],bead:[1,.6,.85],bowl:[1,.6,.45],up:[.6,1,.55],shop:[1,.9,.6],spring:[.5,1,.95],talk:[1,.95,.85],door:[1,.95,.85]}[d]||[1,1,1];

function render(){const R=G.room;if(!R)return;const p=G.p;Glx.size(quality);Glx.pal=PAL[R.reg];Glx.t=G.time;
 const port=Glx.w<Glx.h,boss=G.boss&&G.mode==='room';Cam.zoom=lerp(Cam.zoom||1,boss?(port?1.28:1.16):G.mode==='home'?(port?1.12:1.05):1,.04);
 // the eye follows her and leans toward what is near
 let tx=p.x,tz=p.z;if(boss){const f=G.foes.find(o=>o.boss&&o.alive&&!o.hidden);if(f){tx=lerp(p.x,f.x,f.k==='gate'?.42:.3);tz=lerp(p.z,f.z,f.k==='gate'?.42:.3)}}
 const lx=R.hx*.52,lz=R.hz*.52;tx=clamp(tx,-lx,lx)-.45;tz=clamp(tz,-lz,lz)-.45;if(UI.title_){tx=-1+sin(G.time*.15)*1.5;tz=-2.4}
 if(UI.talk&&G.mode!=='room'&&UI.talk.focus){const n=G.npcs.find(o=>o.model===UI.talk.focus);if(n){tx=(n.x+p.x)/2;tz=(n.z+p.z)/2}}
 if(UI.modal&&UI.modal.look)[tx,tz]=UI.modal.look;
 Cam.tx+=(tx-Cam.tx)*.09;Cam.tz+=(tz-Cam.tz)*.09;Glx.cam();
 Lights.length=0;for(const l of R.lights){const k=1+.1*sin(G.time*9+l.f)+.05*sin(G.time*23+l.f*3);Lights.push({x:l.x,y:l.y,z:l.z,r:l.r*k,c:l.c})}
 if(G.bolts.length){const b=G.bolts[0];Lights.unshift({x:b.x===undefined?p.x:b.x,y:1.5,z:b.z===undefined?p.z:b.z,r:5,c:[.3,.5,.8]})}
 Glx.begin();R.draw();Glx.tile=tileTex(R.reg);
 const dyn=[];if(!UI.title_)dyn.push(...p.A.it);for(const f of G.foes)if(!f.hidden&&!(f.state==='spawn'&&f.t>.7&&!f.boss))dyn.push(...f.A.it);for(const f of G.foes)if(f.fists&&f.state!=='spawn')for(const q of f.fists)dyn.push(...q.a.it);for(const n of G.npcs)dyn.push(...n.A.it);if(G.pet&&!UI.title_)dyn.push(...G.pet.A.it);for(const j of G.jars)dyn.push(j.item);
 Glx.pass([...R.items,...dyn],2);Glx.pass([...R.items,...dyn],0);Glx.pass([...R.items,...dyn],1);
 drawHaz();drawThings();drawShots();drawBolts();drawParts();Glx.fx();
 Glx.vig(max(G.red*.6,p&&G.mode==='room'&&p.hp<p.max*.25?.25+.12*sin(G.time*4):0),G.fade,G.fadeCol)}

function frame(now){requestAnimationFrame(frame);if(document.hidden)return;if(!lastT)lastT=now;let dt=(now-lastT)/1000;lastT=now;
 // a slow phone draws fewer points
 if(dt>.026&&dt<.2){if(++slow>90&&quality>.62){quality-=.13;slow=0}}else if(slow>0)slow-=.5;
 dt=min(dt,.034);pollPad();
 const stopped=UI.modal&&!UI.title_&&!G.fadeCb&&G.fade<=0;if(stopped){if(G.frameDue){G.frameDue=false;render()}return}
 if(G.fadeCb){G.fade=min(1,G.fade+dt*3);if(G.fade>=1){const fn=G.fadeCb;G.fadeCb=null;G.fadeTo=0;fn();G.fade=1}}else if(G.fade>0)G.fade=max(0,G.fade-dt*2.4);
 if(G.freeze>0){G.freeze-=dt}else step(dt);
 render();if(G.mode!=='boot')UI.hud()}

function boot(){const c=$('c');if(!Glx.init(c)){$('card').innerHTML=`<p>${t('This phone cannot draw the game.','Bu telefon oyunu çizemiyor.')}</p>`;$('veil').hidden=false;return}
 artInit();Glx.atlas=makeAtlas();Snd.on=!!SV.opt.sfx;Snd.music=!!SV.opt.music;document.documentElement.lang=TR?'tr':'en';
 $('bPause').innerHTML=svg('pause');bindInput();
 G.room=new Room(4,'home',5,[{d:'door'}]);G.mode='boot';G.p=mkPlayer();G.p.A.a.solve(0,0,0,0,1);npc('erlik',1.9,-4.6,.2);npc('sekiz',-3.4,-5,.5,'spear');npc('suna',3.1,-4.4,-.3);Snd.key=4;G.fade=1;G.fadeTo=0;fit();UI.title();requestAnimationFrame(frame)}
// a small window for tests
window.__erlik={G,SV,In,UI,Cam,enterHall,newRun,goHome,goDawn,mkFoe,hitFoe,heal,offerGift,addBoon,giftChoices,BOONS,step,render,calcMods};
boot();
// whatever has happened is written when the game is left, and every so often
addEventListener('pagehide',saveRun);setInterval(saveRun,20000);
