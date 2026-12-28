'use strict';
// Kovan Altı: how the small ones and the great ones behave. They read the room through solidAt() and hurt through shots and zones.
const rr=(a,b)=>a+Math.random()*(b-a),sg=v=>v<0?-1:1;
function newFoe(type,x,y,reg){const d=FOE[type],m=HARD[reg]||1;return{t:type,x,y,hx:x,hy:y,vx:0,vy:0,hp:Math.round(d.hp*m),face:Math.random()<.5?-1:1,st:0,tm:rr(.3,1.4),hit:0,gr:0,wall:0,kx:0,pay:Math.max(1,Math.round(d.pay*(.6+m*.4))),dmg:1,age:0}}
// a body that stands on things
function moveBody(e,w,h,dt,g){e.vy=Math.min(700,e.vy+(g===undefined?1500:g)*dt);e.wall=0;let nx=e.x+(e.vx+e.kx)*dt;const s=sg(e.vx+e.kx);
  if(e.vx+e.kx){const ex=nx+s*w;if(solidAt(ex,e.y-3)||solidAt(ex,e.y-h*.7)){nx=e.x;e.wall=s}}
  e.x=nx;let ny=e.y+e.vy*dt;e.gr=0;
  if(e.vy>=0){if(floorAt(e.x-w*.6,ny)||floorAt(e.x+w*.6,ny)){ny=Math.floor(ny/T)*T-.01;e.vy=0;e.gr=1}}
  else if(solidAt(e.x,ny-h)){ny=e.y;e.vy=0}
  e.y=ny;e.kx*=Math.pow(.002,dt)}
