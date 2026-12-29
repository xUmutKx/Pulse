/* How a world comes to be. genWorld is a generator: it stops now and then so that the page can breathe, and gives [share done, words]. Columns lie one after another: i=x*H+y. */
'use strict';
const SIZES=[[1600,500],[2600,750],[4000,1000]],GENV=1;
const pack=(k,part)=>k<<4|part;
function blankWorld(W_,H_){const n=W_*H_;return{w:W_,h:H_,tile:new Uint8Array(n),wall:new Uint8Array(n),liq:new Uint8Array(n),meta:new Uint8Array(n),wire:new Uint8Array(n),fog:new Uint8Array(n),surf:new Int16Array(W_),bio:new Uint8Array(W_),lay:[],chests:new Map(),time:9*3600*.25|0,day:0,flags:{},npc:[],homes:{}}}
/* liquids: two high bits the kind (1 water, 2 lava, 3 honey), six low bits how much, 0..63 */
const LIQ=(k,n)=>k<<6|n;
function layerOf(w,y){const l=w.lay;let i=0;while(i<7&&y>=l[i])i++;return i}
const LOOT=[ // by layer: goods [key,min,max,share], treasures in turn
 {g:[['torch',5,12,.8],['rope',20,50,.6],['heal1',1,3,.6],['copperbar',3,8,.6],['arrow',20,50,.5],['acorn',3,8,.4],['bread',1,3,.4]],t:['curvestick','ghostscythe','fishcharm','woodbow']},
 {g:[['torch',8,16,.8],['rope',30,60,.6],['heal1',2,4,.7],['ironbar',4,9,.6],['arrow',25,60,.5],['bomb',2,5,.4],['recall',1,2,.4],['cloth',2,5,.4]],t:['windjug','boots','manaband','hook','ghostscythe','fishcharm']},
 {g:[['torch',10,20,.7],['heal1',3,5,.7],['silverbar',4,9,.6],['bomb',3,8,.5],['recall',1,3,.5],['stardust',2,5,.4],['pswift',1,2,.4],['pore',1,2,.4]],t:['horseshoe','shield','minerglove','regenband','boots','windjug']},
 {g:[['icetorch',10,20,.6],['heal2',1,3,.7],['goldbar',4,9,.6],['shard',5,12,.7],['plight',1,2,.5],['jade',2,5,.5],['powder',1,2,.3]],t:['eyebead','manaband','sagebead','compass','minerglove','shield']},
 {g:[['jadetorch',10,20,.6],['heal2',2,4,.7],['pearl',1,3,.7],['moonbar',2,6,.5],['pgill',1,3,.6],['glowworm',2,6,.5]],t:['gills','fishcharm','magnet','thornbelt','moonhook']},
 {g:[['bonetorch',10,20,.6],['heal2',2,5,.8],['duskbar',3,7,.5],['bone',15,40,.7],['ghost',2,6,.6],['bonearrow',30,80,.5],['goldkey',1,1,.35]],t:['warband','quiver','spiritbell','khanblade','ongbone']},
 {g:[['heal2',3,6,.8],['emberheart',2,5,.7],['emberbar',2,6,.4],['plava',1,3,.7],['obsidian',5,15,.5],['emberbud',1,4,.5]],t:['lavacharm','emberring','starcloak','spiritbell']},
 {g:[['heal3',2,5,.8],['soulbit',2,6,.9],['skybar',3,8,.5],['soultorch',10,20,.6]],t:['starcloak','skyhook','dragonwings']},
 {g:[['skyfeather',1,4,.6],['stardust',5,12,.9],['heal1',2,4,.6],['pfeather',2,4,.8],['cloud',20,50,.6]],t:['kite','horseshoe','hawkwings','windjug']}]; // 8: the sky
