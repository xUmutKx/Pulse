'use strict';
// Loaded Dice: the picture machine. Pixel pictures are painted by our own little painter into an atlas; WebGL draws them as sprites that tilt, burn and glow,
// over marbled paper that swirls, and the whole goes through an old tube screen.
const PAL={k:0x1a0f18,K:0x34202c,n:0x55301f,b:0x85502c,o:0xb97e42,s:0xe0ae62,y:0xf6d98c,w:0xfdf5de,g:0x4d4a5c,G:0x8b8a9c,L:0xc9c9d6,r:0xd2353c,R:0x86202e,p:0xf39a94,a:0xf27d2a,A:0xb84a1e,f:0xffcf3f,e:0x4a9a4e,E:0x22553c,l:0xa4d152,t:0x2ba49a,T:0x185a62,c:0x86e4d6,u:0x3f6cc4,U:0x24336e,i:0x84b8f4,v:0x8450b8,V:0x472c74,m:0xd29aea,q:0xe6b083,Q:0xb57d52};
const rgb=h=>[h>>16&255,h>>8&255,h&255];
/** A picture of w by h in colours (numbers) and holes (-1). */
class Pix{
  constructor(w,h){this.w=w;this.h=h;this.d=new Int32Array(w*h).fill(-1)}
  set(x,y,c){x|=0;y|=0;if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=c}
  get(x,y){return x<0||y<0||x>=this.w||y>=this.h?-1:this.d[y*this.w+x]}
  rect(x,y,w,h,c){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.set(x+i,y+j,c)}
  ell(cx,cy,rx,ry,c){for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const a=(x-cx)/(rx+.15),b=(y-cy)/(ry+.15);if(a*a+b*b<=1)this.set(x,y,c)}}
  ring(cx,cy,r,t,c,ry=r){for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-r);x<=cx+r;x++){const a=(x-cx)/(r+.15),b=(y-cy)/(ry+.15),q=(x-cx)/Math.max(.1,r-t+.15),z=(y-cy)/Math.max(.1,ry-t+.15);if(a*a+b*b<=1&&q*q+z*z>1)this.set(x,y,c)}}
  line(x0,y0,x1,y1,c,t=1){const n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0),1);for(let i=0;i<=n;i++){const x=Math.round(x0+(x1-x0)*i/n),y=Math.round(y0+(y1-y0)*i/n);if(t===1)this.set(x,y,c);else{const o=t-1>>1;this.rect(x-o,y-o,t,t,c)}}}
  poly(p,c){let a=1e9,b=-1e9;for(let i=1;i<p.length;i+=2){a=Math.min(a,p[i]);b=Math.max(b,p[i])}for(let y=Math.floor(a);y<=b;y++){const X=[];for(let i=0;i<p.length;i+=2){const x0=p[i],y0=p[i+1],x1=p[(i+2)%p.length],y1=p[(i+3)%p.length];if((y0<=y&&y1>y)||(y1<=y&&y0>y))X.push(x0+(y-y0)/(y1-y0)*(x1-x0))}X.sort((q,w)=>q-w);for(let i=0;i+1<X.length;i+=2)for(let x=Math.ceil(X[i]-.5);x<=X[i+1]+.5-1e-6;x++)this.set(x,y,c)}for(let i=0;i<p.length;i+=2)this.line(p[i],p[i+1],p[(i+2)%p.length],p[(i+3)%p.length],c)}
  mirror(){for(let y=0;y<this.h;y++)for(let x=0;x<this.w>>1;x++){const c=this.get(x,y);if(c>=0)this.set(this.w-1-x,y,c)}}
  /** Paints from words: o ellipse, c ring, r box, l line, p shape, d dots, m mirror; the second letter is the colour (. a hole). */
  draw(s,dx=0,dy=0){for(const k of s.trim().split(/\s+/)){if(k==='m'){this.mirror();continue}const c=k[1]==='.'?-1:PAL[k[1]],n=k.slice(2).split(',').map(Number);
    if(k[0]==='o')this.ell(n[0]+dx,n[1]+dy,n[2],n[3]??n[2],c);else if(k[0]==='c')this.ring(n[0]+dx,n[1]+dy,n[2],n[3]||1,c,n[4]??n[2]);else if(k[0]==='r')this.rect(n[0]+dx,n[1]+dy,n[2],n[3],c);else if(k[0]==='l')this.line(n[0]+dx,n[1]+dy,n[2]+dx,n[3]+dy,c,n[4]||1);
    else if(k[0]==='p')this.poly(n.map((v,i)=>v+(i&1?dy:dx)),c);else if(k[0]==='d')for(let i=0;i<n.length;i+=2)this.set(n[i]+dx,n[i+1]+dy,c)}return this}
  /** Light from the upper left: every patch of colour gets a bright rim above and a dark one below. */
  shade(a=.2,b=.24){const o=this.d.slice(),w=this.w;for(let y=0;y<this.h;y++)for(let x=0;x<w;x++){const c=o[y*w+x];if(c<0)continue;const at=(i,j)=>i<0||j<0||i>=w||j>=this.h?-1:o[j*w+i],u=at(x,y-1)!==c,l=at(x-1,y)!==c,d=at(x,y+1)!==c,r=at(x+1,y)!==c;if((u&&d)||(l&&r))continue;if(u||l&&!d)this.d[y*w+x]=lite(c,a);else if(d||r)this.d[y*w+x]=lite(c,-b)}return this}
  outline(c=PAL.k,diag){const o=this.d.slice(),w=this.w,at=(i,j)=>i<0||j<0||i>=w||j>=this.h?-1:o[j*w+i];for(let y=0;y<this.h;y++)for(let x=0;x<w;x++)if(o[y*w+x]<0&&(at(x-1,y)>=0||at(x+1,y)>=0||at(x,y-1)>=0||at(x,y+1)>=0||diag&&(at(x-1,y-1)>=0||at(x+1,y-1)>=0||at(x-1,y+1)>=0||at(x+1,y+1)>=0)))this.set(x,y,c);return this}
  put(q,dx,dy){for(let y=0;y<q.h;y++)for(let x=0;x<q.w;x++){const c=q.d[y*q.w+x];if(c>=0)this.set(x+dx,y+dy,c)}return this}
  map(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const c=this.d[y*this.w+x];if(c>=0)this.d[y*this.w+x]=f(c,x,y)}return this}
  twice(){const q=new Pix(this.w*2,this.h*2);for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const P=this.get(x,y),A=this.get(x,y-1),B=this.get(x+1,y),C=this.get(x-1,y),D=this.get(x,y+1);let a=P,b=P,c=P,d=P;if(C===A&&C!==D&&A!==B)a=A;if(A===B&&A!==C&&B!==D)b=B;if(D===C&&D!==B&&C!==A)c=C;if(B===D&&B!==A&&D!==C)d=D;q.set(x*2,y*2,a);q.set(x*2+1,y*2,b);q.set(x*2,y*2+1,c);q.set(x*2+1,y*2+1,d)}return q}
}
const lite=(c,k)=>{const f=v=>k>0?v+(255-v)*k:v*(1+k);let r=f(c>>16&255),g=f(c>>8&255),b=f(c&255);if(k<0)b=Math.min(255,b+6);return(r|0)<<16|(g|0)<<8|b|0};
const blend=(a,b,k)=>{const f=s=>Math.round((a>>s&255)*(1-k)+(b>>s&255)*k);return f(16)<<16|f(8)<<8|f(0)};
// ---------- the atlas
const ATW=1024,ATH=1024,ATLAS=new Uint8Array(ATW*ATH*4),SPR={};let atx=1,aty=1,ath=0,atDirty=true;
function pack(name,p){if(atx+p.w+2>ATW){atx=1;aty+=ath+2;ath=0}if(aty+p.h+2>ATH){console.error('atlas full at '+name);return}const s=SPR[name]={x:atx,y:aty,w:p.w,h:p.h};for(let y=0;y<p.h;y++)for(let x=0;x<p.w;x++){const c=p.d[y*p.w+x];if(c<0)continue;const i=((aty+y)*ATW+atx+x)*4;ATLAS[i]=c>>16;ATLAS[i+1]=c>>8&255;ATLAS[i+2]=c&255;ATLAS[i+3]=255}atx+=p.w+2;ath=Math.max(ath,p.h);atDirty=true;return s}
// ---------- letters
const FW={},BW={};
(()=>{for(const c in GLY){const g=GLY[c],mk=(bold)=>{if(bold&&c==='m'){const p=new Pix(8,11);['#######.','##.##.##','##.##.##','##.##.##','##.##.##'].forEach((r,y)=>{for(let x=0;x<8;x++)if(r[x]==='#')p.set(x,y+4,0xffffff)});return p}const p=new Pix(g.w+(bold?1:0),11);const put=(x,y)=>{p.set(x,y,0xffffff);if(bold)p.set(x+1,y,0xffffff)};g.r.forEach((r,y)=>{for(let x=0;x<r.length;x++)if(r[x]==='#')put(x,y+2)});if(g.a)g.a.forEach((r,y)=>{for(let x=0;x<r.length;x++)if(r[x]==='#')put(x+g.ao,y)});if(g.b)g.b.forEach((r,y)=>{for(let x=0;x<r.length;x++)if(r[x]==='#')put(x+g.bo,y+9)});return p};
  const p=mk(0);pack('f'+c,p);FW[c]=p.w;const b=mk(1);pack('b'+c,b);BW[c]=b.w;if(/[0-9A-ZÇĞİÖŞÜ.,×+\-!%$¢~: ’?\/]/.test(c)){const q=b.twice(),o=new Pix(q.w+2,q.h+4);o.put(q,1,1);const f=o.d.slice();for(let y=0;y<o.h;y++)for(let x=0;x<o.w;x++)if(f[y*o.w+x]>=0){const t=(y-5)/15;o.set(x,y,t<.32?0xffffff:t<.5?0xf4f0f4:t<.75?0xdcd2dc:0xc0b4c8)}o.outline(PAL.k,1);const z=o.d.slice();for(let y=o.h-1;y>1;y--)for(let x=0;x<o.w;x++)if(o.d[y*o.w+x]<0&&z[(y-1)*o.w+x]>=0)o.set(x,y,PAL.k);pack('B'+c,o)}}})();
