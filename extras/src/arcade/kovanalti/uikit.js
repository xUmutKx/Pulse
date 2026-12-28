'use strict';
// Kovan Altı: our own lettering, papers, frames, buttons and icons, all painted on the canvas.
// ---------- lettering: every letter is drawn from strokes on a 4x6 grid (x y pairs)
const GLYPH={A:'062046 1434',B:'06003041423303 3344453606',C:'4130100105163645',D:'06002042443606',E:'40000646 0333',F:'400006 0333',G:'41301001051636454323',H:'0006 4046 0343',I:'1030 2026 1636',J:'4045361605',K:'0006 400346',L:'000646',M:'0600234046',N:'06004640',O:'103041453616050110',P:'06003041423303',Q:'103041453616050110 2446',R:'06003041423303 2346',S:'413010010213334445361605',T:'0040 2026',U:'000516364540',V:'002640',W:'0016233640',X:'0046 4006',Y:'002340 2326',Z:'00400646',
'0':'103041453616050110','1':'112026 1636','2':'01103041420646','3':'01103041423313 334445361605','4':'36300444','5':'400003334445361605','6':'3010010516364544331304','7':'004016','8':'130201103041423313 1304051636454433','9':'42331302011030414536 16',
'.':'2526','!':'2024 2526','?':'01103041422324 2526','-':'1333',':':'2122 2425','/':'0640','+':'2125 0343',',':'2517',"'":'2021','’':'2021','(':'30121436',')':'10323416'};
const ACC={'Ç':['C','ced'],'Ğ':['G','breve'],'İ':['I','dot'],'Ö':['O','two'],'Ş':['S','ced'],'Ü':['U','two'],'Â':['A','hat'],'Î':['I','hat'],'Û':['U','hat']};
const NARROW={I:.62,'1':.7,'.':.3,',':.4,'!':.3,':':.3,"'":.3,'’':.3,'(':.6,')':.6,'-':.6,' ':.55};
const upper=s=>String(s).toLocaleUpperCase(TR?'tr':'en');
const glyphW=c=>{const base=ACC[c]?ACC[c][0]:c;return NARROW[base]!==undefined?NARROW[base]:1};
function textW(s,h){const u=h/6;let w=0;for(const c of upper(s))w+=(glyphW(c)*4+1.5)*u;return Math.max(0,w-1.5*u)}
function inkLine(g,pts,u,seed){g.beginPath();for(let i=0;i<pts.length;i++){const jx=(hash(seed,i,3)-.5)*u*.32,jy=(hash(seed,i,5)-.5)*u*.32;const x=pts[i][0]+jx,y=pts[i][1]+jy;i?g.lineTo(x,y):g.moveTo(x,y)}g.stroke()}
// (x,y): left of the baseline box top; h: cap height. align: 0 left, .5 centre, 1 right
function letter(g,s,x,y,h,col,align,edge){s=upper(s);const u=h/6;let cx=x-textW(s,h)*(align||0);g.lineCap='round';g.lineJoin='round';let n=0;
  for(const ch of s){const a=ACC[ch],base=a?a[0]:ch,wd=glyphW(ch),src=GLYPH[base];const strokes=[];
    if(src)for(const st of src.split(' ')){const p=[];for(let i=0;i+1<st.length;i+=2){let gx=+st[i],gy=+st[i+1];if(base==='I')gx=(gx-1)*1.24+.0;else if(wd<1)gx=(gx-2)*.5+wd*2;p.push([cx+gx*u,y+gy*u])}if(p.length)strokes.push(p)}
    if(a){const m=cx+wd*2*u;if(a[1]==='ced')strokes.push([[m,y+6*u],[m+u*.4,y+7*u],[m-u*.7,y+7.6*u]]);else if(a[1]==='breve')strokes.push([[m-u,y-2*u],[m,y-1.2*u],[m+u,y-2*u]]);else if(a[1]==='dot')strokes.push([[m,y-1.7*u],[m,y-1.5*u]]);else if(a[1]==='hat')strokes.push([[m-u,y-1*u],[m,y-2*u],[m+u,y-1*u]]);else strokes.push([[m-u,y-1.7*u],[m-u,y-1.5*u]],[[m+u,y-1.7*u],[m+u,y-1.5*u]])}
    if(edge){g.strokeStyle=edge;g.lineWidth=u*2.1;for(const p of strokes)inkLine(g,p,u,n)}
    g.strokeStyle=col;g.lineWidth=u*1.02;for(const p of strokes)inkLine(g,p,u,n);
    g.lineWidth=u*.45;for(const p of strokes){g.beginPath();g.moveTo(p[0][0]+u*.18,p[0][1]-u*.12);g.lineTo(p[p.length>1?1:0][0]+u*.12,p[p.length>1?1:0][1]-u*.1);g.stroke()}
    cx+=(wd*4+1.5)*u;n++}}
