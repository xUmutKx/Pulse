/* The city itself: nothing here draws. A tile is one plot; the map is N by N. */
const Sim=(()=>{
let N=48;const I=(x,y)=>y*N+x,on=(x,y)=>x>=0&&y>=0&&x<N&&y<N,D4=[[0,-1],[1,0],[0,1],[-1,0]],clamp=(v,a,b)=>v<a?a:v>b?b:v;
let G=null;
function rnd(){let a=G.rs=(G.rs+0x6D2B79F5)|0;a=Math.imul(a^a>>>15,a|1);a^=a+Math.imul(a^a>>>7,a|61);return((a^a>>>14)>>>0)/4294967296}
const noise=(x,y,s)=>{const h=(i,j)=>{let n=Math.imul(i,374761393)+Math.imul(j,668265263)+Math.imul(s,69069)|0;n=Math.imul(n^n>>>13,1274126177);return((n^n>>>16)>>>0)/4294967296},f=v=>v*v*(3-2*v),a=Math.floor(x),b=Math.floor(y),u=f(x-a),v=f(y-b);return(h(a,b)*(1-u)+h(a+1,b)*u)*(1-v)+(h(a,b+1)*(1-u)+h(a+1,b+1)*u)*v};
/** An empty city: [level] 0 calm, 1 normal, 2 hard. */
function fresh(seed,name,level=1){size(SIZE);G={v:1,N,seed,rs:seed|0,name,level,day:0,money:[30000,18000,11000][level],tax:{r:9,c:9,i:9},ter:new Uint8Array(N*N),tree:new Uint8Array(N*N),kind:new Uint8Array(N*N),z:new Uint8Array(N*N),b:new Int32Array(N*N).fill(-1),list:[],next:1,best:0,last:null,due:{r:0,c:0,i:0,out:0}};
  land();gate();after();return G}
/** The land. The seed picks one of five kinds of sheet: a river and a lake, a coast, two rivers meeting, a lake district, a river across with a bay. */
function land(){const s=G.seed%1000,kind=G.kind0=G.seed%5,k=N/48,nz=(x,y,q)=>noise(x,y,s+q);
  const rv=(x,y,c,a,w0)=>Math.abs(x-(c+Math.sin(y*.16/k+s)*5*k+(nz(y*.2,3,0)-.5)*9))-(w0+nz(y*.13,9,0)*2.2),
    lk=(x,y,cx,cy,r,q)=>Math.hypot((x-cx)*(.8+nz(1,q,1)*.5),y-cy)-r-nz(x*.4,y*.4,q)*2,
    L=[];for(let j=0;j<5;j++)L.push([N*(.18+nz(j*3.7,1,20)*.62),N*(.15+nz(j*5.1,2,21)*.7),2.6+nz(j,j,22)*3.2*k]);
  for(let y=0;y<N;y++)for(let x=0;x<N;x++){const i=I(x,y);let d;
    if(kind===0)d=Math.min(rv(x,y,N*.62,5,2.1),lk(x,y,N*.2,N*(.72+nz(2,5,0)*.12),3.4*k,0));
    else if(kind===1){const coast=N*(.82+Math.sin(y*.09/k+s)*.05)+(nz(y*.15,7,3)-.5)*8;d=Math.min(coast-x,lk(x,y,N*.3,N*.3,3*k,4),Math.hypot(x-N*.86,y-N*.55)-N*.14)}
    else if(kind===2){const m=rv(x,y,N*.5,5,1.9),t=x<N*.5?9:Math.abs(y-(N*.35+Math.sin(x*.2/k+s)*3*k+(nz(x*.2,4,5)-.5)*7))-(1.6+nz(x*.13,8,6)*1.6);d=Math.min(m,t)}
    else if(kind===3){d=9;for(const[cx,cy,r]of L)d=Math.min(d,lk(x,y,cx,cy,r,cx|0))}
    else{const h=Math.abs(y-(N*.68+Math.sin(x*.14/k+s)*4*k+(nz(x*.2,3,7)-.5)*8))-(2+nz(x*.13,9,8)*2);d=Math.min(h,Math.hypot(x-N,y-N*.15)-N*.22+nz(x*.3,y*.3,9)*4)}
    G.ter[i]=d<0?1:d<.8+nz(x*.5,y*.5,4)*.9?2:0;
    const f=nz(x*.17/k,y*.17/k,7)+nz(x*.5,y*.5,8)*.45,th=kind===3?.78:kind===1?.9:.86;if(!G.ter[i]&&f>th)G.tree[i]=1+((nz(x*3.1,y*2.7,11)*3.99|0)%2+(f>th+.16?0:2)*(nz(x*.09,y*.09,2)>.5?1:0))%6;else if(!G.ter[i]&&nz(x*7.3,y*5.1,3)>.93)G.tree[i]=3+(x+y)%4}}
/** The road that comes in from the next town. */
function gate(){let y=N*.42|0;for(;y<N-4;y++){let ok=1;for(let x=0;x<8;x++)if(G.ter[I(x,y)]===1)ok=0;if(ok)break}G.gate=y;for(let x=0;x<7;x++){const i=I(x,y);G.kind[i]=1;G.tree[i]=0;if(G.ter[i]===1)G.ter[i]=0}}
const at=i=>G.b[i]>=0?G.list[G.b[i]]:null,ZK=['','r','c','i'];
/** 0 nothing, 1 road, 2 zone without a building, 3 a building. */
const kind=(x,y)=>on(x,y)?G.kind[I(x,y)]:0;
/** The tiles of a building. */
function plot(b,f){for(let y=b.y;y<b.y+b.n;y++)for(let x=b.x;x<b.x+b.n;x++)f(I(x,y),x,y)}
function raise(b){b.id=G.next++;const k=G.list.length;G.list.push(b);plot(b,i=>{G.kind[i]=3;G.b[i]=k;G.tree[i]=0});dirty=1;return b}
function drop(b){const k=G.list.indexOf(b);if(k<0)return;plot(b,i=>{G.kind[i]=0;G.b[i]=-1;if(!b.z)G.z[i]=0});const e=G.list.pop();if(e!==b){G.list[k]=e;plot(e,i=>G.b[i]=k)}dirty=1}
// ---- what the hand does. Each says what it would cost, or why not; go=true does it
const info=b=>b.p?Plug.get(b.t):THING[b.t];
function road(x,y){const i=I(x,y);if(!on(x,y))return null;if(G.kind[i]===1)return 0;if(G.kind[i]===3)return null;return G.ter[i]===1?140:20}
function zone(x,y,k){const i=I(x,y);if(!on(x,y)||G.ter[i]===1||G.kind[i]===1||G.kind[i]===3)return null;if(G.kind[i]===2&&ZK[G.z[i]]===k)return 0;return ZONE[k].cost}
function lay(l,f){/* a list of plots, paid as far as the money goes */let n=0,c=0;for(const[x,y]of l){const p=f(x,y);if(p==null||!p)continue;if(G.money<c+p)break;c+=p;n++;const i=I(x,y);if(f===road){G.kind[i]=1;G.z[i]=0;G.tree[i]=0}else{G.kind[i]=2;G.tree[i]=0;G.z[i]=f.k}}G.money-=c;if(n)dirty=1;return{n,c}}
const zoner=k=>{const f=(x,y)=>zone(x,y,k);f.k=ZK.indexOf(k);return f};
/** Why a thing cannot stand with its upper corner at x, y; '' if it can. */
function bars(d,x,y){const wet=d.wet;let shore=0;for(let b=y;b<y+d.s;b++)for(let a=x;a<x+d.s;a++){if(!on(a,b))return t('Off the sheet','Paftanın dışı');const i=I(a,b);if(G.kind[i]===1||G.kind[i]===3)return t('Something stands here','Burada bir şey var');if(!!wet!==(G.ter[i]===1))return wet?t('Goes on water','Suya kurulur'):t('Not on water','Suya kurulmaz');for(const[u,v]of D4)if(on(a+u,b+v)&&G.ter[I(a+u,b+v)]===1)shore=1}
  if(d.shore&&!shore)return t('Must stand beside water','Su kenarında durmalı');if(d.at&&G.best<d.at)return t('Needs ','Önce ')+d.at+t(' people first',' nüfus gerek');if(d.one&&G.list.some(b=>b.t===d.id))return t('There is one already','Zaten bir tane var');if(G.money<d.cost)return t('Not enough money','Para yetmiyor');return''}
function build(d,x,y,f=0){if(bars(d,x,y))return null;G.money-=d.cost;plot({x,y,n:d.s},i=>G.z[i]=0);return raise({x,y,n:d.s,t:d.id,p:d.plug?1:0,f,st:0})}
/** Clears a plot: first what stands on it, then the zone. */
function wipe(x,y){if(!on(x,y))return 0;const i=I(x,y),b=at(i);if(b){if(G.money<b.n*b.n*5)return 0;G.money-=b.n*b.n*5;const z=b.z;plot(b,j=>{if(z){/* the zone goes too */G.z[j]=0}});b.z=0;drop(b);return 2}if(G.kind[i]){if(G.kind[i]===1&&y===G.gate&&x===0)return 0;G.kind[i]=0;G.z[i]=0;dirty=1;return 1}if(G.tree[i]){G.tree[i]=0;return 1}return 0}
// ---- what flows: roads, zones and buildings that touch carry power and water
let dirty=1,near=new Uint8Array(N*N),val=new Float32Array(N*N),dirt=new Float32Array(N*N),pipe=new Int32Array(N*N);
/** A sheet of n by n plots: the arrays that are not saved are made anew. */
const CARE=['fire','police','health','edu'];let care={};const mkCare=()=>{care={};for(const k of CARE)care[k]=new Float32Array(N*N)};mkCare();
function size(n){if(n===N&&near.length===n*n)return;N=n;near=new Uint8Array(N*N);val=new Float32Array(N*N);dirt=new Float32Array(N*N);pipe=new Int32Array(N*N);mkCare();dirty=1}
const SIZE=80;let nets=[],S={};
function flow(){pipe.fill(-1);nets=[];const q=new Int32Array(N*N);near.fill(9);
  {let h=0,e=0;for(let i=0;i<N*N;i++)if(G.kind[i]===1){near[i]=0;q[e++]=i}while(h<e){const i=q[h++],x=i%N,y=i/N|0;if(near[i]>=2)continue;for(const[u,v]of D4){const a=x+u,b=y+v;if(!on(a,b))continue;const j=I(a,b);if(near[j]>near[i]+1){near[j]=near[i]+1;q[e++]=j}}}}
  /* the poles and pipes run along both sides of a road too */const way=i=>G.kind[i]||near[i]<=1;for(let s=0;s<N*N;s++)if(way(s)&&pipe[s]<0){const n={pw:0,wt:0,up:0,uw:0,sw:0,gs:0,us:0,ug:0,ids:new Set()};let h=0,e=0;q[e++]=s;pipe[s]=nets.length;while(h<e){const i=q[h++],x=i%N,y=i/N|0;if(G.kind[i]===3)n.ids.add(G.b[i]);for(const[u,v]of D4){const a=x+u,b=y+v;if(!on(a,b))continue;const j=I(a,b);if(way(j)&&pipe[j]<0){pipe[j]=nets.length;q[e++]=j}}}nets.push(n)}
  share();dirty=0}
/** Which levels use the drains and the gas. */
const useSw=b=>b.z==='i'||b.lv>=2,useGs=b=>b.z==='i'?b.lv>=2:b.lv>=3;
function share(){for(const n of nets){n.pw=n.wt=n.up=n.uw=n.sw=n.gs=n.us=n.ug=0;const l=[];for(const k of n.ids){const b=G.list[k];if(!b)continue;if(b.z){l.push(b)}else{const d=info(b);if(d){n.pw+=d.pw||0;n.wt+=d.wt||0;n.sw+=d.sw||0;n.gs+=d.gs||0}}}l.sort((a,b)=>a.id-b.id);for(const b of l){const u=ZONE[b.z].pw[b.lv];n.up+=u;n.uw+=u;b.pw=n.up<=n.pw?1:0;b.wt=n.uw<=n.wt?1:0;if(useSw(b)){n.us+=u;b.sw=n.us<=n.sw?1:0}else b.sw=1;if(useGs(b)){n.ug+=u;b.gs=n.ug<=n.gs?1:0}else b.gs=1}}}
/** How dear the land is, and how dirty the air. */
function worth(){val.fill(36);dirt.fill(0);for(const k of CARE)care[k].fill(0);const add=(m,X,Y,r,v)=>{for(let y=Math.max(0,Math.floor(Y-r));y<=Math.min(N-1,Y+r);y++)for(let x=Math.max(0,Math.floor(X-r));x<=Math.min(N-1,X+r);x++){const d=Math.hypot(x-X,y-Y);if(d<=r)m[I(x,y)]+=v*(1-d/(r+1))}};
  for(const b of G.list){const m=b.x+(b.n-1)/2,o=b.y+(b.n-1)/2;if(b.z==='i')add(dirt,m,o,b.lv>1?7:5,b.lv>1?16:8);else if(b.z==='c')add(val,m,o,5,b.lv*2);else if(b.z==='r'){if(b.lv>1)add(val,m,o,3,b.lv*.9)}else if(!b.z){const d=info(b);if(!d)continue;if(d.nice)add(val,m,o,d.r||4,d.nice);if(d.dirt)add(dirt,m,o,d.r,d.dirt);if(d.care)add(care[d.care],m,o,d.r,2.2)}}
  for(const k of CARE){const c=care[k];for(let i=0;i<N*N;i++)c[i]=Math.min(1,c[i])}for(let i=0;i<N*N;i++)val[i]+=care.health[i]*4+care.police[i]*3;
  for(let y=0;y<N;y++)for(let x=0;x<N;x++){const i=I(x,y);if(G.ter[i]===1&&(x+y)%2===0)add(val,x,y,3,1.7);if(G.tree[i]){dirt[i]-=2;add(val,x,y,2,.9)}}
  for(let i=0;i<N*N;i++){val[i]=clamp(val[i]-Math.max(0,dirt[i])*1.1,0,100)}}
const has=k=>G.list.some(b=>b.t===k);
/** The month (0 January) and the weather of today: 0 clear, 1 rain, 2 snow. */
const month=()=>(G.day/30|0)%12,winter=()=>[11,0,1].includes(month());
function weather(){const m=month(),r=rnd();G.wx=winter()?(r<.55?2:r<.7?1:0):[2,3,4,8,9,10].includes(m)?(r<.32?1:0):(r<.1?1:0)}
/** Borrowing from the provincial bank: 1 per cent of what is owed goes each month. */
function borrow(n){if(n>0){if((G.loan||0)+n>60000)return false;G.loan=(G.loan||0)+n;G.money+=n}else{const p=Math.min(-n,G.loan||0,Math.max(0,G.money));G.loan-=p;G.money-=p}count();return true}
function count(){const o={pop:0,jc:0,ji:0,rooms:0,pw:0,up:0,wt:0,uw:0,dark:0,dry:0,idle:0,keep:0,roads:0,happy:0,empty:{r:0,c:0,i:0},far:0};let hs=0;for(const b of G.list)if(b.z){const c=ZONE[b.z].cap[b.lv],n=Math.round(c*b.fill);if(!b.st){if(!b.pw)o.dark++;if(!b.wt&&b.lv>1)o.dry++}if(b.z==='r'){o.pop+=n;o.rooms+=c;hs+=n*mood(b)}else if(b.z==='c')o.jc+=n;else o.ji+=n}else{const d=info(b);o.keep+=d?d.keep||0:0}
  for(const n of nets){o.pw+=n.pw;o.wt+=n.wt;o.up+=n.up;o.uw+=n.uw;o.sw=(o.sw||0)+n.sw;o.gs=(o.gs||0)+n.gs;o.us=(o.us||0)+n.us;o.ug=(o.ug||0)+n.ug}o.nosw=G.list.filter(b=>b.z&&b.sw===0&&!b.st).length;o.nogs=G.list.filter(b=>b.z&&b.gs===0&&!b.st).length;for(let i=0;i<N*N;i++){if(G.kind[i]===1)o.roads+=G.ter[i]===1?4:1;else if(G.kind[i]===2){if(near[i]>2)o.far++;else o.empty[ZK[G.z[i]]]++}}
  o.happy=o.pop?hs/o.pop:.6;const T=G.tax,tx=k=>(T[k]-9)*.075,jobs=o.jc+o.ji,work=o.pop*.52;
  o.dr=clamp((jobs*1.9+46+(has('hall')?o.pop*.08:0)-o.pop)/(o.pop*.25+34)+(o.happy-.55)*.7-tx('r'),-1,1);o.dc=clamp((o.pop*.24+4-o.jc)/(o.pop*.08+9)-tx('c'),-1,1);o.di=clamp((work-o.jc*.6+14-o.ji)/(o.pop*.12+16)-tx('i'),-1,1);
  o.inr=o.pop*T.r*.08;o.inc=o.jc*T.c*.105;o.ini=o.ji*T.i*.09;o.serve=0;for(const b of G.list)if(b.z)o.serve+=b.lv*b.lv*b.n*.9;o.out=o.keep*1.4+o.roads*.7+o.serve*[.6,1,1.4][G.level||0];o.loan=(G.loan||0)*.01;o.snow=winter()?Math.round(o.roads*.35):0;o.out+=o.loan+o.snow;o.net=o.inr+o.inc+o.ini-o.out;S=o;return o}
/** How content the people of a building are, 0 to 1. */
function mood(b){const i=I(b.x,b.y),big=S.pop>300;return clamp((b.pw?.3:0)+(b.wt?.2:.05)+val[i]/100*.55-Math.max(0,dirt[i])*.012-(G.tax.r-9)*.03+.05-(b.sw===0?.12:0)+care.health[i]*.06+care.edu[i]*.04-(big?(1-care.police[i])*.08:0)-(winter()&&b.z==='r'&&!(nets[pipe[i]]&&nets[pipe[i]].gs>0)?.05:0),0,1)}
const D=k=>k==='r'?S.dr:k==='c'?S.dc:S.di;
/** What a building still needs for the next level: a list of [done, words]. */
function needs(b){const k=b.z,l=b.lv,o=[];if(l>=ZONE[k].cap.length-1)return o;const v=val[I(b.x,b.y)],big=k==='i'?l===1:l===2;o.push([b.pw,t('Power','Elektrik')],[b.wt,t('Water','Su')]);if(k!=='i')o.push([v>=(l===1?40:55),t('Land value ','Arsa değeri ')+(l===1?40:55)+' ('+Math.round(v)+')']);o.push([D(k)>.08,t('Demand for ','Talep: ')+ZONE[k].n.toLowerCase()]);if(big)o.push([!!square(b.x,b.y,k),t('A square of 2 by 2 plots','2×2 parsellik kare')]);const sw=k==='i'?l===1:l===2,gs=k==='i'?l===1:l===2,i=I(b.x,b.y);if(sw)o.push([nets[pipe[i]]&&nets[pipe[i]].sw>0,t('Sewers','Kanalizasyon')]);if(gs&&k!=='i'||k==='i'&&l===1)o.push([nets[pipe[i]]&&nets[pipe[i]].gs>0,t('Gas','Doğalgaz')]);
  if(l===2&&k==='r')o.push([care.health[i]>.3,t('A clinic nearby','Yakında sağlık ocağı')],[care.edu[i]>.3,t('A school nearby','Yakında okul')]);if(l===2&&k==='c')o.push([care.police[i]>.3,t('A police post nearby','Yakında karakol')],[care.edu[i]>.3,t('A school nearby','Yakında okul')]);
  if(l===2)o.push([S.pop>=500,t('500 people in the city','Şehirde 500 nüfus')]);return o}
/** The upper corner of a 2 by 2 square of one zone with no big building in it. */
function square(x,y,k){for(const[u,v]of[[0,0],[-1,0],[0,-1],[-1,-1]]){let ok=1;for(let b=0;b<2&&ok;b++)for(let a=0;a<2&&ok;a++){const X=x+u+a,Y=y+v+b;if(!on(X,Y)){ok=0;break}const i=I(X,Y),q=at(i);if(!(G.kind[i]===2&&ZK[G.z[i]]===k||q&&q.z===k&&q.n===1&&!q.st))ok=0}if(ok)return[x+u,y+v]}return null}
const ev=[];/* what happened, for the page to tell */
function grow(){const free=[];for(let i=0;i<N*N;i++)if(G.kind[i]===2&&near[i]<=2)free.push(i);
  const tries=Math.min(free.length,2+free.length/14|0);for(let q=0;q<tries;q++){const i=free[rnd()*free.length|0];if(G.kind[i]!==2)continue;const k=ZK[G.z[i]],d=D(k);if(d<=0||rnd()>.18+d*.6)continue;const n=nets[pipe[i]];if(!n||n.pw<n.up+ZONE[k].pw[1])continue;n.up+=ZONE[k].pw[1];n.uw+=ZONE[k].pw[1];const x=i%N,y=i/N|0;raise({x,y,n:1,z:k,lv:1,v:rnd()*ZONE[k].v[1]|0,st:3+rnd()*4|0,fill:0,pw:1,wt:n.wt>=n.uw?1:0});n.ids.add(G.list.length-1);S.grew=1}
  const m=G.list.length,ups=Math.min(m,1+m/22|0);for(let q=0;q<ups;q++){const b=G.list[rnd()*G.list.length|0];if(!b||!b.z||b.st||b.fill<.7)continue;const nd=needs(b);if(!nd.length||nd.some(a=>!a[0])||rnd()>.35+D(b.z)*.5)continue;const k=b.z,lv=b.lv+1,big=k==='i'?lv===2:lv===3,more=ZONE[k].pw[lv]-ZONE[k].pw[b.lv],n=nets[pipe[I(b.x,b.y)]];if(!n||n.pw<n.up+more||n.wt<n.uw+more)continue;
    if(big){const p=square(b.x,b.y,k);if(!p)continue;const old=[];for(let v=0;v<2;v++)for(let u=0;u<2;u++){const o=at(I(p[0]+u,p[1]+v));if(o)old.push(o)}let was=0;for(const o of old){was+=ZONE[k].cap[o.lv]*o.fill;drop(o)}const zi=ZK.indexOf(k);const e=raise({x:p[0],y:p[1],n:2,z:k,lv,v:rnd()*ZONE[k].v[lv]|0,st:10,fill:Math.min(1,was/ZONE[k].cap[lv]),pw:1,wt:1});plot(e,i=>G.z[i]=zi)}
    else{b.fill=b.fill*ZONE[k].cap[b.lv]/ZONE[k].cap[lv];b.lv=lv;b.v=rnd()*ZONE[k].v[lv]|0;b.st=6}n.up+=more;n.uw+=more;S.grew=1}}
function live(){for(const b of G.list){if(b.st>0){if(--b.st===0&&b.z)ev.push(['done',b]);continue}if(!b.z)continue;const d=D(b.z),i=I(b.x,b.y),ok=b.pw&&near[i]<=2;let to=ok?clamp(.62+d*.5,.25,1):0;if(b.z==='r')to*=.55+.5*mood(b);if(!b.wt&&b.lv>1)to*=.4;if(b.sw===0)to*=.75;if(b.gs===0)to*=.7;if(b.z==='c'&&S.pop>250)to*=.8+.2*care.police[i];b.fill+=(Math.min(1,to)-b.fill)*(to<b.fill?.06:.16)}}
function after(){flow();worth();count()}
/** One day. */
function day(){G.day++;weather();if(dirty)flow();else if(G.day%2===0)share();if(G.day%4===0)worth();count();grow();live();if(dirty)flow();count();G.due.r+=S.inr/30;G.due.c+=S.inc/30;G.due.i+=S.ini/30;G.due.out+=S.out/30;
  if(S.pop>120&&G.list.length){const b=G.list[rnd()*G.list.length|0];if(b&&b.z&&!b.st){const c=care.fire[I(b.x,b.y)];if(rnd()<.03*(1-c)*(G.level===0?.4:1)){ev.push(['fire',{x:b.x,y:b.y,n:b.n}]);drop(b);if(G.kind[I(b.x,b.y)]===0)plot(b,j=>{G.kind[j]=2});G.burnt=(G.burnt||0)+1}}}
  if(S.pop>G.best){const a=rank(G.best);G.best=S.pop;if(rank(G.best)>a)ev.push(['rank',rank(G.best)]);for(const k in THING)if(THING[k].at&&a>=0&&THING[k].at<=G.best&&!(G.told||(G.told={}))[k]){G.told[k]=1;ev.push(['new',k])}}
  if(G.day%30===0){const u=G.due,net=u.r+u.c+u.i-u.out;G.money=Math.round(G.money+net);G.last={...u,net};G.due={r:0,c:0,i:0,out:0};ev.push(['month',net]);if(G.money<0){G.red=(G.red||0)+1;ev.push(['red',G.red]);if(G.red>=6&&!G.lost){G.lost=1;ev.push(['lost'])}}else G.red=0}}
const rank=p=>{let k=0;RANK.forEach((r,i)=>{if(p>=r[0])k=i});return k};
/** The one thing that holds the city back now, as [key, words, a place]. */
function advice(){const first=f=>{const b=G.list.find(f);return b?[b.x,b.y]:null};const z=S.far+S.empty.r+S.empty.c+S.empty.i+G.list.filter(b=>b.z).length;
  if(G.money<0)return['money',t('The purse is empty. Raise a tax or pull down what costs upkeep.','Kasa boş. Vergiyi artır ya da gideri olan bir şeyi yık.')];
  if(!z)return['zone',t('Draw a road, then colour homes beside it.','Yol çiz, yanına konut boya.')];
  if(!S.pw)return['power',t('Nothing is built without power. Put up a wind turbine that touches the road or the plots.','Elektriksiz inşaat olmaz. Yola ya da parsele değen bir rüzgâr türbini kur.')];
  if(S.dark||S.pw-S.up<Math.max(4,S.up*.06)&&S.dr+S.dc+S.di>.4)return['power',t('Power runs short. Add another turbine.','Elektrik yetmiyor. Bir türbin daha kur.'),first(b=>b.z&&!b.pw&&!b.st)];
  if(!S.wt&&S.pop>20)return['water',t('With water, houses grow into apartments. Put a pump by the river.','Su gelince evler apartman olur. Nehir kenarına pompa kur.')];
  if(S.dry||S.wt&&S.wt-S.uw<Math.max(4,S.uw*.06))return['water',t('Water runs short. Add a pump or a tower.','Su yetmiyor. Pompa ya da kule ekle.'),first(b=>b.z&&!b.wt&&b.lv>1&&!b.st)];
  if(S.nosw)return['sewer',t('Apartments and works have nowhere to drain. Build a sewage works touching the roads.','Apartman ve sanayinin atığı gidecek yer bulamıyor. Yola değen bir arıtma tesisi kur.'),first(b=>b.z&&b.sw===0)];
  if(S.nogs)return['gas',t('Tower blocks and factories are cold. Build a gas works.','Kule blok ve fabrikalar soğuk. Doğalgaz istasyonu kur.'),first(b=>b.z&&b.gs===0)];
  if(S.pop>160&&!has('fire'))return['fire',t('No fire station. One fire can take a street.','İtfaiye yok. Bir yangın koca sokağı götürebilir.')];
  if(S.pop>320&&!has('police'))return['police',t('Shops are robbed. A police post keeps them open.','Dükkânlar soyuluyor. Karakol onları açık tutar.')];
  const k=[['r',S.dr],['c',S.dc],['i',S.di]].filter(a=>S.empty[a[0]]<2).sort((a,b)=>b[1]-a[1])[0];if(k&&k[1]>.25)return['zone',k[0]==='r'?t('People want to move in. Colour more homes.','Taşınmak isteyen var. Konut boya.'):k[0]==='c'?t('People want shops. Colour a few plots red.','Halk dükkân istiyor. Birkaç parseli kırmızı boya.'):t('People need work. Colour works, away from homes.','Halka iş gerek. Sanayi boya, konuttan uzağa.')];
  if(S.net<0)return['money',t('You spend more than you earn.','Gelirinden çok harcıyorsun.')];
  const low=G.list.find(b=>b.z==='r'&&b.lv===1&&b.pw&&b.wt&&val[I(b.x,b.y)]<40);if(low&&S.pop>60)return['value',t('The land here is too cheap for apartments. A park lifts it.','Burada arsa apartman için fazla ucuz. Bir park değerini artırır.'),[low.x,low.y]];
  if(S.far>1)return['far',t('Some plots are too far from a road. Two plots away is the most.','Bazı parseller yola uzak. En çok iki parsel uzak olabilir.')];
  return null}
// ---- keeping
const pack=a=>{let s='',n=0,c=a[0];const e=()=>{s+=(n>1?n:'')+String.fromCharCode(97+c)};for(const v of a){if(v===c)n++;else{e();c=v;n=1}}e();return s},unpack=(s,a)=>{let i=0;for(const m of s.matchAll(/(\d*)([a-z])/g)){const n=m[1]?+m[1]:1,v=m[2].charCodeAt(0)-97;for(let q=0;q<n&&i<a.length;q++)a[i++]=v}return a};
const out=()=>{const g={...G};for(const k of['ter','tree','kind','z'])g[k]=pack(G[k]);delete g.b;g.list=G.list.map(b=>({...b,fill:b.fill==null?undefined:Math.round(b.fill*100)/100}));return JSON.stringify(g)};
function load(s){const g=JSON.parse(s);if(!g||g.v!==1)return null;size(g.N||48);for(const k of['ter','tree','kind','z'])g[k]=unpack(g[k],new Uint8Array(N*N));g.b=new Int32Array(N*N).fill(-1);g.due=g.due||{r:0,c:0,i:0,out:0};G=g;g.list=g.list.filter(b=>b.z||info(b));for(let i=0;i<N*N;i++)if(g.kind[i]===3)g.kind[i]=0;g.list.forEach((b,k)=>plot(b,i=>{g.b[i]=k;g.kind[i]=3}));after();return G}
return{get N(){return N},I,on,D4,ZK,get G(){return G},set G(g){size(g.N||48);G=g;after()},get S(){return S},get val(){return val},get dirt(){return dirt},get near(){return near},get care(){return care},fresh,load,out,day,road,zoner,lay,bars,build,wipe,at,kind,info,needs,advice,rank,after,count,raise,plot,ev,mood,nets:()=>nets,rnd,borrow,month,winter}})();