// ---------- WebGL
const G={gl:null,W:1,H:1,U:1,lite:false,crt:true,time:0,ok:false};
const QV=`attribute vec2 p;attribute vec2 u;attribute vec4 c;attribute vec4 e;uniform vec2 R;varying vec2 U;varying vec4 C,E;varying vec2 S;void main(){U=u;C=c;E=e;S=p;gl_Position=vec4(p.x/R.x*2.-1.,1.-p.y/R.y*2.,0.,1.);}`;
const QF=`precision mediump float;varying vec2 U;varying vec4 C,E;varying highp vec2 S;uniform sampler2D T;uniform highp vec2 Z;uniform highp float t;
float h(highp vec2 q){return fract(sin(dot(q,vec2(12.9,78.2)))*43758.5);}
vec3 hue(float a){return .5+.5*cos(6.283*(a+vec3(0.,.33,.67)));}
void main(){highp vec2 m=floor(U+.5);highp vec2 q=m+clamp((U-m)*E.z,-.5,.5);vec4 a=texture2D(T,q/Z);float k=E.x;
 if(k>.5){highp vec2 b=floor(U);
  if(k<1.5){float s=fract((S.x+S.y)*.006-t*.35);a.rgb+=a.a*smoothstep(.12,.0,abs(s-.5))*vec3(.55,.45,.2);a.rgb=mix(a.rgb,a.rgb*vec3(1.12,1.02,.78),.6);}
  else if(k<2.5){a.rgb+=a.a*vec3(.42,.13,.0)*(.55+.45*sin(t*4.+b.y*.4+b.x*.2));}
  else if(k<3.5){vec3 r=hue((b.x+b.y)*.028+t*.22);a.rgb=mix(a.rgb,a.rgb*.55+r*a.a*.55,.62);}
  else if(k<4.5){float l=dot(a.rgb,vec3(.3,.6,.1));a.rgb=mix(vec3(.12,.1,.3)*a.a,vec3(.78,.86,1.)*a.a,l)+a.a*step(.985,h(b))*vec3(.6)*(.5+.5*sin(t*3.+b.x));}
  else if(k<5.5){float n=h(floor(b*.5))*.55+(b.y-Z.y*.0)*.0+h(floor(b*.25)+7.)*.45,z=E.y;if(n<z)a=vec4(0.);else if(n<z+.12)a.rgb=a.a*mix(vec3(1.,.85,.25),vec3(1.,.3,.05),(n-z)*8.);}
  else if(k<6.5){a.rgb=mix(a.rgb,vec3(1.)*a.a,E.y);}
  else if(k<7.5){float l=dot(a.rgb,vec3(.3,.6,.1));a.rgb=mix(a.rgb,vec3(l)*.62,E.y);}
 }
 gl_FragColor=a*vec4(C.rgb*C.a,C.a);}`;
