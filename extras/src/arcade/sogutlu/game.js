'use strict';
/* Söğütlü: the days, the field, the village, the mine. */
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
function save(){if(!S)return;try{const o=Object.assign({},S);if(S.map==='mine'){o.map='hills';o.px=18*TS+8;o.py=10*TS}delete o.ride;localStorage.setItem(KEY,JSON.stringify(o))}catch(e){}}
function load(){try{return JSON.parse(localStorage.getItem(KEY))}catch(e){return null}}
// a save that cannot be read is set aside, never written over
try{const r=localStorage.getItem(KEY);if(r){let ok=false;try{ok=JSON.parse(r).v===1}catch(e){}if(!ok)localStorage.setItem(KEY+'.old',r)}}catch(e){}
function fresh(look){const s={v:1,look,day:1,season:0,year:1,min:360,money:500,energy:100,maxE:100,hp:100,map:'farm',px:8*TS+8,py:12*TS+8,dir:0,
 inv:{t_turp:12,t_marul:6,odun:10},tools:{capa:0,kova:0,balta:0,kazma:0,olta:0,kilic:0},sel:'t_turp',ship:{},soil:{farm:{},sera:{}},placed:{farm:[],sera:[],village:[],hills:[],lake:[]},deb:{farm:[],hills:[]},forage:{},npc:{},flags:{},quest:0,given:{},build:{},house:1,animals:[],feed:{kumes:0,ahir:0},nest:{kumes:{},ahir:{}},weather:'sun',tomorrow:'sun',skills:{ciftci:0,maden:0,orman:0,balikci:0,guc:0},deep:1,fest:{},sound:1,music:1,buff:null,stats:{ship:0,fish:0,days:0}};grow(s);
 const r=rng(Date.now()%99991);
 for(let i=0;i<150;i++){const x=2+(r()*28|0),y=12+(r()*18|0);if((x>=7&&x<=10&&y<19)||(y>=14&&y<=18)||(x<9&&y>=23)||(x>=4&&x<=10&&y<=15))continue;const q=r(),k=q<.5?'weed':q<.72?'rock':q<.82?'log':q<.9?'stump':'tree';if(s.deb.farm.some(d=>Math.abs(d.x-x)<(k==='tree'?3:1)&&Math.abs(d.y-y)<(k==='tree'?2:1)))continue;s.deb.farm.push({x,y,k,v:r()*3|0,hp:HPD[k]})}
 for(const[x,y]of[[16,20],[20,24],[11,22],[24,21]])if(!s.deb.farm.some(d=>d.x===x&&d.y===y))s.deb.farm.push({x,y,k:'bush',v:0,hp:2});
 for(let i=0;i<60;i++){const x=2+(r()*34|0),y=15+(r()*13|0);if((x>=15&&x<=26)||(x>26&&y>19&&y<29))continue;const q=r();s.deb.hills.push({x,y,k:q<.4?'tree':q<.7?'rock':'weed',v:r()*3|0,hp:HPD[q<.4?'tree':q<.7?'rock':'weed']})}
 return s}
const HPD={weed:1,rock:2,log:4,stump:5,tree:8,bush:2,bigstump:10};

/* ---------- inventory, skills ---------- */
const have=id=>S.inv[id]||0;
function give(id,n=1,quiet){S.inv[id]=have(id)+n;if(!quiet){float('+'+n+' '+nm(id));SFX.get()}}
function take(id,n=1){if(have(id)<n)return false;S.inv[id]-=n;if(S.inv[id]<=0){delete S.inv[id];if(S.sel===id){const next=Object.keys(S.inv).find(k=>item(k).c===item(id).c&&['tohum','gubre','esya','fidan'].includes(item(k).c));S.sel=next||null}}return true}
const countNeed=n=>n[0]==='@'?Object.keys(S.inv).reduce((a,k)=>a+(matches(n,k)?S.inv[k]:0),0):n.includes('~')?have(n):have(n)+have(n+'~1')+have(n+'~2')+have(n+'~3');
const canPay=need=>Object.entries(need).every(([k,v])=>countNeed(k)>=v);
function payNeed(need){for(const[k,v]of Object.entries(need)){let left=v;for(const id of Object.keys(S.inv).filter(i=>k.includes('~')?i===k:matches(k,i)).sort((a,b)=>item(a).p-item(b).p)){const q=Math.min(left,have(id));take(id,q);left-=q;if(!left)break}}}
const XP=[0,100,250,450,700,1000,1400,1900,2500,3200,4000];
const lvl=k=>{let l=0;while(l<10&&S.skills[k]>=XP[l+1])l++;return l};
const charm=k=>(S.charms||[]).reduce((a,c)=>a+(IT[c]&&IT[c].ch===k?IT[c].cv:0),0);
const buff=k=>(S.buff&&S.buff.k===k&&S.min<S.buff.until?S.buff.a:0)+charm(k)+(S.wish===k?1:0);
// what a thing is worth in this pair of hands
const worth=id=>{const i=item(id),h=hasProf;let k=1;if(['sebze','meyve','cicek'].includes(i.c)&&h('ciftci',0))k=1.1;if(i.c==='hayvan'&&h('ciftci',1))k=1.25;if(i.c==='imal'&&h('ciftci',2))k=1.4;if(i.c==='balik'&&h('balikci',0))k=1.25;if(['bakir','demir','altin'].includes(i.id)&&h('maden',2))k=1.5;return Math.round(i.p*k)};
const roll=(lv,f=0)=>{const x=lv*.035+f,r=Math.random();return r<x*.18?3:r<x*.48?2:r<x?1:0};
function xp(k,n){const a=lvl(k);S.skills[k]+=n;if(lvl(k)>a){toast(t(SKILLS[k][0]+' level ',SKILLS[k][1]+' seviyesi ')+lvl(k));SFX.fanfare();const l=lvl(k);if((l===5||l===10)&&!S.askProf.includes(k+l))S.askProf.push(k+l)}}
const skillLv=k=>Math.min(10,lvl(k)+buff(k));
function tire(n){if(S.energy<=0){toast(t('Too tired. Eat something or go to bed.','Çok yorgunsun. Bir şey ye ya da uyu.'));SFX.no();return false}S.energy=Math.max(0,S.energy-n);if(S.energy<=0)toast(t('You are worn out.','Takatin kalmadı.'));return true}
const npcS=id=>S.npc[id]||(S.npc[id]={pts:0,met:0,talk:0,gift:0,seen:{}});
const hearts=id=>Math.min(10,npcS(id).pts/100|0);
function recipeKnown(d){const w=d.w;if(S.known&&S.known[d.id])return true;if(w==='s')return true;if(w==='feast')return Object.keys(S.fest).length>0;if(w==='mill')return!!F().mill;if(w==='gezgin')return hearts('salih')>=1;return V[w]?hearts(w)>=2:false}
function craftKnown(c){const w=c.w;if(w==='s')return true;if(Array.isArray(w))return lvl(w[0])>=w[1];if(w==='haydar0')return!!npcS('haydar').met;return hearts(w)>=2}

/* ---------- map ---------- */
let gcache={};
function setMap(name,tx,ty){const old=S.map;S.map=name;
 if(name==='mine'){M=mineM}else{M=MAPS[name](S)}M.name=name;S.ride=S.ride&&!M.room&&name!=='mine'&&name!=='sera'?1:0;
 if(tx===undefined&&M.room&&old!==name){[tx,ty]=M.spots.start;S.dir=1;S.px=tx*TS+16;S.py=ty*TS+8}else if(tx!==undefined){S.px=tx*TS+8;S.py=ty*TS+8}
 if(!S.placed[name])S.placed[name]=[];
 bake();rebuild();
 ents.npc={};ents.ani=[];parts=[];floats=[];fishing=null;
 if(name==='farm'||name==='in_kumes'||name==='in_ahir')spawnAnimals();
 if(old!==name)for(const id in V){const l=place(id);if(l&&l.map===name)ents.npc[id]={x:l.x*TS+8,y:l.y*TS+8,dir:l.dir||0,path:[],walk:0,t:0,goal:key(l.x,l.y)}}
 arrive(name,old);
 updateHUD()}
function bake(){if(M.room){const k=M.name+'|'+M.w+(M.room.rugs?M.room.rugs.length:0);G=gcache[k];if(!G)G=gcache[k]=paintRoom(M);return}
 if(S.map==='mine'){const tier=M.tier;PAL[4+tier]={g:[R('#2a2430','#3c3444','#4f4658','#665a6c','#86788a'),R('#1c2830','#2a3c44','#3a5258','#507068','#709480'),R('#2c1820','#43242c','#5c3438','#7a4844','#a06456')][tier],fl:PAL[0].fl,w:PAL[3].w,tree:PAL[0].tree,amb:'#fff'};M.rock=[R('#221c2a','#383040','#4f4658','#6a5c68','#8a7a80'),R('#14222a','#24383e','#365250','#4c7064','#6a9480'),R('#2a1218','#46202a','#633034','#84463e','#a86450')][tier];G=paintGround(M,4+tier,{face:12});return}
 const k=S.map+'|'+S.season+'|'+(F().water?1:0)+(S.map==='orman'&&S.proj.kaplica?'k':'')+(S.map==='farm'&&S.build.havuz?'h':'');G=gcache[k];if(!G){if(Object.keys(gcache).length>5)gcache={};G=gcache[k]=paintGround(M,S.season)}}
function footprint(o,f){const[w,h]=o.s||[0,0];const x0=Math.floor(o.x-(w-1)/2);for(let y=o.y-h+1;y<=o.y;y++)for(let x=x0;x<x0+w;x++)f(x,y)}
const isSun=()=>(S.day-1)%7===6&&S.min>=540&&S.min<1140;
const visible=o=>o.nosunday?!isSun():!o.sunday||isSun();
function rebuild(){solid=new Array(M.w*M.h);const set=(x,y,v)=>{if(x>=0&&y>=0&&x<M.w&&y<M.h)solid[y*M.w+x]=v};
 for(let y=0;y<M.h;y++)for(let x=0;x<M.w;x++){const c=M.ter[y*M.w+x];if(c===T_.WATER||c===T_.BED||c===T_.VOID||c===T_.WALL)set(x,y,{ter:c})}
 for(const o of M.objs)if(o.s&&visible(o))footprint(o,(x,y)=>set(x,y,{o}));
 if(S.map==='mine'){for(const n of M.nodes)set(n.x,n.y,{node:n});return}
 for(const d of S.deb[S.map]||[])if(d.k!=='weed')set(d.x,d.y,{d});
 for(const p of S.placed[S.map])if(!isFlat(p))for(let i=0;i<pw(p);i++)set(p.x+i,p.y,{p})}
const pw=p=>p.tree?1:item(p.id).w||1,isFlat=p=>!p.tree&&(/^p_/.test(objOf(p))||item(p.id).fk==='f'||item(p.id).fk==='w');
const objOf=p=>p.tree?"tree":item(p.id).i[1];
const tileAt=(px,py)=>[Math.floor(px/TS),Math.floor(py/TS)];
const at=(x,y)=>x<0||y<0||x>=M.w||y>=M.h?{ter:T_.VOID}:solid[y*M.w+x];
const lev=(x,y)=>M.lev[clamp(y,0,M.h-1)*M.w+clamp(x,0,M.w-1)],ter=(x,y)=>M.ter[clamp(y,0,M.h-1)*M.w+clamp(x,0,M.w-1)];
function free(px,py,from){if(M.room&&py<3*TS+6)return false;for(const[dx,dy]of[[-4,-3],[4,-3],[-4,3],[4,3]]){const[x,y]=tileAt(px+dx,py+dy);if(at(x,y))return false;const[a,b]=from;if(lev(x,y)!==lev(a,b)&&ter(x,y)!==T_.STAIR&&ter(a,b)!==T_.STAIR)return false}return true}

/* ---------- people ---------- */
function bfs(sx,sy,tx,ty){const W=M.w,prev=new Int32Array(W*M.h).fill(-1),q=[sy*W+sx];prev[q[0]]=q[0];const goal=ty*W+tx;for(let h=0;h<q.length;h++){const c=q[h];if(c===goal)break;const x=c%W,y=c/W|0;for(const[a,b]of[[x+1,y],[x-1,y],[x,y+1],[x,y-1]]){if(a<0||b<0||a>=W||b>=M.h)continue;const n=b*W+a;if(prev[n]>=0||(solid[n]&&n!==goal))continue;prev[n]=c;q.push(n)}}
 if(prev[goal]<0)return[];const out=[];for(let c=goal;c!==q[0];c=prev[c])out.push([c%W,c/W|0]);return out.reverse()}
