/* Load Bearing: the picture. Skins of the world and of loose things, the sun's shadow (what stands still is kept, what moves is laid over it),
   light out of small cells, glass, water, dust, sparks. WebGL2, no library. */
'use strict';
const VS_SKIN=`#version 300 es
precision highp float;precision highp int;
layout(location=0)in uvec4 a;layout(location=1)in uvec4 b;
uniform mat4 uVP,uSM;uniform mat3 uR;uniform vec3 uT,uC,uO;uniform float uS;
out vec3 vW,vL;flat out vec3 vN,vNL;out float vA;flat out uint vM;flat out float vG;out vec4 vS;out vec3 vO;
const vec3 N[6]=vec3[6](vec3(1,0,0),vec3(-1,0,0),vec3(0,1,0),vec3(0,-1,0),vec3(0,0,1),vec3(0,0,-1));
void main(){vec3 p=vec3(a.xyz)+uC;vNL=N[a.w&15u];vN=uR*vNL;vL=p;vO=uO;vec3 w=uR*(p*uS)+uT;vW=w;uint q=a.w>>4;vA=q==3u?1.:q==2u?.8:q==1u?.6:.42;vM=b.x;vG=float(b.y)/255.;gl_Position=uVP*vec4(w,1);vS=uSM*vec4(w+vN*.9,1);}`;
const LIGHT=`
uniform highp sampler3D uL;uniform vec3 uLD;uniform vec3 uSun,uSunC,uSky,uGnd,uFogC,uEye;uniform float uFog,uTime,uWet,uExpo;uniform mediump sampler2DShadow uSh;uniform float uShR;uniform vec4 uDyn[4];uniform vec3 uDynC[4];uniform vec4 uTorch;uniform vec3 uTorchD;
/* the stack lies x z y, as the cells do */vec4 cell(vec3 w,vec3 n){return texture(uL,((w+n*3.4)/(4.*uLD)).xzy);}
float shade(vec4 s,float nl){vec3 p=s.xyz*.5+.5;vec2 e=abs(s.xy);float f=smoothstep(.86,.99,max(e.x,e.y));if(f>=1.||p.z>1.)return 1.;p.z-=.0006+.0011*(1.-nl);const float o=.00042;float r=texture(uSh,p+vec3(o,o*.4,0))+texture(uSh,p+vec3(-o*.4,o,0))+texture(uSh,p+vec3(-o,-o*.4,0))+texture(uSh,p+vec3(o*.4,-o,0));return mix(r*.25,1.,f);}
vec3 dyn(vec3 w,vec3 n){vec3 c=vec3(0);for(int i=0;i<4;i++){if(uDyn[i].w<=0.)continue;vec3 d=uDyn[i].xyz-w;float l=length(d),k=max(0.,1.-l/uDyn[i].w);c+=uDynC[i]*k*k*(.35+.65*max(0.,dot(n,d/max(l,.01))));}
 if(uTorch.w>0.){vec3 d=w-uTorch.xyz;float l=length(d);d/=max(l,.01);float k=smoothstep(.86,.97,dot(d,uTorchD));c+=vec3(1.,.93,.78)*k*uTorch.w*max(0.,-dot(n,d))*(1./(1.+l*l*.00045))*1.5;}return c;}
vec3 fog(vec3 c,vec3 w){vec3 d=w-uEye;float l=length(d);float k=1.-exp(-l*uFog);vec3 s=uFogC+uSunC*.18*pow(max(0.,dot(d/max(l,.01),uSun)),6.);return mix(c,s,clamp(k,0.,1.));}
vec3 tone(vec3 c){c=mix(vec3(dot(c,vec3(.3,.56,.14))),c,.84)*uExpo;c=(c*(2.3*c+.04))/(c*(2.15*c+.62)+.14);return pow(clamp(c,0.,1.),vec3(.92));}`;
const FS_SKIN=`#version 300 es
precision highp float;precision highp int;precision mediump sampler2DArray;
in vec3 vW,vL;flat in vec3 vN,vNL;in float vA;flat in uint vM;flat in float vG;in vec4 vS;in vec3 vO;out vec4 o;
uniform sampler2DArray uM;uniform float uGlass,uNear;uniform vec4 uHi;
${LIGHT}
float h31(vec3 p){p=fract(p*.1031);p+=dot(p,p.zyx+31.32);return fract((p.x+p.y)*p.z);}
void main(){vec3 L=vL+vO;vec2 uv=abs(vNL.x)>.5?L.zy:abs(vNL.y)>.5?L.xz:L.xy;vec4 t=texture(uM,vec3(uv/16.,float(vM)));vec3 al=t.rgb*t.rgb;float gl=t.a;
 vec3 vx=floor(L-vNL*.5+.001);float d=distance(uEye,vW);float near=clamp(1.-d/(uNear*1.6),0.,1.);float h=h31(vx);al*=1.+(h-.5)*.3*(.35+.65*near);
 vec2 f=fract(uv),e=min(f,1.-f);float edge=smoothstep(0.,.11,min(e.x,e.y));al*=mix(1.,.72+.28*edge,near*near);
 vec3 n=normalize(vN);float nl=max(0.,dot(n,uSun));float sh=nl>0.?shade(vS,nl):0.;vec4 c=cell(vW,n);float ao=vA;float sk=c.a;
 sh*=smoothstep(.02,.2,sk);
 vec3 amb=mix(uGnd,uSky,n.y*.5+.5)*sk;vec3 li=amb*ao+uSunC*nl*sh*(.55+.45*ao)+c.rgb*c.rgb*2.6*ao+dyn(vW,n)*(.5+.5*ao)+.022*ao;
 vec3 v=normalize(uEye-vW);float wet=uWet*smoothstep(.3,.9,n.y)*sk;gl=max(gl,wet*.8);al*=1.-.35*wet;
 vec3 r=reflect(-v,n);float fr=pow(1.-max(0.,dot(n,v)),5.);vec3 env=mix(uGnd*.6,mix(uFogC,uSky*1.1,smoothstep(0.,.6,r.y)),smoothstep(-.1,.15,r.y))*sk;float sp=pow(max(0.,dot(r,uSun)),18.+120.*gl)*sh*gl*1.6;
 vec3 col=al*li+env*(.03+.5*fr)*gl*gl+uSunC*sp+al*vG*2.6;
 col=mix(col,uHi.rgb,uHi.a*(.55+.45*fr*2.));float A=1.;
 if(uGlass>.5){A=.26+.6*fr+.3*(1.-step(.2,dot(t.rgb,vec3(.33))));A=clamp(A+sp,0.,.92);col=al*(li*.7+.1)+env*(.12+.8*fr)+uSunC*sp*1.4;}
 col=fog(col,vW);o=vec4(tone(col),A);}`;