// the ground: ebru, ink combed on water, in a few flat tones
const BF=`precision highp float;varying vec2 v;uniform vec2 R;uniform float t,k;uniform vec3 a,b,c;
float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);vec4 s=fract(sin(vec4(dot(i,vec2(1.,57.)),dot(i+vec2(1.,0.),vec2(1.,57.)),dot(i+vec2(0.,1.),vec2(1.,57.)),dot(i+1.,vec2(1.,57.))))*437.5);return mix(mix(s.x,s.y,f.x),mix(s.z,s.w,f.x),f.y);}
void main(){vec2 p=(floor(v*R)+.5-R*.5)/min(R.x,R.y);float r=length(p),g=atan(p.y,p.x);
 float w=t*.06;p*=1.+.12*sin(w*2.);float s=1.9*exp(-r*1.4)+.35*k;p=mat2(cos(s+w),-sin(s+w),sin(s+w),cos(s+w))*p;
 p+=.22*vec2(sin(p.y*4.+w*5.),cos(p.x*4.-w*4.));p+=.13*vec2(sin(p.y*9.-w*7.+p.x*3.),cos(p.x*8.+w*6.));
 float f=n(p*2.6+w)+.5*n(p*5.2-w*1.3+4.);float e=sin(f*15.+p.x*3.+w*3.);float q=n(p*7.+9.);
 float d=mod(floor(v.x*R.x)+floor(v.y*R.y),2.)*.09;
 vec3 o=mix(a,b,smoothstep(-.1,.0,e+d));o=mix(o,c,smoothstep(.80,.82,e+d)*.85);o=mix(o,a*.6,smoothstep(.74,.75,q+d*.3)*.55);
 o*=1.06-.42*r;gl_FragColor=vec4(o,1.);}`;
