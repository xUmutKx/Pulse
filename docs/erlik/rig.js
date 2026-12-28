'use strict';
// skeletons, poses, clips
const B={root:0,hips:1,spine:2,chest:3,neck:4,head:5,uaR:6,faR:7,haR:8,uaL:9,faL:10,haL:11,thR:12,shR:13,ftR:14,thL:15,shL:16,ftL:17,wR:18,wL:19,h1:20,h2:21,h3:22,skF:23,skB:24,skR:25,skL:26,s1:27,s2:28,x1:29};
const HPAR=[-1,0,1,2,3,4,3,6,7,3,9,10,1,12,13,1,15,16,8,11,5,20,21,1,1,1,1,1,27,5];
function humanPos(o={}){const s=o.s||1,w=(o.w||1),l=o.leg||1,a=o.armL||1,hy=.93*l,d=hy-.93;const P=[[0,0,0],[0,hy+.02,0],[0,1.12+d,0],[0,1.28+d,0],[0,1.48+d,0],[0,1.55+d,.01],
 [-.2*w,1.42+d,0],[-.215*w,1.42+d-.27*a,0],[-.225*w,1.42+d-.51*a,0],[.2*w,1.42+d,0],[.215*w,1.42+d-.27*a,0],[.225*w,1.42+d-.51*a,0],
 [-.095*(o.hw||1),hy,0],[-.1*(o.hw||1),hy*.52,0],[-.1*(o.hw||1),.08,0],[.095*(o.hw||1),hy,0],[.1*(o.hw||1),hy*.52,0],[.1*(o.hw||1),.08,0],
 [-.225*w,1.42+d-.58*a,.0],[.225*w,1.42+d-.58*a,.0],[0,1.66+d,-.1],[0,1.42+d,-.16],[0,1.18+d,-.17],[0,hy+.06,.1],[0,hy+.06,-.1],[-.13,hy+.06,0],[.13,hy+.06,0],[.13,hy+.1,-.08],[.16,hy-.16,-.1],[0,1.6+d,.05]];
 return P.map(p=>V.mul(p,s))}
