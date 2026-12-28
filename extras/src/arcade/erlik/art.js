'use strict';
// the look of the game, all drawn here: textures, carved frames, medallions, painted emblems, our own letters, faces

const INK='#1c0c14';
const cvs=(w,h=w)=>{const c=mkc(w,h),g=c.getContext('2d');g.lineCap=g.lineJoin='round';return[c,g]};
// ---------------- materials
function grain(g,w,h,R,n,dark,light,s=2){for(let i=0;i<n;i++){g.fillStyle=R()<.5?dark:light;const r=R()*s+.4;g.fillRect(R()*w,R()*h,r,r)}}
function wrapDraw(w,h,fn){for(const x of[-w,0,w])for(const y of[-h,0,h])fn(x,y)}
function blotches(g,w,h,R,n,col,r0,r1){for(let i=0;i<n;i++){const x=R()*w,y=R()*h,r=r0+R()*(r1-r0);wrapDraw(w,h,(ox,oy)=>{const q=g.createRadialGradient(x+ox,y+oy,0,x+ox,y+oy,r);q.addColorStop(0,col);q.addColorStop(1,col.replace(/[\d.]+\)$/,'0)'));g.fillStyle=q;g.fillRect(x+ox-r,y+oy-r,r*2,r*2)})}}
function leatherTex(base,seed=3){const[c,g]=cvs(256),R=rng(seed);g.fillStyle=base;g.fillRect(0,0,256,256);blotches(g,256,256,R,40,'rgba(0,0,0,.22)',14,60);blotches(g,256,256,R,22,'rgba(255,190,150,.07)',10,44);
 g.strokeStyle='rgba(0,0,0,.34)';g.lineWidth=1;for(let i=0;i<260;i++){const x=R()*256,y=R()*256,a=R()*TAU,l=4+R()*12;wrapDraw(256,256,(ox,oy)=>{g.beginPath();g.moveTo(x+ox,y+oy);g.quadraticCurveTo(x+ox+cos(a)*l*.5+R()*3,y+oy+sin(a)*l*.5,x+ox+cos(a)*l,y+oy+sin(a)*l);g.stroke()})}grain(g,256,256,R,2600,'rgba(0,0,0,.3)','rgba(255,220,190,.09)');return c}
function paperTex(seed=5,base='#e8d4a8'){const[c,g]=cvs(256),R=rng(seed);g.fillStyle=base;g.fillRect(0,0,256,256);blotches(g,256,256,R,28,'rgba(150,96,40,.16)',12,55);blotches(g,256,256,R,20,'rgba(255,250,226,.4)',14,50);
 g.lineWidth=.8;for(let i=0;i<700;i++){const x=R()*256,y=R()*256,a=R()*TAU,l=3+R()*9;g.strokeStyle=R()<.5?'rgba(110,70,30,.2)':'rgba(255,248,220,.55)';g.beginPath();g.moveTo(x,y);g.lineTo(x+cos(a)*l,y+sin(a)*l);g.stroke()}grain(g,256,256,R,1500,'rgba(90,50,20,.24)','rgba(255,255,240,.3)');return c}
function woodTex(base='#5a3018',seed=8,w=256,h=256){const[c,g]=cvs(w,h),R=rng(seed);g.fillStyle=base;g.fillRect(0,0,w,h);for(let i=0;i<120;i++){const y=R()*h,a=R()*3+1,ph=R()*TAU;g.strokeStyle=R()<.7?`rgba(20,6,0,${.14+R()*.3})`:`rgba(255,190,110,${.07+R()*.12})`;g.lineWidth=.6+R()*2.2;for(const o of[-h,0,h]){g.beginPath();for(let x=0;x<=w;x+=8){const yy=y+o+sin(x/w*TAU*2+ph)*a;x?g.lineTo(x,yy):g.moveTo(x,yy)}g.stroke()}}
 for(let i=0;i<5;i++){const x=R()*w,y=R()*h;for(let k=4;k>0;k--){g.strokeStyle='rgba(20,6,0,.4)';g.lineWidth=1.2;g.beginPath();g.ellipse(x,y,k*4,k*1.8,0,0,TAU);g.stroke()}}grain(g,w,h,R,1400,'rgba(0,0,0,.25)','rgba(255,200,140,.1)');return c}
// a stroke drawn by a hand: a little unsteady, twice over
function handLine(g,pts,w,col,R,j=1.2){g.strokeStyle=col;for(let k=0;k<2;k++){g.lineWidth=w*(k?.5:1);g.beginPath();pts.forEach((p,i)=>{const x=p[0]+(R()-.5)*j,y=p[1]+(R()-.5)*j;i?g.lineTo(x,y):g.moveTo(x,y)});g.stroke()}}
// the ram horn of the old kilims
function ramHorn(g,x,y,s,rot,col,w=3){g.save();g.translate(x,y);g.rotate(rot);g.strokeStyle=col;g.lineWidth=w;for(const m of[-1,1]){g.beginPath();g.moveTo(0,s*.5);g.lineTo(0,0);g.bezierCurveTo(m*s*.1,-s*.7,m*s*.85,-s*.6,m*s*.72,-s*.1);g.bezierCurveTo(m*s*.62,s*.22,m*s*.22,s*.02,m*s*.4,-s*.18);g.stroke()}g.restore()}
function metalGrad(g,x0,y0,x1,y1,a='#ffe2a0',b='#b9781e',c='#5a300a'){const q=g.createLinearGradient(x0,y0,x1,y1);q.addColorStop(0,a);q.addColorStop(.45,b);q.addColorStop(.7,c);q.addColorStop(1,b);return q}

