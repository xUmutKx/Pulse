/* Under the Fog: the archipelago. A height for every place in a square of 2000 by 2000, the towns, rocks, fishing grounds and wrecks, always the same.
   x grows to the east, z to the south. The sea is at height 0. */
const HALF=1000,NG=400,CELL=5;
const REG={
  lan:{x:0,z:600,n:['Lantern Water','Kandil Suyu']},
  fen:{x:-600,z:215,n:['Salt Fen','Tuz Sazlığı']},
  teeth:{x:-400,z:-520,n:['Broken Teeth','Kırık Dişler']},
  white:{x:400,z:-520,n:['White Deep','Beyaz Derin']},
  ember:{x:600,z:215,n:['Ember Isles','Kor Adaları']},
  sar:{x:0,z:0,n:['Drowned Sarnıç','Batık Sarnıç']}};
const RK=['lan','fen','teeth','white','ember'];
/* kind, dx, dz, radius, height: laid by hand round the middle of each region */
const ISL=[],DISC=[],CARVE=[],PLACES={},TOWNS={};
const CHAN=[];
const isl=(rg,k,dx,dz,r,h,sx=1,a=0)=>ISL.push({rg,k,x:REG[rg].x+dx,z:REG[rg].z+dz,r,h,sx,ca:Math.cos(a),sa:Math.sin(a),s:ISL.length*7.3+3});
const carve=(rg,dx,dz,r,d=-8)=>CARVE.push({x:REG[rg].x+dx,z:REG[rg].z+dz,r,d});
/* a channel that is always open: its half width, then points */
const chan=(rg,w,d,...p)=>{for(let i=0;i<p.length-2;i+=2)CHAN.push({w,d,x:REG[rg].x+p[i],z:REG[rg].z+p[i+1],X:REG[rg].x+p[i+2],Z:REG[rg].z+p[i+3]})};
/* a town stands on a level disc; its pier looks along [a] */
const town=(rg,id,dx,dz,r,a,n,big)=>{const x=REG[rg].x+dx,z=REG[rg].z+dz,c=Math.cos(a),s=Math.sin(a),T={id,rg,x,z,r,a,n,big,h:2.4,dx:x+c*(r+15),dz:z+s*(r+15)};DISC.push(T);TOWNS[id]=T;CARVE.push({x:x+c*(r+34),z:z+s*(r+34),r:32,d:-7});return T};
const place=(rg,id,dx,dz,n,o={})=>{PLACES[id]={id,rg,x:REG[rg].x+dx,z:REG[rg].z+dz,n,...o}};
// Lantern Water: soft green hills
isl('lan','hill',45,120,120,40,1.3,.2);isl('lan','hill',-60,150,70,24);isl('lan','hill',-190,-70,34,13);isl('lan','hill',205,-85,55,30,1.4,1);isl('lan','hill',215,95,38,16);isl('lan','hill',-210,90,48,22,1.5,.6);isl('lan','hill',90,-150,26,10);isl('lan','hill',-90,-160,30,14);
town('lan','kandil',10,0,36,-Math.PI/2,['Lantern Harbour','Kandil Limanı'],1);town('lan','fener',-172,-66,13,-.3,['Nevzat’s Light','Nevzat’ın Feneri']);
place('lan','blind',150,190,['Blind Rock','Kör Kaya'],{enc:1});carve('lan',150,190,66,-11);
place('lan','shrine1',205,-20,['Salt altar','Tuz sunağı'],{shrine:1});place('lan','ferry',-120,35,['The missing ferry','Kayıp vapur'],{wreck:1});place('lan','arch',-20,-215,['Outer buoy','Dış şamandıra'],{});
// Salt Fen: mud and reeds
for(const[a,b,r]of[[0,95,62],[-95,70,50],[95,60,46],[-150,-20,44],[-85,-85,52],[20,-125,48],[120,-60,40],[165,20,34],[-30,20,24],[50,-40,26],[-175,95,36],[60,160,42],[-60,165,36],[-160,-110,30],[100,-150,28]])isl('fen','mud',a,b,r*.68,1.7+r*.02,1.25,a*.07);
town('fen','saz',5,62,26,-1.9,['Reedham','Sazköy'],1);town('fen','tahir',-118,-40,10,.5,['Tahir’s raft','Tahir’in Salı']);
place('fen','mother',125,115,['Reed Mother’s pool','Saz Ana’nın gölü'],{enc:1});carve('fen',125,115,62,-6);
place('fen','shrine2',-150,40,['Mud altar','Çamur sunağı'],{shrine:1});place('fen','clinic',40,-85,['Drowned clinic','Batık sağlık evi'],{wreck:1});
// Broken Teeth: cliffs
for(const[a,b,r,h,s]of[[0,-130,70,62,1.5],[-120,-70,58,70,1.2],[-160,50,50,55,1.5],[-70,85,52,66,1.3],[62,75,48,58,1.4],[135,10,50,72,1.6],[110,-95,46,64,1.2],[-10,-20,32,48,1.6],[55,-30,24,52,1.3],[-65,-5,24,44,1.5],[0,160,44,40,1.6],[150,110,36,46,1.2],[-150,140,34,50,1.3],[-200,-20,30,42,1]])isl('teeth','cliff',a,b,r*.82,h,s*.92,a*.05);
town('teeth','tas',95,40,24,2.4,['Stonestep','Taşbasamak'],1);town('teeth','bedir',-105,18,12,-.2,['Bedir’s Landing','Bedir’in İskelesi']);
place('teeth','stair',30,115,['The Eel’s Stair','Müren Merdiveni'],{enc:1});carve('teeth',30,115,44,-11);
place('teeth','shrine3',-40,-75,['Cliff altar','Yar sunağı'],{shrine:1});place('teeth','survey',185,-40,['Wreck of the Ölçer','Ölçer’in batığı'],{wreck:1});carve('teeth',-40,-75,30);carve('teeth',185,-40,24);
// White Deep: ice
for(const[a,b,r,h,s]of[[20,-130,84,6,1.4],[-130,-60,54,5,1.3],[135,-50,58,7,1.2],[-60,70,44,4,1.5],[80,95,40,5,1.3],[-150,75,36,22,1.2],[160,60,26,30,1],[-20,-30,20,16,1.2],[170,-140,34,26,1.1],[-120,-150,34,28,1.3],[40,20,18,3,1.6],[0,170,30,18,1.2]])isl('white','ice',a,b,r,h,s,a*.04);
town('white','akdip',15,-62,24,Math.PI/2,['Whitefloor Station','Akdip İstasyonu'],1);town('white','boran',122,8,11,2.2,['The frozen whaler','Buzdaki Balinacı']);
place('white','pale',-95,150,['The Quiet Hole','Sessiz Delik'],{enc:1});carve('white',-95,150,66,-15);
place('white','shrine4',-185,-5,['Ice altar','Buz sunağı'],{shrine:1});place('white','plane',90,-10,['The mail plane','Posta uçağı'],{wreck:1});carve('white',90,-10,22,-7);
// Ember Isles: volcanoes and black sand
for(const[a,b,r,h,s]of[[30,-90,92,74,1.1],[-110,-40,50,34,1.2],[110,60,58,46,1.2],[-60,105,54,40,1.3],[-150,60,34,18,1.1],[170,-60,34,24,1.3],[40,150,32,20,1.2],[-30,20,18,9,1.4],[150,150,28,16,1],[-110,-150,34,22,1.2]])isl('ember','cone',a,b,r,h,s,a*.06);
town('ember','koruk',5,-18,27,1.7,['Bellows','Körük'],1);town('ember','kul',-92,72,12,-2.2,['Ash Cloister','Kül Tekkesi']);
place('ember','whale',-140,-95,['Cinder Bay','Köz Koyu'],{enc:1});carve('ember',-140,-95,60,-12);
place('ember','shrine5',165,5,['Ash altar','Kül sunağı'],{shrine:1});place('ember','barge',60,95,['The bell barge','Çan mavnası'],{wreck:1});carve('ember',60,95,20,-8);
// the drowned town in the middle
for(let i=0;i<9;i++){const a=i/9*TAU+.3;isl('sar','cliff',Math.cos(a)*158,Math.sin(a)*158,19,20,1.4,a+1.57)}
place('sar','tower',0,-6,['The bell tower','Çan kulesi'],{});carve('sar',0,0,112,-13);
place('lan','post',-40,-300,['The half-way buoy','Yarı yol şamandırası'],{});
chan('fen',15,-5,-10,10,60,-10,110,10,210,-30);chan('fen',14,-5,-12,14,-70,25,-150,42,-230,30);chan('fen',13,-5,-90,-15,-60,25);chan('fen',14,-5,60,-10,45,-85,70,-190);chan('fen',14,-5,110,10,135,60,125,115,200,190);chan('fen',12,-4.5,125,115,30,125,-50,120,-120,200);
chan('teeth',14,-9,60,75,30,115,20,60,-35,25,-80,15,-105,-20,-215,-60);chan('teeth',14,-9,30,115,90,135,150,60,230,60);chan('teeth',18,-9,20,60,20,0,-40,-75,40,-70,60,-10,110,-50,185,-40,260,-60);chan('teeth',13,-9,30,115,-30,125,-90,130,-110,200);
chan('ember',16,-8,5,30,60,95,30,125,-5,180);chan('ember',15,-8,0,40,-60,45,-115,40,-190,20);chan('ember',15,-8,60,95,110,115,190,110);chan('white',16,-9,15,-20,60,-25,90,-10,130,30,230,20);chan('white',15,-9,15,-20,-60,10,-120,10,-220,0);chan('lan',14,-7,-150,30,-120,35,-90,-20);
// small islands scattered over the rest
{const r=rngOf(4471);for(let i=0;i<150;i++){const x=(r()*2-1)*930,z=(r()*2-1)*930;let rg='lan',b=1e9;for(const k of RK){const d=hyp(x-REG[k].x,z-REG[k].z);if(d<b){b=d;rg=k}}const s=8+r()*20;if(hyp(x,z)<210)continue;let ok=1;for(const q of DISC)if(hyp(q.dx-x,q.dz-z)<70+s)ok=0;for(const k in PLACES)if(hyp(PLACES[k].x-x,PLACES[k].z-z)<(PLACES[k].enc?90:34)+s)ok=0;for(const q of ISL)if(hyp(q.x-x,q.z-z)<q.r+s+30)ok=0;if(!ok)continue;const k={lan:'hill',fen:'mud',teeth:'cliff',white:'ice',ember:'cone'}[rg];isl(rg,k,x-REG[rg].x,z-REG[rg].z,s,{hill:8+s*.5,mud:1.6,cliff:18+s,ice:4+s*.4,cone:6+s*.6}[k],1+r()*.7,r()*3)}}
function rawH(x,z){
  let h=-9-8*fbm(x*.006+40,z*.006+12,3);const wob=fbm(x*.022,z*.022,3)-.5,fine=vnoise(x*.13,z*.13);
  for(const i of ISL){let dx=x-i.x,dz=z-i.z;if(dx*dx+dz*dz>i.r*i.r*6.2)continue;const u=(dx*i.ca+dz*i.sa)/i.sx,v=(-dx*i.sa+dz*i.ca)*Math.sqrt(i.sx);let d=hyp(u,v)/i.r*(1+wob*.95);let q;
    if(d>=1){q=-(d-1)*i.r*(i.k==='cliff'||i.k==='ice'?.9:.36)-.2;if(i.k==='mud')q=-(d-1)*i.r*.18-.2}
    else if(i.k==='hill')q=i.h*Math.pow(1-d,1.15)+.5+(fine-.4)*3*Math.min(1,(1-d)*3);
    else if(i.k==='mud')q=i.h*Math.pow(1-d,.35)+fine*.7;
    else if(i.k==='cliff'){const st=Math.floor(vnoise(x*.05+i.s,z*.05)*4)/4;q=i.h*(.5+.5*st)*smooth(0,.24,1-d)+fine*4*(1-d)}
    else if(i.k==='ice'){const st=Math.floor(vnoise(x*.045+i.s,z*.045)*3)/3;q=i.h*(i.h>9?.35+.65*st*(1.2-d):.7+.3*st)*smooth(0,.07,1-d)+.4}
    else{q=i.h*Math.pow(1-d,1.5)+.6+fine*2*(1-d);if(d<.2&&i.h>30)q=i.h*Math.pow(.8,1.5)-(1-d/.2)*9}
    if(q>h)h=q}
  for(const d of DISC){const q=hyp(x-d.x,z-d.z),o=Math.max(0,q-d.r);if(o>60)continue;h=Math.min(h,d.h+o*1.05);h=Math.max(h,o?d.h-o*1.3:d.h)}
  for(const c of CARVE){const q=hyp(x-c.x,z-c.z);if(q<c.r)h=Math.min(h,lerp(c.d,Math.max(h,c.d),smooth(c.r*.72,c.r,q)))}
  for(const c of CHAN){const ax=c.X-c.x,az=c.Z-c.z,k=clamp(((x-c.x)*ax+(z-c.z)*az)/(ax*ax+az*az),0,1),q=hyp(x-c.x-ax*k,z-c.z-az*k)+(wob*7);if(q<c.w)h=Math.min(h,lerp(c.d,Math.max(h,c.d),smooth(c.w*.6,c.w,q)))}
  const e=Math.max(Math.abs(x),Math.abs(z));if(e>950)h=Math.min(h,lerp(h,-16,smooth(950,985,e)));return h}
