/* What If It Rises: the painter. WebGL 2. The whole world is salt dough: pressed by thumbs, painted by hand, chipped at the edges, a little varnish on top.
   Nothing is read back from the card; the one texture is worked out as plain numbers. */
const V={add:(a,b)=>[a[0]+b[0],a[1]+b[1],a[2]+b[2]],sub:(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]],mul:(a,k)=>[a[0]*k,a[1]*k,a[2]*k],dot:(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],
  cross:(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],len:a=>Math.hypot(a[0],a[1],a[2]),norm(a){const l=Math.hypot(a[0],a[1],a[2])||1;return[a[0]/l,a[1]/l,a[2]/l]}};
const M4={mul(a,b){const o=new Float32Array(16);for(let c=0;c<4;c++)for(let r=0;r<4;r++)o[c*4+r]=a[r]*b[c*4]+a[4+r]*b[c*4+1]+a[8+r]*b[c*4+2]+a[12+r]*b[c*4+3];return o},
  persp(f,a,n,q){const t=1/Math.tan(f/2),o=new Float32Array(16);o[0]=t/a;o[5]=t;o[10]=(q+n)/(n-q);o[11]=-1;o[14]=2*q*n/(n-q);return o},
  ortho(s,n,f){const o=new Float32Array(16);o[0]=1/s;o[5]=1/s;o[10]=-2/(f-n);o[14]=-(f+n)/(f-n);o[15]=1;return o},
  look(e,c,u=[0,1,0]){const z=V.norm(V.sub(e,c)),x=V.norm(V.cross(u,z)),y=V.cross(z,x);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,-V.dot(x,e),-V.dot(y,e),-V.dot(z,e),1])}};
/* a turn: about y, then leaning by x and z */
const Q={yaw(y,p=0,r=0){const a=Math.sin(y/2),b=Math.cos(y/2),c=Math.sin(p/2),d=Math.cos(p/2),e=Math.sin(r/2),f=Math.cos(r/2);return Q.mul(Q.mul([0,a,0,b],[c,0,0,d]),[0,0,e,f])},
  mul:(a,b)=>[a[3]*b[0]+a[0]*b[3]+a[1]*b[2]-a[2]*b[1],a[3]*b[1]-a[0]*b[2]+a[1]*b[3]+a[2]*b[0],a[3]*b[2]+a[0]*b[1]-a[1]*b[0]+a[2]*b[3],a[3]*b[3]-a[0]*b[0]-a[1]*b[1]-a[2]*b[2]],
  /* from straight up to the way d */
  up(d){const q=[d[2],0,-d[0],1+d[1]],l=Math.hypot(...q)||1;return q.map(v=>v/l)}};

