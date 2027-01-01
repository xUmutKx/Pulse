/* One season on one field: soundings, drilling, pressure, trucks, tankers and two buyers. S is plain data, so it can be saved as it is. */
const COST={land:{sound:150,rig:1200,pipe:2.6,bit:250,tank:120,q:3.1},jack:{sound:250,rig:3800,pipe:5,bit:450,tank:260,q:5.2},tanker:3200},SEASON=300,GOAL=25000,LEGS=122;
const KIND={land:['Derrick','Kule'],jack:['Jack-up rig','Ayaklı platform']};
let S=null,R=null;const ON={say(){},fx(){},reveal(){}};
function newSeason(seed){R=makeRock(seed);S={v:1,seed,t:0,cash:6000,sold:0,bbl:0,rigs:[],ships:[{x:COAST+72,st:'idle',oil:0,n:1,dir:1}],snd:[],hit:R.traps.map(()=>0),seen:R.traps.map(()=>0),took:R.traps.map(()=>0),price:{h:30,o:44},buyer:'h',kick:null,gush:null,sel:-1,over:0,wave:0}}
function loadSeason(s){R=makeRock(s.seed);S=s;if(S.took.length!==R.traps.length)newSeason(s.seed)}
const pay=n=>{if(S.cash<n){ON.say(t('Not enough money.','Yeterli para yok.'),1);return false}S.cash-=n;return true};
const water=i=>{const q=R.traps[i],f=S.took[i]/q.vol;return q.wc-(q.wc-q.gc)*f*.95};
const siteAt=x=>{const y=R.ter(x);return x<COAST-46?{kind:'land',y}:x<COAST+118?null:y>LEGS?{kind:'deep',y}:{kind:'jack',y}};
function sound(x){const sea=x>COAST;if(!pay(COST[sea?'jack':'land'].sound))return false;S.snd.push(x);ON.reveal({x},1);ON.fx('ping',x);let two=0;R.traps.forEach((q,i)=>{if(Math.abs(q.cx-x)<82){S.hit[i]++;if(S.hit[i]===2&&!S.seen[i]){S.seen[i]=1;two=1}}});if(two)setTimeout(()=>ON.say(t('The two echoes agree: something lies under that fold.','İki yankı birbirini tuttu: o kıvrımın altında bir şey var.')),1500);return true}
function canBuild(x){const s=siteAt(x);if(!s)return t('The harbour stands here.','Burada liman var.');if(s.kind==='deep')return t('Too deep for legs. Floating rigs come at a later stage of the game.','Ayaklar için çok derin. Yüzen platformlar oyunun sonraki aşamasında.');if(S.rigs.some(q=>Math.abs(q.x-x)<52))return t('Too close to the next one.','Yanındakine çok yakın.');return''}
function build(x){if(canBuild(x))return null;const s=siteAt(x);if(!pay(COST[s.kind].rig))return null;const q={x,y:s.y,kind:s.kind,tank:0,bores:[],cur:null,choke:1,truck:s.kind==='land'?{x,st:'idle',oil:0,w:0}:null,up:0,q:0,wet:0};S.rigs.push(q);S.sel=S.rigs.length-1;ON.fx('build',x);return q}
function startBore(r){if(r.cur||r.bores.length>=3)return;r.cur={p:[[r.x,r.y]],a:Math.PI/2,w:1,f:-1,met:0}}
const tip=b=>b.p[b.p.length-1];
/* the bit goes towards the aim as long as it is held; it can lie flat but never climb */
function drill(r,aim,dt){const b=r.cur;if(!b||S.kick||S.gush)return false;const[x,y]=tip(b),dx=aim[0]-x,dy=aim[1]-y;if(Math.hypot(dx,dy)<7)return false;if(b.w<=0)return false;
  const k=COST[r.kind],L=LAYERS[R.layer(x,y)];let want=clamp(Math.atan2(Math.max(0,dy),dx),.1,Math.PI-.1);b.a+=clamp(want-b.a,-1.25*dt,1.25*dt);
  const step=L.v*dt,c=step*k.pipe;if(S.cash<c){ON.say(t('No money left for pipe.','Boru için para kalmadı.'),1);return false}
  const nx=clamp(x+Math.cos(b.a)*step,6,W-6),ny=Math.min(BOT-12,y+Math.sin(b.a)*step);S.cash-=c;b.w=Math.max(0,b.w-L.w*step/620);b.x=nx;b.y=ny;
  const a=b.p.length>1?b.p[b.p.length-2]:null;if(a&&Math.hypot(nx-a[0],ny-a[1])<7)b.p[b.p.length-1]=[nx,ny];else b.p.push([nx,ny]);ON.reveal({b:[nx,ny]});
  if(b.w<=0)ON.say(t('The bit is worn out.','Matkap ucu aşındı.'),1);
  const i=R.trap(nx,ny),q=R.traps[i],fl=i<0?'':ny<q.gc?'gas':ny<water(i)?'oil':'water';
  if(i>=0&&!S.seen[i]){S.seen[i]=1}
  if(fl!==b.fl){b.fl=fl;b.f=i;if(fl==='oil'){ON.fx('oil');ON.say(t('Oil! Let go and open the well here.','Petrol! Bırak ve kuyuyu burada aç.'))}else if(fl==='gas'&&!b.met){b.met=1;S.kick={k:0,r:S.rigs.indexOf(r),i};ON.fx('kick')}else if(fl==='water')ON.say(t('Water. Too low in this fold.','Su. Bu kıvrımda fazla aşağıdasın.'),1)}
  return true}
