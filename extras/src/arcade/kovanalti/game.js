'use strict';
// Kovan Altı: the run itself. Rooms, the bee, what hits what, the camera and the picture.
const $=i=>document.getElementById(i),KEY='kovanalti',clamp=(v,a,b)=>v<a?a:v>b?b:v;
const cv=$('cv'),g=cv.getContext('2d');let VW=800,VH=450,DPR=1,Z=1,SAFE={t:0,r:0,b:0,l:0};
const freshSave=diff=>({v:1,diff,room:WORLD.start[0],bench:[WORLD.start[0],WORLD.start[1],WORLD.start[2]],pos:null,ab:{},pieces:0,vessel:0,wire:0,needle:0,notch:0,charms:[],worn:[],pollen:0,got:{},boss:{},open:{},maps:{},seen:{},shadow:null,names:[],spell1:0,spell2:0,arts:{},larvae:0,paid:0,kills:{},best:{},ends:{},q:{},elites:0,read:{},acts:{},time:0,talk:0,sash:0,breath:1,sound:1});
let S=null;
// The save lives in localStorage under KEY, with a version number. Nothing there is ever thrown away: a save this build cannot read, or one that a new game
// is about to replace, is first set aside under a new name. Only a running game writes, and it stops writing if someone else has changed the save meanwhile.
const VER=1;
let LIVE=false,MINE=null,SAVED=0,warned=0;
const rawSave=()=>{try{return localStorage.getItem(KEY)}catch(e){return null}};
const parseSave=raw=>{try{const v=JSON.parse(raw);return v&&v.v===VER&&v.ab&&typeof v.ab==='object'&&Array.isArray(v.bench)&&WORLD.rooms[v.bench[0]]?{...freshSave(v.diff),...v}:null}catch(e){return null}};
const loadSave=()=>{const raw=rawSave();return raw===null?null:parseSave(raw)};
function save(){if(!S||!LIVE||RUSH)return;const cur=rawSave();if(cur!==MINE){LIVE=false;toast(t('The save was changed elsewhere. Open the game again.','Kayıt dışarıdan değişti. Oyunu yeniden aç.'));return}
  const next=JSON.stringify(S);try{localStorage.setItem(KEY,next);MINE=next;warned=0}catch(e){if(!warned)toast(t('Could not save','Kaydedilemedi'));warned=1}}
function setAside(raw){try{for(let i=1;i<100;i++){const k=KEY+'.yedek'+i,have=localStorage.getItem(k);if(have===raw)return true;if(have===null){localStorage.setItem(k,raw);return true}}}catch(e){}return false}
const has=c=>S.worn.includes(c);
const maxHp=()=>(S.diff===0?7:5)+Math.floor(S.pieces/2),maxSoul=()=>99+S.vessel*16,notches=()=>3+S.notch,needle=()=>(5+S.needle*3+(has('c30')?3:0))*(has('c12')&&P.hp<=1?1.75:1);
const worn=()=>S.worn.reduce((n,c)=>n+CHARMS[c][1],0);
// ---------- sound
let AC=null,NB=null,DRONE=null;
function wake(){try{AC=AC||new(window.AudioContext||window.webkitAudioContext)();if(AC.state==='suspended')AC.resume()}catch(e){}}
function tone(f,l,ty,v,to,w){if(!AC||!S||!S.sound)return;const o=AC.createOscillator(),q=AC.createGain(),n=AC.currentTime+(w||0);o.type=ty||'triangle';o.frequency.setValueAtTime(f,n);if(to)o.frequency.exponentialRampToValueAtTime(to,n+l);q.gain.setValueAtTime(v||.08,n);q.gain.exponentialRampToValueAtTime(.0006,n+l);o.connect(q).connect(AC.destination);o.start(n);o.stop(n+l+.02)}
function hiss(l,f,v,to){if(!AC||!S||!S.sound)return;if(!NB){NB=AC.createBuffer(1,AC.sampleRate,AC.sampleRate);const d=NB.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1}const s=AC.createBufferSource(),q=AC.createBiquadFilter(),a=AC.createGain(),n=AC.currentTime;s.buffer=NB;q.type='bandpass';q.frequency.setValueAtTime(f,n);if(to)q.frequency.exponentialRampToValueAtTime(to,n+l);a.gain.setValueAtTime(v,n);a.gain.exponentialRampToValueAtTime(.0006,n+l);s.connect(q).connect(a).connect(AC.destination);s.start(n,Math.random()*.4);s.stop(n+l)}
const SND={swing:()=>hiss(.09,3200,.1,900),hit:()=>{hiss(.07,1500,.2,300);tone(180,.1,'square',.05,70)},clink:()=>{tone(2100,.12,'triangle',.05,1500)},jump:()=>tone(260,.09,'sine',.05,420),dj:()=>{hiss(.14,2400,.08,4200);tone(420,.1,'sine',.04,640)},dash:()=>hiss(.18,900,.16,3000),land:()=>hiss(.06,400,.12),slam:()=>{hiss(.35,200,.35,60);tone(70,.3,'sine',.2,35)},hurt:()=>{tone(220,.3,'sawtooth',.1,60);hiss(.2,700,.2)},pick:()=>{tone(1200,.07,'sine',.04);tone(1700,.08,'sine',.03,0,.04)},item:()=>[523,659,784,1047].forEach((f,i)=>tone(f,.5,'triangle',.09,0,i*.1)),heal:()=>{tone(330,.4,'sine',.1,660)},spell:()=>{hiss(.3,600,.2,2500);tone(160,.3,'sawtooth',.06,520)},die:()=>[300,233,185,123].forEach((f,i)=>tone(f,.7,'triangle',.1,0,i*.22)),roar:()=>{tone(90,.8,'sawtooth',.12,45);hiss(.7,300,.2,90)},rumble:()=>{tone(55,.5,'sine',.14,40)},spit:()=>hiss(.1,800,.12,2000),puff:()=>hiss(.25,500,.12,150),blink:()=>tone(900,.14,'sine',.05,200),bench:()=>[392,494,587].forEach((f,i)=>tone(f,.9,'sine',.07,0,i*.18)),win:()=>[392,523,659,784,1047].forEach((f,i)=>tone(f,.7,'triangle',.1,0,i*.15))};
const snd=k=>SND[k]&&SND[k]();
const ROOT={loam:98,comb:110,mould:87,resin:82,cistern:73,thorn:92,winter:123,archive:104,queen:65};
let beat=0;
setInterval(()=>{if(!AC||!S||!S.sound||!RM||PAUSE||document.hidden)return;const f=ROOT[RM.reg];beat++;if(RM.fight){tone(f,.16,'sawtooth',.045,f*.7);if(beat%2)hiss(.05,2500,.05);if(beat%8===0)tone(f*3,.3,'triangle',.04);return}
  if(beat%10===0){tone(f,3.4,'sine',.035);tone(f*1.5,3,'sine',.018,0,.3)}if(beat%7===3&&Math.random()<.6){const s=[2,2.25,2.4,3,3.6,4];tone(f*s[Math.random()*s.length|0],1.6,'sine',.022)}},330);
// ---------- the room
let RM=null,P=null,PAUSE=true,RUSH=null,shakeV=0,freeze=0,banner=null,flash=0,fade=0,time=0;
const unrle=(s,w)=>{const a=s.replace(/(\d+)(\D)/g,(_,n,c)=>c.repeat(+n)),o=[];for(let i=0;i<a.length;i+=w)o.push(a.slice(i,i+w).split(''));return o};
function charAt(tx,ty){const gr=RM.grid,H=RM.th,W=RM.tw;if(tx>=0&&ty>=0&&tx<W&&ty<H){const c=gr[ty][tx];return c==='G'&&!RM.fight?'.':c}let c=gr[clamp(ty,0,H-1)][clamp(tx,0,W-1)];return c==='.'||c==='w'||c==='-'?'.':'#'}
const solidAt=(x,y)=>{const c=charAt(Math.floor(x/T),Math.floor(y/T));return !!SOLID[c]};
const floorAt=(x,y)=>{const c=charAt(Math.floor(x/T),Math.floor(y/T));return !!SOLID[c]||c==='-'||c==='c'};
const PW={at:charAt,get W(){return RM.tw},get H(){return RM.th}};
const hsh=(a,b)=>hash(a,b,77);
function loadRoom(i){const r=WORLD.rooms[i];RM={i,r,reg:r.r,tw:r.w*CW,th:r.h*CH,w:r.w*CW*T,h:r.h*CH*T,grid:unrle(r.g,r.w*CW),foes:[],bosses:[],shots:[],zones:[],parts:[],drops:[],objs:[],crumb:{},fight:0,chunks:new Map(),lever:{},motes:[]};
  S.seen[i]=1;
  // doors opened and walls broken before
  for(const k in S.open)if(k.startsWith(i+':')){const[x,y]=k.split(':')[1].split(',').map(Number);if(RM.grid[y])RM.grid[y][x]='.'}
  r.d.forEach((d,j)=>{if(d[4]==='L'&&S.open['L'+i+'_'+j])openLatch(j)});
  // things
  r.o.forEach((o,j)=>{const k=o[0],key=i+':'+j,x=o[1]*T,y=o[2]*T;if((k==='item'||k==='clot'||k==='gift')&&S.got[key])return;if(k==='gift'&&r.r==='queen'&&!o[3])return;RM.objs.push({k,x,y,arg:o[3],key,tm:hsh(i,j)*2})});
  questObjects(i,r);RM.props=propsOf(RM);
  const ground=r.e.filter(e=>!FOE[e[0]].fly&&e[0]!=='drop');
  // lamps and jars to break, a lost grub here and there
  ground.forEach((e,j)=>{if(hsh(i,j+11)<.45){const x=e[1]*T+(hsh(i,j+23)<.5?-40:40),y=e[2]*T;if(floorAt(x,y+4)&&!solidAt(x,y-12))RM.objs.push({k:'jar',x,y,key:i+':j'+j,v:(hsh(i,j+31)*3)|0})}});
  if(LARVAE[i]&&!S.got[i+':lar'])RM.objs.push({k:'larva',x:LARVAE[i][0],y:LARVAE[i][1],key:i+':lar'});
  if(r.b==='queen'&&S.boss.queen)RM.objs.push({k:'throne',x:(r.ar[0]+15)*T,y:(RM.th-3)*T,key:i+':thr'});
  // creatures
  if(!RUSH){let elite=hsh(i,5)<.28;r.e.forEach((e,j)=>{if(KILLED.has(i+':'+j))return;const Q=QUEST[r.r];if(Q&&Q.room===i&&Q.j===j)return;const type=kindFor(r.r,i,j,e[0]),f=newFoe(type,e[1]*T,e[2]*T-.01,r.r);if(type==='webber')f.y=f.hy=e[2]*T-70;f.idx=j;if(S.diff===2)f.hp=Math.round(f.hp*1.5);if(S.diff===0)f.hp=Math.max(4,Math.round(f.hp*.75));
      if(elite&&!FOE[type].arm&&type!=='burrow'){f.elite=1;f.hp*=3;f.pay*=5;elite=false}f.max=f.hp;RM.foes.push(f)})}
  if(S.shadow&&S.shadow.room===i)RM.objs.push({k:'shadow',x:S.shadow.x,y:S.shadow.y,key:'shadow'});
  // weather of the place
  for(let k=0;k<70;k++)RM.motes.push({x:Math.random(),y:Math.random(),s:Math.random()*1.6+.6,p:Math.random()*9});
  CAM.snap=1}
