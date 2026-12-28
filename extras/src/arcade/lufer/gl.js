/* Lüfer: the small renderer. Softly lit 3D scenery (vertex coloured meshes, eight lamps, one torch, fog, caustics, one still shadow map)
   and pixel sprites standing in it; a quarter size blur gives the glow of lamps and the shallow focus. WebGL 2. */
const TR=(navigator.language||"").startsWith("tr"),t=(en,tr)=>TR?tr:en;
const V3={sub:(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]],cross:(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],dot:(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],norm:a=>{const l=Math.hypot(a[0],a[1],a[2])||1;return[a[0]/l,a[1]/l,a[2]/l]}};
const M4={mul(a,b){const o=new Float32Array(16);for(let i=0;i<4;i++)for(let j=0;j<4;j++){let s=0;for(let k=0;k<4;k++)s+=a[k*4+j]*b[i*4+k];o[i*4+j]=s}return o},
  persp(f,asp,n,r){const t=1/Math.tan(f/2),o=new Float32Array(16);o[0]=t/asp;o[5]=t;o[10]=(r+n)/(n-r);o[11]=-1;o[14]=2*r*n/(n-r);return o},
  ortho(w,h,n,r){const o=new Float32Array(16);o[0]=1/w;o[5]=1/h;o[10]=2/(n-r);o[14]=(r+n)/(n-r);o[15]=1;return o},
  look(e,c,u){const z=V3.norm(V3.sub(e,c)),x=V3.norm(V3.cross(u,z)),y=V3.cross(z,x);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,-V3.dot(x,e),-V3.dot(y,e),-V3.dot(z,e),1])}};
const hex=h=>[(h>>16&255)/255,(h>>8&255)/255,(h&255)/255];
const mixc=(a,b,k)=>[a[0]+(b[0]-a[0])*k,a[1]+(b[1]-a[1])*k,a[2]+(b[2]-a[2])*k];

/* mesh builder: position 3, normal 3, colour 3, matter 1.  matter 0 stone 1 smooth 2 shining 4 water 5 planks 6 flags 7 roof tiles 10+f sea rock with fade f */
class Mesh{constructor(){this.v=[];this.i=[];this.T=null;this.box=[1e9,-1e9]}
  at(x,y,z,ry=0,s=1,rz=0){this.T=[x,y,z,Math.cos(ry),Math.sin(ry),s,Math.cos(rz),Math.sin(rz)];return this}
  off(){this.T=null;return this}
  vert(x,y,z,nx,ny,nz,c,m){const t=this.T;if(t){let a,b;x*=t[5];y*=t[5];z*=t[5];a=x*t[6]-y*t[7];b=x*t[7]+y*t[6];x=a;y=b;a=nx*t[6]-ny*t[7];b=nx*t[7]+ny*t[6];nx=a;ny=b;a=x*t[3]+z*t[4];b=-x*t[4]+z*t[3];x=a+t[0];z=b+t[2];y+=t[1];a=nx*t[3]+nz*t[4];b=-nx*t[4]+nz*t[3];nx=a;nz=b}
    this.v.push(x,y,z,nx,ny,nz,c[0],c[1],c[2],m);return this.v.length/10-1}
  quad(a,b,c,d,col,m=0,col2){const n=V3.norm(V3.cross(V3.sub(b,a),V3.sub(d,a)));const e=col2||col,i=this.vert(...a,...n,col,m);this.vert(...b,...n,col,m);this.vert(...c,...n,e,m);this.vert(...d,...n,e,m);this.i.push(i,i+1,i+2,i,i+2,i+3)}
  tri(a,b,c,col,m=0){const n=V3.norm(V3.cross(V3.sub(b,a),V3.sub(c,a))),i=this.vert(...a,...n,col,m);this.vert(...b,...n,col,m);this.vert(...c,...n,col,m);this.i.push(i,i+1,i+2)}
  /* a box from its middle foot: x,z the middle, y the foot; the colours fall off a little toward the foot, as light in a room does */
  bx(x,y,z,w,h,d,c,m=0,ao=.82,top){const a=x-w/2,b=x+w/2,e=z-d/2,f=z+d/2,t=y+h,k=[c[0]*ao,c[1]*ao,c[2]*ao],u=top||c;
    this.quad([a,y,f],[b,y,f],[b,t,f],[a,t,f],k,m,c);this.quad([b,y,e],[a,y,e],[a,t,e],[b,t,e],k,m,c);this.quad([b,y,f],[b,y,e],[b,t,e],[b,t,f],k,m,c);this.quad([a,y,e],[a,y,f],[a,t,f],[a,t,e],k,m,c);this.quad([a,t,f],[b,t,f],[b,t,e],[a,t,e],u,m);this.quad([a,y,e],[b,y,e],[b,y,f],[a,y,f],k,m)}
  cy(x,y,z,r,h,c,m=0,n=10,r2=r,cap=1){const b=[];for(let i=0;i<=n;i++){const a=i/n*6.2832,s=Math.sin(a),k=Math.cos(a),sl=(r-r2)/h;b.push(this.vert(x+k*r,y,z+s*r,k,sl,s,[c[0]*.82,c[1]*.82,c[2]*.82],m),this.vert(x+k*r2,y+h,z+s*r2,k,sl,s,c,m))}
    for(let i=0;i<n;i++){const j=i*2;this.i.push(b[j],b[j+1],b[j+3],b[j],b[j+3],b[j+2])}
    if(cap&&r2>.001){const o=this.vert(x,y+h,z,0,1,0,c,m),q=[];for(let i=0;i<=n;i++){const a=i/n*6.2832;q.push(this.vert(x+Math.cos(a)*r2,y+h,z+Math.sin(a)*r2,0,1,0,c,m))}for(let i=0;i<n;i++)this.i.push(o,q[i+1],q[i])}}
  /* a turned shape: list of [radius,height] */
  lathe(x,y,z,p,c,m=1,n=12){let l=null;for(let k=0;k<p.length;k++){const q=[],[r,h]=p[k],a=p[Math.max(0,k-1)],b=p[Math.min(p.length-1,k+1)],dr=b[0]-a[0],dh=b[1]-a[1],q1=Math.hypot(dr,dh)||1;for(let i=0;i<=n;i++){const t=i/n*6.2832,s=Math.sin(t),o=Math.cos(t);q.push(this.vert(x+o*r,y+h,z+s*r,o*dh/q1,-dr/q1,s*dh/q1,c,m))}if(l)for(let i=0;i<n;i++)this.i.push(l[i],q[i],q[i+1],l[i],q[i+1],l[i+1]);l=q}}
  ball(x,y,z,rx,ry,rz,c,m=0,n=9,rough=0,seed=1,f=1){const q=[];for(let j=0;j<=n;j++){const v=j/n*Math.PI*f,r=[];for(let i=0;i<=n*2-2;i++){const u=i/(n*2-2)*6.2832,sx=Math.sin(v)*Math.cos(u),sy=Math.cos(v),sz=Math.sin(v)*Math.sin(u);const k=rough?1+rough*(Math.sin(sx*4.1+seed)*Math.cos(sy*3.7+seed*2)+.6*Math.sin(sz*6.3+seed*3+sx*5)):1;const d=.72+.28*(sy*.5+.5);r.push(this.vert(x+sx*rx*k,y+sy*ry*k,z+sz*rz*k,sx,sy,sz,[c[0]*d,c[1]*d,c[2]*d],m))}q.push(r)}
    for(let j=0;j<n;j++)for(let i=0;i<n*2-2;i++)this.i.push(q[j][i],q[j+1][i+1],q[j+1][i],q[j][i],q[j][i+1],q[j+1][i+1])}
  beam(a,b,w,c,m=0,h=w){const d=V3.norm(V3.sub(b,a));let s=V3.cross(d,[0,1,0]);if(Math.hypot(...s)<.01)s=[1,0,0];s=V3.norm(s);const u=V3.cross(s,d),P=(o,i,j)=>[o[0]+s[0]*i*w/2+u[0]*j*h/2,o[1]+s[1]*i*w/2+u[1]*j*h/2,o[2]+s[2]*i*w/2+u[2]*j*h/2];
    const k=[[-1,-1],[1,-1],[1,1],[-1,1]];for(let i=0;i<4;i++){const p=k[i],q=k[(i+1)%4];this.quad(P(a,...p),P(a,...q),P(b,...q),P(b,...p),c,m)}this.quad(P(b,-1,-1),P(b,1,-1),P(b,1,1),P(b,-1,1),c,m);this.quad(P(a,1,-1),P(a,-1,-1),P(a,-1,1),P(a,1,1),c,m)}
}

