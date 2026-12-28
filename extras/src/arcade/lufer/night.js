/* Lüfer: the evening. Guests come in, the pan is busy, the captain carries. */
const DOOR=[0,8],SAMO=[10,0],PASS=[3,4,5,6,7];
const seatsOf=f=>{const[id,x,z]=f,F=FU[id],s=[[x-1,z,1],[x+F.w,z,-1]];if(F.seats>2)s.push([x,z-1,1],[x+F.w-1,z-1,-1]);return s};
function catPix(k){const p=new P(30,24,15,23),c=0xd98a3a;const w=Math.sin(k*1.57);p.cap(6,12,1.4,3,5+w*2,1.2,c);p.cap(9,15,5,19,15,5,c);p.cap(10,18,1.6,9+w*2,22,1.3,c);p.cap(18,18,1.6,19-w*2,22,1.3,c);p.ell(22,11,5.5,5,c);p.poly([[17,9],[18,3],[22,7]],c,.5);p.poly([[24,7],[27,3],[27,10]],c,.5);p.dot(23,10,0x14121a);p.dot(26,10,0x14121a);p.dot(25,13,0xc86a6a);p.ell(20,15,3,2,0xf6e8d0);return p.outline()}
function roomMesh(){const m=new Mesh(),fl=skinOf('floor',S.floor),wa=skinOf('wall',S.wall);const fc=col(fl[3]),wc=col(wa[3]),wood=col(0x8a5a34),dk=col(0x4a2f1e),brass=col(0xc8923a),white=col(0xe8e0d0);
  for(let x=-4;x<16;x++)for(let z=-2;z<16;z++){const k=(.82+PHI(x+3,z+5)*.12)*(z>8||x<-1||x>12?.45:1);m.quad([x,0,z+1],[x+1,0,z+1],[x+1,0,z],[x,0,z],fc.map(v=>v*k),fl[4])}
  m.bx(5.5+.5,0,-2.1,14,3.1,.2,wc,wa[4]);m.bx(-1.1,0,4,.2,1.3,12,wc,wa[4]);m.bx(13.1,0,4,.2,1.3,12,wc,wa[4]);m.bx(6,3.1,-2.1,14.2,.18,.3,dk,5);m.bx(6,3.25,-2.25,20,9,.1,wc.map(v=>v*.5),wa[4]);for(let x=-1;x<=13;x+=2.8)m.bx(x,3.2,-2.14,.22,5,.14,dk,5);for(const x of[1.6,10.4]){m.bx(x,4,-2.12,2.2,1.3,.08,dk,5);m.bx(x,4.1,-2.06,2,1.1,.04,col(0x2f6a86),1);m.ball(x,4.65,-2,.5,.2,.05,col(0x9ab8c4),1,8)}m.bx(6,4.1,-2.1,3.6,1.1,.1,col(0x17334a),1);m.bx(6,4.2,-2.04,3.2,.08,.02,col(0xffd56a),2);m.bx(6,4.95,-2.04,3.2,.08,.02,col(0xffd56a),2);
  /* windows on the night sea */
  for(const x of[1,4.2,7.8,11]){m.bx(x,1.2,-1.98,1.9,1.5,.06,dk,1);m.bx(x,1.3,-1.94,1.7,1.3,.03,col(0x14284a),2);m.bx(x,1.5,-1.92,1.7,.03,.02,col(0x5a7ab0),2);m.bx(x,1.3,-1.9,.08,1.3,.03,dk,1);for(let i=0;i<4;i++)m.bx(x-.6+i*.4,1.45+PHI(x*3|0,i)*.2,-1.9,.05,.05,.01,col(0xffd88a),2)}
  /* the pass, the stove, the samovar */
  m.bx(5.5,0,.5,5,.9,.8,wood,5,.8,col(0x9a8468));m.bx(5.5,.9,.5,5.1,.07,.9,col(0x9a8a70),6);
  m.bx(3.6,0,-1.35,1.6,.95,.9,col(0x34343c),1);m.bx(7.3,0,-1.35,1.6,.95,.9,col(0x34343c),1);for(const x of[3.3,3.9,7,7.6]){m.cy(x,.95,-1.3,.24,.06,col(0x14141a),1);m.cy(x,1.01,-1.3,.18,.04,col(0xff7a2a),2,8,.14);m.cy(x,1.05,-1.3,.2,.2,col(0x8a8f98),1,10,.24)}
  m.bx(5.5,2.2,-1.8,3.4,.08,.4,dk,5);for(let i=0;i<9;i++)m.cy(4.1+i*.35,2.28,-1.8,.11,.2+PHI(i,3)*.15,col([0xb8603a,0x5a8a9a,0xd8c8a0][i%3]),1,8);
  m.bx(10.5,0,.5,1,.8,.8,wood,5);m.lathe(10.5,.8,.5,[[.22,0],[.34,.12],[.3,.5],[.14,.62],[.2,.7],[.08,.8],[.01,.86]],brass,1,12);m.lathe(10.5,1.66,.5,[[.1,0],[.16,.1],[.08,.24],[.01,.28]],col(0xd86a4a),1,10);m.bx(10.5,1.05,.86,.07,.07,.2,brass,1);
  /* the door */
  m.bx(-.96,0,8.5,.14,1.9,1.1,col(0x2f5a66),5);m.cy(-.86,.95,8.1,.05,.06,brass,1);m.bx(.5,0,8.5,.9,.03,.8,col(0x7a3a2a),0);
  const lamps=[];
  for(const f of S.furn){const[id,x,z]=f,F=FU[id],cx=x+F.w/2,cz=z+F.d/2,hw=F.w;
    if(F.cat==='table'){const top=col(id==='tr'?0xe8e4dc:id==='tk'?0x6a4028:id==='td'?0x3f7a8a:0xc8bea4),cloth=id==='t2'||id==='t4';m.cy(cx-(hw>1?.6:0),0,cz,.1,.72,dk,1,8);if(hw>1)m.cy(cx+.6,0,cz,.1,.72,dk,1,8);if(hw>1)m.bx(cx,.72,cz,1.9,.09,.86,top,id==='td'?6:5);else m.cy(cx,.72,cz,.48,.09,top,id==='tr'?1:5,14);if(cloth){if(hw>1)m.bx(cx,.66,cz,1.96,.07,.92,col(0xb5442f),0);else m.cy(cx,.66,cz,.52,.07,col(0x2f6a86),0,14)}m.cy(cx,.81,cz,.06,.14,col(0xc8403a),1,8);
      for(const[sx,sz]of seatsOf(f)){m.cy(sx+.5,0,sz+.5,.07,.42,dk,1,6);m.cy(sx+.5,.42,sz+.5,.29,.07,wood,5,10);const d=seatsOf(f).find(s=>s[0]===sx&&s[1]===sz)[2];m.bx(sx+.5-d*.26,.42,sz+.5,.07,.7,.46,dk,5)}}
    else if(id==='plant'){m.cy(cx,0,cz,.22,.4,col(0xb8603a),1,10,.3);m.ball(cx,.85,cz,.36,.4,.36,col(0x5a8a4a),0,6,.35,3)}
    else if(id==='barrel'){m.lathe(cx,0,cz,[[.3,0],[.4,.35],[.3,.75],[.01,.77]],wood,5,12);for(const y of[.15,.6])m.cy(cx,y,cz,.38,.06,col(0x55585f),1,12,.38,0)}
    else if(id==='crates'){m.bx(cx,0,cz,.8,.4,.7,wood,5);m.bx(cx+.08,.4,cz,.6,.32,.6,col(0xa9783f),5)}
    else if(id==='lampf'||id==='lampc'||id==='lampb'){const c=id==='lampf'?[1,.78,.45]:id==='lampc'?[1,.5,.6]:[.6,.95,1];m.cy(cx,0,cz,.2,.06,brass,1);m.cy(cx,0,cz,.04,1.7,brass,1,6);m.ball(cx,1.85,cz,.22,.24,.22,c,2,8);lamps.push([cx,2,cz,4.6,c[0]*.9,c[1]*.9,c[2]*.9])}
    else if(id==='rug'||id==='rugb'){const c=col(id==='rug'?0xa83a2f:0x2f5a8a);m.bx(cx,.004,cz,F.w-.15,.012,F.d-.15,c,0,1);m.bx(cx,.016,cz,F.w-.55,.006,F.d-.55,col(0xd8b878),0,1);m.bx(cx,.022,cz,F.w-.95,.006,F.d-.95,c,0,1)}
    else if(id==='stove'){m.bx(cx,0,cz,.7,1.2,.7,col(0x3f7a8a),6);m.bx(cx,1.2,cz,.8,.1,.8,white,1);m.bx(cx,.25,cz+.36,.34,.3,.02,col(0xff8a2a),2);lamps.push([cx,.6,cz+.8,2.6,.9,.45,.2])}
    else if(id==='aqua'){m.bx(cx,0,cz,1.7,.6,.6,dk,5);m.bx(cx,.6,cz,1.6,.7,.5,col(0x3a9ab8),2);for(let i=0;i<5;i++)m.ball(cx-.6+i*.3,.8+PHI(i,8)*.3,cz+.28,.09,.05,.04,col([0xff9a3a,0xffd84a,0xe85a7a][i%3]),2,5);lamps.push([cx,1,cz+.6,2.6,.2,.6,.8])}
    else if(id==='anchor'){const c=col(0x55606a);m.bx(cx,0,cz,.5,.14,.4,wood,5);m.bx(cx,.14,cz,.1,1,.1,c,1);m.bx(cx,.95,cz,.5,.08,.08,c,1);m.beam([cx-.4,.55,cz],[cx,.2,cz],.1,c,1);m.beam([cx+.4,.55,cz],[cx,.2,cz],.1,c,1);m.cy(cx,1.12,cz,.12,.06,c,1)}
    else if(id==='shelf'){m.bx(cx,0,cz,1.7,1.5,.4,wood,5);for(let r=0;r<3;r++)for(let i=0;i<9;i++)m.bx(cx-.68+i*.17,.14+r*.46,cz+.2,.1,.26+PHI(i,r)*.08,.04,col([0xa83a2f,0x2f5a8a,0x5a8a4a,0xd8b04a][(i+r)%4]),1)}
    else if(id==='clock'){m.bx(cx,0,cz,.45,1.8,.35,dk,5);m.bx(cx,1.35,cz+.18,.3,.3,.02,white,1);m.bx(cx,.4,cz+.18,.14,.6,.02,brass,1)}
    else if(id==='wheel'){m.bx(cx,0,cz,.2,.9,.2,wood,5);for(let i=0;i<8;i++){const a=i*.785;m.beam([cx,1.1,cz],[cx+Math.cos(a)*.55,1.1+Math.sin(a)*.55,cz],.06,wood,5);const b=a+.785;m.beam([cx+Math.cos(a)*.42,1.1+Math.sin(a)*.42,cz],[cx+Math.cos(b)*.42,1.1+Math.sin(b)*.42,cz],.07,wood,5)}m.ball(cx,1.1,cz,.1,.1,.1,brass,1,6)}
    else if(id==='piano'){const c=col(0x1c1c24);m.bx(cx,0,cz-.1,1.7,1.15,.5,c,1);m.bx(cx,.68,cz+.28,1.6,.08,.3,white,1);for(let i=0;i<12;i++)m.bx(cx-.72+i*.13,.76,cz+.22,.05,.03,.18,c,1)}
    else if(id==='fount'){m.cy(cx,0,cz,.95,.35,col(0xd8d0c0),6,16);m.cy(cx,.3,cz,.8,.08,col(0x5ac0d8),2,16);m.cy(cx,.35,cz,.14,.7,white,1);m.cy(cx,1,cz,.4,.1,white,1,12);m.cy(cx,1.1,cz,.3,.05,col(0x8ae0f0),2,12)}
    else if(id==='telesc'){m.cy(cx,0,cz,.05,1,brass,1,6);m.beam([cx-.35,.95,cz],[cx+.35,1.4,cz],.16,brass,1)}
    else if(id==='column'){m.cy(cx,0,cz,.3,.15,col(0x9aa49a),0,10);m.cy(cx,.15,cz,.2,1.6,col(0xb8c0b0),0,10,.17);m.bx(cx,1.75,cz,.6,.15,.6,col(0x9aa49a),0)}
    else if(id==='statue'){const c=col(0x7aa89a);m.bx(cx,0,cz,.6,.4,.6,col(0x8a8a80),6);m.cy(cx,.4,cz,.25,.8,c,1,10,.14);m.ball(cx,1.4,cz,.19,.21,.19,c,1,8)}
    else if(id==='bells'){m.bx(cx,1.4,cz,1.8,.1,.12,dk,5);for(const s of[-.85,.85])m.cy(cx+s,0,cz,.06,1.45,dk,5,6);for(let i=0;i<7;i++)m.lathe(cx-.66+i*.22,1.02,cz,[[.11,0],[.08,.06],[.06,.24],[.01,.28]],brass,1,8);lamps.push([cx,1.4,cz+.6,2.6,.8,.6,.2])}
    else if(id==='cat'){m.cy(cx,0,cz,.4,.14,col(0xa8486a),0,12,.34)}}
  return{mesh:G.mesh(m),lamps}}
