'use strict';
/* The kitchen itself: cooks, counters, food, fire and orders. Knows nothing of the page or the picture, so it also runs in Node (_test) and later on the host of an online room.
   Places are in squares: x to the right 0..12, z towards the viewer 0..7. What happened is told through Sim.say(name, ...). */
const KW=13,KH=8,TX=6,TLEN=4;
// T C O F B boxes of food, K board, P pot stove, N pan stove, S sink, R clean plates, D dirty ones come back here, H hatch, X bin, E fire extinguisher, # counter
const DECK={top:['B','#','K','K','#','#','#','N','N','P','#'],left:['T','C','O','F','X','#'],right:['#','H','H','D','#','#'],low:['#','#','#','#','#','#','#','S','R','#','E']};
const FOODS={tomato:{cut:1},cuke:{cut:1},onion:{cut:1},fish:{cut:1},bread:{cut:0}};
const BOX={T:'tomato',C:'cuke',O:'onion',F:'fish',B:'bread'};
/** A dish: what lies on the plate as food.state, what it pays, how long its guest waits. */
const DISHES={salad:{need:['tomato.cut','cuke.cut'],pay:20,wait:62},wrap:{need:['bread.raw','fish.fried','onion.cut'],pay:40,wait:88},soup:{need:['soup.done'],pot:['tomato.cut','tomato.cut','onion.cut'],pay:40,wait:95},sandwich:{need:['bread.raw','tomato.cut','cuke.cut'],pay:32,wait:80},supper:{need:['fish.fried','onion.cut'],pay:32,wait:80}};
/** What the guests of each place ask for once they have tried the house's plates; [own] is the dish only this place cooks. */
const MENU={ferry:{list:['salad','wrap','wrap','soup','soup']},train:{own:'sandwich',list:['salad','wrap','soup','sandwich','sandwich']},snow:{own:'supper',list:['soup','soup','wrap','supper','supper']}};
const MODES={calm:{every:25,wait:1.5,burn:1.9,lean:34,chop:1.3,stars:[80,200,340]},normal:{every:19,wait:1.15,burn:1.15,lean:26,chop:1.6,stars:[100,220,360]},rush:{every:11.5,wait:.8,burn:.72,lean:17,chop:2.1,stars:[140,300,460]}};
/** Where up to eight cooks start: left and right of the trolley in turn. */
/** Where the kitchen stands. [lean]: the floor tips and the trolley slides; [grip]: how fast a cook gets going and stops. */
const PLACES={ferry:{lean:1,grip:16},train:{lean:.7,grip:16},snow:{lean:0,grip:3.6}};
const SPOTS=[[3,3.4],[9,3.4],[3,1.8],[9,1.8],[3,5],[9,5],[2,3.4],[10,3.4]];
const ROUND=180,COOK_POT=4,COOK_PAN=7,LATE=6.5,FIRE=11;
const keyOf=f=>f.k+'.'+f.s,isFood=i=>!!i&&(!!FOODS[i.k]||i.k==='soup');
/** Does the list [a] lie within the list [b]? */
const within=(a,b)=>{const c=b.slice();return a.every(k=>{const i=c.indexOf(k);if(i<0)return false;c.splice(i,1);return true})};
const fitsDish=l=>Object.values(DISHES).some(d=>within(l,d.need));
const dishOf=p=>{const l=p.on.map(keyOf);return Object.keys(DISHES).find(d=>DISHES[d].need.length===l.length&&within(l,DISHES[d].need))};