function moveFly(e,w,h,dt){let nx=e.x+(e.vx+e.kx)*dt,ny=e.y+e.vy*dt;e.wall=0;if(solidAt(nx+sg(e.vx+e.kx)*w,e.y-h*.5)){e.wall=sg(e.vx+e.kx);nx=e.x;e.vx*=-.5}if(solidAt(e.x,ny-(e.vy<0?h:0))){ny=e.y;e.vy*=-.5}e.x=nx;e.y=ny;e.kx*=Math.pow(.002,dt)}
const ledge=(e,w)=>!floorAt(e.x+e.face*(w+4),e.y+6);
function steer(e,tx,ty,sp,ac,dt){const dx=tx-e.x,dy=ty-e.y,d=Math.hypot(dx,dy)||1;e.vx+=(dx/d*sp-e.vx)*Math.min(1,ac*dt);e.vy+=(dy/d*sp-e.vy)*Math.min(1,ac*dt)}
function thinkFoe(e,dt,P,aggro,slow){const d=FOE[e.t],w=d.w,h=d.h;e.age+=dt;e.hit-=dt;e.tm-=dt;const dx=P.x-e.x,dy=(P.y-18)-(e.y-h/2),dist=Math.hypot(dx,dy),see=dist<300*aggro&&e.age>.5;dt*=slow;
  switch(e.t){
  case'crawl':case'shell':case'louse':case'mite':{const sp=e.t==='mite'?90:e.t==='shell'?34:e.t==='louse'?60:48;if(e.wall||(e.gr&&ledge(e,w)))e.face*=-1;e.vx=e.face*sp;if(e.t==='louse'&&see&&e.gr&&e.tm<0&&dist<150){e.vy=-420;e.face=sg(dx);e.tm=1.6}moveBody(e,w,h,dt);break}
  case'hop':{if(e.gr){e.vx=0;e.st=0;if(e.tm<0){e.face=see?sg(dx):(Math.random()<.5?-1:1);e.vy=-rr(380,520);e.vx=e.face*rr(110,170);e.st=1;e.tm=rr(.7,1.4)}}else e.st=1;moveBody(e,w,h,dt);break}
  case'gnat':{if(see){e.face=sg(dx);steer(e,P.x,P.y-18,90,2.5,dt)}else steer(e,e.hx+Math.sin(e.age)*40,e.hy+Math.sin(e.age*1.7)*20,50,2,dt);moveFly(e,w,h,dt);break}
  case'puffer':{steer(e,see?P.x:e.hx+Math.sin(e.age*.6)*50,see?P.y-18:e.hy+Math.sin(e.age)*24,34,1.5,dt);moveFly(e,w,h,dt);break}
  case'skim':{if(e.wall||Math.abs(e.x-e.hx)>160){e.face=sg(e.hx-e.x)}e.vx=e.face*(see?130:70);e.vy=Math.cos(e.age*4)*40;moveFly(e,w,h,dt);break}
  case'moth':{if(see&&e.tm<0){e.st=1;e.tm=rr(1.4,2.2);const k=Math.hypot(dx,dy)||1;e.vx=dx/k*230;e.vy=dy/k*230;e.face=sg(dx)}if(e.st===1){e.vx*=1-dt*.9;e.vy*=1-dt*.9;if(e.tm<1){e.st=0}}else steer(e,e.hx+Math.sin(e.age*2.3)*70,e.hy+Math.cos(e.age*3.1)*30,80,3,dt);moveFly(e,w,h,dt);break}
  case'sting':case'frost':{const frost=e.t==='frost';if(e.st===0){if(see){e.face=sg(dx);steer(e,P.x-e.face*(frost?150:100),P.y-(frost?80:96),110,2.6,dt);if(e.tm<0){e.st=1;e.tm=.45}}else steer(e,e.hx,e.hy+Math.sin(e.age*2)*16,60,2,dt)}
      else if(e.st===1){e.vx*=1-dt*6;e.vy*=1-dt*6;if(e.tm<0){const k=Math.hypot(dx,dy)||1;if(frost){shot({x:e.x,y:e.y-h*.65,vx:dx/k*190,vy:dy/k*190,r:6,c:'#bfe8ff',life:2.4});e.st=0;e.tm=2.2}else{e.st=2;e.tm=.55;e.vx=dx/k*330;e.vy=dy/k*330}}}
      else if(e.tm<0){e.st=0;e.tm=1.6}moveFly(e,w,h,dt);break}
  case'guardlet':{if(e.st===0){if(see&&Math.abs(dy)<60){e.face=sg(dx);e.vx=Math.abs(dx)>52?e.face*76:0;if(Math.abs(dx)<84&&e.tm<0){e.st=1;e.tm=.42;e.vx=0}}else{if(e.wall||(e.gr&&ledge(e,w)))e.face*=-1;e.vx=e.face*36}}
      else if(e.st===1){e.vx=0;if(e.tm<0){e.st=2;e.tm=.22;e.vx=e.face*360;zone({x:e.x+e.face*34,y:e.y-20,w:46,h:14,t:.2,follow:e,ox:e.face*34,oy:-20})}}else if(e.tm<0){e.st=0;e.tm=1.2;e.vx=0}
      if(e.gr&&ledge(e,w)&&e.st!==1)e.vx=0;moveBody(e,w,h,dt);break}
  case'charge':{if(e.st===0){if(e.wall||(e.gr&&ledge(e,w)))e.face*=-1;e.vx=e.face*40;if(see&&Math.abs(dy)<40&&e.tm<0){e.face=sg(dx);e.st=1;e.tm=.45;e.vx=0}}else if(e.st===1){e.vx=0;if(e.tm<0){e.st=2;e.tm=1.3;e.vx=e.face*330}}
      else{if(e.wall||(e.gr&&ledge(e,w))||e.tm<0){e.st=0;e.tm=1.4;e.vx=0;if(e.wall){e.st=0;e.tm=1.8}}}moveBody(e,w,h,dt);break}
  case'spit':{e.vx=0;if(see){e.face=sg(dx);if(e.st===0&&e.tm<0){e.st=1;e.tm=.5}else if(e.st===1&&e.tm<0){const tt=.8;shot({x:e.x+e.face*w,y:e.y-h,vx:clamp(dx/tt,-280,280),vy:(dy-.5*900*tt*tt)/tt,g:900,r:6,c:'#9ae8a0',life:3});e.st=0;e.tm=2}}else e.st=0;moveBody(e,w,h,dt);break}
  case'tar':{if(e.wall||(e.gr&&ledge(e,w)))e.face*=-1;if(see&&e.gr)e.face=sg(dx);e.vx=e.face*28;if(e.gr&&ledge(e,w))e.vx=0;moveBody(e,w,h,dt);break}
  case'drop':{if(e.st===0){e.vx=e.vy=0;if(Math.abs(dx)<60&&dy>0&&dy<320){e.st=1;e.vy=80}}else{if(e.gr){e.face=see?sg(dx):e.face;if(e.wall||ledge(e,w))e.face*=-1;e.vx=e.face*96}moveBody(e,w,h,dt,1300)}break}
  }}
