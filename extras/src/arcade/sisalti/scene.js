/* Under the Fog: the light of the hour, the weather one sees, the eye that follows the boat, and the drawing of one picture. */
const V={t:0,boat:{x:0,z:0,y:0,yaw:0,pitch:0,roll:0,v:0,lv:1,col:0},cam:{yaw:0,pitch:.5,dist:27,fx:0,fz:0,fy:0,off:0,poff:0},hour:8,mix:{lan:1},amp:1,cloud:.4,fog:.2,rain:0,snow:0,lampOn:false,lamp:{r:0,cone:.86,c:[1,.85,.55]},dread:0,fade:0,flash:0,items:[],lights:[],beams:[],shake:0,quake:0};
const SKYS=[[0,'n'],[4.6,'n'],[6.2,'w'],[8.4,'d'],[16.2,'d'],[18.6,'e'],[20.4,'k'],[21.6,'n'],[24,'n']];
const TONE={
 d:{lit:[1,.9,.72],shade:[.29,.36,.44],sky:[.09,.12,.14],zen:[.27,.43,.52],fog:[.6,.67,.65],fogS:[.98,.88,.68],deep:[.035,.17,.205],shal:[.24,.47,.42]},
 w:{lit:[1,.62,.42],shade:[.24,.25,.36],sky:[.08,.08,.12],zen:[.24,.3,.43],fog:[.56,.48,.48],fogS:[1.05,.7,.46],deep:[.035,.12,.17],shal:[.2,.34,.36]},
 e:{lit:[1.2,.6,.27],shade:[.25,.23,.34],sky:[.07,.06,.1],zen:[.16,.19,.33],fog:[.5,.36,.36],fogS:[1.12,.56,.24],deep:[.05,.125,.17],shal:[.22,.32,.34]},
 k:{lit:[.3,.26,.36],shade:[.1,.12,.2],sky:[.035,.045,.075],zen:[.055,.08,.15],fog:[.14,.17,.24],fogS:[.34,.22,.24],deep:[.02,.065,.1],shal:[.08,.16,.2]},
 n:{lit:[.34,.48,.6],shade:[.085,.125,.18],sky:[.035,.052,.08],zen:[.02,.042,.075],fog:[.065,.115,.15],fogS:[.16,.24,.29],deep:[.02,.075,.108],shal:[.08,.19,.22]}};
