/* Katmer, the pen: everything is drawn as if printed from a wood block, thick ink first, then flat colour with one shade and one light. */
'use strict';
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,TAU=Math.PI*2,PI=Math.PI,clamp=(v,a,b)=>v<a?a:v>b?b:v,mix=(a,b,k)=>a+(b-a)*k;
const INK='#1d1230',PAPER='#f7ecd6',MAD='#cf3a33',IND='#31469f',SAF='#f2ad2e',TEAL='#1f8d88',PLUM='#74316f',LEAF='#4f9c4b',COP='#c66f3f',CREAM='#fbf4e2',WOODC='#a5683a',STEEL='#b9c3d4',GOLDC='#e9b43c',ROSE='#ec8fa0';
const SUITC=['#28326f','#c92f35','#e2741c','#17756a'];
/** A pen on a canvas; one unit is whatever the page is scaled to. */
class Pen{constructor(x){this.x=x;this.w=2.7}
  path(d){return typeof d==='string'?new Path2D(d):d}
  /** A filled shape with its ink, its shade (lower right) and its light (upper left). o: w ink width, n no shade, c no ink */
  s(d,f,o={}){const x=this.x,p=this.path(d);x.fillStyle=f;x.fill(p);if(!o.n){const k=o.k||1;x.save();x.clip(p);for(const[dx,dy,c]of[[-3.6*k,-4.2*k,'#1d123044'],[2.4*k,2.8*k,'#ffffff4d']]){const q=new Path2D();q.rect(-300,-300,900,900);q.addPath(p,new DOMMatrix([1,0,0,1,dx,dy]));x.fillStyle=c;x.fill(q,'evenodd')}x.restore()}if(!o.c){x.strokeStyle=INK;x.lineWidth=o.w||this.w;x.lineJoin=x.lineCap='round';x.stroke(p)}return this}
  e(a,b,rx,ry,f,r=0,o){const p=new Path2D();p.ellipse(a,b,rx,ry??rx,r||0,0,TAU);return this.s(p,f,o)}
  /** A rod: ink, then the colour on it. */
  l(d,c,w=4,o={}){const x=this.x,p=this.path(d);x.lineJoin=x.lineCap=o.b?'butt':'round';x.strokeStyle=INK;x.lineWidth=w+this.w*1.7;x.stroke(p);x.strokeStyle=c;x.lineWidth=w;x.stroke(p);if(w>4){x.save();x.translate(-w*.14,-w*.16);x.strokeStyle='#ffffff40';x.lineWidth=w*.28;x.stroke(p);x.restore()}return this}
  k(d,w=2,c=INK){const x=this.x;x.lineJoin=x.lineCap='round';x.strokeStyle=c;x.lineWidth=w;x.stroke(this.path(d));return this}
  d(a,b,r,c=INK,r2){const x=this.x;x.fillStyle=c;x.beginPath();x.ellipse(a,b,r,r2??r,0,0,TAU);x.fill();return this}
  /** An eye with a glint. */
  y(a,b,r=2.6){return this.d(a,b,r).d(a-r*.3,b-r*.35,r*.36,'#fff')}
  at(a,b,r,z,f,zy){const x=this.x;x.save();x.translate(a,b);if(r)x.rotate(r);x.scale(z,zy??z);f();x.restore();return this}
  /** The same drawn twice, right and left of a line. */
  two(cx,f){f();const x=this.x;x.save();x.translate(2*cx,0);x.scale(-1,1);f();x.restore();return this}}