const PV='attribute vec2 p;varying vec2 v;void main(){v=p*.5+.5;gl_Position=vec4(p,0.,1.);}';
const DF='precision mediump float;varying vec2 v;uniform sampler2D T;uniform vec2 s;uniform float k;void main(){vec3 c=vec3(0.);if(k>.5){for(int i=0;i<4;i++){vec2 o=vec2(mod(float(i),2.)-.5,floor(float(i)/2.)-.5)*s;vec3 q=texture2D(T,v+o).rgb;c+=q*smoothstep(.7,1.,max(q.r,max(q.g,q.b)))*(.35+.65*smoothstep(.0,.45,max(q.r,max(q.g,q.b))-min(q.r,min(q.g,q.b))))*.25;}}else{c=texture2D(T,v).rgb*.28+(texture2D(T,v+s).rgb+texture2D(T,v-s).rgb)*.22+(texture2D(T,v+2.*s).rgb+texture2D(T,v-2.*s).rgb)*.14;}gl_FragColor=vec4(c,1.);}';
const TF=`precision mediump float;varying vec2 v;uniform sampler2D T,B;uniform highp vec2 R;uniform highp float t,l,z;void main(){highp vec2 q=v*2.-1.;q*=1.+.009*q.yx*q.yx;highp vec2 u=q*.5+.5;
 vec2 e=smoothstep(vec2(0.),vec2(.006),u)*smoothstep(vec2(0.),vec2(.006),1.-u);float d=.0011*(1.+z*5.)*(.4+dot(q,q)*.5);
 vec3 c=vec3(texture2D(T,u+vec2(d,0.)).r,texture2D(T,u).g,texture2D(T,u-vec2(d,0.)).b);vec3 b=texture2D(B,u).rgb;c+=b*(.34+z);
 float s=.5+.5*cos(6.2832*u.y*R.y/l);c*=1.-.16*s*s;c*=1.05-.2*dot(q*q,q*q)*.9;c+=.012*sin(t*9.+u.y*40.)*.4;gl_FragColor=vec4(c*e.x*e.y,1.);}`;
