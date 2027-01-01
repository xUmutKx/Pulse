/* Headcount: the camp at work. Time, who sees what, the counts, the walls that give way. Nothing here draws; the page listens through ON. */
const ON={say(){},bark(){},bell(){},snd(){},over(){},page(){},save(){}};
const PACE=2,SEE=[5.200,6.600,8],CAP=6,BOXCAP=8;let G=null,LV=1;
const rnd=()=>Math.random(),pick=a=>a[rnd()*a.length|0],key=(x,y)=>(y|0)*W+(x|0),near=(a,x,y)=>Math.hypot(a.x-x,a.y-y);
const periodAt=m=>{let p=DAY[DAY.length-1];for(const d of DAY)if(m>=d[0])p=d;return m<DAY[0][0]?DAY[DAY.length-1]:p},period=()=>periodAt(G.min);
const isNight=()=>G.min>=1320||G.min<420;
function pool(){const l=[];for(const k in ITEMS)for(let i=0;i<(ITEMS[k].p||0);i++)l.push(k);return l}
const POOL=pool(),deskFill=()=>Array.from({length:2+(rnd()*2|0)},()=>pick(POOL));
function fresh(){const spots=i=>({x:CELLX[i]+1.500,y:8.500});
  G={v:1,day:1,min:425,out:0,sus:0,hunt:0,en:90,str:10,cash:12,inv:[],desks:FOLK.map(()=>deskFill()),mine:[],boxes:{tools:['file','hinge','wire'],linen:['pillow','sheet'],tray:['spoon','spoon'],boxes:['card','card']},dmg:{},cover:{},wear:{},dummy:false,counted:false,late:false,bricks:0,caught:0,counts:0,hand:'',way:'',
    p:{...spots(MINE),dir:0,f:0},men:FOLK.map((m,i)=>({i,...spots(m.cell),dir:0,f:0,path:[],wares:[],wish:true,met:false})),guards:BEAT.map((b,i)=>({i,x:b.d[0][0]+.5,y:b.d[0][1]+.5,dir:0,f:0,a:0,k:0,path:[],mode:'walk',lost:0}))};wares();plan();return G}
function wares(){for(const m of G.men){const s=FOLK[m.i].sell;m.wares=[...s].sort(()=>rnd()-.5).slice(0,2);m.wish=true}}
/* what does not go into the save */
let act=null,goal=null,path=[],beams=LAMPS.map(l=>({q:l.s,x:l.p[0][0],y:l.p[0][1]})),sleep=false,rep=0,moving=false;
const objAt=new Map();for(const o of THINGS)if(o.solid)for(let y=0;y<o.h;y++)for(let x=0;x<o.w;x++)objAt.set(key(o.x+x,o.y+y),o);
const doorAt=new Map();for(const d of DOORS)doorAt.set(key(d.x,d.y),d);
const gone=(x,y)=>(G.dmg[key(x,y)]||0)>=100;
const openDoor=d=>d.k==='cell'?!isNight():d.k==='staff'?false:d.k==='yard'?G.min>=480&&G.min<1300:true;
const wallAt=(x,y)=>{const v=at(x,y);return v>=10&&!gone(x,y)};
/** may this one stand there? g: a guard, who has the keys */
function free(x,y,g){if(x<0||y<0||x>=W||y>=H)return false;if(wallAt(x,y)||objAt.has(key(x,y)))return false;const d=doorAt.get(key(x,y));return!d||g||openDoor(d)}
const opaque=(x,y)=>{const v=at(x,y);if(v===BRICK)return!gone(x,y)||!!G.cover[key(x,y)];const d=doorAt.get(key(x,y));return!!d&&d.k!=='cell'&&!openDoor(d)};
function clear(ax,ay,bx,by){const n=Math.ceil(Math.hypot(bx-ax,by-ay)*5);for(let i=1;i<n;i++)if(opaque(ax+(bx-ax)*i/n,ay+(by-ay)*i/n))return false;return true}
/* ---- ways ---- */
const from=new Int16Array(W*H),Q=new Int16Array(W*H);
function way(ax,ay,bx,by,g){ax|=0;ay|=0;bx|=0;by|=0;if(!free(bx,by,g)){let b=null,bd=9;for(let y=-1;y<2;y++)for(let x=-1;x<2;x++)if(free(bx+x,by+y,g)&&Math.abs(x)+Math.abs(y)+Math.hypot(bx+x-ax,by+y-ay)*.01<bd){bd=Math.abs(x)+Math.abs(y)+Math.hypot(bx+x-ax,by+y-ay)*.01;b=[bx+x,by+y]}if(!b)return[];[bx,by]=b}
  if(ax===bx&&ay===by)return[];from.fill(-1);let h=0,n=0;const s=ay*W+ax,e=by*W+bx;from[s]=s;Q[n++]=s;while(h<n){const c=Q[h++];if(c===e)break;const x=c%W,y=c/W|0;for(const[i,j]of[[1,0],[-1,0],[0,1],[0,-1]]){const X=x+i,Y=y+j,k=Y*W+X;if(X<0||Y<0||X>=W||Y>=H||from[k]>=0||!free(X,Y,g))continue;from[k]=c;Q[n++]=k}}
  if(from[e]<0)return[];const r=[];for(let c=e;c!==s;c=from[c])r.push([c%W+.5,(c/W|0)+.5]);return r.reverse()}
