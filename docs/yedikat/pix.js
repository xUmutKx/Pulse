/* The brush: pictures are painted as plain numbers, point by point, and handed to the graphics card. Nothing is ever read back from a canvas. */
'use strict';
const BAY=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5].map(v=>v/16-.47);
const C32={},c32=c=>{if(typeof c==='number')return c;let v=C32[c];if(v===undefined){const q=hex(c);v=C32[c]=(255<<24|q[2]<<16|q[1]<<8|q[0])>>>0}return v};
const a32=(c,a)=>(c32(c)&0xffffff|clamp(a*255|0,0,255)<<24)>>>0;
const mul32=(c,k)=>((c&0xff000000)|clamp((c>>16&255)*k|0,0,255)<<16|clamp((c>>8&255)*k|0,0,255)<<8|clamp((c&255)*k|0,0,255))>>>0;
class Pix{
  constructor(w,h){this.w=w;this.h=h;this.d=new Uint32Array(w*h);this.ox=0;this.oy=0}
  at(x,y){return x>=0&&y>=0&&x<this.w&&y<this.h?this.d[y*this.w+x]:0}
  p(x,y,c){x=Math.round(x+this.ox);y=Math.round(y+this.oy);if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=c32(c);return this}
  /** One tone out of a ramp, with a little ordered grain between two tones. v 0 dark .. 1 light */
  tone(x,y,R,v,g){const X=Math.round(x+this.ox),Y=Math.round(y+this.oy);if(X<0||Y<0||X>=this.w||Y>=this.h)return;const i=clamp(Math.floor(v*5+BAY[(Y&3)*4+(X&3)]*(g===undefined?.55:g)+.5),0,5);this.d[Y*this.w+X]=c32(R[i])}
  r(x,y,w,h,c){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.p(x+i,y+j,c);return this}
  /** A box with a lit upper left and a shaded lower right. */
  box(x,y,w,h,c){const R=ramp(c);for(let j=0;j<h;j++)for(let i=0;i<w;i++){let v=.6-.12*(j/h)-.06*(i/w);if(j===0||i===0)v=.82;if(j===h-1||i===w-1)v=.3;this.tone(x+i,y+j,R,v,.2)}return this}
  /** A ball: light comes from the upper left. */
  ell(cx,cy,rx,ry,c,o){o=o||{};const R=typeof c==='string'?ramp(c):c;const dk=o.k||0,fl=o.flat||0;for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const u=(x-cx)/(rx+.01),v=(y-cy)/(ry+.01),e=u*u+v*v;if(e>1)continue;if(o.cut&&o.cut(x,y))continue;const z=Math.sqrt(1-e);let l=(-u*.5-v*.68+z*.62)*.52+.42;l=lerp(l,.6,fl)+dk;this.tone(x,y,R,l)}return this}
  /** A limb from a to b, a thick at the start and b at the end. */
  limb(x0,y0,x1,y1,a,b,c,k){const R=typeof c==='string'?ramp(c):c,dx=x1-x0,dy=y1-y0,L=hyp(dx,dy)||1,m=Math.max(a,b);for(let y=Math.floor(Math.min(y0,y1)-m);y<=Math.max(y0,y1)+m;y++)for(let x=Math.floor(Math.min(x0,x1)-m);x<=Math.max(x0,x1)+m;x++){const s=clamp(((x-x0)*dx+(y-y0)*dy)/(L*L),0,1),rr=lerp(a,b,s)/2,px=x0+dx*s,py=y0+dy*s,u=(x-px)/(rr+.01),v=(y-py)/(rr+.01),e=u*u+v*v;if(e>1.05)continue;this.tone(x,y,R,(-u*.5-v*.6)*.36+.52+(k||0))}return this}
  /** A filled shape; f(x,y) may give the tone. */
  poly(P,c,f){const R=typeof c==='string'?ramp(c):c;let y0=1e9,y1=-1e9;for(const q of P){y0=Math.min(y0,q[1]);y1=Math.max(y1,q[1])}for(let y=Math.floor(y0);y<=y1;y++){const X=[];for(let i=0;i<P.length;i++){const a=P[i],b=P[(i+1)%P.length],yy=y+.01;if(a[1]<=yy&&b[1]>yy||b[1]<=yy&&a[1]>yy)X.push(a[0]+(yy-a[1])/(b[1]-a[1])*(b[0]-a[0]))}X.sort((a,b)=>a-b);for(let i=0;i+1<X.length;i+=2){const a=Math.round(X[i]),b=Math.round(X[i+1]);for(let x=a;x<=b;x++){const s=b>a?(x-a)/(b-a):.5,v=(y-y0)/(y1-y0+.01);this.tone(x,y,R,f?f(s,v,x,y):.78-s*.3-v*.22)}}}return this}
  line(x0,y0,x1,y1,c){const n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0),1);for(let i=0;i<=n;i++)this.p(x0+(x1-x0)*i/n,y0+(y1-y0)*i/n,c);return this}
  /** A dark skin round everything painted so far. */
  out(c,inner){const s=this.d.slice(),w=this.w,h=this.h,q=c32(c||'#17101f');for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=y*w+x;if(s[i]>>>24>40)continue;if(x>0&&s[i-1]>>>24>200||x<w-1&&s[i+1]>>>24>200||y>0&&s[i-w]>>>24>200||y<h-1&&s[i+w]>>>24>200)this.d[i]=q}return this}
  blit(p,x,y,flip,f){for(let j=0;j<p.h;j++)for(let i=0;i<p.w;i++){let c=p.d[j*p.w+i];if(c>>>24){if(f)c=f(c,i,j);const X=x+(flip?p.w-1-i:i),Y=y+j;if(X>=0&&Y>=0&&X<this.w&&Y<this.h)this.d[Y*this.w+X]=c}}return this}
  map(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const i=y*this.w+x;if(this.d[i]>>>24)this.d[i]=f(this.d[i],x,y)}return this}
  flipY(){const q=new Pix(this.w,this.h);for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++)q.d[(this.h-1-y)*this.w+x]=this.d[y*this.w+x];return q}
  half(){const q=new Pix(this.w>>1,this.h>>1);for(let y=0;y<q.h;y++)for(let x=0;x<q.w;x++){let c=0;for(const[a,b]of[[0,0],[1,0],[0,1],[1,1]]){const v=this.d[(y*2+b)*this.w+x*2+a];if(v>>>24)c=v}q.d[y*q.w+x]=c}return q}
  bytes(){return new Uint8Array(this.d.buffer)}
}
const pic=(w,h,f)=>{const p=new Pix(w,h);f(p);return p};
/** Noise that comes round again after n points. */
function wrapNoise(seed,cells,n){const r=RNG(seed),a=[];for(let i=0;i<cells*cells;i++)a.push(r());const s=n/cells;return(x,y)=>{x=((x%n)+n)%n/s;y=((y%n)+n)%n/s;const i=Math.floor(x),j=Math.floor(y);let u=x-i,v=y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);const g=(p,q)=>a[(q%cells)*cells+p%cells];return lerp(lerp(g(i,j),g(i+1,j),u),lerp(g(i,j+1),g(i+1,j+1),u),v)}}
/** Rock out of many stones, comes round after n. Gives [nearest, second, which]. */
function cellsOf(seed,k,n,flat){const r=RNG(seed),P=[],s=n/k;for(let j=0;j<k;j++)for(let i=0;i<k;i++)P.push([(i+.15+r()*.7)*s,(j+.15+r()*.7)*s,r()]);flat=flat||1;return(x,y)=>{let a=1e9,b=1e9,w=0,dx=0,dy=0;for(let i=0;i<P.length;i++){let u=x-P[i][0],v=y-P[i][1];if(u>n/2)u-=n;if(u<-n/2)u+=n;if(v>n/2)v-=n;if(v<-n/2)v+=n;v*=flat;const d=u*u+v*v;if(d<a){b=a;a=d;w=i;dx=u;dy=v}else if(d<b)b=d}return[Math.sqrt(a),Math.sqrt(b),P[w][2],dx,dy]}}
/* ---- the sheet: everything lies in one picture of 2048 x 4096 ---- */
const SHEET={w:2048,h:4096,y:0,rows:{},all:[],fresh:[]};
/** Lays a picture on the sheet and gives its place. Pictures of like height share a row. */
function lay(p){const S=SHEET,w=p.w+2,hh=Math.ceil((p.h+2)/8)*8;let row=S.rows[hh];if(!row||row.x+w>S.w){if(S.y+hh>S.h){console.warn('sheet full');return{x:0,y:0,w:1,h:1,p}}row=S.rows[hh]={x:0,y:S.y};S.y+=hh}const q={x:row.x+1,y:row.y+1,w:p.w,h:p.h,p};row.x+=w;S.all.push(q);S.fresh.push(q);return q}
/** Paints over a place that is there already (the hero's clothes). */
function relay(q,p){q.p=p;SHEET.fresh.push(q)}
/** A picture as a canvas for the pages of the bag; made once. */
function canvasOf(p,scale){const c=document.createElement('canvas');c.width=p.w;c.height=p.h;const g=c.getContext('2d');g.putImageData(new ImageData(new Uint8ClampedArray(p.d.buffer.slice(0)),p.w,p.h),0,0);return c}