class Sim{
  constructor(o={}){this.mode=o.mode||'normal';this.M=MODES[this.mode];this.lesson=!!o.lesson;this.r=(o.seed??(Math.random()*1e9))|0;this.ev=o.say||(()=>{});this.time=0;this.left=ROUND;this.coins=0;this.tips=0;this.combo=0;this.bestCombo=0;this.served=0;this.missed=0;this.over=false;this.orders=[];this.nextOrder=this.lesson?1e9:0;this.made=0;this.uid=1;this.floor=[];this.air=[];this.back=[];
    this.st=[];const put=(t,x,z,tr)=>{const s={t,x,z,item:null,fire:0,n:0,p:0,tr:tr??-1,box:BOX[t]||null};if(t==='P')s.item={k:'pot',on:[],heat:0,id:this.uid++};if(t==='N')s.item={k:'pan',on:[],heat:0,id:this.uid++};if(t==='E')s.item={k:'ext',id:this.uid++};if(t==='R')s.n=4;this.st.push(s);return s};
    DECK.top.forEach((t,i)=>put(t,i+1,0));DECK.left.forEach((t,i)=>put(t,0,i+1));DECK.right.forEach((t,i)=>put(t,KW-1,i+1));DECK.low.forEach((t,i)=>put(t,i+1,KH-1));
    this.place=PLACES[o.place]&&!this.lesson?o.place:'ferry';const P=PLACES[this.place];this.grip=P.grip;this.car={at:0,to:0,ph:'rest',t:0,n:this.lesson||!P.lean?1e9:this.M.lean*.9*P.lean,v:0,lean:0};for(let i=0;i<TLEN;i++)put('#',TX,1+i,i);
    const n=Math.max(2,Math.min(8,o.cooks|0||2));/* a bigger crew gets more guests, and has to feed more of them for a star */this.crowd=1+(n-2)*.17;this.goals=this.M.stars.map(v=>Math.round(v*(1+(n-2)*.13)/10)*10);
    this.cooks=SPOTS.slice(0,n).map(([x,z],i)=>({i,x,z,a:0,fx:0,fz:1,mx:0,mz:0,hold:null,dash:0,cool:0,work:null,st:null,spray:false,step:0,go:null,vx:0,vz:0,hop:0,chop:0,stun:0}))}
  rnd(){this.r=(this.r+0x6D2B79F5)|0;let x=Math.imul(this.r^this.r>>>15,1|this.r);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296}
  say(n,...a){this.ev(n,...a)}
  food(k,s='raw'){return{k,s,p:0,id:this.uid++}}
  z(s){return s.tr<0?s.z:1+s.tr+this.car.at}
  find(t){return this.st.find(s=>s.t===t)}

  // ------------------------------------------------ what a cook faces
  aim(c){let b=null,bd=.86;const fx=c.x+c.fx*.78,fz=c.z+c.fz*.78;for(const s of this.st){const z=this.z(s);if(Math.max(Math.abs(s.x-c.x),Math.abs(z-c.z))>1.32)continue;const d=Math.hypot(s.x-fx,z-fz);if(d<bd){bd=d;b=s}}c.st=b;
    let f=null,fd=.8;for(const o of this.floor){const d=Math.hypot(o.x-c.x-c.fx*.35,o.z-c.z-c.fz*.35);if(d<fd){fd=d;f=o}}c.pick=f}