function turn(o,dx,dy){if(Math.abs(dx)>Math.abs(dy)*.9)o.dir=dx>0?1:3;else o.dir=dy>0?0:2}
function follow(o,sp,dt){if(!o.path.length)return false;let l=sp*dt;while(l>0&&o.path.length){const[x,y]=o.path[0],d=Math.hypot(x-o.x,y-o.y);if(d<=l){o.x=x;o.y=y;l-=d;o.path.shift()}else{const a=(x-o.x)/d,b=(y-o.y)/d;o.x+=a*l;o.y+=b*l;turn(o,a,b);if(o.a!==undefined)aim(o,Math.atan2(b,a),dt*6);l=0}}o.f+=sp*dt*2.200;return true}
const aim=(o,a,k)=>{let d=a-o.a;while(d>Math.PI)d-=6.2832;while(d<-Math.PI)d+=6.2832;o.a+=d*Math.min(1,k)};
/* ---- the others ---- */
const SPOT={count:i=>[8.500+i*4+(i>1?4:0),12.500],meal:i=>[[7.500,18.500],[9.500,18.500],[13.500,18.500],[15.500,18.500],[8.500,16.800]][i],work:i=>[[33.500,15.500],[36.500,15.500],[28.500,18.500],[36.500,18.300],[30.500,19.500]][i],yard:i=>[[11,24.500],[24.500,25.500],[18.500,25.300],[26.500,25.500],[13.500,25.500]][i],wash:i=>[[19.500,16.500],[20.500,16.500],[22.500,16.500],[20.500,18.500],[22.500,18.500]][i]};
const IDLE=[[8,12],[14,11],[20,12],[26,11],[10,16.500],[16,20],[24,24],[32,24],[12,26],[20,24],[38,23],[21,18]];
function plan(){const p=period();for(const m of G.men){const i=m.i,to=p[1]==='night'||G.min<420?[CELLX[FOLK[i].cell]+1.500,7.500]:p[1]==='free'?pick(IDLE):SPOT[p[1]](i);m.path=way(m.x,m.y,to[0],to[1],true);m.at=p[1];m.wait=3+rnd()*9}}
/* ---- what is seen ---- */
const HALF=.66;
function sees(g,x,y){const d=Math.hypot(x-g.x,y-g.y),r=SEE[LV]*(isNight()&&g.mode!=='hunt'?.86:1);if(d>r)return false;if(d>1.150){let a=Math.atan2(y-g.y,x-g.x)-g.a;while(a>Math.PI)a-=6.2832;while(a<-Math.PI)a+=6.2832;if(Math.abs(a)>HALF)return false}return clear(g.x,g.y,x,y)}
/** is he where he must not be? */
function wrong(){const p=G.p;if(inRoom('staff',p.x,p.y))return 2;const c=at(p.x,p.y),out=c===GRASS||c===OUT||c===FENCE;if(c===OUT||p.x<3||p.y<3||p.x>=43||p.y>=29)return 3;if(isNight())return inRoom('cell',p.x,p.y)?0:2;if(out&&(G.min<480||G.min>=1290))return 2;if(out&&p.y<5)return 1;return 0}
function counting(){if(isNight()){return NIGHT.find(n=>G.min<420&&G.min<n)??(G.min>=1320?NIGHT[0]+1440:420+GRACE)}const c=DAY.filter(d=>d[1]==='count').map(d=>d[0]+GRACE);const l=c.filter(m=>m>G.min&&!(G.counted&&m===period()[0]+GRACE));return l.length?l[0]:NIGHT[0]+1440}
/** minutes until he is counted again */
const until=()=>Math.max(0,counting()-G.min);
function suspect(n,why){if(G.hunt>0)return;G.sus=Math.min(100,G.sus+n);if(G.sus>=100)chase(why)}
function chase(why,all){if(G.hunt<=0){ON.snd('alarm');ON.say(why||t('They are after you!','Peşindeler!'),1)}G.hunt=14;G.sus=100;for(const g of G.guards)if(all||near(g,G.p.x,G.p.y)<13){g.mode='hunt';g.lost=0;g.seek=0}if(!G.guards.some(g=>g.mode==='hunt')){const g=[...G.guards].sort((a,b)=>near(a,G.p.x,G.p.y)-near(b,G.p.x,G.p.y))[0];g.mode='hunt';g.seek=0}}
/* ---- bag ---- */
const has=(k,n=1)=>G.inv.filter(i=>i===k).length>=n,nm=k=>tt(ITEMS[k].n);
function give(k){if(G.inv.length>=CAP){ON.say(t('Your pockets are full','Ceplerin dolu'));return false}G.inv.push(k);ON.snd('pick');return true}
const lose=k=>{const i=G.inv.indexOf(k);if(i>=0)G.inv.splice(i,1);return i>=0};
/** two or three things bound together */
function bind(l){const k=[...l].sort().join();const r=RECIPES.find(q=>[...q[1]].sort().join()===k);if(!r||l.some(i=>!has(i,l.filter(q=>q===i).length))){ON.snd('no');return null}for(const i of r[1])lose(i);G.inv.push(r[0]);ON.snd('bind');ON.save();return r[0]}
/* ---- what stands before him ---- */
const WALLW=()=>{const p=G.p,[dx,dy]=[[0,1],[1,0],[0,-1],[-1,0]][p.dir],x=(p.x+dx*.8)|0,y=(p.y+dy*.8)|0;return[x,y,at(x,y)]};
/** want: what was touched goes before what is only near */
function reach(want){const p=G.p,[dx,dy]=[[0,1],[1,0],[0,-1],[-1,0]][p.dir],l=[];const add=(d,o)=>{if(o&&d<1.700)l.push([d,o])};
  for(const m of G.men){const d=near(m,p.x,p.y);if((d<1.250||want===m&&d<1.650)&&!sleep)add(want===m?-1:d+.55-((m.x-p.x)*dx+(m.y-p.y)*dy)*.25,{k:'talk',m,n:t('Talk','Konuş')})}
  for(const o of THINGS){const cx=Math.max(o.x,Math.min(o.x+o.w,p.x)),cy=Math.max(o.y,Math.min(o.y+o.h,p.y)),d=Math.hypot(cx-p.x,cy-p.y);if(d>.95)continue;const f=((cx-p.x)*dx+(cy-p.y)*dy)*.5;add(want===o?-1:d-f+.15,use(o))}
  const[x,y,v]=WALLW();if(v>=10&&x>1&&y>1&&x<44&&y<30){const k=key(x,y),q=G.dmg[k]||0,br=v===BRICK,tool=br?'digger':'snips';if(G.cover[k])add(.5,{k:'bare',n:t('Take the card off','Kartonu kaldır'),go(){delete G.cover[k];give('patch')}});else if(q>0&&br&&has('patch')&&(q>=100||!has('digger')))add(.35,{k:'cover',n:t('Hide the hole','Deliği kapat'),go(){lose('patch');G.cover[k]=1;ON.snd('pick');ON.save()}});
    else if(q<100&&has(tool))add(.55,{k:'dig',x,y,n:(br?t('Dig','Kaz'):t('Cut','Kes'))+(q>0?' '+Math.floor(q)+'%':''),hold:1e9,bad:1,tick(dt){dig(k,tool,dt)}})}
  if(!l.length)return null;l.sort((a,b)=>a[0]-b[0]);return l[0][1]}
