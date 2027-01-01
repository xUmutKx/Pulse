/* Misprint: everything that is seen, cut and inked by code. Things are lino cuts in one or two inks, words are wooden type, lead slugs and furniture.
   Units: a cell is 100 by 100. Nothing is read back from a canvas. */
(function(G){
const INK={black:'#241d1a',red:'#c8371f',blue:'#1d5378',ochre:'#d6952a',green:'#47683a',rust:'#a8481c',paper:'#efe3cb',wood:'#c9975a',grey:'#6f6a66'};
const mk=G.mkCanvas||((w,h)=>{const c=document.createElement('canvas');c.width=w;c.height=h;return c}),P2=G.Path2D;
const rnd=s=>{let a=s*7919+13|0;return()=>{a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};

/* ---- the type: strokes on a box 4 wide, 7 high; [width, strokes, feet x,y ...] ---- */
const O_='M2 .5C.5 .5 .55 2 .55 3.5S.5 6.5 2 6.5S3.45 5 3.45 3.5S3.5 .5 2 .5Z',C_='M3.45 2.1V1.5C3.2 .6 2.6 .5 2.1 .5C.5 .5 .55 2.2 .55 3.5S.5 6.5 2.1 6.5C2.8 6.5 3.4 6.2 3.5 4.9',U_='M.75 .3V4.6C.75 6.2 1.3 6.5 2 6.5S3.25 6.2 3.25 4.6V.3',S_='M3.3 2.2V1.4C2.9 .6 2.4 .5 1.9 .5C.9 .5 .65 1.1 .65 1.8C.65 3.7 3.4 3.1 3.4 5.1C3.4 6 2.8 6.5 2 6.5C1.4 6.5 .9 6.3 .6 5.6V4.7',G_='M3.45 2V1.5C3.2 .6 2.6 .5 2.1 .5C.5 .5 .55 2.2 .55 3.5S.5 6.5 2.1 6.5C2.7 6.5 3.1 6.4 3.3 6V4.1M2.2 4.1H3.9';
const GL={A:[4,'M.55 6.7L1.9 .5H2.1L3.45 6.7M1 4.6H3',.5,6.7,3.5,6.7],B:[4,'M.9 .5V6.5M.3 .5H2.1C3.5 .5 3.5 3.35 2.1 3.35H.9M2.1 3.35C3.8 3.35 3.8 6.5 2.1 6.5H.3'],C:[4,C_],'Ç':[4,C_+'M2.1 6.5V7.4H1.3'],D:[4,'M.9 .5V6.5M.3 .5H1.9C3.5 .5 3.45 2 3.45 3.5S3.5 6.5 1.9 6.5H.3'],
E:[3.8,'M.9 .5V6.5M.3 .5H3.2V1.9M.9 3.4H2.5M2.5 2.7V4.1M.3 6.5H3.3V5.1'],F:[3.7,'M.9 .5V6.5M.3 .5H3.2V1.9M.9 3.4H2.5M2.5 2.7V4.1',.9,6.7],G:[4.1,G_],'Ğ':[4.1,G_+'M1.2 -1.3C1.5 -.5 2.5 -.5 2.8 -1.3'],H:[4.2,'M.8 .4V6.6M3.4 .4V6.6M.8 3.5H3.4',.8,.3,.8,6.7,3.4,.3,3.4,6.7],I:[2.2,'M1.1 .4V6.6',1.1,.3,1.1,6.7],'İ':[2.2,'M1.1 .4V6.6M1.1 -1.5V-.6',1.1,.3,1.1,6.7],
J:[3.3,'M2.4 .4V5C2.4 6.2 1.9 6.5 1.4 6.5S.5 6.2 .5 5.2',2.4,.3],K:[4.1,'M.8 .4V6.6M3.3 .5L.9 4M1.7 3L3.3 6.5',.8,.3,.8,6.7,3.3,.3,3.4,6.7],L:[3.7,'M.9 .4V6.5M.3 6.5H3.3V4.8',.9,.3],M:[5,'M.8 6.6V.5H1L2.5 5.2L4 .5H4.2V6.6',.8,6.7,4.2,6.7,.6,.3,4.4,.3],N:[4.2,'M.8 6.6V.5H1L3.3 6.4H3.4V.4',.8,6.7,3.4,.3],
O:[4,O_],'Ö':[4,O_+'M1.2 -1.3V-.5M2.8 -1.3V-.5'],P:[3.9,'M.9 .5V6.5M.3 .5H2.1C3.7 .5 3.7 3.8 2.1 3.8H.9',.9,6.7],Q:[4,O_+'M2 4.9L3.5 7.2'],R:[4.1,'M.9 .5V6.5M.3 .5H2.1C3.6 .5 3.6 3.6 2.1 3.6H.9M2.1 3.6L3.3 6.5',.9,6.7,3.5,6.7],S:[4,S_],'Ş':[4,S_+'M2 6.5V7.5H1.3'],T:[3.9,'M1.95 .5V6.5M.45 2V.5H3.45V2',1.95,6.7],U:[4,U_,.75,.3,3.25,.3],'Ü':[4,U_+'M1.3 -1.3V-.5M2.7 -1.3V-.5',.75,.3,3.25,.3],
V:[4,'M.6 .4L1.9 6.5H2.1L3.4 .4',.6,.3,3.4,.3],W:[5.2,'M.7 .4L1.5 6.4H1.7L2.6 1.8L3.5 6.4H3.7L4.5 .4',.7,.3,4.5,.3],X:[4,'M.6 .4L3.4 6.6M3.4 .4L.6 6.6',.6,.3,.6,6.7,3.4,.3,3.4,6.7],Y:[4,'M.6 .4L2 3.7L3.4 .4M2 3.7V6.6',.6,.3,3.4,.3,2,6.7],Z:[3.8,'M.5 1.9V.5H3.2L.5 6.5H3.3V5'],
0:[4,O_],1:[3,'M.5 1.6L1.6 .5V6.5',1.6,6.7],2:[3.9,'M.6 2.1C.6 .2 3.3 0 3.3 2C3.3 3.6 .9 4.8 .6 6.5H3.3V5.3'],3:[3.9,'M.7 1.6C.8 .2 3.2 .1 3.2 1.9C3.2 3.2 2.2 3.3 1.6 3.3C2.3 3.3 3.4 3.5 3.4 4.9C3.4 7 .7 7 .6 5.2'],4:[4,'M2.7 6.6V.5L.5 4.7H3.7',2.7,6.7],5:[3.9,'M3.2 .5H.9L.8 3.2C1.5 2.6 3.4 2.6 3.4 4.6C3.4 7 .8 6.9 .6 5.4'],6:[3.9,'M3.1 1.4C2.6 .1 .6 .2 .6 3.8C.6 7.3 3.4 7.2 3.4 4.8C3.4 2.7 1 2.7 .6 4.4'],7:[3.7,'M.5 1.9V.5H3.2C2.4 2.4 1.7 4.2 1.7 6.6'],8:[3.9,'M2 3.3C.5 3.1 .5 .5 2 .5S3.5 3.1 2 3.3C.2 3.5 .2 6.5 2 6.5S3.8 3.5 2 3.3Z'],9:[3.9,'M.9 5.6C1.4 6.9 3.4 6.8 3.4 3.2C3.4 -.3 .6 -.2 .6 2.2C.6 4.3 3 4.3 3.4 2.6'],
' ':[1.8,''],'-':[2.4,'M.5 3.7H1.9'],'.':[1.5,'M.75 5.9V6.9'],'/':[3,'M.5 7L2.5 0']};
const PC={};for(const k in GL)PC[k]=P2?new P2(GL[k][1]||'M0 0'):null;
const wide=s=>[...s].reduce((a,c)=>a+(GL[c]||GL[' '])[0],0);
/** Sets a line of type into a box, centred, as wide as it may be but never wider than `fat` times its height. */
function set(c,s,x,y,w,h,col,fat=1.15,at=.5){const W=wide(s),sy=h/7,sx=Math.min(w/W,sy*fat);c.save();c.translate(x+(w-W*sx)*at,y);c.scale(sx,sy);c.strokeStyle=c.fillStyle=col;c.lineWidth=1.06;c.lineJoin='miter';c.miterLimit=3;let p=0;
  for(const ch of s){const g=GL[ch]||GL[' '];c.save();c.translate(p,0);c.stroke(PC[ch]||PC[' ']);for(let i=2;i<g.length;i+=2)c.fillRect(g[i]-.82,g[i+1]-.3,1.64,.62);c.restore();p+=g[0]}c.restore();return W*sx}

/* ---- cutting lino ---- */
/** A closed line through points, a little unsteady, as a knife goes. */
function cut(c,p,r,j=1.1){const q=p.map(a=>[a[0]+(r()-.5)*j*2,a[1]+(r()-.5)*j*2]),n=q.length;c.beginPath();for(let i=0;i<n;i++){const a=q[i],b=q[(i+1)%n],m=[(a[0]+b[0])/2,(a[1]+b[1])/2];i?c.quadraticCurveTo(a[0],a[1],m[0],m[1]):c.moveTo(m[0],m[1])}c.quadraticCurveTo(q[0][0],q[0][1],(q[0][0]+q[1][0])/2,(q[0][1]+q[1][1])/2);c.closePath()}
const poly=(c,p,r,j=.8)=>{c.beginPath();p.forEach((a,i)=>c[i?'lineTo':'moveTo'](a[0]+(r()-.5)*j*2,a[1]+(r()-.5)*j*2));c.closePath()};
/** A stroke of the gouge: pointed at both ends. */
function gouge(c,x0,y0,x1,y1,w,bend=0){const mx=(x0+x1)/2-(y1-y0)*bend,my=(y0+y1)/2+(x1-x0)*bend,l=Math.hypot(x1-x0,y1-y0)||1,nx=-(y1-y0)/l*w,ny=(x1-x0)/l*w;c.beginPath();c.moveTo(x0,y0);c.quadraticCurveTo(mx+nx,my+ny,x1,y1);c.quadraticCurveTo(mx-nx,my-ny,x0,y0);c.fill()}
/** Ink never covers quite all. */
function worn(c,r,n=46){c.save();c.globalCompositeOperation='destination-out';for(let i=0;i<n;i++){c.globalAlpha=.25+r()*.6;c.beginPath();c.arc(r()*100,r()*100,.25+r()*r()*1.3,0,7);c.fill()}c.restore()}
const P=INK.paper;
const DRAW={
 hare(c,r){// an apprentice: long ears, an inky apron
  c.fillStyle=INK.black;cut(c,[[12,70],[18,52],[34,46],[50,50],[62,44],[74,50],[78,66],[74,86],[60,93],[30,93],[16,88]],r);c.fill();
  cut(c,[[60,46],[62,32],[72,26],[86,30],[95,41],[90,50],[76,54],[64,54]],r,.7);c.fill();
  cut(c,[[66,34],[54,20],[44,4],[52,2],[64,12],[73,28]],r,.7);c.fill();cut(c,[[74,30],[70,14],[72,0],[80,2],[83,16],[81,31]],r,.7);c.fill();
  cut(c,[[9,68],[4,60],[10,54],[18,58],[18,68]],r,.6);c.fill();
  c.fillStyle=P;cut(c,[[10,65],[7,60],[11,57],[15,60],[14,66]],r,.4);c.fill();
  gouge(c,70,27,51,7,2.1,.06);gouge(c,78,27,75,6,2,0);c.beginPath();c.arc(81,38,3.3,0,7);c.fill();c.fillStyle=INK.black;c.beginPath();c.arc(82,38,1.7,0,7);c.fill();c.fillStyle=P;
  gouge(c,20,64,36,52,1.7,-.2);gouge(c,20,73,38,59,1.7,-.2);gouge(c,23,81,38,68,1.6,-.2);gouge(c,88,46,80,48,1,0);gouge(c,92,42,84,43,.9,0);gouge(c,30,90,50,90,1.2,.06);
  c.fillStyle=INK.red;cut(c,[[60,52],[72,57],[82,54],[84,60],[74,66],[60,61]],r,.5);c.fill();cut(c,[[62,60],[70,64],[62,82],[54,84],[52,76]],r,.6);c.fill();cut(c,[[68,62],[74,64],[74,80],[67,82]],r,.5);c.fill();c.fillStyle=P;gouge(c,62,57,80,59,.9,.1);for(const q of[[58,76],[61,69],[70,72]]){c.beginPath();c.arc(q[0],q[1],1.3,0,7);c.fill()}},
 fox(c,r){c.fillStyle=INK.rust;cut(c,[[2,40],[8,26],[20,24],[30,36],[34,54],[28,66],[16,62],[8,54]],r,.9);c.fill();
  cut(c,[[24,56],[40,48],[62,50],[74,58],[74,72],[60,78],[32,78],[22,70]],r);c.fill();cut(c,[[60,60],[62,42],[74,36],[88,46],[99,56],[90,62],[76,66]],r,.7);c.fill();
  poly(c,[[64,46],[63,26],[75,39]],r,.5);c.fill();poly(c,[[76,40],[82,24],[87,45]],r,.5);c.fill();
  for(const x of[30,40,60,69]){poly(c,[[x-4,70],[x+4,70],[x+3,93],[x-3,93]],r,.5);c.fill()}
  c.fillStyle=INK.black;for(const x of[30,40,60,69])c.fillRect(x-4,86,8,8);c.beginPath();c.arc(97,56,2.6,0,7);c.fill();c.beginPath();c.arc(82,49,2.1,0,7);c.fill();
  c.fillStyle=P;cut(c,[[3,40],[8,29],[16,27],[18,36],[10,44]],r,.5);c.fill();gouge(c,14,52,26,36,1.6,.12);gouge(c,20,58,30,44,1.5,.1);gouge(c,34,58,54,55,1.5,-.1);gouge(c,34,66,58,64,1.5,-.06);gouge(c,40,73,60,71,1.2,0);gouge(c,74,59,92,58,2,-.1);gouge(c,66,42,66,31,1.4,0);gouge(c,82,41,82,30,1.3,0)},
 stone(c,r){c.fillStyle='#565c5f';cut(c,[[10,76],[8,54],[20,32],[40,18],[62,18],[82,32],[93,54],[90,78],[70,90],[32,90]],r,1.8);c.fill();c.fillStyle=P;
  for(let i=0;i<6;i++)gouge(c,20+i*3,66-i*8,34+i*8,70-i*9,1.5,.16);gouge(c,58,84,84,62,2,.12);gouge(c,48,86,76,58,1.6,.12);gouge(c,66,84,87,70,1.5,.1);gouge(c,56,24,74,34,1.8,-.12);c.fillStyle=INK.black;c.globalAlpha=.8;cut(c,[[20,86],[50,92],[84,82],[72,92],[32,94]],r,1);c.fill();c.globalAlpha=1},
 moon(c,r){c.strokeStyle=INK.ochre;c.lineCap='round';for(let i=0;i<14;i++){const a=i/14*6.283,l=i%2?47:42;c.lineWidth=i%2?2.4:3.6;c.beginPath();c.moveTo(50+Math.cos(a)*37,50+Math.sin(a)*37);c.lineTo(50+Math.cos(a)*l,50+Math.sin(a)*l);c.stroke()}
  c.fillStyle=INK.ochre;c.beginPath();c.arc(50,50,32,.95,5.35,false);c.quadraticCurveTo(50,30,55,42);c.lineTo(63,50);c.lineTo(55,55);c.quadraticCurveTo(60,60,54,64);c.quadraticCurveTo(58,70,68.6,76);c.closePath();c.fill();
  c.fillStyle=P;gouge(c,22,44,30,64,1.8,-.15);gouge(c,28,34,36,70,1.7,-.12);gouge(c,24,60,40,76,1.5,-.15);c.fillStyle=INK.black;gouge(c,43,43,52,43,2,.25);gouge(c,45,63,54,60,1.6,.2)},
 water(c,r){c.fillStyle=INK.blue;c.fillRect(0,0,100,100);c.fillStyle=P;for(let y=0;y<5;y++)for(let x=-1;x<3;x++){const X=x*50+(y%2)*25,Y=10+y*20+(r()-.5)*3;gouge(c,X,Y,X+24,Y,2.3,-.28);gouge(c,X+24,Y,X+48,Y,2,.28)}},
 wall(c,r){c.fillStyle='#5b2f22';c.fillRect(0,0,100,100);c.fillStyle=P;for(const y of[0,33,66])c.fillRect(0,y+30.5,100,3);for(const[x,y]of[[24,0],[74,0],[49,33],[99,33],[24,66],[74,66]])c.fillRect(x-1.2,y,2.6,31);for(let i=0;i<15;i++){const x=r()*88+4,y=(r()*3|0)*33+5+r()*17;gouge(c,x,y,x+5+r()*12,y+(r()-.5)*3,.8+r()*.5,0)}},
 thorn(c,r){c.strokeStyle=INK.green;c.lineCap='round';c.lineWidth=6.5;const a=[[4,80,26,20,60,60,96,18],[2,34,40,98,62,20,98,74],[20,98,36,50,80,90,82,4]];for(const q of a){c.beginPath();c.moveTo(q[0],q[1]);c.bezierCurveTo(...q.slice(2));c.stroke()}
  for(const q of a)for(let i=1;i<7;i++){const t=i/7,u=1-t,f=k=>u*u*u*q[k]+3*u*u*t*q[k+2]+3*u*t*t*q[k+4]+t*t*t*q[k+6],g=k=>3*u*u*(q[k+2]-q[k])+6*u*t*(q[k+4]-q[k+2])+3*t*t*(q[k+6]-q[k+4]),x=f(0),y=f(1),dx=g(0),dy=g(1),l=Math.hypot(dx,dy),s=i%2?1:-1,nx=-dy/l*s,ny=dx/l*s;c.fillStyle=i%2?INK.red:INK.black;c.beginPath();c.moveTo(x-dx/l*4,y-dy/l*4);c.lineTo(x+nx*15,y+ny*15);c.lineTo(x+dx/l*4,y+dy/l*4);c.fill()}
  c.strokeStyle=P;c.lineWidth=1.3;for(const q of a){c.beginPath();c.moveTo(q[0],q[1]);c.bezierCurveTo(...q.slice(2));c.stroke()}},
 fire(c,r){c.fillStyle=INK.red;cut(c,[[12,96],[6,72],[16,52],[20,64],[28,44],[30,22],[44,38],[50,4],[66,30],[70,48],[80,36],[90,60],[95,78],[88,96]],r,1.3);c.fill();c.fillStyle=INK.ochre;cut(c,[[28,95],[26,78],[38,64],[44,72],[52,46],[62,66],[70,62],[75,82],[70,95]],r,1);c.fill();c.fillStyle=P;cut(c,[[42,95],[44,82],[52,70],[60,84],[58,95]],r,.7);c.fill();gouge(c,18,88,22,66,1.7,.1);gouge(c,82,88,82,58,1.7,-.1);gouge(c,48,40,52,20,1.5,.1);gouge(c,34,54,33,36,1.3,0)},
 iron(c,r){const g=c.createLinearGradient(0,0,0,100);g.addColorStop(0,'#7d8387');g.addColorStop(1,'#565b60');c.fillStyle=g;c.fillRect(0,0,100,100);c.fillStyle='#ffffff3a';c.fillRect(0,0,100,5);c.fillRect(0,0,4,100);c.fillStyle='#00000055';c.fillRect(0,94,100,6);c.fillRect(96,0,4,100);c.fillStyle='#3c4044';c.fillRect(16,44,68,12);c.fillStyle='#ffffff26';c.fillRect(16,56,68,2);for(let i=0;i<9;i++){c.fillStyle=i%2?'#ffffff14':'#0000001a';c.fillRect(6+r()*60,8+r()*82,10+r()*26,1)}}};
/** The pointing hand, a printer's mark as old as printing. */
function hand(c,col,hole){c.fillStyle=col;const r=()=>.5;cut(c,[[40,34],[62,32],[90,35],[95,40],[90,46],[66,47],[70,52],[69,58],[67,62],[66,68],[62,72],[40,74],[34,66],[34,42]],r,0);c.fill();cut(c,[[40,40],[50,26],[60,21],[65,26],[58,36],[52,44]],r,0);c.fill();c.fillRect(8,34,20,42);c.fillStyle=hole;c.fillRect(25,34,3.4,42);c.beginPath();c.arc(16,44,2.4,0,7);c.arc(16,64,2.4,0,7);c.fill();gouge(c,44,49,70,48.5,1.7,0);gouge(c,48,56.500,70,56,1.5,0);gouge(c,48,64,68,64,1.4,0)}
function amp(c,col){c.strokeStyle=col;c.lineWidth=10;c.lineCap='butt';c.lineJoin='round';c.beginPath();c.moveTo(80,80);c.lineTo(38,38);c.bezierCurveTo(26,22,62,10,60,30);c.bezierCurveTo(59,44,22,48,24,66);c.bezierCurveTo(27,88,66,86,74,48);c.stroke();c.fillStyle=col;c.fillRect(62,46,22,6);c.fillRect(70,77,18,6)}
const kindOf=w=>w==='>'||w==='&'?'mark':Rules_.isN(w)?'noun':'prop';let Rules_=G.Rules;
/** One piece of type. lit: it stands in a line that is being printed. */
function type(c,w,lit,slug,word,r){const k=kindOf(w),ink=k==='noun'?INK.black:k==='prop'?INK.red:INK.ochre;
  if(slug){const g=c.createLinearGradient(0,0,100,100);g.addColorStop(0,'#b3b8ba');g.addColorStop(.5,'#8b9194');g.addColorStop(1,'#6c7276');c.fillStyle='#43484c';c.fillRect(0,3,100,97);c.fillStyle=g;c.fillRect(0,0,100,91);c.fillStyle='#ffffff55';c.fillRect(0,0,100,3);c.fillStyle='#00000030';c.fillRect(0,88,100,3)}
  else{c.fillStyle='#6d4420';c.fillRect(3,10,94,88);c.fillStyle='#8a5a2c';c.fillRect(3,88,94,7);c.fillStyle=lit?'#b98446':'#d2a468';c.fillRect(3,3,94,86);c.strokeStyle='#7d4f2433';c.lineWidth=1.3;for(let i=0;i<8;i++){const y=7+i*11+r()*4;c.beginPath();c.moveTo(3,y);c.bezierCurveTo(30,y+(r()-.5)*9,60,y+(r()-.5)*9,97,y+(r()-.5)*5);c.stroke()}c.fillStyle='#ffffff40';c.fillRect(3,3,94,3);c.fillRect(3,3,2.5,86)}
  const box=slug?[5,6,90,79]:[9,9,82,74];let col=slug?'#2c2f32':'#3a2413',hole=slug?'#9aa0a3':'#d2a468';
  if(lit){c.fillStyle=ink;c.beginPath();const[a,b,d,e]=box,j=()=>r()*1.6;poly(c,[[a+j(),b+j()],[a+d/2,b],[a+d-j(),b+j()],[a+d,b+e/2],[a+d-j(),b+e-j()],[a+d/2,b+e],[a+j(),b+e-j()],[a,b+e/2]],r,.3);c.fill();c.fillStyle='#ffffff1c';c.fillRect(a+3,b+3,d-6,5);hole=ink;col=k==='mark'?INK.black:P}
  if(w==='>'){c.save();c.translate(50,46);c.scale(.8,.8);c.translate(-51,-48);if(!lit&&!slug){c.save();c.translate(0,1.800);hand(c,'#fff3',hole);c.restore()}hand(c,col,hole);c.restore();return}
  if(w==='&'){c.save();c.translate(50,46);c.scale(.8,.8);c.translate(-53,-48);amp(c,col);c.restore();return}
  const ls=word.split('|'),n=ls.length,hh=n>1?28:46,up=/[İĞÜÖ]/;ls.forEach((s,i)=>{const y=n>1?14+i*37:22.5;if(!lit)set(c,s,13,y+1.6,74,hh,slug?'#ffffff50':'#ffffff3c',1.35);set(c,s,13,y,74,hh,col,1.35)})}
const cache=new Map();
function sprite(key,px,f){const k=key+'@'+px;let q=cache.get(k);if(q)return q;if(cache.size>500)cache.clear();q=mk(px,px);const c=q.getContext('2d');c.scale(px/100,px/100);f(c);cache.set(k,q);return q}
const thing=(k,px,v=0)=>sprite(k+v,px,c=>{const r=rnd(v*31+k.length*7+3);DRAW[k](c,r);if(k!=='iron')worn(c,r,k==='wall'||k==='water'?34:46)});
const piece=(w,lit,slug,word,px,v=0)=>sprite('T'+w+(lit?1:0)+(slug?1:0)+word+v,px,c=>type(c,w,lit,slug,word,rnd(v+w.length*5)));

/** The sheet: cream paper, a second pale ink, a printed frame. */
const TINT=['#cfe0dc','#f0d6bd','#dcdcc0','#e6d0cf','#c9d9e4','#d9e0c4'];
function paper(w,h,cell,tint,seed){const m=Math.round(cell*.62),W=w*cell+m*2,H=h*cell+m*2,q=mk(Math.round(W),Math.round(H)),c=q.getContext('2d'),r=rnd(seed+5);c.fillStyle=P;c.fillRect(0,0,W,H);
  for(let i=0;i<W*H/900;i++){c.fillStyle=i%3?'#8a6a3a16':'#ffffff38';const x=r()*W,y=r()*H,l=1+r()*cell*.09;c.fillRect(x,y,l,Math.max(.7,l*.25))}
  c.save();c.translate(m,m);c.fillStyle=TINT[tint%TINT.length];c.globalAlpha=.62;c.fillRect(cell*.05,cell*.07,w*cell,h*cell);c.globalAlpha=1;// the second ink sits a little off its place
  c.globalCompositeOperation='destination-over';c.globalCompositeOperation='source-over';
  for(let i=0;i<w*h*5;i++){c.fillStyle='#efe3cbaa';const s=.5+r()*cell*.03;c.fillRect(r()*w*cell,r()*h*cell,s,s)}
  c.fillStyle='#24405533';for(let y=1;y<h;y++)for(let x=1;x<w;x++){const X=x*cell,Y=y*cell,s=cell*.045;c.beginPath();c.moveTo(X,Y-s);c.lineTo(X+s,Y);c.lineTo(X,Y+s);c.lineTo(X-s,Y);c.fill()}c.restore();
  const b=(d,l,a)=>{c.strokeStyle=INK.black;c.globalAlpha=a;c.lineWidth=l;c.strokeRect(d,d,W-d*2,H-d*2);c.globalAlpha=1};b(m*.34,Math.max(1.4,cell*.06),.9);b(m*.62,Math.max(.8,cell*.018),.9);
  for(const[x,y,a]of[[0,0,0],[W,0,1],[W,H,2],[0,H,3]]){c.save();c.translate(x,y);c.rotate(a*Math.PI/2);c.scale(m/50,m/50);c.fillStyle=P;c.fillRect(8,8,40,40);c.fillStyle=INK.red;c.translate(28,28);for(let i=0;i<4;i++){c.rotate(Math.PI/2);gouge(c,0,0,15,0,5,0)}c.fillStyle=INK.black;for(let i=0;i<4;i++){c.rotate(Math.PI/2);gouge(c,3,3,13,13,2.2,0)}c.beginPath();c.arc(0,0,2.6,0,7);c.fill();c.restore()}
  return{q,m,W,H}}
/** The bed of the press under it all: dark oiled iron, wedges, old ink. */
function bed(c,W,H,u){const g=c.createRadialGradient(W*.5,H*.42,0,W*.5,H*.42,Math.hypot(W,H)*.62);g.addColorStop(0,'#3b4a4b');g.addColorStop(.6,'#253132');g.addColorStop(1,'#131b1d');c.fillStyle=g;c.fillRect(0,0,W,H);const r=rnd(9);for(let i=0;i<90;i++){c.fillStyle=i%2?'#ffffff08':'#0000001f';const l=u*(1+r()*6);c.fillRect(r()*W,r()*H,l,1+u*.02)}
  for(let i=0;i<7;i++){const x=r()*W,y=r()*H,s=u*(.3+r()*.8);c.fillStyle=i%3?'#0c0a0955':'#c8371f26';const p=[];for(let a=0;a<11;a++){const R=s*(.55+r()*.5);p.push([x+Math.cos(a/11*6.283)*R,y+Math.sin(a/11*6.283)*R])}cut(c,p,r,0);c.fill()}}
G.Art={INK,TINT,mk,rnd,set,wide,cut,gouge,hand,amp,thing,piece,paper,bed,type,kindOf,cache,DRAW};
if(typeof module!=='undefined')module.exports=G.Art;
})(typeof window!=='undefined'?window:globalThis);
