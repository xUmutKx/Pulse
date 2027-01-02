/* The fight: the pedlar on the rug, the pests, and what every ware does by itself. Free of pictures; ui.js draws G. */
const G={on:'title',wave:0,money:0,hp:30,max:30,bag:new Bag,offers:[],roll:0,kills:0,best:0,foes:[],shots:[],drops:[],fx:[],holes:[],nums:[],arms:[],me:{x:750,y:550,vx:0,vy:0,f:1,step:0,hurt:0},mx:0,my:0,shake:0,time:0};
const TAU=Math.PI*2,lim=(v,a,b)=>v<a?a:v>b?b:v,R=()=>Math.random();
const Snd=(()=>{let A=null,last={};return{on:true,wake(){try{A=A||new AudioContext;if(A.state==='suspended')A.resume()}catch(e){}},sleep(){if(A&&A.state==='running')A.suspend()},
  tone(f,d=.08,v=.05,ty='triangle',to=0,k=''){if(!this.on||!A||A.state!=='running')return;const n=A.currentTime;if(k){if(n-(last[k]||0)<.05)return;last[k]=n}const o=A.createOscillator(),g=A.createGain();o.type=ty;o.frequency.setValueAtTime(f,n);if(to)o.frequency.exponentialRampToValueAtTime(to,n+d);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0001,n+d);o.connect(g).connect(A.destination);o.start(n);o.stop(n+d+.02)}}})();
const SAVE='heybe',mem=(()=>{try{return JSON.parse(localStorage.getItem(SAVE)||'{}')}catch(e){return{}}})();
Snd.on=mem.snd!==0;G.best=mem.best||0;
const keepRun=()=>{mem.best=G.best;mem.snd=Snd.on?1:0;try{localStorage.setItem(SAVE,JSON.stringify(mem))}catch(e){}};
const putRun=()=>{mem.run={wave:G.wave,money:G.money,kills:G.kills,roll:G.roll,bag:G.bag.data,offers:G.offers,lv:G.lv};keepRun()};

function newRun(){Object.assign(G,{wave:0,money:16,kills:0,roll:0,lv:Plus.level,bag:new Bag({items:[{id:'sling',g:0,p:0,x:1,y:0,r:0}]})});
  G.offers=['whet','pin','bell','cracker'].map(id=>({id,g:0,r:0,$:id==='whet'?6:id==='bell'?10:price(id,0,0)}));G.on='bag';putRun()}
function oldRun(){const r=mem.run;if(!r)return newRun();Object.assign(G,{wave:r.wave,money:r.money,kills:r.kills||0,roll:r.roll||0,lv:r.lv??1,bag:new Bag(r.bag),offers:(r.offers||[]).filter(o=>WARE[o.id]),on:'bag'})}
function stock(){const w=G.wave,have=G.bag.items.concat(G.bag.loose);G.offers=Array.from({length:4},(_,i)=>{let id;const q=R();if(q<.26&&have.length)id=have[R()*have.length|0].id;else{const l=i<2||R()<.3?ARMS:CHARMS;id=l[R()*l.length|0]}const z=R()+w*.035,g=z>1.17?2:z>.86&&w>1?1:0;return{id,g,r:0,$:price(id,g,w)}})}
const rerollCost=()=>2+(G.wave>>1)+G.roll*2,rowCost=()=>[0,0,0,18,34,58][G.bag.rows]||0;

function startWave(){const w=WAVES[G.wave];
  G.hard=HARD[G.lv]||HARD[1];Object.assign(G,{on:'fight',hp:G.max,left:w[0],come:.5,foes:[],shots:[],drops:[],fx:[],holes:[],nums:[],time:0,end:0,shake:0,boss:null,tea:4,earned:0});
  Object.assign(G.me,{x:Rug.W/2,y:Rug.H/2,vx:0,vy:0,hurt:0});
  const n=[0,0];G.arms=G.bag.arms().map(s=>{const k=n[s.it.p]++;return{...s,side:s.it.p?1:-1,k,t:.3+R()*.5,a:0,kick:0,out:0,spin:R()*TAU,cool:new Map}});G.feet=[.84,1,1.14][G.bag.poise+1];
  if(!w[0]){G.boss=spawn('queen',Rug.W/2,210);G.boss.st=0;G.boss.t=2;if(G.wave>8){const b=G.boss;b.two=1;b.hp*=2.3;b.top=b.hp;b.dm*=1.15;b.sp*=1.1}}}