  // ------------------------------------------------ take and put
  use(c){const s=c.st,h=c.hold;if(this.over)return;c.work=null;if(s&&s.fire>0){this.say('no',c);return}
    if(!h){if(c.pick&&(!s||!this.holds(s))){c.hold=c.pick.item;this.floor.splice(this.floor.indexOf(c.pick),1);c.pick=null;this.say('take',c);return}
      if(!s)return;let i=null;if(s.item){i=s.item;s.item=null}else if(s.box)i=this.food(s.box);else if(s.t==='R'&&s.n){s.n--;i={k:'plate',on:[],id:this.uid++}}else if(s.t==='D'&&s.n){i={k:'dirty',n:s.n,id:this.uid++};s.n=0}
      if(!i){this.say('no',c);return}c.hold=i;this.say('take',c,s);return}
    if(!s){this.lay(h,c.x+c.fx*.62,c.z+c.fz*.62);c.hold=null;this.say('put',c);return}
    if(s.t==='X'){if(isFood(h)){c.hold=null;this.say('bin',s);return}if(h.on&&(h.on.length||h.burnt)){h.on=[];h.heat=0;h.burnt=false;this.say('bin',s);return}this.say('no',c);return}
    if(s.t==='H'){if(h.k!=='plate'){this.say('no',c);return}this.serve(c,h);return}
    if(s.t==='S'){if(h.k==='dirty'){s.n+=h.n;c.hold=null;this.say('splash',s)}else this.say('no',c);return}
    if(s.t==='R'){if(h.k==='plate'&&!h.on.length){s.n++;c.hold=null;this.say('put',c,s)}else this.say('no',c);return}
    if(s.t==='D'){this.say('no',c);return}
    if(s.item){if(this.join(c,s))this.say('put',c,s);else this.say('no',c);return}
    if(h.k==='plate'&&s.box&&this.adds(h,this.food(s.box))){h.on.push(this.food(s.box));this.say('put',c,s);return}
    if((s.t==='P'||s.t==='N')&&!h.heat&&h.heat!==0){this.say('no',c);return}
    s.item=h;c.hold=null;this.say('put',c,s)}
  holds(s){return!!(s.item||s.box||(s.n&&(s.t==='R'||s.t==='D')))}
  adds(plate,f){return isFood(f)&&fitsDish([...plate.on.map(keyOf),keyOf(f)])}
  /** May the food go into this pot or pan? */
  takes(v,f){if(v.burnt||!isFood(f))return false;if(v.k==='pan')return!v.on.length&&f.k==='fish'&&f.s==='cut';if(v.k!=='pot')return false;return within([...v.on.map(keyOf),keyOf(f)],DISHES.soup.pot)}
  need(v){return v.k==='pan'?COOK_PAN:Math.max(1,v.on.length)*COOK_POT}
  ready(v){return!!v&&!v.burnt&&(v.k==='pan'?v.on.length===1:v.k==='pot'&&v.on.length===3)&&v.heat>=this.need(v)}
  pour(v,plate){if(!this.ready(v))return false;const f=v.k==='pot'?this.food('soup','done'):this.food('fish','fried');if(!this.adds(plate,f))return false;plate.on.push(f);v.on=[];v.heat=0;this.say('pour',plate);return true}
  join(c,s){const h=c.hold,o=s.item;
    if(o.k==='plate'){if(isFood(h)){if(!this.adds(o,h))return false;o.on.push(h);c.hold=null;return true}if(h.k==='pot'||h.k==='pan')return this.pour(h,o);if(h.k==='plate'&&fitsDish([...o.on,...h.on].map(keyOf))){h.on.push(...o.on);o.on=[];return true}return false}
    if(h.k==='plate'){if(isFood(o)){if(!this.adds(h,o))return false;h.on.push(o);s.item=null;return true}if(o.k==='pot'||o.k==='pan')return this.pour(o,h);return false}
    if((o.k==='pot'||o.k==='pan')&&this.takes(o,h)){this.drop(o,h);c.hold=null;return true}
    return false}
  /** Cold food in a warm pot: what was cooked stays cooked. */
  drop(v,f){v.heat=Math.min(v.heat,this.need(v)*(v.on.length?1:0));v.on.push(f);this.say('sizzle',v)}
  lay(item,x,z){x=Math.max(.95,Math.min(KW-1.95,x));z=Math.max(.95,Math.min(KH-1.95,z));if(Math.abs(x-TX)<.8&&z>.5+this.car.at&&z<.5+TLEN+this.car.at+.5)x=x<TX?TX-.85:TX+.85;this.floor.push({item,x,z})}