function spawnAnimals(){if(M.room){const h=M.room.id;ents.ani=S.animals.filter(a=>ANIM[a.k].h===h&&!aniOut()).map((a,i)=>({a,x:(3+(i*3)%(M.w-5))*TS,y:(5+(i%3))*TS,vx:0,vy:0,t:0,f:0,dir:1}));return}
 ents.ani=S.animals.map((a,i)=>{const big=ANIM[a.k].h==='ahir';return{a,x:((big?23:15)+(i*2)%8)*TS,y:(big?13+(i%2):12+(i%2))*TS,vx:0,vy:0,t:0,f:0,dir:1}})}
const aniOut=()=>(S.weather==='sun'||S.weather==='fog')&&S.season!==3&&S.min<1140;
function moveAnimals(dt){for(const e of ents.ani){e.t-=dt;if(e.t<0){e.t=rnd(1,4);const m=Math.random()<.55?0:1;e.vx=m*rnd(-12,12);e.vy=m*rnd(-6,6);if(e.vx)e.dir=e.vx>0?1:-1}const x=e.x+e.vx*dt,y=e.y+e.vy*dt;if((M.room?x>2*TS&&x<(M.w-2)*TS&&y>4*TS&&y<(M.h-1)*TS:x>13*TS&&x<30*TS&&y>11*TS&&y<15*TS)&&!at(...tileAt(x,y))){e.x=x;e.y=y}if(e.vx||e.vy)e.f+=dt*5}}

/* ---------- what the action button would do ---------- */
const DIRS=[[0,1],[0,-1],[1,0],[-1,0]];
function target(){const d=DIRS[S.dir];return tileAt(S.px+d[0]*12,S.py+d[1]*11)}
const debAt=(x,y)=>(S.deb[S.map]||[]).find(d=>d.x===x&&d.y===y);
const placedAt=(x,y)=>(S.placed[S.map]||[]).find(p=>p.x===x&&p.y===y);
const wilds=()=>S.map==='mine'?M.wild||[]:S.forage[S.map]||[];
const forageAt=(x,y)=>wilds().find(p=>p.x===x&&p.y===y);
const inField=(x,y)=>{const f=M.field;return(S.map==='farm'||S.map==='sera'||S.map==='ada')&&f&&x>=f[0]&&y>=f[1]&&x<=f[2]&&y<=f[3]&&ter(x,y)===T_.GRASS&&!(x<9&&y>=24&&S.map==='farm')};
const noSeason=()=>S.map==='sera'||S.map==='ada';
const mature=c=>c&&c.c&&!c.dead&&c.d>=CROPS[c.c].days_;
for(const k in CROPS)CROPS[k].days_=CROPS[k].d;
function intent(){
 if(!M)return null;const[x,y]=target(),[ox,oy]=tileAt(S.px,S.py),sel=S.sel&&have(S.sel)?S.sel:null,it=sel?item(sel):null;
 if(S.map==='mine'){const m=M.mons.find(m=>Math.hypot(m.x-S.px,m.y-S.py)<(m.k===5?44:30));if(m)return{i:['ringi','kilic'],n:'kilic',l:t('Strike','Vur'),run:()=>strike(m),rep:1};
  const wf=forageAt(x,y)||forageAt(ox,oy);if(wf)return pickWild(wf);const n=M.nodes.find(n=>n.x===x&&n.y===y)||M.nodes.find(n=>Math.hypot(n.x*TS+8-S.px,n.y*TS+8-S.py)<19);if(n)return{n:'kazma',l:t('Break','Kır'),run:()=>mineNode(n),rep:1};
  const o=M.objs.find(o=>Math.abs(o.x*TS+8-S.px)<18&&Math.abs(o.y*TS+8-S.py)<18);if(o)return o.act==='loot'?{n:'use',l:t('Open','Aç'),run:()=>loot(o)}:{n:'leave',l:o.act==='down'?t('Go down','İn'):t('Leave','Çık'),run:()=>o.act==='down'?enterMine(mineM.floor+1):leaveMine()};
  if(ter(x,y)===T_.WATER)return{n:'olta',l:t('Fish','Olta at'),run:()=>cast(['m'])};return{n:'kilic',l:t('Swing','Salla'),run:()=>{swing=.25;SFX.cut()}}}
 const xq=extraIntent(x,y,ox,oy);if(xq)return xq;
 for(const id in ents.npc){const e=ents.npc[id],d=DIRS[S.dir];if(Math.hypot(e.x-(S.px+d[0]*10),e.y-(S.py+d[1]*10))<15)return{n:'talk',who:id,l:V[id].n,run:()=>talk(id)}}
 for(const e of ents.ani)if((aniOut()||M.room)&&Math.hypot(e.x-S.px,e.y-S.py)<22)return{n:'pet',l:t('Pet','Sev'),run:()=>pet(e)};
 const s=at(x,y);
 if(s&&s.o&&s.o.act)return{n:'use',l:actName(s.o.act),run:()=>use(s.o)};
 if(s&&s.p)return{n:'use',l:s.p.tree?t('Tree','Ağaç'):nm(s.p.id),run:()=>usePlaced(s.p)};
 const soil=S.soil[S.map]&&S.soil[S.map][key(x,y)];
 if(soil&&soil.c){if(soil.dead)return{n:'kilic',l:t('Clear','Temizle'),run:()=>{soil.c=null;soil.dead=0;SFX.cut()}};if(mature(soil))return{n:'hand',c:soil.c,l:t('Harvest','Topla'),run:()=>harvest(soil),rep:1}}
 const fr=forageAt(x,y)||forageAt(ox,oy);if(fr)return pickWild(fr);
 const d=debAt(x,y)||debAt(ox,oy);if(d){const tool=d.k==='weed'||d.k==='bush'?'kilic':d.k==='rock'?'kazma':'balta';return{n:tool,l:L(d.k==='weed'?['Cut','Biç']:d.k==='rock'?['Break','Kır']:['Chop','Kes']),run:()=>clear(d,tool),rep:1}}
 if(sel&&!s){const ob=it.c==='esya'?it.i[1]:null;
  if(ob&&S.map!=='sera'||ob==='sprinkler')if(!soil||!soil.c)if(canPut(it,x,y))return{n:'item',l:t('Place','Koy'),run:()=>{S.placed[S.map].push({x,y,id:sel});take(sel);SFX.dig();rebuild()}};
  if(it.c==='fidan'&&inField(x,y)&&!soil&&S.map==='farm')return{n:'item',l:t('Plant','Dik'),run:()=>{S.placed.farm.push({x,y,tree:sel.slice(2),age:0,fruit:0});take(sel);SFX.dig();rebuild()}}}
 if(sel&&it.fk==='w'&&s&&s.ter===T_.WALL&&S.map==='in_home'&&y===2&&!S.placed.in_home.some(p=>item(p.id).fk==='w'&&Math.abs(p.x-x)<1))return{n:'item',l:t('Hang','As'),run:()=>{S.placed.in_home.push({x,y,id:sel});take(sel);SFX.dig()}};
 if(soil){if(!soil.c&&it&&it.c==='tohum'){const c=CROPS[it.crop];return{n:'item',l:t('Sow','Ek'),run:()=>{if(!noSeason()&&!c.s.includes(String(sea()))){toast(t('Not in this season: ','Bu mevsimde yetişmez: ')+SEAS_OF(c));SFX.no();return}soil.c=c.id;soil.d=0;soil.dead=0;take(sel);SFX.dig()},rep:1}}
  if(it&&it.c==='gubre'&&!soil.f)return{n:'item',l:t('Spread','Serp'),run:()=>{soil.f=sel;take(sel);SFX.dig()},rep:1};
  if(!soil.w)return{n:'kova',l:t('Water','Sula'),run:()=>water(x,y),rep:1};
  return{n:'hand',l:t('Watered','Sulandı'),run:()=>{},idle:1}}
 if(inField(x,y)&&!s)return{n:'capa',l:t('Till','Çapala'),run:()=>till(x,y),rep:1};
 if(ter(x,y)===T_.WATER&&!s?.o)return{n:'olta',l:t('Fish','Olta at'),run:()=>cast(S.map==='lake'?['l']:S.map==='orman'?(x<18?['o']:[]):S.map==='ada'?['a']:S.map==='hills'?(x>=26?['y']:['s']):S.map==='farm'?(x>=34?[]:['s']):[])};
 const fl=S.map!=='mine'&&(S.placed[S.map]||[]).find(p=>isFlat(p)&&x>=p.x&&x<p.x+pw(p)&&Math.abs(y-p.y)<=(item(p.id).fk==='f'?0:0));if(fl)return{n:'hand',l:t('Lift','Kaldır'),run:()=>{S.placed[S.map].splice(S.placed[S.map].indexOf(fl),1);give(fl.id,1);rebuild()}};
 return{n:'hand',l:'',run:()=>{},idle:1}}
const SEAS_OF=c=>[...c.s].map(i=>L(SEAS[i])).join(', ');
const actName=a=>{const[k,v]=a.split(':');return ACTN[k]?L(ACTN[k]):k==='shop'||k==='house'||k==='home'?t('Go in','Gir'):({home:t('Home','Ev'),mill:t('Mill','Değirmen'),oda:t('Village hall','Köy odası'),valve:t('Sluice','Savak'),bin:t('Ship','Satış sandığı'),mail:t('Mailbox','Posta'),mine:t('Mine','Maden'),barn:v==='kumes'?t('Coop','Kümes'):t('Barn','Ahır'),feed:t('Feed trough','Yemlik'),collect:t('Basket','Sepet'),site:t('Sign','Tabela'),leave:t('Leave','Çık')}[k]||t('Look','Bak'))};

/* ---------- field work ---------- */
const toolCost=(k,b)=>Math.max(1,b-S.tools[k]*.6);
function act(){if(paused||fishing)return;wake();if(swing>.08)return;const q=intent();if(!q||q.idle)return;if(S.ride&&!['talk','use','hand','leave','pet'].includes(q.n))S.ride=0;q.run();updateHUD()}
function area(x,y){const l=Math.min(S.tools.capa,S.tools.kova)>=0,d=DIRS[S.dir];return[x,y,d,l]}
function reach(x,y,n){const d=DIRS[S.dir],o=[];const side=[d[1]?1:0,d[0]?1:0];if(n>=3){for(let i=0;i<3;i++)for(let j=-1;j<2;j++)o.push([x+d[0]*i+side[0]*j,y+d[1]*i+side[1]*j])}else for(let i=0;i<=n*2;i++)o.push([x+d[0]*i,y+d[1]*i]);return o}
function till(x,y){if(!tire(toolCost('capa',2)))return;swing=.28;SFX.dig();for(const[a,b]of reach(x,y,S.tools.capa))if(inField(a,b)&&!at(a,b)&&!debAt(a,b)&&!forageAt(a,b)&&!S.soil[S.map][key(a,b)])S.soil[S.map][key(a,b)]={w:wet()&&S.map!=='sera'?1:0};puff(x,y,'#93623c')}
function water(x,y){if(!tire(toolCost('kova',1.5)))return;swing=.28;SFX.water();for(const[a,b]of reach(x,y,S.tools.kova)){const s=S.soil[S.map][key(a,b)];if(s){s.w=1;puff(a,b,'#77bcc9')}}}
function harvest(s){const c=CROPS[s.c];let n=1+(s.f==='c_iyigubre'&&Math.random()<.2?1:0)+(Math.random()<skillLv('ciftci')*.02?1:0)+(hasProf('ciftci',3)&&Math.random()<.25?1:0);if(['patates','cilek','yabanmersini','nohut','mercimek'].includes(c.id)&&Math.random()<.3)n++;{const q=roll(skillLv('ciftci'),s.f==='c_iyigubre'?.4:s.f==='c_gubre'?.16:0);give(withQ(c.id,q),1);if(n>1)give(c.id,n-1,1);S.stats.crop=(S.stats.crop||0)+n;tally('crop',c.id,n)}xp('ciftci',6+c.d);if(s.big)giant(s);if(c.rg){s.d=c.d-c.rg}else{s.c=null;s.d=0;s.f=null}swing=.2}
const wood=n=>hasProf('orman',1)?Math.round(n*1.5):n;
function clear(d,tool){if(d.k==='bigstump'&&S.tools.balta<1){toast(t('Too hard. A copper axe would bite.','Çok sert. Bakır balta ister.'));return SFX.no()}
 if(!tire(toolCost(tool,d.k==='weed'?1:3)))return;swing=.28;d.hp-=1+S.tools[tool];(tool==='balta'?SFX.chop:tool==='kazma'?SFX.rock:SFX.cut)();puff(d.x,d.y,tool==='kazma'?'#a59f9f':'#72a848');d.sh=.2;if(d.hp>0)return;
 S.deb[S.map].splice(S.deb[S.map].indexOf(d),1);
 if(d.k==='weed'){give('lif',1);if(Math.random()<.08)give(pick(['t_turp','t_marul','t_bugday']),1);if(S.build.silo&&Math.random()<.5){S.hay=Math.min(240,(S.hay||0)+1);float(t('+1 hay','+1 saman'))}}
 else if(d.k==='bush'){give('lif',3)}
 else if(d.k==='rock'){give('tas',2+ri(2));if(Math.random()<.12)give('kil',1);xp('maden',3)}
 else if(d.k==='bigstump'){give('sertodun',3+ri(3));xp('orman',22)}
 else if(d.k==='log'){give('odun',wood(6+ri(4)));if(Math.random()<.3)give('sertodun',1);xp('orman',8)}
 else if(d.k==='stump'){give('sertodun',2+ri(2));give('odun',3);xp('orman',10)}
 else{give('odun',wood(10+ri(6)));S.stats.tree=(S.stats.tree||0)+1;if(Math.random()<.5)give('recine',1);if(Math.random()<(hasProf('orman',3)?.6:.25))give('sertodun',1);xp('orman',14)}
 rebuild()}
