'use strict';
/* Twenty-two little contests on a square field 1000 by 1000. Each is one object: init(S,n) lays it out, step(S,dt,I,n) moves it on by what every control does (I[i] = {x,y,down,press}),
   draw(g,S,n) paints it, bot(S,i,n) says what a player without hands does, and rank(S,n) gives the places: the best first. S holds nothing but numbers, words and lists of them,
   so the host of a room can send it to the other phones as it is. */
const TAU=Math.PI*2,W=1000,MID=500;
const SEAT=['#2f7dff','#ff4a3a','#39c34a','#ffc21a','#9b55e8','#19c4c0','#ff8a1f','#ff62b0','#a8d82a','#a9754a'];
/** Who sits where now: a duel of a knockout puts two of the eight in the first two places. */
const COL=[...SEAT],NUM=[1,2,3,4,5,6,7,8,9,10];
const R=(a,b)=>a+Math.random()*(b-a),cl=(v,a,b)=>Math.max(a,Math.min(b,v)),hyp=Math.hypot;
/* The field is pulled to the shape of the screen: [x],[y] say how much. Whatever stands on it keeps its own shape ([on] is off while such a thing is drawn), and the ground goes on to the edges of the screen ([all], in the field's own numbers). */
const FX={on:false,x:1,y:1,all:null,did:false};
const upright=(g,x,y,f)=>{g.save();FX.on=false;g.translate(x,y);g.scale(1/FX.x,1/FX.y);g.translate(-x,-y);f();g.restore();FX.on=true};
/** Draws [f] on a pulled field: a turned thing (a car, a boat) is set upright too, and points where it goes on the screen. */
function pulled(g,x,y,all,f){const st=[],P=Object.getPrototypeOf(g);Object.assign(FX,{x,y,all,on:x!==1||y!==1,did:false});if(FX.on){g.save=()=>{st.push(FX.on);P.save.call(g)};g.restore=()=>{FX.on=st.pop();P.restore.call(g)};g.rotate=a=>{if(FX.on){FX.on=false;g.scale(1/x,1/y);a=Math.atan2(Math.sin(a)*y,Math.cos(a)*x)}P.rotate.call(g,a)}}try{f()}finally{delete g.save;delete g.restore;delete g.rotate;FX.on=false;FX.all=null}}
/* Things are drawn flat with a thick dark line round them; what is see-through (shadows, marks on the floor) has none. */
const disc=(g,x,y,r,f)=>{if(FX.on&&r<150){upright(g,x,y,()=>disc(g,x,y,r,f));return}if(D3&&solidC(f))D3.disc(g,x,y,r,f);g.beginPath();g.arc(x,y,Math.max(0,r),0,TAU);if(!NOINK&&r>=8&&r<150&&solidC(f))inked(g,r<20?7:10);g.fillStyle=f;g.fill()};
const ring=(g,x,y,r,s,w)=>{if(FX.on&&r<120){upright(g,x,y,()=>ring(g,x,y,r,s,w));return}if(D3)D3.ring(g,x,y,r,s,w);g.beginPath();g.arc(x,y,Math.max(0,r),0,TAU);if(!NOINK&&w>=5&&r>20&&solidC(s)){g.strokeStyle=INKC;g.lineWidth=w+8;g.stroke()}g.strokeStyle=s;g.lineWidth=w;g.stroke()};
const box=(g,x,y,w,h,f,r=12)=>{const sol=!NOINK&&solidC(f);if(sol&&w>=900&&h>=880){ground(g,x,y,w,h,f,r);if(D3)D3.floor=f;return}if(D3&&solidC(f))D3.box(g,x,y,w,h,f,r);g.beginPath();g.roundRect(x,y,w,h,r);if(sol&&r>0&&w>9&&h>9&&(w<800||h<400))inked(g,Math.min(w,h)<26?7:10);g.fillStyle=f;g.fill();if(sol&&r>3&&w>=90&&h>=60&&w<800){g.save();g.clip();g.fillStyle='#ffffff14';g.fillRect(x,y,w,h*.34);g.fillStyle='#00000018';g.fillRect(x,y+h-Math.min(14,h*.12),w,14);g.restore()}};
/** The ground of a contest: its colour with the stuff it is made of over it (planks, grass, sand, ice, tiles), a rim, and a little light from above. */
const GROUNDS={};
function ground(g,x,y,w,h,f,r){const key=f;let c=GROUNDS[key];if(!c){c=GROUNDS[key]=document.createElement('canvas');c.width=c.height=500;const q=c.getContext('2d'),n=[1,3,5].map(i=>parseInt(shade(f,0).substr(i,2),16)),[R0,G0,B0]=n,mx=Math.max(...n),mn=Math.min(...n),sat=mx?(mx-mn)/mx:0;q.fillStyle=f;q.fillRect(0,0,500,500);let s=7;const rn=()=>(s=(s*16807)%2147483647)/2147483647;
  const dark=mx<90;if(sat<.16&&mx>150){for(let i=0;i<26;i++){q.strokeStyle='#ffffff66';q.lineWidth=3;q.beginPath();const a=rn()*500,b=rn()*500;q.moveTo(a,b);q.lineTo(a+40+rn()*50,b-30-rn()*30);q.stroke()}}
  else if(G0===mx&&sat>.2&&!dark){for(let i=0;i<10;i+=2){q.fillStyle='#ffffff10';q.fillRect(i*50,0,50,500)}for(let i=0;i<90;i++){const a=rn()*500,b=rn()*500;q.strokeStyle=i&1?shade(f,.2):shade(f,-.22);q.lineWidth=2.5;q.lineCap='round';q.beginPath();q.moveTo(a-5,b-7);q.lineTo(a,b);q.lineTo(a+5,b-8);q.stroke()}}
  else if(R0===mx&&B0===mn&&!dark){for(let i=0;i<7;i++){q.fillStyle=i&1?'#00000012':'#ffffff10';q.fillRect(0,i*72,500,72);q.fillStyle=shade(f,.26);q.fillRect(0,i*72,500,3);q.fillRect((i*193)%500,i*72,3,72)}for(let i=0;i<34;i++){q.strokeStyle=shade(f,.14);q.lineWidth=2;q.beginPath();const a=rn()*500,b=rn()*500;q.moveTo(a,b);q.quadraticCurveTo(a+25,b+4,a+50+rn()*40,b);q.stroke()}}
  else if(dark){for(let i=-10;i<12;i++){q.fillStyle='#ffffff07';q.beginPath();q.moveTo(i*62,0);q.lineTo(i*62+31,0);q.lineTo(i*62+281,500);q.lineTo(i*62+250,500);q.fill()}for(let i=0;i<26;i++){q.fillStyle='#ffffff2a';q.fillRect(rn()*500,rn()*500,3,3)}}
  else{for(let a=0;a<8;a++)for(let b=0;b<8;b++)if((a+b)&1){q.fillStyle='#ffffff12';q.fillRect(a*62.5,b*62.5,62.5,62.5)}for(let i=0;i<18;i++){q.fillStyle='#ffffff12';q.beginPath();q.arc(rn()*500,rn()*500,6+rn()*16,0,TAU);q.fill()}}}
  const light=(x,y,w,h)=>{const v=g.createRadialGradient(x+w/2,y+h*.4,w*.24,x+w/2,y+h/2,Math.max(w,h)*.76);v.addColorStop(0,'#ffffff18');v.addColorStop(1,'#00000040');g.fillStyle=v;g.fillRect(x,y,w,h)};
  if(FX.all){FX.did=true;const[a,b,l,o]=FX.all;for(let i=Math.floor(a/1000);i*1000<a+l;i++)for(let j=Math.floor(b/1000);j*1000<b+o;j++)g.drawImage(c,i*1000,j*1000,1001,1001);g.beginPath();g.rect(a,b,l,o);g.roundRect(x,y,w,h,r);g.fillStyle='#0000002b';g.fill('evenodd');light(a,b,l,o);g.beginPath();g.roundRect(x+3,y+3,w-6,h-6,r);g.strokeStyle='#17131f55';g.lineWidth=14;g.stroke();g.strokeStyle='#ffffffd0';g.lineWidth=6;g.stroke();return}
  g.beginPath();g.roundRect(x,y,w,h,r);g.save();g.clip();g.drawImage(c,x,y,w,h);light(x,y,w,h);g.restore();g.beginPath();g.roundRect(x,y,w,h,r);g.strokeStyle=INKC;g.lineWidth=12;g.stroke()}
