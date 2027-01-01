import{V as G,a as Z,Q as W,E as _,i as Q,F as T,t as R,K,U as S,p as $,X as ee,Y as te,M as L,S as V,l as ne,O as se,m as ae,j as oe,B,J as ie,T as re,H as le,s as ce,W as U,P as fe}from"./three-itekKIU3.js";import{s as E,r as O,c as H,w as he,G as pe,O as ue}from"./simulation-XdBXyxDv.js";import{h as de,k as ve,j as me,E as ge,C as ye,l as xe}from"./road-C2fpnEB7.js";import{v as we}from"./effects-CWepERd2.js";import{W as be,C as ze}from"./world-C2Nkp-6f.js";import"./preload-helper-Ct5FWWRu.js";import"./audio-BFAaQ1_u.js";import"./trackside--QUtk39W.js";import"./atmosphere-BfB8zwNm.js";const X=1.56,C=-.36,F=17.4;function I(d,e,t){const n=d.at(e),s=new W().setFromEuler(new _(n.pitch,-n.yaw,0,"YXZ"));return t&&s.multiply(new W().setFromEuler(new _(0,Math.PI,0))),{center:new G(n.x,n.y,n.z),rotation:s,track:d,s:e}}class ke{entrance;exit;exitStage;center=new G;crop=new Z;trailing=0;screenView=!1;inverse;eye=new G;ray=new G;constructor(e,t=!1){const n=I(e.from,e.s,t),s=I(e.to,e.targetS,t);this.entrance=t?s:n,this.exit=t?n:s,this.exitStage=e.index+ +!t,this.inverse=this.entrance.rotation.clone().invert()}trailingRoad(e,t){this.trailing=0;const n=this.eye.copy(t.position).sub(this.entrance.center).applyQuaternion(this.inverse);return n.z>=-.12||t.getWorldDirection(this.ray).applyQuaternion(this.inverse).z<.15?0:(this.trailing=E(.12,3,-n.z),this.copyView(e,t),this.trailing)}copyView(e,t){const n=this.eye;n.x*=this.exit.track.half/this.entrance.track.half,e.position.copy(n).applyQuaternion(this.exit.rotation).add(this.exit.center),e.quaternion.copy(t.quaternion).premultiply(this.inverse).premultiply(this.exit.rotation),e.near=t.near,e.projectionMatrix.copy(t.projectionMatrix),e.projectionMatrixInverse.copy(t.projectionMatrixInverse),e.updateMatrixWorld()}aim(e,t,n=0){this.trailing=0,this.screenView=!1;const{center:s,rotation:o,track:u}=this.exit,i=this.eye.copy(t.position).sub(this.entrance.center).applyQuaternion(this.inverse);if(i.z<-3)return!1;const g=-t.getWorldDirection(this.ray).applyQuaternion(this.inverse).z;if(i.z<.08&&g<.15)return!1;if(g<.59&&i.z<8.5&&i.z>.08)return g<-.62?!1:(this.center.copy(this.entrance.center),this.copyView(e,t),this.screenView=!0,!0);const h=Math.max(0,1.1*E(.09,.55,g)-i.z),r=i.z+h;this.center.set(0,0,-h).applyQuaternion(this.entrance.rotation).add(this.entrance.center);const a=X*this.entrance.track.half,p=F-C;let f=a,v=-a,m=F,l=C,c=!1;for(let x=0;x<4;x++){const z=this.ray.set(x&1?1:-1,x&2?1:-1,0).applyMatrix4(t.projectionMatrixInverse).applyQuaternion(t.quaternion).applyQuaternion(this.inverse);if(z.z>=-1e-6){f=-a,v=a,m=C,l=F;continue}c=!0;const M=i.x-z.x*r/z.z,A=i.y-z.y*r/z.z;f=Math.min(f,M),v=Math.max(v,M),m=Math.min(m,A),l=Math.max(l,A)}if(f=Math.max(-a,f-.1),v=Math.min(a,v+.1),m=Math.max(C,m-.1),l=Math.min(F,l+.1),!c||f>=v||m>=l)return!1;this.crop.set((f+a)/(2*a),(m-C)/p,2*a/(v-f),p/(l-m));const y=u.half/this.entrance.track.half,w=y+(1-y)*n,b=i.x;i.x*=y,i.y=Math.max(.42,i.y),e.position.copy(i).applyQuaternion(o).add(s),e.quaternion.copy(o),e.near=Math.max(.04,i.z-.12);const k=e.near/r;return e.projectionMatrix.makePerspective((f-b)*w*k,(v-b)*w*k,(l-i.y)*k,(m-i.y)*k,e.near,e.far),e.projectionMatrixInverse.copy(e.projectionMatrix).invert(),e.updateMatrixWorld(),!0}}function Y(d,e){const t=d.trackAt(e),n=d.gates[e-1]?.targetS??0,s=d.gates[e]?.s??Math.ceil(n/t.length)*t.length;return{track:t,start:n,end:s}}function j(d,e,t,n){const s=e.s+(t-.5)*2*e.span,o=e.lift+n*e.height,u=d.inTunnel(s),i=d.index===0,h=(u?-.72:i?2.43:Math.min(6.1,1.28+.24*e.turn))+e.turn*(.5-t),r=H(h,-.24-1.63*E(2.36,4.7,o),u?.03:i?5.57:18),a=d.at(s,e.side*(d.half+r));return a.y+=o,a}function Me(d,e,t=d.tracks){const n=O(e^60873361),s=[];for(let o=0;o<=d.gates.length;o++){const{track:u,start:i,end:g}=Y(d,o),h=t.filter(f=>f!==u);let r=n()<.5?-1:1;const a=[];let p=i+48+n()*16;for(;p<g-68;){const f=u.inTunnel(p),v=p-i<70||n()>=.27,m=(f?10:v?16:11)+n()*(f?4:7),l=h.filter(w=>!a.includes(w)),c=l[Math.floor(n()*l.length)];a.push(c),a.length>=Math.min(3,h.length)&&a.shift(),s.push({stage:o,s:p,side:r,span:m,view:c,vista:s.length%2,seed:n()*178,height:f?6.8:(v?14:8.2)+n()*7.9,lift:f?.91:.78+n()*(v?1.6:5.9),turn:(f?3.3:u.index===0?10.2:m*.84)*(.86+.32*n())});const y=p-i<70||n()<.32;p+=y?31+n()*17:59+n()*34,(y||n()<.82)&&(r=-r)}}return s}function Se(d,e,t){const n=O(e^832892981),s=[];for(let o=0;o<=d.gates.length;o++){const{track:u,start:i,end:g}=Y(d,o),h=t.filter(r=>r.stage===o);for(let r=i+23+n()*8;r<g-39;r+=18+n()*20){let a=n()<.5?-1:1;const p=()=>h.some(m=>m.side===a&&Math.abs(m.s-r)<4+m.span*.65);if(p()&&(a*=-1),p())continue;const f=u.inTunnel(r),v=2.28+n()*(f?2.2:5.1);s.push({stage:o,s:r,side:a,height:v,seed:n()*178,span:v*(.53+n()*.52),lift:1.13+n()*(f?2:8.8),turn:(f?2:3.2)+n()*(f?1:5.7)})}}return s}function Te(d,e,t,n){const s=[],o=[],u=[],i=(r,a,p,f)=>{u.push(r.rx*a+r.rz*p,f,r.rz*a-r.rx*p)},g=(r,a)=>{const p=O(Math.floor(r.seed*30001)),f=a?18+Math.floor(p()*8):2+Math.floor(p()*3);for(let v=0;v<f;v++){const m=v%2?-1:1,l=.1+p()*.8,c=a?.27+p()*.11-.46*Math.abs(l-.5):.06+p()*.15,y=j(d,r,.5+m*c,l),w=(a?.32:.15)+r.height*.067*p()**2;s.push(y.x,y.y,y.z,w),o.push(p()*96,r.s,r.stage,Number(a));const b=r.height*(.09+p()*.16);i(y,r.side*b*.41,m*b,(l-.25+p()*.36)*b)}};for(const r of t)g(r,!0);for(const r of n)g(r,!1);for(const r of e.gates){if(r.from!==d&&r.to!==d)continue;const a=r.to===d,p=a?r.targetS:r.s,f=O(Math.round(r.progress*1e5));for(let v=0;v<64;v++){const m=v>=34,l=m?f()*2-1:(v%2?-1:1)*(.94+f()*.18),c=m?10.4-Math.abs(l)*3.7+f()*1.4:2.25+f()*5.6,y=d.at(p+f()*2.2-1.1,l*d.half);s.push(y.x,y.y+c,y.z,.29+f()**2*1.05),o.push(f()*96,p,r.index+Number(a),a?3:2);const w=l*(m?2.6:1.8+f()*2.4),b=m?1.6+f()*2.1:f()*2.6;i(y,w,(a?1:-1)*(.55+f()*3.3),b)}}const h=new Q;return h.setAttribute("position",new T([0,.69,0,-.28,-.18,-.23,0,-.52,.03,0,.69,0,0,-.52,.03,.21,-.31,-.12],3)),h.setAttribute("uv",new T([0,0,1,0,0,1,0,0,1,0,0,1],2)),h.setAttribute("aOrigin",new R(new Float32Array(s),4)),h.setAttribute("aChip",new R(new Float32Array(o),4)),h.setAttribute("aFlight",new R(new Float32Array(u),3)),h.instanceCount=o.length/4,h}function Ae(d,e){const t=O(e^(d.index+1)*41331506),n=d.index===0,s=n||d.index===3,o=[];for(const u of[!0,!1]){const i=u?286:n||d.index===2?72:s?103:141,g=Math.ceil(d.length/i);let h=t()<.5?-1:1;for(let r=0;r<g;r++){const a=d.length*(r+t()*.54)/g;if(d.inTunnel(a))continue;const p=d.at(a);t()<.78&&(h*=-1);const f=u?318+247*t():n?92+55*t():144+t()*117,v=p.yaw+h*(u?.23+t()*.72:s?.021+t()*.15:.14+t()*.51),m=(t()<.5?-1:1)*((u?.62:.19)+.83*t()),l=v+(t()-.5)*.78,c=f*((u?.34:.24)+.19*t()),y=p.x+Math.sin(v)*f,w=p.z-Math.cos(v)*f,b=(u?.24:.14)+t()*.146+H(p.pitch,-.06,.1);let k=p.y;const x=(.61*c+24)**2;for(let A=0;A<d.count;A+=7){const P=d.nodes[A];P.y>k&&(y-P.x)**2+(w-P.z)**2<x&&(k=P.y)}const z=c*(.51*Math.cos(m)+.19*Math.abs(Math.sin(m))),M=Math.max(k+12+z,p.y+3+f*b);o.push({x:y,y:M,z:w,yaw:l,tilt:m,span:c,distance:f,far:u,phase:t(),vista:Math.floor(t()*4)})}}return o}function Pe(d,e,t){const n=Ae(d,e),s=new Q,o=[-.42,-.52,0,.42,-.52,0,-.42,.52,0,.42,.52,0],u=[0,1,2,2,1,3];for(let r=1;r<=24;r++){const a=o.length/3;o.push(0,0,r,1,0,r,0,1,r),u.push(a,a+1,a+2)}s.setAttribute("position",new T(o,3)),s.setIndex(u);const i=[],g=[],h=[];for(const r of n){const{x:a,y:p,z:f,yaw:v,tilt:m,span:l,phase:c,distance:y,vista:w,far:b}=r;i.push(a,p,f,l),g.push(Math.cos(v),Math.sin(v),Math.cos(m),Math.sin(m)),h.push(c,y,w%t,Number(b))}return s.setAttribute("aOrigin",new R(new Float32Array(i),4)),s.setAttribute("aPose",new R(new Float32Array(g),4)),s.setAttribute("aSite",new R(new Float32Array(h),4)),s.instanceCount=n.length,s}const Ce=`varying vec2 vUv;
// The seed, angle and visibility are constant over an entire tear.
flat varying vec3 vTear;
#ifdef VERGE
attribute vec4 aWindow;
attribute vec4 aCenter;
uniform vec2 uDriver;
uniform float uLow;
varying vec3 vRay;
varying vec4 vAxis;
#else
uniform float uSeed;
varying vec4 vClip;
#endif

void main() {
  vUv=uv;
  vec4 p=modelMatrix*vec4(position,1.);
#ifdef VERGE
  float delta=abs(aWindow.y-uDriver.x);
  float horizon=mix(214.,174.,uLow);
#ifdef HAIRLINE
  horizon=mix(142.,105.,uLow);
  if(aWindow.x<48. && uLow>.5) horizon=0.;
#endif
  if(delta>=horizon || abs(aWindow.z-uDriver.y)>.5) {
    gl_Position=vec4(2.,2.,2.,1.);
    return;
  }
  // The screen-facing slice sweeps across a wider landscape as we pass.
  // Use the camera's actual eye, including when looking through a mirror.
  vAxis=vec4(aCenter.xyz-cameraPosition,aCenter.w);
  vRay=p.xyz-cameraPosition;
  float angle=abs(dot(normalize(vAxis.xyz),normal));
  vTear=vec3(aWindow.x,(angle-.31)*aWindow.w,1.-smoothstep(horizon*.63,horizon,delta));
#else
  vTear=vec3(uSeed,0.,1.);
#endif
  gl_Position=projectionMatrix*viewMatrix*p;
#ifndef VERGE
  vClip=gl_Position;
#endif
}
`,Le=`varying vec2 vUv;
flat varying vec3 vTear;
uniform sampler2D uView;
uniform float uTime;
#ifdef VERGE
uniform float uDay;
varying vec3 vRay;
varying vec4 vAxis;
#else
uniform float uOpacity;
uniform float uApproach;
uniform float uScreenView;
varying vec4 vClip;
uniform vec4 uCrop;
#endif

float hash(float x) {
  x=fract(x*.1031);
  x*=x+33.33;
  return fract(x*(x+x));
}
// Fixed knots keep the outline sharp while a wave opens adjacent facets.
// All motion follows the race clock, including replay and reduced motion.
float crack(float p) {
  float cell=floor(p);
  return mix(hash(cell),hash(cell+1.),fract(p))-.5;
}
float line(float d,float w,float px) {
  return 1.-smoothstep(max(0.,w-px),w+px,abs(d));
}
float rupture(float p,float seed) {
  float i=floor(p);
  vec2 k=vec2(i,i+1.);
  vec2 pulse=.5+.5*cos(k*1.31+seed-uTime*5.25);
  vec2 power=vec2(hash(seed+i),hash(seed+i+1.));
  vec2 lift=pulse*pulse*(.21+.79*power);
  return mix(lift.x,lift.y,fract(p));
}

#ifdef HAIRLINE
// Narrow satellite faults. Forks break away from the same spine and
// taper separately. No render target or texture sample is needed here.
void main() {
  float seed=vTear.x;
  float y=vUv.y;
  float signX=hash(seed+8.)<.5?-1.:1.;
  float x=(vUv.x-.5)*signX;
  float reach=1.-abs(y*2.-1.);
  float center=(y-.5)*(.21+.41*hash(seed))+.23*crack(seed+y*6.)+.076*crack(seed+y*19.);
  float d=x-center;
  float lift=rupture(y*8.,seed);
  float width=reach*(.012+.044*hash(seed+6.)+.066*lift);
  float edge=abs(d)-width;
  float px=clamp(fwidth(edge)*.58,.001,.055);
  float core=line(edge,.006,px);
  float t=clamp((y-.28-.18*hash(seed+4.))/.37,0.,1.);
  float fork=d+.23*t+.077*t*crack(y*13.+seed);
  float front=.62+.38*sin(uTime*3.9+seed);
  float spur=line(fork,.009*(1.-t),px)+.73*line(fork-.42*(t-.48),.006,px)*smoothstep(.46,.54,t);
  spur*=smoothstep(0.,.15,t)*(1.-smoothstep(front-.24,front,t));
  float glow=exp(-abs(edge)*31.)+.32*exp(-abs(edge)*12.);
  float bright=pow(.5+.5*cos(y*11.+seed-uTime*5.25),4.);
  float fade=smoothstep(.02,.32,reach)*vTear.z*(.58+.22*uDay+.15*bright);
  vec3 tint=mix(vec3(.028,.89,1.46),vec3(.64,.15,1.28),smoothstep(.18,.86,y+.19*crack(seed)));
  vec3 col=tint*(glow*(.46+.26*lift)+.95*spur+.26*core)+vec3(.84,1.,1.18)*core*(.68+.5*bright);
  float alpha=(1.-smoothstep(-px,px,edge))*.86+uDay*glow*.08;
  gl_FragColor=vec4(col,min(1.,alpha))*fade;
}
#else
// Each short stretch of rim fractures independently. A fork runs ahead
// of the glass as it separates, then fades from the root to the tips.
float forks(float q,float distance,float life,float key,float px) {
  float t=distance/(.082+.071*key);
  float f=q-.27-.42*t-.25*crack(key*71.+t*4.);
  float cut=line(f*.1,.0027,px);
  cut+=.78*line((f+.87*(t-.42))*.1,.0021,px)*smoothstep(.4,.47,t);
  float head=smoothstep(.02,.35,life);
  float tail=smoothstep(.5,1.,life);
  return cut*smoothstep(tail-.15,tail,t)*(1.-smoothstep(head-.2,head,t))*smoothstep(0.,.08,life);
}

vec3 viewThrough(vec2 portal, vec2 prism) {
  vec2 uv=portal+prism;
#ifndef VERGE
  uv=uScreenView>.5 ? vClip.xy/vClip.w*.5+.5+prism : (uv-uCrop.xy)*uCrop.zw;
#endif
  return texture2D(uView,clamp(uv,vec2(.002),vec2(.998))).rgb;
}

#ifdef VERGE
float centerline(float y,float seed,float tilt) {
  return (y-.5)*tilt+.16*crack(seed+y*6.);
}
float radius(float reach) {
  return reach*(.43-.16*reach);
}
#else
float jamb(float y,float branch) {
  return 1.04-.31*y+.29*crack(branch+y*8.);
}
float crown(float x,float seed) {
  return .63-.21*abs(x)+.204*crack(x*3.4+seed)+.097*crack(x*1.4+seed);
}
#endif

void main() {
  float seed=vTear.x;
  float y=vUv.y;
#ifdef VERGE
  float x=vUv.x-.5;
  float tilt=(.15+.46*hash(seed))*(hash(seed+39.)<.5?-1.:1.);
  float axis=centerline(y,seed,tilt)+.047*crack(y*19.+seed);
  float reach=1.-abs(2.*y-1.);
  float branch=seed+step(axis,x)*71.;
  float path=y;
  float lift=rupture(path*10.,branch);
  float width=radius(reach)+.058*lift*smoothstep(.04,.37,reach);
  float chip=.084*crack(branch+y*9.)+.026*crack(branch+y*31.);
  float d=max(abs(x-axis)-width-chip,.045-reach);
  float fade=vTear.z*smoothstep(0.,.22,reach)*(1.-smoothstep(.455,.5,abs(x)));
  vec3 forward=normalize(vAxis.xyz);
  vec3 right=normalize(cross(forward,vec3(0.,1.,0.)));
  vec3 up=cross(right,forward);
  vec2 sight=vec2(dot(vRay,right), dot(vRay,up))/max(.32,dot(vRay,forward));
  float zoom=clamp(length(vAxis.xyz)/vAxis.w,.58,1.85);
  // Sample a 4:3 landscape in eye space regardless of the tear's tilt,
  // aspect ratio or curvature. A tower stays vertical on a distant bend.
  vec2 portal=vec2(.5+vTear.y*.18,.51)+atan(sight*zoom)*vec2(.72,.96);
  float scale=1.;
  float burst=0.;
#else
  float x=(vUv.x-.5)*3.12;
  float branch=seed+step(0.,x)*71.;
  // With a frozen clock only the projection expands to meet the eye.
  float burst=uTime>0.?uApproach:0.;
  float opening=.16*uApproach;
  float wallLift=rupture(y*10.,branch)*smoothstep(.015,.11,y);
  float roofLift=rupture(x*5.,seed);
  float wall=jamb(y,branch)+.079*crack(branch+y*31.)+wallLift*(.102+.13*burst);
  float roof=crown(x,seed)+.081*crack(x*13.+seed)+.057*roofLift;
  float side=(abs(x)-wall)*.49;
  float top=y-roof;
  float d=max(side,top)-opening;
  bool overhead=top>side;
  float path=overhead?x*.5:y;
  float lift=overhead?roofLift:wallLift;
  if(overhead) branch=seed;
  float fade=uOpacity;
  vec2 portal=vUv;
  float scale=1.39;
#endif
  float px=clamp(fwidth(d)*.63,.00056,.026);
  // The driving line stays optically clear right through the crossing.
  if(d<-.13*scale) {
    gl_FragColor=vec4(viewThrough(portal,vec2(0.)),1.)*fade;
    return;
  }
  if(d>.2*scale) discard;
  float size=scale*(.76+.33*lift+.12*burst);
  float cut=1.-smoothstep(-px,px,d);
  float edge=abs(d);
  float light=exp(-edge*52./size);
  float halo=exp(-edge*17./size)*smoothstep(-.13,-.08,d/scale)*(1.-smoothstep(.15,.2,d/scale));
  float core=line(d,.0031*scale,px);
  float cell=floor(path*10.);
  float q=fract(path*10.);
  float id=hash(12.4*cell+branch);
  float key=hash(cell*7.73+branch+22.);
  float life=fract(uTime*(.61+.28*id)+hash(cell*4.57+branch+13.));
  // Sample the rim at a fixed hinge so a peeling fragment remains a
  // rigid sliver of the other world even as the rim breaks up under it.
  float hinge=(cell+.5)*.1;
#ifdef VERGE
  float offset=(x-centerline(hinge,seed,tilt))*sign(x-axis)-radius(1.-abs(2.*hinge-1.));
#else
  float offset=(overhead?y-crown(2.*hinge,seed):(abs(x)-jamb(hinge,branch))*.49)-opening;
#endif
  float split=forks(q,mix(d,offset,.33)/scale,life,id,px/scale)*smoothstep(-.005,.009,d);
  float peel=smoothstep(.06,.93,life);
  float gap=offset/scale-.01-(.051+.072*id+.055*burst)*peel;
  float tiltAngle=(key-.5)*3.74+(peel-.5)*(id-.5)*4.5;
  float c=cos(tiltAngle),s=sin(tiltAngle);
  vec2 p=mat2(c,s,-s,c)*vec2((q-.5)*.096,gap);
  float extent=.53+.51*id;
  float shape=max(-p.y-.017*extent+.28*p.x,abs(p.x-.23*p.y)*1.53+.65*p.y-.028*extent);
  float piece=smoothstep(.05,.2,life)*(1.-smoothstep(.68,1.,life));
  piece*=1.-smoothstep(.41,.5,abs(q-.5));
  piece*=smoothstep(-.13,-.075,d/scale)*(1.-smoothstep(.12,.195,d/scale));
  float aa=clamp(px*.6,.0008,.012);
  float shard=piece*(1.-smoothstep(-aa,aa,shape));
  float facet=piece*line(shape,.0016,aa);
  // The piece bends the view just before it breaks away. Each hinge
  // meets its neighbours at the lip, keeping this inner cut continuous.
  float pivot=.26+.48*key;
  float fold=min(q/pivot,(1.-q)/(1.-pivot));
  float seam=d/scale+fold*(.019+.02*id+.026*lift);
  float tension=.34+.66*smoothstep(.0,.32,life)*(1.-smoothstep(.35,.87,life));
  float bevel=smoothstep(-aa,aa,seam)*cut*tension;
  float fissure=line(seam,.0016,aa)*tension;
  float glint=pow(.5+.5*cos(path*15.-uTime*5.25+branch),5.);
  float pulse=.69+.31*glint;
  vec3 ice=vec3(.053,1.2,1.93);
  vec3 violet=vec3(.77,.21,1.88);
  float hue=smoothstep(.03,.85,y+.27*x+.12*sin((path+seed)*7.+uTime*.77));
  vec3 tint=mix(ice,violet,hue);
#ifdef VERGE
  tint*=.83+.27*uDay;
#endif
  vec2 prism=vec2(.031*sign(x),-.016)*light;
  vec2 refraction=vec2(id-.5,key-.5);
  prism+=.127*bevel*refraction+shard*((.5-portal)*(.13+.26*peel)+refraction*.19);
  vec3 scene=viewThrough(portal,prism);
  float coverage=max(cut-.25*bevel,.91*shard);
  vec3 colour=scene*coverage;
  colour+=tint*((.39*light+.103*halo)*pulse+.78*split+.16*shard+.55*facet+.4*fissure+.15*bevel);
  colour+=vec3(.95,1.24,1.32)*core*(.83+glint*.88);
  colour+=tint*core*.24;
#ifdef VERGE
  coverage=max(coverage,.36*uDay*halo);
#endif
  gl_FragColor=vec4(colour,coverage)*fade;
}
#endif
`,Ve=`varying vec2 vUv;
varying vec4 vClip;
uniform sampler2D uView;
uniform float uTrailing;
uniform float uTime;
uniform float uOpacity;

// Spill from the suspended fracture breaks into longitudinal streaks
// along the tarmac and a fine seam across the exact crossing station.
void main() {
  float x=vUv.x;
  float y=vUv.y;
  float rim=abs(x);
  float grain=fract(sin(dot(floor(vUv*vec2(144.,2.)),vec2(18.172,13.121)))*3499.33);
  float fracture=abs(y+.21*abs(fract(x*7.7)-.5)+.057*sin(78.*x));
  float edge=exp(-fracture*6.7);
  float flood=exp(-abs(y)*.27)*(.14+.18*rim);
  float stroke=abs(rim-.91+.037*sin(y*1.8+x*15.));
  float spill=exp(-stroke*17.-abs(y)*.13);
  float pulse=.57+.43*sin(uTime*3.2+y*.89);
  float glare=spill*(.13+.38*grain+.17*pulse)+flood*(.57+.44*grain);
  vec3 tint=mix(vec3(.069,.77,1.35),vec3(.72,.17,1.3),.53+.46*x);
  vec3 light=tint*(glare+.78*edge)+vec3(.34,.52,.54)*edge;
  vec4 strip=vec4(0.);
  if(uTrailing>.001 && y<0.) {
    vec4 asphalt=texture2D(uView,vClip.xy/vClip.w*.5+.5);
    float weight=uTrailing*asphalt.a*(1.-smoothstep(-.14,.0,y));
    strip=vec4(asphalt.rgb*weight,weight);
  }
  gl_FragColor=strip+vec4(light*uOpacity*(1.-smoothstep(14.,23.,abs(y))),0.);
}
`,Fe=`attribute vec4 aOrigin;
attribute vec4 aChip;
attribute vec3 aFlight;
uniform float uTime;
uniform float uLow;
uniform float uDay;
uniform vec2 uDriver;
varying vec2 vUv;
varying vec4 vLight;
varying float vSweep;

mat2 turn(float angle) {
  float s=sin(angle),c=cos(angle);
  return mat2(c,s,-s,c);
}

void main() {
  float phase=aChip.x;
  float delta=abs(aChip.y-uDriver.x);
  bool gate=aChip.w>1.5;
  float horizon=gate?(aChip.w>2.5?70.:129.):mix(111.,74.,uLow);
  if(delta>=horizon || abs(aChip.z-uDriver.y)>.5 || (uLow>.5 && phase<49.)) {
    gl_Position=vec4(2.,2.,2.,1.);
    return;
  }
  float fade=1.-smoothstep(horizon*.53,horizon,delta);
  if(gate) fade*=smoothstep(1.3,9.,delta);
  // The fold catches the light, lifts off and tumbles. Both ends of
  // the cycle are fully transparent, so the reset is never visible.
  float burst=gate && uTime>0.?1.-smoothstep(3.,24.,delta):0.;
  float life=fract(phase+uTime*(.52+.37*fract(phase*.23)));
  float free=smoothstep(.02,.97,life);
  fade*=smoothstep(0.,.13,life)*(1.-smoothstep(.63,1.,life));
  float spin=phase+free*(3.4+2.8*fract(phase*.14));
  vec3 p=position*aOrigin.w*(.6+.4*sin(3.14159*life));
  p.xy=turn(phase*3.5+free*(fract(phase)-.5)*7.)*p.xy;
  p.xz=turn(spin)*p.xz;
  p+=aOrigin.xyz+aFlight*(free*(1.+.54*burst)+.54*burst);
  p.y+=.37*sin(3.14159*life);
  float glint=pow(.5+.5*cos(phase+2.13*spin),5.);
  vec3 tone=mix(vec3(.073,.85,1.61),vec3(.75,.25,1.46),fract(phase*.39));
  vLight=vec4(tone*(.59+.59*glint+.18*uDay),fade*(.76+.18*glint));
  vSweep=.5+.78*sin(spin);
  vUv=uv;
  gl_Position=projectionMatrix*viewMatrix*vec4(p,1.);
}
`,Re=`varying vec2 vUv;
varying vec4 vLight;
varying float vSweep;

void main() {
  float edge=min(min(vUv.x,vUv.y),1.-vUv.x-vUv.y);
  float stroke=1.-smoothstep(.0,.064+min(.11,fwidth(edge)),edge);
  float facets=gl_FrontFacing?.57:.34;
  float flash=1.-smoothstep(.0,.15,abs(vUv.y+.36*vUv.x-vSweep));
  vec3 colour=vLight.rgb*(facets+stroke*.7)+vec3(.32,.44,.54)*(stroke*.44+flash*.68);
  gl_FragColor=vec4(colour*vLight.a,vLight.a*.71);
}
`,N=`uniform float uTime;
varying vec2 vPoint;
varying vec2 vView;
flat varying vec4 vSite;
flat varying vec2 vGlass;

float roll(float v) {
  v=fract(v*.1031);
  v*=v+33.33;
  return fract(v*(v+v));
}
float chip(float v) {
  float i=floor(v);
  return mix(roll(i),roll(i+1.),fract(v))-.5;
}

// The spine stays attached to the skyline. A fracture runs from one tip to
// the other, splitting the banks wider before the next set of chips lifts.
// Sample the same moving lips in both the pane and the shard vertices.
vec3 fracture(float t,float seed,float farLayer) {
  float spine=.15*chip(seed+t*6.)+.061*chip(seed+t*17.)+.024*chip(seed+t*41.);
  float age=fract(uTime*(.19+.077*roll(seed))+seed*.41-.31*t);
  float wave=smoothstep(.0,.063,age)*(1.-smoothstep(.07,.49,age));
  float shape=1.-abs(2.*t-1.);
  float open=smoothstep(.17,.73,roll(seed+20.));
  float width=(.041+.102*open+.065*chip(seed+t*8.)+.021*chip(seed+t*31.))*(.77+.57*wave);
  width*=smoothstep(.0,.64,shape)*mix(1.,.68,farLayer);
  return vec3(spine,width,wave);
}

`,Ee=`attribute vec4 aOrigin;
attribute vec4 aPose;
attribute vec4 aSite;
uniform float uLow;

void main() {
  vec3 view=cameraPosition-aOrigin.xyz;
  float range=length(view)/aSite.y;
  float farLayer=aSite.w;
  float fade=smoothstep(.46,.81,range)*(1.-smoothstep(1.18,1.92,range));
  vec3 right=vec3(aPose.x,0.,aPose.y);
  vec3 front=vec3(-aPose.y,0.,aPose.x);
  float angle=dot(front,normalize(view));
  fade*=smoothstep(.16,.45,abs(angle));
  float shard=position.z;
  if(fade<.003 || (uLow>.5 && (shard>10. || (farLayer>.5 && aSite.x<.32)))) {
    gl_Position=vec4(2.,2.,2.,1.);
    return;
  }
  float seed=aSite.x*79.;
  vSite=vec4(seed,fade,aSite.z,farLayer);
  vGlass=vec2(0.);
  vec2 local=position.xy;
  float depth=0.;
  if(shard>.5) {
    float id=seed+shard*5.37;
    float t=.12+.76*roll(id+8.);
    float side=mod(shard,2.)*2.-1.;
    vec3 cut=fracture(t,seed,farLayer);
    float rate=.19+.077*roll(seed);
    float age=fract(uTime*rate+seed*.41-.31*t-.085*roll(id));
    float life=min(1.,age*1.64);
    float show=smoothstep(.0,.08,age)*(1.-smoothstep(.27,.61,age));
    vec2 pivot=vec2(cut.x+side*(cut.y+.014+(.049+.12*roll(id+3.))*life),t-.5);
    pivot.y+=life*(.04-.15*life+.13*roll(id+5.));
    float size=(.023+.044*roll(id))*show;
    vec2 xy=vec2(position.x-.31,.31-position.y)*vec2(.63,1.8)*size;
    float spin=id+life*5.8;
    float tilt=id*1.91-life*4.5;
    depth=side*life*.127+xy.y*sin(tilt);
    local=pivot+mat2(cos(spin),sin(spin),-sin(spin),cos(spin))*vec2(xy.x,xy.y*cos(tilt));
    vGlass=vec2(show,.55+.45*cos(tilt));
  }
  vPoint=position.xy;
  vec2 planar=mat2(aPose.z,-aPose.w,aPose.w,aPose.z)*local;
  vec3 world=aOrigin.xyz+(right*planar.x+vec3(0.,planar.y,0.)+front*depth)*aOrigin.w;
  vec2 parallax=clamp(vec2(dot(view,right),view.y)/aSite.y,vec2(-1.),vec2(1.));
  vView=vec2(.5,.51)+vec2(planar.x*sign(angle),planar.y)*vec2(.82,1.07)-parallax*.075;
  gl_Position=projectionMatrix*viewMatrix*vec4(world,1.);
}
`,De=`uniform sampler2D uScenes[4];
uniform float uDay;
uniform vec3 uFog;

vec3 glimpse(vec2 uv) {
  uv=clamp(uv,vec2(.005),vec2(.995));
  vec3 scene;
  if(vSite.z<.5) scene=texture2D(uScenes[0],uv).rgb;
  else if(vSite.z<1.5) scene=texture2D(uScenes[1],uv).rgb;
  else if(vSite.z<2.5) scene=texture2D(uScenes[2],uv).rgb;
  else scene=texture2D(uScenes[3],uv).rgb;
  return scene;
}

// An offshoot unzips from one bank. Only its tip moves, so the crack
// spreads as a continuous fracture rather than a flash along the whole line.
float forkLine(float x,float t,float seed,float side,float wave) {
  float at=(t-.11-.35*roll(seed))/.35;
  float h=clamp(at,0.,1.);
  float path=h*(.19+.11*chip(seed+h*6.))+.023*chip(seed+h*17.);
  float gap=abs(side*x-path);
  float grow=smoothstep(.03,.24,h)*(1.-smoothstep(.42+.32*wave,1.,h));
  return (1.-smoothstep(.0,.0036+fwidth(gap),gap))*grow;
}
void main() {
  float seed=vSite.x;
  float farLayer=vSite.w;
  vec3 ice=vec3(.044,1.06,1.71);
  vec3 purple=vec3(.69,.22,1.64);
  float haze=.83+.14*uDay-.18*farLayer;
  if(vGlass.x>.0) {
    float d=min(min(vPoint.x,vPoint.y),1.-vPoint.x-vPoint.y);
    float edge=1.-smoothstep(.0,.077+min(.25,fwidth(d)),d);
    vec3 tone=mix(ice,purple,vGlass.y);
    vec3 piece=glimpse(vView+vec2(.11,-.04)*vGlass.y);
    gl_FragColor=vec4(piece*.55+tone*(.1+.62*edge)*(.6+.57*vGlass.y),.84)*vSite.y*vGlass.x*haze;
    return;
  }
  float t=vPoint.y+.5;
  vec3 slit=fracture(t,seed,farLayer);
  float x=vPoint.x-slit.x;
  float bank=step(0.,x)*81.+seed;
  float reach=smoothstep(.005,.112,min(t,1.-t));
  float d=abs(x)-slit.y-reach*(.06*chip(bank+t*10.)+.025*chip(bank+t*26.)+.009*chip(bank+t*61.));
  float px=clamp(.57*fwidth(d),.00058,.012);
  float cut=1.-smoothstep(-px,px,d);
  float core=1.-smoothstep(.0,.0044+px,abs(d));
  float beam=exp(-abs(d)*69.);
  float glow=exp(-abs(d)*21.);
  float forks=forkLine(x-.66*slit.y,t,seed,1.,slit.z)+forkLine(x+.72*slit.y,1.-t,seed+7.,-1.,slit.z);
  forks*=smoothstep(.0,.04,d)*(1.-smoothstep(.31,.42,abs(vPoint.x)));
  float flare=pow(.5+.5*sin(seed+t*21.-uTime*3.1),5.);
  vec3 tint=mix(ice,purple,smoothstep(.08,.86,t+.13*chip(seed+4.*t)+.87*x));
  vec3 view=mix(glimpse(vView+vec2(sign(x),-.63)*beam*.051),uFog,.07+.14*farLayer);
  vec3 colour=view*cut*.91;
  colour+=tint*(beam*.41+glow*.15+forks*.86)*(.61+.65*slit.z+.23*flare);
  colour+=vec3(.83,1.04,1.17)*core*(.57+.48*slit.z+.39*flare);
  float alpha=max(.95*cut,glow*(.18+.36*uDay));
  gl_FragColor=vec4(colour,alpha)*reach*vSite.y*haze;
}
`,D={vertexShader:Ce,fragmentShader:Le,transparent:!0,premultipliedAlpha:!0,forceSinglePass:!0,side:oe,depthWrite:!1},J={...D,transparent:!1,blending:ae,blendSrc:se,blendDst:ne};function q(d,e){const t=[],n=[],s=[],o=[],u=[],i=[];for(const h of e){const r=Math.max(4,Math.ceil(2*h.span/d.step)),a=j(d,h,.5,.5),p=[0];for(const v of[2.36,4.7]){const m=(v-h.lift)/h.height;m>0&&m<1&&p.push(m)}p.push(1);const f=p.length;for(let v=0;v<=r;v++)for(const m of p){const l=j(d,h,v/r,m),c=t.length/3;t.push(l.x,l.y,l.z),n.push(a.rx,0,a.rz),u.push(a.x,a.y,a.z,h.height),s.push(h.side<0?v/r:1-v/r,m),o.push(h.seed,h.s,h.stage,h.side),v&&m&&i.push(c-f-1,c-f,c-1,c-f,c,c-1)}}const g=new B;return g.setAttribute("position",new T(t,3)),g.setAttribute("normal",new T(n,3)),g.setAttribute("uv",new T(s,2)),g.setAttribute("aWindow",new T(o,4)),g.setAttribute("aCenter",new T(u,4)),g.setIndex(i),g}function Oe(d,e){const t=[],n=[],s=[],o=Math.round(e/d.step);for(let i=-11;i<=11;i++){const g=(o+i)*d.step;for(let h=0;h<=4;h++){const r=h/2-1,a=d.at(g,d.half*r),p=t.length/3;t.push(a.x,a.y+.017,a.z),n.push(r,g-e),i>-11&&h&&s.push(p-6,p-5,p,p-6,p,p-1)}}const u=new B;return u.setAttribute("position",new T(t,3)),u.setAttribute("uv",new T(n,2)),u.setIndex(s),u}class Ge{constructor(e,t,n){this.reverse=n,this.frame=new ke(t,n),this.stage=t.index+Number(n);const{center:s,rotation:o,track:u,s:i}=this.frame.entrance,g={uTime:e.clock,uOpacity:this.opacity,uApproach:this.approach,uTrailing:this.trailing,uScreenView:this.screenView,uSeed:new S(t.progress*93.17),uView:this.image,uCrop:new S(this.frame.crop)},h=new ie(2*X*u.half,F-C);h.translate(0,(F+C)/2,0),this.surface=new L(h,new V({...J,uniforms:g})),this.surface.renderOrder=5,this.surface.position.copy(s),this.surface.quaternion.copy(o),this.surface.updateMatrixWorld(),this.seam=new L(Oe(u,i),new V({...D,fragmentShader:Ve,uniforms:g,polygonOffset:!0,polygonOffsetFactor:-1,polygonOffsetUnits:-1})),this.seam.renderOrder=1,this.surface.visible=this.seam.visible=!1,e.world.fx.add(this.seam)}frame;stage;surface;seam;opacity=new S(0);approach=new S(0);trailing=new S(0);screenView=new S(0);image=new S(null);update(e,t,n,s,o){if(this.surface.visible=this.seam.visible=!1,e.riftStage!==this.stage||!o)return!1;const u=(this.frame.entrance.s-e.s)*(this.reverse?-1:1);return u<0||u>=(this.reverse?74:215)?!1:(this.opacity.value=1-(this.reverse?E(10,74,u):E(143,215,u)),this.approach.value=1-E(0,17,u),this.seam.visible=!0,this.trailing.value=this.reverse&&u<12?this.frame.trailingRoad(s,n):0,this.trailing.value>0?(this.image.value=o,!0):!t.intersectsObject(this.surface)||!this.frame.aim(s,n,this.approach.value)?!1:(this.surface.position.copy(this.frame.center),this.screenView.value=Number(this.frame.screenView),this.image.value=o,this.surface.visible=!0,!0))}}class Ue{scenery=new K;pieces=[];openings=[];driver=new S(new $);low=new S(0);frustum=new ee;matrix=new te;constructor(e,t,n,s,o,u,i){const g=new S(+(t.index===1||t.index===3)),h={uTime:e.clock,uDriver:this.driver,uDay:g,uLow:this.low},r=s.filter(l=>n.trackAt(l.stage)===t);e.world.city.add(this.scenery);const a=[...u].filter(([l])=>l!==t).sort(([l],[c])=>l.index-c.index).map(([,l])=>l[0]),p=new L(Pe(t,i,a.length),new V({...J,vertexShader:N+`
`+Ee,fragmentShader:N+`
`+De,uniforms:{...h,uFog:e.world.uniforms.uFog,uScenes:new S(Array.from({length:4},(l,c)=>a[c%a.length]))}}));p.frustumCulled=!1,p.renderOrder=4.5,this.pieces.push(p),this.scenery.add(p);for(const[l,c]of u)for(const[y,w]of c.entries()){const b=r.filter(z=>z.view===l&&y===z.vista%c.length);if(!b.length)continue;const k=new V({...D,defines:{VERGE:1},uniforms:{...h,uView:new S(w)}}),x=new L(q(t,b),k);this.pieces.push(x),this.scenery.add(x)}const f=o.filter(l=>n.trackAt(l.stage)===t),v=new L(q(t,f),new V({...D,defines:{VERGE:1,HAIRLINE:1},uniforms:h}));this.pieces.push(v),this.scenery.add(v);const m=new L(Te(t,n,r,f),new V({...D,vertexShader:Fe,fragmentShader:Re,uniforms:h}));m.frustumCulled=!1,m.renderOrder=1,this.pieces.push(m),e.world.road.add(m);for(const l of n.gates){if(l.from!==t&&l.to!==t)continue;const c=new Ge(e,l,l.to===t);this.scenery.add(c.surface),this.openings.push(c),this.pieces.push(c.surface,c.seam)}}placeDriver(e,t){this.driver.value.set(e,t);for(const n of this.openings)n.surface.visible=!1}update(e,t,n,s){this.placeDriver(e.s,e.riftStage),t.updateMatrixWorld(),this.frustum.setFromProjectionMatrix(this.matrix.multiplyMatrices(t.projectionMatrix,t.matrixWorldInverse));let o;for(const u of this.openings)u.update(e,this.frustum,t,n,o?void 0:s)&&(o=u.frame);return o}dispose(){this.scenery.removeFromParent();for(const e of this.pieces)e.removeFromParent(),e.geometry.dispose(),e.material.dispose()}}async function je(d){const e=new re,t=await Promise.allSettled(d.map(s=>e.loadAsync(`./art/rift-${s.index}.webp`))),n=new Map;for(const[s,o]of t.entries())o.status!=="rejected"&&n.set(d[s],[o.value]);return n}const We=[[27,143,88,82,56],[1129,2015,673,3153,7595]];class Je{constructor(e,t,n){this.first=e,this.route=t,this.layers.set(e.circuit.track,e);const s=n.detail==="low";this.renderer=n.renderer;const o=this.renderer.extensions.has("EXT_color_buffer_float")?le:ce;this.view=new U(s?800:1184,s?448:672,{type:o}),this.distant=new U(s?224:352,s?128:200,{type:o})}layers=new Map;portals=new Map;images=[];landmarks=[];disposed=!1;camera=new fe(58,4/3,.08,1650);view;distant;renderer;create(e,t){const n=new be(this.first.world.textures,this.first.world);n.setWeather(e.index);const s=new de(n,this.first.city),o=new ve(s,e,t),u=new me(n,e),i=new ge(n),g=this.first.cars.map((a,p)=>new ze(n,a.model,a.paintJob,p?void 0:"player",p?void 0:a.boost)),h=new ye(n,g[0],e,this.first.cockpit),r={world:n,city:s,circuit:o,road:u,effects:i,cars:g,cockpit:h};return this.layers.set(e,r),r}async load(e,t,n){const s=new Map,o=he.map((l,c)=>pe(c)),u=o.filter(l=>!this.route.tracks.includes(l)),i=je(u).then(l=>{for(const[c,y]of l)if(this.disposed)for(const w of y)w.dispose();else this.landmarks.push(...y),s.set(c,y)}),g=[],h=async l=>{try{if(await n(l),this.disposed)throw new Error("Rift loading interrupted")}catch(c){throw await Promise.allSettled(g),c}},r=.78/this.route.tracks.length,a=this.renderer,p=a.getRenderTarget(),f=this.route.tracks.map((l,c)=>c?this.create(l,t):this.first);try{a.setRenderTarget(this.distant);for(const{city:l,world:c}of f)g.push(Promise.all([l.prepare(a,this.camera),a.compileAsync(c.road,this.camera)]))}finally{a.setRenderTarget(p)}for(const[l,c]of this.route.tracks.entries()){const y=f[l];l&&await y.circuit.build(b=>h(.03+r*(l+b))),await g[l],l&&y.circuit.capture(this.renderer,t);const w=[];for(let b=0;b<(f.length===2?2:1);b++){const k=new U(t?384:576,t?288:432);this.images.push(k),w.push(k.texture),this.capture(y,k,We[b][c.index])}s.set(c,w),await h(.03+r*(l+1))}if(await i,this.disposed)return;for(const l of this.landmarks)a.initTexture(l);const v=Me(this.route,e,o.filter(l=>s.has(l))),m=Se(this.route,e,v);try{a.initRenderTarget(this.view),a.setRenderTarget(this.distant);for(const[l,c]of this.layers){const y=new Ue(c.city,l,this.route,v,m,s,e);y.low.value=Number(t),this.portals.set(l,y),c.cars[0].root.renderOrder=c.cars[0].frame.renderOrder=1,c.cockpit.prepare(a),g.push(a.compileAsync(c.world.scene,this.camera))}a.setRenderTarget(p),await h(.88),await Promise.all(g)}finally{a.setRenderTarget(p)}await h(.97)}capture(e,t,n){const{world:s,circuit:o,road:u}=e,{track:i}=o,g=i.at(n),h=i.at(n+43);this.camera.position.set(g.x,g.y+3.1,g.z),this.camera.lookAt(h.x,h.y+2.3,h.z),s.uniforms.uTunnel.value=Number(i.inTunnel(n)),s.fleet.visible=!1,u.update([]),o.update(this.camera.position,n,!1);try{this.render(s,u,t)}finally{s.fleet.visible=!0,s.uniforms.uTunnel.value=0}}render(e,t,n,s=!1){const o=this.renderer,u=o.getRenderTarget(),i=o.getClearAlpha(),g=e.fx.visible;e.fx.visible=!1,t.reflected.value=0;try{o.setRenderTarget(n),s?(o.setClearAlpha(0),t.renderSurface(o,this.camera)):e.render(o,this.camera)}finally{s&&o.setClearAlpha(i),e.fx.visible=g,o.setRenderTarget(u)}}layer(e){return this.layers.get(e)}restart(e){for(const{world:t,cars:n,effects:s}of this.layers.values()){s.reset(),t.uniforms.uTunnel.value=0,t.lens.wipers.setScalar(0);for(const o of n)o.boost.reset();n[0].setPaint(e)}}resize(e){for(const[t,n]of this.layers){const s=this.portals.get(t);s&&(s.low.value=Number(e),s.scenery.visible=!1);try{n.circuit.capture(this.renderer,e)}finally{s&&(s.scenery.visible=!0)}}this.view.setSize(e?800:1184,e?448:672),this.distant.setSize(e?224:352,e?128:200)}draw(e,t,n,s){const{minimalMotion:o,rain:u}=n,i=e.player,g=this.route.gates[i.riftStage],h=this.route.gates[i.riftStage-1];let a=g&&g.s-i.s<40||h&&i.s-h.targetS<36?this.view:this.distant;const p=this.portals.get(i.track);let f=p.update(i,t,this.camera,a.texture);if(!f&&s&&h&&i.s>=h.targetS&&i.s-h.targetS<74){const x=this.layer(i.track),z=xe(x.cockpit.mirrors[0],x.cars[0]);a=this.distant,f=p.update(i,z,this.camera,a.texture)}if(!f)return;const{track:v,s:m}=f.exit,{city:l,world:c,circuit:y,cars:w,road:b}=this.layer(v);c.uniforms.uTime.value=e.elapsed,l.clock.value=c.uniforms.uWeatherTime.value=o?0:e.elapsed,c.uniforms.uReduced.value=Number(o),c.uniforms.uTunnel.value=we(v,m,o).cover,c.lens.drops=u&&v.index===0&&!o?1-c.uniforms.uTunnel.value:0,c.water.uSeaActive.value=0,c.uniforms.uHeadlights.value.set(0,0,0,0),y.lighting.mouth(m,c.uniforms.uMouth.value);const k=Math.abs(i.s-f.entrance.s)<43;if(k){const x=v.at(m+i.s-f.entrance.s,i.offset*v.half/i.track.half),z=x.yaw+ue(i.track.node(i.s).yaw,i.yaw),M=w[0];M.root.position.set(x.x,x.y,x.z),M.root.rotation.set(x.pitch,-z,0,"YXZ"),M.material.uniforms.uBrake.value=i.brake,c.uniforms.uHeadlights.value.set(x.x,x.z,Math.sin(z),-Math.cos(z));const A=Math.sin(x.pitch),P=c.uniforms.uPlane.value.set(-x.rz*A,Math.cos(x.pitch),x.rx*A,0);P.w=P.x*x.x+P.y*x.y+P.z*x.z}if(f.trailing){for(let x=1;x<w.length;x++)w[x].root.visible=!1;b.update(w),this.render(c,b,a,!0);return}y.update(this.camera.position,m,!0),this.portals.get(v).placeDriver(m,f.exitStage);for(let x=0;x<w.length;x++){const z=e.all[x],M=w[x];M.root.visible=!!z&&z.track===v&&!(z.online&&(z.online.dnf||z.finish))&&Math.abs(z.s-m)<185,M.root.visible&&(M.boost.update(z,0,o),M.update(z,e.elapsed),M.selectDetail(this.camera.position,12))}b.update(w,k),this.render(c,b,a)}dispose(){this.disposed=!0;for(const e of this.portals.values())e.dispose();for(const e of this.images)e.dispose();for(const e of this.landmarks)e.dispose();this.view.dispose(),this.distant.dispose();for(const e of this.layers.values())if(e!==this.first){e.cockpit.dispose();for(const t of e.cars)t.dispose();e.effects.dispose(),e.circuit.dispose(),e.road.dispose(),e.city.dispose(),e.world.free()}}}export{Je as RiftScene};
