'use strict';
/* Modelling clay: every thing in the game is a lump with a lit side, a dark side and somebody's fingerprints on it. Drawn once at the size it is needed, then kept. */
const TAU=Math.PI*2,mkc=(w,h)=>{const c=document.createElement('canvas');c.width=Math.max(1,Math.ceil(w));c.height=Math.max(1,Math.ceil(h));return c};
const rng=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let x=Math.imul(s^s>>>15,1|s);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296};
const hex=c=>[1,3,5].map(i=>parseInt(c.slice(i,i+2),16)),mix=(a,b,k)=>{const p=hex(a),q=hex(b);return'#'+p.map((v,i)=>Math.round(v+(q[i]-v)*k).toString(16).padStart(2,'0')).join('')},dk=(c,k)=>mix(c,'#2a0f10',k),lt=(c,k)=>mix(c,'#fff6dc',k);
/* fingerprints: whorls of thin ridges, a few dents and dust */
const PRINT=(()=>{const n=320,c=mkc(n,n),g=c.getContext('2d'),r=rng(9);const wrap=(x,y,R,f)=>{for(const a of[-n,0,n])for(const b of[-n,0,n])if(x+a+R>0&&x+a-R<n&&y+b+R>0&&y+b-R<n){g.save();g.translate(x+a,y+b);f();g.restore()}};
  for(let i=0;i<17;i++){const x=r()*n,y=r()*n,R=22+r()*26,an=r()*TAU,sq=.55+r()*.3,sh=r()*7;wrap(x,y,R,()=>{g.rotate(an);g.scale(1,sq);for(let q=2;q<R;q+=3.1){const al=.1*(1-q/R)+.012;g.lineWidth=1.25;g.strokeStyle='rgba(40,14,8,'+al+')';g.beginPath();g.arc(sh*q/R,0,q,.25,TAU-.5);g.stroke();g.strokeStyle='rgba(255,246,222,'+al*.95+')';g.beginPath();g.arc(sh*q/R,1.3,q+.9,.25,TAU-.5);g.stroke()}})}
  for(let i=0;i<46;i++){const x=r()*n,y=r()*n,R=2+r()*7;wrap(x,y,R+2,()=>{g.scale(1,.7);g.fillStyle='rgba(50,18,8,.055)';g.beginPath();g.arc(0,0,R,0,TAU);g.fill();g.fillStyle='rgba(255,246,222,.06)';g.beginPath();g.arc(R*.25,R*.5,R*.8,0,TAU);g.fill()})}
  for(let i=0;i<420;i++){g.fillStyle=r()<.5?'rgba(40,14,8,.09)':'rgba(255,248,226,.11)';g.fillRect(r()*n,r()*n,1+r()*1.5,1)}return c})();
/** A lump. path(g) traces it; d: how thick it looks; o.sh: shadow size, o.tex: fingerprints 0..1, o.gl: gloss. */
function lump(g,path,c,d=5,o={}){g.save();g.lineJoin='round';if(o.sh){g.save();g.shadowColor='rgba(44,16,8,.42)';const k=o.px||1;g.shadowBlur=o.sh*1.3*k;g.shadowOffsetX=o.sh*.35*k;g.shadowOffsetY=o.sh*.75*k;g.fillStyle=c;g.beginPath();path(g);g.fill();g.restore()}
  g.fillStyle=c;g.beginPath();path(g);g.fill();g.clip();
  const N=d*(o.px||1)>7?9:4,Z=4/N;for(let i=N;i>0;i--){g.lineWidth=d*i*Z*.62;g.strokeStyle='rgba(58,12,20,'+.105*Z+')';g.save();g.translate(-d*.34,-d*.52);g.beginPath();path(g);g.stroke();g.restore()}
  for(let i=N;i>0;i--){g.lineWidth=d*i*Z*.42;g.strokeStyle='rgba(255,247,220,'+.13*Z+')';g.save();g.translate(d*.3,d*.46);g.beginPath();path(g);g.stroke();g.restore()}
  if(o.tex!==0){g.globalAlpha=o.tex||.75;g.fillStyle=g.createPattern(PRINT,'repeat');g.translate(o.ox||0,o.oy||0);const z=o.z||.45;g.scale(z,z);g.fillRect(-3000,-3000,6000,6000)}g.restore()}
const ell=(x,y,a,b=a,r=0)=>g=>g.ellipse(x,y,a,b,r,0,TAU);
const ball=(g,x,y,r,c,o={})=>{lump(g,ell(x,y,r,o.b||r,o.rot||0),c,o.d||r*.42,o);if(o.gl){g.fillStyle='rgba(255,255,250,'+o.gl+')';g.beginPath();g.ellipse(x-r*.36,y-(o.b||r)*.42,r*.24,r*.13,-.7,0,TAU);g.fill()}};
const poly=a=>g=>{g.moveTo(a[0],a[1]);for(let i=2;i<a.length;i+=2)g.lineTo(a[i],a[i+1]);g.closePath()};
const rr=(x,y,w,h,r)=>g=>{r=Math.min(r,w/2,h/2);g.moveTo(x+r,y);g.arcTo(x+w,y,x+w,y+h,r);g.arcTo(x+w,y+h,x,y+h,r);g.arcTo(x,y+h,x,y,r);g.arcTo(x,y,x+w,y,r);g.closePath()};
/** A rolled sausage of clay along points. */
function roll(g,p,w,c,o={}){g.save();g.lineCap=g.lineJoin='round';const go=(dx,dy,lw,s)=>{g.strokeStyle=s;g.lineWidth=lw;g.beginPath();g.moveTo(p[0]+dx,p[1]+dy);if(p.length===6)g.quadraticCurveTo(p[2]+dx,p[3]+dy,p[4]+dx,p[5]+dy);else for(let i=2;i<p.length;i+=2)g.lineTo(p[i]+dx,p[i+1]+dy);g.stroke()};if(o.sh)go(w*.18,w*.42,w*1.05,'rgba(44,16,8,.25)');go(0,0,w,dk(c,.34));go(-w*.05,-w*.08,w*.82,c);go(-w*.14,-w*.2,w*.3,lt(c,.38));g.restore()}
/** One cone: a quill of clay. */
const cone=(g,x,y,a,l,w,c,tip)=>{const X=Math.cos(a),Y=Math.sin(a),px=-Y*w,py=X*w,f=g=>{g.moveTo(x+px,y+py);g.quadraticCurveTo(x+X*l*.5+px*.7,y+Y*l*.5+py*.7,x+X*l,y+Y*l);g.quadraticCurveTo(x+X*l*.5-px*.7,y+Y*l*.5-py*.7,x-px,y-py);g.quadraticCurveTo(x-X*w,y-Y*w,x+px,y+py)};lump(g,f,c,w*.9,{tex:0});if(tip){g.save();g.beginPath();f(g);g.clip();g.fillStyle=tip;g.beginPath();g.arc(x+X*l,y+Y*l,l*.3,0,TAU);g.fill();g.restore()}};