// the folk of the region and what they are looking for
function questObjects(i,r){const Q=QUEST[r.r];if(!Q)return;const F=FOLK[r.r],st=S.q[r.r];if(Q.room===i)RM.objs.push({k:'folk',x:Q.x,y:Q.y,reg:r.r,key:i+':folk',tm:0});
  Q.things.forEach((q,n)=>{if(q.room!==i)return;const got=st&&st.got.includes(n);if(F.kind==='light')RM.objs.push({k:'brazier',x:q.x,y:q.y,reg:r.r,n,lit:got,key:i+':q'+n,tm:0});else if(st&&st.s===1&&!got)RM.objs.push({k:'qthing',x:q.x,y:q.y,reg:r.r,n,key:i+':q'+n,tm:0})})}
function openLatch(j){const d=RM.r.d[j],x=d[0]==='L'?2:RM.tw-3;for(let y=d[1]-4;y<d[1];y++)if(RM.grid[y])RM.grid[y][x]='.';RM.chunks.clear()}
let KILLED=new Set();
// where the lost grubs sleep: one in every ninth room that has firm ground
const LARVAE={};(()=>{const c=WORLD.rooms.filter(r=>!r.b&&!r.tn&&r.e.some(e=>!FOE[e[0]].fly&&e[0]!=='drop')).sort((a,b)=>hash(a.i,1,1)-hash(b.i,1,1));for(const r of c.slice(0,18)){const e=r.e.find(e=>!FOE[e[0]].fly&&e[0]!=='drop');LARVAE[r.i]=[e[1]*T,e[2]*T]}})();
// ---------- the bee
function spawnAt(x,y){P={...newBody(x,y),hp:P?P.hp:maxHp(),soul:P?P.soul:0,shield:P?P.shield:0,inv:1,atk:0,atkT:0,adir:0,hold:0,soulHold:0,healing:0,regen:0,honey:0,sit:0,dashHit:new Set(),charge:0,ctrl:0};CAM.snap=1}
const abil=()=>({...S.ab,spd:has('c3')?1.14:1,dashLen:has('c9')?1.3:1,dashCd:has('c8')?.45:1});
function hurtPlayer(n,fx){if(P.inv>0||P.dash>0&&S.ab.veil||P.hp<=0||fade>0)return;n=S.diff===2?n*2:n;
  if(has('c11'))for(const f of[...RM.foes,...RM.bosses])if(Math.hypot(f.x-P.x,f.y-P.y)<90)damage(f,needle(),0);
  while(n>0&&P.shield>0){P.shield--;n--}P.hp-=n;P.inv=has('c4')?2:1.3;P.vx=(P.x<fx?-1:1)*260;P.vy=-300;P.wl=.14;P.wd=P.x<fx?-1:1;P.healing=0;P.soulHold=0;P.sit=0;freeze=.09;shake(7);snd('hurt');puff(P.x,P.y-18,'#ff6a5a',10);
  if(P.hp<=0){if(has('c27')&&S.breath){S.breath=0;P.hp=1;P.inv=2.5;toast(L(CHARMS.c27[0]));return}die()}}
function die(){P.hp=0;snd('die');flash=0;fade=1.6;
  if(RUSH){return}
  if(S.pollen>0||!S.shadow){const keep=has('c22')?Math.floor(S.pollen/2):0;S.shadow={room:RM.i,x:P.safeX,y:P.safeY,pollen:S.pollen-keep};S.pollen=keep}save()}
function respawn(){if(RUSH){endRush(false);return}const[i,bx,by]=S.bench;KILLED=new Set();P=null;loadRoom(i);spawnAt(bx*T,by*T-.01);P.hp=maxHp();P.shield=has('c21')?2:0;P.sit=1;S.breath=1;save()}
// ---------- hitting
function puff(x,y,c,n){for(let i=0;i<(n||8);i++){const a=Math.random()*TAU,v=40+Math.random()*170;RM.parts.push({x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v-40,l:.25+Math.random()*.45,t:0,c,s:1.5+Math.random()*2.5})}if(RM.parts.length>260)RM.parts.splice(0,RM.parts.length-260)}
function say(x,y,txt,c){RM.parts.push({x,y,vx:0,vy:-40,l:1,t:0,c:c||'#fff',txt})}
const shake=v=>{shakeV=Math.max(shakeV,v)};
function shot(o){RM.shots.push({g:0,life:3,delay:0,t:0,r:6,c:'#fff',...o})}
function zone(o){RM.zones.push({t:.2,wait:0,vx:0,c:'#fff',age:0,...o})}
const foeCount=()=>RM.foes.length;
function summon(t,x,y){const f=newFoe(t,x,y,RM.reg);f.max=f.hp;f.pay=0;RM.foes.push(f);puff(x,y-10,'#aab2c8',8)}
function coins(x,y,n){if(has('c18'))n=Math.ceil(n*1.3);const big=Math.floor(n/10),small=n-big*10;for(let i=0;i<big+Math.min(small,14);i++){const v=i<big?10:i===big+13?small-13:1;RM.drops.push({x,y:y-8,vx:(Math.random()-.5)*220,vy:-150-Math.random()*200,v,t:0})}}
const boxOf=f=>{const d=f.boss?BOSSD[f.id]:FOE[f.t],k=f.elite?1.35:1;return{x0:f.x-d.w*k,x1:f.x+d.w*k,y0:f.y-d.h*k,y1:f.y}};
const over=(a,b)=>a.x0<b.x1&&a.x1>b.x0&&a.y0<b.y1&&a.y1>b.y0;
function damage(f,n,dirx,up){if(f.hp<=0||f.ghost)return false;f.hp-=n;f.hit=.12;S.hits=(S.hits||0)+1;
  if(dirx&&!f.boss)f.kx=dirx*(has('c19')?340:200)*(f.elite?.4:1);if(up&&!f.boss)f.vy=-160;
  if(f.hp<=0)kill(f);return true}
function kill(f){const c=f.boss?BCOL[f.id]:'#c8d0e8';puff(f.x,f.y-14,c,f.boss?60:14);puff(f.x,f.y-14,'#15131c',f.boss?30:8);snd(f.boss?'roar':'hit');
  if(f.boss){RM.bosses.splice(RM.bosses.indexOf(f),1);if(!RM.bosses.length)bossDown(f)}
  else{S.kills[f.t]=(S.kills[f.t]||0)+1;if(f.elite)S.elites++;if(f.idx!==undefined)KILLED.add(RM.i+':'+f.idx);RM.foes.splice(RM.foes.indexOf(f),1);if(f.pay)coins(f.x,f.y,f.pay);
    if(f.t==='tar'&&!f.small)for(const s of[-1,1]){summon('mite',f.x+s*10,f.y-4)}if(f.t==='puffer')for(let i=0;i<6;i++){const a=i*TAU/6;shot({x:f.x,y:f.y-14,vx:Math.cos(a)*90,vy:Math.sin(a)*90,r:5,c:'#8ef0c0',life:1.4,delay:.25})}}}