// ---- the lettering of the game: a hand cut alphabet of rods, ten units high
const ABC={A:[8,'M0 10L3 0H5L8 10M1.6 6.9H6.4'],B:[7,'M0 0H4Q6.4 0 6.4 2.3Q6.400 4.700 4 4.700H0M4 4.700Q7 4.700 7 7.300Q7 10 4 10H0V0'],C:[7,'M7 2.200Q6 0 3.700 0Q0 0 0 5Q0 10 3.700 10Q6 10 7 7.800'],D:[7.400,'M0 0H3Q7.400 0 7.400 5Q7.400 10 3 10H0Z'],E:[6,'M6 0H0V10H6M0 4.900H4.800'],F:[6,'M6 0H0V10M0 5H4.800'],G:[7.400,'M7 2Q6 0 3.800 0Q0 0 0 5Q0 10 3.800 10Q7.400 10 7.400 5.600H4.400'],H:[7,'M0 0V10M7 0V10M0 4.900H7'],I:[1,'M.5 0V10'],J:[5.600,'M5.600 0V7Q5.600 10 2.800 10Q.6 10 0 7.800'],K:[7,'M0 0V10M7 0L.4 5.600M2.700 3.900L7 10'],L:[5.800,'M0 0V10H5.800'],M:[9,'M0 10V0L4.500 6L9 0V10'],N:[7.400,'M0 10V0L7.400 10V0'],O:[8,'M4 0Q8 0 8 5Q8 10 4 10Q0 10 0 5Q0 0 4 0Z'],P:[6.800,'M0 10V0H4Q6.800 0 6.800 2.900Q6.800 5.800 4 5.800H0'],Q:[8,'M4 0Q8 0 8 5Q8 10 4 10Q0 10 0 5Q0 0 4 0ZM5 7L8.200 10.900'],R:[7,'M0 10V0H4Q6.800 0 6.800 2.700Q6.800 5.400 4 5.400H0M3.800 5.400L7 10'],S:[6.600,'M6.400 1.900Q5.400 0 3.400 0Q.3 0 .3 2.500Q.3 4.300 3.300 4.900Q6.600 5.500 6.600 7.500Q6.600 10 3.300 10Q.8 10 0 8'],T:[7,'M0 0H7M3.500 0V10'],U:[7.200,'M0 0V6.400Q0 10 3.600 10Q7.200 10 7.200 6.400V0'],V:[8,'M0 0L4 10L8 0'],W:[11,'M0 0L2.800 10L5.500 2.200L8.200 10L11 0'],X:[7.400,'M0 0L7.400 10M7.400 0L0 10'],Y:[7.600,'M0 0L3.800 5.200L7.600 0M3.800 5.200V10'],Z:[6.600,'M0 0H6.600L0 10H6.600'],
  0:[7,'M3.500 0Q7 0 7 5Q7 10 3.500 10Q0 10 0 5Q0 0 3.500 0Z'],1:[4,'M0 2.200L3 0V10'],2:[6.600,'M.2 2.700Q.6 0 3.300 0Q6.400 0 6.400 2.800Q6.400 4.600 4 6.600L0 10H6.600'],3:[6.600,'M.3 0H6L3 3.900Q6.600 3.900 6.600 6.900Q6.600 10 3.200 10Q.7 10 0 7.900'],4:[7.200,'M5.200 10V0L0 7.100H7.200'],5:[6.600,'M6 0H.9L.4 4.400Q1.600 3.600 3.200 3.600Q6.600 3.600 6.600 6.800Q6.600 10 3.200 10Q.8 10 0 8'],6:[6.800,'M5.600 0Q0 2.300 0 6.800Q0 10 3.400 10Q6.800 10 6.800 6.800Q6.800 3.900 3.700 3.900Q1.200 3.900 .3 5.800'],7:[6.400,'M0 0H6.400L2.300 10'],8:[6.800,'M3.400 4.600Q.5 4.200 .5 2.300Q.5 0 3.400 0Q6.300 0 6.300 2.300Q6.300 4.200 3.400 4.600Q0 5 0 7.400Q0 10 3.400 10Q6.800 10 6.800 7.400Q6.800 5 3.400 4.600Z'],9:[6.800,'M1.200 10Q6.800 7.700 6.800 3.200Q6.800 0 3.400 0Q0 0 0 3.200Q0 6.100 3.100 6.100Q5.600 6.100 6.500 4.200'],
  '×':[6,'M0 3L6 9M6 3L0 9'],'+':[6,'M3 2.600V9M0 5.800H6'],'−':[5,'M0 5.800H5'],'-':[3.400,'M0 5.800H3.400'],'.':[1,'M.5 9.800V10'],',':[1.200,'M.9 9.600L0 11.600'],'/':[5.400,'M5.400 0L0 10'],'%':[8.600,'M7.400 0L1.200 10M1.700 .2Q3.300 .2 3.300 2Q3.300 3.800 1.700 3.800Q.1 3.800 .1 2Q.1 .2 1.700 .2ZM6.900 6.200Q8.500 6.200 8.500 8Q8.500 9.800 6.900 9.800Q5.300 9.800 5.300 8Q5.300 6.200 6.900 6.200Z'],'!':[1,'M.5 0V6.200M.5 9.800V10'],'?':[6,'M0 2.200Q.4 0 3 0Q6 0 6 2.500Q6 4.300 3 5.600V6.700M3 9.800V10'],':':[1,'M.5 3.600V3.800M.5 9.200V9.400'],"’":[1,'M.8 0L.2 2'],"'":[1,'M.5 0V2'],'·':[1.400,'M.7 5.200V5.400'],'…':[7,'M.5 9.800V10M3.500 9.800V10M6.500 9.800V10'],'&':[7.600,'M7.400 10L1.600 3.300Q.4 0 3.200 0Q6 .2 4.700 2.900L1.400 5.300Q-.6 7 .5 8.900Q3.800 11.600 7.200 5.600']};
