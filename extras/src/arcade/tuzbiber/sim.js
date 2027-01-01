'use strict';
/* The kitchen itself: cooks, counters, food, fire and orders. Knows nothing of the page or the picture, so it also runs in Node (_test) and later on the host of an online room.
   Places are in squares: x to the right 0..12, z towards the viewer 0..7. What happened is told through Sim.say(name, ...). */
const KW=13,KH=8,TX=6,TLEN=4;
if(typeof require!=='undefined'&&typeof FOODS==='undefined')require('./food.js');
const MODES={calm:{every:25,wait:1.5,burn:1.9,lean:34,chop:1.3,stars:[80,200,340]},normal:{every:19,wait:1.15,burn:1.15,lean:26,chop:1.6,stars:[100,220,360]},rush:{every:11.5,wait:.8,burn:.72,lean:17,chop:2.1,stars:[140,300,460]}};
/** Where up to eight cooks start: left and right of the trolley in turn. */
/** Where the kitchen stands. [lean]: the floor tips and the trolley slides; [grip]: how fast a cook gets going and stops. */
const PLACES={ferry:{lean:1,grip:16},train:{lean:.7,grip:16},snow:{lean:0,grip:3.6},tropic:{lean:0,grip:16},volcano:{lean:.45,grip:16},farm:{lean:0,grip:16},market:{lean:0,grip:16}};
/* The farm has a yard through a door in the near wall: what grows is picked out there. [x0, z0, x1, z1] of where a cook may be: the kitchen, the door, the yard. */
const ROOM=[[.5,.5,KW-1.5,KH-1.5]],YARD=[[5.5,KH-3,7.5,KH+.5],[1.5,KH-.5,10.5,KH+1.5]];
const GROW=3.5,STOCK=4,CELL=.25,GX=Math.round((KW-2.72)/CELL)+1;
const SPOTS=[[3,3.4],[9,3.4],[3,1.8],[9,1.8],[3,5],[9,5],[2,3.4],[10,3.4]];
const ROUND=180,COOK_POT=4,COOK_PAN=7,LATE=6.5,FIRE=11;
const keyOf=f=>f.k+'.'+f.s,isFood=i=>!!i&&(!!FOODS[i.k]||!!DISHES[i.k]);
const VES={pot:'P',pan:'N',mix:'M',oven:'V'},isVes=i=>!!i&&!!VES[i.k];
/** The dish in the pot or the mixer, if what is in it makes one. */
const brew=v=>{const l=v.on.map(keyOf);return Object.keys(DISHES).find(d=>{const r=DISHES[d][v.k];return r&&r.length===l.length&&within(l,r)})};
/** Does the list [a] lie within the list [b]? */
/** Who can be in the kitchen: [name, what they are good at] and that gift itself. */
const CHEFS=[['Salt','Tuz','All-round','Her işe',{}],['Pepper','Biber','Quick feet','Hızlı ayak',{walk:1.12}],['Sugar','Şeker','Quick knife','Hızlı bıçak',{chop:1.4}],['Chili','Acı','Long dash','Sık atılma',{cool:.5}],
  ['Mint','Nane','Fire tamer','Yangın ustası',{spray:2.2}],['Honey','Bal','Fast washer','Hızlı bulaşık',{wash:1.7}],['Lemon','Limon','Patient guests','Sabırlı müşteri',{wait:1.12}],['Cocoa','Kakao','Green thumb','Bereketli el',{grow:1.6}]].map(([en,tr,pe,pt,perk])=>({n:[en,tr],p:[pe,pt],perk}));
/** What turns up on the floor now and then; whoever walks over it has it. [seconds it lasts] */
const GIFTS={boots:10,knife:12,clock:0,frost:14,coin:12};
/** The squares of '~' gathered into rectangles, for the picture. */
const pools=m=>{const done=new Set(),l=[];m.forEach((row,z)=>[...row].forEach((ch,x)=>{if(ch!=='~'||done.has(x+','+z))return;let w=1,h=1;while(row[x+w]==='~')w++;while(m[z+h]&&[...Array(w).keys()].every(i=>m[z+h][x+i]==='~'))h++;for(let i=0;i<w;i++)for(let j=0;j<h;j++)done.add(x+i+','+(z+j));l.push([x-.5,z-.5,x+w-.5,z+h-.5])}));return l};
const within=(a,b)=>{const c=b.slice();return a.every(k=>{const i=c.indexOf(k);if(i<0)return false;c.splice(i,1);return true})};
const fitsDish=l=>Object.values(DISHES).some(d=>within(l,d.need));
const dishOf=p=>{const l=p.on.map(keyOf);return Object.keys(DISHES).find(d=>DISHES[d].need.length===l.length&&within(l,DISHES[d].need))};

