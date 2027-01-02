'use strict';
/* Two ways of seeing the same field: from above, flat; or solid, from behind the player's tank (all of it boxes, drawn with WebGL). */
const flat=$('flat'),g=flat.getContext('2d'),solidCv=$('solid');let W=0,H=0,DPR=1,cam={x:SIZE/2,y:SIZE/2};
/* skin tones and hats: 0 cap, 1 helmet, 2 beret, 3 crown, 4 bandana */
const SKIN=['#f3c79e','#e0a97a','#b57a4e','#7a4b2e'];
function fit(){DPR=Math.min(2,devicePixelRatio||1);W=innerWidth;H=innerHeight;for(const c of[flat,solidCv]){c.width=W*DPR;c.height=H*DPR}}
addEventListener('resize',fit);
const rgb=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16)/255);
const hidden=k=>k.i!==ME&&!visible(G.tanks[ME],k)&&!k.out;
const far=(o,by=VIEW)=>hyp(o.x-G.tanks[ME].x,o.y-G.tanks[ME].y)>by;
const near=(x,z)=>Math.abs(x-cam.x)<1100&&Math.abs(z-cam.y)<1300;
// ---------------------------------------------------------------- the solid view
const S3=(()=>{const gl=solidCv.getContext('webgl2',{antialias:true});if(!gl)return null;
  const VS=`#version 300 es
  layout(location=0) in vec3 p;layout(location=1) in vec3 n;layout(location=2) in vec3 at;layout(location=3) in vec3 sz;layout(location=4) in vec4 col;layout(location=5) in float rot;
  uniform mat4 vp;uniform vec3 eye;out vec3 c;
  void main(){float a=cos(rot),b=sin(rot);vec3 q=p*sz;vec3 w=vec3(q.x*a-q.z*b,q.y,q.x*b+q.z*a)+at;vec3 m=vec3(n.x*a-n.z*b,n.y,n.x*b+n.z*a);
  float l=.52+.48*max(dot(m,normalize(vec3(.4,1.,.55))),0.);float fog=clamp((length(w-eye)-1500.)/1700.,0.,.55);c=mix(col.rgb*l*(1.+col.a),vec3(.35,.5,.7),fog);gl_Position=vp*vec4(w,1.);}`;
  const FS=`#version 300 es
  precision mediump float;in vec3 c;out vec4 o;void main(){o=vec4(c,1.);}`;
  const sh=(ty,src)=>{const s=gl.createShader(ty);gl.shaderSource(s,src);gl.compileShader(s);return s},pr=gl.createProgram();gl.attachShader(pr,sh(gl.VERTEX_SHADER,VS));gl.attachShader(pr,sh(gl.FRAGMENT_SHADER,FS));gl.linkProgram(pr);if(!gl.getProgramParameter(pr,gl.LINK_STATUS))return null;gl.useProgram(pr);
  const cube=[];for(const[n,u,v]of[[[1,0,0],[0,1,0],[0,0,1]],[[-1,0,0],[0,0,1],[0,1,0]],[[0,1,0],[0,0,1],[1,0,0]],[[0,-1,0],[1,0,0],[0,0,1]],[[0,0,1],[1,0,0],[0,1,0]],[[0,0,-1],[0,1,0],[1,0,0]]])for(const[a,b]of[[-1,-1],[1,-1],[1,1],[-1,-1],[1,1],[-1,1]])cube.push(...n.map((q,i)=>(q+a*u[i]+b*v[i])/2),...n);
  const vb=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,vb);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(cube),gl.STATIC_DRAW);for(const[i,o]of[[0,0],[1,12]]){gl.enableVertexAttribArray(i);gl.vertexAttribPointer(i,3,gl.FLOAT,false,24,o)}
  const ib=gl.createBuffer(),MAX=5000,data=new Float32Array(MAX*11);gl.bindBuffer(gl.ARRAY_BUFFER,ib);gl.bufferData(gl.ARRAY_BUFFER,data.byteLength,gl.DYNAMIC_DRAW);for(const[i,n,o]of[[2,3,0],[3,3,12],[4,4,24],[5,1,40]]){gl.enableVertexAttribArray(i);gl.vertexAttribPointer(i,n,gl.FLOAT,false,44,o);gl.vertexAttribDivisor(i,1)}
  const uVP=gl.getUniformLocation(pr,'vp'),uEye=gl.getUniformLocation(pr,'eye');let n=0,vp=null;
  const cache={},col=h=>cache[h]||(cache[h]=rgb(h));
  /** A box: middle (x over, y up, z down the field), sizes, colour, turned about the upright; glow lifts its colour. */
  const box=(x,y,z,sx,sy,sz,c,rot=0,glow=0)=>{if(n>=MAX)return;const k=col(c),o=n++*11;data[o]=x;data[o+1]=y;data[o+2]=z;data[o+3]=sx;data[o+4]=sy;data[o+5]=sz;data[o+6]=k[0];data[o+7]=k[1];data[o+8]=k[2];data[o+9]=glow;data[o+10]=rot};
  function camera(){const e=[cam.x,760,cam.y+600],f=[0,-740,-600],l=hyp(...f),fw=f.map(v=>v/l),r=[1,0,0],u=[0,-fw[2],fw[1]],asp=W/H,F=1/Math.tan((asp<1?.95:.72)/2),near=50,far=5000,P=[F/asp,F,(far+near)/(near-far),2*far*near/(near-far)];
    const d=v=>-(v[0]*e[0]+v[1]*e[1]+v[2]*e[2]),V=[r,u,fw.map(v=>-v)].map(a=>[...a,d(a)]);vp=[V[0].map(v=>v*P[0]),V[1].map(v=>v*P[1]),V[2].map((v,i)=>v*P[2]+(i===3?P[3]:0)),V[2].map(v=>-v)];gl.uniformMatrix4fv(uVP,true,new Float32Array(vp.flat()));gl.uniform3fv(uEye,e)}
  /** Where a point of the field falls on the screen. */
  const project=(x,y,z)=>{const q=vp.map(r=>r[0]*x+r[1]*y+r[2]*z+r[3]);return q[3]<=0?null:[(q[0]/q[3]+1)/2*W,(1-q[1]/q[3])/2*H]};
  function draw(){const m=G.m,now=G.time;n=0;
    box(SIZE/2,-60,SIZE/2,SIZE+80,60,SIZE+80,'#5a4632');
    for(let j=0;j<N;j++)for(let i=0;i<N;i++){const c=G.grid[j][i],x=(i+.5)*CELL,z=(j+.5)*CELL;if(!near(x,z))continue;
      if(c==='~'){box(x,-24+Math.sin(now*2+i+j)*3,z,CELL,14,CELL,m.water);continue}
      box(x,-15,z,CELL,30,CELL,m.ground[(i+j)&1]);
      if(c==='#'){box(x,40,z,CELL-2,80,CELL-2,m.wall);box(x,86,z,CELL-8,12,CELL-8,m.top)}
      else if(c==='x'){box(x,32,z,CELL-14,64,CELL-14,'#b9793a');box(x,66,z,CELL-14,5,16,'#7a4a20');box(x,66,z,16,5,CELL-14,'#7a4a20')}
      else if(c==='*')for(const[u,v,s]of[[-22,-18,48],[20,-6,56],[-4,22,44]])box(x+u,s/2,z+v,s,s*.9,s,m.bush,u*.03)}
    for(const[s,[bx,by]]of G.base.entries())if(G.mode!=='royale'){box(bx,3,by,190,6,190,TEAMC[s]);box(bx,7,by,150,4,150,'#ffffff')}
    for(const f of G.flags){const y=f.by===null?0:70;box(f.x,y+60,f.y,8,120,8,'#f2f2f2');box(f.x+26,y+100,f.y,52,34,6,TEAMC[f.team],Math.sin(now*4)*.15,.15)}
    for(const l of G.loot){if(far(l))continue;const[,c]=LOOTIC[l.k]||[0,GUNS[l.k].c],y=30+Math.sin(now*3+l.x)*8;box(l.x,y,l.y,34,34,34,c,now*1.5,.2);box(l.x,3,l.y,54,5,54,'#ffffff')}
    for(const k of G.tanks){if(k.out||hidden(k))continue;const a=k.a,tu=k.t,h=k.fall>0?k.fall*220:0,x=k.x,z=k.y,ca=Math.cos(a),sa=Math.sin(a),glow=k.hit>0?.9:0;
      if(G.man){const c=Math.cos(tu),d=Math.sin(tu),walk=Math.hypot(k.vx||0,k.vy||0)>30&&!(k.fall>0),sw=walk?Math.sin(k.walk||0):0,bob=walk?Math.abs(sw)*4:0,
          P=(f,r,y,sx,sy,sz,col,gl=0)=>box(x+c*f-d*r,h+y+bob,z+d*f+c*r,sx,sy,sz,col,tu,gl);
        for(const s of[-1,1]){P(sw*s*13,s*10,12-bob,16,24,14,'#3a3450');P(sw*s*13+5,s*10,3-bob,24,7,15,'#17131f')}
        const sk=SKIN[k.skin|0]||SKIN[0],hc=k.hat|0;P(0,0,40,26,32,36,k.col,glow);P(-18,0,42,14,24,26,'#7a5a3a');P(0,0,72,30,30,32,sk,glow);
        if(hc===0){P(-2,0,91,36,13,38,k.col,glow+.1);P(8,0,86,30,5,34,k.col)}else if(hc===1){P(0,0,92,40,17,42,'#4f5e3a',glow);P(0,0,85,44,4,46,'#3b4a2c')}else if(hc===2){P(-3,0,90,34,9,36,'#3a2a20');P(-6,0,96,36,7,38,'#c0392b',glow+.1);P(-12,0,101,7,6,7,'#c0392b')}else if(hc===3){P(-2,0,89,32,6,34,'#3a2a20');P(0,0,95,30,9,30,'#ffd24a',.35);for(const s of[-1,1])for(const f of[-10,10])P(f,s*10,103,6,8,6,'#ffd24a',.35)}else{P(-2,0,89,32,8,34,'#3a2a20');P(0,0,84,33,7,35,'#d84a6a',glow);P(-20,0,80,12,4,6,'#d84a6a')}
        for(const s of[-1,1]){P(16,s*7,73,4,7,5,'#17131f');P(15,s*19,44,26,10,10,k.col,glow);P(29,s*15,43,9,10,10,sk)}
        P(38,0,45,44,11,10,'#3a3d4c');P(62,0,46,14,6,6,GUNS[gunOf(k)].c||'#8a90a8',.2);P(26,0,38,9,14,8,'#17131f')}
      else{for(const s of[-1,1])box(x-sa*24*s,h+13,z+ca*24*s,72,24,18,'#2b2d3a',a);box(x,h+26,z,62,22,40,k.col,a,glow);box(x,h+46,z,34,20,32,k.col,tu,glow+.18);box(x+Math.cos(tu)*34,h+47,z+Math.sin(tu)*34,46,10,10,'#3a3d4c',tu);
      box(x-Math.cos(tu)*4,h+66,z-Math.sin(tu)*4,22,20,22,'#f3c79e',tu);box(x-Math.cos(tu)*4,h+79,z-Math.sin(tu)*4,26,9,26,k.col,tu);for(const s of[-5,5])box(x+Math.cos(tu)*7-Math.sin(tu)*s,h+68,z+Math.sin(tu)*7+Math.cos(tu)*s,3,5,3,'#17131f',tu)}
      if(k.fall>0){box(x,h+200,z,140,14,90,k.col,0,.2);box(x,h+214,z,90,14,60,'#ffffff');for(const s of[-55,55])box(x+s,h+140,z,3,110,3,'#dddddd');box(x,4,z,60,4,60,'#333333')}
      if(k.ar>0)for(let i=0;i<6;i++){const q=now*2+i/6*TAU;box(x+Math.cos(q)*52,h+30,z+Math.sin(q)*52,8,26,8,'#7fe8ff',q,.5)}}
    for(const s of G.shots){if(far(s,VIEW+150))continue;box(s.x,45,s.y,s.big?18:9,s.big?18:9,s.big?30:18,s.c,Math.atan2(s.vy,s.vx)-Math.PI/2,.5)}
    for(const p of G.fx)box(p.x,p.z,p.y,11,11,11,p.c,p.life*9,.4);
    if(G.mode==='royale'){const z=G.zone;for(let i=0;i<90;i++){const q=i/90*TAU,x=z.x+Math.cos(q)*z.r,y=z.y+Math.sin(q)*z.r;if(x>-40&&x<SIZE+40&&y>-40&&y<SIZE+40)box(x,40+Math.sin(now*4+i)*12,y,16,70,16,'#ff3a6a',q,.4)}}
    camera();const sky=col(m.sky);gl.viewport(0,0,solidCv.width,solidCv.height);gl.clearColor(...sky,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);gl.enable(gl.DEPTH_TEST);gl.bindBuffer(gl.ARRAY_BUFFER,ib);gl.bufferSubData(gl.ARRAY_BUFFER,0,data,0,n*11);gl.drawArraysInstanced(gl.TRIANGLES,0,36,n)}
  return{draw,project}})();