const G=(()=>{let gl,cv,W=0,H=0,FW=0,FH=0,scale=1,ms=0;const pr={};let fbM,rbC,rbD,fbS,txS,fbB=[],txB=[],shF,shT,shM,empty;let env,cam,VP,ok=false;
const NOISE=`
float h21(vec2 p){p=fract(p*vec2(.1031,.1030));p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x);}
float vn(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h21(i),h21(i+vec2(1,0)),f.x),mix(h21(i+vec2(0,1)),h21(i+vec2(1,1)),f.x),f.y);}`;
const COMMON=`precision highp float;precision highp int;
uniform mat4 VP;uniform vec3 eye;uniform float T;uniform int sea,NL;uniform vec3 W0,W1,W2;uniform float depthK,fogD,planeD;uniform vec3 ambU,ambD,sunC,sunD;uniform vec4 L[8];uniform vec3 LC[8];uniform vec4 spot;uniform vec3 spotD,spotC;
vec3 wcol(float y){if(sea==1){float d=clamp(-y*depthK,0.,1.);return mix(mix(W0,W1,smoothstep(0.,.55,d)),W2,smoothstep(.4,1.,d));}return W1;}
vec3 lamps(vec3 p,vec3 n,float wrap){vec3 s=vec3(0);for(int i=0;i<8;i++){if(i>=NL)break;vec3 d=L[i].xyz-p;float r=length(d);float a=clamp(1.-r/L[i].w,0.,1.);if(a>0.)s+=LC[i]*a*a*(wrap+(1.-wrap)*max(dot(n,d/max(r,.01)),0.));}
 if(spot.w>0.){vec3 d=p-spot.xyz;float r=length(d);float c=dot(d/max(r,.01),spotD);float a=smoothstep(.72,.95,c)*clamp(1.-r/spot.w,0.,1.);s+=spotC*a*(wrap+(1.-wrap)*max(dot(n,normalize(-d+vec3(0,0,3.))),0.));float b=clamp(1.-r/2.6,0.,1.);s+=spotC*b*b*.35;}return s;}`;
const WV=`#version 300 es
${COMMON}
layout(location=0)in vec3 p;layout(location=1)in vec3 n;layout(location=2)in vec4 c;uniform vec3 off;out vec3 vP,vN,vC,vL;out float vM;
void main(){vP=p+off;vN=n;vC=c.rgb;vM=c.a;if(abs(vM-4.)<.1){vP.y+=(sin(vP.x*.55+T*1.1)+sin(vP.z*.8-T*.9+vP.x*.2))*.07*(sea==1?1.4:1.);}
 vL=vec3(0);gl_Position=VP*vec4(vP,1.);}`;
const WF=`#version 300 es
${COMMON}
${NOISE}
uniform highp sampler2DShadow SH;uniform mat4 SM;uniform int shOn;in vec3 vP,vN,vC,vL;in float vM;out vec4 o;
void main(){vec3 N=normalize(vN);float fade=0.;int m=int(vM+.05);if(vM>9.5){fade=clamp(vM-10.,0.,1.);m=0;}
 vec3 a=abs(N),base=vC;vec2 uv=a.y>.62?vP.xz:(a.x>a.z?vP.zy:vP.xy);const float PX=22.;vec2 q=floor(uv*PX)/PX;vec3 col=base;float em=0.;
 if(m==0){float g=vn(q*1.3)*.45+vn(q*4.7)*.35+h21(floor(uv*PX))*.2;col*=.62+.74*g;float cr=vn(q*2.1+7.);col*=1.-.28*smoothstep(.05,.0,abs(cr-.5));}
 else if(m==5){vec2 u=a.y>.62?uv.yx:uv.yx;u=a.y>.62?vec2(vP.z,vP.x):(a.x>a.z?vec2(vP.y,vP.z):vec2(vP.y,vP.x));float r=u.x*3.2;float id=floor(r);float gx=vn(vec2(id*7.3+floor(u.x*PX)/PX*9.,floor((u.y+id*1.7)*PX)/PX*1.1));float end=step(.965,fract(u.y*.4+h21(vec2(id,3.))));col*=.74+.34*gx+.16*h21(vec2(id,1.));col*=1.-.45*max(smoothstep(.1,.0,fract(r)),end);}
 else if(m==6){vec2 u=uv*1.35;u.x+=.5*mod(floor(u.y),2.);vec2 f=fract(u);float e=min(min(f.x,1.-f.x),min(f.y,1.-f.y));col*=.72+.3*vn(q*5.)+.22*h21(floor(u));col*=1.-.42*smoothstep(.07,.02,e);}
 else if(m==7){vec2 u=uv*vec2(3.,2.6);u.x+=.5*mod(floor(u.y),2.);vec2 f=fract(u);col*=.62+.42*f.y+.2*h21(floor(u));col*=1.-.35*smoothstep(.16,.0,min(f.x,1.-f.x));}
 else if(m==2){em=1.;}
 float sh=1.;if(shOn==1){vec4 s=SM*vec4(vP+N*.05,1.);vec3 k=s.xyz*.5+.5;if(k.x>0.&&k.x<1.&&k.y>0.&&k.y<1.&&k.z<1.){sh=0.;for(int i=0;i<4;i++)sh+=texture(SH,vec3(k.xy+(vec2(i&1,i>>1)-.5)/1024.*1.6,k.z-.0015));sh*=.25;}}
 vec3 V=normalize(eye-vP);vec3 light=mix(ambD,ambU,N.y*.5+.5);float at=1.;
 if(sea==1){at=exp(vP.y*depthK*3.1);vec2 cu=vP.xz*.55+vec2(vP.y*.35,0.);float k1=vn(cu*2.+T*.35),k2=vn(cu*2.3-T*.3+5.);float ca=pow(1.-abs(k1-k2),9.);light+=sunC*at*(max(dot(N,sunD),0.)*(.55+1.5*ca)+.1*ca);}
 else light+=sunC*max(dot(N,sunD),0.)*sh;
 light+=lamps(vP,N,.32);
 if(m==4){vec2 w=vP.xz;float r1=vn(w*vec2(.7,1.6)+vec2(T*.25,T*.4)),r2=vn(w*vec2(1.7,3.8)-vec2(T*.3,T*.5));vec3 wn=normalize(vec3((r1-.5)*.7,1.,(r2-.5)*.9));
  if(sea==1){float g=pow(1.-abs(r1-r2),14.);vec3 c=mix(W0*.75,W0+vec3(.35),g*.7+.1);float f=1.-exp(-max(length(eye-vP)-planeD,0.)*fogD*.45);o=vec4(mix(c,W0*1.05,f),.92);return;}
  float fr=pow(1.-max(dot(V,wn),0.),3.);vec3 c=mix(base,W0,clamp(fr*.8+.12,0.,1.));vec3 hv=normalize(V+sunD);float sp=pow(max(dot(wn,hv),0.),60.);vec2 qq=floor(w*vec2(7.,12.))/vec2(7.,12.);float tw=step(.86,vn(qq*2.6+T*.5));c+=sunC*(sp*1.2+tw*smoothstep(.90,1.,dot(wn,hv))*.9);c+=lamps(vP,wn,.25)*.55*(.55+.45*r2);c*=.86+.26*r1;c+=smoothstep(.72,.8,r1*r2*1.55)*.12*(ambU+sunC*.4);
  float f=1.-exp(-max(length(eye-vP)-planeD,0.)*fogD);o=vec4(mix(c,wcol(vP.y),f),1.);return;}
 vec3 c=em>0.?col*1.35:col*light;if(em==0.&&m!=1){float rim=pow(1.-max(dot(V,N),0.),3.);c+=rim*.10*(sea==1?wcol(vP.y)*1.6:ambU);}
 float dist=max(length(eye-vP)-planeD,0.);float f=1.-exp(-dist*fogD);if(em>0.)f*=.5;c=mix(c,wcol(vP.y),f);o=vec4(c,1.-fade);}`;
const BV=`#version 300 es
in vec2 p;out vec2 v;void main(){v=p;gl_Position=vec4(p,.9999,1.);}`;
const BF=`#version 300 es
${COMMON}
${NOISE}
in vec2 v;out vec4 o;uniform vec4 view;uniform vec3 S0,S1;uniform float night,sunX,sunY;
void main(){float y=view.y+v.y*view.w,x=view.x+v.x*view.z;
 if(sea==1){if(y<.0){vec3 c=wcol(y);c*=1.+.05*(vn(vec2(x*.05,y*.06)+T*.02)-.5);o=vec4(c,1.);return;}}
 float k=sea==1?clamp(y/14.,0.,1.):clamp(v.y*.5+.5,0.,1.);vec3 c=mix(S0,S1,pow(k,.75));vec2 q=vec2(x*.05,k*3.);
 float cl=vn(floor((q+vec2(T*.006,0.))*vec2(60.,46.))/vec2(60.,46.)*vec2(1.4,2.2))*.6+vn(q*vec2(4.,7.)+T*.01)*.4;c=mix(c,mix(S0,vec3(1.),.45)*(1.-night*.72),smoothstep(.52,.78,cl)*.55*(1.-k*.4));
 vec2 sp=vec2((v.x-sunX)*view.z/view.w,v.y-sunY);float r=length(sp);c+=(sunC*.55+.05)*exp(-r*3.2)*(1.-night*.5);c=mix(c,mix(vec3(1.,.96,.84),vec3(.95,.97,1.),night),smoothstep(.082,.076,r));
 if(night>.4){vec2 g=floor(gl_FragCoord.xy/3.);float s=step(.9972,h21(g))*(.5+.5*sin(T*1.5+h21(g+3.)*40.));c+=s*night*smoothstep(.35,.8,k);}
 o=vec4(c,1.);}`;
const SV=`#version 300 es
${COMMON}
layout(location=0)in vec3 p;layout(location=1)in vec2 uv;layout(location=2)in vec4 c;layout(location=3)in vec4 e;out vec2 vU;out vec4 vC;out vec3 vL;out float vF;out vec3 vW;
void main(){vec3 q=p;if(e.z>0.){float s=sin(T*1.3+p.x*.7+p.z)+.5*sin(T*2.1+p.x*1.9);q.x+=s*e.z*.16;}
 vU=uv;vC=c;vec3 n=normalize(vec3(e.x,e.y+.15,.85));vec3 l=mix(ambD,ambU,n.y*.5+.5);if(sea==1)l+=sunC*exp(q.y*depthK*3.1)*(.45+.75*max(n.y,0.));else l+=sunC*(.35+.65*max(dot(n,sunD),0.));l+=lamps(q,n,.4)*1.05;vL=mix(l,vec3(1.15),e.w);
 vF=1.-exp(-max(length(eye-q)-planeD,0.)*fogD);vF*=1.-.6*e.w;vW=wcol(q.y);gl_Position=VP*vec4(q,1.);}`;
const SF=`#version 300 es
precision mediump float;uniform sampler2D A;in vec2 vU;in vec4 vC;in vec3 vL;in float vF;in vec3 vW;out vec4 o;
void main(){vec4 t=texture(A,vU);if(t.a<.5)discard;if(vC.a<.99){vec2 d=mod(floor(gl_FragCoord.xy*.5),4.);float b=mod(d.x+d.y*2.,4.)/4.+.12;if(vC.a<b)discard;}vec3 c=t.rgb*(vC.r>1.5?vec3(vC.r):vC.rgb);o=vec4(mix(c*vL,vW,vF),1.);}`;
const PV=`#version 300 es
${COMMON}
layout(location=0)in vec3 p;layout(location=1)in vec3 uk;layout(location=2)in vec4 c;out vec3 vU;out vec4 vC;void main(){vU=uk;vC=c;gl_Position=VP*vec4(p,1.);}`;
const PF=`#version 300 es
precision mediump float;in vec3 vU;in vec4 vC;out vec4 o;void main(){vec2 p=vU.xy;float r=length(p),a;int k=int(vU.z+.1);
 if(k==0){a=max(0.,1.-r);a*=a;}else if(k==1){a=smoothstep(1.,.86,r)*(smoothstep(.55,.9,r)*.8+.12);a+=smoothstep(.34,.1,length(p-vec2(-.38,.4)))*.9;}else if(k==2){a=(1.-p.x*p.x)*(p.y*.5+.5);a*=a;}else if(k==3){a=1.;}else if(k==5){a=smoothstep(1.,.5,abs(p.y));}else{a=smoothstep(1.,.35,r);}
 o=vec4(vC.rgb*(k>3?1.:a*vC.a),k>3?a*vC.a:0.);}`;
const QV=`#version 300 es
in vec2 p;out vec2 v;void main(){v=p*.5+.5;gl_Position=vec4(p,0.,1.);}`;
const BLF=`#version 300 es
precision mediump float;uniform sampler2D A;uniform vec2 d;in vec2 v;out vec4 o;void main(){vec3 c=texture(A,v).rgb*.227;c+=(texture(A,v+d*1.38).rgb+texture(A,v-d*1.38).rgb)*.316;c+=(texture(A,v+d*3.23).rgb+texture(A,v-d*3.23).rgb)*.0703;o=vec4(c,1.);}`;
const CF=`#version 300 es
precision highp float;uniform sampler2D A,B;uniform float T,bloom,focus,dof,warp,flash,vig,dark;uniform vec3 tint;in vec2 v;out vec4 o;
void main(){vec2 u=v;if(warp>0.){u+=vec2(sin(v.y*22.+T*1.7),cos(v.x*18.+T*1.3))*.0016*warp;}vec3 c=texture(A,u).rgb,b=texture(B,u).rgb;float f=smoothstep(.16,.62,abs(v.y-focus))*dof;c=mix(c,b,f);
 vec3 g=max(b-.42,0.);c+=g*bloom*1.5;c=1.-(1.-clamp(c,0.,1.))*(1.-clamp(b*.10*bloom,0.,1.));c*=tint;float l=dot(c,vec3(.3,.59,.11));c=mix(vec3(l),c,1.12);c=c*c*(3.-2.*c)*.42+c*.6;
 vec2 q=v-.5;c*=1.-vig*smoothstep(.25,.85,dot(q,q)*2.2);c=mix(c,vec3(1.),flash);c*=1.-dark;o=vec4(c,1.);}`;
const DV=`#version 300 es
layout(location=0)in vec3 p;uniform mat4 VP;void main(){gl_Position=VP*vec4(p,1.);}`;
const DF=`#version 300 es
precision mediump float;out vec4 o;void main(){o=vec4(1);}`;
function prog(v,f){const p=gl.createProgram();for(const[t,s]of[[gl.VERTEX_SHADER,v],[gl.FRAGMENT_SHADER,f]]){const h=gl.createShader(t);gl.shaderSource(h,s);gl.compileShader(h);if(!gl.getShaderParameter(h,gl.COMPILE_STATUS))console.log('shader',gl.getShaderInfoLog(h));gl.attachShader(p,h)}gl.linkProgram(p);if(!gl.getProgramParameter(p,gl.LINK_STATUS))console.log('link',gl.getProgramInfoLog(p));const u={},n=gl.getProgramParameter(p,gl.ACTIVE_UNIFORMS);for(let i=0;i<n;i++){const a=gl.getActiveUniform(p,i).name;u[a.replace('[0]','')]=gl.getUniformLocation(p,a)}return{p,u}}
let quadV,batchS,batchP,batchD;
function batch(stride,attrs,max){const a=new Float32Array(max*stride*4),vao=gl.createVertexArray(),b=gl.createBuffer(),ib=gl.createBuffer();const ix=new Uint16Array(max*6);for(let i=0;i<max;i++){const j=i*4;ix.set([j,j+1,j+2,j,j+2,j+3],i*6)}
  gl.bindVertexArray(vao);gl.bindBuffer(gl.ARRAY_BUFFER,b);gl.bufferData(gl.ARRAY_BUFFER,a.byteLength,gl.DYNAMIC_DRAW);let o=0;attrs.forEach((n,i)=>{gl.enableVertexAttribArray(i);gl.vertexAttribPointer(i,n,gl.FLOAT,false,stride*4,o*4);o+=n});gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);gl.bindVertexArray(null);return{a,vao,b,n:0,max,stride,ib,attrs}}
/* the sprite sheet */
const AS=2048;let atlas,sx=1,sy=1,sh=0,cells=new Map();
function atlasReset(){cells=new Map();sx=sy=1;sh=0}
function put(key,p){if(cells.has(key))return cells.get(key);if(sx+p.w+1>AS){sx=1;sy+=sh+1;sh=0}if(sy+p.h+1>AS){console.log('atlas full');sx=sy=1;sh=0;cells=new Map()}gl.bindTexture(gl.TEXTURE_2D,atlas);gl.texSubImage2D(gl.TEXTURE_2D,0,sx,sy,p.w,p.h,gl.RGBA,gl.UNSIGNED_BYTE,p.d);const c={x:sx,y:sy,w:p.w,h:p.h,ax:p.ax??p.w/2,ay:p.ay??p.h/2};sx+=p.w+1;sh=Math.max(sh,p.h);cells.set(key,c);return c}
const cell=(key,make)=>cells.get(key)||put(key,make());
function init(c){cv=c;gl=c.getContext('webgl2',{antialias:false,alpha:false,powerPreference:'high-performance',preserveDrawingBuffer:false});if(!gl)return false;build();c.addEventListener('webglcontextlost',e=>{e.preventDefault();ok=false});c.addEventListener('webglcontextrestored',()=>{build();G.onrestore&&G.onrestore()});return true}
function build(){pr.w=prog(WV,WF);pr.b=prog(BV,BF);pr.s=prog(SV,SF);pr.p=prog(PV,PF);pr.bl=prog(QV,BLF);pr.c=prog(QV,CF);pr.d=prog(DV,DF);
  quadV=gl.createVertexArray();gl.bindVertexArray(quadV);const b=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,b);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),gl.STATIC_DRAW);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,2,gl.FLOAT,false,0,0);gl.bindVertexArray(null);
  batchS=batch(13,[3,2,4,4],1600);batchP=batch(10,[3,3,4],1600);batchD=batch(10,[3,3,4],400);
  atlas=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,atlas);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,AS,AS,0,gl.RGBA,gl.UNSIGNED_BYTE,null);for(const[k,v]of[[gl.TEXTURE_MIN_FILTER,gl.NEAREST],[gl.TEXTURE_MAG_FILTER,gl.NEAREST],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE]])gl.texParameteri(gl.TEXTURE_2D,k,v);atlasReset();
  shT=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,shT);gl.texImage2D(gl.TEXTURE_2D,0,gl.DEPTH_COMPONENT24,1024,1024,0,gl.DEPTH_COMPONENT,gl.UNSIGNED_INT,null);for(const[k,v]of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE],[gl.TEXTURE_COMPARE_MODE,gl.COMPARE_REF_TO_TEXTURE],[gl.TEXTURE_COMPARE_FUNC,gl.LEQUAL]])gl.texParameteri(gl.TEXTURE_2D,k,v);
  shF=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,shF);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.DEPTH_ATTACHMENT,gl.TEXTURE_2D,shT,0);gl.bindFramebuffer(gl.FRAMEBUFFER,null);W=0;ok=true}
