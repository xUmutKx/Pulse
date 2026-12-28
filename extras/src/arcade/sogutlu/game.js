'use strict';
/* Söğütlü: the days, the field, the village, the mine. */
(()=>{
const $=s=>document.querySelector(s),KEY='sogutlu',TS=16;
const cv=$('#world'),g=cv.getContext('2d'),dark=mkc(1,1),dg=dark.getContext('2d');
let S=null,M=null,G=null,K=3,VW=0,VH=0,paused=true,solid=null,ents={npc:{},ani:[]},parts=[],floats=[],swing=0,hurtT=0,last=0,walkT=0,fishing=null,mineM=null,holdAct=0,holdT=0;
const F=()=>S.flags,sea=()=>S.season,key=(x,y)=>x+','+y,rnd=(a,b)=>a+Math.random()*(b-a),ri=n=>Math.random()*n|0,pick=a=>a[ri(a.length)];
const money=n=>n.toLocaleString(TR?'tr-TR':'en-US')+' ₺';
const esc=s=>String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;');

/* ---------- sound ---------- */
let AC=null,musT=0,musI=0;
const wake=()=>{try{AC=AC||new(window.AudioContext||window.webkitAudioContext)();if(AC.state==='suspended')AC.resume()}catch(e){}};
function tone(f,d=.09,type='square',v=.05,slide=0,at=0){if(!AC||!S||(S.sound===0&&type!=='music'))return;const o=AC.createOscillator(),a=AC.createGain(),s=AC.currentTime+at;o.type=type==='music'?'triangle':type;o.frequency.setValueAtTime(f,s);if(slide)o.frequency.exponentialRampToValueAtTime(Math.max(40,f+slide),s+d);a.gain.setValueAtTime(0,s);a.gain.linearRampToValueAtTime(v,s+.015);a.gain.exponentialRampToValueAtTime(.001,s+d);o.connect(a).connect(AC.destination);o.start(s);o.stop(s+d+.03)}
const SFX={step:()=>tone(110,.04,'triangle',.025),dig:()=>tone(150,.1,'triangle',.12,-80),water:()=>{for(let i=0;i<4;i++)tone(600+ri(500),.05,'sine',.04,200,i*.03)},chop:()=>tone(190,.09,'sawtooth',.07,-100),rock:()=>tone(330,.07,'square',.05,-200),cut:()=>tone(900,.06,'sawtooth',.03,-500),get:()=>{tone(660,.07,'square',.04);tone(990,.09,'square',.04,0,.06)},coin:()=>{tone(988,.06);tone(1319,.14,'square',.05,0,.06)},no:()=>tone(150,.12,'square',.05,-40),hit:()=>tone(220,.09,'sawtooth',.09,-150),hurt:()=>tone(140,.18,'sawtooth',.1,-80),heart:()=>[523,659,784].forEach((f,i)=>tone(f,.14,'triangle',.08,0,i*.09)),fanfare:()=>[523,659,784,1047,784,1047].forEach((f,i)=>tone(f,.2,'square',.05,0,i*.13))};
const SCALES=[[262,294,330,392,440,523],[294,330,370,440,494,587],[220,262,294,330,392,440],[196,233,262,294,349,392]];
function music(dt){if(!AC||!S||S.music===0)return;musT-=dt;if(musT>0)return;const night=S.min>1140,sc=SCALES[S.season];musT=night?.9:.56;musI=clamp(musI+(ri(5)-2),0,sc.length-1);if(Math.random()<.78)tone(sc[musI]*(night?.5:1),1.1,'music',.035);if(Math.random()<.16)tone(sc[0]/2,1.8,'music',.04)}

/* ---------- save ---------- */
const HAS=()=>{try{return!!localStorage.getItem(KEY)}catch(e){return false}};
function save(){if(!S)return;try{const o=Object.assign({},S);if(S.map==='mine'){o.map='hills';o.px=18*TS+8;o.py=10*TS}localStorage.setItem(KEY,JSON.stringify(o))}catch(e){}}
function load(){try{return JSON.parse(localStorage.getItem(KEY))}catch(e){return null}}
function fresh(look){const s={v:1,look,day:1,season:0,year:1,min:360,money:500,energy:100,maxE:100,hp:100,map:'farm',px:8*TS+8,py:12*TS+8,dir:0,
 inv:{t_turp:12,t_marul:6,odun:10},tools:{capa:0,kova:0,balta:0,kazma:0,olta:0,kilic:0},sel:'t_turp',ship:{},soil:{farm:{},sera:{}},placed:{farm:[],sera:[],village:[],hills:[],lake:[]},deb:{farm:[],hills:[]},forage:{},npc:{},flags:{},quest:0,given:{},build:{},house:1,animals:[],feed:{kumes:0,ahir:0},nest:{kumes:{},ahir:{}},weather:'sun',tomorrow:'sun',skills:{ciftci:0,maden:0,orman:0,balikci:0,guc:0},deep:1,fest:{},sound:1,music:1,buff:null,stats:{ship:0,fish:0,days:0}};
 const r=rng(Date.now()%99991);
 for(let i=0;i<150;i++){const x=2+(r()*28|0),y=12+(r()*18|0);if((x>=7&&x<=10&&y<19)||(y>=14&&y<=18)||(x<9&&y>=23)||(x>=4&&x<=10&&y<=15))continue;const q=r(),k=q<.5?'weed':q<.72?'rock':q<.82?'log':q<.9?'stump':'tree';if(s.deb.farm.some(d=>Math.abs(d.x-x)<(k==='tree'?3:1)&&Math.abs(d.y-y)<(k==='tree'?2:1)))continue;s.deb.farm.push({x,y,k,v:r()*3|0,hp:HPD[k]})}
 for(const[x,y]of[[16,20],[20,24],[11,22],[24,21]])if(!s.deb.farm.some(d=>d.x===x&&d.y===y))s.deb.farm.push({x,y,k:'bush',v:0,hp:2});
 for(let i=0;i<60;i++){const x=2+(r()*34|0),y=15+(r()*13|0);if((x>=15&&x<=26)||(x>26&&y>19&&y<29))continue;const q=r();s.deb.hills.push({x,y,k:q<.4?'tree':q<.7?'rock':'weed',v:r()*3|0,hp:HPD[q<.4?'tree':q<.7?'rock':'weed']})}
 return s}
const HPD={weed:1,rock:2,log:4,stump:5,tree:8,bush:2,bigstump:10};

/* ---------- inventory, skills ---------- */
const have=id=>S.inv[id]||0;
function give(id,n=1,quiet){S.inv[id]=have(id)+n;if(!quiet){float('+'+n+' '+nm(id));SFX.get()}}
function take(id,n=1){if(have(id)<n)return false;S.inv[id]-=n;if(S.inv[id]<=0){delete S.inv[id];if(S.sel===id){const next=Object.keys(S.inv).find(k=>item(k).c===item(id).c);S.sel=next||null}}return true}
const countNeed=n=>n[0]==='@'?Object.keys(S.inv).reduce((a,k)=>a+(matches(n,k)?S.inv[k]:0),0):have(n);
const canPay=need=>Object.entries(need).every(([k,v])=>countNeed(k)>=v);
function payNeed(need){for(const[k,v]of Object.entries(need)){let left=v;if(k[0]!=='@'){take(k,v);continue}for(const id of Object.keys(S.inv).filter(i=>matches(k,i)).sort((a,b)=>item(a).p-item(b).p)){const q=Math.min(left,have(id));take(id,q);left-=q;if(!left)break}}}
const XP=[0,100,250,450,700,1000,1400,1900,2500,3200,4000];
const lvl=k=>{let l=0;while(l<10&&S.skills[k]>=XP[l+1])l++;return l};
const buff=k=>S.buff&&S.buff.k===k&&S.min<S.buff.until?S.buff.a:0;
function xp(k,n){const a=lvl(k);S.skills[k]+=n;if(lvl(k)>a){toast(t(SKILLS[k][0]+' level ',SKILLS[k][1]+' seviyesi ')+lvl(k));SFX.fanfare()}}
const skillLv=k=>Math.min(10,lvl(k)+buff(k));
function tire(n){if(S.energy<=0){toast(t('Too tired. Eat something or go to bed.','Çok yorgunsun. Bir şey ye ya da uyu.'));SFX.no();return false}S.energy=Math.max(0,S.energy-n);if(S.energy<=0)toast(t('You are worn out.','Takatin kalmadı.'));return true}
const npcS=id=>S.npc[id]||(S.npc[id]={pts:0,met:0,talk:0,gift:0,seen:{}});
const hearts=id=>Math.min(10,npcS(id).pts/100|0);
function recipeKnown(d){const w=d.w;if(w==='s')return true;if(w==='feast')return Object.keys(S.fest).length>0;if(w==='mill')return!!F().mill;if(w==='gezgin')return hearts('salih')>=1;return V[w]?hearts(w)>=2:false}
function craftKnown(c){const w=c.w;if(w==='s')return true;if(Array.isArray(w))return lvl(w[0])>=w[1];if(w==='haydar0')return!!npcS('haydar').met;return hearts(w)>=2}

/* ---------- map ---------- */
let gcache={};
function setMap(name,tx,ty){const old=S.map;S.map=name;
 if(name==='mine'){M=mineM}else{M=MAPS[name](S)}
 if(tx!==undefined){S.px=tx*TS+8;S.py=ty*TS+8}
 if(!S.placed[name])S.placed[name]=[];
 bake();rebuild();
 ents.npc={};ents.ani=[];parts=[];floats=[];fishing=null;
 if(name==='farm')spawnAnimals();
 if(old!==name)for(const id in V){const l=place(id);if(l&&l.map===name)ents.npc[id]={x:l.x*TS+8,y:l.y*TS+8,dir:0,path:[],walk:0,t:0}}
 if(name==='village'){const f=FEST[S.season];if(S.day===f.d&&!S.fest[S.year+'.'+S.season]&&S.min>=600)setTimeout(festival,300)}
 updateHUD()}
function bake(){if(S.map==='mine'){const tier=M.tier;PAL[4+tier]={g:[R('#2a2430','#3c3444','#4f4658','#665a6c','#86788a'),R('#1c2830','#2a3c44','#3a5258','#507068','#709480'),R('#2c1820','#43242c','#5c3438','#7a4844','#a06456')][tier],fl:PAL[0].fl,w:PAL[3].w,tree:PAL[0].tree,amb:'#fff'};M.rock=[R('#221c2a','#383040','#4f4658','#6a5c68','#8a7a80'),R('#14222a','#24383e','#365250','#4c7064','#6a9480'),R('#2a1218','#46202a','#633034','#84463e','#a86450')][tier];G=paintGround(M,4+tier,{face:12});return}
 const k=S.map+'|'+S.season+'|'+(F().water?1:0);G=gcache[k];if(!G){if(Object.keys(gcache).length>5)gcache={};G=gcache[k]=paintGround(M,S.season)}}
function footprint(o,f){const[w,h]=o.s||[0,0];const x0=Math.floor(o.x-(w-1)/2);for(let y=o.y-h+1;y<=o.y;y++)for(let x=x0;x<x0+w;x++)f(x,y)}
const visible=o=>!o.sunday||((S.day-1)%7===6&&S.min>=540&&S.min<1140);
function rebuild(){solid=new Array(M.w*M.h);const set=(x,y,v)=>{if(x>=0&&y>=0&&x<M.w&&y<M.h)solid[y*M.w+x]=v};
 for(let y=0;y<M.h;y++)for(let x=0;x<M.w;x++){const c=M.ter[y*M.w+x];if(c===T_.WATER||c===T_.BED||c===T_.VOID||c===T_.WALL)set(x,y,{ter:c})}
 for(const o of M.objs)if(o.s&&visible(o))footprint(o,(x,y)=>set(x,y,{o}));
 if(S.map==='mine'){for(const n of M.nodes)set(n.x,n.y,{node:n});return}
 for(const d of S.deb[S.map]||[])if(d.k!=='weed')set(d.x,d.y,{d});
 for(const p of S.placed[S.map])if(!/^p_/.test(objOf(p)))set(p.x,p.y,{p})}
const objOf=p=>p.tree?'tree':CRAFT[p.id].id&&item(p.id).i[1];
const tileAt=(px,py)=>[Math.floor(px/TS),Math.floor(py/TS)];
const at=(x,y)=>x<0||y<0||x>=M.w||y>=M.h?{ter:T_.VOID}:solid[y*M.w+x];
const lev=(x,y)=>M.lev[clamp(y,0,M.h-1)*M.w+clamp(x,0,M.w-1)],ter=(x,y)=>M.ter[clamp(y,0,M.h-1)*M.w+clamp(x,0,M.w-1)];
function free(px,py,from){for(const[dx,dy]of[[-4,-3],[4,-3],[-4,3],[4,3]]){const[x,y]=tileAt(px+dx,py+dy);if(at(x,y))return false;const[a,b]=from;if(lev(x,y)!==lev(a,b)&&ter(x,y)!==T_.STAIR&&ter(a,b)!==T_.STAIR)return false}return true}

/* ---------- people ---------- */
function doorOf(map,act){const m=map===S.map?M:MAPS[map](S),o=m.objs.find(o=>o.act===act);if(!o)return null;const b=obj(o.n,0,o.v||0);return[o.x+Math.round((b.door?b.door[0]:0)/16),o.y+1]}
const DOORS={};
function spot(where,id){const k=where+':'+id;if(DOORS[k])return DOORS[k];let r;const i=Object.keys(V).indexOf(id);
 const sq=[[20,21],[24,16],[16,17],[28,18],[22,22],[19,15],[25,20],[17,20],[15,19],[29,17],[23,18],[18,16],[26,22],[21,14],[30,19],[13,17],[27,16],[19,23],[24,23],[16,22],[31,17],[12,16]];
 const work={bakkal:'shop:bakkal',firin:'shop:firin',kahve:'shop:kahve',demir:'shop:demir',marangoz:'shop:marangoz',doktor:'shop:doktor',oda:'oda'};
 if(where==='square')r={map:'village',x:sq[i][0],y:sq[i][1]};
 else if(where==='lake')r={map:'lake',x:9,y:19};else if(where==='hills')r={map:'hills',x:id==='veli'?29:13,y:id==='veli'?26:17};
 else if(where==='mill')r={map:'farm',x:36,y:13};else if(where==='coban')r={map:'hills',x:31,y:26};
 else if(where==='balik')r={map:'lake',x:28,y:12};else if(where==='maden')r={map:'hills',x:12,y:16};
 else{const act=work[where]||'house:'+({nine:'sidika',posta:'sukru',saat:'nizam',terzi:'perihan',okul:'nilufer',vet:'defne',ozan:'ozan'}[where]||id);const d=doorOf('village',act);r=d?{map:'village',x:d[0]+(where===V[id].work&&id==='kerem'?2:0),y:d[1]}:{map:'village',x:sq[i][0],y:sq[i][1]}}
 return DOORS[k]=r}
function place(id){const v=V[id],h=S.min/60,rain=S.weather!=='sun';
 if(F().married===id){if(h<9||h>=18)return h>=22?null:{map:'farm',x:10,y:12};return spot(v.work,id)}
 if(!F().intro&&id==='idris')return{map:'farm',x:10,y:13};
 if(h<8)return null;if(h<9)return spot(v.home,id);if(h<17)return spot(v.work,id);if(h<20.5)return spot(rain?v.home:'square',id);if(h<22)return spot(v.home,id);return null}
function bfs(sx,sy,tx,ty){const W=M.w,prev=new Int32Array(W*M.h).fill(-1),q=[sy*W+sx];prev[q[0]]=q[0];const goal=ty*W+tx;for(let h=0;h<q.length;h++){const c=q[h];if(c===goal)break;const x=c%W,y=c/W|0;for(const[a,b]of[[x+1,y],[x-1,y],[x,y+1],[x,y-1]]){if(a<0||b<0||a>=W||b>=M.h)continue;const n=b*W+a;if(prev[n]>=0||(solid[n]&&n!==goal))continue;prev[n]=c;q.push(n)}}
 if(prev[goal]<0)return[];const out=[];for(let c=goal;c!==q[0];c=prev[c])out.push([c%W,c/W|0]);return out.reverse()}
function movePeople(dt){if(S.map==='mine')return;
 for(const id in V){const l=place(id);let e=ents.npc[id];
  if(!l||l.map!==S.map){if(e){e.t+=dt;if(!l||e.t>1.5)delete ents.npc[id]}continue}
  if(!e){e=ents.npc[id]={x:l.x*TS+8,y:l.y*TS+8,dir:0,path:[],walk:0,t:0}}
  const[x,y]=tileAt(e.x,e.y);const goal=key(l.x,l.y);if(e.goal!==goal){e.goal=goal;e.path=bfs(x,y,l.x,l.y)}
  if(e.path.length&&Math.hypot(e.x-S.px,e.y-S.py)>18){const[a,b]=e.path[0],tx=a*TS+8,ty=b*TS+8,dx=tx-e.x,dy=ty-e.y,d=Math.hypot(dx,dy),sp=30*dt;e.dir=Math.abs(dx)>Math.abs(dy)?(dx>0?2:3):(dy>0?0:1);if(d<=sp){e.x=tx;e.y=ty;e.path.shift()}else{e.x+=dx/d*sp;e.y+=dy/d*sp}e.walk+=dt*6}
  else{e.walk=0;if(Math.hypot(e.x-S.px,e.y-S.py)<26)e.dir=Math.abs(S.px-e.x)>Math.abs(S.py-e.y)?(S.px>e.x?2:3):(S.py>e.y?0:1)}}}
function spawnAnimals(){ents.ani=S.animals.map((a,i)=>{const big=ANIM[a.k].h==='ahir';return{a,x:((big?23:15)+(i*2)%8)*TS,y:(big?13+(i%2):12+(i%2))*TS,vx:0,vy:0,t:0,f:0,dir:1}})}
const aniOut=()=>S.weather==='sun'&&S.season!==3&&S.min<1140;
function moveAnimals(dt){for(const e of ents.ani){e.t-=dt;if(e.t<0){e.t=rnd(1,4);const m=Math.random()<.55?0:1;e.vx=m*rnd(-12,12);e.vy=m*rnd(-6,6);if(e.vx)e.dir=e.vx>0?1:-1}const x=e.x+e.vx*dt,y=e.y+e.vy*dt;if(x>13*TS&&x<30*TS&&y>11*TS&&y<15*TS&&!at(...tileAt(x,y))){e.x=x;e.y=y}if(e.vx||e.vy)e.f+=dt*5}}

/* ---------- what the action button would do ---------- */
const DIRS=[[0,1],[0,-1],[1,0],[-1,0]];
function target(){const d=DIRS[S.dir];return tileAt(S.px+d[0]*12,S.py+d[1]*11)}
const debAt=(x,y)=>(S.deb[S.map]||[]).find(d=>d.x===x&&d.y===y);
const placedAt=(x,y)=>(S.placed[S.map]||[]).find(p=>p.x===x&&p.y===y);
const forageAt=(x,y)=>(S.forage[S.map]||[]).find(p=>p.x===x&&p.y===y);
const inField=(x,y)=>{const f=M.field;return(S.map==='farm'||S.map==='sera')&&f&&x>=f[0]&&y>=f[1]&&x<=f[2]&&y<=f[3]&&ter(x,y)===T_.GRASS&&!(x<9&&y>=24&&S.map==='farm')};
const mature=c=>c&&c.c&&!c.dead&&c.d>=CROPS[c.c].days_;
for(const k in CROPS)CROPS[k].days_=CROPS[k].d;
function intent(){
 if(!M)return null;const[x,y]=target(),[ox,oy]=tileAt(S.px,S.py),sel=S.sel&&have(S.sel)?S.sel:null,it=sel?item(sel):null;
 if(S.map==='mine'){const m=M.mons.find(m=>Math.hypot(m.x-S.px,m.y-S.py)<(m.k===5?44:30));if(m)return{i:['ringi','kilic'],n:'kilic',l:t('Strike','Vur'),run:()=>strike(m),rep:1};
  const n=M.nodes.find(n=>n.x===x&&n.y===y)||M.nodes.find(n=>Math.hypot(n.x*TS+8-S.px,n.y*TS+8-S.py)<19);if(n)return{n:'kazma',l:t('Break','Kır'),run:()=>mineNode(n),rep:1};
  const o=M.objs.find(o=>Math.abs(o.x*TS+8-S.px)<18&&Math.abs(o.y*TS+8-S.py)<18);if(o)return{n:'leave',l:o.act==='down'?t('Go down','İn'):t('Leave','Çık'),run:()=>o.act==='down'?enterMine(mineM.floor+1):leaveMine()};
  if(ter(x,y)===T_.WATER)return{n:'olta',l:t('Fish','Olta at'),run:()=>cast(['m'])};return{n:'kilic',l:t('Swing','Salla'),run:()=>{swing=.25;SFX.cut()}}}
 for(const id in ents.npc){const e=ents.npc[id],d=DIRS[S.dir];if(Math.hypot(e.x-(S.px+d[0]*10),e.y-(S.py+d[1]*10))<15)return{n:'talk',who:id,l:V[id].n,run:()=>talk(id)}}
 for(const e of ents.ani)if(aniOut()&&Math.hypot(e.x-S.px,e.y-S.py)<22)return{n:'pet',l:t('Pet','Sev'),run:()=>pet(e)};
 const s=at(x,y);
 if(s&&s.o&&s.o.act)return{n:'use',l:actName(s.o.act),run:()=>use(s.o)};
 if(s&&s.p)return{n:'use',l:s.p.tree?t('Tree','Ağaç'):nm(s.p.id),run:()=>usePlaced(s.p)};
 const soil=S.soil[S.map]&&S.soil[S.map][key(x,y)];
 if(soil&&soil.c){if(soil.dead)return{n:'kilic',l:t('Clear','Temizle'),run:()=>{soil.c=null;soil.dead=0;SFX.cut()}};if(mature(soil))return{n:'hand',c:soil.c,l:t('Harvest','Topla'),run:()=>harvest(soil),rep:1}}
 const fr=forageAt(x,y)||forageAt(ox,oy);if(fr)return{n:'hand',l:t('Pick','Al'),run:()=>{S.forage[S.map].splice(S.forage[S.map].indexOf(fr),1);give(fr.id,1+(Math.random()<skillLv('orman')*.05?1:0));xp('orman',7)},rep:1};
 const d=debAt(x,y)||debAt(ox,oy);if(d){const tool=d.k==='weed'||d.k==='bush'?'kilic':d.k==='rock'?'kazma':'balta';return{n:tool,l:L(d.k==='weed'?['Cut','Biç']:d.k==='rock'?['Break','Kır']:['Chop','Kes']),run:()=>clear(d,tool),rep:1}}
 if(sel&&!s){const ob=it.c==='esya'?it.i[1]:null;
  if(ob&&S.map!=='sera'||ob==='sprinkler')if(!soil||!soil.c)if(S.map!=='village'&&ter(x,y)!==T_.STAIR)return{n:'item',l:t('Place','Koy'),run:()=>{S.placed[S.map].push({x,y,id:sel});take(sel);SFX.dig();rebuild()}};
  if(it.c==='fidan'&&inField(x,y)&&!soil&&S.map==='farm')return{n:'item',l:t('Plant','Dik'),run:()=>{S.placed.farm.push({x,y,tree:sel.slice(2),age:0,fruit:0});take(sel);SFX.dig();rebuild()}}}
 if(soil){if(!soil.c&&it&&it.c==='tohum'){const c=CROPS[it.crop];return{n:'item',l:t('Sow','Ek'),run:()=>{if(S.map!=='sera'&&!c.s.includes(String(sea()))){toast(t('Not in this season: ','Bu mevsimde yetişmez: ')+SEAS_OF(c));SFX.no();return}soil.c=c.id;soil.d=0;soil.dead=0;take(sel);SFX.dig()},rep:1}}
  if(it&&it.c==='gubre'&&!soil.f)return{n:'item',l:t('Spread','Serp'),run:()=>{soil.f=sel;take(sel);SFX.dig()},rep:1};
  if(!soil.w)return{n:'kova',l:t('Water','Sula'),run:()=>water(x,y),rep:1};
  return{n:'hand',l:t('Watered','Sulandı'),run:()=>{},idle:1}}
 if(inField(x,y)&&!s)return{n:'capa',l:t('Till','Çapala'),run:()=>till(x,y),rep:1};
 if(ter(x,y)===T_.WATER&&!s?.o)return{n:'olta',l:t('Fish','Olta at'),run:()=>cast(S.map==='lake'?['l']:S.map==='hills'?(x>=26?['y']:['s']):S.map==='farm'?['s']:[])};
 return{n:'hand',l:'',run:()=>{},idle:1}}
const SEAS_OF=c=>[...c.s].map(i=>L(SEAS[i])).join(', ');
const actName=a=>{const[k,v]=a.split(':');return k==='shop'?t('Shop','Dükkân'):k==='house'?t('Knock','Kapıyı çal'):({home:t('Home','Ev'),mill:t('Mill','Değirmen'),oda:t('Village hall','Köy odası'),valve:t('Sluice','Savak'),bin:t('Ship','Satış sandığı'),mail:t('Mailbox','Posta'),mine:t('Mine','Maden'),barn:v==='kumes'?t('Coop','Kümes'):t('Barn','Ahır'),feed:t('Feed trough','Yemlik'),collect:t('Basket','Sepet'),site:t('Sign','Tabela'),leave:t('Leave','Çık')}[k]||t('Look','Bak'))};

/* ---------- field work ---------- */
const toolCost=(k,b)=>Math.max(1,b-S.tools[k]*.6);
function act(){if(paused||fishing)return;wake();if(swing>.08)return;const q=intent();if(!q||q.idle)return;q.run();updateHUD()}
function area(x,y){const l=Math.min(S.tools.capa,S.tools.kova)>=0,d=DIRS[S.dir];return[x,y,d,l]}
function line(x,y,n){const d=DIRS[S.dir],o=[];const side=[d[1]?1:0,d[0]?1:0];if(n>=3){for(let i=0;i<3;i++)for(let j=-1;j<2;j++)o.push([x+d[0]*i+side[0]*j,y+d[1]*i+side[1]*j])}else for(let i=0;i<=n*2;i++)o.push([x+d[0]*i,y+d[1]*i]);return o}
function till(x,y){if(!tire(toolCost('capa',2)))return;swing=.28;SFX.dig();for(const[a,b]of line(x,y,S.tools.capa))if(inField(a,b)&&!at(a,b)&&!debAt(a,b)&&!forageAt(a,b)&&!S.soil[S.map][key(a,b)])S.soil[S.map][key(a,b)]={w:S.weather==='rain'&&S.map==='farm'?1:0};puff(x,y,'#93623c')}
function water(x,y){if(!tire(toolCost('kova',1.5)))return;swing=.28;SFX.water();for(const[a,b]of line(x,y,S.tools.kova)){const s=S.soil[S.map][key(a,b)];if(s){s.w=1;puff(a,b,'#77bcc9')}}}
function harvest(s){const c=CROPS[s.c];let n=1+(s.f==='c_iyigubre'&&Math.random()<.35?1:0)+(Math.random()<skillLv('ciftci')*.02?1:0);if(['patates','cilek','yabanmersini','nohut','mercimek'].includes(c.id)&&Math.random()<.3)n++;give(c.id,n);xp('ciftci',6+c.d);if(c.rg){s.d=c.d-c.rg}else{s.c=null;s.d=0;s.f=null}swing=.2}
function clear(d,tool){if(!tire(toolCost(tool,d.k==='weed'?1:3)))return;swing=.28;d.hp-=1+S.tools[tool];(tool==='balta'?SFX.chop:tool==='kazma'?SFX.rock:SFX.cut)();puff(d.x,d.y,tool==='kazma'?'#a59f9f':'#72a848');d.sh=.2;if(d.hp>0)return;
 S.deb[S.map].splice(S.deb[S.map].indexOf(d),1);
 if(d.k==='weed'){give('lif',1);if(Math.random()<.08)give(pick(['t_turp','t_marul','t_bugday']),1)}
 else if(d.k==='bush'){give('lif',3)}
 else if(d.k==='rock'){give('tas',2+ri(2));if(Math.random()<.12)give('kil',1);xp('maden',3)}
 else if(d.k==='log'){give('odun',6+ri(4));if(Math.random()<.3)give('sertodun',1);xp('orman',8)}
 else if(d.k==='stump'){give('sertodun',2+ri(2));give('odun',3);xp('orman',10)}
 else{give('odun',10+ri(6));if(Math.random()<.5)give('recine',1);if(Math.random()<.25)give('sertodun',1);xp('orman',14)}
 rebuild()}
function pet(e){const a=e.a;if(a.pet){toast(a.name+' ♥ '+Math.min(5,a.love/40|0)+'/5');return}a.pet=1;a.love=Math.min(200,a.love+8);float('♥');SFX.heart()}

/* ---------- things that stand on the ground ---------- */
function usePlaced(p){
 if(p.tree){if(p.fruit){give(p.tree,p.fruit);p.fruit=0;xp('orman',8);return}
  return panel(L([TREES[p.tree][0],TREES[p.tree][1]]),p.age<28?t('Still young. ','Daha küçük. ')+(28-p.age)+t(' days.',' gün.'):t('Fruits in: ','Meyve mevsimi: ')+[...TREES[p.tree][2]].map(i=>L(SEAS[i])).join(', '),[[t('Cut it down','Kes'),()=>{S.placed[S.map].splice(S.placed[S.map].indexOf(p),1);give('odun',8);rebuild();shut()}]])}
 const ob=item(p.id).i[1],mac=MACH[ob],sel=S.sel&&have(S.sel)?S.sel:null;
 const pickUp=()=>{S.placed[S.map].splice(S.placed[S.map].indexOf(p),1);give(p.id,1);rebuild();shut()};
 if(ob==='chest')return chest(p);
 if(p.out&&p.t<=0){give(p.out,p.n||1);p.out=null;xp('ciftci',5);return}
 if(p.out)return panel(nm(p.id),t('Working: ','Hazırlanıyor: ')+nm(p.out)+' · '+Math.ceil(p.t/60)+t(' h left',' saat kaldı'),[]);
 if(mac&&sel){const r=machineRecipe(mac,sel);if(r){if(have(sel)<r.need){toast(t('Needs ','Gereken: ')+r.need+' '+nm(sel));SFX.no();return}if(mac.fuel&&!take(mac.fuel,1)){toast(t('Needs coal','Kömür gerek'));SFX.no();return}take(sel,r.need);p.out=r.out;p.n=r.n;p.t=r.min;SFX.dig();float(nm(r.out)+'…');return}}
 const what=mac?Object.keys(S.inv).filter(i=>machineRecipe(mac,i)):[];
 const btns=what.slice(0,12).map(i=>{const r=machineRecipe(mac,i);return[r.need+'× '+nm(i)+' → '+nm(r.out),()=>{S.sel=i;shut();usePlaced(p)},i]});
 btns.push([t('Pick it up','Yerden kaldır'),pickUp]);
 panel(nm(p.id),mac?(what.length?t('What goes in?','Ne koyalım?'):t('Nothing in your bag fits.','Çantanda uygun bir şey yok.')):'',btns)}
function machineRecipe(m,id){if(m.in){const q=m.in[id];return q?{need:q[0],out:q[1],min:q[2],n:1}:null}const q=m.f(item(id));return q?{need:q[1],out:q[0],min:q[2],n:q[3]||1}:null}
function chest(p){p.store=p.store||{};const list=(src,fn)=>Object.keys(src).map(i=>`<button class=cell data-a="${fn}:${i}"><img src="${iconURL(i)}"><i>${src[i]}</i></button>`).join('')||'<p class=dim>–</p>';
 const draw=()=>show(nm(p.id),`<h4>${t('In the chest (tap to take)','Sandıkta (almak için dokun)')}</h4><div class=grid>${list(p.store,'out')}</div><h4>${t('Your bag (tap to store)','Çantan (koymak için dokun)')}</h4><div class=grid>${list(S.inv,'in')}</div>`+(Object.keys(p.store).length?'':`<button class=btn data-a="lift">${t('Pick up the chest','Sandığı kaldır')}</button>`),
  {out:i=>{give(i,p.store[i],1);delete p.store[i];draw()},in:i=>{p.store[i]=(p.store[i]||0)+S.inv[i];delete S.inv[i];if(S.sel===i)S.sel=null;draw()},lift:()=>{S.placed[S.map].splice(S.placed[S.map].indexOf(p),1);give(p.id);rebuild();shut()}});draw()}

/* ---------- buildings and fixtures ---------- */
function use(o){const[k,v]=o.act.split(':');
 if(k==='home')return home();
 if(k==='bin')return binPanel();
 if(k==='shop')return shop(v);
 if(k==='house'){const id=v,e=ents.npc[id];const l=place(id);if(e&&l&&l.map===S.map&&Math.hypot(e.x-S.px,e.y-S.py)<60)return talk(id);return panel(V[id].n,!l?t('The lamp is out. Come by in the morning.','Işıklar sönük. Sabah uğra.'):t('Nobody answers. Perhaps out working.','Açan yok. İşte olmalı.'),[])}
 if(k==='oda')return questPanel();
 if(k==='valve')return F().sluice?panel(t('Sluice','Savak'),F().water?t('Water pours through.','Su gürül gürül geçiyor.'):t('The gate holds. Only a thread of water comes.','Kapak sağlam. Gelen su bir ip kadar.'),[]):questPanel();
 if(k==='mill')return millPanel();
 if(k==='mail')return panel(t('Mailbox','Posta kutusu'),S.day===1&&S.season===0&&S.year===1?t('“Welcome. The list is with İdris. Water your seeds every day. — Hacer”','“Hoş geldin. Liste İdris’te. Tohumunu her gün sula. — Hacer”'):forecast(),[]);
 if(k==='well')return panel(t('Well','Kuyu'),t('Cold and deep. It never ran dry.','Soğuk ve derin. Hiç kurumadı.'),[]);
 if(k==='clock')return panel(t('Clock tower','Saat kulesi'),clockText(),[]);
 if(k==='fountain')return panel(t('Fountain','Çeşme'),F().sluice?t('The water is cold enough to hurt your teeth.','Su diş kamaştıracak kadar soğuk.'):t('Dry. Leaves in the basin.','Kuru. Yalakta yaprak.'),[]);
 if(k==='willow')return panel(t('The old willow','Koca söğüt'),t('Ribbons with wishes tied to the branches.','Dallarda dilek kurdeleleri.'),[]);
 if(k==='board'){const f=FEST[S.season],bd=Object.values(V).filter(p=>p.bd[0]===S.season&&p.bd[1]>=S.day).sort((a,b)=>a.bd[1]-b.bd[1]).slice(0,4);return panel(t('Notice board','İlan tahtası'),`${L(f.n)}: ${L(SEAS[S.season])} ${f.d}\n${t('Birthdays','Doğum günleri')}: ${bd.map(p=>p.n+' '+p.bd[1]).join(', ')||'–'}\n${forecast()}`,[])}
 if(k==='mine')return mineGate();
 if(k==='greenhouse')return S.build.sera?setMap('sera',8,11):panel(t('Old greenhouse','Eski sera'),t('The panes are broken. The carpenter could mend it.','Camları kırık. Marangoz onarabilir.'),[]);
 if(k==='leave')return setMap('farm',5,29);
 if(k==='site')return panel(t('A place for animals','Hayvan yeri'),v==='kumes'?t('Ask the carpenter for a coop.','Kümes için marangoza git.'):t('Ask the carpenter for a barn.','Ahır için marangoza git.'),[]);
 if(k==='barn'){const list=S.animals.filter(a=>ANIM[a.k].h===v);return panel(actName(o.act),(list.map(a=>`${a.name} (${L(ANIM[a.k].n)}) ♥${Math.min(5,a.love/40|0)}`).join('\n')||t('Empty. The shepherd in the hills sells animals.','Boş. Yamaçtaki çoban hayvan satıyor.'))+`\n${t('Hay in the trough','Yemlikte saman')}: ${S.feed[v]}`,[])}
 if(k==='feed'){const n=have('saman');if(n){S.feed[v]+=n;delete S.inv.saman;float(t('Trough filled: ','Yemlik doldu: ')+S.feed[v]);SFX.dig()}else toast(t('Hay in trough: ','Yemlikte saman: ')+S.feed[v]+t(' (buy hay at the shepherd or grocer)',' (samanı çobandan ya da bakkaldan al)'));return}
 if(k==='collect'){const nest=S.nest[v],ids=Object.keys(nest);if(!ids.length)return toast(t('Nothing yet.','Henüz bir şey yok.'));for(const i of ids){give(i,nest[i]);delete nest[i]}xp('ciftci',6)}}
const forecast=()=>t('Tomorrow: ','Yarın: ')+({sun:t('sunny','güneşli'),rain:t('rain','yağmurlu'),snow:t('snow','karlı')})[S.tomorrow];
const clockText=()=>`${String(S.min/60%24|0).padStart(2,'0')}:${String((S.min%60/10|0)*10).padStart(2,'0')}`;
function home(){const btns=[[t('Sleep until morning','Sabaha kadar uyu'),()=>{shut();sleep(false)}],[t('Cook','Yemek yap'),cookPanel],[t('Craft','Eşya yap'),craftPanel]];
 panel(t('Home','Ev'),t('Sleeping saves the game.','Uyuyunca oyun kaydedilir.')+(F().married?'\n'+V[F().married].n+t(' is here with you.',' evin neşesi.'):''),btns)}
function binPanel(){const list=Object.keys(S.inv).filter(i=>item(i).p>0&&!['esya'].includes(item(i).c)&&item(i).c!=='yuzuk');
 const sum=()=>Object.entries(S.ship).reduce((a,[k,n])=>a+item(k).p*n,0);
 const draw=()=>show(t('Shipping chest','Satış sandığı'),`<p>${t('Paid in the morning','Parası sabah gelir')}: <b>${money(sum())}</b></p><div class=grid>${Object.keys(S.inv).filter(i=>list.includes(i)&&S.inv[i]).map(i=>`<button class=cell data-a="put:${i}" title="${esc(nm(i))}"><img src="${iconURL(i)}"><i>${S.inv[i]}</i><u>${item(i).p}</u></button>`).join('')||'<p class=dim>'+t('Nothing to sell.','Satılacak bir şey yok.')+'</p>'}</div><p class=dim>${t('Tap a stack to put it in.','Sandığa koymak için dokun.')}</p>`+(Object.keys(S.ship).length?`<button class=btn data-a="undo">${t('Take everything back','Hepsini geri al')}</button>`:''),
  {put:i=>{S.ship[i]=(S.ship[i]||0)+S.inv[i];delete S.inv[i];if(S.sel===i)S.sel=null;SFX.coin();draw()},undo:()=>{for(const k in S.ship)give(k,S.ship[k],1);S.ship={};draw()}});draw()}

/* ---------- shops ---------- */
const SHOPN={bakkal:['Rifat’s shop','Rifat’ın bakkalı','rifat'],firin:['Bakery','Fırın','zehra'],kahve:['Coffee house','Kahvehane','cemal'],demir:['Smithy','Demirci','haydar'],marangoz:['Carpenter','Marangoz','yaren'],coban:['Shepherd','Çoban','veli'],doktor:['Clinic','Sağlık ocağı','lale'],salih:['Salih’s stall','Salih’in tezgâhı','salih']};
function stock(k){const list=[];const sell=(id,p)=>list.push({id,p:p||IT[id].buy||IT[id].p*2});
 if(k==='bakkal'){for(const c in CROPS)if(CROPS[c].s.includes(String(S.season))||S.build.sera)sell('t_'+c);for(const tr in TREES)sell('f_'+tr);['un','bulgur','pirinc','seker','cay','aycicekyag','yogurt','saman'].forEach(i=>sell(i))}
 if(k==='firin')['pide','simit','borek','pogaca','gozleme','un'].forEach(i=>sell(i,i==='un'?60:Math.round(IT[i].p*1.4)));
 if(k==='kahve')[['turkkahve',140],['demlicay',60],['ayran',220],['kahve',90],['cay',60]].forEach(q=>sell(q[0],q[1]));
 if(k==='demir')[['komur',60],['bakir',160],['demir',300],['odun',12],['tas',10],['c_bomba',120]].forEach(q=>sell(q[0],q[1]));
 if(k==='marangoz')[['odun',12],['sertodun',60],['recine',40],['c_cit',12],['c_bank',120]].forEach(q=>sell(q[0],q[1]));
 if(k==='coban')sell('saman',18);
 if(k==='doktor')[['c_ilac',90],['adacayi',20]].forEach(q=>sell(q[0],q[1]));
 if(k==='salih'){const r=rng(S.year*400+S.season*40+S.day);const pool=['lokum','safran','incir','bal','kumas','yakut','ametist','f_zeytin','f_nar','kahve','peynir','t_safran','t_karpuz','spor'];for(let i=0;i<6;i++){const id=pool.splice(r()*pool.length|0,1)[0];sell(id,Math.round((IT[id].buy||IT[id].p)*1.8))}}
 return list}
function shop(k){const[en,tr,keeper]=SHOPN[k];const s=npcS(keeper);s.met=1;
 if((S.min<540||S.min>1140)&&k!=='coban')return panel(t(en,tr),t('Closed. Open 9:00 to 19:00.','Kapalı. 09:00 ile 19:00 arası açık.'),[]);
 const draw=()=>{let h=`<div class=keeper><canvas id=kf width=64 height=64></canvas><p>${esc(L(V[keeper].say[S.day%V[keeper].say.length]))}</p></div><p class=cash>${money(S.money)}</p>`;const on={};
  if(k==='demir'){h+='<h4>'+t('Better tools','Alet yükselt')+'</h4>';for(const tool in S.tools){const lv=S.tools[tool];if(lv>=3)continue;const[c,bar,n]=UPG[lv];h+=row('up:'+tool,null,L(MATN[lv+1])+' '+L(TOOLN[tool]).toLocaleLowerCase(TR?'tr':'en'),`${money(c)} + ${n}× ${nm(bar)} (${have(bar)})`,S.money>=c&&have(bar)>=n)}
   on.up=tool=>{const[c,bar,n]=UPG[S.tools[tool]];S.money-=c;take(bar,n);S.tools[tool]++;SFX.fanfare();draw()}}
  if(k==='marangoz'){h+='<h4>'+t('Building','Yapı işleri')+'</h4>';
   const B=[['kumes',t('Chicken coop','Kümes'),2000,{odun:120},!S.build.kumes],['ahir',t('Barn','Ahır'),4500,{odun:200,tas:80},!S.build.ahir],['sera',t('Mend the greenhouse','Serayı onar'),6000,{sertodun:16,tas:100},!S.build.sera&&F().wheel],['house',t('Bigger house','Evi büyüt'),8000,{odun:250,sertodun:20},S.house<2]];
   for(const[id,n,c,need,can]of B)if(can)h+=row('build:'+id,null,n,money(c)+' + '+needText(need),S.money>=c&&canPay(need));
   on.build=id=>{const q=B.find(b=>b[0]===id);S.money-=q[2];payNeed(q[3]);if(id==='house'){S.house=2;S.maxE+=20}else S.build[id]=1;SFX.fanfare();toast(t('Done by morning light: ','Sabaha hazır: ')+q[1]);setMap(S.map);draw()}}
  if(k==='coban'){h+='<h4>'+t('Animals','Hayvanlar')+'</h4>';for(const a in ANIM){const q=ANIM[a],n=S.animals.filter(x=>ANIM[x.k].h===q.h).length,ok=S.build[q.h]&&n<6;h+=row('ani:'+a,null,L(q.n),money(q.p)+(S.build[q.h]?'':' · '+(q.h==='kumes'?t('needs a coop','kümes gerek'):t('needs a barn','ahır gerek'))),ok&&S.money>=q.p)}
   on.ani=a=>{S.money-=ANIM[a].p;const used=S.animals.map(x=>x.name),name=PETN.map(L).find(n=>!used.includes(n))||L(ANIM[a].n);S.animals.push({k:a,name,love:20,days:0,pet:0});SFX.heart();toast(t('Welcome home, ','Hoş geldin, ')+name);draw()}}
  h+='<h4>'+t('For sale','Satılık')+'</h4>';const list=stock(k);
  for(const q of list)h+=row('buy:'+q.id,q.id,nm(q.id),money(q.p)+(have(q.id)?' · '+t('have ','elde ')+have(q.id):''),S.money>=q.p);
  on.buy=id=>{const q=list.find(x=>x.id===id);if(S.money<q.p)return;S.money-=q.p;give(id,1,1);SFX.coin();if(IT[id].c==='tohum'&&!S.sel)S.sel=id;draw()};
  on.buy10=id=>{for(let i=0;i<10;i++)on.buy(id)};
  show(t(en,tr),h,on,true);$('#kf').getContext('2d').drawImage(face(keeper,'h'),0,0)};draw()}
const needText=need=>Object.entries(need).map(([k,v])=>v+'× '+needN(k)+' ('+countNeed(k)+')').join(', ');
function row(a,id,title,sub,ok){return`<button class="row${ok?'':' no'}" ${ok?`data-a="${a}"`:''}>${id?`<img src="${iconURL(id)}">`:''}<span><b>${esc(title)}</b><small>${esc(sub)}</small></span></button>`}

/* ---------- cooking, making ---------- */
function cookPanel(){const draw=()=>{const ks=Object.values(DISH).filter(recipeKnown).sort((a,b)=>canPay(b.need)-canPay(a.need));
 show(t('Kitchen','Ocak başı'),`<p class=dim>${ks.length}/${Object.keys(DISH).length} ${t('recipes known. Friends teach more.','tarif biliyorsun. Dostlar yenisini öğretir.')}</p>`+ks.map(d=>row('c:'+d.id,d.id,nm(d.id),needText(d.need)+' · +'+item(d.id).e+(d.b?' · '+L(BUFF[d.b[0]]):''),canPay(d.need))).join(''),{c:id=>{payNeed(DISH[id].need);give(id);draw()}},true)};draw()}
function craftPanel(){const draw=()=>{const ks=Object.values(CRAFT).filter(craftKnown).sort((a,b)=>canPay(b.need)-canPay(a.need));
 show(t('Workbench','Tezgâh'),ks.map(c=>row('c:'+c.id,c.id,nm(c.id)+(c.k>1?' ×'+c.k:''),needText(c.need)+(have(c.id)?' · '+t('have ','elde ')+have(c.id):''),canPay(c.need))).join(''),{c:id=>{payNeed(CRAFT[id].need);give(id,CRAFT[id].k);if(item(id).c==='esya'||item(id).c==='gubre')S.sel=id;draw()}},true)};draw()}
function millPanel(){if(!F().mill)return questPanel();
 const draw=()=>{const ks=Object.keys(MACH.mill.in);show(t('The mill','Değirmen'),`<p class=dim>${t('The stone turns. Grinding is instant.','Taş dönüyor. Öğütme hemen.')}</p>`+ks.map(i=>{const[n,out]=MACH.mill.in[i];return row('g:'+i,i,n+'× '+nm(i)+' → '+nm(out),t('have ','elde ')+have(i),have(i)>=n)}).join(''),{g:i=>{const[n,out]=MACH.mill.in[i];let k=0;while(take(i,n))k++;give(out,k);draw()}})};draw()}

/* ---------- the story ---------- */
function questPanel(){const q=QUEST[S.quest];if(!F().intro)return panel(t('Village hall','Köy odası'),t('İdris wants a word with you first.','Önce İdris’le konuş.'),[]);
 if(!q)return panel(t('The mill','Değirmen'),t('The creek runs, the wheel turns. The days are yours.','Dere akıyor, çark dönüyor. Günler senin.'),[]);
 const draw=()=>{const got=S.given;let h=`<p class=dim>${S.quest+1}/4</p><p>${esc(L(q.t))}</p>`;let full=true;
  for(const[k,n]of Object.entries(q.need)){const g_=got[k]||0;if(g_<n)full=false;h+=row('g:'+k,k,nm(k)+'  '+g_+'/'+n,g_>=n?t('complete','tamam'):t('in bag: ','çantada: ')+have(k),g_<n&&have(k)>0)}
  show(L(q.n),h,{g:k=>{const n=Math.min(have(k),q.need[k]-(got[k]||0));take(k,n);got[k]=(got[k]||0)+n;SFX.coin();if(Object.entries(q.need).every(([a,b])=>(got[a]||0)>=b))return finish();draw()}})};draw()}
function finish(){const q=QUEST[S.quest],i=S.quest;S.quest++;S.given={};F()[['sluice','wheel','mill','source'][i]]=1;if(i===3){F().water=1;S.build.sera=1}shut();SFX.fanfare();
 setMap(S.map);const lines=[['h',q.done[0],q.done[1]]];if(i===3)lines.push(...ENDING);
 for(const p of['idris','hacer'])npcS(p).pts+=100;
 scene('idris',lines,null,()=>{if(i===3)panel(t('The End','Son'),t(`Year ${S.year}, ${S.stats.days} days. The wheel is turning again. The farm, the village and the mine are yours to live in for as long as you like.`,`${S.year}. yıl, ${S.stats.days} gün. Çark yeniden dönüyor. Çiftlik, köy ve maden dilediğin kadar senin.`),[]);save()})}

/* ---------- talk ---------- */
function scene(id,lines,choices,done){paused=true;const box=$('#talk');box.hidden=false;let i=0;const v=id==='me'?{n:''}:V[id],fc=$('#tface').getContext('2d');
 const draw=()=>{const[m,en,tr]=lines[i];fc.clearRect(0,0,64,64);fc.drawImage(face(id,m),0,0);$('#tname').textContent=v.n;$('#tline').textContent=t(en,tr);$('#tch').innerHTML='';box.onclick=next;
  if(i===lines.length-1&&choices){box.onclick=null;for(const c of choices){const b=document.createElement('button');b.textContent=c[0];b.onclick=e=>{e.stopPropagation();c[1]()};$('#tch').append(b)}}else $('#tch').innerHTML='<small>▼</small>'};
 const next=()=>{wake();if(++i<lines.length){tone(520,.03,'square',.02);draw()}else{box.hidden=true;box.onclick=null;paused=false;done&&done();updateHUD()}};draw()}
const closeTalk=()=>{$('#talk').hidden=true;paused=false;updateHUD()};
function talk(id){const v=V[id],s=npcS(id),h=hearts(id);
 if(id==='idris'&&!F().intro){return scene(id,INTRO,null,()=>{F().intro=1;s.met=1;give('c_sandik',1,1);toast(t('Sluice list added. You got a chest.','Savak listesi alındı. Bir sandık verildi.'));save()})}
 for(const need of[3,6,8])if(h>=need&&v.sc[need]&&!s.seen[need]){s.seen[need]=1;SFX.heart();return scene(id,v.sc[need].map(q=>q),null,()=>{s.pts+=30})}
 if(!s.talk){s.talk=1;s.pts=Math.min(1000,s.pts+15)}s.met=1;
 let line=v.say[(S.day+S.season+id.length)%v.say.length];
 if(S.season===v.bd[0]&&S.day===v.bd[1])line=['It is my birthday today. I was not going to mention it.','Bugün doğum günüm. Söylemeyecektim aslında.'];
 else if(S.weather==='rain'&&S.day%2)line=['Good rain. The fields will not need you today.','Güzel yağmur. Tarla bugün seni aramaz.'];
 else if(F().married===id)line=['Come home early tonight. I will keep the soup warm.','Akşam erken gel. Çorbayı sıcak tutarım.'];
 else if(F().water&&S.day%3===0)line=['I can hear the wheel from my pillow. I sleep better.','Çarkın sesi yastığa kadar geliyor. İyi uyuyorum.'];
 const ch=[[t('Bye','Hoşça kal'),closeTalk]];
 if(!s.gift)ch.push([t('Give a gift','Hediye ver'),()=>{$('#talk').hidden=true;giftPanel(id)}]);
 const sk=Object.keys(SHOPN).find(k=>SHOPN[k][2]===id);if(sk&&S.min>=540&&S.min<=1140&&(sk!=='salih'||(S.day-1)%7===6))ch.push([t('Shop','Alışveriş'),()=>{$('#talk').hidden=true;paused=false;shop(sk)}]);
 if(id==='idris'&&QUEST[S.quest])ch.push([t('The list','Liste'),()=>{$('#talk').hidden=true;paused=false;questPanel()}]);
 if(v.marry&&!F().married&&h>=8&&have('c_yuzuk'))ch.push([t('Offer the willow ring','Söğüt yüzüğünü uzat'),()=>{take('c_yuzuk');F().married=id;s.pts=1000;closeTalk();SFX.fanfare();scene(id,[['s','Is this what I think it is?','Bu düşündüğüm şey mi?'],['h','Yes. Obviously yes. Put it on me before I talk too much.','Evet. Tabii ki evet. Ben fazla konuşmadan tak.']],null,save)}]);
 scene(id,[[h>=5?'h':'n',line[0],line[1]]],ch)}
function giftPanel(id){const v=V[id],s=npcS(id);const ids=Object.keys(S.inv).filter(i=>!['esya','gubre','alet','tohum','yem'].includes(item(i).c)||i==='c_yuzuk').filter(i=>i!=='c_yuzuk');
 paused=true;const draw=()=>show(t('Gift for ','Hediye: ')+v.n,`<p class=dim>♥ ${hearts(id)}/10</p><div class=grid>${ids.map(i=>`<button class=cell data-a="g:${i}" title="${esc(nm(i))}"><img src="${iconURL(i)}"><i>${have(i)}</i></button>`).join('')}</div>`,{g:i=>{take(i,1);const base=i.split(':')[0],loved=v.love.includes(i)||v.love.includes(base),liked=v.like.includes(i)||v.like.includes(base),junk=item(i).c==='cop';let p=loved?90:liked?50:junk?-30:18;if(S.season===v.bd[0]&&S.day===v.bd[1])p*=3;s.pts=clamp(s.pts+p,0,1000);s.gift=1;s.met=1;shut();SFX[p>40?'heart':'get']();
  const r=loved?['h','This is my favourite. How did you know?','En sevdiğim şey. Nereden bildin?']:liked?['h','Oh, I like this. Thank you.','Aa, bunu severim. Sağ ol.']:junk?['a','Is this... rubbish?','Bu... çöp mü?']:['n','Thank you. Kind of you.','Teşekkür ederim. İncelik etmişsin.'];scene(id,[r])}});draw()}

/* ---------- festivals ---------- */
function festival(){const f=FEST[S.season],k=S.year+'.'+S.season;if(S.fest[k]||S.map!=='village'||paused)return;S.fest[k]=1;SFX.fanfare();
 const done=(msg,pts)=>{for(const id in V){const s=npcS(id);s.pts=Math.min(1000,s.pts+pts);s.met=1}S.min=Math.max(S.min,1200);shut();panel(L(f.n),msg,[])};
 panel(L(f.n),L(f.t),f.c.map(c=>[t(c[0],c[1]),()=>{const e=c[2];
  if(e==='seed'){const list=Object.keys(CROPS).filter(x=>CROPS[x].s.includes(String((S.season+(S.day>20?1:0))%4)));give('t_'+pick(list),8);return done(t('Someone presses a paper of seeds into your hand.','Biri avucuna bir külah tohum sıkıştırıyor.'),25)}
  if(e==='fish'){const n=S.stats.fish,win=n>=10;const prize=win?1500:200;S.money+=prize;return done(win?t('Your reputation precedes you. First prize: ','Namın yürümüş. Birincilik ödülü: ')+money(prize):t('A small fish and a consolation prize: ','Ufak bir balık ve teselli ödülü: ')+money(prize),30)}
  if(e==='show'){const best=Object.keys(S.inv).filter(i=>['sebze','meyve','cicek','hayvan','imal','balik'].includes(item(i).c)).sort((a,b)=>item(b).p-item(a).p)[0];if(!best)return done(t('Your basket is empty. You clap for the others.','Sepetin boş. Başkalarını alkışlıyorsun.'),20);const prize=item(best).p*5;S.money+=prize;return done(nm(best)+t(' wins a ribbon and ',' kurdele aldı, ödül: ')+money(prize),35)}
  if(e==='give'){const d=Object.keys(S.inv).find(i=>item(i).c==='yemek'||item(i).c==='meyve');if(d){take(d);return done(nm(d)+t(' goes round the table. Everyone remembers.',' elden ele dolaştı. Herkes unutmaz.'),60)}return done(t('Your pockets are empty but the stove is warm.','Cebin boş ama soba sıcak.'),20)}
  if(e==='all')return done(t('By the end of the night even İdris is smiling.','Gecenin sonunda İdris bile gülümsüyor.'),40);
  S.energy=S.maxE;return done(t('You come home singed, fed and happy.','Eve isli, tok ve keyifli dönüyorsun.'),40)}]))}

/* ---------- fishing ---------- */
function cast(places){if(!places.length)return toast(t('Nothing bites here.','Burada balık tutmaz.'));if(!tire(toolCost('olta',4)))return;swing=.3;SFX.water();const bait=take('c_yem',1);
 const[x,y]=target(),d=DIRS[S.dir];fishing={x:x*TS+8+d[0]*14,y:y*TS+8+d[1]*14,wait:rnd(1.2,bait?3:5.5),bite:0,places};float(t('Tap when it bites','Vurunca dokun'))}
function hook(){const f=fishing;if(!f||f.game)return;if(f.bite<=0){fishing=null;return toast(t('Reeled in too soon.','Erken çektin.'))}
 const h=S.min/60,list=Object.values(FISH).filter(q=>[...q.w].some(w=>f.places.includes(w))&&q.s.includes(String(S.season))&&h>=q.h0&&h<q.h1&&(q.wt!=='r'||S.weather==='rain'));
 let fish=null;if(list.length&&Math.random()>.1){const w=list.map(q=>q.leg?(S.stats['leg_'+q.id]?0:.35+skillLv('balikci')*.05):12-q.st);let r=Math.random()*w.reduce((a,b)=>a+b,0);fish=list[w.findIndex(v=>(r-=v)<0)]}
 if(!fish){fishing=null;return give(pick(['cizme','teneke','gazete']))}
 f.game={fish,zone:Math.max(34,74+S.tools.olta*12+skillLv('balikci')*3-fish.st*4),z:0,zv:0,y:80,ty:80,p:34,t:0,hold:0};$('#fish').hidden=false;paused=true}
function fishStep(dt){const q=fishing&&fishing.game;if(!q)return;const H=240,st=q.fish.st;q.t-=dt;if(q.t<0){q.t=rnd(.4,1.6-st*.08);q.ty=rnd(8,H-8)}q.y+=clamp(q.ty-q.y,-1,1)*(36+st*15)*dt+Math.sin(performance.now()/90)*st*.12;q.y=clamp(q.y,6,H-6);
 q.zv+=(q.hold?620:-520)*dt;q.zv*=.93;q.z+=q.zv*dt;if(q.z<0){q.z=0;q.zv=0}if(q.z>H-q.zone){q.z=H-q.zone;q.zv=0}
 const on=q.y>=q.z&&q.y<=q.z+q.zone;q.p+=(on?24:-(8+st))*dt;
 $('#fz').style.cssText=`bottom:${q.z}px;height:${q.zone}px;opacity:${on?1:.6}`;$('#ff').style.bottom=(q.y-8)+'px';$('#fp').style.height=clamp(q.p,0,100)+'%';
 if(q.p>=100){const f=q.fish;end();S.stats.fish++;if(f.leg)S.stats['leg_'+f.id]=1;const cm=f.cm[0]+ri(f.cm[1]-f.cm[0]);give(f.id,1);xp('balikci',8+st*3);panel(nm(f.id),cm+' cm'+(f.leg?' · '+t('A legend!','Efsane!'):''),[])}
 else if(q.p<=0){end();toast(t('It got away.','Kaçtı.'));SFX.no()}
 function end(){fishing=null;$('#fish').hidden=true;paused=false;$('#fimg').src=''}}

/* ---------- the mine ---------- */
function mineGate(){const btns=[[t('Floor 1','1. kat'),()=>{shut();enterMine(1)}]];for(let f=5;f<=Math.min(S.deep,60);f+=5)btns.push([f+t('. floor (lift)','. kat (asansör)'),()=>{shut();enterMine(f)}]);
 panel(t('Old quarry mine','Eski maden'),t('Deepest reached: ','En derin: ')+S.deep+'/60',btns)}
function enterMine(f){f=Math.min(60,f);mineM=mineMap(f,(S.year*997+S.season*101+S.day*31+f*13+ri(999))|0);mineM.floor=f;S.deep=Math.max(S.deep,f);
 if(f%10===5){const[x,y]=mineM.spots.start;mineM.fill(x+2,y-1,3,2,T_.WATER);mineM.nodes=mineM.nodes.filter(n=>!(n.x>=x+2&&n.x<x+5&&n.y>=y-1&&n.y<y+1));mineM.mons=mineM.mons.filter(m=>ter(...tileAt(m.x,m.y))!==T_.WATER)}
 setMap('mine',...mineM.spots.start);toast(f+t('. floor','. kat'))}
function leaveMine(){mineM=null;setMap('hills',18,9);S.dir=0}
function ladder(x,y){if(M.floor>=60||M.objs.some(o=>o.act==='down'))return;M.put('ladder',x,y,{act:'down'});toast(t('A way down.','Aşağı inen bir yol.'));SFX.fanfare()}
function mineNode(n){if(!tire(toolCost('kazma',2.5)))return;swing=.28;SFX.rock();n.hp-=1+S.tools.kazma+(skillLv('maden')>5?1:0);n.sh=.18;puff(n.x,n.y,'#a59f9f');if(n.hp>0)return;M.nodes.splice(M.nodes.indexOf(n),1);
 const bonus=Math.random()<skillLv('maden')*.04?1:0;if(n.b<0)give(Math.random()<.3?'sutasi':'kuvars',1);else if(!n.b){give('tas',1+ri(2));if(Math.random()<.06)give('komur',1)}else give([0,'bakirc','demirc','altinc','ametist','firuze','yakut','kuvars','komur','camur'][n.b],1+bonus+(n.b<4?ri(2):0));xp('maden',n.b?8:3);
 if(Math.random()<1/(M.nodes.length/2+2)||!M.nodes.length)ladder(n.x,n.y);rebuild()}
function strike(m){if(swing>.05)return;swing=.3;const dmg=8+S.tools.kilic*7+skillLv('guc')+ri(5);m.hp-=dmg;m.fl=.15;SFX.hit();float(''+dmg,m.x,m.y-14);const d=Math.hypot(m.x-S.px,m.y-S.py)||1;if(m.k!==5){const x=m.x+(m.x-S.px)/d*10,y=m.y+(m.y-S.py)/d*10;if(!at(...tileAt(x,y))){m.x=x;m.y=y}}
 if(m.hp<=0){M.mons.splice(M.mons.indexOf(m),1);xp('guc',m.k===5?400:10+m.k*3);if(m.k===5){give('sutasi',1);give('altin',5);toast(t('The sleeper lies down again. You take the water stone.','Uyuyan yeniden yattı. Su taşını aldın.'))}else{if(Math.random()<.6)give(['camur','kabuk','zar','spor','kor'][m.k],1);if(!M.mons.length&&!M.objs.some(o=>o.act==='down'))ladder(...tileAt(m.x,m.y))}}}
function moveMons(dt){if(S.map!=='mine')return;for(const m of M.mons){m.fl=Math.max(0,(m.fl||0)-dt);const dx=S.px-m.x,dy=S.py-m.y,d=Math.hypot(dx,dy)||1;if(d<110){const sp=m.sp*dt,x=m.x+dx/d*sp,y=m.y+dy/d*sp;if(m.k===2||!at(...tileAt(x,m.y)))m.x=x;if(m.k===2||!at(...tileAt(m.x,y)))m.y=y}
  if(d<(m.k===5?22:11)&&hurtT<=0){hurtT=1.1;S.hp-=Math.max(2,m.dmg-skillLv('guc'));SFX.hurt();if(S.hp<=0){S.hp=0;updateHUD();toast(t('You black out…','Gözün karardı…'));for(const k of Object.keys(S.inv))if(item(k).c==='madde'&&Math.random()<.5)S.inv[k]=Math.ceil(S.inv[k]/2);mineM=null;S.map='farm';return sleep(true)}updateHUD()}}}

/* ---------- night and morning ---------- */
function weatherRoll(season,day){const r=Math.random();if(day===14)return'sun';return season===3?(r<.3?'snow':'sun'):r<[.22,.1,.28][season]?'rain':'sun'}
function sleep(fainted){paused=true;fishing=null;$('#fish').hidden=true;$('#fade').classList.add('on');
 setTimeout(()=>{const sold=Object.entries(S.ship).reduce((a,[k,n])=>a+item(k).p*n,0);S.money+=sold;S.stats.ship+=sold;S.ship={};const lost=fainted?Math.min(500,S.money*.05|0):0;S.money-=lost;const left=Math.max(0,1560-S.min)+360;
  const notes=[];const wasSeason=S.season;S.day++;S.stats.days++;if(S.day>28){S.day=1;S.season=(S.season+1)%4;if(!S.season)S.year++;notes.push(L(SEAS[S.season])+t(' has come.',' geldi.'))}
  S.weather=S.day===1&&S.weather==='snow'&&S.season!==3?'sun':S.tomorrow;if(S.season!==3&&S.weather==='snow')S.weather='rain';if(S.season===3&&S.weather==='rain')S.weather='snow';S.tomorrow=weatherRoll(S.season,S.day+1);S.min=360;S.energy=fainted?Math.round(S.maxE*.6):S.maxE;S.hp=100;S.buff=null;
  let died=0;
  for(const mapn of['farm','sera']){const soil=S.soil[mapn],pl=S.placed[mapn];
   for(const k in soil){const s=soil[k];if(s.c&&!s.dead){const c=CROPS[s.c];if(mapn==='farm'&&S.season!==wasSeason&&!c.s.includes(String(S.season))){s.dead=1;died++}else if(s.w)s.d+=s.f==='c_hizgubre'?1.34:s.f==='c_gubre'||s.f==='c_iyigubre'?1.15:1}
    if(!s.c&&Math.random()<.18&&!s.f){delete soil[k];continue}s.w=S.weather==='rain'&&mapn==='farm'?1:0}
   for(const p of pl)if(!p.tree&&item(p.id).i[1]==='sprinkler'){const v=item(p.id).ov||0,r=v===2?2:1;for(let dy=-r;dy<=r;dy++)for(let dx=-r;dx<=r;dx++){if(!v&&Math.abs(dx)+Math.abs(dy)>1)continue;const s=soil[key(p.x+dx,p.y+dy)];if(s)s.w=1}}}
  if(F().married){let n=0;for(const k in S.soil.farm){const s=S.soil.farm[k];if(s.c&&!s.w&&n<14){s.w=1;n++}}if(Math.random()<.4){const d=pick(['menemen','gozleme','sutlac','demlicay']);give(d,1,1);notes.push(V[F().married].n+t(' made you ',' senin için hazırladı: ')+nm(d))}}
  const scare=S.placed.farm.filter(p=>!p.tree&&item(p.id).i[1]==='scarecrow');let crows=0;
  for(const k in S.soil.farm){const s=S.soil.farm[k],[x,y]=k.split(',').map(Number);if(s.c&&!s.dead&&crows<2&&S.stats.days>6&&Math.random()<.012&&!scare.some(p=>Math.abs(p.x-x)<=6&&Math.abs(p.y-y)<=6)){s.c=null;s.d=0;crows++}}
  if(crows)notes.push(t('Crows took ','Kargalar götürdü: ')+crows+t(' plants. A scarecrow would help.',' fide. Korkuluk işe yarar.'));if(died)notes.push(died+t(' plants died with the season.',' fide mevsim dönünce kurudu.'));
  for(const mapn in S.placed)for(const p of S.placed[mapn]){if(p.tree){p.age++;if(p.age>=28&&TREES[p.tree][2].includes(String(S.season)))p.fruit=Math.min(3,(p.fruit||0)+(p.age%3===0?1:0));else if(!TREES[p.tree][2].includes(String(S.season)))p.fruit=0;continue}if(p.out)p.t-=left;if(item(p.id).i[1]==='hive'&&!p.out&&S.season!==3){p.days=(p.days||0)+1;if(p.days>=4){p.days=0;p.out='bal';p.n=1;p.t=0}}}
  for(const a of S.animals){const q=ANIM[a.k],h=q.h;if(S.feed[h]>0||aniOut()){if(S.feed[h]>0&&!aniOut())S.feed[h]--;a.days++;if(a.days%q.ev===0){const n=a.love>=160&&Math.random()<.4?2:1;S.nest[h][q.out]=(S.nest[h][q.out]||0)+n}}else{a.love=Math.max(0,a.love-6);notes.push(a.name+t(' went hungry.',' aç kaldı.'))}a.pet=0}
  const farm=S.deb.farm;const freeAt=(x,y)=>!farm.some(d=>d.x===x&&d.y===y)&&!S.soil.farm[key(x,y)]&&!S.placed.farm.some(p=>p.x===x&&p.y===y);
  for(let i=0;i<(S.day===1?14:2);i++){const x=2+ri(27),y=19+ri(11);if(freeAt(x,y)&&!(x<9&&y>22)&&farm.length<150)farm.push({x,y,k:S.season===3?'rock':pick(['weed','weed','weed','rock','log']),v:ri(3),hp:2})}
  for(const d of farm)d.hp=Math.max(1,d.hp||HPD[d.k]);
  if(S.deb.hills.length<60)for(let i=0;i<5;i++){const x=2+ri(13),y=15+ri(13),k=pick(['tree','rock','weed']);if(!S.deb.hills.some(d=>Math.abs(d.x-x)<2&&Math.abs(d.y-y)<2))S.deb.hills.push({x,y,k,v:ri(3),hp:HPD[k]})}
  spawnForage();for(const id in S.npc){S.npc[id].talk=0;S.npc[id].gift=0}
  gcache={};setMap('farm',8,12);S.dir=0;save();$('#fade').classList.remove('on');
  const msg=[`${L(SEAS[S.season])} ${S.day}, ${t('year','yıl')} ${S.year} · ${({sun:t('sunny','güneşli'),rain:t('rainy','yağmurlu'),snow:t('snowy','karlı')})[S.weather]}`];if(sold)msg.push(t('Sales: ','Satış geliri: ')+money(sold));if(fainted)msg.push(t('Someone carried you home. Lost: ','Biri seni eve taşıdı. Kayıp: ')+money(lost));
  const bd=Object.values(V).find(p=>p.bd[0]===S.season&&p.bd[1]===S.day);if(bd)msg.push(t('Birthday today: ','Bugün doğum günü: ')+bd.n);if(S.day===FEST[S.season].d)msg.push(L(FEST[S.season].n)+t(': go to the village after 10.',': saat 10’dan sonra köye in.'));
  panel(t('Morning','Günaydın'),msg.concat(notes).join('\n'),[]);if(sold)SFX.coin()},900)}
function spawnForage(){const where={farm:'f',village:'f',hills:'oy',lake:'l'};S.forage={};
 for(const mapn in where){const list=FORAGE.filter(f=>f[3].includes(String(S.season))&&[...f[4]].some(c=>where[mapn].includes(c))).map(f=>f[0]);if(!list.length)continue;const m=MAPS[mapn](S),out=[],n=mapn==='hills'?9:mapn==='village'?3:5;
  for(let i=0;i<60&&out.length<n;i++){const x=2+ri(m.w-4),y=3+ri(m.h-5),c=m.ter[y*m.w+x];if(!(c===T_.GRASS||(mapn==='lake'&&c===T_.SAND)))continue;if(m.lev[y*m.w+x]!==m.lev[(y+1)*m.w+x])continue;let hit=false;for(const o of m.objs)if(o.s)footprint(o,(a,b)=>{if(a===x&&b===y)hit=true});if(!hit&&!(S.deb[mapn]||[]).some(d=>d.x===x&&d.y===y)&&!(S.soil[mapn]||{})[key(x,y)])out.push({x,y,id:pick(list)})}
  S.forage[mapn]=out}}

/* ---------- loop ---------- */
const keys={},joy={on:0,id:-1,x:0,y:0,dx:0,dy:0};
function step(dt){
 if(swing>0)swing-=dt;if(hurtT>0)hurtT-=dt;
 for(const p of floats)p.t-=dt;floats=floats.filter(p=>p.t>0);for(const p of parts){p.t-=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=90*dt}parts=parts.filter(p=>p.t>0);
 if(paused)return;
 const before=S.min/10|0;S.min+=dt/.7;if((S.min/10|0)!==before){updateHUD();if(S.map!=='mine'){for(const mapn in S.placed)for(const p of S.placed[mapn])if(p.out&&p.t>0)p.t-=10;if(M.objs.some(o=>o.sunday))rebuild();const f=FEST[S.season];if(S.map==='village'&&S.day===f.d&&S.min>=600)festival()}if((S.min/10|0)===144)toast(t('It is past midnight. Time for bed.','Gece yarısını geçti. Yatma vakti.'))}
 if(S.min>=1560){toast(t('You fall asleep where you stand.','Olduğun yerde uyuyakaldın.'));return sleep(true)}
 let dx=0,dy=0;if(joy.on){dx=joy.dx;dy=joy.dy}dx+=(keys.ArrowRight||keys.KeyD?1:0)-(keys.ArrowLeft||keys.KeyA?1:0);dy+=(keys.ArrowDown||keys.KeyS?1:0)-(keys.ArrowUp||keys.KeyW?1:0);
 const d=Math.hypot(dx,dy);
 if(fishing&&!fishing.game){const f=fishing;if(f.wait>0){f.wait-=dt;if(f.wait<=0){f.bite=1;float('!',f.x,f.y-10);tone(880,.12);if(navigator.vibrate)navigator.vibrate(40)}}else{f.bite-=dt;if(f.bite<=0){fishing=null;toast(t('It got away.','Kaçtı.'))}}if(d>.3)fishing=null}
 if(d>.18&&swing<=.1){const m=Math.min(1,d),sp=(62+buff('hiz')*16)*m*dt,vx=dx/d*sp,vy=dy/d*sp;S.dir=Math.abs(dx)>Math.abs(dy)*1.1?(dx>0?2:3):(dy>0?0:1);
  const from=tileAt(S.px,S.py);const stuck=!free(S.px,S.py,from);
  if(stuck){S.px+=vx;S.py+=vy}else{if(free(S.px+vx,S.py,from))S.px+=vx;if(free(S.px,S.py+vy,from))S.py+=vy}
  S.px=clamp(S.px,4,M.w*TS-4);S.py=clamp(S.py,4,M.h*TS-4);const a=walkT/1|0;walkT+=dt*7*m;if((walkT/2|0)!==(a/2|0))SFX.step();
  const[tx,ty]=tileAt(S.px,S.py);for(const e of M.exits)if(tx>=e.x&&tx<e.x+e.w&&ty>=e.y&&ty<e.y+e.h){setMap(e.to,e.tx,e.ty);return}}
 else walkT=0;
 if(holdAct){holdT-=dt;if(holdT<=0){holdT=.34;const q=intent();if(q&&q.rep)act()}}
 movePeople(dt);moveAnimals(dt);moveMons(dt)}
const float=(s,x,y)=>{if(x===undefined){x=S.px;y=S.py-26-floats.filter(f=>f.t>.9).length*9}floats.push({s,x,y,t:1.3})};
function puff(x,y,c){for(let i=0;i<7;i++)parts.push({x:x*TS+8+rnd(-5,5),y:y*TS+9+rnd(-3,3),vx:rnd(-25,25),vy:rnd(-55,-10),t:rnd(.2,.45),c})}

/* ---------- drawing ---------- */
function resize(){const w=innerWidth,h=innerHeight;K=clamp(Math.round(Math.min(w,h*1.3)/190),2,5);VW=Math.ceil(w/K);VH=Math.ceil(h/K);cv.width=VW;cv.height=VH;cv.style.width=VW*K+'px';cv.style.height=VH*K+'px';dark.width=VW;dark.height=VH;g.imageSmoothingEnabled=false}
const weather=[];
function render(now){if(!S||!M||!G)return;const W=M.w*TS,H=M.h*TS;
 const cx=Math.round(W<=VW?(W-VW)/2:clamp(S.px-VW/2,0,W-VW)),cy=Math.round(H<=VH?(H-VH)/2:clamp(S.py-VH/2-8,0,H-VH));
 g.setTransform(1,0,0,1,0,0);g.fillStyle=S.map==='mine'||S.map==='sera'?'#0d0a14':'#1c2c24';g.fillRect(0,0,VW,VH);g.translate(-cx,-cy);
 g.drawImage(G.cv,0,0);
 const x0=Math.max(0,cx/TS|0),x1=Math.min(M.w-1,(cx+VW)/TS|0),y0=Math.max(0,cy/TS|0),y1=Math.min(M.h-1,(cy+VH)/TS|0);
 for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++)if(M.ter[y*M.w+x]===T_.WATER){const v=h2(x,y,7),ph=(now/900+v*5)%3;if(ph<1){g.fillStyle='rgba(230,250,255,'+(.5*Math.sin(ph*3.14))+')';g.fillRect(x*TS+(v*11|0)+(ph*3|0),y*TS+(h2(x,y,8)*13|0),3,1)}}
 const soil=S.soil[S.map]||{};
 for(const k in soil){const[x,y]=k.split(',').map(Number),s=soil[k];const m=(soil[key(x,y-1)]?1:0)|(soil[key(x+1,y)]?2:0)|(soil[key(x,y+1)]?4:0)|(soil[key(x-1,y)]?8:0);g.drawImage(soilTile(m,s.w,S.season,(x+y*3)%3),x*TS,y*TS);if(s.f){g.fillStyle='#d8c090';g.fillRect(x*TS+3,y*TS+12,2,1);g.fillRect(x*TS+11,y*TS+4,2,1)}}
 const list=[];const push=(y,f)=>list.push([y,f]);
 const sprite=(o,x,y,alpha)=>{if(alpha<1)g.globalAlpha=alpha;g.drawImage(o.cv,Math.round(x-o.ax),Math.round(y-o.ay));g.globalAlpha=1};
 const lights=[];const seaArt=S.map==='mine'?0:S.map==='sera'?1:S.season;
 for(const o of M.objs){if(!visible(o))continue;const fx=o.x*TS+8,fy=o.y*TS+14;if(fx<cx-90||fx>cx+VW+90||fy<cy-10||fy>cy+VH+170)continue;
  let v=o.v;if(o.spin)v=(now/110|0)%8;const b=obj(o.n,seaArt,v);
  const over=b.h>40&&S.py<fy-10&&S.py>fy-b.ay+6&&Math.abs(S.px-fx)<b.w/2;
  push(b.flat?-1e9:fy,()=>sprite(b,fx,fy,over?.5:1));
  if(b.lit&&(S.map==='mine'||S.min>1080||o.lamp&&S.min>1050))for(const q of b.lit)lights.push([fx-b.ax+q[0]+q[2]/2,fy-b.ay+q[1]+q[3]/2,o.lamp?46:26,fx-b.ax+q[0],fy-b.ay+q[1],q[2],q[3]])}
 if(S.map!=='mine'){
  for(const d of S.deb[S.map]||[]){const fx=d.x*TS+8,fy=d.y*TS+13;if(fx<cx-40||fx>cx+VW+40||fy<cy-10||fy>cy+VH+90)continue;d.sh=Math.max(0,(d.sh||0)-.016);const sx=d.sh?Math.sin(now/20)*1.6:0;
   const name=d.k==='tree'?['mese','cam','mese'][d.v%3]:d.k;const b=obj(name,S.season,d.v);const over=d.k==='tree'&&S.py<fy-6&&S.py>fy-b.ay&&Math.abs(S.px-fx)<b.w/2.4;push(b.flat?-1e8:fy,()=>sprite(b,fx+sx,fy,over?.5:1))}
  for(const k in soil){const s=soil[k];if(!s.c)continue;const[x,y]=k.split(',').map(Number),c=CROPS[s.c];const st=s.d>=c.d?3:s.d<=0?0:s.d<c.d*.4?1:2;const im=cropArt(s.c,st);push(y*TS+12,()=>{if(s.dead){g.globalAlpha=.55;g.filter='sepia(1) brightness(.7)'}g.drawImage(im,x*TS-1,y*TS-11);g.globalAlpha=1;g.filter='none';if(st===3&&!s.dead&&(now/500|0)%2){g.fillStyle='#fff6cc';g.fillRect(x*TS+13,y*TS-6,1,3);g.fillRect(x*TS+12,y*TS-5,3,1)}})}
  for(const f of S.forage[S.map]||[]){const im=icon(f.id);push(f.y*TS+12,()=>{g.fillStyle='rgba(20,10,30,.25)';g.fillRect(f.x*TS+4,f.y*TS+13,8,2);g.drawImage(im,f.x*TS+2,f.y*TS+2,12,12)})}
  for(const p of S.placed[S.map]||[]){const fx=p.x*TS+8,fy=p.y*TS+14;
   if(p.tree){const v=p.age<10?0:p.age<28?1:p.fruit?3:2;const b=obj('f_'+p.tree,S.season,v);push(fy,()=>sprite(b,fx,fy,S.py<fy-6&&S.py>fy-b.ay&&Math.abs(S.px-fx)<b.w/2.4?.5:1));continue}
   const ob=item(p.id).i[1];
   if(/^p_/.test(ob)){push(-9e8,()=>{const tah=ob==='p_tahta';for(let i=0;i<4;i++){const u=i&1?8:1,v=i&2?8:1;g.fillStyle=tah?'#96643c':'#979088';g.fillRect(p.x*TS+u,p.y*TS+v,7,6);g.fillStyle=tah?'#cf9f63':'#cfc7b4';g.fillRect(p.x*TS+u,p.y*TS+v,7,1)}});continue}
   let v=item(p.id).ov||0;if(ob==='fence'||ob==='stonefence'){const same=(x,y)=>S.placed[S.map].some(q=>q.x===x&&q.y===y&&!q.tree&&item(q.id).i[1]===ob);v=(same(p.x,p.y-1)?1:0)|(same(p.x+1,p.y)?2:0)|(same(p.x,p.y+1)?4:0)|(same(p.x-1,p.y)?8:0)}
   const b=obj(ob,S.season,v);push(fy,()=>{sprite(b,fx,fy,1);if(p.out&&p.t<=0){const y=fy-b.ay-14+Math.sin(now/220)*2;g.fillStyle='#fff6e0';g.fillRect(fx-7,y,14,14);g.drawImage(icon(p.out),fx-6,y+1,12,12)}});
   if(b.lit&&S.min>1080)lights.push([fx,fy-14,ob==='lamp'?52:38])}
 }else{
  for(const n of M.nodes){const fx=n.x*TS+8,fy=n.y*TS+14;n.sh=Math.max(0,(n.sh||0)-.016);const b=n.b<0?obj('crystal',0,1):obj('node',0,n.b+n.k*100);push(fy,()=>sprite(b,fx+(n.sh?Math.sin(now/20)*1.5:0),fy,1));if(n.b<0||n.b>3&&n.b<8)lights.push([fx,fy-6,18])}
  for(const m of M.mons){const im=monArt(m.k,(now/260|0)%2);push(m.y+4,()=>{g.fillStyle='rgba(0,0,0,.3)';g.fillRect(m.x-6,m.y+3,12,2);if(m.fl)g.filter='brightness(3)';g.drawImage(im,Math.round(m.x-im.width/2),Math.round(m.y-im.height+6-(m.k===2?6:0)));g.filter='none';if(m.hp<m.max){g.fillStyle='#1c1226';g.fillRect(m.x-10,m.y-im.height+2,20,3);g.fillStyle='#e0503a';g.fillRect(m.x-9,m.y-im.height+3,18*m.hp/m.max,1)}});if(m.k===4||m.k===3||m.k===5)lights.push([m.x,m.y-8,m.k===5?60:24])}
 }
 const shadow=(x,y,w=10)=>{g.fillStyle='rgba(24,18,48,.28)';g.beginPath();g.ellipse(x,y,w/2,2.4,0,0,7);g.fill()};
 for(const id in ents.npc){const e=ents.npc[id];push(e.y+4,()=>{shadow(e.x,e.y+4);g.drawImage(fig(id,e.dir,e.walk?(e.walk|0)%4:0),Math.round(e.x-12),Math.round(e.y-29));const s=S.npc[id];if((!s||!s.talk)){g.fillStyle='#fff6e0';g.fillRect(e.x-1,e.y-34+Math.sin(now/300)*1.5,2,4)}})}
 for(const e of ents.ani)if(aniOut()){const im=animArt(e.a.k,(e.vx||e.vy)?(e.f|0)%2:0);push(e.y+4,()=>{shadow(e.x,e.y+4,im.width*.6);g.save();g.translate(Math.round(e.x),Math.round(e.y+5));g.scale(e.dir,1);g.drawImage(im,-im.width/2,-im.height);g.restore();if(!e.a.pet){g.fillStyle='#f06a8a';g.fillRect(e.x-1,e.y-im.height+Math.sin(now/300),3,2)}})}
 push(S.py+4,()=>{shadow(S.px,S.py+4);if(hurtT>0&&(now/80|0)%2)g.globalAlpha=.4;g.drawImage(fig('me',S.dir,swing>.14?4:swing>0?5:walkT?(walkT|0)%4:0),Math.round(S.px-12),Math.round(S.py-29));g.globalAlpha=1});
 list.sort((a,b)=>a[0]-b[0]);for(const q of list)q[1]();
 if(fishing&&!fishing.game){const f=fishing;g.strokeStyle='rgba(255,255,255,.7)';g.beginPath();g.moveTo(S.px,S.py-16);g.quadraticCurveTo((S.px+f.x)/2,S.py-30,f.x,f.y);g.stroke();g.fillStyle='#e0402e';g.fillRect(f.x-2,f.y-2+(f.bite>0&&f.wait<=0?2:Math.sin(now/300)),4,3);if(f.wait<=0){g.fillStyle='#ffd860';g.fillRect(S.px-1,S.py-40,3,7);g.fillRect(S.px-1,S.py-31,3,3)}}
 for(const p of parts){g.fillStyle=p.c;g.fillRect(p.x|0,p.y|0,2,2)}
 /* target tile */
 const q=!paused&&intent();if(q&&!q.idle&&q.n!=='talk'&&q.n!=='pet'){const[x,y]=target();g.strokeStyle='rgba(255,246,204,.75)';g.strokeRect(x*TS+.5,y*TS+.5,15,15)}
 drawActIcon(q);
 /* light */
 const mine=S.map==='mine';let a=mine?.5:clamp((S.min-1080)/200,0,1)*.6;if(!mine&&S.weather!=='sun'&&S.map!=='sera')a=Math.max(a,.16);
 g.setTransform(1,0,0,1,0,0);
 if(!mine&&S.min>1000&&S.min<1200){g.fillStyle=`rgba(255,120,40,${.14*(1-Math.abs(S.min-1100)/100)})`;g.fillRect(0,0,VW,VH)}
 if(a>0){dg.setTransform(1,0,0,1,0,0);dg.globalCompositeOperation='source-over';dg.clearRect(0,0,VW,VH);dg.fillStyle=`rgba(18,14,52,${a})`;dg.fillRect(0,0,VW,VH);dg.globalCompositeOperation='destination-out';
  const hole=(x,y,r)=>{if(x<-r||y<-r||x>VW+r||y>VH+r)return;const gr=dg.createRadialGradient(x,y,2,x,y,r);gr.addColorStop(0,'rgba(0,0,0,.95)');gr.addColorStop(1,'rgba(0,0,0,0)');dg.fillStyle=gr;dg.beginPath();dg.arc(x,y,r,0,7);dg.fill()};
  hole(S.px-cx,S.py-cy-10,mine?86:40);for(const l of lights)hole(l[0]-cx,l[1]-cy,l[2]+Math.sin(now/170+l[0])*1.2);g.drawImage(dark,0,0);
  g.globalCompositeOperation='lighter';for(const l of lights)if(l[3]!==undefined&&!mine){g.fillStyle=`rgba(255,180,70,${a*.55})`;g.fillRect(Math.round(l[3]-cx),Math.round(l[4]-cy),l[5],l[6])}g.globalCompositeOperation='source-over'}
 /* sky */
 if(S.map!=='mine'&&S.map!=='sera'){const kind=S.weather!=='sun'?S.weather:S.season===2?'leaf':S.season===0?'petal':S.season===1&&S.min>1180?'fly':null,want=kind==='rain'?90:kind==='snow'?70:kind?10:0;
  if(weather.k!==kind){weather.length=0;weather.k=kind}while(weather.length<want)weather.push({x:Math.random()*VW,y:Math.random()*VH,s:rnd(.6,1.4),p:Math.random()*9});
  for(const p of weather){if(kind==='rain'){p.y+=4.6*p.s;p.x-=1.1;g.fillStyle='rgba(190,215,255,.6)';g.fillRect(p.x|0,p.y|0,1,4)}else if(kind==='fly'){p.x+=Math.sin(now/600+p.p)*.3;p.y+=Math.cos(now/800+p.p)*.3;g.fillStyle=`rgba(230,255,120,${.5+Math.sin(now/300+p.p)*.5})`;g.fillRect(p.x|0,p.y|0,1,1)}else{p.y+=(kind==='snow'?.45:.3)*p.s;p.x+=Math.sin(now/700+p.p)*.4;g.fillStyle=kind==='snow'?'#fff':kind==='leaf'?'#d8702a':'#fbd3da';g.fillRect(p.x|0,p.y|0,kind==='snow'&&p.s<1?1:2,kind==='snow'&&p.s<1?1:2)}if(p.y>VH){p.y=-4;p.x=Math.random()*VW}if(p.x<0)p.x+=VW;if(p.x>VW)p.x-=VW}}
 g.font='8px Sogut,monospace';g.textAlign='center';for(const f of floats){const x=Math.round(f.x-cx),y=Math.round(f.y-cy-(1.3-f.t)*9);g.fillStyle='#1c1226';for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])g.fillText(f.s,x+a,y+b);g.fillStyle='#fff6cc';g.fillText(f.s,x,y)}
}
let actKey='';
function drawActIcon(q){const c=$('#act canvas'),k=q?q.n+(q.l||'')+(S.sel||'')+(q.who||'')+(q.c||''):'';if(k===actKey)return;actKey=k;const x=c.getContext('2d');x.clearRect(0,0,16,16);x.imageSmoothingEnabled=false;
 if(!q)return;$('#act span').textContent=q.l||'';$('#act').classList.toggle('idle',!!q.idle);
 let im=q.n==='item'?icon(S.sel):q.c?icon(q.c):q.who?face(q.who,'h'):TOOLS[q.n]||TOOLS.hand;if(q.who){x.drawImage(im,8,4,48,48,0,0,16,16)}else x.drawImage(im,0,0)}
