/* Headcount: everything is cut by hand as a block print: a few inks on rough paper, gouge marks left white, the colours a little beside the lines. */
const INK='#1b2230',PAPER='#eadfc7',RED='#c4472c',OCHRE='#dd9c31',TEAL='#3f7872',SKIN=['#e7b789','#b98057'],DIM='#39435a',GRASSC='#a9ad72',STONEC='#cfc3a8',TILEC='#b9cbc0',PLANKC='#d3a873',ROADC='#c3b496';
const TS=56,WH=35;
const mkc=(w,h)=>{const c=document.createElement('canvas');c.width=Math.ceil(w);c.height=Math.ceil(h);return c};
/** a sheet cut finer than it is used, so that it stays sharp on a phone: vw and vh are its size in the game's own measure */
const AS=1.7,mks=(w,h,k=AS)=>{const c=mkc(w*k,h*k);c.vw=w;c.vh=h;c.getContext('2d').scale(k,k);return c};
const rng=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let q=Math.imul(s^s>>>15,1|s);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296};
let R0=rng(7);
/** a cut shape: points, each a little off */
function cut(c,pts,col,j=1.2){c.fillStyle=col;c.beginPath();pts.forEach(([x,y],i)=>{const a=x+(R0()-.5)*j,b=y+(R0()-.5)*j;i?c.lineTo(a,b):c.moveTo(a,b)});c.closePath();c.fill()}
const box=(c,x,y,w,h,col,j)=>cut(c,[[x,y],[x+w*.5,y],[x+w,y],[x+w,y+h*.5],[x+w,y+h],[x+w*.5,y+h],[x,y+h],[x,y+h*.5]],col,j);
/** gouge marks: short strokes thick in the middle */
function gouge(c,x,y,w,h,ang,n,col,len=9,th=1.6){c.fillStyle=col;const ca=Math.cos(ang),sa=Math.sin(ang);for(let i=0;i<n;i++){const l=len*(.5+R0()*.8)/2,a=x+R0()*w,b=y+R0()*h,q=th*(.5+R0()*.6)/2;if(a-Math.abs(ca)*l<x||a+Math.abs(ca)*l>x+w||b-Math.abs(sa)*l<y||b+Math.abs(sa)*l>y+h)continue;c.beginPath();c.moveTo(a-ca*l,b-sa*l);c.quadraticCurveTo(a-sa*q,b+ca*q,a+ca*l,b+sa*l);c.quadraticCurveTo(a+sa*q,b-ca*q,a-ca*l,b-sa*l);c.fill()}}
const line=(c,p,col,w=2.4)=>{c.strokeStyle=col;c.lineWidth=w;c.lineCap='round';c.lineJoin='round';c.beginPath();p.forEach(([x,y],i)=>i?c.lineTo(x+(R0()-.5)*.8,y+(R0()-.5)*.8):c.moveTo(x,y));c.stroke()};
const disc=(c,x,y,rx,ry,col,n=11)=>cut(c,Array.from({length:n},(_,i)=>{const a=i/n*6.283;return[x+Math.cos(a)*rx,y+Math.sin(a)*ry]}),col,Math.min(rx,ry)*.12);
/* ---- letters, cut with straight strokes ---- */
const AB={A:'0,6 0,2 1,0 3,0 4,2 4,6|0,4 4,4',B:'0,0 3,0 4,1 4,2 3,3 0,3|3,3 4,4 4,5 3,6 0,6 0,0',C:'4,1 3,0 1,0 0,1 0,5 1,6 3,6 4,5',D:'0,0 2.600,0 4,1.500 4,4.500 2.600,6 0,6 0,0',E:'4,0 0,0 0,6 4,6|0,3 3,3',F:'4,0 0,0 0,6|0,3 3,3',G:'4,1 3,0 1,0 0,1 0,5 1,6 3,6 4,5 4,3 2.300,3',H:'0,0 0,6|4,0 4,6|0,3 4,3',I:'1,0 1,6',J:'3,0 3,5 2,6 1,6 0,5',K:'0,0 0,6|4,0 0,3.300 4,6',L:'0,0 0,6 4,6',M:'0,6 0,0 2.300,3.500 4.600,0 4.600,6',N:'0,6 0,0 4,6 4,0',O:'1,0 3,0 4,1 4,5 3,6 1,6 0,5 0,1 1,0',P:'0,6 0,0 3,0 4,1 4,2.500 3,3.500 0,3.500',Q:'1,0 3,0 4,1 4,5 3,6 1,6 0,5 0,1 1,0|2.500,4.500 4.300,6.500',R:'0,6 0,0 3,0 4,1 4,2.300 3,3.300 0,3.300|2,3.300 4,6',S:'4,1 3,0 1,0 0,1 0,2 1,3 3,3 4,4 4,5 3,6 1,6 0,5',T:'0,0 4,0|2,0 2,6',U:'0,0 0,5 1,6 3,6 4,5 4,0',V:'0,0 2,6 4,0',W:'0,0 1,6 2.500,2.500 4,6 5,0',X:'0,0 4,6|4,0 0,6',Y:'0,0 2,3 4,0|2,3 2,6',Z:'0,0 4,0 0,6 4,6',0:'1,0 3,0 4,1 4,5 3,6 1,6 0,5 0,1 1,0',1:'0,1.300 1.500,0 1.500,6',2:'0,1 1,0 3,0 4,1 4,2 0,6 4,6',3:'0,0 4,0 2,2.500 3,2.500 4,3.500 4,5 3,6 1,6 0,5',4:'3,6 3,0 0,4 4,4',5:'4,0 0,0 0,2.500 3,2.500 4,3.500 4,5 3,6 0,6',6:'3.500,0 1,0 0,1 0,5 1,6 3,6 4,5 4,3.700 3,2.700 0,2.700',7:'0,0 4,0 1.500,6',8:'1,0 3,0 4,1 4,2 3,3 1,3 0,4 0,5 1,6 3,6 4,5 4,4 3,3|1,3 0,2 0,1 1,0',9:'4,3.300 1,3.300 0,2.300 0,1 1,0 3,0 4,1 4,5 3,6 .500,6','.':'0,5.700 .400,5.700',',':'.400,5.600 0,7',':':'0,1.800 .100,2|0,4.800 .100,5','-':'0,3 2,3','!':'.300,0 .300,4|.300,5.800 .400,5.800',"'":'.300,0 .300,1.300'},ABW={M:4.6,I:2,W:5,1:1.5,'.':.4,',':.4,':':.1,'-':2,'!':.6,"'":.6,' ':2};
const DIA={'Ç':['C','2,6 2,7.300'],'Ş':['S','2,6 2,7.300'],'Ğ':['G','.800,-1.700 2,-1.200 3.200,-1.700'],'İ':['I','1,-2 1,-1.100'],'Ö':['O','1,-2 1,-1.100|3,-2 3,-1.100'],'Ü':['U','1,-2 1,-1.100|3,-2 3,-1.100'],'Â':['A','1,-1 2,-1.900 3,-1']};
const upper=s=>TR?s.toLocaleUpperCase('tr'):s.toUpperCase(),lw=ch=>{const b=DIA[ch]?DIA[ch][0]:ch;return ABW[b]??4};
const wordW=(s,h)=>{const u=h/6;let x=0;for(const ch of s)x+=(lw(ch)+1.9)*u;return x-1.9*u};
function word(c,s,x,y,h,col,th=1.35){const u=h/6;c.strokeStyle=col;c.lineWidth=u*th;c.lineCap='butt';c.lineJoin='miter';c.miterLimit=3;for(const ch of s){const q=DIA[ch],p=q?AB[q[0]]+'|'+q[1]:AB[ch];if(p)for(const l of p.split('|')){c.beginPath();l.split(' ').forEach((k,i)=>{const[a,b]=k.split(',').map(Number);i?c.lineTo(x+a*u,y+b*u):c.moveTo(x+a*u,y+b*u)});if(/^(.+?) .* \1$/.test(l))c.closePath();c.stroke()}x+=(lw(ch)+1.9)*u}}
/** a name in big letters: the ink behind, the red beside, the paper on top */
function sign(c,s,x,y,h,col=PAPER,sh=RED){wordC(c,s,x,y,h,INK,2.100);wordC(c,s,x+h*.045,y+h*.055,h,sh,1.450);wordC(c,s,x,y,h,col,1.420)}
const wordC=(c,s,x,y,h,col,th)=>word(c,s,x-wordW(s,h)/2,y,h,col,th);
/* ---- paper ---- */
let GRAIN;
function grain(){if(GRAIN)return GRAIN;R0=rng(99);const c=mkc(256,256),g=c.getContext('2d');g.fillStyle='#fff';g.fillRect(0,0,256,256);for(let i=0;i<1500;i++){const v=R0();g.fillStyle=v<.5?'rgba(120,96,60,.10)':'rgba(27,34,48,.09)';const s=.6+R0()*1.7;g.fillRect(R0()*256,R0()*256,s,s)}for(let i=0;i<70;i++)line(g,[[R0()*256,R0()*256],[R0()*256,R0()*256]].map((p,k,a)=>k?[a[0][0]+(p[0]-128)*.09,a[0][1]+(p[1]-128)*.09]:p),'rgba(110,84,50,.10)',.8);return GRAIN=c}
/* ---- ground, printed once ---- */
function ground(){const c=mkc(W*TS,H*TS),g=c.getContext('2d');R0=rng(3);const F=[ROADC,GRASSC,STONEC,TILEC,PLANKC];
  for(let y=0;y<H;y++)for(let x=0;x<W;x++){let v=M[y*W+x],X=x*TS,Y=y*TS;if(v===FENCE)v=x<=2||y<=2||x>=43||y>=29?GRASS:GRASS;if(v>=10)v=STONE;g.fillStyle=F[v];g.fillRect(X,Y,TS+1,TS+1)}
  for(let y=0;y<H;y++)for(let x=0;x<W;x++){const v=M[y*W+x],X=x*TS,Y=y*TS,r=R0();
    if(v===OUT){gouge(g,X,Y,TS,TS,.06,3,'#a8987a',16,2.4);if(r<.2)disc(g,X+R0()*40+8,Y+R0()*40+8,2.5,2,'#8d7d62',6)}
    else if(v===GRASS||v===FENCE){gouge(g,X,Y,TS,TS,-1.35+R0()*.2,7,'#7f8a50',11,2.2);gouge(g,X,Y,TS,TS,-1.7,4,'#cfcf98',9,1.8);if(r<.1)for(let i=0;i<3;i++)line(g,[[X+20+i*6,Y+34],[X+17+i*8,Y+23+(i%2)*3]],'#4f5a34',2)}
    else if(v===STONE){g.strokeStyle='#b3a586';g.lineWidth=1.5;g.strokeRect(X+.5,Y+.5,TS,TS);gouge(g,X+4,Y+4,TS-8,TS-8,.7,2,'#b9ab8c',13,1.8);if(r<.08)line(g,[[X+10,Y+12],[X+22,Y+20],[X+25,Y+33]],'#a19373',1.6)}
    else if(v===TILE){for(let a=0;a<2;a++)for(let b=0;b<2;b++)if((a+b)%2)box(g,X+a*28+1,Y+b*28+1,26,26,'#9fb8ad',1.6);gouge(g,X,Y,TS,TS,.8,2,'#dbe5da',10,1.8)}
    else if(v===PLANK){for(let a=0;a<3;a++){line(g,[[X,Y+a*19],[X+TS,Y+a*19]],'#a97c49',1.8);const q=X+((x*37+a*23+y*11)%5)*11+3;line(g,[[q,Y+a*19],[q,Y+a*19+18]],'#a97c49',1.6)}gouge(g,X+2,Y+2,TS-4,TS-4,0,4,'#bd8f59',18,1.6)}}
  // paths worn by feet, the chalk of the yard, the count line of the hall
  for(let i=0;i<5;i++){const q=8.5+i*4;box(g,q*TS,11.35*TS,36,7,'#efe6d2',2);word(g,String(i+1),q*TS+12,11.62*TS,15,'#efe6d2',1.5)}
  box(g,28.2*TS,11.35*TS,36,7,'#efe6d2',2);g.strokeStyle='#e9e3c4';g.lineWidth=5;g.strokeRect(21*TS,22.6*TS,9*TS,5*TS);g.beginPath();g.arc(25.5*TS,25.1*TS,56,0,7);g.stroke();
  for(let i=0;i<26;i++){const a=i/26;disc(g,(40.9+Math.sin(i)*.15)*TS,(13.2+a*14)*TS,15,11,'rgba(160,140,96,.5)',8);disc(g,(41.5-a*37)*TS,(4.050+Math.sin(i*2)*.1)*TS,15,10,'rgba(160,140,96,.5)',8);disc(g,(4.050+Math.sin(i)*.1)*TS,(4+a*23)*TS,11,14,'rgba(160,140,96,.45)',8)}
  return c}
