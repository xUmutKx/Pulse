'use strict';
// Erlik's Gate: small WebGL kit (maths, mesh building, ink shaders, sprite batch)
const TR=(navigator.language||'').startsWith('tr'),t=(en,tr)=>TR?tr:en;
const PI=Math.PI,TAU=PI*2,sin=Math.sin,cos=Math.cos,abs=Math.abs,min=Math.min,max=Math.max,hyp=Math.hypot,flr=Math.floor,sqrt=Math.sqrt;
const clamp=(v,a=0,b=1)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,smooth=k=>{k=clamp(k);return k*k*(3-2*k)};
const rnd=(a=1,b)=>b===undefined?Math.random()*a:a+Math.random()*(b-a),pick=a=>a[flr(Math.random()*a.length)];
const angd=(a,b)=>{let d=(b-a)%TAU;if(d>PI)d-=TAU;if(d<-PI)d+=TAU;return d};
function rng(s){return()=>{s|=0;s=s+0x6D2B79F5|0;let x=Math.imul(s^s>>>15,1|s);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296}}
const hex=h=>{h=h.replace('#','');if(h.length===3)h=h.replace(/./g,'$&$&');return[parseInt(h.slice(0,2),16)/255,parseInt(h.slice(2,4),16)/255,parseInt(h.slice(4,6),16)/255]};
const V={sub:(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]],add:(a,b)=>[a[0]+b[0],a[1]+b[1],a[2]+b[2]],mul:(a,k)=>[a[0]*k,a[1]*k,a[2]*k],
 cross:(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],dot:(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],
 len:a=>hyp(a[0],a[1],a[2]),norm:a=>{const l=hyp(a[0],a[1],a[2])||1;return[a[0]/l,a[1]/l,a[2]/l]},lerp:(a,b,k)=>[lerp(a[0],b[0],k),lerp(a[1],b[1],k),lerp(a[2],b[2],k)]};
// 4x4 column major
const M4={mul(a,b,o=new Float32Array(16)){for(let c=0;c<4;c++)for(let r=0;r<4;r++)o[c*4+r]=a[r]*b[c*4]+a[4+r]*b[c*4+1]+a[8+r]*b[c*4+2]+a[12+r]*b[c*4+3];return o},
 persp(f,as,n,fa){const s=1/Math.tan(f/2),o=new Float32Array(16);o[0]=s/as;o[5]=s;o[10]=(fa+n)/(n-fa);o[11]=-1;o[14]=2*fa*n/(n-fa);return o},
 look(e,c,u){const z=V.norm(V.sub(e,c)),x=V.norm(V.cross(u,z)),y=V.cross(z,x);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,-V.dot(x,e),-V.dot(y,e),-V.dot(z,e),1])}};
// rotation Ry*Rx*Rz as row-major 3x3
function rot3(x,y,z){const cx=cos(x),sx=sin(x),cy=cos(y),sy=sin(y),cz=cos(z),sz=sin(z);
 return[cy*cz+sy*sx*sz,-cy*sz+sy*sx*cz,sy*cx,cx*sz,cx*cz,-sx,-sy*cz+cy*sx*sz,sy*sz+cy*sx*cz,cy*cx]}
const m3v=(m,v)=>[m[0]*v[0]+m[1]*v[1]+m[2]*v[2],m[3]*v[0]+m[4]*v[1]+m[5]*v[2],m[6]*v[0]+m[7]*v[1]+m[8]*v[2]];