const TOOLS={};
function toolArt(){const mk_=f=>{const p=P(16,16);f(p);p.outline(.6);return p.cv()},W_='#a8703c',I_='#a8b0c0';
 TOOLS.capa=mk_(p=>{p.line(3,14,11,4,W_,2).rect(8,2,7,3,I_).rect(13,4,2,3,I_)});TOOLS.balta=mk_(p=>{p.line(4,14,11,3,W_,2).poly([[8,1],[15,3],[14,9],[10,6]],I_)});
 TOOLS.kazma=mk_(p=>{p.line(4,14,10,4,W_,2).line(3,5,9,2,I_,2).line(9,2,14,7,I_,2)});TOOLS.kilic=mk_(p=>{p.line(4,14,7,10,W_,3).line(8,9,12,3,I_,2).line(12,3,9,1,I_,2)});
 TOOLS.kova=mk_(p=>{p.rect(4,6,7,8,'#5a9ab5').rect(10,8,4,2,'#5a9ab5').rect(13,6,2,2,'#a4cfd8').line(5,5,8,3,I_).line(8,3,10,5,I_)});TOOLS.olta=mk_(p=>{p.line(2,14,13,2,W_,2).vl(13,3,8,'#e8e8f8').rect(12,11,2,2,'#e0402e')});
 TOOLS.hand=mk_(p=>{p.ell(8,10,4,4,'#ecb78c').rect(5,3,2,6,'#ecb78c').rect(8,2,2,6,'#fad3ab').rect(11,4,2,5,'#ecb78c')});TOOLS.talk=TOOLS.hand;TOOLS.pet=mk_(p=>ICON_.heart(p,ramp5('#e8506a')));
 TOOLS.use=mk_(p=>{p.rect(4,2,9,13,W_).rect(5,3,7,11,'#87583a').rect(10,8,1,2,'#f2c84a')});TOOLS.leave=mk_(p=>{p.rect(4,2,2,13,W_).rect(10,2,2,13,W_);for(const y of[4,8,12])p.rect(5,y,6,1,W_)})}