/* ---- walls ---- */
const WALLS={};
/** m: which neighbours are walls too: 1 north, 2 east, 4 south, 8 west. d: how deep it is cut, 0 to 3 */
function wall(m,v,d=0){const k=m+'|'+v+'|'+d;if(WALLS[k])return WALLS[k];R0=rng(50+m*9+v*131+d*17);const c=mks(TS,TS+WH),g=c.getContext('2d');box(g,0,0,TS,TS,INK,0);g.fillStyle=INK;g.fillRect(0,0,TS,TS);
  gouge(g,4,4,TS-8,TS-8,v%2?.3:-.5,9,DIM,13,2);gouge(g,4,4,TS-8,TS-8,v%2?.3:-.5,2,'#8a8676',9,1.3);const e=(x1,y1,x2,y2)=>line(g,[[x1,y1],[(x1+x2)/2+(R0()-.5),(y1+y2)/2+(R0()-.5)],[x2,y2]],PAPER,2.3);
  if(!(m&1))e(0,3,TS,3);if(!(m&2))e(TS-3,0,TS-3,TS);if(!(m&8))e(3,0,3,TS);
  if(!(m&4)){const Y=TS;g.fillStyle='#efd9b9';g.fillRect(0,Y,TS,WH);const bh=WH/3;for(let r=0;r<3;r++)for(let i=-1;i<3;i++){const w=TS/2,x=i*w+(r%2?w/2:0),a=Math.max(0,x+1.3),b=Math.min(TS,x+w-1.3);if(b-a<3)continue;const q=R0();box(g,a,Y+r*bh+1.2,b-a,bh-2.4,q<.2?'#a93a25':q<.34?'#d2603c':RED,1.3);gouge(g,a+1,Y+r*bh+2,b-a-2,bh-4,.05,2,q<.5?'#8d2e1f':'#e08a63',9,1.5)}
    g.fillStyle=INK;g.fillRect(0,Y,TS,2.6);if(!(m&2))g.fillRect(TS-2,Y,2,WH);if(!(m&8))g.fillRect(0,Y,2,WH)}
  if(d){const n=d*3;for(let i=0;i<n;i++)disc(g,TS*.5+(R0()-.5)*26,TS*.42+(R0()-.5)*26,4+d*2,3+d*2,i%2?'#eadfc7':'#c4472c',7);if(!(m&4))for(let i=0;i<n;i++)disc(g,TS*.5+(R0()-.5)*26,TS+WH*.5+(R0()-.5)*18,3+d*1.700,3+d*1.300,i%2?INK:'#eadfc7',7)}
  return WALLS[k]=c}
