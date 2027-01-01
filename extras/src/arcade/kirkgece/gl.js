'use strict';
/* Forty Nights: the drawing. WebGL 2, made for crowds: every walker is an instance whose bones are read from a picture of ready poses, so a whole night is a few dozen calls.
   Y is up, a turn of 0 looks along +Z, and the left hand is on +X. Lengths are metres. */
const TAU=Math.PI*2,PI=Math.PI,clamp=(v,a,b)=>v<a?a:v>b?b:v,mix=(a,b,k)=>a+(b-a)*k,smooth=(a,b,v)=>{v=clamp((v-a)/(b-a),0,1);return v*v*(3-2*v)},ease=(a,b,k,dt)=>a+(b-a)*(1-Math.exp(-k*dt)),wrapA=d=>Math.atan2(Math.sin(d),Math.cos(d));
const rng=s=>{s|=0;return()=>{s=(s+0x6D2B79F5)|0;let x=Math.imul(s^s>>>15,1|s);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296}};
const M4={mul(a,b,o=new Float32Array(16)){for(let i=0;i<4;i++)for(let j=0;j<4;j++){let s=0;for(let k=0;k<4;k++)s+=a[k*4+j]*b[i*4+k];o[i*4+j]=s}return o},
  persp(fy,as,n,f){const t=1/Math.tan(fy/2);return new Float32Array([t/as,0,0,0,0,t,0,0,0,0,(f+n)/(n-f),-1,0,0,2*f*n/(n-f),0])},
  look(e,c,u=[0,1,0]){let zx=e[0]-c[0],zy=e[1]-c[1],zz=e[2]-c[2],l=Math.hypot(zx,zy,zz);zx/=l;zy/=l;zz/=l;let xx=u[1]*zz-u[2]*zy,xy=u[2]*zx-u[0]*zz,xz=u[0]*zy-u[1]*zx;l=Math.hypot(xx,xy,xz)||1;xx/=l;xy/=l;xz/=l;const yx=zy*xz-zz*xy,yy=zz*xx-zx*xz,yz=zx*xy-zy*xx;return new Float32Array([xx,yx,zx,0,xy,yy,zy,0,xz,yz,zz,0,-(xx*e[0]+xy*e[1]+xz*e[2]),-(yx*e[0]+yy*e[1]+yz*e[2]),-(zx*e[0]+zy*e[1]+zz*e[2]),1])},
  ortho(l,r,b,t,n,f){return new Float32Array([2/(r-l),0,0,0,0,2/(t-b),0,0,0,0,-2/(f-n),0,-(r+l)/(r-l),-(t+b)/(t-b),-(f+n)/(f-n),1])},
  inv(m){const o=new Float32Array(16),[a,b,c,d,e,f,g,h,i,j,k,l,n,p,q,r]=m,A=a*f-b*e,B=a*g-c*e,C=a*h-d*e,D=b*g-c*f,E=b*h-d*f,F=c*h-d*g,G=i*p-j*n,H=i*q-k*n,I=i*r-l*n,J=j*q-k*p,K=j*r-l*p,L=k*r-l*q,z=1/(A*L-B*K+C*J+D*I-E*H+F*G);o[0]=(f*L-g*K+h*J)*z;o[1]=(c*K-b*L-d*J)*z;o[2]=(p*F-q*E+r*D)*z;o[3]=(k*E-j*F-l*D)*z;o[4]=(g*I-e*L-h*H)*z;o[5]=(a*L-c*I+d*H)*z;o[6]=(q*C-n*F-r*B)*z;o[7]=(i*F-k*C+l*B)*z;o[8]=(e*K-f*I+h*G)*z;o[9]=(b*I-a*K-d*G)*z;o[10]=(n*E-p*C+r*A)*z;o[11]=(j*C-i*E-l*A)*z;o[12]=(f*H-e*J-g*G)*z;o[13]=(a*J-b*H+c*G)*z;o[14]=(p*B-n*D-q*A)*z;o[15]=(i*D-j*B+k*A)*z;return o}};