class Sim{
  constructor(o={}){this.mode=o.mode||'normal';this.M=MODES[this.mode];this.lesson=!!o.lesson;this.r=(o.seed??(Math.random()*1e9))|0;this.ev=o.say||(()=>{});this.time=0;this.left=ROUND;this.coins=0;this.tips=0;this.combo=0;this.bestCombo=0;this.served=0;this.missed=0;this.over=false;this.orders=[];this.nextOrder=this.lesson?1e9:0;this.made=0;this.uid=1;this.floor=[];this.air=[];this.back=[];
    this.place=PLACES[o.place]&&!this.lesson?o.place:'ferry';const K=KITCHENS[this.place];this.cat=this.place==='tropic'?{x:1.5,z:6,a:0,t:9,go:null}:null;this.lava=this.place==='volcano'?24:1e9;
    this.st=[];const put=(t,x,z,box=null)=>{const s={t,x,z,item:null,fire:0,n:0,p:0,tr:-1,box,grow:!!box&&GROWS(box)};if(s.grow)s.n=STOCK;if(t==='M')s.item={k:'mix',on:[],heat:0,id:this.uid++};if(t==='V')s.item={k:'oven',on:[],heat:0,id:this.uid++};if(t==='P')s.item={k:'pot',on:[],heat:0,id:this.uid++};if(t==='N')s.item={k:'pan',on:[],heat:0,id:this.uid++};if(t==='E')s.item={k:'ext',id:this.uid++};if(t==='R')s.n=4;this.st.push(s);return s};
    const map=this.map=MAPS[this.place];this.h=map.length;this.gz=Math.round((this.h-2.72)/CELL)+1;
    map.forEach((row,z)=>[...row].forEach((ch,x)=>{if(ch===' '||ch==='.'||ch==='t'||ch==='~')return;const box=/^[0-9ab]$/.test(ch)?K.pantry[parseInt(ch,12)]:null;put(box?'B':/^[0-9ab]$/.test(ch)?'#':ch,x,z,box)}));
    // a corner counter nobody can reach is only furniture
    for(const s of this.st)if(s.t==='#'&&![[1,0],[-1,0],[0,1],[0,-1]].some(([u,v])=>this.floorAt(s.x+u,s.z+v)&&!(this.map.some(r=>r.includes('t'))&&s.x+u===TX)))s.t='_';
    this.isles=pools(map);const P=PLACES[this.place];this.grip=P.grip;this.car={at:0,to:0,ph:'rest',t:0,n:this.lesson||!P.lean?1e9:this.M.lean*.9*P.lean,v:0,lean:0};this.trolley=map.some(r=>r.includes('t'));
    if(this.trolley){const z0=map.findIndex(r=>r.includes('t'));for(let i=0;i<TLEN;i++){const s=put('#',TX,z0+i);s.tr=z0+i-1}}
    const n=Math.max(2,Math.min(8,o.cooks|0||2));/* a bigger crew gets more guests, and has to feed more of them for a star */this.crowd=1+(n-2)*.17;this.goals=this.M.stars.map(v=>Math.round(v*(1+(n-2)*.13)/10)*10);
    this.gift=null;this.giftT=16;this.fx={boots:0,knife:0,frost:0,coin:0};
    const taken=new Set(),spot=([x,z])=>{let best,bd=1e9;for(let b=1;b<this.h-1;b++)for(let a=1;a<KW-1;a++){if(!this.floorAt(a,b)||this.trolley&&a===TX||taken.has(a+','+b))continue;const d=(a-x)**2+(b-z)**2;if(d<bd){bd=d;best=[a,b]}}taken.add(best+'');return best};
    this.cooks=SPOTS.slice(0,n).map(spot).map(([x,z],i)=>({i,chef:((o.chef|0)+i)%CHEFS.length,x,z,a:0,fx:0,fz:1,mx:0,mz:0,hold:null,dash:0,cool:0,work:null,st:null,spray:false,step:0,go:null,vx:0,vz:0,hop:0,chop:0,stun:0}));const perks=this.cooks.map(c=>CHEFS[c.chef].perk),best=k=>Math.max(1,...perks.map(p=>p[k]||1));this.patience=this.lesson?1:best('wait');this.green=best('grow')}
  perk(c,k,d=1){return CHEFS[c.chef].perk[k]||d}
  rnd(){this.r=(this.r+0x6D2B79F5)|0;let x=Math.imul(this.r^this.r>>>15,1|this.r);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296}
  say(n,...a){this.ev(n,...a)}
  food(k,s='raw'){return{k,s,p:0,id:this.uid++}}
  z(s){return s.tr<0?s.z:1+s.tr+this.car.at}
  /** Is the square a cook's to stand in? */
  floorAt(x,z){const c=this.map[z]?.[x];return c==='.'||c==='t'}
  /** The nearest place on the floor, [r] away from its edges. */
  inside(x,z,r){let best=[x,z],bd=1e9;const cx=Math.round(x),cz=Math.round(z);for(let b=cz-2;b<=cz+2;b++)for(let a=cx-2;a<=cx+2;a++){if(!this.floorAt(a,b))continue;const l=this.floorAt(a-1,b)?.5:.5-r,rr=this.floorAt(a+1,b)?.5:.5-r,t=this.floorAt(a,b-1)?.5:.5-r,o=this.floorAt(a,b+1)?.5:.5-r,u=Math.max(a-l,Math.min(a+rr,x)),v=Math.max(b-t,Math.min(b+o,z)),q=(u-x)**2+(v-z)**2;if(q<bd){bd=q;best=[u,v]}}
    if(bd===1e9){for(let b=1;b<this.h-1;b++)for(let a=1;a<KW-1;a++)if(this.floorAt(a,b)){const q=(a-x)**2+(b-z)**2;if(q<bd){bd=q;best=[a,b]}}}return best}
  /** Keeps a round thing of radius [r] out of every square that is not floor. */
  push(x,z,r){const cx=Math.round(x),cz=Math.round(z);for(let n=0;n<2;n++)for(let b=cz-1;b<=cz+1;b++)for(let a=cx-1;a<=cx+1;a++){if(this.floorAt(a,b))continue;const qx=Math.max(a-.5,Math.min(a+.5,x)),qz=Math.max(b-.5,Math.min(b+.5,z)),ux=x-qx,uz=z-qz,q=Math.hypot(ux,uz);if(q>=r)continue;if(q>1e-5){x=qx+ux/q*r;z=qz+uz/q*r}else[x,z]=this.inside(x,z,r)}return[x,z]}
  /** Where to stand to use a station, coming from (x, z). */
  front(s,x,z){if(s.tr>=0)return[x<TX?TX-.95:TX+.95,this.z(s)];let best=[s.x,s.z],bd=1e9;for(const[u,v]of[[0,1],[0,-1],[1,0],[-1,0]]){const a=s.x+u,b=s.z+v;if(!this.floorAt(a,b)||this.trolley&&a===TX)continue;const q=Math.hypot(a-x,b-z);if(q<bd){bd=q;best=[s.x+u*.86,s.z+v*.86]}}return best}
  find(t){return this.st.find(s=>s.t===t)}

