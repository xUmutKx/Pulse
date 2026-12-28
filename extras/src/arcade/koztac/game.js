'use strict';
/* The Ember Crown: the table itself. The rules give back lists of what happened; here they are shown one after another. */
const L=a=>TR?a[1]:a[0],KEY='koztac';
const cv=$('c'),fx=$('fx'),X=fx.getContext('2d');
const TEST=/[?&]test/.test(location.search);Paint.dress();
G3.q=navigator.maxTouchPoints>0?.85:1;G3.init(cv);
const R0=Rules,SK=R0.SK,IT=R0.IT;

// ---------------------------------------------------------------- what is kept
let G=null,opt={sound:1,fast:0,cam:1,slot:0};
try{opt={...opt,...JSON.parse(localStorage.getItem(KEY+'.opt')||'{}')}}catch(e){}if(![0,1,2].includes(opt.slot))opt.slot=0;
const saveOpt=()=>{try{localStorage.setItem(KEY+'.opt',JSON.stringify(opt))}catch(e){}};
const slotKey=i=>KEY+(i?'.'+i:'');
const UP=[1,3,5,8,10,13,16,19,22],lvAt=n=>1+UP.filter(u=>n>=u).length;
/** A tale kept by the first edition of the game goes on here: what was learned stays learned, and the level becomes experience. */
function migrate(s){if(s&&s.v===1){s.v=2;s.xp=Kit.XP[lvAt(s.n)];s.join=[];s.dust=4;s.insp=1;s.seed=Math.random()*1e6|0;s.style=0;s.seen=[];s.flags=s.flags||{};for(const k in s.heroes){const h=s.heroes[k];Object.assign(h,{eq:[...(h.eq||[]),null,null,null,null].slice(0,4),ps:[],rk:{},ab:{},bond:42});s.seen.push(k)}s.old=1}return s&&s.v===2?s:null}
/** What the box holds for slot [i]. What cannot be read is laid aside under a name of its own and never thrown away. */
const aside=(k,raw)=>{try{const b=KEY+'.aside',l=JSON.parse(localStorage.getItem(b)||'[]');if(!l.some(q=>q.raw===raw)){l.push({k,raw,t:Date.now()});localStorage.setItem(b,JSON.stringify(l))}}catch(e){}};
const rawOf=i=>{try{return localStorage.getItem(slotKey(i))}catch(e){return null}};
const load=(i=opt.slot)=>{const raw=rawOf(i);if(!raw)return null;let s=null;try{s=JSON.parse(raw)}catch(e){}const old=s&&s.v===1;try{s=migrate(s)}catch(e){s=null}if(old||!s)aside(slotKey(i),raw);return s};
/** Something lies in the slot that this edition cannot read: a later one, or a torn one. */
const torn=i=>!!rawOf(i)&&!load(i);
let full=0;
const save=()=>{if(!G)return;if(G.guest){runSave();return}if(Z&&Z.me)G.at={k:Z.kind,i:Z.i,x:Z.me.x+Z.w/2,y:Z.me.z+Z.h/2};if(torn(opt.slot))return;G.t=Date.now();try{localStorage.setItem(slotKey(opt.slot),JSON.stringify(G));full=0}catch(e){if(!full){full=1;toast(t('The tale could not be saved: no room left','Kayıt yapılamadı: yer kalmadı'),'b')}}};
/** A run of the well that was left in the middle is kept beside the tale. */
const runSave=()=>{if(!G||!G.run||!G.run.keep)return;try{localStorage.setItem(KEY+'.run',JSON.stringify({v:1,G}))}catch(e){}};
/** The fight as it stands, so that a closed page opens on the same turn. A live one starts over from its first moment. */
function saveFight(){if(!B||!G||G.guest||B.o.end)return;G.fight=B.S.over?null:A?{k:B.k,live:1,mod:B.o.mod||0,side:B.o.side?1:0,bag:G.bag}:{k:B.k,S:JSON.parse(JSON.stringify({...B.S,r:0})),side:B.o.side?1:0};save()}
/** Back to where one was: the village, the camp, or the road. */
function goBack(){const a=G&&G.at;if(a&&a.k==='zone'&&ZONES[a.i])enterZone(a.i,[a.x,a.y]);else if(a&&a.k==='camp')enterCamp();else toMap()}
/** Opens the tale where the page was closed. */
function resume(){const f=G.fight;if(f&&BOARDS[f.k]){const o={side:f.side?goBack:null};try{if(f.S){f.S.r=Math.random;for(const u of f.S.u)if(!u.st)throw 0;return begin(f.k,{...o,S:f.S,again:1,style:0})}return begin(f.k,{...o,mod:f.mod||0,style:1})}catch(e){leave();G.fight=null}}
  if(G.todo&&TALE[G.todo]){const T=TALE[G.todo],k=G.todo;return void(T.ask&&!G.asked?ask(T.ask,()=>{G.asked=1;save();talk(T.post,()=>{delete G.todo;delete G.asked;G.end?epilogue():toMap()})}):talk(T.post,()=>{delete G.todo;delete G.asked;G.end?epilogue():toMap()}),k)}
  goBack()}
const fresh=(diff,me,style=0)=>({v:2,n:0,path:[],flags:{},gold:40,dust:2,insp:1,inv:[],bag:{potion:3,bomb:1},heroes:{},join:[],seen:[],party:me?['sen','defne','kuzgun']:['defne','kuzgun'],diff,end:0,xp:0,me:me||null,style,seed:Math.random()*1e6|0});
const level=()=>Kit.lvOf(G.xp);
const roster=()=>G.team?G.team:[...(G.me?['sen']:[]),...['defne','kuzgun','lale','selvi','boran','mirna'].filter(h=>Kit.CAST[h].at<=G.n&&!(h==='mirna'&&G.flags.mirna===0)),...G.join];
function hero(id){const h=G.heroes[id]||(G.heroes[id]={sk:[],eq:[null,null,null,null],ps:[],rk:{},ab:{}});if(id==='sen'&&G.me&&!h.ps.length)h.ps.push('k_'+G.me.kin,'b_'+G.me.past);return h}
function build(id){const h=hero(id);return{id,cls:clsOf(id),lv:level(),sk:h.sk,ps:h.ps,rk:h.rk,ab:h.ab,eq:h.eq.filter(Boolean)}}
/** Whoever is new comes along if there is room; the others stay where they were left. */
function freshHeroes(){const r=roster();for(const id of r){hero(id);if(!G.seen.includes(id)){G.seen.push(id);if(!G.party.includes(id)&&G.party.length<4)G.party.push(id)}}G.party=G.party.filter(h=>r.includes(h)).slice(0,4);if(!G.party.length)G.party.push(r[0])}
function give(g){if(R0.BAG.includes(g))G.bag[g]=(G.bag[g]||0)+1;else if(R0.item(g)){G.inv.push(g);autoWear(g)}}
function autoWear(g){const s='wbch'.indexOf(R0.item(g).s);for(const id of G.party){const h=hero(id);if(!h.eq[s]){h.eq[s]=g;G.inv.splice(G.inv.lastIndexOf(g),1);return}}}
const gname=g=>SK[g]?.item?L(SK[g].n):L(R0.item(g).n)+(R0.item(g).up?' +'+R0.item(g).up:'');
const gdesc=g=>SK[g]?.item?{potion:t('Heals; lifts the fallen','İyileştirir; düşeni kaldırır'),grand:t('Heals a lot','Çok iyileştirir'),bomb:t('Fire on a patch','Bir alana ateş'),cold:t('Ice on a patch, holds feet','Bir alana buz, yere mıhlar'),oilpot:t('Oil that fire loves','Ateşin sevdiği yağ'),wind:t('Blows everyone back','Herkesi geri savurur'),star:t('A falling star','Düşen bir yıldız')}[g]:gearText(g);
const PRICE={potion:20,grand:55,bomb:30,cold:30,oilpot:15,wind:35,star:90};
const price=g=>PRICE[g]||R0.item(g).v*48;

// ---------------------------------------------------------------- sound
let AC=null,noiseBuf=null;
const wake=()=>{try{AC=AC||new(window.AudioContext||window.webkitAudioContext)();if(AC.state==='suspended')AC.resume()}catch(e){}};
function tone(f,l,ty='triangle',v=.1,to=0,w=0){if(!AC||!opt.sound)return;try{const o=AC.createOscillator(),g=AC.createGain(),n=AC.currentTime+w;o.type=ty;o.frequency.setValueAtTime(f,n);if(to)o.frequency.exponentialRampToValueAtTime(to,n+l);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0006,n+l);o.connect(g).connect(AC.destination);o.start(n);o.stop(n+l+.02)}catch(e){}}
function hiss(l,f,v=.2,to=0,ty='lowpass',w=0){if(!AC||!opt.sound)return;try{if(!noiseBuf){noiseBuf=AC.createBuffer(1,AC.sampleRate*2,AC.sampleRate);const d=noiseBuf.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1}const s=AC.createBufferSource(),q=AC.createBiquadFilter(),g=AC.createGain(),n=AC.currentTime+w;s.buffer=noiseBuf;s.loop=true;q.type=ty;q.frequency.setValueAtTime(f,n);if(to)q.frequency.exponentialRampToValueAtTime(to,n+l);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0006,n+l);s.connect(q).connect(g).connect(AC.destination);s.start(n,Math.random());s.stop(n+l)}catch(e){}}
const SND={step:()=>{hiss(.06,900,.09,200)},hit:()=>{hiss(.14,2400,.22,200);tone(120,.12,'sine',.2,60)},crit:()=>{SND.hit();tone(660,.3,'triangle',.12,0,.05);tone(990,.35,'triangle',.1,0,.12)},miss:()=>hiss(.18,500,.08,2600,'bandpass'),
  dice:()=>{for(let i=0;i<6;i++)hiss(.03,1800+Math.random()*900,.1,0,'bandpass',i*.07+Math.random()*.02)},fire:()=>{hiss(.7,500,.25,3000);tone(90,.6,'sawtooth',.07,40)},ice:()=>{tone(1500,.3,'sine',.08,2600);hiss(.3,5000,.09,0,'highpass')},bolt:()=>{hiss(.25,6000,.2,400,'bandpass');tone(200,.2,'square',.07,40)},
  boom:()=>{hiss(.8,900,.4,60);tone(70,.7,'sine',.3,30)},heal:()=>[523,659,784].forEach((f,i)=>tone(f,.3,'sine',.09,0,i*.08)),buff:()=>[392,587].forEach((f,i)=>tone(f,.25,'triangle',.08,0,i*.07)),down:()=>tone(300,.6,'sawtooth',.08,70),die:()=>{tone(180,.3,'square',.06,50);hiss(.3,700,.12,100)},
  dark:()=>{tone(110,.6,'sawtooth',.09,160);tone(116,.6,'sawtooth',.07,150)},chest:()=>[392,523,659,880].forEach((f,i)=>tone(f,.2,'triangle',.09,0,i*.07)),lever:()=>{tone(140,.1,'square',.12);tone(90,.2,'square',.1,0,.1)},win:()=>[523,523,523,698,880].forEach((f,i)=>tone(f,i<3?.14:.5,'triangle',.12,0,[0,.15,.3,.46,.72][i])),lose:()=>[392,370,349,262].forEach((f,i)=>tone(f,.45,'triangle',.11,0,i*.34)),tap:()=>{hiss(.035,1500,.10,500);tone(210,.05,'triangle',.05)}};

// ---------------------------------------------------------------- time: the show waits on the frame clock, so a pause holds it
let timers=[],clockT=0,tok=0,paused=false;
const wait=s=>new Promise((res,rej)=>timers.push({t:s,res,rej,tok}));
const tween=(dur,f)=>new Promise((res,rej)=>timers.push({t:dur,d:dur,f,res,rej,tok}));
function tick(dt){clockT+=dt;const k=opt.fast?2.2:1.2,l=timers;timers=[];for(const q of l){if(q.tok!==tok){q.rej('gone');continue}q.t-=dt*k;if(q.f)q.f(clamp(1-q.t/q.d,0,1));if(q.t<=0)q.res();else timers.push(q)}}
const cancel=()=>{tok++;timers.forEach(q=>q.rej('gone'));timers=[]};
addEventListener('unhandledrejection',e=>{if(e.reason==='gone')e.preventDefault()});

// ---------------------------------------------------------------- screens made of the page
function panel(h,on={},low=false){veil.className=low?'low':'';veil.innerHTML=h;veil.hidden=false;for(const e of veil.querySelectorAll('[data-k]'))e.onclick=ev=>{ev.stopPropagation();wake();SND.tap();const f=on[e.dataset.k];if(f)f(e.dataset.v,e)}}
const shut=()=>{veil.hidden=true;veil.innerHTML='';veil.onclick=null};
let logT=0;function say(s,n=1.8){logEl.textContent=s;logT=n}