function dig(k,tool,dt){const r=(tool==='digger'?3.600:8)*(1+G.str/90)*(G.en>5?1:.45);G.dmg[k]=Math.min(100,(G.dmg[k]||0)+r*dt);G.en=Math.max(0,G.en-dt*.9);G.wear[tool]=(G.wear[tool]||0)+r*dt;if((act.n=(act.n||0)+dt)>.5){act.n=0;ON.snd(tool==='digger'?'dig':'cut')}
  if(G.dmg[k]>=100){act=null;G.way=tool;ON.snd('crash');ON.say(tool==='digger'?t('You are through the wall','Duvarı deldin'):t('The fence is open','Tel açıldı'));if(G.cover[k])delete G.cover[k];ON.save()}
  if(G.wear[tool]>=(tool==='digger'?150:220)){lose(tool);G.wear[tool]=0;act=null;ON.snd('no');ON.say(t('It broke: ','Kırıldı: ')+nm(tool))}}
function use(o){const k=o.k,per=period()[1],P=(n,x)=>({k,n,o,...x});
  if(k==='bed'){if(o.cell!==MINE)return null;if(has('dummy')&&!G.dummy)return P(t('Lay the dummy','Kuklayı yatır'),{go(){lose('dummy');G.dummy=true;ON.snd('pick');ON.say(t('It will be counted for you','Senin yerine o sayılır'));ON.save()}});if(G.dummy)return P(t('Take the dummy','Kuklayı al'),{go(){if(give('dummy'))G.dummy=false}});if(isNight())return P(t('Sleep','Uyu'),{go(){sleep=true;ON.say(t('You sleep','Uyuyorsun'))}});return null}
  if(k==='desk'){if(o.cell===MINE)return P(t('Your desk','Masan'),{go(){ON.page('desk',{list:G.mine,cap:BOXCAP,mine:1,n:t('Your desk','Masan')})}});const i=FOLK.findIndex(m=>m.cell===o.cell);return P(t('Search','Ara'),{hold:1.600,bad:1,done(){ON.page('desk',{list:G.desks[i],cap:BOXCAP,n:tt(FOLK[i].n)})}})}
  if(k==='tools'||k==='linen'||k==='boxes')return P(k==='tools'?t('Open the tool box','Alet kutusunu aç'):k==='linen'?t('Open the shelf','Rafı aç'):t('Open the boxes','Kolileri aç'),{hold:1.200,bad:k==='tools'?1:0,done(){ON.page('desk',{list:G.boxes[k],cap:BOXCAP,n:k==='tools'?t('Tool box','Alet kutusu'):k==='linen'?t('Linen shelf','Çamaşır rafı'):t('Boxes','Koliler')})}});
  if(k==='tray')return G.boxes.tray.length?P(t('Take a spoon','Kaşık al'),{go(){if(give('spoon'))G.boxes.tray.pop()}}):null;
  if(k==='counter')return per==='meal'&&G.ate!==period()[0]?P(t('Eat','Ye'),{hold:2,done(){G.ate=period()[0];G.en=Math.min(100,G.en+45);ON.snd('pick');ON.say(t('You have eaten','Karnın doydu'))}}):null;
  if(k==='shower')return G.en<99?P(t('Wash','Yıkan'),{hold:2.500,done(){G.en=Math.min(100,G.en+18);G.sus=Math.max(0,G.sus-20);ON.snd('pick')}}):null;
  if(k==='weights')return G.en>12&&G.str<100?P(t('Lift','Kaldır'),{hold:3,done(){G.str=Math.min(100,G.str+3);G.en-=11;ON.snd('pick');ON.say(t('Strength ','Güç ')+G.str)}}):null;
  if(per==='work'){if(k==='clay'&&!G.hand)return P(t('Take clay','Kil al'),{hold:.8,done(){G.hand='clay';ON.snd('pick')}});if(k==='press'&&G.hand==='clay')return P(t('Press a brick','Tuğla bas'),{hold:2.200,done(){G.hand='brick';ON.snd('dig')}});if(k==='pallet'&&G.hand==='brick')return P(t('Stack it','İstifle'),{go(){G.hand='';G.bricks++;G.cash+=4;ON.snd('coin');ON.say(t('+4 coins','+4 akçe'));ON.brick&&ON.brick()}})}
  return null}