/** a hole one can crawl through */
let HOLE;function hole(){if(HOLE)return HOLE;R0=rng(8);const c=mks(TS,TS+WH),g=c.getContext('2d');cut(g,[[0,0],[13,0],[9,14],[15,30],[8,TS],[0,TS]],INK);cut(g,[[TS,0],[43,0],[48,16],[41,33],[47,TS],[TS,TS]],INK);line(g,[[13,0],[9,14],[15,30],[8,TS]],PAPER,2);line(g,[[43,0],[48,16],[41,33],[47,TS]],PAPER,2);box(g,0,TS,8,WH,RED);box(g,48,TS,8,WH,RED);for(let i=0;i<9;i++){const x=10+R0()*34,y=40+R0()*46;box(g,x,y,7+R0()*5,5,i%3?RED:'#efd9b9',2)}return HOLE=c}
const FEN={};
/** the wire: h runs east to west, v north to south. n = cut open */
function fence(k){if(FEN[k])return FEN[k];R0=rng(k.length*31+4);const c=mks(TS,TS+WH),g=c.getContext('2d'),open=k.includes('o');
  if(k[0]==='h'){const y0=26,y1=TS+WH-16;g.strokeStyle=INK;g.lineWidth=1.5;for(let i=-6;i<9;i++){for(const s of[1,-1]){g.beginPath();let on=false;for(let q=0;q<=1;q+=.05){const y=y0+(y1-y0)*q,x=i*11+(s>0?q:1-q)*62,hid=x<0||x>TS||open&&Math.hypot((x-28)/17,(y-y1)/36)<1;if(hid)on=false;else{on?g.lineTo(x,y):g.moveTo(x,y);on=true}}g.stroke()}}line(g,[[0,y0],[TS,y0]],INK,3.2);if(!open)line(g,[[0,y1],[TS,y1]],INK,2.6);box(g,0,y0-8,5,y1-y0+14,INK);for(let i=0;i<4;i++){g.strokeStyle=INK;g.lineWidth=1.9;g.beginPath();g.ellipse(8+i*14,y0-7,8.5,6.500,0,0,7);g.stroke();line(g,[[3+i*14,y0-13],[8+i*14,y0-9]],INK,1.7)}}
  else{const x=TS/2;if(!open){line(g,[[x,4],[x,TS+WH-18]],INK,4.5);for(let i=0;i<8;i++)line(g,[[x-5,8+i*10],[x+5,13+i*10]],INK,1.8);box(g,x-4,8,8,TS+WH-26,'rgba(27,34,48,.35)',0)}for(let i=0;i<5;i++){g.strokeStyle=INK;g.lineWidth=1.8;g.beginPath();g.ellipse(x,4+i*12,6.500,7.500,0,0,7);g.stroke()}if(k.includes('p'))box(g,x-4,6,8,TS+WH-24,INK)}
  return FEN[k]=c}
/* ---- doors ---- */
const DO={};
function doorPic(k,side,open){const q=k+side+open;if(DO[q])return DO[q];R0=rng(q.length*7+5);const c=mks(TS,TS+WH),g=c.getContext('2d'),col=k==='staff'?TEAL:k==='yard'?OCHRE:'#8a5a34';
  if(!side){g.fillStyle=INK;g.fillRect(0,0,5,TS+WH);g.fillRect(TS-5,0,5,TS+WH);if(open){box(g,3,TS-26,9,WH+24,col);return DO[q]=c}g.fillStyle=INK;g.fillRect(0,TS-WH+8,TS,7);if(k==='cell'){for(let i=0;i<5;i++){box(g,8+i*9.300,TS-WH+12,4,WH*2-16,INK,.6);line(g,[[9+i*9.300,TS-WH+16],[9+i*9.300,TS+WH-10]],'#9a957f',1.2)}box(g,5,TS+2,46,5,INK);box(g,32,TS-3,12,13,OCHRE)}else{box(g,5,TS-WH+14,46,WH*2-16,col);gouge(g,7,TS-WH+16,42,WH*2-20,1.5,9,INK,20,1.7);disc(g,42,TS+2,3,3,PAPER,7)}}
  else{g.fillStyle=INK;g.fillRect(0,0,TS,6);g.fillRect(0,TS-6,TS,6);if(!open){box(g,22,5,13,TS-10,col);gouge(g,23,6,11,TS-14,1.5,5,INK,16,1.6);box(g,22,TS-6,13,WH,col);line(g,[[22,5],[22,TS+WH-8]],INK,2.4);line(g,[[35,5],[35,TS+WH-8]],INK,2.4)}else box(g,8,4,38,9,col)}
  return DO[q]=c}