function spawn(k,x,y){const p=PEST[k],m=(k==='queen'?1:G.wave>8?2.2+(G.wave-8)*.14:1+G.wave*.2)*G.hard.hp,e={k,x,y,hp:p.hp*m,top:p.hp*m,r:p.r,sp:p.sp*(.9+R()*.2),dm:p.dm*(1+Math.min(G.wave,9)*.06+Math.max(0,G.wave-9)*.03)*G.hard.dm,t:R()*2,st:0,ph:R()*6,kx:0,ky:0,dx:0,dy:0,fl:0,burn:0,f:1};G.foes.push(e);return e}
function near(x,y,r,f){let b=null,d=r*r;for(const e of G.foes){const q=(e.x-x)**2+(e.y-y)**2-(e.r*e.r);if(q<d&&(!f||f(e))){d=q;b=e}}return b}
function num(x,y,s,col){if(G.nums.length<40)G.nums.push({x:x+(R()-.5)*14,y:y-12,s,col,t:0})}
function fluff(x,y,n,cols){for(let i=0;i<n&&G.fx.length<170;i++){const a=R()*TAU,v=40+R()*130;G.fx.push({k:'fluff',x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v,t:0,l:.35+R()*.4,c:cols[R()*cols.length|0],s:2.5+R()*4})}}
const WOOL={moth:['#dcc9a6','#c9b190','#8d6a4a'],larva:['#efe0b9','#b56a35'],fish:['#b9c8d6','#8a97a5'],beetle:['#4a2f6a','#e8ad3c'],weevil:['#6c9a4c','#8f5a30'],queen:['#d9b9a6','#a5788f','#7c2431','#e8ad3c']};
function strike(e,d,x,y,kb=60,crit=.04){if(e.hp<=0)return;const c=R()<crit;if(c)d*=2;d*=.9+R()*.2;e.hp-=d;e.fl=.09;const q=Math.hypot(e.x-x,e.y-y)||1,m=e.k==='queen'?.08:e.k==='larva'?.55:1;e.kx+=(e.x-x)/q*kb*m;e.ky+=(e.y-y)/q*kb*m;num(e.x,e.y-e.r,Math.max(1,Math.round(d)),c?'#ffd45e':'#fff');Snd.tone(210+R()*60,.05,.025,'triangle',120,'hit');if(e.hp<=0)gone(e)}
function gone(e){G.kills++;fluff(e.x,e.y,e.k==='queen'?70:9,WOOL[e.k]);Snd.tone(330,.09,.035,'sine',90,'die');for(let i=0,n=PEST[e.k].b;i<n;i++){const a=R()*TAU,v=30+R()*(e.k==='queen'?260:60);G.drops.push({x:e.x,y:e.y,vx:Math.cos(a)*v,vy:Math.sin(a)*v,i:R()*4|0,t:0})}if(e===G.boss){G.shake=.7;for(const q of G.foes)if(q!==e)q.hp=0,fluff(q.x,q.y,5,WOOL[q.k]);G.shots=G.shots.filter(s=>!s.foe)}}
function hurt(d){if(G.me.hurt>0||G.end)return;d=Math.max(1,Math.round(d));G.hp-=d;G.me.hurt=.55;G.shake=.25;num(G.me.x,G.me.y-30,'-'+d,'#ff8d7c');Snd.tone(150,.18,.08,'sawtooth',60);if(G.hp<=0){G.hp=0;G.end=-.001;fluff(G.me.x,G.me.y,30,['#c8402f','#3d63a8','#f4e3c1'])}}

