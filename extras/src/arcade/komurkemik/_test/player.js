const nights=+process.argv[2]||12,diff=+(process.argv[3]??1),seed=+process.argv[4]||77,verbose=process.argv[5]==='v';
newGame(seed,diff);resetBattle();
const ev={};for(const k of['faint','lost','seal','relic','freed','bossdie'])ON[k]=(...a)=>{ev[k]=(ev[k]||0)+1;if(k==='faint')ev['f_'+a[0]]=(ev['f_'+a[0]]||0)+1;if(k==='lost'||verbose&&k==='bossdie')console.log('   '+k,G.night,Math.round(G.stats.time/60)+'m')};
// what is wanted: a list of things to make, in order
const wantMake=()=>{const L=[];const f=G.b.forge;
  const k=MKL.filter(m=>m.g==='pick'&&!G.made[m.k]&&m.s<=f).sort((a,b)=>a.v-b.v)[0];if(k)L.push(k);
  for(const s of MKL.filter(m=>m.g==='suit'&&!G.made[m.k]&&m.s<=f))L.push(s);
  for(const g of['bag','boot','lamp']){const q=MKL.filter(m=>m.g===g&&!G.made[m.k]&&m.s<=f)[0];if(q)L.push(q)}
  const worst=[...G.men].sort((a,b)=>(a.wep?MK[a.wep].s:0)-(b.wep?MK[b.wep].s:0))[0];if(worst&&(worst.wep?MK[worst.wep].s:0)<f){const o=MKL.filter(m=>m.g==='wep'&&m.s>=f-1&&m.s<=f&&!['flag','wrench'].includes(m.cls));const meds=G.men.filter(m=>m.wep&&MK[m.wep].cls==='medic').length;const o2=o.filter(m=>m.cls!=='medic'||meds<G.men.length/6);if(o2.length)L.push(o2[(G.made.cnt||0)%o2.length])}
  const wa=[...G.men].sort((a,b)=>(a.arm?MK[a.arm].s:0)-(b.arm?MK[b.arm].s:0))[0];if(wa&&(wa.arm?MK[wa.arm].s:0)<f-1){const o=MKL.filter(m=>m.g==='arm'&&m.s<=f).sort((a,b)=>b.hp-a.hp);if(o.length)L.push(o[0])}
  const wc=G.men.find(m=>!m.cha);if(wc&&f>1){const o=MKL.filter(m=>m.g==='cha'&&m.s<=f).pop();if(o)L.push(o)}
  return L};
const builds=()=>['forge','lift','head','wall','hut','cabin','yard','mortar','clinic','lab','kitchen'].filter(k=>bNext(k)&&bCap(k)).sort((a,b)=>({forge:0,lift:-.5,head:0,hut:.2,wall:.6,cabin:.7,yard:1,mortar:1.5,clinic:2,lab:2,kitchen:3}[a]+G.b[a])-({forge:0,lift:-.5,head:0,hut:.2,wall:.6,cabin:.7,yard:1,mortar:1.5,clinic:2,lab:2,kitchen:3}[b]+G.b[b]));
function manage(){let any=1,g=0;while(any&&g++<20){any=0;for(const k of builds())if(canB(k)){build(k);any=1;break}for(const m of wantMake())if(known(m)&&can(m.cs)){craft(m.k);if(m.g==='wep')G.made.cnt=(G.made.cnt||0)+1;armAll();any=1;break}if(G.men.length<beds()&&G.coin>hireCoin()*1.2){hire();any=1}
    for(let i=0;i<twSlots();i++){if(!G.tw[i]){const t_=Object.keys(TOW).filter(k=>TOW[k].s<=G.b.forge&&can(TOW[k].cs)&&G.coin>twCoin(k,0)).pop();if(t_&&raise(i,t_))any=1}else{const b=Object.keys(TOW).filter(k=>TOW[k].s<=G.b.forge&&TOW[k].s>TOW[G.tw[i].k].s+2&&can(TOW[k].cs)&&G.coin>twCoin(k,0)).pop();if(b){twDown(i);raise(i,b);any=1}}}
    if(G.work.length<workMax()&&G.coin>workCoin()*1.5){const n=need()[0];if(n!==undefined&&workOk(n)&&addWork(n))any=1}}
  for(const k of['road','shift','drill'])if(G.coin>fundCoin(k)*1.6&&G.night>12)fund(k);
  for(const w of G.work)if(hv(w.e)>150){const n=need().find(i=>workOk(i)&&!G.work.some(q=>q.e===i));if(n!==undefined)w.e=n}
  for(const i of need())for(let j=0;j<G.offer.length;j++)if(G.offer[j].e===i&&G.coin>G.offer[j].c*2)buyOffer(j);
  if(G.order&&hv(G.order.e)>=G.order.n*2)fillOrder();
  for(const k in G.inv)if(G.inv[k]>260)sell(+k,G.inv[k]-200);
  for(const s of['stoneshell','saltshell','powdershell','frostshell','thundershell','magmashell','starshell'])if(known(MK[s])&&can(MK[s].cs)&&G.b.mortar&&(G.stock[s]||0)<4&&MK[s].s>=G.b.forge-3&&MK[s].cs.every(([i,n])=>hv(i)>n*6))craft(s);
  if(G.fl.choose&&!G.fl.end){G.fl.choose=0;G.fl.lastNight=1}}