/* what each region does to the colours: fog tint, its weight, water */
const TINT={lan:[[1,1,1],0,[1,1,1]],fen:[[.98,1.03,.82],.42,[1.9,.9,.5]],teeth:[[.93,1,1.06],.3,[.75,.95,1.12]],white:[[1.08,1.14,1.2],.5,[1.3,1.35,1.4]],ember:[[1.12,.86,.72],.45,[1.05,.78,.72]],sar:[[.82,1.06,1],.75,[.55,1.1,.95]]};
const mark=(()=>{const f=(x,y,z,sx,sy,c,a,k,seed,fl)=>{if(f.n+6>900*6)return;const e=V.eyeR||[1,0,0],u=V.eyeU||[0,1,0],d=G.mdat;let i=f.n*11;const R=fl===1?[Math.cos(seed),0,Math.sin(seed)]:e,U=fl===1?[-Math.sin(seed),0,Math.cos(seed)]:Array.isArray(fl)?fl:u;for(const[p,q]of[[-1,-1],[1,-1],[1,1],[-1,-1],[1,1],[-1,1]]){d[i++]=x+R[0]*p*sx+U[0]*q*sy;d[i++]=y+R[1]*p*sx+U[1]*q*sy;d[i++]=z+R[2]*p*sx+U[2]*q*sy;d[i++]=c[0];d[i++]=c[1];d[i++]=c[2];d[i++]=a;d[i++]=p;d[i++]=q;d[i++]=k;d[i++]=seed}f.n+=6};f.n=0;return f})();
const PARTS=[];
/* one drifting thing: k 0 glow, 1 smoke, 2 foam, 3 streak, 4 speck */
const puff=o=>{if(PARTS.length>(G.low?150:340))PARTS.shift();PARTS.push({vx:0,vy:0,vz:0,g:0,l:1,s:.5,gr:0,c:[1,1,1],a:1,k:1,fl:0,q:Math.random()*6,t:0,...o})};
const splash=(x,z,n=10,p=1)=>{for(let i=0;i<n;i++){const a=Math.random()*TAU,v=(1+Math.random()*3)*p;puff({x,y:.4,z,vx:Math.cos(a)*v,vz:Math.sin(a)*v,vy:(2+Math.random()*4)*p,g:9,l:.6+Math.random()*.5,s:.2+Math.random()*.35*p,gr:.4,c:[.8,.88,.86],a:.8,k:4})}for(let i=0;i<4;i++)puff({x:x+(Math.random()-.5)*2*p,y:.16,z:z+(Math.random()-.5)*2*p,l:2.4,s:.8*p,gr:1.1*p,c:[.85,.92,.9],a:.7,k:2,fl:1})};
function toneAt(h){let i=0;while(SKYS[i+1][0]<h)i++;const a=TONE[SKYS[i][1]],b=TONE[SKYS[i+1][1]],k=smooth(SKYS[i][0],SKYS[i+1][0],h),o={};for(const n in a)o[n]=mixc(a[n],b[n],k);return o}
const nightAt=h=>h<12?1-smooth(5.4,7.2,h):smooth(18.2,20.2,h);
let chunkQ=[];
const chunkOf=(x,z)=>[clamp((x+HALF)/CS|0,0,CH-1),clamp((z+HALF)/CS|0,0,CH-1)];
/* builds the nearest missing square; true while there is something to do */
function feedChunks(x,z,far=430){let b=1e9,I=-1;for(let j=0;j<CH;j++)for(let i=0;i<CH;i++){const k=j*CH+i;if(CHUNKS[k])continue;const d=hyp(-HALF+(i+.5)*CS-x,-HALF+(j+.5)*CS-z);if(d<b){b=d;I=k}}if(I<0||b>far)return false;const m=buildChunk(I%CH,I/CH|0);CHUNKS[I]=m.n?{o:G.mesh(m),x:-HALF+(I%CH+.5)*CS,z:-HALF+((I/CH|0)+.5)*CS}:{o:null};return true}
const BOATS={};let boatKey='';
function boatModel(){const k=V.boat.lv+'-'+V.boat.col+'-'+(V.boat.net?1:0);if(k!==boatKey){if(BOATS.o)G.drop(BOATS.o);BOATS.o=G.mesh(boatMesh(V.boat.lv,V.boat.col,{net:V.boat.net}));boatKey=k}return BOATS.o}
const boatPt=(x,y,z)=>M4.pt(V.bm||M4.id,x,y,z);
function cameraAt(dt){const c=V.cam,b=V.boat,por=innerHeight>innerWidth;if(V.free){const f=V.free;V.eye=[f.x+Math.sin(f.yaw)*Math.cos(f.pitch)*f.d,Math.max(waveH(f.x,f.z,V.t,V.amp)+1.2,(f.y||0)+Math.sin(f.pitch)*f.d),f.z+Math.cos(f.yaw)*Math.cos(f.pitch)*f.d];const g=heightAt(V.eye[0],V.eye[2])+1.6;if(V.eye[1]<g)V.eye[1]=g;V.at=[f.x,f.y||0,f.z];return}
  const want=b.yaw+c.off;if(!c.hold)c.yaw+=angDiff(c.yaw,want)*(1-Math.exp(-dt*1.7));const D=(por?1.24:1)*(27+b.lv*1.6)*(c.zoom||1),P=clamp((por?.6:.5)+c.poff,.16,1.25),lead=por?5.5:4.5;const k=1-Math.exp(-dt*6);c.fx+=(b.x+Math.sin(b.yaw)*lead*.6-c.fx)*k;c.fz+=(b.z+Math.cos(b.yaw)*lead*.6-c.fz)*k;c.fy+=(b.y*.35+1.6-c.fy)*k;if(hyp(c.fx-b.x,c.fz-b.z)>60){c.fx=b.x;c.fz=b.z;c.yaw=want}
  let d=D,y=P;const ex=()=>[c.fx-Math.sin(c.yaw)*Math.cos(y)*d,c.fy+Math.sin(y)*d,c.fz-Math.cos(c.yaw)*Math.cos(y)*d];let e=ex();for(let i=0;i<9;i++){let hit=0;for(const f of[.45,.7,.86,1]){const x=lerp(c.fx,e[0],f),z=lerp(c.fz,e[2],f);if((g=>g>1.8?g+5.5:g+2)(heightAt(x,z))>lerp(c.fy,e[1],f)){hit=1;break}}if(!hit)break;y+=.1;e=ex()}
  c.lift=lerp(c.lift??0,y-P,1-Math.exp(-dt*3));y=P+c.lift;e=ex();const g=heightAt(e[0],e[2])+2;if(e[1]<g)e[1]=g;const q=V.shake*.5;V.eye=[e[0]+(Math.random()-.5)*q,e[1]+(Math.random()-.5)*q,e[2]+(Math.random()-.5)*q];V.at=[c.fx+Math.sin(c.yaw)*(por?5:7),c.fy+(por?2:1),c.fz+Math.cos(c.yaw)*(por?5:7)]}