// ---------------- frames, cut in nine
function frameWood(){const S=128,B=36,[c,g]=cvs(S),R=rng(21),wood=g.createPattern(woodTex('#4a2414',9),'repeat');
 g.fillStyle=wood;g.fillRect(6,6,S-12,S-12);g.clearRect(B-8,B-8,S-2*B+16,S-2*B+16);
 const box=(i,w,col,j)=>handLine(g,[[i,i],[S/2,i],[S-i,i],[S-i,S/2],[S-i,S-i],[S/2,S-i],[i,S-i],[i,S/2],[i,i]],w,col,R,j);
 box(6,5,INK,1);box(10,1.5,'rgba(255,200,130,.45)',1);box(B-9,5,INK,1);box(B-13,1.6,'#c8902e',.8);
 for(let x=B+6;x<S-B-4;x+=14)for(const y of[18,S-18]){g.fillStyle='#c8902e';g.beginPath();g.moveTo(x,y-5);g.lineTo(x+5,y);g.lineTo(x,y+5);g.lineTo(x-5,y);g.fill();g.strokeStyle=INK;g.lineWidth=1.5;g.stroke();g.save();g.translate(S/2,S/2);g.restore()}
 for(let y=B+6;y<S-B-4;y+=14)for(const x of[18,S-18]){g.fillStyle='#c8902e';g.beginPath();g.moveTo(x,y-5);g.lineTo(x+5,y);g.lineTo(x,y+5);g.lineTo(x-5,y);g.fill();g.strokeStyle=INK;g.lineWidth=1.5;g.stroke()}
 for(const[x,y,a]of[[0,0,0],[1,0,PI/2],[1,1,PI],[0,1,-PI/2]]){g.save();g.translate(x?S:0,y?S:0);g.rotate(a);g.fillStyle=metalGrad(g,0,0,B,B);g.beginPath();g.moveTo(2,2);g.lineTo(B+6,2);g.quadraticCurveTo(B-6,12,B-10,B-10);g.quadraticCurveTo(12,B-6,2,B+6);g.closePath();g.fill();g.strokeStyle=INK;g.lineWidth=3;g.stroke();ramHorn(g,17,17,11,-PI/4,INK,2.4);g.fillStyle='#fff0c0';for(const[p,q]of[[31,7],[7,31]]){g.beginPath();g.arc(p,q,2.6,0,TAU);g.fill();g.stroke()}g.restore()}
 return c}
function framePaper(){const S=128,B=30,[c,g]=cvs(S),R=rng(31),pat=g.createPattern(paperTex(6),'repeat');
 const edge=[];const N=22,m=5;for(let i=0;i<N;i++)edge.push([m+(S-2*m)*i/N+R()*3,m+R()*3]);for(let i=0;i<N;i++)edge.push([S-m-R()*3,m+(S-2*m)*i/N]);for(let i=0;i<N;i++)edge.push([S-m-(S-2*m)*i/N,S-m-R()*3]);for(let i=0;i<N;i++)edge.push([m+R()*3,S-m-(S-2*m)*i/N]);
 g.beginPath();edge.forEach((p,i)=>i?g.lineTo(...p):g.moveTo(...p));g.closePath();g.save();g.shadowColor='rgba(0,0,0,.6)';g.shadowBlur=5;g.shadowOffsetY=2;g.fillStyle=pat;g.fill();g.restore();g.save();g.clip();g.strokeStyle='rgba(110,60,20,.45)';g.lineWidth=12;g.stroke();g.restore();g.strokeStyle=INK;g.lineWidth=2.5;g.stroke();
 const i=15;handLine(g,[[i+12,i],[S/2,i],[S-i-12,i]],2,'#7a1c24',R,1);handLine(g,[[S-i,i+12],[S-i,S/2],[S-i,S-i-12]],2,'#7a1c24',R,1);handLine(g,[[S-i-12,S-i],[S/2,S-i],[i+12,S-i]],2,'#7a1c24',R,1);handLine(g,[[i,S-i-12],[i,S/2],[i,i+12]],2,'#7a1c24',R,1);
 for(const[x,y,a]of[[i,i,-PI/4],[S-i,i,PI/4],[S-i,S-i,PI*.75],[i,S-i,-PI*.75]])ramHorn(g,x+(x<64?2:-2),y+(y<64?2:-2),10,a,'#7a1c24',2.2);return c}
function framePlank(base,seed){const S=96,[c,g]=cvs(S),R=rng(seed),pat=g.createPattern(woodTex(base,seed),'repeat');
 const p=[[8,4],[S/2,3],[S-8,5],[S-3,12],[S-4,S/2],[S-3,S-12],[S-9,S-4],[S/2,S-3],[9,S-5],[4,S-11],[3,S/2],[5,11]];g.beginPath();p.forEach((q,i)=>i?g.lineTo(...q):g.moveTo(...q));g.closePath();g.fillStyle=pat;g.fill();
 g.save();g.clip();const q=g.createLinearGradient(0,0,0,S);q.addColorStop(0,'rgba(255,230,180,.28)');q.addColorStop(.35,'rgba(255,255,255,0)');q.addColorStop(1,'rgba(0,0,0,.45)');g.fillStyle=q;g.fillRect(0,0,S,S);g.restore();g.strokeStyle=INK;g.lineWidth=4;g.stroke();handLine(g,[[12,11],[S/2,10],[S-12,11]],1.4,'rgba(255,214,150,.6)',R);handLine(g,[[12,S-11],[S/2,S-10],[S-12,S-11]],1.4,'rgba(0,0,0,.6)',R);
 for(const[x,y]of[[13,13],[S-13,13],[13,S-13],[S-13,S-13]]){g.fillStyle=metalGrad(g,x-4,y-4,x+4,y+4);g.beginPath();g.arc(x,y,3.8,0,TAU);g.fill();g.strokeStyle=INK;g.lineWidth=1.6;g.stroke()}return c}