class Rig{constructor(par,pos,mesh){this.par=par;this.pos=pos;this.mesh=mesh;this.n=par.length}}
class Actor{
 constructor(rig,extra){this.rig=rig;this.n=rig.n;this.a=new Float32Array(this.n*3);this.o=new Float32Array(this.n*3);this.W=new Float32Array(this.n*12);this.bones=new Float32Array(MAXB*12);this.extra=extra||[];this.sc=1;this.ph=0;this.clip=null;this.ct=0;this.sp=[0,0,0,0];this.sv=[0,0,0,0];this.run=0;this.tint=null}
 set(b,x,y,z){const a=this.a,i=b*3;a[i]=x;a[i+1]=y;a[i+2]=z}
 add(b,x,y,z){const a=this.a,i=b*3;a[i]+=x;a[i+1]+=y;a[i+2]+=z}
 solve(x,y,z,yaw,sc=this.sc,tiltx=0,tiltz=0,sy=1){const W=this.W,a=this.a,o=this.o,p=this.rig.pos,par=this.rig.par;
  for(let i=0;i<this.n;i++){const q=par[i],ax=a[i*3],ay=a[i*3+1],az=a[i*3+2],k=i*12;let R=(ax||ay||az)?rot3(ax,ay,az):null;
   if(q<0){const C=rot3(tiltx,yaw,tiltz),m=R?mm3(C,R):C;for(let r=0;r<3;r++){const f=r===1?sy:1;W[k+r*4]=m[r*3]*sc*f;W[k+r*4+1]=m[r*3+1]*sc*f;W[k+r*4+2]=m[r*3+2]*sc*f}W[k+3]=x+o[i*3]*sc;W[k+7]=y+o[i*3+1]*sc;W[k+11]=z+o[i*3+2]*sc;continue}
   const j=q*12,dx=p[i][0]-p[q][0]+o[i*3],dy=p[i][1]-p[q][1]+o[i*3+1],dz=p[i][2]-p[q][2]+o[i*3+2];
   for(let r=0;r<3;r++){const e=r*4,m0=W[j+e],m1=W[j+e+1],m2=W[j+e+2];W[k+e+3]=m0*dx+m1*dy+m2*dz+W[j+e+3];if(R){W[k+e]=m0*R[0]+m1*R[3]+m2*R[6];W[k+e+1]=m0*R[1]+m1*R[4]+m2*R[7];W[k+e+2]=m0*R[2]+m1*R[5]+m2*R[8]}else{W[k+e]=m0;W[k+e+1]=m1;W[k+e+2]=m2}}}
  this.skin()}
 skin(){const W=this.W,p=this.rig.pos,S=this.bones;for(let i=0;i<this.n;i++){const k=i*12,q=p[i];for(let r=0;r<3;r++){const e=k+r*4;S[e]=W[e];S[e+1]=W[e+1];S[e+2]=W[e+2];S[e+3]=W[e+3]-(W[e]*q[0]+W[e+1]*q[1]+W[e+2]*q[2])}}}
 at(b,l=[0,0,0]){const k=b*12,W=this.W;return[W[k]*l[0]+W[k+1]*l[1]+W[k+2]*l[2]+W[k+3],W[k+4]*l[0]+W[k+5]*l[1]+W[k+6]*l[2]+W[k+7],W[k+8]*l[0]+W[k+9]*l[1]+W[k+10]*l[2]+W[k+11]]}
}
function mm3(a,b){const o=new Array(9);for(let r=0;r<3;r++)for(let c=0;c<3;c++)o[r*3+c]=a[r*3]*b[c]+a[r*3+1]*b[3+c]+a[r*3+2]*b[6+c];return o}
const D=PI/180;
// clips: keys at t: {bone:[deg]} ; '_y' root offset y, '_l' root lean
const CL={
 slashR:[[0,{}],[.34,{chest:[4,-48,0],spine:[2,-22,0],uaR:[-78,-100,0],faR:[-30,0,0],wR:[60,0,0],uaL:[-30,40,20],faL:[-50,0,0],hips:[6,-14,0],thR:[18,0,-6],shR:[22,0,0],thL:[-32,0,4],shL:[34,0,0],_y:-.06}],[.5,{chest:[10,48,0],spine:[8,26,0],uaR:[-80,50,0],faR:[-4,0,0],wR:[82,0,0],uaL:[20,0,38],faL:[-50,0,0],hips:[10,14,0],thR:[30,0,-4],shR:[14,0,0],thL:[-46,0,4],shL:[44,0,0],_y:-.12}],[.72,{chest:[10,56,0],spine:[8,28,0],uaR:[-66,66,0],faR:[-20,0,0],wR:[82,0,0],uaL:[20,0,38],faL:[-50,0,0],hips:[8,12,0],thR:[26,0,-4],shR:[14,0,0],thL:[-40,0,4],shL:[40,0,0],_y:-.1}],[1,{}]],
 slashL:[[0,{}],[.3,{chest:[4,54,0],spine:[2,24,0],uaR:[-82,70,0],faR:[-40,0,0],wR:[60,0,0],uaL:[-20,0,30],faL:[-60,0,0],thL:[14,0,4],shL:[24,0,0],thR:[-34,0,-4],shR:[36,0,0],_y:-.06}],[.48,{chest:[8,-46,0],spine:[6,-26,0],uaR:[-84,-74,0],faR:[-2,0,0],wR:[84,0,0],uaL:[-40,30,20],faL:[-60,0,0],thL:[28,0,4],shL:[16,0,0],thR:[-46,0,-4],shR:[42,0,0],_y:-.12}],[.72,{chest:[8,-54,0],spine:[6,-28,0],uaR:[-74,-92,0],faR:[-12,0,0],wR:[84,0,0],uaL:[-40,30,20],faL:[-60,0,0],thL:[26,0,4],shL:[16,0,0],thR:[-40,0,-4],shR:[38,0,0],_y:-.1}],[1,{}]],
 over:[[0,{}],[.42,{chest:[-20,-12,0],spine:[-14,-6,0],uaR:[-186,-10,0],faR:[-60,0,0],wR:[30,0,0],uaL:[-180,10,0],faL:[-62,0,0],head:[14,0,0],thR:[16,0,-5],shR:[26,0,0],thL:[-26,0,5],shL:[20,0,0],_y:.02}],[.55,{chest:[34,6,0],spine:[26,0,0],hips:[14,0,0],uaR:[-62,14,0],faR:[-4,0,0],wR:[70,0,0],uaL:[-62,-14,0],faL:[-6,0,0],head:[-26,0,0],thR:[22,0,-6],shR:[30,0,0],thL:[-70,0,6],shL:[60,0,0],_y:-.2}],[.78,{chest:[34,6,0],spine:[24,0,0],hips:[14,0,0],uaR:[-56,14,0],faR:[-6,0,0],wR:[70,0,0],uaL:[-56,-14,0],faL:[-8,0,0],head:[-26,0,0],thR:[22,0,-6],shR:[30,0,0],thL:[-68,0,6],shL:[60,0,0],_y:-.2}],[1,{}]],
 thrust:[[0,{}],[.36,{chest:[4,-56,0],spine:[2,-24,0],uaR:[20,-30,-14],faR:[-96,0,0],wR:[82,30,0],uaL:[-70,-10,0],faL:[-40,0,0],head:[0,60,0],thR:[24,0,-8],shR:[30,0,0],thL:[-30,0,6],shL:[34,0,0],_y:-.1}],[.5,{chest:[16,30,0],spine:[12,20,0],uaR:[-88,-8,0],faR:[-2,0,0],wR:[90,0,0],uaL:[20,0,30],faL:[-50,0,0],head:[-14,-34,0],thR:[36,0,-6],shR:[10,0,0],thL:[-62,0,4],shL:[54,0,0],_y:-.17}],[.7,{chest:[16,28,0],spine:[12,18,0],uaR:[-86,-8,0],faR:[-8,0,0],wR:[90,0,0],uaL:[20,0,30],faL:[-50,0,0],head:[-14,-34,0],thR:[34,0,-6],shR:[10,0,0],thL:[-58,0,4],shL:[52,0,0],_y:-.16}],[1,{}]],
 punchR:[[0,{}],[.3,{chest:[8,-40,0],uaR:[24,0,-24],faR:[-110,0,0],uaL:[-60,-10,14],faL:[-90,0,0],thR:[16,0,-6],shR:[34,0,0],thL:[-30,0,6],shL:[40,0,0],_y:-.1}],[.48,{chest:[16,44,0],spine:[10,20,0],uaR:[-88,-16,0],faR:[-4,0,0],uaL:[10,0,26],faL:[-110,0,0],thR:[36,0,-6],shR:[14,0,0],thL:[-56,0,6],shL:[52,0,0],_y:-.15}],[.7,{chest:[16,40,0],spine:[10,18,0],uaR:[-84,-14,0],faR:[-16,0,0],uaL:[10,0,26],faL:[-110,0,0],thR:[32,0,-6],shR:[14,0,0],thL:[-50,0,6],shL:[50,0,0],_y:-.14}],[1,{}]],
 punchL:[[0,{}],[.3,{chest:[8,40,0],uaL:[24,0,24],faL:[-110,0,0],uaR:[-60,10,-14],faR:[-90,0,0],thL:[16,0,6],shL:[34,0,0],thR:[-30,0,-6],shR:[40,0,0],_y:-.1}],[.48,{chest:[16,-44,0],spine:[10,-20,0],uaL:[-88,16,0],faL:[-4,0,0],uaR:[10,0,-26],faR:[-110,0,0],thL:[36,0,6],shL:[14,0,0],thR:[-56,0,-6],shR:[52,0,0],_y:-.15}],[.7,{chest:[16,-40,0],spine:[10,-18,0],uaL:[-84,14,0],faL:[-16,0,0],uaR:[10,0,-26],faR:[-110,0,0],thL:[32,0,6],shL:[14,0,0],thR:[-50,0,-6],shR:[50,0,0],_y:-.14}],[1,{}]],
 bow:[[0,{}],[.34,{chest:[0,-64,0],spine:[0,-20,0],head:[0,78,0],uaL:[-88,66,0],faL:[-4,0,0],uaR:[-84,40,0],faR:[-120,30,0],wL:[0,14,0],thR:[14,-20,-10],shR:[14,0,0],thL:[-22,10,8],shL:[20,0,0],_y:-.06}],[.5,{chest:[0,-70,0],spine:[0,-22,0],head:[0,84,0],uaL:[-88,72,0],faL:[-2,0,0],uaR:[-84,-6,0],faR:[-130,30,0],wL:[0,16,0],thR:[16,-20,-10],shR:[14,0,0],thL:[-24,10,8],shL:[22,0,0],_y:-.08}],[.56,{chest:[-3,-72,0],spine:[0,-22,0],head:[0,86,0],uaL:[-94,72,0],faL:[-2,0,0],uaR:[-70,-60,0],faR:[-60,30,0],wL:[0,16,0],thR:[16,-20,-10],shR:[14,0,0],thL:[-24,10,8],shL:[22,0,0],_y:-.08}],[1,{}]],
 drum:[[0,{}],[.36,{chest:[-6,-30,0],uaR:[-120,-60,0],faR:[-70,0,0],wR:[40,0,0],uaL:[-70,0,10],faL:[-60,0,0],thR:[14,0,-6],shR:[24,0,0],thL:[-24,0,6],shL:[30,0,0],_y:-.03}],[.5,{chest:[18,26,0],spine:[10,8,0],uaR:[-70,34,0],faR:[-20,0,0],wR:[70,0,0],uaL:[-84,-10,0],faL:[-24,0,0],thR:[30,0,-6],shR:[14,0,0],thL:[-50,0,6],shL:[46,0,0],_y:-.12}],[.7,{chest:[14,22,0],spine:[10,8,0],uaR:[-66,24,0],faR:[-30,0,0],wR:[70,0,0],uaL:[-80,-10,0],faL:[-30,0,0],thR:[28,0,-6],shR:[14,0,0],thL:[-46,0,6],shL:[44,0,0],_y:-.12}],[1,{}]],
 cast:[[0,{}],[.32,{chest:[-8,30,0],uaL:[30,0,40],faL:[-100,0,0],uaR:[10,0,-26],faR:[-70,0,0],thL:[14,0,5],shL:[22,0,0],thR:[-20,0,-5],shR:[24,0,0]}],[.48,{chest:[14,-34,0],spine:[8,-14,0],uaL:[-92,10,0],faL:[-4,0,0],haL:[-50,0,0],uaR:[30,0,-34],faR:[-50,0,0],thL:[-46,0,5],shL:[46,0,0],thR:[30,0,-5],shR:[14,0,0],_y:-.12}],[.72,{chest:[14,-30,0],spine:[8,-12,0],uaL:[-88,8,0],faL:[-10,0,0],haL:[-40,0,0],uaR:[30,0,-34],faR:[-50,0,0],thL:[-42,0,5],shL:[44,0,0],thR:[28,0,-5],shR:[14,0,0],_y:-.12}],[1,{}]],
 spin:[[0,{}],[.25,{chest:[14,-30,0],uaR:[-80,-90,0],faR:[-10,0,0],wR:[82,0,0],uaL:[-60,60,0],faL:[-20,0,0],thR:[-30,0,-14],shR:[50,0,0],thL:[-30,0,14],shL:[50,0,0],_y:-.2,_spin:0}],[.75,{chest:[14,10,0],uaR:[-86,-70,0],faR:[0,0,0],wR:[84,0,0],uaL:[-60,60,0],faL:[-20,0,0],thR:[-30,0,-14],shR:[50,0,0],thL:[-30,0,14],shL:[50,0,0],_y:-.2,_spin:720}],[1,{_spin:720}]],
 nova:[[0,{}],[.4,{chest:[30,0,0],spine:[20,0,0],head:[20,0,0],uaR:[-40,40,0],faR:[-120,0,0],uaL:[-40,-40,0],faL:[-120,0,0],thR:[-60,0,-8],shR:[90,0,0],thL:[-60,0,8],shL:[90,0,0],_y:-.24}],[.55,{chest:[-22,0,0],spine:[-10,0,0],head:[-20,0,0],uaR:[-100,-80,0],faR:[-10,0,0],uaL:[-100,80,0],faL:[-10,0,0],thR:[10,0,-14],shR:[10,0,0],thL:[-10,0,14],shL:[10,0,0],_y:.05}],[.8,{chest:[-20,0,0],spine:[-10,0,0],head:[-20,0,0],uaR:[-100,-84,0],faR:[-10,0,0],uaL:[-100,84,0],faL:[-10,0,0],thR:[10,0,-14],shR:[10,0,0],thL:[-10,0,14],shL:[10,0,0],_y:.03}],[1,{}]],
 hurt:[[0,{}],[.2,{chest:[-22,18,0],spine:[-14,0,0],head:[-24,10,0],uaR:[-40,-50,0],faR:[-40,0,0],uaL:[-30,60,0],faL:[-40,0,0],thR:[-22,0,-5],shR:[36,0,0],thL:[14,0,5],shL:[14,0,0],_y:-.05}],[1,{}]],
 die:[[0,{}],[.3,{chest:[-30,20,0],spine:[-20,0,0],head:[-34,0,0],uaR:[-70,-80,0],faR:[-20,0,0],uaL:[-70,80,0],faL:[-20,0,0],thR:[-40,0,-5],shR:[80,0,0],thL:[-20,0,5],shL:[60,0,0],_y:-.2,_lean:-10}],[1,{chest:[10,10,0],spine:[10,0,0],head:[30,0,0],uaR:[-20,-60,0],faR:[-20,0,0],uaL:[-30,60,0],faL:[-20,0,0],thR:[-95,0,-10],shR:[140,0,0],thL:[-80,0,10],shL:[130,0,0],_y:-.62,_lean:10}]],
 leap:[[0,{}],[.3,{chest:[30,0,0],spine:[16,0,0],uaR:[40,0,-20],faR:[-40,0,0],uaL:[40,0,20],faL:[-40,0,0],thR:[-80,0,-10],shR:[110,0,0],thL:[-80,0,10],shL:[110,0,0],_y:-.35}],[.6,{chest:[10,0,0],uaR:[-150,-20,0],faR:[-10,0,0],uaL:[-150,20,0],faL:[-10,0,0],thR:[30,0,-10],shR:[30,0,0],thL:[10,0,10],shL:[40,0,0],_y:.1}],[.82,{chest:[34,0,0],spine:[16,0,0],uaR:[-60,-10,0],faR:[-10,0,0],uaL:[-60,10,0],faL:[-10,0,0],thR:[-70,0,-14],shR:[100,0,0],thL:[-70,0,14],shL:[100,0,0],_y:-.3}],[1,{}]],
 sweep:[[0,{}],[.42,{chest:[8,-70,0],spine:[6,-34,0],hips:[4,-16,0],uaR:[-70,-90,0],faR:[-20,0,0],wR:[84,0,0],uaL:[-80,-60,0],faL:[-40,0,0],head:[0,60,0],thR:[24,0,-10],shR:[30,0,0],thL:[-34,0,10],shL:[44,0,0],_y:-.14}],[.56,{chest:[20,70,0],spine:[14,34,0],hips:[8,20,0],uaR:[-66,40,0],faR:[-6,0,0],wR:[86,0,0],uaL:[-60,40,0],faL:[-20,0,0],head:[0,-40,0],thR:[40,0,-10],shR:[16,0,0],thL:[-56,0,10],shL:[58,0,0],_y:-.22}],[.76,{chest:[18,76,0],spine:[14,36,0],hips:[8,20,0],uaR:[-60,52,0],faR:[-10,0,0],wR:[86,0,0],uaL:[-56,46,0],faL:[-20,0,0],head:[0,-40,0],thR:[36,0,-10],shR:[16,0,0],thL:[-52,0,10],shL:[56,0,0],_y:-.2}],[1,{}]],
 raise:[[0,{}],[.4,{chest:[-10,0,0],uaR:[-150,-26,0],faR:[-20,0,0],uaL:[-150,26,0],faL:[-20,0,0],head:[-14,0,0]}],[.8,{chest:[-14,0,0],uaR:[-160,-36,0],faR:[-10,0,0],uaL:[-160,36,0],faL:[-10,0,0],head:[-20,0,0]}],[1,{}]],
 dash:[[0,{chest:[30,0,0],spine:[24,0,0],hips:[24,0,0],head:[-40,0,0],uaR:[56,0,-24],faR:[-20,0,0],uaL:[60,0,24],faL:[-20,0,0],thR:[-70,0,0],shR:[60,0,0],thL:[36,0,0],shL:[44,0,0],_y:-.16}],[.7,{chest:[30,0,0],spine:[24,0,0],hips:[24,0,0],head:[-40,0,0],uaR:[60,0,-30],faR:[-14,0,0],uaL:[64,0,30],faL:[-14,0,0],thR:[-84,0,0],shR:[50,0,0],thL:[44,0,0],shL:[30,0,0],_y:-.18}],[1,{}]],
};
const EXT=['_y','_lean','_spin'];
for(const k in CL)for(const kf of CL[k]){const o=[];for(const b in kf[1])if(b[0]!=='_')o.push([B[b],kf[1][b][0]*D,kf[1][b][1]*D,kf[1][b][2]*D]);kf[2]=o;const m=new Map(o.map(e=>[e[0],e]));kf[3]=m}
const _tmp=new Float32Array(90);
// h: actor; st:{t,run(0..1 speed),phase,style,clip,ct,vf (local vel fwd), vs(side)}
function poseHuman(h,st,dt){const a=h.a,o=h.o,T=st.t;a.fill(0);o.fill(0);const r=st.run,sty=st.style||0,ph=st.phase,s=sin(ph),c=cos(ph),i=1-r;
 const br=sin(T*2.1+(st.seed||0)),S=(b,x,y,z)=>{a[b*3]=x;a[b*3+1]=y;a[b*3+2]=z};
 const hunch=(st.hunch||0);
 // legs: natural cycle; knee flexes on the swing
 const th=.86*r,kn=1.25*r,k1=max(0,sin(ph+.9)),k2=max(0,-sin(ph+.9));
 S(B.thR,-s*th*1.0-.12*r-.10*i-.2*hunch,0,-.07*i-.02);S(B.shR,kn*k2*.0+(.18+1.15*max(0,cos(ph)))*r+.16*i+.42*hunch,0,0);
 S(B.thL,s*th*1.0-.12*r+.02*i-.2*hunch,0,.07*i+.02);S(B.shL,(.18+1.15*max(0,-cos(ph)))*r+.08*i+.42*hunch,0,0);
 S(B.ftR,-.08*i+(.25*s+.1)*r-.2*hunch,-.15*i,0);S(B.ftL,-.08*i+(-.25*s+.1)*r-.2*hunch,.2*i,0);
 S(B.hips,.10*r,s*.16*r,c*.05*r);S(B.spine,.12*r+.02*br*i+.22*hunch,-s*.12*r,0);S(B.chest,.10*r+.03*br*i+.2*hunch,-s*.2*r+.05*i,0);S(B.neck,-.08*r-.18*hunch,0,0);S(B.head,-.14*r-.02*br*i-.12*hunch,s*.08*r,0);
 // arms
 const w=sty===1?.35:1;
 S(B.uaR,s*.75*r*w+.06*i-(sty===1?.55:0),0,-.16-.05*r-.03*br);S(B.faR,-.34*i-1.15*r-(sty===1?.8:0),0,0);
 S(B.uaL,-s*.75*r*w+.02*i-(sty===1?.55:0),0,.16+.05*r+.03*br);S(B.faL,-.3*i-1.15*r-(sty===1?.8:0),0,0);
 S(B.wR,.55*i+.9*r,0,0);
 o[B.hips*3+1]=(-.035*abs(c)+.03)*r-.012*i*(1+br*.3)-.05*r-.06*hunch;
 let lean=0,spin=0;
 if(st.float){S(B.thR,.35+.1*br,0,0);S(B.thL,.5-.1*br,0,0);S(B.shR,.5,0,0);S(B.shL,.7,0,0);o[4]=.25+.09*sin(T*2.6)}
 if(st.clip){const K=CL[st.clip],p=clamp(st.ct);let q=0;while(q<K.length-2&&p>=K[q+1][0])q++;const A=K[q],Z=K[q+1];let k=clamp((p-A[0])/(Z[0]-A[0]));k=k<.5&&q===1?k*k*2:k*(2-k);if(q!==1)k=smooth(k);
  _tmp.set(a);const seen=new Set();for(const e of A[2])seen.add(e[0]);for(const e of Z[2])seen.add(e[0]);
  for(const b of seen){const u=A[3].get(b),v=Z[3].get(b),j=b*3;for(let n=0;n<3;n++){const f=u?u[n+1]:_tmp[j+n],g=v?v[n+1]:_tmp[j+n];a[j+n]=f+(g-f)*k}}
  const E=n=>lerp(A[1][n]||0,Z[1][n]||0,k);o[B.hips*3+1]+=E('_y');lean=E('_lean')*D;spin=E('_spin')*D}
 // cloth follows the thighs
 const fR=a[B.thR*3],fL=a[B.thL*3];S(B.skF,min(fR,fL,-.02)*.95-.04,0,0);S(B.skB,max(fR,fL,.05)*.95+.1*r+.05,0,0);S(B.skR,fR*.6,0,-.12-.1*r);S(B.skL,fL*.6,0,.12+.1*r);
 // springs for hair and sash
 const f=st.vf||0,g=st.vs||0,tx=clamp(f*.13,-.3,1.25)+.05*sin(T*1.6),tz=clamp(-g*.1,-.7,.7)+.05*sin(T*1.1+1),sp=h.sp,sv=h.sv;dt=min(dt,.033);
 sv[0]+=((tx-sp[0])*90-sv[0]*9)*dt;sv[1]+=((tz-sp[1])*90-sv[1]*9)*dt;sp[0]+=sv[0]*dt;sp[1]+=sv[1]*dt;sv[2]+=((sp[0]-sp[2])*60-sv[2]*7)*dt;sv[3]+=((sp[1]-sp[3])*60-sv[3]*7)*dt;sp[2]+=sv[2]*dt;sp[3]+=sv[3]*dt;
 const w2=.1*sin(T*7)*r;S(B.h1,sp[0]*.7-a[B.head*3]*.6,0,sp[1]*.6);S(B.h2,sp[2]*.55+w2,0,sp[3]*.6);S(B.h3,sp[2]*.6-w2,0,sp[3]*.7);S(B.s1,sp[0]*.95+.08,0,sp[1]*.7+.1);S(B.s2,sp[2]*.6-w2*1.5,0,sp[3]*.8);
 h.lean=lean;h.spin=spin}