const E={u:{},L:new Float32Array(28),LC:new Float32Array(21)};
/* the wake is remembered as marks on the water */
const WAKE=[];let wakeD=0;
function stepScene(dt){V.t+=dt;const b=V.boat;V.shake*=Math.exp(-dt*5);V.flash*=Math.exp(-dt*7);
  const w=(x,z)=>waveH(x,z,V.t,V.amp),fx=Math.sin(b.yaw),fz=Math.cos(b.yaw),h0=w(b.x,b.z),hf=w(b.x+fx*4,b.z+fz*4),hb=w(b.x-fx*4,b.z-fz*4),hl=w(b.x+fz*1.8,b.z-fx*1.8),hr=w(b.x-fz*1.8,b.z+fx*1.8),k=1-Math.exp(-dt*5);
  b.y+=((h0+hf+hb)/3-b.y)*k;b.pitch+=(-Math.atan2(hf-hb,8)-b.v*.0045-b.pitch)*k;b.roll+=(Math.atan2(hl-hr,3.6)*.7+(b.lean||0)-b.roll)*k;V.bm=M4.trs(b.x,b.y+.12,b.z,b.yaw,b.pitch,b.roll);
  if(!V.hideBoat&&!V.still){const s=Math.abs(b.v);wakeD+=s*dt;if(wakeD>1.5&&s>1.5){wakeD=0;const q=1+b.lv*.07,p=Math.min(1,s/14);for(const e of[-1,1])WAKE.push({x:b.x-fx*3.6*q+fz*e*1.2,z:b.z-fz*3.6*q-fx*e*1.2,vx:fz*e*(.7+p),vz:-fx*e*(.7+p),t:0,l:3.2+p*2.4,s:.8+p*.5,a:.5*p+.15,q:Math.random()*6});WAKE.push({x:b.x-fx*4,z:b.z-fz*4,vx:0,vz:0,t:0,l:2.2,s:1.1,a:.55*p+.1,q:Math.random()*6});if(WAKE.length>130)WAKE.splice(0,3);if(p>.35)for(const e of[-1,1])if(Math.random()<.7)puff({x:b.x+fx*3.4+fz*e*.9,y:.7,z:b.z+fz*3.4-fx*e*.9,vx:fz*e*2.4+fx*b.v*.4,vz:-fx*e*2.4+fz*b.v*.4,vy:1.6+Math.random()*1.4,g:7,l:.55,s:.22+p*.22,gr:.6,c:[.82,.9,.88],a:.75,k:4})}
    if(b.eng&&Math.random()<dt*(3+s*.5)){const p=boatPt(-.55*(1+b.lv*.07),3.8*(1+b.lv*.07),-2.2);puff({x:p[0],y:p[1],z:p[2],vy:1.5,vx:.5,l:1.6,s:.24,gr:.7,c:[.22,.22,.23],a:.5,k:1})}}
  for(const q of WAKE){q.t+=dt;q.x+=q.vx*dt;q.z+=q.vz*dt}while(WAKE.length&&WAKE[0].t>WAKE[0].l)WAKE.shift();
  for(let i=PARTS.length-1;i>=0;i--){const p=PARTS[i];p.t+=dt;if(p.t>p.l){PARTS.splice(i,1);continue}p.vy-=p.g*dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.z+=p.vz*dt;p.s+=p.gr*dt}
  // what floats in the air of this region
  if(V.eye&&!G.low){const m=V.mix;if((m.ember||0)>.5&&Math.random()<dt*7)puff({x:b.x+(Math.random()-.5)*60,y:Math.random()*9,z:b.z+(Math.random()-.5)*60,vy:.8+Math.random(),vx:.8,l:4,s:.09,c:[1,.45,.12],a:1,k:0})}}
