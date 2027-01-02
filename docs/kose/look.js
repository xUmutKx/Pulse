'use strict';
/* The characters and the ink. Every body is built of parts (head, trunk, arms, legs) with one thick dark line round each, and moves by itself: it walks when it is carried along, breathes when it stands,
   cheers or sulks when asked. A look is a list of small numbers, so a room can send it to the other phones. */
const INKC='#17131f';
const PARTS=[
  {k:'kind',n:['Kind','Tür'],v:['🧒','🐱','🐰','🤖','🐸','🐻','🦖','🐤','🐧','🦊','🐼','👽','🐹','🐨','🦛','🦄','🥷','🧙','🤼','🥑','🐔']},
  {k:'cast',n:['Drawing','Çizim'],v:['●','◔']},
  {k:'hair',n:['Hair','Saç'],v:['∅','〰','⋀⋀','◠','∿','❋','▤','⌒']},
  {k:'body',n:['Head','Kafa'],v:['●','■','⬬','▲','⬢']},
  {k:'eyes',n:['Eyes','Göz'],v:['••','◕◕','^^','--','◉◉','✦✦','ಠಠ','xo']},
  {k:'mouth',n:['Mouth','Ağız'],v:['—','◡','○','△','ω','▿']},
  {k:'shirt',n:['Outfit','Kıyafet'],v:['○','≡','★','⁘','▦','🥋','🦺','🤵']},
  {k:'hat',n:['Hat','Şapka'],v:['∅','🎩','🧢','👑','🎀','⛑','🍄','🌸','🎓','🪖','🧶','✨']},
  {k:'extra',n:['Extra','Süs'],v:['∅','👓','🕶','🧣','🎖','🦋','🎒','😊']},
  {k:'tint',n:['Accent','İkinci renk'],v:['#ffcf4d','#ff6a8a','#6ae0ff','#9dff7a','#c99bff','#ffffff','#ff9a3c','#39405a']},
  {k:'pet',n:['Friend','Yoldaş'],v:['∅','🐈','🐕','🤖','🦕','🐉','👻','🐝']},
  {k:'skin',n:['Skin','Desen'],v:['∅','★','≡','●','🔥','✦','♥','◆']},
  {k:'paint',n:['Vehicle','Araç'],v:['∅','≡','🔥','★','▦','⚡']}];
