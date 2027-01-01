import{i as ot,F as V,M as O,S as q,z as nt,g as at,j as R,A as it,V as $,e as rt,U as N,a as E,G as ct,J,B as lt,q as ht}from"./three-itekKIU3.js";import{a5 as Q,f as K,k as A,T as I,s as M,m as C,af as dt,h as tt,ag as et,g as U,j as ft,r as vt}from"./simulation-XdBXyxDv.js";import{l as ut,d as mt,e as gt}from"./audio-BFAaQ1_u.js";import{B as pt,q as wt,u as j}from"./effects-CWepERd2.js";import{p as xt}from"./trackside--QUtk39W.js";import{a as Y}from"./atmosphere-BfB8zwNm.js";const F=1053475,D=4477543,yt={ice:10088447,rock:16757823,avalanche:16737098},bt=new Map([[3652,112],[4210,94]]);function Mt(m){const t=[],a=ut*m.step,r=(n,s,e)=>{let f=s-(bt.get(s)??100);for(const[,o]of m.course.tunnels)s>o*m.length&&(f=Math.max(f,o*m.length+13));const h=e<0?.5:0,i=a*(Math.round(f/a-h)+h);Math.abs(f-i)<6&&(f=i+(f<i?-7:7)),t.push({kind:n,s:f,side:e})};for(const{start:n,side:s}of Q)s<=0&&r("ice",n,-1),s>=0&&r("ice",n,1);for(const{s:n,side:s}of K)r("rock",n,s);return r("avalanche",A.start,A.side),t}function kt(m){const t=new pt;for(const{kind:a,side:r,s:n}of Mt(m)){const s=m.at(n,r*(m.half+1.82));s.yaw+=r*.36,s.rx=Math.cos(s.yaw),s.rz=Math.sin(s.yaw);const e=(o,d,c=.092)=>xt(s,o,d+2.69,c),f=[yt[a],1];t.box(...e(0,-1.29,-.16),.17,3.87,.17,D,s.yaw),t.box(...e(0,-2.72,-.16),.52,.28,.54,D,s.yaw);const h=m.at(n,r*(m.half+.49));t.beam([h.x,h.y-.19,h.z],e(0,-2.88,-.16),.36,.21,D),t.box(...e(0,-.49,-.11),1.92,.15,.16,D,s.yaw);for(const[o,d,c]of[[1,0,F],[.95,.028,f],[.85,.052,F],[.74,.073,f]])t.tri(e(-1.44*o,-.83*o,d),e(1.44*o,-.83*o,d),e(0,1.66*o,d),c);const i=(o,d,c,l,v)=>{const u=.5*v/Math.hypot(c-o,l-d),g=(d-l)*u,p=(c-o)*u;t.quad(e(o+g,d+p),e(o-g,d-p),e(c-g,l-p),e(c+g,l+p),F)};if(a==="ice")for(let o=0;o<6;o++){const d=o*I/6,c=Math.sin(d),l=Math.cos(d);i(0,.09,c*.56,l*.56+.09,.091);for(const v of[-1,1])i(.29*c,.29*l+.09,.44*c+l*v*.16,.44*l+.09-c*v*.16,.07)}else if(a==="rock"){const o=r;t.quad(e(0,.72),e(o*.69,-.48),e(-.2*o,-.48),e(.13*o,.11),F);for(const[d,c,l]of[[-.13,.28,.096],[-.34,-.018,.126],[-.54,-.34,.146]])t.quad(e(o*d,c+l),e(o*(d+l),c),e(o*(d-.052),c-l),e(o*(d-l),c),F)}else{t.tri(e(-.71,-.49),e(-.17,.45),e(.21,-.49),F);for(const[o,d,c]of[[.08,.32,.13],[.23,.03,.19],[.42,-.29,.21]])t.tube(e(o,d,.08),e(o,d,.11),c,F,8)}}return t}const St=`
  attribute vec4 center;
  attribute vec3 spread;
  attribute vec2 slope;
  varying vec2 vCorner;
  varying vec4 vLight;
  varying float vSeed;
  void main() {
    // Follow the local road grade so a bank or steep descent never
    // slices the lower half of a cloud into a straight horizontal band.
    vec2 lateral=vec2(viewMatrix[0].x,viewMatrix[2].x)*position.x*spread.x;
    vec3 offset=vec3(lateral.x,position.y*spread.y+dot(lateral,slope),lateral.y);
    vec4 eye=viewMatrix*vec4(center.xyz+offset,1.);
    vCorner=position.xy;
    vSeed=spread.z;
    float lit=auroraBeam(center.xyz);
    float close=smoothstep(1.5,4.3,-eye.z);
    float density=center.w*close*(1.-smoothstep(72.,214.,-eye.z));
    vec3 tint=vec3(.15,.24,.37)+lit*vec3(.36,.42,.49);
    vLight=vec4(tint,density);
    gl_Position=projectionMatrix*eye;
  }`,zt=`
  uniform sampler2D uNoise;
  uniform float uTime;
  varying vec2 vCorner;
  varying vec4 vLight;
  varying float vSeed;
  void main(){
    vec2 p=vCorner;
    vec2 uv=p*.26+vSeed+vec2(-.041,-.075)*uTime;
    vec2 whorl=texture2D(uNoise,uv).rg-.5;
    vec2 detail=texture2D(uNoise,uv*2.1+whorl*.15+uTime*.017).rg;
    float billow=length(p+whorl*.83+(detail-.5)*.39);
    float edge=(1.-smoothstep(.24,1.,billow))*(1.-smoothstep(.66,1.,length(p)));
    float light=.72+.43*detail.x+.18*p.y;
    gl_FragColor=vec4(vLight.rgb*light,vLight.a*edge);
  }`,G=144;class Wt{stream;mesh;count=0;constructor(t){const a=new ot;a.setAttribute("position",new V([-1,-1,0,1,-1,0,1,1,0,-1,1,0],3)),a.setIndex([0,1,2,0,2,3]),this.stream=wt(a,G,{center:4,spread:3,slope:2}),this.mesh=new O(a,new q({vertexShader:j+St,fragmentShader:zt,uniforms:t.uniforms,transparent:!0,depthWrite:!1})),this.mesh.frustumCulled=!1,this.mesh.renderOrder=4,t.fx.add(this.mesh)}add(t,a,r,n,s,e,f,h){if(h<.003||this.count>=G)return;const i=Math.tan(t.pitch);this.stream.slope.setXY(this.count,t.rz*i,-t.rx*i),this.stream.center.setXYZW(this.count,a,r,n,h),this.stream.spread.setXYZ(this.count++,s,e,f)}drift(t,a,r,n){const{track:s,player:e}=t,f=s.length/1920,h=Math.round(e.s/f);for(let i=h-13;i<=h+13;i++){const o=C(i,1920),d=C(o*.75487766,1),c=f*(o+.66*d);if(s.inTunnel(c))continue;const l=s.node(c),v=a.x*l.rx+a.y*l.rz,u=C(v*(.46+d*.23)+d*151,32)-16,g=(1-M(10,16,Math.abs(u)))*(1-M(52,79,Math.abs(e.s-i*f))),p=.38+d*.84;this.add(l,l.x+l.rx*u,l.y+p,l.z+l.rz*u,3.7+d*3.82,p,d,g*r*.34)}for(const i of t.all){if(i.speed<9||Math.abs(s.delta(e.s,i.s))>(n?47:76)||s.inTunnel(i.s))continue;const o=M(9,69,i.speed)*r,d=Math.sin(i.heading),c=Math.cos(i.heading),l=s.node(i.s);for(let v=0;v<4;v++){const u=v%2?-1:1,g=C(i.s*.044+t.elapsed*.55+u*.21+(v<2?.5:0),1),p=2.45+4.8*g,x=u*(.78+g*.84),w=.34+.48*g;this.add(l,i.x+c*x-d*p,i.y+w-p*Math.sin(i.pitch),i.z+d*x+c*p,.84+g*1.21,w,g,Math.sin(Math.PI*g)*o*.27)}}}finish(){this.mesh.visible=this.count>0,this.mesh.geometry.instanceCount=this.count,this.stream.upload(this.count),this.count=0}dispose(){this.mesh.removeFromParent(),this.mesh.geometry.dispose(),this.mesh.material.dispose()}}function Ct(m,t){let a,r=t.radius;for(const n of m){if(n.eliminatedAt||Math.abs(n.track.delta(n.s,t.s))>13)continue;const{right:s,forward:e,distance:f}=dt(n,n.s,n.offset,t);let h=f;const i=n.collision>0||(s<0?n.damageLeft:n.damageRight)>0;if(n===m[0]&&i&&n.speed>=0&&e<-n.halfLength){const d=-e-n.halfLength,c=Math.max(0,-e-9.6);h=Math.sqrt(Math.max(0,f**2-d**2+c**2))}if(h>=r)continue;r=h;const o=h*(1-.17*M(0,.23,t.radius-h));a={car:n,right:s,radius:o,loss:1-o/t.radius}}return a}const Pt=`varying vec3 vWorld;
varying vec3 vNormal;
varying vec3 vStone;
varying float vSnow;
void main(){
  vec3 n=normalize(vNormal);
  vec3 eye=normalize(cameraPosition-vWorld);
  vec2 face=vStone.xz+vStone.y*vec2(.63,.81);
  vec3 grain=texture2D(uNoise,face*.63).rgb;
  float crag=texture2D(uNoise,face*.21+grain.rg*.058).r;
  float vein=1.-smoothstep(.005,.027,abs(crag-.38));
  float frost=smoothstep(.46,.89,vStone.y+.94*(crag-.5));
  vec3 stone=mix(vec3(.15,.135,.18),vec3(.53,.45,.38),crag);
  stone+=vec3(.28,.21,.14)*vein;
  vec3 base=mix(stone,vec3(.7,.87,.98),frost);
  vec2 front=uHeadlights.xy-uHeadlights.zw*uBeamMount.z;
  float road=(uBeamPlane.w-dot(front,uBeamPlane.xz))/max(.8,uBeamPlane.y);
  vec3 toLamp=vec3(front.x,road+uBeamMount.y,front.y)-vWorld;
  float beam=auroraBeam(vWorld);
  float rake=sat(dot(normalize(toLamp),n));
  float rim=pow(1.-sat(dot(eye,n)),2.);
  vec3 light=vec3(.21,.276,.397)*(.91+.62*n.y);
  light+=vec3(.81,.93,1.)*beam*(.32+.87*rake);
  vec3 color=base*light*(.42+grain.g*.69+grain.b*.34);
  color+=vec3(.31,.43,.58)*rim*(.4+.22*beam);
  if(vSnow>.5) color=vec3(.52,.71,.96)*(.13+.13*sat(n.y)+.17*crag+.34*beam);
  gl_FragColor=vec4(fogged(color,vWorld),1.);
}
`,Ft=`uniform vec4 uSlide;
varying vec3 vWorld;
varying vec2 vFlow;
varying float vCover;

void main(){
  float age=uSlide.x;
  float strip=uv.y*uSlide.w;
  float crossWave=.27*sin(1.29*strip+age)+.38*sin(.47*strip-age)+.17*sin(2.1*strip+age);
  float edge=min(strip,uSlide.w-strip);
  float nose=uSlide.y+crossWave+.86*(1.-smoothstep(0.,12.,edge));
  float d=mix(nose,110.,uv.x*(.26+.74*uv.x));
  float behind=d-nose;
  // A dense, shallow tongue reaches the road under the powder cloud.
  // At the far end of the slope the ridge drops towards the observatory.
  float rock=max(.0,d-32.)*(.68+.27*smoothstep(42.,94.,d)
    -.26*smoothstep(.31,1.,uv.y)*smoothstep(35.,99.,d));
  float bank=smoothstep(5.,18.,d);
  float surge=sin(.64*d+age*6.+crossWave)*sin(.54*strip+.16*d+age*1.9);
  float swells=.59+.18*crossWave+.32*surge;
  float height=mix(.18+.31*swells,3.2+4.2*swells,bank);
  height*=uSlide.z*smoothstep(.0,14.,edge)*smoothstep(.0,2.6,behind);
  // Tuck all sides into the terrain, including where the road runs high
  // above the foot of the slope. No exposed vertical sheet at a crest.
  float hem=min(min(behind,110.-d),edge);
  vCover=smoothstep(.15,2.42,hem)*smoothstep(.0,.37,uSlide.z)*smoothstep(0.,8.,edge);
  height-=mix(.071,25.,bank)*(1.-smoothstep(0.,mix(1.9,6.,bank),hem));
  vWorld=position+normal*d+vec3(0.,rock+height-.021,0.);
  vFlow=vec2(strip,d+age*mix(2.6,10.,bank));
  gl_Position=projectionMatrix*viewMatrix*vec4(vWorld,1.);
}
`,Bt=`varying vec3 vWorld;
varying vec2 vFlow;
varying float vCover;
void main() {
  vec3 n=normalize(cross(dFdx(vWorld),dFdy(vWorld)));
  vec3 snow=texture2D(uNoise,vFlow*.019).rgb;
  float blocks=texture2D(uNoise,vFlow*.073+snow.rg*.103).g;
  float lit=min(1.16,auroraBeam(vWorld));
  float light=.081+.107*sat(n.y)+.093*sat(dot(n,vec3(.4,.53,.66)));
  light*=.41+.78*snow.r+.34*blocks;
  vec3 color=vec3(.51,.72,.96)*light+vec3(.31,.37,.43)*lit*(.61+.74*blocks);
  vec2 q=vWorld.xz-uHeadlights.xy;
  vec2 local=vec2(abs(dot(q,vec2(uHeadlights.w,-uHeadlights.z))),dot(q,uHeadlights.zw));
  vec2 contact=max(abs(local)-vec2(.82,1.94),vec2(0.));
  color*=1.-.76*exp(-dot(contact,contact)*1.58);
  vec2 rear=local-vec2(.73,-2.56);
  color+=vec3(.26,.01,.019)*exp(-dot(rear,rear));
  float cover=sat(vCover+vCover*(1.-vCover)*(blocks-.5)*3.);
  if(cover<.025) discard;
  gl_FragColor=vec4(fogged(color,vWorld),cover);
}
`,At=[...tt,et],qt=`
  varying vec3 vWorld;
  varying vec3 vNormal;
  varying vec3 vStone;
  varying float vSnow;
  void main(){
    vWorld=(instanceMatrix*vec4(position,1.)).xyz;
    mat3 basis=mat3(instanceMatrix);
    vNormal=basis*(normal/vec3(dot(basis[0],basis[0]),dot(basis[1],basis[1]),dot(basis[2],basis[2])));
    vStone=position;
    vSnow=instanceColor.r;
    gl_Position=projectionMatrix*viewMatrix*vec4(vWorld,1.);
  }`;function Lt(){const m=new ct(1,2),t=m.attributes.position;for(let a=0;a<t.count;a++){const r=t.getX(a),n=t.getY(a),s=t.getZ(a),e=1+.137*Math.sin(r*7+s*4)*Math.cos(n*8+r)+.082*Math.sin(s*15);t.setXYZ(a,Math.max(-.84+.26*s,r*e),Math.min(n*e,.81+.24*r),Math.max(s*e,-.77+.27*n))}return m.computeVertexNormals(),m}function Tt(m){const{start:t,end:a,side:r}=A,n=new J(1,1,40,106),{position:s,normal:e,uv:f}=n.attributes;for(let h=0;h<s.count;h++){const i=m.at(t+(a-t)*f.getY(h));s.setXYZ(h,i.x,i.y,i.z),e.setXYZ(h,i.rx*r,0,i.rz*r)}return n}function Nt(){const m=new O(new J,new q({uniforms:{uWeight:new N(0)},transparent:!0,depthWrite:!1,vertexShader:`
      varying vec2 vOffset;
      void main(){
        vOffset=uv*2.-1.;
        gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);
      }`,fragmentShader:`
      uniform float uWeight;
      varying vec2 vOffset;
      void main(){
        float k=1.-smoothstep(.12,1.,length(vOffset));
        gl_FragColor=vec4(.004,.009,.019,k*uWeight);
      }`}));return m.renderOrder=3,m}class _t{constructor(t,a){this.track=a,this.blocks=new nt(Lt(),new q({vertexShader:qt,fragmentShader:Y+j+Pt,uniforms:t.uniforms}),96),this.blocks.instanceMatrix.setUsage(at),this.surface=new O(Tt(a),new q({vertexShader:Ft,fragmentShader:Y+j+Bt,uniforms:{...t.uniforms,uSlide:this.flow},side:R,transparent:!0,forceSinglePass:!0})),this.surface.renderOrder=2;for(const r of[this.blocks,this.surface])r.visible=r.frustumCulled=!1,t.fleet.add(r);this.shadow.visible=!1,t.fx.add(this.shadow)}blocks;shape=new it;corner=new $;color=new rt;shadow=Nt();surface;flow=new N(new E);block(t,a,r,n,s,e,f){if(f<.01||s<.012||this.blocks.count>=this.blocks.instanceMatrix.count)return;const h=this.track.at(a,r),i=t==="snow";this.shape.rotation.set(.46*Math.sin(e*.42),-h.yaw,e,"YXZ");const o=s*M(0,.39,f),d=n-s;if(t==="stone"&&d<.46){const c=this.blocks.geometry.attributes.position,l=Math.tan(h.pitch);let v=0;for(let u=0;u<c.count;u++){const g=this.corner.fromBufferAttribute(c,u).applyQuaternion(this.shape.quaternion);v=Math.max(v,(g.x*h.rz-g.z*h.rx)*l-g.y)}n+=(o*v-s)*(1-M(0,.46,d))}this.shape.position.set(h.x,h.y+n,h.z),this.shape.scale.set(o*(i?1.5:1),o*(i?.74:1),o),this.shape.updateMatrix(),this.blocks.setMatrixAt(this.blocks.count,this.shape.matrix),this.blocks.setColorAt(this.blocks.count++,this.color.setRGB(Number(i),0,0))}fracture(t,a,r,n,s){const{car:e,right:f,loss:h}=a,{s:i,offset:o,age:d,radius:c,opacity:l}=t,v=e.yaw-this.track.at(i).yaw,u=Math.cos(v),g=Math.sin(v),p=s||e.immunity?0:M(.02,.59,e.collision);for(let x=-1;x<=1;x+=2){const w=M(-1.1,-.04,x*f)*M(0,.69,h);if(w<.01)continue;const B=p?n?8:14:3;for(let k=0;k<B;k++){const y=C(k*.75487766+x*.29,1),S=k<3,b=C(d*(2.1+y)+y,1),z=S?0:p*b*(1-b)*4,W=c*w*(S?.17+y*.18:.028+.067*y),P=x*(e.halfWidth+W*1.2+y*.47+z*.66)-f,L=S?(k-1)*.79:(y-.65)*(1.2+2.54*b),T=o+P*u+L*g;if(Math.abs(T)>this.track.half)continue;const X=i+L*u-P*g,st=W+z*(.58+y*1.26);if(this.block(S?"stone":"chip",X,T,st,W,y*I+z*3,l*(S?1:z)),S&&p){const _=this.track.at(X,T),Z=.56+b*.68;r.add(_,_.x,_.y+Z,_.z,.96+b*.89,Z,y,l*w*p*Math.sin(b*Math.PI)*.7)}}}}fall(t,a,r,n,s,e){const{s:f,offset:h,height:i,radius:o,age:d,opacity:c}=a,l=this.track.at(f,h),v=i-o,u=Ct(r.all,a),g=u?.radius??o,p=v+g+(o-g)*M(.1,.74,v);if(this.block("stone",f,h,p,g,Math.sin(f)-(e?0:h/o),c),u&&this.fracture(a,u,n,s,e),Math.abs(h)<this.track.half&&v<3.7&&(this.shadow.visible=!0,this.shadow.position.set(l.x,l.y+.031,l.z),this.shadow.rotation.set(l.pitch-Math.PI*.5,-l.yaw,0,"YXZ"),this.shadow.scale.set(o*3.27,o*4.07,1),this.shadow.material.uniforms.uWeight.value=c*.86/(1+v)),!e)for(const x of At){const w=d-x;if(w<0||w>=.91)continue;const B=U(t,r.elapsed-w),k=x===tt[0]?1:x===et?.78:.44,y=this.track.at(f,B.offset),S=M(0,.11,w)*(1-M(.19,.91,w));for(let b=0;b<(s?5:13);b++){const z=C(b*.75487766+x,1),W=b*2.4+x+Math.sin(b*1.71)*.64,P=o*.44+w*(3+5*z)*k,L=B.offset+P*Math.sin(W)-t.side*w,T=Math.max(.04,w*((2.4+z*2.61)*k-5.6*w));Math.abs(L)<this.track.half&&this.block("chip",f+Math.cos(W)*P,L,T,.036+.117*z,W+w*9,S),b<4&&n.add(y,y.x+Math.sin(W)*P*.52,y.y+.48+w*1.41,y.z+Math.cos(W)*P*.52,.66+w*3.7,.44+w*1.58,z,S*k*.67)}}}avalanche(t,a,r,n){const{front:s,age:e,strength:f}=t,{start:h,end:i,side:o}=A;if(this.surface.visible=!0,this.flow.value.set(n?0:e,o*s,f,i-h),n)return;const d=r?26:58;for(let c=0;c<d;c++){const l=C(c*.381966,1),v=C(c*.73205+e*(.46+.53*l),1),u=h+(i-h)*l+1.37*Math.sin(.52*c+e*1.72),g=c%3?.53+14.4*(1-v)**1.32:2+57*(1-v),p=s+o*g;if(o*p>103)continue;const x=this.track.at(u,p),w=M(6,21,o*p),B=Math.max(0,o*p-24)*.76,k=f*Math.sin(v*Math.PI)*M(0,12,Math.min(u-h,i-u)),y=(.81+1.86*v)*(1+w*2.4);if(a.add(x,x.x,x.y+B+y+.4,x.z,3.21+v*4.8,.47+y,l,k*(.35+w*.38)),c%2===0&&o*p<14){const S=.096+.23*w+.145*l,b=.29+4.11*w+v*(1-v)*.37;this.block("snow",u,p,b,S,v*I*o,k)}}}update(t,a,r,n){this.blocks.count=0,this.shadow.visible=this.surface.visible=!1;const{s}=t.player;for(const e of K){if(Math.abs(this.track.delta(s,e.s))>208)continue;const f=U(e,t.elapsed);f&&this.fall(e,f,t,a,r,n)}if(Math.abs(this.track.delta(s,(A.start+A.end)*.5))<276){const e=ft(t.elapsed);e&&this.avalanche(e,a,r,n)}this.blocks.visible=this.blocks.count>0,this.blocks.visible&&(this.blocks.instanceMatrix.needsUpdate=this.blocks.instanceColor.needsUpdate=!0)}dispose(){this.blocks.dispose();for(const t of[this.blocks,this.surface,this.shadow])t.removeFromParent(),t.geometry.dispose(),t.material.dispose()}}const Dt=`uniform float uTime;
uniform float uHeight;
uniform float uStorm;
uniform vec4 uMouth;
uniform vec4 uWind;
uniform vec3 uVelocity;
attribute float seed;
varying vec4 vSnow;
varying vec3 vStreak;

void main(){
  // Both clouds wrap in world coordinates. Wind and gravity keep moving the
  // flakes when the driver stops or swings the photo camera around the car.
  float farLayer=step(.52,seed);
  vec3 size=mix(vec3(34.,16.,34.),vec3(106.,41.,106.),farLayer);
  float weight=fract(seed*17.129);
  float fall=2.2+weight*3.3;
  float phase=position.x*46.+(1.5+position.z)*uTime;
  float carry=.76+.32*position.y;
  vec3 travel=vec3(uWind.x*carry,-fall*uTime,uWind.y*carry)
             +vec3(.42*sin(phase),.24*cos(phase*.87),.7*cos(phase));
  vec3 q=mod(position*size+travel-cameraPosition+.5*size,size)-.5*size;
  vec3 p=cameraPosition+q;
  vec3 edge=1.-smoothstep(.39*size,.5*size,abs(q));
  vec4 eye=viewMatrix*vec4(p,1.);
  float depth=max(.1,-eye.z);
  gl_Position=projectionMatrix*eye;

  // A flake stretches along its travel on the image plane. Camera motion
  // spreads the spray outwards at speed instead of increasing gravity.
  vec3 velocity=vec3(carry*uWind.z,-fall,carry*uWind.w)-uVelocity;
  vec3 motion=mat3(viewMatrix)*velocity;
  vec2 flow=motion.xy+eye.xy*motion.z/depth;
  float speed=max(length(flow),.001);
  float pixels=.5*uHeight*projectionMatrix[1][1]/depth;
  // Loose clusters fall as broad, soft flakes. Fine snow streaks further
  // in the wind, making the nearby powder readable even at racing speed.
  float clump=smoothstep(.68,.95,weight);
  float width=clamp((.028+.038*weight+.026*farLayer+.043*clump)*pixels,1.34+.73*clump,7.7);
  float span=min(24.,width+min(speed*(.0044-.0026*clump)*pixels,width*(3.7-2.4*clump)));
  gl_PointSize=span;
  vStreak=vec3(flow/speed,span/width);

  float portal=smoothstep(-.28,.75,dot(uMouth.xy,p.xz)+uMouth.z);
  float alpha=edge.x*edge.y*edge.z*mix(1.,portal,uMouth.w);
  alpha*=smoothstep(1.75,4.2,depth)*mix(1.,smoothstep(8.,22.,depth),farLayer);
  float lit=auroraBeam(p);
  // Avoid a sheet of white across the windscreen at the height of a gust.
  alpha*=max(uStorm,.52*uMouth.w)*(.46+.25*weight+.2*lit)*(.94-.12*farLayer);
  vSnow=vec4(vec3(.38,.51,.69)+lit*vec3(.58,.67,.78),alpha);
}
`,jt=`varying vec4 vSnow;
varying vec3 vStreak;
void main(){
  vec2 q=(gl_PointCoord-.5)*vec2(2.,-2.);
  float along=dot(q,vStreak.xy);
  float across=dot(q,vec2(-vStreak.y,vStreak.x));
  float cap=max(0.,abs(along)-1.+1./vStreak.z);
  float distanceToCore=length(vec2(across,cap))*vStreak.z;
  float alpha=(1.-smoothstep(.0,1.,distanceToCore))*(.83+.17*along);
  gl_FragColor=vec4(vSnow.rgb,vSnow.a*alpha);
}
`,H=12600;function Vt(m,t,a){const r=vt(18374),n=new lt;n.setAttribute("position",new V(Float32Array.from({length:H*3},r),3)),n.setAttribute("seed",new V(Float32Array.from({length:H},r),1));const s=new N(1),e=new ht(n,new q({vertexShader:j+Dt,fragmentShader:jt,uniforms:{...m.uniforms,uHeight:s,uWind:new N(t),uVelocity:new N(a)},transparent:!0,depthWrite:!1}));return e.frustumCulled=!1,e.renderOrder=6,e.onBeforeRender=f=>{s.value=f.getRenderTarget()?.height??f.domElement.height},e}function It(m,t){return kt(t).mesh(new q({uniforms:m.uniforms,side:R,vertexShader:`
      attribute vec4 surface;
      varying vec3 vWorld;
      varying vec3 vColor;
      void main(){
        vWorld=position;
        vColor=surface.rgb*mix(.4,1.24,surface.w);
        gl_Position=projectionMatrix*viewMatrix*vec4(position,1.);
      }`,fragmentShader:Y+`
      varying vec3 vWorld;
      varying vec3 vColor;
      void main(){
        gl_FragColor=vec4(fogged(vColor,vWorld),1.);
      }`}))}class Gt{constructor(t,a){this.world=t,this.flakes=Vt(t,this.wind,this.velocity),this.powder=new Wt(t),this.debris=new _t(t,a),this.signs=It(t,a),t.fx.add(this.flakes),t.scene.add(this.signs)}wind=new E;velocity=new $;flakes;powder;debris;signs;update(t,a,r,n){const{player:s,track:e}=t,{uStorm:f,uTime:h,uIcePatch:i,uMouth:o}=this.world.uniforms,d=n?0:h.value,c=f.value=mt(e,s.s,d);i.value.set(0,0,0);for(const{start:l,end:v,side:u}of Q)if(Math.abs(e.delta(s.s,(l+v)*.5))<289){i.value.set(l,v,u);break}if(this.flakes.visible=!n&&(c>.001||o.value.w===1),this.flakes.visible){gt(d,this.wind);const l=a.position,v=Math.hypot(l.x-s.x,l.z-s.z),u=s.speed*(1-M(16,39,v));this.velocity.set(Math.sin(s.heading)*u,Math.sin(s.pitch)*u,-Math.cos(s.heading)*u),this.flakes.geometry.setDrawRange(0,r?6700:H),c&&this.powder.drift(t,this.wind,c,r)}this.debris.update(t,this.powder,r,n),this.powder.finish()}dispose(){this.powder.dispose(),this.debris.dispose();for(const t of[this.flakes,this.signs])t.removeFromParent(),t.geometry.dispose(),t.material.dispose();this.world.uniforms.uStorm.value=0,this.world.uniforms.uIcePatch.value.set(0,0,0)}}export{Gt as AuroraStorm};