function tex(w,h){const t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,null);for(const[k,v]of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE]])gl.texParameteri(gl.TEXTURE_2D,k,v);return t}
function resize(w,h,q){if(!ok)return;const s=q||1;if(w===W&&h===H&&s===scale)return;W=w;H=h;scale=s;cv.width=w;cv.height=h;FW=Math.max(64,Math.round(w*s));FH=Math.max(64,Math.round(h*s));
  for(const f of[fbM,fbS,...fbB])if(f)gl.deleteFramebuffer(f);for(const t of[txS,...txB])if(t)gl.deleteTexture(t);for(const r of[rbC,rbD])if(r)gl.deleteRenderbuffer(r);
  ms=Math.min(4,gl.getParameter(gl.MAX_SAMPLES));fbM=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,fbM);rbC=gl.createRenderbuffer();gl.bindRenderbuffer(gl.RENDERBUFFER,rbC);gl.renderbufferStorageMultisample(gl.RENDERBUFFER,ms,gl.RGBA8,FW,FH);gl.framebufferRenderbuffer(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.RENDERBUFFER,rbC);rbD=gl.createRenderbuffer();gl.bindRenderbuffer(gl.RENDERBUFFER,rbD);gl.renderbufferStorageMultisample(gl.RENDERBUFFER,ms,gl.DEPTH_COMPONENT24,FW,FH);gl.framebufferRenderbuffer(gl.FRAMEBUFFER,gl.DEPTH_ATTACHMENT,gl.RENDERBUFFER,rbD);
  txS=tex(FW,FH);fbS=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,fbS);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,txS,0);
  txB=[];fbB=[];for(let i=0;i<2;i++){txB[i]=tex(FW>>2,FH>>2);fbB[i]=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,fbB[i]);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,txB[i],0)}gl.bindFramebuffer(gl.FRAMEBUFFER,null)}