// ---------------------------------------------------------------- the camera
const cam={x:0,y:10,z:8,yaw:0,pitch:-1,fov:.72,near:.3};
const view={tx:0,tz:0,dist:14,zoom:1,px:0,pz:0,yaw:0,pitch:-1.02,shake:0};
function place(dt){view.shake=Math.max(0,view.shake-dt*2.4);const p=view.pitch,y=view.yaw,f=[-Math.sin(y)*Math.cos(p),Math.sin(p),-Math.cos(y)*Math.cos(p)],d=view.dist/view.zoom,s=view.shake*view.shake*.18;cam.yaw=y;cam.pitch=p;cam.x=view.tx+view.px-f[0]*d+any(-s,s);cam.y=-f[1]*d+any(-s,s);cam.z=view.tz+view.pz-f[2]*d+any(-s,s)}
/** Stands the camera back far enough that the whole board is between the bars. */
function fit(w,h){cam.fov=.72;cam.near=.3;const tall=innerHeight>innerWidth,y=tall&&w>h?-PI/2:0,p=tall?-1.12:-.98;view.yaw=y;view.pitch=p;const as=innerWidth/innerHeight,fv=cam.fov*(as<1?1.18:1),ty=Math.tan(fv/2),tx=ty*as;
  const f=[-Math.sin(y)*Math.cos(p),Math.sin(p),-Math.cos(y)*Math.cos(p)],rx=[Math.cos(y),0,-Math.sin(y)],up=[rx[1]*f[2]-rx[2]*f[1],rx[2]*f[0]-rx[0]*f[2],rx[0]*f[1]-rx[1]*f[0]];
  const topPx=tall?100:40,botPx=tall?150:96,my=Math.max(.45,1-(topPx+botPx)/innerHeight),off=(botPx-topPx)/innerHeight;let D=4;
  for(const cx of[-w/2,w/2])for(const cz of[-h/2,h/2])for(const cy of[0,.8]){const q=[cx,cy,cz],dot=a=>q[0]*a[0]+q[1]*a[1]+q[2]*a[2];D=Math.max(D,Math.abs(dot(rx))/(tx*.98)-dot(f),Math.abs(dot(up))/(ty*my)-dot(f))}
  view.dist=D;const shift=off*ty*D/Math.max(.4,-f[1]);view.tx=-Math.sin(y)*-shift;view.tz=Math.cos(y)*shift;view.zoom=1;view.px=view.pz=0}
function ground(px,py,h=.05){const d=G3.ray(px,py);if(d[1]>-.05)return null;const k=(h-cam.y)/d[1];return[cam.x+d[0]*k,cam.z+d[2]*k]}

// ---------------------------------------------------------------- the road, drawn as a country
let MAP=null;
const NP=G0=>{const i=G0[0],j=G0[1],n=RD[i].length;return[Math.sin(i*.82)*4.2+(n>1?(j?1.9:-1.9):0),-i*3.3+(n>1?(j?-.25:.25):0)]};
const RD=ROAD;
const CHC=[[0x6a8a40,0x58743a,0x86a04c],[0x3e6236,0x325030,0x4c6e3c],[0x55786a,0x456456,0x6a8a78],[0xdde6f0,0xc8d6e6,0xeef2f8],[0xc0a070,0xaa8a5c,0xd0b484],[0x5a4e4c,0x463c3c,0x6e5c56]];
const chapter=i=>{let c=0;CH.forEach((q,k)=>{if(i>=q[2])c=k});return c};
function mapMesh(){if(MAP)return MAP;const len=RD.length*3.3,n1=noise2(7),n2=noise2(19),pts=[];RD.forEach((s,i)=>s.forEach((_,j)=>pts.push(NP([i,j]))));
  const near=(x,z)=>{let d=99;for(const p of pts){const q=(p[0]-x)**2+(p[1]-z)**2;if(q<d)d=q}for(let i=0;i<RD.length-1;i++){const a=NP([i,0]),b=NP([i+1,0]),vx=b[0]-a[0],vz=b[1]-a[1],k=clamp(((x-a[0])*vx+(z-a[1])*vz)/(vx*vx+vz*vz),0,1),q=(a[0]+vx*k-x)**2+(a[1]+vz*k-z)**2;if(q<d)d=q}return Math.sqrt(d)};
  const ch=z=>chapter(clamp(Math.round(-z/3.3),0,RD.length-1));
  const chunks=[];for(let c=0;c<9;c++){const size=(len+12)/8,z0=6+size-c*size,H=(x,z)=>{const d=near(x,z),m=clamp((d-1.4)/4,0,1),v=n1(x*.22+40,z*.22+40)*2.2+n2(x*.6+9,z*.6+9)*.5;return m*m*v*1.5-(ch(z)===2&&d>2.2&&n2(x*.19+3,z*.19+3)<.42?.7:0)};
    const m=new Mesh();const W=30,cell=.55,nx=Math.ceil(W/cell),nz=Math.ceil(size/cell);
    for(let j=0;j<nz;j++)for(let i=0;i<nx;i++){const x=-W/2+i*cell,z=z0-size+j*(size/nz),X1=x+cell,Z1=z+size/nz,a=[x,H(x,z),z],b=[X1,H(X1,z),z],cc=[X1,H(X1,Z1),Z1],d=[x,H(x,Z1),Z1],mx=x+cell/2,mz=z+cell/2,h=(a[1]+cc[1])/2,k=ch(mz),road=near(mx,mz),pal=CHC[k];
      let col=pal[(n2(mx*1.7,mz*1.7)*3)|0];if(road<.42)col=k===3?0xb0a898:0xc8a870;else if(h>1.7&&k!==3)col=k===5?0x3a3030:0x8a8478;else if(h>2.3)col=0xf4f8ff;if(h<-.3)col=0x4a6a8a;if(k===5&&n2(mx*.5+5,mz*.5)>.72&&road>2)col=0xc04a18;m.ink(col,GROUND);m.tri(a,d,cc).tri(a,cc,b)}
    // trees, rocks and houses away from the road
    seed(100+c);for(let i=0;i<170;i++){const x=(rnd()-.5)*28,z=z0-rnd()*size,d=near(x,z);if(d<1.3)continue;const y=H(x,z),k=ch(z),s=.55+rnd()*.6;if(y<-.2)continue;m.push().move(x,y,z).size(s);
      if(k===5){m.ink(0x2c2422,WOOD).limb([0,0,0],[0,.8,0],.07,.03,5).limb([0,.45,0],[.3,.8,0],.03,.008,4).limb([0,.55,0],[-.25,.9,.1],.028,.006,4)}
      else if(k===4){if(i%3===0){m.ink(0xd8c098,STONE).push().move(0,.3,0).box(.6,.6,.6).pop().ink(0x9a4a30,PLAIN).push().move(0,.75,0).post(.46,.02,.35,4).pop();m.ink(0xffd060,GLOW).push().move(0,.3,.31).box(.12,.16,.02).pop()}else{m.ink(0xb8a078,STONE).push().move(0,.2,0).ball(.3,.22,.28,7,5,0,.2).pop()}}
      else if(rnd()<.16){m.ink(k===3?0x9aa8b8:0x7a766c,STONE).push().move(0,.15,0).ball(.34,.3,.3,7,5,0,.25).pop()}
      else{m.ink(0x5a4030,WOOD).push().move(0,.14,0).post(.07,.05,.28,5).pop();if(k===0){m.ink(0x5c8a38,LEAF).push().move(0,.55,0).ball(.34,.32,.34,7,5,0,.12).pop()}else{for(let q=0;q<3;q++)m.ink(k===3&&q>0?0xeef4fa:[0x2e5238,0x386044,0x44704c][q],LEAF).push().move(0,.42+q*.26,0).post(.36-q*.09,.03,.36,7).pop()}}m.pop()}
    chunks.push({m:m.done(),z:z0-size/2,half:size/2})}
  // the stops themselves
  const pin=new Mesh();pin.ink(0x8a7a60,STONE).push().move(0,.06,0).post(.55,.48,.12,18).pop().ink(0xc8b890,STONE).push().move(0,.13,0).post(.4,.36,.04,18).pop();
  const flag=new Mesh();flag.ink(0x6a4a2a,WOOD).push().move(0,.55,0).post(.03,.025,1.1,6).pop().ink(0xffffff,PLAIN).push().move(.22,.93,0).box(.4,.28,.03).pop().ink(0xc99a3c,METAL).push().move(0,1.13,0).ball(.055).pop();
  return MAP={chunks,pin:pin.done(),flag:flag.done()}}
const mapEnv={sun:[.5,.9,.35],sunC:0xffdcaa,power:2.0,sky:[0x2a3048,0x6a5a60,0x1a1410],amb:[0x9aa4c4,0x5a4436],fog:[0x4a3c3c,.014],far:90,shade:14};
let mapZ=0,mapDrag=0;
function mapAt(i){return-i*3.3}
function drawMap(){const M=mapMesh(),n=Math.min(G?G.n:0,RD.length-1),tall=innerHeight>innerWidth;view.yaw=0;view.pitch=-.82;view.dist=tall?19:13;view.zoom=1;view.tx=0;view.tz=mapZ+(tall?-.5:0);view.px=view.pz=0;cam.fov=.72;cam.near=.3;place(.016);
  G3.begin(cam,{...mapEnv,at:[0,0,mapZ],time:clockT,lights:[]});
  for(const c of M.chunks)if(Math.abs(c.z-mapZ)<c.half+26)G3.put(c.m,0,0,0);
  RD.forEach((s,i)=>{if(Math.abs(mapAt(i)-mapZ)>24)return;s.forEach((k,j)=>{const p=NP([i,j]),tale=G&&G.path,done=tale&&G.path[i]===k,open=tale&&i===n&&!G.end;G3.put(M.pin,p[0],.02,p[1],0,1,done?0xd8b060:open?0xffe0a0:i<n?0x6a6060:0x9a9488,open?.25+.2*Math.sin(clockT*4):0);
    if(done&&i<n)G3.put(M.flag,p[0]+.25,.1,p[1]-.1,0,.8,0xc8402a);if(open){G3.put(M.flag,p[0]+.32,.1,p[1]-.18,Math.sin(clockT*2)*.15,1.15,0xffb030,.2)}
    if(!done&&i>n&&i<n+4){const b=BOARDS[k];if(b.goal==='boss')G3.put(Mini.mesh(bossOf(k)),p[0],.16,p[1],0,.8,0x403848)}
    if(open){const who=b0(k);G3.put(Mini.mesh(who),p[0]-.18,.15,p[1]-.05,.4,.7)}})});
  if(G&&G.path){const prev=n>0?NP([n-1,Math.max(0,RD[n-1].indexOf(G.path[n-1]))]):[NP([0,0])[0]-1.4,1.6];const cur=NP([n,0]),x=G.end?cur[0]:(prev[0]*.7+cur[0]*.3),z=G.end?cur[1]:(prev[1]*.7+cur[1]*.3);
    G.party.slice(0,4).forEach((h,i)=>G3.put(Mini.mesh(h),x+(i%2?.3:-.3)-(i>1?.1:0),.05+Math.abs(Math.sin(clockT*2+i))*.03,z+(i>1?.35:-.1),PI,.72))}
  drawSpeaker();drawDie(.016);
  G3.end({tilt:[.5,.62,.3,.8],dark:.8});
  X.clearRect(0,0,fx.width,fx.height);dieText();if(G&&!top0.hidden)RD.forEach((s,i)=>s.forEach((k,j)=>{if(i<n-1||i>n+1)return;const p=NP([i,j]),q=G3.spot(p[0],.1,p[1]+.62);if(q)text(L(TALE[k].n),q[0],q[1]+6,i===n?'#ffe0a0':'#d8ccb0',i===n?14:12)}))}
const bossOf=k=>{const b=BOARDS[k];if(b.boss)return b.looks&&b.looks[b.boss]||b.u[b.boss];for(const c in b.u){const f=R0.F[b.u[c]];if(f.boss)return b.u[c]}return'thug'};
const b0=k=>{const b=BOARDS[k],l=Object.values(b.u||{});return l.find(q=>R0.F[q].boss)||l.find(q=>!R0.F[q].npc&&!R0.F[q].thing)||{night:'wolf',siege:'elite'}[k]||'thug'};
function text(s,x,y,c,sz=13,b=700){X.font='700 '+sz*1.16*DPR+'px Kt,Georgia,serif';X.textAlign='center';X.textBaseline='middle';X.lineWidth=3.5*DPR;X.strokeStyle='#000c';X.strokeText(s,x*DPR,y*DPR);X.fillStyle=c;X.fillText(s,x*DPR,y*DPR)}

// ---------------------------------------------------------------- the talk
let speaker=null;
/** {if:flag} opens a stretch of lines for those who chose so; {} closes it. */
function lines4(lines){const o=[];let keep=true;for(const q of lines||[]){if(!Array.isArray(q)){if(!q.if)keep=true;else{const f=q.if,no=f[0]==='!',k=no?f.slice(1):f;keep=no?!G.flags[k]:!!G.flags[k]}continue}if(keep)o.push(q)}return o}
function talk(lines,then){const l=lines4(lines);let i=0;
  const show=()=>{if(i>=l.length){speaker=null;shut();then();return}const[w,en,tr]=l[i];speaker=w||null;panel(sayBox(w,TR?tr:en,'<div class="row"><button class="btn" data-k="skip">'+t('Skip','Geç')+'</button><button class="btn go" data-k="next">'+svg('next')+'</button></div>'),{next:()=>{i++;show()},skip:()=>{i=l.length;show()}},true);veil.onclick=()=>{wake();i++;show()}};show()}
