/* Coal & Bone: the hand that draws. Everything seen is put together here, dot by dot, when the page opens. No picture is loaded and no canvas is ever read back. */
'use strict';
const U32={};const u32=c=>{if(typeof c==='number')return c;let v=U32[c];if(v===undefined){const q=hex(c);v=U32[c]=(255<<24|q[2]<<16|q[1]<<8|q[0])>>>0}return v};
const mkc=(w,h)=>{const c=document.createElement('canvas');c.width=w;c.height=h;return c};
/** The plain picture (flat.js) is the usual one; the setting `two` brings the lit one in two windows back. */
const FLAT=(()=>{try{return!JSON.parse(localStorage.getItem('komurkemik.opt')||'{}').two}catch(e){return true}})();
class Px{constructor(w,h){this.w=w;this.h=h;this.d=new Uint32Array(w*h)}
  set(x,y,c){x=Math.floor(x);y=Math.floor(y);if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=c?u32(c):0;return this}
  get(x,y){return x>=0&&y>=0&&x<this.w&&y<this.h?this.d[y*this.w+x]:0}
  rect(x,y,w,h,c){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.set(x+i,y+j,c);return this}
  ell(cx,cy,rx,ry,c){for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const a=(x+.5-cx)/rx,b=(y+.5-cy)/ry;if(a*a+b*b<=1)this.set(x,y,c)}return this}
  line(x0,y0,x1,y1,c,t=1){const n=Math.ceil(Math.max(Math.abs(x1-x0),Math.abs(y1-y0))*1.5)+1;for(let i=0;i<=n;i++){const x=x0+(x1-x0)*i/n,y=y0+(y1-y0)*i/n;if(t<=1)this.set(x,y,c);else{const r=t/2;for(let a=-Math.floor(r);a<t-Math.floor(r);a++)for(let b=-Math.floor(r);b<t-Math.floor(r);b++)this.set(x+a,y+b,c)}}return this}
  poly(p,c){let a=1e9,b=-1e9;for(const q of p){a=Math.min(a,q[1]);b=Math.max(b,q[1])}for(let y=Math.floor(a);y<=b;y++){const X=[];for(let i=0;i<p.length;i++){const q=p[i],r=p[(i+1)%p.length],yy=y+.5;if(q[1]<=yy&&r[1]>yy||r[1]<=yy&&q[1]>yy)X.push(q[0]+(yy-q[1])/(r[1]-q[1])*(r[0]-q[0]))}X.sort((m,n)=>m-n);for(let i=0;i+1<X.length;i+=2)for(let x=Math.round(X[i]);x<Math.round(X[i+1]);x++)this.set(x,y,c)}return this}
  map(s,x0,y0,pal){s.split('/').forEach((r,y)=>{for(let x=0;x<r.length;x++){const c=pal[r[x]];if(c)this.set(x0+x,y0+y,c)}});return this}
  /** Big dots: each square of two by two becomes the colour it has most of. */
  coarse(){const w=this.w,h=this.h,d=this.d;for(let y=0;y<h;y+=2)for(let x=0;x<w;x+=2){const q=[];for(let j=0;j<2;j++)for(let i=0;i<2;i++)if(x+i<w&&y+j<h){const v=d[(y+j)*w+x+i];if(v)q.push(v)}let c=0,n=0;if(q.length>1)for(const v of q){const m=q.filter(z=>z===v).length;if(m>n){n=m;c=v}}for(let j=0;j<2;j++)for(let i=0;i<2;i++)if(x+i<w&&y+j<h)d[(y+j)*w+x+i]=c}return this}
  outline(c,diag){if(Px.big)return this;const s=this.d.slice(),w=this.w,h=this.h,v=u32(c);for(let y=0;y<h;y++)for(let x=0;x<w;x++)if(!s[y*w+x]){let k=x>0&&s[y*w+x-1]||x<w-1&&s[y*w+x+1]||y>0&&s[y*w-w+x]||y<h-1&&s[y*w+w+x];if(!k&&diag)k=x>0&&y>0&&s[y*w-w+x-1]||x<w-1&&y>0&&s[y*w-w+x+1];if(k)this.d[y*w+x]=v}return this}
  /** Light from above: the upper rim of each thing lighter, the lower darker. */
  rim(a=.3,b=.26){const s=this.d.slice(),w=this.w,h=this.h;for(let y=0;y<h;y++)for(let x=0;x<w;x++){const v=s[y*w+x];if(!v)continue;const up=y>0?s[y*w-w+x]:0,dn=y<h-1?s[y*w+w+x]:0;if(!up)this.d[y*w+x]=tone(v,a);else if(!dn)this.d[y*w+x]=tone(v,-b)}return this}
  blit(p,x0,y0,fl){for(let y=0;y<p.h;y++)for(let x=0;x<p.w;x++){const v=p.d[y*p.w+(fl?p.w-1-x:x)];if(v)this.set(x0+x,y0+y,v)}return this}
  tint(f){for(let i=0;i<this.d.length;i++)if(this.d[i])this.d[i]=f(this.d[i],i%this.w,i/this.w|0)>>>0;return this}
  /** Turned round a point, the nearest dot taken. */
  turn(a,cx,cy,W_,H_,ox,oy){const o=new Px(W_,H_),c=Math.cos(a),s=Math.sin(a);for(let y=0;y<H_;y++)for(let x=0;x<W_;x++){const u=x+.5-ox,v=y+.5-oy,X=Math.floor(u*c+v*s+cx),Y=Math.floor(-u*s+v*c+cy),q=this.get(X,Y);if(q)o.d[y*W_+x]=q}return o}
  flip(){const o=new Px(this.w,this.h);return o.blit(this,0,0,1)}
  cv(){if(this._c)return this._c;if(Px.big)this.coarse();const c=mkc(this.w,this.h),g=c.getContext('2d'),m=g.createImageData(this.w,this.h);new Uint32Array(m.data.buffer).set(this.d);g.putImageData(m,0,0);return this._c=c}}