const PV=Object.fromEntries(PARTS.map(p=>[p.k,p.v]));
const noLook=()=>({...Object.fromEntries(PARTS.map(p=>[p.k,0])),name:'',ec:'',tc:''});
let LOOKS=Array.from({length:10},(_,i)=>({...noLook(),kind:[8,20,4,15,14,16,13,9,1,6][i],tint:[5,1,0,3,4,5,6,7,2,3][i],mouth:1}));
/* Besides the parts a look carries a name and two colours of one's own: the eyes (ec) and the accent (tc). */
const HEX=/^#[0-9a-f]{6}$/i;
const cleanName=s=>String(s||'').replace(/[<>&"'`\\]/g,'').slice(0,12);
const cleanLook=l=>{const o=Object.fromEntries(PARTS.map(p=>[p.k,l&&Number.isInteger(l[p.k])&&l[p.k]>=0&&l[p.k]<p.v.length?l[p.k]:0]));o.name=cleanName(l&&l.name);for(const k of['ec','tc'])o[k]=l&&HEX.test(l[k])?l[k]:'';return o};
const accent=L=>L.tc||PV.tint[L.tint];
/** A skin's marks over a round shape of half sizes w, h about cx,cy; they keep to the rim, so a face stays clear. */
function skinOn(g,s,col,cx,cy,w,h){if(!s)return;const at=[[-.66,-.62],[.68,-.58],[0,-.84],[-.86,.08],[.87,.02],[-.34,-.72],[.38,-.74],[-.72,.6],[.74,.56]],r=Math.min(w,h);
  if(s===2){g.fillStyle=col;for(let i=0;i<3;i++){g.fillRect(cx-w*1.4,cy-h*(1-i*.24),w*2.8,h*.1)}for(const q of[-1,1])for(let i=0;i<3;i++)g.fillRect(cx+q*w*(q>0?.74:.74)-(q<0?w*.5:0),cy-h*.18+i*h*.3,w*.5,h*.11);return}
  if(s===4){for(const[u,v]of[[-.9,.8],[-.66,1.04],[.66,1.04],[.9,.8]]){for(const[z,f]of[[1,'#ff6a1f'],[.55,'#ffd23a']]){g.fillStyle=f;g.beginPath();g.moveTo(cx+u*w-w*.2*z,cy+h*v);g.quadraticCurveTo(cx+u*w-w*.2*z,cy+h*(v-.3*z),cx+u*w,cy+h*(v-.66*z));g.quadraticCurveTo(cx+u*w+w*.2*z,cy+h*(v-.3*z),cx+u*w+w*.2*z,cy+h*v);g.fill()}}return}
  if(s===5){const q=g.createLinearGradient(0,cy-h,0,cy);q.addColorStop(0,'#2a1060cc');q.addColorStop(1,'#2a106000');g.fillStyle=q;g.fillRect(cx-w*1.4,cy-h*1.3,w*2.8,h*1.3)}
  at.forEach(([u,v],i)=>{const x=cx+u*w,y=cy+v*h,z=r*(i%2?.16:.23);if(s===3)disc(g,x,y,z*.62,col);else text(g,s===6?'♥':s===7?'◆':s===5?'✦':'★',x,y,z*1.9,s===5?'#fff':col)})}
/** Paint on a vehicle, in its own frame: the middle at x,y, w long and h wide, its nose to the right. */
function paintOn(g,i,x,y,w,h){const p=LOOKS[i]&&LOOKS[i].paint;if(!p)return;
  if(p===1){box(g,x-w/2,y-h*.24,w,h*.14,'#fff',2);box(g,x-w/2,y+h*.1,w,h*.14,'#fff',2)}
  else if(p===2)for(const v of[-.28,.08]){poly(g,[[x-w*.5,y+h*v],[x+w*.18,y+h*(v+.1)],[x-w*.5,y+h*(v+.26)]],'#ffb02e');poly(g,[[x-w*.5,y+h*(v+.06)],[x-w*.08,y+h*(v+.12)],[x-w*.5,y+h*(v+.2)]],'#ff4a2a')}
  else if(p===3)for(const u of[-.3,.02,.34])text(g,'★',x+w*u,y,h*.46,'#ffd23a');
  else if(p===4)for(let a=0;a<6;a++)for(let b=0;b<2;b++)box(g,x-w*.45+a*w*.15,y-h*.22+b*h*.22,w*.15,h*.22,(a+b)&1?'#17131f':'#fff',0);
  else poly(g,[[x-w*.34,y-h*.1],[x+w*.08,y-h*.4],[x-w*.02,y-h*.08],[x+w*.36,y+h*.06],[x-w*.08,y+h*.42],[x,y+h*.08]],'#ffe14a')}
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
/** How a body walks: by how far it was carried since it was last drawn. */
function gait(L,x,y,r){const m=GAIT.get(L)||{x,y,v:0,ph:0,n:0},now=performance.now();if(now!==m.n){const dd=Math.hypot(x-m.x,y-m.y),el=Math.min(100,Math.max(1,now-m.n)),v=dd/el*1000/r;m.v+=(Math.min(14,v>60?0:v)-m.v)*.25;m.ph+=Math.min(.6,m.v*el/1000*1.5);m.x=x;m.y=y;m.n=now;GAIT.set(L,m)}return m}
/** A limb from a to b, thick, with its line. */
function limb(g,x,y,x2,y2,w,c,lw){g.lineCap='round';g.beginPath();g.moveTo(x,y);g.lineTo(x2,y2);g.strokeStyle=INKC;g.lineWidth=w+lw*2;g.stroke();g.strokeStyle=c;g.lineWidth=w;g.stroke()}
const FUR={15:'#ffffff',0:'#f0c39a',8:'#2b3040',9:'#ff8a3c',10:'#ffffff',20:'#ffffff'};
/** The character [look] in seat colour [c], about r wide each way round x,y; [a] is where it goes, [pose]: 'win' arms up and hopping, 'sad' drooping, 'sit' no legs. */
function figure(g,look,c,x,y,r,a=null,t=0,pose=''){
  if(D3){D3.man(g,look,c,x,y,r,a,pose);return}
  if(FX.on){upright(g,x,y,()=>figure(g,look,c,x,y,r,a,t,pose));return}
  if(!look.cast){chunk(g,look,c,x,y,r,a,t,pose);return}
  NOINK++;const L=look,T=accent(L),k=L.kind,lw=Math.max(1.2,r*.085),m=gait(L,x,y,r);
  const move=Math.min(1,m.v/3),sw=Math.sin(m.ph)*move,bob=pose==='win'?Math.abs(Math.sin(t*7))*r*.35:Math.abs(Math.cos(m.ph))*move*r*.1+Math.sin(t*2.6+r)*r*.025,flip=a!==null&&Math.cos(a)<-.15?-1:1,turn=a===null?0:Math.abs(Math.cos(a))*.5+.1,back=a!==null&&Math.sin(a)<-.75;
  const skin=FUR[k]||c,belly=k===10?'#ffffff':k===8?'#ffffff':shade(skin,-.55),arm=k===0?skin:k===10?'#2b3040':skin,leg=k===0?shade(c,.35):k===10?'#2b3040':k===8||k===7||k===20?'#ff9a2c':shade(skin,.12);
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
  if(k===20)for(const s of[-.34,0,.34]){g.beginPath();g.arc(s*hr,hy-hr*(s?.98:1.12),hr*.25,0,TAU);inked(g,lw*2);g.fillStyle='#ff3b30';g.fill()}
  if(k===15){[T,'#ff8ac0','#8ad8ff'].forEach((q,j)=>{g.beginPath();g.ellipse(-hr*(.85+j*.08),hy-hr*(.6-j*.5),hr*.3,hr*.42,.4,0,TAU);inked(g,lw*2);g.fillStyle=q;g.fill()});g.beginPath();g.moveTo(-hr*.18,hy-hr*.8);g.lineTo(hr*.04,hy-hr*1.9);g.lineTo(hr*.24,hy-hr*.8);g.closePath();inked(g,lw*2);g.fillStyle='#ffd23a';g.fill()}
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
      else{const q=e===1?.3:e===4?.27:.22;if(k===3)disc(g,px,ey,hr*q*.8,T);else{g.beginPath();g.ellipse(px,ey,hr*q,hr*q*1.16,0,0,TAU);if(e!==0)inked(g,lw*.9);g.fillStyle=e===0?INKC:'#fff';g.fill();if(e===0)disc(g,px+hr*.06,ey-hr*.09,hr*.08,'#fff');else{if(L.ec)disc(g,px+hr*.05+turn*hr*.06,ey+hr*.03,hr*q*(e===4?.9:.8),L.ec);disc(g,px+hr*.05+turn*hr*.06,ey+hr*.03,hr*q*(L.ec?.45:e===4?.75:.62),INKC);disc(g,px+hr*.1,ey-hr*.1,hr*.09,'#fff')}}if(e===6)limb(g,px-hr*.24,ey-hr*(s>0?.22:.4),px+hr*.24,ey-hr*(s>0?.4:.22),lw,INKC,0)}}
    const mx=fx*1.1,my=hy+hr*.42,M=L.mouth;
    if(k===7||k===8||k===20){g.beginPath();g.moveTo(mx-hr*.2,my-hr*.12);g.quadraticCurveTo(mx,my-hr*.3,mx+hr*.2,my-hr*.12);g.lineTo(mx,my+hr*.16);g.closePath();inked(g,lw*1.4);g.fillStyle='#ff9a2c';g.fill()}
    else if(up||M===5){g.beginPath();g.arc(mx,my-hr*.06,hr*.26,0,Math.PI);g.closePath();inked(g,lw*1.2);g.fillStyle='#8a1f33';g.fill();g.fillStyle='#ff7a8a';g.beginPath();g.ellipse(mx,my+hr*.12,hr*.13,hr*.07,0,0,TAU);g.fill()}
    else if(sad)curve(g,mx,my+hr*.2,hr*.17,Math.PI*1.15,Math.PI*1.85,dk,lw);
    else if(M===0)limb(g,mx-hr*.14,my,mx+hr*.14,my,lw*.8,dk,0);else if(M===1)curve(g,mx,my-hr*.12,hr*.2,.15*Math.PI,.85*Math.PI,dk,lw);else if(M===2)disc(g,mx,my+hr*.03,hr*.13,'#8a1f33');
    else if(M===3)poly(g,[[mx-hr*.17,my+hr*.1],[mx,my-hr*.1],[mx+hr*.17,my+hr*.1]],'#8a1f33');else for(const s of[-1,1])curve(g,mx+s*hr*.1,my-hr*.02,hr*.1,0,Math.PI,dk,lw*.9);
    if([1,5,9,10,2].includes(k))disc(g,mx,my-hr*.17,hr*.09,k===2?'#ff7a9a':INKC);
    if(L.extra===7||up||k===1||k===2)for(const s of[-1,1]){g.fillStyle='#ff6a8a66';g.beginPath();g.ellipse(fx+s*hr*.72,my-hr*.1,hr*.16,hr*.1,0,0,TAU);g.fill()}
    if(L.extra===1||L.extra===2){for(const s of[-1,1]){if(L.extra===2)disc(g,fx+s*ex,ey,hr*.34,INKC);curve(g,fx+s*ex,ey,hr*.34,0,TAU,L.extra===2?T:INKC,lw)}limb(g,fx-hr*.08,ey,fx+hr*.08,ey,lw,INKC,0)}}
  if(L.extra===3){g.beginPath();g.roundRect(-r*.5,r*.14,r,r*.22,r*.1);inked(g,lw*2);g.fillStyle=T;g.fill();g.beginPath();g.roundRect(-r*.4,r*.28,r*.2,r*.42,r*.07);inked(g,lw*2);g.fillStyle=T;g.fill()}
  // hat
  hatOn(g,L.hat,0,hy-hr*(B===2?.98:B===3?.92:.78),r*.78,T,lw,t);
  g.scale(flip,1);if(L.pet)text(g,PV.pet[L.pet],-r*1.15,r*.7+Math.sin(t*3+r)*r*.1,r*.62);
  g.restore();NOINK--}