const HG=new Float32Array((NG+1)*(NG+1));
const heightAt=(x,z)=>{const u=clamp((x+HALF)/CELL,0,NG-.001),v=clamp((z+HALF)/CELL,0,NG-.001),a=u|0,b=v|0,p=u-a,q=v-b,i=b*(NG+1)+a;return(HG[i]*(1-p)+HG[i+1]*p)*(1-q)+(HG[i+NG+1]*(1-p)+HG[i+NG+2]*p)*q};
function regionAt(x,z){if(hyp(x,z)<195)return'sar';let b=1e9,k='lan';for(const r of RK){const d=hyp(x-REG[r].x,z-REG[r].z);if(d<b){b=d;k=r}}return k}
/* how much each region colours a place */
function regionMix(x,z){const o={};let s=0;for(const k in REG){const d=hyp(x-REG[k].x,z-REG[k].z),w=Math.pow(1/(1+Math.max(0,d-(k==='sar'?90:150))/70),3)*(k==='sar'&&d>330?0:1);o[k]=w;s+=w}for(const k in o)o[k]/=s;return o}
const ROCKS=[],RHASH=new Map(),rkey=(x,z)=>(Math.floor(x/25)+100)*1000+Math.floor(z/25)+100;
function addRock(x,z,r,h,k){const o={x,z,r,h,k,i:ROCKS.length};ROCKS.push(o);const q=rkey(x,z);if(!RHASH.has(q))RHASH.set(q,[]);RHASH.get(q).push(o);return o}
function rocksNear(x,z,f){for(let a=-1;a<2;a++)for(let b=-1;b<2;b++){const l=RHASH.get(rkey(x+a*25,z+b*25));if(l)for(const r of l)f(r)}}
const weedAt=(x,z)=>{const d=hyp(x-REG.fen.x,z-REG.fen.z);if(d>330)return 0;const h=heightAt(x,z);if(h>-.6||h<-8.5)return 0;return smooth(.54,.62,fbm(x*.03+7,z*.03+3,2))*(1-smooth(270,330,d))};
const currentAt=(x,z)=>{const d=hyp(x-REG.teeth.x,z-REG.teeth.z);if(d>330)return[0,0];const k=(1-smooth(240,330,d))*5.2,e=6,n=(a,b)=>vnoise(a*.013+31,b*.013+5);return[(n(x,z+e)-n(x,z-e))*k*7,-(n(x+e,z)-n(x-e,z))*k*7]};
const VENTS=[],SPOTS=[],DREDGE=[],WRECKS=[],BOTTLES=[];
/* where a hull may pass, on squares of 10 */
const NN=200,NAV=new Uint8Array(NN*NN);let REACH=null;
const navOk=(x,z,r=3)=>{if(Math.abs(x)>975||Math.abs(z)>975)return false;if(heightAt(x,z)>-1.6)return false;let ok=true;rocksNear(x,z,q=>{if(hyp(q.x-x,q.z-z)<q.r+r)ok=false});return ok};
const navI=(x,z)=>clamp((z+HALF)/10|0,0,NN-1)*NN+clamp((x+HALF)/10|0,0,NN-1),navXZ=i=>[(i%NN)*10-HALF+5,(i/NN|0)*10-HALF+5];
/* the shortest way by sea: points to steer for, or null */
const RG=new Float32Array(NN*NN),RF=new Int32Array(NN*NN);
function route(x0,z0,x1,z1,avoid){const s=navI(x0,z0),e=navI(x1,z1),g=RG.fill(1e9),from=RF.fill(-1),heap=[];const push=(f,i)=>{heap.push([f,i]);let c=heap.length-1;while(c>0){const p=c-1>>1;if(heap[p][0]<=heap[c][0])break;[heap[p],heap[c]]=[heap[c],heap[p]];c=p}},pop=()=>{const r=heap[0],l=heap.pop();if(heap.length){heap[0]=l;let c=0;for(;;){let a=c*2+1;if(a>=heap.length)break;if(a+1<heap.length&&heap[a+1][0]<heap[a][0])a++;if(heap[c][0]<=heap[a][0])break;[heap[a],heap[c]]=[heap[c],heap[a]];c=a}}return r};
  const ex=e%NN,ez=e/NN|0,H=i=>hyp(i%NN-ex,(i/NN|0)-ez);g[s]=0;push(H(s),s);
  while(heap.length){const[f0,i]=pop();if(f0>g[i]+H(i)+.01)continue;if(i===e){const o=[];let c=e;while(c>=0){o.push(navXZ(c));c=from[c]}o.reverse();o[o.length-1]=[x1,z1];let d=0,px=x0,pz=z0;for(const p of o){d+=hyp(p[0]-px,p[1]-pz);px=p[0];pz=p[1]}o.d=d;return o}
    const x=i%NN,z=i/NN|0;for(let a=-1;a<2;a++)for(let b=-1;b<2;b++){if(!a&&!b)continue;const u=x+a,v=z+b;if(u<0||v<0||u>=NN||v>=NN)continue;const j=v*NN+u;if(!NAV[j]&&j!==e)continue;if(a&&b&&(!NAV[z*NN+u]||!NAV[v*NN+x]))continue;let c=a&&b?1.414:1;if(NAV[j]===1)c*=1.6;if(avoid&&avoid(u*10-HALF+5,v*10-HALF+5))c*=40;const n=g[i]+c;if(n<g[j]){g[j]=n;from[j]=i;push(n+H(j),j)}}}return null}