const fitH=(s,h,max)=>{const w=textW(s,h);return w>max?h*max/w:h};
// ---------- papers
const TEX={};
function tex(name){if(TEX[name])return TEX[name];const c=document.createElement('canvas');c.width=c.height=256;const g=c.getContext('2d');let k=name.length*97;const r=()=>hash(k++,11,name.charCodeAt(0));
  const base={wax:'#241a18',wood:'#4a2f1a',paper:'#d9c6a0',gold:'#8a5a18',night:'#141622'}[name];g.fillStyle=base;g.fillRect(0,0,256,256);
  const dot=(x,y,rx,ry,col,a)=>{g.fillStyle=col;g.globalAlpha=a;for(const ox of[-256,0,256])for(const oy of[-256,0,256]){g.beginPath();g.ellipse(x+ox,y+oy,rx,ry,0,0,TAU);g.fill()}};
  for(let i=0;i<60;i++)dot(r()*256,r()*256,10+r()*34,8+r()*24,r()<.5?(name==='paper'?'#8a6a38':'#000000'):(name==='paper'?'#f8e8c0':'#c89060'),name==='paper'?.04+r()*.04:.05+r()*.05);
  for(let i=0;i<1400;i++)dot(r()*256,r()*256,.5+r()*1.3,.5+r(),r()<.6?'#000000':'#fff0d0',.06+r()*.16);
  g.globalAlpha=1;
  if(name==='wood'||name==='gold')for(let i=0;i<34;i++){const y=r()*256,a=1+r()*5;g.strokeStyle=r()<.6?'#1c0e06':'#d8a860';g.globalAlpha=.12+r()*.22;g.lineWidth=.6+r()*1.8;for(const oy of[-256,0,256]){g.beginPath();g.moveTo(0,y+oy);g.bezierCurveTo(70,y+oy+a*3,170,y+oy-a*3,256,y+oy);g.stroke()}if(i<5){g.beginPath();g.ellipse(r()*256,r()*256,9+r()*8,3+r()*3,0,0,TAU);g.stroke()}}
  else{for(let i=0;i<150;i++){const x=r()*256,y=r()*256,a=r()*TAU,l=4+r()*13;g.strokeStyle=name==='paper'?'#6a4a20':'#e8c890';g.globalAlpha=.08+r()*.12;g.lineWidth=.7;g.beginPath();g.moveTo(x,y);g.quadraticCurveTo(x+Math.cos(a+.6)*l*.6,y+Math.sin(a+.6)*l*.6,x+Math.cos(a)*l,y+Math.sin(a)*l);g.stroke()}
    if(name==='wax'){g.strokeStyle='#e8a848';g.globalAlpha=.07;g.lineWidth=1.4;const R=18.475;for(let j=0;j<9;j++)for(let i=0;i<9;i++){const x=i*32+(j%2)*16,y=j*28.44;g.beginPath();for(let q=0;q<7;q++){const a=q*TAU/6+TAU/12;q?g.lineTo(x+Math.cos(a)*R,y+Math.sin(a)*R):g.moveTo(x+Math.cos(a)*R,y+Math.sin(a)*R)}g.stroke()}}}
  g.globalAlpha=1;return TEX[name]=c}
