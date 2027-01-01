'use strict';
/* Left Burning: the picture. Everything is scratched out of black, the way scratchboard is: a surface has no colour of its own, only as many scratches as light falls on it.
   Light is the only thing with a colour. Needs nothing but WebGL 2. */
const M4={
  persp(f,a,n,r){const t=1/Math.tan(f/2),k=1/(n-r);return new Float32Array([t/a,0,0,0,0,t,0,0,0,0,(r+n)*k,-1,0,0,2*r*n*k,0])},
  mul(a,b,o=new Float32Array(16)){for(let c=0;c<4;c++)for(let r=0;r<4;r++)o[c*4+r]=a[r]*b[c*4]+a[4+r]*b[c*4+1]+a[8+r]*b[c*4+2]+a[12+r]*b[c*4+3];return o},
  view(x,y,z,yaw,pit,rol=0){const cy=Math.cos(yaw),sy=Math.sin(yaw),cp=Math.cos(pit),sp=Math.sin(pit),cr=Math.cos(rol),sr=Math.sin(rol);
    const f=[sy*cp,sp,-cy*cp];let r=[cy,0,sy],u=[r[1]*f[2]-r[2]*f[1],r[2]*f[0]-r[0]*f[2],r[0]*f[1]-r[1]*f[0]];
    const R=[r[0]*cr+u[0]*sr,r[1]*cr+u[1]*sr,r[2]*cr+u[2]*sr],U=[u[0]*cr-r[0]*sr,u[1]*cr-r[1]*sr,u[2]*cr-r[2]*sr];
    return new Float32Array([R[0],U[0],-f[0],0,R[1],U[1],-f[1],0,R[2],U[2],-f[2],0,-(R[0]*x+R[1]*y+R[2]*z),-(U[0]*x+U[1]*y+U[2]*z),f[0]*x+f[1]*y+f[2]*z,1])},
  trs(x,y,z,yaw=0,s=1,tilt=0,o=new Float32Array(16)){const c=Math.cos(yaw)*s,n=Math.sin(yaw)*s,ct=Math.cos(tilt),st=Math.sin(tilt);o[0]=c;o[1]=0;o[2]=n;o[3]=0;o[4]=-n*st;o[5]=s*ct;o[6]=c*st;o[7]=0;o[8]=-n*ct;o[9]=-s*st;o[10]=c*ct;o[11]=0;o[12]=x;o[13]=y;o[14]=z;o[15]=1;return o},
  I:new Float32Array([1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1])};

/* what a surface is: BARK scratches along v; NEEDLE the floor of a wood; WING; LAMP burns by itself (its light is number `alb`); FUR */
const MAT={BARK:0,NEEDLE:1,WING:2,LAMP:3,FUR:4,EYE:5,TAG:6};