function need(){const q={};const add=(c,w)=>{for(const[i,n]of c){const s=n-hv(i);if(s>0)q[i]=(q[i]||0)+s*w}};for(const m of wantMake())if(known(m))add(m.cs,m.g==='pick'||m.g==='suit'?2:1);builds().slice(0,4).forEach((k,j)=>add(bNext(k),j<2?2:1));return Object.keys(q).map(Number).sort((a,b)=>q[b]-q[a])}
// digging: heads for the nearest wanted ore by a rough cost search
let path=null,pt=0;
function search(){const t0=px(),y0=Math.max(0,py()),N=need().slice(0,9),set=new Set(N);const full=bagN()>=bagMax()*.85;const pk1=kit('pick').s;const dist=new Map(),q=[[0,cell(t0,y0)]],from=new Map();dist.set(cell(t0,y0),0);let best=null,bv=1e9,ex=0;const low=CAMP.lift.v[G.b.lift-1];
  const buckets=[];const push=(d,i)=>{const b=Math.floor(d);(buckets[b]=buckets[b]||[]).push(i)};push(0,cell(t0,y0));
  for(let b=0;b<buckets.length&&b<(full?1500:900);b++){const L=buckets[b];if(!L)continue;for(let qi=0;qi<L.length;qi++){const i=L[qi],d=dist.get(i);if(Math.floor(d)!==b)continue;ex++;const x=i%WW,y=i/WW|0;
    const sh=Math.abs(x-MID)<2&&y<=W.shaft;if(full&&sh)return trace(i,from);if(!full){const o=W.o[i];if(o&&set.has(o-1)){const v=d+N.indexOf(o-1)*1.5;if(v<bv){bv=v;best=i}}const ob=W.objAt.get(i);if(ob&&!G.done['o'+ob.id]&&(ob.k!=='seal'||pk1>=8)&&d-4<bv){bv=d-4;best=i}if(b>bv)return trace(best,from)}
    for(const[a,c]of[[1,0],[-1,0],[0,1],[0,-1]]){const X=x+a,Y=y+c;if(!inW(X,Y))continue;const j=cell(X,Y),k=W.t[j];if(k===BED||k===LAVA&&!has('apron'))continue;if(k===LAVA&&1)continue;let w;const B_=BIO[W.b[j]],hz=HAZ[B_.hz];if(SOLID[k]){const h=hard(X,Y);if(h>pk1)continue;w=1+toil(X,Y)/kit('pick').v*1.6}else w=Math.abs(X-MID)<2&&Y<=W.shaft?.12:k===WATER&&!has('helm')?2:.55;if(hz&&!has(hz[1])&&hz[2])w+=3;const nd=d+w;if(nd<(dist.get(j)??1e9)){dist.set(j,nd);from.set(j,i);push(nd,j)}}}}
  if(best)return trace(best,from);
  // nothing near: go deeper
  let g=null,gv=-1;for(const[i,d]of dist){const y=i/WW|0;const v=y*2-d+rnd()*14;const hz=HAZ[BIO[W.b[i]].hz];if(hz&&!has(hz[1])&&hz[2])continue;if(v>gv){gv=v;g=i}}return g!=null?trace(g,from):null}