// ---------- bosses
const PLAN={
 pill:{sp:1,moves:['walk','roll','roll','leap']},
 mole:{sp:1,moves:['walk','burrow','swipe','leap','swipe']},
 drones:{sp:1,fly:110,moves:['hover','dive','pass','fan3','hover','dive']},
 chandler:{sp:1,fly:60,moves:['hover','wax','pillars','dash','wax'],p2:['rain']},
 puff:{sp:.8,moves:['walk','fan','leap','summon:gnat','swell'],p2:['rain']},
 drip:{sp:1,moves:['leap','leap','rain','wax','walk'],p2:['summon:tar']},
 amber:{sp:1.1,moves:['walk','charge','stomp','shards','charge'],p2:['leap']},
 spider:{sp:1.1,moves:['walk','thread','web','thread','leap'],p2:['summon:mite']},
 dragon:{sp:1.3,fly:130,moves:['hover','pass','orbs','pass','dive'],p2:['rain']},
 registrar:{sp:1,fly:40,moves:['fan','blink','rain','blink','summon:louse','blades'],p2:['pillars']},
 mantis:{sp:1.4,moves:['walk','slash','blades','leap','slash','dash'],p2:['cross']},
 cluster:{sp:1,moves:['roll','shards','rain','summon:frost','roll','stomp'],p2:['leap']},
 guard:{sp:1.5,fly:120,moves:['hover','dive','dash','fan3','pass','dive'],p2:['cross']},
 queen:{sp:1.2,fly:70,moves:['hover','fan','summon:sting','pillars','dash','rain','cross','dive','blades'],p2:['orbs','stomp']},
 forget:{sp:1.4,fly:80,moves:['blink','fan','cross','pillars','dive','orbs','rain','blades','dash','blink'],p2:['summon:moth','stomp']}};