function ask(a,then){speaker=a.who;panel(sayBox(a.who,TR?a.tr:a.en,'<div class="opts">'+a.a.map((q,i)=>'<button class="opt" data-k="pick" data-v="'+i+'"><span>'+(TR?q[3]:q[2])+'</span></button>').join('')+'</div>'),{pick:v=>{const q=a.a[+v];G.flags[q[0]]=q[1];judge(q[1]?'kind':'law');speaker=null;shut();save();then()}},true)}
/** The one who speaks stands before the eye. */
function drawSpeaker(){if(!speaker||veil.hidden)return;if(!(speaker in Mini.M))return;const g=Mini.mesh(speaker),f=G3.f,y=cam.yaw,rx=[Math.cos(y),0,-Math.sin(y)],up=[rx[1]*f[2]-rx[2]*f[1],rx[2]*f[0]-rx[0]*f[2],rx[0]*f[1]-rx[1]*f[0]],as=innerWidth/innerHeight,fv=cam.fov*(as<1?1.18:1),ty=Math.tan(fv/2),d=4,s=ty*d*(as<1?.62:.95)/Math.max(.85,g.h),a=as<1?0:-ty*as*d*.45,b=ty*d*(as<1?-.05:-.22),
    o=[0,1,2].map(i=>[cam.x,cam.y,cam.z][i]+f[i]*d+rx[i]*a+up[i]*b),sw=Math.sin(clockT*1.1)*.18,c=Math.cos(sw),q=Math.sin(sw),Z=[-f[0]*c+rx[0]*q,-f[1]*c+rx[1]*q,-f[2]*c+rx[2]*q],xx=[rx[0]*c+f[0]*q,rx[1]*c+f[1]*q,rx[2]*c+f[2]*q];
  G3.raw(g,[xx[0]*s,up[0]*s,Z[0]*s,o[0],xx[1]*s,up[1]*s,Z[1]*s,o[1],xx[2]*s,up[2]*s,Z[2]*s,o[2]],0xffffff,.12,g.r*s)}

// ---------------------------------------------------------------- one fight
let B=null;
const EMPTY=()=>({x:0,y:0,h:0,hp:0,max:1,down:0,gone:0,face:0,flash:0,lift:0,fall:0,show:1});
function goalText(b,k){const g=b.goal;return{kill:t('Beat every foe','Bütün düşmanları yen'),boss:t('Bring down ','Yen: ')+L(bossName(k)),reach:b.need?t('Pull the levers, get everyone to the mark','Kolları çek, herkes işarete'):t('Get everyone to the mark','Herkesi işarete götür'),hold:t('Hold out for '+b.n+' rounds',b.n+' tur dayan'),break:t('Break them all','Hepsini kır'),guard:t('Keep them alive','Onları hayatta tut')+(b.n?' · '+b.n+t(' rounds',' tur'):''),rescue:t('Get the miller’s son out','Değirmencinin oğlunu çıkar'),steal:t('Take it and reach the mark','Al ve işarete kaç'),free:t('Open every cage','Bütün kafesleri aç')}[g]}
const bossName=k=>{const b=BOARDS[k];if(!b)return['',''];return b.boss&&b.nm&&b.nm[b.boss]||WHO[bossOf(k)]};
let board=null,boardKey='';
function drop(m){if(!m)return;const g=G3.gl;g.deleteBuffer(m.v);if(m.vao)g.deleteVertexArray(m.vao);const i=G3.meshes.indexOf(m);if(i>=0)G3.meshes.splice(i,1)}
function remesh(){const k=B.V.c.join('')+view.yaw+(A?2:opt.cam);if(k===boardKey&&board)return;const cells=B.V.c.map(c=>'BCclmKD'.includes(c)?'.':c),q=cells.join('')+view.yaw+B.b.look+(A?2:opt.cam);if(q!==B.shape){B.shape=q;drop(board);(B.walls||[]).forEach(drop);B.walls=null;const q3={big:1.6,rim:0,flat:1,trees:0};B.woods=opt.cam||A?Land.woods(cells,B.S.w,B.S.h,B.b.look,1.6):null;board=Land.build(cells,B.S.w,B.S.h,B.b.look,opt.cam||A?0:view.yaw,opt.cam||A?{...q3,part:0}:{});if((opt.cam||A)&&cells.includes('#'))B.walls=[1,2,3,4].map(p=>Land.build(cells,B.S.w,B.S.h,B.b.look,0,{...q3,part:p}))}boardKey=k}
const UV=u=>B.V.u[u.id]||(B.V.u[u.id]={...EMPTY(),x:u.x,y:u.y,hp:u.max,max:u.max,face:u.side?0:PI});
const byId=id=>B.S.u.find(u=>u.id===id);
const wx=x=>x-B.S.w/2+.5,wz=y=>y-B.S.h/2+.5,hAt=(x,y)=>HI(B.V.c[Math.round(y)*B.S.w+Math.round(x)]||'.');
const center=u=>{const v=UV(u),o=(u.z-1)/2;return[wx(v.x+o),hAt(v.x+o,v.y+o)+v.lift,wz(v.y+o)]};
const uname=u=>u.nm?L(u.nm):u.who==='sen'||u.kind==='sen'?L(nameOf('sen')):L(WHO[u.kind]||NAMES[u.kind]||[u.kind,u.kind]);
const figOf=q=>q.shape||q.kind;
function sync(){for(const u of B.S.u){const v=UV(u);v.x=u.x;v.y=u.y;v.hp=u.hp;v.max=u.max;v.down=u.down||0;v.gone=u.gone||0;v.lift=0;v.fall=0;v.show=1}B.V.c=B.S.c.slice();B.V.sf={};for(const k in B.S.sf)B.V.sf[k]=B.S.sf[k].k;B.V.tl=B.S.tl.map(q=>({by:q.by,l:q.l}));remesh()}

/** Sets out a board. o: side (a side road: what to do when it is won), mod (what a talk before it brought), S (a fight made elsewhere: a mode). */
const TIERN=[2,6,11,14,18,22],TIERL=[3,5,7,8,10,11];
function begin(k,o={}){cancel();if(A)endAct();const b=o.b||BOARDS[k];if(!o.S)freshHeroes();const mod=o.mod||{};let S=o.S;
  if(!S){const party=G.party.map(id=>R0.hero(build(id))),n=o.side?TIERN[b.tier]:G.n,over=level()-(o.side?TIERL[b.tier]:lvAt(G.n)),e=Kit.ease(n,party.length,over,G.diff),q=o.side?[1.6,1.45,1.3]:[1,1,1];S=R0.begin(b,party,{lv:G.diff,bag:{...G.bag},k:e.map((v,i)=>v*q[i]),surprise:mod.first});
    if(mod.drop){let l=S.u.filter(u=>u.side===1&&!u.boss&&!u.thing&&!u.caged);if(mod.big)l=l.filter(u=>u.z>1);for(let i=0;i<mod.drop&&l.length>(mod.big?0:1);i++){const u=l.splice(Math.random()*l.length|0,1)[0];S.u.splice(S.u.indexOf(u),1);S.order=S.order.filter(q=>q!==u.id)}}
    if(mod.weak)for(const u of S.u)if(u.side===1)u.max=u.hp=Math.round(u.max*mod.weak)}
  if(!o.again&&b.fires)for(const[x,y]of b.fires)S.sf[R0.id(S,x,y)]={k:'fire',t:99};
  for(const[key,kind]of[['webs','web'],['icy','ice']])if(!o.again&&b[key])for(let i=0,n=0;i<300&&n<b[key];i++){const x=Math.random()*S.w|0,y=Math.random()*S.h|0;if(R0.at(S,x,y)==='.'&&!R0.who(S,x,y)){S.sf[R0.id(S,x,y)]={k:kind,t:99};n++}}
  if(B&&B.walls)B.walls.forEach(drop);B={k,b,S,o,sel:null,aim:null,busy:true,info:null,shape:'',V:{u:{},c:S.c.slice(),sf:{},tl:[]},floats:[],flash:[],bolts:[],kills:0};boardKey='';die=null;Z=null;stage=null;
  for(const u of S.u){const v=UV(u);v.hp=u.hp;v.face=u.side?0:PI}
  if(opt.cam||(o.style??(G&&G.style)))around(b.look,S.w,S.h);fit(S.w,S.h);sync();remesh();shut();top0.hidden=bot.hidden=false;warmQ.length=0;warm([...new Set(S.u.filter(u=>!u.thing).map(figOf))].slice(0,9));for(const u of S.u)face(figOf(u));lookAt(S.u.find(u=>u.hero)||S.u[0],1);
  if((o.style??(G&&G.style))&&!S.duel){beginAct();saveFight();return}hud();if(o.again){run(async()=>{say(titleOf(),2);await wait(.3);await drive()});return}
  run(async()=>{say(titleOf(),2.4);await wait(.6);await play(R0.next(S));await drive()})}
const titleOf=()=>B.o.title||L(TALE[B.k]?TALE[B.k].n:SIDEN[B.k]||['','']);
/** Runs a piece of the show; a fight that was left is let go of quietly. */
function run(f){const my=tok;f().catch(e=>{if(e!=='gone'&&my===tok){console.error(e);say(String(e&&e.message||e),6)}})}
const mine=()=>{if(!B||A)return null;const u=R0.cur(B.S);return u&&u.hero&&!u.down&&!u.gone&&!B.S.over?u:null};
/** Plays out every turn that is not the player's, until it is. */
async function drive(){const S=B.S;let n=0;while(!S.over&&n++<400){const u=R0.cur(S);if(!u)break;sync();if(AUTO&&u.hero){let c=0;while(!S.over&&c++<8){const q=R0.think(S,u);if(!q)break;const E=R0.act(S,u,q);if(!E.length)break;await play(E)}if(S.over)break;await play(R0.end(S));if(S.over)break;await play(R0.next(S));continue}hud();
    if(u.hero&&!u.down&&!u.gone&&(u.mv>0||u.act||u.bon)){B.busy=false;B.sel=null;B.aim=null;aimCam(u);hud();saveFight();return}
    if(!u.hero&&!u.down&&!u.gone){aimCam(u);await wait(.28);let c=0;while(!S.over&&c++<6&&(u.mv>0||u.act||u.bon)){const q=R0.think(S,u);if(!q)break;const E=R0.act(S,u,q);if(!E.length)break;await play(E)}}
    else await wait(.35);
    if(S.over)break;await play(R0.end(S));if(S.over)break;await play(R0.next(S))}
  if(S.over){await wait(.8);finish()}}
let AUTO=0;
/** Turns the shoulder eye so that [u] sees whoever is nearest. */
function lookAt(u,now){if(!u)return;B.focus=u.id;const f=R0.foes(B.S,u).filter(v=>!v.thing||B.S.goal==='break').sort((a,b)=>R0.gap(u,a)-R0.gap(u,b))[0];if(f&&u.hero){B.yawTo=Math.atan2(-(f.x-u.x),-(f.y-u.y));if(now)sh.yaw=B.yawTo}if(now){const p=center(u);sh.x=p[0];sh.y=p[1];sh.z=p[2];sh.pitch=-.34;sh.dist=4.3}}
function aimCam(u){B.focus=u.id;if(opt.cam){lookAt(u);return}if(view.zoom<=1.02)return;const p=center(u);view.px=clamp(p[0]-view.tx,-B.S.w/2,B.S.w/2);view.pz=clamp(p[2]-view.tz,-B.S.h/2,B.S.h/2)}
/** The player's deed. */
function doIt(q){const u=mine();if(!u||B.busy)return;B.busy=true;B.sel=null;B.aim=null;B.info=null;hud();run(async()=>{const E=q.walk?R0.walk(B.S,u,...q.walk):R0.act(B.S,u,q);await play(E);const S=B.S;if(!S.over&&(u.down||u.gone||u.mv<=0&&!u.act&&!u.bon&&!R0.handy(S,u).length)){await wait(.4);await play(R0.end(S));if(!S.over)await play(R0.next(S))}await drive()})}
function endTurn(){const u=mine();if(!u||B.busy)return;B.busy=true;B.sel=null;B.aim=null;hud();run(async()=>{await play(R0.end(B.S));if(!B.S.over)await play(R0.next(B.S));await drive()})}