const text=(g,s,x,y,size,f='#fff',al='center')=>{if(size<2)return;if(FX.on){upright(g,x,y,()=>text(g,s,x,y,size,f,al));return}if(D3){D3.text(g,s,x,y,size,f,al);return}g.font='900 '+size+'px "Arial Rounded MT Bold","Baloo 2",ui-rounded,system-ui,sans-serif';g.textAlign=al;g.textBaseline='middle';g.lineJoin='round';if(size>=40){g.lineWidth=size*.3;g.strokeStyle=INKC;g.strokeText(s,x,y+size*.05);if(f!=='#fff'){g.lineWidth=size*.14;g.strokeStyle='#fff';g.strokeText(s,x,y)}}else{g.lineWidth=size/4.5;g.strokeStyle=INKC;g.strokeText(s,x,y)}g.fillStyle=f;g.fillText(s,x,y)};
/** A player's little body: its colour, its number, eyes looking where it goes. */
const blob=(g,i,x,y,r,a=null)=>{if(FX.on){upright(g,x,y,()=>blob(g,i,x,y,r,a));return}const q=r*1.5;figure(g,LOOKS[i],COL[i],x,y-q*.22,q,a,performance.now()/1000);if(D3)g.beginPath(),g.ellipse(x,y+q*.42,q*.9,q*.62,0,0,TAU),g.strokeStyle=COL[i],g.lineWidth=6,g.stroke();else text(g,''+NUM[i],x+q*.62,y+q*.6,Math.max(15,q*.46),COL[i])};
const seats=(n,r,a0=.75)=>Array.from({length:n},(_,i)=>{const a=a0*Math.PI+i/n*TAU;return[MID+Math.cos(a)*r,MID+Math.sin(a)*r,a]});
const by=(n,f)=>Array.from({length:n},(_,i)=>i).sort((a,b)=>f(b)-f(a));
/** Lanes for games where each has a strip of their own. */
const lane=(i,n)=>{const h=Math.min(300,960/n);return[20+(1000-40-h*n)/2+i*h,h]};
const toward=(x,y,tx,ty)=>{const dx=tx-x,dy=ty-y,d=hyp(dx,dy)||1;return{x:dx/d,y:dy/d}};
const walkers=(n,r=260)=>seats(n,r).map(([x,y,a])=>({x,y,vx:0,vy:0,a:a+Math.PI,out:0,cd:0,v:0}));
function walk(p,c,dt,sp=330,slip=8){const k=1-Math.exp(-dt*slip);p.vx+=(c.x*sp-p.vx)*k;p.vy+=(c.y*sp-p.vy)*k;p.x+=p.vx*dt;p.y+=p.vy*dt;if(hyp(c.x,c.y)>.2)p.a=Math.atan2(c.y,c.x)}
function bump(l,r,push=1){for(let i=0;i<l.length;i++)for(let j=i+1;j<l.length;j++){const a=l[i],b=l[j];if(a.out||b.out)continue;const dx=b.x-a.x,dy=b.y-a.y,d=hyp(dx,dy)||1;if(d<r*2){const o=(r*2-d)/2,nx=dx/d,ny=dy/d;a.x-=nx*o;a.y-=ny*o;b.x+=nx*o;b.y+=ny*o;const q=((b.vx-a.vx)*nx+(b.vy-a.vy)*ny)*push;if(q<0){a.vx+=nx*q;a.vy+=ny*q;b.vx-=nx*q;b.vy-=ny*q}}}}
const alive=l=>l.filter(p=>!p.out).length;
/** Last one standing: places by when each went out. */
const lastRank=(S,n)=>by(n,i=>S.p[i].out||1e9);

/** A playing card of our own: [rank 1..13, suit 0..3]; its back without one. [h] is its height. */
function card(g,x,y,h,c){const w=h*.7,l=x-w/2,u=y-h/2;box(g,l+6,u+8,w,h,'#0005',w*.1);if(!c){box(g,l,u,w,h,'#3a4a8a',w*.1);box(g,l+w*.08,u+w*.08,w*.84,h-w*.16,'#5a6ab0',w*.07);return}box(g,l,u,w,h,'#f6f2e8',w*.1);const red=c[1]&1,f=red?'#c8232c':'#1a1c24',r=({1:'A',11:'J',12:'Q',13:'K'})[c[0]]||''+c[0],s='♠♥♣♦'[c[1]];g.textAlign='center';g.textBaseline='middle';g.fillStyle=f;g.font='900 '+w*.36+'px system-ui,sans-serif';g.fillText(r,x,y-h*.2);g.font=w*.5+'px system-ui,sans-serif';g.fillText(s,x,y+h*.14)}

