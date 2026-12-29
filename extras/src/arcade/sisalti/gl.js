/* Under the Fog: the painter. WebGL 2; flat facets, light laid on in three tones through a brush pattern, haze, a shadow map, water with strokes of foam. */
const M4={
  mul(a,b){const o=new Float32Array(16);for(let c=0;c<4;c++)for(let r=0;r<4;r++)o[c*4+r]=a[r]*b[c*4]+a[4+r]*b[c*4+1]+a[8+r]*b[c*4+2]+a[12+r]*b[c*4+3];return o},
  persp(f,a,n,q){const t=1/Math.tan(f/2),o=new Float32Array(16);o[0]=t/a;o[5]=t;o[10]=(q+n)/(n-q);o[11]=-1;o[14]=2*q*n/(n-q);return o},
  ortho(s,n,f){const o=new Float32Array(16);o[0]=1/s;o[5]=1/s;o[10]=-2/(f-n);o[14]=-(f+n)/(f-n);o[15]=1;return o},
  look(e,c,u=[0,1,0]){let z=[e[0]-c[0],e[1]-c[1],e[2]-c[2]],l=1/hyp(...z);z=z.map(v=>v*l);let x=[u[1]*z[2]-u[2]*z[1],u[2]*z[0]-u[0]*z[2],u[0]*z[1]-u[1]*z[0]];l=1/hyp(...x);x=x.map(v=>v*l);const y=[z[1]*x[2]-z[2]*x[1],z[2]*x[0]-z[0]*x[2],z[0]*x[1]-z[1]*x[0]],d=v=>-(v[0]*e[0]+v[1]*e[1]+v[2]*e[2]);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,d(x),d(y),d(z),1])},
  /* place, turn (y, x, z) and size */
  trs(x,y,z,ry=0,rx=0,rz=0,s=1){const a=Math.cos(ry),b=Math.sin(ry),c=Math.cos(rx),d=Math.sin(rx),e=Math.cos(rz),f=Math.sin(rz),S=typeof s==='number'?[s,s,s]:s;return new Float32Array([(a*e+b*d*f)*S[0],c*f*S[0],(-b*e+a*d*f)*S[0],0,(-a*f+b*d*e)*S[1],c*e*S[1],(b*f+a*d*e)*S[1],0,b*c*S[2],-d*S[2],a*c*S[2],0,x,y,z,1])},
  pt(m,x,y,z){return[m[0]*x+m[4]*y+m[8]*z+m[12],m[1]*x+m[5]*y+m[9]*z+m[13],m[2]*x+m[6]*y+m[10]*z+m[14]]}};
