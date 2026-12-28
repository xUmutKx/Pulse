'use strict';
// line icons: [stroke path, fill path]
const IC={
 ulgen:['M12 2v4M12 18v4M2 12h4M18 12h4M5 5l2.6 2.6M16.4 16.4L19 19M19 5l-2.6 2.6M7.6 16.4L5 19','M13 6.5L8.5 13h3L11 17.5l4.5-6.5h-3z'],
 umay:['M12 20c-5-1-8-5-9.5-11C6 9 8 10 10 12.500M12 20c5-1 8-5 9.500-11C18 9 16 10 14 12.500M12 20v-9M9 20.500l3 1.500 3-1.500','M12 4.500a2.600 2.600 0 1 0 .01 0zM12 9.700l1.500 1.600h-3z'],
 kayra:['M12 3a9 9 0 1 0 .01 0zM12 3v5M12 16v5M3 12h5M16 12h5','M12 8.500a3.500 3.500 0 1 0 .01 0z'],
 ayzit:['M12 21C5 16 3 12.500 3 9a4.500 4.500 0 0 1 9-1.500A4.500 4.500 0 0 1 21 9c0 3.500-2 7-9 12z','M12 9l1 2.500 2.500.5-2 1.800.5 2.700-2-1.400-2 1.400.5-2.700-2-1.800 2.500-.5z'],
 od:['M12 21.500c-4.500 0-7-3-7-6.500 0-5 5-6.500 4.500-12.500 4 2 5 5 4.800 7.500 1-.5 1.700-1.500 1.700-3 2 2 3 4.500 3 7.500 0 4-2.500 7-7 7z','M12 20c-2 0-3.200-1.300-3.200-3 0-2.300 2.400-3 2.700-5.500 2.500 1.500 3.700 3.500 3.700 5.500s-1.200 3-3.200 3z'],
 yel:['M2 8.500h11.500a3 3 0 1 0-2.800-4M2 12.500h17a2.800 2.800 0 1 1-2.600 3.800M2 16.500h9a2.400 2.400 0 1 1-2.200 3.300',''],
 nail:['M5 4.500h9v5H5zM14 5.500l5-1v5l-5-1M9.500 9.500V21','M8.300 10h2.400v11.500l-1.200.8-1.200-.8z'],
 bowl:['M3 11h18c0 5-3.500 8.500-9 8.500S3 16 3 11zM8 21.500h8M9 7.500c-1-1.500 1-2 0-3.500M13 7.500c-1-1.500 1-2 0-3.500','M5 12.500h14c-.7 3-3 5-7 5s-6.300-2-7-5z'],
 coin:['M12 3a9 9 0 1 0 .01 0z','M12 7l1.500 3.500L17 12l-3.500 1.500L12 17l-1.500-3.500L7 12l3.500-1.500z'],
 night:['M12 2.500l6 6.500-6 12.500L6 9zM6 9h12M12 2.500L9.500 9l2.500 12.500L14.500 9z',''],
 key:['M8 3.500h8M12 3.500V17M9.500 6.500h5','M10.500 7h3v10L12 21.500 10.500 17z'],
 bead:['M12 3a9 9 0 1 0 .01 0z','M12 7a5 5 0 1 0 .01 0z'],
 shop:['M4 9l1.500-5h13L20 9M4 9c0 3 4 3 4 0 0 3 4 3 4 0 0 3 4 3 4 0 0 3 4 3 4 0M5.500 12v8.500h13V12','M9.500 14.500h5v6h-5z'],
 skull:['M12 2.500c-5 0-8 3.500-8 8 0 3 1.500 4.500 3 5.500V20h10v-4c1.500-1 3-2.500 3-5.500 0-4.500-3-8-8-8zM10.500 20v-2.500M13.500 20v-2.500','M8.500 9a2 2 0 1 0 .01 0zM15.500 9a2 2 0 1 0 .01 0z'],
 crown:['M3 18V7l4.500 4L12 4l4.500 7L21 7v11zM3 21h18',''],
 spring:['M12 2.500c4 5 6.500 8 6.500 11.500a6.500 6.500 0 0 1-13 0C5.500 10.500 8 7.500 12 2.500z','M12 18c-2 0-3.500-1.500-3.500-3.500h1.500c0 1.200.8 2 2 2z'],
 talk:['M3.500 4.500h17v11.500h-9L7 20.500V16H3.500zM8 9h8M8 12h5',''],
 up:['M12 20V5M5.500 11.500L12 5l6.500 6.500M5 21.500h14',''],
 sabre:['M4 20l3-3M5.500 14.500l4 4M7.500 16.500C15 13 19.500 8.500 20.500 3c1.500 7-4 13.500-11 15.500',''],
 bow:['M6 3c9 2 13 9 15 15M6 3c-1.500 1.500-1 3 .5 4L18 18.500c1 1.500 2 1 3-.5M3 21L15.500 8.500M11 8h5v5M3 21l1-4M3 21l4-1',''],
 spear:['M3 21L15 9M14 6l6.500-2.500L18 10l-3-1zM7 13c-2 0-3.500 1-4 3M10.500 17c0 2-1 3.500-3 4',''],
 drum:['M10.500 3a8 8 0 1 0 .01 0zM18 16l4 5','M10.500 6l1.200 3.800 3.800 1.200-3.800 1.200-1.200 3.800-1.200-3.800-3.800-1.200 3.800-1.200z'],
 mace:['M3 21l9.500-9.500M16 4a4.500 4.500 0 1 0 .01 0zM16 4V1.500M20.500 8.500H23M19.300 5.300L21 3.500M12.800 5.300L11 3.500M19.300 11.700L21 13.500',''],
 claws:['M5 21C4 14 5 8 8.500 3 8.500 9 8 15 5 21zM11 21C10 14 11 8 14.500 3 14.500 9 14 15 11 21zM17 21C16 14 17 8 20.500 3 20.500 9 20 15 17 21z',''],
 dash:['M12.500 5l7 7-7 7M5.500 5l7 7-7 7',''],
 cast:['M12 2.500l3 6.500 6.500 3-6.500 3-3 6.500-3-6.500L2.500 12 9 9z',''],
 special:['M4 12a8 8 0 0 1 14-5M20 12a8 8 0 0 1-14 5M18 3v4h-4M6 21v-4h4',''],
 nara:['M3 10v4l3.500.5L16 20V4L6.500 9.500zM19 8.500c1.500 2 1.500 5 0 7',''],
 pause:['M8 5v14M16 5v14',''],play:['M7 4l13 8-13 8z',''],close:['M5 5l14 14M19 5L5 19',''],back:['M15 4l-8 8 8 8',''],
 sound:['M3 9.500v5h4l5 4.500V5L7 9.500zM15.500 9c1.500 1.800 1.500 4.200 0 6M18.500 6.500c3 3.500 3 7.500 0 11',''],mute:['M3 9.500v5h4l5 4.500V5L7 9.500zM16 9.500l5 5M21 9.500l-5 5',''],
 home:['M3 11.500L12 4l9 7.500M5.500 10v10h13V10M10 20v-6h4v6',''],mirror:['M12 2.500c4 0 6 3 6 7s-2 7-6 7-6-3-6-7 2-7 6-7zM12 16.500V21M8 21.500h8M9 7l3-1.500',''],
 room:['M3 20v-8h18v8M3 16h18M5 12V7.500h14V12M3 20v1.500M21 20v1.500M12 7.500V12',''],book:['M12 5.500C9.500 4 6 4 3 4.500v14c3-.5 6.500-.5 9 1.500 2.500-2 6-2 9-1.500v-14c-3-.5-6.500-.5-9 1zM12 5.500V20',''],
 heart:['M12 21C5 16 3 12.500 3 9a4.500 4.500 0 0 1 9-1.500A4.500 4.500 0 0 1 21 9c0 3.500-2 7-9 12z',''],trash:['M4 6.500h16M9 6V3.500h6V6M6 6.500l1 14h10l1-14',''],lock:['M6 11h12v9.500H6zM8.500 11V7.500a3.500 3.500 0 0 1 7 0V11',''],check:['M4 12.500l5.500 5.500L20 6.500',''],
 door:['M5 21.500V9c0-4 3-6.500 7-6.500s7 2.500 7 6.500v12.500zM12 2.500v19M9 12.500v2M15 12.500v2',''],star:['M12 2l2.300 7.700L22 12l-7.700 2.300L12 22l-2.300-7.700L2 12l7.700-2.300z',''],dice:['M4 4h16v16H4z','M8 6.800a1.300 1.300 0 1 0 .01 0zM16 6.800a1.300 1.300 0 1 0 .01 0zM12 10.800a1.300 1.300 0 1 0 .01 0zM8 14.800a1.300 1.300 0 1 0 .01 0zM16 14.800a1.300 1.300 0 1 0 .01 0z'],
 duo:['M9 5.500a6.500 6.500 0 1 0 .01 0zM15 5.500a6.500 6.500 0 1 0 .01 0z','']
};
const svg=(n,c='')=>typeof PAINT!=='undefined'&&PAINT[n]?`<img class="ic ${c}" src="${paintIcon(n)}" alt="">`:`<svg class="ic ${c}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.700" stroke-linecap="round" stroke-linejoin="round"><path d="${IC[n][0]}"/>${IC[n][1]?`<path d="${IC[n][1]}" fill="currentColor" stroke="none"/>`:''}</svg>`;
// sprite atlas 16x8 cells of 128
const S={glow:0,blot:1,streak:2,feather:3,smoke:4,ring:5,star:6,shard:7,arrow:8,rune:9,bolt:10,splat:11,leaf:12,drop:13,flame:14,moon:15,disc:16,coin:17,lane:18,plus:19,note:20,bang:21,ember:22,crack:23,cone:24,wave:25,nail:26,web:27,num:32,minus:42};
const ICELL={};['ulgen','umay','kayra','ayzit','od','yel','nail','bowl','coin','night','key','bead','shop','skull','crown','spring','talk','up','door','star','mirror','room','book','home'].forEach((n,i)=>ICELL[n]=48+i);
function makeAtlas(){const c=mkc(2048,1024),g=c.getContext('2d'),C=128,R=rng(11);
 const at=(i,f)=>{g.save();g.translate((i&15)*C+C/2,(i>>4)*C+C/2);g.beginPath();g.rect(-C/2+1,-C/2+1,C-2,C-2);g.clip();g.fillStyle='#fff';g.strokeStyle='#fff';g.lineCap=g.lineJoin='round';f();g.restore()};
 const blob=(r,j,n,seed)=>{const q=rng(seed);g.beginPath();for(let i=0;i<=n;i++){const a=i/n*TAU,k=r*(1-j*q()*((i&1)?1:.3));i?g.lineTo(cos(a)*k,sin(a)*k):g.moveTo(cos(a)*k,sin(a)*k)}g.closePath()};
 const star=(R1,r,n)=>{g.beginPath();for(let i=0;i<n*2;i++){const a=i/n*PI-PI/2,k=i&1?r:R1;g.lineTo(cos(a)*k,sin(a)*k)}g.closePath()};
 at(S.glow,()=>{const h=g.createRadialGradient(0,0,0,0,0,62);h.addColorStop(0,'rgba(255,255,255,1)');h.addColorStop(.35,'rgba(255,255,255,.45)');h.addColorStop(1,'rgba(255,255,255,0)');g.fillStyle=h;g.fillRect(-64,-64,128,128)});
 at(S.blot,()=>{blob(44,.35,22,3);g.fill();for(let i=0;i<7;i++){const a=R()*TAU,d=44+R()*14;g.beginPath();g.arc(cos(a)*d,sin(a)*d,2+R()*4,0,TAU);g.fill()}});
 at(S.streak,()=>{g.beginPath();g.moveTo(-60,0);g.quadraticCurveTo(10,-13,58,0);g.quadraticCurveTo(10,13,-60,0);g.fill()});
 at(S.feather,()=>{g.rotate(.5);g.fillStyle='#000';g.beginPath();g.ellipse(0,0,20,56,0,0,TAU);g.fill();g.fillStyle='#fff';g.beginPath();g.moveTo(0,-52);g.bezierCurveTo(22,-26,18,22,0,40);g.bezierCurveTo(-18,22,-20,-24,0,-52);g.fill();g.strokeStyle='#000';g.lineWidth=3;g.beginPath();g.moveTo(0,-44);g.lineTo(0,56);for(let i=0;i<4;i++){g.moveTo(0,-14+i*13);g.lineTo(15,-24+i*13)}g.stroke()});
 at(S.smoke,()=>{const p=[[0,6,34],[-24,-4,22],[22,-8,24],[2,-24,24],[-14,20,20],[18,20,20]];g.fillStyle='#000';for(const q of p){g.beginPath();g.arc(q[0],q[1],q[2]+4,0,TAU);g.fill()}g.fillStyle='#777';for(const q of p){g.beginPath();g.arc(q[0],q[1],q[2],0,TAU);g.fill()}g.fillStyle='#fff';for(const q of p){g.beginPath();g.arc(q[0]-5,q[1]-6,q[2]*.72,0,TAU);g.fill()}});
 at(S.ring,()=>{g.lineWidth=7;g.beginPath();g.arc(0,0,54,0,TAU);g.stroke();g.lineWidth=2;g.beginPath();g.arc(0,0,45,0,TAU);g.stroke()});
 at(S.star,()=>{star(60,9,4);g.fill()});
 at(S.shard,()=>{g.fillStyle='#000';g.beginPath();g.moveTo(0,-58);g.lineTo(26,6);g.lineTo(4,56);g.lineTo(-24,12);g.closePath();g.fill();g.fillStyle='#fff';g.beginPath();g.moveTo(0,-46);g.lineTo(18,4);g.lineTo(3,44);g.lineTo(-16,10);g.closePath();g.fill();g.fillStyle='#888';g.beginPath();g.moveTo(0,-46);g.lineTo(2,4);g.lineTo(3,44);g.lineTo(-16,10);g.closePath();g.fill()});
 at(S.arrow,()=>{g.fillStyle='#000';g.fillRect(-60,-6,100,12);g.beginPath();g.moveTo(62,0);g.lineTo(28,-19);g.lineTo(28,19);g.fill();g.fillStyle='#fff';g.fillRect(-56,-2.500,96,5);g.beginPath();g.moveTo(56,0);g.lineTo(32,-11);g.lineTo(32,11);g.fill();for(const s of[-1,1]){g.beginPath();g.moveTo(-58,s*3);g.lineTo(-48,s*14);g.lineTo(-30,s*14);g.lineTo(-38,s*3);g.fill()}});
 at(S.rune,()=>{g.lineWidth=4;g.beginPath();g.arc(0,0,56,0,TAU);g.stroke();g.lineWidth=2.500;g.beginPath();g.arc(0,0,40,0,TAU);g.stroke();for(let i=0;i<12;i++){g.save();g.rotate(i/12*TAU);g.beginPath();g.moveTo(0,-42);g.lineTo(i&1?5:0,-54);g.moveTo(-4,-48);g.lineTo(4,-48);g.stroke();g.restore()}star(34,14,4);g.stroke()});
 at(S.bolt,()=>{g.lineWidth=16;g.strokeStyle='rgba(255,255,255,.35)';const p=()=>{g.beginPath();g.moveTo(-64,0);[[-44,-14],[-26,10],[-8,-12],[12,12],[30,-10],[46,8],[64,0]].forEach(q=>g.lineTo(q[0],q[1]));g.stroke()};p();g.strokeStyle='#fff';g.lineWidth=7;p()});
 at(S.splat,()=>{star(58,22,9);g.fill()});
 at(S.leaf,()=>{g.fillStyle='#000';g.beginPath();g.moveTo(-54,30);g.quadraticCurveTo(-30,-50,56,-34);g.quadraticCurveTo(30,44,-54,30);g.fill();g.fillStyle='#fff';g.beginPath();g.moveTo(-44,24);g.quadraticCurveTo(-24,-38,46,-28);g.quadraticCurveTo(24,34,-44,24);g.fill();g.strokeStyle='#000';g.lineWidth=3;g.beginPath();g.moveTo(-54,30);g.lineTo(30,-18);g.stroke()});
 at(S.drop,()=>{g.beginPath();g.moveTo(0,-50);g.quadraticCurveTo(40,6,0,44);g.quadraticCurveTo(-40,6,0,-50);g.fill()});
 at(S.flame,()=>{g.fillStyle='#000';g.beginPath();g.moveTo(-4,-60);g.bezierCurveTo(4,-26,44,-14,38,24);g.bezierCurveTo(34,60,-34,60,-38,24);g.bezierCurveTo(-42,-4,-10,-22,-4,-60);g.fill();g.fillStyle='#fff';g.beginPath();g.moveTo(-1,-40);g.bezierCurveTo(4,-14,34,-6,29,24);g.bezierCurveTo(26,48,-26,48,-29,24);g.bezierCurveTo(-32,2,-6,-14,-1,-40);g.fill();g.fillStyle='#999';g.beginPath();g.moveTo(2,-4);g.bezierCurveTo(6,8,16,14,13,28);g.bezierCurveTo(10,42,-12,42,-14,28);g.bezierCurveTo(-14,14,0,10,2,-4);g.fill()});
 at(S.moon,()=>{g.fillStyle='#000';g.beginPath();g.arc(0,0,54,0,TAU);g.fill();g.fillStyle='#fff';g.beginPath();g.arc(0,0,46,0,TAU);g.fill();g.globalCompositeOperation='destination-out';g.beginPath();g.arc(24,-10,40,0,TAU);g.fill();g.globalCompositeOperation='source-over'});
 at(S.disc,()=>{g.fillStyle='rgba(255,255,255,.34)';g.beginPath();g.arc(0,0,58,0,TAU);g.fill();g.save();g.clip();g.strokeStyle='rgba(255,255,255,.4)';g.lineWidth=5;for(let i=-8;i<9;i++){g.beginPath();g.moveTo(i*16-64,64);g.lineTo(i*16+64,-64);g.stroke()}g.restore();g.lineWidth=5;g.strokeStyle='#fff';g.beginPath();g.arc(0,0,58,0,TAU);g.stroke()});
 at(S.coin,()=>{g.fillStyle='#000';g.beginPath();g.arc(0,0,50,0,TAU);g.fill();g.fillStyle='#fff';g.beginPath();g.arc(0,0,42,0,TAU);g.fill();g.fillStyle='#555';star(28,9,4);g.fill()});
 at(S.lane,()=>{g.fillStyle='rgba(255,255,255,.34)';g.fillRect(-63,-52,126,104);g.fillStyle='#fff';g.fillRect(-63,-56,126,5);g.fillRect(-63,51,126,5);g.globalAlpha=.6;for(let i=-3;i<4;i++){g.beginPath();g.moveTo(i*40-10,-30);g.lineTo(i*40+12,0);g.lineTo(i*40-10,30);g.lineTo(i*40-1,30);g.lineTo(i*40+21,0);g.lineTo(i*40-1,-30);g.fill()}});
 at(S.plus,()=>{g.fillRect(-9,-34,18,68);g.fillRect(-34,-9,68,18)});
 at(S.note,()=>{g.beginPath();g.ellipse(-12,28,16,12,-.3,0,TAU);g.fill();g.fillRect(-1,-40,6,68);g.beginPath();g.moveTo(5,-40);g.quadraticCurveTo(34,-26,24,2);g.quadraticCurveTo(22,-16,5,-20);g.fill()});
 at(S.bang,()=>{g.strokeStyle='#000';g.lineWidth=14;g.beginPath();g.moveTo(-10,-50);g.lineTo(10,-50);g.lineTo(5,14);g.lineTo(-5,14);g.closePath();g.stroke();g.fill();g.beginPath();g.arc(0,38,9,0,TAU);g.stroke();g.fill()});
 at(S.ember,()=>{g.rotate(.7);g.fillRect(-16,-16,32,32)});
 at(S.crack,()=>{g.lineWidth=6;for(let i=0;i<7;i++){let a=i/7*TAU+R()*.4,x=0,y=0;g.lineWidth=9;for(let k=0;k<4;k++){const nx=x+cos(a)*15,ny=y+sin(a)*15;g.beginPath();g.moveTo(x,y);g.lineTo(nx,ny);g.stroke();x=nx;y=ny;a+=(R()-.5)*1.300;g.lineWidth*=.62}}});
 at(S.cone,()=>{g.fillStyle='rgba(255,255,255,.36)';g.beginPath();g.moveTo(0,-62);g.arc(0,-62,122,PI/2-.52,PI/2+.52);g.closePath();g.fill();g.strokeStyle='#fff';g.lineWidth=5;g.beginPath();g.arc(0,-62,119,PI/2-.52,PI/2+.52);g.stroke()});
 at(S.wave,()=>{g.lineWidth=9;for(let i=0;i<3;i++){g.globalAlpha=1-i*.3;g.beginPath();g.arc(-40,0,40+i*20,-.8,.8);g.stroke()}});
 at(S.nail,()=>{g.fillStyle='#000';g.fillRect(-60,-18,16,36);g.beginPath();g.moveTo(-50,-12);g.lineTo(62,0);g.lineTo(-50,12);g.fill();g.fillStyle='#fff';g.fillRect(-57,-14,9,28);g.beginPath();g.moveTo(-46,-7);g.lineTo(50,0);g.lineTo(-46,7);g.fill()});
 for(let i=0;i<11;i++)at(S.num+i,()=>{g.font='italic 900 104px "Noto Serif",Georgia,serif';g.textAlign='center';g.textBaseline='middle';g.lineWidth=20;g.strokeStyle='#000';g.lineJoin='miter';g.miterLimit=2;const s=i===10?'-':''+i;g.strokeText(s,0,6);g.fillText(s,0,6)});
 for(const k in ICELL)at(ICELL[k],()=>{if(typeof PAINT!=='undefined'&&PAINT[k]){g.translate(-62,-62);paintInto(g,k,124);return}g.scale(4.100,4.100);g.translate(-12,-12);const a=new Path2D(IC[k][0]),b=IC[k][1]&&new Path2D(IC[k][1]);g.strokeStyle='#000';g.lineWidth=4.600;g.stroke(a);if(b){g.stroke(b)}g.strokeStyle='#fff';g.lineWidth=2.200;g.stroke(a);if(b)g.fill(b)});
 // two brush strips: inner edge on top
 for(let r=0;r<2;r++){const y0=(6+r)*C,im=g.createImageData(2048,C),q=rng(5+r),br=[];for(let i=0;i<C;i++)br.push([q(),q(),q()*TAU]);for(let x=0;x<2048;x++){const u=x/2048;for(let y=0;y<C;y++){const v=y/C,b=br[y],o=(y*2048+x)*4;const wid=Math.pow(sin(clamp(u*.96+.02)*PI*.5),.8),w0=.5-.46*wid,w1=.94;let a=v>w0&&v<w1?1:0;const dry=(1-u)*(r?1.300:.9);if(b[0]<dry*.8-.05&&sin(u*30*(1+b[1])+b[2])>-.2)a=0;if(u>.985)a=0;const edge=v>w1-.1||v<w0+.05;const core=v>.62?1:0;const L=edge?0:core?255:200;im.data[o]=im.data[o+1]=im.data[o+2]=L;im.data[o+3]=a*255}}g.putImageData(im,0,y0)}
 return texFrom(c,{pre:true,clamp:true})}
