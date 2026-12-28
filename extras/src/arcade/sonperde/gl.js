/* Son Perde: the painter. One batch, up to eight pages of cut hide, a small light buffer behind the screen, and the cloth of the screen over all. */
const G=(()=>{let gl,cv,W=1,Hh=1,prog,lprog,cprog,vbo,vao,ok=false,scene,light,texs=[],N=0,cur=null,weaveTex=null,groundTex=null;const MAX=9000,ST=24;
const buf=new ArrayBuffer(MAX*4*ST),F=new Float32Array(buf),U=new Uint32Array(buf);const cam={x:0,y:0,s:1,r:0};
const VS=`#version 300 es
layout(location=0)in vec2 p;layout(location=1)in vec2 u;layout(location=2)in vec4 c;layout(location=3)in vec4 m;uniform vec4 v;out vec2 q;out vec4 k;flat out int pg;out float mx;
void main(){q=u;k=c;pg=int(m.x*255.+.5);mx=m.y;gl_Position=vec4((p-v.xy)*v.zw,0.,1.);}`;
const FS=`#version 300 es
precision mediump float;precision mediump int;in vec2 q;in vec4 k;flat in int pg;in float mx;uniform sampler2D t0,t1,t2,t3,t4,t5,t6;out vec4 o;
void main(){vec4 a;if(pg==0)a=texture(t0,q);else if(pg==1)a=texture(t1,q);else if(pg==2)a=texture(t2,q);else if(pg==3)a=texture(t3,q);else if(pg==4)a=texture(t4,q);else if(pg==5)a=texture(t5,q);else if(pg==6)a=texture(t6,q);else if(pg==8){float d=length(q);float g=max(0.,1.-d);a=vec4(g*g*(3.-2.*g));}else if(pg==9){float d=length(q);a=vec4(smoothstep(1.,.86,d)*smoothstep(.62,.8,d));}else a=vec4(1.);
a.rgb=mix(a.rgb*k.rgb,k.rgb*a.a,mx);float al=a.a*k.a;o=vec4(a.rgb*k.a,al*(1.-step(.99,float(pg==8||pg==9))*0.));if(pg==8||pg==9)o.a=0.;}`;
const CV=`#version 300 es
out vec2 q;void main(){vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));q=p;gl_Position=vec4(p*2.-1.,0.,1.);}`;
const CF=`#version 300 es
precision highp float;in vec2 q;uniform sampler2D s,l,w;uniform vec4 z;uniform vec4 g;uniform vec3 tint;uniform vec2 of;out vec4 o;
void main(){vec2 u=q;vec4 c=texture(s,u);vec3 L=texture(l,u).rgb;vec3 a=c.rgb*(L*2.);
vec3 b=(texture(s,u+vec2(.0022,.003)).rgb*texture(l,u+vec2(.0022,.003)).rgb+texture(s,u-vec2(.0024,.0026)).rgb*texture(l,u-vec2(.0024,.0026)).rgb);a+=max(b-.75,0.)*.35;
float th=texture(w,q*z.xy/256.*z.z+of).r;a*=.80+.40*th;vec2 d=(q-.5)*vec2(1.,.92);a*=1.-dot(d,d)*g.x;a=mix(a,vec3(dot(a,vec3(.35,.5,.15))),g.y)*tint;a+=vec3(1.,.86,.6)*g.z;vec3 k=max(a-.72,0.);a=min(a,vec3(.72))+k/(1.+k*2.1);a*=g.w;o=vec4(a,1.);}`;
function sh(v,f){const p=gl.createProgram();for(const[ty,src]of[[gl.VERTEX_SHADER,v],[gl.FRAGMENT_SHADER,f]]){const s=gl.createShader(ty);gl.shaderSource(s,src);gl.compileShader(s);if(!gl.getShaderParameter(s,gl.COMPILE_STATUS)&&!gl.isContextLost())console.error(gl.getShaderInfoLog(s));gl.attachShader(p,s)}gl.linkProgram(p);const u={};const n=gl.getProgramParameter(p,gl.ACTIVE_UNIFORMS)||0;for(let i=0;i<n;i++){const a=gl.getActiveUniform(p,i);u[a.name]=gl.getUniformLocation(p,a.name)}return{p,u}}
function target(w,h){const x=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,x);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,null);for(const[k,v]of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE]])gl.texParameteri(gl.TEXTURE_2D,k,v);const f=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,f);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,x,0);return{x,f,w,h}}
function init(c){cv=c;gl=cv.getContext('webgl2',{alpha:false,antialias:false,depth:false,stencil:false,powerPreference:'high-performance'});if(!gl)return false;build();cv.addEventListener('webglcontextlost',e=>{e.preventDefault();ok=false});cv.addEventListener('webglcontextrestored',()=>{build();resize(cv.width,cv.height,G.q);for(let i=0;i<texs.length;i++)if(texs[i]&&texs[i].src)upload(i,texs[i].src,texs[i].rep);G.onrestore&&G.onrestore()});return true}
function build(){prog=sh(VS,FS);cprog=sh(CV,CF);vao=gl.createVertexArray();gl.bindVertexArray(vao);vbo=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,vbo);gl.bufferData(gl.ARRAY_BUFFER,buf.byteLength,gl.DYNAMIC_DRAW);const ix=new Uint16Array(MAX*6);for(let i=0;i<MAX;i++){const b=i*4;ix.set([b,b+1,b+2,b,b+2,b+3],i*6)}const ib=gl.createBuffer();gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,2,gl.FLOAT,false,ST,0);gl.enableVertexAttribArray(1);gl.vertexAttribPointer(1,2,gl.FLOAT,false,ST,8);gl.enableVertexAttribArray(2);gl.vertexAttribPointer(2,4,gl.UNSIGNED_BYTE,true,ST,16);gl.enableVertexAttribArray(3);gl.vertexAttribPointer(3,4,gl.UNSIGNED_BYTE,true,ST,20);gl.bindVertexArray(null);
  gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL,true);
  /* the cloth: warp and weft, a few thick threads */
  const n=256,q=H.mk(n,n),x=q.getContext('2d'),im=x.createImageData(n,n),rs=Dice(5),a=[],b=[],cl=H.noise(n,8,rs);for(let i=0;i<n;i++){a.push(rs()*.6+(rs()<.07?.5:0));b.push(rs()*.6+(rs()<.07?.5:0))}for(let y=0;y<n;y++)for(let X=0;X<n;X++){const over=(X+y)%2,v=.5+(over?a[X]-.3:b[y]-.3)*.34+(over?.05:-.05)+(cl[y*n+X]-.5)*.3,i=(y*n+X)*4;im.data[i]=im.data[i+1]=im.data[i+2]=clamp(v*255,0,255);im.data[i+3]=255}x.putImageData(im,0,0);
  weaveTex=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,weaveTex);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,q);gl.generateMipmap(gl.TEXTURE_2D);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR_MIPMAP_LINEAR);ok=true;scene=light=null}
