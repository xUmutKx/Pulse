'use strict';
/* The drawing: painted ground with brush marks in the light, grass, water, sky, and jellies one can look into. */
const GL={g:null,w:1,h:1,q:1,T:0,pg:{},ba:{},eye:[0,0,0],cam:{x:0,y:0,z:0,yaw:0,pitch:0,fov:1.15},pts:[],parts:[],draws:0};
const V3=`#version 300 es
precision highp float;precision highp int;precision highp sampler2D;
`;
const COMMON=`uniform vec3 eye,sunD,sunC,ambU,ambD,fogC,skyT;uniform float T,fogK,night;uniform sampler2D nz;uniform highp sampler2DShadow shm;uniform mat4 SM;uniform vec4 pl[6];uniform vec3 pc[6];
float shade(vec3 W,vec3 n){vec4 q=SM*vec4(W+n*.09,1.);vec3 s=q.xyz*.5+.5;vec2 e=abs(q.xy);float f=smoothstep(.8,.98,max(e.x,e.y));if(f>=1.||s.z>1.)return 1.;s.z-=.0012;float a=0.;const float r=.00055;a+=texture(shm,s+vec3(-r,-r,0.));a+=texture(shm,s+vec3(r,-r,0.));a+=texture(shm,s+vec3(-r,r,0.));a+=texture(shm,s+vec3(r,r,0.));return mix(a*.25,1.,f);}
vec3 lamps(vec3 W,vec3 n,float w){vec3 c=vec3(0.);for(int i=0;i<6;i++){vec3 d=pl[i].xyz-W;float l=length(d),k=max(0.,1.-l/pl[i].w);c+=pc[i]*k*k*max(0.,(dot(d/l,n)+w)/(1.+w));}return c;}
vec3 lit(vec3 alb,vec3 n,vec3 W,float str,float sh,float wrap){float d=smoothstep(-wrap,.72,dot(n,sunD)+(str-.5)*.5)*sh;vec3 a=mix(ambD,ambU,n.y*.5+.5);return alb*(a*(.82+.36*str)+sunC*d+lamps(W,n,.3));}
vec3 tone(vec3 c){c*=.60;c=mix(vec3(dot(c,vec3(.3,.59,.11))),c,1.05);c=max(c,0.);c=c*(2.51*c+.03)/(c*(2.43*c+.59)+.14);return pow(clamp(c,0.,1.),vec3(1./2.2));}
vec3 fogIt(vec3 c,vec3 W){vec3 v=W-eye;float d=length(v);v/=d;float f=1.-exp(-pow(d*fogK,1.7));f*=clamp(1.-(W.y-18.)*.012,.35,1.);vec3 fc=fogC+sunC*.10*pow(max(dot(v,sunD),0.),6.);return mix(c,fc,f);}
float brush(vec3 P,vec3 n,float s){vec3 a=abs(n);a=a*a;a/=a.x+a.y+a.z;return texture(nz,P.zy*s).g*a.x+texture(nz,P.xz*s).g*a.y+texture(nz,P.xy*s).g*a.z;}
vec3 skyAt(vec3 r){float y=r.y;vec3 c=mix(fogC,skyT,pow(clamp(y*1.25,0.,1.),.6));if(y<0.)c=mix(fogC,ambD*1.4,clamp(-y*2.,0.,1.));float s=max(dot(r,sunD),0.);return c+sunC*(.12*pow(s,8.)+.22*pow(s,90.));}
`;
const GROUND=`uniform sampler2D t0,t1;vec4 bil(sampler2D s,vec2 p){vec2 u=clamp((p+${WORLD.toFixed(1)})/${CELL.toFixed(8)},0.,${(GN-.001).toFixed(3)}),f=fract(u);ivec2 i=ivec2(u);return mix(mix(texelFetch(s,i,0),texelFetch(s,i+ivec2(1,0),0),f.x),mix(texelFetch(s,i+ivec2(0,1),0),texelFetch(s,i+ivec2(1,1),0),f.x),f.y);}
`;
const SRC={
land:[V3+GROUND+`uniform mat4 VP;out vec3 W,N,C;out vec4 K;void main(){int k=gl_VertexID;ivec2 i=ivec2(k%${GN+1},k/${GN+1});vec4 a=texelFetch(t0,i,0),b=texelFetch(t1,i,0);ivec2 m=ivec2(${GN});float s=${(CELL*2).toFixed(8)};
float l=texelFetch(t0,clamp(i-ivec2(1,0),ivec2(0),m),0).x,r=texelFetch(t0,clamp(i+ivec2(1,0),ivec2(0),m),0).x,d=texelFetch(t0,clamp(i-ivec2(0,1),ivec2(0),m),0).x,u=texelFetch(t0,clamp(i+ivec2(0,1),ivec2(0),m),0).x;
N=normalize(vec3(l-r,s,d-u));W=vec3(float(i.x)*${CELL.toFixed(8)}-${WORLD.toFixed(1)},a.x,float(i.y)*${CELL.toFixed(8)}-${WORLD.toFixed(1)});C=b.rgb;K=vec4(a.yzw,b.a);gl_Position=VP*vec4(W,1.);}`,
V3+COMMON+`in vec3 W,N,C;in vec4 K;out vec4 o;void main(){vec3 n=normalize(N);float b1=texture(nz,W.xz*.045).g,b2=texture(nz,W.zx*.19+.3).g,big=texture(nz,W.xz*.011).r,fine=texture(nz,W.xz*.55).a;float str=b1*.55+b2*.45;
vec3 g=C*(.62+.75*str)*(.8+.45*big);g=mix(g,g*vec3(1.16,1.04,.72),smoothstep(.52,.75,big));
vec3 dirt=mix(vec3(.20,.115,.06),vec3(.36,.235,.13),str)*(.85+.3*fine);float e=smoothstep(.35,.62,K.y+(b2-.5)*.55);vec3 c=mix(g,dirt,e);
float peb=texture(nz,W.xz*.31).b;c=mix(c,vec3(.27,.23,.19)*(.7+.5*fine),e*smoothstep(.085,.05,peb)*.75);
float st=1.-n.y;float rk=smoothstep(.24,.40,st+(b2-.5)*.22);float band=texture(nz,vec2(W.x*.02+W.z*.02,W.y*.23)).g;vec3 rock=mix(vec3(.045,.055,.08),vec3(.20,.205,.22),band*.8+b2*.3);rock=mix(rock,C*(.3+.5*band),.38);rock=mix(rock,C*(.5+.6*str),smoothstep(.5,.62,big*.6+b1*.5)*smoothstep(.62,.42,st));c=mix(c,rock,rk);
c=mix(c,vec3(.86,.92,1.)*(.86+.2*str),smoothstep(.3,.6,K.w+(b1-.5)*.5)*smoothstep(.42,.2,st));c*=1.-.5*K.z;
c=lit(c,n,W,str,shade(W,n),.18);o=vec4(tone(fogIt(c,W)),1.);}`],
prop:[V3+`layout(location=0)in vec3 p;layout(location=1)in vec3 n;layout(location=2)in vec4 c;layout(location=3)in vec4 a;layout(location=4)in vec4 b;layout(location=5)in vec4 d;layout(location=6)in vec4 ti;uniform mat4 VP;uniform float T;out vec3 W,N,C,O;out float X;flat out int K;
void main(){K=int(c.a*255.+.5);vec4 q=vec4(p,1.);if(K==7){float k=clamp(p.y-1.58,0.,1.);q.x+=sin(T*9.+p.y*7.+ti.a)*.12*k;q.z+=cos(T*7.3+p.y*6.+ti.a)*.1*k;q.y+=sin(T*13.+ti.a)*.06*k;}
W=vec3(dot(a,q),dot(b,q),dot(d,q));if(K==1){float s=sin(T*1.5+W.x*.3+W.z*.25)+.5*sin(T*3.7+W.x*1.1);W.xz+=vec2(.05,.035)*s*clamp((W.y-b.w)*.35,0.,1.6);}if(K==6)W.z+=sin(T*2.+W.x*1.6+W.y*2.)*.045*clamp(3.1-abs(p.y-1.),0.,1.);
N=normalize(vec3(dot(a.xyz,n),dot(b.xyz,n),dot(d.xyz,n)));O=p;C=pow(c.rgb,vec3(2.2))*ti.rgb;X=ti.a;gl_Position=VP*vec4(W,1.);}`,
V3+COMMON+`in vec3 W,N,C,O;in float X;flat in int K;out vec4 o;void main(){vec3 n=normalize(N),v=normalize(eye-W);float b=brush(W,n,K==4?.9:.34),f=texture(nz,W.xz*.7+W.y*.5).a;vec3 c=C;float sh=shade(W,n);
if(K==5){o=vec4(tone(fogIt(c*(1.6+.5*pow(max(dot(n,v),0.),2.)),W)),1.);return;}
if(K==10){vec3 g=c*mix(.35,2.6,clamp(night*1.3,0.,1.))*(.85+.3*b);o=vec4(tone(fogIt(lit(c*.5,n,W,b,sh,.2)+g,W)),1.);return;}
if(K==7){float k=clamp((O.y-1.58)/.75,0.,1.);vec3 g=mix(vec3(1.9,1.25,.35),c*1.9,smoothstep(0.,.55,k));g=mix(g,vec3(.9,.12,.03),smoothstep(.5,1.,k));g*=.85+.5*pow(max(dot(n,v),0.),1.5);o=vec4(tone(fogIt(g,W)),1.);return;}
if(K==8){float r=pow(1.-max(dot(n,v),0.),2.2);vec3 R=reflect(-v,n);float s=pow(max(dot(R,sunD),0.),70.)*sh;vec3 g=lit(c*.8,n,W,.5,mix(sh,1.,.4),.6)+c*.25*pow(max(dot(-v,sunD),0.),3.)*sunC;g=mix(g,skyAt(R)*.9+c*.15,r*.65);g+=sunC*s*1.1;float in1=texture(nz,O.xy*1.7+v.xy*.4).b;g+=c*.5*smoothstep(.2,.05,in1);o=vec4(tone(fogIt(g,W)),1.);return;}
float wrap=.18;if(K==1){c*=.68+.72*b;c=mix(c,c*vec3(1.35,1.2,.6),smoothstep(.6,.9,b)*.6);wrap=.5;c+=c*.35*pow(max(dot(-v,sunD),0.),4.)*sunC*sh;}
else if(K==2){float g=texture(nz,vec2(O.y+O.x*.3,O.z+O.x)*vec2(.35,1.9)+O.z*.1).g;c*=.62+.55*g+.25*f;}
else if(K==3){c*=.6+.55*b+.3*f;c=mix(c,c*vec3(.8,.95,.7),smoothstep(.55,.8,texture(nz,W.xz*.13+W.y*.1).r)*.5);}
else if(K==9){float g=texture(nz,vec2(atan(O.z,O.x)*1.5,O.y*3.)).g;c*=.55+.8*g;}
else if(K==6){c*=.75+.3*b+.25*texture(nz,O.xy*3.1).a;wrap=.5;}else if(K!=4)c*=.74+.5*b;
vec3 g=lit(c,n,W,b,sh,wrap);if(K==4){vec3 R=reflect(-v,n);float s=pow(max(dot(R,sunD),0.),34.)*sh;g=g*.55+skyAt(R)*c*1.25+sunC*s*.9*c*2.+c*.04;}
o=vec4(tone(fogIt(g,W)),1.);}`],
propS:[V3+`layout(location=0)in vec3 p;layout(location=3)in vec4 a;layout(location=4)in vec4 b;layout(location=5)in vec4 d;uniform mat4 VP;void main(){vec4 q=vec4(p,1.);gl_Position=VP*vec4(dot(a,q),dot(b,q),dot(d,q),1.);}`,V3+`void main(){}`],
jel:[V3+`layout(location=0)in vec3 p;layout(location=3)in vec4 a;layout(location=4)in vec4 b;layout(location=5)in vec4 d;layout(location=6)in vec4 ca;layout(location=7)in vec4 cb;layout(location=8)in vec4 pa;uniform mat4 VP;uniform float T;uniform vec3 eye;out vec3 W,N,O,E;out vec4 A,B,P;
void main(){float ph=pa.y,s=pa.x;vec3 q=p;float lo=smoothstep(-.3,-1.,p.y);q.y=mix(p.y,-.74,lo*.85);q.xz*=1.+.15*smoothstep(.25,-.75,p.y)-.05*smoothstep(.3,1.,p.y);
float w=sin(p.y*4.+T*5.+ph)*.016+sin(p.x*5.+T*3.3+ph)*.012;q+=p*w*(1.+abs(s)*5.);vec3 n=normalize(mix(vec3(p.x,p.y*.95+.05,p.z),vec3(0.,-1.,0.),lo*.7));
q.y=(q.y+.72)*(1.+s);q.xz*=1.-s*.45;n=normalize(vec3(n.x,n.y/(1.+s),n.z));vec4 h=vec4(q,1.);W=vec3(dot(a,h),dot(b,h),dot(d,h));N=normalize(vec3(dot(a.xyz,n),dot(b.xyz,n),dot(d.xyz,n)));
vec3 e=eye-vec3(a.w,b.w,d.w);float k=dot(a.xyz,a.xyz);k=max(k,1e-5);E=vec3(a.x*e.x+b.x*e.y+d.x*e.z,a.y*e.x+b.y*e.y+d.y*e.z,a.z*e.x+b.z*e.y+d.z*e.z)/k-vec3(0.,.72,0.);O=p;A=ca;B=cb;P=pa;gl_Position=VP*vec4(W,1.);}`,
V3+COMMON+`in vec3 W,N,O,E;in vec4 A,B,P;out vec4 o;
float cells(vec3 p,float s){return texture(nz,p.xy*s+p.z*s*.37+.13).b;}
vec3 kindDeep(float k,vec3 a){return k<.5?vec3(.42,.07,.004):k<1.5?vec3(.01,.11,.03):k<2.5?vec3(.07,.01,.22):k<3.5?vec3(.13,.004,.003):k<4.5?vec3(.02,.10,.42):vec3(.006,.004,.045);}
vec3 kindLight(float k){return k<.5?vec3(1.,.68,.17):k<1.5?vec3(.62,.92,.2):k<2.5?vec3(.9,.42,1.):k<3.5?vec3(1.,.36,.05):k<4.5?vec3(.85,.98,1.):vec3(.5,.52,1.);}
void main(){vec3 n=normalize(N),v=normalize(eye-W),vo=normalize(E-O);float nv=max(dot(n,v),0.),fr=pow(1.-nv,2.6);
float sw=B.a<-.5?0.:smoothstep(.44,.56,texture(nz,O.xy*.17+O.z*.11+.02*sin(T*.4+P.y)+P.y*.01).r);float k=mix(A.a,B.a,step(.5,sw));vec3 a=mix(A.rgb,B.rgb,sw),deep=mix(kindDeep(A.a,A.rgb),kindDeep(max(B.a,0.),B.rgb),sw),li=mix(kindLight(A.a),kindLight(max(B.a,0.)),sw);
// how far one looks through it, and the way the light comes through from behind
vec3 rd=normalize(-vo+O*-.35);float th=clamp(-dot(O,rd)*2.,0.,2.);float core=pow(th*.5,1.4);vec3 c=mix(mix(li,a,.35),a,smoothstep(.0,.42,core));c=mix(c,deep*1.5+a*.34,smoothstep(.4,1.,core)*.62);
// what swims inside
float bub=0.,sp=0.,star=0.;for(int i=1;i<5;i++){vec3 p=O+rd*th*(.16*float(i));p.y-=T*.018*float(1+i%2)+P.y;float q=cells(p,.17+.045*float(i));bub+=(smoothstep(.060,.050,q)*smoothstep(.022,.052,q)*.55+smoothstep(.02,.012,q)*.6)*(1.-.17*float(i))*step(float(i),2.5);sp+=pow(texture(nz,p.xy*.9+p.z).a,9.)*.6;star+=smoothstep(.024,.008,cells(p,.55+.16*float(i)))*(1.1-.2*float(i));}
float ed=cells(O*.8+rd*.12,.34);float g=0.;vec3 add=vec3(0.);
if(k<.5){c=mix(c,c*vec3(1.25,.8,.42),smoothstep(.13,.22,ed)*.45);add+=li*bub*.35;}else if(k<1.5){c=mix(c,vec3(.03,.2,.05),smoothstep(.62,.7,texture(nz,O.xy*.33+O.z*.2).r)*.6);add+=vec3(.7,1.,.3)*bub*.3;}
else if(k<2.5){float st=abs(sin(atan(O.z,O.x)*5.+O.y*1.2));c=mix(c,deep*1.8,smoothstep(.75,1.,st)*.35);add+=li*bub*.25;}
else if(k<3.5){float cr=smoothstep(.16,.24,ed);c=mix(c,vec3(.05,.008,.006),(1.-cr)*.55*smoothstep(.7,-.5,O.y));g=cr*.9+.35;add+=vec3(1.9,.5,.06)*g*(.35+.12*sin(T*2.+P.y))*(.35+core);}
else if(k<4.5){c=mix(c,vec3(.9,.97,1.),smoothstep(.17,.235,ed)*.55);add+=vec3(.8,.95,1.)*sp*.5;}else{add+=vec3(.16,.06,.42)*smoothstep(.4,.75,texture(nz,O.xy*.21+O.z*.15+T*.004).r)*1.1+vec3(.9,.92,1.)*(star*2.4)+li*fr*.35;}
float sh=mix(shade(W,n),1.,.25),b=texture(nz,O.xy*.3+.5).g;vec3 L=lit(c,n,W,mix(.5,b,.35),sh,.75);L+=c*li*sunC*pow(clamp(dot(-v,sunD)*.5+.5,0.,1.),3.)*(1.-core*.6)*.55*sh;L+=add*(k>2.5&&k<3.5||k>4.5?1.:dot(ambU+sunC*sh*.5,vec3(.4)));
// a ring of light low down, as in a glass of tea
float low=smoothstep(.1,-.65,O.y)*smoothstep(-1.,-.6,O.y);L+=li*low*(.10+.35*sh*max(sunD.y,0.))*dot(sunC,vec3(.33))*.9;
// its face
if(O.z>.15){float aa=atan(O.x,O.z),y=O.y-.06,px=fwidth(aa)+.003;float mo=P.z,bl=P.w;vec3 ink=deep*.16+.003;
 float ex=abs(aa)-.37;float ry=.17*(1.-.93*clamp(bl,0.,1.)),rx=.105;float d=length(vec2(ex/rx,(y-.1)/max(ry,.014)))-1.;float eye1=smoothstep(px/rx*1.2,-px/rx*1.2,d);L=mix(L,ink,eye1);
 float s1=length(vec2((ex*sign(aa)+.032)/.036,(y-.165)/.048))-1.,s2=length(vec2((ex*sign(aa)-.035)/.018,(y-.05)/.024))-1.;L=mix(L,vec3(1.2),(smoothstep(.25,-.1,s1)+.6*smoothstep(.3,-.2,s2))*step(bl,.4)*eye1);
 float ck=length(vec2((abs(aa)-.66)/.13,(y+.06)/.07));L=mix(L,L*vec3(1.15,.62,.55)+vec3(.10,.01,.012),smoothstep(1.,.2,ck)*.55);
 float m;if(mo<.5){float cy=-.075+2.6*aa*aa;m=smoothstep(px*1.6,-px,abs(y-cy)-.014)*step(abs(aa),.145);}
 else if(mo<1.5){vec2 q=vec2(aa/.15,(y+.03)/.15);float h=max(length(q)-1.,q.y*1.+.02);m=smoothstep(px*9.,-px*9.,h);L=mix(L,mix(vec3(.16,.006,.012),vec3(.75,.12,.12),smoothstep(.62,.4,length(vec2(aa/.11,(y+.155)/.075)))),m);m=0.;}
 else if(mo<2.5){float h=length(vec2(aa/.055,(y+.085)/.065))-1.;m=smoothstep(.22,-.22,h);}
 else{float cy=-.045-2.6*aa*aa;m=smoothstep(px*1.6,-px,abs(y-cy)-.014)*step(abs(aa),.13);float br=abs(y-.33-(abs(aa)-.37)*.55)-.018;m=max(m,smoothstep(px*1.6,-px,br)*step(abs(abs(aa)-.36),.13));}
 L=mix(L,ink,m);}
// wet skin
vec3 R=reflect(-v,n);L=mix(L,skyAt(R)*.8+li*.2,clamp(fr*.5+.02,0.,.6));float hs=pow(max(dot(R,sunD),0.),160.)*3.2+pow(max(dot(R,sunD),0.),22.)*.22;L+=sunC*hs*sh;float win=smoothstep(.80,.90,dot(R,normalize(vec3(-.35,.85,.3))));L=mix(L,skyT*.4+fogC*.9,win*.42);
L+=li*fr*.22*(ambU+sunC*.3);o=vec4(tone(fogIt(L,W)),1.);}`],
jelS:[V3+`layout(location=0)in vec3 p;layout(location=3)in vec4 a;layout(location=4)in vec4 b;layout(location=5)in vec4 d;layout(location=8)in vec4 pa;uniform mat4 VP;void main(){vec4 h=vec4(p*.97,1.);h.y=(max(h.y,-.72)+.72)*(1.+pa.x);h.xz*=1.-pa.x*.45;gl_Position=VP*vec4(dot(a,h),dot(b,h),dot(d,h),1.);}`,V3+`void main(){}`],
grass:[V3+GROUND+`uniform mat4 VP;uniform float T,gs;uniform int gn;uniform vec3 eye;uniform vec4 pu[4];out vec3 W,C;out float Y,S;float h1(vec2 p){p=fract(p*vec2(.1031,.1030));p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x);}
void main(){int id=gl_InstanceID,vi=gl_VertexID;vec2 g=vec2(id%gn,id/gn)-float(gn)*.5+floor(eye.xz/gs);float a=h1(g),b=h1(g+17.3),c=h1(g+41.7);vec2 P=(g+vec2(a,b))*gs;vec4 t=bil(t0,P),u=bil(t1,P);float R=float(gn)*gs*.5,d=length(P-eye.xz);float k=t.y*smoothstep(R,R*.6,d);if(c>k*1.25||k<.08){gl_Position=vec4(2.,2.,2.,1.);return;}
float l=mix(.16,.46,c)*(.55+.45*k)*(1.+.5*a);float y=vi==4?1.:vi>1?.55:0.,x=(vi==4?0.:(vi&1)==0?-1.:1.)*mix(.030,.020,y)*(1.+d*.06);float q=b*6.2832;vec2 dir=vec2(cos(q),sin(q));float w=sin(T*1.6+P.x*.35+P.y*.28)+.5*sin(T*3.3+P.x*1.2);vec2 o=dir*.28*l*y*y+vec2(.10,.06)*w*y*y*l;for(int i=0;i<4;i++){vec2 e=P-pu[i].xy;float z=length(e);o+=e/max(z,.05)*smoothstep(pu[i].z,0.,z)*y*.42*pu[i].w;}
vec3 p=vec3(P.x-dir.y*x+o.x,t.x+l*y*(1.-.3*length(o)),P.y+dir.x*x+o.y);W=p;Y=y;S=a;vec3 c0=u.rgb;C=mix(c0*.50,c0*vec3(1.18,1.14,.86),y)*(.72+.5*b);C=mix(C,C*vec3(1.45,1.12,.55),step(.88,a)*y);gl_Position=VP*vec4(p,1.);}`,
V3+COMMON+`in vec3 W,C;in float Y,S;out vec4 o;void main(){vec3 v=normalize(eye-W);vec3 n=normalize(vec3(sunD.x*.25,1.,sunD.z*.25));float sh=shade(W,n);vec3 c=lit(C*(.72+.5*Y),n,W,.45+.25*Y,sh,.3);c+=C*sunC*sh*.5*Y*pow(max(dot(-v,sunD),0.),3.);o=vec4(tone(fogIt(c,W)),1.);}`],
bloom:[V3+GROUND+`uniform mat4 VP;uniform float T,gs;uniform int gn;uniform vec3 eye;out vec3 W,C;out vec2 U;flat out float J;float h1(vec2 p){p=fract(p*vec2(.1031,.1030));p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x);}
void main(){int id=gl_InstanceID,vi=gl_VertexID;vec2 g=vec2(id%gn,id/gn)-float(gn)*.5+floor(eye.xz/gs);float a=h1(g+5.),b=h1(g+27.3),c=h1(g+61.7);vec2 P=(g+vec2(a,b))*gs;vec4 t=bil(t0,P);float R=float(gn)*gs*.5,d=length(P-eye.xz);float pa=h1(floor(P*.16));if(t.y<.55||c>.35+.5*pa||d>R){gl_Position=vec4(2.,2.,2.,1.);return;}
float l=.32+.3*c,z=(.075+.05*b)*smoothstep(R,R*.7,d)*(1.+d*.02);vec2 q=vec2(float(vi&1)*2.-1.,float(vi>>1)*2.-1.);float w=sin(T*1.6+P.x*.35+P.y*.28);vec3 f=normalize(vec3(eye.x-P.x,2.2,eye.z-P.y)),r=normalize(vec3(f.z,0.,-f.x)),up=cross(f,r);W=vec3(P.x+w*.05,t.x+l,P.y+w*.03)+(r*q.x+up*q.y)*z;U=q;J=a*6.28;float h=fract(pa*7.3);C=h<.3?vec3(.95,.9,.78):h<.55?vec3(.95,.55,.06):h<.78?vec3(.78,.16,.32):vec3(.36,.24,.85);gl_Position=VP*vec4(W,1.);}`,
V3+COMMON+`in vec3 W,C;in vec2 U;flat in float J;out vec4 o;void main(){float r=length(U),a=atan(U.y,U.x)+J;float e=.55+.42*abs(cos(a*2.5));if(r>e)discard;vec3 c=r<.24?vec3(.9,.5,.05):C*(.7+.5*r);float sh=shade(W,vec3(0.,1.,0.));c=lit(c,vec3(0.,1.,0.),W,.5,sh,.3);o=vec4(tone(fogIt(c,W)),1.);}`],
sky:[V3+`out vec2 U;void main(){U=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);gl_Position=vec4(U,.99999,1.);}`,
V3+COMMON+`in vec2 U;out vec4 o;uniform vec3 cr,cu,cf;uniform vec2 tn;uniform vec3 moonD;
float ridge(float a,float s,float q){return texture(nz,vec2(a*s/6.28318,q)).r;}
void main(){vec3 r=normalize(cf+cr*U.x*tn.x+cu*U.y*tn.y);vec3 c=skyAt(r);float az=atan(r.x,-r.z),y=r.y;
float s=dot(r,sunD);c+=sunC*(smoothstep(.9991,.9996,s)*6.);
if(night>.02&&y>0.){vec2 q=vec2(az*3.,y*4.5);float st=texture(nz,q*.9).a*texture(nz,q*.37+.5).a;float tw=.7+.3*sin(T*2.+az*90.);c+=vec3(.9,.95,1.)*smoothstep(.66,.78,st)*night*tw*1.3;c+=vec3(.10,.09,.22)*night*smoothstep(.45,.8,texture(nz,vec2(az*.3+y*.5,y*.6-az*.1)).r)*.6;
 float m=dot(r,moonD);vec3 mu=normalize(cross(moonD,vec3(0.,1.,0.)));float cu2=dot(normalize(moonD+mu*.016+vec3(0.,.008,0.)),r);c+=vec3(1.,.95,.8)*(smoothstep(.99945,.9996,m)*(1.-smoothstep(.9994,.99955,cu2))*2.+.12*pow(max(m,0.),300.))*night;}
// clouds laid on with a broad brush
if(y>.015){vec2 q=r.xz/(y+.16)*.085+T*.0011;float d=texture(nz,q).r*.62+texture(nz,q*2.7+.2).g*.38;float m=smoothstep(.50,.66,d)*smoothstep(.015,.16,y);float l=texture(nz,q+sunD.xz*.02).r;vec3 cc=mix(ambU*1.25+fogC*.4,sunC*.34+fogC*.65,clamp(.55+(d-l)*3.5,0.,1.));c=mix(c,cc,m*.82);}
// far ranges
for(int i=0;i<3;i++){float f=float(i);float h=(.30-.075*f)*(.45+ridge(az+f,4.+2.*f,.13+.27*f))-.055;h+=(ridge(az,22.,.6+.1*f)-.5)*.03;float m=smoothstep(h+.003,h-.003,y);vec3 mc=mix(fogC,mix(skyT,ambD,.5)*.62,.28+.16*f);float sn=smoothstep(h-.05-.03*ridge(az,40.,.9),h-.01,y)*(1.-f*.5);mc=mix(mc,fogC*.5+sunC*.18+.1*ambU,sn*.5*step(f,1.5));c=mix(c,mc,m);}
o=vec4(tone(c),1.);}`],
water:[V3+`uniform mat4 VP;uniform vec4 wp;out vec3 W;void main(){vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1))*2.-1.;W=vec3(wp.x+q.x*wp.w,wp.y,wp.z+q.y*wp.w);gl_Position=VP*vec4(W,1.);}`,
V3+COMMON+GROUND+`in vec3 W;out vec4 o;uniform vec3 wa,wb;uniform float hot;void main(){float dp=W.y-bil(t0,W.xz).x;if(dp<0.)discard;vec2 q=W.xz;float a=texture(nz,q*.05+T*.008).r,b=texture(nz,q*.11-T*.013).r,c2=texture(nz,q*.31+vec2(T*.02,-T*.016)).r;vec3 n=normalize(vec3((a-.5)*.5+(c2-.5)*.22,1.,(b-.5)*.5+(c2-.5)*.18));vec3 v=normalize(eye-W);float fr=.04+.96*pow(1.-max(dot(n,v),0.),4.5);vec3 R=reflect(-v,n);R.y=abs(R.y);
vec3 c=mix(wa,wb,smoothstep(.1,2.4,dp));float sh=shade(W,n);c=c*(ambU*.9+sunC*.55*sh+lamps(W,n,.5));c=mix(c,skyAt(R),clamp(fr,0.,.85));c+=sunC*pow(max(dot(R,sunD),0.),220.)*3.*sh;float br=smoothstep(.62,.72,texture(nz,q*.09+T*.01).g)*smoothstep(.5,.62,a);c+=(ambU+sunC*.4)*.14*br;
float fo=smoothstep(.34,.04,dp+(c2-.5)*.25+.05*sin(T*1.3+a*9.));c=mix(c,vec3(.9,.95,.95)*(ambU+sunC*.5*sh),fo*.55);if(hot>.5){float bb=smoothstep(.07,.03,texture(nz,q*.22+vec2(0.,T*.02)).b)*smoothstep(.3,.9,dp);c+=vec3(.8,.9,.85)*bb*.25;}
o=vec4(tone(fogIt(c,W)),clamp(.35+dp*.75+fr*.5,0.,.96));}`],
bit:[V3+`layout(location=3)in vec4 a;layout(location=4)in vec4 c;layout(location=5)in vec4 d;uniform mat4 VP;uniform vec3 cr,cu;out vec2 U;out vec4 C;flat out float K;void main(){vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1))*2.-1.;U=q;C=c;K=d.x;float s=sin(d.y),e=cos(d.y);vec2 r=vec2(q.x*e-q.y*s*d.z,q.x*s+q.y*e*d.z);vec2 z=vec2(q.x,q.y*d.z);r=vec2(z.x*e-z.y*s,z.x*s+z.y*e);gl_Position=VP*vec4(a.xyz+(cr*r.x+cu*r.y)*a.w,1.);}`,
V3+`in vec2 U;in vec4 C;flat in float K;out vec4 o;uniform sampler2D nz;void main(){float r=length(U),a;if(K<.5)a=smoothstep(1.,.1,r);else if(K<1.5)a=smoothstep(1.,.9,r)*smoothstep(.62,.8,r);else if(K<2.5)a=smoothstep(1.,0.,abs(U.x))*smoothstep(1.,.2,abs(U.y));else if(K<3.5){a=smoothstep(1.,.92,r)*(.18+.6*smoothstep(.55,1.,r))+smoothstep(.28,.1,length(U-vec2(-.35,.4)));}else{a=smoothstep(1.,.35,r+(texture(nz,U*.21+C.xy).r-.5)*1.1);}if(a<.01)discard;o=vec4(pow(C.rgb,vec3(1./2.2)),C.a*a);}`]};
function prog(id){const g=GL.g,p=g.createProgram();for(const[i,k]of[[0,g.VERTEX_SHADER],[1,g.FRAGMENT_SHADER]]){const s=g.createShader(k);g.shaderSource(s,SRC[id][i]);g.compileShader(s);g.attachShader(p,s);p['s'+i]=s}g.linkProgram(p);return{p,u:{}}}
function ready(id){const g=GL.g,o=GL.pg[id];if(!g.getProgramParameter(o.p,g.LINK_STATUS))throw Error(id+': '+(g.getShaderInfoLog(o.p.s0)||'')+(g.getShaderInfoLog(o.p.s1)||'')+(g.getProgramInfoLog(o.p)||''));const n=g.getProgramParameter(o.p,g.ACTIVE_UNIFORMS);for(let i=0;i<n;i++){const a=g.getActiveUniform(o.p,i);o.u[a.name.replace('[0]','')]=[g.getUniformLocation(o.p,a.name),a.type]}}
const unis=(o,v)=>{const g=GL.g;for(const k in v){const u=o.u[k];if(!u)continue;const q=v[k];switch(u[1]){case g.FLOAT:g.uniform1f(u[0],q);break;case g.FLOAT_VEC2:g.uniform2fv(u[0],q);break;case g.FLOAT_VEC3:g.uniform3fv(u[0],q);break;case g.FLOAT_VEC4:g.uniform4fv(u[0],q);break;case g.FLOAT_MAT4:g.uniformMatrix4fv(u[0],false,q);break;default:g.uniform1i(u[0],q)}}};
/** Things drawn many at once: [n] numbers each. */
class Batch{constructor(model,f){const g=GL.g;this.f=f;this.a=new Float32Array(f*32);this.n=0;this.vao=g.createVertexArray();g.bindVertexArray(this.vao);this.m=model;if(model&&model.b){if(!model.vb){model.vb=g.createBuffer();g.bindBuffer(g.ARRAY_BUFFER,model.vb);g.bufferData(g.ARRAY_BUFFER,model.b,g.STATIC_DRAW)}g.bindBuffer(g.ARRAY_BUFFER,model.vb);g.enableVertexAttribArray(0);g.vertexAttribPointer(0,3,g.FLOAT,false,28,0);g.enableVertexAttribArray(1);g.vertexAttribPointer(1,3,g.FLOAT,false,28,12);g.enableVertexAttribArray(2);g.vertexAttribPointer(2,4,g.UNSIGNED_BYTE,true,28,24)}else if(model){g.bindBuffer(g.ARRAY_BUFFER,g.createBuffer());g.bufferData(g.ARRAY_BUFFER,model.v,g.STATIC_DRAW);g.enableVertexAttribArray(0);g.vertexAttribPointer(0,3,g.FLOAT,false,0,0);g.bindBuffer(g.ELEMENT_ARRAY_BUFFER,g.createBuffer());g.bufferData(g.ELEMENT_ARRAY_BUFFER,model.i,g.STATIC_DRAW)}
  this.ib=g.createBuffer();g.bindBuffer(g.ARRAY_BUFFER,this.ib);for(let i=0;i<f/4;i++){g.enableVertexAttribArray(3+i);g.vertexAttribPointer(3+i,4,g.FLOAT,false,f*4,i*16);g.vertexAttribDivisor(3+i,1)}g.bindVertexArray(null)}
 add(){if((this.n+1)*this.f>this.a.length){const b=new Float32Array(this.a.length*2);b.set(this.a);this.a=b}return this.f*this.n++}
 send(){if(!this.n)return;const g=GL.g;g.bindBuffer(g.ARRAY_BUFFER,this.ib);g.bufferData(g.ARRAY_BUFFER,this.a.subarray(0,this.n*this.f),g.DYNAMIC_DRAW)}
 draw(){if(!this.n)return;const g=GL.g;GL.draws++;g.bindVertexArray(this.vao);if(!this.m)g.drawArraysInstanced(g.TRIANGLE_STRIP,0,4,this.n);else if(this.m.b)g.drawArraysInstanced(g.TRIANGLES,0,this.m.n,this.n);else g.drawElementsInstanced(g.TRIANGLES,this.m.i.length,g.UNSIGNED_SHORT,0,this.n)}}