const dishCanvas=new Map();
const iconOf=(key,make)=>{let c=dishCanvas.get(key);if(!c){c=make().canvas();dishCanvas.set(key,c)}return c};

function Night(){
  G.atlasReset();A.music('night');A.ambient('night');A.play('door');
  const room=roomMesh();
  const crew=S.crew.map(id=>CI[id]).filter(Boolean);
  const tables=S.furn.filter(f=>FU[f[0]].cat==='table').map(f=>({f,x:f[1],z:f[2],w:FU[f[0]].w,party:null,dirty:0}));
  const blocked=new Set(),key=(x,z)=>x+','+z;
  for(const x of[3,4,5,6,7,8])blocked.add(key(x,0));blocked.add(key(10,0));
  for(const f of S.furn){const F=FU[f[0]];if(F.cat==='rug'||f[0]==='cat')continue;for(let i=0;i<F.w;i++)for(let j=0;j<F.d;j++)blocked.add(key(f[1]+i,f[2]+j))}
  const free=(x,z)=>x>=0&&x<12&&z>=0&&z<9&&!blocked.has(key(x,z));
  function path(from,goals){const s=[Math.round(from[0]),Math.round(from[1])],want=new Set(goals.filter(g=>free(g[0],g[1])).map(g=>key(...g)));if(!want.size)return[goals[0]];const prev=new Map([[key(...s),null]]),q=[s];while(q.length){const c=q.shift();if(want.has(key(...c))){const out=[];let k=c;while(k){out.unshift(k);k=prev.get(key(...k))}out.shift();return out}for(const[dx,dz]of[[1,0],[-1,0],[0,1],[0,-1]]){const n=[c[0]+dx,c[1]+dz];if(!free(...n)||prev.has(key(...n)))continue;prev.set(key(...n),c);q.push(n)}}return[[...want][0].split(',').map(Number)]}
  const around=tb=>{const o=[];for(let i=0;i<tb.w;i++)o.push([tb.x+i,tb.z+1]);for(let i=0;i<tb.w;i++)o.push([tb.x+i,tb.z-1]);o.push([tb.x-1,tb.z],[tb.x+tb.w,tb.z],[tb.x-1,tb.z+1],[tb.x+tb.w,tb.z+1]);return o};
  const counterSpots=[[5,1],[4,1],[6,1],[3,1],[7,1]],samoSpots=[[10,1],[11,1],[9,0]];
  const walker=(look,x,z,sp,cap)=>({look,x,z,sp,cap,path:[],tray:[],job:null,busy:0,k:rnd(0,8),dir:1,q:[]});
  const me=walker(LOOK.halil,5,2,3.9,3);
  const waiters=crew.filter(c=>c.role==='wait').map((c,i)=>Object.assign(walker(c.look,1+i,1,2.3*c.sp*(1+.07*crewLevel(c.id)),2),{sk:c.sk+.15*crewLevel(c.id),crew:c}));
  if(perk('tekin',2))waiters.push(Object.assign(walker(LOOK.tekin,2,7,2.4,2),{sk:1,crew:null}));
  const cooks=[{look:LOOK.nur,sp:1,sk:1,x:5.5,item:null,left:0}].concat(crew.filter(c=>c.role==='cook').map((c,i)=>({look:c.look,sp:c.sp*(1+.09*crewLevel(c.id)),sk:c.sk+.15*crewLevel(c.id),x:[3.6,7.3,8.6][i%3],item:null,left:0})));
  const queue=[],ready=[];
  const busyNews=S.news==='busy',music=S.news==='music';
  const kind=nightKind(S.day),total=Math.round((5+stars()*1.6+Math.min(3,tables.length-3)+(busyNews?4:0)+(perk('perihan',2)?2:0))*(kind==='festival'?1.6:1));
  const o={T:0,me,arrived:0,total,next:1.2,earned:0,tips:0,served:0,lost:0,fame:0,over:false,parties:[],tea:null,cat:null,catNext:S.news==='cat'?12:rnd(30,80),parts:[],gn:S.day*13,kind,streak:0,streakT:0,combo:0,note:null,special:null,season:null};
  const canCook=()=>S.menu.filter(id=>servings(DI[id])>0);
  const float=(x,z,text,c)=>o.parts.push({x,z,text,c:c||'#ffe08a',t:1.4});
  /* ---- guests ---- */
  function arrive(){const open=tables.filter(tb=>!tb.party&&!tb.dirty);if(!open.length)return false;const tb=pick(open),seats=seatsOf(tb.f);let n=1+(Math.random()<.45?1:0)+(seats.length>2&&Math.random()<.5?1:0)+(seats.length>2&&Math.random()<.25?1:0);
    const critic=kind==='critic'&&o.arrived===1;if(critic)n=1;if(kind==='wedding'&&o.arrived%2===0)n=seats.length;
    const party={critic,tb,state:'walk',pat:1,sat:[],bill:0,orders:[],drink:null,t:0,claim:null,guests:seats.slice(0,n).map((s,i)=>{const gn=++o.gn;const look=critic?LOOK.muzaffer:Math.random()<.06?LOOK[pick(['perihan','muzaffer','tekin','defne','feride','cevat'])]:guestLook(gn);return{seat:s,look,key:'g'+gn,x:DOOR[0]-i*.9,z:DOOR[1],path:[],k:rnd(0,8),dir:1}})};
    if(critic){party.pat=1;toast(t('The critic has sat down','Eleştirmen oturdu'),3200);A.bell(440,.2,2)}
    for(const g of party.guests)g.path=path([0,8],[[g.seat[0],g.seat[1]]]);tb.party=party;o.parties.push(party);o.arrived++;A.play('door');return true}
  const leave=(p,angry)=>{p.state='leave';p.claim=null;for(const g of p.guests){g.path=path([g.x,g.z],[DOOR]);g.sat=false}if(angry){o.lost+=p.guests.length;o.fame-=2;toast(SAY.bad[Math.random()*SAY.bad.length|0]);A.play('no')}
    const drop=i=>i.party!==p;for(const a of[queue,ready,me.tray,...waiters.map(w=>w.tray)])for(let i=a.length-1;i>=0;i--)if(!drop(a[i])){const it=a[i];if(it.d&&a===queue){S.stock[it.f.id]=(S.stock[it.f.id]||0)+1;for(const[k,n]of Object.entries(it.d.v))S.veg[k]+=n}a.splice(i,1)}for(const c of cooks)if(c.item&&c.item.party===p)c.item=null};
  function takeOrder(p){const list=[];for(let i=0;i<p.guests.length;i++){const have=canCook();if(!have.length)break;const asked=have.filter(id=>stepGoals().some((g,j)=>g[0]==='dish'&&g[1]===id&&!goalMet(g,j)));const d=DI[pick(asked.length&&Math.random()<.45?asked:have)],f=takeServing(d);if(!f)continue;list.push({d,f,party:p,st:'queued'})}
    p.orders=list;queue.push(...list);p.claim=null;p.pat=Math.min(1,p.pat+.35);
    if(list.length){p.state='wait';if(list.length<p.guests.length)toast(t('Sold out: not everybody eats','Tükendi: herkese yetmedi'))}else{toast(t('The kitchen is empty: tea only','Mutfak boş: yalnız çay'));p.state='drink';p.drink=wantDrink()}A.play('tap')}
  function wantDrink(){const sh=Object.keys(SHERB).filter(k=>k==='demir'?S.coin>=SHERB.demir.buy:vegFor(SHERB[k])>0);if(sh.length&&Math.random()<.3)return{kind:'sherb',id:pick(sh)};return{kind:'tea',lvl:Math.random()*3|0}}
  function served(p,it){it.st='served';const i=p.orders.indexOf(it);if(i>=0){let price=dishPrice(it.d,it.f,it.q);if(kind==='fishers'&&(it.f.cls==='B'||it.f.cls==='O'))price=Math.round(price*1.5);p.bill+=price;S.mast[it.d.id]=(S.mast[it.d.id]||0)+1;bump('dish',it.d.id);o.served++;S.stats.served++;p.sat.push(p.pat)}
    if(p.orders.every(x=>x.st==='served')){p.state='eat';p.t=rnd(5,7.5);p.claim=null}p.pat=Math.min(1,p.pat+.2);A.play('plate')}
  function servedDrink(p,dr){const price=(dr.kind==='tea'?4+stars()*2:SHERB[dr.id].p)*(kind==='cold'?2:1);p.bill+=Math.round(price*(.6+dr.q*.6));p.sat.push(Math.min(1,p.pat*.5+dr.q*.6));if(dr.q>.9)float(p.tb.x+p.tb.w/2,p.tb.z,t('Perfect!','Tam kıvam!'),'#9fe89f');p.state='eat';p.t=3;p.drink=null;p.drunk=1;p.claim=null;A.play('plate')}
  function collect(p){const sat=p.sat.length?p.sat.reduce((a,b)=>a+b,0)/p.sat.length:.3;let tip=p.bill*sat*.25*(1+charm()/200)*(perk('tekin',1)?1.2:1)*(kind==='festival'?1.5:1);
    /* happy tables one after another make a run */
    if(sat>.6){o.streak=o.T-o.streakT<14?o.streak+1:1;o.streakT=o.T;o.combo=Math.max(o.combo,o.streak);if(o.streak>1){tip+=p.bill*.08*Math.min(5,o.streak);float(p.tb.x+p.tb.w/2,p.tb.z-1,t('Run ×','Seri ×')+o.streak,'#ffb060')}}else o.streak=0;
    tip=Math.round(tip);let extra=kind==='wedding'&&p.guests.length>1?p.bill:0;
    S.coin+=p.bill+tip+extra;S.stats.earned+=p.bill+tip+extra;o.earned+=p.bill+extra;o.tips+=tip;let fame=Math.max(1,Math.round((1+sat*2.2)*p.guests.length*(1+charm()/120)*(perk('muzaffer',1)?1.25:1)));
    if(p.critic){const good=sat>.6;const bonus=good?40+S.day:0;fame+=bonus;o.note=[NIGHTS.critic.n,good?'+'+bonus+' ★':t('He was not impressed','Beğenmedi')];toast(good?t('“Footnote: excellent.”','“Dipnot: mükemmel.”'):t('“Footnote: hm.”','“Dipnot: hımm.”'),3400)}
    S.fame+=fame;o.fame+=fame;bump('guests','*',p.guests.length);
    float(p.tb.x+p.tb.w/2,p.tb.z,'+'+(p.bill+tip)+' ◉');A.play('coin');if(sat>.72&&Math.random()<.3)toast(SAY.good[Math.random()*SAY.good.length|0]);p.tb.dirty=1;leave(p,false)}
  /* ---- what a tap or a waiter wants done ---- */
  const tableJob=(w,tb)=>{const p=tb.party;if(tb.dirty&&(!p||p.state==='leave'))return'clean';if(!p)return null;if(p.state==='order')return'order';if(p.state==='wait'&&w.tray.some(i=>i.party===p&&i.d))return'serve';if(p.state==='drink'&&w.tray.some(i=>i.party===p&&!i.d))return'serve';if(p.state==='pay')return'pay';return null};
  function send(w,job){w.job=job;w.path=path([w.x,w.z],job.spots)}
  function doneJob(w){const j=w.job;w.job=null;
    if(j.kind==='counter'){let got=0;for(let i=0;i<ready.length&&w.tray.length<w.cap;){const it=ready[i];if(!j.only||it.party===j.only){w.tray.push(it);ready.splice(i,1);got++}else i++}if(got)A.play('plate')}
    else if(j.kind==='samo'){const p=j.party||o.parties.filter(p=>p.state==='drink'&&p.drink&&!p.drink.made).sort((a,b)=>a.pat-b.pat)[0];if(!p||p.state!=='drink'||p.drink.made){return}
      if(w.tray.length>=w.cap){if(w===me)toast(t('The tray is full','Tepsi dolu'));return}
      const dr=p.drink;if(dr.kind==='sherb'){const sh=SHERB[dr.id];if(sh.v){if(vegFor(sh)<1){p.drink={kind:'tea',lvl:1};return}for(const[k,n]of Object.entries(sh.v))S.veg[k]-=n}else S.coin=Math.max(0,S.coin-sh.buy);dr.made=1;dr.q=.85;w.tray.push({party:p,drink:dr});A.play('pour')}
      else if(w===me)pourTea(p);else{dr.made=1;dr.q=clamp(.45+w.sk*.22,0,1);w.tray.push({party:p,drink:dr});A.play('pour')}}
    else if(j.kind==='table'){const tb=j.tb,act=tableJob(w,tb),p=tb.party;
      if(act==='order')takeOrder(p);
      else if(act==='serve'){for(let i=w.tray.length-1;i>=0;i--){const it=w.tray[i];if(it.party!==p)continue;w.tray.splice(i,1);if(it.d)served(p,it);else servedDrink(p,it.drink)}}
      else if(act==='pay')collect(p);
      else if(act==='clean'){tb.dirty=0;A.play('sweep')}
      else if(w===me&&p){if(p.state==='wait')toast(ready.some(i=>i.party===p)?t('Their plate is on the pass','Tabakları tezgâhta'):t('Still cooking','Daha pişiyor'));else if(p.state==='drink')toast(t('Fetch it from the samovar','Semaverden al'))}}
    else if(j.kind==='cat'){if(o.cat){o.cat.run=1;A.play('meow')}}
    w.busy=w===me?.22:.5}
  function pourTea(p){o.tea={p,v:0,hold:false};teaUI()}
  function teaUI(){const T=TEA[o.tea.p.drink.lvl];o.tea.hold=false;veil.className='mid';veil.hidden=false;veil.innerHTML='<div class="card p" style="width:240px"><b>'+t('Tea: ','Çay: ')+T.n+'</b><div class="cup"><i></i><s style="bottom:'+((T.v-.07)*100)+'%"></s></div><button class="btn go" data-t="pour">'+t('Hold to pour','Basılı tut, doldur')+'</button></div>';const b=veil.querySelector('button');
    const up=e=>{e.preventDefault();const tea=o.tea;if(!tea||!tea.hold)return;tea.hold=false;const d=Math.abs(tea.v-T.v);if(tea.v<.12)return;endTea(clamp(1-Math.max(0,d-.05)*3,.1,1))};
    b.addEventListener('pointerdown',e=>{e.preventDefault();if(o.tea){o.tea.hold=true;b.setPointerCapture(e.pointerId)}});b.addEventListener('pointerup',up);b.addEventListener('pointercancel',up)}
  function endTea(q){const tea=o.tea;if(!tea)return;o.tea=null;veil.hidden=true;veil.innerHTML='';const p=tea.p;if(p.state!=='drink'||!p.drink)return;p.drink.made=1;p.drink.q=q;p.drink.col=TEA[p.drink.lvl].k;me.tray.push({party:p,drink:p.drink})}
  o.endTea=endTea;o.showTea=()=>{if(o.tea){teaUI();veil.querySelector('.cup i').style.height=(o.tea.v*100)+'%'}};
  /* Halil's own list of things to do, in the order tapped */
  function order(job){if(o.over||o.tea)return;if(me.q.length<6&&!me.q.some(j=>j.kind===job.kind&&j.tb===job.tb))me.q.push(job);A.play('tap')}
  const goTable=tb=>order({kind:'table',tb,spots:around(tb)}),goCounter=()=>order({kind:'counter',spots:counterSpots}),goSamo=()=>order({kind:'samo',spots:samoSpots});
  o.goTable=goTable;o.goCounter=goCounter;o.goSamo=goSamo;o.tables=tables;o.ready=ready;
  /* ---- salt ---- */
  function season(c,m){const it=c.item;if(!it||it.seasoned)return;it.seasoned=1;const good=m>=c.zone-.03&&m<=c.zone+.27;if(good){it.q+=.9;c.left*=.75;float(c.x-.5,0,t('Just right!','Eline sağlık!'),'#9fe89f');A.play('got')}else{float(c.x-.5,0,t('Too much salt','Tuz kaçtı'),'#ff9a7a');A.play('no')}}
  o.season=season;o.cooks=cooks;
  /* ---- waiters think ---- */
  function think(w){const claimed=p=>p.claim&&p.claim!==w;
    if(w.tray.length){const p=w.tray[0].party;return send(w,{kind:'table',tb:p.tb,spots:around(p.tb)})}
    const take=(p,job)=>{p.claim=w;send(w,job)};
    for(const p of o.parties)if(!claimed(p)&&ready.some(i=>i.party===p))return take(p,{kind:'counter',only:p,spots:counterSpots});
    for(const p of o.parties)if(!claimed(p)&&p.state==='pay')return take(p,{kind:'table',tb:p.tb,spots:around(p.tb)});
    for(const p of o.parties)if(!claimed(p)&&p.state==='order'&&p.pat<.93)return take(p,{kind:'table',tb:p.tb,spots:around(p.tb)});
    for(const p of o.parties)if(!claimed(p)&&p.state==='drink'&&p.drink&&!p.drink.made&&p.pat<.9)return take(p,{kind:'samo',party:p,spots:samoSpots});
    for(const tb of tables)if(tb.dirty&&(!tb.party||tb.party.state==='leave')&&!waiters.some(v=>v!==w&&v.job&&v.job.tb===tb))return send(w,{kind:'table',tb,spots:around(tb)})}
  function step(w,dt){if(w.path.length){const[tx,tz]=w.path[0],dx=tx-w.x,dz=tz-w.z,d=Math.hypot(dx,dz),s=w.sp*dt;if(Math.abs(dx)>.05)w.dir=dx>0?1:-1;if(d<=s){w.x=tx;w.z=tz;w.path.shift()}else{w.x+=dx/d*s;w.z+=dz/d*s}w.k+=dt*w.sp*3.4;return true}w.k+=dt*3;return false}
  o.update=dt=>{if(o.over)return;o.T+=dt;
    if(o.tea&&o.tea.hold){o.tea.v+=dt*.42;const i=veil.querySelector('.cup i');if(i)i.style.height=(o.tea.v*100)+'%';if(Math.floor(o.tea.v*30)%3===0)A.play('pour');if(o.tea.v>.97){toast(t('Spilt! Again','Taştı! Baştan'));o.tea.v=0;o.tea.hold=false}}
    if(o.arrived<total&&(o.next-=dt)<=0){o.next=arrive()?Math.max(4.5,11-stars()*.7-(busyNews?2.5:0))*rnd(.8,1.2):1.5}
    const slow=(1+charm()/160)*(music?1.4:1)*(perk('perihan',1)?1.25:1)*(kind==='festival'?.8:1);
    for(const p of o.parties){const s=p.state;
      if(s==='walk'){let all=true;for(const g of p.guests){if(g.path.length){const[tx,tz]=g.path[0],dx=tx-g.x,dz=tz-g.z,d=Math.hypot(dx,dz),st=2.6*dt;if(d<=st){g.x=tx;g.z=tz;g.path.shift()}else{g.x+=dx/d*st;g.z+=dz/d*st;g.dir=dx>0?1:-1}g.k+=dt*9;all=false}else{g.sat=true}}if(all){p.state='think';p.t=rnd(1.5,3)}}
      else if(s==='think'){if((p.t-=dt)<=0){p.state='order';A.play('door')}}
      else if(s==='order'){p.pat-=dt/55/slow}
      else if(s==='wait'){p.pat-=dt/(95+p.orders.length*8)/slow}
      else if(s==='drink'){p.pat-=dt/60/slow}
      else if(s==='pay'){p.pat-=dt/80/slow;if(p.pat<=.02)collect(p)}
      else if(s==='eat'){if((p.t-=dt)<=0){if(!p.drunk&&Math.random()<(S.news==='tea'||kind==='cold'?1:.6)){p.state='drink';p.drink=wantDrink();p.pat=Math.min(1,p.pat+.2)}else{p.state='pay';p.pat=Math.min(1,p.pat+.3)}}}
      else if(s==='leave'){let gone=true;for(const g of p.guests){if(g.path.length){const[tx,tz]=g.path[0],dx=tx-g.x,dz=tz-g.z,d=Math.hypot(dx,dz),st=2.8*dt;if(d<=st){g.x=tx;g.z=tz;g.path.shift()}else{g.x+=dx/d*st;g.z+=dz/d*st;g.dir=dx>0?1:-1}g.k+=dt*9;gone=false}}if(gone){p.gone=1}}
      if(p.pat<=0&&(s==='order'||s==='wait'||s==='drink')){if(p.bill>0){p.state='pay';p.pat=.4;p.drink=null;for(const a of[queue,ready,me.tray,...waiters.map(w=>w.tray)])for(let i=a.length-1;i>=0;i--)if(a[i].party===p)a.splice(i,1);for(const c of cooks)if(c.item&&c.item.party===p)c.item=null}else leave(p,true)}}
    for(const p of o.parties)if(p.gone&&p.tb.party===p)p.tb.party=null;o.parties=o.parties.filter(p=>!p.gone);
    for(const c of cooks){if(c.item){if((c.left-=dt)<=0){c.item.st='ready';ready.push(c.item);c.item=null;A.play('plate')}}else if(queue.length){c.item=queue.shift();c.item.st='cooking';c.item.q=c.sk;c.item.seasoned=0;c.left=c.total=c.item.d.s*.85/c.sp;c.zone=rnd(.2,.7);A.play('sizzle')}}
    for(const w of[me,...waiters]){if(w.busy>0){w.busy-=dt;continue}if(step(w,dt))continue;if(w.job){doneJob(w);continue}if(w===me){if(!o.tea&&me.q.length)send(me,me.q.shift())}else think(w)}
    /* the cat */
    if((o.catNext-=dt)<=0&&!o.cat){o.cat={x:12.5,z:2,k:0,run:0,t:0};o.catNext=rnd(40,80);A.play('meow')}
    const c=o.cat;if(c){c.k+=dt*7;if(c.run){c.x+=dt*6;if(c.x>13)o.cat=null}else if(c.x>6){c.x-=dt*.9;c.z=Math.max(1.1,c.z-dt*.5)}else{c.t+=dt;if(c.t>1.6){const it=ready.find(i=>i.d);if(it){ready.splice(ready.indexOf(it),1);it.st='queued';const f=takeServing(it.d);if(f){it.f=f;queue.unshift(it)}else{it.party.orders.splice(it.party.orders.indexOf(it),1);if(!it.party.orders.some(x=>x.st!=='served')){it.party.state=it.party.bill?'pay':'drink';it.party.drink=it.party.drink||wantDrink()}}toast(t('Dümen took a plate!','Dümen bir tabak kaptı!'))}c.run=1}}}
    for(const f of o.parts)f.t-=dt;o.parts=o.parts.filter(f=>f.t>0);
    hudNight(o);
    if(o.arrived>=total&&!o.parties.length&&!o.tea)o.close()};
  o.close=()=>{if(o.over)return;o.over=true;for(const a of[queue,ready,me.tray])a.length=0;S.fame=Math.max(0,S.fame);nightEnd(o)};
  /* ---- drawing ---- */
  const cam={fov:.55,eye:[6,20,20],at:[6,0,3.6],near:1,far:240};let pitch=1;
  let camx=6;function frame(){const as=G.W/G.H,port=as<.8;pitch=port?1.12:.86;const tn=Math.tan(cam.fov/2);const half=port?4.9:6.9;const d=Math.max(half/(tn*as),(5.4*Math.sin(pitch)+1.2)/tn);const want=port?clamp(me.x+.5,half-1,13-half):6;camx+=(want-camx)*.06;cam.at=[camx,0,3.6];cam.eye=[camx,Math.sin(pitch)*d,cam.at[2]+Math.cos(pitch)*d];cam.near=d*.3}
  const lookKey=new Map();
  const personCell=(look,id,pose,k)=>G.cell(id+pose+k,()=>person(look,pose,k));
  const put=(look,id,pose,k,x,z,flip,tint,y=0)=>{G.sprite({c:personCell(look,id,pose,k),x:x+.5,y,z:z+.5,s:.74,f:flip,tilt:pitch*.5,t:tint});G.shade(x+.5,.02,z+.55,.42,.2,.35)};
  o.draw=()=>{frame();const T=o.T;const lamps=[[2.8,2.8,3,5.5,.45,.36,.26],[9.2,2.8,3,5.5,.45,.36,.26],[6,2.8,6.6,5.5,.42,.34,.26],[5.5,2,-.6,4,.6,.38,.2],...room.lamps].slice(0,8);
    G.begin(cam,{T,sea:0,W0:col(0x0c1830),W1:col(0x0c1830),W2:col(0x0c1830),ambU:[.6,.58,.64],ambD:[.36,.32,.34],sunC:[.26,.24,.26],sunD:V3.norm([.3,1,.6]),fogD:0,planeD:0,lights:lamps,S0:col(0x1c2c50),S1:col(0x0a1228),night:1,sunX:-.6,sunY:.75,bgD:20});
    G.draw(room.mesh);
    cooks.forEach((c,i)=>put(c.look,'ck'+i,c.item?'cook':'stand',Math.floor(T*(c.item?10:3)+i)%8,c.x-.5,-.95,i%2===1));
    for(const p of o.parties){const sitting=p.state!=='walk'&&p.state!=='leave';p.guests.forEach((g,i)=>{const sat=sitting||g.sat;if(sat){const pose=p.state==='eat'?(p.drunk?'laugh':'eat'):(p.state==='order'&&i===0)?'wave':p.pat>.45&&Math.floor(T/3+i)%3===0?'talk':'sit';put(g.look,g.key,pose,Math.floor(T*7+i*3)%8,g.seat[0],g.seat[1]+.04,g.seat[2]<0,p.pat<.25?[1.25,.8,.8,1]:[1,1,1,1],pose==='wave'?0:.06)}else put(g.look,g.key,'walk',Math.floor(g.k)%8,g.x,g.z,g.dir<0)})}
    const walk=(w,id)=>{const moving=w.path.length,pose=w.tray.length?(moving?'carrywalk':'carry'):moving?'walk':'stand';put(w.look,id,pose,Math.floor(w.k)%8,w.x,w.z,w.dir<0);w.tray.forEach((it,i)=>{const c=it.d?G.cell('dp'+it.d.id,()=>dishPix(it.d.k,it.f.c[0],it.f.c[1])):G.cell('gl'+(it.drink.kind==='tea'?it.drink.lvl:it.drink.id),()=>glassPix(it.drink.kind==='tea'?TEA[it.drink.lvl].k:SHERB[it.drink.id].k));G.sprite({c,x:w.x+.5+w.dir*(.5-i*.08),y:1.02+i*.3,z:w.z+.6,s:.8,tilt:pitch*.5})})};
    walk(me,'me');waiters.forEach((w,i)=>walk(w,'w'+i));
    ready.forEach((it,i)=>G.sprite({c:G.cell('dp'+it.d.id,()=>dishPix(it.d.k,it.f.c[0],it.f.c[1])),x:3.4+(i%9)*.52,y:1.12+(i>8?.4:0),z:.85,s:.85,tilt:pitch*.6}));
    for(const tb of tables){if(tb.dirty)G.sprite({c:G.cell('dirty',()=>THING.dirty()),x:tb.x+tb.w/2,y:1,z:tb.z+.6,tilt:pitch*.6});const p=tb.party;if(p&&(p.state==='eat'||p.state==='pay'))p.orders.forEach((it,i)=>G.sprite({c:G.cell('dp'+it.d.id,()=>dishPix(it.d.k,it.f.c[0],it.f.c[1])),x:tb.x+tb.w/2+(i%2?.24:-.24)*(p.orders.length>1?1:0),y:.98+(i>1?.02:0),z:tb.z+(i>1?.25:.7),s:.6,tilt:pitch*.7}))}
    if(o.cat)G.sprite({c:G.cell('cat'+Math.floor(o.cat.k)%4,()=>catPix(Math.floor(o.cat.k)%4)),x:o.cat.x+.5,y:0,z:o.cat.z+.5,f:!o.cat.run,s:.9,tilt:pitch*.5});
    else if(S.furn.some(f=>f[0]==='cat')){const f=S.furn.find(f=>f[0]==='cat');G.sprite({c:G.cell('cat0',()=>catPix(0)),x:f[1]+.5,y:.12,z:f[2]+.5,s:.9,tilt:pitch*.5})}
    G.sprites();G.decals();
    for(const l of lamps.slice(0,8))G.glow(l[0],l[1],l[2],.8,[l[4],l[5],l[6]],.2);
    for(const c of cooks)if(c.item)for(let i=0;i<3;i++){const k=(T*.9+i/3)%1;G.glow(c.x+Math.sin(i*7+T)*.15,1.3+k,-1.3,.18+k*.25,[.8,.8,.85],.18*(1-k))}
    for(let i=0;i<3;i++){const k=(T*.5+i/3)%1;G.glow(10.5,1.9+k*.9,.5,.12+k*.2,[.9,.95,1],.2*(1-k))}
    G.glows();G.end({bloom:1.05,focus:.55,dof:.18,vig:.42});
    overlay()};
  /* what each table wants, drawn over the picture */
  let marks=[];
  const scr=(x,y,z)=>{const p=G.project(x,y,z);return[p[0]*innerWidth,p[1]*innerHeight]};
  function bubble(x,y,img,ring,job,big){const r=big?22:19;x=clamp(x,r+2,innerWidth-r-2);y=clamp(y,92,innerHeight-r-12);ox.fillStyle='#fbf4e2';ox.strokeStyle='#12233a';ox.lineWidth=2;ox.beginPath();ox.arc(x,y,r,0,7);ox.fill();ox.stroke();ox.beginPath();ox.moveTo(x-6,y+r-2);ox.lineTo(x,y+r+8);ox.lineTo(x+6,y+r-2);ox.fill();
    if(ring!=null){ox.strokeStyle=ring>.55?'#3aa85a':ring>.28?'#e09a20':'#d8402a';ox.lineWidth=4;ox.beginPath();ox.arc(x,y,r-1,-1.57,-1.57+6.283*clamp(ring,0,1));ox.stroke()}
    if(typeof img==='string'){ox.fillStyle='#7a2f22';ox.font='bold 20px system-ui';ox.textAlign='center';ox.textBaseline='middle';ox.fillText(img,x,y+1)}else{const k=Math.min(1.6,(r*1.6)/Math.max(img.width,img.height));ox.drawImage(img,x-img.width*k/2,y-img.height*k/2,img.width*k,img.height*k)}
    marks.push({x,y,r:r+9,job})}
  function overlay(){const dpr=ov.width/innerWidth;ox.setTransform(dpr,0,0,dpr,0,0);ox.clearRect(0,0,innerWidth,innerHeight);ox.imageSmoothingEnabled=false;marks=[];
    for(const tb of tables){const p=tb.party;const[x,y]=scr(tb.x+tb.w/2,1.9,tb.z+.5);const job=()=>goTable(tb);
      if(p){if(p.state==='order')bubble(x,y,'!',p.pat,job,1);else if(p.state==='wait'){const left=p.orders.filter(i=>i.st!=='served');if(left.length){const it=left[0];bubble(x,y,iconOf('d'+it.d.id,()=>dishPix(it.d.k,it.f.c[0],it.f.c[1])),p.pat,job);if(left.length>1){ox.fillStyle='#12233a';ox.font='bold 12px system-ui';ox.fillText('×'+left.length,x+20,y-14)}if(me.tray.some(i=>i.party===p))ring(x,y)}}
        else if(p.state==='drink'&&p.drink){const d=p.drink;bubble(x,y,iconOf('g'+(d.kind==='tea'?d.lvl:d.id),()=>glassPix(d.kind==='tea'?TEA[d.lvl].k:SHERB[d.id].k)),p.pat,()=>{if(me.tray.some(i=>i.party===p))goTable(tb);else goSamo()});if(me.tray.some(i=>i.party===p))ring(x,y)}else if(p.state==='pay')bubble(x,y,'◉',p.pat,job)}
      if(tb.dirty&&(!p||p.state==='leave'))bubble(x,y,'✦',null,job)}
    if(ready.length){const[x,y]=scr(5.5,2,.7);bubble(x,y,iconOf('d'+ready[0].d.id,()=>dishPix(ready[0].d.k,ready[0].f.c[0],ready[0].f.c[1])),null,goCounter,1);ox.fillStyle='#12233a';ox.font='bold 12px system-ui';ox.fillText('×'+ready.length,x+22,y-14)}
    if(o.cat&&!o.cat.run){const[x,y]=scr(o.cat.x+.5,1.2,o.cat.z+.5);bubble(x,y,iconOf('cat',()=>catPix(0)),null,()=>order({kind:'cat',spots:[[clamp(Math.round(o.cat.x),0,11),clamp(Math.round(o.cat.z)+1,0,8)]]}))}
    for(const c of cooks)if(c.item){const[x,y0]=scr(c.x,2.15,-1),y=Math.max(innerWidth>innerHeight?68:118,y0);ox.fillStyle='#0008';ox.fillRect(x-17,y,34,5);ox.fillStyle='#ffd56a';ox.fillRect(x-17,y,34*(1-c.left/c.total),5);
      /* the seasoning bar: tap while the salt is on the green */
      if(!c.item.seasoned){const w=Math.min(86,innerWidth/4.6),bx=clamp(x-w/2,4,innerWidth-w-4),by=y-22,m=Math.abs((o.T*1.15+c.x)%2-1);ox.fillStyle='#06121ee0';ox.fillRect(bx-3,by-3,w+6,18);ox.fillStyle='#5ac86a';ox.fillRect(bx+c.zone*w,by,w*.24,12);ox.fillStyle='#fff';ox.fillRect(bx+m*w-2,by-2,4,16);marks.push({x:bx+w/2,y:by+6,r:w/2,h:18,job:()=>season(c,m)})}}
    const[mx,my]=scr(me.x+.5,0,me.z+.5);ox.strokeStyle='#ffd56a';ox.lineWidth=2;ox.beginPath();ox.ellipse(mx,my,15,6,0,0,7);ox.stroke();
    for(const f of o.parts){const[x,y]=scr(f.x,2.2,f.z);ox.globalAlpha=Math.min(1,f.t*1.5);ox.font='bold 17px system-ui';ox.textAlign='center';ox.strokeStyle='#000a';ox.lineWidth=3;ox.strokeText(f.text,x,y-(1.4-f.t)*30);ox.fillStyle=f.c;ox.fillText(f.text,x,y-(1.4-f.t)*30);ox.globalAlpha=1}}
  function ring(x,y){ox.strokeStyle='#ffd56a';ox.lineWidth=3;ox.beginPath();ox.arc(x,y,25+Math.sin(o.T*7)*2,0,7);ox.stroke()}
  o.tap=(px,py)=>{if(o.over||o.tea)return;let best=null,bd=1e9;for(const m of marks){const d=m.h?(Math.abs(px-m.x)<m.r+6&&Math.abs(py-m.y)<m.h?Math.abs(px-m.x)*.3:1e9):Math.hypot(px-m.x,py-m.y);if((m.h?d<1e9:d<m.r+6)&&d<bd){bd=d;best=m}}if(best){best.job();return}
    const p=G.onPlane(px/innerWidth,py/innerHeight,[0,1,0],.7),x=p[0],z=p[2];
    if(x>2.6&&x<8.4&&z<1.3){goCounter();return}if(x>9.4&&z<1.4){goSamo();return}
    for(const tb of tables)if(x>tb.x-1.1&&x<tb.x+tb.w+1.1&&z>tb.z-.8&&z<tb.z+1.6){goTable(tb);return}
    const cx=clamp(Math.floor(x),0,11),cz=clamp(Math.floor(z),0,8);if(free(cx,cz)&&!me.job){me.q.length=0;me.path=path([me.x,me.z],[[cx,cz]])}};
  o.hide=()=>{hud.hidden=true;G.drop(room.mesh)};
  buildNightHud(o);
  if(kind)toast(NIGHTS[kind].n+': '+NIGHTS[kind].d,4200);
  if(!canCook().length)toast(t('Nothing to cook: the guests get tea','Pişirecek bir şey yok: misafire çay'),4000);
  return o}
function buildNightHud(o){hud.hidden=false;hud.innerHTML='<div class="top"><div class="chip" id="hCoin"></div><div class="goals" id="hGoals"></div><div class="chip" id="hGuests"></div><button class="sq" data-h="pause">⏸</button></div><div class="acts" style="width:auto;height:auto"><button class="btn" data-h="closeup" hidden id="hClose">'+t('Close for tonight','Bu akşamlık kapat')+'</button></div>'}
let hudN=0;
function hudNight(o){const now=performance.now();if(now-hudN<150)return;hudN=now;if(!$('hCoin'))return;$('hCoin').innerHTML='<b>'+S.coin+'</b> ◉';$('hGuests').innerHTML=t('Guests ','Misafir ')+o.arrived+'/'+o.total+'<br><small>★'+stars()+'</small>';const gh=goalsHTML();if(gh!==o.goalKey){o.goalKey=gh;$('hGoals').innerHTML=gh}
  $('hClose').hidden=!(S.menu.every(id=>servings(DI[id])<1)&&o.parties.every(p=>p.state==='leave'))}
