import{T as ie,Z as F,a3 as se,d as re,R as le,L as ee,_ as E,V as x,U as W,p as _,Y as R,u as ce,a4 as he,a5 as ue,W as fe,$ as de,v as G,S as B,j as H,M as P,o as pe,y as me,e as k,a6 as ve,a7 as ye,K as D,a as y,a8 as K,H as ge,a9 as Y,s as xe,Q as we,a1 as be}from"./three-itekKIU3.js";import{a as te,r as ne,s as q,w as ke,b as Se,Y as Te,u as ze,X as Le}from"./simulation-XdBXyxDv.js";import{aR as V,aU as De,p as Q,a as I,aV as Me,aW as Z,aM as Pe,aX as Ce,aY as $,n as Re,aZ as Ae,u as We,E as Ve}from"./effects-CWepERd2.js";import{d as Fe}from"./trackside--QUtk39W.js";import{a as ae}from"./atmosphere-BfB8zwNm.js";function oe(t,e,n){const o=document.createElement("canvas");o.width=t,o.height=e,n(o.getContext("2d"));const i=new se(o);return i.anisotropy=4,i}function Be(){const t=ne(94817),e=512,n=new Uint8Array(e*e*4),o=[5,10,20,40,80,160,320].map(u=>{const l=new Float32Array(u*u);for(let p=0;p<l.length;p++)l[p]=t();const g=new Uint16Array(e),U=new Uint16Array(e),N=new Float64Array(e);for(let p=0;p<e;p++){const T=p*u/e;g[p]=Math.floor(T),U[p]=(g[p]+1)%u;const w=T-g[p];N[p]=w*w*(3-2*w)}function j(p,T){const w=p*u;for(let z=0;z<e;z++){const J=N[z];T[z]=(1-J)*l[w+g[z]]+J*l[w+U[z]]}}const O=new Float64Array(e),A=new Float64Array(e),X=new Float64Array(e);return j(0,A),{values:X,sample(p){(p===0||g[p]!==g[p-1])&&(O.set(A),j(U[p],A));const T=N[p];for(let w=0;w<e;w++)X[w]=(1-T)*O[w]+T*A[w]}}}),[i,r,a,c,f,d,h]=o.map(u=>u.values);function m(u){for(let l=0;l<e;l++){const g=4*(u*e+l);n[g]=(i[l]*.38+r[l]*.26+a[l]*.16+c[l]*.1+f[l]*.064+d[l]*.025+h[l]*.015)*255,n[g+1]=(c[l]*.21+f[l]*.29+d[l]*.25+h[l]*.25)*255,n[g+2]=t()*255,n[g+3]=t()*255}}for(let u=0;u<e;u++){for(const l of o)l.sample(u);m(u)}const v=new re(n,e,e,le);return v.magFilter=ee,v.minFilter=E,v.generateMipmaps=!0,v.wrapS=v.wrapT=F,v.needsUpdate=!0,v}function Ue(t,e){const n="#fff0cf",o="#47162a";for(const[i,r]of[[165,o],[154,n],[140,o],[134,n]])t.fillStyle=r,t.beginPath(),t.ellipse(192,158,i*1.07,i*.91,-.19,0,Math.PI*2),t.fill();t.fillStyle=o,t.font='900 italic 210px "Barlow Condensed", Impact',t.fillText(e,183,229,230),t.translate(678,158);for(const i of[-1,1]){t.save(),t.scale(i,1);for(let r=0;r<3;r++)t.fillStyle=r===1?n:o,t.beginPath(),t.moveTo(120,-44+r*34),t.lineTo(320-r*28,-71+r*44),t.lineTo(292-r*28,-39+r*40),t.lineTo(120,-21+r*34),t.fill();t.restore()}t.fillStyle=n,t.strokeStyle=o,t.lineWidth=10,t.beginPath(),t.ellipse(0,0,169,86,0,0,Math.PI*2),t.fill(),t.stroke(),t.fillStyle=o,t.font='900 italic 86px "Exo 2", Arial',t.fillText("MIRA",-4,30,250)}function Ne(t,e){const n=e.code==="H1",o=n?"#42f6fb":"#ff4a2a";t.transform(1,0,-.2,1,72,0),t.fillStyle="#111626",t.beginPath(),t.moveTo(0,24),t.lineTo(310,24),t.lineTo(362,64),t.lineTo(949,64),t.lineTo(949,190),t.lineTo(841,255),t.lineTo(330,255),t.lineTo(287,294),t.lineTo(0,294),t.fill(),t.fillStyle=o,t.font='900 275px "Barlow Condensed", Impact',t.fillText(e.number,155,252,266),t.fillStyle="#fff",t.font='900 142px "Exo 2", Arial',t.fillText(e.make,630,192,561),t.strokeStyle=o,t.lineWidth=12,t.beginPath(),t.moveTo(346,224),n?(t.lineTo(508,224),t.lineTo(545,195),t.lineTo(589,267),t.lineTo(631,213),t.lineTo(663,224)):(t.lineTo(603,224),t.lineTo(656,272),t.lineTo(733,224)),t.lineTo(847,224),t.stroke()}function Ie(t,e){const n="#0d1120",o="#f6f9ff",i=e.code==="RS",r=e.code==="S9",a=i?"#d9ff19":r?"#ff5227":"#ff3491";if(t.translate(0,194),t.textAlign="center",e.code==="SP")return Ue(t,e.number);if(e.code==="XR"||e.code==="H1")return Ne(t,e);if(r){for(const[c,f]of[[154,n],[145,o],[135,n],[129,o]])t.fillStyle=f,t.beginPath(),t.arc(169,158,c,0,Math.PI*2),t.fill();t.fillStyle=n,t.font='900 italic 225px "Barlow Condensed",Impact',t.fillText(e.number,162,237,202)}else t.fillStyle=n,t.fillRect(14,7,321,299),t.fillStyle=i?o:a,t.fillRect(24,60,301,i?236:9),t.fillStyle=i?a:o,t.font='900 italic 40px "Exo 2",Arial',t.fillText("NIGHTRUSH",174,49,281),t.fillStyle=i?n:o,t.font='900 285px "Barlow Condensed",Impact',t.fillText(e.number,174,277,274);t.transform(1,0,-.19,1,385,0),t.textAlign="left",t.font='900 150px "Exo 2",Arial',t.lineJoin="round",t.lineWidth=14,t.strokeStyle=n,t.strokeText(e.make,0,146,612),t.fillStyle=o,t.fillText(e.make,0,146,612),t.fillStyle=n,t.fillRect(4,173,626,82),t.fillStyle=a;for(let c=0;c<3;c++)t.fillRect(17+c*34,184,22,60);t.fillStyle=o,t.font='900 74px "Barlow Condensed",Impact',t.fillText(i?"RS  /  RALLY TEAM":r?"S9  /  V8 SPORT":"LM  /  ENDURANCE",141,241,468)}function Ee(t){return oe(1024,512,e=>{const n=te[t];if(e.fillStyle="#100f19",e.fillRect(0,0,512,188),e.strokeStyle="#e1dede",e.lineWidth=5,e.strokeRect(8,9,496,169),e.fillStyle="#d4e5ff",e.textAlign="center",e.font='900 italic 32px "Exo 2",Arial',e.fillText("N I G H T   R U S H",256,49),e.font='900 114px "Barlow Condensed",Impact',e.fillText("NR - "+n.number,256,150),e.fillStyle="#c7cdd6",e.font='900 italic 55px "Exo 2",Arial',e.fillText(n.make.split("").join(" "),766,113,470),t>=3)return Ie(e,n);e.save(),e.translate(0,194),e.transform(1,0,-.19,1,62,0),e.fillStyle="#fff",e.fillRect(15,0,312,312),e.fillStyle="#000",e.textAlign="center",e.font='900 45px "Barlow Condensed",Impact',e.fillText("NIGHTRUSH",171,50),e.font='900 284px "Barlow Condensed",Impact',e.fillText(n.number,171,274,285),e.fillStyle="#fff",e.textAlign="left",e.font='900 104px "Exo 2",Arial',e.fillText(n.make,357,123,572),e.fillRect(357,147,551,7),e.font='900 56px "Barlow Condensed",Impact',e.fillText("S P E C   //  "+n.code+"   RACING",352,226,548),e.restore()})}function Ge(){return oe(1024,512,t=>{const e=t.createLinearGradient(0,0,0,512);for(const[o,i]of[[0,"#353955"],[.31,"#273961"],[.46,"#557494"],[.48,"#15122e"],[.55,"#0a0816"],[1,"#17172c"]])e.addColorStop(o,i);t.fillStyle=e,t.fillRect(0,0,1024,512);const n=ne(1839);for(let o=0;o<100;o++){const i=n()*1024,r=n()*32+5,a=n()*125;t.fillStyle=n()>.4?"#15152b":"#0b0c16",t.fillRect(i,267-a,r,a),t.fillStyle=["#c7edff","#55ccff","#593f79","#fd6fb1","#ffc582"][o%5];for(let c=0;c<14;c++)n()>.57&&t.fillRect(i+3,268-c*9,r*.48,2)}for(const[o,i,r,a,c]of[[0,125,238,8,"#80d6ff"],[24,142,198,2,"#c9f5ff"],[312,97,298,27,"#f9f6ff"],[345,131,272,5,"#d4eaff"],[69,192,17,68,"#98f3ff"],[118,199,68,24,"#72a8ff"],[470,182,11,78,"#77ecff"],[515,164,44,94,"#4bcbff"],[606,207,86,17,"#dce6fe"],[691,178,6,90,"#ffa0f3"],[724,160,40,79,"#ff247b"],[796,221,203,6,"#f32552"],[821,173,80,21,"#d93e90"],[766,142,188,5,"#ff8aa9"],[23,340,384,6,"#365196"]])t.fillStyle=c,t.fillRect(o,i,r,a)})}const C=new Map;function qe(t){return C.has(t)||C.set(t,Ee(t)),C.get(t)}async function rt(){const t=new ie,[e,n,o,i,r,a]=await Promise.all([t.loadAsync("./art/billboards.webp"),t.loadAsync("./art/asphalt.jpg"),t.loadAsync("./art/clouds.webp"),t.loadAsync("./art/weathering.jpg"),t.loadAsync("./art/offices.webp"),t.loadAsync("./art/shops.webp")]);return e.anisotropy=4,n.wrapS=n.wrapT=o.wrapS=F,n.anisotropy=8,i.wrapS=i.wrapT=F,i.anisotropy=4,{ads:e,asphalt:n,clouds:o,weathering:i,offices:r,shops:a}}function lt(){for(const t of C.values())t.dispose();C.clear()}function _e(t,e,n,o){const r=Math.abs(o?.speed??0),a=-(n?.14:.47)*Math.tanh((o?.lean??0)/.045),c=n?0:.74*(o?.suspension??0),f=q(0,55,r),h=.014+(n?0:(.029-.018*f)*Math.sin(e*2.8))+.048*a*a;t.rotation.set(c,0,a),t.position.set(.54*Math.sin(a),h+.54*(1-Math.cos(a)),0)}function He(t,e=new x){return t===1?e.set(.364,.119,-1).normalize():t===3?e.set(-.49,.148,-1).normalize():t===4?e.set(-.18,.29,-1).normalize():e.set(.13,.34,-1).normalize()}function je(t,e){const n=new x(t.mapX,0,t.mapZ),o=new pe(-1,1,1,-1,1,3200);o.position.copy(n).addScaledVector(e,1600),o.lookAt(n),o.updateMatrixWorld();const i=new me,r=new x;for(const a of t.nodes)i.expandByPoint(r.set(a.x,a.y,a.z).applyMatrix4(o.matrixWorldInverse));return o.left=i.min.x-110,o.right=i.max.x+110,o.top=i.max.y+65,o.bottom=i.min.y-65,o.updateProjectionMatrix(),o}class Oe{uniforms={uSunDepth:new W(null),uSunVP:new W(new R),uSunTexel:new W(new _)};target;bake(e,n,o,i,r){if(this.clear(),r||n.index!==1&&n.index!==3)return;const a=Math.min(e.capabilities.maxTextureSize,4096),c=a/2,f=new ce(a,c,he);f.compareFunction=ue,f.magFilter=f.minFilter=ee;const d=new fe(a,c,{depthTexture:f,format:de});this.target=d;const h=je(n,o),m=new G,v=new B({side:H,colorWrite:!1,polygonOffset:!0,polygonOffsetFactor:1.3,polygonOffsetUnits:2,vertexShader:`attribute vec4 surface;
        void main() {
          bool moving=surface.a>=32. && surface.a<37.;
          gl_Position=(moving || surface.a==21.) ? vec4(2.,2.,2.,1.) : projectionMatrix*modelViewMatrix*vec4(position,1.);
        }`,fragmentShader:"void main(){gl_FragColor=vec4(0.);}"});for(const l of i){const g=new P(l.geometry,v);g.matrixAutoUpdate=!1,l.updateWorldMatrix(!0,!1),g.matrix.copy(l.matrixWorld),m.add(g)}const u=e.getRenderTarget();try{e.setRenderTarget(d),e.render(m,h),this.uniforms.uSunVP.value.multiplyMatrices(h.projectionMatrix,h.matrixWorldInverse),this.uniforms.uSunDepth.value=f,this.uniforms.uSunTexel.value.set(1/a,1/c)}finally{e.setRenderTarget(u),v.dispose()}}clear(){this.target?.dispose(),this.target=void 0,this.uniforms.uSunDepth.value=null,this.uniforms.uSunTexel.value.set(0,0)}}const Xe=`attribute vec4 surface;
varying vec3 vWorld;
varying vec3 vLocal;
varying vec3 vNormal;
varying vec4 vData;
varying vec2 vUV;
#if defined(DREAM_RIBBON) && defined(DREAM_ROAD)
varying vec2 vPanel;
#endif
#ifdef CAR
uniform vec2 uDamage;
uniform vec4 uWheelPhase;
#ifdef DREAM_RIVAL
uniform float uReflection;
uniform mat4 uToRoad;
#endif
#elif defined(CITY)
uniform float uTime;
#endif
void main() {
  vec3 local = position;
  vec3 n = normal;
  vData = surface;
#ifdef CAR
  // The caliper belongs to the same draw as the spinning wheel. Cancel
  // its rotation about the axle, keeping steering and suspension intact.
  mat2 phase=mat2(uWheelPhase.x,uWheelPhase.y,-uWheelPhase.y,uWheelPhase.x);
  if (surface.a >= 32.) {
    local.yz=phase*local.yz;
    n.yz=phase*n.yz;
  } else if (surface.a==14. || surface.a==15.) {
    // Compress only the rubber. Work in the non-spinning axle frame so
    // the contact patch stays under the hub through steering and banking.
    // This is the same quadratic roll-off as mountedWheel on the stand.
    vec2 tyre=local.yz*phase;
    float radius=uWheelPhase.z, squash=uWheelPhase.w;
    float height=tyre.x+radius;
    float patchDepth=.58*squash, transition=2.*(squash-patchDepth);
    if(height<patchDepth+transition) {
      float slope=max(0.,(height-patchDepth)/transition);
      tyre.x=-radius+squash+.5*transition*slope*slope;
      local.yz=phase*tyre;
      vec2 axleNormal=n.yz*phase;
      axleNormal.y*=slope;
      n=normalize(vec3(n.x*slope,phase*axleNormal));
    }
  }
  // Body and wheel geometry are shared by every copy of this model. Only
  // deform the affected door, in local space, including its reflection normal.
  float damage = position.x < 0. ? uDamage.x : uDamage.y;
  if (damage >= .55 && abs(position.x) > .82 && surface.a == 23.) {
    vec2 scale = vec2(3.9, 2.15);
    vec2 d = (position.yz - vec2(.47, -.26)) * scale;
    float dome = max(0., 1. - dot(d, d));
    float depth = sign(position.x) * .071 * damage * dome;
    local.x -= depth * dome;
    n.yz -= 4. * depth * d * scale * n.x;
  }
#elif defined(CITY)
  // The UV of a blade is its position in the plane normal to the shaft.
  // Rotate there, keeping the static hub and its world-space lighting fixed.
  if(surface.a>=32. && surface.a<34.) {
    float angle=(surface.a-32.)*uTime;
    float c=cos(angle),s=sin(angle);
    vec2 d=mat2(c,s,-s,c)*uv-uv;
    local+=vec3(normal.z*d.x,d.y,-normal.x*d.x);
    vData.a=0.;
  }else if(surface.a>=34. && surface.a<37.){
    // The crowd's feet stay planted. Each spectator has a phase and a
    // seat height, shared by their clothing, hands and light sticks.
    float h=max(0.,local.y-uv.y);
    float phase=uv.x+uTime*(4.5+.48*uv.x);
    local.y+=.033*min(h,1.)*sin(phase);
    local.x+=.016*h*h*sin(phase*.57);
    vData.a-=34.;
  }
#endif
  vec4 p = modelMatrix * vec4(local, 1.);
  vLocal = position;
  vWorld = p.xyz;
  vNormal = mat3(modelMatrix) * n;
  vUV = uv;
#ifdef DREAM_RIVAL
  // Wet road reflections are sampled in unfolded deck coordinates. Keep
  // the reflection attached to the tyres as the car climbs the wall.
  if(uReflection==1.) p=uToRoad*p;
#endif
#ifdef DREAM_RIBBON
#ifdef DREAM_ROAD
  // Fade between asphalt and curtain-wall glazing using the actual twist
  // at this section, even when the driver has selected a steady horizon.
  vPanel=abs(sin(aTurns.xy));
#endif
  // Keep the tyre footprint and its lighting planar. Further along the road,
  // each section shows the difference between its roll and the driver's.
  // Position-based shading stays in the same unfolded metres as the physics.
  p.xyz=twistRibbon(p.xyz);
#endif
  gl_Position = projectionMatrix * viewMatrix * p;
}
`,Je=`// Exhibition paint masks, wheel lettering, grille weave and machined details.
varying vec3 vWorld;
varying vec3 vLocal;
varying vec3 vNormal;
varying vec4 vData;
varying vec2 vUV;
uniform sampler2D uDesign;
uniform vec3 uPaint;
uniform vec3 uWheels;
uniform vec3 uGlow;
uniform float uModel;
uniform float uDecals;

float stripe(float v,float center,float radius) {
  float aa=max(.0005,fwidth(v)*.54);
  return 1.-smoothstep(radius-aa,radius+aa,abs(v-center));
}

vec3 livery(vec3 c,vec3 p,float up,bool deck,bool flank) {
  float dark=step(.552,dot(c,vec3(.285,.617,.098)));
  vec3 vinyl=mix(vec3(.98,.98,.99),vec3(.044,.046,.057),dark);
  float x=abs(p.x);
  if(uModel==8.) {
    // A number panel on each intake. Keep the graphic clear of the
    // saddle and the gaps between the two pairs of lift pods.
    if(x>.388 && p.z<-.51 && p.z>-1.33) {
      vec2 uv=vec2(.5-(p.z+.929)*sign(p.x)/.68,(p.y-.547-.025*(p.z+.929))/.194);
      if(uv.x>0. && uv.x<1. && uv.y>0. && uv.y<1.) {
        vec4 mark=texture2D(uDesign,uv*vec2(1.,.62));
        c=mix(c,mark.rgb*1.22,mark.a);
      }
    }
    if(p.z>.61 && p.z<1.45 && x>.28) {
      float sweep=p.z+.52*p.y;
      c=mix(c,vinyl,max(stripe(sweep,1.405,.05),stripe(sweep,1.515,.017)));
    }
  }
  // Project the numbers into the door opening of each model. In particular
  // the VX door dives inwards well ahead of the side intake.
  else if(x>.745 && p.y<.963 && p.y>.13) {
    vec3 door=uModel==1.?vec3(-.359,.859,.349):uModel==2.?vec3(.024,1.119,.417):
              uModel==3.?vec3(-.132,1.16,.421):uModel==4.?vec3(.041,1.142,.407):
              uModel==5.?vec3(-.346,.837,.372):uModel==6.?vec3(-.055,1.068,.366):
              uModel==7.?vec3(-.326,.793,.369):vec3(-.131,1.131,.394);
    vec2 uv=vec2(-(p.z-door.x)*sign(p.x)/door.y+.5,(p.y-door.z)/(.285*door.y));
    if(uv.x>0. && uv.x<1. && uv.y>0. && uv.y<1.) {
      vec4 logo=texture2D(uDesign,uv*vec2(1.,.62));
      // The original designs are paint masks. The rally, muscle and
      // endurance panels use printed ink with its own light and dark areas.
      vec3 printColor=uModel>2.5 ? logo.rgb*1.29 : mix(c*.92,vinyl*1.32,logo.r);
      c=mix(c,printColor,logo.a);
    }
    float belt=p.y-.013*clamp(p.z,-.963,.993);
    float tape=max(stripe(belt,.241,.024),stripe(belt,.282,.006));
    // On the wide noses terminate the tape on the sill, before it could
    // wrap onto part of an intake or the vertical return of a bumper.
    if(uModel!=0. && uModel!=1. && uModel!=2.) tape*=1.-smoothstep(.95,1.06,abs(p.z));
    if(uModel==1. || uModel==2.) {
      float stop=uModel==1.?.86:.786;
      float edge=max(.001,fwidth(x)*.65);
      tape*=smoothstep(stop-edge,stop+edge,x);
    }
    if(uModel==3. || uModel==4. || uModel==5. || uModel==7.) tape=0.;
    float slash=p.z+(uModel==1.||uModel==5.||uModel==7.?.455*p.y+.023:.655*p.y);
    float accents=max(stripe(slash,1.368,.051),stripe(slash,1.477,.017));
    // Stop the two stripes on the outer shoulder, clear of the
    // curved window frame, the hardware and the rear aero fittings.
    float top=uModel==1.?.853:uModel==5.?.885:uModel==6.?.787:
              uModel==7.?.872:uModel==0.?.874:.921;
    float aa=max(.0006,fwidth(p.y)*.59);
    accents*=1.-smoothstep(top-aa,top+aa,p.y);
    if(!deck && !flank)accents=0.;
    c=mix(c,vinyl,max(tape,accents));
  }
  // Test against the car's contact plane even on a wall or an inverted road.
  if(uDecals>1.5 && (deck || up>.46)) {
    if(uModel==8.) {
      if(p.y>.64) c=mix(c,vinyl,max(stripe(x,.055,.037),stripe(x,.111,.006)));
    } else if(p.y>.39 && (uModel<2.5 || p.z<1.7 || p.y>.74)
              && (uModel!=7. || p.z<0. || p.z>1.59)) {
      // Stop at the stamped leading edge, including on a nose that is
      // almost horizontal. Leave the bumper and recessed ducts unwrapped.
      float wrap=max(stripe(x,.096,.072),stripe(x,.193,.009));
      if(deck && vUV.y<0.) {
        float aa=max(.0005,.5*fwidth(vUV.y));
        wrap*=1.-smoothstep(-aa,aa,vUV.y+1.);
      } else if(!deck && p.z<0. && p.y<.78) wrap=0.;
      c=mix(c,vinyl,wrap);
    }
  }
  return c;
}

vec3 plate(float type) {
  vec2 uv=vec2((type==9.?0.:.5)+vUV.x*.5,.634+vUV.y*.366);
  vec4 mask=texture2D(uDesign,uv);
  if(type==10. && mask.a<.24) discard;
  return mix(vec3(.035,.031,.06),mask.rgb,mask.a);
}

vec3 brakeDisc(vec3 c,vec3 envLight,float sky) {
  // The braking track is brighter than the oxidised shoulders. Concentric
  // lathe marks and a broad brushed reflection stay centred on the axle.
  float rings=length(vLocal.yz)*278.;
  float polish=sin(2.*PI*rings)*(1.-smoothstep(.13,.48,fwidth(rings)));
  float track=smoothstep(.0,.083,min(vUV.y,1.-vUV.y));
  float sheen=.5+.5*cos(2.*atan(vLocal.z,vLocal.y)+.47);
  return c*(.289+.156*sky+.094*track+.057*polish+.089*sheen)+.16*envLight;
}

vec3 tyre(vec3 c,float type,float sky) {
  if(type==14.) {
    // U measures shoulder blocks. The running surface and its channels
    // are actual geometry. Use the same pitch for the finer rubber cuts.
    float t=abs(vUV.y-.5);
    bool gravel=uModel==3.;
    float pitch=vUV.x+(gravel?2.1:1.73)*t+.5*step(.5,vUV.y);
    float band=max(.006,.52*fwidth(pitch));
    float w=gravel?.115:.058;
    float notch=1.-smoothstep(w-band,w+band,abs(fract(pitch)-.5));
    notch*=smoothstep(gravel?.025:.14,gravel?.16:.27,t)*(1.-smoothstep(.43,.5,t));
    float sipe=1.-smoothstep(.029-band,.029+band,abs(fract(pitch-3.4*t)-.5));
    sipe*=smoothstep(.024,.06,t)*(1.-smoothstep(.145,.21,t));
    float cut=1.-smoothstep(.026-band,.026+band,abs(fract(pitch+.5)-.5));
    cut*=smoothstep(.23,.31,t)*(1.-smoothstep(.398,.472,t));
    float blocks=max(notch,.68*max(cut,sipe))*(1.-smoothstep(.12,.55,band));
    float wear=smoothstep(.31,.41,t)*(1.-smoothstep(.429,.492,t));
    c*=1.+.154*wear-.82*blocks;
  } else if(type==15.) {
    // Mirroring the wheels changes the winding of the moulded lettering.
    vec2 dx=dFdx(vUV), dy=dFdy(vUV);
    float arc=fract(vUV.x*2.+.5)-.5;
    float along=arc*sign(dx.y*dy.x-dx.x*dy.y);
    vec2 uv=vec2(.75+clamp(1.66*along,-.24,.24),.818+(.5-vUV.y)*.233);
    float logo=texture2D(uDesign,uv).a*(1.-smoothstep(.124,.146,abs(arc)));
    float aa=max(fwidth(vUV.y),.012);
    float rib=abs(abs(vUV.y-.5)-.376);
    float bead=(1.-smoothstep(.006,aa+.009,rib))*min(1.,.045/aa);
    // Fine mould striations between the badges. The relieved sidewall
    // also catches a glancing highlight along both protective rings.
    float angle=vUV.x*288.+vUV.y*.52;
    float hatch=cos(2.*PI*angle)*(1.-smoothstep(.12,.48,fwidth(angle)));
    hatch*=smoothstep(.16,.20,abs(arc))*(1.-smoothstep(.21,.29,abs(vUV.y-.5)));
    c*=.87+.19*sin(PI*vUV.y)+.1*hatch;
    if(uModel==3.) {
      float pitch=38.*vUV.x+1.55;
      float block=.5+.5*cos(2.*PI*pitch);
      c*=1.+(.56*block-.21)*(1.-smoothstep(.1,.24,vUV.y))*(1.-smoothstep(.23,.69,fwidth(pitch)));
    }
    c+=vec3(.074,.076,.079)*logo*(.61+.42*sky)*(1.-smoothstep(.12,.29,aa))+.049*bead;
  }
  // A fine rubber grain follows the tyre round the contact patch. Filter
  // it out below pixel scale instead of adding noise in screen space.
  vec2 p=vec2(vUV.x*(type==14.?30.:960.),vUV.y*(type==14.?110.:24.));
  float grain=fract(52.982*fract(dot(floor(p),vec2(.06711,.00584))))-.5;
  return c*(1.+.184*grain*(1.-smoothstep(.45,1.7,max(fwidth(p.x),fwidth(p.y)))));
}

vec3 honeycomb(float type,vec3 c,vec3 envLight) {
  vec2 pos=type==13.?vLocal.xy:type==20.?vLocal.zy:vLocal.xz;
  // Perforated speaker covers are finer than the honeycomb in a duct.
  vec2 cell=pos*(type==12.?224.:type==21.?64.:51.);
  float aa=max(.012,.43*max(fwidth(cell.x),fwidth(cell.y)));
  // Two interlocking triangular lattices, with the bevel catching
  // light on the lower inside edge of each cell.
  vec2 stepSize=vec2(1.,1.732051);
  vec2 a=mod(cell,stepSize)-.5*stepSize;
  vec2 b=mod(cell+.5*stepSize,stepSize)-.5*stepSize;
  vec2 q=dot(a,a)<dot(b,b)?a:b;
  if(type==12.) {
    float radius=length(q);
    float opening=1.-smoothstep(.278-aa,.278+aa,radius);
    float edge=1.-smoothstep(.004,.05+aa,abs(radius-.31));
    vec3 grille=c*.636+min(envLight,vec3(1.))*.038+.014;
    vec3 surface=mix(grille,c*.067,opening)+edge*(.025-.077*q.y);
    return mix(surface,c*.47+.011,smoothstep(.135,.495,aa));
  }
  float d=max(dot(abs(q),vec2(.5,.8660254)),abs(q.x));
  float open=1.-smoothstep(.404-aa,.404+aa,d);
  float bevel=(1.-smoothstep(.0,.051+aa,abs(d-.412)))*min(1.,.072/aa);
  vec3 frame=c*.69+min(envLight,vec3(1.))*.093+.018;
  vec3 mesh=mix(frame,c*.087,open)+bevel*(.053-.127*q.y);
  return mix(mesh,c*.31+.013,smoothstep(.125,.51,aa));
}

float twill(vec3 p) {
  vec2 uv=vec2(p.x+.62*p.y,p.z-.82*p.y)*237.;
  vec2 w=fwidth(uv);
  vec2 f=fract(uv);
  float over=step(2.,mod(floor(uv.x)-floor(uv.y),4.));
  float strand=mix(f.x,f.y,over);
  float thread=.85*over+.28*sin(PI*strand)+.07*cos(8.*PI*strand)*(1.-smoothstep(.04,.18,length(w)));
  return mix(thread,.58,smoothstep(.24,.98,max(w.x,w.y)));
}
`,Ke=`uniform sampler2D uSoftbox;
uniform samplerCube uCity;
uniform samplerCube uCityNext;
uniform vec4 uLocalLight;
uniform vec4 uFixtures[4];
uniform vec3 uLampColor;
uniform vec3 uFrontLamp;
uniform vec3 uRearLamp;
uniform vec4 uWheelPhase;
uniform float uThrust;
uniform vec3 uBoostTint;
uniform vec3 uBarrier;
uniform vec4 uExhaust;
uniform float uSweep;
uniform float uBrake;
uniform float uReverse;
uniform float uGhost;
uniform float uPlayer;
uniform vec2 uDamage;
uniform float uBodyFade;
uniform float uDriverView;

vec3 env(vec3 r, float rough) {
  vec2 uv=vec2(.5+atan(r.z,r.x)*.15915494, .5+asin(clamp(r.y,-1.,1.))*.31830989);
  vec3 strips=texture2D(uSoftbox,uv,rough*3.).rgb;
  vec3 probeRay=r*uCityFrame;
  vec3 city=textureCube(uCity,probeRay,rough*4.).rgb;
  vec3 lights=pow(strips,vec3(1.6))*1.53;
  if(uStudio>.5) return mix(lights,city,.53) + vec3(.08,.11,.18)*max(0.,r.y);
  if(uLocalLight.z>0.) city=mix(city,textureCube(uCityNext,probeRay,rough*4.).rgb,uLocalLight.z);
  if(uDanger>.5) return city*.83+passAmbient*(lights*.052+vec3(.012,.021,.043)*max(.0,r.y));
  // The road is deliberately excluded during capture to avoid feedback.
  // Tint downward-facing panels with the dark tarmac directly below them.
  city=mix(city,vec3(.079,.084,.12)+city*.12,1.-smoothstep(-.51,-.085,r.y));
  // The wet city keeps a second, sharp row of shop lights even on a
  // straight where the main reflection looks down the empty street.
  float shop=uTheme==0.?.42:uTheme==2.?.205:.087;
  return city*.95+lights*shop+vec3(.022,.038,.071)*max(0.,r.y);
}

// A broad lobe on the same pair of local probes colours the pigment.
// This catches cool snow, warm tunnel walls and the changing dawn sky
// independently from the much sharper reflection in the clear coat.
vec3 ambientLight(vec3 n) {
  vec3 axis=n*uCityFrame;
  float lod=log2(float(textureSize(uCity,0).x))-1.7;
  vec3 light=textureLod(uCity,axis,lod).rgb;
  if(uLocalLight.z>0.) {
    lod=log2(float(textureSize(uCityNext,0).x))-1.7;
    light=mix(light,textureLod(uCityNext,axis,lod).rgb,uLocalLight.z);
  }
  return min(light,vec3(.97))*smoothstep(-.56,.22,n.y);
}

// The R7 has 32 prisms behind each guide. Integrate the thin filament
// over a pixel and fade individual emitters before they begin to alias.
vec3 ringLamp(vec2 p) {
  float r=length(p);
  float width=max(.001,.48*fwidth(r));
  float body=smoothstep(.524-width,.64+width,r)*(1.-smoothstep(.765-width,.877+width,r));
  float wire=(1.-smoothstep(.022,.043+width,abs(r-.617)))*min(1.,.071/width);
  float detail=1.-smoothstep(.023,.108,width);
  float pulse=.5-.5*cos(32.*atan(p.y,p.x));
  float prisms=(1.-smoothstep(.013,.055+width,abs(r-.736)))*mix(.43,pulse,detail);
  return vec3(.27,.008,.021)+body*vec3(.92,.017,.024)+
         vec3(1.17,.81,.65)*(wire+.49*prisms);
}

float jointCorner(vec2 distances,float radius) {
  vec2 q=radius-distances;
  return radius-min(0.,max(q.x,q.y))-length(max(q,vec2(0.)));
}

// Ceramic dots taper from the bonded rim into the clear area. Once the
// dots are smaller than a pixel, fade into the average printed coverage.
float glassBorder(vec2 uv) {
  vec2 edge=min(uv,1.-uv);
  float d=min(edge.x,edge.y);
  float seal=1.-smoothstep(.008,.024,d);
  float fade=1.-smoothstep(.018,.047,d);
  vec2 cell=uv*vec2(108.,193.);
  float aa=max(.003,.53*max(fwidth(cell.x),fwidth(cell.y)));
  cell.y+=.5*mod(floor(cell.x),2.);
  float r=.391*fade;
  float dotInk=1.-smoothstep(r-aa,r+aa,length(fract(cell)-.5));
  return max(seal,mix(dotInk*fade,PI*r*r,smoothstep(.1,.51,aa)));
}

vec3 passingLamps(vec3 n,vec3 refl,float gloss,float range,inout vec3 direct) {
  vec3 sum=vec3(0.);
  vec3 tube=mix(uTheme==0.?uSecondary:uPrimary,vec3(.8,.91,1.),.33);
  float daylight=float(uTheme==1. || uTheme==3.);
  for (int i=0;i<4;i++) {
    vec4 source=uFixtures[i];
    vec3 v=source.xyz-vWorld;
    float d2=max(.01,dot(v,v));
    vec3 l=v*inversesqrt(d2);
    vec3 tint=source.w<0.?tube:uLampColor*(1.-.73*daylight);
    float distanceFalloff=abs(source.w)*135.*range/(36.+d2);
    float beam=sat(dot(n,l));
    float glint=sat(dot(refl,l));
    float sparkle=.33*pow(glint,52.)+1.34*pow(glint,341.);
    direct+=tint*distanceFalloff*beam*.138;
    sum+=tint*distanceFalloff*beam*gloss*sparkle;
  }
  return sum;
}

void main(){
  // Screen-door fade preserves depth on overlapping panels, tyres and glass.
  if (uBodyFade<1. && hash21(floor(gl_FragCoord.xy))>=uBodyFade) discard;
  vec3 n=normalize(vNormal);
  vec3 eye=normalize(cameraPosition-vWorld);
  if(dot(n,eye)<0.) n=-n;
  vec3 refl=reflect(-eye,n);
  float f=1.-sat(dot(n,eye));
  float rim=f*f*f;
  float type=floor(vData.a+.5);
  bool caliper=type>=32.;
  if(caliper) type-=32.;
  bool day=uTheme==1. || uTheme==3.;
  bool deck=type==22.;
  bool doors=type==23.;
  if(deck || doors) type=1.;
  if(type==24. || type==25.) {
    if(uStudio>.5 || uDriverView>1.5) discard;
    type=type==25.?2.:0.;
  }
  if(type==26. && uDriverView>1.5) discard;
  float opacity=1.;
  vec3 c=vData.rgb;
  if(type==27.) {
    type=uReverse>.5?6.:5.;
    if(uReverse>.5) c=vec3(1.54,1.79,2.03);
  }
  if (type==28.) {
    // The low-power core stays visible with the optional ground lights off.
    float flux=1.+.09*sin(5.*uWeatherTime-6.*vLocal.z)+.42*uThrust;
    c*=mix(uGlow,vec3(.77,.95,1.),.23*uThrust)*flux*(1.-.975*uBlackout);
  } else if (type>=5.9 && type<8.5) {
    if (type==7.) {
      if(uModel==0. && vUV.x>2.) c=ringLamp(vUV-3.);
      else {
        // Blend the narrow red and ruby ridges together at race distance.
        float tiny=smoothstep(.003,.021,length(fwidth(vLocal)));
        c=mix(c,vec3(1.43,.118,.083),.39*tiny);
      }
      c *= .84+.7*uBrake;
    }
    if (type==8.) c*=day?1.+.3*uLocalLight.w:1.3;
    c*=1.-.975*uBlackout;
  } else if(type==9. || type==10.) {
    c=plate(type)*.87;
  } else {
    float sky=sat(.36+n.y*.58);
    float edge=sat(abs(n.x)*.44+n.y*.4);
    vec3 lightL=normalize(vec3(-.74,.61,-.34));
    vec3 lightR=normalize(vec3(.76,.43,.31));
    float l=sat(dot(n,lightL)), r=sat(dot(n,lightR));
    float incident=day?sunVisibility(vWorld)*(1.-uLocalLight.w):0.;
    float range=1.-smoothstep(32.,63.,distance(cameraPosition,vWorld));
    float sunlight=sat(dot(n,uSceneSun))*incident;
    bool pane=type==16. || type==17. || type==30.;
    bool glossy=pane || type==19. || type==29. || type==2.;
    float wet=(uTheme==0. && uStudio<.5) ? 1.-uLocalLight.w : 0.;
    float beads=0.;
    float glitter=0.;
    if(type==1.) {
      vec4 flakes=texture2D(uNoise,(vLocal.xz+vec2(vLocal.y*1.09,vLocal.y*.41))*.74);
      glitter=(flakes.a-.5)*.026;
      // Broad, nearly imperceptible undulations in the clear coat keep a
      // strip reflection continuous as it moves over the pressed roof.
      refl=normalize(refl+.007*(flakes.rgb-.5)*range);
    }
    if(wet>0. && (pane || type==1.)) {
      // Fixed in body coordinates, with mip filtering on distant cars.
      // The water catches tiny glints and breaks up the reflected strips.
      vec4 drops=texture2D(uNoise,(vLocal.xz+vLocal.y*vec2(.53,.81))*.124);
      beads=wet*smoothstep(.721,.972,drops.b);
      refl=normalize(refl+(drops.gba-.5)*(.006+.12*beads));
    }
    float rough=glossy?.095:type==1.?.157-.092*wet:type==5.?.24:type==11.?.3:.51;
    vec3 envLight=env(refl,rough);
    vec3 direct=mix(vec3(.32,.36,.53),vec3(.63,.68,.81),sky);
    direct+=mix(vec3(.18,.62,.87),uPrimary,.40)*l*.39;
    direct+=mix(vec3(.82,.22,.42),uSecondary,.38)*r*.4;
    if(uStudio<.5) {
      vec3 fill=day?mix(vec3(.491,.451,.487),vec3(.969,.88,.927),sky)
                   :mix(vec3(.325,.342,.408),vec3(.633,.699,.77),sky);
      direct=mix(direct,fill,day?.93:.8);
      if(type==1. && range>0. && uDanger<.5) {
        vec3 bounce=ambientLight(n);
        vec3 irradiance=day?vec3(.38,.349,.316)+.854*bounce:
                            vec3(.299,.31,.331)+.87*bounce+sky*vec3(.126,.137,.159);
        direct=mix(direct,irradiance,.529*range);
      }
    }
    direct+=vec3(.53,.312,.157)*sunlight;
    direct*=1.-uLocalLight.w*.157;
    if(uStudio<.5 && (type<6. || glossy || type==11.) && range>0.) {
      envLight+=passingLamps(n,refl,type==3.?.12:1.,range,direct)*1.74;
    }
    if(uDanger>.5) {
      float beam=auroraBeam(vWorld)*sat(dot(n.xz,-uHeadlights.zw));
      direct=direct*vec3(.23,.27,.32)*passAmbient+beam*vec3(.71,.81,.94);
    } else if(uPlayer<.5 && uStudio<.5 && uGhost<.5 && range>0.) {
      // Illuminate the back of the car ahead, including the far side of a
      // crest. Limit daylight spill and keep the beam off the player's trim.
      float lamp=auroraBeam(vWorld)*sat(dot(n.xz,-uHeadlights.zw));
      direct+=vec3(.34,.381,.43)*lamp*range*(day?.09+.91*uLocalLight.w:1.);
    }
    float gleam=pow(sat(dot(refl,uSceneSun)),165.)+.15*pow(sat(dot(refl,uSceneSun)),32.);
    envLight+=vec3(1.56,.97,.51)*incident*gleam;
    float height=dot(vWorld,uPlane.xyz)-uPlane.w;
    float ao=.38+.62*smoothstep(.035,.72,height);
    if(type==1.) {
      vec3 p=vLocal;
      c=uDecals>.5 ? livery(uPaint,p,dot(n,uPlane.xyz),deck,doors) : uPaint;
      vec3 base=pow(c,vec3(1.19))*direct*(.59+.19*edge);
      // Bright strip lights skim the clear coat. Roll off highlights on the
      // body before bloom so pale colours retain their pressed contours.
      vec3 coat;
      if(uStudio>.5) {
        coat=(.215+.49*rim)*envLight;
        coat+=vec3(.24,.56,.77)*pow(sat(dot(refl,lightL)),40.)*.46;
        coat+=vec3(1.,.29,.45)*pow(sat(dot(refl,lightR)),26.)*.315;
        coat+=vec3(.66,.73,.84)*pow(sat(refl.y),78.)*.32;
        coat+=vec3(.115,.16,.242)*pow(f,5.);
        coat+=vec3(.269,.024,.103)*pow(sat(dot(refl,normalize(vec3(.91,.23,-.3)))),13.);
        coat+=vec3(.247,.036,.093)*pow(sat(dot(n,normalize(vec3(-.28,.09,.93)))),6.);
      } else {
        // White pigment scatters a broad, neutral fill in shadow. Keep
        // coloured signs in the clear coat and the warm direct sun intact.
        if(uDanger<.5) {
          float value=dot(base,vec3(.26,.64,.1));
          float white=smoothstep(.62,.84,min(c.r,min(c.g,c.b)))*(1.-smoothstep(.45,.83,value));
          base=mix(base,vec3(1.143,1.113,1.072)*value,white*(day?.42:.83));
        }
        // A separate dielectric layer keeps the reflected skyline and
        // street fittings neutral over even the most saturated paint.
        float layer=.068+.729*rim+.052*wet;
        // Mix energy before returning to the scene's approximate gamma-2
        // working colours. A saturated lacquer keeps its hue in the sun.
        base+=c*envLight*(.115+.093*f);
        coat=sqrt(mix(base*base,envLight*envLight*1.71,layer))-base;
        // The low sun and the gap between street and buildings form a
        // narrow reflected ribbon across each curved wing. Suppress it
        // under cover and through an actual silhouette in the probe.
        vec3 ray=refl*uCityFrame;
        float horizon=exp(-sq((ray.y-.041)*10.9))*(1.-uLocalLight.w);
        vec3 sheen=max(vec3(0.),envLight-(day?.37:.106))*(.247+.05*f);
        coat+=sheen*(.69+.31*c)+envLight*horizon*.218;
        coat+=vec3(.066,.083,.119)*rim+beads*(.118+.103*envLight);
      }
      if(uDanger>.5) coat=mix(coat,(.31+.52*rim)*envLight,1.-.26*passAmbient);
      c=base+coat+glitter;
      float peak=max(c.r,max(c.g,c.b));
      float over=max(0.,peak-mix(.667,.58,uStudio));
      c*=1.-over*over/((mix(.486,.382,uStudio)+over)*max(peak,.001));
      float wing=uModel==0. ? .22 : uModel==1. ? .14 : uModel==5. ? .25 : 0.;
      c*=1.-wing*smoothstep(1.66,2.08,p.z)*smoothstep(.77,.89,p.y)*(1.-smoothstep(.94,1.07,p.y));
      bool bumper=!deck && vData.z<.001;
      if((deck || doors || bumper) && uModel!=8.) {
        float edge;
        if(bumper) {
          edge=vData.x;
        } else if(doors) {
          edge=jointCorner(vUV,.066);
        } else if(vUV.y<0.) {
          float radius=uModel==6. ? .064 : uModel==5. ? .037 : .016;
          edge=jointCorner(-vUV-vec2(0.,1.),radius);
        } else {
          // Continue the door seam over the shoulder up to the window.
          float door=min(jointCorner(vData.xy,.066),abs(p.x)-.707);
          edge=max(door,jointCorner(vec2(vUV.x-vUV.y,vData.z),.024));
        }
        float aa=max(.0005,fwidth(edge)*.63);
        float seam=(1.-smoothstep(.00045,aa+.0024,abs(edge)))*min(1.,.0038/aa);
        float bevel=(1.-smoothstep(.0003,aa+.0016,abs(edge-.0037)))*min(1.,.0017/aa);
        float strength=bumper?vData.y:1.;
        c=c*(1.-.88*seam*strength)+(.04+.15*coat)*bevel*strength;
      }
      float damage=p.x<0.?uDamage.x:uDamage.y;
      float outerEdge=uModel==8.?.397:.77;
      if(damage>0. && abs(p.x)>outerEdge && p.y<.75) {
        // Long scrapes on the door continue around the rear corner. Break the
        // paint back to a dark primer with thin exposed metal at the cut.
        float along=p.z+smoothstep(2.1,2.34,p.z)*(1.-abs(p.x));
        float y=p.y+.026*along+.006*sin(along*7.+sign(p.x))-(uModel==8.?.6:.493);
        vec4 chips=texture2D(uNoise,vec2(along*.042,y*.465));
        vec4 fleck=texture2D(uNoise,vec2(along*.014,y*.293));
        float depth=sat((chips.a*.46+fleck.b*.54)*1.53-.32);
        float y1=abs(y+.018);
        float y2=abs(y-.036+.047*along)+.083*smoothstep(.16,.89,abs(along+.19));
        float y3=abs(y+.091-.024*along)+.066*smoothstep(.23,.95,abs(along-.37));
        float gouge=min(y1,min(y2,y3));
        float aa=max(.001,fwidth(y));
        float width=.003+damage*.006+chips.g*.006;
        float cut=1.-smoothstep(width-aa,width+aa,gouge);
        float steel=(1.-smoothstep(-aa,.004+aa,gouge))*sat(chips.b+.31);
        float edge=smoothstep(outerEdge,outerEdge+.14,abs(p.x))*(1.-smoothstep(.09,.14,abs(y)));
        float scuff=smoothstep(.19,.68,depth-gouge*6.);
        float wear=sat(scuff*(.54+.46*damage)+cut*depth);
        vec3 scratch=mix(vec3(.071,.063,.086),vec3(.94,1.,1.09)+envLight*.36,sat(steel+.48*step(.84,depth)));
        c=mix(c,scratch,edge*wear*(.69+.31*damage));
      }
      ao=.34+.66*smoothstep(.08,.76,p.y);
    } else if(type==31.) {
      // The VX intake plenum is visible through its own glazed hatch.
      c=c*(.51+.58*direct)+envLight*(.117+.24*rim);
    } else if(type==29.) {
      c=vec3(.125,.139,.15)+envLight*1.24;
    } else if(type==19.) {
      bool shield=uModel==8. && vLocal.y>.855 && abs(vLocal.x)<.241 && vLocal.z<-.732;
      c=c*.23+envLight*(.379+.23*rim)+.009;
      opacity=shield?.626+.197*rim:.112+.193*rim;
    } else if(type==2.) {
      c=c*.24+envLight*(.167+.323*rim)+.011*sky;
    } else if(pane) {
      float seal=glassBorder(vUV);
      float tint=type==30.?.129:type==17.?.407:.363;
      c=vec3(.012,.025,.031)+envLight*(.425+.383*rim);
      if(uStudio<.5 && type!=30.) {
        float grazing=f*f*(1.42-.42*f);
        tint+=.206+.059*wet+.086*grazing;
        c=vec3(.01,.022,.027)+envLight*(.407+.54*grazing)+beads*.186;
      }
      c*=1.-.74*seal;
      opacity=min(.994,tint+.19*rim+.286*seal);
      if(dot(vNormal,eye)<0. && type!=30.) {
        // The far pane is seen from inside the cabin.
        c=vec3(.011,.034,.035)+.024*min(envLight,vec3(.63));
        opacity=.32+.25*seal;
      }
      // Looking back through one pane must leave the chase car visible.
      if(uDriverView>.5) opacity=.12+.68*seal;
      if(type==17.) {
        // Pixel coverage prevents sub-pixel heater wires from sparkling.
        float row=11.*vUV.x;
        float width=max(fwidth(row),.023);
        float wire=(1.-smoothstep(0.,width,abs(fract(row)-.5)))*min(1.,.042/width);
        c=mix(c,vec3(.285,.145,.182),.45*wire);
        vec2 edge=min(vUV,1.-vUV);
        c*=.68+.32*smoothstep(.0,.057,min(edge.x,edge.y));
      }
    } else if(type==12. || type==13. || type==20. || type==21.) {
      c=honeycomb(type,c,envLight);
    } else if(type==18.) {
      // Filter the GT's diagonal slots and the staggered rows of holes
      // on the other rotors as the wheel recedes.
      float slot=float(uModel==2.);
      float turns=vUV.x*mix(24.,12.,slot);
      float row=vUV.y*mix(3.,1.,slot);
      float phase=turns+mix(floor(row)*.19,.42*row,slot);
      float aspect=mix(1.9,1.,slot);
      vec2 delta=abs(fract(vec2(phase,row))-.5);
      float d=length(vec2(aspect*delta.x,max(0.,delta.y-.34*slot)));
      float aa=max(.005,.5*max(aspect*fwidth(turns),fwidth(row)));
      float bore=mix(.145,.034,slot);
      float cut=(1.-smoothstep(bore-aa,bore+aa,d))*(1.-smoothstep(.16,.55,aa));
      c=brakeDisc(c,envLight,sky)*(1.-.89*cut);
    } else if(type==3. || type==14. || type==15.) {
      c=c*(.49+.364*sky)+envLight*(.028+.071*rim);
      if(type!=3.) c=tyre(c,type,sky)+vec3(.029,.026,.021)*(.37+.63*ao);
    } else if(type==26.) {
      float grain=texture2D(uNoise,vec2(vLocal.x+vLocal.z,vLocal.y-.37*vLocal.x)*1.33).b;
      c=c*direct*(.903+.173*grain)+envLight*(.126+.204*rim);
    } else if(type==4.) {
      c=c*(.403+.365*twill(vLocal)+.33*sky)+envLight*(.175+.249*rim);
    } else if(type==5. || type==11.) {
      // Keep the diamond-cut bevel brighter than the recessed spoke face.
      vec3 metal=type==11. ? uWheels*c : c;
      float polish=type==11.?.49*smoothstep(1.,1.28,vData.x):.063;
      if(type==11. && uModel==8.) metal*=vec3(.718,.653,.734);
      if(caliper) {
        // Painted castings sit behind the spokes in the shadow of the rim.
        c=min(metal,vec3(1.))*(.26+.24*sky+.31*direct)+.12*envLight;
      } else {
        float spec=type==11.?1.32:1.71;
        c=(metal+polish)*(.196+.32*sky+min(envLight*spec,vec3(2.57)))+rim*.14;
      }
    } else c*=.42+.35*sky;
    if((caliper || type==11. || type==14. || type==15. || type==18.) && uWheelPhase.z>0.) {
      // The wheel arch shades the rising tread, even as the wheel spins.
      c*=1.-.49*smoothstep(.29,1.,height/uWheelPhase.z-1.);
    }
    if((type==1. || type==2. || type==4. || type==5.) && abs(vLocal.z)>1.) {
      // Spill from the fitted lamp onto its own surround. Keep the mask in
      // body coordinates through banking, braking and suspension movement.
      bool rear=vLocal.z>0.;
      vec3 d=vec3(abs(vLocal.x),vLocal.yz)-(rear?uRearLamp:uFrontLamp);
      d*=vec3(4.38,6.69,5.24);
      vec3 glow=rear?vec3(.24,.009,.014)*(.53+uBrake):vec3(.13,.174,.213);
      c+=glow*exp(-dot(d,d))*(1.-uBlackout)*(day?.37+.63*uLocalLight.w:1.);
    }
    c*=mix(1.,ao, type==1. ? .88 : .45);
  }
  if(uExhaust.w!=0. && type<6.){
    // A hot rim around the actual tips, falling off across the diffuser.
    // The exhaust bank is in body coordinates, so it follows suspension.
    vec3 delta=(vec3(abs(vLocal.x),vLocal.yz)-uExhaust.xyz)*vec3(3.54,4.45,3.19);
    float rimLight=exp(-dot(delta,delta))*(.36+.41*f+.47*float(type==5.));
    vec3 flame=uExhaust.w>0.?mix(vec3(.078,.52,1.15),uBoostTint,.58):vec3(1.5,.37,.059);
    c+=flame*rimLight*abs(uExhaust.w)*(uModel==8.?.61:1.);
  }
  if(dot(uBarrier,vec3(1.))>.005 && (type==1. || type==2. || type==4. || type==5. || type==16. || type==17. || type==30.)){
    // Sweep from bonnet to tail across actual panel edges. A second narrow
    // return follows the leading white line. Do not recolour lamps or decals.
    float path=vLocal.z-.54*vLocal.y+.39*abs(vLocal.x);
    float gap=path-uSweep;
    float arc=exp(-sq(9.*gap))+.46*exp(-sq(19.*(gap+.30)));
    float front=arc+.29*exp(-sq(2.7*gap));
    float field=.68+.32*cos(5.9*path-uWeatherTime*11.);
    vec3 neon=mix(uBoostTint,uBoostTint*uBoostTint,.57*smoothstep(.1,2.6,path));
    float strength=uPlayer>.5?mix(.32,1.,smoothstep(1.1,2.5,distance(cameraPosition,vWorld))):1.;
    float pressure=mix(uBarrier.x,uBarrier.y,smoothstep(-2.75,.4,vLocal.z));
    pressure=mix(pressure,uBarrier.z,smoothstep(.4,4.2,vLocal.z));
    float contact=smoothstep(-2.38,-.52,vLocal.z);
    c+=pressure*strength*(neon*(.051+(.24+.31*contact)*rim+.10*f)*field
                 +(.19+uBoostTint*.87)*front*(.32+.73*f));
  }
  if (uGhost>0.) {
    c=mix(c,vec3(.16,.91,1.6),.37+.45*rim);
  }
  if(uDanger>.5 && type!=1. && type!=28. && (type<6. || type>8.)) {
    c*=.36*passAmbient+.39*auroraBeam(vWorld);
  }
  // Bodywork stays sharp in the on-board views and in both chase shots.
  if(uPlayer>.5 && opacity==1.) opacity=.5;
  gl_FragColor=vec4(fogged(c,vWorld),uGhost>0. ? .28+rim*.42:opacity);
}
`,Ye=`varying vec3 vDirection;

// Projection onto two cloud decks. The horizon flattening keeps texture
// gradients finite even in a rear-view mirror or a reflection from below.
vec2 cloudUV(vec3 d,float height) {
  return d.xz/(max(.0,d.y)+height);
}
float cloudField(vec2 p) {
  mat2 turn=mat2(.77,.64,-.64,.77);
  float a=texture2D(uNoise,p).r;
  float b=texture2D(uNoise,turn*p*2.19+vec2(.17,.34)).r;
  float c=texture2D(uNoise,p*5.41+vec2(.6,.12)).r;
  return .59*a+.28*b+.13*c;
}

// The red and green channels store two different upper hemispheres.
// Align both solar peaks with the light vector, with horizon and pole fixed.
uniform sampler2D uClouds;
vec3 cloudDome(vec2 uv) {
  // Use wrapped longitude differentials so the edge of the panorama
  // doesn't sample a blurred mip level in reflections.
  vec2 dx=dFdx(uv),dy=dFdy(uv);
  dx.x-=floor(dx.x+.5);
  dy.x-=floor(dy.x+.5);
  return textureGrad(uClouds,uv,dx,dy).rgb;
}

vec3 morningClouds(vec3 d,vec3 horizon,float bay,vec2 drift) {
  vec2 sun=normalize(uSun.xz);
  float heading=atan(d.z*sun.x-d.x*sun.y,dot(d.xz,sun)+.000001)/(2.*PI);
  float altitude=asin(clamp(d.y,0.,1.))*(2./PI);
  float flatten=smoothstep(.1,1.,altitude);
  vec2 pitch=altitude*mix(vec2(.0705,.135)/asin(uSun.y),vec2(1.),flatten);
  vec3 high=cloudDome(vec2(.6011+heading,pitch.x));
  float low=cloudDome(vec2(.7009+heading,pitch.y)).g;
  float light=mix(high.r,low,mix(.67,.49,bay));
  float facing=sat(dot(d,uSun));
  float forward=sq(sq(facing));
  float rise=smoothstep(.02,.51,d.y);
  float sunset=exp(-sq((d.y-.09)*6.7));
  float distanceToSun=length(d-uSun);
  // An amber break low in the harbour clouds and soft peach-grey
  // scattering above the elevated roadway.
  vec3 deep=mix(vec3(.431,.432,.577),vec3(.157,.136,.19),bay);
  vec3 bright=mix(vec3(.973,.807,.832),vec3(.872,.537,.442),bay);
  float value=smoothstep(.367,.782,light);
  float bank=exp(-sq((d.y-.26)*5.))*bay;
  value*=1.-bank*.216;
  vec3 cloud=mix(deep,bright,value);
  cloud+=mix(vec3(.061,.049,.057),vec3(.044,.052,.073),bay)*forward;
  cloud+=mix(vec3(.073,.078,.072),vec3(.191,.086,.019),bay)*sunset*forward;
  cloud+=(high.b-.5)*vec3(.167,-.071,-.305);
  cloud+=vec3(.178,.167,.142)*(low-high.r);
  // A slowly moving translucent high layer avoids drifting the fixed sun
  // out of the sea's specular path or moving tower shadows while racing.
  vec2 wisps=cloudUV(d,.167)*vec2(.086,.237)+drift;
  float cirrus=texture2D(uNoise,wisps).r;
  cloud=mix(cloud,uSky,rise*(.12+.43*cirrus));
  // A thin layer of warm aerial perspective remains below the cloud base,
  // including on the side of the bay away from the setting sun.
  cloud=mix(horizon,cloud,smoothstep(.0,.051+.164*bay*(1.-.66*forward),d.y));
  cloud+=vec3(.189,.094,.038)*bay*sunset*pow(facing,9.);
  float radius=mix(.012,.013,bay);
  float disc=1.-smoothstep(radius-.0011,radius+.0011,distanceToSun);
  vec3 core=mix(vec3(1.,.831,.669),vec3(1.,.649,.29),bay);
  cloud+=core*(disc*1.33+.38*exp(-distanceToSun*19.));
  return cloud;
}

// Fold the luminous curtains around the horizon in world space. Keeping the
// horizontal direction as a vector avoids a seam at the back of the sky.
vec3 northernLights(vec3 ray) {
  vec2 bearing=ray.xz/max(.001,length(ray.xz));
  float t=uWeatherTime*.033;
  vec2 uv=bearing*.29+vec2(.018*t,.12);
  vec2 field=texture2D(uNoise,uv).rg-.5;
  float fold=.084*sin(dot(bearing,vec2(4.,2.9))+t+.91*field.x)
            +.026*sin(dot(bearing,vec2(-12.,7.))-.6*t)+.19*field.x;
  float h=ray.y-(.245+fold);
  vec2 arc=bearing+vec2(.026,-.048)*h;
  float fine=texture2D(uNoise,arc*2.52+vec2(t*.052,0.)).r;
  float rays=texture2D(uNoise,arc*.83+vec2(-t*.017,.32)).g;
  float light=.34+.57*fine+1.08*smoothstep(.37,.86,rays);
  float fade=.36+.64*smoothstep(-.98,.95,sin(7.*bearing.x+2.*bearing.y+.45*t));
  float base=smoothstep(-.041,.017,h)*exp(-max(0.,h)*10.6);
  float core=exp(-abs(h+.001)*45.);
  vec3 tint=mix(vec3(.177,.808,.375),vec3(.058,.338,.36),smoothstep(.015,.18,h));
  vec3 glow=tint*(.61*base+.154*core)*light*fade;
  float upper=h-.11+.077*sin(dot(bearing,vec2(5.2,-1.8))-t*.37);
  float behind=smoothstep(-.069,.017,upper)*exp(-max(0.,upper)*8.1);
  float shafts=texture2D(uNoise,arc*1.662+vec2(.15,t*.018)).g;
  glow+=mix(vec3(.045,.35,.224),vec3(.125,.103,.297),smoothstep(.01,.19,upper))*behind*(.16+1.14*shafts);
  return glow*smoothstep(.044,.15,ray.y)*(1.-smoothstep(.62,.95,ray.y));
}

// The far side of a wall ride looks *down*. Project the distant street
// grid onto the ground, never onto the screen. Keep traffic small enough
// to read as depth, with no directional marks resembling route arrows.
vec3 lowerCity(vec3 ray,vec3 sky) {
  vec2 p=(cameraPosition.xz+ray.xz*(158./max(.09,-ray.y)))*.031;
  p=mat2(.94,.342,-.342,.94)*p;
  vec2 px=clamp(fwidth(p),vec2(.0005),vec2(.15));
  vec2 cell=fract(p)-.5;
  vec2 road=.5-abs(cell);
  vec2 avenue=1.-smoothstep(.006-px,.014+px,road);
  float seed=hash21(floor(p));
  vec2 grid=abs(fract(p*4.)-.5);
  vec2 roof=1.-smoothstep(.36-px*2.,.41+px*2.,grid);
  vec3 block=vec3(.034,.047,.095)+vec3(.026,.027,.065)*seed;
  block+=vec3(.025,.018,.061)*roof.x*roof.y*hash21(floor(p*4.));
  vec3 tint=mix(vec3(.17,.61,.96),vec3(1.,.39,.43),step(.68,seed));
  block+=tint*(.21*avenue.x+.11*avenue.y);
  block+=vec3(.24,.16,.51)*exp(-26.*min(road.x,road.y))*.26;
  vec2 dash=fract(p.yx*6.+floor(p)*.397+sign(cell)*uWeatherTime*1.3);
  float car=dot(avenue,1.-smoothstep(vec2(.02),vec2(.22),abs(dash-.5)));
  block+=vec3(1.14,.83,.61)*car*.78*(1.-smoothstep(.009,.042,max(px.x,px.y)));
  return mix(sky,block,smoothstep(.05,.36,-ray.y)*smoothstep(.0,.24,uGravity.y+1.));
}

void main() {
  vec3 d=normalize(vDirection*uCityFrame);
  float v=max(.0,d.y);
  float bay=float(uTheme==1.);
  vec3 horizon=horizonLight(d);
  if(d.y<0.) {
    vec3 ground=mix(horizon,uSky*.44,smoothstep(.0,.38,-d.y));
    if(uGravity.y>-.999) {
      if(uTheme!=1. && uTheme!=3.) ground=lowerCity(d,ground);
      else {
        // The mirrors can see past the finite sea and cloud meshes. Fade
        // into the same bay or dawn colours instead of the night traffic.
        vec3 below=mix(vec3(.58,.566,.67),vec3(.073,.134,.228),bay);
        float glint=pow(sat(dot(reflect(d,vec3(0.,1.,0.)),uSun)),54.);
        below+=vec3(.81,.42,.19)*glint*bay;
        ground=mix(ground,below,smoothstep(.015,.26,-d.y)*smoothstep(.0,.24,uGravity.y+1.));
      }
    }
    if(uDanger>.5) ground*=passAmbient;
    gl_FragColor=vec4(ground,1.);
    return;
  }
  float sun=sat(dot(uSun,d));
  float glow=pow(sun,10.);
  if(uDanger>.5) {
    // A torn low cloud layer masks the moon and the bright lower curtains.
    // The dark horizon is the same colour as the fog beyond the last pole.
    vec2 drift=vec2(-.0028,.0009)*uWeatherTime;
    float cloud=cloudField(cloudUV(d,.13)*vec2(.117,.163)+drift);
    float cover=smoothstep(.29,.66,cloud+.075*uStorm);
    vec3 sky=mix(horizon,uSky,1.-exp(-v*6.5));
    sky+=vec3(.026,.038,.052)*cover*smoothstep(.01,.34,v);
    sky+=northernLights(d)*(.24-.16*cover)*(1.-.29*uStorm);
    sky+=vec3(.022,.031,.056)*glow*(1.-.73*cover);
    gl_FragColor=vec4(sky*passAmbient,1.);
    return;
  }
  vec2 wind=vec2(.00036,.00015)*uWeatherTime;
  if(uTheme==1. || uTheme==3.) {
    gl_FragColor=vec4(morningClouds(d,horizon,bay,wind),1.);
    return;
  }
  bool pass=uTheme==4.;
  vec3 light=vec3(.64,.792,1.);
  vec3 color=mix(horizon,uSky,1.-exp(-v*(pass?7.6:5.1)))+light*glow*.046;
  vec2 p=cloudUV(d,.125)*vec2(.157,.225)+wind+vec2(.123,.203);
  float field=cloudField(p);
  float cover=smoothstep(uTheme==0.?.37:.46,.631,field)*smoothstep(.011,.14,v);
  if(pass) cover*=.23*(1.-smoothstep(.077,.26,v));
  vec3 cloud=mix(horizon,uSky*.95,smoothstep(.03,.41,v));
  cloud+=light*(.064+glow*.133)*sat(1.31-1.09*field);
  color=mix(color,cloud,cover);
  float gap=1.-cover*.91;
  if(pass) color+=northernLights(d)*gap;
  // Project onto a smooth azimuthal chart and attenuate the faint stars
  // before they fall below one pixel in the mirrors.
  vec2 sky=d.xz/(.62+d.y)*254.;
  float star=hash21(floor(sky));
  float footprint=max(.002,max(fwidth(sky.x),fwidth(sky.y)));
  float point=1.-smoothstep(.026,.27+min(.25,footprint*.31),length(fract(sky)-.5));
  float scatter=pass?smoothstep(.977,.999,star)*smoothstep(.079,.38,v)
                    :smoothstep(.997,.9997,star)*smoothstep(.23,.65,v);
  color+=point*scatter*.66*gap*(1.-smoothstep(.51,1.75,footprint));
  float angle=length(d-uSun);
  float radius=pass?.015:.012;
  float core=1.-smoothstep(radius-.0013,radius+.0013,angle);
  vec2 disc=(d.xy-uSun.xy)/radius;
  float maria=smoothstep(.304,.65,texture2D(uNoise,.31*disc).r);
  color+=(vec3(.84,.916,1.)*core*(.64+.32*maria)+light*.101*exp(-angle*16.))*gap;
  color+=light*exp(-max(0.,angle-radius)*55.)*.152*gap;
  gl_FragColor=vec4(color,1.);
}
`,Qe=Ve+`
`+Xe,Ze=Je+`
`+Ke,S=t=>new k(t).convertLinearToSRGB(),s=t=>new W(t),$e=["#56576b","#c9d1db","#bd8853","#272737"];function et(t=Be()){const e=s(new y(0,1,0,0));return{uTime:s(0),uWeatherTime:s(0),uStudio:s(1),uTheme:s(0),uReflection:s(0),uTunnel:s(0),uMouth:s(new y),uReduced:s(0),uCityFrame:s(new be),uCityShift:s(new x),uGravity:s(new x(0,-1,0)),uDreamRoad:s(new y),uDreamRoof:s(0),uBlackout:s(0),uDanger:s(0),uPowerSeed:s(0),uVoltage:s(null),uStorm:s(0),uIcePatch:s(new x),uLampColor:s(new k),uHeadlights:s(new y),uBeamMount:s(new x),uBeamPlane:e,uGlassCity:s(null),uCurb:s(null),uPlane:e,uSky:s(new k),uHorizon:s(new k),uFog:s(new k),uPrimary:s(new k),uSecondary:s(new k),uSun:s(new x),uSceneSun:s(new x),uNoise:s(t)}}class ct{constructor(e,n){this.textures=e,this.source=n,this.uniforms={...et(n?.uniforms.uNoise.value),...this.sunlight.uniforms},this.sky=new P(new ve(1,32,16),new B({uniforms:{...this.uniforms,uClouds:s(e.clouds)},side:ye,depthWrite:!1,vertexShader:`varying vec3 vDirection;
        void main(){
          vDirection=position;
          gl_Position=(projectionMatrix*vec4(mat3(viewMatrix)*position,1.)).xyww;
        }`,fragmentShader:ae+Ye})),this.strips=n?.strips??Ge(),this.strips.wrapS=F,this.carLights={uCity:s(this.capture.texture),uSoftbox:s(this.strips)},this.sky.frustumCulled=!1,this.sky.renderOrder=4,this.scene.add(this.sky,this.city,this.road,this.fleet,this.fx),this.setWeather(0,!0)}scene=new G;horizon=new G;backdrop;backdropWater;city=new D;road=new D;fleet=new D;fx=new D;sunlight=new Oe;uniforms;water={uSea:s(null),uSeaVP:s(new R),uSeaActive:s(0),uFoam:s(null),uFoamBounds:s(new y)};lens={drops:0,riftGlow:0,travel:0,mist:0,exposure:1,cockpit:!1,rainAxis:new _,wipers:new x,glassToClip:new R,pane:null,glass:new y,spindles:[new y,new y]};sky;strips;capture=new K(256,{type:ge,generateMipmaps:!0,minFilter:E});probe=new Y(.3,1600,this.capture);probes=[this.capture];lighting;carLights;theme=0;setBackdrop(e,n){this.backdrop!==e&&(this.backdrop&&this.city.add(this.backdrop),this.backdropWater&&this.road.add(this.backdropWater),this.backdrop=e,this.backdropWater=e?n:void 0,e?(this.horizon.add(this.sky,e),n&&e.add(n)):this.scene.add(this.sky))}render(e,n){if(!this.backdrop)return e.render(this.scene,n);const o=e.autoClear,i=this.backdropWater,r=i?.visible;i&&!this.road.visible&&(i.visible=!1);try{e.render(this.horizon,n),e.clearDepth(),e.autoClear=!1,e.render(this.scene,n)}finally{e.autoClear=o,i&&(i.visible=!!r)}}setWeather(e,n=!1,o=!1){const i=ke[e],r=o&&!n&&i.id==="aurora";this.theme=e;const a=this.uniforms;a.uTheme.value=e,a.uStudio.value=n?1:0,a.uTunnel.value=0,a.uMouth.value.set(0,0,0,0),a.uWeatherTime.value=0,a.uCityFrame.value.identity(),a.uCityShift.value.set(0,0,0),a.uGravity.value.set(0,-1,0),a.uDreamRoad.value.set(0,0,0,0),a.uDreamRoof.value=a.uBlackout.value=0,a.uDanger.value=Number(r),a.uPowerSeed.value=a.uStorm.value=0,a.uIcePatch.value.set(0,0,0),this.lens.rainAxis.set(0,0),a.uHeadlights.value.set(0,0,0,0),a.uBeamMount.value.fromArray(V[0].front),a.uLampColor.value=S(Fe[e].color),a.uPlane.value.set(0,1,0,0),a.uSky.value=S(r?"#020719":n?"#090e34":i.sky),a.uHorizon.value=S(r?"#102137":n?"#634480":i.horizon),a.uFog.value=S(r?"#0a182a":n?"#413565":i.fog),a.uPrimary.value=S(i.accent),a.uSecondary.value=S(i.secondary),He(e,a.uSun.value),a.uSceneSun.value.copy(a.uSun.value)}captureCity(e,n){for(const d of this.probes.splice(1))d.dispose();e.extensions.has("EXT_color_buffer_float")||(this.capture.texture.type=xe);const o=n?.track;this.lighting=n;const i=n?.layout.sources??[0],{uTunnel:r,uGlassCity:a}=this.uniforms,c=r.value,f=[this.road.visible,this.fleet.visible,this.fx.visible];this.road.visible=this.fleet.visible=this.fx.visible=!1,a.value=null;try{for(const d of i){const h=o?.at(d);r.value=Number(o?.inTunnel(d)??!1);let m=this.probe;if(d!==0){const v=new K(n?.low?64:96,{type:this.capture.texture.type,generateMipmaps:!0,minFilter:E});this.probes.push(v),m=new Y(.3,r.value?180:650,v)}h?m.position.set(h.x,h.y+1,h.z):m.position.set(0,1,0),m.update(e,this.scene)}}finally{a.value=this.capture.texture,r.value=c,this.road.visible=f[0],this.fleet.visible=f[1],this.fx.visible=f[2]}}clearLighting(){this.water.uSea.value=null,this.water.uSeaActive.value=0,this.water.uFoam.value?.dispose(),this.water.uFoam.value=null,this.sunlight.clear(),this.lighting=void 0;for(const e of this.probes.splice(1))e.dispose()}free(){if(this.clearLighting(),this.capture.dispose(),this.sky.geometry.dispose(),this.sky.material.dispose(),!this.source){this.strips.dispose(),this.uniforms.uNoise.value.dispose();for(const e of Object.values(this.textures))e.dispose()}}}function tt(t,e,n={}){return new B({vertexShader:Qe,fragmentShader:ae+We+e,side:H,uniforms:{...t.uniforms,...n}})}const L=new we,M=new x,b=new x;class ht{constructor(e,n,o,i,r=new De){this.world=e,this.model=n,this.boost=r;const a=i==="ghost";this.hovering=Se(n);const{exhaustX:c,exhaustY:f,exhaustZ:d}=V[n];this.exhaust=new y(c,f,d,0);const h=Q[n],m=I(n);if(this.air=Me(n),this.wind=new y(this.air.length,this.air.width,0,0),this.paintJob=o??Te(te[n]),this.material=tt(e,Ze,{uDesign:s(qe(n)),uModel:s(n),uBrake:s(0),uReverse:s(0),uGhost:s(a?1:0),uPlayer:s(+(i==="player")),uBodyFade:s(1),uBlackout:s(0),uDriverView:s(0),uWheelPhase:s(new y(1,0,h.radius,h.radius-h.hubHeight)),uDamage:s(new _),uDecals:s(0),uPaint:s(new k),uWheels:s(new k),uFrontLamp:s(new x().fromArray(V[n].front)),uRearLamp:s(new x().fromArray(V[n].rear)),uGlow:s(new k),uThrust:s(0),uBoostTint:s(this.boostTint),uBarrier:s(this.boost.barrier),uExhaust:s(this.exhaust),uSweep:s(this.boost.front),uSoftbox:e.carLights.uSoftbox,uCity:s(e.carLights.uCity.value),uCityNext:s(e.carLights.uCity.value),uLocalLight:s(this.blend),uFixtures:s(this.lamps),uPlane:s(new y(0,1,0,0))}),this.material.defines.CAR=1,i==="dreamRival"&&(this.flatPose=new R,this.material.defines.DREAM_RIVAL=1,this.material.uniforms.uToRoad=s(new R)),this.setPaint(this.paintJob),a&&(this.material.transparent=!0,this.material.depthWrite=!1,this.material.forceSinglePass=!0),this.body=new P(m.body,this.material),this.glazing=new B({vertexShader:this.material.vertexShader,fragmentShader:this.material.fragmentShader,defines:this.material.defines,uniforms:this.material.uniforms,side:H,transparent:!0,depthWrite:!a,forceSinglePass:!0}),this.glass=new P(m.glass,this.glazing),this.frame.add(this.body,this.glass),this.root.add(this.frame),m.wheel)for(const v of[h.frontAxle,h.rearAxle])for(const u of[-1,1]){const l=new P(v>0&&m.rearWheel?m.rearWheel:m.wheel,this.material);l.position.set(u*h.trackHalf,h.hubHeight,v),l.scale.x=u,l.rotation.order="YXZ",this.wheels.push(l),this.root.add(l)}e.fleet.add(this.root)}root=new D;frame=new D;wheels=[];paintJob;material;glazing;glass;distant=!1;hovering;air;wind;exhaust;leftJet=new y;rightJet=new y;blend=new y;lamps=Array.from({length:4},()=>new y);flatPose;body;setDriverView(e,n){const o=this.material.uniforms.uDriverView,i=e&&n;o.value===2!==i&&(this.body.geometry=i?Z(this.model):I(this.model,this.distant).body),o.value=e?n?2:1:0,this.glazing.depthWrite=!(e&&n)&&this.material.depthWrite}selectDetail(e,n){const o=n*(this.distant?.92:1.08),i=this.root.position.distanceToSquared(e)>o*o;if(i===this.distant)return;this.distant=i;const r=I(this.model,i);if(this.body.geometry=this.material.uniforms.uDriverView.value===2?Z(this.model):r.body,this.glass.geometry=r.glass,r.wheel)for(const a of this.wheels)a.geometry=a.position.z>0&&r.rearWheel?r.rearWheel:r.wheel}setPaint(e){this.paintJob=e;const n=this.material.uniforms;n.uPaint.value=S(ze[e.paint].hex),n.uBoostTint.value=this.boostTint,n.uWheels.value=S($e[e.wheels]),n.uGlow.value=S(e.glow?Le[e.glow].hex:"#185c78"),n.uDecals.value=e.decals}get boostTint(){return Pe[this.paintJob.paint]}get visibility(){return this.material.uniforms.uBodyFade.value}get footprint(){return this.flatPose??this.root.matrixWorld}update(e,n=0,o=1){if(this.exhaust.w=this.boost.light,this.wind.z=Ce(e.slip),this.wind.w=this.boost.light,this.material.uniforms.uSweep.value=this.boost.front,this.root.position.set(e.x,e.y+.003,e.z),this.root.rotation.set(e.pitch,-e.yaw,0,"YXZ"),this.root.visible&&this.world.lighting){const d=this.material.uniforms,h=this.world.lighting.sample(e.s,this.lamps,this.blend);d.uCity.value=this.world.probes[h.x].texture,d.uCityNext.value=this.world.probes[h.y].texture;const m=Math.sin(e.pitch),v=-Math.sin(e.yaw)*m,u=Math.cos(e.pitch),l=Math.cos(e.yaw)*m;d.uPlane.value.set(v,u,l,v*e.x+u*e.y+l*e.z)}this.hovering?(_e(this.frame,n,!!this.world.uniforms.uReduced.value,e),this.material.uniforms.uThrust.value=e.powered?1:.31*e.throttle):(this.frame.rotation.z=.041*Math.tanh(e.lean/.053),this.frame.rotation.x=.6*e.suspension),this.boost.light&&($(this.leftJet,b,this.frame,this.exhaust,e,-1),$(this.rightJet,b,this.frame,this.exhaust,e,1)),this.material.uniforms.uBrake.value=e.brake,this.material.uniforms.uReverse.value=+(e.speed<-.4),this.material.uniforms.uBlackout.value=+(e.rescueRemaining>0);const{radius:i,tireRadius:r}=Q[this.model],a=i?e.spin*(r/i):0,c=this.material.uniforms.uWheelPhase.value;c.x=Math.cos(a),c.y=Math.sin(a),this.material.uniforms.uDamage.value.set(e.damageLeft,e.damageRight);const f=e.eliminatedAt?1-q(0,.72,n-e.eliminatedAt):o;this.material.uniforms.uBodyFade.value=f,f||(this.root.visible=!1),this.wheels.forEach((d,h)=>{d.rotation.x=-a,d.rotation.y=h<2?-e.steering*.31+e.slip*.77:0})}drop(e){this.root.position.y-=4.2*e,this.root.rotateX(-.32*e)}poseDreamRival(e,n){if(!this.flatPose)return;const o=this.root;if(this.flatPose.compose(o.position,o.quaternion,o.scale),e.rescueRemaining){const a=Re(e.rescueRemaining);n||this.drop(a*a),this.material.uniforms.uBodyFade.value*=1-q(n?0:.6,1,a)}const i=this.material.uniforms.uToRoad.value;if(!Ae(L,M,e,this.world.uniforms.uDreamRoad.value)){i.identity();return}i.makeRotationFromQuaternion(L).setPosition(M).invert(),o.position.applyQuaternion(L).add(M),o.quaternion.premultiply(L);const r=this.material.uniforms.uPlane.value;b.set(r.x,r.y,r.z).applyQuaternion(L),r.set(b.x,b.y,b.z,r.w+b.dot(M));for(const a of this.lamps)b.set(a.x,a.y,a.z).applyQuaternion(L).add(M),a.set(b.x,b.y,b.z,a.w)}dispose(){this.root.removeFromParent(),this.glazing.dispose(),this.material.dispose()}}export{ht as C,ct as W,tt as a,oe as b,lt as c,rt as l,_e as p,S as s,$e as w};