// a matrix of three rows: place, turn about y, lean about x and z, size
const MT=new Float32Array(12);
function mat(x,y,z,yaw=0,s=1,rx=0,rz=0,sy=s){const c=Math.cos(yaw),n=Math.sin(yaw);if(!rx&&!rz){MT[0]=c*s;MT[1]=0;MT[2]=n*s;MT[3]=x;MT[4]=0;MT[5]=sy;MT[6]=0;MT[7]=y;MT[8]=-n*s;MT[9]=0;MT[10]=c*s;MT[11]=z;return MT}
 const a=Math.cos(rx),b=Math.sin(rx),d=Math.cos(rz),e=Math.sin(rz);// Ry*Rx*Rz
 MT[0]=(c*d+n*b*e)*s;MT[1]=(-c*e+n*b*d)*sy;MT[2]=n*a*s;MT[3]=x;MT[4]=a*e*s;MT[5]=a*d*sy;MT[6]=-b*s;MT[7]=y;MT[8]=(-n*d+c*b*e)*s;MT[9]=(n*e+c*b*d)*sy;MT[10]=c*a*s;MT[11]=z;return MT}
const WHITE=[1,1,1];
function put(id,m,c=WHITE,w=0){const b=GL.ba[id]||(GL.ba[id]=new Batch(MODEL[id],16)),o=b.add(),a=b.a;for(let i=0;i<12;i++)a[o+i]=m[i];a[o+12]=c[0];a[o+13]=c[1];a[o+14]=c[2];a[o+15]=w}
function jelly(m,k,k2,sq,ph,mood,blink){const b=GL.jel,o=b.add(),a=b.a,A=KIND[k].L,B=KIND[k2>=0?k2:k].L;for(let i=0;i<12;i++)a[o+i]=m[i];a[o+12]=A[0];a[o+13]=A[1];a[o+14]=A[2];a[o+15]=k;a[o+16]=B[0];a[o+17]=B[1];a[o+18]=B[2];a[o+19]=k2;a[o+20]=sq;a[o+21]=ph;a[o+22]=mood;a[o+23]=blink}
// -------- small things in the air: kinds 0 soft, 1 ring, 2 streak, 3 bubble, 4 smoke
const Bits={l:[],add(x,y,z,o){if(this.l.length>420)return;this.l.push({x,y,z,vx:o.vx||0,vy:o.vy||0,vz:o.vz||0,s:o.s||.1,g:o.g||0,c:o.c||[1,1,1],a:o.a??.9,l:o.l||1,t:0,k:o.k||0,r:o.r||0,w:o.w||1,z2:o.grow||0,to:o.to||null})},burst(n,x,y,z,o){for(let i=0;i<n;i++){const a=any(0,TAU),b=any(-.3,1),v=(o.v||2)*any(.5,1);this.add(x,y,z,{...o,vx:Math.cos(a)*v,vz:Math.sin(a)*v,vy:b*v+(o.up||0),s:(o.s||.1)*any(.6,1.3),l:(o.l||.8)*any(.6,1.2)})}},
 step(dt){let n=0;for(const p of this.l){p.t+=dt;if(p.t>=p.l)continue;if(p.to){const q=p.to,k=p.t/p.l;p.vx+=(q[0]-p.x)*dt*30*k;p.vy+=(q[1]-p.y)*dt*30*k;p.vz+=(q[2]-p.z)*dt*30*k;p.vx*=.94;p.vy*=.94;p.vz*=.94}p.vy-=p.g*dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.z+=p.vz*dt;p.s+=p.z2*dt;this.l[n++]=p}this.l.length=n},
 draw(){const b=GL.bit;for(const p of this.l){const o=b.add(),a=b.a,k=p.t/p.l;a[o]=p.x;a[o+1]=p.y;a[o+2]=p.z;a[o+3]=p.s;a[o+4]=p.c[0];a[o+5]=p.c[1];a[o+6]=p.c[2];a[o+7]=p.a*Math.min(1,k*8)*(1-k*k);a[o+8]=p.k;a[o+9]=p.r;a[o+10]=p.w;a[o+11]=0}}};