Px.big=0;
const tone=(v,k)=>{let r=v&255,g=v>>8&255,b=v>>16&255;if(k>0){r+=(255-r)*k;g+=(248-g)*k;b+=(220-b)*k}else{k=-k;r+=(18-r)*k;g+=(12-g)*k;b+=(34-b)*k}return(255<<24|(b&255)<<16|(g&255)<<8|r&255)>>>0};
const ramp7={};const ramp=c=>ramp7[c]||(ramp7[c]=[mixc(c,'#0c0818',.82),mixc(c,'#140c24',.62),mixc(c,'#1a1030',.38),mixc(c,'#201434',.16),c,mixc(c,'#ffeec0',.22),mixc(c,'#fff6dc',.46),mixc(c,'#ffffff',.74)].map(u32));
const BAY=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5].map(v=>(v+.5)/16-.5);
/** A tone between steps is made with a weave of dots. */
const dith=(R,v,x,y)=>{const k=clamp(Math.floor(v+.5+BAY[(y&3)*4+(x&3)]*.9),0,R.length-1);return R[k]};
/* ---- ground that fits itself on every side: 64 dots ---- */
function seam(seed,per){const r=RNG(seed),n=new Float32Array(per*per);for(let i=0;i<n.length;i++)n[i]=r()*2-1;return(x,y)=>{const i=Math.floor(x),j=Math.floor(y);let u=x-i,v=y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);const m=(a,b)=>n[((b%per+per)%per)*per+(a%per+per)%per];return(m(i,j)*(1-u)+m(i+1,j)*u)*(1-v)+(m(i,j+1)*(1-u)+m(i+1,j+1)*u)*v}}
const NT=64;
function grain(seed){const a=seam(seed,4),b=seam(seed+1,8),c=seam(seed+2,16),d=seam(seed+3,32);return(x,y)=>a(x/16,y/16)*.45+b(x/8,y/8)*.3+c(x/4,y/4)*.17+d(x/2,y/2)*.08}
/** Cells round points: [how near the middle, how near the edge, which]. */
function stones(seed,n,sx=1,sy=1){const r=RNG(seed),P=[];for(let i=0;i<n;i++)P.push([r()*NT,r()*NT,r()]);return(x,y)=>{let a=1e9,b=1e9,w=0,ax=0,ay=0;for(let i=0;i<n;i++){let dx=Math.abs(x-P[i][0]),dy=Math.abs(y-P[i][1]),qx=x-P[i][0],qy=y-P[i][1];if(dx>NT/2){dx=NT-dx;qx=-sgn(qx)*dx}if(dy>NT/2){dy=NT-dy;qy=-sgn(qy)*dy}const d=Math.sqrt(dx*dx*sx+dy*dy*sy);if(d<a){b=a;a=d;w=i;ax=qx;ay=qy}else if(d<b)b=d}return{a,e:b-a,w:P[w][2],x:ax,y:ay}}}
const TEX={};
function ground(k){if(TEX[k])return TEX[k];const B=BIO[BI[k]],s=BI[k]*97+11,g=grain(s),g2=grain(s+50),R=ramp(B.c),n=NT*NT,tex=new Uint32Array(n),hardT=new Uint32Array(n),loose=new Uint32Array(n),brick=new Uint32Array(n),wall=new Uint32Array(n),glow=new Uint32Array(n);
  const st=stones(s+9,{ice:13,crystal:15,lava:17,star:14,coal:20}[k]||18,k==='lava'?1.7:1,k==='coal'?4:1),st2=stones(s+19,34),st3=stones(s+29,60),WR=ramp(mixc(B.c,'#141022',.42));let any=0;
  for(let y=0;y<NT;y++)for(let x=0;x<NT;x++){const i=y*NT+x,n1=g(x,y),n2=g2(x,y);let v=3.4+n1*1.5,gl=0,col=0;const q=st(x+n2*3,y+n1*3);
    switch(k){
      case'loam':{v=3.3+n1*1.7;const p=st2(x,y);if(p.w>.72&&p.a<2.6+p.w*1.6){v=4.6-p.y*.5-p.x*.2;if(p.a>2+p.w*1.5)v=1.6}if(Math.abs(g2(x*.5+9,y)*9%2)<.13&&n2>.05)v=5;break}
      case'coal':{const b=Math.sin((y+n1*9)/NT*TAU*4)*.9+n2*.9;v=3.1+b;if(q.e<1.1)v-=1.3;if(b>1.05)v=.9+n2;break}
      case'fungus':{v=3+n1*2;if(Math.abs(n2)<.045)v=5.3;const p=st3(x,y);if(p.w>.86&&p.a<1.7){col=u32(p.a<.9?'#d8ffb0':'#8cc060')}break}
      case'ice':{v=4.1+(q.x*.12-q.y*.17)+(q.w-.5)*1.5+n2*.3;if(q.e<.9)v=6.6;else if(q.e<1.8)v-=.8;break}
      case'candy':{const w=Math.sin((x+y+n1*13)/NT*TAU*4);v=w>.25?6.2+n2*.5:3.9+n2*.9+w*.5;const p=st3(x,y);if(p.w>.8&&p.a<1.25)col=u32(['#ffe060','#70e0d0','#ff6a7a','#a070ff'][Math.floor(p.w*97)%4]);break}
      case'bone':{v=3.5+n1*1.5;const p=st2(x,y);if(p.w>.66){const u=p.x*.8+p.y*.6,c=-p.x*.6+p.y*.8;if(Math.abs(u)<5&&Math.abs(c)<1.3||Math.hypot(Math.abs(u)-5,Math.abs(c)-1.1)<1.5)v=6.4-c*.5}break}
      case'sunken':{const ry=y>>3,rx=(x+(ry&1)*8)&15,o=h2((x+(ry&1)*8)>>4&3,ry,s);v=3.1+(o-.5)*1.7+n2*.7;if((y&7)===7||rx===15)v=1.2;else if((y&7)===0||rx===0)v+=.9;if(n1>.16)col=u32(n1>.3?'#4aa070':'#2f7a5c');break}
      case'crystal':{v=3.7+(q.x*.2-q.y*.22)+(q.w-.5)*2+n2*.2;if(q.e<1)v=6.8;if(q.w>.8&&q.a<2)gl=u32('#8050c0');break}
      case'lava':{v=3.5-q.a*.12+(q.w-.5)*1.3+n2*.6;if(q.e<1.2){v=.4;if(n1>.02){gl=u32(n1>.16?'#ffb040':'#d04a14');col=gl}}break}
      case'clock':{const px_=x&31,py_=y&15,o=h2(x>>5,y>>4,s);v=3.4+(o-.5)*1.2+n2*.9;if(px_===0||py_===0)v=5.4;if(px_===31||py_===15)v=1;if((px_===3||px_===28)&&(py_===3||py_===12))v=6.6;if((px_===3||px_===28)&&(py_===4||py_===13))v=1.2;const cx=((x+16)&63)-32+.5,cy=((y+8)&63)-32+.5,r_=Math.hypot(cx,cy),a_=Math.atan2(cy,cx);if(r_<11+(Math.sin(a_*9)>0?2:0)&&r_>6)v=4.9-cy*.09+n2*.5;else if(r_<=6&&r_>2.4)v=1.1;break}
      case'storm':{v=3+n1*1.7+(q.e<1?-1:0);const z=Math.abs(((x+Math.abs((y&15)-8)*1.6+n2*6)&31)-15);if(z<1.1&&n1>-.05){v=5.6;if(n1>.1){gl=u32('#6aa0ff');col=u32('#b8d8ff')}}break}
      case'star':{v=3+(q.w-.5)*1.8-q.y*.1+n1;if(q.e<.9)v=1;const p=st3(x,y);if(p.w>.82&&p.a<.9){col=u32('#f0e8ff');gl=u32(p.w>.9?'#b0a0ff':'#6050a0')}break}
      case'heart':{const r_=Math.abs(g(x*1+20,y)*1.0);v=3.1+n2*1.7;if(r_<.05){v=5.4;gl=u32('#c02038');col=u32('#ff5060')}else if(r_<.1)v=4.4;break}}
    if(gl)any=1;glow[i]=gl;tex[i]=col||dith(R,v,x,y);
    {const p=st2(x+n1*2,y+n2*2);let w=2.6+(p.w-.5)*1.5-p.y*.16-p.x*.07;if(p.e<1)w=.5;hardT[i]=dith(R,w,x,y)}
    {const p=st3(x,y);let w=4.5-p.y*.5-p.x*.22+(p.w-.5);if(p.e<1)w=.9;loose[i]=dith(R,w,x,y)}
    {const ry=y>>3,rx=(x+(ry&1)*8)&15,o=h2((x+(ry&1)*8)>>4&3,ry,s+4);let w=4.1+(o-.5)*1.3+n2*.8;if((y&7)===7||rx===15)w=1;else if((y&7)===0||rx===0)w+=1.1;brick[i]=dith(R,w,x,y)}
    wall[i]=col&&!gl?tone(col,-.72):dith(WR,Math.min(v,5)*.52-.35+n2*.5,x,y)}
  const cov={loam:['#5a8a34','#7cb040','#3c6428'],fungus:['#5ab060','#a8f0a0','#2c6a44'],ice:['#e8f6ff','#ffffff','#a8cce4'],candy:['#fff0f8','#ffffff','#f0a0c8'],sunken:['#2f9a7a','#70e0b0','#1c6050'],bone:['#e8dcb8','#fff8e0','#b8a47c'],lava:['#3a2420','#6a3c30','#1c1014'],star:['#8878d8','#d0c8ff','#4a3c88'],heart:['#a02040','#ff6070','#5a1028'],crystal:['#b898f0','#f0e0ff','#7050b0'],clock:['#a88040','#f0d080','#6a4a24'],storm:['#4a6aa8','#a0c8ff','#2c3c68'],coal:['#34303c','#5a5668','#1c1a24']}[k].map(u32);
  return TEX[k]={tex,hard:hardT,loose,brick,wall,glow:any?glow:null,R,cov,deep:k==='candy'?4:k==='ice'?3:k==='loam'||k==='fungus'||k==='sunken'?2.4:k==='heart'?3:0}}