/* ---------- panels ---------- */
let handlers={},wasPaused=false;
function show(title,html,on,keep){const box=$('#panel'),body=box.querySelector('.body'),sc=keep&&!box.hidden?body.scrollTop:0;paused=true;box.hidden=false;box.querySelector('b').textContent=title;body.innerHTML=html;body.scrollTop=sc;handlers=on||{}}
function panel(title,text,btns){show(title,`<p class=pre>${esc(text||'')}</p>`+(btns||[]).map((b,i)=>`<button class="btn" data-a="b:${i}">${b[2]?`<img src="${iconURL(b[2])}">`:''}${esc(b[0])}</button>`).join(''),{b:i=>btns[i][1]()})}
function shut(){$('#panel').hidden=true;paused=!$('#talk').hidden||!$('#title').hidden;$('#tabs').hidden=true;updateHUD()}
$('#panel').addEventListener('click',e=>{wake();if(e.target.id==='panel'||e.target.closest('.x'))return shut();const b=e.target.closest('[data-a]');if(!b)return;const a=b.dataset.a,i=a.indexOf(':'),k=i<0?a:a.slice(0,i),v=i<0?'':a.slice(i+1);const tab=b.closest('#tabs');if(tab)return menu(v);tone(440,.03,'square',.02);handlers[k]&&handlers[k](v)});
let tabNow='bag';
function menu(tab){tabNow=tab||tabNow;const T=[['bag',t('Bag','Çanta')],['craft',t('Make','Yap')],['folk',t('People','Köylüler')],['log',t('Journal','Günlük')],['set',t('Settings','Ayarlar')]];$('#tabs').hidden=false;$('#tabs').innerHTML=T.map(q=>`<button data-a="tab:${q[0]}" class="${q[0]===tabNow?'on':''}">${q[1]}</button>`).join('');
 if(tabNow==='bag')bag();else if(tabNow==='craft')craftPanel();else if(tabNow==='folk')folkPanel();else if(tabNow==='log')logPanel();else settings()}