  // ------------------------------------------------ the busy hand: chop, wash, throw, spray
  act(c){if(this.over)return;const h=c.hold,s=c.st;if(h&&h.k==='ext'){c.spray=true;return}if(isFood(h)){this.toss(c);return}if(h){this.say('no',c);return}
    if(s&&this.job(s)){c.work=s;return}this.say('no',c)}
  stop(c){c.spray=false}
  job(s){return s.fire<=0&&(s.t==='K'&&s.item&&FOODS[s.item.k]?.cut&&s.item.s==='raw'||s.t==='S'&&s.n>0)}
  toss(c){const f=c.hold,A=Math.atan2(c.fx,c.fz);let best=null,bs=.5;const look=(x,z,o,w)=>{const dx=x-c.x,dz=z-c.z,d=Math.hypot(dx,dz);if(d<1.35||d>8)return;const a=Math.abs(Math.atan2(Math.sin(Math.atan2(dx,dz)-A),Math.cos(Math.atan2(dx,dz)-A))),q=a*w+d*.012;if(q<bs){bs=q;best={x,z,...o}}};
    for(const o of this.cooks)if(o!==c&&!o.hold)look(o.x,o.z,{cook:o},.8);
    for(const s of this.st){if(s.fire>0)continue;const z=this.z(s),v=s.item;if(v&&(v.k==='pot'||v.k==='pan')&&this.takes(v,f)||v&&v.k==='plate'&&this.adds(v,f))look(s.x,z,{s},.9);else if(s.t==='K'&&!v&&f.s==='raw'&&FOODS[f.k]?.cut)look(s.x,z,{s},1);else if(s.t==='#'&&!v)look(s.x,z,{s},1.25)}
    if(!best)best={x:Math.max(1,Math.min(KW-2,c.x+c.fx*3.6)),z:Math.max(1,Math.min(KH-2,c.z+c.fz*3.6))};
    const d=Math.hypot(best.x-c.x,best.z-c.z);this.air.push({item:f,x0:c.x+c.fx*.4,z0:c.z+c.fz*.4,x:c.x,z:c.z,y:1,to:best,t:0,T:Math.max(.22,d/10.5),by:c,d});c.hold=null;c.hop=.18;this.say('toss',c)}
  land(a){const o=a.to,f=a.item;if(o.cook&&!o.cook.hold&&Math.hypot(o.cook.x-a.x,o.cook.z-a.z)<1.3){o.cook.hold=f;this.say('catch',o.cook);return}
    const s=o.s;if(s&&s.fire<=0){const v=s.item;if(!v&&(s.t==='#'||s.t==='K')){s.item=f;this.say('put',null,s);return}if(v&&(v.k==='pot'||v.k==='pan')&&this.takes(v,f)){this.drop(v,f);return}if(v&&v.k==='plate'&&this.adds(v,f)){v.on.push(f);this.say('put',null,s);return}}
    this.lay(f,a.x,a.z);this.say('thud',a)}

  // ------------------------------------------------ guests
  order(r){const o={r,t:DISHES[r].wait*this.M.wait,T:DISHES[r].wait*this.M.wait,id:this.uid++};this.orders.push(o);this.made++;this.say('order',o);return o}
  serve(c,p){const d=dishOf(p);if(!d){this.say('no',c);return}const i=this.orders.findIndex(o=>o.r===d);if(i<0){this.say('nobody',d,c);return}const o=this.orders[i];if(i===0||o.t<=this.orders[0].t+.01)this.combo=Math.min(4,this.combo+1);else this.combo=1;this.bestCombo=Math.max(this.bestCombo,this.combo);
    const q=o.t/o.T,tip=Math.ceil((q>.66?8:q>.33?5:2)*this.combo),pay=DISHES[d].pay+tip;this.orders.splice(i,1);this.coins+=pay;this.tips+=tip;this.served++;c.hold=null;this.back.push(9);this.say('served',d,pay,this.combo,c,o)}

  // ------------------------------------------------ a moment passes
  step(dt){if(this.over)return;this.time+=dt;
    if(!this.lesson){const was=this.left;this.left-=dt;if(was>30&&this.left<=30)this.say('hurry');if(this.left<10&&Math.ceil(was)!==Math.ceil(this.left)&&this.left>0)this.say('tick');if(this.left<=0){this.left=0;this.over=true;this.say('over');return}
      this.nextOrder-=dt;if(this.orders.length<5&&(this.nextOrder<=0||!this.orders.length&&this.nextOrder>1.5&&this.time>3&&(this.nextOrder=1.5)<0)){const own=MENU[this.place].own,l=this.made<2?['salad']:this.made===2?[own||'wrap']:this.made===3?['soup']:MENU[this.place].list;let r=l[this.rnd()*l.length|0];const q=this.orders;if(q.length>1&&q[q.length-1].r===r&&q[q.length-2].r===r)r=r==='salad'?'soup':'salad';this.order(r);this.nextOrder=this.made===1?7/this.crowd:this.M.every*(.85+this.rnd()*.3)/this.crowd}
      for(const o of this.orders.slice()){const w=o.t;o.t-=dt;if(w>10&&o.t<=10)this.say('soon',o);if(o.t<=0){this.orders.splice(this.orders.indexOf(o),1);this.coins=Math.max(0,this.coins-10);this.combo=0;this.missed++;this.say('missed',o)}}}
    this.sway(dt);for(const c of this.cooks)this.move(c,dt);this.cookies();for(const c of this.cooks){this.aim(c);this.toil(c,dt)}
    for(const s of this.st)this.heat(s,dt);this.flames(dt);
    for(const a of this.air){a.t+=dt;const k=Math.min(1,a.t/a.T);if(a.to.cook){a.to.x=a.to.cook.x;a.to.z=a.to.cook.z}if(a.to.s)a.to.z=this.z(a.to.s);a.x=a.x0+(a.to.x-a.x0)*k;a.z=a.z0+(a.to.z-a.z0)*k;a.y=1+Math.sin(k*Math.PI)*(.35+a.d*.09);if(k>=1)this.land(a)}this.air=this.air.filter(a=>a.t<a.T);
    for(let i=0;i<this.back.length;i++)if((this.back[i]-=dt)<=0){this.back.splice(i--,1);const d=this.find('D');d.n++;this.say('dirty',d)}}