  // ------------------------------------------------ what a cook faces
  aim(c){let b=null,bd=.86;const fx=c.x+c.fx*.78,fz=c.z+c.fz*.78;for(const s of this.st){const z=this.z(s);if(Math.max(Math.abs(s.x-c.x),Math.abs(z-c.z))>1.32)continue;const d=Math.hypot(s.x-fx,z-fz);if(d<bd){bd=d;b=s}}c.st=b;
    let f=null,fd=.8;for(const o of this.floor){const d=Math.hypot(o.x-c.x-c.fx*.35,o.z-c.z-c.fz*.35);if(d<fd){fd=d;f=o}}c.pick=f}

  // ------------------------------------------------ take and put
  use(c){const s=c.st,h=c.hold;if(this.over)return;c.work=null;if(s&&s.fire>0){this.say('no',c);return}
    if(!h){if(c.pick&&(!s||!this.holds(s))){c.hold=c.pick.item;this.floor.splice(this.floor.indexOf(c.pick),1);c.pick=null;this.say('take',c);return}
      if(!s)return;let i=null;if(s.item){i=s.item;s.item=null}else if(s.box){if(s.grow){if(s.n<1){this.say('no',c);return}s.n--}i=this.food(s.box)}else if(s.t==='R'&&s.n){s.n--;i={k:'plate',on:[],id:this.uid++}}else if(s.t==='D'&&s.n){i={k:'dirty',n:s.n,id:this.uid++};s.n=0}
      if(!i){this.say('no',c);return}c.hold=i;this.say('take',c,s);return}
    if(!s){this.lay(h,c.x+c.fx*.62,c.z+c.fz*.62);c.hold=null;this.say('put',c);return}
    if(s.t==='X'){if(isFood(h)){c.hold=null;this.say('bin',s);return}if(h.on&&(h.on.length||h.burnt)){h.on=[];h.heat=0;h.burnt=false;this.say('bin',s);return}this.say('no',c);return}
    if(s.t==='H'){if(h.k!=='plate'){this.say('no',c);return}this.serve(c,h);return}
    if(s.t==='S'){if(h.k==='dirty'){s.n+=h.n;c.hold=null;this.say('splash',s)}else this.say('no',c);return}
    if(s.t==='R'){if(h.k==='plate'&&!h.on.length){s.n++;c.hold=null;this.say('put',c,s)}else this.say('no',c);return}
    if(s.t==='D'){this.say('no',c);return}
    if(s.item){if(this.join(c,s))this.say('put',c,s);else this.say('no',c);return}
    if(h.k==='plate'&&s.box&&(!s.grow||s.n>0)&&this.adds(h,this.food(s.box))){if(s.grow)s.n--;h.on.push(this.food(s.box));this.say('put',c,s);return}
    if((s.t==='P'||s.t==='N'||s.t==='M'||s.t==='V')&&!(isVes(h)&&(s.t===VES[h.k]||(s.t==='P'||s.t==='N')&&(h.k==='pot'||h.k==='pan')))){this.say('no',c);return}
    s.item=h;c.hold=null;this.say('put',c,s)}
  holds(s){return!!(s.item||s.box||(s.n&&(s.t==='R'||s.t==='D')))}
  adds(plate,f){return isFood(f)&&fitsDish([...plate.on.map(keyOf),keyOf(f)])}
  /** May the food go into this pot, pan or mixer? */
  takes(v,f){if(v.burnt||!isFood(f)||!FOODS[f.k])return false;if(v.k==='pan')return!v.on.length&&!!FOODS[f.k].fry&&f.s===(FOODS[f.k].cut?'cut':'raw');if(v.k!=='pot'&&v.k!=='mix'&&v.k!=='oven')return false;const l=[...v.on.map(keyOf),keyOf(f)],here=KITCHENS[this.place].menu;return here.some(d=>DISHES[d][v.k]&&within(l,DISHES[d][v.k]))}
  need(v){return v.k==='pan'?COOK_PAN:Math.max(1,v.on.length)*(v.k==='mix'?1.1:COOK_POT)}
  /** Is there a whole dish in it? */
  full(v){return v.k==='pan'?v.on.length===1:!!brew(v)}
  ready(v){return!!v&&!v.burnt&&!!v.on&&this.full(v)&&v.heat>=this.need(v)}
  makes(v){return v.k==='pan'?v.on[0].k+'.fried':brew(v)+'.done'}
  pour(v,plate){if(!this.ready(v))return false;const[k,s]=this.makes(v).split('.'),f=this.food(k,s);if(!this.adds(plate,f))return false;plate.on.push(f);v.on=[];v.heat=0;this.say('pour',plate);return true}
  join(c,s){const h=c.hold,o=s.item;
    if(o.k==='plate'){if(isFood(h)){if(!this.adds(o,h))return false;o.on.push(h);c.hold=null;return true}if(isVes(h))return this.pour(h,o);if(h.k==='plate'&&fitsDish([...o.on,...h.on].map(keyOf))){h.on.push(...o.on);o.on=[];return true}return false}
    if(h.k==='plate'){if(isFood(o)){if(!this.adds(h,o))return false;h.on.push(o);s.item=null;return true}if(isVes(o))return this.pour(o,h);return false}
    if(isVes(o)&&this.takes(o,h)){this.drop(o,h);c.hold=null;return true}
    return false}
  /** Cold food in a warm pot: what was cooked stays cooked. */
  drop(v,f){v.heat=Math.min(v.heat,this.need(v)*(v.on.length?1:0));v.on.push(f);this.say('sizzle',v)}
  lay(item,x,z){[x,z]=this.push(x,z,.3);if(this.trolley&&Math.abs(x-TX)<.8&&z>.5+this.car.at&&z<.5+TLEN+this.car.at+.5)x=x<TX?TX-.85:TX+.85;this.floor.push({item,x,z})}

