'use strict';
/* Nar: what happens. Sixty steps a second; step(G,k) changes G by one step for the keys k and gives back nothing. Draws nothing, sounds only through EV. */
const GR=880/3600,JV=285/60,RUN=108/60,FALL=265/60,DIFF=[{hp:7,sp:.75},{hp:5,sp:1},{hp:3,sp:1.2}];
let GRID=null;const gridOf=()=>{if(!GRID){GRID=[];for(const r of MAP)for(const c of r)GRID.push(c)}return GRID};
const cell=(x,y)=>x<0||x>=LW?'#':y<0||y>=LH?' ':gridOf()[y*LW+x];
const hard=(G,x,y,era=G.era)=>{const c=cell(x,y);return c==='#'||c==='o'&&era===0||c==='n'&&era===1||G.boss&&G.boss.on&&!G.boss.dead&&x===187&&y<12&&y>1};
const over1=(G,x,y,era=G.era)=>{const c=cell(x,y);return c==='-'||c==='='&&era===0||c==='~'&&era===1||c==='t'&&era===1&&G.tree};
const boxHit=(a,b)=>Math.abs(a.x-b.x)*2<a.w+b.w&&Math.abs(a.y-b.y)*2<a.h+b.h;
const PW_=10,PH_=18;
/** The middle of a thing and its size. */
const SIZE={guard:[14,20],archer:[14,20],moth:[16,10],lan:[16,18],paper:[14,48],boss:[36,54],soil:[24,14],tea:[40,34],hook:[14,14],gate:[20,48],coin:[18,18]};
const boxOf=e=>{const s=SIZE[e.k];return{x:e.x,y:e.k==='lan'||e.k==='moth'?e.y+(e.dy||0):e.y-s[1]/2-(e.up||0),w:s[0],h:s[1]}};
const pBox=p=>({x:p.x,y:p.y-PH_/2,w:PW_,h:PH_});
function spawn(G){G.ents=ENTS.map((e,i)=>({...e,i,x0:e.x,hp:e.k==='boss'?12:1,f:-1,tm:(i*37)%60,wind:0,dy:0,cool:0,gone:(e.k==='paper'||e.k==='coin')&&G.open[i]?1:0}));G.shots=[];G.boss=G.ents.find(e=>e.k==='boss')||{on:0,dead:0,x:0,y:0};G.boss.on=0;G.boss.f=-1;G.boss.act='wait'}
function fresh(lv,at){const st=at&&at.st||1;build(st);GRID=null;const G={lv,st,n:0,era:0,tree:0,coin:0,open:{},got:{},cp:{x:24,y:13*T,era:0},time:0,falls:0,won:0,told:0};Object.assign(G,at||{});if(st>1)G.coin=1;G.p={x:G.cp.x,y:G.cp.y,vx:0,vy:0,f:1,gr:1,coy:0,buf:0,held:0,sl:0,sc:0,ring:0,inv:0,hp:DIFF[lv].hp,dead:0,an:0,sx:G.cp.x,sy:G.cp.y,se:G.cp.era,stop:0,hitn:0};G.era=G.cp.era;spawn(G);return G}
const WY=264;
let EV=()=>{};
const overlap=(G,era)=>{const p=G.p,x0=Math.floor((p.x-PW_/2+.01)/T),x1=Math.floor((p.x+PW_/2-.01)/T),y0=Math.floor((p.y-PH_+.01)/T),y1=Math.floor((p.y-.01)/T);for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++)if(hard(G,x,y,era))return true;return false};
function turn(G,forced){const p=G.p;if(overlap(G,G.era^1)){if(!forced){EV('no',p.x,p.y-10);return false}for(const d of[0,-8,8,-16,16,-24,24]){const x=p.x;p.x+=d;if(!overlap(G,G.era^1))break;p.x=x}}G.era^=1;EV('turn',p.x,p.y-10,forced);return true}
function hurt(G,dir,n=1){const p=G.p;if(p.inv>0||p.dead||G.won)return;p.hang=null;p.fly=0;p.hp-=n;p.inv=80;p.vy=-2.6;p.vx=dir*2.2;p.hitn=14;p.sl=0;p.stop=4;EV('hurt',p.x,p.y-9);if(p.hp<=0){p.dead=1;G.falls++;EV('dead',p.x,p.y-9)}}
function fell(G){const p=G.p;if(p.dead)return;p.hang=null;p.fly=0;p.inv=0;EV('splash',p.x,WY);p.hp--;if(p.hp<=0){p.dead=1;G.falls++;EV('dead',p.x,p.y-9);return}p.x=p.sx;p.y=p.sy;p.vx=p.vy=0;p.inv=70;p.ring=0;if(G.era!==p.se){G.era=p.se;EV('turn',p.x,p.y-10,1)}EV('back',p.x,p.y-10)}
function rise(G){const c=G.cp;G.p=Object.assign(G.p,{hang:null,fly:0,x:c.x,y:c.y,vx:0,vy:0,hp:DIFF[G.lv].hp,dead:0,inv:50,sx:c.x,sy:c.y,se:c.era,sl:0,ring:0,buf:0,hitn:0,stop:0});G.era=c.era;spawn(G);EV('rise',c.x,c.y)}
function moveX(G,o,w,h,dx){const e=.01;o.x+=dx;const y0=Math.floor((o.y-h+e)/T),y1=Math.floor((o.y-e)/T);if(dx>0){const c=Math.floor((o.x+w/2)/T);for(let y=y0;y<=y1;y++)if(hard(G,c,y)){o.x=c*T-w/2-e;return true}}else if(dx<0){const c=Math.floor((o.x-w/2)/T);for(let y=y0;y<=y1;y++)if(hard(G,c,y)){o.x=(c+1)*T+w/2+e;return true}}return false}
function moveY(G,o,w,h,dy){const e=.01,x0=Math.floor((o.x-w/2+e)/T),x1=Math.floor((o.x+w/2-e)/T),was=o.y;o.y+=dy;if(dy>=0){const c=Math.floor(o.y/T);for(let x=x0;x<=x1;x++)if(hard(G,x,c)||over1(G,x,c)&&was<=c*T+.02){o.y=c*T;return true}}else{const c=Math.floor((o.y-h)/T);for(let x=x0;x<=x1;x++)if(hard(G,x,c)){/* a head that only touches the corner slides past it */for(const q of[4,-4]){const a=Math.floor((o.x+q-w/2)/T),z=Math.floor((o.x+q+w/2)/T);let ok=1;for(let X=a;X<=z;X++)if(hard(G,X,c))ok=0;if(ok){o.x+=q;return false}}o.y=(c+1)*T+h;return true}}return false}
/** k: l r held, j jump held, jp jump pressed, s cut pressed, x turn pressed, d down */
let step=function(G,k){const p=G.p;G.n++;if(!G.won)G.time++;
  if(p.stop>0){p.stop--;if(k.jp)p.buf=9;if(k.s)p.sq=6;if(k.x)p.xq=6;return}
  if(p.dead){p.dead++;if(p.dead>55)rise(G);return}
  if(p.sq>0){p.sq--;if(p.sc<=0){k={...k,s:1};p.sq=0}}if(p.xq>0){p.xq=0;k={...k,x:1}}
  if(p.inv>0)p.inv--;if(p.sc>0)p.sc--;if(p.sl>0)p.sl--;p.an++;
  const d=(k.r?1:0)-(k.l?1:0);
  if(k.s&&!p.gr&&!p.hang&&p.sc<=0&&p.hitn<=0){let h=null,m=62;for(const e of G.ents)if(e.k==='hook'&&(e.era===2||e.era===G.era)&&e.i!==p.left){const q=Math.hypot(p.x-e.x,p.y-9-e.y);if(q<m){m=q;h=e}}
    if(h){const L=Math.max(30,m),a=Math.atan2(p.x-h.x,p.y-9-h.y);p.hang={i:h.i,x:h.x,y:h.y,era:h.era,L,a,w:(p.vx*Math.cos(a)-p.vy*Math.sin(a))/L};p.sc=17;p.sl=0;p.ring=0;p.fly=0;EV('hang',h.x,h.y)}}
  if(p.hang){const h=p.hang;if(k.x&&G.coin)turn(G);
    if(k.jp||h.era!==2&&h.era!==G.era){p.vx=h.L*h.w*Math.cos(h.a)*1.2;p.vy=-h.L*h.w*Math.sin(h.a)-(k.jp?3.4:0);p.held=0;p.left=h.i;p.hang=null;p.fly=90;p.buf=0;EV('jump',p.x,p.y)}
    else{h.w+=-GR/h.L*Math.sin(h.a)+d*.0022*(Math.cos(h.a)>0?1:0);h.w*=.996;h.a+=h.w;const x=h.x+h.L*Math.sin(h.a),y=h.y+h.L*Math.cos(h.a)+9;p.vx=x-p.x;p.vy=y-p.y;p.x=x;p.y=y;p.gr=0;if(d)p.f=d;
      if(overlap(G,G.era)){p.x-=p.vx;p.y-=p.vy;p.hang=null;p.left=h.i;p.vx=p.vy=0}}
    seedsAndThings(G,pBox(p));for(const e of G.ents)if(!e.gone)live(G,e);shotsGo(G);return}
  if(p.gr){p.fly=0;p.left=-1}else if(p.fly>0)p.fly--;
  if(p.hitn>0)p.hitn--;else if(p.fly>0){if(d){p.f=d;if(Math.sign(p.vx)!==d||Math.abs(p.vx)<RUN)p.vx+=d*.14}}else{const a=p.gr?.28:.2;if(d){p.vx+=d*a;if(Math.abs(p.vx)>RUN)p.vx=Math.sign(p.vx)*Math.max(RUN,Math.abs(p.vx)-.3);if(Math.sign(p.vx)!==d)p.vx+=d*.2;if(p.sl<5)p.f=d}else p.vx=Math.abs(p.vx)<.25?0:p.vx-Math.sign(p.vx)*(p.gr?.3:.12)}
  // jump
  if(k.jp)p.buf=9;else if(p.buf>0)p.buf--;if(p.gr){p.coy=7;p.ring=0}else if(p.coy>0)p.coy--;
  if(p.buf>0&&(p.coy>0||p.ring)){const r=p.coy<=0;p.vy=-JV;p.buf=0;p.coy=0;p.gr=0;p.held=1;if(r){p.ring=0;EV('ringjump',p.x,p.y)}else EV('jump',p.x,p.y)}
  if(!k.j&&p.held&&p.vy<-1.6){p.vy=-1.6;p.held=0}if(p.vy>=0)p.held=0;
  p.vy=Math.min(FALL,p.vy+GR*(Math.abs(p.vy)<.7&&k.j?.55:1));
  if(k.d&&p.gr&&!hard(G,Math.floor(p.x/T),Math.floor((p.y+1)/T)))p.y+=1.5;
  if(moveX(G,p,PW_,PH_,p.vx))p.vx=0;const wasG=p.gr;if(moveY(G,p,PW_,PH_,p.vy)){if(p.vy>0){p.gr=1;if(!wasG&&p.vy>2.5)EV('land',p.x,p.y)}p.vy=0}else p.gr=0;
  if(k.x&&G.coin)turn(G);
  // where one is put back after a fall: firm ground in this night, not by the edge, not by thorns
  if(p.gr&&G.n%6===0){const c=Math.floor(p.x/T),r=Math.floor((p.y+1)/T);if([-1,0,1].every(q=>cell(c+q,r)==='#'&&cell(c+q,r-1)!=='s')){p.sx=c*T+8;p.sy=r*T;p.se=G.era}}
  if(p.y>WY+22)return fell(G);
  for(const q of[-4,4])if(cell(Math.floor((p.x+q)/T),Math.floor((p.y-3)/T))==='s')hurt(G,-p.f);
  // cut
  if(k.s&&p.sc<=0&&p.hitn<=0){p.sl=13;p.sc=17;p.cut={};p.sn=(p.sn||0)+1;EV('cut',p.x,p.y)}
  if(p.sl>4){const hb={x:p.x+p.f*13,y:p.y-10,w:28,h:30};for(const e of G.ents){if(e.gone||p.cut[e.i]||e.era!==2&&e.era!==G.era)continue;if(!['guard','archer','moth','lan','paper','boss','soil'].includes(e.k))continue;const b=boxOf(e);if(e.k==='lan'){if(e.cool>0)continue;b.w+=4;b.h+=6}if(!boxHit(hb,b))continue;p.cut[e.i]=1;struck(G,e,b)}
    for(const s of G.shots)if(!s.gone&&s.era===G.era&&s.k!=='wave'&&boxHit(hb,{x:s.x,y:s.y,w:10,h:10})){s.gone=1;ring(G);EV('clink',s.x,s.y)}}
  if(GOAL&&!G.won&&p.x>GOAL&&p.gr){G.won=1;EV('clear',p.x,p.y-20)}
  seedsAndThings(G,pBox(p));for(const e of G.ents)if(!e.gone)live(G,e);shotsGo(G)}
