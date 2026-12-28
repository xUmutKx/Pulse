/* Lüfer: the day. A side view of the sea: swim, spear, net, photograph, gather; the great ones come from giants.js. */
let SC=null; /* the scene on the screen: {update(dt), draw(T), tap(px,py), hide()} */
const col=h=>hex(h),dim=(h,k)=>hex(h).map(v=>v*k);
const PHI=(i,k=1)=>{const x=Math.sin(i*127.1+k*311.7)*43758.5453;return x-Math.floor(x)};
const FL=['grass','kelp','fan','tube','anem','brain','lamp','musselb','sponge'];
const floraCell=(kind,sp,v)=>G.cell('fl'+kind+sp+v,()=>{const s=SPOTS[sp],r=rng(v*97+FL.indexOf(kind)*13+sp);const c=kind==='grass'||kind==='kelp'?s.fc[0]:kind==='fan'||kind==='anem'?s.fc[1]:s.fc[2];return FLORA[kind](r,c)});
const fishCell=(f,k)=>G.cell('f'+f.id+k,()=>fishPix(f,k));

function seaWorld(sp){
  const s=SPOTS[sp],W=s.W,D=s.D;
  const floor=x=>{const k=smooth(x/W/.72),base=-(D*(.3+.66*k));return base+Math.sin(x*.19+sp)*1.6+Math.sin(x*.47+sp*3)*.9};
  const m=new Mesh(),rocks=[],flora=[],lampsAt=[];
  const rc=col(s.rock[0]),rc2=col(s.rock[1]),sd=col(s.sand);
  /* the bed: a strip from the front to far back */
  const Z=[4.5,1.4,-1.8,-6,-11,-17],ZH=[-2.4,0,0,.4,1.8,5];
  for(let x=-10;x<W+10;x+=2)for(let j=0;j<Z.length-1;j++){const h=(xx,jj)=>floor(clamp(xx,0,W))+ZH[jj]+(jj>2?(PHI(Math.round(xx),jj)-.3)*2.4:(PHI(Math.round(xx),jj)-.5)*.25);
    const c=j>2?rc2:mixc(sd,rc,PHI(Math.round(x/4),j)*.45);
    m.quad([x,h(x,j),Z[j]],[x+2,h(x+2,j),Z[j]],[x+2,h(x+2,j+1),Z[j+1]],[x,h(x,j+1),Z[j+1]],c,j>2?10+(j-2)*.18:0)}
  for(let x=-10;x<W+10;x+=2)m.quad([x,floor(clamp(x,0,W))-40,4.5],[x+2,floor(clamp(x+2,0,W))-40,4.5],[x+2,floor(clamp(x+2,0,W))-2.4,4.5],[x,floor(clamp(x,0,W))-2.4,4.5],rc2,0);
  /* rocks behind and a few in the way */
  for(let i=0;i<Math.round(W*.8);i++){const x=PHI(i,1)*W,back=PHI(i,2)<.8,z=back?-2.6-PHI(i,3)*9:2.6+PHI(i,3)*1.4,r=back?.6+PHI(i,4)*2.6:.3+PHI(i,4)*.5;m.ball(x,floor(x)+(back?r*.2:-r*.3),z,r*(1+PHI(i,5)),r*(.6+PHI(i,6)*.9),r,mixc(rc,rc2,PHI(i,7)),back?10+clamp((-z-3)/12,0,.7):0,7,.22,i)}
  for(let i=0;i<Math.round(W/14);i++){const x=14+i*13+PHI(i,9)*5,r=1+PHI(i,10)*1.2;if(x>W-22)continue;rocks.push({x,y:floor(x)+r*.5,r});m.ball(x,floor(x)+r*.4,0,r*1.1,r,r*.9,rc,0,9,.2,i+5)}
  /* the two walls */
  for(const[x0,dir]of[[-3.4,1],[W+3.4,-1]])for(let y=-D-2;y<-1;y+=2.6){const i=Math.round(-y*3+x0);m.ball(x0+PHI(i,2)*dir*1.2,y,-1.5,3.6,2.4,4,mixc(rc,rc2,PHI(i,3)),0,8,.2,i)}
  /* what each place has of its own */
  if(s.ship){for(const[bx,sc,rz]of[[W*.34,1,.12],[W*.7,1.25,-.09]]){const y=floor(bx)-.6;m.at(bx,y,-4.2,0,sc,rz);const hull=col(0x6a3a30),white=col(0xc8c4b4),dark=col(0x1c2430);m.bx(0,0,0,13,2.6,3.6,hull);m.bx(-.4,2.6,0,11,1.7,3.2,white);m.bx(1.2,4.3,0,5,1.5,2.8,white);m.bx(1.6,5.8,0,2.6,.3,3,hull);m.cy(-3,4.3,0,.6,2.6,col(0xd8a02a),1);m.cy(-3,6.9,0,.62,.5,dark,1);for(let i=-5;i<5;i++)m.bx(i*1.05,3.1,1.62,.55,.6,.04,dark,1);for(let i=-1;i<3;i++)m.bx(i*1.1+.4,4.7,1.42,.7,.7,.04,dark,1);m.beam([-6.5,2.6,1.8],[6.5,2.6,1.8],.12,white);m.off()}}
  if(s.city){const st=col(0x8a948a),gold=col(0xc8a04a),roof=col(0xa8503a);for(let i=0;i<Math.round(W/9);i++){const x=5+i*9+PHI(i,21)*3,y=floor(x)-.5,z=-4-PHI(i,22)*5,h=3+PHI(i,23)*5;if(PHI(i,24)<.45){m.cy(x,y,z,.7,h,st,0,9,.6);m.bx(x,y+h,z,2,.45,2,st)}else{m.bx(x,y,z,4,h*.7,2.4,mixc(st,rc,.4),6);m.bx(x,y+h*.7,z,4.6,.35,3,roof,7);for(const dx of[-1,1]){m.bx(x+dx,y+h*.28,z+1.22,.8,1.2,.05,col(s.city>1?0x5a78c8:0xffc86a),2)}lampsAt.push([x-1,y+h*.35,z+2,6,.9,.62,.24])}}
      if(s.city>1){const x=W*.55,y=floor(x)+7;m.lathe(x,y,-10,[[5.4,0],[4.6,.7],[3.4,2.4],[2.8,5.4],[1.6,7],[.1,7.5]],gold,0,14);m.beam([x,y+7,-10],[x,y+16,-10],.4,rc2);lampsAt.push([x,y+1,-6,12,1,.8,.4])}
      for(let i=0;i<26;i++){const x=W*.18+i*1.5,y=floor(x)+i*.0;m.bx(x,y-1,-2.6,1.5,1+((i%13)*.22),1.2,st,6)}}
  if(s.cave){for(let i=0;i<Math.round(W*.6);i++){const x=PHI(i,31)*W,z=-3-PHI(i,32)*7;const base=floor(x)+9+PHI(i,33)*D*.6;if(base<-6)m.cy(x,base,z,.05,3+PHI(i,34)*4,mixc(rc,rc2,.5),0,6,.9,0)}}
  if(sp===0){const wood=col(0x6a4a30);for(let i=0;i<9;i++){const x=3+i*4.4;m.cy(x,floor(x)-1,-3-(i%2)*2.4,.32,-floor(x)+2,wood,5,8)}m.bx(20,.5,-3,40,.4,4,wood,5)}
  /* weeds */
  for(let i=0;i<Math.round(W*2.1);i++){const x=PHI(i,41)*W,front=PHI(i,42)<.14,z=front?2+PHI(i,43)*1.8:-1-PHI(i,43)*6,kind=s.flora[PHI(i,44)*s.flora.length|0],v=PHI(i,45)*3|0;const c=floraCell(kind,sp,v),sc=(.8+PHI(i,46)*.7)*(front?.75:1);flora.push({c,x,y:floor(x)-.1+(z<-5?.5:0),z,s:sc,w:kind==='kelp'||kind==='grass'?1:kind==='anem'?.4:0,t:front?[.5,.55,.62,1]:[1,1,1,1],f:PHI(i,47)<.5});if(kind==='lamp'&&!front&&PHI(i,48)<.5)lampsAt.push([x,floor(x)+1.4,z+.6,4.5,.4,.85,.8])}
  for(const f of flora){f.y+=(f.c.h-f.c.ay)/G.PU*f.s}
  return{s,sp,W,D,floor,mesh:G.mesh(m),still:G.still(flora),rocks,lampsAt}}

