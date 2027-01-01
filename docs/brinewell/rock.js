/* The ground under Brinewell: folded layers, what is caught in them, and the printed picture of it.
   World units: x 0..1600 from the hills to the deep sea, y 0 is the sea, down is plus. */
const t=(e,r)=>(navigator.language||'').startsWith('tr')?r:e;
const W=1600,TOP=-210,BOT=760,COAST=600;
const rnd=s=>{s=s>>>0||1;return()=>{s=s+0x6D2B79F5|0;let q=Math.imul(s^s>>>15,1|s);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296}};
const clamp=(v,a,b)=>v<a?a:v>b?b:v,mix=(a,b,k)=>a+(b-a)*k,ease=k=>{k=clamp(k,0,1);return k*k*(3-2*k)};
/* d where the layer starts, v how fast the bit goes, w how it wears, mk what the printer stamps on it */
const LAYERS=[
 {n:['Gravel','Çakıl'],d:-999,v:64,w:.2,c:'#c58a3f',i:'#6b4216',mk:'peb'},
 {n:['Clay','Kil'],d:50,v:58,w:.3,c:'#7d9070',i:'#33452f',mk:'dash'},
 {n:['Limestone','Kireç taşı'],d:118,v:34,w:1.1,c:'#ddd0a8',i:'#8d7c4c',mk:'brick'},
 {n:['Shale','Şeyl'],d:200,v:50,w:.5,c:'#566d78',i:'#1f313a',mk:'dash'},
 {n:['Sandstone','Kum taşı'],d:250,v:46,w:.6,c:'#e6b25a',i:'#96601b',mk:'dot',res:1},
 {n:['Red shale','Kızıl şeyl'],d:326,v:46,w:.6,c:'#8e4f45',i:'#451d18',mk:'dash'},
 {n:['Old limestone','Eski kireç taşı'],d:376,v:28,w:1.4,c:'#b9b795',i:'#68664a',mk:'brick'},
 {n:['Salt','Tuz'],d:452,v:40,w:.4,c:'#ecd0c8',i:'#b0766a',mk:'salt'},
 {n:['Deep sandstone','Derin kum taşı'],d:482,v:36,w:.9,c:'#cf7c3c',i:'#7a3a12',mk:'dot',res:1},
 {n:['Black shale','Kara şeyl'],d:566,v:36,w:.9,c:'#3f4d5c',i:'#18222c',mk:'dash'},
 {n:['Basalt','Bazalt'],d:624,v:9,w:5,c:'#37303c',i:'#151119',mk:'crack'}];
function makeRock(seed){
  const r=rnd(seed*7919+13),folds=[170,430,800,1060,1440].map((x,i)=>({x:x+(r()-.5)*(i?60:24),a:58+r()*40,s:74+r()*30})),p1=r()*6,p2=r()*6,fx=620+r()*60,thr=14+r()*14;
  const ter=x=>{if(x<COAST){const k=ease((COAST-x)/190);return-k*(40+16*Math.sin(x/88+p1)+7*Math.sin(x/31+p2))-2}const k=x-COAST;return 2+74*ease(k/240)+26*ease((k-200)/380)+152*ease((k-590)/330)+3*Math.sin(x/37+p2)};
  const fold=x=>{let s=9*Math.sin(x/140+p1)+5*Math.sin(x/53+p2);for(const f of folds)s-=f.a*Math.exp(-(((x-f.x)/f.s)**2));return s+175*ease((x-1160)/330)};
  const at=(i,x)=>{const d=LAYERS[i].d;if(d<-900)return-999;return d+fold(x)*(.62+.5*d/760)+(x>fx?thr:0)};
  const layer=(x,y)=>{let i=0;while(i<LAYERS.length-1&&at(i+1,x)<y)i++;return i};
  const traps=[];
  for(const L of[4,8])folds.forEach((f,fi)=>{let cx=f.x,cy=1e9;const a=f.x-f.s*1.9,b=f.x+f.s*1.9;for(let x=Math.max(4,a);x<Math.min(W-4,b);x+=3){const y=at(L,x);if(y<cy){cy=y;cx=x}}
    let l=-1e9,q=-1e9;for(let x=Math.max(2,a);x<cx;x+=3)l=Math.max(l,at(L,x));for(let x=cx;x<Math.min(W-2,b);x+=3)q=Math.max(q,at(L,x));
    const room=Math.min(l,q)-cy,roll=r(),gas=r(),size=r(),sure=L===4&&(fi===0||fi===2);if(!sure&&roll>.62)return;const h=Math.min(room*.86,(sure?44:30)+size*(L===8?52:36));if(h<16)return;
    const wc=cy+h,gc=sure&&fi===0||gas<.35?cy:cy+h*(.22+gas*.28);let xl=cx,xr=cx;while(xl>2&&at(L,xl-2)<wc)xl-=2;while(xr<W-2&&at(L,xr+2)<wc)xr+=2;
    let area=0;for(let x=xl;x<=xr;x+=2)area+=2*Math.max(0,Math.min(at(L+1,x),wc)-Math.max(at(L,x),gc));
    traps.push({L,cx,cy,wc,gc,xl,xr,vol:area*(L===8?.15:.11),bone:fi===4})});
  const R={seed,folds,ter,at,layer,traps,fx};
  R.trap=(x,y)=>traps.findIndex(q=>x>=q.xl&&x<=q.xr&&y<=q.wc&&y>=at(q.L,x)&&y<=at(q.L+1,x));
  return R}