  /** The ferry leans: a bell first, then everything that is loose slides across, the trolley on its rails before all. */
  sway(dt){const r=this.car;r.v=0;if(r.ph==='rest'){r.n-=dt;r.lean*=Math.exp(-dt*1.2);if(r.n<=0){r.ph='warn';r.t=0;r.to=r.at>1?0:2;r.from=r.at;this.say('lean',r.to)}}
    else if(r.ph==='warn'){r.t+=dt;r.lean+=((r.to?1:-1)*.55-r.lean)*(1-Math.exp(-dt*2));if(r.t>2.2){r.ph='slide';r.t=0;this.say('slide')}}
    else{r.t+=dt;r.lean+=((r.to?1:-1)-r.lean)*(1-Math.exp(-dt*3));const k=Math.min(1,r.t/1.5),e=k*k*(3-2*k),was=r.at;r.at=r.from+(r.to-r.from)*e;r.v=(r.at-was)/dt;for(const f of this.floor)this.nudge(f,(r.to?1:-1)*1.5*dt);for(const c of this.cooks)c.z+=(r.to?1:-1)*.55*dt;if(k>=1){r.ph='rest';r.n=this.M.lean*PLACES[this.place].lean*(.85+this.rnd()*.3);this.say('bump')}}}
  nudge(f,d){f.z=Math.max(.95,Math.min(KH-1.95,f.z+d))}