/* ---- the big-headed cast: one wide soft head on a small body, a few plain marks for a face, a shade where the head lies on the body */
const HAIRC=['#6a4024','#3a2418','#d8a030','#a04a20','#20202a','#e0609a','#7a5030','#c8c8d0'];
/* Every kind has a build of its own: head width, height and place, body width and top; one: head and body in one piece, with its face at fy; arm: how its arms are. */
const BUILD=[{w:.84,h:.74,y:-.3,b:.46},{w:1,h:.66,y:-.26,b:.46},{w:.72,h:.66,y:-.2,b:.44},{w:.92,h:.58,y:-.34,b:.62,sq:1},{w:1.1,h:.56,y:-.06,b:.66},{w:.94,h:.74,y:-.3,b:.72},{w:.76,h:.6,y:-.44,b:.62},{w:.84,h:.8,y:-.04,one:1,fy:-.16,leg:.24},{w:.74,h:1.02,y:-.1,one:1,fy:-.36},{w:1,h:.72,y:-.26,b:.42},{w:1.02,h:.76,y:-.26,b:.74},{w:.86,h:.94,y:-.4,b:.3},{w:.96,h:.86,y:.02,one:1,fy:-.18},{w:.84,h:.7,y:-.26,b:.52},{w:1.1,h:.8,y:-.24,b:.68},{w:.8,h:.86,y:-.28,b:.5},{w:.84,h:.74,y:-.26,b:.44},{w:.72,h:.6,y:-.14,b:.56},{w:.6,h:.5,y:-.56,b:1.02,top:-.24},{w:.78,h:1.04,y:-.1,one:1,fy:-.3},{w:.86,h:.96,y:-.1,one:1,fy:-.34}];
function chunk(g,L,c,x,y,r,a,t,pose){NOINK++;const k=L.kind,T=accent(L),m=gait(L,x,y,r),lw=Math.max(1.3,r*.082),move=Math.min(1,m.v/3),sw=Math.sin(m.ph)*move,win=pose==='win',sad=pose==='sad',sit=pose==='sit',lift=pose==='lift';
  const flip=a!==null&&Math.cos(a)<-.15?-1:1,turn=a===null?0:Math.abs(Math.cos(a))*.16,back=a!==null&&Math.sin(a)<-.8,bob=win?Math.abs(Math.sin(t*7))*r*.34:Math.abs(Math.cos(m.ph))*move*r*.12,br=Math.sin(t*2.6+r)*.018*(1-move),sq=win?Math.cos(t*14)*.04:br+Math.sin(m.ph*2)*.03*move;
  const pale=k===15?'#ffe6f1':shade(c,-.62),mid=shade(c,-.3),dark=shade(c,.25),tan='#f3c79e',person=k===0||k===16||k===17||k===18,arm=k===15?'#fff':k===20?c:k===16?'#2b3a5c':k===18||k===0?tan:k===17?c:k===8||k===10?'#2c2f42':k===13?shade(c,.12):c,Q=BUILD[k],H=r*Q.h,hw=r*Q.w,hy=r*Q.y,one=Q.one,top=r*(Q.top??.1),wing=k===7||k===8||k===20,sx=Q.b?Q.b*.78:Q.w*.84;
  const go=(f,col,w=2)=>{g.beginPath();f();if(w)inked(g,lw*w);g.fillStyle=col;g.fill()};
  g.save();g.translate(x,y);g.fillStyle='#00000038';g.beginPath();g.ellipse(0,r*.98,r*(.66-.15*(bob/r)),r*.17,0,0,TAU);g.fill();g.translate(0,r-bob);g.scale(flip*(1-sq),1+sq);g.translate(0,-r);if(move>.3&&!win)g.rotate(sw*.05);
  // tails, wings, packs
  if(L.extra===5)for(const s of[-1,1])go(()=>g.ellipse(s*r*.7,r*.3,r*.44,r*.28,s*(.5+Math.sin(t*9)*.2),0,TAU),T);
  const tail=Math.sin(t*3)*.12;
  if(k===20)for(let j=0;j<3;j++)go(()=>g.ellipse(-r*(.82+j*.04),r*(.1+j*.24+tail),r*.34,r*.15,.75-j*.35,0,TAU),j===1?'#fff':c);
  if(k===1||k===16)limb(g,-r*.3,r*.72,-r*.82,r*(.34+tail),r*.15,k===16?'#e23b3b':c,lw);
  if(k===9){go(()=>{g.moveTo(-r*.25,r*.8);g.quadraticCurveTo(-r*1.15,r*.95,-r*1.02,r*(.15+tail));g.quadraticCurveTo(-r*.6,r*.3,-r*.25,r*.5);g.closePath()},c);go(()=>g.ellipse(-r*.97,r*(.24+tail),r*.13,r*.17,.2,0,TAU),'#fff',0)}
  if(k===15)[T,'#ff8ac0','#8ad8ff'].forEach((q,j)=>limb(g,-r*.34,r*.6,-r*(.78+j*.05),r*(.3+j*.2+tail),r*.15,q,j?0:lw));
  if(k===6)go(()=>{g.moveTo(-r*.2,r*.5);g.quadraticCurveTo(-r*.6,r*.95,-r*1.05,r*(.7+tail));g.quadraticCurveTo(-r*.7,r*1.02,-r*.1,r*.92);g.closePath()},c);
  if(L.extra===6)go(()=>g.roundRect(-r*.72,r*.16,r*.42,r*.56,r*.12),T);
  if(k===16){limb(g,-r*.62,-r*.02,r*.5,r*.86,r*.07,'#dfe6f2',lw);limb(g,-r*.86,-r*.22,-r*.66,-r*.05,r*.1,c,lw)}
  // feet
  const fc=k===7||k===8||k===20?'#ffa02e':k===0||k===17?'#4a3a5a':k===18?tan:k===16?'#22304c':k===10?'#2c2f42':dark;if(!sit)for(const s of[-1,1])go(()=>g.ellipse(s*r*(k===18?.5:k===11?.16:.27)+sw*s*r*.22,r*.9-Math.max(0,sw*s)*r*.16,r*(k===4?.3:.2),r*.125,0,0,TAU),fc);if((k===7||k===20)&&!sit)for(const s of[-1,1])limb(g,s*r*.27,r*.6,s*r*.27+sw*s*r*.22,r*.86-Math.max(0,sw*s)*r*.16,r*.07,fc,lw);
  const ay=one?r*.3:k===18?r*.06:r*.4,ax=r*sx*(one?.92:.8),far=one?Q.w:.9+(k===18?.25:0),armTo=s=>lift?[s*r*(.98+(k===18?.2:0)),-r*.98]:win?[s*r*(far+.1),-r*(.5+Math.sin(t*14+s)*.07)]:sad?[s*(ax+r*.04),ay+r*.4]:[s*(ax+r*(.3-.05*move)),ay+r*.22-sw*s*r*.26],aw=r*(k===11?.12:k===18?.26:k===3?.15:.2),hand=s=>{const q=armTo(s);
    if(wing&&!lift){const up=win?-1:sad?1:.45+Math.sin(t*5)*.05-sw*s*.3;go(()=>{g.moveTo(s*hw*.8,hy+H*.02);g.quadraticCurveTo(s*hw*1.35,hy+H*(.3+up*.3),s*(hw*(1.16+.1*(1-Math.abs(up)))+r*.08),hy+H*.34+up*r*.42);g.quadraticCurveTo(s*hw*.95,hy+H*.66,s*hw*.72,hy+H*.5);g.closePath()},arm);return}
    if(win||lift){g.beginPath();g.moveTo(s*ax,ay);g.quadraticCurveTo(s*Math.max(ax,hw)*(lift?1.42:1.2),ay-r*.3,...q);g.lineCap='round';g.strokeStyle=INKC;g.lineWidth=aw+lw*2;g.stroke();g.strokeStyle=arm;g.lineWidth=aw;g.stroke()}else limb(g,s*ax,ay,...q,aw,arm,lw);if(k===3)disc(g,...q,r*.11,INKC),disc(g,...q,r*.07,'#dfe6f2')};
  if(lift)hand(1);hand(-1);
  // the body
  const bw=Q.b||.5,coat=k===15?'#fff':k===8?'#2c2f42':k===10?'#2c2f42':k===18?tan:k===16?'#2b3a5c':c;if(!one){go(()=>{if(Q.sq){g.roundRect(-r*bw,r*.06,r*bw*2,r*.84,r*.16);return}if(k===17){g.moveTo(-r*.3,r*.1);g.lineTo(-r*.66,r*.94);g.lineTo(r*.66,r*.94);g.lineTo(r*.3,r*.1);g.closePath();return}if(k===18){g.moveTo(0,top);g.bezierCurveTo(r*.9,top,r*1.06,r*.35,r*.78,r*.9);g.lineTo(-r*.78,r*.9);g.bezierCurveTo(-r*1.06,r*.35,-r*.9,top,0,top);g.closePath();return}g.moveTo(-r*bw*.72,r*.1);g.bezierCurveTo(-r*bw*1.15,r*.5,-r*bw*1.12,r*.92,-r*bw*.55,r*.92);g.lineTo(r*bw*.55,r*.92);g.bezierCurveTo(r*bw*1.12,r*.92,r*bw*1.15,r*.5,r*bw*.72,r*.1);g.closePath()},coat);g.save();g.clip();
  if([1,2,4,5,6,9,13,14,15,10].includes(k)){g.fillStyle=k===8||k===10||k===1?'#fff':pale;g.beginPath();g.ellipse(r*turn,r*.72,r*bw*.62,r*.34,0,0,TAU);g.fill()}
  if(k===15){g.fillStyle=c;g.fillRect(-r,r*.6,r*2,r*.15)}
  if(k===8||k===10){g.fillStyle=c;g.fillRect(-r,r*.3,r*2,r*.17)}                                  // the scarf says whose it is
  if(k===18){g.fillStyle=c;g.fillRect(-r*1.2,r*.6,r*2.4,r*.17);g.fillRect(-r*.18,r*.6,r*.36,r*.4)}
  if(k===16){g.fillStyle=c;g.fillRect(-r,r*.6,r*2,r*.13);g.strokeStyle='#1a2540';g.lineWidth=lw;g.beginPath();g.moveTo(-r*.3,r*.2);g.lineTo(r*.16,r*.62);g.moveTo(r*.3,r*.2);g.lineTo(-r*.16,r*.62);g.stroke()}
  if(k===17){g.fillStyle='#4a3a5a';g.fillRect(-r,r*.62,r*2,r*.13);g.fillStyle='#ffcf3a';g.fillRect(-r*.1,r*.59,r*.2,r*.19)}
  if(k===3){go(()=>g.roundRect(-r*.24,r*.46,r*.48,r*.28,r*.06),'#1d2438',1);for(let j=0;j<3;j++)disc(g,(j-1)*r*.14,r*.6,r*.05,[T,'#ff5a4a','#5aff8a'][j])}
  if(k===0){g.fillStyle=shade(c,.3);g.fillRect(-r,r*.74,r*2,r*.3)}
  if(k===19){g.fillStyle='#e8f0a0';g.beginPath();g.ellipse(0,r*.3,r*.52,r*.6,0,0,TAU);g.fill()}
  const P=L.shirt;if(P===1)for(let j=0;j<3;j++){g.fillStyle=T;g.fillRect(-r,r*(.34+j*.2),r*2,r*.09)}if(P===2){g.fillStyle=T;g.beginPath();for(let j=0;j<10;j++){const q=j/10*TAU-Math.PI/2,w=j&1?r*.08:r*.18;g.lineTo(Math.cos(q)*w,r*.64+Math.sin(q)*w)}g.fill()}if(P===3)for(let j=0;j<7;j++)disc(g,((j*3)%5-2)*r*.17,r*(.34+(j%3)*.2),r*.055,T);if(P===4)for(let j=0;j<4;j++)for(let q=0;q<6;q++)if((j+q)&1){g.fillStyle=T;g.fillRect((q-3)*r*.2,r*(.2+j*.2),r*.2,r*.2)}
  if(P===5){g.fillStyle='#fff';g.fillRect(-r,0,r*2,r);g.strokeStyle=INKC;g.lineWidth=lw;g.beginPath();g.moveTo(-r*.3,r*.2);g.lineTo(r*.1,r*.6);g.moveTo(r*.3,r*.2);g.lineTo(-r*.05,r*.5);g.stroke();g.fillStyle=c;g.fillRect(-r,r*.62,r*2,r*.13)}
  if(P===6){g.fillStyle='#ff9a2c';g.fillRect(-r,0,r*.84,r);g.fillRect(r*.16,0,r*.84,r);g.fillStyle='#f6ffb0';g.fillRect(-r,r*.62,r*.84,r*.08);g.fillRect(r*.16,r*.62,r*.84,r*.08)}
  if(P===7){g.fillStyle='#20222e';g.fillRect(-r,0,r*.86,r);g.fillRect(r*.14,0,r*.86,r);g.fillStyle='#fff';g.fillRect(-r*.14,0,r*.28,r);poly(g,[[-r*.15,r*.44],[0,r*.5],[-r*.15,r*.58]],T);poly(g,[[r*.15,r*.44],[0,r*.5],[r*.15,r*.58]],T)}
  skinOn(g,L.skin,T,0,r*.6,r*.55,r*.36);
  const sh=g.createLinearGradient(0,r*.24,0,r*.62);sh.addColorStop(0,'#00000066');sh.addColorStop(1,'#00000000');if(k!==18){g.fillStyle=sh;g.fillRect(-r,0,r*2,r*.7)}else for(const q of[-1,1])curve(g,q*r*.32,r*.16,r*.24,.15*Math.PI,.85*Math.PI,shade(tan,.28),lw);g.restore()}
  if(L.extra===4)disc(g,r*.2,r*.6,r*.1,'#ffcf4d');if(!lift)hand(1);
  // behind the head
  if(k===0){for(const s of[-1,1])go(()=>g.arc(s*hw*1.0,hy+H*.18,hw*.2,0,TAU),tan)}
  if(k===16){const q=Math.sin(t*4)*.1;for(const u of[0,.28])go(()=>{g.moveTo(-hw*.8,hy-H*.5);g.lineTo(-hw*1.6,hy-H*(.55-u*2+q));g.lineTo(-hw*1.45,hy-H*(.1-u*2+q));g.closePath()},c)}
  const pair=(f,col)=>{for(const s of[-1,1])go(()=>f(s),col)};
  if(k===1||k===9){pair(s=>{g.moveTo(s*hw*.96,hy-H*.2);g.quadraticCurveTo(s*hw*1.02,hy-H*1.25,s*hw*.86,hy-H*1.36);g.quadraticCurveTo(s*hw*.6,hy-H*1.25,s*hw*.3,hy-H*.85);g.closePath()},c);for(const s of[-1,1])go(()=>{g.moveTo(s*hw*.84,hy-H*.6);g.lineTo(s*hw*.82,hy-H*1.1);g.lineTo(s*hw*.55,hy-H*.85);g.closePath()},k===9?'#3a2a30':'#ff9ab0',0)}
  if(k===2){pair(s=>g.ellipse(s*hw*.4,hy-H*1.35,hw*.2,H*.68,s*.1+Math.sin(t*2+s)*.05,0,TAU),c);for(const s of[-1,1])go(()=>g.ellipse(s*hw*.4,hy-H*1.35,hw*.1,H*.46,s*.1+Math.sin(t*2+s)*.05,0,TAU),'#ffb0c4',0)}
  if(k===4)pair(s=>g.arc(s*hw*.52,hy-H*.82,hw*.3,0,TAU),c);
  if(k===5||k===10||k===12||k===14){const q=k===14?.17:k===12?.24:.28;pair(s=>g.arc(s*hw*.72,hy-H*.82,hw*q,0,TAU),k===10?'#2c2f42':c);if(k!==10)for(const s of[-1,1])disc(g,s*hw*.72,hy-H*.8,hw*q*.55,k===5?pale:'#ffb0c4')}
  if(k===13){pair(s=>g.arc(s*hw*.95,hy-H*.42,hw*.4,0,TAU),c);for(const s of[-1,1])disc(g,s*hw*.97,hy-H*.38,hw*.22,'#ffc0d0')}
  if(k===6)for(const s of[-.6,0,.6])go(()=>{g.moveTo(s*hw-hw*.26,hy-H*.7);g.lineTo(s*hw,hy-H*1.38);g.lineTo(s*hw+hw*.26,hy-H*.7);g.closePath()},T);
  if(k===3||k===11)for(const s of k===3?[0]:[-.4,.4]){limb(g,s*hw,hy-H*.8,s*hw*1.35,hy-H*1.3,lw*.8,'#aeb6c8',lw*.7);go(()=>g.arc(s*hw*1.35,hy-H*1.38,hw*.13,0,TAU),T)}
  if(k===7)for(const s of[-.3,0,.3])limb(g,s*hw*.3,hy-H*.9,s*hw,hy-H*1.25,r*.1,c,lw);
  if(k===15){const M_=L.tc?[shade(L.tc,.22),L.tc,shade(L.tc,-.35)]:['#6ac8ff','#b98aff','#ff7ab8'],wv=Math.sin(t*2.4)*hw*.07;g.lineCap='round';
    M_.forEach((q,j)=>{const o=(2-j)*.2;g.beginPath();g.moveTo(-hw*.06,hy-H*1.02);g.bezierCurveTo(-hw*(1.15+o),hy-H*(1.2+o*.3),-hw*(1.5+o),hy-H*.1,-hw*(.9+o*1.2)+wv,hy+H*(.5+o*.9));g.strokeStyle=INKC;g.lineWidth=hw*.28+lw*2;g.stroke();g.strokeStyle=q;g.lineWidth=hw*.28;g.stroke()});
    pair(s=>{g.moveTo(s*hw*.76,hy-H*.6);g.quadraticCurveTo(s*hw*.88,hy-H*1.34,s*hw*.66,hy-H*1.4);g.quadraticCurveTo(s*hw*.4,hy-H*1.24,s*hw*.32,hy-H*.84);g.closePath()},'#fff');for(const s of[-1,1])go(()=>{g.moveTo(s*hw*.66,hy-H*.8);g.lineTo(s*hw*.66,hy-H*1.18);g.lineTo(s*hw*.48,hy-H*.9);g.closePath()},'#ff9ab0',0)}
  if(k===20)for(const[u,v,q]of[[-.34,1.02,.24],[.34,1.02,.24],[0,1.16,.3]])go(()=>g.arc(u*hw,hy-H*v,hw*q,0,TAU),'#ff3b30');
  if(k===18)go(()=>g.ellipse(0,hy-H*1.08,hw*.27,H*.24,0,0,TAU),'#23202c');
  // the head
  const shape=()=>{const B=L.body;if(!B){if(k===8){g.moveTo(0,hy-H);g.bezierCurveTo(hw*1.1,hy-H,hw*.9,hy-H*.1,hw*1.02,hy+H*.35);g.bezierCurveTo(hw*1.15,hy+H*.95,hw*.5,hy+H,0,hy+H);g.bezierCurveTo(-hw*.5,hy+H,-hw*1.15,hy+H*.95,-hw*1.02,hy+H*.35);g.bezierCurveTo(-hw*.9,hy-H*.1,-hw*1.1,hy-H,0,hy-H);g.closePath();return}
      if(k===19){g.moveTo(0,hy-H);g.bezierCurveTo(hw*.72,hy-H,hw*.6,hy-H*.3,hw*.82,hy+H*.05);g.bezierCurveTo(hw*1.3,hy+H*.6,hw*.75,hy+H,0,hy+H);g.bezierCurveTo(-hw*.75,hy+H,-hw*1.3,hy+H*.6,-hw*.82,hy+H*.05);g.bezierCurveTo(-hw*.6,hy-H*.3,-hw*.72,hy-H,0,hy-H);g.closePath();return}
      if(k===7){g.ellipse(0,hy,hw,H,0,0,TAU);return}
      if(k===15){g.moveTo(0,hy-H);g.bezierCurveTo(hw*.82,hy-H,hw*1.02,hy-H*.4,hw*.8,hy+H*.18);g.bezierCurveTo(hw*1.08,hy+H*.62,hw*.68,hy+H*1.02,0,hy+H*1.02);g.bezierCurveTo(-hw*.68,hy+H*1.02,-hw*1.08,hy+H*.62,-hw*.8,hy+H*.18);g.bezierCurveTo(-hw*1.02,hy-H*.4,-hw*.82,hy-H,0,hy-H);g.closePath();return}
      if(k===20){g.moveTo(0,hy-H);g.bezierCurveTo(hw*.78,hy-H,hw*.66,hy-H*.25,hw*.9,hy+H*.15);g.bezierCurveTo(hw*1.3,hy+H*.72,hw*.7,hy+H,0,hy+H);g.bezierCurveTo(-hw*.7,hy+H,-hw*1.3,hy+H*.72,-hw*.9,hy+H*.15);g.bezierCurveTo(-hw*.66,hy-H*.25,-hw*.78,hy-H,0,hy-H);g.closePath();return}
      if(k===9){g.moveTo(0,hy-H*.92);g.bezierCurveTo(hw*.8,hy-H*.95,hw*1.15,hy-H*.1,hw*1.02,hy+H*.3);g.quadraticCurveTo(hw*.5,hy+H*.72,0,hy+H*1.08);g.quadraticCurveTo(-hw*.5,hy+H*.72,-hw*1.02,hy+H*.3);g.bezierCurveTo(-hw*1.15,hy-H*.1,-hw*.8,hy-H*.95,0,hy-H*.92);g.closePath();return}
      if(k===11){g.moveTo(0,hy-H);g.bezierCurveTo(hw*1.5,hy-H,hw*1.1,hy+H*.35,hw*.3,hy+H*.92);g.quadraticCurveTo(0,hy+H*1.08,-hw*.3,hy+H*.92);g.bezierCurveTo(-hw*1.1,hy+H*.35,-hw*1.5,hy-H,0,hy-H);g.closePath();return}
      if(k===6){g.moveTo(-hw*.2,hy-H);g.bezierCurveTo(hw*.7,hy-H*1.05,hw*.9,hy-H*.5,hw*.95,hy-H*.1);g.bezierCurveTo(hw*1.7,hy-H*.1,hw*1.7,hy+H*.95,hw*.9,hy+H*.95);g.lineTo(-hw*.4,hy+H*.95);g.bezierCurveTo(-hw*1.25,hy+H*.9,-hw*1.2,hy-H,-hw*.2,hy-H);g.closePath();return}
      if(k===14){g.moveTo(0,hy-H);g.bezierCurveTo(hw*.7,hy-H,hw*.66,hy-H*.3,hw*.78,hy-H*.08);g.bezierCurveTo(hw*1.25,hy+H*.1,hw*1.15,hy+H,hw*.5,hy+H);g.lineTo(-hw*.5,hy+H);g.bezierCurveTo(-hw*1.15,hy+H,-hw*1.25,hy+H*.1,-hw*.78,hy-H*.08);g.bezierCurveTo(-hw*.66,hy-H*.3,-hw*.7,hy-H,0,hy-H);g.closePath();return}}
    if(k===3||B===1){g.roundRect(-hw,hy-H*.94,hw*2,H*1.88,H*.5);return}if(B===2||k===19){g.roundRect(-hw*.9,hy-H*1.16,hw*1.8,H*2.2,hw*.88);return}if(B===3){g.moveTo(0,hy-H*1.15);g.bezierCurveTo(hw*.8,hy-H*1.05,hw*1.15,hy+H*.15,hw*.98,hy+H*.62);g.quadraticCurveTo(hw*.8,hy+H,0,hy+H);g.quadraticCurveTo(-hw*.8,hy+H,-hw*.98,hy+H*.62);g.bezierCurveTo(-hw*1.15,hy+H*.15,-hw*.8,hy-H*1.05,0,hy-H*1.15)}else if(B===4){for(let i=0;i<6;i++)g.lineTo(Math.cos(i/6*TAU)*hw*1.12,hy+Math.sin(i/6*TAU)*H*1.1)}
    else{g.moveTo(0,hy-H);g.bezierCurveTo(hw*.72,hy-H,hw,hy-H*.52,hw*1.02,hy+H*.12);g.bezierCurveTo(hw*1.04,hy+H*.78,hw*.62,hy+H,0,hy+H);g.bezierCurveTo(-hw*.62,hy+H,-hw*1.04,hy+H*.78,-hw*1.02,hy+H*.12);g.bezierCurveTo(-hw,hy-H*.52,-hw*.72,hy-H,0,hy-H)}g.closePath()};
  go(shape,k===8?'#2c2f42':k===10||k===20||k===15?'#fff':k===16?'#2b3a5c':person?tan:c);g.save();g.beginPath();shape();g.clip();const fx=turn*hw*1.5;
  if(k===8){g.fillStyle='#fff';for(const s of[-1,1]){g.beginPath();g.ellipse(fx+s*hw*.36,hy-H*.2,hw*.42,H*.36,0,0,TAU);g.fill()}g.beginPath();g.ellipse(fx*.6,hy+H*.5,hw*.74,H*.6,0,0,TAU);g.fill();g.fillStyle=c;g.beginPath();g.ellipse(0,hy+H*.06,hw*1.2,H*.13,0,0,Math.PI);g.fill();g.fillRect(-hw*1.2,hy+H*.0,hw*2.4,H*.08);g.fillRect(-hw*.62,hy+H*.05,hw*.3,H*.44)}
  if(k===7){g.fillStyle=pale;g.beginPath();g.ellipse(fx,hy+H*.86,hw*.66,H*.5,0,0,TAU);g.fill()}
  if(k===15){go(()=>g.ellipse(fx,hy+H*.68,hw*.6,H*.32,0,0,TAU),'#ffd6e8',.8)}
  if(k===20){g.fillStyle=c;g.beginPath();g.ellipse(0,hy+H*.24,hw*1.25,H*.13,0,0,Math.PI);g.fill();g.fillRect(-hw*1.3,hy+H*.18,hw*2.6,H*.08);g.fillRect(-hw*.6,hy+H*.24,hw*.3,H*.46)}
  if(k===12){g.fillStyle='#fff';g.beginPath();g.ellipse(fx,hy+H*.62,hw*.66,H*.7,0,0,TAU);g.fill();for(const s of[-1,1]){g.beginPath();g.ellipse(fx+s*hw*.5,hy+H*.05,hw*.36,H*.26,0,0,TAU);g.fill()}}
  if(k===1||k===9||k===5||k===13){g.fillStyle=k===9||k===1?'#fff':pale;g.beginPath();g.ellipse(fx,hy+H*.72,hw*(k===9||k===12?.86:.5),H*(k===12?.55:.46),0,0,TAU);g.fill()}
  if(k===1){g.fillStyle=dark;for(const s of[-.24,0,.24])g.fillRect(s*hw-hw*.05,hy-H*1.1,hw*.1,H*(s?.34:.44))}
  if(k===14){g.fillStyle=mid;g.beginPath();g.ellipse(fx,hy+H*.52,hw*1.1,H*.56,0,0,TAU);g.fill();for(const s of[-1,1]){g.fillStyle=dark;g.beginPath();g.ellipse(fx+s*hw*.3,hy+H*.2,hw*.08,H*.1,0,0,TAU);g.fill()}}
  if(k===4||k===6){g.fillStyle=pale;g.beginPath();g.ellipse(fx,hy+H*.95,hw*.9,H*.42,0,0,TAU);g.fill()}
  if(k===3){go(()=>g.roundRect(fx-hw*.74,hy-H*.5,hw*1.48,H*1.05,H*.3),'#1d2438',1)}
  if(k===16){g.fillStyle=tan;g.beginPath();g.roundRect(fx-hw*.74,hy-H*.3,hw*1.48,H*.62,H*.3);g.fill();g.fillStyle=c;g.fillRect(-hw*1.2,hy-H*.62,hw*2.4,H*.26);g.fillStyle='#dfe6f2';g.fillRect(fx-hw*.28,hy-H*.68,hw*.56,H*.36)}
  if(k===17){g.fillStyle='#fff';g.beginPath();g.ellipse(fx,hy+H*.86,hw*.86,H*.52,0,0,TAU);g.fill()}
  if(k===18){g.fillStyle='#23202c';g.beginPath();g.ellipse(0,hy-H*1.02,hw*1.05,H*.5,0,0,TAU);g.fill()}
  if(k===19){g.fillStyle='#eef4a8';g.beginPath();g.ellipse(0,hy-H*.42,hw*.5,H*.42,0,0,TAU);g.ellipse(0,hy+H*.38,hw*.78,H*.5,0,0,TAU);g.fill();g.fillRect(-hw*.5,hy-H*.42,hw,H*.7);go(()=>g.ellipse(0,hy+H*.52,hw*.36,H*.27,0,0,TAU),'#a8622c',1);g.fillStyle='#ffffff55';g.beginPath();g.ellipse(-hw*.12,hy+H*.42,hw*.1,H*.06,-.5,0,TAU);g.fill()}
  if(k===0){g.fillStyle=HAIRC[L.hair];const q=L.hair;g.beginPath();g.ellipse(-hw*.1,hy-H*1.02,hw*1.15,H*(q===3?.78:.56),q===0?-.12:0,0,TAU);g.fill();if(q===2)for(let j=-2;j<3;j++){g.beginPath();g.moveTo(j*hw*.45-hw*.3,hy-H*.7);g.lineTo(j*hw*.45,hy-H*.05);g.lineTo(j*hw*.45+hw*.3,hy-H*.7);g.fill()}if(q===1||q===4)for(const s of[-1,1])g.fillRect(s*hw*.96-hw*.2,hy-H,hw*.4,H*1.7);if(q===6)g.fillRect(-hw*1.2,hy-H,hw*2.4,H*.62)}
  skinOn(g,L.skin,T,0,hy,hw,H);
  g.fillStyle='#ffffff3a';g.beginPath();g.ellipse(-hw*.5,hy-H*.62,hw*.3,H*.13,-.45,0,TAU);g.fill();g.fillStyle='#0000001a';g.beginPath();g.rect(-r*2,hy-H*2,r*4,H*4);shapeDown(g,hw,H,hy);g.fill('evenodd');g.restore();
  // the face: low on the head, eyes wide apart
  if(!back){const fw=one?r*.78:k===18?r*.66:k===14?r*.95:hw,fh=one?r*.66:k===18?r*.56:H,fy=one?r*Q.fy:k===6?hy+H*.06:hy,ey=fy+fh*(k===4?-.8:k===19?.0:k===14?-.42:k===11?-.02:k===15?-.1:k===20?-.08:.12),ex=fw*(k===4?.52:k===14?.3:k===19?.36:k===11?.46:.44),e=L.eyes,q=fw*(k===4?.15:k===15?.17:.125),dk=k===3?T:INKC,blink=(t*.9+r)%4.1<.13;if(k===10)for(const s of[-1,1]){g.fillStyle='#2c2f42';g.beginPath();g.ellipse(fx+s*ex,ey+fh*.03,fw*.25,fh*.3,s*.5,0,TAU);g.fill()}
    for(const s of[-1,1]){const px=fx+s*ex;if(k===4)go(()=>g.arc(s*fw*.52,ey,fw*.2,0,TAU),'#fff',1);
      if(sad){const w=k===10?'#fff':dk;limb(g,px-q,ey-q,px+q,ey+q,lw*.85,w,0);limb(g,px-q,ey+q,px+q,ey-q,lw*.85,w,0)}
      else if(win||lift||e===2||blink)curve(g,px,ey+q*.5,q*1.15,Math.PI*1.08,Math.PI*1.92,k===10?'#fff':dk,lw*1.25);
      else if(e===3)limb(g,px-q*1.1,ey,px+q*1.1,ey,lw,k===10?'#fff':dk,0);else if(e===5)text(g,'✦',px,ey,fw*.5,'#fff');else if(e===7&&s>0)curve(g,px,ey-q*.4,q*1.2,0,Math.PI,dk,lw*1.25);
      else if(k===11&&e!==1&&!L.ec){go(()=>g.ellipse(px,ey,q*1.5,q*2.3,s*-.35,0,TAU),INKC,0);disc(g,px-q*.3,ey-q*.9,q*.5,'#fff')}
      else{const u=e===4?1.35:e===1?1.5:1;if(e===1&&k!==3){go(()=>g.ellipse(px,ey,q*1.7,q*1.9,0,0,TAU),'#fff',1)}disc(g,px,ey,q*(e===1?1:u),k===3?T:INKC);if(L.ec){const Q_=q*(e===1?1.15:u*1.3);disc(g,px,ey,Q_+lw*.45,INKC);disc(g,px,ey,Q_,L.ec);disc(g,px,ey,Q_*.52,INKC)}if(k!==3){disc(g,px+q*.3,ey-q*.35,q*.4*(e===1?1:u),'#fff');disc(g,px-q*.35,ey+q*.4,q*.2,'#fff')}if(e===6)limb(g,px-q*1.5,ey-q*(s>0?1.4:2.4),px+q*1.5,ey-q*(s>0?2.4:1.4),lw,INKC,0)}}
    if(k===15&&!sad)for(const s of[-1,1])for(let j=0;j<2;j++)limb(g,fx+s*(ex+q*.8),ey-q*(.5-j*.7),fx+s*(ex+q*1.9),ey-q*(1.25-j*1.1),lw*.6,INKC,0);
    const my=fy+fh*(k===14?.66:k===19?.38:k===4?.34:k===15?.72:k===20?.26:.5),M=L.mouth,beak=k===7||k===8||k===20;
    if(k===15)for(const s of[-1,1])go(()=>g.ellipse(fx+s*fw*.24,my-fh*.16,fw*.07,fh*.09,s*.4,0,TAU),'#7a3a5a',0);
    if(k===20)go(()=>{const o=win||lift?fh*.08:0;g.moveTo(fx,my+fh*.08+o);g.bezierCurveTo(fx+fw*.2,my+fh*.38+o,fx+fw*.04,my+fh*.46+o,fx,my+fh*.3+o);g.bezierCurveTo(fx-fw*.04,my+fh*.46+o,fx-fw*.2,my+fh*.38+o,fx,my+fh*.08+o);g.closePath()},'#ff3b30',1.2);
    if([1,5,9,12,13,2].includes(k))go(()=>g.ellipse(fx,my-fh*.16,fw*(k===13?.13:.085),fh*(k===13?.2:.085),0,0,TAU),k===2||k===1||k===12?'#ff7a9a':INKC,0);
    if(k===16);else if((k===4||k===14)&&!win&&!lift&&!sad&&M<2){curve(g,fx,my-fh*(k===4?.5:.34),fw*(k===4?.62:.5),.16*Math.PI,.84*Math.PI,dk,lw);if(k===14)for(const s of[-1,1])go(()=>g.roundRect(fx+s*fw*.2-fw*.06,my+fh*.1,fw*.12,fh*.16,fw*.03),'#fff',1)}
    else if(k===18&&!win&&!lift&&!sad)limb(g,fx-fw*.12,my+fh*.06,fx+fw*.12,my,lw*.9,INKC,0);
    else if(beak){go(()=>{const o=win||lift?fh*.1:0;g.moveTo(fx-fw*.16,my-fh*.16);g.quadraticCurveTo(fx,my-fh*.36,fx+fw*.16,my-fh*.16);g.lineTo(fx,my+fh*.1+o);g.closePath()},'#ffa02e',1.5)}
    else if(win||lift||M===5){go(()=>{g.moveTo(fx-fw*.2,my-fh*.02);g.lineTo(fx+fw*.2,my-fh*.02);g.quadraticCurveTo(fx+fw*.16,my+fh*.34,fx,my+fh*.34);g.quadraticCurveTo(fx-fw*.16,my+fh*.34,fx-fw*.2,my-fh*.02);g.closePath()},'#7a1a2e',1.4);go(()=>g.ellipse(fx,my+fh*.24,fw*.1,fh*.08,0,0,TAU),'#ff7a8a',0)}
    else if(sad)curve(g,fx,my+fh*.28,fw*.14,Math.PI*1.15,Math.PI*1.85,dk,lw);
    else if(M===2)disc(g,fx,my+fh*.08,fw*.09,'#7a1a2e');else if(M===0)limb(g,fx-fw*.1,my+fh*.05,fx+fw*.1,my+fh*.05,lw*.8,dk,0);else if(M===3)go(()=>{g.moveTo(fx-fw*.14,my+fh*.16);g.lineTo(fx,my-fh*.04);g.lineTo(fx+fw*.14,my+fh*.16);g.closePath()},'#7a1a2e',0);
    else if(M===4||[1,2,5,9,12].includes(k))for(const s of[-1,1])curve(g,fx+s*fw*.085,my-fh*.02,fw*.085,.05*Math.PI,.95*Math.PI,dk,lw*.9);else curve(g,fx,my-fh*.1,fw*.15,.15*Math.PI,.85*Math.PI,dk,lw*.95);
    if(k!==3&&k!==16)for(const s of[-1,1]){g.fillStyle=k===14?'#00000018':'#ff5a7a55';g.beginPath();g.ellipse(fx+s*fw*(k===19?.48:.7),ey+fh*(k===4?1:.3),fw*.13,fh*.1,0,0,TAU);g.fill()}
    if(L.extra===1||L.extra===2){for(const s of[-1,1]){if(L.extra===2)disc(g,fx+s*ex,ey,fw*.27,INKC);curve(g,fx+s*ex,ey,fw*.28,0,TAU,L.extra===2?T:INKC,lw)}limb(g,fx-fw*.14,ey,fx+fw*.14,ey,lw,INKC,0)}}
  if(k===15){const tip=[fx*.4,hy-H*1.86],b=hy-H*.7,X=fx*.4;go(()=>{g.moveTo(X-hw*.17,b);g.lineTo(...tip);g.lineTo(X+hw*.17,b);g.closePath()},'#ffd23a');for(let j=1;j<4;j++){const u=j/4,w=hw*.17*(1-u);limb(g,X-w,b-(b-tip[1])*u+H*.04,X+w,b-(b-tip[1])*u-H*.04,lw*.7,'#e8962a',0)}
    const F_=L.tc?[L.tc,shade(L.tc,-.35)]:['#ff7ab8','#b98aff'];g.lineCap='round';F_.forEach((q,j)=>{g.beginPath();g.moveTo(fx*.4+hw*.06,hy-H*(.93-j*.06));g.quadraticCurveTo(-hw*(.5+j*.16),hy-H*(.98-j*.14),-hw*(.66+j*.1),hy-H*(.42-j*.22));g.strokeStyle=INKC;g.lineWidth=hw*.17+lw*2;g.stroke();g.strokeStyle=q;g.lineWidth=hw*.17;g.stroke()})}
  if(L.extra===3){go(()=>g.roundRect(-r*.5,r*.3,r,r*.18,r*.09),T);go(()=>g.roundRect(-r*.4,r*.4,r*.18,r*.4,r*.06),T)}
  if(k===17){go(()=>{g.moveTo(-hw*1.06,hy-H*.28);g.quadraticCurveTo(-hw*.3,hy-H*1.1,hw*(.12+turn),hy-H*2.15);g.quadraticCurveTo(hw*.5,hy-H*1,hw*1.06,hy-H*.28);g.quadraticCurveTo(0,hy-H*.62,-hw*1.06,hy-H*.28);g.closePath()},c);text(g,'★',0,hy-H*.95,r*.3,T)}
  if(L.hat&&k!==17)hatOn(g,L.hat,0,hy-H*.86,Math.min(r*.8,hw*(k===19?.5:.84)),T,lw,t);
  g.scale(flip,1);if(L.pet)text(g,PV.pet[L.pet],-r*1.2,r*.7+Math.sin(t*3+r)*r*.1,r*.6);g.restore();NOINK--}
/** The lit part of a head, for the shade that is left round its foot. */
function shapeDown(g,w,h,y){g.moveTo(w*1.1,y-h*.16);g.ellipse(-w*.05,y-h*.16,w*1.02,h*1.02,0,0,TAU)}
/** A hat standing at height [h] on a head about [q] wide each way. */
function hatOn(g,H,x,h,q,T,lw,t){const out=(f,col)=>{g.beginPath();f();inked(g,lw*2);g.fillStyle=col;g.fill()};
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
  if(H===11)for(let i=0;i<3;i++){const w=t*2+i*2.1;text(g,'✦',Math.cos(w)*q*1.2,h-q*.1+Math.sin(w)*q*.25,q*.5,T)}}
