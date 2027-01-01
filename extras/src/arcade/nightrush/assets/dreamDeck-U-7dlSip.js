import{T as oe,M as se,U as T,p as E,a as H}from"./three-itekKIU3.js";import{t as L,o as W,s as re,ae as U,n as ie,r as ce,q as le}from"./simulation-XdBXyxDv.js";import{B as V,o as K}from"./effects-CWepERd2.js";import{r as fe,p as g,n as k}from"./trackside--QUtk39W.js";import{t as X,l as ee}from"./audio-BFAaQ1_u.js";import{a as de}from"./world-C2Nkp-6f.js";import{d as he}from"./dreamSign-DazQawK_.js";import"./atmosphere-BfB8zwNm.js";const C=(e,a=1.3)=>[e,1,a],j=C(4766463),Y=C(5636059,1.52),J=C(16730238,1.38),D=3753830,O=725031,me=4;function ne(e){const a=e.pads[L(e).signPad],h=e.at(a.s);return{road:h,pad:a,centre:g(h,a.offset,7.98),height:2.94}}function pe(e){const a=new V,{road:h,pad:f,centre:l,height:v}=ne(e),m=2*v,i=v/2,n=(s,d,t)=>[l[0]+h.rx*s-h.rz*t,l[1]+d,l[2]+h.rz*s+h.rx*t],c=-e.half-.86-f.offset;a.box(...n(c,-3.55,-.46),.51,10.1,.53,D,h.yaw),a.box(...n(c,-3.55,-.18),.15,9.92,.055,j,h.yaw),a.beam(n(c,-2.48,-.46),n(-m+2.49,-.1,-.46),.39,.38,D);for(const s of[-1,1])a.box(...n(-.91,i*s,-.46),2*m+1.95,.18,.42,D,h.yaw),a.box(...n(0,(i+.08)*s,-.08),2*m+.22,.065,.17,j,h.yaw);for(let s=-4;s<5;s++)a.box(...n(s*1.36,0,-.44),.14,2*i,.38,D,h.yaw);return a.box(...n(0,0,-.32),2*m+.2,2*i+.18,.27,O,h.yaw),a.quad(n(-m,-i,0),n(m,-i,0),n(m,i,0),n(-m,i,0),[16777215,2]),a.quad(n(m,-i,-.72),n(-m,-i,-.72),n(-m,i,-.72),n(m,i,-.72),[16777215,2]),a}function te(e,a,h=[]){for(let f=0;f<=16;f++){const l=a+Math.ceil(f/2)*(f%2?-3:3);if(Math.abs(U(l,e.length/3))<8||k(e,l,6)||h.some(m=>Math.abs(l-m)<7))continue;const v=l/e.step;if(e.inTunnel(l)){if(Math.abs(U(v,X))<.74||Math.abs(U(v-12,X*8))<1.8)continue}else if(Math.abs(U(v,ee/2))<1.1)continue;return l}return a}const Z=new WeakMap;function _(e){const a=Z.get(e);if(a)return a;const{gaps:h,ceiling:f,descent:l}=L(e),v=h.map(n=>[n.warning+35,(n.warning+n.start)*.5,n.start-58].map(c=>te(e,c))),m=[];if(e.course.id==="sunset"){const n=e.step*X*2;for(let c=Math.ceil(f.end/n);c*n<l.start;c++){const s=c*n;Math.abs(U(s,e.length/3))<9||k(e,s,7)||Math.abs(U(s,e.step*ee/2))<2||m.push(s)}}const i={boards:v,arches:m,stations:[...v.flat(),...m]};return Z.set(e,i),i}function Re(e,a,h){if(a<1)return 18;const f=e.pads[L(e).signPad];let l=Math.abs(e.delta(h,f.s));if(a===3)for(const v of _(e).stations)l=Math.min(l,Math.abs(e.delta(h,v)));return W(5.82,18,re(2,13,l))}function ue(e,a,h){const f=new V,l=a.left===null?e.pads[L(e).signPad].offset:(a.left+a.right)/2;for(const v of h){const m=e.at(v),i=e.inTunnel(v),n=(s,d,t=0)=>g(m,s,(i?7.3:7.56)+d,t);for(const s of[-1,1]){if(i)f.box(...n(5.5*s,1.19,-.27),.16,.66,.15,D,m.yaw);else{const d=(e.half+.25)*s;f.box(...n(d,-3.3,-.33),.28,8.6,.33,D,m.yaw),f.beam(n(d,-1.75,-.33),n(s*8,-.06,-.33),.19,.24,D),f.box(...n(0,s*.63,-.33),2*e.half+.48,.16,.22,D,m.yaw)}f.box(...n(0,s*.99,-.05),14.55,.052,.11,j,m.yaw)}f.box(...n(0,0,-.22),14.5,2.03,.19,O,m.yaw);for(const s of[-1,1])f.beam(n(l-.66,-.65*s),n(l+.66,.65*s),.08,.32,J);const c=(s,d)=>{const t=(r,o)=>n(s+d*r,o,.03);f.quad(t(-1.72,-.23),t(.23,-.23),t(.23,.23),t(-1.72,.23),Y),f.tri(t(.22,-.79),t(1.64,0),t(.22,.79),Y)};c(3.66,1),a.left===null?c(-.15,1):c(-4.38,-1)}return f}function F(e,a,h,f=3){const l=L(e),v=_(e).stations,m=h===l.home.start?Math.max(h-200,l.gaps[1].end+45):h-200,i=[m,Math.max(m+56,h-46)].map(d=>te(e,d,v)),n=new V,c=C(12100607,1.23),s=C(14673919,1.09);for(const d of i){const t=ie(a,d,l);if(!t)continue;const r=e.at(d),o=e.inTunnel(d),p=o?.84:1.35,u=o?4.98:5.51,x=t.to*Math.PI/180,z=t.from*Math.PI/180;for(const y of[-1,1]){const P=y*(e.half+(o?.3:.82)),R=y*.34,M=(b,w,A=0)=>g(r,P+p*Math.cos(R)*b,u+p*w,A+p*Math.sin(R)*b);o?n.box(...g(r,P+y*.67,u,-.27),1.35,.2,.21,D,r.yaw):n.box(...g(r,P,.5*u,-.28),.14,u,.18,D,r.yaw),n.box(...M(0,0,-.13),2.12*p,2.12*p,.17,D,r.yaw+R),n.quad(M(-1,-1),M(1,-1),M(1,1),M(-1,1),O);const N=Math.cos(x),B=Math.sin(x),q=(b,w,A=.044)=>M(N*b-B*w,B*b+N*w,A),S=(b,w,A,Q,ae,I=.06)=>n.quad(q(b,w,I),q(b+A,w,I),q(b+A,w+Q,I),q(b,w+Q,I),ae);S(-.65,-.52,1.3,.09,c),S(-.47,-.28,.94,.43,s,.047),n.quad(q(-.45,.14),q(.45,.14),q(.23,.43),q(-.23,.43),s),n.quad(q(-.31,.15,.06),q(.31,.15,.06),q(.19,.35,.06),q(-.19,.35,.06),O),S(-.43,-.16,.86,.2,O,.075);for(const b of[-1,1])S(b*.29-.11,-.115,.22,.11,J,.104),S(b*.37-.08,-.36,.16,.089,s);const G=(b,w)=>{const A=W(z,x,b);return M(w*Math.sin(A),-w*Math.cos(A),.05)};for(let b=0;b<9;b++){const w=b*.085;n.quad(G(w,.75),G(w,.87),G(w+.085,.87),G(w+.085,.75),c)}n.tri(G(.72,.61),G(1,.82),G(.72,.997),c)}}return{batch:n,lap:a,lastLap:f,from:i[0],to:i[i.length-1]}}function $(e,a,h,f=!1){const l=new V,v=C(e.course.id==="night"?12159999:K(e.course.accent)),m=_(e).stations;for(let i=Math.round(a/e.step);i<Math.round(h/e.step);i++){const n=e.nodes[i],c=e.nodes[(i+1)%e.count],s=i*e.step;if(f){if(Math.abs(U(s,e.length/3))<4||m.some(d=>Math.abs(s-d)<4))continue;for(const d of[-1,1]){const t=d*6.05;l.quad(g(n,t,8.05),g(c,t,8.05),g(c,t+d*.13,8.05),g(n,t+d*.13,8.05),j),i%4===0&&l.quad(g(n,t+d*.17,8.05),g(c,t+d*.17,8.05),g(c,t+d*.77,8.05,1.24),g(n,t+d*.77,8.05,1.24),v)}}else for(const d of[-1,1]){const t=d*(e.half+.37),r=(o,p,u)=>l.quad(g(n,t,o),g(c,t,o),g(c,t,p),g(n,t,p),u,[s,o,s+e.step,p]);i%6<4&&(r(2.58,3.96,[10074879,3]),r(3.96,4.04,d===1?v:j)),(i%6===0||i%6===4)&&(l.quad(g(n,t+d*.31,.84,.072),g(n,t+d*.31,.84,-.072),g(n,t,4.04,-.072),g(n,t,4.04,.072),D),l.quad(g(n,t+d*.31,.84,.072),g(n,t+d*.19,.84,.072),g(n,t-d*.12,4.04,.072),g(n,t,4.04,.072),D)),r(2.51,2.58,j)}}return l}function ve(e,a){const h=new V,f=C(K(e.course.accent),1.47),l=C(K(e.course.secondary),1.53);for(const v of a){const m=e.at(v),i=e.half+.34,n=i*.55;h.box(...g(m,0,9.94),2*n+.21,.31,.34,D,m.yaw);for(const c of[-1,1]){const s=(d,t,r=0)=>g(m,c*d,t,r);h.box(...s(i,3.74),.28,5.99,.34,D,m.yaw),h.box(...s(i,5.21,.18),.093,2.65,.06,f,m.yaw),h.beam(s(i,6.63),s(n,9.96),.33,.3,D),h.beam(s(i,6.63,.18),s(n,9.96,.18),.057,.105,f),h.beam(s(i,6.52),s(n*.26,9.87),.092,.092,D),h.box(...s(n*.66,9.77),n*.64,.087,.32,l,m.yaw),h.box(...s(.43,9.92,.2),.69,.2,.058,f,m.yaw)}}return{batch:h,lap:3,from:a[0],to:a[a.length-1]}}function xe(e,a,h){const f=ce(618+a.id),l=[],v=e.half+.8,m=Math.ceil((a.end-a.start)/.83);for(let t=0;t<=m;t++){const r=W(a.start,a.end,t/m),o=a.left===null?-e.half-.01:a.left+1.11+.38*f(),p=a.right-1.11-.38*f();l.push({s:r,lo:o,hi:p})}for(const t of[-1,1])for(const{s:r,lo:o,hi:p}of l)h.push({s:r,left:t<0?-v:p,right:t<0?o:v,detached:r===a.start});const i=new V,n=-34,c=(t,r,o)=>g(e.at(t),r,o),s=(t,r,o,p,u,x)=>{const z=c(t,r,0),y=c(o,p,0),P=c(o,p,-.29),R=c(t,r,-.29);i.quad(z,y,c(o,p,-.058),c(t,r,-.058),J);const M=[6334975,5,.41+f()*.47];i.tri(c(t,r,-.058),c(o,p,-.058),R,M),i.tri(c(o,p,-.058),P,R,[11771647,5,.36+f()*.38]),i.quad(R,P,c(o,p,n),c(t,r,n),[1909577,4],[u,0,x,n])};for(let t=1;t<l.length;t++){const r=l[t-1],o=l[t];for(const p of["lo","hi"])s(r.s,r[p],o.s,o[p],r.s,o.s);i.quad(c(r.s,r.lo,n),c(r.s,r.hi,n),c(o.s,o.hi,n),c(o.s,o.lo,n),C(395804,1))}for(const{s:t,lo:r,hi:o}of[l[0],l[l.length-1]]){const p=Math.ceil((o-r)/.73);for(let u=0;u<p;u++){const x=W(r,o,u/p),z=W(r,o,(u+1)/p);s(t,x,t,z,x,z)}}if(a.left===null){const t=e.pads[L(e).signPad];for(let r=-4;r<=4;r++)for(const o of[-1,1]){const p=t.s+r*1.13,u=-(.94+f()**2*3.34),x=t.offset+f()*.51-.26;i.beam(c(p,x+.21*o,u),c(p-1.16,x+o*2.48,u-f()),.43,.19,[4352188,5])}}const d=i.indexCount;for(let t=0;t<160;t++){const r=l[Math.floor(f()*l.length)],o=W(r.lo+.39,r.hi-.39,f()),p=-.48-14*f()**2,u=.06+.38*f();i.tri(c(r.s,o,p),c(r.s+u,o+.61*u,p-u),c(r.s-u,o-u,p-1.76*u),[t%4===0?16737431:8961279,6,.46+f()*.47])}return{batch:i,from:a.start,to:a.end,lap:3,underground:!0,lowCount:d}}function ge(e){const a=[],{signPad:h,wall:f,ceiling:l,descent:v,home:m,gaps:i}=L(e),{boards:n,arches:c}=_(e),s=e.pads[h].s;a.push({batch:pe(e),from:s,to:s,lap:1}),a.push(F(e,2,f.start),F(e,3,l.start),F(e,2,v.start,2),F(e,3,v.start),F(e,3,m.start));for(const[o,p,u]of[[f.start+65,l.end+60,2],[v.start+4,m.end-60,3]])for(let x=o;x<p;x+=420){const z=Math.min(p,x+420);a.push({batch:$(e,x,z),from:x,to:z,lap:u})}for(const[o,p]of e.course.tunnels){const u=o*e.length,x=p*e.length;x<=l.end||u>=v.start||a.push({batch:$(e,u,x,!0),from:u,to:x,lap:3})}c.length&&a.push(ve(e,c));const d=[],t=(o,p)=>{const u=e.half+.8;d.push({s:o,left:-u,right:u,detached:!0});for(let x=Math.floor(o/e.step)+1;x*e.step<p;x++)d.push({s:x*e.step,left:-u,right:u});d.push({s:p,left:-u,right:u})};let r=0;for(const o of i)t(r,o.start),a.push({batch:ue(e,o,n[o.id-1]),from:o.warning,to:o.start,lap:3}),a.push(xe(e,o,d)),r=o.end;return t(r,e.length),{pieces:a,deck:fe(e,d,me)}}const ye=`varying vec3 vWorld;
varying vec3 vNormal;
varying vec4 vData;
varying vec2 vUV;
uniform sampler2D uDreamArt;
uniform samplerCube uGlassCity;
uniform float uRoadRain;
// Lap, projected gravity on the sign (x, y), and the seekable race clock.
uniform vec4 uDreamDeck;

vec3 signFace(vec2 uv) {
  float scan = .97+.03*cos(uv.y*625.)*(1.-smoothstep(.002,.008,fwidth(uv.y)));
  vec3 tint = vec3(.96,1.07,1.27)*scan;
  vec3 color;
  if(uRoadRain<.001) {
    // Keep 06 blue in every district. Dry glass picks up the local sky
    // at grazing angles, while only Neon Central has running rain.
    float rim = 1.-abs(dot(normalize(cameraPosition-vWorld),normalize(vNormal)));
    color = texture2D(uDreamArt,uv).rgb*tint+uHorizon*(.085*rim*rim);
  } else {
    vec2 p = (uv-.5)*vec2(4.,1.);
    vec2 down = uDreamDeck.yz;
    vec2 lane = vec2(dot(p,vec2(-down.y,down.x)),dot(p,down))*vec2(15.,1.82);
    float seed = hash21(vec2(floor(lane.x),7.1));
    lane.y -= uDreamDeck.w*(.17+.42*seed)+seed*19.;
    vec2 cell = fract(lane)-vec2(.29+.42*seed,.66);
    cell.x += .05*sin(lane.y*21.+seed*7.);
    float bead = exp(-sq(cell.x*8.)-sq(cell.y*41.));
    float trail = exp(-sq(cell.x*17.))*smoothstep(-.5,.0,cell.y)*(1.-smoothstep(-.02,.0,cell.y));
    float close = 1.-smoothstep(.12,.57,fwidth(lane.x));
    vec2 st = uv + (.0024*bead+.0008*trail)*down;
    vec3 ink = texture2D(uDreamArt,st).rgb;
    color = ink*tint+(bead*.68+trail*.41)*vec3(.66,.83,.98)*close;
  }
  return color;
}

// The lip opens onto towers, bridge trusses or a service shaft. Let the
// lower levels fade into darkness so the route markings dominate the rim.
vec3 well() {
  float level = exp(.105*vUV.y);
  vec3 color;
  if(uTheme==1. || uTheme==2.) {
    vec2 bay = vUV*vec2(.14,.23);
    vec2 px = max(fwidth(bay),vec2(.001));
    vec2 q = abs(fract(bay)-.5);
    vec2 beams = smoothstep(vec2(.47)-.5*px,vec2(.47)+.5*px,q);
    float brace = 1.-smoothstep(.014,.021+px.x+px.y,abs(q.x-q.y));
    float pipe = exp(-sq((q.x-.32)*32.));
    float frame = max(beams.x,beams.y);
    float rail = uTheme==1. ? brace : pipe;
    float strip = exp(-sq((q.y-.415)*55.))*(1.-smoothstep(.18,.24,q.x));
    vec3 frameLight = vec3(.059,.078,.127)*frame+uPrimary*(.095*rail);
    color = vec3(.018,.028,.063)+level*(frameLight+uSecondary*.43*strip);
  } else {
    vec2 cell = vUV*vec2(.69,.84);
    float seed = hash21(floor(cell));
    vec2 aa = max(fwidth(cell),vec2(.01));
    vec2 pane = 1.-smoothstep(vec2(.34,.26)-.5*aa,vec2(.34,.26)+.5*aa,abs(fract(cell)-.5));
    vec3 tint = mix(vec3(.31,.7,.96),vec3(.82,.35,.96),seed);
    if(uTheme==3.) tint = mix(uSecondary,uPrimary,seed);
    float frame = 1.-smoothstep(.015,.074,abs(fract(cell.x)-.5));
    float band = 1.-smoothstep(.05,.12,abs(fract(cell.y)-.5));
    vec3 windows = tint*pane.x*pane.y*step(.53,seed)*(.36+.13*seed)*(1.-.72*frame);
    float line = exp(-24.*abs(fract(vUV.y*.21+.49)-.5));
    vec3 recess = vec3(.061,.06,.128)*(1.-.78*band)+vec3(.031,.058,.086)*frame;
    color = vec3(.019,.022,.082)+(windows+recess+line*vec3(.63,.14,.53))*level;
  }
  return color;
}

void main() {
  vec3 c = vData.rgb;
  float kind = floor(vData.a+.5);
  if(kind==0.) {
    c *= .32+.57*abs(dot(vNormal,vec3(.37,.82,-.41)));
  } else if(kind==2.) {
    c = signFace(vUV);
  } else if(kind==3.) {
    // Ribbed glass at the floor of the building. Its leading edge stays
    // visible with reflections and animated weather disabled.
    vec2 p = vec2(vUV.x*.69,vUV.y-2.58);
    float joint = 1.-smoothstep(.0,.057,abs(fract(p.x)-.5));
    float panel = hash21(vec2(floor(p.x),.72));
    vec3 view=normalize(vWorld-cameraPosition);
    float sky = 1.-abs(dot(view,vNormal));
    vec3 ray = transpose(uCityFrame)*reflect(view,vNormal);
    vec3 glass = textureLod(uGlassCity,ray,2.4).rgb;
    float stripe = 1.-smoothstep(.0,.026,abs(p.y-.17));
    c = vec3(.026,.048,.115)+vec3(.08,.19,.42)*(.27*panel+.18*sky+.27*joint);
    c += min(glass,vec3(.84))*vec3(.28,.35,.49);
    c += vec3(.21,.64,.85)*stripe;
    c += vec3(.081,.041,.14)*smoothstep(.71,.84,p.y);
  } else if(kind==4.) {
    c = well();
  } else if(kind>=5.) {
    vec3 ray = normalize(cameraPosition-vWorld);
    float rim = 1.-abs(dot(ray,vNormal));
    float facet = .26+.73*rim*rim+.13*abs(vNormal.y);
    if(kind==6.) facet *= .78+.22*sin(uDreamDeck.w*1.8+vWorld.x);
    c *= facet;
  }
  gl_FragColor = vec4(fogged(c,vWorld),1.);
}
`,Ae=`#ifdef DREAM_ROAD
uniform vec4 uDreamDeck;
// Start, end, left and right limits. The lights mark the actual allowed
// centre positions, a chassis half-width inboard of the shattered edges.
uniform vec4 uDreamGaps[2];
uniform vec2 uDreamWarning;
uniform vec2 uDreamCeiling;
uniform ivec2 uDreamPads; // broken sign pad, narrow left pad
uniform vec4 uDreamSign;
uniform vec2 uDreamSize;
uniform sampler2D uDreamArt;
varying vec2 vPanel;
float stripe(float d,float radius,float pixel);
float repeatAt(float d,float period);
float dash(float d,float period,float radius,float pixel);

const vec3 clearLane=vec3(.23,1.35,1.08);
const vec3 fault=vec3(1.39,.16,.37);

// Panes meet the parapet at street level. Dark mullions and their narrow
// polished edges break up the reflections. Look past them into shallow
// recessed offices, keeping the centre of the racing line clear.
vec3 facadeGlass(vec3 light,vec2 uv,vec2 px,vec3 eye,float yaw,float width) {
  vec2 size=vec2(width/3.,2.65);
  vec2 cell=uv/size;
  vec2 pane=(fract(cell)-.5)*size;
  vec2 edge=.5*size-abs(pane);
  float frame=max(stripe(edge.x,.047,px.x),stripe(edge.y,.035,px.y));
  float trim=max(stripe(edge.x-.059,.012,px.x),stripe(edge.y-.048,.009,px.y));
  float id=hash21(floor(cell)+vec2(17.,62.));
  vec2 right=vec2(cos(yaw),sin(yaw));
  vec2 ray=vec2(dot(eye.xz,right),dot(eye.xz,vec2(right.y,-right.x)));
  vec2 back=pane-.32*ray/max(.075,eye.y);
  float room=1.-smoothstep(.36,.48,max(abs(back.x)/size.x,abs(back.y)/size.y));
  float outer=smoothstep(2.,width-.74,abs(uv.x));
  vec3 tint=mix(vec3(.14,.48,.82),vec3(.93,.52,.26),step(.81,id));
  vec3 inner=tint*room*step(.65,id)*(.022+.138*outer);
  vec3 panel=light*(.88+.16*id)+vec3(.012,.029,.061)*(.5+outer)+inner;
  return panel*(1.-.77*frame)+vec3(.14,.38,.57)*trim;
}

// Distance from the bisector of the two closest glass fragments. Only
// evaluated near a hole. The fractures stay fixed in track coordinates.
float cracks(vec2 p,vec2 px) {
  vec2 cell=floor(p), best=vec2(5.);
  for(int j=-1;j<=1;j++) for(int i=-1;i<=1;i++){
    vec2 tile=vec2(i,j);
    float seed=hash21(cell+tile);
    vec2 q=tile+.13+.74*vec2(seed,fract(21.91*seed))-fract(p);
    float r=dot(q,q);
    best=vec2(min(best.x,r),min(best.y,max(best.x,r)));
  }
  return stripe(best.y-best.x,.018,max(.003,length(px)));
}

vec3 dreamGuide(vec2 uv,vec2 px,float dist,float brokenPad){
  int i=uv.y<uDreamWarning.y?0:1;
  vec4 gap=uDreamGaps[i];
  float x=uv.x,s=uv.y,start=uDreamWarning[i];
  if(s<start || s>gap.y+8.) return vec3(0.);
  bool split=i==1;
  float mid=split?.5*(gap.z+gap.w):brokenPad;
  float margin=split && x<mid ? gap.z-x : x-gap.w;
  float remaining=gap.x-s;
  float along=max(remaining,s-gap.y);
  float solid=stripe(margin,.128,px.x);
  float shoulder=exp(-sq((margin-.18)*1.46));
  float farGlow=smoothstep(5.,34.,dist);
  vec3 light=clearLane*((.66+.33*farGlow)*solid+.12*shoulder);
  // The long axis of these arrows is deliberately stretched in metres.
  // At racing speed perspective compresses 15 m of road into a few pixels.
  if(remaining>4.){
    vec2 p=vec2(margin-(split?1.34:.29),repeatAt(s-start-11.,35.)*.308);
    vec2 axis=vec2(.81,.59);
    float f=dot(p,axis),w=abs(dot(p,vec2(axis.y,-axis.x)));
    float shaft=max(abs(f+.81)-1.52,w-.37);
    float head=max(.63-f,f+1.88*w-3.37);
    float d=min(shaft,head);
    float aa=max(.014,px.x+.308*px.y);
    float arrow=1.-smoothstep(-.5*aa,.5*aa,d);
    light=mix(light,vec3(.43,1.31,1.1)*(.56+.44*farGlow),arrow);
    // An X marks the abandoned line; the two clear paths each get
    // their own mirrored arrow instead of an ambiguous central chevron.
    if(remaining<112.){
      float c=abs(x-mid),r=abs(repeatAt(remaining-14.,26.))*.32;
      float crossMark=stripe(c-r,.23,px.x+.32*px.y)*stripe(c,1.24,px.x);
      light+=fault*crossMark*(.61+.39*farGlow);
    }
  }
  if(abs(along-1.2)<3. && margin<0.) {
    float bars=dash(x+along*.55,1.28,.35,px.x+.55*px.y);
    float stop=stripe(along-1.52,1.13,px.y);
    light+=fault*(stop*(.14+.6*bars)+stripe(along-3.07,.17,px.y));
  }
  float edge=max(margin,along);
  if(edge<2.12){
    float rim=1.-smoothstep(.0,1.6,edge);
    float fracture=cracks(uv*vec2(1.3,.79),px*vec2(1.3,.79));
    float hatch=dash(s+x*.79,2.1,.42,px.y+px.x*.79);
    float hazard=stripe(edge+.61,.28,max(px.x,px.y*.19));
    float lip=stripe(edge+.99,.077,max(px.x,px.y*.14));
    light+=rim*(vec3(.46,.63,.93)*fracture+vec3(.031,.027,.079));
    light+=fault*(.56*hazard*hatch+.81*lip+.115*rim);
  }
  return light*(1.-smoothstep(gap.y,gap.y+8.,s));
}

// On the broken lap the image lingers on the split glass, after the
// physical reflection has slid beneath the car. Its text is upside down,
// crossed out by the warning and interrupted at the edge of each panel.
vec3 fracturedEcho(vec2 p,vec2 ripple,vec2 px){
  vec2 tile=vec2(p.x*.61,p.y*.29);
  float seed=hash21(floor(tile));
  vec2 st=p/vec2(10.64,-19.)+.5+ripple*1.37+vec2(seed-.5,fract(seed*12.)-.5)*.023;
  float edge=max(abs(st.x-.5),abs(st.y-.5));
  if(edge>.5) return vec3(0.);
  vec2 seam=abs(fract(tile)-.5);
  float panel=1.-stripe(max(seam.x,seam.y)-.5,.01,max(.003,.46*px.x));
  float alpha=(.32+.23*seed)*panel*(1.-smoothstep(.44,.5,edge));
  return textureLod(uDreamArt,st,2.15).rgb*vec3(.72,.93,1.13)*alpha;
}

// A reflection on lap two anticipates the upside-down stretch on lap three.
// Trace the upcoming tunnel ribs, or the open light arches over Ember Bay.
vec3 submergedLights(vec3 reflected,vec2 uv,vec3 eye,float yaw,float spacing,float width) {
  vec2 right=vec2(cos(yaw),sin(yaw));
  vec2 ray=-vec2(dot(eye.xz,right),dot(eye.xz,vec2(right.y,-right.x)));
  float rise=max(.018,eye.y);
  float halfSpan=width-.8;
  float side=max(.0,halfSpan-sign(ray.x)*uv.x);
  bool bay=uTheme==1.;
  float reach=min((bay?9.8:8.2)/rise,min(side/max(.001,abs(ray.x)),(side+5.7)/(abs(ray.x)+rise)));
  float x=abs(uv.x+reach*ray.x);
  float h=rise*reach;
  float s=uv.y+reach*ray.y;
  float rib=dash(s,bay?2.*spacing:spacing,.28,max(.001,fwidth(s)));
  float rail=exp(-sq((h-3.34)*3.5));
  float leds=exp(-sq((x-4.2)*.63))*smoothstep(7.,8.,h);
  float vignette=smoothstep(0.,30.,uv.y-uDreamCeiling.x)*smoothstep(0.,40.,uDreamCeiling.y-uv.y);
  vignette*=1.-smoothstep(halfSpan-.8,halfSpan,abs(uv.x));
  vec3 arch=uTheme==0.?vec3(.64,.2,.61):uPrimary*.73;
  vec3 trim=uTheme==0.?vec3(.12,.36,.57):uSecondary*.59;
  vec3 lights=arch*rib*(.53+.71*leds)+trim*(rail+.39*leds);
  return mix(reflected,.59*reflected+lights,vignette);
}

// Low quality and rear mirrors have no planar reflection target. Reproject
// the same offline artwork onto its actual plane instead of a generic glow.
vec3 dreamMirror(vec3 point,vec3 ray,vec2 ripple) {
  vec2 right=uDreamSign.zw;
  vec2 axis=vec2(-right.y,right.x);
  float across=dot(ray.xz,axis);
  if(abs(across)<.005) return vec3(0.);
  float t=dot(uDreamSign.xy-point.xz,axis)/across;
  if(t<=0.) return vec3(0.);
  vec3 hit=point+t*ray;
  vec2 st=vec2(dot(hit.xz-uDreamSign.xy,right),hit.y-uDreamSize.x)/vec2(4.*uDreamSize.y,uDreamSize.y)+.5;
  st+=ripple*1.8;
  if(max(abs(st.x-.5),abs(st.y-.5))>.5) return vec3(0.);
  return textureLod(uDreamArt,st,1.3+min(3.,t*.031)).rgb*vec3(.87,1.13,1.39);
}
#endif
`;async function Ce(e,a,h,f){const l=L(a),{gaps:v,ceiling:m}=l,i=new oe().loadAsync(he),{pieces:n,deck:c}=ge(a),s=await i;if(!f.parent){c.dispose(),s.dispose();return}const d=new se(c,h);d.onBeforeRender=f.onBeforeRender,d.renderOrder=f.renderOrder,d.frustumCulled=!1,e.road.add(d),s.anisotropy=4;const{centre:t,height:r,road:o}=ne(a),p=new H,u={uDreamDeck:new T(p),uDreamArt:new T(s)};Object.assign(h.uniforms,u,{uDreamSign:new T(new H(t[0],t[2],o.rx,o.rz)),uDreamSize:new T(new E(t[1],r)),uDreamGaps:new T(v.map(y=>new H(y.start,y.end,y.left??-a.half,y.right))),uDreamWarning:new T(new E(v[0].warning,v[1].warning)),uDreamCeiling:new T(new E(m.start,m.end)),uDreamPads:new T(new E(l.signPad,l.splitPad))}),h.defines.DREAM_ROAD=1,h.needsUpdate=!0;const x=de(e,ye,u);x.uniforms.uRoadRain=h.uniforms.uRoadRain;const z=n.map(({batch:y,underground:P,...R})=>{const M=y.mesh(x);return M.onBeforeRender=f.onBeforeRender,(P?e.road:e.city).add(M),{...R,mesh:M}});return{pose(y,P,R,M,N){const B=R?0:le(y,P,l);p.set(y,-Math.sin(B),-Math.cos(B),R?0:N),f.visible=y!==3,d.visible=y===3;const q=M?170:270;for(const S of z)S.mesh.visible=y>=S.lap&&y<=(S.lastLap??3)&&P>=S.from-q&&P<=S.to+q,S.lowCount&&S.mesh.geometry.setDrawRange(0,M?S.lowCount:1/0)},dispose(){d.removeFromParent(),d.geometry.dispose(),s.dispose(),x.dispose();for(const y of z)y.mesh.removeFromParent(),y.mesh.geometry.dispose()}}}export{Ce as buildDeck,Re as dreamCameraCeiling,me as dreamColumns,Ae as dreamSurface};
