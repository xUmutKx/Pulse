
/* ==================== NEBULA VOYAGER (fixed & integrated) ==================== */
(() => {
'use strict';
const TAU=Math.PI*2;
const rand=(a=1,b)=> b===undefined ? Math.random()*a : a+Math.random()*(b-a);
const randi=(a,b)=> Math.floor(rand(a,b+1));
const pick=a=>a[Math.floor(Math.random()*a.length)];
const clamp=(v,a,b)=>v<a?a:v>b?b:v;
const lerp=(a,b,t)=>a+(b-a)*t;
const approach=(v,t,d)=> v<t?Math.min(t,v+d):Math.max(t,v-d);
const hypot=Math.hypot;
function hsl(h,s,l){
  s=clamp(s,0,1); l=clamp(l,0,1);
  const c=(1-Math.abs(2*l-1))*s;
  const hp=(((h%360)+360)%360)/60;
  const x=c*(1-Math.abs(hp%2-1));
  let r=0,g=0,b=0;
  if(hp<1){r=c;g=x;} else if(hp<2){r=x;g=c;} else if(hp<3){g=c;b=x;}
  else if(hp<4){g=x;b=c;} else if(hp<5){r=x;b=c;} else {r=c;b=x;}
  const m=l-c/2;
  return [Math.round((r+m)*255),Math.round((g+m)*255),Math.round((b+m)*255)];
}
function hash2(x,y){ const n=Math.sin(x*127.1+y*311.7)*43758.5453123; return n-Math.floor(n); }
function vnoise(x,y){
  const xi=Math.floor(x), yi=Math.floor(y);
  const xf=x-xi, yf=y-yi;
  const u=xf*xf*(3-2*xf), v=yf*yf*(3-2*yf);
  const a=hash2(xi,yi), b=hash2(xi+1,yi), c=hash2(xi,yi+1), d=hash2(xi+1,yi+1);
  return a+(b-a)*u+(c-a)*v+(a-b-c+d)*u*v;
}
function fbm(x,y,oct=4){
  let s=0,a=0.5,f=1,total=0;
  for(let i=0;i<oct;i++){ s+=a*vnoise(x*f,y*f); total+=a; a*=0.5; f*=2.13; }
  return s/total;
}
const canvas=document.getElementById('game');
const ctx=canvas.getContext('2d');
let W=innerWidth, H=innerHeight, DPR=1;
function resize(){
  DPR=Math.min(window.devicePixelRatio||1,2);
  W=innerWidth; H=innerHeight;
  canvas.width=W*DPR; canvas.height=H*DPR;
  canvas.style.width=W+'px'; canvas.style.height=H+'px';
  ctx.setTransform(DPR,0,0,DPR,0,0);
}
addEventListener('resize',resize);
addEventListener('orientationchange',()=>setTimeout(resize,120));
resize();
addEventListener('contextmenu',e=>{if(window.__nebulaVisible)e.preventDefault();});
document.addEventListener('touchmove',e=>{const root=document.getElementById('nebulaRoot');if(!root||root.classList.contains('hidden'))return;e.preventDefault();},{passive:false});
const state={
  started:false, paused:false, shop:false,
  mode:'space', camMode:0,
  credits:0, totalDiscovered:0, bestSys:0,
  sysIndex:0, galaxyIndex:0,
  galaxy:{name:'', hue:220},
  energy:100, hull:100, shield:0, shieldMax:0, lastHit:0,
  invT:0, scanT:0, scanR:0,
  warping:false, warpT:0,
  docking:false, dockT:0,
  auto:null, lastAutoTarget:'planet',
  deadT:0, trans:null, landing:null,
  upgrades:{engine:0,laser:0,shield:0},
  fps:60, shake:0, saveT:0, firstWorm:false
};
const ship={x:0,y:0,vx:0,vy:0,a:0,r:14,thrusting:false,turn:0};
const cam={x:0,y:0};
const input={boost:false,brake:false,fire:false,up:false,left:false,right:false};
const joy={active:false,id:0,bx:0,by:0,dx:0,dy:0,mag:0};
let sys=null, surf=null, time=0, fireCd=0, last=performance.now();
let bullets=[], plasma=[], parts=[], floats=[], msgs=[];
const msgsMax=4;
function msg(text,color='#cfe3ff'){ msgs.push({text,t:0,life:4.5,color}); if(msgs.length>msgsMax) msgs.shift(); }
function floatText(x,y,text,color='#9ff'){
  if(floats.length>24) floats.shift();
  floats.push({x,y,text,color,life:1.3,t:0});
}
function save(){ try{ MegaSave.set('nebula',{credits:state.credits,bestSys:state.bestSys,disc:state.totalDiscovered,up:state.upgrades,gal:state.galaxyIndex}); }catch(e){} }
function loadSave(){ try{
  const d=MegaSave.get('nebula');
  if(d){ state.credits=d.credits||0; state.bestSys=d.bestSys||0; state.totalDiscovered=d.disc||0;
    state.galaxyIndex=d.gal||0;
    if(d.up){ state.upgrades.engine=d.up.engine||0; state.upgrades.laser=d.up.laser||0; state.upgrades.shield=d.up.shield||0; } }
}catch(e){} }
function upCost(lvl){ return Math.round(60*Math.pow(1.7,lvl)/10)*10; }
const laserDmg=()=>1+state.upgrades.laser;
const fireCdMax=()=>0.16*Math.pow(0.9,state.upgrades.laser);
const accelBase=()=>360+30*state.upgrades.engine;
const maxVelBase=()=>430+45*state.upgrades.engine;
let AC=null, master, engineGain, engineOsc, engineOsc2, engineFilter, noiseBuf, muted=false;
function initAudio(){
  if(AC){ if(AC.state==='suspended') AC.resume(); return; }
  try{
    AC=new (window.AudioContext||window.webkitAudioContext)();
    master=AC.createGain(); master.gain.value=muted?0:0.45; master.connect(AC.destination);
    const len=AC.sampleRate*2;
    noiseBuf=AC.createBuffer(1,len,AC.sampleRate);
    const d=noiseBuf.getChannelData(0);
    for(let i=0;i<len;i++) d[i]=Math.random()*2-1;
    engineFilter=AC.createBiquadFilter(); engineFilter.type='lowpass'; engineFilter.frequency.value=380; engineFilter.Q.value=2;
    engineGain=AC.createGain(); engineGain.gain.value=0;
    engineOsc=AC.createOscillator(); engineOsc.type='sawtooth'; engineOsc.frequency.value=55;
    engineOsc2=AC.createOscillator(); engineOsc2.type='triangle'; engineOsc2.frequency.value=83;
    engineOsc.connect(engineFilter); engineOsc2.connect(engineFilter);
    engineFilter.connect(engineGain); engineGain.connect(master);
    engineOsc.start(); engineOsc2.start();
  }catch(e){ AC=null; }
}
function noiseNode(t,dur,vol,fLow,fHigh){
  if(!AC||muted) return;
  const src=AC.createBufferSource(); src.buffer=noiseBuf; src.loop=true;
  const f=AC.createBiquadFilter(); f.type='lowpass';
  f.frequency.setValueAtTime(fHigh,t);
  f.frequency.exponentialRampToValueAtTime(Math.max(40,fLow),t+dur);
  const g=AC.createGain(); g.gain.setValueAtTime(vol,t);
  g.gain.exponentialRampToValueAtTime(0.001,t+dur);
  src.connect(f); f.connect(g); g.connect(master);
  src.start(t); src.stop(t+dur+0.05);
}
function tone(type,f0,f1,dur,vol,delay=0){
  if(!AC||muted) return;
  const t=AC.currentTime+delay;
  const o=AC.createOscillator(); o.type=type;
  o.frequency.setValueAtTime(f0,t);
  o.frequency.exponentialRampToValueAtTime(Math.max(20,f1),t+dur);
  const g=AC.createGain(); g.gain.setValueAtTime(vol,t);
  g.gain.exponentialRampToValueAtTime(0.001,t+dur);
  o.connect(g); g.connect(master); o.start(t); o.stop(t+dur+0.05);
}
function playSound(n){
  if(!AC||muted) return;
  try{
    switch(n){
      case 'fire':   tone('square',760,180,0.09,0.10); noiseNode(AC.currentTime,0.06,0.05,900,3000); break;
      case 'boom':   noiseNode(AC.currentTime,0.5,0.32,1600,120); tone('sine',150,40,0.4,0.28); break;
      case 'hit':    noiseNode(AC.currentTime,0.25,0.22,700,200); tone('sawtooth',110,55,0.2,0.18); break;
      case 'collect':tone('sine',640,1280,0.12,0.11); break;
      case 'discover':tone('sine',880,1320,0.25,0.09); tone('sine',1320,1760,0.25,0.07,0.08); break;
      case 'scan':   tone('sine',520,1560,0.4,0.09); break;
      case 'charge': tone('sawtooth',160,900,0.9,0.08); break;
      case 'warp':   tone('sawtooth',120,1900,0.8,0.13); noiseNode(AC.currentTime,0.8,0.10,400,4000); break;
      case 'dock':   tone('sine',523,523,0.15,0.11); tone('sine',784,784,0.22,0.11,0.14); break;
      case 'alert':  tone('square',220,180,0.12,0.09); tone('square',220,180,0.12,0.09,0.16); break;
      case 'land':   noiseNode(AC.currentTime,0.6,0.28,500,80); tone('sine',120,50,0.5,0.24); break;
      case 'upgrade':tone('square',400,800,0.15,0.1); tone('square',600,1200,0.2,0.08,0.12); break;
    }
  }catch(e){}
}
function toggleSound(){
  muted=!muted;
  document.getElementById('bSound').textContent = muted?'🔇':'🔊';
  if(master) master.gain.value = muted?0:0.45;
}
const GLOWS={};
function glowSprite(r,g,b,size=64){
  const k=r+','+g+','+b+','+size;
  if(GLOWS[k]) return GLOWS[k];
  const c=document.createElement('canvas'); c.width=c.height=size;
  const x=c.getContext('2d');
  const gr=x.createRadialGradient(size/2,size/2,0,size/2,size/2,size/2);
  gr.addColorStop(0,`rgba(${r},${g},${b},0.9)`);
  gr.addColorStop(0.35,`rgba(${r},${g},${b},0.32)`);
  gr.addColorStop(1,`rgba(${r},${g},${b},0)`);
  x.fillStyle=gr; x.fillRect(0,0,size,size);
  GLOWS[k]=c; return c;
}
const GLOW_W=glowSprite(255,255,255), GLOW_C=glowSprite(110,210,255),
      GLOW_O=glowSprite(255,160,60), GLOW_G=glowSprite(120,255,170),
      GLOW_P=glowSprite(180,110,255);
function makeNebula(size,hue){
  const c=document.createElement('canvas'); c.width=c.height=size;
  const x=c.getContext('2d');
  const img=x.createImageData(size,size);
  const seedX=rand(100), seedY=rand(100), f=size/130;
  const cx=size/2, cy=size/2, rMax=size*0.5;
  for(let y=0;y<size;y+=2){
    for(let px=0;px<size;px+=2){
      const n=fbm(seedX+px/f, seedY+y/f, 4);
      const edge=1-Math.min(1,hypot(px-cx,y-cy)/rMax);
      const a=Math.max(0,(n-0.52)/0.28)*Math.max(0,edge*edge*1.2);
      if(a>0.012){
        const [r,g,b]=hsl(hue+(n-0.5)*90, 0.5+(n-0.5), 0.28+n*0.5);
        const al=clamp(Math.round(a*215),0,215);
        for(let dy=0;dy<2;dy++) for(let dx=0;dx<2;dx++){
          const i=((y+dy)*size+px+dx)*4;
          img.data[i]=r; img.data[i+1]=g; img.data[i+2]=b; img.data[i+3]=al;
        }
      }
    }
  }
  x.putImageData(img,0,0);
  return c;
}
function makeSpiralGalaxy(size=256,hue=rand(0,360)){
  const c=document.createElement('canvas'); c.width=c.height=size;
  const x=c.getContext('2d');
  const cx=size/2, cy=size/2, R=size/2-4;
  const gr=x.createRadialGradient(cx,cy,0,cx,cy,R*0.55);
  gr.addColorStop(0,'rgba(255,245,220,0.95)');
  gr.addColorStop(0.25,'rgba(255,230,190,0.5)');
  gr.addColorStop(0.7,'rgba(80,90,140,0.12)');
  gr.addColorStop(1,'rgba(0,0,0,0)');
  x.fillStyle=gr; x.fillRect(0,0,size,size);
  const arms=2+randi(1,3), twist=rand(2.4,4.4), n=size*size/9|0;
  for(let i=0;i<n;i++){
    const t=Math.pow(Math.random(),0.55);
    const rr=t*R;
    const armPick=Math.floor(Math.random()*arms);
    const ang=armPick*TAU/arms + rr/R*twist + (Math.random()-0.5)*(0.65-t*0.3);
    const px=cx+Math.cos(ang)*rr, py=cy+Math.sin(ang)*rr;
    const dist=Math.min(1,rr/R), warm=1-dist;
    const [r,g,b]=hsl(hue+warm*45, 0.35+dist*0.5, 0.22+dist*0.7);
    const alpha=0.10+dist*0.55;
    x.fillStyle=`rgba(${r},${g},${b},${alpha})`;
    const s=dist>0.72?1:2;
    x.fillRect(px,py,s,s);
  }
  return c;
}
function makeEllipticalGalaxy(size=180){
  const c=document.createElement('canvas'); c.width=c.height=size;
  const x=c.getContext('2d');
  const cx=size/2, cy=size/2;
  const hue=rand(20,60);
  for(let i=0;i<size*size/14;i++){
    const ang=rand(TAU), rr=Math.pow(Math.random(),0.7);
    const px=cx+Math.cos(ang)*rr*size*0.48, py=cy+Math.sin(ang)*rr*size*0.48*0.62;
    const n=fbm(px*0.03,py*0.03,3);
    const [r,g,b]=hsl(hue+(n-0.5)*40,0.5,0.4+n*0.5);
    x.fillStyle=`rgba(${r},${g},${b},${0.25*(1-rr)+0.12})`;
    x.fillRect(px,py,2,2);
  }
  const gr=x.createRadialGradient(cx,cy,0,cx,cy,size*0.3);
  gr.addColorStop(0,'rgba(255,240,200,0.85)'); gr.addColorStop(1,'rgba(255,220,160,0)');
  x.fillStyle=gr; x.fillRect(0,0,size,size);
  return c;
}
function makeBand(hue){
  const w=2048,h=1024,c=document.createElement('canvas'); c.width=w; c.height=h;
  const x=c.getContext('2d');
  x.fillStyle='#010208'; x.fillRect(0,0,w,h);
  const mid=h/2, spread=h*0.26;
  const neb=makeNebula(256,hue);
  x.globalAlpha=0.55;
  for(let i=0;i<14;i++){
    const y=mid+(Math.random()-0.5)*spread*2;
    x.drawImage(neb, rand(-120,w), y-rand(60,180), rand(300,700), rand(120,320));
  }
  x.globalAlpha=1;
  for(let i=0;i<2600;i++){
    const g=(Math.random()+Math.random()+Math.random())/3;
    const y=mid+(g-0.5)*spread*2.4;
    const px=Math.random()*w;
    const m=Math.random();
    x.fillStyle = m<0.72?'rgba(255,255,255,0.85)':(m<0.88?'rgba(180,210,255,0.9)':'rgba(255,220,170,0.95)');
    x.fillRect(px,y,Math.random()<0.03?2:1,1);
  }
  for(let i=0;i<40;i++){
    const y=mid+(Math.random()-0.5)*spread*1.7;
    const px=Math.random()*w, rr=rand(20,90);
    const gr=x.createRadialGradient(px,y,0,px,y,rr);
    gr.addColorStop(0,'rgba(0,0,5,0.4)'); gr.addColorStop(1,'rgba(0,0,5,0)');
    x.fillStyle=gr; x.beginPath(); x.arc(px,y,rr,0,TAU); x.fill();
  }
  return c;
}
let L0=null, L1=null, L2=null, BAND=null;
function buildL0(){
  const c=document.createElement('canvas'); c.width=c.height=2048;
  const x=c.getContext('2d');
  x.fillStyle='#010309'; x.fillRect(0,0,2048,2048);
  for(let i=0;i<420;i++){
    x.fillStyle=`rgba(200,215,255,${rand(0.12,0.5)})`;
    x.fillRect(rand(0,2048),rand(0,2048),1,1);
  }
  x.globalCompositeOperation='lighter';
  const neb=makeNebula(320,265); x.globalAlpha=0.4;
  x.drawImage(neb,200,250,900,900);
  x.drawImage(neb,1000,1400,760,760);
  x.globalAlpha=1;
  for(let i=0;i<26;i++){
    const g = Math.random()<0.72 ? makeSpiralGalaxy(randi(30,90)) : makeEllipticalGalaxy(randi(36,100));
    x.save();
    x.translate(rand(0,2048),rand(0,2048));
    x.rotate(rand(TAU));
    x.globalAlpha=rand(0.35,0.85);
    x.drawImage(g,-g.width/2,-g.height/2);
    x.restore();
  }
  x.globalAlpha=1; x.globalCompositeOperation='source-over';
  L0={c,s:2048};
}
function regenSky(hue){
  BAND=makeBand(hue);
  L1=makeNebulaLayer(2048,hue,7,230);
  L2=makeNebulaLayer(1536,hue,3,150);
}
function makeNebulaLayer(size,hue,nebCount,stars){
  const c=document.createElement('canvas'); c.width=c.height=size;
  const x=c.getContext('2d');
  x.fillStyle='#010308'; x.fillRect(0,0,size,size);
  x.globalCompositeOperation='lighter';
  for(let i=0;i<nebCount;i++){
    const n=makeNebula(320,hue+rand(-60,60));
    x.globalAlpha=rand(0.22,0.45);
    const s=rand(size*0.18,size*0.4);
    x.drawImage(n, rand(0,size)-s/2, rand(0,size)-s/2, s, s);
  }
  x.globalAlpha=1;
  const colors=[[255,255,255],[200,220,255],[255,235,190],[160,210,255]];
  for(let i=0;i<stars;i++){
    const col=colors[randi(0,colors.length-1)];
    x.fillStyle=`rgba(${col[0]},${col[1]},${col[2]},${rand(0.2,0.9)})`;
    const s=Math.random()<0.03?2:(Math.random()<0.14?1.5:1);
    x.fillRect(rand(0,size),rand(0,size),s,s);
  }
  x.globalCompositeOperation='source-over';
  return {c,s:size};
}
function makePlanetTexture(p){
  const S=256, c=document.createElement('canvas'); c.width=c.height=S;
  const x=c.getContext('2d');
  const [br,bg,bb]=hsl(p.hue,p.sat,0.40);
  x.fillStyle=`rgb(${br},${bg},${bb})`; x.fillRect(0,0,S,S);
  const seed=p.seed;
  switch(p.type){
    case 'gas':
      for(let y=0;y<S;y+=3){
        const t=fbm(y*0.04,seed,4);
        const band=Math.sin(y*0.09+seed*3+t*2);
        const l=clamp(0.30+t*0.4+band*0.08,0.1,0.85);
        const [r,g,b]=hsl(p.hue+(t-0.5)*50+band*12,p.sat,l);
        x.fillStyle=`rgb(${r},${g},${b})`;
        x.fillRect(-30+(t-0.5)*50,y,S+60,4);
      }
      for(let i=0;i<2;i++){
        const sx2=rand(S*0.2,S*0.8), sy2=rand(S*0.25,S*0.75), sr=rand(12,26);
        const sg=x.createRadialGradient(sx2,sy2,0,sx2,sy2,sr);
        sg.addColorStop(0,'rgba(255,235,210,0.85)');
        sg.addColorStop(0.7,'rgba(255,190,150,0.3)');
        sg.addColorStop(1,'rgba(255,180,140,0)');
        x.fillStyle=sg;
        x.beginPath(); x.ellipse(sx2,sy2,sr*1.4,sr*0.8,rand(0,TAU),0,TAU); x.fill();
        x.strokeStyle='rgba(220,160,130,0.4)';
        x.beginPath(); x.ellipse(sx2,sy2,sr*1.4,sr*0.8,0,0,TAU); x.stroke();
      }
      break;
    case 'rocky':
      x.fillStyle=`rgb(${Math.round(br*0.8)},${Math.round(bg*0.8)},${Math.round(bb*0.8)})`;
      x.fillRect(0,0,S,S);
      for(let i=0;i<5;i++){
        const px=rand(20,S-20), py=rand(20,S-20), rr=rand(10,24);
        x.fillStyle='rgba(15,12,10,0.5)';
        x.beginPath(); x.arc(px,py,rr,0,TAU); x.fill();
        x.strokeStyle='rgba(255,245,230,0.25)';
        x.beginPath(); x.arc(px-2,py-2,rr,Math.PI*1.1,Math.PI*1.9); x.stroke();
      }
      for(let i=0;i<38;i++){
        const cx=rand(0,S), cy=rand(0,S), rr=rand(3,13);
        x.fillStyle=`rgba(${Math.round(br*0.4)},${Math.round(bg*0.4)},${Math.round(bb*0.4)},0.55)`;
        x.beginPath(); x.arc(cx,cy,rr,0,TAU); x.fill();
        x.strokeStyle='rgba(255,255,255,0.16)'; x.lineWidth=1;
        x.beginPath(); x.arc(cx-1,cy-1,rr*0.85,Math.PI*0.15,Math.PI*0.85); x.stroke();
      }
      for(let i=0;i<550;i++){
        x.fillStyle=`rgba(${randi(0,1)?'255':'0'},${randi(0,1)?'255':'0'},${randi(0,1)?'255':'0'},${rand(0.05,0.2)})`;
        x.fillRect(rand(0,S),rand(0,S),1.5,1.5);
      }
      break;
    case 'ice':
      x.fillStyle='#cfe6f2'; x.fillRect(0,0,S,S);
      for(let y=0;y<S;y+=2){
        const t=fbm(y*0.06,seed,3);
        if(t>0.58){ x.fillStyle=`rgba(240,255,255,${(t-0.58)*1.2})`; x.fillRect(0,y,S,2); }
      }
      for(let i=0;i<14;i++){
        x.strokeStyle='rgba(30,80,120,0.5)'; x.lineWidth=rand(1,2);
        x.beginPath(); let px=rand(0,S), py=rand(0,S); x.moveTo(px,py);
        for(let j=0;j<6;j++){ px+=rand(-26,26); py+=rand(8,22); x.lineTo(px,py); }
        x.stroke();
      }
      for(let i=0;i<120;i++){
        x.fillStyle='rgba(255,255,255,0.8)';
        x.fillRect(rand(0,S),rand(0,S),1.5,1.5);
      }
      break;
    case 'lava':
      x.fillStyle='#150505'; x.fillRect(0,0,S,S);
      for(let i=0;i<5;i++){
        const lx=rand(0,S), ly=rand(0,S), lr=rand(20,50);
        const lg=x.createRadialGradient(lx,ly,0,lx,ly,lr);
        lg.addColorStop(0,'rgba(255,180,60,0.9)');
        lg.addColorStop(0.5,'rgba(255,90,20,0.45)');
        lg.addColorStop(1,'rgba(160,30,10,0)');
        x.fillStyle=lg;
        x.beginPath(); x.arc(lx,ly,lr,0,TAU); x.fill();
      }
      for(let y=0;y<S;y+=2) for(let px=0;px<S;px+=2){
        const t=fbm(px*0.025+seed,y*0.025+seed*1.7,4);
        if(t>0.62){
          const [r,g,b]=hsl(22,1,0.35+t*0.5);
          x.fillStyle=`rgba(${r},${g},${b},${(t-0.62)*2})`;
          x.fillRect(px,y,3,3);
        }
      }
      break;
    case 'desert':
      for(let i=0;i<40;i++){
        const y=rand(0,S);
        x.strokeStyle=i%2?`rgba(${Math.round(br*0.5)},${Math.round(bg*0.45)},${Math.round(bb*0.35)},0.5)`
                            :`rgba(255,230,190,0.25)`;
        x.lineWidth=rand(2,6);
        x.beginPath(); x.arc(rand(-40,S+40),y,rand(20,90),0,TAU); x.stroke();
      }
      for(let i=0;i<450;i++){
        x.fillStyle=`rgba(${Math.round(br*0.6)},${Math.round(bg*0.6)},${Math.round(bb*0.5)},${rand(0.1,0.3)})`;
        x.fillRect(rand(0,S),rand(0,S),2,2);
      }
      break;
    case 'terra':
      const og=x.createLinearGradient(0,0,0,S);
      og.addColorStop(0,'#1b5a94'); og.addColorStop(1,'#0e3a66');
      x.fillStyle=og; x.fillRect(0,0,S,S);
      for(let y=0;y<S;y+=2) for(let px=0;px<S;px+=2){
        const t=fbm(px*0.010+seed,y*0.010+seed*2,5);
        if(t>0.53){
          const l=clamp((t-0.53)/0.3,0,1);
          const [r,g,b]=hsl(38+l*70,0.5-l*0.15,0.20+l*0.22);
          x.fillStyle=`rgb(${r},${g},${b})`;
          x.fillRect(px,y,3,3);
        }
      }
      for(let y=0;y<S;y+=2) for(let px=0;px<S;px+=2){
        const t=fbm(px*0.05+seed*3,y*0.05-seed,3);
        if(t>0.62){
          x.fillStyle=`rgba(40,80,35,${(t-0.62)*1.6})`;
          x.fillRect(px,y,2,2);
        }
      }
      for(let y=0;y<S;y++){
        const dy=S/2-y;
        if(Math.abs(dy)>S*0.34){
          const edge=clamp((Math.abs(dy)-S*0.34)/18,0,1);
          x.fillStyle=`rgba(245,252,255,${0.85*edge})`;
          x.fillRect(0,y,S,1);
        }
      }
      break;
  }
  const shd=x.createRadialGradient(S*0.38,S*0.4,S*0.1,S*0.5,S*0.5,S*0.72);
  shd.addColorStop(0,'rgba(255,255,255,0.22)');
  shd.addColorStop(0.45,'rgba(0,0,0,0)');
  shd.addColorStop(1,'rgba(0,0,10,0.58)');
  x.fillStyle=shd; x.fillRect(0,0,S,S);
  x.globalCompositeOperation='destination-in';
  x.beginPath(); x.arc(S/2,S/2,S/2-1,0,TAU); x.fillStyle='#fff'; x.fill();
  x.globalCompositeOperation='source-over';
  return c;
}
function makeCloudLayer(type,seed){
  const S=256,c=document.createElement('canvas'); c.width=c.height=S;
  const x=c.getContext('2d');
  for(let y=0;y<S;y+=4) for(let px=0;px<S;px+=4){
    const t= type==='gas'
      ? fbm(px*0.012+seed, y*0.06+seed*3,3)
      : fbm(px*0.03+seed*7, y*0.03+seed*2,3);
    if(t>0.58){
      x.fillStyle=`rgba(255,255,255,${clamp((t-0.58)*1.5,0,0.8)})`;
      x.fillRect(px,y,5,5);
    }
  }
  x.globalCompositeOperation='destination-in';
  x.beginPath(); x.arc(S/2,S/2,S/2-1,0,TAU); x.fillStyle='#fff'; x.fill();
  return c;
}
let ASTEROID_SPRITES=[], CRYSTAL_SPRITE=null;
function makeAsteroid(size){
  const c=document.createElement('canvas'); c.width=c.height=size;
  const x=c.getContext('2d');
  const cx=size/2, cy=size/2;
  const n=9+randi(0,4), pts=[];
  for(let i=0;i<n;i++){
    const ang=i/n*TAU;
    const rr=size*0.42*(0.7+rand(0,0.55));
    pts.push([cx+Math.cos(ang)*rr, cy+Math.sin(ang)*rr]);
  }
  const gr=x.createRadialGradient(cx*0.7,cy*0.7,size*0.1,cx,cy,size*0.5);
  gr.addColorStop(0,'#8a7d6d'); gr.addColorStop(0.6,'#5a5044'); gr.addColorStop(1,'#2c2620');
  x.fillStyle=gr;
  x.beginPath(); x.moveTo(pts[0][0],pts[0][1]);
  for(let i=1;i<n;i++) x.lineTo(pts[i][0],pts[i][1]);
  x.closePath(); x.fill();
  x.strokeStyle='rgba(20,16,12,0.8)'; x.lineWidth=2; x.stroke();
  for(let i=0;i<5;i++){
    const px=cx+rand(-size*0.3,size*0.3), py=cy+rand(-size*0.3,size*0.3);
    const rr=rand(size*0.05,size*0.16);
    x.fillStyle='rgba(25,20,16,0.55)';
    x.beginPath(); x.arc(px,py,rr,0,TAU); x.fill();
    x.strokeStyle='rgba(255,240,220,0.14)';
    x.beginPath(); x.arc(px-1,py-1,rr*0.8,Math.PI*0.1,Math.PI*0.9); x.stroke();
  }
  for(let i=0;i<70;i++){
    x.fillStyle=`rgba(${randi(0,1)?'20':'220'},${randi(0,1)?'20':'210'},${randi(0,1)?'20':'200'},${rand(0.06,0.18)})`;
    x.fillRect(rand(0,size),rand(0,size),1.5,1.5);
  }
  return c;
}
function makeCrystalSprite(){
  const S=28, c=document.createElement('canvas'); c.width=c.height=S;
  const x=c.getContext('2d');
  const gr=x.createLinearGradient(0,0,0,S);
  gr.addColorStop(0,'#b6ffe8'); gr.addColorStop(0.5,'#2ee6b0'); gr.addColorStop(1,'#0b6d5a');
  x.fillStyle=gr;
  x.beginPath(); x.moveTo(S/2,3); x.lineTo(S-4,S/2); x.lineTo(S/2,S-3); x.lineTo(4,S/2); x.closePath(); x.fill();
  x.strokeStyle='rgba(255,255,255,0.8)'; x.lineWidth=1.5; x.stroke();
  x.fillStyle='rgba(255,255,255,0.85)';
  x.beginPath(); x.arc(S/2-2,S*0.32,2.2,0,TAU); x.fill();
  return c;
}
function makeStarSprite(star){
  const S=Math.ceil(star.r*7); const c=document.createElement('canvas'); c.width=c.height=S;
  const x=c.getContext('2d');
  const cx=S/2;
  const [r,g,b]=hsl(star.hue,0.9,0.65);
  const gr=x.createRadialGradient(cx,cx,0,cx,cx,S/2);
  gr.addColorStop(0,'rgba(255,255,255,1)');
  gr.addColorStop(0.35,`rgba(${r},${g},${b},0.9)`);
  gr.addColorStop(0.75,`rgba(${r},${g},${b},0.28)`);
  gr.addColorStop(1,`rgba(${r},${g},${b},0)`);
  x.fillStyle=gr; x.fillRect(0,0,S,S);
  x.beginPath(); x.arc(cx,cx,star.r*0.92,0,TAU);
  const gr2=x.createRadialGradient(cx,cx,0,cx,cx,star.r*0.92);
  gr2.addColorStop(0,'#ffffff'); gr2.addColorStop(0.55,`rgb(${r},${g},${b})`); gr2.addColorStop(1,`rgb(${Math.round(r*0.6)},${Math.round(g*0.5)},${Math.round(b*0.4)})`);
  x.fillStyle=gr2; x.fill();
  for(let i=0;i<9;i++){
    const ang=rand(TAU), rr=rand(star.r*0.2,star.r*0.7);
    x.fillStyle=`rgba(${Math.round(r*0.4)},${Math.round(g*0.35)},${Math.round(b*0.3)},0.4)`;
    x.beginPath(); x.arc(cx+Math.cos(ang)*rr*0.6, cx+Math.sin(ang)*rr*0.6, rand(star.r*0.06,star.r*0.2), 0, TAU); x.fill();
  }
  for(let i=0;i<5;i++){
    const ang=i/5*TAU+rand(0.2);
    x.save(); x.translate(cx,cx); x.rotate(ang);
    x.fillStyle=`rgba(${r},${g},${b},0.22)`;
    x.beginPath(); x.moveTo(0,-star.r*0.95); x.lineTo(star.r*0.1,-star.r*1.7); x.lineTo(star.r*0.22,-star.r*0.8); x.closePath(); x.fill();
    x.restore();
  }
  return {c,half:S/2};
}
let CLOUDS=[];
function makeCloud(){
  const c=document.createElement('canvas'); c.width=180; c.height=70;
  const x=c.getContext('2d');
  for(let i=0;i<6;i++){
    const gx=rand(20,160), gy=rand(25,50), rr=rand(12,26);
    const gr=x.createRadialGradient(gx,gy,0,gx,gy,rr);
    gr.addColorStop(0,'rgba(255,255,255,0.55)');
    gr.addColorStop(1,'rgba(255,255,255,0)');
    x.fillStyle=gr; x.fillRect(gx-rr,gy-rr,rr*2,rr*2);
  }
  return c;
}
const GALAXY_NAMES=['Andromeda','Triangulum','Sombrero','Whirlpool','Pinwheel','Cartwheel','Tadpole','Cigar','Bode','Black Eye','Sunflower','Sculptor','Phoenix','Messier-64','Antennae','Orion Drift','Vela Cloud','Cygni Spiral'];
const N1=['Kep','Veg','Al','Or','Cas','Sir','Neb','Vex','Zar','Oph','And','Tau','Lyr','Pav','Hyd','Cyg','Kra','Mor','Vol','Rig'];
const N2=['tos','alis','ion','ara','eda','rex','une','ath','eon','aris','ar','on','um','os','ex','eth'];
const ROMAN=['I','II','III','IV','V','VI','VII','VIII'];
const STAR_TYPES=[
  {name:'red dwarf',hue:8},{name:'orange star',hue:25},{name:'yellow star',hue:48},
  {name:'white star',hue:55},{name:'blue-white star',hue:195},{name:'blue giant',hue:220}
];
const TRAIT_NAMES={
  'storm':'⚡ GAS STORM','magnetic':'🧲 MAGNETIC','volcanic':'🌋 VOLCANIC',
  'crystal-rich':'💎 CRYSTAL-RICH','ancient ruins':'🏛 ANCIENT RUINS',
  'tidal':'🌊 TIDAL WORLD','pirate den':'👾 PIRATE DEN'
};
const MAP_R=1900;
function planetTypeFor(orb){
  const t=Math.random();
  if(orb<480) return t<0.5?'lava':(t<0.8?'rocky':'desert');
  if(orb<800) return t<0.3?'terra':(t<0.55?'desert':(t<0.8?'rocky':'gas'));
  if(orb<1150) return t<0.4?'gas':(t<0.6?'terra':(t<0.8?'rocky':'ice'));
  return t<0.5?'gas':'ice';
}
function planetPalette(type){
  switch(type){
    case 'gas': return {hue:pick([10,30,45,170,220,270]), sat:rand(0.55,0.8)};
    case 'rocky': return {hue:rand(15,40), sat:rand(0.2,0.4)};
    case 'ice': return {hue:rand(185,225), sat:rand(0.35,0.6)};
    case 'lava': return {hue:rand(5,35), sat:rand(0.7,0.9)};
    case 'desert': return {hue:rand(25,50), sat:rand(0.5,0.75)};
    default: return {hue:rand(150,210), sat:rand(0.45,0.7)};
  }
}
function traitFor(type){
  switch(type){
    case 'gas': return Math.random()<0.6?'storm':'magnetic';
    case 'lava': return 'volcanic';
    case 'rocky': { const r=Math.random(); return r<0.35?'crystal-rich':(r<0.65?'magnetic':'pirate den'); }
    case 'ice': return Math.random()<0.5?'tidal':'crystal-rich';
    case 'desert': return Math.random()<0.5?'ancient ruins':'crystal-rich';
    default: return Math.random()<0.5?'tidal':'ancient ruins';
  }
}
function genSystem(){
  const starType=pick(STAR_TYPES);
  const star={hue:starType.hue, name:starType.name, r:rand(48,95)};
  star.rgb=hsl(star.hue,0.9,0.6);
  star.sprite=makeStarSprite(star);
  star.glow=glowSprite(star.rgb[0],star.rgb[1],star.rgb[2],128);
  const n=randi(3,6), planets=[];
  let orb=340+rand(0,140);
  for(let i=0;i<n;i++){
    const type=planetTypeFor(orb);
    const pal=planetPalette(type);
    const gas=type==='gas';
    const radius=gas?rand(50,88):rand(22,42);
    const p={
      name:`${ROMAN[i]}`, type, hue:pal.hue, sat:pal.sat,
      orbitR:orb, angle:rand(TAU), angVel:rand(0.018,0.055)*(Math.random()<0.5?1:-1),
      radius, discovered:false, landed:false, seed:rand(0,100), tex:null, clouds:null,
      trait:traitFor(type), warned:false,
      ring: gas && Math.random()<0.55 ? {inner:radius*1.3, outer:radius*2.15, tilt:rand(-0.45,0.45)} : null,
      moon: Math.random()<0.6 ? {angle:rand(TAU), vel:rand(0.4,1), dist:radius*2.9, rad:rand(5,10)} : null
    };
    if(p.trait==='tidal' && !p.moon) p.moon={angle:rand(TAU), vel:rand(0.4,1), dist:radius*2.9, rad:rand(5,10)};
    const [pr,pg,pb]=hsl(p.hue,p.sat,0.6);
    p.glow=glowSprite(pr,pg,pb,128);
    planets.push(p);
    orb+=rand(180,300);
  }
  for(const p of planets){
    p.tex=makePlanetTexture(p);
    if(p.type==='gas'||p.type==='terra'||p.type==='ice') p.clouds=makeCloudLayer(p.type,p.seed);
  }
  const beltR = planets.length>2 ? (planets[1].orbitR+planets[2].orbitR)/2 : 820;
  const asteroids=[];
  for(let i=0;i<50;i++){
    const rad=rand(16,34);
    asteroids.push({
      r:beltR+rand(-150,150), angle:rand(TAU), angVel:rand(-0.05,0.05),
      spin:rand(TAU), spinVel:rand(-1.4,1.4), rad,
      hp:rad>26?2:1,
      spr:pick(ASTEROID_SPRITES)
    });
  }
  const crystals=[];
  for(let i=0;i<26;i++){
    const nearPlanet=Math.random()<0.4;
    const p2=planets[randi(0,planets.length-1)];
    const rr = nearPlanet ? p2.orbitR+rand(-80,80) : beltR+rand(-130,130);
    crystals.push({r:rr, a:rand(TAU), phase:rand(TAU)});
  }
  for(const p of planets){
    if(p.trait==='crystal-rich'){
      for(let i=0;i<6;i++) crystals.push({r:p.orbitR+rand(-90,90), a:p.angle+rand(-0.6,0.6), phase:rand(TAU)});
    }
  }
  const drones=[];
  for(let i=0;i<randi(3,6);i++){
    const a=rand(TAU), r=beltR+rand(-160,160);
    drones.push({x:Math.cos(a)*r,y:Math.sin(a)*r, vx:rand(-40,40), vy:rand(-40,40),
      a:rand(TAU), hp:2, fireT:rand(1,3), hitT:0});
  }
  for(const p of planets){
    if(p.trait==='pirate den'){
      for(let k=0;k<2;k++){
        const a2=p.angle+rand(-0.5,0.5), r2=p.orbitR+rand(90,180);
        drones.push({x:Math.cos(a2)*r2, y:Math.sin(a2)*r2, vx:rand(-30,30), vy:rand(-30,30),
          a:rand(TAU), hp:2, fireT:rand(0.5,2), hitT:0});
      }
    }
  }
  const wormhole={a:rand(TAU), r:beltR*1.35+rand(-120,240), phase:rand(TAU)};
  const stPlanet=planets[Math.min(1,planets.length-1)];
  const station={angle:rand(TAU), orbitR:stPlanet.orbitR+rand(150,230), radius:64, discovered:false};
  sys={name:pick(N1)+pick(N2)+(Math.random()<0.5?('-'+(state.sysIndex+1)):''),
       star, planets, asteroids, crystals, drones, wormhole, station, beltR};
}
function placeShipAtEdge(){
  const a=rand(TAU), r=rand(680,980);
  ship.x=Math.cos(a)*r; ship.y=Math.sin(a)*r;
  ship.vx=0; ship.vy=0; ship.a=a+Math.PI;
}
function placeShipNearStation(){
  const s=sys.station;
  const ax=Math.cos(s.angle)*s.orbitR, ay=Math.sin(s.angle)*s.orbitR;
  ship.x=ax+rand(-240,240); ship.y=ay+rand(-240,240);
  ship.vx=0; ship.vy=0; ship.a=rand(TAU);
}
function newGalaxy(){
  state.galaxyIndex++;
  state.galaxy={name:pick(GALAXY_NAMES), hue:rand(0,360)};
  regenSky(state.galaxy.hue);
  msg(`Entering galaxy: ${state.galaxy.name}`,'#c792ff');
  save();
}
const HORIZON_FRAC=0.36, SURF_K=195;
function surfH(){return H*[0.36,0.5,0.24][state.camMode||0];}
function surfacePalette(type){
  switch(type){
    case 'lava': return {sky1:'#1c0508',sky2:'#5c1a0a',sky3:'#7a2a10',haze:[92,26,10],far:'#2a0d08'};
    case 'ice': return {sky1:'#071422',sky2:'#3d6c8a',sky3:'#7fa8bd',haze:[61,108,138],far:'#14283a'};
    case 'desert': return {sky1:'#1a0f05',sky2:'#7a4d1e',sky3:'#c98a3c',haze:[122,77,30],far:'#33200e'};
    case 'terra': return {sky1:'#061a35',sky2:'#3d7aad',sky3:'#8fc0dd',haze:[61,122,173],far:'#12324c'};
    default: return {sky1:'#0a0a12',sky2:'#3a3a4a',sky3:'#6a6a7a',haze:[58,58,74],far:'#1c1a20'};
  }
}
function groundRGB(type,n){
  let r,g,b;
  switch(type){
    case 'lava': r=52;g=20;b=16; if(n>0.62){r=255;g=90+80*n;b=20;} break;
    case 'ice': r=185;g=212;b=228; if(n>0.6){r=238;g=248;b=255;} break;
    case 'desert': r=172;g=132;b=72; if(n>0.6){r=214;g=174;b=104;} if(n<0.4){r=130;g=96;b=52;} break;
    case 'terra': r=58+60*n; g=110+40*n; b=48+10*n; if(n<0.45){r=44;g=92;b=50;} break;
    default: r=118;g=108;b=98; if(n>0.62){r=150;g=140;b=126;} if(n<0.4){r=88;g=80;b=72;} break;
  }
  return [r|0,g|0,b|0];
}
function surfaceEventName(p){
  if(p.type==='lava'||p.trait==='volcanic') return '🌋 EVENT: LAVA GEYSERS';
  if(p.trait==='ancient ruins') return '🏛 EVENT: RELICS +15¤';
  if(p.trait==='pirate den') return '🚨 EVENT: CRASHED SHIP LOOT +25¤';
  if(p.trait==='crystal-rich'||p.type==='rocky') return '💎 EVENT: MINERAL DEPOSITS';
  if(p.type==='desert') return '🌪 EVENT: SAND WINDS';
  if(p.type==='ice') return '❄ EVENT: BLIZZARD + AURORA';
  if(p.type==='terra') return '🌳 EVENT: FORESTS + RAIN';
  return '';
}
function genSurface(p){
  surf={
    planet:p, seed:rand(0,100), t:0,
    camX:0, z:0, speed:0, bank:0,
    rocks:[], crystals:[], padZ:1500, padDone:false, stars:[],
    specials:{geysers:[],relics:[],deposits:[],loot:null,wind:false,blizzard:false,rain:false,
      trees:[],flowers:[],cacti:[],spires:[],cracks:[],monoliths:[]}
  };
  for(let i=0;i<34;i++) surf.stars.push({x:rand(0,1),y:rand(0,0.4),a:rand(0.2,0.9)});
  for(let i=0;i<90;i++){
    const z=120+i*36+rand(0,18);
    const x=(Math.random()<0.55?-1:1)*rand(90,330);
    surf.rocks.push({x,z,s:rand(0.6,1.7),h:rand(30,90),hit:false});
  }
  for(let i=0;i<34;i++){
    surf.crystals.push({x:(Math.random()<0.6?-1:1)*rand(30,200), z:160+i*92+rand(0,30), alt:rand(20,70), got:false});
  }
  if(p.type==='lava'||p.trait==='volcanic'){
    for(let i=0;i<6;i++) surf.specials.geysers.push({x:(Math.random()<0.5?-1:1)*rand(70,300), z:240+i*260+rand(0,100), phase:rand(TAU)});
  }
  if(p.trait==='ancient ruins'){
    for(let i=0;i<4;i++) surf.specials.relics.push({x:(Math.random()<0.5?-1:1)*rand(50,240), z:260+i*320+rand(0,80), got:false});
  }
  if(p.type==='rocky'||p.trait==='crystal-rich'){
    for(let i=0;i<7;i++) surf.specials.deposits.push({x:(Math.random()<0.5?-1:1)*rand(50,260), z:200+i*260+rand(0,80), got:false});
  }
  if(p.trait==='pirate den') surf.specials.loot={x:rand(-190,190), z:760+rand(0,120), got:false};
  if(p.type==='desert') surf.specials.wind=true;
  if(p.type==='ice') surf.specials.blizzard=true;
  if(p.type==='terra') surf.specials.rain=true;
  if(p.type==='terra'){
    for(let i=0;i<26;i++) surf.specials.trees.push({x:(Math.random()<0.5?-1:1)*rand(40,340), z:200+i*80+rand(0,40), s:rand(.7,1.6)});
    for(let i=0;i<30;i++) surf.specials.flowers.push({x:(Math.random()<0.5?-1:1)*rand(20,320), z:180+i*70+rand(0,30), c:pick(['#ff7ab8','#ffe066','#8affd2','#c792ff'])});
  }
  if(p.type==='desert'){
    for(let i=0;i<18;i++) surf.specials.cacti.push({x:(Math.random()<0.5?-1:1)*rand(40,330), z:160+i*110, s:rand(.8,1.6)});
  }
  if(p.type==='ice'){
    for(let i=0;i<14;i++) surf.specials.spires.push({x:(Math.random()<0.5?-1:1)*rand(50,320), z:200+i*120, s:rand(.8,1.8)});
  }
  if(p.type==='lava'){
    for(let i=0;i<10;i++) surf.specials.cracks.push({x:(Math.random()<0.5?-1:1)*rand(30,300), z:180+i*160, s:rand(.6,1.2)});
  }
  if(p.type==='rocky'){
    for(let i=0;i<10;i++) surf.specials.monoliths.push({x:(Math.random()<0.5?-1:1)*rand(60,330), z:220+i*150, s:rand(.8,1.8)});
  }
}
function tryLaunch(){
  if(!surf) return;
  const p=surf.planet;
  const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
  const out=Math.atan2(py,px);
  ship.x=px+Math.cos(out)*(p.radius+160);
  ship.y=py+Math.sin(out)*(p.radius+160);
  ship.vx=Math.cos(out)*180; ship.vy=Math.sin(out)*180;
  ship.a=out;
  state.mode='space'; surf=null;
  state.invT=2;
  state.trans={phase:'in',t:0,color:{r:255,g:255,b:255}};
  msg('Launched back to orbit','#9fe8ff');
  playSound('warp');
  updateModeButtons();
}
function updateSurface(dt){
  surf.t+=dt;
  if(state.deadT>0){ state.deadT-=dt; updateParticles(dt); updateFloats(dt); updateMsgs(dt); if(state.deadT<=0) respawn(); return; }
  if(state.trans){
    state.trans.t+=dt;
    if(state.trans.phase==='in' && state.trans.t>=0.7){ state.trans=null; }
    updateFloats(dt); updateMsgs(dt);
    return;
  }
  const boosting=input.boost && state.energy>1;
  const joyX=joy.active?clamp(joy.dx/84,-1,1):0;
  const keyX=(input.right?1:0)-(input.left?1:0);
  const accel=(joy.active&&joy.dy<-0.25)||input.up;
  const latSpd=110+surf.speed*0.35;
  surf.camX+=(joyX||keyX)*latSpd*dt;
  if(surf.specials.wind) surf.camX+=Math.sin(time*0.8+surf.seed)*46*dt;
  surf.camX=clamp(surf.camX,-360,360);
  const targetSpeed = input.brake?40:(accel?(boosting?420:320):130);
  surf.speed=approach(surf.speed,targetSpeed,(accel?420:260)*dt);
  if(accel&&state.energy>0) state.energy=Math.max(0,state.energy-dt*(boosting?5:2.2));
  surf.z+=surf.speed*dt;
  state.energy=Math.min(100,state.energy+dt*0.3);
  const win=clamp(surf.speed*dt+8,8,34);
  for(const r of surf.rocks){
    const relZ=r.z-surf.z;
    if(relZ<-60) r.hit=false;
    if(!r.hit && relZ>0 && relZ<win && Math.abs(r.x-surf.camX)<28){
      r.hit=true;
      if(surf.speed>200){
        damage(8,'Rock collision');
        surf.speed*=0.35;
        state.shake=Math.min(14,state.shake+8);
      } else {
        damage(3,'Scrape');
        surf.speed*=0.6;
      }
    }
  }
  for(const cr of surf.crystals){
    if(cr.got) continue;
    const relZ=cr.z-surf.z;
    if(relZ>0 && relZ<70 && Math.abs(cr.x-surf.camX)<32){
      cr.got=true;
      const extra=surf.planet.trait==='volcanic'?1:0;
      state.credits+=3+extra;
      state.energy=Math.min(100,state.energy+6);
      const k=SURF_K/Math.max(1,relZ);
      const sx=W/2+(cr.x-surf.camX)*k*1.2;
      const sy=(surfH())+(H-surfH())*k-cr.alt*k;
      floatText(sx,sy,`+${3+extra}¤`,'#8affd2');
      playSound('collect');
    }
  }
  for(const g of surf.specials.geysers){
    const erup=(Math.sin(time*1.8+g.phase)+1)/2;
    const relZ=g.z-surf.z;
    if(erup>0.55 && relZ>0 && relZ<50 && Math.abs(g.x-surf.camX)<28){
      damage(6,'Geyser blast');
      surf.speed*=0.5;
    }
  }
  const horizon=surfH();
  const collectObj=(o,val,energy,label)=>{
    if(o.got) return;
    const relZ=o.z-surf.z;
    if(relZ>0 && relZ<70 && Math.abs(o.x-surf.camX)<32){
      o.got=true;
      state.credits+=val;
      state.energy=Math.min(100,state.energy+energy);
      const k=SURF_K/Math.max(1,relZ);
      const sx=W/2+(o.x-surf.camX)*k*1.2;
      const sy=horizon+(H-horizon)*k;
      floatText(sx,sy,label,'#8affd2');
      playSound('collect');
      save();
    }
  };
  for(const r of surf.specials.relics) collectObj(r,15,0,'+15¤ RELIC');
  for(const d of surf.specials.deposits) collectObj(d,8,4,'+8¤ DEPOSIT');
  if(surf.specials.loot) collectObj(surf.specials.loot,25,0,'+25¤ LOOT');
  const padRel=surf.padZ-surf.z;
  if(padRel<130 && padRel>-40 && Math.abs(surf.camX)<95 && surf.speed<190){
    if(!surf.padDone){
      surf.padDone=true;
      state.energy=100; state.hull=100; state.credits+=5;
      msg('Pad serviced — fully replenished +5¤','#7fdbff');
      playSound('dock'); save();
    }
  } else if(padRel<-200){ surf.padDone=false; }
  if(state.shield<state.shieldMax && time-state.lastHit>3) state.shield=Math.min(state.shieldMax,state.shield+state.shieldMax*0.05*dt);
  state.invT=Math.max(0,state.invT-dt);
  state.shake=Math.max(0,state.shake-dt*22);
  if(AC){
    const targetG=accel?0.09:0.012+Math.min(0.05,surf.speed/9000);
    engineGain.gain.value=lerp(engineGain.gain.value,muted?0:targetG,0.08);
    engineOsc.frequency.value=45+surf.speed*0.12;
    engineOsc2.frequency.value=68+surf.speed*0.15;
  }
  updateParticles(dt); updateFloats(dt); updateMsgs(dt);
}
function damage(d,cause){
  if(state.invT>0 || state.deadT>0 || state.trans) return;
  if(state.shield>0){
    const ab=Math.min(state.shield,d);
    state.shield-=ab; d-=ab;
    state.lastHit=time;
    for(let i=0;i<6;i++) spawnPart(ship.x,ship.y,rand(-140,140),rand(-140,140),0.3,3,'#6ab8ff',true);
    if(d<=0){ playSound('hit'); return; }
  }
  state.hull-=d; state.invT=1.4; state.shake=Math.min(18,state.shake+d*0.8);
  playSound('hit'); msg(cause,'#ff6b6b');
  if(state.hull<=0) shipDestroyed();
}
function shipDestroyed(){
  state.hull=0; state.deadT=3.2; state.warping=false; state.docking=false; state.auto=null;
  for(let i=0;i<60;i++) spawnPart(ship.x,ship.y,rand(-260,260),rand(-260,260),rand(0.3,1),rand(3,8),
      pick(['#ffd27f','#ff9b4a','#ff5a3c','#fff2c0','#9be7ff']),true);
  for(let i=0;i<20;i++) spawnPart(ship.x,ship.y,rand(-140,140),rand(-140,140),rand(0.7,1.4),rand(6,14),'#666',false);
  playSound('boom');
  state.shake=18;
  document.getElementById('death').classList.remove('hidden');
}
function respawn(){
  state.hull=70; state.energy=80; state.shield=state.shieldMax; state.deadT=0; state.invT=4;
  state.auto=null; state.landing=null; state.docking=false;
  if(state.mode==='space') placeShipNearStation(); else { surf=null; state.mode='space'; placeShipNearStation(); }
  document.getElementById('death').classList.add('hidden');
  updateModeButtons();
  msg('Ship rebooted at station','#7fdbff');
}
document.getElementById('respawnBtn').addEventListener('pointerdown',e=>{ e.preventDefault(); if(state.deadT>0) respawn(); });
function doScan(){
  if(state.mode!=='space' || state.deadT>0 || state.trans) return;
  if(state.scanT>0) return;
  state.scanT=4.5; state.scanR=0;
  playSound('scan');
  let found=0;
  for(const p of sys.planets){
    const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
    if(hypot(ship.x-px,ship.y-py)<1200 && !p.discovered){
      p.discovered=true; state.totalDiscovered++; state.credits+=25; found++;
      msg(`Discovered ${sys.name} ${p.name} — ${TRAIT_NAMES[p.trait]}  +25¤`,'#7fdbff');
    }
  }
  if(!sys.station.discovered){
    const sx=Math.cos(sys.station.angle)*sys.station.orbitR, sy=Math.sin(sys.station.angle)*sys.station.orbitR;
    if(hypot(ship.x-sx,ship.y-sy)<1200) sys.station.discovered=true;
  }
  if(found===0) msg('Scan complete — no new worlds in range','#8fa8d0');
}
function tryWarp(){
  if(state.mode!=='space' || state.warping || state.docking || state.deadT>0 || state.trans) return;
  if(state.energy<25){ msg('Insufficient energy for warp','#ff7f7f'); playSound('alert'); return; }
  cancelAuto();
  state.warping=true; state.warpT=0;
  playSound('charge');
  msg('Warp drive charging…','#9ff');
}
function startWarpTransition(action){
  const color = action==='worm' ? {r:190,g:120,b:255} : {r:160,g:215,b:255};
  state.trans={phase:'out',t:0,color,action};
  playSound('warp');
  for(let i=0;i<70;i++){
    const a=rand(TAU), sp=rand(600,1400);
    spawnPart(ship.x+Math.cos(a)*30, ship.y+Math.sin(a)*30, Math.cos(a)*sp, Math.sin(a)*sp, rand(0.2,0.5), rand(1,3),'#9be7ff',true);
  }
}
function doWarpNow(){
  state.energy=clamp(state.energy-25,0,100);
  state.sysIndex++;
  if(state.sysIndex>state.bestSys){ state.bestSys=state.sysIndex; }
  if(state.sysIndex%8===0) newGalaxy();
  genSystem();
  placeShipAtEdge();
  state.warping=false;
  msg(`Arrived: ${sys.name}  (${state.galaxy.name})`,'#9fe8ff');
  save();
}
function doWormholeNow(){
  state.credits+=40;
  newGalaxy();
  state.sysIndex=state.galaxyIndex*8;
  genSystem();
  placeShipAtEdge();
  if(!state.firstWorm){ state.firstWorm=true; msg('Achievement: First wormhole crossing! +40¤','#c792ff'); }
  else msg(`Wormhole crossed — galaxy: ${state.galaxy.name}`,'#c792ff');
  save();
}
function spawnPart(x,y,vx,vy,life,size,color,add){
  if(parts.length>320) parts.shift();
  parts.push({x,y,vx,vy,life,t:0,max:life,size,color,add});
}
function destroyAsteroid(a){
  const idx=sys.asteroids.indexOf(a);
  if(idx>=0) sys.asteroids.splice(idx,1);
  const [r,g,b]=hsl(30,0.5,0.7);
  for(let i=0;i<12;i++) spawnPart(a.x,a.y,rand(-160,160),rand(-160,160),rand(0.3,0.7),rand(2,5),`rgb(${r},${g},${b})`,true);
  for(let i=0;i<6;i++) spawnPart(a.x,a.y,rand(-80,80),rand(-80,80),rand(0.6,1.2),rand(4,9),'#888',false);
  if(a.rad>20){
    for(let k=0;k<2;k++){
      sys.asteroids.push({
        r:a.r+rand(-12,12), angle:a.angle+rand(-0.15,0.15), angVel:rand(-0.07,0.07),
        spin:rand(TAU), spinVel:rand(-2,2), rad:a.rad*0.55, hp:1, spr:pick(ASTEROID_SPRITES)
      });
    }
  } else {
    state.credits+=1;
    floatText(a.x,a.y,'+1¤','#ffd27f');
  }
  const n=2+randi(0,3);
  for(let i=0;i<n;i++) sys.crystals.push({r:a.r+rand(-40,40), a:a.angle+rand(-0.35,0.35), phase:rand(TAU)});
  playSound('boom');
}
function destroyDrone(d){
  const idx=sys.drones.indexOf(d);
  if(idx>=0) sys.drones.splice(idx,1);
  for(let i=0;i<16;i++) spawnPart(d.x,d.y,rand(-180,180),rand(-180,180),rand(0.3,0.7),rand(2,5),pick(['#ff6a4a','#ffd27f','#ff3c3c']),true);
  state.credits+=5;
  floatText(d.x,d.y,'+5¤','#ffb87f');
  if(Math.random()<0.35) sys.crystals.push({r:hypot(d.x,d.y), a:Math.atan2(d.y,d.x), phase:rand(TAU)});
  playSound('boom');
}

/* ============================== LANDING ============================== */
function startLanding(p){
  if(state.landing||state.docking||state.deadT||state.trans||state.shop) return;
  if(p.type==='gas'){ msg('Gas giant — no surface to land on','#ffd27f'); return; }
  if(hypot(ship.vx,ship.vy)>240){ msg('Slow down to land','#ffd27f'); return; }
  if(!p.discovered){ p.discovered=true; state.totalDiscovered++; state.credits+=25; }
  state.auto=null;
  state.mode='landing';
  state.landing={p,t:0};
  playSound('charge');
  msg(`Landing on ${sys.name} ${p.name} — ${TRAIT_NAMES[p.trait]}…`,'#9ff');
}
function tryLand(){
  if(state.mode==='surface'){ tryLaunch(); return; }
  if(state.mode!=='space'||state.landing||state.docking||state.deadT||state.trans||state.shop) return;
  if(state.auto){ state.auto=null; msg('Autopilot off','#ffd27f'); }
  let best=null,bestIdx=-1,bd=1e9;
  for(let i=0;i<sys.planets.length;i++){
    const p=sys.planets[i];
    if(p.type==='gas') continue;
    const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
    const d=hypot(ship.x-px,ship.y-py)-p.radius;
    if(d<bd){ bd=d; best=p; bestIdx=i; }
  }
  if(!best){ msg('No landable planets in this system','#ffd27f'); return; }
  if(bd<=440){ startLanding(best); return; }
  state.auto={type:'planet',idx:bestIdx,autoLand:true,t:0};
  msg(`🤖 Autopilot → ${best.name} (auto-land)`,'#9ff');
  playSound('scan');
}
function updateLanding(dt){
  const L=state.landing;
  if(!L) return;
  L.t+=dt;
  const p=L.p;
  const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
  ship.x=lerp(ship.x,px,Math.min(1,dt*3));
  ship.y=lerp(ship.y,py,Math.min(1,dt*3));
  ship.vx*=Math.pow(0.1,dt); ship.vy*=Math.pow(0.1,dt);
  const tA=Math.atan2(py-ship.y,px-ship.x);
  let dd=((tA-ship.a+Math.PI*3)%TAU)-Math.PI;
  ship.a+=clamp(dd,-4*dt,4*dt);
  ship.thrusting=true;
  if(Math.random()<0.9) spawnPart(ship.x-Math.cos(ship.a)*12,ship.y-Math.sin(ship.a)*12,
    -Math.cos(ship.a)*rand(80,180),-Math.sin(ship.a)*rand(80,180),rand(0.2,0.4),rand(2,5),'#9be7ff',true);
  for(const pl of sys.planets){ pl.angle+=pl.angVel*dt; if(pl.moon) pl.moon.angle+=pl.moon.vel*dt; }
  updateParticles(dt); updateFloats(dt); updateMsgs(dt);
  if(L.t>=1.8){
    state.mode='surface';
    state.landing=null;
    genSurface(p);
    const [r,g,b]=hsl(p.hue,p.sat,0.7);
    state.trans={phase:'in',t:0,color:{r,g,b}};
    if(!p.landed){
      p.landed=true;
      const bonus=30+(p.trait==='ancient ruins'?60:0);
      state.credits+=bonus;
      msg(`First landing on ${p.name} — ${TRAIT_NAMES[p.trait]} +${bonus}¤`,'#8affd2');
    }
    playSound('land');
    msg(`3D surface: ${sys.name} ${p.name} — ${surfaceEventName(p)||'explore & collect'}`,'#9fe8ff');
    updateModeButtons();
  }
}

/* ============================== AUTOPILOT ============================== */
function nearestPlanetIdx(){
  let bi=-1,bd=1e9;
  for(let i=0;i<sys.planets.length;i++){
    const p=sys.planets[i];
    const d=hypot(ship.x-Math.cos(p.angle)*p.orbitR, ship.y-Math.sin(p.angle)*p.orbitR);
    if(d<bd){ bd=d; bi=i; }
  }
  return bi;
}
function toggleAuto(){
  if(state.mode!=='space'||state.docking||state.shop||state.deadT>0||state.trans){
    msg('Autopilot unavailable now','#ffd27f');
    return;
  }
  if(state.auto){ state.auto=null; msg('Autopilot disengaged','#ffd27f'); return; }
  if(state.lastAutoTarget==='planet'){
    if(!sys.station.discovered) sys.station.discovered=true;
    state.auto={type:'station',t:0,autoLand:false};
    state.lastAutoTarget='station';
    msg('🤖 Autopilot → STATION','#9ff');
  } else {
    const bi=nearestPlanetIdx();
    if(bi<0){ msg('No planets','#ffd27f'); return; }
    state.auto={type:'planet',idx:bi,autoLand:false,t:0};
    state.lastAutoTarget='planet';
    msg('🤖 Autopilot → PLANET '+sys.planets[bi].name,'#9ff');
  }
  playSound('scan');
}
function cancelAuto(){
  if(state.auto){ state.auto=null; msg('Autopilot disengaged','#ffd27f'); }
}

/* ============================== UPDATE (SPACE) ============================== */
function updateSpace(dt){
  state.fps=lerp(state.fps,1/Math.max(dt,0.0001),0.05);
  state.saveT-=dt;
  if(state.saveT<=0){ state.saveT=5; save(); }

  if(state.trans){
    state.trans.t+=dt;
    if(state.trans.phase==='out' && state.trans.t>=0.45){
      if(state.trans.action==='worm') doWormholeNow(); else doWarpNow();
      state.trans.phase='in'; state.trans.t=0;
    }
    else if(state.trans.phase==='in' && state.trans.t>=0.7){ state.trans=null; }
    updateParticles(dt); updateFloats(dt); updateMsgs(dt);
    return;
  }
  if(state.deadT>0){
    state.deadT-=dt;
    updateParticles(dt); updateFloats(dt); updateMsgs(dt);
    if(state.deadT<=0) respawn();
    return;
  }

  const stX=Math.cos(sys.station.angle)*sys.station.orbitR, stY=Math.sin(sys.station.angle)*sys.station.orbitR;
  const sd=hypot(ship.x-stX,ship.y-stY);
  const speed=hypot(ship.vx,ship.vy);
  if(!state.docking && sd<140 && speed<175 && !state.shop){
    state.docking=true; state.dockT=0; state.auto=null;
    msg('Docking… hold position','#9ff');
    playSound('dock');
  }
  if(state.docking){
    state.dockT+=dt;
    ship.x=lerp(ship.x,stX,Math.min(1,dt*3));
    ship.y=lerp(ship.y,stY,Math.min(1,dt*3));
    ship.vx*=Math.pow(0.05,dt); ship.vy*=Math.pow(0.05,dt);
    if(state.dockT>=2.4){
      state.docking=false;
      state.energy=100; state.hull=100; state.shield=state.shieldMax; state.credits+=5;
      state.invT=2.5;
      msg('Docked — station services open','#7fdbff');
      playSound('dock'); save();
      openShop();
    }
    updateParticles(dt); updateFloats(dt); updateMsgs(dt);
    return;
  }

  if(state.warping){
    state.warpT+=dt;
    ship.vx*=Math.pow(0.25,dt); ship.vy*=Math.pow(0.25,dt);
    if(state.warpT>=1.1) startWarpTransition('warp');
  }
  if(sys.wormhole && !state.warping){
    const wx=Math.cos(sys.wormhole.a)*sys.wormhole.r, wy=Math.sin(sys.wormhole.a)*sys.wormhole.r;
    if(hypot(ship.x-wx,ship.y-wy)<80){ startWarpTransition('worm'); }
  }

  const boosting=input.boost && state.energy>1;
  const rotSpd=3.6; // calmer steering

  if(state.auto){
    const T=state.auto;
    T.t+=dt;
    if(T.t>60){ state.auto=null; msg('Autopilot target lost — disengaged','#ffd27f'); }
    let tx,ty,stopDist;
    if(T.type==='station'){
      tx=stX; ty=stY; stopDist=100;
    } else {
      const p=sys.planets[T.idx];
      const lead=clamp(hypot(ship.x-Math.cos(p.angle)*p.orbitR, ship.y-Math.sin(p.angle)*p.orbitR)/240,0,2);
      const pa=p.angle+p.angVel*lead;
      tx=Math.cos(pa)*p.orbitR; ty=Math.sin(pa)*p.orbitR;
      stopDist=p.radius+90;
    }
    const dx=tx-ship.x, dy=ty-ship.y, dd=hypot(dx,dy);
    const tA=Math.atan2(dy,dx);
    let angD=((tA-ship.a+Math.PI*3)%TAU)-Math.PI;
    ship.a+=clamp(angD,-4.5*dt,4.5*dt);
    ship.turn=clamp(angD,-1,1);
    const along=ship.vx*Math.cos(tA)+ship.vy*Math.sin(tA);
    ship.thrusting=false;
    if(dd>stopDist+50){
      const des=clamp((dd-stopDist)*0.9,50,340);
      if(along<des && state.energy>0){
        ship.thrusting=true;
        const acc=accelBase()*0.9;
        ship.vx+=Math.cos(ship.a)*acc*dt;
        ship.vy+=Math.sin(ship.a)*acc*dt;
        state.energy=Math.max(0,state.energy-dt*2.6);
        if(Math.random()<0.7) spawnPart(ship.x-Math.cos(ship.a)*16,ship.y-Math.sin(ship.a)*16,
          -Math.cos(ship.a)*rand(100,200),-Math.sin(ship.a)*rand(100,200),rand(0.2,0.4),rand(3,6),'#9be7ff',true);
      } else if(along>des+60){
        ship.vx*=Math.pow(0.06,dt); ship.vy*=Math.pow(0.06,dt);
      }
    } else {
      ship.vx*=Math.pow(0.05,dt); ship.vy*=Math.pow(0.05,dt);
      if(hypot(ship.vx,ship.vy)<165){
        state.auto=null;
        if(T.type==='station'){
          msg('Arrived at station — docking','#8affd2');
        } else {
          const p=sys.planets[T.idx];
          if(p.type==='gas') msg(`Arrived at ${p.name} — gas giant, holding orbit`,'#8affd2');
          else if(T.autoLand) startLanding(p);
          else msg(`Arrived at ${p.name} — press 🛬 to land`,'#8affd2');
        }
      }
    }
  } else {
    let target=null;
    if(joy.active && joy.mag>0.18){
      target=Math.atan2(joy.dy,joy.dx);
    } else if(input.left){ ship.a-=rotSpd*dt; ship.turn=-1; }
    else if(input.right){ ship.a+=rotSpd*dt; ship.turn=1; }
    else ship.turn=lerp(ship.turn,0,Math.min(1,dt*6));
    if(target!==null){
      let d=((target-ship.a+Math.PI*3)%TAU)-Math.PI;
      ship.a+=clamp(d,-rotSpd*dt,rotSpd*dt);
      ship.turn=clamp(d,-1,1);
    }
    const spd2=hypot(ship.vx,ship.vy);
    if(target===null && !input.left && !input.right && spd2>25){
      const tA=Math.atan2(ship.vy,ship.vx);
      let d=((tA-ship.a+Math.PI*3)%TAU)-Math.PI;
      ship.a+=clamp(d,-rotSpd*0.9*dt,rotSpd*0.9*dt);
      ship.turn=clamp(d,-1,1);
    }
    const thrusting=(joy.active&&joy.mag>0.3)||input.up;
    ship.thrusting=false;
    if(thrusting && state.energy>0 && !state.warping){
      ship.thrusting=true;
      const acc=accelBase()*(boosting?1.7:1)*(joy.active?Math.max(joy.mag,0.3):1);
      ship.vx+=Math.cos(ship.a)*acc*dt;
      ship.vy+=Math.sin(ship.a)*acc*dt;
      state.energy=Math.max(0,state.energy-dt*(boosting?7:2.6));
      if(Math.random()<0.85) spawnPart(
        ship.x-Math.cos(ship.a)*16, ship.y-Math.sin(ship.a)*16,
        -Math.cos(ship.a)*rand(120,220)+ship.vx*0.3, -Math.sin(ship.a)*rand(120,220)+ship.vy*0.3,
        rand(0.2,0.45), rand(3,7), pick(['#ffd27f','#ff9b4a','#9be7ff']), true);
    }
    if(input.brake){
      ship.vx*=Math.pow(0.08,dt); ship.vy*=Math.pow(0.08,dt);
      state.energy=Math.max(0,state.energy-dt*0.6);
    }
  }
  ship.vx*=Math.exp(-0.16*dt);
  ship.vy*=Math.exp(-0.16*dt);
  let maxV=maxVelBase()*(boosting?1.6:1);
  let sp=hypot(ship.vx,ship.vy);
  let magneticNear=false;
  for(const p of sys.planets){
    if(p.trait!=='magnetic') continue;
    const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
    if(hypot(ship.x-px,ship.y-py)<p.radius+210) magneticNear=true;
  }
  if(magneticNear){
    maxV=Math.min(maxV,210);
    state.energy=Math.max(0,state.energy-dt*0.4);
  }
  if(sp>maxV){ ship.vx*=maxV/sp; ship.vy*=maxV/sp; }
  ship.x+=ship.vx*dt; ship.y+=ship.vy*dt;
  if(!ship.thrusting) state.energy=Math.min(100,state.energy+dt*0.5);

  const dStar=hypot(ship.x,ship.y);
  if(dStar>sys.star.r+40 && dStar<950){
    const g=26000/(dStar*dStar);
    ship.vx+=-ship.x/dStar*g*dt;
    ship.vy+=-ship.y/dStar*g*dt;
  }
  if(dStar<sys.star.r+55){
    damage(30*dt,'Solar radiation burn');
    const push=sys.star.r+85-dStar;
    ship.x+=ship.x/Math.max(dStar,1)*push*dt*2;
    ship.y+=ship.y/Math.max(dStar,1)*push*dt*2;
  }

  for(const p of sys.planets){
    p.angle+=p.angVel*dt;
    if(p.moon) p.moon.angle+=p.moon.vel*dt;
    const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
    const d=hypot(ship.x-px,ship.y-py);
    if(d<p.radius+13){
      const nx=(ship.x-px)/Math.max(d,0.01), ny=(ship.y-py)/Math.max(d,0.01);
      ship.x=px+nx*(p.radius+14); ship.y=py+ny*(p.radius+14);
      const dot=ship.vx*nx+ship.vy*ny;
      if(dot<0){ ship.vx-=1.6*dot*nx; ship.vy-=1.6*dot*ny; }
      if(sp>200) damage(6,'Planet collision');
    }
    if(p.trait==='storm' && p.type==='gas' && d<p.radius+160){
      damage(3*dt,'⚡ Gas storm');
    }
    if(p.trait==='magnetic' && d<p.radius+210 && !p.warned){
      p.warned=true;
      msg(`🧲 Magnetic interference near ${p.name}`,'#ffd27f');
    }
    if(d<p.radius+100 && !p.discovered){
      p.discovered=true; state.totalDiscovered++; state.credits+=25;
      msg(`Discovered ${sys.name} ${p.name} — ${TRAIT_NAMES[p.trait]}  +25¤`,'#7fdbff');
      playSound('discover'); save();
    }
  }

  for(const a of sys.asteroids){
    a.angle+=a.angVel*dt; a.spin+=a.spinVel*dt;
    a.x=Math.cos(a.angle)*a.r; a.y=Math.sin(a.angle)*a.r;
    const d=hypot(ship.x-a.x,ship.y-a.y);
    if(d<a.rad+13){
      const nx=(ship.x-a.x)/Math.max(d,0.01), ny=(ship.y-a.y)/Math.max(d,0.01);
      ship.x=a.x+nx*(a.rad+14); ship.y=a.y+ny*(a.rad+14);
      ship.vx+=nx*(90+a.rad); ship.vy+=ny*(90+a.rad);
      damage(a.rad>24?13:7,'Asteroid impact');
    }
  }
  for(let i=sys.crystals.length-1;i>=0;i--){
    const cr=sys.crystals[i];
    const cx=Math.cos(cr.a)*cr.r, cy=Math.sin(cr.a)*cr.r;
    if(hypot(ship.x-cx,ship.y-cy)<24){
      sys.crystals.splice(i,1);
      let bonus=0;
      for(const pp of sys.planets){
        if(pp.trait!=='crystal-rich') continue;
        if(hypot(cx-Math.cos(pp.angle)*pp.orbitR, cy-Math.sin(pp.angle)*pp.orbitR)<500){ bonus=2; break; }
      }
      state.energy=Math.min(100,state.energy+7);
      state.credits+=2+bonus;
      floatText(cx,cy,`+7⚡ +${2+bonus}¤`,'#8affd2');
      playSound('collect');
    }
  }

  for(const d of sys.drones){
    d.hitT=Math.max(0,d.hitT-dt);
    const dd=hypot(ship.x-d.x,ship.y-d.y);
    const dr=hypot(d.x,d.y);
    if(dr>40){ const g=18000/(dr*dr); d.vx+=-d.x/dr*g*dt; d.vy+=-d.y/dr*g*dt; }
    if(dd<680){
      const tA=Math.atan2(ship.y-d.y,ship.x-d.x);
      let angD=((tA-d.a+Math.PI*3)%TAU)-Math.PI;
      d.a+=clamp(angD,-2.2*dt,2.2*dt);
      d.vx+=Math.cos(d.a)*140*dt; d.vy+=Math.sin(d.a)*140*dt;
    } else {
      d.a+=rand(-0.4,0.4)*dt;
      d.vx*=Math.exp(-0.2*dt); d.vy*=Math.exp(-0.2*dt);
    }
    const dsp=hypot(d.vx,d.vy);
    if(dsp>260){ d.vx*=260/dsp; d.vy*=260/dsp; }
    d.x+=d.vx*dt; d.y+=d.vy*dt;
    d.fireT-=dt;
    if(dd<560 && d.fireT<=0){
      d.fireT=rand(2.0,3.2);
      const lead=0.35;
      const px=ship.x+ship.vx*lead, py=ship.y+ship.vy*lead;
      const a2=Math.atan2(py-d.y,px-d.x);
      plasma.push({x:d.x+Math.cos(a2)*16,y:d.y+Math.sin(a2)*16,vx:Math.cos(a2)*270,vy:Math.sin(a2)*270,life:3.5});
    }
    if(dd<20){
      const nx=(ship.x-d.x)/Math.max(dd,0.01), ny=(ship.y-d.y)/Math.max(dd,0.01);
      ship.vx+=nx*160; ship.vy+=ny*160;
      d.hp--;
      if(d.hp<=0) destroyDrone(d);
      damage(6,'Drone ramming');
    }
  }
  for(let i=plasma.length-1;i>=0;i--){
    const b=plasma[i];
    b.x+=b.vx*dt; b.y+=b.vy*dt; b.life-=dt;
    if(b.life<=0){ plasma.splice(i,1); continue; }
    if(hypot(b.x-ship.x,b.y-ship.y)<17){
      plasma.splice(i,1);
      damage(7,'Plasma hit');
    }
  }

  fireCd-=dt;
  if(input.fire && fireCd<=0 && !state.warping){
    fireCd=fireCdMax();
    const bx=ship.x+Math.cos(ship.a)*22, by=ship.y+Math.sin(ship.a)*22;
    bullets.push({x:bx,y:by,px:bx,py:by,vx:Math.cos(ship.a)*950+ship.vx*0.4,vy:Math.sin(ship.a)*950+ship.vy*0.4,life:1.1});
    playSound('fire');
    state.energy=Math.max(0,state.energy-0.3);
  }
  for(let i=bullets.length-1;i>=0;i--){
    const b=bullets[i];
    b.px=b.x; b.py=b.y;
    b.x+=b.vx*dt; b.y+=b.vy*dt;
    b.life-=dt;
    if(b.life<=0){ bullets.splice(i,1); continue; }
    let hit=false;
    for(const a of sys.asteroids){
      if(hypot(b.x-a.x,b.y-a.y)<a.rad+4){
        a.hp-=laserDmg();
        if(a.hp<=0) destroyAsteroid(a);
        else { for(let k=0;k<5;k++) spawnPart(b.x,b.y,rand(-120,120),rand(-120,120),0.3,3,'#ffb87f',true); playSound('hit'); }
        hit=true; break;
      }
    }
    if(!hit) for(const d of sys.drones){
      if(hypot(b.x-d.x,b.y-d.y)<16){
        d.hp-=laserDmg(); d.hitT=0.15;
        if(d.hp<=0) destroyDrone(d);
        hit=true; break;
      }
    }
    if(hit) bullets.splice(i,1);
  }

  if(state.scanT>0){
    state.scanT-=dt;
    state.scanR=Math.min(1400,state.scanR+(1400/4.5)*dt);
    if(state.scanT<=0) state.scanT=0;
  }
  state.invT=Math.max(0,state.invT-dt);
  state.shake=Math.max(0,state.shake-dt*22);
  if(state.shield<state.shieldMax && time-state.lastHit>3)
    state.shield=Math.min(state.shieldMax,state.shield+state.shieldMax*0.05*dt);

  if(AC){
    const spd=hypot(ship.vx,ship.vy);
    const targetG=ship.thrusting?(boosting?0.10:0.06):0.014+Math.min(0.05,spd/9000);
    engineGain.gain.value=lerp(engineGain.gain.value,muted?0:targetG,0.08);
    engineOsc.frequency.value=45+spd*0.06+(boosting?22:0);
    engineOsc2.frequency.value=68+spd*0.09;
    engineFilter.frequency.value=250+spd*0.5;
  }
  updateParticles(dt); updateFloats(dt); updateMsgs(dt);
}

function updateParticles(dt){
  for(let i=parts.length-1;i>=0;i--){
    const p=parts[i];
    p.t+=dt;
    p.x+=p.vx*dt; p.y+=p.vy*dt;
    p.vx*=Math.pow(0.2,dt); p.vy*=Math.pow(0.2,dt);
    if(p.t>=p.max) parts.splice(i,1);
  }
}
function updateFloats(dt){
  for(let i=floats.length-1;i>=0;i--){
    const f=floats[i];
    f.t+=dt; f.y-=26*dt;
    if(f.t>=f.life) floats.splice(i,1);
  }
}
function updateMsgs(dt){
  for(let i=msgs.length-1;i>=0;i--){
    msgs[i].t+=dt;
    if(msgs[i].t>=msgs[i].life) msgs.splice(i,1);
  }
}

/* ============================== SHOP ============================== */
function openShop(){
  state.shop=true;
  refreshShop();
  document.getElementById('shop').classList.remove('hidden');
}
function refreshShop(){
  document.getElementById('shopCreds').textContent='¤ '+state.credits;
  setShopBtn('upEngine', `ENGINE Lv${state.upgrades.engine}  →  ${upCost(state.upgrades.engine)}¤`, state.credits>=upCost(state.upgrades.engine));
  setShopBtn('upLaser',  `LASER  Lv${state.upgrades.laser}  →  ${upCost(state.upgrades.laser)}¤`,  state.credits>=upCost(state.upgrades.laser));
  setShopBtn('upShield', `SHIELD Lv${state.upgrades.shield} →  ${upCost(state.upgrades.shield)}¤`, state.credits>=upCost(state.upgrades.shield));
}
function setShopBtn(id,text,ok){
  const b=document.getElementById(id);
  b.textContent=text;
  b.classList.toggle('off',!ok);
}
function buyUpgrade(key){
  const lvl=state.upgrades[key], cost=upCost(lvl);
  if(state.credits<cost){ playSound('alert'); return; }
  state.credits-=cost;
  state.upgrades[key]++;
  if(key==='shield'){ state.shieldMax=state.upgrades.shield*50; state.shield=state.shieldMax; }
  playSound('upgrade');
  refreshShop();
  save();
}
document.getElementById('upEngine').addEventListener('pointerdown',e=>{e.preventDefault();buyUpgrade('engine');});
document.getElementById('upLaser').addEventListener('pointerdown',e=>{e.preventDefault();buyUpgrade('laser');});
document.getElementById('upShield').addEventListener('pointerdown',e=>{e.preventDefault();buyUpgrade('shield');});
document.getElementById('undock').addEventListener('pointerdown',e=>{
  e.preventDefault();
  document.getElementById('shop').classList.add('hidden');
  state.shop=false;
  const sx=Math.cos(sys.station.angle)*sys.station.orbitR, sy=Math.sin(sys.station.angle)*sys.station.orbitR;
  const dist=800+rand(100,400);const ang=rand(0,6.28);
  ship.x=sx+Math.cos(ang)*dist; ship.y=sy+Math.sin(ang)*dist;
  ship.vx=Math.cos(ang)*120; ship.vy=Math.sin(ang)*120;
  state.invT=2.5;
  msg('Undocked — escaping tractor field!','#7fdbff');
  updateModeButtons();
});

/* ============================== CAMERA / RECORDER ============================== */
let rec=null, recTimer=0, recChunks=[], recMime='video/webm';
function screenshot(){
  try{
    canvas.toBlob(b=>{
      if(!b) return;
      const url=URL.createObjectURL(b);
      const a=document.createElement('a');
      a.href=url; a.download='nebula-voyager-photo.png';
      document.body.appendChild(a); a.click(); a.remove();
      setTimeout(()=>URL.revokeObjectURL(url),3000);
      msg('📸 Photo saved to Downloads','#8affd2');
      playSound('collect');
    },'image/png');
  }catch(e){ msg('Camera unavailable','#ffb'); }
}
function toggleRec(){
  if(rec && rec.state==='recording'){
    recTimer=0.001;
    msg('Stopping recorder…','#ffd27f');
    return;
  }
  try{
    const stream=canvas.captureStream(30);
    recMime = MediaRecorder.isTypeSupported('video/webm;codecs=vp9') ? 'video/webm;codecs=vp9' : 'video/webm';
    rec=new MediaRecorder(stream,{mimeType:recMime});
    recChunks=[];
    rec.ondataavailable=e=>{ if(e.data&&e.data.size) recChunks.push(e.data); };
    rec.onstop=()=>{
      try{
        const blob=new Blob(recChunks,{type:recMime});
        const url=URL.createObjectURL(blob);
        const a=document.createElement('a');
        a.href=url; a.download='nebula-voyager-clip.webm';
        document.body.appendChild(a); a.click(); a.remove();
        setTimeout(()=>URL.revokeObjectURL(url),4000);
        msg('🎥 6s clip saved to Downloads','#8affd2');
      }catch(e){ screenshot(); }
      rec=null;
    };
    rec.start(200);
    recTimer=6;
    msg('🎥 Recording 6s cinematic clip…','#ffd27f');
    playSound('scan');
  }catch(e){ screenshot(); }
}
function updateRecorder(dt){
  if(recTimer>0){
    recTimer-=dt;
    if(recTimer<=0 && rec && rec.state==='recording'){ try{ rec.stop(); }catch(e){} }
  }
}

/* ============================== INPUT ============================== */
function bindHold(id,down,up){
  const el=document.getElementById(id);
  el.addEventListener('pointerdown',e=>{ e.preventDefault(); try{el.setPointerCapture(e.pointerId);}catch(_){ } down(); if(navigator.vibrate) navigator.vibrate(8); });
  const rel=()=>{ up&&up(); };
  el.addEventListener('pointerup',e=>{ e.preventDefault(); rel(); });
  el.addEventListener('pointercancel',rel);
  el.addEventListener('lostpointercapture',rel);
  el.addEventListener('contextmenu',e=>e.preventDefault());
}
bindHold('bBoost',()=>input.boost=true,()=>input.boost=false);
bindHold('bBrake',()=>input.brake=true,()=>input.brake=false);
bindHold('bFire', ()=>input.fire=true, ()=>input.fire=false);
document.getElementById('bWarp').addEventListener('pointerdown',e=>{ e.preventDefault(); tryWarp(); });
document.getElementById('bScan').addEventListener('pointerdown',e=>{ e.preventDefault(); doScan(); });
document.getElementById('bSound').addEventListener('pointerdown',e=>{ e.preventDefault(); initAudio(); toggleSound(); });
document.getElementById('bLand').addEventListener('pointerdown',e=>{ e.preventDefault(); tryLand(); });
document.getElementById('bCam').addEventListener('pointerdown',e=>{ e.preventDefault(); initAudio();
  if(state.mode==='surface'){ state.camMode=(state.camMode+1)%3; msg(['📷 CHASE CAM','🚁 HIGH CAM','🏎 LOW CAM'][state.camMode],'#8affd2'); playSound('scan'); }
  else toggleRec();
});
document.getElementById('bAuto').addEventListener('pointerdown',e=>{ e.preventDefault(); toggleAuto(); });
function updateModeButtons(){
  const land=document.getElementById('bLand');
  land.textContent = state.mode==='surface' ? '🚀' : '🛬';
  const auto=document.getElementById('bAuto');
  auto.style.opacity = state.mode==='space' ? '1' : '0.35';
}

canvas.addEventListener('pointerdown',e=>{
  initAudio();
  if(joy.active || !state.started || state.shop) return;
  cancelAuto();
  joy.active=true; joy.id=e.pointerId; joy.bx=e.clientX; joy.by=e.clientY;
  joy.dx=0; joy.dy=0; joy.mag=0;
});
canvas.addEventListener('pointermove',e=>{
  if(!joy.active || e.pointerId!==joy.id) return;
  let dx=e.clientX-joy.bx, dy=e.clientY-joy.by;
  const d=hypot(dx,dy), max=84;
  if(d>max){
    const nx=dx/d, ny=dy/d;
    joy.bx=e.clientX-nx*max; joy.by=e.clientY-ny*max;
    dx=nx*max; dy=ny*max;
  }
  joy.dx=dx; joy.dy=dy; joy.mag=hypot(dx,dy)/max;
});
const joyEnd=e=>{ if(joy.active && e.pointerId===joy.id){ joy.active=false; joy.mag=0; } };
canvas.addEventListener('pointerup',joyEnd);
canvas.addEventListener('pointercancel',joyEnd);

addEventListener('keydown',e=>{
  if(!window.__nebulaVisible) return;
  const tg=e.target&&e.target.tagName; if(tg==='INPUT'||tg==='TEXTAREA') return;
  if(e.code==='Space'||e.code.startsWith('Arrow')) e.preventDefault();
  if(e.repeat) return;
  switch(e.code){
    case 'ArrowUp': case 'KeyW': input.up=true; cancelAuto(); break;
    case 'ArrowDown': case 'KeyS': input.brake=true; cancelAuto(); break;
    case 'ArrowLeft': case 'KeyA': input.left=true; cancelAuto(); break;
    case 'ArrowRight': case 'KeyD': input.right=true; cancelAuto(); break;
    case 'Space': input.fire=true; break;
    case 'ShiftLeft': case 'ShiftRight': input.boost=true; break;
    case 'KeyJ': tryWarp(); break;
    case 'KeyK': doScan(); break;
    case 'KeyL': tryLand(); break;
    case 'KeyT': toggleAuto(); break;
    case 'KeyC': initAudio(); toggleRec(); break;
    case 'KeyM': toggleSound(); break;
    case 'Enter': if(state.deadT>0) respawn(); break;
  }
});
addEventListener('keyup',e=>{
  switch(e.code){
    case 'ArrowUp': case 'KeyW': input.up=false; break;
    case 'ArrowDown': case 'KeyS': input.brake=false; break;
    case 'ArrowLeft': case 'KeyA': input.left=false; break;
    case 'ArrowRight': case 'KeyD': input.right=false; break;
    case 'Space': input.fire=false; break;
    case 'ShiftLeft': case 'ShiftRight': input.boost=false; break;
  }
});

/* ============================== RENDER: SHIP ============================== */
function drawShipAt(x,y,a,scale,thrust,blink,turn,fl){
  ctx.save();
  ctx.translate(x,y);
  ctx.rotate(a);
  if(turn){ ctx.transform(1-Math.abs(turn)*0.09,0,0,1+Math.abs(turn)*0.06,0,0); }
  ctx.scale(scale,scale);
  ctx.globalAlpha=blink?0.4:1;
  ctx.globalCompositeOperation='lighter';
  ctx.drawImage(GLOW_C,-34,-34,68,68);
  ctx.strokeStyle='rgba(160,235,255,0.55)'; ctx.lineWidth=2;
  ctx.beginPath(); ctx.moveTo(0,-36); ctx.lineTo(-9,-27); ctx.moveTo(0,-36); ctx.lineTo(9,-27); ctx.stroke();
  ctx.globalCompositeOperation='source-over';
  const body=ctx.createLinearGradient(0,-24,0,16);
  body.addColorStop(0,'#ffffff'); body.addColorStop(0.55,'#cfdff2'); body.addColorStop(1,'#7e9fc4');
  ctx.fillStyle=body;
  ctx.beginPath();
  ctx.moveTo(0,-24);
  ctx.quadraticCurveTo(5.5,-11,9,11);
  ctx.lineTo(5.5,14); ctx.lineTo(-5.5,14); ctx.lineTo(-9,11);
  ctx.quadraticCurveTo(-5.5,-11,0,-24);
  ctx.closePath(); ctx.fill();
  ctx.strokeStyle='#56789e'; ctx.lineWidth=1.3; ctx.stroke();
  ctx.fillStyle='#9ff4ff';
  ctx.beginPath(); ctx.arc(0,-21,2.4,0,TAU); ctx.fill();
  ctx.fillStyle='#4de8ff';
  ctx.beginPath(); ctx.ellipse(0,-7,2.8,4.6,0,0,TAU); ctx.fill();
  ctx.fillStyle='#6f92b8';
  ctx.beginPath(); ctx.moveTo(5.5,7); ctx.lineTo(14,15); ctx.lineTo(5.5,14); ctx.closePath(); ctx.fill();
  ctx.beginPath(); ctx.moveTo(-5.5,7); ctx.lineTo(-14,15); ctx.lineTo(-5.5,14); ctx.closePath(); ctx.fill();
  ctx.fillStyle='#33404f';
  ctx.beginPath(); ctx.moveTo(-6.5,12); ctx.lineTo(-5,18); ctx.lineTo(5,18); ctx.lineTo(6.5,12); ctx.closePath(); ctx.fill();
  ctx.fillStyle='#22303e';
  ctx.beginPath(); ctx.arc(-3.6,17,2.8,0,TAU); ctx.fill();
  ctx.beginPath(); ctx.arc(3.6,17,2.8,0,TAU); ctx.fill();
  if(thrust){
    const flick=1+Math.sin(time*36)*0.3;
    const L=Math.max(14,fl)*flick;
    ctx.globalCompositeOperation='lighter';
    const og=ctx.createLinearGradient(0,15,0,15+L);
    og.addColorStop(0,'rgba(255,250,220,0.95)');
    og.addColorStop(0.35,'rgba(255,170,60,0.8)');
    og.addColorStop(1,'rgba(255,70,20,0)');
    ctx.fillStyle=og;
    ctx.beginPath();
    ctx.moveTo(-7,14);
    ctx.quadraticCurveTo(0,15+L*0.75,0,15+L);
    ctx.quadraticCurveTo(0,15+L*0.75,7,14);
    ctx.closePath(); ctx.fill();
    ctx.fillStyle='rgba(210,245,255,0.95)';
    ctx.beginPath(); ctx.moveTo(-2.8,16); ctx.lineTo(0,16+L*0.6); ctx.lineTo(2.8,16); ctx.closePath(); ctx.fill();
    ctx.globalCompositeOperation='source-over';
  }
  const bl=0.5+0.5*Math.sin(time*6);
  ctx.fillStyle=`rgba(255,70,70,${bl})`; ctx.beginPath(); ctx.arc(8,3,1.6,0,TAU); ctx.fill();
  ctx.fillStyle=`rgba(90,255,140,${1-bl})`; ctx.beginPath(); ctx.arc(-8,3,1.6,0,TAU); ctx.fill();
  ctx.restore();
  ctx.globalAlpha=1;
}
function drawShip3D(){
  const sx=W/2, sy=H*[0.85,0.62,0.92][state.camMode||0];
  const accel=(joy.active&&joy.dy<-0.25)||input.up;
  surf.bank=lerp(surf.bank,clamp((joy.active?joy.dx/84:0)*0.32,-0.3,0.3),0.12);
  ctx.save(); ctx.translate(sx,sy); ctx.rotate(surf.bank);
  ctx.scale(1.12,1.12);
  ctx.fillStyle='rgba(0,0,0,0.35)';
  ctx.beginPath(); ctx.ellipse(0,40,28,8,0,0,TAU); ctx.fill();
  const body=ctx.createLinearGradient(0,-60,0,18);
  body.addColorStop(0,'#8fa8c4'); body.addColorStop(0.55,'#c9dcef'); body.addColorStop(1,'#5f7d9e');
  ctx.fillStyle=body;
  ctx.beginPath(); ctx.ellipse(0,-18,15,44,0,0,TAU); ctx.fill();
  ctx.strokeStyle='#4c6585'; ctx.lineWidth=1.4; ctx.stroke();
  ctx.fillStyle='#aabfd4';
  ctx.beginPath(); ctx.ellipse(0,-60,5.5,7.5,0,0,TAU); ctx.fill();
  ctx.fillStyle='#7e9cc0';
  ctx.beginPath(); ctx.moveTo(-13,-17); ctx.lineTo(-32,-4); ctx.lineTo(-13,-2); ctx.closePath(); ctx.fill();
  ctx.beginPath(); ctx.moveTo(13,-17); ctx.lineTo(32,-4); ctx.lineTo(13,-2); ctx.closePath(); ctx.fill();
  ctx.strokeStyle='#4c6585'; ctx.lineWidth=1;
  ctx.beginPath(); ctx.moveTo(-13,-17); ctx.lineTo(-32,-4); ctx.lineTo(-13,-2); ctx.closePath(); ctx.stroke();
  ctx.beginPath(); ctx.moveTo(13,-17); ctx.lineTo(32,-4); ctx.lineTo(13,-2); ctx.closePath(); ctx.stroke();
  ctx.fillStyle='#5f7d9e';
  ctx.beginPath(); ctx.moveTo(0,-42); ctx.lineTo(3,-18); ctx.lineTo(-3,-18); ctx.closePath(); ctx.fill();
  ctx.strokeStyle='rgba(200,220,240,0.7)';
  ctx.beginPath(); ctx.moveTo(0,-60); ctx.lineTo(0,-69); ctx.stroke();
  ctx.fillStyle='#ff5a5a';
  ctx.beginPath(); ctx.arc(0,-70,2,0,TAU); ctx.fill();
  ctx.fillStyle='#33404f';
  ctx.beginPath(); ctx.arc(-7,16,5.4,0,TAU); ctx.fill();
  ctx.beginPath(); ctx.arc(7,16,5.4,0,TAU); ctx.fill();
  ctx.strokeStyle='#ff9a4a'; ctx.lineWidth=1.4;
  ctx.beginPath(); ctx.arc(-7,16,5.4,0,TAU); ctx.stroke();
  ctx.beginPath(); ctx.arc(7,16,5.4,0,TAU); ctx.stroke();
  if(accel && state.energy>0){
    const flick=1+Math.sin(time*34)*0.3;
    const L=(26+surf.speed*0.06)*flick;
    ctx.globalCompositeOperation='lighter';
    for(const off of [-7,7]){
      const g=ctx.createLinearGradient(off,20,off,20+L);
      g.addColorStop(0,'rgba(255,245,210,0.95)');
      g.addColorStop(0.4,'rgba(255,160,60,0.8)');
      g.addColorStop(1,'rgba(255,70,20,0)');
      ctx.fillStyle=g;
      ctx.beginPath(); ctx.moveTo(off-4.5,20); ctx.lineTo(off,20+L); ctx.lineTo(off+4.5,20); ctx.closePath(); ctx.fill();
    }
    ctx.fillStyle='rgba(210,245,255,0.9)';
    ctx.beginPath(); ctx.moveTo(-4,20); ctx.lineTo(0,20+L*0.6); ctx.lineTo(4,20); ctx.closePath(); ctx.fill();
    ctx.globalCompositeOperation='source-over';
  }
  ctx.restore();
}

/* ============================== RENDER: SPACE ============================== */
const ZOOM=1.05; // ship fills the screen
function drawLayer(layer,par,scale){
  const s=layer.s;
  const dw=s*scale, dh=s*scale;
  const ox=((cam.x*par)%s+s)%s, oy=((cam.y*par)%s+s)%s;
  for(let x=-ox;x<W;x+=dw)
    for(let y=-oy;y<H;y+=dh)
      ctx.drawImage(layer.c,x,y,dw,dh);
}
function drawBand(){
  const sc=1.9, w=2048*sc, h=1024*sc;
  const ox=((cam.x*0.012)%2048+2048)%2048*sc;
  ctx.save();
  ctx.translate(W/2,H/2);
  ctx.rotate(-0.26);
  for(let x=-ox;x<Math.max(W,H)*1.4;x+=w)
    ctx.drawImage(BAND,x,-h/2,w,h);
  ctx.restore();
}
function drawSun(){
  const st=sys.star;
  const pulse=1+Math.sin(time*2.2)*0.05;
  ctx.globalCompositeOperation='lighter';
  for(let i=0;i<8;i++){
    const ang=time*0.06+i*TAU/8;
    const len=st.r*(2.4+0.5*Math.sin(time*1.7+i));
    ctx.strokeStyle=`rgba(${st.rgb[0]},${st.rgb[1]},${st.rgb[2]},0.12)`;
    ctx.lineWidth=8;
    ctx.beginPath();
    ctx.moveTo(Math.cos(ang)*st.r*0.9, Math.sin(ang)*st.r*0.9);
    ctx.lineTo(Math.cos(ang)*len, Math.sin(ang)*len);
    ctx.stroke();
  }
  const gs=st.r*10*pulse;
  ctx.globalAlpha=0.55;
  ctx.drawImage(st.glow,-gs/2,-gs/2,gs,gs);
  ctx.globalAlpha=0.35;
  const huge=st.r*26;
  ctx.drawImage(st.glow,-huge/2,-huge/2,huge,huge);
  ctx.globalAlpha=1;
  ctx.globalCompositeOperation='source-over';
  ctx.drawImage(st.sprite.c,-st.sprite.half,-st.sprite.half);
}
function drawStation(){
  const s=sys.station;
  const sx=Math.cos(s.angle)*s.orbitR, sy=Math.sin(s.angle)*s.orbitR;
  ctx.save();
  ctx.translate(sx,sy);
  ctx.rotate(time*0.18);
  ctx.strokeStyle='rgba(150,210,255,0.9)'; ctx.lineWidth=3;
  ctx.beginPath(); ctx.arc(0,0,s.radius,0,TAU); ctx.stroke();
  ctx.strokeStyle='rgba(150,210,255,0.4)'; ctx.lineWidth=1.5;
  ctx.beginPath(); ctx.arc(0,0,s.radius-10,0,TAU); ctx.stroke();
  ctx.beginPath(); ctx.arc(0,0,s.radius+10,0,TAU); ctx.stroke();
  for(let i=0;i<4;i++){
    const a=i/4*TAU;
    ctx.beginPath();
    ctx.moveTo(Math.cos(a)*(s.radius-10),Math.sin(a)*(s.radius-10));
    ctx.lineTo(Math.cos(a)*(s.radius+10),Math.sin(a)*(s.radius+10));
    ctx.stroke();
  }
  const blink=0.5+0.5*Math.sin(time*5);
  ctx.fillStyle=`rgba(255,80,80,${blink})`;
  ctx.beginPath(); ctx.arc(s.radius,0,3,0,TAU); ctx.fill();
  ctx.fillStyle=`rgba(120,255,200,${1-blink})`;
  ctx.beginPath(); ctx.arc(-s.radius,0,3,0,TAU); ctx.fill();
  ctx.rotate(-time*0.36);
  ctx.fillStyle='rgba(190,225,255,0.95)';
  ctx.fillRect(-12,-12,24,24);
  ctx.strokeStyle='rgba(255,255,255,0.7)'; ctx.strokeRect(-12,-12,24,24);
  ctx.restore();
  if(state.docking){
    const pr=state.dockT/2.4;
    ctx.strokeStyle='rgba(120,255,200,0.9)'; ctx.lineWidth=3;
    ctx.beginPath(); ctx.arc(sx,sy,86,-Math.PI/2,-Math.PI/2+pr*TAU); ctx.stroke();
  }
}
function drawWormhole(){
  const w=sys.wormhole;
  if(!w) return;
  const wx=Math.cos(w.a)*w.r, wy=Math.sin(w.a)*w.r;
  const rot=time*1.5+w.phase;
  ctx.save();
  ctx.translate(wx,wy);
  ctx.globalCompositeOperation='lighter';
  ctx.drawImage(GLOW_P,-75,-75,150,150);
  ctx.rotate(rot);
  ctx.strokeStyle='rgba(200,140,255,0.85)'; ctx.lineWidth=4;
  ctx.beginPath(); ctx.arc(0,0,28,0,TAU); ctx.stroke();
  ctx.rotate(-rot*1.4);
  ctx.strokeStyle='rgba(160,90,255,0.6)'; ctx.lineWidth=3;
  ctx.beginPath(); ctx.arc(0,0,40,0.4,TAU*0.8+0.4); ctx.stroke();
  ctx.beginPath(); ctx.arc(0,0,15,2,TAU*0.9+2); ctx.stroke();
  ctx.globalCompositeOperation='source-over';
  ctx.restore();
  ctx.font='11px monospace'; ctx.textAlign='center';
  ctx.fillStyle='rgba(220,180,255,0.8)';
  ctx.fillText('🌀 WORMHOLE → NEW GALAXY',wx,wy-60);
  ctx.textAlign='left';
}
function drawMinimap(){
  const S=126, m=S/2, x0=W-S-12, y0=12;
  ctx.save();
  ctx.fillStyle='rgba(4,8,24,0.72)';
  ctx.fillRect(x0,y0,S,S);
  ctx.strokeStyle='rgba(120,180,255,0.35)'; ctx.lineWidth=1;
  ctx.strokeRect(x0,y0,S,S);
  ctx.translate(x0+m,y0+m);
  const sc=48/MAP_R;
  ctx.strokeStyle='rgba(255,255,255,0.14)'; ctx.lineWidth=1;
  for(const p of sys.planets){
    ctx.beginPath(); ctx.arc(0,0,p.orbitR*sc,0,TAU); ctx.stroke();
  }
  ctx.fillStyle='#ffe9a0';
  ctx.beginPath(); ctx.arc(0,0,3.5,0,TAU); ctx.fill();
  for(const p of sys.planets){
    const [r,g,b]=hsl(p.hue,p.sat,0.6);
    ctx.fillStyle=`rgb(${r},${g},${b})`;
    ctx.beginPath(); ctx.arc(Math.cos(p.angle)*p.orbitR*sc,Math.sin(p.angle)*p.orbitR*sc,2.8,0,TAU); ctx.fill();
  }
  ctx.fillStyle='rgba(170,160,150,0.6)';
  for(const a of sys.asteroids){
    ctx.fillRect(Math.cos(a.angle)*a.r*sc-1,Math.sin(a.angle)*a.r*sc-1,2,2);
  }
  if(state.scanT>0){
    ctx.fillStyle='rgba(120,255,200,0.9)';
    for(const cr of sys.crystals){
      ctx.fillRect(Math.cos(cr.a)*cr.r*sc-1,Math.sin(cr.a)*cr.r*sc-1,2,2);
    }
  }
  const sx=Math.cos(sys.station.angle)*sys.station.orbitR, sy=Math.sin(sys.station.angle)*sys.station.orbitR;
  ctx.fillStyle='#8fd8ff';
  ctx.fillRect(sx*sc-2,sy*sc-2,4,4);
  ctx.fillStyle='#ff6a4a';
  for(const d of sys.drones){
    ctx.fillRect(d.x*sc-1.5,d.y*sc-1.5,3,3);
  }
  if(sys.wormhole){
    const wx=Math.cos(sys.wormhole.a)*sys.wormhole.r*sc, wy=Math.sin(sys.wormhole.a)*sys.wormhole.r*sc;
    const tw=0.5+0.5*Math.sin(time*3);
    ctx.fillStyle=`rgba(199,146,255,${tw})`;
    ctx.beginPath(); ctx.arc(wx,wy,3.5,0,TAU); ctx.fill();
  }
  if(state.auto){
    let ax,ay;
    if(state.auto.type==='station'){ ax=sx*sc; ay=sy*sc; }
    else { const p=sys.planets[state.auto.idx]; ax=Math.cos(p.angle)*p.orbitR*sc; ay=Math.sin(p.angle)*p.orbitR*sc; }
    ctx.strokeStyle='rgba(138,255,210,0.8)'; ctx.lineWidth=1.5;
    ctx.beginPath(); ctx.arc(ax,ay,6+Math.sin(time*6)*2,0,TAU); ctx.stroke();
  }
  let px=ship.x*sc, py=ship.y*sc;
  const pd=hypot(px,py);
  if(pd>m-7){ px=px/pd*(m-7); py=py/pd*(m-7); }
  ctx.save();
  ctx.translate(px,py);
  ctx.rotate(ship.a+Math.PI/2);
  ctx.fillStyle='#ffffff';
  ctx.beginPath(); ctx.moveTo(0,-4); ctx.lineTo(3,3); ctx.lineTo(-3,3); ctx.closePath(); ctx.fill();
  ctx.restore();
  if(state.scanT>0){
    ctx.strokeStyle=`rgba(100,200,255,${state.scanT/4.5})`;
    ctx.beginPath(); ctx.arc(0,0,state.scanR*sc,0,TAU); ctx.stroke();
  }
  let best=null,bd=1e9;
  for(const p of sys.planets){
    if(p.discovered) continue;
    const dx=Math.cos(p.angle)*p.orbitR-ship.x, dy=Math.sin(p.angle)*p.orbitR-ship.y;
    const d=hypot(dx,dy);
    if(d<bd){ bd=d; best={dx,dy}; }
  }
  if(best){
    const ang=Math.atan2(best.dy,best.dx);
    ctx.save();
    ctx.rotate(ang);
    ctx.fillStyle='rgba(150,230,255,0.85)';
    ctx.beginPath(); ctx.moveTo(m-2,0); ctx.lineTo(m-9,-4); ctx.lineTo(m-9,4); ctx.closePath(); ctx.fill();
    ctx.restore();
  }
  ctx.restore();
}
function drawHUD(){
  ctx.save();
  ctx.textAlign='left';
  ctx.font='bold 12px monospace';
  ctx.fillStyle='#9fd8ff';
  ctx.fillText(`GALAXY #${state.galaxyIndex+1}: ${state.galaxy.name.toUpperCase()}`,14,20);
  ctx.fillStyle='#dff0ff';
  ctx.font='bold 14px monospace';
  ctx.fillText(`SECTOR ${state.sysIndex+1} — ${sys.name.toUpperCase()}  (${sys.star.name})`,14,38);
  ctx.font='12px monospace';
  ctx.fillStyle='#ffd27f';
  ctx.fillText(`¤ ${state.credits}`,14,55);
  ctx.fillStyle='#8fb0d8';
  ctx.fillText(`DISCOVERIES: ${state.totalDiscovered}`,14,70);
  const bx=14, by=78, bw=150, bh=7;
  ctx.fillStyle='rgba(255,255,255,0.10)';
  ctx.fillRect(bx,by,bw,bh); ctx.fillRect(bx,by+13,bw,bh); ctx.fillRect(bx,by+26,bw,bh);
  const hpPct=state.hull/100;
  ctx.fillStyle=hpPct>0.5?'#5ad47f':'#ff6b5a';
  ctx.fillRect(bx,by,bw*hpPct,bh);
  ctx.fillStyle='#4fd0ff';
  ctx.fillRect(bx,by+13,bw*(state.energy/100),bh);
  if(state.shieldMax>0){
    ctx.fillStyle='#6a9fff';
    ctx.fillRect(bx,by+26,bw*(state.shield/state.shieldMax),bh);
  }
  ctx.font='10px monospace';
  ctx.fillStyle='#cfe0f5';
  ctx.fillText('HULL',bx+bw+5,by+6);
  ctx.fillText('NRG',bx+bw+5,by+19);
  if(state.shieldMax>0) ctx.fillText('SHLD',bx+bw+5,by+32);
  ctx.font='11px monospace';
  ctx.fillStyle='#6f90b8';
  ctx.fillText(`ENG ${state.upgrades.engine} · LAS ${state.upgrades.laser} · SHD ${state.upgrades.shield}`,14,126);
  ctx.textAlign='right';
  ctx.fillStyle='rgba(150,190,240,0.6)';
  ctx.fillText(Math.round(state.fps)+' fps',W-12,H-10);
  ctx.textAlign='left';
  if(state.warping){
    const pr=state.warpT/1.1;
    ctx.fillStyle='rgba(255,255,255,0.08)';
    ctx.fillRect(W/2-80,H-46,160,10);
    ctx.fillStyle='#9be7ff';
    ctx.fillRect(W/2-78,H-44,156*pr,6);
    ctx.fillStyle='#cfeaff';
    ctx.font='11px monospace';
    ctx.textAlign='center';
    ctx.fillText('WARP CHARGING',W/2,H-52);
    ctx.textAlign='left';
  }
  if(state.auto){
    const label = state.auto.type==='station' ? 'STATION' : 'PLANET '+sys.planets[state.auto.idx].name;
    ctx.fillStyle='#8affd2';
    ctx.font='bold 12px monospace';
    ctx.textAlign='center';
    ctx.fillText('🤖 AUTOPILOT → '+label+(state.auto.autoLand?' (AUTO-LAND)':''),W/2,H-70);
    ctx.textAlign='left';
  }
  let nearP=null, nearD=1e9;
  for(const p of sys.planets){
    if(p.type==='gas') continue;
    const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
    const d=hypot(ship.x-px,ship.y-py)-p.radius;
    if(d<nearD){ nearD=d; nearP=p; }
  }
  if(nearP && nearD<280 && !state.landing){
    const ok=hypot(ship.vx,ship.vy)<240;
    ctx.font='bold 13px monospace';
    ctx.textAlign='center';
    const pulse=0.6+0.4*Math.sin(time*5);
    ctx.fillStyle=ok?`rgba(138,255,210,${pulse})`:'rgba(255,160,120,0.9)';
    ctx.fillText(ok?`🛬 PRESS LAND — ${nearP.name}`:'SLOW DOWN TO LAND',W/2,H-100);
    ctx.textAlign='left';
  }
  let my=H-66;
  for(let i=msgs.length-1;i>=0;i--){
    const m=msgs[i];
    const alpha=clamp(1-m.t/m.life,0,1)*clamp(m.t*4,0,1);
    ctx.globalAlpha=alpha;
    ctx.font='13px monospace';
    ctx.fillStyle=m.color;
    ctx.fillText(m.text,14,my);
    my-=19;
  }
  ctx.globalAlpha=1;
  if(state.started && time<7){
    ctx.globalAlpha=clamp(7-time,0,1);
    ctx.font='12px monospace';
    ctx.fillStyle='#bcd8ff';
    ctx.fillText('← drag anywhere to fly   ·   🛬 land   ·   🤖 autopilot → nearest planet',14,H-44);
    ctx.globalAlpha=1;
  }
  ctx.restore();
}
function renderSpace(){
  ctx.fillStyle='#020409';
  ctx.fillRect(0,0,W,H);
  drawLayer(L0,0.014,1.05);
  drawBand();
  drawLayer(L1,0.045,1.12);
  drawLayer(L2,0.10,1);
  const shx=state.shake?rand(-state.shake,state.shake):0;
  const shy=state.shake?rand(-state.shake,state.shake):0;
  ctx.save();
  ctx.translate(W/2+shx,H/2+shy);
  ctx.scale(ZOOM,ZOOM);
  ctx.translate(-cam.x,-cam.y);
  drawSun();
  ctx.strokeStyle='rgba(255,255,255,0.05)'; ctx.lineWidth=1;
  for(const p of sys.planets){
    ctx.beginPath(); ctx.arc(0,0,p.orbitR,0,TAU); ctx.stroke();
  }
  ctx.strokeStyle='rgba(255,255,255,0.03)';
  ctx.beginPath(); ctx.arc(0,0,sys.beltR,0,TAU); ctx.stroke();
  drawStation();
  drawWormhole();
  for(const p of sys.planets){
    const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
    if(Math.abs(px-cam.x)>W/ZOOM+240||Math.abs(py-cam.y)>H/ZOOM+240) continue;
    ctx.globalCompositeOperation='lighter';
    ctx.globalAlpha=0.5;
    const gs=p.radius*4.6;
    ctx.drawImage(p.glow,px-gs/2,py-gs/2,gs,gs);
    ctx.globalAlpha=1;
    ctx.globalCompositeOperation='source-over';
    if(p.ring){
      ctx.save();
      ctx.translate(px,py);
      ctx.rotate(p.ring.tilt+time*0.02);
      ctx.scale(1,0.34);
      const [rr,rg,rb]=hsl(p.hue+30,0.5,0.6);
      ctx.strokeStyle=`rgba(${rr},${rg},${rb},0.4)`; ctx.lineWidth=5;
      ctx.beginPath(); ctx.arc(0,0,p.ring.outer,0,TAU); ctx.stroke();
      ctx.strokeStyle=`rgba(${rr},${rg},${rb},0.25)`; ctx.lineWidth=2.5;
      ctx.beginPath(); ctx.arc(0,0,p.ring.inner,0,TAU); ctx.stroke();
      ctx.restore();
    }
    if(p.moon){
      const mx=px+Math.cos(p.moon.angle)*p.moon.dist, my=py+Math.sin(p.moon.angle)*p.moon.dist;
      ctx.fillStyle='#9a9a9a';
      ctx.beginPath(); ctx.arc(mx,my,p.moon.rad,0,TAU); ctx.fill();
      ctx.fillStyle='rgba(0,0,0,0.4)';
      ctx.beginPath(); ctx.arc(mx-p.moon.rad*0.3,my-p.moon.rad*0.3,p.moon.rad*0.65,0,TAU); ctx.fill();
    }
    const d=p.radius*2.2;
    ctx.drawImage(p.tex,px-d/2,py-d/2,d,d);
    if(p.clouds){
      ctx.save();
      ctx.translate(px,py);
      ctx.rotate(time*(p.type==='gas'?0.05:0.025)+p.seed);
      ctx.globalAlpha=0.55;
      ctx.drawImage(p.clouds,-d/2,-d/2,d,d);
      ctx.globalAlpha=1;
      ctx.restore();
    }
    ctx.strokeStyle='rgba(255,255,255,0.20)'; ctx.lineWidth=2;
    ctx.beginPath(); ctx.arc(px,py,p.radius,Math.PI*1.05,Math.PI*1.6); ctx.stroke();
    if((p.discovered||state.scanT>0) && hypot(px-cam.x,py-cam.y)<1700){
      ctx.font='14px monospace';
      ctx.textAlign='center';
      ctx.fillStyle=p.discovered?'rgba(210,235,255,0.9)':'rgba(160,190,230,0.6)';
      ctx.fillText((p.discovered?'':'? ')+`${sys.name} ${p.name}`,px,py-p.radius*1.15-6);
      if(p.discovered){
        ctx.fillStyle='rgba(150,220,255,0.75)';
        ctx.font='11px monospace';
        ctx.fillText(TRAIT_NAMES[p.trait],px,py-p.radius*1.15+8);
        ctx.font='14px monospace';
      }
      ctx.textAlign='left';
    }
  }
  for(const a of sys.asteroids){
    if(Math.abs(a.x-cam.x)>W/ZOOM+140||Math.abs(a.y-cam.y)>H/ZOOM+140) continue;
    ctx.save();
    ctx.translate(a.x,a.y);
    ctx.rotate(a.spin);
    const s=a.rad*2.5;
    ctx.drawImage(a.spr,-s/2,-s/2,s,s);
    ctx.restore();
  }
  for(const cr of sys.crystals){
    const cx=Math.cos(cr.a)*cr.r, cy=Math.sin(cr.a)*cr.r;
    if(Math.abs(cx-cam.x)>W/ZOOM+70||Math.abs(cy-cam.y)>H/ZOOM+70) continue;
    const bob=Math.sin(time*3+cr.phase)*3;
    ctx.globalCompositeOperation='lighter';
    ctx.globalAlpha=0.75;
    ctx.drawImage(GLOW_G,cx-22,cy-22+bob,44,44);
    ctx.globalAlpha=1;
    ctx.globalCompositeOperation='source-over';
    ctx.drawImage(CRYSTAL_SPRITE,cx-14,cy-14+bob);
  }
  for(const d of sys.drones){
    ctx.save();
    ctx.translate(d.x,d.y);
    ctx.rotate(d.a+Math.PI/2);
    ctx.globalCompositeOperation='lighter';
    ctx.globalAlpha=0.5;
    ctx.drawImage(GLOW_O,-24,-24,48,48);
    ctx.globalAlpha=1;
    ctx.globalCompositeOperation='source-over';
    ctx.fillStyle = d.hitT>0 ? '#ffffff' : '#5a1a20';
    ctx.beginPath(); ctx.moveTo(0,-11); ctx.lineTo(9,9); ctx.lineTo(0,4); ctx.lineTo(-9,9); ctx.closePath(); ctx.fill();
    ctx.strokeStyle='#ff6a4a'; ctx.lineWidth=1.5; ctx.stroke();
    ctx.fillStyle='#ff4a3c';
    ctx.beginPath(); ctx.arc(0,0,3,0,TAU); ctx.fill();
    ctx.restore();
  }
  ctx.globalCompositeOperation='lighter';
  for(const b of bullets){
    ctx.strokeStyle='rgba(120,220,255,0.9)'; ctx.lineWidth=2.5;
    ctx.beginPath(); ctx.moveTo(b.px,b.py); ctx.lineTo(b.x,b.y); ctx.stroke();
    ctx.drawImage(GLOW_C,b.x-10,b.y-10,20,20);
  }
  for(const b of plasma){
    ctx.strokeStyle='rgba(255,90,70,0.9)'; ctx.lineWidth=2.5;
    ctx.beginPath(); ctx.moveTo(b.x-b.vx*0.02,b.y-b.vy*0.02); ctx.lineTo(b.x,b.y); ctx.stroke();
    ctx.drawImage(GLOW_O,b.x-10,b.y-10,20,20);
  }
  ctx.globalCompositeOperation='source-over';
  if(state.scanT>0){
    ctx.strokeStyle=`rgba(100,200,255,${0.5*state.scanT/4.5})`; ctx.lineWidth=2;
    ctx.beginPath(); ctx.arc(ship.x,ship.y,state.scanR,0,TAU); ctx.stroke();
  }
  for(const p of parts){
    const a=1-p.t/p.max;
    ctx.globalCompositeOperation=p.add?'lighter':'source-over';
    ctx.globalAlpha=clamp(a,0,1);
    ctx.fillStyle=p.color;
    ctx.fillRect(p.x-p.size/2,p.y-p.size/2,p.size,p.size);
  }
  ctx.globalAlpha=1;
  ctx.globalCompositeOperation='source-over';
  for(const f of floats){
    ctx.globalAlpha=clamp(1-f.t/f.life,0,1);
    ctx.font='bold 12px monospace';
    ctx.textAlign='center';
    ctx.fillStyle=f.color;
    ctx.fillText(f.text,f.x,f.y);
    ctx.textAlign='left';
  }
  ctx.globalAlpha=1;
  if(state.warping){
    ctx.strokeStyle='rgba(155,231,255,0.85)'; ctx.lineWidth=2.5;
    ctx.beginPath(); ctx.arc(ship.x,ship.y,56,0,TAU); ctx.stroke();
    ctx.strokeStyle='rgba(155,231,255,0.35)';
    ctx.beginPath(); ctx.arc(ship.x,ship.y,56+Math.sin(time*10)*4,0,TAU); ctx.stroke();
  }
  if(!state.trans){
    const blink=state.invT>0 && Math.floor(time*10)%2===0;
    const fl=(26+hypot(ship.vx,ship.vy)*0.05)*(state.landing?1.4:1);
    drawShipAt(ship.x,ship.y,ship.a+Math.PI/2,1.55,ship.thrusting,blink,ship.turn,fl);
  }
  if(state.landing){
    const L=state.landing, p=L.p;
    const pr=clamp(L.t/1.8,0,1);
    const px=Math.cos(p.angle)*p.orbitR, py=Math.sin(p.angle)*p.orbitR;
    const d=p.radius*2.2*(1+pr*11);
    ctx.save();
    ctx.translate(px,py);
    ctx.rotate(pr*2.4);
    ctx.drawImage(p.tex,-d/2,-d/2,d,d);
    ctx.restore();
  }
  ctx.restore();
  ctx.drawImage(VIGNETTE,0,0,W,H);
  if(state.trans){
    const c=state.trans.color;
    const ph=state.trans.phase, t=state.trans.t;
    const a=ph==='out'?clamp(t/0.45,0,1):clamp(1-t/0.7,0,1);
    ctx.fillStyle=`rgba(${c.r},${c.g},${c.b},${a})`;
    ctx.fillRect(0,0,W,H);
    if(ph==='out'&&a>0.5){
      ctx.fillStyle=`rgba(255,255,255,${(a-0.5)*1.6})`;
      ctx.fillRect(0,0,W,H);
    }
  }
  if(state.landing){
    const p=state.landing.p;
    const pr=clamp(state.landing.t/1.8,0,1);
    const [r,g,b]=hsl(p.hue,p.sat,0.6);
    ctx.fillStyle=`rgba(${r},${g},${b},${pr*0.55})`;
    ctx.fillRect(0,0,W,H);
  }
  if(joy.active){
    ctx.globalAlpha=0.25;
    ctx.strokeStyle='#9fd8ff'; ctx.lineWidth=2;
    ctx.beginPath(); ctx.arc(joy.bx,joy.by,52,0,TAU); ctx.stroke();
    ctx.globalAlpha=0.5;
    ctx.fillStyle='#9fd8ff';
    ctx.beginPath(); ctx.arc(joy.bx+joy.dx,joy.by+joy.dy,24,0,TAU); ctx.fill();
    ctx.globalAlpha=1;
  }
  if(state.noHud) return; /* the cover maker's clean frame */
  if(state.mode==='space'||state.mode==='landing') drawMinimap();
  drawHUD();
}

/* ============================== RENDER: 3D SURFACE ============================== */
function renderSurface(){
  const p=surf.planet, pal=surfacePalette(p.type);
  const horizon=surfH();
  const sky=ctx.createLinearGradient(0,0,0,horizon+30);
  sky.addColorStop(0,pal.sky1); sky.addColorStop(0.6,pal.sky2); sky.addColorStop(1,pal.sky3);
  ctx.fillStyle=sky; ctx.fillRect(0,0,W,horizon+30);
  for(const s of surf.stars){
    ctx.globalAlpha=s.a*(0.6+0.4*Math.sin(time*2+s.x*10));
    ctx.fillStyle='#ffffff';
    ctx.fillRect(s.x*W,s.y*H,1.5,1.5);
  }
  ctx.globalAlpha=1;
  // AURORA on ice worlds
  if(surf.specials.blizzard){
    ctx.save();
    ctx.globalAlpha=0.3+0.2*Math.sin(time*0.9);
    for(let i=0;i<5;i++){
      const y=30+i*18+Math.sin(time+i)*8;
      const gr=ctx.createLinearGradient(0,y-30,0,y+30);
      gr.addColorStop(0,'rgba(90,255,170,0)');
      gr.addColorStop(0.5,`rgba(${i%2?90:140},${i%2?255:220},${i%2?170:255},0.5)`);
      gr.addColorStop(1,'rgba(90,255,170,0)');
      ctx.fillStyle=gr;
      ctx.beginPath();
      ctx.moveTo(0,horizon);
      for(let x=0;x<=W;x+=12) ctx.lineTo(x,y+Math.sin(x*0.02+time*2+i*2)*22);
      ctx.lineTo(W,horizon);
      ctx.closePath(); ctx.fill();
    }
    ctx.restore();
  }
  const [sr,sg,sb]=sys.star.rgb;
  const sxSun=W*0.7, sySun=H*0.14;
  ctx.globalCompositeOperation='lighter';
  const sunG=glowSprite(sr,sg,sb,128);
  ctx.globalAlpha=0.9;
  ctx.drawImage(sunG,sxSun-80,sySun-80,160,160);
  ctx.globalAlpha=1;
  ctx.globalCompositeOperation='source-over';
  ctx.fillStyle=`rgb(${sr},${sg},${sb})`;
  ctx.beginPath(); ctx.arc(sxSun,sySun,24,0,TAU); ctx.fill();
  ctx.globalAlpha=0.5;
  for(let i=0;i<3;i++){
    const cw=CLOUDS[i];
    const cx=((surf.z*0.5 + surf.t*(4+i*3)) % (W+cw.width))-cw.width;
    ctx.drawImage(cw,cx,H*0.08+i*36);
  }
  ctx.globalAlpha=1;
  if(surf.specials.blizzard){
    ctx.strokeStyle='rgba(255,255,255,0.18)'; ctx.lineWidth=1.5;
    for(let i=0;i<9;i++){
      const bx=((time*(300+i*40)+i*137)%(W+120))-60;
      const by=((i*53)+time*70)%H;
      ctx.beginPath(); ctx.moveTo(bx,by); ctx.lineTo(bx-44,by+15); ctx.stroke();
    }
  }
  if(surf.specials.rain){
    ctx.strokeStyle='rgba(140,190,255,0.22)'; ctx.lineWidth=1.5;
    for(let i=0;i<30;i++){
      const bx=((i*97)+time*120)%(W+80)-40;
      const by=((i*67)+time*520)%(H*0.6);
      ctx.beginPath(); ctx.moveTo(bx,by); ctx.lineTo(bx-8,by+22); ctx.stroke();
    }
  }
  if(surf.specials.wind){
    ctx.strokeStyle='rgba(230,190,130,0.14)'; ctx.lineWidth=2;
    for(let i=0;i<7;i++){
      const bx=((time*(260+i*35)+i*97)%(W+120))-60;
      const by=horizon+((i*0.11*H)+time*40)%(H-horizon-40);
      ctx.beginPath(); ctx.moveTo(bx,by); ctx.lineTo(bx+90,by+4); ctx.stroke();
    }
  }
  if(p.type==='rocky'){
    ctx.globalCompositeOperation='lighter';
    for(let i=0;i<3;i++){
      const mx=((time*(600+i*220)+i*311)%(W+260))-130;
      const my=((i*0.16*H)+(time*(130+i*90))%(H*0.45));
      ctx.strokeStyle='rgba(255,190,120,0.5)'; ctx.lineWidth=2.5;
      ctx.beginPath(); ctx.moveTo(mx,my); ctx.lineTo(mx+52,my-30); ctx.stroke();
    }
    ctx.globalCompositeOperation='source-over';
  }
  ctx.beginPath();
  ctx.moveTo(0,horizon);
  for(let sx=0;sx<=W;sx+=14){
    const wx=surf.camX*0.5+sx;
    const h=fbm(wx*0.008, surf.seed+7,3)*H*0.16;
    ctx.lineTo(sx,horizon-h);
  }
  ctx.lineTo(W,horizon); ctx.lineTo(0,horizon); ctx.closePath();
  ctx.fillStyle=pal.far; ctx.fill();
  for(let y=Math.ceil(horizon);y<H;y+=2){
    const relZ=Math.max(1,(H-horizon)*SURF_K/(y-horizon));
    const wz=surf.z+relZ;
    const n=fbm(wz*0.05, surf.camX*0.02+surf.seed,2);
    let [r,g,b]=groundRGB(p.type,n);
    const fade=clamp(relZ/800,0,0.9);
    r=lerp(r,pal.haze[0],fade); g=lerp(g,pal.haze[1],fade); b=lerp(b,pal.haze[2],fade);
    const stripe=0.94+0.06*Math.sin(wz*0.3);
    ctx.fillStyle=`rgb(${r*stripe|0},${g*stripe|0},${b*stripe|0})`;
    ctx.fillRect(0,y,W,2);
  }
  const objs=[];
  for(const r of surf.rocks){
    const relZ=r.z-surf.z;
    if(relZ>6&&relZ<1200) objs.push({t:'rock',...r,relZ});
  }
  for(const cr of surf.crystals){
    if(cr.got) continue;
    const relZ=cr.z-surf.z;
    if(relZ>6&&relZ<1200) objs.push({t:'cry',...cr,relZ});
  }
  for(const g of surf.specials.geysers){ const relZ=g.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'gey',...g,relZ}); }
  for(const r of surf.specials.relics){ if(r.got) continue; const relZ=r.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'rel',...r,relZ}); }
  for(const d of surf.specials.deposits){ if(d.got) continue; const relZ=d.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'dep',...d,relZ}); }
  if(surf.specials.loot && !surf.specials.loot.got){
    const relZ=surf.specials.loot.z-surf.z;
    if(relZ>6&&relZ<1200) objs.push({t:'loot',...surf.specials.loot,relZ});
  }
  for(const o of (surf.specials.trees||[])){ const relZ=o.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'tree',...o,relZ}); }
  for(const o of (surf.specials.flowers||[])){ const relZ=o.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'flower',...o,relZ}); }
  for(const o of (surf.specials.cacti||[])){ const relZ=o.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'cactus',...o,relZ}); }
  for(const o of (surf.specials.spires||[])){ const relZ=o.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'spire',...o,relZ}); }
  for(const o of (surf.specials.cracks||[])){ const relZ=o.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'crack',...o,relZ}); }
  for(const o of (surf.specials.monoliths||[])){ const relZ=o.z-surf.z; if(relZ>6&&relZ<1200) objs.push({t:'monolith',...o,relZ}); }
  const padRel=surf.padZ-surf.z;
  if(padRel>6&&padRel<1200) objs.push({t:'pad',relZ:padRel});
  objs.sort((a,b)=>b.relZ-a.relZ);
  for(const o of objs){
    const k=SURF_K/o.relZ;
    const sx=W/2+(o.x-surf.camX)*k*1.2;
    const sy=horizon+(H-horizon)*k;
    if(o.t==='rock'){
      const w=15*o.s*k, h=o.h*k;
      const gr=ctx.createLinearGradient(sx-w,0,sx+w,0);
      gr.addColorStop(0,'#6a6258'); gr.addColorStop(1,'#241f1a');
      ctx.fillStyle=gr;
      ctx.beginPath();
      ctx.moveTo(sx-w,sy);
      ctx.lineTo(sx-w*0.35,sy-h);
      ctx.lineTo(sx+w*0.55,sy-h*0.75);
      ctx.lineTo(sx+w,sy);
      ctx.closePath(); ctx.fill();
      ctx.strokeStyle='rgba(0,0,0,0.4)'; ctx.lineWidth=1; ctx.stroke();
    } else if(o.t==='cry'){
      const y=sy-o.alt*k;
      const bob=Math.sin(time*3+o.x)*3*k*0.2;
      const gs2=28*k;
      ctx.globalCompositeOperation='lighter';
      ctx.globalAlpha=0.75;
      ctx.drawImage(GLOW_G,sx-gs2/2,y-gs2/2+bob,gs2,gs2);
      ctx.globalAlpha=1;
      ctx.globalCompositeOperation='source-over';
      ctx.drawImage(CRYSTAL_SPRITE,sx-13*k,y-13*k+bob,26*k,26*k);
    } else if(o.t==='gey'){
      const erup=(Math.sin(time*1.8+o.phase)+1)/2;
      const gh=(40+120*erup)*k, gw=16*k;
      ctx.globalCompositeOperation='lighter';
      const gg=ctx.createLinearGradient(0,sy,0,sy-gh);
      gg.addColorStop(0,'rgba(255,140,30,0.85)');
      gg.addColorStop(0.5,'rgba(255,80,10,0.4)');
      gg.addColorStop(1,'rgba(255,60,10,0)');
      ctx.fillStyle=gg;
      ctx.beginPath(); ctx.moveTo(sx-gw,sy); ctx.quadraticCurveTo(sx,sy-gh*1.1,sx+gw,sy); ctx.closePath(); ctx.fill();
      ctx.drawImage(GLOW_O,sx-14*k,sy-14*k,28*k,28*k);
      ctx.globalCompositeOperation='source-over';
    } else if(o.t==='rel'){
      const ph=26*k;
      ctx.fillStyle='#8a8278';
      ctx.fillRect(sx-11*k,sy-ph,5*k,ph);
      ctx.fillRect(sx+6*k,sy-ph,5*k,ph);
      ctx.fillStyle='rgba(0,0,0,0.25)';
      ctx.fillRect(sx-11*k,sy-ph,5*k,ph*0.3);
      ctx.globalCompositeOperation='lighter';
      ctx.drawImage(GLOW_G,sx-10*k,sy-ph-10*k,20*k,20*k);
      ctx.globalCompositeOperation='source-over';
    } else if(o.t==='dep'){
      ctx.fillStyle='#5a4a38';
      ctx.beginPath(); ctx.ellipse(sx,sy,22*k,8*k,0,0,TAU); ctx.fill();
      for(let i=0;i<3;i++){
        const ox2=(i-1)*10*k;
        ctx.drawImage(CRYSTAL_SPRITE,sx+ox2-8*k,sy-16*k,16*k,16*k);
      }
      ctx.globalCompositeOperation='lighter';
      ctx.drawImage(GLOW_G,sx-14*k,sy-14*k,28*k,28*k);
      ctx.globalCompositeOperation='source-over';
    } else if(o.t==='loot'){
      ctx.fillStyle='#2c3038';
      ctx.beginPath(); ctx.moveTo(sx-26*k,sy); ctx.lineTo(sx-6*k,sy-22*k); ctx.lineTo(sx+26*k,sy); ctx.closePath(); ctx.fill();
      ctx.strokeStyle='#5a6270'; ctx.lineWidth=1.5; ctx.stroke();
      const bl=0.5+0.5*Math.sin(time*5);
      ctx.fillStyle=`rgba(255,70,70,${bl})`;
      ctx.beginPath(); ctx.arc(sx,sy-8*k,3*k+1,0,TAU); ctx.fill();
      if(k>0.5){
        ctx.fillStyle='rgba(255,180,120,0.9)';
        ctx.font=`bold ${Math.max(9,13*k)}px monospace`;
        ctx.textAlign='center';
        ctx.fillText('LOOT',sx,sy-30*k);
        ctx.textAlign='left';
      }
    } else if(o.t==='tree'){
      const th=34*o.s*k, tw=5*o.s*k;
      ctx.fillStyle='#5d4026';
      ctx.fillRect(sx-tw/2,sy-th,tw,th);
      ctx.fillStyle='#2f6b34';
      ctx.beginPath(); ctx.arc(sx,sy-th-6,16*o.s*k,0,TAU); ctx.fill();
      ctx.fillStyle='#3f7d3a';
      ctx.beginPath(); ctx.arc(sx-5*k,sy-th-8,8*o.s*k,0,TAU); ctx.fill();
    } else if(o.t==='flower'){
      ctx.strokeStyle='#3f7d3a'; ctx.lineWidth=1.5;
      ctx.beginPath(); ctx.moveTo(sx,sy); ctx.lineTo(sx,sy-10*k); ctx.stroke();
      ctx.fillStyle=o.c||'#ff7ab8';
      ctx.beginPath(); ctx.arc(sx,sy-11*k,4*k,0,TAU); ctx.fill();
      ctx.fillStyle='#ffe066';
      ctx.beginPath(); ctx.arc(sx,sy-11*k,1.8*k,0,TAU); ctx.fill();
    } else if(o.t==='cactus'){
      const cw2=12*o.s*k, ch2=30*o.s*k;
      ctx.fillStyle='#3f9a4a';
      ctx.fillRect(sx-cw2/2,sy-ch2,cw2,ch2);
      ctx.fillRect(sx-cw2/2-5*k,sy-ch2+6*k,5*k,10*k);
      ctx.fillRect(sx+cw2/2,sy-ch2+8*k,5*k,8*k);
    } else if(o.t==='spire'){
      const sh2=40*o.s*k, sw2=12*o.s*k;
      const sg2=ctx.createLinearGradient(sx-sw2,0,sx+sw2,0);
      sg2.addColorStop(0,'#9fc0da'); sg2.addColorStop(1,'#cfe4f5');
      ctx.fillStyle=sg2;
      ctx.beginPath();
      ctx.moveTo(sx,sy-sh2);
      ctx.lineTo(sx+sw2/2,sy);
      ctx.lineTo(sx-sw2/2,sy);
      ctx.closePath(); ctx.fill();
    } else if(o.t==='crack'){
      ctx.globalCompositeOperation='lighter';
      ctx.strokeStyle='rgba(255,120,30,0.9)'; ctx.lineWidth=4*k;
      ctx.beginPath();
      ctx.moveTo(sx,sy);
      ctx.lineTo(sx+20*k,sy-6*k);
      ctx.lineTo(sx+36*k,sy+4*k);
      ctx.stroke();
      ctx.drawImage(GLOW_O,sx-10*k,sy-10*k,20*k,20*k);
      ctx.globalCompositeOperation='source-over';
    } else if(o.t==='monolith'){
      const mw2=14*o.s*k, mh2=44*o.s*k;
      const mg2=ctx.createLinearGradient(sx-mw2,0,sx+mw2,0);
      mg2.addColorStop(0,'#6a6258'); mg2.addColorStop(0.5,'#8d8478'); mg2.addColorStop(1,'#241f1a');
      ctx.fillStyle=mg2;
      ctx.fillRect(sx-mw2/2,sy-mh2,mw2,mh2);
      ctx.fillStyle='rgba(0,0,0,0.3)';
      ctx.fillRect(sx-mw2/2,sy-mh2,mw2/2,mh2);
    } else {
      ctx.fillStyle='rgba(40,50,70,0.9)';
      ctx.beginPath(); ctx.ellipse(sx,sy,72*k*1.2,11*k,0,0,TAU); ctx.fill();
      ctx.strokeStyle='#8fd8ff'; ctx.lineWidth=2; ctx.stroke();
      ctx.fillStyle='#8fd8ff';
      ctx.font=`bold ${Math.max(9,15*k)}px monospace`;
      ctx.textAlign='center';
      ctx.fillText('H',sx,sy-17*k);
      ctx.textAlign='left';
    }
  }
  drawShip3D();
  for(const f of floats){
    ctx.globalAlpha=clamp(1-f.t/f.life,0,1);
    ctx.font='bold 12px monospace';
    ctx.textAlign='center';
    ctx.fillStyle=f.color;
    ctx.fillText(f.text,f.x,f.y);
    ctx.textAlign='left';
  }
  ctx.globalAlpha=1;
  ctx.save();
  ctx.textAlign='left';
  ctx.fillStyle='#dff0ff';
  ctx.font='bold 14px monospace';
  ctx.fillText(`3D SURFACE — ${sys.name} ${p.name.toUpperCase()}`,14,22);
  ctx.font='12px monospace';
  ctx.fillStyle='#9fd8ff';
  ctx.fillText(`SPD ${Math.round(surf.speed*3.6)} km/h`,14,40);
  ctx.fillStyle='#ffd27f';
  ctx.fillText(`¤ ${state.credits}`,14,56);
  ctx.fillStyle='#8affd2';
  ctx.fillText(`⛏ CRYSTALS LEFT: ${surf.crystals.filter(c=>!c.got).length}`,14,72);
  ctx.fillStyle='rgba(255,255,255,0.10)';
  ctx.fillRect(14,80,130,7);
  ctx.fillStyle='#4fd0ff';
  ctx.fillRect(14,80,130*(state.energy/100),7);
  ctx.fillStyle='#c792ff';
  ctx.font='bold 12px monospace';
  ctx.fillText(TRAIT_NAMES[p.trait],14,104);
  const evName=surfaceEventName(p);
  if(evName){
    ctx.fillStyle='#ffd27f';
    ctx.fillText(evName,14,120);
  }
  const pd=Math.max(0,surf.padZ-surf.z);
  ctx.textAlign='center';
  ctx.fillStyle='rgba(143,216,255,0.9)';
  ctx.font='bold 12px monospace';
  const dirArrow = surf.camX>45?'← ':(surf.camX<-45?'→ ':'↓ ');
  ctx.fillText(`${dirArrow} PAD ${Math.round(pd)}m`,W/2,H-40);
  ctx.textAlign='left';
  let my=H-64;
  for(let i=msgs.length-1;i>=0;i--){
    const m=msgs[i];
    const alpha=clamp(1-m.t/m.life,0,1)*clamp(m.t*4,0,1);
    ctx.globalAlpha=alpha;
    ctx.font='13px monospace';
    ctx.fillStyle=m.color;
    ctx.fillText(m.text,14,my);
    my-=19;
  }
  ctx.globalAlpha=1;
  ctx.restore();
  if(joy.active){
    ctx.globalAlpha=0.25;
    ctx.strokeStyle='#9fd8ff'; ctx.lineWidth=2;
    ctx.beginPath(); ctx.arc(joy.bx,joy.by,52,0,TAU); ctx.stroke();
    ctx.globalAlpha=0.5;
    ctx.fillStyle='#9fd8ff';
    ctx.beginPath(); ctx.arc(joy.bx+joy.dx,joy.by+joy.dy,24,0,TAU); ctx.fill();
    ctx.globalAlpha=1;
  }
}