/** Collects a mesh: 10 numbers a corner (place, normal, uv in metres, what it is, how pale it is). */
class Mesh{
  constructor(){this.v=[];this.i=[];this.n=0}
  p(x,y,z,nx,ny,nz,u,w,m,a){this.v.push(x,y,z,nx,ny,nz,u,w,m,a);return this.n++}
  tri(a,b,c){this.i.push(a,b,c)}
  quad(a,b,c,d){this.i.push(a,b,c,a,c,d)}
  /** A bent pipe through points [x,y,z,r]. */
  tube(P,k,m,a,us=1){const base=this.n,N=P.length;let len=0;const u0=(P[0][0]*3.1+P[0][2]*1.7)%7;
    for(let j=0;j<N;j++){const A=P[Math.max(0,j-1)],B=P[Math.min(N-1,j+1)],C=P[j];let dx=B[0]-A[0],dy=B[1]-A[1],dz=B[2]-A[2];const l=Math.hypot(dx,dy,dz)||1;dx/=l;dy/=l;dz/=l;
      let sx,sy,sz;if(Math.abs(dy)<.9){sx=-dz;sy=0;sz=dx}else{sx=dy;sy=-dx;sz=0}const sl=Math.hypot(sx,sy,sz)||1;sx/=sl;sy/=sl;sz/=sl;const tx=dy*sz-dz*sy,ty=dz*sx-dx*sz,tz=dx*sy-dy*sx;
      if(j)len+=Math.hypot(C[0]-A[0],C[1]-A[1],C[2]-A[2])*(j===N-1||j===0?1:1);
      for(let q=0;q<=k;q++){const t=q/k*Math.PI*2,c=Math.cos(t),s=Math.sin(t),nx=sx*c+tx*s,ny=sy*c+ty*s,nz=sz*c+tz*s,r=C[3];this.p(C[0]+nx*r,C[1]+ny*r,C[2]+nz*r,nx,ny,nz,u0+q/k*Math.PI*2*P[0][3]*us,len+u0,m,a)}}
    for(let j=0;j<N-1;j++)for(let q=0;q<k;q++){const A=base+j*(k+1)+q,B=A+k+1;this.quad(A,B,B+1,A+1)}return this}
  face(A,B,C,D,m,a,turn=0){const ux=B[0]-A[0],uy=B[1]-A[1],uz=B[2]-A[2],vx=D[0]-A[0],vy=D[1]-A[1],vz=D[2]-A[2];let nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;const l=Math.hypot(nx,ny,nz)||1;nx/=l;ny/=l;nz/=l;
    const U=Math.hypot(ux,uy,uz),V=Math.hypot(vx,vy,vz),o=(A[0]*5.3+A[1]*3.7+A[2]*2.9)%9,t=turn?[[0,0],[0,U],[V,U],[V,0]]:[[0,0],[U,0],[U,V],[0,V]],q=[A,B,C,D].map((P,k)=>this.p(P[0],P[1],P[2],nx,ny,nz,t[k][0]+o,t[k][1]+o,m,a));this.quad(q[0],q[1],q[2],q[3]);return this}
  /** A box: middle of its floor, sizes, turned by yaw. Scratches run along its longest side. */
  box(x,y,z,w,h,d,yaw=0,m=0,a=.8,tilt=0){const c=Math.cos(yaw),s=Math.sin(yaw),ct=Math.cos(tilt),st=Math.sin(tilt),P=(i,j,k)=>{let X=i*w/2,Y=j*h,Z=k*d/2;const Y2=Y*ct-Z*st,Z2=Y*st+Z*ct;return[x+X*c-Z2*s,y+Y2,z+X*s+Z2*c]};
    const lx=w>=h&&w>=d,lz=d>h&&d>w;
    this.face(P(-1,0,1),P(1,0,1),P(1,1,1),P(-1,1,1),m,a,lx?1:0);this.face(P(1,0,-1),P(-1,0,-1),P(-1,1,-1),P(1,1,-1),m,a,lx?1:0);
    this.face(P(1,0,1),P(1,0,-1),P(1,1,-1),P(1,1,1),m,a*.9,lz?1:0);this.face(P(-1,0,-1),P(-1,0,1),P(-1,1,1),P(-1,1,-1),m,a*.9,lz?1:0);
    this.face(P(-1,1,1),P(1,1,1),P(1,1,-1),P(-1,1,-1),m,a,lx?1:0);this.face(P(-1,0,-1),P(1,0,-1),P(1,0,1),P(-1,0,1),m,a,lx?1:0);return this}
  ball(x,y,z,rx,ry,rz,k,m,a){const b=this.n,K=k,J=Math.max(4,k>>1);for(let j=0;j<=J;j++)for(let i=0;i<=K;i++){const t=i/K*Math.PI*2,f=j/J*Math.PI,s=Math.sin(f),X=Math.cos(t)*s,Y=Math.cos(f),Z=Math.sin(t)*s;this.p(x+X*rx,y+Y*ry,z+Z*rz,X,Y,Z,i/K*rx*6,j/J*ry*3,m,a)}
    for(let j=0;j<J;j++)for(let i=0;i<K;i++){const A=b+j*(K+1)+i;this.quad(A,A+1,A+K+2,A+K+1)}return this}
}