// ---------------------------------------------------------------- a hedgehog, feet at 0,0, looking to f (1 right, -1 left), about 52 high
const SKIN={pip:['#95592e','#f2d6ae','#d8402f'],pin:['#a04a34','#f0d8c0','#f2a52a'],ket:['#5f3a2a','#ecc79c','#fff3dc'],ice:['#8d7cab','#f6e6da','#3f8fd0'],fly:['#b0702f','#f3d9b2','#4c8a3e']};
function hog(g,f,k,tier,px){const[q,skin,sc]=SKIN[k],r=rng(k.charCodeAt(0)*7+k.charCodeAt(2)),tip='#f6e6c4';
  ball(g,-9*f,-2,6,dk(skin,.18),{b:4,sh:3,px});ball(g,8*f,-2,6.4,dk(skin,.12),{b:4,sh:3,px});
  ball(g,-5*f,-24,21,dk(q,.25),{sh:6,px});
  for(const[R,n,l,w]of[[19,15,15,4.2],[14,12,14,4.2],[8,9,13,4],[2,5,11,3.6]])for(let i=0;i<n;i++){let a=-2.05+(i/(n-1)-.5)*3.9+(r()-.5)*.12;const X=Math.cos(a)*f,Y=Math.sin(a),A=Math.atan2(Y,X);cone(g,-5*f+X*R,-24+Y*R,A,l,w,mix(q,'#3a1c14',(R>12?.18:0)+r()*.16),tip)}
  ball(g,-1*f,-37,5.2,skin,{d:2.4});ball(g,-1*f,-36.5,2.6,'#e59a86',{d:1,tex:0});
  ball(g,7*f,-17,14,skin,{b:16});ball(g,8*f,-26,13,skin,{b:11.5});
  ball(g,19*f,-23,7,lt(skin,.15),{b:5.6});ball(g,25.5*f,-25,3.5,'#2b1a1c',{d:1.3,gl:.85});
  ball(g,3.4*f,-20.5,3.4,'#ec9c84',{b:2.5,d:1,tex:0});
  for(const x of[6.5,15]){ball(g,x*f,-29,x>10?2.7:3,'#21151b',{d:1,tex:0});g.fillStyle='#fff';g.beginPath();g.arc(x*f-1,-30.2,1.05,0,TAU);g.fill()}
  g.strokeStyle=dk(skin,.55);g.lineWidth=1.3;g.lineCap='round';g.beginPath();g.arc(17*f,-20.5,4,f>0?.5:1.1,f>0?2.1:2.65);g.stroke();
  const hand=(x,y)=>ball(g,x*f,y,4.3,dk(skin,.06),{d:2});
  if(k!=='ket'){roll(g,[-4*f,-12,8*f,-5.5,18*f,-13],6.4,sc);if(k==='pip'||k==='ice')roll(g,[-3*f,-11,-7*f,-7,-8*f,0],5.4,sc)}
  if(k==='pip'){if(tier[2]>1){for(const x of[6.5,15.5]){g.strokeStyle='#3b6f9a';g.lineWidth=1.9;g.beginPath();g.arc(x*f,-29,4.6,0,TAU);g.stroke()}}
    cone(g,13*f,-10,f>0?-.95:Math.PI+.95,25+tier[0]*4,3.2+tier[0]*.5,tier[0]>1?'#6d3a7e':'#8a5a3a','#fff3d4');hand(15,-13);if(tier[1]>1){cone(g,-3*f,-8,f>0?-.95:Math.PI+.95,24,3,'#8a5a3a','#fff3d4')}hand(-1,-10);if(tier[1]){ball(g,2*f,-44,8,'#d8402f',{b:4});roll(g,[-4*f,-42,-12*f,-43,-16*f,-37],3.6,'#d8402f')}}
  if(k==='pin'){lump(g,poly([-6*f,-41,11*f,-40,5*f,-60]),'#f2a52a',4);roll(g,[-3*f,-46,4*f,-43,9*f,-45],3,'#d8402f');ball(g,5*f,-60,3.4,'#fff3dc');hand(0,-10)}
  if(k==='ket'){lump(g,rr(-3*f-8,-47,20,9,3),'#fff3dc',3);ball(g,-5*f,-51,7,'#fff3dc');ball(g,8*f,-51,7,'#fff3dc');ball(g,1.5*f,-55,8,'#fff8e8')}
  if(k==='ice'){lump(g,poly([-7*f,-42,11*f,-41,4*f,-61]),'#d99a55',4);for(let i=0;i<3;i++)roll(g,[(-5+i*4)*f,-43,(-1+i*3)*f,-48,(1+i*2)*f,-53],1,'#a86a30');ball(g,2*f,-42,9.4,'#f9d5dc',{b:4.4})}}