// -------- light through the day: [hour, sun colour, light from above, from below, horizon, top, night]
const DAY=[[0,[.24,.29,.52],[.11,.145,.29],[.045,.055,.10],[.045,.07,.16],[.008,.015,.06],1],[.2,[.24,.29,.52],[.11,.145,.29],[.045,.055,.10],[.05,.075,.17],[.01,.018,.07],1],[.25,[1.9,.75,.35],[.26,.25,.38],[.14,.10,.11],[.95,.47,.30],[.14,.20,.46],.35],[.32,[2.6,1.75,.95],[.36,.43,.58],[.20,.17,.13],[.80,.72,.62],[.14,.33,.68],0],[.5,[2.7,2.35,1.8],[.40,.52,.68],[.23,.22,.16],[.60,.76,.86],[.10,.32,.74],0],[.66,[2.7,1.95,1.15],[.38,.46,.58],[.22,.19,.13],[.80,.74,.62],[.13,.32,.66],0],[.735,[2.5,.95,.35],[.30,.27,.40],[.17,.11,.11],[1.,.50,.26],[.17,.18,.44],.15],[.79,[.5,.25,.35],[.14,.15,.30],[.06,.06,.10],[.28,.18,.30],[.04,.06,.20],.75],[.84,[.24,.29,.52],[.11,.145,.29],[.045,.055,.10],[.05,.075,.17],[.01,.018,.07],1],[1,[.24,.29,.52],[.11,.145,.29],[.045,.055,.10],[.045,.07,.16],[.008,.015,.06],1]];
const SKY={sunD:[0,1,0],moonD:[0,1,0],sunC:[1,1,1],ambU:[1,1,1],ambD:[1,1,1],fogC:[1,1,1],skyT:[1,1,1],night:0};
function light(tod){let i=1;while(DAY[i][0]<tod)i++;const a=DAY[i-1],b=DAY[i],k=clamp((tod-a[0])/(b[0]-a[0]),0,1);['sunC','ambU','ambD','fogC','skyT'].forEach((n,j)=>{for(let q=0;q<3;q++)SKY[n][q]=mix(a[j+1][q],b[j+1][q],k)});SKY.night=mix(a[6],b[6],k);
 const w=(tod-.25)/.5*PI,up=Math.sin(w),d=[Math.cos(w)*.9,Math.max(up,.0)*.85+.09,.42],l=hyp(...d),s=d.map(v=>v/l);const m=(tod<.5?tod+.25:tod-.75)/.5*PI,e=[Math.cos(m)*.75,Math.sin(m)*.75+.22,-.5],f=hyp(...e);SKY.moonD=e.map(v=>v/f);const day=tod>.235&&tod<.775;SKY.sunD=day?s:SKY.moonD;const edge=Math.min(Math.abs(tod-.235),Math.abs(tod-.775));const fade=sm(0,.02,edge);for(let q=0;q<3;q++)SKY.sunC[q]*=fade}