const SCRATCH=`
uniform float uPx,uBoil;uniform vec3 uEye;
float h1(vec2 p){p=fract(p*vec2(.1031,.1030));p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x*1.7+p.y);}
float vn(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h1(i),h1(i+vec2(1,0)),f.x),mix(h1(i+vec2(0,1)),h1(i+vec2(1,1)),f.x),f.y);}
/* long scratches that run along uv.y; v is how much light; they part into finer ones as one comes closer */
float strokes(vec2 uv,float v,float sp){float w=max(length(vec2(dFdx(uv.x),dFdy(uv.x))),1e-5),l=clamp(log2(1./(w*uPx*sp)),-3.,8.),f=fract(l),F=exp2(floor(l)+1.);
  float q=uv.x*F+(vn(vec2(uv.x*1.9+uBoil,uv.y*2.3))-.5)*1.1+(vn(vec2(uv.x*F*.31,uv.y*6.+uBoil))-.5)*.55,id=floor(q+.5),odd=mod(id,2.),k=fract(sin(id/F*91.7)*437.5)*50.;
  float br=vn(vec2(k+uBoil,uv.y*2.7+k))*.75+vn(vec2(k*3.1,uv.y*11.))*.25,wd=(v*1.5-br*.62)*mix(1.,f,odd),d=abs(q-id),a=max(w*F,.02);
  return clamp((wd*.5-d)/a+.5,0.,1.)*step(.015,wd);}
/* short needles lying every way */
float ndl(vec2 p,float F,float v,float fd){vec2 q=p*F,i=floor(q),f=fract(q)-.5;float r=h1(i),t=r*6.283,s=h1(i+7.7);vec2 c=vec2(h1(i+3.1),h1(i+5.3))*.36-.18,d=vec2(cos(t),sin(t));f-=c;float al=clamp(dot(f,d),-.3,.3);float e=length(f-d*al),wd=(v*.34-s*.16)*fd,a=max(length(fwidth(q))*.6,.01);return clamp((wd-e)/a+.5,0.,1.)*step(.004,wd);}
float needles(vec2 p,float v){vec2 dx=dFdx(p),dy=dFdy(p);float w=sqrt(max(abs(dx.x*dy.y-dx.y*dy.x),1e-10)),l=clamp(log2(1./(w*uPx*15.)),-2.,4.),F=exp2(floor(l)),f=fract(l);mat2 R=mat2(.8,.6,-.6,.8);
  return max(max(ndl(p,F,v,1.),ndl(R*p+3.3,F*1.3,v*.9,1.)),max(ndl(p,F*2.,v,f),ndl(R*p+9.1,F*2.6,v*.8,f)));}
`;
const HEAD='#version 300 es\nprecision highp float;precision highp int;\n';
const VS=HEAD+`layout(location=0)in vec3 aP;layout(location=1)in vec3 aN;layout(location=2)in vec2 aU;layout(location=3)in vec2 aM;uniform mat4 uVP,uMo;out vec3 P,N;out vec2 U;flat out vec2 T;
void main(){vec4 w=uMo*vec4(aP,1.);P=w.xyz;N=mat3(uMo)*aN;U=aU;T=aM;gl_Position=uVP*w;}`;
const FS=HEAD+`in vec3 P,N;in vec2 U;flat in vec2 T;out vec4 o;`+SCRATCH+`
uniform vec4 uL[6];uniform vec4 uTo,uTd,uVa,uVd;uniform vec3 uInk,uBone,uHot;uniform float uAmb,uOpen,uT;
float cone(vec3 p,vec3 n,vec4 a,vec4 d,float rng){vec3 l=a.xyz-p;float D=length(l);l/=max(D,.001);float c=dot(-l,d.xyz),s=smoothstep(d.w,d.w+.13,c);s*=.72+.28*smoothstep(.985,.9,c)*1.;return a.w*s*(.25+.75*max(dot(n,l),0.))*pow(clamp(1.-D/rng,0.,1.),1.5)*1.5;}
void main(){int m=int(T.x+.5);float al=T.y;vec3 n=normalize(N);bool fr=gl_FrontFacing;vec3 E=uEye-P;float D=length(E);if(dot(n,E)<0.)n=-n;
 if(m==3){int k=int(al+.5);float on=k<6?uL[k].w:(k==6?uVa.w:uTo.w);vec3 c=mix(uInk*1.2,mix(uHot,vec3(1.,.95,.8),.55),clamp(on,0.,1.));float s=strokes(U*1.,.25,4.);o=vec4(on>.05?c:mix(uInk,uBone,s*.25),1.);return;}
 float fade=exp(-D*.045),cold=uAmb*(.35+.65*max(dot(n,normalize(vec3(-.5,.75,-.3))),0.))*fade,hot=0.;
 for(int i=0;i<6;i++){vec3 l=uL[i].xyz-P;float d2=dot(l,l);if(uL[i].w>.01&&d2<240.){float d=sqrt(d2);hot+=uL[i].w*(.3+.7*max(dot(n,l/d),0.))*pow(max(1.-d/15.5,0.),2.)*1.35;}}
 float v2=cone(P,n,uVa,uVd,30.);hot+=v2;float to=cone(P,n,uTo,uTd,26.);cold+=to;
 float v=(cold+hot)*al;
 if(m==5){/* an eye: a wet black ball that only gives the light back */vec3 r=reflect(-normalize(E),n);float g=smoothstep(.93,.99,dot(r,normalize(uTo.xyz-P+vec3(0,.9,0))))*min(1.,uTo.w+.2);float ring=strokes(vec2(dot(n,normalize(E))*.35,atan(n.y,n.x)),.18+hot*.3+to*.2,5.);o=vec4(mix(uInk*.6,uHot,clamp(ring*.75+g,0.,1.)),1.);return;}
 float s;
 if(m==1){float patchy=vn(P.xz*.55)*.5+vn(P.xz*.13)*.7;v*=.45+patchy*.75;v=1.-exp(-v*1.9);s=needles(P.xz+uBoil*.01,v);}
 else if(m==2){/* a wing. Shut it shows its back, and its back is bark. Open, it looks at you */
   v=1.-exp(-v*2.);float b=strokes(U*vec2(1.3,1.),v*.95,6.);
   vec2 c=(U-vec2(1.02,1.62))*vec2(1.,1.15),c2=(U-vec2(.8,.55))*vec2(1.,1.3);float r=length(c),r2=length(c2)*1.9;if(r2<r){r=r2;c=c2;}
   float ve=strokes(vec2(atan(U.y-1.1,U.x+.15)*1.1,length(U)),v*.72,7.),bands=.5+.5*sin(length(U-vec2(0,1.1))*17.+vn(U*5.)*2.6);ve*=mix(.35,1.,bands);
   float eye=smoothstep(.40,.385,r),ir=smoothstep(.27,.255,r),pu=smoothstep(.15,.135,r);float rings=strokes(vec2(r,atan(c.y,c.x)*.3),clamp(v*1.5,0.,1.),4.);
   float face=mix(ve,mix(rings,1.-.85*rings*(1.-v),.0),eye);vec3 col=mix(uInk,uBone,face*clamp(v*1.5,0.,1.));
   col=mix(col,mix(uInk,uHot,rings*clamp(v*2.2+.05,0.,1.)),ir);col=mix(col,uInk*.5,pu);float gl=smoothstep(.05,.03,length(c-vec2(-.045,.05)))*v;col=mix(col,vec3(1.,.96,.85),gl*pu);
   float op=clamp(uOpen*1.6-.15,0.,1.);if(!fr)op=1.-op*.0;vec3 bark=mix(uInk*(1.+v*1.5),mix(uBone,uHot,clamp(hot/(hot+cold+.001),0.,1.)*.8),b);o=vec4(fr?mix(bark,col,op):bark,1.);return;}
 else if(m==4){v=1.-exp(-v*2.4);s=max(strokes(U*vec2(2.,1.),v*.9,4.5),needles(U*6.,v*.8));}
 else if(m==6){v=1.-exp(-v*4.);s=smoothstep(.25,.6,v)*(.8+.2*strokes(U,.5,5.));}
 else{v=1.-exp(-v*1.9);s=strokes(U,v,6.5);if(v>.42)s=max(s,strokes(vec2(U.y+U.x*.35,U.x),(v-.42)*.95,7.5));}
 float warm=clamp(hot/(hot+cold+.0001)*1.25,0.,1.);vec3 ink=mix(uBone,uHot,warm);vec3 base=uInk*(1.+.6*fade)+ink*v*.085;
 o=vec4(mix(base,ink*(.62+.38*min(v*1.3,1.)),s),1.);}`;