const VS_SH=`#version 300 es
precision highp float;layout(location=0)in uvec4 a;uniform mat4 uVP;uniform mat3 uR;uniform vec3 uT,uC;void main(){gl_Position=uVP*vec4(uR*(vec3(a.xyz)+uC)+uT,1);}`;
const FS_SH=`#version 300 es
precision mediump float;void main(){}`;
const VS_SKY=`#version 300 es
precision highp float;uniform mat4 uIVP;out vec3 d;void main(){vec2 p=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);gl_Position=vec4(p,.99999,1);vec4 a=uIVP*vec4(p,1,1),b=uIVP*vec4(p,-1,1);d=a.xyz/a.w-b.xyz/b.w;}`;
const FS_SKY=`#version 300 es
precision highp float;in vec3 d;out vec4 o;uniform vec3 uSun,uSunC,uSky,uFogC,uTop;uniform float uTime,uCloud,uStars,uExpo;
float h(vec2 p){p=fract(p*vec2(123.34,345.45));p+=dot(p,p+34.345);return fract(p.x*p.y);}float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}
float fb(vec2 p){float a=0.,k=.5;for(int i=0;i<4;i++){a+=k*n(p);p=p*2.03+7.1;k*=.5;}return a;}
vec3 tone(vec3 c){c=mix(vec3(dot(c,vec3(.3,.56,.14))),c,.84)*uExpo;c=(c*(2.3*c+.04))/(c*(2.15*c+.62)+.14);return pow(clamp(c,0.,1.),vec3(.92));}
void main(){vec3 r=normalize(d);float y=max(r.y,0.);vec3 c=mix(uFogC,uTop,pow(y,.55));float s=max(0.,dot(r,uSun));c+=uSunC*(.18*pow(s,6.)*(1.-y)+.35*pow(s,64.)+6.*smoothstep(.9994,.9998,s));
 if(uStars>0.&&r.y>0.){vec2 q=r.xz/(r.y+.25)*90.;float k=h(floor(q));c+=uStars*step(.988,k)*smoothstep(.5,.1,length(fract(q)-.5))*(.6+.4*sin(uTime*2.+k*400.));}
 if(r.y>.01&&uCloud>0.){vec2 q=r.xz/(r.y+.12)*1.3+uTime*.004;/* in square steps, as all here */q=floor(q*26.)/26.;float a=fb(q),b=fb(q+uSun.xz*.14);float k=smoothstep(1.-uCloud,1.25-uCloud*.8,a);c=mix(c,(uSky*.9+uSunC*.42*clamp(1.-(b-a)*-3.-.55,0.,1.1)+.03),k*smoothstep(.01,.16,r.y)*.9);}
 o=vec4(tone(c),1);}`;