function bag(pickId){const ids=Object.keys(S.inv);const id=pickId||S.sel;const it=id&&have(id)?item(id):null;
 let h=`<div class=grid>${ids.map(i=>`<button class="cell${i===id?' on':''}" data-a="p:${i}" title="${esc(nm(i))}"><img src="${iconURL(i)}"><i>${S.inv[i]}</i></button>`).join('')||'<p class=dim>'+t('Your bag is empty.','Çantan boş.')+'</p>'}</div>`;
 if(it){const bits=[it.p?t('Sells for ','Satış: ')+money(it.p):'',it.e?t('Energy +','Enerji +')+it.e:'',it.crop?SEAS_OF(CROPS[it.crop])+' · '+CROPS[it.crop].d+t(' days',' gün'):''].filter(Boolean).join(' · ');
  h+=`<div class=info><b>${esc(nm(id))}</b><small>${esc(bits)}</small>`;if(['tohum','gubre','esya','fidan'].includes(it.c))h+=`<button class=btn data-a="hold:${id}">${t('Hold it','Eline al')}</button>`;if(it.e>0)h+=`<button class=btn data-a="eat:${id}">${it.c==='ilac'?t('Use','Kullan'):t('Eat','Ye')}</button>`;h+='</div>'}
 h+=`<p class=dim>${t('Tools','Aletler')}: ${Object.keys(S.tools).map(k=>L(MATN[S.tools[k]])+' '+L(TOOLN[k]).toLocaleLowerCase(TR?'tr':'en')).join(', ')}</p>`;
 show(t('Bag','Çanta'),h,{p:i=>{if(['tohum','gubre','esya','fidan'].includes(item(i).c))S.sel=i;bag(i)},hold:i=>{S.sel=i;shut()},eat:i=>{const q=item(i);take(i);S.energy=Math.min(S.maxE,S.energy+q.e);S.hp=Math.min(100,S.hp+q.e*.5);if(q.c==='ilac')S.hp=100;if(q.b)S.buff={k:q.b[0],a:q.b[1],until:S.min+q.b[2]*60};SFX.get();toast(t('Energy +','Enerji +')+q.e+(q.b?' · '+L(BUFF[q.b[0]]):''));updateHUD();bag(have(i)?i:null)}},true)}