/** Little stars of clay at the feet, one for every step taken: which way, by colour. */
const WAY=['#e2483d','#2f8fc4','#f2b529'];
function stars(g,up,y,px){const l=[];up.forEach((n,i)=>{for(let k=0;k<n;k++)l.push(WAY[i])});l.forEach((c,i)=>{const x=(i-(l.length-1)/2)*9;lump(g,star(x,y,4.6,2.3),c,1.7,{sh:1.5,px,tex:0})})}
const star=(x,y,R,r,n=5,a0=-Math.PI/2)=>g=>{for(let i=0;i<n*2;i++){const a=a0+i*Math.PI/n,q=i%2?r:R;g[i?'lineTo':'moveTo'](x+Math.cos(a)*q,y+Math.sin(a)*q)}g.closePath()};
const heart=(x,y,r)=>g=>{g.moveTo(x,y+r*1.05);g.bezierCurveTo(x-r*1.6,y-r*.1,x-r*.95,y-r*1.35,x,y-r*.5);g.bezierCurveTo(x+r*.95,y-r*1.35,x+r*1.6,y-r*.1,x,y+r*1.05);g.closePath()};
/** A crew member standing. Box: 120 wide, 120 high, feet at 60,92. */
function crewArt(g,k,f,up,px){
  if(k==='vil'){lump(g,ell(0,-2,33,14),'#a9783f',5,{sh:5,px});lump(g,rr(-20,-36,40,36,12),'#f0dcb4',7,{sh:3,px});lump(g,rr(-7,-20,14,20,7),'#7d4a2a',3);ball(g,4,-9,1.5,'#f2b529',{d:.6,tex:0});for(const x of[-14,14]){ball(g,x,-25,4.6,'#7d4a2a',{d:1.6});ball(g,x,-25,3.2,'#ffd766',{d:1,tex:0})}
    lump(g,q=>{q.moveTo(-36,-31);q.quadraticCurveTo(-31,-72,0,-73);q.quadraticCurveTo(31,-72,36,-31);q.quadraticCurveTo(0,-21,-36,-31);q.closePath()},'#d5452f',10,{sh:3,px});for(const[x,y,r]of[[-17,-42,5],[-3,-57,6],[16,-47,6.4],[3,-35,3.6],[27,-36,3]])ball(g,x,y,r,'#fff1d6',{b:r*.85,d:1.7});
    if(up[0]){for(const x of up[0]>1?[-27,27]:[-27]){lump(g,rr(x-8,-13,16,14,4),'#f2a52a',3,{sh:2,px});lump(g,ell(x,-13,8,3.4),'#fff1d6',1.6)}}
    if(up[1]){roll(g,[0,-70,0,-88],3.4,'#8a5a34');lump(g,poly([1,-90,20,-84,1,-77]),up[1]>1?'#f2a52a':'#2f8fc4',2.4);if(up[1]>1){lump(g,rr(18,-9,16,8,2),'#6b7680',3,{sh:2,px});lump(g,rr(22,-3,8,5,1),'#565f68',2)}}
    if(up[2]){for(const[x,y]of[[-10,4],[-3,6],[4,5]])ball(g,x,y,4,'#d23b2c',{sh:1.5,px,gl:.6});if(up[2]>1){lump(g,rr(8,-4,13,12,3),'#8a5a34',3,{sh:2,px});lump(g,ell(14.5,-4,6.5,2.6),'#5d3520',1)}}
    stars(g,up,14,px);return}
  if(k==='fly'){lump(g,ell(0,-1,30,13),'#5f9a46',4,{sh:4,px});roll(g,[-26,0,0,-4,26,-1],1.6,'#3f7430');for(const x of[-14,-2,10])roll(g,[x,-3,x+6,-8,x+10,-9],1.2,'#3f7430');stars(g,up,10,px);return}
  hog(g,f,k,up,px);
  if(k==='ket'){const x=17*f;roll(g,[x-12,-1,x-8,-4],4,'#5b3a26');roll(g,[x+12,-1,x+8,-4],4,'#5b3a26');lump(g,q=>{q.moveTo(x-15,-20);q.quadraticCurveTo(x-20,0,x,0);q.quadraticCurveTo(x+20,0,x+15,-20);q.closePath()},up[1]>1?'#5d666e':'#b5652f',6,{sh:3,px});lump(g,ell(x,-20,16.5,5.6),dk('#b5652f',.25),2);lump(g,ell(x,-20,13,3.8),up[2]>1?'#7b2f78':'#c9213a',1.5,{tex:0});ball(g,x-4,-21,2.2,up[2]>1?'#a34fa0':'#ec5a63',{d:.8,tex:0,gl:.7});ball(g,x+5,-20,1.6,'#ec5a63',{d:.6,tex:0});roll(g,[3*f,-12,x-5*f,-30,x+1*f,-22],3.2+up[0],'#d9b27a');ball(g,6*f,-14,4.3,SKIN.ket[1],{d:2})}
  if(k==='ice'){const x=17*f;lump(g,rr(x-10,-19,20,20,4),up[0]?'#4c9fd8':'#c98f52',5,{sh:3,px});for(const y of[-14,-4])roll(g,[x-10,y,x,y+2,x+10,y],2.2,'#7d5230');ball(g,x-4,-20,6,'#fff6f0');ball(g,x+5,-20,5.4,'#f6b8c6');ball(g,x+1,-25,5.4,'#bfe6f0');roll(g,[x+9*f,-10,x+15*f,-10,x+15*f,-16],2.4,'#6b7680')}
  stars(g,up,8,px)}