function start(a){if(!a)return;if(a.k==='talk'){ON.page('talk',a.m);return}if(a.hold){act={...a,t:0};return}a.go&&a.go()}
/* ---- the clock ---- */
const counted=()=>{G.counted=true;G.counts++;ON.snd('tick');ON.bark(G.p,t('Three!','Üç!'));ON.count&&ON.count()};
function missed(){ON.say(t('You were missed at the count!','Sayımda yoktun!'),1);ON.bell('alarm');chase(t('You were missed at the count!','Sayımda yoktun!'),true);G.hunt=45}
function minute(a,b){const on=m=>a<m&&b>=m;
  for(const d of DAY)if(on(d[0])){G.counted=false;G.late=false;if(d[1]!=='work')G.hand='';plan();ON.bell(d);ON.save();if(d[0]===420)morning()}
  for(const d of DAY)if(d[1]==='count'&&on(d[0]+GRACE)&&!G.counted)missed();
  for(const d of DAY)if(!['count','free','night'].includes(d[1])&&on(d[0]+40)&&!inRoom(d[3],G.p.x,G.p.y)&&G.hunt<=0){G.late=true;suspect(18);ON.say(t('You should be in ','Olman gereken yer: ')+tt(ROOMS[d[3]][4]),0)}
  for(const n of NIGHT)if(on(n)){const inn=inRoom('cell',G.p.x,G.p.y)&&!(act&&act.k==='dig');ON.snd('tick');if(G.dummy||inn){G.counts++;ON.say(G.dummy&&!inn?t('The dummy was counted','Kukla sayıldı'):t('Counted in your bed','Yatağında sayıldın'))}else missed()}
  if(on(1320)&&!inRoom('cell',G.p.x,G.p.y)&&G.hunt<=0)ON.say(t('The cells are shut. Nobody must see you now.','Hücreler kapandı. Artık kimse seni görmesin.'),1)}