const shot=(o)=>{if(G.shots.length<150)G.shots.push({t:0,l:1.1,r:6,n:0,hit:new Set,...o})};
function fire(w,dt){const M=G.me,W=w.w,ox=M.x+w.side*(19+(w.k%2)*6),oy=M.y-3-w.k*7+(w.k%3)*3;w.x=ox;w.y=oy;w.kick=Math.max(0,w.kick-dt*6);w.out=Math.max(0,w.out-dt);
  if(W.a==='orbit'){w.spin+=dt*TAU/1.5;const n=1+(w.it.g>1);for(let i=0;i<n;i++){const a=w.spin+i*TAU/n,x=M.x+Math.cos(a)*w.r,y=M.y-6+Math.sin(a)*w.r;for(const e of G.foes)if((e.x-x)**2+(e.y-y)**2<(e.r+13)**2&&!(w.cool.get(e)>G.time)){w.cool.set(e,G.time+w.cd);strike(e,w.d,M.x,M.y,70,w.crit)}}if(w.cool.size>200)w.cool.clear();return}
  w.t-=dt;if(w.t>0){return}
  const e=W.a==='beam'?G.foes.reduce((b,q)=>(q.x-ox)**2+(q.y-oy)**2<w.r*w.r&&(!b||q.hp>b.hp)?q:b,null):near(ox,oy,W.a==='ring'||W.a==='arc'?w.r*.85:w.r);if(!e){w.t=.08;return}
  const a=Math.atan2(e.y-oy,e.x-ox);w.a=a;w.t=w.cd*(.95+R()*.1);w.kick=1;
  if(W.a==='shot'){const n=W.n2||1;for(let i=0;i<n;i++){const b=a+(i-(n-1)/2)*(W.spread||0)+(n>3?(R()-.5)*.08:0);shot({k:W.ammo||(W.id==='needles'?'needle':W.id==='blunder'?'pellet':'stone'),x:ox+Math.cos(a)*14,y:oy+Math.sin(a)*14,vx:Math.cos(b)*W.sp,vy:Math.sin(b)*W.sp,a:b,d:w.d,pierce:w.pierce,crit:w.crit,l:w.r*1.15/W.sp,kb:n>3?110:60})}Snd.tone(W.id==='blunder'?120:520,W.id==='blunder'?.16:.06,W.id==='blunder'?.07:.03,W.id==='blunder'?'sawtooth':'triangle',W.id==='blunder'?40:260,W.id);if(W.id==='blunder'){G.shake=Math.max(G.shake,.1);G.fx.push({k:'flash',x:ox+Math.cos(a)*24,y:oy+Math.sin(a)*24,t:0,l:.09,a})}}
  else if(W.a==='arc'){w.out=.26;for(const q of G.foes){const D=Math.hypot(q.x-M.x,q.y-M.y),b=Math.atan2(q.y-M.y,q.x-M.x),z=Math.abs(Math.atan2(Math.sin(b-a),Math.cos(b-a)));if(D<w.r+q.r&&z<1.25)strike(q,w.d,M.x,M.y,W.kb,w.crit)}Snd.tone(180,.13,.05,'triangle',70,'pin')}
  else if(W.a==='lunge'){w.out=.3;w.far=Math.min(w.r,Math.hypot(e.x-ox,e.y-oy)+10);for(const q of G.foes){const px=q.x-ox,py=q.y-oy,l=px*Math.cos(a)+py*Math.sin(a),s=Math.abs(-px*Math.sin(a)+py*Math.cos(a));if(l>0&&l<w.far+q.r+12&&s<q.r+10)strike(q,w.d,ox,oy,90,w.crit)}Snd.tone(900,.05,.03,'square',500,'cut')}
  else if(W.a==='boom')shot({k:'pan',sk:W.sk,x:ox,y:oy,vx:Math.cos(a)*W.sp,vy:Math.sin(a)*W.sp,d:w.d,pierce:99,crit:w.crit,l:3,r:17,back:w.r/W.sp,w,kb:120,g:w.it.g});
  else if(W.a==='cone'){for(let i=0;i<9;i++){const b=a+(R()-.5)*.95,v=120+R()*130;if(G.fx.length<190)G.fx.push({k:'pepper',x:ox,y:oy,vx:Math.cos(b)*v,vy:Math.sin(b)*v,t:0,l:.35+R()*.25,s:5+R()*7})}for(const q of G.foes){const b=Math.atan2(q.y-oy,q.x-ox);if(Math.hypot(q.x-ox,q.y-oy)<w.r+q.r&&Math.abs(Math.atan2(Math.sin(b-a),Math.cos(b-a)))<.55){strike(q,w.d,ox,oy,20,w.crit);q.burn=2;q.bd=w.d*.9}}Snd.tone(1500,.07,.012,'sawtooth',700,'mill')}
  else if(W.a==='lob'){let b=e,bn=-1;for(let i=0;i<7&&G.foes.length;i++){const q=G.foes[R()*G.foes.length|0];if((q.x-ox)**2+(q.y-oy)**2>w.r*w.r)continue;let n=0;for(const z of G.foes)if((z.x-q.x)**2+(z.y-q.y)**2<W.R**2)n++;if(n>bn){bn=n;b=q}}G.shots.push({k:'lob',x:ox,y:oy,x0:ox,y0:oy,x1:b.x,y1:b.y,t:0,l:.55,d:w.d,R:W.R,crit:w.crit})}
  else if(W.a==='ring'){G.fx.push({k:'ring',x:M.x,y:M.y,t:0,l:.4,R:w.r});for(const q of G.foes)if(Math.hypot(q.x-M.x,q.y-M.y)<w.r+q.r)strike(q,w.d,M.x,M.y,W.kb,w.crit);Snd.tone(1250,.35,.03,'sine',1230,'bell')}
  else if(W.a==='beam'){const c=Math.cos(a),s=Math.sin(a);G.fx.push({k:'beam',x:ox,y:oy,a,R:w.r+40,t:0,l:.22});for(const q of G.foes){const px=q.x-ox,py=q.y-oy,l=px*c+py*s;if(l>0&&l<w.r+40&&Math.abs(-px*s+py*c)<q.r+5)strike(q,q===e?w.d:w.d*.5,ox,oy,40,w.crit)}Snd.tone(700,.16,.035,'sine',1500,'bead')}
  else if(W.a==='drill')shot({k:'brolly',sk:W.sk,x:ox,y:oy,vx:Math.cos(a)*W.sp,vy:Math.sin(a)*W.sp,d:w.d,pierce:999,crit:w.crit,l:w.r/W.sp,r:27,re:.3,kb:45,g:w.it.g})}