/* ============================== REC INDICATOR ============================== */
function drawRecIndicator(){
  if(recTimer<=0) return;
  const x=W/2, y=26;
  ctx.fillStyle='rgba(255,60,60,0.9)';
  ctx.beginPath(); ctx.arc(x-46,y,5,0,TAU); ctx.fill();
  ctx.fillStyle='#ffd0d0';
  ctx.font='bold 12px monospace';
  ctx.textAlign='left';
  ctx.fillText('REC '+recTimer.toFixed(1)+'s',x-34,y+4);
  ctx.textAlign='left';
}

/* ============================== VIGNETTE ============================== */
let VIGNETTE;
function makeVignette(){
  const c=document.createElement('canvas'); c.width=c.height=512;
  const x=c.getContext('2d');
  const g=x.createRadialGradient(256,256,150,256,256,370);
  g.addColorStop(0,'rgba(0,0,5,0)');
  g.addColorStop(1,'rgba(0,0,8,0.62)');
  x.fillStyle=g; x.fillRect(0,0,512,512);
  VIGNETTE=c;
}

/* ============================== LOOP ============================== */
function loop(now){
  if(!window.__nebulaVisible){ if(engineGain&&engineGain.gain)engineGain.gain.value=0; requestAnimationFrame(loop); return; }
  requestAnimationFrame(loop);
  const dt=Math.min(0.05,(now-last)/1000)||0.016;
  last=now;
  updateRecorder(dt);
  if(!state.paused){
    time+=dt;
    if(state.started){
      if(state.shop){
        updateParticles(dt);
      } else if(state.mode==='space'){
        updateSpace(dt);
      } else if(state.mode==='landing'){
        updateLanding(dt);
      } else {
        updateSurface(dt);
      }
    } else {
      for(const p of sys.planets){ p.angle+=p.angVel*dt*0.4; if(p.moon) p.moon.angle+=p.moon.vel*dt*0.4; }
      for(const a of sys.asteroids){ a.angle+=a.angVel*dt*0.4; a.spin+=a.spinVel*dt*0.4; }
      updateParticles(dt); updateFloats(dt);
    }
    if(state.mode==='space'||state.mode==='landing'){
      cam.x=lerp(cam.x,ship.x,Math.min(1,dt*5));
      cam.y=lerp(cam.y,ship.y,Math.min(1,dt*5));
    }
  }
  if(state.mode==='surface') renderSurface(); else renderSpace();
  drawRecIndicator();
  if(state.paused){
    ctx.fillStyle='rgba(0,0,10,0.55)';
    ctx.fillRect(0,0,W,H);
    ctx.fillStyle='#fff';
    ctx.font='bold 22px monospace';
    ctx.textAlign='center';
    ctx.fillText('PAUSED',W/2,H/2);
    ctx.textAlign='left';
  }
}