function fillChest(w,r,x,y,l,treasure){const L=LOOT[l],a=[];const tk=treasure||L.t[(w.turn=w.turn||{},w.turn[l]=(w.turn[l]===undefined?r.i(0,L.t.length-1):w.turn[l]+1))%L.t.length];a.push([tk,1]);for(const q of L.g)if(r.c(q[3]))a.push([q[0],r.i(q[1],q[2])]);w.chests.set(x*w.h+y,a.slice(0,20))}
function*genWorld(o){
  const[WW,HH]=SIZES[o.size],w=blankWorld(WW,HH),r=RNG(seedOf(o.seed)),s0=seedOf(o.seed);w.size=o.size;w.seed=String(o.seed);w.genv=GENV;w.lay=[];
  const N=Noise(s0),N2=Noise(s0^0x5bd1e995),N3=Noise(s0^0x1b873593),tile=w.tile,wal=w.wall,liq=w.liq,meta=w.meta,I=(x,y)=>x*HH+y;
  const inb=(x,y)=>x>=2&&y>=2&&x<WW-2&&y<HH-2,get=(x,y)=>inb(x,y)?tile[I(x,y)]:T.stone,set=(x,y,k,m)=>{if(inb(x,y)){const i=I(x,y);tile[i]=k;meta[i]=m|0}},sol=(x,y)=>SOLID[get(x,y)];
  const sb=Math.round(HH*.26),sea=sb+3;w.sea=sea;const deep=HH-sb-20,fr=[0,.11,.25,.41,.56,.71,.85];w.lay=fr.map((f,i)=>Math.round(sb+20+deep*f));w.lay[0]=sb+16; // lay[0]: surface ends; lay[i]: where layer i ends and i+1 begins is lay[i]
  // --- the countries, west to east
  yield[.02,t('The sky is raised','Gök yükseliyor')];
  const oc=Math.round(WW*.045+44);let L=['birch','pine','snow','desert','canyon','marsh','blossom','glow','steppe'];for(let i=L.length-1;i>0;i--){const j=r.i(0,i);[L[i],L[j]]=[L[j],L[i]]}
  let left=[],right=[];L.forEach((b,i)=>(i%2?left:right).push(b));if(o.size){const more=['steppe','birch','pine','blossom'];if(o.size>1)more.push('desert','snow','marsh','meadow');more.forEach((b,i)=>{const a=i%2?left:right;a.splice(r.i(1,a.length),0,b)})}
  {const a=left.length<=right.length?left:right;a.splice(Math.max(2,a.length-r.i(0,1)),0,'blight');if(o.size>1){const b=a===left?right:left;b.push('blight')}}
  const seg=[...left.reverse(),'meadow',...right],wt=seg.map(b=>(b==='meadow'?1.1:1)*r.r(.85,1.15)),tot=wt.reduce((a,b)=>a+b,0),span=WW-2*oc;let px=oc;w.seg=[{b:0,x0:0,x1:oc}];
  seg.forEach((b,i)=>{const n=i===seg.length-1?WW-oc-px:Math.round(span*wt[i]/tot);w.seg.push({b:BI[b],x0:px,x1:px+n});for(let x=px;x<px+n;x++)w.bio[x]=BI[b];px+=n});w.seg.push({b:0,x0:WW-oc,x1:WW});
  // keep the start in the middle
  const home=w.seg.filter(q=>q.b===BI.meadow).sort((a,b)=>Math.abs((a.x0+a.x1)/2-WW/2)-Math.abs((b.x0+b.x1)/2-WW/2))[0],sx=(home.x0+home.x1)>>1;
  // --- the lie of the land
  const AMP=[3,7,5,9,17,14,10,26,3,12,11,10,0],amp=new Float32Array(WW),off=new Float32Array(WW);for(const q of w.seg)for(let x=q.x0;x<q.x1;x++){amp[x]=AMP[q.b];const u=(x-q.x0)/(q.x1-q.x0);off[x]=q.b===BI.glow?Math.sin(u*Math.PI)*16:q.b===BI.marsh?5:q.b===BI.canyon?-7:q.b===BI.snow||q.b===BI.pine?-6:0}
  const blur=(a,n)=>{const p=new Float32Array(WW+1);for(let i=0;i<WW;i++)p[i+1]=p[i]+a[i];return a.map((_,i)=>{const b=Math.max(0,i-n),e=Math.min(WW,i+n+1);return(p[e]-p[b])/(e-b)})},A=blur(amp,16),O=blur(off,14);
  for(let x=0;x<WW;x++){const b=w.bio[x];let v=N.f(x/64,3.3,4)*1.9;if(b===BI.canyon){v=Math.round(v*3.2)/3.2}let y=sb+O[x]+A[x]*v+N.f(x/11,9.1,2)*1.6;if(b===BI.desert)y+=Math.sin(x/13)*2.4;const e=Math.min(x,WW-1-x);if(e<oc+14){const k=clamp((oc+14-e)/22,0,1);y=lerp(y,sea-3,k);if(e<oc-8)y=sea-2+Math.pow((oc-8-e)/(oc-8),.62)*36}const d=Math.abs(x-sx);if(d<16)y=lerp(sb-1,y,clamp((d-7)/9,0,1));w.surf[x]=clamp(Math.round(y),sb-46,sb+44)}
  // --- filling the ground
  const SUB={};for(const b of BIO)SUB[b.id]=T[b.sub];
  for(let x=0;x<WW;x++){if(x%200===0)yield[.04+.22*x/WW,t('Seven layers are laid','Yedi kat seriliyor')];const b=w.bio[x],sf=w.surf[x];let bb=b,bk=BIO[b].k;const j=(N(x/9,77)*5)|0;
    for(let y=sf;y<HH;y++){const i=x*HH+y,d=y-sf,l=layerOf(w,y+j);let k=T.stone,wl=0;if(l<4){const e=(N3(y/13,x/60)*11+N3(y/5,9)*3)|0;bb=w.bio[clamp(x+e,0,WW-1)];bk=BIO[bb].k}const n=N.f(x/22,y/17,2),m=N2.f(x/30,y/24,2);
      if(l<=1){k=n>.24?T.stone:T.dirt;if(m>.36)k=T.clay;if(m<-.42)k=T.silt;wl=N3(x/18,y/14)>-.25&&d>2?W.wdirt:0;
        if(bk==='snow'){k=m>.22?T.ice:T.snow;if(wl)wl=W.wice}else if(bk==='desert'||bk==='ocean'){k=d<7+n*8?T.sand:T.sandstone;if(wl)wl=W.wsand}else if(bk==='canyon'){k=m<-.3?T.clay:T.redrock;if(wl)wl=W.wsand}else if(bk==='marsh'||bk==='glow'){k=n>.3?T.stone:T.mud;if(wl)wl=W.wmud}else if(bk==='blight'&&n>.1){k=T.blight;if(wl)wl=W.wblight}}
      else if(l===2){k=n>-.12?T.stone:m>.05?T.clay:T.dirt;wl=N3(x/20,y/16)>.12?W.wstone:0;if(bk==='snow')k=n>-.1?T.ice:T.stone;else if(bk==='desert')k=n>-.35?T.sandstone:T.sand;else if(bk==='canyon'&&n>-.2)k=T.redrock;else if(bk==='blight'&&n>-.15)k=T.blight}
      else if(l===3){k=m>.42?T.crystal:n<-.4?T.silt:T.stone;wl=N3(x/24,y/18)>.3?W.wstone:0;if(bk==='blight'&&n>.05)k=T.blight;if(bk==='snow'&&m<-.15)k=T.ice}
      else if(l===4){k=n<-.08?T.mud:m>.1?T.moss:T.stone;wl=N3(x/24,y/18)>.25?W.wmud:0}
      else if(l===5){k=m>.27?T.bonerock:n<-.36?T.ash:T.stone;wl=N3(x/24,y/18)>.3?W.wstone:0}
      else if(l===6){k=n<-.22?T.ash:T.basalt;wl=N3(x/24,y/18)>.35?W.wbasalt:0}
      else{k=T.black;if(Math.abs(N2.f(x/26,y/20,2))<.018)k=T.soul;wl=N3(x/24,y/18)>.3?W.wblack:0}
      if(d<4&&l<=1)k=SUB[b];tile[i]=k;wal[i]=wl}}
  // --- caves
  const TH=[[.05,.62],[.06,.5],[.075,.44],[.085,.36],[.075,.29],[.08,.36],[.07,.27],[.045,.34]];
  for(let x=2;x<WW-2;x++){if(x%200===0)yield[.26+.22*x/WW,t('Waters eat the caves','Sular mağaraları oyuyor')];const sf=w.surf[x],b=w.bio[x],open=N3(x/36,55)>.42&&b!==BI.ocean&&Math.abs(x-sx)>22;
    for(let y=sf;y<HH-5;y++){const d=y-sf;if(d<6&&!open)continue;const l=layerOf(w,y),h=TH[l],ed=Math.min(1,d/14);if(l===7&&y<w.lay[6]+4)continue;if(b===BI.ocean&&d<16)continue;
      if(Math.abs(N.f(x/34+40,y/21,3))<h[0]*(.5+.5*ed)||N2.f(x/44,y/27+90,3)>h[1]+(1-ed)*.3){const i=x*HH+y;tile[i]=0}}}
  const spots=(l0,l1,n,f)=>{const y0=l0<=0?sb-10:w.lay[l0-1],y1=l1>=7?HH-8:w.lay[l1];for(let i=0;i<n;i++)f(r.i(6,WW-7),r.i(y0,y1-1))};
  const NAT=new Uint8Array(256);for(const k of['dirt','stone','clay','mud','snow','ice','redrock','sandstone','blight','moss','silt','bonerock','ash','basalt','sand'])NAT[T[k]]=1;
  const vein=(x,y,k,n,on)=>{let a=x,b=y;for(let i=0;i<n;i++){for(const[p,q]of[[0,0],[1,0],[0,1],[-1,0]])if(r.c(.72)&&inb(a+p,b+q)){const z=I(a+p,b+q);if(on?on[tile[z]]:NAT[tile[z]])tile[z]=k}a+=r.i(-1,1);b+=r.i(-1,1)}};w.areaN=WW*HH/8e5;
  yield[.5,t('Ores are sown','Cevherler ekiliyor')];const ar=WW*deep/1000; // per thousand cells
  for(const[k,l0,l1,den,n]of[['coal',1,4,.09,6],['copperore',0,3,.3,6],['ironore',1,4,.26,6],['silverore',2,4,.2,6],['goldore',2,5,.17,6],['moonore',3,4,.36,5],['duskore',4,5,.18,5],['emberore',6,6,.5,6],['turquoisegem',2,3,.05,4],['ambergem',2,4,.045,4],['garnetgem',3,4,.05,4],['jadegem',3,5,.05,4]])spots(l0,l1,ar*den*(l1-l0+1)/2.6|0,(x,y)=>vein(x,y,T[k],n));
  for(const q of w.seg)if(q.b===BI.blight)for(let i=0;i<(q.x1-q.x0)*.5;i++)vein(r.i(q.x0,q.x1),r.i(sb+22,w.lay[3]),T.duskore,5);
  // ember iron also stands in the roof of the sixth layer
  // --- geodes
  const disc=(cx,cy,rx,ry,f)=>{for(let x=Math.ceil(cx-rx);x<=cx+rx;x++)for(let y=Math.ceil(cy-ry);y<=cy+ry;y++){const u=(x-cx)/rx,v=(y-cy)/ry,e=u*u+v*v;if(e<=1&&inb(x,y))f(x,y,e)}};
  const chests=[];const room=(x,y,a,b,k,wl)=>{for(let i=x;i<x+a;i++)for(let j=y;j<y+b;j++){if(!inb(i,j))continue;const e=i===x||j===y||i===x+a-1||j===y+b-1;const z=I(i,j);tile[z]=e?k:0;meta[z]=0;liq[z]=0;wal[z]=e?wal[z]:wl}};
  const put=(x,y,k,st)=>{const q=TL[T[k]];for(let i=0;i<q.w;i++)for(let j=0;j<q.h;j++)if(!inb(x+i,y+j)||tile[I(x+i,y+j)]&&!TL[tile[I(x+i,y+j)]].cut)return false;if(q.floor)for(let i=0;i<q.w;i++)if(!SOLID[get(x+i,y+q.h)])return false;for(let i=0;i<q.w;i++)for(let j=0;j<q.h;j++)set(x+i,y+j,q.id,i+j*q.w|(st||0)<<4);return true};
  const chest=(x,y,st,l,tr)=>{for(let i=0;i<2;i++)for(let j=0;j<2;j++)if(inb(x+i,y+j)){tile[I(x+i,y+j)]=0}for(let i=0;i<2;i++)if(!sol(x+i,y+2))set(x+i,y+2,T.stonebrick);if(put(x,y,'chest',st)){fillChest(w,r,x,y,l,tr);chests.push([x,y,l]);return true}};
  yield[.55,t('Crystal is grown','Billurlar büyüyor')];
  {let n=Math.round(5*w.areaN+3);spots(3,3,n,(x,y)=>{const R=r.i(7,11);if(x<R+4||x>WW-R-4)return;disc(x,y,R,R*.72,(a,b,e)=>{const z=I(a,b);if(e>.62)tile[z]=T.crystal;else{tile[z]=0;wal[z]=0}});disc(x,y,R*.72,R*.5,(a,b,e)=>{if(e>.5&&r.c(.35)&&!get(a,b)){if(sol(a,b+1))set(a,b,T.shard,r.i(0,3));else if(sol(a,b-1))set(a,b,T.shard,4+r.i(0,3))}});const fy=Math.floor(y+R*.42);for(let i=-3;i<=3;i++)set(x+i,fy+1,T.crystal);chest(x-1,fy-1,4,3)})}
  // --- the bone country: ribs
  spots(5,5,Math.round(16*w.areaN),(x,y)=>{const n=r.i(3,6),R=r.i(5,9);for(let k=0;k<n;k++){const cx=x+k*4;for(let a=.15;a<Math.PI-.15;a+=.08){const X=Math.round(cx+Math.cos(a)*1.5),Y=Math.round(y-Math.sin(a)*R+k%2);if(inb(X,Y))tile[I(X,Y)]=T.bonerock}}});
  // --- the blight's chasms
  yield[.58,t('The Blight spreads','Çürük yayılıyor')];const eggs=[];
  for(const q of w.seg)if(q.b===BI.blight){const m=(q.x1-q.x0)/4;for(let c=1;c<=3;c++){let x=q.x0+m*c+r.i(-4,4),y=w.surf[Math.round(x)]-2,end=w.lay[1]+r.i(8,24);while(y<end){const R=3+Math.abs(N(y/7,c*9))*2.4;disc(x,y,R+3,2.2,(a,b,e)=>{if(tile[I(a,b)]&&!eggs.some(g=>Math.abs(g[0]-a)<3&&Math.abs(g[1]-b)<3)){tile[I(a,b)]=T.blight;wal[I(a,b)]=W.wblight}});y++;x+=N(y/9,c*31)*.9}let yy=w.surf[Math.round(q.x0+m*c)]-3;x=q.x0+m*c;
      let X=x,Y=yy;const pts=[];{const rr=N;let a=q.x0+m*c;for(let k=yy;k<end;k++){a+=N(k/9,c*31)*.9;pts.push([a,k])}}for(const[a,b]of pts){const R=1.9+Math.abs(N(b/7,c*9))*1.6;for(let u=Math.ceil(a-R);u<=a+R;u++)if(inb(u,b)){tile[I(u,b)]=0;liq[I(u,b)]=0}}
      const last=pts[pts.length-1];disc(last[0],last[1],10,6,(a,b,e)=>{tile[I(a,b)]=e>.6?T.blight:0;wal[I(a,b)]=W.wblight});const gx=Math.round(last[0]),gy=last[1]|0;for(let i=-5;i<=5;i++)for(let j=3;j<5;j++)set(gx+i,gy+j,T.blight);put(gx-4,gy+1,'egg')&&eggs.push([gx-4,gy+1]);put(gx+2,gy+1,'egg')&&eggs.push([gx+2,gy+1])}}
  w.eggs=eggs.length;
  // --- things built long ago
  yield[.62,t('Old halls are built','Eski yapılar kuruluyor')];const alt=[];
  const altar=(x,y)=>{for(let i=-1;i<4;i++)for(let j=-2;j<2;j++)if(inb(x+i,y+j))tile[I(x+i,y+j)]=0;for(let i=-1;i<4;i++)set(x+i,y+2,T.stonebrick);if(put(x,y,'altar')){alt.push([x,y]);return true}};
  const urn=(x,y,l)=>put(x,y,'urn',l);
  spots(2,2,Math.round(9*w.areaN+3),(x,y)=>{const n=r.i(2,4);let X=clamp(x,10,WW-70);for(let k=0;k<n;k++){const a=r.i(9,14),b=r.i(6,8);room(X,y-b+7,a,b,T.claybrick,W.wclay);for(let j=0;j<3;j++){if(k)set(X,y+3+j,0)}if(k)for(let j=0;j<3;j++)set(X,y+3+j,T.door,j|3<<4);if(r.c(.5))set(X+(a>>1),y-b+9,T.torch,0);if(k===(n>>1))chest(X+3,y+4,3,2);else if(r.c(.7))urn(X+2,y+4,2);if(r.c(.6))urn(X+a-4,y+4,2);if(r.c(.35))put(X+4,y+4,'table',3);X+=a-1}});
  spots(4,4,Math.round(6*w.areaN+3),(x,y)=>{x=clamp(x,12,WW-30);room(x,y,13,8,T.birchwood,W.wbirch);for(let i=0;i<3;i++){set(x,y+4+i,0);set(x+12,y+4+i,0)}chest(x+5,y+5,1,4);urn(x+8,y+5,4);set(x+3,y+2,T.torch,4)});
  spots(6,6,Math.round(7*w.areaN+3),(x,y)=>{x=clamp(x,12,WW-30);y=Math.min(y,w.lay[6]-14);room(x,y,15,8,T.basaltbrick,W.wbasalt);for(let i=0;i<3;i++){set(x,y+4+i,0);set(x+14,y+4+i,0)}chest(x+6,y+5,6,6);set(x+3,y+2,T.torch,0);set(x+11,y+2,T.torch,0);urn(x+10,y+5,6)});
  // the great barrow of the bone country
  {const kw=66,kh=30,kx=clamp(r.c(.5)?r.i(oc+20,WW/2-90):r.i(WW/2+20,WW-oc-90),20,WW-90)|0,ky=Math.round((w.lay[4]+w.lay[5])/2-kh/2);w.barrow=[kx,ky,kw,kh];for(let x=0;x<kw;x++)for(let y=0;y<kh;y++){const z=I(kx+x,ky+y);tile[z]=T.bonebrick;wal[z]=W.wbone;liq[z]=0;meta[z]=0}
    const hole=(x,y,a,b)=>{for(let i=x;i<x+a;i++)for(let j=y;j<y+b;j++)tile[I(kx+i,ky+j)]=0};hole(16,8,34,18);for(let f=0;f<3;f++){hole(2,3+f*9,11,6);hole(kw-13,3+f*9,11,6);hole(13,5+f*9,3,4);hole(kw-16,5+f*9,3,4)}hole(0,23,2,4);hole(kw-2,23,2,4);hole(16,3,34,3);hole(30,6,4,2);
    for(let i=0;i<34;i++)if(i<14||i>19)set(kx+16+i,ky+16,T.platform,5<<4);for(let f=0;f<3;f++){chest(kx+3,ky+7+f*9,5,5);chest(kx+kw-6,ky+7+f*9,5,5);urn(kx+8,ky+7+f*9,5);set(kx+7,ky+4+f*9,T.torch,2<<4);set(kx+kw-8,ky+4+f*9,T.torch,2<<4)}
    for(let i=0;i<4;i++)set(kx+20+i*8,ky+11,T.torch,2<<4);altar(kx+31,ky+24);for(let i=0;i<34;i++)if(tile[I(kx+16+i,ky+26)]===0)set(kx+16+i,ky+26,T.bonebrick);for(const i of[18,19,46,47])set(kx+i,ky+25,T.spike)}
  // the black hall with the seal
  {const kw=96,kh=36,kx=(WW-kw)/2|0,ky=HH-10-kh;w.hall=[kx,ky,kw,kh];for(let x=0;x<kw;x++)for(let y=0;y<kh;y++){const z=I(kx+x,ky+y),e=x<3||y<3||x>=kw-3||y>=kh-3;tile[z]=e?T.blackbrick:0;wal[z]=W.wblackb;liq[z]=0;meta[z]=0}
    for(const c of[14,30,kw-32,kw-16])for(let y=3;y<kh-3;y++)if(y<9||y>kh-7)for(let i=0;i<2;i++)set(kx+c+i,ky+y,T.blackbrick);for(const y of[13,21])for(let x=6;x<kw-6;x++)if((x/12|0)%2)set(kx+x,ky+y,T.platform,6<<4);for(let i=0;i<8;i++)set(kx+8+i*11,ky+11,T.torch,5<<4);
    put(kx+kw/2-2,ky+kh-6,'seal');w.seal=[kx+kw/2-2,ky+kh-6];chest(kx+5,ky+kh-5,6,7);chest(kx+kw-7,ky+kh-5,6,7);for(let i=0;i<3;i++)for(let j=0;j<4;j++){set(kx+i,ky+kh-7+j,0);set(kx+kw-3+i,ky+kh-7+j,0)}}
  // --- waters
  yield[.7,t('Lakes find their beds','Göller yerini buluyor')];const seen=new Int32Array(WW*HH);let mark=0;
  const pool=(x,y,kind,max)=>{let n=0;while(n++<60&&inb(x,y+1)&&!SOLID[get(x,y+1)])y++;if(SOLID[get(x,y)]||liq[I(x,y)])return false;y-=r.i(1,max>400?9:4);if(SOLID[get(x,y)])return false;mark++;const st=[I(x,y)],all=[];seen[st[0]]=mark;while(st.length){const i=st.pop();all.push(i);if(all.length>max)return false;const a=i/HH|0,b=i%HH;if(a<4||a>WW-5||b>HH-5)return false;for(const j of[i-HH,i+HH,i+1,b>y?i-1:-1])if(j>=0&&seen[j]!==mark&&!SOLID[tile[j]]){if(liq[j])return false;seen[j]=mark;st.push(j)}}for(const i of all){if(tile[i]&&!TL[tile[i]].w)continue;liq[i]=LIQ(kind,63)}return true};
  spots(1,1,60*w.areaN|0,(x,y)=>pool(x,y,1,90));spots(2,3,140*w.areaN|0,(x,y)=>pool(x,y,1,160));spots(4,4,420*w.areaN|0,(x,y)=>pool(x,y,1,1600));spots(5,5,60*w.areaN|0,(x,y)=>pool(x,y,2,90));spots(6,6,420*w.areaN|0,(x,y)=>pool(x,y,2,1400));spots(7,7,50*w.areaN|0,(x,y)=>pool(x,y,2,120));spots(2,3,20*w.areaN|0,(x,y)=>pool(x,y,3,60));
  for(let x=2;x<WW-2;x++)if(w.bio[x]===BI.ocean)for(let y=sea;y<w.surf[x];y++){const i=I(x,y);if(!tile[i])liq[i]=LIQ(1,63)}
  // ponds in the open, dug where the ground is even
  for(const q of w.seg){const n=q.b===BI.marsh?6:q.b===BI.meadow||q.b===BI.pine||q.b===BI.blossom||q.b===BI.birch?1:q.b===BI.glow?3:0;for(let k=0;k<n;k++){const a=r.i(q.x0+10,q.x1-22),L_=r.i(7,13);if(Math.abs(a+L_/2-sx)<30)continue;let lo=0;for(let x=a-1;x<=a+L_+1;x++)lo=Math.max(lo,w.surf[x]);for(let x=a;x<=a+L_;x++){const dp=Math.round(Math.sin((x-a+.5)/(L_+1)*Math.PI)*r.r(3,4.4));for(let y=w.surf[x]-1;y<lo+dp+3;y++){const i=I(x,y);if(y<lo+dp){tile[i]=0;wal[i]=0;if(y>=lo+1)liq[i]=LIQ(1,63)}else if(!SOLID[tile[i]])tile[i]=SUB[q.b]}w.surf[x]=lo+dp}for(const x of[a-1,a+L_+1])for(let y=lo;y<lo+6;y++)if(!sol(x,y))set(x,y,SUB[q.b])}}
  // --- the sky tree
  yield[.76,t('The Sky Tree grows','Ulukayın büyüyor')];
  {const q=w.seg.find(q=>q.b===BI.birch),cx=(q.x0+q.x1)>>1,gy=w.surf[cx],top=Math.round(sb*.16)+8;w.tree=[cx,top,gy];
    const crown=[];for(let i=0;i<13;i++){const a=i/13*TAU;crown.push([cx+Math.cos(a)*r.r(14,30),top+13+Math.sin(a)*r.r(4,9),r.r(10,16),r.r(6,9)])}crown.push([cx,top+12,22,12]);for(const[a,b,c,d]of crown)disc(a,b,c,d,(x,y,e)=>{const z=I(x,y);if(y<gy-20&&!tile[z]){tile[z]=T.skyleaf;wal[z]=W.wleaf}});
    for(let y=top+8;y<gy+22;y++){const base=clamp((y-(gy-16))/16,0,1.6),hw=4.4+base*base*4+N(y/8,3)*.8,c=cx+N(y/22,8)*2.2;for(let x=Math.ceil(c-hw);x<=c+hw;x++){if(!inb(x,y))continue;const z=I(x,y),inn=Math.abs(x-c)<hw-2.4&&y<gy;tile[z]=inn?0:T.skywood;wal[z]=y<gy?W.wsky:wal[z];liq[z]=0}if(y<gy-1&&y>top+9)set(Math.round(cx),y,T.rope)}
    for(let y=gy-4;y<gy;y++)for(let x=cx-14;x<=cx+14;x++)if(tile[I(x,y)]===T.skywood||y<gy)tile[I(x,y)]=get(x,y)===T.rope?T.rope:0;for(let x=cx-12;x<=cx+12;x++)for(let y=gy;y<gy+3;y++)set(x,y,T.skywood);for(let x=cx-14;x<=cx+14;x++)w.surf[x]=Math.min(w.surf[x],gy);
    disc(cx,top+13,13,6,(x,y)=>{tile[I(x,y)]=0});for(let x=cx-13;x<=cx+13;x++)set(x,top+18,Math.abs(x-cx)<1?T.rope:T.skywood);for(let y=top+18;y<top+22;y++)set(cx,y,T.rope);chest(cx+6,top+16,7,8);altar(cx-9,top+16);w.nest=[cx,top+14];
    for(let k=1;k<=5;k++){const y=Math.round(lerp(top+24,gy-14,k/6)),sd=k%2?1:-1;for(let i=3;i<15;i++){const X=cx+sd*i;if(get(X,y)!==T.skywood)set(X,y,T.skywood);if(i>8)disc(X,y-1,3.6,2.4,(a,b)=>{if(!get(a,b))set(a,b,T.skyleaf)})}}}
  // --- islands of cloud
  {const n=Math.round(WW/260);w.isles=[];for(let k=0;k<n;k++){let x=Math.round((k+.5)*WW/n+r.i(-30,30));if(Math.abs(x-w.tree[0])<60)x+=x<w.tree[0]?-50:60;x=clamp(x,40,WW-40);const y=Math.round(sb*r.r(.3,.46)),R=r.i(15,24);disc(x,y,R,6,(a,b,e)=>{if(b>=y-1&&!get(a,b))set(a,b,T.cloud)});disc(x-R*.4,y+1,8,5,(a,b)=>{if(b>=y-1)set(a,b,T.cloud)});disc(x+R*.4,y+2,8,5,(a,b)=>{if(b>=y-1)set(a,b,T.cloud)});for(let i=-R+4;i<R-3;i++){set(x+i,y-1,T.gbirch);set(x+i,y,T.dirt);if(r.c(.5))set(x+i,y+1,T.dirt)}
      if(k%3===2){disc(x,y-1,8,4,(a,b)=>{if(b>=y-1){tile[I(a,b)]=0;liq[I(a,b)]=LIQ(1,63)}})}else{room(x-6,y-8,13,8,T.skybrick,W.wskyb);for(let j=0;j<3;j++){set(x-6,y-4+j,T.door,j|7<<4);set(x+6,y-4+j,T.door,j|7<<4)}chest(x-1,y-3,7,8);set(x-3,y-5,T.torch,1<<4);set(x+3,y-5,T.torch,1<<4)}w.isles.push([x,y,R])}}
  // --- skins of grass, then what stands on them
  yield[.82,t('Grass and trees','Otlar ve ağaçlar')];
  for(let x=2;x<WW-2;x++){const b=w.bio[x],top=T[BIO[b].top],sub=T[BIO[b].sub];for(let y=Math.max(3,sb-50);y<w.lay[1];y++){const i=I(x,y);if(tile[i]!==sub&&!(tile[i]===T.dirt||tile[i]===T.mud))continue;if(tile[i]===T.dirt&&b!==BI.blight&&TL[top].base!=='dirt')continue;if(!TL[top].grass)break;if(TL[top].base!==TL[tile[i]].k)continue;if(y>w.surf[x]+10)break;if(!SOLID[tile[i-1]]&&!liq[i-1]||!SOLID[tile[i-HH]]||!SOLID[tile[i+HH]])tile[i]=top}
    for(let y=w.lay[3];y<w.lay[4];y++){const i=I(x,y);if(tile[i]===T.mud&&(!SOLID[tile[i-1]]||!SOLID[tile[i+1]]||!SOLID[tile[i-HH]]||!SOLID[tile[i+HH]]))tile[i]=T.gglow}}
  const TREEP=[0,.13,.05,.2,.26,.13,.07,.05,.08,.16,.13,.14];let lastT=-9;
  for(let x=6;x<WW-6;x++){const b=w.bio[x],kd=BIO[b].tree;let y=3;while(y<HH&&!tile[I(x,y)])y++;if(y>sb+60)continue;if(kd>=0&&get(x,y)!==T.skyleaf&&get(x,y)!==T.skywood&&x-lastT>3&&r.c(Math.min(.6,TREEP[b]*1.7))&&Math.abs(x-sx)>5&&growTree(w,x,y-1,kd,r)){lastT=x;continue}
    if(tile[I(x,y)]===T.skyleaf||tile[I(x,y)]===T.skywood)continue;if(!liq[I(x,y-1)]&&!tile[I(x,y-1)]&&SOLID[tile[I(x,y)]]&&b!==BI.ocean){const tp=TL[tile[I(x,y)]];if(r.c(.05)&&herbOn(tp.k)>=0)set(x,y-1,T.herb,herbOn(tp.k)<<4|2);else if(tp.grass&&r.c(.62))set(x,y-1,r.c(.16)?T.flower:T.weed,b<<4|r.i(0,3));else if((b===BI.desert||b===BI.snow||b===BI.canyon)&&r.c(.1))set(x,y-1,T.weed,b<<4|r.i(0,3))}}
  // --- under ground: hanging stone, urns, roots of life, webs, altars
  yield[.88,t('Small things find their place','Küçük şeyler yerini buluyor')];
  for(let x=4;x<WW-4;x++)for(let y=w.surf[x]+6;y<HH-6;y++){const i=I(x,y);if(tile[i]||wal[i]===W.wclay)continue;const l=layerOf(w,y),u=SOLID[tile[i-1]],d=SOLID[tile[i+1]];if(!u&&!d)continue;if(wal[i]===W.wblackb||wal[i]===W.wbone)continue;const q=h2(x,y,s0);
    if(u&&NATS(tile[i-1])){if(q<.09){tile[i]=T.stala;meta[i]=l<<4|(q*1000&3)}else if(q>.985&&l<5&&l>0){tile[i]=T.web}else if(l===3&&q>.96){tile[i]=T.shard;meta[i]=4+(q*999&3)}}
    else if(d&&NATS(tile[i+1])&&!liq[i]){if(q<.07){tile[i]=T.stalag;meta[i]=l<<4|(q*1000&3)}else if(l===3&&q>.965){tile[i]=T.shard;meta[i]=q*999&3}else if(tile[i+1]===T.gglow&&q>.55&&q<.95){if(q>.62&&q<.7)growTree(w,x,y,10,r);else{tile[i]=T.weed;meta[i]=BI.glow<<4|(q*999&3)}}else if(l===6&&tile[i+1]===T.ash&&q>.9){tile[i]=T.herb;meta[i]=6<<4|2}else if(l<=2&&q>.93&&TL[tile[i+1]].k==='mud'){tile[i]=T.weed;meta[i]=BI.glow<<4|(q*999&3)}}}
  const floorAt=(x,y,n)=>{let k=0;while(k++<n&&inb(x,y+1)&&!SOLID[get(x,y+1)])y++;return SOLID[get(x,y)]||!SOLID[get(x,y+1)]?-1:y};
  let ur=0;spots(1,7,1700*w.areaN|0,(x,y)=>{y=floorAt(x,y,30);if(y>0&&y<HH-8&&!liq[I(x,y)]&&SOLID[get(x+1,y+1)]&&urn(x,y-1,layerOf(w,y)))ur++});
  let hr=0,tries=0;const want=Math.round(20+w.areaN*8);while(hr<want&&tries++<60000){const x=r.i(8,WW-9),y=floorAt(x,r.i(w.lay[1]-10,w.lay[4]),25);if(y>0&&!liq[I(x,y)]&&SOLID[get(x+1,y+1)]&&Math.abs(x-sx)>10&&put(x,y-1,'heart'))hr++}w.hearts=hr;
  // chests that lie in the open caves
  const lie=(l,n,st)=>{let k=0,q=0;while(k<n&&q++<30000){const x=r.i(8,WW-9),y=floorAt(x,r.i(l<=1?sb+14:w.lay[l-1],w.lay[l]-2),25);if(y>0&&liq[I(x,y)]>>6!==2&&layerOf(w,y)===l&&!get(x,y-1)&&!get(x+1,y)&&!get(x+1,y-1)&&!get(x,y)&&SOLID[get(x+1,y+1)]&&chest(x,y-1,st,l))k++}return k};
  const m=w.areaN;lie(1,12*Math.sqrt(m)*1.2|0,0);lie(2,9*m|0,3);lie(3,8*m|0,4);lie(4,8*m|0,1);lie(5,7*m|0,5);lie(6,6*m|0,6);lie(7,4*m|0,6);
  // one chest each in the snow, the sands, the canyon with what belongs there
  for(const[b,tr,st]of[['snow','icecleats',4],['desert','sandjug',3],['canyon','minerglove',3],['ocean','gills',1],['marsh','ghostscythe',0],['pine','hook',0],['steppe','boots',0]])for(const q of w.seg)if(q.b===BI[b]){const x=r.i(q.x0+20,q.x1-20);if(b==='desert'){const gy=w.surf[x];for(let j=0;j<16;j++)for(let i=-j;i<=j;i++)set(x+i,gy-9+j,T.sandbrick);room(x-6,gy,13,7,T.sandbrick,W.wsbrick);for(let j=0;j<9;j++)for(let i=0;i<2;i++)set(x-1+i,gy-8+j,j<1?T.sandbrick:0);for(let i=0;i<4;i++)for(let j=0;j<2;j++)set(x-9+i,gy+4+j-1,0);chest(x+2,gy+4,st,1,tr);urn(x-4,gy+4,3);continue}
    if(b==='steppe'||b==='pine'||b==='marsh'){const gy=(()=>{let y=3;while(!SOLID[tile[I(x,y)]])y++;return y})();for(let i=-7;i<=7;i++){const hh=Math.round(7-Math.abs(i)*Math.abs(i)*.09);for(let j=0;j<=hh;j++){const e=j>=hh-(Math.abs(i)>5?2:0)||Math.abs(i)===7;set(x+i,gy-1-j,e?T.felt:0);if(!e)wal[I(x+i,gy-1-j)]=W.wfelt}for(let j=0;j<5;j++)if(!sol(x+i,gy+j))set(x+i,gy+j,T.dirt);if(!TL[get(x+i,gy)].grass)set(x+i,gy,T.wood)}for(let j=0;j<3;j++){set(x-7,gy-1-j,T.door,2-j);set(x+7,gy-1-j,0)}set(x+7,gy-4,T.felt);chest(x+1,gy-2,st,1,tr);put(x-3,gy-2,'table',0);set(x,gy-4,T.torch,0);if(r.c(.5))put(x+4,gy-2,'chair',0);continue}
    const y=floorAt(x,w.surf[x]+(b==='ocean'?-1:18),40);if(y>0)chest(x,y-1,st,b==='ocean'?4:1,tr);else{const Y=w.surf[x]+20;room(x-4,Y-5,10,7,b==='snow'?T.snowbrick:T.redbrick,b==='snow'?W.wsnow:W.wclay);chest(x,Y-1,st,1,tr)}}
  // altars: some in every layer, one close to home
  {const near=(()=>{const x=sx+r.p([-1,1])*r.i(26,44);return[x,w.surf[x]]})();const X=near[0],Y=near[1];for(let i=-2;i<=4;i++){for(let j=1;j<9;j++)if(TL[get(X+i,Y-j)].tree||TL[get(X+i,Y-j)].cut)set(X+i,Y-j,0);for(let j=0;j<4;j++)set(X+i,Y+j,j?T.dirt:T.stonebrick);for(let j=1;j<5;j++)set(X+i,Y-j,0);w.surf[X+i]=Y}put(X,Y-2,'altar');alt.push([X,Y-2]);set(X-2,Y-1,T.stonebrick);set(X-2,Y-2,T.torch,4<<4);set(X+4,Y-1,T.stonebrick);set(X+4,Y-2,T.torch,4<<4)}
  for(let l=1;l<=6;l++){let k=0,q=0;while(k<2+m&&q++<9000){const x=r.i(12,WW-13),y=floorAt(x,r.i(w.lay[l-1],w.lay[l]-4),20);if(y>0&&!liq[I(x,y)]&&!get(x,y)&&!get(x+1,y-1)&&!get(x+2,y)&&wal[I(x,y)]!==W.wbone&&altar(x,y-1))k++}}w.altars=alt;
  // bees and honey: a comb in the blossom country
  // --- trees may have been cut by a building: whatever hangs loose goes
  for(let x=2;x<WW-2;x++)for(let y=3;y<HH-3;y++){const i=I(x,y),k=tile[i],q=TL[k];if(!k||SOLID[k])continue;if(q.tree){if(!(SOLID[tile[i+1]]||tile[i+1]===k))for(let j=i;TL[tile[j]].tree&&tile[j]===k;j--)tile[j]=0}else if(q.cut&&q.w===1){const ok=q.ceil?SOLID[tile[i-1]]:SOLID[tile[i+1]];if(!ok&&k!==T.shard)tile[i]=0;if(k===T.shard&&!SOLID[tile[i-1]]&&!SOLID[tile[i+1]])tile[i]=0}if(SOLID[tile[i]])liq[i]=0}
  for(let i=0;i<tile.length;i++)if(SOLID[tile[i]])liq[i]=0;
  // the edge of the world cannot be dug
  let y=3;while(!SOLID[tile[I(sx,y)]])y++;for(let i=-3;i<=3;i++)for(let j=1;j<5;j++)if(!SOLID[get(sx+i,y-j)])set(sx+i,y-j,0);w.spawn=[sx,y];w.madeAt=0;
  yield[1,t('The world wakes','Dünya uyanıyor')];return w}
