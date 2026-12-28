'use strict';
/* The village room: whitewashed walls, a bench with cushions, the hearth, snow at the window, a low table with a kilim over it, and the old man behind it.
   Drawn small and coarse by gl.js with one flame that throws real shadows; a plain painting stands in where the phone cannot do it. */
const SC={pan:0,px:0,after:null,mode:'wax',mask:null,mood:0,look:0,shut:0,tall:1,view:'table',on:true,dark:0,leave:0};
const tile=(f,seed=1)=>{const c=cv(128),g=c.getContext('2d');f(g,Rng(seed));return c};
const speck=(g,r,k)=>dust(g,128,128,r,k);
const lozenge=(g,x,y,a,b,col)=>{g.fillStyle=col;g.beginPath();g.moveTo(x,y-b);g.lineTo(x+a,y);g.lineTo(x,y+b);g.lineTo(x-a,y);g.fill()};
/** The weave everyone sits around. */
function kilimOn(g,r,pal,big){g.fillStyle=pal[0];g.fillRect(0,0,128,128);const s=big?64:32;for(let y=0;y<=128;y+=s)for(let x=0;x<=128;x+=s){const o=(y/s%2)*s/2;lozenge(g,x+o,y,s*.5,s*.5,pal[1]);lozenge(g,x+o,y,s*.36,s*.36,pal[2]);lozenge(g,x+o,y,s*.22,s*.22,pal[0]);lozenge(g,x+o,y,s*.1,s*.1,pal[3])}g.globalAlpha=.16;g.fillStyle='#000';for(let y=0;y<128;y+=2)g.fillRect(0,y,128,1);g.globalAlpha=1;speck(g,r,22)}
const TILES=()=>[
 tile((g,r)=>{g.fillStyle='#e8e4da';g.fillRect(0,0,128,128);speck(g,r,16)}),
 tile((g,r)=>{for(let i=0;i<4;i++){g.fillStyle=['#8a5c34','#7c5230','#926339','#80552f'][i];g.fillRect(0,i*32,128,32);g.fillStyle='#2a1808';g.fillRect(0,i*32,128,2);g.strokeStyle='rgba(40,20,6,.45)';for(let k=0;k<5;k++){g.beginPath();const y=i*32+5+r()*24;g.moveTo(0,y);g.bezierCurveTo(40,y+r()*7-3,80,y+r()*7-3,128,y);g.stroke()}g.fillRect(r()*120,i*32,2,32)}speck(g,r,20)},2),
 tile((g,r)=>{g.fillStyle='#d8cdb8';g.fillRect(0,0,128,128);blot(g,128,128,r,9,'rgba(110,84,50,',.1,.6);g.strokeStyle='rgba(90,66,40,.35)';for(let i=0;i<4;i++){g.beginPath();let x=r()*128,y=r()*128;g.moveTo(x,y);for(let k=0;k<4;k++)g.lineTo(x+=r()*20-10,y+=r()*16);g.stroke()}speck(g,r,18)},3),
 tile((g,r)=>kilimOn(g,r,['#8e2f22','#d8a848','#24474a','#efe2c2'],true),4),
 tile((g,r)=>kilimOn(g,r,['#2c4a50','#c9793a','#efe0bc','#8e2f22']),5),
 tile((g,r)=>{for(let y=0;y<4;y++)for(let x=0;x<4;x++){const v=120+r()*50|0;g.fillStyle='rgb('+v+','+(v*.94|0)+','+(v*.84|0)+')';g.fillRect(x*34-(y%2)*17,y*32,33,31)}g.fillStyle='#4a4038';for(let y=0;y<4;y++)g.fillRect(0,y*32+30,128,2);speck(g,r,26)},6),
 tile((g,r)=>{const a=g.createRadialGradient(64,64,4,64,64,64);a.addColorStop(0,'#f0b070');a.addColorStop(1,'#a8602c');g.fillStyle=a;g.fillRect(0,0,128,128);g.strokeStyle='rgba(70,30,8,.5)';for(let i=1;i<7;i++){g.beginPath();g.arc(64,64,i*10,0,TAU);g.stroke()}for(let i=0;i<24;i++){const q=i/24*TAU;lozenge(g,64+Math.cos(q)*45,64+Math.sin(q)*45,3,5,'rgba(90,40,10,.6)')}speck(g,r,14)},7),
 tile((g,r)=>{const a=g.createLinearGradient(0,0,0,128);a.addColorStop(0,'#1c2c4c');a.addColorStop(1,'#6a86a8');g.fillStyle=a;g.fillRect(0,0,128,128);g.fillStyle='#e8f0f6';g.beginPath();g.moveTo(0,128);g.lineTo(0,96);g.quadraticCurveTo(40,78,70,96);g.quadraticCurveTo(100,110,128,90);g.lineTo(128,128);g.fill();g.fillStyle='#142036';for(const x of[18,34,104]){g.beginPath();g.moveTo(x,60);g.lineTo(x+9,98);g.lineTo(x-9,98);g.fill()}g.fillStyle='#f4f0dc';g.beginPath();g.arc(88,30,10,0,TAU);g.fill();g.fillStyle='#fff';for(let i=0;i<60;i++)g.fillRect(r()*128,r()*128,1.6,1.6);g.fillStyle='#3a2412';g.fillRect(60,0,8,128);g.fillRect(0,58,128,7)},8),
 tile((g,r)=>{g.fillStyle='#e4ddca';g.fillRect(0,0,128,128);g.fillStyle='#2a2622';for(let i=0;i<9;i++)g.fillRect(14,34+i*9,60+r()*40,3);g.fillRect(14,12,100,12);speck(g,r,14)},9),
 tile((g,r)=>{g.fillStyle='#5a3a1e';g.fillRect(0,0,128,128);for(let y=0;y<5;y++)for(let x=0;x<6;x++){g.fillStyle='#d8b05a';g.beginPath();g.arc(12+x*21,14+y*25,6,0,TAU);g.fill();g.fillStyle='#0c0c10';g.beginPath();g.arc(12+x*21,14+y*25,3,0,TAU);g.fill()}g.lineWidth=2.6;for(let i=0;i<7;i++){g.strokeStyle=['#8e2f22','#24474a','#c9793a'][i%3];g.beginPath();const a=12+r.i(6)*21,b=12+r.i(6)*21;g.moveTo(a,14+r.i(3)*25);g.bezierCurveTo(a,120,b,130,b,14+(2+r.i(3))*25);g.stroke()}speck(g,r,14)},10)];
