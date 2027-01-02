/* Handful of World: the ground. Every tile lies in flat arrays; what changes is marked so that only that is painted again. */
'use strict';
const ZS=4,CH=32;/* a zone is 4x4 tiles, a painted piece 32x32 */
let W=0,H=0,N=0,ZW=0,ZH=0;
/* lev height step, bio biome, top what lies over it, obj what grows, og its life, lav lava, fire how long it burns, tmp warmth, isl island, zon the village that owns a zone, bat building */
let lev,bio,top_,obj,og,lav,fire,tmp,isl,zon,bat,fld;
let fires=[],lavas=[],goos=[],islDirty=true,islN=0,islSize=[0];
/* what the painter must see again: pieces whose shape changed, rows whose colour changed, pieces whose trees changed */
const DIRTY={mesh:new Uint8Array(0),prop:new Uint8Array(0),r0:1e9,r1:-1,zone:true,cw:0};
const at=(x,y)=>y*W+x,inW=(x,y)=>x>=0&&y>=0&&x<W&&y<H;
function newArrays(w,h){W=w;H=h;N=w*h;ZW=w/ZS;ZH=h/ZS;lev=new Uint8Array(N);bio=new Uint8Array(N);top_=new Uint8Array(N);obj=new Uint8Array(N);og=new Uint8Array(N);lav=new Uint8Array(N);fire=new Uint8Array(N);tmp=new Int8Array(N);isl=new Uint16Array(N);zon=new Uint16Array(ZW*ZH);bat=new Uint16Array(N);fld=new Uint8Array(N);fires=[];lavas=[];goos=[];DIRTY.cw=Math.ceil(w/CH);const c=DIRTY.cw*Math.ceil(h/CH);DIRTY.mesh=new Uint8Array(c).fill(1);DIRTY.prop=new Uint8Array(c).fill(1);DIRTY.r0=0;DIRTY.r1=h-1;DIRTY.zone=true;islDirty=true}
const zAt=(x,y)=>(y/ZS|0)*ZW+(x/ZS|0);
/* ---- what a tile looks like and how high it stands ---- */
const SNOWY=new Set([BI.ice,BI.tundra]),REDH=new Set([BI.desert,BI.savanna,BI.tide,BI.citrus]),DARKH=new Set([BI.ember,BI.blight,BI.star,BI.ash]);
function matOf(i){if(lav[i])return MA.lava;const q=top_[i],l=lev[i];if(q){if(q===TOP.road)return MA.road;if(q===TOP.field)return fld[i]>110?MA.ripe:MA.field;if(q===TOP.ice)return MA.icew;if(q===TOP.burnt)return MA.burnt;if(q===TOP.goo)return MA.goo;if(q===TOP.tnt)return MA.tnt;if(q===TOP.bomblet)return MA.bomblet;if(q===TOP.mine)return MA.mine;if(q===TOP.wall)return MA.wall;if(q===TOP.acid)return MA.acid;if(q===TOP.bridge)return MA.bridge;if(q===TOP.crack)return MA.crack;if(q===TOP.glass)return MA.glass;if(q===TOP.floor)return MA.floor}
  if(l<4)return l;const b=bio[i];if(l===4)return MA['b'+b];if(l===5)return MA['h'+b];if(l===6)return SNOWY.has(b)?MA.ihill:REDH.has(b)?MA.rhill:DARKH.has(b)?MA.dhill:MA.hill;return l===7?(SNOWY.has(b)?MA.peak:MA.mount):MA.peak}