/* ---- ore in the rock: 16 dots, four of each ---- */
const GLOWS={Gc:1,P:.8,Vn:.5,Ec:.8,Mg:1,Fc:.7,Op:.8,U:1,Yd:.7,Ay:.9,Kb:.8,Yk:1,Rb:.4,Tz:.35,At:.35,Am:.25,Aq:.3,Jd:.25,D:.5,Ss:.4,Lo:.2,Fz:.3};
const ORE={};
function oreArt(i){if(ORE[i])return ORE[i];const e=EL[i],r=RNG(i*77+5),V=[];const c=e.c,l=e.l,d=mixc(e.c,'#0c0818',.62),o=mixc(e.c,'#08060f',.84),h=mixc(e.l,'#ffffff',.6);
  for(let v=0;v<4;v++){const p=new Px(16,16),spots=[];const n=e.sh==='gem'?r.i(1,2):e.sh==='seam'?1:r.i(3,5);for(let t_=0;t_<40&&spots.length<n;t_++){const x=r.i(3,12),y=r.i(3,12);if(spots.every(q=>Math.hypot(q[0]-x,q[1]-y)>4.4))spots.push([x,y])}
    const blob=(x,y,s)=>{switch(e.sh){
      case'nug':p.ell(x+.5,y+.5,s+.6,s,d).ell(x+.2,y,s,s-.5,c);p.set(x-1,y-1,l).set(x,y-1,l).set(x-1,y-2+(s>2?0:1),h);break;
      case'shard':p.poly([[x-1.5,y+3],[x+.5,y-4],[x+3,y+2]],c).line(x,y-3,x+2,y+1,l).line(x-1,y+2,x+2,y+2,d);break;
      case'crys':p.poly([[x-1,y+3],[x-2,y-1],[x,y-4],[x+2,y-1],[x+1.6,y+3]],c).line(x-1,y-2,x-1,y+2,l).line(x+1,y-1,x+1,y+2,d).set(x,y-3,h);break;
      case'gem':p.poly([[x-3,y-1],[x-1.5,y-3],[x+2.5,y-3],[x+4,y-1],[x+.5,y+4]],c).line(x-1,y-3,x+1,y-3,h).line(x-2,y-1,x+2,y-1,l).line(x+1,y,x,y+2,d).set(x-1,y-2,h);break;
      case'orb':p.ell(x+.5,y+.5,s+.9,s+.9,d).ell(x+.3,y+.2,s+.4,s+.4,c).ell(x-.2,y-.4,s*.5,s*.5,l).set(x-1,y-1,h);break;
      case'cube':p.rect(x-2,y-1,4,4,c).rect(x-2,y-2,4,1,l).rect(x+2,y-1,1,4,d).set(x-2,y-2,h);break;
      case'cap':p.rect(x,y,2,4,l).ell(x+1,y,3.2,2.4,c).rect(x-1,y-2,2,1,h).set(x+2,y-1,l).rect(x-2,y+1,6,1,d);break;
      case'tusk':p.line(x-3,y+2,x,y-1,c,2).line(x,y-1,x+3,y-2,c,2).set(x+3,y-3,h).line(x-3,y+1,x,y-2,l);break;
      case'coil':for(let a=0;a<14;a++){const q=a*.62,R_=.4+a*.24;p.set(x+.5+Math.cos(q)*R_,y+.5+Math.sin(q)*R_,a%3?c:l)}break;
      case'gear':for(let a=0;a<8;a++)p.set(x+.5+Math.cos(a*TAU/8)*3.3,y+.5+Math.sin(a*TAU/8)*3.3,c);p.ell(x+.5,y+.5,2.7,2.7,c).ell(x+.5,y+.5,1.1,1.1,o).set(x-1,y-2,l).set(x,y-2,l);break;
      case'drop':p.ell(x+.5,y+1.5,2.3,2.2,c).set(x,y-1,c).set(x+1,y-1,c).set(x,y-2,l).set(x-1,y+1,h).set(x-1,y+2,l);break}};
    if(e.sh==='seam'){let y=r.i(5,10);for(let x=0;x<16;x++){if(r.c(.4))y+=r.i(-1,1);y=clamp(y,4,11);const w=2+(r.c(.5)?1:0);for(let k=-w;k<=w;k++)p.set(x,y+k,k===-w?l:k===w?d:r.c(.14)?h:r.c(.25)?d:c)}}
    else for(const q of spots)blob(q[0],q[1],r.r(1.5,2.5));
    const g=GLOWS[e.s]?p.d.slice():null;p.outline(o);V.push({p,g})}
  return ORE[i]=V}