function noiseTex(){const n=256,d=new Uint8Array(n*n*4),r=rngOf(9),pn=(p)=>{const g=Float32Array.from({length:p*p},r);return(x,y)=>{x=x/n*p;y=y/n*p;const a=x|0,b=y|0;let u=x-a,w=y-b;u=u*u*(3-2*u);w=w*w*(3-2*w);const q=(i,j)=>g[(i%p)+(j%p)*p];return mix(mix(q(a,b),q(a+1,b),u),mix(q(a,b+1),q(a+1,b+1),u),w)}};const A=[4,8,16,32,64].map(pn),F=pn(128),F2=pn(256);
 const st=new Float32Array(n*n).fill(.5);for(let i=0;i<2600;i++){const x=r()*n,y=r()*n,a=.5+(r()-.5)*.9,l=10+r()*26,w=2+r()*4.5,v=r(),c=Math.cos(a),s=Math.sin(a);for(let e=-l;e<=l;e+=1)for(let q=-w;q<=w;q+=1){const X=Math.round(x+c*e-s*q),Y=Math.round(y+s*e+c*q),k=((Y%n+n)%n)*n+(X%n+n)%n,o=(1-Math.abs(e)/l*.5)*(1-(Math.abs(q)/w)**3)*.62*(.75+.25*Math.sin(q*2.1+i));st[k]=mix(st[k],v,clamp(o,0,1))}}
 const P=[];const m=12,c=n/m;for(let j=0;j<m;j++)for(let i=0;i<m;i++)P.push([(i+.15+.7*r())*c,(j+.15+.7*r())*c]);
 for(let y=0;y<n;y++)for(let x=0;x<n;x++){const k=(y*n+x)*4;let f=0,w=.5,s=0;for(const a of A){f+=a(x,y)*w;s+=w;w*=.5}d[k]=clamp((f/s-.5)*1.5+.5,0,1)*255;d[k+1]=st[y*n+x]*255;const a=x/c|0,b=y/c|0;let q=1e9;for(let j=-1;j<2;j++)for(let i=-1;i<2;i++){const I=(a+i+m)%m,J=(b+j+m)%m,p=P[J*m+I];let u=Math.abs(p[0]-x),v=Math.abs(p[1]-y);u=Math.min(u,n-u);v=Math.min(v,n-v);q=Math.min(q,u*u+v*v)}d[k+2]=Math.min(1,Math.sqrt(q)/c*.28)*255;d[k+3]=(F(x,y)*.45+F2(x,y)*.55)*255}return[n,d]}
