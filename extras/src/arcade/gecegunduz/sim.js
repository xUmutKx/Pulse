/* All Hours: the house itself. No drawing in here, so a test can play it without a screen. */
const Sim=(()=>{
const HOUR=6,/* seconds of play in an hour at speed 1 */
 on=(r,h)=>{if(!r)return false;h=((h%24)+24)%24;return r[0]<=r[1]?h>=r[0]&&h<r[1]:h>=r[0]||h<r[1]},
 hash=n=>{let x=Math.imul(n^0x9e3779b9,0x85ebca6b);x^=x>>>13;x=Math.imul(x,0xc2b2ae35);return((x^x>>>16)>>>0)/4294967296},
 who=id=>WHO.find(w=>w.id===id);
const fresh=lv=>{const S={v:1,lv,T:8,money:[12000,9000,7200][lv],floors:2,permit:4,rooms:[],n:1,job:0,calm:0,short:{},due:null,fir:0,seen:{},log:[],made:0,paid:[]};
 put(S,'fuse',-1,0,1);put(S,'tap',-1,10,1);return S};
function put(S,k,f,x,now){const r={id:S.n++,k,f,x,ready:now?0:S.T+ROOMS[k].hrs,w:null,mood:60,wait:0,bad:0};S.rooms.push(r);return r}
const day=S=>Math.floor(S.T/24)+1,hr=S=>S.T%24,ready=(S,r)=>S.T>=r.ready,let_=S=>S.rooms.filter(r=>r.w),has=(S,k)=>S.rooms.filter(r=>r.k===k&&ready(S,r)).length;
const floorCost=S=>900+260*(S.floors-1);
/** Whether a room of this kind fits at storey f from column x on. Storey 0 is the street. */
function fits(S,k,f,x){const R=ROOMS[k],w=R.w;if(x<0||x+w>COLS||x<=STAIR&&x+w>LIFT)return false;
 if(f>=S.floors||f<LOW)return false;if(R.at==='up'&&f<1||R.at==='low'&&f>=0||R.at==='street'&&f!==0)return false;
 return!S.rooms.some(r=>r.f===f&&x<r.x+ROOMS[r.k].w&&x+w>r.x)}
const places=(S,k)=>{const l=[];for(let f=LOW;f<S.floors;f++)for(let x=0;x<COLS;x++)if(fits(S,k,f,x))l.push([f,x]);return l};
/* who hears whom: the rooms that share a wall, a floor or a ceiling */
const near=(S,r,w=ROOMS[r.k].w)=>S.rooms.filter(o=>o.id!==r.id&&(o.f===r.f?o.x+ROOMS[o.k].w===r.x||r.x+w===o.x:Math.abs(o.f-r.f)===1&&o.x<r.x+w&&o.x+ROOMS[o.k].w>r.x));
/** Loudness a person in room r would have to bear at hour h while in; [w] tries somebody else in it. */
function heard(S,r,h,w=r.w){if(!w||!on(w.in,h))return 0;let m=0;for(const o of near(S,r))if(o.w&&o.w.loud&&on(o.w.loud,h))m=Math.max(m,o.w.loud[2]);return m}
const noise=(S,r,w=r.w)=>{let n=0,hrs=0;for(let h=0;h<24;h++){const l=heard(S,r,h+.5,w);if(l){hrs++;n+=l*(r.k[0]==='f'&&(h>=22||h<7)?1.5:1)}}return[n,hrs]};
/* what the house draws at an hour; the evening and morning rush at the taps counts double */
function load(S,h,add){let p=1.5,w=0;const one=(R,x)=>{if(x&&!on(x.in,h)||R.open&&!on(R.open,h)||!x&&!R.open)return;const f=R.g==='flat';p+=R.pw*(f?h>=18&&h<24||h>=6&&h<8?1.3:h<6?.35:.8:1);w+=R.wt*(f?h>=6&&h<9||h>=19&&h<22?1.5:h>=23||h<5?.2:.7:1)};
 for(const r of S.rooms)if(ready(S,r))one(ROOMS[r.k],r.w);if(add)one(ROOMS[add.k],add.w);return[p,w]}
const caps=S=>{let p=0,w=0;for(const r of S.rooms)if(ready(S,r)){if(r.k==='fuse'||r.k==='power')p+=ROOMS[r.k].cap;if(r.k==='tap'||r.k==='pump')w+=ROOMS[r.k].cap}return[p,w]};
const MOTOR=S=>Math.min(3,has(S,'motor'));
/** Everything that bears on how somebody feels here: [words, points]. */
function feel(S,r,w=r.w){const l=[],q=w.want.includes('quiet'),[n,hrs]=noise(S,r,w);const add=(s,v)=>{if(v=Math.round(v))l.push([s,v])};
 if(n)add(t('Noise through the wall, '+hrs+' hours a day','Duvardan gürültü, günde '+hrs+' saat'),-Math.min(48,n*(q?3:1.5)));else if(q)add(WANT.quiet,14);
 for(const k of w.want){if(k==='high')add(WANT.high,r.f>=5?16:-10);if(k==='low')add(WANT.low,r.f<=3?12:-10);if(ROOMS[k]&&k!=='clean')add(WANT[k],has(S,k)?14:-10)}
 const dirt=let_(S).length-4-10*has(S,'clean');if(w.want.includes('clean'))add(WANT.clean,has(S,'clean')&&dirt<=0?14:-12);else if(dirt>0)add(t('Dust on the stairs','Merdivenler tozlu'),-Math.min(16,4+dirt*2));
 const lf=w.want.includes('lift')?2:1;if(r.f>2&&r.w){if(r.wait>4)add(t('Waits long for the lift','Asansörü çok bekliyor'),-Math.min(30,(r.wait-4)*4)*lf);else if(lf>1)add(WANT.lift,12)}
 let d=0;for(const h in S.short)if(S.T-S.short[h]<24&&on(w.in,+h+.5))d++;if(d)add(t('Lights and taps failed, '+d+' hours','Işık ve su kesildi, '+d+' saat'),-Math.min(45,9+d*6));
 return l}
const goal=(S,r,w=r.w)=>Math.max(0,Math.min(100,[66,60,55][S.lv]+feel(S,r,w).reduce((a,b)=>a+b[1],0)));
const rent=(S,r,w=r.w,m=r.mood)=>Math.round(w.rent*[.68,.6,.54][S.lv]*(.6+.8*m/100)/5)*5;
/** Three who answered the notice for this room; others every morning. */
function offers(S,r){const d=Math.floor((S.T-7)/24),l=WHO.filter(w=>w.k===r.k).map((w,i)=>({w,o:hash(d*131+r.id*17+i*7)+(S.rooms.some(q=>q.w&&q.w.id===w.id)?2:0)})).sort((a,b)=>a.o-b.o).slice(0,3).map(q=>q.w);
 // the landlady's third wish must not hang on luck
 const J=JOBS[S.job];if(J&&J.id==='shift'&&l.length&&!l.some(w=>on(w.in,2)&&!on(w.in,14))){const n=WHO.find(w=>w.k===r.k&&on(w.in,2)&&!on(w.in,14)&&!S.rooms.some(q=>q.w&&q.w.id===w.id));if(n)l[2]=n}return l}
const say=(S,k,a)=>{S.ev.push([k,a])};
const act={
 build(S,k,f,x){const R=ROOMS[k];if(S.money<R.cost||!fits(S,k,f,x))return null;S.money-=R.cost;const r=put(S,k,f,x);say(S,'build',r);return r},
 floor(S){const c=floorCost(S);if(S.due!=null||S.floors>=S.permit||S.money<c)return false;S.money-=c;S.due=S.T+4;say(S,'crane');return true},
 rent(S,r,w){r.w=w;r.mood=60;r.bad=0;r.wait=0;r.since=S.T;say(S,'let',r);Crowd.move(S,r)},
 out(S,r){r.w=null;Crowd.gone(r.id)},
 raze(S,r){S.rooms.splice(S.rooms.indexOf(r),1);Crowd.gone(r.id);S.money+=Math.round(ROOMS[r.k].cost*.4)}};
function hourly(S){const h=Math.floor(hr(S)),[p,w]=load(S,h+.5),[P,Q]=caps(S);S.dark=p>P+.01;S.dry=w>Q+.01;if(S.dark||S.dry){if(!S.cut)say(S,S.dark?'dark':'dry');S.cut=1;S.short[h]=S.T;S.bad=1}else S.cut=0;
 for(const r of S.rooms)if(r.w){const g=goal(S,r);r.goal=g;r.mood+=Math.max(-3,Math.min(3,g-r.mood));if(r.mood<22){if(!r.bad)say(S,'angry',r);if(++r.bad>20){say(S,'left',r);act.out(S,r)}}else r.bad=0}
 if(h===8){let m=0,u=0;for(const r of S.rooms)if(ready(S,r)){if(r.w&&S.T-(r.since||0)>6){r.last=rent(S,r);m+=r.last}u+=ROOMS[r.k].up||0;if(ROOMS[r.k].open){m+=Math.round(r.till||0);r.last=Math.round(r.till||0);r.till=0}}u+=S.floors*15;S.money+=m-u;S.paid.push(m-u);if(S.paid.length>14)S.paid.shift();say(S,'pay',[m,u])}
 if(h===0){S.calm=S.bad?0:S.calm+1;S.bad=0}}
/* ---- people: everybody who comes, goes, waits for the lift or sits at the tea house ---- */
const Crowd={l:[],id:1,cars:null,
 reset(S){Crowd.l=[];Crowd.lift={y:0,to:null,hold:0,in:[],dir:1};for(const r of S.rooms)if(r.w)Crowd.move(S,r,1)},
 move(S,r,still){for(let i=0;i<r.w.p;i++){const j=hash(r.id*31+i*7),p={id:Crowd.id++,r:r.id,i,off:(j-.5)*1.1,lunch:12+j*1.2,shop:17.6+hash(r.id+i*3)*2.2,side:j<.5?-1:1,look:Math.floor(hash(r.id*5+i)*97),x:0,f:0,y:0,at:'out',path:[],w:0};p.x=edge(p.side);Crowd.l.push(p);if(still&&on(r.w.in,hr(S)-p.off))seat(S,p,r)}},
 gone(id){for(const p of Crowd.l)if(p.r===id){p.r=0}},
 guest(S,shop){const s=Math.random()<.5?-1:1,p={id:Crowd.id++,r:0,guest:shop.id,i:0,off:0,side:s,look:Math.floor(Math.random()*97),x:edge(s),f:0,y:0,at:'out',path:[],w:0,stay:0};Crowd.l.push(p)}};
const edge=s=>s<0?-150:COLS*CELL+150;
const spotIn=(S,p,r)=>{const w=ROOMS[r.k].w*CELL;return r.x*CELL+18+(w-36)*((p.i+.5+hash(p.id)*.3)/Math.max(1,r.w?r.w.p:4))%(w-20)};
function seat(S,p,r){p.at='r'+r.id;p.f=p.y=r.f;p.x=spotIn(S,p,r);p.path=[]}
const LX=LIFT*CELL+CELL/2,SX=STAIR*CELL+CELL/2;
function route(p,f,x,at){const P=[];if(p.f!==f){const up=Math.abs(f-p.f);if(up<=2){P.push(['x',SX],['stair',f],['x',x])}else P.push(['x',LX+(p.id%2?25+p.id%5*3:-26-p.id%5*5)],['lift',f],['x',x])}else P.push(['x',x]);p.path=P;p.going=at}
function want(S,p){const h=hr(S);if(p.guest){if(p.stay>0)return'r'+p.guest;return p.stay<0?'out':'r'+p.guest}const r=S.rooms.find(q=>q.id===p.r);if(!r||!r.w)return'out';const inn=on(r.w.in,h-p.off);
 const off=r.k[0]==='o';if(inn&&off&&h>=p.lunch&&h<p.lunch+.8){const s=S.rooms.find(q=>q.k==='tea'&&ready(S,q));if(s)return'r'+s.id}
 if(inn&&!off&&h>=p.shop&&h<p.shop+.6&&p.i===0){const s=S.rooms.filter(q=>(q.k==='grocer'||q.k==='barber')&&ready(S,q));if(s.length)return'r'+s[(day(S)+p.id)%s.length].id}
 return inn?'r'+r.id:'out'}
function people(S,dt){const L=Crowd.lift,V=78;
 for(let i=Crowd.l.length-1;i>=0;i--){const p=Crowd.l[i];
  if(!p.path.length){const g=want(S,p);if(g!==p.at){if(g==='out')route(p,0,edge(p.side),'out');else{const r=S.rooms.find(q=>'r'+q.id===g);if(r)route(p,r.f,spotIn(S,p,r),g);else if(p.guest){p.stay=-1}}}
   else if(p.at==='out'&&(!p.r)){Crowd.l.splice(i,1);continue}
   else if(p.guest&&p.at!=='out'&&p.stay>0){p.stay-=dt;if(p.stay<=0)p.stay=-1}continue}
  const s=p.path[0];
  if(s[0]==='x'){const d=s[1]-p.x,m=V*dt;p.dir=d<0?-1:1;if(Math.abs(d)<=m){p.x=s[1];p.path.shift()}else p.x+=Math.sign(d)*m;p.walk=(p.walk||0)+m}
  else if(s[0]==='stair'){const d=s[1]-p.y,m=.85*dt;p.walk=(p.walk||0)+50*dt;if(Math.abs(d)<=m){p.y=p.f=s[1];p.path.shift()}else p.y+=Math.sign(d)*m}
  else if(s[0]==='lift'&&!p.ride){p.q=1;p.w+=dt}
  if(!p.path.length){p.at=p.going;p.walk=0;const r=S.rooms.find(q=>'r'+q.id===p.at);if(r&&ROOMS[r.k].open){r.till=(r.till||0)+ROOMS[r.k].pay*(p.guest?1:1.6);if(p.guest)p.stay=5+hash(p.id)*8;S.ev&&say(S,'sale',r)}
   const own=S.rooms.find(q=>q.id===p.r);if(own&&own.w&&p.w>0){own.wait+=(p.w-own.wait)*.25;p.w=0}}}
 // the lift: goes on the way it goes as long as somebody wants something there
 const v=(2.3+1.2*MOTOR(S))*dt*(S.dark?.45:1),cap=6+5*MOTOR(S);if(L.hold>0){L.hold-=dt;return}
 const calls=Crowd.l.filter(p=>p.q&&!p.ride).map(p=>p.f),stops=L.in.map(p=>p.path[0][1]),room=L.in.length<cap,all=room?stops.concat(calls):stops;
 if(!all.length){if(Math.abs(L.y)>.01&&hr(S)>6&&hr(S)<10){L.y+=Math.sign(-L.y)*Math.min(v,Math.abs(L.y))}return}
 let to=all.filter(f=>(f-L.y)*L.dir>=-.001);if(!to.length){L.dir*=-1;to=all.filter(f=>(f-L.y)*L.dir>=-.001)}const g=L.dir>0?Math.min(...to):Math.max(...to),d=g-L.y;
 if(Math.abs(d)<=v){L.y=g;let n=0;for(const p of L.in.slice())if(p.path[0][1]===g){L.in.splice(L.in.indexOf(p),1);p.ride=0;p.f=p.y=g;p.path.shift();n++}
  for(const p of Crowd.l)if(p.q&&!p.ride&&p.f===g&&L.in.length<cap){p.ride=1;p.q=0;L.in.push(p);n++}L.hold=n?.4:0;if(n)say(S,'ding',g);if(!n)L.dir*=-1}
 else L.y+=Math.sign(d)*v;for(let i=0;i<L.in.length;i++){const p=L.in[i];p.y=L.y;p.x=LX+((i%4)-1.5)*7}}
function step(S,dt){const a=Math.floor(S.T);S.T+=dt/HOUR;S.ev=S.ev||[];if(Math.floor(S.T)!==a)hourly(S);
 for(const r of S.rooms)if(r.ready&&!r.ok&&ready(S,r)){r.ok=1;say(S,'done',r)}
 if(S.due!=null&&S.T>=S.due){S.due=null;S.floors++;say(S,'floor')}
 const h=hr(S);for(const r of S.rooms)if(ROOMS[r.k].open&&ready(S,r)&&on(ROOMS[r.k].open,h)&&Math.random()<dt*(r.k==='tea'?.085:.06)*(h>11&&h<14||h>17&&h<20?1.5:1))Crowd.guest(S,r);
 people(S,dt);
 const J=JOBS[S.job];if(J){const[n,m]=J.now(S);if(n>=m){S.money+=J.give;if(J.permit)S.permit=Math.max(S.permit,J.permit);S.job++;if(J.id==='top')S.fir=1;say(S,'job',J)}}}
const save=S=>JSON.stringify({...S,ev:undefined,rooms:S.rooms.map(r=>({...r,w:r.w?r.w.id:null}))}),
 load_=s=>{const S=JSON.parse(s);S.rooms=S.rooms.filter(r=>ROOMS[r.k]);for(const r of S.rooms)r.w=r.w?who(r.w)||null:null;S.ev=[];S.short=S.short||{};return S};
return{HOUR,on,hash,who,fresh,day,hr,ready,let:let_,has,floorCost,fits,places,near,heard,noise,load,caps,feel,goal,rent,offers,act,step,Crowd,save,read:load_,MOTOR,LX,SX}})();