// ---------------------------------------------------------------- the flat view
let scale=1;
const rr=(x,y,w,h,r,f)=>{g.beginPath();g.roundRect(x,y,w,h,r);g.fillStyle=f;g.fill()},dot=(x,y,r,f)=>{g.beginPath();g.arc(x,y,r,0,TAU);g.fillStyle=f;g.fill()},txt=(s,x,y,sz,f='#fff')=>{g.font='900 '+sz+'px system-ui';g.textAlign='center';g.textBaseline='middle';g.lineWidth=sz*.22;g.strokeStyle='#17131fcc';g.strokeText(s,x,y);g.fillStyle=f;g.fillText(s,x,y)};
function draw2(){const m=G.m,now=G.time;scale=Math.min(W,H)/(W<H?780:860);g.setTransform(DPR,0,0,DPR,0,0);g.fillStyle=m.sky;g.fillRect(0,0,W,H);g.translate(W/2,H/2);g.scale(scale,scale);g.translate(-cam.x,-cam.y);
  const i0=cellOf(cam.x-W/scale/2),i1=cellOf(cam.x+W/scale/2),j0=cellOf(cam.y-H/scale/2),j1=cellOf(cam.y+H/scale/2);
  for(let j=j0;j<=j1;j++)for(let i=i0;i<=i1;i++){const c=G.grid[j][i],x=i*CELL,y=j*CELL;g.fillStyle=c==='~'?m.water:m.ground[(i+j)&1];g.fillRect(x,y,CELL+1,CELL+1);
    if(c==='~'){g.strokeStyle='#ffffff55';g.lineWidth=4;g.beginPath();g.arc(x+50+Math.sin(now+i*2+j)*14,y+56,16,3.5,5.9);g.stroke()}
    else if(c==='#'){rr(x+2,y+10,96,92,14,'#0004');rr(x+2,y,96,96,14,m.wall);rr(x+8,y+4,84,72,10,m.top)}
    else if(c==='x'){rr(x+8,y+14,86,84,8,'#0004');rr(x+7,y+6,86,86,8,'#b9793a');g.strokeStyle='#7a4a20';g.lineWidth=8;g.beginPath();g.moveTo(x+14,y+14);g.lineTo(x+86,y+86);g.moveTo(x+86,y+14);g.lineTo(x+14,y+86);g.stroke()}}
  if(G.mode!=='royale')for(const[s,[bx,by]]of G.base.entries()){rr(bx-95,by-95,190,190,36,TEAMC[s]+'aa');g.strokeStyle='#fff';g.lineWidth=7;g.setLineDash([20,14]);g.strokeRect(bx-75,by-75,150,150);g.setLineDash([])}
  for(const l of G.loot){if(far(l))continue;const[ic,c]=LOOTIC[l.k]||[GUNS[l.k].ic,GUNS[l.k].c],y=l.y+Math.sin(now*3+l.x)*5;dot(l.x,l.y+18,24,'#0003');rr(l.x-26,y-26,52,52,14,c);txt(ic,l.x,y,30)}
  for(const k of G.tanks){if(k.out||hidden(k))continue;const h=k.fall>0?k.fall*90:0;dot(k.x,k.y+8,G.man?28:36,'#0003');g.save();g.translate(k.x,k.y-h);
    if(G.man){g.rotate(k.t);const walk=Math.hypot(k.vx||0,k.vy||0)>30&&!(k.fall>0),sw=walk?Math.sin(k.walk||0)*13:0,body=k.hit>0?'#fff':k.col,ink=(f,col)=>{g.beginPath();f();g.fillStyle=col;g.fill();g.lineWidth=5;g.strokeStyle='#17131f';g.stroke()};
      for(const s of[-1,1])ink(()=>g.ellipse(sw*s,s*15,14,9,0,0,TAU),'#3a3450');ink(()=>g.roundRect(-28,-16,14,32,6),'#7a5a3a');ink(()=>g.ellipse(-2,0,18,29,0,0,TAU),body);
      ink(()=>g.roundRect(20,-6,46,12,4),'#3a3d4c');ink(()=>g.rect(60,-4,10,8),GUNS[gunOf(k)].c||'#8a90a8');const sk=SKIN[k.skin|0]||SKIN[0],hc=k.hat|0;for(const s of[-1,1]){ink(()=>g.ellipse(14,s*17,14,7,-s*.6,0,TAU),body);dot(27,s*10,7,sk)}
      ink(()=>g.arc(2,0,19,0,TAU),sk);if(hc===0){ink(()=>g.arc(-2,0,19,Math.PI*.42,Math.PI*1.58),body);ink(()=>g.arc(-3,0,15,0,TAU),body)}else if(hc===1){ink(()=>g.arc(0,0,22,0,TAU),'#4f5e3a');dot(-4,-6,5,'#ffffff33')}else if(hc===2){ink(()=>g.arc(-3,0,17,Math.PI*.4,Math.PI*1.6),'#3a2a20');ink(()=>g.ellipse(-6,-3,17,15,0,0,TAU),'#c0392b');dot(-8,-5,3,'#c0392b')}else if(hc===3){ink(()=>g.arc(-3,0,16,Math.PI*.4,Math.PI*1.6),'#3a2a20');g.beginPath();for(let i=0;i<10;i++){const a=i/10*TAU,r=i%2?11:18;g.lineTo(-2+Math.cos(a)*r,Math.sin(a)*r)}g.closePath();g.fillStyle='#ffd24a';g.fill();g.lineWidth=4;g.strokeStyle='#17131f';g.stroke()}else{ink(()=>g.arc(-3,0,16,Math.PI*.4,Math.PI*1.6),'#3a2a20');g.lineWidth=7;g.strokeStyle='#d84a6a';g.beginPath();g.arc(1,0,17,Math.PI*.55,Math.PI*1.45);g.stroke();ink(()=>g.ellipse(-22,6,7,4,.5,0,TAU),'#d84a6a')}dot(-8,-5,4,'#ffffff77');for(const s of[-1,1])dot(15,s*7,3,'#17131f');g.restore()}
    else{g.rotate(k.a);for(const y of[-34,18])rr(-38,y,76,16,7,'#2b2d3a');rr(-32,-24,64,48,12,k.hit>0?'#fff':k.col);g.rotate(k.t-k.a);rr(8,-8,50,16,6,'#3a3d4c');dot(0,0,21,k.col);dot(-3,0,13,'#f3c79e');dot(4,-5,2.6,'#17131f');dot(4,5,2.6,'#17131f');g.restore()}
    if(k.fall>0){g.strokeStyle='#fff';g.lineWidth=3;for(const q of[-30,0,30]){g.beginPath();g.moveTo(k.x+q*1.6,k.y-h-66);g.lineTo(k.x,k.y-h-12);g.stroke()}g.beginPath();g.ellipse(k.x,k.y-h-66,62,44,0,Math.PI,0);g.fillStyle=k.col;g.fill()}
    if(k.ar>0){g.strokeStyle='#7fe8ffcc';g.lineWidth=6;g.beginPath();g.arc(k.x,k.y,48,0,TAU);g.stroke()}}
  for(let j=j0;j<=j1;j++)for(let i=i0;i<=i1;i++)if(G.grid[j][i]==='*'){const x=i*CELL+50,y=j*CELL+50,a=hyp(G.tanks[ME].x-x,G.tanks[ME].y-y)<80?'99':'';for(const[u,v,r]of[[-24,-16,34],[22,-10,38],[-4,22,36],[26,26,26]])dot(x+u,y+v,r,m.bush+a)}
  for(const f of G.flags){const y=f.by===null?f.y:f.y-40;g.strokeStyle='#fff';g.lineWidth=7;g.beginPath();g.moveTo(f.x,y+30);g.lineTo(f.x,y-46);g.stroke();g.beginPath();g.moveTo(f.x,y-48);g.lineTo(f.x+48,y-32);g.lineTo(f.x,y-16);g.fillStyle=TEAMC[f.team];g.fill()}
  for(const s of G.shots)if(!far(s,VIEW+150))dot(s.x,s.y,s.big?12:7,s.c);for(const p of G.fx)dot(p.x,p.y-p.z*.4,7*Math.min(1,p.life*3),p.c);
  if(G.mode==='royale'){const z=G.zone;g.beginPath();g.rect(-2000,-2000,SIZE+4000,SIZE+4000);g.arc(z.x,z.y,z.r,0,TAU,true);g.fillStyle='#ff2a6a3a';g.fill('evenodd');g.beginPath();g.arc(z.x,z.y,z.r,0,TAU);g.strokeStyle='#ff3a6a';g.lineWidth=10;g.stroke()}}