const VS_CUBE=`#version 300 es
precision highp float;layout(location=0)in vec3 a;layout(location=1)in vec3 an;layout(location=2)in vec4 p;layout(location=3)in vec4 c;layout(location=4)in vec3 q;uniform mat4 uVP,uSM;out vec3 vW;out vec3 vN;out vec4 vC;out vec4 vS;
mat3 rot(vec3 e){vec3 s=sin(e),c=cos(e);return mat3(c.y*c.z,c.y*s.z,-s.y,s.x*s.y*c.z-c.x*s.z,s.x*s.y*s.z+c.x*c.z,s.x*c.y,c.x*s.y*c.z+s.x*s.z,c.x*s.y*s.z-s.x*c.z,c.x*c.y);}
void main(){mat3 R=rot(q);vec3 w=p.xyz+R*(a*p.w);vW=w;vN=R*an;vC=c;gl_Position=uVP*vec4(w,1);vS=uSM*vec4(w+vN*.5,1);}`;
const FS_CUBE=`#version 300 es
precision highp float;precision highp int;in vec3 vW;in vec3 vN;in vec4 vC;in vec4 vS;out vec4 o;
${LIGHT}
void main(){vec3 n=normalize(vN);float nl=max(0.,dot(n,uSun));vec4 c=cell(vW,n);float sh=nl>0.?shade(vS,nl)*smoothstep(.02,.2,c.a):0.;vec3 al=vC.rgb*vC.rgb;vec3 col=al*(mix(uGnd,uSky,n.y*.5+.5)*c.a+uSunC*nl*sh+c.rgb*c.rgb*2.6+dyn(vW,n)+.022)+al*vC.a*3.;o=vec4(tone(fog(col,vW)),1);}`;
const VS_PUFF=`#version 300 es
precision highp float;layout(location=0)in vec4 p;layout(location=1)in vec4 c;layout(location=2)in vec4 k;uniform mat4 uVP;uniform vec3 uRt,uUp,uEye;out vec2 v;out vec4 vC;flat out vec4 vK;out vec3 vW;
void main(){vec2 q=vec2(gl_VertexID&1,gl_VertexID>>1)*2.-1.;v=q;vC=c;vK=k;vec3 w;if(k.x>1.5){/* a streak from p towards k.yzw */vec3 d=k.yzw;vec3 s=normalize(cross(d,uEye-p.xyz)+1e-5);w=p.xyz+d*(q.y*.5+.5)+s*q.x*p.w;}else{float a=k.y;vec2 r=vec2(q.x*cos(a)-q.y*sin(a),q.x*sin(a)+q.y*cos(a));w=p.xyz+(uRt*r.x+uUp*r.y)*p.w;}vW=w;gl_Position=uVP*vec4(w,1);}`;
const FS_PUFF=`#version 300 es
precision highp float;precision highp int;in vec2 v;in vec4 vC;flat in vec4 vK;in vec3 vW;out vec4 o;
${LIGHT}
float h(vec2 p){p=fract(p*vec2(123.34,345.45));p+=dot(p,p+34.345);return fract(p.x*p.y);}float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}
void main(){vec3 c=vC.rgb;float a=vC.a;if(vK.x>1.5){a*=1.-abs(v.x);o=vec4(tone(c*3.)*a,0.);return;}float r=length(v);if(r>1.)discard;if(vK.x>.5){/* fire and flash: adds light */float q=n(v*3.+vK.z*17.+uTime*3.);a*=smoothstep(1.,.2,r+q*.5);o=vec4(tone(c*2.4)*a,0.);return;}
 float q=n(v*2.6+vK.z*31.)*.65+n(v*6.+vK.z*11.)*.35;a*=smoothstep(1.,.25,r+(q-.5)*.9);vec4 l=cell(vW,vec3(0));c*=c;vec3 li=(uSky*.8+uSunC*.42*(.6+.4*dot(normalize(vec3(v,.6)),vec3(.4,.7,.5))))*l.a+l.rgb*l.rgb*2.+dyn(vW,vec3(0,1,0))+.02;vec3 k=tone(fog(c*li,vW));o=vec4(k*a,a);}`;
