
/* ==================== BLADE ARENA ==================== */
window.__err=function(m){var e=document.getElementById('err');e.style.display='block';e.textContent+=m+"\n\n";};
window.onerror=function(msg,src,l,c){console.error(msg,src,l,c);window.__err("ERROR: "+msg+"\nline "+l+":"+c);};
function bootMsg(t){var b=document.getElementById('boot');if(b)b.textContent=t;}
window.__boot=function(){
"use strict";
try{
bootMsg('engine ok');
var IS_TOUCH=('ontouchstart' in window)||navigator.maxTouchPoints>0;
var LOW=IS_TOUCH||(navigator.hardwareConcurrency||4)<=4;
document.getElementById('helptext').innerHTML=IS_TOUCH
 ?"<b>LEFT STICK</b> Move<br><b>DRAG</b> Aim &amp; set cut line<br><b>SLASH &#9664; &#9654;</b> Cut from left / right<br><b>CHOP</b> Overhead cut<br><b>BLOCK</b> Hold to parry<br><b>JET</b> Jetpack<br><b>DASH</b> Dash<br><b>SWORD</b> Next weapon<br><b>THROW</b> Hurl your blade<br><b>CAM/WORLD/PIXEL</b> Options"
 :"<b>W A S D</b> Move<br><b>MOUSE</b> Aim &amp; set cut line<br><b>LEFT CLICK</b> Strike<br><b>Z / C / X</b> Cut left / right / down<br><b>RIGHT CLICK</b> Block<br><b>SPACE</b> Jetpack<br><b>SHIFT</b> Dash<br><b>1-9 / Q E</b> Weapons<br><b>T / MIDDLE</b> Throw weapon<br><b>V</b> 1st / 3rd person<br><b>G</b> World &middot; <b>P</b> Pixel<br><b>R</b> Restart<br><b>F1</b> Console";
document.getElementById('tiptext').textContent="Swing the mouse sideways and the blade sweeps sideways. The line on the crosshair is exactly where the edge travels — only the segment it crosses comes off. Cut an elbow and the forearm drops with the weapon still in it. Cut a knee and they hop. Cut the waist and they come apart in two.";
var canvas=document.getElementById('c');
var renderer=new THREE.WebGLRenderer({canvas:canvas,antialias:!LOW,powerPreference:'high-performance'});
renderer.setPixelRatio(Math.min(devicePixelRatio,LOW?1.3:2));
renderer.setSize(innerWidth,innerHeight);
renderer.shadowMap.enabled=!LOW;renderer.shadowMap.type=THREE.PCFSoftShadowMap;
renderer.autoClear=false;
var scene=new THREE.Scene();
var camera=new THREE.PerspectiveCamera(75,innerWidth/innerHeight,.03,400);
camera.rotation.order='YXZ';
var fpScene=new THREE.Scene();
var fpCam=new THREE.PerspectiveCamera(62,innerWidth/innerHeight,.008,10);
fpScene.add(new THREE.AmbientLight(0xffffff,.85));
var fk=new THREE.DirectionalLight(0xffffff,1);fk.position.set(1,2,2);fpScene.add(fk);
var pixLevels=[1,2,3],pixIdx=0,rt=null;
var quadScene=new THREE.Scene(),quadCam=new THREE.OrthographicCamera(-1,1,1,-1,0,1),quadMat=null;
function makeRT(){
 var d=pixLevels[pixIdx];
 if(rt)rt.dispose();
 rt=new THREE.WebGLRenderTarget(Math.max(200,Math.floor(innerWidth/d)),Math.max(150,Math.floor(innerHeight/d)),{minFilter:THREE.NearestFilter,magFilter:THREE.NearestFilter,format:THREE.RGBAFormat});
 rt.depthBuffer=true;
 if(!quadMat){quadMat=new THREE.MeshBasicMaterial({map:rt.texture,depthTest:false,depthWrite:false});
  quadScene.add(new THREE.Mesh(new THREE.PlaneGeometry(2,2),quadMat));}
 else quadMat.map=rt.texture;
}
makeRT();
function resize(){camera.aspect=innerWidth/innerHeight;camera.updateProjectionMatrix();fpCam.aspect=camera.aspect;fpCam.updateProjectionMatrix();renderer.setSize(innerWidth,innerHeight);makeRT();}
addEventListener('resize',resize);
addEventListener('orientationchange',function(){setTimeout(resize,250);});
var AC=null,noiseBuf=null,masterGain=null,jetSrc=null,jetGain=null,humOsc=null,humGain=null;
function initAudio(){
 if(AC)return;
 try{
  AC=new (window.AudioContext||window.webkitAudioContext)();
  masterGain=AC.createGain();masterGain.gain.value=.55;masterGain.connect(AC.destination);
  var len=AC.sampleRate*1.2,b=AC.createBuffer(1,len,AC.sampleRate),ch=b.getChannelData(0);
  for(var i=0;i<len;i++)ch[i]=Math.random()*2-1;
  noiseBuf=b;
 }catch(e){AC=null;}
}
function noise(dur,f0,f1,q,vol,type){
 if(!AC)return;
 var s=AC.createBufferSource();s.buffer=noiseBuf;s.loop=true;
 var f=AC.createBiquadFilter();f.type=type||'bandpass';f.Q.value=q||1.2;
 f.frequency.setValueAtTime(f0,AC.currentTime);
 f.frequency.exponentialRampToValueAtTime(Math.max(60,f1),AC.currentTime+dur);
 var g=AC.createGain();
 g.gain.setValueAtTime(0,AC.currentTime);
 g.gain.linearRampToValueAtTime(vol,AC.currentTime+dur*.12);
 g.gain.exponentialRampToValueAtTime(.001,AC.currentTime+dur);
 s.connect(f);f.connect(g);g.connect(masterGain);
 s.start();s.stop(AC.currentTime+dur+.02);
}
function tone(dur,f0,f1,vol,type){
 if(!AC)return;
 var o=AC.createOscillator();o.type=type||'sine';
 o.frequency.setValueAtTime(f0,AC.currentTime);
 o.frequency.exponentialRampToValueAtTime(Math.max(30,f1),AC.currentTime+dur);
 var g=AC.createGain();
 g.gain.setValueAtTime(0,AC.currentTime);
 g.gain.linearRampToValueAtTime(vol,AC.currentTime+.008);
 g.gain.exponentialRampToValueAtTime(.001,AC.currentTime+dur);
 o.connect(g);g.connect(masterGain);
 o.start();o.stop(AC.currentTime+dur+.02);
}
function sfxSwing(kind){if(kind==='smash')noise(.34,300,90,.8,.30,'lowpass');else if(kind==='thrust')noise(.16,1800,700,3,.20);else noise(.24,2600,500,2.2,.26);}
function sfxCut(kind){if(kind==='laser'){tone(.16,900,120,.30,'sawtooth');noise(.22,3200,600,2.5,.28);}else if(kind==='blood'){noise(.3,900,120,.9,.34,'lowpass');tone(.14,180,60,.22,'sine');}else{noise(.22,4200,900,3.5,.30);tone(.1,700,220,.16,'square');}}
function sfxClang(){noise(.18,5200,1600,6,.24);tone(.22,1400,600,.16,'square');}
function sfxKill(){tone(.5,150,40,.34,'sine');noise(.45,700,90,.8,.26,'lowpass');}
function sfxHurt(){tone(.35,220,60,.3,'sawtooth');noise(.3,1200,200,1,.26,'lowpass');}
function sfxPick(){tone(.16,600,1400,.18,'triangle');}
function sfxWave(){tone(.5,300,700,.2,'triangle');}
function jetSound(on){
 if(!AC)return;
 if(on&&!jetSrc){
  jetSrc=AC.createBufferSource();jetSrc.buffer=noiseBuf;jetSrc.loop=true;
  var f=AC.createBiquadFilter();f.type='bandpass';f.frequency.value=650;f.Q.value=.7;
  jetGain=AC.createGain();jetGain.gain.value=0;
  jetSrc.connect(f);f.connect(jetGain);jetGain.connect(masterGain);
  jetSrc.start();
 }
 if(jetGain)jetGain.gain.setTargetAtTime(on?.17:0,AC.currentTime,.05);
}
function humSound(on,freq){
 if(!AC)return;
 if(on&&!humOsc){
  humOsc=AC.createOscillator();humOsc.type='sawtooth';humOsc.frequency.value=freq||70;
  humGain=AC.createGain();humGain.gain.value=0;
  var f=AC.createBiquadFilter();f.type='lowpass';f.frequency.value=420;
  humOsc.connect(f);f.connect(humGain);humGain.gain.value=0;humGain.connect(masterGain);
  humOsc.start();
 }
 if(humOsc&&freq)humOsc.frequency.setTargetAtTime(freq,AC.currentTime,.1);
 if(humGain)humGain.gain.setTargetAtTime(on?.05:0,AC.currentTime,.15);
}
function cvs(w,h){var e=document.createElement('canvas');e.width=w;e.height=h||w;return e;}
function pixTex(e,rx,ry){var t=new THREE.CanvasTexture(e);t.magFilter=THREE.NearestFilter;t.minFilter=THREE.LinearMipmapLinearFilter;t.wrapS=t.wrapT=THREE.RepeatWrapping;t.repeat.set(rx||1,ry||1);return t;}
function shade(hex,amt){var c=new THREE.Color(hex);c.r=Math.min(1,Math.max(0,c.r+amt));c.g=Math.min(1,Math.max(0,c.g+amt));c.b=Math.min(1,Math.max(0,c.b+amt));return '#'+c.getHexString();}
var SKIN={};
function armorTex(base,accent,kind){
 var key=base+'|'+accent+'|'+kind;
 if(SKIN[key])return SKIN[key];
 var N=16,e=cvs(N),g=e.getContext('2d');
 for(var y=0;y<N;y++)for(var x=0;x<N;x++){
  var n=(Math.random()-.5)*.06;if((x+y)%2===0)n-=.03;
  g.fillStyle=shade(base,n);g.fillRect(x,y,1,1);}
 if(kind==='chest'){
  g.fillStyle=shade(accent,0);g.fillRect(2,3,12,3);
  g.fillStyle=shade(accent,-.15);g.fillRect(2,6,12,1);
  g.fillStyle=shade(base,.18);g.fillRect(1,1,14,1);
  g.fillStyle='rgba(0,0,0,.35)';g.fillRect(0,10,N,1);
  for(var r=0;r<4;r++){g.fillStyle=shade(base,.22);g.fillRect(2+r*4,12,1,1);}
 } else if(kind==='limb'){
  g.fillStyle=shade(base,.16);g.fillRect(0,0,1,N);
  g.fillStyle=shade(base,-.2);g.fillRect(N-1,0,1,N);
  g.fillStyle=shade(accent,-.05);g.fillRect(0,6,N,2);
 } else {
  g.fillStyle=shade(base,.2);g.fillRect(0,0,N,1);
  g.fillStyle='rgba(0,0,0,.4)';g.fillRect(0,N-2,N,2);
  g.fillStyle=shade(accent,0);g.fillRect(3,7,10,2);
 }
 return SKIN[key]=pixTex(e,1,1);
}
function metalFloorTex(){
 var N=64,e=cvs(N),g=e.getContext('2d');
 for(var y=0;y<N;y++)for(var x=0;x<N;x++){g.fillStyle=shade(0x242a3c,(Math.random()-.5)*.05);g.fillRect(x,y,1,1);}
 g.strokeStyle='rgba(90,190,255,.32)';g.strokeRect(.5,.5,N-1,N-1);
 g.fillStyle='rgba(90,220,255,.28)';g.fillRect(0,N/2-1,N,1);g.fillRect(N/2-1,0,1,N);
 g.fillStyle='rgba(0,0,0,.25)';
 for(var i=0;i<50;i++)g.fillRect((Math.random()*N)|0,(Math.random()*N)|0,1,1);
 return pixTex(e,10,10);
}
function metalWallTex(){
 var N=32,e=cvs(N),g=e.getContext('2d');
 for(var y=0;y<N;y++){g.fillStyle=shade(0x151b2c,(1-y/N)*.12-.04);g.fillRect(0,y,N,1);}
 g.fillStyle='rgba(255,60,80,.55)';for(var i=0;i<3;i++)g.fillRect(2+i*10,5,6,2);
 g.fillStyle='rgba(90,220,255,.45)';g.fillRect(0,24,N,1);
 return pixTex(e,26,1);
}
function tatamiTex(){
 var N=64,e=cvs(N),g=e.getContext('2d');
 for(var y=0;y<N;y++)for(var x=0;x<N;x++){
  var v=(Math.random()-.5)*.05+((y%4===0)?-.04:0);
  g.fillStyle=shade(0xb9a86a,v);g.fillRect(x,y,1,1);}
 g.fillStyle='#2f2418';g.fillRect(0,0,N,2);g.fillRect(0,N-2,N,2);
 return pixTex(e,14,14);
}
function stoneTex(){
 var N=64,e=cvs(N),g=e.getContext('2d');
 for(var y=0;y<N;y++)for(var x=0;x<N;x++){g.fillStyle=shade(0x6d6a63,(Math.random()-.5)*.09);g.fillRect(x,y,1,1);}
 g.strokeStyle='rgba(20,18,16,.5)';
 for(var i=0;i<N;i+=16){g.beginPath();g.moveTo(i,0);g.lineTo(i,N);g.stroke();g.beginPath();g.moveTo(0,i);g.lineTo(N,i);g.stroke();}
 return pixTex(e,16,16);
}
function shojiTex(){
 var N=32,e=cvs(N),g=e.getContext('2d');
 g.fillStyle='#e8dcc0';g.fillRect(0,0,N,N);
 for(var y=0;y<N;y++)for(var x=0;x<N;x++)if(Math.random()<.15){g.fillStyle=shade(0xe8dcc0,-.05);g.fillRect(x,y,1,1);}
 g.fillStyle='#4a2f1c';
 for(var i=0;i<N;i+=8)g.fillRect(i,0,1,N);
 for(var j=0;j<N;j+=10)g.fillRect(0,j,N,1);
 return pixTex(e,6,2);
}
function skyTex(a,b,c,d){
 var e=cvs(4,64),g=e.getContext('2d');
 var gr=g.createLinearGradient(0,0,0,64);
 gr.addColorStop(0,a);gr.addColorStop(.4,b);gr.addColorStop(.72,c);gr.addColorStop(1,d);
 g.fillStyle=gr;g.fillRect(0,0,4,64);
 var t=new THREE.CanvasTexture(e);t.magFilter=THREE.LinearFilter;return t;
}
var GLOW={};
function glowTex(c){
 if(GLOW[c])return GLOW[c];
 var e=cvs(64),g=e.getContext('2d'),col=new THREE.Color(c);
 var gr=g.createRadialGradient(32,32,0,32,32,32);
 gr.addColorStop(0,'rgba(255,255,255,1)');
 gr.addColorStop(.3,'rgba('+(col.r*255|0)+','+(col.g*255|0)+','+(col.b*255|0)+',.85)');
 gr.addColorStop(1,'rgba(0,0,0,0)');
 g.fillStyle=gr;g.fillRect(0,0,64,64);
 return GLOW[c]=new THREE.CanvasTexture(e);
}
function petalTex(){
 var e=cvs(8),g=e.getContext('2d');
 g.fillStyle='rgba(255,185,212,.95)';g.fillRect(2,1,4,6);g.fillRect(1,2,6,4);
 g.fillStyle='rgba(255,140,185,.9)';g.fillRect(3,3,2,2);
 var t=new THREE.CanvasTexture(e);t.magFilter=THREE.NearestFilter;return t;
}
var THEMES={
 neon:{label:'NEON ARENA',bounds:{type:'circle',r:34},fog:new THREE.FogExp2(0x0a0d1a,.012),amb:0x8090c0,ambI:.6,sun:0xfff2e0,sunI:1.15,rim:0xc04dff,armor:'plate',gore:'spark',player:{body:0xb8c4d8,accent:0x2288ff,eye:0x37c6ff},
  skins:{sword:{body:0x8a93a8,accent:0xff8830,eye:0xff3020},spear:{body:0x6f7a90,accent:0x37c6ff,eye:0x37c6ff},hammer:{body:0x50596f,accent:0xc04dff,eye:0xc04dff},archer:{body:0x7d8676,accent:0x8ce05a,eye:0x8ce05a},jet:{body:0x8a7d6a,accent:0xffcc33,eye:0xffcc33},shield:{body:0x5f6a7d,accent:0xdedede,eye:0x66ddff},dual:{body:0x6d5f80,accent:0xff55aa,eye:0xff55aa},ninja:{body:0x2f3340,accent:0x00e0a0,eye:0x00e0a0},bomber:{body:0x8f5a3a,accent:0xff4422,eye:0xff2200},pike:{body:0x6a7360,accent:0xbfe86a,eye:0xbfe86a},colossus:{body:0x3d4356,accent:0xff9c2a,eye:0xff5500}}},
 sengoku:{label:'TEMPLE GROUNDS',bounds:{type:'rect',hx:26,hz:20},fog:new THREE.FogExp2(0x39232c,.011),amb:0xffcaa4,ambI:.72,sun:0xffb070,sunI:1.45,rim:0xff8a4c,armor:'samurai',gore:'blood',player:{body:0x2f3444,accent:0xb5232b,eye:0xf4e2c0},
  skins:{sword:{body:0x4a3f2e,accent:0x8a6a34,eye:0xf0e0c0},spear:{body:0x353344,accent:0x2f5f8a,eye:0xf0e0c0},hammer:{body:0x2e2622,accent:0x7a1c22,eye:0xffcf60},archer:{body:0x3b4736,accent:0x5f7a3a,eye:0xf0e0c0},jet:{body:0x342a42,accent:0x6a3f8a,eye:0xffd9a0},shield:{body:0x4a4238,accent:0xcfc3a0,eye:0xf0e0c0},dual:{body:0x3f2f38,accent:0xa8324a,eye:0xf0e0c0},ninja:{body:0x1e2228,accent:0x2f6f5a,eye:0xd8f0e0},bomber:{body:0x6a4028,accent:0xd4471f,eye:0xffa060},pike:{body:0x44503c,accent:0x8fa05a,eye:0xf0e0c0},colossus:{body:0x2a2028,accent:0x9c2a2a,eye:0xffb020}}},
 forge:{label:'SKY FORGE',bounds:{type:'circle',r:30},fog:new THREE.FogExp2(0x1c0806,.012),amb:0xff8a5a,ambI:.55,sun:0xff6a30,sunI:1.0,rim:0xff3a10,armor:'plate',gore:'spark',player:{body:0x3a3440,accent:0xff6a1e,eye:0xffc060},
  skins:{sword:{body:0x4a3038,accent:0xff5a2a,eye:0xff8040},spear:{body:0x38333f,accent:0xffaa30,eye:0xffcc60},hammer:{body:0x2c2226,accent:0xff3a10,eye:0xff5020},archer:{body:0x453b30,accent:0xffd050,eye:0xffe080},jet:{body:0x50303a,accent:0xff7a40,eye:0xffa060},shield:{body:0x3f3a44,accent:0xc0c8d8,eye:0xffb050},dual:{body:0x55283a,accent:0xff4468,eye:0xff6080},ninja:{body:0x241f28,accent:0xff8a20,eye:0xffb040},bomber:{body:0x5f3020,accent:0xff2a08,eye:0xff4010},pike:{body:0x40382e,accent:0xd8a040,eye:0xffd070},colossus:{body:0x241a20,accent:0xff5a10,eye:0xff7020}}},
 frozen:{label:'FROZEN KEEP',bounds:{type:'rect',hx:24,hz:22},fog:new THREE.FogExp2(0xa8c8e8,.016),amb:0xbcd8f0,ambI:.85,sun:0xeaf4ff,sunI:1.15,rim:0x6ab4ff,armor:'plate',gore:'spark',player:{body:0x46586f,accent:0x37c6ff,eye:0xd8f4ff},
  skins:{sword:{body:0x5a6e86,accent:0x9fe8ff,eye:0xd8f4ff},spear:{body:0x46586f,accent:0x9fe8ff,eye:0xd8f4ff},archer:{body:0x6b7f96,accent:0x9fe8ff,eye:0xd8f4ff},jet:{body:0x3f5166,accent:0x9fe8ff,eye:0xd8f4ff},hammer:{body:0x53667d,accent:0x9fe8ff,eye:0xd8f4ff},shield:{body:0x60748c,accent:0x9fe8ff,eye:0xd8f4ff},dual:{body:0x4a5c73,accent:0x9fe8ff,eye:0xd8f4ff},ninja:{body:0x38495e,accent:0x9fe8ff,eye:0xd8f4ff},bomber:{body:0x6f8298,accent:0x9fe8ff,eye:0xd8f4ff},pike:{body:0x4e6077,accent:0x9fe8ff,eye:0xd8f4ff},colossus:{body:0x33445a,accent:0x9fe8ff,eye:0xd8f4ff}}},
 void:{label:'VOID STATION',bounds:{type:'circle',r:28},fog:new THREE.FogExp2(0x05050c,.006),amb:0x8070b0,ambI:.5,sun:0xffffff,sunI:1.3,rim:0xc04dff,armor:'plate',gore:'spark',player:{body:0x3a3d50,accent:0xc04dff,eye:0x9f6aff},
  skins:{sword:{body:0x2e3140,accent:0xc04dff,eye:0x9f6aff},spear:{body:0x3a3d50,accent:0xc04dff,eye:0x9f6aff},archer:{body:0x262938,accent:0xc04dff,eye:0x9f6aff},jet:{body:0x424560,accent:0xc04dff,eye:0x9f6aff},hammer:{body:0x2a2d3c,accent:0xc04dff,eye:0x9f6aff},shield:{body:0x363950,accent:0xc04dff,eye:0x9f6aff},dual:{body:0x1f2230,accent:0xc04dff,eye:0x9f6aff},ninja:{body:0x4a4d68,accent:0xc04dff,eye:0x9f6aff},bomber:{body:0x2c2f40,accent:0xc04dff,eye:0x9f6aff},pike:{body:0x383b52,accent:0xc04dff,eye:0x9f6aff},colossus:{body:0x1a1d28,accent:0xc04dff,eye:0x9f6aff}}},
 ruins:{label:'SUNKEN RUINS',bounds:{type:'circle',r:32},fog:new THREE.FogExp2(0x2c3a26,.014),amb:0xa8c890,ambI:.7,sun:0xffe8a0,sunI:1.2,rim:0x7ac040,armor:'samurai',gore:'blood',player:{body:0x4e5a3d,accent:0xc8b070,eye:0xe8d8a0},
  skins:{sword:{body:0x5f6b4a,accent:0xc8b070,eye:0xe8d8a0},spear:{body:0x4e5a3d,accent:0xc8b070,eye:0xe8d8a0},archer:{body:0x6b7754,accent:0xc8b070,eye:0xe8d8a0},jet:{body:0x435030,accent:0xc8b070,eye:0xe8d8a0},hammer:{body:0x58644a,accent:0xc8b070,eye:0xe8d8a0},shield:{body:0x64705a,accent:0xc8b070,eye:0xe8d8a0},dual:{body:0x4a5638,accent:0xc8b070,eye:0xe8d8a0},ninja:{body:0x3c4830,accent:0xc8b070,eye:0xe8d8a0},bomber:{body:0x707c60,accent:0xc8b070,eye:0xe8d8a0},pike:{body:0x515d40,accent:0xc8b070,eye:0xe8d8a0},colossus:{body:0x36422c,accent:0xc8b070,eye:0xe8d8a0}}}
};
var THEME_ORDER=['neon','sengoku','forge','frozen','void','ruins'];
var theme='neon';
function T(){return THEMES[theme];}
function clampToBounds(p){
 var b=T().bounds;
 if(b.type==='circle'){
  var r=Math.hypot(p.x,p.z);
  if(r>b.r-1){var s=(b.r-1)/r;p.x*=s;p.z*=s;}
 } else {
  p.x=Math.max(-b.hx+1,Math.min(b.hx-1,p.x));
  p.z=Math.max(-b.hz+1,Math.min(b.hz-1,p.z));
 }
}
function spawnPoint(){
 var b=T().bounds;
 if(b.type==='circle'){var a=Math.random()*Math.PI*2;return new THREE.Vector3(Math.cos(a)*b.r*.82,0,Math.sin(a)*b.r*.82);}
 var side=(Math.random()*4)|0;
 if(side===0)return new THREE.Vector3((Math.random()-.5)*2*(b.hx-3),0,-(b.hz-3));
 if(side===1)return new THREE.Vector3((Math.random()-.5)*2*(b.hx-3),0,b.hz-3);
 if(side===2)return new THREE.Vector3(-(b.hx-3),0,(Math.random()-.5)*2*(b.hz-3));
 return new THREE.Vector3(b.hx-3,0,(Math.random()-.5)*2*(b.hz-3));
}
var worldGroup=new THREE.Group();scene.add(worldGroup);
var sunL,rimL,ambL,ambFX=null,torches=[];
function clearG(g){for(var i=g.children.length-1;i>=0;i--){var o=g.children[i];o.traverse&&o.traverse(function(m){if(m.geometry)m.geometry.dispose();});g.remove(o);}}
function buildWorld(){
 clearG(worldGroup);torches.length=0;
 if(sunL)scene.remove(sunL);if(rimL)scene.remove(rimL);if(ambL)scene.remove(ambL);
 var t=T();scene.fog=t.fog;
 ambL=new THREE.AmbientLight(t.amb,t.ambI);scene.add(ambL);
 sunL=new THREE.DirectionalLight(t.sun,t.sunI);
 sunL.position.set(theme==='neon'?20:-34,theme==='neon'?42:26,theme==='neon'?10:-20);
 if(!LOW){sunL.castShadow=true;sunL.shadow.mapSize.set(2048,2048);sunL.shadow.camera.left=-42;sunL.shadow.camera.right=42;sunL.shadow.camera.top=42;sunL.shadow.camera.bottom=-42;}
 scene.add(sunL);
 rimL=new THREE.PointLight(t.rim,.85,95);rimL.position.set(0,22,0);scene.add(rimL);
 if(theme==='neon')buildNeon();
 else if(theme==='forge')buildForge();
 else if(theme==='frozen')buildFrozen();
 else if(theme==='void')buildVoid();
 else if(theme==='ruins')buildRuins();
 else buildTemple();
 buildAmbient();
}
function buildNeon(){
 var R=T().bounds.r;
 var fl=new THREE.Mesh(new THREE.CylinderGeometry(R,R+2,2,48),new THREE.MeshStandardMaterial({map:metalFloorTex(),roughness:.85,metalness:.35}));
 fl.position.y=-1;fl.receiveShadow=true;worldGroup.add(fl);
 var wl=new THREE.Mesh(new THREE.CylinderGeometry(R+2.5,R+2.5,6,48,1,true),new THREE.MeshStandardMaterial({map:metalWallTex(),side:THREE.DoubleSide,roughness:.7}));
 wl.position.y=3;worldGroup.add(wl);
 worldGroup.add(new THREE.Mesh(new THREE.SphereGeometry(200,20,14),new THREE.MeshBasicMaterial({map:skyTex('#04040c','#141a3d','#3d1a4d','#0a0d1a'),side:THREE.BackSide,fog:false})));
 var n=380,pos=new Float32Array(n*3);
 for(var i=0;i<n;i++){var v=new THREE.Vector3(Math.random()-.5,Math.random(),Math.random()-.5).normalize().multiplyScalar(190);if(v.y<10)v.y=10+Math.random()*140;pos[i*3]=v.x;pos[i*3+1]=v.y;pos[i*3+2]=v.z;}
 var gg=new THREE.BufferGeometry();gg.setAttribute('position',new THREE.BufferAttribute(pos,3));
 worldGroup.add(new THREE.Points(gg,new THREE.PointsMaterial({color:0xaaccff,size:.8,fog:false})));
 var ring=new THREE.Mesh(new THREE.TorusGeometry(R*.55,.12,6,44),new THREE.MeshBasicMaterial({color:0x37c6ff,transparent:true,opacity:.5,blending:THREE.AdditiveBlending,depthWrite:false}));
 ring.rotation.x=Math.PI/2;ring.position.y=.06;worldGroup.add(ring);
 torches.push({s:null,l:null,ring:ring,p:0});
 var cgl=new THREE.Mesh(new THREE.CircleGeometry(3.2,24),new THREE.MeshBasicMaterial({color:0x1e3a66,transparent:true,opacity:.8}));
 cgl.rotation.x=-Math.PI/2;cgl.position.y=.02;worldGroup.add(cgl);
 for(var hb=0;hb<5;hb++){
  var bb2=new THREE.Mesh(new THREE.PlaneGeometry(7,3.6),new THREE.MeshBasicMaterial({color:hb%2?0xff3b6b:0x37c6ff,transparent:true,opacity:.16,side:THREE.DoubleSide,blending:THREE.AdditiveBlending,depthWrite:false,fog:false}));
  var ha=hb/5*Math.PI*2+.5;
  bb2.position.set(Math.cos(ha)*(R+16),9+hb*2.2,Math.sin(ha)*(R+16));
  bb2.lookAt(0,7,0);worldGroup.add(bb2);
 }
 for(var cb=0;cb<8;cb++){
  var c1a=cb/8*Math.PI*2,c2a=(cb+1)/8*Math.PI*2;
  var p1=new THREE.Vector3(Math.cos(c1a)*(R+1.2),10.2,Math.sin(c1a)*(R+1.2));
  var p2=new THREE.Vector3(Math.cos(c2a)*(R+1.2),10.2,Math.sin(c2a)*(R+1.2));
  var mid2=p1.clone().add(p2).multiplyScalar(.5);mid2.y=8.6;
  var cable=new THREE.Mesh(new THREE.BoxGeometry(p1.distanceTo(p2)*.96,.08,.08),new THREE.MeshBasicMaterial({color:0x0e1524}));
  cable.position.copy(mid2);cable.lookAt(p2);cable.rotateY(Math.PI/2);
  worldGroup.add(cable);
 }
 for(var p=0;p<8;p++){
  var a=p/8*Math.PI*2,r=R+1.2;
  var pil=new THREE.Mesh(new THREE.BoxGeometry(1.6,10,1.6),new THREE.MeshStandardMaterial({color:0x2a3050,roughness:.6,metalness:.5}));
  pil.position.set(Math.cos(a)*r,5,Math.sin(a)*r);pil.castShadow=!LOW;worldGroup.add(pil);
  var lp=new THREE.Mesh(new THREE.BoxGeometry(.7,.7,.7),new THREE.MeshBasicMaterial({color:p%2?0x37c6ff:0xff3b6b}));
  lp.position.set(Math.cos(a)*r,10.4,Math.sin(a)*r);worldGroup.add(lp);
 }
}
function buildForge(){
 var R=T().bounds.r;
 worldGroup.add(new THREE.Mesh(new THREE.SphereGeometry(220,20,14),new THREE.MeshBasicMaterial({map:skyTex('#0c0304','#2a0a08','#6a1c0a','#1c0806'),side:THREE.BackSide,fog:false})));
 var lava=new THREE.Mesh(new THREE.CircleGeometry(220,36),new THREE.MeshBasicMaterial({color:0xff4a10,fog:false}));
 lava.rotation.x=-Math.PI/2;lava.position.y=-14;worldGroup.add(lava);
 var lavaGlow=new THREE.Mesh(new THREE.CircleGeometry(90,30),new THREE.MeshBasicMaterial({color:0xffa040,transparent:true,opacity:.5,blending:THREE.AdditiveBlending,depthWrite:false,fog:false}));
 lavaGlow.rotation.x=-Math.PI/2;lavaGlow.position.y=-13.8;worldGroup.add(lavaGlow);
 var under=new THREE.PointLight(0xff5a10,1.2,60);under.position.set(0,-6,0);worldGroup.add(under);
 torches.push({s:null,l:under,p:0,lava:true});
 var obs=new THREE.MeshStandardMaterial({color:0x1c1620,roughness:.55,metalness:.45,flatShading:true});
 var fl=new THREE.Mesh(new THREE.CylinderGeometry(R,R-4,7,14),obs);
 fl.position.y=-3.5;fl.receiveShadow=true;worldGroup.add(fl);
 for(var cr=0;cr<10;cr++){
  var ang3=cr/10*Math.PI*2+Math.random()*.4;
  var crack=new THREE.Mesh(new THREE.BoxGeometry(.22,.06,5+Math.random()*7),new THREE.MeshBasicMaterial({color:0xff6a1e}));
  crack.position.set(Math.cos(ang3)*(6+Math.random()*16),.03,Math.sin(ang3)*(6+Math.random()*16));
  crack.rotation.y=ang3+Math.random();
  worldGroup.add(crack);
 }
 for(var sp2=0;sp2<10;sp2++){
  var sa=sp2/10*Math.PI*2;
  var spike=new THREE.Mesh(new THREE.ConeGeometry(1.3,6+Math.random()*4,5),obs);
  spike.position.set(Math.cos(sa)*(R-1),3,Math.sin(sa)*(R-1));
  spike.rotation.z=(Math.random()-.5)*.3;spike.castShadow=!LOW;
  worldGroup.add(spike);
  if(sp2%2===0){
   var em=new THREE.Mesh(new THREE.BoxGeometry(.5,.5,.5),new THREE.MeshBasicMaterial({color:0xff6a1e}));
   em.position.set(Math.cos(sa)*(R-1),6.4,Math.sin(sa)*(R-1));worldGroup.add(em);
   var pl3=new THREE.PointLight(0xff6a1e,.6,12);pl3.position.copy(em.position);worldGroup.add(pl3);
   torches.push({s:null,l:pl3,p:Math.random()*9});
  }
 }
 for(var ch2=0;ch2<6;ch2++){
  var ca2=ch2/6*Math.PI*2+.3;
  var chain=new THREE.Mesh(new THREE.BoxGeometry(.22,34,.22),new THREE.MeshStandardMaterial({color:0x2e2a34,roughness:.6,metalness:.8}));
  chain.position.set(Math.cos(ca2)*(R-4),17,Math.sin(ca2)*(R-4));
  chain.rotation.x=(Math.random()-.5)*.14;chain.rotation.z=(Math.random()-.5)*.14;
  worldGroup.add(chain);
 }
 for(var is2=0;is2<9;is2++){
  var ia=is2/9*Math.PI*2,idist=70+Math.random()*60;
  var isl=new THREE.Group();
  var rockTop=new THREE.Mesh(new THREE.CylinderGeometry(6+Math.random()*5,2,4,7),obs);
  isl.add(rockTop);
  var tip4=new THREE.Mesh(new THREE.ConeGeometry(2.4,5,6),obs);
  tip4.rotation.x=Math.PI;tip4.position.y=-4.2;isl.add(tip4);
  var lamp2=new THREE.Mesh(new THREE.BoxGeometry(.8,.8,.8),new THREE.MeshBasicMaterial({color:0xff6a1e,fog:false}));
  lamp2.position.y=2.6;isl.add(lamp2);
  isl.position.set(Math.cos(ia)*idist,6+Math.random()*22,Math.sin(ia)*idist);
  worldGroup.add(isl);
 }
 var anvil=new THREE.Mesh(new THREE.BoxGeometry(2.6,1.1,1.3),new THREE.MeshStandardMaterial({color:0x3a3540,roughness:.35,metalness:.9}));
 anvil.position.set(0,1.4,-9);anvil.castShadow=!LOW;worldGroup.add(anvil);
 var anvilBase=new THREE.Mesh(new THREE.BoxGeometry(1.4,1,1.4),obs);
 anvilBase.position.set(0,.5,-9);worldGroup.add(anvilBase);
}
function buildFrozen(){
 var B=T().bounds,HX=B.hx,HZ=B.hz;
 worldGroup.add(new THREE.Mesh(new THREE.SphereGeometry(220,20,14),new THREE.MeshBasicMaterial({map:skyTex('#0a1830','#1e4a7a','#6ab4d8','#cfe6f5'),side:THREE.BackSide,fog:false})));
 var ice=new THREE.MeshStandardMaterial({color:0xcfe4f5,roughness:.25,metalness:.15,flatShading:true});
 var iceDark=new THREE.MeshStandardMaterial({color:0x8fb4d4,roughness:.4,metalness:.2,flatShading:true});
 var ground=new THREE.Mesh(new THREE.BoxGeometry(HX*2+20,3,HZ*2+20),ice);
 ground.position.y=-1.5;ground.receiveShadow=true;worldGroup.add(ground);
 var frost=new THREE.Mesh(new THREE.BoxGeometry(HX*1.5,.12,HZ*1.5),new THREE.MeshStandardMaterial({color:0xeaf6ff,roughness:.15,metalness:.3}));
 frost.position.y=.06;frost.receiveShadow=true;worldGroup.add(frost);
 [[0,-HZ-2,HX*2,1.4],[0,HZ+2,HX*2,1.4],[-HX-2,0,1.4,HZ*2],[HX+2,0,1.4,HZ*2]].forEach(function(w5){
  var wall=new THREE.Mesh(new THREE.BoxGeometry(w5[2],7,w5[3]),iceDark);
  wall.position.set(w5[0],3.5,w5[1]);wall.castShadow=!LOW;worldGroup.add(wall);
  var n5=Math.max(w5[2],w5[3]);
  for(var mb=0;mb<n5/3;mb++){
   var mer=new THREE.Mesh(new THREE.BoxGeometry(w5[2]>w5[3]?1.4:1.8,1.4,w5[2]>w5[3]?1.8:1.4),iceDark);
   mer.position.set(w5[2]>w5[3]?(-n5/2+mb*3+1.5):w5[0],7.6,w5[2]>w5[3]?w5[1]:(-n5/2+mb*3+1.5));
   worldGroup.add(mer);
  }
 });
 [[-1,-1],[1,-1],[-1,1],[1,1]].forEach(function(c5){
  var tw=new THREE.Mesh(new THREE.CylinderGeometry(2.4,2.8,13,8),iceDark);
  tw.position.set(c5[0]*(HX+2),6.5,c5[1]*(HZ+2));tw.castShadow=!LOW;worldGroup.add(tw);
  var cap=new THREE.Mesh(new THREE.ConeGeometry(3.2,4,8),ice);
  cap.position.set(c5[0]*(HX+2),15,c5[1]*(HZ+2));worldGroup.add(cap);
 });
 for(var i5=0;i5<16;i5++){
  var a5=Math.random()*Math.PI*2,r5=6+Math.random()*(HX-8);
  var sp5=new THREE.Mesh(new THREE.ConeGeometry(.5+Math.random()*.8,2.5+Math.random()*4,5),ice);
  sp5.position.set(Math.cos(a5)*r5,1.4,Math.sin(a5)*r5*.8);
  sp5.rotation.z=(Math.random()-.5)*.35;sp5.castShadow=!LOW;worldGroup.add(sp5);
 }
 for(var b5=0;b5<6;b5++){
  var ba=b5/6*Math.PI*2;
  var bowl=new THREE.Mesh(new THREE.CylinderGeometry(.7,.4,.6,7),iceDark);
  bowl.position.set(Math.cos(ba)*(HX-4),1.4,Math.sin(ba)*(HZ-4));worldGroup.add(bowl);
  var col5=new THREE.Mesh(new THREE.BoxGeometry(.3,1.4,.3),iceDark);
  col5.position.set(Math.cos(ba)*(HX-4),.7,Math.sin(ba)*(HZ-4));worldGroup.add(col5);
  var fire5=new THREE.Sprite(new THREE.SpriteMaterial({map:glowTex(0x7ad8ff),transparent:true,opacity:.9,blending:THREE.AdditiveBlending,depthWrite:false}));
  fire5.scale.set(1.5,1.7,1);fire5.position.set(Math.cos(ba)*(HX-4),2,Math.sin(ba)*(HZ-4));worldGroup.add(fire5);
  var pl5=new THREE.PointLight(0x7ad8ff,.7,14);pl5.position.copy(fire5.position);worldGroup.add(pl5);
  torches.push({s:fire5,l:pl5,p:Math.random()*9});
 }
 for(var m5=0;m5<14;m5++){
  var ma5=m5/14*Math.PI*2,md5=120+Math.random()*40,mh5=30+Math.random()*40;
  var mt5=new THREE.Mesh(new THREE.ConeGeometry(30+Math.random()*18,mh5,4),new THREE.MeshBasicMaterial({color:0x9fc0da,fog:false}));
  mt5.position.set(Math.cos(ma5)*md5,mh5/2-6,Math.sin(ma5)*md5);worldGroup.add(mt5);
 }
}
function buildVoid(){
 var R=T().bounds.r;
 worldGroup.add(new THREE.Mesh(new THREE.SphereGeometry(240,20,14),new THREE.MeshBasicMaterial({color:0x05050c,side:THREE.BackSide,fog:false})));
 var n6=900,pos6=new Float32Array(n6*3);
 for(var i6=0;i6<n6;i6++){
  var v6=new THREE.Vector3(Math.random()-.5,Math.random()-.5,Math.random()-.5).normalize().multiplyScalar(200+Math.random()*30);
  pos6[i6*3]=v6.x;pos6[i6*3+1]=v6.y;pos6[i6*3+2]=v6.z;
 }
 var g6=new THREE.BufferGeometry();g6.setAttribute('position',new THREE.BufferAttribute(pos6,3));
 worldGroup.add(new THREE.Points(g6,new THREE.PointsMaterial({color:0xffffff,size:1.1,fog:false})));
 var planet=new THREE.Mesh(new THREE.SphereGeometry(46,20,16),new THREE.MeshStandardMaterial({color:0x4a2f6a,emissive:0x1a0d2a,roughness:1,flatShading:true,fog:false}));
 planet.position.set(-120,34,-140);worldGroup.add(planet);
 var pring=new THREE.Mesh(new THREE.TorusGeometry(66,3.5,5,40),new THREE.MeshBasicMaterial({color:0x9f6aff,transparent:true,opacity:.5,fog:false}));
 pring.position.copy(planet.position);pring.rotation.x=1.3;pring.rotation.y=.4;worldGroup.add(pring);
 var deck=new THREE.MeshStandardMaterial({color:0x23263a,roughness:.55,metalness:.75,flatShading:true});
 var fl6=new THREE.Mesh(new THREE.CylinderGeometry(R,R,1.6,10),deck);
 fl6.position.y=-.8;fl6.receiveShadow=true;worldGroup.add(fl6);
 var grid6=new THREE.Mesh(new THREE.CylinderGeometry(R-1.5,R-1.5,.1,10),new THREE.MeshStandardMaterial({map:metalFloorTex(),roughness:.6,metalness:.6}));
 grid6.position.y=.06;grid6.receiveShadow=true;worldGroup.add(grid6);
 for(var e6=0;e6<10;e6++){
  var ea=e6/10*Math.PI*2;
  var strip=new THREE.Mesh(new THREE.BoxGeometry(.4,.1,R*.9),new THREE.MeshBasicMaterial({color:e6%2?0xc04dff:0x37c6ff}));
  strip.position.set(Math.cos(ea)*R*.45,.12,Math.sin(ea)*R*.45);
  strip.rotation.y=-ea;worldGroup.add(strip);
  var pyl=new THREE.Mesh(new THREE.BoxGeometry(1.2,5,1.2),deck);
  pyl.position.set(Math.cos(ea)*(R-1),2.5,Math.sin(ea)*(R-1));pyl.castShadow=!LOW;worldGroup.add(pyl);
  var lamp6=new THREE.Mesh(new THREE.BoxGeometry(.6,.6,.6),new THREE.MeshBasicMaterial({color:0xc04dff}));
  lamp6.position.set(Math.cos(ea)*(R-1),5.4,Math.sin(ea)*(R-1));worldGroup.add(lamp6);
  var pl6=new THREE.PointLight(0xc04dff,.5,14);pl6.position.copy(lamp6.position);worldGroup.add(pl6);
  torches.push({s:null,l:pl6,p:Math.random()*9});
 }
 for(var as=0;as<14;as++){
  var aa=Math.random()*Math.PI*2,ad=R+12+Math.random()*50;
  var ast=new THREE.Mesh(new THREE.DodecahedronGeometry(1.5+Math.random()*4,0),new THREE.MeshStandardMaterial({color:0x33364a,roughness:.95,flatShading:true}));
  ast.position.set(Math.cos(aa)*ad,(Math.random()-.3)*40,Math.sin(aa)*ad);
  ast.rotation.set(Math.random()*3,Math.random()*3,Math.random()*3);
  worldGroup.add(ast);
 }
}
function buildRuins(){
 var R=T().bounds.r;
 worldGroup.add(new THREE.Mesh(new THREE.SphereGeometry(220,20,14),new THREE.MeshBasicMaterial({map:skyTex('#12200f','#2f4a1e','#7a9440','#c8d878'),side:THREE.BackSide,fog:false})));
 var moss=new THREE.MeshStandardMaterial({color:0x4a6b35,roughness:1,flatShading:true});
 var rock6=new THREE.MeshStandardMaterial({map:stoneTex(),roughness:.95,flatShading:true});
 var fl7=new THREE.Mesh(new THREE.CylinderGeometry(R,R+3,3,20),rock6);
 fl7.position.y=-1.5;fl7.receiveShadow=true;worldGroup.add(fl7);
 var lawn=new THREE.Mesh(new THREE.CircleGeometry(R-2,24),moss);
 lawn.rotation.x=-Math.PI/2;lawn.position.y=.04;lawn.receiveShadow=true;worldGroup.add(lawn);
 for(var tier=0;tier<4;tier++){
  var ring7=new THREE.Mesh(new THREE.CylinderGeometry(R+2+tier*2.6,R+2+tier*2.6,1.5,24,1,true),rock6);
  ring7.position.y=.75+tier*1.5;worldGroup.add(ring7);
 }
 for(var c7=0;c7<14;c7++){
  var ca7=c7/14*Math.PI*2,h7=3+Math.random()*6,fallen=(c7%4===0);
  var col7=new THREE.Mesh(new THREE.CylinderGeometry(.75,.85,h7,8),rock6);
  if(fallen){col7.rotation.z=Math.PI/2*(Math.random()<.5?1:-1);col7.position.set(Math.cos(ca7)*(R-6),.8,Math.sin(ca7)*(R-6));}
  else{col7.position.set(Math.cos(ca7)*(R-3),h7/2,Math.sin(ca7)*(R-3));
   var cap7=new THREE.Mesh(new THREE.BoxGeometry(2,.6,2),rock6);
   cap7.position.set(Math.cos(ca7)*(R-3),h7+.3,Math.sin(ca7)*(R-3));
   cap7.castShadow=!LOW;worldGroup.add(cap7);
   var vine=new THREE.Mesh(new THREE.BoxGeometry(.2,h7*.7,.2),moss);
   vine.position.set(Math.cos(ca7)*(R-3)+.7,h7*.4,Math.sin(ca7)*(R-3));worldGroup.add(vine);}
  col7.castShadow=!LOW;worldGroup.add(col7);
 }
 var idol=new THREE.Mesh(new THREE.BoxGeometry(2.4,4.5,2),rock6);
 idol.position.set(6,1.2,-7);idol.rotation.z=1.35;idol.castShadow=!LOW;worldGroup.add(idol);
 var head7=new THREE.Mesh(new THREE.BoxGeometry(2,2,2),rock6);
 head7.position.set(9.4,1,-7);head7.rotation.y=.6;head7.castShadow=!LOW;worldGroup.add(head7);
 for(var t7=0;t7<26;t7++){
  var ta=Math.random()*Math.PI*2,td=R+6+Math.random()*26;
  var trunk7=new THREE.Mesh(new THREE.BoxGeometry(.8,12+Math.random()*8,.8),new THREE.MeshStandardMaterial({color:0x3f2d1c,roughness:.95}));
  trunk7.position.set(Math.cos(ta)*td,7,Math.sin(ta)*td);worldGroup.add(trunk7);
  for(var lf=0;lf<3;lf++){
   var leaf=new THREE.Mesh(new THREE.BoxGeometry(5+Math.random()*3,1.4,5+Math.random()*3),new THREE.MeshStandardMaterial({color:lf%2?0x3f6b2a:0x2f5520,roughness:1,flatShading:true}));
   leaf.position.set(Math.cos(ta)*td+(Math.random()-.5)*3,12+lf*1.6,Math.sin(ta)*td+(Math.random()-.5)*3);
   worldGroup.add(leaf);
  }
 }
}
function buildTemple(){
 var B=T().bounds,HX=B.hx,HZ=B.hz;
 worldGroup.add(new THREE.Mesh(new THREE.SphereGeometry(220,20,14),new THREE.MeshBasicMaterial({map:skyTex('#241338','#7b3a55','#e07a4e','#8a5a3a'),side:THREE.BackSide,fog:false})));
 var ground=new THREE.Mesh(new THREE.BoxGeometry(HX*2+16,2,HZ*2+16),new THREE.MeshStandardMaterial({map:stoneTex(),roughness:.95}));
 ground.position.y=-1;ground.receiveShadow=true;worldGroup.add(ground);
 var mat=new THREE.MeshStandardMaterial({map:tatamiTex(),roughness:.85});
 var court=new THREE.Mesh(new THREE.BoxGeometry(HX*1.15,.16,HZ*1.15),mat);
 court.position.y=.08;court.receiveShadow=true;worldGroup.add(court);
 var pond=new THREE.Mesh(new THREE.BoxGeometry(9,.2,6),new THREE.MeshStandardMaterial({color:0x2a4a5e,roughness:.15,metalness:.6,transparent:true,opacity:.85}));
 pond.position.set(-HX*.55,.06,HZ*.5);worldGroup.add(pond);
 var wood=new THREE.MeshStandardMaterial({color:0x7a3a2c,roughness:.8});
 var darkWood=new THREE.MeshStandardMaterial({color:0x3a241a,roughness:.85});
 var roofMat=new THREE.MeshStandardMaterial({color:0x2b2f3a,roughness:.7});
 var paper=new THREE.MeshStandardMaterial({map:shojiTex(),roughness:.95});
 function hall(x,z,w,d,h,ry){
  var g=new THREE.Group();
  var base=new THREE.Mesh(new THREE.BoxGeometry(w+1.6,.7,d+1.6),new THREE.MeshStandardMaterial({map:stoneTex(),roughness:.95}));
  base.position.y=.35;g.add(base);
  var walls=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),paper);
  walls.position.y=.7+h/2;g.add(walls);
  for(var c=0;c<4;c++){
   var px=(c%2?1:-1)*(w/2-.2),pz=(c<2?1:-1)*(d/2-.2);
   var col=new THREE.Mesh(new THREE.BoxGeometry(.34,h,.34),wood);
   col.position.set(px,.7+h/2,pz);g.add(col);
  }
  for(var lv=0;lv<2;lv++){
   var rw=w+2.4-lv*1.6,rd=d+2.4-lv*1.6;
   var roof=new THREE.Mesh(new THREE.BoxGeometry(rw,.42,rd),roofMat);
   roof.position.y=.7+h+.2+lv*1.0;g.add(roof);
   var eave=new THREE.Mesh(new THREE.BoxGeometry(rw+.7,.16,rd+.7),darkWood);
   eave.position.y=.7+h+.02+lv*1.0;g.add(eave);
  }
  var ridge=new THREE.Mesh(new THREE.BoxGeometry(w*.5,.3,.4),new THREE.MeshStandardMaterial({color:0xc8a24a,roughness:.4,metalness:.7}));
  ridge.position.y=.7+h+1.4;g.add(ridge);
  g.position.set(x,0,z);g.rotation.y=ry||0;
  g.traverse(function(o){o.castShadow=!LOW;o.receiveShadow=!LOW;});
  worldGroup.add(g);
 }
 hall(0,-HZ-3.2,16,9,4.2,0);
 hall(HX+4,2,9,12,3.4,Math.PI/2);
 hall(-HX-4,-4,9,10,3.4,Math.PI/2);
 (function(){
  var g=new THREE.Group(),red=new THREE.MeshStandardMaterial({color:0xc2352c,roughness:.7});
  var c1=new THREE.Mesh(new THREE.BoxGeometry(.85,9,.85),red);c1.position.set(-4,4.5,0);g.add(c1);
  var c2=c1.clone();c2.position.x=4;g.add(c2);
  var top=new THREE.Mesh(new THREE.BoxGeometry(12,.7,1),red);top.position.y=9.1;g.add(top);
  var top2=new THREE.Mesh(new THREE.BoxGeometry(10,.5,.8),red);top2.position.y=8;g.add(top2);
  var pl=new THREE.Mesh(new THREE.BoxGeometry(1.2,1.2,.3),new THREE.MeshStandardMaterial({color:0x1c1c22,roughness:.8}));
  pl.position.y=8.6;pl.position.z=.5;g.add(pl);
  g.position.set(0,0,HZ+5);
  g.traverse(function(o){o.castShadow=!LOW;});
  worldGroup.add(g);
 })();
 var stone=new THREE.MeshStandardMaterial({map:stoneTex(),roughness:.95});
 for(var i=0;i<12;i++){
  var lx=(i<6?-1:1)*(HX-2.5),lz=((i%6)-2.5)*(HZ/3.2);
  var lg=new THREE.Group();
  var b1=new THREE.Mesh(new THREE.BoxGeometry(.7,.4,.7),stone);b1.position.y=.2;lg.add(b1);
  var b2=new THREE.Mesh(new THREE.BoxGeometry(.35,1.1,.35),stone);b2.position.y=.9;lg.add(b2);
  var b3=new THREE.Mesh(new THREE.BoxGeometry(.85,.7,.85),new THREE.MeshStandardMaterial({color:0xffcf8a,emissive:0x995500}));
  b3.position.y=1.8;lg.add(b3);
  var b4=new THREE.Mesh(new THREE.ConeGeometry(.8,.55,4),stone);b4.position.y=2.42;b4.rotation.y=Math.PI/4;lg.add(b4);
  var fl=new THREE.Sprite(new THREE.SpriteMaterial({map:glowTex(0xffb050),transparent:true,opacity:.9,blending:THREE.AdditiveBlending,depthWrite:false}));
  fl.scale.set(1.6,1.6,1);fl.position.y=1.85;lg.add(fl);
  var pl2=new THREE.PointLight(0xffa040,.75,14);pl2.position.y=1.9;lg.add(pl2);
  lg.position.set(lx,0,lz);
  lg.traverse(function(o){o.castShadow=!LOW;});
  worldGroup.add(lg);torches.push({s:fl,l:pl2,p:Math.random()*9});
 }
 for(var nb=0;nb<6;nb++){
  var g3=new THREE.Group();
  var pole=new THREE.Mesh(new THREE.BoxGeometry(.14,6,.14),darkWood);pole.position.y=3;g3.add(pole);
  var cloth=new THREE.Mesh(new THREE.PlaneGeometry(1.5,4),new THREE.MeshStandardMaterial({color:nb%2?0xb5232b:0x1c2b4a,side:THREE.DoubleSide,roughness:.95}));
  cloth.position.set(.8,3.4,0);g3.add(cloth);
  g3.position.set((nb-2.5)*5.5,0,-HZ+1.5);
  g3.traverse(function(o){o.castShadow=!LOW;});
  worldGroup.add(g3);
 }
 for(var bb=0;bb<26;bb++){
  var ang=Math.random()*Math.PI*2,rad=HX+3+Math.random()*10;
  var bx=Math.cos(ang)*rad,bz=Math.sin(ang)*rad*.8;
  var stalk=new THREE.Mesh(new THREE.BoxGeometry(.22,7+Math.random()*4,.22),new THREE.MeshStandardMaterial({color:0x4a6b35,roughness:.9}));
  stalk.position.set(bx,4,bz);stalk.castShadow=!LOW;worldGroup.add(stalk);
 }
 for(var tr=0;tr<6;tr++){
  var tg=new THREE.Group();
  var trunk=new THREE.Mesh(new THREE.BoxGeometry(.6,4.5,.6),new THREE.MeshStandardMaterial({color:0x4a3324,roughness:.9}));
  trunk.position.y=2.25;tg.add(trunk);
  for(var bl=0;bl<7;bl++){
   var blob=new THREE.Mesh(new THREE.BoxGeometry(2.4+Math.random(),1.5,2.4+Math.random()),new THREE.MeshStandardMaterial({color:bl%2?0xf2a8c4:0xe38fb2,roughness:.95}));
   blob.position.set((Math.random()-.5)*2.6,4.6+Math.random()*1.6,(Math.random()-.5)*2.6);tg.add(blob);
  }
  var a2=tr/6*Math.PI*2;
  tg.position.set(Math.cos(a2)*(HX-4),0,Math.sin(a2)*(HZ-4));
  tg.traverse(function(o){o.castShadow=!LOW;});
  worldGroup.add(tg);
 }
 (function(){
  var g4=new THREE.Group();
  for(var lv2=0;lv2<3;lv2++){
   var w4=6-lv2*1.4,h4=2.2;
   var body4=new THREE.Mesh(new THREE.BoxGeometry(w4,h4,w4),paper);
   body4.position.y=lv2*3+h4/2+.6;g4.add(body4);
   var roof4=new THREE.Mesh(new THREE.BoxGeometry(w4+2.4,.5,w4+2.4),roofMat);
   roof4.position.y=lv2*3+h4+.85;g4.add(roof4);
   var eave4=new THREE.Mesh(new THREE.BoxGeometry(w4+3.1,.16,w4+3.1),darkWood);
   eave4.position.y=lv2*3+h4+.62;g4.add(eave4);
  }
  var spire=new THREE.Mesh(new THREE.BoxGeometry(.22,2.4,.22),new THREE.MeshStandardMaterial({color:0xc8a24a,roughness:.35,metalness:.85}));
  spire.position.y=10.6;g4.add(spire);
  g4.position.set(10,0,-HZ-13);
  g4.traverse(function(o){o.castShadow=!LOW;});
  worldGroup.add(g4);
 })();
 (function(){
  var g5=new THREE.Group();
  for(var st2=0;st2<7;st2++){
   var yy=Math.sin(st2/6*Math.PI)*.9;
   var plank=new THREE.Mesh(new THREE.BoxGeometry(1.9,.16,1),wood);
   plank.position.set(0,.2+yy,(st2-3)*1);
   plank.rotation.x=Math.cos(st2/6*Math.PI)*.35;
   g5.add(plank);
  }
  var rail1=new THREE.Mesh(new THREE.BoxGeometry(.12,.12,6.6),darkWood);rail1.position.set(-.95,1.35,0);g5.add(rail1);
  var rail2=rail1.clone();rail2.position.x=.95;g5.add(rail2);
  for(var rp=0;rp<4;rp++){
   var post=new THREE.Mesh(new THREE.BoxGeometry(.12,1.1,.12),darkWood);
   post.position.set(rp%2?.95:-.95,.85,(rp<2?-2.4:2.4));g5.add(post);
  }
  g5.position.set(-HX*.55,0,HZ*.5);
  g5.traverse(function(o){o.castShadow=!LOW;});
  worldGroup.add(g5);
 })();
 (function(){
  var sand=new THREE.Mesh(new THREE.CircleGeometry(5,26),new THREE.MeshStandardMaterial({color:0xcfc5a8,roughness:1}));
  sand.rotation.x=-Math.PI/2;sand.position.set(HX*.55,.05,HZ*.5);worldGroup.add(sand);
  for(var rr=0;rr<3;rr++){
   var ring2=new THREE.Mesh(new THREE.TorusGeometry(1.1+rr*1.15,.045,4,34),new THREE.MeshBasicMaterial({color:0xb5a986}));
   ring2.rotation.x=Math.PI/2;ring2.position.set(HX*.55,.08,HZ*.5);worldGroup.add(ring2);
  }
  for(var rk=0;rk<4;rk++){
   var rock=new THREE.Mesh(new THREE.BoxGeometry(.7+Math.random()*.7,.5+Math.random()*.8,.6+Math.random()*.6),stone);
   rock.position.set(HX*.55+(Math.random()-.5)*3.4,.4,HZ*.5+(Math.random()-.5)*3.4);
   rock.rotation.y=Math.random()*3;rock.castShadow=!LOW;worldGroup.add(rock);
  }
 })();
 (function(){
  for(var fx=-HX+3;fx<=HX-3;fx+=3.2){
   [-HZ+1,HZ-1].forEach(function(fz2){
    var post2=new THREE.Mesh(new THREE.BoxGeometry(.14,.9,.14),darkWood);
    post2.position.set(fx,.45,fz2);post2.castShadow=!LOW;worldGroup.add(post2);
    var bar=new THREE.Mesh(new THREE.BoxGeometry(3.2,.09,.09),wood);
    bar.position.set(fx+1.6,.75,fz2);worldGroup.add(bar);
   });
  }
 })();
 for(var m=0;m<12;m++){
  var ma=m/12*Math.PI*2,md=130+Math.random()*30,mh=26+Math.random()*32;
  var mt=new THREE.Mesh(new THREE.ConeGeometry(28+Math.random()*16,mh,4),new THREE.MeshBasicMaterial({color:0x33203a,fog:false}));
  mt.position.set(Math.cos(ma)*md,mh/2-6,Math.sin(ma)*md);mt.rotation.y=Math.random();worldGroup.add(mt);
 }
 var sun=new THREE.Mesh(new THREE.CircleGeometry(24,20),new THREE.MeshBasicMaterial({color:0xffd9a0,fog:false,transparent:true,opacity:.92}));
 sun.position.set(-160,26,-70);sun.lookAt(0,8,0);worldGroup.add(sun);
}
function buildAmbient(){
 if(ambFX){worldGroup.remove(ambFX.pts);ambFX=null;}
 var n=LOW?90:200,arr=new Float32Array(n*3),vel=[],sp=40;
 for(var i=0;i<n;i++){arr[i*3]=(Math.random()-.5)*sp*2;arr[i*3+1]=Math.random()*20;arr[i*3+2]=(Math.random()-.5)*sp*2;
  vel.push((theme==='sengoku'||theme==='frozen')?-(.6+Math.random()*.8):(theme==='forge'?1.1+Math.random()*1.4:(theme==='ruins'?(Math.random()-.5)*.7:.35+Math.random()*.5)));}
 var g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.BufferAttribute(arr,3));
 var m=theme==='frozen'
  ?new THREE.PointsMaterial({color:0xffffff,size:.22,transparent:true,opacity:.9,depthWrite:false})
  :theme==='ruins'
  ?new THREE.PointsMaterial({color:0xd8f070,size:.2,transparent:true,opacity:.85,blending:THREE.AdditiveBlending,depthWrite:false})
  :theme==='void'
  ?new THREE.PointsMaterial({color:0xc9a8ff,size:.13,transparent:true,opacity:.6,blending:THREE.AdditiveBlending,depthWrite:false})
  :theme==='neon'
  ?new THREE.PointsMaterial({color:0x9fd8ff,size:.14,transparent:true,opacity:.55,blending:THREE.AdditiveBlending,depthWrite:false})
  :theme==='forge'
  ?new THREE.PointsMaterial({color:0xffa040,size:.2,transparent:true,opacity:.8,blending:THREE.AdditiveBlending,depthWrite:false})
  :new THREE.PointsMaterial({map:petalTex(),size:.5,transparent:true,opacity:.95,depthWrite:false});
 var pts=new THREE.Points(g,m);worldGroup.add(pts);
 ambFX={pts:pts,vel:vel,n:n};
}
var WEAPONS=[
 {name:'ENERGY SWORD',sub:'PLASMA - CAUTERIZES',style:'blade',kind:'laser',el:'plasma',color:0x37c6ff,len:1.5,wid:.09,spd:1.00,reach:3.5,cut:.30,unlocked:true},
 {name:'CRIMSON SABER',sub:'PLASMA - FAST',style:'blade',kind:'laser',el:'plasma',color:0xff2244,len:1.3,wid:.08,spd:1.45,reach:3.2,cut:.26,unlocked:true},
 {name:'VOID BLADE',sub:'PLASMA - LONG REACH',style:'blade',kind:'laser',el:'plasma',color:0xc04dff,len:2.0,wid:.1,spd:.85,reach:4.4,cut:.34,unlocked:true},
 {name:'KATANA',sub:'FOLDED STEEL - BLOODY',style:'blade',kind:'steel',el:'none',color:0xd8dde8,len:1.55,wid:.07,spd:1.25,reach:3.5,cut:.27,unlocked:true},
 {name:'ODACHI',sub:'HEAVY STEEL - WIDE ARC',style:'blade',kind:'steel',el:'none',color:0xb8bcc8,len:2.0,wid:.14,spd:.62,reach:4.3,cut:.52,unlocked:true},
 {name:'INFERNO BLADE',sub:'FIRE - BURNS THE CUT',style:'blade',kind:'steel',el:'fire',color:0xff7a1e,len:1.65,wid:.11,spd:.95,reach:3.7,cut:.36,unlocked:false},
 {name:'FROST FANG',sub:'ICE - FREEZES ON CUT',style:'blade',kind:'steel',el:'frost',color:0x9fe8ff,len:1.6,wid:.09,spd:1.05,reach:3.6,cut:.32,unlocked:false},
 {name:'STORM EDGE',sub:'SHOCK - ARCS TO OTHERS',style:'blade',kind:'laser',el:'shock',color:0xffe23a,len:1.75,wid:.1,spd:1.1,reach:3.8,cut:.34,unlocked:false},
 {name:'SPEAR',sub:'THRUST - PIERCES DEEP',style:'thrust',kind:'steel',el:'none',color:0xc8ccd8,len:2.9,wid:.1,spd:1.15,reach:5.4,cut:.30,unlocked:false},
 {name:'WAR HAMMER',sub:'SMASH - NO CUT, PURE FORCE',style:'smash',kind:'steel',el:'none',color:0x9aa3b5,len:1.7,wid:.3,spd:.55,reach:3.6,cut:.85,unlocked:false}
];
var mods={spd:1,reach:0,cut:0,move:1,fuel:1,dashCd:1,armorPierce:false,shield:0,iframe:.3,counter:false,spare:0};
function W(){var d=WEAPONS[player.wIdx];return {def:d,spd:d.spd*mods.spd,reach:d.reach+mods.reach,cut:d.cut+mods.cut};}
function buildWeapon(def,fp){
 var g=new THREE.Group();
 if(def.style==='thrust'){
  var sh=new THREE.Mesh(new THREE.BoxGeometry(.09,def.len,.09),new THREE.MeshStandardMaterial({color:0x5a4326,roughness:.85}));
  sh.position.y=.33+def.len/2;g.add(sh);
  var tp=new THREE.Mesh(new THREE.ConeGeometry(.13,.6,4),new THREE.MeshStandardMaterial({color:0xc8ccd8,roughness:.15,metalness:1}));
  tp.position.y=.33+def.len+.25;tp.rotation.y=Math.PI/4;g.add(tp);
  var bd=new THREE.Mesh(new THREE.BoxGeometry(.14,.14,.14),new THREE.MeshStandardMaterial({color:0x9a7a3a,metalness:.9,roughness:.3}));
  bd.position.y=.33+def.len-.1;g.add(bd);
  return g;
 }
 if(def.style==='smash'){
  var sh2=new THREE.Mesh(new THREE.BoxGeometry(.14,def.len,.14),new THREE.MeshStandardMaterial({color:0x3d3020,roughness:.85}));
  sh2.position.y=.33+def.len/2;g.add(sh2);
  var hd=new THREE.Mesh(new THREE.BoxGeometry(.85,.7,.72),new THREE.MeshStandardMaterial({color:0x6b7385,roughness:.5,metalness:.85}));
  hd.position.y=.33+def.len;g.add(hd);
  var band=new THREE.Mesh(new THREE.BoxGeometry(.92,.18,.8),new THREE.MeshStandardMaterial({color:0x9aa3b5,roughness:.3,metalness:.95}));
  band.position.y=.33+def.len;g.add(band);
  return g;
 }
 var h=new THREE.Mesh(new THREE.BoxGeometry(.09,.36,.09),new THREE.MeshStandardMaterial({color:def.kind==='steel'?0x2a1f16:0x222630,roughness:.7,metalness:.4}));
 h.position.y=.1;g.add(h);
 var wr=new THREE.Mesh(new THREE.BoxGeometry(.105,.06,.105),new THREE.MeshStandardMaterial({color:0x11141b,roughness:.9}));
 wr.position.y=.2;g.add(wr);
 var gu=new THREE.Mesh(new THREE.BoxGeometry(def.kind==='steel'?.3:.28,.06,def.kind==='steel'?.16:.11),new THREE.MeshStandardMaterial({color:def.kind==='steel'?0x3c3222:0x3a4055,roughness:.4,metalness:.9}));
 gu.position.y=.31;g.add(gu);
 if(def.kind==='laser'){
  var core=new THREE.Mesh(new THREE.BoxGeometry(def.wid*.7,def.len,def.wid*.45),new THREE.MeshBasicMaterial({color:0xffffff}));
  core.position.y=.33+def.len/2;g.add(core);
  var mid=new THREE.Mesh(new THREE.BoxGeometry(def.wid*1.5,def.len*1.01,def.wid*1.0),new THREE.MeshBasicMaterial({color:def.color,transparent:true,opacity:.75,blending:THREE.AdditiveBlending,depthWrite:false}));
  mid.position.copy(core.position);g.add(mid);
  var halo=new THREE.Mesh(new THREE.BoxGeometry(def.wid*2.6,def.len*1.02,def.wid*1.8),new THREE.MeshBasicMaterial({color:def.color,transparent:true,opacity:.22,blending:THREE.AdditiveBlending,depthWrite:false}));
  halo.position.copy(core.position);g.add(halo);
  var tipGlow=new THREE.Mesh(new THREE.BoxGeometry(def.wid*1.9,def.wid*1.9,def.wid*1.4),new THREE.MeshBasicMaterial({color:def.color,transparent:true,opacity:.5,blending:THREE.AdditiveBlending,depthWrite:false}));
  tipGlow.position.y=.33+def.len;g.add(tipGlow);
  if(!fp){var l=new THREE.PointLight(def.color,1.1,5.5);l.position.y=.33+def.len*.6;g.add(l);}
 } else {
  var bl=new THREE.Mesh(new THREE.BoxGeometry(def.wid,def.len,.035),new THREE.MeshStandardMaterial({color:def.color,roughness:.12,metalness:1}));
  bl.position.y=.33+def.len/2;bl.castShadow=!LOW&&!fp;g.add(bl);
  var ed=new THREE.Mesh(new THREE.BoxGeometry(def.wid*.3,def.len,.045),new THREE.MeshBasicMaterial({color:0xffffff}));
  ed.position.set(def.wid*.42,.33+def.len/2,0);g.add(ed);
  var tip2=new THREE.Mesh(new THREE.BoxGeometry(def.wid,def.wid*1.6,.035),new THREE.MeshStandardMaterial({color:def.color,roughness:.12,metalness:1}));
  tip2.position.y=.33+def.len;tip2.rotation.z=Math.PI/4;g.add(tip2);
  if(def.el!=='none'){
   var au=new THREE.Mesh(new THREE.BoxGeometry(def.wid*2.8,def.len*1.03,.1),new THREE.MeshBasicMaterial({color:def.color,transparent:true,opacity:.42,blending:THREE.AdditiveBlending,depthWrite:false}));
   au.position.y=.33+def.len/2;g.add(au);
   var s2=new THREE.Mesh(new THREE.BoxGeometry(def.wid*1.6,def.len*1.01,.06),new THREE.MeshBasicMaterial({color:def.color,transparent:true,opacity:.6,blending:THREE.AdditiveBlending,depthWrite:false}));
   s2.position.y=.33+def.len/2;g.add(s2);
   if(!fp){var l2=new THREE.PointLight(def.color,.9,5);l2.position.y=.33+def.len*.6;g.add(l2);}
  }
 }
 return g;
}
var CUTS=['head','torso','hips','armLU','armLF','armRU','armRF','legLU','legLF','legRU','legRF'];
var FATAL={head:1,torso:1,hips:1};
function vox(w,h,d,mat){var m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),mat);m.castShadow=!LOW;return m;}
var _voxTpl=new THREE.BoxGeometry(1,1,1);
function voxGrid(w,h,d,nx,ny,nz,base,accent,accentRows){
 var tp=_voxTpl.attributes.position.array,tn=_voxTpl.attributes.normal.array,tix=_voxTpl.index.array;
 var vpc=tp.length/3;
 var cw=w/nx,ch=h/ny,cd=d/nz,sh=.975;
 var cb=new THREE.Color(base),ca=new THREE.Color(accent),tmp=new THREE.Color();
 var keep=[];
 for(var ax=0;ax<nx;ax++)for(var ay=0;ay<ny;ay++)for(var az=0;az<nz;az++){
  if(ax>0&&ax<nx-1&&ay>0&&ay<ny-1&&az>0&&az<nz-1)continue;
  keep.push([ax,ay,az]);
 }
 var cubes=keep.length;
 var pos=new Float32Array(cubes*tp.length),nor=new Float32Array(cubes*tp.length),col=new Float32Array(cubes*tp.length);
 var idx=new Uint32Array(cubes*tix.length);
 var ci=0;
 for(var ki=0;ki<keep.length;ki++){
  var ix=keep[ki][0],iy=keep[ki][1],iz=keep[ki][2];
  var cx=(ix+.5)*cw-w/2,cy=(iy+.5)*ch-h/2,cz=(iz+.5)*cd-d/2;
  var isAcc=accentRows&&accentRows.indexOf(iy)>=0;
  tmp.copy(isAcc?ca:cb);
  var j=(Math.random()-.5)*.09+((ix+iy+iz)%2?-.028:.022);
  tmp.r=Math.min(1,Math.max(0,tmp.r+j));tmp.g=Math.min(1,Math.max(0,tmp.g+j));tmp.b=Math.min(1,Math.max(0,tmp.b+j));
  for(var v=0;v<vpc;v++){
   var o=ci*tp.length+v*3;
   pos[o]=tp[v*3]*cw*sh+cx;pos[o+1]=tp[v*3+1]*ch*sh+cy;pos[o+2]=tp[v*3+2]*cd*sh+cz;
   nor[o]=tn[v*3];nor[o+1]=tn[v*3+1];nor[o+2]=tn[v*3+2];
   col[o]=tmp.r;col[o+1]=tmp.g;col[o+2]=tmp.b;
  }
  for(var q3=0;q3<tix.length;q3++)idx[ci*tix.length+q3]=tix[q3]+ci*vpc;
  ci++;
 }
 var g=new THREE.BufferGeometry();
 g.setAttribute('position',new THREE.BufferAttribute(pos,3));
 g.setAttribute('normal',new THREE.BufferAttribute(nor,3));
 g.setAttribute('color',new THREE.BufferAttribute(col,3));
 g.setIndex(new THREE.BufferAttribute(idx,1));
 return g;
}
var _voxMatCache=null;
function voxMat(){
 if(!_voxMatCache)_voxMatCache=new THREE.MeshStandardMaterial({vertexColors:true,flatShading:true,roughness:.85,metalness:.2});
 return _voxMatCache;
}
var _gridCache={};
var VOX_Q=LOW?.62:1;
function voxMesh(w,h,d,nx,ny,nz,base,accent,accentRows){
 nx=Math.max(2,Math.round(nx*VOX_Q));ny=Math.max(2,Math.round(ny*VOX_Q));nz=Math.max(2,Math.round(nz*VOX_Q));
 var key=[w,h,d,nx,ny,nz,base,accent,(accentRows||[]).join('-')].join('|');
 if(!_gridCache[key])_gridCache[key]=voxGrid(w,h,d,nx,ny,nz,base,accent,accentRows);
 var m=new THREE.Mesh(_gridCache[key],voxMat());
 m.castShadow=!LOW;return m;
}
function buildChar(skin,heavy){
 var t=T(),sam=(t.armor==='samurai');
 var bodyMat=new THREE.MeshStandardMaterial({map:armorTex(skin.body,skin.accent,'limb'),roughness:.85,metalness:sam?.15:.35,flatShading:true});
 var accMat=new THREE.MeshStandardMaterial({color:skin.accent,roughness:.8,metalness:.35,flatShading:true});
 var darkMat=new THREE.MeshStandardMaterial({color:0x1b1f27,roughness:.95,flatShading:true});
 var goldMat=new THREE.MeshStandardMaterial({color:0xd9b447,roughness:.35,metalness:.9,flatShading:true});
 var eyeMat=new THREE.MeshBasicMaterial({color:skin.eye});
 var root=new THREE.Group(),body=new THREE.Group();root.add(body);
 var P={body:body};
 var hips=new THREE.Group();hips.position.y=.84;body.add(hips);P.hips=hips;
 var pelvis=voxMesh(.62,.32,.4,11,6,7,sam?0x1b1f27:skin.body,skin.accent,[]);pelvis.position.y=.05;hips.add(pelvis);
 var belt=vox(.7,.12,.44,darkMat);belt.position.y=.2;hips.add(belt);
 if(sam){var kusa=vox(.68,.36,.44,accMat);kusa.position.y=-.12;hips.add(kusa);}
 var torso=new THREE.Group();torso.position.y=.36;hips.add(torso);P.torso=torso;
 torso.add(voxMesh(.68,.62,.4,14,13,8,skin.body,skin.accent,[2]));
 if(sam){
  for(var lp=0;lp<3;lp++){var pl=vox(.7,.13,.44,accMat);pl.position.y=.16-lp*.17;torso.add(pl);}
 } else {
  var core=new THREE.Mesh(new THREE.BoxGeometry(.16,.16,.06),eyeMat);core.position.set(0,.06,.21);torso.add(core);
  var r1=vox(.08,.4,.42,darkMat);r1.position.x=-.31;torso.add(r1);
  var r2=vox(.08,.4,.42,darkMat);r2.position.x=.31;torso.add(r2);
 }
 if(heavy){var plate=vox(.82,.46,.14,goldMat);plate.position.set(0,.04,.24);torso.add(plate);P.plate=plate;}
 torso.traverse(function(o){o.castShadow=!LOW;});
 var head=new THREE.Group();head.position.y=.58;torso.add(head);P.head=head;
 head.add(voxMesh(.44,.44,.44,9,9,9,skin.body,skin.accent,[]));
 if(sam){
  var kb=vox(.5,.16,.5,darkMat);kb.position.y=.26;head.add(kb);
  var dm=vox(.4,.14,.4,accMat);dm.position.y=.38;head.add(dm);
  var h1=vox(.06,.32,.1,goldMat);h1.position.set(-.17,.48,.08);h1.rotation.z=.5;head.add(h1);
  var h2=vox(.06,.32,.1,goldMat);h2.position.set(.17,.48,.08);h2.rotation.z=-.5;head.add(h2);
  var mk=vox(.34,.18,.1,darkMat);mk.position.set(0,-.12,.2);head.add(mk);
  var e1=new THREE.Mesh(new THREE.BoxGeometry(.1,.06,.04),eyeMat);e1.position.set(-.11,.05,.23);head.add(e1);
  var e2=e1.clone();e2.position.x=.11;head.add(e2);
 } else {
  var vs=new THREE.Mesh(new THREE.BoxGeometry(.36,.1,.05),eyeMat);vs.position.set(0,.03,.23);head.add(vs);
  var br=vox(.44,.08,.08,darkMat);br.position.set(0,.13,.2);head.add(br);
  var jw=vox(.34,.1,.4,darkMat);jw.position.y=-.2;head.add(jw);
  var an=vox(.05,.26,.05,accMat);an.position.set(.16,.34,-.05);head.add(an);
  var tip3=new THREE.Mesh(new THREE.BoxGeometry(.09,.09,.09),eyeMat);tip3.position.set(.16,.5,-.05);head.add(tip3);
 }
 head.traverse(function(o){o.castShadow=!LOW;});
 function arm(sx,U,F){
  var up=new THREE.Group();up.position.set(.45*sx,.28,0);torso.add(up);
  var pad=vox(.26,.22,.36,sam?accMat:bodyMat);pad.position.y=.06;up.add(pad);
  if(sam){var sd=vox(.36,.32,.44,darkMat);sd.position.set(.06*sx,-.06,0);up.add(sd);}
  up.add((function(){var m=voxMesh(.19,.42,.19,6,12,6,skin.body,skin.accent,[]);m.position.y=-.24;return m;})());
  var fo=new THREE.Group();fo.position.y=-.46;up.add(fo);
  var el=vox(.21,.1,.21,darkMat);el.position.y=.02;fo.add(el);
  var lo=voxMesh(.17,.4,.17,6,12,6,sam?0x1b1f27:skin.accent,skin.body,[]);lo.position.y=-.22;fo.add(lo);
  var hn=voxMesh(.19,.16,.19,5,4,5,sam?skin.body:0x1b1f27,skin.accent,[]);hn.position.y=-.45;fo.add(hn);
  var mount=new THREE.Group();mount.position.set(0,-.46,.06);mount.rotation.set(1.15,0,0);fo.add(mount);
  P[U]=up;P[F]=fo;P[F+'Mount']=mount;
 }
 arm(-1,'armLU','armLF');arm(1,'armRU','armRF');
 function leg(sx,U,F){
  var up=new THREE.Group();up.position.set(.19*sx,-.02,0);hips.add(up);
  var th=voxMesh(.21,.44,.21,6,12,6,skin.body,skin.accent,[]);th.position.y=-.24;up.add(th);
  var fo=new THREE.Group();fo.position.y=-.48;up.add(fo);
  var kn=vox(.23,.1,.23,darkMat);kn.position.y=.02;fo.add(kn);
  var sh=voxMesh(.19,.42,.19,6,12,6,sam?0x1b1f27:skin.accent,skin.body,[]);sh.position.y=-.24;fo.add(sh);
  var ft=voxMesh(.22,.12,.32,6,3,7,0x1b1f27,skin.accent,[]);ft.position.set(0,-.46,.06);fo.add(ft);
  P[U]=up;P[F]=fo;
 }
 leg(-1,'legLU','legLF');leg(1,'legRU','legRF');
 var jp=vox(.44,.5,.22,darkMat);jp.position.set(0,.1,-.34);torso.add(jp);
 var fl=new THREE.Sprite(new THREE.SpriteMaterial({map:glowTex(sam?0xff9a3c:0x37c6ff),transparent:true,opacity:0,blending:THREE.AdditiveBlending,depthWrite:false}));
 fl.scale.set(.7,1.3,1);fl.position.set(0,-.4,-.36);torso.add(fl);P.flame=fl;
 return {root:root,P:P};
}
function sanitize(P){
 for(var k in P){
  var o=P[k];
  if(!o||!o.rotation)continue;
  if(!isFinite(o.rotation.x)||!isFinite(o.rotation.y)||!isFinite(o.rotation.z))o.rotation.set(0,0,0);
  if(o.position&&(!isFinite(o.position.x)||!isFinite(o.position.y)||!isFinite(o.position.z)))o.position.set(0,0,0);
 }
}
function alive(h,n){var p=h.P[n];return !h.lost[n]&&p&&p.parent;}
function canWalk(h){return alive(h,'legLU')||alive(h,'legRU');}
function bothLegs(h){return alive(h,'legLU')&&alive(h,'legRU');}
var debris=[],particles=[],decals=[],arrows=[],pickups=[],chunks=[];
var CHUNK_GEO=new THREE.BoxGeometry(1,1,1);
var chunkBudget=LOW?700:3200;
function chunkCount(){var used=0;for(var i=0;i<chunks.length;i++)used+=chunks[i].n;return used;}
function voxelShatter(center,size,color,n,impulse,burn,cube){
 n=Math.max(4,Math.round(n*(LOW?.45:1)));
 if(chunkCount()+n>chunkBudget)n=Math.max(4,chunkBudget-chunkCount());
 if(n<=0)return;
 var col=new THREE.Color(color);
 var mat=new THREE.MeshStandardMaterial({color:col,flatShading:true,roughness:.9,metalness:.15,
  emissive:burn?new THREE.Color(0xff5a0a):new THREE.Color(0x000000),emissiveIntensity:burn?1.1:0,
  transparent:true,opacity:1});
 var im=new THREE.InstancedMesh(CHUNK_GEO,mat,n);
 im.frustumCulled=false;im.castShadow=false;
 var items=[];
 for(var i=0;i<n;i++){
  var s2=(cube||.062)*(.7+Math.random()*.7);
  var pos=new THREE.Vector3(
   center.x+(Math.random()-.5)*size.x,
   center.y+(Math.random()-.5)*size.y,
   center.z+(Math.random()-.5)*size.z);
  var vel=new THREE.Vector3((Math.random()-.5)*5.5,1.5+Math.random()*5.5,(Math.random()-.5)*5.5);
  if(impulse)vel.addScaledVector(impulse,.55+Math.random()*.75);
  items.push({p:pos,v:vel,s:s2,
   r:new THREE.Euler(Math.random()*6,Math.random()*6,Math.random()*6),
   w:new THREE.Vector3((Math.random()-.5)*14,(Math.random()-.5)*14,(Math.random()-.5)*14),
   rest:false});
 }
 scene.add(im);
 chunks.push({im:im,items:items,n:n,life:burn?5.5:4.5,burn:burn?3.2:0,mat:mat,
  dummy:new THREE.Object3D()});
}
function shatterNode(obj,color,n,impulse,burn){
 var box=new THREE.Box3().setFromObject(obj);
 if(!isFinite(box.min.x))return;
 var c=box.getCenter(new THREE.Vector3()),sz=box.getSize(new THREE.Vector3());
 sz.x=Math.max(.15,sz.x);sz.y=Math.max(.15,sz.y);sz.z=Math.max(.15,sz.z);
 voxelShatter(c,sz,color,n,impulse,burn);
}
var shakeAmt=0,hitStop=0,slowmo=0;
function shake(a){shakeAmt=Math.min(1,shakeAmt+a);}
function burst(pos,color,n,spread,grav,size,dir){
 if(LOW)n=Math.max(6,(n*.6)|0);
 var arr=new Float32Array(n*3),vels=[];
 for(var i=0;i<n;i++){arr[i*3]=pos.x;arr[i*3+1]=pos.y;arr[i*3+2]=pos.z;
  var v=new THREE.Vector3((Math.random()-.5)*spread,Math.random()*spread*.8,(Math.random()-.5)*spread);
  if(dir)v.addScaledVector(dir,spread*.7);
  vels.push(v);}
 var g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.BufferAttribute(arr,3));
 var p=new THREE.Points(g,new THREE.PointsMaterial({color:color,size:size||.1,transparent:true,opacity:1,
  blending:grav?THREE.NormalBlending:THREE.AdditiveBlending,depthWrite:false}));
 scene.add(p);particles.push({pts:p,vels:vels,life:1.2,grav:grav});
}
function decal(pos,color,a,b){
 var s=(a+Math.random()*b)*2;
 var m=new THREE.Mesh(new THREE.PlaneGeometry(s,s),new THREE.MeshBasicMaterial({color:color,transparent:true,opacity:.85,depthWrite:false}));
 m.rotation.x=-Math.PI/2;m.rotation.z=Math.random()*3;
 m.position.set(pos.x,.19+decals.length*.0004,pos.z);
 scene.add(m);decals.push(m);
 if(decals.length>(LOW?24:52))scene.remove(decals.shift());
}
function cutFlare(pos,color,sc,cutDir){
 if(pos.distanceTo(camera.position)<1.6)return;
 var m=new THREE.Mesh(new THREE.PlaneGeometry(Math.min(sc||1.6,2),.12),
  new THREE.MeshBasicMaterial({color:color,transparent:true,opacity:.9,blending:THREE.AdditiveBlending,depthWrite:false,side:THREE.DoubleSide}));
 m.position.copy(pos);m.lookAt(camera.position);
 if(cutDir){
  var camR=new THREE.Vector3().setFromMatrixColumn(camera.matrixWorld,0);
  var camU=new THREE.Vector3().setFromMatrixColumn(camera.matrixWorld,1);
  m.rotateZ(Math.atan2(cutDir.dot(camU),cutDir.dot(camR)));
 }
 scene.add(m);particles.push({pts:m,life:.35,fadeMesh:true});
}
var TRAIL_MAX=20,trailGeo=new THREE.BufferGeometry();
var trailPos=new Float32Array(TRAIL_MAX*6*3);
trailGeo.setAttribute('position',new THREE.BufferAttribute(trailPos,3));
var trailMat=new THREE.MeshBasicMaterial({color:0xffffff,transparent:true,opacity:0,side:THREE.DoubleSide,blending:THREE.AdditiveBlending,depthWrite:false});
var trailMesh=new THREE.Mesh(trailGeo,trailMat);trailMesh.frustumCulled=false;trailMesh.visible=false;scene.add(trailMesh);
var trailPts=[];
function pushTrail(a,b){
 trailPts.push({a:a.clone(),b:b.clone()});
 if(trailPts.length>TRAIL_MAX)trailPts.shift();
 var idx=0;
 for(var i=0;i<trailPts.length-1;i++){
  var p0=trailPts[i],p1=trailPts[i+1],q=[p0.a,p0.b,p1.b,p0.a,p1.b,p1.a];
  for(var k=0;k<6;k++){trailPos[idx++]=q[k].x;trailPos[idx++]=q[k].y;trailPos[idx++]=q[k].z;}
 }
 for(;idx<trailPos.length;idx++)trailPos[idx]=0;
 trailGeo.setDrawRange(0,Math.max(0,(trailPts.length-1)*6));
 trailGeo.attributes.position.needsUpdate=true;
 trailMesh.visible=true;
}
function goreAt(wp,def,cutDir){
 var laser=(def.kind==='laser');
 if(laser){burst(wp,def.color,26,6,false,.12,cutDir);burst(wp,0xffffff,12,3,false,.08);sfxCut('laser');}
 else if(def.el==='fire'){burst(wp,0xff8a1e,26,5,false,.15,cutDir);decal(wp,0x1b0f06,.2,.3);sfxCut('metal');}
 else if(def.el==='frost'){burst(wp,0x9fe8ff,26,4.5,false,.13,cutDir);sfxCut('metal');}
 else if(def.el==='shock'){burst(wp,0xffe23a,30,7,false,.12,cutDir);sfxCut('laser');}
 else if(T().gore==='blood'){
  burst(wp,0xaa0a18,46,5,true,.13,cutDir);burst(wp,0x660410,28,3.5,true,.1);
  decal(new THREE.Vector3(wp.x,0,wp.z),0x7a0510,.25,.35);sfxCut('blood');
 } else {burst(wp,0xffcc66,28,5,false,.12,cutDir);burst(wp,0x99aabb,18,3.5,true,.09);sfxCut('metal');}
}
var camMode='third',running=false,dead=false,paused=false;
var wave=1,kills=0,waveKills=0,waveNeed=3;
var keys={};
var player={pos:new THREE.Vector3(0,0,8),vel:new THREE.Vector3(),yaw:0,pitch:0,fuel:100,
 onGround:true,wIdx:0,dashCd:0,model:null,P:null,weapon:null,fpRig:null,fpWeapon:null,blocking:false,blockT:0,dashT:0,stripped:{},burnParts:{},
 hand:'R',lost:{},crawl:false,hop:false,iFrames:0};