const SVS=HEAD+`out vec2 q;void main(){q=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);gl_Position=vec4(q,1.,1.);}`;
const SKY=HEAD+`in vec2 q;out vec4 o;`+SCRATCH+`uniform mat4 uIV;uniform vec2 uTan;uniform vec3 uInk,uBone;uniform float uT,uAmb;
void main(){vec3 d=normalize(mat3(uIV)*vec3(q*uTan,-1.));float az=atan(d.x,-d.z),el=asin(clamp(d.y,-1.,1.));vec3 mo=normalize(vec3(-.5,.42,-.78));float a=acos(clamp(dot(d,mo),-1.,1.));
 float v=.16+.20*exp(-abs(el)*3.2)+.3*exp(-a*3.4);v*=.55+.75*vn(vec2(az*2.2+uT*.006,el*9.));v*=.6+uAmb*3.;
 float s=strokes(vec2(el*2.2+sin(az*3.)*.02,az*2.2),v,7.);float halo=strokes(vec2(a*1.6,1.),.42*exp(-a*5.),6.);
 float disc=smoothstep(.062,.058,a),pits=vn(d.xy*70.)*.6+vn(d.xy*23.)*.5;vec3 c=mix(uInk*1.5+uBone*.035*v,uBone*.62,max(s,halo*.8));c=mix(c,mix(uBone,uInk,smoothstep(.55,.85,pits)*.75),disc);o=vec4(c,1.);}`;