ABC['İ']=[1,'M.5 0V10M.5-3V-2.800'];ABC['Ç']=[7,ABC.C[1]+'M3.800 10.300L2.900 13'];ABC['Ş']=[6.6,ABC.S[1]+'M3.500 10.300L2.600 13'];ABC['Ğ']=[7.4,ABC.G[1]+'M1.900-3.400Q3.700-1.300 5.500-3.400'];ABC['Ö']=[8,ABC.O[1]+'M2.300-2.900V-2.700M5.700-2.900V-2.700'];ABC['Ü']=[7.2,ABC.U[1]+'M2-2.900V-2.700M5.200-2.900V-2.700'];ABC['Â']=[8,ABC.A[1]+'M2.300-2L4-3.700L5.700-2'];ABC['Û']=[7.2,ABC.U[1]+'M2-2L3.600-3.700L5.200-2'];ABC['Î']=[1,'M.5 0V10M-1.200-2L.5-3.700L2.200-2'];
const caps=s=>s.toLocaleUpperCase(TR?'tr':'en');

// ---- suits, in a box of -1..1
const SUITP=['M0-1.050C.34-.6 1-.25 1 .28C1 .92.22.94 .06.42Q.1.8.42 1H-.42Q-.1.8-.06.42C-.22.94-1 .92-1 .28C-1-.25-.34-.6 0-1.050Z','M0 1C-.34.55-1 .15-1-.38C-1-1-.2-1.060 0-.44C.2-1.060 1-1 1-.38C1 .15.34.55 0 1Z','M0-1.080Q.3-.45.8 0Q.3.45 0 1.080Q-.3.45-.8 0Q-.3-.45 0-1.080Z','M-.17-.06A.47.47 0 1 1 .17-.06A.47.47 0 1 1 .1.45Q.14.8.42 1H-.42Q-.14.8-.1.45A.47.47 0 1 1-.17-.06Z'];
function suitAt(P,s,x,y,r,o={}){const c=P.x;c.save();c.translate(x,y);if(o.f)c.rotate(PI);c.scale(r,r);const p=new Path2D(SUITP[s]);c.fillStyle=o.c||SUITC[s];c.fill(p);if(r>9){c.save();c.clip(p);const q=new Path2D();q.rect(-4,-4,8,8);q.addPath(p,new DOMMatrix([1,0,0,1,-.13,-.15]));c.fillStyle='#0003';c.fill(q,'evenodd');const v=new Path2D();v.rect(-4,-4,8,8);v.addPath(p,new DOMMatrix([1,0,0,1,.1,.12]));c.fillStyle='#ffffff55';c.fill(v,'evenodd');c.restore()}if(o.w){c.strokeStyle=INK;c.lineWidth=o.w/r;c.lineJoin='round';c.stroke(p)}c.restore()}
/** Words cut in the alphabet above, straight on a canvas (corner numbers, the cover). */
function word(P,s,x,y,h,c,o={}){const g=P.x,k=h/10,b=o.b||2.5,sp=o.sp??(b+1.1);let w=0;for(const q of s)w+=q===' '?4:(ABC[q]||ABC['?'])[0]+sp;w-=sp;let a=x-w*k*(o.a||0);for(const pass of o.ink===0?[1]:[0,1]){let u=a;for(const q of s){if(q===' '){u+=4*k;continue}const G=ABC[q]||ABC['?'];g.save();g.translate(u,y);g.scale(k,k);g.lineJoin=g.lineCap=o.r?'round':'square';g.lineJoin='round';g.strokeStyle=pass?c:o.ic||INK;g.lineWidth=pass?b:b+(o.ow||1.9);g.stroke(new Path2D(G[1]));g.restore();u+=(G[0]+sp)*k}}return w*k}

