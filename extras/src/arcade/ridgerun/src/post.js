import * as THREE from '../vendor/three.module.js';
// scene -> motion blur from camera movement -> bars and hands on top -> bloom -> tone map
export function createPost(renderer) {
  const HF = THREE.HalfFloatType, rt = (o) => new THREE.WebGLRenderTarget(4, 4, { type: HF, ...o });
  const main = rt({ samples: 4, depthTexture: new THREE.DepthTexture(4, 4, THREE.UnsignedIntType) }), blur = rt({ depthBuffer: false }), hands = rt({ samples: 4 }), b1 = rt({ depthBuffer: false }), b2 = rt({ depthBuffer: false }), r1 = rt({ depthBuffer: false }), r2 = rt({ depthBuffer: false });
  const cam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1), quad = new THREE.Mesh(new THREE.PlaneGeometry(2, 2)); quad.frustumCulled = false; const qs = new THREE.Scene(); qs.add(quad);
  const mat = (uniforms, fragmentShader) => new THREE.ShaderMaterial({ depthTest: false, depthWrite: false, toneMapped: false, uniforms, vertexShader: 'varying vec2 u; void main(){ u=uv; gl_Position=vec4(position.xy,0.,1.); }', fragmentShader: 'varying vec2 u;\n' + fragmentShader });
  const mb = mat({ t: { value: main.texture }, d: { value: main.depthTexture }, inv: { value: new THREE.Matrix4() }, prev: { value: new THREE.Matrix4() }, k: { value: 0 } }, `uniform sampler2D t; uniform highp sampler2D d; uniform highp mat4 inv,prev; uniform float k;
    void main(){ vec4 c=texture2D(t,u); if(c.a<.5||k<=0.){ gl_FragColor=vec4(c.rgb,1.); return; }
      highp vec4 p=inv*vec4(vec3(u,texture2D(d,u).r)*2.-1.,1.); p/=p.w; highp vec4 q=prev*p; vec2 v=(u-(q.xy/q.w*.5+.5))*k; if(q.w<=0.) v=vec2(0.); float l=length(v); v*=min(1.,.13/max(l,1e-5));
      float j=fract(52.9829189*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))))-.5; vec3 s=c.rgb; float w=1.;
      for(int i=0;i<16;i++){ vec4 x=texture2D(t,clamp(u+v*((float(i)+.5+j)/16.-.5),.001,.999)); float a=step(.5,x.a); s+=min(x.rgb,vec3(6.))*a; w+=a; } gl_FragColor=vec4(s/w,1.); }`);
  const bright = mat({ t: { value: blur.texture } }, 'uniform sampler2D t; void main(){ vec3 c=min(texture2D(t,u).rgb,vec3(5.)); float l=max(c.r,max(c.g,c.b)); gl_FragColor=vec4(c*smoothstep(.75,1.6,l),1.); }');
  const gauss = mat({ t: { value: null }, s: { value: new THREE.Vector2() } }, 'uniform sampler2D t; uniform vec2 s; void main(){ vec3 c=vec3(0.); float w=0.; for(int i=-8;i<=8;i++){ float g=exp(-float(i*i)/26.); c+=texture2D(t,u+s*float(i)).rgb*g; w+=g; } gl_FragColor=vec4(c/w,1.); }');
  // sun shafts: bright sky near the sun, smeared away from it
  const sky = mat({ t: { value: main.texture }, d: { value: main.depthTexture }, c: { value: new THREE.Vector2() }, asp: { value: 1 } }, 'uniform sampler2D t; uniform highp sampler2D d; uniform vec2 c; uniform float asp; void main(){ float q=texture2D(d,u).r; vec3 x=min(texture2D(t,u).rgb,vec3(3.)); float l=max(x.r,max(x.g,x.b)); gl_FragColor=vec4(x*step(.99999,q)*smoothstep(.35,1.1,l)*smoothstep(1.1,.1,length((u-c)*vec2(asp,1.))),1.); }');
  const ray = mat({ t: { value: null }, c: { value: new THREE.Vector2() }, s: { value: 1 } }, 'uniform sampler2D t; uniform vec2 c; uniform float s; void main(){ vec2 st=(c-u)*s/24.; float j=fract(52.98*fract(dot(gl_FragCoord.xy,vec2(.0671,.00583)))); vec3 a=vec3(0.); float w=0.; for(int i=0;i<24;i++){ float g=1.-float(i)/26.; vec2 p=u+st*(float(i)+j); a+=texture2D(t,clamp(p,.002,.998)).rgb*g*step(max(abs(p.x-.5),abs(p.y-.5)),.5); w+=g; } gl_FragColor=vec4(a/w,1.); }');
  const out = mat({ t: { value: blur.texture }, h: { value: hands.texture }, b: { value: b1.texture }, r: { value: r2.texture }, rays: { value: 0 }, fade: { value: 0 }, asp: { value: 1 } }, `uniform sampler2D t,h,b,r; uniform float fade,asp,rays;
    vec3 aces(vec3 x){ return clamp((x*(2.51*x+.03))/(x*(2.43*x+.59)+.14),0.,1.); }
    void main(){ vec4 H=texture2D(h,u); vec3 c=texture2D(t,u).rgb; c+=texture2D(r,u).rgb*vec3(1.,.80,.56)*rays; c=c*(1.-H.a)+H.rgb; c+=texture2D(b,u).rgb*.30; c=aces(c*1.02); float l=dot(c,vec3(.3,.59,.11)); c=mix(vec3(l),c,1.08); c*=mix(vec3(.90,1.0,1.08),vec3(1.03,1.,.96),smoothstep(.05,.6,l));
      vec2 q=u-.5; c*=1.-.62*dot(q,q); c=pow(max(c,0.),vec3(1./2.2)); gl_FragColor=vec4(c*(1.-fade),1.); }`);
  const pass = (m, target) => { quad.material = m; renderer.setRenderTarget(target); renderer.render(qs, cam); };
  const sp = new THREE.Vector3(), vp = new THREE.Matrix4(), last = new THREE.Matrix4(); let has = false;
  return {
    size(w, h) { for (const r of [main, blur, hands]) r.setSize(w, h); b1.setSize(w >> 2, h >> 2); b2.setSize(w >> 2, h >> 2); r1.setSize(w >> 2, h >> 2); r2.setSize(w >> 2, h >> 2); has = false; },
    cut() { has = false; },
    render(scene, camera, handScene, handCam, dt, fade, sunDir) {
      renderer.toneMapping = THREE.NoToneMapping; renderer.setClearColor(0x000000, 0);
      renderer.setRenderTarget(main); renderer.clear(); renderer.render(scene, camera);
      vp.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse); mb.uniforms.inv.value.copy(vp).invert(); mb.uniforms.prev.value.copy(last); mb.uniforms.k.value = has && dt > 0 ? Math.min(2.2, 0.022 / dt) : 0; last.copy(vp); has = true;
      pass(mb, blur);
      renderer.setRenderTarget(hands); renderer.clear(); if (handScene) renderer.render(handScene, handCam);
      const f = sp.setFromMatrixColumn(camera.matrixWorld, 2).negate().dot(sunDir); sp.copy(camera.position).addScaledVector(sunDir, 1000).project(camera); const on = f > 0.05; out.uniforms.rays.value = on ? 0.42 * Math.min(1, (f - 0.05) * 2.5) : 0;
      if (on) { const x = sp.x * 0.5 + 0.5, y = sp.y * 0.5 + 0.5; for (const m of [sky, ray]) m.uniforms.c.value.set(x, y); sky.uniforms.asp.value = camera.aspect; pass(sky, r1); ray.uniforms.t.value = r1.texture; ray.uniforms.s.value = 0.85; pass(ray, r2); ray.uniforms.t.value = r2.texture; ray.uniforms.s.value = 0.18; pass(ray, r1); out.uniforms.r.value = r1.texture; }
      pass(bright, b1); gauss.uniforms.t.value = b1.texture; gauss.uniforms.s.value.set(1.6 / b1.width, 0); pass(gauss, b2); gauss.uniforms.t.value = b2.texture; gauss.uniforms.s.value.set(0, 1.6 / b1.height); pass(gauss, b1);
      out.uniforms.fade.value = fade; pass(out, null);
    } };
}