function ring(G){const p=G.p;if(!p.gr){p.ring=1;p.vy=Math.min(p.vy,-1.3)}p.stop=3}
function struck(G,e,b){if(e.k==='soil'){if(G.era===0&&!G.tree){G.tree=1;EV('plant',e.x,e.y-10)}return}
  if(e.k==='paper'){e.gone=1;G.open[e.i]=1;EV('rip',e.x,b.y);return}
  ring(G);if(e.k==='lan'){e.cool=50;EV('ring',b.x,b.y);return}
  if(e.k==='boss'){if(!e.on||e.dead)return;if(e.cool>0){EV('clink',b.x,b.y);return}e.hp--;e.fl=8;e.cool=34;e.row=(e.row||0)+1;EV('thud',G.p.x+G.p.f*16,G.p.y-16);if(e.hp<=0){e.dead=1;G.won=1;G.shots=[];EV('bossdown',e.x,e.y-28)}else if(e.hp===8||e.hp===4)e.next='bell';return}
  e.gone=1;EV(e.k==='moth'?'poof':'down',b.x,b.y,e.k);if(e.k==='moth'){e.gone=0;e.cool=110}}
function seedsAndThings(G,pb){for(let i=0;i<SEEDS.length;i++){const s=SEEDS[i];if(!G.got[i]&&(s.era===2||s.era===G.era)&&boxHit(pb,{x:s.x,y:s.y,w:16,h:16})){G.got[i]=1;EV('seed',s.x,s.y)}}}
const near=(G,e,d)=>Math.abs(G.p.x-e.x)<d;
function live(G,e){const p=G.p,sp=DIFF[G.lv].sp,here=e.era===2||e.era===G.era;e.tm++;if(e.fl>0)e.fl--;
  if(e.k==='lan'||e.k==='moth'){if(e.cool>0)e.cool--;e.dy=e.k==='moth'?Math.sin(e.tm*.045)*7:0;if(e.k==='moth'&&here&&e.cool<=0&&boxHit(pBox(p),{...boxOf(e),w:9,h:6}))hurt(G,p.x<e.x?-1:1);return}
  if(!here||e.k==='hook')return;const b=boxOf(e);
  if(e.k==='gate'){const on=boxHit(pBox(p),{...b,w:6});if(on&&!e.in){turn(G,1);e.in=1}else if(!near(G,e,26))e.in=0;return}
  if(e.k==='coin'){if(boxHit(pBox(p),b)){e.gone=1;G.coin=1;G.open[e.i]=1;EV('coin',e.x,e.y-10)}return}
  if(e.k==='tea'){if(G.cp.i!==e.i&&p.gr&&boxHit(pBox(p),b)){G.cp={x:e.x-6,y:e.y,era:G.era,i:e.i};p.hp=DIFF[G.lv].hp;EV('tea',e.x,e.y-20,e.i)}return}
  if(e.k==='guard'){if(e.wind>0){e.wind--;if(e.wind<12&&e.wind>2&&boxHit(pBox(p),{x:e.x+e.f*15,y:e.y-9,w:22,h:16}))hurt(G,e.f);if(e.wind===12)EV('swing',e.x,e.y);return}
    if(near(G,e,38)&&Math.abs(p.y-e.y)<26&&e.cool<=0){e.f=p.x<e.x?-1:1;e.wind=46/sp|0;e.cool=e.wind+55;return}if(e.cool>0)e.cool--;e.x+=e.f*.4*sp;const r=e.z||e.x0/T+3;if(e.x<(e.a||0)*T+8)e.f=1;if(e.x>r*T+8)e.f=-1;return}
  if(e.k==='archer'){e.f=p.x<e.x?-1:1;if(e.cool>0)e.cool--;if(e.wind>0){if(--e.wind===8){G.shots.push({k:'arrow',x:e.x+e.f*10,y:e.y-11,vx:e.f*1.55*sp,vy:0,era:G.era,n:0});EV('bow',e.x,e.y)}return}if(near(G,e,150)&&Math.abs(p.y-e.y)<70&&e.cool<=0){e.wind=50;e.cool=150/sp|0}return}
  if(e.k==='boss')boss(G,e,sp)}