/** The wheel of the pinwheel, by itself because it turns. */
function wheelArt(g,n,px){const C=['#e2483d','#f6e7c4','#2f8fc4','#f2b529'];const m=Math.min(n,10);for(let i=0;i<m;i++){const a=i/m*TAU;g.save();g.rotate(a);lump(g,q=>{q.moveTo(0,0);q.quadraticCurveTo(7,-16,19,-9);q.quadraticCurveTo(12,0,0,0);q.closePath()},C[i%4],3,{sh:1.5,px,tex:.4});g.restore()}if(n>10)for(let i=0;i<8;i++){const a=i/8*TAU+.3;g.save();g.rotate(a);lump(g,q=>{q.moveTo(0,0);q.quadraticCurveTo(4,-8,11,-5);q.quadraticCurveTo(6,0,0,0);q.closePath()},C[(i+1)%4],2,{sh:1,px,tex:0});g.restore()}ball(g,0,0,3.4,'#f2b529',{d:1.4,gl:.7})}
/** The copter in the air, without its seed. */
function copterArt(g,f,up,px){lump(g,q=>{q.moveTo(-19*f,-3);q.quadraticCurveTo(-34*f,-9,-37*f,-5);q.quadraticCurveTo(-31*f,2,-15*f,6);q.closePath()},'#a97a3e',3);lump(g,poly([-34*f,-4,-42*f,-16,-32*f,-9]),'#5f9a46',2);
  ball(g,3*f,-17,11,SKIN.fly[0],{});for(let i=0;i<9;i++){const a=-Math.PI/2-f*(.1+i*.22);cone(g,3*f+Math.cos(a)*8,-17+Math.sin(a)*8,a,11,3.2,mix(SKIN.fly[0],'#3a1c14',i%3*.1),'#f6e6c4')}
  ball(g,8*f,-16,9.5,SKIN.fly[1],{b:8.8});ball(g,17*f,-14,4.6,lt(SKIN.fly[1],.15),{b:3.8});ball(g,21.5*f,-15.5,2.5,'#2b1a1c',{d:1,gl:.85});for(const x of[7,13.5]){ball(g,x*f,-18.5,2.2,'#21151b',{d:.7,tex:0});g.fillStyle='#fff';g.beginPath();g.arc(x*f-.7,-19.3,.8,0,TAU);g.fill()}if(up[2])for(const x of[7,14]){g.strokeStyle='#6b4226';g.lineWidth=2;g.beginPath();g.arc(x*f,-18.5,4,0,TAU);g.stroke();g.fillStyle='rgba(150,220,240,.35)';g.fill()}
  lump(g,q=>{q.moveTo(-20*f,-8);q.quadraticCurveTo(-18*f,17,4*f,16);q.quadraticCurveTo(25*f,13,23*f,-8);q.quadraticCurveTo(2*f,-2,-20*f,-8);q.closePath()},'#b98646',7,{sh:0,px});roll(g,[-20*f,-8,2*f,-2,23*f,-8],4,'#7d5230');
  for(let i=0;i<(up[0]?4:2);i++)cone(g,(-8+i*(up[0]?7:13))*f,13,Math.PI/2-f*.5,10,up[0]>1?3.4:2.6,up[2]>1?'#d8402f':'#6d3a7e','#fff3d4');roll(g,[1*f,-26,1*f,-34],3,'#7d5230')}
function seedArt(g,px){for(const s of[1,-1]){g.save();g.scale(s,s);lump(g,q=>{q.moveTo(0,-3);q.quadraticCurveTo(20,-11,42,-5);q.quadraticCurveTo(46,2,36,4);q.quadraticCurveTo(16,3,0,3);q.closePath()},'#e3b35c',3,{tex:.4});g.strokeStyle='rgba(120,70,20,.35)';g.lineWidth=.9;for(let i=0;i<5;i++){g.beginPath();g.moveTo(6,-1);g.quadraticCurveTo(22,-6+i*2.4,38,-5+i*2.2);g.stroke()}g.restore()}ball(g,0,0,4,'#a97a3e',{d:1.6})}