function initGL(cv){const g=GL.g=cv.getContext('webgl2',{antialias:true,alpha:false,powerPreference:'high-performance'});if(!g)throw Error('webgl2');GL.cv=cv;
 for(const k in SRC)GL.pg[k]=prog(k);for(const k in SRC)ready(k);for(const k of KIND)k.L=lin(k.a);
 const tex=(w,h,f,F,ty,d,o)=>{const x=g.createTexture();g.bindTexture(g.TEXTURE_2D,x);g.texImage2D(g.TEXTURE_2D,0,f,w,h,0,F,ty,d);if(o){g.generateMipmap(g.TEXTURE_2D);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MIN_FILTER,g.LINEAR_MIPMAP_LINEAR)}else{g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MIN_FILTER,g.NEAREST);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MAG_FILTER,g.NEAREST);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_WRAP_S,g.CLAMP_TO_EDGE);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_WRAP_T,g.CLAMP_TO_EDGE)}return x};
 const[n,d]=noiseTex();GL.nz=tex(n,n,g.RGBA8,g.RGBA,g.UNSIGNED_BYTE,d,1);GL.t0=tex(GN+1,GN+1,g.RGBA32F,g.RGBA,g.FLOAT,T0);GL.t1=tex(GN+1,GN+1,g.RGBA32F,g.RGBA,g.FLOAT,T1);
 // the ground's squares, in strips of 16 rows so that what is out of sight is left out
 const ix=new Uint32Array(GN*GN*6);GL.tiles=[];let o=0;const B=24;for(let J=0;J<GN;J+=B)for(let I=0;I<GN;I+=B){const at=o;let lo=1e9,hi=-1e9;for(let j=J;j<J+B;j++)for(let i=I;i<I+B;i++){const a=j*(GN+1)+i,b=a+1,c=a+GN+1,e=c+1;ix.set([a,c,b,b,c,e],o);o+=6;lo=Math.min(lo,HG[a]);hi=Math.max(hi,HG[a])}const s=B*CELL/2;GL.tiles.push({at:at*4,n:o-at,x:I*CELL-WORLD+s,z:J*CELL-WORLD+s,y:(lo+hi)/2,r:hyp(s,s,(hi-lo)/2+2)})}
 GL.lv=g.createVertexArray();g.bindVertexArray(GL.lv);g.bindBuffer(g.ELEMENT_ARRAY_BUFFER,g.createBuffer());g.bufferData(g.ELEMENT_ARRAY_BUFFER,ix,g.STATIC_DRAW);GL.ev=g.createVertexArray();g.bindVertexArray(null);
 GL.jel=new Batch(BALL,24);GL.bit=new Batch(null,12);
 const SZ=GL.SZ=innerWidth*devicePixelRatio>1700?2048:1536;GL.st=g.createTexture();g.bindTexture(g.TEXTURE_2D,GL.st);g.texImage2D(g.TEXTURE_2D,0,g.DEPTH_COMPONENT24,SZ,SZ,0,g.DEPTH_COMPONENT,g.UNSIGNED_INT,null);for(const[a,b]of[[g.TEXTURE_MIN_FILTER,g.LINEAR],[g.TEXTURE_MAG_FILTER,g.LINEAR],[g.TEXTURE_WRAP_S,g.CLAMP_TO_EDGE],[g.TEXTURE_WRAP_T,g.CLAMP_TO_EDGE],[g.TEXTURE_COMPARE_MODE,g.COMPARE_REF_TO_TEXTURE],[g.TEXTURE_COMPARE_FUNC,g.LEQUAL]])g.texParameteri(g.TEXTURE_2D,a,b);GL.sf=g.createFramebuffer();g.bindFramebuffer(g.FRAMEBUFFER,GL.sf);g.framebufferTexture2D(g.FRAMEBUFFER,g.DEPTH_ATTACHMENT,g.TEXTURE_2D,GL.st,0);g.drawBuffers([g.NONE]);g.readBuffer(g.NONE);g.bindFramebuffer(g.FRAMEBUFFER,null)}