/** The old man himself, or whoever's face he has on. */
function drawHost(c,S){const g=c.getContext('2d'),W=c.width;g.clearRect(0,0,W,W);g.save();g.scale(W/200,W/200);const ink='#1a100a',P=(f,col)=>{g.fillStyle=col;g.beginPath();f();g.fill()};const line=(pts,w,col=ink)=>{g.strokeStyle=col;g.lineWidth=w;g.lineCap='round';g.lineJoin='round';g.beginPath();pts.forEach((p,i)=>i?p.length>2?g.quadraticCurveTo(...p):g.lineTo(...p):g.moveTo(...p));g.stroke()};
  const m=S.mode,coat=['#3a3a3a','#707070'];
  // shoulders under a felt coat
  P(()=>{g.moveTo(4,200);g.bezierCurveTo(8,140,40,124,74,116);g.lineTo(126,116);g.bezierCurveTo(160,124,192,140,196,200)},ink);
  P(()=>{g.moveTo(9,200);g.bezierCurveTo(14,144,44,129,76,121);g.lineTo(124,121);g.bezierCurveTo(156,129,186,144,191,200)},coat[0]);
  P(()=>{g.moveTo(9,200);g.bezierCurveTo(14,144,44,129,76,121);g.lineTo(84,200)},coat[1]);
  for(let i=0;i<16;i++){line([[18+i*4,196-i*2],[20+i*4,176-i*2.6]],1.1,'rgba(20,10,4,.35)')}
  P(()=>{g.moveTo(72,122);g.lineTo(100,190);g.lineTo(128,122)},'#d9cdb2');line([[100,150],[100,190]],2);for(let i=0;i<3;i++)P(()=>g.arc(100,160+i*12,2,0,TAU),ink);
  // a scarf
  P(()=>{g.moveTo(62,120);g.bezierCurveTo(80,142,120,142,138,120);g.lineTo(134,108);g.lineTo(66,108)},'#8e2f22');for(let i=0;i<9;i++)line([[68+i*8,114],[70+i*7.6,128+Math.sin(i/8*PI)*6]],1.2,'#5a1a12');
  const hx=100+S.look*3;
  if(S.mask){const im=maskFor(S.mask);P(()=>g.ellipse(hx,68,44,52,0,0,TAU),ink);for(const s of[-1,1]){const x=hx+s*22.8,y=62;P(()=>g.ellipse(x,y,12,8,0,0,TAU),'#e8dcc4');if(!S.shut){P(()=>g.ellipse(x+S.look*4,y+1,4.6,5.4,0,0,TAU),'#3a2412');P(()=>g.ellipse(x+S.look*4-1.4,y-1,1.4,1.4,0,0,TAU),'#fff')}else P(()=>g.ellipse(x,y,12,8,0,0,TAU),'#a87c58')}g.drawImage(im,hx-60,8,120,120)}
  else{const skin='#7a6548',lit='#f6ead2';
    P(()=>g.ellipse(hx,70,39,48,0,0,TAU),ink);P(()=>g.ellipse(hx,70,36,45,0,0,TAU),skin);g.save();g.beginPath();g.ellipse(hx,70,36,45,0,0,TAU);g.clip();P(()=>g.ellipse(hx-16,68,28,44,0,0,TAU),lit);g.restore();
    for(const s of[-1,1])P(()=>g.ellipse(hx+s*37,72,6,10,0,0,TAU),s<0?lit:skin);
    // brows and eyes
    for(const s of[-1,1]){const x=hx+s*15,y=64;P(()=>g.ellipse(x,y,8.4,S.shut?1:5.4,0,0,TAU),'#f0e4cc');if(!S.shut){P(()=>g.arc(x+S.look*3.4,y+.6,3.8,0,TAU),'#3a2412');P(()=>g.arc(x+S.look*3.4-1.2,y-.8,1.2,0,TAU),'#fff')}line([[x-9,y-1],[x,y-7.6,x+9,y-1]],1.8);line([[x-7,y+7],[x,y+10,x+8,y+6]],1.5,ink);
      const up=S.mood>0?-3:S.mood<0?3:0;line([[x-s*10,y-11-up*.4],[x,y-17+up*.3,x+s*12,y-10-Math.abs(up)*.2+(S.mood<0?-3:0)]],7,ink);line([[x-s*10,y-11-up*.4],[x,y-17+up*.3,x+s*12,y-10-Math.abs(up)*.2+(S.mood<0?-3:0)]],3.4,'#f8f4ea')}
    line([[hx-1,62],[hx-7,82,hx-2,85],[hx+6,84]],2.4);line([[hx-24,82],[hx-18,90]],1.2,'rgba(60,24,8,.5)');line([[hx+24,82],[hx+18,90]],1.2,'rgba(60,24,8,.5)');for(const y of[44,49])line([[hx-14,y],[hx,y-3,hx+14,y]],1.1,'rgba(60,24,8,.45)');
    // beard
    P(()=>{g.moveTo(hx-37,76);g.bezierCurveTo(hx-38,120,hx-14,146,hx,150);g.bezierCurveTo(hx+14,146,hx+38,120,hx+37,76);g.bezierCurveTo(hx+28,92,hx+16,92,hx,93);g.bezierCurveTo(hx-16,92,hx-28,92,hx-37,76)},ink);
    P(()=>{g.moveTo(hx-34,82);g.bezierCurveTo(hx-34,118,hx-13,142,hx,146);g.bezierCurveTo(hx+13,142,hx+34,118,hx+34,82);g.bezierCurveTo(hx+26,95,hx+14,95,hx,96);g.bezierCurveTo(hx-14,95,hx-26,95,hx-34,82)},'#e8e2d4');
    for(let i=0;i<15;i++){const u=i/14*2-1;line([[hx+u*30,96+(1-u*u)*8],[hx+u*24,112+(1-u*u)*12,hx+u*14,122+(1-u*u)*20]],1.7,ink)}
    P(()=>{g.moveTo(hx,88);g.bezierCurveTo(hx-10,84,hx-24,90,hx-30,100);g.bezierCurveTo(hx-18,102,hx-8,100,hx,95);g.bezierCurveTo(hx+8,100,hx+18,102,hx+30,100);g.bezierCurveTo(hx+24,90,hx+10,84,hx,88)},'#f8f4ea');line([[hx-30,100],[hx-16,102,hx,95],[hx+16,102,hx+30,100]],1.4);
    line(S.mood>0?[[hx-9,106],[hx,112,hx+9,106]]:S.mood<0?[[hx-8,109],[hx,105,hx+8,109]]:[[hx-8,107],[hx+8,107]],2.2)}
  if(!S.mask){// a felt cap with a band
    P(()=>{g.moveTo(hx-38,48);g.bezierCurveTo(hx-38,4,hx+38,4,hx+38,48);g.bezierCurveTo(hx+20,38,hx-20,38,hx-38,48)},ink);P(()=>{g.moveTo(hx-35,44);g.bezierCurveTo(hx-34,9,hx+34,9,hx+35,44);g.bezierCurveTo(hx+20,35,hx-20,35,hx-35,44)},m==='volt'?'#7a5a2a':m==='ink'?'#6a6660':'#7a4a28');for(let i=0;i<9;i++)lozenge(g,hx-30+i*7.5,38-Math.sin(i/8*PI)*4,2.6,3.6,'#e8d29a')}
  g.restore()}