function folkPanel(){const list=Object.values(V).filter(v=>npcS(v.id).met).sort((a,b)=>hearts(b.id)-hearts(a.id));
 show(t('People','Köylüler'),list.map(v=>`<div class=row><canvas width=64 height=64 data-f="${v.id}"></canvas><span><b>${v.n}</b><small>${esc(L(v.role))} · ${t('birthday','doğum günü')} ${L(SEAS[v.bd[0]])} ${v.bd[1]}${F().married===v.id?' · '+t('married','evli'):v.marry?' · '+t('single','bekâr'):''}</small><em>${'♥'.repeat(hearts(v.id))}<s>${'♥'.repeat(10-hearts(v.id))}</s></em></span></div>`).join('')||`<p class=dim>${t('You have not met anyone yet.','Henüz kimseyle tanışmadın.')}</p>`,{});
 document.querySelectorAll('[data-f]').forEach(c=>c.getContext('2d').drawImage(face(c.dataset.f,'h'),0,0))}
function logPanel(){const q=QUEST[S.quest];let h=`<h4>${t('The mill','Değirmen')} ${S.quest}/4</h4><p>${esc(!F().intro?t('Find İdris by the path near your door.','Kapının yanındaki yolda İdris’i bul.'):q?L(q.t):t('The creek runs again.','Dere yeniden akıyor.'))}</p>`;
 if(q&&F().intro)h+=Object.entries(q.need).map(([k,n])=>`<p class=dim>${esc(nm(k))} ${S.given[k]||0}/${n}</p>`).join('');
 h+=`<h4>${t('Skills','Beceriler')}</h4>`+Object.keys(S.skills).map(k=>`<p>${L(SKILLS[k])} <b>${lvl(k)}</b></p>`).join('')+`<h4>${t('Records','Kayıtlar')}</h4><p class=dim>${t('Days','Gün')} ${S.stats.days} · ${t('Sales','Satış')} ${money(S.stats.ship)} · ${t('Fish','Balık')} ${S.stats.fish} · ${t('Mine floor','Maden katı')} ${S.deep}/60</p>
 <h4>${t('How to play','Nasıl oynanır')}</h4><p class=dim>${t('Drag on the left to walk. The round button does whatever suits the spot in front of you: till, sow, water, pick, chop, talk, fish. Pick what to sow from the small slot above it. Sleep at home to end the day and save.','Yürümek için sol tarafta sürükle. Yuvarlak düğme önündeki yere ne yakışıyorsa onu yapar: çapala, ek, sula, topla, kes, konuş, olta at. Ne ekeceğini üstündeki küçük kutudan seç. Günü bitirip kaydetmek için evde uyu.')}</p>`;
 show(t('Journal','Günlük'),h,{})}