function resize(){const r=Math.min(devicePixelRatio||1,2)*GL.q,w=Math.max(2,Math.round(innerWidth*r)),h=Math.max(2,Math.round(innerHeight*r));if(GL.cv.width!==w||GL.cv.height!==h){GL.cv.width=w;GL.cv.height=h}GL.w=w;GL.h=h}
const m4=(a,b)=>{const o=new Float32Array(16);for(let c=0;c<4;c++)for(let r=0;r<4;r++){let s=0;for(let k=0;k<4;k++)s+=a[k*4+r]*b[c*4+k];o[c*4+r]=s}return o};
function view(){const c=GL.cam,sy=Math.sin(c.yaw),cy=Math.cos(c.yaw),sp=Math.sin(c.pitch),cp=Math.cos(c.pitch);const f=[sy*cp,sp,-cy*cp],r=[cy,0,sy],u=[-sy*sp,cp,cy*sp];GL.f=f;GL.r=r;GL.u=u;GL.eye=[c.x,c.y,c.z];const V=new Float32Array([r[0],u[0],-f[0],0,r[1],u[1],-f[1],0,r[2],u[2],-f[2],0,-(r[0]*c.x+r[1]*c.y+r[2]*c.z),-(u[0]*c.x+u[1]*c.y+u[2]*c.z),f[0]*c.x+f[1]*c.y+f[2]*c.z,1]);
 const as=GL.w/GL.h,ty=Math.tan(c.fov/2),tx=ty*as,n=.06,F=420;GL.tn=[tx,ty];const P=new Float32Array([1/tx,0,0,0,0,1/ty,0,0,0,0,(F+n)/(n-F),-1,0,0,2*F*n/(n-F),0]);GL.VP=m4(P,V);
 const a=Math.atan(tx),b=Math.atan(ty);GL.pln=[[Math.cos(a),Math.sin(a),0],[-Math.cos(a),Math.sin(a),0]].map(q=>[r[0]*q[0]+f[0]*q[1],r[1]*q[0]+f[1]*q[1],r[2]*q[0]+f[2]*q[1]]).concat([[u,b,1],[u,b,-1]].map(([w,g,s])=>[0,1,2].map(i=>w[i]*Math.cos(g)*s+f[i]*Math.sin(g))))}