// ---------------------------------------------------------------- balloons, middle at 0,0
function kite(g,k,px,veil){const K=KIND[k],r=K.r,c=K.c,o={sh:0,px,tex:.45},tail=(y,x=0)=>{g.strokeStyle='#fff3dc';g.lineWidth=1.3;g.lineCap='round';g.beginPath();g.moveTo(x,y);g.bezierCurveTo(x+6,y+5,x-6,y+9,x+1,y+14);g.stroke()},knot=(y,x=0)=>lump(g,poly([x-3.4,y+4,x+3.4,y+4,x,y-1.5]),dk(c,.15),1.3,{tex:0}),gl=(x,y,a,b,q=-.7)=>{g.fillStyle='rgba(255,255,248,.72)';g.beginPath();g.ellipse(x,y,a,b,q,0,TAU);g.fill();g.fillStyle='rgba(255,255,248,.4)';g.beginPath();g.arc(x+a*.9,y+a*1.05,b*.5,0,TAU);g.fill()};
  if(k===1){tail(r+3);knot(r);ball(g,0,0,r,c,o);gl(-5,-6.5,4.2,2.3)}
  if(k===2){tail(r+4);knot(r+1);lump(g,q=>{q.moveTo(0,r+2);q.bezierCurveTo(-r*1.5,r*.5,-r*.6,-2,-r*.52,-r*.55);q.arc(0,-r*.62,r*.53,Math.PI,0);q.bezierCurveTo(r*.6,-2,r*1.5,r*.5,0,r+2);q.closePath()},c,7,o);gl(-5,2,4,2.3);gl(-3,-r*.75,2.2,1.3)}
  if(k===3){tail(r+3);knot(r);lump(g,heart(0,0,r),c,7,o);gl(-7.5,-8,4,2.3)}
  if(k===4){for(const[x,y,a]of[[-12,5,.5],[12,-5,.5]])ball(g,x,y,10.5,c,{...o,rot:a,b:8.5,gl:.72});ball(g,0,0,11,lt(c,.08),{...o,b:12.5,gl:.72});ball(g,-21,10,4,dk(c,.1),{d:1.6,tex:0});ball(g,21,-10,4,dk(c,.1),{d:1.6,tex:0})}
  if(k===5){tail(r*.9);g.lineJoin='round';lump(g,q=>{const n=5;for(let i=0;i<=n*2;i++){const a=-Math.PI/2+i*Math.PI/n,R=i%2?r*.62:r*1.16,b=a+Math.PI/n,S=i%2?r*1.16:r*.62,x=Math.cos(a)*R,y=Math.sin(a)*R,X=Math.cos(b)*S,Y=Math.sin(b)*S;if(!i)q.moveTo((x+X)/2,(y+Y)/2);else q.quadraticCurveTo(x,y,(x+X)/2,(y+Y)/2)}q.closePath()},c,7,o);gl(-5,-5,3.6,2)}
  if(k===6){tail(r+2);knot(r-1);lump(g,ell(0,0,r,r*.94),c,8,{...o,tex:.25});g.save();g.beginPath();g.ellipse(0,0,r,r*.94,0,0,TAU);g.clip();g.lineWidth=1.2;for(let i=0;i<22;i++){const a=i/22*TAU;g.strokeStyle=i%2?'rgba(255,255,255,.55)':'rgba(40,60,80,.4)';g.beginPath();g.moveTo(Math.cos(a)*r*.72,Math.sin(a)*r*.68);g.lineTo(Math.cos(a+.05)*r,Math.sin(a+.05)*r*.94);g.stroke()}g.fillStyle='rgba(255,255,255,.5)';g.beginPath();g.moveTo(-12,-4);g.lineTo(-3,-13);g.lineTo(1,-12);g.lineTo(-10,2);g.closePath();g.fill();g.fillStyle='rgba(50,80,110,.25)';g.beginPath();g.moveTo(3,12);g.lineTo(13,1);g.lineTo(13,6);g.lineTo(7,13);g.closePath();g.fill();g.restore()}
  if(k===7){for(const x of[-7,7]){g.strokeStyle='#6b4226';g.lineWidth=1.4;g.beginPath();g.moveTo(x*1.7,8);g.lineTo(x,25);g.stroke()}lump(g,rr(-9,23,18,12,3),'#b07a3c',3);roll(g,[-9,24,9,24],2.6,'#7d5230');const b=q=>{q.moveTo(0,20);q.bezierCurveTo(-36,2,-27,-32,0,-32);q.bezierCurveTo(27,-32,36,2,0,20);q.closePath()};lump(g,b,c,9,o);g.save();g.beginPath();b(g);g.clip();g.globalAlpha=.94;for(const x of[-17,0,17])lump(g,q=>{q.moveTo(x*.2-1,-33);q.quadraticCurveTo(x*1.3-5,-8,x*.35-2,21);q.lineTo(x*.35+2,21);q.quadraticCurveTo(x*1.3+5,-8,x*.2+1,-33);q.closePath()},'#fff1d6',2.6,{tex:.4});g.restore();gl(-12,-17,5,2.6)}
  if(k===8){for(const[a,b,x]of[[-52,-26,'#2f8fc4'],[-52,24,'#2f8fc4']])lump(g,poly([-34,b*.2,a,b,a-6,b*.35,-44,0]),x,4);lump(g,rr(-15,24,34,13,5),'#8a5a34',4);for(let i=0;i<4;i++)ball(g,-9+i*7.5,30,2.3,'#ffd766',{d:.9,tex:0});const b=ell(0,0,54,28);lump(g,b,'#d9473c',13,o);g.save();g.beginPath();b(g);g.clip();const C=['#f2b529','#1fa39a','#f6e7c4','#9a4fb0','#f0803a','#4c9fd8'];for(let i=0;i<9;i++)for(let j=0;j<4;j++)if((i+j)%2){const x=-54+i*13,y=-28+j*15;lump(g,rr(x,y,12,14,3),C[(i*2+j)%6],2.6,{tex:.5});g.setLineDash([2.5,2]);g.lineWidth=.9;g.strokeStyle='rgba(60,20,20,.5)';g.strokeRect(x+1.5,y+1.5,9,11);g.setLineDash([])}g.globalCompositeOperation='source-over';const s=g.createLinearGradient(0,-28,0,28);s.addColorStop(0,'rgba(255,250,225,.34)');s.addColorStop(.45,'rgba(255,250,225,0)');s.addColorStop(1,'rgba(50,10,20,.45)');g.fillStyle=s;g.fillRect(-60,-30,120,60);g.restore();gl(-26,-15,11,3.4,-.25)}
  if(veil){g.save();g.lineWidth=1.1;g.strokeStyle='rgba(255,255,255,.85)';g.beginPath();g.ellipse(0,0,r+4,r+5,0,0,TAU);g.fillStyle='rgba(225,238,250,.34)';g.fill();g.clip();for(let i=-r*2;i<r*2;i+=5){g.beginPath();g.moveTo(i,-r-6);g.lineTo(i+r*1.2,r+6);g.moveTo(i+r*1.2,-r-6);g.lineTo(i,r+6);g.stroke()}g.restore()}}