function pet(e){const a=e.a;if(a.pet){toast(a.name+' ♥ '+Math.min(5,a.love/40|0)+'/5');return}a.pet=1;a.love=Math.min(200,a.love+8);float('♥');SFX.heart()}

/* ---------- things that stand on the ground ---------- */
function usePlaced(p){
 if(p.tree){if(p.fruit){give(p.tree,p.fruit);p.fruit=0;xp('orman',8);return}
  return panel(L([TREES[p.tree][0],TREES[p.tree][1]]),p.age<28?t('Still young. ','Daha küçük. ')+(28-p.age)+t(' days.',' gün.'):t('Fruits in: ','Meyve mevsimi: ')+[...TREES[p.tree][2]].map(i=>L(SEAS[i])).join(', '),[[t('Cut it down','Kes'),()=>{S.placed[S.map].splice(S.placed[S.map].indexOf(p),1);give('odun',8);rebuild();shut()}]])}
 const ob=item(p.id).i[1],mac=MACH[ob],sel=S.sel&&have(S.sel)?S.sel:null;
 const pickUp=()=>{S.placed[S.map].splice(S.placed[S.map].indexOf(p),1);give(p.id,1);rebuild();shut()};
 if(ob==='chest')return chest(p);
 if(ob==='sepet')return trap(p,pickUp);
 if(p.out&&p.t<=0){give(p.out,p.n||1);tally('made',base(p.out.split(':')[0]),p.n||1);p.out=null;xp('ciftci',5);return}
 if(IT[base(p.id)].furn)return panel(nm(p.id),'',[[t('Pick it up','Yerden kaldır'),pickUp]]);
 if(p.out)return panel(nm(p.id),t('Working: ','Hazırlanıyor: ')+nm(p.out)+' · '+Math.ceil(p.t/60)+t(' h left',' saat kaldı'),[]);
 if(mac&&sel){const r=machineRecipe(mac,sel);if(r){if(have(sel)<r.need){toast(t('Needs ','Gereken: ')+r.need+' '+nm(sel));SFX.no();return}if(mac.fuel&&!take(mac.fuel,1)){toast(t('Needs coal','Kömür gerek'));SFX.no();return}take(sel,r.need);p.out=r.out;p.n=r.n;p.t=r.min;SFX.dig();float(nm(r.out)+'…');return}}
 const what=mac?Object.keys(S.inv).filter(i=>machineRecipe(mac,i)):[];
 const btns=what.slice(0,12).map(i=>{const r=machineRecipe(mac,i);return[r.need+'× '+nm(i)+' → '+nm(r.out),()=>{S.sel=i;shut();usePlaced(p)},i]});
 btns.push([t('Pick it up','Yerden kaldır'),pickUp]);
 panel(nm(p.id),mac?(what.length?t('What goes in?','Ne koyalım?'):t('Nothing in your bag fits.','Çantanda uygun bir şey yok.')):'',btns)}
function machineRecipe(m,id){if(m.in){const q=m.in[base(id)];return q?{need:q[0],out:q[1],min:q[2],n:1}:null}const q=m.f(item(id));return q?{need:q[1],out:q[0],min:q[2],n:q[3]||1}:null}
function chest(p){p.store=p.store||{};const list=(src,fn)=>Object.keys(src).map(i=>`<button class=cell data-a="${fn}:${i}"><img src="${iconURL(i)}"><i>${src[i]}</i></button>`).join('')||'<p class=dim>–</p>';
 const draw=()=>show(nm(p.id),`<h4>${t('In the chest (tap to take)','Sandıkta (almak için dokun)')}</h4><div class=grid>${list(p.store,'out')}</div><h4>${t('Your bag (tap to store)','Çantan (koymak için dokun)')}</h4><div class=grid>${list(S.inv,'in')}</div>`+(Object.keys(p.store).length?'':`<button class=btn data-a="lift">${t('Pick up the chest','Sandığı kaldır')}</button>`),
  {out:i=>{give(i,p.store[i],1);delete p.store[i];draw()},in:i=>{p.store[i]=(p.store[i]||0)+S.inv[i];delete S.inv[i];if(S.sel===i)S.sel=null;draw()},lift:()=>{S.placed[S.map].splice(S.placed[S.map].indexOf(p),1);give(p.id);rebuild();shut()}});draw()}

/* ---------- buildings and fixtures ---------- */
function use(o){const[k,v]=o.act.split(':');
 if(moreUse(k,v,o))return;
 if(k==='home')return setMap('in_home');
 if(k==='bin')return binPanel();
 if(k==='shop'||k==='house')return knock(o.act);
 if(k==='counter')return shop(v);
 if(k==='oda')return M.room?questPanel():knock('oda');
 if(k==='valve')return F().sluice?panel(t('Sluice','Savak'),F().water?t('Water pours through.','Su gürül gürül geçiyor.'):t('The gate holds. Only a thread of water comes.','Kapak sağlam. Gelen su bir ip kadar.'),[]):questPanel();
 if(k==='mill')return F().mill&&!M.room?setMap('in_mill'):millPanel();
 if(k==='mail')return mailbox();
 if(k==='well')return panel(t('Well','Kuyu'),t('Cold and deep. It never ran dry.','Soğuk ve derin. Hiç kurumadı.'),[]);
 if(k==='clock')return panel(t('Clock tower','Saat kulesi'),clockText(),[]);
 if(k==='fountain')return panel(t('Fountain','Çeşme'),F().sluice?t('The water is cold enough to hurt your teeth.','Su diş kamaştıracak kadar soğuk.'):t('Dry. Leaves in the basin.','Kuru. Yalakta yaprak.'),[]);
 if(k==='willow')return panel(t('The old willow','Koca söğüt'),t('Ribbons with wishes tied to the branches.','Dallarda dilek kurdeleleri.'),[]);
 if(k==='board')return board();
 if(k==='mine')return mineGate();
 if(k==='greenhouse')return S.build.sera?setMap('sera',8,11):panel(t('Old greenhouse','Eski sera'),t('The panes are broken. The carpenter could mend it.','Camları kırık. Marangoz onarabilir.'),[]);
 if(k==='leave')return setMap('farm',5,29);
 if(k==='site')return panel(t('A place for animals','Hayvan yeri'),v==='kumes'?t('Ask the carpenter for a coop.','Kümes için marangoza git.'):t('Ask the carpenter for a barn.','Ahır için marangoza git.'),[]);
 if(k==='barn')return setMap('in_'+v);
 if(k==='barnlist'){const list=S.animals.filter(a=>ANIM[a.k].h===v);return panel(actName(o.act),(list.map(a=>`${a.name} (${L(ANIM[a.k].n)}) ♥${Math.min(5,a.love/40|0)}`).join('\n')||t('Empty. The shepherd in the hills sells animals.','Boş. Yamaçtaki çoban hayvan satıyor.'))+`\n${t('Hay in the trough','Yemlikte saman')}: ${S.feed[v]}`+(S.build.silo?`\n${t('Hay in the silo','Siloda saman')}: ${S.hay||0}`:''),[])}
 if(k==='feed'){const n=have('saman');if(n){S.feed[v]+=n;delete S.inv.saman;float(t('Trough filled: ','Yemlik doldu: ')+S.feed[v]);SFX.dig()}else toast(t('Hay in trough: ','Yemlikte saman: ')+S.feed[v]+t(' (buy hay at the shepherd or grocer)',' (samanı çobandan ya da bakkaldan al)'));return}
 if(k==='collect'){const nest=S.nest[v],ids=Object.keys(nest);if(!ids.length)return toast(t('Nothing yet.','Henüz bir şey yok.'));for(const i of ids){give(i,nest[i]);tally('ani',base(i),nest[i]);delete nest[i]}xp('ciftci',6)}}
const WN={sun:['sunny','güneşli'],rain:['rain','yağmurlu'],snow:['snow','karlı'],storm:['storm','fırtınalı'],fog:['fog','sisli']};
const forecast=()=>t('Tomorrow: ','Yarın: ')+L(WN[S.tomorrow]);
const clockText=()=>`${String(S.min/60%24|0).padStart(2,'0')}:${String((S.min%60/10|0)*10).padStart(2,'0')}`;
function binPanel(){const list=Object.keys(S.inv).filter(i=>item(i).p>0&&!['esya','gorev','alet','tilsim'].includes(item(i).c)&&item(i).c!=='yuzuk');
 const sum=()=>Object.entries(S.ship).reduce((a,[k,n])=>a+worth(k)*n,0);
 const draw=()=>show(t('Shipping chest','Satış sandığı'),`<p>${t('Paid in the morning','Parası sabah gelir')}: <b>${money(sum())}</b></p><div class=grid>${Object.keys(S.inv).filter(i=>list.includes(i)&&S.inv[i]).map(i=>`<button class=cell data-a="put:${i}" title="${esc(nm(i))}"><img src="${iconURL(i)}"><i>${S.inv[i]}</i><u>${worth(i)}</u></button>`).join('')||'<p class=dim>'+t('Nothing to sell.','Satılacak bir şey yok.')+'</p>'}</div><p class=dim>${t('Tap a stack to put it in.','Sandığa koymak için dokun.')}</p>`+(Object.keys(S.ship).length?`<button class=btn data-a="undo">${t('Take everything back','Hepsini geri al')}</button>`:''),
  {put:i=>{S.ship[i]=(S.ship[i]||0)+S.inv[i];delete S.inv[i];if(S.sel===i)S.sel=null;SFX.coin();draw()},undo:()=>{for(const k in S.ship)give(k,S.ship[k],1);S.ship={};draw()}});draw()}