function drawScene(dt=0){if(!G.ok)return;cameraAt(dt);const h=V.hour,T=toneAt(h),n=nightAt(h),mix=V.mix;let ft=[0,0,0],fw=0,wt=[0,0,0],ws=0;for(const k in TINT){const m=mix[k]||0;ws+=m;for(let i=0;i<3;i++){ft[i]+=TINT[k][0][i]*m;wt[i]+=TINT[k][2][i]*m}fw+=TINT[k][1]*m}ft=ft.map(v=>v/(ws||1));wt=wt.map(v=>v/(ws||1));
  // the sun goes from east to west; at night the moon takes its place
  const day=n<.5,a=day?(h-6)/13*Math.PI:((h+24-19)%24)/11.5*Math.PI,el=Math.max(.16,Math.sin(clamp(a,.05,3.09))*(day?.86:.75)),sun=[Math.cos(clamp(a,.05,3.09)),el*1.05,.42],sl=1/hyp(...sun);for(let i=0;i<3;i++)sun[i]*=sl;
  const gloom=clamp(V.cloud*.7+V.rain*.3,0,1),grey=c=>{const l=c[0]*.3+c[1]*.55+c[2]*.15;return mixc(c,[l*.92,l,l*1.04],gloom*.55)},swap=Math.abs(n-.5)*2;let lit=grey(T.lit).map(v=>v*(1-gloom*.5)*smooth(0,.35,swap)),fogC=grey(T.fog).map((v,i)=>v*ft[i]*(1-V.rain*.25)),fogS=grey(T.fogS).map((v,i)=>lerp(v,fogC[i],gloom*.8));
  const u=E.u;u.uSun=sun;u.uLit=lit;u.uShade=grey(T.shade).map(v=>v*(1-V.rain*.12));u.uSky=T.sky;u.uZen=grey(T.zen).map(v=>v*(1-V.rain*.2));u.uFogC=fogC;u.uFogS=fogS;u.uDisc=day?[1.1,.9,.6]:[.75,.85,.8];u.uDeep=T.deep.map((v,i)=>v*wt[i]);u.uShal=T.shal.map((v,i)=>v*wt[i]);u.uFoam=[.92,.96,.9];u.uT=V.t%2000;u.uNight=smooth(.25,.8,n);u.uCloud=V.cloud;u.uAmp=V.amp;
  u.uFog=[(.0027+V.fog*.0062+fw*.0011+V.rain*.0016+n*.0009)*(V.fogK||1),clamp(V.fog*.9+fw*.22+(V.dread>.5?(V.dread-.5)*.5:0),0,1.15),.055,0];u.uEye=V.eye;
  const asp=G.asp||1,fov=V.free?V.free.fov||.85:asp<1?.98:.78,view=M4.look(V.eye,V.at),pr=M4.persp(fov,asp,.6,760),vp=M4.mul(pr,view);u.uVP=vp;V.vp=vp;V.eyeR=[view[0],view[4],view[8]];V.eyeU=[view[1],view[5],view[9]];const F=[-view[2],-view[6],-view[10]];V.fw=F;
  {const rv=view.slice();rv[12]=rv[13]=rv[14]=0;u.uInv=inv4(M4.mul(pr,rv))}
  const b=V.boat,S=72,cx=Math.round((b.x+F[0]*22)/4)*4,cz=Math.round((b.z+F[2]*22)/4)*4;u.uShM=M4.mul(M4.ortho(S,1,330),M4.look([cx+sun[0]*160,sun[1]*160,cz+sun[2]*160],[cx,0,cz]));
  // the nearest lights
  const Ls=V.lights.slice();if(n>.12)for(const l of LAMPS){const d=hyp(l.x-V.at[0],l.z-V.at[2]);if(d<230)Ls.push({...l,d,k:smooth(.12,.6,n)})}if(!V.hideBoat&&V.lampOn){const p=boatPt(0,2.8,3.9);Ls.push({x:p[0],y:p[1]+.8,z:p[2],r:15,c:V.lamp.c.map(v=>v*.8),d:-1})}else if(!V.hideBoat&&n>.3){Ls.push({x:b.x,y:b.y+3,z:b.z,r:10,c:[.5,.33,.16],d:-1})}
  for(const l of Ls)if(l.d==null)l.d=hyp(l.x-V.at[0],l.z-V.at[2])-20;Ls.sort((p,q)=>p.d-q.d);E.L.fill(0);E.LC.fill(0);const nl=G.low?4:7;for(let i=0;i<Math.min(nl,Ls.length);i++){const l=Ls[i],k=(l.k??1)*(l.d>150?1-(l.d-150)/80:1)*(1+Math.sin(V.t*9+l.x)*.04);E.L.set([l.x,l.y,l.z,l.r],i*4);E.LC.set([l.c[0]*k,l.c[1]*k,l.c[2]*k],i*3)}
  if(V.lampOn&&!V.hideBoat){const p=boatPt(0,2.75,4),yaw=b.yaw+(V.lampYaw||0),dx=Math.sin(yaw)*.985,dz=Math.cos(yaw)*.985,ld=2.1*(.3+.7*Math.max(n,V.fog*.6,V.rain*.5));u.uLamp=[p[0],p[1],p[2],V.lamp.r];u.uLampD=[dx,-.17,dz,V.lamp.cone];u.uLampC=V.lamp.c.map(v=>v*ld);V.lampPt=p}else{u.uLamp=[0,0,0,0];u.uLampD=[0,0,1,2];u.uLampC=[0,0,0];V.lampPt=null}
  // what stands in the picture
  const list=[],shl=[],th=Math.max(asp,1)*.62;for(const c of CHUNKS){if(!c||!c.o)continue;const dx=c.x-V.eye[0],dz=c.z-V.eye[2],d=hyp(dx,dz);if(d>470)continue;const f=dx*F[0]+dz*F[2],r=100;if(f<-r)continue;const sd=Math.abs(dx*F[2]-dz*F[0]);if(sd>f*th*1.3+r*1.5&&f>0)continue;list.push(c);if(hyp(c.x-cx,c.z-cz)<S+90)shl.push(c)}
  if(!V.hideBoat){const q={o:boatModel(),m:V.bm,tint:V.boatTint};list.push(q);shl.push(q)}
  for(const q of V.items){list.push(q);if(!q.ns&&q.m&&hyp(q.m[12]-cx,q.m[14]-cz)<S)shl.push(q)}
  G.shadowPass(E,shl);G.begin();G.solid(E,list);G.water(E,V.at[0],V.at[2]);G.sky(E);
  // soft things
  mark.n=0;const foam=[.86,.93,.9];for(const q of WAKE){const k=q.t/q.l;mark(q.x,waveH(q.x,q.z,V.t,V.amp)+.1,q.z,q.s*(1+k*2.2),q.s*(1+k*2.2),foam,q.a*(1-k)*(1-k*.3),2,q.q,1)}
  if(!V.hideBoat){const p=boatPt(0,0,.2),c=foam;for(let i=0;i<7;i++){const a=i/7*TAU+.4,q=boatPt(Math.cos(a)*1.6,0,Math.sin(a)*4);mark(q[0],waveH(q[0],q[2],V.t,V.amp)+.08,q[2],1.05,1.05,c,.34+.12*Math.sin(V.t*2+i*2),2,i*1.3+Math.floor(V.t*1.5)*.0,1)}}
  for(const p of PARTS){const k=p.t/p.l;mark(p.x,p.fl?waveH(p.x,p.z,V.t,V.amp)+.12:p.y,p.z,p.s,p.s*(p.st||1),p.c,p.a*(1-k)*(k<.1?k*10:1),p.k,p.q,p.fl)}
  if(V.extra)V.extra(mark);
  // halos of the lamps
  for(let i=0;i<Math.min(16,Ls.length);i++){const l=Ls[i];if(l.d<0&&!l.halo)continue;const z=l.halo||(l.house?7:2.6);mark(l.x,l.y,l.z,z,z,l.c,.5*(l.k??1),0,l.x)}
  if(V.lampPt){const p=V.lampPt,q=.25+.5*n;mark(p[0],p[1]+.1,p[2],2.2,2.2,V.lamp.c,q,0,1)}
  const bx=V.eye;if(V.rain>.02&&!V.free?.still){const k=V.rain*(G.low?70:190);for(let i=0;i<k;i++){const r1=hash2(i,3),r2=hash2(i,7),r3=hash2(i,11),y=26-((V.t*(26+r3*8)+r2*30)%30),x=bx[0]+F[0]*17+(r1-.5)*44+Math.sin(i)*3,z=bx[2]+F[2]*17+(r2-.5)*44;mark(x,y,z,.03,.85,[.6,.7,.75],.35,3,1,[.12,1,.05])}}
  if(V.snow>.02){const k=V.snow*(G.low?60:170);for(let i=0;i<k;i++){const r1=hash2(i,3),r2=hash2(i,7),r3=hash2(i,11),y=20-((V.t*(1.6+r3*1.6)+r2*22)%22),q=V.t*(1.5+r1);mark(bx[0]+F[0]*15+(r1-.5)*40+Math.sin(q)*1.2,y,bx[2]+F[2]*15+(r3-.5)*40+Math.cos(q),.09,.09,(mix.ember||0)>.5?[.3,.28,.28]:[.9,.95,1],.8,4,i,0)}}
  G.marks(E,mark.n);
  const bl=V.beams.slice();if(V.lampPt){const p=V.lampPt;bl.push({m:beamM(p,b.yaw+(V.lampYaw||0),.12,V.lamp.r*.72,(1-V.lamp.cone)*2.1),c:[...V.lamp.c.map(v=>v*.42),(.15+.5*n)*(1+V.fog*.6)]})}
  if(n>.1)for(const l of LAMPS)if(l.house&&hyp(l.x-b.x,l.z-b.z)<420)for(const o of[0,Math.PI])bl.push({m:beamM([l.x,l.y,l.z],V.t*.32+o,.06,150,.11),c:[.5,.42,.27,smooth(.1,.7,n)*(.35+V.fog*.4)]});
  G.beams(E,bl);
  const lo=clamp(V.dread,0,1);G.end({uT:V.t%500,uDread:lo,uFade:V.fade,uPaint:G.low?.5:1,uFlash:V.flash,uGrade:[1.1-lo*.45,.42,.93,0]})}