// ---------- mesh building ----------
const MAT={cloth:0,metal:60,sway:0,tex:120,glow:255};
class Mesh{
 constructor(){this.P=[];this.N=[];this.C=[];this.B=[];this.I=[];this.n=0;this.flat=false}
 v(p,n,c,m,b0,b1,w,s){this.P.push(p[0],p[1],p[2]);this.N.push(n[0],n[1],n[2]);this.C.push(c[0]*255,c[1]*255,c[2]*255,m||0);this.B.push(b0|0,b1|0,(w||0)*255,(s||0)*255);return this.n++}
 // rings: [{p,rx,rz,b,b1,w,c}] , o:{n,ref,c,m,b,shape(a,i),cap}
 tube(rings,o={}){const n=o.n||8,ref=o.ref||[0,0,1],R=rings.length,base=this.n,ps=[];
  const full=o.arc===undefined,arc=o.arc||TAU,a0=o.a0||0,nn=full?n:n+1;
  let pu=null;
  for(let i=0;i<R;i++){const a=rings[max(0,i-1)].p,b=rings[min(R-1,i+1)].p;let T=V.norm(V.sub(b,a));let u=V.cross(T,ref);if(V.len(u)<.05)u=pu||[1,0,0];u=V.norm(u);pu=u;const w=V.norm(V.cross(u,T));
   const r=rings[i],row=[];for(let j=0;j<nn;j++){const an=a0+j/n*arc,k=o.shape?o.shape(an,i/(R-1),i):1,cx=cos(an)*r.rx*k,cz=sin(an)*(r.rz===undefined?r.rx:r.rz)*k;row.push([r.p[0]+u[0]*cx+w[0]*cz,r.p[1]+u[1]*cx+w[1]*cz,r.p[2]+u[2]*cx+w[2]*cz])}ps.push(row)}
  const flip=o.flip?-1:1;
  for(let i=0;i<R;i++)for(let j=0;j<nn;j++){const jp=full?(j+1)%n:min(nn-1,j+1),jm=full?(j+n-1)%n:max(0,j-1);const du=V.sub(ps[i][jp],ps[i][jm]),dv=V.sub(ps[min(R-1,i+1)][j],ps[max(0,i-1)][j]);let N=V.cross(du,dv);
   if(V.len(N)<1e-7){N=V.sub(ps[i][j],rings[i].p);if(V.len(N)<1e-6)N=i?V.sub(rings[i].p,rings[i-1].p):V.sub(rings[0].p,rings[1].p)}
   N=V.mul(V.norm(N),-flip);const out=V.sub(ps[i][j],rings[i].p);if(!o.open&&V.dot(N,out)<-1e-6)N=V.mul(N,-1);
   const r=rings[i];this.v(ps[i][j],N,r.c||o.c||[1,1,1],r.m!==undefined?r.m:o.m,r.b!==undefined?r.b:o.b,r.b1!==undefined?r.b1:(r.b!==undefined?r.b:o.b),r.w,r.s)}
  for(let i=0;i<R-1;i++)for(let j=0;j<(full?n:n);j++){const j2=full?(j+1)%n:j+1,a=base+i*nn+j,b=base+i*nn+j2,c=base+(i+1)*nn+j,d=base+(i+1)*nn+j2;this.I.push(a,c,b,b,c,d);if(o.open)this.I.push(a,b,c,b,d,c)}
  if(full&&o.cap!==false){for(const e of[0,R-1]){const r=rings[e];if(r.rx<1e-3)continue;const nr=V.norm(e?V.sub(r.p,rings[e-1].p):V.sub(r.p,rings[1].p));const st=this.n;for(let j=0;j<n;j++)this.v(ps[e][j],nr,r.c||o.c||[1,1,1],r.m!==undefined?r.m:o.m,r.b!==undefined?r.b:o.b,r.b1!==undefined?r.b1:(r.b!==undefined?r.b:o.b),r.w,r.s);
   for(let j=1;j<n-1;j++)e?this.I.push(st,st+j+1,st+j):this.I.push(st,st+j,st+j+1)}}
  return this}
 // simple limb between two points with radii list
 limb(a,b,rs,o={}){return this.tube(rs.map((r,i)=>({p:V.lerp(a,b,i/(rs.length-1)),rx:Array.isArray(r)?r[0]:r,rz:Array.isArray(r)?r[1]:r})),o)}
 ball(c,rx,ry,rz,o={}){const n=o.n||8,m=o.r||6,R=o.rot?rot3(...o.rot):null,base=this.n;
  for(let i=0;i<=m;i++)for(let j=0;j<=n;j++){const f=i/m*PI,a=j/n*TAU;let q=[sin(f)*cos(a),cos(f),sin(f)*sin(a)],k=o.shape?o.shape(q):1,p=[q[0]*rx*k,q[1]*ry*k,q[2]*rz*k],N=V.norm([q[0]/rx,q[1]/ry,q[2]/rz]);if(R){p=m3v(R,p);N=m3v(R,N)}this.v(V.add(c,p),N,o.c||[1,1,1],o.m,o.b,o.b1===undefined?o.b:o.b1,o.w,o.s)}
  for(let i=0;i<m;i++)for(let j=0;j<n;j++){const a=base+i*(n+1)+j;this.I.push(a,a+1,a+n+1,a+1,a+n+2,a+n+1)}return this}
 // convex/extruded polygon plate: pts 2d (x,y) extruded along z by d, transformed
 plate(pts,d,o={}){const R=o.rot?rot3(...o.rot):null,c=o.p||[0,0,0],T=p=>V.add(c,R?m3v(R,p):p),K=n=>R?m3v(R,n):n,add=(p,n)=>this.v(T(p),K(n),o.c||[1,1,1],o.m,o.b,o.b1===undefined?o.b:o.b1,o.w,o.s);
  let ar=0;for(let i=0;i<pts.length;i++){const a=pts[i],b=pts[(i+1)%pts.length];ar+=a[0]*b[1]-b[0]*a[1]}if(ar<0)pts=pts.slice().reverse();
  const tri=earcut(pts);
  for(const s of[1,-1]){const st=this.n;for(const p of pts)add([p[0],p[1],s*d/2],[0,0,s]);for(let i=0;i<tri.length;i+=3)s>0?this.I.push(st+tri[i],st+tri[i+1],st+tri[i+2]):this.I.push(st+tri[i],st+tri[i+2],st+tri[i+1])}
  for(let i=0;i<pts.length;i++){const a=pts[i],b=pts[(i+1)%pts.length],n=V.norm([b[1]-a[1],a[0]-b[0],0]),st=this.n;add([a[0],a[1],d/2],n);add([b[0],b[1],d/2],n);add([b[0],b[1],-d/2],n);add([a[0],a[1],-d/2],n);this.I.push(st,st+2,st+1,st,st+3,st+2)}return this}
 box(c,sx,sy,sz,o={}){const x=sx/2,y=sy/2,k=o.taper===undefined?1:o.taper;return this.plate([[-x,-y],[x,-y],[x*k,y],[-x*k,y]],sz,{...o,p:c})}
 bake(){// hull normals: average over equal positions
  const n=this.n,H=new Float32Array(n*3),map=new Map();for(let i=0;i<n;i++){const k=(this.P[i*3]*500|0)+'_'+(this.P[i*3+1]*500|0)+'_'+(this.P[i*3+2]*500|0);let e=map.get(k);if(!e)map.set(k,e=[0,0,0,[]]);e[0]+=this.N[i*3];e[1]+=this.N[i*3+1];e[2]+=this.N[i*3+2];e[3].push(i)}
  for(const e of map.values()){const l=hyp(e[0],e[1],e[2])||1;for(const i of e[3]){H[i*3]=e[0]/l;H[i*3+1]=e[1]/l;H[i*3+2]=e[2]/l}}
  const buf=new ArrayBuffer(n*28),f=new Float32Array(buf),s=new Int8Array(buf),u=new Uint8Array(buf);
  for(let i=0;i<n;i++){f[i*7]=this.P[i*3];f[i*7+1]=this.P[i*3+1];f[i*7+2]=this.P[i*3+2];const o=i*28;for(let k=0;k<3;k++){s[o+12+k]=clamp(this.N[i*3+k],-1,1)*127;s[o+16+k]=H[i*3+k]*127}for(let k=0;k<4;k++){u[o+20+k]=clamp(this.C[i*4+k],0,255);u[o+24+k]=clamp(this.B[i*4+k],0,255)}}
  this.count=this.I.length;const big=n>65535;const idx=big?new Uint32Array(this.I):new Uint16Array(this.I);this.big=big;
  if(gl){this.vb=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,this.vb);gl.bufferData(gl.ARRAY_BUFFER,buf,gl.STATIC_DRAW);this.ib=gl.createBuffer();gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,this.ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,idx,gl.STATIC_DRAW)}
  this.P=this.N=this.C=this.B=this.I=null;return this}
 free(){if(gl&&this.vb){gl.deleteBuffer(this.vb);gl.deleteBuffer(this.ib)}this.vb=null}
}
function earcut(p){const n=p.length,ix=[...Array(n).keys()],out=[];if(n===4||n===3){let cvx=true;for(let i=0;i<n;i++){const a=p[i],b=p[(i+1)%n],c=p[(i+2)%n];if((b[0]-a[0])*(c[1]-b[1])-(b[1]-a[1])*(c[0]-b[0])<0)cvx=false}if(cvx){for(let i=1;i<n-1;i++)out.push(0,i,i+1);return out}}
 const cr=(a,b,c)=>(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);let g=0;while(ix.length>3&&g++<500){let ok=false;for(let i=0;i<ix.length;i++){const a=ix[(i+ix.length-1)%ix.length],b=ix[i],c=ix[(i+1)%ix.length];if(cr(p[a],p[b],p[c])<=1e-9)continue;let inn=false;for(const k of ix){if(k===a||k===b||k===c)continue;if(cr(p[a],p[b],p[k])>=0&&cr(p[b],p[c],p[k])>=0&&cr(p[c],p[a],p[k])>=0){inn=true;break}}if(inn)continue;out.push(a,b,c);ix.splice(i,1);ok=true;break}if(!ok)ix.splice(0,1)}if(ix.length===3)out.push(...ix);return out}