/** Height of the ground, in tiles. Hills and mountains are broken into small ledges. */
function yOf(i){let y=LY[lev[i]];if(lev[i]>=6)y+=(h2(i%W,i/W|0)*3|0)*(lev[i]>=7?.35:.15);if(top_[i]===TOP.wall)y+=.9;else if(top_[i]===TOP.bridge)y=.1;if(lav[i])y=Math.max(y,0)+.05*lav[i];return y}
const yAt=(x,y)=>{const a=clamp(x|0,0,W-1),b=clamp(y|0,0,H-1);return yOf(b*W+a)};
function paintT(i){const y=i/W|0;if(y<DIRTY.r0)DIRTY.r0=y;if(y>DIRTY.r1)DIRTY.r1=y}
function shapeT(i){const x=i%W,y=i/W|0,cx=x/CH|0,cy=y/CH|0;DIRTY.mesh[cy*DIRTY.cw+cx]=1;if(x%CH===0&&cx)DIRTY.mesh[cy*DIRTY.cw+cx-1]=1;if(x%CH===CH-1&&x<W-1)DIRTY.mesh[cy*DIRTY.cw+cx+1]=1;if(y%CH===0&&cy)DIRTY.mesh[(cy-1)*DIRTY.cw+cx]=1;if(y%CH===CH-1&&y<H-1)DIRTY.mesh[(cy+1)*DIRTY.cw+cx]=1;propT(i);paintT(i)}
const propT=i=>{DIRTY.prop[((i/W|0)/CH|0)*DIRTY.cw+(i%W/CH|0)]=1};
/* ---- asking ---- */
const wet=i=>lev[i]<3&&top_[i]!==TOP.ice&&top_[i]!==TOP.bridge&&top_[i]!==TOP.glass,deepW=i=>lev[i]<2&&top_[i]!==TOP.ice&&top_[i]!==TOP.bridge&&top_[i]!==TOP.glass;
/** Can one walk there? The shore is waded; mountains are slow, peaks are for those who climb. */
const walk=(i,climb)=>!deepW(i)&&(lev[i]<8||climb)&&top_[i]!==TOP.wall&&!(obj[i]&&OBJ[obj[i]].g==='x');
const costT=i=>top_[i]===TOP.road||top_[i]===TOP.bridge?.6:lev[i]===2&&wet(i)?3:lev[i]===6?1.7:lev[i]>=7?3.4:lav[i]?30:fire[i]?8:bat[i]?4:obj[i]&&OBJ[obj[i]].g==='t'?1.5:1;
const soil=i=>(lev[i]===4||lev[i]===5)&&!lav[i];
/* ---- changing ---- */
function setLev(i,l){l=clamp(l,0,8);if(lev[i]===l)return;const was=lev[i];lev[i]=l;if(l<4||l>5){if(obj[i]&&(l<3||OBJ[obj[i]].g!=='m'))obj[i]=0}if(top_[i]===TOP.ice&&l>2||top_[i]===TOP.bridge&&l!==2||l<3&&top_[i]&&top_[i]!==TOP.ice)top_[i]=0;if(l<3){lavOff(i);fire[i]=0}if(l===4&&was<4&&!bio[i])bio[i]=0;if(bat[i]&&(l<3||l>6)){const b=BL[bat[i]];if(b)hurtB(b,b.max*.5)}if((was<2)!==(l<2)||(was<3)!==(l<3)||(was>7)!==(l>7))islDirty=true;shapeT(i)}
function setBio(i,b){if(bio[i]===b)return;bio[i]=b;if(top_[i]===TOP.burnt||top_[i]===TOP.acid)top_[i]=0;const o=obj[i];if(o&&OBJ[o].g!=='m'&&OBJ[o].g!=='x'&&!BIO[b].t.includes(OBJ[o].k)&&!BIO[b].f.includes(OBJ[o].k)){obj[i]=0;propT(i)}paintT(i)}
function setTop(i,q){if(top_[i]===q)return;const a=top_[i];top_[i]=q;if(q===TOP.field)fld[i]=0;if(a===TOP.wall||q===TOP.wall||a===TOP.bridge||q===TOP.bridge||a===TOP.ice||q===TOP.ice){islDirty=true;shapeT(i)}else paintT(i)}
function setObj(i,o,g){if(obj[i]===o)return;const x=obj[i]&&OBJ[obj[i]].g==='x'||o&&OBJ[o].g==='x';obj[i]=o;og[i]=o?g===undefined?OBJ[o].hp:g:0;if(x){islDirty=true;if(o&&OBJ[o].g==='x')VENT.add(i);else VENT.delete(i)}propT(i)}
const VENT=new Set();
function ignite(i,n){if(fire[i]||wet(i)||lav[i]||top_[i]===TOP.road||top_[i]===TOP.burnt)return;if(!obj[i]&&!bat[i]&&!soil(i)&&top_[i]!==TOP.field)return;fire[i]=n||30+ri(30);fires.push(i)}
function lavOff(i){if(lav[i]){lav[i]=0;shapeT(i)}}
function addLava(i,n){if(lev[i]<3&&top_[i]!==TOP.ice){if(hit(.5)){setLev(i,lev[i]+1);if(lev[i]>=3)setBio(i,BI.bare)}fxAt(i,'steam');return}if(!lav[i])lavas.push(i);lav[i]=Math.min(4,lav[i]+n);if(obj[i]&&OBJ[obj[i]].g!=='x')setObj(i,0);if(top_[i])setTop(i,0);shapeT(i)}
/** Runs f over the round (or square) brush. */
function brush(x,y,r,f,sq){const a=Math.ceil(r);for(let j=-a;j<=a;j++)for(let i=-a;i<=a;i++){if(!sq&&i*i+j*j>r*r+.6)continue;const u=x+i,v=y+j;if(inW(u,v))f(at(u,v),u,v,Math.hypot(i,j))}}
/* ---- islands: what can be reached on foot ---- */
const STACK=new Int32Array(512*512);
function findIslands(){islDirty=false;isl.fill(0);islN=0;islSize=[0];for(let s=0;s<N;s++){if(isl[s]||!walk(s))continue;islN++;let n=0,p=0;STACK[p++]=s;isl[s]=islN;while(p){const i=STACK[--p],x=i%W;n++;if(x>0&&!isl[i-1]&&walk(i-1)){isl[i-1]=islN;STACK[p++]=i-1}if(x<W-1&&!isl[i+1]&&walk(i+1)){isl[i+1]=islN;STACK[p++]=i+1}if(i>=W&&!isl[i-W]&&walk(i-W)){isl[i-W]=islN;STACK[p++]=i-W}if(i<N-W&&!isl[i+W]&&walk(i+W)){isl[i+W]=islN;STACK[p++]=i+W}}islSize[islN]=n}}
/* ---- the way: A* with a small heap; its work is limited in every beat ---- */
let gS,fS,stamp,from_,stampN=0,pathBudget=0;const HEAP=new Int32Array(20000);let hn=0;
function pathInit(){gS=new Float32Array(N);fS=new Float32Array(N);stamp=new Uint32Array(N);from_=new Int32Array(N);stampN=0}
function hPush(i){let c=hn++;while(c){const p=c-1>>1;if(fS[HEAP[p]]<=fS[i])break;HEAP[c]=HEAP[p];c=p}HEAP[c]=i}
function hPop(){const r=HEAP[0],l=HEAP[--hn];let c=0;for(;;){let k=2*c+1;if(k>=hn)break;if(k+1<hn&&fS[HEAP[k+1]]<fS[HEAP[k]])k++;if(fS[HEAP[k]]>=fS[l])break;HEAP[c]=HEAP[k];c=k}HEAP[c]=l;return r}
/** Is the straight line free? */
function lineFree(x0,y0,x1,y1,climb){let x=x0|0,y=y0|0;const X=x1|0,Y=y1|0,dx=Math.abs(X-x),dy=-Math.abs(Y-y),sx=x<X?1:-1,sy=y<Y?1:-1;let e=dx+dy,c=0;for(;;){const i=y*W+x;if(!walk(i,climb)||lav[i])return false;c+=costT(i)-1;if(c>9)return false;if(x===X&&y===Y)return true;const q=2*e;if(q>=dy){e+=dy;x+=sx}if(q<=dx){e+=dx;y+=sy}}}
/** Gives the way as tiles from the next one on, null when there is none, 0 when there is no time now. */
function findPath(a,b,climb,cap=2600){if(a===b)return[];if(pathBudget<=0)return 0;if(!walk(b,climb))return null;if(!climb&&isl[a]&&isl[b]&&isl[a]!==isl[b])return null;stampN++;hn=0;const bx=b%W,by=b/W|0;gS[a]=0;fS[a]=0;stamp[a]=stampN;from_[a]=-1;hPush(a);let n=0,best=a,bd=1e9;while(hn&&n<cap){const i=hPop();n++;if(i===b){best=i;bd=0;break}const x=i%W,y=i/W|0,g=gS[i],d=Math.abs(x-bx)+Math.abs(y-by);if(d<bd){bd=d;best=i}for(let k=0;k<8;k++){const u=x+DX[k],v=y+DY[k];if(u<0||v<0||u>=W||v>=H)continue;const j=v*W+u;if(!walk(j,climb))continue;if(k>3&&(!walk(y*W+u,climb)||!walk(v*W+x,climb)))continue;const c=g+costT(j)*(k>3?1.414:1);if(stamp[j]===stampN&&gS[j]<=c)continue;gS[j]=c;stamp[j]=stampN;from_[j]=i;const ax=Math.abs(u-bx),ay=Math.abs(v-by);fS[j]=c+(Math.max(ax,ay)+.4*Math.min(ax,ay))*.95;if(hn<19990)hPush(j)}}
  pathBudget-=n;const r=[];for(let i=best;i!==a&&i!==-1;i=from_[i])r.push(i);r.reverse();return r.length?r:null}