  // ------------------------------------------------ the busy hand: chop, wash, throw, spray
  act(c){if(this.over)return;const h=c.hold,s=c.st;if(h&&h.k==='ext'){c.spray=true;return}if(isFood(h)){this.toss(c);return}if(h){this.say('no',c);return}
    if(s&&this.job(s)){c.work=s;return}this.say('no',c)}
  stop(c){c.spray=false}
  job(s){return s.fire<=0&&(s.t==='K'&&s.item&&FOODS[s.item.k]?.cut&&s.item.s==='raw'||s.t==='S'&&s.n>0)}
  toss(c){const f=c.hold,A=Math.atan2(c.fx,c.fz);let best=null,bs=.5;const look=(x,z,o,w)=>{const dx=x-c.x,dz=z-c.z,d=Math.hypot(dx,dz);if(d<1.35||d>8)return;const a=Math.abs(Math.atan2(Math.sin(Math.atan2(dx,dz)-A),Math.cos(Math.atan2(dx,dz)-A))),q=a*w+d*.012;if(q<bs){bs=q;best={x,z,...o}}};
    for(const o of this.cooks)if(o!==c&&!o.hold)look(o.x,o.z,{cook:o},.8);
    for(const s of this.st){if(s.fire>0)continue;const z=this.z(s),v=s.item;if(isVes(v)&&this.takes(v,f)||v&&v.k==='plate'&&this.adds(v,f))look(s.x,z,{s},.9);else if(s.t==='K'&&!v&&f.s==='raw'&&FOODS[f.k]?.cut)look(s.x,z,{s},1);else if(s.t==='#'&&!v)look(s.x,z,{s},1.25)}
    if(!best){const[x,z]=this.push(c.x+c.fx*3.6,c.z+c.fz*3.6,.3);best={x,z}}
    const d=Math.hypot(best.x-c.x,best.z-c.z);this.air.push({item:f,x0:c.x+c.fx*.4,z0:c.z+c.fz*.4,x:c.x,z:c.z,y:1,to:best,t:0,T:Math.max(.22,d/10.5),by:c,d});c.hold=null;c.hop=.18;this.say('toss',c)}
  land(a){const o=a.to,f=a.item;if(o.cook&&!o.cook.hold&&Math.hypot(o.cook.x-a.x,o.cook.z-a.z)<1.3){o.cook.hold=f;this.say('catch',o.cook);return}
    const s=o.s;if(s&&s.fire<=0){const v=s.item;if(!v&&(s.t==='#'||s.t==='K')){s.item=f;this.say('put',null,s);return}if(isVes(v)&&this.takes(v,f)){this.drop(v,f);return}if(v&&v.k==='plate'&&this.adds(v,f)){v.on.push(f);this.say('put',null,s);return}}
    this.lay(f,a.x,a.z);this.say('thud',a)}

  // ------------------------------------------------ guests
  order(r){const o={r,t:DISHES[r].wait*this.M.wait*this.patience,T:DISHES[r].wait*this.M.wait*this.patience,id:this.uid++};/* every fourth comes in over the phone: a courier waits, it pays half as much again */if(!this.lesson&&this.made>2&&this.made%4===3){o.net=1;o.t=o.T=o.T*1.25}this.orders.push(o);this.made++;this.say('order',o);return o}
  serve(c,p){const d=dishOf(p);if(!d){this.say('no',c);return}const i=this.orders.findIndex(o=>o.r===d);if(i<0){this.say('nobody',d,c);return}const o=this.orders[i];if(i===0||o.t<=this.orders[0].t+.01)this.combo=Math.min(4,this.combo+1);else this.combo=1;this.bestCombo=Math.max(this.bestCombo,this.combo);
    const q=o.t/o.T,tip=Math.ceil((q>.66?8:q>.33?5:2)*this.combo),pay=Math.round((DISHES[d].pay*(o.net?1.5:1)+tip)*(this.fx.coin>0?2:1));this.orders.splice(i,1);this.coins+=pay;this.tips+=tip;this.served++;c.hold=null;this.back.push(9);this.say('served',d,pay,this.combo,c,o)}

  // ------------------------------------------------ a moment passes
  step(dt){if(this.over)return;this.time+=dt;
    if(!this.lesson){const was=this.left;this.left-=dt;if(was>30&&this.left<=30)this.say('hurry');if(this.left<10&&Math.ceil(was)!==Math.ceil(this.left)&&this.left>0)this.say('tick');if(this.left<=0){this.left=0;this.over=true;this.say('over');return}
      this.nextOrder-=dt;if(this.orders.length<5&&(this.nextOrder<=0||!this.orders.length&&this.nextOrder>1.5&&this.time>3&&(this.nextOrder=1.5)<0)){const m=KITCHENS[this.place].menu,l=this.made<2?m.slice(0,1):this.made<4?m.slice(1,4):m;let r=l[this.rnd()*l.length|0];const q=this.orders;if(q.length&&q[q.length-1].r===r)r=l[(l.indexOf(r)+1)%l.length];this.order(r);this.nextOrder=this.made===1?7/this.crowd:this.M.every*(.85+this.rnd()*.3)/this.crowd}
      for(const o of this.orders.slice()){const w=o.t;o.t-=dt;if(w>10&&o.t<=10)this.say('soon',o);if(o.t<=0){this.orders.splice(this.orders.indexOf(o),1);this.coins=Math.max(0,this.coins-10);this.combo=0;this.missed++;this.say('missed',o)}}}
    this.sway(dt);for(const c of this.cooks)this.move(c,dt);this.cookies();for(const c of this.cooks){this.aim(c);this.toil(c,dt)}
    for(const s of this.st){this.heat(s,dt);if(s.grow&&s.n<STOCK&&(s.p+=dt*this.green/GROW)>=1){s.p=0;s.n++}}this.flames(dt);this.troubles(dt);if(!this.lesson)this.treats(dt);
    for(const a of this.air){a.t+=dt;const k=Math.min(1,a.t/a.T);if(a.to.cook){a.to.x=a.to.cook.x;a.to.z=a.to.cook.z}if(a.to.s)a.to.z=this.z(a.to.s);a.x=a.x0+(a.to.x-a.x0)*k;a.z=a.z0+(a.to.z-a.z0)*k;a.y=1+Math.sin(k*Math.PI)*(.35+a.d*.09);if(k>=1)this.land(a)}this.air=this.air.filter(a=>a.t<a.T);
    for(let i=0;i<this.back.length;i++)if((this.back[i]-=dt)<=0){this.back.splice(i--,1);const d=this.find('D');d.n++;this.say('dirty',d)}}