function mesh(m){const vao=gl.createVertexArray(),b=gl.createBuffer(),ib=gl.createBuffer();gl.bindVertexArray(vao);gl.bindBuffer(gl.ARRAY_BUFFER,b);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(m.v),gl.STATIC_DRAW);for(const[i,n,o]of[[0,3,0],[1,3,3],[2,4,6]]){gl.enableVertexAttribArray(i);gl.vertexAttribPointer(i,n,gl.FLOAT,false,40,o*4)}gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,new Uint32Array(m.i),gl.STATIC_DRAW);gl.bindVertexArray(null);return{vao,b,ib,n:m.i.length}}
const drop=m=>{if(!m||!ok)return;gl.deleteVertexArray(m.vao);gl.deleteBuffer(m.b);gl.deleteBuffer(m.ib)};
/* still sprites (weeds): one buffer drawn at once */
function still(list){const a=new Float32Array(list.length*52),ix=new Uint32Array(list.length*6);list.forEach((s,i)=>{quadS(a,i*52,s);const j=i*4;ix.set([j,j+1,j+2,j,j+2,j+3],i*6)});const vao=gl.createVertexArray(),b=gl.createBuffer(),ib=gl.createBuffer();gl.bindVertexArray(vao);gl.bindBuffer(gl.ARRAY_BUFFER,b);gl.bufferData(gl.ARRAY_BUFFER,a,gl.STATIC_DRAW);let o=0;[3,2,4,4].forEach((n,i)=>{gl.enableVertexAttribArray(i);gl.vertexAttribPointer(i,n,gl.FLOAT,false,52,o*4);o+=n});gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);gl.bindVertexArray(null);return{vao,b,ib,n:ix.length}}
const PU=24; /* sprite pixels to a metre */
function quadS(a,o,s){const c=s.c,k=(s.s||1)/PU,f=s.f?-1:1;const l=-c.ax*k,r=(c.w-c.ax)*k,t=c.ay*k,b=(c.ay-c.h)*k,co=Math.cos(s.r||0),si=Math.sin(s.r||0),sxx=(s.sx||1)*f,syy=s.sy||1;const u0=(c.x+.02)/AS,u1=(c.x+c.w-.02)/AS,v0=(c.y+.02)/AS,v1=(c.y+c.h-.02)/AS,q=s.t||[1,1,1,1],e=s.e||0,sw=s.w||0,tl=s.tilt||0;
  const P=[[l,b,u0,v1,-1,-1],[r,b,u1,v1,1,-1],[r,t,u1,v0,1,1],[l,t,u0,v0,-1,1]];for(let i=0;i<4;i++){const p=P[i],x=p[0]*sxx,y=p[1]*syy,j=o+i*13;a[j]=s.x+x*co-y*si;a[j+1]=s.y+(x*si+y*co)*(tl?Math.cos(tl):1);a[j+2]=s.z+(tl?-(y)*Math.sin(tl):0);a[j+3]=p[2];a[j+4]=p[3];a[j+5]=q[0];a[j+6]=q[1];a[j+7]=q[2];a[j+8]=q[3]??1;a[j+9]=p[4]*f*.8;a[j+10]=p[5]*.8;a[j+11]=i>1?sw:0;a[j+12]=e}}