/* pages 0-3: figures; 4: this place's planks and things; 5: repeating ground; 6: repeating back cloth */
function upload(i,src,rep){const o=texs[i]&&texs[i].x&&ok&&texs[i].g===gl&&gl.isTexture(texs[i].x)?texs[i].x:gl.createTexture();gl.activeTexture(gl.TEXTURE0+i);gl.bindTexture(gl.TEXTURE_2D,o);gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL,true);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,src);gl.generateMipmap(gl.TEXTURE_2D);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR_MIPMAP_LINEAR);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.LINEAR);const w=rep?gl.REPEAT:gl.CLAMP_TO_EDGE;gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,w);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,w);texs[i]={x:o,src,rep,g:gl}}
function resize(w,h,q=1){G.q=q;W=cv.width=Math.max(2,Math.round(w*q));Hh=cv.height=Math.max(2,Math.round(h*q));if(!ok)return;for(const f of[scene,light])if(f){gl.deleteTexture(f.x);gl.deleteFramebuffer(f.f)}scene=target(W,Hh);light=target(Math.max(2,W>>2),Math.max(2,Hh>>2))}
function begin(to,r,g,b){cur=to;const f=to==='light'?light:to==='scene'?scene:null;gl.bindFramebuffer(gl.FRAMEBUFFER,f?f.f:null);gl.viewport(0,0,f?f.w:W,f?f.h:Hh);if(r!=null){gl.clearColor(r,g,b,1);gl.clear(gl.COLOR_BUFFER_BIT)}N=0}
function flush(){if(!N)return;gl.useProgram(prog.p);const f=cur==='screen'?-1:-1;gl.uniform4f(prog.u.v,cam.x,cam.y,2*cam.s/W,-2*cam.s/Hh);for(let i=0;i<7;i++){gl.activeTexture(gl.TEXTURE0+i);gl.bindTexture(gl.TEXTURE_2D,texs[i]?texs[i].x:weaveTex);gl.uniform1i(prog.u['t'+i],i)}
  gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);gl.bindVertexArray(vao);gl.bindBuffer(gl.ARRAY_BUFFER,vbo);gl.bufferSubData(gl.ARRAY_BUFFER,0,new Uint8Array(buf,0,N*4*ST));gl.drawElements(gl.TRIANGLES,N*6,gl.UNSIGNED_SHORT,0);gl.bindVertexArray(null);N=0;G.calls++}