  treats(dt){for(const k in this.fx)if(this.fx[k]>0)this.fx[k]=Math.max(0,this.fx[k]-dt);const g=this.gift;
    if(!g){if((this.giftT-=dt)>0)return;for(let n=0;n<12;n++){const x=1+this.rnd()*(KW-3),z=1+this.rnd()*(this.h-3);if(!this.open(x,z))continue;const l=Object.keys(GIFTS);this.gift={k:l[this.rnd()*l.length|0],x,z,t:12};this.say('gift',this.gift);break}return}
    const c=this.cooks.find(c=>Math.hypot(c.x-g.x,c.z-g.z)<.62);if(c){if(g.k==='clock')for(const o of this.orders)o.t=Math.min(o.T,o.t+14);else this.fx[g.k]=GIFTS[g.k];this.say('got',g,c)}if(c||(g.t-=dt)<=0){this.gift=null;this.giftT=14+this.rnd()*12}}

  /** The volcano spits a coal on a counter; on the shore a cat makes off with whatever lies on the floor. */
  troubles(dt){if((this.lava-=dt)<=0){this.lava=22+this.rnd()*16;const l=this.st.filter(s=>s.t==='#'&&s.tr<0&&s.fire<=0&&!s.item);if(l.length){const s=l[this.rnd()*l.length|0];s.fire=.5;s.ft=0;this.say('fire',s)}}
    const c=this.cat;if(!c)return;c.t-=dt;if(!c.go){if(c.t>0)return;const f=this.floor[0];c.go=f?{f,x:f.x,z:f.z}:{x:1+this.rnd()*(KW-3),z:1+this.rnd()*(this.h-3)}}
    const g=c.go,dx=g.x-c.x,dz=g.z-c.z,d=Math.hypot(dx,dz);if(d>.15){c.a=Math.atan2(dx,dz);c.x+=dx/d*2.2*dt;c.z+=dz/d*2.2*dt;return}
    if(g.f){const i=this.floor.indexOf(g.f);if(i>=0&&isFood(g.f.item)){this.floor.splice(i,1);this.say('thud',c)}}c.go=null;c.t=4+this.rnd()*5}

  /** The ferry leans: a bell first, then everything that is loose slides across, the trolley on its rails before all. */
  sway(dt){const r=this.car;r.v=0;if(r.ph==='rest'){r.n-=dt;r.lean*=Math.exp(-dt*1.2);if(r.n<=0){r.ph='warn';r.t=0;r.to=r.at>1?0:2;r.from=r.at;this.say('lean',r.to)}}
    else if(r.ph==='warn'){r.t+=dt;r.lean+=((r.to?1:-1)*.55-r.lean)*(1-Math.exp(-dt*2));if(r.t>2.2){r.ph='slide';r.t=0;this.say('slide')}}
    else{r.t+=dt;r.lean+=((r.to?1:-1)-r.lean)*(1-Math.exp(-dt*3));const k=Math.min(1,r.t/1.5),e=k*k*(3-2*k),was=r.at;r.at=r.from+(r.to-r.from)*e;r.v=(r.at-was)/dt;for(const f of this.floor)this.nudge(f,(r.to?1:-1)*1.5*dt);for(const c of this.cooks)c.z+=(r.to?1:-1)*.55*dt;if(k>=1){r.ph='rest';r.n=this.M.lean*PLACES[this.place].lean*(.85+this.rnd()*.3);this.say('bump')}}}
  nudge(f,d){[f.x,f.z]=this.push(f.x,f.z+d,.3)}