function bossDown(f){const id=RM.r.b&&f.id!=='forget'?RM.r.b:f.id;RM.fight=0;RM.chunks.clear();RM.zones=[];RM.shots=[];freeze=.5;flash=1;shake(16);snd('win');
  if(RUSH){endRush(true);return}
  const first=!S.boss[id];S.boss[id]=1;P.soul=maxSoul();if(first)coins(f.x,f.y-20,BOSSD[f.id].pay);banner={a:L(BOSSD[f.id].n),b:t('is at rest','dinleniyor'),t:2};
  if(first&&id!=='forget'){const at=RM.i;later(2.2,()=>{if(RM.i===at&&P.hp>0)memory(id,id==='queen'?chooseEnd:null)})}
  if(id==='queen'){S.boss.queen=1;if(!RM.objs.some(o=>o.k==='throne'))RM.objs.push({k:'throne',x:(RM.r.ar[0]+15)*T,y:(RM.th-3)*T,key:RM.i+':thr'});if(!first)later(2.4,chooseEnd)}
  if(id==='forget'){later(2.6,()=>ending(2))}
  save()}
function startFight(id){const r=RM.r;RM.fight=1;RM.chunks.clear();const A={x0:r.ar[0]*T,x1:r.ar[1]*T,fl:(RM.th-3)*T,top:2*T};
  const mk=(bid,off)=>{const b=newBoss(bid,A);b.x=clamp((A.x0+A.x1)/2+(P.x<(A.x0+A.x1)/2?1:-1)*(150+off),A.x0+60,A.x1-60);if(S.diff===2)b.hp=b.max=Math.round(b.hp*1.4);if(S.diff===0)b.hp=b.max=Math.round(b.hp*.75);return b};
  if(id==='drones')RM.bosses=[0,1,2].map(i=>{const b=mk(id,i*60-60);b.hp=b.max=Math.round(b.max/3);b.tm=1+i*.9;return b});else RM.bosses=[mk(id,0)];
  RM.fightMax=RM.bosses.reduce((n,b)=>n+b.max,0);banner={a:L(BOSSD[id].n),b:L([BOSSTALE[id][0],BOSSTALE[id][1]]),t:3.6};snd('roar');shake(8)}
function hitbox(){const reach=has('c1')?64:50;if(P.adir===1)return{x0:P.x-24,x1:P.x+24,y0:P.y-36-reach,y1:P.y-26};if(P.adir===-1)return{x0:P.x-24,x1:P.x+24,y0:P.y-8,y1:P.y+reach};return P.face>0?{x0:P.x-4,x1:P.x+reach+6,y0:P.y-40,y1:P.y-2}:{x0:P.x-reach-6,x1:P.x+4,y0:P.y-40,y1:P.y-2}}
function gain(){P.soul=Math.min(maxSoul(),P.soul+(has('c5')?16:11))}
function swing(){P.atkT=has('c6')?.27:.38;P.atk=.14;P.adir=IN.u?1:IN.d&&!P.gr?-1:0;P.swung=new Set();P.sit=0;snd('swing');
  if(has('c26')&&P.hp>=maxHp()&&P.adir===0)shot({x:P.x+P.face*30,y:P.y-20,vx:P.face*520,vy:0,r:12,c:'#e8f0ff',life:.34,mine:1,dmg:needle()*.6,pierce:new Set(),blade:P.face})}
function strike(){const b=hitbox();let bounce=0,push=0;
  for(const f of[...RM.foes,...RM.bosses]){if(P.swung.has(f)||f.ghost||!over(b,boxOf(f)))continue;P.swung.add(f);
    if(!f.boss&&FOE[f.t].arm&&P.adir===0&&Math.sign(P.x-f.x)===f.face&&!has('c30')){snd('clink');puff(f.x+f.face*14,f.y-10,'#fff',5);push=1;continue}
    if(damage(f,needle(),P.adir?0:P.face,P.adir===1)){gain();snd('hit');puff(f.x,f.y-(f.boss?30:12),'#fff',6);freeze=Math.max(freeze,.045);bounce=1;push=1}}
  // the world answers to the needle
  const x0=Math.floor(b.x0/T),x1=Math.floor(b.x1/T),y0=Math.floor(b.y0/T),y1=Math.floor(b.y1/T);
  for(let ty=y0;ty<=y1;ty++)for(let tx=x0;tx<=x1;tx++){const c=RM.grid[ty]&&RM.grid[ty][tx];if(c==='b'){breakTile(tx,ty);shake(3)}else if(c==='^'&&P.adir===-1)bounce=1}
  for(const o of RM.objs){if(P.swung.has(o))continue;const ob={x0:o.x-16,x1:o.x+16,y0:o.y-(o.k==='vine'?48:34),y1:o.y};if(!over(b,ob))continue;
    if(o.k==='jar'){P.swung.add(o);o.dead=1;coins(o.x,o.y,1+((o.v+RM.i)%3));puff(o.x,o.y-10,'#c8a870',9);snd('clink')}
    else if(o.k==='clot'){P.swung.add(o);o.hits=(o.hits||0)+1;coins(o.x,o.y,4+(o.arg|0)*2);snd('hit');if(o.hits>=3){o.dead=1;S.got[o.key]=1}}
    else if(o.k==='vine'){P.swung.add(o);o.dead=1;puff(o.x,o.y-26,'#d08aa8',9)}
    else if(o.k==='lever'&&!o.done){P.swung.add(o);pull(o)}
    else if(o.k==='brazier'&&!o.lit){P.swung.add(o);o.lit=1;const q=S.q[o.reg]||(S.q[o.reg]={s:0,base:0,got:[]});if(!q.got.includes(o.n))q.got.push(o.n);snd('heal');puff(o.x,o.y-20,'#ffb050',26);say(o.x,o.y-50,q.got.length+'/'+FOLK[o.reg].need,'#ffd080');save()}
    else if(o.k==='shadow'){P.swung.add(o);o.dead=1;S.pollen+=S.shadow.pollen;say(o.x,o.y-50,'+'+S.shadow.pollen,'#ffe090');S.shadow=null;P.soul=maxSoul();snd('item');puff(o.x,o.y-24,'#c0c8f0',24);save()}}
  // shots can be swatted
  for(const s of RM.shots)if(!s.mine&&!s.delay&&s.x>b.x0&&s.x<b.x1&&s.y>b.y0&&s.y<b.y1){s.life=0;puff(s.x,s.y,s.c,4);bounce=1}
  if(P.adir===-1&&bounce&&!P.pogoed){P.pogoed=1;P.vy=has('c20')?-640:-520;P.dj=1;P.ad=1;P.cd=0;P.cut=0}
  else if(P.adir===0&&push&&!has('c7')&&!P.pushed){P.pushed=1;P.wl=.07;P.wd=-P.face}}
function breakTile(tx,ty){RM.grid[ty][tx]='.';S.open[RM.i+':'+tx+','+ty]=1;RM.chunks.clear();puff(tx*T+16,ty*T+16,'#8a92a8',8);snd('hit')}
function pull(o){o.done=1;const d=RM.r.d[o.arg];S.open['L'+RM.i+'_'+o.arg]=1;S.open['L'+d[2]+'_'+d[3]]=1;openLatch(o.arg);snd('slam');shake(5);save()}
function spin(){P.swung=new Set();P.atkT=.5;P.atk=.14;P.adir=0;snd('spell');for(const f of[...RM.foes,...RM.bosses])if(Math.hypot(f.x-P.x,(f.y-18)-(P.y-18))<96+(f.boss?30:0)){damage(f,needle()*2.5,Math.sign(f.x-P.x));gain()}for(let i=0;i<28;i++){const a=i*TAU/28;RM.parts.push({x:P.x+Math.cos(a)*30,y:P.y-18+Math.sin(a)*30,vx:Math.cos(a)*260,vy:Math.sin(a)*260,l:.22,t:0,c:'#f4f6ff',s:3})}shake(5)}
function cast(){const cost=has('c16')?24:33;if(P.soul<cost)return;P.soul-=cost;const mul=(has('c15')?1.5:1),d=(12+S.needle*3)*mul;snd('spell');P.sit=0;
  if(IN.u&&S.spell2){for(const f of[...RM.foes,...RM.bosses])if(Math.abs(f.x-P.x)<80&&f.y<P.y+10&&f.y>P.y-220)damage(f,d*2,0);for(let i=0;i<46;i++)RM.parts.push({x:P.x+(Math.random()-.5)*60,y:P.y-30,vx:(Math.random()-.5)*160,vy:-300-Math.random()*420,l:.45,t:0,c:'#e0d0ff',s:3});shake(9);P.vy=0}
  else if(IN.d&&!P.gr&&S.spell1){P.vy=900;P.burst=d*2;P.inv=Math.max(P.inv,.6)}
  else{shot({x:P.x+P.face*24,y:P.y-20,vx:P.face*520,vy:0,r:16,c:'#ffe6a0',life:.9,mine:1,dmg:d,pierce:new Set(),wave:P.face});P.wl=.08;P.wd=-P.face}}