/* ============================== BOOT ============================== */
function launch(){
  document.getElementById('intro').classList.add('hidden');
  state.started=true;
  initAudio();
  try{ document.documentElement.requestFullscreen&&document.documentElement.requestFullscreen(); }catch(e){}
  wakeLock();
  msg('Welcome aboard, pilot','#7fdbff');
  playSound('dock');
  save();
}
document.getElementById('launch').addEventListener('pointerdown',e=>{ e.preventDefault(); launch(); });
document.getElementById('intro').addEventListener('pointerdown',e=>{ if(e.target.id==='intro') launch(); });

let wl=null;
async function wakeLock(){
  try{ if('wakeLock' in navigator) wl=await navigator.wakeLock.request('screen'); }catch(e){}
}
document.addEventListener('visibilitychange',()=>{
  if(document.hidden){
    state.paused=true;
    if(wl) try{ wl.release(); }catch(e){}
  } else {
    state.paused=false;
    last=performance.now();
    if(AC&&AC.state==='suspended') AC.resume();
    if(state.started) wakeLock();
  }
});

loadSave();
state.shieldMax=state.upgrades.shield*50;
state.shield=state.shieldMax;
ASTEROID_SPRITES=[64,80,96,112,128,144].map(s=>makeAsteroid(s));
CRYSTAL_SPRITE=makeCrystalSprite();
CLOUDS=[makeCloud(),makeCloud(),makeCloud()];
makeVignette();
buildL0();
state.galaxy={name:pick(GALAXY_NAMES),hue:rand(0,360)};
regenSky(state.galaxy.hue);
genSystem();
placeShipNearStation();
cam.x=ship.x; cam.y=ship.y;
updateModeButtons();
msg('NEBULA VOYAGER — orbit map online','#9fe8ff');
window.__nebulaVisible=!document.getElementById('nebulaRoot').classList.contains('hidden');
window.__nebulaPeek=()=>({sys,ship,state,cam,bullets,plasma}); /* read by the cover maker */
window.__nebulaSetPaused=v=>{state.paused=v;if(v){input.boost=input.brake=input.fire=input.up=input.left=input.right=false;joy.active=false;joy.mag=0;}};
requestAnimationFrame(loop);

})();