function trace(i,from){const p=[i];while(from.has(i)){i=from.get(i);p.push(i)}return p.reverse()}
function steer(dt){pt-=dt;if(!path||pt<0||!path.length){path=search();pt=7;if(path)path.shift()}IN.x=IN.y=0;if(!path||!path.length)return;if(inShaft()){let b=0,bd=1e9;for(let k=0;k<Math.min(path.length,20);k++){const d=Math.abs((path[k]%WW)*TS+8-G.m.x)+Math.abs((path[k]/WW|0)*TS+8-G.m.y);if(d<bd&&Math.abs(path[k]%WW-MID)<2){bd=d;b=k}}while(b>0&&path[b+1]!==undefined&&Math.abs(path[b+1]%WW-MID)>1)b--;path.splice(0,b)}const i=path[0],x=i%WW,y=i/WW|0,tx=x*TS+8,ty=y*TS+8,dx=tx-G.m.x,dy=ty-G.m.y;const near_=inShaft()&&path[1]!==undefined&&Math.abs(path[1]%WW-MID)<2?9:3;if(Math.abs(dx)<(path.length>1?near_:3)&&Math.abs(dy)<(path.length>1?near_:3)&&!solid(x,y)){const ob=W.objAt.get(i);if(ob&&!G.done['o'+ob.id])return;path.shift();return}const K=v=>clamp(v/9,-1,1)||0,F=v=>Math.abs(v)<.3?sgn(v)*.3:v;if(Math.abs(dx)<=Math.abs(dy)&&inShaft()&&!solid(x,y)&&path.length>1){IN.y=F(K(dy)*(Math.abs(dy)<14&&path.length<3?.5:1));IN.x=Math.abs(dx)>2?sgn(dx)*.4:0;return}if(Math.abs(dx)>Math.abs(dy)){IN.x=sgn(dx);IN.y=Math.abs(dy)>2?sgn(dy)*.4:0}else{IN.y=inShaft()&&Math.abs(dy)<16?sgn(dy)*.3:sgn(dy);IN.x=Math.abs(dx)>2?sgn(dx)*.4:0}}
let last=0,mt=0,lostN=0,t00=Date.now();const row=()=>{const p=G.men.map(m=>m.lv+(m.wep?MK[m.wep].cls[0]+MK[m.wep].s:'-')).join(' ');console.log(`n${G.night} ${Math.round(G.stats.time/60)}m forge${G.b.forge} lift${G.b.lift} head${G.b.head} wall${G.b.wall} pick ${kit('pick').s} deep${G.stats.deep} seen${Object.keys(G.seen).length} coin${G.coin} men[${p}] tw${G.tw.filter(Boolean).map(q=>q.k+q.l)} L${Math.round(G.hpL/wallMax()*100)} R${Math.round(G.hpR/wallMax()*100)} core${Math.round(G.core/coreMax()*100)} len${Math.round(B.t||0)}`)};
ON.dawn=()=>{row();lostN=G.stats.lost};
let sb=0,sT=0;/* nothing dug for a minute and a half: pulled up like a person would ask to be, and counted */
const dt=1/30;while((G.stats.lost-lostN<9||(lostN=G.stats.lost,G.night++,console.log('   skipped'),1))&&G.night<=nights&&G.stats.time<3600*9&&(Date.now()-t00)<(+process.env.MAX||170)*1000){steer(dt);stepAll(dt);mt+=dt;if(G.stats.blocks!==sb){sb=G.stats.blocks;sT=G.stats.time}else if(G.stats.time-sT>90){sT=G.stats.time;ev.rope=(ev.rope||0)+1;if(verbose)console.log('   rope',px(),py(),inShaft());faint('rope')}if(mt>4){mt=0;manage();if(G.phase==='night'&&G.b.mortar&&Z.length){const z=pick(Z);mortar(z.x)}
   if(G.m.hp<hpMax()*.35&&G.stock.jelly)useBomb('jelly')}}
row();console.log(JSON.stringify(ev),JSON.stringify(G.stats),'goals',Object.keys(G.done).filter(k=>!isNaN(k)).length);console.log('need',need().slice(0,8).map(i=>EL[i].s+hv(i)).join(' '),'| make',wantMake().map(m=>m.k).join(' '),'| build',builds().slice(0,4).join(' '));