function medal(inner,rim,seed){const S=192,m=S/2,[c,g]=cvs(S),R=rng(seed);
 g.save();g.shadowColor='rgba(0,0,0,.65)';g.shadowBlur=9;g.shadowOffsetY=4;g.fillStyle=metalGrad(g,20,10,170,185,...rim);g.beginPath();for(let i=0;i<=64;i++){const a=i/64*TAU,r=90+(i&1?-1.5:.5);g.lineTo(m+cos(a)*r,m+sin(a)*r)}g.fill();g.restore();g.strokeStyle=INK;g.lineWidth=5;g.stroke();
 g.strokeStyle=INK;g.lineWidth=2.5;g.beginPath();for(let i=0;i<=48;i++){const a=i/48*TAU,r=i&1?84:73;g.lineTo(m+cos(a)*r,m+sin(a)*r)}g.stroke();
 g.save();g.beginPath();g.arc(m,m,69,0,TAU);g.clip();g.fillStyle=g.createPattern(leatherTex(inner,seed),'repeat');g.fillRect(0,0,S,S);const q=g.createRadialGradient(m-20,m-28,4,m,m,76);q.addColorStop(0,'rgba(255,220,180,.3)');q.addColorStop(.6,'rgba(0,0,0,0)');q.addColorStop(1,'rgba(0,0,0,.72)');g.fillStyle=q;g.fillRect(0,0,S,S);for(let i=0;i<4;i++)ramHorn(g,m+cos(i*PI/2)*48,m+sin(i*PI/2)*48,14,i*PI/2+PI/2,'rgba(255,200,120,.2)',3);g.restore();g.strokeStyle=INK;g.lineWidth=5;g.beginPath();g.arc(m,m,69,0,TAU);g.stroke();
 for(let i=0;i<8;i++){const a=i/8*TAU+PI/8,x=m+cos(a)*79,y=m+sin(a)*79;g.fillStyle=metalGrad(g,x-5,y-5,x+5,y+5);g.beginPath();g.arc(x,y,5,0,TAU);g.fill();g.strokeStyle=INK;g.lineWidth=2;g.stroke();g.fillStyle='#fff6d0';g.fillRect(x-2.5,y-2.5,2,2)}return c}
function barFrame(){const W=192,H=48,[c,g]=cvs(W,H),R=rng(61);g.strokeStyle=INK;
 g.fillStyle=metalGrad(g,0,0,0,H,'#f6e8c8','#b99a68','#6a5030');g.beginPath();g.moveTo(3,24);g.quadraticCurveTo(10,2,34,7);g.lineTo(158,7);g.quadraticCurveTo(182,2,189,24);g.quadraticCurveTo(182,46,158,41);g.lineTo(34,41);g.quadraticCurveTo(10,46,3,24);g.closePath();g.lineWidth=3.5;g.fill();g.stroke();g.clearRect(30,15,132,18);g.lineWidth=2.5;g.strokeRect(30,15,132,18);
 for(const[x,a]of[[18,-PI/2],[W-18,PI/2]])ramHorn(g,x,24,11,a,INK,2.6);for(let i=0;i<20;i++)handLine(g,[[36+i*6.2,9],[38+i*6.2,13]],1,'rgba(60,30,10,.6)',R);return c}
function liquid(a,b,seed){const[c,g]=cvs(128,32),R=rng(seed),q=g.createLinearGradient(0,0,0,32);q.addColorStop(0,a);q.addColorStop(1,b);g.fillStyle=q;g.fillRect(0,0,128,32);blotches(g,128,32,R,14,'rgba(0,0,0,.25)',5,16);for(let i=0;i<30;i++){g.fillStyle='rgba(255,230,200,.35)';g.beginPath();g.arc(R()*128,R()*32,R()*1.8+.4,0,TAU);g.fill()}g.fillStyle='rgba(255,255,255,.28)';g.fillRect(0,3,128,4);return c}
function kilimBand(){const[c,g]=cvs(160,32);g.fillStyle='#7a1426';g.fillRect(0,0,160,32);const R=rng(71);for(let x=0;x<160;x+=40){g.fillStyle='#e8b04a';g.beginPath();g.moveTo(x+20,3);g.lineTo(x+37,16);g.lineTo(x+20,29);g.lineTo(x+3,16);g.fill();g.fillStyle='#1c6a6a';g.beginPath();g.moveTo(x+20,8);g.lineTo(x+30,16);g.lineTo(x+20,24);g.lineTo(x+10,16);g.fill();ramHorn(g,x+20,19,8,0,'#f4e4c0',1.8);ramHorn(g,x,13,8,PI,'#f4e4c0',1.8);ramHorn(g,x+40,13,8,PI,'#f4e4c0',1.8)}
 for(const y of[1.5,30.5])handLine(g,[[0,y],[80,y],[160,y]],2.5,INK,R,.6);grain(g,160,32,R,600,'rgba(0,0,0,.28)','rgba(255,230,190,.18)');return c}