/* ---- the print ---- */
function printRock(R,s){
  const cv=document.createElement('canvas');cv.width=W*s;cv.height=(BOT-TOP)*s;/* thousands of tiny marks: quicker without the graphics chip; nothing is read back */const g=cv.getContext('2d',{willReadFrequently:true}),r=rnd(R.seed+5);g.scale(s,s);g.translate(0,-TOP);
  const X=[];for(let x=-6;x<=W+6;x+=4)X.push(x);const line=(f,n)=>{g.beginPath();X.forEach((x,i)=>i?g.lineTo(x,f(x)):g.moveTo(x,f(x)));if(!n)g.stroke()};
  g.save();g.lineCap='round';g.lineJoin='round';
  LAYERS.forEach((L,i)=>{const a=x=>Math.max(R.at(i,x),i?-999:R.ter(x)-4),b=x=>i<LAYERS.length-1?R.at(i+1,x):BOT+20;
    g.save();g.beginPath();X.forEach((x,k)=>k?g.lineTo(x,a(x)):g.moveTo(x,a(x)));for(let k=X.length;k--;)g.lineTo(X[k],b(X[k]));g.closePath();g.fillStyle=L.c;g.fill();
    // soft bands of a second ink, like a worn stone plate
    for(let n=0;n<9;n++){const q=.12+r()*.76,h=2+r()*6;g.globalAlpha=.07+r()*.08;g.strokeStyle=n%2?L.i:'#fff4d8';g.lineWidth=h;line(x=>mix(a(x),b(x),q)+Math.sin(x/60+n*2)*3)}
    g.globalAlpha=1;g.strokeStyle=L.i;g.fillStyle=L.i;
    if(L.mk==='dash'){for(let y=7;y<150;y+=8)for(let x=-r()*30;x<W;){const l=8+r()*24;if(a(x)+y<b(x)){g.globalAlpha=.35+r()*.4;g.lineWidth=.8+r()*.7;g.beginPath();g.moveTo(x,a(x)+y);g.lineTo(x+l/2,a(x+l/2)+y+(r()-.5));g.lineTo(x+l,a(x+l)+y);g.stroke()}x+=l+5+r()*18}}
    else if(L.mk==='brick'){g.lineWidth=1.1;g.globalAlpha=.62;for(let y=14,n=0;y<130;y+=14,n++){g.beginPath();let on=0;for(const x of X){const q=a(x)+y;if(q<b(x)){on?g.lineTo(x,q):g.moveTo(x,q);on=1}else on=0}g.stroke();for(let x=(n%2)*17+r()*5;x<W;x+=32+r()*5){if(a(x)+y-14>b(x))continue;g.beginPath();g.moveTo(x,a(x)+y-14);g.lineTo(x+(r()-.5)*2,Math.min(b(x),a(x)+y));g.stroke()}}
      g.fillStyle=L.i;for(let n=0;n<500;n++){const x=r()*W,y=mix(a(x),b(x),r());g.globalAlpha=.12;g.fillRect(x,y,3+r()*9,1)}}
    else if(L.mk==='dot'){for(let n=0;n<6800;n++){const x=r()*W,y=mix(a(x),b(x),r());g.globalAlpha=.3+r()*.5;g.beginPath();g.arc(x,y,.5+r()*.95,0,7);g.fill()}}
    else if(L.mk==='peb'){for(let n=0;n<1500;n++){const x=r()*W,y=mix(Math.max(a(x),R.ter(x)),b(x),r()),q=1.2+r()*3.4;if(b(x)<R.ter(x))continue;g.globalAlpha=.5;g.fillStyle=r()<.5?'#e2b36a':'#8f5c25';g.beginPath();g.ellipse(x,y,q*1.4,q,r()*3,0,7);g.fill();g.globalAlpha=.6;g.lineWidth=.6;g.stroke()}}
    else if(L.mk==='salt'){g.lineWidth=1;for(let n=0;n<900;n++){const x=r()*W,y=mix(a(x),b(x),r()),q=2+r()*3;g.globalAlpha=.5;g.beginPath();g.moveTo(x-q,y-q);g.lineTo(x+q,y+q);g.moveTo(x+q,y-q);g.lineTo(x-q,y+q);g.stroke()}}
    else if(L.mk==='crack'){for(let n=0;n<700;n++){const x=r()*W,y=mix(a(x),b(x),r()),q=6+r()*12,an=r()*6;g.globalAlpha=.55;g.strokeStyle=r()<.5?'#15111a':'#5b5065';g.lineWidth=1;g.beginPath();g.moveTo(x,y);g.lineTo(x+Math.cos(an)*q,y+Math.sin(an)*q);g.lineTo(x+Math.cos(an+.9)*q*1.5,y+Math.sin(an+.9)*q*1.5);g.stroke()}}
    g.restore()});
  LAYERS.forEach((L,i)=>{if(!i)return;g.strokeStyle='#fff1cf';g.globalAlpha=.4;g.lineWidth=1.4;line(x=>R.at(i,x)+2.4);g.globalAlpha=1;g.strokeStyle='#1a1715';g.lineWidth=i===10?3:1.7;line(x=>R.at(i,x))});
  // where the ground broke once
  g.strokeStyle='#1a1715';g.lineWidth=2.4;g.beginPath();g.moveTo(R.fx,-50);g.lineTo(R.fx+2,BOT);g.stroke();
  // old life pressed into the limestone
  const shell=(x,y,q)=>{g.strokeStyle='#5d4b26';g.fillStyle='#f0e4bd';g.lineWidth=1.3;g.beginPath();g.arc(x,y,q,0,7);g.fill();g.stroke();g.beginPath();for(let a=0;a<15;a+=.25){const d=q*(1-a/16);g.lineTo(x+Math.cos(a)*d,y+Math.sin(a)*d)}g.stroke();for(let a=0;a<6.3;a+=.42){g.beginPath();g.moveTo(x+Math.cos(a)*q,y+Math.sin(a)*q);g.lineTo(x+Math.cos(a+.25)*q*.64,y+Math.sin(a+.25)*q*.64);g.stroke()}};
  for(let n=0;n<11;n++){const x=40+r()*1500,i=r()<.5?2:6,y=mix(R.at(i,x),R.at(i+1,x),.35+r()*.35);if(y>R.ter(x)+14)shell(x,y,7+r()*9)}
  {const bx=905+r()*60,i=6,y=x=>mix(R.at(i,x),R.at(i+1,x),.5);g.strokeStyle='#4e4630';g.fillStyle='#f2ead0';for(let k=0;k<25;k++){const x=bx+k*8,h=k<5?9-k*.6:3+15*Math.sin(Math.min(1,(k-4)/17)*3.1);g.lineWidth=1.1;g.beginPath();g.ellipse(x,y(x),3.4,2.6,0,0,7);g.fill();g.stroke();if(k>5&&k<19){g.beginPath();g.moveTo(x,y(x)+2);g.quadraticCurveTo(x+7,y(x)+h*.7,x+2,y(x)+h);g.lineWidth=1.7;g.stroke()}}
    const hx=bx-16;g.lineWidth=1.3;g.beginPath();g.moveTo(hx+14,y(hx)-7);g.quadraticCurveTo(hx-4,y(hx)-9,hx-34,y(hx)+1);g.lineTo(hx-32,y(hx)+5);g.quadraticCurveTo(hx,y(hx)+10,hx+14,y(hx)+5);g.closePath();g.fill();g.stroke();g.beginPath();g.arc(hx+2,y(hx)-2,2.6,0,7);g.stroke()}
  // darker with depth, light where the sky or the sea lies on it
  const d=g.createLinearGradient(0,0,0,BOT);d.addColorStop(0,'#0000');d.addColorStop(1,'#120c1899');g.fillStyle=d;g.fillRect(-6,-80,W+12,BOT+90);
  for(let n=0;n<9000;n++){g.globalAlpha=.05+r()*.1;g.fillStyle=r()<.5?'#000':'#fff3d6';g.fillRect(r()*W,-50+r()*(BOT+50),1+r()*1.5,1+r()*1.5)}
  g.globalAlpha=1;g.globalCompositeOperation='destination-in';g.fillStyle='#000';line(R.ter,1);g.lineTo(W+6,BOT);g.lineTo(-6,BOT);g.closePath();g.fill();g.restore();
  const o=document.createElement('canvas');o.width=cv.width;o.height=cv.height;o.getContext('2d').drawImage(cv,0,0);return o}