/* ---- things on a shelf: 16 or 20 dots ---- */
const ICO={};
const icon=(k,f)=>ICO[k]||(ICO[k]=f().cv());
function elIcon(i){return icon('e'+i,()=>{const e=EL[i],p=new Px(16,16),c=e.c,l=e.l,d=mixc(c,'#0c0818',.5),h=mixc(l,'#ffffff',.65);switch(e.sh){
    case'nug':p.ell(8,9,6,4.8,d).ell(7.5,8,5.5,4,c).ell(5.6,6.6,2.6,1.7,l).rect(4,5,2,1,h).ell(11,10,1.5,1,d);break;
    case'shard':p.poly([[2,13],[6,2],[9,12]],c).poly([[7,14],[12,5],[14,13]],c).line(6,3,4,11,l).line(12,6,11,12,l).line(7,5,9,11,d).set(6,2,h);break;
    case'crys':p.poly([[3,14],[2,7],[4.5,3],[7,7],[7,14]],c).poly([[7,14],[7,4],[9.5,0],[12,4],[12,14]],c).rect(4,6,1,7,l).rect(8,4,1,9,l).rect(11,5,1,9,d).rect(6,8,1,6,d).set(9,1,h);break;
    case'gem':p.poly([[1,6],[4,2],[12,2],[15,6],[8,15]],c).rect(4,2,8,1,h).line(1,6,14,6,l).poly([[5,6],[11,6],[8,14]],l).poly([[8,6],[11,6],[8,14]],c).line(13,7,9,13,d);break;
    case'orb':p.ell(8,8.5,6,6,d).ell(7.5,8,5.4,5.3,c).ell(6,6.2,2.7,2.4,l).rect(5,4,2,1,h);break;
    case'cube':p.poly([[1,5],[8,2],[15,5],[8,8.5]],l).poly([[1,5],[8,8.5],[8,15],[1,12]],c).poly([[8,8.5],[15,5],[15,12],[8,15]],d).line(2,5,7,3,h);break;
    case'cap':p.rect(6,8,4,7,l).rect(9,8,1,7,c).ell(8,7,7,5,c).rect(1,8,14,1,d).ell(5.4,5,1.8,1.2,l).ell(11,6,1.2,1,l).rect(5,3,3,1,h);break;
    case'tusk':p.line(2,13,6,8,c,4).line(6,8,13,3,c,3).line(2,12,6,7,l).line(6,7,13,2,l).set(14,2,h);break;
    case'coil':for(let a=0;a<46;a++){const q=a*.26,r_=.5+a*.137;p.set(8+Math.cos(q)*r_,8+Math.sin(q)*r_,a%4?c:l);p.set(8.8+Math.cos(q)*r_,8.6+Math.sin(q)*r_,d)}break;
    case'gear':for(let a=0;a<8;a++)p.ell(8+Math.cos(a*TAU/8)*6,8+Math.sin(a*TAU/8)*6,1.6,1.6,c);p.ell(8,8,5.4,5.4,c).ell(8,8,2,2,'#140c1c').ell(6,5.6,2,1,l);break;
    case'drop':p.ell(8,10,5,4.8,c).poly([[8,1],[4,8],[12,8]],c).ell(6.2,10,1.6,2.4,l).set(6,8,h).line(11,8,12,11,d);break;
    case'seam':p.poly([[1,10],[4,4],[10,3],[15,7],[13,13],[5,14]],c).poly([[4,4],[10,3],[8,7],[3,8]],l).poly([[8,7],[15,7],[13,13],[9,12]],d).rect(5,4,3,1,h);break}
  return p.outline(mixc(c,'#08060f',.86))})}