function newBit(r){if(r.cur&&pay(COST[r.kind].bit))r.cur.w=1}
function openWell(r){const b=r.cur;if(!b)return;const[x,y]=tip(b);r.bores.push({p:b.p.map(q=>[+q[0].toFixed(1),+q[1].toFixed(1)]),f:R.trap(x,y),x,y});r.cur=null;ON.fx(r.bores[r.bores.length-1].f>=0?'open':'dry')}
function shut(){if(!S.kick)return;const c=S.kick.k>.55?0:120;S.cash=Math.max(0,S.cash-c);S.kick=null;ON.fx('shut');ON.say(c?t('Shut early. The mud cost you $120.','Erken kapandı. Çamur 120 $ tuttu.'):t('Shut just in time.','Tam zamanında kapandı.'))}
function buyShip(){if(S.ships.length>=4||!pay(COST.tanker))return;S.ships.push({x:COAST+72,st:'idle',oil:0,n:S.ships.length+1,dir:1});ON.fx('horn')}
function earn(n,kind,x){const p=S.price[kind],v=n*p;S.cash+=v;S.sold+=v;S.bbl+=n;S.price[kind]=Math.max(12,p-n*(kind==='h'?.022:.012));ON.fx('cash',x,v)}
function tick(dt){if(!S||S.over)return;S.t+=dt;S.wave+=dt;
  // prices wander back to their middle; the far one swings wider
  for(const[k,m,a]of[['h',30,1.1],['o',46,2.4]])S.price[k]=clamp(S.price[k]+(m-S.price[k])*.02*dt+(Math.random()-.5)*a*dt*2+Math.sin(S.t/23+(k==='o'?2:0))*a*.12*dt,12,80);
  if(S.kick){S.kick.k+=dt/2.9;if(S.kick.k>=1){const r=S.rigs[S.kick.r];S.gush={r:S.kick.r,t:6};S.took[S.kick.i]+=R.traps[S.kick.i].vol*.12;const f=r.kind==='land'?600:1500;S.cash=Math.max(0,S.cash-f);S.kick=null;ON.fx('gush',r.x);ON.say(t('Blowout! The clean-up costs $'+f+'.','Kuyu patladı! Temizlik '+f+' $ tuttu.'),1)}}
  if(S.gush&&(S.gush.t-=dt)<=0)S.gush=null;
  for(const r of S.rigs){const k=COST[r.kind];r.up=Math.min(1,r.up+dt/1.6);r.q=0;r.wet=0;let n=0;for(const b of r.bores){if(b.f<0)continue;const q=R.traps[b.f],f=S.took[b.f]/q.vol,c=[.5,1,1.7][r.choke],wl=water(b.f)-(r.choke>1?9:0),gas=b.y<q.gc,wet=ease((b.y-wl+5)/13);let v=k.q*c*(1-.62*f)*(1-wet)*(gas?.22:1);if(f>=1)v=0;n++;r.wet+=wet;v=Math.min(v*dt,k.tank-r.tank,q.vol-S.took[b.f]);if(v>0){r.tank+=v;S.took[b.f]+=v;r.q+=v/dt}}if(n)r.wet/=n;
    const u=r.truck;if(u){const hx=COAST-34;if(u.st==='idle'&&r.tank>=18){u.st='load';u.w=.8}else if(u.st==='load'&&(u.w-=dt)<=0){u.oil=Math.min(44,r.tank);r.tank-=u.oil;u.st='go'}else if(u.st==='go'){u.x=Math.min(hx,u.x+62*dt);if(u.x>=hx){earn(u.oil,'h',u.x);u.oil=0;u.st='back'}}else if(u.st==='back'){u.x=Math.max(r.x,u.x-76*dt);if(u.x<=r.x)u.st='idle'}}}
  for(const s of S.ships){const home=COAST+62+s.n*12,to=x=>{const d=x-s.x,v=(s.oil>20?58:78)*dt;s.dir=d<0?-1:1;if(Math.abs(d)<=v){s.x=x;return true}s.x+=Math.sign(d)*v;return false};
    if(s.st==='idle'){let best=-1,m=40;S.rigs.forEach((r,i)=>{if(r.kind!=='jack'||S.ships.some(o=>o!==s&&o.to===i&&(o.st==='go'||o.st==='load')))return;if(r.tank>m){m=r.tank;best=i}});if(best>=0){s.to=best;s.st='go';ON.fx('horn')}else to(home)}
    else if(s.st==='go'){if(to(S.rigs[s.to].x-30)){s.st='load';s.w=5}}
    else if(s.st==='load'){const r=S.rigs[s.to],v=Math.min(46*dt,r.tank,170-s.oil);r.tank-=v;s.oil+=v;s.w-=dt;if(s.oil>=169||r.tank<1&&s.w<0&&s.oil>30){s.st='haul';s.b=S.buyer}}
    else if(s.st==='haul'){if(to(s.b==='o'?W+70:COAST+72)){earn(s.oil,s.b,Math.min(W-60,s.x));s.oil=0;s.st='idle'}}}
  if(S.t>=SEASON){S.over=1;ON.fx('end')}}