const NATS=k=>{const q=TL[k];return q.s&&!q.made&&!q.door};
const herbOn=k=>{for(let i=0;i<HERB.length;i++)if(HERB[i][4]===k)return i;return-1};
/** A tree on the ground below (x,y): the trunk upwards, the top cell carries the crown. */
function growTree(w,x,y,kd,r){const H=w.h,q=TREES[kd],at=(a,b)=>a*H+b;r=r||RNG(Math.random()*1e9);if(x<3||x>w.w-4||y<18||!SOLID[w.tile[at(x,y+1)]]||PLAT[w.tile[at(x,y+1)]]&&w.tile[at(x,y+1)]!==T.planter)return false;const cact=kd===7,cap=q.cap,k=cact?T.cactus:cap?T.capstem:T.trunk,want=cact?r.i(3,7):cap?r.i(3,8):q.cone?r.i(8,17):r.i(6,14);let n=0;
  for(;n<want+3;n++){const i=at(x,y-n);if(w.tile[i]&&!TL[w.tile[i]].cut||w.liq[i])break;if(!cap&&!cact&&n>1&&(SOLID[w.tile[at(x-1,y-n)]]||SOLID[w.tile[at(x+1,y-n)]])){break}}
  n=Math.min(n-3,want);if(n<(cact||cap?2:4))return false;for(let j=0;j<n;j++){let p=j===n-1?3:j===0?4:0;if(!p&&j>1&&!cap&&r.c(cact?.3:.16))p=r.i(1,2);w.tile[at(x,y-j)]=k;w.meta[at(x,y-j)]=kd<<4|p}return true}
