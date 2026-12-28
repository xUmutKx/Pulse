'use strict';
/* Söğütlü: pixel tools. Every picture of the game is drawn by these from code. */
const TR=(navigator.language||'').startsWith('tr'),t=(en,tr)=>TR?tr:en;
const L=a=>Array.isArray(a)?a[TR?1:0]:a;
const clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k;
const HC={};
const C=s=>{if(typeof s==='number')return s;let v=HC[s];if(v===undefined){const n=parseInt(s.slice(1),16);v=HC[s]=(0xff000000|((n&255)<<16)|(n&0xff00)|(n>>16))>>>0}return v};
const R=(...a)=>a.map(C);
const rgb=c=>[c&255,(c>>8)&255,(c>>16)&255];
const mk=(r,g,b,a=255)=>((a<<24)|(clamp(b,0,255)<<16)|(clamp(g,0,255)<<8)|clamp(r,0,255))>>>0;
const mix=(a,b,k)=>{a=C(a);b=C(b);const p=rgb(a),q=rgb(b);return mk(Math.round(lerp(p[0],q[0],k)),Math.round(lerp(p[1],q[1],k)),Math.round(lerp(p[2],q[2],k)))};
const mul=(c,k)=>{const p=rgb(C(c));return mk(Math.round(p[0]*k),Math.round(p[1]*k),Math.round(p[2]*k))};
// shadows go to violet, lights to yellow: gives warmth to every ramp made from one colour
const dk=(c,k)=>mix(c,'#2a1a3a',k),lt=(c,k)=>mix(c,'#fff2c0',k);
const ramp5=c=>[dk(c,.58),dk(c,.32),C(c),lt(c,.25),lt(c,.52)];
const css=c=>{const p=rgb(C(c));return`rgb(${p[0]},${p[1]},${p[2]})`};
const h2=(x,y,s=0)=>{let n=(x*374761393+y*668265263+s*1274126177)|0;n=Math.imul(n^(n>>>13),1274126177);return((n^(n>>>16))>>>0)/4294967296};
const rng=s=>{let a=(s*2654435761)>>>0;return()=>{a=(a+0x6D2B79F5)>>>0;let q=a;q=Math.imul(q^(q>>>15),q|1);q^=q+Math.imul(q^(q>>>7),q|61);return((q^(q>>>14))>>>0)/4294967296}};
const vn=(x,y,s)=>{const xi=Math.floor(x),yi=Math.floor(y),f=x-xi,g=y-yi,u=f*f*(3-2*f),v=g*g*(3-2*g);return lerp(lerp(h2(xi,yi,s),h2(xi+1,yi,s),u),lerp(h2(xi,yi+1,s),h2(xi+1,yi+1,s),u),v)};
const BAY=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5].map(v=>(v+.5)/16);
const mkc=(w,h)=>{const c=document.createElement('canvas');c.width=w;c.height=h;return c};
class Pix{
 constructor(w,h){this.w=w;this.h=h;this.d=new Uint32Array(w*h)}
 set(x,y,c){x|=0;y|=0;if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=C(c);return this}
 get(x,y){return x>=0&&y>=0&&x<this.w&&y<this.h?this.d[(y|0)*this.w+(x|0)]:0}
 rect(x,y,w,h,c){c=C(c);for(let j=y|0;j<(y|0)+h;j++)for(let i=x|0;i<(x|0)+w;i++)this.set(i,j,c);return this}
 hl(x,y,w,c){return this.rect(x,y,w,1,c)}
 vl(x,y,h,c){return this.rect(x,y,1,h,c)}
 line(x0,y0,x1,y1,c,w=1){const n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0),1);for(let i=0;i<=n;i++)this.rect(Math.round(lerp(x0,x1,i/n)),Math.round(lerp(y0,y1,i/n)),w,1,c);return this}
 ell(cx,cy,rx,ry,c){c=C(c);for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const a=(x-cx)/rx,b=(y-cy)/ry;if(a*a+b*b<=1)this.set(x,y,c)}return this}
 // a lit round body: ramp goes dark to light, o = {n:edge noise, dit:dither, s:seed, lx,ly}
 ball(cx,cy,rx,ry,rp,o={}){const{n=0,dit=0,s=1,lx=-.5,ly=-.68,lo=0,hi=1}=o,N=rp.length;
  for(let y=Math.floor(cy-ry-2);y<=cy+ry+2;y++)for(let x=Math.floor(cx-rx-2);x<=cx+rx+2;x++){
   let a=(x-cx)/rx,b=(y-cy)/ry,q=a*a+b*b;if(n)q+=(vn(x*.45,y*.45,s)-.5)*n*2;if(q>1)continue;
   const z=Math.sqrt(Math.max(0,1-q));let l=(a*lx+b*ly+z*.55+.62)/1.75;l=lo+(hi-lo)*clamp(l,0,.999);
   if(dit)l+=(BAY[(y&3)*4+(x&3)]-.5)*dit;if(o.ln)l+=(h2(x>>1,y>>1,s)-.5)*o.ln;this.set(x,y,rp[clamp(Math.floor(l*N),0,N-1)])}return this}
 poly(pts,c){c=C(c);let y0=1e9,y1=-1e9;for(const p of pts){y0=Math.min(y0,p[1]);y1=Math.max(y1,p[1])}
  for(let y=Math.floor(y0);y<=y1;y++){const xs=[];for(let i=0;i<pts.length;i++){const a=pts[i],b=pts[(i+1)%pts.length];const yy=y+.5;if((a[1]<=yy)!==(b[1]<=yy))xs.push(a[0]+(yy-a[1])*(b[0]-a[0])/(b[1]-a[1]))}xs.sort((a,b)=>a-b);
   for(let i=0;i+1<xs.length;i+=2)for(let x=Math.round(xs[i]);x<Math.round(xs[i+1]);x++)this.set(x,y,c)}return this}
 map(rows,x,y,pal){rows=typeof rows==='string'?rows.split('/'):rows;for(let j=0;j<rows.length;j++)for(let i=0;i<rows[j].length;i++){const c=pal[rows[j][i]];if(c!==undefined)this.set(x+i,y+j,c)}return this}
 put(p,x,y,flip){for(let j=0;j<p.h;j++)for(let i=0;i<p.w;i++){const c=p.d[j*p.w+i];if(c)this.set(x+(flip?p.w-1-i:i),y+j,c)}return this}
 each(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const c=this.d[y*this.w+x];if(c){const n=f(x,y,c);if(n!==undefined)this.d[y*this.w+x]=C(n)}}return this}
 // thin dark outline that takes the hue of what it surrounds
 outline(k=.68,diag=false){const s=this.d.slice(),w=this.w,h=this.h,D=C('#1c1226');for(let y=0;y<h;y++)for(let x=0;x<w;x++){if(s[y*w+x])continue;let c=0;
   if(x>0&&s[y*w+x-1])c=s[y*w+x-1];else if(x<w-1&&s[y*w+x+1])c=s[y*w+x+1];else if(y<h-1&&s[y*w+w+x])c=s[y*w+w+x];else if(y>0&&s[y*w-w+x])c=s[y*w-w+x];
   if(c)this.d[y*w+x]=mix(c,D,k)}return this}
 flip(){const p=new Pix(this.w,this.h);p.put(this,0,0,true);return p}
 clone(){const p=new Pix(this.w,this.h);p.d.set(this.d);return p}
 // snow on everything that looks up
 snow(k=1,s=5){const W=R('#ffffff','#e6effa','#c3d3ea'),src=this.d.slice(),w=this.w;for(let x=0;x<w;x++){for(let y=0;y<this.h;y++)if(src[y*w+x]&&(y===0||!src[(y-1)*w+x])){const n=Math.round((1+h2(x>>1,y>>2,s)*2)*k);for(let i=0;i<n;i++)if(src[(y+i)*w+x])this.d[(y+i)*w+x]=W[i===0?0:i===n-1?2:1]}}return this}
 cv(){const c=mkc(this.w,this.h);const im=new ImageData(new Uint8ClampedArray(this.d.buffer.slice(0)),this.w,this.h);c.getContext('2d').putImageData(im,0,0);return c}
}
const P=(w,h)=>new Pix(w,h);