// ---------------- painted emblems, on a 48 grid: [path, colour] or [path, colour, stroke width]
const STEEL='#c8d4e8',WOOD='#9a6030',GOLD='#f4b83a',RED='#d02840',BONE='#f0e2c0',TEAL='#30c4bc',BLUE='#3a68d8',PINK='#f0609c',VIOLET='#9a62d8',ORANGE='#ff7a20',GREEN='#3cac60',DARK='#2e1c30',STONE='#8a84a0';
const circ=(x,y,r)=>`M${x} ${y-r}a${r} ${r} 0 1 0 .01 0z`;
const PAINT={
 sabre:[['M11 34C25 30 37 19 43 4C46 22 34 37 17 42Z',STEEL],['M14 37C26 33 35 25 40 15',BONE,1.6],['M8 29L20 41L16 45L4 33Z',GOLD],['M10 37L3 44L6 47L13 40Z',WOOD],[circ(4.5,45.5,3),GOLD]],
 bow:[['M9 4C31 6 43 18 45 40L39 41C37 24 27 13 9 10Z',WOOD],['M10 7L42 40',BONE,1.6],['M7 41L34 14',WOOD,3.4],['M43 5L40 19L35 15L32 12L29 8Z',STEEL],['M8 40L2 33L10 34L14 36ZM8 40L15 46L14 38L12 34Z',RED]],
 spear:[['M5 45L31 19',WOOD,4.5],['M27 14C33 8 40 5 46 2C43 9 40 15 34 21Z',STEEL],['M28 18C19 18 15 26 16 34C19 29 22 29 25 30C24 26 27 23 32 22Z',RED],['M26 16l6 6-3 3-6-6z',GOLD]],
 drum:[[circ(23,23,19),'#8a3420'],[circ(23,23,14),BONE],['M23 12l3 8 8 3-8 3-3 8-3-8-8-3 8-3z',RED],['M34 34l11 11',WOOD,4],[circ(44,44,3.5),BONE],['M9 36l-5 9M13 39l-2 8',GOLD,2.4]],
 mace:[['M5 43L27 21',WOOD,6],['M31 2l4 6-8 0zM45 16l-6 4 0-8zM42 4l-1 8-6-6zM18 11l7 0-4 7z',STEEL],[circ(31,16,11),STEEL],[circ(31,16,4),GOLD],['M21 23l6 6-4 4-6-6z',GOLD]],
 claws:[['M7 40C5 24 11 11 23 3C18 15 17 28 16 40Z',STEEL],['M18 41C18 26 23 14 36 6C29 18 28 30 28 42Z',STEEL],['M30 43C31 30 36 20 46 14C41 24 40 34 39 44Z',STEEL],['M5 38h36l-3 9H9z','#7a3420'],['M11 42.500h24',GOLD,2.4]],
 special:[['M24 6a18 18 0 1 1-17 11l8 3a10 10 0 1 0 9-6z',GOLD],['M29 1L15 10l13 8z',ORANGE],[circ(24,24,5),RED]],
 cast:[['M24 3L39 18L31 43H17L9 18Z',TEAL],['M9 18h30L31 43 24 18z','#1c8a96'],['M24 3L17 18h14z','#a0fff0'],['M5 8l5 5M43 8l-5 5M24 46v0',BONE,2]],
 dash:[['M4 12L22 24L4 36L10 24Z',BONE],['M19 7L46 24L19 41L28 24Z',ORANGE],['M29 18l9 6-9 6',GOLD,2.4]],
 nara:[['M24 2l5 11 10-7-2 12 9 3-8 8 7 10-12-2-1 10-8-7-8 7-1-10-12 2 7-10-8-8 9-3-2-12 10 7z',ORANGE],['M24 12c7 7 9 11 9 15a9 9 0 0 1-18 0c0-4 2-8 9-15z',GOLD],['M24 23c3 3 4 5 4 7a4 4 0 0 1-8 0c0-2 1-4 4-7z',RED]],
 ulgen:[['M24 1l5 8h-10zM24 47l-5-8h10zM1 24l8-5v10zM47 24l-8 5V19zM7 7l9 3-6 6zM41 7l-3 9-6-6zM7 41l3-9 6 6zM41 41l-9-3 6-6z',GOLD],[circ(24,24,15),BLUE],['M28 10L15 27h8l-4 13 15-19h-8z',GOLD]],
 umay:[['M22 23C14 9 8 9 1 11c2 6 5 7 8 8-3 0-4 1-5 2 3 4 6 4 9 4-2 1-2 2-3 3 4 3 8 3 12 2zM26 23c8-14 14-14 21-12-2 6-5 7-8 8 3 0 4 1 5 2-3 4-6 4-9 4 2 1 2 2 3 3-4 3-8 3-12 2z',GOLD],['M24 14c6 5 6 17 4 22l4 10-8-5-8 5 4-10c-2-5-2-17 4-22z',BONE],[circ(24,11,6),BONE],[circ(24,10,1.4),DARK],['M22 13l2 4 2-4z',ORANGE]],
 kayra:[[circ(24,24,21),VIOLET],[circ(33,13,4),GOLD],['M6 34l12-18 6 9 5-7 13 17c-4 7-10 10-18 10S10 41 6 34z',BONE],['M18 16l-4 7h9zM29 18l-3 5h7z',STEEL],['M8 39c10-4 22-4 32 0',TEAL,3]],
 ayzit:[['M24 45C9 34 3 26 3 17a11 11 0 0 1 21-4 11 11 0 0 1 21 4c0 9-6 17-21 28z',PINK],['M24 14l3 6 8-1-4 7 5 5-8 1-1 8-4-6-6 4 1-8-8-2 7-4-4-7 8 3z',BONE],[circ(23.500,25,3.500),GOLD]],
 od:[['M24 46C13 46 7 39 7 31C7 20 19 18 16 2C27 8 29 15 28 21C31 20 33 18 33 14C38 19 41 25 41 32C41 40 35 46 24 46Z',RED],['M24 44c-7 0-10-5-10-10 0-8 9-9 9-19 7 6 12 13 12 19 0 6-4 10-11 10z',ORANGE],['M24 42c-4 0-6-3-6-6 0-4 6-6 6-11 3 4 6 7 6 11s-2 6-6 6z',GOLD]],
 yel:[['M3 18h26a6.500 6.500 0 1 0-6-9',TEAL,4.5],['M3 27h35a6.500 6.500 0 1 1-6 9',BONE,4.5],['M7 36h15a5 5 0 1 1-4 8',TEAL,4.5]],
 coin:[[circ(24,24,20),GOLD],[circ(24,24,14),'#d8921e'],['M24 13l3 8 8 3-8 3-3 8-3-8-8-3 8-3z',BONE]],
 night:[['M24 2L37 18L24 46L11 18Z',VIOLET],['M11 18h26L24 46z','#5c38a8'],['M24 2L18 18h12z','#d8c0ff'],['M40 6l3 5 5 2-5 2-3 5-2-5-5-2 5-2z',BONE]],
 nail:[['M10 4h24l3 8H27l-4 34-6-34H7z',STEEL],['M10 4h24l3 8H7z',STONE],['M22 16l-1 18',BONE,1.6]],
 key:[[circ(15,15,12),GOLD],[circ(15,15,4.500),DARK],['M20 25l5-5 20 20v6h-6v-4h-4v-4h-4v-4h-4z',GOLD]],
 bead:[[circ(24,24,19),BLUE],[circ(24,24,12),BONE],[circ(24,24,8),TEAL],[circ(24,24,4),DARK],[circ(17,15,3),'#ffffff']],
 bowl:[['M16 16c-4-4 4-7 0-13M26 16c-4-4 4-7 0-13M35 17c-3-3 3-5 0-10',BONE,2.6],['M4 24h40c0 13-9 21-20 21S4 37 4 24z',WOOD],[`M4 24c0-4 9-6 20-6s20 2 20 6-9 6-20 6S4 28 4 24z`,ORANGE],['M9 35c9 5 21 5 30 0',GOLD,2.4]],
 skull:[['M24 3C12 3 5 12 5 22c0 6 3 10 8 12v10h22V34c5-2 8-6 8-12C43 12 36 3 24 3Z',BONE],[circ(16,22,5.500),DARK],[circ(32,22,5.500),DARK],[circ(16,23,1.800),RED],[circ(32,23,1.800),RED],['M24 26l-3 6h6z',DARK],['M19 37v7M24 37v7M29 37v7',DARK,2.2]],
 crown:[['M5 40V12l11 10 8-18 8 18 11-10v28z',GOLD],['M5 34h38v9H5z','#c8821e'],[circ(24,38.500,3.500),RED],[circ(13,38.500,2.500),TEAL],[circ(35,38.500,2.500),TEAL],[circ(24,5,3),RED]],
 spring:[['M24 3C33 15 40 23 40 31a16 16 0 0 1-32 0c0-8 7-16 16-28z',TEAL],['M24 14c5 7 9 12 9 17a9 9 0 0 1-18 0c0-5 4-10 9-17z','#7cf0e0'],['M15 30c0 4 2 7 5 8',BONE,3]],
 talk:[['M9 9h30v31H9z',BONE],['M4 6h8v37H4zM36 6h8v37h-8z',WOOD],['M16 17h16M16 24h16M16 31h10',DARK,2.4],[circ(32,33,4),RED]],
 up:[['M24 2l18 20H32v24H16V22H6z',GREEN],['M24 10l8 9M24 10v30',BONE,2.2]],
 hammer:[['M19 20h10v27H19z',WOOD],['M6 7h28l10 9-10 9H6z',STEEL],['M11 7v18M29 7v18',STONE,3],['M19 40h10',GOLD,3]],
 chaos:[[circ(24,24,21),DARK],['M24 9c10 0 16 7 16 14s-6 13-13 13-11-5-11-10 4-9 9-9 7 3 7 7-3 5-5 5',VIOLET,4],[circ(24,25,2.500),PINK]],
 shop:[['M8 22h32v23H8z',WOOD],['M5 8h38l3 13H2z',RED],['M14 8l-3 13h7l1-13zM29 8l1 13h7l-3-13z',BONE],['M18 30h12v15H18z',DARK],[circ(36,31,3),GOLD]],
 door:[['M6 46V21C6 10 14 3 24 3s18 7 18 18v25z',STONE],['M12 46V23c0-9 5-14 12-14s12 5 12 14v23z',WOOD],['M24 10v36M13 28h22M13 38h22',DARK,2],[circ(19,33,2.500),GOLD]],
 star:[['M24 2l6 16 16 6-16 6-6 16-6-16-16-6 16-6z',GOLD],['M24 13l3 8 8 3-8 3-3 8-3-8-8-3 8-3z',BONE]],
 heart:[['M24 44C10 33 4 26 4 17a10.500 10.500 0 0 1 20-4 10.500 10.500 0 0 1 20 4c0 9-6 16-20 27z',RED],['M11 17c0-4 3-6 6-6',BONE,3]],
 book:[['M3 9c9-4 16-2 21 2 5-4 12-6 21-2v33c-9-4-16-2-21 2-5-4-12-6-21-2z',RED],['M7 11c7-2 12-1 17 3 5-4 10-5 17-3v26c-7-2-12-1-17 3-5-4-10-5-17-3z',BONE],['M24 14v26M11 18h9M11 25h9M28 18h9M28 25h9',DARK,1.8]],
 mirror:[['M20 34h8v12h-8z',GOLD],['M24 2c11 0 17 8 17 18s-6 17-17 17S7 30 7 20 13 2 24 2z',GOLD],['M24 7c8 0 12 6 12 13s-4 12-12 12-12-5-12-12S16 7 24 7z',TEAL],['M17 17c1-4 3-5 6-6',BONE,3]],
 room:[['M3 12h6v34H3zM39 22h6v24h-6z',WOOD],['M9 28h30v12H9z',RED],['M11 22h11v7H11z',BONE],['M22 28v12M30 28v12',GOLD,3]],
 paw:[[circ(8,21,5),WOOD],[circ(18,10,5.500),WOOD],[circ(31,10,5.500),WOOD],[circ(40,21,5),WOOD],['M24 22c-7 0-13 9-13 15 0 6 4 7 8 5 3-1 7-1 10 0 4 2 8 1 8-5 0-6-6-15-13-15z',GOLD]],
 dice:[['M8 10l30-4 4 30-30 6z',BONE],[circ(17,18,3),DARK],[circ(25,24,3),DARK],[circ(33,30,3),DARK],[circ(33,16,3),RED],[circ(17,32,3),RED]],
 pause:[['M12 8h9v32h-9zM28 8h9v32h-9z',BONE]],play:[['M11 6l31 18-31 18z',BONE]],
 sound:[['M5 17h9L27 6v36L14 31H5z',BONE],['M33 17c4 4 4 10 0 14M38 11c8 7 8 19 0 26',GOLD,3.4]],
 mute:[['M5 17h9L27 6v36L14 31H5z',STONE],['M32 17l13 14M45 17L32 31',RED,4.5]],
 check:[['M6 26l12 13L42 9',GREEN,8]],back:[['M30 6L10 24l20 18v-11h12V17H30z',BONE]]
};
const PAINTED={};
function paintInto(g,n,S){const R=rng(n.length*97+n.charCodeAt(0));g.save();g.scale(S/52,S/52);g.translate(2,2);g.lineCap=g.lineJoin='round';
 for(const[d,col,sw]of PAINT[n]){const p=new Path2D(d);
  if(sw){g.strokeStyle=INK;g.lineWidth=sw+2.8;g.stroke(p);g.strokeStyle=col;g.lineWidth=sw;g.stroke(p);g.save();g.translate(-.5,-.6);g.strokeStyle='rgba(255,255,255,.3)';g.lineWidth=sw*.3;g.stroke(p);g.restore();continue}
  g.strokeStyle=INK;g.lineWidth=3.4;g.stroke(p);g.fillStyle=col;g.fill(p);g.save();g.clip(p);const q=g.createLinearGradient(8,6,40,44);q.addColorStop(0,'rgba(255,250,220,.45)');q.addColorStop(.45,'rgba(255,255,255,0)');q.addColorStop(1,'rgba(30,0,30,.55)');g.fillStyle=q;g.fillRect(-4,-4,56,56);
  g.strokeStyle='rgba(30,5,20,.3)';g.lineWidth=.7;for(let x=-24;x<48;x+=3.2){g.beginPath();g.moveTo(x+24+R(),48);g.lineTo(x+48+R(),24+R()*4);g.stroke()}for(let i=0;i<60;i++){g.fillStyle=R()<.5?'rgba(0,0,0,.18)':'rgba(255,255,255,.22)';g.fillRect(R()*48,R()*48,.8,.8)}
  g.translate(1.1,1.3);g.strokeStyle='rgba(255,252,230,.55)';g.lineWidth=1;g.stroke(p);g.restore();g.strokeStyle=INK;g.lineWidth=1.1;g.stroke(p)}
 g.restore()}