// ---------- one frame of the world
const LATER=[];const later=(s,f)=>LATER.push({s,f});
function update(dt){time+=dt;S.time+=dt;for(let i=LATER.length;i--;){if((LATER[i].s-=dt)<0){const f=LATER.splice(i,1)[0].f;f();if(PAUSE)return}}
  if(fade>0){fade-=dt;if(fade<=.7&&P.hp<=0)respawn();return}
  if(freeze>0){freeze-=dt;return}
  const A=abil();P.inv-=dt;P.atk-=dt;P.atkT-=dt;if(banner&&(banner.t-=dt)<0)banner=null;
  // what the thumbs ask
  const jp=IN.take('j'),ap=IN.take('a'),dp0=IN.take('k'),sp0=IN.take('s');let dp=dp0,slam=0;
  if(dp&&IN.d&&A.auger){slam=1;dp=0}
  const busy=IN.l||IN.r||IN.j||IN.a||IN.k;if(P.sit){if(busy||jp)P.sit=0;else{CAM.update(dt);tickWorld(dt);return}}
  if(ap)P.hold=0;if(IN.a){P.hold+=dt}else{if(P.hold>.8&&S.arts.spin)spin();P.hold=0}
  if(ap&&P.atkT<=0){if(S.arts.lunge&&P.dash>0){P.lunge=1;swing();P.atk=.2}else swing()}
  // soul: tap casts, hold heals
  if(sp0){P.soulHold=0.0001;P.healed=0}
  if(P.soulHold){if(IN.s){P.soulHold+=dt;const need=has('c14')?.62:.95;if(P.soulHold>.26&&P.gr&&P.soul>=33&&P.hp<maxHp()){P.healing+=dt;if(Math.random()<dt*22)puff(P.x+(Math.random()-.5)*26,P.y-Math.random()*34,'#ffe6a0',1);
          if(P.healing>need){P.healing=0;P.soul-=33;P.hp=Math.min(maxHp(),P.hp+(has('c29')?2:1));P.healed=1;snd('heal');puff(P.x,P.y-20,'#fff2c0',16)}}else P.healing=0}
      else{if(P.soulHold<=.26&&!P.healed)cast();P.soulHold=0;P.healing=0}}
  if(has('c13')){P.regen+=dt;if(P.regen>.5){P.regen=0;if(P.soul<33)P.soul+=2}}
  if(has('c28')){P.honey+=dt;if(P.honey>22){P.honey=0;if(P.hp<maxHp()){P.hp++;say(P.x,P.y-50,'+1','#ffd060')}}}
  // the body
  const healing=P.healing>0,input={mx:healing?0:IN.r-IN.l,down:IN.d,jp:healing?0:jp,jh:IN.j,dp:healing?0:dp,sp:healing?0:slam};
  P.acc=(P.acc||0)+dt;let ev=0,first=1;
  while(P.acc>=DT){P.acc-=DT;step(P,first?input:{...input,jp:0,dp:0,sp:0},PW,A,DT);first=0;ev|=P.ev;if(P.ev&128)break}
  if(P.wall&&A.claw&&P.sl)P.face=-P.wall;
  if(ev&1)snd('jump');if(ev&2){snd('dj');puff(P.x,P.y-4,'#cfe0ff',9)}if(ev&4){snd('land');puff(P.x,P.y-2,'#8a92a8',5)}if(ev&8){snd('dash');P.dashHit=new Set()}if(ev&64){snd('jump');puff(P.x-P.wd*-9,P.y-16,'#aab2c8',6)}if(ev&32)snd('dj');if(ev&256)snd('dash');
  if(ev&16){snd('slam');shake(10);puff(P.x,P.y-2,'#aab2c8',20);for(const f of[...RM.foes,...RM.bosses])if(Math.abs(f.x-P.x)<70&&Math.abs(f.y-P.y)<50)damage(f,needle()*1.5,Math.sign(f.x-P.x));
    const ty=Math.floor((P.y+4)/T);for(let tx=Math.floor((P.x-30)/T);tx<=Math.floor((P.x+30)/T);tx++){for(let j=ty;j<ty+3;j++)if(RM.grid[j]&&RM.grid[j][tx]==='s')breakTile(tx,j)}}
  if(P.burst&&P.gr){for(const f of[...RM.foes,...RM.bosses])if(Math.abs(f.x-P.x)<120&&Math.abs(f.y-P.y)<80)damage(f,P.burst,Math.sign(f.x-P.x));P.burst=0;shake(12);snd('slam');puff(P.x,P.y-6,'#e0d0ff',40)}
  if(P.atk>0){if(P.atk<.13&&!P.atkSeen){P.pogoed=P.pushed=0;P.atkSeen=1}strike()}else P.atkSeen=0;
  if(P.dash>0&&has('c10'))for(const f of[...RM.foes,...RM.bosses])if(!P.dashHit.has(f)&&over({x0:P.x-16,x1:P.x+16,y0:P.y-36,y1:P.y},boxOf(f))){P.dashHit.add(f);damage(f,needle(),P.face)}
  if(P.lunge){if(P.dash<=0)P.lunge=0;else{P.adir=0;P.atk=.1;strike()}}
  // spikes, safe ground, crumbling pages
  if(ev&128&&fade<=0){const hp=P.hp;P.inv=0;const sx=P.safeX,sy=P.safeY;hurtPlayer(1,P.x);if(P.hp>0&&hp!==P.hp){Object.assign(P,{x:sx,y:sy,vx:0,vy:0,dash:0,slam:0,wl:0,inv:1.2});fade=.45;CAM.snap=1}else if(P.hp>0){P.x=sx;P.y=sy;P.vx=P.vy=0}}
  if(P.gr){const c=P.landC,tx=Math.floor(P.x/T),ty=Math.floor((P.y+3)/T);if((c==='#'||c==='i'||c==='-')&&floorAt(P.x-22,P.y+4)&&floorAt(P.x+22,P.y+4)&&charAt(tx-1,ty-1)!=='^'&&charAt(tx+1,ty-1)!=='^'){P.safeX=P.x;P.safeY=P.y}
    for(const ox of[-8,8]){const cx=Math.floor((P.x+ox)/T),k=cx+','+ty;if(RM.grid[ty]&&RM.grid[ty][cx]==='c'&&!RM.crumb[k])RM.crumb[k]={x:cx,y:ty,t:0}}}
  // through a door
  const out=P.x<-6?'L':P.x>RM.w+6?'R':P.y-18<-4?'U':P.y-18>RM.h+8?'D':'';
  if(out){travel(out);return}
  if(!RM.fight&&RM.r.b&&!S.boss[RM.r.b]&&!RUSH){const a=RM.r.ar;if(P.x>(a[0]+3)*T&&P.x<(a[1]-3)*T)startFight(RM.r.b)}
  tickWorld(dt);CAM.update(dt)}
function travel(out){const r=RM.r,tx=Math.floor(P.x/T),ty=Math.floor((P.y-4)/T);
  const di=r.d.findIndex(d=>d[0]===out&&(out==='L'||out==='R'?ty>=d[1]-6&&ty<=d[1]+1:tx>=d[1]-2&&tx<=d[1]+5));
  if(di<0){P.x=clamp(P.x,10,RM.w-10);P.y=clamp(P.y,40,RM.h-2);P.vx=P.vy=0;return}
  const d=r.d[di],n=WORLD.rooms[d[2]],nd=n.d[d[3]],W=n.w*CW,H=n.h*CH;const keep={vx:P.vx,vy:P.vy,face:P.face,dash:P.dash,dj:P.dj,ad:P.ad};
  const at=nd[0]==='L'?[1.4*T,nd[1]*T-.01]:nd[0]==='R'?[(W-1.4)*T,nd[1]*T-.01]:nd[0]==='U'?[(nd[1]+2)*T,1.6*T]:[(nd[1]-2)*T,(H-3)*T-.01];
  loadRoom(d[2]);spawnAt(at[0],at[1]);if(out==='L'||out==='R'){P.face=keep.face;P.gr=1;P.vx=keep.vx}P.inv=.6;fade=.28;
  if(RM.reg!==r.r){banner={a:L(RG[RM.reg].n),b:'',t:2.4};if(RM.reg==='queen')later(.6,()=>act(3))}save()}