  move(c,dt){let mx=c.mx,mz=c.mz;if(c.go)[mx,mz]=this.steer(c,dt);const l=Math.hypot(mx,mz);if(l>1){mx/=l;mz/=l}c.cool-=dt;c.hop=Math.max(0,c.hop-dt);const free=l>.12;
    if(free&&!c.lock){const a=Math.atan2(mx,mz);let d=Math.atan2(Math.sin(a-c.a),Math.cos(a-c.a));c.a+=d*(1-Math.exp(-dt*18));c.fx=Math.sin(c.a);c.fz=Math.cos(c.a);if(c.work&&l>.3){c.work=null}}
    let sp=(c.spray?1.6:4.5)*this.perk(c,'walk')*(this.fx.boots>0?1.4:1);if(c.dash>0){c.dash-=dt;const k=12.5;c.vx=c.fx*k;c.vz=c.fz*k}else{const k=1-Math.exp(-dt*this.grip);c.vx+=(mx*sp-c.vx)*k;c.vz+=(mz*sp-c.vz)*k}
    c.x+=c.vx*dt;c.z+=c.vz*dt;c.step+=Math.hypot(c.vx,c.vz)*dt;this.walls(c)}
  dash(c){if(c.cool>0||this.over)return;c.dash=.15;c.cool=this.perk(c,'cool',1)*.5;c.work=null;this.say('dash',c)}
  walls(c){const r=.36;[c.x,c.z]=this.push(c.x,c.z,r);if(!this.trolley)return;const z0=.5+this.car.at,z1=z0+TLEN,x0=TX-.5,x1=TX+.5,px=Math.max(x0,Math.min(x1,c.x)),pz=Math.max(z0,Math.min(z1,c.z));const dx=c.x-px,dz=c.z-pz,d=Math.hypot(dx,dz);if(d>=r)return;
    if(d>1e-5){c.x=px+dx/d*r;c.z=pz+dz/d*r}else c.x=c.x<TX?x0-r:x1+r;
    // caught between the trolley and a counter: out at the side
    const[u,v]=this.push(c.x,c.z,r);if(Math.abs(v-c.z)>1e-4){c.x=c.x<TX?x0-r:x1+r}else c.x=u}
  cookies(){const l=this.cooks;for(let i=0;i<l.length;i++)for(let j=i+1;j<l.length;j++){const a=l[i],b=l[j],dx=b.x-a.x,dz=b.z-a.z,d=Math.hypot(dx,dz)||1e-3;if(d<.74){const k=(.74-d)/2/d;a.x-=dx*k;a.z-=dz*k;b.x+=dx*k;b.z+=dz*k;this.walls(a);this.walls(b)}}}
  /** Is there room for a cook here? */
  open(x,z){const m=.34,cx=Math.round(x),cz=Math.round(z);if(!this.floorAt(cx,cz))return false;for(let b=cz-1;b<=cz+1;b++)for(let a=cx-1;a<=cx+1;a++)if(!this.floorAt(a,b)&&Math.hypot(x-Math.max(a-.5,Math.min(a+.5,x)),z-Math.max(b-.5,Math.min(b+.5,z)))<m)return false;
    return!this.trolley||Math.hypot(x-Math.max(TX-.5,Math.min(TX+.5,x)),z-Math.max(.5+this.car.at,Math.min(.5+TLEN+this.car.at,z)))>=m}
  /** The way from here to there round the trolley and the islands, as points to walk to one after the other. */
  way(ax,az,bx,bz){const id=(x,z)=>Math.max(0,Math.min(this.gz-1,Math.round((z-.86)/CELL)))*GX+Math.max(0,Math.min(GX-1,Math.round((x-.86)/CELL))),at=n=>[.86+n%GX*CELL,.86+(n/GX|0)*CELL],from=id(bx,bz),goal=id(ax,az),prev=new Int16Array(GX*this.gz).fill(-1),q=[from];prev[from]=from;
    for(let h=0;h<q.length&&prev[goal]<0;h++){const n=q[h],x=n%GX,z=n/GX|0;for(const[u,v]of[[1,0],[-1,0],[0,1],[0,-1],[1,1],[1,-1],[-1,1],[-1,-1]]){const a=x+u,b=z+v,m=b*GX+a;if(a<0||b<0||a>=GX||b>=this.gz||prev[m]>=0)continue;if(m!==goal&&!this.open(...at(m)))continue;prev[m]=n;q.push(m)}}
    if(prev[goal]<0)return[[bx,bz]];const l=[];for(let n=goal;n!==from;n=prev[n])l.push(at(prev[n]));l.push([bx,bz]);return l}
  clear(ax,az,bx,bz){const n=Math.ceil(Math.hypot(bx-ax,bz-az)/.18);for(let i=1;i<n;i++)if(!this.open(ax+(bx-ax)*i/n,az+(bz-az)*i/n))return false;return true}
  /** Walks by itself to where the finger pointed and does what was meant there. */
  steer(c,dt){const g=c.go;let x=g.x,z=g.s?this.z(g.s):g.z;g.t=(g.t||0)+dt;if(g.t>8){c.go=null;return[0,0]}
    if(g.s)[x,z]=g.to??=this.front(g.s,c.x,c.z);if(g.s&&g.s.tr>=0){x=c.x<TX?TX-.95:TX+.95;z=this.z(g.s)}
    if(!g.path||(g.re-=dt)<=0){g.path=this.way(c.x,c.z,x,z);g.re=.5}
    // straight to the furthest point that can be seen
    const p=g.path;while(p.length>1&&(Math.hypot(p[0][0]-c.x,p[0][1]-c.z)<.2||this.clear(c.x,c.z,p[1][0],p[1][1])))p.shift();
    const last=p.length===1,[tx,tz]=last?[x,z]:p[0],dx=tx-c.x,dz=tz-c.z,d=Math.hypot(dx,dz)||1e-3;if(last&&d<(g.s?.2:.14)){if(g.s){const fx=g.s.x-c.x,fz=this.z(g.s)-c.z,q=Math.hypot(fx,fz)||1;c.a=Math.atan2(fx,fz);c.fx=fx/q;c.fz=fz/q;c.vx=c.vz=0;this.aim(c);const f=g.then;c.go=null;if(f)f(g.s)}else c.go=null;return[0,0]}
    const k=last?Math.min(1,d*4):1;return[dx/d*Math.max(.25,k),dz/d*Math.max(.25,k)]}