const VS_WATER=`#version 300 es
precision highp float;uniform mat4 uVP;uniform vec4 uBox;uniform float uY;out vec3 vW;void main(){vec2 q=vec2(gl_VertexID&1,gl_VertexID>>1);vW=vec3(mix(uBox.x,uBox.z,q.x),uY,mix(uBox.y,uBox.w,q.y));gl_Position=uVP*vec4(vW,1);}`;
const FS_WATER=`#version 300 es
precision highp float;precision highp int;in vec3 vW;out vec4 o;uniform vec3 uDeep;uniform mat4 uSM;uniform vec3 uTop;
${LIGHT}
float h(vec2 p){p=fract(p*vec2(123.34,345.45));p+=dot(p,p+34.345);return fract(p.x*p.y);}float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}
float wv(vec2 p){return n(p*.05+uTime*.22)+.5*n(p*.13-uTime*.4)+.25*n(p*.37+uTime*.9);}
void main(){vec2 p=floor(vW.xz)+.5;float d=distance(uEye,vW),f=clamp(1.-d/700.,0.,1.);float e=1.;vec3 N=normalize(vec3((wv(p)-wv(p+vec2(2,0)))*1.1*f,1.,(wv(p)-wv(p+vec2(0,2)))*1.1*f));vec3 v=normalize(uEye-vW);float fr=.04+.96*pow(1.-max(0.,dot(N,v)),5.);vec3 r=reflect(-v,N);vec3 env=mix(uFogC,uTop,pow(max(0.,r.y),.55));float sh=shade(uSM*vec4(vW,1),1.);vec4 c=cell(vW,vec3(0,1,0));if(vW.x<0.||vW.z<0.||vW.x>uLD.x*4.||vW.z>uLD.z*4.)c=vec4(0,0,0,1);float sp=pow(max(0.,dot(r,uSun)),220.)*3.*sh;vec3 col=mix(uDeep*(uSky*.9*c.a+uSunC*.5*sh)+dyn(vW,N)*.1,env*c.a,fr)+uSunC*sp+c.rgb*c.rgb*(.3+fr);float cr=smoothstep(1.18,1.4,wv(p))*.25*f;col+=cr*(uSky*.6+uSunC*.4)*c.a;o=vec4(tone(fog(col,vW)),.9+.1*fr);}`;
class Gfx{
  constructor(cv,o={}){const g=this.g=o.gl||cv.getContext('webgl2',{antialias:o.aa!==false,alpha:false,powerPreference:'high-performance',stencil:false});if(!g)throw Error('webgl2');this.cv=cv;this.smSize=o.shadow||2048;this.shR=o.range||300;this.P={};this.prog('skin',VS_SKIN,FS_SKIN);this.prog('sh',VS_SH,FS_SH);this.prog('sky',VS_SKY,FS_SKY);this.prog('cube',VS_CUBE,FS_CUBE);this.prog('puff',VS_PUFF,FS_PUFF);this.prog('water',VS_WATER,FS_WATER);
    this.vp=M4.make();this.pr=M4.make();this.vw=M4.make();this.ivp=M4.make();this.sm=M4.make();this.smv=M4.make();this.smp=M4.make();this.fr=new Float32Array(24);this.empty=g.createVertexArray();this.quadN=0;this.ib=g.createBuffer();this.quads(4096);
    const T=this.mat=g.createTexture();g.bindTexture(g.TEXTURE_2D_ARRAY,T);g.texImage3D(g.TEXTURE_2D_ARRAY,0,g.RGBA8,64,64,NMAT,0,g.RGBA,g.UNSIGNED_BYTE,matTexture());g.generateMipmap(g.TEXTURE_2D_ARRAY);g.texParameteri(g.TEXTURE_2D_ARRAY,g.TEXTURE_MIN_FILTER,g.LINEAR_MIPMAP_LINEAR);g.texParameteri(g.TEXTURE_2D_ARRAY,g.TEXTURE_MAG_FILTER,g.NEAREST);const af=g.getExtension('EXT_texture_filter_anisotropic');if(af)g.texParameterf(g.TEXTURE_2D_ARRAY,af.TEXTURE_MAX_ANISOTROPY_EXT,4);
    this.shadowMaps();this.cubes();this.puffs();this.I=new Float32Array([1,0,0,0,1,0,0,0,1]);this.draws=0;this.tris=0;this.env=null;this.dyn=[];this.torch=0;this.time=0;this.smAt=[1e9,0,0];this.smDirty=true;this.near=90}
  prog(n,v,f){const g=this.g,p=g.createProgram();for(const[t,s]of[[g.VERTEX_SHADER,v],[g.FRAGMENT_SHADER,f]]){const h=g.createShader(t);g.shaderSource(h,s);g.compileShader(h);if(!g.getShaderParameter(h,g.COMPILE_STATUS))throw Error(n+': '+g.getShaderInfoLog(h));g.attachShader(p,h)}g.linkProgram(p);if(!g.getProgramParameter(p,g.LINK_STATUS))throw Error(n+': '+g.getProgramInfoLog(p));const u={};for(let i=0,c=g.getProgramParameter(p,g.ACTIVE_UNIFORMS);i<c;i++){const a=g.getActiveUniform(p,i),q=a.name.replace(/\[0\]$/,'');u[q]=g.getUniformLocation(p,a.name)}this.P[n]={p,u}}
  quads(n){if(n<=this.quadN)return;const g=this.g;n=Math.max(n,this.quadN*2);const a=new Uint32Array(n*6);for(let i=0;i<n;i++){const k=i*4,o=i*6;a[o]=k;a[o+1]=k+1;a[o+2]=k+2;a[o+3]=k;a[o+4]=k+2;a[o+5]=k+3}g.bindVertexArray(null);g.bindBuffer(g.ELEMENT_ARRAY_BUFFER,this.ib);g.bufferData(g.ELEMENT_ARRAY_BUFFER,a,g.STATIC_DRAW);this.quadN=n}
  /** A skin on the card: {va,vb,n}. */
  put(bytes,n,old){const g=this.g;if(!n){if(old)this.free(old);return null}this.quads(n);const m=old||{va:g.createVertexArray(),vb:g.createBuffer(),n:0,cap:0};g.bindVertexArray(m.va);g.bindBuffer(g.ARRAY_BUFFER,m.vb);const s=n*32;if(s>m.cap||s<m.cap/3){g.bufferData(g.ARRAY_BUFFER,bytes.subarray(0,s),g.DYNAMIC_DRAW);m.cap=s}else g.bufferSubData(g.ARRAY_BUFFER,0,bytes.subarray(0,s));if(!old){g.enableVertexAttribArray(0);g.vertexAttribIPointer(0,4,g.UNSIGNED_BYTE,8,0);g.enableVertexAttribArray(1);g.vertexAttribIPointer(1,4,g.UNSIGNED_BYTE,8,4);g.bindBuffer(g.ELEMENT_ARRAY_BUFFER,this.ib)}g.bindVertexArray(null);m.n=n;return m}
  free(m){if(!m)return;this.g.deleteVertexArray(m.va);this.g.deleteBuffer(m.vb)}
  shadowMaps(){const g=this.g,mk=()=>{const t=g.createTexture();g.bindTexture(g.TEXTURE_2D,t);g.texImage2D(g.TEXTURE_2D,0,g.DEPTH_COMPONENT24,this.smSize,this.smSize,0,g.DEPTH_COMPONENT,g.UNSIGNED_INT,null);for(const[k,v]of[[g.TEXTURE_MIN_FILTER,g.LINEAR],[g.TEXTURE_MAG_FILTER,g.LINEAR],[g.TEXTURE_WRAP_S,g.CLAMP_TO_EDGE],[g.TEXTURE_WRAP_T,g.CLAMP_TO_EDGE],[g.TEXTURE_COMPARE_MODE,g.COMPARE_REF_TO_TEXTURE],[g.TEXTURE_COMPARE_FUNC,g.LEQUAL]])g.texParameteri(g.TEXTURE_2D,k,v);const f=g.createFramebuffer();g.bindFramebuffer(g.FRAMEBUFFER,f);g.framebufferTexture2D(g.FRAMEBUFFER,g.DEPTH_ATTACHMENT,g.TEXTURE_2D,t,0);g.drawBuffers([g.NONE]);g.readBuffer(g.NONE);return{t,f}};this.smA=mk();this.smB=mk();g.bindFramebuffer(g.FRAMEBUFFER,null)}
  cubes(){const g=this.g,v=[];for(const[n,u,w]of[[[1,0,0],[0,1,0],[0,0,1]],[[-1,0,0],[0,0,1],[0,1,0]],[[0,1,0],[0,0,1],[1,0,0]],[[0,-1,0],[1,0,0],[0,0,1]],[[0,0,1],[1,0,0],[0,1,0]],[[0,0,-1],[0,1,0],[1,0,0]]])for(const[a,b]of[[-.5,-.5],[.5,-.5],[.5,.5],[-.5,-.5],[.5,.5],[-.5,.5]])v.push(n[0]*.5+u[0]*a+w[0]*b,n[1]*.5+u[1]*a+w[1]*b,n[2]*.5+u[2]*a+w[2]*b,...n);
    this.cva=g.createVertexArray();g.bindVertexArray(this.cva);const b=g.createBuffer();g.bindBuffer(g.ARRAY_BUFFER,b);g.bufferData(g.ARRAY_BUFFER,new Float32Array(v),g.STATIC_DRAW);g.enableVertexAttribArray(0);g.vertexAttribPointer(0,3,g.FLOAT,false,24,0);g.enableVertexAttribArray(1);g.vertexAttribPointer(1,3,g.FLOAT,false,24,12);this.cb=g.createBuffer();this.cd=new Float32Array(2600*11);g.bindBuffer(g.ARRAY_BUFFER,this.cb);g.bufferData(g.ARRAY_BUFFER,this.cd.byteLength,g.DYNAMIC_DRAW);for(const[i,n,o]of[[2,4,0],[3,4,16],[4,3,32]]){g.enableVertexAttribArray(i);g.vertexAttribPointer(i,n,g.FLOAT,false,44,o);g.vertexAttribDivisor(i,1)}g.bindVertexArray(null);this.cn=0}
  puffs(){const g=this.g;this.pva=g.createVertexArray();g.bindVertexArray(this.pva);this.pb=g.createBuffer();this.pd=new Float32Array(1800*12);g.bindBuffer(g.ARRAY_BUFFER,this.pb);g.bufferData(g.ARRAY_BUFFER,this.pd.byteLength,g.DYNAMIC_DRAW);for(let i=0;i<3;i++){g.enableVertexAttribArray(i);g.vertexAttribPointer(i,4,g.FLOAT,false,48,i*16);g.vertexAttribDivisor(i,1)}g.bindVertexArray(null);this.pn=0}
  cube(x,y,z,s,r,gr,b,e,a,c,d){if(this.cn>=2600)return;const o=this.cn++*11,q=this.cd;q[o]=x;q[o+1]=y;q[o+2]=z;q[o+3]=s;q[o+4]=r;q[o+5]=gr;q[o+6]=b;q[o+7]=e;q[o+8]=a;q[o+9]=c;q[o+10]=d}
  /** kind 0 smoke, 1 glow (turn, seed), 2 streak (direction). */
  puff(x,y,z,s,r,g,b,a,k,p,q,w){if(this.pn>=1800)return;const o=this.pn++*12,d=this.pd;d[o]=x;d[o+1]=y;d[o+2]=z;d[o+3]=s;d[o+4]=r;d[o+5]=g;d[o+6]=b;d[o+7]=a;d[o+8]=k;d[o+9]=p;d[o+10]=q;d[o+11]=w||0}
  /* ---- light cells ---- */
  lightNew(w){const g=this.g;if(this.lt)g.deleteTexture(this.lt);this.lt=g.createTexture();this.ld=[w.lw,w.lh,w.ld];g.bindTexture(g.TEXTURE_3D,this.lt);g.pixelStorei(g.UNPACK_ALIGNMENT,1);// the texture lies x, z, y as the cells do, so the shader asks with y and z changed
    const b=w.lightBytes([0,0,0,w.lw-1,w.lh-1,w.ld-1]);g.texImage3D(g.TEXTURE_3D,0,g.RGBA8,w.lw,w.ld,w.lh,0,g.RGBA,g.UNSIGNED_BYTE,b);for(const[k,v]of[[g.TEXTURE_MIN_FILTER,g.LINEAR],[g.TEXTURE_MAG_FILTER,g.LINEAR],[g.TEXTURE_WRAP_S,g.CLAMP_TO_EDGE],[g.TEXTURE_WRAP_T,g.CLAMP_TO_EDGE],[g.TEXTURE_WRAP_R,g.CLAMP_TO_EDGE]])g.texParameteri(g.TEXTURE_3D,k,v);w.lbox=null}
  lightBox(w){const b=w.lbox;if(!b)return;w.lbox=null;const e=[Math.max(0,b[0]-1),Math.max(0,b[1]-1),Math.max(0,b[2]-1),Math.min(w.lw-1,b[3]+1),Math.min(w.lh-1,b[4]+1),Math.min(w.ld-1,b[5]+1)],g=this.g;g.bindTexture(g.TEXTURE_3D,this.lt);g.pixelStorei(g.UNPACK_ALIGNMENT,1);g.texSubImage3D(g.TEXTURE_3D,0,e[0],e[2],e[1],e[3]-e[0]+1,e[5]-e[2]+1,e[4]-e[1]+1,g.RGBA,g.UNSIGNED_BYTE,w.lightBytes(e))}
  /* ---- a picture ---- */
  camera(eye,yaw,pitch,roll,fov,far=2600,near=.35){const cy=Math.cos(yaw),sy=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch);let f=[sy*cp,sp,-cy*cp],r=[cy,0,sy],u=[r[1]*f[2]-r[2]*f[1],r[2]*f[0]-r[0]*f[2],r[0]*f[1]-r[1]*f[0]];if(roll){const c=Math.cos(roll),s=Math.sin(roll),R=r.map((v,i)=>v*c+u[i]*s),U=u.map((v,i)=>v*c-r[i]*s);r=R;u=U}this.look(eye,f,r,u,fov,far,near)}
  look(eye,f,r,u,fov,far=2600,near=.35){this.eye=eye;this.f=f;this.r=r;this.u=u;this.fov=fov;this.asp=this.W/this.H;M4.persp(this.pr,fov,this.asp,near,far);M4.view(this.vw,eye,r,u,[-f[0],-f[1],-f[2]]);M4.mul(this.vp,this.pr,this.vw);M4.inv(this.ivp,this.vp);this.planes(this.vp,this.fr)}
  planes(m,o){let k=0;for(const[a,s]of[[0,1],[0,-1],[1,1],[1,-1],[2,1],[2,-1]]){const x=m[3]+s*m[a],y=m[7]+s*m[4+a],z=m[11]+s*m[8+a],w=m[15]+s*m[12+a],l=Math.hypot(x,y,z);o[k++]=x/l;o[k++]=y/l;o[k++]=z/l;o[k++]=w/l}}
  seen(x,y,z,r,f=this.fr){for(let i=0;i<24;i+=4)if(f[i]*x+f[i+1]*y+f[i+2]*z+f[i+3]<-r)return false;return true}
  size(w,h){if(this.cv&&(this.cv.width!==w||this.cv.height!==h)){this.cv.width=w;this.cv.height=h}this.W=w;this.H=h}
  /** The light every drawing shares. */
  common(u){const g=this.g,e=this.env;if(u.uL){g.activeTexture(g.TEXTURE1);g.bindTexture(g.TEXTURE_3D,this.lt);g.uniform1i(u.uL,1);g.uniform3f(u.uLD,this.ld[0],this.ld[1],this.ld[2])}if(u.uSh){g.activeTexture(g.TEXTURE2);g.bindTexture(g.TEXTURE_2D,this.smB.t);g.uniform1i(u.uSh,2)}
    g.uniform3fv(u.uSun,e.sun);g.uniform3fv(u.uSunC,e.sunC);g.uniform3fv(u.uSky,e.sky);if(u.uGnd)g.uniform3fv(u.uGnd,e.gnd);g.uniform3fv(u.uFogC,e.fogC);if(u.uFog)g.uniform1f(u.uFog,e.fog);if(u.uEye)g.uniform3fv(u.uEye,this.eye);if(u.uTime)g.uniform1f(u.uTime,this.time);if(u.uExpo)g.uniform1f(u.uExpo,e.expo||1);if(u.uWet)g.uniform1f(u.uWet,e.wet||0);if(u.uTop)g.uniform3fv(u.uTop,e.top);
    if(u.uDyn){const a=new Float32Array(16),c=new Float32Array(12);this.dyn.slice(0,4).forEach((d,i)=>{a.set([d.x,d.y,d.z,d.r],i*4);c.set(d.c,i*3)});g.uniform4fv(u.uDyn,a);g.uniform3fv(u.uDynC,c)}if(u.uTorch){g.uniform4f(u.uTorch,this.eye[0],this.eye[1]-1,this.eye[2],this.torch);g.uniform3fv(u.uTorchD,this.f)}}
  /** The sun's view. still: list of chunks; move: list of things. */
  shadow(st,mv,moving){const g=this.g,s=this.env.sun,R=this.shR,c=this.eye,snap=40,cx=Math.round((c[0]+this.f[0]*R*.45)/snap)*snap,cy=Math.round(c[1]/snap)*snap,cz=Math.round((c[2]+this.f[2]*R*.45)/snap)*snap,A=this.smAt,far=cx!==A[0]||cy!==A[1]||cz!==A[2];if(!far&&!this.smDirty&&!moving)return;
    const f=[-s[0],-s[1],-s[2]];let r=Math.abs(s[1])>.99?[1,0,0]:[s[2],0,-s[0]];const l=Math.hypot(...r);r=r.map(v=>v/l);const u=[s[1]*r[2]-s[2]*r[1],s[2]*r[0]-s[0]*r[2],s[0]*r[1]-s[1]*r[0]];if(far||this.smDirty){this.smAt=[cx,cy,cz];M4.view(this.smv,[cx+s[0]*900,cy+s[1]*900,cz+s[2]*900],r,u,s);M4.ortho(this.smp,-R,R,-R,R,100,1700);M4.mul(this.sm,this.smp,this.smv);this.sfr=this.sfr||new Float32Array(24);this.planes(this.sm,this.sfr)}
    const P=this.P.sh;g.useProgram(P.p);g.viewport(0,0,this.smSize,this.smSize);g.uniformMatrix4fv(P.u.uVP,false,this.sm);g.enable(g.DEPTH_TEST);g.depthMask(true);g.disable(g.BLEND);g.enable(g.CULL_FACE);g.cullFace(g.BACK);g.enable(g.POLYGON_OFFSET_FILL);g.polygonOffset(1.5,3);
    if(far||this.smDirty){g.bindFramebuffer(g.FRAMEBUFFER,this.smA.f);g.clear(g.DEPTH_BUFFER_BIT);g.uniformMatrix3fv(P.u.uR,false,this.I);g.uniform3f(P.u.uT,0,0,0);for(const k of st){if(!k.m||!this.seen(k.x+16,k.y+16,k.z+16,28,this.sfr))continue;g.uniform3f(P.u.uC,k.x,k.y,k.z);g.bindVertexArray(k.m.va);g.drawElements(g.TRIANGLES,k.m.n*6,g.UNSIGNED_INT,0);this.draws++}this.smDirty=false}
    g.bindFramebuffer(g.READ_FRAMEBUFFER,this.smA.f);g.bindFramebuffer(g.DRAW_FRAMEBUFFER,this.smB.f);g.blitFramebuffer(0,0,this.smSize,this.smSize,0,0,this.smSize,this.smSize,g.DEPTH_BUFFER_BIT,g.NEAREST);g.bindFramebuffer(g.FRAMEBUFFER,this.smB.f);
    for(const b of mv){if(!this.seen(b.px,b.py,b.pz,b.rad,this.sfr))continue;this.place(P.u,b);for(const k of b.chunks)if(k.m){g.uniform3f(P.u.uC,k.x,k.y,k.z);g.bindVertexArray(k.m.va);g.drawElements(g.TRIANGLES,k.m.n*6,g.UNSIGNED_INT,0);this.draws++}}
    g.disable(g.POLYGON_OFFSET_FILL);g.bindVertexArray(null);g.bindFramebuffer(g.FRAMEBUFFER,null)}
  place(u,b){const R=b.R,g=this.g,m=this.mr||(this.mr=new Float32Array(9)),s=b.vs||1;m[0]=R[0];m[1]=R[3];m[2]=R[6];m[3]=R[1];m[4]=R[4];m[5]=R[7];m[6]=R[2];m[7]=R[5];m[8]=R[8];g.uniformMatrix3fv(u.uR,false,m);const x=b.cx*s,y=b.cy*s,z=b.cz*s;g.uniform3f(u.uT,b.px-R[0]*x-R[1]*y-R[2]*z,b.py-R[3]*x-R[4]*y-R[5]*z,b.pz-R[6]*x-R[7]*y-R[8]*z);if(u.uO)g.uniform3f(u.uO,b.ox&1023,b.oy&1023,b.oz&1023);if(u.uS)g.uniform1f(u.uS,s);if(u.uHi){const h=b.glow;if(h)g.uniform4f(u.uHi,h[0],h[1],h[2],h[3]);else g.uniform4f(u.uHi,0,0,0,0)}}
  begin(){const g=this.g;g.viewport(0,0,this.W,this.H);g.clearDepth(1);g.depthMask(true);g.clear(g.DEPTH_BUFFER_BIT|g.COLOR_BUFFER_BIT);g.enable(g.DEPTH_TEST);g.depthFunc(g.LEQUAL);g.enable(g.CULL_FACE);g.cullFace(g.BACK);g.disable(g.BLEND);this.draws=0;this.tris=0}
  skins(st,mv,glass,vp){const g=this.g,P=this.P.skin,u=P.u;g.useProgram(P.p);this.common(u);g.activeTexture(g.TEXTURE0);g.bindTexture(g.TEXTURE_2D_ARRAY,this.mat);g.uniform1i(u.uM,0);g.uniformMatrix4fv(u.uVP,false,vp||this.vp);g.uniformMatrix4fv(u.uSM,false,this.sm);g.uniform1f(u.uGlass,glass?1:0);g.uniform1f(u.uNear,this.near);g.uniform1f(u.uS,1);g.uniform4f(u.uHi,0,0,0,0);if(glass){g.enable(g.BLEND);g.blendFunc(g.SRC_ALPHA,g.ONE_MINUS_SRC_ALPHA);g.depthMask(false);g.disable(g.CULL_FACE)}
    const K=glass?'g':'m';g.uniformMatrix3fv(u.uR,false,this.I);g.uniform3f(u.uT,0,0,0);g.uniform3f(u.uO,0,0,0);for(const k of st){const m=k[K];if(!m||!this.seen(k.x+16,k.y+16,k.z+16,28))continue;g.uniform3f(u.uC,k.x,k.y,k.z);g.bindVertexArray(m.va);g.drawElements(g.TRIANGLES,m.n*6,g.UNSIGNED_INT,0);this.draws++;this.tris+=m.n*2}
    for(const b of mv){if(b.hide||!vp&&!this.seen(b.px,b.py,b.pz,b.rad))continue;let p=0;for(const k of b.chunks){const m=k[K];if(!m)continue;if(!p){this.place(u,b);p=1}g.uniform3f(u.uC,k.x,k.y,k.z);g.bindVertexArray(m.va);g.drawElements(g.TRIANGLES,m.n*6,g.UNSIGNED_INT,0);this.draws++;this.tris+=m.n*2}}
    if(glass){g.disable(g.BLEND);g.depthMask(true);g.enable(g.CULL_FACE)}g.bindVertexArray(null)}
  sky(){const g=this.g,P=this.P.sky,u=P.u,e=this.env;g.useProgram(P.p);g.uniformMatrix4fv(u.uIVP,false,this.ivp);this.common(u);g.uniform1f(u.uCloud,e.cloud??.5);g.uniform1f(u.uStars,e.stars||0);g.disable(g.CULL_FACE);g.depthMask(false);g.bindVertexArray(this.empty);g.drawArrays(g.TRIANGLES,0,3);g.depthMask(true);g.enable(g.CULL_FACE)}
  water(y,box){const g=this.g,P=this.P.water,u=P.u,e=this.env;g.useProgram(P.p);g.uniformMatrix4fv(u.uVP,false,this.vp);g.uniformMatrix4fv(u.uSM,false,this.sm);this.common(u);g.uniform3fv(u.uDeep,e.deep||[.02,.09,.11]);g.uniform4fv(u.uBox,box);g.uniform1f(u.uY,y);g.disable(g.CULL_FACE);g.enable(g.BLEND);g.blendFunc(g.SRC_ALPHA,g.ONE_MINUS_SRC_ALPHA);g.bindVertexArray(this.empty);g.drawArrays(g.TRIANGLE_STRIP,0,4);g.disable(g.BLEND);g.enable(g.CULL_FACE)}
  bits(){const g=this.g;if(!this.cn)return;const P=this.P.cube,u=P.u;g.useProgram(P.p);this.common(u);g.uniformMatrix4fv(u.uVP,false,this.vp);g.uniformMatrix4fv(u.uSM,false,this.sm);g.bindVertexArray(this.cva);g.bindBuffer(g.ARRAY_BUFFER,this.cb);g.bufferSubData(g.ARRAY_BUFFER,0,this.cd.subarray(0,this.cn*11));g.drawArraysInstanced(g.TRIANGLES,0,36,this.cn);g.bindVertexArray(null)}
  clouds(){const g=this.g;if(!this.pn)return;const P=this.P.puff,u=P.u;g.useProgram(P.p);this.common(u);g.uniformMatrix4fv(u.uVP,false,this.vp);g.uniform3fv(u.uRt,this.r);g.uniform3fv(u.uUp,this.u);g.enable(g.BLEND);g.blendFunc(g.ONE,g.ONE_MINUS_SRC_ALPHA);g.depthMask(false);g.disable(g.CULL_FACE);g.bindVertexArray(this.pva);g.bindBuffer(g.ARRAY_BUFFER,this.pb);g.bufferSubData(g.ARRAY_BUFFER,0,this.pd.subarray(0,this.pn*12));g.drawArraysInstanced(g.TRIANGLE_STRIP,0,4,this.pn);g.disable(g.BLEND);g.depthMask(true);g.enable(g.CULL_FACE);g.bindVertexArray(null)}
}
if(typeof module!=='undefined')module.exports=0;