/* ---------- the dive itself ---------- */
function Dive(sp){
  G.atlasReset();A.music(sp>3?'dive2':sp>1?'dive1':'dive0');A.ambient('sea');A.play('splash');
  const w=seaWorld(sp),s=w.s,W=w.W,D=w.D,floor=w.floor,zone=sp+1;
  const me={x:6,y:-1.2,vx:0,vy:0,dir:1,k:0,hurt:0,inv:0};
  const o={w,sp,me,air:gear('tank'),airMax:gear('tank'),catch:[],kg:0,T:0,fish:[],loot:[],parts:[],spear:null,hook:null,netT:0,net:null,flash:0,shake:0,cool:0,aim:null,done:0,giant:null,over:false,mats:{},coin:0,photos:0,tablets:0};
  const limit=gear('suit');
  /* ---- who lives here ---- */
  const species=FISH.filter(f=>f.z===zone);
  const wanted=new Set();stepGoals().forEach(g=>{if(g[0]==='fish'&&g[1]!=='*')wanted.add(g[1]);if(g[0]==='dish'&&g[1]!=='*'){const d=DI[g[1]];FISH.forEach(f=>{if(f.z===zone&&fits(d,f))wanted.add(f.id)})}});
  const bandOf=(f,i)=>{if(f.pr>=100||f.hp>=6)return .55+PHI(i,51)*.38;if(f.hp>=3)return .35+PHI(i,52)*.5;return .1+PHI(i,53)*.65};
  function spawn(f,i,near){let x,n=0;do{x=rnd(10,W-5);n++}while(n<20&&Math.abs(x-me.x)<(near?4:13));
    const lowest=floor(x)+.8;let y=Math.max(lowest,lerp(-2,lowest,bandOf(f,i))+rnd(-1.5,1.5));
    if(f.beh==='bottom'||f.beh==='still'||f.beh==='crawl')y=floor(x)+Math.max(.35,f.l*f.h/G.PU*.45);
    if(f.beh==='lurk')y=floor(x)+rnd(.7,2.4);
    y=Math.min(y,-1.6);return{f,i,x,y,hx:x,hy:y,z:rnd(-.5,.25),vx:(Math.random()<.5?-1:1)*rnd(.4,1),vy:0,t:rnd(0,9),st:'live',cd:0}}
  species.forEach((f,i)=>{let n=f.beh==='school'?9:f.beh==='still'||f.beh==='crawl'?4:f.hp>=8?1:f.pr===0?2:3;if(wanted.has(f.id))n+=f.beh==='school'?3:2;if((S.news==='fog'||S.news==='school')&&f.beh==='school')n+=3;
    if(f.beh==='school'){const lead=spawn(f,i,true);for(let j=0;j<n;j++){const q=spawn(f,i,true);q.x=lead.x+rnd(-2.2,2.2);q.y=Math.min(-1.2,Math.max(floor(q.x)+.6,lead.y+rnd(-1.2,1.2)));q.hx=lead.x+(q.x-lead.x);q.hy=q.y;q.vx=lead.vx*rnd(.9,1.1);o.fish.push(q)}}else for(let j=0;j<n;j++)o.fish.push(spawn(f,i,true))});
  /* ---- things to find ---- */
  const put=(kind,x,dy,more)=>{const q={kind,x,y:floor(x)+dy,z:-.3,...more};o.loot.push(q);return q};
  for(let i=0;i<4+Math.min(sp,3);i++){const x=12+(W-22)*(i+PHI(i+S.day,61))/(4+Math.min(sp,3));put('chest',x,.55,{open:0})}
  for(let i=1;i<=2+(sp>1?1:0);i++){const x=W*i/(3+(sp>1?1:0))+rnd(-3,3);o.loot.push({kind:'air',x,y:Math.max(floor(x)+1.6,-D*.45+rnd(-4,4)),z:-.2})}
  for(let i=0;i<6;i++){const x=rnd(8,W-8);put('weed',x,.5,{})}
  const tabGoal=stepGoals().find(g=>g[0]==='tab'&&g[1]===sp);
  if(tabGoal)for(let n=S.tabs[sp];n<3;n++){const x=W*[.28,.55,.82][n];put('tablet',x,.65,{n})}
  if(giantWanted(sp))o.giant=makeGiant(s.giant,o);
  /* ---- the camera of the view ---- */
  const cam={fov:.62,eye:[6,-3,16],at:[6,-3,0],near:1,far:140};let cx=me.x,cy=-3.5,dist=16,vw=10,vh=10;
  function frame(dt){const as=G.W/G.H,want=o.giant&&o.giant.on?1.45:1;const hh=Math.max(as<1?8.2*want:5.4*want,7.4*want/as);const d=hh/Math.tan(cam.fov/2);dist=lerp(dist,d,Math.min(1,dt*3));vh=dist*Math.tan(cam.fov/2);vw=vh*as;
    let tx=me.x+me.dir*1.6,ty=me.y-.6;if(o.giant&&o.giant.on){tx=(tx+o.giant.cx)/2;ty=(ty+o.giant.cy)/2;tx=clamp(tx,me.x-vw*.7,me.x+vw*.7);ty=clamp(ty,me.y-vh*.7,me.y+vh*.7)}
    tx=clamp(tx,vw-2.5,W-vw+2.5);if(2*vw>W+5)tx=W/2;ty=Math.min(ty,2.6-vh);ty=Math.max(ty,-D-1+vh*.6);
    cx=lerp(cx,tx,Math.min(1,dt*4));cy=lerp(cy,ty,Math.min(1,dt*4));const sh=o.shake>0?Math.sin(o.T*60)*o.shake*.3:0;cam.eye=[cx+sh,cy,dist];cam.at=[cx+sh,cy,0]}
  frame(9);dist=(Math.max(G.W<G.H?8.2:5.4,7.4/(G.W/G.H)))/Math.tan(cam.fov/2);
  /* ---- catching ---- */
  const cap=()=>gear('bag');
  const roomFor=f=>!o.catch.length||o.kg+f.kg<=cap();
  function take(q,how){const f=q.f;if(!roomFor(f)){toast(t('The bag is full','Torba dolu'));return false}q.st='gone';q.cd=14;o.catch.push(f.id);o.kg+=f.kg;A.play('got');const fresh=!S.book[f.id];S.book[f.id]=(S.book[f.id]||0)+1;S.stats.caught++;bump('fish',f.id);
    toast((fresh?t('New: ','Yeni: '):'')+f.n+' · '+(f.kg<1?Math.round(f.kg*1000)+' g':f.kg+' kg'));o.parts.push({x:q.x,y:q.y,t:.6,kind:'got',f});return true}
  o.hurt=(n,why)=>{if(me.inv>0||o.over)return;me.inv=1.1;me.hurt=.5;o.air=Math.max(0,o.air-n);o.shake=.5;A.play('hurt');if(why)toast(why)};
  const gunDmg=()=>gear('gun');
  function fire(tx,ty){if(o.over||o.cool>0||o.spear||o.hook)return;const ox0=me.x+me.dir*.8,oy=me.y-.05;if(tx==null){let best=null,bd=1e9;for(const q of o.fish){if(q.st!=='live'||q.f.pr===0)continue;const dx=(q.x-ox0)*me.dir,dy=q.y-oy,d=Math.hypot(dx,dy);if(dx>-.3&&d<8.5&&Math.abs(dy)<dx*1.3+1&&d-(wanted.has(q.f.id)?2.5:0)<bd){bd=d-(wanted.has(q.f.id)?2.5:0);best=q}}
      const g=o.giant&&o.giant.on&&o.giant.target&&o.giant.target();if(g&&Math.hypot(g[0]-ox0,g[1]-oy)<10){tx=g[0];ty=g[1]}else if(best){const lead=Math.hypot(best.x-ox0,best.y-oy)/19;tx=best.x+best.vx*lead;ty=best.y+best.vy*lead}else{tx=ox0+me.dir*6;ty=oy}}
    const a=Math.atan2(ty-oy,tx-ox0);me.dir=Math.cos(a)>=0?1:-1;o.aim={a,t:.35};o.spear={x:ox0,y:oy,vx:Math.cos(a)*19,vy:Math.sin(a)*19,d:0,a,back:0};o.cool=.55;A.play('shot')}
  function netThrow(){if(o.over||o.netT>0||o.hook)return;const R=gear('net');const x=me.x+me.dir*R*.9,y=me.y;o.netT=3.2;o.net={x,y,t:.7,R};A.play('net');let n=0;for(const q of o.fish){if(q.st!=='live'||q.f.hp>1||q.f.pr===0||q.f.kg>1.4)continue;if(Math.hypot(q.x-x,q.y-y)<R+.2&&n<8){if(!take(q,'net'))break;n++}}if(!n)A.play('miss')}
  function photo(){if(o.over||o.cool>0)return;o.cool=.6;o.flash=.55;A.play('cam');if(o.giant&&o.giant.on&&o.giant.snap&&o.giant.snap())return;
    let best=null,bs=-1;for(const q of o.fish){if(q.st==='gone')continue;const dx=q.x-me.x,dy=q.y-me.y,d=Math.hypot(dx,dy);if(d>6.5||dx*me.dir<-1)continue;const sc=(S.photo[q.f.id]?0:100)+(S.wish===q.f.id?200:0)-d;if(sc>bs){bs=sc;best=q}}
    if(!best){toast(t('Nothing in the frame','Karede bir şey yok'));return}const f=best.f,isNew=!S.photo[f.id],wish=S.wish===f.id;
    if(isNew||wish){S.photo[f.id]=1;const pay=15+Math.round(f.pr*.25)+(wish?60:0);o.coin+=pay;o.photos++;bump('shot',f.id);if(wish){S.wish=null;toast(t('Feride’s wish! +','Feride’nin isteği! +')+pay+' ◉')}else toast(t('For the album: ','Albüme: ')+f.n+' +'+pay+' ◉')}else toast(f.n+t(' is already in the album',' zaten albümde'))}
  o.fire=fire;o.netThrow=netThrow;o.photo=photo;
  /* ---- going up ---- */
  function finish(lost){if(o.done)return;o.done=1;o.over=true;let list=o.catch;if(lost)list=list.filter((_,i)=>i%2===0);
    for(const id of list){const f=FI[id];S.stock[id]=Math.min(99,(S.stock[id]||0)+portions(f))}
    if(!lost){S.coin+=o.coin;for(const k in o.mats)S.mats[k]+=o.mats[k]}else S.coin+=o.coin;
    S.phase='evening';bump('spot',sp);save();diveEnd(o,list,lost)}
  o.surface=()=>finish(false);
  /* ---- every frame ---- */
  o.update=dt=>{if(o.over){o.T+=dt;return}o.T+=dt;const T=o.T;
    /* the captain */
    let ix=INPUT.x,iy=INPUT.y;const sp0=gear('fins')*(o.hook?.45:1);const k=Math.min(1,dt*5);me.vx=lerp(me.vx,ix*sp0,k);me.vy=lerp(me.vy,iy*sp0*.85,k);
    let cur=0;if(s.cur)cur=Math.sin(T*.23)*1.6*smooth((-me.y-8)/12);
    me.x+=(me.vx+cur)*dt;me.y+=me.vy*dt;if(Math.abs(me.vx)>.4&&!o.aim)me.dir=me.vx>0?1:-1;me.k+=dt*(2.5+Math.hypot(me.vx,me.vy)*1.6);
    for(const r of w.rocks){const dx=me.x-r.x,dy=me.y-r.y,d=Math.hypot(dx,dy),m=r.r+.55;if(d<m&&d>0){me.x=r.x+dx/d*m;me.y=r.y+dy/d*m}}
    me.x=clamp(me.x,1,W-1);me.y=clamp(me.y,floor(me.x)+.65,-.55);me.inv=Math.max(0,me.inv-dt);me.hurt=Math.max(0,me.hurt-dt);
    const depth=s.base-me.y,deep=depth>limit;if(deep&&Math.floor(T/3)!==Math.floor((T-dt)/3))toast(t('Too deep for this suit!','Bu elbise için çok derin!'));
    const air0=o.air;o.air-=dt*(1+depth/900)*(deep?4:1)*(me.y>-1?0:1);if(me.y>-1)o.air=Math.min(o.airMax,o.air+dt*12);
    if(air0>15&&o.air<=15){toast(t('Air is low','Hava azaldı'));A.play('no')}
    if(o.air<=0){o.air=0;toast(t('Out of air! Nur pulls the rope.','Hava bitti! Nur halatı çekiyor.'));finish(true);return}
    if(Math.random()<dt*3)o.parts.push({kind:'bub',x:me.x+me.dir*.9,y:me.y+.2,t:rnd(1,2.4),r:rnd(.04,.11)});
    o.cool=Math.max(0,o.cool-dt);o.netT=Math.max(0,o.netT-dt);o.shake=Math.max(0,o.shake-dt*2);o.flash=Math.max(0,o.flash-dt*2.2);if(o.aim&&(o.aim.t-=dt)<=0&&!o.spear&&!o.hook)o.aim=null;if(o.net&&(o.net.t-=dt)<=0)o.net=null;
    /* the fish */
    for(const q of o.fish){const f=q.f;if(q.st==='gone'){if((q.cd-=dt)<=0){const n=spawn(f,q.i);if(Math.hypot(n.x-me.x,n.y-me.y)>14)Object.assign(q,n);else q.cd=3}continue}if(q.st==='hooked')continue;
      if(Math.abs(q.x-me.x)>26){continue}
      q.t+=dt;q.cd-=dt;const dx=q.x-me.x,dy=q.y-me.y,d=Math.hypot(dx,dy)||1;const speed=({school:1.5,wander:1,bottom:.6,still:0,crawl:.45,lurk:.25,hunt:1.9,shy:1.1,drift:.3,float:.5}[f.beh]||1);
      if(f.beh==='still'){continue}
      if(f.beh==='crawl'){q.x+=Math.sign(q.vx)*speed*dt*(Math.sin(q.t*1.7)>-.3?1:0);if(Math.abs(q.x-q.hx)>3)q.vx=q.hx-q.x;q.y=floor(q.x)+Math.max(.35,f.l*f.h/G.PU*.45);continue}
      let ax=(q.vx>0?1:-1)*speed,ay=Math.sin(q.t*1.3+q.hx)*.35*speed;
      if(Math.abs(q.x-q.hx)>(f.beh==='lurk'?1.6:f.beh==='hunt'?9:5))ax=Math.sign(q.hx-q.x)*speed;
      if(Math.abs(q.y-q.hy)>1.6)ay+=Math.sign(q.hy-q.y)*.5;
      if((f.beh==='shy'&&d<4)||(f.beh==='school'&&d<2.2)||(f.beh==='wander'&&d<1.8)){ax=dx/d*3.2;ay=dy/d*2}
      if(q.scare>0){q.scare-=dt;ax=Math.sign(dx)*5;ay=dy/d*3}
      if(f.beh==='hunt'&&f.hp>=8&&d<4.5&&q.cd<=0&&f.pr>0){ax=-dx/d*3.6;ay=-dy/d*3.6;if(d<1.1){o.hurt(7,f.n+'!');q.cd=6;q.scare=1.6}}
      if((f.id==='murana'||f.id==='iskorpit'||f.id==='trakonya'||f.id==='migri')&&d<1.15&&q.cd<=0){o.hurt(6,f.n+t(' bites',' ısırdı'));q.cd=4;q.scare=1}
      if(f.f==='jelly'){ax*=.4;ay=Math.sin(q.t*1.8)*.5;if(d<1&&q.cd<=0){o.hurt(5,f.n+t(' stings',' yaktı'));q.cd=3}}
      q.vx=lerp(q.vx,ax,Math.min(1,dt*2.5));q.vy=lerp(q.vy,ay,Math.min(1,dt*2.5));q.x+=q.vx*dt;q.y+=q.vy*dt;
      if(q.x<3||q.x>W-3){q.x=clamp(q.x,3,W-3);q.vx=-q.vx;q.hx=q.x+Math.sign(q.vx)*2}
      const lo=floor(q.x)+.45;if(q.y<lo){q.y=lo;q.vy=Math.abs(q.vy)*.5}if(q.y>-1){q.y=-1;q.vy=-Math.abs(q.vy)*.5}}
    /* the harpoon */
    const sr=o.spear;if(sr){if(!sr.back){const stepx=sr.vx*dt,stepy=sr.vy*dt;sr.x+=stepx;sr.y+=stepy;sr.d+=Math.hypot(stepx,stepy);
        if(o.giant&&o.giant.on&&o.giant.shot&&o.giant.shot(sr.x,sr.y))sr.back=1;
        if(!sr.back)for(const q of o.fish){if(q.st!=='live')continue;const f=q.f,r=Math.max(.34,f.l/G.PU*.36);if(Math.abs(q.x-sr.x)>r+.3||Math.hypot(q.x-sr.x,(q.y-sr.y)*(f.h<.3?1.7:1.1))>r+.12)continue;
          if(f.pr===0){toast(f.n+t(' is protected: photograph it',' korumada: fotoğrafını çek'));q.scare=1.5;sr.back=1;break}
          if(!roomFor(f)){toast(t('The bag is full','Torba dolu'));sr.back=1;break}
          if(gunDmg()>=f.hp){take(q,'spear');sr.back=1;A.play('hit')}else{q.st='hooked';o.hook={q,ten:.25,pr:0,surge:0,next:rnd(.5,1.2),power:f.hp/gunDmg()};o.spear=null;A.play('hit');toast(t('Hold REEL, let go when it pulls','SAR’ı tut, çekince bırak'))}break}
        if(sr.d>8.5||sr.y>0||sr.y<floor(sr.x))sr.back=1}
      else{const dx=me.x-sr.x,dy=me.y-sr.y,d=Math.hypot(dx,dy);if(d<1)o.spear=null;else{sr.x+=dx/d*24*dt;sr.y+=dy/d*24*dt}}}
    const h=o.hook;if(h){const q=h.q,f=q.f;h.next-=dt;if(h.next<=0){h.surge=h.surge>0?0:rnd(.5,1.1);h.next=h.surge||rnd(.8,1.7);if(h.surge){q.vx=rnd(-3,3);q.vy=rnd(-1.6,1.6);A.play('strain')}}
      q.x+=q.vx*dt*(h.surge?1:.4);q.y+=q.vy*dt*(h.surge?1:.4);q.vx+=Math.sin(o.T*7)*dt*3;const dx=me.x-q.x,dy=me.y-q.y,d=Math.hypot(dx,dy)||1;if(d>5.5){q.x+=dx/d*(d-5.5);q.y+=dy/d*(d-5.5)}q.y=clamp(q.y,floor(q.x)+.4,-1);q.x=clamp(q.x,2,W-2);
      const reeling=INPUT.reel;const rate=.62/Math.pow(h.power,.55);if(reeling){h.pr+=dt*rate*(h.surge?.3:1);h.ten+=dt*(h.surge?1.15:.16)*Math.min(1.7,.7+h.power*.2);if(!h.surge&&d>1.6){q.x+=dx/d*dt*1.4;q.y+=dy/d*dt*1.4}}else{h.ten-=dt*.85;h.pr=Math.max(0,h.pr-dt*(h.surge?.1:.025))}h.ten=Math.max(0,h.ten);
      if(h.ten>=1){toast(t('The line snapped','Misina koptu'));q.st='live';q.scare=3;o.hook=null;A.play('no')}else if(h.pr>=1){o.hook=null;q.st='live';take(q,'spear')||(q.scare=2)}}
    /* gathering */
    for(const l of o.loot){if(l.got)continue;if(Math.abs(l.x-me.x)>1.5||Math.abs(l.y-me.y)>1.4)continue;
      if(l.kind==='chest'){if(l.open)continue;l.open=1;A.play('chest');const r=Math.random(),give=(k,n)=>{o.mats[k]=(o.mats[k]||0)+n;toast('+'+n+' '+MATS[k])};const coins=Math.round(rnd(20,45)*(1+sp*.6));o.coin+=coins;toast('+'+coins+' ◉');give(pick(['brass','rope','cloth','brass','cloth','plank']),1+(Math.random()<.4?1:0));if(r<.12+sp*.02)give('pearl',1);if(r>.6)give(pick(['rope','cloth','brass']),1)}
      else if(l.kind==='air'){if(o.air>o.airMax-8)continue;l.got=1;o.air=Math.min(o.airMax,o.air+o.airMax*.4);A.play('air');toast(t('Air!','Hava!'))}
      else if(l.kind==='weed'){l.got=1;o.mats.weed=(o.mats.weed||0)+1;A.play('got');toast('+1 '+MATS.weed)}
      else if(l.kind==='tablet'){l.got=1;const n=S.tabs[sp];S.tabs[sp]=Math.min(3,n+1);A.play('chest');save();INPUT.clear();talk([['tablet','calm',TABLETS[sp][n]]])}}
    if(o.giant){o.giant.update(dt);if(o.giant.done&&!o.over){S.giants[o.giant.id]=1;bump('giant',o.giant.id);o.coin+=200+sp*150;o.mats.pearl=(o.mats.pearl||0)+2;save();o.giant=null;A.music(sp>3?'dive2':sp>1?'dive1':'dive0');A.play('up');toast(t('Calmed! The bell is yours.','Yatıştı! Çan senin.'));o.belled=1}}
    for(const p of o.parts){p.t-=dt;if(p.kind==='bub'){p.y+=dt*1.6;p.x+=Math.sin(p.t*7)*dt*.3}else p.y+=dt*1.2}o.parts=o.parts.filter(p=>p.t>0&&p.y<0);
    frame(dt);hudDive(o)};
  /* ---- drawing ---- */
  o.draw=()=>{const T=o.T,depthNow=-me.y/D;const lamps=[];const dark=s.dark;
    lamps.push([me.x+me.dir*.6,me.y+.3,1.4,gear('lamp')*(dark?.75:.45),dark?.95:.3,dark?.82:.28,dark?.55:.22]);
    const near=w.lampsAt.filter(l=>Math.abs(l[0]-cx)<vw+4).sort((a,b)=>Math.abs(a[0]-me.x)-Math.abs(b[0]-me.x)).slice(0,o.giant&&o.giant.on?3:6);lamps.push(...near);
    if(o.giant&&o.giant.on&&o.giant.lights)lamps.push(...o.giant.lights());
    const env={T,sea:1,W0:col(s.pal[0]),W1:col(s.pal[1]),W2:col(s.pal[2]),depthK:1/(D*(1.5-sp*.06)),fogD:s.fog,planeD:dist-1,ambU:s.amb.map(v=>v+(dark?.07:0)),ambD:s.amb.map(v=>v*.55+(dark?.04:0)),sunC:s.sun.map(v=>v*.68),sunD:V3.norm([.3,1,.45]),lights:lamps.slice(0,8),spot:dark?{x:me.x+me.dir*.9,y:me.y,z:.4,r:gear('lamp')*1.5,d:V3.norm([me.dir,-.12,-.05]),c:[1,.92,.68]}:null,S0:col(0xd8b890),S1:col(0x4f86b0),sunX:.45,sunY:1.5,bgD:dist};
    G.begin(cam,env);G.draw(w.mesh);
    /* the surface */
    if(cy+vh>-4){const m=new Mesh();const x0=Math.floor((cx-vw-12)/6)*6;for(let x=x0;x<cx+vw+12;x+=6)for(let z=-60;z<8;z+=8.5)m.quad([x,0,z+8.5],[x+6,0,z+8.5],[x+6,0,z],[x,0,z],col(s.pal[0]),4);const g=G.mesh(m);G.draw(g,0,0,0,true);G.drop(g)}
    G.stills(w.still);
    for(const q of o.fish){if(q.st==='gone'||Math.abs(q.x-cx)>vw+4||Math.abs(q.y-cy)>vh+3)continue;const f=q.f,k=f.beh==='still'?0:Math.floor((q.t||0)*(q.st==='hooked'?14:f.beh==='hunt'||f.beh==='school'?8:5))%4;
      const tail=f.l>40?1:1;G.sprite({c:fishCell(f,k),x:q.x,y:q.y+(f.beh==='still'?0:0),z:q.z,f:q.vx<0&&f.f!=='jelly'&&f.f!=='shell'&&f.f!=='crab',s:tail,w:0,r:q.st==='hooked'?Math.sin(T*18)*.2:(f.f==='eel'||f.f==='long'?0:clamp(q.vy*(q.vx<0?-1:1)*.12,-.3,.3)),e:0,t:wanted.has(f.id)?[1.18,1.18,1.05,1]:[1,1,1,1]});
      if(dark&&(f.pt==='glow'||f.id==='fener'))G.glow(q.x,q.y,q.z+.2,f.l/G.PU*.8,[.35,.9,1],.35)}
    for(const l of o.loot){if(l.got||Math.abs(l.x-cx)>vw+4)continue;const bob=l.kind==='air'?Math.sin(T*2+l.x)*.18:0;const c=l.kind==='chest'?G.cell('chest'+l.open,()=>THING.chest(l.open)):G.cell(l.kind,()=>THING[l.kind]());const lift=(c.h-c.ay)/G.PU;G.sprite({c,x:l.x,y:l.y+bob+(l.kind==='air'?0:lift-.6),z:l.z,e:l.kind==='tablet'?.5:0,w:l.kind==='weed'?1:0});if(!(l.kind==='chest'&&l.open)&&l.kind!=='weed')G.glow(l.x,l.y+bob+.2,l.z+.3,.9,l.kind==='air'?[.4,1,.85]:[1,.82,.4],.22+.12*Math.sin(T*3+l.x))}
    /* him */
    const moving=Math.hypot(me.vx,me.vy)>.5,fr=Math.floor(me.k)%8;const suit=Math.min(5,S.gear.suit-1);
    const tilt=o.aim?0:clamp(me.vy*.14,-.55,.55)*me.dir;const blink=me.inv>0&&Math.floor(T*12)%2;
    if(!blink){G.sprite({c:G.cell('dv'+fr+(moving?'m':'i')+suit,()=>diver(fr,moving?'swim':'idle',null,suit)),x:me.x,y:me.y,z:.05,f:me.dir<0,r:tilt,s:.8,t:me.hurt>0?[1.6,.7,.7,1]:[1,1,1,1]});
      const a=o.hook?Math.atan2(o.hook.q.y-me.y,o.hook.q.x-me.x):o.aim?o.aim.a:(me.dir>0?-.18:Math.PI+.18);const fl=Math.cos(a)<0;G.sprite({c:G.cell('gun'+S.gear.gun+suit,()=>gunArm(S.gear.gun,suit)),x:me.x+me.dir*.55,y:me.y-.1,z:.1,f:fl,r:fl?a-Math.PI:a,s:.8})}
    if(o.giant)o.giant.draw(T);
    for(const q of o.parts)if(q.kind==='got')G.sprite({c:fishCell(q.f,0),x:q.x,y:q.y,z:.5,s:.6+q.t,t:[1.3,1.3,1.3,Math.min(1,q.t*2)]});
    G.sprites();
    const sr=o.spear;if(sr){G.line(me.x+me.dir*.8,me.y-.1,.1,sr.x,sr.y,.1,.035,[.85,.9,.95],.7);G.sprite({c:G.cell('harp',()=>THING.harpoon()),x:sr.x,y:sr.y,z:.12,r:sr.a});G.sprites()}
    if(o.hook){const q=o.hook.q,tn=o.hook.ten;G.line(me.x+me.dir*.9,me.y-.1,.2,q.x,q.y,.2,.04,[.9,.9-tn*.7,.9-tn*.75],.9)}
    if(o.net){const n=o.net,k=1-n.t/.7;G.sprite({c:G.cell('net',()=>THING.net()),x:n.x,y:n.y,z:.3,s:n.R*1.8*Math.min(1,.25+k*2),r:k,t:[1,1,1,Math.min(1,n.t*2.4)]});G.sprites()}
    G.decals();
    for(const p of o.parts)if(p.kind==='bub')G.bubble(p.x,p.y,.2,p.r,.7);
    for(let i=0;i<34;i++){const x=cx+((PHI(i,71)*2-1)*vw+Math.sin(T*.2+i)*.5),y=Math.min(-.2,cy+((PHI(i,72)*2-1)*vh+Math.sin(T*.31+i*2)*.4));G.glow(x,y,PHI(i,73)*3-2,.035,[.8,.95,1],.3)}
    if(!s.cave&&cy+vh>-22)for(let i=0;i<9;i++){const x=Math.floor((cx-vw)/7)*7+i*7+Math.sin(T*.3+i*2)*1.4;G.beam(x-3,-7,-3.5,.7+PHI(i,75),9,[.55,.75,.7],.11*(1-sp*.13)*(1+.4*Math.sin(T*.7+i)),-.34)}
    if(o.giant&&o.giant.glows)o.giant.glows(T);
    G.glows();
    G.end({bloom:dark?1.15:.45,focus:.5,dof:.55,warp:1,flash:o.flash,vig:dark?.75:.45});
    overlayDive(o,cam,cx,cy,vw,vh)};
  /* a tap on the sea: shoot there, or what the great one wants */
  o.tap=(px,py)=>{if(o.over)return;const p=G.onPlane(px/innerWidth,py/innerHeight,[0,0,1],0);if(o.giant&&o.giant.on&&o.giant.tap&&o.giant.tap(p[0],p[1]))return;fire(p[0],p[1])};
  o.hide=()=>{hud.hidden=true;G.drop(w.mesh);G.drop(w.still)};
  buildDiveHud(o);
  toast(s.n+' · '+t('depth ','derinlik ')+s.base+'–'+Math.round(s.base+D)+' m',3600);
  if(o.giant)toast(t('Something huge is moving far to the right','Sağda, derinde kocaman bir şey kıpırdıyor'),4200);
  return o}