const CF='precision mediump float;varying vec2 v;uniform sampler2D T;void main(){gl_FragColor=texture2D(T,v);}';
const MAXQ=6000,VB=new Float32Array(MAXQ*4*12);let nq=0,curTex=0,P={},BUF={},FB={},TEX={};
function gInit(cv){const gl=G.gl=cv.getContext('webgl',{alpha:false,antialias:false,preserveDrawingBuffer:false,powerPreference:'low-power'});if(!gl)return false;
  const sh=(ty,s)=>{const o=gl.createShader(ty);gl.shaderSource(o,s);gl.compileShader(o);if(!gl.getShaderParameter(o,gl.COMPILE_STATUS)&&!gl.isContextLost())console.error(gl.getShaderInfoLog(o));return o};
  const pr=(v,f,u)=>{const p=gl.createProgram();gl.attachShader(p,sh(gl.VERTEX_SHADER,v));gl.attachShader(p,sh(gl.FRAGMENT_SHADER,f));gl.bindAttribLocation(p,0,'p');gl.bindAttribLocation(p,1,'u');gl.bindAttribLocation(p,2,'c');gl.bindAttribLocation(p,3,'e');gl.linkProgram(p);const o={p};for(const k of u.split(','))o[k]=gl.getUniformLocation(p,k);return o};
  P={q:pr(QV,QF,'R,T,Z,t'),b:pr(PV,BF,'R,t,k,a,b,c'),d:pr(PV,DF,'T,s,k'),t:pr(PV,TF,'T,B,R,t,l,z'),c:pr(PV,CF,'T')};
  BUF.v=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,BUF.v);gl.bufferData(gl.ARRAY_BUFFER,VB.byteLength,gl.DYNAMIC_DRAW);BUF.i=gl.createBuffer();const ix=new Uint16Array(MAXQ*6);for(let i=0;i<MAXQ;i++)ix.set([i*4,i*4+1,i*4+2,i*4,i*4+2,i*4+3],i*6);gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,BUF.i);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);
  BUF.f=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,BUF.f);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),gl.STATIC_DRAW);
  TEX={a:mkTex(ATW,ATH,ATLAS,1),board:null};atDirty=false;FB={};if(G.board)setBoard(G.board);gl.disable(gl.DEPTH_TEST);G.ok=true;return true}
function mkTex(w,h,d,lin){const gl=G.gl,t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,d);const f=lin?gl.LINEAR:gl.NEAREST;gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,f);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,f);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);return t}
function mkFb(k,w,h,lin){const gl=G.gl,o=FB[k];if(o&&o.w===w&&o.h===h)return o;if(o){gl.deleteTexture(o.t);gl.deleteFramebuffer(o.f)}const t=mkTex(w,h,null,lin),f=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,f);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,t,0);return FB[k]={t,f,w,h}}
const toRGBA=p=>{const d=new Uint8Array(p.w*p.h*4);for(let i=0;i<p.d.length;i++){const c=p.d[i];if(c<0)continue;d[i*4]=c>>16;d[i*4+1]=c>>8&255;d[i*4+2]=c&255;d[i*4+3]=255}return d};
/** The board is a picture of its own (256 by 256 at most). */
function setBoard(p){G.board=p;SPR.board={x:0,y:0,w:p.w,h:p.h,board:1};if(!G.gl)return;if(TEX.board)G.gl.deleteTexture(TEX.board);TEX.board=mkTex(p.w,p.h,toRGBA(p),1);TEX.bw=p.w;TEX.bh=p.h}
function flush(){if(!nq)return;const gl=G.gl;gl.useProgram(P.q.p);gl.bindBuffer(gl.ARRAY_BUFFER,BUF.v);gl.bufferSubData(gl.ARRAY_BUFFER,0,VB.subarray(0,nq*48));gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,BUF.i);for(let i=0;i<4;i++)gl.enableVertexAttribArray(i);gl.vertexAttribPointer(0,2,gl.FLOAT,false,48,0);gl.vertexAttribPointer(1,2,gl.FLOAT,false,48,8);gl.vertexAttribPointer(2,4,gl.FLOAT,false,48,16);gl.vertexAttribPointer(3,4,gl.FLOAT,false,48,32);
  gl.activeTexture(gl.TEXTURE0);gl.bindTexture(gl.TEXTURE_2D,curTex?TEX.board:TEX.a);gl.uniform1i(P.q.T,0);gl.uniform2f(P.q.R,G.vw,G.vh);gl.uniform2f(P.q.Z,curTex?TEX.bw:ATW,curTex?TEX.bh:ATH);gl.uniform1f(P.q.t,G.time%1000);gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);gl.drawElements(gl.TRIANGLES,nq*6,gl.UNSIGNED_SHORT,0);nq=0}