/* colour is 0xAABBGGRR; the page and the solid-colour mix ride in the fourth attribute */
function v4(ax,ay,bx,by,cx,cy,dx,dy,u0,v0,u1,v1,col,pg,mx=0){if(N>=MAX)flush();let i=N++*24;const m=pg|(mx*255|0)<<8;
  F[i]=ax;F[i+1]=ay;F[i+2]=u0;F[i+3]=v0;U[i+4]=col;U[i+5]=m;F[i+6]=bx;F[i+7]=by;F[i+8]=u1;F[i+9]=v0;U[i+10]=col;U[i+11]=m;F[i+12]=cx;F[i+13]=cy;F[i+14]=u1;F[i+15]=v1;U[i+16]=col;U[i+17]=m;F[i+18]=dx;F[i+19]=dy;F[i+20]=u0;F[i+21]=v1;U[i+22]=col;U[i+23]=m}
function v4c(ax,ay,cx,cy,u0,v0,u1,v1,a,b,c,d,pg){v4(ax,ay,cx,ay,cx,cy,ax,cy,u0,v0,u1,v1,a,pg);const i=(N-1)*24;U[i+10]=b;U[i+16]=c;U[i+22]=d}
/* a sprite through a matrix [a b c d x y] */
function spr(q,a,b,c,d,x,y,col=0xffffffff,mx=0){if(!q)return;const l=q.x0,t=q.y0,r=l+q.w,o=t+q.h;v4(a*l+c*t+x,b*l+d*t+y,a*r+c*t+x,b*r+d*t+y,a*r+c*o+x,b*r+d*o+y,a*l+c*o+x,b*l+d*o+y,q.u0,q.v0,q.u1,q.v1,col,q.p+(q.b||0),mx)}
const at=(q,x,y,rot=0,sx=1,sy=sx,col,mx)=>{const c=Math.cos(rot),s=Math.sin(rot);spr(q,c*sx,s*sx,-s*sy,c*sy,x,y,col,mx)};
const rect=(x,y,w,h,col,pg=7,u0=0,v0=0,u1=1,v1=1)=>v4(x,y,x+w,y,x+w,y+h,x,y+h,u0,v0,u1,v1,col,pg);
const quad=(a,b,c,d,e,f,g,h,col)=>v4(a,b,c,d,e,f,g,h,0,0,1,1,col,7);
/* a round light; adds, never covers */
const glow=(x,y,r,col,ry=r)=>v4(x-r,y-ry,x+r,y-ry,x+r,y+ry,x-r,y+ry,-1,-1,1,1,col,8);
const ring=(x,y,r,col,k=1)=>v4(x-r,y-r*k,x+r,y-r*k,x+r,y+r*k,x-r,y+r*k,-1,-1,1,1,col,9);
const line=(x0,y0,x1,y1,w,col)=>{const dx=x1-x0,dy=y1-y0,l=Math.hypot(dx,dy)||1,nx=-dy/l*w/2,ny=dx/l*w/2;v4(x0+nx,y0+ny,x1+nx,y1+ny,x1-nx,y1-ny,x0-nx,y0-ny,0,0,1,1,col,7)};
function present(o){flush();gl.bindFramebuffer(gl.FRAMEBUFFER,null);gl.viewport(0,0,W,Hh);gl.disable(gl.BLEND);gl.useProgram(cprog.p);[[scene.x,'s'],[light.x,'l'],[weaveTex,'w']].forEach(([x,n],i)=>{gl.activeTexture(gl.TEXTURE0+i);gl.bindTexture(gl.TEXTURE_2D,x);gl.uniform1i(cprog.u[n],i)});gl.uniform4f(cprog.u.z,W,Hh,o.weave||1,0);gl.uniform4f(cprog.u.g,o.vig??1.1,o.grey||0,o.flash||0,o.fade??1);gl.uniform3f(cprog.u.tint,...(o.tint||[1,1,1]));gl.uniform2f(cprog.u.of,(cam.x*cam.s/256*(o.weave||1))%1*.0,0);gl.drawArrays(gl.TRIANGLES,0,3)}
const rgba=(hex,a=1)=>((a*255&255)<<24|(hex&255)<<16|hex&0xff00|hex>>16&255)>>>0;
return{init,upload,resize,begin,flush,spr,at,rect,quad,glow,ring,line,present,cam,rgba,v4,v4c,calls:0,q:1,get ok(){return ok},get W(){return W},get H(){return Hh}}})();
