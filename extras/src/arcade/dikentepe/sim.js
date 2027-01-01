'use strict';
/* Quill Hill: the evening itself. Steps of 1/60 s; knows nothing of the screen. */
let G=null;const LV=()=>LEVEL[G.lv],HOOK={snd(){},ring(){},end(){},keep(){}};
const fx=[],FXM=420;function bit(k,x,y,vx,vy,life,a,b){let p=null;for(const q of fx)if(q.t<=0){p=q;break}if(!p){if(fx.length>=FXM)return;p={};fx.push(p)}p.k=k;p.x=x;p.y=y;p.vx=vx;p.vy=vy;p.t=p.life=life;p.a=a;p.b=b}
function fresh(lv,map=0){const L=LEVEL[lv];setMap(map);G={lv,map,n:1,m:L.m,a:L.a,run:false,won:false,over:false,B:[],C:[],Q:[],q:[],T:0,pops:0,lost:0,id:1,got:0};for(const p of fx)p.t=0}
function pack(){return{v:1,map:G.map||0,lv:G.lv,n:G.n,m:Math.round(G.m),a:G.a,won:G.won,pops:G.pops,lost:G.lost,c:G.C.map(c=>[c.k,Math.round(c.x),Math.round(c.y),c.up,c.aim,c.paid,Math.round(c.hx),Math.round(c.hy)])}}
function unpack(o){fresh(LEVEL[o.lv]?o.lv:1,MAPS[o.map]?o.map:0);G.n=o.n||1;G.m=o.m||0;G.a=o.a||1;G.won=!!o.won;G.pops=o.pops||0;G.lost=o.lost||0;for(const c of o.c||[])if(CREW[c[0]])G.C.push(mate(c[0],c[1],c[2],c[3],c[4],c[5],c[6],c[7]));tune()}
const mate=(k,x,y,up,aim,paid,hx,hy)=>({k,x,y,up:up||[0,0,0],aim:aim||0,paid:paid||0,cd:.2,f:x<W/2?1:-1,hop:0,an:0,fx:x,fy:y,hx:hx??x,hy:hy??y,pops:0,s:null});
/** What each one can do now, with the steps it took and the villages around it. */
function tune(){for(const c of G.C){const b=CREW[c.k],s={r:b.r,cd:b.cd,hit:b.hit,go:b.go,q:b.q||1,blast:b.blast||0,frz:b.frz||0,sp:b.sp||0,see:0,hot:0,goo:0,thaw:0,big:0,drum:1,look:0,forge:0,shop:1,pays:0};b.up.forEach((w,i)=>{for(let j=0;j<c.up[i];j++)w[j][3](s)});c.s=s}
  for(const c of G.C){if(c.k==='vil')continue;let d=1,near=0;for(const v of G.C)if(v.k==='vil'&&Math.hypot(v.x-c.x,v.y-c.y)<v.s.r+8){near=1;d=Math.min(d,v.s.drum);if(v.s.look)c.s.see=1;if(v.s.forge)c.s.hot=1}c.s.cd*=d;if(near)c.s.r*=1.1}}