  toil(c,dt){if(c.spray){if(!c.hold||c.hold.k!=='ext'){c.spray=false;return}for(const s of this.st)if(s.fire>0){const dx=s.x-c.x,dz=this.z(s)-c.z,d=Math.hypot(dx,dz);if(d<3.1&&(dx*c.fx+dz*c.fz)/d>.72){s.fire-=dt*1.5*this.perk(c,'spray');if(s.fire<=0){s.fire=0;s.soot=8;this.say('out',s)}}}this.say('spray',c);return}
    const s=c.work;if(!s)return;if(c.st!==s||!this.job(s)||c.hold){c.work=null;return}c.chop+=dt;if(s.t==='K'){const f=s.item;f.p+=dt*this.perk(c,'chop')*(this.fx.knife>0?1.8:1)/this.M.chop*(this.M.chop>2?1.1:1)/1.15;if(Math.floor(c.chop/.19)!==Math.floor((c.chop-dt)/.19))this.say('chop',s,f);if(f.p>=1){f.p=0;f.s='cut';c.work=null;this.say('cut',s,f)}}
    else{s.p+=dt*this.perk(c,'wash')*(this.fx.knife>0?1.8:1)/1.5;if(Math.floor(c.chop/.3)!==Math.floor((c.chop-dt)/.3))this.say('scrub',s);if(s.p>=1){s.p=0;s.n--;this.find('R').n++;this.say('clean',s);if(!s.n)c.work=null}}}
  heat(s,dt){if(s.soot)s.soot=Math.max(0,s.soot-dt);const v=s.item;if(!isVes(v)||s.t!==VES[v.k]||s.fire>0)return;if(!v.on.length||v.burnt)return;const n=this.need(v),full=this.full(v),was=v.heat;if((!full||v.k==='mix')&&v.heat>=n)return;if(v.heat>=n&&this.fx.frost>0)return;v.heat+=dt*(v.heat>=n?1/this.M.burn:1);if(was<n&&v.heat>=n&&full)this.say('done',s);const o=v.heat-n;if(v.k==='mix')return;if(full&&o>LATE-3&&Math.floor(o*2)!==Math.floor((was-n)*2))this.say('beep',s);if(full&&o>FIRE){v.burnt=true;v.on=[];v.heat=0;s.fire=1;s.ft=0;this.say('fire',s)}}
  flames(dt){if(this.fx.frost>0)return;for(const s of this.st)if(s.fire>0){s.fire=Math.min(1,s.fire+dt*.06);s.ft=(s.ft||0)+dt;if(s.ft>8*this.M.burn){s.ft=0;const z=this.z(s),l=this.st.filter(o=>o.fire<=0&&!(o.soot>4)&&o.t!=='H'&&o.t!=='E'&&Math.abs(o.x-s.x)+Math.abs(this.z(o)-z)<1.2);if(l.length){const o=l[this.rnd()*l.length|0];o.fire=.6;o.ft=0;if(isFood(o.item))o.item=null;this.say('fire',o)}}}}
  stars(){return this.goals.filter(v=>this.coins>=v).length}
}