var swing={t:0,dur:0,ang:0,done:false,cx:1,cy:0,style:'blade',alt:false,forced:null};
var enemies=[],touchMove={x:0,y:0},touchJet=false,aimBuf={x:1,y:0},aimAge=99;
var flying=[],combo=0,comboT=0,weaponlessT=0;
function fwdVec(){return new THREE.Vector3(-Math.sin(player.yaw),0,-Math.cos(player.yaw));}
function rightVec(){var f=fwdVec();return new THREE.Vector3(-f.z,0,f.x);}
function aimAngle(){
 var x=aimBuf.x,y=-aimBuf.y;
 if(Math.abs(x)<.001&&Math.abs(y)<.001)return 0;
 return Math.atan2(y,x);
}
function handMount(){return player.hand==='R'?player.P.armRFMount:player.P.armLFMount;}
function handUpper(){return player.hand==='R'?player.P.armRU:player.P.armLU;}
function handFore(){return player.hand==='R'?player.P.armRF:player.P.armLF;}
function hasHand(){
 var u=player.hand==='R'?'armRU':'armLU',f=player.hand==='R'?'armRF':'armLF';
 return alive(player,u)&&alive(player,f);
}
function attachWeapon(){
 var def=WEAPONS[player.wIdx];
 if(player.weapon&&player.weapon.parent)player.weapon.parent.remove(player.weapon);
 player.weapon=buildWeapon(def,false);
 var mount=handMount();
 if(hasHand()&&mount)mount.add(player.weapon);
 if(player.fpRig)fpScene.remove(player.fpRig);
 var rig=new THREE.Group(),t=T(),sk=t.player,sam=(t.armor==='samurai');
 var am=new THREE.MeshStandardMaterial({map:armorTex(sk.body,sk.accent,'limb'),roughness:.85,metalness:.3,flatShading:true});
 var cm=new THREE.MeshStandardMaterial({color:sk.accent,roughness:.8,flatShading:true});
 var arm=new THREE.Mesh(new THREE.BoxGeometry(.15,.52,.15),am);arm.position.set(0,-.3,0);arm.rotation.x=.35;rig.add(arm);
 var cuff=new THREE.Mesh(new THREE.BoxGeometry(.17,.15,.17),cm);cuff.position.set(0,-.05,.02);rig.add(cuff);
 var gl=new THREE.Mesh(new THREE.BoxGeometry(.16,.13,.16),new THREE.MeshStandardMaterial({color:sam?0x2a2118:0x1b1f27,roughness:.9,flatShading:true}));
 gl.position.set(0,-.16,.03);rig.add(gl);
 var mount2=new THREE.Group();mount2.rotation.set(1.05,0,-.12);mount2.position.set(0,-.1,.02);rig.add(mount2);
 var w=buildWeapon(def,true);mount2.add(w);
 player.fpWeapon=w;
 rig.position.set(.3,-.3,-.55);fpScene.add(rig);player.fpRig=rig;
 trailMat.color.setHex(def.kind==='laser'?def.color:0xffffff);
 document.getElementById('swname').textContent=hasHand()?def.name:'NO WEAPON';
 document.getElementById('swordsub').textContent=hasHand()?def.sub:'WALK OVER YOUR WEAPON';
 humSound(def.kind==='laser'&&hasHand(),def.kind==='laser'?60+player.wIdx*8:60);
}
function rebuildPlayer(){
 if(player.model)scene.remove(player.model);
 var h=buildChar(T().player,false);
 player.model=h.root;player.P=h.P;scene.add(h.root);
 for(var i=0;i<CUTS.length;i++){var n=CUTS[i];
  if(player.lost[n]&&h.P[n]&&h.P[n].parent)h.P[n].parent.remove(h.P[n]);}
 attachWeapon();updateBodyHud();
}
function updateBodyHud(){
 for(var i=0;i<CUTS.length;i++){
  var n=CUTS[i],id='bp'+n.charAt(0).toUpperCase()+n.slice(1);
  var el=document.getElementById(id);
  if(el)el.className='bp'+(player.lost[n]?' off':'');
 }
}
var TYPES={
 sword :{skin:'sword', speed:3.0,scale:1.00,reach:3.0,cd:1.35,w:3,heavy:false},
 spear :{skin:'spear', speed:2.6,scale:1.00,reach:4.8,cd:1.8, w:8,heavy:false,thrust:true},
 archer:{skin:'archer',speed:2.3,scale:1.00,reach:22, cd:2.3, w:3,heavy:false,ranged:true},
 jet   :{skin:'jet',   speed:3.5,scale:1.00,reach:3.1,cd:1.5, w:1,heavy:false,flies:true},
 hammer:{skin:'hammer',speed:2.0,scale:1.45,reach:3.7,cd:2.2, w:9,heavy:true,smash:true},
 shield:{skin:'shield',speed:2.2,scale:1.05,reach:3.0,cd:1.7, w:3,heavy:false,shield:2},
 dual  :{skin:'dual',  speed:3.4,scale:.95, reach:2.9,cd:.85, w:1,heavy:false,dual:true},
 ninja :{skin:'ninja', speed:4.4,scale:.9,  reach:2.8,cd:1.1, w:3,heavy:false,dashes:true},
 bomber:{skin:'bomber',speed:3.8,scale:.95, reach:2.4,cd:99,  w:3,heavy:false,explodes:true},
 pike  :{skin:'pike',  speed:2.2,scale:1.15,reach:6.0,cd:2.0, w:8,heavy:false,thrust:true},
 colossus:{skin:'colossus',speed:1.7,scale:2.2,reach:5.0,cd:2.6,w:9,heavy:true,smash:true,boss:true}
};
function rosterPick(){
 var pool=['sword'];
 if(wave>=2)pool.push('sword','spear');
 if(wave>=3)pool.push('archer','shield');
 if(wave>=4)pool.push('jet','spear','ninja');
 if(wave>=5)pool.push('hammer','dual');
 if(wave>=6)pool.push('bomber','pike','shield');
 if(wave>=8)pool.push('hammer','jet','archer','dual','ninja');
 return pool[(Math.random()*pool.length)|0];
}
function spawnEnemy(force){
 var t=T(),key=force||rosterPick(),ty=TYPES[key];
 var h=buildChar(t.skins[ty.skin],ty.heavy);
 h.root.position.copy(spawnPoint());
 if(ty.flies)h.root.position.y=3.5;
 h.root.scale.setScalar(ty.scale);
 var w=buildWeapon(WEAPONS[ty.w],false);
 h.P.armRFMount.add(w);
 if(ty.dual){var w2=buildWeapon(WEAPONS[ty.w],false);h.P.armLFMount.add(w2);}
 if(ty.shield){
  var sg=new THREE.Group();
  var face=new THREE.Mesh(new THREE.BoxGeometry(1.15,1.5,.16),
   new THREE.MeshStandardMaterial({color:t.armor==='samurai'?0x6b5a3a:0x8d97a8,roughness:.6,metalness:.6,flatShading:true}));
  sg.add(face);
  var boss1=new THREE.Mesh(new THREE.BoxGeometry(.32,.32,.12),
   new THREE.MeshStandardMaterial({color:0xd9b447,roughness:.35,metalness:.9,flatShading:true}));
  boss1.position.z=.14;sg.add(boss1);
  sg.traverse(function(o){o.castShadow=!LOW;});
  sg.position.set(0,-.5,.3);sg.rotation.x=Math.PI/2;
  h.P.armLF.add(sg);h.P.shieldMesh=sg;
 }
 if(ty.explodes){
  var pack=new THREE.Mesh(new THREE.BoxGeometry(.6,.5,.4),
   new THREE.MeshStandardMaterial({color:0x992200,emissive:0x441100,roughness:.7,flatShading:true}));
  pack.position.set(0,.05,-.36);h.P.torso.add(pack);
  var lamp=new THREE.Mesh(new THREE.BoxGeometry(.16,.16,.16),new THREE.MeshBasicMaterial({color:0xff2200}));
  lamp.position.set(0,.36,-.36);h.P.torso.add(lamp);h.P.fuseLamp=lamp;
 }
 if(ty.boss){
  var horn=new THREE.Mesh(new THREE.BoxGeometry(.1,.7,.16),
   new THREE.MeshStandardMaterial({color:0xd9b447,roughness:.3,metalness:.95,flatShading:true}));
  horn.position.set(0,.7,0);h.P.head.add(horn);
 }
 scene.add(h.root);
 var e={root:h.root,P:h.P,ty:ty,key:key,lost:{},plateHp:ty.heavy?(ty.boss?3:1):0,
  shieldHp:ty.shield||0,atkT:1+Math.random(),swing:0,hitDone:false,gone:false,walkT:Math.random()*6,
  slow:0,burn:0,stagger:0,crawl:false,hop:false,fly:!!ty.flies,bob:Math.random()*6,cutAng:0,
  dashT:2+Math.random()*2,fuse:-1,comboLeft:0};
 enemies.push(e);
 burst(h.root.position.clone().add(new THREE.Vector3(0,1,0)),ty.boss?0xff8a2a:0xffffff,ty.boss?40:18,ty.boss?7:5,false,.14);
 if(ty.boss){showMsg('COLOSSUS',1600);tone(.9,90,45,.4,'sawtooth');}
}
function severNode(holder,name,def,push,cutDir,pickupIdx){
 var p=holder.P[name];
 if(!p||!p.parent||holder.lost[name])return false;
 var wp=new THREE.Vector3();p.getWorldPosition(wp);
 var away=push?push.clone().normalize():new THREE.Vector3(Math.random()-.5,0,Math.random()-.5).normalize();
 away.multiplyScalar(4.5+Math.random()*3);away.y=4.2+Math.random()*3.4;
 if(cutDir)away.addScaledVector(cutDir,4.6);
 var capCol=def.kind==='laser'?def.color:(def.el==='fire'?0x2a0f04:(T().gore==='blood'?0x4a0008:0x40474f));
 var cap=new THREE.Mesh(new THREE.BoxGeometry(.34,.05,.34),new THREE.MeshBasicMaterial({color:capCol}));
 cap.position.y=.02;p.add(cap);
 scene.attach(p);
 var burning=(def.el==='fire');
 var skinCol=(holder===player)?T().player.body:((holder.ty&&T().skins[holder.ty.skin])?T().skins[holder.ty.skin].body:0x8a93a8);
 var big={head:1,torso:1,hips:1};
 var sprayN=big[name]?54:32;
 voxelShatter(wp.clone(),new THREE.Vector3(.34,.24,.34),skinCol,sprayN,
  cutDir?cutDir.clone().multiplyScalar(2.4):away.clone().normalize(),burning);
 var rec={obj:p,vel:away,angVel:new THREE.Vector3((Math.random()-.5)*11,(Math.random()-.5)*11,(Math.random()-.5)*11),
  life:9,burn:burning?3:0,
  crumble:pickupIdx==null?(1.1+Math.random()*.8):0,
  crumbleN:big[name]?(name==='hips'?620:440):230,
  crumbleCol:skinCol,crumbleBurn:burning};
 if(pickupIdx!=null){rec.life=999;rec.pickup=true;rec.idx=pickupIdx;pickups.push(rec);}
 debris.push(rec);
 holder.lost[name]=true;
 var kids={armLU:['armLF'],armRU:['armRF'],legLU:['legLF'],legRU:['legRF'],
  torso:['head','armLU','armLF','armRU','armRF'],hips:['torso','head','armLU','armLF','armRU','armRF','legLU','legLF','legRU','legRF']};
 if(kids[name])for(var i=0;i<kids[name].length;i++)holder.lost[kids[name][i]]=true;
 goreAt(wp,def,cutDir);
 cutFlare(wp,def.kind==='laser'?def.color:(T().gore==='blood'?0xff3344:0xffd280),1.7,cutDir);
 return true;
}
function enemyDown(e,def,push,cutDir){
 if(e.gone)return;
 e.gone=true;
 var chunk=e.P.hips;
 if(chunk&&chunk.parent&&!e.lost.hips)severNode(e,'hips',def,push,cutDir);
 else{
  var t2=e.P.torso;
  if(t2&&t2.parent&&!e.lost.torso)severNode(e,'torso',def,push,cutDir);
 }
 scene.remove(e.root);
 kills++;waveKills++;
 combo=(comboT>0)?combo+1:1;comboT=3.2;
 document.getElementById('kills').textContent='KILLS '+kills+(combo>1?'   x'+combo:'');
 if(combo>=3){showMsg(combo+' IN A ROW',700);tone(.2,400+combo*90,900+combo*90,.16,'triangle');}
 showMsg(['SLICED!','CUT DOWN!','CLEAN CUT!','BISECTED!','FINISHED!'][Math.random()*5|0],520);
 sfxKill();shake(.35);hitStop=Math.max(hitStop,.05);slowmo=Math.max(slowmo,.22);
}
var PART_R={head:.26,torso:.36,hips:.32,armLU:.17,armLF:.16,armRU:.17,armRF:.16,legLU:.18,legLF:.17,legRU:.18,legRF:.17};
function momentum(){
 var sp=Math.hypot(player.vel.x,player.vel.z);
 var m=.8+Math.min(1,sp/11)*.6;
 if(player.dashT>0)m+=.42;
 if(!player.onGround&&swing.cy<-.2)m+=.22;
 var wdef=WEAPONS[player.wIdx];
 m*=(wdef.style==='smash')?1.5:(1+wdef.cut*.5);
 return m;
}
function applyCut(holder,origin,fwd,cutDir,normal,band,reach,def,pen,scale){
 var order=['armLF','armRF','legLF','legRF','armLU','armRU','legLU','legRU','head','torso','hips'];
 var sever=[],graze=[],sc=scale||1;
 for(var i=0;i<order.length;i++){
  var n=order[i];
  if(holder.lost[n])continue;
  var p=holder.P[n];if(!p||!p.parent)continue;
  var wp=new THREE.Vector3();p.getWorldPosition(wp);
  if(!isFinite(wp.x)||!isFinite(wp.y)||!isFinite(wp.z))continue;
  var rad=(PART_R[n]||.2)*sc;
  var d=wp.clone().sub(origin);
  var da=d.dot(fwd);
  if(da<-.6-rad||da>reach+rad)continue;
  if(Math.abs(d.dot(cutDir))>reach*.85+rad)continue;
  var off=Math.abs(d.dot(normal));
  if(off>band+rad)continue;
  var core=rad*.62;
  var stripped=holder.stripped&&holder.stripped[n];
  var reachCore=band*(pen||1)+(stripped?rad*.3:0);
  if(off<=core+reachCore-rad*.35)sever.push(n);
  else graze.push(n);
 }
 return {sever:sever,graze:graze};
}
function grazeHit(holder,name,def,cutDir,scale){
 var p=holder.P[name];if(!p||!p.parent)return;
 var wp=new THREE.Vector3();p.getWorldPosition(wp);
 var skinCol=(holder===player)?T().player.body:((holder.ty&&T().skins[holder.ty.skin])?T().skins[holder.ty.skin].body:0x8a93a8);
 var burning=(def.el==='fire');
 voxelShatter(wp,new THREE.Vector3(.3,.3,.3),skinCol,burning?10:7,
  cutDir?cutDir.clone().multiplyScalar(1.6):null,burning);
 cutFlare(wp,def.kind==='laser'?def.color:0xffe0a0,.9,cutDir);
 holder.stripped=holder.stripped||{};
 holder.stripped[name]=true;
 if(burning){
  holder.burnParts=holder.burnParts||{};
  holder.burnParts[name]=Math.max(holder.burnParts[name]||0,2.6);
 }
 if(def.kind==='laser')sfxCut('laser');else noise(.14,5200,2200,5,.16);
}
function segDist(q,a,b){
 var ab=b.clone().sub(a),t=ab.lengthSq();
 if(t<1e-9)return q.distanceTo(a);
 var h=Math.max(0,Math.min(1,q.clone().sub(a).dot(ab)/t));
 return q.distanceTo(a.clone().addScaledVector(ab,h));
}
function bladeSweep(){
 if(!player.weapon||!hasHand())return;
 var w=W(),def=w.def;
 player.model.updateMatrixWorld(true);
 var A=new THREE.Vector3(0,.3,0),B=new THREE.Vector3(0,.33+def.len*1.03,0);
 player.weapon.localToWorld(A);player.weapon.localToWorld(B);
 if(!isFinite(A.x)||!isFinite(B.x))return;
 var pA=swing.pA||A.clone(),pB=swing.pB||B.clone();
 var sweep=B.clone().sub(pB);
 var bladeDir=B.clone().sub(A).normalize();
 var cutDir=sweep.lengthSq()>1e-6?sweep.clone().normalize():rightVec();
 var normal=new THREE.Vector3().crossVectors(bladeDir,cutDir);
 if(normal.lengthSq()<1e-6)normal.copy(fwdVec());else normal.normalize();
 var pen=momentum(),thick=.13+w.cut*.35;
 swing.pA=A.clone();swing.pB=B.clone();
 swing.hit=swing.hit||{};
 for(var i=0;i<enemies.length;i++){
  var e=enemies[i];if(e.gone)continue;
  if(e.root.position.distanceTo(player.pos)>w.reach+3)continue;
  var key=i+'|';
  if(e.swing>0&&!e.hitDone&&!e.ty.ranged&&!swing.hit['clash'+i]){
   var ep5=new THREE.Vector3();
   if(e.P.armRFMount){e.P.armRFMount.getWorldPosition(ep5);
    if(segDist(ep5,A,B)<.75){
     swing.hit['clash'+i]=1;
     burst(ep5,0xffe27a,34,6,false,.14);cutFlare(ep5,0xfff0b0,1.4,cutDir);
     sfxClang();shake(.28);hitStop=Math.max(hitStop,.06);
     e.stagger=.75;e.swing=0;e.hitDone=true;
     player.vel.addScaledVector(fwdVec(),-6);
     showMsg('BLADES CLASH',600);continue;
    }}
  }
  var order=['armLF','armRF','legLF','legRF','armLU','armRU','legLU','legRU','head','torso','hips'];
  var sc=e.ty.scale,didFatal=false;
  for(var k=0;k<order.length;k++){
   var n=order[k];
   if(e.lost[n]||swing.hit[key+n])continue;
   var pnode=e.P[n];if(!pnode||!pnode.parent)continue;
   var wp=new THREE.Vector3();pnode.getWorldPosition(wp);
   if(!isFinite(wp.x))continue;
   var rad=(PART_R[n]||.2)*sc;
   var dmin=1e9;
   for(var t2=0;t2<=1.0001;t2+=.25){
    var sa=pA.clone().lerp(A,t2),sb=pB.clone().lerp(B,t2);
    var dd=segDist(wp,sa,sb);
    if(dd<dmin)dmin=dd;
   }
   if(dmin>rad+thick)continue;
   swing.hit[key+n]=1;
   burst(wp.clone(),def.kind==='laser'?def.color:0xffe0a0,4,1.2,false,.07);
   var stripped=e.stripped&&e.stripped[n];
   var coreHit=(dmin<rad*(.72+pen*.28)+(stripped?rad*.25:0));
   if(!coreHit){grazeHit(e,n,def,cutDir,sc);shake(.07);continue;}
   if(e.ty.heavy&&e.plateHp>0&&!mods.armorPierce&&(n==='torso'||n==='head'||n==='hips')&&pen<1.7){
    var bpz=wp.clone();
    burst(bpz,0xffd24a,20,4,false,.11);cutFlare(bpz,0xffe27a,1.2,cutDir);
    e.plateHp--;e.stagger=.35;sfxClang();shake(.14);
    if(e.plateHp<=0&&e.P.plate&&e.P.plate.parent){e.P.plate.parent.remove(e.P.plate);showMsg('ARMOUR BROKEN',700);}
    continue;
   }
   if(def.el==='frost')e.slow=2.6;
   if(def.el==='fire')e.burn=Math.max(e.burn,3);
   if(def.el==='shock')chainShock(e,def);
   var push=e.root.position.clone().sub(player.pos).setY(0);
   if(FATAL[n]){
    severNode(e,n,def,push,cutDir);
    enemyDown(e,def,push,cutDir);
    didFatal=true;break;
   }
   var drops=((n==='armRU'||n==='armRF')&&!e.lost.armRF)?e.ty.w:null;
   severNode(e,n,def,push,cutDir,drops);
   e.stagger=.4;
   if(!canWalk(e)){e.crawl=true;e.hop=false;}else if(!bothLegs(e))e.hop=true;
   if(!canWalk(e)&&!alive(e,'armLU')&&!alive(e,'armRU')){enemyDown(e,def,push,cutDir);didFatal=true;break;}
   shake(.2);hitStop=Math.max(hitStop,.045);
  }
  if(didFatal)continue;
 }
}
function resolveSwing(){
 if(!hasHand()||!player.weapon)return;
 var w=W(),def=w.def;
 var f=fwdVec();
 var camR=new THREE.Vector3().setFromMatrixColumn(camera.matrixWorld,0).normalize();
 var camU=new THREE.Vector3().setFromMatrixColumn(camera.matrixWorld,1).normalize();
 var cutDir=camR.clone().multiplyScalar(Math.cos(swing.ang)).addScaledVector(camU,Math.sin(swing.ang)).normalize();
 var normal=new THREE.Vector3().crossVectors(cutDir,f).normalize();
 var origin=player.pos.clone().add(new THREE.Vector3(0,eyeHeight()-.1,0)).addScaledVector(f,.35);
 if(def.style==='thrust'){cutDir=camU.clone();normal=camR.clone();}
 var band=(def.style==='thrust')?.35:w.cut;
 var any=false;
 for(var i=0;i<enemies.length;i++){
  var e=enemies[i];if(e.gone)continue;
  var rel=e.root.position.clone().sub(player.pos);
  if(rel.dot(f)<-1)continue;
  if(Math.hypot(rel.x,rel.z)>w.reach+1.6)continue;
  var push=e.root.position.clone().sub(player.pos).setY(0);
  if(def.style==='smash'){
   if(Math.hypot(rel.x,rel.z)>w.reach)continue;
   if(rel.clone().setY(0).normalize().dot(f)<.25)continue;
   any=true;
   e.stagger=1.1;
   e.root.position.addScaledVector(push.clone().normalize(),1.2);
   e.vy=12;
   var wp2=e.root.position.clone().add(new THREE.Vector3(0,1.2,0));
   burst(wp2,0xffd24a,26,7,false,.13);
   sfxClang();shake(.4);hitStop=Math.max(hitStop,.07);
   var limbs=['armLF','armRF','legLF','legRF','armLU','legLU'];
   var pool=limbs.filter(function(n){return !e.lost[n]&&e.P[n]&&e.P[n].parent;});
   if(pool.length)severNode(e,pool[(Math.random()*pool.length)|0],def,push,null);
   else enemyDown(e,def,push,null);
   if(e.P.plate&&e.P.plate.parent&&e.plateHp>0){e.plateHp=0;e.P.plate.parent.remove(e.P.plate);showMsg('ARMOUR SHATTERED',700);}
   continue;
  }
  if(e.swing>0&&!e.hitDone&&e.ty&&!e.ty.ranged&&Math.hypot(rel.x,rel.z)<w.reach+.6){
   var mid=player.pos.clone().add(e.root.position).multiplyScalar(.5).add(new THREE.Vector3(0,1.35,0));
   burst(mid,0xffe27a,34,6,false,.14);burst(mid,0xffffff,16,4,false,.1);
   cutFlare(mid,0xfff0b0,1.4,cutDir);
   sfxClang();shake(.28);hitStop=Math.max(hitStop,.06);
   e.stagger=.75;e.swing=0;e.hitDone=true;
   player.vel.addScaledVector(f,-7);
   e.root.position.addScaledVector(f,.5);
   showMsg('BLADES CLASH',600);
   any=true;continue;
  }
  var pen=momentum();
  var res=applyCut(e,origin,f,cutDir,normal,band,w.reach,def,pen,e.ty.scale);
  var names=res.sever;
  if(!names.length&&res.graze.length){
   for(var gi=0;gi<res.graze.length&&gi<2;gi++)grazeHit(e,res.graze[gi],def,cutDir,e.ty.scale);
   e.stagger=.12;shake(.08);any=true;
   if(pen<.95&&Math.random()<.5)showMsg('TOO SHALLOW - DASH INTO IT',700);
   continue;
  }
  if(!names.length)continue;
  if(e.shieldHp>0&&e.P.shieldMesh&&e.P.shieldMesh.parent){
   var facing=e.root.position.clone().sub(player.pos).setY(0).normalize().dot(f)>.35;
   var highOnly=names.every(function(n){return n!=='legLU'&&n!=='legLF'&&n!=='legRU'&&n!=='legRF';});
   if(facing&&highOnly&&def.style!=='smash'){
    var sp2=new THREE.Vector3();e.P.shieldMesh.getWorldPosition(sp2);
    burst(sp2,0xffe27a,22,4,false,.12);cutFlare(sp2,0xfff0b0,1.3,cutDir);
    e.shieldHp--;e.stagger=.4;sfxClang();shake(.16);any=true;
    if(e.shieldHp<=0){
     scene.attach(e.P.shieldMesh);
     debris.push({obj:e.P.shieldMesh,vel:push.clone().normalize().multiplyScalar(5).setY(4),
      angVel:new THREE.Vector3(6,4,5),life:8});
     e.P.shieldMesh=null;showMsg('SHIELD BROKEN',700);
    }
    continue;
   }
  }
  if(e.ty.heavy&&e.plateHp>0&&!mods.armorPierce){
   var vital=names.filter(function(n){return n==='torso'||n==='head'||n==='hips';});
   var limbsGone=(e.lost.armLU&&e.lost.armRU)||(e.lost.legLU&&e.lost.legRU);
   if(vital.length&&!limbsGone&&pen<1.7){
    names=names.filter(function(n){return n!=='torso'&&n!=='head'&&n!=='hips';});
    if(!names.length){
     var bp=e.root.position.clone().add(new THREE.Vector3(0,1.4*e.ty.scale,0));
     burst(bp,0xffd24a,20,4,false,.11);cutFlare(bp,0xffe27a,1.2,cutDir);
     e.plateHp--;e.stagger=.35;sfxClang();shake(.14);any=true;
     if(e.plateHp<=0&&e.P.plate&&e.P.plate.parent){e.P.plate.parent.remove(e.P.plate);showMsg('ARMOUR BROKEN',700);}
     continue;
    }
   }
  }
  any=true;
  if(def.el==='frost')e.slow=2.6;
  if(def.el==='fire')e.burn=Math.max(e.burn,3);
  if(def.el==='shock')chainShock(e,def);
  var fatal=names.some(function(n){return FATAL[n];});
  if(fatal){
   var vitalName=names.indexOf('hips')>=0?'hips':(names.indexOf('torso')>=0?'torso':'head');
   severNode(e,vitalName,def,push,cutDir);
   enemyDown(e,def,push,cutDir);
   continue;
  }
  for(var c=0;c<names.length;c++){
   var drops=((names[c]==='armRU'||names[c]==='armRF')&&!e.lost.armRF)?e.ty.w:null;
   severNode(e,names[c],def,push,cutDir,drops);
  }
  e.stagger=.4;
  if(!bothLegs(e)){ if(!canWalk(e)){e.crawl=true;e.hop=false;} else e.hop=true; }
  if(!canWalk(e)&&!alive(e,'armLU')&&!alive(e,'armRU'))enemyDown(e,def,push,cutDir);
  shake(.22);hitStop=Math.max(hitStop,.05);
 }
 if(any)hitStop=Math.max(hitStop,.04);
}
function chainShock(src,def){
 for(var i=0;i<enemies.length;i++){
  var e=enemies[i];if(e===src||e.gone)continue;
  if(e.root.position.distanceTo(src.root.position)>7.5)continue;
  burst(e.root.position.clone().add(new THREE.Vector3(0,1.2,0)),0xffe23a,22,5,false,.11);
  e.stagger=.5;
  var pool=['armLF','armRF','legLF','legRF'].filter(function(n){return !e.lost[n]&&e.P[n]&&e.P[n].parent;});
  if(pool.length)severNode(e,pool[(Math.random()*pool.length)|0],def,null,null);
  break;
 }
}
function eyeHeight(){return player.crawl?.6:(player.hop?1.5:1.72);}
function dropWeapon(){
 if(!player.weapon)return;
 var wp=new THREE.Vector3();player.weapon.getWorldPosition(wp);
 scene.attach(player.weapon);
 var o=player.weapon;o.position.copy(wp);
 var rec={obj:o,vel:new THREE.Vector3((Math.random()-.5)*3,3,(Math.random()-.5)*3),
  angVel:new THREE.Vector3(4,3,2),life:999,pickup:true,idx:player.wIdx};
 debris.push(rec);pickups.push(rec);
 player.weapon=null;humSound(false);
 document.getElementById('swname').textContent='NO WEAPON';
 document.getElementById('swordsub').textContent='WALK OVER YOUR WEAPON';
}
function severPlayer(name,def,push,cutDir){
 if(godMode)return;
 if(player.lost[name])return;
 if(mods.shield>0&&FATAL[name]){
  mods.shield--;player.iFrames=1.6;
  burst(player.pos.clone().add(new THREE.Vector3(0,1.3,0)),0x7af0ff,44,7,false,.15);
  sfxPick();showMsg('BACKUP CHASSIS SAVED YOU',1400);return;
 }
 var handSide=player.hand==='R'?['armRU','armRF']:['armLU','armLF'];
 severNode(player,name,def,push,cutDir);
 updateBodyHud();sfxHurt();
 var fl=document.getElementById('flash');fl.style.opacity=1;
 setTimeout(function(){fl.style.opacity=0;},170);
 shake(.5);hitStop=Math.max(hitStop,.08);
 if(FATAL[name]){die();return;}
 if(handSide.indexOf(name)>=0||player.lost[handSide[0]]||player.lost[handSide[1]]){
  dropWeapon();
  var other=player.hand==='R'?['armLU','armLF']:['armRU','armRF'];
  if(!player.lost[other[0]]&&!player.lost[other[1]]){
   player.hand=(player.hand==='R')?'L':'R';
   showMsg(player.hand==='L'?'LEFT HAND ONLY':'RIGHT HAND ONLY',1200);
  }
 }
 if(!canWalk(player)){player.crawl=true;player.hop=false;showMsg('CRAWLING',1200);}
 else if(!bothLegs(player)){player.hop=true;showMsg('ONE LEG LEFT',1100);}
 if(!hasHand()){showMsg('DISARMED',900);setTimeout(function(){if(!dead)die();},260);return;}
 player.iFrames=.8;
}
function enemyStrike(e,def){
 if(dead||player.iFrames>0)return;
 var toP=player.pos.clone().sub(e.root.position);toP.y=0;
 var f=toP.clone().normalize();
 if(player.blocking&&f.clone().negate().dot(fwdVec())<-.15){
  var bp3=player.pos.clone().addScaledVector(fwdVec(),1.1).add(new THREE.Vector3(0,1.3,0));
  if(player.blockT<.32){
   burst(bp3,0xffffff,44,7,false,.16);burst(bp3,0x7af0ff,30,5,false,.12);
   e.stagger=2.2;sfxClang();tone(.3,1200,2000,.22,'triangle');shake(.3);
   slowmo=Math.max(slowmo,.25);showMsg('PERFECT PARRY',700);
   if(mods.counter&&alive(e,'armRU')){
    severNode(e,'armRU',WEAPONS[player.wIdx],e.root.position.clone().sub(player.pos),null,e.ty.w);
    showMsg('DISARMED THEM',900);
   }
   return;
  }
  burst(bp3,0xbfe9ff,28,4,false,.12);
  e.stagger=1;sfxClang();shake(.16);showMsg('BLOCKED',420);return;
 }
 var up=new THREE.Vector3(0,1,0);
 var side=new THREE.Vector3().crossVectors(up,f).normalize();
 var ang=e.cutAng;
 var cutDir=side.clone().multiplyScalar(Math.cos(ang)).addScaledVector(up,Math.sin(ang)).normalize();
 var normal=new THREE.Vector3().crossVectors(cutDir,f).normalize();
 var hs=[.55,.55,1.15,1.15,1.75];
 var hy=hs[(Math.random()*hs.length)|0]*e.ty.scale;
 var origin=player.pos.clone().add(new THREE.Vector3(0,hy,0));
 var push=player.pos.clone().sub(e.root.position).setY(0);
 if(e.ty.smash){
  player.vel.addScaledVector(push.clone().normalize(),15);player.vel.y+=9;
  sfxClang();shake(.6);
  var pool=['armLF','armRF','legLF','legRF','armLU','legLU','legRU','armRU'].filter(function(n){return !player.lost[n];});
  if(pool.length)severPlayer(pool[(Math.random()*pool.length)|0],def,push,null);
  else die();
  return;
 }
 var band=e.ty.thrust?.34:.36;
 var epen=.75+(e.ty.smash?.7:0)+(e.ty.scale-1)*.5;
 var pres=applyCut(player,origin,f,cutDir,normal,band,3.4,def,epen,1);
 var names=pres.sever;
 if(!names.length){
  if(pres.graze.length){grazeHit(player,pres.graze[0],def,cutDir,1);shake(.14);player.iFrames=.25;}
  return;
 }
 var vital=null,vitalD=1e9;
 for(var vi=0;vi<names.length;vi++){
  var n=names[vi];
  if(!FATAL[n])continue;
  var pv=player.P[n];if(!pv||!pv.parent)continue;
  var wv=new THREE.Vector3();pv.getWorldPosition(wv);
  var dist=Math.abs(wv.clone().sub(origin).dot(normal));
  if(dist<band*.55&&dist<vitalD){vitalD=dist;vital=n;}
 }
 if(vital){severPlayer(vital,def,push,cutDir);return;}
 var limbs=names.filter(function(n){return !FATAL[n];});
 if(!limbs.length){
  burst(player.pos.clone().add(new THREE.Vector3(0,1.2,0)),0xffd24a,16,3,false,.1);
  sfxClang();shake(.22);player.iFrames=.35;return;
 }
 for(var li=0;li<limbs.length&&li<2;li++)severPlayer(limbs[li],def,push,cutDir);
}
var UPG=[
 {t:'INFERNO BLADE',tag:'NEW WEAPON',d:'A burning steel blade. Cuts ignite the wound and keep eating limbs.',ok:function(){return !WEAPONS[5].unlocked;},go:function(){WEAPONS[5].unlocked=true;player.wIdx=5;attachWeapon();}},
 {t:'FROST FANG',tag:'NEW WEAPON',d:'An ice blade. Anything you cut is chilled and moves at half speed.',ok:function(){return !WEAPONS[6].unlocked;},go:function(){WEAPONS[6].unlocked=true;player.wIdx=6;attachWeapon();}},
 {t:'STORM EDGE',tag:'NEW WEAPON',d:'A lightning blade. Every cut arcs to a nearby enemy and takes a limb off it too.',ok:function(){return !WEAPONS[7].unlocked;},go:function(){WEAPONS[7].unlocked=true;player.wIdx=7;attachWeapon();}},
 {t:'SPEAR',tag:'NEW WEAPON',d:'Take the spear for yourself. A long forward thrust that outranges every sword.',ok:function(){return !WEAPONS[8].unlocked;},go:function(){WEAPONS[8].unlocked=true;player.wIdx=8;attachWeapon();}},
 {t:'WAR HAMMER',tag:'NEW WEAPON',d:'Take the hammer. It does not cut — it launches them across the ground and rips a limb loose.',ok:function(){return !WEAPONS[9].unlocked;},go:function(){WEAPONS[9].unlocked=true;player.wIdx=9;attachWeapon();}},
 {t:'FULL REPAIR',tag:'CHASSIS',d:'Every limb you have lost is rebuilt and your weapon is back in hand.',ok:function(){return CUTS.some(function(n){return player.lost[n];});},go:repairPlayer},
 {t:'BACKUP CHASSIS',tag:'CHASSIS',d:'Survive one fatal cut. The blow that would end you is absorbed instead.',ok:function(){return mods.shield<2;},go:function(){mods.shield++;}},
 {t:'WIDER EDGE',tag:'CUTTING',d:'+0.12m cut thickness. Catches two segments on one line more often.',ok:function(){return mods.cut<.45;},go:function(){mods.cut+=.12;}},
 {t:'ARMOUR PIERCE',tag:'CUTTING',d:'Your edge cuts straight through heavy chest plating.',ok:function(){return !mods.armorPierce;},go:function(){mods.armorPierce=true;}},
 {t:'QUICK HANDS',tag:'SPEED',d:'+22% swing speed.',ok:function(){return mods.spd<2.4;},go:function(){mods.spd*=1.22;}},
 {t:'LONG REACH',tag:'RANGE',d:'+0.45m reach on every weapon.',ok:function(){return mods.reach<2;},go:function(){mods.reach+=.45;}},
 {t:'LIGHT STEP',tag:'MOBILITY',d:'+18% movement speed.',ok:function(){return mods.move<2;},go:function(){mods.move*=1.18;}},
 {t:'BIGGER TANK',tag:'JETPACK',d:'+60% jetpack fuel and faster refuel.',ok:function(){return mods.fuel<3;},go:function(){mods.fuel*=1.6;player.fuel=100*mods.fuel;}},
 {t:'AFTERBURN',tag:'MOBILITY',d:'Dash recharges 40% faster.',ok:function(){return mods.dashCd>.35;},go:function(){mods.dashCd*=.6;}},
 {t:'PHASE DASH',tag:'DEFENCE',d:'Your dash passes through blades. Invulnerable for twice as long while dashing.',ok:function(){return mods.iframe<.75;},go:function(){mods.iframe+=.22;}},
 {t:'RIPOSTE',tag:'DEFENCE',d:'A perfect parry takes the attacker\'s weapon arm clean off.',ok:function(){return !mods.counter;},go:function(){mods.counter=true;}},
 {t:'SPARE PARTS',tag:'CHASSIS',d:'One severed limb is rebuilt at the start of every wave.',ok:function(){return mods.spare<2;},go:function(){mods.spare++;}}
];
function repairPlayer(){
 player.lost={};player.crawl=false;player.hop=false;player.hand='R';
 rebuildPlayer();
 burst(player.pos.clone().add(new THREE.Vector3(0,1.2,0)),0x7af0ff,44,6,false,.14);
 sfxPick();showMsg('REPAIRED',1200);
}
function openUpgrades(){
 var pool=UPG.filter(function(u){return u.ok();});
 if(!pool.length)return;
 var pick=[];
 while(pick.length<Math.min(3,pool.length)){var u=pool[(Math.random()*pool.length)|0];if(pick.indexOf(u)<0)pick.push(u);}
 var box=document.getElementById('cards');box.innerHTML='';
 pick.forEach(function(u){
  var d=document.createElement('div');d.className='card2';
  d.innerHTML='<div class="tag">'+u.tag+'</div><div class="t">'+u.t+'</div><div class="d">'+u.d+'</div>';
  var take=function(ev){ev.preventDefault();ev.stopPropagation();u.go();closeUpgrades();};
  d.addEventListener('pointerup',take);d.addEventListener('click',take);
  box.appendChild(d);
 });
 document.getElementById('upgsub').textContent='WAVE '+(wave-1)+' CLEARED';
 document.getElementById('upg').style.display='flex';
 paused=true;
 if(document.exitPointerLock)document.exitPointerLock();
}
function closeUpgrades(){
 document.getElementById('upg').style.display='none';paused=false;
 if(!IS_TOUCH&&canvas.requestPointerLock){try{canvas.requestPointerLock();}catch(e){}}
}
var godMode=false,infEnergy=false,allies=[];
var consEl=document.getElementById('cons'),consIn=document.getElementById('consin'),consLog=document.getElementById('conslog');
function clog(t){consLog.innerHTML+=t+"\n";consLog.scrollTop=consLog.scrollHeight;}
function toggleConsole(force){
 var on=(force!=null)?force:(consEl.style.display!=='block');
 consEl.style.display=on?'block':'none';
 paused=on?true:(document.getElementById('upg').style.display==='flex');
 if(on){consIn.focus();if(document.exitPointerLock)document.exitPointerLock();}
 else if(!IS_TOUCH&&running&&canvas.requestPointerLock){try{canvas.requestPointerLock();}catch(e){}}
}
function spawnAlly(){
 var t=T(),h=buildChar({body:0x6fd8ff,accent:0x1e88ff,eye:0xffffff},false);
 var pos=player.pos.clone().addScaledVector(rightVec(),2.2);pos.y=0;
 h.root.position.copy(pos);
 var w=buildWeapon(WEAPONS[player.wIdx],false);h.P.armRFMount.add(w);
 scene.add(h.root);
 allies.push({root:h.root,P:h.P,ty:{skin:'sword',speed:3.2,scale:1,reach:3,cd:1.2,w:player.wIdx},
  lost:{},stripped:{},swing:0,hitDone:false,atkT:1,walkT:0,gone:false,cutAng:0});
 burst(pos.clone().add(new THREE.Vector3(0,1,0)),0x7af0ff,26,5,false,.13);
 sfxPick();
}
var COMMANDS={
 help:function(){clog('nextlevel  repair  upgradeall  giant  tiny  god  infiniteenergy  killall  spawn clone  spawn <type>  weapon <0-9>  wave <n>  clear');},
 nextlevel:function(){for(var i=enemies.length-1;i>=0;i--)enemyDown(enemies[i],WEAPONS[player.wIdx],null,null);waveKills=waveNeed;clog('level skipped');},
 repair:function(){repairPlayer();clog('chassis repaired');},
 upgradeall:function(){for(var i=0;i<WEAPONS.length;i++)WEAPONS[i].unlocked=true;
  mods.spd*=1.4;mods.reach+=.6;mods.cut+=.2;mods.move*=1.3;mods.fuel*=2;mods.dashCd*=.5;
  mods.armorPierce=true;mods.counter=true;mods.iframe=.6;mods.shield=2;mods.spare=2;
  attachWeapon();clog('all weapons and upgrades unlocked');},
 giant:function(){player.model.scale.setScalar(2.1);mods.reach+=1.6;clog('you are enormous');},
 tiny:function(){player.model.scale.setScalar(.5);clog('you are tiny');},
 god:function(){godMode=!godMode;clog('god mode '+(godMode?'ON':'OFF'));},
 infiniteenergy:function(){infEnergy=!infEnergy;clog('infinite energy '+(infEnergy?'ON':'OFF'));},
 killall:function(){for(var i=enemies.length-1;i>=0;i--)enemyDown(enemies[i],WEAPONS[player.wIdx],null,null);clog('arena cleared');},
 clear:function(){consLog.innerHTML='';}
};
function runCommand(raw){
 var parts=raw.trim().toLowerCase().split(/\s+/),c=parts[0];
 if(!c)return;
 clog('> '+raw);
 if(c==='spawn'){
  if(parts[1]==='clone'||parts[1]==='ally'){spawnAlly();clog('clone deployed');return;}
  if(TYPES[parts[1]]){spawnEnemy(parts[1]);clog('spawned '+parts[1]);return;}
  clog('types: '+Object.keys(TYPES).join(' ')+' clone');return;
 }
 if(c==='weapon'){var i=parseInt(parts[1],10);
  if(WEAPONS[i]){WEAPONS[i].unlocked=true;player.wIdx=i;attachWeapon();clog('equipped '+WEAPONS[i].name);}
  else clog('0-'+(WEAPONS.length-1));return;}
 if(c==='wave'){var n=parseInt(parts[1],10);if(n>0){wave=n;waveNeed=3+wave*2;waveKills=0;
  document.getElementById('wave').textContent='WAVE '+wave;clog('wave set to '+n);}return;}
 if(COMMANDS[c])COMMANDS[c]();
 else clog('unknown command - type help');
}
consIn.addEventListener('keydown',function(e){
 e.stopPropagation();
 if(e.key==='Enter'){runCommand(consIn.value);consIn.value='';}
 if(e.key==='Escape')toggleConsole(false);
});
function bladeVis(){var r=document.getElementById('bladeRoot');return !!r&&!r.classList.contains('hidden');}
addEventListener('keydown',function(e){
 if(!bladeVis())return;
 if(e.code==='F1'||e.code==='Backquote'){e.preventDefault();toggleConsole();}
},true);
var msgEl=document.getElementById('msg'),msgT=null;
function showMsg(t,ms){msgEl.textContent=t;msgEl.style.opacity=1;clearTimeout(msgT);msgT=setTimeout(function(){msgEl.style.opacity=0;},ms||900);}
function updateHud(){
 document.getElementById('mode').innerHTML='WORLD <b>'+T().label+'</b><br>CAMERA <b>'+(camMode==='third'?'3RD PERSON':'1ST PERSON')+'</b><br>PIXEL <b>'+(pixLevels[pixIdx]===1?'OFF':pixLevels[pixIdx]+'X')+'</b>';
}
function updateCrosshair(){
 var st=WEAPONS[player.wIdx].style,cl=document.getElementById('cutline');
 if(st==='thrust'){cl.style.transform='rotate(90deg) scaleX(.5)';return;}
 if(st==='smash'){cl.style.transform='rotate(0deg) scaleX(.7)';return;}
 var mg=Math.hypot(aimBuf.x,aimBuf.y);
 var shown;
 var L=(keys.KeyA||keys.ArrowLeft||touchMove.x<-.35),R2=(keys.KeyD||keys.ArrowRight||touchMove.x>.35);
 var B=(keys.KeyS||keys.ArrowDown||touchMove.y>.5),F2=(keys.KeyW||keys.ArrowUp||touchMove.y<-.5);
 if(L&&!R2)shown=Math.PI;else if(R2&&!L)shown=0;
 else if(B)shown=Math.PI/2;else if(F2)shown=-Math.PI/2;
 else if(mg>9&&aimAge<.45)shown=aimAngle();
 else shown=(swing.alt?Math.PI:0);
 cl.style.transform='rotate('+(-shown*180/Math.PI)+'deg)';
 var mo=momentum();
 cl.style.background=mo>1.25?'rgba(120,255,170,.95)':(mo>.95?'rgba(255,255,255,.92)':'rgba(255,150,150,.75)');
 cl.style.height=(mo>1.25?4:2)+'px';
}
function switchTheme(){
 theme=THEME_ORDER[(THEME_ORDER.indexOf(theme)+1)%THEME_ORDER.length];
 buildWorld();
 clampToBounds(player.pos);
 rebuildPlayer();
 for(var i=0;i<enemies.length;i++){
  var e=enemies[i];if(e.gone)continue;
  var pos=e.root.position.clone(),rot=e.root.rotation.y;
  scene.remove(e.root);
  var h=buildChar(T().skins[e.ty.skin],e.ty.heavy);
  clampToBounds(pos);
  h.root.position.copy(pos);h.root.rotation.y=rot;h.root.scale.setScalar(e.ty.scale);
  var w=buildWeapon(WEAPONS[e.ty.w],false);h.P.armRFMount.add(w);
  if(e.ty.dual){var w2=buildWeapon(WEAPONS[e.ty.w],false);h.P.armLFMount.add(w2);}
  for(var k in e.lost)if(e.lost[k]&&h.P[k]&&h.P[k].parent)h.P[k].parent.remove(h.P[k]);
  if(!e.plateHp&&h.P.plate&&h.P.plate.parent)h.P.plate.parent.remove(h.P.plate);
  scene.add(h.root);e.root=h.root;e.P=h.P;
 }
 updateHud();showMsg(T().label,1000);
}
function togglePixel(){pixIdx=(pixIdx+1)%pixLevels.length;makeRT();updateHud();showMsg('PIXEL '+(pixLevels[pixIdx]===1?'OFF':pixLevels[pixIdx]+'X'),800);}
function nextWeapon(dir){
 var i=player.wIdx;
 for(var n=0;n<WEAPONS.length;n++){i=(i+WEAPONS.length+dir)%WEAPONS.length;
  if(WEAPONS[i].unlocked){player.wIdx=i;attachWeapon();return;}}
}
function doAttackDir(forced){swing.forced=forced;doAttack();}
function doAttack(){
 if(dead||paused||!running||swing.t>0||!hasHand()||!player.weapon)return;
 var w=W(),def=w.def;
 swing.style=def.style;
 if(def.style==='blade'){
  var left=(keys.KeyA||keys.ArrowLeft||touchMove.x<-.35);
  var right=(keys.KeyD||keys.ArrowRight||touchMove.x>.35);
  var back=(keys.KeyS||keys.ArrowDown||touchMove.y>.5);
  var fwdk=(keys.KeyW||keys.ArrowUp||touchMove.y<-.5);
  var mag=Math.hypot(aimBuf.x,aimBuf.y);
  var flick=(mag>9&&aimAge<.45);
  if(swing.forced!=null)swing.ang=swing.forced;
  else if(left&&!right) swing.ang=Math.PI;
  else if(right&&!left) swing.ang=0;
  else if(back)         swing.ang=Math.PI/2;
  else if(fwdk)         swing.ang=-Math.PI/2;
  else if(flick)        swing.ang=aimAngle();
  else {swing.alt=!swing.alt;swing.ang=swing.alt?0:Math.PI;}
 } else swing.ang=0;
 swing.cx=Math.cos(swing.ang);swing.cy=Math.sin(swing.ang);
 swing.dur=(def.style==='thrust'?.28:def.style==='smash'?.5:.38)/w.spd;
 swing.t=swing.dur;swing.done=false;
 swing.forced=null;swing.hit={};swing.pA=null;swing.pB=null;
 trailPts.length=0;trailGeo.setDrawRange(0,0);trailMat.opacity=.85;
 sfxSwing(def.style);
 var roll=Math.PI/2-swing.ang;
 if(player.weapon)player.weapon.rotation.y=roll;
 if(player.fpWeapon)player.fpWeapon.rotation.y=roll;
}
function throwWeapon(){
 if(dead||paused||!running||!player.weapon||!hasHand()||swing.t>0)return;
 var def=WEAPONS[player.wIdx];
 var wp=new THREE.Vector3();player.weapon.getWorldPosition(wp);
 scene.attach(player.weapon);
 var o=player.weapon;o.position.copy(wp);
 var dir=new THREE.Vector3();camera.getWorldDirection(dir);
 flying.push({obj:o,vel:dir.clone().multiplyScalar(30),spin:new THREE.Vector3(0,0,18),
  idx:player.wIdx,def:def,life:4,hits:0});
 player.weapon=null;humSound(false);weaponlessT=0;
 document.getElementById('swname').textContent='THROWN';
 document.getElementById('swordsub').textContent='GO AND PICK IT UP';
 sfxSwing('blade');noise(.3,1400,300,1.4,.2);
 swing.t=0;
}
function die(){
 if(dead)return;
 dead=true;
 var push=fwdVec().multiplyScalar(-1);
 if(!player.lost.torso)severNode(player,'torso',WEAPONS[player.wIdx],push,null);
 if(!player.lost.legLU)severNode(player,'legLU',WEAPONS[player.wIdx],push,null);
 if(!player.lost.legRU)severNode(player,'legRU',WEAPONS[player.wIdx],push,null);
 if(!player.lost.hips)severNode(player,'hips',WEAPONS[player.wIdx],push,null);
 updateBodyHud();
 if(player.model)player.model.visible=false;
 document.getElementById('deadstats').innerHTML='WAVE '+wave+' &middot; '+kills+' KILLS';
 document.getElementById('deadscr').style.display='flex';
 humSound(false);jetSound(false);sfxKill();shake(.9);slowmo=.5;
 if(document.exitPointerLock)document.exitPointerLock();
}
function restart(){
 for(var i=0;i<enemies.length;i++)scene.remove(enemies[i].root);enemies.length=0;
 for(var j=0;j<debris.length;j++)scene.remove(debris[j].obj);debris.length=0;pickups.length=0;
 for(var k=0;k<decals.length;k++)scene.remove(decals[k]);decals.length=0;
 for(var a=0;a<arrows.length;a++)scene.remove(arrows[a].m);arrows.length=0;
 for(var fz=0;fz<flying.length;fz++)scene.remove(flying[fz].obj);flying.length=0;combo=0;
 for(var cz=0;cz<chunks.length;cz++)scene.remove(chunks[cz].im);chunks.length=0;
 wave=1;kills=0;waveKills=0;waveNeed=3;
 mods={spd:1,reach:0,cut:0,move:1,fuel:1,dashCd:1,armorPierce:false,shield:0,iframe:.3,counter:false,spare:0};
 for(var wi=5;wi<WEAPONS.length;wi++)WEAPONS[wi].unlocked=false;
 for(var az=0;az<allies.length;az++)scene.remove(allies[az].root);allies.length=0;
 godMode=false;infEnergy=false;
 player.lost={};player.stripped={};player.burnParts={};player.crawl=false;player.hop=false;player.hand='R';player.wIdx=0;
 player.fuel=100;player.pos.set(0,0,8);player.vel.set(0,0,0);player.blocking=false;player.iFrames=0;
 swing.t=0;dead=false;paused=false;spawnT=1.2;weaponlessT=0;
 rebuildPlayer();
 document.getElementById('deadscr').style.display='none';
 document.getElementById('upg').style.display='none';
 document.getElementById('wave').textContent='WAVE 1';
 document.getElementById('kills').textContent='KILLS 0';
 showMsg('WAVE 1',1200);
 if(!IS_TOUCH&&canvas.requestPointerLock){try{canvas.requestPointerLock();}catch(e){}}
}
var menu=document.getElementById('menu');
function startGame(){
 if(running)return;
 running=true;menu.style.display='none';
 initAudio();
 if(AC&&AC.state==='suspended')AC.resume();
 humSound(WEAPONS[player.wIdx].kind==='laser',62);
 if(IS_TOUCH){
  document.getElementById('stick').style.display='block';
  ['bAtk','bAtkL','bAtkR','bBlk','bJet','bJump','bDash','bSw','bThr','bCam','bGfx','bPix'].forEach(function(id){
   var el=document.getElementById(id);if(el)el.style.display='flex';});
 } else if(canvas.requestPointerLock){try{canvas.requestPointerLock();}catch(e){}}
 sfxWave();showMsg('WAVE '+wave,1100);
}
function menuStarter(ev){if(running)return;if(ev&&ev.cancelable)ev.preventDefault();startGame();}
['pointerdown','pointerup','touchstart','touchend','mousedown','click'].forEach(function(t){
 menu.addEventListener(t,menuStarter,{passive:false});
 document.getElementById('play').addEventListener(t,menuStarter,{passive:false});
});
addEventListener('keydown',function(e){if(bladeVis()&&!running&&(e.code==='Enter'||e.code==='Space'||e.code==='KeyF'))menuStarter(e);});
function restarter(ev){if(ev&&ev.cancelable)ev.preventDefault();if(!dead)return;restart();}
['pointerdown','pointerup','touchstart','touchend','mousedown','click'].forEach(function(t){
 document.getElementById('again').addEventListener(t,restarter,{passive:false});
});
document.getElementById('deadscr').addEventListener('pointerup',function(e){if(e.target.id==='deadscr')restarter(e);});
function feedAim(dx,dy){
 if(Math.abs(dx)<.4&&Math.abs(dy)<.4)return;
 aimBuf.x=aimBuf.x*.58+dx*.42;aimBuf.y=aimBuf.y*.58+dy*.42;
 if(Math.hypot(dx,dy)>3.5)aimAge=0;
}
var dragging=false,lastX=0,lastY=0,dragDist=0;
addEventListener('mousemove',function(e){
 if(!running||paused||dead)return;
 if(document.pointerLockElement===canvas){
  player.yaw-=e.movementX*.0022;swing.yawCarry=(swing.yawCarry||0)-e.movementX*.0022;
  player.pitch=Math.max(-1.2,Math.min(1.2,player.pitch-e.movementY*.0022));
  feedAim(e.movementX,e.movementY);
 } else if(dragging){
  var dx=e.clientX-lastX,dy=e.clientY-lastY;lastX=e.clientX;lastY=e.clientY;
  dragDist+=Math.abs(dx)+Math.abs(dy);
  player.yaw-=dx*.005;
  player.pitch=Math.max(-1.2,Math.min(1.2,player.pitch-dy*.005));
  feedAim(dx,dy);
 }
});
canvas.addEventListener('contextmenu',function(e){e.preventDefault();});
canvas.addEventListener('mousedown',function(e){
 if(!running||paused||dead)return;
 if(e.button===1){e.preventDefault();throwWeapon();return;}
 if(e.button===2){if(!player.blocking)player.blockT=0;player.blocking=true;return;}
 if(e.button!==0)return;
 if(document.pointerLockElement===canvas){doAttack();return;}
 dragging=true;dragDist=0;lastX=e.clientX;lastY=e.clientY;
});
addEventListener('mouseup',function(e){
 if(e.button===2){player.blocking=false;return;}
 if(dragging&&dragDist<8)doAttack();
 dragging=false;
});
addEventListener('keydown',function(e){
 if(!bladeVis())return;
 keys[e.code]=true;
 if(!running)return;
 if(e.code==='KeyV'){camMode=(camMode==='third'?'first':'third');updateHud();}
 if(e.code==='KeyG')switchTheme();
 if(e.code==='KeyP')togglePixel();
 if(e.code==='KeyR')restart();
 if(e.code==='KeyF')doAttack();
 if(e.code==='KeyT')throwWeapon();
 if(e.code==='KeyZ')doAttackDir(Math.PI);
 if(e.code==='KeyC')doAttackDir(0);
 if(e.code==='KeyX')doAttackDir(-Math.PI/2);
 if(/^Digit[1-9]$/.test(e.code)){var i=+e.code[5]-1;if(WEAPONS[i]&&WEAPONS[i].unlocked){player.wIdx=i;attachWeapon();}}
 if(e.code==='KeyQ')nextWeapon(-1);
 if(e.code==='KeyE')nextWeapon(1);
 if(e.code==='Space')e.preventDefault();
});
addEventListener('keyup',function(e){keys[e.code]=false;});
var stick=document.getElementById('stick'),knob=document.getElementById('knob');
var stickId=null,lookId=null,lookX=0,lookY=0;
function sc(){var r=stick.getBoundingClientRect();return{x:r.left+r.width/2,y:r.top+r.height/2,r:r.width/2};}
canvas.addEventListener('touchstart',function(e){
 if(!running||paused||dead)return;
 for(var i=0;i<e.changedTouches.length;i++){
  var t=e.changedTouches[i],c=sc();
  if(stickId===null&&Math.hypot(t.clientX-c.x,t.clientY-c.y)<c.r*1.8&&t.clientX<innerWidth*.5)stickId=t.identifier;
  else if(lookId===null){lookId=t.identifier;lookX=t.clientX;lookY=t.clientY;}
 }
},{passive:false});
stick.addEventListener('touchstart',function(e){
 if(!running)return;
 if(stickId===null)stickId=e.changedTouches[0].identifier;
 e.preventDefault();
},{passive:false});
addEventListener('touchmove',function(e){
 if(!running||paused||dead)return;
 for(var i=0;i<e.changedTouches.length;i++){
  var t=e.changedTouches[i];
  if(t.identifier===stickId){
   e.preventDefault();
   var c=sc(),dx=t.clientX-c.x,dy=t.clientY-c.y,l=Math.hypot(dx,dy),m=c.r;
   if(l>m){dx*=m/l;dy*=m/l;}
   knob.style.left=(36+dx*.75)+'px';knob.style.top=(36+dy*.75)+'px';
   touchMove.x=dx/m;touchMove.y=dy/m;
  } else if(t.identifier===lookId){
   e.preventDefault();
   var ax=t.clientX-lookX,ay=t.clientY-lookY;lookX=t.clientX;lookY=t.clientY;
   player.yaw-=ax*.006;swing.yawCarry=(swing.yawCarry||0)-ax*.006;
   player.pitch=Math.max(-1.2,Math.min(1.2,player.pitch-ay*.006));
   feedAim(ax*.9,ay*.9);
  }
 }
},{passive:false});
function endT(e){
 for(var i=0;i<e.changedTouches.length;i++){
  var t=e.changedTouches[i];
  if(t.identifier===stickId){stickId=null;touchMove.x=touchMove.y=0;knob.style.left='36px';knob.style.top='36px';}
  if(t.identifier===lookId)lookId=null;
 }
}
addEventListener('touchend',endT);addEventListener('touchcancel',endT);
function bind(id,down,up){
 var el=document.getElementById(id);if(!el)return;
 el.addEventListener('touchstart',function(e){e.preventDefault();e.stopPropagation();down();},{passive:false});
 el.addEventListener('touchend',function(e){e.preventDefault();e.stopPropagation();if(up)up();},{passive:false});
 el.addEventListener('mousedown',function(e){e.preventDefault();e.stopPropagation();down();});
 el.addEventListener('mouseup',function(e){e.preventDefault();if(up)up();});
}
bind('bAtk',function(){doAttackDir(-Math.PI/2);});
bind('bAtkL',function(){doAttackDir(Math.PI);});
bind('bAtkR',function(){doAttackDir(0);});
bind('bBlk',function(){if(!player.blocking)player.blockT=0;player.blocking=true;},function(){player.blocking=false;});
bind('bJet',function(){touchJet=true;},function(){touchJet=false;});
bind('bJump',function(){if(player.onGround&&!player.crawl){player.vel.y=10;player.onGround=false;noise(.12,500,900,1.2,.1);}});
bind('bDash',function(){keys.ShiftLeft=true;setTimeout(function(){keys.ShiftLeft=false;},90);});
bind('bSw',function(){nextWeapon(1);});
bind('bThr',throwWeapon);
bind('bCam',function(){camMode=(camMode==='third'?'first':'third');updateHud();});
bind('bGfx',switchTheme);
bind('bPix',togglePixel);
function fireArrow(e){
 var from=e.root.position.clone().add(new THREE.Vector3(0,1.4*e.ty.scale,0));
 var dir=player.pos.clone().add(new THREE.Vector3(0,eyeHeight()*.7,0)).sub(from).normalize();
 var m=new THREE.Mesh(new THREE.BoxGeometry(.07,1,.07),
  new THREE.MeshStandardMaterial({color:theme==='neon'?0x8ce05a:0x8a6a34,roughness:.6}));
 m.position.copy(from);m.quaternion.setFromUnitVectors(new THREE.Vector3(0,1,0),dir);
 scene.add(m);arrows.push({m:m,dir:dir,life:4});
 noise(.18,900,300,2,.14);
}
buildWorld();rebuildPlayer();updateHud();bootMsg('ready');
var spawnT=1.2,aliveCount=0,camPos=new THREE.Vector3(0,3,14),clock=new THREE.Clock();
function update(dt){
 var w=W(),def=w.def,now=performance.now()/1000;
 var f=fwdVec(),r=rightVec();
 if(player.iFrames>0)player.iFrames-=dt;
 if(player.blocking)player.blockT+=dt;else player.blockT=0;
 if(swing.t<=0)swing.yawCarry=0;else swing.yawCarry=(swing.yawCarry||0)*Math.pow(.25,dt);
 aimAge+=dt;
 aimBuf.x*=Math.pow(.06,dt);aimBuf.y*=Math.pow(.06,dt);
 if(player.dashT>0)player.dashT-=dt;
 if(player.burnParts){
  for(var pbn in player.burnParts){
   if(player.lost[pbn]){delete player.burnParts[pbn];continue;}
   player.burnParts[pbn]-=dt;
   var pb=player.P[pbn];
   if(pb&&pb.parent&&Math.random()<dt*7){var pw=new THREE.Vector3();pb.getWorldPosition(pw);burst(pw,0xff7a1e,2,.7,false,.1);}
   if(player.burnParts[pbn]<=0){
    if(Math.random()<.5&&pb&&pb.parent)severPlayer(pbn,WEAPONS[5],fwdVec().multiplyScalar(-1),null);
    delete player.burnParts[pbn];
   }
  }
 }
 if(comboT>0){comboT-=dt;if(comboT<=0){combo=0;document.getElementById('kills').textContent='KILLS '+kills;}}
 if(running&&!dead&&!paused){
  var wish=new THREE.Vector3();
  if(keys.KeyW||keys.ArrowUp)wish.add(f);
  if(keys.KeyS||keys.ArrowDown)wish.sub(f);
  if(keys.KeyA||keys.ArrowLeft)wish.sub(r);
  if(keys.KeyD||keys.ArrowRight)wish.add(r);
  if(touchMove.x||touchMove.y)wish.addScaledVector(f,-touchMove.y).addScaledVector(r,touchMove.x);
  if(wish.lengthSq()>0)wish.normalize();
  var legMul=player.crawl?.3:(player.hop?.62:1);
  var spd=7.8*mods.move*legMul*(player.blocking?.55:1);
  player.vel.x+=(wish.x*spd-player.vel.x)*Math.min(1,dt*10);
  player.vel.z+=(wish.z*spd-player.vel.z)*Math.min(1,dt*10);
  player.dashCd=Math.max(0,player.dashCd-dt);
  if(keys.ShiftLeft&&player.dashCd<=0&&wish.lengthSq()>0&&!player.crawl){
   player.vel.addScaledVector(wish,18);player.dashCd=1.1*mods.dashCd;player.dashT=.45;
   player.iFrames=Math.max(player.iFrames,mods.iframe);
   burst(player.pos.clone().add(new THREE.Vector3(0,.8,0)),theme==='neon'?0x7af0ff:0xffd9a0,14,4,false,.09);
   noise(.2,1400,300,1.5,.16);
  }
  var jet=(keys.Space||touchJet),maxFuel=100*mods.fuel;
  jetSound(jet&&player.fuel>0);
  if(jet&&player.fuel>0){
   player.vel.y+=28*dt;player.fuel=Math.max(0,player.fuel-38*dt);
   player.P.flame.material.opacity=.9;
   if(Math.random()<.35)burst(player.pos.clone().add(new THREE.Vector3(0,.4,0)),theme==='neon'?0x37c6ff:0xff9a3c,3,1.5,false,.08);
  } else {
   player.P.flame.material.opacity*=.85;
   if(player.onGround)player.fuel=Math.min(maxFuel,player.fuel+45*dt*mods.fuel);
  }
  player.vel.y-=22*dt;
  player.pos.addScaledVector(player.vel,dt);
  if(player.pos.y<=0){player.pos.y=0;player.vel.y=0;player.onGround=true;}else player.onGround=false;
  clampToBounds(player.pos);
  if(player.pos.y>15){player.pos.y=15;player.vel.y=0;}
  if(!player.weapon&&!hasHand()&&!dead)die();
  if(!player.weapon&&hasHand()){
   var reachable=(flying.length>0);
   for(var pj=0;pj<pickups.length;pj++)if(pickups[pj].obj&&pickups[pj].obj.parent)reachable=true;
   if(!reachable){weaponlessT+=dt;if(weaponlessT>6&&!dead){showMsg('NO WEAPON LEFT',900);die();}}
   else weaponlessT=0;
   for(var pi=pickups.length-1;pi>=0;pi--){
    var pk=pickups[pi];
    if(!pk.obj.parent){pickups.splice(pi,1);continue;}
    if(pk.obj.position.distanceTo(player.pos)<2){
     var di=debris.indexOf(pk);if(di>=0)debris.splice(di,1);
     scene.remove(pk.obj);pickups.splice(pi,1);
     player.wIdx=pk.idx;attachWeapon();sfxPick();
     showMsg('WEAPON RECOVERED',900);
     break;
    }
   }
  }
 }
 player.model.position.copy(player.pos);
 player.model.rotation.y=player.yaw+Math.PI;
 var bg=player.P.body;
 if(player.crawl){bg.position.y=-.62;bg.rotation.x=1.1;}
 else if(player.hop){bg.position.y=-.16+Math.abs(Math.sin(now*7))*.2;bg.rotation.z=Math.sin(now*7)*.1;bg.rotation.x=0;}
 else{
  var lean=((player.lost.armLU?1:0)-(player.lost.armRU?1:0))*.13
          +((player.lost.legLU?1:0)-(player.lost.legRU?1:0))*.1;
  bg.position.y+=(0-bg.position.y)*Math.min(1,dt*8);
  bg.rotation.x+=(0-bg.rotation.x)*Math.min(1,dt*8);
  bg.rotation.z+=(lean+Math.sin(now*4)*Math.abs(lean)*.5-bg.rotation.z)*Math.min(1,dt*6);
 }
 var mv=Math.hypot(player.vel.x,player.vel.z);
 var st=Math.sin(now*10)*Math.min(1,mv/6)*.6;
 if(alive(player,'legLU'))player.P.legLU.rotation.x=st;
 if(alive(player,'legRU'))player.P.legRU.rotation.x=-st;
 if(alive(player,'torso'))player.P.torso.rotation.x=-player.pitch*.18;
 if(alive(player,'head'))player.P.head.rotation.x=-player.pitch*.5;
 var A=handUpper(),FO=handFore(),mirror=(player.hand==='L')?-1:1;
 if(swing.t>0&&A&&A.parent){
  swing.t-=dt;
  var p=Math.max(0,Math.min(1,1-swing.t/swing.dur));
  if(swing.style==='blade'){
   var W1=.24,W2=.78;
   var cx=swing.cx*mirror,cy=swing.cy;
   var sig;
   if(p<W1){var q4=p/W1;sig=-(q4*q4*(3-2*q4));}
   else if(p<W2){var q5=(p-W1)/(W2-W1);sig=-1+2*(q5*q5*(3-2*q5));}
   else sig=1;
   var lift=Math.min(1,p*5);
   var base=-1.5*lift-.18*(1-lift)-player.pitch*.45;
   A.rotation.x=base-1.5*cy*sig;
   A.rotation.y=1.8*cx*sig-(swing.yawCarry||0)*.55;
   A.rotation.z=-.2+.5*cx*sig;
   FO.rotation.x=-.9+((p>W1&&p<W2)?Math.sin((p-W1)/(W2-W1)*Math.PI)*.85:0);
   FO.rotation.z=-.25*cx*sig;
   var mnt=handMount();
   if(mnt)mnt.rotation.x=1.15+1.15*Math.min(1,Math.max(0,(p-W1)/.2));
   if(alive(player,'torso')){
    player.P.torso.rotation.y=.6*cx*sig;
    player.P.torso.rotation.z=-.14*cy*sig;
   }
   var oth=(player.hand==='R')?player.P.armLU:player.P.armRU;
   if(oth&&oth.parent){oth.rotation.x=-.5;oth.rotation.z=-.6*cx*sig;}
  } else if(swing.style==='thrust'){
   var e2=Math.sin(p*Math.PI);
   A.rotation.set(-1.45-e2*.35,0,-.1*mirror);
   FO.rotation.x=-.1;
   if(alive(player,'torso'))player.P.torso.rotation.y=-.25*e2*mirror;
   player.model.position.addScaledVector(f,e2*.35);
  } else {
   var e3=1-Math.pow(Math.max(0,1-p),3);
   A.rotation.set(-2.6+e3*3.5,0,-.1*mirror);
   FO.rotation.x=-.2;
   if(alive(player,'torso'))player.P.torso.rotation.x=-.2+e3*.5;
  }
  if(swing.style==='blade'){
   if(p>.2&&p<.92)bladeSweep();
   else {swing.pA=null;swing.pB=null;}
  } else if(!swing.done&&p>(swing.style==='smash'?.5:.34)){swing.done=true;resolveSwing();}
  if(player.weapon){
   var la=new THREE.Vector3(0,.34,0),lb=new THREE.Vector3(0,.33+def.len*1.02,0);
   player.weapon.localToWorld(la);player.weapon.localToWorld(lb);
   pushTrail(la,lb);
  }
  if(swing.t<=0)swing.t=0;
 } else {
  swing.t=0;
  sanitize(player.P);
  trailMat.opacity*=Math.pow(.0005,dt);
  if(trailMat.opacity<.03){trailMesh.visible=false;trailPts.length=0;trailGeo.setDrawRange(0,0);}
  if(A&&A.parent){
   if(player.blocking){
    A.rotation.set(-1.5,0,-.5*mirror);FO.rotation.x=-1.0;
    if(alive(player,'torso'))player.P.torso.rotation.y*=.8;
   } else {
    A.rotation.x=-.42+Math.sin(now*1.8)*.04-player.pitch*.45;
    A.rotation.z=-.22*mirror;A.rotation.y=-.25*mirror;
    FO.rotation.x=-.85;
    var mi=handMount();if(mi)mi.rotation.x+=(1.15-mi.rotation.x)*Math.min(1,dt*8);
    if(alive(player,'torso')){player.P.torso.rotation.y*=.85;player.P.torso.rotation.z*=.85;}
   }
  }
  var o2=(player.hand==='R')?player.P.armLU:player.P.armRU;
  if(o2&&o2.parent&&!player.crawl){o2.rotation.x=-st*.7;o2.rotation.z=0;}
 }
 if(player.crawl){
  if(alive(player,'armLU'))player.P.armLU.rotation.x=-1.3+Math.sin(now*6)*.5;
  if(alive(player,'armRU')&&swing.t<=0)player.P.armRU.rotation.x=-1.3+Math.cos(now*6)*.5;
 }
 player.model.visible=(camMode==='third')&&!dead;
 document.getElementById('blockind').style.opacity=player.blocking?1:0;
 if(camMode==='third'){
  var tgt=player.pos.clone().add(new THREE.Vector3(0,(player.crawl?1.3:2.6)-player.pitch*2.3,0)).addScaledVector(f,-5.2).addScaledVector(r,.8);
  if(tgt.y<.55)tgt.y=.55;
  camPos.lerp(tgt,Math.min(1,dt*10));
  camera.position.copy(camPos);camera.rotation.set(0,0,0);
  camera.lookAt(player.pos.clone().add(new THREE.Vector3(0,(player.crawl?.7:1.5)+player.pitch*3,0)).addScaledVector(f,3.2));
 } else {
  camera.position.set(player.pos.x,player.pos.y+eyeHeight(),player.pos.z);
  camera.rotation.set(player.pitch,player.yaw,0);
 }
 if(shakeAmt>.001){
  camera.position.x+=(Math.random()-.5)*shakeAmt*.6;
  camera.position.y+=(Math.random()-.5)*shakeAmt*.6;
  shakeAmt*=Math.pow(.02,dt);
 }
 camera.updateMatrixWorld();
 if(player.fpRig){
  player.fpRig.visible=(camMode==='first')&&hasHand()&&!!player.weapon&&!dead;
  if(player.fpRig.visible){
   var rig=player.fpRig;
   var bob=Math.sin(now*9)*Math.min(1,mv/7)*.022,sway=Math.cos(now*4.5)*Math.min(1,mv/7)*.016;
   var side=(player.hand==='L')?-1:1;
   if(swing.t>0){
    var pp=Math.max(0,Math.min(1,1-swing.t/swing.dur));
    if(swing.style==='blade'){
     var ee=1-Math.pow(Math.max(0,1-pp),2.2),ss=(1-2*ee);
     rig.position.set(.3*side+swing.cx*ss*1.0+sway,-.28+swing.cy*ss*.6+bob,-.55+Math.sin(pp*Math.PI)*.3);
     rig.rotation.set(-.15-swing.cy*ss*1.5,-.18*side-swing.cx*ss*2.0,-.12-swing.cx*ss*1.9);
    } else if(swing.style==='thrust'){
     var tt2=Math.sin(pp*Math.PI);
     rig.position.set(.14*side+sway,-.2+bob,-.5-tt2*.75);
     rig.rotation.set(-.05,-.05*side,-.06);
    } else {
     var mm=1-Math.pow(Math.max(0,1-pp),3);
     rig.position.set(.28*side+sway,-.1+.5*Math.sin(pp*Math.PI)-mm*.35+bob,-.6+Math.sin(pp*Math.PI)*.3);
     rig.rotation.set(-1.4+mm*2.3,-.15*side,-.1);
    }
   } else if(player.blocking){
    rig.position.set(.12*side+sway,-.12+bob,-.5);rig.rotation.set(.15,-1.35*side,-1.15*side);
   } else {
    rig.position.set(.3*side+sway,-.3+bob,-.55);
    rig.rotation.set(-.12+Math.sin(now*1.7)*.02,-.18*side,-.12*side);
   }
  }
 }
 if(running&&!dead&&!paused){
  aliveCount=0;
  for(var i=0;i<enemies.length;i++){
   var e=enemies[i];if(e.gone)continue;
   aliveCount++;
   if(e.slow>0)e.slow-=dt;
   if(e.stagger>0)e.stagger-=dt;
   if(e.vy){e.root.position.y+=e.vy*dt;e.vy-=30*dt;
    if(e.root.position.y<=(e.fly?2:0)){e.root.position.y=e.fly?2:0;e.vy=0;}}
   if(e.burnParts){
    for(var bn in e.burnParts){
     if(e.lost[bn]){delete e.burnParts[bn];continue;}
     e.burnParts[bn]-=dt;
     var bp4=e.P[bn];
     if(bp4&&bp4.parent&&Math.random()<dt*7){
      var bw=new THREE.Vector3();bp4.getWorldPosition(bw);
      burst(bw,0xff7a1e,2,.7,false,.1);
     }
     if(e.burnParts[bn]<=0){
      if(Math.random()<.55&&bp4&&bp4.parent){
       severNode(e,bn,WEAPONS[5],e.root.position.clone().sub(player.pos),null);
       if(!canWalk(e))e.crawl=true;else if(!bothLegs(e))e.hop=true;
       showMsg('BURNED THROUGH',700);
      }
      delete e.burnParts[bn];
     }
    }
   }
   if(e.burn>0){
    e.burn-=dt;
    if(Math.random()<.5)burst(e.root.position.clone().add(new THREE.Vector3((Math.random()-.5)*.5,.8+Math.random()*1.1,(Math.random()-.5)*.5)),0xff7a1e,2,.8,false,.12);
    if(Math.random()<dt*.8){
     var pool2=['armLF','armRF','legLF','legRF','armLU','armRU','legLU','legRU'].filter(function(n){return !e.lost[n]&&e.P[n]&&e.P[n].parent;});
     if(pool2.length)severNode(e,pool2[(Math.random()*pool2.length)|0],WEAPONS[5],null,null);
     else enemyDown(e,WEAPONS[5],null,null);
     if(!canWalk(e))e.crawl=true;else if(!bothLegs(e))e.hop=true;
    }
    if(e.gone)continue;
   }
   sanitize(e.P);
   var to=player.pos.clone().sub(e.root.position);to.y=0;
   var d=to.length();if(d>.001)to.normalize();
   e.root.rotation.y=Math.atan2(to.x,to.z);
   var eb=e.P.body;
   if(e.crawl){eb.position.y=-.62;eb.rotation.x=1.15;}
   else if(e.hop){eb.position.y=-.18+Math.abs(Math.sin(now*7))*.22;eb.rotation.z=Math.sin(now*7)*.12;eb.rotation.x=0;}
   else{eb.position.y+=(0-eb.position.y)*Math.min(1,dt*8);
        eb.rotation.x+=(0-eb.rotation.x)*Math.min(1,dt*8);
        eb.rotation.z+=(0-eb.rotation.z)*Math.min(1,dt*8);}
   var bs=e.ty.speed*(e.crawl?.3:(e.hop?.55:1))*(e.slow>0?.45:1)*(e.stagger>0?.15:1);
   var want=e.ty.ranged?9:(e.ty.reach*.72);
   if(e.fly){e.bob+=dt;
    var ty2=2.6+Math.sin(e.bob*1.6)*.8+(player.pos.y>2?player.pos.y*.6:0);
    e.root.position.y+=(ty2-e.root.position.y)*Math.min(1,dt*2.2);}
   if(d>want)e.root.position.addScaledVector(to,bs*dt);
   else if(e.ty.ranged&&d<7)e.root.position.addScaledVector(to,-bs*.7*dt);
   clampToBounds(e.root.position);
   e.walkT+=dt*bs*3;
   var ls=Math.sin(e.walkT)*.55;
   if(!e.crawl&&!e.hop){
    if(alive(e,'legLU'))e.P.legLU.rotation.x=ls;
    if(alive(e,'legRU'))e.P.legRU.rotation.x=-ls;
   } else if(e.crawl){
    if(alive(e,'armLU'))e.P.armLU.rotation.x=-1.4+Math.sin(e.walkT*2)*.6;
    if(alive(e,'armRU'))e.P.armRU.rotation.x=-1.4+Math.cos(e.walkT*2)*.6;
   }
   if(e.ty.dashes&&!e.crawl){
    e.dashT-=dt;
    if(e.dashT<=0&&d>4&&d<14){
     e.root.position.addScaledVector(to,3.2);e.dashT=2.6+Math.random()*2;
     burst(e.root.position.clone().add(new THREE.Vector3(0,1,0)),0x00e0a0,16,4,false,.1);
     noise(.18,1600,400,2,.12);
    }
   }
   if(e.ty.explodes){
    if(e.fuse<0&&d<3.4)  {e.fuse=1.1;showMsg('BOMBER',700);}
    if(e.fuse>0){
     e.fuse-=dt;
     if(e.P.fuseLamp)e.P.fuseLamp.material.color.setHex((Math.sin(now*30)>0)?0xffff00:0xff2200);
     if(e.fuse<=0){
      var ep2=e.root.position.clone().add(new THREE.Vector3(0,1,0));
      burst(ep2,0xff8a1e,60,12,false,.2);burst(ep2,0xffe08a,30,8,false,.14);
      decal(new THREE.Vector3(ep2.x,0,ep2.z),0x1b0f06,.8,.6);
      sfxKill();shake(.7);
      if(!dead&&ep2.distanceTo(player.pos)<4.6&&player.iFrames<=0){
       var pool3=['armLF','armRF','legLF','legRF','armLU','legLU'].filter(function(n){return !player.lost[n];});
       player.vel.addScaledVector(player.pos.clone().sub(ep2).setY(0).normalize(),16);player.vel.y+=8;
       if(pool3.length)severPlayer(pool3[(Math.random()*pool3.length)|0],WEAPONS[5],player.pos.clone().sub(ep2),null);
       else die();
      }
      for(var oi=0;oi<enemies.length;oi++){
       var o3=enemies[oi];
       if(o3===e||o3.gone)continue;
       if(o3.root.position.distanceTo(ep2)<5)enemyDown(o3,WEAPONS[5],o3.root.position.clone().sub(ep2),null);
      }
      e.gone=true;scene.remove(e.root);
      continue;
     }
    }
   }
   e.atkT-=dt;
   var canAtk=alive(e,'armRU')&&alive(e,'armRF');
   if(e.swing>0){
    e.swing-=dt;
    var ep=Math.max(0,Math.min(1,1-e.swing/.62)),eez=1-Math.pow(Math.max(0,1-ep),2.2),es=(1-2*eez);
    if(alive(e,'armRU')){
     if(e.ty.thrust){e.P.armRU.rotation.set(-1.4-Math.sin(ep*Math.PI)*.4,0,-.1);}
     else if(e.ty.smash){e.P.armRU.rotation.set(-2.5+eez*3.4,0,-.1);}
     else{var elift=Math.min(1,ep*4);
          e.P.armRU.rotation.x=(-1.45*elift-.2*(1-elift))+1.35*Math.sin(e.cutAng)*es;
          e.P.armRU.rotation.y=-1.6*Math.cos(e.cutAng)*es;
          e.P.armRU.rotation.z=-.2-.45*Math.cos(e.cutAng)*es;
          if(alive(e,'armRF'))e.P.armRF.rotation.x=-.7+Math.sin(ep*Math.PI)*.6;}
    }
    if(!e.hitDone&&ep>.55){
     e.hitDone=true;
     if(e.ty.ranged)fireArrow(e);
     else if(d<e.ty.reach&&Math.abs(player.pos.y-e.root.position.y)<2.4)enemyStrike(e,WEAPONS[e.ty.w]);
    }
   } else if(canAtk&&e.stagger<=0&&e.atkT<=0&&(e.ty.ranged?d<20:d<e.ty.reach*.95)){
    e.swing=.62;e.hitDone=false;
    if(e.ty.dual&&e.comboLeft>0){e.comboLeft--;e.atkT=.34;}
    else{e.atkT=e.ty.cd+Math.random()*.6;if(e.ty.dual)e.comboLeft=1;}
    var pk2=Math.random();
    e.cutAng=pk2<.5?0:(pk2<.75?Math.PI/2:(Math.random()<.5?Math.PI/4:-Math.PI/4));
    burst(e.root.position.clone().add(new THREE.Vector3(0,1.7*e.ty.scale,0)),0xff6a6a,6,1.2,false,.11);
    noise(.16,2000,900,2,.09);
   } else if(alive(e,'armRU')&&!e.crawl){
    e.P.armRU.rotation.x+=(-.4-e.P.armRU.rotation.x)*Math.min(1,dt*6);
    e.P.armRU.rotation.y+=(0-e.P.armRU.rotation.y)*Math.min(1,dt*6);
    e.P.armRU.rotation.z+=(-.15-e.P.armRU.rotation.z)*Math.min(1,dt*6);
   }
  }
  for(var q=enemies.length-1;q>=0;q--)if(enemies[q].gone)enemies.splice(q,1);
  for(var li2=allies.length-1;li2>=0;li2--){
   var al=allies[li2];
   if(al.gone){scene.remove(al.root);allies.splice(li2,1);continue;}
   sanitize(al.P);
   var tgt=null,tdist=1e9;
   for(var ti2=0;ti2<enemies.length;ti2++){
    var en2=enemies[ti2];if(en2.gone)continue;
    var dd2=en2.root.position.distanceTo(al.root.position);
    if(dd2<tdist){tdist=dd2;tgt=en2;}
   }
   var aim2=tgt?tgt.root.position.clone():player.pos.clone();
   var to2=aim2.sub(al.root.position);to2.y=0;
   var ad=to2.length();if(ad>.001)to2.normalize();
   al.root.rotation.y=Math.atan2(to2.x,to2.z);
   var want2=tgt?2.4:3;
   if(ad>want2)al.root.position.addScaledVector(to2,3.2*dt);
   clampToBounds(al.root.position);
   al.walkT+=dt*9;
   if(alive(al,'legLU'))al.P.legLU.rotation.x=Math.sin(al.walkT)*.5;
   if(alive(al,'legRU'))al.P.legRU.rotation.x=-Math.sin(al.walkT)*.5;
   al.atkT-=dt;
   if(al.swing>0){
    al.swing-=dt;
    var ap2=Math.max(0,Math.min(1,1-al.swing/.5)),aez=1-Math.pow(Math.max(0,1-ap2),2.2),asg=(1-2*aez);
    if(alive(al,'armRU')){
     var alift=Math.min(1,ap2*4);
     al.P.armRU.rotation.x=(-1.45*alift-.2*(1-alift))+1.35*Math.sin(al.cutAng)*asg;
     al.P.armRU.rotation.y=-1.6*Math.cos(al.cutAng)*asg;
    }
    if(!al.hitDone&&ap2>.55&&tgt&&tdist<3.2){
     al.hitDone=true;
     var apush=tgt.root.position.clone().sub(al.root.position).setY(0);
     var pool5=['armRF','armRU','legLU','legRU','head','torso'].filter(function(n){return !tgt.lost[n]&&tgt.P[n]&&tgt.P[n].parent;});
     if(pool5.length){
      var chosen=pool5[(Math.random()*pool5.length)|0];
      if(FATAL[chosen]){severNode(tgt,chosen,WEAPONS[al.ty.w],apush,null);enemyDown(tgt,WEAPONS[al.ty.w],apush,null);}
      else{severNode(tgt,chosen,WEAPONS[al.ty.w],apush,null);
       if(!canWalk(tgt))tgt.crawl=true;else if(!bothLegs(tgt))tgt.hop=true;}
     }
    }
   } else if(tgt&&tdist<3&&al.atkT<=0){
    al.swing=.5;al.hitDone=false;al.atkT=1.2+Math.random()*.5;
    al.cutAng=Math.random()<.6?0:-Math.PI/2;
   } else if(alive(al,'armRU')){
    al.P.armRU.rotation.x+=(-.5-al.P.armRU.rotation.x)*Math.min(1,dt*6);
    al.P.armRU.rotation.y+=(0-al.P.armRU.rotation.y)*Math.min(1,dt*6);
   }
  }
  for(var ai=arrows.length-1;ai>=0;ai--){
   var ar=arrows[ai];
   ar.m.position.addScaledVector(ar.dir,26*dt);ar.life-=dt;
   var hit=false;
   for(var k2=0;k2<CUTS.length;k2++){
    var nm=CUTS[k2];if(player.lost[nm])continue;
    var pp2=player.P[nm];if(!pp2||!pp2.parent)continue;
    var wp3=new THREE.Vector3();pp2.getWorldPosition(wp3);
    if(ar.m.position.distanceTo(wp3)<.42){
     if(player.blocking&&ar.dir.clone().negate().dot(f)>.25){
      burst(ar.m.position.clone(),0xbfe9ff,18,4,false,.1);sfxClang();showMsg('DEFLECTED',400);
     } else severPlayer(nm,{kind:'steel',el:'none',color:0xd8dde8},ar.dir.clone(),null);
     hit=true;break;
    }
   }
   if(hit||ar.life<=0||ar.m.position.y<0){scene.remove(ar.m);arrows.splice(ai,1);}
  }
  spawnT-=dt;
  var maxAlive=Math.min(2+wave,LOW?5:8);
  if(spawnT<=0&&aliveCount<maxAlive&&waveKills+aliveCount<waveNeed){
   var boss=(wave%5===0&&waveKills===0&&aliveCount===0);
   spawnEnemy(boss?'colossus':null);spawnT=boss?3:1.1+Math.random();
  }
  if(waveKills>=waveNeed&&aliveCount===0){
   wave++;waveKills=0;waveNeed=3+wave*2;
   if(mods.spare){
    var regrown=0;
    for(var ri=CUTS.length-1;ri>=0&&regrown<mods.spare;ri--){
     var rn=CUTS[ri];
     if(player.lost[rn]&&!FATAL[rn]){player.lost[rn]=false;regrown++;}
    }
    if(regrown){var keep=player.wIdx;rebuildPlayer();player.wIdx=keep;
     if(canWalk(player)){player.crawl=false;if(bothLegs(player))player.hop=false;}
     showMsg('LIMB REGROWN',1100);sfxPick();}
   }
   document.getElementById('wave').textContent='WAVE '+wave;
   spawnT=1.7;sfxWave();openUpgrades();showMsg('WAVE '+wave,1300);
  }
  document.getElementById('fuelfill').style.width=Math.max(0,player.fuel/(100*mods.fuel)*100)+'%';
 }
 for(var ti=0;ti<torches.length;ti++){
  var tc=torches[ti];tc.p+=dt*(6+ti);
  var fv=.85+Math.sin(tc.p)*.12+Math.sin(tc.p*2.7)*.06;
  if(tc.s)tc.s.scale.set(1.5*fv,1.6*fv,1);
  if(tc.l)tc.l.intensity=.6*fv+.2;
  if(tc.ring){tc.ring.rotation.z+=dt*.4;tc.ring.material.opacity=.35+Math.sin(tc.p*.7)*.15;}
  if(tc.lava&&tc.l)tc.l.intensity=1+Math.sin(tc.p*.5)*.3;
 }
 updateCrosshair();
}
function updateFX(dt){
 for(var ci=chunks.length-1;ci>=0;ci--){
  var ck=chunks[ci];ck.life-=dt;
  if(ck.burn>0){ck.burn-=dt;ck.mat.emissiveIntensity=Math.max(0,ck.burn/3.2)*1.2;
   if(Math.random()<dt*8){var it0=ck.items[(Math.random()*ck.n)|0];
    if(it0)burst(it0.p.clone(),0xff7a1e,2,.7,false,.09);}}
  for(var q2=0;q2<ck.n;q2++){
   var it=ck.items[q2];
   if(!it.rest){
    it.v.y-=24*dt;
    it.p.addScaledVector(it.v,dt);
    it.r.x+=it.w.x*dt;it.r.y+=it.w.y*dt;it.r.z+=it.w.z*dt;
    if(it.p.y<it.s*.5+.2){
     it.p.y=it.s*.5+.2;
     if(Math.abs(it.v.y)<1.6){it.rest=true;it.v.set(0,0,0);it.w.set(0,0,0);}
     else{it.v.y*=-.28;it.v.x*=.7;it.v.z*=.7;it.w.multiplyScalar(.6);}
    }
   }
   ck.dummy.position.copy(it.p);
   ck.dummy.rotation.copy(it.r);
   ck.dummy.scale.setScalar(it.s*(ck.life<1?Math.max(.05,ck.life):1));
   ck.dummy.updateMatrix();
   ck.im.setMatrixAt(q2,ck.dummy.matrix);
  }
  ck.im.instanceMatrix.needsUpdate=true;
  if(ck.life<1){ck.mat.opacity=Math.max(0,ck.life);}
  if(ck.life<=0){scene.remove(ck.im);ck.im.dispose();ck.mat.dispose();chunks.splice(ci,1);}
 }
 for(var fi=flying.length-1;fi>=0;fi--){
  var fw=flying[fi];
  fw.vel.y-=13*dt;
  fw.obj.position.addScaledVector(fw.vel,dt);
  fw.obj.rotation.x+=fw.spin.z*dt;
  fw.life-=dt;
  var landed=false;
  for(var ei=0;ei<enemies.length&&fw.hits<1;ei++){
   var en=enemies[ei];if(en.gone)continue;
   var best=null,bd=1e9;
   for(var ci2=0;ci2<CUTS.length;ci2++){
    var cn=CUTS[ci2];if(en.lost[cn])continue;
    var cp=en.P[cn];if(!cp||!cp.parent)continue;
    var cw=new THREE.Vector3();cp.getWorldPosition(cw);
    var dd=cw.distanceTo(fw.obj.position);
    if(dd<bd){bd=dd;best=cn;}
   }
   if(best&&bd<.75*en.ty.scale){
    fw.hits=1;
    var pushv=en.root.position.clone().sub(fw.obj.position).setY(0);
    if(FATAL[best]){severNode(en,best,fw.def,pushv,null);enemyDown(en,fw.def,pushv,null);}
    else{severNode(en,best,fw.def,pushv,null);
     if(!canWalk(en))en.crawl=true;else if(!bothLegs(en))en.hop=true;}
    fw.vel.multiplyScalar(.15);landed=true;
   }
  }
  if(fw.obj.position.y<=.25){fw.obj.position.y=.25;landed=true;}
  if(landed||fw.life<=0){
   fw.obj.rotation.set(0,Math.random()*6,1.35);
   var rec2={obj:fw.obj,vel:new THREE.Vector3(),angVel:new THREE.Vector3(),life:999,pickup:true,idx:fw.idx};
   debris.push(rec2);pickups.push(rec2);
   flying.splice(fi,1);
  }
 }
 for(var i=debris.length-1;i>=0;i--){
  var d=debris[i];
  d.vel.y-=22*dt;
  d.obj.position.addScaledVector(d.vel,dt);
  d.obj.rotation.x+=d.angVel.x*dt;d.obj.rotation.y+=d.angVel.y*dt;d.obj.rotation.z+=d.angVel.z*dt;
  if(d.obj.position.y<.2){
   if(d.vel.y<-4&&Math.random()<.5)noise(.09,320,120,1,.07,'lowpass');
   d.obj.position.y=.2;d.vel.y*=-.32;d.vel.x*=.78;d.vel.z*=.78;d.angVel.multiplyScalar(.65);
  }
  if(d.burn>0){d.burn-=dt;if(Math.random()<.25)burst(d.obj.position.clone(),0xff7a1e,2,.9,false,.11);}
  if(d.pickup)continue;
  if(d.crumble>0){
   d.crumble-=dt;
   if(d.crumble<=0){
    shatterNode(d.obj,d.crumbleCol,d.crumbleN,d.vel.clone().multiplyScalar(.35),d.crumbleBurn);
    scene.remove(d.obj);debris.splice(i,1);
    if(!LOW)sfxCut(T().gore==='blood'?'blood':'metal');
    continue;
   }
  }
  d.life-=dt;
  if(d.life<1)d.obj.traverse(function(o){if(o.material){o.material.transparent=true;o.material.opacity=Math.max(0,d.life);}});
  if(d.life<=0){scene.remove(d.obj);debris.splice(i,1);}
 }
 for(var j=particles.length-1;j>=0;j--){
  var p=particles[j];p.life-=dt;
  if(p.fadeMesh){
   p.pts.material.opacity=Math.max(0,p.life*2.6);
   p.pts.scale.x=1+(.35-p.life)*4;
   if(p.life<=0){scene.remove(p.pts);particles.splice(j,1);}
   continue;
  }
  var pos=p.pts.geometry.attributes.position;
  for(var k=0;k<p.vels.length;k++){
   var v=p.vels[k];
   if(p.grav)v.y-=16*dt;
   pos.array[k*3]+=v.x*dt;pos.array[k*3+1]+=v.y*dt;pos.array[k*3+2]+=v.z*dt;
   if(p.grav&&pos.array[k*3+1]<.22){pos.array[k*3+1]=.22;v.set(0,0,0);}
  }
  pos.needsUpdate=true;
  p.pts.material.opacity=Math.max(0,p.life/1.2);
  if(p.life<=0){scene.remove(p.pts);particles.splice(j,1);}
 }
 if(ambFX){
  var ap=ambFX.pts.geometry.attributes.position,tt=performance.now()/1000;
  for(var a=0;a<ambFX.n;a++){
   ap.array[a*3+1]+=ambFX.vel[a]*dt;
   if(theme==='sengoku'||theme==='frozen'||theme==='ruins'){
    ap.array[a*3]+=Math.sin(tt*1.2+a)*dt*1.1;
    ap.array[a*3+2]+=Math.cos(tt*.9+a)*dt*.8;
    if(ap.array[a*3+1]<0)ap.array[a*3+1]=18+Math.random()*4;
   } else if(ap.array[a*3+1]>20)ap.array[a*3+1]=0;
  }
  ap.needsUpdate=true;
 }
}
function loop(){
 requestAnimationFrame(loop);
 if(!bladeVis()||document.hidden){clock.getDelta();return;}
 var raw=Math.min(.05,clock.getDelta());
 var dt=raw;
 if(hitStop>0){hitStop-=raw;dt*=.15;}
 else if(slowmo>0){slowmo-=raw;dt*=.42;}
 update(dt);updateFX(dt);
 if(pixLevels[pixIdx]===1){
  renderer.setRenderTarget(null);renderer.clear();
  renderer.render(scene,camera);
  if(camMode==='first'){renderer.clearDepth();renderer.render(fpScene,fpCam);}
 } else {
  renderer.setRenderTarget(rt);renderer.clear();
  renderer.render(scene,camera);
  if(camMode==='first'){renderer.clearDepth();renderer.render(fpScene,fpCam);}
  renderer.setRenderTarget(null);renderer.clear();
  renderer.render(quadScene,quadCam);
 }
}
loop();
window.__bladeSpawn=function(n){for(var i=0;i<(n||1);i++){spawnEnemy();var e=enemies[enemies.length-1],a=player.yaw+Math.PI+(i-(n-1)/2)*.45;e.root.position.set(player.pos.x+Math.sin(a)*(4.5+i*1.3),0,player.pos.z+Math.cos(a)*(4.5+i*1.3))}return enemies.length};
window.__bladeSetPaused=function(v){paused=v?true:(document.getElementById('upg').style.display==='flex');if(v){for(var k in keys)keys[k]=false;touchJet=false;player.blocking=false;dragging=false;}};
}catch(err){bootMsg('crash');window.__err("BOOT ERROR: "+(err&&err.stack?err.stack:err));}
};
window.__bladeRegistered=true;