const DX=[1,-1,0,0,1,1,-1,-1],DY=[0,0,1,-1,1,-1,1,-1];
/* ---- making a world ---- */
const SHAPES=[['earth','The real world','Gerçek dünya'],['lands','Continents','Kıtalar'],['isle','One great island','Tek büyük ada'],['isles','Many islands','Takımadalar'],['ring','Ring of land','Halka'],['twins','Two shores','İki yaka'],['lakes','Land of lakes','Göller ülkesi'],['spine','Long mountain','Uzun dağ'],['spiral','Spiral','Sarmal'],['hand','The hand','El'],['cross','Four corners','Dört köşe'],['plain','Wide plain','Engin ova'],['sea','Empty sea','Boş deniz']].map(a=>({k:a[0],n:[a[1],a[2]]}));
const SIZES=[['s',96,'Pinch','Tutam'],['m',160,'Palm','Avuç'],['l',224,'Handful','Koca avuç'],['xl',320,'Two hands','İki avuç'],['xxl',416,'Two arms','İki kucak']].map(a=>({k:a[0],s:a[1],n:[a[2],a[3]]}));
function shapeMask(k,u,v,nz){const d=Math.hypot(u,v),e=Math.max(Math.abs(u),Math.abs(v));const edge=clamp((1-e)*5,0,1);let m=0;
  if(k==='earth')return earthLand(lonAt(u),latAt(v))?1:0;
  if(k==='lands')m=.56-.25*e*e;else if(k==='isle')m=.92-d*.82;else if(k==='isles')m=.47+.16*Math.sin(u*9+nz*5)*Math.sin(v*9-nz*4);else if(k==='ring')m=.8-Math.abs(d-.62)*2.1;else if(k==='twins')m=.35+Math.abs(u)*.6-.3*d*d+.06*Math.sin(v*7);else if(k==='lakes')m=.68-.16*e*e-(nz<.36?.25:0);else if(k==='spine')m=.95-Math.abs(v+.18*Math.sin(u*4))*1.25-.2*u*u;
  else if(k==='spiral'){const a=Math.atan2(v,u),q=((d*2.1-a/TAU+2)%1);m=.22+(1-Math.abs(q-.5)*2)*.55+(d<.15?.3:0)}else if(k==='cross')m=.9-Math.hypot(Math.abs(u)-.52,Math.abs(v)-.52)*1.5;else if(k==='plain')m=.6-.08*e;else if(k==='sea')return 0;
  else if(k==='hand'){let q=1-Math.hypot(u*1.35+.06,(v-.38)*1.3)*1.55;const f=(x0,y0,x1,y1,r)=>{const dx=x1-x0,dy=y1-y0,k=clamp(((u-x0)*dx+(v-y0)*dy)/(dx*dx+dy*dy),0,1);q=Math.max(q,1-Math.hypot(u-x0-dx*k,v-y0-dy*k)/r*.55)};f(-.32,.1,-.5,-.5,.13);f(-.1,0,-.16,-.78,.135);f(.12,0,.14,-.8,.135);f(.32,.12,.44,-.58,.12);f(.35,.5,.8,.02,.14);m=.24+q*.62}
  return m*edge}