function paintIcon(n){if(!PAINTED[n]){const[c,g]=cvs(104);paintInto(g,n,104);Pics.set('i-'+n,c);PAINTED[n]=Pics.of('i-'+n)}return PAINTED[n]}

// ---------------- our own letters, cut with a broad pen: width|x,y x,y;...
const GLYPH={A:'7|0,10 3.500,0 7,10;1.500,6.500 5.500,6.500',B:'6|0,10 0,0 4,0 5.500,1.300 5.500,3.500 4,4.800 0,4.800;4,4.800 6,6.300 6,8.600 4.500,10 0,10',C:'6|6,1.500 4.200,0 2,0 0,2.500 0,7.500 2,10 4.200,10 6,8.500',D:'6.500|0,0 0,10 3.500,10 6.500,7 6.500,3 3.500,0 0,0',E:'5.500|5.500,0 0,0 0,10 5.500,10;0,4.800 4,4.800',F:'5.500|5.500,0 0,0 0,10;0,4.800 4,4.800',G:'6.500|6,1.500 4.200,0 2,0 0,2.500 0,7.500 2,10 4.500,10 6.500,8.500 6.500,5.500 4,5.500',H:'6|0,0 0,10;6,0 6,10;0,5 6,5',I:'1.400|.7,0 .7,10',J:'4.500|4.500,0 4.500,8 3,10 1,10 0,8.500',K:'6|0,0 0,10;5.500,0 0,5.500;2,4 6,10',L:'5|0,0 0,10 5,10',M:'8|0,10 .5,0 4,6.500 7.500,0 8,10',N:'6.500|0,10 0,0 6.500,10 6.500,0',O:'7|2.200,0 4.800,0 7,2.800 7,7.200 4.800,10 2.200,10 0,7.200 0,2.800 2.200,0',P:'5.500|0,10 0,0 4,0 5.500,1.500 5.500,4 4,5.500 0,5.500',Q:'7|2.200,0 4.800,0 7,2.800 7,7.200 4.800,10 2.200,10 0,7.200 0,2.800 2.200,0;4,7 7.500,11',R:'6|0,10 0,0 4,0 5.500,1.500 5.500,4 4,5.500 0,5.500;2.500,5.500 6,10',S:'5.500|5.500,1.300 4,0 1.500,0 0,1.500 0,3.500 1.500,4.800 4,5.300 5.500,6.700 5.500,8.600 4,10 1.500,10 0,8.700',T:'6|0,0 6,0;3,0 3,10',U:'6|0,0 0,7.500 2,10 4,10 6,7.500 6,0',V:'6.500|0,0 3.200,10 6.500,0',W:'9|0,0 2.200,10 4.500,3 6.800,10 9,0',X:'6|0,0 6,10;6,0 0,10',Y:'6|0,0 3,5 6,0;3,5 3,10',Z:'6|0,0 6,0 0,10 6,10',
 0:'5.500|1.800,0 3.700,0 5.500,2.500 5.500,7.500 3.700,10 1.800,10 0,7.500 0,2.500 1.800,0',1:'3|0,2.300 2.300,0 2.300,10',2:'5|0,1.500 1.500,0 3.800,0 5,1.500 5,3.500 0,10 5,10',3:'5|0,1 1.500,0 3.800,0 5,1.500 5,3.500 3.500,4.800 1.800,4.800;3.500,4.800 5,6.300 5,8.600 3.500,10 1.500,10 0,9',4:'6|4.500,10 4.500,0 0,7 6,7',5:'5|5,0 .5,0 0,4.500 3.500,4.500 5,6 5,8.500 3.500,10 0,9.500',6:'5.500|4.500,0 1.500,2.500 0,6 0,8.500 1.500,10 4,10 5.500,8.500 5.500,6 4,4.800 .5,5.500',7:'5.500|0,0 5.500,0 2,10',8:'5.500|1.500,0 4,0 5.300,1.300 5.300,3.500 4,4.800 1.500,4.800 .2,3.500 .2,1.300 1.500,0;1.500,4.800 0,6.300 0,8.700 1.500,10 4,10 5.500,8.700 5.500,6.300 4,4.800',9:'5.500|5,4.500 1.500,5.200 0,4 0,1.500 1.500,0 4,0 5.500,1.500 5.500,4 4,7.500 1,10',
 '’':'1.500|1.200,0 .4,2.400',"'":'1.500|1.200,0 .4,2.400',',':'1.500|1,9 .2,11.500','.':'1.200|.6,9.200 .6,10',':':'1.200|.6,3.200 .6,4;.6,8.200 .6,9','!':'1.400|.7,0 .7,6.500;.7,9.200 .7,10','?':'5|0,1.500 1.500,0 3.500,0 5,1.500 5,3 2.500,5 2.500,6.800;2.500,9.200 2.500,10','-':'4|.5,5.500 3.500,5.500','·':'1.400|.7,4.600 .7,5.400','/':'4|4,0 0,10','+':'5|2.500,2.500 2.500,7.500;0,5 5,5'};
