'use strict';
/* Last Isle: move with the left thumb, aim and fire with the right. Flags, team fight, or the last one standing on a shrinking island; on foot or in tanks. */
const $=id=>document.getElementById(id),TAU=Math.PI*2,hyp=Math.hypot,cl=(v,a,b)=>Math.max(a,Math.min(b,v)),R=(a,b)=>a+Math.random()*(b-a);
const TR=(window.Lang?String(Lang.now||Lang.get&&Lang.get()||navigator.language):navigator.language||'').slice(0,2)==='tr',t=(en,tr)=>TR?tr:en;
const KEY='sonada',D={mode:'royale',man:1,map:0,level:1,three:1,snd:1,wins:0,games:0,kills:0,col:-1,hat:0,skin:0};
const SWATCH=['#e84a3c','#f29a2e','#f6d12f','#46b86a','#2e9bd6','#7a5cd6','#e85aa8','#f2f2f2'];
try{const o=JSON.parse(localStorage.getItem(KEY)||'{}');for(const k in D)if(typeof o[k]===typeof D[k])D[k]=o[k]}catch(e){}
const save=()=>{try{localStorage.setItem(KEY,JSON.stringify(D))}catch(e){}};
let ac=null;const beep=(f,d=.08,v=.08,type='square')=>{if(!D.snd)return;try{ac=ac||new AudioContext;const o=ac.createOscillator(),g=ac.createGain();o.type=type;o.frequency.value=f;g.gain.setValueAtTime(v,ac.currentTime);g.gain.exponentialRampToValueAtTime(.001,ac.currentTime+d);o.connect(g).connect(ac.destination);o.start();o.stop(ac.currentTime+d)}catch(e){}};

const GUNS={gun:{n:['Cannon','Top'],ic:'●',cd:.6,dmg:18,v:720,life:1.1},
  mg:{n:['Machine gun','Makineli'],ic:'≫',cd:.13,dmg:6,v:820,life:.8,ammo:60,c:'#ffd23a'},
  scatter:{n:['Scatter','Saçma'],ic:'⋔',cd:.85,dmg:10,v:680,life:.42,ammo:14,many:5,c:'#ff9a3c'},
  rocket:{n:['Rocket','Roket'],ic:'➤',cd:1.2,dmg:46,v:520,life:1.6,ammo:6,blast:130,c:'#ff4a3a'},
  rail:{n:['Long gun','Uzun namlu'],ic:'➶',cd:1.15,dmg:42,v:1500,life:.9,ammo:8,c:'#9b7bff'}};
const LOOT={mg:1,scatter:1,rocket:1,rail:1,med:1,shield:1,boost:1},LOOTIC={med:['✚','#3fce50'],shield:['⛨','#22c3dd'],boost:['⚡','#ffd23a']};
const TEAMC=['#2f7dff','#ff4a3a'],FFA=['#2f7dff','#ff4a3a','#3fce50','#ffc21a','#9b55e8','#22c3dd','#ff8a1f','#ff62b0','#a8d82a','#a8754a'];
const BOTN=['Rex','Mia','Zed','Nova','Kaz','Luna','Bolt','Pip','Vex','Ivy','Duke'];
/** How far a tank sees others; and which tank is this phone's. */
const VIEW=620;let ME=0;