/** Draws a whole new ground. o: shape, size, seed, rough, ore, wonders (0..3), warm (-2..2), bare */
function genWorld(o){seedR(o.seed);const s=o.size,real=o.shape==='earth',ew=Math.min(512,Math.round(s*2/16)*16);newArrays(real?ew:s,real?Math.round(ew/32)*16:s);pathInit();const a=noiser(o.seed%997+1),b=noiser(o.seed%991+77),c=noiser(o.seed%983+311),wp=noiser(o.seed%977+555),sc=s/160,E=new Float32Array(N),rough=o.rough??1;
  for(let y=0;y<H;y++)for(let x=0;x<W;x++){const i=at(x,y),u=x/W*2-1,v=y/H*2-1,wx=x+14*(wp(x/22,y/22,2)-.5),wy=y+14*(wp(x/22+9,y/22-5,2)-.5),n=a(wx/(26*sc**.5),wy/(26*sc**.5),5);let e=shapeMask(o.shape,u,v,n);if(real){const lo=lonAt(u+(wx-x)/W*.5),la=latAt(v+(wy-y)/H*.5),l=earthLand(lo,la),hl=l?earthHill(lo,la):0;e=l?.535+(n-.5)*.2+hl*(.22+.16*rough):.34+(n-.5)*.08;E[i]=e}else{if(o.shape!=='sea'&&o.shape!=='plain')e=e*.62+(n-.5)*(.75+.2*rough)+.17;else if(o.shape==='plain')e+=(n-.5)*.18;
    const ridge=1-Math.abs(b(x/(30*sc**.5),y/(30*sc**.5),4)*2-1);if(e>.52&&o.shape!=='plain')e+=Math.max(0,ridge-.72)*rough*1.5*clamp((e-.52)*6,0,1);E[i]=e}const edge=Math.min(x,y,W-1-x,H-1-y);if(edge<3)e=Math.min(e,.3);E[i]=e;
    lev[i]=e<.34?0:e<.43?1:e<.475?2:e<.5?3:e<.6?4:e<.73?5:e<.8?6:e<.9?7:8}
  // rivers run from the heights down to the sea
  if(o.shape!=='sea'){for(let r=0,done=0;r<60&&done<(3+s/40)*rough;r++){let x=ri(W),y=ri(H),i=at(x,y);if(lev[i]<5)continue;const way=[],seen=new Set();let ok=false;for(let n=0;n<s*1.5;n++){way.push(i);seen.add(i);if(lev[i]<3){ok=true;break}let m=1e9,j=-1;for(let k=0;k<4;k++){const u=i%W+DX[k],v=(i/W|0)+DY[k];if(!inW(u,v))continue;const q=at(u,v);if(seen.has(q))continue;const z=E[q]+h2(q,r)*.035;if(z<m){m=z;j=q}}if(j<0)break;i=j}if(!ok||way.length<12)continue;done++;way.forEach((q,n)=>{lev[q]=2;if(n>way.length*.4)for(let k=0;k<2;k++){const j=q+(k?W:1);if(j<N&&lev[j]>2&&hit(.6))lev[j]=2}for(let k=0;k<4;k++){const u=q%W+DX[k],v=(q/W|0)+DY[k];if(inW(u,v)&&lev[at(u,v)]>5)lev[at(u,v)]=5}})}}
  // biomes: patches around points, each point asks warmth and wetness what it may be
  const cell=real?11:Math.max(13,18*sc**.35),pts=[],warm=o.warm||0,wond=o.wonders??1;for(let y=-1;y<=H/cell+1;y++)for(let x=-1;x<=W/cell+1;x++){const px=(x+.15+.7*R())*cell,py=(y+.15+.7*R())*cell,lat=1-py/H,lon=lonAt(px/W*2-1),phi=latAt(py/H*2-1),tt=clamp((real?1.04-Math.abs(phi)/72+(b(px/40,py/40,2)-.5)*.2:1.02-lat*.98+(b(px/40,py/40,2)-.5)*.75)+warm*.22,0,1.2),m=c(px/34,py/34,3);let k;
      if(tt<.13)k='ice';else if(tt<.27)k=m>.5?'pine':'tundra';else if(tt<.46)k=m>.58?'pine':m>.46?'birch':m>.38?'maple':'meadow';else if(tt<.72)k=m>.64?'swamp':m>.57?'bamboo':m>.5?'sakura':m>.43?'meadow':m>.38?'lavender':m>.33?'citrus':'salt';else k=m>.56?'jungle':m>.48?'tide':m>.4?'savanna':'desert';
      if(hit([0,.06,.22,.8][wond]))k=pick(['shroom','sugar','crystal','ember','blight','glimmer','honey','brass','bonel','star','paper']);if(real&&inBox(EARTH.sand,lon,phi))k='desert';else if(real&&inBox(EARTH.green,lon,phi))k='jungle';else if(real&&k==='desert')k='savanna';pts.push([px,py,BI[k]])}
  const gw=Math.round(W/cell+3);for(let y=0;y<H;y++)for(let x=0;x<W;x++){const i=at(x,y),wx=x+9*(wp(x/9,y/9,3)-.5)*2,wy=y+9*(wp(x/9+40,y/9,3)-.5)*2;let m=1e9,q=0;const gx=Math.floor(wx/cell)+1,gy=Math.floor(wy/cell)+1;for(let j=-1;j<=1;j++)for(let k=-1;k<=1;k++){const p=pts[(gy+j)*gw+gx+k];if(!p)continue;const d=(p[0]-wx)**2+(p[1]-wy)**2;if(d<m){m=d;q=p[2]}}bio[i]=o.bare?0:q;tmp[i]=clamp(BIO[bio[i]].w-Math.max(0,lev[i]-5)*7,-60,90)}
  if(!o.bare){for(let i=0;i<N;i++){if(lev[i]<4&&lev[i]!==3)continue;const B=BIO[bio[i]],x=i%W,y=i/W|0,cl=c(x/7,y/7,2);if(lev[i]===3){if(hit(.012))obj[i]=hit(.5)?OB.shell:OB.palm}else if(lev[i]<6){if(B.t.length&&hit(B.den*clamp((cl-.3)*3.4,0,2.2)))obj[i]=OB[pick(B.t)];else if(B.f.length&&hit(.09))obj[i]=OB[pick(B.f)];else if(hit(.006*(o.ore??1)))obj[i]=oreAt(lev[i])}else if(lev[i]<8&&hit(.055*(o.ore??1)))obj[i]=oreAt(lev[i]);if(obj[i])og[i]=OBJ[obj[i]].hp}}
  VENT.clear();findIslands();DIRTY.mesh.fill(1);DIRTY.prop.fill(1);DIRTY.r0=0;DIRTY.r1=H-1}