function settings(){const draw=()=>show(t('Settings','Ayarlar'),`<button class=btn data-a="s">${t('Sound effects','Ses efektleri')}: ${S.sound?t('on','açık'):t('off','kapalı')}</button><button class=btn data-a="m">${t('Music','Müzik')}: ${S.music?t('on','açık'):t('off','kapalı')}</button><button class=btn data-a="q">${t('Save and go to the title','Kaydet ve başa dön')}</button><p class=dim>${t('The game also saves when you sleep or leave.','Uyuduğunda ve oyundan çıktığında da kaydedilir.')}</p>`,
 {s:()=>{S.sound=S.sound?0:1;draw()},m:()=>{S.music=S.music?0:1;draw()},q:()=>{if(S.map==='mine')leaveMine();save();$('#panel').hidden=true;$('#tabs').hidden=true;title()}});draw()}
function chooseSel(){const ids=Object.keys(S.inv).filter(i=>['tohum','gubre','esya','fidan'].includes(item(i).c));
 show(t('What to hold','Eline ne alacaksın'),`<div class=grid>${ids.map(i=>`<button class="cell${i===S.sel?' on':''}" data-a="p:${i}"><img src="${iconURL(i)}"><i>${S.inv[i]}</i><u>${esc(nm(i))}</u></button>`).join('')}</div><button class=btn data-a="none">${t('Empty hands','Elim boş kalsın')}</button>`,{p:i=>{S.sel=i;shut()},none:()=>{S.sel=null;shut()}})}