// quadruped skeleton
const Q={root:0,pel:1,spi:2,che:3,nec:4,head:5,jaw:6,fR1:7,fR2:8,fR3:9,fL1:10,fL2:11,fL3:12,bR1:13,bR2:14,bR3:15,bL1:16,bL2:17,bL3:18,t1:19,t2:20,t3:21,tor:22,uR:23,lR:24,uL:25,lL:26,wp:27,hd:28};
const QPAR=[-1,0,1,2,3,4,5,3,7,8,3,10,11,1,13,14,1,16,17,1,19,20,3,22,23,22,25,24,22];
function quadPos(o={}){const s=o.s||1,l=o.leg||1,L=o.len||1,w=o.w||1,h=.62*l+.1;return[[0,0,0],[0,h,-.36*L],[0,h+.02,0],[0,h+.02,.3*L],[0,h+.1,.46*L],[0,h+.1+.2*(o.nk||1),.46*L+.2],[0,h+.04+.2*(o.nk||1),.46*L+.26],
 [-.13*w,h-.06,.32*L],[-.13*w,h*.52,.3*L],[-.13*w,.07,.32*L],[.13*w,h-.06,.32*L],[.13*w,h*.52,.3*L],[.13*w,.07,.32*L],
 [-.12*w,h-.02,-.36*L],[-.12*w,h*.55,-.3*L],[-.12*w,.2*l,-.46*L],[.12*w,h-.02,-.36*L],[.12*w,h*.55,-.3*L],[.12*w,.2*l,-.46*L],
 [0,h+.04,-.5*L],[0,h-.08,-.66*L],[0,h-.22,-.78*L],[0,h+.1,.4*L],[-.2,h+.52,.4*L],[-.21,h+.26,.4*L],[.2,h+.52,.4*L],[.21,h+.26,.4*L],[-.21,h+.02,.4*L],[0,h+.66,.4*L]].map(p=>V.mul(p,s))}