// ---------------------------------------------------------------- the field
const sm=(a,b,c,d,k)=>.5*((2*b)+(c-a)*k+(2*a-5*b+4*c-d)*k*k+(3*b-a-3*c+d)*k*k*k);
let WAYP=(()=>{const p=[];for(let i=0;i<ROAD.length-1;i++){const a=ROAD[Math.max(0,i-1)],b=ROAD[i],c=ROAD[i+1],d=ROAD[Math.min(ROAD.length-1,i+2)];for(let k=0;k<12;k++)p.push([sm(a[0],b[0],c[0],d[0],k/12),sm(a[1],b[1],c[1],d[1],k/12)])}p.push(ROAD[ROAD.length-1]);return p})();
let LEN=(()=>{const l=[0];for(let i=1;i<WAYP.length;i++)l.push(l[i-1]+Math.hypot(WAYP[i][0]-WAYP[i-1][0],WAYP[i][1]-WAYP[i-1][1]));return l})();let END=LEN[LEN.length-1];
function along(d,o){if(d<=0){o.x=WAYP[0][0];o.y=WAYP[0][1];return o}let a=0,b=LEN.length-1;while(b-a>1){const m=a+b>>1;LEN[m]<=d?a=m:b=m}const k=Math.min(1,(d-LEN[a])/(LEN[b]-LEN[a]));o.x=WAYP[a][0]+(WAYP[b][0]-WAYP[a][0])*k;o.y=WAYP[a][1]+(WAYP[b][1]-WAYP[a][1])*k;return o}
/** Lays out field i: its road, then what stands on it, dropping anything the road would run through. */
function setMap(i){const M=MAPS[i]||MAPS[0];ROAD=M.road;WAYP=[];for(let j=0;j<ROAD.length-1;j++){const a=ROAD[Math.max(0,j-1)],b=ROAD[j],c=ROAD[j+1],d=ROAD[Math.min(ROAD.length-1,j+2)];for(let k=0;k<12;k++)WAYP.push([sm(a[0],b[0],c[0],d[0],k/12),sm(a[1],b[1],c[1],d[1],k/12)])}WAYP.push(ROAD[ROAD.length-1]);
  LEN=[0];for(let j=1;j<WAYP.length;j++)LEN.push(LEN[j-1]+Math.hypot(WAYP[j][0]-WAYP[j-1][0],WAYP[j][1]-WAYP[j-1][1]));END=LEN[LEN.length-1];STAND=M.stand.filter(s=>offRoad(s[1],s[2])>PW+s[3]*(s[0]==='pond'?.9:.6))}
const offRoad=(x,y)=>{let m=1e9;for(const p of WAYP){const d=(p[0]-x)**2+(p[1]-y)**2;if(d<m)m=d}return Math.sqrt(m)};
function standArt(g,k,r,px,rn){const o={sh:6,px};
  if(k==='tree'){ball(g,0,2,r*.5,'#7d4a2a',{b:r*.3,...o});lump(g,rr(-r*.17,-r*.5,r*.34,r*.6,3),'#8a5a34',3);const c=mix('#3f8a3a','#6da53c',rn());ball(g,0,-r*.9,r*.95,c,{b:r*.82,...o});for(let i=0;i<9;i++){const a=i/9*TAU+rn(),q=r*.55;ball(g,Math.cos(a)*q,-r*.95+Math.sin(a)*q*.8,r*(.34+rn()*.14),mix(c,i%2?'#2f6f34':'#a8cc4a',.25+rn()*.2),{d:r*.2})}ball(g,-r*.15,-r*1.15,r*.42,lt(c,.22),{d:r*.2});for(let i=0;i<4;i++){const a=rn()*TAU;ball(g,Math.cos(a)*r*.55,-r*.9+Math.sin(a)*r*.45,r*.14,'#d8402f',{d:1.3,gl:.7,tex:0})}}
  if(k==='bush'){for(const[x,y,q]of[[-.6,0,.6],[.6,0,.62],[0,-.3,.8]])ball(g,x*r,y*r,q*r,mix('#5a9a3e','#8fb93e',rn()),{b:q*r*.85,...o});for(let i=0;i<5;i++)ball(g,(rn()-.5)*r*1.6,(rn()-.6)*r,2.3,i%2?'#f6e7c4':'#f0a0b4',{d:.9,tex:0})}
  if(k==='rock'){lump(g,q=>{q.moveTo(-r,r*.4);q.quadraticCurveTo(-r*.9,-r*.8,-r*.1,-r*.85);q.quadraticCurveTo(r,-r*.7,r,r*.4);q.quadraticCurveTo(0,r*.8,-r,r*.4);q.closePath()},'#9a9a98',6,o);ball(g,r*.9,r*.4,r*.4,'#87868a',{b:r*.3,sh:2,px});roll(g,[-r*.5,-r*.5,0,-r*.3,r*.1,-r*.7],2.2,'#6da53c')}
  if(k==='shroom'){for(const[x,y,q,c]of[[r*.7,r*.25,.55,'#e88a3a'],[0,0,1,'#d5452f']]){lump(g,rr(x-r*.24*q,y-r*.5*q,r*.48*q,r*.8*q,r*.2*q),'#f6e7c4',3*q,o);lump(g,z=>{z.moveTo(x-r*q,y-r*.35*q);z.quadraticCurveTo(x-r*.8*q,y-r*1.5*q,x,y-r*1.5*q);z.quadraticCurveTo(x+r*.8*q,y-r*1.5*q,x+r*q,y-r*.35*q);z.quadraticCurveTo(x,y-r*.1*q,x-r*q,y-r*.35*q);z.closePath()},c,5*q,{sh:3,px});for(const[a,b,s]of[[-.4,-.75,.17],[.25,-1,.2],[.5,-.55,.13]])ball(g,x+a*r*q,y+b*r*q,s*r*q,'#fff6e0',{d:1,tex:0})}}}
