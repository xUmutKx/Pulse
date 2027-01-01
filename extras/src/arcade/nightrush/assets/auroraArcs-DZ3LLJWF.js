import{i as S,F as k,M,S as V,j as A,V as w}from"./three-itekKIU3.js";import{i as G}from"./audio-BFAaQ1_u.js";import{r as z,s as g}from"./simulation-XdBXyxDv.js";import{q as P}from"./effects-CWepERd2.js";const C=`attribute vec4 aStart;
attribute vec4 aEnd;
varying vec2 vUV;
varying float vGlow;
void main() {
  vec3 a=(viewMatrix*vec4(aStart.xyz,1.)).xyz;
  vec3 b=(viewMatrix*vec4(aEnd.xyz,1.)).xyz;
  vec2 dir=a.xy*b.z-b.xy*a.z;
  dir*=inversesqrt(max(.000001,dot(dir,dir)));
  vec3 p=mix(a,b,position.x);
  float width=aStart.w*(1.+min(1.52,max(.0,-p.z)*.013));
  p.xy+=width*vec2(dir.y,-dir.x)*position.y;
  vUV=position.xy;
  vGlow=aEnd.w;
  gl_Position=projectionMatrix*vec4(p,1.);
}
`,E=`varying vec2 vUV;
varying float vGlow;
void main() {
  float d=abs(vUV.y);
  float core=1.-smoothstep(.035,.34,d);
  float halo=exp(-4.8*d*d);
  vec3 c=vec3(.97,1.33,1.61)*core+vec3(.11,.39,1.12)*halo;
  if(vGlow<0.) c=(vec3(1.89,.82,.23)*halo+vec3(.5,.59,.66)*core)*vUV.x;
  gl_FragColor=vec4(c*abs(vGlow),0.);
}
`,b=512;class j{constructor(t,e){this.world=t,this.route=e;const i=new S;i.setAttribute("position",new k([0,-1,0,0,1,0,1,1,0,1,-1,0],3)),i.setIndex([0,1,2,0,2,3]),this.stream=P(i,b,{aStart:4,aEnd:4}),i.instanceCount=0,this.mesh=new M(i,new V({vertexShader:C,fragmentShader:E,side:A,transparent:!0,depthWrite:!1,premultipliedAlpha:!0,forceSinglePass:!0})),this.mesh.frustumCulled=this.mesh.visible=!1,t.fleet.add(this.mesh)}stream;mesh;points=Array.from({length:11},()=>new w);spark=new w;tail=new w;count=0;line(t,e,i,f){this.count>=b||(this.stream.aStart.setXYZW(this.count,t.x,t.y,t.z,i),this.stream.aEnd.setXYZW(this.count,e.x,e.y,e.z,f),this.count++)}flash(t,e,i,f,p,m){const v=this.route.track.node(t.s),n=e*v.rx,r=e*v.rz,a=t.s?2.27:1.57,c=t.power*m,s=z(Math.floor(i*21.7)^f^t.key*104729);for(let o=0;o<=10;o++){const h=o/10,l=Math.sin(h*Math.PI),d=a*h+(s()-.5)*.85*l,x=(s()-.5)*.76*l,y=.06+h*1.57+l*(1.19+s()*.97),u=this.points[o].set(t.x+n*d-r*x,t.y-y,t.z+r*d+n*x);o&&this.line(this.points[o-1],u,.118,c)}for(let o=0;o<(p?1:2);o++){this.tail.copy(this.points[o?6:3]);for(let h=0;h<4;h++){const l=(.04+s()*.39)*(o?1:-1),d=s()*.56-.28;this.spark.set(this.tail.x+n*l-r*d,this.tail.y-.08-s()*.46,this.tail.z+r*l+n*d),this.line(this.tail,this.spark,.073-.009*h,c*(.76-h*.13)),this.tail.copy(this.spark)}}}embers(t,e,i,f,p){const m=f?15:32,v=Math.floor(e*m);for(let n=0;n<.53*m;n++){const r=(v-n)/m,a=G(t.key,r,i);if(a<.09)continue;const c=z((v-n)*1919^i^t.key*7267),s=e-r,o=(c()-.39)*6.5,h=(c()-.56)*5.8,l=-.75-c()*3.35,d=t.x+(c()-.5)*.75,x=t.y-.11,y=t.z+(c()-.5)*.18,u=Math.max(0,s-.041);this.spark.set(d+o*s,x+s*(l-4.905*s),y+h*s),this.tail.set(d+o*u,x+u*(l-4.905*u),y+h*u),this.line(this.tail,this.spark,.053,-a*p*(1-g(.08,.53,s)))}}update(t,e,i){if(this.mesh.visible=!1,this.mesh.geometry.instanceCount=0,i)return;const{uTime:f,uPowerSeed:p}=this.world.uniforms,m=f.value,v=p.value;this.count=0;const n=e?86:137;for(let r=0;r<2;r++)for(const a of this.route.lamps[r]){if(a.sign<0)continue;const c=(a.x-t.x)**2+(a.y-t.y)**2+(a.z-t.z)**2;if(c>n*n)continue;const s=1-g(.34,1,Math.sqrt(c)/n);a.power>.008&&this.flash(a,r?1:-1,m,v,e,s),c<64**2&&this.embers(a,m,v,e,s)}this.count&&(this.mesh.visible=!0,this.mesh.geometry.instanceCount=this.count,this.stream.upload(this.count))}dispose(){this.mesh.removeFromParent(),this.mesh.geometry.dispose(),this.mesh.material.dispose()}}export{j as AuroraArcs};