// ---------------------------------------------------------------- showing what happened
const KC={phys:'#ffd8c8',fire:'#ffa030',ice:'#8ad8ff',bolt:'#e8e0ff',poison:'#90e050',dark:'#c890ff',light:'#fff0a0'};
const STN={burn:['burning','yanıyor'],poison:['poisoned','zehirli'],bleed:['bleeding','kanıyor'],slow:['slowed','yavaş'],stun:['stunned','sersem'],root:['held','mıhlı'],blind:['blind','kör'],mark:['marked','işaretli'],weak:['weakened','zayıf'],fear:['afraid','korkmuş'],guard:['guarded','korunuyor'],rage:['furious','öfkeli'],regen:['mending','iyileşiyor'],bless:['blessed','kutlu'],hide:['hidden','gizli'],thorns:['thorned','dikenli'],sharp:['keen','keskin']};
const STC={burn:'#ff8020',poison:'#70d030',bleed:'#e03030',slow:'#60b0ff',stun:'#ffe040',root:'#a07040',blind:'#888',mark:'#ff40a0',weak:'#b090c0',fear:'#9050d0',guard:'#c0d0e0',rage:'#ff4020',regen:'#60e090',bless:'#ffe890',hide:'#607090',thorns:'#90b050',sharp:'#80e0e0'};
function float(u,s,c,sz=17){const p=center(u),h=Mini.mesh(figOf(u)).h*scaleOf(u);B.floats.push({x:p[0]+any(-.12,.12),y:p[1]+h+.15,z:p[2],s,c,sz,t:0})}
const boom=(x,y,z,c,n=14,o={})=>Bits.burst(n,x,y,z,{c,v:2.4,vy:2,g:7,l:.8,s:.07,...o});
async function play(E){if(!E||!E.length)return;const S=B.S;let grouped=0;
  for(let i=0;i<E.length;i++){const e=E[i],u=e.u!=null?byId(e.u):null,v=u?UV(u):null;
    switch(e.e){
    case'round':say(t('Round ','Tur ')+e.n,1);break;
    case'turn':if(u){aimCam(u);hud()}break;
    case'move':{if(!v)break;for(let k=1;k<e.p.length;k++){const[a,b]=e.p[k-1],[c,d]=e.p[k];v.face=Math.atan2(c-a,d-b);SND.step();const bd=Mini.body(figOf(u)),p0=v.ph||0,ln=Math.hypot(c-a,d-b);v.v=1;await tween((e.swap?.1:opt.cam?.21:.14)*ln,q=>{v.x=mix(a,c,q);v.y=mix(b,d,q);v.ph=p0+q*ln*1.12;v.lift=bd?0:Math.sin(q*PI)*.18})}v.v=0;v.lift=0;break}
    case'leap':{if(!v)break;const a=v.x,b=v.y;v.face=Math.atan2(e.x-a,e.y-b);hiss(.25,600,.12,2000,'bandpass');await tween(.36,q=>{v.x=mix(a,e.x,q);v.y=mix(b,e.y,q);v.lift=Math.sin(q*PI)*(e.low?.35:1.1)});v.lift=0;const p=center(u);boom(p[0],p[1]+.05,p[2],0xc8b890,8,{vy:1,g:3});break}
    case'push':{if(!v)break;const a=v.x,b=v.y;await tween(.14,q=>{v.x=mix(a,e.x,q);v.y=mix(b,e.y,q)});if(e.h){hiss(.3,700,.15,100);await tween(.4,q=>{v.lift=-q*q*1.4;v.show=1-q*.6});boom(wx(e.x),0,wz(e.y),e.h==='lava'?0xff6a20:e.h==='deep'?0x5a90c0:0x3a3038,18)}break}
    case'climb':if(v){v.x=e.x;v.y=e.y;v.lift=0;v.show=1;await tween(.25,q=>v.lift=Math.sin(q*PI)*.4);v.lift=0}break;
    case'bump':if(v){SND.hit();view.shake=Math.max(view.shake,.5)}break;
    case'slip':if(u){float(u,t('slips!','kaydı!'),'#8ad8ff',14);await wait(.25)}break;
    case'use':{const s=SK[e.k];if(!u||e.k==='dash')break;B.focus=u.id;v.an={a:deedOf(u,s),t:0,d:.62};say(uname(u)+': '+L(s.n),1.5);if(e.x!=null&&(e.x!==u.x||e.y!==u.y))v.face=Math.atan2(e.x-v.x,e.y-v.y);const melee=(s.to==='one'&&(s.r||1)===1);
        if(melee){const p={x:v.x,y:v.y},dx=Math.sign(e.x-v.x),dy=Math.sign(e.y-v.y);await tween(.2,q=>{const k=Math.sin(q*PI)*.35;v.x=p.x+dx*k;v.y=p.y+dy*k});v.x=p.x;v.y=p.y}
        else if(s.to==='one'&&e.x!=null){const c=center(u),tx=wx(e.x),tz=wz(e.y),col={fire:0xffa030,ice:0x90d8ff,poison:0x90e050,dark:0xb070ff,bolt:0xd8d0ff}[s.k]||0xe8d8b0;B.bolts.push({a:[c[0],c[1]+.7,c[2]],b:[tx,.55,tz],t:0,d:.28,c:col});if(s.k==='fire')SND.fire();else if(s.k==='ice')SND.ice();else if(s.k==='bolt')SND.bolt();else if(s.k==='dark')SND.dark();else hiss(.2,1200,.1,3000,'bandpass');await wait(.28)}
        else{if(s.ally||s.to==='ally'||s.to==='self')s.heal?SND.heal():SND.buff();else if(s.k==='fire')SND.fire();else if(s.k==='ice')SND.ice();else if(s.k==='bolt')SND.bolt();else if(s.k==='dark'||s.tele)SND.dark();else hiss(.3,800,.18,200);await tween(.25,q=>v.lift=Math.sin(q*PI)*.25);v.lift=0}break}
    case'area':{const col={fire:0xff8a20,ice:0x90d8ff,poison:0x80d040,dark:0x9050e0,bolt:0xd8d0ff,light:0xfff0a0}[e.d]||(SK[e.k]&&(SK[e.k].ally||SK[e.k].heal)?0x90f0a0:0xf0d8a0);for(const[x,y]of e.l){B.flash.push({x,y,t:0,d:.55,c:col});if(e.l.length<40)boom(wx(x),.2,wz(y),col,e.d?4:2,{vy:e.d==='ice'?-.5:2.5,g:e.d==='fire'?-2:6})}if(e.d==='fire'&&e.l.length>3)view.shake=.7;await wait(.3);break}
    case'chain':{let a=center(u);for(const id of e.l){const w=byId(id),b=center(w);B.bolts.push({a:[a[0],a[1]+.6,a[2]],b:[b[0],b[1]+.6,b[2]],t:0,d:.25,c:0xe8e0ff});a=b;await wait(.1)}SND.bolt();break}
    case'roll':{const w=byId(e.v),hit=e.ok;if(u){v.face=Math.atan2(w.x-u.x,w.y-u.y)}
        if(u&&u.hero){throwDie(e.r,{d:.95,txt:e.r+(e.m>=0?'+':'')+e.m+' / '+e.ac,ok:hit,crit:e.crit,adv:e.adv,q:e.q});await wait(.85)}
        if(!hit){SND.miss();float(w,t('miss','ıska'),'#c0b8b0',14);const p=UV(w),px=p.x;await tween(.18,q=>p.x=px+Math.sin(q*PI)*.18);p.x=px;await wait(.12)}else if(e.crit){SND.crit();float(w,t('CRITICAL','KRİTİK'),'#ffd040',15)}break}
    case'save':if(u&&e.ok){float(u,t('resists','direndi'),'#c0d8e0',13)}break;
    case'dmg':{if(!v)break;v.hp=e.hp;v.flash=1;if(e.ab)float(u,'('+e.ab+')','#a8d0ff',15);if(e.n)float(u,'-'+e.n,KC[e.k]||'#fff',e.c?26:19);if(!v.an)v.an={a:'hurt',t:0,d:.3};SND.hit();const p=center(u);boom(p[0],p[1]+.5,p[2],e.k==='fire'?0xff8a20:e.k==='ice'?0xa0e0ff:e.k==='poison'?0x80d040:e.k==='dark'?0x9050e0:0xc03028,7);view.shake=Math.max(view.shake,e.c?.8:.3);const nx=E[i+1];if(!nx||nx.e!=='dmg')await wait(.26);else await wait(.05);break}
    case'form':if(u){SND.dark();const p=center(u);boom(p[0],p[1]+.4,p[2],0x90e060,26,{vy:2,g:1});view.shake=.5;await wait(.3)}break;
    case'tmp':if(u){float(u,'+'+e.n,'#a8d0ff',17);const p=center(u);boom(p[0],p[1]+.4,p[2],0xa8d0ff,8,{g:0,v:1})}break;
    case'again':if(u)float(u,t('again!','bir daha!'),'#ffe080',14);break;
    case'luck':if(u)float(u,t('luck!','şans!'),'#a0ff90',14);break;
    case'counter':if(u){float(u,t('riposte!','karşılık!'),'#ffd080',15);v.an={a:'hit',t:0,d:.45};await wait(.15)}break;
    case'heal':if(v){v.hp=e.hp;float(u,'+'+e.n,'#70f090');const p=center(u);boom(p[0],p[1]+.3,p[2],0x80f0a0,9,{vy:2.2,g:-1,v:.8});SND.heal();await wait(.18)}break;
    case'st':if(u&&e.n>0&&STN[e.k]){float(u,L(STN[e.k]),STC[e.k],13)}break;
    case'down':if(v){v.down=1;SND.down();float(u,t('down!','düştü!'),'#ff6050');await wait(.35)}break;
    case'up':if(v){v.down=0;float(u,t('up!','kalktı!'),'#80f0a0')}break;
    case'rise':if(v){v.hp=e.hp;float(u,t('rises!','dirildi!'),'#ffc040');const p=center(u);boom(p[0],p[1]+.3,p[2],0xffa030,24,{g:-2});await wait(.5)}break;
    case'die':{if(!v)break;SND.die();await tween(.4,q=>{v.fall=q;v.show=1-q*.75});v.gone=1;const p=center(u);boom(p[0],p[1]+.2,p[2],0x8a7a6a,14,{vy:1.4});break}
    case'out':if(v){float(u,t('safe','kurtuldu'),'#80f0a0');await tween(.4,q=>{v.lift=q;v.show=1-q});v.gone=1}break;
    case'new':{const w=byId(e.u),n=UV(w);n.show=0;SND.dark();const p=center(w);boom(p[0],.1,p[2],0x9060c0,12,{vy:2.5,g:2});await tween(.3,q=>n.show=q);break}
    case'phase':if(u){say(uname(u)+t(' grows fiercer!',' daha da hırçınlaştı!'),1.8);SND.dark();view.shake=1;await wait(.6)}break;
    case'say':if(u){say(uname(u)+': “'+L(e.t)+'”',2.6);await wait(1.2)}break;
    case'cell':{B.V.c[e.y*S.w+e.x]=e.c;remesh();if(e.door)SND.lever();if(e.crack){SND.ice();boom(wx(e.x),.1,wz(e.y),0xbfe4ff,14)}if(!grouped++)await wait(.06);break}
    case'boom':{SND.boom();view.shake=1.1;boom(wx(e.x),.4,wz(e.y),0xff9a20,46,{v:4,vy:3,s:.12});boom(wx(e.x),.5,wz(e.y),0xffe080,20,{v:2,s:.09});await wait(.3);break}
    case'surf':{for(const[x,y,k]of e.l){const q=y*S.w+x;if(k){B.V.sf[q]=k}else delete B.V.sf[q]}break}
    case'tele':{B.V.tl.push({by:e.u,l:e.l});SND.dark();say(t('Stand clear of the glowing squares!','Parlayan karelerden uzak dur!'),2);await wait(.6);break}
    case'untele':case'fall':{B.V.tl=B.V.tl.filter(q=>q.l!==e.l);if(e.e==='fall'){SND.boom();view.shake=1;const col={fire:0xff8a20,ice:0x90d8ff,dark:0x9050e0,poison:0x80d040}[e.d]||0xc8b090;for(const[x,y]of e.l){B.flash.push({x,y,t:0,d:.6,c:col});if(e.l.length<60)boom(wx(x),1.2,wz(y),col,3,{vy:-3,g:9})}await wait(.4)}break}
    case'loot':{S.found.length&&SND.chest();say(t('Found: ','Bulundu: ')+gname(e.g),2.2);await wait(.5);break}
    case'mimic':say(t('The chest has teeth!','Sandığın dişleri var!'),2);SND.dark();break;
    case'lever':SND.lever();break;
    case'took':if(u){say(t('Taken! Now get out.','Alındı! Şimdi kaç.'),2);SND.chest()}break;
    case'free':if(u){say(uname(u)+t(' is free',' serbest'),1.6);SND.chest()}break;
    case'run':if(u)float(u,t('runs','koşuyor'),'#fff',13);break;
    case'over':break}}
  sync();hud()}
/** How one moves when one does this. */
const BOWS=/mirna|hunter|skarch|raidbow|crossbow|slinger|civata/;
const deedOf=(u,s)=>!s?'hit':(s.to==='one'||s.to==='cone'||s.to==='ball'||s.to==='line')&&(s.far||(s.r||1)>2&&(!s.k||s.k==='phys'))&&BOWS.test(figOf(u)+(u.cls||''))?'bow':(s.to==='one'&&((s.r||1)<2||s.rush))||s.to==='ring'&&!s.ally&&(!s.k||s.k==='phys')||s.to==='cone'&&!s.k?'hit':'cast';