function sprite(s){if(batchS.n>=batchS.max)return;quadS(batchS.a,batchS.n*52,s);batchS.n++}
function part(b,x,y,z,rx,ry,kind,r,g,bl,al,rot,flat){if(b.n>=b.max)return;const co=Math.cos(rot||0),si=Math.sin(rot||0),a=b.a;for(let i=0;i<4;i++){const u=i===0||i===3?-1:1,v=i<2?-1:1,j=b.n*40+i*10,X=u*rx,Y=v*ry;a[j]=x+(flat?X:X*co-Y*si);a[j+1]=flat?y:y+X*si+Y*co;a[j+2]=flat?z-Y:z;a[j+3]=u;a[j+4]=v;a[j+5]=kind;a[j+6]=r;a[j+7]=g;a[j+8]=bl;a[j+9]=al}b.n++}
const glow=(x,y,z,r,c,a,ry,rot)=>part(batchP,x,y,z,r,ry||r,0,c[0],c[1],c[2],a,rot),bubble=(x,y,z,r,a)=>part(batchP,x,y,z,r,r,1,.75,.92,1,a),beam=(x,y,z,rx,ry,c,a,rot)=>part(batchP,x,y,z,rx,ry,2,c[0],c[1],c[2],a,rot),spark=(x,y,z,r,c,a)=>part(batchP,x,y,z,r,r,3,c[0],c[1],c[2],a),
  shade=(x,y,z,rx,rz,a)=>part(batchD,x,y,z,rx,rz,4,0,0,.02,a,0,1),mist=(x,y,z,r,c,a)=>part(batchD,x,y,z,r,r,4,c[0],c[1],c[2],a);
