'use strict';
/* The characters and the ink. Every body is built of parts (head, trunk, arms, legs) with one thick dark line round each, and moves by itself: it walks when it is carried along, breathes when it stands,
   cheers or sulks when asked. A look is a list of small numbers, so a room can send it to the other phones. */
const INKC='#17131f';
const PARTS=[
  {k:'kind',n:['Kind','Tür'],v:['🧒','🐱','🐰','🤖','🐸','🐻','🦖','🐤','🐧','🦊','🐼','👽']},
  {k:'hair',n:['Hair','Saç'],v:['∅','〰','⋀⋀','◠','∿','❋','▤','⌒']},
  {k:'body',n:['Head','Kafa'],v:['●','■','⬬','▲','⬢']},
  {k:'eyes',n:['Eyes','Göz'],v:['••','◕◕','^^','--','◉◉','✦✦','ಠಠ','xo']},
  {k:'mouth',n:['Mouth','Ağız'],v:['—','◡','○','△','ω','▿']},
  {k:'shirt',n:['Outfit','Kıyafet'],v:['○','≡','★','⁘','▦','🥋','🦺','🤵']},
  {k:'hat',n:['Hat','Şapka'],v:['∅','🎩','🧢','👑','🎀','⛑','🍄','🌸','🎓','🪖','🧶','✨']},
  {k:'extra',n:['Extra','Süs'],v:['∅','👓','🕶','🧣','🎖','🦋','🎒','😊']},
  {k:'tint',n:['Accent','İkinci renk'],v:['#ffcf4d','#ff6a8a','#6ae0ff','#9dff7a','#c99bff','#ffffff','#ff9a3c','#39405a']},
  {k:'pet',n:['Friend','Yoldaş'],v:['∅','🐈','🐕','🤖','🦕','🐉','👻','🐝']}];