const PATS=new WeakMap(); // weak: the room's painted pieces are thrown away and must take their patterns along
function pat(g,name){let m=PATS.get(g);if(!m)PATS.set(g,m={});return m[name]||(m[name]=g.createPattern(tex(name),'repeat'))}
// a hand-cut outline: a rectangle with rounded, unsteady edges
function roughPath(g,x,y,w,h,r,seed,amp){amp=amp===undefined?2:amp;const pts=[];const side=(x0,y0,x1,y1,nx,ny)=>{const n=Math.max(2,Math.round(Math.hypot(x1-x0,y1-y0)/26));for(let i=0;i<n;i++){const k=i/n,j=(hash(seed,pts.length,7)-.5)*amp*2;pts.push([x0+(x1-x0)*k+nx*j,y0+(y1-y0)*k+ny*j])}};
  side(x+r,y,x+w-r,y,0,1);pts.push([x+w-r,y]);side(x+w,y+r,x+w,y+h-r,1,0);pts.push([x+w,y+h-r]);side(x+w-r,y+h,x+r,y+h,0,1);pts.push([x+r,y+h]);side(x,y+h-r,x,y+r,1,0);pts.push([x,y+r]);
  g.beginPath();g.moveTo((pts[pts.length-1][0]+pts[0][0])/2,(pts[pts.length-1][1]+pts[0][1])/2);for(let i=0;i<pts.length;i++){const a=pts[i],b=pts[(i+1)%pts.length];g.quadraticCurveTo(a[0],a[1],(a[0]+b[0])/2,(a[1]+b[1])/2)}g.closePath()}
function comb(g,x,y,r,f,s){g.beginPath();for(let i=0;i<7;i++){const a=i*TAU/6+TAU/12;i?g.lineTo(x+Math.cos(a)*r,y+Math.sin(a)*r):g.moveTo(x+Math.cos(a)*r,y+Math.sin(a)*r)}if(f){g.fillStyle=f;g.fill()}if(s){g.strokeStyle=s;g.lineWidth=1.3;g.stroke()}}
// a hand-turned circle
function roughCircle(g,x,y,r,seed,amp){const n=14,p=[];for(let i=0;i<n;i++){const a=i*TAU/n,q=r+(hash(seed,i,7)-.5)*amp*2;p.push([x+Math.cos(a)*q,y+Math.sin(a)*q])}g.beginPath();g.moveTo((p[n-1][0]+p[0][0])/2,(p[n-1][1]+p[0][1])/2);for(let i=0;i<n;i++){const a=p[i],b=p[(i+1)%n],k=1.02;g.quadraticCurveTo(x+(a[0]-x)*k,y+(a[1]-y)*k,(a[0]+b[0])/2,(a[1]+b[1])/2)}g.closePath()}
// the great frame of a panel: paper, double ink, comb corners, honey drips, a bee asleep on top
function frame9(g,x,y,w,h,paper,seed){g.save();g.shadowColor='#000c';g.shadowBlur=22;g.shadowOffsetY=8;roughPath(g,x,y,w,h,16,seed,2.4);g.fillStyle='#000';g.fill();g.restore();
  roughPath(g,x,y,w,h,16,seed,2.4);g.fillStyle=pat(g,paper||'wax');g.fill();
  const q=g.createRadialGradient(x+w/2,y+h*.3,10,x+w/2,y+h/2,Math.max(w,h)*.72);q.addColorStop(0,paper==='paper'?'#fff4d030':'#ffb05018');q.addColorStop(1,'#00000090');g.fillStyle=q;g.fill();
  g.strokeStyle='#0d0806';g.lineWidth=6;g.stroke();g.strokeStyle='#c89848';g.lineWidth=2.2;g.stroke();roughPath(g,x+7,y+7,w-14,h-14,11,seed+9,1.6);g.strokeStyle=paper==='paper'?'#6a4a2090':'#c8984855';g.lineWidth=1.1;g.stroke();
  for(const[cx,cy,dx,dy]of[[x,y,1,1],[x+w,y,-1,1],[x,y+h,1,-1],[x+w,y+h,-1,-1]]){comb(g,cx+dx*8,cy+dy*8,9,'#e0a838','#3a2208');comb(g,cx+dx*23,cy+dy*7,7,'#a87820','#3a2208');comb(g,cx+dx*8,cy+dy*23,6,'#7a5416','#3a2208');ell(g,cx+dx*6,cy+dy*6,2.4,1.6,'#fff0c0')}
  for(let i=0;i<3;i++){const dx=x+w*(.16+i*.31+hash(seed,i,1)*.08),l=7+hash(seed,i,2)*15;g.beginPath();g.moveTo(dx-7,y+1);g.quadraticCurveTo(dx-2,y+4,dx-2.4,y+l);g.arc(dx,y+l,3,Math.PI,0,true);g.quadraticCurveTo(dx+2,y+4,dx+7,y+1);g.fillStyle='#e0a030';g.fill();ell(g,dx-.8,y+l-.5,.9,1.6,'#fff0c0')}}
