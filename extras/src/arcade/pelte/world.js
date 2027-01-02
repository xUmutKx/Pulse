'use strict';
/* The pasture: its ground as one function of place, what stands on it and what grows there. North is -z. */
const WORLD=168,GN=240,CELL=WORLD*2/GN,LAKE=1.15,SPA=12.35,RIM=143;
const PATHS=[[[0,62],[0,38],[2,20],[-2,2],[-3,-20],[-5,-43]],[[-2,2],[-20,4],[-38,-2],[-58,-4]],[[2,10],[20,6],[36,0],[50,-5],[63,-7]],[[0,46],[8,45]]];
function pathD(x,z){let d=1e9;for(const p of PATHS)for(let i=1;i<p.length;i++){const[a,b]=p[i-1],[c,e]=p[i],u=c-a,w=e-b,k=clamp(((x-a)*u+(z-b)*w)/(u*u+w*w),0,1);d=Math.min(d,hyp(x-a-u*k,z-b-w*k))}return d}
const wob=(x,z)=>(fbm(x*.06+31,z*.06+9)-.5);
/* the four outer lands, past the old hills: the dunes (north-east), the blossom wood (south-west), the frost hill (north-west), the stone field (south-east) */
const OUT={dunes:[76,-76],bloom:[-78,74],frost:[-76,-78],stones:[78,74]};
const outD=(k,x,z)=>hyp(x-OUT[k][0],z-OUT[k][1])+wob(x+k.length*7,z)*10;
const lakeD=(x,z)=>hyp((x+4)*.8,z+68)+wob(x,z)*11,terrD=(x,z)=>hyp(x-66,z+8)+wob(z,x)*13,woodD=(x,z)=>hyp(x+62,z+5)+wob(x+9,z)*12,foldD=(x,z)=>hyp(x,z-51);
function rawH(x,z){const r=hyp(x,z);let h=3.4+(fbm(x*.021+7,z*.021+3)-.5)*7.5+(fbm(x*.075,z*.075)-.5)*1.5;const pd=pathD(x,z),on=sm(9,3,pd);
 h+=sm(36,16,woodD(x,z))*(1+fbm(x*.05+20,z*.05)*4.5);
 const ld=lakeD(x,z);h=mix(h,1.9+(h-3.4)*.15,sm(42,31,ld));h=mix(h,-2.7,sm(28,13,ld));
 const td=terrD(x,z),T=mix(sm(32,27,td),sm(47,22,td),on);h=mix(h,13+(fbm(x*.09,z*.09)-.5)*1.3,T);h-=1.7*sm(7.5,4,hyp(x-73,z+13));
 h=mix(h,4.2,sm(41,30,foldD(x,z)));
 const rr=r+(vn(x/(r||1)*3.2+30,z/(r||1)*3.2+9)-.5)*16,b=sm(126,158,rr);h+=b*(30+18*fbm(x*.04,z*.04+40))+sm(126,140,rr)*3+sm(92,118,r)*(fbm(x*.03+5,z*.03+70)-.35)*6;
 {const dd=outD('dunes',x,z),fd=outD('frost',x,z),sd=outD('stones',x,z),bd=outD('bloom',x,z);h=mix(h,4+Math.sin(x*.19+z*.08)*1.5+Math.sin(z*.13-x*.05)*1.1,sm(34,20,dd));h+=sm(36,14,fd)*(6+fbm(x*.08,z*.08)*3);h+=sm(32,18,sd)*(fbm(x*.11+4,z*.11)-.35)*5;h=mix(h,3.6+(fbm(x*.05,z*.05)-.5)*2,sm(32,22,bd))}
 return h-on*sm(3,1.4,pd)*.14}