// ---------- GL ----------
let gl=null,cv=null;const MAXB=30;
const PR={};
const NOISE=`uniform sampler2D uNoise;`;
const LIGHT=`uniform vec4 uLP[5];uniform vec3 uLC[5];uniform vec3 uInk,uMain,uDark,uAcc,uRim,uFog;uniform float uTime;
vec3 pts(vec3 p,vec3 n,float nz){vec3 c=vec3(0.);for(int i=0;i<5;i++){vec3 d=uLP[i].xyz-p;float l=length(d);float a=max(0.,1.-l/uLP[i].w);a*=.45+.55*max(0.,dot(n,d/max(l,.01)));a+=(nz-.5)*.12*step(.02,a);c+=uLC[i]*(smoothstep(.16,.19,a)*.34+smoothstep(.42,.45,a)*.4+smoothstep(.7,.73,a)*.5);}return c;}`;
const SHD={
 ink:[`attribute vec3 aP;attribute vec3 aN,aH;attribute vec4 aC,aB;uniform mat4 uVP;uniform vec4 uB[${MAXB*3}];uniform vec4 uMode;uniform vec3 uL,uEye;uniform float uTime2;varying vec3 vN,vW,vR;varying vec4 vC;
 vec3 xf(int i,vec4 p){return vec3(dot(uB[i],p),dot(uB[i+1],p),dot(uB[i+2],p));}
 void main(){int a=int(aB.x*255.+.5)*3,b=int(aB.y*255.+.5)*3;vec4 p=vec4(aP,1.);vec3 h=uMode.x==1.?aH:aN;vec3 w=mix(xf(a,p),xf(b,p),aB.z),n=normalize(mix(xf(a,vec4(h,0.)),xf(b,vec4(h,0.)),aB.z));
 if(aB.w>0.)w.xz+=vec2(sin(uTime2*1.7+aP.x*.9+aP.z*1.3),cos(uTime2*1.3+aP.z*.8))*aB.w*.35;
 if(uMode.x==1.){float ds=distance(uEye,w);w+=n*uMode.y*ds;}
 if(uMode.x==2.){w-=uL*((w.y-uMode.z)/uL.y);w.y=uMode.z+.015;}
 vN=n;vW=w;vR=aP;vC=aC;gl_Position=uVP*vec4(w,1.);if(uMode.x==1.)gl_Position.z+=.0006*gl_Position.w;}`,
 `precision highp float;varying vec3 vN,vW,vR;varying vec4 vC;uniform vec4 uMode;uniform vec3 uL,uR,uEye;uniform vec4 uTint;uniform vec3 uRimC;uniform vec4 uTexK;uniform sampler2D uTile;${NOISE}${LIGHT}
 void main(){if(uMode.x==2.){gl_FragColor=vec4(uInk*.55,1.);return;}if(uMode.x==1.){gl_FragColor=vec4(uTexK.w>0.?uRimC:uInk*.35,1.);return;}
 vec3 N=normalize(vN),E=normalize(uEye-vW);float mt=vC.a*255.;
 float nz=texture2D(uNoise,vR.xy*uTexK.x+vR.z*uTexK.x*.7).r;
 float d=dot(N,uL)*.5+.5+(nz-.5)*.2;
 vec3 base=vC.rgb;float tl=1.;
 if(uTexK.y>0.&&mt<200.){vec3 q=vW*uTexK.y;vec4 tx=abs(N.y)>.6?texture2D(uTile,q.xz):texture2D(uTile,vec2((abs(N.x)>abs(N.z)?q.z:q.x),q.y));tl=tx.b;}
 d*=mix(1.,tl,.85);
 float K=uTexK.y>0.?0.:.055;float lit=smoothstep(.60+K,.62+K,d),mid=smoothstep(.43+K,.45+K,d);
 float ht=sin((vR.x-vR.y*1.6+vR.z*.6)*uTexK.z+nz*5.);float hatch=smoothstep(.1,.35,ht+(d-.36-K)*9.)*step(.33+K,d);
 mid=max(mid,hatch*.85);
 vec3 dk=base*mix(uDark,vec3(.5),.45)*.95+uDark*.06;
 vec3 c=mix(uInk*.6,dk,mid);c=mix(c,base,lit);
 if(mt>30.&&mt<90.){float sp=dot(reflect(-E,N),normalize(uL+vec3(0.,.3,0.)));c=mix(c,vec3(1.),smoothstep(.72,.75,sp+(nz-.5)*.1)*(uTexK.y>0.?.25:.85));}
 c+=pts(vW,N,nz)*(base*.9+.1)*mix(.6,1.,mid);
 float fr=1.-max(0.,dot(N,E));float rm=smoothstep(.50,.54,fr*max(0.,dot(N,uR)*.75+.45)+(nz-.5)*.06);
 c=mix(c,uRimC,rm*uMode.w*(uTexK.y>0.?.55*tl:1.));
 if(mt>200.)c=base*(1.05+.12*sin(uTime*3.+vR.x*3.));
 c=mix(c,uTint.rgb,uTint.a);
 float fg=clamp((-vW.y-.3)*.16,0.,1.);fg=max(fg,uTexK.y>0.?smoothstep(6.5,13.,vW.y+(nz-.5)*3.):0.);c=mix(c,uFog,fg);
 gl_FragColor=vec4(c,1.);}`],
 floor:[`attribute vec3 aP;uniform mat4 uVP;varying vec3 vW;void main(){vW=aP;gl_Position=uVP*vec4(aP,1.);}`,
 `precision highp float;varying vec3 vW;uniform sampler2D uTile,uDecal;uniform vec4 uRoom;uniform vec4 uDec;uniform float uTS;uniform vec3 uMain2;${NOISE}${LIGHT}
 void main(){vec2 p=vW.xz;float nz=texture2D(uNoise,p*.09).r,nf=texture2D(uNoise,p*.37).r;vec4 tx=texture2D(uTile,p*uTS);
 vec2 q=abs(p-uRoom.xy)/uRoom.zw;float e=max(q.x,q.y);float l=1.02-e*e*.62-.25*length(q)*.5+(nz-.5)*.62+(nf-.5)*.18;
 vec3 lt=pts(vec3(p.x,.2,p.y),vec3(0.,1.,0.),nz);
 float s1=smoothstep(.36,.38,l),s2=smoothstep(.60,.62,l),s3=smoothstep(.92,.94,l);
 vec3 c=mix(uInk,uDark,s1*.95);c=mix(c,uMain*.62,s2);c=mix(c,uMain*.86,s3*.7);
 c*=mix(.25,1.12,tx.r);c=mix(c,uAcc*(.35+.65*s2),tx.g*.75*s1);
 vec2 dq=(p-uDec.xy)/uDec.z*.5+.5;if(uDec.z>0.&&dq.x>0.&&dq.y>0.&&dq.x<1.&&dq.y<1.){vec4 dc=texture2D(uDecal,dq);float w=dc.a*smoothstep(.25,.5,nz+nf*.35+.1);c=mix(c,mix(uInk,mix(uMain2,uAcc,dc.g),dc.r)*(.45+.6*s2),w*.92);}
 c+=lt*mix(.25,1.,tx.r)*.85;
 gl_FragColor=vec4(c,1.);}`],
 abyss:[`attribute vec3 aP;uniform mat4 uVP;varying vec3 vW;void main(){vW=aP;gl_Position=uVP*vec4(aP,1.);}`,
 `precision highp float;varying vec3 vW;uniform float uKind;uniform vec3 uCam;${NOISE}${LIGHT}
 void main(){vec2 p=vW.xz;vec2 a=vec2((p.x-p.y),(p.x+p.y))*.7071;vec3 c=uFog;float far=length(p-uCam.xz);
 float n1=texture2D(uNoise,a*vec2(.018,.05)+vec2(uTime*.006,uTime*.012)).r,n2=texture2D(uNoise,a*vec2(.05,.09)-vec2(uTime*.01,-uTime*.02)+n1*.25).r;
 float r=n1*.6+n2*.4;
 if(uKind<.5){float k=abs(r-.5);c=mix(uInk,uDark*.75,smoothstep(.47,.49,r));c=mix(c,uMain*.9,smoothstep(.04,.034,k));c=mix(c,uAcc,smoothstep(.016,.011,k));}
 else if(uKind<1.5){float w=texture2D(uNoise,a*vec2(.03,.16)+vec2(0.,uTime*.03)).r*.6+n2*.4;c=mix(uInk,uDark*.7,smoothstep(.42,.44,w));c=mix(c,uMain*.55,smoothstep(.56,.575,w));c=mix(c,uAcc*.8,smoothstep(.655,.665,w));}
 else if(uKind<2.5){c=mix(uDark*.45,uDark*.95,smoothstep(.44,.46,r));c=mix(c,uMain*.7,smoothstep(.55,.565,r));c=mix(c,uMain,smoothstep(.64,.655,r));}
 else{c=mix(uInk,uDark*.6,smoothstep(.5,.52,r));c=mix(c,uMain*.45,smoothstep(.6,.61,r));vec2 g=floor(p*1.6);vec2 h=fract(sin(vec2(dot(g,vec2(12.98,78.23)),dot(g,vec2(39.34,11.13))))*43758.5);vec2 f=fract(p*1.6)-.5-(h-.5)*.6;float st=step(.86,h.x)*smoothstep(.09,.05,abs(f.x)+abs(f.y))*(.6+.4*sin(uTime*2.+h.y*20.));c=mix(c,mix(uAcc,vec3(1.),.5),st);}
 c=mix(c,uFog,smoothstep(14.,34.,far));gl_FragColor=vec4(c,1.);}`],
 fx:[`attribute vec3 aP;attribute vec2 aU;attribute vec4 aC;uniform mat4 uVP;uniform float uOff;varying vec2 vU;varying vec4 vC;void main(){vU=aU;vC=aC;gl_Position=uVP*vec4(aP,1.);gl_Position.z-=uOff*gl_Position.w;}`,
 `precision mediump float;varying vec2 vU;varying vec4 vC;uniform sampler2D uTile;void main(){vec4 t=texture2D(uTile,vU);gl_FragColor=vec4(t.rgb*vC.rgb,t.a*vC.a);}`],
 vig:[`attribute vec3 aP;varying vec2 vU;void main(){vU=aP.xy;gl_Position=vec4(aP.xy,0.,1.);}`,
 `precision mediump float;varying vec2 vU;uniform vec4 uV;uniform vec4 uFade;${NOISE}void main(){vec2 q=vU*vU;float n=texture2D(uNoise,vU*vec2(.7,.5)+uV.y).r;float v=max(q.x,q.y)*.75+.35*q.x*q.y+(n-.5)*.35;float a=smoothstep(.72,.75,v)*.55+smoothstep(.88,.9,v)*.45;vec3 c=uV.x>0.?vec3(.9,.05,.12)*0.+vec3(.62,.02,.08):vec3(0.);a=max(a*mix(.75,1.,uV.x),uV.x*smoothstep(.35,.75,v)*.6);
 float f=uFade.a;float w=smoothstep(f*1.5-.3,f*1.5-.25,(vU.x*.35+vU.y*.25+.6)*.7+n*.35);float k=f<=0.?0.:f>=1.?1.:1.-w;gl_FragColor=mix(vec4(c*a,a),vec4(uFade.rgb,1.),k);}`]
};
function prog(vs,fs){const p=gl.createProgram();for(const[ty,s]of[[gl.VERTEX_SHADER,vs],[gl.FRAGMENT_SHADER,fs]]){const h=gl.createShader(ty);gl.shaderSource(h,s);gl.compileShader(h);if(!gl.getShaderParameter(h,gl.COMPILE_STATUS))throw new Error(gl.getShaderInfoLog(h)+s.slice(0,80));gl.attachShader(p,h)}
 ['aP','aN','aH','aC','aB','aU'].forEach((a,i)=>gl.bindAttribLocation(p,i,a));gl.linkProgram(p);if(!gl.getProgramParameter(p,gl.LINK_STATUS))throw new Error(gl.getProgramInfoLog(p));
 const u={};const n=gl.getProgramParameter(p,gl.ACTIVE_UNIFORMS);for(let i=0;i<n;i++){const a=gl.getActiveUniform(p,i),nm=a.name.replace('[0]','');u[nm]=gl.getUniformLocation(p,a.name)}return{p,u}}