/* ---------- shops ---------- */
const SHOPN={bakkal:['Rifat’s shop','Rifat’ın bakkalı','rifat'],firin:['Bakery','Fırın','zehra'],kahve:['Coffee house','Kahvehane','cemal'],demir:['Smithy','Demirci','haydar'],marangoz:['Carpenter','Marangoz','yaren'],coban:['Shepherd','Çoban','veli'],doktor:['Clinic','Sağlık ocağı','lale'],salih:['Salih’s stall','Salih’in tezgâhı','salih']};
function stock(k){const list=[];const sell=(id,p)=>list.push({id,p:p||IT[id].buy||IT[id].p*2});
 if(k==='bakkal'){for(const c in CROPS)if(CROPS[c].s.includes(String(S.season))||S.build.sera)sell('t_'+c);for(const tr in TREES)sell('f_'+tr);['un','bulgur','pirinc','seker','cay','aycicekyag','yogurt','saman'].forEach(i=>sell(i));sell('c_yem',15);if(S.proj.pazar)sell('c_gubre',35)}
 if(k==='firin')['pide','simit','borek','pogaca','gozleme','un'].forEach(i=>sell(i,i==='un'?60:Math.round(IT[i].p*1.4)));
 if(k==='kahve')[['turkkahve',140],['demlicay',60],['ayran',220],['kahve',90],['cay',60]].forEach(q=>sell(q[0],q[1]));
 if(k==='demir')[['komur',60],['bakir',160],['demir',300],['odun',12],['tas',10],['c_bomba',120]].forEach(q=>sell(q[0],q[1]));
 if(k==='marangoz')[['odun',12],['sertodun',60],['recine',40],['c_cit',12],['c_bank',120]].forEach(q=>sell(q[0],q[1]));if(k==='marangoz'){const r=rng(S.year*90+S.season*7+(S.day/7|0));FURN.filter((f,i)=>r()<.55).forEach(f=>sell(f[0],f[3]))}
 if(k==='coban')sell('saman',18);
 if(k==='doktor')[['c_ilac',90],['adacayi',20]].forEach(q=>sell(q[0],q[1]));
 if(k==='salih'){const r=rng(S.year*400+S.season*40+S.day);const pool=['lokum','safran','incir','bal','kumas','yakut','ametist','f_zeytin','f_nar','kahve','peynir','t_safran','t_karpuz','spor'];for(let i=0;i<6;i++){const id=pool.splice(r()*pool.length|0,1)[0];sell(id,Math.round((IT[id].buy||IT[id].p)*1.8))}}
 return list}
function shop(k){const[en,tr,keeper]=SHOPN[k];const s=npcS(keeper);s.met=1;
 if((S.min<540||S.min>1140)&&k!=='coban'||S.day===14&&k!=='coban'&&!M.room)return panel(t(en,tr),t('Closed. Open 9:00 to 19:00.','Kapalı. 09:00 ile 19:00 arası açık.'),[]);
 const draw=()=>{let h=`<div class=keeper><canvas id=kf width=64 height=64></canvas><p>${esc(L(line(keeper)))}</p></div><p class=cash>${money(S.money)}</p>`;const on={};
  if(k==='demir'){h+=geodeRow(on,()=>draw());h+='<h4>'+t('Better tools','Alet yükselt')+'</h4>';for(const tool in S.tools){const lv=S.tools[tool];if(lv>=3)continue;const[c,bar,n]=UPG[lv];h+=row('up:'+tool,null,L(MATN[lv+1])+' '+L(TOOLN[tool]).toLocaleLowerCase(TR?'tr':'en'),`${money(c)} + ${n}× ${nm(bar)} (${have(bar)})`,S.money>=c&&have(bar)>=n)}
   on.up=tool=>{const[c,bar,n]=UPG[S.tools[tool]];S.money-=c;take(bar,n);S.tools[tool]++;SFX.fanfare();draw()}}
  if(k==='marangoz'){h+='<h4>'+t('Building','Yapı işleri')+'</h4>';
   const B=[['silo',t('Silo','Silo'),1500,{tas:60,odun:60},!S.build.silo],['esek',t('Donkey stable','Eşek ahırı'),3000,{odun:150,sertodun:6},!S.build.esek],['havuz',t('Fish pond','Balık havuzu'),4000,{tas:150,kil:10},!S.build.havuz],['kumes',t('Chicken coop','Kümes'),2000,{odun:120},!S.build.kumes],['ahir',t('Barn','Ahır'),4500,{odun:200,tas:80},!S.build.ahir],['sera',t('Mend the greenhouse','Serayı onar'),6000,{sertodun:16,tas:100},!S.build.sera&&F().wheel],['house',t('Bigger house','Evi büyüt'),8000,{odun:250,sertodun:20},S.house<2],['house',t('A room for the little one','Bir oda daha'),18000,{odun:300,sertodun:50},S.house===2]];
   for(const[id,n,c,need,can]of B)if(can)h+=row('build:'+id,null,n,money(c)+' + '+needText(need),S.money>=c&&canPay(need));
   on.build=id=>{const q=B.find(b=>b[0]===id&&b[4]);S.money-=q[2];payNeed(q[3]);if(id==='house'){S.house++;S.maxE+=20}else S.build[id]=1;SFX.fanfare();toast(t('Done by morning light: ','Sabaha hazır: ')+q[1]);setMap(S.map);draw()}}
  if(k==='coban'){if(S.build.esek&&!S.donkey){h+=row('esek',null,t('Donkey','Eşek'),money(3500)+' · '+t('carries you about','seni sırtında taşır'),S.money>=3500);on.esek=()=>{S.money-=3500;S.donkey=1;SFX.fanfare();toast(t('She answers to nobody. Tap the donkey button to ride.','Kimseyi dinlemez. Binmek için eşek düğmesine dokun.'));draw()}}h+='<h4>'+t('Animals','Hayvanlar')+'</h4>';for(const a in ANIM){const q=ANIM[a],n=S.animals.filter(x=>ANIM[x.k].h===q.h).length,ok=S.build[q.h]&&n<6;h+=row('ani:'+a,null,L(q.n),money(q.p)+(S.build[q.h]?'':' · '+(q.h==='kumes'?t('needs a coop','kümes gerek'):t('needs a barn','ahır gerek'))),ok&&S.money>=q.p)}
   on.ani=a=>{S.money-=ANIM[a].p;const used=S.animals.map(x=>x.name),name=PETN.map(L).find(n=>!used.includes(n))||L(ANIM[a].n);S.animals.push({k:a,name,love:20,days:0,pet:0});SFX.heart();toast(t('Welcome home, ','Hoş geldin, ')+name);draw()}}
  h+='<h4>'+t('For sale','Satılık')+'</h4>';const list=stock(k);
  for(const q of list)h+=buyRow(q,money(q.p)+(have(q.id)?' · '+t('have ','elde ')+have(q.id):''));
  on.buy=id=>{const q=list.find(x=>x.id===id);if(IT[id].furn)tally('furn',id,1);if(S.money<q.p)return;S.money-=q.p;give(id,1,1);SFX.coin();if(IT[id].c==='tohum'&&!S.sel)S.sel=id;draw()};
  on.buy10=id=>{for(let i=0;i<10;i++)on.buy(id)};
  show(t(en,tr),h,on,true);$('#kf').getContext('2d').drawImage(face(keeper,'h'),0,0)};draw()}
const needText=need=>Object.entries(need).map(([k,v])=>v+'× '+needN(k)+' ('+countNeed(k)+')').join(', ');
function row(a,id,title,sub,ok){return`<button class="row${ok?'':' no'}" ${ok?`data-a="${a}"`:''}>${id?`<img src="${iconURL(id)}">`:''}<span><b>${esc(title)}</b><small>${esc(sub)}</small></span></button>`}

/* ---------- cooking, making ---------- */
function cookPanel(){const draw=()=>{const ks=Object.values(DISH).filter(recipeKnown).sort((a,b)=>canPay(b.need)-canPay(a.need));
 show(t('Kitchen','Ocak başı'),`<p class=dim>${ks.length}/${Object.keys(DISH).length} ${t('recipes known. Friends teach more.','tarif biliyorsun. Dostlar yenisini öğretir.')}</p>`+ks.map(d=>row('c:'+d.id,d.id,nm(d.id),needText(d.need)+' · +'+item(d.id).e+(d.b?' · '+L(BUFF[d.b[0]]):''),canPay(d.need))).join(''),{c:id=>{payNeed(DISH[id].need);give(id);tally('cook',id,1);S.stats.cook=(S.stats.cook||0)+1;draw()}},true)};draw()}
function craftPanel(){const draw=()=>{const ks=Object.values(CRAFT).filter(craftKnown).sort((a,b)=>canPay(b.need)-canPay(a.need));
 show(t('Workbench','Tezgâh'),ks.map(c=>row('c:'+c.id,c.id,nm(c.id)+(c.k>1?' ×'+c.k:''),needText(c.need)+(have(c.id)?' · '+t('have ','elde ')+have(c.id):''),canPay(c.need))).join(''),{c:id=>{payNeed(CRAFT[id].need);give(id,CRAFT[id].k);tally('craft',id,1);if(item(id).c==='esya'||item(id).c==='gubre')S.sel=id;draw()}},true)};draw()}
function millPanel(){if(!F().mill)return questPanel();
 const draw=()=>{const ks=Object.keys(MACH.mill.in);show(t('The mill','Değirmen'),`<p class=dim>${t('The stone turns. Grinding is instant.','Taş dönüyor. Öğütme hemen.')}</p>`+ks.map(i=>{const[n,out]=MACH.mill.in[i];return row('g:'+i,i,n+'× '+nm(i)+' → '+nm(out),t('have ','elde ')+countNeed(i),countNeed(i)>=n)}).join(''),{g:i=>{const[n,out]=MACH.mill.in[i];let k=0;while(countNeed(i)>=n){payNeed({[i]:n});k++}give(out,k);tally('made',out,k);draw()}})};draw()}

/* ---------- the story ---------- */
function questPanel(){const q=QUEST[S.quest];if(!F().intro)return panel(t('Village hall','Köy odası'),t('İdris wants a word with you first.','Önce İdris’le konuş.'),[]);
 if(!q)return panel(t('The mill','Değirmen'),t('The creek runs, the wheel turns. The days are yours.','Dere akıyor, çark dönüyor. Günler senin.'),[]);
 const draw=()=>{const got=S.given;let h=`<p class=dim>${S.quest+1}/4</p><p>${esc(L(q.t))}</p>`;let full=true;
  for(const[k,n]of Object.entries(q.need)){const g_=got[k]||0;if(g_<n)full=false;h+=row('g:'+k,k,nm(k)+'  '+g_+'/'+n,g_>=n?t('complete','tamam'):t('in bag: ','çantada: ')+countNeed(k),g_<n&&countNeed(k)>0)}
  show(L(q.n),h,{g:k=>{const n=Math.min(countNeed(k),q.need[k]-(got[k]||0));payNeed({[k]:n});got[k]=(got[k]||0)+n;SFX.coin();if(Object.entries(q.need).every(([a,b])=>(got[a]||0)>=b))return finish();draw()}})};draw()}
function finish(){const q=QUEST[S.quest],i=S.quest;S.quest++;S.given={};F()[['sluice','wheel','mill','source'][i]]=1;if(i===3){F().water=1;S.build.sera=1}shut();SFX.fanfare();
 setMap(S.map);const lines=[['h',q.done[0],q.done[1]]];if(i===3)lines.push(...ENDING);
 for(const p of['idris','hacer'])npcS(p).pts+=100;
 scene('idris',lines,null,()=>{if(i===3)panel(t('The End','Son'),t(`Year ${S.year}, ${S.stats.days} days. The wheel is turning again. The farm, the village and the mine are yours to live in for as long as you like.`,`${S.year}. yıl, ${S.stats.days} gün. Çark yeniden dönüyor. Çiftlik, köy ve maden dilediğin kadar senin.`),[]);save()})}

/* ---------- talk ---------- */
function scene(id,lines,choices,done){paused=true;const box=$('#talk');box.hidden=false;let i=0;const v=id==='me'?{n:''}:id==='cocuk'?{n:S.kid.name}:V[id],fc=$('#tface').getContext('2d');
 const draw=()=>{const[m,en,tr]=lines[i];fc.clearRect(0,0,64,64);fc.drawImage(face(id,m),0,0);$('#tname').textContent=v.n;$('#tline').textContent=t(en,tr);$('#tch').innerHTML='';box.onclick=next;
  if(i===lines.length-1&&choices){box.onclick=null;for(const c of choices){const b=document.createElement('button');b.textContent=c[0];b.onclick=e=>{e.stopPropagation();c[1]()};$('#tch').append(b)}}else $('#tch').innerHTML='<small class=nx></small>'};
 const next=()=>{wake();if(++i<lines.length){tone(520,.03,'square',.02);draw()}else{box.hidden=true;box.onclick=null;paused=false;done&&done();updateHUD()}};draw()}