  move(c,dt){let mx=c.mx,mz=c.mz;if(c.go)[mx,mz]=this.steer(c,dt);const l=Math.hypot(mx,mz);if(l>1){mx/=l;mz/=l}c.cool-=dt;c.hop=Math.max(0,c.hop-dt);const free=l>.12;
    if(free){const a=Math.atan2(mx,mz);let d=Math.atan2(Math.sin(a-c.a),Math.cos(a-c.a));c.a+=d*(1-Math.exp(-dt*18));c.fx=Math.sin(c.a);c.fz=Math.cos(c.a);if(c.work&&l>.3){c.work=null}}
    let sp=c.spray?1.6:4.5;if(c.dash>0){c.dash-=dt;const k=12.5;c.vx=c.fx*k;c.vz=c.fz*k}else{const k=1-Math.exp(-dt*this.grip);c.vx+=(mx*sp-c.vx)*k;c.vz+=(mz*sp-c.vz)*k}
    c.x+=c.vx*dt;c.z+=c.vz*dt;c.step+=Math.hypot(c.vx,c.vz)*dt;this.walls(c)}
  dash(c){if(c.cool>0||this.over)return;c.dash=.15;c.cool=.5;c.work=null;this.say('dash',c)}
  walls(c){const r=.36;c.x=Math.max(.5+r,Math.min(KW-1.5-r,c.x));c.z=Math.max(.5+r,Math.min(KH-1.5-r,c.z));const z0=.5+this.car.at,z1=z0+TLEN,x0=TX-.5,x1=TX+.5,px=Math.max(x0,Math.min(x1,c.x)),pz=Math.max(z0,Math.min(z1,c.z));const dx=c.x-px,dz=c.z-pz,d=Math.hypot(dx,dz);
    if(d<r){if(d>1e-5){c.x=px+dx/d*r;c.z=pz+dz/d*r}else{const o=[c.x-x0+r,x1-c.x+r,c.z-z0+r,z1-c.z+r],m=Math.min(...o);if(m===o[0])c.x=x0-r;else if(m===o[1])c.x=x1+r;else if(m===o[2]&&z0>1.1)c.z=z0-r;else if(z1<KH-1.1)c.z=z1+r;else c.x=c.x<TX?x0-r:x1+r}
      // caught between the trolley and a counter: out at the side
      const q=Math.max(.5+r,Math.min(KH-1.5-r,c.z));if(Math.abs(q-c.z)>1e-4){c.z=q;c.x=c.x<TX?x0-r:x1+r}}}
  cookies(){const l=this.cooks;for(let i=0;i<l.length;i++)for(let j=i+1;j<l.length;j++){const a=l[i],b=l[j],dx=b.x-a.x,dz=b.z-a.z,d=Math.hypot(dx,dz)||1e-3;if(d<.74){const k=(.74-d)/2/d;a.x-=dx*k;a.z-=dz*k;b.x+=dx*k;b.z+=dz*k;this.walls(a);this.walls(b)}}}
  /** Walks by itself to where the finger pointed, round the trolley if it must, and does what was meant there. */
  steer(c,dt){const g=c.go;let x=g.x,z=g.s?this.z(g.s):g.z;g.t=(g.t||0)+dt;if(g.t>6){c.go=null;return[0,0]}
    if(g.s){const s=g.s;if(s.tr>=0)x=c.x<TX?TX-.95:TX+.95;else{x=Math.max(1,Math.min(KW-2,s.x));z=Math.max(1,Math.min(KH-2,z))}}
    const gap=this.car.to>1&&this.car.ph!=='rest'||this.car.at>1?1.45:KH-2.45,side=c.x<TX,want=x<TX;let tx=x,tz=z;if(side!==want||Math.abs(c.x-TX)<.86&&Math.abs(x-TX)>.9){tz=gap;tx=Math.abs(c.z-gap)<.3?x:side?TX-.95:TX+.95;if(Math.abs(c.z-gap)>=.3&&Math.abs(c.x-TX)<.8&&Math.abs(c.z-gap)<.6)tx=c.x}
    const dx=tx-c.x,dz=tz-c.z,d=Math.hypot(dx,dz);if(tx===x&&tz===z&&d<(g.s?.2:.14)){if(g.s){const fx=g.s.x-c.x,fz=this.z(g.s)-c.z,q=Math.hypot(fx,fz)||1;c.a=Math.atan2(fx,fz);c.fx=fx/q;c.fz=fz/q;c.vx=c.vz=0;this.aim(c);const f=g.then;c.go=null;if(f)f(g.s)}else c.go=null;return[0,0]}
    const k=Math.min(1,d*4);return[dx/d*Math.max(.25,k),dz/d*Math.max(.25,k)]}

