/* The Forgery: the night itself, with no drawing in it. The museum's plan, who stands where, who saw what, what is said round the gong and how the vote goes.
   Everything that happens goes through Sim, so that one day one phone can hold the night and the others only look at it. */
'use strict';
const T=40,GW=64,GH=46;
/* rooms: x,y,w,h in cells */
const ROOMS=[
 {id:'hall',n:['Great Hall','Büyük Salon'],r:[24,17,16,12],fl:'marble'},
 {id:'work',n:['Workshop','Onarım Atölyesi'],r:[3,3,14,11],fl:'oak'},
 {id:'gal',n:['Picture Gallery','Resim Galerisi'],r:[24,3,15,9],fl:'herring'},
 {id:'coin',n:['Coin Room','Sikke Odası'],r:[46,3,15,11],fl:'green'},
 {id:'tile',n:['Tile Room','Çini Odası'],r:[3,18,13,11],fl:'iznik'},
 {id:'clock',n:['Clock Room','Saat Odası'],r:[47,18,14,12],fl:'dark'},
 {id:'store',n:['Storeroom','Depo'],r:[4,33,15,10],fl:'stone'},
 {id:'court',n:['Stone Court','Taş Avlu'],r:[25,34,14,9],fl:'mosaic'},
 {id:'gate',n:['Ticket Hall','Gişe'],r:[46,34,15,9],fl:'check'}];
const HALLS=[[17,6,7,3],[39,6,7,3],[8,14,4,4],[8,29,4,4],[52,14,4,4],[52,30,4,4],[19,37,6,3],[39,37,7,3],[30,12,4,5],[30,29,4,5],[16,21,8,4],[40,21,7,4]];
/* furniture: kind, x,y,w,h in cells. What stands in the way; eyes go over it */
const FURN=[['gong',31,22,2,1],['column',26,19,1,1],['column',37,19,1,1],['column',26,26,1,1],['column',37,26,1,1],['bench',28,27,2,1],['bench',34,27,2,1],
 ['desk',6,7,4,2],['crate',14,11,2,2],['bust',4,12,1,1],['easel',12,6,1,1],
 ['bench',28,8,3,1],['bench',33,8,3,1],['statue',25,10,1,1],['statue',37,10,1,1],
 ['case',48,7,3,1],['case',53,7,3,1],['case',48,11,3,1],['case',56,11,3,1],
 ['panel',6,22,1,4],['panel',12,22,1,4],['fount',8,26,2,1],
 ['tall',49,22,1,1],['tall',52,22,1,1],['tall',58,22,1,1],['case',50,27,3,1],['globe',57,26,1,1],
 ['crate',6,37,2,2],['crate',10,40,3,2],['crate',15,35,2,2],['shelf',5,42,4,1],['crate',13,37,1,1],
 ['statue',28,37,1,1],['statue',35,37,1,1],['fount',31,39,2,2],['statue',28,41,1,1],['statue',35,41,1,1],
 ['booth',51,38,4,2],['rope',48,41,2,1],['rope',57,41,2,1],['bust',60,35,1,1]];
/* jobs: kind, room, the cell one stands on, where the thing itself hangs or lies */
const SPOTS=[['mend',1,7,9],['dust',1,14,4],['dust',2,27,4],['hang',2,32,4],['hang',2,36,5],['coins',3,49,8],['coins',3,57,10],['label',3,59,5],
 ['mend',4,4,20],['label',4,10,19],['wind',5,50,20],['wind',5,55,19],['hang',5,59,21],['wind',6,16,40],['label',6,7,35],['mend',7,27,35],['dust',7,37,35],['coins',8,50,37],['dust',8,49,35],['label',8,58,36],
 ['lamp',0,27,20],['tiles',4,13,25],['polish',0,36,21],['lamp',7,30,40],['tiles',2,30,10],['polish',1,12,12]];
/* the pictures one can slip through: groups lead to each other */
const DOORS=[[1,10,3,0],[4,13,18,0],[6,11,33,0],[3,52,3,1],[5,57,18,1],[8,55,34,1],[2,30,3,2],[7,31,34,2]];
const FIX={dark:{r:6,x:17,y:34,n:['Fuse box','Sigorta kutusu']},damp:{r:1,x:4,y:5,n:['Climate valve','İklim vanası']}};