/* a straight line as a thin sprite of light or of dye */
function line(x0,y0,z0,x1,y1,z1,w,c,a=1){const dx=x1-x0,dy=y1-y0,l=Math.hypot(dx,dy);part(batchD,(x0+x1)/2,(y0+y1)/2,(z0+z1)/2,l/2,w/2,5,c[0],c[1],c[2],a,Math.atan2(dy,dx))}
function uni(p){const u=p.u,e=env;gl.useProgram(p.p);gl.uniformMatrix4fv(u.VP,false,VP);u.eye&&gl.uniform3fv(u.eye,cam.eye);u.T&&gl.uniform1f(u.T,e.T);u.sea&&gl.uniform1i(u.sea,e.sea?1:0);for(const k of['W0','W1','W2','ambU','ambD','sunC','sunD'])u[k]&&gl.uniform3fv(u[k],e[k]);u.depthK&&gl.uniform1f(u.depthK,e.depthK||0);u.fogD&&gl.uniform1f(u.fogD,e.fogD);u.planeD&&gl.uniform1f(u.planeD,e.planeD||0);
  const n=Math.min(8,e.lights.length);u.NL&&gl.uniform1i(u.NL,n);if(u.L&&n){const a=new Float32Array(32),c=new Float32Array(24);for(let i=0;i<n;i++){a.set(e.lights[i].slice(0,4),i*4);c.set(e.lights[i].slice(4,7),i*3)}gl.uniform4fv(u.L,a);gl.uniform3fv(u.LC,c)}
  if(u.spot){const s=e.spot;gl.uniform4fv(u.spot,s?[s.x,s.y,s.z,s.r]:[0,0,0,0]);if(s){gl.uniform3fv(u.spotD,s.d);gl.uniform3fv(u.spotC,s.c)}}}