const closeTalk=()=>{$('#talk').hidden=true;paused=false;updateHUD()};


/* ---------- fishing ---------- */
function cast(places){if(!places.length)return toast(t('Nothing bites here.','Burada balık tutmaz.'));if(!tire(toolCost('olta',4)))return;swing=.3;SFX.water();const bait=take('c_yem',1);
 const[x,y]=target(),d=DIRS[S.dir];fishing={x:x*TS+8+d[0]*14,y:y*TS+8+d[1]*14,wait:rnd(1.2,bait?3:5.5),bite:0,places};float(t('Tap when it bites','Vurunca dokun'))}
function hook(){const f=fishing;if(f&&f.contest)return;if(!f||f.game)return;if(f.bite<=0){fishing=null;return toast(t('Reeled in too soon.','Erken çektin.'))}
 const h=S.min/60,list=Object.values(FISH).filter(q=>[...q.w].some(w=>f.places.includes(w))&&q.s.includes(String(S.season))&&h>=q.h0&&h<q.h1&&(q.wt!=='r'||wet()));
 let fish=null;if(list.length&&Math.random()>.1){const w=list.map(q=>q.leg?(S.stats['leg_'+q.id]?0:(.35+skillLv('balikci')*.05)*(hasProf('balikci',2)?2:1)):(12-q.st)*(q.st>5&&hasProf('balikci',2)?2:1));let r=Math.random()*w.reduce((a,b)=>a+b,0);fish=list[w.findIndex(v=>(r-=v)<0)]}
 if(!fish){fishing=null;return give(pick(['cizme','teneke','gazete']))}
 f.game={fish,zone:Math.max(34,74+S.tools.olta*12+skillLv('balikci')*3-fish.st*4),z:0,zv:0,y:80,ty:80,p:34,t:0,hold:0,miss:0,chest:Math.random()<(.1+buff('sans')*.04)*(hasProf('balikci',3)?2:1)?{y:20+ri(190),got:0}:null};$('#fish').hidden=false;paused=true}
function fishStep(dt){const q=fishing&&fishing.game;if(!q)return;const H=240,st=q.fish.st;q.t-=dt;if(q.t<0){q.t=rnd(.4,1.6-st*.08);q.ty=rnd(8,H-8)}q.y+=clamp(q.ty-q.y,-1,1)*(36+st*15)*dt+Math.sin(performance.now()/90)*st*.12;q.y=clamp(q.y,6,H-6);
 q.zv+=(q.hold?620:-520)*dt;q.zv*=.93;q.z+=q.zv*dt;if(q.z<0){q.z=0;q.zv=0}if(q.z>H-q.zone){q.z=H-q.zone;q.zv=0}
 const on=q.y>=q.z&&q.y<=q.z+q.zone;q.p+=(on?24:-(8+st))*dt;if(!on)q.miss+=dt;const ch=q.chest,cb=$('#fc');cb.hidden=!ch||ch.got>=1;if(ch&&ch.got<1){cb.style.bottom=ch.y+'px';if(ch.y>=q.z-6&&ch.y<=q.z+q.zone-10){ch.got+=dt*.9;cb.style.opacity=1-ch.got*.5;if(ch.got>=1)SFX.coin()}}
 $('#fz').style.cssText=`bottom:${q.z}px;height:${q.zone}px;opacity:${on?1:.6}`;$('#ff').style.bottom=(q.y-8)+'px';$('#fp').style.height=clamp(q.p,0,100)+'%';
 if(q.p>=100){const f=q.fish;end();S.stats.fish++;if(f.leg)S.stats['leg_'+f.id]=1;const cm=f.cm[0]+ri(f.cm[1]-f.cm[0]),pq=f.leg?0:Math.max(q.miss<.4?1:0,roll(skillLv('balikci'),q.miss<1?.25:0)),fid=withQ(f.id,pq);give(fid,1);xp('balikci',8+st*3+(q.miss<.4?6:0));const rec=landed(f,cm);let extra='';if(q.chest&&q.chest.got>=1)extra='\n'+t('In the net: ','Yanında çıktı: ')+treasure();panel(nm(fid),cm+' cm'+(q.miss<.4?' · '+t('Perfect!','Kusursuz!'):'')+(rec?' · '+t('your record','rekorun'):'')+(f.leg?' · '+t('A legend!','Efsane!'):'')+extra,[])}
 else if(q.p<=0){end();toast(t('It got away.','Kaçtı.'));SFX.no()}
 function end(){fishing=null;$('#fish').hidden=true;paused=false;$('#fimg').src=''}}

/* ---------- the mine ---------- */
function mineGate(){const btns=[[t('Floor 1','1. kat'),()=>{shut();enterMine(1)}]];for(let f=5;f<=Math.min(S.deep,F().source?100:60);f+=5)btns.push([f+t('. floor (lift)','. kat (asansör)'),()=>{shut();enterMine(f)}]);
 panel(t('Old quarry mine','Eski maden'),t('Deepest reached: ','En derin: ')+S.deep+'/'+(F().source?100:60),btns)}
function enterMine(f){f=Math.min(F().source?100:60,f);mineM=mineMap(f,(S.year*997+S.season*101+S.day*31+f*13+ri(999))|0);mineM.floor=f;S.deep=Math.max(S.deep,f);
 if(f%10===5){const[x,y]=mineM.spots.start;mineM.fill(x+2,y-1,3,2,T_.WATER);mineM.nodes=mineM.nodes.filter(n=>!(n.x>=x+2&&n.x<x+5&&n.y>=y-1&&n.y<y+1));mineM.mons=mineM.mons.filter(m=>ter(...tileAt(m.x,m.y))!==T_.WATER)}
 setMap('mine',...mineM.spots.start);toast(f+t('. floor','. kat'))}
function leaveMine(){mineM=null;setMap('hills',18,9);S.dir=0}
function ladder(x,y){if(M.floor>=(F().source?100:60)||M.objs.some(o=>o.act==='down'))return;M.put('ladder',x,y,{act:'down'});toast(t('A way down.','Aşağı inen bir yol.'));SFX.fanfare()}
function mineNode(n){if(n.b===10)return smash(n);if(!tire(toolCost('kazma',2.5)*(hasProf('maden',3)?.5:1)))return;swing=.28;SFX.rock();n.hp-=1+S.tools.kazma+(skillLv('maden')>5?1:0);n.sh=.18;puff(n.x,n.y,'#a59f9f');if(n.hp>0)return;M.nodes.splice(M.nodes.indexOf(n),1);
 const bonus=Math.random()<skillLv('maden')*.04?1:0;if(n.b<0)give(Math.random()<.3?'sutasi':'kuvars',1);else if(!n.b){give('tas',1+ri(2));if(Math.random()<.06)give('komur',1)}else give([0,'bakirc','demirc','altinc','ametist','firuze','yakut','kuvars','komur','camur'][n.b],1+bonus+(n.b<4?ri(2)+(hasProf('maden',0)?1:0):0)+(n.b>3&&n.b<8&&hasProf('maden',1)&&Math.random()<.4?1:0));if(Math.random()<.045+buff('sans')*.01)give(['geod','geod2','geod3'][M.tier],1);if(Math.random()<.012)give(Math.random()<.3&&!pagesDone()?'q_sayfa':pick(FINDS)[0],1);S.stats.rock=(S.stats.rock||0)+1;xp('maden',n.b?8:3);
 if(Math.random()<1/(M.nodes.length/2+2)||!M.nodes.length)ladder(n.x,n.y);rebuild()}
function strike(m){if(swing>.05)return;swing=.3;let dmg=8+S.tools.kilic*7+skillLv('guc')+ri(5);if(hasProf('guc',0))dmg=Math.round(dmg*1.15);const crit=Math.random()<(hasProf('guc',2)?.2:.04)+buff('sans')*.02;if(crit)dmg*=2;m.hp-=dmg;m.fl=.15;SFX.hit();float(dmg+(crit?'!':''),m.x,m.y-14);const d=Math.hypot(m.x-S.px,m.y-S.py)||1;if(m.k!==5){const x=m.x+(m.x-S.px)/d*10,y=m.y+(m.y-S.py)/d*10;if(!at(...tileAt(x,y))){m.x=x;m.y=y}}
 if(m.hp<=0){M.mons.splice(M.mons.indexOf(m),1);xp('guc',m.k===5?400:10+m.k*3);S.stats.kill=(S.stats.kill||0)+1;questEvent('kill',m.k);if(m.k===5){give('sutasi',1);give('altin',5);if(M.floor>60)give(pick(['zumrut','yildiz','lacivert']),2);ladder(...tileAt(m.x,m.y));toast(t('The sleeper lies down again. You take the water stone.','Uyuyan yeniden yattı. Su taşını aldın.'))}else{if(Math.random()<.6)give(['camur','kabuk','zar','spor','kor',0,'kabuk','zar','kuvars'][m.k],1);if(!M.mons.length&&!M.objs.some(o=>o.act==='down'))ladder(...tileAt(m.x,m.y))}}}
function moveMons(dt){if(S.map!=='mine')return;for(const m of M.mons){m.fl=Math.max(0,(m.fl||0)-dt);const dx=S.px-m.x,dy=S.py-m.y,d=Math.hypot(dx,dy)||1;if(d<110){const sp=m.sp*dt*(m.k===6?((performance.now()/700|0)%3===0?3.2:.5):1),x=m.x+dx/d*sp,y=m.y+dy/d*sp;if(m.k===2||m.k===7||!at(...tileAt(x,m.y)))m.x=x;if(m.k===2||m.k===7||!at(...tileAt(m.x,y)))m.y=y}
  if(d<(m.k===5?22:11)&&hurtT<=0){hurtT=1.1;S.hp-=Math.max(2,Math.round((m.dmg-skillLv('guc')*.8-buff('savun'))*(hasProf('guc',3)?.67:1)));SFX.hurt();if(S.hp<=0){S.hp=0;updateHUD();toast(t('You black out…','Gözün karardı…'));for(const k of Object.keys(S.inv))if(item(k).c==='madde'&&Math.random()<.5)S.inv[k]=Math.ceil(S.inv[k]/2);mineM=null;S.map='farm';return sleep(true)}updateHUD()}}}