const cheap=(x,y)=>{let k=1;for(const v of G.C)if(v.k==='vil'&&Math.hypot(v.x-x,v.y-y)<v.s.r+8)k=Math.min(k,v.s.shop);return k};
const price=(c,x,y)=>Math.round(c*LV().c*(x===undefined?1:cheap(x,y))/5)*5;
const canStand=(k,x,y)=>{const R=CREW[k].room;if(x<R*.8||y<R*.9||x>W-R*.8||y>H-R*.6)return false;if(offRoad(x,y)<PW+R*.72)return false;for(const s of STAND)if(Math.hypot(s[1]-x,(s[2]-y)*(s[0]==='pond'?1.15:1))<s[3]*(s[0]==='pond'?1:.8)+R*.8)return false;if(Math.hypot(812-x,262-y)<26+R*.8)return false;for(const c of G.C)if(Math.hypot(c.x-x,c.y-y)<(CREW[c.k].room+R)*.94)return false;return true};
function hire(k,x,y){const p=price(CREW[k].c,x,y);if(G.m<p||!canStand(k,x,y))return null;G.m-=p;const c=mate(k,x,y,null,0,p);G.C.push(c);tune();for(let i=0;i<9;i++){const a=i/9*TAU;bit('dust',x+Math.cos(a)*10,y+10+Math.sin(a)*5,Math.cos(a)*50,Math.sin(a)*26,.45,4,0)}HOOK.snd('put');if(ORDER.every(q=>G.C.some(c=>c.k===q)))Plus.hit('crew');if(!G.run)HOOK.keep();return c}
/** Two ways of the three may be walked: the third closes. */
const open=(c,i)=>c.up[i]<2&&(c.up[i]>0||c.up.filter(n=>n>0).length<2);
function teach(c,i){if(!open(c,i))return false;const p=price(CREW[c.k].up[i][c.up[i]][2],c.x,c.y);if(G.m<p)return false;G.m-=p;c.paid+=p;c.up[i]++;tune();for(let k=0;k<10;k++)bit('spark',c.x+(Math.random()-.5)*30,c.y+(Math.random()-.5)*20,(Math.random()-.5)*30,-40-Math.random()*40,.7,i,0);HOOK.snd('up');if(c.up.filter(n=>n>1).length>1)Plus.hit('top');if(!G.run)HOOK.keep();return true}
function leave(c){G.m+=Math.floor(c.paid*.7/5)*5;G.C.splice(G.C.indexOf(c),1);tune();HOOK.snd('sell');if(!G.run)HOOK.keep()}
function start(){if(G.run||G.over)return;HOOK.keep();G.run=true;G.T=0;G.q=[];for(const[k,n,gap,at,veil]of roundOf(G.n))for(let i=0;i<n;i++)G.q.push([at+i*gap,k,veil||0]);G.q.sort((a,b)=>a[0]-b[0]);HOOK.snd(KIND[G.q[G.q.length-1][1]].boss?'ship':'go');if(G.n>=30)Plus.hit('r30')}
function send(k,d,veil){const K=KIND[k],hp=K.hp?Math.round(K.hp*toughOf(G.n)):1,b={id:G.id++,k,d,hp,top:hp,veil,frz:0,slow:0,x:0,y:0,sway:Math.random()*6,hurt:0,part:0,gone:0};along(d,b);G.B.push(b);return b}
const worth=k=>{const K=KIND[k];return K.to.reduce((a,q)=>a+worth(q),1)};
function burst(b,kk){G.pops++;G.m+=1;Plus.hit('first');const K=KIND[kk];for(let i=0;i<(kk>6?16:6);i++){const a=Math.random()*TAU,v=50+Math.random()*110;bit('bit',b.x,b.y,Math.cos(a)*v,Math.sin(a)*v-30,.35+Math.random()*.25,kk,1.6+Math.random()*2.6)}bit('pop',b.x,b.y,0,0,.16,K.r*1.35,0);HOOK.snd('pop',kk)}
/** n layers off. Returns false when it only clinked. */
function prick(b,n,how,c){if(b.gone)return true;const K=KIND[b.k];if(K.foil&&how==='q'){HOOK.snd('tink');for(let i=0;i<2;i++)bit('clink',b.x,b.y,(Math.random()-.5)*120,-60*Math.random(),.25,0,0);return false}
  b.hurt=.08;if(K.hp){b.hp-=n;if(K.boss){const s=Math.floor((1-Math.max(0,b.hp)/b.top)*4);while(b.part<s&&b.part<3){b.part++;for(let i=0;i<5;i++)send(5,Math.max(0,b.d-12-i*13),0);send(6,Math.max(0,b.d-30),0);HOOK.snd('ship')}}if(b.hp>0){HOOK.snd('thud');return true}out(b,c);return true}
  while(n-->0&&!b.gone){const k=b.k;if(KIND[k].to.length===1){burst(b,k);if(c)c.pops++;b.k=k-1}else out(b,c)}return true}