function texFrom(c,o={}){const x=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,x);gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL,o.pre?1:0);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,c);gl.generateMipmap(gl.TEXTURE_2D);
 gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR_MIPMAP_LINEAR);const w=o.clamp?gl.CLAMP_TO_EDGE:gl.REPEAT;gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,w);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,w);
 const ex=gl.getExtension('EXT_texture_filter_anisotropic');if(ex)gl.texParameterf(gl.TEXTURE_2D,ex.TEXTURE_MAX_ANISOTROPY_EXT,4);return x}
const mkc=(w,h=w)=>{const c=document.createElement('canvas');c.width=w;c.height=h;return c};
function noiseTex(){const S=256,c=mkc(S),g=c.getContext('2d'),im=g.createImageData(S,S),R=rng(7),lay=[];
 for(const f of[4,8,16,32,64]){const a=new Float32Array(f*f);for(let i=0;i<a.length;i++)a[i]=R();lay.push([f,a])}
 const vals=new Float32Array(S*S);let lo=9,hi=-9;for(let y=0;y<S;y++)for(let x=0;x<S;x++){let v=0,w=1,tw=0;for(const[f,a]of lay){const u=x/S*f,q=y/S*f,i=flr(u),j=flr(q),s=smooth(u-i),z=smooth(q-j),A=(p,r)=>a[(r%f)*f+p%f];v+=w*lerp(lerp(A(i,j),A(i+1,j),s),lerp(A(i,j+1),A(i+1,j+1),s),z);tw+=w;w*=.62}v/=tw;vals[y*S+x]=v;lo=min(lo,v);hi=max(hi,v)}
 for(let i=0;i<S*S;i++){const v=clamp((vals[i]-lo)/(hi-lo))*255;im.data[i*4]=im.data[i*4+1]=im.data[i*4+2]=v;im.data[i*4+3]=255}g.putImageData(im,0,0);return texFrom(c)}