/** the morning search: two cells, and yours when a hole lies open */
function morning(){sleep=false;G.dummy&&(G.dummy=false,G.inv.length<CAP?G.inv.push('dummy'):0);const open=Object.keys(G.dmg).some(k=>{const x=k%W,y=k/W|0;return at(x,y)===BRICK&&y===5&&x>=14&&x<=16&&G.dmg[k]>0&&!G.cover[k]}),l=[0,1,2,3,4,5].sort(()=>rnd()-.5).slice(0,2);G.search=l.map(i=>i+1).sort();
  if(open){ON.say(t('They found the hole in your cell','Hücrendeki deliği buldular'),1);ON.snd('alarm');taken(t('They found the hole in your cell.','Hücrendeki deliği buldular.'));return}
  if(l.includes(MINE)){const bad=G.mine.filter(i=>ITEMS[i].bad);if(bad.length){G.mine=G.mine.filter(i=>!ITEMS[i].bad);G.sus=Math.min(90,G.sus+45);ON.say(t('Your desk was searched: ','Masan arandı: ')+bad.map(nm).join(', '),1)}else ON.say(t('Your cell was searched. Nothing found.','Hücren arandı. Bir şey bulunmadı.'))}else ON.say(t('Cells searched today: ','Bugün aranan hücreler: ')+G.search.join(', '))}