const sees=(x,y,z,r)=>{const a=x-GL.cam.x,b=y-GL.cam.y,c=z-GL.cam.z;for(const p of GL.pln)if(a*p[0]+b*p[1]+c*p[2]<-r)return false;return true};
const onPage=(x,y,z)=>{const m=GL.VP,w=m[3]*x+m[7]*y+m[11]*z+m[15];if(w<.1)return null;return[((m[0]*x+m[4]*y+m[8]*z+m[12])/w*.5+.5)*innerWidth,(.5-(m[1]*x+m[5]*y+m[9]*z+m[13])/w*.5)*innerHeight]};
/** One picture. [fill] lays what stands in the world into the batches, [hand] what is held before the eye. */
function frame(fill,hand){const g=GL.g,c=GL.cam;view();GL.draws=0;for(const k in GL.ba)GL.ba[k].n=0;GL.jel.n=0;GL.bit.n=0;fill();Bits.draw();for(const k in GL.ba)GL.ba[k].send();GL.jel.send();GL.bit.send();
 // the sun's own look at it, for shadows
 const s=SKY.sunD,R=32,cx=c.x+GL.f[0]*16,cz=c.z+GL.f[2]*16,up=Math.abs(s[1])>.98?[1,0,0]:[0,1,0];let r=[up[1]*s[2]-up[2]*s[1],up[2]*s[0]-up[0]*s[2],up[0]*s[1]-up[1]*s[0]];const rl=hyp(...r);r=r.map(v=>v/rl);const u=[s[1]*r[2]-s[2]*r[1],s[2]*r[0]-s[0]*r[2],s[0]*r[1]-s[1]*r[0]],P=[cx,H(cx,cz)+2,cz],tx=2*R/GL.SZ,dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2];const X=Math.round(dot(r,P)/tx)*tx,Y=Math.round(dot(u,P)/tx)*tx,Z=dot(s,P),D=70;
 const SM=new Float32Array([r[0]/R,u[0]/R,-s[0]/D,0,r[1]/R,u[1]/R,-s[1]/D,0,r[2]/R,u[2]/R,-s[2]/D,0,-X/R,-Y/R,Z/D,1]);
 g.bindFramebuffer(g.FRAMEBUFFER,GL.sf);g.viewport(0,0,GL.SZ,GL.SZ);g.enable(g.DEPTH_TEST);g.depthMask(true);g.disable(g.BLEND);g.clear(g.DEPTH_BUFFER_BIT);g.enable(g.POLYGON_OFFSET_FILL);g.polygonOffset(1.5,3);g.useProgram(GL.pg.propS.p);unis(GL.pg.propS,{VP:SM});for(const k in GL.ba)GL.ba[k].draw();g.useProgram(GL.pg.jelS.p);unis(GL.pg.jelS,{VP:SM});GL.jel.draw();g.disable(g.POLYGON_OFFSET_FILL);
 g.bindFramebuffer(g.FRAMEBUFFER,null);g.viewport(0,0,GL.w,GL.h);g.clearColor(SKY.fogC[0],SKY.fogC[1],SKY.fogC[2],1);g.clear(g.COLOR_BUFFER_BIT|g.DEPTH_BUFFER_BIT);
 g.activeTexture(g.TEXTURE0);g.bindTexture(g.TEXTURE_2D,GL.nz);g.activeTexture(g.TEXTURE1);g.bindTexture(g.TEXTURE_2D,GL.st);g.activeTexture(g.TEXTURE2);g.bindTexture(g.TEXTURE_2D,GL.t0);g.activeTexture(g.TEXTURE3);g.bindTexture(g.TEXTURE_2D,GL.t1);g.activeTexture(g.TEXTURE0);
 const pl=new Float32Array(24),pc=new Float32Array(18);GL.pts.slice(0,6).forEach((q,i)=>{pl.set([q[0],q[1],q[2],q[3]],i*4);pc.set(q[4],i*3)});for(let i=GL.pts.length;i<6;i++)pl[i*4+3]=.001;
 const C={VP:GL.VP,SM,eye:GL.eye,sunD:s,sunC:SKY.sunC,ambU:SKY.ambU,ambD:SKY.ambD,fogC:SKY.fogC,skyT:SKY.skyT,T:GL.T,fogK:.0040,night:SKY.night,nz:0,shm:1,t0:2,t1:3,pl,pc,cr:GL.r,cu:GL.u,cf:GL.f,tn:GL.tn,moonD:SKY.moonD};const use=(k,o)=>{const p=GL.pg[k];g.useProgram(p.p);unis(p,C);if(o)unis(p,o)};
 g.enable(g.CULL_FACE);use('prop');for(const k in GL.ba)GL.ba[k].draw();use('jel');GL.jel.draw();g.disable(g.CULL_FACE);
 use('land');g.bindVertexArray(GL.lv);for(const q of GL.tiles)if(sees(q.x,q.y,q.z,q.r)){GL.draws++;g.drawElements(g.TRIANGLES,q.n,g.UNSIGNED_INT,q.at)}
 g.bindVertexArray(GL.ev);const gr=GL.low?84:150;use('grass',{gs:.4,gn:gr,pu:GL.push||new Float32Array(16)});g.drawArraysInstanced(g.TRIANGLE_STRIP,0,5,gr*gr);const gb=GL.low?30:44;use('bloom',{gs:1.25,gn:gb});g.drawArraysInstanced(g.TRIANGLE_STRIP,0,4,gb*gb);
 g.depthFunc(g.LEQUAL);use('sky');g.drawArrays(g.TRIANGLES,0,3);g.depthFunc(g.LESS);
 g.enable(g.BLEND);g.blendFunc(g.SRC_ALPHA,g.ONE_MINUS_SRC_ALPHA);g.depthMask(false);for(const[x,y,z,r,a,b,h]of[[-5,LAKE,-68,46,[.16,.42,.42],[.015,.10,.17],0],[73,SPA,-13,8,[.35,.62,.55],[.05,.30,.33],1]])if(sees(x,y,z,r*1.4)){use('water',{wp:[x,y,z,r],wa:a,wb:b,hot:h});g.drawArrays(g.TRIANGLE_STRIP,0,4)}
 if(GL.bit.n){use('bit');GL.bit.draw()}g.depthMask(true);g.disable(g.BLEND);
 if(hand){for(const k in GL.ba)GL.ba[k].n=0;GL.jel.n=0;hand();g.clear(g.DEPTH_BUFFER_BIT);g.enable(g.CULL_FACE);use('prop');for(const k in GL.ba){GL.ba[k].send();GL.ba[k].draw()}if(GL.jel.n){GL.jel.send();use('jel');GL.jel.draw()}g.disable(g.CULL_FACE)}g.bindVertexArray(null)}