let OX=0,OY=0,GA=1;// a shift and a fade for all that is drawn, for shaking pages and sliding panels
const corner=(o,x,y,u,v,r,g,b,a,k,m,s)=>{VB[o]=x+OX;VB[o+1]=y+OY;VB[o+2]=u;VB[o+3]=v;VB[o+4]=r;VB[o+5]=g;VB[o+6]=b;VB[o+7]=a;VB[o+8]=k;VB[o+9]=m;VB[o+10]=s;VB[o+11]=0};
/** Draws a sprite. x,y is its middle. o: s scale, sx, sy, r turn, c colour, a alpha, tx ty tilt (-1..1), fx kind of effect, m its amount. Returns nothing. */
function spr(n,x,y,o){const s=SPR[n];if(!s)return;const b=s.board?1:0;if(b!==curTex){flush();curTex=b}if(nq>=MAXQ)flush();let sc=1,sx=1,sy=1,r=0,c=0xffffff,a=GA,tx=0,ty=0,fx=0,m=0;if(o){sc=o.s??1;sx=o.sx??1;sy=o.sy??1;r=o.r||0;c=o.c??c;a=(o.a??1)*GA;tx=o.tx||0;ty=o.ty||0;fx=o.fx||0;m=o.m||0}if(a<=0)return;
  const hw=s.w/2*sc*sx,hh=s.h/2*sc*sy,cs=Math.cos(r),sn=Math.sin(r),R=(c>>16&255)/255,g=(c>>8&255)/255,B=(c&255)/255,k=nq*48,z=Math.max(1,G.U*sc*Math.min(Math.abs(sx),Math.abs(sy)));
  const q=(o_,ux,uy)=>{let px=ux*hw,py=uy*hh;if(tx||ty){const d=1+.16*(ux*tx+uy*ty);px*=d;py*=d}corner(k+o_,x+px*cs-py*sn,y+px*sn+py*cs,s.x+(ux>0?s.w:0),s.y+(uy>0?s.h:0),R,g,B,a,fx,m,z)};q(0,-1,-1);q(12,1,-1);q(24,1,1);q(36,-1,1);nq++}
/** A flat box, corners cut by a pixel when q is set. */
function box(x,y,w,h,c,a=1){const s=SPR.dot;if(curTex){flush();curTex=0}if(nq>=MAXQ)flush();a*=GA;const R=(c>>16&255)/255,g=(c>>8&255)/255,B=(c&255)/255,k=nq*48,u=s.x+2,v=s.y+2;corner(k,x,y,u,v,R,g,B,a,0,0,1);corner(k+12,x+w,y,u,v,R,g,B,a,0,0,1);corner(k+24,x+w,y+h,u,v,R,g,B,a,0,0,1);corner(k+36,x,y+h,u,v,R,g,B,a,0,0,1);nq++}
function quad(p,c,a=1){const s=SPR.dot;if(curTex){flush();curTex=0}if(nq>=MAXQ)flush();a*=GA;const R=(c>>16&255)/255,g=(c>>8&255)/255,B=(c&255)/255,k=nq*48,u=s.x+2,v=s.y+2;for(let i=0;i<4;i++)corner(k+i*12,p[i*2],p[i*2+1],u,v,R,g,B,a,0,0,1);nq++}
/** Nine-patch: a frame sprite stretched, its corners kept (e pixels). */
function nine(n,x,y,w,h,e,c=0xffffff,a=1,fx=0,m=0){const s=SPR[n];if(!s)return;if(curTex){flush();curTex=0}a*=GA;const R=(c>>16&255)/255,g=(c>>8&255)/255,B=(c&255)/255,X=[x,x+e,x+w-e,x+w],Y=[y,y+e,y+h-e,y+h],Ux=[s.x,s.x+e,s.x+s.w-e,s.x+s.w],V=[s.y,s.y+e,s.y+s.h-e,s.y+s.h];
  for(let j=0;j<3;j++)for(let i=0;i<3;i++){if(X[i+1]<=X[i]||Y[j+1]<=Y[j])continue;if(nq>=MAXQ)flush();const k=nq*48,z=G.U;corner(k,X[i],Y[j],Ux[i],V[j],R,g,B,a,fx,m,z);corner(k+12,X[i+1],Y[j],Ux[i+1],V[j],R,g,B,a,fx,m,z);corner(k+24,X[i+1],Y[j+1],Ux[i+1],V[j+1],R,g,B,a,fx,m,z);corner(k+36,X[i],Y[j+1],Ux[i],V[j+1],R,g,B,a,fx,m,z);nq++}}