/** The whole field once: s pixels to a unit, P: upright. */
function field(s,P,bleed){const w=P?H:W,h=P?W:H,bl=bleed||0,c=mkc((w+bl*2)*s,(h+bl*2)*s),g=c.getContext('2d'),r=rng(77),q=(x,y)=>P?[y,x]:[x,y];g.scale(s,s);g.translate(bl,bl);
  g.save();lump(g,rr(-bl-20,-bl-20,w+bl*2+40,h+bl*2+40,10),'#7fae48',2,{tex:0});
  // pressed by many thumbs
  for(let i=0;i<300;i++){const x=r()*(w+40)-20,y=r()*(h+40)-20,a=16+r()*40,an=r()*3;g.globalAlpha=.42;lump(g,ell(x,y,a,a*(.6+r()*.35),an),mix('#7fae48',r()<.5?'#6a9c3e':'#9cc255',r()*.6),3.6,{tex:0});g.globalAlpha=1}
  g.globalAlpha=.9;g.fillStyle=g.createPattern(PRINT,'repeat');g.save();g.scale(.5,.5);g.fillRect(-400,-400,w*3,h*3);g.restore();g.globalAlpha=1;
  const line=()=>{g.beginPath();WAYP.forEach((p,i)=>{const[a,b]=q(...p);i?g.lineTo(a,b):g.moveTo(a,b)})};g.lineCap=g.lineJoin='round';
  const st=(lw,cs,dx=0,dy=0)=>{g.save();g.translate(dx,dy);g.lineWidth=lw;g.strokeStyle=cs;line();g.stroke();g.restore()};
  st(PW*2+15,'rgba(44,24,8,.22)',2,5);st(PW*2+12,'#5d8a34');st(PW*2+9,'#a5c75c',-1,-1.5);st(PW*2+4,'#6d4a26');st(PW*2,'#c99a5e',0,1);st(PW*2-5,'#deb679',1,2.5);st(PW*2-16,'#e7c48a',1,2);
  // thumbs went along the road too
  g.save();for(let d=10;d<END;d+=19){const o=along(d,{}),n=along(d+3,{}),[x,y]=q(o.x,o.y),[X,Y]=q(n.x,n.y),an=Math.atan2(Y-y,X-x);lump(g,ell(x+(r()-.5)*8,y+(r()-.5)*8,13,10,an+(r()-.5)*.6),mix('#dcb376','#edcd98',r()),3.4,{tex:.9,ox:r()*80,oy:r()*80,z:.4})}g.restore();
  for(let i=0;i<46;i++){const d=r()*END,o=along(d,{}),n=along(d+2,{}),an=Math.atan2(n.y-o.y,n.x-o.x)+Math.PI/2*(r()<.5?1:-1),z=PW+3+r()*5,[x,y]=q(o.x+Math.cos(an)*z,o.y+Math.sin(an)*z);ball(g,x,y,2+r()*3.4,mix('#b9b2a4','#8f8a86',r()),{b:2+r()*1.8,sh:1.5,px:s})}
  // flowers and tufts
  for(let i=0;i<120;i++){const x=r()*W,y=r()*H;if(offRoad(x,y)<PW+12)continue;const[a,b]=q(x,y);if(r()<.55){for(const k of[-3,0,3])roll(g,[a+k*.5,b,a+k,b-4,a+k*1.6,b-7],1.9,r()<.5?'#5d9138':'#98bf4c')}else{const cc=['#fff3dc','#f7c425','#f0a0b4','#e2483d'][r()*4|0];for(let k=0;k<5;k++){const an=k/5*TAU;ball(g,a+Math.cos(an)*2.7,b+Math.sin(an)*2.3,1.9,cc,{d:.8,tex:0})}ball(g,a,b,1.5,cc==='#f7c425'?'#b5652f':'#f7c425',{d:.6,tex:0})}}
  for(const[k,x,y,R0]of STAND)if(k==='pond'){const R=R0-8,[a,b]=q(x,y),p=z=>{for(let i=0;i<=24;i++){const an=i/24*TAU,m=R*(.94+.1*Math.sin(an*3+1)),X=a+Math.cos(an)*m,Y=b+Math.sin(an)*m*(P?.95:.8);i?z.lineTo(X,Y):z.moveTo(X,Y)}z.closePath()};
    g.lineWidth=13;g.strokeStyle='#8a6a3c';g.beginPath();p(g);g.stroke();g.lineWidth=9;g.strokeStyle='#c79d62';g.beginPath();p(g);g.stroke();lump(g,p,'#3f9fc8',8,{tex:.6});for(const[u,v,z]of[[-16,-14,20],[10,4,24],[-8,20,16]])roll(g,[a+u-z/2,b+v,a+u,b+v-6,a+u+z/2,b+v],3,'#8fd3e6');
    for(const[u,v,z]of[[20,-16,10],[-24,8,8]]){lump(g,z2=>{z2.moveTo(a+u,b+v);z2.arc(a+u,b+v,z,.4,TAU-.2);z2.closePath()},'#4d8f3c',2.6,{sh:1.5,px:s})}ball(g,a+21,b-18,3.4,'#f6c1d0',{sh:1,px:s});ball(g,a-4,b+2,6.5,'#fff6e0',{b:4.6,sh:2,px:s});ball(g,a+2,b-4,3.4,'#fff6e0',{d:1.4});lump(g,poly([a+5,b-4,a+10,b-3,a+5,b-2]),'#f0803a',.8,{tex:0});ball(g,a+3,b-5,.8,'#21151b',{d:.3,tex:0})}
  // the gate of the fair where they come in, the apple barrow where they want to go
  {const[a,b]=q(20,90);g.save();g.translate(a,b);const A=P?0:Math.PI/2;for(const s2 of[-1,1]){const x=P?s2*33:0,y=P?6:s2*33+6;lump(g,rr(x-5,y-36,10,38,4),s2>0?'#e2483d':'#e2483d',4,{sh:5,px:s});for(let i=0;i<3;i++)roll(g,[x-4,y-6-i*11,x,y-9-i*11,x+4,y-10-i*11],3.2,'#fff1d6');ball(g,x,y-39,6,'#f2b529',{gl:.7})}g.restore()}
  {const[a,b]=q(812,262);g.save();g.translate(P?a+4:a-6,P?b-6:b+2);lump(g,rr(-24,-10,48,22,5),'#9a6334',5,{sh:5,px:s});for(let i=0;i<3;i++)roll(g,[-22,-4+i*6,22,-4+i*6],1.8,'#6e4222');for(let j=0;j<3;j++)for(let i=0;i<6-j;i++)ball(g,-17+i*7+j*3.5,-12-j*6,4.8,(i+j)%3?'#d8402f':'#e8a02e',{d:2,gl:.7,tex:.3});for(const x of[-15,15]){ball(g,x,13,6.5,'#6e4222',{sh:2,px:s});ball(g,x,13,2.2,'#f2b529',{d:.9})}g.restore()}
  const up=STAND.filter(a=>a[0]!=='pond').map(a=>[a[0],...q(a[1],a[2]),a[3]]).sort((a,b)=>a[2]-b[2]);for(const[k,x,y,R]of up){g.save();g.translate(x,y);standArt(g,k,R,s,r);g.restore()}
  g.restore();return c}