let G=null;
const cellOf=v=>cl(Math.floor(v/CELL),0,N-1),at=(x,y)=>G.grid[cellOf(y)][cellOf(x)],solid=c=>c==='#'||c==='x',blocked=c=>c==='#'||c==='x'||c==='~';
/** Centres of every cell holding one of these letters. */
const spots=set=>{const l=[];G.grid.forEach((r,j)=>r.forEach((c,i)=>{if(set.includes(c))l.push([(i+.5)*CELL,(j+.5)*CELL])}));return l};
/** [names]: the people at this game, the host first; everyone else is a machine. */
function newGame(names=['']){const m=MAPS[D.map],royale=D.mode==='royale',n=royale?12:8,grid=field(m,D.mode);G={m,map:D.map,man:!!D.man,mode:D.mode,grid,broken:[],humans:names.length,time:0,tanks:[],shots:[],loot:[],fx:[],mines:[],score:[0,0],over:null,lootT:0,zone:{x:SIZE/2,y:SIZE/2,r:SIZE*.75},crate:{}};
  G.grid.forEach((r,j)=>r.forEach((c,i)=>{if(c==='x')G.crate[i+','+j]=40}));
  const bases=spots('B'),side=s=>bases.filter(([x])=>(x>SIZE/2)===!!s),mid=l=>[l.reduce((a,p)=>a+p[0],0)/l.length,l.reduce((a,p)=>a+p[1],0)/l.length];
  G.base=[mid(side(0)),mid(side(1))];G.flags=D.mode==='flag'?G.base.map(([x,y],s)=>({x,y,by:null,team:s,idle:0})):[];
  for(let i=0;i<n;i++){const team=royale?i:i&1,man=i<names.length;G.tanks.push({i,team,bot:!man,in:{x:0,y:0,aim:null,fire:false,tap:false},name:man?(i===ME?t('You','Sen'):names[i]):BOTN[i-names.length],col:royale?FFA[i%FFA.length]:TEAMC[team],x:0,y:0,a:0,t:0,hp:100,ar:0,cd:1,out:0,wait:0,inv:[],sel:0,med:1,boost:0,fall:0,kills:0,deaths:0,flag:null,think:0,path:[],goal:null,err:0,hit:0,hat:i===ME?D.hat|0:Math.random()*5|0,skin:i===ME?D.skin|0:Math.random()*4|0});spawn(G.tanks[i],i)}
  /* one's own colour in a free-for-all: whoever wore it takes one's old one */if(royale&&D.col>=0&&G.tanks[ME]){const me=G.tanks[ME],c=SWATCH[D.col],o=G.tanks.find(k=>k!==me&&k.col===c);if(o)o.col=me.col;me.col=c}
  if(royale){const pts=spots('.s').filter(()=>Math.random()<.3);G.tanks.forEach((k,i)=>{const a=i/n*TAU,p=nearestFree(SIZE/2+Math.cos(a)*SIZE*.34,SIZE/2+Math.sin(a)*SIZE*.34);k.x=p[0];k.y=p[1];k.fall=3.2})}
  spots('c').forEach(p=>drop(p));if(royale)for(let i=0;i<44;i++){const f=spots('.');drop(f[R(0,f.length)|0])}}
function nearestFree(x,y){const f=spots('.s');let best=f[0],d=1e9;for(const p of f){const q=hyp(p[0]-x,p[1]-y);if(q<d){d=q;best=p}}return best}
/** Home for a side: a free cell near its base; in the last-tank mode the corners. */
function spawn(k,i){let p;if(G.mode==='royale')p=nearestFree(R(0,SIZE),R(0,SIZE));else{const[bx,by]=G.base[k.team];const f=spots('.s').filter(([x,y])=>{const d=hyp(x-bx,y-by);return d>90&&d<420});p=f[(i/2|0)%f.length]||[bx,by]}
  k.x=p[0];k.y=p[1];k.a=k.t=p[0]<SIZE/2?0:Math.PI;k.hp=100;k.ar=0;k.out=0;k.path=[]}
function drop([x,y],kind){const keys=Object.keys(LOOT);G.loot.push({x,y,k:kind||keys[R(0,keys.length)|0]})}
function take(k,l){if(l.k==='med'){if(k.med>=3)return false;k.med++}else if(l.k==='shield')k.ar=60;else if(l.k==='boost')k.boost=7;else{const w=k.inv.find(w=>w.k===l.k);if(w)w.ammo+=GUNS[l.k].ammo;else{if(k.inv.length>=3)k.inv.shift();k.inv.push({k:l.k,ammo:GUNS[l.k].ammo});k.sel=k.inv.length}}if(k.i===ME)beep(880,.1,.1);return true}
const gunOf=k=>k.sel>0&&k.inv[k.sel-1]?k.inv[k.sel-1].k:'gun';
function fire(k){if(k.cd>0||k.out||k.fall>0)return;const id=gunOf(k),w=GUNS[id];k.cd=w.cd;const n=w.many||1;for(let j=0;j<n;j++){const a=k.t+(n>1?(j-(n-1)/2)*.13:0)+R(-.015,.015);G.shots.push({x:k.x+Math.cos(a)*48,y:k.y+Math.sin(a)*48,vx:Math.cos(a)*w.v,vy:Math.sin(a)*w.v,life:w.life,by:k.i,dmg:w.dmg,blast:w.blast||0,c:w.c||'#fff3c0',big:!!w.blast})}
  if(id!=='gun'){const s=k.inv[k.sel-1];if(--s.ammo<=0){k.inv.splice(k.sel-1,1);k.sel=0}}if(k.i===ME)beep(id==='rocket'?120:id==='mg'?420:220,.06,.06,'sawtooth')}