const GAMES=[
{id:'sumo',ic:'◎',n:['Push Off','İt At'],d:['Shove the others off the disc. A tap lunges.','Diğerlerini diskten aşağı it. Dokunuş atılır.'],t:45,
 init(S,n){S.p=walkers(n,240);S.r=430},
 step(S,dt,I){S.t+=dt;S.r=Math.max(150,430-Math.max(0,S.t-8)*11);S.p.forEach((p,i)=>{if(p.out)return;p.cd-=dt;const c=I[i];walk(p,c,dt,300,3.2);if(c.press&&p.cd<=0){p.vx+=Math.cos(p.a)*620;p.vy+=Math.sin(p.a)*620;p.cd=1.1}});bump(S.p,42,1.5);S.p.forEach(p=>{if(!p.out&&hyp(p.x-MID,p.y-MID)>S.r+12)p.out=S.t});if(alive(S.p)<2)S.done=1},
 bot(S,i){const p=S.p[i];if(hyp(p.x-MID,p.y-MID)>S.r*.72)return toward(p.x,p.y,MID,MID);let q=null,bd=1e9;S.p.forEach((o,j)=>{if(j!==i&&!o.out){const d=hyp(o.x-p.x,o.y-p.y);if(d<bd){bd=d;q=o}}});if(!q)return{x:0,y:0};return{...toward(p.x,p.y,q.x,q.y),down:bd<150&&Math.random()<.05}},
 draw(g,S){disc(g,MID,MID+18,S.r,'#0005');disc(g,MID,MID,S.r,'#d9b071');ring(g,MID,MID,S.r-18,'#b8864a',10);ring(g,MID,MID,90,'#b8864a',8);S.p.forEach((p,i)=>{if(!p.out)blob(g,i,p.x,p.y,42,p.a)})},rank:lastRank},

{id:'lap',ic:'⟳',n:['Slot Laps','Ray Yarışı'],d:['Hold to speed up, let go before the bends.','Basılı tut hızlan, virajdan önce bırak.'],t:90,
 init(S,n){S.c=Array.from({length:n},(_,i)=>({s:-i*14,v:0,spin:0,lap:0,end:0}))},
 /* the road: a wavy ring, its own sharpness at every place */
 at(s){const a=s/420,r=330+70*Math.sin(a*3)+28*Math.cos(a*5);return[MID+Math.cos(a)*r,MID+Math.sin(a)*r]},
 bend(s){const p=this.at(s-30),q=this.at(s),r=this.at(s+30),a=Math.atan2(q[1]-p[1],q[0]-p[0]),b=Math.atan2(r[1]-q[1],r[0]-q[0]);return Math.abs(Math.atan2(Math.sin(b-a),Math.cos(b-a)))},
 step(S,dt,I){S.t+=dt;const L=420*TAU;S.c.forEach((c,i)=>{if(c.end)return;if(c.spin>0){c.spin-=dt;c.v=0;return}c.v=cl(c.v+(I[i].down?420:-620)*dt,0,620);c.s+=c.v*dt;if(c.v>this.limit(c.s+20)){c.spin=1.2;c.v=0}c.lap=Math.floor(c.s/L);if(c.lap>=3)c.end=S.t});if(S.c.every(c=>c.end)||S.c.some(c=>c.end&&S.t-c.end>6))S.done=1},
 limit(s){return 660-this.bend(s)*900},
 bot(S,i){const c=S.c[i];return{down:c.v<Math.min(this.limit(c.s+30),this.limit(c.s+90),this.limit(c.s+160))-20-i*6}},
 draw(g,S,n){const L=420*TAU,path=()=>{g.beginPath();for(let s=0;s<=L;s+=24){const[x,y]=this.at(s);s?g.lineTo(x,y):g.moveTo(x,y)}g.closePath()};g.lineJoin='round';path();g.strokeStyle='#454b6e';g.lineWidth=96;g.stroke();for(let s=0;s<L;s+=40){const q=this.bend(s);if(q>.17){const[x,y]=this.at(s);disc(g,x,y,56,'#b0384a44')}}path();g.strokeStyle='#ffffff30';g.lineWidth=4;g.setLineDash([18,22]);g.stroke();g.setLineDash([]);const[sx,sy]=this.at(0);box(g,sx-52,sy-6,104,12,'#fff',3);S.c.forEach((c,i)=>{const off=((i%5)-2)*15,[x,y]=this.at(c.s),[x2,y2]=this.at(c.s+8),a=Math.atan2(y2-y,x2-x);g.save();g.translate(x-Math.sin(a)*off,y+Math.cos(a)*off);g.rotate(a+(c.spin>0?c.spin*16:0));box(g,-24,-13,48,26,COL[i],8);box(g,-2,-9,14,18,'#fff9',4);g.restore()});S.c.forEach((c,i)=>text(g,(i+1)+' · '+Math.min(3,Math.max(1,c.lap+1))+'/3',MID,MID-(n-1)*17+i*34,28,COL[i]))},
 rank(S,n){return by(n,i=>S.c[i].end?1e9-S.c[i].end:S.c[i].s)}},

{id:'ring',ic:'◉',n:['Ring Race','Halka Yarışı'],d:['Steer round the ring, past the barrels. Three laps.','Halkada fıçılardan sıyrıl. Üç tur.'],t:90,
 init(S,n){S.p=Array.from({length:n},(_,i)=>{const r=250+(i%4)*55,a=-Math.floor(i/4)*.14;return{x:MID+Math.cos(a)*r,y:MID+Math.sin(a)*r,a:a+Math.PI/2,v:0,w:a,turn:0,end:0,out:0,vx:0,vy:0}});S.b=Array.from({length:7},(_,k)=>{const a=(k+.6)/7*TAU,r=R(230,430);return[MID+Math.cos(a)*r,MID+Math.sin(a)*r]})},
 step(S,dt,I){S.t+=dt;S.p.forEach((p,i)=>{if(p.end)return;const c=I[i],m=hyp(c.x,c.y);if(m>.2){const d=Math.atan2(Math.sin(Math.atan2(c.y,c.x)-p.a),Math.cos(Math.atan2(c.y,c.x)-p.a));p.a+=cl(d,-3.6*dt,3.6*dt)}p.v+=((m>.2||c.down?330:60)-p.v)*Math.min(1,dt*1.6);p.x+=Math.cos(p.a)*p.v*dt;p.y+=Math.sin(p.a)*p.v*dt;for(const[x,y]of S.b){const dx=p.x-x,dy=p.y-y,d=hyp(dx,dy);if(d<52){p.x=x+dx/d*52;p.y=y+dy/d*52;p.v*=.45}}const dx=p.x-MID,dy=p.y-MID,d=hyp(dx,dy)||1,k=cl(d,212,448);if(k!==d){p.x=MID+dx/d*k;p.y=MID+dy/d*k;p.v*=1-dt*2.5}const w=Math.atan2(p.y-MID,p.x-MID);p.turn+=Math.atan2(Math.sin(w-p.w),Math.cos(w-p.w));p.w=w;if(p.turn>=TAU*3)p.end=S.t});bump(S.p,22,.4);if(S.p.every(p=>p.end)||S.p.some(p=>p.end&&S.t-p.end>6))S.done=1},
 bot(S,i){const p=S.p[i],a=Math.atan2(p.y-MID,p.x-MID)+.35;let r=290+(i%4)*40;for(const[x,y]of S.b){const q=Math.atan2(y-MID,x-MID),d=Math.atan2(Math.sin(q-a),Math.cos(q-a)),br=hyp(x-MID,y-MID);if(Math.abs(d)<.3&&Math.abs(br-r)<70)r=br>330?br-95:br+95}return toward(p.x,p.y,MID+Math.cos(a)*r,MID+Math.sin(a)*r)},
 draw(g,S){disc(g,MID,MID,480,'#3a6a3a');disc(g,MID,MID,460,'#4a4f70');disc(g,MID,MID,200,'#3a6a3a');ring(g,MID,MID,330,'#ffffff25',4);box(g,MID+200,MID-5,260,10,'#fff',2);for(const[x,y]of S.b){disc(g,x,y+5,30,'#0005');disc(g,x,y,30,'#c8702a');ring(g,x,y,18,'#7a3a14',6)}S.p.forEach((p,i)=>{g.save();g.translate(p.x,p.y);g.rotate(p.a);box(g,-25,-15,50,30,COL[i],9);box(g,0,-10,13,20,'#fff9',4);g.restore();text(g,''+(i+1),p.x,p.y-30,24)});S.p.forEach((p,i)=>text(g,(i+1)+' · '+cl(Math.floor(p.turn/TAU)+1,1,3)+'/3',MID,MID-(S.p.length-1)*17+i*34,28,COL[i]))},
 rank(S,n){return by(n,i=>S.p[i].end?1e9-S.p[i].end:S.p[i].turn)}},

{id:'light',ic:'●',n:['Green Light','Yeşil Işık'],d:['Tap when it turns green. Not before.','Yeşile dönünce dokun. Önce değil.'],t:60,
 init(S,n){S.pts=Array(n).fill(0);S.k=0;this.next(S,n)},
 next(S,n){S.w=R(1.5,4.5);S.g=0;S.got=Array(n).fill(0);S.show=0},
 step(S,dt,I,n){if(S.show>0){S.show-=dt;if(S.show<=0){if(++S.k>=5){S.done=1;return}this.next(S,n)}return}if(S.w>0)S.w-=dt;else S.g+=dt;S.got.forEach((v,i)=>{if(v||!I[i].press)return;S.got[i]=S.w>0?-1:S.g+.001;if(S.w>0)S.pts[i]--});if(S.w<=0&&(S.got.every(v=>v)||S.g>2)){by(n,i=>S.got[i]>0?-S.got[i]:-99).forEach((i,k)=>{if(S.got[i]>0)S.pts[i]+=Math.max(0,3-k)});S.show=1.6}},
 bot(S,i){if(S.b===undefined||S.bk!==S.k){S.bk=S.k;S.b=Array.from({length:8},()=>R(.24,.55))}return{down:S.w<=0&&S.g>S.b[i]&&!S.got[i]}},
 draw(g,S,n){box(g,MID-110,60,220,300,'#0d1024',40);disc(g,MID,140,62,S.w>0?'#ff3b30':'#4a1512');disc(g,MID,280,62,S.w<=0?'#37e05a':'#12401c');S.pts.forEach((p,i)=>{const[y,h]=[410+i*(560/n),560/n];box(g,60,y+4,880,h-8,'#20264a');blob(g,i,110,y+h/2,Math.min(30,h/2-8));const v=S.got[i];text(g,v<0?t('too soon','erken'):v>0?Math.round(v*1000)+' ms':'',500,y+h/2,Math.min(38,h*.55));text(g,''+p,890,y+h/2,Math.min(40,h*.6),'#ffcf4d')})},
 rank(S,n){return by(n,i=>S.pts[i])}},

{id:'row',ic:'≈',n:['Row Together','Kürek'],d:['Tap as the ring meets the circle.','Halka daireye değince dokun.'],t:60,
 init(S,n){S.b=Array.from({length:n},()=>({x:0,v:0,q:0,end:0}));S.ph=0},
 step(S,dt,I){S.t+=dt;const was=S.ph;S.ph=(S.ph+dt*(1+S.t*.012))%1;S.b.forEach((b,i)=>{if(b.end)return;b.v*=Math.exp(-dt*.8);b.q-=dt;if(I[i].press){const off=Math.min(S.ph,1-S.ph);if(b.q<=0){b.v+=off<.1?75:off<.2?35:-18;b.q=.35}}b.v=Math.max(0,b.v);b.x+=b.v*dt;if(b.x>=760)b.end=S.t});if(S.b.every(b=>b.end)||S.b.some(b=>b.end&&S.t-b.end>5))S.done=1},
 bot(S,i){return{down:S.ph>1-.06-i*.012||S.ph<.02}},
 draw(g,S,n){S.b.forEach((b,i)=>{const[y,h]=lane(i,n);box(g,20,y+4,960,h-8,'#1c5a86');for(let k=0;k<9;k++)box(g,(k*120-S.t*40)%1000,y+h*.5+(k&1?h*.2:-h*.2),34,4,'#ffffff40',2);const x=100+b.x,c=y+h/2;g.beginPath();g.moveTo(x+55,c);g.quadraticCurveTo(x,c-h*.34,x-55,c-h*.18);g.lineTo(x-55,c+h*.18);g.quadraticCurveTo(x,c+h*.34,x+55,c);g.fillStyle=COL[i];g.fill();text(g,''+(i+1),x-10,c,h*.4)});box(g,925,20,10,960,'#fff8',3);disc(g,MID,MID,62,'#0d1024cc');ring(g,MID,MID,44,'#fff',7);ring(g,MID,MID,44+(1-S.ph)*90,'#ffcf4d',6)},
 rank(S,n){return by(n,i=>S.b[i].end?1e9-S.b[i].end:S.b[i].x)}},

{id:'coins',ic:'¢',n:['Coin Scramble','Para Kapmaca'],d:['Grab the coins. A hard bump spills yours.','Paraları kap. Sert çarpışan döker.'],t:30,
 init(S,n){S.p=walkers(n);S.c=[];S.w=0},
 step(S,dt,I){S.t+=dt;if((S.w-=dt)<0&&S.c.length<14){S.w=.35;S.c.push([R(90,910),R(90,910),0])}S.p.forEach((p,i)=>{p.cd-=dt;walk(p,I[i],dt,360,6);p.x=cl(p.x,50,950);p.y=cl(p.y,50,950);if(I[i].press&&p.cd<=0){p.vx+=Math.cos(p.a)*520;p.vy+=Math.sin(p.a)*520;p.cd=1.2}});const v=S.p.map(p=>hyp(p.vx,p.vy));bump(S.p,36,1.4);S.p.forEach((p,i)=>{if(v[i]-hyp(p.vx,p.vy)>190&&p.v>0){p.v--;S.c.push([cl(p.x+R(-90,90),60,940),cl(p.y+R(-90,90),60,940),.5])}});S.c=S.c.filter(c=>{if(c[2]>0){c[2]-=dt;return true}const p=S.p.find(p=>hyp(p.x-c[0],p.y-c[1])<50);if(p)p.v++;return!p});if(S.t>=this.t)S.done=1},
 bot(S,i){const p=S.p[i];let q=[MID,MID],bd=1e9;for(const c of S.c){const d=hyp(c[0]-p.x,c[1]-p.y)*(1+((c[0]*7+i*131)%50)/140);if(d<bd){bd=d;q=c}}return toward(p.x,p.y,q[0],q[1])},
 draw(g,S){box(g,20,20,960,960,'#2a6a4a',30);for(const[x,y]of S.c){disc(g,x,y+5,17,'#0004');disc(g,x,y,17,'#ffcf4d');ring(g,x,y,10,'#c8901a',4)}S.p.forEach((p,i)=>{blob(g,i,p.x,p.y,36,p.a);text(g,''+p.v,p.x,p.y-58,30,'#ffcf4d')})},
 rank(S,n){return by(n,i=>S.p[i].v)}},

{id:'bomb',ic:'✹',n:['Hot Potato','Sıcak Patates'],d:['Bump someone to hand the bomb on.','Bombayı çarparak başkasına ver.'],t:90,
 init(S,n){S.p=walkers(n);S.who=Math.random()*n|0;S.f=R(8,14);S.cd=1},
 step(S,dt,I){S.t+=dt;S.f-=dt;S.cd-=dt;S.p.forEach((p,i)=>{if(p.out)return;walk(p,I[i],dt,i===S.who?390:330,9);p.x=cl(p.x,60,940);p.y=cl(p.y,60,940)});if(S.cd<=0){const h=S.p[S.who];const j=S.p.findIndex((p,j)=>j!==S.who&&!p.out&&hyp(p.x-h.x,p.y-h.y)<86);if(j>=0){S.who=j;S.cd=.9}}bump(S.p,40,.6);if(S.f<=0){S.p[S.who].out=S.t;S.boom=.6;const l=S.p.map((p,i)=>p.out?-1:i).filter(i=>i>=0);if(l.length<2)S.done=1;else{S.who=l[Math.random()*l.length|0];S.f=R(7,12);S.cd=1.5}}},
 bot(S,i){const p=S.p[i],h=S.p[S.who];if(i!==S.who){const a=toward(h.x,h.y,p.x,p.y),m=toward(p.x,p.y,MID,MID),w=hyp(p.x-MID,p.y-MID)/430;return{x:a.x*(1-w*.7)+m.x*w+m.y*w*.5,y:a.y*(1-w*.7)+m.y*w-m.x*w*.5}}let q=p,bd=1e9;S.p.forEach((o,j)=>{if(j!==i&&!o.out){const d=hyp(o.x-p.x,o.y-p.y);if(d<bd){bd=d;q=o}}});return toward(p.x,p.y,q.x,q.y)},
 draw(g,S){box(g,20,20,960,960,'#4a3a5e',30);for(let k=0;k<8;k++)box(g,20,80+k*120,960,4,'#ffffff12',1);S.p.forEach((p,i)=>{if(p.out)return;blob(g,i,p.x,p.y,40,p.a);if(i===S.who){disc(g,p.x,p.y-66,26,'#17171f');box(g,p.x-5,p.y-104,10,16,'#999',2);disc(g,p.x+6,p.y-108,7+Math.random()*6,'#ffcf4d')}})},rank:lastRank},

{id:'paint',ic:'▦',n:['Floor Paint','Boya Kapışması'],d:['Colour the most floor.','En çok yeri boya.'],t:30,
 init(S,n){S.p=walkers(n,300);S.f=Array(400).fill(0);S.s=Array(n).fill(0)},
 step(S,dt,I){S.t+=dt;S.p.forEach((p,i)=>{walk(p,I[i],dt,340,7);p.x=cl(p.x,45,955);p.y=cl(p.y,45,955)});bump(S.p,30,.8);S.p.forEach((p,i)=>{for(const dx of[-22,22])for(const dy of[-22,22]){const x=cl((p.x+dx-20)/48|0,0,19),y=cl((p.y+dy-20)/48|0,0,19),k=y*20+x,was=S.f[k];if(was!==i+1){if(was)S.s[was-1]--;S.f[k]=i+1;S.s[i]++}}});if(S.t>=this.t)S.done=1},
 bot(S,i){const p=S.p[i];if(!p.to||hyp(p.to[0]-p.x,p.to[1]-p.y)<60||Math.random()<.01){let best=null,bs=1e9;for(let k=0;k<14;k++){const x=R(60,940),y=R(60,940),c=S.f[cl((y-20)/48|0,0,19)*20+cl((x-20)/48|0,0,19)],s=hyp(x-p.x,y-p.y)+(c===i+1?700:0);if(s<bs){bs=s;best=[x,y]}}p.to=best}return toward(p.x,p.y,p.to[0],p.to[1])},
 draw(g,S,n){box(g,12,12,976,976,'#d8d4e8',20);S.f.forEach((v,k)=>{if(v)box(g,20+(k%20)*48,20+(k/20|0)*48,47,47,COL[v-1],8)});S.p.forEach((p,i)=>blob(g,i,p.x,p.y,30,p.a));S.s.forEach((v,i)=>text(g,''+v,MID+(i-(n-1)/2)*110,52,34,COL[i]))},
 rank(S,n){return by(n,i=>S.s[i])}},

{id:'trail',ic:'∿',n:['Long Tails','Uzun Kuyruk'],d:['Turn, and touch no line.','Dön, hiçbir çizgiye değme.'],t:60,
 init(S,n){S.p=walkers(n,300).map(p=>({x:p.x,y:p.y,a:p.a+.5,l:[[p.x,p.y]],out:0}));S.w=1.2},
 step(S,dt,I){if((S.w-=dt)>0)return;S.t+=dt;S.p.forEach((p,i)=>{if(p.out)return;const c=I[i];if(hyp(c.x,c.y)>.25){const d=Math.atan2(Math.sin(Math.atan2(c.y,c.x)-p.a),Math.cos(Math.atan2(c.y,c.x)-p.a));p.a+=cl(d,-3.2*dt,3.2*dt)}p.x+=Math.cos(p.a)*150*dt;p.y+=Math.sin(p.a)*150*dt;const q=p.l[p.l.length-1];if(hyp(p.x-q[0],p.y-q[1])>9)p.l.push([Math.round(p.x),Math.round(p.y)]);if(this.hit(S,i,p.x+Math.cos(p.a)*9,p.y+Math.sin(p.a)*9))p.out=S.t});if(alive(S.p)<2)S.done=1},
 hit(S,i,x,y){if(x<28||y<28||x>972||y>972)return true;return S.p.some((o,j)=>{const m=o.l.length-(j===i?5:0);for(let k=0;k<m;k++){const q=o.l[k];if((q[0]-x)**2+(q[1]-y)**2<110)return true}return false})},
 bot(S,i){const p=S.p[i];let best=p.a,bs=-1;for(const d of[0,-.5,.5,-1.1,1.1,-1.8,1.8]){const a=p.a+d;let k=1;for(;k<14;k++)if(this.hit(S,i,p.x+Math.cos(a)*k*14,p.y+Math.sin(a)*k*14))break;const s=k-Math.abs(d)*.3+Math.random()*.4;if(s>bs){bs=s;best=a}}return{x:Math.cos(best),y:Math.sin(best)}},
 draw(g,S){box(g,16,16,968,968,'#0d1024',24);ring(g,MID,MID,1,'#000',1);g.lineCap=g.lineJoin='round';S.p.forEach((p,i)=>{g.beginPath();p.l.forEach((q,k)=>k?g.lineTo(q[0],q[1]):g.moveTo(q[0],q[1]));g.lineTo(p.x,p.y);g.strokeStyle=COL[i];g.lineWidth=11;g.globalAlpha=p.out?.35:1;g.stroke();g.globalAlpha=1;if(!p.out)blob(g,i,p.x,p.y,17);if(S.w>0)text(g,''+(i+1),p.x,p.y-40,34,COL[i])})},rank:lastRank},

{id:'rocks',ic:'▼',n:['Falling Rocks','Kaya Yağmuru'],d:['Stay out of the shadows.','Gölgelerden kaç.'],t:60,
 init(S,n){S.p=walkers(n);S.r=[];S.w=.8},
 step(S,dt,I){S.t+=dt;if((S.w-=dt)<0){S.w=Math.max(.12,.8-S.t*.022);const q=S.p.filter(p=>!p.out),a=q[Math.random()*q.length|0];S.r.push(Math.random()<.35&&a?[a.x,a.y,1.25,R(45,80)]:[R(60,940),R(60,940),1.25,R(45,95)])}S.p.forEach((p,i)=>{if(p.out)return;walk(p,I[i],dt,300,8);p.x=cl(p.x,55,945);p.y=cl(p.y,55,945)});bump(S.p,32,.5);for(const r of S.r){const w=r[2];r[2]-=dt;if(w>0&&r[2]<=0)S.p.forEach(p=>{if(!p.out&&hyp(p.x-r[0],p.y-r[1])<r[3]+14)p.out=S.t})}S.r=S.r.filter(r=>r[2]>-.3);if(alive(S.p)<(S.p.length>1?2:1))S.done=1},
 bot(S,i){const p=S.p[i];let x=(MID-p.x)/900,y=(MID-p.y)/900;for(const r of S.r){const d=hyp(p.x-r[0],p.y-r[1]);if(r[2]>0&&r[2]<.9-i*.04&&d<r[3]+60){x+=(p.x-r[0])/(d||1)*1.5;y+=(p.y-r[1])/(d||1)*1.5}}const m=hyp(x,y);return m>1?{x:x/m,y:y/m}:{x,y}},
 draw(g,S){box(g,20,20,960,960,'#6a5a48',30);for(const r of S.r)if(r[2]>0){disc(g,r[0],r[1],r[3]*(1-r[2]/1.6),'#0006');ring(g,r[0],r[1],r[3],'#ff5a4a88',5)}S.p.forEach((p,i)=>{if(!p.out)blob(g,i,p.x,p.y,34,p.a)});for(const r of S.r)if(r[2]<.18){const h=Math.max(0,r[2])*900;disc(g,r[0],r[1]-h,r[3],'#8a8478');disc(g,r[0]-r[3]*.25,r[1]-h-r[3]*.25,r[3]*.45,'#a8a294')}},rank:lastRank},

{id:'balloon',ic:'○',n:['Balloon Nerve','Balon Cesareti'],d:['Hold to blow, let go to keep it. Too big and it bursts.','Basılı tut şişir, bırak sakla. Fazlası patlar.'],t:40,
 init(S,n){S.b=Array.from({length:n},()=>({s:0,max:R(35,100),pts:0,pop:0}))},
 step(S,dt,I){S.t+=dt;S.b.forEach((b,i)=>{if(b.pop>0){b.pop-=dt;return}if(I[i].down){b.s+=dt*34;if(b.s>b.max){b.s=0;b.pop=1.4;b.max=R(35,100)}}else if(b.s>0){b.pts+=Math.round(b.s);b.s=0;b.max=R(35,100)}});if(S.t>=this.t){S.b.forEach(b=>{b.pts+=Math.round(b.s);b.s=0});S.done=1}},
 bot(S,i){const b=S.b[i],aim=30+((i*37+b.pts)%40);return{down:b.pop<=0&&b.s<aim}},
 draw(g,S,n){const cols=n>4?4:n,rows=Math.ceil(n/cols);S.b.forEach((b,i)=>{const cw=960/cols,ch=960/rows,x=20+cw*(i%cols)+cw/2,y=20+ch*(i/cols|0)+ch/2;box(g,x-cw/2+6,y-ch/2+6,cw-12,ch-12,'#20264a');const r=22+b.s/100*(Math.min(cw,ch)*.42-22);if(b.pop>0)text(g,t('POP!','PAT!'),x,y,46,'#ff6a5a');else{g.beginPath();g.moveTo(x,y+r);g.lineTo(x-8,y+r+60);g.strokeStyle='#fff8';g.lineWidth=3;g.stroke();disc(g,x,y,r,COL[i]);disc(g,x-r*.3,y-r*.35,r*.2,'#fff6')}text(g,''+(i+1),x,y-ch/2+38,30,COL[i]);text(g,''+b.pts,x,y+ch/2-40,40,'#ffcf4d')})},
 rank(S,n){return by(n,i=>S.b[i].pts)}},

{id:'needle',ic:'◔',n:['Stop the Needle','İbreyi Durdur'],d:['Tap when the needle is in the middle. Five tries.','İbre ortadayken dokun. Beş hak.'],t:45,
 init(S,n){S.b=Array.from({length:n},(_,i)=>({ph:R(0,TAU),sp:R(2.2,3),left:5,pts:0,w:0,last:0}))},
 step(S,dt,I){S.t+=dt;S.b.forEach((b,i)=>{if(b.w>0){b.w-=dt;return}if(!b.left)return;b.ph+=dt*b.sp;if(I[i].press){const off=Math.abs(Math.sin(b.ph));b.last=Math.max(0,Math.round(100-off*140));b.pts+=b.last;b.left--;b.w=.8;b.sp+=.45}});if(S.b.every(b=>!b.left&&b.w<=0)||S.t>this.t)S.done=1},
 bot(S,i){const b=S.b[i];return{down:b.w<=0&&Math.abs(Math.sin(b.ph))<.05+i*.022&&Math.random()<.5}},
 draw(g,S,n){S.b.forEach((b,i)=>{const[y,h]=lane(i,n),c=y+h/2;box(g,20,y+4,960,h-8,'#20264a');blob(g,i,75,c,Math.min(32,h/2-10));box(g,150,c-10,620,20,'#b0384a');box(g,350,c-14,220,28,'#c8901a');box(g,430,c-18,60,36,'#37e05a');box(g,460+Math.sin(b.ph)*305-7,c-h*.34,14,h*.68,'#fff',5);text(g,b.w>0?'+'+b.last:'•'.repeat(b.left),840,c-h*.14,Math.min(34,h*.4),'#fff');text(g,''+b.pts,920,c+h*.17,Math.min(40,h*.45),'#ffcf4d')})},
 rank(S,n){return by(n,i=>S.b[i].pts)}},

{id:'beam',ic:'⊘',n:['Jump the Beam','Kirişten Atla'],d:['Tap to jump as the beam comes round.','Kiriş gelirken dokun, zıpla.'],t:60,
 init(S,n){S.p=seats(n,300).map(([x,y,a])=>({x,y,w:(a+TAU)%TAU,j:0,cd:0,out:0}));S.a=0;S.sp=1.4},
 step(S,dt,I){S.t+=dt;S.sp=1.4+S.t*.09;const was=S.a;S.a+=dt*S.sp;S.p.forEach((p,i)=>{if(p.out)return;p.j=Math.max(0,p.j-dt);p.cd-=dt;if(I[i].press&&p.cd<=0){p.j=.52;p.cd=.72}const d=((p.w-was)%TAU+TAU)%TAU;if(d<dt*S.sp&&S.t>1&&p.j<=0)p.out=S.t});if(alive(S.p)<(S.p.length>1?2:1))S.done=1},
 bot(S,i){const p=S.p[i],d=((p.w-S.a)%TAU+TAU)%TAU;return{down:d/S.sp<.2+((i*7+(S.a/TAU|0)*13)%9)*.022&&p.j<=0}},
 draw(g,S){disc(g,MID,MID,440,'#2a4a6a');ring(g,MID,MID,300,'#ffffff22',60);S.p.forEach((p,i)=>{if(p.out)return;const h=Math.sin(p.j/.52*Math.PI)*70;disc(g,p.x,p.y+12,36*(1-h/160),'#0006');blob(g,i,p.x,p.y-h,40)});g.save();g.translate(MID,MID);g.rotate(S.a);box(g,0,-15,420,30,'#ffcf4d');for(let k=60;k<400;k+=80)box(g,k,-15,30,30,'#c8502a',2);g.restore();disc(g,MID,MID,44,'#14182e');ring(g,MID,MID,44,'#fff',6)},rank:lastRank},

{id:'goals',ic:'◯',n:['Round Goals','Yuvarlak Kale'],d:['Guard your arc. Three lives.','Yayını koru. Üç can.'],t:90,
 init(S,n){S.p=Array.from({length:n},(_,i)=>({o:0,l:3,out:0}));this.ball(S)},
 ball(S){const a=R(0,TAU);S.b=[MID,MID,Math.cos(a)*270,Math.sin(a)*270];S.w=.9},
 arc(S,i){const n=S.p.length,span=TAU/Math.max(2,n),mid=Math.PI*.75+i*span,half=span*.17;return{span,mid,half,at:mid+S.p[i].o*(span/2-half)}},
 step(S,dt,I){S.t+=dt;S.p.forEach((p,i)=>{if(p.out)return;const a=this.arc(S,i),c=I[i],tx=-Math.sin(a.at),ty=Math.cos(a.at);p.o=cl(p.o+(c.x*tx+c.y*ty)*dt*3.2,-1,1)});if((S.w-=dt)>0)return;const b=S.b,k=1+Math.min(1.1,S.t*.018);b[0]+=b[2]*dt*k;b[1]+=b[3]*dt*k;const dx=b[0]-MID,dy=b[1]-MID,d=hyp(dx,dy);if(d<430)return;const q=Math.atan2(dy,dx),n=S.p.length;for(let i=0;i<Math.max(2,n);i++){const a=this.arc({p:S.p.length>1?S.p:[S.p[0],{o:0}]},i),off=Math.atan2(Math.sin(q-a.mid),Math.cos(q-a.mid));if(Math.abs(off)>a.span/2+.001)continue;const p=S.p[i],miss=p&&!p.out&&Math.abs(Math.atan2(Math.sin(q-a.at),Math.cos(q-a.at)))>a.half+.07;if(miss){if(--p.l<=0)p.out=S.t;if(alive(S.p)<2)S.done=1;this.ball(S);return}const nx=dx/d,ny=dy/d,v=b[2]*nx+b[3]*ny,spin=p&&!p.out?Math.atan2(Math.sin(q-a.at),Math.cos(q-a.at))*1.6:R(-.4,.4),vx=b[2]-2*v*nx,vy=b[3]-2*v*ny,s=Math.sin(spin),c=Math.cos(spin);b[2]=vx*c-vy*s;b[3]=vx*s+vy*c;if(b[2]*nx+b[3]*ny>-60){b[2]-=nx*150;b[3]-=ny*150}const m=hyp(b[2],b[3])/270;b[2]/=m;b[3]/=m;b[0]=MID+nx*428;b[1]=MID+ny*428;return}},
 bot(S,i){const a=this.arc(S,i),b=S.b,q=Math.atan2(b[1]-MID,b[0]-MID),off=Math.atan2(Math.sin(q-a.at),Math.cos(q-a.at)),m=hyp(b[0]-MID,b[1]-MID)>180+i*14?cl(off*3,-1,1):0;return{x:-Math.sin(a.at)*m,y:Math.cos(a.at)*m}},
 draw(g,S){disc(g,MID,MID,460,'#123a4a');ring(g,MID,MID,120,'#ffffff20',6);S.p.forEach((p,i)=>{const a=this.arc(S,i);g.lineCap='round';g.beginPath();g.arc(MID,MID,462,a.mid-a.span/2+.03,a.mid+a.span/2-.03);g.strokeStyle=COL[i]+'55';g.lineWidth=16;g.stroke();if(!p.out){g.beginPath();g.arc(MID,MID,444,a.at-a.half,a.at+a.half);g.strokeStyle=COL[i];g.lineWidth=30;g.stroke();text(g,'♥'.repeat(p.l),MID+Math.cos(a.mid)*370,MID+Math.sin(a.mid)*370,30,COL[i])}});disc(g,S.b[0],S.b[1],20,'#fff')},rank:lastRank},

{id:'ink',ic:'A',n:['True Colour','Doğru Renk'],d:['Tap only when the word and its colour agree.','Yazı ile rengi aynıysa dokun.'],t:90,
 init(S,n){S.pts=Array(n).fill(0);S.k=0;this.next(S,n)},
 next(S,n){S.w=R(0,3)|0;S.c=Math.random()<.45?S.w:(S.w+1+(R(0,2)|0))%3;S.age=0;S.did=Array(n).fill(0);S.first=-1},
 step(S,dt,I,n){S.age+=dt;S.did.forEach((v,i)=>{if(v||!I[i].press)return;if(S.w===S.c){if(S.first<0){S.first=i;S.pts[i]+=2;S.did[i]=1}else{S.pts[i]++;S.did[i]=1}}else{S.pts[i]--;S.did[i]=-1}});if(S.age>(S.first>=0?Math.min(S.age,1.4):1.7)||S.age>2.2){if(++S.k>=14)S.done=1;else this.next(S,n)}},
 bot(S,i){return{down:S.w===S.c&&!S.did[i]&&S.age>.5+i*.07+(S.k%3)*.1}},
 draw(g,S,n){const C=['#ff4a3a','#37e05a','#4a8aff'],N=[t('RED','KIRMIZI'),t('GREEN','YEŞİL'),t('BLUE','MAVİ')];box(g,80,80,840,360,'#0d1024',40);text(g,N[S.w],MID,260,150,C[S.c]);S.pts.forEach((p,i)=>{const cols=Math.min(4,n),x=MID+((i%cols)-(Math.min(cols,n)-1)/2)*220,y=620+(i/cols|0)*220;blob(g,i,x,y,62);if(S.did[i])text(g,S.did[i]>0?'✓':'✗',x+60,y-55,60,S.did[i]>0?'#37e05a':'#ff4a3a');text(g,''+p,x,y+100,48,'#ffcf4d')})},
 rank(S,n){return by(n,i=>S.pts[i])}},

{id:'tug',ic:'↔',n:['Tug of War','Halat Çekme'],d:['Two teams. Tap as fast as you can.','İki takım. Olabildiğince hızlı dokun.'],t:20,
 init(S,n){S.x=0;S.c=Array(n).fill(0)},
 step(S,dt,I,n){S.t+=dt;const k=[Math.ceil(n/2),Math.floor(n/2)];I.forEach((c,i)=>{if(c.press){S.c[i]++;S.x+=(i&1?1:-1)*9/k[i&1]}});if(Math.abs(S.x)>=300||S.t>=this.t)S.done=1},
 bot(S,i){return{down:((S.t*(5.2+(i%3)*.5)+i*.3)%1)<.5}},
 draw(g,S,n){box(g,20,MID-170,480,340,'#1d2c5a',30);box(g,500,MID-170,480,340,'#5a1d2a',30);box(g,MID-3,MID-200,6,400,'#fff6',2);box(g,110+S.x,MID-8,780,16,'#c8a05a',6);box(g,MID+S.x-18,MID-34,36,68,'#ffcf4d',8);for(let i=0;i<n;i++){const s=i&1?1:-1,k=i>>1,x=MID+S.x+s*(150+k*75);blob(g,i,x,MID,44,s<0?0:Math.PI);text(g,''+S.c[i],x,MID+90+(k&1)*40,30,COL[i])}},
 rank(S,n){const w=S.x<0?0:1;return by(n,i=>((i&1)===w?1000:0)+S.c[i])}},

{id:'fish',ic:'⌒',n:['Quick Bite','Oltaya Vurdu'],d:['Tap when your float goes under. A twitch is not a bite.','Şamandıran batınca dokun. Titreme vurma değil.'],t:40,
 init(S,n){S.b=Array.from({length:n},()=>({w:R(1,4),bite:0,twitch:0,pts:0,miss:0}))},
 step(S,dt,I){S.t+=dt;S.b.forEach((b,i)=>{b.miss=Math.max(0,b.miss-dt);b.twitch=Math.max(0,b.twitch-dt);if(b.bite>0){b.bite-=dt;if(I[i].press){b.pts++;b.bite=0;b.w=R(1.2,4)}else if(b.bite<=0)b.w=R(1.2,4);return}b.w-=dt;if(I[i].press&&b.miss<=0){b.miss=1.2;b.w=Math.max(b.w,1.5)}if(b.w<=0){if(Math.random()<.4){b.twitch=.3;b.w=R(.7,2)}else b.bite=.75}});if(S.t>=this.t)S.done=1},
 bot(S,i){const b=S.b[i];return{down:b.bite>0&&b.bite<.45-i*.02}},
 draw(g,S,n){box(g,20,20,960,960,'#17607a',40);const p=n>1?seats(n,300):[[MID,MID]];S.b.forEach((b,i)=>{const[x,y]=p[i],d=b.bite>0;for(let k=1;k<4;k++)ring(g,x,y,30*k+(d?Math.sin(S.t*20)*8:Math.sin(S.t*2+i+k)*4),'#ffffff22',4);if(d){disc(g,x,y+14,24,'#0d1024');text(g,'!',x,y-50,80,'#ffcf4d')}else{const j=b.twitch>0?Math.sin(S.t*50)*8:0;disc(g,x+j,y,28,'#fff');disc(g,x+j,y-12,20,COL[i])}text(g,(i+1)+' · '+b.pts,x,y+95,36,COL[i]);if(b.miss>0)text(g,'✗',x+50,y-40,44,'#ff5a4a')})},
 rank(S,n){return by(n,i=>S.b[i].pts)}},

{id:'aim',ic:'⊕',n:['Steady Aim','Nişancı'],d:['Your sight sways. Tap to shoot. Five arrows.','Nişangâh salınır. Dokun, at. Beş ok.'],t:45,
 init(S,n){S.b=Array.from({length:n},(_,i)=>({ph:R(0,TAU),q:R(0,TAU),left:5,pts:0,w:1,hit:[]}))},
 sight(b){return[MID+Math.sin(b.ph*1.3)*250+Math.sin(b.q*2.9)*70,MID+Math.cos(b.ph*1.9)*220+Math.cos(b.q*2.3)*80]},
 step(S,dt,I){S.t+=dt;S.b.forEach((b,i)=>{b.w-=dt;b.ph+=dt*(1+i*.02);b.q+=dt;if(I[i].press&&b.left&&b.w<=0){const[x,y]=this.sight(b),s=Math.max(0,10-(hyp(x-MID,y-MID)/36|0));b.pts+=s;b.hit.push([x|0,y|0]);b.left--;b.w=.9}});if(S.b.every(b=>!b.left)||S.t>this.t)S.done=1},
 bot(S,i){const b=S.b[i],[x,y]=this.sight(b);return{down:b.w<=0&&hyp(x-MID,y-MID)<60+i*22&&Math.random()<.2}},
 draw(g,S,n){['#eee','#333','#3a7ad8','#d8342c','#ffcf4d'].forEach((c,k)=>disc(g,MID,MID,360-k*72,c));S.b.forEach((b,i)=>{for(const[x,y]of b.hit){disc(g,x,y,9,COL[i]);ring(g,x,y,9,'#fff',3)}if(b.left){const[x,y]=this.sight(b);ring(g,x,y,28,COL[i],7);disc(g,x,y,5,COL[i])}text(g,(i+1)+': '+b.pts,MID+(i%4-(Math.min(4,n)-1)/2)*200,i<4?60:940,36,COL[i])})},
 rank(S,n){return by(n,i=>S.b[i].pts)}},
{id:'cat',ic:'≋',n:['Sleeping Cat','Uyuyan Kedi'],d:['In turn, tap to take a fish. One of them wakes the cat.','Sırayla dokun, balık al. Biri kediyi uyandırır.'],t:90,
 init(S,n){S.out=Array(n).fill(0);S.who=0;this.fill(S,n)},
 fill(S,n){S.left=Math.max(3,2+S.out.filter(v=>!v).length);S.bad=R(0,S.left)|0;S.wait=0;S.age=0;S.woke=0},
 step(S,dt,I,n){S.t+=dt;if(S.wait>0){S.wait-=dt;if(S.wait<=0){if(S.woke){if(S.out.filter(v=>!v).length<(n>1?2:1)){S.done=1;return}this.turn(S,n);this.fill(S,n)}}return}S.age+=dt;if(I[S.who].press&&S.age>.35||S.age>4){if(S.bad===0){S.woke=1;S.out[S.who]=S.t;S.wait=1.6}else{S.bad--;S.left--;S.wait=.25;this.turn(S,n)}}},
 turn(S,n){for(let k=1;k<=n;k++){const i=(S.who+k)%n;if(!S.out[i]){S.who=i;break}}S.age=0},
 bot(S,i){return{down:S.who===i&&S.age>.6+(i%3)*.25}},
 draw(g,S,n){box(g,20,20,960,960,'#3a2c4a',40);const x=MID,y=430;disc(g,x,y+40,190,'#0004');disc(g,x,y+20,180,'#e0913a');disc(g,x,y-60,110,'#eda24a');for(const s of[-1,1]){g.beginPath();g.moveTo(x+s*40,y-150);g.lineTo(x+s*105,y-200);g.lineTo(x+s*100,y-100);g.closePath();g.fillStyle='#eda24a';g.fill();if(S.woke){disc(g,x+s*45,y-70,24,'#fff');disc(g,x+s*45,y-70,9,'#111')}else{g.beginPath();g.arc(x+s*45,y-75,22,.15*Math.PI,.85*Math.PI);g.strokeStyle='#3a1c0a';g.lineWidth=7;g.stroke()}}disc(g,x,y-35,11,'#c8502a');text(g,S.woke?t('HISS!','TIS!'):'z z',x+190,y-170,S.woke?80:46,S.woke?'#ff6a5a':'#cfd6ff');for(let k=0;k<S.left;k++){const fx=MID+(k-(S.left-1)/2)*76;box(g,fx-28,660,48,26,'#7fd0ff',13);g.beginPath();g.moveTo(fx+16,673);g.lineTo(fx+36,658);g.lineTo(fx+36,688);g.closePath();g.fillStyle='#7fd0ff';g.fill()}S.out.forEach((o,i)=>{const px=MID+(i-(n-1)/2)*(860/Math.max(4,n));g.globalAlpha=o?.25:1;blob(g,i,px,820,i===S.who&&!S.woke?54:38);g.globalAlpha=1;if(i===S.who&&!S.woke&&!o)text(g,'▲',px,905,40,'#ffcf4d')})},rank(S,n){return by(n,i=>S.out[i]||1e9)}},

{id:'high',ic:'♠',n:['High Card','Büyük Kart'],d:['Tap once to change your card, unseen. The highest wins.','Kartını bir kez değiştirmek için dokun. En büyük kazanır.'],t:60,
 init(S,n){S.pts=Array(n).fill(0);S.k=0;this.deal(S,n)},
 deal(S,n){S.c=Array.from({length:n},()=>[1+(R(0,13)|0),R(0,4)|0]);S.swap=Array(n).fill(0);S.age=0;S.show=0},
 step(S,dt,I,n){S.t+=dt;if(S.show>0){S.show-=dt;if(S.show<=0){if(++S.k>=5){S.done=1;return}this.deal(S,n)}return}S.age+=dt;S.swap.forEach((v,i)=>{if(!v&&I[i].press&&S.age>.5){S.swap[i]=1;S.c[i]=[1+(R(0,13)|0),R(0,4)|0]}});if(S.age>3.2){const v=c=>c[0]===1?14:c[0],top=Math.max(...S.c.map(v));S.c.forEach((c,i)=>{if(v(c)===top)S.pts[i]++});S.show=1.8}},
 bot(S,i){const r=S.c[i][0];return{down:!S.swap[i]&&S.age>.8+i*.1&&r!==1&&r<8}},
 draw(g,S,n){box(g,20,20,960,960,'#17563a',40);const cols=n>4?4:n,rows=Math.ceil(n/cols);S.c.forEach((c,i)=>{const cw=920/cols,ch=760/rows,x=40+cw*(i%cols)+cw/2,y=120+ch*(i/cols|0)+ch/2,h=Math.min(ch-80,cw*1.35);card(g,x,y,h,c);blob(g,i,x-h*.3,y-h/2-6,28);text(g,''+S.pts[i],x+h*.3,y-h/2-6,40,'#ffcf4d');if(S.swap[i])text(g,'⟲',x,y+h/2+30,40,'#fff')});text(g,S.show>0?'':''+Math.max(1,Math.ceil(3.2-S.age)),MID,65,60,'#fff')},
 rank(S,n){return by(n,i=>S.pts[i])}},

{id:'updown',ic:'↕',n:['Higher or Lower','Alt mı Üst mü'],d:['Will the next card be higher? Tap for yes, wait for no.','Sıradaki kart büyük mü? Evetse dokun, değilse bekle.'],t:60,
 init(S,n){S.pts=Array(n).fill(0);S.k=0;S.c=[2+(R(0,11)|0),R(0,4)|0];this.ask(S,n)},
 ask(S,n){S.yes=Array(n).fill(0);S.age=0;S.show=0;S.next=null},
 step(S,dt,I,n){S.t+=dt;if(S.show>0){S.show-=dt;if(S.show<=0){S.c=S.next;if(++S.k>=8){S.done=1;return}this.ask(S,n)}return}S.age+=dt;S.yes.forEach((v,i)=>{if(I[i].press)S.yes[i]=1});if(S.age>3){let r;do r=1+(R(0,13)|0);while(r===S.c[0]);S.next=[r,R(0,4)|0];const up=r>S.c[0];S.yes.forEach((v,i)=>{if(!!v===up)S.pts[i]++});S.show=1.5}},
 bot(S,i){return{down:!S.yes[i]&&S.age>.6+i*.12&&(S.c[0]<7||S.c[0]===7&&i%2===0)}},
 draw(g,S,n){box(g,20,20,960,960,'#1d2c5a',40);card(g,MID-170,370,380,S.c);card(g,MID+170,370,380,S.next);if(!S.next)text(g,''+Math.max(1,Math.ceil(3-S.age)),MID+170,370,90,'#fff');S.pts.forEach((p,i)=>{const cols=Math.min(4,n),x=MID+((i%cols)-(cols-1)/2)*220,y=720+(i/cols|0)*160;blob(g,i,x-40,y,46);text(g,S.yes[i]?'▲':'▼',x+35,y,46,S.yes[i]?'#37e05a':'#ff8a5a');text(g,''+p,x,y+80,40,'#ffcf4d')})},
 rank(S,n){return by(n,i=>S.pts[i])}},

{id:'snap',ic:'♦',n:['Snap','Kart Kapmaca'],d:['Tap when two cards of the same number come in a row.','Aynı sayı üst üste gelince dokun.'],t:60,
 init(S,n){S.pts=Array(n).fill(0);S.k=0;S.a=null;S.b=[1+(R(0,13)|0),R(0,4)|0];S.age=0;S.taken=0;S.said=Array(n).fill(0);S.pairs=0},
 step(S,dt,I,n){S.t+=dt;S.age+=dt;const pair=S.a&&S.a[0]===S.b[0];S.said.forEach((v,i)=>{S.said[i]=Math.max(0,v-dt);if(!I[i].press||v>0)return;if(pair&&!S.taken){S.pts[i]+=2;S.taken=i+1}else if(!pair){S.pts[i]--;S.said[i]=1}});if(S.age>(pair?1.5:.95)){if(pair&&++S.pairs>=6||++S.k>=40){S.done=1;return}S.a=S.b;S.b=Math.random()<.28?[S.a[0],(S.a[1]+1+(R(0,3)|0))%4]:[1+(S.a[0]+(R(0,12)|0))%13,R(0,4)|0];S.age=0;S.taken=0}},
 bot(S,i){return{down:!!S.a&&S.a[0]===S.b[0]&&!S.taken&&S.age>.45+i*.08+(S.k%4)*.07}},
 draw(g,S,n){box(g,20,20,960,960,'#5a1d2a',40);if(S.a)card(g,MID-150,380,360,S.a);card(g,MID+(S.a?150:0),380,360,S.b);if(S.taken){blob(g,S.taken-1,MID,120,62);text(g,'+2',MID+120,120,60,'#37e05a')}S.pts.forEach((p,i)=>{const cols=Math.min(4,n),x=MID+((i%cols)-(cols-1)/2)*220,y=720+(i/cols|0)*160;blob(g,i,x,y,48);if(S.said[i]>0)text(g,'✗',x+55,y-40,50,'#ff4a3a');text(g,''+p,x,y+82,42,'#ffcf4d')})},
 rank(S,n){return by(n,i=>S.pts[i])}}
];
if(typeof module!=='undefined')module.exports={GAMES};