function buildDiveHud(o){hud.hidden=false;hud.innerHTML='<div class="top"><div class="chip air"><span id="hAir"></span><i><s></s></i></div><div class="goals" id="hGoals"></div><div class="chip" id="hBag"></div><button class="sq" data-h="pause">⏸</button></div><div class="banner" id="hBan"></div><div class="tension" id="hTen" hidden><span>'+t('Line','Misina')+'</span><i><s></s></i><i><s></s></i></div><div class="acts"><button class="act big" data-h="fire"></button><button class="act a2" data-h="net"><span>'+thingImg('net')+'<br>'+t('Net','Ağ')+'</span></button><button class="act a3" data-h="photo"><span>📷<br>'+t('Photo','Foto')+'</span></button><button class="act a4" data-h="up"><span>▲<br>'+t('Surface','Yüzeye')+'</span></button></div>';o.hudKey=''}
let hudT=0;
function hudDive(o){const now=performance.now();if(now-hudT<90)return;hudT=now;const air=$('hAir');if(!air)return;const me=o.me,depth=Math.max(0,Math.round(o.w.s.base-me.y));
  air.textContent=t('Air ','Hava ')+Math.ceil(o.air)+' · '+depth+' m';const a=air.parentNode;a.classList.toggle('low',o.air<o.airMax*.2||depth>gear('suit'));a.querySelector('s').style.width=(o.air/o.airMax*100)+'%';
  $('hBag').innerHTML='<b>'+o.catch.length+'</b> '+t('fish','balık')+'<br><small>'+Math.round(o.kg)+'/'+gear('bag')+' kg</small>';
  const gh=goalsHTML();if(gh!==o.goalKey){o.goalKey=gh;$('hGoals').innerHTML=gh}
  const fb=hud.querySelector('[data-h=fire]'),mode=o.hook?'reel':'fire';if(o.hudKey!==mode){o.hudKey=mode;fb.innerHTML=mode==='reel'?'<span style="font-size:18px"><b>'+t('REEL','SAR')+'</b></span>':'<span>'+thingImg('harpoon',18)+'<br>'+t('Harpoon','Zıpkın')+'</span>';fb.classList.toggle('on',mode==='reel')}
  hud.querySelector('[data-h=net]').classList.toggle('off',o.netT>0);
  const tn=$('hTen');tn.hidden=!o.hook;if(o.hook){const b=tn.querySelectorAll('s');b[0].style.width=Math.min(100,o.hook.ten*100)+'%';b[0].style.background=o.hook.ten>.72?'#ff5a3a':o.hook.surge?'#ffb040':'#8fe08f';b[1].style.width=Math.min(100,o.hook.pr*100)+'%';b[1].style.background='#5fd0e8';tn.firstChild.textContent=o.hook.surge?t('It pulls! Let go','Çekiyor! Bırak'):t('Line / catch','Misina / av')}
  const ban=o.giant&&o.giant.on?o.giant.hint():'';if($('hBan').textContent!==ban)$('hBan').textContent=ban}