const FXMAX=5000;
const Fx={n:0,f:null,u:null,buf:null,
 init(){this.ab=new ArrayBuffer(FXMAX*4*24);this.f=new Float32Array(this.ab);this.u=new Uint8Array(this.ab);this.buf=gl.createBuffer();const ix=new Uint16Array(FXMAX*6);for(let i=0;i<FXMAX;i++){const b=i*4;ix.set([b,b+1,b+2,b,b+2,b+3],i*6)}this.ib=gl.createBuffer();gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,this.ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);gl.bindBuffer(gl.ARRAY_BUFFER,this.buf);gl.bufferData(gl.ARRAY_BUFFER,this.ab.byteLength,gl.DYNAMIC_DRAW)},
 // corners a,b,c,d ; uv rect
 raw(a,b,c,d,u0,v0,u1,v1,col,al,add){if(this.n>=FXMAX)return;const o=this.n*4,k=al*255,A=(add?0:al)*255,r=clamp(col[0]*k,0,255),g=clamp(col[1]*k,0,255),bl=clamp(col[2]*k,0,255),P=[a,b,c,d],U=[u0,v1,u1,v1,u1,v0,u0,v0];for(let i=0;i<4;i++){const q=(o+i)*6,p=P[i];this.f[q]=p[0];this.f[q+1]=p[1];this.f[q+2]=p[2];this.f[q+3]=U[i*2];this.f[q+4]=U[i*2+1];const z=(o+i)*24+20;this.u[z]=r;this.u[z+1]=g;this.u[z+2]=bl;this.u[z+3]=A}this.n++},
 cell(i){const x=i&15,y=i>>4,e=.001;return[x/16+e,y/8+e*2,(x+1)/16-e,(y+1)/8-e*2]},
 // billboard
 spr(i,x,y,z,s,col,al=1,add=false,rot=0,sy=0){const R=Cam.r,U=Cam.u,c=cos(rot)*s,n=sin(rot)*s,hy=sy||s,c2=cos(rot)*hy,n2=sin(rot)*hy,ax=[R[0]*c+U[0]*n,R[1]*c+U[1]*n,R[2]*c+U[2]*n],ay=[-R[0]*n2+U[0]*c2,-R[1]*n2+U[1]*c2,-R[2]*n2+U[2]*c2],e=this.cell(i);
  this.raw([x-ax[0]-ay[0],y-ax[1]-ay[1],z-ax[2]-ay[2]],[x+ax[0]-ay[0],y+ax[1]-ay[1],z+ax[2]-ay[2]],[x+ax[0]+ay[0],y+ax[1]+ay[1],z+ax[2]+ay[2]],[x-ax[0]+ay[0],y-ax[1]+ay[1],z-ax[2]+ay[2]],e[0],e[1],e[2],e[3],col,al,add)},
 // lying on the ground
 gnd(i,x,z,s,col,al=1,add=false,rot=0,sz=0,y=.04){const c=cos(rot)*s,n=sin(rot)*s,q=sz||s,c2=cos(rot)*q,n2=sin(rot)*q,e=this.cell(i);this.raw([x-c-n2,y,z+n-c2],[x+c-n2,y,z-n-c2],[x+c+n2,y,z-n+c2],[x-c+n2,y,z+n+c2],e[0],e[1],e[2],e[3],col,al,add)},
 // stretched line between points
 line(i,a,b,w,col,al=1,add=false){const d=V.sub(b,a),s=V.mul(V.norm(V.cross(d,Cam.f)),w),e=this.cell(i);this.raw(V.sub(a,s),V.sub(b,s),V.add(b,s),V.add(a,s),e[0],e[1],e[2],e[3],col,al,add)},
 // brush arc: centre, radii, angles, sweep progress; v row of the brush strip
 arc(x,y,z,r0,r1,a0,a1,col,al,add,row=0,tilt=0){const n=max(6,flr(abs(a1-a0)*6));const vv=(6+row)/8+.002,v2=(7+row)/8-.002;for(let i=0;i<n;i++){const f=i/n,g=(i+1)/n,p=lerp(a0,a1,f),q=lerp(a0,a1,g),P=(a,r)=>[x+sin(a)*r,y+tilt*r*sin(a-(a0+a1)/2),z+cos(a)*r];this.raw(P(p,r0),P(q,r0),P(q,r1),P(p,r1),f,vv,g,v2,col,al,add)}}
};
const Cam={eye:[0,0,0],r:[1,0,0],u:[0,1,0],f:[0,0,1],vp:new Float32Array(16),tx:0,tz:0,ty:.9,dist:26,shake:0,yaw:PI/4,pitch:.86,fov:.42};
const LK={L:V.norm([-.35,1.15,.62]),R:V.norm([.35,.45,-.85])};
const Lights=[];// {x,y,z,r,c}
const Glx={n:0,t:0,w:0,h:0,pal:null,
 init(canvas){cv=canvas;gl=cv.getContext('webgl',{antialias:true,alpha:false,powerPreference:'high-performance',preserveDrawingBuffer:false});if(!gl)return false;gl.getExtension('OES_element_index_uint');for(const k in SHD)PR[k]=prog(...SHD[k]);this.noise=noiseTex();Fx.init();this.quad=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,this.quad);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-1,-1,0,3,-1,0,-1,3,0]),gl.STATIC_DRAW);this.white=texFrom((()=>{const c=mkc(4),g=c.getContext('2d');g.fillStyle='#fff';g.fillRect(0,0,4,4);return c})());gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL,0);return true},
 size(q=1){const d=min(devicePixelRatio||1,2)*q,w=max(2,cv.clientWidth*d|0),h=max(2,cv.clientHeight*d|0);if(cv.width!==w||cv.height!==h){cv.width=w;cv.height=h}this.w=w;this.h=h},
 cam(){const as=this.w/this.h,c=Cam;const port=as<1;c.fov=.42;const wantW=port?9.0:0,wantH=port?0:8.6;let ds;if(port)ds=wantW/2/(Math.tan(c.fov/2)*as);else ds=wantH/2/Math.tan(c.fov/2);ds*=c.zoom||1;c.dist=ds;
  const s=c.shake,ox=(Math.random()-.5)*s,oz=(Math.random()-.5)*s,cp=cos(c.pitch),sp=sin(c.pitch),tg=[c.tx+ox,c.ty,c.tz+oz],e=[tg[0]+sin(c.yaw)*cp*ds,tg[1]+sp*ds,tg[2]+cos(c.yaw)*cp*ds];c.eye=e;const v=M4.look(e,tg,[0,1,0]),p=M4.persp(c.fov,as,ds*.35,ds*2.6+30);M4.mul(p,v,c.vp);c.r=[v[0],v[4],v[8]];c.u=[v[1],v[5],v[9]];c.f=[v[2],v[6],v[10]]},
 common(P){const u=P.u,p=this.pal;gl.useProgram(P.p);if(u.uVP)gl.uniformMatrix4fv(u.uVP,false,Cam.vp);const s=(n,v)=>u[n]&&gl.uniform3fv(u[n],v);s('uInk',p.ink);s('uMain',p.main);s('uDark',p.dark);s('uAcc',p.acc);s('uRim',p.rim);s('uFog',p.fog);s('uL',LK.L);s('uR',LK.R);s('uEye',Cam.eye);
  if(u.uTime)gl.uniform1f(u.uTime,this.t%1000);if(u.uTime2)gl.uniform1f(u.uTime2,this.t%1000);if(u.uLP){const a=this.la||(this.la=new Float32Array(20)),b=this.lb||(this.lb=new Float32Array(15));a.fill(0);b.fill(0);
   Lights.sort((x,y)=>hyp(x.x-Cam.tx,x.z-Cam.tz)-hyp(y.x-Cam.tx,y.z-Cam.tz));for(let i=0;i<5;i++){const l=Lights[i];a[i*4+3]=.001;if(!l)continue;a.set([l.x,l.y,l.z,l.r],i*4);b.set(l.c,i*3)}gl.uniform4fv(u.uLP,a);gl.uniform3fv(u.uLC,b)}
  if(u.uNoise){gl.activeTexture(gl.TEXTURE1);gl.bindTexture(gl.TEXTURE_2D,this.noise);gl.uniform1i(u.uNoise,1)}if(u.uTile)gl.uniform1i(u.uTile,0);gl.activeTexture(gl.TEXTURE0)},
 attrs(m){gl.bindBuffer(gl.ARRAY_BUFFER,m.vb);gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,m.ib);for(let i=0;i<5;i++)gl.enableVertexAttribArray(i);gl.disableVertexAttribArray(5);gl.vertexAttribPointer(0,3,gl.FLOAT,false,28,0);gl.vertexAttribPointer(1,3,gl.BYTE,true,28,12);gl.vertexAttribPointer(2,3,gl.BYTE,true,28,16);gl.vertexAttribPointer(3,4,gl.UNSIGNED_BYTE,true,28,20);gl.vertexAttribPointer(4,4,gl.UNSIGNED_BYTE,true,28,24)},
 pos3(b){gl.bindBuffer(gl.ARRAY_BUFFER,b);for(let i=1;i<6;i++)gl.disableVertexAttribArray(i);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,3,gl.FLOAT,false,12,0)},
 begin(){gl.viewport(0,0,this.w,this.h);const f=this.pal.fog;gl.clearColor(f[0],f[1],f[2],1);gl.enable(gl.DEPTH_TEST);gl.depthMask(true);gl.disable(gl.BLEND);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);gl.enable(gl.CULL_FACE)},
 // items: {m,bones(Float32Array),tint,rim,ol,y,tex}
 pass(items,mode){const P=PR.ink,u=P.u;this.common(P);gl.uniform4f(u.uB,1,0,0,0);gl.bindTexture(gl.TEXTURE_2D,this.tile||this.white);
  gl.cullFace(mode===1?gl.FRONT:gl.BACK);if(mode===2)gl.disable(gl.CULL_FACE);
  for(const it of items){if(mode===1&&!it.ol)continue;if(mode===2&&it.noSh)continue;const m=it.m;if(!m||!m.vb)continue;gl.uniform4fv(u.uB,it.bones);gl.uniform4f(u.uMode,mode,(it.ol||0),it.y||0,it.rimK===undefined?1:it.rimK);gl.uniform4f(u.uTexK,it.nk||.9,it.tex||0,it.hk||34,it.glowOl?1:0);const T=it.tint;gl.uniform4f(u.uTint,T?T[0]:0,T?T[1]:0,T?T[2]:0,T?T[3]:0);gl.uniform3fv(u.uRimC,it.rim||this.pal.rim);this.attrs(m);gl.drawElements(gl.TRIANGLES,m.count,m.big?gl.UNSIGNED_INT:gl.UNSIGNED_SHORT,0)}
  gl.enable(gl.CULL_FACE);gl.cullFace(gl.BACK)},
 fx(off=.0004){if(!Fx.n)return;const P=PR.fx;this.common(P);gl.uniform1f(P.u.uOff,off);gl.bindTexture(gl.TEXTURE_2D,this.atlas);gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);gl.depthMask(false);gl.disable(gl.CULL_FACE);gl.bindBuffer(gl.ARRAY_BUFFER,Fx.buf);gl.bufferSubData(gl.ARRAY_BUFFER,0,Fx.f.subarray(0,Fx.n*24));gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,Fx.ib);
  for(let i=0;i<6;i++)gl.disableVertexAttribArray(i);gl.enableVertexAttribArray(0);gl.enableVertexAttribArray(5);gl.enableVertexAttribArray(3);gl.vertexAttribPointer(0,3,gl.FLOAT,false,24,0);gl.vertexAttribPointer(5,2,gl.FLOAT,false,24,12);gl.vertexAttribPointer(3,4,gl.UNSIGNED_BYTE,true,24,20);gl.drawElements(gl.TRIANGLES,Fx.n*6,gl.UNSIGNED_SHORT,0);gl.depthMask(true);gl.disable(gl.BLEND);Fx.n=0},
 vig(red,fade,fc){const P=PR.vig;this.common(P);gl.uniform4f(P.u.uV,red||0,flr(this.t*4)*.13%1,0,0);gl.uniform4f(P.u.uFade,fc?fc[0]:0,fc?fc[1]:0,fc?fc[2]:0,fade||0);gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);gl.disable(gl.DEPTH_TEST);gl.disable(gl.CULL_FACE);this.pos3(this.quad);gl.drawArrays(gl.TRIANGLES,0,3);gl.disable(gl.BLEND)}
};
const IDB=(()=>{const a=new Float32Array(MAXB*12);for(let i=0;i<MAXB;i++){a[i*12]=1;a[i*12+5]=1;a[i*12+10]=1}return a})();