/* ---------- night and morning ---------- */
const wet=()=>S.weather==='rain'||S.weather==='storm';
function weatherRoll(season,day){const r=Math.random();if(day===14)return'sun';if(season<3&&r>.965)return'fog';if(season===1&&r<.045||season===2&&r<.07)return'storm';return season===3?(r<.3?'snow':'sun'):r<[.22,.1,.28][season]?'rain':'sun'}
function sleep(fainted){paused=true;fishing=null;$('#fish').hidden=true;$('#fade').classList.add('on');
 setTimeout(()=>{const sold=Object.entries(S.ship).reduce((a,[k,n])=>a+worth(k)*n,0);S.money+=sold;for(const k in S.ship)tally('ship',base(k),S.ship[k]);S.lastSold=sold;S.stats.ship+=sold;S.ship={};const lost=fainted?Math.min(500,S.money*.05|0):0;S.money-=lost;const left=Math.max(0,1560-S.min)+360;
  const notes=[];const wasSeason=S.season;S.day++;S.stats.days++;if(S.day>28){S.day=1;S.season=(S.season+1)%4;if(!S.season)S.year++;notes.push(L(SEAS[S.season])+t(' has come.',' geldi.'))}
  S.weather=S.day===1&&S.weather==='snow'&&S.season!==3?'sun':S.tomorrow;if(S.season!==3&&S.weather==='snow')S.weather='rain';if(S.season===3&&S.weather!=='sun')S.weather='snow';S.tomorrow=weatherRoll(S.season,S.day+1);S.min=360;S.energy=fainted?Math.round(S.maxE*.6):S.maxE;S.hp=maxHp();S.buff=null;
  let died=0;
  for(const mapn of['farm','sera','ada']){const soil=S.soil[mapn],pl=S.placed[mapn]||[];
   for(const k in soil){const s=soil[k];if(s.c&&!s.dead){const c=CROPS[s.c];if(mapn==='farm'&&S.season!==wasSeason&&!c.s.includes(String(S.season))){s.dead=1;died++}else if(s.w)s.d+=s.f==='c_hizgubre'?1.34:s.f==='c_gubre'||s.f==='c_iyigubre'?1.15:1}
    if(!s.c&&Math.random()<.18&&!s.f){delete soil[k];continue}s.w=wet()&&mapn!=='sera'?1:0}
   for(const p of pl)if(!p.tree&&item(p.id).i[1]==='sprinkler'){const v=item(p.id).ov||0,r=v===2?2:1;for(let dy=-r;dy<=r;dy++)for(let dx=-r;dx<=r;dx++){if(!v&&Math.abs(dx)+Math.abs(dy)>1)continue;const s=soil[key(p.x+dx,p.y+dy)];if(s)s.w=1}}}
  if(F().married){let n=0;for(const k in S.soil.farm){const s=S.soil.farm[k];if(s.c&&!s.w&&n<14){s.w=1;n++}}if(Math.random()<.4){const d=pick(['menemen','gozleme','sutlac','demlicay']);give(d,1,1);notes.push(V[F().married].n+t(' made you ',' senin için hazırladı: ')+nm(d))}}
  const scare=S.placed.farm.filter(p=>!p.tree&&item(p.id).i[1]==='scarecrow');let crows=0;
  for(const k in S.soil.farm){const s=S.soil.farm[k],[x,y]=k.split(',').map(Number);if(s.c&&!s.dead&&crows<2&&S.stats.days>6&&Math.random()<.012&&!scare.some(p=>Math.abs(p.x-x)<=6&&Math.abs(p.y-y)<=6)){s.c=null;s.d=0;crows++}}
  if(crows)notes.push(t('Crows took ','Kargalar götürdü: ')+crows+t(' plants. A scarecrow would help.',' fide. Korkuluk işe yarar.'));if(died)notes.push(died+t(' plants died with the season.',' fide mevsim dönünce kurudu.'));
  for(const mapn in S.placed)for(const p of S.placed[mapn]){if(p.tree){p.age++;if(p.age>=28&&TREES[p.tree][2].includes(String(S.season)))p.fruit=Math.min(3+(p.age>140?2:0),(p.fruit||0)+(p.age%3===0?1:0));else if(!TREES[p.tree][2].includes(String(S.season)))p.fruit=0;continue}if(p.out)p.t-=left;if(item(p.id).i[1]==='hive'&&!p.out&&S.season!==3){p.days=(p.days||0)+1;if(p.days>=4){p.days=0;p.out='bal';p.n=1;p.t=0}}}
  for(const a of S.animals){const q=ANIM[a.k],h=q.h;if(!S.feed[h]&&!aniOut()&&S.hay>0){S.hay--;S.feed[h]++}if(S.feed[h]>0||aniOut()){if(S.feed[h]>0&&!aniOut())S.feed[h]--;a.days++;if(a.days%q.ev===0){const n=a.love>=160&&Math.random()<.4?2:1,o_=withQ(q.out,roll(a.love/40,0));S.nest[h][o_]=(S.nest[h][o_]||0)+n}}else{a.love=Math.max(0,a.love-6);notes.push(a.name+t(' went hungry.',' aç kaldı.'))}a.pet=0}
  const farm=S.deb.farm;const freeAt=(x,y)=>!farm.some(d=>d.x===x&&d.y===y)&&!S.soil.farm[key(x,y)]&&!S.placed.farm.some(p=>p.x===x&&p.y===y);
  for(let i=0;i<(S.day===1?14:2);i++){const x=2+ri(27),y=19+ri(11);if(freeAt(x,y)&&!(x<9&&y>22)&&farm.length<150)farm.push({x,y,k:S.season===3?'rock':pick(['weed','weed','weed','rock','log']),v:ri(3),hp:2})}
  for(const d of farm)d.hp=Math.max(1,d.hp||HPD[d.k]);
  if(S.deb.hills.length<60)for(let i=0;i<5;i++){const x=2+ri(13),y=15+ri(13),k=pick(['tree','rock','weed']);if(!S.deb.hills.some(d=>Math.abs(d.x-x)<2&&Math.abs(d.y-y)<2))S.deb.hills.push({x,y,k,v:ri(3),hp:HPD[k]})}
  for(const id in S.npc){S.npc[id].talk=0;S.npc[id].gift=0;S.npc[id].chat=0}
  nightly(notes,wasSeason);spawnForage();
  gcache={};S.map='x';setMap('in_home',3,5);S.dir=0;save();$('#fade').classList.remove('on');
  const msg=[`${L(SEAS[S.season])} ${S.day}, ${t('year','yıl')} ${S.year} · ${L(WN[S.weather])}`];if(sold)msg.push(t('Sales: ','Satış geliri: ')+money(sold));if(fainted)msg.push(t('Someone carried you home. Lost: ','Biri seni eve taşıdı. Kayıp: ')+money(lost));
  const bd=Object.values(V).find(p=>p.bd[0]===S.season&&p.bd[1]===S.day);if(bd)msg.push(t('Birthday today: ','Bugün doğum günü: ')+bd.n);if(S.day===FEST[S.season].d)msg.push(L(FEST[S.season].n)+(S.season===1?t(': at the lake, after 9.',': gölde, saat 9’dan sonra.'):t(': in the square, after 9.',': meydanda, saat 9’dan sonra.')));
  panel(t('Morning','Günaydın'),msg.concat(notes).join('\n'),[]);afterPanel=morning;if(sold)SFX.coin()},900)}
function spawnForage(){const where={farm:'f',village:'f',hills:'oy',lake:'l',orman:'o',ada:'lf'};S.forage={};S.digs={};
 for(const mapn in where){const list=FORAGE.filter(f=>f[3].includes(String(S.season))&&[...f[4]].some(c=>where[mapn].includes(c))).map(f=>f[0]);if(!list.length)continue;const m=MAPS[mapn](S),out=[],n=mapn==='orman'?12:mapn==='hills'?8:mapn==='village'?3:5;
  for(let i=0;i<60&&out.length<n;i++){const x=2+ri(m.w-4),y=3+ri(m.h-5),c=m.ter[y*m.w+x];if(!(c===T_.GRASS||(mapn==='lake'&&c===T_.SAND)))continue;if(m.lev[y*m.w+x]!==m.lev[(y+1)*m.w+x])continue;let hit=false;for(const o of m.objs)if(o.s)footprint(o,(a,b)=>{if(a===x&&b===y)hit=true});if(!hit&&!(S.deb[mapn]||[]).some(d=>d.x===x&&d.y===y)&&!(S.soil[mapn]||{})[key(x,y)])out.push({x,y,id:pick(list)})}
  S.forage[mapn]=out;digSpots(mapn,m)}}

/* ---------- loop ---------- */
const keys={},joy={on:0,id:-1,x:0,y:0,dx:0,dy:0};
function step(dt){
 if(swing>0)swing-=dt;if(hurtT>0)hurtT-=dt;
 for(const p of floats)p.t-=dt;floats=floats.filter(p=>p.t>0);for(const p of parts){p.t-=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=90*dt}parts=parts.filter(p=>p.t>0);
 if(paused)return;
 const before=S.min/10|0;S.min+=dt/.7;if((S.min/10|0)!==before){updateHUD();if(S.map!=='mine'){for(const mapn in S.placed)for(const p of S.placed[mapn])if(p.out&&p.t>0)p.t-=10;if(M.objs.some(o=>o.sunday))rebuild();tick10()}if((S.min/10|0)===144)toast(t('It is past midnight. Time for bed.','Gece yarısını geçti. Yatma vakti.'))}
 if(S.min>=1560){toast(t('You fall asleep where you stand.','Olduğun yerde uyuyakaldın.'));return sleep(true)}
 let dx=0,dy=0;if(joy.on){dx=joy.dx;dy=joy.dy}dx+=(keys.ArrowRight||keys.KeyD?1:0)-(keys.ArrowLeft||keys.KeyA?1:0);dy+=(keys.ArrowDown||keys.KeyS?1:0)-(keys.ArrowUp||keys.KeyW?1:0);
 const d=Math.hypot(dx,dy);
 if(fishing&&!fishing.game){const f=fishing;if(f.wait>0){f.wait-=dt;if(f.wait<=0){f.bite=1;float('!',f.x,f.y-10);tone(880,.12);if(navigator.vibrate)navigator.vibrate(40)}}else{f.bite-=dt;if(f.bite<=0){fishing=null;toast(t('It got away.','Kaçtı.'))}}if(d>.3)fishing=null}
 if(d>.18&&swing<=.1){const m=Math.min(1,d),sp=(62+buff('hiz')*13+(S.ride?44:0))*m*dt,vx=dx/d*sp,vy=dy/d*sp;S.dir=Math.abs(dx)>Math.abs(dy)*1.1?(dx>0?2:3):(dy>0?0:1);
  const from=tileAt(S.px,S.py);const stuck=!free(S.px,S.py,from);
  if(stuck){S.px+=vx;S.py+=vy}else{if(free(S.px+vx,S.py,from))S.px+=vx;if(free(S.px,S.py+vy,from))S.py+=vy}
  S.px=clamp(S.px,4,M.w*TS-4);S.py=clamp(S.py,4,M.h*TS-4);const a=walkT/1|0;walkT+=dt*7*m;if((walkT/2|0)!==(a/2|0))SFX.step();
  const[tx,ty]=tileAt(S.px,S.py);for(const e of M.exits)if(tx>=e.x&&tx<e.x+e.w&&ty>=e.y&&ty<e.y+e.h){if(e.out)leaveRoom();else setMap(e.to,e.tx,e.ty);return}}
 else walkT=0;
 if(holdAct){holdT-=dt;if(holdT<=0){holdT=.34;const q=intent();if(q&&q.rep)act()}}
 movePeople(dt);moveAnimals(dt);moveMons(dt);moveExtra(dt)}
const float=(s,x,y)=>{if(x===undefined){x=S.px;y=S.py-26-floats.filter(f=>f.t>.9).length*9}floats.push({s,x,y,t:1.3})};
function puff(x,y,c){for(let i=0;i<7;i++)parts.push({x:x*TS+8+rnd(-5,5),y:y*TS+9+rnd(-3,3),vx:rnd(-25,25),vy:rnd(-55,-10),t:rnd(.2,.45),c})}