function newDay(){G.day++;G.desks=G.desks.map(d=>d.length>4?d:[...d,...deskFill()].slice(0,BOXCAP));const B=G.boxes;if(B.tools.length<3)B.tools.push(...['file',pick(['hinge','wire'])]);if(B.linen.length<3)B.linen.push('pillow',pick(['sheet','soap','pillow']));B.tray=['spoon','spoon'];if(B.boxes.length<3)B.boxes.push('card');wares();G.ate=0}
/** caught: what is forbidden is taken, the walls are mended, a night in the hole */
function taken(why){const bad=[...G.inv,...G.mine].filter(i=>ITEMS[i].bad);G.inv=G.inv.filter(i=>!ITEMS[i].bad);G.mine=G.mine.filter(i=>!ITEMS[i].bad);for(const k in G.dmg)if(!G.cover[k]||G.hunt>0){delete G.dmg[k];delete G.cover[k]}G.caught++;G.hunt=0;G.sus=0;G.hand='';G.dummy=false;G.cash=Math.max(0,G.cash-5);act=null;path=[];sleep=false;
  if(G.min>=420)newDay();G.min=421;G.counted=false;G.en=70;Object.assign(G.p,{x:CELLX[MINE]+1.500,y:7.500,dir:0});for(const m of G.men)Object.assign(m,{x:CELLX[FOLK[m.i].cell]+1.500,y:8.500,path:[]});for(const g of G.guards){const b=BEAT[g.i].d[0];Object.assign(g,{x:b[0]+.5,y:b[1]+.5,mode:'walk',k:0,path:[],lost:0})}plan();ON.save();ON.page('taken',{why,bad})}