/* the light round a bulb, scratched as rays */
const GVS=HEAD+`uniform mat4 uVP;uniform vec3 uC,uR,uUp;uniform float uS;out vec2 q;void main(){q=vec2(float(gl_VertexID&1)*2.-1.,float(gl_VertexID>>1)*2.-1.);gl_Position=uVP*vec4(uC+(uR*q.x+uUp*q.y)*uS,1.);}`;
const GFS=HEAD+`in vec2 q;out vec4 o;uniform vec3 uHot;uniform float uA,uBoil,uPx;
float h1(float p){return fract(sin(p*91.7)*437.5);}
void main(){float r=length(q),a=atan(q.y,q.x)/6.2832+.5;float s=0.;for(int k=0;k<2;k++){float n=k==0?46.:83.,i=floor(a*n),f=abs(fract(a*n)-.5)/n*6.2832*r,l=.24+.7*pow(h1(i+float(k)*50.+uBoil),2.2),st=.09+.1*h1(i+9.)+(k==0?0.:.12);float w=.0065*(1.-r/l);float aa=fwidth(r)*.8+.0005;s=max(s,smoothstep(w+aa,w-aa,f)*step(r,l)*smoothstep(st-.02,st+.02,r)*(k==0?1.:.7));}
 float core=exp(-r*9.)*.9+exp(-r*3.2)*.16*(1.-smoothstep(.6,1.,r));o=vec4(uHot*(s*.8+core)*uA,0.);}`;
/* dust in the air, and what falls from its wings */
const PVS=HEAD+`layout(location=0)in vec4 aQ;uniform mat4 uVP;uniform vec3 uEye;uniform vec4 uTo,uTd,uL0;uniform float uT,uDust,uPx,uH;out float a;out float r;
void main(){float big=step(.5,aQ.w);vec3 b=vec3(9.,5.,9.)*(1.-big*.55),p=aQ.xyz*b;p+=vec3(sin(uT*.3+aQ.x*40.),-uT*mix(.05,.22,big),cos(uT*.23+aQ.z*50.))*vec3(.35,1.,.35);p=mod(p-uEye+b*.5,b)-b*.5+uEye;gl_Position=uVP*vec4(p,1.);
 vec3 l=p-uTo.xyz;float d=length(l),c=dot(l/d,uTd.xyz);a=uTo.w*smoothstep(uTd.w,uTd.w+.1,c)*clamp(1.-d/8.,0.,1.)*.8;vec3 k=uL0.xyz-p;a+=uL0.w*clamp(1.-length(k)/5.,0.,1.);a=mix(a,uDust*(.35+a),big);a*=smoothstep(.25,.7,distance(p,uEye));r=aQ.x*50.+uT*mix(.4,2.,big);
 gl_PointSize=uPx*clamp(uH*mix(.011,.03,big)/max(gl_Position.w,.3),2.,mix(9.,26.,big));if(a<.02)gl_Position=vec4(2.,2.,2.,1.);}`;
