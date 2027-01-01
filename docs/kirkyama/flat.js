'use strict';
/* No WebGL 2 in this browser: the same fight, seen as a map from above. */
function makeFlat(cv){const g=cv.getContext('2d');let W=1,H=1,k=1,up=false;const fit=()=>{W=innerWidth;H=innerHeight;up=H>W;k=up?Math.min(W/33,H/50):Math.min(W/52,H/36)},to=(x,z)=>up?[W/2+z*k,H*.44-x*k]:[W/2+x*k,H*.46+z*k],dot=(x,y,r,c)=>{g.fillStyle=c;g.beginPath();g.arc(x,y,r,0,TAU);g.fill()};
  const RED=['#c8452f','#e2904a','#efd9a8','#a83a48'],BLUE=['#2f6c9c','#5fa0a4','#dbe4d0','#4a8a52'];
  return{at(x,y){fit();return up?[(H*.44-y)/k,(x-W/2)/k]:[(x-W/2)/k,(y-H*.46)/k]},
    draw(){if(!g)return;fit();const d=Math.min(2,devicePixelRatio||1);if(cv.width!==(W*d|0)||cv.height!==(H*d|0)){cv.width=W*d;cv.height=H*d}g.setTransform(d,0,0,d,0,0);g.fillStyle='#d9b08c';g.fillRect(0,0,W,H);g.lineWidth=1.5;g.strokeStyle='#fff6dc88';g.setLineDash([5,4]);
      const s=3.1*k;for(let i=-14;i<14;i++)for(let j=-12;j<12;j++){const[x,y]=to(i*3.1+1.55,j*3.1+1.55);g.fillStyle=(i<0?RED:BLUE)[Math.abs(i*7+j*13)%4];g.fillRect(x-s/2,y-s/2,s-1,s-1);g.strokeRect(x-s/2+4,y-s/2+4,s-9,s-9)}g.setLineDash([]);
      for(const u of Sim.u){const p=u.p,q=u.K.s*k,[x,y]=to(p[3],p[5]),[a,b]=to(p[HR*3],p[HR*3+2]),[c,e]=to(p[TIP*3],p[TIP*3+2]),[m,n]=to(p[0],p[2]);g.globalAlpha=u.dead?.45:1;g.strokeStyle='#eee';g.lineWidth=.13*q;g.beginPath();g.moveTo(a,b);g.lineTo(c,e);g.stroke();dot(x,y,.46*q,u.side?'#1f5f9e':'#b02a20');dot(m,n,.33*q,'#f4e2c2');dot(m,n,.2*q,u.side?'#3b82cf':'#e2402f')}
      g.globalAlpha=1;for(const o of Sim.shots){const[x,y]=to(o.x,o.z);dot(x,y,(o.k==='bomb'?.35:.2)*k,o.k==='bomb'?'#d23c30':'#f0c040')}}}}