/* ---- one step of the camp ---- */
function step(dt,mx,my){const p=G.p;const sp=sleep?14:1,a=G.min;G.min+=dt*PACE*sp;if(a<1440&&G.min>=1440){G.min-=1440;newDay();minute(-1,G.min)}else minute(a,G.min);if(G.out)return;
  // he walks
  const m=Math.hypot(mx,my);moving=false;if(m>.15){if(act)act=null;if(sleep)sleep=false;path=[];goal=null;move(p,mx/Math.max(1,m),my/Math.max(1,m),dt)}else if(path.length){if(act)act=null;const o={...p,path};const k=3.500*(G.en>8?1:.7);if(!free(path[0][0],path[0][1]))path=[];else{follow(o,k,dt);p.x=o.x;p.y=o.y;p.dir=o.dir;p.f=o.f;moving=true}if(!path.length&&goal){const g=goal;goal=null;if(g.face)turn(p,g.face[0]-p.x,g.face[1]-p.y);const r=reach(g.o);if(r&&(g.o?r.o===g.o||r.m===g.o:g.face&&(r.k==='dig'||r.k==='cover')))start(r)}}
  if(moving)G.en=Math.max(0,G.en-dt*.12);if(sleep){G.en=Math.min(100,G.en+dt*9);if(!isNight())sleep=false}
  if(act){act.t+=dt;if(act.tick)act.tick(dt);if(act&&!act.tick&&act.t>=act.hold){const d=act;act=null;d.done()}}
  if(p.x<1.900||p.y<1.900||p.x>44.100||p.y>30.100){G.out=1;ON.over();return}
  // the count
  const per=period();if(per[1]==='count'&&!G.counted&&!isNight()&&inRoom('hall',p.x,p.y)&&G.min>per[0]+8)counted();
  // the others
  for(const o of G.men){if(!follow(o,2.700,dt)){o.f=0;if(o.at==='free'&&(o.wait-=dt)<0){o.wait=5+rnd()*10;const q=pick(IDLE);o.path=way(o.x,o.y,q[0],q[1],false)}else if(o.at==='count')o.dir=0;else if(o.at==='work')o.dir=2}}
  // the lights
  const lamp=isNight();if(lamp)beams.forEach((b,i)=>{const P=LAMPS[i].p,n=P.length;b.q=(b.q+dt*.16)%n;const k=b.q|0,f=b.q-k,e=f*f*(3-2*f),A=P[k],B=P[(k+1)%n];b.x=A[0]+(B[0]-A[0])*e;b.y=A[1]+(B[1]-A[1])*e;if(G.hunt<=0&&Math.hypot(b.x-p.x,b.y-p.y)<1.250&&at(p.x,p.y)!==STONE&&wrong())suspect(dt*75,t('The light is on you!','Işık üstünde!'))});
  // the guards
  const w=wrong();let seen=0;for(const g of G.guards){const s=sees(g,p.x,p.y);
    if(g.mode==='hunt'){if(s){g.lost=0;G.hunt=Math.max(G.hunt,10)}else g.lost+=dt;g.seek-=dt;if(g.seek<=0){g.seek=s?.25:1.600;g.path=way(g.x,g.y,p.x,p.y,true)}if(!follow(g,LV===2?4:3.700,dt)){aim(g,Math.atan2(p.y-g.y,p.x-g.x),dt*5);if(near(g,p.x,p.y)<1.600&&clear(g.x,g.y,p.x,p.y)&&free(p.x,p.y,true)){const d=near(g,p.x,p.y)||1;g.x+=(p.x-g.x)/d*3*dt;g.y+=(p.y-g.y)/d*3*dt}}if(near(g,p.x,p.y)<.75){taken(t('They caught you.','Yakalandın.'));return}continue}
    const B=BEAT[g.i][lamp?'n':'d'];if(g.nt!==lamp){g.nt=lamp;g.k=0;g.path=way(g.x,g.y,B[0][0],B[0][1],true)}if((g.stop||0)>0){g.stop-=dt;g.f=0;g.a+=Math.sin(G.min*.35+g.i*2)*dt*1.100}else if(!follow(g,2.100,dt)){g.k=(g.k+1)%B.length;g.stop=1+rnd()*2;g.path=way(g.x,g.y,B[g.k][0],B[g.k][1],true)}
    const A=((g.a%6.2832)+6.2832)%6.2832;g.dir=A<.785||A>5.498?1:A<2.356?0:A<3.927?3:2;
    if(s){if(act&&act.bad){seen=1;suspect(dt*(act.k==='dig'?60:42),act.k==='dig'?t('They saw you at it!','Seni iş üstünde gördüler!'):t('They saw you searching!','Seni ararken gördüler!'));if(G.sus>25&&!(g.b>G.min)){g.b=G.min+14;ON.bark(g,t('Hey!','Hey!'))}}else if(w){seen=1;suspect(dt*[0,16,55,90][w],t('You must not be here!','Burada olmamalısın!'));if(!(g.b>G.min)){g.b=G.min+14;ON.bark(g,t('You there!','Sen! Dur!'))}}}}
  G.seen=seen;if(G.hunt>0){G.hunt-=dt;if(G.hunt<=0){G.sus=60;for(const g of G.guards)if(g.mode==='hunt'){g.mode='walk';g.path=[]}ON.say(t('They lost you','İzini kaybettiler'))}}else if(!seen)G.sus=Math.max(0,G.sus-dt*2.600)}