function poseQuad(h,st,dt){const a=h.a,o=h.o,T=st.t;a.fill(0);o.fill(0);const r=st.run,ph=st.phase,br=sin(T*2+(st.seed||0)),S=(b,x,y,z)=>{a[b*3]=x;a[b*3+1]=y;a[b*3+2]=z};
 const g=(b,p,k,back)=>{const s=sin(p),c=cos(p);S(b,-s*.8*r*k,0,0);S(b+1,(back?-1:1)*(.9*max(0,c))*r*k,0,0);S(b+2,(back?.7:-.3)*max(0,c)*r,0,0)};
 const gal=st.gallop?1:0;g(Q.fR1,ph,1);g(Q.fL1,ph+(gal?.6:PI),1);g(Q.bR1,ph+(gal?2.6:PI),1,1);g(Q.bL1,ph+(gal?3.2:0),1,1);
 S(Q.spi,.12*sin(ph)*r*gal,0,0);S(Q.che,-.08*sin(ph)*r*gal+.02*br,0,0);S(Q.nec,.25*r+.05*br-(st.low||0),0,.03*sin(T));S(Q.head,-.2*r+.03*br,.12*sin(T*.7+(st.seed||0))*(1-r),0);
 S(Q.t1,.3-.9*r*.5,.2*sin(T*3),0);S(Q.t2,.2-.3*r,.3*sin(T*3-1),0);S(Q.t3,.1,.3*sin(T*3-2),0);o[4]=.05*sin(ph)*r;
 S(Q.uR,-.3,0,-.2);S(Q.lR,-.9,0,0);S(Q.uL,-.3,0,.2);S(Q.lL,-.9,0,0);S(Q.wp,1.1,0,0);
 h.lean=0;h.spin=0;
 if(st.clip){const p=clamp(st.ct);let w=0,x=0;if(p<.45){w=smooth(p/.45)}else if(p<.6){w=1-(p-.45)/.15;x=smooth((p-.45)/.15)}else{x=1-smooth((p-.6)/.4)}
  if(st.clip==='kick'){h.lean=-.55*w+.2*x;S(Q.fR1,-1.2*w-.2*x,0,0);S(Q.fL1,-1.4*w-.2*x,0,0);S(Q.fR2,1.4*w,0,0);S(Q.fL2,1.2*w,0,0)}
  else{o[4]-=.12*w;a[Q.nec*3]+=.5*w-.5*x;a[Q.head*3]+=-.4*w+.1*x;S(Q.jaw,.7*w+.1*x,0,0);a[Q.fR1*3]+=-.3*w-.7*x;a[Q.fL1*3]+=-.3*w-.7*x;a[Q.bR1*3]+=-.3*w+.7*x;a[Q.bL1*3]+=-.3*w+.7*x}
  if(st.arm){S(Q.tor,.2*x,-.8*w+.7*x,0);S(Q.uR,-1.4,-1.4*w+.6*x,0);S(Q.lR,-.5*w,0,0);S(Q.wp,1.4,0,0)}}
}
