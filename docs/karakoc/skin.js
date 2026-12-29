'use strict';
/* The look of everything that is not the stage: felt, bone paper, stitches, rug bands and every little sign, drawn here by hand. */
const Skin=(()=>{
const{pc,el,poly,wool,star,ln,fi,motif}=ART;
const canvas=(w,h)=>{const c=document.createElement('canvas');c.width=w;c.height=h;return c};
const rng=ART.rng;
const url=(k,c)=>`url(${Pics.file(k,()=>c)})`;

// ---------------------------------------------------------------- paper and felt
/** Grain, fibres and blotches, laid so the tile repeats without a seam. */
function texture(x,w,h,base,seed,o){o=o||{};const r=rng(seed);x.fillStyle=base;x.fillRect(0,0,w,h);
  const wrap=(px,py,R,f)=>{for(const dx of[-w,0,w])for(const dy of[-h,0,h])if(px+dx>-R&&px+dx<w+R&&py+dy>-R&&py+dy<h+R)f(px+dx,py+dy)};
  for(let i=0;i<(o.blot||26);i++){const px=r()*w,py=r()*h,R=10+r()*w*.24,dark=r()<.55,a=.06+r()*(o.deep||.12);
    wrap(px,py,R,(X,Y)=>{const g=x.createRadialGradient(X,Y,0,X,Y,R);g.addColorStop(0,dark?`rgba(14,2,22,${a})`:`rgba(255,226,210,${a*.6})`);g.addColorStop(1,'rgba(0,0,0,0)');x.fillStyle=g;x.fillRect(X-R,Y-R,R*2,R*2)})}
  x.lineCap='round';for(let i=0;i<(o.fibre||w*h/130);i++){const px=r()*w,py=r()*h,a=r()*6.3,l=3+r()*9,bend=(r()-.5)*5,light=r()<.5;
    x.lineWidth=.5+r()*.8;x.strokeStyle=light?`rgba(255,235,220,${.05+r()*(o.hair||.13)})`:`rgba(12,0,20,${.07+r()*.18})`;
    wrap(px,py,14,(X,Y)=>{x.beginPath();x.moveTo(X,Y);x.quadraticCurveTo(X+Math.cos(a)*l*.5-Math.sin(a)*bend,Y+Math.sin(a)*l*.5+Math.cos(a)*bend,X+Math.cos(a)*l,Y+Math.sin(a)*l);x.stroke()})}
  // the grain is laid over as specks of light and dark: the canvas is never read back
  const g=canvas(w,h),y=g.getContext('2d'),d=y.createImageData(w,h),p=d.data;for(let i=0;i<p.length;i+=4){const n=(r()-.5)*(o.grain||20);p[i]=p[i+1]=p[i+2]=n>0?255:0;p[i+3]=Math.abs(n)*1.6}y.putImageData(d,0,0);x.save();x.globalCompositeOperation='source-atop';x.drawImage(g,0,0);x.restore()}
function tile(base,seed,o){const c=canvas(256,256);texture(c.getContext('2d'),256,256,base,seed,o);return c}
/** A closed outline torn by hand inside a box. */
function torn(x0,y0,x1,y1,j,seed){const r=rng(seed),P=new Path2D(),step=7;let first=1;const to=(a,b)=>{if(first){P.moveTo(a,b);first=0}else P.lineTo(a,b)},w=()=>(r()-.5)*j*2;
  for(let a=x0;a<x1;a+=step)to(a,y0+w());for(let b=y0;b<y1;b+=step)to(x1+w(),b);for(let a=x1;a>x0;a-=step)to(a,y1+w());for(let b=y1;b>y0;b-=step)to(x0+w(),b);P.closePath();return P}
/** A nine-part frame: torn edge, shadow, stitches and a ram's horn in each corner. */
function frame(t,o){const S=192,c=canvas(S,S),x=c.getContext('2d'),m=10,shape=torn(m,m,S-m,S-m,o.j||2.6,o.seed||5);
  x.save();x.shadowColor='rgba(10,0,18,.65)';x.shadowBlur=9;x.shadowOffsetX=3;x.shadowOffsetY=5;x.fillStyle='#000';x.fill(shape);x.restore();
  x.save();x.clip(shape);x.drawImage(t,0,0);x.lineWidth=13;x.strokeStyle=o.edge||'rgba(255,230,214,.16)';x.stroke(shape);x.lineWidth=4;x.strokeStyle='rgba(20,4,30,.85)';x.stroke(shape);
  x.setLineDash([8,7]);x.lineWidth=2.4;x.strokeStyle=o.stitch||'#f3e6ca';x.stroke(torn(m+11,m+11,S-m-11,S-m-11,.7,9));x.setLineDash([]);
  if(o.corner!==0)for(const[a,b]of[[m+19,m+19],[S-m-19,m+19],[m+19,S-m-19],[S-m-19,S-m-19]]){x.save();x.translate(a,b);if(b>S/2)x.rotate(Math.PI);fi(x,el(0,0,13),o.knot||'#5e1226');motif(x,0,0,20,o.stitch||'#f3e6ca',4.4);x.restore()}
  x.restore();return c}
/** Keeps the frame only, so the middle can be a repeating tile instead of a stretched picture. */
function hollow(c,k){const d=canvas(c.width,c.height),x=d.getContext('2d');x.drawImage(c,0,0);x.clearRect(k,k,c.width-k*2,c.height-k*2);return d}
function button(base,seed,o){o=o||{};const c=canvas(120,80),x=c.getContext('2d'),shape=torn(6,5,112,71,1.6,seed);
  x.save();x.shadowColor='rgba(8,0,16,.7)';x.shadowBlur=3;x.shadowOffsetX=2.5;x.shadowOffsetY=4.5;x.fillStyle=base;x.fill(shape);x.restore();
  x.save();x.clip(shape);const t=tile(base,seed,{blot:10,fibre:520,deep:.18});x.drawImage(t,0,0);const g=x.createLinearGradient(0,0,0,76);g.addColorStop(0,'rgba(255,230,214,.22)');g.addColorStop(.3,'rgba(255,230,214,0)');g.addColorStop(1,'rgba(20,0,30,.34)');x.fillStyle=g;x.fillRect(0,0,120,80);
  x.lineWidth=5;x.strokeStyle='#170a1e';x.stroke(shape);x.setLineDash([5,5]);x.lineWidth=1.7;x.strokeStyle=o.stitch||'rgba(243,230,202,.75)';x.stroke(torn(13,12,105,64,.5,3));x.restore();return c}
/** A round patch with a woolly edge: the three buttons under the right thumb. */
function patch(base,seed){const c=canvas(220,220),x=c.getContext('2d'),shape=wool(108,106,95,95,22,.07,.1);
  x.save();x.shadowColor='rgba(8,0,16,.7)';x.shadowBlur=6;x.shadowOffsetX=5;x.shadowOffsetY=8;x.fillStyle=base;x.fill(shape);x.restore();
  x.save();x.clip(shape);x.drawImage(tile(base,seed,{blot:16,fibre:900,deep:.2,hair:.2}),0,0,220,220);const g=x.createRadialGradient(80,66,10,108,106,116);g.addColorStop(0,'rgba(255,226,210,.28)');g.addColorStop(.6,'rgba(255,226,210,0)');g.addColorStop(1,'rgba(16,0,26,.55)');x.fillStyle=g;x.fillRect(0,0,220,220);x.restore();
  ln(x,shape,'#170a1e',7);ln(x,el(108,106,81),'rgba(243,230,202,.7)',3,{dash:[11,10],cap:'butt'});
  for(let i=0;i<4;i++){x.save();x.translate(108,106);x.rotate(i*1.5708+.785);motif(x,0,-83,15,'rgba(243,230,202,.55)',4);x.restore()}return c}
/** A woven band with the old horn pattern. */
function band(){const c=canvas(96,28),x=c.getContext('2d');x.fillStyle='#5e1226';x.fillRect(0,4,96,20);for(let i=0;i<96;i+=3){ln(x,`M${i} 5V23`,i%6?'rgba(20,0,10,.25)':'rgba(255,200,190,.12)',1)}
  ln(x,'M0 5H96M0 23H96','#f3e6ca',1.6,{dash:[5,3],cap:'butt'});motif(x,24,14,19,'#f3e6ca',4);fi(x,'M48 9L53 14L48 19L43 14Z','#ffb347');motif(x,72,14,19,'#f3e6ca',4);fi(x,'M0 9L5 14L0 19ZM96 9L91 14L96 19Z','#ffb347');return c}

// ---------------------------------------------------------------- little signs, each cut and painted
const I={};
const def=(n,f)=>I[n]=f;
const P=(x,d,f,o)=>pc(x,d,f,{box:[0,0,64,64],ow:3,cast:3,...o});
const BONE='#f3e6ca',RED='#c3202f',PU='#8846a0',INK='#170a1e',FIRE='#ffb347',LI='#c08fce',BD='#a98f78',WINE='#5e1226',COR='#ee5a44';
def('pause',x=>{P(x,'M14 10Q22 6 26 11L27 53Q20 58 13 53Z',BONE);P(x,'M38 11Q44 6 51 10L50 53Q43 58 37 53Z',BONE)});
def('next',x=>{P(x,'M10 24H32V10L58 32L32 54V40H10Q6 32 10 24Z',BONE);ln(x,'M16 32H30',RED,4)});
def('down',x=>P(x,'M10 20H54L32 48Z',BONE));
def('star',x=>P(x,star(32,33,27,12,5),FIRE));
def('nostar',x=>P(x,star(32,33,27,12,5),'#3a1a49'));
def('dot',x=>{P(x,el(32,32,20),RED);fi(x,el(25,25,6),COR)});
def('ring',x=>ln(x,el(32,32,18),BONE,6,{dash:[9,5]}));
def('cross',x=>{ln(x,'M14 14L50 50M50 14L14 50',INK,15);ln(x,'M14 14L50 50M50 14L14 50',COR,8)});
def('check',x=>{ln(x,'M10 34L25 49L54 14',INK,15);ln(x,'M10 34L25 49L54 14',BONE,8)});
def('medal',x=>{P(x,'M20 34L12 60L24 54L30 62L36 40Z',RED);P(x,'M44 34L52 60L40 54L34 62L28 40Z',WINE);P(x,wool(32,26,20,20,12,.16),FIRE);motif(x,32,25,24,WINE,4.5)});
def('lock',x=>{ln(x,'M20 30V20Q22 8 32 8Q42 8 44 20V30',INK,11);ln(x,'M20 30V20Q22 8 32 8Q42 8 44 20V30',BD,5);P(x,'M12 28H52L49 56H15Z',BONE);fi(x,el(32,39,4.5),INK);fi(x,'M30 40H34L36 50H28Z',INK)});
def('book',x=>{P(x,'M8 12Q22 8 32 16Q42 8 56 12V52Q42 48 32 56Q22 48 8 52Z',BONE);ln(x,'M32 16V54',BD,3);for(let i=0;i<4;i++)ln(x,`M14 ${22+i*7}Q20 ${20+i*7} 27 ${23+i*7}M37 ${23+i*7}Q44 ${20+i*7} 50 ${22+i*7}`,PU,2.4);P(x,'M44 9H52V34L48 29L44 34Z',RED,{ow:2})});
def('snd',x=>{P(x,'M10 46Q16 40 16 28Q18 10 32 10Q46 10 46 28Q46 40 52 46Z',FIRE);P(x,el(31,51,6),BD);ln(x,'M55 18Q62 28 56 38M9 18Q2 28 8 38',BONE,4)});
def('mute',x=>{P(x,'M10 46Q16 40 16 28Q18 10 32 10Q46 10 46 28Q46 40 52 46Z',BD);P(x,el(31,51,6),BD);ln(x,'M10 10L54 56',INK,12);ln(x,'M10 10L54 56',COR,6)});
def('paint',x=>{for(const[a,b,c]of[[24,24,'#c3202f'],[42,28,'#ffb347'],[30,44,'#8846a0']])ART.pc(x,ART.wool(a,b,15,14,9,.12),c,{ow:3,cast:2,box:[0,0,64,64]})});
  def('face',x=>{ART.pc(x,ART.el(32,34,24,23),'#f3e6ca',{ow:3,cast:2,box:[0,0,64,64]});ART.fi(x,ART.star(32,22,9,4,5),'#c3202f');for(const a of[22,42])ART.fi(x,ART.el(a,38,4,5),'#170a1e')});
  def('flip',x=>{const h='#f3e6ca';ART.pc(x,'M28 12L6 32L28 52V40H29V24H28Z',h,{ow:3,cast:2,box:[0,0,64,64]});ART.pc(x,'M36 12L58 32L36 52V40H35V24H36Z','#c3202f',{ow:3,cast:2,box:[0,0,64,64]})});
  def('dodge',x=>{P(x,'M8 44Q10 16 38 14L36 6L58 20L38 34L39 26Q22 28 20 46Q14 52 8 44Z',LI);ln(x,'M24 54Q40 56 52 44M34 60Q48 60 56 54',BONE,3.5)});
def('hammer',x=>{ln(x,'M22 56L38 24',INK,13);ln(x,'M22 56L38 24',BD,7);P(x,'M22 12L48 6L58 24L48 30L40 24L28 28Z',BONE);ln(x,'M25 54L29 47',RED,6)});
def('gift',x=>{P(x,'M10 26H54V56H10Z',RED);P(x,'M7 18H57V28H7Z',WINE);ln(x,'M32 18V56',BONE,6);P(x,'M32 18Q14 16 18 8Q28 2 32 18Q36 2 46 8Q50 16 32 18Z',BONE,{ow:2.4})});
def('fire',x=>{P(x,'M32 4Q54 24 50 44Q46 60 32 60Q18 60 14 44Q14 32 22 22Q26 32 30 30Q26 18 32 4Z',COR);fi(x,'M32 28Q44 40 40 50Q37 57 32 57Q24 57 24 48Q24 40 30 36Q31 42 34 42Z',FIRE)});
// the eight curses
def('u_murekkep',x=>{P(x,'M4 34Q24 18 42 16Q60 18 60 34Q58 50 40 50Q20 46 4 34Z',PU);fi(x,el(45,29,6,5),BONE);fi(x,el(46,30,2.6),INK);ln(x,'M8 46H22M4 22H20',LI,4)});
def('u_karga',x=>{for(const[a,b,s]of[[4,8,1],[24,28,1.15],[2,38,.8]]){x.save();x.translate(a,b);x.scale(s,s);P(x,'M2 14Q10 6 16 10Q18 0 28 0Q26 8 30 9L38 12L30 15Q20 24 2 14Z',INK,{line:BONE,ow:2});fi(x,el(27,8,2),RED);x.restore()}});
def('u_diken',x=>{for(let i=0;i<8;i++){x.save();x.translate(32,32);x.rotate(i*.785);P(x,'M-6 -14L0 -31L6 -14Z',COR,{ow:2.4,box:[-8,-32,16,20]});x.restore()}ln(x,el(32,32,14),INK,11);ln(x,el(32,32,14),WINE,6)});
def('u_kat',x=>{P(x,'M6 54L24 14L32 36L42 8L58 52L44 44L32 56L20 44Z',BONE);ln(x,'M24 14L20 44M32 36L32 56M42 8L44 44',BD,2.6)});
def('u_kor',x=>{P(x,wool(32,50,28,9,11,.2),WINE);x.save();x.translate(8,0);x.scale(.75,.82);I.fire(x);x.restore()});
def('u_ninni',x=>{P(x,'M14 44Q20 38 20 28Q22 14 34 14Q46 14 46 28Q46 38 52 44Z',LI);ln(x,'M24 50H42',BONE,4);ln(x,'M40 8H54L40 20H54',INK,8);ln(x,'M40 8H54L40 20H54',BONE,3.5)});
def('u_yun',x=>{P(x,wool(32,33,25,23,11,.2),'#2f1540',{line:LI});ln(x,'M22 30Q32 20 42 30Q46 42 34 42Q26 40 30 33',LI,3.4)});
def('u_bicak',x=>{for(let i=0;i<3;i++){x.save();x.translate(32,32);x.rotate(i*2.094);P(x,'M0 0Q-4 -22 14 -29Q10 -14 20 -6Q10 -2 0 0Z',BONE,{ow:2.4,box:[-6,-30,28,30]});x.restore()}P(x,el(32,32,6),RED,{ow:2})});
// keepsakes
def('r_kasik',x=>{ln(x,'M16 56Q22 40 34 32',INK,13);ln(x,'M16 56Q22 40 34 32',BD,7);P(x,el(42,20,13,16,.7),BONE);fi(x,el(42,20,6,8,.7),BD)});
def('r_yumak',x=>{P(x,el(30,30,23),RED);for(const d of['M10 24Q30 40 52 26','M14 42Q28 22 48 46','M22 10Q42 24 36 52','M8 34Q24 18 46 14'])ln(x,d,'rgba(243,230,202,.6)',2.6);ln(x,'M46 46Q58 52 50 60Q40 62 34 58',RED,4)});
def('r_toz',x=>{P(x,'M16 22Q6 40 12 54Q32 62 52 54Q58 40 48 22Z',BD);ln(x,'M16 22H48',RED,6);P(x,'M20 8L32 20L44 8L36 6L32 12L28 6Z',BONE,{ow:2});motif(x,32,40,26,WINE,4.5)});
def('r_zil',x=>{ln(x,'M32 4V14',INK,6);P(x,'M20 18Q32 4 44 18L52 46H12Z',BD);P(x,'M8 46H56V54H8Z',FIRE);fi(x,el(32,58,5),INK);ln(x,'M22 30L28 26M36 40L42 34M18 40L24 42',WINE,3)});
def('r_dugme',x=>{P(x,el(32,32,26),PU);ln(x,el(32,32,18),LI,3);for(const[a,b]of[[25,25],[39,25],[25,39],[39,39]])fi(x,el(a,b,4),INK);ln(x,'M25 25L39 39M39 25L25 39',BONE,3)});
def('r_tuy',x=>{P(x,'M12 56Q10 24 40 8Q56 4 56 10Q58 34 28 48Z',INK,{line:LI});ln(x,'M10 58Q28 36 52 12',BONE,3);for(let i=0;i<4;i++)ln(x,`M${22+i*7} ${44-i*8}l10 -2M${22+i*7} ${44-i*8}l-3 -9`,LI,2)});
def('r_hashas',x=>{ln(x,'M32 60Q28 46 32 34',INK,8);ln(x,'M32 60Q28 46 32 34',LI,3.5);P(x,el(32,24,17,16),PU);P(x,'M16 10L24 13L28 5L32 12L36 5L40 13L48 10L44 18H20Z',BONE,{ow:2.4});ln(x,'M24 20V36M32 20V40M40 20V36','rgba(23,10,30,.45)',2.4)});
def('r_kese',x=>{P(x,'M20 20Q4 40 12 54Q32 62 52 54Q60 40 44 20Z',BONE);P(x,'M20 8L28 20H36L44 8L32 12Z',BD,{ow:2.4});ln(x,'M20 21H44',RED,5);for(const[a,b]of[[24,40],[34,46],[40,34],[30,32]])fi(x,el(a,b,2.4),BD)});
def('r_islik',x=>{ln(x,'M10 10Q4 30 16 34',RED,3.5);P(x,'M12 30H44Q60 30 60 42Q60 54 46 54Q36 54 34 46L12 42Z',BD);fi(x,el(47,42,6),INK);ln(x,'M16 34H32',BONE,3)});
def('r_goz',x=>{P(x,'M4 32Q32 6 60 32Q32 58 4 32Z',BONE);P(x,el(32,32,13),FIRE,{ow:2.4});fi(x,el(32,32,5,9),INK);ln(x,'M20 48V58M34 50V62M46 46V54',BONE,4)});
def('r_yuzuk',x=>{ln(x,el(32,36,18),INK,14);ln(x,el(32,36,18),BD,8);for(const a of[-1.2,-.4,.4,1.2,2.4,-2.4]){x.save();x.translate(32,36);x.rotate(a);P(x,'M-4 -20L0 -32L4 -20Z',COR,{ow:2,cast:0,box:[-5,-33,10,14]});x.restore()}});
def('r_cep',x=>{P(x,'M12 10H52V44Q32 62 12 44Z',PU);ln(x,'M18 16H46V41Q32 54 18 41Z',BONE,2.4,{dash:[5,4]});P(x,'M24 2Q40 4 36 16Q30 24 24 14Z',RED,{ow:2.4})});
// cards: one emblem each
const cardArt={kalp:x=>{heart(x,32,34,26);ln(x,'M24 26H40M32 18V34',BONE,4)},yarim:x=>{heart(x,32,34,26);ln(x,'M32 16L28 30L36 38L32 52',BONE,4,{dash:[5,4]})},bileyi:x=>{P(x,'M8 44L44 20L56 30L22 56Z',BD);ln(x,'M10 16L34 34',INK,11);ln(x,'M10 16L34 34',BONE,5);for(const[a,b]of[[44,12],[52,18],[38,8]])fi(x,star(a,b,6,2,4),FIRE)},
  ruzgar:x=>{for(const d of['M6 20Q34 14 42 18Q54 18 50 8Q44 4 42 10','M4 34H46Q62 34 58 46Q52 54 46 46','M10 48H30Q40 50 36 58'])ln(x,d,INK,9),ln(x,d,BONE,4)},ay:x=>{P(x,'M40 4Q8 8 10 34Q14 62 48 58Q24 46 24 30Q26 12 40 4Z',BONE);fi(x,el(40,30,5),RED)},gunes:x=>{P(x,star(32,32,30,20,12),FIRE);P(x,el(32,32,15),'#ffe08a',{ow:2.4});ln(x,'M24 36Q32 44 40 36',WINE,3.4);fi(x,el(27,28,2.6),WINE);fi(x,el(37,28,2.6),WINE)},
  diken:x=>{ln(x,'M4 48Q20 30 34 44Q48 58 60 30',INK,12);ln(x,'M4 48Q20 30 34 44Q48 58 60 30',WINE,7);for(const[a,b,r]of[[14,38,-.4],[30,40,.3],[46,50,3],[54,38,-1]]){x.save();x.translate(a,b);x.rotate(r);P(x,'M-5 0L0 -17L5 0Z',BONE,{ow:2,box:[-6,-18,12,19]});x.restore()}},
  ofke:x=>{P(x,'M14 28H46Q52 56 30 56Q8 56 14 28Z',RED);P(x,'M44 32Q60 30 58 18L52 18Q52 26 42 28Z',RED,{ow:2.4});ln(x,'M20 28Q20 14 30 14Q40 14 40 28',BD,5);ln(x,'M24 10Q20 4 26 2M36 10Q42 6 38 2',BONE,3.4)},
  dolu:x=>{P(x,'M14 26H50L54 54Q32 62 10 54Z',INK,{line:LI});P(x,'M20 16H44V26H20Z',BD,{ow:2.4});P(x,'M26 30Q34 40 34 44Q32 50 26 48Q22 44 26 30Z',PU,{ow:2});ln(x,'M44 4L34 20',BONE,4)},iki:x=>{for(const a of[18,46]){P(x,el(a,30,13,16),PU);fi(x,el(a-4,26,3),BONE);fi(x,el(a+4,26,3),BONE);ln(x,`M${a-5} 36Q${a} 40 ${a+5} 36`,BONE,3)}ln(x,'M18 48Q32 62 46 48',RED,4)},
  sis:x=>{for(let i=0;i<4;i++){P(x,`M${6+i%2*6} ${14+i*12}Q22 ${6+i*12} 36 ${13+i*12}Q50 ${18+i*12} ${56+i%2*4} ${12+i*12}V${20+i*12}Q44 ${26+i*12} 30 ${21+i*12}Q18 ${16+i*12} ${6+i%2*6} ${22+i*12}Z`,i%2?LI:BONE,{ow:2,cast:0})}},
  iz:x=>{for(const[a,b,s]of[[20,40,.7],[40,26,.55],[46,46,.4]]){x.save();x.translate(a-32*s,b-32*s);x.scale(s,s);I.fire(x);x.restore()}ln(x,'M4 58Q24 58 34 46',BONE,3,{dash:[4,5]})},
  son:x=>{ln(x,'M6 12Q40 6 30 30Q20 52 58 54',INK,9);ln(x,'M6 12Q40 6 30 30Q20 52 58 54',RED,4.5);P(x,'M44 6L58 20L30 40L24 34Z',BONE,{ow:2.4});fi(x,el(50,14,2.6),INK)},
  cimri:x=>{for(const[a,b]of[[22,44],[40,36]]){P(x,`M${a-14} ${b+4}L${a+8} ${b-18}Q${a+4} ${b-28} ${a+14} ${b-24}Q${a+22} ${b-16} ${a+12} ${b-14}L${a-10} ${b+8}Q${a-8} ${b+18} ${a-16} ${b+14}Q${a-22} ${b+6} ${a-14} ${b+4}Z`,BONE,{ow:2.4})}},
  kasik:x=>{I.r_kasik(x);fi(x,el(14,16,5),RED);fi(x,el(22,10,3),FIRE)},yelken:x=>{ln(x,'M6 58L48 16',INK,13);ln(x,'M6 58L48 16',BD,7);P(x,'M40 6Q58 4 58 24L50 18L44 26L38 18Z',BONE);ln(x,'M52 40H62M46 50H60',LI,3.4)},
  buz:x=>{for(let i=0;i<3;i++){x.save();x.translate(32,32);x.rotate(i*1.047);ln(x,'M0 -28V28M-8 -20L0 -12L8 -20M-8 20L0 12L8 20',INK,9);ln(x,'M0 -28V28M-8 -20L0 -12L8 -20M-8 20L0 12L8 20','#d8e8ff',4);x.restore()}},
  igne:x=>{P(x,'M46 4L58 6L20 56L8 60L12 48Z',BD);fi(x,el(47,14,3,6,.7),INK);ln(x,'M47 14Q20 6 16 26Q14 40 30 34',RED,3)},sofra:x=>{P(x,el(32,44,28,13),BD);P(x,'M16 34H48Q46 50 32 50Q18 50 16 34Z',RED);fi(x,el(32,34,16,4),FIRE);ln(x,'M24 24Q20 16 26 10M38 24Q34 16 40 10',BONE,3.4)},
  kabuk:x=>{P(x,'M6 50Q4 10 32 8Q60 10 58 50Z',BD);for(const d of['M32 8V50','M18 14Q22 34 12 50','M46 14Q42 34 52 50'])ln(x,d,WINE,3);P(x,'M4 48H60V56H4Z',BONE,{ow:2.4})},
  deprem:x=>{P(x,'M20 6H44L40 34H50L32 52L14 34H24Z',BONE);ln(x,'M4 56L16 50L24 60L34 52L44 60L52 50L60 56',INK,8);ln(x,'M4 56L16 50L24 60L34 52L44 60L52 50L60 56',FIRE,3.5)},
  surat:x=>{P(x,'M36 4L12 36H28L22 60L52 24H36L46 4Z',FIRE)},borc:x=>{heart(x,26,34,20);ln(x,'M26 20L22 34L30 40L26 52',BONE,3.4);P(x,'M44 8L58 8L56 34L50 40L44 34Z',BD,{ow:2.4});ln(x,'M51 12V30',INK,3)},
  donus:x=>{ln(x,'M48 16Q30 2 16 18Q4 36 18 50Q34 62 50 50Q58 42 56 32',INK,13);ln(x,'M48 16Q30 2 16 18Q4 36 18 50Q34 62 50 50Q58 42 56 32',BONE,7);P(x,'M40 4L60 8L52 26Z',RED,{ow:2.4})}};
function heart(x,a,b,r){P(x,`M${a} ${b+r*.85}L${a-r*.82} ${b}Q${a-r*1.15} ${b-r*.8} ${a-r*.4} ${b-r*.8}Q${a-r*.08} ${b-r*.72} ${a} ${b-r*.38}Q${a+r*.08} ${b-r*.72} ${a+r*.4} ${b-r*.8}Q${a+r*1.15} ${b-r*.8} ${a+r*.82} ${b}Z`,RED)}
for(const k in cardArt)def('c_'+k,cardArt[k]);
// what the bell remembers, where no building stands for it
def('t_bereket',x=>{for(const[a,b]of[[18,24],[32,12],[46,24]]){ln(x,`M${a} 58V${b+10}`,INK,6);ln(x,`M${a} 58V${b+10}`,FIRE,2.6);for(let i=0;i<3;i++)for(const s of[-1,1])P(x,el(a+s*5,b+i*8,3.4,5.6,s*.6),FIRE,{ow:2,cast:0})}ln(x,'M10 46Q32 54 54 46',RED,6)});
def('t_imece',x=>{for(const[a,c]of[[14,PU],[50,RED],[32,BONE]]){const b=a===32?16:26;P(x,el(a,b,9),c);P(x,`M${a-11} ${b+30}Q${a-11} ${b+10} ${a} ${b+10}Q${a+11} ${b+10} ${a+11} ${b+30}Z`,c)}});
def('t_ikikart',x=>{x.save();x.translate(20,34);x.rotate(-.24);P(x,'M-13 -22H13V22H-13Z',PU);motif(x,0,0,18,BONE,4);x.restore();x.save();x.translate(42,34);x.rotate(.2);P(x,'M-13 -22H13V22H-13Z',BONE);motif(x,0,0,18,RED,4);x.restore()});

const cache={};
function ico(n){if(cache[n])return cache[n];const f=I[n];if(!f)return'';const c=canvas(96,96),x=c.getContext('2d');x.scale(1.5,1.5);f(x);Pics.set('s-'+n,c);return cache[n]=Pics.of('s-'+n)}

// ---------------------------------------------------------------- put it all on the page
function init(){const felt=tile('#2b1337',11,{blot:34,fibre:900,deep:.16}),bone=tile('#ecdcbc',23,{blot:30,fibre:640,deep:.07,grain:16,hair:.3}),night=tile('#1b0b24',31,{blot:40,fibre:700,deep:.2});
  const panelF=hollow(frame(felt,{seed:5}),46),boneF=hollow(frame(bone,{seed:8,stitch:'#8a1a2a',knot:'#c3202f',edge:'rgba(120,80,40,.3)'}),46),tagF=hollow(frame(felt,{seed:13,corner:0,j:3.4}),34);
  const red=button('#a81b2a',3),pur=button('#4c2262',7),pale=button('#ead9b8',9,{stitch:'rgba(138,26,42,.7)'}),dim=button('#3a2c40',4,{stitch:'rgba(243,230,202,.3)'});
  const strip=band(),stick=patch('#2b1337',41),knob=patch('#e3cfa8',43),p0=patch('#7d1a30',51),p1=patch('#4c2262',52),barB=button('#160820',15,{stitch:'rgba(243,230,202,.25)'});
  const css=`
.p{background:${url('felt',felt)} padding-box;border:17px solid transparent!important;border-image:${url('panelF',panelF)} 46 / 17px round!important;outline:0!important;border-radius:0!important;box-shadow:none!important}
#res,#hp,#goal,#gear{border-width:9px!important;border-image:${url('tagF',tagF)} 34 / 9px round!important}
#gear{width:46px;height:46px}#gear img{width:24px;height:24px}
.card.p{padding:2px 4px}
#talk.p{background-image:${url('bone',bone)};border-image:${url('boneF',boneF)} 46 / 17px round!important;padding:0 6px}
.btn{background:none!important;border:11px solid transparent!important;border-image:${url('pur',pur)} 24 fill / 11px stretch!important;box-shadow:none!important;border-radius:0!important;padding:0 8px!important;min-height:44px;color:#f3e6ca}
.btn.go{border-image:${url('red',red)} 24 fill / 11px stretch!important}
.btn.on{border-image:${url('pale',pale)} 24 fill / 11px stretch!important;color:#3a0d18}
.btn:disabled{border-image:${url('dim',dim)} 24 fill / 11px stretch!important;opacity:.62}
.btn:active:not(:disabled){transform:translate(1px,2px);filter:brightness(1.18)}
.btn img{display:inline-block;width:22px;height:22px;vertical-align:middle}
#pad button{background:${url('p1',p1)} center/100% 100% no-repeat!important;border:0!important;outline:0!important;box-shadow:none!important}
#pad #b0{background-image:${url('p0',p0)}!important}
#pad button:active,#pad button.down{filter:brightness(1.3);transform:scale(.95)}
#stick{border:0;background:${url('stick',stick)} center/100% no-repeat;opacity:.88}
#stick i{border:0;background:${url('knob',knob)} center/100% no-repeat}
#veil{background:linear-gradient(#170a1e99,#170a1ec4)}
#veil.full{background:${url('night',night)}}
#veil.low{background:linear-gradient(#170a1e00 45%,#170a1ee0)}
.card h2,.tarot b{letter-spacing:.3px}
.card h2{padding-bottom:20px;background:${url('strip',strip)} center bottom/auto 18px repeat-x}
.card{scrollbar-width:thin;scrollbar-color:#8846a0 transparent}
.it{border-bottom:0;background:linear-gradient(90deg,#0000,#f3e6ca44 20%,#f3e6ca44 80%,#0000) bottom/100% 1px no-repeat}
.tarot{background:${url('bone',bone)};border:12px solid transparent;border-image:${url('boneF',boneF)} 46 / 12px round;outline:0;border-radius:0;box-shadow:none;filter:drop-shadow(4px 7px 3px #0009);padding:4px}
.tarot:active{transform:translateY(-4px)}
.tree button{border:8px solid transparent;border-image:${url('pur',pur)} 24 fill / 8px stretch;background:none;border-radius:0;padding:0}
.tree button.got{border-image:${url('pale',pale)} 24 fill / 8px stretch}.tree button.can{border-image:${url('red',red)} 24 fill / 8px stretch}.tree button.shut{border-image:${url('dim',dim)} 24 fill / 8px stretch}
.tree button img{width:34px;height:34px;object-fit:contain;margin:0 auto}
.bar i,#ink,#boss i,.meter{border:5px solid transparent;border-image:${url('barB',barB)} 24 fill / 5px stretch;background:none;border-radius:0;height:18px;overflow:visible}
.bar s,#ink i,#boss s{box-shadow:inset 0 2px 0 #fff4,inset 0 -3px 0 #0006;background-image:repeating-linear-gradient(115deg,#0000 0 5px,#0003 5px 7px)!important;height:100%}
#ink{height:18px}#boss i{height:22px}
.ware{border:8px solid transparent;border-image:${url('pur',pur)} 24 fill / 8px stretch;padding:0 2px}.ware.shut{border-image:${url('dim',dim)} 24 fill / 8px stretch}.ware:active:not(:disabled){transform:translate(1px,2px)}
.leaf{border:9px solid transparent;border-image:${url('boneF',boneF)} 46 / 9px round;background:${url('bone',bone)}}
#mapb{width:46px;height:46px;border-width:9px!important;border-image:${url('tagF',tagF)} 34 / 9px round!important;display:grid;place-items:center}#mapb img{width:26px;height:26px}
.foc{outline:3px solid #ffb347!important;outline-offset:1px}
h2.sec{font-size:17px;margin-top:8px;background:none!important;padding-bottom:2px!important}
.note{border:9px solid transparent;border-image:${url('boneF',boneF)} 46 / 9px round;background:${url('bone',bone)};color:#2b0d20;padding:2px 6px;text-align:left;margin:4px 0}
`;
  const s=document.createElement('style');s.textContent=css;document.head.appendChild(s)}
return{init,ico,def,has:n=>!!I[n],tile,torn,band}
})();