/* ---- things: drawn on a sheet of w x (h + the height above it) ---- */
const TH={};
function thing(k,o={}){const q=k+(o.s||'');if(TH[q])return TH[q];R0=rng(q.length*19+q.charCodeAt(0));const D={bed:[1,2],counter:[3,1],table:[4,1],clay:[2,1],press:[2,1],pallet:[2,1],boxes:[2,1],gdesk:[2,1],gbench:[3,1],bench:[2,1]}[k]||[1,1],up=k==='tower'||k==='tree'||k==='lamp'?100:k==='goal'?50:34,w=D[0]*TS,h=D[1]*TS,c=mks(w+20,h+up+6),g=c.getContext('2d');g.translate(10,up);
  const top=(x,y,W2,H2,z,a,b)=>{box(g,x,y-z,W2,H2,a);box(g,x,y-z+H2,W2,z,b);line(g,[[x,y-z],[x+W2,y-z],[x+W2,y+H2],[x,y+H2],[x,y-z]],INK,2.8);line(g,[[x,y-z+H2],[x+W2,y-z+H2]],INK,2.2)};
  if(k==='bed'){top(5,10,46,92,12,o.s==='s'?'#8a5a34':PAPER,'#8a5a34');if(o.s!=='s'){box(g,7,38,42,50,o.s==='d'||!o.s?TEAL:TEAL);for(let i=0;i<4;i++)line(g,[[7,46+i*12],[49,46+i*12]],'#d8cfae',2);box(g,11,3,34,24,'#f6efdd');gouge(g,12,4,32,22,.2,4,'#c8b995',10);line(g,[[11,3],[45,3],[45,27],[11,27],[11,3]],INK,2);if(o.s==='d'){disc(g,28,15,11,10,'#e6cf9c',9);gouge(g,18,6,20,18,.8,7,'#8a6a2c',8,1.7);line(g,[[24,14],[26,14]],INK,2.5);line(g,[[31,14],[33,14]],INK,2.5);disc(g,28,58,15,26,'#4d8a83',10);line(g,[[14,40],[20,34],[36,34],[43,40]],INK,2.4)}}else gouge(g,8,6,38,84,0,16,INK,22,2)}
  else if(k==='desk'){top(5,8,46,30,17,'#c98d4f','#8a5a34');gouge(g,8,-6,40,26,0,6,'#8a5a34',18);box(g,13,25,30,10,'#a66c3a');disc(g,28,30,2.500,2.500,PAPER,6);box(g,30,-4,14,10,PAPER);line(g,[[33,0],[41,0]],INK,1.3)}
  else if(k==='pot'){disc(g,30,34,13,11,INK);disc(g,30,31,11,8,PAPER);disc(g,30,31,7,5,DIM)}
  else if(k==='counter'||k==='gbench'){top(3,8,w-6,34,16,PAPER,k==='gbench'?TEAL:'#9a8d6e');gouge(g,6,-4,w-12,26,0,10,'#b6a683',18);if(k==='counter'){for(let i=0;i<3;i++){disc(g,30+i*52,6,20,11,INK);disc(g,30+i*52,4,17,8,[RED,OCHRE,'#8a5a34'][i]);gouge(g,18+i*52,0,24,9,.2,4,PAPER,8)}}else{for(let i=0;i<4;i++){box(g,10+i*40,-6,30,20,INK);box(g,13+i*40,-4,24,15,i%2?'#7fa39c':'#5f8d86');gouge(g,13+i*40,-4,24,15,-.7,2,PAPER,10)}}}
  else if(k==='tray'){top(4,8,48,32,14,'#9a957f',DIM);for(let i=0;i<5;i++){line(g,[[13+i*8,18],[13+i*8,4]],INK,2);disc(g,13+i*8,1,3.300,4.500,PAPER,7)}}
  else if(k==='table'){top(2,14,w-4,28,14,'#c98d4f','#8a5a34');gouge(g,6,2,w-14,22,0,16,'#8a5a34',24);for(let i=0;i<4;i++){disc(g,28+i*56,13,12,7,INK);disc(g,28+i*56,12,10,5,PAPER)}}
  else if(k==='shower'){box(g,25,-26,5,24,INK);disc(g,28,-4,9,4,INK);for(let i=0;i<5;i++)line(g,[[20+i*4,3],[18+i*5,18+(i%2)*8]],'#5d8f98',1.9);disc(g,28,42,15,6,'#8fb0ae');disc(g,28,42,5,2.500,INK)}
  else if(k==='basin'){top(6,14,44,24,14,'#f1ead8','#9a957f');disc(g,28,12,15,7,'#8fb0ae');line(g,[[28,8],[28,-6],[35,-6]],INK,3)}
  else if(k==='linen'){top(4,10,48,32,26,'#8a5a34','#6d4526');for(let i=0;i<3;i++){box(g,8,-12+i*9,40,7,i%2?TEAL:PAPER);line(g,[[8,-5+i*9],[48,-5+i*9]],INK,1.6)}for(let i=0;i<2;i++)box(g,10+i*19,20,16,16,PAPER)}
  else if(k==='clay'){cut(g,[[6,44],[18,8],[42,-8],[66,0],[90,14],[106,44]],'#9c5a35',3);gouge(g,18,4,74,38,.5,20,'#6d3a20',15,2.4);gouge(g,24,2,60,34,.5,9,'#cf8a5c',13,2);line(g,[[6,44],[18,8],[42,-8],[66,0],[90,14],[106,44]],INK,3);line(g,[[74,8],[92,-26]],INK,5);box(g,66,2,16,14,'#9a957f')}
  else if(k==='press'){top(6,14,w-12,26,14,DIM,INK);box(g,20,-30,8,36,INK);box(g,w-30,-30,8,36,INK);box(g,16,-34,w-32,9,TEAL);line(g,[[w/2,-26],[w/2,-6]],INK,7);box(g,w/2-17,-8,34,9,OCHRE);line(g,[[w/2,-32],[w/2+34,-22]],INK,5);disc(g,w/2+35,-21,5,5,RED,7);box(g,w/2-15,6,30,10,RED);gouge(g,10,4,w-20,14,0,8,'#7d869a',14)}
  else if(k==='pallet'){top(3,20,w-6,26,8,'#c98d4f','#8a5a34');for(let r=0;r<3;r++)for(let i=0;i<4-(r>1?1:0);i++){box(g,10+i*24+r*5,6-r*11,22,12,r%2?'#d2603c':RED);line(g,[[10+i*24+r*5,18-r*11],[32+i*24+r*5,18-r*11]],INK,1.8);gouge(g,11+i*24+r*5,7-r*11,20,9,0,2,'#8d2e1f',9)}}
  else if(k==='tools'){top(6,10,44,30,20,RED,'#8d2e1f');box(g,18,-16,20,6,INK);for(let i=0;i<3;i++)line(g,[[14,0+i*6],[42,0+i*6]],'#efd9b9',1.6);box(g,24,22,9,8,OCHRE)}
  else if(k==='boxes'){top(5,12,44,32,24,'#cda66f','#a9814c');line(g,[[27,-12],[27,42]],'#8a6a3a',5);top(56,18,42,26,16,'#cda66f','#a9814c');line(g,[[56,14],[98,14]],'#8a6a3a',4);gouge(g,8,-8,38,46,1.5,7,'#8a6a3a',12)}
  else if(k==='gdesk'){top(4,10,w-8,30,17,TEAL,'#2c5752');gouge(g,8,-4,w-16,24,0,8,'#2c5752',20);box(g,14,-2,26,16,PAPER);for(let i=0;i<3;i++)line(g,[[18,2+i*4],[35,2+i*4]],INK,1.3);disc(g,80,2,10,6,INK);line(g,[[80,2],[90,-16]],INK,3.500);disc(g,92,-17,8,5,OCHRE)}
  else if(k==='locker'){top(4,10,48,30,30,'#6f9992',TEAL);line(g,[[28,12],[28,38]],INK,2);for(const x of[11,33])for(let i=0;i<3;i++)line(g,[[x,17+i*4],[x+11,17+i*4]],INK,1.5)}
  else if(k==='weights'){top(12,16,32,28,10,'#8a5a34',INK);line(g,[[-4,-6],[60,-6]],INK,4.500);for(const x of[-2,8,46,56]){disc(g,x,-6,5,14,INK,9);gouge(g,x-4,-16,8,20,1.4,2,'#8a8676',9)}line(g,[[14,14],[14,-4]],INK,3.500);line(g,[[42,14],[42,-4]],INK,3.500)}
  else if(k==='bench'){top(4,18,w-8,18,10,'#c98d4f','#8a5a34');gouge(g,8,9,w-16,14,0,8,'#8a5a34',22)}
  else if(k==='lamp'){box(g,25,-92,6,128,INK);box(g,18,32,20,8,INK);box(g,14,-98,28,11,INK);box(g,18,-88,20,6,'#ffe2a0')}
  else if(k==='tree'){disc(g,28,40,22,7,'rgba(27,34,48,.35)');cut(g,[[22,40],[25,4],[32,4],[36,40]],'#6d4526',2);for(const[x,y,a]of[[10,-8,18],[44,-12,18],[28,-34,22],[16,-54,17],[40,-52,18],[28,-70,15]]){disc(g,x,y,a,a*.86,INK,10);disc(g,x-1,y-2,a-3.500,a*.86-3.500,'#5f7a48',10);gouge(g,x-a+4,y-a+4,a*2-8,a*2-9,-.8,8,'#b9c07e',8,2)}}
  else if(k==='tower'){for(const x of[4,48])line(g,[[x,44],[x+(x<20?6:-6),-46]],INK,6);line(g,[[6,40],[46,-6]],INK,3);line(g,[[50,40],[10,-6]],INK,3);top(-2,-26,60,22,20,'#c98d4f','#8a5a34');gouge(g,2,-44,52,18,0,7,'#8a5a34',18);box(g,4,-74,5,34,INK);box(g,47,-74,5,34,INK);cut(g,[[-8,-68],[28,-98],[64,-68]],RED,2);line(g,[[-8,-68],[28,-98],[64,-68],[-8,-68]],INK,3);gouge(g,8,-84,40,14,.5,7,'#e9a27f',10);disc(g,28,-50,9,9,INK);disc(g,28,-50,6.500,6.500,'#ffe2a0')}
  else if(k==='goal'){line(g,[[4,40],[4,-30],[52,-30],[52,40]],PAPER,5);line(g,[[4,40],[4,-30],[52,-30],[52,40]],INK,2)}
  c.up=up;return TH[q]=c}