const PV=Object.fromEntries(PARTS.map(p=>[p.k,p.v]));
const noLook=()=>Object.fromEntries(PARTS.map(p=>[p.k,0]));
let LOOKS=Array.from({length:8},(_,i)=>({...noLook(),kind:[1,5,4,2,8,9,10,7][i],tint:i,shirt:[2,1,0,3,4,1,2,0][i],mouth:1,eyes:1}));
const cleanLook=l=>Object.fromEntries(PARTS.map(p=>[p.k,l&&Number.isInteger(l[p.k])&&l[p.k]>=0&&l[p.k]<p.v.length?l[p.k]:0]));
const SHADES={};
/** The shade of a colour, [f] of the way to black (negative: to white). */
const shade=(c,f)=>{const key=c+f;if(SHADES[key])return SHADES[key];let n;if(c[0]==='#'){const h=c.length===4?c[1]+c[1]+c[2]+c[2]+c[3]+c[3]:c.slice(1,7);n=[0,2,4].map(i=>parseInt(h.substr(i,2),16))}else n=c.match(/\d+/g).slice(0,3).map(Number);return SHADES[key]='#'+n.map(v=>Math.round(f>0?v*(1-f):v+(255-v)*-f).toString(16).padStart(2,'0')).join('')};
const solidC=f=>typeof f==='string'&&(f[0]==='#'?f.length===4||f.length===7:f.startsWith('rgb('));
/** The ink round a drawn thing; [NOINK] stops it for soft things like clouds. */
let NOINK=0;const soft=f=>{NOINK++;f();NOINK--};
const inked=(g,w=5)=>{g.lineWidth=w;g.strokeStyle=INKC;g.lineJoin='round';g.stroke()};
function poly(g,p,f){g.beginPath();p.forEach(([x,y],k)=>k?g.lineTo(x,y):g.moveTo(x,y));g.closePath();if(!NOINK&&solidC(f))inked(g,8);g.fillStyle=f;g.fill()}
function curve(g,x,y,r,a,b,s,w){g.beginPath();g.arc(x,y,r,a,b);g.strokeStyle=s;g.lineWidth=w;g.lineCap='round';g.stroke()}
const GAIT=new WeakMap();
/** A limb from a to b, thick, with its line. */
function limb(g,x,y,x2,y2,w,c,lw){g.lineCap='round';g.beginPath();g.moveTo(x,y);g.lineTo(x2,y2);g.strokeStyle=INKC;g.lineWidth=w+lw*2;g.stroke();g.strokeStyle=c;g.lineWidth=w;g.stroke()}
const FUR={0:'#f0c39a',8:'#2b3040',9:'#ff8a3c',10:'#ffffff'};
/** The character [look] in seat colour [c], about r wide each way round x,y; [a] is where it goes, [pose]: 'win' arms up and hopping, 'sad' drooping, 'sit' no legs. */
function figure(g,look,c,x,y,r,a=null,t=0,pose=''){
  if(typeof D3!=='undefined'&&D3){D3.man(g,look,c,x,y,r,a,pose);return}
  NOINK++;const L=look,T=PV.tint[L.tint],k=L.kind,lw=Math.max(1.2,r*.085),m=GAIT.get(L)||{x,y,v:0,ph:0,n:0};
  const now=performance.now();if(now!==m.n){const dd=Math.hypot(x-m.x,y-m.y),el=Math.min(100,Math.max(1,now-m.n));const v=dd/el*1000/r;m.v+=(Math.min(14,v>60?0:v)-m.v)*.25;m.ph+=Math.min(.6,m.v*el/1000*1.5);m.x=x;m.y=y;m.n=now;GAIT.set(L,m)}
  const move=Math.min(1,m.v/3),sw=Math.sin(m.ph)*move,bob=pose==='win'?Math.abs(Math.sin(t*7))*r*.35:Math.abs(Math.cos(m.ph))*move*r*.1+Math.sin(t*2.6+r)*r*.025,flip=a!==null&&Math.cos(a)<-.15?-1:1,turn=a===null?0:Math.abs(Math.cos(a))*.5+.1,back=a!==null&&Math.sin(a)<-.75;
  const skin=FUR[k]||c,belly=k===10?'#ffffff':k===8?'#ffffff':shade(skin,-.55),arm=k===0?skin:k===10?'#2b3040':skin,leg=k===0?shade(c,.35):k===10?'#2b3040':k===8||k===7?'#ff9a2c':shade(skin,.12);
  g.save();g.translate(x,y);g.fillStyle='#0000003a';g.beginPath();g.ellipse(0,r*.98,r*.72,r*.22,0,0,TAU);g.fill();g.scale(flip,1);g.translate(0,-bob);
  const hy=-r*.34,hr=r*.72;                                 // the head is the largest part: it carries the face
  if(L.extra===5)for(const s of[-1,1]){g.beginPath();g.ellipse(s*r*.72,r*.28,r*.46,r*.3,s*(.5+Math.sin(t*9)*.2),0,TAU);inked(g,lw*2);g.fillStyle=T;g.fill()}
  if(pose!=='sit')for(const s of[-1,1])limb(g,s*r*.2,r*.62,s*r*.22+sw*s*r*.3,r*.92-Math.max(0,sw*s)*r*.16,r*.2,leg,lw);
  const up=pose==='win',sad=pose==='sad';
  const armTo=s=>up?[s*r*.78,-r*.78+Math.sin(t*14+s)*r*.06]:sad?[s*r*.34,r*.72]:[s*r*(.62-.06*move),r*(.56)-sw*s*r*.3];
  limb(g,-r*.34,r*.3,...armTo(-1),r*.19,arm,lw);
  if(k===9||k===1||k===6){const q=Math.sin(t*3)*.25;limb(g,-r*.3,r*.58,-r*.78,r*(.36+q*.4),r*(k===1?.13:.24),skin,lw);if(k===9)disc(g,-r*.78,r*(.36+q*.4),r*.13,'#fff')}
  if(L.extra===6){g.beginPath();g.roundRect(-r*.66,r*.06,r*.44,r*.56,r*.12);inked(g,lw*2);g.fillStyle=T;g.fill()}
  // trunk
  g.beginPath();g.moveTo(-r*.3,r*.1);g.quadraticCurveTo(-r*.52,r*.5,-r*.4,r*.74);g.quadraticCurveTo(0,r*.86,r*.4,r*.74);g.quadraticCurveTo(r*.52,r*.5,r*.3,r*.1);g.closePath();inked(g,lw*2);g.fillStyle=c;g.fill();g.save();g.clip();
  const P=L.shirt;if(P===1)for(let j=0;j<3;j++){g.fillStyle=T;g.fillRect(-r,r*(.22+j*.2),r*2,r*.09)}
  else if(P===2){g.fillStyle=T;g.beginPath();for(let j=0;j<10;j++){const q=j/10*TAU-Math.PI/2,w=j&1?r*.08:r*.19;g.lineTo(Math.cos(q)*w,r*.46+Math.sin(q)*w)}g.fill()}
  else if(P===3)for(let j=0;j<7;j++)disc(g,((j*3)%5-2)*r*.17,r*(.24+(j%3)*.2),r*.06,T);
  else if(P===4)for(let j=0;j<4;j++)for(let q=0;q<5;q++)if((j+q)&1){g.fillStyle=T;g.fillRect((q-2.5)*r*.2,r*(.1+j*.2),r*.2,r*.2)}
  if(P===5){g.fillStyle='#fff';g.fillRect(-r,0,r*2,r);g.strokeStyle=INKC;g.lineWidth=lw;g.beginPath();g.moveTo(-r*.3,r*.05);g.lineTo(r*.1,r*.5);g.moveTo(r*.3,r*.05);g.lineTo(-r*.05,r*.38);g.stroke();g.fillStyle=c;g.fillRect(-r,r*.5,r*2,r*.14)}
  if(P===6){g.fillStyle='#ff9a2c';g.fillRect(-r,0,r*.8,r);g.fillRect(r*.2,0,r*.8,r);g.fillStyle='#f6ffb0';g.fillRect(-r,r*.42,r*.8,r*.09);g.fillRect(r*.2,r*.42,r*.8,r*.09)}
  if(P===7){g.fillStyle='#20222e';g.fillRect(-r,0,r*.84,r);g.fillRect(r*.16,0,r*.84,r);g.fillStyle='#fff';g.fillRect(-r*.16,0,r*.32,r);poly(g,[[-r*.15,r*.2],[0,r*.28],[-r*.15,r*.36]],T);poly(g,[[r*.15,r*.2],[0,r*.28],[r*.15,r*.36]],T)}
  g.fillStyle='#00000022';g.fillRect(-r,r*.05,r*2,r*.16);g.restore();
  if(L.extra===4)disc(g,r*.2,r*.42,r*.11,'#ffcf4d');
  limb(g,r*.34,r*.3,...armTo(1),r*.19,arm,lw);
  // ears and what stands behind the head
  const E=(f,ff)=>{for(const s of[-1,1]){g.beginPath();f(s);inked(g,lw*2);g.fillStyle=ff;g.fill()}};
  if(k===1||k===9)E(s=>{g.moveTo(s*hr*.95,hy-hr*.1);g.lineTo(s*hr*.9,hy-hr*1.35);g.lineTo(s*hr*.15,hy-hr*.8);g.closePath()},skin);
  if(k===2)E(s=>g.ellipse(s*hr*.42,hy-hr*1.3,hr*.24,hr*.62,s*.14+Math.sin(t*2+s)*.05,0,TAU),skin);
  if(k===4)E(s=>g.arc(s*hr*.56,hy-hr*.72,hr*.4,0,TAU),skin);
  if(k===5||k===10)E(s=>g.arc(s*hr*.72,hy-hr*.72,hr*.34,0,TAU),k===10?'#2b3040':skin);
  if(k===6){for(const s of[-.55,0,.55]){g.beginPath();g.moveTo(s*hr-hr*.26,hy-hr*.75);g.lineTo(s*hr,hy-hr*1.35);g.lineTo(s*hr+hr*.26,hy-hr*.75);g.closePath();inked(g,lw*2);g.fillStyle=T;g.fill()}}
  if(k===3||k===11)for(const s of k===3?[0]:[-.45,.45]){limb(g,s*hr,hy-hr*.8,s*hr*1.4,hy-hr*1.35,lw*.8,'#aeb6c8',lw*.7);g.beginPath();g.arc(s*hr*1.4,hy-hr*1.42,hr*.16,0,TAU);inked(g,lw*2);g.fillStyle=T;g.fill()}
  if(k===7){g.beginPath();g.ellipse(0,hy-hr*1.05,hr*.14,hr*.32,.3,0,TAU);inked(g,lw*2);g.fillStyle=T;g.fill()}
  // head
  g.beginPath();const B=L.body,X=hr*1.1,Y=hr*.96;
  if(B===1)g.roundRect(-X,hy-Y,X*2,Y*2,hr*.42);else if(B===2)g.roundRect(-hr*.86,hy-hr*1.1,hr*1.72,hr*2.1,hr*.84);
  else if(B===3){g.moveTo(0,hy-hr*1.12);g.quadraticCurveTo(hr*.75,hy-hr,hr*1.16,hy+hr*.35);g.quadraticCurveTo(hr*1.1,hy+hr*.95,0,hy+hr*.95);g.quadraticCurveTo(-hr*1.1,hy+hr*.95,-hr*1.16,hy+hr*.35);g.quadraticCurveTo(-hr*.75,hy-hr,0,hy-hr*1.12)}
  else if(B===4){for(let i=0;i<6;i++){const q=i/6*TAU;g.lineTo(Math.cos(q)*hr*1.2,hy+Math.sin(q)*hr*1.08)}g.closePath()}else g.ellipse(0,hy,X,Y,0,0,TAU);
  inked(g,lw*2);g.fillStyle=skin;g.fill();g.save();g.clip();
  if(k===8){g.fillStyle='#fff';g.beginPath();for(const s of[-1,1])g.ellipse(s*hr*.38,hy+hr*.12,hr*.52,hr*.68,0,0,TAU);g.fill()}
  if(k===9){g.fillStyle='#fff';g.beginPath();g.ellipse(0,hy+hr*.75,hr*1.05,hr*.5,0,0,TAU);g.fill()}
  if(k===1)for(const s of[-.3,0,.3]){g.fillStyle=shade(skin,.3);g.fillRect(s*hr-hr*.06,hy-hr*1.1,hr*.12,hr*.42)}
  if(k===3){g.fillStyle='#1d2233';g.beginPath();g.roundRect(-hr*.8,hy-hr*.45,hr*1.6,hr*.95,hr*.3);g.fill()}
  if(k===6){g.fillStyle=belly;g.beginPath();g.ellipse(0,hy+hr*.8,hr*.9,hr*.45,0,0,TAU);g.fill()}
  if(k===0&&L.hair!==0||k===0){const H=L.hair,hc=['#6a4024','#3a2418','#d8a030','#a04a20','#20202a','#e0609a','#7a5030','#c8c8d0'][H];g.fillStyle=hc;if(H!==0){g.beginPath();g.ellipse(0,hy-hr*.95,hr*1.3,hr*(H===3?.75:.5),0,0,TAU);g.fill();if(H===2)for(let j=-2;j<3;j++){g.beginPath();g.moveTo(j*hr*.45-hr*.3,hy-hr*.7);g.lineTo(j*hr*.45,hy-hr*.15);g.lineTo(j*hr*.45+hr*.3,hy-hr*.7);g.fill()}if(H===4||H===1)g.fillRect(-hr*1.3,hy-hr*.9,hr*.42,hr*1.3);if(H===6)g.fillRect(-hr*1.2,hy-hr,hr*2.4,hr*.55)}else{g.beginPath();g.ellipse(-hr*.2,hy-hr*.98,hr*1.1,hr*.42,-.1,0,TAU);g.fill()}}
  g.fillStyle='#ffffff38';g.beginPath();g.ellipse(-hr*.5,hy-hr*.55,hr*.36,hr*.2,-.6,0,TAU);g.fill();g.fillStyle='#0000001c';g.fillRect(-r*2,hy+hr*.62,r*4,hr);g.restore();
  if(k===0&&L.hair===5)for(let j=0;j<7;j++){const q=Math.PI+j/6*Math.PI;g.beginPath();g.arc(Math.cos(q)*hr*.95,hy+Math.sin(q)*hr*.85,hr*.34,0,TAU);g.fillStyle='#e0609a';g.fill()}
  // face
  if(!back){const fx=turn*hr*.42,ey=hy+hr*.02,ex=hr*.42,e=L.eyes,dk=k===3?T:INKC,blink=(t+r)%3.9<.12;
    for(const s of[-1,1]){const px=fx+s*ex;if(k===10){g.fillStyle='#2b3040';g.beginPath();g.ellipse(px,ey,hr*.3,hr*.36,s*.5,0,TAU);g.fill()}
      if(sad){limb(g,px-hr*.14,ey-hr*.1,px+hr*.14,ey+hr*.1,lw*.6,dk,0);limb(g,px-hr*.14,ey+hr*.1,px+hr*.14,ey-hr*.1,lw*.6,dk,0)}
      else if(up||e===2||blink&&e<2)curve(g,px,ey+hr*.1,hr*.19,Math.PI*1.1,Math.PI*1.9,k===10?'#fff':dk,lw*1.15);
      else if(e===3)limb(g,px-hr*.14,ey,px+hr*.14,ey,lw*.9,dk,0);
      else if(e===5)text(g,'✦',px,ey,hr*.5,'#fff');
      else if(e===7&&s>0)curve(g,px,ey-hr*.04,hr*.18,0,Math.PI,dk,lw*1.15);
      else{const q=e===1?.3:e===4?.27:.22;if(k===3)disc(g,px,ey,hr*q*.8,T);else{g.beginPath();g.ellipse(px,ey,hr*q,hr*q*1.16,0,0,TAU);if(e!==0)inked(g,lw*.9);g.fillStyle=e===0?INKC:'#fff';g.fill();if(e===0)disc(g,px+hr*.06,ey-hr*.09,hr*.08,'#fff');else{disc(g,px+hr*.05+turn*hr*.06,ey+hr*.03,hr*q*(e===4?.75:.62),INKC);disc(g,px+hr*.1,ey-hr*.1,hr*.09,'#fff')}}if(e===6)limb(g,px-hr*.24,ey-hr*(s>0?.22:.4),px+hr*.24,ey-hr*(s>0?.4:.22),lw,INKC,0)}}
    const mx=fx*1.1,my=hy+hr*.42,M=L.mouth;
    if(k===7||k===8){g.beginPath();g.moveTo(mx-hr*.2,my-hr*.12);g.quadraticCurveTo(mx,my-hr*.3,mx+hr*.2,my-hr*.12);g.lineTo(mx,my+hr*.16);g.closePath();inked(g,lw*1.4);g.fillStyle='#ff9a2c';g.fill()}
    else if(up||M===5){g.beginPath();g.arc(mx,my-hr*.06,hr*.26,0,Math.PI);g.closePath();inked(g,lw*1.2);g.fillStyle='#8a1f33';g.fill();g.fillStyle='#ff7a8a';g.beginPath();g.ellipse(mx,my+hr*.12,hr*.13,hr*.07,0,0,TAU);g.fill()}
    else if(sad)curve(g,mx,my+hr*.2,hr*.17,Math.PI*1.15,Math.PI*1.85,dk,lw);
    else if(M===0)limb(g,mx-hr*.14,my,mx+hr*.14,my,lw*.8,dk,0);else if(M===1)curve(g,mx,my-hr*.12,hr*.2,.15*Math.PI,.85*Math.PI,dk,lw);else if(M===2)disc(g,mx,my+hr*.03,hr*.13,'#8a1f33');
    else if(M===3)poly(g,[[mx-hr*.17,my+hr*.1],[mx,my-hr*.1],[mx+hr*.17,my+hr*.1]],'#8a1f33');else for(const s of[-1,1])curve(g,mx+s*hr*.1,my-hr*.02,hr*.1,0,Math.PI,dk,lw*.9);
    if([1,5,9,10,2].includes(k))disc(g,mx,my-hr*.17,hr*.09,k===2?'#ff7a9a':INKC);
    if(L.extra===7||up||k===1||k===2)for(const s of[-1,1]){g.fillStyle='#ff6a8a66';g.beginPath();g.ellipse(fx+s*hr*.72,my-hr*.1,hr*.16,hr*.1,0,0,TAU);g.fill()}
    if(L.extra===1||L.extra===2){for(const s of[-1,1]){if(L.extra===2)disc(g,fx+s*ex,ey,hr*.34,INKC);curve(g,fx+s*ex,ey,hr*.34,0,TAU,L.extra===2?T:INKC,lw)}limb(g,fx-hr*.08,ey,fx+hr*.08,ey,lw,INKC,0)}}
  if(L.extra===3){g.beginPath();g.roundRect(-r*.5,r*.14,r,r*.22,r*.1);inked(g,lw*2);g.fillStyle=T;g.fill();g.beginPath();g.roundRect(-r*.4,r*.28,r*.2,r*.42,r*.07);inked(g,lw*2);g.fillStyle=T;g.fill()}
  // hat
  const H=L.hat,h=hy-hr*(B===2?.98:B===3?.92:.78),out=(f,col)=>{g.beginPath();f();inked(g,lw*2);g.fillStyle=col;g.fill()},q=r*.78;
  if(H===1){out(()=>g.roundRect(-q*.5,h-q*.78,q,q*.8,q*.08),'#2a2c3a');out(()=>g.roundRect(-q*.82,h-q*.06,q*1.64,q*.18,q*.08),'#2a2c3a');g.fillStyle=T;g.fillRect(-q*.48,h-q*.26,q*.96,q*.18)}
  if(H===2){out(()=>{g.arc(0,h+q*.14,q*.72,Math.PI,0);g.closePath()},T);out(()=>g.roundRect(q*.1,h+q*.02,q*1.05,q*.18,q*.08),shade(T,.25))}
  if(H===3)out(()=>{for(const[u,v]of[[-.6,.12],[-.68,-.62],[-.28,-.24],[0,-.8],[.28,-.24],[.68,-.62],[.6,.12]])g.lineTo(u*q,h+v*q);g.closePath()},'#ffcf4d');
  if(H===4){for(const s of[-1,1])out(()=>{g.moveTo(0,h);g.lineTo(s*q*.66,h-q*.4);g.lineTo(s*q*.66,h+q*.3);g.closePath()},T);out(()=>g.arc(0,h,q*.17,0,TAU),shade(T,.2))}
  if(H===5){out(()=>{g.arc(0,h+q*.16,q*.78,Math.PI,0);g.closePath()},'#ffd21e');out(()=>g.roundRect(-q*.98,h+q*.08,q*1.96,q*.16,q*.08),'#e0a800')}
  if(H===6){out(()=>{g.ellipse(0,h+q*.18,q*.95,q*.86,0,Math.PI,0);g.closePath()},'#e8392c');for(const[u,v,s]of[[-.45,-.2,.15],[.3,-.4,.13],[.05,-.02,.1]])disc(g,u*q,h+v*q,s*q,'#fff')}
  if(H===7){for(let i=0;i<5;i++){const w=i/5*TAU;disc(g,q*.55+Math.cos(w)*q*.24,h+Math.sin(w)*q*.24,q*.2,INKC)}for(let i=0;i<5;i++){const w=i/5*TAU;disc(g,q*.55+Math.cos(w)*q*.22,h+Math.sin(w)*q*.22,q*.15,T)}disc(g,q*.55,h,q*.12,'#ffcf4d')}
  if(H===8){out(()=>{for(const[u,v]of[[-.98,-.24],[0,-.58],[.98,-.24],[0,.14]])g.lineTo(u*q,h+v*q);g.closePath()},'#2a2c3a');limb(g,q*.5,h-q*.2,q*.62,h+q*.4,lw*.8,'#ffcf4d',0)}
  if(H===9)out(()=>{g.arc(0,h+q*.22,q*.84,Math.PI,0);g.closePath()},'#6a7a44');
  if(H===10){out(()=>{g.arc(0,h+q*.14,q*.76,Math.PI,0);g.closePath()},T);out(()=>g.roundRect(-q*.84,h+q*.02,q*1.68,q*.24,q*.1),'#fff');out(()=>g.arc(0,h-q*.68,q*.2,0,TAU),'#fff')}
  if(H===11)for(let i=0;i<3;i++){const w=t*2+i*2.1;text(g,'✦',Math.cos(w)*q*1.2,h-q*.1+Math.sin(w)*q*.25,q*.5,T)}
  g.scale(flip,1);if(L.pet)text(g,PV.pet[L.pet],-r*1.15,r*.7+Math.sin(t*3+r)*r*.1,r*.62);
  g.restore();NOINK--}