/* ---------- HUD ---------- */
let toastT;
function toast(s){const e=$('#toast');e.textContent=s;e.classList.add('on');clearTimeout(toastT);toastT=setTimeout(()=>e.classList.remove('on'),2600)}
function updateHUD(){if(!S)return;$('#date').textContent=`${DAYN[(S.day-1)%7]} ${S.day} ${L(SEAS[S.season])}`;$('#time').textContent=clockText()+' '+({sun:S.min>1140?'☾':'☀',rain:'☂',snow:'❄'})[S.weather];$('#money').textContent=money(S.money);
 $('#en i').style.height=clamp(S.energy/S.maxE*100,0,100)+'%';$('#hp').hidden=S.map!=='mine'&&S.hp>=100;$('#hp i').style.height=clamp(S.hp,0,100)+'%';
 const sel=S.sel&&have(S.sel);$('#sel img').src=sel?iconURL(S.sel):'';$('#sel img').style.visibility=sel?'visible':'hidden';$('#sel i').textContent=sel?have(S.sel):'';actKey=''}

/* ---------- input ---------- */
cv.addEventListener('pointerdown',e=>{wake();if(fishing&&!fishing.game)return hook();if(joy.on||paused)return;joy.on=1;joy.id=e.pointerId;joy.x=e.clientX;joy.y=e.clientY;joy.dx=joy.dy=0;const j=$('#joy');j.style.left=e.clientX+'px';j.style.top=e.clientY+'px';j.hidden=false;try{cv.setPointerCapture(e.pointerId)}catch(_){}});
cv.addEventListener('pointermove',e=>{if(!joy.on||e.pointerId!==joy.id)return;let dx=(e.clientX-joy.x)/42,dy=(e.clientY-joy.y)/42;const d=Math.hypot(dx,dy);if(d>1){dx/=d;dy/=d}joy.dx=dx;joy.dy=dy;$('#joy i').style.transform=`translate(${dx*30}px,${dy*30}px)`});
const joyEnd=e=>{if(e&&e.pointerId!==joy.id)return;joy.on=0;joy.dx=joy.dy=0;$('#joy').hidden=true;$('#joy i').style.transform=''};
cv.addEventListener('pointerup',joyEnd);cv.addEventListener('pointercancel',joyEnd);
$('#act').addEventListener('pointerdown',e=>{e.preventDefault();wake();if(fishing&&!fishing.game)return hook();act();holdAct=1;holdT=.45});
for(const ev of['pointerup','pointercancel','pointerleave'])$('#act').addEventListener(ev,()=>holdAct=0);
$('#sel').onclick=()=>{wake();if(!paused)chooseSel()};$('#bag').onclick=()=>{wake();if(!paused)menu('bag')};$('#menu').onclick=()=>{wake();if(!paused)menu('log')};
const fh=v=>e=>{e.preventDefault();if(fishing&&fishing.game)fishing.game.hold=v};$('#fish').addEventListener('pointerdown',fh(1));addEventListener('pointerup',fh(0));addEventListener('pointercancel',fh(0));
addEventListener('keydown',e=>{keys[e.code]=1;if(!S||!$('#title').hidden)return;if(e.code==='Space'||e.code==='KeyE'){e.preventDefault();wake();if(!$('#talk').hidden){$('#talk').click()}else if(fishing){if(fishing.game)fishing.game.hold=1;else hook()}else act()}if(e.code==='Escape'){if(!$('#panel').hidden)shut();else if(!paused)menu('set')}if(e.code==='KeyI'&&!paused)menu('bag')});
addEventListener('keyup',e=>{keys[e.code]=0;if((e.code==='Space'||e.code==='KeyE')&&fishing&&fishing.game)fishing.game.hold=0});
document.addEventListener('visibilitychange',()=>{if(!document.hidden||!S||!$('#title').hidden)return;joyEnd();holdAct=0;save();if(!paused&&!fishing)menu('set')});
addEventListener('pagehide',()=>{if(S&&$('#title').hidden)save()});
addEventListener('resize',resize);