/* ---- people ---- */
const MEN={};
/** who: {g guard, skin, hair 0-4, face 0-4, me}; dir 0 down 1 right 2 up 3 left; f 0-3 step, 4 at work */
function man(who,dir,f,fine=AS){const q=[who.g?'g':'i',who.skin,who.hair,who.face,who.me?1:0,dir,f,fine].join();if(MEN[q])return MEN[q];R0=rng(11+(who.hair||0)*7+(who.g?3:0)+dir);const c=mks(74,104,fine),g=c.getContext('2d');if(dir===3){g.translate(74,0);g.scale(-1,1)}g.translate(37,98);
  const side=dir===1||dir===3,back=dir===2,body=who.g?TEAL:OCHRE,dark=who.g?'#2c5752':'#a86c18',sk=SKIN[who.skin||0],st=[0,1,0,-1,0][f],bob=f===1||f===3?-1.500:0;
  // legs
  for(const s of[-1,1]){const o=st*s,x=side?o*8:s*8,l=side?0:Math.max(0,o)*-5;box(g,x-6,-20+bob,12,18+l,who.g?INK:dark,.8);box(g,x-7+(side?2:0),-6+l,14+(side?2:0),7,INK,.8)}
  g.translate(0,bob);
  // body: the colour first, a little beside its line
  const B=side?[[-12,-50],[11,-50],[14,-32],[14,-16],[-14,-16],[-14,-34]]:[[-17,-50],[17,-50],[21,-33],[18,-15],[-18,-15],[-21,-33]];cut(g,B.map(([x,y])=>[x+1.600,y+1.200]),body,.8);gouge(g,-15,-46,30,28,1.45,who.g?9:6,dark,13,2.200);
  const ring=(p,w=3)=>line(g,[...p,p[0]],INK,w);ring(B);
  if(who.g){if(!back){line(g,[[side?9:0,-48],[side?11:0,-17]],INK,2.200);for(let i=0;i<3;i++)disc(g,side?6:5,-42+i*9,2,2,'#ffe2a0',6)}box(g,side?-14:-19,-27,side?28:38,5,INK);if(!back)box(g,side?7:-3,-28,7,7,OCHRE)}
  else{for(let i=0;i<2;i++)box(g,side?-13:-19,-40+i*12,side?26:38,4,INK,.9);if(!side){box(g,-9,-33,18,9,PAPER,.8);const n=who.me?'031':'0'+(12+who.hair*17);word(g,n,-7,-31.500,5.500,INK,1.300)}}
  // arms
  const arm=(x,a,top)=>{const ex=x+a[0],ey=-34+a[1];line(g,[[x,-46],[x+(a[0]*.4)+(x<0?-2:2)*(side?0:1),-38+a[1]*.3],[ex,ey+6]],INK,11.500);line(g,[[x,-46],[x+(a[0]*.4)+(x<0?-2:2)*(side?0:1),-38+a[1]*.3],[ex,ey+6]],body,6.500);disc(g,ex,ey+8,4.800,4.500,INK,8);disc(g,ex,ey+8,3.200,3,sk,7)};
  if(f===4){if(side)arm(2,[20,2]);else{arm(-15,[7,back?-10:6]);arm(15,[-5,back?-10:6])}}else if(side)arm(0,[st*9,10]);else{arm(-19,[-2,8+st*3]);arm(19,[2,8-st*3])}
  // head
  const Hx=side?2:0,hw=side?14:15,hd=[[-hw,-76],[-hw+5,-82],[hw-5,-82],[hw,-76],[hw,-60],[hw-5,-51],[-hw+5,-51],[-hw,-60]].map(([x,y])=>[x+Hx,y]);cut(g,hd.map(([x,y])=>[x+1.200,y+.800]),sk,.6);
  if(!back){gouge(g,Hx+hw-9,-72,8,18,1.300,4,'#9a5f3a',9,1.800);if(side){line(g,[[13,-69],[20,-62],[14,-60]],INK,2.600);disc(g,9,-68,2,2.600,INK,6);line(g,[[4,-74],[13,-73]],INK,3);line(g,[[9,-55],[15,-56]],INK,2.200)}else{disc(g,-6.500,-67,2,2.700,INK,6);disc(g,6.500,-67,2,2.700,INK,6);line(g,[[-11,-73],[-3,-72]],INK,3);line(g,[[3,-72],[11,-73]],INK,3);line(g,[[1,-69],[3,-61],[-2,-60]],INK,2.200);line(g,[[-4,-55.500],[4,-55.500]],INK,2.200)}}
  ring(hd,2.800);
  const fa=who.face||0;if(!back&&fa){if(fa===1)box(g,side?6:-8,-60,side?12:16,4,INK);if(fa===2)cut(g,side?[[2,-58],[16,-58],[14,-46],[4,-46]]:[[-13,-59],[13,-59],[8,-45],[-8,-45]],INK);if(fa===3)cut(g,side?[[0,-60],[16,-60],[13,-40],[5,-38]]:[[-14,-61],[14,-61],[7,-39],[0,-35],[-7,-39]],'#f4ecd8');if(fa===3)ring(side?[[0,-60],[16,-60],[13,-40],[5,-38]]:[[-14,-61],[14,-61],[7,-39],[0,-35],[-7,-39]],2);if(fa===4){if(side){g.strokeStyle=INK;g.lineWidth=2;g.strokeRect(6,-71,8,7)}else{g.strokeStyle=INK;g.lineWidth=2;g.strokeRect(-11,-71,8,8);g.strokeRect(3,-71,8,8);line(g,[[-3,-67],[3,-67]],INK,2)}}}
  if(who.g){cut(g,[[-19,-77],[-15,-90],[17,-90],[20,-77]].map(([x,y])=>[x+Hx,y]),INK);if(!back)cut(g,side?[[4,-78],[24,-75],[22,-71],[4,-73]]:[[-15,-78],[15,-78],[11,-71],[-11,-71]],INK);box(g,-17+Hx,-81,35,4,OCHRE);gouge(g,-12+Hx,-89,26,7,0,4,'#5b667f',10);if(!back)disc(g,side?12:0,-85,3.500,3.500,'#ffe2a0',6)}
  else{const h=who.hair||0;if(who.me){cut(g,[[-17,-70],[-16,-86],[-4,-92],[10,-89],[17,-82],[17,-72],[11,-77],[2,-75],[-9,-78]].map(([x,y])=>[x+Hx,y]),INK);gouge(g,-13+Hx,-89,26,10,-.4,4,'#5b667f',10,1.800);if(back)box(g,-15,-80,30,20,INK);else if(side)cut(g,[[-14,-80],[-3,-80],[-5,-62],[-13,-60]],INK);/* the red scarf: this one is you */box(g,-15+Hx,-53,30,7,RED);line(g,[[-15+Hx,-53],[15+Hx,-53]],INK,1.800);line(g,[[-15+Hx,-46],[15+Hx,-46]],INK,1.800);if(!back)cut(g,[[4,-47],[13,-47],[14,-34],[7,-33]],RED)}
    else if(h===0){gouge(g,-11+Hx,-81,22,8,0,5,'#9a5f3a',7)}
    else if(h===1){cut(g,[[-16,-74],[-15,-87],[15,-87],[16,-74],[9,-79],[-9,-79]].map(([x,y])=>[x+Hx,y]),INK);if(back)box(g,-15,-80,30,18,INK)}
    else if(h===2){cut(g,[[-17,-75],[-14,-90],[14,-90],[17,-75]].map(([x,y])=>[x+Hx,y]),'#f4ecd8');line(g,[[-17+Hx,-75],[-14+Hx,-90],[14+Hx,-90],[17+Hx,-75],[-17+Hx,-75]],INK,2.600);gouge(g,-12+Hx,-88,24,11,1.500,6,'#9a8d6e',9)}
    else if(h===3){cut(g,[[-16,-72],[-17,-84],[0,-88],[17,-84],[16,-72],[0,-82]].map(([x,y])=>[x+Hx,y]),'#6d4526');line(g,[[-16+Hx,-72],[-17+Hx,-84],[Hx,-88],[17+Hx,-84],[16+Hx,-72]],INK,2.400);if(back)box(g,-15,-80,30,16,'#6d4526')}
    else{cut(g,[[-4,-82],[-5,-95],[6,-96],[7,-82]].map(([x,y])=>[x+Hx,y]),INK);if(back)box(g,-4,-82,9,22,INK)}}
  return MEN[q]=c}