M4.id=M4.trs(0,0,0);
/* the swell: the same sum here and in the shader, so that the boat sits on what is drawn */
const WAVES=[[.055,.021,.9,.42],[-.032,.071,1.25,.3],[.094,-.052,1.7,.17],[.017,-.118,2.1,.12]];
const waveH=(x,z,T,amp)=>{let h=0;for(const w of WAVES)h+=Math.sin(x*w[0]+z*w[1]+T*w[2])*w[3];return h*amp};
const G=(()=>{let gl,cv,P={},tex={},fbo=null,sh=null,W=1,H=1,sw=1,sh_=1,vs=0;const o={ok:false,q:1};
const HEAD=`#version 300 es
precision highp float;precision highp int;`;
const LIGHT=`
#define NL 7
uniform vec3 uEye,uSun,uLit,uShade,uSky,uFogC,uFogS;uniform vec4 uFog;uniform float uT,uNight;uniform vec4 uL[NL];uniform vec3 uLC[NL];uniform vec4 uLamp,uLampD;uniform vec3 uLampC;uniform sampler2D uBrush;
#ifdef SHADOW
uniform highp sampler2DShadow uShT;uniform mat4 uShM;
float shadowAt(vec3 p,float j){vec4 q=uShM*vec4(p,1.);vec3 c=q.xyz*.5+.5;vec2 e=abs(q.xy);if(max(e.x,e.y)>.98||c.z>1.)return 1.;c.xy+=(j-.5)*.004;float s=texture(uShT,vec3(c.xy,c.z-.0022))+texture(uShT,vec3(c.xy+vec2(.0011,.0007),c.z-.0022));return mix(s*.5,1.,smoothstep(.8,.98,max(e.x,e.y)));}
#else
float shadowAt(vec3 p,float j){return 1.;}
#endif
vec3 lamps(vec3 p,vec3 n,float br){vec3 c=vec3(0.);for(int i=0;i<NL;i++){if(uL[i].w<=0.)continue;vec3 d=uL[i].xyz-p;float l=length(d),a=clamp(1.-l/uL[i].w,0.,1.);a*=a;c+=uLC[i]*a*(.3+.7*max(0.,dot(n,d/max(l,.01))))*(.8+br*.4);}
 vec3 d=p-uLamp.xyz;float l=length(d);if(l<uLamp.w){vec3 u=d/max(l,.01);float k=dot(u,uLampD.xyz)+(br-.5)*.05;float a=smoothstep(uLampD.w,uLampD.w+.12,k)*pow(1.-l/uLamp.w,1.1);c+=uLampC*a*(.35+.65*max(0.,-dot(n,u)));}return c;}
float hazeAt(vec3 p){float d=length(p.xz-uEye.xz);float f=1.-exp(-pow(d*uFog.x,1.55));vec2 q=p.xz*.0045+vec2(uT*.006,uT*.003);float n=texture(uBrush,q).g*.65+texture(uBrush,q*2.7+.3).g*.35;float m=uFog.y*smoothstep(.36,.66,n+uFog.y*.16)*exp(-max(p.y,0.)*uFog.z)*(1.-exp(-d*.02));return clamp(f+m*(1.-f),0.,1.);}
vec3 fogged(vec3 c,vec3 p){float f=hazeAt(p);vec3 v=normalize(p-uEye);float s=pow(max(0.,dot(v,uSun)),5.);return mix(c,mix(uFogC,uFogS,s*.8),f);}
`;
const SRC={
 solid:[`layout(location=0)in vec3 aP;layout(location=1)in vec4 aN;layout(location=2)in vec4 aC;uniform mat4 uVP,uM;uniform float uT;out vec3 vP,vN;out vec4 vC;out vec3 vO;
void main(){vec4 p=uM*vec4(aP,1.);p.xz+=aN.w*vec2(sin(uT*1.3+p.x*.21+p.z*.13),cos(uT*1.1+p.z*.17))*1.1;vP=p.xyz;vO=aP;vN=mat3(uM)*aN.xyz;vC=aC;gl_Position=uVP*p;}`,
 LIGHT+`in vec3 vP,vN,vO;in vec4 vC;uniform vec4 uTint;uniform vec3 uMix;uniform float uGlow;out vec4 oC;
void main(){vec3 n=normalize(vN);vec3 a=abs(n);vec2 uv=a.y>max(a.x,a.z)?vO.xz:a.x>a.z?vO.zy:vO.xy;vec4 b=texture(uBrush,uv*.11);vec4 b2=texture(uBrush,uv.yx*.031+.2);
 if(uTint.a<1.&&b.g*.7+b2.r*.3>uTint.a*1.1)discard;
 vec3 al=vC.rgb*uTint.rgb;al*=.8+.34*b.r;al=mix(al,al*vec3(1.1,1.02,.86),b2.g*.5);
 float nl=dot(n,uSun);float s=shadowAt(vP+n*.25,b.b);float v=nl*.9+.12+(b.r-.5)*.42;float k=(smoothstep(.02,.16,v)*.55+smoothstep(.42,.6,v)*.45)*s;
 vec3 c=al*(mix(uShade,uLit,k)+uSky*(n.y*.5+.5));c+=al*lamps(vP,n,b.r);
 float m=vC.a;if(m<.8){float w=m>.4?uNight:1.;c=mix(c,vC.rgb*(1.15+.35*b.r),w);}
 c+=vC.rgb*uGlow*b2.g;c=mix(c,uMix,step(.001,uMix.r)*.6);
 oC=vec4(fogged(c,vP),1.);}`],
 depth:[`layout(location=0)in vec3 aP;uniform mat4 uVP,uM;void main(){gl_Position=uVP*uM*vec4(aP,1.);}`,`void main(){}`],
 water:[`layout(location=0)in vec2 aP;uniform mat4 uVP;uniform vec2 uO;uniform float uT,uAmp;uniform sampler2D uHt;out vec3 vP;out float vH;out vec3 vN;
vec4 W[4]=vec4[4](vec4(.055,.021,.9,.42),vec4(-.032,.071,1.25,.3),vec4(.094,-.052,1.7,.17),vec4(.017,-.118,2.1,.12));
void main(){vec2 p=aP+uO;float g=textureLod(uHt,p/2000.+.5,0.).r*24.-16.;float am=uAmp*mix(1.,.3,smoothstep(-5.,-.5,g));float h=0.;vec2 d=vec2(0.);for(int i=0;i<4;i++){float a=dot(p,W[i].xy)+uT*W[i].z;h+=sin(a)*W[i].w;d+=cos(a)*W[i].w*W[i].xy;}vP=vec3(p.x,h*am,p.y);vH=h;vN=vec3(-d.x*am,1.,-d.y*am);gl_Position=uVP*vec4(vP,1.);}`,
 LIGHT+`in vec3 vP;in float vH;in vec3 vN;uniform sampler2D uHt;uniform vec3 uDeep,uShal,uFoam,uZen;uniform float uAmp,uGrain;out vec4 oC;
void main(){vec2 p=vP.xz;float g=texture(uHt,p/2000.+.5).r*24.-16.;
 vec4 b1=texture(uBrush,p*.021+vec2(uT*.011,uT*.006)),b2=texture(uBrush,p.yx*.047-vec2(uT*.013,uT*.004)),b3=texture(uBrush,p*.0061);
 vec3 fn=normalize(cross(dFdx(vP),dFdy(vP)));if(fn.y<0.)fn=-fn;
 vec3 n=normalize(mix(vN,fn,.35)+vec3(b1.r-.5,0.,b2.r-.5)*(.34+uAmp*.1));
 vec3 v=normalize(uEye-vP);float fr=pow(1.-max(0.,dot(n,v)),3.);
 float crest=smoothstep(-.7,.9,vH+(b1.r-.5)*1.1);
 vec3 c=mix(uDeep,uDeep*1.5+uShal*.14,crest*.75+b3.g*.3);
 float sha=smoothstep(-7.5,-1.,g+(b2.r-.5)*3.);c=mix(c,uShal,sha*.8);
 float s=shadowAt(vP,b1.b);
 float k=smoothstep(.25,.75,dot(n,uSun)*.8+.2+(b1.r-.5)*.5)*s;
 c*=mix(uShade*1.15+uSky,uLit+uSky,.22+.78*k);
 vec3 r=reflect(-v,n);c=mix(c,mix(uFogC,uZen,smoothstep(0.,.7,r.y)),fr*.55);
 float gl=pow(max(0.,dot(r,uSun)),36.);c+=uLit*step(.34,gl*(.4+b2.r)+gl*.4)*.42*s;
 vec3 ln=lamps(vP,n,b1.r);c+=ln*vec3(.2,.34,.33)*(.55+b1.r*.7);
 // the lights lie on the water in broken strokes
 for(int i=0;i<NL;i++){if(uL[i].w<=16.)continue;vec3 d=normalize(uL[i].xyz-vP);float q=pow(max(0.,dot(r,d)),22.)*(1.-smoothstep(uL[i].w*.8,uL[i].w*3.,length(uL[i].xyz-vP)));c+=uLC[i]*step(.34,q*(.35+b1.r*1.1))*.34;}
 // foam: rings that come and go at the shore, torn crests in a blow
 float w=sin(g*2.6+uT*1.1+b3.g*9.)*.5+.5;float f=smoothstep(-2.3,-.2,g)*(.25+w*.75)+smoothstep(-.8,.1,g)*.6;f=smoothstep(.52,.62,f*(.45+b2.r*.9)+b1.a*f*.35);
 float cr=smoothstep(.62,1.,vH)*smoothstep(.7,1.9,uAmp);f=max(f,step(.6,cr*(b1.r+b2.a*.6)));
 float str=step(.735,b1.r*.62+b2.r*.4)*(.05+.07*crest);c=mix(c,uFoam*(mix(uShade,uLit,.35+.65*k)+uSky+ln),f*.8);c+=uFoam*str*(uSky+uLit*.35*k+.1*ln);
 oC=vec4(fogged(c,vP),1.);}`],
 sky:[`layout(location=0)in vec2 aP;out vec2 vP;void main(){vP=aP;gl_Position=vec4(aP,.99999,1.);}`,
 `in vec2 vP;uniform mat4 uInv;uniform vec3 uFogC,uFogS,uZen,uSun,uDisc;uniform float uT,uNight,uCloud;uniform sampler2D uBrush;out vec4 oC;
void main(){vec4 a=uInv*vec4(vP,1.,1.),b=uInv*vec4(vP,-1.,1.);vec3 d=normalize(a.xyz/a.w-b.xyz/b.w);float y=max(d.y,0.);float s=max(0.,dot(d,uSun));
 vec3 h=mix(uFogC,uFogS,pow(s,5.)*.8);vec3 c=mix(h,uZen,smoothstep(.02,.55,y));vec2 q=d.xz/(d.y+.22);vec4 n=texture(uBrush,q*.09+vec2(uT*.0012,0.)),n2=texture(uBrush,q.yx*.23+.4);
 float cl=smoothstep(.62-uCloud*.32,.8-uCloud*.2,n.g*.75+n2.r*.32);vec3 cc=mix(uZen*.55+h*.2,h*1.15+uFogS*.22*pow(s,2.),smoothstep(.3,.8,n2.r+pow(s,3.)*.4));
 float di=smoothstep(.9982,.9988,s+(n2.r-.5)*.0009);c=mix(c,uDisc,di*(1.-cl));c+=uDisc*pow(s,90.)*.22;
 vec2 st=floor(q*46.);float r=fract(sin(dot(st,vec2(12.99,78.2)))*43758.5);c+=step(.994,r)*uNight*smoothstep(.12,.4,y)*step(length(fract(q*46.)-.5),.16);
 c=mix(c,cc,cl*.85*smoothstep(0.,.14,y));oC=vec4(c,1.);}`],
 // soft marks: glow, smoke, foam, rain; [k] says how it is drawn
 mark:[`layout(location=0)in vec3 aP;layout(location=1)in vec4 aC;layout(location=2)in vec4 aU;uniform mat4 uVP;out vec4 vC,vU;out vec3 vP;void main(){vC=aC;vU=aU;vP=aP;gl_Position=uVP*vec4(aP,1.);}`,
 LIGHT+`in vec4 vC,vU;in vec3 vP;out vec4 oC;
void main(){vec2 u=vU.xy;float d=length(u),k=vU.z;vec4 b=texture(uBrush,u*.23+vU.w),b2=texture(uBrush,u.yx*.11+vU.w*3.);float a;vec3 c=vC.rgb;
 if(k<.5){a=pow(max(0.,1.-d-(b.r-.5)*.16),2.2);oC=vec4(c*a*vC.a,0.);return;}
 if(k<1.5){a=smoothstep(1.,.35,d+(b.r-.5)*.9)*smoothstep(.25,.6,b2.g+.25);}
 else if(k<2.5){a=smoothstep(.0,.12,(1.-d)-(1.-b.r)*.9+(b.a-.4)*.2);c*=uShade+uLit*.6+uSky;}
 else if(k<3.5){a=1.-abs(u.x);}
 else{a=step(d+(b.r-.5)*.5,.8);c*=1.;}
 a*=vC.a;if(a<.01)discard;c=mix(c,uFogC,hazeAt(vP)*.8);oC=vec4(c*a,a);}`],
 beam:[`layout(location=0)in vec3 aP;uniform mat4 uVP,uM;out vec3 vP;out vec2 vU;void main(){vec4 p=uM*vec4(aP,1.);vP=p.xyz;vU=vec2(aP.z,length(aP.xy)/max(aP.z,.001));gl_Position=uVP*p;}`,
 LIGHT+`in vec3 vP;in vec2 vU;uniform vec4 uCol;out vec4 oC;void main(){vec4 b=texture(uBrush,vP.xz*.02+vec2(uT*.02,vP.y*.03));vec4 b2=texture(uBrush,vP.xy*.05-uT*.01);vec3 nn=normalize(cross(dFdx(vP),dFdy(vP)));float e=abs(dot(nn,normalize(uEye-vP)));float a=pow(1.-vU.x,1.6)*smoothstep(0.,.55,e)*(.35+.8*b.g+.3*b2.r)*smoothstep(0.,.03,vU.x);oC=vec4(uCol.rgb*a*uCol.a,0.);}`],
 post:[`layout(location=0)in vec2 aP;out vec2 vP;void main(){vP=aP*.5+.5;gl_Position=vec4(aP,0.,1.);}`,
 `in vec2 vP;uniform sampler2D uS,uBrush;uniform vec2 uR;uniform float uT,uDread,uFade,uPaint,uFlash;uniform vec4 uGrade;out vec4 oC;
void main(){float as=uR.x/uR.y;vec2 q=vP*vec2(as,1.);vec4 b=texture(uBrush,q*1.7),b2=texture(uBrush,q.yx*3.9+.31);vec2 e=(vec2(textureLod(uBrush,q*1.3,2.4).r,textureLod(uBrush,q.yx*1.5+.31,2.4).r)-.5)*uPaint;vec2 c0=vP-.5;float r=length(c0*vec2(min(as,1.1),1.));
 vec2 w=vP;w+=vec2(sin(vP.y*9.+uT*1.7),cos(vP.x*8.+uT*1.3))*.0045*uDread*uDread*smoothstep(.1,.7,r);w+=e*(.0095+.005*uDread);
 vec3 c=texture(uS,w).rgb;float ab=.006*uDread*uDread*smoothstep(.15,.6,r);if(ab>.0004){c.r=texture(uS,w+c0*ab*2.).r;c.b=texture(uS,w-c0*ab*2.).b;}
 // pull the tones apart a little and lay the paper under them
 float l=dot(c,vec3(.3,.55,.15));c=mix(vec3(l),c,uGrade.x);c=mix(c,c*c*(3.-2.*c),uGrade.y);c*=mix(vec3(1.),vec3(1.04,1.,.94),smoothstep(.3,.9,l));c+=vec3(-.004,.004,.012)*(1.-l);
 c*=.94+.12*b2.b*uPaint+.06*(b.r-.5);
 float vg=smoothstep(.38,.98,r+(b.r-.5)*.1);c*=1.-vg*(.5+uDread*.35);c=mix(c,vec3(.02,.03,.035),vg*uDread*.6);c+=uFlash*vec3(.6,.7,.8);
 c*=1.-uFade;oC=vec4(pow(max(c,0.),vec3(uGrade.z)),1.);}`],
 copy:[`layout(location=0)in vec2 aP;out vec2 vP;void main(){vP=aP*.5+.5;gl_Position=vec4(aP,0.,1.);}`,`in vec2 vP;uniform sampler2D uS;out vec4 oC;void main(){oC=texture(uS,vP);}`]};
function prog(v,f,def=''){const s=(k,q)=>{const h=gl.createShader(k);gl.shaderSource(h,HEAD+'\n'+def+q);gl.compileShader(h);if(!gl.getShaderParameter(h,gl.COMPILE_STATUS)&&!gl.isContextLost())console.error(gl.getShaderInfoLog(h));return h},p=gl.createProgram();gl.attachShader(p,s(gl.VERTEX_SHADER,v));gl.attachShader(p,s(gl.FRAGMENT_SHADER,f));gl.linkProgram(p);if(!gl.getProgramParameter(p,gl.LINK_STATUS)&&!gl.isContextLost())console.error(gl.getProgramInfoLog(p));const u={};for(let i=0,n=gl.getProgramParameter(p,gl.ACTIVE_UNIFORMS)||0;i<n;i++){const a=gl.getActiveUniform(p,i);u[a.name.replace('[0]','')]=gl.getUniformLocation(p,a.name)}return{p,u}}
/* four brush patterns in one picture: strokes, blots, grain, bubbles */
function brush(){const N=256,d=new Uint8Array(N*N*4),r=rngOf(77),A=new Float32Array(N*N).fill(.5),tn=(x,y,f,s)=>{let v=0,a=.5,n=0;for(let i=0;i<4;i++){const q=f<<i,u=x/N*q,w=y/N*q,X=Math.floor(u),Y=Math.floor(w);let p=u-X,k=w-Y;p=p*p*(3-2*p);k=k*k*(3-2*k);const h=(i2,j)=>hash2((i2%q+q)%q+s,(j%q+q)%q+s*3);v+=a*((h(X,Y)*(1-p)+h(X+1,Y)*p)*(1-k)+(h(X,Y+1)*(1-p)+h(X+1,Y+1)*p)*k);n+=a;a*=.5}return v/n};
 for(let i=0;i<1500;i++){const x=r()*N,y=r()*N,l=14+r()*34,w=2+r()*5,a=(r()-.5)*.9+.25,v=r(),ca=Math.cos(a),sa=Math.sin(a),st=[];for(let j=0;j<=w*2;j++)st.push(r());for(let q=0;q<l;q+=.7)for(let j=-w;j<=w;j+=.7){const e=Math.abs(j)/w,br=st[Math.round(j+w)],end=q/l;if(br<end*.8||e>.95)continue;const X=(Math.round(x+q*ca-j*sa)%N+N)%N,Y=(Math.round(y+q*sa+j*ca)%N+N)%N,o=Y*N+X;A[o]=A[o]*.25+(v*.8+br*.2)*.75}}
 const pts=[];for(let i=0;i<90;i++)pts.push([r()*N,r()*N]);
 for(let y=0;y<N;y++)for(let x=0;x<N;x++){const o=y*N+x;let a=1e9,b=1e9;for(const p of pts){let dx=Math.abs(p[0]-x),dy=Math.abs(p[1]-y);if(dx>N/2)dx=N-dx;if(dy>N/2)dy=N-dy;const q=dx*dx+dy*dy;if(q<a){b=a;a=q}else if(q<b)b=q}d[o*4]=clamp(A[o]*255,0,255);d[o*4+1]=clamp((tn(x,y,4,5)-.5)*1.9*255+128,0,255);d[o*4+2]=r()*255;d[o*4+3]=clamp(255-(Math.sqrt(b)-Math.sqrt(a))*26,0,255)}
 return d}
const FMT=()=>{gl.enableVertexAttribArray(0);gl.enableVertexAttribArray(1);gl.enableVertexAttribArray(2)};
Object.assign(o,{
 init(c){cv=c;gl=o.gl=c.getContext('webgl2',{antialias:false,alpha:false,depth:false,powerPreference:'high-performance',preserveDrawingBuffer:false});if(!gl)return false;c.addEventListener('webglcontextlost',e=>{e.preventDefault();o.ok=false});c.addEventListener('webglcontextrestored',()=>{o.setup();if(o.onrestore)o.onrestore()});o.brushD=brush();o.setup();return true},
 setup(){P={};tex={};fbo=sh=null;const S=o.shadow?'#define SHADOW\n':'';for(const k in SRC)P[k]=prog(SRC[k][0],SRC[k][1],S);
  tex.brush=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,tex.brush);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,256,256,0,gl.RGBA,gl.UNSIGNED_BYTE,o.brushD);gl.generateMipmap(gl.TEXTURE_2D);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR_MIPMAP_LINEAR);
  if(o.htD)o.height(o.htD,o.htN);
  o.quad=gl.createVertexArray();gl.bindVertexArray(o.quad);gl.bindBuffer(gl.ARRAY_BUFFER,gl.createBuffer());gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),gl.STATIC_DRAW);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,2,gl.FLOAT,false,0,0);
  // the sheet of water: fine near the boat, wide far away
  {const n=o.low?76:104,ax=[];for(let i=0;i<=n;i++){const k=(i/n*2-1);ax.push(Math.sign(k)*(Math.abs(k)*95+Math.pow(Math.abs(k),4)*420))}const v=[];for(const z of ax)for(const x of ax)v.push(x,z);const id=[];for(let j=0;j<n;j++)for(let i=0;i<n;i++){const a=j*(n+1)+i;(i+j)&1?id.push(a,a+n+1,a+1,a+1,a+n+1,a+n+2):id.push(a,a+n+1,a+n+2,a,a+n+2,a+1)}o.wv=gl.createVertexArray();gl.bindVertexArray(o.wv);gl.bindBuffer(gl.ARRAY_BUFFER,gl.createBuffer());gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(v),gl.STATIC_DRAW);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,2,gl.FLOAT,false,0,0);gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,gl.createBuffer());gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,new Uint16Array(id),gl.STATIC_DRAW);o.wn=id.length;o.wstep=190/n}
  o.mv=gl.createVertexArray();gl.bindVertexArray(o.mv);o.mb=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,o.mb);o.mdat=new Float32Array(900*6*11);gl.bufferData(gl.ARRAY_BUFFER,o.mdat.byteLength,gl.DYNAMIC_DRAW);FMT();gl.vertexAttribPointer(0,3,gl.FLOAT,false,44,0);gl.vertexAttribPointer(1,4,gl.FLOAT,false,44,12);gl.vertexAttribPointer(2,4,gl.FLOAT,false,44,28);
  {const v=[],n=20;for(let i=0;i<n;i++)for(let j=0;j<8;j++){const a=i/n*TAU,b=(i+1)/n*TAU,z=j/8,y=(j+1)/8;const p=(q,w)=>v.push(Math.cos(q)*w,Math.sin(q)*w,w);p(a,z);p(b,z);p(b,y);p(a,z);p(b,y);p(a,y)}o.bv=gl.createVertexArray();gl.bindVertexArray(o.bv);gl.bindBuffer(gl.ARRAY_BUFFER,gl.createBuffer());gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(v),gl.STATIC_DRAW);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,3,gl.FLOAT,false,0,0);o.bn=v.length/3}
  gl.bindVertexArray(null);gl.enable(gl.CULL_FACE);o.ok=true;if(o.w)o.resize(o.w,o.h,o.q)},
 height(a,n){o.htD=a;o.htN=n;tex.ht=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,tex.ht);gl.pixelStorei(gl.UNPACK_ALIGNMENT,1);gl.texImage2D(gl.TEXTURE_2D,0,gl.R8,n,n,0,gl.RED,gl.UNSIGNED_BYTE,a);for(const[k,v]of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE]])gl.texParameteri(gl.TEXTURE_2D,k,v)},
 /* a mesh from the builder: 20 bytes a corner */
 mesh(b){const v=gl.createVertexArray();gl.bindVertexArray(v);const q=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,q);gl.bufferData(gl.ARRAY_BUFFER,b.done(),gl.STATIC_DRAW);FMT();gl.vertexAttribPointer(0,3,gl.FLOAT,false,20,0);gl.vertexAttribPointer(1,4,gl.BYTE,true,20,12);gl.vertexAttribPointer(2,4,gl.UNSIGNED_BYTE,true,20,16);gl.bindVertexArray(null);return{v,q,n:b.n,box:b.box()}},
 drop(m){gl.deleteVertexArray(m.v);gl.deleteBuffer(m.q)},
 resize(w,h,q){o.w=w;o.h=h;o.q=q;cv.width=w;cv.height=h;W=Math.max(2,Math.round(w*q));H=Math.max(2,Math.round(h*q));if(fbo){for(const k of['f','m'])if(fbo[k])gl.deleteFramebuffer(fbo[k]);gl.deleteTexture(fbo.t);for(const r of fbo.r)gl.deleteRenderbuffer(r)}
  const t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,W,H,0,gl.RGBA,gl.UNSIGNED_BYTE,null);for(const[k,v]of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE]])gl.texParameteri(gl.TEXTURE_2D,k,v);
  const f=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,f);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,t,0);fbo={f,t,r:[]};const ms=o.low?0:4;const rb=(fmt,at)=>{const r=gl.createRenderbuffer();gl.bindRenderbuffer(gl.RENDERBUFFER,r);ms?gl.renderbufferStorageMultisample(gl.RENDERBUFFER,ms,fmt,W,H):gl.renderbufferStorage(gl.RENDERBUFFER,fmt,W,H);gl.framebufferRenderbuffer(gl.FRAMEBUFFER,at,gl.RENDERBUFFER,r);fbo.r.push(r)};
  if(ms){fbo.m=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,fbo.m);rb(gl.RGBA8,gl.COLOR_ATTACHMENT0)}rb(gl.DEPTH_COMPONENT24,gl.DEPTH_ATTACHMENT);gl.bindFramebuffer(gl.FRAMEBUFFER,null);o.asp=w/h},
 use(k,E){const p=P[k],u=p.u;gl.useProgram(p.p);if(!E)return u;const f=(n,v)=>{if(u[n]&&v!=null)typeof v==='number'?gl.uniform1f(u[n],v):v.length===2?gl.uniform2fv(u[n],v):v.length===3?gl.uniform3fv(u[n],v):v.length===4?gl.uniform4fv(u[n],v):gl.uniformMatrix4fv(u[n],false,v)};for(const n in E.u)f(n,E.u[n]);if(u.uL){gl.uniform4fv(u.uL,E.L);gl.uniform3fv(u.uLC,E.LC)}
  gl.activeTexture(gl.TEXTURE0);gl.bindTexture(gl.TEXTURE_2D,tex.brush);if(u.uBrush)gl.uniform1i(u.uBrush,0);if(u.uHt){gl.activeTexture(gl.TEXTURE1);gl.bindTexture(gl.TEXTURE_2D,tex.ht);gl.uniform1i(u.uHt,1)}if(u.uShT){gl.activeTexture(gl.TEXTURE2);gl.bindTexture(gl.TEXTURE_2D,sh?sh.t:null);gl.uniform1i(u.uShT,2)}return u},
 shadowPass(E,list){if(!o.shadow)return;if(!sh){const S=o.shSize||1024,t=gl.createTexture();gl.activeTexture(gl.TEXTURE2);gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.DEPTH_COMPONENT24,S,S,0,gl.DEPTH_COMPONENT,gl.UNSIGNED_INT,null);for(const[k,v]of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE],[gl.TEXTURE_COMPARE_MODE,gl.COMPARE_REF_TO_TEXTURE]])gl.texParameteri(gl.TEXTURE_2D,k,v);const f=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,f);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.DEPTH_ATTACHMENT,gl.TEXTURE_2D,t,0);gl.drawBuffers([gl.NONE]);sh={t,f,S}}
  gl.bindFramebuffer(gl.FRAMEBUFFER,sh.f);gl.viewport(0,0,sh.S,sh.S);gl.enable(gl.DEPTH_TEST);gl.depthMask(true);gl.clear(gl.DEPTH_BUFFER_BIT);gl.disable(gl.BLEND);gl.useProgram(P.depth.p);gl.uniformMatrix4fv(P.depth.u.uVP,false,E.u.uShM);gl.cullFace(gl.FRONT);for(const d of list){gl.uniformMatrix4fv(P.depth.u.uM,false,d.m||M4.id);gl.bindVertexArray(d.o.v);gl.drawArrays(gl.TRIANGLES,0,d.o.n)}gl.cullFace(gl.BACK)},
 begin(){gl.bindFramebuffer(gl.FRAMEBUFFER,fbo.m||fbo.f);gl.viewport(0,0,W,H);gl.disable(gl.BLEND);gl.enable(gl.DEPTH_TEST);gl.depthMask(true);gl.clear(gl.DEPTH_BUFFER_BIT|gl.COLOR_BUFFER_BIT)},
 solid(E,list){const u=o.use('solid',E);let t='';for(const d of list){gl.uniformMatrix4fv(u.uM,false,d.m||M4.id);const k=(d.tint||[1,1,1,1]).join()+(d.mix||'')+(d.glow||0);if(k!==t){t=k;gl.uniform4fv(u.uTint,d.tint||[1,1,1,1]);gl.uniform3fv(u.uMix,d.mix||[0,0,0]);gl.uniform1f(u.uGlow,d.glow||0)}if(d.two)gl.disable(gl.CULL_FACE);gl.bindVertexArray(d.o.v);gl.drawArrays(gl.TRIANGLES,0,d.o.n);if(d.two)gl.enable(gl.CULL_FACE)}},
 water(E,x,z){const u=o.use('water',E),s=o.wstep*2;gl.uniform2f(u.uO,Math.round(x/s)*s,Math.round(z/s)*s);gl.bindVertexArray(o.wv);gl.disable(gl.CULL_FACE);gl.drawElements(gl.TRIANGLES,o.wn,gl.UNSIGNED_SHORT,0);gl.enable(gl.CULL_FACE)},
 sky(E){o.use('sky',E);gl.bindVertexArray(o.quad);gl.depthFunc(gl.LEQUAL);gl.drawArrays(gl.TRIANGLE_STRIP,0,4);gl.depthFunc(gl.LESS)},
 marks(E,n){if(!n)return;o.use('mark',E);gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);gl.depthMask(false);gl.disable(gl.CULL_FACE);gl.bindVertexArray(o.mv);gl.bindBuffer(gl.ARRAY_BUFFER,o.mb);gl.bufferSubData(gl.ARRAY_BUFFER,0,o.mdat,0,n*11);gl.drawArrays(gl.TRIANGLES,0,n);gl.enable(gl.CULL_FACE);gl.depthMask(true);gl.disable(gl.BLEND)},
 beams(E,l){if(!l.length)return;const u=o.use('beam',E);gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE);gl.depthMask(false);gl.disable(gl.CULL_FACE);gl.bindVertexArray(o.bv);for(const b of l){gl.uniformMatrix4fv(u.uM,false,b.m);gl.uniform4fv(u.uCol,b.c);gl.drawArrays(gl.TRIANGLES,0,o.bn)}gl.enable(gl.CULL_FACE);gl.depthMask(true);gl.disable(gl.BLEND)},
 end(p){if(fbo.m){gl.bindFramebuffer(gl.READ_FRAMEBUFFER,fbo.m);gl.bindFramebuffer(gl.DRAW_FRAMEBUFFER,fbo.f);gl.blitFramebuffer(0,0,W,H,0,0,W,H,gl.COLOR_BUFFER_BIT,gl.NEAREST);gl.invalidateFramebuffer(gl.READ_FRAMEBUFFER,[gl.COLOR_ATTACHMENT0,gl.DEPTH_ATTACHMENT])}
  gl.bindFramebuffer(gl.FRAMEBUFFER,null);gl.viewport(0,0,cv.width,cv.height);gl.disable(gl.DEPTH_TEST);const u=o.use('post',{u:{uR:[cv.width,cv.height],...p}});gl.activeTexture(gl.TEXTURE1);gl.bindTexture(gl.TEXTURE_2D,fbo.t);gl.uniform1i(u.uS,1);gl.bindVertexArray(o.quad);gl.drawArrays(gl.TRIANGLE_STRIP,0,4)}});
return o})();