function sleeper(g,x,y,time){const b=Math.sin(time*2)*.8;ell(g,x-9,y-6,12,8+b*.4,'#1a1410','#e8c880',1.2);for(const d of[-13,-7])line(g,[x+d,y-13,x+d+2,y+1],'#e8a838',2.6);ell(g,x+7,y-7,8,7.5,'#161210','#e8c880',1.2);curve(g,x+3,y-8,x+7,y-6,x+11,y-8,'#fff2cc',1.3);curve(g,x+7,y-13,x+12,y-21,x+18,y-18,'#e8c880',1);wing(g,x-8,y-12,14,-2.5+b*.05,.7)}
// a plank of a button
function plank(g,x,y,w,h,kind,seed,focus){g.save();g.shadowColor='#000a';g.shadowBlur=8;g.shadowOffsetY=3;roughPath(g,x,y,w,h,Math.min(14,h/3),seed,1.4);g.fillStyle='#000';g.fill();g.restore();roughPath(g,x,y,w,h,Math.min(14,h/3),seed,1.4);g.fillStyle=pat(g,kind==='go'?'gold':kind==='off'?'night':'wood');g.fill();
  const q=g.createLinearGradient(0,y,0,y+h);q.addColorStop(0,'#ffffff24');q.addColorStop(.5,'#ffffff00');q.addColorStop(1,'#00000066');g.fillStyle=q;g.fill();g.strokeStyle='#140a04';g.lineWidth=4;g.stroke();g.strokeStyle=focus?'#fff0b0':kind==='go'?'#ffd070':kind==='off'?'#4a4a5a':'#a87c44';g.lineWidth=focus?2.4:1.4;g.stroke();
  if(kind!=='off')for(const px of[x+7,x+w-7]){ell(g,px,y+h/2,2.4,2.4,'#2a1808','#e8c070',.8)}}