const DOTS=';2,-2.400 2,-1.600;4.800,-2.400 4.800,-1.600',CED=';2.800,10 3.600,11.200 2.200,12.200';
for(const[k,base,extra]of[['Ç','C',CED],['Ş','S',CED],['Ö','O',DOTS],['Ü','U',';1.700,-2.400 1.700,-1.600;4.300,-2.400 4.300,-1.600'],['Ğ','G',';1.800,-2.800 3.200,-1.500 4.600,-2.800'],['İ','I',';.7,-2.400 .7,-1.600'],['Â','A',';2.200,-1.300 3.500,-2.700 4.800,-1.300']])GLYPH[k]=GLYPH[base]+extra;
const GC={};
function glyph(ch){if(GC[ch]!==undefined)return GC[ch];const s=GLYPH[ch];if(!s)return GC[ch]=null;const[w,body]=s.split('|'),nx=.78,ny=-.5,quads=[],lines=[];
 for(const st of body.split(';')){if(!st)continue;const p=st.split(' ').map(q=>q.split(',').map(Number));lines.push('M'+p.map(q=>q.join(' ')).join('L'));for(let i=1;i<p.length;i++){const a=p[i-1],b=p[i];let q=[[a[0]+nx,a[1]+ny],[b[0]+nx,b[1]+ny],[b[0]-nx,b[1]-ny],[a[0]-nx,a[1]-ny]];if((b[0]-a[0])*ny-(b[1]-a[1])*nx>0)q=q.reverse();quads.push('M'+q.map(v=>v[0].toFixed(2)+' '+v[1].toFixed(2)).join('L')+'Z')}}
 return GC[ch]={w:+w,q:quads.join(''),l:lines.join('')}}