const grid=new Int8Array(GW*GH).fill(-1),solid=new Uint8Array(GW*GH);/* -1 wall, 0..8 room, 20 corridor */
for(const[x,y,w,h]of HALLS)for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)grid[j*GW+i]=20;
ROOMS.forEach((o,k)=>{const[x,y,w,h]=o.r;for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)grid[j*GW+i]=k});
for(let i=0;i<grid.length;i++)if(grid[i]<0)solid[i]=1;
for(const[,x,y,w,h]of FURN)for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)solid[j*GW+i]=1;
const cellAt=(x,y)=>(y/T|0)*GW+(x/T|0),wallAt=(x,y)=>{const i=x/T|0,j=y/T|0;return i<0||j<0||i>=GW||j>=GH||grid[j*GW+i]<0};
const roomAt=(x,y)=>{const g=grid[cellAt(x,y)];return g==null?-1:g};
/* the nearest room to a place (a corridor belongs to the room it is closest to) */
const nearRoom=(x,y)=>{const g=roomAt(x,y);if(g>=0&&g<9)return g;let b=0,d=1e9;ROOMS.forEach((o,k)=>{const[a,c,w,h]=o.r,dx=Math.max(a*T-x,0,x-(a+w)*T),dy=Math.max(c*T-y,0,y-(c+h)*T),q=dx*dx+dy*dy;if(q<d){d=q;b=k}});return b};
/* a straight look from one place to the other */
function los(ax,ay,bx,by){const d=Math.hypot(bx-ax,by-ay),n=Math.ceil(d/12);for(let i=1;i<n;i++){const k=i/n;if(wallAt(ax+(bx-ax)*k,ay+(by-ay)*k))return false}return true}
/* way finding: a field of steps to a cell, kept once worked out */
const fields=new Map();
function field(c){let f=fields.get(c);if(f)return f;f=new Int16Array(GW*GH).fill(-1);const q=[c];f[c]=0;for(let h=0;h<q.length;h++){const p=q[h],x=p%GW,y=p/GW|0;for(const[dx,dy]of[[1,0],[-1,0],[0,1],[0,-1]]){const i=x+dx,j=y+dy,n=j*GW+i;if(i<0||j<0||i>=GW||j>=GH||solid[n]||f[n]>=0)continue;f[n]=f[p]+1;q.push(n)}}if(fields.size>160)fields.delete(fields.keys().next().value);fields.set(c,f);return f}
function freeNear(c){if(!solid[c])return c;const x=c%GW,y=c/GW|0;for(let r=1;r<5;r++)for(let j=-r;j<=r;j++)for(let i=-r;i<=r;i++){const n=(y+j)*GW+x+i;if(n>=0&&n<solid.length&&!solid[n])return n}return c}

const SPEED=150,BODY=13,REACH=66,SEE=310,SEEF=370,SEED=105;
const SKILL=[{kill:46,eye:.62,thr:.72,noise:.34,lie:.35,wit:0},{kill:35,eye:.85,thr:.55,noise:.18,lie:.6,wit:.5},{kill:31,eye:.97,thr:.46,noise:.08,lie:.8,wit:1}];