// ---------- words
const upM=new Map,UP=s=>{let r=upM.get(s);if(r===undefined){r=TR?s.toLocaleUpperCase('tr'):s.toUpperCase();if(upM.size>800)upM.clear();upM.set(s,r)}return r};
const tw=(s,k='f')=>{let n=0;if(k==='B')s=UP(String(s));const W=k==='b'?BW:FW;for(const c of s)n+=c==='¢'&&k!=='B'?10:k==='B'?((SPR['B'+c]||SPR['B?']).w-1):(W[c]??4)+1;return Math.max(0,n-1)};
/** One line of letters; x is the left (or the middle with al .5, the right with 1), y the top. */
function txt(s,x,y,c=0xffffff,o){s=String(s);const k=o&&o.k||'f',sc=o&&o.s||1,al=o&&o.al||0;if(k==='B')s=UP(s);const sh=o&&o.sh!==undefined?o.sh:PAL.k,a=o&&o.a!==undefined?o.a:1;x-=tw(s,k)*sc*al;if(k==='B'){let i=0;for(const ch of s){const q=SPR['B'+ch]||SPR['B?'],w=(q.w)*sc,wob=o&&o.w?Math.sin(G.time*4+i*.8)*o.w:0;spr(SPR['B'+ch]?'B'+ch:'B?',x+w/2,y+q.h*sc/2+wob,{s:sc,c,a,r:o&&o.w?Math.sin(G.time*3+i)*.03*o.w:0,fx:o&&o.fx,m:o&&o.m});x+=w-sc;i++}return}
  const W=k==='b'?BW:FW;for(let p=sh===null?1:0;p<2;p++){let X=x;for(const ch of s){if(ch==='¢'){if(p)spr('i_coin',X+5*sc,y+(k==='b'?6:5.5)*sc,{s:.42*sc,a});X+=10*sc;continue}const q=SPR[k+ch];if(q&&ch!==' ')spr(k+ch,X+q.w*sc/2,y+q.h*sc/2+(p?0:sc),{s:sc,c:p?c:sh,a:p?a:a*.85});X+=((W[ch]??4)+1)*sc}}}
const HOTW=/^(heat|ateş|ateşe|ateşi|×[\d.,]+)$/i,PIPW=/^(pips|sayı|sayının)$/i,COINW=/^(coins?|kuruş|kuruşun|kuruşa|kuruşu)$/i;
/** Breaks text into lines and paints numbers and their words in the colour of what they give. */
const wraps=new Map();function wrap(s,w,k='f'){const id=k+w+s;let r=wraps.get(id);if(r)return r;r=[];if(TR)s=s.replace(/(\d)\.(\d)(?!\d\d)/g,'$1,$2');let l=[],n=0;const sp=4;for(const para of s.split('\n')){for(const q of para.split(' ')){const z=tw(q,k);if(n&&n+sp+z>w){r.push(l);l=[];n=0}l.push([q,z]);n+=(n?sp:0)+z}r.push(l);l=[];n=0}
  for(const L of r)for(let i=0;i<L.length;i++){const b=L[i][0].replace(/[.,;:]+$/,'');let c=0;if(HOTW.test(b))c=1;else if(PIPW.test(b))c=2;else if(COINW.test(b))c=3;L[i][2]=c}
  const flat=r.flat();for(let i=0;i<flat.length;i++)if(/^[+-]?[\d.,]+%?$/.test(flat[i][0])&&!flat[i][2]){const n1=flat[i+1]&&flat[i+1][2],n2=flat[i+2]&&flat[i+2][2];if(n1)flat[i][2]=n1;else if(n2&&/^[+]/.test(flat[i][0]))flat[i][2]=n2}
  if(wraps.size>900)wraps.clear();wraps.set(id,r);return r}