const GX={gl:null,w:1,h:1,scale:1,calls:0,tris:0,time:0,Q:{shadow:2,dyn:1,msaa:4,bloom:1,grass:1,px:1.7e6},
  GW:96,GH:64, // the light grid
  init(cv){const g=this.gl=cv.getContext('webgl2',{antialias:false,alpha:false,powerPreference:'high-performance',preserveDrawingBuffer:false});this.cv=cv;if(!g)return false;
    this.fub=g.createBuffer();this.fdata=new Float32Array(4*36);g.bindBuffer(g.UNIFORM_BUFFER,this.fub);g.bufferData(g.UNIFORM_BUFFER,this.fdata.byteLength,g.DYNAMIC_DRAW);g.bindBufferBase(g.UNIFORM_BUFFER,0,this.fub);
    g.enable(g.DEPTH_TEST);g.enable(g.CULL_FACE);this.programs();
    this.poses=new PoseBook(g);this.grid=g.createTexture();g.bindTexture(g.TEXTURE_2D,this.grid);g.texStorage2D(g.TEXTURE_2D,1,g.RGBA8,this.GW,this.GH);this.par(g.TEXTURE_2D,g.LINEAR,g.CLAMP_TO_EDGE);this.gridBase=new Float32Array(this.GW*this.GH*4);this.gridNow=new Uint8Array(this.GW*this.GH*4);this.gridAdd=new Float32Array(this.GW*this.GH*3);
    this.empty=g.createVertexArray();this.ubuf=[];this.batches=[];this.shadowMaps();cv.addEventListener('webglcontextlost',e=>{e.preventDefault();this.lost=true;if(this.onlost)this.onlost()});return true},
  par(T,f,w,min){const g=this.gl;g.texParameteri(T,g.TEXTURE_MIN_FILTER,min||f);g.texParameteri(T,g.TEXTURE_MAG_FILTER,f);g.texParameteri(T,g.TEXTURE_WRAP_S,w);g.texParameteri(T,g.TEXTURE_WRAP_T,w)},
  prog(v,f,tf){const g=this.gl,p=g.createProgram(),H='#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;precision highp sampler2DShadow;precision mediump sampler2DArray;\n';for(const[k,s]of[[g.VERTEX_SHADER,v],[g.FRAGMENT_SHADER,f]]){const o=g.createShader(k);g.shaderSource(o,H+s);g.compileShader(o);g.attachShader(p,o);p['s'+k]=o}g.linkProgram(p);p.src=[v,f];return p},
  ready(p){const g=this.gl;if(!g.getProgramParameter(p,g.LINK_STATUS)){const e=g.getShaderInfoLog(p['s'+g.VERTEX_SHADER])+g.getShaderInfoLog(p['s'+g.FRAGMENT_SHADER])+g.getProgramInfoLog(p);throw Error('shader: '+e)}const u={},n=g.getProgramParameter(p,g.ACTIVE_UNIFORMS);for(let i=0;i<n;i++){const a=g.getActiveUniform(p,i).name.replace('[0]','');const l=g.getUniformLocation(p,a);if(l)u[a]=l}const b=g.getUniformBlockIndex(p,'F');if(b!==g.INVALID_INDEX)g.uniformBlockBinding(p,b,0);g.useProgram(p);const T={arr:0,nrm:1,pose:2,grid:3,shS:4,shD:5,s:6,b:7,atl:7};for(const k in T)if(u[k])g.uniform1i(u[k],T[k]);return{p,u}},
  programs(){
    const F=`layout(std140)uniform F{mat4 VP;mat4 SS;mat4 SD;vec4 eye;vec4 sunD;vec4 sunC;vec4 ambU;vec4 ambD;vec4 fog;vec4 tm;vec4 box;vec4 ringA;vec4 ringAc;vec4 ringB;vec4 ringBc;vec4 mode;vec4 camR;vec4 camU;vec4 skyA;vec4 skyB;vec4 extra;};
`;  // tm: time, wind x, wind z, frame lamp strength; box: x0,z0,1/w,1/h of the light grid; mode: building, night, wet, snow
    const LIT=`uniform mediump sampler2DArray arr;uniform mediump sampler2DArray nrm;uniform sampler2D grid;uniform sampler2DShadow shS;uniform sampler2DShadow shD;
vec3 tone(vec3 r){r*=extra.x;r=(r*(2.51*r+.03))/(r*(2.43*r+.59)+.14);return pow(clamp(r,0.,1.),vec3(1./2.2));}
float sunlit(vec3 W,vec3 n){vec3 w=W+n*.07;float s=1.;
#ifndef NOSH
vec3 a=(SS*vec4(w,1.)).xyz*.5+.5;if(a.x>0.&&a.y>0.&&a.x<1.&&a.y<1.&&a.z<1.){a.z-=.0012;
#ifdef SOFT
vec2 t=vec2(.00038);s=.25*(texture(shS,vec3(a.xy+t*vec2(-.8,-.3),a.z))+texture(shS,vec3(a.xy+t*vec2(.3,-.8),a.z))+texture(shS,vec3(a.xy+t*vec2(.8,.3),a.z))+texture(shS,vec3(a.xy+t*vec2(-.3,.8),a.z)));
#else
s=texture(shS,a);
#endif
}vec3 b=(SD*vec4(w,1.)).xyz*.5+.5;if(b.x>0.&&b.y>0.&&b.x<1.&&b.y<1.&&b.z<1.&&extra.y>.5){b.z-=.002;
#ifdef SOFT
vec2 t=vec2(.0006);s=min(s,.5*(texture(shD,vec3(b.xy+t,b.z))+texture(shD,vec3(b.xy-t,b.z))));
#else
s=min(s,texture(shD,b));
#endif
}
#endif
return s;}
vec3 foggy(vec3 c,vec3 W,inout float gl){float d=distance(W,eye.xyz);float f=1.-exp(-pow(d*fog.a,1.6));vec3 v=normalize(W-eye.xyz);f=clamp(f,0.,1.);gl*=1.-f;return mix(c,fog.rgb+sunC.rgb*.10*pow(max(dot(v,sunD.xyz),0.),5.),f);}
vec4 light(vec3 c,vec3 n,vec3 W,float gloss,float ao,float glow,vec3 lamp){vec3 v=normalize(eye.xyz-W);float nd=dot(n,sunD.xyz),s=sunlit(W,n);float df=clamp((nd+.12)/1.12,0.,1.)*s;vec3 amb=mix(ambD.rgb,ambU.rgb,n.y*.5+.5)*ao;
vec3 li=amb+sunC.rgb*df*(.6+.4*ao)+lamp*(.62+.38*n.y)*(.5+.5*ao);vec3 h=normalize(v+sunD.xyz);float sh=mix(8.,90.,gloss),sp=pow(max(dot(n,h),0.),sh)*gloss*gloss*2.2*s;float nv=max(dot(n,v),0.),fr=pow(1.-nv,3.);
vec3 r=c*li+sunC.rgb*sp*mix(vec3(1.),c,.3)+lamp*gloss*pow(max(dot(n,normalize(v+vec3(0.,.8,0.))),0.),16.)*.35+fr*(ambU.rgb*.55+lamp*.2)*(.15+gloss*.5)*ao;r=mix(r,c*extra.z,glow);float gl=glow;r=foggy(r,W,gl);return vec4(tone(r),gl);}
vec3 lampAt(vec3 W,float base){vec2 q=(W.xz-box.xy)*box.zw;return texture(grid,q).rgb*texture(grid,q).rgb*4.*exp(-max(W.y-base-1.2,0.)*.28);}
vec2 face(vec3 o,vec3 n,out vec3 tx,out vec3 ty){vec3 q=abs(n);if(q.y>q.x&&q.y>q.z){tx=vec3(1,0,0);ty=vec3(0,0,1);return o.xz;}if(q.x>q.z){tx=vec3(0,0,1);ty=vec3(0,1,0);return o.zy;}tx=vec3(1,0,0);ty=vec3(0,1,0);return o.xy;}
`;
    const POSE=`uniform highp sampler2D pose;
mat4x3 bone(int b,int f){ivec2 q=ivec2((f>>11)*64+b*3,f&2047);vec4 x=texelFetch(pose,q,0),y=texelFetch(pose,q+ivec2(1,0),0),z=texelFetch(pose,q+ivec2(2,0),0);return mat4x3(x.x,y.x,z.x,x.y,y.y,z.y,x.z,y.z,z.z,x.w,y.w,z.w);}
`;
    const UV=`layout(location=0)in vec3 p;layout(location=1)in vec4 n;layout(location=2)in vec4 c;layout(location=3)in vec4 m;layout(location=4)in vec4 bo;layout(location=5)in vec4 i0;layout(location=6)in vec4 i1;layout(location=7)in vec4 i2;layout(location=8)in vec4 i3;
`+POSE+`mat4x3 sk(){ivec4 b=ivec4(bo*255.+.5);float w=bo.z;int f0=int(i1.y),f1=int(i1.z);mat4x3 a=bone(b.x,f0);if(i1.w>.01)a=a*(1.-i1.w)+bone(b.x,f1)*i1.w;if(w>.01){mat4x3 d=bone(b.y,f0);if(i1.w>.01)d=d*(1.-i1.w)+bone(b.y,f1)*i1.w;a=a*(1.-w)+d*w;}return a;}
vec3 turn(vec3 v){float c=cos(i0.w),s=sin(i0.w);return vec3(v.x*c+v.z*s,v.y,-v.x*s+v.z*c);}
`;
    // layer, gloss, glow, tint share
    this.S={};const S=this.S,mk=(k,v,f)=>S[k]={p:this.prog(v,f)};
    for(const soft of[0,1]){const D=(soft?'#define SOFT\n':''),k=soft?'s':'';
    mk('unit'+k,F+UV+`out vec3 W,N,O,ON,L;out vec4 C,M,I,J;void main(){mat4x3 a=sk();vec3 q=a*vec4(p,1.)*i1.x,w=turn(q)+i0.xyz;W=w;N=turn(mat3(a)*n.xyz);O=p*i1.x;ON=n.xyz;C=vec4(pow(c.rgb,vec3(2.2)),c.a);M=m;I=i2;J=i3;vec2 g=(w.xz-box.xy)*box.zw;vec3 l=textureLod(grid,g,0.).rgb;L=l*l*4.*exp(-max(w.y-i0.y-2.5,0.)*.3);gl_Position=VP*vec4(w,1.);}`.replace('void main',`uniform sampler2D grid;void main`),
      D+F+LIT+`in vec3 W,N,O,ON,L;in vec4 C,M,I,J;out vec4 o;void main(){vec3 tx,ty,n=normalize(N);vec2 u=face(O,ON,tx,ty);float la=floor(M.x*255.+.5);vec4 t=texture(arr,vec3(u*1.5,la));
if(J.z>0.){float z=texture(arr,vec3(u*.6,0.)).a;if(z<J.z)discard;if(z<J.z+.06){o=vec4(mix(vec3(1.,.55,.15),I.rgb,.3),1.);return;}}
vec3 c=C.rgb*mix(vec3(1.),I.rgb,M.w)*t.rgb*2.;float gs=clamp(M.y*(.55+t.a*.9),0.,1.),gl=M.z;c=mix(c,vec3(.42,.72,.95)*(.55+.7*t.a),J.x*.72);gs=mix(gs,.85,J.x*.8);gl*=1.-J.x;
vec3 e=vec3(0.);if(J.y>0.){float f=texture(arr,vec3(u*.5+vec2(0.,-tm.x*.6),0.)).a;e=vec3(1.6,.55,.10)*smoothstep(.35,.8,f)*J.y;}
vec2 b=(texture(nrm,vec3(u*1.5,la)).rg-.5)*1.1;vec3 h=vec3(dFdx(b.x),0.,0.);n=normalize(n+(b.x*normalize(cross(vec3(.01,1.,.0),n)+1e-4)+b.y*vec3(0.,1.,0.))*(1.-gl));
vec4 r=light(c,n,W,gs,C.a,gl*J.w,L);r.rgb+=e;r.a=max(r.a,clamp(e.r*.5,0.,.8));r.rgb=mix(r.rgb,vec3(1.),I.a);o=r;}`);
    mk('prop'+k,F+`layout(location=0)in vec3 p;layout(location=1)in vec4 n;layout(location=2)in vec4 c;layout(location=3)in vec4 m;layout(location=5)in vec4 i0;layout(location=6)in vec4 i1;layout(location=7)in vec4 i2;uniform sampler2D grid;
out vec3 W,N,O,ON,L;out vec4 C,M;void main(){vec3 q=p*i1.xyz;float cy=cos(i0.w),sy=sin(i0.w),cr=cos(i1.w),sr=sin(i1.w);q=vec3(q.x,q.y*cr-q.z*sr,q.y*sr+q.z*cr);vec3 k=n.xyz/max(i1.xyz,vec3(.001));k=vec3(k.x,k.y*cr-k.z*sr,k.y*sr+k.z*cr);vec3 w=vec3(q.x*cy+q.z*sy,q.y,-q.x*sy+q.z*cy)+i0.xyz;float sw=n.w;if(sw>0.){float a=sin(tm.x*1.5+i0.x*.4+i0.z*.3+p.y*.3)+.5*sin(tm.x*3.7+w.x*.9+w.z*.7);w.xz+=tm.yz*a*sw*min(p.y*p.y*.05+p.y*.10,1.2);}
W=w;N=normalize(vec3(k.x*cy+k.z*sy,k.y,-k.x*sy+k.z*cy));O=q;ON=n.xyz;C=vec4(pow(c.rgb,vec3(2.2))*mix(vec3(1.),i2.rgb,m.w),c.a);M=m;vec3 l=textureLod(grid,(w.xz-box.xy)*box.zw,0.).rgb;L=l*l*4.*exp(-max(w.y-i0.y-2.5,0.)*.22);gl_Position=VP*vec4(w,1.);}`,
      D+F+LIT+`in vec3 W,N,O,ON,L;in vec4 C,M;out vec4 o;void main(){vec3 tx,ty,n=normalize(N);if(!gl_FrontFacing)n=-n;vec2 u=face(O,ON,tx,ty);float la=floor(M.x*255.+.5);vec4 t=texture(arr,vec3(u*.42,la));vec3 c=C.rgb*t.rgb*2.;float gs=clamp(M.y*(.5+t.a),0.,1.);vec2 b=(texture(nrm,vec3(u*.42,la)).rg-.5);n=normalize(n+(tx*b.x+ty*b.y)*1.1*(1.-M.z));
float sn=mode.w*smoothstep(.45,.8,n.y+t.a*.25);c=mix(c,vec3(.80,.86,.95)*(.8+.3*t.a),sn);gs=mix(gs,.9,mode.z*smoothstep(.5,1.,n.y)*.6);o=light(c,n,W,gs,C.a,M.z*extra.w,L);}`);
    mk('land'+k,F+`layout(location=0)in vec3 p;layout(location=1)in vec4 n;layout(location=2)in vec4 c;layout(location=3)in vec4 m;out vec3 W,N;out vec4 C,M;void main(){W=p;N=n.xyz;C=vec4(pow(c.rgb,vec3(2.2)),c.a);M=m;gl_Position=VP*vec4(p,1.);}`,
      D+F+LIT+`in vec3 W,N;in vec4 C,M;out vec4 o;uniform vec4 lay;uniform vec4 glo;void main(){vec3 n=normalize(N);vec2 u=W.xz*.22,uc=abs(N.x)>abs(N.z)?W.zy*.16:W.xy*.16;vec4 a=vec4(0.);vec2 b=vec2(0.);float tw=0.,gs=0.;
vec4 w=M;vec4 t0=texture(arr,vec3(u,lay.x)),t1=texture(arr,vec3(u*1.15,lay.y)),t2=w.z>.02?texture(arr,vec3(u*.8,lay.z)):vec4(.5),t3=w.w>.02?texture(arr,vec3(uc,lay.w)):vec4(.5);
vec4 hh=w+vec4(t0.a,t1.a,t2.a,t3.a)*.55*step(.02,w);float mx=max(max(hh.x,hh.y),max(hh.z,hh.w))-.22;hh=max(hh-mx,0.);hh/=hh.x+hh.y+hh.z+hh.w;
a=t0*hh.x+t1*hh.y+t2*hh.z+t3*hh.w;b=(texture(nrm,vec3(u,lay.x)).rg*hh.x+texture(nrm,vec3(u*1.15,lay.y)).rg*hh.y+.5*hh.z+(hh.w>.01?texture(nrm,vec3(uc,lay.w)).rg:vec2(.5))*hh.w)-.5;gs=dot(hh,glo);
vec3 c=C.rgb*a.rgb*2.;c*=.86+.28*texture(arr,vec3(W.xz*.021,0.)).a;n=normalize(n+vec3(b.x,0.,b.y)*1.5);
if(mode.z>0.){float pd=smoothstep(.62,.50,a.a+texture(arr,vec3(W.xz*.05,0.)).a*.6)*mode.z*(hh.y+.25*hh.x);c*=1.-.45*pd;gs=mix(gs,.95,pd);n=normalize(mix(n,vec3(0.,1.,0.),pd*.8));}
vec2 q=(W.xz-box.xy)*box.zw;vec4 gr=texture(grid,q);vec3 L=gr.rgb*gr.rgb*4.;vec4 r=light(c,n,W,gs*(.5+a.a),C.a,0.,L);
if(mode.x>.01&&q.x>0.&&q.y>0.&&q.x<1.&&q.y<1.){float ok=smoothstep(.42,.58,gr.a);float st=step(.5,fract((W.x+W.z)*.7));r.rgb=mix(r.rgb,mix(vec3(.75,.12,.06),vec3(.25,.03,.02),st),(1.-ok)*.42*mode.x);r.rgb+=vec3(.10,.22,.10)*ok*mode.x*.55;}
for(int i=0;i<2;i++){vec4 rg=i==0?ringA:ringB,rc=i==0?ringAc:ringBc;if(rc.a>0.){float d=distance(W.xz,rg.xy);float e=smoothstep(.13,.02,abs(d-rg.z))+.5*smoothstep(.06,.0,abs(d-rg.z+.35));float an=atan(W.z-rg.y,W.x-rg.x);e*=.65+.35*step(.35,fract(an*rg.z*.35+tm.x*.15));r.rgb=mix(r.rgb,rc.rgb,clamp(e+.16*step(d,rg.z)*step(rg.w,d),0.,1.)*rc.a);}}
o=r;}`)}
    mk('dunit',F+UV+`uniform mat4 LM;void main(){mat4x3 a=sk();vec3 w=turn(a*vec4(p,1.)*i1.x)+i0.xyz;gl_Position=i3.z>.3?vec4(2.):LM*vec4(w,1.);}`,`void main(){}`);
    mk('dprop',F+`layout(location=0)in vec3 p;layout(location=5)in vec4 i0;layout(location=6)in vec4 i1;uniform mat4 LM;void main(){vec3 q=p*i1.xyz;float cy=cos(i0.w),sy=sin(i0.w),cr=cos(i1.w),sr=sin(i1.w);q=vec3(q.x,q.y*cr-q.z*sr,q.y*sr+q.z*cr);gl_Position=LM*vec4(vec3(q.x*cy+q.z*sy,q.y,-q.x*sy+q.z*cy)+i0.xyz,1.);}`,`void main(){}`);
    mk('dland',F+`layout(location=0)in vec3 p;uniform mat4 LM;void main(){gl_Position=LM*vec4(p,1.);}`,`void main(){}`);
    mk('water',F+`layout(location=0)in vec3 p;layout(location=1)in float d;out vec3 W;out float D;void main(){W=p+vec3(0.,sin(p.x*.35+tm.x*.9)*.05+sin(p.z*.5-tm.x*.7)*.05,0.);D=d;gl_Position=VP*vec4(W,1.);}`,
      F+LIT+`in vec3 W;in float D;out vec4 o;uniform vec3 deep,shal;uniform float flow;void main(){vec2 u=W.xz*.10;vec2 a=texture(nrm,vec3(u+vec2(tm.x*.018,tm.x*.011+flow*tm.x*.05),0.)).rg-.5,b=texture(nrm,vec3(u*2.3-vec2(tm.x*.021,-flow*tm.x*.07),0.)).rg-.5;vec3 n=normalize(vec3((a.x+b.x)*1.6,1.,(a.y+b.y)*1.6));vec3 v=normalize(eye.xyz-W);float fr=.04+.96*pow(1.-max(dot(n,v),0.),4.);
vec3 c=mix(shal,deep,smoothstep(0.,2.2,D));float s=sunlit(W,vec3(0.,1.,0.));vec3 r=c*(ambU.rgb*.9+sunC.rgb*.35*s);vec3 rf=reflect(-v,n);r=mix(r,mix(skyB.rgb,skyA.rgb,clamp(rf.y*1.4,0.,1.)),fr*.8);r+=sunC.rgb*pow(max(dot(rf,sunD.xyz),0.),120.)*2.5*s;vec3 L=lampAt(W,W.y);r+=L*(.10+.5*pow(max(n.x*.5+n.z*.5+.5,0.),6.));
float f=texture(arr,vec3(W.xz*.16+a*.4,0.)).a;float fo=smoothstep(.55,.0,D+(f-.5)*.7+sin(tm.x*1.1+W.x*.4)*.06);r=mix(r,(ambU.rgb+sunC.rgb*.5*s+L*.4)*.9,fo*.75);float gl=0.;r=foggy(r,W,gl);o=vec4(tone(r),fr*.05);o.a=0.;}`);
    mk('sky',F+`out vec2 u;void main(){vec2 p=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);u=p;gl_Position=vec4(p,1.,1.);}`,F+LIT.replace(/vec3 lampAt[\s\S]*/,'')+`in vec2 u;out vec4 o;uniform vec4 ray;void main(){vec3 f=cross(camU.xyz,camR.xyz);vec3 r=normalize(f+camR.xyz*u.x*ray.x+camU.xyz*u.y*ray.y);float y=max(r.y,0.);vec3 c=mix(skyB.rgb,skyA.rgb,pow(y,.5));float s=max(dot(r,sunD.xyz),0.);c+=sunC.rgb*(smoothstep(.9993,.9997,s)*2.2+pow(s,90.)*.25+pow(s,10.)*.08);vec2 q=r.xz/(r.y+.14);float k=texture(arr,vec3(q*.05+tm.x*.0016,0.)).a*.6+texture(arr,vec3(q*.13-tm.x*.002,0.)).a*.4;float cl=smoothstep(.48,.72,k)*smoothstep(.0,.2,r.y);c=mix(c,skyB.rgb*.8+sunC.rgb*.22,cl*.6);
if(mode.y>.02&&r.y>0.){vec2 z=r.xz/(1.+r.y)*70.;vec2 i=floor(z);float h=fract(sin(dot(i,vec2(12.9898,78.233)))*43758.5453);c+=mode.y*(1.-cl)*step(.965,h)*smoothstep(.42,.0,length(fract(z)-.5))*(.5+.5*sin(tm.x*2.+h*300.))*.9;}
c=mix(c,fog.rgb,smoothstep(.16,.0,r.y));o=vec4(tone(c),smoothstep(.9993,.9997,s)*.5);}`);
    // particles: one call for smoke and sparks alike (the light ones only add)
    mk('part',F+`layout(location=5)in vec4 i0;layout(location=6)in vec4 i1;layout(location=7)in vec4 i2;out vec2 u;out vec4 C;flat out float K;out float ad;void main(){vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1))-.5;float a=i1.x,c=cos(a),s=sin(a);vec2 r=vec2(q.x*c-q.y*s,q.x*s+q.y*c)*i0.w;r.y*=i1.w;vec3 w;if(i1.y>=100.)w=i0.xyz+vec3(r.x,0.,r.y);else w=i0.xyz+camR.xyz*r.x+camU.xyz*r.y;u=q+.5;K=mod(i1.y,100.);ad=i1.z;C=i2;gl_Position=VP*vec4(w,1.);}`,
      F+`uniform sampler2D atl;in vec2 u;in vec4 C;flat in float K;in float ad;out vec4 o;void main(){vec2 q=(vec2(mod(K,4.),floor(K/4.))+clamp(u,.01,.99))*.25;vec4 t=texture(atl,q);float a=t.a*C.a;vec3 c=C.rgb*t.rgb*a;o=vec4(c,a*(1.-ad));}`);
    mk('beam',F+`layout(location=5)in vec4 i0;layout(location=6)in vec4 i1;layout(location=7)in vec4 i2;layout(location=8)in vec4 i3;out vec2 u;out vec4 C;out vec4 X;out float ln;void main(){vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1));vec3 a=i0.xyz,b=i1.xyz,d=b-a;float l=length(d);vec3 s=normalize(cross(d,eye.xyz-mix(a,b,q.x))+1e-5);vec3 w=mix(a,b,q.x)+s*(q.y-.5)*mix(i0.w,i1.w,q.x);u=q;C=i2;X=i3;ln=l;gl_Position=VP*vec4(w,1.);}`,
      F+`uniform mediump sampler2DArray arr;in vec2 u;in vec4 C;in vec4 X;in float ln;out vec4 o;void main(){float e=1.-abs(u.y*2.-1.);float k=X.x;float a;vec3 c=C.rgb;if(k<.5){a=pow(e,1.2)*smoothstep(0.,.12,u.x)*mix(1.,u.x,X.y);c=mix(c,vec3(1.),pow(e,4.)*.7);}else if(k<1.5){float n=texture(arr,vec3(vec2(u.x*ln*.12-tm.x*X.y,u.y*.15),0.)).a;a=pow(e,1.6)*(.75+.5*n);c=mix(c,vec3(1.),smoothstep(.55,.95,e));}else if(k<2.5){float n=texture(arr,vec3(vec2(u.x*ln*.10+X.z,floor(tm.x*24.)*.137),0.)).a-.5;float y=abs(u.y-.5-n*.75*sin(u.x*3.14));a=smoothstep(.13,.0,y)+.35*smoothstep(.4,.0,y);c=mix(c,vec3(1.),smoothstep(.07,.0,y));}else{float n=texture(arr,vec3(vec2(u.x*ln*.10-tm.x*1.6,u.y*.4+X.z),0.)).a;a=pow(e,.7)*smoothstep(.25,.75,n+.25-u.x*.4)*(1.-u.x*.6);c=mix(c,vec3(1.,.95,.7),smoothstep(.5,0.,u.x)*n);}
o=vec4(c*a*C.a,0.);}`);
    mk('mark',F+`layout(location=5)in vec4 i0;layout(location=6)in vec4 i1;layout(location=7)in vec4 i2;out vec2 u;out vec4 C;flat out vec2 K;void main(){vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1))-.5;u=q+.5;C=i2;K=i1.zw;vec3 w=i0.xyz+camR.xyz*q.x*i1.x+camU.xyz*q.y*i1.y;gl_Position=VP*vec4(w,1.);}`,
      F+`in vec2 u;in vec4 C;flat in vec2 K;out vec4 o;void main(){vec2 b=min(u,1.-u);float e=step(.16,b.y)*step(.03,b.x);vec3 c=vec3(.03,.03,.04);if(e>.5){c=u.x<K.x?C.rgb*(.7+.5*u.y):vec3(.16,.05,.05);if(u.x<K.y)c=mix(c,vec3(.55,.8,1.),.75);}o=vec4(c*C.a,C.a);}`);
    const QV=`out vec2 u;void main(){vec2 p=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);u=p*.5+.5;gl_Position=vec4(p,0.,1.);}`;
    mk('down',QV,`in vec2 u;out vec4 o;uniform sampler2D s;uniform vec2 d;void main(){vec3 c=vec3(0.);for(int i=0;i<4;i++){vec4 q=texture(s,u+d*(vec2(float(i&1),float(i>>1))*2.-1.));float l=max(q.r,max(q.g,q.b));c+=q.rgb*max(q.a,smoothstep(.95,1.,l)*.22);}o=vec4(c*.25,1.);}`);
    mk('blur',QV,`in vec2 u;out vec4 o;uniform sampler2D s;uniform vec2 d;void main(){vec3 c=texture(s,u).rgb*.2270;c+=(texture(s,u+d*1.3846).rgb+texture(s,u-d*1.3846).rgb)*.3162;c+=(texture(s,u+d*3.2308).rgb+texture(s,u-d*3.2308).rgb)*.0703;o=vec4(c,1.);}`);
    mk('post',QV,`in vec2 u;out vec4 o;uniform sampler2D s,b;uniform vec4 fx;uniform vec4 hue;void main(){vec3 c=texture(s,u).rgb;c+=texture(b,u).rgb*fx.x;vec2 q=u-.5;float d=dot(q,q);c*=1.-d*fx.y;float l=dot(c,vec3(.3,.59,.11));c=mix(vec3(l),c,fx.z);c=mix(c,hue.rgb,hue.a*(.25+2.*d));o=vec4(c*fx.w,1.);}`)},
  link(){for(const k in this.S)if(this.S[k].p&&!this.S[k].u){const r=this.ready(this.S[k].p);this.S[k]=r}},
  shadowMaps(){const g=this.gl,mk=s=>{const t=g.createTexture();g.bindTexture(g.TEXTURE_2D,t);g.texStorage2D(g.TEXTURE_2D,1,g.DEPTH_COMPONENT24,s,s);this.par(g.TEXTURE_2D,g.LINEAR,g.CLAMP_TO_EDGE);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_COMPARE_MODE,g.COMPARE_REF_TO_TEXTURE);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_COMPARE_FUNC,g.LEQUAL);const f=g.createFramebuffer();g.bindFramebuffer(g.FRAMEBUFFER,f);g.framebufferTexture2D(g.FRAMEBUFFER,g.DEPTH_ATTACHMENT,g.TEXTURE_2D,t,0);return{t,f,s}};for(const o of[this.smS,this.smD])if(o){g.deleteTexture(o.t);g.deleteFramebuffer(o.f)}this.smS=mk(this.Q.shadow>1?2048:1024);this.smD=mk(this.Q.shadow>1?1024:512);this.dirty=true},
  quality(q){Object.assign(this.Q,q);this.shadowMaps();this.w=0;this.size()},
  size(){const d=Math.min(devicePixelRatio||1,2.5);let w=innerWidth*d*this.scale,h=innerHeight*d*this.scale;const px=w*h,top=this.Q.px*this.scale*this.scale;if(px>top){const k=Math.sqrt(top/px);w*=k;h*=k}w=Math.max(64,w|0);h=Math.max(64,h|0);if(w===this.w&&h===this.h)return;this.w=this.cv.width=w;this.h=this.cv.height=h;this.targets()},
  targets(){const g=this.gl,w=this.w,h=this.h,tex=(w,h)=>{const t=g.createTexture();g.bindTexture(g.TEXTURE_2D,t);g.texStorage2D(g.TEXTURE_2D,1,g.RGBA8,w,h);this.par(g.TEXTURE_2D,g.LINEAR,g.CLAMP_TO_EDGE);const f=g.createFramebuffer();g.bindFramebuffer(g.FRAMEBUFFER,f);g.framebufferTexture2D(g.FRAMEBUFFER,g.COLOR_ATTACHMENT0,g.TEXTURE_2D,t,0);return{t,f,w,h}};for(const o of[this.A,this.B,this.D])if(o){g.deleteTexture(o.t);g.deleteFramebuffer(o.f)}if(this.ms){g.deleteFramebuffer(this.ms);g.deleteRenderbuffer(this.mc);g.deleteRenderbuffer(this.md)}
    this.A=tex(w,h);this.B=tex(Math.max(8,w>>2),Math.max(8,h>>2));this.D=tex(Math.max(8,w>>2),Math.max(8,h>>2));const n=Math.min(this.Q.msaa,g.getParameter(g.MAX_SAMPLES));this.ms=g.createFramebuffer();g.bindFramebuffer(g.FRAMEBUFFER,this.ms);this.mc=g.createRenderbuffer();g.bindRenderbuffer(g.RENDERBUFFER,this.mc);n>1?g.renderbufferStorageMultisample(g.RENDERBUFFER,n,g.RGBA8,w,h):g.renderbufferStorage(g.RENDERBUFFER,g.RGBA8,w,h);g.framebufferRenderbuffer(g.FRAMEBUFFER,g.COLOR_ATTACHMENT0,g.RENDERBUFFER,this.mc);this.md=g.createRenderbuffer();g.bindRenderbuffer(g.RENDERBUFFER,this.md);n>1?g.renderbufferStorageMultisample(g.RENDERBUFFER,n,g.DEPTH_COMPONENT24,w,h):g.renderbufferStorage(g.RENDERBUFFER,g.DEPTH_COMPONENT24,w,h);g.framebufferRenderbuffer(g.FRAMEBUFFER,g.DEPTH_ATTACHMENT,g.RENDERBUFFER,this.md)},

  // ---- meshes. {v:ArrayBuffer of 28 byte corners, i:Uint16/32Array}
  STRIDE:28,
  mesh(d){const g=this.gl,v=g.createBuffer(),e=g.createBuffer();g.bindVertexArray(null);g.bindBuffer(g.ARRAY_BUFFER,v);g.bufferData(g.ARRAY_BUFFER,d.v,g.STATIC_DRAW);g.bindBuffer(g.ELEMENT_ARRAY_BUFFER,e);g.bufferData(g.ELEMENT_ARRAY_BUFFER,d.i,g.STATIC_DRAW);return{v,e,n:d.i.length,t:d.i instanceof Uint32Array?g.UNSIGNED_INT:g.UNSIGNED_SHORT,r:d.r,top:d.top,vao:null,ib:null}},
  drop(m){const g=this.gl;if(!m)return;g.deleteBuffer(m.v);g.deleteBuffer(m.e);if(m.vao)g.deleteVertexArray(m.vao);if(m.ib)g.deleteBuffer(m.ib)},
  base(m){const g=this.gl,S=this.STRIDE;g.bindBuffer(g.ARRAY_BUFFER,m.v);g.enableVertexAttribArray(0);g.vertexAttribPointer(0,3,g.FLOAT,false,S,0);g.enableVertexAttribArray(1);g.vertexAttribPointer(1,4,g.BYTE,true,S,12);g.enableVertexAttribArray(2);g.vertexAttribPointer(2,4,g.UNSIGNED_BYTE,true,S,16);g.enableVertexAttribArray(3);g.vertexAttribPointer(3,4,g.UNSIGNED_BYTE,true,S,20);g.enableVertexAttribArray(4);g.vertexAttribPointer(4,4,g.UNSIGNED_BYTE,true,S,24);g.bindBuffer(g.ELEMENT_ARRAY_BUFFER,m.e)},
  inst(b,n,off=0){const g=this.gl;g.bindBuffer(g.ARRAY_BUFFER,b);for(let i=0;i<n;i++){g.enableVertexAttribArray(5+i);g.vertexAttribPointer(5+i,4,g.FLOAT,false,n*16,off+i*16);g.vertexAttribDivisor(5+i,1)}},
  /** Things that stand still: a mesh and where it stands, twelve numbers each (x y z turn, sx sy sz roll, r g b _). */
  still(m,list){const g=this.gl,a=list instanceof Float32Array?list:new Float32Array(list);m.vao=g.createVertexArray();m.ib=g.createBuffer();g.bindVertexArray(m.vao);this.base(m);g.bindBuffer(g.ARRAY_BUFFER,m.ib);g.bufferData(g.ARRAY_BUFFER,a,g.STATIC_DRAW);this.inst(m.ib,3);g.bindVertexArray(null);m.count=a.length/12;return m},
  /** Things that move: sixteen numbers each, written every frame. */
  crowd(m,cap=16,k=4){const g=this.gl;m.cap=cap;m.k=k;m.a=new Float32Array(cap*k*4);m.ib=g.createBuffer();m.vao=g.createVertexArray();g.bindVertexArray(m.vao);if(m.v)this.base(m);g.bindBuffer(g.ARRAY_BUFFER,m.ib);g.bufferData(g.ARRAY_BUFFER,m.a.byteLength,g.DYNAMIC_DRAW);this.inst(m.ib,k);g.bindVertexArray(null);m.count=0;return m},
  room(m,n){if(n<=m.cap)return;const g=this.gl,a=m.a;while(m.cap<n)m.cap*=2;m.a=new Float32Array(m.cap*m.k*4);m.a.set(a);g.bindBuffer(g.ARRAY_BUFFER,m.ib);g.bufferData(g.ARRAY_BUFFER,m.a.byteLength,g.DYNAMIC_DRAW)},
  send(m){const g=this.gl;if(!m.count)return;g.bindBuffer(g.ARRAY_BUFFER,m.ib);g.bufferSubData(g.ARRAY_BUFFER,0,m.a,0,m.count*m.k*4)},
  drawM(m,n=m.count){if(!n)return;const g=this.gl;g.bindVertexArray(m.vao);g.drawElementsInstanced(g.TRIANGLES,m.n,m.t,0,n);this.calls++;this.tris+=m.n/3*n},

  // ---- a frame
  /** cam {eye,at,fov,near,far}; env {sunD,sunC,ambU,ambD,fog,wind,night,wet,snow,skyA,skyB,exp,bounds} */
  frame(cam,env,time){const g=this.gl,f=this.fdata,as=this.w/this.h;this.cam=cam;this.time=time;let fov=cam.fov;const V=M4.look(cam.eye,cam.at),P=M4.persp(fov,as,cam.near||.3,cam.far||260);this.VP=M4.mul(P,V);this.ivp=null;this.camR=[V[0],V[4],V[8]];this.camU=[V[1],V[5],V[9]];this.ray=[Math.tan(fov/2)*as,Math.tan(fov/2)];
    f.set(this.VP,0);if(this.SS)f.set(this.SS,16);if(this.SD)f.set(this.SD,32);let o=48;const p4=(a,b,c,d)=>{f[o++]=a;f[o++]=b;f[o++]=c;f[o++]=d},v3=(a,w=0)=>p4(a[0],a[1],a[2],w);
    v3(cam.eye);v3(env.sunD);v3(env.sunC);v3(env.ambU);v3(env.ambD);v3(env.fog,env.fog[3]);p4(time,env.wind[0],env.wind[1],1);const b=env.bounds;p4(b[0],b[1],1/(b[2]-b[0]),1/(b[3]-b[1]));
    const R=this.rings||[];for(let i=0;i<2;i++){const r=R[i];if(r){p4(r.x,r.z,r.r,r.min||0);p4(...r.c,r.a??.9)}else{p4(0,0,0,0);p4(0,0,0,0)}}
    p4(env.build||0,env.night||0,env.wet||0,env.snow||0);v3(this.camR);v3(this.camU);v3(env.skyA);v3(env.skyB);p4(env.exp||1,this.Q.dyn?1:0,1.9,env.lamp??1);
    g.bindBuffer(g.UNIFORM_BUFFER,this.fub);g.bufferSubData(g.UNIFORM_BUFFER,0,f);this.calls=0;this.tris=0},
  /** The sun's own view of a round piece of ground. */
  sunView(D,c,r,size){const e=[c[0]+D[0]*120,c[1]+D[1]*120,c[2]+D[2]*120],V=M4.look(e,c);const t=2*r/size;V[12]=Math.round(V[12]/t)*t;V[13]=Math.round(V[13]/t)*t;return M4.mul(M4.ortho(-r,r,-r,r,20,220),V)},
  shadowStatic(env,r,draw){const g=this.gl,m=this.smS;this.SS=this.sunView(env.sunD,[0,0,0],r,m.s);g.bindFramebuffer(g.FRAMEBUFFER,m.f);g.viewport(0,0,m.s,m.s);g.clear(g.DEPTH_BUFFER_BIT);g.enable(g.POLYGON_OFFSET_FILL);g.polygonOffset(1.6,3);g.disable(g.CULL_FACE);draw(this.SS);g.enable(g.CULL_FACE);g.disable(g.POLYGON_OFFSET_FILL);this.dirty=false},
  shadowDyn(env,at,r,draw){const g=this.gl,m=this.smD;this.SD=this.sunView(env.sunD,at,r,m.s);g.bindFramebuffer(g.FRAMEBUFFER,m.f);g.viewport(0,0,m.s,m.s);g.clear(g.DEPTH_BUFFER_BIT);g.enable(g.POLYGON_OFFSET_FILL);g.polygonOffset(1.6,3);draw(this.SD);g.disable(g.POLYGON_OFFSET_FILL)},
  use(k){const s=this.S[k];this.gl.useProgram(s.p);return s.u},
  units(){const g=this.gl;g.activeTexture(g.TEXTURE2);g.bindTexture(g.TEXTURE_2D,this.poses.t)},
  open(){const g=this.gl,T=(i,k,t)=>{g.activeTexture(g.TEXTURE0+i);g.bindTexture(k,t)};T(0,g.TEXTURE_2D_ARRAY,TEX.arr);T(1,g.TEXTURE_2D_ARRAY,TEX.nrm);T(2,g.TEXTURE_2D,this.poses.t);T(3,g.TEXTURE_2D,this.grid);T(4,g.TEXTURE_2D,this.smS.t);T(5,g.TEXTURE_2D,this.smD.t);T(7,g.TEXTURE_2D,TEX.atl);g.bindFramebuffer(g.FRAMEBUFFER,this.ms);g.viewport(0,0,this.w,this.h);g.depthMask(true);g.clearColor(...(this.back||[0,0,0]),0);g.clear(g.COLOR_BUFFER_BIT|g.DEPTH_BUFFER_BIT)},
  sky(){const g=this.gl,u=this.use('sky');g.uniform4f(u.ray,this.ray[0],this.ray[1],0,0);g.depthFunc(g.LEQUAL);g.depthMask(false);g.bindVertexArray(this.empty);g.drawArrays(g.TRIANGLES,0,3);g.depthMask(true);g.depthFunc(g.LESS);this.calls++},
  sprites(k,m,n){if(!n)return;const g=this.gl;this.use(k);g.bindVertexArray(m.vao);g.drawArraysInstanced(g.TRIANGLE_STRIP,0,4,n);this.calls++},
  close(fx){const g=this.gl,w=this.w,h=this.h;g.bindFramebuffer(g.READ_FRAMEBUFFER,this.ms);g.bindFramebuffer(g.DRAW_FRAMEBUFFER,this.A.f);g.blitFramebuffer(0,0,w,h,0,0,w,h,g.COLOR_BUFFER_BIT,g.NEAREST);g.invalidateFramebuffer(g.READ_FRAMEBUFFER,[g.COLOR_ATTACHMENT0,g.DEPTH_ATTACHMENT]);g.disable(g.DEPTH_TEST);g.disable(g.BLEND);g.bindVertexArray(this.empty);
    const tx=(i,t)=>{g.activeTexture(g.TEXTURE0+i);g.bindTexture(g.TEXTURE_2D,t)},go=(o,u,t,x,y)=>{g.bindFramebuffer(g.FRAMEBUFFER,o?o.f:null);g.viewport(0,0,o?o.w:w,o?o.h:h);tx(6,t);if(u.d)g.uniform2f(u.d,x,y);g.drawArrays(g.TRIANGLES,0,3)};
    if(this.Q.bloom){go(this.B,this.use('down'),this.A.t,1/w,1/h);const u=this.use('blur');for(let i=0;i<2;i++){go(this.D,u,this.B.t,(1+i)/this.B.w,0);go(this.B,u,this.D.t,0,(1+i)/this.B.h)}}
    const u=this.use('post');g.uniform4f(u.fx,this.Q.bloom?fx.bloom??.9:0,fx.vig??.55,fx.sat??1.0,fx.lum??1);const q=fx.hue||[0,0,0,0];g.uniform4f(u.hue,q[0],q[1],q[2],q[3]);tx(7,this.B.t);go(null,u,this.A.t);g.enable(g.DEPTH_TEST)},

  // ---- the light grid: lamps are laid in once, flashes are added each frame
  gridAt(x,z){const b=this.bounds;return[(x-b[0])/(b[2]-b[0])*this.GW,(z-b[1])/(b[3]-b[1])*this.GH]},
  splat(A,st,x,z,r,c,k=1){const b=this.bounds,sx=this.GW/(b[2]-b[0]),sz=this.GH/(b[3]-b[1]),cx=(x-b[0])*sx-.5,cz=(z-b[1])*sz-.5,rx=r*sx,rz=r*sz;const x0=Math.max(0,Math.ceil(cx-rx)),x1=Math.min(this.GW-1,Math.floor(cx+rx)),z0=Math.max(0,Math.ceil(cz-rz)),z1=Math.min(this.GH-1,Math.floor(cz+rz));for(let j=z0;j<=z1;j++)for(let i=x0;i<=x1;i++){const dx=(i-cx)/rx,dz=(j-cz)/rz;let f=1-dx*dx-dz*dz;if(f<=0)continue;f=f*f*k;const o=(j*this.GW+i)*st;A[o]+=c[0]*f;A[o+1]+=c[1]*f;A[o+2]+=c[2]*f}},
  flash(x,z,r,c,k=1){this.splat(this.gridAdd,3,x,z,r,c,k);this.lit=true},
  gridSend(lamp=1){const a=this.gridBase,b=this.gridAdd,o=this.gridNow,n=this.GW*this.GH;if(!this.lit&&!this.wasLit&&this.lampWas===lamp&&!this.gridDirty)return;for(let i=0;i<n;i++){const p=i*4,q=i*3;for(let k=0;k<3;k++){const v=a[p+k]*lamp+b[q+k];o[p+k]=v<=0?0:Math.min(255,Math.sqrt(v*.25)*255)}o[p+3]=a[p+3]}if(this.lit)b.fill(0);this.wasLit=this.lit;this.lit=false;this.lampWas=lamp;this.gridDirty=false;const g=this.gl;g.activeTexture(g.TEXTURE3);g.bindTexture(g.TEXTURE_2D,this.grid);g.texSubImage2D(g.TEXTURE_2D,0,0,0,this.GW,this.GH,g.RGBA,g.UNSIGNED_BYTE,o)},

  // ---- from the world to the page and back
  spot(x,y,z){const m=this.VP,w=m[3]*x+m[7]*y+m[11]*z+m[15];if(w<.05)return null;return[((m[0]*x+m[4]*y+m[8]*z+m[12])/w*.5+.5)*innerWidth,(.5-(m[1]*x+m[5]*y+m[9]*z+m[13])/w*.5)*innerHeight,w]},
  rayAt(px,py){if(!this.ivp)this.ivp=M4.inv(this.VP);const m=this.ivp,x=px/innerWidth*2-1,y=1-py/innerHeight*2,at=z=>{const w=m[3]*x+m[7]*y+m[11]*z+m[15];return[(m[0]*x+m[4]*y+m[8]*z+m[12])/w,(m[1]*x+m[5]*y+m[9]*z+m[13])/w,(m[2]*x+m[6]*y+m[10]*z+m[14])/w]};const a=at(-1),b=at(1),d=[b[0]-a[0],b[1]-a[1],b[2]-a[2]],l=Math.hypot(...d);return{o:a,d:d.map(v=>v/l)}}};

/** The picture of poses: a row is a frame, three numbers by four a bone. Columns of 64 stand side by side, 2048 rows each. */
class PoseBook{constructor(g){this.g=g;this.cols=8;this.w=this.cols*64;this.h=2048;this.t=g.createTexture();g.bindTexture(g.TEXTURE_2D,this.t);g.texStorage2D(g.TEXTURE_2D,1,g.RGBA32F,this.w,this.h);GX.par(g.TEXTURE_2D,g.NEAREST,g.CLAMP_TO_EDGE);this.at=0;this.m=new Map()}
  /** [rows] frames of 16 bones (192 numbers each); answers the first row. */
  add(a,rows){if((this.at&2047)+rows>2048)this.at=((this.at>>11)+1)<<11;const at=this.at;if((at>>11)>=this.cols)throw Error('poses full');const g=this.g;g.activeTexture(g.TEXTURE2);g.bindTexture(g.TEXTURE_2D,this.t);g.texSubImage2D(g.TEXTURE_2D,0,(at>>11)*64,at&2047,48,rows,g.RGBA,g.FLOAT,a);this.at+=rows;return at}};
