'use strict';
/* What the hands touch: carved planks, hammered brass, felt with a stitched rim, a kilim border. The pictures of them live in ware.js
   and are handed to the style sheet; the letters on plaques and headings are the ones cut in ink.js. */
/** A line of the cut letters as a drawing that takes the text colour. */
function cut(s,h=16,w=1.12){s=up(s);const k=h/10,out=[],r=Rng(5+s.length);let x=1.4*k;for(const ch of s){const g=ABC[ch]||ABC[' '];for(let i=1;i<g.length;i++){const q=g[i].split(' ').map(v=>v.split(',').map(Number)).map(v=>[x+(v[0]+(r()-.5)*.14)*k,(v[1]+3.2+(r()-.5)*.14)*k]);for(let j=0;j+1<q.length;j++){const a=q[j],b=q[j+1],d=Math.hypot(b[0]-a[0],b[1]-a[1])||1,ux=(b[0]-a[0])/d,uy=(b[1]-a[1])/d,th=(Math.abs(uy)>.35?(uy*ux>0||Math.abs(ux)<.2?.98:.7):.56)*k*w,e=th*.42,f=n=>n.toFixed(1);out.push('M'+f(a[0]-uy*th-ux*e)+' '+f(a[1]+ux*th-uy*e)+'L'+f(b[0]-uy*th*.94+ux*e)+' '+f(b[1]+ux*th*.94+uy*e)+'L'+f(b[0]+uy*th*.94+ux*e)+' '+f(b[1]-ux*th*.94+uy*e)+'L'+f(a[0]+uy*th-ux*e)+' '+f(a[1]-ux*th-uy*e)+'Z')}}x+=(g[0]+1.9)*k}
  const W=(x-.5*k).toFixed(1),H=(16.4*k).toFixed(1);return'<svg class="cut" role="img" aria-label="'+s.replace(/"/g,'')+'" viewBox="0 0 '+W+' '+H+'" style="height:'+H+'px;aspect-ratio:'+W+'/'+H+'"><path d="'+out.join('')+'" fill="currentColor"/></svg>'}
/** Several words that may break over lines. */
const cutWords=(s,h)=>'<span class="cuts">'+s.split(' ').map(q=>cut(q,h)).join('')+'</span>';
const edge=(g,w,h,r,k,q=10)=>{const P=[],n=22,e=(x0,y0,x1,y1)=>{for(let i=0;i<n;i++){const u=i/n;P.push([mix(x0,x1,u)+(r()-.5)*k,mix(y0,y1,u)+(r()-.5)*k])}};const m=k/2+1;e(m+q,m,w-m-q,m);e(w-m,m+q,w-m,h-m-q);e(w-m-q,h-m,m+q,h-m);e(m,h-m-q,m,m+q);g.beginPath();P.forEach((p,i)=>i?g.lineTo(...p):g.moveTo(...p));g.closePath()};
/** The three inks of each night: the key block, bare paper, the hot second block, and the one kept for light. */
const INKS={wax:{ink:'#160f0c',pap:'#eee0c0',hot:'#c8371c',lit:'#f4b23c'},volt:{ink:'#0a1a24',pap:'#dcebe8',hot:'#1f7090',lit:'#8fdcec'},ink:{ink:'#121012',pap:'#eeebe2',hot:'#b02418',lit:'#d8b46a'}};
/** One gouge: a short white cut that starts with a push and lifts out thin. */
const gouge=(g,x,y,a,l,w)=>{const c=Math.cos(a),s=Math.sin(a);g.beginPath();g.moveTo(x-s*w*.2,y+c*w*.2);g.quadraticCurveTo(x+c*l*.3-s*w,y+s*l*.3+c*w,x+c*l,y+s*l);g.quadraticCurveTo(x+c*l*.3+s*w,y+s*l*.3-c*w,x+s*w*.2,y-c*w*.2);g.fill()};
/** Speckle where the roller missed. */
const bald=(g,w,h,r,n,col)=>{g.fillStyle=col;for(let i=0;i<n;i++){const q=r();g.globalAlpha=.25+r()*.5;g.beginPath();g.ellipse(r()*w,r()*h,.4+q*q*1.5,.4+q*q,r()*3,0,TAU);g.fill()}g.globalAlpha=1};
/** A block of lino: solid ink, chewed edge, one line carved round it, the chatter of the gouge left in the corners. */
function block(w,h,seed,col,line,{m=9,tick=1,round=0}={}){const c=cv(w,h),g=c.getContext('2d'),r=Rng(seed),R=()=>{if(round){g.beginPath();for(let i=0;i<=40;i++){const a=i/40*TAU,q=w/2-3+Math.sin(i*2.7+seed)*1.1;g[i?'lineTo':'moveTo'](w/2+Math.cos(a)*q,h/2+Math.sin(a)*q)}g.closePath()}else edge(g,w,h,Rng(seed),4.6,7)};
  R();g.fillStyle=col;g.fill();g.save();R();g.clip();g.fillStyle=g.strokeStyle=line;
  if(round){g.lineWidth=2;g.beginPath();for(let i=0;i<=40;i++){const a=i/40*TAU,q=w/2-m-1+Math.sin(i*1.9)*.8;g[i?'lineTo':'moveTo'](w/2+Math.cos(a)*q,h/2+Math.sin(a)*q)}g.stroke();for(let i=0;i<26;i++){const a=i/26*TAU;gouge(g,w/2+Math.cos(a)*(w/2-3),h/2+Math.sin(a)*(w/2-3),a+PI,4+r()*2,.9)}}
  else{const run=(x0,y0,x1,y1)=>{const n=16;for(let i=0;i<n;i++){const u=i/n,v=(i+1.02)/n;g.lineWidth=1.3+r()*1.1;g.beginPath();g.moveTo(mix(x0,x1,u),mix(y0,y1,u)+(x0===x1?0:(r()-.5)*.8));g.lineTo(mix(x0,x1,v),mix(y0,y1,v)+(x0===x1?0:(r()-.5)*.8));g.stroke()}};run(m,m,w-m,m);run(w-m,m,w-m,h-m);run(w-m,h-m,m,h-m);run(m,h-m,m,m);
    if(tick)for(const[x,y,a]of[[m+3,m+3,.8],[w-m-3,m+3,2.35],[m+3,h-m-3,-.8],[w-m-3,h-m-3,-2.35]])for(let i=-1;i<2;i++)gouge(g,x,y,a+i*.42,7+(i?0:3),1.3)}
  bald(g,w,h,r,tick||round?w*h/220:12,line);g.restore();return c}
/** A loose slip of paper with an inked rim. */
function slip(w,h,seed,k,fill,line,q=3.4){const c=cv(w,h),g=c.getContext('2d'),r=Rng(seed);edge(g,w,h,Rng(seed),q,8);g.fillStyle=fill;g.fill();g.save();edge(g,w,h,Rng(seed),q,8);g.clip();bald(g,w,h,r,w*h/300,line);g.restore();edge(g,w,h,Rng(seed),q,8);g.lineWidth=2.6;g.strokeStyle=line;g.stroke();return c}
const sheetPaper=()=>slip(220,160,7,INKS.wax,'#e6d6b2','#160f0c');
let dressed='';
function dress(mode='wax'){if(dressed===mode)return;dressed=mode;const k=INKS[mode],s=document.documentElement.style,w=WARE[mode];for(const n in k)s.setProperty('--'+n,k[n]);for(const n in w)s.setProperty('--'+n,'url(data:image/webp;base64,'+w[n]+')')}
/** Grain laid over a picture in tiny black and white specks. Only ever drawn, never read back. */
const GRIT=[];function dust(g,w,h,r,k){if(!GRIT.length)for(let q=0;q<3;q++){const c=cv(128),x=c.getContext('2d'),m=x.createImageData(128,128),a=m.data,z=Rng(q+5);for(let i=0;i<a.length;i+=4){const n=z()*2-1;a[i]=a[i+1]=a[i+2]=n>0?255:0;a[i+3]=Math.abs(n)*255}x.putImageData(m,0,0);GRIT.push(c)}
  g.save();g.setTransform(1,0,0,1,0,0);g.globalCompositeOperation='source-atop';g.globalAlpha=Math.min(1,k/330);const ox=r()*128|0,oy=r()*128|0;let i=r()*3|0;for(let y=-oy;y<h;y+=128)for(let x=-ox;x<w;x+=128)g.drawImage(GRIT[i++%3],x,y);g.restore()}
/** The plain painter's way to the print: a hatch laid over the figure. */
function hatched(c,mode){const g=c.getContext('2d'),w=c.width,h=c.height;g.save();g.setTransform(1,0,0,1,0,0);g.globalCompositeOperation='source-atop';g.strokeStyle=INKS[mode].ink;g.globalAlpha=.34;g.lineWidth=w/210;g.beginPath();for(let y=-h*.6;y<h;y+=w/62){g.moveTo(0,y+w*.55);g.bezierCurveTo(w*.3,y+w*.4,w*.65,y+w*.2,w,y)}g.stroke();g.restore();return c}