// ---------- icons, each drawn by hand in a box of 24 around (0,0)
function icon(g,name,x,y,s,col){g.save();g.translate(x,y);g.scale(s/24,s/24);col=col||'#f4e4c0';const L_=(p,w,c)=>line(g,p,c||col,w||2),C=(a,b,c,d,e,f,w,co)=>curve(g,a,b,c,d,e,f,co||col,w||2),E=(a,b,c,d,f,s_,w,r)=>ell(g,a,b,c,d,f,s_,w,r);
  switch(name){
  case'jump':wing(g,-2,3,13,-2.5,.9);wing(g,2,3,13,-.64,.9);L_([0,9,0,-7],2.6);L_([-5,-3,0,-9,5,-3],2.6);break;
  case'needle':L_([-8,8,9,-9],2.6);L_([5,-9,10,-10,9,-5],1.6);L_([-8,2,-2,8],2.8,'#e8a838');L_([-10,10,-7,7],4,'#a8783a');break;
  case'dash':C(-11,-4,-2,-8,9,-3,2.4);C(-9,2,1,-1,11,3,2.4);C(-6,8,0,6,6,9,2);L_([5,-7,10,-3,4,0],2);break;
  case'drop':g.beginPath();g.moveTo(0,-11);g.bezierCurveTo(3,-4,8,0,8,4);g.arc(0,4,8,0,Math.PI);g.bezierCurveTo(-8,0,-3,-4,0,-11);g.fillStyle='#e8a838';g.fill();g.strokeStyle=col;g.lineWidth=1.8;g.stroke();C(-4,3,-4,8,0,9,1.6,'#fff4d0');break;
  case'map':poly(g,[-11,-7,-4,-10,4,-6,11,-9,11,7,4,10,-4,6,-11,9],'#d9c6a0','#5a3a18',1.4);L_([-4,-10,-4,6],1,'#8a6a38');L_([4,-6,4,10],1,'#8a6a38');C(-8,3,-3,-6,2,1,1.6,'#a0301c');L_([5,-2,9,2],1.6,'#a0301c');L_([9,-2,5,2],1.6,'#a0301c');break;
  case'pause':for(const d of[-4,4]){roughPath(g,d-2.6,-9,5.2,18,2,d+9,.8);g.fillStyle=col;g.fill()}break;
  case'pollen':for(let i=0;i<8;i++){const a=i*TAU/8;L_([Math.cos(a)*6,Math.sin(a)*6,Math.cos(a)*10,Math.sin(a)*10],1.6,'#ffd860')}E(0,0,6.5,6.5,'#ffd860','#8a5a10',1.2);E(-2,-2,1.8,1.4,'#fff6c8');E(2,2,1,1,'#b88820');break;
  case'cell':comb(g,0,0,10,'#ffb838','#fff0c0');comb(g,0,0,5,'#e09020');E(-3,-4,2,1.4,'#fff6d0');break;
  case'bench':L_([-10,1,10,1],3);L_([-8,2,-9,9],2.4);L_([8,2,9,9],2.4);C(-10,1,-13,-9,-5,-9,2);comb(g,2,-4,4,'#e8a838');break;
  case'lantern':C(-6,-6,0,-13,6,-6,1.8);E(0,1,6,8,'#c8ffe0','#2a6a4a',1.6);L_([-6,-6,6,-6],2.4);L_([-4,9,4,9],2.4);L_([0,-4,0,7],1,'#2a6a4a');break;
  case'shell':E(-1,0,9,9,'#8a5a70',col,1.8);E(0,0,5.5,5.5,null,col,1.4);E(1,0,2,2,col);C(-10,9,0,7,10,9,2);L_([8,6,10,-4],1.4);E(10,-5,1.6,1.6,col);break;
  case'hammer':L_([-8,9,3,-2],3.4,'#a8783a');poly(g,[-1,-9,7,-11,11,-3,8,0,6,-4,3,-1,-3,-7],'#9aa2b8',col,1.4);break;
  case'quill':C(-8,9,-2,-6,10,-10,2.2);C(-6,6,8,4,10,-10,1.4);for(let i=0;i<4;i++)L_([-3+i*3,2-i*3,2+i*2.4,2-i*2],1);E(-9,10,2.4,1.4,'#3a2a70');break;
  case'beetle':E(0,3,7,8,'#2a1418',col,1.6);L_([0,-4,0,11],1.2);E(0,-7,4,3.4,'#2a1418',col,1.4);C(-2,-9,-9,-10,-7,-3,2,'#ff7a6a');C(2,-9,9,-10,7,-3,2,'#ff7a6a');for(const d of[-1,1])for(const k of[0,4,8])L_([d*7,k-1,d*11,k+1],1.4);break;
  case'check':L_([-9,1,-3,8,10,-8],3.4);break;case'next':L_([-4,-8,6,0,-4,8],3.2);break;case'back':L_([4,-8,-6,0,4,8],3.2);break;
  case'lock':C(-5,-1,-5,-11,0,-10,2.2);C(0,-10,5,-11,5,-1,2.2);roughPath(g,-8,-2,16,12,3,4,.6);g.fillStyle=col;g.fill();E(0,3,2,2,'#2a1808');break;
  case'sound':case'mute':poly(g,[-10,-3,-5,-3,1,-9,1,9,-5,3,-10,3],col);if(name==='sound'){C(4,-5,8,0,4,5,2);C(7,-8,13,0,7,8,2)}else{L_([4,-4,11,4],2.4);L_([11,-4,4,4],2.4)}break;
  case'home':poly(g,[-10,0,0,-10,10,0,7,0,7,9,-7,9,-7,0],'#c89040','#fff0c0',1.6);comb(g,0,4,3.4,'#3a2208');break;
  case'book':poly(g,[-10,-8,0,-5,10,-8,10,7,0,10,-10,7],'#d9c6a0','#5a3a18',1.4);L_([0,-5,0,10],1.6,'#5a3a18');for(const k of[-2,2,5]){L_([-7,k-2,-3,k-1],1,'#5a3a18');L_([3,k-1,7,k-2],1,'#5a3a18')}break;
  case'memory':E(0,0,10,10,'#2a2248','#d0b0ff',1.6);C(-5,1,0,-9,5,1,1.6,'#e8d8ff');C(5,1,1,7,-2,3,1.6,'#e8d8ff');E(0,1,1.6,1.6,'#fff');break;
  case'crown':poly(g,[-10,7,-11,-6,-5,0,0,-10,5,0,11,-6,10,7],'#ffd060','#5a3a08',1.4);for(const d of[-6,0,6])E(d,3,1.6,1.6,'#a0301c');break;
  case'hand':C(-7,9,-10,0,-7,-2,2.4);for(let i=0;i<4;i++)C(-5+i*3.4,2,-5+i*3.4,-10+Math.abs(i-1.5)*2,-3+i*3.4,2,2.2);C(8,2,8,8,3,10,2.4);break;
  case'sleep':E(-2,3,8,6,'#1a1410',col,1.4);C(-5,2,-2,4,1,2,1.6,'#fff2cc');L_([4,-8,9,-8,4,-3,9,-3],1.8);break;
  case'heartp':comb(g,0,0,10,'#4a3010','#fff0c0');poly(g,[0,-10,8.6,-5,8.6,5,0,0],'#ffb838');break;
  case'notch':E(0,0,8,8,null,'#ffd880',3.4);E(0,0,8,8,null,'#5a3a08',1);E(-5,-6,1.6,1.6,'#fff');break;
  case'soul':E(0,2,8,9,'#284858','#a0e8ff',1.8);L_([-5,-9,5,-9],3,'#a8783a');E(0,4,5,4,'#e0f8ff');E(-3,-2,1.4,2,'#fff');break;
  case'wire':C(-10,6,0,-14,10,4,2.4,'#e0e6f4');C(-7,9,2,-8,11,9,1.8,'#c0c8d8');L_([-11,3,-6,10],3,'#a8783a');break;
  case'name':poly(g,[-8,-10,8,-9,7,10,-9,9],'#e8e0ff','#4a3870',1.4);for(const k of[-5,-1,3])L_([-5,k,4,k+1],1.4,'#4a3870');E(4,7,2.4,2.4,'#a0301c');break;
  case'larva':for(let i=0;i<4;i++)E(-7+i*4.6,4-(i===3?5:i),5,5.4,'#f0e8d0','#8a7a50',1);E(5,-3,1.2,1.6,'#1a1210');E(9,-3,1.2,1.6,'#1a1210');break;
  case'spell1':E(0,-4,6,6,'#302050','#d0b0ff',1.6);L_([0,-4,0,9],2.6,'#d0b0ff');L_([-5,4,0,10,5,4],2.4,'#d0b0ff');break;
  case'spell2':E(0,4,6,6,'#302050','#d0b0ff',1.6);L_([0,4,0,-9],2.6,'#d0b0ff');L_([-5,-4,0,-10,5,-4],2.4,'#d0b0ff');break;
  case'dif0':E(0,2,7,8,'#90e070','#2a5a18',1.4);C(0,-6,3,-11,8,-9,2);break;case'dif1':comb(g,0,0,10,'#ffb838','#5a3a08');break;case'dif2':poly(g,[0,-11,4,-3,11,-4,6,3,8,10,0,6,-8,10,-6,3,-11,-4,-4,-3],'#c83828','#ffd0a0',1.4);break;
  default:charmIcon(g,name,col)}
  g.restore()}