function heal(k){if(k.med<=0||k.hp>=100||k.out)return;k.med--;k.hp=Math.min(100,k.hp+45);if(k.i===ME)beep(660,.16,.1,'triangle')}
function boom(x,y,c='#ffb02e',n=10,s=220){for(let i=0;i<n;i++){const a=R(0,TAU),v=R(40,s);G.fx.push({x,y,z:20,vx:Math.cos(a)*v,vy:Math.sin(a)*v,vz:R(40,220),life:R(.25,.6),c})}}
function hurt(v,dmg,by){if(v.out||v.fall>0)return;if(v.flag!==null)dmg*=.6;const soak=Math.min(v.ar,dmg);v.ar-=soak;v.hp-=dmg-soak;v.hit=.15;if(v.i===ME)beep(150,.08,.09,'sawtooth');if(v.hp>0)return;
  v.out=1;v.deaths++;v.wait=G.mode==='royale'?1e9:4;if(G.mode==='royale')v.place=G.tanks.filter(o=>!o.out).length+1;boom(v.x,v.y,'#ff6a2a',26,320);boom(v.x,v.y,v.col,14,260);beep(70,.35,.12,'sawtooth');dropFlag(v);if(G.mode==='royale'){v.inv.forEach((w,j)=>drop([v.x+j*30-30,v.y],w.k));drop([v.x,v.y+34],'med')}
  const a=G.tanks[by];if(a&&a!==v){a.kills++;if(a.i===ME){D.kills++;save()}if(G.mode==='team')G.score[a.team]++;G.msg={s:a.name+'  ✸  '+v.name,t:2.5,c:a.col}}}
function dropFlag(k){if(k.flag===null)return;const f=G.flags[k.flag];f.by=null;f.x=k.x;f.y=k.y;f.idle=10;k.flag=null}
/** Moves a tank, sliding along walls and water. */
function move(k,dx,dy){const r=30;for(const[mx,my]of[[dx,0],[0,dy]]){const x=cl(k.x+mx,r,SIZE-r),y=cl(k.y+my,r,SIZE-r);if(![[-r,-r],[r,-r],[-r,r],[r,r]].some(([u,v])=>blocked(at(x+u,y+v)))){k.x=x;k.y=y}else if(!mx!==!my){const c=mx?cellOf(k.y):cellOf(k.x),off=(c+.5)*CELL-(mx?k.y:k.x);if(Math.abs(off)>4&&Math.abs(off)<46){const s=Math.sign(off)*Math.min(Math.abs(off),Math.abs(mx||my));const nx=mx?k.x:k.x+s,ny=mx?k.y+s:k.y;if(![[-r,-r],[r,-r],[-r,r],[r,r]].some(([u,v])=>blocked(at(nx+u,ny+v)))){k.x=nx;k.y=ny}}}}}
const sees=(a,b)=>{const d=hyp(b.x-a.x,b.y-a.y);for(let s=50;s<d;s+=40)if(solid(at(a.x+(b.x-a.x)*s/d,a.y+(b.y-a.y)*s/d)))return false;return true};
/** A bush hides who sits in it from all but the near. */
const visible=(from,k)=>!k.out&&!(k.fall>0)&&(k.team===from.team||hyp(k.x-from.x,k.y-from.y)<VIEW)&&(at(k.x,k.y)!=='*'||hyp(k.x-from.x,k.y-from.y)<170||k.cd>.3||k.team===from.team);
const enemies=k=>G.tanks.filter(o=>o.team!==k.team&&visible(k,o));
/** The way over the grid, cell by cell (breadth first); crate walls can be shot through, so they cost nothing extra. */
function route(k,gx,gy){const s=cellOf(k.y)*N+cellOf(k.x),goal=cellOf(gy)*N+cellOf(gx),from=new Int16Array(N*N).fill(-1),q=[s];from[s]=s;let h=0,end=-1,near=1e9;
  while(h<q.length){const c=q[h++],i=c%N,j=c/N|0,d=Math.abs(i-goal%N)+Math.abs(j-(goal/N|0));if(d<near){near=d;end=c}if(c===goal)break;for(const[u,v]of[[1,0],[-1,0],[0,1],[0,-1]]){const x=i+u,y=j+v,n=y*N+x;if(x<0||y<0||x>=N||y>=N||from[n]>=0||G.grid[y][x]==='#'||G.grid[y][x]==='~')continue;from[n]=c;q.push(n)}}
  const path=[];for(let c=end;c>=0&&c!==s;c=from[c])path.unshift([(c%N+.5)*CELL,((c/N|0)+.5)*CELL]);return path}