// ---- faces: one way of drawing people, for the court cards and for those who keep the tables
/** A head and shoulders in a box 100 wide with the chin at about 62. o: skin hair cut(0 short 1 long 2 bald 3 bun 4 curls 5 plait) hat beard tash specs brow mouth coat trim old ear thin */
function bust(P,o){const x=P.x,sk=o.skin||'#e9b98e',hr=o.hair||'#3a2320',th=o.thin||0,W=19-th*2.5+(o.wide||0),ct=o.coat||IND,tr=o.trim||SAF;
  if(o.cut===1)P.s(`M${50-W-6} 34Q${50-W-9} 74 ${50-W-5} 86L${50+W+5} 86Q${50+W+9} 74 ${50+W+6} 34Q50 4 ${50-W-6} 34Z`,hr);
  if(o.cut===4)for(const[a,b,r]of[[28,34,9],[26,46,9],[29,57,8],[72,34,9],[74,46,9],[71,57,8],[36,22,10],[64,22,10],[50,17,11]])P.e(a,b,r,r,hr);
  if(o.cut===3)P.e(50,10,10,9,hr);
  // shoulders and coat
  P.s(`M6 104Q8 82 26 77L42 71H58L74 77Q92 82 94 104Z`,ct);
  if(o.stripe)for(let i=0;i<7;i++)P.k(`M${14+i*12} ${i===0||i===6?88:80}V104`,2.6,o.stripe);
  if(o.fur)P.s('M36 72Q30 86 38 104H62Q70 86 64 72L58 78Q50 92 42 78Z',o.fur);
  // neck
  P.s(`M42 56V72Q50 82 58 72V56Z`,sk,{k:.6});P.d(50,64,8,'#1d123030',4.500);
  if(!o.fur)P.s('M41 69L50 84L59 69L65 73L54 94L50 88L46 94L35 73Z',tr,{k:.6});
  if(o.tie)P.s('M50 82L55 88L53 104H47L45 88Z',o.tie,{k:.6});
  if(o.scarf)P.s('M36 68Q50 82 64 68L68 77Q50 93 32 77Z',o.scarf);
  // ears, head
  P.two(50,()=>{P.e(50-W-1,42,3.600,5.600,sk,.1,{k:.5});if(o.ear)P.e(50-W-2,50,2.200,2.800,o.ear,0,{w:1.6,k:.4})});
  P.s(`M${50-W} 36Q${50-W} 20 50 20Q${50+W} 20 ${50+W} 36Q${50+W} 50 ${50+W*.62} 57Q50 ${66+(o.long||0)} ${50-W*.62} 57Q${50-W} 50 ${50-W} 36Z`,sk,{k:.8});
  // cheeks
  P.d(50-W*.6,48,4,'#e0503030',3);P.d(50+W*.6,48,4,'#e0503030',3);
  if(o.beard)P.s(`M${50-W} 41Q${50-W+2} 47 41 50Q50 46 59 50Q${50+W-2} 47 ${50+W} 41Q${50+W+1} 58 ${58} ${66+(o.blen||0)}Q50 ${72+(o.blen||0)*1.4} 42 ${66+(o.blen||0)}Q${50-W-1} 58 ${50-W} 41Z`,o.beard,{k:.7});
  // eyes
  const eo=o.eyes||0;P.two(50,()=>{if(eo===2)P.k('M38.500 39.500Q42 42 45.500 39.500',2);else{P.s('M37.800 39.500Q42 35.600 46 39.500Q42 42.600 37.800 39.500Z','#fff',{n:1,w:1.5});}});
  if(eo!==2){const lk=o.look||0;P.d(42+lk,39.2,1.9);P.d(58+lk,39.2,1.9);if(eo===1)P.two(50,()=>P.s('M37 39Q42 34.500 46.500 39L46 36Q42 33 37 36.500Z',sk,{n:1,w:1.5}))}
  const bw=o.brow??0,bc=o.old?'#d9d4cc':o.beard||hr;P.k(`M37 ${34-bw}Q41 ${32} 46 ${34.5+bw}`,o.thick||2.6,bc==='#d9d4cc'?bc:bc);P.k(`M63 ${34-bw}Q59 ${32} 54 ${34.5+bw}`,o.thick||2.6,bc);
  // nose, mouth
  P.k(o.nose===1?'M50 38Q48 45 45.500 47.500Q48 50.500 52 49':o.nose===2?'M51 38Q54 44 55.500 47Q52 50 48 48.500':'M50.500 38Q49 45 47 47.500Q49 49.600 52 48.700',2);
  const m=o.mouth||0;if(o.lip)P.s('M44 55Q47 52.800 50 54.200Q53 52.800 56 55Q50 59.500 44 55Z',o.lip,{w:1.4,n:1});else P.k(['M45 55Q50 57.500 55 55','M44.500 56.500Q50 53.500 55.500 56.500','M44 54.500Q50 59.500 56 54.500','M45 55.500H55','M45 56Q51 56.500 56 53.500'][m],2);
  if(o.tash)P.s(o.tash2?'M50 50.500Q43 48 38 53Q35 51 32 52Q38 60 50 54Q62 60 68 52Q65 51 62 53Q57 48 50 50.500Z':'M50 50Q44 49 40 54Q45 56.500 50 53.500Q55 56.500 60 54Q56 49 50 50Z',o.tash,{k:.5});
  if(o.wrinkle){P.k('M38 44Q41 45.500 44 44.500M62 44Q59 45.500 56 44.500M44 28Q50 26.500 56 28',1.2)}
  if(o.mole)P.d(58,51,1.3);
  // hair over the forehead
  if([0,1,3,5].includes(o.cut??0)&&!['veil','hood'].includes(o.hat))P.s(o.cut===0||o.cut==null?`M${50-W-1} 38Q${50-W-4} 14 50 13Q${50+W+4} 14 ${50+W+1} 38Q${50+W-2} 28 ${50+W*.4} 26Q50 24 ${50-W*.5} 28Q${50-W+2} 30 ${50-W-1} 38Z`:`M${50-W-3} 44Q${50-W-6} 13 50 13Q${50+W+6} 13 ${50+W+3} 44Q${50+W-1} 30 50 22Q${50-W+1} 30 ${50-W-3} 44Z`,hr);
  if(o.cut===2){P.k(`M${50-W} 38Q${50-W-3} 32 ${50-W+2} 28`,4,hr);P.k(`M${50+W} 38Q${50+W+3} 32 ${50+W-2} 28`,4,hr);P.k('M42 23Q46 21 50 21.500',1.8,'#fff9')}
  if(o.cut===5){P.l(`M${50+W} 40Q${50+W+7} 60 ${50+W+1} 84`,hr,7);for(let i=0;i<5;i++)P.k(`M${50+W} ${54+i*6}l8 2`,1.6)}
  const H=o.hat,hc=o.hc||MAD,hb=o.hb||SAF;
  if(H==='fez'){P.s('M33 27L37 5H63L67 27Q50 21 33 27Z',hc);P.k('M50 5Q66 3 69 14',2);P.l('M69 14V25',INK,2)}
  if(H==='turban'){P.s('M27 28Q22 6 50 4Q78 6 73 28Q50 18 27 28Z',hc);P.k('M30 20Q46 6 66 8M34 26Q50 12 72 17M28 13Q38 16 44 25',1.8);if(o.gem)P.s('M50 7L55 14L50 22L45 14Z',o.gem,{k:.4});if(o.plume)P.l('M50 9Q48-4 58-8',o.plume,4)}
  if(H==='cap'){P.s('M30 27Q28 10 50 10Q72 10 70 27Q50 21 30 27Z',hc);P.s('M30 27Q50 19 71 27Q74 32 66 32Q50 25 33 31Q27 32 30 27Z',hb||hc,{k:.6})}
  if(H==='brim'){P.s('M34 26L37 8Q50 3 63 8L66 26Z',hc);P.s('M35 20H65L66 26H34Z',hb,{k:.4});P.s('M20 28Q50 18 80 28Q76 34 50 29Q24 34 20 28Z',hc)}
  if(H==='veil'){P.s('M50 7Q20 8 22 44Q22 70 14 90L32 84Q34 74 30 58Q26 26 50 23Q74 26 70 58Q66 74 68 84L86 90Q78 70 78 44Q80 8 50 7Z',hc);P.k('M27 40Q28 20 50 16Q72 20 73 40',1.8,hb)}
  if(H==='hood'){P.s('M50 3Q14 8 20 52Q20 72 10 90L34 86Q28 66 30 46Q32 26 50 22Q68 26 70 46Q72 66 66 86L90 90Q80 72 80 52Q86 8 50 3Z',hc)}
  if(H==='crown'){P.s('M30 27L27 6L39 15L50 2L61 15L73 6L70 27Q50 20 30 27Z',hb);for(const[a,b]of[[38,20],[50,17],[62,20]])P.e(a,b,2.600,2.600,hc,0,{w:1.5,k:.3})}
  if(H==='tiara'){P.s('M31 27Q50 15 69 27L66 17L58 20L50 7L42 20L34 17Z',hb,{k:.6});P.e(50,17,3,3,hc,0,{w:1.5,k:.3})}
  if(H==='helm'){P.s('M29 30Q28 8 50 5Q72 8 71 30Q50 24 29 30Z',hc);P.l('M50 6V-3',hb,4);P.s('M46 24H54V42Q50 45 46 42Z',hc,{k:.4})}
  if(H==='chef'){P.s('M33 27V15Q22 12 28 3Q36-5 43 0Q50-6 58 0Q66-5 72 3Q78 12 67 15V27Q50 22 33 27Z','#fbf7ee');P.k('M42 23V13M50 22V11M58 23V13',1.5)}
  if(H==='band'){P.s('M30 30Q50 20 70 30L70 23Q50 13 30 23Z',hc,{k:.5})}
  if(H==='wool'){P.s('M30 29Q26 4 50 4Q74 4 70 29Q50 22 30 29Z',hc);for(let i=0;i<5;i++)P.k(`M${34+i*8} 25Q${36+i*7} 12 ${44+i*3} 6`,1.4);P.e(50,3,5,5,hb)}
  if(o.specs){x.globalAlpha=.28;P.d(42,40,7,'#cfe8ff');P.d(58,40,7,'#cfe8ff');x.globalAlpha=1;P.k('M35 40a7 7 0 1 0 14 0a7 7 0 1 0-14 0M51 40a7 7 0 1 0 14 0a7 7 0 1 0-14 0M49 39Q50 38 51 39',2,o.specs)}
  if(o.patch){P.s('M51 34Q58 31 65 35Q65 45 58 45Q51 44 51 34Z',INK);P.k('M32 27L66 41',2)}
  if(o.pen)P.l(`M${50+W+3} 30L${50+W-6} 38`,SAF,2.400);if(o.flower){P.at(50+W-1,27,0,1,()=>{for(let i=0;i<5;i++)P.e(Math.cos(i*1.257)*4,Math.sin(i*1.257)*4,3,3,o.flower,0,{w:1.4,k:.3});P.d(0,0,2,SAF)})}
}
// ---- the cards, 170 by 238
const CW=170,CH_=238;
const COURT=[{K:{skin:'#e2aa7c',hat:'turban',hc:'#f3ead6',gem:MAD,plume:TEAL,beard:'#4a3a38',coat:IND,trim:SAF,brow:-1},Q:{skin:'#f0c9a4',cut:1,hair:'#2a1c24',hat:'tiara',hc:IND,hb:GOLDC,lip:'#b22a3a',coat:'#4a5cc0',trim:CREAM,ear:SAF},J:{skin:'#e8b88c',hair:'#2b1d1a',hat:'fez',hc:'#3b4aa0',tash:'#2b1d1a',coat:'#5b6bd0',trim:SAF,look:1.5}},
 {K:{skin:'#d99e70',hat:'crown',hc:MAD,hb:GOLDC,beard:'#8a3a20',tash:'#8a3a20',cut:0,hair:'#8a3a20',coat:MAD,trim:GOLDC},Q:{skin:'#f3cfae',cut:1,hair:'#8a3420',hat:'veil',hc:'#e8606a',hb:GOLDC,lip:'#c22a35',coat:MAD,trim:CREAM},J:{skin:'#edc199',hair:'#6b2f1c',hat:'cap',hc:MAD,hb:'#8c2028',coat:'#e36a5e',trim:CREAM,flower:'#fff2e0',mouth:2}},
 {K:{skin:'#c98d5e',hat:'turban',hc:SAF,gem:TEAL,plume:MAD,beard:'#d8d2c6',tash:'#d8d2c6',old:1,wrinkle:1,coat:'#e2741c',trim:'#fff0c8'},Q:{skin:'#e6b48a',cut:5,hair:'#3a2320',hat:'tiara',hc:'#e2741c',hb:GOLDC,lip:'#b23a2a',coat:'#f09a3a',trim:MAD,ear:TEAL},J:{skin:'#dba678',hair:'#1d1512',cut:4,hat:'band',hc:'#e2741c',coat:SAF,trim:'#b0501a',mouth:4}},
 {K:{skin:'#e0a980',hat:'helm',hc:STEEL,hb:TEAL,beard:'#2c2422',tash:'#2c2422',coat:TEAL,trim:GOLDC,brow:1.500},Q:{skin:'#d9a176',cut:3,hair:'#1f1718',hat:'tiara',hc:TEAL,hb:GOLDC,lip:'#a02838',coat:'#2fa79c',trim:CREAM,ear:GOLDC},J:{skin:'#f0c6a0',hair:'#b5722c',hat:'wool',hc:'#2f8f86',hb:SAF,coat:'#1f7f78',trim:'#f3ead6',mouth:2}}];
