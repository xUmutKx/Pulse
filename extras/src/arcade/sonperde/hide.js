/* Son Perde: the hide workshop. Every figure, plank, tile, icon and frame of the game is cut here out of dyed camel hide:
   thin, lit from behind, dark at the rim, with rows of small holes punched along the edge. */
const DYE={al:['#4a0c10','#b4281e','#f2743c'],civit:['#0f1c44','#2b4f9e','#6aa6e0'],zer:['#6a3c08','#d8921e','#ffd766'],yesil:['#12341c','#3d7d36','#a4cc5a'],mor:['#2c1040','#743a8c','#c98ad0'],
  kahve:['#2a1408','#77451f','#c48646'],ten:['#7a4a24','#d9a265','#fbdca0'],kara:['#0c0808','#2c201c','#5a463a'],toprak:['#3a1a0c','#9a4e26','#de9858'],gul:['#5a1c2c','#cc5a6c','#fbb0a4'],
  turk:['#0a3438','#1f8486','#7ad8c4'],kemik:['#6e5636','#d4b98a','#fbf0cc'],kor:['#380c04','#d0420c','#ffb43a'],is:['#0a0606','#1c1414','#40302a'],bakir:['#48200c','#b8642c','#f2ac6a'],
  altin:['#6a4208','#d8a02c','#ffee9a'],demir:['#1c242c','#66747e','#cfdadc'],zeytin:['#2a2c0c','#76782a','#c8c464'],su:['#0c2c44','#3484a8','#a0e0ea'],kul:['#2a2624','#7a706a','#c0b4a6'],gece:['#080c1c','#1c2648','#465a94']};