const maskCache={};const maskFor=id=>maskCache[id]||(maskCache[id]=maskOf(id));
const LOOK={wax:{LC:[3.3,1.95,.92],R:4.6,A:[.062,.05,.046],F:[.05,.03,.02],WC:[.5,.7,1.1],CL:[.22,.22,.22],CA:[.4,.33,.27]},volt:{LC:[1.5,2.05,2.4],R:4.8,A:[.05,.072,.086],F:[.02,.04,.055],WC:[.4,.7,1.2],CL:[.2,.2,.2],CA:[.36,.42,.45]},ink:{LC:[2.3,2,1.6],R:5,A:[.085,.085,.085],F:[.07,.068,.064],WC:[.8,.85,1],CL:[.2,.2,.2],CA:[.46,.45,.43]}};
class Room3{
  constructor(cv0){this.e=new Eye(cv0);this.e.setTiles(TILES());this.hc=cv(420);this.hk='';this.ht=null;this.build();this.fit()}
  build(){const e=this.e,G=new Geo(),P=(x,y,z,w,h,d,c,t,u=3,s='')=>G.ink(c,t,u).box(x,y,z,w,h,d,x+z,s);
    P(0,-.1,0,16,.2,14,0xb09070,1,4);G.ink(0xffffff,4,5).box(0,.02,1.2,9,.04,8);
    P(0,3.4,-5.4,16,7,.3,0xf2e6d0,2,5);P(-7,3.4,0,.3,7,12,0xe6d8c0,2,5);P(7,3.4,0,.3,7,12,0xe6d8c0,2,5);
    const U=new Geo();for(let i=-3;i<=3;i++)U.ink(0x8a6040,1,2).box(i*2.3,6.4,0,.36,.4,12,i);U.ink(0x9a7850,1,4).box(0,6.75,0,16,.2,14);this.roof=e.build(U);
    // the bench along the wall, its cushions
    P(0,.55,-4.3,11,1.1,1.7,0xc89a68,1,3);G.ink(0xffffff,3,3).box(0,1.16,-4.3,11,.14,1.75);for(let i=0;i<6;i++){G.ink([0xffffff,0xe8c8a0][i%2],i%2?4:3,1.6).push().go(-4.4+i*1.76,1.8,-4.9,-.22,0,0).box(0,0,0,1.5,1.1,.34).pop()}
    // the window, deep in the wall
    P(3.6,4,-5.2,2.5,2.7,.2,0x7a5030,1,2);G.ink(0xffffff,7,2.05,.55).box(3.6,4,-5.08,2.05,2.25,.06);P(3.6,2.62,-4.98,2.8,.14,.6,0x8a6040,1,2);
    // the hearth
    P(-6.2,1.7,-2.4,1.4,3.4,2.6,0xffffff,5,2.4);P(-5.46,1.0,-2.4,.1,1.7,1.5,0x140c08,0,2);P(-6.1,4.6,-2.4,1.1,2.6,1.7,0xf0e4cc,2,3);P(-5.6,3.46,-2.4,1.0,.16,2.9,0x7a5030,1,2);G.ink(0xff8030,0,1,1.6).ball(-5.42,.36,-2.6,.2,.7,7);G.ink(0xff5a18,0,1,1.3).ball(-5.4,.34,-2.2,.17,.7,7);G.ink(0x6a4426,1,1).bar([-5.5,.25,-3],[-5.3,.3,-1.8],.12);
    // a shelf with jugs, plates; a lute; coats
    P(-1.9,4.5,-5.05,3.6,.12,.6,0x8a6040,1,2);for(let i=0;i<4;i++)G.ink([0xc8743a,0xd8c8a8,0x4a7078,0xb86a34][i],i===2?0:6,1).lathe(-3.2+i*.86,4.56,-5.02,[.14,0,.26,.18,.26,.4,.12,.6,.16,.72],9);
    G.ink(0xd89048,6,1.3).push().go(.7,4.6,-5.2,PI/2).lathe(0,0,0,[.01,0,.5,0,.5,.06,.01,.06],16).pop();G.ink(0xffffff,3,2.4).box(-1.9,3.1,-5.2,2.4,1.5,.04);
    P(6.7,4.2,-1.4,.2,.2,2.6,0x7a5030,1,2);G.ink(0x6a3a2a,0,2).box(6.55,3.1,-2,.3,2,.8);G.ink(0x3a5058,0,2).box(6.55,3.2,-.9,.3,1.8,.7);
    // a cupboard, the door, a picture, the lute in the corner
    P(-6.55,1.7,1.4,.9,3.4,2.1,0x8a5c38,1,2);P(-6.05,1.75,.9,.06,2.9,.9,0xa87448,1,2);P(-6.05,1.75,1.92,.06,2.9,.9,0xa87448,1,2);G.ink(0xd8a850,6,1).ball(-5.98,1.8,1.32,.08).ball(-5.98,1.8,1.5,.08);
    P(6.84,2.3,1.3,.14,4.4,2.3,0x6a4426,1,2);for(let i=0;i<4;i++)P(6.74,2.3,.48+i*.55,.08,4.1,.5,0x8a5c38,1,2);P(6.7,3.4,1.3,.08,.2,2.1,0x4a3020,1,2);P(6.7,1.1,1.3,.08,.2,2.1,0x4a3020,1,2);
    P(5.75,4.1,-5.2,1.3,1.5,.1,0x6a4426,1,2);G.ink(0xe8dcc0,2,3).box(5.75,4.1,-5.13,1,1.2,.04);G.ink(0x3a2414,0,1).push().go(5.75,4.1,-5.09,0,0,PI/4).box(0,0,0,.36,.36,.02).pop();
    G.ink(0xa8602c,1,1).push().go(5.6,1.2,-4.2,-.2,0,-.12).ball(0,.4,0,.52,1.25,10).bar([0,.9,0],[0,2.7,0],.07);G.pop();for(let i=0;i<5;i++)G.ink(0xf0e4c4,0,1).lathe(-5.62,3.55,-3.3+i*.42,[.07,0,.07,.2+i*7%3*.1,.01,.22+i*7%3*.1],7);
    this.still=e.build(G);
    // what each night brings in
    const V=new Geo();V.ink(0xffffff,9,2.2).box(-4.1,2.7,-4.1,2.3,3,.9);V.ink(0x8a6040,1,2).box(-4.1,4.3,-4.1,2.5,.2,1.1);for(let i=0;i<5;i++)V.ink([0x9fe0ff,0xffd070][i%2],0,1,1.5).ball(-4.95+i*.42,4,-3.6,.08);this.volt=e.build(V);
    const K=new Geo();K.ink(0x4a4844,0,2).box(-4.2,1.4,-3.8,2.2,2.8,.3);K.ink(0x3a3836,0,2).box(-4.2,1.5,-3.2,2.4,.3,1.5);K.ink(0x5a5854,0,2).bar([-4.2,2.8,-3.6],[-3,3.9,-2.8],.1);K.ink(0x2a2826,0,2).ball(-3,3.9,-2.8,.18);for(let i=0;i<5;i++)K.ink(0xffffff,8,1.1).push().go(-2.6+i*1.25,3.2+(i%2)*.3,-5.16,0,0,(i%3-1)*.1).box(0,0,0,.9,1.1,.02).pop();K.ink(0xffffff,8,1.2).box(-4.2,1.72,-3.1,1.2,.06,1);this.ink=e.build(K);
    // the low table and its cloth
    const T=new Geo();T.ink(0x9a6a40,1,3).lathe(0,.9,0,[.01,0,3.7,0,3.78,.08,3.7,.16,.01,.16],30);T.ink(0xe8d8c8,3,1.9).box(0,1.09,.3,5.2,.03,6.2);T.ink(0xc89040,0,1).box(0,1.1,-2.72,5.2,.02,.08);T.ink(0x7a5030,1,2).lathe(0,0,0,[1,0,.8,.3,.8,.9],10);this.table=e.build(T);
    const C=new Geo();C.ink(0xd8a050,6,1).lathe(0,0,0,[.01,0,.44,0,.46,.05,.3,.09,.1,.13,.09,.24,.3,.28,.32,.34,.01,.34],14);this.stand=e.build(C);
    const X=new Geo();X.ink(0xf4e6c4,0,2,.28).lathe(0,0,0,[.15,0,.16,.5,.14,1,.01,1],10);X.ink(0xfff0d0,0,2,.3).lathe(.13,.55,.05,[.01,0,.04,.05,.03,.4,.01,.44],6);this.wax=e.build(X);
    const B=new Geo();B.ink(0xe8dcc0,0,2).lathe(0,0,0,[.01,0,.3,0,.32,.03,.01,.03],12);B.ink(0xb03a20,0,1,.1).lathe(0,.03,0,[.1,0,.08,.12,.13,.26,.01,.26],9);this.tea=e.build(B)}
  fit(){const e=this.e;e.size();const W=innerWidth,H=innerHeight,land=W>H;this.land=land;const v=SC.view;
    if(v==='table'){if(land){const k=W/H;this.hx=1.95*k/2.16;e.camera([0,5.7,7.2],[0,1.05,-.9],.84,0);this.cp=[this.hx+1.75,1.06,-2.3]}else{e.camera([0,7.9,7.9],[0,.76,-.2],.74*clamp(H/W/2,.86,1.2),0);this.cp=[-1.85,1.06,-3.15]}}
    else if(v==='map'){e.camera([0,8,2.4],[0,1,.2],land?.9:1.02,0);this.cp=[land?-3.3:-1.95,1.06,-2.2]}
    else{this.cp=[-1.5,1.06,-.2];this.turn()}
    this.cast=1}
  /** Looks along the room: SC.pan -1 the hearth, 1 the window and the door. */
  turn(){const p=SC.px,e=this.e;if(this.land)e.camera([p*1.5,3.6,8],[p*3.4,2.6,-3],.74,0);else e.camera([p*3.4,3.7,8.6],[p*5.3,3.05,-3],.98,0)}
  where(p){return this.e.spot(p)}
  draw(now){const e=this.e,S=SC,K=LOOK[S.mode]||LOOK.wax;if(S.view==='room'&&Math.abs(S.px-S.pan)>.002){S.px+=(S.pan-S.px)*.22;this.turn()}e.time=now/1000;e.act=S.mode==='wax'?0:S.mode==='volt'?1:2;const k=Math.max(.08,S.tall),cp=this.cp,top=cp[1]+.34+k*.95,T=e.time;
    const out=S.dark;e.flick=out?.16:(.93+Math.sin(T*9.3)*.03+Math.sin(T*23)*.02+Math.random()*.03)*(1+(1-k)*-.12);e.lit=1;e.dim=1;
    e.look=Object.assign({W:[3.6,4,-4.9],WD:[-.45,-.42,.78]},K);if(out)e.look.A=K.A.map((v,i)=>v*[.75,.9,1.25][i]);
    const L=[cp[0],top+.25,cp[2]+.1];if(this.cast||Math.abs(L[1]-this.ly)>.12){this.ly=L[1];e.L=L;e.needCast=1;this.cast=0}
    const at=(p,s=1,sy=s)=>M4.pose(p[0],p[1],p[2],0,0,0,s,sy,s);e.solid=[{g:this.still},{g:this.table},{g:this.stand,m:at(cp),nocast:1},{g:this.wax,m:at([cp[0],cp[1]+.32,cp[2]],1,k*.95),nocast:1},{g:this.tea,m:at([this.land?this.hx-1.6:1.62,1.1,this.land?-2.2:-2.4]),nocast:1}];if(S.view==='room')e.solid.push({g:this.roof});if(S.mode==='volt')e.solid.push({g:this.volt});if(S.mode==='ink')e.solid.push({g:this.ink});
    const hk=[S.mode,S.mask,S.mood,Math.round(S.look*3),S.shut].join();if(hk!==this.hk){this.hk=hk;drawHost(this.hc,{...S,look:Math.round(S.look*3)/3});this.ht=e.print(this.ht,this.hc,INKS[S.mode])}
    const sh=[],lean=Math.sin(T*.7)*.03;if(!S.leave){const v=S.view,z=v==='table'?-3.1:-3.2,h=v==='table'?(this.land?2.7:2.02):3.6,hx=v==='table'&&this.land?this.hx:0;sh.push({m:M4.pose(hx,(v==='table'?1.12:1.05)+h/2+lean,z,v==='table'?-.32:v==='map'?-.6:0,0,Math.sin(T*.4)*.012),w:h,h,t:this.ht,x:1,y:S.dark?.55:1})}
    const eye=e.e,f=[cp[0],top+.2,cp[2]],ry=Math.atan2(eye[0]-f[0],eye[2]-f[2]),rx=-Math.atan2(eye[1]-f[1],Math.hypot(eye[0]-f[0],eye[2]-f[2])),col=S.mode==='volt'?[.55,.85,1]:S.mode==='ink'?[1,.9,.7]:[1,.62,.22];
    const so=out?[]:[{m:M4.pose(f[0],f[1]+.02,f[2],rx*.4,ry,0,.52,.62,1),k:2,c:[...col,1],e:[Math.sin(T*2.1)*.3,.95+Math.random()*.08,1.1,0]},{m:M4.pose(...f,rx,ry,0,3.4),k:1,c:[...col,.3*e.flick]}];
    so.push({m:M4.pose(-5.1,.6,-2.4,rx*.3,PI/3,0,2.6),k:1,c:[1,.4,.1,.3+Math.sin(T*3)*.05]});
    if(e.needCast){e.needCast=0;e.cast()}e.frame(sh,so)}
}
// ------------------------------------------------------------------ the plain painting
class Room2{
  constructor(c){this.c=c;this.g=c.getContext('2d');this.h=cv(420);this.pics={};this.fit()}
  fit(){const d=Math.min(1.5,devicePixelRatio||1);this.c.width=innerWidth*d|0;this.c.height=innerHeight*d|0;this.g.setTransform(d,0,0,d,0,0);this.hk=''}
  pic(k){if(!this.pics[k]){const i=this.pics[k]=new Image();i.onload=()=>this.hk='';i.src='room-'+k+'.jpg'}return this.pics[k]}
  /** The print of the room with nobody in it, and the host set down in his place. */
  draw(){const g=this.g,W=innerWidth,H=innerHeight,S=SC,L=W>H,k=S.mode,table=S.view==='table',hk=[k,S.mask,S.mood,Math.round(S.look*3),S.shut,L,W,H,S.view,S.leave,S.dark,S.pan].join();if(hk===this.hk)return;this.hk=hk;
    const p=this.pic(k+(L?'-l':'-p')),C=INKS[k];g.fillStyle=C.ink;g.fillRect(0,0,W,H);if(p.complete&&p.naturalWidth){const s=Math.max(W/p.width,H/p.height),w=p.width*s,h=p.height*s;g.drawImage(p,(W-w)/2-S.pan*(w-W)/2,table||L?0:(H-h)/2,w,h)}
    if(!S.leave){const s=table?(L?H*.5:H*.21):Math.min(W*.86,H*.62),x=L?(table?W*.6:W*.5):W*.5,b=table?(L?H*.55:H*.255):H*.64;drawHost(this.h,{...S,look:Math.round(S.look*3)/3});g.drawImage(hatched(this.h,k),x-s/2,b-s,s,s)}
    if(S.dark){g.fillStyle='#000a';g.fillRect(0,0,W,H)}}
}
let ROOM=null,lastFrame=0,nextBlink=2;
/** The phone may take the graphics chip away while the game lies in a pocket. Then the room is built again on a fresh canvas and nobody loses a card. */
let lost=0;
function raise(again){let c=$('bg');const fresh=()=>{const n=document.createElement('canvas');n.id='bg';c.replaceWith(n);c=n;return n};if(again)fresh();DEN=FLAT=null;try{if(lost>3)throw 0;ROOM=FLAT=new Room3(c);c.addEventListener('webglcontextlost',e=>{e.preventDefault();if($('bg')!==e.target)return;lost++;ROOM={draw(){},fit(){}};const go=()=>{if(document.hidden)return setTimeout(go,500);const w=M.d3;raise(1);dressed='';if(G&&$('table')){G.v=viewState();render()}else if($('walk')&&veil.hidden)backToWalk();if(w!==M.d3)save()};setTimeout(go,400)})}catch(err){ROOM=new Room2(fresh())}
  if(M.d3&&!seat3(true,true)){save();setTimeout(()=>hint(t('This phone cannot draw the 3D room, so the table is in 2D.','Bu telefon 3B odayı çizemiyor, masa 2B açıldı.'),6),900)}}
function openRoom(){raise()
  const loop=now=>{requestAnimationFrame(loop);if(document.hidden||!SC.on||now-lastFrame<(d3()?26:48))return;if(lastFrame)pace(now-lastFrame);if(dressed!==SC.mode)dress(SC.mode);lastFrame=now;const T=now/1000;SC.shut=T>nextBlink&&T<nextBlink+.13?1:0;if(T>nextBlink+.13)nextBlink=T+2+Math.random()*4;ROOM.draw(now);SC.after&&SC.after()};requestAnimationFrame(loop)}
const refit=()=>{if(ROOM)ROOM.fit()};
function look(v){if(v==='room')$('ui').innerHTML='';if(v==='room'){SC.sit=null;SC.pan=0}if(SC.view!==v){SC.view=v;if(d3()){if(v==='room')DEN.lookUp=false;DEN.stir=performance.now()+1500}else refit()}}
