import * as THREE from '../vendor/three.module.js';
import { SUN, shared, LIGHT_GLSL } from './light.js';
import { rng } from './course.js';
// Cumulus clouds are ray-marched once at load into a panorama, so they cost nothing while riding.
function noise3() { const n = 64, v = new Float32Array(n ** 3), r = rng(77); let amp = 1;
  for (let g = 4; g <= 32; g *= 2, amp *= 0.5) { const L = Float32Array.from({ length: g ** 3 }, r), at = (x, y, z) => L[(z % g) * g * g + (y % g) * g + (x % g)], ax = []; for (let i = 0; i < n; i++) { const f = i / n * g, a = f | 0, t = f - a; ax.push([a, t * t * (3 - 2 * t)]); }
    let k = 0; for (let z = 0; z < n; z++) for (let y = 0; y < n; y++) for (let x = 0; x < n; x++, k++) { const [a, f] = ax[x], [b, h] = ax[y], [c, q] = ax[z], l = (y, z) => at(a, y, z) + (at(a + 1, y, z) - at(a, y, z)) * f, A = l(b, c), B = l(b + 1, c), C = l(b, c + 1), D = l(b + 1, c + 1), E = A + (B - A) * h, F = C + (D - C) * h; v[k] += amp * (E + (F - E) * q); } }
  let lo = 9, hi = -9; for (const q of v) { lo = Math.min(lo, q); hi = Math.max(hi, q); } const t = new THREE.Data3DTexture(Uint8Array.from(v, q => (q - lo) / (hi - lo) * 255), n, n, n);
  t.format = THREE.RedFormat; t.wrapS = t.wrapT = t.wrapR = THREE.RepeatWrapping; t.minFilter = t.magFilter = THREE.LinearFilter; t.unpackAlignment = 1; t.needsUpdate = true; return t; }
export function makeSky(renderer, scene) {
  const W = 3072, H = 896, rt = new THREE.WebGLRenderTarget(W, H, { type: THREE.HalfFloatType, depthBuffer: false }); rt.texture.wrapS = THREE.RepeatWrapping;
  const m = new THREE.ShaderMaterial({ depthTest: false, uniforms: { n: { value: noise3() } }, vertexShader: 'varying vec2 u; void main(){ u=uv; gl_Position=vec4(position.xy,0.,1.); }', fragmentShader: `
    precision highp sampler3D; varying vec2 u; uniform sampler3D n; const vec3 S=vec3(${SUN.toArray().map(v => v.toFixed(5))}); const float B=1.05,T=3.7;
    float N(vec3 p){ return texture(n,p).r; }
    float dens(vec3 p,bool fine){ float h=(p.y-B)/(T-B); if(h<0.||h>1.) return 0.; float cov=N(vec3(p.x*.040+.37,.21,p.z*.040+.1)); float s=N(p*vec3(.135,.10,.135)+.2)*.54+N(p*.40+.4)*.30; s+=fine?N(p*1.15)*.17+N(p*3.1)*.09:.13; return smoothstep(0.,.10,s+(cov-.5)*.55-.600-h*.13-h*h*.10)*smoothstep(0.,.04,h); }
    void main(){ float az=(u.x-.5)*6.2831853, el=pow(max((u.y-.002)/.995,0.),2.)*1.5707963; vec3 d=vec3(cos(az)*cos(el),sin(el),sin(az)*cos(el)); float s=max(dot(d,S),0.);
      vec3 sky=mix(vec3(.52,.62,.68),vec3(.065,.19,.42),pow(d.y,.42)); sky+=vec3(1.,.60,.28)*(pow(s,4.)*.16+pow(s,18.)*.45+pow(s,160.)*1.6)+vec3(9.,7.,4.6)*smoothstep(.9994,.9998,s);
      float t0=B/max(d.y,.02), t1=min(T/max(d.y,.02),t0+24.), ds=(t1-t0)/220.; float jit=.25+.5*fract(52.98*fract(dot(gl_FragCoord.xy,vec2(.0671,.00583)))); vec3 acc=vec3(0.); float Tr=1.;
      float ph=.55+.75*pow(s,3.)+2.6*pow(s,16.);
      for(int i=0;i<220;i++){ float t=t0+(float(i)+jit)*ds; vec3 p=d*t; float q=dens(p,true); if(q>.004){ float l=0.; for(int j=1;j<=5;j++) l+=dens(p+S*(.05*float(j*j)),false)*.05*float(2*j-1); float h=(p.y-B)/(T-B);
          vec3 c=vec3(1.,.80,.58)*(exp(-l*7.)*1.45+exp(-l*1.5)*.30)*ph+mix(vec3(.040,.058,.088),vec3(.20,.265,.35),h); c=mix(vec3(.40,.49,.555),c,exp(-t*.030)); float a=1.-exp(-q*ds*8.5); acc+=Tr*a*c; Tr*=1.-a; if(Tr<.01) break; } }
      float far=smoothstep(.012,.075,d.y); vec3 c=mix(sky,sky*Tr+acc,far); vec3 hz=vec3(.36,.45,.515)+vec3(1.,.62,.30)*(pow(s,5.)*.35+pow(s,30.)*.35); c=mix(hz,c,smoothstep(-.005,.10,d.y)); gl_FragColor=vec4(c,1.); }` });
  const q = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), m), qs = new THREE.Scene(), cam = new THREE.Camera(); q.frustumCulled = false; qs.add(q);
  rt.scissorTest = true; for (let y = 0; y < H; y += 128) { rt.scissor.set(0, y, W, 128); renderer.setRenderTarget(rt); renderer.render(qs, cam); } rt.scissorTest = false; renderer.setRenderTarget(null);
  shared.uSky.value = rt.texture;
  const dome = new THREE.Mesh(new THREE.SphereGeometry(10, 48, 24), new THREE.ShaderMaterial({ side: THREE.BackSide, depthWrite: false, uniforms: shared, vertexShader: 'varying vec3 v; void main(){ v=position; gl_Position=(projectionMatrix*mat4(mat3(modelViewMatrix))*vec4(position,1.)).xyww; }', fragmentShader: `varying vec3 v; ${LIGHT_GLSL} void main(){ gl_FragColor=vec4(skyAt(normalize(v)),1.); }` }));
  dome.frustumCulled = false; dome.renderOrder = 1; const es = new THREE.Scene(); es.add(dome); const env = new THREE.PMREMGenerator(renderer).fromScene(es, 0, 0.1, 100).texture; scene.add(dome); return { env, dome };
}
