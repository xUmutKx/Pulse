/* Cold Files: each file has one stretch that is only its own, the dead person's last hour, told and played
   in a way that belongs to them. This is the stage they share, and the first five. */
(function(){
'use strict';
const PLAY={};window.PLAY=PLAY;
const rand=s=>()=>(s=(s*48271)%2147483647)/2147483647;
window.Stage={
 open(id,api){const def=PLAY[id],ov=api.ov,T=api.t;let raf=0,dead=false,timers=[];
  ov.innerHTML=`<div class="stage st-${id}"><div class="shead"><b>${T(def.t)}</b><button class="ib" data-a="close" aria-label="close">${Ic('x',24)}</button></div><div class="sbody"><canvas></canvas><div class="scap" hidden></div><div class="sbtns"></div><div class="scard"><p>${T(def.intro)}</p><button class="bt go">${api.T('Begin','Başla')}</button></div></div></div>`;ov.hidden=false;ov.dataset.kind='stage';
  const q=s=>ov.querySelector(s),cv=q('canvas'),x=cv.getContext('2d'),cap=q('.scap'),bar=q('.sbtns'),card=q('.scard');
  const G={cv,x,W:0,H:0,t:0,T,L:api.T,snd:api.snd,tone:api.tone,held:{},onTap:null,onDrag:null,auto:null,state:{},rand:rand(7),
   say(s,ms){cap.hidden=!s;cap.textContent=s?T(s):'';clearTimeout(G.sayT);if(s&&ms)G.sayT=setTimeout(()=>cap.hidden=true,ms)},
   after(ms,f){timers.push(setTimeout(()=>{if(!dead)f()},ms))},
   buttons(list){bar.innerHTML='';G.held={};for(const b of list){const e=document.createElement('button');e.className='sb '+(b.c||'');e.dataset.k=b.k;e.innerHTML=(b.i?Ic(b.i,28):'')+(b.n?`<span>${T(b.n)}</span>`:'');
      e.addEventListener('pointerdown',ev=>{ev.preventDefault();e.setPointerCapture(ev.pointerId);G.held[b.k]=1;b.down&&b.down()});const up=()=>{if(G.held[b.k]){G.held[b.k]=0;b.up&&b.up()}};e.addEventListener('pointerup',up);e.addEventListener('pointercancel',up);bar.append(e)}},
   done(){if(dead||G.won)return;G.won=1;G.buttons([]);G.say('');G.snd.win();api.win();card.hidden=false;card.innerHTML=`<p class="got">${T(def.out[0])}</p><button class="bt go" data-a="close">${api.T('Pinned. Back to the desk','İğnelendi. Masaya dön')}</button>`},
   stop(){dead=true;cancelAnimationFrame(raf);timers.forEach(clearTimeout);if(window.__play===G)window.__play=null}};
  const size=()=>{const r=cv.getBoundingClientRect(),k=Math.min(2,devicePixelRatio||1);if(!r.width)return;G.W=r.width;G.H=r.height;cv.width=r.width*k;cv.height=r.height*k;x.setTransform(k,0,0,k,0,0)};
  const at=e=>{const r=cv.getBoundingClientRect();return[e.clientX-r.left,e.clientY-r.top]};let down=false;
  cv.addEventListener('pointerdown',e=>{down=true;cv.setPointerCapture(e.pointerId);const p=at(e);G.onTap&&G.onTap(...p);G.onDrag&&G.onDrag(p[0],p[1],0)});
  cv.addEventListener('pointermove',e=>{if(down&&G.onDrag){const p=at(e);G.onDrag(p[0],p[1],1)}});
  const up=e=>{if(down){down=false;if(G.onDrag){const p=at(e);G.onDrag(p[0],p[1],2)}}};cv.addEventListener('pointerup',up);cv.addEventListener('pointercancel',up);
  card.querySelector('.bt').onclick=()=>{card.hidden=true;size();const frame=def.start(G);let last=performance.now();const loop=n=>{if(dead)return;const dt=Math.min(.05,(n-last)/1000);last=n;if(cv.getBoundingClientRect().width&&Math.abs(cv.getBoundingClientRect().width-G.W)>1)size();G.t+=dt;frame(dt);raf=requestAnimationFrame(loop)};raf=requestAnimationFrame(loop)};
  window.__play=G;return G}};
const circ=(x,a,b,r,f)=>{x.fillStyle=f;x.beginPath();x.arc(a,b,r,0,7);x.fill()};

// ------------------------------------------------ 1. the stairwell: ink, one small flame, very slow
PLAY.stairs={t:'21:12, the stairwell|21.12, merdiven',intro:'You are Nevzat Korur. The stair light is failing. Step down only while it shows you the step.|Nevzat Korur sensin. Merdiven ışığı tutukluk yapıyor. Yalnız basamağı gösterdiği an in.',
 out:['At 21:15, in the dark, a woman he knew said: “Mind the step, Nevzat.”|21.15’te karanlıkta, tanıdığı bir kadın sesi: “Basamağa dikkat Nevzat.”','play1'],
 start(G){const S=G.state;S.n=0;S.lit=0;S.next=.8;S.fall=0;const N=11,lines=['The accounts do not add up.|Hesap tutmuyor.','Quarter past nine, she said.|Dokuzu çeyrek geçe, dedi.','Six years she kept that book.|O defteri altı yıl tuttu.','Perhaps I counted wrong.|Belki ben yanlış saydım.','No. I counted twice.|Hayır. İki kere saydım.','The bulb was fine this morning.|Ampul sabah sağlamdı.','Elif wants me for lunch on Sunday.|Elif pazar yemeğe bekliyor.','Is somebody standing down there?|Aşağıda biri mi duruyor?','Something shines. Brass.|Bir şey parlıyor. Pirinç.','“Mind the step, Nevzat.”|“Basamağa dikkat Nevzat.”',''];
  const step=()=>{if(G.won)return;if(S.lit>0){S.n++;G.tone(70+Math.random()*20,.16,.14,'square');G.say(lines[S.n-1],2600);if(S.n>=N-1){S.end=1;G.buttons([]);G.after(1400,()=>{G.tone(46,.9,.25,'sine');G.after(1300,G.done)})}}else{S.fall=.5;S.n=Math.max(0,S.n-1);G.tone(120,.3,.12,'sawtooth',0,50);G.say('You miss your footing in the dark.|Karanlıkta ayağın boşa gidiyor.',1500)}};
  G.buttons([{k:'step',i:'down',n:'Step down|İn',down:step}]);G.auto=()=>S.lit>.25&&!S.end?{btn:'step'}:null;
  return dt=>{const{x,W,H}=G;S.next-=dt;S.lit-=dt;S.fall=Math.max(0,S.fall-dt);if(S.next<=0){S.lit=.9;S.next=1.5+G.rand()*.9;G.tone(3200,.03,.015,'square')}
   const on=S.lit>0,flick=on?(.75+.25*Math.sin(G.t*37)):0;x.fillStyle='#07060a';x.fillRect(0,0,W,H);
   const sw=W/6.2,sh=H/9,cam=S.n;x.save();x.translate(W*.32+(S.fall?Math.sin(G.t*60)*6:0),H*.46);
   for(let i=-3;i<8;i++){const k=cam+i;if(k<0||k>N)continue;const px=i*sw,py=i*sh;x.fillStyle=`rgba(${on?'214,203,178':'70,66,80'},${on?.92*flick:.16})`;x.fillRect(px,py+sh*.45,sw+2,H);x.strokeStyle='#17120c';x.lineWidth=3;x.strokeRect(px,py+sh*.45,sw+2,H);x.lineWidth=1;x.globalAlpha=.5;for(let j=0;j<9;j++){x.beginPath();x.moveTo(px+j*9,py+sh*.45+4);x.lineTo(px+j*9-14,py+sh*.45+26);x.stroke()}x.globalAlpha=1}
   x.strokeStyle=on?'#1b140c':'#2a2632';x.lineWidth=7;x.beginPath();x.moveTo(-sw*3,-sh*3-H*.12);x.lineTo(sw*7,sh*7-H*.12);x.stroke();
   // the old man, drawn in ink: slippers, cardigan, a hand on the rail
   const bx=sw*.5,by=sh*.45,bob=Math.sin(G.t*2)*1.5;x.strokeStyle='#120d08';x.lineWidth=2.5;const fill=c=>{x.fillStyle=on?c:'#24202c';x.fill();x.stroke()};
   x.beginPath();x.moveTo(bx-10,by-44);x.lineTo(bx-14,by-2);x.lineTo(bx-2,by-2);x.lineTo(bx+2,by-30);x.lineTo(bx+9,by-2);x.lineTo(bx+20,by-2);x.lineTo(bx+12,by-44);x.closePath();fill('#4a4438');
   x.beginPath();x.moveTo(bx-17,by-46);x.quadraticCurveTo(bx-20,by-96+bob,bx,by-98+bob);x.quadraticCurveTo(bx+22,by-92+bob,bx+17,by-46);x.closePath();fill('#2f5d50');
   x.beginPath();x.arc(bx+3,by-112+bob,15,0,7);fill('#d9a27a');x.beginPath();x.arc(bx+1,by-117+bob,15,3.3,6);fill('#cfc8bc');x.beginPath();x.moveTo(bx+8,by-82+bob);x.quadraticCurveTo(bx+30,by-70,bx+40,by-H*.12+40);x.stroke();
   if(on){x.strokeStyle='#120d08';x.lineWidth=1.5;x.beginPath();x.arc(bx+8,by-113+bob,4,0,7);x.arc(bx+18,by-113+bob,4,0,7);x.stroke()}
   if(S.n>=8){const gx=sw*2.6,gy=sh*2.9;x.fillStyle=on?'#0d0a10':'#0a090e';x.beginPath();x.ellipse(gx,gy-78,13,15,0,0,7);x.fill();x.fillRect(gx-20,gy-66,40,70);x.fillStyle=`rgba(240,196,80,${on?.9:.25+.2*Math.sin(G.t*3)})`;x.fillRect(gx-30,gy-32,12,16)}
   x.restore();
   const g=x.createRadialGradient(W*.42,H*.3,10,W*.42,H*.35,Math.max(W,H)*(on?.62:.2));g.addColorStop(0,on?`rgba(255,214,130,${.22*flick})`:'rgba(120,120,170,.08)');g.addColorStop(1,'rgba(0,0,0,.86)');x.fillStyle=g;x.fillRect(0,0,W,H);
   circ(x,W*.5,H*.08,9,on?`rgba(255,232,160,${flick})`:'#2a2830');x.strokeStyle='#555';x.lineWidth=2;x.beginPath();x.moveTo(W*.5,0);x.lineTo(W*.5,H*.08-9);x.stroke()}}};

// ------------------------------------------------ 2. five o'clock tea: watercolour, unhurried
PLAY.mansion={t:'17:00, tea by the water|17.00, sahilde çay',intro:'You are Perran Soylu. It is five o’clock, and you have always made the tea yourself. Your right wrist is in a cast.|Perran Soylu sensin. Saat beş; çayı hep kendin demlersin. Sağ bileğin alçıda.',
 out:['Perran could not lift the full kettle: somebody else poured her tea.|Perran dolu çaydanlığı kaldıramıyordu: çayını başkası koydu.','play2'],
 start(G){const S=G.state;S.step=0;S.water=0;S.heat=0;S.tries=0;S.lift=0;S.pour=0;
  const phase=()=>{if(S.step===0){G.say('Fill the kettle. Hold, and let go near the line.|Çaydanlığı doldur. Basılı tut, çizgiye gelince bırak.');G.buttons([{k:'fill',i:'down',n:'Water|Su',up:()=>{if(S.water>.7){S.step=1;phase()}}}])}
    else if(S.step===1){G.say('Now the flame. Hold until it sings.|Şimdi ateş. Ötene kadar basılı tut.');G.buttons([{k:'heat',i:'feed',n:'Flame|Ateş',up:()=>{if(S.heat>=1){S.step=2;phase()}}}])}
    else if(S.step===2){G.say('Lift it and pour.|Kaldır ve doldur.');G.buttons([{k:'lift',i:'up',n:'Right hand|Sağ el',up:()=>{S.tries++;S.lift=0;G.tone(200,.25,.08,'triangle',0,90);G.say(S.tries<2?'The cast will not let your fingers close.|Alçı parmaklarını kapattırmıyor.':'It does not move. It is full, and you cannot.|Kımıldamıyor. Dolu, ve gücün yetmiyor.');if(S.tries===2){G.buttons([{k:'call',i:'ask',n:'Call Nadide|Nadide’yi çağır',up:()=>{S.step=3;G.buttons([]);G.say('“Sit, sit. I’ll pour.” Her back is to you.|“Sen otur, ben koyarım.” Sırtı sana dönük.');G.after(5200,()=>{G.say('A third sound, like a dropper. Then the spoon, stirring a long time.|Üçüncü bir ses, damlalık gibi. Sonra uzun uzun karıştıran kaşık.');G.after(3600,G.done)})}}])}}}])}};phase();
  G.auto=()=>S.step===0?{hold:'fill',until:()=>S.water>.75}:S.step===1?{hold:'heat',until:()=>S.heat>=1}:S.step===2?{btn:S.tries<2?'lift':'call'}:null;
  // washes of colour: many faint, ragged coats, the way wet paint spreads
  const wash=(cx,cy,rx,ry,rgb,a,seed)=>{const{x}=G,r=rand(seed);for(let k=0;k<5;k++){x.fillStyle=`rgba(${rgb},${a/3.2})`;x.beginPath();for(let i=0;i<=22;i++){const t=i/22*6.283,j=1+(r()-.5)*.16;const px=cx+Math.cos(t)*rx*j,py=cy+Math.sin(t)*ry*j;i?x.quadraticCurveTo(px+(r()-.5)*7,py+(r()-.5)*7,px,py):x.moveTo(px,py)}x.fill()}};
  const pencil=(pts,w=1.3)=>{const{x}=G;x.strokeStyle='rgba(60,44,40,.62)';x.lineWidth=w;x.beginPath();pts.forEach(([a,b],i)=>i?x.lineTo(a,b):x.moveTo(a,b));x.stroke()};
  return dt=>{const{x,W,H}=G;if(G.held.fill)S.water=Math.min(1,S.water+dt*.42);if(G.held.heat){S.heat=Math.min(1,S.heat+dt*.34);if(S.heat>=1&&G.t%0.5<dt)G.tone(1500,.3,.03,'sine')}if(G.held.lift)S.lift=.5+.5*Math.sin(G.t*30);if(S.step===3)S.pour=Math.min(1,S.pour+dt*.14);
   x.fillStyle='#f3ecdd';x.fillRect(0,0,W,H);
   wash(W*.5,H*.2,W*.62,H*.2,'126,170,196',.55,3);wash(W*.3,H*.34,W*.5,H*.07,'70,118,152',.6,5);wash(W*.75,H*.36,W*.4,H*.06,'52,104,140',.5,8);wash(W*.82,H*.27,W*.13,H*.05,'120,140,110',.7,9);
   for(let i=0;i<9;i++){x.strokeStyle='rgba(255,255,255,.7)';x.lineWidth=1.5;const a=(i*97+G.t*9)%W,b=H*.31+i*9%40;x.beginPath();x.moveTo(a,b);x.quadraticCurveTo(a+9,b-3,a+18,b);x.stroke()}
   pencil([[W*.06,0],[W*.06,H*.46],[W*.94,H*.46],[W*.94,0]],4);pencil([[W*.5,0],[W*.5,H*.46]],3);wash(W*.08,H*.1,W*.09,H*.3,'170,90,90',.55,12);wash(W*.93,H*.1,W*.09,H*.3,'170,90,90',.55,14);
   const ty=H*.72;wash(W*.5,ty+H*.13,W*.6,H*.15,'156,104,62',.75,21);pencil([[0,ty],[W,ty]],2);
   // the kettle
   const kx=W*.36,ky=ty-Math.min(W,H)*.14-S.lift*4,r=Math.min(W,H)*.15;const tilt=S.pour>.15&&S.pour<.8?.7:0;x.save();x.translate(S.step===3?W*.56:kx,S.step===3?ky-H*.08:ky);x.rotate(tilt);
   wash(0,0,r,r*.92,'176,92,48',.95,31);wash(-r*.3,-r*.2,r*.35,r*.45,'240,170,110',.55,33);pencil([[-r*.95,-r*.2],[-r*.7,-r*.75],[0,-r*.9],[r*.7,-r*.75],[r*.95,-r*.2],[r*.8,r*.75],[0,r*.95],[-r*.8,r*.75],[-r*.95,-r*.2]],1.8);pencil([[-r*.6,-r*.8],[-r*.45,-r*1.45],[r*.45,-r*1.45],[r*.6,-r*.8]],5);pencil([[r*.85,-r*.2],[r*1.55,-r*.75],[r*1.65,-r*.6],[r*1,r*.2]],2);
   if(S.step<2){x.fillStyle='rgba(84,140,180,.55)';x.fillRect(-r*.5,r*.7-S.water*r*1.3,r,S.water*r*1.3);pencil([[-r*.62,r*.7-.8*r*1.3],[r*.62,r*.7-.8*r*1.3]],2)}x.restore();
   if(S.step===1&&G.held.heat||S.heat>=1&&S.step<3){for(let i=0;i<5;i++)wash(kx-20+i*10+Math.sin(G.t*4+i)*5,ty-4,6,10+Math.sin(G.t*9+i)*4,'232,140,50',.8*S.heat,40+i);for(let i=0;i<3;i++){const q=(G.t*.5+i/3)%1;wash(kx+r*1.5+q*14,ky-r*.7-q*H*.14,7+q*14,6+q*9,'190,196,204',(1-q)*.7*S.heat,60+i)}}
   for(const[i,cx]of[[0,.66],[1,.84]]){const c=W*cx,cy=ty-r*.3;wash(c,cy,r*.34,r*.32,'250,246,236',1,70+i);pencil([[c-r*.34,cy-r*.26],[c-r*.24,cy+r*.3],[c+r*.24,cy+r*.3],[c+r*.34,cy-r*.26],[c-r*.34,cy-r*.26]],1.6);pencil([[c-r*.52,cy+r*.34],[c+r*.52,cy+r*.34]],2.4);if(S.pour>.3+i*.25)wash(c,cy-r*.2,r*.28,r*.07,'150,70,30',1,80+i)}
   if(S.step===3){const nx=W*(.16+.1*Math.min(1,S.pour*3)),ny=ty-H*.19;wash(nx,ny+H*.06,W*.1,H*.17,'70,96,82',.95,90);wash(nx,ny-H*.12,W*.055,H*.045,'214,160,120',1,91);wash(nx,ny-H*.145,W*.075,H*.035,'70,130,90',.95,92);pencil([[nx+W*.07,ny],[W*.5,ky-H*.05]],6);if(S.pour>.55&&S.pour<.95){for(let i=0;i<3;i++){const q=(G.t*1.6+i*.33)%1;circ(x,W*.84,ty-r*1.5+q*r*1.1,3,'rgba(90,60,120,.85)')}}}
   if(S.lift){pencil([[kx-r*1.3,ky-r*1.2],[kx-r*.5,ky-r*1.45]],16);x.strokeStyle='#e8e2d0';x.lineWidth=11;x.beginPath();x.moveTo(kx-r*1.8,ky-r*1.05);x.lineTo(kx-r*.55,ky-r*1.43);x.stroke()}}}};

// ------------------------------------------------ 3. the storm cues: gold on velvet, fast
PLAY.theatre={t:'21:40, the storm|21.40, fırtına',intro:'You are Orhan, listening from the prop room to your own storm. Strike each cue as it reaches the gold line.|Orhan sensin, aksesuar odasından kendi fırtınanı dinliyorsun. Her işareti altın çizgiye gelince vur.',
 out:['At 21:42, under the loudest thunder, a rope ran through a pulley above the prop room.|21.42’de en gürültülü gök gürlemesinin altında, aksesuar odasının üstünde bir halat makaradan boşaldı.','play3'],
 start(G){const S=G.state,N=['wind','feed','snd'];S.notes=[];for(let i=0,at=1.4;i<30;i++){S.notes.push({at,l:[1,0,2,0,1,2,1,0][i%8],hit:0,miss:0});at+=i<10?.72:i<22?.52:.4}S.hit=0;S.flash=0;S.t0=G.t;S.big=0;const end=S.notes[S.notes.length-1].at;
  const press=l=>{const now=G.t-S.t0,n=S.notes.find(n=>!n.hit&&!n.miss&&n.l===l&&Math.abs(n.at-now)<.24);if(n){n.hit=1;S.hit++;S.flash=l===0?1:.35;l===0?G.tone(60,.5,.14,'sawtooth',0,30):l===1?G.tone(900,.12,.07,'square',0,200):G.tone(300,.35,.04,'sine',0,520)}else G.tone(120,.08,.05,'square')};
  G.buttons([{k:'c0',i:'voice',n:'Thunder|Gök',down:()=>press(0)},{k:'c1',i:'torch',n:'Lightning|Şimşek',down:()=>press(1)},{k:'c2',i:'feed',n:'Wind|Rüzgâr',down:()=>press(2)}]);
  G.auto=()=>{const now=G.t-S.t0,n=S.notes.find(n=>!n.hit&&!n.miss&&Math.abs(n.at-now)<.09);return n?{btn:'c'+n.l}:null};
  return dt=>{const{x,W,H}=G,now=G.t-S.t0;S.flash=Math.max(0,S.flash-dt*3);for(const n of S.notes)if(!n.hit&&!n.miss&&now-n.at>.24)n.miss=1;
   const g=x.createLinearGradient(0,0,0,H);g.addColorStop(0,'#1a0710');g.addColorStop(1,'#43101c');x.fillStyle=g;x.fillRect(0,0,W,H);
   for(const side of[0,1])for(let i=0;i<6;i++){const a=side?W-i*W*.035:i*W*.035,sw=Math.sin(G.t*1.3+i)*3;const c=x.createLinearGradient(a-12,0,a+12,0);c.addColorStop(0,'#3a0a12');c.addColorStop(.5,i&1?'#8c1d2c':'#a82636');c.addColorStop(1,'#3a0a12');x.fillStyle=c;x.beginPath();x.moveTo(a-13,0);x.quadraticCurveTo(a+sw+(side?18:-18),H*.55,a-10,H);x.lineTo(a+12,H);x.quadraticCurveTo(a+sw*2+(side?30:-30),H*.5,a+13,0);x.fill()}
   x.strokeStyle='#d9a94a';x.lineWidth=2;const cx=W/2;for(let i=1;i<9;i++){x.beginPath();x.arc(cx,0,i*H*.07,0,3.1416);x.globalAlpha=.16;x.stroke()}for(let i=0;i<=12;i++){x.beginPath();x.moveTo(cx,0);x.lineTo(cx+Math.cos(i/12*3.14159)*H,Math.sin(i/12*3.14159)*H);x.stroke()}x.globalAlpha=1;
   const lw=Math.min(96,W*.24),x0=cx-lw*1.5,hy=H*.8,speed=H*.34;for(let l=0;l<3;l++){x.strokeStyle='#d9a94a55';x.strokeRect(x0+l*lw+6,-2,lw-12,hy+30)}
   x.fillStyle='#f4d27a';x.fillRect(x0-8,hy-2,lw*3+16,4);for(let l=0;l<3;l++){x.strokeStyle='#f4d27a';x.lineWidth=3;x.beginPath();x.arc(x0+l*lw+lw/2,hy,lw*.3,0,7);x.stroke()}
   for(const n of S.notes){const y=hy-(n.at-now)*speed;if(n.hit||y<-30||y>H+30)continue;const a=x0+n.l*lw+lw/2,r=lw*.26;x.save();x.translate(a,y);x.globalAlpha=n.miss?.3:1;x.rotate(.785);x.fillStyle=['#e8c25a','#f6efd8','#7fc0c4'][n.l];x.fillRect(-r*.72,-r*.72,r*1.44,r*1.44);x.lineWidth=2;x.strokeStyle='#2a0a10';x.strokeRect(-r*.5,-r*.5,r,r);x.rotate(-.785);x.strokeStyle='#2a0a10';x.lineWidth=3;x.beginPath();n.l===0?(x.moveTo(-8,-6),x.arc(0,-4,8,3.6,6.1),x.moveTo(-6,2),x.lineTo(2,2),x.lineTo(-3,11)):n.l===1?(x.moveTo(3,-11),x.lineTo(-5,1),x.lineTo(2,1),x.lineTo(-3,11)):(x.moveTo(-10,-4),x.quadraticCurveTo(10,-12,8,-2),x.moveTo(-10,5),x.quadraticCurveTo(12,0,9,8));x.stroke();x.restore()}
   if(S.flash>.5){x.fillStyle=`rgba(255,250,225,${(S.flash-.5)*.9})`;x.fillRect(0,0,W,H);x.strokeStyle='#fff';x.lineWidth=2;x.beginPath();let px=W*(.2+G.rand()*.6),py=0;x.moveTo(px,0);while(py<H*.5){px+=(G.rand()-.5)*50;py+=30;x.lineTo(px,py)}x.stroke()}
   x.fillStyle='#f4d27a';x.font='700 15px "CF Type",monospace';x.textAlign='center';x.fillText('21:'+String(40+Math.min(4,Math.floor(now/end*4))).padStart(2,'0'),cx,22);x.fillRect(x0,30,lw*3*Math.min(1,S.hit/17),5);x.strokeStyle='#f4d27a';x.lineWidth=1;x.strokeRect(x0,30,lw*3,5);
   if(!S.big&&now>end*.62){S.big=1;G.say('...and under the thunder, a rope runs through a pulley, overhead.|...gök gürlemesinin altında, tepede bir halat makaradan boşalıyor.',3200);G.tone(48,1.4,.22,'sawtooth',0,25)}
   if(now>end+.8&&!S.over){S.over=1;if(S.hit>=17)G.done();else{G.say('The storm fell apart. Once more.|Fırtına dağıldı. Bir daha.',1800);G.after(1600,()=>{S.over=0;S.hit=0;S.big=0;S.t0=G.t;S.notes.forEach(n=>{n.hit=0;n.miss=0})})}}}}};

// ------------------------------------------------ 4. over the roof in a blizzard: cut paper, steady nerves
PLAY.hotel={t:'00:10, over the roof|00.10, çatının üstünden',intro:'Walk the way he walked: from the window of room 9 to the flue of room 7, against the wind. Lean left or right to keep your feet.|Onun yürüdüğü yoldan yürü: 9 numaranın penceresinden 7’nin bacasına, rüzgâra karşı. Ayakta kalmak için sola ya da sağa yaslan.',
 out:['The crossing takes under a minute, and no window but room 9’s can see it.|Geçiş bir dakikadan kısa sürüyor ve 9 numaradan başka hiçbir pencere görmüyor.','play4'],
 start(G){const S=G.state;S.p=0;S.lean=0;S.v=0;S.gust=0;S.gt=0;S.steps=[];S.fallT=0;
  G.buttons([{k:'l',i:'left',n:'Lean left|Sola'},{k:'r',i:'right',n:'Lean right|Sağa'}]);G.auto=()=>{const w=S.lean+S.v*.35;return Math.abs(w)<.12?{release:1}:{hold:w>0?'l':'r'}};
  const flakes=Array.from({length:90},(_,i)=>[G.rand(),G.rand(),1+G.rand()*2.4]);
  const sheet=(pts,fill,dy=5)=>{const{x}=G;x.save();x.shadowColor='rgba(0,0,0,.45)';x.shadowBlur=10;x.shadowOffsetY=dy;x.fillStyle=fill;x.beginPath();pts.forEach(([a,b],i)=>i?x.lineTo(a,b):x.moveTo(a,b));x.closePath();x.fill();x.restore()};
  return dt=>{const{x,W,H}=G;S.gt-=dt;if(S.gt<=0){S.gust=(G.rand()-.5)*2.4;S.gt=1+G.rand()*1.4;G.tone(220+G.rand()*120,.9,.02,'sine',0,420)}
   if(S.fallT>0){S.fallT-=dt;if(S.fallT<=0){S.lean=S.v=0}}else{S.v+=(S.gust*.75+S.lean*.9+(G.held.r?2.6:0)-(G.held.l?2.6:0))*dt;S.v*=Math.pow(.25,dt);S.lean+=S.v*dt;if(Math.abs(S.lean)>1){S.fallT=1.2;S.p=Math.max(0,S.p-.18);G.tone(100,.4,.15,'sawtooth',0,40);G.say('Down on one knee in the snow.|Karda tek diz üstüne düştün.',1200)}else{S.p+=dt*.055*(1-Math.abs(S.lean)*.6);if((S.p*40|0)>S.steps.length){S.steps.push([S.lean,S.steps.length]);G.tone(160,.05,.05,'triangle')}}}
   if(S.p>=1){S.p=1;if(!S.over){S.over=1;G.say('The flue of room 7. A scarf would just fit.|7 numaranın bacası. Bir atkı tam sığar.');G.after(1800,G.done)}}
   const sky=x.createLinearGradient(0,0,0,H);sky.addColorStop(0,'#101a34');sky.addColorStop(1,'#46608a');x.fillStyle=sky;x.fillRect(0,0,W,H);
   const hy=H*.4;sheet([[0,hy],[W*.18,H*.16],[W*.3,H*.27],[W*.52,H*.1],[W*.72,H*.3],[W*.86,H*.2],[W,hy-20],[W,H],[0,H]],'#2a3a5e');sheet([[W*.44,H*.17],[W*.52,H*.1],[W*.6,H*.19],[W*.55,H*.175],[W*.52,H*.2],[W*.49,H*.17]],'#dce6f4',2);
   sheet([[0,hy+10],[W*.25,hy-30],[W*.55,hy+6],[W*.8,hy-34],[W,hy],[W,H],[0,H]],'#5a729c');
   const far=hy+10,near=H*1.02;sheet([[W*.42,far],[W*.58,far],[W*.98,near],[W*.02,near]],'#e7eef8',8);
   for(let i=1;i<9;i++){const q=((i/9+S.p*3)%1),y=far+(near-far)*q*q,w=W*.08+(W*.48-W*.08)*q*q;x.strokeStyle='rgba(90,114,156,.45)';x.lineWidth=1+q*3;x.beginPath();x.moveTo(W/2-w,y);x.quadraticCurveTo(W/2,y+8*q,W/2+w,y);x.stroke()}
   const gs=.35+S.p*.9,fy=far+H*.02+S.p*H*.08;x.save();x.translate(W/2,fy);x.scale(gs,gs);sheet([[-30,0],[-26,-70],[26,-70],[30,0]],'#3a3440');sheet([[-36,-70],[36,-70],[36,-84],[-36,-84]],'#e7eef8',3);x.restore();
   for(const[l,i]of S.steps){const q=Math.max(0,1-(S.p*40-i)/26);if(q<=0)continue;const y=far+(near-far)*(.25+(1-q)*.75);x.fillStyle=`rgba(96,118,158,${q*.8})`;x.beginPath();x.ellipse(W/2+(i%2?14:-14)+l*40,y,7,12,0,0,7);x.fill()}
   // the walker, from behind: cut in three sheets of card
   const px=W/2+S.lean*W*.16,py=H*.8,a=S.fallT>0?(S.lean>0?1.1:-1.1):S.lean*.55,k=Math.min(W,H)/360,sw=Math.sin(S.p*120)*7;x.save();x.translate(px,py);x.rotate(a);x.scale(k,k);
   sheet([[-18,0],[-22+sw,58],[-6+sw,58],[0,12],[6-sw,58],[22-sw,58],[18,0]],'#1c2234');sheet([[-34,6],[-30,-62],[-12,-76],[12,-76],[30,-62],[34,6],[0,14]],'#8a2f3a');sheet([[-30,-58],[-62,-24],[-52,-16],[-24,-40]],'#8a2f3a');sheet([[30,-58],[62,-24],[52,-16],[24,-40]],'#8a2f3a');
   sheet([[-16,-78],[-14,-100],[0,-108],[14,-100],[16,-78]],'#2c2430');sheet([[-22,-70],[22,-70],[18,-58],[50+S.gust*26,-52+Math.sin(G.t*8)*6],[44+S.gust*30,-38],[10,-56],[-18,-58]],'#8fa8c8');x.restore();
   x.fillStyle='#fff';for(const f of flakes){f[0]=(f[0]+dt*(S.gust*.28+.04)+1)%1;f[1]=(f[1]+dt*.09*f[2])%1;x.globalAlpha=.3+f[2]*.2;circ(x,f[0]*W,f[1]*H,f[2],'#fff')}x.globalAlpha=1;
   x.fillStyle='#0006';x.fillRect(16,14,W-32,8);x.fillStyle='#ffe2a0';x.fillRect(16,14,(W-32)*S.p,8)}}};

// ------------------------------------------------ 5. the engineer's last session: green phosphor, one command at a time
PLAY.server={t:'21:44, rack 3|21.44, 3 numaralı dolap',intro:'You are Kaan, alone with the machines. Something is wrong with tonight. Ask them.|Kaan sensin, makinelerle baş başa. Bu gecede bir terslik var. Onlara sor.',
 out:['Kaan’s own session stops at 18:52Z, 21:52 here, with a goodnight already queued under his name.|Kaan’ın oturumu 18.52Z’de, yani bizim 21.52’de kesiliyor; adına çoktan bir iyi geceler sıraya konmuş.','play5'],
 start(G){const S=G.state;S.lines=[];S.q=[];S.typed=0;S.n=0;S.z=0;
  const CMDS=[['who','who','$ who\nkaan   tty1   18:31Z\n# one session. mine.|# tek oturum. benim.'],['door','cat door.log','$ cat door.log\n19:00  SANCAK   out  front\n21:38  G-01     in   back\n# G-01 is the guard. He is out front.|# G-01 bekçinin. O ön kapıda.'],['clock','date -u','$ date -u\n18:47Z\n$ date\n21:47\n# Z + 3. never forget.|# Z + 3. hiç unutma.'],['git','git log --push','$ git log --remote=karga\n3f9a  full mirror  by: ES\n# she shipped all of it.|# hepsini göndermiş.'],['q','crontab -l','$ queue list\n21:55 write → 23:00 send\n“Heading home. Night all.”\n# I did not write that.|# bunu ben yazmadım.']];
  const push=txt=>{txt.split('\n').forEach(l=>S.q.push(G.T(l)))};push('kaan@rack3 ~ $\n# her car is in the back lane.|# arabası arka sokakta.');
  const run=i=>{if(S.q.length||S.done[i])return;S.done[i]=1;S.n++;push(CMDS[i][2]);if(S.n===CMDS.length)G.after(5200,()=>{S.cut=1;G.buttons([]);G.tone(50,1.2,.2,'square',0,20);G.after(1500,G.done)})};S.done={};
  G.buttons(CMDS.map((c,i)=>({k:'x'+i,n:c[1],c:'cmd',down:()=>run(i)})));G.auto=()=>{if(S.q.length)return null;const i=CMDS.findIndex((c,i)=>!S.done[i]);return i<0?null:{btn:'x'+i}};
  return dt=>{const{x,W,H}=G;S.typed+=dt*55;while(S.q.length&&S.typed>=1){const l=S.q[0],have=S.cur?S.cur.length:0;if(have<l.length){S.cur=l.slice(0,have+1);S.typed-=1;if(have%3===0)G.tone(1400+G.rand()*500,.015,.012,'square')}else{S.lines.push(S.cur||'');S.cur='';S.q.shift()}}if(!S.q.length)S.typed=0;
   x.fillStyle='#021006';x.fillRect(0,0,W,H);const fs=Math.max(11,Math.min(15,W/27));x.font=`700 ${fs}px "CF Type",monospace`;x.textAlign='left';const all=S.lines.concat(S.cur?[S.cur]:[]),rows=Math.floor((H-30)/(fs*1.4));
   x.shadowColor='#46ff8a';x.shadowBlur=7;all.slice(-rows).forEach((l,i)=>{x.fillStyle=l[0]==='#'?'#ffd24a':l[0]==='$'?'#d8ffe4':'#46ff8a';x.fillText(l,14,24+i*fs*1.4)});if(!S.cut&&G.t%1<.6){x.fillStyle='#46ff8a';x.fillRect(14+x.measureText(S.cur||'').width,24+Math.min(all.length,rows)*fs*1.4-fs*(S.cur?2.2:.8),fs*.6,fs)}x.shadowBlur=0;
   x.fillStyle='#00000055';for(let y=(G.t*30)%4;y<H;y+=4)x.fillRect(0,y,W,1.5);const v=x.createRadialGradient(W/2,H/2,H*.3,W/2,H/2,Math.max(W,H)*.7);v.addColorStop(0,'#0000');v.addColorStop(1,'#000c');x.fillStyle=v;x.fillRect(0,0,W,H);
   if(S.cut){x.fillStyle=G.rand()<.5?'#e8fff0':'#000';x.globalAlpha=.7;x.fillRect(0,G.rand()*H,W,6+G.rand()*60);x.globalAlpha=1}}}};
})();
