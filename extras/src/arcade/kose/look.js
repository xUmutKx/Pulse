'use strict';
/* The characters: what each seat wears, drawn once here and used by every contest (blob). A look is a list of small numbers so a room can send it to the other phones. */
const PARTS=[
  {k:'kind',n:['Kind','Tür'],v:['●','🐱','🐰','🤖','🐸','🐻','🦖','🐤']},
  {k:'body',n:['Body','Gövde'],v:['●','■','⬬','▲','⬢']},
  {k:'eyes',n:['Eyes','Göz'],v:['••','◕◕','^^','--','◉◉','✦✦','ಠಠ','xo']},
  {k:'mouth',n:['Mouth','Ağız'],v:['—','◡','○','△','ω','▿']},
  {k:'hat',n:['Hat','Şapka'],v:['∅','🎩','🧢','👑','🎀','⛑','🍄','🌸','🎓','🪖','🧶','✨']},
  {k:'extra',n:['Extra','Süs'],v:['∅','👓','🕶','🧣','🎖','🦋','🎒','😊']},
  {k:'tint',n:['Accent','İkinci renk'],v:['#ffcf4d','#ff6a8a','#6ae0ff','#9dff7a','#c99bff','#ffffff','#ff9a3c','#222733']},
  {k:'pet',n:['Friend','Yoldaş'],v:['∅','🐈','🐕','🤖','🦕','🐉','👻','🐝']}];
