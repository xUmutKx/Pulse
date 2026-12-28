/* Redoubt: the rules. No drawing, no clock, no Math.random: the same board and the same orders always give the same end.
   A board is plain data (it can be saved, copied and played again). R.log collects what happens, for the eye only. */
const R=(()=>{
const D=typeof DATA!=='undefined'?DATA:require('./data.js');
const T={GROUND:0,WATER:1,ROCK:2,FOREST:3,SAND:4,ICE:5,CHASM:6,LAVA:7,HOUSE:8};
const X=c=>c&7,Y=c=>c>>3,C=(x,y)=>x<0||y<0||x>7||y>7?-1:y*8+x,DX=[0,1,0,-1],DY=[-1,0,1,0];
const NB=[];for(let c=0;c<64;c++)for(let d=0;d<4;d++)NB.push(C(X(c)+DX[d],Y(c)+DY[d]));
const step=(c,d)=>c<0?-1:NB[c*4+d];
const dirTo=(a,b)=>{const x=X(b)-X(a),y=Y(b)-Y(a);return Math.abs(x)>=Math.abs(y)?(x>0?1:x<0?3:y<0?0:2):y<0?0:2};
const dist=(a,b)=>Math.abs(X(a)-X(b))+Math.abs(Y(a)-Y(b));
const ARR=['ter','thp','fire','smoke','acid','hs','item','belt','dec'];
const clone=s=>{const o=Object.assign({},s);for(const k of ARR)o[k]=s[k].slice();o.u=s.u.map(u=>Object.assign({},u));o.sp=s.sp.map(q=>Object.assign({},q));o.sc=Object.assign({},s.sc);if(s.env)o.env=Object.assign({},s.env,{c:s.env.c.slice()});return o};
const blank=()=>{const s={v:1,r:1,turn:1,max:4,grid:7,gmax:7,isl:0,phase:'play',over:null,u:[],sp:[],nid:1,pas:{},diff:1,lvl:0,pool:['clod'],cap:5,rate:2,elite:0,sc:{kill:0,lost:0,hull:0,block:0,rocks:0,drown:0,bump:0,ff:0,ignite:0,freeze:0,leader:0,crate:0,elite:0,cut:0,best:0},obj:null,env:null,cur:0};for(const k of ARR)s[k]=new Array(64).fill(0);return s};
const rnd=s=>{let t=s.r=(s.r+0x6D2B79F5)>>>0;t=Math.imul(t^t>>>15,t|1);t^=t+Math.imul(t^t>>>7,t|61);return((t^t>>>14)>>>0)/4294967296};
const ri=(s,n)=>rnd(s)*n|0;
const API={log:null};
const ev=(s,o)=>{if(API.log){if(!API.light)o.s=clone(s);API.log.push(o)}};
const at=(s,c)=>{if(c<0)return null;const l=s.u;for(let i=0;i<l.length;i++){const u=l[i];if(u.c===c&&!u.dead)return u}return null};
const byId=(s,i)=>s.u.find(u=>u.i===i);
const PC={};
/** The numbers of a weapon with its paid improvements. */
const par=w=>{const k=w.id+(w.a?'a':'')+(w.b?'b':'');if(PC[k])return PC[k];const q=D.W[w.id];return PC[k]=Object.assign({},q.p,w.a&&q.a?q.a.p:null,w.b&&q.b?q.b.p:null)};
const aura=(s,k)=>{for(const u of s.u)if(!u.dead&&u.au===k&&!u.ic)return u;return null};
const armored=(s,u)=>u.ar||u.s===1&&!u.au&&aura(s,'shell')||u.s===0&&s.pas.hide;
const flies=u=>u.fl&&!u.ic&&!u.wr;
const held=(s,u)=>{if(!u.wb)return false;const h=byId(s,u.wb);return!!(h&&!h.dead&&dist(h.c,u.c)===1)};
const tough=(s,u)=>u.s===0&&s.pas.lined;

function heat(s,c,u){if(u.sh||u.wr)return;if(u.ic){u.ic=0;ev(s,{k:'thaw',c});return}if(tough(s,u)||u.nofire||u.fi||u.s===0&&s.pas.furnace)return;if(s.ter[c]===T.WATER&&!u.fl)return;u.fi=1;s.sc.ignite++;ev(s,{k:'burn',c})}
function setFire(s,c){const t=s.ter[c];if(t===T.ICE){s.ter[c]=T.WATER;ev(s,{k:'melt',c});const u=at(s,c);if(u){heat(s,c,u);land(s,u)}return}
  if(t!==T.WATER&&t!==T.CHASM&&t!==T.LAVA&&t!==T.HOUSE&&t!==T.ROCK){if(t===T.FOREST){s.ter[c]=T.GROUND;s.dec[c]=3}s.smoke[c]=0;s.acid[c]=0;if(!s.fire[c]){s.fire[c]=1;ev(s,{k:'fire',c})}}
  const u=at(s,c);if(u)heat(s,c,u)}
function setSmoke(s,c){if(s.ter[c]===T.HOUSE)return;s.fire[c]=0;s.smoke[c]=1;ev(s,{k:'smoke',c})}
function setIce(s,c){const t=s.ter[c];s.fire[c]=0;if(t===T.WATER){s.ter[c]=T.ICE;s.thp[c]=2;s.acid[c]=0}else if(t===T.LAVA)s.ter[c]=T.GROUND;else if(t===T.HOUSE)s.hs[c]=1;const u=at(s,c);if(u&&!u.sh&&!u.wr&&!u.ic){u.ic=1;u.fi=0;if(u.s===1)s.sc.freeze++;}ev(s,{k:'ice',c});if(u&&u.ic&&u.fl)land(s,u)}
function setAcid(s,c){const u=at(s,c),t=s.ter[c];if(u){if(!u.sh&&!tough(s,u))u.ac=1}else if(t===T.HOUSE||t===T.ROCK||t===T.CHASM||t===T.LAVA)return;else{s.acid[c]=1;s.fire[c]=0}ev(s,{k:'acid',c})}
function setShield(s,c){const u=at(s,c);if(u)u.sh=1;else if(s.ter[c]===T.HOUSE)s.hs[c]=2;ev(s,{k:'shield',c})}

function die(s,u,how){if(u.dead||u.wr)return;const c=u.c;
  if(u.s===0){u.hp=0;u.wr=1;u.fi=u.ic=u.ac=0;u.q=null;s.sc.wreck=(s.sc.wreck||0)+1;if(how==='chasm'){u.c=-1;u.gone=1}ev(s,{k:'wreck',c,i:u.i});return}
  u.hp=0;u.dead=1;ev(s,{k:'die',c,i:u.i,how});
  if(u.s===1&&!u.minor){s.sc.kill++;if(u.el)s.sc.elite++;if(u.ld)s.sc.leader++;if(how==='drown'||how==='chasm')s.sc.drown++;if(how==='bump')s.sc.bump++;const b=s.cur&&byId(s,s.cur);if(b&&b.s===0){b.xp=(b.xp||0)+(u.ld?4:u.el?2:1);s.sc.now=(s.sc.now||0)+1;if(s.sc.now>s.sc.best)s.sc.best=s.sc.now}else if(!s.cur)s.sc.ff++}
  if(u.mark)s.sc.marked=1;
  if(how==='drown'||how==='chasm'){if(u.kind==='dam')flood(s,u);return}
  const t=s.ter[c];if(u.ac&&t!==T.HOUSE&&t!==T.CHASM&&t!==T.LAVA)s.acid[c]=1;
  if(u.kind==='barrel'){s.acid[c]=1;s.sc.barrel=(s.sc.barrel||0)+1;ev(s,{k:'acid',c})}
  if(u.kind==='dam')flood(s,u);
  if(u.pop||u.s===1&&!u.au&&!u.minor&&aura(s,'gas')){ev(s,{k:'boom',c});for(let d=0;d<4;d++)hit(s,step(c,d),{d:1})}
  if(u.kind==='slag'){let n=0;for(let d=0;d<4&&n<2;d++){const q=step(c,d);if(q>=0&&open(s,q)&&!at(s,q)){const m=make(s,'slaglet',q);if(u.el)m.hp=m.mx=m.mx+1;n++;ev(s,{k:'rise',c:q})}}}}
function flood(s,u){const x=X(u.c);s.sc.dam=1;for(let y=0;y<8;y++){const c=C(x,y);if(s.ter[c]===T.HOUSE||s.ter[c]===T.ROCK)continue;s.ter[c]=T.WATER;s.fire[c]=0;s.item[c]=0;ev(s,{k:'flood',c});const w=at(s,c);if(w)land(s,w)}}

/** [raw] harm from fire, fall and collision: neither shell nor acid changes it. */
function hurt(s,u,n,raw,how){if(!u||u.dead||u.wr||n<=0)return 0;const c=u.c;if(u.sh){u.sh=0;ev(s,{k:'pop',c});return 0}if(u.ic){u.ic=0;ev(s,{k:'thaw',c});return 0}
  if(!raw){if(u.ac)n*=2;else if(armored(s,u))n--;if(n<=0){ev(s,{k:'clank',c});return 0}}
  const m=Math.min(n,u.hp);u.hp-=m;if(u.s===0)s.sc.hull+=m;ev(s,{k:'dmg',c,n:m,i:u.i});
  if(u.hp<=0)die(s,u,how||'hit');
  return m}
function hurtTile(s,c,d,raw){const t=s.ter[c];
  if(t===T.HOUSE){if(s.hs[c]){s.hs[c]=0;ev(s,{k:'pop',c});return}const m=Math.min(d,s.thp[c]);s.thp[c]-=m;s.grid-=m;s.sc.lost+=m;ev(s,{k:'house',c,n:m});if(s.thp[c]<=0){s.ter[c]=T.GROUND;s.dec[c]=1;s.sc.ruins=(s.sc.ruins||0)+1;ev(s,{k:'ruin',c})}}
  else if(t===T.ROCK){if(--s.thp[c]<=0){s.ter[c]=T.GROUND;s.dec[c]=2;s.sc.rocks++;ev(s,{k:'crush',c})}else ev(s,{k:'chip',c})}
  else if(raw)return;
  else if(t===T.ICE){if(--s.thp[c]<=0){s.ter[c]=T.WATER;ev(s,{k:'melt',c});const u=at(s,c);if(u)land(s,u)}else ev(s,{k:'crack',c})}
  else if(t===T.FOREST)setFire(s,c);
  else if(t===T.SAND){s.ter[c]=T.GROUND;setSmoke(s,c)}
  if(s.item[c]===3){s.item[c]=0;ev(s,{k:'crush',c})}}
/** What a blow does to one square, in fixed order. */
function hit(s,c,o){if(c<0)return;ev(s,{k:'hit',c,o});const u=at(s,c);
  if(o.d){let d=o.d;if(o.safe&&(s.ter[c]===T.HOUSE||u&&u.s===0))d=0;if(u&&o.vice&&u.ic&&d){u.ic=0;d+=o.vice}if(u&&o.vfire&&u.fi)d+=o.vfire;if(d){if(u)hurt(s,u,d);hurtTile(s,c,d)}}
  if(o.fire)setFire(s,c);if(o.ice)setIce(s,c);if(o.acid)setAcid(s,c);if(o.smoke)setSmoke(s,c);if(o.shield)setShield(s,c);
  if(o.heal){const v=at(s,c);if(v&&v.s===0)mend(s,v,o.heal)}}
function mend(s,u,n){if(u.wr){if(u.gone)return;u.wr=0;u.hp=0}u.hp=Math.min(u.mx,u.hp+n);u.fi=u.ac=u.ic=0;ev(s,{k:'heal',c:u.c,n})}
const open=(s,c)=>{const t=s.ter[c];return t!==T.HOUSE&&t!==T.ROCK&&t!==T.WATER&&t!==T.CHASM&&t!==T.LAVA};
const solid=(s,c)=>s.ter[c]===T.HOUSE||s.ter[c]===T.ROCK;
function place(s,u,c){u.c=c;u.wb=0;for(const w of s.u)if(w.wb===u.i)w.wb=0}
/** Something comes to stand on a square. */
function land(s,u){if(u.dead||u.c<0)return;const c=u.c,t=s.ter[c],low=!u.fl||u.ic||u.wr;
  if(low){if(t===T.WATER){if(!u.ms){die(s,u,'drown');return}u.fi=0;if(s.acid[c]&&!u.sh&&!tough(s,u))u.ac=1}
    else if(t===T.CHASM){if(u.wr){u.c=-1;u.gone=1;ev(s,{k:'fall',c})}else die(s,u,'chasm');return}
    else if(t===T.LAVA){if(!u.ms){die(s,u,'drown');return}heat(s,c,u)}
    else if(s.acid[c]&&!u.wr){s.acid[c]=0;if(!u.sh&&!tough(s,u))u.ac=1;ev(s,{k:'acid',c})}}
  if(s.fire[c])heat(s,c,u);
  const m=s.item[c];if(m&&!u.wr){if(m===3){s.item[c]=0;if(u.s===0){s.sc.crate=1;ev(s,{k:'crate',c})}else ev(s,{k:'crush',c})}else if(low){s.item[c]=0;ev(s,{k:'boom',c});if(m===1)hurt(s,u,3);else setIce(s,c)}}}
function push(s,c,d,n){const u=at(s,c);if(!u||u.dead||u.st)return false;const q=step(c,d);if(q<0){ev(s,{k:'edge',c,d});return false}
  const o=at(s,q);if(o||solid(s,q)){ev(s,{k:'bump',c,d,to:q,i:u.i});const m=1+(s.pas.amp||0);hurt(s,u,u.s===1?m:1,1,'bump');if(o)hurt(s,o,o.s===1?m:1,1,'bump');else hurtTile(s,q,1,1);return false}
  place(s,u,q);ev(s,{k:'push',c,d,to:q,i:u.i});land(s,u);if(n>1&&!u.dead)push(s,q,d,n-1);return true}

/* ---- the ways a weapon works ---- */
const ray=(s,c,d,max=9)=>{let p=c,q;for(let i=0;i<max;i++){q=step(p,d);if(q<0)break;p=q;if(at(s,p)||solid(s,p))break}return p===c?-1:p};
const LR=d=>[(d+3)&3,(d+1)&3];
const K={
 /* a blow at arm's length; [dash] runs up to it first */
 melee:{t(s,u,p){const l=[];for(let d=0;d<4;d++){if(p.dash){const c=ray(s,u.c,d);if(c>=0)l.push(c)}else{let c=u.c;for(let i=0;i<(p.r||1);i++){c=step(c,d);if(c<0)break;l.push(c)}}}return l},
  foot(s,f,c,p){const d=dirTo(f,c),l=[c];if(p.sweep)for(const e of LR(d)){const q=step(c,e);if(q>=0)l.push(q)}return l},
  go(s,u,c,p){const d=dirTo(u.c,c);if(p.dash&&dist(u.c,c)>1){const q=step(c,(d+2)&3),f=u.c;place(s,u,q);ev(s,{k:'dash',c:f,to:q,i:u.i,d});land(s,u);if(u.wr||u.dead)return}
   const l=K.melee.foot(s,u.c,c,p);ev(s,{k:'swing',c:u.c,to:c,d,i:u.i,fx:p.fx});for(const q of l)hit(s,q,p);if(p.push)for(const q of l)push(s,q,d,p.push);if(p.web){const v=at(s,c);if(v&&v.s!==u.s)v.wb=u.i}if(p.back)push(s,u.c,(d+2)&3);if(p.self)hurt(s,u,p.self)}},
 /* over the shoulder: the neighbour ends up on the other side */
 toss:{t(s,u,p){const l=[];for(let d=0;d<4;d++){const a=step(u.c,d),v=at(s,a);if(!v||v.st)continue;let b=step(u.c,(d+2)&3);if(b<0||at(s,b)||solid(s,b))continue;l.push(a)}return l},foot:(s,f,c)=>[c],
  go(s,u,c,p){const d=dirTo(u.c,c),v=at(s,c),b=step(u.c,(d+2)&3);if(!v)return;ev(s,{k:'swing',c:u.c,to:c,d,i:u.i,fx:'grab'});place(s,v,b);ev(s,{k:'fly',c,to:b,i:v.i});land(s,v);if(!v.dead)hit(s,b,p);if(p.push&&!v.dead)push(s,b,(d+2)&3)}},
 /* flies until it meets something */
 shot:{t(s,u,p){const l=[];for(let d=0;d<4;d++){const c=ray(s,u.c,d);if(c>=0)l.push(c)}return l},dir:1,
  foot(s,f,c,p){const d=dirTo(f,c),l=[c];if(p.spread)for(const e of LR(d)){const q=step(c,e);if(q>=0)l.push(q)}if(p.both){const q=ray(s,f,(d+2)&3);if(q>=0)l.push(q)}return l},
  go(s,u,c0,p){const f=u.c,d=dirTo(f,c0),c=ray(s,f,d);if(c<0)return;ev(s,{k:'shot',c:f,to:c,d,i:u.i,fx:p.fx,both:p.both?ray(s,f,(d+2)&3):-1});
   if(p.hook){const v=at(s,c),q=step(f,d);if(v&&!v.st){if(c!==q){let e=c;while(e!==q){const n=step(e,(d+2)&3);if(at(s,n)||solid(s,n))break;place(s,v,n);ev(s,{k:'push',c:e,d:(d+2)&3,to:n,i:v.i});e=n;land(s,v);if(v.dead||v.c!==e)return}if(p.d&&v.s!==u.s)hit(s,e,p)}else if(p.d&&v.s!==u.s)hit(s,c,p);if(p.guard&&v.s===0)setShield(s,v.c)}else if(v||solid(s,c)){const b=step(c,(d+2)&3);if(b!==f){place(s,u,b);ev(s,{k:'dash',c:f,to:b,i:u.i,d});land(s,u)}}return}
   const l=K.shot.foot(s,f,c,p);const e=l.map((q,i)=>p.both&&i===l.length-1&&l.length>1?(d+2)&3:d);for(const q of l)hit(s,q,p);if(p.push)l.forEach((q,i)=>push(s,q,p.out&&i?LR(d)[i-1]:e[i],p.push));if(p.pull)push(s,c,(d+2)&3,p.pull);if(p.wake)hit(s,step(f,(d+2)&3),{smoke:1});if(p.back)push(s,f,(d+2)&3)}},
 /* thrown in a high arc over everything */
 lob:{t(s,u,p){const l=[];for(let d=0;d<4;d++){let c=u.c;for(let i=1;i<=(p.r||9);i++){c=step(c,d);if(c<0)break;if(i<(p.min||2))continue;if(p.put&&(!open(s,c)||at(s,c)))continue;if(p.turn){const v=at(s,c);if(!v||v.s!==1||!v.q)continue}l.push(c)}}return l},
  foot(s,f,c,p){const l=[c];if(p.d2||p.around)for(let d=0;d<4;d++){const q=step(c,d);if(q>=0)l.push(q)}if(p.line){const d=dirTo(f,c);let q=c;for(let i=0;i<p.line;i++){q=step(q,d);if(q>=0)l.push(q)}}if(p.side)for(const e of LR(dirTo(f,c))){const q=step(c,e);if(q>=0)l.push(q)}return l},
  go(s,u,c,p){const f=u.c,d=dirTo(f,c);ev(s,{k:'lob',c:f,to:c,i:u.i,d,fx:p.fx});
   if(p.put){if(at(s,c)||!open(s,c)){hit(s,c,{d:p.d||1})}else{const m=make(s,p.put,c);if(p.puthp)m.hp=m.mx=p.puthp;m.q=m.w[0]&&m.s===1?{x:0,y:0}:null;ev(s,{k:'rise',c})}}
   else if(p.lay){if(!at(s,c)&&open(s,c)){s.item[c]=p.lay;ev(s,{k:'lay',c})}}
   else if(p.turn){const v=at(s,c);ev(s,{k:'hit',c,o:p});if(v&&v.q){v.q={x:-v.q.x,y:-v.q.y};if(p.d)hurt(s,v,p.d);ev(s,{k:'turn',c})}}
   else{hit(s,c,p);if(p.line||p.side)for(const q of K.lob.foot(s,f,c,Object.assign({},p,{d2:0,around:0})).slice(1))hit(s,q,p);if(p.d2||p.ring)for(let e=0;e<4;e++)hit(s,step(c,e),Object.assign({d:p.d2,safe:p.safe2},p.ring))}
   if(p.push)push(s,c,d,p.push);if(p.pull)push(s,c,(d+2)&3,p.pull);if(p.around)for(let e=0;e<4;e++){const q=step(c,e);if(q>=0)push(s,q,p.around>0?e:(e+2)&3)}if(p.wings)for(const e of LR(d)){const q=step(c,e);if(q>=0)push(s,q,e)}if(p.selfice)setIce(s,u.c);if(p.back)push(s,u.c,(d+2)&3);if(p.selfd)hurt(s,u,p.selfd)}},
 /* on the spot, for everything beside it */
 self:{t:(s,u,p)=>[u.c],foot(s,f,c,p){const l=[];if(p.diag){for(const[a,b]of[[1,1],[1,-1],[-1,1],[-1,-1]]){const q=C(X(f)+a,Y(f)+b);if(q>=0)l.push(q)}}else for(let d=0;d<4;d++){let q=f;for(let i=0;i<(p.lines?7:1);i++){q=step(q,d);if(q<0)break;l.push(q)}}return l},
  go(s,u,c,p){const f=u.c;ev(s,{k:'pulse',c:f,i:u.i,fx:p.fx});
   if(p.lines){for(let d=0;d<4;d++){let q=f;for(let i=0;i<7;i++){q=step(q,d);if(q<0)break;if(i>0||p.push)push(s,q,p.push?d:(d+2)&3);if(p.d&&i===0)hit(s,q,p);if(p.push&&at(s,q))break}}return}
   if(p.turnabout){const v=[];for(let d=0;d<4;d++){const q=step(f,d),w=at(s,q);v.push(w&&!w.st&&!w.dead?w:null)}const moved=[];for(let d=0;d<4;d++)if(v[d]){const q=step(f,(d+1)&3);if(q<0||solid(s,q))continue;const w=at(s,q);if(w&&!v[(d+1)&3])continue;moved.push([v[d],q,step(f,d)])}
     for(let again=1;again;){again=0;for(let i=moved.length-1;i>=0;i--){const o=at(s,moved[i][1]);if(o&&!moved.some(m=>m[0]===o)){moved.splice(i,1);again=1}}}
     for(const m of moved){place(s,m[0],m[1])}for(const m of moved)ev(s,{k:'fly',c:m[2],to:m[1],i:m[0].i});for(const m of moved){land(s,m[0]);if(p.d&&!m[0].dead&&m[0].s!==u.s)hurt(s,m[0],p.d)}return}
   const l=K.self.foot(s,f,c,p);if(p.here)hit(s,f,p.here);for(const q of l)hit(s,q,p);if(p.push&&!p.diag)for(let d=0;d<4;d++)push(s,step(f,d),d,p.push);if(p.raise)for(let d=0;d<4;d++){const q=step(f,d);if(q>=0&&!at(s,q)&&open(s,q)){make(s,'boulder',q);ev(s,{k:'rise',c:q})}}if(p.selfheal)mend(s,u,p.selfheal);if(p.burst)hurt(s,u,9,1)}},
 /* over the heads to a free square */
 leap:{t(s,u,p){const l=[];for(let d=0;d<4;d++){let c=u.c;for(let i=1;i<=(p.r||2);i++){c=step(c,d);if(c<0)break;if(i<(p.min||2))continue;if(!at(s,c)&&!solid(s,c)&&(u.fl||s.ter[c]!==T.CHASM))l.push(c)}}return l},
  foot(s,f,c,p){const d=dirTo(f,c),l=[];if(p.over){let q=step(f,d);while(q!==c&&q>=0){l.push(q);q=step(q,d)}}if(p.slam)for(let e=0;e<4;e++){const q=step(c,e);if(q>=0)l.push(q)}return l},
  go(s,u,c,p){const f=u.c,d=dirTo(f,c);const over=[];let q=step(f,d);while(q!==c&&q>=0){over.push(q);q=step(q,d)}place(s,u,c);ev(s,{k:'leap',c:f,to:c,i:u.i});if(p.over)for(const e of over)hit(s,e,p.over);land(s,u);if(u.wr)return;if(p.slam)for(let e=0;e<4;e++)hit(s,step(c,e),p.slam);if(p.push)for(let e=0;e<4;e++)push(s,step(c,e),e,p.push);if(p.leave)hit(s,f,p.leave)}},
 /* runs until it hits */
 charge:{t(s,u,p){const l=[];for(let d=0;d<4;d++){const c=ray(s,u.c,d,p.r||9);if(c>=0)l.push(c)}return l},dir:1,foot:(s,f,c)=>[c],
  go(s,u,c0,p){const f=u.c,d=dirTo(f,c0),c=ray(s,f,d,p.r||9);if(c<0)return;const full=at(s,c)||solid(s,c),end=full?step(c,(d+2)&3):c;if(end!==f){let q=f;const path=[];while(q!==end){path.push(q);const n=step(q,d);if(!u.fl&&s.ter[n]===T.CHASM||!u.fl&&!u.ms&&(s.ter[n]===T.WATER||s.ter[n]===T.LAVA)){q=n;place(s,u,q);ev(s,{k:'dash',c:f,to:q,i:u.i,d});land(s,u);return}q=n}place(s,u,end);ev(s,{k:'dash',c:f,to:end,i:u.i,d});if(p.trail)for(const e of path)hit(s,e,p.trail);land(s,u);if(u.dead||u.wr)return}
   if(full){hit(s,c,p);if(p.push)push(s,c,d,p.push);if(p.self)hurt(s,u,p.self)}}},
 /* goes through everything and weakens */
 beam:{t(s,u,p){const l=[];for(let d=0;d<4;d++){const c=step(u.c,d);if(c>=0)l.push(c)}return l},dir:1,foot(s,f,c,p){const d=dirTo(f,c),l=[];let q=c;while(q>=0){l.push(q);if(solid(s,q))break;q=step(q,d)}return l},
  go(s,u,c,p){const f=u.c,d=dirTo(f,c),l=K.beam.foot(s,f,c,p);ev(s,{k:'beam',c:f,to:l[l.length-1],i:u.i,d,fx:p.fx});let n=p.d;for(const q of l){hit(s,q,Object.assign({},p,{d:Math.max(p.minD||1,n)}));n--}if(p.push)for(let i=l.length-1;i>=0;i--)push(s,l[i],d)}},
 /* leaps from one neighbour to the next */
 arc:{t(s,u,p){const l=[];for(let d=0;d<4;d++){const c=step(u.c,d);if(c>=0)l.push(c)}return l},foot(s,f,c,p){const l=[c],seen={[f]:1,[c]:1};if(!at(s,c)&&!(p.wire&&s.ter[c]===T.HOUSE))return l;for(let i=0;i<l.length;i++)for(let d=0;d<4;d++){const q=step(l[i],d);if(q<0||seen[q])continue;const v=at(s,q);if(v&&!(p.wire&&v.s===0)||p.wire&&s.ter[q]===T.HOUSE){seen[q]=1;l.push(q)}}return l},
  go(s,u,c,p){const l=K.arc.foot(s,u.c,c,p);ev(s,{k:'arc',c:u.c,l,i:u.i});for(const q of l)if(!(p.wire&&s.ter[q]===T.HOUSE))hit(s,q,p)}},
 /* two change places */
 swap:{t(s,u,p){const l=[];for(let d=0;d<4;d++){let c=u.c;for(let i=1;i<=(p.r||2);i++){c=step(c,d);if(c<0)break;const v=at(s,c);if(solid(s,c)||v&&v.st||!v&&!p.free)continue;l.push(c)}}return l},foot:(s,f,c)=>[c],
  go(s,u,c,p){const f=u.c,v=at(s,c);place(s,u,c);if(v)place(s,v,f);ev(s,{k:'swap',c:f,to:c,i:u.i});land(s,u);if(v){if(p.d&&v.s!==u.s)hit(s,f,p);if(!v.dead)land(s,v)}if(p.push&&!u.wr)for(let e=0;e<4;e++){const q=step(u.c,e);if(q>=0&&q!==f)push(s,q,e)}}},
 /* one way, everybody (or the own line) */
 wind:{t(s,u,p){const l=[];for(let d=0;d<4;d++){const c=step(u.c,d);if(c>=0)l.push(c)}return l},foot(s,f,c,p){if(p.all)return[];const d=dirTo(f,c),l=[];let q=f;while((q=step(q,d))>=0)l.push(q);return l},
  go(s,u,c,p){const d=dirTo(u.c,c);ev(s,{k:'wind',c:u.c,d,i:u.i,all:p.all});let l;if(p.all)l=s.u.filter(v=>!v.dead&&v!==u&&v.c>=0&&(!p.foes||v.s!==0)).map(v=>v.c);else{l=[];let q=u.c;while((q=step(q,d))>=0)l.push(q)}l.sort((a,b)=>(X(b)-X(a))*DX[d]+(Y(b)-Y(a))*DY[d]);for(const q of l){const v=at(s,q);if(v&&p.d)hit(s,q,{d:p.d});push(s,q,d)}}},
 /* anywhere on the board */
 any:{t(s,u,p){const l=[];if(p.ally){for(const v of s.u)if(v.s===0&&!v.gone&&!v.dead)l.push(v.c);return l}if(p.foes){return s.u.some(v=>v.s===1&&!v.dead)?[u.c]:[]}for(let c=0;c<64;c++)if(!p.ground||open(s,c)&&!at(s,c))l.push(c);return l},foot:(s,f,c,p)=>p.foes?s.u.filter(v=>v.s===1&&!v.dead).map(v=>v.c):[c],
  go(s,u,c,p){ev(s,{k:'call',c,i:u.i,fx:p.fx});for(const q of K.any.foot(s,u.c,c,p))hit(s,q,p);if(p.around)for(let e=0;e<4;e++){const q=step(c,e);if(q>=0)push(s,q,e)}}},
 none:{t:()=>[],foot:()=>[],go(){}}};

function make(s,kind,c,o){const f=D.F[kind]||D.O[kind],u=Object.assign({i:s.nid++,kind,s:f.s==null?1:f.s,c,hp:f.hp,mx:f.hp,mv:f.mv||0,fl:f.fl||0,ar:f.ar||0,ms:f.ms||0,st:f.st||0,w:f.w?[{id:f.w}]:[],q:null},f.x||null,o||null);s.u.push(u);return u}
/** A foe of rank [el] 0, 1 (elder). */
function foe(s,kind,c,el){const f=D.F[kind],u=make(s,kind,c);if(f.au)u.au=f.au;if(f.ld)u.ld=1;if(el&&f.el){u.el=1;u.hp=u.mx=f.hp+(f.el.hp||2);u.w=[{id:f.w,a:1}];if(f.el.x)Object.assign(u,f.el.x)}const m=!u.au&&aura(s,'marrow');if(m){u.hp++;u.mx++;u.mar=1}if(u.au==='marrow')for(const v of s.u)if(v.s===1&&!v.dead&&!v.au&&!v.mar){v.mar=1;v.hp++;v.mx++}return u}

/* ---- walking ---- */
function reach(s,u){const m=new Map(),par=m.par={};if(u.wr||u.ic||held(s,u)&&!u.slip&&!s.pas.lined||u.st)return m;let mv=u.mvx!=null?u.mvx:u.mv+(u.s===0?(s.pas.spring||0)+(u.sprint&&s.turn===1?2:0):aura(s,'drum')&&!u.au?1:0);if(mv<=0)return m;
  const fl=u.fl,jump=u.jump,seen={[u.c]:0};let l=[u.c];
  for(let i=1;i<=mv&&l.length;i++){const n=[];for(const c of l)for(let d=0;d<4;d++){const q=step(c,d);if(q<0||seen[q]!=null)continue;const t=s.ter[q],o=at(s,q);if(!jump){if(t===T.HOUSE||t===T.ROCK)continue;if(o&&o.s!==u.s&&!(u.ghost))continue;if(!fl&&(t===T.CHASM||(t===T.WATER||t===T.LAVA)&&!u.ms))continue}
    seen[q]=i;par[q]=c;n.push(q);if(o||solid(s,q)||!fl&&(t===T.CHASM||(t===T.WATER||t===T.LAVA)&&!u.ms))continue;m.set(q,c)}l=n}
  m.seen=seen;return m}
/** The way to a square: from where it stands, step by step. */
const way=(m,u,c)=>{const p=[c];let k=0;while(p[0]!==u.c&&k++<64){const f=m.par[p[0]];if(f==null){p.unshift(u.c);break}p.unshift(f)}return p};
const canMove=(s,u)=>!u.wr&&!u.dead&&!u.ic&&!u.mvd&&(!u.act||u.mvx>0);
const wet=(s,u)=>!flies(u)&&u.c>=0&&s.ter[u.c]===T.WATER;
const mute=(s,u)=>u.ic||u.wr||s.smoke[u.c]&&!u.clear&&!tough(s,u)||u.s===0&&wet(s,u);
const passive=w=>D.W[w.id].k==='pas';
const canUse=(s,u,k)=>{const w=u.w[k];return!!w&&!u.act&&!mute(s,u)&&!passive(w)&&left(u,k)!==0};
/** How often a weapon may still be used; -1: always. */
const left=(u,k)=>{const n=par(u.w[k]).uses;return n?Math.max(0,n-(u['n'+k]||0)):-1};
const targets=(s,u,k)=>{const w=u.w[k];return w?K[D.W[w.id].k].t(s,u,par(w)):[]};

/* ---- orders ---- */
const sweep=s=>{if(s.u.some(u=>u.dead))s.u=s.u.filter(u=>!u.dead)};
/** Carries out an order. m: walk, w: weapon, r: mend, e: end of turn. Answers false when it is not allowed. */
function act(s,a){if(s.over)return false;if(a.a==='e'){endTurn(s);return true}
  const u=byId(s,a.i);if(!u||u.s!==0||u.c<0)return false;s.cur=u.i;s.sc.now=0;
  if(a.a==='m'){if(!canMove(s,u))return false;const m=reach(s,u);if(!m.has(a.c))return false;const path=way(m,u,a.c);u.mvd=1;if(u.act)u.mvx=0;place(s,u,a.c);ev(s,{k:'walk',path,i:u.i,c:path[0],to:a.c});land(s,u);u.walked=1}
  else if(a.a==='w'){if(!canUse(s,u,a.s))return false;const w=u.w[a.s],p=par(w);if(!K[D.W[w.id].k].t(s,u,p).includes(a.c))return false;u.act=1;u['n'+a.s]=(u['n'+a.s]||0)+1;K[D.W[w.id].k].go(s,u,a.c,p);done(s,u)}
  else if(a.a==='r'){if(u.act||u.wr)return false;u.act=1;mend(s,u,1+(s.pas.parts||0));if(u.mender)for(let d=0;d<4;d++){const v=at(s,step(u.c,d));if(v&&v.s===0&&!v.wr)mend(s,v,1)}if(u.shove)for(let d=0;d<4;d++)push(s,step(u.c,d),d);done(s,u)}
  else return false;
  s.cur=0;sweep(s);return true}
function done(s,u){if(u.wr)return;if(u.twice&&!u.walked&&!u.again){u.again=1;u.act=0;u.mvd=1}else if(u.after){u.mvx=u.after;u.mvd=0}else u.mvd=1}

/* ---- the turn of the ground ---- */
const aimCell=(s,u)=>{if(!u.q)return-1;return C(X(u.c)+u.q.x,Y(u.c)+u.q.y)};
/** The weapon of a foe goes off where it was pointed, seen from where the foe stands now. */
function strike(s,u){const w=u.w[0];if(!w||!u.q||u.dead||u.ic||s.smoke[u.c]&&!u.clear)return false;const q=D.W[w.id],p=par(w),k=K[q.k];let c;if(q.k==='self')c=u.c;else if(k.dir){const d=dirTo(0,0),e=dirFrom(u.q);c=step(u.c,e)}else c=aimCell(s,u);if(c<0)return false;if(q.k==='leap'&&(at(s,c)||solid(s,c)))return false;k.go(s,u,c,p);return true}
const dirFrom=q=>Math.abs(q.x)>=Math.abs(q.y)?(q.x>0?1:3):q.y<0?0:2;
function envGo(s){const e=s.env;if(!e||!e.c.length&&e.k!=='wind'&&e.k!=='belt')return;ev(s,{k:'env',e:e.k,l:e.c.slice(),d:e.d});
  if(e.k==='bolt'||e.k==='rock')for(const c of e.c){ev(s,{k:e.k,c});hit(s,c,{d:9})}
  else if(e.k==='frost')for(const c of e.c)setIce(s,c);
  else if(e.k==='vent')for(const c of e.c){ev(s,{k:'boom',c});hit(s,c,{d:1,fire:1})}
  else if(e.k==='tide')for(const c of e.c){if(solid(s,c))continue;s.ter[c]=T.WATER;s.fire[c]=0;s.item[c]=0;ev(s,{k:'flood',c});const u=at(s,c);if(u)land(s,u)}
  else if(e.k==='sink')for(const c of e.c){if(s.ter[c]===T.HOUSE)continue;s.ter[c]=T.CHASM;s.fire[c]=s.smoke[c]=s.acid[c]=s.item[c]=0;ev(s,{k:'sink',c});const u=at(s,c);if(u){if(u.st){u.st=0}land(s,u)}}
  else if(e.k==='wind'){const l=s.u.filter(v=>!v.dead&&v.c>=0).map(v=>v.c);l.sort((a,b)=>(X(b)-X(a))*DX[e.d]+(Y(b)-Y(a))*DY[e.d]);for(const c of l)push(s,c,e.d)}
  else if(e.k==='belt'){const l=s.u.filter(v=>!v.dead&&v.c>=0&&s.belt[v.c]).map(v=>v);const order=[];for(const u of l){order.push(u)}
    /* a full belt moves like one piece: the front goes first */
    const doneB={};const mv=u=>{if(doneB[u.i])return;doneB[u.i]=1;const c=u.c,d=s.belt[c]-1,q=step(c,d);const o=at(s,q);if(o&&s.belt[q]&&!doneB[o.i])mv(o);if(!u.dead)push(s,c,d)};for(const u of order)mv(u)}
  sweep(s)}
function endTurn(s){resolve(s);if(!s.over)plan(s)}
/** Everything already announced comes true. No chance in here: this is what the forecast runs, too. */
function resolve(s){s.cur=0;ev(s,{k:'phase',n:'foes'});
  for(const u of s.u.slice())if(!u.dead&&u.fi&&!u.wr&&!(u.s===1&&u.nofire)){if(u.s===0&&(s.pas.furnace||0)>1)continue;ev(s,{k:'scorch',c:u.c});hurt(s,u,1,1,'fire')}
  if(s.pas.sting)for(const u of s.u.slice())if(!u.dead&&u.s===1&&s.smoke[u.c])hurt(s,u,s.pas.sting,1,'smoke');
  if(aura(s,'moss'))for(const u of s.u)if(!u.dead&&u.s===1&&!u.au&&u.hp<u.mx){u.hp++;ev(s,{k:'heal',c:u.c,n:1})}
  if(aura(s,'whip'))for(const u of s.u.slice())if(u.s===0&&!u.wr&&u.c>=0&&!u.guest)hurt(s,u,1,1,'whip');
  sweep(s);envGo(s);
  for(const u of s.u.slice()){if(u.dead||u.s!==1||!u.q)continue;ev(s,{k:'turnof',c:u.c,i:u.i});const ok=strike(s,u);if(!ok)ev(s,{k:'fizzle',c:u.c});u.q=null;if(u.egg&&!u.dead){const c=u.c;u.dead=1;sweep(s);const h=foe(s,u.egg>1?'thornling':'sprout',c);if(u.fi)h.fi=1;ev(s,{k:'rise',c})}}
  for(const u of s.u.slice())if(u.kind==='wagon'&&!u.dead&&!u.ic&&!s.sc.away)for(let i=0;i<2&&!u.dead;i++){const q=step(u.c,u.d);if(q<0){u.c=-1;s.sc.away=1;ev(s,{k:'gone',c:-1});break}if(at(s,q)||solid(s,q)){push(s,u.c,u.d);break}const f=u.c;place(s,u,q);ev(s,{k:'push',c:f,to:q,d:u.d,i:u.i});land(s,u)}
  sweep(s);
  if(s.grid<=0){s.grid=0;s.over='lose';ev(s,{k:'end'});return}
  if(s.turn>=s.max){s.over='win';ev(s,{k:'end'});return}
  if(s.hold){const h=s.u.find(u=>u.kind==='bomb');if(!h){s.over='lose';ev(s,{k:'end'});return}}
  const left=[];for(const q of s.sp){const u=at(s,q.c),t=s.ter[q.c];if(t===T.WATER||t===T.CHASM||t===T.LAVA)continue;if(u){s.sc.block++;ev(s,{k:'block',c:q.c});if(!(u.s===0&&s.pas.lid))hurt(s,u,1,1,'block');left.push(q)}else if(s.ter[q.c]===T.HOUSE||s.ter[q.c]===T.ROCK)left.push(q);else{const n=foe(s,q.k,q.c,q.el);if(q.mark)n.mark=1;ev(s,{k:'rise',c:q.c});land(s,n)}}s.sp=left;sweep(s);
  s.turn++;for(const u of s.u)if(u.s===0){u.mvd=u.act=u.walked=u.again=0;delete u.mvx}
  ev(s,{k:'phase',n:'plan'})}

/* ---- how the foes think ---- */
function worth(s,u,c,p,mine){let v=0;const o=at(s,c);
  if(o&&o!==u){if(o.s===0)v+=o.wr?0:o.ic?1:4+(o.hp<=(p.d||0)?1:0);else if(o.s===2)v+=o.keep?6:0;else v-=o.egg||o.pop?1:5}
  else if(s.ter[c]===T.HOUSE)v+=5+(s.obj&&s.obj.cells&&s.obj.cells.includes(c)?1:0)-(mine[c]||0)*2-(s.hs[c]?2:0);return v}
function think(s,u,mine){const w=u.w[0];if(!w)return null;const q=D.W[w.id],p=par(w),k=K[q.k],home=u.c;const from=[home];if(!u.first)for(const c of reach(s,u).keys())from.push(c);
  let best=null;const houses=[];for(let c=0;c<64;c++)if(s.ter[c]===T.HOUSE)houses.push(c);for(const v of s.u)if(v.s===0&&!v.wr&&v.c>=0||v.keep)houses.push(v.c);
  for(const c of from){let base=rnd(s)*1.6;if(s.fire[c]&&!u.nofire&&!u.fi)base-=3;if(s.smoke[c])base-=9;if(s.acid[c]&&!u.fl)base-=1.5;if(s.env&&(s.env.k!=='wind'&&s.env.k!=='belt')&&s.env.c.includes(c))base-=6;if(s.sp.some(z=>z.c===c))base-=4;if(s.item[c]&&s.item[c]<3)base-=.5;
    if(c===home)base-=.4;let near=9;for(const h of houses){const e=dist(c,h);if(e<near)near=e}base-=near*(q.k==='lob'?.12:.3);if(q.k==='lob'||q.k==='shot')if(near<2)base-=.7;
    u.c=c;let top=0,tq=null;
    for(const g of k.t(s,u,p)){let v=0;for(const z of k.foot(s,c,g,p))v+=worth(s,u,z,p,mine);if(p.put||p.lay){v=4;let n=9;for(const h of houses){const e=dist(g,h);if(e<n)n=e}v-=n;if(s.sp.some(z=>z.c===g))v=0}if(q.k==='self'&&p.raise)v+=.3;v+=v>0?rnd(s)*1.2:0;if(v>top){top=v;tq={x:X(g)-X(c),y:Y(g)-Y(c)}}}
    if(u.au)top=0;const v=base+top;if(!best||v>best.v)best={v,c,q:tq,n:top}}
  u.c=home;if(best&&best.n<=0)best.q=null;return best}
function plan(s){envPlan(s);const mine={};
  for(const u of s.u.slice()){if(u.s!==1||u.dead)continue;if(u.ic){u.q=null;continue}if(u.egg||u.pop){u.q={x:0,y:0};continue}
    const b=think(s,u,mine);if(!b){const m=[...reach(s,u).keys()];if(m.length&&u.mv){walkTo(s,u,m[ri(s,m.length)])}continue}
    if(b.c!==u.c)walkTo(s,u,b.c);if(u.dead)continue;u.q=b.q;if(u.q){const w=u.w[0],q=D.W[w.id],p=par(w),k=K[q.k];const c=q.k==='self'?u.c:k.dir?(k.t(s,u,p).find(z=>dirTo(u.c,z)===dirFrom(u.q))??-1):aimCell(s,u);if(c>=0)for(const z of k.foot(s,u.c,c,p)){mine[z]=(mine[z]||0)+1}if(p.web&&c>=0){const v=at(s,c);if(v&&v.s===0&&!v.slip){v.wb=u.i;ev(s,{k:'web',c})}}ev(s,{k:'aim',c:u.c,i:u.i})}}
  sweep(s);spawnPlan(s);ev(s,{k:'phase',n:'you'})}
function walkTo(s,u,c){const path=way(reach(s,u),u,c),f=u.c;place(s,u,c);ev(s,{k:'walk',path,i:u.i,c:f,to:c});land(s,u)}
function envPlan(s){const e=s.env;if(!e)return;if(s.turn>=s.max+1){e.c=[];return}
  const free=[];for(let c=0;c<64;c++)if(s.ter[c]!==T.HOUSE&&!at(s,c)?.keep)free.push(c);const pick=n=>{const l=[];while(l.length<n&&free.length)l.push(free.splice(ri(s,free.length),1)[0]);return l};
  if(e.k==='bolt')e.c=pick(e.n||4);else if(e.k==='rock'){e.c=pick(e.n||4)}else if(e.k==='vent')e.c=pick(e.n||4);
  else if(e.k==='frost')e.c=pick(e.n||6);
  else if(e.k==='sink'){const l=free.filter(c=>s.ter[c]!==T.CHASM&&!(s.sp.some(q=>q.c===c)));e.c=[];if(l.length){const c=l[ri(s,l.length)];e.c=[c];for(let i=0;i<(e.n||3)-1;i++){const b=e.c[ri(s,e.c.length)],q=step(b,ri(s,4));if(q>=0&&s.ter[q]!==T.HOUSE&&!at(s,q)?.keep&&!e.c.includes(q))e.c.push(q)}}}
  else if(e.k==='tide'){e.row=(e.row??-1)+1;e.c=[];for(let i=0;i<8;i++){const c=C(i,7-e.row);if(c>=0&&!solid(s,c)&&s.ter[c]!==T.WATER)e.c.push(c)}}
  else if(e.k==='wind'){e.d=ri(s,4);e.c=[]}}
function spawnPlan(s){if(s.turn>=s.max||s.nospawn){return}let n=s.u.filter(u=>u.s===1&&!u.dead).length+s.sp.length,add=Math.min(s.rate,s.cap-n);if(n+add<2)add=Math.min(2-n+1,s.rate+1);
  if(add<=0)return;const l=[];for(let c=0;c<64;c++)if(X(c)>=4&&open(s,c)&&!at(s,c)&&!s.fire[c]&&!s.item[c]&&!s.belt[c]&&!s.sp.some(q=>q.c===c)&&!(s.env&&s.env.k!=='wind'&&s.env.c.includes(c)))l.push(c);
  for(let i=0;i<add&&l.length;i++){const c=l.splice(ri(s,l.length),1)[0];s.sp.push(Object.assign({c},draw(s)));ev(s,{k:'crackle',c})}}
/** Which foe comes next. */
function draw(s){let l=s.pool;if(s.u.some(u=>u.au)||s.sp.some(q=>D.F[q.k].au)||s.called)l=l.filter(k=>!D.F[k].au);const k=l[ri(s,l.length)];if(D.F[k].au)s.called=1;return{k,el:D.F[k].el&&rnd(s)<s.elite?1:0}}

/** What will be after the end of this turn, and all that happens on the way. */
function forecast(s){const o=clone(s),was=API.log,wl=API.light;API.log=[];API.light=1;resolve(o);const l=API.log;API.log=was;API.light=wl;
  const F={s:o,ev:l,lost:s.grid-o.grid,cells:{},dead:[],aim:[]};let who=0;for(const e of l){if(e.k==='turnof')who=e.i;else if(e.k==='dmg'||e.k==='house'){const q=F.cells[e.c]||(F.cells[e.c]={});q[e.k]=(q[e.k]||0)+e.n}else if(e.k==='die'||e.k==='wreck')F.dead.push({c:e.c,i:e.i})}return F}
/** The squares one foe would strike if it went off right now. */
function intent(s,u){const o=clone(s),was=API.log,wl=API.light;API.log=[];API.light=1;const v=byId(o,u.i);const ok=strike(o,v);const l=API.log;API.log=was;API.light=wl;return{ok,ev:l,cells:[...new Set(l.filter(e=>e.k==='hit').map(e=>e.c))]}}
/** An order tried on a copy. */
function trial(s,a){const o=clone(s),was=API.log,wl=API.light;API.log=[];API.light=1;const ok=act(o,a);const l=API.log;API.log=was;API.light=wl;return{ok,s:o,ev:l}}
const hash=s=>{let h=2166136261;const f=v=>{h^=v+7;h=Math.imul(h,16777619)};for(const k of ARR)for(const v of s[k])f(v|0);for(const u of s.u){f(u.i);f(u.c);f(u.hp);f((u.fi|0)+2*(u.ic|0)+4*(u.ac|0)+8*(u.sh|0)+16*(u.wr|0)+32*(u.act|0)+64*(u.mvd|0));f(u.wb|0);if(u.q){f(u.q.x);f(u.q.y)}f(u.n0|0);f(u.n1|0)}f(s.grid);f(s.turn);f(s.r);for(const q of s.sp)f(q.c);return h>>>0};
return Object.assign(API,{T,X,Y,C,DX,DY,step,dirTo,dist,ray,clone,blank,rnd,ri,at,byId,par,aura,armored,held,flies,make,foe,land,place,hit,push,reach,canMove,canUse,left,mute,passive,targets,act,resolve,plan,endTurn,envPlan,spawnPlan,draw,forecast,intent,trial,strike,way,aimCell,dirFrom,hash,open,solid,K,sweep})})();
if(typeof module!=='undefined')module.exports=R;
