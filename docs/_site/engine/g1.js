
(function(){
'use strict';
/* ================= helpers ================= */
const clamp=(v,a,b)=>v<a?a:v>b?b:v;
const clamp01=v=>clamp(v,0,1);
const rnd=(a,b)=>a+Math.random()*(b-a);
const pick=a=>a[Math.floor(Math.random()*a.length)];
function lerpAng(a,b,t){let d=(b-a)%(Math.PI*2);if(d>Math.PI)d-=Math.PI*2;if(d<-Math.PI)d+=Math.PI*2;return a+d*t;}
function angDiff(a,b){let d=(a-b)%(Math.PI*2);if(d>Math.PI)d-=Math.PI*2;if(d<-Math.PI)d+=Math.PI*2;return d;}
function mulberry(a){return function(){a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};}
function hash2(ix,iz){const n=Math.sin(ix*127.1+iz*311.7)*43758.5453;return n-Math.floor(n);}
function vnoise(x,z){const ix=Math.floor(x),iz=Math.floor(z),fx=x-ix,fz=z-iz;
 const a=hash2(ix,iz),b=hash2(ix+1,iz),c=hash2(ix,iz+1),d=hash2(ix+1,iz+1);
 const ux=fx*fx*(3-2*fx),uz=fz*fz*(3-2*fz);
 return a+(b-a)*ux+(c-a)*uz+(a-b-c+d)*ux*uz;}
function fbm(x,z){let v=0,amp=1,f=1,s=0;for(let i=0;i<3;i++){v+=vnoise(x*f+13.7,z*f+7.3)*amp;s+=amp;amp*=0.5;f*=2.1;}return v/s;}
/* ================= audio ================= */
let AC=null;
function initAudio(){if(!AC){try{AC=new(window.AudioContext||window.webkitAudioContext)();}catch(e){}}if(AC&&AC.state==='suspended')AC.resume();}
function tone(f0,f1,dur,type,vol,delay){if(!AC)return;const t=AC.currentTime+(delay||0);const o=AC.createOscillator(),g=AC.createGain();o.type=type||'square';o.frequency.setValueAtTime(f0,t);o.frequency.exponentialRampToValueAtTime(Math.max(f1,1),t+dur);g.gain.setValueAtTime(vol,t);g.gain.exponentialRampToValueAtTime(0.001,t+dur);o.connect(g);g.connect(AC.destination);o.start(t);o.stop(t+dur+0.03);}
function noiseBurst(dur,vol,delay){if(!AC)return;const t=AC.currentTime+(delay||0);const buf=AC.createBuffer(1,AC.sampleRate*dur,AC.sampleRate);const d=buf.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=(Math.random()*2-1)*(1-i/d.length);const src=AC.createBufferSource();src.buffer=buf;const g=AC.createGain();g.gain.setValueAtTime(vol,t);g.gain.exponentialRampToValueAtTime(0.001,t+dur);src.connect(g);g.connect(AC.destination);src.start(t);}
const sfx={swing:()=>noiseBurst(0.12,0.14),hit:()=>tone(190,60,0.15,'sawtooth',0.2),shoot:()=>noiseBurst(0.07,0.12),pickup:()=>tone(600,950,0.12,'sine',0.15),quest:()=>{tone(523,523,0.1,'sine',0.15);tone(784,784,0.16,'sine',0.15,0.11);},level:()=>tone(400,820,0.25,'triangle',0.2),coin:()=>tone(900,1300,0.09,'square',0.08),die:()=>tone(280,45,0.4,'sawtooth',0.2),loot:()=>tone(300,600,0.1,'sine',0.12)};
/* ================= world consts ================= */
const WORLD=340, WATER_Y=3.4, DAYLEN=240;
const VILLAGE={x:40,z:-30}, CASTLE={x:-45,z:25}, ARENA={x:0,z:-70}, HIDEOUT={x:70,z:45}, CAGE={x:75,z:49}, BARRACKS={x:-70,z:-40};
const FLATS=[{x:-45,z:25,r:16},{x:40,z:-30,r:20},{x:-70,z:-40,r:14},{x:70,z:45,r:13},{x:0,z:-70,r:19},{x:-10,z:75,r:14},{x:95,z:-75,r:11},{x:-90,z:60,r:6}];
FLATS.forEach(f=>f.h=0);
function rawH(x,z){let h=3+fbm(x*0.02,z*0.02)*9+Math.sin(x*0.05)*Math.cos(z*0.045)*1.5;return h;}
function terrainH(x,z){let h=rawH(x,z);
 for(const f of FLATS){const d=Math.hypot(x-f.x,z-f.z);if(d<f.r){const t=1-d/f.r,s=t*t*(3-2*t);h+=(f.h-h)*s;}}
 return h;}
/* ================= three init ================= */
let scene,camera,renderer,clock,sun,hemi,playerLight,stars,waterMesh;
let terrain,clouds=[],cloudMat,fires=[],slash,bowMesh;
const colliders=[],treeCols=[];
function init3D(){
 scene=new THREE.Scene();
 scene.fog=new THREE.Fog(0x87c5f0,55,260);
 camera=new THREE.PerspectiveCamera(60,innerWidth/innerHeight,0.1,520);
 camera.position.set(40,12,-10);
 renderer=new THREE.WebGLRenderer({antialias:true,powerPreference:'high-performance'});
 renderer.setSize(innerWidth,innerHeight);
 renderer.setPixelRatio(Math.min(devicePixelRatio,1.8));
 renderer.shadowMap.enabled=true;renderer.shadowMap.type=THREE.PCFSoftShadowMap;
 if('outputEncoding' in renderer)renderer.outputEncoding=THREE.sRGBEncoding;
 renderer.toneMapping=THREE.ACESFilmicToneMapping;
 renderer.toneMappingExposure=1.15;
 document.getElementById('warbandRoot').insertBefore(renderer.domElement,document.getElementById('hud'));
 hemi=new THREE.HemisphereLight(0xbfd9ff,0x4a5b3a,1.0);scene.add(hemi);
 sun=new THREE.DirectionalLight(0xfff3d8,1.5);sun.castShadow=true;
 sun.shadow.mapSize.set(1024,1024);sun.shadow.bias=-0.0005;
 const sc=sun.shadow.camera;sc.left=-60;sc.right=60;sc.top=60;sc.bottom=-60;sc.near=40;sc.far=300;
 scene.add(sun);scene.add(sun.target);
 playerLight=new THREE.PointLight(0xffd9a0,0,16,2);scene.add(playerLight);
 const sg=new THREE.BufferGeometry();const arr=new Float32Array(400*3);
 for(let i=0;i<400;i++){const a=Math.random()*Math.PI*2,el=Math.random()*1.3+0.15,r=230;
  arr[i*3]=Math.cos(a)*Math.cos(el)*r;arr[i*3+1]=Math.sin(el)*r+20;arr[i*3+2]=Math.sin(a)*Math.cos(el)*r;}
 sg.setAttribute('position',new THREE.BufferAttribute(arr,3));
 stars=new THREE.Points(sg,new THREE.PointsMaterial({color:0xffffff,size:1.6,transparent:true,opacity:0}));
 scene.add(stars);
 addEventListener('resize',()=>{camera.aspect=innerWidth/innerHeight;camera.updateProjectionMatrix();renderer.setSize(innerWidth,innerHeight);});
}
/* ================= world build ================= */
const dummy=new THREE.Object3D();
function makeInstanced(geo,mat,count,shadow){const m=new THREE.InstancedMesh(geo,mat,count);m.instanceMatrix.setUsage(THREE.DynamicDrawUsage);m.frustumCulled=false;m.castShadow=!!shadow;m.receiveShadow=true;scene.add(m);return m;}
function placeInst(mesh,i,x,y,z,ry,s,sx,sy,sz){dummy.position.set(x,y,z);dummy.rotation.set(0,ry,0);dummy.scale.set(sx!==undefined?sx:s,sy!==undefined?sy:s,sz!==undefined?sz:s);dummy.updateMatrix();mesh.setMatrixAt(i,dummy.matrix);}
function mesh(geo,mat,x,y,z,ry){const m=new THREE.Mesh(geo,mat);m.position.set(x,y,z);if(ry)m.rotation.y=ry;m.castShadow=true;m.receiveShadow=true;return m;}
const mStone=new THREE.MeshLambertMaterial({color:0x9aa3ad}),mStoneD=new THREE.MeshLambertMaterial({color:0x7d8791});
const mWood=new THREE.MeshLambertMaterial({color:0x6b4a2f}),mRoof=new THREE.MeshLambertMaterial({color:0x8c3b2e});
const mWall=new THREE.MeshLambertMaterial({color:0xd9c9a8}),mRoof2=new THREE.MeshLambertMaterial({color:0xb0553a});
const mDark=new THREE.MeshLambertMaterial({color:0x3a3f4a});
const boxGeo=new THREE.BoxGeometry(1,1,1),cylGeo=new THREE.CylinderGeometry(0.5,0.5,1,8),coneGeo=new THREE.ConeGeometry(0.5,1,6),sphGeo=new THREE.SphereGeometry(0.5,8,6);
function box(w,h,d,mat,x,y,z,ry,g){const m=mesh(boxGeo,mat,x,y,z,ry);m.scale.set(w,h,d);(g||scene).add(m);return m;}
function cyl(r,rt,h,seg,mat,x,y,z,g){const m=mesh(seg?new THREE.CylinderGeometry(r,rt||r,h,seg):cylGeo,mat,x,y,z);if(seg!==8)m.geometry=new THREE.CylinderGeometry(r,rt||r,h,seg);m.scale.set(1,1,1);(g||scene).add(m);return m;}
function cone(r,h,seg,mat,x,y,z,ry,g){const m=new THREE.Mesh(seg?new THREE.ConeGeometry(r,h,seg):coneGeo,mat);m.position.set(x,y,z);if(ry)m.rotation.y=ry;m.castShadow=true;m.receiveShadow=true;(g||scene).add(m);return m;}
/* ================= textures (drawn once on canvases) ================= */
function wbSpeckle(x,S,n,a,cols){for(let i=0;i<n;i++){x.fillStyle=cols?cols[i%cols.length]:(Math.random()<.5?'rgba(0,0,0,'+(Math.random()*a)+')':'rgba(255,255,255,'+(Math.random()*a)+')');x.fillRect(Math.random()*S,Math.random()*S,1+Math.random()*2,1+Math.random()*2)}}
function wbCanvasTex(draw){const c=document.createElement('canvas');c.width=c.height=256;const x=c.getContext('2d');draw(x,256);const t=new THREE.CanvasTexture(c);t.wrapS=t.wrapT=THREE.RepeatWrapping;t.anisotropy=4;if('encoding' in t)t.encoding=THREE.sRGBEncoding;return t}
const TX={};
TX.stone=wbCanvasTex((x,S)=>{x.fillStyle='#55524d';x.fillRect(0,0,S,S);const rows=7,rh=S/rows;
 for(let r=0;r<rows;r++){let cx=(r%2)?-24:0;while(cx<S){const w=40+Math.random()*34,g=120+Math.random()*60|0;
  x.fillStyle='rgb('+g+','+(g-2)+','+(g-8)+')';x.fillRect(cx+3,r*rh+3,w-6,rh-6);
  const gr=x.createLinearGradient(0,r*rh,0,r*rh+rh);gr.addColorStop(0,'rgba(255,255,255,.16)');gr.addColorStop(1,'rgba(0,0,0,.22)');x.fillStyle=gr;x.fillRect(cx+3,r*rh+3,w-6,rh-6);
  if(cx+w>S){x.fillStyle='rgb('+g+','+(g-2)+','+(g-8)+')';x.fillRect(cx+3-S,r*rh+3,w-6,rh-6)}cx+=w}}
 wbSpeckle(x,S,2600,.16)});
TX.plaster=wbCanvasTex((x,S)=>{x.fillStyle='#e2d6bc';x.fillRect(0,0,S,S);wbSpeckle(x,S,3000,.08);
 for(let i=0;i<14;i++){x.fillStyle='rgba(120,100,70,.06)';x.beginPath();x.arc(Math.random()*S,Math.random()*S,10+Math.random()*30,0,7);x.fill()}
 x.fillStyle='#4a3020';const b=16;x.fillRect(0,0,b,S);x.fillRect(S/2-b/2,0,b,S);x.fillRect(0,0,S,b);x.fillRect(0,S-b,S,b);
 x.save();x.translate(S/2,S/2);x.lineWidth=b;x.strokeStyle='#4a3020';x.beginPath();x.moveTo(-S/2,S/2);x.lineTo(0,-S/2+b);x.stroke();x.restore();
 x.fillStyle='rgba(0,0,0,.18)';for(let i=0;i<40;i++)x.fillRect(Math.random()*S,Math.random()*S,1,6)});
TX.wood=wbCanvasTex((x,S)=>{const n=6,h=S/n;for(let i=0;i<n;i++){const g=Math.random()*30|0;x.fillStyle='rgb('+(118+g)+','+(80+g*.7|0)+','+(48+g*.4|0)+')';x.fillRect(0,i*h,S,h);
  x.strokeStyle='rgba(60,35,18,.35)';for(let k=0;k<5;k++){x.beginPath();const y0=i*h+4+Math.random()*(h-8);x.moveTo(0,y0);for(let xx=0;xx<=S;xx+=16)x.lineTo(xx,y0+Math.sin(xx*.05+k)*2);x.stroke()}
  x.fillStyle='rgba(30,18,8,.65)';x.fillRect(0,i*h,S,2);const j=Math.random()*S;x.fillRect(j,i*h,2,h);x.fillStyle='#2a1a10';x.fillRect(j+6,i*h+5,3,3);x.fillRect(j+6,i*h+h-8,3,3)}});
TX.roof=wbCanvasTex((x,S)=>{x.fillStyle='#5a2418';x.fillRect(0,0,S,S);const rows=8,rh=S/rows,tw=S/8;
 for(let r=0;r<rows;r++)for(let k=-1;k<9;k++){const cx=k*tw+((r%2)?tw/2:0),g=Math.random()*40|0;x.fillStyle='rgb('+(150+g)+','+(66+g/2|0)+','+(44+g/3|0)+')';
  x.beginPath();x.moveTo(cx+1,r*rh);x.lineTo(cx+tw-1,r*rh);x.lineTo(cx+tw-1,r*rh+rh*.7);x.quadraticCurveTo(cx+tw/2,r*rh+rh+3,cx+1,r*rh+rh*.7);x.closePath();x.fill();
  x.fillStyle='rgba(0,0,0,.25)';x.fillRect(cx+1,r*rh,tw-2,3)}wbSpeckle(x,S,1200,.12)});
TX.thatch=wbCanvasTex((x,S)=>{x.fillStyle='#9c7a3c';x.fillRect(0,0,S,S);for(let i=0;i<2600;i++){const v=Math.random();x.strokeStyle=v<.4?'rgba(70,50,20,.5)':v<.8?'rgba(214,180,104,.55)':'rgba(240,214,150,.5)';
  const px=Math.random()*S,py=Math.random()*S;x.beginPath();x.moveTo(px,py);x.lineTo(px+Math.random()*3-1.5,py+8+Math.random()*10);x.stroke()}
 for(let r=0;r<6;r++){x.fillStyle='rgba(40,28,10,.35)';x.fillRect(0,r*S/6,S,3)}});
TX.bark=wbCanvasTex((x,S)=>{x.fillStyle='#5b4430';x.fillRect(0,0,S,S);for(let i=0;i<90;i++){x.strokeStyle=Math.random()<.5?'rgba(30,20,12,.6)':'rgba(140,110,80,.35)';x.lineWidth=1+Math.random()*3;
  const px=Math.random()*S;x.beginPath();x.moveTo(px,0);for(let y=0;y<=S;y+=16)x.lineTo(px+Math.sin(y*.04+i)*4,y);x.stroke()}});
TX.leaves=wbCanvasTex((x,S)=>{x.fillStyle='#365e28';x.fillRect(0,0,S,S);const cols=['#2a4c1f','#4b7a33','#5f9440','#22401a','#6ea64a'];
 for(let i=0;i<1400;i++){x.fillStyle=cols[i%5];x.beginPath();x.ellipse(Math.random()*S,Math.random()*S,2+Math.random()*4,1.5+Math.random()*2.5,Math.random()*3,0,7);x.fill()}});
// the grass is multiplied by the ground's own colour: a light, low-contrast tile (soft clumps and short blades), so the ground reads as grass without dark stripes
// the same meadow as the campaign map (clumps, blades and a few flowers, seamless), so walking out of the map looks like the map
{const N=512,gc=document.createElement('canvas');gc.width=gc.height=N;const gx=gc.getContext('2d'),R=(a,b)=>a+Math.random()*(b-a),P=l=>l[Math.floor(Math.random()*l.length)];
 gx.fillStyle='#4f8f3e';gx.fillRect(0,0,N,N);
 const wrap=f=>{for(const ox of[-N,0,N])for(const oy of[-N,0,N]){gx.save();gx.translate(ox,oy);f();gx.restore()}};
 for(let i=0;i<260;i++){const x=Math.random()*N,y=Math.random()*N,r=R(6,22),c=P(["rgba(70,125,50,.35)","rgba(95,150,62,.3)","rgba(58,108,44,.32)","rgba(120,165,70,.22)"]);wrap(()=>{gx.fillStyle=c;gx.beginPath();gx.arc(x,y,r,0,6.3);gx.fill()})}
 for(let i=0;i<9000;i++){const x=Math.random()*N,y=Math.random()*N,h=R(4,11),l=R(-2.5,2.5),c=P(["rgba(52,100,38,.55)","rgba(78,135,52,.5)","rgba(118,170,72,.45)","rgba(150,190,90,.35)"]);
  wrap(()=>{gx.strokeStyle=c;gx.lineWidth=R(1,1.8);gx.beginPath();gx.moveTo(x,y);gx.quadraticCurveTo(x+l*.3,y-h*.6,x+l,y-h);gx.stroke()})}
 for(let i=0;i<70;i++){const x=Math.random()*N,y=Math.random()*N,c=P(["#f6f2da","#f2d54a","#e07ac8","#9fc8ff"]);wrap(()=>{gx.fillStyle=c;gx.fillRect(x,y,3,3);gx.fillStyle="rgba(255,255,255,.5)";gx.fillRect(x+1,y,1,1)})}
 TX.grass=new THREE.CanvasTexture(gc);TX.grass.wrapS=TX.grass.wrapT=THREE.RepeatWrapping;TX.grass.anisotropy=8;if('encoding' in TX.grass)TX.grass.encoding=THREE.sRGBEncoding;TX.grass.repeat.set(60,60)}
function wbTexR(name,w,h){const t=TX[name].clone();t.needsUpdate=true;t.repeat.set(w/2.5,h/2.5);return t}
/* materials get their textures; colours turn light so the picture shows */
mStone.map=TX.stone;mStone.color.set(0xe6e6e6);mStoneD.map=TX.stone;mStoneD.color.set(0xa8aab0);
mWood.map=TX.wood;mWood.color.set(0xffffff);mRoof.map=TX.roof;mRoof.color.set(0xffffff);
mWall.map=TX.plaster;mWall.color.set(0xffffff);mRoof2.map=TX.thatch;mRoof2.color.set(0xffffff);
const mGlass=new THREE.MeshLambertMaterial({color:0x2b2a26,emissive:0x5a3a12});
/* boxes, cylinders and cones repeat their texture by size (one picture per 2.5 units) instead of stretching it */
const _tbg={};
function texBoxGeo(w,h,d){const k=w.toFixed(2)+'_'+h.toFixed(2)+'_'+d.toFixed(2);if(_tbg[k])return _tbg[k];const g=new THREE.BoxGeometry(1,1,1),uv=g.attributes.uv,T=2.5;
 const sz=[[d,h],[d,h],[w,d],[w,d],[w,h],[w,h]];for(let f=0;f<6;f++)for(let i=0;i<4;i++){const j=f*4+i;uv.setXY(j,uv.getX(j)*sz[f][0]/T,uv.getY(j)*sz[f][1]/T)}return _tbg[k]=g}
box=function(w,h,d,mat,x,y,z,ry,g){const m=new THREE.Mesh(mat&&mat.map?texBoxGeo(Math.abs(w),Math.abs(h),Math.abs(d)):boxGeo,mat);m.position.set(x,y,z);if(ry)m.rotation.y=ry;m.castShadow=true;m.receiveShadow=true;m.scale.set(w,h,d);(g||scene).add(m);return m};
function wbScaleUV(geo,U,V){const uv=geo.attributes.uv;for(let i=0;i<uv.count;i++)uv.setXY(i,uv.getX(i)*U,uv.getY(i)*V);uv.needsUpdate=true;return geo}
{const _cyl=cyl,_cone=cone;
 cyl=function(r,rt,h,seg,mat,x,y,z,g){const m=_cyl(r,rt,h,seg,mat,x,y,z,g);if(mat&&mat.map){m.geometry=wbScaleUV(m.geometry.clone(),2*Math.PI*Math.max(r,rt||r)/2.5,Math.max(.2,h/2.5))}return m};
 cone=function(r,h,seg,mat,x,y,z,ry,g){const m=_cone(r,h,seg,mat,x,y,z,ry,g);if(mat&&mat.map){m.geometry=wbScaleUV(m.geometry.clone(),2*Math.PI*r/2.5,Math.max(.3,h/2.5))}return m};}
/* a pitched roof: a triangle across the width pushed along the depth */
function wbGable(w,d,h,mat,x,y,z,parent){const s=new THREE.Shape();s.moveTo(-w/2,0);s.lineTo(w/2,0);s.lineTo(0,h);s.lineTo(-w/2,0);
 const geo=new THREE.ExtrudeGeometry(s,{depth:d,bevelEnabled:false});geo.translate(0,0,-d/2);wbScaleUV(geo,.4,.4);
 const m=new THREE.Mesh(geo,mat);m.position.set(x,y,z);m.castShadow=true;m.receiveShadow=true;parent.add(m);return m}
/* a timber house: stone footing, walls, corner posts, a pitched roof, a door and lit windows on the front (+z) */
function wbHouse(g,x,z,ry,o){const hg=new THREE.Group();hg.position.set(x,0,z);hg.rotation.y=ry;g.add(hg);
 const W=o.w,D=o.d,H=o.h;let top=.4;
 box(W+.3,.4,D+.3,mStone,0,.2,0,0,hg);
 box(W,H,D,o.wall||mWall,0,top+H/2,0,0,hg);
 for(const sx of[-1,1])for(const sz of[-1,1])box(.24,H,.24,mWood,sx*W/2,top+H/2,sz*D/2,0,hg);
 top+=H;
 if(o.upper){box(W+.4,.25,D+.4,mWood,0,top+.12,0,0,hg);top+=.25;box(W+.3,o.upper,D+.3,mWall,0,top+o.upper/2,0,0,hg);
  for(const sx of[-1,1])for(const sz of[-1,1])box(.24,o.upper,.24,mWood,sx*(W/2+.15),top+o.upper/2,sz*(D/2+.15),0,hg);
  for(const wx of[-W/3,0,W/3])box(.7,.7,.1,mGlass,wx,top+o.upper*.55,D/2+.2,0,hg);top+=o.upper}
 box(W+.5,.2,.22,mWood,0,top,D/2+.02,0,hg);box(W+.5,.2,.22,mWood,0,top,-D/2-.02,0,hg);
 wbGable(W+.9,D+.9,o.rh||1.7,o.roof||mRoof2,0,top,0,hg);
 if(o.chimney){box(.7,2.4,.7,mStone,W/2-.8,top+.8,-.4,0,hg)}
 box(1.05,1.9,.14,mWood,0,.4+.95,D/2+.07,0,hg);box(1.3,.14,.2,mWood,0,.4+1.95,D/2+.08,0,hg);
 box(.75,.65,.1,mGlass,-W/2+1.05,.4+H*.58,D/2+.05,0,hg);box(.75,.65,.1,mGlass,W/2-1.05,.4+H*.58,D/2+.05,0,hg);
 box(.1,.65,.75,mGlass,W/2+.05,.4+H*.58,0,0,hg);box(.1,.65,.75,mGlass,-W/2-.05,.4+H*.58,0,0,hg);
 const dd=D/2+1.25;return{x:g.position.x+x+Math.sin(ry)*dd,z:g.position.z+z+Math.cos(ry)*dd,yaw:ry,hg}}
function wbCone(r,h,seg,y){const g=new THREE.ConeGeometry(r,h,seg);g.translate(0,y,0);return g}
function wbIco(r,x,y,z){const g=new THREE.IcosahedronGeometry(r,1);g.translate(x,y,z);return g}
function wbMerge(list){let n=0;const parts=list.map(g=>{const q=g.index?g.toNonIndexed():g;n+=q.attributes.position.count;return q});
 const P=new Float32Array(n*3),N=new Float32Array(n*3),U=new Float32Array(n*2);let o=0;
 for(const q of parts){P.set(q.attributes.position.array,o*3);N.set(q.attributes.normal.array,o*3);U.set(q.attributes.uv.array,o*2);o+=q.attributes.position.count}
 const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.BufferAttribute(P,3));g.setAttribute('normal',new THREE.BufferAttribute(N,3));g.setAttribute('uv',new THREE.BufferAttribute(U,2));return g}
const WB_DOORS=[];
/* one map for both views: campaign map coords = walking world coords * WB_K */
const WB_K=1.15;window.WB_K=WB_K;
const WB_TOWNS=[
 {name:'Praven',kind:'city',x:CASTLE.x,z:CASTLE.z,col:0x3f8ef0,main:true},
 {name:'Ibiran',kind:'village',x:VILLAGE.x,z:VILLAGE.z,main:true},
 {name:'Ehlar',kind:'village',x:-150/WB_K,z:-20/WB_K},
 {name:'Odasan',kind:'village',x:165/WB_K,z:10/WB_K},
 {name:'Uxhal',kind:'city',x:-30/WB_K,z:-140/WB_K,col:0x3f8ef0},
 {name:'Dhirim',kind:'city',x:85/WB_K,z:-120/WB_K,col:0x3f8ef0},
 {name:'Jelkala',kind:'city',x:130/WB_K,z:70/WB_K,col:0xe05a4a},
 {name:'Veluca',kind:'city',x:15/WB_K,z:150/WB_K,col:0xe05a4a}];
window.WB_TOWNS=WB_TOWNS;
WB_TOWNS.forEach(t=>{if(!t.main)FLATS.push({x:t.x,z:t.z,r:t.kind==='city'?24:19,h:0,town:1});
 /* the gate faces the middle of the world, so the road in is always open */
 t.ry=Math.atan2(-t.x,-t.z);});
WB_TOWNS[0].ry=Math.atan2(VILLAGE.x-CASTLE.x,VILLAGE.z-CASTLE.z);
function wbRot(gx,gz,ry,lx,lz){return{x:gx+lx*Math.cos(ry)+lz*Math.sin(ry),z:gz-lx*Math.sin(ry)+lz*Math.cos(ry)}}
function wbSign(hg,a,b,x,y,z){const c=document.createElement('canvas');c.width=256;c.height=96;const q=c.getContext('2d');q.fillStyle='#3a2414';q.fillRect(0,0,256,96);q.strokeStyle='#c8a060';q.lineWidth=6;q.strokeRect(4,4,248,88);
 q.fillStyle='#f0d890';q.font='bold 28px Georgia,serif';q.textAlign='center';q.fillText(a,128,42);q.fillText(b,128,80);const t=new THREE.CanvasTexture(c);if('encoding' in t)t.encoding=THREE.sRGBEncoding;
 const sg=new THREE.Mesh(new THREE.PlaneGeometry(1.8,.68),new THREE.MeshLambertMaterial({map:t,side:THREE.DoubleSide}));sg.position.set(x,y,z);hg.add(sg);box(.08,.08,.6,mWood,x,y+.4,z-.2,0,hg)}
/* a stone castle: eight walls with merlons, round towers, a gatehouse on +z and a keep with the great hall door */
function wbCastle(t){const gx=t.x,gz=t.z,ry=t.ry,h=terrainH(gx,gz);const g=new THREE.Group();g.position.set(gx,h,gz);g.rotation.y=ry;scene.add(g);
 const R=10,WH=4.2,T=1.1,L=2*R*Math.sin(Math.PI/8),RM=R*Math.cos(Math.PI/8),OPEN=5;
 const ban=new THREE.MeshLambertMaterial({color:t.col||0xc22,side:THREE.DoubleSide});
 const seg=(m,off,len)=>{const tx=-Math.sin(m),tz=Math.cos(m),cx=Math.cos(m)*RM+tx*off,cz=Math.sin(m)*RM+tz*off,th=-m-Math.PI/2;
  box(len,WH,T,mStone,cx,WH/2,cz,th,g);box(len,.3,T+.3,mStoneD,cx,WH+.15,cz,th,g);
  const n=Math.max(1,Math.floor(len/1.15));for(let j=0;j<n;j++){const o=-len/2+.45+j*(len-.9)/Math.max(1,n-1);
   box(.55,.6,.35,mStone,cx+tx*o+Math.cos(m)*(T/2),WH+.6,cz+tz*o+Math.sin(m)*(T/2),th,g)}};
 for(let k=0;k<8;k++){const m=Math.PI/2+k*Math.PI/4;
  if(k===0){const pl=(L-OPEN)/2;seg(m,-(OPEN/2+pl/2),pl);seg(m,OPEN/2+pl/2,pl);
   const cx=0,cz=RM;box(OPEN+.6,1.3,T+.6,mStoneD,cx,WH-.35,cz,0,g);
   for(let j=0;j<5;j++)box(.55,.6,.4,mStone,-OPEN/2+.5+j*(OPEN-1)/4,WH+.6,cz+.5,0,g);
   for(let j=0;j<7;j++)box(.08,.9,.08,mDark,-OPEN/2+.6+j*(OPEN-1.2)/6,WH-1.2,cz-.2,0,g);
   const dl=box(OPEN/2-.1,2.9,.18,mWood,-OPEN/2+.1,1.45,cz-.6,0,g);dl.rotation.y=-1.3;dl.position.x=-OPEN/2+.2;dl.position.z=cz-.6-OPEN/4;
   const dr=box(OPEN/2-.1,2.9,.18,mWood,OPEN/2-.1,1.45,cz-.6,0,g);dr.rotation.y=1.3;dr.position.x=OPEN/2-.2;dr.position.z=cz-.6-OPEN/4;
   [-1,1].forEach(s=>{const b=new THREE.Mesh(new THREE.PlaneGeometry(1,2.2),ban);b.position.set(s*(OPEN/2+1.2),WH-1.3,cz+T/2+.05);g.add(b)});
  }else seg(m,0,L)}
 for(let k=0;k<8;k++){const a=Math.PI/2+Math.PI/8+k*Math.PI/4,x=Math.cos(a)*R,z=Math.sin(a)*R,TH=WH+2.4;
  cyl(1.55,1.8,TH,10,mStoneD,x,TH/2,z,g);cyl(1.85,1.85,.55,10,mStone,x,TH+.27,z,g);
  for(let j=0;j<8;j++){const b=j/8*Math.PI*2;box(.45,.55,.45,mStone,x+Math.cos(b)*1.65,TH+.8,z+Math.sin(b)*1.65,-b,g)}
  if(k%2===0)cone(2.15,2.8,10,mRoof,x,TH+2.2,z,null,g);
  box(.15,.7,.1,mGlass,x+Math.cos(a)*1.72,TH*.6,z+Math.sin(a)*1.72,-a-Math.PI/2,g)}
 /* the keep */
 const KW=7,KH=8,kz=-1.2;
 box(KW+.6,.6,KW+.6,mStoneD,0,.3,kz,0,g);box(KW,KH,KW,mStone,0,KH/2,kz,0,g);box(KW+.5,.35,KW+.5,mStoneD,0,KH+.17,kz,0,g);
 for(let s=0;s<4;s++)for(let j=0;j<5;j++){const o=-KW/2+.5+j*(KW-1)/4,a=s*Math.PI/2,px=s%2?((s===1?1:-1)*(KW/2+.1)):o,pz=s%2?o:((s===0?1:-1)*(KW/2+.1));box(.55,.65,.55,mStone,px,KH+.65,kz+pz,0,g)}
 [[-1,-1],[1,-1],[-1,1],[1,1]].forEach(p=>{const x=p[0]*KW/2,z=kz+p[1]*KW/2;cyl(.95,1.05,KH+2.4,8,mStoneD,x,(KH+2.4)/2,z,g);cone(1.25,2.2,8,mRoof,x,KH+3.5,z,null,g)});
 for(const fy of[KH*.45,KH*.75])for(const fx of[-1.8,1.8]){box(.35,.9,.1,mGlass,fx,fy,kz+KW/2+.03,0,g);box(.1,.9,.35,mGlass,KW/2+.03,fy,kz+fx,0,g);box(.1,.9,.35,mGlass,-KW/2-.03,fy,kz+fx,0,g)}
 box(1.7,2.7,.22,mWood,0,1.35+.6,kz+KW/2+.1,0,g);box(2.2,.35,.35,mStoneD,0,3.1+.6,kz+KW/2+.12,0,g);box(2.6,.25,1.6,mStone,0,.12,kz+KW/2+.8,0,g);
 [-1,1].forEach(s=>{const b=new THREE.Mesh(new THREE.PlaneGeometry(1.3,3),ban);b.position.set(s*2.1,KH*.62,kz+KW/2+.06);g.add(b)});
 cyl(.07,.07,4.5,6,mWood,0,KH+2.6,kz,g);const flag=new THREE.Mesh(new THREE.PlaneGeometry(2,1.2),ban);flag.position.set(1,KH+4.1,kz);flag.castShadow=false;g.add(flag);t.flag=flag;
 /* courtyard: well, barrels, a dummy */
 cyl(.8,.8,.7,10,mStone,-4.6,.35,4,g);cyl(.06,.06,1.4,5,mWood,-5.2,1.2,4,g);cyl(.06,.06,1.4,5,mWood,-4,1.2,4,g);box(1.6,.12,.12,mWood,-4.6,1.9,4,0,g);
 for(const bp of[[4.6,3.6],[5.2,4.4],[4.2,4.6]])cyl(.38,.38,.9,8,mWood,bp[0],.45,bp[1],g);
 g.traverse(o=>{o.castShadow=true;o.receiveShadow=true});
 colliders.push({x:gx,z:gz,r:R+.6,thick:3.2,gap:Math.atan2(Math.cos(ry),Math.sin(ry)),gapHalf:(OPEN/2-.4)/RM,solid:false});
 const kc=wbRot(gx,gz,ry,0,kz);colliders.push({x:kc.x,z:kc.z,r:KW/2+.6,solid:true});
 const dp=wbRot(gx,gz,ry,0,kz+KW/2+1.7);WB_DOORS.push({id:'door_hall',kind:'hall',label:'🏰 '+t.name+' Hall',x:dp.x,z:dp.z,yaw:ry});
 const gp=wbRot(gx,gz,ry,0,R+5);t.gate={x:gp.x,z:gp.z};
 /* a town outside the gate with an inn */
 const og=new THREE.Group();og.position.set(gx,h,gz);scene.add(og);
 [[-7,15,.2],[7,15,-.2],[-12,10,.9],[12,10,-.9]].forEach((p,i)=>{const w=wbRot(0,0,ry,p[0],p[1]);
  if(i===1){const tv=wbHouse(og,w.x,w.z,ry+p[2],{w:6,d:4.6,h:2.5,wall:mStone,upper:2.1,roof:mRoof,chimney:true,rh:1.9});
   WB_DOORS.push({id:'door_tavern',kind:'tavern',label:'🍺 '+t.name+' Inn',x:tv.x,z:tv.z,yaw:tv.yaw});wbSign(tv.hg,t.name.toUpperCase(),'INN',2.1,2.5,2.65);colliders.push({x:gx+w.x,z:gz+w.z,r:3.4,solid:true});}
  else{const d=wbHouse(og,w.x,w.z,ry+p[2],{w:4,d:3.3,h:2.3,roof:i%2?mRoof:mRoof2,chimney:i%2===0});
   WB_DOORS.push({id:'door_house',kind:'house',label:'🏠 House',x:d.x,z:d.z,yaw:d.yaw});colliders.push({x:gx+w.x,z:gz+w.z,r:2.4,solid:true});}});}
/* a village: houses around a well, an inn, lanterns and fields */
function wbVillage(t){const gx=t.x,gz=t.z,h=terrainH(gx,gz);const g=new THREE.Group();g.position.set(gx,h,gz);scene.add(g);
 const r0=t.ry;[[-8,2,.2],[5,-6,.9],[-3,-9,2.4],[10,3,4.2],[0,8,3.3]].forEach((hp,i)=>{const w=wbRot(0,0,r0,hp[0],hp[1]);
  const d=wbHouse(g,w.x,w.z,r0+hp[2],{w:4,d:3.3,h:2.3,roof:i%2?mRoof:mRoof2,chimney:i%2===1});
  WB_DOORS.push({id:'door_house',kind:'house',label:'🏠 House',x:d.x,z:d.z,yaw:d.yaw});colliders.push({x:gx+w.x,z:gz+w.z,r:2.4,solid:true});});
 {const w=wbRot(0,0,r0,-12,-6);const tv=wbHouse(g,w.x,w.z,r0+1,{w:6.4,d:4.6,h:2.5,wall:mStone,upper:2,roof:mRoof2,chimney:true,rh:1.9});
  WB_DOORS.push({id:'door_tavern',kind:'tavern',label:'🍺 '+t.name+' Inn',x:tv.x,z:tv.z,yaw:tv.yaw});wbSign(tv.hg,t.name.toUpperCase(),'INN',2.1,2.5,2.65);colliders.push({x:gx+w.x,z:gz+w.z,r:3.5,solid:true});}
 cyl(.8,.8,.7,10,mStone,2,.35,-1,g);cone(1.1,1.1,6,mRoof2,2,1.9,-1,null,g);cyl(.06,.06,1.2,5,mWood,1.4,1,-1,g);cyl(.06,.06,1.2,5,mWood,2.6,1,-1,g);colliders.push({x:gx+2,z:gz-1,r:1.1,solid:true});
 const lp=new THREE.MeshLambertMaterial({color:0xffd97a,emissive:0x664400});
 [[-5,5],[6,-2],[-4,-4]].forEach(p=>{cyl(.07,.07,2.4,5,mWood,p[0],1.2,p[1],g);const lm=mesh(sphGeo,lp,p[0],2.7,p[1]);lm.scale.setScalar(.25);lm.castShadow=false;g.add(lm)});
 const crop=new THREE.MeshLambertMaterial({color:0xc9b04a});for(let i=0;i<3;i++){const w=wbRot(0,0,r0,13+i*2.2,-8);box(1.8,.4,6,crop,w.x,.2,w.z,r0,g)}
 t.gate=wbRot(gx,gz,r0,0,13);}
function buildCastle(){wbCastle(WB_TOWNS[0])}
function wbTown(t){if(t.kind==='city')wbCastle(t);else wbVillage(t)}
function buildWorld(){
 FLATS.forEach(f=>{f.h=rawH(f.x,f.z);if(f.town)f.h=Math.max(f.h,WATER_Y+1.2)});
 // terrain
 const geo=new THREE.PlaneGeometry(WORLD,WORLD,96,96);geo.rotateX(-Math.PI/2);
 const pos=geo.attributes.position;const colors=new Float32Array(pos.count*3);
 const cGrass=new THREE.Color(0xf4f8ee),cGrass2=new THREE.Color(0xffffff),cSand=new THREE.Color(0xffe9a8),cRock=new THREE.Color(0xb8b0a4),tmp=new THREE.Color();
 for(let i=0;i<pos.count;i++){const x=pos.getX(i),z=pos.getZ(i),h=terrainH(x,z);pos.setY(i,h);
  if(h<WATER_Y+0.15){tmp.copy(cSand);}else{const t=clamp01((h-WATER_Y)/9);tmp.copy(cGrass).lerp(cRock,t*0.65);if(h<WATER_Y+2)tmp.lerp(cSand,0.4);}
  const v=0.88+hash2(Math.floor(x*2),Math.floor(z*2))*0.24;
  colors[i*3]=tmp.r*v;colors[i*3+1]=tmp.g*v;colors[i*3+2]=tmp.b*v;}
 geo.setAttribute('color',new THREE.BufferAttribute(colors,3));geo.computeVertexNormals();
 terrain=new THREE.Mesh(geo,new THREE.MeshLambertMaterial({vertexColors:true,map:TX.grass}));terrain.receiveShadow=true;scene.add(terrain);
 // grass on the ground: thin blade clumps scattered over the meadow (one instanced mesh, swaying is left to the wind of the trees)
 {const bg=new THREE.BufferGeometry(),V=[],C=[],cl=[[.2,.42,.12],[.26,.5,.15],[.17,.36,.1],[.32,.55,.17]];
  for(let k=0;k<7;k++){const a=k/7*Math.PI*2+Math.random()*.4,r=.12+Math.random()*.16,bx=Math.cos(a)*r,bz=Math.sin(a)*r,h=.35+Math.random()*.4,l=.13+Math.random()*.1,lx=Math.cos(a)*.12,lz=Math.sin(a)*.12,px=-Math.sin(a)*.045,pz=Math.cos(a)*.045,c=cl[k%4];
   V.push(bx-px,0,bz-pz, bx+px,0,bz+pz, bx+lx,h,bz+lz);C.push(c[0]*.6,c[1]*.6,c[2]*.6, c[0]*.6,c[1]*.6,c[2]*.6, c[0]*1.1,c[1]*1.1,c[2]);void l}
  bg.setAttribute('position',new THREE.Float32BufferAttribute(V,3));bg.setAttribute('color',new THREE.Float32BufferAttribute(C,3));bg.computeVertexNormals();
  const n=9000,im=new THREE.InstancedMesh(bg,new THREE.MeshLambertMaterial({vertexColors:true,side:THREE.DoubleSide}),n),m4=new THREE.Matrix4(),q=new THREE.Quaternion(),sc=new THREE.Vector3(),ps=new THREE.Vector3(),up=new THREE.Vector3(0,1,0),gr=mulberry(4242);
  let k=0;for(let t=0;t<n*3&&k<n;t++){const x=(gr()-.5)*(WORLD-20),z=(gr()-.5)*(WORLD-20),h=terrainH(x,z);if(h<WATER_Y+.35||h>WATER_Y+7)continue;
   // clumps: denser where a slow noise is high, none in the middle of the towns' squares
   if(hash2(Math.floor(x/9),Math.floor(z/9))<.35)continue;if(FLATS.some(f=>f.town&&Math.hypot(x-f.x,z-f.z)<f.r*.55))continue;
   q.setFromAxisAngle(up,gr()*6.28);const s0=.8+gr()*.9;sc.set(s0,s0*(.8+gr()*.6),s0);ps.set(x,h-.02,z);m4.compose(ps,q,sc);im.setMatrixAt(k++,m4)}
  im.count=k;im.instanceMatrix.needsUpdate=true;im.frustumCulled=false;im.receiveShadow=true;scene.add(im)}
 waterMesh=new THREE.Mesh(new THREE.PlaneGeometry(WORLD,WORLD),new THREE.MeshLambertMaterial({color:0x3d7fae,transparent:true,opacity:0.72}));
 waterMesh.rotation.x=-Math.PI/2;waterMesh.position.y=WATER_Y;scene.add(waterMesh);
 // trees
 const rng=mulberry(1337);
 const trunkGeo=new THREE.CylinderGeometry(0.13,0.22,1.7,7);trunkGeo.translate(0,0.85,0);wbScaleUV(trunkGeo,1,1.4);
 const canGeo=wbScaleUV(wbMerge([wbCone(1.1,1.5,8,1.55),wbCone(.88,1.35,8,2.25),wbCone(.62,1.2,8,2.9),wbCone(.35,.8,7,3.45)]),2,2);
 const oakGeo=wbScaleUV(wbMerge([wbIco(1,0,2.3,0),wbIco(.78,.65,2.05,.3),wbIco(.78,-.6,2.15,-.25),wbIco(.72,.1,2.95,-.2),wbIco(.65,-.25,2.05,.7),wbIco(.6,.45,2.7,.55)]),2.5,2.5);
 const trunkMat=new THREE.MeshLambertMaterial({color:0xffffff,map:TX.bark}),canMat=new THREE.MeshLambertMaterial({color:0xffffff,map:TX.leaves});
 const trunks=makeInstanced(trunkGeo,trunkMat,280,true),cans=makeInstanced(canGeo,canMat,280,true),oaks=makeInstanced(oakGeo,canMat,280,true);
 const cA=new THREE.Color(),cB=new THREE.Color();let ti=0,attempts=0;
 while(ti<280&&attempts<900){attempts++;
  const x=rnd(-160,160),z=rnd(-160,160);let ok=true;
  for(const f of FLATS)if(Math.hypot(x-f.x,z-f.z)<f.r+9){ok=false;break;}
  const h=terrainH(x,z);if(!ok||h<WATER_Y+0.6||h>WATER_Y+11)continue;
  const s=rnd(0.7,1.7),oak=Math.random()<.5;placeInst(trunks,ti,x,h,z,rnd(0,6.28),s,oak?s*1.5:s,s,oak?s*1.5:s);
  placeInst(oak?oaks:cans,ti,x,h,z,rnd(0,6.28),s);placeInst(oak?cans:oaks,ti,0,-60,0,0,.0001);
  const v=rnd(.82,1);cA.setRGB(v,v*.97,v*.94);cB.setRGB(rnd(.78,1),rnd(.86,1),rnd(.7,.92));
  trunks.setColorAt(ti,cA);cans.setColorAt(ti,cB);oaks.setColorAt(ti,cB);
  treeCols.push({x,z,r:0.34*s});ti++;}
 trunks.instanceMatrix.needsUpdate=true;cans.instanceMatrix.needsUpdate=true;oaks.instanceMatrix.needsUpdate=true;trunks.instanceColor.needsUpdate=true;cans.instanceColor.needsUpdate=true;oaks.instanceColor.needsUpdate=true;
 // grass
 const grassGeo=new THREE.ConeGeometry(0.07,0.55,4);grassGeo.translate(0,0.27,0);
 const grassMat=new THREE.MeshLambertMaterial({color:0x4f8a3a});
 const grass=makeInstanced(grassGeo,grassMat,900,false);const gC=new THREE.Color();
 for(let i=0;i<900;i++){const x=rnd(-160,160),z=rnd(-160,160),h=terrainH(x,z);
  if(h<WATER_Y+0.4)continue;placeInst(grass,i,x,h,z,rnd(0,6),rnd(0.6,1.5),rnd(0.7,1.8));gC.setHex(0x4f8a3a).offsetHSL(rnd(-0.06,0.04),0,rnd(-0.1,0.12));grass.setColorAt(i,gC);}
 grass.instanceMatrix.needsUpdate=true;grass.instanceColor.needsUpdate=true;
 // wheat field near village
 const wheat=makeInstanced(grassGeo,new THREE.MeshLambertMaterial({color:0xc9a94a}),170,false);
 for(let i=0;i<170;i++){const a=Math.random()*Math.PI*2,d=Math.sqrt(Math.random())*13;
  const x=50+Math.cos(a)*d,z=-40+Math.sin(a)*d;if(terrainH(x,z)<WATER_Y+0.4)continue;
  placeInst(wheat,i,x,terrainH(x,z),z,rnd(0,6),rnd(0.8,1.3),rnd(0.9,1.6));}
 wheat.instanceMatrix.needsUpdate=true;
 // flowers
 const flGeo=new THREE.IcosahedronGeometry(0.11,0);const flMat=new THREE.MeshLambertMaterial({color:0xffffff});
 const flowers=makeInstanced(flGeo,flMat,90,false);const flC=new THREE.Color();const flCols=[0xef6f9e,0xfff3a0,0xff8c42,0xd46ff0];
 for(let i=0;i<90;i++){const x=rnd(-150,150),z=rnd(-150,150),h=terrainH(x,z);if(h<WATER_Y+0.5)continue;
  placeInst(flowers,i,x,h+0.18,z,0,1);flC.setHex(flCols[i%4]);flowers.setColorAt(i,flC);}
 flowers.instanceMatrix.needsUpdate=true;flowers.instanceColor.needsUpdate=true;
 // rocks
 const rockGeo=new THREE.DodecahedronGeometry(0.5,0);const rockMat=new THREE.MeshLambertMaterial({color:0x8a8478});
 const rocks=makeInstanced(rockGeo,rockMat,70,true);const rC=new THREE.Color();
 for(let i=0;i<70;i++){const x=rnd(-160,160),z=rnd(-160,160),h=terrainH(x,z);if(h<WATER_Y+0.4)continue;
  placeInst(rocks,i,x,h,z,rnd(0,6),rnd(0.5,2.2),rnd(0.4,1.4));rC.setHex(0x8a8478).offsetHSL(0,0,rnd(-0.1,0.1));rocks.setColorAt(i,rC);}
 rocks.instanceMatrix.needsUpdate=true;rocks.instanceColor.needsUpdate=true;
 // clouds
 const clGeo=new THREE.SphereGeometry(3,6,4);cloudMat=new THREE.MeshPhongMaterial({color:0xffffff,flatShading:true});
 for(let i=0;i<9;i++){const c=new THREE.Mesh(clGeo,cloudMat);c.position.set(rnd(-160,160),rnd(55,85),rnd(-160,160));c.scale.set(rnd(2,4),rnd(0.35,0.7),rnd(1.2,2.4));c.castShadow=false;scene.add(c);clouds.push({m:c,v:rnd(1,3)});}
 // buildings
 buildCastle();buildVillage();WB_TOWNS.forEach(t=>{if(!t.main)wbTown(t)});buildMarket();buildBarracks();buildHideout();buildArena();buildRuins();buildWatchtower();
}
function buildVillage(){
 const gx=VILLAGE.x,gz=VILLAGE.z,h=terrainH(gx,gz);const g=new THREE.Group();g.position.set(gx,h,gz);scene.add(g);
 const houses=[[-8,2,0.2],[5,-6,0.9],[-3,-9,2.4],[10,3,4.2],[-11,7,1.7],[0,8,3.3]];
 houses.forEach(hp=>{const x=hp[0],z=hp[1],ry=hp[2];
  const dr=wbHouse(g,x,z,ry,{w:4.2,d:3.4,h:2.4,roof:(x+z)%2?mRoof:mRoof2,chimney:x>0});
  WB_DOORS.push({id:'door_house',kind:'house',label:'🏠 House',x:dr.x,z:dr.z,yaw:dr.yaw});
  colliders.push({x:gx+x,z:gz+z,r:2.5,solid:true});});
 {const tv=wbHouse(g,-13,-8,1.0,{w:7,d:5,h:2.6,wall:mStone,upper:2.2,roof:mRoof,chimney:true,rh:2});
  colliders.push({x:gx-13,z:gz-8,r:3.9,solid:true});WB_DOORS.push({id:'door_tavern',kind:'tavern',label:'🍺 The Rusty Tankard',x:tv.x,z:tv.z,yaw:tv.yaw});
  const c=document.createElement('canvas');c.width=256;c.height=96;const x=c.getContext('2d');x.fillStyle='#3a2414';x.fillRect(0,0,256,96);x.strokeStyle='#c8a060';x.lineWidth=6;x.strokeRect(4,4,248,88);
  x.fillStyle='#f0d890';x.font='bold 30px Georgia,serif';x.textAlign='center';x.fillText('THE RUSTY',128,42);x.fillText('TANKARD',128,80);const t=new THREE.CanvasTexture(c);if('encoding' in t)t.encoding=THREE.sRGBEncoding;
  const sg=new THREE.Mesh(new THREE.PlaneGeometry(1.8,.68),new THREE.MeshLambertMaterial({map:t,side:THREE.DoubleSide}));sg.position.set(2.3,2.55,2.95);tv.hg.add(sg);
  box(.08,.08,.6,mWood,2.3,2.95,2.75,0,tv.hg);}
 box(1.4,1,1.4,mStone,2,-7,0.5,0,g);cyl(0.7,0.7,0.4,8,mStone,2,-6.2,0.5,g);cone(1.1,1.1,6,mRoof2,2,-5.4,0.5,null,g);
 colliders.push({x:gx+2,z:gz-7,r:1.1,solid:true});
 const lp=new THREE.MeshLambertMaterial({color:0xffd97a,emissive:0x664400});
 [[-6,5],[6,-3],[-5,-4],[9,8]].forEach(p=>{cyl(0.07,0.07,2.4,5,mWood,p[0],1.2,p[1],g);const lm=mesh(sphGeo,lp,p[0],2.7,p[1]);lm.scale.setScalar(0.25);lm.castShadow=false;g.add(lm);});
}
function buildMarket(){
 const h=terrainH(52,-26);const g=new THREE.Group();g.position.set(52,h,-26);scene.add(g);
 [[0,0,0xc23],[3.4,1.5,0x2c7fc2],[-3.4,-1.5,0x2c9c4a]].forEach(s=>{
  box(2.4,0.9,1.2,mWood,s[0],0.45,s[1],0,g);cyl(0.04,0.04,2,5,mWood,s[0]-1,1.4,s[1]-0.5,g);cyl(0.04,0.04,2,5,mWood,s[0]+1,1.4,s[1]+0.5,g);
  box(2.8,0.14,1.8,new THREE.MeshLambertMaterial({color:s[2]}),s[0],2.1,s[1],0,g);
  box(0.35,0.3,0.3,new THREE.MeshLambertMaterial({color:0xe33}),s[0]-0.6,1.05,s[1],0,g);box(0.35,0.3,0.3,new THREE.MeshLambertMaterial({color:0xfd3}),s[0],1.05,s[1]-0.3,0,g);
  colliders.push({x:52+s[0],z:-26+s[1],r:1.6,solid:true});});
}
function buildBarracks(){
 const h=terrainH(BARRACKS.x,BARRACKS.z);const g=new THREE.Group();g.position.set(BARRACKS.x,h,BARRACKS.z);scene.add(g);
 [[-5,0,0],[3,3,1.2],[-2,5,2.4]].forEach(t=>{const cm=new THREE.Mesh(new THREE.ConeGeometry(2.2,2.6,4),new THREE.MeshLambertMaterial({color:0xc9b58a}));cm.position.set(t[0],1.3,t[1]);cm.rotation.y=t[2];cm.castShadow=true;g.add(cm);colliders.push({x:BARRACKS.x+t[0],z:BARRACKS.z+t[1],r:1.9,solid:true});});
 // campfire
 box(0.7,0.14,0.14,mWood,0,0.14,0,0.5,g);box(0.7,0.14,0.14,mWood,0,0.14,0,-0.5,g);
 const fl=cone(0.4,0.9,6,new THREE.MeshLambertMaterial({color:0xff8822,emissive:0xff5500}),0,0.55,0,null,g);fl.castShadow=false;fires.push({m:fl,base:1});
 // dummies + flag
 [[-8,-2],[8,2]].forEach(p=>{cyl(0.16,0.16,1.6,6,mWood,p[0],0.8,p[1],g);const hm=mesh(sphGeo,mWall,p[0],1.9,p[1]);hm.scale.setScalar(0.3);g.add(hm);});
 cyl(0.09,0.09,6,6,mWood,9,-1,0,g);const b=new THREE.Mesh(new THREE.PlaneGeometry(1.6,1),new THREE.MeshLambertMaterial({color:0x2f6bbf,side:THREE.DoubleSide}));b.position.set(9.8,-1+4.6,0);b.rotation.y=1.2;b.castShadow=false;g.add(b);
}
function buildHideout(){
 const h=terrainH(HIDEOUT.x,HIDEOUT.z);const g=new THREE.Group();g.position.set(HIDEOUT.x,h,HIDEOUT.z);scene.add(g);
 [[-5,0,0],[3,4,1.5],[-2,-5,2.6]].forEach(t=>{const cm=new THREE.Mesh(new THREE.ConeGeometry(2.1,2.5,4),new THREE.MeshLambertMaterial({color:0x4a4038}));cm.position.set(t[0],1.25,t[1]);cm.rotation.y=t[2];cm.castShadow=true;g.add(cm);colliders.push({x:HIDEOUT.x+t[0],z:HIDEOUT.z+t[1],r:1.8,solid:true});});
 box(0.7,0.14,0.14,mWood,0,0.14,0,0.5,g);box(0.7,0.14,0.14,mWood,0,0.14,0,-0.5,g);
 const fl=cone(0.45,1,6,new THREE.MeshLambertMaterial({color:0xff8822,emissive:0xff5500}),0,0.55,0,null,g);fl.castShadow=false;fires.push({m:fl,base:1});
 for(let i=0;i<7;i++){const a=i/7*Math.PI*2;const sp=cone(0.22,1.2,5,mWood,Math.cos(a)*8,0.6,Math.sin(a)*8,null,g);sp.castShadow=false;}
 // cage
 const cx=CAGE.x-HIDEOUT.x,cz=CAGE.z-HIDEOUT.z;
 [[-0.9,-0.9],[0.9,-0.9],[-0.9,0.9],[0.9,0.9]].forEach(p=>cyl(0.06,0.06,2.4,5,mWood,cx+p[0],1.2,cz+p[1],g));
 box(2,0.15,2,mWood,cx,2.45,cz,0,g);box(0.15,2.4,0.15,mWood,cx-0.9,1.2,cz,0,g);box(0.15,2.4,0.15,mWood,cx+0.9,1.2,cz,0,g);
 colliders.push({x:CAGE.x,z:CAGE.z,r:1.25,solid:true});
}
function buildArena(){
 const h=terrainH(ARENA.x,ARENA.z);const g=new THREE.Group();g.position.set(ARENA.x,h,ARENA.z);scene.add(g);
 for(let i=0;i<24;i++){const a=i/24*Math.PI*2;if(Math.abs(angDiff(a,0.785))<0.42)continue;
  const p=cyl(0.85,0.85,3.4,8,mStoneD,Math.cos(a)*14,1.7,Math.sin(a)*14,g);}
 cyl(1.1,1.1,4,8,mStone,Math.cos(0.785)*14,2,Math.sin(0.785)*14,g);
 cyl(1.1,1.1,4,8,mStone,Math.cos(0.785+0.84)*14,2,Math.sin(0.785+0.84)*14,g);
 // podium
 cyl(3.2,3.2,0.7,8,mStone,Math.cos(0.785)*19,0.35,Math.sin(0.785)*19,g);
 colliders.push({x:ARENA.x,z:ARENA.z,r:14,thick:1.8,gap:0.785,gapHalf:0.35,solid:false});
}
function buildRuins(){
 const h=terrainH(95,-75);const g=new THREE.Group();g.position.set(95,h,-75);scene.add(g);
 const rng=mulberry(777);
 for(let i=0;i<5;i++){const x=rnd(-7,7),z=rnd(-6,6),hh=rnd(1.5,4);
  const p=cyl(0.6,0.7,hh,8,new THREE.MeshLambertMaterial({color:0x9a9a8e}),x,hh/2,z,g);colliders.push({x:95+x,z:-75+z,r:0.9,solid:true});}
 const rx=rnd(-5,5),rz=rnd(-5,5);
 cyl(0.6,0.7,3.4,8,mStoneD,rx,1.7,rz,g);cyl(0.6,0.7,3.4,8,mStoneD,rx+2.2,1.7,rz,g);box(3,0.5,0.8,mStoneD,rx+1.1,3.5,rz,0,g);
}
function buildWatchtower(){
 const h=terrainH(-90,60);const g=new THREE.Group();g.position.set(-90,h,60);scene.add(g);
 cyl(1.8,2.2,8,8,mStone,0,4,0,g);box(3.4,0.4,3.4,mWood,0,8.2,0,0,g);
 cone(2.4,2,6,mRoof,0,9.4,0,null,g);colliders.push({x:-90,z:60,r:3,solid:true});
}
/* ================= characters ================= */
function humanoid(opts){
 const skinC=opts.skin||0xe8b98a,clothC=opts.cloth||0x3b6ea5,legC=opts.legs||0x3a3f4a;
 const skin=new THREE.MeshLambertMaterial({color:skinC});
 const cloth=new THREE.MeshLambertMaterial({color:clothC});
 const clothD=new THREE.MeshLambertMaterial({color:new THREE.Color(clothC).multiplyScalar(.62)});
 const legs=new THREE.MeshLambertMaterial({color:legC});
 const leather=new THREE.MeshLambertMaterial({color:0x4a3220});
 const metalM=new THREE.MeshLambertMaterial({color:0xb8bec6,emissive:0x15171a});
 const hairC=[0x2a1c12,0x5a3a1e,0x8a6a3a,0x1a1a1a,0x6a3a1a][(Math.abs(clothC*7+skinC)>>3)%5];
 const hair=new THREE.MeshLambertMaterial({color:hairC});
 const eyeM=new THREE.MeshBasicMaterial({color:0x1a1410});
 const g=new THREE.Group();
 const mk=(geo,m,x,y,z,p)=>{const o=new THREE.Mesh(geo,m);o.position.set(x,y,z);(p||g).add(o);return o;};
 // legs: thigh + boot, pivot at hip
 const legGeo=new THREE.CylinderGeometry(0.1,0.12,0.56,7);legGeo.translate(0,-0.28,0);
 const bootGeo=new THREE.CylinderGeometry(0.11,0.12,0.28,7);bootGeo.translate(0,-0.64,0);
 const toeGeo=new THREE.BoxGeometry(0.2,0.1,0.3);toeGeo.translate(0,-0.73,-0.06);
 const lp=new THREE.Group();lp.position.set(-0.15,0.78,0);
 const lp2=new THREE.Group();lp2.position.set(0.15,0.78,0);
 [lp,lp2].forEach(L=>{L.add(new THREE.Mesh(legGeo,legs),new THREE.Mesh(bootGeo,leather),new THREE.Mesh(toeGeo,leather));});
 g.add(lp,lp2);
 // tunic skirt + torso (tapered), belt, collar
 mk(new THREE.CylinderGeometry(0.3,0.38,0.34,8),cloth,0,0.82,0);
 const body=mk(new THREE.CylinderGeometry(0.33,0.27,0.62,8),cloth,0,1.28,0);body.scale.z=0.72;
 mk(new THREE.CylinderGeometry(0.29,0.29,0.08,8),leather,0,1.0,0).scale.z=0.78;
 mk(new THREE.BoxGeometry(0.08,0.07,0.03),metalM,0,1.0,-0.23);
 mk(new THREE.BoxGeometry(0.05,0.62,0.02),clothD,0,1.28,-0.245);
 if(opts.helmet){const mail=mk(new THREE.CylinderGeometry(0.35,0.31,0.4,8),metalM,0,1.36,0);mail.scale.z=0.76;
  mk(new THREE.CylinderGeometry(0.34,0.34,0.3,8,1,true),clothD,0,1.3,0).scale.z=0.8;}
 // shoulders
 [-1,1].forEach(s=>{const sh=mk(new THREE.SphereGeometry(0.15,8,6),opts.helmet?metalM:clothD,s*0.35,1.55,0);sh.scale.set(1.1,0.8,1);});
 // neck + head
 mk(new THREE.CylinderGeometry(0.08,0.09,0.12,6),skin,0,1.66,0);
 const head=new THREE.Group();head.position.y=1.86;g.add(head);
 const skull=new THREE.Mesh(new THREE.SphereGeometry(0.2,12,10),skin);skull.scale.set(0.95,1.08,1);head.add(skull);
 mk(new THREE.BoxGeometry(0.05,0.07,0.06),skin,0,-0.02,-0.2,head);
 [-1,1].forEach(s=>{mk(new THREE.SphereGeometry(0.024,6,4),eyeM,s*0.072,0.03,-0.18,head);mk(new THREE.SphereGeometry(0.045,6,4),skin,s*0.19,0,0,head);});
 const top=new THREE.Mesh(new THREE.SphereGeometry(0.21,12,8,0,Math.PI*2,0,Math.PI*0.55),hair);top.position.y=0.02;top.rotation.x=0.25;head.add(top);
 if(((clothC>>2)+skinC)%3===0)mk(new THREE.ConeGeometry(0.13,0.2,8),hair,0,-0.17,-0.1,head).rotation.x=Math.PI*0.9;
 if(opts.helmet){const hm=new THREE.Mesh(new THREE.SphereGeometry(0.235,12,8,0,Math.PI*2,0,Math.PI*0.52),metalM);hm.position.y=0.03;head.add(hm);
  mk(new THREE.BoxGeometry(0.04,0.2,0.04),metalM,0,-0.02,-0.225,head);
  mk(new THREE.CylinderGeometry(0.24,0.24,0.04,12),leather,0,0.04,0,head);
  mk(new THREE.ConeGeometry(0.035,0.12,5),metalM,0,0.27,0,head);}
 // arms: upper (cloth) + forearm (skin/glove) + hand, pivot at shoulder
 const upGeo=new THREE.CylinderGeometry(0.085,0.08,0.38,7);upGeo.translate(0,-0.19,0);
 const foGeo=new THREE.CylinderGeometry(0.075,0.065,0.34,7);foGeo.translate(0,-0.53,0);
 const cufGeo=new THREE.CylinderGeometry(0.085,0.085,0.1,7);cufGeo.translate(0,-0.44,0);
 const hGeo=new THREE.SphereGeometry(0.075,7,5);hGeo.translate(0,-0.73,0);
 const ap=new THREE.Group();ap.position.set(-0.42,1.52,0);
 const ap2=new THREE.Group();ap2.position.set(0.42,1.52,0);
 [ap,ap2].forEach(A=>{A.add(new THREE.Mesh(upGeo,cloth),new THREE.Mesh(foGeo,opts.helmet?metalM:skin),new THREE.Mesh(cufGeo,leather),new THREE.Mesh(hGeo,leather));});
 g.add(ap,ap2);
 const parts={armL:ap,armR:ap2,legL:lp,legR:lp2,body,head,bow:null};
 if(opts.weapon==='sword'){
  const metal=new THREE.MeshLambertMaterial({color:0xdfe4ea,emissive:0x1a1c20});
  const bg=new THREE.BoxGeometry(0.07,0.82,0.025);
  const blade=new THREE.Mesh(bg,metal);blade.position.set(0.0,-1.24,-0.02);
  const tip=new THREE.Mesh(new THREE.ConeGeometry(0.05,0.14,4),metal);tip.position.set(0,-1.72,-0.02);tip.rotation.z=Math.PI;
  const guard=new THREE.Mesh(new THREE.BoxGeometry(0.3,0.05,0.07),mDark);guard.position.set(0,-0.82,-0.02);
  const hilt=new THREE.Mesh(new THREE.CylinderGeometry(0.03,0.03,0.18,6),leather);hilt.position.set(0,-0.73,-0.02);
  const pom=new THREE.Mesh(new THREE.SphereGeometry(0.045,6,5),mDark);pom.position.set(0,-0.62,-0.02);
  ap2.add(blade,tip,guard,hilt,pom);
  if(opts.shield!==false){const sh=new THREE.Mesh(new THREE.CylinderGeometry(0.36,0.36,0.06,12),cloth);sh.rotation.z=Math.PI/2;sh.position.set(-0.1,-0.5,0);
   const rim=new THREE.Mesh(new THREE.TorusGeometry(0.36,0.025,5,16),leather);rim.rotation.y=Math.PI/2;rim.position.copy(sh.position);rim.position.x-=0.01;
   const boss=new THREE.Mesh(new THREE.SphereGeometry(0.08,8,6),metalM);boss.position.set(-0.15,-0.5,0);const sg=new THREE.Group();sg.add(sh,rim,boss);ap.add(sg);parts.shield=sg;}
 }else if(opts.weapon==='club'){
  const club=new THREE.Mesh(new THREE.CylinderGeometry(0.06,0.11,0.75,6),mWood);club.position.set(0,-1.05,-0.02);ap2.add(club);
 }else if(opts.weapon==='bow'){
  const bow=new THREE.Mesh(new THREE.TorusGeometry(0.42,0.025,6,14,Math.PI),new THREE.MeshLambertMaterial({color:0x8a5a2b}));
  bow.rotation.y=Math.PI;bow.position.set(0.0,-0.73,0.04);ap.add(bow);parts.bow=bow;
  const q=new THREE.Mesh(new THREE.CylinderGeometry(0.07,0.06,0.5,6),leather);q.position.set(0.15,1.35,0.24);q.rotation.z=0.35;g.add(q);
 }
 if(opts.bowExtra){const bow=new THREE.Mesh(new THREE.TorusGeometry(0.3,0.02,6,12,Math.PI),new THREE.MeshLambertMaterial({color:0x8a5a2b}));bow.rotation.y=Math.PI;bow.position.set(0,-0.73,0.04);ap.add(bow);parts.bow=bow;}
 g.traverse(o=>{o.castShadow=true;o.receiveShadow=true;});
 const scale=opts.scale||1;g.scale.setScalar(scale);
 return {g,parts,clothMat:cloth};
}
function makeWolf(scale){
 const mat=new THREE.MeshLambertMaterial({color:0x7d828b}),matD=new THREE.MeshLambertMaterial({color:0x5c6068});
 const g=new THREE.Group();
 const body=new THREE.Mesh(new THREE.BoxGeometry(1,0.6,0.55),mat);body.position.y=0.62;g.add(body);
 const head=new THREE.Mesh(new THREE.BoxGeometry(0.42,0.38,0.42),mat);head.position.set(0,0.8,-0.55);g.add(head);
 const snout=new THREE.Mesh(new THREE.BoxGeometry(0.18,0.16,0.28),matD);snout.position.set(0,0.72,-0.78);g.add(snout);
 const earL=new THREE.Mesh(new THREE.ConeGeometry(0.07,0.16,4),matD);earL.position.set(-0.14,1.06,-0.5);g.add(earL);
 const earR=earL.clone();earR.position.x=0.14;g.add(earR);
 const tail=new THREE.Mesh(new THREE.BoxGeometry(0.12,0.12,0.5),mat);tail.position.set(0,0.9,0.5);tail.rotation.x=-0.5;g.add(tail);
 const legGeo=new THREE.CylinderGeometry(0.06,0.07,0.45,5);legGeo.translate(0,-0.22,0);
 const legs=[];[[-0.3,0.35],[0.3,0.35],[-0.3,-0.35],[0.3,-0.35]].forEach(p=>{
  const lg=new THREE.Group();lg.position.set(p[0],0.45,p[1]);lg.add(new THREE.Mesh(legGeo,mat));g.add(lg);legs.push(lg);});
 g.traverse(o=>{o.castShadow=true;o.receiveShadow=true;});
 g.scale.setScalar(scale||1);
 return {g,parts:{legs},clothMat:mat};
}
function animateHumanoid(parts,walk,t,att,draw){
 const s=Math.sin(t*9)*walk;
 parts.legL.rotation.x=s*0.55;parts.legR.rotation.x=-s*0.55;
 if(draw>0){parts.armL.rotation.x=-1.3-0.25*Math.sin(t*30);parts.armR.rotation.x=-1.1;}
 else if(att>0){parts.armR.rotation.x=2.3-att*6;parts.armL.rotation.x=0.25;}
 else{parts.armL.rotation.x=-s*0.45+0.2;parts.armR.rotation.x=s*0.45+0.35;}
}
const iconCache={};
function iconTex(ch){if(iconCache[ch])return iconCache[ch];
 const c=document.createElement('canvas');c.width=c.height=64;const g=c.getContext('2d');
 g.font='bold 46px sans-serif';g.textAlign='center';g.textBaseline='middle';
 g.strokeStyle='rgba(0,0,0,.8)';g.lineWidth=8;g.strokeText(ch,32,34);
 g.fillStyle=ch==='!'?'#ffd23e':'#9fe8ff';g.fillText(ch,32,34);
 const t=new THREE.CanvasTexture(c);iconCache[ch]=t;return t;}
function makeLabel(text){
 const c=document.createElement('canvas');c.width=256;c.height=64;const g=c.getContext('2d');
 g.font='bold 30px sans-serif';g.textAlign='center';g.textBaseline='middle';
 g.strokeStyle='rgba(0,0,0,.85)';g.lineWidth=7;g.strokeText(text,128,34);
 g.fillStyle='#fff';g.fillText(text,128,34);
 const t=new THREE.CanvasTexture(c);const sp=new THREE.Sprite(new THREE.SpriteMaterial({map:t,transparent:true,depthTest:false}));
 sp.scale.set(2.2,0.55,1);sp.renderOrder=6;return sp;}
const textCache={};
function textTex(str,color){
 const k=str+color;if(textCache[k])return textCache[k];
 const c=document.createElement('canvas');c.width=128;c.height=64;const g=c.getContext('2d');
 g.font='bold 38px sans-serif';g.textAlign='center';g.textBaseline='middle';
 g.strokeStyle='rgba(0,0,0,.85)';g.lineWidth=7;g.strokeText(str,64,34);
 g.fillStyle=color||'#ffd23e';g.fillText(str,64,34);
 const t=new THREE.CanvasTexture(c);textCache[k]=t;return t;}
/* ================= game state ================= */
let playerBackground='wanderer';
let gold=80,xp=0,level=1,hp=100,maxhp=100,stamina=100,xpNeed=100;
let items={arrow:15,potion:2,bread:2,herb:0,pelt:0,knife:0,bone:0};
let equip={sword:1,bow:1,armor:1};
let reps={king:0,vill:10,merc:0,bandit:-10};
let camYaw=0,camPitch=0.78,camDist=10,camYawT=0,camPitchT=0.78,camDistT=10;
let dayT=0.2*DAYLEN,gameTime=0,eventT=45,saveT=0;
let gamePaused=true,started=false;
let hideoutCleared=false,tourneyWins=0,tourney=null,prisoner=null,prisonerFreed=false;
let quests=[],giverQuests={},qid=1;
let player=null,units=[],enemies=[],npcs=[],shots=[];
const UNITS_DEF={
 militia:{hp:44,dmg:12,spd:6.4,range:1.6,cost:30,name:'Militia',atkCd:1.0,cloth:0x3a8a4a},
 archer:{hp:30,dmg:10,spd:6.2,range:14,cost:50,name:'Archer',atkCd:1.6,ranged:true,cloth:0x2f7f6f},
 knight:{hp:80,dmg:20,spd:6.6,range:1.8,cost:110,name:'Knight',atkCd:1.1,cloth:0x5a6fc9}};
const ENEMIES_DEF={
 wolf:{hp:22,dmg:7,spd:5.6,range:1.4,agr:12,xp:10,loot:['pelt',0.7],scale:0.8},
 alphaWolf:{hp:36,dmg:11,spd:6.2,range:1.5,agr:14,xp:18,loot:['pelt',1],scale:0.95},
 bandit:{hp:34,dmg:9,spd:4.6,range:1.5,agr:14,xp:16,loot:['knife',0.5],cloth:0x5b4636,weapon:'club'},
 banditArcher:{hp:26,dmg:8,spd:4.2,range:0,agr:16,xp:18,loot:['knife',0.5],cloth:0x3f4a3a,weapon:'bow',ranged:true},
 raider:{hp:50,dmg:13,spd:5.0,range:1.6,agr:16,xp:26,loot:['knife',0.6],cloth:0x7a2e2e,weapon:'sword'},
 skeleton:{hp:30,dmg:8,spd:4.4,range:1.5,agr:13,xp:14,loot:['bone',0.7],cloth:0xdadada,weapon:'sword',skin:0xf0f0f0},
 skeletonArcher:{hp:24,dmg:7,spd:4.0,range:0,agr:15,xp:16,loot:['bone',0.7],cloth:0xc9c9c9,weapon:'bow',ranged:true,skin:0xf0f0f0},
 fighter:{hp:34,dmg:7,spd:4.8,range:1.5,agr:20,xp:8,cloth:0x3a5f8a,weapon:'sword',noLoot:true}};
const SPAWNERS=[
 {id:'hideout',x:70,z:45,r:18,max:3,types:['bandit','bandit','raider','banditArcher'],t:4,off:()=>hideoutCleared},
 {id:'wolves',x:95,z:-75,r:16,max:3,types:['wolf','wolf','alphaWolf'],t:4},
 {id:'crypt',x:-10,z:75,r:14,max:3,types:['skeleton','skeleton','skeletonArcher'],t:4},
 {id:'wild',x:-100,z:-10,r:30,max:3,types:['wolf','raider','bandit'],t:8}];
const swordDmg=()=>12+(equip.sword-1)*6+(level-1);
const bowDmg=()=>11+(equip.bow-1)*7+Math.floor((level-1)/2);
const armorPct=()=>(equip.armor-1)*0.14;
function addXp(n){xp+=n;while(xp>=xpNeed){xp-=xpNeed;level++;xpNeed=level*100;maxhp+=10;hp=maxhp;notify('⭐ LEVEL UP! Now level '+level);sfx.level();}updateHUD();}
/* ================= fx pools ================= */
let particles=[],texts=[];
function initFx(){
 const pGeo=new THREE.SphereGeometry(0.09,4,3);
 for(let i=0;i<42;i++){const m=new THREE.Mesh(pGeo,new THREE.MeshBasicMaterial({color:0xffffff,transparent:true}));m.visible=false;scene.add(m);particles.push({m,life:0,vy:0});}
 for(let i=0;i<18;i++){const sp=new THREE.Sprite(new THREE.SpriteMaterial({map:textTex('1','#fff'),transparent:true,depthTest:false}));sp.visible=false;sp.renderOrder=7;scene.add(sp);texts.push({sp,life:0,vy:0});}
 slash=new THREE.Mesh(new THREE.RingGeometry(1,2.2,20,1,0,2.6),new THREE.MeshBasicMaterial({color:0xffffff,transparent:true,opacity:0,side:THREE.DoubleSide,blending:THREE.AdditiveBlending,depthWrite:false}));
 slash.visible=false;slash.renderOrder=8;scene.add(slash);
}
function burst(x,y,z,color,n,spd){
 n=n||8;spd=spd||4;
 for(const p of particles){if(p.life>0)continue;p.m.position.set(x,y,z);p.m.material.color.setHex(color);
  const a=Math.random()*Math.PI*2,el=Math.random()*1.2;const s=Math.random()*spd;
  p.m.userData.vx=Math.cos(a)*s;p.m.userData.vy=Math.sin(el)*s*0.8+1.5;p.m.userData.vz=Math.sin(a)*s;
  p.life=0.5+Math.random()*0.35;p.m.visible=true;p.m.scale.setScalar(1);}}
function updateParticles(dt){
 for(const p of particles){if(p.life<=0)continue;p.life-=dt;p.m.userData.vy-=9*dt;
  p.m.position.x+=p.m.userData.vx*dt;p.m.position.y+=p.m.userData.vy*dt;p.m.position.z+=p.m.userData.vz*dt;
  p.m.material.opacity=p.life;p.m.scale.setScalar(0.4+p.life);
  if(p.life<=0||p.m.position.y<terrainH(p.m.position.x,p.m.position.z)-0.5)p.m.visible=false;}}
function dmgText(x,y,str,color){
 const t=texts.find(t=>t.life<=0);if(!t)return;
 t.sp.material.map=textTex(str,color);t.sp.material.needsUpdate=true;t.sp.position.set(x,y,0);
 t.sp.visible=true;t.life=1;t.vy=1.3;}
function updateTexts(dt){
 for(const t of texts){if(t.life<=0)continue;t.life-=dt;t.vy-=0.8*dt;
  t.sp.position.y+=t.vy*dt;t.sp.material.opacity=Math.min(1,t.life);
  if(t.life<=0)t.sp.visible=false;}}
let dmgFlashEl;
function dmgFlash(){dmgFlashEl.style.transition='none';dmgFlashEl.style.opacity=0.5;
 requestAnimationFrame(()=>{dmgFlashEl.style.transition='opacity .5s';dmgFlashEl.style.opacity=0;});}
/* ================= pickups ================= */
let herbMesh,coinMesh,herbs=[],coins=[];
function createPickups(){
 herbMesh=makeInstanced(new THREE.IcosahedronGeometry(0.17,0),new THREE.MeshLambertMaterial({color:0x35c04a,emissive:0x0a3a10}),36,false);
 coinMesh=makeInstanced(new THREE.CylinderGeometry(0.16,0.16,0.06,8),new THREE.MeshLambertMaterial({color:0xffd23e,emissive:0x553300}),14,false);
 for(let i=0;i<36;i++){const cx=pick([VILLAGE.x,CASTLE.x,95,-10]),cz=pick([VILLAGE.z,CASTLE.z,-75,75]);
  const x=cx+rnd(-22,22),z=cz+rnd(-22,22),h=terrainH(x,z);if(h<WATER_Y+0.3)continue;
  herbs.push({x,z,taken:false,i});placeInst(herbMesh,i,x,h+0.25,z,rnd(0,6),1);}
 herbMesh.instanceMatrix.needsUpdate=true;
 for(let i=0;i<14;i++){const x=rnd(-140,140),z=rnd(-140,140),h=terrainH(x,z);if(h<WATER_Y+0.3)continue;
  coins.push({x,z,taken:false,i});placeInst(coinMesh,i,x,h+0.25,z,rnd(0,6),1);}
 coinMesh.instanceMatrix.needsUpdate=true;}
function hideInst(mesh,i){dummy.position.set(0,-50,0);dummy.rotation.set(0,0,0);dummy.scale.setScalar(0.0001);dummy.updateMatrix();mesh.setMatrixAt(i,dummy.matrix);mesh.instanceMatrix.needsUpdate=true;}
function pickupNear(){
 for(const h of herbs){if(h.taken)continue;if(Math.hypot(player.pos.x-h.x,player.pos.z-h.z)<1.4){
  h.taken=true;items.herb++;questPickup('herb');sfx.pickup();notify('🌿 Herb +1');hideInst(herbMesh,h.i);break;}}
 for(const c of coins){if(c.taken)continue;if(Math.hypot(player.pos.x-c.x,player.pos.z-c.z)<1.4){
  c.taken=true;gold+=5;sfx.coin();notify('🪙 +5 gold');hideInst(coinMesh,c.i);break;}}
}
/* ================= entities ================= */
function createPlayer(){
 const h=humanoid({cloth:0x2f6bbf,weapon:'sword',bowExtra:equip.bow>0,scale:1.04});
 player={g:h.g,parts:h.parts,pos:new THREE.Vector3(VILLAGE.x,0,VILLAGE.z),faceYaw:Math.PI,
  walkT:0,dead:false,swingT:0,hitDone:true,atkCd:0,rollT:0,rollCd:0,iframe:0,bowT:0,shootCd:0,potCd:0,radius:0.55};
 player.pos.y=terrainH(player.pos.x,player.pos.z);
 player.g.position.copy(player.pos);scene.add(player.g);
 playerLight.position.set(0,2.5,0);player.g.add(playerLight);
 bowMesh=player.parts.bow;if(bowMesh)bowMesh.visible=false;}
function spawnEnemy(type,x,z,zone){
 const cfg=ENEMIES_DEF[type];
 const e={type,zone,hp:cfg.hp,maxhp:cfg.hp,spd:cfg.spd,dmg:cfg.dmg,range:cfg.range,agr:cfg.agr,ranged:cfg.ranged,
  xp:cfg.xp,loot:cfg.loot,attackT:1,winding:false,windT:0,aggro:false,hurtUntil:0,flashT:0,faceYaw:Math.random()*6.28,
  wanderT:2+Math.random()*3,dead:false,fighter:false,pos:new THREE.Vector3(x,0,z)};
 e.hx=x;e.hz=z;
 if(type==='wolf'||type==='alphaWolf'){const w=makeWolf(cfg.scale);e.g=w.g;e.parts=w.parts;e.clothMat=w.clothMat;}
 else{const hh=humanoid({cloth:cfg.cloth,weapon:cfg.weapon,skin:cfg.skin,scale:cfg.scale||1});e.g=hh.g;e.parts=hh.parts;e.clothMat=hh.clothMat;}
 e.pos.y=terrainH(x,z);e.g.position.copy(e.pos);scene.add(e.g);
 enemies.push(e);return e;}
function makeUnit(type){
 const cfg=UNITS_DEF[type];
 const hh=humanoid({cloth:cfg.cloth,weapon:cfg.ranged?'bow':'sword',helmet:true,scale:type==='knight'?1.15:type==='archer'?0.96:1});
 const u={utype:type,hp:cfg.hp,maxhp:cfg.hp,dmg:cfg.dmg,spd:cfg.spd,range:cfg.range,ranged:cfg.ranged,atkCd:cfg.atkCd,
  atkT:0.5,faceYaw:0,pos:new THREE.Vector3(player.pos.x+rnd(-2,2),0,player.pos.z+rnd(-2,2)),g:hh.g,parts:hh.parts,clothMat:hh.clothMat,flashT:0,hurtT:0,walkT:0,dead:false};
 u.pos.y=terrainH(u.pos.x,u.pos.z);u.g.position.copy(u.pos);scene.add(u.g);
 units.push(u);return u;}
function makeNPC(id,x,z,cloth,name){
 const hh=humanoid({cloth,scale:0.97});
 const n={id,x,z,homeX:x,homeZ:z,g:hh.g,parts:hh.parts,clothMat:hh.clothMat,name,faceYaw:Math.random()*6.28,
  wanderT:1+Math.random()*2,wx:x,wz:z,ttl:null,icon:null,walkT:0,state:'idle'};
 n.g.position.set(x,terrainH(x,z),z);scene.add(n.g);
 n.label=makeLabel(name);n.label.position.set(x,terrainH(x,z)+2.6,z);scene.add(n.label);
 npcs.push(n);return n;}
function createNPCs(){
 makeNPC('elder',38,-31,0x8a5a2b,'Elder Tobias');
 {const q=wbRot(CASTLE.x,CASTLE.z,WB_TOWNS[0].ry,3.2,4.6);makeNPC('captain',q.x,q.z,0x4a6d8c,'Capt. Rowan');}
 makeNPC('merchant',50,-26,0x7a3f8c,'Merchant Ralo');
 makeNPC('trainer',-68,-36,0x5a6b3a,'Sgt. Hild');
 makeNPC('arena',10,-62,0x8c5a2a,'Arena Master');
 {const q=wbRot(CASTLE.x,CASTLE.z,WB_TOWNS[0].ry,-2.4,5.2);makeNPC('steward',q.x,q.z,0x3a5a8a,'Steward Maren');}
 makeNPC('villager1',42,-35,0x6a8a4a,'Villager');
 makeNPC('villager2',35,-25,0x6a8a4a,'Villager');
 prisoner=makeNPC('prisoner',CAGE.x+0.5,CAGE.z+0.5,0x8a7a5a,'Prisoner Ben');
}
function npcName(id){return {elder:'Elder Tobias',captain:'Capt. Rowan',merchant:'Merchant Ralo',trainer:'Sgt. Hild',arena:'Arena Master',steward:'Steward Maren',prisoner:'Prisoner Ben'}[id]||'NPC';}
/* ================= colliders ================= */
function applyColliders(p,radius){
 for(const c of colliders){
  const dx=p.x-c.x,dz=p.z-c.z,d=Math.hypot(dx,dz);
  const minD=c.solid?0:(c.r-(c.thick||2));
  if(d<c.r&&d>minD){
   if(c.gapHalf>0){const a=Math.atan2(dz,dx);if(Math.abs(angDiff(a,c.gap))<c.gapHalf)continue;}
   const push=(c.r+radius-d);p.x+=dx/d*push;p.z+=dz/d*push;}}
 for(const t of treeCols){const dx=p.x-t.x,dz=p.z-t.z,d=Math.hypot(dx,dz),rr=t.r+radius;
  if(d<rr&&d>0.001){p.x+=dx/d*(rr-d);p.z+=dz/d*(rr-d);}}
 p.x=clamp(p.x,-165,165);p.z=clamp(p.z,-165,165);}
/* ================= input ================= */
const keys=new Set();const pointers=new Map();const joy={active:false,id:null,sx:0,sy:0,dx:0,dy:0};let pinch={d:0};
const joyBase=document.createElement('div'),joyKnob=document.createElement('div');
joyBase.id='joyBase';joyKnob.id='joyKnob';document.getElementById('warbandRoot').appendChild(joyBase);document.getElementById('warbandRoot').appendChild(joyKnob);
function showJoystick(x,y){joyBase.style.display='block';joyKnob.style.display='block';
 joyBase.style.left=x+'px';joyBase.style.top=y+'px';joyKnob.style.left=x+'px';joyKnob.style.top=y+'px';}
function hideJoystick(){joyBase.style.display='none';joyKnob.style.display='none';}
let cv=()=>null;
function bindCanvasEvents(){
 cv=()=>renderer.domElement;
 cv().addEventListener('pointerdown',e=>{
  initAudio();
  if(e.pointerType==='touch'&&e.clientX<innerWidth*0.45){
   joy.active=true;joy.id=e.pointerId;joy.sx=e.clientX;joy.sy=e.clientY;joy.dx=0;joy.dy=0;showJoystick(e.clientX,e.clientY);
  }else{pointers.set(e.pointerId,{x:e.clientX,y:e.clientY});if(pointers.size===2)pinch.d=0;}});
 cv().addEventListener('pointermove',e=>{
  if(joy.active&&e.pointerId===joy.id){
   let dx=e.clientX-joy.sx,dy=e.clientY-joy.sy;const d=Math.hypot(dx,dy),R=52;
   if(d>R){dx*=R/d;dy*=R/d;}joy.dx=dx;joy.dy=dy;
   joyKnob.style.left=(joy.sx+dx)+'px';joyKnob.style.top=(joy.sy+dy)+'px';return;}
  const p=pointers.get(e.pointerId);if(!p)return;
  const dx=e.clientX-p.x,dy=e.clientY-p.y;p.x=e.clientX;p.y=e.clientY;
  if(pointers.size===2){const arr=[...pointers.values()];const d=Math.hypot(arr[0].x-arr[1].x,arr[0].y-arr[1].y);
   if(pinch.d>0)camDistT=clamp(camDistT*(pinch.d/d),4,20);pinch.d=d;}
  else if(pointers.size===1){camYawT-=dx*0.006;camPitchT=clamp(camPitchT-dy*0.0045,0.18,1.35);}});
 function endPointer(e){
  if(joy.active&&e.pointerId===joy.id){joy.active=false;joy.dx=0;joy.dy=0;hideJoystick();}
  pointers.delete(e.pointerId);pinch.d=0;}
 cv().addEventListener('pointerup',endPointer);cv().addEventListener('pointercancel',endPointer);
 cv().addEventListener('contextmenu',e=>e.preventDefault());
 addEventListener('touchmove',e=>{if(e.target===cv())e.preventDefault();},{passive:false});
}
addEventListener('keydown',e=>{if(!window.__wbActive)return;keys.add(e.code);if(['Space','ArrowUp','ArrowDown','ArrowLeft','ArrowRight'].includes(e.code))e.preventDefault();
 if(e.code==='KeyJ')doAttack(0);if(e.code==='KeyU')doAttack(-1);if(e.code==='KeyI')doAttack(1);if(e.code==='KeyK')doShoot();if(e.code==='Space')doRoll();
 if(e.code==='KeyE')doInteract();if(e.code==='KeyH')doPotion();if(e.code==='KeyP'||e.code==='Escape')togglePause();});
addEventListener('keyup',e=>{if(!window.__wbActive)return;keys.delete(e.code);});
document.addEventListener('visibilitychange',()=>{if(window.__wbActive&&document.hidden&&!gamePaused&&started)openPause();});
function bindButtons(){
 const b=(id,fn)=>{const el=document.getElementById(id);el.addEventListener('pointerdown',e=>{e.preventDefault();e.stopPropagation();fn();});};
 b('wbAtk',()=>doAttack(0));b('bAtkL',()=>doAttack(-1));b('bAtkR',()=>doAttack(1));
 b('bBow',doShoot);b('bRoll',doRoll);b('bInt',doInteract);b('bPot',doPotion);b('mapBtn',openMap);
 document.getElementById('menuBtn').addEventListener('pointerdown',e=>{e.preventDefault();e.stopPropagation();togglePause();});
 document.getElementById('btnNew').onclick=()=>{initAudio();try{MegaSave.setMeta({introShown:true});}catch(e){}showCharCreate();};
 document.getElementById('btnCont').onclick=()=>{initAudio();try{MegaSave.setMeta({introShown:true});}catch(e){}if(hasSave())loadGame();else showCharCreate();};
 document.getElementById('btnHelp').onclick=()=>{document.getElementById('title').style.display='none';openHelp();};}
function showCharCreate(){document.getElementById('title').style.display='none';document.getElementById('charCreate').style.display='flex';}
function chooseBackground(bg){document.getElementById('charCreate').style.display='none';newGame(bg);}
window.chooseBackground=chooseBackground;
/* ================= world map & travel ================= */
const MAP_LOCATIONS=[
 {id:'village',nm:'🏘 Village',x:VILLAGE.x,z:VILLAGE.z,safe:true},
 {id:'castle',nm:'🏰 Castle',x:CASTLE.x,z:CASTLE.z,safe:true},
 {id:'barracks',nm:'🛡 Barracks',x:BARRACKS.x,z:BARRACKS.z,safe:true},
 {id:'arena',nm:'🏟 Arena',x:ARENA.x,z:ARENA.z,safe:true},
 {id:'hideout',nm:'🏴 Bandit Hideout',x:HIDEOUT.x,z:HIDEOUT.z,safe:false,pool:['bandit','bandit','banditArcher','raider'],off:()=>hideoutCleared},
 {id:'wolves',nm:'🐺 Wolf Den',x:95,z:-75,safe:false,pool:['wolf','wolf','alphaWolf']},
 {id:'crypt',nm:'💀 Old Crypt',x:-10,z:75,safe:false,pool:['skeleton','skeleton','skeletonArcher']},
 {id:'wild',nm:'🏕 Wilderness Camp',x:-100,z:-10,safe:false,pool:['wolf','raider','bandit']}
];
/* the map button opens the Calradia campaign map at this same spot (one world, two scales) */
function openMap(){
 if(!player||player.dead)return;
 let x=player.pos.x,z=player.pos.z;if(INT.cur&&INT.ret){x=INT.ret.x;z=INT.ret.z}
 try{saveGame()}catch(e){}
 if(window.wbToCampaign)window.wbToCampaign(x*WB_K,z*WB_K);}
function travelTo(id){
 const loc=MAP_LOCATIONS.find(l=>l.id===id);if(!loc||!player)return;
 const d=Math.hypot(loc.x-player.pos.x,loc.z-player.pos.z);
 leavePanel();
 const ang=Math.random()*6.28,r=loc.safe?rnd(2,4):rnd(6,10);
 const tx=loc.x+Math.cos(ang)*r,tz=loc.z+Math.sin(ang)*r;
 player.pos.set(tx,0,tz);player.pos.y=terrainH(tx,tz);player.g.position.copy(player.pos);
 dayT+=Math.min(60,d*0.12);if(dayT>DAYLEN)dayT-=DAYLEN;gameTime+=d*0.02;
 notify('🧭 Traveled to '+loc.nm+(loc.safe?'':' — stay alert'));sfx.pickup();
 if(loc.safe&&Math.random()<0.18){
  const roamPool=['wolf','bandit'];
  const n=1+Math.floor(Math.random()*2);
  for(let i=0;i<n;i++){const a=Math.random()*6.28,rr=rnd(6,10);
   spawnEnemy(pick(roamPool),player.pos.x+Math.cos(a)*rr,player.pos.z+Math.sin(a)*rr,'travel');}
  notify('⚠️ Bandits ambush you on the road!');
 }
 saveGame();}
/* ================= trophy cosmetics shop ================= */
let cosmetics={joy:'default',owned:['default']};
try{const cc=MegaSave.get('warbandCosmetics');if(cc&&cc.owned)cosmetics=cc;}catch(e){}
const JOY_SKINS=[
 {id:'default',nm:'Steel Blue',hex:'rgba(255,255,255,.7)',base:'rgba(255,255,255,.4)',cost:0},
 {id:'crimson',nm:'Crimson',hex:'#ff5570',base:'rgba(255,85,112,.4)',cost:80},
 {id:'gold',nm:'Royal Gold',hex:'#ffd15c',base:'rgba(255,209,92,.4)',cost:150},
 {id:'jade',nm:'Jade',hex:'#55ff9a',base:'rgba(85,255,154,.4)',cost:120},
 {id:'violet',nm:'Violet',hex:'#a978ff',base:'rgba(169,120,255,.4)',cost:120},
 {id:'obsidian',nm:'Obsidian',hex:'#3a3a3a',base:'rgba(30,30,30,.5)',cost:200}
];
function applyCosmetics(){
 const s=JOY_SKINS.find(s=>s.id===cosmetics.joy)||JOY_SKINS[0];
 joyKnob.style.background=s.hex;joyKnob.style.borderColor=s.hex;
 joyBase.style.borderColor=s.base;}
function openCosmetics(){
 let h='<h2>🎨 Trophy Shop</h2><div class="gold">💰 '+gold+' gold</div><p class="small" style="text-align:center">Cosmetic joystick colors, earned with your gold.</p>';
 for(const s of JOY_SKINS){
  const owned=cosmetics.owned.includes(s.id);
  const equipped=cosmetics.joy===s.id;
  h+='<div class="row"><span class="nm">🕹 '+s.nm+(equipped?' ✓':'')+'</span><span>'+(s.cost?s.cost+'g':'Free')+'</span><button class="btn '+(equipped?'gray':'gold')+'" '+(equipped?'disabled':'')+' onclick="buyCosmetic(\''+s.id+'\')">'+(equipped?'Equipped':(owned?'Equip':'Buy'))+'</button></div>';}
 h+='<button class="btn gray" onclick="leavePanel()">Close</button>';showPanel(h);}
function buyCosmetic(id){
 const s=JOY_SKINS.find(s=>s.id===id);if(!s)return;
 if(!cosmetics.owned.includes(id)){
  if(s.cost>0){if(gold<s.cost){notify('Not enough gold!');return;}gold-=s.cost;updateHUD();}
  cosmetics.owned.push(id);}
 cosmetics.joy=id;try{MegaSave.set('warbandCosmetics',cosmetics);}catch(e){}
 applyCosmetics();openCosmetics();}
/* ================= combat ================= */
// dir: -1 = cut from the left, 0 = straight chop, 1 = cut from the right
function doAttack(dir){
 if(gamePaused||player.dead)return;
 if(player.atkCd>0)return;
 if(stamina<10){notify('😮‍💨 Out of stamina!');return;}
 dir=dir||0;
 const cost=dir===0?10:8;
 stamina-=cost;player.swingT=0.36;player.atkCd=dir===0?0.5:0.42;player.hitDone=false;player.swingDir=dir;sfx.swing();
 let best=null,bd=4;for(const e of enemies){if(e.dead)continue;const d=Math.hypot(e.pos.x-player.pos.x,e.pos.z-player.pos.z);
  if(d<bd){bd=d;best=e;}}
 if(best)player.faceYaw=Math.atan2(-(best.pos.x-player.pos.x),-(best.pos.z-player.pos.z));}
function doSwordHits(){
 if(player.hitDone)return;player.hitDone=true;
 const dir=player.swingDir||0;
 const fx=-Math.sin(player.faceYaw),fz=-Math.cos(player.faceYaw);
 // side cuts have a wider arc (catch enemies slightly to that flank) but a touch less power;
 // the straight chop is narrower but hits harder — mirrors the left/right/center feel from Blade Arena.
 const arcCos=dir===0?0.45:0.05;
 const dmgMul=dir===0?(0.95+Math.random()*0.3):(0.8+Math.random()*0.25);
 const rx=-fz,rz=fx; // right vector relative to facing
 for(const e of enemies){if(e.dead)continue;
  const dx=e.pos.x-player.pos.x,dz=e.pos.z-player.pos.z,d=Math.hypot(dx,dz);
  if(d>=3.0)continue;
  const ndx=dx/d,ndz=dz/d;
  const fwdDot=ndx*fx+ndz*fz;
  const sideDot=ndx*rx+ndz*rz; // >0 = to player's right, <0 = to player's left
  let inArc=false;
  if(dir===0)inArc=fwdDot>arcCos;
  else if(dir>0)inArc=fwdDot>-0.15&&sideDot>-0.25; // right-hand cut sweeps the right flank
  else inArc=fwdDot>-0.15&&sideDot<0.25; // left-hand cut sweeps the left flank
  if(inArc)damageEnemy(e,swordDmg()*dmgMul,ndx,ndz);}
 const sweepAng=player.faceYaw+(dir*0.55);
 const bx=-Math.sin(sweepAng),bz=-Math.cos(sweepAng);
 burst(player.pos.x+bx*1.8,player.pos.y+1.3,player.pos.z+bz*1.8,0xffffff,5,3);}
function doShoot(){
 if(gamePaused||player.dead)return;
 if(player.shootCd>0)return;
 if(items.arrow<=0){notify('🏹 No arrows! Buy them at the market.');return;}
 items.arrow--;player.shootCd=0.55;player.bowT=0.45;sfx.shoot();
 const cp=Math.cos(camPitch),sp=Math.sin(camPitch);
 const dir=new THREE.Vector3(-Math.sin(camYaw)*cp,-sp,-Math.cos(camYaw)*cp);
 shootArrow(player.pos.x,player.pos.y+1.5,player.pos.z,dir,false,bowDmg());}
function shootArrow(x,y,z,dir,fromEnemy,dmg){
 const m=new THREE.Mesh(new THREE.CylinderGeometry(0.025,0.025,0.8,5),new THREE.MeshBasicMaterial({color:fromEnemy?0x554433:0xd9c9a0}));
 m.position.set(x,y,z);m.quaternion.setFromUnitVectors(new THREE.Vector3(0,1,0),dir.clone().normalize());
 scene.add(m);shots.push({m,vel:dir.clone().multiplyScalar(27),life:2.5,dmg,fromEnemy});}
function updateShots(dt){
 for(let i=shots.length-1;i>=0;i--){
  const s=shots[i];s.vel.y-=10*dt;s.m.position.addScaledVector(s.vel,dt);
  s.m.quaternion.setFromUnitVectors(new THREE.Vector3(0,1,0),s.vel.clone().normalize());s.life-=dt;
  let hit=false;
  if(s.fromEnemy){
   if(!player.dead&&player.iframe<=0&&Math.hypot(s.m.position.x-player.pos.x,s.m.position.y-(player.pos.y+1.2),s.m.position.z-player.pos.z)<0.75){hurtPlayer(s.dmg);hit=true;}
   else for(const u of units){if(u.dead)continue;if(Math.hypot(s.m.position.x-u.pos.x,s.m.position.y-(u.pos.y+1.1),s.m.position.z-u.pos.z)<0.7){damageUnit(u,s.dmg);hit=true;break;}}
  }else{
   for(const e of enemies){if(e.dead)continue;if(Math.hypot(s.m.position.x-e.pos.x,s.m.position.y-(e.pos.y+1.1),s.m.position.z-e.pos.z)<0.8){damageEnemy(e,s.dmg,Math.sign(s.vel.x),Math.sign(s.vel.z));hit=true;break;}}}
  if(!hit&&s.m.position.y<=terrainH(s.m.position.x,s.m.position.z)+0.05){burst(s.m.position.x,s.m.position.y,s.m.position.z,0x8a8478,3,1.5);hit=true;}
  if(hit||s.life<=0){scene.remove(s.m);shots.splice(i,1);}}}
function hurtPlayer(dmg){
 if(player.dead||player.iframe>0)return;
 dmg*=1-armorPct();hp=Math.max(0,hp-dmg);
 dmgFlash();sfx.hit();dmgText(player.pos.x,player.pos.y+2.3,'-'+Math.round(dmg),'#ff5555');
 if(hp<=0){player.dead=true;player.g.visible=false;sfx.die();setTimeout(showDeath,900);}}
function damageEnemy(e,dmg,kx,kz){
 if(e.dead)return;
 e.hp-=dmg;e.hurtUntil=gameTime+4;e.aggro=true;e.flashT=0.15;
 if(e.clothMat)e.clothMat.emissive.setHex(0xff3311);
 if(kx!==undefined){const kf=0.25+Math.min(0.35,dmg*0.012);e.pos.x+=kx*kf;e.pos.z+=kz*kf;}
 dmgText(e.pos.x,e.pos.y+2.2,Math.round(dmg),'#ffd23e');
 burst(e.pos.x,e.pos.y+1.2,e.pos.z,0xff5533,6,3);
 if(e.hp<=0)killEnemy(e);}
function killEnemy(e){
 e.dead=true;scene.remove(e.g);
 if(!e.fighter&&e.loot&&Math.random()<e.loot[1]){items[e.loot[0]]++;notify('🎒 Looted: '+e.loot[0]);sfx.loot();}
 if(!e.fighter){gold+=1+Math.floor(Math.random()*5);addXp(e.xp);}
 if(e.type==='bandit'||e.type==='banditArcher'||e.type==='raider'){reps.bandit=Math.max(-100,reps.bandit-2);reps.vill=Math.min(100,reps.vill+1);}
 else if(e.type==='wolf'||e.type==='alphaWolf')reps.vill=Math.min(100,reps.vill+0.5);
 else if(e.type==='skeleton'||e.type==='skeletonArcher')reps.king=Math.min(100,reps.king+1);
 questKill(e.type);sfx.die();burst(e.pos.x,e.pos.y+1,e.pos.z,0xcc2222,10,5);
 if(!e.fighter)registerCombo();
 if(e.fighter)checkTourneyRound();}
/* ================= combo ================= */
let combo=0,comboT=0;
function registerCombo(){
 combo++;comboT=3.2;
 const el=document.getElementById('comboT');
 if(combo>1){el.style.display='block';el.textContent='🔥 '+combo+'x COMBO';}
 if(combo>0&&combo%5===0){const bonus=combo*2;gold+=bonus;updateHUD();notify('🔥 '+combo+'x COMBO! +'+bonus+'g');sfx.coin();}}
function updateCombo(dt){
 if(comboT>0){comboT-=dt;if(comboT<=0){combo=0;document.getElementById('comboT').style.display='none';}}}
function damageUnit(u,dmg){
 if(u.dead)return;u.hp-=dmg;u.hurtT=6;u.flashT=0.15;u.clothMat.emissive.setHex(0xff3311);
 dmgText(u.pos.x,u.pos.y+2.2,Math.round(dmg),'#7fd0ff');
 if(u.hp<=0){u.dead=true;scene.remove(u.g);notify('💀 '+UNITS_DEF[u.utype].name+' has fallen!');sfx.die();}}
function doRoll(){
 if(gamePaused||player.dead)return;
 if(player.rollCd>0||player.rollT>0)return;
 if(stamina<20){notify('😮‍💨 Out of stamina!');return;}
 stamina-=20;player.rollT=0.26;player.rollCd=0.9;player.iframe=0.55;
 burst(player.pos.x,player.pos.y+0.3,player.pos.z,0xaaaaaa,8,2.5);sfx.swing();}
function doPotion(){
 if(gamePaused||player.dead)return;
 if(player.potCd>0)return;
 if(items.potion<=0){notify('🧪 No potions!');return;}
 items.potion--;player.potCd=1;hp=Math.min(maxhp,hp+45);sfx.pickup();notify('🧪 +45 HP');}
/* ================= quests ================= */
function genQuest(gid){
 const pools={elder:['collect','scout','rescue','deliver'],captain:['kill','scout','rescue'],merchant:['collect','deliver','kill'],trainer:['kill','scout','tourney'],arena:['tourney']};
 const types=pools[gid]||['kill'];const type=pick(types);
 const q={id:qid++,giver:gid,type,state:'active',have:0,need:1,rewardGold:30+Math.floor(Math.random()*50),rewardXp:30+Math.floor(Math.random()*50)};
 if(type==='kill'){const t=pick(['wolf','bandit','skeleton']);q.target=t;q.need=3+Math.floor(Math.random()*4);
  q.title='Hunt '+({wolf:'Wolves',bandit:'Bandits',skeleton:'Skeletons'}[t]);q.desc='Slay '+q.need+' '+t+'s roaming the realm.';}
 else if(type==='collect'){q.item='herb';q.need=4+Math.floor(Math.random()*4);q.title='Gather Herbs';q.desc='Collect '+q.need+' glowing herbs (green bushes).';}
 else if(type==='scout'){q.pos=pick([[95,-75],[-90,60],[70,45],[0,-70]]);q.title='Scout Location';q.desc='Travel to the marked golden beacon.';}
 else if(type==='rescue'){q.title='Rescue the Prisoner';q.desc='Free Ben at the bandit hideout and escort him back to the village.';q.setup=()=>resetPrisoner();}
 else if(type==='deliver'){q.title='Royal Letter';q.desc='Bring this letter to Steward Maren at the castle.';}
 else if(type==='tourney'){q.title='Arena Glory';q.desc='Win a tournament match in the arena.';q.base=tourneyWins;q.need=1;}
 return q;}
function questKill(type){
 const fam=type==='wolf'||type==='alphaWolf'?'wolf':(type==='bandit'||type==='banditArcher'||type==='raider'?'bandit':(type==='skeleton'||type==='skeletonArcher'?'skeleton':type));
 for(const q of quests){if(q.state==='active'&&q.type==='kill'&&q.target===fam){q.have=Math.min(q.need,q.have+1);checkQuest(q);}}}
function questPickup(item){
 for(const q of quests){if(q.state==='active'&&q.type==='collect'&&q.item===item){q.have=Math.min(q.need,q.have+1);checkQuest(q);}}}
function checkQuest(q){if(q.have>=q.need&&q.state==='active'){q.state='ready';notify('✅ Quest ready! Return to '+npcName(q.giver));sfx.quest();refreshQuestsUI();}}
function refreshQuestsUI(){
 const el=document.getElementById('quests');
 el.innerHTML=quests.length?quests.map(q=>'<div>'+(q.state==='ready'?'✅':'📜')+' <b>'+q.title+'</b> '+(q.type==='kill'||q.type==='collect'||q.type==='tourney'?'('+q.have+'/'+q.need+')':'')+'</div>').join(''):'<i>No active quests — find NPCs with ❗</i>';}
function questFlow(gid){
 const qidG=giverQuests[gid];
 if(qidG){const q=quests.find(q=>q.id===qidG);
  if(q&&q.state==='ready'){
   gold+=q.rewardGold;addXp(q.rewardXp);reps.vill=Math.min(100,reps.vill+2);
   notify('✅ '+q.title+' complete! +'+q.rewardGold+'g, +'+q.rewardXp+' XP');
   sfx.quest();quests=quests.filter(x=>x.id!==q.id);giverQuests[gid]=null;refreshQuestsUI();leavePanel();return;}
  if(q&&q.state==='active'){showPanel('<h2>'+npcName(gid)+'</h2><p>Quest in progress:<br><b>'+q.title+'</b><br>'+q.desc+'</p><button class="btn" onclick="leavePanel()">Close</button>');return;}}
 const q=genQuest(gid);
 showPanel('<h2>'+npcName(gid)+'</h2><p><b>📜 '+q.title+'</b><br>'+q.desc+'<br><span class="gold">Reward: '+q.rewardGold+' gold · '+q.rewardXp+' XP</span></p>'+
  '<button class="btn green" onclick="acceptQuest('+q.id+')">✅ Accept</button><button class="btn gray" onclick="leavePanel()">Not now</button>');}
function acceptQuest(id){
 const q=quests.find(q=>q.id===id)||genQuest(null);
 quests.push(q);giverQuests[q.giver]=q.id;if(q.setup)q.setup();
 notify('📜 Quest accepted: '+q.title);sfx.quest();refreshQuestsUI();leavePanel();}
function talkTo(id){
 if(id==='merchant'){showPanel('<h2>🛒 Merchant Ralo</h2><p>"Welcome to my stall, traveler!"</p><button class="btn gold" onclick="openShop()">🛒 Trade</button><button class="btn green" onclick="leavePanel();questFlow(\'merchant\')">📜 Quest</button><button class="btn gray" onclick="leavePanel()">Close</button>');return;}
 if(id==='trainer'){showPanel('<h2>🛡 Sgt. Hild</h2><p>"Commander! Your troops await."</p><button class="btn" onclick="openArmy()">🛡 Recruit Soldiers</button><button class="btn green" onclick="leavePanel();questFlow(\'trainer\')">📜 Quest</button><button class="btn gray" onclick="leavePanel()">Close</button>');return;}
 if(id==='arena'){showPanel('<h2>🏟 Arena Master</h2><p>"Prove yourself in the pit! Entry 50 gold, winner takes 180!"</p><button class="btn gold" onclick="enterTourney()">🏟 Enter (50g)</button><button class="btn green" onclick="leavePanel();questFlow(\'arena\')">📜 Quest</button><button class="btn gray" onclick="leavePanel()">Close</button>');return;}
 if(id==='prisoner'){
  if(!prisonerFreed)showPanel('<h2>Prisoner Ben</h2><p>"Please! The bandits captured me. Free me and I will reward you!"</p><button class="btn green" onclick="freePrisoner()">🔓 Free him</button><button class="btn gray" onclick="leavePanel()">Close</button>');
  else if(prisoner.state==='follow')showPanel('<h2>Prisoner Ben</h2><p>"Thank you! Please lead me back to the village!"</p><button class="btn gray" onclick="leavePanel()">Close</button>');
  else showPanel('<h2>Prisoner Ben</h2><p>"You saved my life. Bless you!"</p><button class="btn gray" onclick="leavePanel()">Close</button>');return;}
 if(id==='steward'){
  const q=quests.find(q=>q.type==='deliver'&&q.state==='active');
  if(q){q.have=1;checkQuest(q);showPanel('<h2>Steward Maren</h2><p>"A letter for the King? Hand it here... His Majesty is most pleased!"</p><button class="btn gray" onclick="leavePanel()">Close</button>');}
  else showPanel('<h2>Steward Maren</h2><p>"Halt! The castle is on high alert. State your business."</p><button class="btn gray" onclick="leavePanel()">Close</button>');return;}
 if(id==='caravan'){gold+=25;reps.merc=Math.min(100,reps.merc+5);notify('🧳 Merchant caravan pays you 25 gold!');sfx.coin();
  const n=npcs.find(n=>n.id==='caravan');if(n){n.ttl=0;n.g.visible=false;}leavePanel();return;}
 questFlow(id);}
function freePrisoner(){
 if(!prisonerFreed){prisonerFreed=true;prisoner.state='follow';
  notify('🗝 Prisoner freed! Escort him to the village.');sfx.quest();leavePanel();}}
function resetPrisoner(){
 prisonerFreed=false;prisoner.state='caged';prisoner.x=CAGE.x+0.5;prisoner.z=CAGE.z+0.5;
 prisoner.g.position.set(CAGE.x+0.5,terrainH(CAGE.x+0.5,CAGE.z+0.5),CAGE.z+0.5);}
function captureHideout(){
 hideoutCleared=true;gold+=150;reps.vill=Math.min(100,reps.vill+10);reps.bandit=Math.max(-100,reps.bandit-15);
 notify('🏰 Hideout captured! +150 gold');sfx.quest();leavePanel();}
/* ================= UI panels ================= */
function showPanel(html){gamePaused=true;document.getElementById('dlgPanel').innerHTML=html;document.getElementById('dlg').style.display='flex';}
function leavePanel(){['dlg','pause','help','settlementMenu'].forEach(id=>document.getElementById(id).style.display='none');settlementMenuOpen=false;
 gamePaused=false;}
function openHelp(){gamePaused=true;document.getElementById('help').style.display='flex';}
function togglePause(){if(gamePaused){if(document.getElementById('dlg').style.display==='flex'||document.getElementById('help').style.display==='flex'){leavePanel();return;}resumeGame();}else openPause();}
function openPause(){gamePaused=true;
 document.getElementById('pauseInfo').innerHTML='💰 '+gold+' gold · ⭐ Lv '+level+' · 🛡 Army '+units.filter(u=>!u.dead).length+'/6<br>⚜ Factions — Village: '+Math.round(reps.vill)+' · Kingdom: '+Math.round(reps.king)+' · Merchants: '+Math.round(reps.merc)+' · Bandits: '+Math.round(reps.bandit);
 const eb=document.getElementById('btnExitWb');if(eb)eb.textContent=window.__wbReturnCalradia?'🗺 Exit to Campaign Map':'🏠 Exit to Hub';
 document.getElementById('pause').style.display='flex';}
function resumeGame(){gamePaused=false;document.getElementById('pause').style.display='none';}
function showDeath(){gamePaused=true;document.getElementById('wbDeath').style.display='flex';}
function respawn(){
 gold=Math.max(0,Math.floor(gold*0.8));hp=maxhp;stamina=100;
 player.pos.set(VILLAGE.x,0,VILLAGE.z);player.pos.y=terrainH(VILLAGE.x,VILLAGE.z);
 player.dead=false;player.g.visible=true;
 for(const e of enemies)if(Math.hypot(e.pos.x-player.pos.x,e.pos.z-player.pos.z)<25)killEnemy(e);
 if(tourney)forfeitTourney(true);
 document.getElementById('wbDeath').style.display='none';gamePaused=false;notify('🏕 Respawned at village');}
function openShop(){
 const fac=clamp(1-reps.merc*0.002,0.6,1.3);const p=v=>Math.round(v*fac);
 let h='<h2>🛒 Market</h2><div class="gold">💰 '+gold+' gold</div>';
 const rows=[['🏹 Arrows x5',p(10),'arrow',5,null],['🧪 Health Potion',p(25),'potion',1,null],['🍞 Bread (+20HP)',p(8),'bread',1,null],
  ['⚔️ Iron Sword',p(150),null,null,'sword'],['🏹 Longbow',p(200),null,null,'bow'],['🛡 Leather Armor',p(120),null,null,'armor']];
 for(const r of rows){
  const owned=r[4]?equip[r[4]]>1:false;
  h+='<div class="row"><span class="nm">'+r[0]+(owned?' ✓':'')+'</span><span>'+r[2]+'g</span><button class="btn '+(owned?'gray':'gold')+'" '+(owned?'disabled':'onclick="buyItem(\''+r[4]?r[4]:r[2]+'\')"')+'>'+(owned?'Owned':'Buy')+'</button></div>';}
 h+='<hr style="border-color:rgba(255,255,255,.2);margin:10px 0"><b>Sell loot:</b>';
 const sell=[['herb','🌿 Herb',4],['pelt','🐺 Wolf Pelt',8],['knife','🔪 Bandit Knife',15],['bone','🦴 Bone',3]];
 for(const s of sell)h+='<div class="row"><span class="nm">'+s[1]+'</span><span>'+items[s[0]]+' owned</span><button class="btn '+(items[s[0]]>0?'':'gray')+'" '+(items[s[0]]>0?'onclick="sellItem(\''+s[0]+'\')"':'disabled')+'>Sell '+s[2]+'g</button></div>';
 h+='<button class="btn gray" onclick="leavePanel()">Close</button>';showPanel(h);}
function buyItem(id){
 if(id==='sword'||id==='bow'||id==='armor'){
  const cost=id==='sword'?150:id==='bow'?200:120;
  if(equip[id]>1){notify('Already owned!');return;}
  if(gold<cost){notify('Not enough gold!');return;}
  gold-=cost;equip[id]=2;notify('🛒 Bought '+id+' upgrade!');sfx.coin();openShop();return;}
 const c={arrow:[10,5],potion:[25,1],bread:[8,1]}[id];
 if(gold<c[0]){notify('Not enough gold!');return;}
 gold-=c[0];items[id]+=c[1];sfx.coin();openShop();}
function sellItem(id){
 const v={herb:4,pelt:8,knife:15,bone:3}[id];
 if(items[id]<=0)return;items[id]--;gold+=v;sfx.coin();openShop();}
function openArmy(){
 const owned=units.filter(u=>!u.dead).length;
 let h='<h2>🛡 Army Camp</h2><div class="gold">💰 '+gold+' gold · Troops '+owned+'/6</div>';
 for(const k of Object.keys(UNITS_DEF)){const u=UNITS_DEF[k];const cnt=units.filter(x=>!x.dead&&x.utype===k).length;
  h+='<div class="row"><span class="nm">'+u.name+' (❤'+u.hp+' ⚔'+u.dmg+')</span><span>'+u.cost+'g · '+cnt+'</span>'+
  '<button class="btn gold" '+(gold<u.cost||owned>=6?'disabled':'onclick="recruit(\''+k+'\')"')+'>Recruit</button>'+
  '<button class="btn red" '+(cnt>0?'onclick="dismissUnit(\''+k+'\')"':'disabled')+'>✖</button></div>';}
 h+='<p class="small">Units follow and fight for you. Militia = melee · Archer = ranged · Knight = tank.</p><button class="btn gray" onclick="leavePanel()">Close</button>';
 showPanel(h);}
function recruit(type){
 if(units.filter(u=>!u.dead).length>=6){notify('Army full (6 max)!');return;}
 const c=UNITS_DEF[type].cost;if(gold<c){notify('Not enough gold!');return;}
 gold-=c;makeUnit(type);notify('🛡 '+UNITS_DEF[type].name+' recruited!');sfx.coin();openArmy();}
function dismissUnit(type){
 const u=units.find(x=>!x.dead&&x.utype===type);
 if(u){u.dead=true;scene.remove(u.g);notify(UNITS_DEF[type].name+' dismissed.');}
 openArmy();}
function enterTourney(){
 if(tourney){notify('A tournament is already running!');return;}
 if(gold<50){notify('You need 50 gold to enter!');return;}
 gold-=50;tourney={state:'round',round:1,t:0};
 colliders.find(c=>c.x===ARENA.x&&c.z===ARENA.z).gapHalf=0.02;
 spawnFighters(1);notify('🏟 Round 1 — FIGHT!');sfx.quest();leavePanel();}
function spawnFighters(n){
 for(let i=0;i<n;i++){const a=Math.random()*Math.PI*2,d=Math.random()*7;
  const e=spawnEnemy('fighter',ARENA.x+Math.cos(a)*d,ARENA.z+Math.sin(a)*d,'arena');e.fighter=true;
  e.hp=30+tourney.round*10;e.maxhp=e.hp;e.dmg=6+tourney.round*2;}}
function checkTourneyRound(){
 if(!tourney)return;
 const alive=enemies.filter(e=>e.fighter&&!e.dead);
 if(alive.length===0){
  tourney.round++;
  if(tourney.round>3){winTourney();}
  else{tourney.state='between';tourney.t=3.5;notify('🏟 Round '+tourney.round+' incoming!');}}}
function updateTourney(dt){
 if(!tourney)return;
 if(tourney.state==='between'){tourney.t-=dt;if(tourney.t<=0){tourney.state='round';spawnFighters(tourney.round);}return;}
 if(Math.hypot(player.pos.x-ARENA.x,player.pos.z-ARENA.z)>15)forfeitTourney(false);}
function winTourney(){
 tourney=null;gold+=180;addXp(60);tourneyWins++;reps.vill=Math.min(100,reps.vill+5);
 colliders.find(c=>c.x===ARENA.x&&c.z===ARENA.z).gapHalf=0.35;
 notify('🏆 TOURNAMENT CHAMPION! +180 gold');sfx.level();
 for(const q of quests){if(q.state==='active'&&q.type==='tourney'){q.have=tourneyWins-q.base;checkQuest(q);}}}
function forfeitTourney(silent){
 if(!tourney)return;
 for(const e of enemies)if(e.fighter&&!e.dead){e.dead=true;scene.remove(e.g);}
 tourney=null;colliders.find(c=>c.x===ARENA.x&&c.z===ARENA.z).gapHalf=0.35;
 if(!silent)notify('🏳 You forfeited the tournament!');}
/* ================= updates ================= */
function updatePlayer(dt){
 if(player.dead)return;
 player.atkCd-=dt;player.shootCd-=dt;player.rollCd-=dt;player.rollT-=dt;player.iframe-=dt;player.bowT-=dt;player.swingT-=dt;player.potCd-=dt;
 let mx=0,mz=0;
 if(joy.active){mx=joy.dx/52;mz=-joy.dy/52;const l=Math.hypot(mx,mz);if(l>1){mx/=l;mz/=l;}if(l<0.16){mx=0;mz=0;}}
 if(keys.has('KeyW')||keys.has('ArrowUp'))mz+=1;
 if(keys.has('KeyS')||keys.has('ArrowDown'))mz-=1;
 if(keys.has('KeyD')||keys.has('ArrowRight'))mx+=1;
 if(keys.has('KeyA')||keys.has('ArrowLeft'))mx-=1;
 const inLen=Math.min(1,Math.hypot(mx,mz));
 const fx=-Math.sin(camYaw),fz=-Math.cos(camYaw),rx=Math.cos(camYaw),rz=-Math.sin(camYaw);
 let dx=fx*mz+rx*mx,dz=fz*mz+rz*mx;
 if(player.rollT>0){dx=-Math.sin(player.faceYaw);dz=-Math.cos(player.faceYaw);}
 else if(inLen>0.01){const dl=Math.hypot(dx,dz);dx/=dl;dz/=dl;}
 const speed=player.rollT>0?15:7*inLen;
 player.pos.x+=dx*speed*dt;player.pos.z+=dz*speed*dt;
 if((inLen>0.1||player.rollT>0))player.faceYaw=lerpAng(player.faceYaw,Math.atan2(-dx,-dz),11*dt);
 player.pos.y=terrainH(player.pos.x,player.pos.z);
 applyColliders(player.pos,player.radius);
 player.g.position.set(player.pos.x,player.pos.y,player.pos.z);
 player.g.rotation.y=player.faceYaw;
 if(inLen>0.1)player.walkT+=speed*dt*1.3;
 stamina=Math.min(100,stamina+16*dt);
 if(player.swingT>0.1&&player.swingT<=0.26)doSwordHits();
 const att=player.swingT>0?clamp01(1-player.swingT/0.36):0;
 animateHumanoid(player.parts,clamp01(inLen),player.walkT,att,player.bowT>0?1:0);
 if(bowMesh)bowMesh.visible=player.bowT>0;if(player.parts.shield)player.parts.shield.visible=!(player.bowT>0);
 // slash fx — the arc sweeps left-to-right, right-to-left, or straight down depending on swingDir
 if(player.swingT>0){slash.visible=true;const prog=1-player.swingT/0.36;
  const sd=player.swingDir||0;
  slash.material.opacity=0.75*(1-prog);
  const px=player.pos.x-fx*0.4,py=player.pos.y+1.3,pz=player.pos.z-fz*0.4;
  slash.position.set(px,py,pz);slash.lookAt(px-fx*5,py,pz-fz*5);
  slash.rotation.z=(sd===0?(prog*2.6-0.5):(sd>0?(prog*3.4-2.0):(-prog*3.4+2.0)));}
 else{slash.visible=false;slash.material.opacity=0;}
 pickupNear();checkSettlementEntry();}
/* ================= settlements (Bannerlord-style menu) ================= */
const SETTLEMENTS=[
 {id:'village',nm:'🏘 Ibiran',x:VILLAGE.x,z:VILLAGE.z,r:11,kind:'village'},
 {id:'castle',nm:'🏰 Praven Castle',x:CASTLE.x,z:CASTLE.z,r:10,kind:'castle'},
 {id:'barracks',nm:'🛡 Kingsguard Barracks',x:BARRACKS.x,z:BARRACKS.z,r:9,kind:'barracks'}];
WB_TOWNS.forEach(t=>{if(!t.main)SETTLEMENTS.push({id:'t_'+t.name,nm:(t.kind==='city'?'🏰 ':'🏘 ')+t.name,x:t.x,z:t.z,r:11,kind:t.kind==='city'?'castle':'village'})});
let inSettlement=null,settlementMenuOpen=false;
function checkSettlementEntry(){
 if(player.dead||tourney)return;
 let found=null;
 for(const s of SETTLEMENTS){if(Math.hypot(player.pos.x-s.x,player.pos.z-s.z)<s.r){found=s;break;}}
 if(found&&found!==inSettlement&&!gamePaused){inSettlement=found;openSettlementMenu(found);}
 else if(!found&&inSettlement){inSettlement=null;if(settlementMenuOpen)leavePanel();}
}
function settlementPeople(kind){
 if(kind==='village')return[['elder','Elder Tobias'],['merchant','Merchant Ralo'],['villager1','Villagers']];
 if(kind==='castle')return[['steward','Steward Maren'],['captain','Capt. Rowan']];
 if(kind==='barracks')return[['trainer','Sgt. Hild']];
 return[];
}
function openSettlementMenu(s){
 settlementMenuOpen=true;gamePaused=true;
 let h='<h2>'+s.nm+'</h2><p class="small" style="text-align:center">You have entered the settlement.</p>';
 if(s.kind==='village'||s.kind==='castle')h+='<button class="btn gold" onclick="leaveSettlementThen(\'openShop\')">🛒 Visit Market</button>';
 if(s.kind==='barracks')h+='<button class="btn gold" onclick="leaveSettlementThen(\'openArmy\')">🛡 Recruit Army</button>';
 if(s.kind==='castle')h+='<button class="btn" onclick="leaveSettlementThen(\'openArmy\')">🛡 Barracks</button>';
 h+='<div class="row" style="display:block"><b>👥 People here:</b></div>';
 for(const p of settlementPeople(s.kind))h+='<button class="btn" onclick="leaveSettlementThen(null,\''+p[0]+'\')">🗣 '+p[1]+'</button>';
 if(!hideoutCleared&&s.kind==='village')h+='<button class="btn" onclick="leaveSettlementThen(\'openMap\')">🗺 Leave Village / Travel</button>';
 h+='<button class="btn red" onclick="exitSettlementMenu()">🚪 Leave</button>';
 document.getElementById('settlementPanel').innerHTML=h;
 document.getElementById('settlementMenu').style.display='flex';
}
function exitSettlementMenu(){
 settlementMenuOpen=false;gamePaused=false;
 document.getElementById('settlementMenu').style.display='none';
}
function leaveSettlementThen(fnName,npcId){
 exitSettlementMenu();
 if(fnName==='openShop')openShop();
 else if(fnName==='openArmy')openArmy();
 else if(fnName==='openMap')openMap();
 else if(npcId)talkTo(npcId);
}
function updateCamera(dt){
 const k=1-Math.exp(-9*dt);
 camYaw+=lerpAng(0,camYawT-camYaw,k*9*dt);
 camPitch+=(camPitchT-camPitch)*k;
 camDist+=(camDistT-camDist)*k;
 const cp=Math.cos(camPitch),sp=Math.sin(camPitch);
 const px=player.pos.x+Math.sin(camYaw)*cp*camDist,py=player.pos.y+1.3+sp*camDist,pz=player.pos.z+Math.cos(camYaw)*cp*camDist;
 camera.position.set(px,Math.max(py,terrainH(px,pz)+0.5),pz);
 camera.lookAt(player.pos.x,player.pos.y+1.4,player.pos.z);}
function updateEnemy(e,dt){
 if(e.dead)return;
 if(e.flashT>0){e.flashT-=dt;if(e.flashT<=0&&e.clothMat)e.clothMat.emissive.setHex(0x000000);}
 let tx=player.pos.x,tz=player.pos.z,td=Math.hypot(e.pos.x-tx,e.pos.z-tz);
 if(!player.dead){
  for(const u of units){if(u.dead)continue;const d=Math.hypot(e.pos.x-u.pos.x,e.pos.z-u.pos.z);
   if(d<td){td=d;tx=u.pos.x;tz=u.pos.z;}}}
 if(td<e.agr||gameTime<e.hurtUntil)e.aggro=true;
 let walk=0;
 if(e.aggro&&!player.dead){
  const dx2=(tx-e.pos.x),dz2=(tz-e.pos.z),d=Math.hypot(dx2,dz2)||1;
  const nxd=dx2/d,nzd=dz2/d;
  let want=0;
  if(e.ranged){want=td<5?-1:(td>13?1:0);}else want=td>e.range?1:0;
  e.pos.x+=nxd*e.spd*want*dt;e.pos.z+=nzd*e.spd*want*dt;walk=Math.abs(want);
  e.faceYaw=Math.atan2(-nxd,-nzd);
  e.attackT-=dt;
  if(e.ranged){if(e.attackT<=0&&td<17){shootArrow(e.pos.x,e.pos.y+1.4,e.pos.z,new THREE.Vector3(nxd,0.12+td*0.02,nzd),true,e.dmg);e.attackT=2.4;}}
  else if(td<=e.range+0.3&&e.attackT<=0){e.winding=true;e.windT=0.34;e.attackT=1.1;}
  if(e.winding){e.windT-=dt;if(e.windT<=0){e.winding=false;
   if(Math.hypot(e.pos.x-tx,e.pos.z-tz)<=e.range+0.8&&!player.dead&&Math.hypot(e.pos.x-player.pos.x,e.pos.z-player.pos.z)<=e.range+0.9)hurtPlayer(e.dmg);
   else{const u2=units.find(u=>!u.dead&&Math.hypot(e.pos.x-u.pos.x,e.pos.z-u.pos.z)<=e.range+0.9);if(u2)damageUnit(u2,e.dmg);}}}
 }else{
  e.wanderT-=dt;if(e.wanderT<=0){e.wanderT=2.5+Math.random()*3;e.wx=e.hx+rnd(-9,9);e.wz=e.hz+rnd(-9,9);}
  const dx2=e.wx-e.pos.x,dz2=e.wz-e.pos.z,d=Math.hypot(dx2,dz2);
  if(d>1){e.pos.x+=dx2/d*e.spd*0.45*dt;e.pos.z+=dz2/d*e.spd*0.45*dt;e.faceYaw=Math.atan2(-dx2/d,-dz2/d);walk=0.5;}}
 if(e.fighter){const d=Math.hypot(e.pos.x-ARENA.x,e.pos.z-ARENA.z);
  if(d>13){e.pos.x=ARENA.x+(e.pos.x-ARENA.x)/d*13;e.pos.z=ARENA.z+(e.pos.z-ARENA.z)/d*13;}}
 e.pos.y=terrainH(e.pos.x,e.pos.z);
 applyColliders(e.pos,0.4);
 e.g.position.copy(e.pos);e.g.rotation.y=e.faceYaw;
 if(e.parts.legs){const s=Math.sin(gameTime*9+e.pos.x)*walk*0.5;e.parts.legs.forEach((l,i)=>l.rotation.x=s*(i%2?-1:1));}
 else animateHumanoid(e.parts,walk,gameTime*1.3,e.winding?0.7:0,0);}
function updateUnit(u,dt,idx){
 if(u.dead)return;
 if(u.flashT>0){u.flashT-=dt;if(u.flashT<=0)u.clothMat.emissive.setHex(0x000000);}
 u.atkT-=dt;u.hurtT-=dt;
 let target=null,td=1e9;
 for(const e of enemies){if(e.dead)continue;const d=Math.hypot(e.pos.x-u.pos.x,e.pos.z-u.pos.z);
  if(d<22&&d<td){td=d;target=e;}}
 let walk=0;
 if(target){
  const dx2=target.pos.x-u.pos.x,dz2=target.pos.z-u.pos.z,d=Math.hypot(dx2,dz2)||1;
  const nxd=dx2/d,nzd=dz2/d;
  const want=u.ranged?(d>11?1:d<6?-1:0):(d>u.range?1:0);
  u.pos.x+=nxd*u.spd*want*dt;u.pos.z+=nzd*u.spd*want*dt;walk=Math.abs(want);
  u.faceYaw=Math.atan2(-nxd,-nzd);
  if(u.atkT<=0&&d<=(u.ranged?14:u.range+0.4)){
   u.atkT=UNITS_DEF[u.utype].atkCd;
   if(u.ranged)shootArrow(u.pos.x,u.pos.y+1.4,u.pos.z,new THREE.Vector3(nxd,0.1+td*0.025,nzd),false,u.dmg);
   else damageEnemy(target,u.dmg,nxd,nzd);}
 }else{
  const offAng=idx*2.4+0.8,offX=Math.sin(offAng),offZ=Math.cos(offAng);
  const bx=player.pos.x+Math.sin(camYaw)*2.6+offX*1.9,bz=player.pos.z+Math.cos(camYaw)*2.6+offZ*1.9;
  const dx2=bx-u.pos.x,dz2=bz-u.pos.z,d=Math.hypot(dx2,dz2);
  if(d>1.4){u.pos.x+=dx2/d*u.spd*dt;u.pos.z+=dz2/d*u.spd*dt;u.faceYaw=Math.atan2(-dx2/d,-dz2/d);walk=1;}
  if(u.hurtT<=0)u.hp=Math.min(u.maxhp,u.hp+2.5*dt);}
 u.pos.y=terrainH(u.pos.x,u.pos.z);
 applyColliders(u.pos,0.45);
 u.g.position.copy(u.pos);u.g.rotation.y=u.faceYaw;
 if(walk>0)u.walkT+=u.spd*dt*1.3;
 animateHumanoid(u.parts,clamp01(walk),u.walkT,0,0);}
function updateNpc(n,dt){
 if(n.ttl!==null){n.ttl-=dt;if(n.ttl<=0){scene.remove(n.g);scene.remove(n.label);if(n.icon)scene.remove(n.icon);return;}}
 n.wanderT-=dt;
 if(n.wanderT<=0){n.wanderT=3+Math.random()*4;n.wx=n.homeX+rnd(-7,7);n.wz=n.homeZ+rnd(-7,7);}
 const dx2=n.wx-n.g.position.x,dz2=n.wz-n.g.position.z,d=Math.hypot(dx2,dz2);
 let walk=0;
 if(d>1){const sp=n.id==='prisoner'&&prisoner.state==='follow'?0:2.2;
  n.g.position.x+=dx2/d*sp*dt;n.g.position.z+=dz2/d*sp*dt;n.faceYaw=Math.atan2(-dx2/d,-dz2/d);walk=1;}
 if(n.id==='prisoner'&&prisoner.state==='follow'){
  const dp=Math.hypot(player.pos.x-n.g.position.x,player.pos.z-n.g.position.z);
  if(dp>4){const dx3=player.pos.x-n.g.position.x,dz3=player.pos.z-n.g.position.z,d3=Math.hypot(dx3,dz3)||1;
   n.g.position.x+=dx3/d3*6*dt;n.g.position.z+=dz3/d3*6*dt;n.faceYaw=Math.atan2(-dx3/d3,-dz3/d3);walk=1;}
  if(Math.hypot(n.g.position.x-VILLAGE.x,n.g.position.z-VILLAGE.z)<12){
   n.state='delivered';notify('🏠 Ben is home safe!');sfx.quest();
   const q=quests.find(q=>q.type==='rescue'&&q.state==='active');if(q){q.have=1;checkQuest(q);}
   gold+=30;notify('🎁 Ben pays you 30 gold');}
 }
 n.g.position.y=terrainH(n.g.position.x,n.g.position.z);
 n.g.rotation.y=n.faceYaw;n.label.position.set(n.g.position.x,n.g.position.y+2.6,n.g.position.z);
 if(walk)n.walkT+=dt*2.2;animateHumanoid(n.parts,clamp01(walk),n.walkT,0,0);
 // quest icon
 if(n.id in giverQuests){const gq=giverQuests[n.id];let ch=null;
  if(gq){const q=quests.find(q=>q.id===gq);if(q&&q.state==='ready')ch='?';}
  else ch='!';
  if(ch){if(!n.icon){n.icon=new THREE.Sprite(new THREE.SpriteMaterial({map:iconTex(ch),transparent:true,depthTest:false}));n.icon.scale.set(0.85,0.85,1);n.icon.renderOrder=7;scene.add(n.icon);}
   else if(n.icon.material.map!==iconTex(ch))n.icon.material.map=iconTex(ch);
   n.icon.visible=true;n.icon.position.set(n.g.position.x,n.g.position.y+3.1,n.g.position.z);}
  else if(n.icon)n.icon.visible=false;}
 else if(n.icon)n.icon.visible=false;}
function updateSpawners(dt){
 for(const s of SPAWNERS){if(s.off&&s.off())continue;
  s.t-=dt;if(s.t>0)continue;s.t=6+Math.random()*8;
  const cnt=enemies.filter(e=>e.zone===s.id&&!e.dead).length;
  if(cnt<s.max&&enemies.filter(e=>!e.dead).length<12){
   const type=pick(s.types);const a=Math.random()*Math.PI*2,d=Math.random()*s.r*0.6;
   spawnEnemy(type,s.x+Math.cos(a)*d,s.z+Math.sin(a)*d,s.id);}}}
function updateEvents(dt){
 eventT-=dt;if(eventT>0)return;eventT=45+Math.random()*45;
 const roll=Math.random();
 if(roll<0.35){const a=Math.random()*Math.PI*2,d=15;
  for(let i=0;i<3;i++)spawnEnemy('wolf',player.pos.x+Math.cos(a+i)*d,player.pos.z+Math.sin(a+i)*d,'ambush');
  notify('🐺 A wolf pack ambushes you!');}
 else if(roll<0.55){const a=Math.random()*Math.PI*2;
  spawnEnemy('raider',player.pos.x+Math.cos(a)*14,player.pos.z+Math.sin(a)*14,'ambush');
  spawnEnemy('bandit',player.pos.x+Math.cos(a+2)*14,player.pos.z+Math.sin(a+2)*14,'ambush');
  notify('⚔️ Bandits attack!');}
 else if(roll<0.75){const a=Math.random()*Math.PI*2;
  const n=makeNPC('caravan',player.pos.x+Math.cos(a)*10,player.pos.z+Math.sin(a)*10,0x9a7a2a,'Caravan Trader');n.ttl=70;
  notify('🧳 A traveling merchant caravan appeared!');}}
/* ================= markers / interact ================= */
const markerGroup=new THREE.Group();
function updateMarkers(dt){
 while(markerGroup.children.length)markerGroup.remove(markerGroup.children[0]);
 for(const q of quests){if(q.state!=='active')continue;
  let pos=null;
  if(q.type==='scout')pos=q.pos;
  else if(q.type==='rescue')pos=[CAGE.x+0.5,CAGE.z+0.5];
  else if(q.type==='deliver')pos=[-46,30];
  if(!pos)continue;
  const h=terrainH(pos[0],pos[1]);
  const mat=new THREE.MeshBasicMaterial({color:0xffd23e,transparent:true,opacity:0.4+Math.sin(gameTime*5)*0.15,depthWrite:false});
  const col=new THREE.Mesh(new THREE.CylinderGeometry(0.4,0.5,9,6),mat);
  col.position.set(pos[0],h+4.5,pos[1]);markerGroup.add(col);
  const tip=new THREE.Sprite(new THREE.SpriteMaterial({map:iconTex('!'),transparent:true,depthTest:false}));
  tip.scale.set(1.4,1.4,1);tip.position.set(pos[0],h+9.5,pos[1]);markerGroup.add(tip);}}
function interactables(){
 const list=[];
 for(const n of npcs){if(n.ttl!==null&&n.ttl<=0)continue;if(n.id==='prisoner'&&prisoner.state==='delivered')continue;
  list.push({id:n.id,label:n.name,x:n.g.position.x,z:n.g.position.z});}
 const bandits=enemies.filter(e=>!e.dead&&Math.hypot(e.pos.x-HIDEOUT.x,e.pos.z-HIDEOUT.z)<30).length;
 if(!hideoutCleared&&bandits===0)list.push({id:'capture',label:'🏰 Capture Hideout',x:HIDEOUT.x,z:HIDEOUT.z});
 return list;}
function currentInteract(){
 let best=null,bd=3.4;
 for(const it of interactables()){const d=Math.hypot(player.pos.x-it.x,player.pos.z-it.z);
  if(d<bd){bd=d;best=it;}}
 return best;}
function doInteract(){
 if(gamePaused||player.dead)return;
 const it=currentInteract();if(!it)return;
 if(it.id==='capture')showPanel('<h2>🏰 Hideout</h2><p>The bandit camp is empty. Claim it for the Kingdom?</p><button class="btn green" onclick="captureHideout()">🏳 Capture (+150g)</button><button class="btn gray" onclick="leavePanel()">Close</button>');
 else talkTo(it.id);}
function updateInteractHint(){
 const it=currentInteract();const el=document.getElementById('interact');
 if(it&&!gamePaused){el.style.display='block';el.textContent='✋ '+it.label;}
 else el.style.display='none';}
/* ================= sky / minimap / hud ================= */
const dayC=new THREE.Color(0x87c5f0),nightC=new THREE.Color(0x0b1226),duskC=new THREE.Color(0xff9a5f);
function updateSky(){
 const elev=Math.sin(dayT/DAYLEN*Math.PI*2);
 let t=clamp01(elev*2.4+0.55);
 const c=dayC.clone().lerp(nightC,1-t);
 if(elev>-0.25&&elev<0.45){const o=1-Math.abs(elev-0.08)/0.33;c.lerp(duskC,Math.max(0,o)*0.6);}
 scene.background=c;scene.fog.color.copy(c);
 sun.intensity=clamp(elev*2.0,0.02,1.4);
 hemi.intensity=0.22+0.6*clamp01(elev*1.6);
 playerLight.intensity=Math.max(0,1-elev*2.5)*1.25;
 stars.material.opacity=clamp01(0.35-elev*1.2);
 stars.position.set(player.pos.x,0,player.pos.z);
 sun.position.set(player.pos.x+Math.sin(dayT*0.02)*90,player.pos.y+40+elev*55,player.pos.z+Math.cos(dayT*0.02)*90);
 sun.target.position.copy(player.pos);sun.target.updateMatrixWorld();
 cloudMat.color.setRGB(0.35+0.65*t,0.35+0.65*t,0.4+0.6*t);}
function updateHUD(){
 document.getElementById('hpFill').style.width=clamp(hp/maxhp*100,0,100)+'%';
 document.getElementById('stFill').style.width=clamp(stamina,0,100)+'%';
 document.getElementById('goldT').textContent='💰 '+gold;
 document.getElementById('lvT').textContent='Lv '+level+' ⭐'+xp+'/'+xpNeed;
 document.getElementById('ammoT').textContent='🏹 '+items.arrow;
 document.getElementById('potT').textContent='🧪 '+items.potion;}
const miniCtx=document.getElementById('mini').getContext('2d');
function drawMini(){
 const c=miniCtx,S=118;c.fillStyle='#0e1e12';c.fillRect(0,0,S,S);
 const m=(v)=>((v+170)/340)*S;
 c.fillStyle='rgba(90,110,60,.5)';
 for(const f of FLATS){c.beginPath();c.arc(m(f.x),m(f.z),Math.max(2,f.r/340*S),0,7);c.fill();}
 c.fillStyle='#3d6fae';c.beginPath();c.arc(m(20),m(10),10,0,7);c.fill();
 if(player&&!player.dead){
  c.save();c.translate(m(player.pos.x),m(player.pos.z));c.rotate(player.faceYaw+Math.PI/2);
  c.fillStyle='#fff';c.beginPath();c.moveTo(0,-4);c.lineTo(3,3);c.lineTo(-3,3);c.fill();c.restore();}
 for(const n of npcs){c.fillStyle='#6f6';c.fillRect(m(n.g.position.x)-1,m(n.g.position.z)-1,2,2);}
 for(const u of units){if(u.dead)continue;c.fillStyle='#4df';c.fillRect(m(u.pos.x)-1,m(u.pos.z)-1,2,2);}
 for(const e of enemies){if(e.dead)continue;c.fillStyle='#f44';c.beginPath();c.arc(m(e.pos.x),m(e.pos.z),2,0,7);c.fill();}
 for(const q of quests){if(q.state!=='active')continue;
  let pos=null;if(q.type==='scout')pos=q.pos;else if(q.type==='rescue')pos=[CAGE.x+0.5,CAGE.z+0.5];else if(q.type==='deliver')pos=[-46,30];
  if(pos){c.fillStyle='#ffd23e';c.beginPath();c.arc(m(pos[0]),m(pos[1]),2.6+Math.sin(gameTime*5)*0.8,0,7);c.fill();}}
 c.strokeStyle='rgba(255,255,255,.25)';c.strokeRect(0.5,0.5,S-1,S-1);}
function notify(msg){
 const el=document.createElement('div');el.className='nt';el.textContent=msg;
 document.getElementById('notify').appendChild(el);
 while(document.getElementById('notify').children.length>4)document.getElementById('notify').firstChild.remove();
 setTimeout(()=>el.remove(),3400);}
/* ================= save ================= */
function serialize(){
 return {v:1,bg:playerBackground,gold,xp,level,hp,maxhp,items,equip,reps,
  px:player.pos.x,pz:player.pos.z,fy:player.faceYaw,cy:camYawT,cp:camPitchT,cd:camDistT,
  quests:quests.map(q=>({id:q.id,giver:q.giver,type:q.type,state:q.state,have:q.have,need:q.need,rewardGold:q.rewardGold,rewardXp:q.rewardXp,target:q.target,item:q.item,pos:q.pos,base:q.base,title:q.title,desc:q.desc})),
  gq:giverQuests,hideoutCleared,tourneyWins,prisonerFreed,prisonerState:prisoner?prisoner.state:'idle',
  dayT,gameTime,army:units.filter(u=>!u.dead).map(u=>({type:u.utype,hp:u.hp})),
  herbs:herbs.map(h=>h.taken),coins:coins.map(c=>c.taken),
  calradia:(typeof Calradia!=='undefined')?{gold:Calradia.gold,army:{...Calradia.army},food:Calradia.food,morale:Calradia.morale,horse:Calradia.horse,loot:Calradia.loot,letter:Calradia.letter,
   lordsLeft:(Calradia.lords||[]).map(l=>l.name).filter(n=>n&&n!=='Bandit Gang'),
   px:Calradia.pos?Calradia.pos.x:null,pz:Calradia.pos?Calradia.pos.z:null}:null};}
function saveGame(){
 if(!started)return;
 try{MegaSave.set('warband',serialize());}catch(e){}
 saveT=0;}
function hasSave(){try{return!!MegaSave.get('warband');}catch(e){return false;}}
function applySave(d){
 playerBackground=d.bg||'wanderer';
 gold=d.gold||0;xp=d.xp||0;level=d.level||1;maxhp=d.maxhp||100;hp=d.hp||maxhp;xpNeed=level*100;
 Object.assign(items,{arrow:15,potion:2,bread:2,herb:0,pelt:0,knife:0,bone:0},d.items);
 Object.assign(equip,{sword:1,bow:1,armor:1},d.equip);
 Object.assign(reps,{king:0,vill:10,merc:0,bandit:-10},d.reps);
 player.pos.set(d.px||VILLAGE.x,0,d.pz||VILLAGE.z);player.pos.y=terrainH(player.pos.x,player.pos.z);
 player.faceYaw=d.fy||0;camYawT=d.cy||0;camPitchT=d.cp||0.78;camDistT=d.cd||10;camYaw=camYawT;camPitch=camPitchT;camDist=camDistT;
 hideoutCleared=!!d.hideoutCleared;tourneyWins=d.tourneyWins||0;prisonerFreed=!!d.prisonerFreed;
 dayT=d.dayT||0.2*DAYLEN;gameTime=d.gameTime||0;
 for(const e of enemies){e.dead=true;scene.remove(e.g);}
 for(const u of units){u.dead=true;scene.remove(u.g);}units=[];
 quests=(d.quests||[]).map(q=>({...q}));giverQuests=d.gq||{};qid=quests.length?Math.max(...quests.map(q=>q.id))+1:1;
 (d.army||[]).forEach(a=>{const u=makeUnit(a.type);u.hp=a.hp;u.pos.set(player.pos.x+rnd(-2,2),0,player.pos.z+rnd(-2,2));u.pos.y=terrainH(u.pos.x,u.pos.z);});
 (d.herbs||[]).forEach((t,i)=>{if(herbs[i]&&t){herbs[i].taken=true;hideInst(herbMesh,i);}});
 (d.coins||[]).forEach((t,i)=>{if(coins[i]&&t){coins[i].taken=true;hideInst(coinMesh,i);}});
 if(prisoner){
  if(prisonerFreed&&d.prisonerState==='follow'){prisoner.state='follow';prisoner.g.position.set(player.pos.x+1,terrainH(player.pos.x,player.pos.z),player.pos.z);}
  else if(prisonerFreed){prisoner.state='delivered';prisoner.g.position.set(VILLAGE.x+3,terrainH(VILLAGE.x+3,VILLAGE.z),VILLAGE.z);}
  else resetPrisoner();}
 if(d.calradia)window.__calradiaSavedState=d.calradia;
 refreshQuestsUI();updateHUD();
 colliders.find(c=>c.x===ARENA.x&&c.z===ARENA.z).gapHalf=0.35;}
function newGame(bg){
 playerBackground=bg||playerBackground||'wanderer';
 gold=80;xp=0;level=1;maxhp=100;hp=100;stamina=100;xpNeed=100;
 items={arrow:15,potion:2,bread:2,herb:0,pelt:0,knife:0,bone:0};
 equip={sword:1,bow:1,armor:1};reps={king:0,vill:10,merc:0,bandit:-10};
 if(playerBackground==='villager'){reps.vill+=15;items.bread+=3;}
 else if(playerBackground==='mercenary'){gold+=40;equip.sword=2;reps.king+=5;}
 else if(playerBackground==='hunter'){items.arrow+=15;equip.bow=2;}
 else if(playerBackground==='noble'){gold+=100;equip.armor=2;reps.king+=10;reps.vill-=5;}
 hideoutCleared=false;tourneyWins=0;prisonerFreed=false;tourney=null;window.__calradiaSavedState=null;
 for(const e of enemies){e.dead=true;scene.remove(e.g);}enemies=[];
 for(const u of units){u.dead=true;scene.remove(u.g);}units=[];
 for(const s of shots)scene.remove(s.m);shots=[];
 quests=[];giverQuests={};qid=1;
 {const _ek=(window.__wbEntryKind==='city')?CASTLE:VILLAGE;player.pos.set(_ek.x,0,_ek.z);player.pos.y=terrainH(_ek.x,_ek.z);}
 player.dead=false;player.g.visible=true;player.faceYaw=Math.PI;
 dayT=0.2*DAYLEN;gameTime=0;eventT=45;saveT=0;
 if(prisoner)resetPrisoner();
 herbs.forEach(h=>{h.taken=false;});coins.forEach(c=>{c.taken=false;});
 for(let i=0;i<herbs.length;i++){const h=herbs[i];placeInst(herbMesh,i,h.x,terrainH(h.x,h.z)+0.25,h.z,0,1);}
 herbMesh.instanceMatrix.needsUpdate=true;
 for(let i=0;i<coins.length;i++){const c=coins[i];placeInst(coinMesh,i,c.x,terrainH(c.x,c.z)+0.25,c.z,0,1);}
 coinMesh.instanceMatrix.needsUpdate=true;
 spawnEnemy('bandit',HIDEOUT.x+3,HIDEOUT.z+2,'hideout');spawnEnemy('banditArcher',HIDEOUT.x-3,HIDEOUT.z-2,'hideout');
 spawnEnemy('wolf',95,-73,'wolves');spawnEnemy('wolf',97,-78,'wolves');
 spawnEnemy('skeleton',-8,76,'crypt');spawnEnemy('skeleton',-12,73,'crypt');
 document.getElementById('title').style.display='none';document.getElementById('wbDeath').style.display='none';
 gamePaused=false;started=true;refreshQuestsUI();updateHUD();
 notify('⚔️ A new adventure begins!');saveGame();}
function loadGame(){
 try{const d=MegaSave.get('warband');if(d&&d.v===1){applySave(d);
  document.getElementById('title').style.display='none';document.getElementById('wbDeath').style.display='none';
  gamePaused=false;started=true;notify('💾 Game loaded. Welcome back!');return;}}catch(e){}
 showCharCreate();}
/* ================= main loop ================= */
function update(dt){
 gameTime+=dt;dayT+=dt;if(dayT>DAYLEN)dayT-=DAYLEN;saveT+=dt;
 if(saveT>90){saveT=0;if(started){saveGame();}}
 updatePlayer(dt);
 updateCamera(dt);
 for(const e of enemies)updateEnemy(e,dt);
 enemies=enemies.filter(e=>!e.dead);
 units.forEach((u,i)=>updateUnit(u,dt,i));
 units=units.filter(u=>!u.dead);
 npcs.forEach(n=>updateNpc(n,dt));
 npcs=npcs.filter(n=>!(n.ttl!==null&&n.ttl<=0));
 updateShots(dt);updateParticles(dt);updateTexts(dt);updateCombo(dt);
 updateTourney(dt);updateSpawners(dt);updateEvents(dt);
 updateMarkers(dt);updateInteractHint();updateHUD();
 for(const f of fires){const b=f.base||1;f.m.scale.setScalar(b*(0.85+Math.sin(gameTime*19+f.m.position.x)*0.18));}
 for(const cl of clouds){cl.m.position.x+=cl.v*dt;if(cl.m.position.x>175)cl.m.position.x=-175;}}
function render(){
 updateSky();
 drawMini();
 renderer.render(scene,camera);
 if(gamePaused&&!started){camYaw+=0.003;camera.position.set(50+Math.sin(camYaw)*25,30+Math.sin(camYaw*0.5)*6,Math.cos(camYaw)*25);
  camera.lookAt(20,6,-30);}}
function loop(){
 if(!window.__wbActive)return; // stop the RAF chain entirely when warband is closed
 requestAnimationFrame(loop);
 const dt=Math.min(clock.getDelta(),0.05);
 if(!gamePaused)update(dt);
 else{updateSky();drawMini();renderer.render(scene,camera);}
 wbBattleTick();
 if(!gamePaused)render();}
/* ================= rooms you walk into: tavern, the castle's great hall, a village house ================= */
const INT={cur:null,rooms:{},ret:null,savedDist:10,bg:new THREE.Color(0x140d08)};
const IBASE={tavern:{x:-150,z:-150},hall:{x:-150,z:-105},house:{x:-105,z:-150}},IY=-40; // rooms sit under the ground (the land is not drawn from below), inside the world's bounds
function wbFire(g,x,y,z,s){const fl=cone(.38*s,.9*s,7,new THREE.MeshLambertMaterial({color:0xff8a22,emissive:0xff5a00}),x,y,z,null,g);fl.castShadow=false;fires.push({m:fl,base:1});
 const fl2=cone(.22*s,.6*s,6,new THREE.MeshLambertMaterial({color:0xffe07a,emissive:0xffb020}),x+.05,y-.05,z,null,g);fl2.castShadow=false;fires.push({m:fl2,base:1});return fl}
function wbSeat(g,x,z,cloth,sitAt){const h=humanoid({cloth,legs:0x3a2f28,skin:pick([0xe8b98a,0xc99a6e,0xf0c8a0])});h.g.position.set(x,-.35,z);h.g.rotation.y=sitAt;
 h.parts.legL.rotation.x=-1.4;h.parts.legR.rotation.x=-1.4;h.parts.armR.rotation.x=-.9;g.add(h.g);return h}
function wbRoom(kind){if(INT.rooms[kind])return INT.rooms[kind];const b=IBASE[kind];const g=new THREE.Group();g.position.set(b.x,IY,b.z);scene.add(g);
 const W=kind==='hall'?16:kind==='tavern'?14:8,D=kind==='hall'?22:kind==='tavern'?11:7,H=kind==='hall'?7:3.6;
 const floor=new THREE.Mesh(new THREE.PlaneGeometry(W,D),new THREE.MeshLambertMaterial({map:wbTexR(kind==='hall'?'stone':'wood',W,D)}));floor.rotation.x=-Math.PI/2;floor.receiveShadow=true;g.add(floor);
 const ceil=new THREE.Mesh(new THREE.PlaneGeometry(W,D),new THREE.MeshLambertMaterial({map:wbTexR('wood',W,D),color:0x8a7a68}));ceil.rotation.x=Math.PI/2;ceil.position.y=H;g.add(ceil);
 const wm=kind==='hall'?mStone:mWall;
 box(W,H,.3,wm,0,H/2,-D/2,0,g);box(W,H,.3,wm,0,H/2,D/2,0,g);box(.3,H,D,wm,-W/2,H/2,0,0,g);box(.3,H,D,wm,W/2,H/2,0,0,g);
 if(kind!=='hall'){box(W-.4,1,.12,mWood,0,.5,-D/2+.2,0,g);box(W-.4,1,.12,mWood,0,.5,D/2-.2,0,g);box(.12,1,D-.4,mWood,-W/2+.2,.5,0,0,g);box(.12,1,D-.4,mWood,W/2-.2,.5,0,0,g)}
 for(let z=-D/2+1.5;z<D/2;z+=2.5)box(W-.3,.3,.3,mWood,0,H-.15,z,0,g);
 box(1.3,2.3,.14,mWood,0,1.15,D/2-.2,0,g);
 const lights=[],its=[],cols=[];const L=(c,i,dist,x,y,z)=>{const l=new THREE.PointLight(c,0,dist,1.6);l.position.set(x,y,z);l.userData.i=i;g.add(l);lights.push(l);return l};
 const IT=(id,label,x,z)=>its.push({id,label,x:b.x+x,z:b.z+z});
 const COL=(x,z,r)=>cols.push({x:b.x+x,z:b.z+z,r});
 // fireplace on the right wall
 const fx=W/2-.55;box(1,H*.75,2.8,mStone,fx,H*.375,kind==='hall'?-4:-1,0,g);box(1.02,1.2,1.5,mDark,fx-.02,.6,kind==='hall'?-4:-1,0,g);
 wbFire(g,fx-.35,.5,kind==='hall'?-4:-1,1.2);L(0xff8a3a,1.7,kind==='hall'?16:12,fx-1.2,1.2,kind==='hall'?-4:-1);COL(fx,kind==='hall'?-4:-1,1.4);
 if(kind==='tavern'){
  // the bar along the back wall, shelves of bottles, barrels
  box(6,1.1,.8,mWood,-2.5,.55,-D/2+2.2,0,g);box(6.3,.12,1.05,mWood,-2.5,1.15,-D/2+2.2,0,g);COL(-4.2,-D/2+2.2,.9);COL(-2.5,-D/2+2.2,.9);COL(-.8,-D/2+2.2,.9);
  for(let s=0;s<3;s++){box(5.5,.08,.35,mWood,-2.5,1.4+s*.6,-D/2+.35,0,g);for(let k=0;k<9;k++){const bt=cyl(.06,.06,.3,6,new THREE.MeshLambertMaterial({color:pick([0x2e6b2e,0x6a2a1a,0x8a6a2a,0x3a4a8a]),emissive:0x111111}),-4.9+k*.6+Math.random()*.2,1.6+s*.6,-D/2+.35,g);bt.castShadow=false}}
  for(const p of[[-W/2+.8,-D/2+.8],[-W/2+.8,-D/2+1.9],[-W/2+1.9,-D/2+.8]]){cyl(.45,.45,1,10,mWood,p[0],.5,p[1],g);COL(p[0],p[1],.5)}
  const keep=humanoid({cloth:0x7a3a20,legs:0x3a2f28});keep.g.position.set(-2.5,0,-D/2+1.2);g.add(keep.g);
  IT('in_bar','🍺 Barkeep',-2.5,-D/2+3);
  // round tables with stools, mugs and patrons
  const tabs=[[-3.5,1],[1.5,-.5],[1,3],[-4,3.6]];
  tabs.forEach((t,i)=>{cyl(.9,.9,.08,14,mWood,t[0],.8,t[1],g);cyl(.1,.14,.8,8,mWood,t[0],.4,t[1],g);COL(t[0],t[1],1.05);
   for(let k=0;k<3;k++){const a=k/3*6.28+i,sx=t[0]+Math.cos(a)*1.35,sz=t[1]+Math.sin(a)*1.35;cyl(.28,.28,.06,10,mWood,sx,.5,sz,g);cyl(.05,.05,.5,6,mWood,sx,.25,sz,g);
    if((i+k)%2===0)wbSeat(g,sx,sz,pick([0x2f5a8a,0x6a5a2a,0x3a6a3a,0x7a2a4a]),Math.atan2(t[0]-sx,t[1]-sz)+Math.PI)}
   cyl(.08,.07,.16,8,new THREE.MeshLambertMaterial({color:0xc8a060}),t[0]+.2,.92,t[1],g)});
  IT('in_dice','🎲 Dice',1.5,-.5+1.4);IT('in_fire','🔥 Rest by the fire',fx-1.5,-1);
  // lanterns hanging from the beams
  for(const p of[[-3,0],[2,2]]){cyl(.02,.02,.8,4,mWood,p[0],H-.6,p[1],g);const ln=mesh(sphGeo,new THREE.MeshLambertMaterial({color:0xffd97a,emissive:0xffa030}),p[0],H-1.1,p[1]);ln.scale.setScalar(.35);ln.castShadow=false;g.add(ln);L(0xffc070,.9,9,p[0],H-1.2,p[1])}
  // the sign
 }else if(kind==='hall'){
  // pillars, banners, the long table and the throne
  for(const sx of[-1,1])for(let z=-8;z<=6;z+=4.5){cyl(.45,.5,H,10,mStoneD,sx*5.2,H/2,z,g);COL(sx*5.2,z,.6);
   const ban=new THREE.Mesh(new THREE.PlaneGeometry(1,2.4),new THREE.MeshLambertMaterial({color:0x9a1f1f,side:THREE.DoubleSide}));ban.position.set(sx*(W/2-.2),H-2,z+2.2);ban.rotation.y=sx>0?-Math.PI/2:Math.PI/2;g.add(ban)}
  box(2,.12,10,mWood,0,.9,0,0,g);for(const sx of[-.8,.8])for(const sz of[-4.5,4.5])box(.15,.9,.15,mWood,sx,.45,sz,0,g);COL(0,-3,1.3);COL(0,0,1.3);COL(0,3,1.3);
  for(let z=-4;z<=4;z+=2){box(.5,.45,.5,mWood,-1.6,.22,z,0,g);box(.5,.45,.5,mWood,1.6,.22,z,0,g)}
  box(4,.5,3,mStone,0,.25,-D/2+2,0,g);box(1.4,2.4,.3,mWood,0,1.7,-D/2+1.2,0,g);box(1.4,.2,1.1,new THREE.MeshLambertMaterial({color:0x8a1a1a}),0,.95,-D/2+1.6,0,g);
  const lord=humanoid({cloth:0x5a1a6a,legs:0x2a2a2a,helmet:false});lord.g.position.set(0,.5,-D/2+2.6);g.add(lord.g);COL(0,-D/2+2,2);
  IT('in_lord','👑 Lord',0,-D/2+4.3);IT('in_arms','⚔ Armoury',-W/2+1.4,3);
  box(.3,2,2.4,mWood,-W/2+.4,1,3,0,g);for(let k=0;k<4;k++){const sw=box(.08,1.5,.12,new THREE.MeshLambertMaterial({color:0xc8ccd4}),-W/2+.6,1.2,2.1+k*.6,0,g);sw.rotation.z=.08}
  for(const p of[[0,-5],[0,3]]){const ch=cyl(1.2,1.2,.12,12,mWood,p[0],H-1.5,p[1],g);for(let k=0;k<6;k++){const a=k/6*6.28;const c=cyl(.05,.05,.25,5,new THREE.MeshLambertMaterial({color:0xfff2d0,emissive:0xffc060}),p[0]+Math.cos(a)*1.1,H-1.3,p[1]+Math.sin(a)*1.1,g);c.castShadow=false}L(0xffd090,1.2,16,p[0],H-1.8,p[1])}
 }else{
  // a home: bed, chest, table, a pot on the hearth
  box(1.6,.45,2.4,mWood,-W/2+1.1,.22,-D/2+1.5,0,g);box(1.4,.18,2.1,new THREE.MeshLambertMaterial({color:0xd8d0c0}),-W/2+1.1,.53,-D/2+1.6,0,g);box(1.4,.25,.5,new THREE.MeshLambertMaterial({color:0x8a3a3a}),-W/2+1.1,.62,-D/2+.7,0,g);COL(-W/2+1.1,-D/2+1.5,1.3);
  box(1,.6,.6,mWood,W/2-1.6,.3,-D/2+.6,0,g);box(1.05,.08,.65,mWood,W/2-1.6,.62,-D/2+.6,0,g);COL(W/2-1.6,-D/2+.6,.7);
  box(1.6,.08,1,mWood,-.3,.8,1,0,g);for(const sx of[-.6,.6])for(const sz of[-.35,.35])box(.08,.8,.08,mWood,-.3+sx,.4,1+sz,0,g);COL(-.3,1,1);
  L(0xffc070,.8,8,0,H-.8,0);
  IT('in_bed','🛏 Sleep',-W/2+2.2,-D/2+1.5);IT('in_chest','📦 Chest',W/2-1.6,-D/2+1.4);
 }
 IT('in_exit','🚪 Leave',0,D/2-1);
 const R={kind,g,W,D,H,b,lights,its,cols,spawn:{x:b.x,z:b.z+D/2-1.8}};
 INT.rooms[kind]=R;return R}
function wbEnter(kind,ret){if(gamePaused||player.dead)return;const R=wbRoom(kind);INT.cur=R;INT.ret=ret;
 player.pos.x=R.spawn.x;player.pos.z=R.spawn.z;player.pos.y=IY;player.faceYaw=0;
 camYaw=camYawT=0;INT.savedDist=camDistT;camDistT=camDist=Math.min(camDistT,3.4);INT.savedPitch=camPitchT;camPitchT=camPitch=.3;
 R.lights.forEach(l=>{l.intensity=l.userData.i});
 for(const u of units){u.pos.x=R.spawn.x+rnd(-1,1);u.pos.z=R.spawn.z+rnd(-.5,.5);if(u.g)u.g.visible=false}
 sfx.pickup();notify(kind==='tavern'?'🍺 The Rusty Tankard':kind==='hall'?'🏰 The Great Hall':'🏠 Home')}
function wbLeave(){const R=INT.cur;if(!R)return;INT.cur=null;R.lights.forEach(l=>{l.intensity=0});const r=INT.ret;
 player.pos.x=r.x;player.pos.z=r.z;player.faceYaw=r.yaw+Math.PI;camYaw=camYawT=r.yaw+Math.PI;camDistT=INT.savedDist||10;camPitchT=INT.savedPitch||.78;
 for(const u of units){u.pos.x=r.x+rnd(-2,2);u.pos.z=r.z+rnd(-2,2);if(u.g)u.g.visible=true}
 sfx.pickup()}
let wbChestDay=-1,wbFireT=0;
function wbAct(id){const day=Math.floor(gameTime/DAYLEN);
 if(id==='in_exit'){wbLeave();return}
 if(id==='in_bar'){showPanel('<h2>🍺 The Rusty Tankard</h2><p>"What\'ll it be, traveller?"</p>'+
  '<button class="btn gold" onclick="wbDo(\'ale\')">🍺 Ale — 5g (+30 HP)</button><button class="btn gold" onclick="wbDo(\'stew\')">🍲 Stew — 12g (full HP)</button>'+
  '<button class="btn" onclick="wbDo(\'room\')">🛏 Rent a room — 20g (sleep till morning)</button><button class="btn" onclick="wbDo(\'rumor\')">👂 Hear a rumour — 3g</button><button class="btn gray" onclick="leavePanel()">Close</button>');return}
 if(id==='in_dice'){showPanel('<h2>🎲 Dice</h2><p>Roll against the old soldier. Win double your stake.</p><button class="btn gold" onclick="wbDo(\'dice10\')">Bet 10g</button><button class="btn gold" onclick="wbDo(\'dice50\')">Bet 50g</button><button class="btn gray" onclick="leavePanel()">Close</button>');return}
 if(id==='in_fire'){if(gameTime-wbFireT<30){notify('🔥 You are already warm');return}wbFireT=gameTime;hp=Math.min(maxhp,hp+maxhp*.35);stamina=100;notify('🔥 You rest by the fire');sfx.level();return}
 if(id==='in_bed'){hp=maxhp;stamina=100;dayT=DAYLEN*.27;gameTime+=DAYLEN*.4;notify('🛏 You wake at dawn, rested');sfx.level();try{saveGame()}catch(e){}return}
 if(id==='in_chest'){if(wbChestDay===day){notify('📦 Empty for today');return}wbChestDay=day;const g=5+Math.floor(Math.random()*16);gold+=g;if(Math.random()<.35){items.potion=(items.potion||0)+1;notify('📦 +'+g+'g and a potion')}else notify('📦 +'+g+'g');sfx.coin();return}
 if(id==='in_lord'){talkTo('steward');return}
 if(id==='in_arms'){openShop();return}}
window.wbDo=function(a){const pay=n=>{if(gold<n){notify('💰 Not enough gold');return false}gold-=n;sfx.coin();return true};
 if(a==='ale'&&pay(5)){hp=Math.min(maxhp,hp+30);notify('🍺 +30 HP')}
 else if(a==='stew'&&pay(12)){hp=maxhp;notify('🍲 Full health')}
 else if(a==='room'&&pay(20)){hp=maxhp;stamina=100;dayT=DAYLEN*.27;gameTime+=DAYLEN*.4;notify('🛏 You wake at dawn');try{saveGame()}catch(e){}}
 else if(a==='rumor'&&pay(3)){notify(pick(['👂 Bandits camp to the east, past the river.','👂 The arena pays well for a champion.','👂 The castle steward needs a strong arm.','👂 Wolves come out at night near the ruins.','👂 A merchant was robbed on the north road.']))}
 else if(a==='dice10'||a==='dice50'){const n=a==='dice10'?10:50;if(pay(n)){const me=1+Math.floor(Math.random()*6)+1+Math.floor(Math.random()*6),him=1+Math.floor(Math.random()*6)+1+Math.floor(Math.random()*6);
  if(me>him){gold+=n*2;notify('🎲 '+me+' vs '+him+' — you win '+(n*2)+'g')}else if(me===him){gold+=n;notify('🎲 '+me+' vs '+him+' — a draw')}else notify('🎲 '+me+' vs '+him+' — you lose')}}
 leavePanel();updateHUD()};
/* hooks: the room's floor and walls, a camera that stays inside, the room's own things to use */
{const _up=updatePlayer;updatePlayer=function(dt){_up(dt);const R=INT.cur;if(!R||!player)return;const p=player.pos,rr=player.radius||.4;
  p.y=IY;p.x=clamp(p.x,R.b.x-R.W/2+.5,R.b.x+R.W/2-.5);p.z=clamp(p.z,R.b.z-R.D/2+.5,R.b.z+R.D/2-.5);
  for(const c of R.cols){const dx=p.x-c.x,dz=p.z-c.z,d=Math.hypot(dx,dz),m=c.r+rr;if(d<m&&d>1e-4){p.x=c.x+dx/d*m;p.z=c.z+dz/d*m}}
  player.g.position.set(p.x,p.y,p.z)}}
{const _uc=updateCamera;updateCamera=function(dt){_uc(dt);const R=INT.cur;if(!R)return;const c=camera.position;
  c.x=clamp(c.x,R.b.x-R.W/2+.35,R.b.x+R.W/2-.35);c.z=clamp(c.z,R.b.z-R.D/2+.35,R.b.z+R.D/2-.35);c.y=clamp(c.y,IY+.6,IY+R.H-.3);
  camera.lookAt(player.pos.x,player.pos.y+1.4,player.pos.z)}}
{const _ue=updateEnemy;updateEnemy=function(e,dt){if(INT.cur)return;_ue(e,dt)}}
{const _uu=updateUnit;updateUnit=function(u,dt,i){if(INT.cur)return;_uu(u,dt,i)}}
{const _us=updateSky;updateSky=function(){_us();if(!INT.cur)return;scene.background=INT.bg;scene.fog.color.copy(INT.bg);sun.intensity=0;hemi.intensity=.3;playerLight.intensity=.5;stars.material.opacity=0}}
{const _ia=interactables;interactables=function(){if(INT.cur)return INT.cur.its.slice();const l=_ia();for(const d of WB_DOORS)l.push(d);return l}}
{const _di=doInteract;doInteract=function(){if(gamePaused||player.dead)return;const it=currentInteract();
  if(it&&it.id.indexOf('door_')===0){wbEnter(it.kind,{x:it.x,z:it.z,yaw:it.yaw});return}
  if(it&&it.id.indexOf('in_')===0){wbAct(it.id);return}
  _di()}}
{const _cs=checkSettlementEntry;checkSettlementEntry=function(){if(INT.cur)return;_cs()}}
/* ================= boot ================= */
let __wbBooted=false;
function boot(){
 if(__wbBooted){ // already built once: just resume the loop
  window.__wbActive=true;clock=new THREE.Clock();loop();return;
 }
 __wbBooted=true;window.__wbActive=true;
 init3D();bindCanvasEvents();buildWorld();initFx();createPlayer();createPickups();createNPCs();
 scene.add(markerGroup);
 dmgFlashEl=document.getElementById('fx');
 bindButtons();refreshQuestsUI();updateHUD();applyCosmetics();
 clock=new THREE.Clock();
 updateSky();
 // the "Realms of Factions" title splash now lives only on the app's very first launch screen —
 // entering this module (from the hub, or by walking into a village/city) always drops you straight into play.
 document.getElementById('title').style.display='none';
 if(hasSave())loadGame();else newGame(playerBackground);
 loop();
}
window.__wbStart=boot;
window.__wbPlace=function(x,z,msg){if(!player)return;if(INT.cur)wbLeave();if(settlementMenuOpen)exitSettlementMenu();
 x=clamp(x,-160,160);z=clamp(z,-160,160);player.pos.set(x,0,z);player.pos.y=terrainH(x,z);if(player.g)player.g.position.copy(player.pos);
 for(const u of units){u.pos.x=x+rnd(-2,2);u.pos.z=z+rnd(-2,2)}
 const T=WB_TOWNS.find(t=>Math.hypot(t.x-x,t.z-z)<20);if(T){camYaw=camYawT=Math.atan2(x-T.x,z-T.z)}
 inSettlement=null;if(msg)notify(msg)};
window.__wbStop=function(){window.__wbActive=false;};
/* a fight met on the campaign map is fought here, on foot: your soldiers beside you, the enemy army in front */
let WBB=null;
window.__wbBattle=function(foe,my,name,bandit){if(!player||!scene)return false;
 // the fight starts with the usual third-person camera behind the player: out of any interior, no half-zoomed or flat view left from before
 if(INT.cur)wbLeave();if(settlementMenuOpen)exitSettlementMenu();camYaw=camYawT=(player.faceYaw!=null?player.faceYaw:camYaw);camDist=camDistT=9;camPitch=camPitchT=.55;pointers.clear();pinch.d=0;
 for(const u of units){if(u.g)scene.remove(u.g)}units.length=0;
 const sp={inf:Math.min(my.inf||0,8),arc:Math.min(my.arc||0,5),kni:Math.min(my.kni||0,4)};
 for(let i=0;i<sp.inf;i++)makeUnit('militia');for(let i=0;i<sp.arc;i++)makeUnit('archer');for(let i=0;i<sp.kni;i++)makeUnit('knight');
 const a=camYaw+Math.PI,cx=player.pos.x+Math.sin(a)*20,cz=player.pos.z+Math.cos(a)*20,list=[];
 const add=(t,k)=>{const r=rnd(0,5),b=rnd(0,6.28),x=clamp(cx+Math.cos(b)*r,-158,158),z=clamp(cz+Math.sin(b)*r,-158,158);const e=spawnEnemy(t,x,z,'battle');e.aggro=true;e.agr=80;if(k){e.hp=e.maxhp=Math.round(e.maxhp*1.8);e.dmg=Math.round(e.dmg*1.4)}list.push(e)};
 for(let i=0;i<Math.min(foe.inf||0,10);i++)add(bandit?'bandit':'raider');
 for(let i=0;i<Math.min(foe.arc||0,6);i++)add(bandit?'banditArcher':'skeletonArcher');
 for(let i=0;i<Math.min(foe.kni||0,4);i++)add('raider',true);
 if(!list.length)add('bandit');
 WBB={list,sp,my:{inf:my.inf||0,arc:my.arc||0,kni:my.kni||0},t:0};notify('⚔ '+(name||''));return true};
function wbBattleTick(){if(!WBB)return;WBB.t++;if(WBB.t%15)return;
 const lost=player.dead,won=WBB.list.every(e=>e.dead);if(!lost&&!won)return;
 const alive=t=>units.filter(u=>!u.dead&&u.utype===t).length,B=WBB;WBB=null;
 const left={inf:B.my.inf-B.sp.inf+alive('militia'),arc:B.my.arc-B.sp.arc+alive('archer'),kni:B.my.kni-B.sp.kni+alive('knight')};
 for(const e of B.list)if(!e.dead){e.dead=true;scene.remove(e.g)}
 if(lost){const d=document.getElementById('wbDeath');if(d)d.style.display='none';gamePaused=false;player.dead=false;player.g.visible=true;hp=Math.max(1,Math.round(maxhp*.3));updateHUD()}
 setTimeout(()=>{if(window.__wbBattleEnd)window.__wbBattleEnd(won&&!lost,left)},won?1600:400)}
// expose functions referenced by inline onclick="" strings generated via innerHTML
window.acceptQuest=acceptQuest;window.buyCosmetic=buyCosmetic;window.buyItem=buyItem;
window.captureHideout=captureHideout;window.dismissUnit=dismissUnit;window.enterTourney=enterTourney;
window.freePrisoner=freePrisoner;window.leavePanel=leavePanel;window.openArmy=openArmy;
window.openCosmetics=openCosmetics;window.openHelp=openHelp;window.openMap=openMap;
window.openShop=openShop;window.recruit=recruit;window.respawn=respawn;
window.resumeGame=resumeGame;window.saveGame=saveGame;window.sellItem=sellItem;window.travelTo=travelTo;
window.exitSettlementMenu=exitSettlementMenu;window.leaveSettlementThen=leaveSettlementThen;

})();