const noLook=()=>Object.fromEntries(PARTS.map(p=>[p.k,0]));
let LOOKS=Array.from({length:8},(_,i)=>({...noLook(),kind:[0,0,0,0,1,2,3,4][i],tint:i%8}));
const cleanLook=l=>Object.fromEntries(PARTS.map(p=>[p.k,l&&Number.isInteger(l[p.k])&&l[p.k]>=0&&l[p.k]<p.v.length?l[p.k]:0]));
/** The shade of a colour, [f] of the way to black (negative: to white). */
const shade=(c,f)=>{const n=parseInt(c.slice(1),16),m=v=>Math.round(f>0?v*(1-f):v+(255-v)*-f);return'rgb('+m(n>>16)+','+m(n>>8&255)+','+m(n&255)+')'};
function poly(g,p,f){g.beginPath();p.forEach(([x,y],k)=>k?g.lineTo(x,y):g.moveTo(x,y));g.closePath();g.fillStyle=f;g.fill()}
function curve(g,x,y,r,a,b,s,w){g.beginPath();g.arc(x,y,r,a,b);g.strokeStyle=s;g.lineWidth=w;g.lineCap='round';g.stroke()}
/** The body of [look] in colour [c], centred at x,y with radius r; [a] is where it faces (the face slides that way), [t] a clock for the little bob. */
function figure(g,look,c,x,y,r,a=null,t=0){const L=look,T=PARTS[6].v[L.tint],dark=shade(c,.3),light=shade(c,-.35),fx=a===null?0:Math.cos(a)*r*.22,fy=a===null?0:Math.sin(a)*r*.14;
  g.save();g.translate(x,y);g.fillStyle='#0004';g.beginPath();g.ellipse(0,r*.95,r*.85,r*.3,0,0,TAU);g.fill();
  if(L.extra===5)for(const s of[-1,1]){g.fillStyle=T;g.beginPath();g.ellipse(s*r*1.05,-r*.1,r*.55,r*.32,s*.5,0,TAU);g.fill()}
  if(L.extra===6)box(g,-r*1.15,-r*.3,r*2.3,r*.9,shade(T,.25),r*.25);
  const k=L.kind;
  if(k===1)for(const s of[-1,1])poly(g,[[s*r*.95,-r*.15],[s*r*.85,-r*1.25],[s*r*.15,-r*.8]],c);
  if(k===2)for(const s of[-1,1]){g.fillStyle=c;g.beginPath();g.ellipse(s*r*.42,-r*1.25,r*.22,r*.62,s*.15,0,TAU);g.fill();g.fillStyle=light;g.beginPath();g.ellipse(s*r*.42,-r*1.25,r*.1,r*.42,s*.15,0,TAU);g.fill()}
  if(k===3){box(g,-r*.05,-r*1.4,r*.1,r*.5,'#aeb6c8',2);disc(g,0,-r*1.45,r*.16,T)}
  if(k===4)for(const s of[-1,1])disc(g,s*r*.5,-r*.82,r*.38,c);
  if(k===5)for(const s of[-1,1]){disc(g,s*r*.72,-r*.72,r*.34,c);disc(g,s*r*.72,-r*.72,r*.17,dark)}
  if(k===6)for(const s of[-.5,0,.5])poly(g,[[s*r-r*.24,-r*.85],[s*r,-r*1.35],[s*r+r*.24,-r*.85]],T);
  if(k===7)poly(g,[[-r*.15,-r*.9],[r*.05,-r*1.4],[r*.25,-r*.9]],T);
  g.beginPath();const B=L.body;
  if(B===0)g.arc(0,0,r,0,TAU);else if(B===1)g.roundRect(-r*.92,-r*.92,r*1.84,r*1.84,r*.34);else if(B===2)g.roundRect(-r*.78,-r*1.05,r*1.56,r*2.1,r*.78);
  else if(B===3){g.moveTo(0,-r*1.1);g.quadraticCurveTo(r*.5,-r,r*1.05,r*.55);g.quadraticCurveTo(r*1.1,r,r*.5,r*.95);g.lineTo(-r*.5,r*.95);g.quadraticCurveTo(-r*1.1,r,-r*1.05,r*.55);g.quadraticCurveTo(-r*.5,-r,0,-r*1.1)}
  else for(let i=0;i<6;i++){const q=i/6*TAU;i?g.lineTo(Math.cos(q)*r*1.05,Math.sin(q)*r*1.05):g.moveTo(r*1.05,0)}
  g.closePath();g.fillStyle=c;g.fill();g.save();g.clip();g.fillStyle=dark;g.fillRect(-r*1.2,r*.45,r*2.4,r);g.fillStyle='#ffffff30';g.beginPath();g.ellipse(-r*.4,-r*.5,r*.4,r*.25,-.6,0,TAU);g.fill();g.restore();
  const ex=r*.36,ey=fy-r*.18,E=L.eyes,blink=(t+r)%3.7<.12;
  for(const s of[-1,1]){const px=fx+s*ex;
    if(E===2||E===0&&blink)curve(g,px,ey+r*.08,r*.17,Math.PI*1.15,Math.PI*1.85,'#15151c',r*.1);
    else if(E===3)box(g,px-r*.18,ey-r*.04,r*.36,r*.09,'#15151c',r*.04);
    else if(E===5){for(let i=0;i<2;i++){g.save();g.translate(px,ey);g.rotate(i*Math.PI/4);box(g,-r*.2,-r*.05,r*.4,r*.1,'#fff',2);box(g,-r*.05,-r*.2,r*.1,r*.4,'#fff',2);g.restore()}}
    else if(E===7&&s>0)curve(g,px,ey,r*.15,0,Math.PI,'#15151c',r*.09);
    else{const big=E===1?.27:E===4?.24:.21;disc(g,px,ey,r*big,'#fff');disc(g,px+fx*.25,ey+fy*.25,r*big*(E===4?.72:.55),'#15151c');if(E===1)disc(g,px-r*.06,ey-r*.07,r*.07,'#fff');if(E===6)box(g,px-r*.24,ey-r*(s>0?.26:.22),r*.48,r*.14,c,2)}}
  const mx=fx,my=fy+r*.24,M=L.mouth;
  if(M===0)box(g,mx-r*.16,my,r*.32,r*.08,'#15151c',3);else if(M===1)curve(g,mx,my-r*.06,r*.2,.15*Math.PI,.85*Math.PI,'#15151c',r*.09);else if(M===2)disc(g,mx,my+r*.06,r*.13,'#3a1018');
  else if(M===3)poly(g,[[mx-r*.18,my+r*.14],[mx,my-r*.06],[mx+r*.18,my+r*.14]],'#3a1018');else if(M===4){for(const s of[-1,1])curve(g,mx+s*r*.1,my,r*.1,0,Math.PI,'#15151c',r*.07)}else poly(g,[[mx-r*.22,my],[mx+r*.22,my],[mx,my+r*.22]],'#3a1018');
  if(k===7)poly(g,[[mx-r*.14,my-r*.14],[mx+r*.14,my-r*.14],[mx,my+r*.08]],'#ffa02c');
  if(k===1)for(const s of[-1,1])for(const d of[-.06,.08])curve(g,mx+s*r*.75,my+r*d*3,r*.3,s>0?Math.PI*1.35:Math.PI*1.4,s>0?Math.PI*1.6:Math.PI*1.65,'#ffffffaa',r*.04);
  const X=L.extra;
  if(X===1||X===2){for(const s of[-1,1]){if(X===2)disc(g,fx+s*ex,ey,r*.27,'#15151c');curve(g,fx+s*ex,ey,r*.28,0,TAU,X===2?T:'#15151c',r*.07)}box(g,fx-r*.1,ey-r*.03,r*.2,r*.06,'#15151c',2)}
  if(X===3){box(g,-r*.95,r*.5,r*1.9,r*.26,T,r*.12);box(g,r*.35,r*.6,r*.26,r*.6,shade(T,.2),r*.1)}
  if(X===4){disc(g,r*.45,r*.55,r*.2,T);disc(g,r*.45,r*.55,r*.09,'#fff')}
  if(X===7)for(const s of[-1,1]){g.fillStyle='#ff5a7a88';g.beginPath();g.ellipse(fx+s*r*.6,my-r*.06,r*.16,r*.1,0,0,TAU);g.fill()}
  const H=L.hat,h=-r*(L.body===2?.98:L.body===3?.96:.86);
  if(H===1){box(g,-r*.7,h,r*1.4,r*.16,'#1c1d26',4);box(g,-r*.45,h-r*.7,r*.9,r*.72,'#1c1d26',5);box(g,-r*.45,h-r*.18,r*.9,r*.16,T,2)}
  if(H===2){g.fillStyle=T;g.beginPath();g.arc(0,h+r*.08,r*.55,Math.PI,0);g.fill();box(g,0,h-r*.02,r*.95,r*.14,shade(T,.25),4)}
  if(H===3)poly(g,[[-r*.5,h+r*.08],[-r*.55,h-r*.52],[-r*.22,h-r*.24],[0,h-r*.66],[r*.22,h-r*.24],[r*.55,h-r*.52],[r*.5,h+r*.08]],'#ffcf4d');
  if(H===4){for(const s of[-1,1])poly(g,[[0,h],[s*r*.55,h-r*.32],[s*r*.55,h+r*.22]],T);disc(g,0,h,r*.13,shade(T,.2))}
  if(H===5){g.fillStyle='#ffd21e';g.beginPath();g.arc(0,h+r*.1,r*.6,Math.PI,0);g.fill();box(g,-r*.75,h+r*.02,r*1.5,r*.13,'#e0a800',4)}
  if(H===6){g.fillStyle='#d8342c';g.beginPath();g.arc(0,h+r*.08,r*.7,Math.PI,0);g.fill();for(const[a2,b2,s]of[[-.3,-.3,.13],[.25,-.42,.11],[.05,-.1,.09]])disc(g,a2*r,h+b2*r,s*r,'#fff')}
  if(H===7){for(let i=0;i<5;i++){const q=i/5*TAU;disc(g,r*.4+Math.cos(q)*r*.2,h+Math.sin(q)*r*.2,r*.15,T)}disc(g,r*.4,h,r*.12,'#ffcf4d')}
  if(H===8){poly(g,[[-r*.75,h-r*.2],[0,h-r*.48],[r*.75,h-r*.2],[0,h+r*.08]],'#1c1d26');box(g,r*.4,h-r*.22,r*.05,r*.5,'#ffcf4d',1)}
  if(H===9){g.fillStyle='#5a6a3a';g.beginPath();g.arc(0,h+r*.14,r*.66,Math.PI,0);g.fill()}
  if(H===10){g.fillStyle=T;g.beginPath();g.arc(0,h+r*.1,r*.58,Math.PI,0);g.fill();box(g,-r*.6,h,r*1.2,r*.16,'#fff',4);disc(g,0,h-r*.5,r*.18,'#fff')}
  if(H===11)for(let i=0;i<3;i++){const q=t*2+i*2.1;text(g,'✦',Math.cos(q)*r*.9,h-r*.15+Math.sin(q)*r*.2,r*.4,T)}
  if(L.pet){const q=Math.sin(t*3+r)*r*.12;text(g,PARTS[7].v[L.pet],r*1.15,r*.55+q,r*.62)}
  g.restore()}