const reachable=(x,z)=>!!REACH[navI(x,z)];
function buildWorld(){
  for(let j=0;j<=NG;j++)for(let i=0;i<=NG;i++)HG[j*(NG+1)+i]=rawH(i*CELL-HALF,j*CELL-HALF);
  const r=rngOf(90210),clear=(x,z,m)=>{for(const q of DISC)if(hyp(q.dx-x,q.dz-z)<m+6||hyp(q.x+Math.cos(q.a)*(q.r+34)-x,q.z+Math.sin(q.a)*(q.r+34)-z)<m)return false;for(const k in PLACES){const p=PLACES[k];if(hyp(p.x-x,p.z-z)<(p.enc?64:m*.7))return false}return hyp(x,z)>120};
  // stones that stand out of the water
  for(let i=0;i<5200&&ROCKS.length<620;i++){const x=(r()*2-1)*940,z=(r()*2-1)*940,rg=regionAt(x,z),h=heightAt(x,z);if(h>-1.5||h<-7.5||rg==='sar'||!clear(x,z,40))continue;const want={lan:.3,fen:.22,teeth:.9,ember:.5,white:.75}[rg];if(r()>want)continue;const s=1.2+r()*r()*3.6;let ok=1;rocksNear(x,z,q=>{if(hyp(q.x-x,q.z-z)<q.r+s+9)ok=0});if(ok)addRock(x,z,s,rg==='teeth'?s*(1.8+r()*2):rg==='white'?s*(.6+r()):s*(.8+r()),rg)}
  for(let j=0;j<NN;j++)for(let i=0;i<NN;i++){const x=i*10-HALF+5,z=j*10-HALF+5;let ok=navOk(x,z,3.5);if(ok)for(const[a,b]of[[4,0],[-4,0],[0,4],[0,-4]])if(heightAt(x+a,z+b)>-1.4)ok=false;let near=0;if(ok)for(let a=0;a<8;a++)if(heightAt(x+Math.cos(a*.785)*13,z+Math.sin(a*.785)*13)>-1.4)near=1;NAV[j*NN+i]=ok?near?1:2:0}
  // everything that can be reached from the first harbour
  REACH=new Uint8Array(NN*NN);const st=[navI(TOWNS.kandil.dx,TOWNS.kandil.dz)];REACH[st[0]]=1;while(st.length){const i=st.pop(),x=i%NN,z=i/NN|0;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const u=x+a,v=z+b;if(u<0||v<0||u>=NN||v>=NN)continue;const j=v*NN+u;if(NAV[j]&&!REACH[j]){REACH[j]=1;st.push(j)}}}
  // fishing grounds
  const near=(l,x,z,m)=>l.some(s=>hyp(s.x-x,s.z-z)<m),want={lan:[['shore',9],['open',6],['deep',3]],fen:[['fen',9],['shore',4],['deep',2]],teeth:[['open',5],['deep',7],['shore',4]],white:[['ice',9],['deep',3],['abyss',4]],ember:[['vent',8],['shore',4],['abyss',4],['open',2]]};
  const fits=(h,d)=>h==='shore'?d>-7&&d<-2.6:h==='open'?d<-7:h==='deep'?d<-11:h==='abyss'?d<-12.5:d<-2.6;
  const far=(k,x,z)=>hyp(x-REG[k].x,z-REG[k].z);
  for(const k of RK)for(const[h,n]of want[k]){let c=0;for(let i=0;i<4000&&c<n;i++){const a=r()*TAU,d=40+Math.sqrt(r())*230,x=REG[k].x+Math.cos(a)*d,z=REG[k].z+Math.sin(a)*d;if(Math.abs(x)>940||Math.abs(z)>940||regionAt(x,z)!==k||!fits(h,heightAt(x,z))||!reachable(x,z)||!navOk(x,z,6)||near(SPOTS,x,z,34)||!clear(x,z,24))continue;SPOTS.push({id:SPOTS.length,rg:k,h,x,z});c++}}
  for(const k of RK){let c=0;for(let i=0;i<4000&&c<9;i++){const a=r()*TAU,d=50+Math.sqrt(r())*230,x=REG[k].x+Math.cos(a)*d,z=REG[k].z+Math.sin(a)*d;if(Math.abs(x)>940||Math.abs(z)>940||regionAt(x,z)!==k||heightAt(x,z)>-3||!reachable(x,z)||!navOk(x,z,6)||near(SPOTS,x,z,26)||near(DREDGE,x,z,45)||!clear(x,z,24))continue;DREDGE.push({id:DREDGE.length,rg:k,x,z});c++}
    c=0;for(let i=0;i<4000&&c<2;i++){const a=r()*TAU,d=120+r()*170,x=REG[k].x+Math.cos(a)*d,z=REG[k].z+Math.sin(a)*d;if(Math.abs(x)>930||Math.abs(z)>930||heightAt(x,z)>-4||!reachable(x,z)||!navOk(x,z,8)||near(SPOTS,x,z,30)||near(DREDGE,x,z,30)||near(WRECKS,x,z,100)||!clear(x,z,30))continue;WRECKS.push({id:'w'+WRECKS.length,rg:k,x,z,a:r()*TAU});c++}
    c=0;for(let i=0;i<4000&&c<3;i++){const a=r()*TAU,d=60+r()*260,x=REG[k].x+Math.cos(a)*d,z=REG[k].z+Math.sin(a)*d;if(Math.abs(x)>930||Math.abs(z)>930||heightAt(x,z)>-2.4||!reachable(x,z)||!navOk(x,z,5)||near(BOTTLES,x,z,90))continue;BOTTLES.push({id:'b'+BOTTLES.length,rg:k,x,z});c++}}
  for(const k in PLACES)if(PLACES[k].wreck)WRECKS.push({id:k,rg:PLACES[k].rg,x:PLACES[k].x,z:PLACES[k].z,a:1,story:1});
  for(let i=0,c=0;i<2000&&c<14;i++){const a=r()*TAU,d=60+r()*210,x=REG.ember.x+Math.cos(a)*d,z=REG.ember.z+Math.sin(a)*d;if(Math.abs(x)>940||heightAt(x,z)>-2.5||near(VENTS,x,z,30)||!clear(x,z,40))continue;VENTS.push({x,z,p:9+r()*8,o:r()*20});c++}}