function shadow(meshes,sd,c,ext){const e=[c[0]+sd[0]*60,c[1]+sd[1]*60,c[2]+sd[2]*60];shM=M4.mul(M4.ortho(ext,ext,1,140),M4.look(e,c,[0,1,0]));gl.bindFramebuffer(gl.FRAMEBUFFER,shF);gl.viewport(0,0,1024,1024);gl.clear(gl.DEPTH_BUFFER_BIT);gl.enable(gl.DEPTH_TEST);gl.depthMask(true);gl.useProgram(pr.d.p);gl.uniformMatrix4fv(pr.d.u.VP,false,shM);for(const m of meshes){gl.bindVertexArray(m.vao);gl.drawElements(gl.TRIANGLES,m.n,gl.UNSIGNED_INT,0)}gl.bindFramebuffer(gl.FRAMEBUFFER,null)}
function begin(c,e){cam=c;env=e;const as=FW/FH;VP=M4.mul(M4.persp(c.fov,as,c.near||.5,c.far||160),M4.look(c.eye,c.at,[0,1,0]));cam.VP=VP;gl.bindFramebuffer(gl.FRAMEBUFFER,fbM);gl.viewport(0,0,FW,FH);gl.enable(gl.DEPTH_TEST);gl.depthFunc(gl.LEQUAL);gl.depthMask(true);gl.disable(gl.BLEND);gl.disable(gl.CULL_FACE);gl.clear(gl.DEPTH_BUFFER_BIT|gl.COLOR_BUFFER_BIT);
  uni(pr.b);const u=pr.b.u,hh=Math.tan(c.fov/2)*(e.bgD||V3.dot(V3.sub(c.eye,c.at),V3.sub(c.eye,c.at))**.5);gl.uniform4f(u.view,c.eye[0],c.eye[1],hh*as,hh);gl.uniform3fv(u.S0,e.S0||[0,0,0]);gl.uniform3fv(u.S1,e.S1||[0,0,0]);gl.uniform1f(u.night,e.night||0);gl.uniform1f(u.sunX,e.sunX??.4);gl.uniform1f(u.sunY,e.sunY??.6);gl.depthMask(false);gl.bindVertexArray(quadV);gl.drawArrays(gl.TRIANGLES,0,3);gl.depthMask(true);
  batchS.n=batchP.n=batchD.n=0;uni(pr.w);gl.uniform1i(pr.w.u.shOn,e.shadow?1:0);gl.uniform3f(pr.w.u.off,0,0,0);if(e.shadow){gl.uniformMatrix4fv(pr.w.u.SM,false,shM)}gl.activeTexture(gl.TEXTURE1);gl.bindTexture(gl.TEXTURE_2D,shT);gl.uniform1i(pr.w.u.SH,1);gl.activeTexture(gl.TEXTURE0)}