const H=(()=>{
const LINE='#170c08',HOLE='#fff2c8';
const mk=(w,h)=>{const c=document.createElement('canvas');c.width=Math.max(1,Math.ceil(w));c.height=Math.max(1,Math.ceil(h));return c};
/* hide: clouds of thick and thin, pores, a few old scratches */
let grain=null,weave=null;
function noise(n,cell,rs){const g=[];for(let i=0;i<cell*cell;i++)g.push(rs());const o=new Float32Array(n*n),k=cell/n;for(let y=0;y<n;y++)for(let x=0;x<n;x++){const fx=x*k,fy=y*k,x0=fx|0,y0=fy|0,a=smooth(fx-x0),b=smooth(fy-y0),q=(i,j)=>g[(j%cell)*cell+i%cell];o[y*n+x]=lerp(lerp(q(x0,y0),q(x0+1,y0),a),lerp(q(x0,y0+1),q(x0+1,y0+1),a),b)}return o}
function setup(){if(grain)return;const rs=Dice(77),n=256,a=noise(n,6,rs),b=noise(n,19,rs),d=noise(n,64,rs);grain=mk(n,n);const x=grain.getContext('2d'),im=x.createImageData(n,n);
  for(let i=0;i<n*n;i++){let v=a[i]*.5+b[i]*.32+d[i]*.18;v=206+(v-.5)*150+(rs()-.5)*16;im.data[i*4]=v+9;im.data[i*4+1]=v;im.data[i*4+2]=v-10;im.data[i*4+3]=255}x.putImageData(im,0,0);
  for(let i=0;i<420;i++){x.fillStyle=rs()<.6?'rgba(60,30,14,.20)':'rgba(255,240,210,.22)';x.fillRect(rs()*n,rs()*n,1+rs()*1.4,1+rs())}
  for(let i=0;i<16;i++){x.strokeStyle=rs()<.5?'rgba(50,24,10,.22)':'rgba(255,236,200,.26)';x.lineWidth=.6+rs();x.beginPath();let px=rs()*n,py=rs()*n;x.moveTo(px,py);x.quadraticCurveTo(px+rs()*30-15,py+rs()*30-15,px+rs()*70-35,py+rs()*70-35);x.stroke()}}
/* a closed or open soft line through points; a point with a third value 1 is a sharp corner */
function run(pts,closed=true,cx=null){const n=pts.length,out=[],seg=closed?n:n-1;if(cx)cx.moveTo(pts[0][0],pts[0][1]);
  for(let i=0;i<seg;i++){const p1=pts[i],p2=pts[(i+1)%n],p0=closed||i>0?pts[(i-1+n)%n]:p1,p3=closed||i<n-2?pts[(i+2)%n]:p2,k1=p1[2]?0:1/6,k2=p2[2]?0:1/6;
    const ax=p1[0]+(p2[0]-p0[0])*k1,ay=p1[1]+(p2[1]-p0[1])*k1,bx=p2[0]-(p3[0]-p1[0])*k2,by=p2[1]-(p3[1]-p1[1])*k2;if(cx)cx.bezierCurveTo(ax,ay,bx,by,p2[0],p2[1]);
    for(let s=0;s<6;s++){const q=s/6,r=1-q;out.push([r*r*r*p1[0]+3*r*r*q*ax+3*r*q*q*bx+q*q*q*p2[0],r*r*r*p1[1]+3*r*r*q*ay+3*r*q*q*by+q*q*q*p2[1]])}}
  if(!closed)out.push(pts[n-1].slice(0,2));if(cx&&closed)cx.closePath();return out}
const box=p=>{let a=1e9,b=1e9,c=-1e9,d=-1e9;for(const[x,y]of p){a=Math.min(a,x);b=Math.min(b,y);c=Math.max(c,x);d=Math.max(d,y)}return[a,b,c,d]};
const inside=(p,x,y)=>{let r=false;for(let i=0,j=p.length-1;i<p.length;j=i++)if(p[i][1]>y!==p[j][1]>y&&x<(p[j][0]-p[i][0])*(y-p[i][1])/(p[j][1]-p[i][1])+p[i][0])r=!r;return r};
const dye=d=>Array.isArray(d)?d:DYE[d]||DYE.kahve;
/* one cut of hide. o: line, holes (spacing), hr (hole size), in (distance from the rim), glow [x,y,r], flat, dark */
function cut(c,pts,d,o={}){setup();d=dye(d);c.beginPath();const pl=run(pts,true,c),[x0,y0,x1,y1]=box(pl),w=x1-x0,h=y1-y0,m=Math.max(w,h);
  const gx=o.glow?o.glow[0]:x0+w*.54,gy=o.glow?o.glow[1]:y0+h*.42,g=c.createRadialGradient(gx,gy,m*.04,gx,gy,o.glow?o.glow[2]:m*.66);g.addColorStop(0,d[2]);g.addColorStop(.5,d[1]);g.addColorStop(1,o.flat?d[1]:d[0]);c.fillStyle=g;c.fill();
  c.save();c.clip();c.globalCompositeOperation='multiply';c.fillStyle=c.createPattern(grain,'repeat');c.globalAlpha=o.tex??.85;c.save();c.translate((x0*7.3)%97,(y0*5.1)%89);const gs=o.gs||.5;c.scale(gs,gs);c.fillRect((x0-120)/gs,(y0-120)/gs,(w+240)/gs,(h+240)/gs);c.restore();
  c.globalAlpha=.34;c.strokeStyle=d[0];c.lineWidth=Math.min(9,m*.2);c.lineJoin='round';c.stroke();c.globalAlpha=1;c.globalCompositeOperation='source-over';if(o.draw)o.draw(c,pl);c.restore();
  if(o.line!==0){c.beginPath();run(pts,true,c);c.lineJoin='round';c.lineCap='round';c.lineWidth=o.line||1.7;c.strokeStyle=LINE;c.stroke()}
  if(o.holes)rim(c,pl,o.holes,o.hr||.62,o.in||2.6);return pl}
/* the row of holes that follows the rim */
function rim(c,pl,gap,r,d){let area=0;const n=pl.length;for(let i=0;i<n;i++){const a=pl[i],b=pl[(i+1)%n];area+=a[0]*b[1]-b[0]*a[1]}const s=area>0?1:-1;let acc=gap*.5;const done=[];
  for(let i=0;i<n;i++){const a=pl[i],b=pl[(i+1)%n],dx=b[0]-a[0],dy=b[1]-a[1],l=Math.hypot(dx,dy);if(!l)continue;while(acc<l){const x=a[0]+dx*acc/l-dy/l*d*s,y=a[1]+dy*acc/l+dx/l*d*s;acc+=gap;if(!inside(pl,x,y))continue;let ok=true;for(let j=0;j<n;j+=2){const q=pl[j];if((q[0]-x)**2+(q[1]-y)**2<(d*.72)**2){ok=false;break}}for(const q of done)if((q[0]-x)**2+(q[1]-y)**2<(gap*.7)**2){ok=false;break}if(ok){done.push([x,y]);dot(c,x,y,r)}}acc-=l}}
function dot(c,x,y,r,col){c.beginPath();c.arc(x,y,r+.45,0,TAU);c.fillStyle='rgba(20,8,4,.55)';c.fill();c.beginPath();c.arc(x,y,r,0,TAU);c.fillStyle=col||HOLE;c.fill()}
/* a slit: light through a knife cut */
function slit(c,pts,w=.9,col){c.lineCap='round';c.lineJoin='round';for(const[lw,st]of[[w+1.3,'rgba(20,8,4,.6)'],[w,col||HOLE]]){c.beginPath();run(pts,false,c);c.lineWidth=lw;c.strokeStyle=st;c.stroke()}}
function ink(c,pts,w=1.1,col=LINE,closed=false){c.beginPath();run(pts,closed,c);c.lineCap='round';c.lineJoin='round';c.lineWidth=w;c.strokeStyle=col;c.stroke()}
function stitch(c,pts,col='#f4e2b4',gap=2.6){const pl=run(pts,false);let acc=0;c.lineCap='round';for(let i=0;i<pl.length-1;i++){const a=pl[i],b=pl[i+1],l=Math.hypot(b[0]-a[0],b[1]-a[1]);while(acc<l){const x=lerp(a[0],b[0],acc/l),y=lerp(a[1],b[1],acc/l),nx=-(b[1]-a[1])/l,ny=(b[0]-a[0])/l;for(const[w,s]of[[1.5,LINE],[.8,col]]){c.lineWidth=w;c.strokeStyle=s;c.beginPath();c.moveTo(x-nx*1.7,y-ny*1.7);c.lineTo(x+nx*1.7+.6,y+ny*1.7);c.stroke()}acc+=gap}acc-=l}}
const disc=(x,y,rx,ry=rx,n=10,rot=0)=>Array.from({length:n},(_,i)=>{const a=i/n*TAU,cx=Math.cos(a)*rx,cy=Math.sin(a)*ry;return[x+cx*Math.cos(rot)-cy*Math.sin(rot),y+cx*Math.sin(rot)+cy*Math.cos(rot)]});
const rect=(x,y,w,h)=>[[x,y,1],[x+w,y,1],[x+w,y+h,1],[x,y+h,1]];
const mir=p=>p.map(q=>[-q[0],q[1],q[2]||0]).reverse();
const ball=(c,x,y,r,d,o)=>cut(c,disc(x,y,r,o&&o.ry||r),d,o);
/* the old ornaments, punched as light or laid as a second dye */
const MOT={
 lale(c,x,y,s,col){c.save();c.translate(x,y);c.scale(s,s);for(const q of[[[0,-5],[1.6,-1.5],[0,2],[-1.6,-1.5]],[[2.2,-4.6],[3.4,-.5],[.8,2.6],[1.8,-1]],[[-2.2,-4.6],[-1.8,-1],[-.8,2.6],[-3.4,-.5]]]){c.beginPath();run(q,true,c);c.fillStyle=col||HOLE;c.fill()}ink(c,[[0,2.6],[.3,5],[0,7]],.7,col||HOLE);ink(c,[[0,6],[2.6,4.6],[3.4,2.8]],.6,col||HOLE);c.restore()},
 rozet(c,x,y,s,col,n=8){c.save();c.translate(x,y);c.scale(s,s);for(let i=0;i<n;i++){c.save();c.rotate(i/n*TAU);c.beginPath();run([[0,-1.6],[1.1,-3.4],[0,-5],[-1.1,-3.4]],true,c);c.fillStyle=col||HOLE;c.fill();c.restore()}c.beginPath();c.arc(0,0,.95,0,TAU);c.fillStyle=col||HOLE;c.fill();c.restore()},
 benek(c,x,y,s,col){for(const[a,b]of[[0,-2.6],[-2.6,1.6],[2.6,1.6]]){c.beginPath();c.arc(x+a*s,y+b*s,1.7*s,0,TAU);c.arc(x+a*s,y+(b-.5)*s,.9*s,0,TAU,true);c.fillStyle=col||HOLE;c.fill()}},
 dal(c,x,y,s,col){c.save();c.translate(x,y);c.scale(s,s);ink(c,[[-7,3],[-3,-1],[2,1],[7,-3]],.8,col||HOLE);for(const[a,b,r]of[[-4,-2,.6],[-1,2,-2.4],[3,-1.6,.4],[5.6,1,-2.2]]){c.save();c.translate(a,b);c.rotate(r);c.beginPath();run([[0,0],[1.1,-1.6],[0,-3.4],[-1.1,-1.6]],true,c);c.fillStyle=col||HOLE;c.fill();c.restore()}c.restore()},
 yildiz(c,x,y,s,col,n=8){c.beginPath();for(let i=0;i<n*2;i++){const a=i/(n*2)*TAU-TAU/4,r=(i%2?2.1:4.6)*s;c[i?'lineTo':'moveTo'](x+Math.cos(a)*r,y+Math.sin(a)*r)}c.closePath();c.fillStyle=col||HOLE;c.fill()},
 goz(c,x,y,s){for(const[r,k]of[[4,'#173a8a'],[2.9,'#f6f0dc'],[1.9,'#5ab0dc'],[.9,'#0c0a10']]){c.beginPath();c.arc(x,y,r*s,0,TAU);c.fillStyle=k;c.fill()}},
 hilal(c,x,y,s,col){c.beginPath();c.arc(x,y,3.6*s,.5,TAU-.5);c.arc(x+1.6*s,y,2.6*s,TAU-.75,.75,true);c.closePath();c.fillStyle=col||HOLE;c.fill()}};
/* fills laid inside a cut (use as o.draw) */
const FILL={cizgi:(col,gap=4,w=1.4,rot=0)=>(c,pl)=>{const[a,b,x,y]=box(pl),m=Math.hypot(x-a,y-b);c.save();c.translate((a+x)/2,(b+y)/2);c.rotate(rot);c.fillStyle=col;c.globalAlpha=.8;for(let i=-m;i<m;i+=gap)c.fillRect(i,-m,w,m*2);c.restore()},
 pul:(col,s=4)=>(c,pl)=>{const[a,b,x,y]=box(pl);c.strokeStyle=col;c.lineWidth=.9;c.globalAlpha=.75;for(let j=0,q=b;q<y+s;q+=s*.8,j++)for(let i=a-(j%2?s/2:0);i<x+s;i+=s){c.beginPath();c.arc(i,q,s*.55,0,Math.PI);c.stroke()}},
 kafes:(col,s=5)=>(c,pl)=>{const[a,b,x,y]=box(pl);c.strokeStyle=col;c.lineWidth=.9;c.globalAlpha=.7;c.beginPath();const m=x-a+y-b;for(let i=-m;i<m;i+=s){c.moveTo(a+i,b);c.lineTo(a+i+m,b+m);c.moveTo(a+i,b);c.lineTo(a+i-m,b+m)}c.stroke()},
 mot:(name,s,gx,gy,col)=>(c,pl)=>{const[a,b,x,y]=box(pl);for(let j=0,q=b+gy*.5;q<y;q+=gy,j++)for(let i=a+gx*(j%2?0:.5);i<x+gx;i+=gx)MOT[name](c,i,q,s,col)},
 dalga:(col,s=5)=>(c,pl)=>{const[a,b,x,y]=box(pl);c.strokeStyle=col;c.lineWidth=.9;c.globalAlpha=.8;for(let q=b;q<y+s;q+=s){c.beginPath();for(let i=a-s;i<x+s;i+=s){c.moveTo(i,q);c.quadraticCurveTo(i+s*.25,q-s*.6,i+s*.5,q);c.quadraticCurveTo(i+s*.75,q+s*.3,i+s,q)}c.stroke()}},
 cok:(...f)=>(c,pl)=>{for(const g of f){c.save();g(c,pl);c.restore()}}};
/* the atlas: pieces are drawn once, two or three dots a unit, and packed on shelves */
function Atlas(size=2048,scale=2){const pages=[],spr={};let cur=null;const add=()=>{cur={cv:mk(size,size),x:2,y:2,h:0};cur.cx=cur.cv.getContext('2d',{willReadFrequently:false});pages.push(cur)};
  const A={size,scale,pages,spr,put(name,x0,y0,w,h,draw,k=1){if(!cur)add();const s=scale*k,W=Math.ceil(w*s)+2,Hh=Math.ceil(h*s)+2;if(cur.x+W>size-2){cur.x=2;cur.y+=cur.h+2;cur.h=0}if(cur.y+Hh>size-2)add();const c=cur.cx;c.save();c.beginPath();c.rect(cur.x,cur.y,W,Hh);c.clip();c.translate(cur.x+1,cur.y+1);c.scale(s,s);c.translate(-x0,-y0);draw(c);c.restore();
    const q=spr[name]={n:name,p:pages.length-1,x:cur.x,y:cur.y,W,Hh,u0:(cur.x+.5)/size,v0:(cur.y+.5)/size,u1:(cur.x+W-.5)/size,v1:(cur.y+Hh-.5)/size,x0:x0-.5/s,y0:y0-.5/s,w:w+1/s,h:h+1/s};cur.x+=W+2;cur.h=Math.max(cur.h,Hh);return q},
    image(name){const q=spr[name];if(!q)return null;const o=mk(q.W-2,q.Hh-2);o.getContext('2d').drawImage(pages[q.p].cv,q.x+1,q.y+1,q.W-2,q.Hh-2,0,0,q.W-2,q.Hh-2);return o}};return A}
const pattern=c=>{setup();return c.createPattern(grain,'repeat')};
return{cut,rim,dot,slit,ink,stitch,run,disc,rect,mir,ball,box,inside,MOT,FILL,Atlas,mk,LINE,HOLE,noise,pattern,setup,get grain(){setup();return grain}}})();
