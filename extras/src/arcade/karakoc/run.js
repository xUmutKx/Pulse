'use strict';
/* Beyond the gate: rooms cut one by one, the things in them, and the four who kept the tongue. */
const Run=(()=>{
let R=null,M=null;
const ME={x:0,z:0,face:1,t:0,mv:0,vx:0,vz:0,ang:0,cd:0,atk:null,combo:0,comboT:0,roll:0,rdx:0,rdz:0,rcd:0,inv:0,fl:0,dead:0};
const TONE=[{amb:[1,.87,.9],s0:[.46,.14,.24],s1:[.14,.03,.1],fog:[.27,.09,.19]},{amb:[.82,.8,1.02],s0:[.24,.16,.44],s1:[.07,.04,.17],fog:[.19,.11,.32]},{amb:[1.02,.97,.93],s0:[.56,.46,.6],s1:[.25,.18,.32],fog:[.48,.39,.53]},{amb:[.94,.74,.72],s0:[.4,.09,.11],s1:[.09,.02,.05],fog:[.25,.06,.09]}];
const DARK={amb:[.62,.66,1.02],s0:[.12,.12,.3],s1:[.02,.02,.09],fog:[.07,.07,.2]};
const RIM=[[1,.7,.4],[.4,1,.8],[1,.85,.6],[1,.45,.2]],LAMP=[[1,.6,.25],[.3,1,.7],[1,.75,.4],[1,.4,.12]];
const BEH=[['chase','lunge','roll','turret'],['hop','fly','crawl','ring'],['charge','roll','thrower','bomber'],['chase','leap','spread','swoop']];
const EHP=[20,28,34,26],ERAD=[.42,.45,.52,.45];
const BOSS={g:[['swing','dash','spread'],['ring','swing','zones'],['swing','line','dash'],['dash','dash','ring','swing'],['ring','lanes','slam','zones','spin'],['swing','dash','line','lanes','summon']],e:[['dash','ring','lanes'],['slam','spread','zones'],['dash','line','ring'],['spread','zones','dash']],s:[['lanes','ring','summon','spread'],['slam','ring','zones','summon'],['spin','slam','zones','dash'],['swing','lanes','summon','ring','zones']]};
const has=c=>!!R&&R.cards.includes(c);
const isNight=()=>R.night;

// ---------------------------------------------------------------- setting out
async function start(k,forced){const kind=forced||(S.guard.includes(k)?'spirit':'guard');
  if(k===0&&!S.flags.bell0){S.flags.bell0=1;await talk(DB.bell[0])}
  const n=S.tree.includes('ikikart')?3:2,weps=shuffle(S.weps.slice()).slice(0,n).map(w=>({w,e:Math.random()<.45?choice(['keskin','soguk','murekkep','ac']):'yok'}));
  const pick=await ask(t('What do you take?','Yanına ne alıyorsun?'),'',[...weps.map((q,i)=>({k:i,ic:'w_'+q.w,n:(q.e!=='yok'?T(DB.edge[q.e].n)+' ':'')+T(DB.weap[q.w].n),d:T(DB.weap[q.w].d)+(q.e!=='yok'?' · '+T(DB.edge[q.e].d):'')})),{k:-1,n:t('Stay','Vazgeç')}]);
  if(pick<0)return;
  const comp=await More.pickComp();
  begin(k,kind,weps[pick]);More.runStart(R,comp);Trail.runStart(R);
  M.go(kind==='final'?'boss':'fight');if(S.cloak==='yama')await cardPick();for(let i=0;i<(R.gifts||0);i++)await cardPick();save()}
function begin(k,kind,q){
  R={k,kind,n:-1,weapon:q.w,edge:q.e,curse:choice(S.curses),cards:[],loot:{},saved:[],ink:0,wool:0,used:0,night:S.tod>.6,rescued:0,bonus:0,room:null,doors:0,dark:kind==='dark',depth:0,sec:0,stop:0,slowT:0,heat:kind==='dark'?.6:0,hex:{}};
  R.map=Trail.plan(R);R.total=R.map.length;R.at=0;
  R.max=4+(S.gift||0)+(S.cloak==='kirmizi'?-1:S.cloak==='kemik'?2:0);R.hp=R.max;if(S.cloak==='mor')R.ink=100;
  stage(k);Object.assign(ME,{dead:0,atk:null,cd:0,roll:0,inv:0,fl:0,face:1,combo:0,vx:0,vz:0,yaw:0,sq:0,lag:0})}
function stage(k){Main.mode='run';G.page(1,ART.land.list(k));for(const i in ICONS)delete ICONS[i];btnCache.fill('');hudDirty=true}
/** The first night: one tied up, nobody to fight. */
function tutorial(){begin(0,'tut',{w:'makas',e:'yok'});More.runStart(R,null);M.go('tut')}

M={go(type,idx){const k=R.k;R.n++;R.depth++;if(idx!==undefined)R.at=idx;const boss=type==='boss';
  const room=R.room={type,hw:boss?7.4:6.2+(R.n%2)*.6,hh:boss?5.8:4.8+((R.n+1)%2)*.5,seed:irand(9999)+1,en:[],shots:[],zones:[],lanes:[],waves:[],drops:[],parts:[],urns:[],haz:[],walls:[],doors:[],cleared:0,boss:null,tied:null,mag:null,t:0,first:1,blocks:[],nums:[],decals:[],dying:[],lamps:[],next:R.kind==='tut'?[]:Trail.exits(R)};
  const{hw,hh}=room,rr=ART.rng(room.seed);
  for(let i=0;i<16;i++)(room.tufts=room.tufts||[]).push([rr()<.3?'flower':'grass',(rr()-.5)*hw*1.7,(rr()-.5)*hh*1.6,.45+rr()*.35]);
  for(let i=0;i<72;i++){const side=i%3,x=side===0?(rr()-.5)*hw*2:(side===1?-1:1)*(hw-.1-rr()*1.2),z=side===0?-hh+.1+rr()*1.1:(rr()-.5)*hh*2;room.tufts=room.tufts||[];room.tufts.push([rr()<.18?'flower':rr()<.22?'fern':'grass',x,z,.6+rr()*.5])}
  G.ground(ART.land.ground(k,hw,hh,room.seed,boss?[0]:room.next.length?room.next.map(d=>d.x):[0]));Trail.furnish(room,R,rr);
  for(let x=-hw-1;x<=hw+1.1;x+=2.5){if(!room.next.some(d=>Math.abs(d.x-x)<1.35)||boss)room.walls.push([rr()<.5?'wallA':'wallB',x+rr()*.5,-hh-.9-rr()*.6,.85+rr()*.3])}
  for(const s of[-1,1]){for(let z=-hh+.5;z<hh;z+=2.1)room.walls.push([rr()<.4?'pillar':rr()<.5?'prop2':'prop1',s*(hw+.7+rr()*.7),z+rr(),.8+rr()*.35]);room.walls.push(['pillar',s*(hw*.55+rr()),hh+1.5,1])}
  ME.x=0;ME.z=hh-1;ME.atk=null;ME.roll=0;ME.inv=1;room.first=1;
  if(type!=='tut'&&type!=='shop'&&!boss&&!More.ROOMS.includes(type)&&!Trail.QUIET.includes(type)){
    for(let i=irand(3);i<4;i++)room.urns.push({x:(rr()<.5?-1:1)*(hw-.8-rr()),z:(rr()-.5)*(hh*2-2),hp:1});
    for(let i=irand(3+k);i>1;i--)room.haz.push({x:(rr()-.5)*hw*1.4,z:(rr()-.5)*hh*1.1,r:.7});
    const waves=R.n<1?1:2;for(let w=0;w<waves;w++){const list=[];let n=2+Math.min(3,R.n)+(k>0?1:0)-(w?1:0)-(R.n===0?1:0);for(let i=0;i<Math.max(2,n);i++){const max=R.n===0&&k===0?2:R.n<2&&k===0&&!R.dark?4:6;list.push(irand(max))}room.waves.push(list)}
    wave()}
  if(type==='rescue'||type==='tut'){const f=Camp.makeFollower(0,-1);room.tied={f,free:0,x:0,z:-1}}
  if(type==='shop'){room.mag={x:0,z:-1.6};room.stock=shuffle(['heal','card','heart','bez','ink','curse']).slice(0,3);clearRoom()}
  if(type==='tut'){clearRoom()}
  if(More.ROOMS.includes(type))More.setup(room,R,api);if(Trail.QUIET.includes(type)||type==='elite')Trail.setup(room,R,api);
  if(boss)spawnBoss();
  More.roomEnter(R,api);if(has('terzi')&&R.n%2===0)R.wool=Math.max(R.wool,1);Tale.post(R,Object.assign(room,{n:R.n}));
  G.cam.x=0;G.cam.z=ME.z-1;SND.music(boss||type==='elite'?'boss':'l'+k,boss?1:.5);hudDirty=true;if(R.n>0)save()}};
const inBlock=(x,z,p)=>R.room.blocks.some(b=>Math.hypot(b.x-x,b.z-z)<b.r+p);
function wave(){const room=R.room,list=room.waves.shift();if(!list)return;for(const i of list){let x,z,n=0;do{x=rand(-room.hw+1,room.hw-1);z=rand(-room.hh+.8,room.hh*.4)}while((Math.hypot(x-ME.x,z-ME.z)<3.2||inBlock(x,z,.8))&&++n<30);addEnemy(i,x,z)}}
function addEnemy(i,x,z){const k=R.k,v=Tale.variant(k,i),s=v?v.i:i,hp=EHP[s]*(1+.34*k)*(k===0&&R.n<2&&!R.dark?.8:1)*(1+(R.heat||0)),e={i,spr:s,hue:v&&v.tint,b:v?v.b:BEH[k][s],x,z,y:0,hp,max:hp,r:ERAD[s],t:rand(0,9),st:'born',tm:.7,k:0,mv:0,face:x<ME.x?1:-1,vx:0,vz:0,fl:0,cd:rand(.6,1.8),slow:0,frz:0,dot:0};More.makeElite(e,R);R.room.en.push(e);return e}
function spawnBoss(kd){const fin=R.kind==='final',k=fin?R.fin:R.k,b=kd||(R.bk||(R.kind==='guard'||fin?'g':'s')),g=b!=='s',
  hp=(b==='e'?190+100*k:fin?1500:g?320+170*k:760+340*k)*(1+More.X().heat*.35)*(1+(R.heat||0))*(b==='e'?1:Trail.worn(R));R.room.boss={boss:b,i:k,spr:1,x:0,z:-2.4,y:0,hp,max:hp,r:b==='e'?.85:k===4?1.5:g?.9:1.5,t:0,st:'born',tm:1.6,k:0,sw:0,slam:0,spin:0,open:0,mouth:0,mv:0,face:1,vx:0,vz:0,fl:0,slow:0,frz:0,dot:0,atk:'',last:'',big:R.dark?1.12:1};SND.play('boss');return R.room.boss}
const bossName=b=>b.boss==='g'&&b.i>3?T([['The Voice','Ses'],['Nine','Dokuz']][b.i-4]):T(DB.land[b.i][b.boss]);

// ---------------------------------------------------------------- hurting
function burst(x,y,z,n,sp){const P=R.room.parts;for(let i=0;i<n&&P.length<90;i++){const a=rand(0,6.28),v=rand(1,4);P.push({x,y:y||.3,z,vx:Math.cos(a)*v,vy:rand(1.5,4.5),vz:Math.sin(a)*v*.6,s:sp||choice(['bit1','bit2','bit3']),life:rand(.35,.8),r:rand(0,6)})}}
function hurtFoe(e,d,kx,kz,hit,crit){if(e.dead||e.st==='born'&&e.boss)return false;d*=Doc.dmg()*(R.hex.kor?.8:1);
  e.hp-=d;e.fl=1;if(!e.boss){e.vx+=kx;e.vz+=kz}else{e.vx+=kx*.07;e.vz+=kz*.07}burst(e.x,.7,e.z,hit?4:2);e.hb=1.6;e.sqh=.22;Trail.num(R.room,e,d,crit);if(hit){Trail.star(R.room,e.x-kx*.06,.75,e.z-kz*.06,crit?1.5:.85);R.kx=(R.kx||0)+kx*.018;R.kz=(R.kz||0)+kz*.018}
  if(e.hp<=0)kill(e);return true}
function kill(e){const room=R.room;if(e.dead)return;e.dead=1;burst(e.x,.7,e.z,e.boss?50:10);SND.play(e.boss?'boom':'rip');Trail.fall(room,e,R);R.stop=Math.max(R.stop,e.boss?.18:.05);
  More.onKill(e,R,api);if(has('yanki')&&!e.boss){R.ink=Math.min(100,R.ink+9);hudDirty=true}
  if(e.boss){shake(.4);R.slowT=e.boss==='e'?.5:1.1;return}
  if(room.en.length<=1&&!room.waves.length&&!room.boss)R.slowT=.42;
  room.en.splice(room.en.indexOf(e),1);if(Math.random()<.6)drop(e.x,e.z,'kemik',has('cimri')?2:1);if(has('kasik')&&Math.random()<.12)drop(e.x,e.z,choice(['yemis','kok','mantar']),2)}
const drop=(x,z,res,n)=>R.room.drops.push({x:x+rand(-.3,.3),z:z+rand(-.3,.3),res,n:n||1,t:0});
function hurtMe(src){if(Guide.busy&&!R.room.boss)return;if(ME.roll>0&&ME.roll<.75&&!ME.dead&&!ME.near){ME.near=1;R.ink=Math.min(100,R.ink+10);R.slowT=Math.max(R.slowT,.22);SND.play('pick');Trail.star(R.room,ME.x,1,ME.z,1.1);hudDirty=true}if(ME.inv>0||ME.roll>0||ME.dead)return;const room=R.room;
  if(src&&src.hp!==undefined&&has('diken'))hurtFoe(src,22,0,0);
  More.hurtBy(src,api);
  if(has('kabuk')&&room.first){room.first=0;ME.inv=.8;SND.play('pop');return}
  if(R.wool>0){R.wool--;ME.inv=.9;SND.play('pop');burst(ME.x,.9,ME.z,8,'bit3');return}
  R.hp=Math.max(0,R.hp-(R.kind==='endless'?1+(R.sec>>2):1));R.hurt=(R.hurt||0)+1;ME.inv=1.15;ME.fl=1;ME.sq=.3;R.stop=Math.max(R.stop,.09);shake(.22);SND.play('hurt');hudDirty=true;
  if(R.hp<=0){if(has('donus')&&!R.used){R.used=1;R.hp=Math.ceil(R.max/2);ME.inv=2.5;say(t('You fold back up.','Yeniden katlanıp kalktın.'));SND.play('card')}else{ME.dead=.001;SND.play('lose')}}}
function heal(n){R.hp=Math.min(R.max,R.hp+n);hudDirty=true;SND.play('heart')}
function power(){let p=1;if(has('bileyi'))p*=1.2;if(has('ay')&&isNight())p*=1.3;if(has('gunes')&&!isNight())p*=1.25;if(has('son')&&R.hp<=1)p*=2;if(has('borc'))p*=1.33;if(S.cloak==='kirmizi')p*=1.25;if(S.spare[1]==='f')p*=1.12;if(S.spare[0]==='f')p*=1.1;p*=1+(S.gift||0)*.06;return p*More.power(R)*Trail.power(R)}
const foes=()=>R.room.boss&&!R.room.boss.dead?[...R.room.en,R.room.boss]:R.room.en;
function nearest(max){let b=null,bd=max;for(const e of foes()){const d=Math.hypot(e.x-ME.x,e.z-ME.z)-e.r;if(d<bd){bd=d;b=e}}return b}

// ---------------------------------------------------------------- the ram's own hands
function attack(){const w=DB.weap[R.weapon],reach=w.r*(has('yelken')?1.25:1),n=nearest(reach+1.6),[ax,ay,m]=axis();
  if(n)ME.ang=Math.atan2(n.z-ME.z,n.x-ME.x);else if(m>.15)ME.ang=Math.atan2(ay,ax);else ME.ang=ME.face>0?0:3.14;
  if(Math.abs(Math.cos(ME.ang))>.15)ME.face=Math.cos(ME.ang)>0?1:-1;
  ME.combo=ME.comboT>0?(ME.combo+1)%3:0;const dur=w.spd*(has('surat')?.8:1)*(ME.combo===2?1.25:1);ME.comboT=dur+.35;
  ME.atk={t:0,d:dur,hit:0,reach,w,c:ME.combo};ME.cd=dur*(R.weapon==='tokmak'?1.05:1);
  SND.play(R.weapon==='makas'?'snip':R.weapon==='tokmak'?'heavy':'swing')}
function strike(a){const w=a.w,third=a.c===2;let any=0;
  {const l=w.sp==='stab'||w.sp==='pull'?2:third?4.2:2.6;ME.vx+=Math.cos(ME.ang)*l;ME.vz+=Math.sin(ME.ang)*l;ME.sq=third?-.22:-.12}
  for(const e of foes().slice()){const dx=e.x-ME.x,dz=e.z-ME.z,d=Math.hypot(dx,dz),ang=Math.abs(Math.atan2(Math.sin(Math.atan2(dz,dx)-ME.ang),Math.cos(Math.atan2(dz,dx)-ME.ang)));
    if(d-e.r>a.reach||(ang>w.arc/2&&d>e.r+.4))continue;
    let dmg=w.dmg*power()*(third?1.6:1)*(has('av')&&(e.boss||e.elite)?1.4:1);const crit=R.edge==='keskin'&&Math.random()<.18||has('igne')&&Math.random()<.18||w.sp==='lance'&&third;if(crit)dmg*=w.sp==='lance'?1.5:2;
    const kb=w.kb*(w.sp==='pull'&&third?-1:1),ok=hurtFoe(e,dmg,dx/(d||1)*kb,dz/(d||1)*kb,1,crit);if(!ok)continue;any++;if(w.sp==='bell'){let m=null,md=2.6;for(const o of foes())if(o!==e&&!o.dead){const q=Math.hypot(o.x-e.x,o.z-e.z);if(q<md){md=q;m=o}}if(m){hurtFoe(m,dmg*.45,0,0,1);ring(m.x,m.z,.7)}}
    if(R.edge==='soguk'||has('buz')&&Math.random()<.3)e.slow=2;if(R.edge==='murekkep')e.dot=2.2;if(R.edge==='ac'&&Math.random()<.04&&R.hp<R.max)heal(1)}
  Trail.cutThings(R.room,ME.x,ME.z,a.reach+.4,api);
  for(const u of R.room.urns){const d=Math.hypot(u.x-ME.x,u.z-ME.z);if(u.hp&&d<a.reach+.4){u.hp=0;burst(u.x,.4,u.z,8,'bit1');SND.play('rip');const r=Math.random();if(r<.45)drop(u.x,u.z,'kemik',2);else if(r<.7)drop(u.x,u.z,DB.land[R.k].m,2);else if(r<.78)drop(u.x,u.z,'kalp',1)}}
  if(any){SND.play('hit');R.stop=Math.max(R.stop,third?.075:.035);R.ink=Math.min(100,R.ink+(has('dolu')?11:7)*(w.sp==='stab'?.6:1)*any);shake(third?.12:.045);hudDirty=true}
  if(w.sp==='slam'||third&&has('deprem')){const x=ME.x+Math.cos(ME.ang)*1,z=ME.z+Math.sin(ME.ang)*1;ring(x,z,1.7);for(const e of foes().slice())if(Math.hypot(e.x-x,e.z-z)<1.7+e.r)hurtFoe(e,8*power(),0,0);shake(.2);SND.play('boom')}
  if(w.sp==='fan')shot(ME.x,ME.z,ME.ang,10,'bBlade',{me:1,dmg:w.dmg*power()*.8,life:.7,pierce:1,spin:14})}
const ring=(x,z,r)=>R.room.parts.push({x,y:.03,z,flat:1,s:'ring',life:.3,max:.3,size:r});
function shot(x,z,a,v,s,o){if(R.room.shots.length<120)R.room.shots.push({x,z,vx:Math.cos(a)*v,vz:Math.sin(a)*v,s,life:4,r:.22,dmg:1,t:0,...o})}
function curse(again){const id=R.curse,c=DB.curse[id],cost=c.c*(has('ofke')?.7:1)*More.costMul(R);if(!again){if(R.ink<cost){SND.play('bad');return}R.ink-=cost;More.cursed(R);hudDirty=true;if(has('iki')&&Math.random()<.35)setTimeout(()=>{if(R&&Main.mode==='run'&&!busy&&!ME.dead)curse(1)},350)}
  SND.play('curse');const n=nearest(20),a=n?Math.atan2(n.z-ME.z,n.x-ME.x):ME.face>0?0:3.14,p=power(),room=R.room;
  if(id==='murekkep')shot(ME.x,ME.z,a,9,'bInk',{me:1,dmg:34*p,home:6,r:.3});
  if(id==='karga')for(let i=-1;i<=1;i++)shot(ME.x,ME.z,a+i*.9,7,'bCrow',{me:1,dmg:15*p,home:8,r:.3});
  if(id==='diken'){for(let i=0;i<10;i++){const q=i/10*6.283;room.zones.push({x:ME.x+Math.cos(q)*1.8,z:ME.z+Math.sin(q)*1.5,r:.6,d:.08+i*.012,t:0,me:1,dmg:26*p,thorn:1})}}
  if(id==='kat'){for(let i=1;i<7;i++)room.zones.push({x:ME.x+Math.cos(a)*i*1.05,z:ME.z+Math.sin(a)*i*1.05,r:.8,d:i*.07,t:0,me:1,dmg:30*p})}
  if(id==='kor'){const q=n||{x:ME.x+Math.cos(a)*3,z:ME.z+Math.sin(a)*3};room.zones.push({x:q.x,z:q.z,r:1.6,d:.25,t:0,me:1,dmg:14*p,burn:3.5})}
  if(id==='ninni'){ring(ME.x,ME.z,4.5);for(const e of foes())if(Math.hypot(e.x-ME.x,e.z-ME.z)<4.5){e.frz=e.boss?1.2:3;hurtFoe(e,8*p,0,0)}}
  if(id==='yun'){R.wool=2}
  if(id==='bicak')shot(ME.x,ME.z,a,11,'bBlade',{me:1,dmg:20*p,pierce:1,back:.55,life:1.6,spin:18,r:.45})}
function dodge(){const[ax,ay,m]=axis();let a=m>.15?Math.atan2(ay,ax):ME.face>0?0:3.14;ME.rdx=Math.cos(a);ME.rdz=Math.sin(a);ME.roll=.001;ME.near=0;ME.ghost=[];ME.rcd=.62*More.dodgeMul();ME.atk=null;SND.play('dodge');if(Math.abs(ME.rdx)>.2)ME.face=ME.rdx>0?1:-1;
  if(has('iz'))for(let i=0;i<3;i++)R.room.zones.push({x:ME.x+ME.rdx*i*.9,z:ME.z+ME.rdz*i*.9,r:.6,d:.05,t:0,me:1,dmg:8*power(),burn:1.6})}

// ---------------------------------------------------------------- what walks about
const bound=(e,pad)=>{const{hw,hh}=R.room;const x=clamp(e.x,-hw+pad,hw-pad),z=clamp(e.z,-hh+pad,hh-pad),hit=x!==e.x||z!==e.z;e.x=x;e.z=z;let h2=false;if(!(e.y>.3)&&e.b!=='fly'&&e.b!=='swoop')for(const b of R.room.blocks){const dx=e.x-b.x,dz=e.z-b.z,d=Math.hypot(dx,dz)||.01,m=b.r+pad*.8;if(d<m){e.x=b.x+dx/d*m;e.z=b.z+dz/d*m;const s=.012*(e.x*7%2>0?1:-1);e.x+=-dz/d*s;e.z+=dx/d*s;h2=true}}return hit||h2};
function step(e,a,v,dt){e.x+=Math.cos(a)*v*dt;e.z+=Math.sin(a)*v*dt;if(Math.abs(Math.cos(a))>.2)e.face=Math.cos(a)>0?1:-1}
function enemy(e,dt){e.t+=dt;e.fl=Math.max(0,e.fl-dt*7);
  if(e.dot>0){e.dot-=dt;e.hp-=4*dt;if(e.hp<=0){kill(e);return}}
  e.x+=e.vx*dt;e.z+=e.vz*dt;e.vx*=Math.pow(.01,dt);e.vz*=Math.pow(.01,dt);bound(e,e.r);
  if(e.frz>0){e.frz-=dt;e.mv=0;return}e.slow=Math.max(0,e.slow-dt);e.hb=Math.max(0,(e.hb||0)-dt);e.sqh=(e.sqh||0)*Math.pow(.0005,dt);const sm=(e.slow>0?.55:1)*(R.dark?1.12:1)*(R.hex.hiz?1.25:1)*More.slow()*(has('kum')?.85:1)*(e.elite==='hizli'?1.45:1),dx=ME.x-e.x,dz=ME.z-e.z,d=Math.hypot(dx,dz),a=Math.atan2(dz,dx);
  if(e.st==='born'){e.tm-=dt;if(e.tm<=0)e.st='go';return}
  if(e.elite==='dikenli'&&d<e.r+.3)hurtMe(e);
  const touch=(rr)=>{if(Math.hypot(ME.x-e.x,ME.z-e.z)<(rr||e.r+.35))hurtMe(e)};
  const wind=(dur,next,tm)=>{e.st='wind';e.tm=e.dur=dur;e.next=next;e.ntm=tm||.3;e.mv=0;e.face=dx>0?1:-1;e.aim=a;e.tx=ME.x;e.tz=ME.z};
  e.cd-=dt*sm;
  if(e.st==='wind'){e.tm-=dt*sm;e.k=1-e.tm/e.dur;e.mv=0;if(e.tm<=0){e.st=e.next;e.tm=e.ntm;e.k=0;act0(e)}return}
  if(e.st==='rest'){e.tm-=dt;e.mv=0;if(e.tm<=0)e.st='go';return}
  if(e.st==='dash'){e.tm-=dt;e.mv=1;step(e,e.aim,e.v*sm,dt);if(e.b==='roll')e.roll=(e.roll||0)+dt*11*(Math.cos(e.aim)>0?1:-1);const hit=bound(e,e.r);if(hit&&e.b==='roll'){e.aim=Math.atan2(Math.sin(e.aim)*(Math.abs(e.z)>R.room.hh-e.r-.05?-1:1),Math.cos(e.aim)*(Math.abs(e.x)>R.room.hw-e.r-.05?-1:1))}touch();if(e.tm<=0){e.st='rest';e.tm=.8;e.cd=rand(1,2)}return}
  if(e.st==='jump'){e.tm-=dt;const p=1-e.tm/e.ntm;e.x+=e.jx*dt;e.z+=e.jz*dt;e.y=Math.sin(p*3.14)*(e.b==='hop'?1:1.4);bound(e,e.r);if(e.tm<=0){e.y=0;e.st='rest';e.tm=e.b==='hop'?.5:.8;e.sq=.25;ring(e.x,e.z,.9);touch(e.r+.6)}return}
  e.sq=(e.sq||0)*Math.pow(.01,dt);e.mv=1;
  switch(e.b){
    case'chase':if(d>e.r+.55)step(e,a+Math.sin(e.t*2)*.35,(2.1+R.k*.12)*sm,dt);else if(e.cd<=0)wind(.45,'bite',.15);else e.mv=0;break;
    case'lunge':if(d>2.6)step(e,a,1.7*sm,dt);else if(e.cd<=0)wind(.55,'dash',.26);else step(e,a+1.6,1*sm,dt);break;
    case'charge':if(d>5)step(e,a,1.6*sm,dt);else if(e.cd<=0)wind(.65,'dash',.55);else step(e,a+1.6,1.1*sm,dt);break;
    case'swoop':if(d>4)step(e,a,2*sm,dt);else if(e.cd<=0)wind(.55,'dash',.45);else step(e,a+1.57,1.8*sm,dt);break;
    case'roll':if(e.cd<=0)wind(.6,'dash',1.05);else{e.mv=0}break;
    case'turret':case'ring':e.mv=0;if(e.cd<=0)wind(.7,'fire',.1);break;
    case'spread':if(d<3)step(e,a+3.14,1.3*sm,dt);else if(d>5)step(e,a,1.3*sm,dt);else step(e,a+1.57,.8*sm,dt);if(e.cd<=0)wind(.65,'fire',.1);break;
    case'fly':case'thrower':if(d<3)step(e,a+3.14,1.5*sm,dt);else if(d>4.6)step(e,a,1.5*sm,dt);else step(e,a+(e.r>.4?1.57:-1.57),1.1*sm,dt);if(e.cd<=0)wind(.6,'fire',.1);break;
    case'hop':if(e.cd<=0)wind(.35,'jump',.5);else e.mv=0;break;
    case'leap':if(d>4)step(e,a,2.2*sm,dt);else if(e.cd<=0)wind(.45,'jump',.5);else step(e,a+1.57,1.4*sm,dt);break;
    case'crawl':if(d>1.5)step(e,a,1.05*sm,dt);else if(e.cd<=0){wind(.75,'rest',.7);R.room.zones.push({x:ME.x,z:ME.z,r:1.1,d:.75,t:0,dmg:1,src:e})}break;
    case'bomber':if(!e.fuse){step(e,a,2.3*sm,dt);if(d<1.3)e.fuse=.001}else{e.mv=0;e.fuse+=dt*1.25;e.fl=Math.sin(e.fuse*30)>0?.6:0;if(e.fuse>=1){R.room.zones.push({x:e.x,z:e.z,r:1.7,d:0,t:0,dmg:1,boom:1});kill(e)}}break}
  if(e.b==='bomber'||e.b==='chase')touch(e.r+.1)}
function act0(e){const dx=ME.x-e.x,dz=ME.z-e.z,a=Math.atan2(dz,dx);
  if(e.st==='dash'){e.v=e.b==='lunge'?9:e.b==='roll'?6.4:e.b==='swoop'?10:8.5;e.aim=a;SND.play('swing')}
  if(e.st==='bite'){e.st='rest';e.tm=.55;e.cd=1;SND.play('swing');if(Math.hypot(dx,dz)<e.r+.85)hurtMe(e);e.vx+=Math.cos(a)*3;e.vz+=Math.sin(a)*3}
  if(e.st==='jump'){const l=Math.min(3.4,Math.hypot(dx,dz));e.jx=Math.cos(a)*l/e.ntm;e.jz=Math.sin(a)*l/e.ntm;e.tm=e.ntm;e.cd=rand(.9,1.8)}
  if(e.st==='fire'){e.st='rest';e.tm=.45;e.cd=rand(1.8,2.8);SND.play('shot');
    if(e.b==='turret')for(let i=-1;i<=1;i++)shot(e.x,e.z,a+i*.34,4.6,'bSeed');
    if(e.b==='ring')for(let i=0;i<8;i++)shot(e.x,e.z,i/8*6.283+e.t,3.6,'bOrb');
    if(e.b==='fly')shot(e.x,e.z,a,4.8,'bOrb');
    if(e.b==='thrower')shot(e.x,e.z,a,7,'bBone',{spin:12});
    if(e.b==='spread')for(let i=-2;i<=2;i++)shot(e.x,e.z,a+i*.26,4.8,'bEmb')}}

// ---------------------------------------------------------------- the ones who keep a piece
function boss(e,dt){e.t+=dt;e.fl=Math.max(0,e.fl-dt*7);e.sqh=(e.sqh||0)*Math.pow(.0005,dt);const room=R.room,sp=e.boss==='s',low=R.dark&&e.boss!=='e'||e.hp<e.max*.5,dx=ME.x-e.x,dz=ME.z-e.z,d=Math.hypot(dx,dz),a=Math.atan2(dz,dx);
  if(e.dot>0){e.dot-=dt;e.hp-=4*dt;if(e.hp<=0){kill(e);return}}
  e.x+=e.vx*dt;e.z+=e.vz*dt;e.vx*=Math.pow(.01,dt);e.vz*=Math.pow(.01,dt);bound(e,e.r);
  e.open=sp&&e.i===1?clamp(1-e.hp/e.max+.3,0,1):0;e.mouth=e.i===1&&sp?(e.st==='wind'?1+e.k:e.st==='do'?1.6:.7):0;e.spin=Math.max(0,e.spin-dt*.7);e.sw=Math.max(0,e.sw-dt*3);
  if(e.frz>0){e.frz-=dt;return}
  if(e.st==='born'){e.tm-=dt;if(e.tm<=0){e.st='rest';e.tm=.6}return}
  const sm=(e.slow>0?.8:1)*(low?1.3:1);e.slow=Math.max(0,e.slow-dt);
  if(e.st==='rest'){e.tm-=dt*sm;e.k=Math.max(0,e.k-dt*4);if(!(sp&&e.i<2)&&d>2.4){step(e,a,1.3*sm,dt);e.mv=1}else e.mv=0;if(d<e.r+.25)hurtMe(e);
    if(e.tm<=0){const list=BOSS[e.boss][e.i];let n=choice(list);if(n===e.last)n=choice(list);e.atk=e.last=n;e.st='wind';e.tm=e.dur={swing:.7,dash:.7,spread:.65,ring:.8,zones:.5,line:.5,lanes:.6,summon:.7,slam:.85,spin:.7}[n];e.face=dx>0?1:-1;e.aim=a;
      if(n==='dash')room.lanes.push({x:e.x,z:e.z,a,len:8,w:e.r*1.6,d:e.dur/sm,t:0,warn:1});
      if(n==='swing'&&!sp&&d>2.3){e.st='walk';e.tm=1.3}SND.play('warn')}return}
  if(e.st==='walk'){e.tm-=dt;e.mv=1;step(e,a,3*sm,dt);if(d<2.2||e.tm<=0){e.st='wind';e.tm=e.dur=.55;e.aim=a}return}
  if(e.st==='wind'){e.tm-=dt*sm;e.mv=0;e.k=clamp(1-e.tm/e.dur,0,1);if(e.atk==='swing'){if(!e.marked){e.marked=1;room.zones.push({x:e.x+Math.cos(e.aim)*(sp?0:1.2),z:e.z+Math.sin(e.aim)*(sp?0:1.2),r:sp?3.1:1.9,d:e.tm/sm,t:0,dmg:1,src:e})}}
    if(e.tm<=0){e.marked=0;e.st='do';e.tm=.3;go(e,low)}return}
  if(e.st==='do'){e.tm-=dt;
    if(e.atk==='dash'){step(e,e.aim,11,dt);e.mv=1;bound(e,e.r);if(Math.hypot(ME.x-e.x,ME.z-e.z)<e.r+.3)hurtMe(e)}
    else if(e.atk==='spin'){e.spin=1;e.shotT=(e.shotT||0)-dt;if(e.shotT<=0){e.shotT=low?.09:.13;e.spa=(e.spa||0)+.42;for(const q of low?[0,2.09,4.19]:[0,3.14])shot(e.x,e.z,e.spa+q,3.8,'bOrb')}}
    else e.mv=0;
    if(e.tm<=0){e.st='rest';e.tm=low?.8:1.35;e.k=0;e.slam=0}}}
function go(e,low){const room=R.room,sp=e.boss==='s',a=Math.atan2(ME.z-e.z,ME.x-e.x),spr=['bSeed','bOrb','bBone','bEmb','bOrb','bBone'][e.i];
  switch(e.atk){
    case'swing':e.sw=1;SND.play('heavy');shake(.15);break;
    case'dash':e.tm=.55;SND.play('heavy');break;
    case'spread':{const n=low?4:3;for(let i=-n;i<=n;i++)shot(e.x,e.z,a+i*.22,4.6,spr);SND.play('shot')}break;
    case'ring':{const n=low?18:13;for(let i=0;i<n;i++)shot(e.x,e.z,i/n*6.283,3.4,spr);if(low)for(let i=0;i<n;i++)shot(e.x,e.z,(i+.5)/n*6.283,2.5,spr);SND.play('shot')}break;
    case'zones':for(let i=0;i<(low?8:5);i++)room.zones.push({x:clamp(ME.x+(i?rand(-3,3):0),-room.hw+.5,room.hw-.5),z:clamp(ME.z+(i?rand(-2.4,2.4):0),-room.hh+.5,room.hh-.5),r:1,d:.85+i*.1,t:0,dmg:1,boom:1});break;
    case'line':for(let i=1;i<7;i++)room.zones.push({x:e.x+Math.cos(a)*i*1.25,z:e.z+Math.sin(a)*i*1.25,r:.85,d:.4+i*.1,t:0,dmg:1,boom:1});break;
    case'lanes':{const n=low?3:2;for(let i=-n;i<=n;i++)room.lanes.push({x:e.x,z:e.z,a:a+i*(low?.4:.5),len:10,w:.7,d:.9,t:0,dmg:1,thorn:1})}break;
    case'summon':if(room.en.length<4)for(let i=0;i<2;i++)addEnemy(0,clamp(e.x+(i?2.4:-2.4),-room.hw+1,room.hw-1),e.z+rand(0,1.5));else for(let i=0;i<8;i++)shot(e.x,e.z,i/8*6.283,3,spr);SND.play('curse');break;
    case'slam':e.slam=e.i===2?2:choice([-1,1]);e.tm=.5;room.zones.push({x:e.x,z:e.z,r:.5,d:0,t:0,wave:1,dmg:1});shake(.3);SND.play('boom');break;
    case'spin':e.tm=low?2.6:2;e.shotT=0;break}}

// ---------------------------------------------------------------- the room
function clearRoom(){const room=R.room;if(room.cleared)return;room.cleared=1;More.roomClear(R,api);
  const ty=room.type;
  if(ty==='fight')for(let i=0;i<4+R.k;i++)drop(rand(-2,2),rand(-2,1),'kemik',1);
  if(ty==='loot'){const m=DB.land[R.k].m;for(let i=0;i<4;i++){drop(rand(-2,2),rand(-2,1),choice(['odun','tas',m,m]),2)}drop(0,-1,'bez',1+irand(2))}
  if(ty==='heal'){drop(-.6,-1,'kalp',1);drop(.6,-1,'kalp',1)}
  if(ty==='card')room.cardAt={x:0,z:-1.2};
  if(has('sofra')&&Math.random()<.3&&R.hp<R.max&&ty!=='shop'&&ty!=='tut')heal(1);
  Trail.cleared(room,R,api);
  if(ty==='tut'||ty==='boss')return;
  room.doors=room.next.slice();SND.play('page')}
async function cardPick(){const all=Object.keys(DB.cards).filter(c=>!R.cards.includes(c)&&!(c==='yarim'&&R.hp>=R.max)),n=S.tree.includes('ikikart')?3:2,l=shuffle(all).slice(0,n);if(!l.length){for(let i=0;i<4;i++)drop(ME.x+rand(-.8,.8),ME.z+rand(-.8,.4),'kemik',3);return}SND.play('card');
  const c=await new Promise(res=>panel(`<div class="card"><h2>${t('Pick a card','Bir kart seç')}</h2><div class="pick">${l.map(k=>`<button class="tarot" data-k="c" data-v="${k}">${img('@c_'+k)}<b>${T(DB.cards[k].n)}</b><small>${T(DB.cards[k].d)}</small></button>`).join('')}</div></div>`,{c:v=>{shut();res(v)}},{close:null,keep:{}}));
  R.cards.push(c);if(c==='kalp'){R.max++;R.hp++}if(c==='yarim'){R.cards.pop();heal(2)}if(c==='borc'){R.max=Math.max(1,R.max-1);R.hp=Math.min(R.hp,R.max)}hudDirty=true}
function shopSheet(){const price={heal:6,card:14,heart:22,bez:8,ink:5,curse:10},name={heal:[T(['Heal two hearts','İki kalp iyileş']),'i_kalp'],card:[t('A card','Bir kart'),'i_kart'],heart:[t('One more heart','Bir kalp fazla'),'i_kalp'],bez:[t('3 cloth','3 bez'),'i_bez'],ink:[t('Fill the ink','Mürekkebi doldur'),'@c_dolu'],curse:[t('Another curse','Başka lanet'),'@u_karga']},have=(S.res.kemik||0)+(R.loot.kemik||0),room=R.room;
  sheet(T(M_),`<p><i>“${T(choice(DB.mag))}”</i></p><p>${img('i_kemik','style="width:20px;display:inline;vertical-align:middle"')} <b>${have}</b></p>${room.stock.map(k=>`<div class="it">${img(name[k][1])}<div><b>${name[k][0]}</b><small>${price[k]} ${T(DB.res.kemik)}</small></div><button class="btn go" data-k="b" data-v="${k}" ${have>=price[k]?'':'disabled'}>${t('Buy','Al')}</button></div>`).join('')}`,
   {b:async v=>{let c=price[v];const l=Math.min(c,R.loot.kemik||0);R.loot.kemik=(R.loot.kemik||0)-l;c-=l;S.res.kemik-=c;room.stock.splice(room.stock.indexOf(v),1);hudDirty=true;SND.play('pick');
     if(v==='heal')heal(2);if(v==='heart'){R.max++;R.hp++}if(v==='bez')R.loot.bez=(R.loot.bez||0)+3;if(v==='ink')R.ink=100;if(v==='curse')R.curse=choice(S.curses.filter(c=>c!==R.curse))||R.curse;
     if(v==='card'){shut();await cardPick()}else shopSheet()}})}

// ---------------------------------------------------------------- the end of a night
function takeHome(part){const won=part>=1;if(More.keepAll()||Doc.on('d2','b'))part=1;More.runEnd(R,won);for(const[k,n]of Object.entries(R.loot)){const v=Math.round(n*part*More.lootMul());if(v>0)gain(k,v)}for(const f of R.saved)Camp.join(f)}
function home(){const tut=R.kind==='tut';Herd.nightOver(R);R=null;Main.mode='camp';if(!tut){S.runs++;S.tod=Math.max(S.tod,.05);for(const f of S.fol){if(S.empty<S.day)f.hun=clamp(f.hun-12,0,100)}for(const b of S.bld)if(b.type==='tarla'&&b.wet)b.grow=Math.min(1,b.grow+.45);S.tod+=.22;if(S.tod>=1)Camp.newDay()}
  Camp.enter();save();SND.music('camp')}
const lootLine=part=>Object.entries(R.loot).filter(([,n])=>Math.round(n*part)>0).map(([k,n])=>`<span class="cost">${img('i_'+k)}${Math.round(n*part)}</span>`).join('')||'-';
async function fell(){const part=.6;Trail.fell(R);await ask(t('You fell','Devrildin'),`<p>${T(choice(DB.fell))}</p><p>${lootLine(part)}</p>`,[{k:1,n:t('Home','Obaya'),go:1}]);takeHome(part);home()}
async function final(f){const w=await ask(t('What do you take?','Yanına ne alıyorsun?'),'',S.weps.map(q=>({k:q,ic:'w_'+q,n:T(DB.weap[q].n),d:T(DB.weap[q].d)})));const comp=await More.pickComp();begin(f===4?3:2,'final',{w,e:choice(['keskin','soguk','murekkep','ac'])});R.fin=f;More.runStart(R,comp);Trail.runStart(R);M.go('boss');for(let i=0;i<2+(R.gifts||0);i++)await cardPick()}
async function victory(){if(!R)return;const k=R.k,sp=R.kind==='spirit';SND.play('win');if(R.kind==='final'){const f=R.fin;R.loot.kiymik=(R.loot.kiymik||0)+6;takeHome(1);home();Main.finale(f===4?'k':'f');return}
  if(R.kind==='dark'||R.kind==='endless'){await Trail.afterBoss(R,api,{lootLine,takeHome,home});return}
  if(!sp){const first=!S.guard.includes(k);if(first)S.guard.push(k);const f=Camp.makeFollower();R.saved.push(f);R.loot.bez=(R.loot.bez||0)+3;R.loot.kemik=(R.loot.kemik||0)+10;R.loot[DB.land[k].m]=(R.loot[DB.land[k].m]||0)+5;
    const un=[['tokmak','kor'],['igne','ninni'],['yelpaze',null],['zincir',null]][k];if(un[0]&&!S.weps.includes(un[0]))S.weps.push(un[0]);if(un[1]&&!S.curses.includes(un[1]))S.curses.push(un[1]);if(first)S.pts++;
    await ask(T(DB.land[k].g),`<p>${first?t('The way to '+DB.land[k].s[0]+' is open.','Yol açıldı: '+DB.land[k].s[1]+'.'):t('A soul follows you home.','Bir can peşine takıldı.')}</p>${first&&un[0]?`<p>${t('New: ','Yeni: ')}${T(DB.weap[un[0]].n)}</p>`:''}<p>${lootLine(1)}</p>`,[{k:1,n:t('Home','Obaya'),go:1}])}
  else{await talk([DB.fall[k]]);
    const v=await ask(T(DB.land[k].s),'',['k','f'].map(q=>({k:q,n:T(DB.spare[k][q])})));S.spare[k]=v;Camp.lean(v==='k'?25:-25);await talk([[null,DB.spare[k][v+'r']]]);
    if(!S.spirit.includes(k))S.spirit.push(k);S.pts+=2;R.loot.kemik=(R.loot.kemik||0)+25;R.loot.bez=(R.loot.bez||0)+5;if(k===0&&!S.weps.includes('orak'))S.weps.push('orak');if(k===2&&v==='k')Camp.faithAll(30);
    await talk(DB.bell[k+1])}
  takeHome(1);home()}

// ---------------------------------------------------------------- a step of the clock
function update(dt){const room=R.room,real=dt;Trail.fx(room,dt,R);if(R.stop>0){R.stop-=dt;dt*=.05}else if(R.slowT>0){R.slowT-=dt;dt*=.35}room.t+=dt;ME.sq*=Math.pow(.0008,real);ME.lag=lerp(ME.lag||0,ME.mv*.4+(ME.roll?1:0),Math.min(1,real*8));ME.yaw=lerp(ME.yaw||0,ME.face<0?3.14159:0,Math.min(1,real*17));
  if(ME.dead){ME.dead=Math.min(1,ME.dead+dt*1.4);parts(dt);if(ME.dead>=1&&!R.over){R.over=1;fell()}return}
  const[ax,ay,m]=axis();ME.cd-=dt;ME.rcd-=dt;ME.comboT-=dt;ME.inv=Math.max(0,ME.inv-dt);ME.fl=Math.max(0,ME.fl-dt*5);
  const sp=4.3*(has('ruzgar')?1.18:1)*(R.hex.agir?.86:1)*(S.cloak==='kemik'?.9:1)*(ME.atk?.45:1);
  ME.mv=lerp(ME.mv,m>.15?1:0,Math.min(1,dt*12));ME.t+=dt*(m>.15?1:.4);
  if(ME.roll>0){ME.gt=(ME.gt||0)+dt;if(ME.gt>.045){ME.gt=0;(ME.ghost=ME.ghost||[]).push({x:ME.x,z:ME.z,r:ME.roll,t:0})}ME.roll+=dt/(has('sis')?.42:.3);ME.x+=ME.rdx*10*dt;ME.z+=ME.rdz*10*dt;if(ME.roll>=1){ME.roll=0;ME.sq=.2;ME.inv=Math.max(ME.inv,.08)}}
  else if(m>.1){ME.x+=ax*sp*dt;ME.z+=ay*sp*dt;if(!ME.atk&&Math.abs(ax)>.2)ME.face=ax<0?-1:1;if((ME.step=(ME.step||0)+dt)>.27){ME.step=0;SND.play('step')}}
  ME.x+=ME.vx*dt;ME.z+=ME.vz*dt;ME.vx*=Math.pow(.002,dt);ME.vz*=Math.pow(.002,dt);bound(ME,.35);
  // the buttons
  $('b2').hidden=$('b3').hidden=false;const nearMag=room.mag&&Math.hypot(room.mag.x-ME.x,room.mag.z-ME.z)<2,cost=DB.curse[R.curse].c*(has('ofke')?.7:1)*More.costMul(R);
  setButton(0,nearMag?'i_zil':'w_'+R.weapon,nearMag?t('Trade','Takas'):'');setButton(1,'@u_'+R.curse,T(DB.curse[R.curse].n),R.ink<cost);setButton(2,'@dodge',t('Dodge','Sıyrıl'),ME.rcd>0);
  const hc=Trail.heavyCost(R);setButton(3,'@heavy','',R.ink<hc||ME.cd>.1);if(took(3)&&ME.cd<=0.1&&!ME.roll){if(R.ink>=hc){R.ink-=hc;hudDirty=true;Trail.heavy(R,api)}else SND.play('bad')}
  if(took(2)&&ME.rcd<=0&&!ME.roll)dodge();
  if(nearMag){if(took(0)){shopSheet();return}}else if((took(0)||In.b[0])&&ME.cd<=0&&!ME.roll)attack();
  if(took(1))curse();
  More.compUpdate(dt,R,api);
  if(room.post&&!room.post.read&&room.cleared&&Math.hypot(ME.x-room.post.x,ME.z-room.post.z)<1){Tale.readPost(R,room);return}
  if(room.alt&&!room.used&&room.cleared&&Math.hypot(ME.x-room.alt.x,ME.z-room.alt.z)<1.1){(More.ROOMS.includes(room.type)?More:Trail).visit(room,R,api);return}
  if(ME.atk){const a=ME.atk;a.t+=dt;if(!a.hit&&a.t>a.d*.4){a.hit=1;strike(a)}if(a.t>=a.d)ME.atk=null}
  Trail.step(room,dt,R,api);
  for(const e of room.en.slice())enemy(e,dt);
  const b=room.boss;if(b&&!b.dead)boss(b,dt);
  // keep bodies apart
  const all=foes();for(let i=0;i<all.length;i++){const e=all[i];for(let j=i+1;j<all.length;j++){const o=all[j],dx=o.x-e.x,dz=o.z-e.z,d=Math.hypot(dx,dz)||.01,m2=e.r+o.r;if(d<m2){const q=(m2-d)/d*.5;if(!e.boss){e.x-=dx*q;e.z-=dz*q}if(!o.boss){o.x+=dx*q;o.z+=dz*q}}}
    const dx=ME.x-e.x,dz=ME.z-e.z,d=Math.hypot(dx,dz)||.01,m2=e.r+.25;if(d<m2&&!ME.roll&&!(e.y>.3)){ME.x+=dx/d*(m2-d);ME.z+=dz/d*(m2-d)}}
  for(let i=room.shots.length-1;i>=0;i--){const s=room.shots[i];s.t+=dt;s.life-=dt;
    if(s.home){const n=nearest(20);if(n){const want=Math.atan2(n.z-s.z,n.x-s.x),cur=Math.atan2(s.vz,s.vx),v=Math.hypot(s.vx,s.vz),na=cur+clamp(Math.atan2(Math.sin(want-cur),Math.cos(want-cur)),-s.home*dt,s.home*dt);s.vx=Math.cos(na)*v;s.vz=Math.sin(na)*v}}
    if(s.back&&s.t>s.back){const a=Math.atan2(ME.z-s.z,ME.x-s.x);s.vx=lerp(s.vx,Math.cos(a)*11,dt*7);s.vz=lerp(s.vz,Math.sin(a)*11,dt*7);if(s.t>s.back*2){s.hitSet=s.hitSet||null;if(Math.hypot(ME.x-s.x,ME.z-s.z)<.6)s.life=0}if(s.t>s.back&&!s.turned){s.turned=1;s.seen=new Set()}}
    s.x+=s.vx*dt;s.z+=s.vz*dt;let gone=s.life<=0||Math.abs(s.x)>room.hw+.8||Math.abs(s.z)>room.hh+.8||!s.fly&&room.blocks.some(b=>Math.hypot(b.x-s.x,b.z-s.z)<b.r*.85);
    if(!gone){if(s.me){for(const e of foes().slice()){if(Math.hypot(e.x-s.x,e.z-s.z)<e.r+s.r){s.seen=s.seen||new Set();if(s.seen.has(e))continue;s.seen.add(e);if(hurtFoe(e,s.dmg,s.vx*.12,s.vz*.12,1)){SND.play('hit');if(!s.pierce){gone=1;break}}}}}
      else if(Math.hypot(ME.x-s.x,ME.z-s.z)<.42&&!ME.roll){hurtMe();gone=1}}
    if(gone){burst(s.x,.55,s.z,2);room.shots.splice(i,1)}}
  for(let i=room.zones.length-1;i>=0;i--){const z=room.zones[i];z.t+=dt;
    if(z.wave){z.r+=dt*8.5;const d=Math.hypot(ME.x-z.x,ME.z-z.z);if(Math.abs(d-z.r)<.3)hurtMe();if(z.r>10)room.zones.splice(i,1);continue}
    if(z.src&&z.src.dead){room.zones.splice(i,1);continue}
    if(z.t<z.d)continue;
    if(!z.done){z.done=1;if(z.me){for(const e of foes().slice())if(Math.hypot(e.x-z.x,e.z-z.z)<z.r+e.r)hurtFoe(e,z.dmg,0,0)}else if(Math.hypot(ME.x-z.x,ME.z-z.z)<z.r+.12)hurtMe(z.src);
      if(z.boom){burst(z.x,.3,z.z,9);SND.play('boom');shake(.1)}}
    if(z.burn){z.burn-=dt;z.tick=(z.tick||0)+dt;if(z.tick>.5){z.tick=0;for(const e of foes().slice())if(Math.hypot(e.x-z.x,e.z-z.z)<z.r+e.r)hurtFoe(e,z.dmg*.5,0,0)}if(z.burn<=0)room.zones.splice(i,1)}
    else if(z.t>z.d+.28)room.zones.splice(i,1)}
  for(let i=room.lanes.length-1;i>=0;i--){const l=room.lanes[i];l.t+=dt;if(l.t>=l.d&&!l.done){l.done=1;if(l.thorn){SND.play('rip');const dx=ME.x-l.x,dz=ME.z-l.z,u=dx*Math.cos(l.a)+dz*Math.sin(l.a),v=Math.abs(-dx*Math.sin(l.a)+dz*Math.cos(l.a));if(u>0&&u<l.len&&v<l.w/2+.15)hurtMe()}}if(l.t>l.d+(l.thorn?.4:0))room.lanes.splice(i,1)}
  for(const h of room.haz)if(!ME.roll&&!has('tuz')&&Math.hypot(ME.x-h.x,(ME.z-h.z)*1.4)<h.r)hurtMe();
  for(let i=room.drops.length-1;i>=0;i--){const q=room.drops[i];q.t+=dt;const d=Math.hypot(ME.x-q.x,ME.z-q.z);if(q.res==='kalp'&&R.hp>=R.max)continue;
    if(q.t>.45&&(d<2.2||room.cleared)){const v=Math.min(1,dt*(5+q.t*4));q.x+=(ME.x-q.x)*v;q.z+=(ME.z-q.z)*v}
    if(q.t>.45&&d<.55){if(q.res==='kalp')heal(1);else{R.loot[q.res]=(R.loot[q.res]||0)+q.n;SND.play('pick');hudDirty=true}room.drops.splice(i,1)}}
  parts(dt);
  // the room is done
  if(!room.cleared){if(b){if(b.dead&&b.boss==='e'){room.boss=null;for(const e of room.en.splice(0))burst(e.x,.6,e.z,8);room.shots=[];room.lanes=[];room.zones=[];clearRoom()}else if(b.dead&&!R.over){room.cleared=1;room.shots=[];room.lanes=[];room.zones=[];for(const e of room.en.splice(0))burst(e.x,.6,e.z,8);R.over=1;setTimeout(()=>victory(),1500)}}
    else if(!room.en.length){if(room.waves.length)wave();else if(!room.hold)clearRoom()}}
  if(room.tied&&!room.tied.free&&room.cleared&&Math.hypot(ME.x-room.tied.x,ME.z-room.tied.z)<1.1)freeTied();
  if(room.cardAt&&Math.hypot(ME.x-room.cardAt.x,ME.z-room.cardAt.z)<.8){room.cardAt=null;cardPick()}
  if(room.cleared)for(const d of room.doors)if(Math.abs(ME.x-d.x)<.9&&ME.z<-room.hh+1){if(d.type==='boss'){M.go('boss',d.i);if(R.kind==='spirit'){talk(DB.meet[R.k])}}else M.go(d.type,d.i);return}
  R.over=R.over||0}
async function freeTied(){const q=R.room.tied;q.free=1;burst(q.x,.7,q.z,14,'bit1');SND.play('rip');R.rescued=1;const name=Camp.nameOf(q.f);
  if(R.kind==='tut'){S.flags.first=1;await talk([[[name,name],choice(DB.saved)],...DB.first]);Camp.join(q.f);S.flags.intro=1;R.room.tied=null;home();return}
  R.saved.push(q.f);await talk([[[name,name],choice(DB.saved)]]);if(R.room.tied===q)q.gone=2.2}
function parts(dt){const P=R.room.parts;for(let i=P.length-1;i>=0;i--){const p=P[i];p.life-=dt;if(!p.flat){p.x+=p.vx*dt;p.y+=p.vy*dt;p.z+=p.vz*dt;p.vy-=11*dt;p.r+=dt*8;if(p.y<0){p.y=0;p.vy=0;p.vx*=.8;p.vz*=.8}}if(p.life<=0)P.splice(i,1)}}

// ---------------------------------------------------------------- the stage
function draw(){const room=R.room,T0=R.dark?DARK:TONE[R.k],c=G.cam,e=G.env,T_=room.t;frame(c,lerp(.86,.7,clamp(R.slowT*1.6,0,1))*(room.boss?innerHeight<520?1.16:1.04:1));R.kx=(R.kx||0)*.8;R.kz=(R.kz||0)*.8;
  const halfW=Math.tan(c.fov/2)*c.d*G.aspect,mx=Math.max(0,room.hw+1.6-halfW),mz=Math.max(.3,room.hh-(innerWidth>innerHeight?2.8:3.4));
  c.x=lerp(c.x,clamp(ME.x,-mx,mx),.14);c.z=lerp(c.z,clamp((room.boss&&!room.boss.dead?lerp(ME.z,room.boss.z,.42)-(innerHeight<520?.45:1.1):ME.z-.8),-mz-(room.doors.length||room.boss?1.3:0),mz),.08);c.y=.5;c.yaw=0;c.sh*=.86;if(c.sh<.01)c.sh=0;if(opt.shake!==0){c.x+=R.kx;c.z+=R.kz}
  e.amb=T0.amb.map(v=>v*1.06);e.rim=RIM[R.k];e.rk=.6;e.bounce=T0.fog.map(v=>v*2.1);e.sky0=T0.s0;e.sky1=T0.s1;e.fog=T0.fog;e.night=R.dark?.9:R.k===1||R.k===3?.7:.45;e.shade=.4;e.sx=.45;e.sz=.3;
  G.begin();const L=e.lights;L.push({x:ME.x,z:ME.z,r:4,c:[1,.85,.75],i:R.dark?.7:.4});
  for(const l of room.lamps){const f=1+Math.sin(T_*8+l.x)*.05;L.push({x:l.x,z:l.z,r:3.6*f,c:LAMP[R.k],i:R.dark?1:.7});G.glow(l.x,.95,l.z+.1,1.35*f,LAMP[R.k],.42)}
  for(const s of room.shots.slice(0,10)){L.push({x:s.x,z:s.z,r:1.9,c:s.me?[.6,.4,1]:[1,.4,.2],i:.7});G.glow(s.x,.55,s.z,.55,s.me?[.6,.45,1]:[1,.4,.25],.5)}
  if(R.k===3)for(const q of room.haz)L.push({x:q.x,z:q.z,r:2.2,c:[1,.45,.15],i:.7});
  for(const q of room.zones)if(q.burn&&q.done)L.push({x:q.x,z:q.z,r:2.6,c:[1,.5,.2],i:.8});
  // far hills of the land behind the wall
  for(let i=0;i<7;i++){const x=(i-3)*3.4+(i%2);G.plate(x,0,-room.hh-4.2-(i%3)*.5,0,-.16,{ns:1,k:-1});G.part(i%2?'wallA':'wallB',mat(0,0,0,1.5+(i%3)*.25),{t:[.42,.3,.55]})}
  Trail.back(room,T_,R);
  // the frame of the room
  for(const[n,x,z,s]of room.walls){G.plate(x,0,z,0,-.16,{ns:z>room.hh,k:0});const near=z>room.hh&&Math.abs(x-ME.x)<1.6;G.part(n,mat(0,0,Math.sin(T_*.9+x*3)*.008,s),near?{a:.45,ns:1}:undefined)}
  for(const d of room.doors){G.plate(d.x,0,-room.hh-.45,0,RIG.lean(Math.min(1,(T_-(room.doorT=room.doorT||T_))*2.2)));G.part('door',mat(0,0,0,.85));G.plate(d.x,.55+Math.sin(T_*3+d.x)*.08,-room.hh-.3,0,-.1,{ns:1,full:1,nf:1});G.part(Trail.IC(R.k)[d.type],mat(0,0,0,d.type==='rescue'?.6:d.type==='boss'?1:Trail.IS[d.type]||1.05),{ns:1,gl:1.2});G.lay('disc',d.x,-room.hh+.45,{sx:.8,sz:.45,t:[1,.8,.4],a:.28+Math.sin(T_*4)*.08,gl:1.2})}
  for(const h of room.haz)G.lay('hazard',h.x,h.z,{sx:h.r*1.25});
  for(const[n,x,z,s]of room.tufts||[]){G.plate(x,0,z,0,-.16,{ns:1});G.part(n,mat(0,0,Math.sin(T_*1.5+x*2+z)*.09,s),n==='grass'||n==='fern'?{t:[[.86,.36,.38],[.3,.75,.72],[.92,.8,.6],[.6,.22,.2]][R.k]}:undefined)}
  Trail.under(room,T_,R);
  for(const z of room.zones){if(z.wave){G.lay('ring',z.x,z.z,{sx:z.r,sz:z.r,t:[1,.75,.4],a:.85,gl:1.2});continue}const p=z.d?clamp(z.t/z.d,0,1):1;
    if(!z.done){G.lay('disc',z.x,z.z,{sx:z.r,sz:z.r*.9,t:z.me?[.6,.4,1]:[.95,.12,.18],a:.18+p*.45,gl:1.15});if(!z.me)G.lay('ring',z.x,z.z,{sx:z.r*(2-p),sz:z.r*(2-p)*.9,t:[1,.8,.6],a:.6*p,gl:1.2})}
    else if(z.burn){G.lay('disc',z.x,z.z,{sx:z.r,sz:z.r*.85,t:[1,.45,.12],a:.55,gl:1.3});for(let i=0;i<3;i++){G.plate(z.x+Math.cos(i*2.1)*z.r*.5,0,z.z+Math.sin(i*2.1)*z.r*.35,0,-.16,{ns:1});G.part('flame',mat(0,0,0,.7,.6+Math.sin(T_*13+i*2)*.15),{gl:1.3,ns:1})}}
    if(z.done&&z.thorn){G.plate(z.x,0,z.z,0,-.16);G.part('thorn',mat(0,0,0,.9,.9*Math.min(1,(z.t-z.d)*9)))}}
  for(const l of room.lanes){const p=clamp(l.t/l.d,0,1);G.lay('lane',l.x,l.z,{r:l.a,sx:l.len/2,sz:l.w/.6,t:[.95,.14,.2],a:.15+p*.4,gl:1.15});
    if(l.done&&l.thorn)for(let i=1;i<l.len;i+=.9){const x=l.x+Math.cos(l.a)*i,z=l.z+Math.sin(l.a)*i;if(Math.abs(x)<room.hw+.3&&Math.abs(z)<room.hh+.3){G.plate(x,0,z,0,-.16);G.part('thorn',mat(0,0,0,.9))}}}
  for(const u of room.urns)if(u.hp){G.plate(u.x,0,u.z,0,-.16);G.part('urn',mat(0,0,0,.9))}else G.lay('crack',u.x,u.z,{sx:.5,a:.6});
  for(const q of room.drops){const bob=Math.abs(Math.sin(q.t*4))*.2*Math.max(0,1-q.t*.6)+.05;G.plate(q.x,bob,q.z,0,-.14,{ns:1});G.part('i_'+q.res,mat(0,0,0,.62),{gl:1.15,ns:1});G.lay('blob',q.x,q.z,{sx:.5,sz:.25,t:[.05,0,.08],a:.35,gl:1})}
  if(room.cardAt){G.plate(room.cardAt.x,.25+Math.sin(T_*3)*.12,room.cardAt.z,0,-.1);G.part('i_kart',mat(0,0,Math.sin(T_*1.7)*.12,1.4),{gl:1.3});G.lay('ring',room.cardAt.x,room.cardAt.z,{sx:.8,sz:.5,r:T_,t:[1,.85,.5],a:.7,gl:1.2})}
  if(room.tied){const q=room.tied;if(q.gone!==undefined){q.gone-=.016;if(q.gone<0)room.tied=null}
    RIG.fol(q.f,{x:q.x,z:q.z,t:T_,pose:q.free?'cheer':'tied',a:q.gone!==undefined?clamp(q.gone,0,1):1});if(!q.free){G.lay('rug',q.x,q.z,{sx:.7});if(room.cleared)RIG.bub(q.x,q.z,1.6,'hrt',T_)}}
  if(room.mag){RIG.mag({x:room.mag.x,z:room.mag.z,t:T_});G.lay('rug',room.mag.x,room.mag.z+.5,{sx:1.2})}
  for(const f of room.en){const big=f.big||1,born=f.st==='born',y=f.y+(['fly','swoop','spread','thrower'].includes(f.b)&&R.k!==2&&!f.hue?.15:0);
    const o={x:f.x,y,z:f.z,yaw:f._y=lerp(f._y===undefined?(f.face>0?0:3.14159):f._y,f.face>0?0:3.14159,.3),t:f.t,mv:f.frz>0?0:f.mv,k:f.k,fl:Math.min(1,f.fl),sq:(born?Math.max(0,f.tm)*.6:f.sq||0)+(f.sqh||0)*1.3,roll:f.roll,fuse:f.fuse,a:born?1-f.tm:1,tint:f.frz>0?[.7,.8,1.6]:f.slow>0?[.8,.9,1.3]:f.tint||f.hue,s:(born?clamp(1-f.tm,0.05,1):1)*big};
    RIG.E[R.k][f.spr](o);Trail.bar(f);G.lay('blob',f.x,f.z,{sx:f.r*2,sz:f.r,t:[.05,0,.08],a:.45,gl:1});if(born)G.lay('ring',f.x,f.z,{sx:f.r*(1+f.tm),sz:f.r*(.8+f.tm),r:T_*3,t:[1,.3,.3],a:.7,gl:1.2})}
  const b=room.boss;if(b&&!b.dead){const born=b.st==='born';const o={...b,yaw:b._y=lerp(b._y||0,b.boss!=='s'&&b.i!==4&&b.face<0?3.14159:0,.2),s:(born?clamp(1.1-b.tm*.6,.1,1):b.boss==='s'?.9:b.boss==='e'?1.95:1)*(b.big||1),fl:Math.min(.3,b.fl*.4),tint:b.frz>0?[.7,.8,1.6]:undefined,a:1,y:0,sq:(b.sqh||0)*.35,rot:0,roll:b.boss==='e'&&b.atk==='dash'&&b.st==='do'?b.t*14:0,mv:b.mv,t:b.t};if(R.dark&&!o.tint)o.tint=[.78,.8,1.25];
    (b.boss==='e'?RIG.E[b.i][[1,2,0,1][b.i]]:(b.boss==='g'?RIG.Gd:RIG.Sp)[b.i])(o);G.lay('blob',b.x,b.z,{sx:b.r*2.6,sz:b.r*1.3,t:[.05,0,.08],a:.5,gl:1})}
  for(const s of room.shots){const a=Math.atan2(-s.vz,s.vx)+(s.spin?s.t*s.spin:0);G.plate(s.x,.55,s.z,0,-.1,{ns:1,nf:1});G.part(s.s,mat(0,0,a,s.s==='bBlade'&&s.back?1.2:1),{gl:1.2,ns:1});G.lay('blob',s.x,s.z,{sx:.45,sz:.25,t:s.me?[.5,.3,1]:[1,.2,.2],a:.5,gl:1})}
  for(const p of room.parts){if(p.flat){const k=1-p.life/p.max;G.lay('ring',p.x,p.z,{sx:p.size*(.35+k*.65),sz:p.size*(.3+k*.55),a:1-k,t:[1,.9,.75],gl:1.2});continue}G.plate(p.x,p.y,p.z,0,-.1,{ns:1});G.part(p.s,mat(0,0,p.r,p.sc||1),{ns:1,a:Math.min(1,p.life*4)})}
  More.draw(room,T_);Tale.drawPost(room,T_);More.compDraw(R);
  // the ram
  const a=ME.atk;let arm=0;if(a){const k=a.t/a.d,dir=a.c===1?-1:1;arm=k<.4?lerp(.35,2.3,k/.4):lerp(2.3,-1.1,Math.min(1,(k-.4)/.3));if(dir<0)arm=1.1-arm;
    if(k>.38&&k<.85){const sw=a.w.sp==='stab'?.45:1;G.lay('slash',ME.x,ME.z,{r:ME.ang,sx:a.reach/1.65,sz:a.reach/1.6*sw*Math.min(1.3,a.w.arc/2.2)*(dir),a:1-(k-.38)*1.7,gl:1.3,y:.5});const g=(k-.38)/.47,b=1+a.c*.12;G.lay('slash2',ME.x,ME.z,{r:ME.ang+(dir>0?-1:1)*(1-g)*.5,sx:a.reach/2.1*b*(.82+g*.22),sz:a.reach/2*b*sw*Math.min(1.35,a.w.arc/2)*dir,a:(1-g)*.85,t:a.c===2?[1,.55,.35]:[1,.93,.8],gl:1.25,y:.62})}}
  for(const g of ME.ghost||[])if(g.t<.24)RIG.ram({x:g.x,z:g.z-.02,t:ME.t,mv:0,yaw:ME.yaw,roll:g.r,cloak:S.cloak,lean:0,a:.34*(1-g.t/.24),fl:0});
  Trail.over(room,T_,R);
  G.lay('blob',ME.x,ME.z,{sx:1,sz:.5,t:[.08,0,.12],a:.5,gl:1});G.lay('sel',ME.x,ME.z,{sx:.62,sz:.42,r:ME.ang,a:.3,t:[1,.85,.6],gl:1.2});
  RIG.ram({x:ME.x,z:ME.z,t:ME.t,mv:ME.roll?0:ME.mv,yaw:ME.yaw||0,sq:ME.sq||0,lag:ME.lag||0,tilt:a?(a.t/a.d<.4?.16:-.2):0,w:ME.roll||ME.dead?null:R.weapon,atk:a?{a:arm}:null,roll:ME.roll,cloak:S.cloak,lean:S.lean/100,fl:ME.fl,a:ME.inv>0&&!ME.roll&&Math.sin(T_*40)>0?.55:1,dead:ME.dead||0,wool:R.wool>0,blink:T_%3<.1});
  G.end()}
const shake=v=>{if(opt.shake!==0)G.cam.sh=Math.max(G.cam.sh,v)};
const api={ME,has,hurtFoe,nearest,shot,ring,drop,heal,addEnemy,foes,cardPick,wave,clear:clearRoom,zone:z=>R.room.zones.push({t:0,...z})};
return{final,api,bossName,stage,spawnBoss,shake,burst,LAMP,clearRoom,start,begin,tutorial,update,draw,abort(){R=null},get R(){return R},ME,cardPick,go:t=>M.go(t),repage(){if(R){G.page(1,ART.land.list(R.k));G.ground(ART.land.ground(R.k,R.room.hw,R.room.hh,R.room.seed,R.room.next.length?R.room.next.map(d=>d.x):[0]))}}}
})();