const HG=new Float32Array((GN+1)*(GN+1)),T0=new Float32Array((GN+1)*(GN+1)*4),T1=new Float32Array((GN+1)*(GN+1)*4);
for(let j=0;j<=GN;j++)for(let i=0;i<=GN;i++)HG[j*(GN+1)+i]=rawH(i*CELL-WORLD,j*CELL-WORLD);
function H(x,z){const u=clamp((x+WORLD)/CELL,0,GN-.001),w=clamp((z+WORLD)/CELL,0,GN-.001),i=u|0,j=w|0,a=u-i,b=w-j,k=j*(GN+1)+i;return mix(mix(HG[k],HG[k+1],a),mix(HG[k+GN+1],HG[k+GN+2],a),b)}
const slopeX=(x,z)=>(H(x+.5,z)-H(x-.5,z)),slopeZ=(x,z)=>(H(x,z+.5)-H(x,z-.5));
const waterAt=(x,z)=>lakeD(x,z)<34?LAKE:hyp(x-73,z+13)<8?SPA:-99;
function zoneAt(x,z){return foldD(x,z)<33?'fold':terrD(x,z)<33?'terrace':lakeD(x,z)<38?'tarn':woodD(x,z)<36?'wood':outD('dunes',x,z)<32?'dunes':outD('bloom',x,z)<32?'bloom':outD('frost',x,z)<32?'frost':outD('stones',x,z)<32?'stones':'meadow'}
(()=>{const C={meadow:lin(0x6d9438),wood:lin(0x3d6e40),terrace:lin(0x9c6a4c),tarn:lin(0x5f8f72),fold:lin(0x6c8f3c),hill:lin(0x45683f),dunes:lin(0xc4a062),bloom:lin(0x78a04a),frost:lin(0xb9c9cf),stones:lin(0x8b8a80)};
 for(let j=0;j<=GN;j++)for(let i=0;i<=GN;i++){const x=i*CELL-WORLD,z=j*CELL-WORLD,k=(j*(GN+1)+i),h=HG[k],wd=waterAt(x,z),sl=hyp(H(x+1,z)-H(x-1,z),H(x,z+1)-H(x,z-1))/2;
  const pd=pathD(x,z)+(fbm(x*.3,z*.3)-.5)*1.6;let dirt=sm(2.3,1.2,pd);for(const p of PLOTS){const d=Math.max(Math.abs(x-p[0]),Math.abs(z-p[1]));dirt=Math.max(dirt,sm(5.4,4.4,d)*.55)}dirt=Math.max(dirt,sm(6,3,hyp(x,z-50))*.7);
  let c=C.meadow.slice();const mx=(q,w)=>{for(let n=0;n<3;n++)c[n]=mix(c[n],q[n],w)};mx(C.hill,sm(120,140,hyp(x,z)));mx(C.wood,sm(42,24,woodD(x,z)));mx(C.tarn,sm(46,28,lakeD(x,z)));mx(C.terrace,sm(36,28,terrD(x,z)));mx(C.fold,sm(40,30,foldD(x,z)));for(const q of['dunes','bloom','frost','stones'])mx(C[q],sm(34,24,outD(q,x,z)));
  const snow=clamp(sm(30,22,outD('frost',x,z))*.95+sm(30,46,h)+sm(30,18,z+110+wob(x,z)*20)*.0+sm(-122,-138,z)*.9*sm(1.3,3,h),0,1),wet=sm(wd+1.2,wd-.1,h);
  let g=(1-dirt)*(1-sm(.75,1.15,sl))*(1-sm(wd+.5,wd+.1,h))*(1-snow);g*=1-.72*sm(36,28,terrD(x,z));g*=1-.25*sm(44,28,lakeD(x,z));g*=1-.92*sm(32,22,outD('dunes',x,z));g*=1-.6*sm(32,20,outD('stones',x,z));
  T0.set([h,g,dirt,wet],k*4);T1.set([...c,snow],k*4)}})();
const dirtAt=(x,z)=>{const i=Math.round((x+WORLD)/CELL),j=Math.round((z+WORLD)/CELL);return T0[(j*(GN+1)+i)*4+2]};