const nearestOf=(k,l)=>{let b=null,d=1e9;for(const o of l){const q=hyp(o.x-k.x,o.y-k.y);if(q<d){d=q;b=o}}return[b,d]};
/** What a machine-driven tank does: choose a goal now and then, walk to it, shoot what it can see. */
function botDrive(k,dt){const lv=[{react:.8,err:.22,range:520},{react:.45,err:.11,range:640},{react:.25,err:.045,range:760}][D.level];
  if(k.fall>0)return[0,0,false];const[foe,fd]=nearestOf(k,enemies(k));const can=foe&&fd<lv.range&&sees(k,foe);
  if((k.think-=dt)<=0){k.think=lv.react+R(0,.3);k.err=R(-lv.err,lv.err);if(k.hp<50&&k.med)heal(k);if(k.inv.length)k.sel=k.inv.length;let goal=null;const z=G.zone;
    if(G.mode==='royale'&&hyp(k.x-z.x,k.y-z.y)>z.r*.85)goal=z;
    else if(G.mode==='flag'){const theirs=G.flags[1-k.team],mine=G.flags[k.team],home={x:G.base[k.team][0],y:G.base[k.team][1]},guard=(k.i>>1)===3;
      if(k.flag!==null)goal=home;else if(mine.by!==null)goal=G.tanks[mine.by];else if(mine.idle>0)goal=mine;else if(theirs.by!==null&&G.tanks[theirs.by].team===k.team&&(k.i>>1)<2)goal=G.tanks[theirs.by];else if(guard)goal={x:home.x+R(-200,200),y:home.y+R(-250,250)};else goal=theirs.by!==null?G.tanks[theirs.by]:theirs}
    const[l,ld]=nearestOf(k,G.loot);if(l&&(!goal||goal!==z&&k.flag===null)&&ld<(k.inv.length?220:520))goal=l;
    if(!goal)goal=foe||(G.mode==='royale'?{x:z.x+R(-z.r,z.r)*.5,y:z.y+R(-z.r,z.r)*.5}:G.tanks.find(o=>o.team!==k.team&&!o.out)||{x:SIZE/2,y:SIZE/2});
    k.path=route(k,goal.x,goal.y);k.goal=goal}
  let mx=0,my=0;while(k.path.length&&hyp(k.path[0][0]-k.x,k.path[0][1]-k.y)<40)k.path.shift();const p=k.path[0]||(k.goal?[k.goal.x,k.goal.y]:null);if(p){const d=hyp(p[0]-k.x,p[1]-k.y)||1;if(d>30){mx=(p[0]-k.x)/d;my=(p[1]-k.y)/d}}
  if(can){const lead=fd/GUNS[gunOf(k)].v*.5;k.t=Math.atan2(foe.y+(foe.vy||0)*lead-k.y,foe.x+(foe.vx||0)*lead-k.x)+k.err;if(fd<300&&k.flag===null){const s=(k.i+(G.time/2|0))&1?1:-1;mx=-Math.sin(k.t)*s*.8+mx*.2;my=Math.cos(k.t)*s*.8+my*.2}}
  else if(mx||my)k.t=Math.atan2(my,mx);
  // a crate wall in the way is shot down
  const wall=!can&&p&&at(k.x+mx*80,k.y+my*80)==='x';return[mx,my,can||wall]}

