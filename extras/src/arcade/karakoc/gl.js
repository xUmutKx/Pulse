/* Kara Koç: the paper stage. Everything that stands is a flat plate on a ground, put together out of cut pieces, sorted from far to near and drawn in one go.
   Shadows and lamps are laid into a small mask first, and the ground reads that mask. */
const G=(()=>{
  const PX=100,AT=2048,MAXQ=9000,FL=12;
  let cv,gl,W=1,H=1,dpr=1,P={},buf,ibuf,ftex,fbo,fw=0,fh=0,grain,pages=[null,null,null],lost=false;
  const verts=new Float32Array(MAXQ*4*FL),out=new Float32Array(MAXQ*4*FL),shad=new Float32Array(MAXQ*4*5),flat=new Float32Array(1400*4*FL);
  let nq=0,ns=0,nf=0,np=0;const plates=[];for(let i=0;i<4000;i++)plates.push({k:0,s:0,n:0});
  const order=[];
  const cam={x:0,y:0,z:0,p:.6,yaw:0,d:16,fov:.62,sh:0},M=new Float32Array(16);let eye=[0,0,0];
  const env={rim:[1,.86,.62],rk:.55,bounce:[.62,.5,.72],amb:[1,1,1],fog:[.2,.1,.25],f0:18,f1:44,sx:.45,sz:.3,shade:.42,sky0:[.3,.15,.35],sky1:[.1,.04,.14],lights:[],night:0};
  const SP={};
  const sh=(t,s)=>{const o=gl.createShader(t);gl.shaderSource(o,s);gl.compileShader(o);if(!gl.getShaderParameter(o,gl.COMPILE_STATUS)&&!gl.isContextLost())console.log('shader '+gl.getShaderInfoLog(o));return o};
  const prog=(v,f,at)=>{const p=gl.createProgram();gl.attachShader(p,sh(gl.VERTEX_SHADER,v));gl.attachShader(p,sh(gl.FRAGMENT_SHADER,'precision mediump float;\n'+f));at.forEach((a,i)=>gl.bindAttribLocation(p,i,a));gl.linkProgram(p);const u={},n=gl.getProgramParameter(p,gl.ACTIVE_UNIFORMS)||0;for(let i=0;i<n;i++){const a=gl.getActiveUniform(p,i).name;u[a]=gl.getUniformLocation(p,a)}return{p,u}};
  function build(){
    P.spr=prog(`attribute vec3 p;attribute vec2 t;attribute vec4 c;attribute vec3 k;uniform mat4 M;uniform vec3 eye;uniform vec2 fr;varying vec2 vt;varying vec4 vc;varying vec3 vk;varying float vf;
      void main(){gl_Position=M*vec4(p,1.);vt=t;vc=c;vk=k;vf=clamp((distance(p,eye)-fr.x)/(fr.y-fr.x),0.,1.)*k.z;}`,
     `varying vec2 vt;varying vec4 vc;varying vec3 vk;varying float vf;uniform sampler2D A,B,N,K,D;uniform vec3 fog,rim;uniform float ms,sd,rk;uniform vec2 sc,ro;
      vec4 at(float g,vec2 t){return g<.5?texture2D(A,t):g<1.5?texture2D(B,t):texture2D(D,t);}
      void main(){float ad=step(3.5,vk.x),pg=vk.x-ad*4.;vec4 c=at(pg,vt);if(c.a<.01)discard;
      float g=texture2D(N,vt*9.).r;vec3 L=vc.rgb;if(ms>.5){vec4 m=texture2D(K,gl_FragCoord.xy*sc);L=L*(1.-m.a*sd)+m.rgb*1.6;}
      vec3 r=c.rgb*L*(.86+.28*g);if(ms<.5&&ad<.5&&vk.z>.5){float e=c.a*(1.-at(pg,vt+ro).a);r+=rim*(rk*e*vc.g);}r=mix(r,(vk.y>0.?vec3(1.,.95,.84):vec3(.86,.1,.16))*c.a,abs(vk.y));r=mix(r,fog*c.a,vf);
      gl_FragColor=vec4(r*vc.a,c.a*vc.a*(1.-ad));}`,['p','t','c','k']);
    P.sha=prog(`attribute vec3 p;attribute vec2 t;uniform mat4 M;varying vec2 vt;varying float pg;void main(){gl_Position=M*vec4(p.x,0.,p.y,1.);vt=t;pg=p.z;}`,
     `varying vec2 vt;varying float pg;uniform sampler2D A,B,D;void main(){float a=pg<.5?texture2D(A,vt).a:pg<1.5?texture2D(B,vt).a:texture2D(D,vt).a;gl_FragColor=vec4(0.,0.,0.,smoothstep(.3,.6,a));}`,['p','t']);
    P.lig=prog(`attribute vec3 p;attribute vec2 t;attribute vec4 c;uniform mat4 M;varying vec2 vt;varying vec3 vc;void main(){gl_Position=M*vec4(p,1.);vt=t;vc=c.rgb;}`,
     `varying vec2 vt;varying vec3 vc;void main(){float d=max(0.,1.-dot(vt,vt));float s=d*d*.55+step(.62,d)*.12+step(.3,d)*.07+step(.08,d)*.05*0.;gl_FragColor=vec4(vc*s,0.);}`,['p','t','c']);
    P.gnd=prog(`attribute vec3 p;attribute vec2 t;uniform mat4 M;uniform vec3 eye;uniform vec2 fr;varying vec2 vt,vw;varying float vf;void main(){gl_Position=M*vec4(p,1.);vt=t;vw=p.xz;vf=clamp((distance(p,eye)-fr.x)/(fr.y-fr.x),0.,1.);}`,
     `varying vec2 vt,vw;varying float vf;uniform sampler2D T,N,K;uniform vec3 amb,fog,scol;uniform vec2 sc;uniform float sd;
      void main(){vec4 c=texture2D(T,vt);if(c.a<.02)discard;vec4 m=texture2D(K,gl_FragCoord.xy*sc);float g=texture2D(N,vw*.42).r*.6+texture2D(N,vw*.13+.37).r*.4;
      vec3 L=amb*mix(vec3(1.),scol,m.a*sd)+m.rgb*1.7;vec3 r=c.rgb*L*(.8+.4*g);gl_FragColor=vec4(mix(r,fog*c.a,vf),c.a);}`,['p','t']);
    P.scr=prog(`attribute vec3 p;varying vec2 v;void main(){gl_Position=vec4(p.xy,0.,1.);v=p.xy;}`,
     `varying vec2 v;uniform vec3 a,b;uniform float m,vg;uniform sampler2D N;void main(){if(m<.5){float g=texture2D(N,v*vec2(1.3,1.)+.5).r;float q=v.y*.5+.5;q=floor(q*9.+g*.35)/9.;gl_FragColor=vec4(mix(b,a,clamp(q,0.,1.))*(.9+.2*g),1.);}else{float d=dot(v*vec2(.72,.78),v*vec2(.72,.78));float k=smoothstep(.45,1.35,d)*vg;gl_FragColor=vec4(a*k,k);}}`,['p']);
    buf=gl.createBuffer();ibuf=gl.createBuffer();const ix=new Uint16Array(MAXQ*6);for(let i=0;i<MAXQ;i++){const a=i*4;ix.set([a,a+1,a+2,a,a+2,a+3],i*6)}
    gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ibuf);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);
    const n=256,c=document.createElement('canvas');c.width=c.height=n;const x=c.getContext('2d'),im=x.createImageData(n,n);let s=77;const R=()=>(s=s*48271%2147483647)/2147483647;
    const base=new Float32Array(n*n);for(let o=0;o<3;o++){const q=[8,24,90][o],w=[.35,.3,.35][o],gr=Array.from({length:q*q},R);for(let j=0;j<n;j++)for(let i=0;i<n;i++){const u=i/n*q,v=j/n*q,a=u|0,b=v|0,fu=u-a,fv=v-b,g=(a,b)=>gr[(b%q)*q+a%q];base[j*n+i]+=w*((g(a,b)*(1-fu)+g(a+1,b)*fu)*(1-fv)+(g(a,b+1)*(1-fu)+g(a+1,b+1)*fu)*fv)}}
    for(let k=0;k<420;k++){let a=R()*n,b=R()*n,h=R()*6.3,v=(R()-.5)*.35;for(let q=0;q<14;q++){base[((b+n)%n|0)*n+((a+n)%n|0)]+=v;a+=Math.cos(h);b+=Math.sin(h);h+=(R()-.5)*.5}}
    for(let i=0;i<n*n;i++){const v=Math.max(0,Math.min(255,base[i]*255));im.data.set([v,v,v,255],i*4)}x.putImageData(im,0,0);grain=tex(c,true,true)}
  function tex(c,mip,rep){const t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL,true);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,c);
    const r=rep?gl.REPEAT:gl.CLAMP_TO_EDGE;gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,r);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,r);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.LINEAR);
    if(mip&&!(c.width&(c.width-1))&&!(c.height&(c.height-1))){gl.generateMipmap(gl.TEXTURE_2D);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR_MIPMAP_LINEAR)}else gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR);return t}
  function init(c){cv=c;gl=c.getContext('webgl',{alpha:false,antialias:false,powerPreference:'high-performance',preserveDrawingBuffer:!!window.KEEP});if(!gl)return false;build();
    c.addEventListener('webglcontextlost',e=>{e.preventDefault();lost=true});c.addEventListener('webglcontextrestored',()=>{lost=false;ftex=null;fw=0;build();if(G.onRestore)G.onRestore()});return true}
  function size(){const r=Math.min(2,devicePixelRatio||1)*q;const w=Math.round(innerWidth*r),h=Math.round(innerHeight*r);if(w!==W||h!==H||cv.width!==w){W=cv.width=w;H=cv.height=h}dpr=r;
    const a=Math.max(2,W>>1),b=Math.max(2,H>>1);if(a!==fw||b!==fh){fw=a;fh=b;if(ftex)gl.deleteTexture(ftex);ftex=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,ftex);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,a,b,0,gl.RGBA,gl.UNSIGNED_BYTE,null);for(const[k,v]of[[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE],[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR]])gl.texParameteri(gl.TEXTURE_2D,k,v);
      if(!fbo||!gl.isFramebuffer(fbo))fbo=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,fbo);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,ftex,0);gl.bindFramebuffer(gl.FRAMEBUFFER,null)}}
  let q=1;
  /** One atlas page: [list] of {n,w,h,ax,ay,f,s} in hundredths of a unit. */
  function page(i,list){const c=document.createElement('canvas');c.width=c.height=AT;const x=c.getContext('2d');list=list.map(d=>({...d,pw:Math.ceil(d.w*d.s)+6,ph:Math.ceil(d.h*d.s)+6})).sort((a,b)=>b.ph-a.ph);
    let X=0,Y=0,R=0;for(const d of list){if(X+d.pw>AT){X=0;Y+=R;R=0}if(!R)R=d.ph;if(Y+d.ph>AT)console.log('atlas '+i+' full at '+d.n+' '+Y);
      x.save();x.beginPath();x.rect(X+1,Y+1,d.pw-2,d.ph-2);x.clip();x.translate(X+3,Y+3);x.scale(d.s,d.s);d.f(x);x.restore();
      SP[d.n]={g:i,u0:(X+3)/AT,v0:(Y+3)/AT,u1:(X+3+d.w*d.s)/AT,v1:(Y+3+d.h*d.s)/AT,w:d.w/PX,h:d.h/PX,ax:d.ax/PX,ay:d.ay/PX};X+=d.pw}
    if(pages[i])gl.deleteTexture(pages[i]);pages[i]=tex(c,true);page['c'+i]=c;page['y'+i]=Y+R}
  function matrix(){const a=W/H,f=1/Math.tan(cam.fov/2),cp=Math.cos(cam.p),sp=Math.sin(cam.p),cy=Math.cos(cam.yaw),sy=Math.sin(cam.yaw),n=.5,z=90;
    const jx=cam.sh?(Math.random()-.5)*cam.sh:0,jy=cam.sh?(Math.random()-.5)*cam.sh:0;
    const F=[sy*cp,-sp,-cy*cp],R=[cy,0,sy],U=[sy*sp,cp,-cy*sp],T=[cam.x+jx,cam.y+jy,cam.z];eye=[T[0]-F[0]*cam.d,T[1]-F[1]*cam.d,T[2]-F[2]*cam.d];
    const dt=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],fx=f/a,A=(z+n)/(n-z),B=2*z*n/(n-z),rx=-dt(R,eye),uy=-dt(U,eye),fz=dt(F,eye);
    for(let i=0;i<3;i++){M[i*4]=R[i]*fx;M[i*4+1]=U[i]*f;M[i*4+2]=-F[i]*A;M[i*4+3]=F[i]}M[12]=rx*fx;M[13]=uy*f;M[14]=fz*A+B;M[15]=-fz}
  const project=(x,y,z)=>{const w=M[3]*x+M[7]*y+M[11]*z+M[15];return[(M[0]*x+M[4]*y+M[8]*z+M[12])/w*.5*innerWidth+innerWidth/2,innerHeight/2-(M[1]*x+M[5]*y+M[9]*z+M[13])/w*.5*innerHeight,w]};
  // ---- the plate that is being put together
  let X0=0,Y0=0,Z0=0,cyw=1,syw=0,cl=1,sl=0,cur=null,L=[1,1,1],shx=0,shz=0,castS=true,fogK=1,flatL=false;
  function begin(){nq=ns=nf=np=0;env.lights.length=0;size();matrix()}
  function lightAt(x,z,o){let r=env.amb[0],g=env.amb[1],b=env.amb[2],bx=0,bz=0,bw=0;for(const l of env.lights){const dx=x-l.x,dz=z-l.z,d=dx*dx+dz*dz,R=l.r*l.r;if(d<R){const k=(1-d/R),f=k*k*l.i;r+=l.c[0]*f;g+=l.c[1]*f;b+=l.c[2]*f;if(f>bw&&d>.05){bw=f;const q=1/Math.sqrt(d);bx=dx*q;bz=dz*q}}}o[0]=Math.min(r,1.5);o[1]=Math.min(g,1.5);o[2]=Math.min(b,1.5);
    const k=Math.min(1,bw*1.6*env.night);shx=env.sx*(1-k)+bx*.95*k;shz=env.sz*(1-k)+bz*.8*k}
  /** Starts a plate: base, turn about the upright line, lean back, sort offset. */
  function plate(x,y,z,yaw,lean,o){if(np>=plates.length)return;if(cur)cur.n=nq-cur.s;cur=plates[np++];cur.s=nq;cur.n=0;cur.k=z+(o&&o.k||0);X0=x;Y0=y;Z0=z;yaw=yaw||0;lean=lean===undefined?-.16:lean;cyw=Math.cos(yaw);syw=Math.sin(yaw);cl=Math.cos(lean);sl=Math.sin(lean);lightAt(x,z,L);castS=!(o&&o.ns);fogK=o&&o.nf?0:1;flatL=!!(o&&o.full);if(flatL){L[0]=L[1]=L[2]=1}}
  // a piece: local 2D transform (a b c d e f), as the canvas has it but y up
  const I=[1,0,0,1,0,0];
  function part(n,m,o){const s=SP[n];if(!s||nq>=MAXQ)return;m=m||I;const x0=-s.ax,x1=s.w-s.ax,y1=s.ay,y0=s.ay-s.h,co=o||0,tr=co.t,a=co.a===undefined?1:co.a,lr=(tr?tr[0]:1)*(co.gl?co.gl:L[0]),lg=(tr?tr[1]:1)*(co.gl?co.gl:L[1]),lb=(tr?tr[2]:1)*(co.gl?co.gl:L[2]),k=s.g+(co.add?4:0),fl=co.f||0,gd=co.gl||co.add||flatL?0:1,B=env.bounce;
    let p=nq*4*FL;const zo=(co.z||0);
    for(let i=0;i<4;i++){const px=i===0||i===3?x0:x1,py=i<2?y0:y1,u=m[0]*px+m[2]*py+m[4],v=m[1]*px+m[3]*py+m[5];
      verts[p]=X0+u*cyw;verts[p+1]=Y0+v*cl;verts[p+2]=Z0+u*syw+v*sl+zo;verts[p+3]=i===0||i===3?s.u0:s.u1;verts[p+4]=i<2?s.v1:s.v0;const hk=gd?Math.max(0,Math.min(1,(v+Y0)*.62)):1,lo=(1-hk)*.42;verts[p+5]=lr*(1-lo+lo*B[0])*(gd?1+hk*.08:1);verts[p+6]=lg*(1-lo+lo*B[1])*(gd?1+hk*.05:1);verts[p+7]=lb*(1-lo+lo*B[2]);verts[p+8]=a;verts[p+9]=k;verts[p+10]=fl;verts[p+11]=fogK;p+=FL;
      if(castS&&!co.ns&&!co.add){const w=(ns*4+i)*5,h=Math.max(0,v*cl+Y0);shad[w]=X0+u*cyw+h*shx;shad[w+1]=Z0+u*syw+h*shz;shad[w+2]=s.g;shad[w+3]=verts[p-FL+3];shad[w+4]=verts[p-FL+4]}}
    if(castS&&!co.ns&&!co.add)ns++;nq++}
  /** Light that hangs in the air round a lamp, a spell, a fire. */
  function glow(x,y,z,r,c,a){if(G.lite)return;plate(x,y,z,0,-.3,{ns:1,nf:1,full:1,k:.3});part('blob',[r/.32,0,0,r/.32,0,0],{add:1,ns:1,t:c,a:a===undefined?.5:a})}
  /** A thing lying on the ground. */
  function lay(n,x,z,o){const s=SP[n];if(!s||nf>=1400)return;o=o||{};const r=o.r||0,c=Math.cos(r),q=Math.sin(r),sx=o.sx||1,sz=o.sz||sx,tr=o.t||[1,1,1],a=o.a===undefined?1:o.a,g=o.gl?o.gl:0,am=env.amb;let p=nf*4*FL;const y=o.y||.01;
    for(let i=0;i<4;i++){const px=(i===0||i===3?-s.ax:s.w-s.ax)*sx,pz=(i<2?s.h-s.ay:-s.ay)*sz;flat[p]=x+px*c-pz*q;flat[p+1]=y;flat[p+2]=z+px*q+pz*c;flat[p+3]=i===0||i===3?s.u0:s.u1;flat[p+4]=i<2?s.v1:s.v0;flat[p+5]=tr[0]*(g||am[0]);flat[p+6]=tr[1]*(g||am[1]);flat[p+7]=tr[2]*(g||am[2]);flat[p+8]=a;flat[p+9]=s.g+(o.add?4:0);flat[p+10]=o.f||0;flat[p+11]=1;p+=FL}nf++}
  const attr=(l,st)=>{let o=0;for(let i=0;i<4;i++){if(i<l.length){gl.enableVertexAttribArray(i);gl.vertexAttribPointer(i,l[i],gl.FLOAT,false,st*4,o*4);o+=l[i]}else gl.disableVertexAttribArray(i)}};
  const bind=(u,t,n)=>{gl.activeTexture(gl.TEXTURE0+n);gl.bindTexture(gl.TEXTURE_2D,t);gl.uniform1i(u,n)};
  const use=p=>{gl.useProgram(p.p);if(p.u.M)gl.uniformMatrix4fv(p.u.M,false,M);if(p.u.eye)gl.uniform3fv(p.u.eye,eye);if(p.u.fr)gl.uniform2f(p.u.fr,env.f0,env.f1);if(p.u.fog)gl.uniform3fv(p.u.fog,env.fog);if(p.u.sc)gl.uniform2f(p.u.sc,1/W,1/H);return p.u};
  const grounds=[];
  function end(){if(cur)cur.n=nq-cur.s;cur=null;if(lost)return;gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ibuf);gl.bindBuffer(gl.ARRAY_BUFFER,buf);gl.disable(gl.DEPTH_TEST);gl.enable(gl.BLEND);
    // mask: shadows in alpha, lamps in colour
    gl.bindFramebuffer(gl.FRAMEBUFFER,fbo);gl.viewport(0,0,fw,fh);gl.clearColor(0,0,0,0);gl.clear(gl.COLOR_BUFFER_BIT);
    let u=use(P.sha);bind(u.A,pages[0],0);bind(u.B,pages[1]||pages[0],1);bind(u.D,pages[2]||pages[0],2);gl.blendFunc(gl.ZERO,gl.ONE_MINUS_SRC_ALPHA);gl.blendFuncSeparate(gl.ZERO,gl.ONE,gl.ONE,gl.ONE_MINUS_SRC_ALPHA);
    if(ns){gl.bufferData(gl.ARRAY_BUFFER,shad.subarray(0,ns*20),gl.DYNAMIC_DRAW);attr([3,2],5);gl.drawElements(gl.TRIANGLES,ns*6,gl.UNSIGNED_SHORT,0)}
    const ll=env.lights;if(ll.length){u=use(P.lig);const b=new Float32Array(ll.length*36);let p=0;for(const l of ll)for(let i=0;i<4;i++){const a=i===0||i===3?-1:1,c=i<2?1:-1;b[p++]=l.x+a*l.r;b[p++]=0;b[p++]=l.z+c*l.r;b[p++]=a;b[p++]=c;b[p++]=l.c[0]*l.i;b[p++]=l.c[1]*l.i;b[p++]=l.c[2]*l.i;b[p++]=1}gl.blendFunc(gl.ONE,gl.ONE);gl.bufferData(gl.ARRAY_BUFFER,b,gl.DYNAMIC_DRAW);attr([3,2,4],9);gl.drawElements(gl.TRIANGLES,ll.length*6,gl.UNSIGNED_SHORT,0)}
    gl.bindFramebuffer(gl.FRAMEBUFFER,null);gl.viewport(0,0,W,H);
    // backdrop
    const full=new Float32Array([-1,-1,0,1,-1,0,1,1,0,-1,1,0]);u=use(P.scr);gl.uniform3fv(u.a,env.sky1);gl.uniform3fv(u.b,env.sky0);gl.uniform1f(u.m,0);bind(u.N,grain,0);gl.disable(gl.BLEND);gl.bufferData(gl.ARRAY_BUFFER,full,gl.DYNAMIC_DRAW);attr([3],3);gl.drawElements(gl.TRIANGLES,6,gl.UNSIGNED_SHORT,0);gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);
    u=use(P.gnd);gl.uniform3fv(u.amb,env.amb);gl.uniform3f(u.scol,.42,.26,.52);gl.uniform1f(u.sd,Math.min(1,env.shade*2));bind(u.N,grain,1);bind(u.K,ftex,2);
    for(const g of grounds){bind(u.T,g.t,0);const y=g.y||0;gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([g.x0,y,g.z1,0,1,g.x1,y,g.z1,1,1,g.x1,y,g.z0,1,0,g.x0,y,g.z0,0,0]),gl.DYNAMIC_DRAW);attr([3,2],5);gl.drawElements(gl.TRIANGLES,6,gl.UNSIGNED_SHORT,0)}
    u=use(P.spr);bind(u.A,pages[0],0);bind(u.B,pages[1]||pages[0],1);bind(u.N,grain,2);bind(u.K,ftex,3);bind(u.D,pages[2]||pages[0],4);gl.uniform1f(u.sd,env.shade*.9);gl.uniform3fv(u.rim,env.rim);gl.uniform1f(u.rk,G.lite?0:env.rk);gl.uniform2f(u.ro,env.sx>0?-.0017:.0017,-.0021);
    if(nf){gl.uniform1f(u.ms,1);gl.bufferData(gl.ARRAY_BUFFER,flat.subarray(0,nf*48),gl.DYNAMIC_DRAW);attr([3,2,4,3],FL);gl.drawElements(gl.TRIANGLES,nf*6,gl.UNSIGNED_SHORT,0)}
    gl.uniform1f(u.ms,0);order.length=np;for(let i=0;i<np;i++)order[i]=plates[i];order.sort((a,b)=>a.k-b.k);let o=0;for(const p of order){if(!p.n)continue;out.set(verts.subarray(p.s*48,(p.s+p.n)*48),o);o+=p.n*48}
    if(o){gl.bufferData(gl.ARRAY_BUFFER,out.subarray(0,o),gl.DYNAMIC_DRAW);attr([3,2,4,3],FL);gl.drawElements(gl.TRIANGLES,o/8,gl.UNSIGNED_SHORT,0)}
    u=use(P.scr);gl.uniform3f(u.a,.05,.015,.08);gl.uniform1f(u.m,1);gl.uniform1f(u.vg,G.vig);bind(u.N,grain,0);gl.bufferData(gl.ARRAY_BUFFER,full,gl.DYNAMIC_DRAW);attr([3],3);gl.drawElements(gl.TRIANGLES,6,gl.UNSIGNED_SHORT,0);
    G.stat=[nq,ns,nf,np]}
  function ground(list){for(const g of grounds)gl.deleteTexture(g.t);grounds.length=0;for(const g of list)grounds.push({...g,t:tex(g.c,true)})}
  /** Where a finger on the screen meets the ground. */
  function pick(sx,sy){const nx=sx/innerWidth*2-1,ny=1-sy/innerHeight*2,a=W/H,t=Math.tan(cam.fov/2),cp=Math.cos(cam.p),sp=Math.sin(cam.p),cy=Math.cos(cam.yaw),s=Math.sin(cam.yaw),F=[s*cp,-sp,-cy*cp],R=[cy,0,s],U=[s*sp,cp,-cy*sp],d=F.map((f,i)=>f+R[i]*nx*t*a+U[i]*ny*t),k=-eye[1]/d[1];return[eye[0]+d[0]*k,eye[2]+d[2]*k]}
  return{init,page,begin,plate,part,lay,end,ground,project,pick,cam,env,SP,size,vig:.85,glow,lite:0,stat:[0,0,0,0],onRestore:null,get gl(){return gl},get aspect(){return innerWidth/innerHeight},set quality(v){q=v},get quality(){return q}}
})();
/** 2D transforms for hinged pieces, y up: turn about a point set in the parent's frame. */
const mat=(x,y,r,sx,sy)=>{const c=Math.cos(r||0),s=Math.sin(r||0);if(sx===undefined)sx=1;if(sy===undefined)sy=sx;return[c*sx,s*sx,-s*sy,c*sy,x,y]};
const mul=(a,b)=>[a[0]*b[0]+a[2]*b[1],a[1]*b[0]+a[3]*b[1],a[0]*b[2]+a[2]*b[3],a[1]*b[2]+a[3]*b[3],a[0]*b[4]+a[2]*b[5]+a[4],a[1]*b[4]+a[3]*b[5]+a[5]];