const PIPS=[[],[[1,.0],[1,1]],[[1,0],[1,.5],[1,1]],[[0,0],[2,0],[0,1],[2,1]],[[0,0],[2,0],[1,.5],[0,1],[2,1]],[[0,0],[2,0],[0,.5],[2,.5],[0,1],[2,1]],[[0,0],[2,0],[1,.25],[0,.5],[2,.5],[0,1],[2,1]],[[0,0],[2,0],[1,.25],[0,.5],[2,.5],[1,.75],[0,1],[2,1]],[[0,0],[2,0],[0,.333],[2,.333],[1,.5],[0,.667],[2,.667],[0,1],[2,1]],[[0,0],[2,0],[1,.167],[0,.333],[2,.333],[0,.667],[2,.667],[1,.833],[0,1],[2,1]]];
const RANK=['A','2','3','4','5','6','7','8','9','10','J','Q','K'];
function sheet(P,f=PAPER){const x=P.x;const g=x.createLinearGradient(0,0,CW,CH_);g.addColorStop(0,'#fffaf0');g.addColorStop(1,f);x.beginPath();x.roundRect(3,3,CW-6,CH_-6,15);x.fillStyle=g;x.fill();x.save();x.clip();x.globalAlpha=.05;x.strokeStyle='#7a4a20';x.lineWidth=1;let s=7;for(let i=0;i<46;i++){s=s*16807%2147483647;const a=s%CW;s=s*16807%2147483647;const b=s%CH_;x.beginPath();x.moveTo(a,b);x.lineTo(a+14,b+(s%9)-4);x.stroke()}x.restore()}
function edge(P){const x=P.x;x.beginPath();x.roundRect(3,3,CW-6,CH_-6,15);x.strokeStyle=INK;x.lineWidth=3.6;x.stroke()}
function cardFace(P,c){const s=c/13|0,r=c%13,x=P.x;sheet(P);
  if(r>9){const o=COURT[s]['JQK'[r-10]];x.save();x.beginPath();x.roundRect(31,17,CW-62,CH_-34,9);x.fillStyle=['#dbe0f4','#f9dcd4','#fbe6c4','#d3ebe2'][s];x.fill();x.save();x.clip();x.globalAlpha=.5;x.strokeStyle=SUITC[s];x.lineWidth=1.2;for(let a=0;a<24;a++){const u=a/24*TAU;x.beginPath();x.moveTo(CW/2,CH_/2);x.lineTo(CW/2+Math.cos(u)*200,CH_/2+Math.sin(u)*200);x.stroke()}x.globalAlpha=1;
    for(const f of[0,1]){x.save();x.translate(CW/2,CH_/2);if(f)x.rotate(PI);x.beginPath();x.rect(-60,-110,120,110);x.clip();x.translate(-54,-101);x.scale(1.080,1.080);P.w=2.500;bust(P,o);x.restore()}
    P.w=2.7;const q=new Path2D();q.rect(20,CH_/2-6,CW-40,12);P.s(q,SUITC[s],{k:.6});for(let i=0;i<7;i++)P.d(40+i*15,CH_/2,2.6,i%2?SAF:CREAM);x.restore();x.strokeStyle=INK;x.lineWidth=2.4;x.beginPath();x.roundRect(31,17,CW-62,CH_-34,9);x.stroke();x.restore()}
  else if(r===0){x.save();x.translate(CW/2,CH_/2);x.strokeStyle=SUITC[s];x.globalAlpha=.35;x.lineWidth=2;for(let i=0;i<16;i++){x.rotate(PI/8);x.beginPath();x.moveTo(0,-50);x.quadraticCurveTo(9,-62,0,-74);x.quadraticCurveTo(-9,-62,0,-50);x.stroke()}x.restore();suitAt(P,s,CW/2,CH_/2,38,{w:3.4});x.globalAlpha=.9;suitAt(P,s,CW/2,CH_/2-3,11,{c:PAPER});x.globalAlpha=1}
  else for(const[a,b]of PIPS[r]){suitAt(P,s,CW/2+(a-1)*36,40+b*(CH_-80),r>7?14.5:r>5?16:18,{f:b>.5,w:2.2})}
  for(const f of[0,1]){x.save();x.translate(CW/2,CH_/2);if(f)x.rotate(PI);const q=RANK[r];const h=r===9?25:28;if(r>9){x.fillStyle=PAPER;x.beginPath();x.roundRect(-CW/2+8,-CH_/2+8,34,64,10);x.fill()}word(P,q,-CW/2+(r===9?25.5:24.5),-CH_/2+16,h,SUITC[s],{a:.5,b:r===9?2.500:2.900,sp:3.200,ink:0,r:1});suitAt(P,s,-CW/2+24.5,-CH_/2+58,8.8);x.restore()}edge(P)}