const oreAt=l=>{const q=R();return l<6?(q<.85?OB.rock:OB.copper):q<.5?OB.rock:q<.72?OB.copper:q<.9?OB.iron:q<.96?OB.goldo:q<.99?OB.gem:OB.starm};
/* ---- the slow life of the ground: some tiles in every beat ---- */
function groundTick(){const n=N>>7,A=WD.age,law=WD.law,cold=WD.warm;for(let q=0;q<n;q++){const i=ri(N),l=lev[i];if(l<3){/* water freezes and thaws */const c=(tmp[i]||8)+cold;if(top_[i]===TOP.ice){if(c>-3&&hit(.2))setTop(i,0)}else if(c<-12&&l>0&&hit(.06)&&!top_[i])setTop(i,TOP.ice);continue}
    if(top_[i]===TOP.burnt){if(hit(.12))setTop(i,0);continue}if(top_[i]===TOP.acid||top_[i]===TOP.crack){if(hit(.08))setTop(i,0);continue}if(top_[i]===TOP.field){if(!A.ice)fld[i]=Math.min(255,fld[i]+30+ri(30)*(A.rich?2:1)*(A.poor?.4:1));paintT(i);continue}
    if(l>5){if(law.ore&&l<8&&!obj[i]&&hit(.0035))setObj(i,oreAt(l));continue}if(l===3||top_[i]||bat[i]||lav[i])continue;const b=bio[i],B=BIO[b];
    if(law.spread&&b&&(!B.ex||law.exspread)&&hit(B.ex?.12:.3)){const k=ri(4),x=i%W+DX[k],y=(i/W|0)+DY[k];if(inW(x,y)){const j=at(x,y);if(soil(j)&&!top_[j]&&(bio[j]===0||bio[j]===BI.ash&&hit(.2)||B.ex&&!BIO[bio[j]].ex&&law.exspread&&hit(.3))){setBio(j,b);tmp[j]=B.w}}}
    if(law.grow&&!obj[i]&&B.t.length+B.f.length){const x=i%W,y=i/W|0;let c=0;for(let k=0;k<8;k++)if(inW(x+DX[k],y+DY[k])){const o=obj[at(x+DX[k],y+DY[k])];if(o&&OBJ[o].g==='t')c++}const wetk=A.wet?1.6:1;if(B.t.length&&c<4&&hit(B.den*(c?.5:.12)*wetk))setObj(i,OB[pick(B.t)]);else if(B.f.length&&hit(.035*wetk))setObj(i,OB[pick(B.f)])}}
}
/* ---- fire, lava, devourers: only what is alive is looked at ---- */
function hotTick(){const law=WD.law;if(fires.length){const keep=[];for(const i of fires){if(!fire[i])continue;if(--fire[i]===0||WD.rain>0&&hit(.12)){fire[i]=0;if(obj[i]&&OBJ[obj[i]].g!=='m'&&OBJ[obj[i]].g!=='x')setObj(i,0);if(soil(i)&&!bat[i])setTop(i,TOP.burnt);paintT(i);continue}keep.push(i);if(bat[i]&&hit(.25)){const b=BL[bat[i]];if(b)hurtB(b,3)}
      if(law.fire&&hit(.055)){const k=ri(8),x=i%W+DX[k],y=(i/W|0)+DY[k];if(inW(x,y)){const j=at(x,y),o=obj[j];if(!fire[j]&&(o&&OBJ[o].g==='t'&&hit(.75)||o&&OBJ[o].g==='f'&&hit(.35)||bat[j]&&hit(.4)||top_[j]===TOP.field&&hit(.5)||soil(j)&&BIO[bio[j]].w>22&&hit(.12)||soil(j)&&hit(.05)))ignite(j);if(top_[j]===TOP.tnt||top_[j]===TOP.bomblet)boomT(j)}}}fires=keep}
  if(lavas.length&&WD.tick%4===0){const keep=[];for(const i of lavas){if(!lav[i])continue;const x=i%W,y=i/W|0;let moved=false;if(lav[i]>1){const k=ri(4),u=x+DX[k],v=y+DY[k];if(inW(u,v)){const j=at(u,v);if(!lav[j]&&yOf(j)<=yOf(i)+.02||lav[j]&&lav[j]<lav[i]-1){lav[i]--;addLava(j,1);shapeT(i);moved=true}}}
      if(hit(.3))for(let k=0;k<4;k++){const u=x+DX[k],v=y+DY[k];if(inW(u,v)){const j=at(u,v);if(obj[j]||bat[j]||top_[j]===TOP.field)ignite(j);if(top_[j]===TOP.tnt||top_[j]===TOP.bomblet)boomT(j)}}
      if(!moved&&hit(lav[i]===1?.012:.004)||WD.rain>0&&hit(.05)){lav[i]--;if(!lav[i]){shapeT(i);if(lev[i]<6&&hit(.35))setLev(i,lev[i]+1);else{setBio(i,BI.bare);setTop(i,TOP.burnt)}fxAt(i,'steam');continue}shapeT(i)}keep.push(i)}lavas=keep}
  if(goos.length&&WD.tick%3===0){const keep=[];for(const i of goos){if(top_[i]!==TOP.goo)continue;if(hit(.35)){const k=ri(4),x=i%W+DX[k],y=(i/W|0)+DY[k];if(inW(x,y)){const j=at(x,y);if(top_[j]!==TOP.goo&&lev[j]>2&&top_[j]!==TOP.wall){setObj(j,0);if(bat[j]&&BL[bat[j]])hurtB(BL[bat[j]],20);setTop(j,TOP.goo);keep.push(j)}}}if(hit(.1)){if(lev[i]>3)setLev(i,lev[i]-1);if(lev[i]<=3||hit(.3)){setTop(i,0);setLev(i,2);continue}}if(goos.length>2500&&hit(.3)){setTop(i,0);continue}keep.push(i)}goos=keep}
  if(VENT.size&&WD.tick%10===0)for(const i of VENT){const o=obj[i];if(o===OB.volc){if(hit(WD.age.fire?.05:.012)){for(let n=0;n<3+ri(6);n++)fling('lavab',i%W+.5,(i/W|0)+.5,yOf(i)+1.5,rr(-3,3),rr(-3,3),rr(5,9));addLava(i,0);brush(i%W,i/W|0,1,j=>{if(j!==i)addLava(j,2)});fxAt(i,'smoke');quake(.15)}}else if(o===OB.geyser){if(hit(.12)){fxAt(i,'geyser');WD.rainAt(i%W,i/W|0,2)}}else if(o===OB.seep){if(hit(.06))for(let n=0;n<4;n++)fling('acidb',i%W+.5,(i/W|0)+.5,yOf(i)+1,rr(-2,2),rr(-2,2),rr(4,6))}else if(o===OB.heart){if(hit(.35)){const x=(i%W)+ri(9)-4,y=(i/W|0)+ri(9)-4;if(inW(x,y)&&soil(at(x,y)))setBio(at(x,y),BI.blight)}if(hit(.02)&&kindN('wormy')<40)spawn('wormy',i%W+rr(-1,2),(i/W|0)+rr(-1,2))}}
}