function act(n){if(S.acts[n])return;S.acts[n]=1;const[en,tr]=ACTS[n];banner={a:L([en.split(': ')[1],tr.split(': ')[1]]),b:L([en.split(': ')[0],tr.split(': ')[0]]),t:3.8};snd('bench')}
function tickWorld(dt){
  const slow=f=>has('c23')&&Math.hypot(f.x-P.x,f.y-P.y)<130?.6:1,aggro=has('c24')?.6:1;
  for(const f of RM.foes.slice()){thinkFoe(f,dt,P,aggro,slow(f));if(f.dead||f.y>RM.h+80||f.x<-60||f.x>RM.w+60){RM.foes.splice(RM.foes.indexOf(f),1);continue}
    if(!f.ghost&&over({x0:P.x-7,x1:P.x+7,y0:P.y-32,y1:P.y-2},boxOf(f))&&!(P.dash>0&&has('c10')))hurtPlayer(f.elite?2:1,f.x)}
  for(const b of RM.bosses){thinkBoss(b,dt*slow(b),P);const bx=boxOf(b);if(!b.ghost&&over({x0:P.x-7,x1:P.x+7,y0:P.y-30,y1:P.y-2},{x0:bx.x0+8,x1:bx.x1-8,y0:bx.y0+8,y1:bx.y1})&&b.st!=='daze')hurtPlayer(1,b.x)}
  if(has('c25')){P.orb=(P.orb||0)+dt*2.6;for(const s of[0,Math.PI]){const x=P.x+Math.cos(P.orb+s)*52,y=P.y-20+Math.sin(P.orb+s)*26;for(const f of[...RM.foes,...RM.bosses]){f.stung=(f.stung||0);const bx=boxOf(f);if(x>bx.x0&&x<bx.x1&&y>bx.y0&&y<bx.y1&&time-f.stung>.6){f.stung=time;damage(f,3+S.needle,0);puff(x,y,'#ffd060',4)}}}}
  for(const s of RM.shots){if(s.delay>0){s.delay-=dt;continue}s.t+=dt;s.life-=dt;s.vy+=(s.g||0)*dt;
    if(s.home){const dx=P.x-s.x,dy=P.y-18-s.y,k=Math.hypot(dx,dy)||1;s.vx+=(dx/k*s.home-s.vx)*Math.min(1,dt*1.4);s.vy+=(dy/k*s.home-s.vy)*Math.min(1,dt*1.4)}
    s.x+=s.vx*dt;s.y+=s.vy*dt;
    if(s.mine){for(const f of[...RM.foes,...RM.bosses]){const bx=boxOf(f);if(!s.pierce.has(f)&&s.x+s.r>bx.x0&&s.x-s.r<bx.x1&&s.y+s.r>bx.y0&&s.y-s.r<bx.y1){s.pierce.add(f);damage(f,s.dmg,Math.sign(s.vx));puff(s.x,s.y,s.c,8)}}}
    else if(Math.hypot(s.x-P.x,s.y-(P.y-18))<s.r+9){if(s.web){P.vx*=.2;P.cd=.8}hurtPlayer(1,s.x);s.life=0}
    if(!s.blade&&!s.mine&&!s.home&&s.t>.05&&solidAt(s.x,s.y)){s.life=0;puff(s.x,s.y,s.c,4);if(s.pool&&RM.zones.length<14)zone({x:s.x,y:s.y-8,w:34,h:16,t:1.6,c:s.c})}
    if(s.mine&&!s.blade&&solidAt(s.x,s.y))s.life=0}
  RM.shots=RM.shots.filter(s=>s.life>0&&s.x>-80&&s.x<RM.w+80&&s.y<RM.h+80&&s.y>-200);
  for(const z of RM.zones){if(z.wait>0){z.wait-=dt;continue}z.age+=dt;z.t-=dt;if(z.follow){z.x=z.follow.x+z.ox;z.y=z.follow.y+z.oy;if(z.follow.hp<=0)z.t=0}z.x+=z.vx*dt;if(z.wave&&solidAt(z.x+Math.sign(z.vx)*z.w/2,z.y))z.t=0;
    if(Math.abs(z.x-P.x)<z.w/2+6&&P.y>z.y-z.h/2&&P.y-32<z.y+z.h/2)hurtPlayer(1,z.x-z.vx*.1)}
  RM.zones=RM.zones.filter(z=>z.t>0);
  for(const k in RM.crumb){const c=RM.crumb[k];c.t+=dt;if(c.t>.38&&!c.gone){c.gone=1;RM.grid[c.y][c.x]='.';puff(c.x*T+16,c.y*T+8,'#cfc49a',6);snd('puff')}if(c.t>3.4&&!(Math.abs(P.x-c.x*T-16)<30&&Math.abs(P.y-c.y*T-16)<50)){RM.grid[c.y][c.x]='c';delete RM.crumb[k]}}
  // pollen on the floor
  const mag=has('c2')?220:52;for(const d of RM.drops){d.t+=dt;const dx=P.x-d.x,dy=P.y-16-d.y,k=Math.hypot(dx,dy);if(d.t>.35&&k<mag){d.x+=dx/k*520*dt;d.y+=dy/k*520*dt}else{d.vy=Math.min(500,d.vy+1100*dt);const nx=d.x+d.vx*dt,ny=d.y+d.vy*dt;if(solidAt(nx,d.y))d.vx*=-.5;else d.x=nx;if(floorAt(d.x,ny+4)&&d.vy>0){d.vy*=-.35;d.vx*=.8;if(Math.abs(d.vy)<40)d.vy=0}else d.y=ny}
    if(d.t>.25&&k<20){d.got=1;S.pollen+=d.v;snd('pick')}}
  RM.drops=RM.drops.filter(d=>!d.got&&d.y<RM.h+100);if(RM.drops.length>90)RM.drops.splice(0,RM.drops.length-90);
  // still things
  for(const o of RM.objs){o.tm+=dt;const near=Math.abs(o.x-P.x)<26&&Math.abs(o.y-P.y)<44;
    if(o.k==='drip'&&o.tm>2.4){o.tm=0;shot({x:o.x,y:o.y+16,vx:0,vy:20,g:700,r:6,c:'#ff9a38',life:2})}
    if(o.k==='vine'&&Math.abs(o.x-P.x)<13&&P.y>o.y-46&&P.y-30<o.y)hurtPlayer(1,o.x);
    if(near&&o.k==='item'){o.dead=1;S.got[o.key]=1;take(o.arg)}
    if(near&&o.k==='gift'){o.dead=1;S.got[o.key]=1;S.ab[o.arg]=1;snd('item');flash=.8;const g_=o.arg;later(.05,()=>card(g_));if(g_==='dash')later(.3,()=>act(1));if(g_==='wing')later(.3,()=>act(2))}
    if(near&&o.k==='qthing'){o.dead=1;const q=S.q[o.reg];q.got.push(o.n);snd('item');toast(L(QITEM[FOLK[o.reg].item])+'  '+q.got.length+'/'+FOLK[o.reg].need);save()}
    if(near&&o.k==='larva'){o.dead=1;S.got[o.key]=1;S.larvae++;snd('item');toast(t('A lost grub! ','Kayıp bir yavru! ')+S.larvae+'/18');save()}}
  RM.objs=RM.objs.filter(o=>!o.dead);
  for(const p of RM.parts){p.t+=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;if(!p.txt)p.vy+=360*dt}RM.parts=RM.parts.filter(p=>p.t<p.l)}
function take(a){snd('item');puff(P.x,P.y-24,'#fff2c0',20);
  if(a==='name'){const i=Object.keys(RG).indexOf(RM.reg);S.names.push(i);banner={a:L(NAMES[i]),b:t('A lost name','Unutulmuş bir ad')+' · '+S.names.length+'/9',t:3.6}}
  else{if(a==='heart'){S.pieces++;if(S.pieces%2===0){P.hp=maxHp()}}else if(a==='soul'){S.vessel++;P.soul=maxSoul()}else if(a==='notch')S.notch++;else if(a==='wire')S.wire++;else if(a==='spell1')S.spell1=1;else if(a==='spell2')S.spell2=1;else S.charms.push(a);
    banner=a[0]==='c'&&CHARMS[a]?{a:L(CHARMS[a][0]),b:L(CHARMS[a][2]),t:3.6}:{a:L(ITEMS[a]),b:a==='heart'?(S.pieces%2)+'/2':a==='spell1'?t('In the air: hold down and tap soul','Havada: aşağı tut, öz düğmesine dokun'):a==='spell2'?t('Hold up and tap soul','Yukarı tut, öz düğmesine dokun'):'',t:3}}
  save()}
// ---------- the near thing one can talk to
const TALK={bench:1,elder:1,shop:1,smith:1,mapper:1,station:1,stone:1,throne:1,folk:1};
function nearTalk(){if(!RM||!P||!P.gr||RM.fight)return null;return RM.objs.find(o=>TALK[o.k]&&Math.abs(o.x-P.x)<40&&Math.abs(o.y-P.y)<20)||null}
// ---------- the camera
const CAM={x:0,y:0,snap:1,look:0,update(dt){const vw=VW/Z,vh=VH/Z,port=VH>VW*1.1;this.look+=((P.face*(port?40:80))-this.look)*Math.min(1,dt*2.5);
  let tx=P.x+this.look-vw/2,ty=P.y-vh*(port?.46:.6)+(P.gr&&IN.d?90:0)-(P.gr&&IN.u?90:0);
  tx=RM.w<=vw?(RM.w-vw)/2:clamp(tx,0,RM.w-vw);
  if(RM.h<=vh)ty=port?clamp(ty,RM.h-vh*.72,-vh*.04):(RM.h-vh)/2;else ty=clamp(ty,port?-vh*.12:0,RM.h-vh+(port?vh*.24:24));
  if(this.snap){this.x=tx;this.y=ty;this.snap=0}else{this.x+=(tx-this.x)*Math.min(1,dt*9);this.y+=(ty-this.y)*Math.min(1,dt*(P.vy>400?14:7))}}};
// ---------- the picture
let BACK={},VIG=null;
function resize(){DPR=Math.min(2,window.devicePixelRatio||1);VW=innerWidth;VH=innerHeight;cv.width=VW*DPR|0;cv.height=VH*DPR|0;Z=clamp(Math.min(VW/((VH>VW?11.4:12.5)*T),VH/(10.5*T)),.72,2.4);BACK={};VIG=null;if(RM){RM.chunks.clear();CAM.snap=1;CAM.update(.016)}
  const s=getComputedStyle($('safe'));SAFE={t:parseFloat(s.paddingTop)||0,r:parseFloat(s.paddingRight)||0,b:parseFloat(s.paddingBottom)||0,l:parseFloat(s.paddingLeft)||0}}