/* ---- things in the hand ---- */
const IC={};
function icon(k,S=64){const q=k+S;if(IC[q])return IC[q];R0=rng(k.length*13+k.charCodeAt(0));const c=mkc(S,S),g=c.getContext('2d');g.scale(S/64,S/64);const b=(x,y,w,h,col)=>{box(g,x+1.300,y+1,w,h,col);line(g,[[x,y],[x+w,y],[x+w,y+h],[x,y+h],[x,y]],INK,2.600)};
  const spoon=sharp=>{line(g,[[18,50],[38,27]],INK,8);line(g,[[18,50],[38,27]],'#b9b49c',3.500);if(sharp){cut(g,[[33,29],[42,10],[56,8],[52,22],[39,33]],INK);cut(g,[[38,28],[44,14],[52,12],[49,21]],PAPER);line(g,[[14,55],[24,43]],RED,9)}else{disc(g,45,19,11,13,INK);disc(g,45,19,8,10,'#cfc9b2');gouge(g,40,10,10,18,.8,3,'#8a8676',8)}},file=()=>{line(g,[[14,52],[24,41]],INK,11);line(g,[[14,52],[24,41]],'#8a5a34',6.500);cut(g,[[21,39],[46,10],[54,10],[52,18],[28,46]],INK);gouge(g,26,14,24,26,.7,16,'#b9b49c',9,1.900)};
  if(k==='spoon')spoon();else if(k==='digger')spoon(1);else if(k==='file')file();
  else if(k==='pillow'){cut(g,[[8,20],[32,16],[56,20],[53,34],[56,48],[32,51],[8,48],[11,34]],PAPER,2);line(g,[[8,20],[32,16],[56,20],[53,34],[56,48],[32,51],[8,48],[11,34],[8,20]],INK,3);for(let i=0;i<4;i++)line(g,[[17+i*10,22],[17+i*10,46]],TEAL,2.400)}
  else if(k==='sheet'){b(10,18,44,30,PAPER);for(let i=0;i<3;i++)line(g,[[10,27+i*7],[54,27+i*7]],INK,2);gouge(g,12,19,40,26,0,8,TEAL,12,2)}
  else if(k==='card'){b(9,15,44,32,'#cda66f');line(g,[[31,15],[31,47]],'#8a6a3a',3);gouge(g,11,17,40,28,1.500,7,'#a9814c',12)}
  else if(k==='tape'){disc(g,32,32,22,21,INK,14);disc(g,32,32,18,17,OCHRE,14);disc(g,32,32,10,9.500,INK,10);disc(g,32,32,7,6.500,PAPER,10);cut(g,[[45,44],[58,50],[55,57],[40,50]],OCHRE);gouge(g,17,18,30,28,.5,6,'#a86c18',8)}
  else if(k==='hinge'){b(8,14,20,36,'#9a957f');b(36,14,20,36,'#9a957f');box(g,28,11,8,42,INK);for(const[x,y]of[[18,22],[18,42],[46,22],[46,42]])disc(g,x,y,3,3,INK,7)}
  else if(k==='wire'){g.strokeStyle=INK;g.lineWidth=3.500;for(const[x,y,r]of[[30,32,17],[34,33,16],[31,30,12]]){g.beginPath();g.ellipse(x,y,r,r*.9,.3,0,7);g.stroke()}line(g,[[46,40],[58,52],[54,57]],INK,3.500)}
  else if(k==='soap'){cut(g,[[10,26],[22,16],[50,18],[55,34],[44,47],[16,45]],'#9fc0b5',2);line(g,[[10,26],[22,16],[50,18],[55,34],[44,47],[16,45],[10,26]],INK,3);gouge(g,18,22,30,16,-.2,5,PAPER,12,2.400)}
  else if(k==='tea'){cut(g,[[14,52],[18,26],[46,26],[50,52]],'#7f8a50',2);line(g,[[14,52],[18,26],[46,26],[50,52],[14,52]],INK,3);cut(g,[[20,26],[14,12],[32,18],[50,12],[44,26]],PAPER);line(g,[[20,26],[14,12],[32,18],[50,12],[44,26]],INK,2.600);line(g,[[18,26],[46,26]],RED,4)}
  else if(k==='snips'){line(g,[[20,54],[34,30],[48,8]],INK,8);line(g,[[46,54],[32,30],[18,8]],INK,8);line(g,[[34,30],[47,9]],'#b9b49c',3.200);line(g,[[32,30],[19,9]],'#b9b49c',3.200);line(g,[[20,54],[28,40]],RED,5);line(g,[[46,54],[38,40]],RED,5);disc(g,33,31,4.500,4.500,OCHRE,8)}
  else if(k==='dummy'){b(14,28,36,28,TEAL);for(let i=0;i<2;i++)line(g,[[14,37+i*9],[50,37+i*9]],PAPER,2);disc(g,32,18,14,13,INK);disc(g,32,18,11.500,10.500,'#e6cf9c');gouge(g,22,8,20,18,.8,7,'#8a6a2c',8,1.800);line(g,[[25,17],[29,17]],INK,2.600);line(g,[[35,17],[39,17]],INK,2.600)}
  else if(k==='patch'){b(9,14,46,36,'#efd9b9');for(let r=0;r<3;r++)for(let i=0;i<2;i++)box(g,11+i*22+(r%2)*-0,16+r*11.500,20,9,RED);line(g,[[6,11],[17,20]],OCHRE,7);line(g,[[58,11],[47,20]],OCHRE,7)}
  else if(k==='brick'){b(10,22,44,22,RED);gouge(g,12,24,40,18,0,6,'#8d2e1f',13)}
  return IC[q]=c}