// ------------------------------------------------ two cooks that know their work: they cook behind the title page, and later they can be anybody's helper
/** Left one cuts and lays on the trolley, right one cooks, plates, serves and washes. */
class Helper{constructor(sim,i){this.s=sim;this.c=sim.cooks[i];this.i=i;this.wait=0}
  go(s,f){if(!s)return;this.c.go={s,then:f,x:s.x,t:0}}
  /** What is already about, by 'food.cut' or 'food.raw'. */
  counts(){const m={},add=k=>m[k]=(m[k]||0)+1,S=this.s,base=f=>{if(!FOODS[f.k]){const d=DISHES[f.k];(d.pot||d.mix||d.oven).forEach(add)}else add(f.k+(f.s==='raw'?'.raw':'.cut'))},each=i=>{if(!i)return;if(isFood(i))base(i);else if(i.on)i.on.forEach(base)};S.st.forEach(s=>each(s.item));S.cooks.forEach(c=>each(c.hold));S.air.forEach(a=>each(a.item));S.floor.forEach(a=>each(a.item));return m}
  /** What has to come out of the boxes for a dish. */
  raw(o){const d=DISHES[o.r];return d.pot||d.mix||d.oven||d.need.map(k=>k.replace('.fried',FOODS[k.split('.')[0]].cut?'.cut':'.raw'))}
  /** Into which vessel this food should go now, for the orders that wait. */
  vesselFor(f){const S=this.s;for(const q of S.orders.slice(0,3)){const d=DISHES[q.r],k=keyOf(f),kind=d.pot?'pot':d.mix?'mix':d.oven?'oven':null;
      if(kind){if(!d[kind].includes(k))continue;const v=S.st.find(s=>s.item&&s.item.k===kind&&s.t===VES[kind]&&s.fire<=0&&!s.item.burnt&&within([...s.item.on.map(keyOf),k],d[kind]));if(v)return v}
      else if(d.need.includes(f.k+'.fried')){const done=S.st.some(s=>s.item&&(s.item.k==='pan'&&s.item.on[0]&&s.item.on[0].k===f.k||s.item.k==='plate'&&s.item.on.some(x=>keyOf(x)===f.k+'.fried')));if(done)continue;const p=S.st.find(s=>s.item&&s.item.k==='pan'&&s.t==='N'&&s.fire<=0&&S.takes(s.item,f));if(p)return p}}return null}
  /** Where a part of a dish can be had: lying ready, or done in a vessel. */
  part(k){const S=this.s;return S.st.find(s=>s.item&&isFood(s.item)&&keyOf(s.item)===k)||S.st.find(s=>isVes(s.item)&&S.ready(s.item)&&S.makes(s.item)===k)}
  think(dt){const S=this.s,c=this.c;if(c.go||c.work||(this.wait-=dt)>0)return;this.wait=.12;const use=s=>{S.use(c)},act=s=>{S.act(c)};
    if(this.i===0){const K=S.st.filter(s=>s.t==='K'&&s.fire<=0),free=S.st.filter(s=>s.tr>=0&&!s.item&&s.fire<=0);
      if(c.hold){if(!isFood(c.hold)){const x=S.st.find(s=>s.t==='#'&&!s.item&&s.fire<=0);return this.go(x,use)}const F=FOODS[c.hold.k];if(F&&F.cut&&c.hold.s==='raw'){const k=K.find(s=>!s.item);return k?this.go(k,use):0}const t=(S.trolley?free:S.st.filter(s=>s.t==='#'&&!s.item&&s.fire<=0)).sort((a,b)=>Math.hypot(a.x-c.x,S.z(a)-c.z)-Math.hypot(b.x-c.x,S.z(b)-c.z))[0];return t?this.go(t,use):0}
      for(const k of K)if(k.item)return this.go(k,k.item.s==='raw'&&FOODS[k.item.k]&&FOODS[k.item.k].cut?act:use);
      const stray=S.st.find(s=>s.t==='#'&&s.fire<=0&&s.item&&s.item.s==='raw'&&FOODS[s.item.k]&&FOODS[s.item.k].cut);if(stray)return this.go(stray,use);
      if(S.trolley?!free.length:S.st.filter(s=>s.t==='#'&&s.item&&isFood(s.item)).length>=5)return;const have=this.counts();for(const o of S.orders.slice(0,3))for(const k of this.raw(o)){if(have[k]>0){have[k]--;continue}const b=S.st.find(s=>s.box===k.split('.')[0]);if(!b||b.grow&&b.n<1)continue;return this.go(b,use)}return}
    const fire=S.st.find(s=>s.fire>0);if(fire){if(c.hold&&c.hold.k==='ext'){const fz=S.z(fire),[a,b]=S.front(fire,c.x,c.z),[x,z]=S.push(fire.x+(a-fire.x)*1.7,fz+(b-fz)*1.7,.36);c.go={x,z,then:null,t:0};c.a=Math.atan2(fire.x-c.x,fz-c.z);c.fx=Math.sin(c.a);c.fz=Math.cos(c.a);if(Math.hypot(fire.x-c.x,fz-c.z)<2.6){c.go=null;c.spray=true}return}if(!c.hold)return this.go(S.st.find(s=>s.item&&s.item.k==='ext'),use);const x=S.st.find(s=>s.t==='#'&&!s.item&&s.fire<=0);if(x)return this.go(x,use)}c.spray=false;
    if(c.hold&&c.hold.k==='ext')return this.go(S.st.find(s=>s.t==='E'&&!s.item)||S.st.find(s=>s.t==='#'&&!s.item&&s.x>7),use);
    const o=S.orders[0],park=()=>S.st.find(s=>s.t==='#'&&!s.item&&s.fire<=0&&s.x>6&&s.tr<0)||S.st.find(s=>s.t==='#'&&!s.item&&s.fire<=0&&s.tr<0);
    // the stoves: throw out what is burnt or nobody wants, lift what is about to catch, put an empty one back
    const wanted=v=>S.orders.some(q=>{const r=DISHES[q.r];return v.k==='pan'?r.need.includes(v.on[0].k+'.fried'):!!r[v.k]&&within(v.on.map(keyOf),r[v.k])}),spoilt=v=>v.burnt||v.on.length&&!wanted(v);
    if(isVes(c.hold)){const v=c.hold;return this.go(spoilt(v)?S.find('X'):v.on.length?park():S.st.find(s=>s.t===VES[v.k]&&!s.item&&s.fire<=0)||park(),use)}
    if(!c.hold){const s=S.st.find(s=>{const v=s.item;return isVes(v)&&s.fire<=0&&(spoilt(v)||(s.t===VES[v.k]?v.k!=='mix'&&S.ready(v)&&v.heat-S.need(v)>LATE-4:!v.on.length&&S.st.some(q=>q.t===VES[v.k]&&!q.item&&q.fire<=0)))});if(s)return this.go(s,use)}
    if(c.hold&&c.hold.k==='dirty')return this.go(S.find('S'),use);
    if(isFood(c.hold))return this.go(this.vesselFor(c.hold)||park(),use);
    if(c.hold&&c.hold.k!=='plate')return this.go(park(),use);
    if(!o){if(c.hold)return;const d=S.find('D'),k=S.find('S');if(k.n)return this.go(k,act);if(d.n)return this.go(d,use);return}
    const need=DISHES[o.r].need;
    if(c.hold){const d=dishOf(c.hold);if(d&&S.orders.some(q=>q.r===d))return this.go(S.st.find(s=>s.t==='H'),use);const miss=need.slice();for(const f of c.hold.on){const i=miss.indexOf(keyOf(f));if(i<0)return this.go(park(),use);miss.splice(i,1)}
      for(const k of miss){const v=this.part(k);if(v)return this.go(v,use)}return}
    for(const s of S.st)if(s.item&&isFood(s.item)&&this.vesselFor(s.item))return this.go(s,use);
    // what the order still wants is all at hand: put it on a plate
    const half=S.st.find(s=>s.item&&s.item.k==='plate'&&s.item.on.length&&within(s.item.on.map(keyOf),need)),miss=need.slice();if(half)for(const f of half.item.on){const i=miss.indexOf(keyOf(f));if(i>=0)miss.splice(i,1)}
    const used=[],all=miss.every(k=>{const v=S.st.find(s=>!used.includes(s)&&s.item&&(isFood(s.item)&&keyOf(s.item)===k||isVes(s.item)&&S.ready(s.item)&&S.makes(s.item)===k));if(v)used.push(v);return v}),R=S.find('R');
    if(all&&half)return this.go(half,use);if(all&&R.n)return this.go(R,use);
    const k=S.find('S'),d=S.find('D');if(k.n)return this.go(k,act);if(d.n)return this.go(d,use)}}
if(typeof module!=='undefined')module.exports={PLACES,Sim,Helper,MODES,DISHES,ROUND,CHEFS,GIFTS};