// words in our letters; each word wraps as one piece
function lett(text,cls=''){const up=String(text).toLocaleUpperCase(TR?'tr':'en');return`<span class="lt ${cls}" role="text" aria-label="${text}">`+up.split(' ').map(word=>{let x=0,q='',l='';for(const ch of word){const G_=glyph(ch);if(!G_)continue;if(G_.q||G_.l){q+=`<path transform="translate(${x} 0)" d="${G_.q}"/>`;l+=`<path transform="translate(${x} 0)" d="${G_.l}"/>`}x+=G_.w+2.3}const W=max(1,x-2.3)+3.4;
  return`<svg aria-hidden="true" viewBox="-1.700 -3.800 ${W} 17" style="width:${(W/12).toFixed(3)}em;height:${(17/12).toFixed(3)}em"><g class="o">${q}<g class="s">${l}</g></g><g class="f">${q}<g class="s">${l}</g></g></svg>`}).join(' ')+'</span>'}

// ---------------- faces for the talk box, drawn from the very figures that walk the halls
const FACE={};
function face(model,col){if(FACE[model])return FACE[model];if(!gl)return'';const S=min(256,cv.width,cv.height),a=mkActor(model,null);
 const keep={eye:Cam.eye,r:Cam.r,u:Cam.u,f:Cam.f,vp:new Float32Array(Cam.vp),tx:Cam.tx,tz:Cam.tz},pal=Glx.pal,lights=Lights.slice();
 const A=a.a;let tg,dist;
 if(a.kind!=='man'&&model!=='gate'&&model!=='abra'&&model!=='yutpa'){const P=rigOf(model).pos,q=a.kind==='quad';if(q)poseQuad(A,{t:1,run:0,phase:0,seed:2},.016);else{A.a.fill(0);A.o.fill(0)}A.solve(0,0,0,0,1);const top=Math.max(.5,...P.map(p=>p[1])),deep=Math.max(.3,...P.map(p=>Math.abs(p[2])+Math.abs(p[0])*.5));tg=[0,top*.7,q?deep*.45:0];dist=Math.max(top*2.6,deep*3.4,1.9);if(q){tg=[0,top*.78,Math.max(...P.map(p=>p[2]))*.75];dist=2.1}}
 else if(a.kind==='man'){poseHuman(A,{t:1.3,run:0,phase:0,seed:2},.016);A.solve(0,0,0,0,1);const h=A.at(5);tg=[h[0],h[1]-.02,h[2]];dist=model==='yelb'?5.6:model==='tepe'||model==='erlik'?2.9:model==='alk'?3:2;tg[1]-=model==='erlik'?.02:.07;if(model==='balbal')dist=2.8}
 else if(model==='gate'){A.a.fill(0);A.o.fill(0);A.solve(0,0,0,0,1);tg=[0,3.1,0];dist=11}
 else{const pts=Array.from({length:SN},(_,i)=>[-sin(i*.25)*i*.18,1-i*.02,-i*.46]);poseSerpent(A,pts,.55,1);tg=[0,.85,.3];dist=4.4}
 const dir=V.norm([.38,.16,.9]),eye=[tg[0]+dir[0]*dist,tg[1]+dir[1]*dist,tg[2]+dir[2]*dist],v=M4.look(eye,tg,[0,1,0]);M4.mul(M4.persp(.42,1,dist*.3,dist*3),v,Cam.vp);Cam.eye=eye;Cam.r=[v[0],v[4],v[8]];Cam.u=[v[1],v[5],v[9]];Cam.f=[v[2],v[6],v[10]];Cam.tx=tg[0];Cam.tz=tg[2];
 Glx.pal=PAL[4];Lights.length=0;Lights.push({x:-1.6,y:tg[1]+.6,z:1.6,r:dist*1.9,c:[1.25,.85,.5]},{x:1.8,y:tg[1],z:.6,r:dist*1.7,c:[.25,.6,.8]});
 const c3=hex(col);gl.viewport(0,0,S,S);gl.enable(gl.SCISSOR_TEST);gl.scissor(0,0,S,S);gl.clearColor(c3[0]*.3,c3[1]*.22,c3[2]*.3,1);gl.enable(gl.DEPTH_TEST);gl.depthMask(true);gl.disable(gl.BLEND);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);gl.enable(gl.CULL_FACE);
 for(const it of a.it){it.tint=null;it.ol=.0022}Glx.pass(a.it,0);Glx.pass(a.it,1);gl.disable(gl.SCISSOR_TEST);
 const[c,g]=cvs(192);g.drawImage(cv,0,cv.height-S,S,S,0,0,192,192);
 const q=g.createRadialGradient(96,84,60,96,96,140);q.addColorStop(0,'rgba(0,0,0,0)');q.addColorStop(1,'rgba(10,0,14,.85)');g.fillStyle=q;g.fillRect(0,0,192,192);
 const R=rng(model.length*13);g.strokeStyle='rgba(20,0,20,.16)';g.lineWidth=1;for(let x=-192;x<192;x+=5){g.beginPath();g.moveTo(x+192,192);g.lineTo(x+192+90,192-90-R()*30);g.stroke()}
 Object.assign(Cam,{eye:keep.eye,r:keep.r,u:keep.u,f:keep.f,tx:keep.tx,tz:keep.tz});Cam.vp.set(keep.vp);Glx.pal=pal;Lights.length=0;Lights.push(...lights);G.frameDue=true;
 Pics.set('f-'+model,c);return FACE[model]=Pics.of('f-'+model)}