// ---------------------------------------------------------------- what the bars say
const skIcon=k=>{const s=SK[k];return s.item===1?/bomb/.test(k)?'bomb':/cold/.test(k)?'snow':(/wind|star/.test(k)?'scroll':'flask'):s.i||{sword:'sword',dagger:'knife',bolt:'flame',staff:'leaf',axe:'arc',bow:'line',dash:'dash',help:'hand'}[k]||'sword'};
function info(k,who){const s=SK[k],u=who||mine(),o=[],rk=u&&u.rk&&u.rk[k]||0;if(s.d){const m=u?u.mul-1:0;o.push((s.x?s.x+'× ':'')+(s.d[0]+(s.item?(B&&B.S?B.S.tier:0):m+rk))+'d'+s.d[1]+(s.item?'':u?'+'+u.plus:''))}if(s.heal)o.push(t('heals ','iyileştirir ')+(s.heal[0]+(u&&!s.item?u.mul-1+rk:0))+'d'+s.heal[1]);if(s.tmp)o.push(t('shield ','kalkan ')+(s.tmp[0]+(u?u.mul-1+rk:0))+'d'+s.tmp[1]);if(s.drain)o.push(t('drinks life','can emer'));if(s.sum)o.push(t('calls ','çağırır: ')+L(WHO[s.sum]||['','']));if(s.shift&&k!=='unform')o.push(t('another body','başka bir beden'));if(s.pull)o.push(t('pulls ','çeker ')+s.pull);if(s.swap)o.push(t('changes places','yer değiştirir'));if(s.clean)o.push(t('washes away harm','kötü etkileri siler'));if(s.taunt)o.push(t('draws them to you','üstüne çeker'));if(s.back)o.push(t('more from behind','arkadan daha çok'));if(s.r>1)o.push(t('range ','menzil ')+s.r);else if(s.to==='one')o.push(t('adjacent','bitişik'));if(s.to==='cone')o.push(t('a fan ahead','önünde yelpaze'));if(s.to==='line')o.push(t('a straight line','düz çizgi'));if(s.to==='ring')o.push(t('all around','çepeçevre'));if(s.st)o.push(Object.keys(s.st).map(c=>L(STN[c])).join(', '));if(s.me)o.push(Object.keys(s.me).map(c=>L(STN[c])).join(', '));if(s.push)o.push(t('shoves ','iter ')+s.push);if(s.q)o.push(t('quick','çabuk'));if(s.cd)o.push(t('rest ','bekleme ')+(s.cd-(rk>1?1:0)));return'<b>'+L(s.n)+'</b> · '+o.join(' · ')}
let hk='';
function hud(){if(!B){hk='';return}if(A)return hudAct();const S=B.S,u=mine(),busy=B.busy;
  const oi=S.order.indexOf(S.cur),order=S.order.slice(oi).concat(S.order.slice(0,oi)).map(byId).filter(q=>q&&!q.gone&&!q.thing).slice(0,innerWidth>700?9:5);
  const ord=order.map((q,i)=>'<i class="'+(q.side?'f':'')+(i===0?' on':'')+'"><u style="background-image:url('+face(figOf(q))+')"></u><em><s style="width:'+Math.max(0,UV(q).hp/q.max*100)+'%"></s></em></i>').join('');
  const th='<div id="goal" class="p"><b>'+titleOf()+'</b>'+(B.S.duel?'':goalText(B.b,B.k))+' · '+t('round ','tur ')+S.round+'</div><div id="order">'+ord+'</div><button class="sq" data-a="cam">'+svg(opt.cam?'eye':'cam')+'</button><button class="sq" data-a="fast">'+svg(opt.fast?'fast':'slow')+'</button><button class="sq" data-a="menu">'+svg('pause')+'</button>';
  let bh='';const sel=B.sel,w=B.info&&byId(B.info);
  if(w&&!w.gone){const f=R0.F[w.kind];bh+='<div id="tip" class="p"><b>'+uname(w)+'</b> · '+Math.max(0,w.hp)+'/'+w.max+' · '+t('guard ','zırh ')+w.ac+' · '+t('step ','adım ')+w.spd+(Object.keys(w.st).length?' · '+Object.keys(w.st).map(c=>L(STN[c]||[c,c])).join(', '):'')+'</div>'}
  else if(sel)bh+='<div id="tip" class="p">'+info(sel)+'</div>';
  if(u&&!busy){bh+='<div id="mid"'+(B.aim?' class="aim"':'')+'>'+(B.aim?'<button data-a="no">'+svg('x')+'<span>'+t('Back','Vazgeç')+'</span></button>':'')+'<div id="who" class="p"><b>'+uname(u)+'</b><span class="bar"><i style="width:'+u.hp/u.max*100+'%"></i>'+(u.tmp>0?'<s style="width:'+Math.min(100,u.tmp/u.max*100)+'%"></s>':'')+'</span><span>'+u.hp+'/'+u.max+(u.tmp>0?' +'+u.tmp:'')+'</span><span>'+t('step ','adım ')+Math.floor(u.mv)+'</span><span class="gem'+(u.act?'':' no')+'"></span><span class="gem q'+(u.bon?'':' no')+'"></span></div>'+(B.aim?'<button class="ok" data-a="ok">'+svg('end','green')+'<span>'+t('Do it','Yap')+'</span></button>':'<button class="end" data-a="end">'+svg('hour')+'<span>'+t('End turn','Turu bitir')+'</span></button>')+'</div>';
    const list=u.sk.slice();if(!u.form)list.push('hop','nudge');list.push('dash','slip');if(S.u.some(q=>q.hero&&q.down&&R0.gap(u,q)<=1))list.push('help');if(!S.duel)for(const k of R0.BAG)if(S.bag[k]>0)list.push(k);
    bh+='<div id="acts">'+list.map(k=>{const s=SK[k],ok=R0.ready(S,u,k),cd=u.cd[k]||0;return'<button data-s="'+k+'" class="'+(ok?'':'no ')+(sel===k?'on ':'')+(s.q?'q':'')+'">'+skSign(k)+'<span>'+L(s.n)+'</span>'+(s.item?'<b>'+S.bag[k]+'</b>':cd?'<b>'+cd+'</b>':'')+'</button>'}).join('');
    for(const[x,y,c]of R0.handy(S,u))bh+='<button class="ok" data-g="'+x+','+y+'">'+svg(c==='l'?'lever':'hand','light')+'<span>'+(c==='C'?t('Open','Aç'):c==='l'?t('Pull','Çek'):c==='K'?t('Take','Al'):t('Free','Kurtar'))+'</span></button>';
    bh+='</div>'}
  const key=th+bh;if(key===hk)return;hk=key;const sc=$('acts')?$('acts').scrollLeft:0;top0.innerHTML=th;bot.innerHTML=bh;if($('acts'))$('acts').scrollLeft=sc}
function press(e){const b=e.target.closest('button');if(!b)return;wake();const d=b.dataset;
  if(d.a==='menu'){pauseMenu();return}if(d.a==='fast'){opt.fast=opt.fast?0:1;saveOpt();hk='';hud();return}if(d.a==='cam'){opt.cam=opt.cam?0:1;saveOpt();if(B){boardKey='';B.shape='';if(opt.cam)around(B.b.look,B.S.w,B.S.h);fit(B.S.w,B.S.h);remesh();lookAt(R0.cur(B.S)||B.S.u[0],1);hk='';hud()}return}
  if(!B||A)return;const u=mine();if(!u||B.busy)return;
  if(d.a==='end')endTurn();else if(d.a==='ok')confirmAim();else if(d.a==='no'){B.sel=B.aim=null;hud()}
  else if(d.g){const[x,y]=d.g.split(',').map(Number);doIt({grab:[x,y]})}
  else if(d.s){const k=d.s,s=SK[k];SND.tap();B.info=null;if(k===B.sel){if(B.aim)return confirmAim();B.sel=null;hud();return}B.sel=k;B.aim=null;if(!R0.ready(B.S,u,k)){hud();return}
    if(s.run)return doIt({k,x:u.x,y:u.y});if(s.to==='self'||s.to==='ring')B.aim={x:u.x,y:u.y,l:R0.shape(B.S,u,k,u.x,u.y),from:null};hud()}}
top0.addEventListener('click',press);bot.addEventListener('click',press);
function confirmAim(){const a=B.aim,k=B.sel;if(!a||!k)return;doIt({mv:a.from,k,x:a.x,y:a.y})}
/** Where one would have to stand to do [k] at x, y: nowhere to go if it can be done from here. */
function stand(u,k,x,y){if(R0.can(B.S,u,k,x,y))return{from:null};const s=SK[k];if(s.to==='cone'||s.to==='line')return null;const o=R0.reach(B.S,u);let best=null;for(const i in o){const p=o[i];if(p.free!==1&&p.free!==2)continue;if(R0.can(B.S,u,k,x,y,p.x,p.y)&&(!best||p.c<best.c))best=p}return best&&{from:[best.x,best.y]}}
function setAim(u,k,x,y){const s=SK[k],q=stand(u,k,x,y);if(!q)return false;const me=q.from?{...u,x:q.from[0],y:q.from[1]}:u;B.sel=k;B.info=null;B.aim={x,y,from:q.from,l:s.to==='one'||s.to==='ally'||s.to==='cell'?[[x,y]]:R0.shape(B.S,me,k,x,y)};SND.tap();hud();return true}
function hitChance(u,v,from){const me=from?{...u,x:from[0],y:from[1]}:u;const far=R0.gap(me,v)>1,ac=v.ac+(v.st.guard?3:0)+(far&&R0.half(B.S,me,v)?2:0);let p=clamp((21-(ac-u.hit-(u.st.bless?2:0)))/20,.05,.95);const adv=(v.st.stun||v.st.root||v.st.blind||u.st.hide?1:0)-(u.st.blind||u.st.fear?1:0);return adv>0?1-(1-p)**2:adv<0?p*p:p}
function tapCell(cx,cy){const S=B.S,u=mine(),w=R0.who(S,cx,cy);
  if(!u||B.busy){B.info=w&&!w.thing?w.id:null;hud();return}
  const k=B.sel,a=B.aim;
  if(a&&k){const same=a.x===cx&&a.y===cy||w&&R0.who(S,a.x,a.y)===w;if(same)return confirmAim()}
  if(k&&R0.ready(S,u,k)){const s=SK[k],x=w&&(s.to==='one'||s.to==='ally')?w.x:cx,y=w&&(s.to==='one'||s.to==='ally')?w.y:cy;
    if(s.to==='self'||s.to==='ring'){if(a&&a.l.some(q=>q[0]===cx&&q[1]===cy))return confirmAim();B.sel=B.aim=null;hud();return}
    if(setAim(u,k,x,y))return;B.sel=B.aim=null}
  if(w&&w!==u&&!w.gone){if(w.side!==u.side&&!w.down){const basic=u.sk[0];if(R0.ready(S,u,basic)&&setAim(u,basic,w.x,w.y))return}B.info=w.id;B.sel=B.aim=null;hud();return}
  if(w===u){B.info=u.id;B.sel=B.aim=null;hud();return}
  const o=R0.reach(S,u),p=o[R0.id(S,cx,cy)];B.sel=B.aim=null;B.info=null;if(p&&p.free){SND.tap();doIt({walk:[cx,cy]})}else hud()}