function boom(x,y,r,d,crit){G.fx.push({k:'boom',x,y,t:0,l:.3,R:r});fluff(x,y,8,['#ffd45e','#e2663a','#f4e3c1']);G.shake=Math.max(G.shake,.14);Snd.tone(110,.22,.08,'sawtooth',35,'boom');for(const e of G.foes)if(Math.hypot(e.x-x,e.y-y)<r+e.r)strike(e,d,x,y,140,crit)}

function pests(dt){const M=G.me,F=G.foes;for(let i=0;i<F.length;i++){const e=F[i],p=PEST[e.k];e.t-=dt;e.fl-=dt;e.ph+=dt;let dx=M.x-e.x,dy=M.y-e.y,d=Math.hypot(dx,dy)||1;dx/=d;dy/=d;let vx=dx*e.sp,vy=dy*e.sp;
    if(e.k==='moth'){const s=Math.sin(e.ph*3.1)*.75;vx=(dx-dy*s)*e.sp;vy=(dy+dx*s)*e.sp}
    else if(e.k==='fish'){const s=Math.sin(e.ph*5.5)*1.15;vx=(dx-dy*s)*e.sp*.8;vy=(dy+dx*s)*e.sp*.8}
    else if(e.k==='beetle'){if(e.st===0){if(e.t<0&&d<230){e.st=1;e.t=.55}}else if(e.st===1){vx=vy=0;e.dx=dx;e.dy=dy;if(e.t<0){e.st=2;e.t=.6}}else{vx=e.dx*330;vy=e.dy*330;if(e.t<0){e.st=0;e.t=1.8+R()}}}
    else if(e.k==='weevil'){if(d<170){vx*=-.7;vy*=-.7}else if(d<230){vx=-dy*e.sp*.5;vy=dx*e.sp*.5}if(e.t<0&&d<330){e.t=2.3+R();shot({foe:1,k:'spit',x:e.x+dx*16,y:e.y+dy*12,vx:dx*165,vy:dy*165,d:e.dm,l:3,r:6})}}
    else if(e.k==='queen'){if(e.st===0&&e.t<0){e.st=[1,2,3][e.n=((e.n??-1)+1)%3];e.t=e.st===3?.8:.7;e.did=0}
      else if(e.st===1){vx*=.2;vy*=.2;if(!e.did&&e.t<.25){e.did=1;const n=e.two?20:14,o=R();for(let j=0;j<n;j++){const a=o+j*TAU/n;shot({foe:1,k:'dust',x:e.x,y:e.y,vx:Math.cos(a)*135,vy:Math.sin(a)*135,d:e.dm*.75,l:5,r:8})}Snd.tone(300,.3,.05,'triangle',120)}if(e.t<0){e.st=0;e.t=1.7}}
      else if(e.st===2){vx*=.2;vy*=.2;if(!e.did){e.did=1;for(let j=0,N=e.two?6:4;j<N;j++){const a=j*TAU/N+.7;G.holes.push({x:lim(e.x+Math.cos(a)*90,60,Rug.W-60),y:lim(e.y+Math.sin(a)*70,60,Rug.H-60),t:.9,k:j%2?'larva':'moth'})}}if(e.t<0){e.st=0;e.t=1.9}}
      else if(e.st===3){vx=vy=0;e.dx=dx;e.dy=dy;if(e.t<0){e.st=4;e.t=.75;Snd.tone(200,.5,.05,'sawtooth',420)}}
      else if(e.st===4){vx=e.dx*400;vy=e.dy*400;if(e.t<0){e.st=0;e.t=1.5}}}
    if(e.burn>0){e.burn-=dt;e.bt=(e.bt||0)-dt;if(e.bt<0){e.bt=.5;e.hp-=e.bd;num(e.x,e.y-e.r,Math.max(1,Math.round(e.bd)),'#ffab6b');if(e.hp<=0){gone(e);continue}}}
    for(let j=i+1;j<F.length;j++){const q=F[j],a=q.x-e.x,b=q.y-e.y,m=(e.r+q.r)*.8,z=a*a+b*b;if(z<m*m&&z>.01&&e.k!=='queen'&&q.k!=='queen'){const l=Math.sqrt(z),s=(m-l)*.5/l*Math.min(1,dt*12);e.x-=a*s;e.y-=b*s;q.x+=a*s;q.y+=b*s}}
    const k=Math.exp(-dt*7);e.x+=(vx+e.kx*3)*dt;e.y+=(vy+e.ky*3)*dt;e.kx*=k;e.ky*=k;e.x=lim(e.x,20,Rug.W-20);e.y=lim(e.y,20,Rug.H-20);e.vx=vx;e.vy=vy;if(Math.abs(vx)>8)e.f=vx<0?-1:1;
    if(d<e.r+13&&e.hp>0)hurt(e.dm)}
  G.foes=F.filter(e=>e.hp>0)}