const FACEOF={X:{alk:['alk','#c01830'],serp:['abra','#0a8a6a'],yelb:['yelb','#7a4ab0'],gate:['gate','#3a50c0']},Y:{serp:['yutpa','#0a6a8a']}};

// ---------------- hand it all to the page
function artInit(){const st=document.documentElement.style,set=(k,make)=>st.setProperty(k,`url(${Pics.file(k.slice(2),make)})`);
 set('--leather',()=>leatherTex('#3a1622',3));set('--paper',()=>paperTex(5));set('--wood',()=>woodTex());set('--fWood',()=>frameWood());set('--fPaper',()=>framePaper());set('--plank',()=>framePlank('#6a3a1c',12));set('--plankRed',()=>framePlank('#96202e',14));
 const RIM=['#ffe2a0','#b9781e','#5a300a'],IRON=['#e8eefc','#7a86a8','#2c3048'];set('--mAtk',()=>medal('#8a1c2c',RIM,41));set('--mBtn',()=>medal('#3a2030',RIM,42));set('--mDash',()=>medal('#1c3a48',IRON,43));set('--mNara',()=>medal('#4a1c58',RIM,44));
 set('--bar',()=>barFrame());set('--blood',()=>liquid('#ff5a5a','#8a0c24',51));set('--shieldfill',()=>liquid('#ffeaa0','#c88a1a',52));set('--bossfill',()=>liquid('#ff9a40','#a01428',53));set('--band',()=>kilimBand());
 document.body.insertAdjacentHTML('beforeend','<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs><linearGradient id="lg" x1="0" y1="0" x2="0" y2="10" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fffaf0"/><stop offset=".55" stop-color="#ffe0a0"/><stop offset="1" stop-color="#e8943a"/></linearGradient></defs></svg>')}