/* arrows at the edge toward what the step needs */
function overlayDive(o,cam,cx,cy,vw,vh){const dpr=ov.width/innerWidth;ox.setTransform(dpr,0,0,dpr,0,0);ox.clearRect(0,0,innerWidth,innerHeight);if(o.over)return;
  const marks=o.loot.filter(l=>l.kind==='tablet'&&!l.got).slice(0,1).map(l=>[l.x,l.y,'#ffd56a','▤']);if(o.giant&&!o.giant.on)marks.push([o.giant.cx,o.giant.cy,'#ff7a5a','!']);
  if(o.giant&&o.giant.on&&o.giant.marks)marks.push(...o.giant.marks());
  for(const[x,y,c,ch]of marks){const p=G.project(x,y,0);let px=p[0]*innerWidth,py=p[1]*innerHeight;const off=px<30||px>innerWidth-30||py<100||py>innerHeight-40;px=clamp(px,26,innerWidth-26);py=clamp(py,108,innerHeight-210);if(!off){py=clamp(p[1]*innerHeight-46,90,innerHeight)}
    ox.fillStyle='#06121ecc';ox.strokeStyle=c;ox.lineWidth=2;ox.beginPath();ox.arc(px,py,14,0,7);ox.fill();ox.stroke();ox.fillStyle=c;ox.font='bold 15px system-ui';ox.textAlign='center';ox.textBaseline='middle';ox.fillText(ch,px,py+1);
    if(off){const me=o.me,a=Math.atan2(-(y-me.y),x-me.x);ox.beginPath();ox.moveTo(px+Math.cos(a)*23,py+Math.sin(a)*23);ox.lineTo(px+Math.cos(a+.5)*15,py+Math.sin(a+.5)*15);ox.lineTo(px+Math.cos(a-.5)*15,py+Math.sin(a-.5)*15);ox.fillStyle=c;ox.fill()}}}