/** Names and health over the tanks, in either view. */
function tags(){const three=D.three&&S3;for(const k of G.tanks){if(k.out||hidden(k))continue;const p=three?S3.project(k.x,k.fall>0?k.fall*220+130:112,k.y):[(k.x-cam.x)*scale+W/2,(k.y-(k.fall>0?k.fall*90:0)-66-cam.y)*scale+H/2];if(!p||p[0]<-50||p[0]>W+50||p[1]<-30||p[1]>H+30)continue;
    const[x,y]=p;txt(k.name,x,y-12,12,k.i!==ME?'#fff':'#ffe14a');rr(x-26,y-3,52,8,4,'#17131fcc');rr(x-24,y-1,48*Math.max(0,k.hp)/100,4,2,k.team===G.tanks[ME].team?'#5fe07a':'#ff5a4a');if(k.ar>0)rr(x-24,y+6,48*k.ar/60,3,1.5,'#7fe8ff')}}
function mini(){const s=Math.min(132,Math.min(W,H)*.3),u=s/SIZE,x=10,y=10+(+getComputedStyle(document.body).getPropertyValue('--T').replace('px','')||0),m=G.m;g.setTransform(DPR,0,0,DPR,0,0);rr(x-4,y-4,s+8,s+8,10,'#17131fcc');
  G.grid.forEach((r,j)=>r.forEach((c,i)=>{g.fillStyle=c==='~'?m.water:c==='#'?m.wall:c==='x'?'#b9793a':c==='*'?m.bush:m.ground[0];g.fillRect(x+i*CELL*u,y+j*CELL*u,CELL*u+.6,CELL*u+.6)}));
  if(G.mode==='royale'){g.beginPath();g.arc(x+G.zone.x*u,y+G.zone.y*u,Math.min(G.zone.r*u,s),0,TAU);g.strokeStyle='#ff3a6a';g.lineWidth=2;g.stroke()}
  for(const k of G.tanks)if(!k.out&&(k.i===ME||!hidden(k)&&(k.team===G.tanks[ME].team||!(k.fall>0))))dot(x+k.x*u,y+k.y*u,k.i===ME?4.5:3,k.i===ME?'#ffe14a':k.col);
  for(const f of G.flags){rr(x+f.x*u-3,y+f.y*u-7,8,7,1,TEAMC[f.team]);rr(x+f.x*u-4,y+f.y*u-7,2,11,1,'#fff')}}