function move(p,x,y,dt){const s=3.500*(G.en>8?1:.7)*dt,r=.27,ok=(a,b)=>free(a-r,b-r)&&free(a+r,b-r)&&free(a-r,b+r)&&free(a+r,b+r);let nx=p.x+x*s,ny=p.y+y*s;const was=p.x+p.y;if(ok(nx,p.y))p.x=nx;else if(Math.abs(y)<.5&&Math.abs(x)>.5){/* round the corner of a door */const c=(p.y|0)+.5,d=c-p.y;if(Math.abs(d)>.02&&free(p.x+Math.sign(x)*.8,c)){const q=Math.sign(d)*Math.min(Math.abs(d),s);if(ok(p.x,p.y+q))p.y+=q}}if(ok(p.x,ny))p.y=ny;else if(Math.abs(x)<.5&&Math.abs(y)>.5){const c=(p.x|0)+.5,d=c-p.x;if(Math.abs(d)>.02&&free(c,p.y+Math.sign(y)*.8)){const q=Math.sign(d)*Math.min(Math.abs(d),s);if(ok(p.x+q,p.y))p.x+=q}}turn(p,x,y);if(p.x+p.y!==was){p.f+=s*2.300;moving=true}}
/** a touch on the camp: go there, and do there what there is to do */
function go(x,y){const p=G.p;act=null;sleep=false;let o=null,face=null;for(const m of G.men)if(Math.hypot(m.x-x,m.y-.6-y)<.75)o=m;if(!o)for(const q of THINGS)if(x>=q.x-.1&&x<q.x+q.w+.1&&y>=q.y-.45&&y<q.y+q.h)o=q;
  if(o&&o.k){const cx=Math.max(o.x+.3,Math.min(o.x+o.w-.3,p.x)),cy=Math.max(o.y+.3,Math.min(o.y+o.h-.3,p.y));let best=null,bd=99;for(let b=o.y-1;b<=o.y+o.h;b++)for(let a=o.x-1;a<=o.x+o.w;a++){const edge=(a<o.x||a>=o.x+o.w)+(b<o.y||b>=o.y+o.h);if(edge>1||o.solid&&!edge||!free(a,b))continue;const l=way(p.x,p.y,a,b);if(!l.length&&!((p.x|0)===a&&(p.y|0)===b))continue;if(l.length<bd){bd=l.length;best=[a,b,l]}}if(!best){path=[];return}path=best[2];face=[Math.max(o.x+.2,Math.min(o.x+o.w-.2,best[0]+.5)),Math.max(o.y+.2,Math.min(o.y+o.h-.2,best[1]+.5))]}
  else if(o){path=way(p.x,p.y,o.x,o.y);path.length>1&&path.pop();face=[o.x,o.y]}
  else{if(at(x,y)>=10&&!gone(x,y)){let best=null,bd=99;for(const[a,b]of[[0,1],[0,-1],[1,0],[-1,0]])if(free((x|0)+a,(y|0)+b)){const l=way(p.x,p.y,(x|0)+a,(y|0)+b);if((l.length||(p.x|0)===(x|0)+a&&(p.y|0)===(y|0)+b)&&l.length<bd){bd=l.length;best=l}}if(!best){path=[];return}path=best;face=[(x|0)+.5,(y|0)+.5]}else path=way(p.x,p.y,x,y)}
  goal={o,face};if(!path.length&&face){turn(p,face[0]-p.x,face[1]-p.y);goal=null;const r=reach(o);if(r&&(o?r.o===o||r.m===o:r.k==='dig'||r.k==='cover'))start(r)}}