const TC=[0,0xff8a3c,0x7fd8ea,0xffd24a],TCD=[0,0xc23a12,0x17708a,0x9a6a00];
function para(s,x,y,w,c=PAL.w,o={}){const k=o.k||'f',L=wrap(s,w,k),lh=o.lh||11,al=o.al||0,C=o.dark?TCD:TC;L.forEach((l,j)=>{let n=l.reduce((a,q)=>a+q[1]+4,-4),X=x+(al?(w-n)*al:0);for(const q of l){txt(q[0],X,y+j*lh,q[2]&&!o.flat?C[q[2]]:c,{k,sh:o.sh,a:o.a});X+=q[1]+4}});return L.length*lh}
const paraH=(s,w,lh=11,k='f')=>wrap(s,w,k).length*lh;
// ---------- a picture from start to end
function resize(cv,W,H,U,dpr){cv.width=G.W=Math.max(2,Math.round(W*dpr));cv.height=G.H=Math.max(2,Math.round(H*dpr));G.vw=W/U;G.vh=H/U;G.U=U*dpr;G.dirtyBg=true}
const full=()=>{const gl=G.gl;for(let i=1;i<4;i++)gl.disableVertexAttribArray(i);gl.bindBuffer(gl.ARRAY_BUFFER,BUF.f);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,2,gl.FLOAT,false,0,0);gl.disable(gl.BLEND);gl.drawArrays(gl.TRIANGLE_STRIP,0,4)};
let bgN=0;
function begin(sky){const gl=G.gl;if(atDirty){gl.bindTexture(gl.TEXTURE_2D,TEX.a);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,ATW,ATH,0,gl.RGBA,gl.UNSIGNED_BYTE,ATLAS);atDirty=false}
  const bw=Math.max(8,Math.round(G.vw*.75)),bh=Math.max(8,Math.round(G.vh*.75)),b=mkFb('bg',bw,bh,0);if(G.dirtyBg||!G.lite&&bgN++%2===0||sky.move){G.dirtyBg=false;gl.bindFramebuffer(gl.FRAMEBUFFER,b.f);gl.viewport(0,0,bw,bh);gl.useProgram(P.b.p);gl.uniform2f(P.b.R,bw,bh);gl.uniform1f(P.b.t,sky.t);gl.uniform1f(P.b.k,sky.k||0);for(const k of['a','b','c'])gl.uniform3f(P.b[k],...sky[k]);full()}
  const S=G.crt?mkFb('s',G.W,G.H,1):null;gl.bindFramebuffer(gl.FRAMEBUFFER,S?S.f:null);gl.viewport(0,0,G.W,G.H);gl.useProgram(P.c.p);gl.activeTexture(gl.TEXTURE0);gl.bindTexture(gl.TEXTURE_2D,b.t);gl.uniform1i(P.c.T,0);full()}
function finish(hot){flush();if(!G.crt)return;const gl=G.gl,w=Math.max(2,G.W>>2),h=Math.max(2,G.H>>2),a=mkFb('b1',w,h,1),b=mkFb('b2',w,h,1);
  const pass=(from,to,sx,sy,k)=>{gl.bindFramebuffer(gl.FRAMEBUFFER,to.f);gl.viewport(0,0,w,h);gl.useProgram(P.d.p);gl.activeTexture(gl.TEXTURE0);gl.bindTexture(gl.TEXTURE_2D,from.t);gl.uniform1i(P.d.T,0);gl.uniform2f(P.d.s,sx,sy);gl.uniform1f(P.d.k,k);full()};
  if(!G.lite){pass(FB.s,a,2/G.W,2/G.H,1);pass(a,b,1.2/w,0,0);pass(b,a,0,1.2/h,0)}else{gl.bindFramebuffer(gl.FRAMEBUFFER,a.f);gl.clearColor(0,0,0,1);gl.clear(gl.COLOR_BUFFER_BIT)}
  gl.bindFramebuffer(gl.FRAMEBUFFER,null);gl.viewport(0,0,G.W,G.H);gl.useProgram(P.t.p);gl.activeTexture(gl.TEXTURE0);gl.bindTexture(gl.TEXTURE_2D,FB.s.t);gl.activeTexture(gl.TEXTURE1);gl.bindTexture(gl.TEXTURE_2D,a.t);gl.uniform1i(P.t.T,0);gl.uniform1i(P.t.B,1);gl.uniform2f(P.t.R,G.W,G.H);gl.uniform1f(P.t.t,G.time%1000);gl.uniform1f(P.t.l,Math.max(3,Math.round(G.U)));gl.uniform1f(P.t.z,hot||0);full();gl.activeTexture(gl.TEXTURE0)}
{const d=new Pix(4,4);d.rect(0,0,4,4,0xffffff);pack('dot',d)}