// -------- what stands on it
const W={props:[],solid:[],spots:[],lamps:[],cell:new Map()};
const prop=(m,x,z,o={})=>{const p={m,x,z,y:(o.y??H(x,z))+(o.dy||0),s:o.s||1,r:o.r??0,c:o.c||[1,1,1],rad:o.rad||3,w:Math.random()*6};W.props.push(p);if(o.solid)W.solid.push({x,z,r:o.solid*(o.s||1),h:p.y+(o.hh||6)});return p};
const spot=(f,x,y,z)=>W.spots.push({f,x,y,z,o:null,next:0});
(()=>{const r=rngOf(4242),R=(a,b)=>a+r()*(b-a);const put=[];const free=(x,z,d)=>{if(pathD(x,z)<2.6||foldD(x,z)<29.5)return false;for(const q of put)if(hyp(q[0]-x,q[1]-z)<d+q[2])return false;return true};
 const strew=(n,at,gap,f)=>{for(let i=0,g=0;i<n&&g<n*40;g++){const[x,z]=at();if(hyp(x,z)>152||H(x,z)<waterAt(x,z)+.35||!free(x,z,gap))continue;put.push([x,z,gap]);f(x,z,i);i++}};
 const disc=(x,z,a,b)=>()=>{const q=r()*TAU,d=Math.sqrt(R(a*a,b*b));return[x+Math.cos(q)*d,z+Math.sin(q)*d]};
 const apple=(x,z)=>{const s=R(.95,1.2),y=H(x,z),a=r()*TAU;prop('broad',x,z,{s,r:a,solid:.42,rad:5,c:[R(.95,1.15),R(.95,1.1),.85]});for(let i=0;i<5;i++){const q=a+i/5*TAU+R(-.3,.3);{const d=R(.95,1.3);spot(0,x+Math.cos(q)*d*s,y+(3.35-Math.sqrt(Math.max(0,1.82-d*d))-R(.28,.42))*s,z+Math.sin(q)*d*s)}}};
 // apples in the meadow, near the way
 for(const[x,z]of[[10,16],[-10,13],[12,-9],[-15,-12],[9,-27],[-16,25]]){put.push([x,z,3.4]);apple(x,z)}
 strew(6,disc(0,-4,14,34),3,(x,z)=>prop('broad',x,z,{s:R(1,1.5),r:r()*TAU,solid:.45,rad:6,c:[R(.85,1.1),R(.9,1.1),R(.7,.9)]}));
 strew(44,disc(-62,-5,6,33),2.3,(x,z,i)=>i%3?prop('pine',x,z,{s:R(.9,1.7),r:r()*TAU,solid:.4,rad:7,c:[R(.7,.95),R(.85,1.05),R(.8,1)]}):prop('broad',x,z,{s:R(1,1.5),r:r()*TAU,solid:.45,rad:6,c:[.62,R(.72,.9),.62]}));
 strew(16,disc(-4,-62,26,42),3,(x,z)=>prop('pine',x,z,{s:R(.9,1.5),r:r()*TAU,solid:.4,rad:7,c:[.9,1.15,1.25]}));
 strew(230,disc(0,0,122,151),2.4,(x,z)=>{if(H(x,z)<30)prop('pine',x,z,{s:R(1,2),r:r()*TAU,solid:.4,rad:8,c:[R(.7,.95),R(.8,1),R(.8,1)]})});
 // the new outer meadow, between the old hills and the far ring: groves, apple trees, rocks, flowers and berry bushes
 strew(8,disc(0,0,92,116),5,(x,z)=>apple(x,z));
 strew(60,disc(0,0,88,120),2.6,(x,z,i)=>i%4?prop('broad',x,z,{s:R(1,1.6),r:r()*TAU,solid:.45,rad:6,c:[R(.85,1.1),R(.9,1.1),R(.7,.9)]}):prop('pine',x,z,{s:R(.9,1.6),r:r()*TAU,solid:.4,rad:7,c:[R(.7,.95),R(.85,1.05),R(.8,1)]}));
 strew(24,disc(0,0,88,120),2,(x,z)=>prop('rock',x,z,{s:R(.6,1.7),r:r()*TAU,solid:.8,hh:1.1,dy:-.15,rad:2,c:[1,1,1]}));
 strew(12,disc(0,0,90,118),2.2,(x,z)=>{prop('bush',x,z,{s:1.1,r:r()*TAU,c:[1.25,.95,.5],rad:2});for(let i=0;i<3;i++){const a=i/3*TAU+R(0,1);spot(3,x+Math.cos(a)*.95,H(x,z)+R(.55,.95),z+Math.sin(a)*.95)}});
 strew(30,disc(0,0,88,118),1.2,(x,z)=>spot(1,x,H(x,z)+.16,z));
 strew(16,disc(0,0,88,118),1.2,(x,z)=>spot(5,x,H(x,z)+.12,z));
 // the dunes: cacti, sand-red spires, dry reeds
 strew(22,disc(...OUT.dunes,3,28),3,(x,z)=>prop('cactus',x,z,{s:R(.7,1.4),r:r()*TAU,solid:.35,hh:3,rad:4}));
 strew(9,disc(...OUT.dunes,4,28),3,(x,z)=>prop('spire',x,z,{s:R(.6,1.3),r:r()*TAU,solid:.75,hh:3,dy:-.2,rad:4}));
 strew(14,disc(...OUT.dunes,3,26),1.5,(x,z)=>prop('reed',x,z,{s:R(.6,1),r:r()*TAU,rad:2,c:[1.5,1.2,.6]}));
 // the blossom wood: pink trees, flowers and berry bushes under them
 strew(26,disc(...OUT.bloom,2,28),2.6,(x,z)=>prop('blossom',x,z,{s:R(.9,1.4),r:r()*TAU,solid:.42,rad:6}));
 strew(8,disc(...OUT.bloom,3,26),2.2,(x,z)=>{prop('bush',x,z,{s:1,r:r()*TAU,c:[1.1,.9,1],rad:2});for(let i=0;i<3;i++){const a=i/3*TAU+R(0,1);spot(2,x+Math.cos(a)*.9,H(x,z)+R(.5,.9),z+Math.sin(a)*.9)}});
 strew(24,disc(...OUT.bloom,2,27),1.2,(x,z)=>spot(5,x,H(x,z)+.12,z));
 // the frost hill: frosted pines and ice shards
 strew(24,disc(...OUT.frost,4,30),2.6,(x,z)=>prop('pine',x,z,{s:R(.9,1.6),r:r()*TAU,solid:.4,rad:7,c:[1.25,1.4,1.5]}));
 strew(14,disc(...OUT.frost,2,26),2.2,(x,z)=>prop('ice',x,z,{s:R(.6,1.3),r:r()*TAU,solid:.5,hh:2.5,dy:-.15,rad:3}));
 // the stone field: big rocks and stacks, a few hazel bushes
 strew(28,disc(...OUT.stones,2,28),2.4,(x,z)=>prop('rock',x,z,{s:R(1,2.4),r:r()*TAU,solid:.8,hh:1.6,dy:-.2,rad:3}));
 strew(10,disc(...OUT.stones,3,27),3,(x,z)=>prop('spire',x,z,{s:R(.9,1.8),r:r()*TAU,solid:.75,hh:3.5,dy:-.2,rad:4,c:[.75,.78,.82]}));
 strew(7,disc(...OUT.stones,3,26),2.2,(x,z)=>{prop('bush',x,z,{s:1.1,r:r()*TAU,c:[1.25,.95,.5],rad:2});for(let i=0;i<3;i++){const a=i/3*TAU+R(0,1);spot(3,x+Math.cos(a)*.95,H(x,z)+R(.55,.95),z+Math.sin(a)*.95)}});
 strew(30,disc(0,0,10,84),2,(x,z)=>{const T=terrD(x,z)<36;prop('rock',x,z,{s:R(.5,1.5),r:r()*TAU,solid:.8,hh:1.1,dy:-.15,rad:2,c:T?[1.25,.8,.62]:[1,1,1]})});
 strew(16,disc(66,-8,6,26),2,(x,z)=>prop('spire',x,z,{s:R(.7,1.7),r:r()*TAU,solid:.75,hh:3,dy:-.2,rad:4}));
 strew(9,disc(66,-8,5,24),2.2,(x,z)=>{prop('bush',x,z,{s:1.1,r:r()*TAU,c:[1.25,.95,.5],rad:2});for(let i=0;i<3;i++){const a=i/3*TAU+R(0,1);spot(3,x+Math.cos(a)*.95,H(x,z)+R(.55,.95),z+Math.sin(a)*.95)}});
 strew(11,disc(-60,-5,4,30),2.2,(x,z)=>{prop('bush',x,z,{s:1.15,r:r()*TAU,c:[.62,.75,.6],rad:2});for(let i=0;i<3;i++){const a=i/3*TAU+R(0,1);spot(2,x+Math.cos(a)*1,H(x,z)+R(.5,1),z+Math.sin(a)*1)}});
 strew(9,disc(-4,-60,24,36),2.2,(x,z)=>{prop('bush',x,z,{s:.9,r:r()*TAU,c:[.75,1.05,1.05],rad:2});for(let i=0;i<3;i++){const a=i/3*TAU+R(0,1);spot(4,x+Math.cos(a)*.8,H(x,z)+R(.45,.8),z+Math.sin(a)*.8)}});
 strew(22,()=>r()<.7?disc(-50,-4,4,34)():disc(0,-6,12,30)(),1.2,(x,z)=>spot(1,x,H(x,z)+.16,z));
 strew(14,disc(0,6,8,26),1.2,(x,z)=>spot(5,x,H(x,z)+.12,z));
 strew(26,disc(-4,-66,21,30),.8,(x,z)=>prop('reed',x,z,{s:R(.8,1.4),r:r()*TAU,rad:2}));
 // the fold: house, trader's cart, lamps, a wall of stones, washing on a line
 prop('house',0,69,{r:0,rad:8,y:4.2});for(const[x,z]of[[-2.6,68],[0,68],[2.6,68],[-2.6,71],[0,71],[2.6,71]])W.solid.push({x,z,r:1.75,h:12});
 prop('cart',7.4,45,{r:PI/2,rad:5,y:4.2});W.solid.push({x:8.3,z:45,r:1.25,h:7});W.solid.push({x:8.3,z:46.6,r:1,h:7});W.solid.push({x:8.3,z:43.4,r:1,h:7});
 prop('well',-6.5,58,{rad:3,y:4.2});W.solid.push({x:-6.5,z:58,r:1.05,h:5.3});prop('line',6.2,61,{r:.3,rad:5,y:4.2});
 for(const[x,z]of[[-3.2,39],[3.2,33],[-3,26],[-9,48],[9,54],[-9,62],[9,66]]){const p=prop('lamp',x,z,{rad:3,solid:.15,y:foldD(x,z)<30?4.2:undefined});W.lamps.push([x,p.y+2.55,z])}
 for(let i=0;i<46;i++){const a=i/46*TAU,x=Math.cos(a)*28.3,z=51+Math.sin(a)*28.3;if(Math.abs(x)<3.4&&z<40)continue;prop('wall',x,z,{r:-a+PI/2,rad:3,s:1,dy:-.1});W.solid.push({x,z,r:1.15,h:H(x,z)+1.05});W.solid.push({x:x+Math.cos(a+PI/2)*1.4,z:z+Math.sin(a+PI/2)*1.4,r:1.1,h:H(x,z)+1.05})}
 prop('sign',3.6,11,{r:.3,rad:2,solid:.15});prop('sign',-4.4,4,{r:-.5,rad:2,solid:.15});prop('bells',-2.5,-1.5,{r:.2,rad:4,solid:.2});
 for(const s of W.solid){const a=Math.floor((s.x-s.r-1)/6),b=Math.floor((s.x+s.r+1)/6),c=Math.floor((s.z-s.r-1)/6),d=Math.floor((s.z+s.r+1)/6);for(let i=a;i<=b;i++)for(let j=c;j<=d;j++){const k=i*1000+j;if(!W.cell.has(k))W.cell.set(k,[]);W.cell.get(k).push(s)}}})();
const NONE=[],solidsAt=(x,z)=>W.cell.get(Math.floor(x/6)*1000+Math.floor(z/6))||NONE;