const GL_LIGHT=`
uniform vec3 uEye,uSun,uPl,uTintK;uniform float uR,uT,uSunK;uniform vec4 uWin;uniform highp sampler2DShadow uSh;uniform mat4 uShM;uniform float uBias;uniform sampler2D uTx;uniform vec4 uWarm[8];uniform vec4 uCold;
float shade(vec3 p,vec3 n){vec4 q=uShM*vec4(p+n*uBias*2.5,1.);vec3 c=q.xyz*.5+.5;vec2 e=abs(q.xy);float f=smoothstep(1.,.86,max(e.x,e.y));if(f<=0.||c.z>1.)return 1.;float s=0.;const float o=1.3/1536.;
 s+=texture(uSh,vec3(c.xy+vec2(-o,-o*.4),c.z-.0004));s+=texture(uSh,vec3(c.xy+vec2(o*.4,-o),c.z-.0004));s+=texture(uSh,vec3(c.xy+vec2(o,o*.4),c.z-.0004));s+=texture(uSh,vec3(c.xy+vec2(-o*.4,o),c.z-.0004));return mix(1.,s*.25,f);}
/* the window on the back wall, thrown along the light: x from, x to, y from, y to */
float pane(vec3 p){float t=(p.z+170.)/max(.05,-uSun.z);vec2 h=p.xy+uSun.xy*t*vec2(1.,1.);h=vec2(p.x+uSun.x*t,p.y+uSun.y*t);float b=1.5+t*.018;
 float i=smoothstep(uWin.x-b,uWin.x+b,h.x)*smoothstep(uWin.y+b,uWin.y-b,h.x)*smoothstep(uWin.z-b,uWin.z+b,h.y)*smoothstep(uWin.w+b,uWin.w-b,h.y);
 float mx=(uWin.x+uWin.y)*.5,my=mix(uWin.z,uWin.w,.62);i*=1.-.85*smoothstep(3.+b,3.-b*.6,abs(h.x-mx));i*=1.-.85*smoothstep(3.+b,3.-b*.6,abs(h.y-my));return i;}
vec3 warms(vec3 p){vec3 c=vec3(0.);for(int i=0;i<8;i++){vec4 w=uWarm[i];if(w.w<=0.)continue;float d=length(p.xz-w.xy)/w.w;c+=vec3(1.,.42,.1)*w.z*pow(max(0.,1.-d*.8),2.)*(.9+.1*sin(uT*3.+float(i)*2.+p.x*.1))*exp(-max(0.,p.y)/w.w);}return c;}
vec3 lit(vec3 al,vec3 n,vec3 p,float ao,float gloss){float s=shade(p,n),nl=dot(n,uSun);float k=smoothstep(-.12,.85,nl)*s;float w=pane(p);vec3 v=normalize(uEye-p);
 vec3 fillD=normalize(vec3(-.25,.55,.8));float fl=.5+.5*dot(n,fillD);
 vec3 c=al*(mix(vec3(.36,.31,.35),vec3(.74,.69,.65),fl)*ao);
 c+=al*vec3(1.,.83,.6)*k*.42;
 c+=al*vec3(1.32,1.02,.62)*k*w*.56*uSunK;
 c+=al*warms(p)*(.45+.55*max(0.,n.y))*.62;
 c+=al*vec3(.2,.34,.5)*uCold.z*pow(max(0.,1.-length(p.xz-uCold.xy)/uCold.w),1.4)*.6;
 vec3 h=normalize(v+uSun);float sp=pow(max(0.,dot(n,h)),mix(14.,60.,gloss));c+=vec3(1.,.9,.72)*sp*k*(.10+.55*gloss)*(.5+w);
 vec3 h2=normalize(v+fillD);c+=vec3(.9,.95,1.)*pow(max(0.,dot(n,h2)),40.)*.16*gloss*ao;
 float rim=pow(1.-max(0.,dot(n,v)),3.);c+=al*vec3(1.,.82,.6)*rim*.24*(.4+.6*s);return c;}
vec3 haze(vec3 c,vec3 p){float d=length(p-uEye),f=(1.-exp(-pow(d/(uR*46.+150.),1.7)))*.62;vec3 v=(p-uEye)/d;return mix(c,mix(vec3(.60,.44,.34),vec3(1.,.80,.52),pow(max(0.,dot(v,normalize(uSun*vec3(1.,.5,1.)))),3.)),f);}
vec3 tone(vec3 c){c*=uTintK;c=1.22*c*(1.+c*.05)/(1.+c*.52);return pow(clamp(c,0.,1.),vec3(.92));}
vec3 bump(vec3 n,vec3 p,float h){vec3 dx=dFdx(p),dy=dFdy(p);vec3 a=cross(dy,n),b=cross(n,dx);float d=dot(dx,a);vec3 g=sign(d)*(dFdx(h)*a+dFdy(h)*b);return normalize(abs(d)*n-g+n*1e-12);}
`;
const GL_SRC={
 thing:[`layout(location=0)in vec3 aP;layout(location=1)in vec3 aN;layout(location=2)in vec4 aC;layout(location=3)in vec4 iA;layout(location=4)in vec4 iQ;layout(location=5)in vec4 iT;
uniform mat4 uVP;out vec3 vP,vN,vO,vON;out vec4 vC,vT;
vec3 qr(vec4 q,vec3 v){return v+2.*cross(q.xyz,cross(q.xyz,v)+q.w*v);}
void main(){vec3 p=qr(iQ,aP*iA.w)+iA.xyz;vP=p;vN=qr(iQ,aN);vO=aP;vON=aN;vC=aC;vT=iT;gl_Position=uVP*vec4(p,1.);}`,
 `in vec3 vP,vN,vO,vON;in vec4 vC,vT;uniform float uTS,uSz;out vec4 oC;
void main(){if(vT.a<.99){ivec2 q=ivec2(gl_FragCoord.xy)&3;int b=(q.x^q.y)*4+q.y*2+((q.x+q.y)&1);float d=(float((q.x*5+q.y*11+b)%16)+.5)/16.;if(d>vT.a)discard;}
 vec3 n=normalize(vN),a=abs(vON);vec2 uv=a.y>max(a.x,a.z)?vO.xz:a.x>a.z?vO.zy:vO.xy;uv=uv*uTS+vT.xy*0.;
 vec4 t=texture(uTx,uv+.13),t2=texture(uTx,uv*2.7+.4);int m=int(vC.a*255.+.5);
 vec3 al=vC.rgb*vC.rgb;float gloss=.25;
 if(m==1){vec3 c=vC.rgb*(1.15+.25*t.r+.12*sin(uT*5.));oC=vec4(tone(haze(c,vP)),1.);return;}
 if(m==2)gloss=.9;if(m==3)gloss=.65;if(m==4)gloss=.05;
 if(m==5){vec2 g=abs(fract(vec2(vP.x+vP.z,vP.y)/15.)-.5);float e=smoothstep(.47,.492,max(g.x,g.y));al=mix(al*(.9+.2*fract(sin(dot(floor(vec2(vP.x+vP.z,vP.y)/15.),vec2(12.9,78.2)))*43758.5)),vec3(.5,.42,.34),e);gloss=.8*(1.-e);}
 if(m==6){float w=texture(uTx,vec2(uv.x*.25,uv.y*2.2)).a;al*=.72+.5*w;gloss=.35;}
 al*=.80+.38*t.a;al=mix(al,al*vec3(1.08,.98,.84),t2.r*.5);
 float chip=smoothstep(.72,.78,t2.r*.62+t.r*.30+t2.g*.10);al=mix(al,vec3(.80,.60,.36),chip*.75*step(float(m),4.5));
 float hgt=(t.r*.55+t.b*.30+t2.g*.10-chip*.05)*uSz*.085;if(m==2||m==5)hgt*=.45;
 n=bump(n,vP,hgt);float y=vP.y/max(uSz,.001);float ao=mix(.52,1.,smoothstep(-.05,.55,y))*(.80+.28*t.r);
 al=mix(al,al*vec3(.62,.42,.28),(1.-smoothstep(.0,.35,y))*.45);
 al=mix(al,vec3(1.,.96,.88),vT.b);
 oC=vec4(tone(haze(lit(al,n,vP,ao,gloss),vP)),1.);}`],
 depth:[`layout(location=0)in vec3 aP;layout(location=3)in vec4 iA;layout(location=4)in vec4 iQ;uniform mat4 uVP;vec3 qr(vec4 q,vec3 v){return v+2.*cross(q.xyz,cross(q.xyz,v)+q.w*v);}void main(){gl_Position=uVP*vec4(qr(iQ,aP*iA.w)+iA.xyz,1.);}`,`void main(){}`],
 floor:[`layout(location=0)in vec3 aP;uniform mat4 uVP;out vec3 vP;void main(){vP=aP;gl_Position=uVP*vec4(aP,1.);}`,
 `in vec3 vP;out vec4 oC;uniform float uLv;
vec4 tl(vec2 p){/* a cement tile of our own: a cog of eight petals, a ring, corners that meet as a small rose */
 vec2 id=floor(p/26.),q=(fract(p/26.)-.5)*2.;float od=mod(id.x+id.y,2.);float r=length(q),a=atan(q.y,q.x);float pet=.56+.13*cos(a*8.);vec2 c=abs(q)-1.;float cr=length(c),ca=atan(c.y,c.x);
 vec3 cream=vec3(.70,.565,.375),teal=vec3(.10,.29,.29),brick=vec3(.50,.16,.085),ink=vec3(.13,.09,.085),och=vec3(.66,.38,.10);
 vec3 A=mix(cream,cream*.93,od),c1=mix(teal,brick,od),c2=mix(brick,teal,od);float w=.012;vec3 o=A;
 o=mix(o,c1,smoothstep(pet+w,pet-w,r));o=mix(o,A,smoothstep(.40+w,.40-w,r));o=mix(o,och,smoothstep(.31+w,.31-w,r));o=mix(o,ink,smoothstep(.13+w,.13-w,r));
 float f=.34+.09*cos(ca*4.);o=mix(o,c2,smoothstep(f+w,f-w,cr));o=mix(o,A,smoothstep(.17+w,.17-w,cr));
 float dg=abs(abs(q.x)+abs(q.y)-1.);o=mix(o,ink,smoothstep(.032+w,.032-w,dg)*step(.36,cr)*step(.7,r));
 float g=max(abs(q.x),abs(q.y));float gr=smoothstep(.972,.984,g);return vec4(o*(.9+.2*fract(sin(dot(id,vec2(41.3,17.9)))*9438.1)),gr);}
void main(){vec2 p=vP.xz;vec4 k=tl(p+texture(uTx,p/90.).rg*.5);
 float l=floor(uLv),f=uLv-l,s0=exp2(-l),s1=s0*.5;vec4 a=texture(uTx,p*s0*.16),b=texture(uTx,p*s1*.16+.0),t=mix(a,b,f);vec4 big=texture(uTx,p/140.),mid=texture(uTx,p/31.+.3);
 vec3 al=k.rgb*(.78+.40*t.a)*(.84+.3*mid.a);float wear=smoothstep(.56,.74,mid.r*.6+big.r*.45);al=mix(al,al*.5+vec3(.34,.25,.16),wear*.5);
 al=mix(al,vec3(.20,.145,.11)*(.7+.6*t.g),k.a);
 float fl=smoothstep(.52,.80,big.g*.35+mid.g*.3+texture(uTx,p/11.).r*.45)*smoothstep(78.,10.,length(p-vec2(-60.,-92.)));fl=max(fl,smoothstep(.60,.72,t.g*.55+mid.r*.5)*.22);al=mix(al,vec3(.80,.73,.61),fl*.72);
 float h=(t.r*.55+t.b*.16+t.g*.04)*uR*.075-k.a*.4+fl*uR*.03;vec3 n=bump(vec3(0.,1.,0.),vP,h);
 float d=length(p-uPl.xz)/uR;float ao=1.-.62*smoothstep(1.55,.55,d);ao*=.86+.22*t.r;
 ao*=mix(.42,1.,smoothstep(-128.,-88.,p.y))*mix(.6,1.,smoothstep(210.,175.,abs(p.x)));
 float gl=.34*(1.-fl)*(1.-k.a);
 vec3 c=lit(al,n,vP,ao,gl);
 for(int i=0;i<8;i++){vec4 w=uWarm[i];if(w.w<=0.)continue;float q=length(p-w.xy)/w.w;float an=atan(p.y-w.y,p.x-w.x);float e=smoothstep(.06,.0,abs(q-1.-.03*sin(an*9.+uT*1.3)));c+=vec3(1.,.5,.16)*e*.42*w.z*(.6+.4*sin(an*22.-uT*1.2));}
 oC=vec4(tone(haze(c,vP)),1.);}`],
 dough:[`layout(location=0)in vec3 aP;uniform mat4 uVP;uniform vec4 uBody,uMv,uSt;uniform float uT,uFat;out vec3 vP,vN,vO;
/* uBody: place and size; uMv: lean x z, way it looks, pulse; uSt: stretch along x z, how much, flatness */
float ns(vec3 p){return sin(p.x*3.1+uT*1.7)*sin(p.y*2.7+uT*1.3+1.)*sin(p.z*3.3-uT*1.5+2.);}
vec3 sh(vec3 p){vec3 q=p;float lo=smoothstep(.5,-.7,p.y);q*=1.+.055*ns(p)+uFat*.10*abs(sin(p.x*5.3+1.)*sin(p.y*4.7)*sin(p.z*5.1+2.))+uMv.w*.06*sin(p.y*7.-uT*16.);
 q.xz*=1.+.17*lo*(1.+uSt.w);q.y=q.y<0.?q.y*.46:q.y*(1.-.10*uSt.w);q.y+=.44;q.y=max(q.y,.0);
 float u=max(0.,q.y);q.xz+=uMv.xy*(u-.25)*.42;float al=dot(q.xz,uSt.xy);q.xz+=uSt.xy*al*uSt.z;vec2 pr=vec2(-uSt.y,uSt.x);q.xz-=pr*dot(q.xz,pr)*uSt.z*.34;q.y*=1.-uSt.z*.26;return q;}
void main(){vec3 n=aP,t=normalize(abs(n.y)<.9?cross(n,vec3(0.,1.,0.)):cross(n,vec3(1.,0.,0.))),b=cross(n,t);vec3 p=sh(n),p1=sh(normalize(n+t*.06)),p2=sh(normalize(n+b*.06));vec3 nn=cross(p1-p,p2-p);nn=dot(nn,n)<0.?-nn:nn;vN=normalize(nn+n*1e-5);vO=n;vP=uBody.xyz+p*uBody.w;gl_Position=uVP*vec4(vP,1.);}`,
 `in vec3 vP,vN,vO;uniform vec4 uMv;uniform float uMouth,uHeat,uHurt,uBrown;out vec4 oC;
void main(){vec3 n=normalize(vN),o=normalize(vO);vec3 w=abs(o);w/=w.x+w.y+w.z;
 vec4 t=texture(uTx,o.xz*.55)*w.y+texture(uTx,o.zy*.55+.3)*w.x+texture(uTx,o.xy*.55+.6)*w.z;vec4 t2=texture(uTx,o.xz*1.7+.1)*w.y+texture(uTx,o.zy*1.7)*w.x+texture(uTx,o.xy*1.7+.5)*w.z;
 vec3 al=vec3(.93,.76,.50);al=mix(al,vec3(.98,.91,.77),smoothstep(.45,.75,t.r*.6+t2.r*.4)*.6);al=mix(al,al*vec3(.93,.80,.60),smoothstep(.45,.8,t.r)*.5);
 float bub=smoothstep(.74,.80,t2.b*.7+t.r*.4);al=mix(al,al*vec3(.80,.66,.46),bub*.6);
 al=mix(al,vec3(.72,.38,.12),uBrown*smoothstep(.1,.9,o.y+t.r*.5)*.85);
 float c=cos(uMv.z),s=sin(uMv.z);vec3 f=vec3(o.x*c-o.z*s,o.y,o.x*s+o.z*c);/* f.z looks ahead */
 float mo=10.;if(f.z>0.)mo=length(vec2(f.x/(.30+.06*uMouth),(f.y-.04+f.x*f.x*-.55)/(.035+.27*uMouth)));
 float in_=smoothstep(1.05,.93,mo),lip=smoothstep(1.5,1.1,mo)*(1.-in_);
 n=bump(n,vP,(t.r*.62+t2.r*.10+t2.b*.05-bub*.16+lip*.45-in_*.6)*uR*.085);
 float y=(vP.y)/uR;float ao=mix(.55,1.,smoothstep(-.05,.5,y));
 vec3 col=lit(al,n,vP,ao,.55*(1.-in_));
 /* light goes a little way into dough */
 vec3 v=normalize(uEye-vP);col+=vec3(1.,.55,.25)*pow(max(0.,dot(-v,uSun)+.25),2.)*.16*(1.-abs(dot(n,v)));
 col=mix(col,vec3(.17,.045,.03)*(1.+.9*t.r),in_);col+=vec3(1.,.46,.12)*uHeat*(.06+.16*pow(1.-max(0.,dot(n,v)),2.));col=mix(col,vec3(.9,.25,.15),uHurt*.45);
 oC=vec4(tone(haze(col,vP)),1.);}`],
 doughz:null,
 pts:[`layout(location=0)in vec4 aP;layout(location=1)in vec4 aC;uniform mat4 uVP;uniform float uPx;out vec4 vC;void main(){gl_Position=uVP*vec4(aP.xyz,1.);gl_PointSize=clamp(aP.w*uPx/gl_Position.w,1.,220.);vC=aC;}`,
 `in vec4 vC;out vec4 oC;void main(){float d=length(gl_PointCoord-.5)*2.;float a=smoothstep(1.,.25,d)*vC.a;if(a<.004)discard;oC=vec4(vC.rgb*a,a);}`],
 ray:[`layout(location=0)in vec4 aP;uniform mat4 uVP;out vec3 vP;out float vA;void main(){vP=aP.xyz;vA=aP.w;gl_Position=uVP*vec4(aP.xyz,1.);}`,
 `in vec3 vP;in float vA;out vec4 oC;void main(){float n=texture(uTx,vec2(vP.x*.004+uT*.004,vP.y*.006-uT*.006)).r;vec3 v=normalize(uEye-vP);float a=vA*(.4+.9*n)*.20*uSunK;oC=vec4(vec3(1.,.78,.44)*a,a*.15);}`]};