const beamM=(p,yaw,down,len,w)=>M4.mul(M4.trs(p[0],p[1],p[2],yaw,down,0),M4.trs(0,0,0,0,0,0,[w*len,w*len*.6,len]));
function inv4(m){const a=m,b=new Float32Array(16),s=[a[0]*a[5]-a[1]*a[4],a[0]*a[6]-a[2]*a[4],a[0]*a[7]-a[3]*a[4],a[1]*a[6]-a[2]*a[5],a[1]*a[7]-a[3]*a[5],a[2]*a[7]-a[3]*a[6]],c=[a[8]*a[13]-a[9]*a[12],a[8]*a[14]-a[10]*a[12],a[8]*a[15]-a[11]*a[12],a[9]*a[14]-a[10]*a[13],a[9]*a[15]-a[11]*a[13],a[10]*a[15]-a[11]*a[14]],d=1/(s[0]*c[5]-s[1]*c[4]+s[2]*c[3]+s[3]*c[2]-s[4]*c[1]+s[5]*c[0]);
  b[0]=(a[5]*c[5]-a[6]*c[4]+a[7]*c[3])*d;b[1]=(-a[1]*c[5]+a[2]*c[4]-a[3]*c[3])*d;b[2]=(a[13]*s[5]-a[14]*s[4]+a[15]*s[3])*d;b[3]=(-a[9]*s[5]+a[10]*s[4]-a[11]*s[3])*d;b[4]=(-a[4]*c[5]+a[6]*c[2]-a[7]*c[1])*d;b[5]=(a[0]*c[5]-a[2]*c[2]+a[3]*c[1])*d;b[6]=(-a[12]*s[5]+a[14]*s[2]-a[15]*s[1])*d;b[7]=(a[8]*s[5]-a[10]*s[2]+a[11]*s[1])*d;b[8]=(a[4]*c[4]-a[5]*c[2]+a[7]*c[0])*d;b[9]=(-a[0]*c[4]+a[1]*c[2]-a[3]*c[0])*d;b[10]=(a[12]*s[4]-a[13]*s[2]+a[15]*s[0])*d;b[11]=(-a[8]*s[4]+a[9]*s[2]-a[11]*s[0])*d;b[12]=(-a[4]*c[3]+a[5]*c[1]-a[6]*c[0])*d;b[13]=(a[0]*c[3]-a[1]*c[1]+a[2]*c[0])*d;b[14]=(-a[12]*s[3]+a[13]*s[1]-a[14]*s[0])*d;b[15]=(a[8]*s[3]-a[9]*s[1]+a[10]*s[0])*d;return b}
/* where a place in the world lies on the page */
const spot=(x,y,z)=>{const m=V.vp;if(!m)return null;const w=m[3]*x+m[7]*y+m[11]*z+m[15];if(w<.1)return null;return[((m[0]*x+m[4]*y+m[8]*z+m[12])/w*.5+.5)*innerWidth,(-(m[1]*x+m[5]*y+m[9]*z+m[13])/w*.5+.5)*innerHeight]};
function heightTex(){const N=512,d=new Uint8Array(N*N);for(let j=0;j<N;j++)for(let i=0;i<N;i++)d[j*N+i]=clamp((heightAt((i+.5)/N*2000-1000,(j+.5)/N*2000-1000)+16)/24*255,0,255);G.height(d,N)}