/** What is out of sight goes dim. */
function mist(){const m=G.tanks[ME];if(m.out)return;const three=D.three&&S3,p=three?S3.project(m.x,30,m.y):[(m.x-cam.x)*scale+W/2,(m.y-cam.y)*scale+H/2],q=three?S3.project(m.x+VIEW,30,m.y):null;if(!p)return;const r=three?(q?Math.abs(q[0]-p[0]):Math.max(W,H)):VIEW*scale;
  const gr=g.createRadialGradient(p[0],p[1],r*.7,p[0],p[1],r*1.08);gr.addColorStop(0,'#0b142800');gr.addColorStop(1,'#0b1428d0');g.fillStyle=gr;g.fillRect(0,0,W,H)}
function render(){const me=G.tanks[ME],f=me.out&&G.mode==='royale'?G.tanks.find(k=>!k.out)||me:me;cam.x+=(cl(f.x,260,SIZE-260)-cam.x)*.14;cam.y+=(cl(f.y,260,SIZE-260)-cam.y)*.14;
  const three=!!(D.three&&S3);solidCv.style.display=three?'block':'none';if(three){S3.draw();g.setTransform(1,0,0,1,0,0);g.clearRect(0,0,flat.width,flat.height);g.setTransform(DPR,0,0,DPR,0,0)}else draw2();
  g.setTransform(DPR,0,0,DPR,0,0);mist();tags();mini();
  if(G.msg)txt(G.msg.s,W/2,H*.22,18,G.msg.c);
  if(G.mode==='royale')txt('☠ '+G.tanks.filter(k=>!k.out).length,W/2,22,22);else{txt(''+G.score[0],W/2-34,24,30,TEAMC[0]);txt(':',W/2,22,26);txt(''+G.score[1],W/2+34,24,30,TEAMC[1]);txt(clock(300-G.time),W/2,50,14)}
  if(me.out&&G.mode!=='royale'&&me.wait<10)txt(''+Math.ceil(me.wait),W/2,H/2,64);if(me.fall>0)txt(t('Steer your parachute','Paraşütünü yönlendir'),W/2,H*.3,18);
  for(const s of[stickL,stickR])if(s.id!==null){dot(s.x,s.y,54,'#ffffff26');dot(s.x+s.dx*40,s.y+s.dy*40,26,s===stickR?'#ff5a4acc':'#ffffffaa')}}
const clock=s=>{s=Math.max(0,s|0);return(s/60|0)+':'+String(s%60).padStart(2,'0')};