GL_SRC.doughz=[GL_SRC.dough[0],'void main(){}'];

/* R lumps, G fine grain, B the ridges of a thumb here and there, A the drag of a brush; tiles without a seam */
function saltTexture(N=256){const d=new Uint8Array(N*N*4);let s=7;const rnd=()=>(s=(s*16807)%2147483647)/2147483647;
  const lay=(c)=>{const g=new Float32Array(c*c);for(let i=0;i<g.length;i++)g[i]=rnd();return(x,y)=>{x=x/N*c;y=y/N*c;let a=Math.floor(x),b=Math.floor(y),u=x-a,v=y-b;u=u*u*(3-2*u);v=v*v*(3-2*v);const A=(a%c+c)%c,B=(b%c+c)%c,C=(A+1)%c,D=(B+1)%c;return(g[B*c+A]*(1-u)+g[B*c+C]*u)*(1-v)+(g[D*c+A]*(1-u)+g[D*c+C]*u)*v}};
  const a=lay(6),b=lay(13),c=lay(29),e=lay(61),f=lay(128),w=lay(5),w2=lay(9);
  const th=[];for(let i=0;i<7;i++)th.push([rnd()*N,rnd()*N,N*(.07+rnd()*.05),rnd()*6.3]);
  const br=new Float32Array(N*N);{const l1=lay(64),l2=lay(4),l3=lay(128);for(let y=0;y<N;y++)for(let x=0;x<N;x++){const q=l2(x,y)*14;br[y*N+x]=l1(x*.06+N*.5*0,y+q)*.55+l3((x*.13)|0,y+q)*.45}for(let y=0;y<N;y++)for(let x=0;x<24;x++){const k=x/24;br[y*N+x]=br[y*N+x]*k+br[y*N+(N-24+x)]*(1-k)*.5+(1-k)*.25}}
  for(let y=0;y<N;y++)for(let x=0;x<N;x++){const i=(y*N+x)*4;const l=a(x,y)*.45+b(x,y)*.28+c(x,y)*.18+e(x,y)*.09,g=c(x,y)*.25+e(x,y)*.35+f(x,y)*.4;let p=.5;
    for(const t of th){let dx=x-t[0],dy=y-t[1];dx-=Math.round(dx/N)*N;dy-=Math.round(dy/N)*N;const q=Math.hypot(dx,dy*.72)/t[2];if(q<1){const r=Math.hypot(dx+Math.sin(t[3])*3+w2(x,y)*5,(dy+Math.cos(t[3])*3)*.72);p+=(Math.sin(r*1.55)*.42-.18)*(1-q*q)}}
    d[i]=255*Math.min(1,Math.max(0,(l-.5)*1.7+.5));d[i+1]=255*Math.min(1,Math.max(0,(g-.5)*1.6+.5));d[i+2]=255*Math.min(1,Math.max(0,p));d[i+3]=255*Math.min(1,Math.max(0,(br[y*N+x]-.5)*1.5+.5))}
  return d}