function newBoss(id,A){const d=BOSSD[id],p=PLAN[id];return{id,x:(A.x0+A.x1)/2+90,y:p.fly?A.fl-p.fly:A.fl,vx:0,vy:0,kx:0,face:-1,hp:d.hp,max:d.hp,st:'idle',mv:'',tm:1.2,n:0,hit:0,boss:1,p2:0,A,last:'',ghost:0}}
const BCOL={pill:'#c8d0e0',mole:'#c0a070',drones:'#ffc860',chandler:'#ffd870',puff:'#8ef0c0',drip:'#ff9a38',amber:'#ffc050',spider:'#ff6a88',dragon:'#60d8ff',registrar:'#f0e090',mantis:'#c8ff90',cluster:'#bfe8ff',guard:'#ff8040',queen:'#ffd060',forget:'#c0c8f0'};
function thinkBoss(b,dt,P){const D=BOSSD[b.id],pl=PLAN[b.id],A=b.A,w=D.w,h=D.h,c=BCOL[b.id];b.hit-=dt;b.tm-=dt;if(!b.p2&&b.hp<b.max*.5){b.p2=1;shake(10);snd('roar')}
  const q=(b.p2?1.25:1)*pl.sp,dx=P.x-b.x,fly=pl.fly,left=A.x0+w+6,right=A.x1-w-6,air=!fly&&!floorAt(b.x,b.y+3);
  const go=(mv,st,tm)=>{b.mv=mv;b.st=st;b.tm=tm;b.n=0},rest=(t)=>{b.st='idle';b.mv='';b.tm=(t||.75)/q;b.vx=0;if(!fly)b.vy=Math.max(0,b.vy)};
  const spray=(n,spread,sp,base,g,x,y)=>{for(let i=0;i<n;i++){const a=base+(i-(n-1)/2)*spread;shot({x:x||b.x,y:y||b.y-h*.6,vx:Math.cos(a)*sp,vy:Math.sin(a)*sp,g:g||0,r:7,c,life:3.2})}};
  const aim=()=>Math.atan2((P.y-18)-(b.y-h*.6),dx);
  if(b.st==='idle'){b.vx=0;b.face=sg(dx);if(fly)steer(b,b.x+sg(dx)*20,A.fl-fly+Math.sin(performance.now()/300)*10,70,3,dt);
    if(b.tm<0){const list=b.p2&&pl.p2?pl.moves.concat(pl.p2,pl.p2):pl.moves;let m=list[Math.random()*list.length|0];if(m===b.last&&list.length>2)m=list[Math.random()*list.length|0];b.last=m;
      if(m==='walk')go(m,'walk',rr(.8,1.6));else if(m==='hover')go(m,'hover',rr(.8,1.4));else if(m.startsWith('summon')){go('summon','wind',.7);b.what=m.split(':')[1]}else go(m,'wind',{charge:.6,roll:.55,leap:.4,swipe:.4,slash:.35,dive:.45,pass:.6,dash:.45,fan:.55,fan3:.4,rain:.7,pillars:.6,burrow:.4,thread:.3,web:.45,wax:.5,shards:.5,stomp:.55,orbs:.6,blades:.45,cross:.7,swell:.9,blink:.35}[m]/(b.p2?1.15:1))}}
  else if(b.st==='walk'){b.face=sg(dx);b.vx=b.face*78*q;if(b.tm<0||Math.abs(dx)<w+20)rest(.2)}
  else if(b.st==='hover'){b.face=sg(dx);steer(b,clamp(P.x-b.face*140,left,right),A.fl-fly-20,190*q,3,dt);if(b.tm<0)rest(.15)}
  else if(b.st==='wind'){b.vx=0;if(fly){b.vx*=.9;b.vy*=1-dt*5}else b.face=b.mv==='charge'||b.mv==='roll'?b.face:sg(dx);
    if(b.tm<0){b.face=sg(dx);switch(b.mv){
      case'charge':case'roll':b.st=b.mv==='roll'?'roll':'charge';b.vx=b.face*(b.mv==='roll'?390:430)*(b.p2?1.15:1);b.tm=2.6;b.n=b.mv==='roll'&&b.p2?2:1;break;
      case'leap':b.st='air';b.vy=-690;b.vx=clamp(dx*1.25,-330,330);b.tm=2;break;
      case'swipe':case'slash':b.st='slash';b.tm=.24;b.vx=b.face*(b.mv==='slash'?330:120);zone({x:b.x,y:b.y-h*.4,w:70,h:h*.7,t:.22,follow:b,ox:b.face*(w+28),oy:-h*.42,c});snd('swing');break;
      case'dive':b.st='rise';b.tm=.55;break;
      case'pass':{b.st='pass';const fromL=b.x>(A.x0+A.x1)/2?-1:1;b.face=fromL;b.vx=fromL*(360*q);b.vy=(P.y-b.y)*1.4;b.tm=1.5;break}
      case'dash':{const k=Math.atan2((P.y-10)-b.y,dx);b.st='dash';b.vx=Math.cos(k)*520;b.vy=fly?Math.sin(k)*520:0;b.tm=.5;snd('swing');break}
      case'fan':spray(b.p2?7:5,.24,230,aim());snd('spit');rest();break;
      case'fan3':b.st='volley';b.tm=0;b.n=3;break;
      case'rain':b.st='rain';b.tm=0;b.n=b.p2?11:7;break;
      case'pillars':{const n=b.p2?6:4;for(let i=0;i<n;i++){const x=i===0?P.x:rr(A.x0+30,A.x1-30);zone({x,y:A.fl-55,w:34,h:110,t:.35,wait:.55+i*.09,c,spike:1})}snd('rumble');rest(1.1);break}
      case'burrow':b.st='under';b.ghost=1;b.tm=1.1;snd('rumble');break;
      case'thread':b.st='up';b.vy=-700;b.tm=.6;break;
      case'web':for(let i=-1;i<=1;i++)shot({x:b.x,y:b.y-h*.5,vx:dx*1.1+i*110,vy:-320,g:760,r:11,c:'#e8e8f0',life:2.6,web:1});snd('spit');rest();break;
      case'wax':b.st='volley';b.tm=0;b.n=4;break;
      case'shards':for(let i=0;i<9;i++){const a=Math.PI+Math.PI*i/8;shot({x:b.x,y:b.y-h*.5,vx:Math.cos(a)*250,vy:Math.sin(a)*250-120,g:520,r:6,c,life:2.6})}snd('spit');rest();break;
      case'stomp':for(const s of[-1,1])zone({x:b.x+s*w,y:A.fl-16,w:30,h:32,t:1.6,vx:s*300,c,wave:1});shake(8);snd('slam');rest(1);break;
      case'orbs':{const n=b.p2?5:3;for(let i=0;i<n;i++)shot({x:b.x+Math.cos(i/n*TAU)*50,y:b.y-h*.6+Math.sin(i/n*TAU)*40,vx:0,vy:0,r:10,c,life:4.5,home:170,delay:.3+i*.25});snd('spit');rest(1.6);break}
      case'blades':for(let i=0;i<(b.p2?3:2);i++)shot({x:b.x,y:A.fl-(i%2?78:22),vx:b.face*(300+i*30),vy:0,r:13,c,life:2.6,delay:i*.32,blade:b.face});snd('swing');rest(1);break;
      case'cross':{for(let i=0;i<4;i++){const y=A.fl-18-i*52;if(i===((Math.random()*3)|0)+1)continue;for(const s of[-1,1])shot({x:s<0?A.x1-8:A.x0+8,y,vx:s*210,vy:0,r:7,c,life:3,delay:.3})}snd('spit');rest(1.4);break}
      case'swell':for(let i=0;i<12;i++){const a=TAU*i/12;shot({x:b.x,y:b.y-h*.55,vx:Math.cos(a)*170,vy:Math.sin(a)*170,r:8,c,life:3})}snd('puff');rest(1);break;
      case'blink':{puff(b.x,b.y-h/2,c,20);b.x=clamp(P.x+(Math.random()<.5?-1:1)*rr(120,220),left,right);b.y=fly?A.fl-rr(20,fly+40):A.fl;b.vy=0;puff(b.x,b.y-h/2,c,20);snd('blink');rest(.45);break}
      case'summon':{const n=b.p2?3:2;for(let i=0;i<n;i++){if(foeCount()>=4)break;summon(b.what,clamp(b.x+(i-(n-1)/2)*80,A.x0+40,A.x1-40),FOE[b.what].fly?A.fl-150:A.fl-4)}snd('puff');rest(1.2);break}
      default:rest()}}}
  else if(b.st==='charge'){if(b.x<=left&&b.vx<0||b.x>=right&&b.vx>0||b.tm<0){b.st='daze';b.tm=b.p2?.8:1.2;b.vx=0;shake(9);snd('slam')}}
  else if(b.st==='roll'){if(b.x<=left&&b.vx<0||b.x>=right&&b.vx>0){shake(7);snd('slam');if(--b.n>0){b.vx*=-1;b.face*=-1;b.vy=-420}else{b.st='daze';b.tm=1.1;b.vx=0}}if(b.tm<0)rest()}
  else if(b.st==='daze'){b.vx=0;if(b.tm<0)rest(.3)}
  else if(b.st==='air'){if(!air&&b.vy>=0&&b.tm<1.8){shake(8);snd('slam');for(const s of[-1,1])zone({x:b.x+s*w,y:A.fl-13,w:26,h:26,t:.9,vx:s*260,c,wave:1});rest()}}
  else if(b.st==='slash'){if(b.tm<0){b.vx=0;if(b.p2&&!b.n){b.n=1;b.face=sg(dx);b.st='wind';b.tm=.2}else rest()}}
  else if(b.st==='rise'){steer(b,clamp(P.x,left,right),A.fl-230,520,9,dt);if(b.tm<0){b.st='dive';b.vx=0;b.vy=760;b.tm=1.2}}
  else if(b.st==='dive'){if(b.y>=A.fl-2||b.tm<0){b.y=A.fl;b.vy=0;shake(8);snd('slam');for(const s of[-1,1])zone({x:b.x+s*w,y:A.fl-13,w:26,h:26,t:.6,vx:s*240,c,wave:1});b.st='daze';b.tm=.55}}
  else if(b.st==='pass'){b.vy*=1-dt*1.6;if(b.tm<0||b.x<=left&&b.vx<0||b.x>=right&&b.vx>0){b.vx=0;b.vy=0;rest(.4)}}
  else if(b.st==='dash'){if(b.tm<0||b.y>=A.fl&&b.vy>0){b.vx=0;b.vy=0;rest(.5)}}
  else if(b.st==='volley'){b.face=sg(dx);if(fly){b.vx*=.95;b.vy*=.9}if(b.tm<0){if(b.n--<=0)rest();else{if(b.mv==='wax')shot({x:b.x,y:b.y-h*.8,vx:dx*rr(.8,1.25),vy:-rr(280,420),g:900,r:9,c,life:3,pool:1});else spray(1,0,330,aim());snd('spit');b.tm=.24}}}
  else if(b.st==='rain'){if(fly){b.vx*=.95;b.vy*=.9}if(b.tm<0){if(b.n--<=0)rest(.9);else{const x=b.n%3===0?P.x:rr(A.x0+20,A.x1-20);shot({x,y:A.top+10,vx:0,vy:30,g:640,r:7,c,life:3,delay:.45,warn:1});b.tm=.16}}}
  else if(b.st==='under'){b.x+=clamp(P.x-b.x,-260*dt,260*dt);if(Math.random()<dt*30)puff(b.x+rr(-30,30),A.fl-4,'#c0a070',2);if(b.tm<0){b.ghost=0;b.st='air';b.y=A.fl-2;b.vy=-760;b.vx=rr(-90,90);b.tm=1.85;shake(8)}}
  else if(b.st==='up'){if(b.tm<0){b.y=A.top+h+20;b.vy=0;b.x=clamp(P.x,left,right);b.st='hang';b.tm=.65}}
  else if(b.st==='hang'){b.vy=0;b.vx=0;b.x+=clamp(P.x-b.x,-160*dt,160*dt);if(b.tm<0){b.st='air';b.vy=520;b.tm=1.7}}
  // moving
  if(b.st==='up'){b.y+=b.vy*dt}else if(b.st==='hang'){}else{if(!fly&&b.st!=='under'){b.vy=Math.min(900,b.vy+1700*dt)}b.x+=(b.vx+b.kx)*dt;b.y+=b.vy*dt}
  b.x=clamp(b.x,left,right);if(b.y>A.fl){b.y=A.fl;b.vy=0}if(b.y-h<A.top&&b.st!=='up'){b.y=A.top+h;if(b.vy<0)b.vy=0}b.kx*=Math.pow(.001,dt)}