/** After the Khan of Bones falls: skysteel rains into the stone, fruit ripens on the Sky Tree. */
function wakeWorld(w,seed){const r=RNG(seedOf(w.seed)^0xabcdef),H=w.h,touched=[];const put=(x,y,k,m)=>{const i=x*H+y;w.tile[i]=k;w.meta[i]=m|0;touched.push(i)};const NT={};for(const k of['stone','dirt','moss','mud','ice','sandstone','redrock','blight','clay','bonerock','crystal','cloud'])NT[T[k]]=1;
  let n=0;const want=Math.round(95*w.areaN);let q=0;while(n<want&&q++<want*40){let x=r.i(8,w.w-9),y=r.i(w.lay[1],w.lay[4]);if(!NT[w.tile[x*H+y]])continue;n++;for(let i=0;i<6;i++){for(const[a,b]of[[0,0],[1,0],[0,1]])if(NT[w.tile[(x+a)*H+y+b]])put(x+a,y+b,T.skyore);x=clamp(x+r.i(-1,1),4,w.w-5);y+=r.i(-1,1)}}
  for(const[x,y,R]of w.isles||[])for(let k=0;k<4;k++){const a=x+r.i(-R+6,R-6),b=y+r.i(2,4);for(let i=0;i<3;i++)for(let j=0;j<2;j++)if(w.tile[(a+i)*H+b+j]===T.cloud)put(a+i,b+j,T.skyore)}
  let f=0;q=0;while(f<14&&q++<9000){const x=w.tree[0]+r.i(-40,40),y=w.tree[1]+r.i(-6,40);if(y<4)continue;let ok=1;for(let i=0;i<2;i++){for(let j=0;j<2;j++)if(w.tile[(x+i)*H+y+j])ok=0;const k=w.tile[(x+i)*H+y+2];if(k!==T.skyleaf&&k!==T.skywood&&k!==T.cloud)ok=0}if(!ok)continue;for(let i=0;i<2;i++)for(let j=0;j<2;j++)put(x+i,y+j,T.fruit,i+j*2);f++}
  return touched}