// thirty charms, thirty little medals
function charmIcon(g,id,col){const n=+String(id).slice(1)||1,hue=['#c8782c','#3f8a78','#8a5ab0','#b04858','#5a78b8','#8a8a38'][n%6];
  ell(g,0,0,11.5,11.5,'#20120a','#e8c070',1.6);ell(g,0,0,9,9,hue+'');ell(g,-3,-4,3,2,'#ffffff50');for(let i=0;i<(n%5)+4;i++){const a=i*TAU/((n%5)+4)+n;ell(g,Math.cos(a)*10.2,Math.sin(a)*10.2,1,1,'#fff0c0')}
  const c='#fff4d8',L_=(p,w)=>line(g,p,c,w||1.8),E=(a,b,r,r2,f)=>ell(g,a,b,r,r2||r,f?c:null,f?null:c,1.6),C=(a,b,d,e,f,h)=>curve(g,a,b,d,e,f,h,c,1.8);
  [()=>{L_([-6,6,6,-6],2);L_([2,-6,6,-6,6,-2])},()=>{for(const d of[[0,-4],[-4,3],[4,3]])E(d[0],d[1],2.4,2.4,1)},()=>{C(-6,5,-2,-8,6,-5);C(-4,6,2,-2,6,2)},()=>{for(let i=0;i<5;i++){const a=i*TAU/5;E(Math.cos(a)*5,Math.sin(a)*5,1.6,1.6,1)}E(0,0,2)},()=>{C(-6,-2,-6,7,0,7);C(0,7,6,7,6,-2);L_([-6,-2,6,-2])},()=>{L_([-6,3,1,-4]);L_([-2,6,5,-1]);L_([-6,-3,-3,-6])},()=>{L_([-4,-6,-4,3,4,3,4,6]);L_([-7,6,7,6])},()=>{C(-7,-2,0,-9,7,-2);C(-5,2,0,-4,5,2);E(0,5,1.6,1.6,1)},()=>{L_([-7,0,7,0]);L_([2,-5,7,0,2,5])},()=>{L_([-7,-4,2,-4]);L_([-7,4,2,4]);L_([0,-7,7,0,0,7])},
   ()=>{for(let i=0;i<6;i++){const a=i*TAU/6;L_([Math.cos(a)*2,Math.sin(a)*2,Math.cos(a)*7,Math.sin(a)*7],1.4)}},()=>{C(-7,4,-6,-8,6,-6);C(-7,4,2,2,6,-6)},()=>{for(const r of[2,5])E(0,2,r,r)},()=>{C(-5,6,-7,-3,0,-7);C(0,-7,7,-3,5,6);L_([-5,6,5,6])},()=>{L_([-6,6,3,-3]);E(4,-4,3,3,1)},()=>{for(const k of[-4,0,4])C(-7,k,-3,k-4,0,k);C(0,-4,3,0,7,-4)},()=>{C(-7,6,0,-12,4,-2);C(4,-2,5,4,0,2);E(6,6,1.4,1.4,1)},()=>{E(-3,2,4,4,1);E(4,-3,3,3);E(5,5,2,2,1)},()=>{L_([0,-7,0,4],3);L_([-5,1,0,7,5,1])},()=>{L_([-5,7,5,3,-5,-1,5,-5])},
   ()=>{comb(g,0,0,7,null,c);L_([0,-4,0,4]);L_([-4,0,4,0])},()=>{E(0,2,5,5);L_([-6,-5,0,-2,6,-5])},()=>{E(0,0,7,4);E(0,0,3,2)},()=>{C(-6,3,-3,-3,0,3);C(0,3,3,-3,6,3);L_([-6,6,6,6])},()=>{E(-4,0,3,2,1);E(4,0,3,2,1);C(-4,-2,0,-9,4,-2)},()=>{for(const r of[3,6,9])curve(g,0,-r*.8,r,0,0,r*.8,c,1.5)},()=>{E(0,0,6,6);L_([-3,0,-1,3,4,-3])},()=>{C(0,-7,8,3,0,7);C(0,-7,-8,3,0,7)},()=>{E(-2,0,4,4,1);E(3,0,4,4)},()=>{for(const k of[-4,0,4])L_([-6,k+2,0,k-2,6,k+2])}][(n-1)%30]()}
// ---------- wrapped writing in a quiet serif
const SERIF='"Palatino Linotype",Palatino,"Book Antiqua",Georgia,"Times New Roman",serif';
function wrap(g,text,w){const out=[];for(const para of String(text).split('\n')){let l='';for(const word of para.split(' ')){const n=l?l+' '+word:word;if(g.measureText(n).width>w&&l){out.push(l);l=word}else l=n}out.push(l)}return out}