const elSmall=i=>icon('s'+i,()=>{const V=oreArt(i),e=EL[i],p=new Px(9,9);p.ell(4.5,4.5,3.2,3,e.c).rect(3,2,2,1,e.l).set(3,3,e.l).rect(4,6,3,1,mixc(e.c,'#0c0818',.5));return p.outline(mixc(e.c,'#08060f',.86))});
/** A weapon lying to the right, the hand at 6,6. */
function wepPx(k){const m=MK[k],c0=m?EL[m.cs[0][0]]:null,c1=m?EL[m.cs[1]?m.cs[1][0]:m.cs[0][0]]:null,c=c0?c0.c:'#8a8a90',l=c0?c0.l:'#d8d8e0',d=mixc(c,'#0c0818',.5),a=c1?c1.c:'#7a5030',al=c1?c1.l:'#b08050',wd='#7a4c2a',wl='#a87444',p=new Px(28,14);
  switch(m?m.cls:'fist'){
    case'blade':{const L=m.s<2?13:m.x==='fast'?22:m.s>=7?23:20,w=m.s>=7?3:m.x==='fast'?1:2;p.rect(3,6,4,2,wd).rect(7,4,1,6,a).set(2,6,al);p.rect(8,7-w,L-8,w,l).rect(8,7,L-8,w===1?1:2,c).set(L,6,l).set(L,7,c);if(m.x==='burn')p.ell(L-1,6,3,3,'#ff9020').ell(L-1,6,1.6,1.6,'#ffe890');if(w>2)p.rect(8,9,L-10,1,d);break}
    case'spear':p.rect(0,6,19,1,wl).rect(0,7,19,1,wd).poly([[18,3.5],[26,7],[18,10.5]],c).line(18,4,24,6,l).rect(17,5,1,4,a);break;
    case'hammer':if(m.h==='cut'){p.rect(0,6,20,1,wl).rect(0,7,20,1,wd).poly([[19,7],[17,1],[22,0],[27,6],[22,4]],c).line(18,1,25,4,l);break}p.rect(1,6,17,1,wl).rect(1,7,17,1,wd).rect(16,1,7,12,c).rect(16,1,7,2,l).rect(21,3,2,10,d).rect(17,5,2,4,a);break;
    case'shield':p.ell(13,7,5,6.6,d).ell(12.6,6.6,4.2,5.8,c).ell(11.6,4.6,2,2.4,l).ell(13,7,1.6,1.6,al);break;
    case'bow':for(let i=-6;i<=6;i++)p.set(12-i*i*.13,7+i,i%3?c:l).set(11-i*i*.13,7+i,d);p.line(7,1,7,13,'#e0d8c8').rect(6,6,6,1,al);break;
    case'xbow':p.rect(2,6,16,2,wd).rect(2,6,16,1,wl).line(15,1,18,6,c,2).line(15,12,18,7,c,2).line(15,1,11,6,'#e0d8c8').line(15,12,11,7,'#e0d8c8').rect(18,6,4,1,l);break;
    case'gun':p.poly([[1,6],[7,5],[8,8],[2,11]],wd).rect(7,5,15,2,c).rect(7,5,15,1,l).rect(8,7,6,1,d).rect(10,7,2,2,a);if(m.x==='fast')p.ell(12,8,3,3,a).set(12,8,al);if(m.x==='burn')p.rect(20,4,3,4,a).rect(22,5,1,2,'#ffd060');break;
    case'shot':p.poly([[1,6],[7,5],[8,8],[2,11]],wd).rect(7,4,11,4,c).rect(7,4,11,1,l).rect(18,3,2,6,d).rect(9,8,4,1,a);break;
    case'sniper':p.poly([[0,6],[7,5],[8,8],[1,11]],wd).rect(7,5,20,2,c).rect(7,5,20,1,l).rect(10,2,6,2,a).set(10,2,al).rect(24,4,2,4,d);break;
    case'throw':p.ell(12,7,4.6,4.6,d).ell(11.6,6.6,3.9,3.9,c).ell(10.2,5,1.4,1.2,l).line(14,3,17,1,wl).set(17,0,'#ffe070').set(18,1,'#ff9030');break;
    case'spray':p.ell(8,8,4.6,4.2,c).ell(7,6.6,2,1.4,l).rect(11,6,8,2,a).rect(11,6,8,1,al).rect(18,4,3,6,d).set(21,6,'#ffd060').set(21,7,'#ff8030');break;
    case'arc':p.rect(2,6,12,2,wd).rect(2,6,12,1,wl).rect(9,4,2,6,c).rect(12,4,2,6,c).ell(18,7,3.4,3.4,c).ell(17.4,6.4,2,2,l).set(17,5,'#ffffff');break;
    case'bell':p.rect(8,0,2,3,wl).poly([[6,3],[12,3],[14,11],[4,11]],c).rect(6,4,2,6,l).rect(11,4,1,7,d).rect(3,11,12,1,l).ell(9,12.6,1.4,1,a);break;
    case'medic':p.rect(4,4,11,8,c).rect(4,4,11,2,l).rect(13,6,2,6,d).rect(8,6,3,5,'#f4fff0').rect(7,7,5,3,'#f4fff0').rect(9,7,1,3,'#3aa050').rect(8,8,3,1,'#3aa050').line(6,3,12,3,wd);break;
    case'wrench':p.rect(3,6,14,2,c).rect(3,6,14,1,l).ell(20,7,4,4.4,c).rect(20,5,5,4,0).rect(19,3,2,1,l).ell(3,7,2,2,a);break;
    case'flag':p.rect(6,0,1,14,wl).rect(7,0,14,8,c).rect(7,0,14,1,l).rect(7,7,14,1,d).poly([[21,0],[17,4],[21,8]],0).ell(12,4,2.2,2.2,al);break}
  return p}
