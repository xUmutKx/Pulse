/* The rules of the big potion house, without a picture: the maps, the way of an herb, the bottle on it, people, garden and machine. */
if(typeof module!=='undefined')Object.assign(globalThis,require('./data.js'));if(typeof module!=='undefined')Object.assign(globalThis,require('./lines.js'));
const Core=(()=>{const RAD=Math.PI/180,rnd=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let q=Math.imul(s^s>>>15,1|s);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296};
  const R=100,BR=2.6,FR=5.2,maps={};
  /** A map: where the effects lie, the rocks between them, the whirls and the lost pages. */
  function map(b){if(maps[b])return maps[b];const L=BASE[b].fx,r=rnd({water:11,oil:29,wine:47,vinegar:83}[b]),off={water:-20,oil:75,wine:200,vinegar:310}[b],fx=[],rocks=[],whirl=[],page=[];
    L.forEach((id,i)=>{const k=L.length,d=17+76*Math.sqrt((i+.2)/k),a=(off+i*137.5+(r()-.5)*14)*RAD;fx.push({id,x:Math.cos(a)*d,y:Math.sin(a)*d,turn:i<7?0:Math.round((r()-.5)*2*(i/k)*12)*15})});
    const free=(x,y,q)=>Math.hypot(x,y)>11+q&&Math.hypot(x,y)<R+4&&fx.every(f=>Math.hypot(f.x-x,f.y-y)>FR+2.4+q),put=(x,y,q)=>{if(free(x,y,q))rocks.push([x,y,q])};
    // a wall half round each far effect, and heaps between them
    fx.forEach((f,i)=>{if(i<3)return;const w=(35+i*4)*(.7+r()*.5),m=Math.atan2(-f.y,-f.x)+(r()-.5)*2.6;for(let a=-w;a<=w;a+=17)put(f.x+Math.cos(m+a*RAD)*(10.6+r()*1.2),f.y+Math.sin(m+a*RAD)*(10.6+r()*1.2),1.5+r()*1.1)});
    for(let i=0;i<34;i++){const d=24+Math.sqrt(r())*76,a=r()*7,x=Math.cos(a)*d,y=Math.sin(a)*d,g=r()*7,n=2+(r()*5|0);for(let j=0;j<n;j++)put(x+Math.cos(g)*j*3.1+(r()-.5)*1.5,y+Math.sin(g)*j*3.1+(r()-.5)*1.5,1.2+r()*1.7)}
    for(let i=0,n=0;n<7&&i<400;i++){const d=30+r()*62,a=r()*7,x=Math.cos(a)*d,y=Math.sin(a)*d;if(fx.every(f=>Math.hypot(f.x-x,f.y-y)>13)&&whirl.every(w=>Math.hypot(w.x-x,w.y-y)>26)){whirl.push({x,y,r:8});n++;for(let j=rocks.length;j--;)if(Math.hypot(rocks[j][0]-x,rocks[j][1]-y)<8+rocks[j][2])rocks.splice(j,1)}}
    for(let i=0;i<400&&page.length<34;i++){const d=12+Math.sqrt(r())*86,a=r()*7,x=Math.cos(a)*d,y=Math.sin(a)*d;if(fx.every(f=>Math.hypot(f.x-x,f.y-y)>7)&&page.every(p=>Math.hypot(p[0]-x,p[1]-y)>9)&&rocks.every(p=>Math.hypot(p[0]-x,p[1]-y)>p[2]+2))page.push([x,y])}
    return maps[b]={fx,rocks,whirl,page}}
  // ---------------------------------------------------------------- the way of an herb: points of its whole path, one unit apart, [x, y, 1 when it is leapt over]
  const SH={line:s=>[s,0],arc:s=>[s,Math.sin(s*Math.PI)*.34],wave:s=>[s,Math.sin(s*Math.PI*3)*.13],zig:s=>[s,(Math.abs((s*3)%2-1)-1)*.2+.1*0],hook:s=>s<.62?[s*1.25,0]:[.775+(s-.62)*.55,(s-.62)*1.05],loop:s=>{const a=clamp01((s-.3)/.4)*Math.PI*2;return[s<.3?s*1.5:s>.7?.45+(s-.7)*1.83:.45+Math.sin(a)*.17,(1-Math.cos(a))*.17]},stair:s=>{const n=3,k=s*n,i=Math.floor(k),f=k-i;return[(i+Math.min(1,f*2))/n,(i+Math.max(0,f*2-1))/n*.36]},spiral:s=>{const a=s*Math.PI*3.2,q=s*.9;return[q*Math.cos(a*.42)+.1*Math.sin(a*2),q*Math.sin(a*.42)*.75]},jump:s=>[s,0]},clamp01=v=>v<0?0:v>1?1:v;
  const ways={};
  function way(id){if(ways[id])return ways[id];const h=ING[id],f=SH[h.s],raw=[];for(let i=0;i<=240;i++)raw.push(f(i/240));const e=raw[240],a0=Math.atan2(e[1],e[0]),l=Math.hypot(e[0],e[1]),k=h.len/l,a=-h.a*RAD-a0,c=Math.cos(a)*k,s=Math.sin(a)*k,P=raw.map(p=>[p[0]*c-p[1]*s,p[0]*s+p[1]*c]);const o=[];let last=P[0],d=0;for(let i=1;i<P.length;i++){let g=Math.hypot(P[i][0]-last[0],P[i][1]-last[1]);while(g>=.5){const q=.5/g;last=[last[0]+(P[i][0]-last[0])*q,last[1]+(P[i][1]-last[1])*q];d+=.5;o.push([last[0],last[1],h.s==='jump'&&d%11>2?1:0]);g=Math.hypot(P[i][0]-last[0],P[i][1]-last[1])}}
    return ways[id]=o}
  /** How much of its way a piece draws: half as picked, all of it as dust. */
  const part=(id,g,S)=>{const w=way(id),n=w.length*(.5+.5*g)*(S&&S.skill.hand?1+S.skill.hand*.0:1);const o=w.slice(0,Math.max(2,Math.round(n)));if(S&&S.skill.hand&&g>.95){const q=1+S.skill.hand*.04;return o.map(p=>[p[0]*q,p[1]*q,p[2]])}return o};
  const pot=(b='water')=>({b,x:0,y:0,turn:0,hp:1,path:[],fx:[],used:[],log:[],on:0});
  /** Adds an herb: its way goes on from the end of what is drawn already. */
  function add(P,id,g,S){const e=P.path.length?P.path[P.path.length-1]:[P.x,P.y];for(const p of part(id,g,S))P.path.push([e[0]+p[0],e[1]+p[1],p[2]]);P.used.push(id);P.log.push(['i',id,Math.round(g*100)/100]);P.on=1}
  function log(P,k,v){const l=P.log[P.log.length-1];if(l&&l[0]===k&&l.length===2)l[1]+=v;else P.log.push([k,v])}
  const touch=(P,M)=>{for(const r of M.rocks){if(Math.hypot(r[0]-P.x,r[1]-P.y)<r[2]+BR*.62)return true}return Math.hypot(P.x,P.y)>R+2};
  function hurt(P,M,d,o={}){if(touch(P,M)){P.hp-=d*.085*(o.safe||1);P.bump=1}else{P.hp=Math.min(1,P.hp+d*.012);P.bump=0}return P.hp>0}
  /** The ladle: the bottle goes [d] along its way. False when it broke. */
  function stir(P,d){const M=map(P.b);log(P,'s',d);while(d>0&&P.path.length){const p=P.path[0],l=Math.hypot(p[0]-P.x,p[1]-P.y);if(l<=d){P.x=p[0];P.y=p[1];P.path.shift();d-=l;if(!p[2]&&!hurt(P,M,Math.max(l,.01)))return false}else{P.x+=(p[0]-P.x)*d/l;P.y+=(p[1]-P.y)*d/l;if(!p[2]&&!hurt(P,M,d))return false;d=0}}return true}
  const slide=(P,dx,dy)=>{P.x+=dx;P.y+=dy;for(const p of P.path){p[0]+=dx;p[1]+=dy}};
  /** Water of the same kind: the bottle goes back to the middle, and what is drawn with it. */
  function pour(P,d){const M=map(P.b);log(P,'w',d);for(let l=d;l>0;l-=.4){const r=Math.hypot(P.x,P.y),q=Math.min(l,.4,r);if(r<.05)return true;slide(P,-P.x/r*q,-P.y/r*q);P.turn*=1-.02*q;if(!hurt(P,M,q))return false}return true}
  const near=P=>{let b=null,m=1e9;for(const f of map(P.b).fx){const d=Math.hypot(f.x-P.x,f.y-P.y);if(d<m){m=d;b=f}}return b?{f:b,d:m}:null};
  const angle=(a,b)=>Math.abs(((a-b)%360+540)%360-180);
  /** How well the bottle lies on an effect: 0..3. */
  function tier(P){const n=near(P);if(!n||n.d>FR)return 0;return n.d<1.1&&angle(P.turn,n.f.turn)<13?3:n.d<2.7?2:1}
  /** The bellows, [k] of heat: a whirl draws the bottle round into its middle; on an effect it cooks. Gives the effect when it is done. */
  function heat(P,k){log(P,'h',k);const M=map(P.b);for(const w of M.whirl){const dx=P.x-w.x,dy=P.y-w.y,r=Math.hypot(dx,dy);if(r<w.r&&r>.15){const n=Math.max(0,r-k*1.6),a=Math.atan2(dy,dx)+k*.9;slide(P,w.x+Math.cos(a)*n-P.x,w.y+Math.sin(a)*n-P.y);P.whirl=1;return null}}P.whirl=0;
    const q=tier(P);if(!q){P.cook=0;return null}P.cook=(P.cook||0)+k;if(P.cook<1)return null;P.cook=0;const f=near(P).f,o=P.fx.find(e=>e[0]===f.id);if(o){if(q<=o[1])return null;o[1]=q}else{if(P.fx.length>=5)return null;P.fx.push([f.id,q])}return[f.id,q]}
  /** A grain of salt, [n] of them. */
  function salt(P,k,n){P.log.push(['t',k,n]);if(k==='moon')P.turn-=n*.6;if(k==='sun')P.turn+=n*.6;if(k==='life')P.hp=Math.min(1,P.hp+n*.012);if(k==='wide'){const q=near(P);if(q&&q.d>.05){const d=Math.min(q.d,n*.09);slide(P,(q.f.x-P.x)/q.d*d,(q.f.y-P.y)/q.d*d)}}}
  /** What a bottle does, made again from what was written down. */
  function replay(b,l,S){const P=pot(b);for(const[k,a,c]of l){if(k==='i')add(P,a,c,S);else if(k==='s'){for(let d=a;d>0;d-=.5)if(!stir(P,Math.min(.5,d)))return null}else if(k==='w'){if(!pour(P,a))return null}else if(k==='h'){for(let d=a;d>1e-6;d-=.1)heat(P,Math.min(.1,d))}else if(k==='t')salt(P,a,c)}return P}
  // ---------------------------------------------------------------- the house: state, people, garden
  const plots=()=>[0,0,0,0,0,0,0,0,1,1,3,3,2,2,2,2,1,1,3,3].map(k=>({k,id:null,age:0,wet:0}));
  function make(){const S={v:2,day:1,gold:60,xp:0,lv:1,pts:0,skill:{trade:0,hand:0,eye:0,green:0},ch:1,karma:0,fame:0,stock:{sogan:5,nane:6,gelincik:6,lavanta:5,papatya:5,zencefil:2,kekik:2},seed:{nane:1,gelincik:1,bozkirmantari:1},salt:{moon:0,sun:0,life:0,wide:0},stage:{},potions:[],book:[],known:{},seen:{},got:{},st:{brew:0,sold:0,harvest:0,haggle:0,t2:0,t3:0,two:0,three:0,four:0,earned:0,salt:0},garden:plots(),room:[{id:'bed',x:230,y:.05},{id:'rug',x:560,y:.7},{id:'candle',x:470,y:.02}],have:{},q:[],qi:0,pot:pot('water'),talk:0,vend:{},pg:{},parts:['furnace','still'],feed:null,look:0,shelf:Array(12).fill(null),cup:Array(12).fill(null),led:{t:[],d:[]},reg:{},bush:[],picked:0,stalls:{},board:[],wx:0,extra:0};
    S.garden[0].id='nane';S.garden[0].age=2;S.garden[1].id='gelincik';S.garden[1].age=3;S.garden[8].id='bozkirmantari';S.garden[8].age=3;S.bush=['nane','papatya','kekik','gelincik','bozkirmantari'];S.board=orders(S,rnd(8));open(S,rnd(5));return S}
  /** Every coin that comes or goes is written down. */
  function money(S,n,w){S.gold=Math.max(0,S.gold+n);const l=S.led.t,o=l.find(e=>e[0]===w&&e[1]>0===n>0);if(o){o[1]+=n;o[2]++}else l.push([w,n,1])}
  const season=S=>((S.day-1)/8|0)%4,rent=S=>S.day<3?0:4+S.ch*3;
  /** Three wishes on the board in the square, for a round price. */
  function orders(S,r){const o=[],k=known(S),l=[...new Set([...k,...bases(S).flatMap(b=>BASE[b].fx.slice(0,5+S.ch))])];while(o.length<3&&l.length){const f=l.splice(r()*l.length|0,1)[0],n=1+(r()*3|0),q=S.ch>2&&r()<.4?2:1;o.push({f,n,q,have:0,pay:Math.round(FX[f].w*n*(q>1?1.7:1.25)+6),till:S.day+3+(r()*3|0)})}return o}
  /** A wanderer picks a bottle from the shelf when the label does not ask too much. */
  function wander(S,r=Math.random){const l=S.shelf.map((p,i)=>p&&{p,i}).filter(Boolean);if(!l.length)return null;const e=pick(l,r),k=e.p.at||1;return{i:e.i,buy:r()<1.45-k*.75}}
  const known=S=>Object.keys(S.known),bases=S=>Object.keys(BASE).filter(b=>BASE[b].ch<=S.ch);
  const pick=(l,r)=>l[r()*l.length|0];
  /** The people of the day: wishes one can meet, now and then one a little beyond, a seller, and somebody with a bad idea. */
  function open(S,r=Math.random){S.q=[];S.qi=0;const n=Math.min(9,3+Math.floor(S.ch*.6)+(S.fame>40?1:0)),reach=[];for(const b of bases(S)){const f=BASE[b].fx,m=S.day<3?4:Math.min(f.length,5+S.ch*2-(BASE[b].ch-1)+Math.floor(S.lv/3));for(let i=0;i<m;i++)reach.push(f[i])}let last='';S.extra=0;
    for(let i=0;i<n;i++){let f;const k=known(S);let g=0;do f=S.day<2?['heal','might','sleep'][i%3]:k.length&&r()<.55?pick(k,r):pick(reach,r);while(f===last&&++g<9);last=f;const c={f,w:pick(FOLK,r),s:r()*1e6|0,t:r()*FX[f].ask.length|0};
      if(S.day>3){const z=r();if(z<.16)c.min=2;else if(z<.22&&S.ch>4)c.min=3;else if(z<.36&&S.ch>3&&k.length>5){let h;do h=pick(k,r);while(h===f);c.also=h}else if(z<.46)c.few=3+(r()*2|0);else if(z<.54)c.no=r()*4|0}S.q.push(c)}
    if(S.day>4&&r()<.42){const b=r()*BAD.length|0;S.q.splice(1+(r()*S.q.length|0),0,{bad:b,f:BAD[b][0],w:pick(['noble','hunter','witch','sailor'],r),s:r()*1e6|0})}
    const v=VEND.filter(v=>v.ch<=S.ch);S.q.splice(S.day===1?2:r()*S.q.length|0,0,{vend:S.day===1?0:VEND.indexOf(v[(S.day+(r()*2|0))%v.length]),s:r()*1e6|0});const g=REG.map((q,i)=>i).filter(i=>(S.reg[i]||0)<REG[i].l.length&&(S.reg[i+'d']||0)<=S.day&&reach.includes(REG[i].l[S.reg[i]||0][0]));if(S.day>1&&g.length&&r()<.6){const i=pick(g,r),q=REG[i];S.q.splice(r()*S.q.length|0,0,{reg:i,f:q.l[S.reg[i]||0][0],w:q.w,s:q.s})}if(S.karma<-25&&r()<.5||S.karma>35&&S.day%6===0)S.q.splice(r()*S.q.length|0,0,{law:S.karma<0?-1:1,w:'guard',s:7})}
  const worth=(S,p)=>Math.round(p.fx.reduce((a,[f,q],i)=>a+FX[f].w*[0,.8,1.25,2][q]*(i?.7:1),0)*(1+S.skill.trade*.08)*(1+Math.min(.4,Math.max(0,S.fame)*.003)));
  /** Will this bottle do for this wish? 0 no, 1 it is alike, 2 just that. */
  function fits(c,p){const e=p.fx.find(q=>q[0]===c.f),l=e?0:p.fx.find(q=>(ALSO[c.f]||[]).includes(q[0]));const h=e||l;if(!h)return 0;if(c.min&&h[1]<c.min||c.also&&!p.fx.some(q=>q[0]===c.also)||c.few&&p.n>c.few||c.no!=null&&(p.k||[]).includes(c.no))return 0;return e?2:1}
  const price=(S,c,p)=>{const f=fits(c,p);return Math.max(3,Math.round(worth(S,p)*(f===2?1.15:.75)*(c.min?1.2:1)*(c.also?1.15:1)*(c.few||c.no!=null?1.15:1)*(c.bad!=null?1.9:1)))};
  const need=l=>60+l*45+l*l*6;
  function xp(S,n){S.xp+=n;let up=0;while(S.xp>=need(S.lv)){S.xp-=need(S.lv);S.lv++;S.pts++;up++}return up}
  /** Counts of the chapter: [name, have, of]. */
  const count=(S,k)=>k==='fx'?known(S).length:k==='fame'?Math.max(0,S.fame):k==='furn'?S.room.length-1:['nigredo','albedo','citrinitas','rubedo','stone'].includes(k)?(S.got[k]?1:0):S.st[k]||0;
  const goals=S=>S.ch>10?[]:CHAP[S.ch-1].g.map(([k,n])=>[k,Math.min(n,count(S,k)),n]);
  const ready=S=>S.ch<=10&&goals(S).every(g=>g[1]>=g[2]);
  function cork(S,P){if(!P.fx.length)return null;const p={fx:P.fx.map(f=>f.slice()),n:P.used.length,k:[...new Set(P.used.map(i=>ING[i].k))],b:P.b,l:P.log.slice()};S.st.brew++;const m=Math.max(...p.fx.map(f=>f[1]));if(m>1)S.st.t2++;if(m>2)S.st.t3++;if(p.fx.length>1)S.st.two++;if(p.fx.length>2)S.st.three++;if(p.fx.length>3)S.st.four++;let nw=0;for(const[f,q]of p.fx){if(!S.known[f])nw++;S.known[f]=Math.max(S.known[f]||0,q)}p.nw=nw;return p}
  /** A night: what was watered grows; the herbalist's boy leaves a few common herbs when the shelf is bare. */
  function night(S,r=Math.random){for(const g of S.garden)if(g.id){if(g.age<3&&(g.wet||g.k===1||g.k===2&&S.day%2===0||g.k===3))g.age++;g.wet=0}const inn=S.led.t.reduce((a,e)=>a+Math.max(0,e[1]),0),rn=Math.min(S.gold,rent(S));if(rn)money(S,-rn,'rent');const out=S.led.t.reduce((a,e)=>a-Math.min(0,e[1]),0);S.led.d.push([S.day,inn,out]);if(S.led.d.length>7)S.led.d.shift();S.led.t=[];S.day++;S.wx=S.day<3?0:r()<.24?1:0;if(S.wx&&season(S)!==3)for(const g of S.garden)if(g.k===0)g.wet=1;const wl=INGL.filter(i=>ING[i].k<2&&ING[i].ch<=S.ch+1&&ING[i].p<30);S.bush=[0,1,2,3,4].map(()=>pick(wl,r));S.stalls={};S.board=S.board.filter(o=>o.till>S.day&&o.have<o.n);if(S.board.length<3)S.board.push(...orders(S,r).filter(o=>!S.board.some(b=>b.f===o.f)).slice(0,3-S.board.length));if(S.gold<12&&Object.values(S.stock).reduce((a,b)=>a+b,0)<8)for(const i of['nane','gelincik','lavanta','papatya'])S.stock[i]=Math.max(S.stock[i]||0,4);S.talk=r()*3|0;S.vend={};open(S,r)}
  function harvest(S,g,r=Math.random){const n=2+(r()*2|0)+(r()<S.skill.green*.3?1:0)+(S.skill.green>3?1:0);S.stock[g.id]=(S.stock[g.id]||0)+n;S.st.harvest+=n;const sd=r()<.3+S.skill.green*.06;if(sd)S.seed[g.id]=(S.seed[g.id]||0)+1;const id=g.id;if(g.k===1||g.k===2){g.age=1}else{g.age=ING[id].ch>3?1:0;}return{n,sd,id}}
  function wares(S,v,r){const V=VEND[v];if(V.k===9){const l=FURL.filter(f=>f!=='bed'&&!S.room.some(o=>o.id===f)&&!S.have[f]&&FUR[f].p<140+S.ch*60);const o=[];while(o.length<6&&l.length)o.push([l.splice(r()*l.length|0,1)[0],1]);return o}const l=INGL.filter(i=>ING[i].k===V.k&&ING[i].ch<=S.ch),o=[];while(o.length<8&&l.length)o.push([l.splice(r()*l.length|0,1)[0],4+(r()*6|0)]);return o}
  const cost=(S,p)=>Math.max(1,Math.round(p*(1-S.skill.trade*.04)*(S.karma>30?.92:S.karma<-30?1.2:1)));
  return{money,season,rent,orders,wander,pick,R,BR,FR,map,way,part,pot,add,stir,pour,heat,salt,near,tier,replay,make,open,worth,fits,price,need,xp,count,goals,ready,cork,night,harvest,wares,cost,bases,known,rnd,touch,plots,angle}})();
if(typeof module!=='undefined')module.exports=Core;