/* ---------- drawing ---------- */
function resize(){const w=innerWidth,h=innerHeight;const d=Math.min(3,window.devicePixelRatio||1),far=S&&S.zoom?[1,1.28,.8][S.zoom]:1;K=Math.max(1.5,Math.round(Math.min(w,h*1.25)/196*d*far)/d);VW=Math.ceil(w/K);VH=Math.ceil(h/K);cv.width=VW;cv.height=VH;cv.style.width=VW*K+'px';cv.style.height=VH*K+'px';dark.width=VW;dark.height=VH;g.imageSmoothingEnabled=false}
const weather=[];
function render(now){if(!S||!M||!G)return;const W=M.w*TS,H=M.h*TS;
 const cx=Math.round(W<=VW?(W-VW)/2:clamp(S.px-VW/2,0,W-VW)),cy=Math.round(H<=VH?(H-VH)/2:clamp(S.py-VH/2-8,0,H-VH));
 g.setTransform(1,0,0,1,0,0);const inside=!!M.room;g.fillStyle=S.map==='mine'||S.map==='sera'||inside?'#0d0a14':S.map==='ada'?'#245a86':'#1c2c24';g.fillRect(0,0,VW,VH);g.translate(-cx,-cy);
 g.drawImage(G.cv,0,0);
 const x0=Math.max(0,cx/TS|0),x1=Math.min(M.w-1,(cx+VW)/TS|0),y0=Math.max(0,cy/TS|0),y1=Math.min(M.h-1,(cy+VH)/TS|0);
 for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++)if(M.ter[y*M.w+x]===T_.WATER){const v=h2(x,y,7),ph=(now/900+v*5)%3;if(ph<1){g.fillStyle='rgba(230,250,255,'+(.5*Math.sin(ph*3.14))+')';g.fillRect(x*TS+(v*11|0)+(ph*3|0),y*TS+(h2(x,y,8)*13|0),3,1)}}
 const soil=S.soil[S.map]||{};
 for(const k in soil){const[x,y]=k.split(',').map(Number),s=soil[k];const m=(soil[key(x,y-1)]?1:0)|(soil[key(x+1,y)]?2:0)|(soil[key(x,y+1)]?4:0)|(soil[key(x-1,y)]?8:0);g.drawImage(soilTile(m,s.w,S.season,(x+y*3)%3),x*TS,y*TS);if(s.f){g.fillStyle='#d8c090';g.fillRect(x*TS+3,y*TS+12,2,1);g.fillRect(x*TS+11,y*TS+4,2,1)}}
 const list=[];const push=(y,f)=>list.push([y,f]);
 const sprite=(o,x,y,alpha)=>{if(alpha<1)g.globalAlpha=alpha;g.drawImage(o.cv,Math.round(x-o.ax),Math.round(y-o.ay));g.globalAlpha=1};
 const lights=[];const seaArt=S.map==='mine'?0:S.map==='sera'||inside?1:S.season;
 for(const o of M.objs){if(!visible(o))continue;const fx=o.x*TS+8,fy=o.y*TS+14+(o.dy||0);if(fx<cx-90||fx>cx+VW+90||fy<cy-10||fy>cy+VH+170)continue;
  let v=o.v;if(o.spin)v=(now/110|0)%8;const b=obj(o.n,seaArt,v);
  const over=b.h>40&&S.py<fy-10&&S.py>fy-b.ay+6&&Math.abs(S.px-fx)<b.w/2;
  push(b.flat?-1e9:o.wall?-1e8+o.x:fy,()=>sprite(b,fx,fy,over?.5:1));
  if(b.lit&&(S.map==='mine'||inside||S.min>1080||o.lamp&&S.min>1050))for(const q of b.lit)lights.push([fx-b.ax+q[0]+q[2]/2,fy-b.ay+q[1]+q[3]/2,o.lamp?46:26,fx-b.ax+q[0],fy-b.ay+q[1],q[2],q[3]])}
 if(S.map!=='mine'){
  for(const d of S.deb[S.map]||[]){const fx=d.x*TS+8,fy=d.y*TS+13;if(fx<cx-40||fx>cx+VW+40||fy<cy-10||fy>cy+VH+90)continue;d.sh=Math.max(0,(d.sh||0)-.016);const sx=d.sh?Math.sin(now/20)*1.6:0;
   const name=d.k==='tree'?['mese','cam','mese'][d.v%3]:d.k;const b=obj(name,S.season,d.v);const over=d.k==='tree'&&S.py<fy-6&&S.py>fy-b.ay&&Math.abs(S.px-fx)<b.w/2.4;push(b.flat?-1e8:fy,()=>sprite(b,fx+sx,fy,over?.5:1))}
  for(const k in soil){const s=soil[k];if(!s.c)continue;const[x,y]=k.split(',').map(Number),c=CROPS[s.c];const st=s.d>=c.d?3:s.d<=0?0:s.d<c.d*.4?1:2;const im=cropArt(s.c,st);push(y*TS+12,()=>{if(s.dead){g.globalAlpha=.55;g.filter='sepia(1) brightness(.7)'}if(s.big)g.drawImage(im,x*TS-19,y*TS-38,54,72);else g.drawImage(im,x*TS-1,y*TS-11);g.globalAlpha=1;g.filter='none';if(st===3&&!s.dead&&(now/500|0)%2){g.fillStyle='#fff6cc';g.fillRect(x*TS+13,y*TS-6,1,3);g.fillRect(x*TS+12,y*TS-5,3,1)}})}
  drawExtra(push,sprite,lights,now,cx,cy);
  for(const f of wilds()){const im=icon(f.id);push(f.y*TS+12,()=>{g.fillStyle='rgba(20,10,30,.25)';g.fillRect(f.x*TS+4,f.y*TS+13,8,2);g.drawImage(im,f.x*TS+2,f.y*TS+2,12,12)})}
  for(const p of S.placed[S.map]||[]){const fx=p.x*TS+8,fy=p.y*TS+14;
   if(p.tree){const v=p.age<10?0:p.age<28?1:p.fruit?3:2;const b=obj('f_'+p.tree,S.season,v);push(fy,()=>sprite(b,fx,fy,S.py<fy-6&&S.py>fy-b.ay&&Math.abs(S.px-fx)<b.w/2.4?.5:1));continue}
   const ob=item(p.id).i[1];
   if(/^p_/.test(ob)){push(-9e8,()=>{const tah=ob==='p_tahta';for(let i=0;i<4;i++){const u=i&1?8:1,v=i&2?8:1;g.fillStyle=tah?'#96643c':'#979088';g.fillRect(p.x*TS+u,p.y*TS+v,7,6);g.fillStyle=tah?'#cf9f63':'#cfc7b4';g.fillRect(p.x*TS+u,p.y*TS+v,7,1)}});continue}
   const fi=item(p.id),wx=(pw(p)-1)*8;if(fi.fk){const b=obj(ob,1,fi.ov);push(fi.fk==='f'?-8e8:-1e8+p.x,()=>sprite(b,fx+wx,fi.fk==='f'?fy+8:fy-10,1));continue}
   let v=item(p.id).ov||0;if(ob==='fence'||ob==='stonefence'){const same=(x,y)=>S.placed[S.map].some(q=>q.x===x&&q.y===y&&!q.tree&&item(q.id).i[1]===ob);v=(same(p.x,p.y-1)?1:0)|(same(p.x+1,p.y)?2:0)|(same(p.x,p.y+1)?4:0)|(same(p.x-1,p.y)?8:0)}
   const b=obj(ob,S.season,v);push(fy,()=>{sprite(b,fx+wx,fy,1);if(p.out&&p.t<=0){const y=fy-b.ay-14+Math.sin(now/220)*2;g.fillStyle='#fff6e0';g.fillRect(fx-7,y,14,14);g.drawImage(icon(p.out),fx-6,y+1,12,12)}});
   if(b.lit&&(S.min>1080||inside))lights.push([fx+wx,fy-14,ob==='lamp'?52:38])}
 }else{
  for(const f of wilds()){const im=icon(f.id);push(f.y*TS+12,()=>g.drawImage(im,f.x*TS+2,f.y*TS+2,12,12))}
  for(const b of M.bombs||[])push(b.y*TS+12,()=>{g.drawImage(icon('c_bomba'),b.x*TS,b.y*TS);if((now/90|0)%2){g.fillStyle='#ffd860';g.fillRect(b.x*TS+12,b.y*TS-1,3,3)}});
  for(const n of M.nodes){const fx=n.x*TS+8,fy=n.y*TS+14;n.sh=Math.max(0,(n.sh||0)-.016);const b=n.b===10?obj(n.ob,0,0):n.b<0?obj('crystal',0,1):obj('node',0,n.b+n.k*100);push(fy,()=>sprite(b,fx+(n.sh?Math.sin(now/20)*1.5:0),fy,1));if(n.b<0||n.b>3&&n.b<8)lights.push([fx,fy-6,18])}
  for(const m of M.mons){const im=monArt(m.k,(now/260|0)%2);push(m.y+4,()=>{g.fillStyle='rgba(0,0,0,.3)';g.fillRect(m.x-6,m.y+3,12,2);if(m.fl)g.filter='brightness(3)';g.drawImage(im,Math.round(m.x-im.width/2),Math.round(m.y-im.height+6-(m.k===2||m.k===7?6:0)));g.filter='none';if(m.hp<m.max){g.fillStyle='#1c1226';g.fillRect(m.x-10,m.y-im.height+2,20,3);g.fillStyle='#e0503a';g.fillRect(m.x-9,m.y-im.height+3,18*m.hp/m.max,1)}});if(m.k===4||m.k===3||m.k===5)lights.push([m.x,m.y-8,m.k===5?60:24])}
 }
 const shadow=(x,y,w=10)=>{g.fillStyle='rgba(24,18,48,.28)';g.beginPath();g.ellipse(x,y,w/2,2.4,0,0,7);g.fill()};
 for(const id in ents.npc){const e=ents.npc[id];push(e.y+4,()=>{shadow(e.x,e.y+4);g.drawImage(fig(id,e.dir,e.walk?(e.walk|0)%4:0),Math.round(e.x-12),Math.round(e.y-29));bubble(id,e,now)})}
 for(const e of ents.ani)if(aniOut()||inside){const im=animArt(e.a.k,(e.vx||e.vy)?(e.f|0)%2:0);push(e.y+4,()=>{shadow(e.x,e.y+4,im.width*.6);g.save();g.translate(Math.round(e.x),Math.round(e.y+5));g.scale(e.dir,1);g.drawImage(im,-im.width/2,-im.height);g.restore();if(!e.a.pet){g.fillStyle='#f06a8a';g.fillRect(e.x-1,e.y-im.height+Math.sin(now/300),3,2)}})}
 if(S.ride)push(S.py+4.1,()=>{shadow(S.px,S.py+5,20);const im=animArt('esek',walkT?(walkT|0)%2:0),lx=S.dir===3?-1:1;g.save();g.translate(Math.round(S.px),Math.round(S.py+6));g.scale(lx,1);g.drawImage(im,-17,-28);g.restore()});
 if($('#title').hidden)push(S.py+4,()=>{if(S.ride){g.drawImage(fig('me',S.dir,0),0,0,24,26,Math.round(S.px-13+(S.dir===3?2:0)),Math.round(S.py-40+((walkT|0)%2)),24,26);return}shadow(S.px,S.py+4);if(hurtT>0&&(now/80|0)%2)g.globalAlpha=.4;g.drawImage(fig('me',S.dir,swing>.14?4:swing>0?5:walkT?(walkT|0)%4:0),Math.round(S.px-12),Math.round(S.py-29));g.globalAlpha=1});
 list.sort((a,b)=>a[0]-b[0]);for(const q of list)q[1]();
 if(fishing&&!fishing.game){const f=fishing;g.strokeStyle='rgba(255,255,255,.7)';g.beginPath();g.moveTo(S.px,S.py-16);g.quadraticCurveTo((S.px+f.x)/2,S.py-30,f.x,f.y);g.stroke();g.fillStyle='#e0402e';g.fillRect(f.x-2,f.y-2+(f.bite>0&&f.wait<=0?2:Math.sin(now/300)),4,3);if(f.wait<=0){g.fillStyle='#ffd860';g.fillRect(S.px-1,S.py-40,3,7);g.fillRect(S.px-1,S.py-31,3,3)}}
 for(const p of parts){g.fillStyle=p.c;g.fillRect(p.x|0,p.y|0,2,2)}
 /* target tile */
 const q=!paused&&intent();if(q&&!q.idle&&q.n!=='talk'&&q.n!=='pet'){const[x,y]=target();g.strokeStyle='rgba(255,246,204,.75)';g.strokeRect(x*TS+.5,y*TS+.5,15,15)}
 drawActIcon(q);
 /* light */
 const mine=S.map==='mine';let a=mine?.5:clamp((S.min-1080)/200,0,1)*.6;if(inside)a=S.min>1080?Math.min(a,.34):S.min<420?.12:0;else if(!mine&&S.weather!=='sun'&&S.map!=='sera')a=Math.max(a,S.weather==='storm'?.34:.16);
 g.setTransform(1,0,0,1,0,0);
 if(!mine&&!inside&&S.min>1000&&S.min<1200){g.fillStyle=`rgba(255,120,40,${.14*(1-Math.abs(S.min-1100)/100)})`;g.fillRect(0,0,VW,VH)}
 if(a>0){dg.setTransform(1,0,0,1,0,0);dg.globalCompositeOperation='source-over';dg.clearRect(0,0,VW,VH);dg.fillStyle=`rgba(18,14,52,${a})`;dg.fillRect(0,0,VW,VH);dg.globalCompositeOperation='destination-out';
  const hole=(x,y,r)=>{if(x<-r||y<-r||x>VW+r||y>VH+r)return;const gr=dg.createRadialGradient(x,y,2,x,y,r);gr.addColorStop(0,'rgba(0,0,0,.95)');gr.addColorStop(1,'rgba(0,0,0,0)');dg.fillStyle=gr;dg.beginPath();dg.arc(x,y,r,0,7);dg.fill()};
  hole(S.px-cx,S.py-cy-10,(mine?86:40)+charm('isik')*36);for(const l of lights)hole(l[0]-cx,l[1]-cy,l[2]+Math.sin(now/170+l[0])*1.2);g.drawImage(dark,0,0);
  g.globalCompositeOperation='lighter';for(const l of lights)if(l[3]!==undefined&&!mine&&!inside){g.fillStyle=`rgba(255,180,70,${a*.55})`;g.fillRect(Math.round(l[3]-cx),Math.round(l[4]-cy),l[5],l[6])}g.globalCompositeOperation='source-over'}
 /* sky */
 skyExtra(now);
 if(S.map!=='mine'&&S.map!=='sera'&&!inside){const kind=S.weather==='storm'?'rain':S.weather==='fog'?null:S.weather!=='sun'?S.weather:S.season===2?'leaf':S.season===0?'petal':S.season===1&&S.min>1180?'fly':null,want=kind==='rain'?(S.weather==='storm'?170:90):kind==='snow'?70:kind?10:0;
  if(weather.k!==kind){weather.length=0;weather.k=kind}while(weather.length<want)weather.push({x:Math.random()*VW,y:Math.random()*VH,s:rnd(.6,1.4),p:Math.random()*9});
  for(const p of weather){if(kind==='rain'){p.y+=4.6*p.s;p.x-=S.weather==='storm'?2.6:1.1;g.fillStyle='rgba(190,215,255,.6)';g.fillRect(p.x|0,p.y|0,1,4)}else if(kind==='fly'){p.x+=Math.sin(now/600+p.p)*.3;p.y+=Math.cos(now/800+p.p)*.3;g.fillStyle=`rgba(230,255,120,${.5+Math.sin(now/300+p.p)*.5})`;g.fillRect(p.x|0,p.y|0,1,1)}else{p.y+=(kind==='snow'?.45:.3)*p.s;p.x+=Math.sin(now/700+p.p)*.4;g.fillStyle=kind==='snow'?'#fff':kind==='leaf'?'#d8702a':'#fbd3da';g.fillRect(p.x|0,p.y|0,kind==='snow'&&p.s<1?1:2,kind==='snow'&&p.s<1?1:2)}if(p.y>VH){p.y=-4;p.x=Math.random()*VW}if(p.x<0)p.x+=VW;if(p.x>VW)p.x-=VW}}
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
let afterPanel=null;
function shut(){$('#panel').hidden=true;paused=!$('#talk').hidden||!$('#title').hidden||!$('#mg').hidden;$('#tabs').hidden=true;updateHUD();if(afterPanel&&!paused){const f=afterPanel;afterPanel=null;f()}}
$('#panel').addEventListener('click',e=>{wake();if(e.target.id==='panel'||e.target.closest('.x'))return shut();const b=e.target.closest('[data-a]');if(!b)return;const a=b.dataset.a,i=a.indexOf(':'),k=i<0?a:a.slice(0,i),v=i<0?'':a.slice(i+1);const tab=b.closest('#tabs');if(tab)return menu(v);tone(440,.03,'square',.02);handlers[k]&&handlers[k](v)});
let tabNow='bag';
function menu(tab){tabNow=tab||tabNow;const T=[['bag',t('Bag','Çanta')],['craft',t('Make','Yap')],['log',t('Quests','Görevler')],['folk',t('People','Köylüler')],['map',t('Map','Harita')],['book',t('Notebook','Defter')],['set',t('Settings','Ayarlar')]];$('#tabs').hidden=false;$('#tabs').innerHTML=T.map(q=>`<button data-a="tab:${q[0]}" class="${q[0]===tabNow?'on':''}"><img src="${signURL(TABI[q[0]])}" alt=""><span>${q[1]}</span></button>`).join('');
 if(tabNow==='bag')bag();else if(tabNow==='craft')craftPanel();else if(tabNow==='folk')folkPanel();else if(tabNow==='log')logPanel();else if(tabNow==='map')mapPanel();else if(tabNow==='book')bookPanel();else settings()}