const CH_T=8;
function chunk(cx,cy){const k=cx+'_'+cy;let c=RM.chunks.get(k);if(c)return c;const res=Math.min(2,Z*DPR),px=CH_T*T;c=document.createElement('canvas');c.width=c.height=Math.ceil(px*res);const q=c.getContext('2d');q.scale(res,res);q.translate(-cx*px,-cy*px);const R=RG[RM.reg];
  const solid=(x,y)=>{const ch=charAt(x,y);return ch==='#'||ch==='i'||ch==='h'||ch==='t'};
  for(let ty=cy*CH_T-1;ty<=(cy+1)*CH_T;ty++)for(let tx=cx*CH_T-1;tx<=(cx+1)*CH_T;tx++){const ch=charAt(tx,ty),x=tx*T,y=ty*T,n=hash(tx,ty,RM.i);
    if(!solid(tx,ty))continue;const up=!solid(tx,ty-1),dn=!solid(tx,ty+1),lf=!solid(tx-1,ty),rt=!solid(tx+1,ty);
    q.fillStyle=R.c[4];q.beginPath();const r1=up&&lf?10:0,r2=up&&rt?10:0,r3=dn&&rt?10:0,r4=dn&&lf?10:0;q.roundRect?q.roundRect(x-.5,y-.5,T+1,T+1,[r1,r2,r3,r4]):q.rect(x-.5,y-.5,T+1,T+1);q.fill();q.globalAlpha=.09;q.fillStyle=pat(q,'paper');q.fillRect(x,y,T+.5,T+.5);q.globalAlpha=1;
    // grain of the place
    if(n<.45){q.strokeStyle=R.c[3];q.lineWidth=1.4;q.globalAlpha=.8;if(R.deco==='hex'){hexa(q,x+16,y+16,11+n*8,null,R.c[3])}else if(R.deco==='pages'){for(let i=0;i<3;i++)line(q,[x+3,y+8+i*8,x+28-n*12,y+8+i*8],R.c[3],1.4)}else{curve(q,x+4+n*20,y+6,x+16,y+20*n+8,x+26,y+24-n*10,R.c[3],1.6);ell(q,x+8+n*30,y+22,2.4,1.8,R.c[3])}q.globalAlpha=1}
    const E=R.c[5];
    // carved strokes where the rock meets the air
    if(up||lf||rt){q.strokeStyle=R.c[1];q.globalAlpha=.55;q.lineWidth=1.3;q.beginPath();if(up)for(let i=0;i<4;i++){const gx=x+6+i*7+n*3,l=4+hash(tx*7+i,ty,11)*9;q.moveTo(gx,y+7);q.lineTo(gx-l*.45,y+7+l)}if(lf)for(let i=0;i<3;i++){q.moveTo(x+4,y+9+i*8);q.lineTo(x+9+n*4,y+6+i*8)}if(rt)for(let i=0;i<3;i++){q.moveTo(x+T-4,y+9+i*8);q.lineTo(x+T-9-n*4,y+12+i*8)}q.stroke();q.globalAlpha=1}
    if(up){q.fillStyle=E;q.globalAlpha=.9;q.beginPath();q.moveTo(x+(lf?6:0),y);q.lineTo(x+T-(rt?6:0),y);q.lineTo(x+T-(rt?6:0),y+2);q.quadraticCurveTo(x+16,y+4+n*5,x+(lf?6:0),y+2);q.fill();q.globalAlpha=1;
      for(let i=0;i<3;i++){const gx=x+4+i*10+n*6,hh=3+hash(tx*3+i,ty,4)*9;if(hash(tx*5+i,ty,8)<.55){if(R.deco==='ice'){poly(q,[gx-3,y,gx,y-hh*.6,gx+3,y],'#e8f4ffaa')}else if(R.deco==='caps'){line(q,[gx,y,gx,y-hh*.7],E,1);ell(q,gx,y-hh*.7,2.6,1.6,R.c[6]+'aa')}else if(R.deco==='pages'){line(q,[gx-4,y-1,gx+5,y-2-n*3],E,1.4)}else curve(q,gx,y+1,gx+(n-.5)*8,y-hh*.6,gx+(i-1)*4,y-hh,E,1.1)}}}
    if(dn){line(q,[x+(lf?8:0),y+T,x+T-(rt?8:0),y+T],R.c[3],2);if(n<.3){const l=8+hash(tx,ty,9)*22;if(R.deco==='ice')poly(q,[x+10,y+T,x+14,y+T+l,x+18,y+T],'#d8ecff88');else if(R.deco==='drips'){line(q,[x+16,y+T,x+16,y+T+l*.6],'#ff9a3877',2.4);ell(q,x+16,y+T+l*.6,2.6,3.4,'#ff9a3899')}else curve(q,x+14,y+T,x+4+n*40,y+T+l*.7,x+16,y+T+l,R.c[3],1.8)}}
    if(lf)line(q,[x,y+(up?8:0),x,y+T-(dn?8:0)],E+'88',1.6);if(rt)line(q,[x+T,y+(up?8:0),x+T,y+T-(dn?8:0)],E+'88',1.6);
    if(ch==='i'){q.fillStyle='#bfe8ff44';q.fillRect(x,y,T,8);line(q,[x+4,y+3,x+18,y+3],'#fff',1.4)}
    if(ch==='h'){q.fillStyle='#ffd87030';q.fillRect(x+4,y,T-8,T);line(q,[x+10,y,x+10,y+T],'#ffe09088',2);line(q,[x+21,y+4,x+21,y+T-6],'#ffe09055',1.4)}
    if(ch==='t'){q.fillStyle='#ff9a3850';q.fillRect(x,y,T,7);ell(q,x+8+n*16,y+7,4,5,'#ff9a3866')}}
  const px0=cx*px,py0=cy*px;for(let ty=cy*CH_T-2;ty<(cy+1)*CH_T+2;ty++)for(let tx=cx*CH_T-2;tx<(cx+1)*CH_T+2;tx++)if(solid(tx,ty)&&hash(tx,ty,RM.i)>.955&&[[1,0],[-1,0],[0,1],[0,-1],[0,2],[0,-2],[1,1],[-1,-1]].every(([a,b])=>solid(tx+a,ty+b)))fossil(q,tx*T+16,ty*T+16,RM.reg,0,R.c);
  RM.chunks.set(k,c);if(RM.chunks.size>70)RM.chunks.delete(RM.chunks.keys().next().value);return c}
function drawTiles(x0,y0,x1,y1){const R=RG[RM.reg];for(let ty=y0;ty<=y1;ty++)for(let tx=x0;tx<=x1;tx++){const c=charAt(tx,ty);if(c==='.'||c==='#'||c==='i'||c==='h'||c==='t')continue;const x=tx*T,y=ty*T,n=hash(tx,ty,RM.i);
  switch(c){
  case'-':poly(g,[x-1,y,x+T+1,y,x+T-3,y+7,x+3,y+7],R.c[3],R.c[5],1.3);break;
  case'^':for(let i=0;i<3;i++){const px=x+5+i*11,h=13+hash(tx*3+i,ty,2)*8;poly(g,[px-5,y+T,px+(n-.5)*4,y+T-h,px+5,y+T],R.c[4],R.c[6],1.2)}break;
  case's':g.fillStyle=R.c[3];g.fillRect(x,y,T,T);line(g,[x,y+10,x+T,y+8],R.c[5]+'aa',1);line(g,[x,y+22,x+T,y+24],R.c[5]+'aa',1);ell(g,x+8+n*16,y+16,3,3,R.c[5]+'88');break;
  case'v':{const a=.35+.2*Math.sin(time*2+ty+tx);g.fillStyle='rgba(160,140,255,'+a*.5+')';g.fillRect(x,y,T,T);for(let i=0;i<3;i++)curve(g,x+6+i*10,y,x+6+i*10+Math.sin(time*3+i+ty)*8,y+16,x+6+i*10,y+T,'rgba(80,50,160,'+a+')',2);break}
  case'm':g.fillStyle=R.c[4];g.fillRect(x,y+12,T,T-12);ell(g,x+16,y+10,19,9+Math.sin(time*4+tx)*1.5,'#3a6a58','#b0ffd8',1.6);ell(g,x+10,y+8,3,2,'#b0ffd8');ell(g,x+22,y+11,2,1.5,'#b0ffd8');break;
  case'c':{const k=RM.crumb[tx+','+ty],j=k?Math.sin(k.t*60)*2:0;poly(g,[x+j,y+1,x+T-1+j,y,x+T-3+j,y+10,x+2+j,y+11],'#cfc49a','#4a4430',1);line(g,[x+6+j,y+4,x+24+j,y+4],'#4a4430',.9);line(g,[x+6+j,y+7,x+18+j,y+7],'#4a4430',.9);break}
  case'w':{g.fillStyle='rgba(60,150,210,.34)';g.fillRect(x,y,T,T+1);if(charAt(tx,ty-1)!=='w'){const a=Math.sin(time*2.4+tx*.9)*2;line(g,[x,y+3+a,x+16,y+3-a,x+T,y+3+a],'#1d6a98',1.8)}break}
  case'b':g.fillStyle=R.c[4];g.fillRect(x,y,T,T);g.strokeStyle=R.c[5];g.lineWidth=1.4;g.strokeRect(x+1,y+1,T-2,T-2);line(g,[x+6,y+2,x+16,y+14,x+10,y+22,x+18,y+31],'#eef2fb',1.3);line(g,[x+16,y+14,x+29,y+19],'#eef2fb',1.1);break;
  case'G':g.fillStyle=R.c[4];g.fillRect(x+4,y,T-8,T);for(let i=0;i<3;i++)line(g,[x+8+i*8,y,x+8+i*8+(n-.5)*4,y+T],R.c[6],2.4);break;
  case'L':g.fillStyle=R.c[4];g.fillRect(x+6,y,T-12,T);line(g,[x+11,y,x+11,y+T],'#e8c880',2);line(g,[x+21,y,x+21,y+T],'#e8c880',2);if(n<.5)line(g,[x+6,y+16,x+26,y+16],'#e8c880',2);break}}}
