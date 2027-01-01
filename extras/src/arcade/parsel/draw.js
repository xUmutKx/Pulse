/* Draws the city, and the same city as its planner's sheet. One step on a plot is 16 across and 8 down. */
const Draw=(()=>{const{I,D4}=Sim;let N=Sim.N;const cv=document.getElementById('cv'),c=cv.getContext('2d',{alpha:false}),cam={x:0,y:0,s:3};let W=0,H=0,dpr=1,A=null,B=null,GD=null,GW=null,night=0,glow=null,stale=true,smokeT=0;
const load=s=>new Promise((ok,no)=>{const i=new Image();i.onload=()=>ok(i);i.onerror=no;i.src=s}),canvas=(w,h)=>{const e=document.createElement('canvas');e.width=w;e.height=h;return e};
const wx=(x,y)=>(x-y)*16,wy=(x,y)=>(x+y)*8;let OX=N*16;
/** A city of another size came in: the ground picture is made anew. */
const fit=()=>{if(N===Sim.N&&GD)return;N=Sim.N;OX=N*16;if(GD){GD.width=N*32;GD.height=N*16+24}stale=true};
async function init(){[A,B]=await Promise.all([load('city.png'),load('night.png')]);GD=canvas(N*32,N*16+24);GW=GD.getContext('2d');glow=canvas(64,40);const g=glow.getContext('2d');g.scale(1,.55);const r=g.createRadialGradient(32,34,2,32,34,32);r.addColorStop(0,'rgba(255,206,120,.75)');r.addColorStop(.5,'rgba(255,180,90,.24)');r.addColorStop(1,'rgba(255,170,80,0)');g.fillStyle=r;g.fillRect(0,0,64,72);size()}
function size(){dpr=Math.min(3,window.devicePixelRatio||1);W=cv.width=Math.round(innerWidth*dpr);H=cv.height=Math.round(innerHeight*dpr);stale=true;sheetKey=''}
/** A picture with the upper corner of its plot at X, Y (in the city's own points). */
function spr(g,name,X,Y,a=1){const q=AT[name];if(!q)return;const x=X-16*q[4],y=Y+16*q[4]-q[3];if(night<1){g.globalAlpha=a;g.drawImage(A,q[0],q[1],q[2],q[3],x,y,q[2],q[3])}if(night>0){g.globalAlpha=a*night;g.drawImage(B,q[0],q[1],q[2],q[3],x,y,q[2],q[3])}g.globalAlpha=1}
function plugin(g,d,k,X,Y,a=1){const f=d.frames[k%d.frames.length],x=X-16*d.s-f.hx,y=Y+8*d.s-f.hy;g.globalAlpha=a;g.drawImage(f.im,f.x,f.y,f.w,f.h,x,y,f.w,f.h);if(night>0){g.globalAlpha=a*night;g.drawImage(Plug.dim(f),x,y)}g.globalAlpha=1}
// ---- the ground, kept as one picture and mended plot by plot
const hs=(x,y)=>{let n=Math.imul(x,374761393)+Math.imul(y,668265263)|0;n=Math.imul(n^n>>>13,1274126177);return(n^n>>>16)>>>0},put=(name,x,y)=>{const q=AT[name];GW.drawImage(A,q[0],q[1],q[2],q[3],wx(x,y)+OX-16,wy(x,y)+8+16-q[3],q[2],q[3])};
const wet=(x,y)=>Sim.on(x,y)&&Sim.G.ter[I(x,y)]===1,rd=(x,y)=>Sim.kind(x,y)===1;
const mask=(x,y)=>{let m=0;D4.forEach(([a,b],i)=>{if(rd(x+a,y+b))m|=1<<i});if(x===0&&y===Sim.G.gate)m|=8;return m};
function tile(x,y){const G=Sim.G,i=I(x,y),h=hs(x,y),T=G.ter[i];if(T===1){let deep=0;for(const[a,b]of[[2,0],[-2,0],[0,2],[0,-2],[1,1],[-1,-1]])if(wet(x+a,y+b)||!Sim.on(x+a,y+b))deep++;put('water'+(deep>5?2:deep>3?1:0)+h%2,x,y);const p=Sim.on(x-1,y)&&!wet(x-1,y),q=Sim.on(x,y-1)&&!wet(x,y-1);if(p||q)put(p&&q?'bankxy':p?'bankx':'banky',x,y)}else if(T===2)put('sand'+h%2,x,y);else{const n=Math.sin(x*.31+G.seed)+Math.sin(y*.27+x*.12+G.seed*.7);put('grass'+(n>.7?2:n<-.5?1:0)+h%4,x,y);const e=Math.min(x,y,N-1-x,N-1-y);if(!G.kind[i]&&!G.tree[i]&&e<N*.2&&Math.sin(x*.5+G.seed)*Math.sin(y*.43+G.seed*.3)>.15&&Sim.near[i]>2)put('field'+((x/3|0)+(y/4|0))%3,x,y)}
  if(G.kind[i]===1)put((T===1?'bridge':'road')+mask(x,y),x,y);else if(G.kind[i]===2)put('zone'+Sim.ZK[G.z[i]],x,y)}
function ground(){GW.clearRect(0,0,GD.width,GD.height);for(let d=0;d<2*N-1;d++)for(let x=Math.max(0,d-N+1);x<=Math.min(N-1,d);x++)tile(x,d-x);stale=false}
// ---- what moves
const cars=[],burn=[],VX=[1,0,-1,0],VY=[0,1,0,-1];
/** A city that is opened is awake already. */
const fill=()=>{for(let q=0;q<400;q++)traffic(.05)};
/** Little people on the pavements: as many as the town is big, drawn after the plots. */
const folk=[],FC=['#c8322b','#2c6f9c','#e6c766','#4f8a55','#f0ece0','#7a4a9a'];
function walkers(t){const want=Math.min(160,(Sim.S.pop||0)/12)|0;while(folk.length<want){for(let q=0;q<20;q++){const a=Math.random()*N|0,b=Math.random()*N|0;if(rd(a,b)){folk.push({x:a,y:b,d:Math.random()*4|0,f:Math.random(),s:Math.random()<.5?.2:.8,c:FC[Math.random()*6|0],v:.15+Math.random()*.15});break}}if(folk.length<want&&Math.random()<.9)break}folk.length=Math.min(folk.length,want);
  for(const p of folk){p.f+=p.v/60;if(p.f>=1){p.f=0;p.x+=VX[p.d];p.y+=VY[p.d];const o=[0,1,2,3].filter(k=>k!==(p.d+2)%4&&rd(p.x+VX[k],p.y+VY[k]));if(!rd(p.x,p.y)){p.x-=VX[p.d];p.y-=VY[p.d];p.d=(p.d+2)%4}else if(o.length)p.d=o[Math.random()*o.length|0]}
    const ax=p.x+VX[p.d]*p.f+(p.d%2?p.s:0)-.5+(p.d%2?0:0),ay=p.y+VY[p.d]*p.f+(p.d%2?0:p.s)-.5,X=wx(ax+.5,ay+.5),Y=wy(ax+.5,ay+.5)+8,bob=Math.sin(t*9+p.x*3+p.y)*.5;c.fillStyle='#2a2430';c.fillRect(X-1,Y-1+bob,2,1.5);c.fillStyle=p.c;c.fillRect(X-1,Y-4+bob,2,3);c.fillStyle='#e8c09a';c.fillRect(X-.8,Y-5.6+bob,1.6,1.6)}}
function traffic(dt){const want=Math.min(130,(Sim.S.pop||0)/8+(Sim.S.pop>10?2:0))|0;if(cars.length<want&&Math.random()<dt*9){const x=0,y=Sim.G.gate;if(Math.random()<.4||cars.length<2)cars.push(mk(x,y,0));else for(let q=0;q<30;q++){const a=Math.random()*N|0,b=Math.random()*N|0;if(rd(a,b)){const d=[0,1,2,3].find(k=>rd(a+VX[k],b+VY[k]));if(d!=null)cars.push(mk(a,b,d));break}}}while(cars.length>want+3)cars.pop();
  for(let k=cars.length-1;k>=0;k--){const v=cars[k];v.f+=dt*v.v;if(v.f>=1){v.f-=1;v.x+=VX[v.d];v.y+=VY[v.d];if(!rd(v.x,v.y)){cars.splice(k,1);continue}const o=[];for(let d=0;d<4;d++)if(d!==(v.d+2)%4&&rd(v.x+VX[d],v.y+VY[d]))o.push(d,...(d===v.d?[d]:[]));if(o.length)v.d=o[Math.random()*o.length|0];else if(rd(v.x+VX[(v.d+2)%4],v.y+VY[(v.d+2)%4]))v.d=(v.d+2)%4;else cars.splice(k,1)}}}
const mk=(x,y,d)=>({x,y,d,f:0,v:1+Math.random()*.7,k:Math.random()<.07?'bus_':Math.random()<.15?'van_':'car'+(Math.random()*6|0)+'_'});
function car(g,v){const f=v.f,ax=VX[v.d]*f,ay=VY[v.d]*f,l=.16,px=v.x+ax-VY[v.d]*l,py=v.y+ay+VX[v.d]*l;spr(g,v.k+v.d,Math.round(wx(px,py)),Math.round(wy(px,py)))}
function smoke(g,X,Y,t,n,dark){for(let k=0;k<n;k++){const a=((t*.22+k/n)%1),r=2+a*5|0;g.globalAlpha=(1-a)*(dark?.5:.4);g.fillStyle=dark?(night>.5?'#3a3f5c':'#8d8a86'):(night>.5?'#5c648c':'#efece6');const x=X+a*a*14+Math.sin(k*9+t)*1.5|0,y=Y-a*24|0;g.fillRect(x-r,y-r+1,2*r,2*r-2);g.fillRect(x-r+1,y-r,2*r-2,2*r)}g.globalAlpha=1}
// ---- the view
const toW=(X,Y)=>[(X*dpr-W/2)/cam.s+cam.x,(Y*dpr-H/2)/cam.s+cam.y],toT=(X,Y)=>{const[a,b]=toW(X,Y);return[Math.floor((a/16+b/8)/2),Math.floor((b/8-a/16)/2)]},toP=(x,y)=>[((wx(x,y)-cam.x)*cam.s+W/2)/dpr,((wy(x,y)-cam.y)*cam.s+H/2)/dpr];
function look(x,y,s){cam.x=wx(x,y);cam.y=wy(x,y);if(s)cam.s=s*dpr;hold()}
function hold(){cam.s=Math.max(.75*dpr,Math.min(7*dpr,cam.s));cam.x=Math.max(-OX,Math.min(OX,cam.x));cam.y=Math.max(0,Math.min(N*16,cam.y))}
const view=g=>{g.setTransform(cam.s,0,0,cam.s,Math.round(W/2-cam.x*cam.s),Math.round(H/2-cam.y*cam.s));g.imageSmoothingEnabled=false};
/** Each plot in sight from the back to the front. */
function each(f,pad=5){const[x0,y0]=toW(0,0),[x1,y1]=toW(innerWidth,innerHeight),d0=Math.max(0,Math.floor(y0/8)-2),d1=Math.min(2*N-2,Math.ceil(y1/8)+pad*3);for(let d=d0;d<=d1;d++){const a=Math.max(0,d-N+1,Math.ceil((d+x0/16)/2)-2),b=Math.min(N-1,d,Math.floor((d+x1/16)/2)+2);for(let x=a;x<=b;x++)f(x,d-x)}}
const lamp=(x,y)=>(x*3+y*5)%4===0&&[5,10].includes(mask(x,y));
function city(t,G=Sim.G){fit();if(stale)ground();c.setTransform(1,0,0,1,0,0);c.fillStyle=night>.02?mixc('#9fb7a0','#3a4568',night):'#9fb7a0';c.fillRect(0,0,W,H);view(c);c.drawImage(GD,-OX,-8);if(night>0){c.globalCompositeOperation='multiply';c.fillStyle=mixc('#ffffff','#717fb4',night);c.fillRect(-OX-9,-20,GD.width+18,GD.height+30);c.globalCompositeOperation='source-over'}
  const by=new Map();for(const v of cars){const k=I(v.f>.5?v.x+VX[v.d]:v.x,v.f>.5?v.y+VY[v.d]:v.y);by.has(k)?by.get(k).push(v):by.set(k,[v])}
  if(night>.25){c.globalCompositeOperation='lighter';c.globalAlpha=night*.8;each((x,y)=>{if(rd(x,y)&&lamp(x,y))c.drawImage(glow,wx(x,y)-34,wy(x,y)-10)});c.globalAlpha=1;c.globalCompositeOperation='source-over'}
  const warn=[];each((x,y)=>{const i=I(x,y),X=wx(x,y),Y=wy(x,y),k=G.kind[i];if(G.ter[i]===1&&!k){const h=hs(x,y);if(h%5===0){const p=Math.sin(t*1.3+h%17);if(p>.1)spr(c,'glint'+h%3,X+(p*3|0),Y,Math.min(.8,p))}}
    if(k===1){if(lamp(x,y))spr(c,'lamp',X,Y)}else if(k===3){const b=G.list[G.b[i]];if(b&&b.x===x&&b.y+b.n-1===y)thing(b,t,warn)}else if(k===0&&G.tree[i])spr(c,'tree'+(G.tree[i]-1),X,Y);const l=by.get(i);if(l)for(const v of l)car(c,v)});
  for(let k=burn.length-1;k>=0;k--){const f=burn[k];f.t-=1/60;if(f.t<=0){burn.splice(k,1);continue}const X=wx(f.x,f.y),Y=wy(f.x,f.y)+8*f.n;smoke(c,X,Y-6,t+k,6,1);if(f.t>6){c.globalCompositeOperation='lighter';c.globalAlpha=.5+.3*Math.sin(t*20+k);c.drawImage(glow,X-34,Y-24);c.globalAlpha=1;c.globalCompositeOperation='source-over'}}
  walkers(t);
  const blink=t%1.6<1.1;if(blink)for(const[b,w]of warn)sign(wx(b.x,b.y),wy(b.x,b.y)+8*b.n-tall(b)-4,w)}
const tall=b=>{const q=AT[pic(b)];return q?q[3]-8*b.n:20};
const pic=b=>b.z?b.z+b.lv+b.v:b.t==='wind'?'wind0':THING[b.t]?THING[b.t].pic:'';
function thing(b,t,warn){const X=wx(b.x,b.y),Y=wy(b.x,b.y);if(b.st>0&&b.z){spr(c,'build'+b.n,X,Y);return}if(b.p){const d=Plug.get(b.t);if(d)plugin(c,d,b.f||0,X,Y);return}if(b.t==='wind'){spr(c,'wind'+((t*7+b.id*1.7|0)%4),X,Y);return}spr(c,pic(b),X,Y);
  if(b.t==='coal'){smoke(c,X-2,Y-54,t,5,1);smoke(c,X+6,Y-50,t+1.3,5,1);smoke(c,X+16,Y-16,t+.6,4,0)}else if(b.z==='i'&&b.lv===2&&b.v===0&&b.pw)smoke(c,X-15,Y-38,t+b.id,4,1);
  if(b.z&&!b.st&&warn){if(!b.pw)warn.push([b,0]);else if(!b.wt&&b.lv>1)warn.push([b,1])}}
function sign(X,Y,k){const r=Math.max(5,15*dpr/cam.s);c.fillStyle='#fbf9f0';c.strokeStyle='#c8322b';c.lineWidth=r*.24;c.beginPath();c.arc(X,Y,r,0,7);c.fill();c.stroke();c.fillStyle=k?'#2c6f9c':'#c8322b';c.beginPath();const P=k?[[0,-.62],[.42,.1],[.3,.5],[0,.62],[-.3,.5],[-.42,.1]]:[[.12,-.7],[-.45,.14],[-.04,.14],[-.14,.7],[.45,-.14],[.04,-.14]];P.forEach((p,i)=>c[i?'lineTo':'moveTo'](X+p[0]*r,Y+p[1]*r));c.fill()}
const hx=s=>[1,3,5].map(i=>parseInt(s.slice(i,i+2),16)),mixc=(a,b,t)=>{const p=hx(a),q=hx(b);return'rgb('+p.map((v,i)=>v+(q[i]-v)*t|0)+')'};
// ---- the planner's sheet: 1 zoning, 2 land value, 3 power, 4 water, 5 air
let sc=null,sheetKey='';const INK='#2a2f78',PAPER='#e6e9f3';
const dia=(g,x,y,n=1)=>{const X=wx(x,y),Y=wy(x,y);g.beginPath();g.moveTo(X,Y);g.lineTo(X+16*n,Y+8*n);g.lineTo(X,Y+16*n);g.lineTo(X-16*n,Y+8*n);g.closePath()};
function sheet(mode,key=''){const k=[mode,cam.x,cam.y,cam.s,W,H,key].join();if(k!==sheetKey){sheetKey=k;if(!sc||sc.width!==W||sc.height!==H)sc=canvas(W,H);plan(sc.getContext('2d'),mode)}c.setTransform(1,0,0,1,0,0);c.drawImage(sc,0,0)}
function plan(g,mode){const G=Sim.G,lw=dpr/cam.s,S=Sim;g.setTransform(1,0,0,1,0,0);g.fillStyle=PAPER;g.fillRect(0,0,W,H);view(g);g.lineJoin='round';g.lineWidth=lw;
  // the squared paper under everything
  g.strokeStyle='rgba(42,47,120,.13)';g.beginPath();for(let i=0;i<=N;i++){g.moveTo(wx(i,0),wy(i,0));g.lineTo(wx(i,N),wy(i,N));g.moveTo(wx(0,i),wy(0,i));g.lineTo(wx(N,i),wy(N,i))}g.stroke();g.strokeStyle=INK;g.lineWidth=2*lw;dia(g,0,0,N);g.stroke();g.lineWidth=lw;
  const heat=(v,a,b)=>{g.globalAlpha=Math.min(.85,.12+v*.75);g.fillStyle=mixc(a,b,v);g.fill();g.globalAlpha=1};
  each((x,y)=>{const i=I(x,y),T=G.ter[i],q=G.kind[i];if(T===1){dia(g,x,y);g.fillStyle='#bcd3ea';g.fill();g.strokeStyle='rgba(60,110,170,.5)';g.beginPath();const X=wx(x,y),Y=wy(x,y);g.moveTo(X-8,Y+8);g.lineTo(X,Y+6);g.lineTo(X+8,Y+8);g.stroke()}
    if(q===1){dia(g,x,y);g.fillStyle='#fdfdfb';g.fill();const X=wx(x,y),Y=wy(x,y);g.strokeStyle=INK;g.lineWidth=1.4*lw;g.beginPath();const e=[[X,Y,X+16,Y+8],[X+16,Y+8,X,Y+16],[X,Y+16,X-16,Y+8],[X-16,Y+8,X,Y]],m=mask(x,y),o=[1,2,4,8];for(let k=0;k<4;k++)if(!(m&o[k])){g.moveTo(e[k][0],e[k][1]);g.lineTo(e[k][2],e[k][3])}g.stroke();g.lineWidth=lw}
    else{const z=S.ZK[G.z[i]];if(mode===1){if(z&&(q===2||q===3)){dia(g,x,y);g.fillStyle=ZONE[z].col;g.globalAlpha=q===2?.55:.8;g.fill();g.globalAlpha=1;g.strokeStyle=ZONE[z].ink;g.stroke();if(q===2){const X=wx(x,y),Y=wy(x,y);g.globalAlpha=.55;g.beginPath();for(let k=1;k<4;k++){g.moveTo(X-16+k*4,Y+8-k*2);g.lineTo(X+k*4,Y+16-k*2)}g.stroke();g.globalAlpha=1}}}
      else if(T!==1){dia(g,x,y);if(mode===2)heat(S.val[i]/100,'#e8c9c0','#2f8f5b');else if(mode===5){const v=Math.min(1,Math.max(0,S.dirt[i])/30);if(v>.02)heat(v,'#e5d9b8','#7a4a1e')}else if(mode===8){const c=S.care,v=(c.fire[i]+c.police[i]+c.health[i]+c.edu[i])/4;if(v>.02)heat(v,'#e6e9f3','#7a3fa0')}else if(S.near[i]<=1||q>1){const b=S.at(i),key=NETK[mode],ok=b?(b.z?b[key]!==0:1):1;g.globalAlpha=.5;g.fillStyle=ok?NETC[mode]:'#d8453a';g.fill();g.globalAlpha=1}}
      if(q===0&&G.tree[i]&&mode===1){const X=wx(x,y),Y=wy(x,y)+8;g.strokeStyle='#4d8a55';for(const[a,b]of[[-5,0],[4,-2],[1,3]]){g.beginPath();g.arc(X+a,Y+b,2.4,0,7);g.stroke()}}}
    // buildings stand up as drawn boxes
    if(q===3){const b=G.list[G.b[i]];if(b&&b.x===x&&b.y+b.n-1===y)box(g,b,mode,lw)}},3)}
const NETK={3:'pw',4:'wt',6:'sw',7:'gs'},NETC={3:'#f0c544',4:'#62a9dc',6:'#8a6a4a',7:'#4fb08a'};
function box(g,b,mode,lw){const n=b.n,d=b.z?null:Sim.info(b),h=b.st&&b.z?3:b.z?(b.z==='i'?[0,7,16][b.lv]:[0,8,24,n>1?62:40][b.lv]):d&&(d.g==='pk'||d.nice&&!d.pw)?2:14,m=.14*n,P=(u,v,z)=>[wx(b.x+u,b.y+v),wy(b.x+u,b.y+v)-z],a=m,e=n-m,q=(l,f)=>{g.beginPath();l.forEach((p,i)=>g[i?'lineTo':'moveTo'](p[0],p[1]));g.closePath();g.fillStyle=f;g.fill();g.stroke()};let col=b.z?ZONE[b.z].col:d&&d.pw?'#f0c544':d&&d.wt?'#62a9dc':d&&d.sw?'#8a6a4a':d&&d.gs?'#4fb08a':d&&d.care?'#9a6ac0':'#7fb784';if(mode>1){const k=NETK[mode];col=k&&b.z&&b[k]===0?'#e06a5f':d&&k&&d[k]||mode===8&&d&&d.care?col:'#f4f5fa'}g.strokeStyle=INK;g.lineWidth=1.2*lw;
  q([P(a,e,0),P(e,e,0),P(e,e,h),P(a,e,h)],mixc(col,'#ffffff',.35));q([P(e,e,0),P(e,a,0),P(e,a,h),P(e,e,h)],mixc(col,'#ffffff',.08));q([P(a,a,h),P(e,a,h),P(e,e,h),P(a,e,h)],mixc(col,'#ffffff',.62));if(h>14&&b.z){g.globalAlpha=.45;g.beginPath();for(let z=6;z<h-1;z+=6){const A=P(a,e,z),B=P(e,e,z),C=P(e,a,z);g.moveTo(A[0],A[1]);g.lineTo(B[0],B[1]);g.lineTo(C[0],C[1])}g.stroke();g.globalAlpha=1}g.lineWidth=lw}
/** What the hand is about to do: plots [x,y,ok], a thing to stand there, and how far it reaches. */
function ghost(l,d,f,o,bad){if(!l.length&&!o)return;view(c);const lw=dpr/cam.s;for(const[x,y,k]of l){dia(c,x,y);c.fillStyle=k?'rgba(255,255,255,.42)':'rgba(214,52,42,.42)';c.fill();c.strokeStyle=k?INK:'#c8322b';c.lineWidth=1.3*lw;c.stroke()}
  if(o){const n=d.s;if(d.nice||d.dirt){const r=(d.r||4)+n/2,X=wx(o[0]+n/2,o[1]+n/2),Y=wy(o[0]+n/2,o[1]+n/2);c.beginPath();c.ellipse(X,Y,r*22,r*11,0,0,7);c.setLineDash([5*lw,4*lw]);c.strokeStyle=d.dirt?'#8a5a20':'#2f8f5b';c.lineWidth=2*lw;c.stroke();c.setLineDash([])}dia(c,o[0],o[1],n);c.fillStyle=bad?'rgba(214,52,42,.5)':'rgba(120,220,140,.45)';c.fill();c.strokeStyle=bad?'#c8322b':'#1f7a44';c.lineWidth=2*lw;c.stroke();const k=night;night=0;if(d.plug)plugin(c,d,f,wx(...o),wy(...o),bad?.55:.9);else spr(c,d.pic,wx(...o),wy(...o),bad?.55:.9);night=k}}
function ring(b){view(c);dia(c,b.x,b.y,b.n);c.strokeStyle='#fff';c.lineWidth=4*dpr/cam.s;c.stroke();c.strokeStyle='#c8322b';c.lineWidth=2*dpr/cam.s;c.stroke()}
/** A small picture of a thing for a button. */
function thumb(e,d){const w=e.clientWidth||56,h=e.clientHeight||44;e.width=w*dpr;e.height=h*dpr;const g=e.getContext('2d');g.imageSmoothingEnabled=false;const f=d.plug?d.frames[0]:null,q=f?[0,0,f.w,f.h]:AT[d.pic],s=Math.max(1,Math.floor(Math.min(e.width/q[2],e.height/q[3])*2)/2);const k=Math.min(s,Math.min(e.width/q[2],e.height/q[3]));if(f)g.drawImage(f.im,f.x,f.y,f.w,f.h,(e.width-f.w*k)/2|0,(e.height-f.h*k)/2|0,f.w*k,f.h*k);else g.drawImage(A,...q.slice(0,4),(e.width-q[2]*k)/2|0,(e.height-q[3]*k)/2|0,q[2]*k,q[3]*k)}
return{init,size,cam,cv,c,city,sheet,ghost,ring,thumb,look,hold,toW,toT,toP,wx,wy,traffic,fill,cars,burn,mark(){stale=true},redo(){sheetKey=''},get night(){return night},set night(v){night=v},get dpr(){return dpr},get W(){return W},get H(){return H}}})();
