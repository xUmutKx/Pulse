'use strict';
/* The Last Hearth: hundreds of pictures in one stroke. One sheet of 2048 that is filled as figures are met, one ground that repeats, a small light picture laid over all. */
const GFX=(()=>{let gl=null,pr,lp,gp,buf,ib,vb,f32,u32,n=0,tex,gtex,lt,lfb,lw=0,lh=0,U={},LU={};const AT=2048,MAXQ=9000,shelf=[];let ay=0,cx=0,cy=0,Z=3,W=0,H=0,cur=null;const regs=new Map();
  const sh=(t,s)=>{const o=gl.createShader(t);gl.shaderSource(o,s);gl.compileShader(o);if(!gl.getShaderParameter(o,gl.COMPILE_STATUS))throw new Error(gl.getShaderInfoLog(o));return o};
  const prog=(v,f)=>{const p=gl.createProgram();gl.attachShader(p,sh(gl.VERTEX_SHADER,v));gl.attachShader(p,sh(gl.FRAGMENT_SHADER,f));for(const[i,k]of['p','t','c','e'].entries())gl.bindAttribLocation(p,i,k);gl.linkProgram(p);return p};
  function start(c){gl=c.getContext('webgl',{alpha:false,antialias:false,depth:false,stencil:false,premultipliedAlpha:true,powerPreference:'high-performance'});if(!gl)return false;
    pr=prog('attribute vec2 p,t;attribute vec4 c,e;uniform vec4 v;varying vec2 q;varying vec4 k,x;void main(){q=t;k=c;x=e;gl_Position=vec4((p.x-v.x)*v.z-1.,1.-(p.y-v.y)*v.w,0.,1.);}','precision mediump float;varying highp vec2 q;varying vec4 k,x;uniform sampler2D s;void main(){vec4 a=texture2D(s,q);vec3 r=mix(a.rgb*k.rgb,vec3(a.a)*k.rgb,x.x);gl_FragColor=vec4(r*k.a,a.a*k.a*(1.-x.y));}');
    /* the light: written small, in steps, so that it is made of dots like everything else */
    lp=prog('attribute vec2 p;varying vec2 q;uniform vec2 z;void main(){q=(p*.5+.5)*z;gl_Position=vec4(p,0.,1.);}','precision highp float;varying vec2 q;uniform vec4 l[14];uniform vec3 a,w;uniform vec2 z;float b(vec2 p){p=floor(mod(p,4.));float x=p.x,y=p.y;float m=mod(x+y*2.,4.)*4.+mod(x*3.+y,4.);return m/16.;}void main(){vec2 p=floor(q);p.y=z.y-p.y;float s=0.;for(int i=0;i<14;i++){vec4 u=l[i];if(u.z<=0.)continue;float d=length((p-u.xy)*vec2(1.,1.12))/u.z;s+=u.w*max(0.,1.-d*d);}s=clamp(s,0.,1.);s=floor(s*9.+b(floor(q))*.9)/9.;vec2 e=(p/z-.5)*2.;float g=1.-.22*dot(e,e);gl_FragColor=vec4(mix(a*g,w,min(1.,s)),1.);}');
    gp=prog('attribute vec2 p;varying vec2 q;void main(){q=p*.5+.5;gl_Position=vec4(p,0.,1.);}','precision mediump float;varying vec2 q;uniform sampler2D s;void main(){gl_FragColor=texture2D(s,q);}');
    const ab=new ArrayBuffer(MAXQ*4*24);f32=new Float32Array(ab);u32=new Uint32Array(ab);vb=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,vb);gl.bufferData(gl.ARRAY_BUFFER,ab.byteLength,gl.DYNAMIC_DRAW);
    const ix=new Uint16Array(MAXQ*6);for(let i=0,j=0;i<MAXQ;i++){const a=i*4;ix[j++]=a;ix[j++]=a+1;ix[j++]=a+2;ix[j++]=a;ix[j++]=a+2;ix[j++]=a+3}ib=gl.createBuffer();gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);
    buf=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,buf);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),gl.STATIC_DRAW);
    const mk=(w,h,d,wr)=>{const t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,d);for(const k of[gl.TEXTURE_MIN_FILTER,gl.TEXTURE_MAG_FILTER])gl.texParameteri(gl.TEXTURE_2D,k,gl.NEAREST);for(const k of[gl.TEXTURE_WRAP_S,gl.TEXTURE_WRAP_T])gl.texParameteri(gl.TEXTURE_2D,k,wr||gl.CLAMP_TO_EDGE);return t};
    tex=mk(AT,AT,null);gtex=mk(4,4,new Uint8Array(64),gl.REPEAT);lt=mk(4,4,null);lfb=gl.createFramebuffer();U.v=gl.getUniformLocation(pr,'v');LU={l:gl.getUniformLocation(lp,'l'),a:gl.getUniformLocation(lp,'a'),w:gl.getUniformLocation(lp,'w'),z:gl.getUniformLocation(lp,'z')};
    regs.clear();shelf.length=0;ay=0;gl.disable(gl.DEPTH_TEST);gl.enable(gl.BLEND);return true}
  /** Lays a picture into the sheet: d is RGBA with the colours already times alpha. */
  function lay(w,h,d){let s=shelf.find(q=>q.h>=h&&q.h<=h*1.35+4&&q.x+w<AT);if(!s){if(ay+h+1>AT){/* full: begin again, all are painted anew when they are met */regs.clear();shelf.length=0;ay=0;G.gen++}s={y:ay,h,x:0};ay+=h+1;shelf.push(s)}const r={x:s.x,y:s.y,w,h,u0:s.x/AT,v0:s.y/AT,u1:(s.x+w)/AT,v1:(s.y+h)/AT};s.x+=w+1;gl.bindTexture(gl.TEXTURE_2D,tex);gl.pixelStorei(gl.UNPACK_ALIGNMENT,1);gl.texSubImage2D(gl.TEXTURE_2D,0,r.x,r.y,w,h,gl.RGBA,gl.UNSIGNED_BYTE,d);cur=tex;return r}
  const rgba=p=>{const o=new Uint8Array(p.w*p.h*4);for(let i=0;i<p.c.length;i++){const c=p.c[i];if(c>=0){o[i*4]=c>>16;o[i*4+1]=c>>8&255;o[i*4+2]=c&255;o[i*4+3]=255}}return o};
  const find=k=>{const i=k.indexOf(':'),t=k.slice(0,i),id=k.slice(i+1);return t==='m'?MON[id]:t==='h'?HERO[id]:t==='s'?SPR[id]:t==='p'?PROP[id]:t==='d'?DECO[id]:null};
  const paint=(d,f)=>{const p=new Px(d.w,d.h);d.draw(p,f);if(!d.noline)p.line();return p};
  /** The frames of a figure: 'm:hortlak', 'h:elif', 's:coal', 'p:oak', 'd:tuft', 'g:7' (a letter), 'x:glow', 'x:dot', 'x:shade'. */
  function get(k){let r=regs.get(k);if(r)return r;if(k[0]==='x'){r=[special(k.slice(2))]}else if(k[0]==='g'){r=[letter(k.slice(2))]}else{const d=find(k),n=d.n||(k[0]==='m'||k[0]==='h'?4:1);r=[];for(let f=0;f<n;f++)r.push(lay(d.w,d.h,rgba(paint(d,f))));r.d=d}regs.set(k,r);return r}
  function special(k){if(k==='dot')return lay(4,4,new Uint8Array(64).fill(255));const S=k==='shade'?32:64,H_=k==='shade'?14:64,o=new Uint8Array(S*H_*4);for(let y=0;y<H_;y++)for(let x=0;x<S;x++){const u=(x+.5)/S*2-1,v=(y+.5)/H_*2-1,d=Math.hypot(u,v);let a;if(k==='shade')a=d<1?90:0;else if(k==='ring')a=d<1&&d>.93?255:d<.93?46:0;else{a=Math.max(0,1-d);a=a*a;const q=(DITH_[(y&3)*4+(x&3)]+.5)/16;a=Math.floor(a*12+q)/12*255}const i=(y*S+x)*4,c=k==='shade'?0:a;o[i]=o[i+1]=o[i+2]=c;o[i+3]=a}return lay(S,H_,o)}
  const DITH_=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5];
  function letter(c){const g=glyph(c),w=g.w+2,p=new Px(w,12);for(const[y,r]of g.rows)for(let x=0;x<r.length;x++)if(r[x]==='#')p.px(x+1,y+2,0xffffff);const q=p.c.slice();for(let y=0;y<12;y++)for(let x=0;x<w;x++)if(q[y*w+x]<0){let k=0;for(let j=-1;j<2;j++)for(let i=-1;i<2;i++)if(x+i>=0&&x+i<w&&y+j>=0&&y+j<12&&q[(y+j)*w+x+i]>=0)k=1;if(k)p.c[y*w+x]=0x120a18}return lay(w,12,rgba(p))}
  function flush(){if(!n)return;gl.bindBuffer(gl.ARRAY_BUFFER,vb);gl.bufferSubData(gl.ARRAY_BUFFER,0,f32.subarray(0,n*24));gl.drawElements(gl.TRIANGLES,n*6,gl.UNSIGNED_SHORT,0);G.quads+=n;G.draws++;n=0}
  const use=t=>{if(cur!==t){flush();cur=t;gl.bindTexture(gl.TEXTURE_2D,t)}};
  /** One quad: middle x,y, half size hw,hh, turn a; colour c 0xAABBGGRR, flash and add 0..255. */
  function quad_(r,x,y,hw,hh,a,c,fl,add,fx){if(n>=MAXQ)flush();let u0=r.u0,u1=r.u1;if(fx){const t=u0;u0=u1;u1=t}const e=fl|add<<8;let o=n*24;n++;let ax,ay_,bx,by;if(a){const C=Math.cos(a),S=Math.sin(a);ax=C*hw;ay_=S*hw;bx=-S*hh;by=C*hh}else{ax=hw;ay_=0;bx=0;by=hh}
    const v=(px,py,u,w)=>{f32[o]=px;f32[o+1]=py;f32[o+2]=u;f32[o+3]=w;u32[o+4]=c;u32[o+5]=e;o+=6};v(x-ax-bx,y-ay_-by,u0,r.v0);v(x+ax-bx,y+ay_-by,u1,r.v0);v(x+ax+bx,y+ay_+by,u1,r.v1);v(x-ax+bx,y-ay_+by,u0,r.v1)}
  const setup=()=>{gl.useProgram(pr);gl.bindBuffer(gl.ARRAY_BUFFER,vb);gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);for(let i=0;i<4;i++)gl.enableVertexAttribArray(i);gl.vertexAttribPointer(0,2,gl.FLOAT,false,24,0);gl.vertexAttribPointer(1,2,gl.FLOAT,false,24,8);gl.vertexAttribPointer(2,4,gl.UNSIGNED_BYTE,true,24,16);gl.vertexAttribPointer(3,4,gl.UNSIGNED_BYTE,true,24,20);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA)};
  const full=()=>{gl.bindBuffer(gl.ARRAY_BUFFER,buf);for(let i=1;i<4;i++)gl.disableVertexAttribArray(i);gl.vertexAttribPointer(0,2,gl.FLOAT,false,0,0)};
  const G={gen:0,quads:0,draws:0,start,get,paint,flush,get ok(){return!!gl&&!gl.isContextLost()},get Z(){return Z},
    ground(d){gl.bindTexture(gl.TEXTURE_2D,gtex);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,512,512,0,gl.RGBA,gl.UNSIGNED_BYTE,d);cur=gtex},
    begin(x,y,z,w,h){Z=z;W=w;H=h;gl.viewport(0,0,w,h);cx=x;cy=y;G.quads=G.draws=0;cur=null;setup();gl.uniform4f(U.v,x,y,2*z/w,2*z/h);gl.clearColor(.06,.04,.09,1);gl.clear(gl.COLOR_BUFFER_BIT)},
    /** The ground from x0,y0 to x1,y1. */
    floor(x0,y0,x1,y1){use(gtex);quad_({u0:x0/512,v0:y0/512,u1:x1/512,v1:y1/512},(x0+x1)/2,(y0+y1)/2,(x1-x0)/2,(y1-y0)/2,0,0xffffffff,0,0,0);use(tex)},
    /** A picture with its foot at x,y. */
    foot(r,x,y,fx,s=1,c=0xffffffff,fl=0,sy=s){use(tex);const w=r.w*s,h=r.h*sy;x=Math.round((x-w/2)*Z)/Z+w/2;y=Math.round((y+1-h)*Z)/Z+h/2;quad_(r,x,y,w/2,h/2,0,c,fl,0,fx)},
    /** A picture round x,y, turned by a. */
    mid(r,x,y,a=0,s=1,c=0xffffffff,add=0,fx=0,fl=0,sy=s){use(tex);if(!a){const w=r.w*s,h=r.h*sy;x=Math.round((x-w/2)*Z)/Z+w/2;y=Math.round((y-h/2)*Z)/Z+h/2}quad_(r,x,y,r.w*s/2,r.h*sy/2,a,c,fl,add,fx)},
    line(x0,y0,x1,y1,w,c,add=0){use(tex);const r=get('x:dot')[0],dx=x1-x0,dy=y1-y0;quad_(r,(x0+x1)/2,(y0+y1)/2,Math.hypot(dx,dy)/2+w*.3,w/2,Math.atan2(dy,dx),c,255,add,0)},
    glow(x,y,r,c){use(tex);quad_(get('x:glow')[0],x,y,r,r,0,c,0,255,0)},
    text(s,x,y,k,c){let w=0;s=String(s);for(const h of s)w+=(glyph(h).w+1)*k;x-=w/2;for(const h of s){const r=get('g:'+h)[0];G.mid(r,x+(r.w/2-1)*k,y,0,k,c);x+=(glyph(h).w+1)*k}},
    /** Lays night over all, but for the lights: [x,y,r,strength]. */
    light(l,amb,warm){flush();const w=Math.max(1,Math.ceil(W/Z)),h=Math.max(1,Math.ceil(H/Z));if(lw!==w||lh!==h){lw=w;lh=h;gl.bindTexture(gl.TEXTURE_2D,lt);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,null);gl.bindFramebuffer(gl.FRAMEBUFFER,lfb);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,lt,0)}
      gl.bindFramebuffer(gl.FRAMEBUFFER,lfb);gl.viewport(0,0,w,h);gl.useProgram(lp);full();const a=new Float32Array(56);l.slice(0,14).forEach((q,i)=>{a[i*4]=q[0]-cx;a[i*4+1]=q[1]-cy;a[i*4+2]=q[2];a[i*4+3]=q[3]});gl.uniform4fv(LU.l,a);gl.uniform3fv(LU.a,amb);gl.uniform3fv(LU.w,warm);gl.uniform2f(LU.z,w,h);gl.disable(gl.BLEND);gl.drawArrays(gl.TRIANGLES,0,3);
      gl.bindFramebuffer(gl.FRAMEBUFFER,null);gl.viewport(0,0,W,H);gl.enable(gl.BLEND);gl.blendFunc(gl.DST_COLOR,gl.ZERO);gl.useProgram(gp);gl.bindTexture(gl.TEXTURE_2D,lt);gl.drawArrays(gl.TRIANGLES,0,3);cur=null;setup();gl.uniform4f(U.v,cx,cy,2*Z/W,2*Z/H)},
    /** The same picture on a canvas of the page. */
    toCanvas(k,f=0,cv){const d=find(k),p=paint(d,f),c=cv||document.createElement('canvas');c.width=d.w;c.height=d.h;const o=new Uint8ClampedArray(rgba(p));c.getContext('2d').putImageData(new ImageData(o,d.w,d.h),0,0);return c}};
  return G})();
const RGB=(r,g,b,a=1)=>((a*255&255)<<24|(b&255)<<16|(g&255)<<8|r&255)>>>0;
const HEX=(h,a=1)=>RGB(h>>16&255,h>>8&255,h&255,a);
