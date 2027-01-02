/* One season on one field: soundings, drilling, pressure, trucks, tankers and two buyers. S is plain data, so it can be saved as it is. */
const COST={land:{sound:150,rig:1200,pipe:2.6,bit:250,tank:120,q:3.1,gp:900},jack:{sound:250,rig:3800,pipe:5,bit:450,tank:260,q:5.2,gp:2200},tanker:3200},LEGS=122;
/* ten charters, one after another: the bank asks more each time, the season and the purse change with it */
/* [sales asked, season, purse, tankers, $ of gas, platforms at sea, level of the big tanks in the workshop] */
const CHARTERS=[[25000,300,6000,1,0,0,0],[30000,300,6000,1,1000,0,0],[36000,300,6000,2,2000,0,0],[42000,330,6000,2,3000,1,0],[50000,330,5500,2,4000,1,1],[58000,330,5500,3,5000,1,1],[66000,360,5500,3,6000,2,1],[75000,360,5000,3,8000,2,2],[85000,360,5000,4,9000,2,2],[96000,390,5000,4,12000,3,3]];
/** What the promotion asks besides the sales: [name, what there is, what is asked]. */
const needs=()=>{const c=CHARTERS[clamp(S.stage|0,0,CHARTERS.length-1)];return[[t('Tankers','Tanker'),S.ships.length,c[3]],[t('Gas $','Gaz $'),Math.round(S.rigs.reduce((a,r)=>a+(r.gm||0),0)),c[4]],[t('At sea','Denizde'),S.rigs.filter(r=>r.kind!=='land').length,c[5]],[t('Tank level','Depo sev.'),U('tank'),c[6]]].filter(q=>q[2]>(q[0]===t('Tankers','Tanker')?1:0))},won=()=>S.sold>=GOAL&&needs().every(q=>q[1]>=q[2]);
let SEASON=300,GOAL=25000;const charter=n=>{const c=CHARTERS[clamp(n|0,0,CHARTERS.length-1)];GOAL=c[0];SEASON=c[1];return c[2]};
const KIND={land:['Derrick','Kule'],jack:['Jack-up rig','Ayaklı platform']};
let S=null,R=null;const ON={say(){},fx(){},reveal(){}};
/* the workshop: what the company has bought for good, level 0 to 3; set by the page before a season starts */
let UPL={};const U=k=>UPL[k]||0,cap=r=>COST[r.kind].tank*(1+.5*U('tank'));
const UPS=[['bit',['Hard bits','Sert uçlar'],['Bits wear 25% slower each level.','Uçlar her seviyede %25 yavaş aşınır.']],['pipe',['Cheap pipe','Ucuz boru'],['Pipe costs 18% less each level.','Boru her seviyede %18 ucuz.']],['ear',['Better ears','İnce kulak'],['Echoes reach wider; at level 2 one echo is enough.','Yankı daha geniş duyar; 2. seviyede tek yankı yeter.']],['tank',['Big tanks','Büyük depo'],['Tanks hold 50% more each level.','Depolar her seviyede %50 fazla alır.']],['truck',['Fast trucks','Hızlı kamyon'],['Trucks drive faster and carry more.','Kamyonlar hızlanır, daha çok taşır.']],['comp',['Compressors','Kompresör'],['Gas wells give 50% more each level.','Gaz kuyuları her seviyede %50 fazla verir.']],['mud',['Heavy mud','Ağır çamur'],['Gas kicks come on slower.','Gaz tepmesi daha yavaş gelir.']],['cash',['Credit line','Kredi hattı'],['Start each season with $2,000 more.','Her sezona 2.000 $ fazla başla.']],['pump',['Water flood','Su basma'],['Old wells give more oil before the water comes.','Eski kuyular su gelmeden daha çok petrol verir.']]],UPC=[1500,4000,9000];
function newSeason(seed,stage=0){const purse=charter(stage);R=makeRock(seed);S={v:1,stage,seed,t:0,cash:purse+2000*U('cash'),gas:0,sold:0,bbl:0,rigs:[],ships:[{x:COAST+72,st:'idle',oil:0,n:1,dir:1}],snd:[],hit:R.traps.map(()=>0),seen:R.traps.map(()=>0),took:R.traps.map(()=>0),price:{h:30,o:44,g:20},buyer:'h',kick:null,gush:null,sel:-1,over:0,wave:0}}
function loadSeason(s){charter(s.stage||0);R=makeRock(s.seed);S=s;if(!S.price.g)S.price.g=20;S.gas=S.gas||0;if(S.took.length!==R.traps.length)newSeason(s.seed,s.stage||0)}
const pay=n=>{if(S.cash<n){ON.say(t('Not enough money.','Yeterli para yok.'),1);return false}S.cash-=n;return true};
const water=i=>{const q=R.traps[i],f=S.took[i]/q.vol;return q.wc-(q.wc-q.gc)*f*.95};
const siteAt=x=>{const y=R.ter(x);return x<COAST-46?{kind:'land',y}:x<COAST+118?null:y>LEGS?{kind:'deep',y}:{kind:'jack',y}};
function sound(x){const sea=x>COAST;if(!pay(COST[sea?'jack':'land'].sound))return false;S.snd.push(x);ON.reveal({x},1);ON.fx('ping',x);let two=0;R.traps.forEach((q,i)=>{if(Math.abs(q.cx-x)<82+30*U('ear')){S.hit[i]++;if(S.hit[i]>=(U('ear')>1?1:2)&&!S.seen[i]){S.seen[i]=1;two=1}}});if(two)setTimeout(()=>ON.say(t('The two echoes agree: something lies under that fold.','İki yankı birbirini tuttu: o kıvrımın altında bir şey var.')),1500);return true}
function canBuild(x){const s=siteAt(x);if(!s)return t('The harbour stands here.','Burada liman var.');if(s.kind==='deep')return t('Too deep for legs. Floating rigs come at a later stage of the game.','Ayaklar için çok derin. Yüzen platformlar oyunun sonraki aşamasında.');if(S.rigs.some(q=>Math.abs(q.x-x)<52))return t('Too close to the next one.','Yanındakine çok yakın.');return''}
function build(x){if(canBuild(x))return null;const s=siteAt(x);if(!pay(COST[s.kind].rig))return null;const q={x,y:s.y,kind:s.kind,tank:0,gp:0,gq:0,bores:[],cur:null,choke:1,truck:s.kind==='land'?{x,st:'idle',oil:0,w:0}:null,up:0,q:0,wet:0};S.rigs.push(q);S.sel=S.rigs.length-1;ON.fx('build',x);return q}
function startBore(r){if(r.cur||r.bores.length>=3)return;r.cur={p:[[r.x,r.y]],a:Math.PI/2,w:1,f:-1,met:0}}
const tip=b=>b.p[b.p.length-1];
/* the bit goes towards the aim as long as it is held; it can lie flat but never climb */
function drill(r,aim,dt){const b=r.cur;if(!b||S.kick||S.gush)return false;const[x,y]=tip(b),dx=aim[0]-x,dy=aim[1]-y;if(Math.hypot(dx,dy)<7)return false;if(b.w<=0)return false;
  const k=COST[r.kind],L=LAYERS[R.layer(x,y)];let want=clamp(Math.atan2(Math.max(0,dy),dx),.1,Math.PI-.1);b.a+=clamp(want-b.a,-1.25*dt,1.25*dt);
  const step=L.v*dt,c=step*k.pipe*(1-.18*U('pipe'));if(S.cash<c){ON.say(t('No money left for pipe.','Boru için para kalmadı.'),1);return false}
  const nx=clamp(x+Math.cos(b.a)*step,6,W-6),ny=Math.min(BOT-12,y+Math.sin(b.a)*step);S.cash-=c;b.w=Math.max(0,b.w-L.w*step/620*(1-.25*U('bit')));b.x=nx;b.y=ny;
  const a=b.p.length>1?b.p[b.p.length-2]:null;if(a&&Math.hypot(nx-a[0],ny-a[1])<7)b.p[b.p.length-1]=[nx,ny];else b.p.push([nx,ny]);ON.reveal({b:[nx,ny]});
  if(b.w<=0)ON.say(t('The bit is worn out.','Matkap ucu aşındı.'),1);
  const i=R.trap(nx,ny),q=R.traps[i],fl=i<0?'':ny<q.gc?'gas':ny<water(i)?'oil':'water';
  if(i>=0&&!S.seen[i]){S.seen[i]=1}
  if(fl!==b.fl){b.fl=fl;b.f=i;if(fl==='oil'){ON.fx('oil');ON.say(t('Oil! Let go and open the well here.','Petrol! Bırak ve kuyuyu burada aç.'))}else if(fl==='gas'&&!b.met){b.met=1;S.kick={k:0,r:S.rigs.indexOf(r),i};ON.fx('kick')}else if(fl==='water')ON.say(t('Water. Too low in this fold.','Su. Bu kıvrımda fazla aşağıdasın.'),1)}
  return true}