function drawBack(){const R=RG[RM.reg];let q=g.createLinearGradient(0,0,0,VH);q.addColorStop(0,R.c[0]);q.addColorStop(1,R.c[1]);g.fillStyle=q;g.fillRect(0,0,VW,VH);
  const port=VH>VW,bw=1100,bh=600,s=Math.max(VH/bh,VW/bw)*(port?1:1.05),w=bw*s,h=bh*s;
  for(const d of[0,1]){const k=RM.reg+d;const im=BACK[k]||(BACK[k]=makeBack(RM.reg,bw,bh,d));const par=d?.34:.14;let ox=-((CAM.x*Z*par)%w);if(ox>0)ox-=w;const oy=(VH-h)/2-clamp((CAM.y)*Z*par*.4,-60,60);g.globalAlpha=d?.75:.38;for(let x=ox;x<VW;x+=w)g.drawImage(im,x,oy,w+1,h);g.globalAlpha=1;
    if(!d){g.fillStyle=R.c[1]+'66';g.fillRect(0,0,VW,VH)}}}
function drawWeather(dt){const R=RG[RM.reg],k=R.deco;for(const m of RM.motes){
  if(k==='ice'){m.y+=dt*.09*m.s;m.x+=Math.sin(time+m.p)*dt*.03}else if(k==='pipes'){m.y+=dt*1.1*m.s}else if(k==='drips'){m.y-=dt*.07*m.s}else if(k==='thorns'){m.y+=dt*.05*m.s;m.x-=dt*.06}else if(k==='caps'){m.y-=dt*.025*m.s;m.x+=Math.sin(time*.7+m.p)*dt*.02}else{m.y+=dt*.022*m.s}
  if(m.y>1){m.y=0;m.x=Math.random()}if(m.y<0){m.y=1;m.x=Math.random()}if(m.x<0)m.x=1;if(m.x>1)m.x=0;
  const x=((m.x*VW*1.2-CAM.x*Z*.25*m.s)%(VW*1.2)+VW*1.2)%(VW*1.2)-VW*.1,y=m.y*VH,a=.3+.25*Math.sin(time*1.6+m.p);
  if(k==='pipes')line(g,[x,y,x-1,y+9*m.s],'rgba(30,90,140,.35)',1);else if(k==='thorns'){g.fillStyle='rgba(255,130,160,'+a+')';g.beginPath();g.ellipse(x,y,3*m.s,1.4*m.s,time*2+m.p,0,TAU);g.fill()}else if(k==='pages'){g.save();g.translate(x,y);g.rotate(time*.8+m.p);g.fillStyle='rgba(110,86,40,'+a*.7+')';g.fillRect(-2*m.s,-3*m.s,4*m.s,6*m.s);g.restore()}else{g.globalAlpha=a+.2;g.fillStyle=k==='ice'?R.c[3]:R.c[6];g.beginPath();g.arc(x,y,m.s*(k==='ice'?1.3:.9),0,TAU);g.fill();g.globalAlpha=1}}}
function draw(dt){dt=dt||0;if(!RM)return;g.setTransform(DPR,0,0,DPR,0,0);drawBack();
  const sh=shakeV>0?shakeV:0;shakeV=Math.max(0,shakeV-dt*34);const cx=CAM.x+(Math.random()-.5)*sh,cy=CAM.y+(Math.random()-.5)*sh,vw=VW/Z,vh=VH/Z,R=RG[RM.reg];
  g.setTransform(DPR*Z,0,0,DPR*Z,-cx*Z*DPR,-cy*Z*DPR);
  for(const o of RM.objs)if(o.k==='scene'||o.k==='bench'||o.k==='station')drawThing(g,o.k,o.arg,o.x,o.y,time,o.k==='bench'&&P.sit);
  const px=CH_T*T;for(let j=Math.floor(cy/px);j<=Math.floor((cy+vh)/px);j++)for(let i=Math.floor(cx/px);i<=Math.floor((cx+vw)/px);i++)g.drawImage(chunk(i,j),i*px,j*px,px,px);
  drawTiles(Math.floor(cx/T)-1,Math.floor(cy/T)-1,Math.floor((cx+vw)/T)+1,Math.floor((cy+vh)/T)+1);
  drawProps(g,RM.props,RM.reg,cx,cy,vw,vh);
  for(const o of RM.objs){if(o.k==='scene'||o.k==='bench'||o.k==='station')continue;if(o.x<cx-80||o.x>cx+vw+80)continue;
    if(o.k==='jar')drawJar(o);else if(o.k==='larva')drawLarva(o);else if(o.k==='throne')drawThrone(o);else if(o.k==='folk')drawFolk(g,o.reg,o.x,o.y,time);else if(o.k==='qthing')drawQThing(g,FOLK[o.reg].item,o.x,o.y,time);else if(o.k==='brazier')drawQThing(g,'brazier',o.x,o.y,time,o.lit);else drawThing(g,o.k,o.arg,o.x,o.y,time+(o.key.length),o.done)}
  for(const z of RM.zones){if(z.wait>0){g.globalAlpha=.35+.3*Math.sin(time*30);if(z.spike)line(g,[z.x,z.y+z.h/2,z.x,z.y+z.h/2-22],z.c,2);g.fillStyle=z.c;g.fillRect(z.x-z.w/2,z.y+z.h/2-3,z.w,3);g.globalAlpha=1;continue}
    if(z.spike){for(let i=-1;i<=1;i++)poly(g,[z.x+i*11-7,z.y+z.h/2,z.x+i*11,z.y-z.h/2*(1-Math.abs(i)*.4),z.x+i*11+7,z.y+z.h/2],'#14121c',z.c,1.6)}else if(z.wave){for(let i=0;i<3;i++)poly(g,[z.x-z.w/2+i*z.w/3,z.y+z.h/2,z.x-z.w/3+i*z.w/3,z.y-z.h/2+i*3,z.x-z.w/6+i*z.w/3,z.y+z.h/2],z.c+'aa')}else if(!z.follow){ell(g,z.x,z.y+z.h/2-4,z.w/2,6,z.c+'88')}else{g.globalAlpha=.5;ell(g,z.x,z.y,z.w/2,z.h/2,null,z.c,2);g.globalAlpha=1}}
  for(const f of RM.foes){if(f.x<cx-60||f.x>cx+vw+60)continue;if(f.ghost){drawFoe(g,f,time);continue}if(f.elite){glow(g,f.x,f.y-14,44,R.c[6],.55);g.save();g.translate(f.x,f.y);g.scale(1.35,1.35);g.translate(-f.x,-f.y);drawFoe(g,f,time);g.restore()}else drawFoe(g,f,time);
    if(f.hp<f.max){const w=FOE[f.t].w*1.6;g.fillStyle=INK;g.fillRect(f.x-w/2,f.y-FOE[f.t].h*(f.elite?1.35:1)-9,w,3);g.fillStyle=f.elite?HONEY:'#e0533a';g.fillRect(f.x-w/2,f.y-FOE[f.t].h*(f.elite?1.35:1)-9,w*Math.max(0,f.hp/f.max),3)}}
  for(const b of RM.bosses){if(b.ghost){ell(g,b.x,b.A.fl-2,34,7,'#00000088');continue}glow(g,b.x,b.y-BOSSD[b.id].h/2,BOSSD[b.id].h*1.1,BCOL[b.id],.16);drawBoss(g,b,time)}
  if(P.hp>0&&!(P.inv>0&&(time*16|0)%2&&fade<=0&&!P.sit&&P.inv<1.25)){
    drawHero(g,{x:P.x,y:P.y+(P.sit?-8:0),face:P.sl&&S.ab.claw?-P.wall||P.face:P.face,T:time,run:P.gr&&Math.abs(P.vx)>20,air:!P.gr,vy:P.vy,dash:P.dash>0,cling:P.sl,atk:P.atk>0?P.atk/.14:0,adir:P.adir,hurt:0,heal:P.healing>0,wings:S.ab.wing,veil:S.ab.veil,sash:S.ab.dash,sashC:SASH[S.sash||0].c,slam:P.slam,sit:P.sit})}
  if(P.atk>0)drawSlash(g,P.x,P.y-20,P.adir,P.face,1-P.atk/.14,has('c1')?58:46,S.needle>2?'#ffe6a0':'#f4f6ff');
  if(P.hold>.3&&S.arts.spin){g.globalAlpha=Math.min(1,P.hold);ell(g,P.x,P.y-18,30-Math.min(.8,P.hold)*14,30-Math.min(.8,P.hold)*14,null,P.hold>.8?'#ffe6a0':'#ffffff88',2);g.globalAlpha=1}
  if(has('c25'))for(const s of[0,Math.PI]){const x=P.x+Math.cos((P.orb||0)+s)*52,y=P.y-20+Math.sin((P.orb||0)+s)*26;wing(g,x,y-4,10,-1.2+Math.sin(time*40)*.4);ell(g,x,y,5,4,'#e8a838','#1a1410',1);eye(g,x+2,y-1,1)}
  for(const s of RM.shots){if(s.delay>0){if(s.warn){g.globalAlpha=.5;line(g,[s.x,s.y,s.x,s.y+40],s.c,1.4);g.globalAlpha=1}else ell(g,s.x,s.y,s.r*.5,s.r*.5,null,s.c,1);continue}glow(g,s.x,s.y,s.r*3,s.c,.6);
    if(s.blade)drawSlash(g,s.x-s.blade*s.r,s.y,0,s.blade,.1,s.r*2,s.c);else if(s.wave){for(let i=0;i<3;i++){ell(g,s.x-s.wave*i*11,s.y,9-i*2,14-i*3,null,INK,4);ell(g,s.x-s.wave*i*11,s.y,9-i*2,14-i*3,null,s.c,2)}}else if(s.ball){ell(g,s.x,s.y,s.r,s.r,'#3a2a18','#c8a060',1.4);for(let i=0;i<4;i++)ell(g,s.x+Math.cos(time*12+i*1.57)*5,s.y+Math.sin(time*12+i*1.57)*5,1.6,1.6,'#c8a060')}else if(s.web){ell(g,s.x,s.y,s.r,s.r,'#ffffffaa',INK,1);line(g,[s.x-s.r,s.y,s.x+s.r,s.y],INK,.8);line(g,[s.x,s.y-s.r,s.x,s.y+s.r],INK,.8)}else ell(g,s.x,s.y,s.r,s.r,s.c,INK,1.4)}
  for(const d of RM.drops){glow(g,d.x,d.y,d.v>1?14:9,'#ffd060',.7);hexa(g,d.x,d.y,d.v>1?6:3.6,'#ffd860',INK)}
  for(const p of RM.parts){const a=1-p.t/p.l;g.globalAlpha=a;if(p.txt){letter(g,p.txt,p.x,p.y-10,11,p.c,.5,'#000c')}else{g.fillStyle=INK;g.fillRect(p.x-p.s/2-.8,p.y-p.s/2-.8,p.s*a+2.6,p.s*a+2.6);g.fillStyle=p.c;g.fillRect(p.x-p.s/2,p.y-p.s/2,p.s*a+1,p.s*a+1)}g.globalAlpha=1}
  // screen things: weather, dark corners, what one carries
  g.setTransform(DPR,0,0,DPR,0,0);drawWeather(dt);
  if(!VIG){VIG=g.createRadialGradient(VW/2,VH/2,Math.min(VW,VH)*.32,VW/2,VH/2,Math.max(VW,VH)*.78);VIG.addColorStop(0,'#7a562000');VIG.addColorStop(1,'#7a562055')}g.fillStyle=VIG;g.fillRect(0,0,VW,VH);
  // the printed rule round the picture
  g.strokeStyle=INK;g.lineWidth=3;g.strokeRect(3+SAFE.l,3+SAFE.t,VW-6-SAFE.l-SAFE.r,VH-6-SAFE.t-SAFE.b);g.lineWidth=1;g.strokeRect(7.5+SAFE.l,7.5+SAFE.t,VW-15-SAFE.l-SAFE.r,VH-15-SAFE.t-SAFE.b);
  drawHud();
  if(flash>0){g.fillStyle='rgba(255,246,220,'+Math.min(.85,flash)+')';g.fillRect(0,0,VW,VH);flash-=dt*1.6}
  if(fade>0){g.fillStyle='rgba(0,0,0,'+Math.min(1,P.hp<=0?(1.6-fade)*1.3:fade*2.6)+')';g.fillRect(0,0,VW,VH)}}