const HELD={};
/** In the hand, turned to one of 24 ways. */
function held(k,a){const n=((Math.round(a/TAU*24)%24)+24)%24,q=k+n;return HELD[q]||(HELD[q]=wepPx(k).outline('#120c18').turn(n/24*TAU,6.5,7,44,44,22,22).cv())}
function mkIcon(k){return icon(k,()=>{const m=MK[k],p=new Px(20,20),c=m.cs[0]?EL[m.cs[0][0]]:EL[6],b=m.cs[1]?EL[m.cs[1][0]]:c,C=c.c,L=c.l,D=mixc(C,'#0c0818',.5),K=b.c,M_=b.l,wd='#7a4c2a',wl='#a87444',o='#100a16';
  if(m.g==='wep'){const q=wepPx(k);if(['shield','throw','bell','medic'].includes(m.cls))return new Px(20,20).blit(q,m.cls==='shield'?-3:m.cls==='throw'?-2:1,3).outline(o);if(m.cls==='flag')return new Px(24,20).blit(q,-1,3).outline(o);const t_=q.turn(-TAU/8,13,7,20,20,10,10);return t_.outline(o)}
  switch(m.g){
    case'arm':p.poly([[3,4],[7,2],[13,2],[17,4],[16,9],[15,18],[5,18],[4,9]],C).poly([[3,4],[7,2],[7,8],[4,9]],L).rect(8,2,4,3,o).rect(13,6,2,12,D).rect(6,7,2,10,L).rect(5,14,11,2,K).rect(9,14,2,2,M_);if(m.s>4)p.ell(4,5,2.6,2.2,K).ell(16,5,2.6,2.2,K).set(3,4,M_).set(15,4,M_);if(m.s>7)p.poly([[10,7],[12,10],[10,13],[8,10]],M_);break;
    case'cha':p.line(4,2,9,8,'#c8b890').line(15,2,11,8,'#c8b890').ell(10,12,5.4,5.4,D).ell(9.7,11.7,4.6,4.6,C).ell(8.4,10,2,1.7,L).ell(10,12,1.6,1.6,K).set(8,9,'#ffffff');break;
    case'pick':if(m.s>=5){p.poly([[9,16],[3,10],[8,5],[14,11]],K).poly([[8,5],[14,11],[18,2]],C).line(9,5,17,2,L).line(11,7,15,6,D).line(12,9,16,4,D).rect(4,13,4,4,wd).line(4,10,8,6,M_)}else{p.line(4,17,13,6,wd,2).line(4,16,12,6,wl);for(let i=-8;i<=8;i++){const x=12+i*.72,y=5+i*.72+i*i*.0;p.set(12+i*.78-Math.abs(i)*.18,5+i*.62+Math.abs(i)*.3,C)}p.poly([[4,2],[12,2],[16,6],[18,15],[14,8],[10,5]],C).line(5,2,12,3,L).line(13,4,17,12,D)}break;
    case'lamp':p.rect(7,1,6,1,wl).rect(6,2,1,3,wl).rect(13,2,1,3,wl).rect(5,5,10,2,K).rect(6,7,8,8,'#3a2a20').ell(10,11,3.4,3.9,m.s>2?L:'#ffc050').ell(10,12,1.8,2.2,'#fffbe0').rect(4,15,12,3,K).rect(5,5,9,1,M_).rect(5,15,10,1,M_);break;
    case'bag':p.ell(10,12,7.4,6.6,C).ell(8,9.6,3.4,3,L).rect(7,4,6,3,K).rect(6,3,8,1,M_).ell(14,14,2.6,3,D).rect(6,11,9,1,K);break;
    case'boot':p.rect(6,3,6,10,C).rect(6,3,2,10,L).poly([[6,12],[12,12],[17,14],[17,17],[6,17]],C).rect(5,16,13,2,K).rect(5,3,8,2,K).rect(11,5,1,7,D);break;
    case'suit':if(k==='mask')p.ell(10,9,6.6,6.6,C).ell(7.4,8,2,2.2,'#a8e0ff').ell(12.6,8,2,2.2,'#a8e0ff').ell(10,14,3.2,3.2,K).rect(8,13,4,1,M_).rect(8,15,4,1,M_);else if(k==='helm')p.ell(10,9.5,7.6,7.6,C).ell(8,6,3,2,L).ell(10,10,4.2,4.2,D).ell(10,10,3.2,3.2,'#80d8f0').set(8,8,'#ffffff').rect(4,16,12,3,K);else if(k==='soles')p.ell(6.5,10,3,7,C).ell(13.5,10,3,7,C).rect(5,8,3,1,K).rect(12,8,3,1,K).rect(5,12,3,1,K).rect(12,12,3,1,K).rect(5,5,2,2,L).rect(12,5,2,2,L);else if(k==='gloves')p.rect(4,8,7,9,C).rect(4,3,2,6,C).rect(7,2,2,7,C).rect(10,4,2,6,C).rect(11,10,4,3,C).rect(4,15,7,3,K).rect(4,8,2,7,L);else if(k==='magnet')p.ell(10,9,7.4,7.4,'#c83040').ell(10,9,3.4,3.4,0).rect(2,9,16,10,0).rect(3,9,4,6,'#c83040').rect(13,9,4,6,'#c83040').rect(3,14,4,4,'#e0e8f0').rect(13,14,4,4,'#e0e8f0').rect(4,5,2,4,'#ff8080');else if(k==='ear')p.poly([[2,15],[5,18],[18,8],[11,2]],C).ell(14.6,5,4.6,4.4,K).ell(14.6,5,2.8,2.6,o).line(4,15,11,5,L);else p.poly([[6,2],[14,2],[18,8],[16,18],[4,18],[2,8]],C).poly([[6,2],[10,5],[8,18],[4,18],[2,8]],L).rect(9,5,2,13,D).ell(10,4,2.6,2,K).rect(5,14,10,1,K);break;
    case'bomb':if(k==='hopper')p.poly([[2,4],[18,4],[13,12],[7,12]],C).rect(2,3,16,2,L).rect(7,12,6,5,K).rect(7,12,2,5,M_);else if(k==='jelly')p.rect(5,6,10,11,'#c8e8d8').rect(6,8,8,8,C).rect(6,8,2,7,L).rect(6,3,8,3,wd).rect(6,3,8,1,wl);else if(k==='dynamite')for(const x of[4,8,12])p.rect(x,6,4,12,'#c03028').rect(x,6,1,12,'#ff7060').rect(x+3,6,1,12,'#701818');else if(k==='cracker')p.poly([[5,8],[12,5],[15,12],[8,16]],C).line(6,8,12,6,L).line(13,5,16,2,wl).set(16,1,'#ffe070');else p.poly([[7,18],[7,7],[10,2],[13,7],[13,18]],C).rect(8,6,1,12,L).rect(12,7,1,11,D).rect(5,15,10,2,K);if(k==='dynamite')p.rect(4,10,12,2,wd).line(10,5,13,2,wl).set(13,1,'#ffe070');break;
    case'shell':p.ell(10,11,7,7,D).ell(9.6,10.5,6.2,6.2,C).ell(7.6,8,2.6,2.2,L).rect(3,11,14,1,K).set(7,6,'#ffffff').rect(8,2,4,3,wd).rect(8,2,4,1,wl);break;
    case'meal':p.ell(10,11,8,5.4,'#8a5a38').ell(10,10,7,3.6,C).ell(8,9.4,2.6,1.2,L).ell(12.6,10.6,1.4,.9,K).rect(5,15,10,2,'#5c3820').line(7,5,8,2,'#d8d0d8').line(11,5,12,2,'#d8d0d8');break}
  return p.outline(o)})}