function shots(dt){const M=G.me;G.shots=G.shots.filter(s=>{s.t+=dt;if(s.k==='lob'){const q=s.t/s.l;s.x=s.x0+(s.x1-s.x0)*q;s.y=s.y0+(s.y1-s.y0)*q;s.z=Math.sin(Math.min(1,q)*Math.PI)*60;if(q>=1){boom(s.x,s.y,s.R,s.d,s.crit);return false}return true}
    if(s.back!=null&&s.t>s.back){if(!s.turn){s.turn=1;s.hit.clear()}const dx=M.x-s.x,dy=M.y-s.y,d=Math.hypot(dx,dy)||1;s.vx=dx/d*390;s.vy=dy/d*390;if(d<20)return false}
    if(s.re&&(s.q=(s.q||0)+dt)>s.re){s.q=0;s.hit.clear()}
    s.x+=s.vx*dt;s.y+=s.vy*dt;if(s.t>s.l||s.x<-30||s.y<-30||s.x>Rug.W+30||s.y>Rug.H+30)return false;
    if(s.foe){if((M.x-s.x)**2+(M.y-4-s.y)**2<(s.r+12)**2){hurt(s.d);return false}return true}
    for(const e of G.foes)if(e.hp>0&&!s.hit.has(e)&&(e.x-s.x)**2+(e.y-s.y)**2<(e.r+s.r)**2){s.hit.add(e);strike(e,s.d,s.x-s.vx*.05,s.y-s.vy*.05,s.kb,s.crit);if(s.n++>=s.pierce)return false}return true})}