/** One step of the world. [me] is what the player's thumbs ask: {x,y,aim,fire}. */
function step(dt,me){if(!G||G.over)return;G.time+=dt;if(G.msg&&(G.msg.t-=dt)<=0)G.msg=null;
  if(G.mode==='royale'){const z=G.zone;if(G.time>25)z.r=Math.max(190,z.r-dt*22)}
  for(const k of G.tanks){if(k.out){if((k.wait-=dt)<=0)spawn(k,k.i);continue}k.cd-=dt;k.hit-=dt;let mx,my,shoot;
    if(k.bot)[mx,my,shoot]=botDrive(k,dt);else{const p=k.i===0?me:k.in;{const me=p;mx=me.x;my=me.y;if(me.aim!==null)k.t=me.aim;else if(mx||my){const[f,d]=nearestOf(k,enemies(k).filter(o=>sees(k,o)));k.t=f&&d<600?Math.atan2(f.y-k.y,f.x-k.x):Math.atan2(my,mx)}
      if(me.tap){me.tap=false;const[f,d]=nearestOf(k,enemies(k).filter(o=>sees(k,o)));if(f&&d<700)k.t=Math.atan2(f.y-k.y,f.x-k.x);shoot=true}shoot=shoot||me.fire}}
    if(k.boost>0)k.boost-=dt;const sp=(k.fall>0?420:k.boost>0?330:k.flag!==null?225:230)*(G.man?1.04:1),x0=k.x,y0=k.y,l=hyp(mx,my);if(l>.15){k.walk=(k.walk||0)+dt*13;const q=Math.min(1,l)/l;if(k.fall>0){k.x=cl(k.x+mx*q*sp*dt,40,SIZE-40);k.y=cl(k.y+my*q*sp*dt,40,SIZE-40)}else move(k,mx*q*sp*dt,my*q*sp*dt);
        let d=Math.atan2(my,mx)-k.a;d=Math.atan2(Math.sin(d),Math.cos(d));k.a+=d*Math.min(1,dt*10)}
    k.vx=(k.x-x0)/dt;k.vy=(k.y-y0)/dt;
    if(k.fall>0){k.fall-=dt;if(k.fall<=0){if(blocked(at(k.x,k.y))){const p=nearestFree(k.x,k.y);k.x=p[0];k.y=p[1]}boom(k.x,k.y,'#ffffff',8,160)}continue}
    if(shoot)fire(k);
    G.loot=G.loot.filter(o=>!(hyp(o.x-k.x,o.y-k.y)<55&&take(k,o)));
    if(G.mode==='royale'&&hyp(k.x-G.zone.x,k.y-G.zone.y)>G.zone.r){k.burn=(k.burn||0)+dt;if(k.burn>.6){k.burn=0;hurt(k,6+Math.min(14,G.time/10),k.i)}}}
  // tanks keep apart
  for(let a=0;a<G.tanks.length;a++)for(let b=a+1;b<G.tanks.length;b++){const p=G.tanks[a],q=G.tanks[b];if(p.out||q.out||p.fall>0||q.fall>0)continue;const dx=q.x-p.x,dy=q.y-p.y,d=hyp(dx,dy)||1;if(d<60){const u=(60-d)/2/d;move(p,-dx*u,-dy*u);move(q,dx*u,dy*u)}}
  G.shots=G.shots.filter(s=>{s.life-=dt;const steps=Math.ceil(hyp(s.vx,s.vy)*dt/24);for(let i=0;i<steps;i++){s.x+=s.vx*dt/steps;s.y+=s.vy*dt/steps;let hit=null;const c=at(s.x,s.y);
      const who=G.tanks.find(o=>!o.out&&!(o.fall>0)&&o.team!==G.tanks[s.by].team&&hyp(o.x-s.x,o.y-s.y)<34);
      if(who)hit=who;else if(solid(c)||s.x<0||s.y<0||s.x>SIZE||s.y>SIZE)hit=c;
      if(hit||s.life<=0&&s.blast){if(s.blast){boom(s.x,s.y,'#ff8a2a',22,300);beep(90,.25,.1,'sawtooth');for(const o of G.tanks)if(!o.out&&o.team!==G.tanks[s.by].team){const d=hyp(o.x-s.x,o.y-s.y);if(d<s.blast)hurt(o,s.dmg*(1-d/s.blast*.6),s.by)}breakAt(s.x,s.y,40)}else{boom(s.x,s.y,s.c,4,120);if(who)hurt(who,s.dmg,s.by);else if(c==='x')breakAt(s.x,s.y,s.dmg)}return false}}
    return s.life>0});
  for(const p of G.fx){p.life-=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.z=Math.max(0,p.z+p.vz*dt);p.vz-=600*dt}G.fx=G.fx.filter(p=>p.life>0).slice(-220);
  if((G.lootT-=dt)<=0){G.lootT=G.mode==='royale'?7:5;const c=spots('c').filter(([x,y])=>!G.loot.some(l=>hyp(l.x-x,l.y-y)<60));if(c.length&&G.mode!=='royale')drop(c[R(0,c.length)|0])}
  flags(dt);judge()}