function draw(m,x=0,y=0,z=0,blend=false){if(!m)return;gl.useProgram(pr.w.p);gl.uniform3f(pr.w.u.off,x,y,z);if(blend){gl.enable(gl.BLEND);gl.blendFunc(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA)}gl.bindVertexArray(m.vao);gl.drawElements(gl.TRIANGLES,m.n,gl.UNSIGNED_INT,0);if(blend)gl.disable(gl.BLEND)}
function flushB(b,p,mode){if(!b.n)return;uni(p);gl.bindVertexArray(b.vao);gl.bindBuffer(gl.ARRAY_BUFFER,b.b);gl.bufferSubData(gl.ARRAY_BUFFER,0,b.a.subarray(0,b.n*b.stride*4));if(mode){gl.enable(gl.BLEND);gl.depthMask(false);if(mode===1)gl.blendFunc(gl.ONE,gl.ONE);else gl.blendFunc(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA)}gl.drawElements(gl.TRIANGLES,b.n*6,gl.UNSIGNED_SHORT,0);if(mode){gl.disable(gl.BLEND);gl.depthMask(true)}b.n=0}
function stills(m){if(!m||!m.n)return;uni(pr.s);gl.bindTexture(gl.TEXTURE_2D,atlas);gl.uniform1i(pr.s.u.A,0);gl.bindVertexArray(m.vao);gl.drawElements(gl.TRIANGLES,m.n,gl.UNSIGNED_INT,0)}
function sprites(){gl.bindTexture(gl.TEXTURE_2D,atlas);flushB(batchS,pr.s,0)}
const decals=()=>flushB(batchD,pr.p,2),glows=()=>flushB(batchP,pr.p,1);
function end(o){gl.bindFramebuffer(gl.READ_FRAMEBUFFER,fbM);gl.bindFramebuffer(gl.DRAW_FRAMEBUFFER,fbS);gl.blitFramebuffer(0,0,FW,FH,0,0,FW,FH,gl.COLOR_BUFFER_BIT,gl.NEAREST);gl.invalidateFramebuffer&&gl.invalidateFramebuffer(gl.READ_FRAMEBUFFER,[gl.COLOR_ATTACHMENT0,gl.DEPTH_ATTACHMENT]);gl.disable(gl.DEPTH_TEST);gl.bindVertexArray(quadV);const bw=FW>>2,bh=FH>>2;gl.viewport(0,0,bw,bh);gl.useProgram(pr.bl.p);gl.uniform1i(pr.bl.u.A,0);
  for(const[f,t,x,y]of[[0,txS,1/bw,0],[1,()=>txB[0],0,1/bh],[0,()=>txB[1],2/bw,0],[1,()=>txB[0],0,2/bh]]){gl.bindFramebuffer(gl.FRAMEBUFFER,fbB[f]);gl.bindTexture(gl.TEXTURE_2D,typeof t==='function'?t():t);gl.uniform2f(pr.bl.u.d,x,y);gl.drawArrays(gl.TRIANGLES,0,3)}
  gl.bindFramebuffer(gl.FRAMEBUFFER,null);gl.viewport(0,0,W,H);const u=pr.c.u;gl.useProgram(pr.c.p);gl.uniform1i(u.A,0);gl.uniform1i(u.B,1);gl.activeTexture(gl.TEXTURE1);gl.bindTexture(gl.TEXTURE_2D,txB[1]);gl.activeTexture(gl.TEXTURE0);gl.bindTexture(gl.TEXTURE_2D,txS);
  gl.uniform1f(u.T,env.T);gl.uniform1f(u.bloom,o.bloom??1);gl.uniform1f(u.focus,o.focus??.5);gl.uniform1f(u.dof,o.dof??0);gl.uniform1f(u.warp,o.warp||0);gl.uniform1f(u.flash,o.flash||0);gl.uniform1f(u.vig,o.vig??.5);gl.uniform1f(u.dark,o.dark||0);gl.uniform3fv(u.tint,o.tint||[1,1,1]);gl.drawArrays(gl.TRIANGLES,0,3);gl.bindVertexArray(null)}
const project=(x,y,z)=>{const m=cam.VP,w=m[3]*x+m[7]*y+m[11]*z+m[15];return[((m[0]*x+m[4]*y+m[8]*z+m[12])/w*.5+.5),(.5-(m[1]*x+m[5]*y+m[9]*z+m[13])/w*.5),w]};
/* the ray under a point of the screen (0..1) */
function ray(px,py){const c=cam,z=V3.norm(V3.sub(c.at,c.eye)),x=V3.norm(V3.cross(z,[0,1,0])),y=V3.cross(x,z),h=Math.tan(c.fov/2),a=(px*2-1)*h*FW/FH,b=(1-py*2)*h;return V3.norm([z[0]+x[0]*a+y[0]*b,z[1]+x[1]*a+y[1]*b,z[2]+x[2]*a+y[2]*b])}
const onPlane=(px,py,n,d)=>{const r=ray(px,py),e=cam.eye,k=(d-V3.dot(n,e))/V3.dot(n,r);return[e[0]+r[0]*k,e[1]+r[1]*k,e[2]+r[2]*k]};
return{init,resize,mesh,drop,still,stills,sprite,glow,bubble,beam,spark,shade,mist,line,shadow,begin,draw,sprites,decals,glows,end,project,onPlane,cell,put,atlasReset,PU,get ok(){return ok},get used(){return sy},get W(){return W},get H(){return H}}})();
