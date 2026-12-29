'use strict';
/* Thin Air: drawing by the pixel. A Pix is a small picture of whole pixels; everything in the game's world is painted on these once and kept as a canvas. */
const hex=h=>{const n=parseInt(h.slice(1),16);return(0xff000000|((n&255)<<16)|(n&0xff00)|(n>>16))>>>0};
const mixc=(a,b,t)=>{const f=(s)=>{const p=(a>>>s)&255,q=(b>>>s)&255;return Math.round(p+(q-p)*t)};return((f(24)<<24)|(f(16)<<16)|(f(8)<<8)|f(0))>>>0};
const mixh=(a,b,t)=>{const x=parseInt(a.slice(1),16),y=parseInt(b.slice(1),16),f=s=>{const p=(x>>s)&255,q=(y>>s)&255;return Math.round(p+(q-p)*t)};return'#'+((1<<24)|(f(16)<<16)|(f(8)<<8)|f(0)).toString(16).slice(1)};
const BAYER=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5];
const bay=(x,y)=>(BAYER[(y&3)*4+(x&3)]+.5)/16;
const hash2=(x,y,s)=>{let h=Math.imul(x|0,374761393)+Math.imul(y|0,668265263)+Math.imul(s|0,1442695041)|0;h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const vnoise=(x,y,s)=>{const i=Math.floor(x),j=Math.floor(y);let u=x-i,v=y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);const a=hash2(i,j,s),b=hash2(i+1,j,s),c=hash2(i,j+1,s),d=hash2(i+1,j+1,s);return a+(b-a)*u+(c-a)*v+(a-b-c+d)*u*v};
const fbm=(x,y,s,o)=>{let v=0,a=.5,t=0;for(let i=0;i<(o||3);i++){v+=a*vnoise(x,y,s+i*17);t+=a;x*=2;y*=2;a*=.5}return v/t};
/** The same, closed in a ring of p steps: for layers that repeat. */
const rnoise=(x,p,s)=>{const i=Math.floor(x),u=x-i,q=u*u*(3-2*u),m=n=>((n%p)+p)%p;return hash2(m(i),3,s)*(1-q)+hash2(m(i+1),3,s)*q};
class Pix{constructor(w,h){this.w=w;this.h=h;this.im=new ImageData(w,h);this.d=new Uint32Array(this.im.data.buffer)}
  set(x,y,c){x|=0;y|=0;if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=c}
  wset(x,y,c){x=((x|0)%this.w+this.w)%this.w;y|=0;if(y>=0&&y<this.h)this.d[y*this.w+x]=c}
  get(x,y){return x>=0&&y>=0&&x<this.w&&y<this.h?this.d[y*this.w+x]:0}
  rect(x,y,w,h,c){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.wrap?this.wset(x+i,y+j,c):this.set(x+i,y+j,c)}
  line(x0,y0,x1,y1,c,t){x0=Math.round(x0);y0=Math.round(y0);x1=Math.round(x1);y1=Math.round(y1);const dx=Math.abs(x1-x0),dy=-Math.abs(y1-y0),sx=x0<x1?1:-1,sy=y0<y1?1:-1;let e=dx+dy;for(;;){t?this.rect(x0,y0,t,t,c):this.wrap?this.wset(x0,y0,c):this.set(x0,y0,c);if(x0===x1&&y0===y1)break;const q=2*e;if(q>=dy){e+=dy;x0+=sx}if(q<=dx){e+=dx;y0+=sy}}}
  poly(p,c){let a=1e9,b=-1e9;for(let i=1;i<p.length;i+=2){a=Math.min(a,p[i]);b=Math.max(b,p[i])}for(let y=Math.floor(a);y<=b;y++){const X=[];for(let i=0;i<p.length;i+=2){const j=(i+2)%p.length,y0=p[i+1],y1=p[j+1],q=y+.5;if(y0<=q&&y1>q||y1<=q&&y0>q)X.push(p[i]+(q-y0)/(y1-y0)*(p[j]-p[i]))}X.sort((m,n)=>m-n);for(let i=0;i+1<X.length;i+=2)for(let x=Math.round(X[i]);x<Math.round(X[i+1]);x++){const v=typeof c==='function'?c(x,y):c;if(v)this.wrap?this.wset(x,y,v):this.set(x,y,v)}}}
  disc(cx,cy,r,c,ry){ry=ry||r;for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-r);x<=cx+r;x++){const u=(x+.5-cx)/r,v=(y+.5-cy)/ry;if(u*u+v*v<=1){const k=typeof c==='function'?c(x,y,u,v):c;if(k)this.wrap?this.wset(x,y,k):this.set(x,y,k)}}}
  /** A small drawing from letters: rows of characters, each a colour of the map. */
  art(rows,map,x,y,fx){x=x||0;y=y||0;rows.forEach((r,j)=>{for(let i=0;i<r.length;i++){const c=map[r[i]];if(c)this.set(x+(fx?r.length-1-i:i),y+j,c)}});return this}
  /** A dark rim round what is drawn. */
  rim(c){const o=this.d.slice(),w=this.w,h=this.h;for(let y=0;y<h;y++)for(let x=0;x<w;x++){if(o[y*w+x])continue;if(x&&o[y*w+x-1]||x<w-1&&o[y*w+x+1]||y&&o[(y-1)*w+x]||y<h-1&&o[(y+1)*w+x])this.d[y*w+x]=c}return this}
  out(){const c=document.createElement('canvas');c.width=this.w;c.height=this.h;c.getContext('2d').putImageData(this.im,0,0);return c}}
const spr=(rows,map,rim)=>{const w=Math.max(...rows.map(r=>r.length)),o=rim?1:0,p=new Pix(w+2*o,rows.length+2*o),m={};for(const k in map)m[k]=hex(map[k]);p.art(rows,m,o,o);if(rim)p.rim(hex(rim));return p.out()};
const flipc=c=>{const o=document.createElement('canvas');o.width=c.width;o.height=c.height;const g=o.getContext('2d');g.translate(c.width,0);g.scale(-1,1);g.drawImage(c,0,0);return o};