function breakAt(x,y,dmg){const i=cellOf(x),j=cellOf(y);for(const[a,b]of[[i,j]]){if(G.grid[b][a]!=='x')continue;const k=a+','+b;if((G.crate[k]-=dmg)<=0){G.grid[b][a]='.';G.broken.push(k);boom((a+.5)*CELL,(b+.5)*CELL,'#c98a52',14,200);if(Math.random()<.5)drop([(a+.5)*CELL,(b+.5)*CELL])}}}
function flags(dt){for(const f of G.flags){const home=G.base[f.team];if(f.by!==null){const k=G.tanks[f.by];f.x=k.x;f.y=k.y;const[bx,by]=G.base[k.team],own=G.flags[k.team];
      if(hyp(k.x-bx,k.y-by)<110&&own.by===null&&own.idle<=0){G.score[k.team]++;k.flag=null;f.by=null;f.x=home[0];f.y=home[1];G.msg={s:k.name+'  ⚑ +1',t:3,c:k.col};[523,659,784].forEach((q,i)=>setTimeout(()=>beep(q,.18,.1),i*110))}continue}
    if(f.idle>0&&(f.idle-=dt)<=0){f.x=home[0];f.y=home[1]}
    for(const k of G.tanks){if(k.out||k.fall>0||hyp(k.x-f.x,k.y-f.y)>55)continue;if(k.team===f.team){if(f.idle>0){f.idle=0;f.x=home[0];f.y=home[1]}}else if(k.flag===null){k.flag=f.team;f.by=k.i;f.idle=0;G.msg={s:k.name+'  ⚑',t:2,c:k.col};beep(990,.2,.1);break}}}}
/** The end: which side won (-1: nobody of the people); each phone reads its own result from it. */
function judge(){let w=null;
  if(G.mode==='royale'){const left=G.tanks.filter(k=>!k.out);if(left.length<=1||!left.some(k=>k.i<G.humans)){w={team:left.length===1?left[0].team:-1};if(left.length===1)left[0].place=1}}
  else{const goal=G.mode==='flag'?3:15,s=G.score;if(s[0]>=goal||s[1]>=goal||G.time>300)w={team:s[0]>s[1]?0:s[1]>s[0]?1:-1}}
  if(w)finish(w)}
function finish(w){G.over=w;D.games++;if(w.team===G.tanks[ME].team)D.wins++;save();setTimeout(over,900)}