/* ---- the picture of the title and the cover ---- */
function poster(c,w,h,o={}){const g=c.getContext('2d'),P=h>w,u=Math.min(w/(P?10.5:16),h/(P?15:10));R0=rng(21);g.fillStyle='#22304a';g.fillRect(0,0,w,h);const base=h*(o.base||.78),mx=w*(o.moon?o.moon[0]:P?.78:.84),my=h*(o.moon?o.moon[1]:P?.33:.22);
  // sky: cut round the moon
  for(let r=u*1.400;r<Math.hypot(w,h);r+=u*.42){const n=Math.ceil(r/u*5);for(let i=0;i<n;i++){const a=i/n*6.283+R0()*.3,x=mx+Math.cos(a)*r,y=my+Math.sin(a)*r;if(x<-20||y<-20||x>w+20||y>base)continue;const L=u*(.22+R0()*.3),ca=-Math.sin(a),sa=Math.cos(a);g.fillStyle=R0()<.24?'#55698f':'#31425f';g.beginPath();g.moveTo(x-ca*L,y-sa*L);g.quadraticCurveTo(x-sa*u*.05,y+ca*u*.05,x+ca*L,y+sa*L);g.quadraticCurveTo(x+sa*u*.05,y-ca*u*.05,x-ca*L,y-sa*L);g.fill()}}
  disc(g,mx,my,u*1.150,u*1.150,PAPER,26);gouge(g,mx-u*.8,my-u*.8,u*1.600,u*1.600,.5,18,'#cdbd97',u*.36,u*.07);
  // the beam of the tower
  const tx=w*(P?.14:.09),ty=base-u*(o.tower||6.100);g.fillStyle='rgba(255,226,160,.20)';g.beginPath();g.moveTo(tx,ty);g.lineTo(w*(P?.98:.80),base);g.lineTo(w*(P?.44:.42),base);g.fill();g.fillStyle='rgba(255,226,160,.16)';g.beginPath();g.moveTo(tx,ty);g.lineTo(w*(P?.84:.72),base);g.lineTo(w*(P?.58:.50),base);g.fill();
  // wall
  const wt=base-u*3.100,bh=u*.34;g.fillStyle='#e3c6a0';g.fillRect(0,wt,w,base-wt);for(let r=0;r*bh<base-wt;r++)for(let i=-1;i*u*.9<w;i++){const x=i*u*.9+(r%2)*u*.45,q=R0(),lit=Math.abs(x-w*(P?.70:.61))<u*(1.200+r*.28);box(g,x+u*.03,wt+r*bh+u*.03,u*.84,bh-u*.06,lit?(q<.3?'#e07a4c':'#d2603c'):(q<.3?'#7c2c22':'#96372a'),u*.05);if(q<.6)gouge(g,x+u*.06,wt+r*bh+u*.05,u*.76,bh-u*.1,0,2,lit?'#f0ab80':'#5f2019',u*.3,u*.045)}
  box(g,-9,wt-u*.3,w+18,u*.36,INK,2);for(let i=0;i*u*.55<w;i++){g.strokeStyle=INK;g.lineWidth=u*.06;g.beginPath();g.ellipse(i*u*.55,wt-u*.5,u*.33,u*.25,0,0,7);g.stroke()}
  // the tower
  for(const s of[-1,1])line(g,[[tx+s*u*1.050,base],[tx+s*u*.62,ty+u*.6]],INK,u*.2);line(g,[[tx-u*.95,base-u*.8],[tx+u*.75,ty+u*2.800]],INK,u*.1);line(g,[[tx+u*.95,base-u*.8],[tx-u*.75,ty+u*2.800]],INK,u*.1);box(g,tx-u*1.050,ty+u*.35,u*2.100,u*.55,'#8a5a34');line(g,[[tx-u*1.050,ty+u*.35],[tx+u*1.050,ty+u*.35],[tx+u*1.050,ty+u*.9],[tx-u*1.050,ty+u*.9],[tx-u*1.050,ty+u*.35]],INK,u*.09);for(const s of[-1,1])box(g,tx+s*u*.85-u*.06,ty-u*.75,u*.12,u*1.200,INK);cut(g,[[tx-u*1.350,ty-u*.7],[tx,ty-u*1.550],[tx+u*1.350,ty-u*.7]],RED,2);line(g,[[tx-u*1.350,ty-u*.7],[tx,ty-u*1.550],[tx+u*1.350,ty-u*.7],[tx-u*1.350,ty-u*.7]],INK,u*.1);disc(g,tx,ty,u*.36,u*.36,INK);disc(g,tx,ty,u*.26,u*.26,'#ffe2a0');
  // ground and the chalk numbers
  g.fillStyle='#b9a47c';g.fillRect(0,base,w,h-base);gouge(g,0,base+u*.1,w,h-base,.03,Math.round(w*(h-base)/(u*u)*3.500),'#8f7c58',u*.6,u*.07);box(g,-9,base-u*.06,w+18,u*.14,INK,2);
  // the row that is counted, and the one who is not there
  const n=5,gap=u*(P?1.850:2.050),x0=w*(P?.52:.56)-gap*(n-1)/2,S=u*3.350/104,who=[{hair:1,face:2,skin:0},{hair:2,face:3,skin:0},null,{hair:3,face:4,skin:0},{hair:4,face:0,skin:1}];
  who.forEach((m,i)=>{const x=x0+i*gap,y=base+u*.95;word(g,String(i+1),x-u*.2,y+u*.22,u*.42,PAPER,1.500);if(m){disc(g,x+u*.1,y-u*.05,u*.85,u*.2,'rgba(27,34,48,.45)');g.save();g.imageSmoothingEnabled=true;g.drawImage(man(m,0,0,Math.max(1,Math.ceil(S*2)/2)),x-37*S,y-98*S,74*S,104*S);g.restore()}
    else{const k=S;/* the hole in the wall behind the empty place */const hy=base-u*.02;cut(g,[[x-u*.8,hy],[x-u*.94,hy-u*.8],[x-u*.6,hy-u*1.600],[x+u*.1,hy-u*1.850],[x+u*.72,hy-u*1.500],[x+u*.92,hy-u*.7],[x+u*.78,hy]],INK,3);for(let q=0;q<9;q++)box(g,x-u*.9+R0()*u*1.700,hy+R0()*u*.34,u*.28,u*.17,q%3?RED:'#e3c6a0',2);
      g.strokeStyle=PAPER;g.lineWidth=u*.085;g.setLineDash([u*.22,u*.15]);g.beginPath();[[-17,-50],[-21,-33],[-16,-2],[16,-2],[21,-33],[17,-50],[10,-51],[15,-60],[15,-76],[8,-86],[-8,-86],[-15,-76],[-15,-60],[-10,-51],[-17,-50]].forEach(([a,b],z)=>z?g.lineTo(x+a*k,y+b*k):g.moveTo(x+a*k,y+b*k));g.stroke();g.setLineDash([])}});
  // the light lies on the empty place
  g.globalCompositeOperation='multiply';const dk=g.createRadialGradient(x0+2*gap,base-u,u*1.500,x0+2*gap,base-u,u*(P?10:12));dk.addColorStop(0,'rgba(255,255,255,1)');dk.addColorStop(1,'#8f9bc0');g.fillStyle=dk;g.fillRect(0,0,w,h);g.fillStyle=g.createPattern(grain(),'repeat');g.fillRect(0,0,w,h);g.globalCompositeOperation='source-over'}