/** The modelling board the field lies on. */
function board(w,h,s){const c=mkc(w*s,h*s),g=c.getContext('2d'),r=rng(5);g.scale(s,s);g.fillStyle='#a8713f';g.fillRect(0,0,w,h);const bw=92;for(let y=0;y<h;y+=bw){g.fillStyle=mix('#a8713f',r()<.5?'#935f33':'#bb8350',r()*.5);g.fillRect(0,y,w,bw);for(let i=0;i<26;i++){const Y=y+r()*bw,a=r()*w;g.strokeStyle=r()<.6?'rgba(80,38,14,'+(.08+r()*.13)+')':'rgba(255,220,160,.09)';g.lineWidth=.6+r()*1.5;g.beginPath();g.moveTo(-5,Y);g.bezierCurveTo(w*.3,Y+(r()-.5)*9,w*.6,Y+(r()-.5)*11,w+5,Y+(r()-.5)*6);g.stroke()}for(let i=0;i<w/400;i++){const X=r()*w,Y=y+20+r()*50;for(let k=0;k<5;k++){g.strokeStyle='rgba(80,38,14,.2)';g.beginPath();g.ellipse(X,Y,4+k*4,2+k*2.2,0,0,TAU);g.stroke()}}g.fillStyle='rgba(50,22,8,.5)';g.fillRect(0,y,w,1.5);g.fillStyle='rgba(255,225,170,.16)';g.fillRect(0,y+1.5,w,1.2)}
  for(let i=0;i<w*h/26000;i++){const X=r()*w,Y=r()*h;ball(g,X,Y,1.5+r()*3,['#e2483d','#7fae48','#f7c425','#3f9fc8','#f6e7c4'][r()*5|0],{b:1.5+r()*2,sh:1.5,px:s})}return c}

// ---------------------------------------------------------------- letters of clay
const FONT='Bal,"Trebuchet MS",sans-serif';
/** Letters pressed out of clay; kept by what they say. Returns {c,w,h,b}: canvas, size in units and where the writing line is. */
const LET=new Map();function letters(str,size,col,px,d){const k=str+'|'+size+'|'+col+'|'+px+'|'+(d||0);let o=LET.get(k);if(o)return o;if(LET.size>160)LET.clear();const m=mkc(4,4).getContext('2d');m.font='800 '+size+'px '+FONT;const pad=size*.3,w=m.measureText(str).width+pad*2,h=size*1.5,c=mkc(w*px,h*px),g=c.getContext('2d'),b=size*1.08;const a=mkc(w*px,h*px),q=a.getContext('2d'),D=d||size*.075;
  q.scale(px,px);q.font='800 '+size+'px '+FONT;q.lineJoin='round';q.fillStyle=q.strokeStyle=col;q.lineWidth=size*.055;q.strokeText(str,pad,b);q.fillText(str,pad,b);q.globalCompositeOperation='source-atop';for(let i=9;i>0;i--){q.lineWidth=D*i*.3;q.strokeStyle='rgba(70,10,10,.05)';q.strokeText(str,pad-D*.45,b-D*.75)}for(let i=7;i>0;i--){q.lineWidth=D*i*.17;q.strokeStyle='rgba(255,250,225,.065)';q.strokeText(str,pad+D*.4,b+D*.6)}q.globalAlpha=.6;q.fillStyle=q.createPattern(PRINT,'repeat');q.scale(.5,.5);q.fillRect(0,0,w*2,h*2);
  g.shadowColor='rgba(40,14,6,.55)';g.shadowBlur=size*.07*px;g.shadowOffsetY=size*.06*px;g.shadowOffsetX=size*.025*px;g.drawImage(a,0,0);o={c,w,h,b,pad};LET.set(k,o);return o}
/* made once, used often: a drawing by name */
const SP=new Map();let SPX=0;
function sprite(name,w,h,ox,oy,px,paint){const k=name+'@'+px;let o=SP.get(k);if(!o){const c=mkc(w*px,h*px),g=c.getContext('2d');g.scale(px,px);g.translate(ox,oy);paint(g);o={c,w,h,ox,oy};SP.set(k,o)}return o}
const put=(g,o,x,y)=>g.drawImage(o.c,x-o.ox,y-o.oy,o.w,o.h);