/** A stone card has no number: a slab with a rosette cut in it. */
function stoneFace(P){const x=P.x;sheet(P,'#cfcabf');x.save();x.beginPath();x.roundRect(3,3,CW-6,CH_-6,15);x.clip();x.fillStyle='#c3beb4';x.fillRect(0,0,CW,CH_);x.translate(CW/2,CH_/2);for(let i=0;i<8;i++){x.rotate(PI/4);P.s('M0-10Q20-34 0-62Q-20-34 0-10Z',i%2?'#aaa59b':'#d8d3c8')}P.e(0,0,13,13,'#8f8a80');x.restore();P.k('M16 30Q50 46 40 74M150 200Q122 190 128 160',2,'#5d5850');edge(P)}
const BACKC=[['#b8442c','#f2ad2e'],['#c98a1e','#fff0b8'],['#2f7f7a','#e9dfb8'],['#d2603a','#fbe3b0'],['#a5203a','#f4a0a0'],['#5a8a3a','#f0ecc0'],['#8a3a7a','#f4c0dc'],['#a85a30','#ffd2a0'],['#3a86a8','#d4f2f4'],['#c07018','#ffe08a'],['#a08050','#fbeed0'],['#38427a','#f2c25a'],['#5d6480','#d8dcec'],['#6e675e','#d8d0c0'],['#2a2a48','#c8a040']];
/** The back of deck i: its own cut paper pattern. */
function cardBack(P,i){const x=P.x,[a,b]=BACKC[i];sheet(P);x.save();x.beginPath();x.roundRect(13,13,CW-26,CH_-26,9);x.fillStyle=a;x.fill();x.clip();x.translate(CW/2,CH_/2);x.strokeStyle=x.fillStyle=b;x.lineWidth=2.4;const n=i%5,m=i/5|0;
  if(n===0)for(let j=-7;j<8;j++)for(let k=-5;k<6;k++){x.save();x.translate(k*24+(j&1)*12,j*18);x.rotate(m*.4);x.beginPath();x.ellipse(0,0,4+m,8,PI/4*(j&1?1:-1),0,TAU);m===1?x.stroke():x.fill();x.restore()}
  else if(n===1)for(let r=8;r<170;r+=11+m*2){x.beginPath();for(let q=0;q<=48;q++){const u=q/48*TAU,z=r+Math.sin(u*(6+m*2))*(5+m*2);x[q?'lineTo':'moveTo'](Math.cos(u)*z,Math.sin(u)*z)}x.stroke()}
  else if(n===2)for(let j=-6;j<7;j++){x.beginPath();for(let k=-80;k<=80;k+=4)x[k>-80?'lineTo':'moveTo'](k,j*20+Math.sin(k*(.09+m*.03)+j*(1+m))*(8-m));x.stroke();for(let k=-3;k<4;k++){x.beginPath();x.arc(k*28+(j&1)*14,j*20+9,2.5,0,TAU);x.fill()}}
  else if(n===3)for(let j=-5;j<6;j++)for(let k=-3;k<4;k++){x.save();x.translate(k*28,j*28);x.rotate((j+k&1)*PI/2+m*PI/4);for(let q=4;q<15;q+=5){x.beginPath();x.arc(-14,-14,q+3,0,PI/2);x.stroke();x.beginPath();x.arc(14,14,q+3,PI,PI*1.5);x.stroke()}x.restore()}
  else for(let j=-5;j<6;j++)for(let k=-4;k<5;k++){x.save();x.translate(k*22+(j&1)*11,j*24);for(let q=0;q<4+m*2;q++){x.rotate(TAU/(4+m*2));x.beginPath();x.moveTo(0,-2);x.quadraticCurveTo(6,-7,0,-12);x.quadraticCurveTo(-6,-7,0,-2);m===2?x.stroke():x.fill()}x.restore()}
  P.w=3;P.s('M0-52Q14-36 34-34Q36-12 48 0Q36 12 34 34Q14 36 0 52Q-14 36-34 34Q-36 12-48 0Q-36-12-34-34Q-14-36 0-52Z',a);for(let q=0;q<8;q++){x.save();x.rotate(q*PI/4);P.s('M0-8Q9-18 0-31Q-9-18 0-8Z',b,{w:2,k:.5});x.restore()}P.e(0,0,8,8,b);P.w=2.7;x.restore();x.beginPath();x.roundRect(13,13,CW-26,CH_-26,9);x.strokeStyle=INK;x.lineWidth=2.4;x.stroke();edge(P)}