/* The drummer: his drum is heard only in the night he strikes it in. */
function boss(G,e,sp){const p=G.p;if(e.dead){e.dead++;return}if(!e.on){if(p.x>ARENA.a+40&&p.gr){e.on=1;e.act='bow';e.t=80;EV('boss',e.x,e.y)}return}
  if(e.cool>0)e.cool--;e.t--;const rage=e.hp<=4?1.25:1,go=(a,t_)=>{e.act=a;e.t=t_/(sp*rage)|0;e.t0=e.t};
  if(e.act==='bow'){if(e.t<=0)go('walk',50);return}
  if(e.row>=3&&(e.act==='walk'||e.act==='sit'||e.act==='drum'&&e.t>12)&&!e.next){e.row=0;e.away=1;go('hop',26);return}
  if(e.act==='walk'){e.f=p.x<e.x?-1:1;if(!near(G,e,46))e.x+=e.f*.5*sp;if(e.t<=0){if(e.next){go('bell',60);e.next=0;return}e.c=(e.c||0)+1;const l=['drum','hop','drum','lamps'];go(l[e.c%4],l[e.c%4]==='hop'?34:48)}return}
  if(e.act==='drum'){if(e.t===10){for(const d of[-1,1])G.shots.push({k:'wave',x:e.x+d*20,y:e.y,vx:d*1.5*sp*rage,vy:0,era:G.era,n:0});EV('drum',e.x,e.y)}if(e.t<=0)go('walk',e.hp<=8&&e.c%2?34:64);return}
  if(e.act==='lamps'){if(e.t===12)for(const v of[.55,1.15,1.8]){G.shots.push({k:'lamp',x:e.x,y:e.y-44,vx:e.f*v,vy:-3.6,era:G.era,n:0})}if(e.t===12)EV('throw',e.x,e.y);if(e.t<=0)go('walk',70);return}
  if(e.act==='hop'){if(e.t<=0){e.act='air';e.up=0;e.uv=4.1;e.hx=e.away?(e.x<(ARENA.a+ARENA.z)/2?2.2:-2.2):Math.max(-2.3,Math.min(2.3,(p.x-e.x)/62));e.away=0;EV('hop',e.x,e.y)}return}
  if(e.act==='air'){e.up+=e.uv;e.uv-=.14;e.x=Math.max(ARENA.a+26,Math.min(ARENA.z-26,e.x+e.hx));if(e.up<=0){e.up=0;go('sit',46);EV('stomp',e.x,e.y);for(const d of[-1,1])G.shots.push({k:'wave',x:e.x+d*20,y:e.y,vx:d*1.3*sp,vy:0,era:G.era,n:0,z:34})}}
  else if(e.act==='sit'){if(e.t<=0)go('walk',44)}
  else if(e.act==='bell'){if(e.t===14)turn(G,1);if(e.t<=0)go('walk',40)}
  e.x=Math.max(ARENA.a+26,Math.min(ARENA.z-26,e.x));
  const b=boxOf(e);if(e.act==='air'&&boxHit(pBox(p),{...b,w:26,h:40}))hurt(G,p.x<e.x?-1:1)}