function out(b,c){const K=KIND[b.k];burst(b,b.k);if(c)c.pops++;b.gone=1;if(K.boss){G.m+=400;Plus.hit('ship')}let i=0;for(const k of K.to){const q=send(k,Math.max(0,b.d-i*(K.boss?16:9)+(K.boss?30:0)),b.veil);q.frz=b.frz;q.slow=b.slow;i++}}
const seen=(b,s)=>!b.veil||s.see;
function pick(c,x,y){const s=c.s;let m=null,v=-1e9;for(const b of G.B){if(b.gone||b.d<4||!seen(b,s))continue;const q=Math.hypot(b.x-x,b.y-y);if(q>s.r+KIND[b.k].r*.4)continue;const a=c.k==='fly'?0:c.aim,w=a===0?b.d:a===1?-b.d:a===2?worth(b.k)*1e4+b.d:-q;if(w>v){v=w;m=b}}return m}
function shoot(c,x,y,a,s,sp=470,life){G.Q.push({j:0,x,y,vx:Math.cos(a)*sp,vy:Math.sin(a)*sp,t:life||s.r*1.35/sp+.06,go:s.go,hit:s.hit,how:s.hot?'h':'q',see:s.see,s,c,seen:[],a})}
function act(c,dt){const s=c.s;c.hop=Math.max(0,c.hop-dt*4.5);if(c.k==='vil')return;c.cd-=dt;
  if(c.k==='fly'){let tx=c.hx,ty=c.hy;if(c.aim===0){let m=null;for(const b of G.B)if(!b.gone&&b.d>0&&seen(b,s)&&!(KIND[b.k].foil&&!s.hot)&&(!m||b.d>m.d))m=b;tx=m?m.x:c.x;ty=m?m.y-8:c.y}else if(c.aim===1&&G.px!==undefined){tx=G.px;ty=G.py}const dx=tx-c.fx,dy=ty-c.fy,d=Math.hypot(dx,dy),v=Math.min(s.sp,d*3.2);if(d>1){c.fx+=dx/d*v*dt;c.fy+=dy/d*v*dt;if(Math.abs(dx)>6)c.f=dx>0?1:-1}c.an+=dt*26;
    if(c.cd<=0){const b=pick(c,c.fx,c.fy);if(b){c.cd=s.cd;const a=Math.atan2(b.y-c.fy,b.x-c.fx);for(let i=0;i<s.q;i++)shoot(c,c.fx,c.fy,a+(i-(s.q-1)/2)*.17,s,430);HOOK.snd('throw')}else c.cd=0}return}
  if(c.cd>0)return;const b=pick(c,c.x,c.y);if(!b){c.cd=0;return}c.cd=s.cd;c.hop=1;if(c.k!=='ice'&&Math.abs(b.x-c.x)>3)c.face=Math.atan2(b.y-c.y,b.x-c.x);
  if(c.k==='pip'){const L=Math.hypot(b.x-c.x,b.y-c.y)/500,o=along(b.frz>0?b.d:b.d+speed(b)*L,{}),a=Math.atan2(o.y-c.y,o.x-c.x);for(let i=0;i<s.q;i++)shoot(c,c.x,c.y,a+(i-(s.q-1)/2)*.2,s,500);HOOK.snd('throw')}
  if(c.k==='pin'){c.an+=.4;c.spin=1;for(let i=0;i<s.q;i++)shoot(c,c.x,c.y,c.an+i/s.q*TAU,s,360,s.r*1.1/360);HOOK.snd('throw')}
  if(c.k==='ket'){const T=.3+Math.hypot(b.x-c.x,b.y-c.y)/420,o=along(b.frz>0?b.d:b.d+speed(b)*T,{});G.Q.push({j:1,x:c.x,y:c.y,x0:c.x,y0:c.y,x1:o.x,y1:o.y,t:T,T,s,c});HOOK.snd('lob')}
  if(c.k==='ice'){let n=s.go;bit('frost',c.x,c.y,0,0,.5,s.r,0);HOOK.snd('ice');for(const q of G.B){if(n<=0)break;if(q.gone||Math.hypot(q.x-c.x,q.y-c.y)>s.r+8)continue;const K=KIND[q.k];if(K.boss)continue;n--;if(K.hp)q.slow=Math.max(q.slow,s.frz+.6);else{q.frz=Math.max(q.frz,s.frz);if(s.thaw)q.slow=Math.max(q.slow,s.frz+s.thaw)}if(s.hit)prick(q,1,'i',c)}}}