const PFS=HEAD+`in float a,r;out vec4 o;uniform vec3 uBone;void main(){vec2 q=gl_PointCoord*2.-1.;q=mat2(cos(r),sin(r),-sin(r),cos(r))*q;float d=max(abs(q.x)-.8,abs(q.y)-.22);if(d>0.)discard;o=vec4(uBone*a,0.);}`;

const GFX={
  init(cv,gl){this.cv=cv;const g=this.g=gl||cv.getContext('webgl2',{antialias:false,alpha:false,powerPreference:'high-performance'});if(!g)return false;
    const prog=(v,f)=>{const p=g.createProgram();for(const[t,s]of[[g.VERTEX_SHADER,v],[g.FRAGMENT_SHADER,f]]){const h=g.createShader(t);g.shaderSource(h,s);g.compileShader(h);if(!g.getShaderParameter(h,g.COMPILE_STATUS))throw new Error(g.getShaderInfoLog(h));g.attachShader(p,h)}g.linkProgram(p);if(!g.getProgramParameter(p,g.LINK_STATUS))throw new Error(g.getProgramInfoLog(p));const u={},n=g.getProgramParameter(p,g.ACTIVE_UNIFORMS);for(let i=0;i<n;i++){const k=g.getActiveUniform(p,i).name.replace('[0]','');u[k]=g.getUniformLocation(p,k)}return{p,u}};
    this.main=prog(VS,FS);this.sky=prog(SVS,SKY);this.glow=prog(GVS,GFS);this.pts=prog(PVS,PFS);this.none=g.createVertexArray();
    const q=new Float32Array(420*4);let s=7;const R=()=>(s=(s*16807)%2147483647)/2147483647;for(let i=0;i<420;i++){q[i*4]=R();q[i*4+1]=R();q[i*4+2]=R();q[i*4+3]=i<220?0:1}
    this.pv=g.createVertexArray();g.bindVertexArray(this.pv);g.bindBuffer(g.ARRAY_BUFFER,g.createBuffer());g.bufferData(g.ARRAY_BUFFER,q,g.STATIC_DRAW);g.enableVertexAttribArray(0);g.vertexAttribPointer(0,4,g.FLOAT,false,0,0);g.bindVertexArray(null);return true},
  ink:[.030,.028,.036],bone:[.90,.87,.79],hot:[1,.66,.22],
  /** Puts a mesh on the card. live: its corners change every frame. */
  up(m,live){const g=this.g,o={n:m.i.length,va:g.createVertexArray(),vb:g.createBuffer(),d:live?new Float32Array(m.v):null};g.bindVertexArray(o.va);g.bindBuffer(g.ARRAY_BUFFER,o.vb);g.bufferData(g.ARRAY_BUFFER,o.d||new Float32Array(m.v),live?g.DYNAMIC_DRAW:g.STATIC_DRAW);
    let a=0;[3,3,2,2].forEach((n,k)=>{g.enableVertexAttribArray(k);g.vertexAttribPointer(k,n,g.FLOAT,false,40,a);a+=n*4});g.bindBuffer(g.ELEMENT_ARRAY_BUFFER,g.createBuffer());g.bufferData(g.ELEMENT_ARRAY_BUFFER,m.n>65535?new Uint32Array(m.i):new Uint16Array(m.i),g.STATIC_DRAW);o.t=m.n>65535?g.UNSIGNED_INT:g.UNSIGNED_SHORT;g.bindVertexArray(null);return o},
  fresh(o){const g=this.g;g.bindBuffer(g.ARRAY_BUFFER,o.vb);g.bufferSubData(g.ARRAY_BUFFER,0,o.d)},
  /** S: {eye,yaw,pit,rol,fov,t,boil,amb,lamps:[[x,y,z,w]..6],torch:[x,y,z,w],tdir:[x,y,z,cos],van,vdir,open,dust, list:[{o,m}]} */
  draw(S,w,h,px){const g=this.g,vp=M4.mul(M4.persp(S.fov,w/h,.06,120),M4.view(S.eye[0],S.eye[1],S.eye[2],S.yaw,S.pit,S.rol));this.vp=vp;
    g.viewport(0,0,w,h);g.clearColor(0,0,0,1);g.clear(g.COLOR_BUFFER_BIT|g.DEPTH_BUFFER_BIT);g.enable(g.DEPTH_TEST);g.depthFunc(g.LEQUAL);g.disable(g.BLEND);g.depthMask(true);
    const set=(P,o)=>{g.useProgram(P.p);for(const k in o){const l=P.u[k];if(l===undefined)continue;const v=o[k];if(typeof v==='number')g.uniform1f(l,v);else if(v.length===16)g.uniformMatrix4fv(l,false,v);else if(k==='uL')g.uniform4fv(l,v);else g['uniform'+v.length+'fv'](l,v)}};
    const L=this.La||(this.La=new Float32Array(24));for(let i=0;i<6;i++)for(let k=0;k<4;k++)L[i*4+k]=S.lamps[i]?S.lamps[i][k]:0;
    const all=this.all||(this.all={});Object.assign(all,{uVP:vp,uEye:S.eye,uPx:px,uBoil:S.boil,uT:S.t,uAmb:S.amb,uL:L,uTo:S.torch,uTd:S.tdir,uVa:S.van,uVd:S.vdir,uInk:this.ink,uBone:this.bone,uHot:this.hot,uOpen:S.open,uMo:M4.I});
    set(this.main,all);for(const k of S.list){if(!k.o.n)continue;g.uniformMatrix4fv(this.main.u.uMo,false,k.m||M4.I);g.bindVertexArray(k.o.va);g.drawElements(g.TRIANGLES,k.o.n,k.o.t,0)}
    g.bindVertexArray(this.none);const ta=Math.tan(S.fov/2),v=M4.view(0,0,0,S.yaw,S.pit,S.rol),iv=new Float32Array([v[0],v[4],v[8],0,v[1],v[5],v[9],0,v[2],v[6],v[10],0,0,0,0,1]);set(this.sky,{uIV:iv,uTan:[ta*w/h,ta],uPx:px,uBoil:S.boil,uT:S.t,uInk:this.ink,uBone:this.bone,uAmb:S.amb});g.drawArrays(g.TRIANGLES,0,3);
    g.enable(g.BLEND);g.blendFunc(g.ONE,g.ONE);g.depthMask(false);set(this.glow,{uVP:vp,uR:[iv[0],iv[1],iv[2]],uUp:[iv[4],iv[5],iv[6]],uHot:this.hot,uBoil:S.boil,uPx:px});
    for(const k of S.glows||[]){const d=Math.hypot(k[0]-S.eye[0],k[1]-S.eye[1],k[2]-S.eye[2])||1,b=.25/d;/* a little toward the eye, so that the bulb does not hide its own light */g.uniform3f(this.glow.u.uC,k[0]+(S.eye[0]-k[0])*b,k[1]+(S.eye[1]-k[1])*b,k[2]+(S.eye[2]-k[2])*b);g.uniform1f(this.glow.u.uS,k[4]);g.uniform1f(this.glow.u.uA,k[3]);g.drawArrays(g.TRIANGLE_STRIP,0,4)}
    g.bindVertexArray(this.pv);set(this.pts,{uVP:vp,uEye:S.eye,uTo:S.torch,uTd:S.tdir,uL0:S.near||[0,0,0,0],uT:S.t,uDust:S.dust,uPx:px,uH:h/px,uBone:this.bone});g.drawArrays(g.POINTS,0,420);g.bindVertexArray(null);g.depthMask(true);g.disable(g.BLEND)}
};