/* ---------- title ---------- */
function title(){paused=true;const T=$('#title');T.hidden=false;document.body.classList.add('titled');$('#tnew').textContent=t('New game','Yeni oyun');$('#tcont').textContent=t('Continue','Devam et');$('#tcont').hidden=!HAS();$('#tsub').textContent=t('A field, a silent mill, a dry creek','Bir tarla, susmuş bir değirmen, kuru bir dere');
 if(!S||!M){const demo=fresh(0);demo.min=1020;S=demo;S.map='x';setMap('farm',14,16)}
 $('#looks').hidden=true}
function start(s){S=s;$('#title').hidden=true;document.body.classList.remove('titled');paused=false;mineM=null;gcache={};figReset();ME_ART=()=>FOLKART['me'+(S.look||0)];figReset();const m=S.map;S.map='x';const px=S.px,py=S.py;setMap(m,undefined);S.px=px;S.py=py;resize()}
$('#tcont').onclick=()=>{wake();const s=load();if(s)start(s)};
$('#tnew').onclick=()=>{wake();const l=$('#looks');if(HAS()&&!confirm(t('Start over? Your saved farm will be erased.','Baştan mı? Kayıtlı çiftliğin silinecek.')))return;l.hidden=false;$('#looks p').textContent=t('Who came to Söğütlü?','Söğütlü’ye kim geldi?');document.querySelectorAll('#looks canvas').forEach((c,i)=>{const x=c.getContext('2d');x.clearRect(0,0,24,36);x.drawImage(figure(FOLKART['me'+i],0,0).cv(),0,0);c.onclick=()=>{const s=fresh(i);S=s;spawnForage();start(s);save();toast(t('Someone is waiting by your door.','Kapının önünde biri bekliyor.'))}})};
function frame(now){const dt=Math.min(.05,(now-last)/1000||0);last=now;if(S&&M){if($('#title').hidden){step(dt);fishStep(dt);music(dt)}render(now)}requestAnimationFrame(frame)}
resize();toolArt();title();requestAnimationFrame(frame);
window.__sg={get S(){return S},get M(){return M},get fishing(){return fishing},get swing(){return swing},act,intent,sleep,setMap,enterMine,talk,shop,menu,shut,give,use,finish,cast,hook,start,fresh,get paused(){return paused},ents,target,solidAt:(x,y)=>at(x,y)};
})();