/** One moment of the fight. */
function tick(dt){const M=G.me,w=WAVES[G.wave];G.time+=dt;G.shake=Math.max(0,G.shake-dt);M.hurt-=dt;
  if(G.hp>0){let l=Math.hypot(G.mx,G.my);const k=l>1?1/l:1,v=158*G.feet,e=1-Math.exp(-dt*14);M.vx+=(G.mx*k*v-M.vx)*e;M.vy+=(G.my*k*v-M.vy)*e;M.x=lim(M.x+M.vx*dt,26,Rug.W-26);M.y=lim(M.y+M.vy*dt,34,Rug.H-26);const s=Math.hypot(M.vx,M.vy);M.step+=s*dt*.075;M.go=s>12;if(Math.abs(M.vx)>10)M.f=M.vx<0?-1:1}
  if(!G.end){if(w[0]){G.left-=dt;if(G.left<=0){G.left=0;G.end=.001;for(const e of G.foes)fluff(e.x,e.y,5,WOOL[e.k]);G.foes=[];G.holes=[];G.shots=[];Snd.tone(523,.18,.05);setTimeout(()=>Snd.tone(784,.3,.05),130)}}else if(G.boss.hp<=0){G.end=.001;G.holes=[]}
    G.come-=dt;if(!G.end&&G.come<=0){G.come=w[1]*(.85+R()*.3);const ks=Object.keys(w[3]),sum=ks.reduce((n,k)=>n+w[3][k],0),n=G.foes.length>110?0:w[2];const bx=90+R()*(Rug.W-180),by=90+R()*(Rug.H-180);for(let i=0;i<n;i++){let q=R()*sum,k=ks[0];for(const z of ks){q-=w[3][z];if(q<=0){k=z;break}}let x=lim(bx+(R()-.5)*170,50,Rug.W-50),y=lim(by+(R()-.5)*130,50,Rug.H-50);if(Math.hypot(x-M.x,y-M.y)<130){x=lim(M.x+(x<M.x?-1:1)*(190+R()*60),50,Rug.W-50)}G.holes.push({x,y,t:.9+i*.07,k})}}
    G.tea-=dt;if(G.tea<=0){G.tea=4;const h=G.bag.heal();if(h&&G.hp<G.max){G.hp=Math.min(G.max,G.hp+h);num(M.x,M.y-34,'+'+h,'#a8e07c')}}
    for(const h of G.holes)h.t-=dt;G.holes=G.holes.filter(h=>h.t>0||(spawn(h.k,h.x,h.y),false));
    for(const a of G.arms)fire(a,dt)}
  pests(dt);shots(dt);
  const all=G.end>0;G.drops=G.drops.filter(b=>{b.t+=dt;const k=Math.exp(-dt*5);b.x=lim(b.x+b.vx*dt,8,Rug.W-8);b.y=lim(b.y+b.vy*dt,8,Rug.H-8);b.vx*=k;b.vy*=k;const dx=M.x-b.x,dy=M.y-b.y,d=Math.hypot(dx,dy);if(G.hp>0&&b.t>.25&&(all||d<78)){const v=all?900:420;b.x+=dx/d*Math.min(d,v*dt);b.y+=dy/d*Math.min(d,v*dt);if(d<16){G.money++;G.earned++;Snd.tone(880+R()*220,.05,.025,'sine',0,'btn');return false}}return true});
  for(const f of G.fx){f.t+=dt;if(f.vx!=null){const k=Math.exp(-dt*4);f.x+=f.vx*dt;f.y+=f.vy*dt;f.vx*=k;f.vy*=k}}G.fx=G.fx.filter(f=>f.t<f.l);for(const n of G.nums)n.t+=dt;G.nums=G.nums.filter(n=>n.t<.6);
  if(G.end>0){G.end+=dt;if(G.end>(w[0]?1.3:2.4))won()}else if(G.end<0){G.end-=dt;if(G.end<-1.3)lost()}}
function won(){G.best=Math.max(G.best,G.wave+1);if(G.wave>=WAVES.length-1){mem.wins=(mem.wins||0)+1;delete mem.run;keepRun();G.on='over';G.win=1;return}G.wave++;G.roll=0;G.money+=3+G.wave;stock();G.on='bag';putRun()}
function lost(){delete mem.run;keepRun();G.on='over';G.win=0}