const speed=b=>KIND[b.k].v*1.12*LV().v*paceOf(G.n)*(b.slow>0?.5:1);
function splat(q){const s=q.s;bit('jam',q.x1,q.y1,0,0,.42,s.blast,s.goo?1:0);for(let i=0;i<9;i++){const a=Math.random()*TAU;bit('drop',q.x1,q.y1,Math.cos(a)*120,Math.sin(a)*90-60,.45,s.goo?1:0,2+Math.random()*2.4)}HOOK.snd('splat');let n=s.go;for(const b of G.B.slice()){if(n<=0)break;if(b.gone)continue;if(Math.hypot(b.x-q.x1,b.y-q.y1)>s.blast+KIND[b.k].r*.5)continue;n--;if(s.goo&&!KIND[b.k].boss)b.slow=Math.max(b.slow,s.goo);prick(b,KIND[b.k].hp&&s.big?s.hit+1:s.hit,'j',q.c)}}
function step(dt){for(const p of fx)if(p.t>0){p.t-=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;if(p.k==='bit'||p.k==='drop'||p.k==='clink')p.vy+=330*dt}
  if(G.run){G.T+=dt;while(G.q.length&&G.q[0][0]<=G.T){const q=G.q.shift();send(q[1],0,q[2]);if(KIND[q[1]].boss)HOOK.snd('ship')}}
  for(const b of G.B){if(b.gone)continue;b.hurt-=dt;if(b.frz>0){b.frz-=dt;continue}if(b.slow>0)b.slow-=dt;b.d+=speed(b)*dt;along(b.d,b);if(b.d>=END){b.gone=1;const a=Math.min(G.a,KIND[b.k].a);G.a-=a;G.lost+=a;HOOK.snd('bite');for(let i=0;i<Math.min(8,a);i++)bit('apple',W-26,206,(Math.random()-.5)*70,-90-Math.random()*60,.8,0,0);if(G.a<=0&&!G.over){G.over=true;G.run=false;HOOK.end(false)}}}
  for(const c of G.C)act(c,dt);
  for(const q of G.Q){q.t-=dt;if(q.j){const k=1-q.t/q.T;q.x=q.x0+(q.x1-q.x0)*k;q.y=q.y0+(q.y1-q.y0)*k;if(q.t<=0)splat(q);continue}q.x+=q.vx*dt;q.y+=q.vy*dt;if(q.t<=0)continue;for(let i=0,n=G.B.length;i<n;i++){const b=G.B[i];if(b.gone||b.veil&&!q.see)continue;const R=KIND[b.k].r+4,dx=b.x-q.x,dy=b.y-q.y;if(b.k===8?(dx*dx/3000+dy*dy/900>1):dx*dx+dy*dy>R*R)continue;if(q.seen.includes(b.id))continue;q.seen.push(b.id);if(!prick(b,q.hit,q.how,q.c)||--q.go<=0){q.t=0;break}}}
  let w=0;for(const q of G.Q)if(q.t>0)G.Q[w++]=q;G.Q.length=w;w=0;for(const b of G.B)if(!b.gone)G.B[w++]=b;G.B.length=w;
  if(G.run&&!G.q.length&&!G.B.length&&!G.over){G.run=false;const pay=95+Math.min(G.n,30)*10+G.C.reduce((a,c)=>a+(c.s.pays||0),0);G.m+=pay;G.got=pay;G.n++;if(G.n===11)Plus.hit('r10');if(G.n===21&&!G.won){G.won=true;if(!G.lost)Plus.hit('clean');HOOK.keep();HOOK.end(true)}else{HOOK.keep();HOOK.ring(pay)}}}