// ---------------------------------------------------------------- the board, every frame
const plate=()=>Land.T.plate(),edge=()=>Land.T.edge(),ring=()=>Land.T.ring();
const scaleOf=u=>u.z>1?(Mini.mesh(figOf(u)).h<1.25?1.9:1.35):1.26;
let reachKey='',reachO=null,aimKey='',aimO=[];
function drawBoard(dt){const S=B.S,V=B.V,K=LOOK[B.b.look]||LOOK.ruin,u=mine(),SH=opt.cam||A;
  if(SH){view.shake=Math.max(0,view.shake-dt*2.4);const f=A?A.me:byId(B.focus)||S.u[0];if(A){const p=A.at(f);shoulder([p[0],0,p[1]],dt,null,{k:14,off:.5,up:1.25,dist:sh.dist})}else{const p=center(f);if(B.yawTo!=null&&!(sh.free>0)){const d=turn(B.yawTo-sh.yaw);sh.yaw+=d*Math.min(1,dt*3);if(Math.abs(d)<.02)B.yawTo=null}sh.free=Math.max(0,(sh.free||0)-dt);shoulder([p[0],p[1]*.5,p[2]],dt,null,{k:5,off:.55,up:f.z>1?1.7:1.3,dist:sh.dist*(f.z>1?1.4:1)})}}else place(dt);
  const lights=[];for(const i in V.sf)if(V.sf[i]==='fire'&&lights.length<8){const x=+i%S.w,y=+i/S.w|0;lights.push([wx(x),.6,wz(y),2.6,0xff8a30,1.4+Math.sin(clockT*9+x)*.2])}
  for(const[x,z]of[[-S.w/2,-S.h/2],[S.w/2,-S.h/2],[-S.w/2,S.h/2],[S.w/2,S.h/2]])lights.push([x,1.4,z,6,K.li,.9+Math.sin(clockT*7+x*3+z)*.08]);
  for(const q of B.flash)lights.length<12&&lights.push([wx(q.x),.6,wz(q.y),2,q.c,1.2*(1-q.t/q.d)]);
  if(SH){const a=airOf(B.b.look);G3.begin(cam,{...a,shade:12,at:[(sh.x*2+cam.x)/3-Math.sin(sh.yaw)*2.5,0,(sh.z*2+cam.z)/3-Math.cos(sh.yaw)*2.5],time:clockT,lights})}else G3.begin(cam,{sun:[.55,.85,.4],sunC:K.sun,power:K.pow,sky:[0x1a1210,0x2a1c14,0x0c0806],amb:K.amb,ambK:1.05,fog:[0x140c08,.008],far:80,shade:Math.max(S.w,S.h)*.62+1,at:[0,0,0],time:clockT,lights});
  if(board)G3.put(board,0,0,0);
  if(SH&&B.woods){const f=A?A.me:byId(B.focus)||S.u[0],p=A?A.at(f):[center(f)[0],center(f)[2]];Land.drawWoods(B.woods,cam.x,cam.z,p[0],p[1],dt)}
  // the walls between the eye and the room are not drawn
  if(SH&&B.walls){const a=S.w/2-.4,b=S.h/2-.4;[cam.z>-b,cam.z<b,cam.x>-a,cam.x<a].forEach((v,i)=>v&&B.walls[i].n&&G3.put(B.walls[i],0,0,0))}
  // the table under the board
  if(!tableM){const m=new Mesh();m.ink(0x4a2e1c,WOOD).push().move(0,-.85,0).box(44,.5,44).pop();for(let i=-7;i<8;i++)m.ink(0x2a1a10,WOOD).push().move(i*2.6,-.59,0).box(.05,.01,44).pop();tableM=m.done()}
  if(SH)G3.put(around(B.b.look,S.w,S.h),0,0,0);else G3.put(tableM,0,0,0);
  if(!SH)for(const[x,z,i]of[[-S.w/2-.9,-S.h/2-.6,0],[S.w/2+.9,-S.h/2-.4,1],[S.w/2+1,S.h/2+.5,2]]){G3.put(Land.T.candle(),x,-.6,z,0,.9);G3.put(Land.T.flame(),x,.32,z,0,.42+.05*Math.sin(clockT*11+i*2),0xffb040,1)}
  // what stands on the squares
  for(let y=0;y<S.h;y++)for(let x=0;x<S.w;x++){const c=V.c[y*S.w+x];if(!'BCclmKD'.includes(c))continue;const mesh=c==='D'?Land.T.D(K.w):Land.T[c]();G3.put(mesh,wx(x),c==='K'?Math.sin(clockT*3)*.03:0,wz(y),c==='D'&&(V.c[y*S.w+x-1]==='D'||V.c[y*S.w+x+1]==='D'||V.c[y*S.w+x-1]==='#'||V.c[y*S.w+x+1]==='#')?0:c==='D'?PI/2:0)}
  for(const i in V.sf){const k=V.sf[i],x=+i%S.w,y=+i/S.w|0,h=HI(V.c[i]),X0=wx(x),Z0=wz(y);
    if(k==='fire'){for(let j=0;j<3;j++){const s=.5+.2*Math.sin(clockT*(9+j*2)+x*3+j*2.1+y);G3.put(Land.T.flame(),X0+Math.cos(j*2.1+x)*.22,h+.02,Z0+Math.sin(j*2.1+y)*.22,clockT+j,s,j?0xff7a20:0xffc040,1)}if(Math.random()<dt*2)Bits.add(X0,h+.3,Z0,{c:0xffb040,v:.2,vy:1.2,g:-1,s:.02,l:.7})}
    else if(k==='smoke'){for(let j=0;j<4;j++){const a=clockT*.4+j*1.7+x;G3.put(Land.T.ball(),X0+Math.cos(a)*.22,h+.35+j*.12,Z0+Math.sin(a*1.3)*.2,0,.17,0x6a6a72,.15)}}
    else if(Land.T[k]){G3.put(Land.T[k](),X0,h+.01,Z0,(x*7+y*3)%4*PI/2)}}
  for(const q of V.tl)for(const[x,y]of q.l)G3.put(edge(),wx(x),hAt(x,y)+.05,wz(y),0,1,0xff3a20,.7+.3*Math.sin(clockT*7));
  for(const q of B.flash){q.t+=dt;G3.put(plate(),wx(q.x),hAt(q.x,q.y)+.03+q.t*.2,wz(q.y),0,1-q.t/q.d*.8,q.c,.3)}B.flash=B.flash.filter(q=>q.t<q.d);
  for(const q of B.bolts){q.t+=dt;const k=clamp(q.t/q.d,0,1);for(let j=0;j<5;j++){const m=clamp(k-j*.05,0,1);G3.put(Land.T.ball(),mix(q.a[0],q.b[0],m),mix(q.a[1],q.b[1],m)+Math.sin(m*PI)*.35,mix(q.a[2],q.b[2],m),0,.09-j*.014,q.c,1)}}B.bolts=B.bolts.filter(q=>q.t<q.d);
  // where one may go, and what a deed would cover
  if(u&&!B.busy&&!A){const k=B.sel;
    if(!k){const key=u.id+':'+u.x+','+u.y+','+u.mv+','+S.round;if(key!==reachKey){reachKey=key;reachO=R0.reach(S,u)}for(const i in reachO){const p=reachO[i];if(!p.free||p.x===u.x&&p.y===u.y)continue;G3.put(edge(),wx(p.x),HI(V.c[i])+.02,wz(p.y),0,.92,0x4aa8ff,.42)}
      for(const q of S.u)if(!q.gone&&q.side!==u.side&&!q.down&&R0.ready(S,u,u.sk[0])&&R0.can(S,u,u.sk[0],q.x,q.y)){const p=center(q);G3.put(ring(),p[0],p[1]+.09,p[2],0,q.z*1.02,0xff4a30,.5)}}
    else if(R0.ready(S,u,k)){const s=SK[k],key=u.id+k+u.x+','+u.y+','+S.round+u.mv;if(key!==aimKey){aimKey=key;aimO=[];if(s.to==='one'||s.to==='ally'){for(const q of S.u)if(!q.gone&&(s.to==='ally'?q.side===u.side:q.side!==u.side)){const st=stand(u,k,q.x,q.y);if(st)aimO.push({u:q,far:!!st.from,from:st.from})}}else if(s.to==='ball'||s.to==='cell'){for(let y=0;y<S.h;y++)for(let x=0;x<S.w;x++)if(R0.can(S,u,k,x,y))aimO.push({x,y})}}
      for(const q of aimO){if(q.u){const p=center(q.u);G3.put(ring(),p[0],p[1]+.09,p[2],0,q.u.z*1.05,s.to==='ally'?0x60f080:q.far?0xc08030:0xff4a30,.75)}else G3.put(edge(),wx(q.x),hAt(q.x,q.y)+.02,wz(q.y),0,.9,0xd8a040,.3)}}
    if(B.aim){for(const[x,y]of B.aim.l)G3.put(plate(),wx(x),hAt(x,y)+.025,wz(y),0,.9,s0(B.sel),.45+.2*Math.sin(clockT*6));if(B.aim.from)G3.put(ring(),wx(B.aim.from[0]),hAt(...B.aim.from)+.09,wz(B.aim.from[1]),0,1,0x60c0ff,.8)}}
  // the figures
  const st=Mini.stand(),cur=A?A.me.id:S.cur;
  for(const q of S.u){const v=UV(q);if(v.gone||v.show<=0)continue;const p=A?[...A.at(q),0]:center(q),z=q.z,sc=scaleOf(q),show=v.show,tint=v.flash>0?0xff8070:q.st.hide?0x6a7aa0:v.down?0x7a6a6a:q.caged?0x9a9aa8:0xffffff;v.flash=Math.max(0,v.flash-dt*4);if(A){p[2]=p[1];p[1]=hAt(clamp(v.x,0,S.w-1),clamp(v.y,0,S.h-1))+v.lift}if(v.an){v.an.t+=dt*(opt.fast&&!A?2:1);if(v.an.t>=v.an.d)v.an=null}const g=v.down||v.fall?Mini.mesh(figOf(q)):figure(figOf(q),v);if(SH&&!v.down){const c=Math.hypot(p[0]-cam.x,p[2]-cam.z);if(c<.75*z)continue}
    const rim=q.hero?0x2aa4ae:q.side?0xc8402a:0xdce8f2,glow=q.id===cur?.3+.2*Math.sin(clockT*5):0;
    if(!q.thing&&!(SH&&A)){G3.put(st[0],p[0],p[1],p[2],0,z*show,rim,glow);G3.put(st[1],p[0],p[1],p[2],0,z*show)}
    if(q.id===cur)G3.put(ring(),p[0],p[1]+.02,p[2],0,z*(A?.82:1.12)+Math.sin(clockT*5)*.04,0xffd060,A?.45:.9);
    const bob=q.fly?.18+Math.sin(clockT*3+q.id)*.07:Math.sin(clockT*1.8+q.id*2)*.006;
    if(v.down||v.fall){const k=v.down?1:v.fall,st2=G3.st;st2.m=[1,0,0,0,0,1,0,0,0,0,1,0];st2.s.length=0;st2.move(p[0],p[1]+.1,p[2]).ry(v.face).rx(-k*PI/2*.94).size(sc*show);G3.draw(g,tint)}
    else if(v.spin>0){const st2=G3.st;st2.m=[1,0,0,0,0,1,0,0,0,0,1,0];st2.s.length=0;st2.move(p[0],p[1]+.45,p[2]).ry(v.face).rx(v.spin*TAU).move(0,-.45,0).size(sc*.92);G3.draw(g,tint)}
    else G3.put(g,p[0],p[1]+(q.thing?0:.06)+bob,p[2],v.face,sc*show,tint,v.flash*.5+(q.thing?0:.09));
    if(q.caged)for(let j=0;j<8;j++){const a=j*PI/4;G3.put(Land.T.rod(),p[0]+Math.cos(a)*.42,p[1],p[2]+Math.sin(a)*.42,0,.022,0x6a6a74,0);G3.st.m=[.022,0,0,p[0]+Math.cos(a)*.42,0,1.2,0,p[1],0,0,.022,p[2]+Math.sin(a)*.42];G3.draw(Land.T.rod(),0x8a8a94,.2)}
    if(S.took===q.id)G3.put(Land.T.K(),p[0],p[1]+g.h*sc+.1,p[2],clockT,.35)}
  if(A)drawAct();drawDie(dt);
  Bits.step(dt,(x,z)=>0);Bits.draw();drawSpeaker();
  G3.end(SH?{tilt:[.5,1,1,0],dark:.75,bloom:.9}:{tilt:[.5,.55,.42,.5],dark:.85,bloom:.9});
  drawMarks(dt,u)}
/** The die of twenty, rolling before the eye. */
function drawDie(dt){if(!die)return;const d=die;d.t+=dt*(opt.fast&&!d.big?1.8:1);if(!d.big&&d.t>d.d+.35)die=null;else{const f=G3.f,y=cam.yaw,rx=[Math.cos(y),0,-Math.sin(y)],up=[rx[1]*f[2]-rx[2]*f[1],rx[2]*f[0]-rx[0]*f[2],rx[0]*f[1]-rx[1]*f[0]],as=innerWidth/innerHeight,fv=cam.fov*(as<1?1.18:1),ty=Math.tan(fv/2),D=d.big?.8:3,k=clamp(d.t/(d.d*.72),0,1),e=1-(1-k)**3,s=ty*D*(as<1?.085:.13)*(d.big?as<1?2.6:2.3:1),a=ty*as*D*mix(1.4,d.big?as<1?0:.42:.55,e),b=ty*D*((d.big?as<1?-.1:.36:-.12)-Math.abs(Math.sin(k*PI*3))*(1-k)*.5);
      const o=[cam.x,cam.y,cam.z].map((c,i)=>c+f[i]*D+rx[i]*a+up[i]*b),P=Die.pose(d.n,[-f[0],-f[1],-f[2]],up),A=(1-e)*11,[ax,ay,az]=d.ax,c=Math.cos(A),n=Math.sin(A),C=1-c,Rm=[c+ax*ax*C,ax*ay*C-az*n,ax*az*C+ay*n,ay*ax*C+az*n,c+ay*ay*C,ay*az*C-ax*n,az*ax*C-ay*n,az*ay*C+ax*n,c+az*az*C],M=[];
      for(let r=0;r<3;r++){for(let j=0;j<3;j++)M.push((Rm[r*3]*P[j]+Rm[r*3+1]*P[3+j]+Rm[r*3+2]*P[6+j])*s);M.push(o[r])}const mesh=Die.mesh();G3.raw(mesh,M,0xffffff,d.t>d.d*.72?(d.crit?.45:.15):.1,mesh.r*s);d.at=o;d.s=s}}