  toil(c,dt){if(c.spray){if(!c.hold||c.hold.k!=='ext'){c.spray=false;return}for(const s of this.st)if(s.fire>0){const dx=s.x-c.x,dz=this.z(s)-c.z,d=Math.hypot(dx,dz);if(d<3.1&&(dx*c.fx+dz*c.fz)/d>.72){s.fire-=dt*1.5;if(s.fire<=0){s.fire=0;s.soot=8;this.say('out',s)}}}this.say('spray',c);return}
    const s=c.work;if(!s)return;if(c.st!==s||!this.job(s)||c.hold){c.work=null;return}c.chop+=dt;if(s.t==='K'){const f=s.item;f.p+=dt/this.M.chop*(this.M.chop>2?1.1:1)/1.15;if(Math.floor(c.chop/.19)!==Math.floor((c.chop-dt)/.19))this.say('chop',s,f);if(f.p>=1){f.p=0;f.s='cut';c.work=null;this.say('cut',s,f)}}
    else{s.p+=dt/1.5;if(Math.floor(c.chop/.3)!==Math.floor((c.chop-dt)/.3))this.say('scrub',s);if(s.p>=1){s.p=0;s.n--;this.find('R').n++;this.say('clean',s);if(!s.n)c.work=null}}}
  heat(s,dt){if(s.soot)s.soot=Math.max(0,s.soot-dt);if(s.t!=='P'&&s.t!=='N'||!s.item||s.fire>0)return;const v=s.item;if(!v.on||!v.on.length||v.burnt)return;const n=this.need(v),full=v.k==='pan'||v.on.length===3,was=v.heat;if(!full&&v.heat>=n)return;v.heat+=dt*(v.heat>=n?1/this.M.burn:1);if(was<n&&v.heat>=n&&full)this.say('done',s);const o=v.heat-n;if(full&&o>LATE-3&&Math.floor(o*2)!==Math.floor((was-n)*2))this.say('beep',s);if(full&&o>FIRE){v.burnt=true;v.on=[];v.heat=0;s.fire=1;s.ft=0;this.say('fire',s)}}
  flames(dt){for(const s of this.st)if(s.fire>0){s.fire=Math.min(1,s.fire+dt*.06);s.ft=(s.ft||0)+dt;if(s.ft>8*this.M.burn){s.ft=0;const z=this.z(s),l=this.st.filter(o=>o.fire<=0&&!(o.soot>4)&&o.t!=='H'&&o.t!=='E'&&Math.abs(o.x-s.x)+Math.abs(this.z(o)-z)<1.2);if(l.length){const o=l[this.rnd()*l.length|0];o.fire=.6;o.ft=0;if(isFood(o.item))o.item=null;this.say('fire',o)}}}}
  stars(){return this.goals.filter(v=>this.coins>=v).length}
}