function newBit(r){if(r.cur&&pay(COST[r.kind].bit))r.cur.w=1}
function openWell(r){const b=r.cur;if(!b)return;const[x,y]=tip(b);const f=R.trap(x,y);r.bores.push({p:b.p.map(q=>[+q[0].toFixed(1),+q[1].toFixed(1)]),f,x,y});r.cur=null;ON.fx(f>=0?'open':'dry');if(f>=0&&y<R.traps[f].gc&&!r.gp)ON.say(t('A gas well. Lay a pipe to town to sell the gas, or it burns off.','Gaz kuyusu. Gazı satmak için kasabaya boru hattı döşe, yoksa yanıp gider.'))}
function gasPipe(r){if(r.gp||!pay(COST[r.kind].gp))return;r.gp=1;ON.fx('build',r.x);ON.say(t('The pipe is laid. Gas goes to town as it comes.','Boru döşendi. Gaz çıktıkça kasabaya gider.'))}
function shut(){if(!S.kick)return;const c=S.kick.k>.55?0:120;S.cash=Math.max(0,S.cash-c);S.kick=null;ON.fx('shut');ON.say(c?t('Shut early. The mud cost you $120.','Erken kapandı. Çamur 120 $ tuttu.'):t('Shut just in time.','Tam zamanında kapandı.'))}
function buyShip(){if(S.ships.length>=4||!pay(COST.tanker))return;S.ships.push({x:COAST+72,st:'idle',oil:0,n:S.ships.length+1,dir:1});ON.fx('horn')}
function earn(n,kind,x){const p=S.price[kind],v=n*p;S.cash+=v;S.sold+=v;S.bbl+=n;S.price[kind]=Math.max(12,p-n*(kind==='h'?.022:.012));ON.fx('cash',x,v)}
function tick(dt){if(!S||S.over)return;S.t+=dt;S.wave+=dt;
  // prices wander back to their middle; the far one swings wider
  for(const[k,m,a]of[['h',30,1.1],['o',46,2.4],['g',20,.8]])S.price[k]=clamp(S.price[k]+(m-S.price[k])*.02*dt+(Math.random()-.5)*a*dt*2+Math.sin(S.t/23+(k==='o'?2:0))*a*.12*dt,12,80);
  if(S.kick){S.kick.k+=dt/2.9/(1+.45*U('mud'));if(S.kick.k>=1){const r=S.rigs[S.kick.r];S.gush={r:S.kick.r,t:6};S.took[S.kick.i]+=R.traps[S.kick.i].vol*.12;const f=r.kind==='land'?600:1500;S.cash=Math.max(0,S.cash-f);S.kick=null;ON.fx('gush',r.x);ON.say(t('Blowout! The clean-up costs $'+f+'.','Kuyu patladı! Temizlik '+f+' $ tuttu.'),1)}}
  if(S.gush&&(S.gush.t-=dt)<=0)S.gush=null;
  for(const r of S.rigs){const k=COST[r.kind];r.up=Math.min(1,r.up+dt/1.6);r.q=0;r.gq=0;r.wet=0;r.flare=0;let n=0;const top=cap(r);for(const b of r.bores){if(b.f<0)continue;const q=R.traps[b.f],f=S.took[b.f]/q.vol,c=[.5,1,1.7][r.choke],wl=water(b.f)-(r.choke>1?9:0),gas=b.y<q.gc,wet=ease((b.y-wl+5-10*U('pump'))/13);let v=k.q*c*(1-.62*f*(1-.2*U('pump')))*(1-wet);if(f>=1)v=0;n++;r.wet+=wet;
      if(gas){v=Math.min(v*.7*(1+.5*U('comp'))*dt,q.vol-S.took[b.f]);if(v<=0)continue;S.took[b.f]+=v;r.gq+=v/dt;if(r.gp){const p=S.price.g,m=v*p;S.cash+=m;S.sold+=m;S.gas+=v;r.gm=(r.gm||0)+m;S.price.g=Math.max(8,p-v*.004);if(r.gm>=250){ON.fx('cash',r.x,r.gm);r.gm=0}}else r.flare=1;continue}
      v=Math.min(v*dt,top-r.tank,q.vol-S.took[b.f]);if(v>0){r.tank+=v;S.took[b.f]+=v;r.q+=v/dt}}if(n)r.wet/=n;
    const u=r.truck;if(u){const hx=COAST-34;const tv=1+.35*U('truck');if(u.st==='idle'&&r.tank>=18){u.st='load';u.w=.8}else if(u.st==='load'&&(u.w-=dt)<=0){u.oil=Math.min(44+20*U('truck'),r.tank);r.tank-=u.oil;u.st='go'}else if(u.st==='go'){u.x=Math.min(hx,u.x+62*tv*dt);if(u.x>=hx){earn(u.oil,'h',u.x);u.oil=0;u.st='back'}}else if(u.st==='back'){u.x=Math.max(r.x,u.x-76*tv*dt);if(u.x<=r.x)u.st='idle'}}}
  for(const s of S.ships){const home=COAST+62+s.n*12,to=x=>{const d=x-s.x,v=(s.oil>20?58:78)*dt;s.dir=d<0?-1:1;if(Math.abs(d)<=v){s.x=x;return true}s.x+=Math.sign(d)*v;return false};
    if(s.st==='idle'){let best=-1,m=40;S.rigs.forEach((r,i)=>{if(r.kind!=='jack'||S.ships.some(o=>o!==s&&o.to===i&&(o.st==='go'||o.st==='load')))return;if(r.tank>m){m=r.tank;best=i}});if(best>=0){s.to=best;s.st='go';ON.fx('horn')}else to(home)}
    else if(s.st==='go'){if(to(S.rigs[s.to].x-30)){s.st='load';s.w=5}}
    else if(s.st==='load'){const r=S.rigs[s.to],v=Math.min(46*dt,r.tank,170-s.oil);r.tank-=v;s.oil+=v;s.w-=dt;if(s.oil>=169||r.tank<1&&s.w<0&&s.oil>30){s.st='haul';s.b=S.buyer}}
    else if(s.st==='haul'){if(to(s.b==='o'?W+70:COAST+72)){earn(s.oil,s.b,Math.min(W-60,s.x));s.oil=0;s.st='idle'}}}
  if(S.t>=SEASON){S.over=1;ON.fx('end')}}