function shotsGo(G){const p=G.p;let dead=0;for(const s of G.shots){if(s.gone){dead=1;continue}if(s.era!==G.era)continue;s.n++;s.x+=s.vx;s.y+=s.vy;
    if(s.k==='lamp'){s.vy+=.11;if(s.vy>0&&hard(G,Math.floor(s.x/T),Math.floor(s.y/T))){s.k='fire';s.vx=s.vy=0;s.y=Math.floor(s.y/T)*T;s.n=0;EV('crash',s.x,s.y)}}else if(s.k==='fire'){if(s.n>90)s.gone=1}else if(s.k==='wave'){if(s.n>(s.z||150)||!hard(G,Math.floor(s.x/T),Math.floor((s.y+2)/T))||hard(G,Math.floor(s.x/T),Math.floor((s.y-4)/T)))s.gone=1}else if(s.n>170||hard(G,Math.floor(s.x/T),Math.floor(s.y/T)))s.gone=1;
    const b=s.k==='wave'?{x:s.x,y:s.y-6,w:8,h:11}:s.k==='fire'?{x:s.x,y:s.y-5,w:9,h:9}:{x:s.x,y:s.y,w:8,h:s.k==='arrow'?4:9};if(!s.gone&&boxHit(pBox(p),b)){hurt(G,Math.sign(p.x-s.x)||1);if(s.k==='arrow'||s.k==='lamp')s.gone=1}}
  if(dead)G.shots=G.shots.filter(s=>!s.gone)}