// ------------------------------------------------ two cooks that know their work: they cook behind the title page, and later they can be anybody's helper
/** Left one cuts and lays on the trolley, right one cooks, plates, serves and washes. */
class Helper{constructor(sim,i){this.s=sim;this.c=sim.cooks[i];this.i=i;this.wait=0}
  go(s,f){if(!s)return;this.c.go={s,then:f,x:s.x,t:0}}
  counts(){const m={},add=k=>m[k]=(m[k]||0)+1,S=this.s,each=i=>{if(!i)return;if(isFood(i))add(i.k+(FOODS[i.k]&&FOODS[i.k].cut?'.cut':'.raw'));else if(i.on){if(i.k==='plate'||i.k==='pan')i.on.forEach(f=>f.k==='soup'?DISHES.soup.pot.forEach(add):add(f.k+(f.k==='bread'?'.raw':'.cut')));else i.on.forEach(f=>add(keyOf(f)))}};S.st.forEach(s=>each(s.item));S.cooks.forEach(c=>each(c.hold));S.air.forEach(a=>each(a.item));S.floor.forEach(a=>each(a.item));return m}
  raw(o){return o.r==='soup'?DISHES.soup.pot:DISHES[o.r].need.map(k=>k.replace('fried','cut'))}
  think(dt){const S=this.s,c=this.c;if(c.go||c.work||(this.wait-=dt)>0)return;this.wait=.12;const use=s=>{S.use(c)},act=s=>{S.act(c)};
    if(this.i===0){const K=S.st.filter(s=>s.t==='K'),free=S.st.filter(s=>s.tr>=0&&!s.item);
      if(c.hold){if(!isFood(c.hold)){const x=S.st.find(s=>s.t==='#'&&!s.item&&s.x<5);return this.go(x,use)}if(FOODS[c.hold.k].cut&&c.hold.s==='raw'){const k=K.find(s=>!s.item);return k?this.go(k,use):0}const t=free.sort((a,b)=>Math.abs(S.z(a)-c.z)-Math.abs(S.z(b)-c.z))[0];return t?this.go(t,use):0}
      for(const k of K)if(k.item)return this.go(k,k.item.s==='raw'&&FOODS[k.item.k]?.cut?act:use);
      if(!free.length)return;const have=this.counts();for(const o of S.orders.slice(0,3))for(const k of this.raw(o)){if(have[k]>0){have[k]--;continue}const b=S.st.find(s=>s.box===k.split('.')[0]);return this.go(b,use)}return}
    const fire=S.st.find(s=>s.fire>0);if(fire){if(c.hold&&c.hold.k==='ext'){const z=Math.max(1,Math.min(KH-2,S.z(fire)+(fire.z===0?1.6:0)));c.go={x:Math.max(7,Math.min(KW-2,fire.x)),z,then:null,t:0};c.a=Math.atan2(fire.x-c.x,S.z(fire)-c.z);c.fx=Math.sin(c.a);c.fz=Math.cos(c.a);if(Math.hypot(fire.x-c.x,S.z(fire)-c.z)<2.2){c.go=null;c.spray=true}return}if(!c.hold)return this.go(S.st.find(s=>s.item&&s.item.k==='ext'),use)}c.spray=false;
    if(c.hold&&c.hold.k==='ext')return this.go(S.st.find(s=>s.t==='E'&&!s.item)||S.st.find(s=>s.t==='#'&&!s.item&&s.x>7),use);
    const o=S.orders[0],on=f=>S.st.find(s=>s.item&&f(s.item)&&(s.tr>=0||s.x>6)),park=()=>S.st.find(s=>s.t==='#'&&!s.item&&s.x>6&&s.tr<0);
    if(c.hold&&c.hold.k==='dirty')return this.go(S.find('S'),use);
    if(isFood(c.hold)){const f=c.hold,v=S.st.find(s=>s.item&&(s.item.k==='pan'||s.item.k==='pot')&&S.takes(s.item,f));return this.go(v||park(),use)}
    if(!o){if(c.hold)return;const d=S.find('D'),k=S.find('S');if(k.n)return this.go(k,act);if(d.n)return this.go(d,use);return}
    if(c.hold&&c.hold.k==='plate'){const d=dishOf(c.hold);if(d&&S.orders.some(q=>q.r===d))return this.go(S.st.find(s=>s.t==='H'),use);const miss=DISHES[o.r].need.slice();c.hold.on.forEach(f=>{const i=miss.indexOf(keyOf(f));if(i>=0)miss.splice(i,1)});if(miss.length+c.hold.on.length!==DISHES[o.r].need.length)return this.go(park(),use);
      for(const k of miss){const v=on(i=>isFood(i)&&keyOf(i)===k)||(k==='fish.fried'&&S.st.find(s=>s.item&&s.item.k==='pan'&&S.ready(s.item)))||(k==='soup.done'&&S.st.find(s=>s.item&&s.item.k==='pot'&&S.ready(s.item)));if(v)return this.go(v,use)}return}
    for(const q of S.orders.slice(0,3)){if(DISHES[q.r].need.includes('fish.fried')){const f=on(i=>keyOf(i)==='fish.cut'),p=S.st.find(s=>s.item&&s.item.k==='pan'&&!s.item.on.length&&!s.item.burnt&&s.fire<=0);if(f&&p)return this.go(f,use)}if(q.r==='soup'){const p=S.st.find(s=>s.item&&s.item.k==='pot'&&!s.item.burnt&&s.fire<=0);if(p){const f=on(i=>isFood(i)&&S.takes(p.item,i)&&!(i.k==='tomato'&&o.r==='salad'&&S.st.filter(s=>s.item&&s.item.k==='tomato'&&s.item.s==='cut').length<2)&&!(i.k==='onion'&&o.r==='wrap'&&S.st.filter(s=>s.item&&s.item.k==='onion'&&s.item.s==='cut').length<2));if(f)return this.go(f,use)}}}
    const near=o.r==='soup'?S.st.some(s=>s.item&&s.item.k==='pot'&&s.item.on.length===3&&s.item.heat>S.need(s.item)-2):DISHES[o.r].need.includes('fish.fried')?S.st.some(s=>s.item&&s.item.k==='pan'&&s.item.on.length&&s.item.heat>COOK_PAN-3):on(i=>isFood(i)&&keyOf(i)==='tomato.cut'||isFood(i)&&keyOf(i)==='cuke.cut');const R=S.find('R');
    const half=on(i=>i.k==='plate'&&i.on.length&&within(i.on.map(keyOf),DISHES[o.r].need));if(near&&half)return this.go(half,use);if(near&&R.n)return this.go(R,use);
    const k=S.find('S'),d=S.find('D');if(k.n)return this.go(k,act);if(d.n)return this.go(d,use)}}
if(typeof module!=='undefined')module.exports={PLACES,Sim,Helper,MODES,DISHES,ROUND};