function dieText(){const d=die;if(d&&d.at&&d.txt&&d.t>d.d*.72){const s=G3.spot(...d.at);if(s){const r=d.s/s[2]*innerHeight;text(d.txt,s[0],s[1]+r*1.1+14,d.ok?'#90f090':'#ff8a70',15);if(d.adv)text(d.adv>0?t('advantage','avantaj'):t('disadvantage','dezavantaj'),s[0],s[1]-r*1.1-10,'#ffd880',11)}}}
let tableM=null;
const s0=k=>{const s=SK[k];return s.ally||s.to==='ally'||s.heal?0x50e080:s.k==='fire'?0xff7a20:s.k==='ice'?0x70c8ff:s.k==='poison'?0x70d040:0xffa040};
let DPR=1;
/** Health bars, numbers and words, laid over the picture. */
function drawMarks(dt,u){X.clearRect(0,0,fx.width,fx.height);if(!veil.hidden)return;const S=B.S;
  for(const q of S.u){const v=UV(q);if(v.gone||v.show<.6||q.caged&&q.thing)continue;const p=A?[A.at(q)[0],v.lift,A.at(q)[1]]:center(q),h=Mini.mesh(figOf(q)).h*scaleOf(q),s=G3.spot(p[0],p[1]+h+.14,p[2]);if(!s||A&&q===A.me)continue;const w=Math.min(46,Math.max(22,330/s[2]))*(q.z>1?1.7:1)*(q.boss?1.2:1),x=s[0]-w/2,y=s[1];
    if(q.hp<q.max||q.id===S.cur||q.boss||q.npc||B.sel){X.fillStyle='#000a';X.fillRect((x-1)*DPR,(y-1)*DPR,(w+2)*DPR,6*DPR);X.fillStyle=q.side?'#e04838':q.hero?'#58c858':'#48a0e8';X.fillRect(x*DPR,y*DPR,w*Math.max(0,v.hp/q.max)*DPR,4*DPR);if(q.tmp>0){X.fillStyle='#8ac4ff';X.fillRect(x*DPR,(y-2)*DPR,w*Math.min(1,q.tmp/q.max)*DPR,2*DPR)}}
    const st=Object.keys(q.st);st.forEach((c,i)=>{X.fillStyle=STC[c]||'#fff';X.beginPath();X.arc((s[0]+(i-(st.length-1)/2)*9)*DPR,(y-7)*DPR,3.4*DPR,0,TAU);X.fill();X.strokeStyle='#000';X.lineWidth=DPR;X.stroke()});
    if(u&&!B.busy&&q.side!==u.side&&!q.down){const k=B.sel||u.sk[0],sk=SK[k];if(sk.hit&&(sk.to==='one'?R0.ready(S,u,k)&&(B.sel||B.aim)&&(R0.can(S,u,k,q.x,q.y)||B.aim&&R0.who(S,B.aim.x,B.aim.y)===q):B.aim&&B.aim.l.some(([a,b])=>R0.who(S,a,b)===q)))text(Math.round(hitChance(u,q,B.aim&&B.aim.from)*100)+'%',s[0],y-(st.length?20:12),'#ffe080',13)}}
  for(const f of B.floats){f.t+=dt;const s=G3.spot(f.x,f.y+f.t*.6,f.z);if(s){X.globalAlpha=clamp(2.6-f.t*2.2,0,1);text(f.s,s[0],s[1],f.c,f.sz*(f.t<.15?1+(.15-f.t)*3:1));X.globalAlpha=1}}B.floats=B.floats.filter(f=>f.t<1.2);
  dieText()}

// ---------------------------------------------------------------- after the fight
function finish(){const S=B.S,k=B.k,b=B.b,won=S.over===1,o=B.o;if(A)endAct();B.busy=true;hud();bot.innerHTML='';hk='';if(o.end)return o.end(S,won);delete G.fight;
  if(!won){save();SND.lose();panel('<div class="card pap"><h2>'+t('The party has fallen','Ekip yenildi')+'</h2><p>'+t('Catch your breath, change something, and try again.','Bir soluk al, bir şeyleri değiştir, yeniden dene.')+'</p><div class="row"><button class="btn go" data-k="again">'+t('Again','Yeniden')+'</button><button class="btn" data-k="map">'+t('Step back','Geri çekil')+'</button></div></div>',{again:()=>begin(k,o),map:()=>{leave();o.side?o.side():toMap()}});return}
  SND.win();const first=o.side?!G.flags[k+'won']:true,n=o.side?TIERN[b.tier]:G.n,gold=Math.round((30+b.tier*18+(S.dead||0)*(3+b.tier))*goldUp()),loot=S.found.concat(first?S.loot:[]),xp=Math.round((100+20*n)*(o.side?first?.62:.15:1)),dust=1+(b.tier>>1)+(S.u.some(u=>u.boss)?2:0);G.bag={...S.bag};G.gold+=gold;G.dust+=dust;loot.forEach(give);const wasLv=level();G.xp+=xp;if(!o.side){G.todo=k;delete G.asked;G.at=null}
  let last=false,T=null;if(o.side)G.flags[k+'won']=1;else{T=TALE[k];if(T.flag)G.flags[T.flag]=1;G.path[G.n]=k;last=G.n===RD.length-1;G.n++;if(last){G.end=1;G.n=RD.length-1}}const before=roster().length;freshHeroes();const up=level()>wasLv;for(const id of G.party)if(id!=='sen')hero(id).bond=Math.min(100,(hero(id).bond??25)+2);if(up)G.insp=Math.min(5,G.insp+1);save();void before;
  panel('<div class="card pap"><h2>'+t('Victory','Zafer')+'</h2><div class="stats"><span>'+svg('star')+' +'+xp+'</span><span>'+svg('coin')+' +'+gold+'</span><span>'+svg('dust','fire')+' +'+dust+'</span></div>'+loot.map(g=>'<div class="it">'+(SK[g]?.item?skSign(g):itSign(g))+'<div>'+(SK[g]?.item?'<b>'+gname(g)+'</b>':itName(g))+'<small>'+gdesc(g)+'</small></div></div>').join('')+(up?'<h2 style="margin-top:8px">'+t('Level ','Seviye ')+level()+'</h2>':'')+'<div class="row"><button class="btn go" data-k="on">'+t('Go on','Devam')+'</button></div></div>',{on:()=>{shut();if(o.side){leave();return o.side()}const after=()=>{delete G.todo;delete G.asked;save();if(last)return epilogue();leave();if(needsPick())partyUI(toMap);else{toMap();save()}};const A1=T.ask,post=()=>talk(T.post,after);A1?ask(A1,()=>{G.asked=1;save();post()}):post()}})}
/** A side road: the fight, then whatever [back] returns to. A friend's own road and a recruit's both tell their end there. */
function sideFight(k,back){begin(k,{side:back})}
function leave(keep){cancel();if(!keep&&B&&G&&G.fight&&!B.S.over){delete G.fight;save()}speaker=null;if(A)endAct();if(B&&B.walls)B.walls.forEach(drop);B=null;die=null;top0.hidden=bot.hidden=true;hk='';X.clearRect(0,0,fx.width,fx.height);Bits.l.length=0;Mini.forget(k=>G&&G.party&&G.party.includes(k)||k==='sen')}
function epilogue(){leave();mapZ=mapAt(RD.length-1);const l=AFTER.filter(([f])=>!f||(f[0]==='!'?!G.flags[f.slice(1)]:G.flags[f])).map(([f,en,tr])=>['',en,tr]);save();talk(l,()=>panel('<div class="card pap"><h1>'+t('The End','Son')+'</h1><p>'+t('The Ember Crown','Köz Tacı')+'</p><div class="row"><button class="btn go" data-k="t">'+t('Menu','Menü')+'</button></div></div>',{t:title}))}

// ---------------------------------------------------------------- between fights
function toMap(){leave();if(G)G.at=null;Z=null;stage=null;shut();if(!G)return title();freshHeroes();mapZ=mapAt(G.n);warmQ.length=0;warm(G.party);const s=RD[G.n],c=chapter(G.n);top0.hidden=false;hk='';drop(board);board=null;boardKey='';
  top0.innerHTML='<div id="goal" class="p"><b>'+L(CH[c])+'</b>'+t('Chapter ','Bölüm ')+(c+1)+' · '+svg('coin')+G.gold+' · '+t('level ','seviye ')+level()+'</div><div style="flex:1;pointer-events:none"></div><button class="sq" data-a="menu">'+svg('pause')+'</button>';
  bot.hidden=false;const need=needsPick(),hot=G.join.concat(roster()).some(id=>id!=='sen'&&TALKS[id]&&marks({guest:id}));
  bot.innerHTML='<div id="acts"><button data-m="camp">'+svg('tent')+'<span>'+t('Camp','Kamp')+'</span>'+(hot?'<i class="dot"></i>':'')+'</button><button data-m="zone">'+svg('lamp')+'<span>'+t('Villages','Köyler')+'</span>'+(G.flags['z'+c]?'':'<i class="dot"></i>')+'</button><button data-m="party" class="'+(need?'on':'')+'">'+svg('hood')+'<span>'+t('Party','Ekip')+'</span>'+(need?'<i class="dot"></i>':'')+'</button><button data-m="shop">'+svg('bag')+'<span>'+t('Pedlar','Çerçi')+'</span></button></div><div class="row" style="margin:0">'+(G.end?'<button class="btn go" data-m="end">'+t('The ending','Son')+'</button>':s.map(k=>'<button class="btn go" data-m="go" data-k="'+k+'">'+L(TALE[k].n)+'<small>'+(s.length>1?t('choose this way','bu yolu seç'):t('set out','yola çık'))+'</small></button>').join(''))+'</div>'}
bot.addEventListener('click',e=>{const b=e.target.closest('[data-m]');if(!b||B||Z)return;wake();SND.tap();const m=b.dataset.m;if(m==='camp')enterCamp();else if(m==='party')partyUI(toMap);else if(m==='zone')places();else if(m==='shop')shop(toMap);else if(m==='end')epilogue();else enter(b.dataset.k)});
/** The villages one has come to so far. */
function places(){const c=chapter(G.n);if(!c)return enterZone(0);panel('<div class="card pap"><h2>'+t('Where to?','Nereye?')+'</h2><div class="scroll"><div class="chips" style="flex-direction:column">'+ZONES.slice(0,c+1).map((z,i)=>'<button class="btn'+(i===c?' go':'')+'" data-k="z" data-v="'+i+'">'+L(z.n)+'</button>').reverse().join('')+'</div></div><div class="row"><button class="btn" data-k="b">'+t('Back','Geri')+'</button></div></div>',{z:i=>{shut();enterZone(+i)},b:shut})}
function enter(k){if(G.n===RD.length-1)k=G.flags.fire?'crown':'dragon';top0.hidden=bot.hidden=true;X.clearRect(0,0,fx.width,fx.height);{const b=BOARDS[k],l=b.looks||{};warmQ.length=0;warm([...new Set([...G.party,...Object.keys(b.u||{}).map(c=>l[c]||b.u[c])])].filter(q=>Mini.body(q)));G.party.forEach(face)}const T=TALE[k];
  talk(T.pre,()=>panel('<div class="card pap"><h2>'+L(T.n)+'</h2><p>'+goalText(BOARDS[k],k)+'</p><div class="basics">'+G.party.map(id=>'<i class="mug" style="background-image:url('+face(id)+')"></i>').join('')+'</div><div class="row"><button class="btn go" data-k="f">'+svg('swords','light')+t('Fight','Savaş')+'</button><button class="btn" data-k="c">'+t('Party','Ekip')+'</button><button class="btn" data-k="b">'+t('Back','Geri')+'</button></div><div class="chips" style="margin-top:8px"><button class="chip'+(G.style?'':' on')+'" data-k="st" data-v="0">'+svg('d20')+t('Turn by turn','Sıra sıra')+'</button><button class="chip'+(G.style?' on':'')+'" data-k="st" data-v="1">'+svg('dash')+t('Live, over the shoulder','Canlı, omuz arkası')+'</button></div></div>',{st:v=>{G.style=+v;save();for(const c of veil.querySelectorAll('[data-k=st]'))c.classList.toggle('on',c.dataset.v===v)},f:()=>{const E=EVE[k];let mod={};if(!E||G.flags['e_'+k])return begin(k);shut();const D={};for(const n in E)D[n]={...E[n],fx:E[n].fx?{xp:E[n].fx.xp}:null};const pickt={};for(const n in E)pickt[n]=E[n].fx;scene(D,()=>{G.flags['e_'+k]=1;mod=pickt[scene.at]||{};begin(k,{mod})})},c:()=>partyUI(()=>enter(k)),b:toMap}))}