function settings(){const draw=()=>show(t('Settings','Ayarlar'),`<button class=btn data-a="s">${t('Sound effects','Ses efektleri')}: ${S.sound?t('on','açık'):t('off','kapalı')}</button><button class=btn data-a="m">${t('Music','Müzik')}: ${S.music?t('on','açık'):t('off','kapalı')}</button><button class=btn data-a="z">${t('View','Görüş')}: ${[t('normal','normal'),t('near','yakın'),t('far','uzak')][S.zoom||0]}</button><button class=btn data-a="q">${t('Save and go to the title','Kaydet ve başa dön')}</button><p class=dim>${t('The game also saves when you sleep or leave.','Uyuduğunda ve oyundan çıktığında da kaydedilir.')}</p>`,
 {s:()=>{S.sound=S.sound?0:1;draw()},m:()=>{S.music=S.music?0:1;draw()},z:()=>{S.zoom=((S.zoom||0)+1)%3;resize();draw()},q:()=>{if(S.map==='mine')leaveMine();save();$('#panel').hidden=true;$('#tabs').hidden=true;title()}});draw()}
function chooseSel(){const ids=Object.keys(S.inv).filter(i=>['tohum','gubre','esya','fidan'].includes(item(i).c)).sort((a,b)=>item(a).c<item(b).c?1:-1);
 show(t('What to hold','Eline ne alacaksın'),`<div class=grid>${ids.map(i=>`<button class="cell${i===S.sel?' on':''}" data-a="p:${i}"><img src="${iconURL(i)}"><i>${S.inv[i]}</i><u>${esc(nm(i))}</u></button>`).join('')}</div><button class=btn data-a="none">${t('Empty hands','Elim boş kalsın')}</button>`,{p:i=>{S.sel=i;shut()},none:()=>{S.sel=null;shut()}})}

/* ---------- HUD ---------- */
let toastT;
function toast(s){const e=$('#toast');e.textContent=s;e.classList.add('on');clearTimeout(toastT);toastT=setTimeout(()=>e.classList.remove('on'),2600)}
function updateHUD(){if(!S)return;$('#date').textContent=`${DAYN[(S.day-1)%7]} ${S.day} ${L(SEAS[S.season])}`;$('#time').innerHTML=signI(S.weather==='sun'&&S.min>1140?'ay':WICON[S.weather])+'<span>'+clockText()+'</span>';$('#money').innerHTML=signI('para')+'<span>'+S.money.toLocaleString(TR?'tr-TR':'en-US')+'</span>';
 $('#en i').style.height=clamp(S.energy/S.maxE*100,0,100)+'%';$('#hp').hidden=S.map!=='mine'&&S.hp>=maxHp();$('#hp i').style.height=clamp(S.hp/maxHp()*100,0,100)+'%';hudMore();
 const sel=S.sel&&have(S.sel);$('#sel img').src=sel?iconURL(S.sel):'';$('#sel img').style.visibility=sel?'visible':'hidden';$('#sel i').textContent=sel?have(S.sel):'';actKey=''}

/* ---------- input ---------- */
cv.addEventListener('pointerdown',e=>{wake();if(fishing&&!fishing.game)return hook();if(joy.on||paused)return;joy.on=1;joy.id=e.pointerId;joy.x=e.clientX;joy.y=e.clientY;joy.dx=joy.dy=0;const j=$('#joy');j.style.left=e.clientX+'px';j.style.top=e.clientY+'px';j.hidden=false;try{cv.setPointerCapture(e.pointerId)}catch(_){}});
cv.addEventListener('pointermove',e=>{if(!joy.on||e.pointerId!==joy.id)return;let dx=(e.clientX-joy.x)/42,dy=(e.clientY-joy.y)/42;const d=Math.hypot(dx,dy);if(d>1){dx/=d;dy/=d}joy.dx=dx;joy.dy=dy;$('#joy i').style.transform=`translate(${dx*30}px,${dy*30}px)`});
const joyEnd=e=>{if(e&&e.pointerId!==joy.id)return;joy.on=0;joy.dx=joy.dy=0;$('#joy').hidden=true;$('#joy i').style.transform=''};
cv.addEventListener('pointerup',joyEnd);cv.addEventListener('pointercancel',joyEnd);
$('#act').addEventListener('pointerdown',e=>{e.preventDefault();wake();if(fishing&&!fishing.game)return hook();act();holdAct=1;holdT=.45});
for(const ev of['pointerup','pointercancel','pointerleave'])$('#act').addEventListener(ev,()=>holdAct=0);
$('#sel').onclick=()=>{wake();if(!paused)chooseSel()};$('#bag').onclick=()=>{wake();if(!paused)menu('bag')};$('#menu').onclick=()=>{wake();if(!paused)menu('log')};$('#track').onclick=()=>{wake();if(!paused)menu('log')};$('#ride').onclick=()=>{wake();if(!paused)rideOn()};
const fh=v=>e=>{e.preventDefault();if(fishing&&fishing.game)fishing.game.hold=v};$('#fish').addEventListener('pointerdown',fh(1));addEventListener('pointerup',fh(0));addEventListener('pointercancel',fh(0));
addEventListener('keydown',e=>{keys[e.code]=1;if(!S||!$('#title').hidden)return;if(e.code==='Space'||e.code==='KeyE'){e.preventDefault();wake();if(!$('#talk').hidden){$('#talk').click()}else if(fishing){if(fishing.game)fishing.game.hold=1;else hook()}else act()}if(e.code==='Escape'){if(!$('#panel').hidden)shut();else if(!paused)menu('set')}if(e.code==='KeyI'&&!paused)menu('bag')});
addEventListener('keyup',e=>{keys[e.code]=0;if((e.code==='Space'||e.code==='KeyE')&&fishing&&fishing.game)fishing.game.hold=0});
document.addEventListener('visibilitychange',()=>{if(!document.hidden||!S||!$('#title').hidden)return;joyEnd();holdAct=0;save();if(!paused&&!fishing)menu('set')});
addEventListener('pagehide',()=>{if(S&&$('#title').hidden)save()});
setInterval(()=>{if(S&&$('#title').hidden&&!fishing)save()},20000);
addEventListener('resize',resize);

/* ---------- title ---------- */
function title(){paused=true;const T=$('#title');T.hidden=false;document.body.classList.add('titled');$('#tnew').textContent=t('New game','Yeni oyun');$('#tcont').textContent=t('Continue','Devam et');$('#tnew').hidden=false;$('#tcont').hidden=!HAS();$('#tsub').textContent=t('A field, a silent mill, a dry creek','Bir tarla, susmuş bir değirmen, kuru bir dere');
 if(!S||!M){const demo=fresh(0);demo.min=1020;S=demo;S.map='x';setMap('farm',14,16)}
 $('#looks').hidden=true}
function start(s){grow(s);S=s;$('#title').hidden=true;document.body.classList.remove('titled');paused=false;mineM=null;gcache={};figReset();ME_ART=myArt;figReset();const m=S.map;S.map='x';const px=S.px,py=S.py;setMap(m,undefined);S.px=px;S.py=py;resize()}
$('#tcont').onclick=()=>{wake();const s=load();if(s)start(s)};
$('#tnew').onclick=()=>{wake();const go=()=>{const l=$('#looks');$('#tnew').hidden=$('#tcont').hidden=true;l.hidden=false;$('#looks p').textContent=t('Who came to Söğütlü?','Söğütlü’ye kim geldi?');document.querySelectorAll('#looks canvas').forEach((c,i)=>{const x=c.getContext('2d');x.clearRect(0,0,24,36);x.drawImage(figure(FOLKART['me'+i],0,0).cv(),0,0);c.onclick=()=>{const s=fresh(i);S=s;spawnForage();start(s);save();toast(t('Someone is waiting by your door.','Kapının önünde biri bekliyor.'))}})};
 if(!HAS())return go();show(t('Start over?','Baştan mı?'),`<p>${t('Your saved farm will be erased.','Kayıtlı çiftliğin silinecek.')}</p><button class=btn data-a="y">${t('Start over','Baştan başla')}</button><button class=btn data-a="n">${t('Keep my farm','Çiftliğim kalsın')}</button>`,{y:()=>{$('#panel').hidden=true;go()},n:()=>{$('#panel').hidden=true}})};
function frame(now){const dt=Math.min(.05,(now-last)/1000||0);last=now;if(S&&M){if($('#title').hidden){step(dt);fishStep(dt);mgStep(dt);music(dt)}render(now)}requestAnimationFrame(frame)}