/** The painter: [kinds] is what stands in the room, each {mesh,size}; frame(o) draws it all. */
function Painter(gl,SH=1536){const P={};const comp=(t,s)=>{const o=gl.createShader(t);gl.shaderSource(o,s);gl.compileShader(o);if(!gl.getShaderParameter(o,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(o)||'shader');return o};
  for(const k in GL_SRC){const H='#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;\n',[v,f]=GL_SRC[k],p=gl.createProgram();const z=k==='depth'||k==='doughz';gl.attachShader(p,comp(gl.VERTEX_SHADER,H+v));gl.attachShader(p,comp(gl.FRAGMENT_SHADER,H+(z||k==='pts'?'':GL_LIGHT)+f));gl.linkProgram(p);if(!gl.getProgramParameter(p,gl.LINK_STATUS))throw Error(k+gl.getProgramInfoLog(p));const u={},n=gl.getProgramParameter(p,gl.ACTIVE_UNIFORMS);for(let i=0;i<n;i++){const a=gl.getActiveUniform(p,i).name.replace('[0]','');u[a]=gl.getUniformLocation(p,a)}P[k]={p,u}}
  const tx=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,tx);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,256,256,0,gl.RGBA,gl.UNSIGNED_BYTE,saltTexture());gl.generateMipmap(gl.TEXTURE_2D);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR_MIPMAP_LINEAR);const an=gl.getExtension('EXT_texture_filter_anisotropic');if(an)gl.texParameterf(gl.TEXTURE_2D,an.TEXTURE_MAX_ANISOTROPY_EXT,4);
  const sh=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,sh);gl.texImage2D(gl.TEXTURE_2D,0,gl.DEPTH_COMPONENT32F,SH,SH,0,gl.DEPTH_COMPONENT,gl.FLOAT,null);for(const[a,b]of[[gl.TEXTURE_MIN_FILTER,gl.NEAREST],[gl.TEXTURE_MAG_FILTER,gl.NEAREST],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE],[gl.TEXTURE_COMPARE_MODE,gl.COMPARE_REF_TO_TEXTURE],[gl.TEXTURE_COMPARE_FUNC,gl.LEQUAL]])gl.texParameteri(gl.TEXTURE_2D,a,b);
  const fb=gl.createFramebuffer();gl.bindFramebuffer(gl.FRAMEBUFFER,fb);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.DEPTH_ATTACHMENT,gl.TEXTURE_2D,sh,0);gl.drawBuffers([gl.NONE]);gl.readBuffer(gl.NONE);gl.bindFramebuffer(gl.FRAMEBUFFER,null);
  const K={};
  const buf=(t,d,u=gl.STATIC_DRAW)=>{const b=gl.createBuffer();gl.bindBuffer(t,b);gl.bufferData(t,d,u);return b};
  /** Makes a kind known: a mesh of Dough() and how big it is. */
  const add=(id,m,size)=>{const va=gl.createVertexArray();gl.bindVertexArray(va);buf(gl.ARRAY_BUFFER,new Float32Array(m.p));gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,3,gl.FLOAT,false,0,0);buf(gl.ARRAY_BUFFER,new Float32Array(m.n));gl.enableVertexAttribArray(1);gl.vertexAttribPointer(1,3,gl.FLOAT,false,0,0);buf(gl.ARRAY_BUFFER,new Uint8Array(m.c));gl.enableVertexAttribArray(2);gl.vertexAttribPointer(2,4,gl.UNSIGNED_BYTE,true,0,0);
    const cap=64,ib=buf(gl.ARRAY_BUFFER,new Float32Array(cap*12),gl.DYNAMIC_DRAW);for(let i=0;i<3;i++){gl.enableVertexAttribArray(3+i);gl.vertexAttribPointer(3+i,4,gl.FLOAT,false,48,i*16);gl.vertexAttribDivisor(3+i,1)}const big=m.p.length/3>65535;buf(gl.ELEMENT_ARRAY_BUFFER,big?new Uint32Array(m.i):new Uint16Array(m.i));gl.bindVertexArray(null);K[id]={va,ib,cap,n:m.i.length,size,big,d:new Float32Array(cap*12),c:0}};
  const F=(()=>{const va=gl.createVertexArray();gl.bindVertexArray(va);const p=[],i=[];const n=8;for(let z=0;z<=n;z++)for(let x=0;x<=n;x++)p.push(-212+424*x/n,0,-172+520*z/n);for(let z=0;z<n;z++)for(let x=0;x<n;x++){const a=z*(n+1)+x;i.push(a,a+n+1,a+1,a+1,a+n+1,a+n+2)}buf(gl.ARRAY_BUFFER,new Float32Array(p));gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,3,gl.FLOAT,false,0,0);buf(gl.ELEMENT_ARRAY_BUFFER,new Uint16Array(i));gl.bindVertexArray(null);return{va,n:i.length}})();
  const D=(()=>{const b=icos(4),va=gl.createVertexArray();gl.bindVertexArray(va);buf(gl.ARRAY_BUFFER,new Float32Array(b.p));gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,3,gl.FLOAT,false,0,0);buf(gl.ELEMENT_ARRAY_BUFFER,new Uint16Array(b.i));gl.bindVertexArray(null);return{va,n:b.i.length}})();
  const PT={va:gl.createVertexArray(),d:new Float32Array(400*8)};gl.bindVertexArray(PT.va);PT.b=buf(gl.ARRAY_BUFFER,PT.d,gl.DYNAMIC_DRAW);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,4,gl.FLOAT,false,32,0);gl.enableVertexAttribArray(1);gl.vertexAttribPointer(1,4,gl.FLOAT,false,32,16);
  const RY={va:gl.createVertexArray(),d:new Float32Array(24*4)};gl.bindVertexArray(RY.va);RY.b=buf(gl.ARRAY_BUFFER,RY.d,gl.DYNAMIC_DRAW);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,4,gl.FLOAT,false,16,0);gl.bindVertexArray(null);
  const put=(id,x,y,z,s,q,a=1,fl=0)=>{const k=K[id];if(!k)return;if(k.c>=k.cap){const n=new Float32Array(k.cap*24);n.set(k.d);k.d=n;k.cap*=2;k.grew=1}const o=k.c++*12,d=k.d;d[o]=x;d[o+1]=y;d[o+2]=z;d[o+3]=s;d[o+4]=q[0];d[o+5]=q[1];d[o+6]=q[2];d[o+7]=q[3];d[o+8]=0;d[o+9]=0;d[o+10]=fl;d[o+11]=a};
  const clear=()=>{for(const k in K)K[k].c=0};
  const all=(pr,z)=>{for(const id in K){const k=K[id];if(!k.c)continue;if(z){gl.bindBuffer(gl.ARRAY_BUFFER,k.ib);if(k.grew){gl.bufferData(gl.ARRAY_BUFFER,k.d,gl.DYNAMIC_DRAW);k.grew=0}else gl.bufferSubData(gl.ARRAY_BUFFER,0,k.d.subarray(0,k.c*12))}if(z&&k.flat)continue;if(pr.u.uTS){gl.uniform1f(pr.u.uTS,.42/k.size);gl.uniform1f(pr.u.uSz,k.size)}gl.bindVertexArray(k.va);gl.drawElementsInstanced(gl.TRIANGLES,k.n,k.big?gl.UNSIGNED_INT:gl.UNSIGNED_SHORT,0,k.c)}};
  const dough=(pr,o)=>{const b=o.body,u=pr.u;gl.uniform4f(u.uBody,b.x,b.y||0,b.z,b.r);gl.uniform4f(u.uMv,b.lx||0,b.lz||0,b.yaw||0,b.pulse||0);gl.uniform4f(u.uSt,b.sx||0,b.sz||1,b.st||0,b.flat||0);gl.uniform1f(u.uFat,b.fat||0);if(u.uT)gl.uniform1f(u.uT,o.t);if(u.uMouth){gl.uniform1f(u.uMouth,b.mouth||0);gl.uniform1f(u.uHeat,b.heat||0);gl.uniform1f(u.uHurt,b.hurt||0);gl.uniform1f(u.uBrown,b.brown||0)}gl.bindVertexArray(D.va);gl.drawElements(gl.TRIANGLES,D.n,gl.UNSIGNED_SHORT,0)};
  const wm=new Float32Array(32);
  function frame(o){const sun=o.sun,E=Math.min(o.reach,330),c=o.body?[o.body.x,0,o.body.z]:o.at;if(o.mid)c[0]=o.mid[0],c[2]=o.mid[2];
    let L=M4.look(V.add(c,V.mul(sun,420)),c,[0,0,-1]);/* steps of one dot, so that shadows do not crawl */{const st=2*E/SH;L[12]=Math.round(L[12]/st)*st;L[13]=Math.round(L[13]/st)*st}const SM=M4.mul(M4.ortho(E,10,860),L);
    gl.enable(gl.DEPTH_TEST);gl.disable(gl.BLEND);gl.disable(gl.CULL_FACE);gl.depthMask(true);
    gl.bindFramebuffer(gl.FRAMEBUFFER,fb);gl.viewport(0,0,SH,SH);gl.clear(gl.DEPTH_BUFFER_BIT);gl.enable(gl.POLYGON_OFFSET_FILL);gl.polygonOffset(1.6,3);
    gl.useProgram(P.depth.p);gl.uniformMatrix4fv(P.depth.u.uVP,false,SM);all(P.depth,1);if(o.body){gl.useProgram(P.doughz.p);gl.uniformMatrix4fv(P.doughz.u.uVP,false,SM);dough(P.doughz,o)}
    gl.disable(gl.POLYGON_OFFSET_FILL);gl.bindFramebuffer(gl.FRAMEBUFFER,o.to||null);gl.viewport(0,0,o.w,o.h);gl.clearColor(.52,.38,.29,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
    const R=o.body?o.body.r:8,VP=M4.mul(M4.persp(o.fov,o.w/o.h,Math.max(.12,(o.near||R)*.4),1100),M4.look(o.eye,o.at));
    for(let i=0;i<8;i++){const w=o.warm&&o.warm[i];wm.set(w?[w.x,w.z,w.k??1,w.r]:[0,0,0,0],i*4)}
    const use=k=>{const{p,u}=P[k];gl.useProgram(p);gl.uniformMatrix4fv(u.uVP,false,VP);if(u.uEye)gl.uniform3fv(u.uEye,o.eye);if(u.uSun)gl.uniform3fv(u.uSun,sun);if(u.uPl)gl.uniform3f(u.uPl,o.body?o.body.x:9999,0,o.body?o.body.z:0);if(u.uR)gl.uniform1f(u.uR,o.zoom||R);if(u.uT)gl.uniform1f(u.uT,o.t);if(u.uSunK)gl.uniform1f(u.uSunK,o.sunK??1);if(u.uWin)gl.uniform4f(u.uWin,...o.win);if(u.uTintK)gl.uniform3fv(u.uTintK,o.tint||[1,1,1]);if(u.uBias)gl.uniform1f(u.uBias,2*E/SH);if(u.uShM)gl.uniformMatrix4fv(u.uShM,false,SM);if(u.uWarm)gl.uniform4fv(u.uWarm,wm);if(u.uCold)gl.uniform4f(u.uCold,...(o.cold||[0,0,0,1]));if(u.uTx){gl.uniform1i(u.uTx,0)}if(u.uSh)gl.uniform1i(u.uSh,1);return P[k]};
    gl.activeTexture(gl.TEXTURE1);gl.bindTexture(gl.TEXTURE_2D,sh);gl.activeTexture(gl.TEXTURE0);gl.bindTexture(gl.TEXTURE_2D,tx);
    all(use('thing'),0);if(o.body)dough(use('dough'),o);
    const f=use('floor');gl.uniform1f(f.u.uLv,Math.log2((o.zoom||R)*1.5));gl.bindVertexArray(F.va);gl.drawElements(gl.TRIANGLES,F.n,gl.UNSIGNED_SHORT,0);
    gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);gl.depthMask(false);
    if(o.rays!==0){/* the light that stands in the room between the window and the floor */const W=o.win,d=RY.d;const lo=(x,y)=>{const t=y/sun[1];return[x-sun[0]*t,0.3,-169-sun[2]*t]};let n=0;for(const[x1,y1,x2,y2]of[[W[0],W[2],W[0],W[3]],[W[1],W[2],W[1],W[3]],[W[0],W[3],W[1],W[3]],[(W[0]+W[1])/2,W[2],(W[0]+W[1])/2,W[3]]]){const a=[x1,y1,-169],b=[x2,y2,-169],e=lo(x1,y1),g=lo(x2,y2);for(const[v,k]of[[a,.9],[b,.9],[g,.05],[a,.9],[g,.05],[e,.05]]){d.set([v[0],v[1],v[2],k],n*4);n++}}
      use('ray');gl.bindVertexArray(RY.va);gl.bindBuffer(gl.ARRAY_BUFFER,RY.b);gl.bufferSubData(gl.ARRAY_BUFFER,0,d);gl.drawArrays(gl.TRIANGLES,0,n)}
    if(o.pts&&o.pts.length){const n=Math.min(400,o.pts.length);for(let i=0;i<n;i++)PT.d.set(o.pts[i],i*8);const p=use('pts');gl.uniform1f(p.u.uPx,o.h/Math.tan(o.fov/2));gl.bindVertexArray(PT.va);gl.bindBuffer(gl.ARRAY_BUFFER,PT.b);gl.bufferSubData(gl.ARRAY_BUFFER,0,PT.d.subarray(0,n*8));gl.drawArrays(gl.POINTS,0,n)}
    gl.depthMask(true);gl.bindVertexArray(null);return VP}
  return{add,put,clear,frame,K,gl}}
