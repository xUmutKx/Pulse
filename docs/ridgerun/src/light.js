import * as THREE from '../vendor/three.module.js';
// Everything outdoors shares one light model: a low sun, shadows baked as "the height below which this spot is
// shaded", drifting cloud shadows, darkening in the valleys, and haze that thickens toward the sea.
export const SUN = new THREE.Vector3(0.60, 0.43, -0.67).normalize();
export const MAP = { n: 640, x0: -2400, z0: 700, size: 5200 };
const black = new THREE.DataTexture(new Uint8Array(4), 1, 1);
export const shared = { time: { value: 0 }, uNoise: { value: black }, uLand: { value: black }, uSky: { value: black } };
export const LIGHT_GLSL = `
uniform sampler2D uNoise,uLand,uSky; uniform float time;
const vec3 SUN=vec3(${SUN.toArray().map(v => v.toFixed(5))});
vec4 landAt(vec2 p){ vec2 u=vec2(p.x-(${MAP.x0.toFixed(1)}),${MAP.z0.toFixed(1)}-p.y)/${MAP.size.toFixed(1)}; vec2 e=abs(u-.5); return max(e.x,e.y)>.499?vec4(-200.,-40.,0.,-40.):texture2D(uLand,u); }
float cloudShade(vec2 p){ return mix(.30,1.,smoothstep(.36,.56,texture2D(uNoise,p*.00052+vec2(.011,.004)*time*.25+.13).r)); }
float sunAt(vec3 w){ return smoothstep(-3.,5.,w.y-landAt(w.xz).r)*cloudShade(w.xz); }
float creaseAt(vec3 w){ return 1.-.62*smoothstep(-12.,95.,landAt(w.xz).g-w.y); }
vec3 skyAt(vec3 d){ return texture2D(uSky,vec2(atan(d.z,d.x)*.1591549+.5,sqrt(clamp(asin(clamp(d.y,0.,1.))*.6366198,0.,1.))*.995+.002)).rgb; }
vec3 haze(vec3 c,vec3 w){ vec3 v=w-cameraPosition; float D=length(v); v/=D; float a=clamp(cameraPosition.y,0.,700.)/210.,b=clamp(w.y,0.,700.)/210.,k=b-a;
  float h=abs(k)<.01?exp(-a):(exp(-a)-exp(-b))/k; float t=1.-exp(-pow(D*(.00007+.00036*h),1.3)); float s=max(dot(v,SUN),0.);
  vec3 air=mix(vec3(.115,.195,.275),vec3(.27,.345,.40),t)+vec3(1.,.60,.28)*(pow(s,6.)*.17+pow(s,40.)*.22); return mix(c,air,t*.97); }`;
let uid = 0;
// Patches a stock three.js material with the shared light. `mod` can edit the shader further.
export function lit(m, mod, ambient = 0) {
  const id = ++uid; m.customProgramCacheKey = () => 'lit' + id;
  m.onBeforeCompile = s => { Object.assign(s.uniforms, shared);
    s.vertexShader = 'varying vec3 vWp;\n' + s.vertexShader.replace('#include <project_vertex>', `#include <project_vertex>
      { vec4 wq=vec4(transformed,1.);
      #ifdef USE_INSTANCING
        wq=instanceMatrix*wq;
      #endif
      vWp=(modelMatrix*wq).xyz; }`);
    s.fragmentShader = s.fragmentShader.replace('#include <common>', `#include <common>\nvarying vec3 vWp; ${LIGHT_GLSL}`)
      .replace('#include <lights_fragment_begin>', '#include <lights_fragment_begin>\n float sv=sunAt(vWp); reflectedLight.directDiffuse*=sv; reflectedLight.directSpecular*=sv;')
      .replace('#include <lights_fragment_end>', `#include <lights_fragment_end>\n ${ambient ? `reflectedLight.indirectDiffuse+=diffuseColor.rgb*vec3(.30,.36,.42)*${ambient.toFixed(2)};` : ''} { float cr=creaseAt(vWp); reflectedLight.indirectDiffuse*=cr; reflectedLight.indirectSpecular*=cr*cr; }`)
      .replace('#include <fog_fragment>', 'gl_FragColor.rgb=haze(gl_FragColor.rgb,vWp);');
    mod?.(s); };
  return m;
}