class Sim{
 /** who: how many round the gong, me: the seat of the player (-1: nobody, all by themselves), role: 'crew'|'fake'|null, level 0..2 */
 constructor({who=8,me=0,role=null,level=1,jobs=6,seed=Date.now()}={}){
  this.sd=seed>>>0||1;this.t=0;this.level=level;this.S=SKILL[level];this.me=me;this.ev=[];this.bodies=[];this.cut=null;this.cutCd=35;this.over=null;this.meet=null;this.day=0;this.jobs=jobs;this.lastRoom=null;
  const fake=role==='fake'?me:role==='crew'?(me+1+this.int(who-1))%who:this.int(who);
  const order=[...Array(10).keys()];for(let i=9;i>0;i--){const j=this.int(i+1);[order[i],order[j]]=[order[j],order[i]]}
  this.p=[];for(let i=0;i<who;i++){const a=i/who*6.283+.4;
   this.p.push({i,look:order[i],x:32*T+Math.cos(a)*150,y:996+Math.sin(a)*68,f:1,w:0,mv:0,live:1,fake:i===fake,jobs:[],hid:null,bell:1,cd:(i===fake&&i===me?[22,26,30][level]:this.S.kill)*.6+6,act:null,
    b:{go:null,say:0,idle:1+this.rnd()*2,seen:{},hist:[],sure:{},sus:Array(who).fill(0),near:null,to:0,bodies:{}}})}
  for(const q of this.p){const l=SPOTS.map((_,k)=>k);for(let i=l.length-1;i>0;i--){const j=this.int(i+1);[l[i],l[j]]=[l[j],l[i]]}const kinds={};/* no more than two of a kind */
   for(const k of l){if(q.jobs.length>=jobs)break;const n=SPOTS[k][0];if((kinds[n]||0)>=2)continue;kinds[n]=(kinds[n]||0)+1;q.jobs.push({s:k,d:0})}}
 }
 rnd(){let t=this.sd=this.sd+0x6D2B79F5|0;t=Math.imul(t^t>>>15,t|1);t^=t+Math.imul(t^t>>>7,t|61);return((t^t>>>14)>>>0)/4294967296}
 int(n){return this.rnd()*n|0}
 pick(a){return a[this.int(a.length)]}
 tell(k,o){this.ev.push({k,...o})}
 get fake(){return this.p.find(q=>q.fake)}
 crew(){return this.p.filter(q=>q.live&&!q.fake)}
 see(q){return q.fake?SEEF:this.cut&&this.cut.k==='dark'?SEED:SEE}
 sees(a,b){return!b.hid&&Math.hypot(a.x-b.x,a.y-b.y)<this.see(a)&&los(a.x,a.y-6,b.x,b.y-6)}
 /** Work that is done, of all that still counts (what the broken had left is taken off). */
 work(){let n=0,a=0;for(const q of this.p){if(q.fake)continue;for(const j of q.jobs){if(j.d)n++,a++;else if(q.live||q.i===this.me)a++}}return a?n/a:0}
 /* ---- moving */
 step(q,dx,dy,dt){const m=Math.hypot(dx,dy);if(m<.05){q.mv=0;return}const k=Math.min(1,m)/m*SPEED*dt;dx*=k;dy*=k;q.mv=1;q.w+=dt*9*Math.min(1,m);if(Math.abs(dx)>.2)q.f=dx>0?1:-1;
  if(!q.live){q.x=Math.max(60,Math.min(GW*T-60,q.x+dx));q.y=Math.max(60,Math.min(GH*T-60,q.y+dy));return}
  const ok=(x,y)=>!solid[cellAt(x-BODY,y-7)]&&!solid[cellAt(x+BODY,y-7)]&&!solid[cellAt(x-BODY,y+7)]&&!solid[cellAt(x+BODY,y+7)];
  if(ok(q.x+dx,q.y))q.x+=dx;else if(Math.abs(dy)<.3*Math.abs(dx)){/* slide round a corner */for(const s of[1,-1])if(ok(q.x+dx,q.y+s*16)&&ok(q.x,q.y+s*Math.abs(dx))){q.y+=s*Math.abs(dx);break}}
  if(ok(q.x,q.y+dy))q.y+=dy;else if(Math.abs(dx)<.3*Math.abs(dy))for(const s of[1,-1])if(ok(q.x+s*16,q.y+dy)&&ok(q.x+s*Math.abs(dy),q.y)){q.x+=s*Math.abs(dy);break}}
 toward(q,cx,cy,dt){const goal=freeNear(cy*GW+cx),f=field(goal),c=cellAt(q.x,q.y);if(c===goal){const gx=(goal%GW+.5)*T,gy=((goal/GW|0)+.5)*T,d=Math.hypot(gx-q.x,gy-q.y);if(d<7){q.mv=0;return true}this.step(q,(gx-q.x)/d,(gy-q.y)/d,dt);return false}
  const x=c%GW,y=c/GW|0;let b=c,v=f[c]<0?999:f[c];for(const[i,j]of[[1,0],[-1,0],[0,1],[0,-1]]){const n=(y+j)*GW+x+i;if(!solid[n]&&f[n]>=0&&f[n]<v){v=f[n];b=n}}
  /* cut the corner when the one after lies askew and nothing is in the way */
  let b2=b;{const X=b%GW,Y=b/GW|0;let u=v;for(const[i,j]of[[1,0],[-1,0],[0,1],[0,-1]]){const n=(Y+j)*GW+X+i;if(!solid[n]&&f[n]>=0&&f[n]<u){u=f[n];b2=n}}const ax=b2%GW,ay=b2/GW|0;if(ax!==x&&ay!==y&&!solid[y*GW+ax]&&!solid[ay*GW+x])b=b2}
  const gx=(b%GW+.5)*T+((q.i%3)-1)*5,gy=((b/GW|0)+.5)*T+((q.i%2)*6-3),d=Math.hypot(gx-q.x,gy-q.y)||1;const ox=q.x,oy=q.y;this.step(q,(gx-q.x)/d,(gy-q.y)/d,dt);
  if(Math.abs(q.x-ox)+Math.abs(q.y-oy)<.2){/* caught on something: to the middle of its own cell */const mx=(x+.5)*T,my=(y+.5)*T;q.x+=(mx-q.x)*.3;q.y+=(my-q.y)*.3}return false}
 /* ---- deeds */
 rest(q){return q.i===this.me?[22,26,30][this.level]:this.S.kill}
 canBreak(q){if(!q.fake||!q.live||q.hid||q.cd>0||this.meet)return null;let b=null,d=REACH;for(const o of this.p){if(o===q||!o.live)continue;const e=Math.hypot(o.x-q.x,o.y-q.y);if(e<d&&los(q.x,q.y,o.x,o.y)){d=e;b=o}}return b}
 break(q,o){if(this.meet||this.over)return;o.live=0;o.hid=null;o.act=null;const r=nearRoom(o.x,o.y),b={i:o.i,x:o.x,y:o.y,r,t:this.t};
  for(const w of this.p)if(w.live&&w!==q&&w!==o&&(this.sees(w,q)||this.sees(w,{x:o.x,y:o.y}))&&this.rnd()<this.S.eye){w.b.sure[q.i]={k:'break',v:o.i,r};w.b.near=b;w.b.idle=.5+this.rnd()*.7}
  q.x=o.x;q.y=o.y;q.cd=this.rest(q);this.bodies.push(b);this.tell('break',{i:o.i,by:q.i,x:o.x,y:o.y});this.check()}
 canReport(q){if(!q.live||q.hid||this.meet)return null;return this.bodies.find(b=>Math.hypot(b.x-q.x,b.y-q.y)<115&&los(q.x,q.y,b.x,b.y))||null}
 canBell(q){return q.live&&!q.hid&&q.bell>0&&!this.meet&&!(this.cut&&this.cut.k==='damp')&&Math.hypot(q.x-32*T,q.y-(23.2*T))<92}
 doorAt(q){if(!q.fake||!q.live)return-1;return DOORS.findIndex(([,x,y])=>Math.hypot((x+.5)*T-q.x,(y+.4)*T-q.y)<48)}
 enter(q,d){q.hid={d};q.mv=0;q.x=(DOORS[d][1]+.5)*T;q.y=(DOORS[d][2]+.6)*T;this.caught(q);this.tell('door',{d,i:q.i})}
 hop(q){const g=DOORS[q.hid.d][3];let d=q.hid.d;do d=(d+1)%DOORS.length;while(DOORS[d][3]!==g);q.hid.d=d;q.x=(DOORS[d][1]+.5)*T;q.y=(DOORS[d][2]+.6)*T;this.tell('hop',{d,i:q.i})}
 leave(q){const d=q.hid.d;q.hid=null;this.caught(q);this.tell('door',{d,i:q.i})}
 caught(q){const r=nearRoom(q.x,q.y);for(const w of this.p)if(w.live&&w!==q&&Math.hypot(w.x-q.x,w.y-q.y)<this.see(w)&&los(w.x,w.y-6,q.x,q.y-2)&&this.rnd()<this.S.eye)w.b.sure[q.i]={k:'door',r}}
 spoil(q,k){if(this.cut||this.cutCd>0||this.meet||!q.fake||!q.live)return false;this.cut={k,t:0,end:k==='damp'?45:1e9,fix:0,by:{}};this.tell('spoil',{w:k});for(const o of this.p)o.b.help=0;
  const c=this.crew().filter(o=>o.i!==this.me).sort((a,b)=>this.far(a,FIX[k])-this.far(b,FIX[k]));for(const o of c.slice(0,k==='damp'?3:2))o.b.help=1;return true}
 far(q,f){return field(freeNear(f.y*GW+f.x))[cellAt(q.x,q.y)]}
 canFix(q){if(!this.cut||!q.live||q.hid)return false;const f=FIX[this.cut.k];return Math.hypot((f.x+.5)*T-q.x,(f.y+.5)*T-q.y)<62}
 fixing(dt){const c=this.cut;c.fix+=dt;if(c.fix>=3){this.cut=null;this.cutCd=32;this.tell('fixed',{w:c.k});for(const o of this.p)o.b.help=0}}
 done(q,k){const j=q.jobs.find(j=>j.s===k&&!j.d);if(!j)return;j.d=1;this.tell('job',{i:q.i,s:k});this.check()}
 nearJob(q){for(const j of q.jobs){if(j.d)continue;const s=SPOTS[j.s];if(Math.hypot((s[2]+.5)*T-q.x,(s[3]+.5)*T-q.y)<54)return j}return null}
 check(){if(this.over)return;if(!this.fake.live)this.end('crew','crate');else if(this.crew().length<=1)this.end('fake','break');else if(this.work()>=1)this.end('crew','dawn')}
 end(w,why){this.over={w,why};this.tell('over',this.over)}
 /* ---- the clock */
 tick(dt){if(this.over||this.meet)return;this.t+=dt;this.cutCd=Math.max(0,this.cutCd-dt);
  for(const q of this.p)if(q.fake&&!q.hid)q.cd=Math.max(0,q.cd-dt);
  if(this.cut){this.cut.t+=dt;if(this.cut.t>=this.cut.end){this.end('fake','damp');return}let h=0;for(const q of this.p)if(q.fixing&&this.canFix(q)){this.fixing(dt);h=1;if(!this.cut)break}if(this.cut&&!h)this.cut.fix=Math.max(0,this.cut.fix-dt*.5)}
  for(const q of this.p){if(q.i===this.me&&!q.auto)continue;if(!q.live){q.mv=0;continue}if(q.fake)this.sly(q,dt);else this.honest(q,dt);if(this.over||this.meet)return}
  this.lk=(this.lk||0)-dt;if(this.lk<=0){this.lk=.3;this.watch()}}
 /* what everyone sees, kept as they will tell it */
 watch(){for(const q of this.p){if(!q.live||q.hid)continue;const r=nearRoom(q.x,q.y),h=q.b.hist;if(!h.length||h[h.length-1].r!==r){h.push({r,t:this.t});if(h.length>24)h.shift()}
  for(const o of this.p){if(o===q||!o.live||o.hid)continue;if(this.sees(q,o))q.b.seen[o.i]={t:this.t,r:nearRoom(o.x,o.y),x:o.x,y:o.y}}}}
 honest(q,dt){const b=q.b;q.fixing=0;
  /* someone broken in sight? */
  for(const o of this.bodies){if(Math.hypot(o.x-q.x,o.y-q.y)<this.see(q)*.9&&los(q.x,q.y-6,o.x,o.y)&&!b.bodies[o.i]){b.bodies[o.i]=.35+this.rnd()*.9;q.act=null}
   if(b.bodies[o.i]){b.bodies[o.i]-=dt;if(b.bodies[o.i]<=0){if(this.canReport(q)){this.call(q,o);return}b.bodies[o.i]=.01;this.toward(q,o.x/T|0,o.y/T|0,dt);return}}}
  if(Object.keys(b.sure).length&&!this.bodies.length&&q.bell){if(this.canBell(q)){this.call(q,null);return}this.toward(q,32,24,dt);return}
  if(this.cut&&b.help){const f=FIX[this.cut.k];if(this.canFix(q)){q.mv=0;q.fixing=1}else this.toward(q,f.x,f.y,dt);return}
  if(q.act){q.mv=0;q.act.t-=dt;if(q.act.t<=0){this.done(q,q.act.s);q.act=null;b.go=null;b.idle=1.5+this.rnd()*6}return}
  if(b.idle>0){b.idle-=dt;q.mv=0;return}
  if(!b.go){const l=q.jobs.filter(j=>!j.d);if(l.length&&this.rnd()<.58){l.sort((m,n)=>this.near(q,m.s)-this.near(q,n.s));const j=l[this.rnd()<.6?0:this.int(l.length)],s=SPOTS[j.s];b.go={x:s[2],y:s[3],s:j.s}}else{const r=ROOMS[this.int(9)].r;b.go={x:r[0]+1+this.int(r[2]-2),y:r[1]+1+this.int(r[3]-2)}}}
  if(this.toward(q,b.go.x,b.go.y,dt)){if(b.go.s!=null){q.act={s:b.go.s,t:12+this.rnd()*10};q.f=1}else{b.go=null;b.idle=1+this.rnd()*3}}}
 near(q,s){return field(freeNear(SPOTS[s][3]*GW+SPOTS[s][2]))[cellAt(q.x,q.y)]}
 sly(q,dt){const b=q.b;
  if(q.hid){b.idle-=dt;if(b.idle<=0){if(b.hops>0){b.hops--;this.hop(q);b.idle=.7}else{const seen=this.p.some(o=>o.live&&o!==q&&Math.hypot(o.x-q.x,o.y-q.y)<330&&los(o.x,o.y,q.x,q.y));if(seen&&b.wait<3){b.wait++;this.hop(q);b.idle=.8}else{this.leave(q);b.go=null;b.idle=.2}}}return}
  const live=this.p.filter(o=>o.live&&o!==q),alone=o=>!live.some(w=>w!==o&&(this.sees(w,q)||this.sees(w,o)));
  /* the strike */
  if(q.cd<=0){let t=null,d=1e9;for(const o of live){const e=Math.hypot(o.x-q.x,o.y-q.y);if(e<SEEF&&los(q.x,q.y,o.x,o.y)&&alone(o)&&e<d){d=e;t=o}}
   if(t){if(d<REACH-8){this.break(q,t);b.go=null;q.act=null;b.flee=1;b.idle=.25;return}q.act=null;this.toward(q,t.x/T|0,t.y/T|0,dt);return}
   if(this.cutCd<=0&&!this.cut&&this.rnd()<dt*(.05+.05*this.level))this.spoil(q,this.rnd()<.6?'dark':'damp')}
  if(b.flee){b.idle-=dt;if(b.idle>0)return;const k=this.doorAt(q);if(k<0){let n=-1,e=420;DOORS.forEach(([,x,y],i)=>{const l=Math.hypot((x+.5)*T-q.x,(y+.5)*T-q.y);if(l<e&&los(q.x,q.y,(x+.5)*T,(y+.5)*T)){e=l;n=i}});if(n>=0&&alone(q)){this.toward(q,DOORS[n][1],DOORS[n][2],dt);b.fl=(b.fl||0)+dt;if(b.fl>5){b.flee=0;b.fl=0}return}b.flee=0}else{b.flee=0;b.fl=0;if(alone(q)){this.enter(q,k);b.hops=1+this.int(2);b.wait=0;b.idle=.8;return}}}
  if(this.cut&&this.cut.k==='damp'&&this.cut.t>12&&this.level<2&&b.go&&b.go.fx==null&&this.rnd()<dt*.05)b.go={x:FIX.damp.x,y:FIX.damp.y,fx:1};
  if(q.act){q.mv=0;q.act.t-=dt;if(q.act.t<=0){q.act=null;b.go=null;b.idle=.5+this.rnd()*2}return}
  if(b.idle>0){b.idle-=dt;q.mv=0;return}
  if(!b.go){/* where few are, when ready to strike; to a job like anybody otherwise */
   if(q.cd<6&&this.rnd()<.4+.3*this.level){let t=null,v=1e9;for(const o of live){const n=live.filter(w=>w!==o&&Math.hypot(w.x-o.x,w.y-o.y)<380).length,s=n*400+Math.hypot(o.x-q.x,o.y-q.y)*.5;if(s<v){v=s;t=o}}if(t)b.go={x:t.x/T|0,y:t.y/T|0}}
   if(!b.go){const s=this.int(SPOTS.length);b.go={x:SPOTS[s][2],y:SPOTS[s][3],s}}}
  if(this.toward(q,b.go.x,b.go.y,dt)){if(b.go.s!=null)q.act={s:b.go.s,t:5+this.rnd()*6};else b.idle=.3;b.go=null}}
 /* ---- round the gong */
 call(q,body){if(this.meet||this.over)return;if(!body)q.bell--;this.day++;const at=this.bodies.slice();this.bodies=[];if(this.cut&&this.cut.k==='damp'){this.cut=null}
  this.meet={by:q.i,body,at,log:[],q:[],votes:{},t:this.t,claim:{},phase:'talk'};for(const o of this.p){o.act=null;o.fixing=0;o.hid=null;o.mv=0;o.b.go=null;o.b.bodies={};o.b.help=0}
  this.tell('meet',{by:q.i,body});this.think();this.plan()}
 /** What each makes of what it has seen itself. */
 think(){const m=this.meet;for(const q of this.p){if(!q.live)continue;const b=q.b;for(let i=0;i<b.sus.length;i++)b.sus[i]*=.55;b.sus[q.i]=-9;
  for(const k in b.sure)b.sus[k]=3;
  for(const d of m.at)for(const o of this.p){if(!o.live||o===q)continue;const s=b.seen[o.i];if(!s||b.sure[o.i])continue;const gap=Math.abs(s.t-d.t),far=Math.hypot(s.x-d.x,s.y-d.y);if(gap<4&&far>420)b.sus[o.i]-=.55*this.S.eye;else if(gap<14&&far<520&&s.t<=d.t+12)b.sus[o.i]+=(.42-.02*gap)*this.S.eye}
  for(let i=0;i<b.sus.length;i++)if(i!==q.i)b.sus[i]+=(this.rnd()-.5)*this.S.noise}}
 roomThen(q,t){let r=q.b.hist[0]?q.b.hist[0].r:0;for(const h of q.b.hist)if(h.t<=t)r=h.r;return r}
 /** The order of speaking, and what each will say first. */
 plan(){const m=this.meet,l=this.p.filter(q=>q.live&&q.i!==this.me);l.sort((a,b)=>(b.i===m.by)-(a.i===m.by)||this.rnd()-.5);if(m.by!==this.me||true)this.put(this.p[m.by],m.body?'found':'bell',m.body?{a:m.body.i,r:m.body.r}:{});
  const loud=q=>!q.fake&&Object.keys(q.b.sure).some(k=>this.p[k].live);l.sort((a,b)=>loud(b)-loud(a));for(const q of l)m.q.push({i:q.i,n:0});for(const q of l)if(this.rnd()<.75)m.q.push({i:q.i,n:1})}
 put(q,k,o={}){const s={i:q.i,k,...o,v:this.int(3)};this.meet.log.push(s);this.hear(s);return s}
 /** The next one speaks; null when all have said what they had. */
 speak(){const m=this.meet;let e;while((e=m.q.shift())){const q=this.p[e.i];if(!q.live)continue;const s=q.fake?this.lie(q,e.n):this.truth(q,e.n,e.a);if(s)return s}return null}
 when(){const m=this.meet;return m.at.length?m.at[m.at.length-1].t:this.t-6}
 truth(q,n,ask){const m=this.meet,b=q.b;if(ask)return this.put(q,'was',{r:this.roomThen(q,this.when())});
  for(const k in b.sure)if(this.p[k].live&&!m.claim['s'+q.i+k]){m.claim['s'+q.i+k]=1;const s=b.sure[k];return this.put(q,s.k==='door'?'door':'saw',{a:+k,r:s.r,c:s.v})}
  /* somebody told a place they were not in */
  for(const c of m.log)if(c.k==='was'&&c.i!==q.i&&!m.claim['x'+c.i]){const s=b.seen[c.i];if(s&&Math.abs(s.t-this.when())<6&&s.r!==c.r&&this.rnd()<.35+.6*this.S.wit&&Math.hypot(s.x-(ROOMS[c.r].r[0]+ROOMS[c.r].r[2]/2)*T,s.y-(ROOMS[c.r].r[1]+ROOMS[c.r].r[3]/2)*T)>560){m.claim['x'+c.i]=1;return this.put(q,'not',{a:c.i,r:s.r})}}
  if(n===0){let w=null;for(const k in b.seen){const s=b.seen[k];if(this.p[k].live&&Math.abs(s.t-this.when())<4&&this.rnd()<.8)w=+k}const r=this.roomThen(q,this.when());return w!=null&&b.sus[w]<.2?this.put(q,'with',{a:w,r}):this.put(q,'was',{r})}
  let t=-1,v=.28;for(const o of this.p)if(o.live&&o!==q&&b.sus[o.i]>v){v=b.sus[o.i];t=o.i}
  if(t>=0){const s=b.seen[t];return s&&m.at.length&&Math.abs(s.t-this.when())<14?this.put(q,'near',{a:t,r:s.r}):this.put(q,'think',{a:t})}
  return this.rnd()<.6?this.put(q,'idk'):null}
 lie(q,n,ask){const m=this.meet,b=q.b,S=this.S,real=this.roomThen(q,this.when()),bad=m.at.length?m.at[m.at.length-1].r:-1;
  if(ask||n===0){if(m.claim['r'+q.i]==null){let r=real;if(real===bad||this.rnd()>.7)do r=this.int(9);while(r===bad);if(this.rnd()<S.lie){/* better one where nobody else says they were */const said=new Set(m.log.filter(c=>c.r!=null).map(c=>c.r));if(r!==real&&said.has(r))for(let i=0;i<9;i++)if(!said.has(i)&&i!==bad){r=i;break}}m.claim['r'+q.i]=r}return this.put(q,'was',{r:m.claim['r'+q.i]})}
  /* lean on whom the others already look at, or start it */
  const heat=this.heat(q.i);let t=-1,v=-1;for(const o of this.p)if(o.live&&o!==q&&heat[o.i]>v){v=heat[o.i];t=o.i}if(v<.1&&this.rnd()<S.lie){const l=this.crew();t=this.pick(l).i}else if(v<.1)return this.put(q,'idk');
  b.sus[t]=1;return this.rnd()<.5&&bad>=0?this.put(q,'near',{a:t,r:bad}):this.put(q,'think',{a:t})}
 heat(not){const h=Array(this.p.length).fill(0);let n=0;for(const q of this.p)if(q.live&&q.i!==not){n++;for(const o of this.p)h[o.i]+=Math.max(0,q.b.sus[o.i])}return h.map(x=>x/n)}
 /** What a word does to those who hear it. */
 hear(s){const W={saw:1.5,door:1.35,not:.5,near:.24,think:.13,with:-.34,trust:-.16}[s.k];if(!W)return;for(const q of this.p){if(!q.live||q.i===s.i||q.i===s.a)continue;const b=q.b;if(q.fake)continue;const trust=Math.max(.1,1-Math.max(0,b.sus[s.i])*.9);if(b.sure[s.a])continue;b.sus[s.a]+=W*trust*(.75+this.rnd()*.4);
   /* a hard word is a stake: if it is not so, the one who said it must be the forgery */
   if(s.k==='saw'||s.k==='door'){const c=b.seen[s.a];if(c&&this.meet.at.length&&Math.abs(c.t-this.when())<2.5&&nearRoom(c.x,c.y)!==s.r){b.sus[s.i]+=1.6;b.sus[s.a]-=1.3}}}
  const a=this.p[s.a];/* the one named looks back */if(a&&a.live&&!a.fake&&W>0)a.b.sus[s.i]+=W*.55}
 /** The player says something: k and whom or where. Gives back the answer, if there is one. */
 mine(k,o){const q=this.p[this.me],m=this.meet;const s=this.put(q,k,o);
  if(k==='ask'){const a=this.p[o.a];if(a.live)return a.fake?this.lie(a,0,1):this.truth(a,0,1)}
  if(k==='was'){/* does anyone know better? */for(const w of this.p){if(!w.live||w===q||w.fake)continue;const c=w.b.seen[q.i];if(c&&Math.abs(c.t-this.when())<5&&c.r!==o.r&&Math.hypot(c.x-(ROOMS[o.r].r[0]+ROOMS[o.r].r[2]/2)*T,c.y-(ROOMS[o.r].r[1]+ROOMS[o.r].r[3]/2)*T)>560&&this.rnd()<.5+.5*this.S.wit)return this.put(w,'not',{a:q.i,r:c.r})}for(const w of this.p){if(!w.live||w===q||w.fake)continue;const c=w.b.seen[q.i];if(c&&Math.abs(c.t-this.when())<5&&c.r===o.r)return this.put(w,'with',{a:q.i,r:o.r})}}
  if((k==='think'||k==='near')&&this.rnd()<.8){const a=this.p[o.a];if(a.live)return this.put(a,'deny',{a:q.i})}return null}
 /** Everyone drops a token; mine is a seat or -1 (nobody). */
 vote(mine){const m=this.meet;for(const q of this.p){if(!q.live)continue;if(q.i===this.me){m.votes[q.i]=mine;continue}const b=q.b;let t=-1,v=this.S.thr;if(q.fake){const h=this.heat(q.i);h[q.i]=-1;v=.3;for(const o of this.p)if(o.live&&h[o.i]>v){v=h[o.i];t=o.i}}else for(const o of this.p)if(o.live&&o!==q&&b.sus[o.i]>v){v=b.sus[o.i];t=o.i}m.votes[q.i]=t}
  const n={};for(const k in m.votes)n[m.votes[k]]=(n[m.votes[k]]||0)+1;let top=-1,c=0,tie=false;for(const k in n){if(n[k]>c){c=n[k];top=+k;tie=false}else if(n[k]===c)tie=true}m.out=tie||top<0?-1:top;m.tie=tie;m.phase='count';return m}
 /** After the count: the crate is shut, and back to work. */
 close(){const m=this.meet,o=m.out>=0?this.p[m.out]:null;if(o){o.live=0;if(!o.fake)for(const q of this.p)/* those who pushed for it look worse now */for(const s of m.log)if(s.a===o.i&&(s.k==='saw'||s.k==='door')&&q.i!==s.i&&!q.fake){q.b.sure[s.i]={k:'saw',r:s.r,v:o.i};q.b.sus[s.i]=2.5}}
  this.meet=null;const l=this.p.filter(q=>q.live);l.forEach((q,i)=>{const a=i/l.length*6.283+.4;q.x=32*T+Math.cos(a)*150;q.y=996+Math.sin(a)*68;q.b.idle=.4+this.rnd()*2;q.b.hist=[];q.b.seen={};for(const k in q.b.sure)if(!this.p[k].live)delete q.b.sure[k]});
  const f=this.fake;f.cd=Math.max(12,this.rest(f)*.7);this.cutCd=Math.max(this.cutCd,18);this.check()}
}
if(typeof module!=='undefined')module.exports={Sim,SPOTS,ROOMS,FURN,HALLS,DOORS,FIX,T,GW,GH,grid,solid,field,cellAt,freeNear};