// ---------------------------------------------------------------- title and pause
function title(){leave(1);Z=null;stage=null;G=load();mapZ=G?mapAt(G.n):-4;top0.hidden=bot.hidden=true;
  const main=()=>panel('<div class="card pap"><h1>'+t('Ember Crown','Köz Tacı')+'</h1><p>'+t('Seven hearths are going out.','Yedi ocak sönüyor.')+'</p><div class="scroll"><div class="modes">'+(G?'<button class="big" data-k="go">'+svg('crown','light')+'<span>'+t('Go on','Devam et')+'<small>'+L(TALE[G.fight?G.fight.k:RD[G.n][0]]?.n||SIDEN[G.fight.k])+' · '+t('level ','seviye ')+level()+'</small></span></button>':'<button class="big" data-k="new">'+svg('crown','light')+'<span>'+t('The tale','Hikâye')+'<small>'+t('Make a hero, gather friends','Kahramanını yarat, yoldaş topla')+'</small></span></button>')+
    modeList().map(m=>'<button data-k="mode" data-v="'+m.id+'">'+svg(m.i,m.h)+'<span>'+L(m.n)+'<small>'+L(m.d)+'</small></span></button>').join('')+'</div></div><div class="row"><button class="btn" data-k="slots">'+svg('book')+t('Tales','Kayıtlar')+'</button><button class="btn" data-k="snd">'+svg(opt.sound?'sound':'mute')+'</button></div></div>',{go:()=>{shut();resume()},new:()=>{if(torn(opt.slot)){const i=[0,1,2].find(i=>!rawOf(i));if(i==null)return slots();opt.slot=i;saveOpt()}pick1()},slots,mode:v=>startMode(v),snd:()=>{opt.sound=opt.sound?0:1;saveOpt();main()}});
  const slots=()=>panel('<div class="card pap"><h2>'+t('Tales','Kayıtlar')+'</h2>'+[0,1,2].map(i=>{const g=load(i);return'<div class="it">'+svg(g?'book':'scroll')+'<div>'+(g?'<b>'+(g.me?g.me.name:t('Defne and friends','Defne ve dostları'))+'</b><small>'+L(CH[chapter(g.n)])+' · '+t('level ','seviye ')+Kit.lvOf(g.xp)+' · '+[t('Tale','Masal'),t('Adventure','Macera'),t('Iron','Demir')][g.diff]+'</small>':'<b>'+(torn(i)?t('Cannot be read','Okunamıyor'):t('Empty','Boş'))+'</b>')+'</div>'+(g?'<button class="btn go" data-k="use" data-v="'+i+'">'+t('Open','Aç')+'</button>':'')+'<button class="btn" data-k="fr" data-v="'+i+'">'+t('New','Yeni')+'</button></div>'}).join('')+'<div class="row"><button class="btn" data-k="b">'+t('Back','Geri')+'</button></div></div>',{use:i=>{opt.slot=+i;saveOpt();G=load();toMap()},fr:i=>{const g=load(+i);const go=()=>{opt.slot=+i;saveOpt();pick1()};if(!g&&!torn(+i))return go();panel('<div class="card pap"><h2>'+t('Write over this tale?','Bu kaydın üstüne yazılsın mı?')+'</h2><div class="row"><button class="btn" data-k="n">'+t('No','Hayır')+'</button><button class="btn go" data-k="y">'+t('Yes','Evet')+'</button></div></div>',{n:slots,y:()=>{const w=rawOf(+i);if(w)aside(slotKey(+i),w);try{localStorage.removeItem(slotKey(+i))}catch(e){}go()}})},b:main});
  let style=1;const pick1=()=>panel('<div class="card pap"><h2>'+t('How will you fight?','Nasıl dövüşeceksin?')+'</h2><div class="chips"><button class="chip'+(style?'':' on')+'" data-k="s" data-v="0">'+svg('d20')+t('Turn by turn','Sıra sıra')+'</button><button class="chip'+(style?' on':'')+'" data-k="s" data-v="1">'+svg('dash')+t('Live, over the shoulder','Canlı, omuz arkası')+'</button></div><h2>'+t('How hard?','Ne kadar zor?')+'</h2><div class="row"><button class="btn" data-k="d" data-v="0">'+t('Tale','Masal')+'<small>'+t('gentle foes','yumuşak düşman')+'</small></button><button class="btn go" data-k="d" data-v="1">'+t('Adventure','Macera')+'<small>'+t('as meant','olması gerektiği gibi')+'</small></button><button class="btn" data-k="d" data-v="2">'+t('Iron','Demir')+'<small>'+t('hard','çetin')+'</small></button></div><div class="row"><button class="btn" data-k="b">'+t('Back','Geri')+'</button></div></div>',{s:v=>{style=+v;pick1()},d:v=>createUI(me=>{G=fresh(+v,me,style);freshHeroes();Z=null;save();enter('inn')},()=>{G=load();main()}),b:main});
  main()}
function pauseMenu(){if(paused)return;paused=true;joy.on=0;joy.id=null;
  const d=()=>panel('<div class="card pap"><h2>'+t('Paused','Duraklatıldı')+'</h2><div class="row"><button class="btn go" data-k="on">'+t('Go on','Devam')+'</button>'+(B?(B.o.end?'':'<button class="btn" data-k="re">'+t('Restart fight','Dövüşü baştan')+'</button>')+'<button class="btn" data-k="map">'+t('Leave fight','Dövüşten çık')+'</button>':'<button class="btn" data-k="ti">'+t('Menu','Menü')+'</button>')+'</div><div class="chips" style="margin-top:8px"><button class="chip" data-k="snd">'+svg(opt.sound?'sound':'mute')+t('Sound','Ses')+'</button>'+(A?'':'<button class="chip" data-k="cam">'+svg('cam')+(opt.cam?t('Over the shoulder','Omuz arkası'):t('Table','Masa'))+'</button>')+(G&&!G.guest?'<button class="chip" data-k="st">'+svg(G.style?'dash':'d20')+(G.style?t('Next fights: live','Sonraki dövüşler: canlı'):t('Next fights: turn by turn','Sonraki dövüşler: sıra sıra'))+'</button>':'')+(G&&!G.me&&!G.guest&&!B?'<button class="chip" data-k="me">'+svg('plus')+t('Make my own hero','Kendi kahramanımı yarat')+'</button>':'')+'</div></div>',{
    on:()=>{paused=false;shut()},re:()=>{paused=false;const k=B.k,o=B.o;leave();begin(k,o)},map:()=>{paused=false;const o=B.o;if(o.quit)return o.quit();leave();o.side?o.side():toMap()},ti:()=>{paused=false;if(Z)leaveZone();title()},snd:()=>{opt.sound=opt.sound?0:1;saveOpt();d()},cam:()=>{opt.cam=opt.cam?0:1;saveOpt();if(B){boardKey='';B.shape='';if(opt.cam)around(B.b.look,B.S.w,B.S.h);fit(B.S.w,B.S.h);remesh();lookAt(R0.cur(B.S)||B.S.u[0],1)}d()},st:()=>{G.style=G.style?0:1;save();d()},me:()=>{paused=false;if(Z)leaveZone();createUI(q=>{G.me=q;G.seen.push('sen');hero('sen');if(G.party.length>3)G.party.pop();G.party.unshift('sen');save();toMap()},toMap)}});d()}
addEventListener('keydown',e=>{if(e.code==='Escape'){if(paused){paused=false;shut()}else if(!top0.hidden&&veil.hidden)pauseMenu()}});
addEventListener('pagehide',()=>{save();recSave()});
document.addEventListener('visibilitychange',()=>{if(document.hidden){save();recSave()}if(document.hidden&&(B||Z&&!Z.talk)&&veil.hidden)pauseMenu()});

// ---------------------------------------------------------------- hands
const pts=new Map();let gest=null;
cv.addEventListener('pointerdown',e=>{wake();if(joyDown(e))return;pts.set(e.pointerId,{x:e.clientX,y:e.clientY});if(pts.size===1)gest={x:e.clientX,y:e.clientY,far:0,t:performance.now()};else if(pts.size===2&&gest){const[a,b]=[...pts.values()];gest.pinch=Math.hypot(a.x-b.x,a.y-b.y);gest.z=view.zoom;gest.far=99}});
addEventListener('pointermove',e=>{joyMove(e);const p=pts.get(e.pointerId);if(!p||!gest)return;const dx=e.clientX-p.x,dy=e.clientY-p.y;p.x=e.clientX;p.y=e.clientY;
  if(pts.size===2&&gest.pinch){const[a,b]=[...pts.values()];if(B&&opt.cam){sh.dist=clamp(sh.dist*(1+((gest.pp||gest.pinch)-Math.hypot(a.x-b.x,a.y-b.y))*.004),1.8,9);gest.pp=Math.hypot(a.x-b.x,a.y-b.y);return}if(B)view.zoom=clamp(gest.z*Math.hypot(a.x-b.x,a.y-b.y)/gest.pinch,1,3);return}
  gest.far+=Math.abs(dx)+Math.abs(dy);if(gest.far<10)return;
  if(stage){stage.spin=dx*.012;return}if(B&&opt.cam){sh.yaw-=dx*.0065;sh.pitch=clamp(sh.pitch-dy*.0045,-1.35,.05);sh.free=2.5;B.yawTo=null;return}if(!B){mapZ=clamp(mapZ-dy*.03,mapAt(RD.length-1),2)}else{const k=view.dist/view.zoom*cam.fov/innerHeight*1.25,c=Math.cos(view.yaw),s=Math.sin(view.yaw);view.px=clamp(view.px-(dx*c+dy*s)*k,-B.S.w/2,B.S.w/2);view.pz=clamp(view.pz-(-dx*s+dy*c)*k,-B.S.h/2,B.S.h/2)}});
const lift=e=>{joyUp(e);if(!pts.has(e.pointerId))return;pts.delete(e.pointerId);if(pts.size||!gest)return;const g=gest;gest=null;if(e.type!=='pointerup'||g.far>=12||!B||A||!veil.hidden)return;
  // a tap: first on a figure, then on the floor
  let best=null;for(const q of B.S.u){const v=UV(q);if(v.gone)continue;const p=center(q),h=Mini.mesh(figOf(q)).h*scaleOf(q),a=G3.spot(p[0],p[1]+h*.6,p[2]);if(!a)continue;const d=Math.hypot(a[0]-e.clientX,a[1]-e.clientY),r=innerHeight/a[2]*.34*q.z;if(d<r&&(!best||d<best.d))best={q,d}}
  const w=ground(e.clientX,e.clientY);let cx=w?Math.floor(w[0]+B.S.w/2):-1,cy=w?Math.floor(w[1]+B.S.h/2):-1;
  const flat=cx>=0&&cy>=0&&cx<B.S.w&&cy<B.S.h?R0.who(B.S,cx,cy):null;if(best&&!flat){const u=mine(),sk=B.sel&&SK[B.sel];if(!sk||sk.to==='one'||sk.to==='ally'){cx=best.q.x;cy=best.q.y}}
  if(cx>=0&&cy>=0&&cx<B.S.w&&cy<B.S.h)tapCell(cx,cy)};
addEventListener('pointerup',lift);addEventListener('pointercancel',lift);
cv.addEventListener('wheel',e=>{e.preventDefault();if(Z||B&&(opt.cam||A)){sh.dist=clamp(sh.dist*(e.deltaY>0?1.1:.9),1.8,9);return}if(B)view.zoom=clamp(view.zoom*(e.deltaY>0?.9:1.1),1,3);else mapZ=clamp(mapZ+e.deltaY*.01,mapAt(RD.length-1),2)},{passive:false});
function resize(){DPR=Math.min(2,devicePixelRatio||1);fx.width=innerWidth*DPR|0;fx.height=innerHeight*DPR|0;G3.w=0;G3.size();if(B&&B.S){fit(B.S.w,B.S.h);boardKey='';B.shape='';remesh();hk='';hud()}}
addEventListener('resize',resize);

// ---------------------------------------------------------------- the clock
let last=performance.now(),slow=0,frames=0,skip=0,turnW=0;
function loop(now){requestAnimationFrame(loop);const dt=Math.min(.05,Math.max(0,(now-last)/1000));if(document.hidden){last=now;return}
  // a still table is drawn at half the pace: it is only the flames that move
  const still=!TEST&&!faceQ.length&&!A&&!Z&&!stage&&!die&&!timers.length&&!(B&&opt.cam&&(sh.free>0||B.yawTo!=null))&&!(B&&(B.floats.length||B.flash.length||B.bolts.length||view.shake>0))&&!pts.size;if(still&&(skip^=1))return;
  const real=(now-last)/1000;last=now;if(!paused)tick(dt);
  if(logT>0){logT-=dt;logEl.style.opacity=clamp(logT*3,0,1)}else if(logEl.textContent)logEl.textContent='';
  G3.size();if(faceQ.length)faceOne();else if(warmQ.length&&(!veil.hidden||(turnW^=1)))warmOne();if(stage)drawStage(dt);else if(B&&B.S){if(A&&!paused)stepAct(dt);if(B&&B.S)drawBoard(paused?0:dt)}else if(Z)drawZone(paused?0:dt);else drawMap();
  if(!still&&!warmQ.length&&!faceQ.length){slow+=real;if(++frames>=40){const f=frames/slow;if(f<34&&G3.q>.5){G3.q*=.85;G3.w=0}else if(f<26)G3.lite=Math.min(2,(G3.lite||0)+1);frames=0;slow=0}}}
resize();title();requestAnimationFrame(loop);
if(document.fonts&&document.fonts.load)for(const f of['700 16px Kt','500 16px Ka','700 16px Ka'])document.fonts.load(f,'aĞş').catch(()=>{});