function drawJar(o){g.save();g.translate(o.x,o.y);const c=RG[RM.reg].c;if(o.v===0){ell(g,0,-11,9,11,'#3a2a20','#c8a870',1.4);line(g,[-6,-21,6,-21],'#c8a870',2.4)}else if(o.v===1){line(g,[0,0,0,-22],'#8a92a8',1.6);glow(g,0,-28,30,c[6],.5);poly(g,[-6,-22,-8,-31,0,-37,8,-31,6,-22],c[6]+'55',c[6],1.3)}else{for(let i=0;i<3;i++)ell(g,-8+i*8,-7-(i===1?7:0),6,7,'#2a2a38','#aab2c8',1.1)}g.restore()}
function drawLarva(o){const w=Math.sin(time*3+o.x)*2;g.save();g.translate(o.x,o.y);glow(g,0,-12,34,'#fff0c0',.45);for(let i=0;i<4;i++)ell(g,-9+i*5.5,-7-(i===3?5+w*.5:i*.8),6-(i===0?1.5:0),6.5-(i===0?1.5:0),'#f0e8d0','#8a7a50',1);ell(g,6,-15+w*.5,1.4,1.8,'#1a1210');ell(g,11,-15+w*.5,1.4,1.8,'#1a1210');g.restore()}
function drawThrone(o){g.save();g.translate(o.x,o.y);glow(g,0,-50,110,'#ffd060',.35);poly(g,[-34,0,-30,-52,-18,-36,-12,-84,0,-58,12,-84,18,-36,30,-52,34,0],'#201838','#d0a8f0',2);for(let i=0;i<6;i++)hexa(g,-15+(i%3)*15,-14-(i/3|0)*15,8,'#3a2a50','#ffd060');g.restore()}
const inset=()=>({x:12+SAFE.l,y:10+SAFE.t});
function drawHud(){const{x,y}=inset(),m=maxHp();
  // the soul jar
  const sx=x+22,sy=y+25,f=clamp(P.soul/maxSoul(),0,1);
  const jar=()=>{g.beginPath();g.moveTo(sx-9,sy-21);g.lineTo(sx+9,sy-21);g.bezierCurveTo(sx+9,sy-15,sx+21,sy-12,sx+21,sy+2);g.bezierCurveTo(sx+21,sy+17,sx+11,sy+21,sx,sy+21);g.bezierCurveTo(sx-11,sy+21,sx-21,sy+17,sx-21,sy+2);g.bezierCurveTo(sx-21,sy-12,sx-9,sy-15,sx-9,sy-21);g.closePath()};
  jar();g.fillStyle=CREAM;g.fill();g.save();jar();g.clip();if(f>0){const top=sy+21-40*f;const q=g.createLinearGradient(0,top,0,sy+21);q.addColorStop(0,P.soul>=33?'#fff0b0':'#a89a78');q.addColorStop(1,P.soul>=33?'#e8982c':'#6a5a40');g.fillStyle=q;g.beginPath();g.moveTo(sx-24,sy+24);g.lineTo(sx-24,top);g.quadraticCurveTo(sx-8,top+Math.sin(time*3)*4,sx,top);g.quadraticCurveTo(sx+10,top-Math.sin(time*3)*4,sx+24,top);g.lineTo(sx+24,sy+24);g.fill();for(let i=0;i<3;i++)ell(g,sx-9+i*9+Math.sin(time*2+i)*3,sy+18-((time*11+i*13)%34),1.6,1.6,'#fff8d0aa')}g.restore();
  jar();g.strokeStyle=INK;g.lineWidth=2.6;g.stroke();roughPath(g,sx-11,sy-27,22,7,3,4,.8);g.fillStyle=INK;g.fill();curve(g,sx-14,sy-6,sx-16,sy+4,sx-12,sy+12,'#ffffff88',2.4);
  const per=Math.max(5,Math.floor((VW-x-170)/22));const cell=(n,full,a,b)=>{const hx=x+60+(n%per)*22,hy=y+14+(n/per|0)*21;comb(g,hx,hy,11.5,CREAM,INK);comb(g,hx,hy,8,full?a:DIM,null);if(full){ell(g,hx-2.6,hy-3.4,2.4,1.6,b);line(g,[hx-5,hy+4,hx+4,hy+5],'#c87818',1.4)}};
  for(let i=0;i<m;i++)cell(i,i<P.hp,'#ffb838','#fff4c8');for(let i=0;i<P.shield;i++)cell(m+i,true,'#50c8f0','#e8fcff');
  const py=y+34+Math.ceil((m+P.shield)/per)*21-4;icon(g,'pollen',x+61,py,17);letter(g,String(S.pollen),x+74,py-6,12,INK,0,CREAM);
  if(RM.bosses.length){const hp=RM.bosses.reduce((n,b)=>n+Math.max(0,b.hp),0),w=Math.min(420,VW*.62),bx=(VW-w)/2,port=VH>VW,by=port?y+92:VH-24-SAFE.b;cellPath(g,bx-12,by-5,w+24,16);g.fillStyle=CREAM;g.fill();g.strokeStyle=INK;g.lineWidth=2;g.stroke();g.fillStyle='#120a08';g.fillRect(bx,by,w,6);g.fillStyle='#e0533a';g.fillRect(bx,by,w*hp/RM.fightMax,6);comb(g,bx-6,by+3,9,'#c83828','#ffd0a0');comb(g,bx+w+6,by+3,9,'#c83828','#ffd0a0');const nm=L(BOSSD[RM.bosses[0].id].n);if(!banner)letter(g,nm,VW/2,by-22,fitH(nm,13,VW-30),INK,.5,CREAM)}
  if(RUSH)letter(g,(time-RUSH.t0).toFixed(1),VW/2,y+78,15,INK,.5,CREAM);
  if(banner){const a=clamp(Math.min(1,banner.t*1.4,(4-banner.t)*3),0,1);g.globalAlpha=a;const by=VH*(VH>VW?.25:.3);g.font='italic '+Math.min(16,VW/26)+'px '+SERIF;const lines=banner.b?wrap(g,banner.b,Math.min(560,VW-44)):[];const bh=58+lines.length*19;
    g.fillStyle='#fff9e8ee';g.fillRect(0,by-32,VW,bh);g.strokeStyle=INK;for(const yy of[by-32,by-32+bh]){g.lineWidth=2.4;g.beginPath();g.moveTo(0,yy);g.lineTo(VW,yy);g.stroke();comb(g,VW/2,yy,6,HONEY,INK)}
    const h=fitH(banner.a,Math.min(24,VW/16),VW-30);letter(g,banner.a,VW/2,by-h/2-4,h,INK,.5,CREAM);g.font='italic '+Math.min(16,VW/26)+'px '+SERIF;g.textAlign='center';g.textBaseline='middle';g.fillStyle=INK;lines.forEach((l,i)=>g.fillText(l,VW/2,by+24+i*19));g.globalAlpha=1}
  g.textBaseline='alphabetic'}
