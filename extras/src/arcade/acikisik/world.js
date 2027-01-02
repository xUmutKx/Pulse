'use strict';
/* Left Burning, order 1: the closed camp in the black pines. Built once from one seed; nothing here moves but a swing. */
const rnd=s=>()=>(s=(s*16807)%2147483647)/2147483647;
const World=(()=>{
  const R=rnd(4127),W={R:61,lamps:[],hit:[],box:[],chunks:[]};
  const nz=(x,z)=>{const s=(a,b)=>{const t=Math.sin(a*127.1+b*311.7)*43758.5453;return t-Math.floor(t)},i=Math.floor(x),j=Math.floor(z),f=x-i,g=z-j,u=f*f*(3-2*f),v=g*g*(3-2*g);return(s(i,j)*(1-u)+s(i+1,j)*u)*(1-v)+(s(i,j+1)*(1-u)+s(i+1,j+1)*u)*v};
  // the dry stream under the footbridge
  const stream=z=>25+Math.sin(z*.07)*4;
  W.h=(x,z)=>{const r=Math.hypot(x,z);let y=nz(x*.045+9,z*.045)*3.2+nz(x*.16,z*.16)*.5-1.8+Math.max(0,r-50)*.05;const d=Math.abs(x-stream(z)),c=d<3?1-d/3:0;return y-c*c*(3-2*c)*1.15};
  const BR={x:stream(-8),z:-8,l:4.2,w:1.1};/* the bridge, along x */
  W.floor=(x,z)=>{const y=W.h(x,z);if(Math.abs(x-BR.x)<BR.l&&Math.abs(z-BR.z)<BR.w){const a=W.h(BR.x-BR.l,BR.z),b=W.h(BR.x+BR.l,BR.z),t=(x-BR.x+BR.l)/(2*BR.l);return Math.max(y,a+(b-a)*t+.14+Math.sin(t*Math.PI)*.35)}
    if(Math.abs(x+28.5)<3.1&&Math.abs(z+6)<4.1)return CB+.35;return y};
  W.at=[[-5,33,.6],[17.5,20,2.2],[stream(-8)+5.6,-9.6,-1.9],[1.5,-25,.2],[-24.2,-8.6,1.2]];W.van=[2,50];W.start=[6,46.5,-.35];
  const CB=W.h(-26,-6),Y=W.h;
  const near=(x,z,r)=>{for(const p of W.at)if(Math.hypot(p[0]-x,p[1]-z)<r)return true;return Math.hypot(x-W.van[0],z-W.van[1])<r+1.5};
  const LINE=[];/* the cable: what one follows */const way=[W.van,W.at[0],W.at[1],W.at[2],W.at[3],W.at[4],W.at[0]];
  for(let k=0;k<way.length-1;k++){const a=way[k],b=way[k+1],L=Math.hypot(b[0]-a[0],b[1]-a[1]),n=Math.round(L/3.4),bx=-(b[1]-a[1])/L,bz=(b[0]-a[0])/L,c=(k%2?1:-1)*Math.min(5,L*.16);for(let i=0;i<=n;i++){const t=i/n,o=Math.sin(t*Math.PI)*c+Math.sin(t*9+k)*.5*Math.sin(t*Math.PI);LINE.push([a[0]+(b[0]-a[0])*t+bx*o,a[1]+(b[1]-a[1])*t+bz*o,i===0])}}
  W.line=LINE;const onway=(x,z,r)=>{for(const p of LINE)if((p[0]-x)**2+(p[1]-z)**2<r*r)return true;return false};
  const G=new Map(),key=(x,z)=>Math.floor((x+80)/4)*64+Math.floor((z+80)/4);
  const solid=(x,z,r)=>{for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){const k=key(x+i*4,z+j*4);let l=G.get(k);if(!l)G.set(k,l=[]);if(!l.some(o=>o[0]===x&&o[1]===z))l.push([x,z,r])}};
  const wall=(x,z,w,d,yaw=0)=>W.box.push([x,z,w/2,d/2,Math.cos(yaw),Math.sin(yaw)]);
  /** Keeps a round body out of trunks and walls; q is {x,z}. */
  W.push=(q,r)=>{for(const o of G.get(key(q.x,q.z))||[]){const dx=q.x-o[0],dz=q.z-o[1],d=Math.hypot(dx,dz),m=r+o[2];if(d<m&&d>1e-4){q.x=o[0]+dx/d*m;q.z=o[1]+dz/d*m}}
    for(const b of W.box){const dx=q.x-b[0],dz=q.z-b[1],u=dx*b[4]+dz*b[5],v=-dx*b[5]+dz*b[4],cu=Math.max(-b[2],Math.min(b[2],u)),cv=Math.max(-b[3],Math.min(b[3],v)),eu=u-cu,ev=v-cv,d=Math.hypot(eu,ev);if(d>=r)continue;let nu=u,nv=v;if(d>1e-4){nu=cu+eu/d*r;nv=cv+ev/d*r}else{const a=b[2]-Math.abs(u),c=b[3]-Math.abs(v);if(a<c)nu=(u<0?-1:1)*(b[2]+r);else nv=(v<0?-1:1)*(b[3]+r)}q.x=b[0]+nu*b[4]-nv*b[5];q.z=b[1]+nu*b[5]+nv*b[4]}
    const l=Math.hypot(q.x,q.z);if(l>W.R-1){q.x*=(W.R-1)/l;q.z*=(W.R-1)/l}return q};
  /** Is there a clear line between two places (trunks hide one). */
  W.sees=(ax,az,bx,bz)=>{const L=Math.hypot(bx-ax,bz-az),n=Math.ceil(L/1.2);for(let i=1;i<n;i++){const x=ax+(bx-ax)*i/n,z=az+(bz-az)*i/n;for(const o of G.get(key(x,z))||[])if(Math.hypot(o[0]-x,o[1]-z)<o[2]*.8)return false;for(const b of W.box){const dx=x-b[0],dz=z-b[1];if(Math.abs(dx*b[4]+dz*b[5])<b[2]&&Math.abs(-dx*b[5]+dz*b[4])<b[3]&&b[2]>1)return false}}return true};

  const B=MAT.BARK,T=MAT.TAG,C=16,cells=new Map(),cell=(x,z)=>{const k=Math.floor((x+80)/C)+','+Math.floor((z+80)/C);let c=cells.get(k);if(!c)cells.set(k,c={m:new Mesh(),x:(Math.floor((x+80)/C)+.5)*C-80,z:(Math.floor((z+80)/C)+.5)*C-80});return c.m};
  const pole=(m,pts,r,a=.8,k=5)=>m.tube(pts.map(p=>[p[0],p[1],p[2],p[3]||r]),k,B,a);
  W.build=()=>{
    const ground=new Mesh(),N=104,S=1.5,o=-N*S/2;for(let j=0;j<=N;j++)for(let i=0;i<=N;i++){const x=o+i*S,z=o+j*S,e=.6,nx=Y(x-e,z)-Y(x+e,z),nz2=Y(x,z-e)-Y(x,z+e),l=Math.hypot(nx,2*e,nz2);ground.p(x,Y(x,z),z,nx/l,2*e/l,nz2/l,x,z,MAT.NEEDLE,.66)}for(let j=0;j<N;j++)for(let i=0;i<N;i++){const A=j*(N+1)+i;ground.quad(A,A+N+1,A+N+2,A+1)}W.ground=ground;
    // the pines
    for(let gz=-76;gz<=76;gz+=3.1)for(let gx=-76;gx<=76;gx+=3.1){const x=gx+(R()-.5)*2.6,z=gz+(R()-.5)*2.6,q=Math.hypot(x,z);if(q>77||near(x,z,5.6)||onway(x,z,1.7)||Math.abs(x-stream(z))<1.6||Math.hypot(x-3,z+25.5)<6.4||Math.hypot(x+24,z+6)<7||Math.hypot(x-16,z-20)<7||(Math.abs(x+28.5)<5&&Math.abs(z+6)<6)||(q<56&&nz(x*.06+30,z*.06)<.3)||q>54&&R()<.15)continue;
      const m=cell(x,z),y=Y(x,z),far=q>60;
      if(!far&&R()<.07){/* a snapped trunk, as tall as a person and a half: what it likes to be taken for */const H=2.3+R()*.9,r=.3+R()*.1,lx=(R()-.5)*.3;m.tube([[x,y-.2,z,r*1.5],[x,y+.35,z,r*1.05],[x+lx*.5,y+H*.6,z,r*.95],[x+lx,y+H,z,r*.6]],9,B,.8);for(let i=0;i<5;i++){const a=R()*6.28,b=r*.4;m.tube([[x+lx+Math.cos(a)*b,y+H-.1,z+Math.sin(a)*b,.09],[x+lx+Math.cos(a)*b*1.2,y+H+.2+R()*.4,z+Math.sin(a)*b*1.2,.01]],3,B,.9)}solid(x,z,r);continue}
      const H=9+R()*6,r=.13+R()*.17,lx=(R()-.5)*1.3,lz=(R()-.5)*1.3,k=far?4:7,pt=(t,rr)=>[x+lx*t*t,y+H*t-(t?0:.3),z+lz*t*t,rr];m.tube(far?[pt(0,r*1.3),pt(.5,r*.7),pt(1,.03)]:[pt(0,r*1.75),pt(.04,r*1.1),pt(.3,r*.88),pt(.65,r*.55),pt(1,.03)],k,B,.62+R()*.25);if(!far)solid(x,z,r*1.15);
      const nb=far?3:6+(R()*6|0);for(let i=0;i<nb;i++){const t=.1+.5*R(),a=R()*6.28,l=(.35+R()*1.1)*(.6+t),p=pt(t,0),dx=Math.cos(a),dz=Math.sin(a),dr=-.12-R()*.3;m.tube([[p[0],p[1],p[2],.026],[p[0]+dx*l*.6,p[1]+dr*l*.4,p[2]+dz*l*.6,.017],[p[0]+dx*l,p[1]+dr*l*1.1+.05,p[2]+dz*l,.004]],3,B,.6)}
      // the crown: torn skirts, only ever seen against the sky
      for(let i=0;i<3;i++){const t=.56+i*.15,p=pt(t,0),w=(1.9-i*.45)*(.8+R()*.4),n=far?5:8,b0=m.p(p[0],p[1]+H*.2,p[2],0,1,0,0,0,B,.22),a0=R()*6;for(let q2=0;q2<=n*2;q2++){const a=a0+q2/(n*2)*6.283,rr=q2%2?w*.45:w*(.8+R()*.5);m.p(p[0]+Math.cos(a)*rr,p[1]-(q2%2?0:.5+R()*.7),p[2]+Math.sin(a)*rr,Math.cos(a)*.8,.5,Math.sin(a)*.8,a*2,rr,B,.22);if(q2)m.tri(b0,b0+q2,b0+q2+1)}}}
    // ferns and dead grass
    for(let i=0;i<5200;i++){const a=R()*6.283,q=Math.sqrt(R())*62,x=Math.cos(a)*q,z=Math.sin(a)*q;if(onway(x,z,.7)||near(x,z,1.6)&&R()<.6||Math.abs(x+28.5)<3.4&&Math.abs(z+6)<4.4||Math.hypot(x-W.van[0],z-W.van[1])<3.2)continue;const m=cell(x,z),y=Y(x,z),tall=nz(x*.2+5,z*.2)>.62,n=tall?11:5;for(let b=0;b<n;b++){const t=R()*6.283,l=(tall?.4:.16)*(.5+R()*.8),h=(tall?.6:.24)*(.5+R()*.8),w=tall?.013:.009,dx=Math.cos(t),dz=Math.sin(t),sx=-dz*w,sz=dx*w,b0=m.p(x-sx,y-.03,z-sz,dx*.3,.8,dz*.3,0,0,T,.3);m.p(x+sx,y-.03,z+sz,dx*.3,.8,dz*.3,1,0,T,.3);m.p(x+dx*l*.55-sx,y+h*.85,z+dz*l*.55-sz,dx*.3,.9,dz*.3,0,1,T,.5);m.p(x+dx*l*.55+sx,y+h*.85,z+dz*l*.55+sz,dx*.3,.9,dz*.3,1,1,T,.5);m.p(x+dx*l*1.35,y+h*(tall?.62:1),z+dz*l*1.35,dx*.3,.9,dz*.3,.5,2,T,.7);m.tri(b0,b0+1,b0+3);m.tri(b0,b0+3,b0+2);m.tri(b0+2,b0+3,b0+4)}}
    // the cable on its short pegs, a pale tag on each
    for(let i=0;i<LINE.length;i++){const p=LINE[i],y=Y(p[0],p[1]),m=cell(p[0],p[1]);m.box(p[0],y-.1,p[1],.05,.62,.05,i,B,.9);m.box(p[0],y+.34,p[1]+.01,.1,.14,.07,i*.7,T,1);const q=LINE[i+1];if(q&&!q[2]){const P=[];for(let k=0;k<=4;k++){const t=k/4,x=p[0]+(q[0]-p[0])*t,z=p[1]+(q[1]-p[1])*t;P.push([x,(y+.48)*(1-t)+(Y(q[0],q[1])+.48)*t-Math.sin(t*Math.PI)*.3,z,.018])}m.tube(P,4,T,.55)}}
    // the fence round it all
    for(let i=0;i<72;i++){const a=i/72*6.283,b=(i+1)/72*6.283,x=Math.cos(a)*W.R,z=Math.sin(a)*W.R,X=Math.cos(b)*W.R,Z=Math.sin(b)*W.R,m=cell(x,z);if(Math.abs(x-2)<2&&z>0)continue;m.box(x,Y(x,z)-.2,z,.11,1.7,.11,a,B,.8);for(const h of[.5,.95,1.4])m.tube([[x,Y(x,z)+h,z,.012],[X,Y(X,Z)+h,Z,.012]],3,T,.5)}
    // five poles with five lamps
    W.at.forEach((p,k)=>{const[x,z,w]=p,y=Y(x,z),m=cell(x,z),f=[Math.sin(w),-Math.cos(w)],L=[x+f[0]*.62,y+3.18,z+f[1]*.62];pole(m,[[x,y-.3,z,.1],[x,y+3.6,z,.075]],.09,.9,7);m.tube([[x,y+3.5,z,.03],[x+f[0]*.34,y+3.62,z+f[1]*.34,.028],[x+f[0]*.62,y+3.5,z+f[1]*.62,.028],[L[0],L[1]+.1,L[2],.026]],6,T,.6);
      // the enamel hat, open below
      m.tube([[L[0],L[1]+.22,L[2],.05],[L[0],L[1]+.16,L[2],.1],[L[0],L[1]+.03,L[2],.3],[L[0],L[1]-.03,L[2],.33]],14,T,.75);m.ball(L[0],L[1]-.05,L[2],.075,.095,.075,10,MAT.LAMP,k);
      const s=[x+f[0]*.14,y+1.12,z+f[1]*.14];m.box(s[0],s[1],s[2],.26,.38,.14,w,T,.85);m.box(s[0]+f[0]*.09,s[1]+.12,s[2]+f[1]*.09,.05,.16,.05,w,B,1,.3);m.tube([[x,y+.02,z,.022],[x+f[0]*.1,y+.5,z+f[1]*.1,.02],[s[0],s[1],s[2],.02]],4,T,.5);solid(x,z,.14);
      W.lamps.push({x:L[0],y:L[1]-.05,z:L[2],sx:s[0],sy:s[1]+.2,sz:s[2],px:x,pz:z,yaw:w})});
    hut(-8.4,31.6,.5);caravan(21.4,21.6,1.25);tents();bridge();swings();cabin();van();board(1.5,38.5,.12);camp(13.5,23.5);
    // what the man before left behind, and the five spare fuses of the second order
    const spot=([x,z])=>{const q=W.push({x,z},.32);return{x:q.x,z:q.z,y:W.floor(q.x,q.z)}};
    W.papers=[[1.5,37.8],[-6.6,30.2],[12.4,23.2],[11.8,16.4],[BR.x,BR.z],[4,-25.6],[-26.6,-4.6]].map(spot);
    W.fuses=[[-10.8,30.6],[22.6,17.4],[19.2,12.4],[.4,-27.8],[-26.2,-8.4]].map(spot);
    for(const p of W.papers){const m=cell(p.x,p.z);m.box(p.x,p.y,p.z,.34,.03,.26,p.x*3,T,1);m.box(p.x+.06,p.y+.03,p.z-.02,.07,.05,.07,p.z,B,.8)}
    W.chunks=[...cells.values()]};
  const loc=(x,z,yaw)=>{const c=Math.cos(yaw),s=Math.sin(yaw);return(u,v)=>[x+u*c-v*s,z+u*s+v*c]};
  function hut(x,z,w){const m=cell(x,z),y=Y(x,z)-.1,P=loc(x,z,w),b=(u,v,h,sx,sy,sz,a=.8,k=B)=>{const p=P(u,v);m.box(p[0],y+h,p[1],sx,sy,sz,w,k,a)};
    b(0,0,0,2.1,.18,2.1,.6);b(-1,0,.1,.08,2.3,2,.75);b(1,0,.1,.08,2.3,2,.75);b(0,1,.1,2,2.3,.08,.75);b(0,-1,.1,2,1,.08,.8);b(0,-1,2,2,.4,.08,.8);b(-.96,-1,1,.1,1.1,.1,.9);b(.96,-1,1,.1,1.1,.1,.9);b(0,-1.1,1.08,2,.07,.4,1);
    const r=P(0,-.1);m.box(r[0],y+2.42,r[1],2.7,.12,2.7,w,B,.9,.07);b(.2,.2,.1,.45,.45,.45,.7);b(.2,.42,.55,.45,.6,.06,.7);wall(x,z,2.2,2.2,w);
    // the barrier across the way in, stuck half up
    const q=P(2.2,-1.6),yy=Y(q[0],q[1]);m.box(q[0],yy-.1,q[1],.22,1.15,.22,w,T,.7);solid(q[0],q[1],.18);for(let i=0;i<9;i++){const t=i*.48,a=.34,e=P(2.2+t*Math.cos(a)+.24,-1.6);m.tube([[...at3(P(2.2+t*Math.cos(a),-1.6),yy+.98+t*Math.sin(a)),.055],[...at3(P(2.2+(t+.48)*Math.cos(a),-1.6),yy+.98+(t+.48)*Math.sin(a)),.055]],6,T,i%2?.25:1)}}
  const at3=(p,y)=>[p[0],y,p[1]];
  function caravan(x,z,w){const m=cell(x,z),y=Y(x,z)+.42,P=loc(x,z,w);const sec=[[-2.2,.5,1.5],[-2.05,.15,1.95],[-1.2,0,2.12],[1.2,0,2.12],[2.0,.12,1.95],[2.2,.55,1.4]];/* a rounded body: the same outline on both sides */
    for(const s of[-1,1]){for(let i=0;i<5;i++){const a=sec[i],b=sec[i+1],q=(u,h)=>at3(P(u,s*1.02),y+h),A=q(a[0],a[1]),Bb=q(b[0],b[1]),Cc=q(b[0],b[2]),D=q(a[0],a[2]);s<0?m.face(Bb,A,D,Cc,B,.85,1):m.face(A,Bb,Cc,D,B,.85,1)}}
    const ring=[...sec.map(s=>[s[0],s[2]]),...sec.slice().reverse().map(s=>[s[0],s[1]])];ring.forEach((a,i)=>{const b=ring[(i+1)%ring.length];m.face(at3(P(a[0],1.02),y+a[1]),at3(P(b[0],1.02),y+b[1]),at3(P(b[0],-1.02),y+b[1]),at3(P(a[0],-1.02),y+a[1]),B,.8)});
    const b=(u,v,h,sx,sy,sz,a,k=T,t=0)=>{const p=P(u,v);m.box(p[0],y+h,p[1],sx,sy,sz,w+t,k,a)};for(const s of[-1,1]){b(0,s*1.03,.78,4.1,.07,.03,1);b(0,s*1.03,.66,4.1,.05,.03,1)}b(-.95,-1.04,1.05,1.0,.66,.04,.12);b(-.95,-1.06,1.02,1.1,.05,.06,1);b(.75,-1.04,.12,.66,1.8,.05,.55,B);b(.52,-1.09,1,.05,.16,.05,1);b(-.95,-1.07,1.05,.05,.66,.03,.9);
    b(.75,-1.45,-.4,.7,.2,.4,.7,B);for(const s of[-1,1]){const p=P(-.2,s*.95);for(const q of[0]){m.tube([[p[0]-Math.sin(w)*s*-.1,y-.05,p[1]+Math.cos(w)*s*-.1,.33],[p[0]-Math.sin(w)*s*.1,y-.05,p[1]+Math.cos(w)*s*.1,.33]],12,B,.35)}}b(2.7,0,-.1,1.1,.07,.1,.7,B);wall(x,z,4.5,2.1,w);
    // the awning, fallen on one side
    const q=(u,v,h)=>at3(P(u,v),y+h),A=q(-2,-1.05,1.95),Bb=q(.2,-1.05,1.95),Cc=q(.1,-2.9,1.55),D=q(-2.1,-2.9,.5);m.face(A,Bb,Cc,D,B,.9);pole(m,[[...Cc,.025],[...at3(P(.1,-2.9),Y(...P(.1,-2.9))),.025]],.025,.9,4)}
  function camp(x,z){const m=cell(x,z),y=Y(x,z);for(let i=0;i<9;i++){const a=i/9*6.28;m.ball(x+Math.cos(a)*.62,Y(x,z)+.07,z+Math.sin(a)*.62,.17,.13,.14,7,B,.7)}for(let i=0;i<4;i++){const a=i*1.5+.3;m.tube([[x+Math.cos(a)*.5,y+.06,z+Math.sin(a)*.5,.05],[x-Math.cos(a)*.2,y+.24,z-Math.sin(a)*.2,.045]],5,B,.3)}
    for(const[u,v,w]of[[-1.7,.3,1.3],[1.2,1.5,-2.2]]){const P=loc(x+u,z+v,w),yy=Y(x+u,z+v),b=(a,c,h,sx,sy,sz,t=0)=>{const p=P(a,c);m.box(p[0],yy+h,p[1],sx,sy,sz,w,B,.85,t)};b(0,0,.42,.5,.04,.46);b(0,.24,.44,.5,.5,.04,-.15);for(const s of[-1,1]){const A=P(s*.24,-.24),C2=P(s*.24,.24);pole(m,[[A[0],yy,A[1]],[C2[0],yy+.62,C2[1]]],.014,1,4);pole(m,[[C2[0],yy,C2[1]],[A[0],yy+.62,A[1]]],.014,1,4)}solid(x+u,z+v,.3)}}
  function tents(){for(const[x,z,w,f]of[[10.5,17.5,.7,1],[12.8,14.2,2.3,.55],[20.5,13,-.6,1]]){const m=cell(x,z),y=Y(x,z),P=loc(x,z,w),q=(u,v,h)=>at3(P(u,v),y+h),H=1.25*f;m.face(q(-.95,1.2,0),q(-.95,-1.2,0),q(0,-1.2,H),q(0,1.2,H*.95),B,.85);m.face(q(.95,-1.2,0),q(.95,1.2,0),q(0,1.2,H*.95),q(0,-1.2,H),B,.85);const a=q(-.95,1.2,0),b=q(.95,1.2,0),c=q(0,1.2,H*.95);m.face(a,b,c,c,B,.7);m.face(q(-.95,-1.2,0),q(-.3,-1.25,0),q(0,-1.2,H),q(0,-1.2,H),B,.8);pole(m,[q(0,-1.25,0),q(0,-1.25,H+.1)],.02,1,4);for(const s of[-1,1])m.tube([[...q(0,s*1.2,H),.008],[...q(s*.3,s*2.4,0),.008]],3,T,.8);solid(x,z,.9)}}
  function bridge(){const m=cell(BR.x,BR.z),n=17;for(let i=0;i<n;i++){if(i===6||i===11)continue;const x=BR.x-BR.l+.25+i*(2*BR.l-.5)/(n-1),y=W.floor(x,BR.z);m.box(x,y-.07,BR.z,.4,.07,2.1,(R()-.5)*.1,B,.7+R()*.3)}for(const s of[-1,1]){const P=[];for(let i=0;i<=8;i++){const x=BR.x-BR.l+i*BR.l/4,y=W.floor(x,BR.z);P.push([x,y+1,BR.z+s*1.05,.04]);if(i%2===0)m.box(x,y-.5,BR.z+s*1.05,.09,1.55,.09,0,B,.9)}m.tube(P,5,B,1);m.tube(P.map(p=>[p[0],p[1]-1.12,p[2],.09]),6,B,.6);wall(BR.x,BR.z+s*1.15,BR.l*2-.6,.08)}}
  const SW={x:5,z:-27.5,w:.25};
  function swings(){const{x,z,w}=SW,m=cell(x,z),P=loc(x,z,w),y=Y(x,z);for(const s of[-1,1])for(const f of[-1,1]){const A=P(s*1.9,f*.9),T2=P(s*1.6,0);m.tube([[A[0],Y(...A)-.1,A[1],.05],[T2[0],y+2.35,T2[1],.045]],6,B,.9);solid(A[0],A[1],.1)}const a=P(-1.75,0),b=P(1.75,0);m.tube([[a[0],y+2.35,a[1],.05],[b[0],y+2.35,b[1],.05]],6,B,.9);
    for(const u of[-1.1,-.6]){const t=P(u,0),d=P(u,.05);m.tube([[t[0],y+2.3,t[1],.012],[d[0],y+.5,d[1],.012]],3,T,.9)}const c=P(-.85,.05);m.box(c[0],y+.46,c[1],.6,.05,.24,w,B,1);
    // the one that still moves is a mesh of its own, hung from its own top
    const k=W.swing=new Mesh();for(const u of[-.25,.25])k.tube([[u,0,0,.012],[u,-1.84,0,.012]],3,T,.9);k.box(0,-1.9,0,.6,.05,.24,0,B,1);const t=P(.85,0);W.swingAt=[t[0],y+2.3,t[1],w];
    // a slide, and a horse on a spring
    const q=P(-4.6,-.6),f=loc(q[0],q[1],1.1),yy=Y(...q),g=(u,v,h)=>at3(f(u,v),yy+h);m.face(g(-.3,-1.6,.12),g(.3,-1.6,.12),g(.3,.7,1.7),g(-.3,.7,1.7),B,1);for(const s of[-1,1]){pole(m,[g(s*.3,.75,-.1),g(s*.3,.75,2.3)],.035,.9);m.tube([[...g(s*.3,-1.6,.25),.03],[...g(s*.3,.7,1.85),.03]],4,T,.9)}for(let i=1;i<6;i++)m.tube([[...g(-.3,.78,i*.29),.02],[...g(.3,.78,i*.29),.02]],4,T,.9);solid(q[0],q[1],.55)}
  function cabin(){const x=-28.5,z=-6,m=cell(x,z),y=CB+.05,b=(u,v,h,sx,sy,sz,a=.8,k=B,t=0)=>m.box(x+u,y+h,z+v,sx,sy,sz,t,k,a);b(0,0,-.6,6.2,.9,8.2,.5);
    // log walls with a door and a window to the east
    for(let i=0;i<8;i++){const h=.32+i*.29,r=.15;const log=(x1,z1,x2,z2)=>m.tube([[x+x1,y+h+r,z+z1,r],[x+x2,y+h+r,z+z2,r]],7,B,.82);log(-3,-2.6,1.2,-2.6);log(-3,2.6,1.2,2.6);log(-2.9,-2.8,-2.9,2.8);if(i<6){log(1,-2.8,1,-1.1);log(1,-.1,1,.6);if(i<2||i>4)log(1,.6,1,1.8);log(1,1.8,1,2.8)}else log(1,-2.8,1,2.8)}
    b(1,-.6,.3,.08,1.95,.96,.5);b(1.06,-.28,1.2,.08,.1,.1,1,T);b(1.02,1.2,.95,.05,.75,1.1,.1);b(1.08,1.2,.95,.05,.75,.05,.9);b(1.1,1.2,1.3,.05,.05,1.1,.9);
    const q=(u,v,h)=>[x+u,y+h,z+v];m.face(q(3.1,-3.3,2.35),q(3.1,3.3,2.35),q(-.9,3.3,4.2),q(-.9,-3.3,4.2),B,.75,1);m.face(q(-3.4,3.3,2.5),q(-3.4,-3.3,2.5),q(-.9,-3.3,4.2),q(-.9,3.3,4.2),B,.7,1);for(const s of[-1,1]){const a=q(-3,s*2.6,2.6),c=q(1.2,s*2.6,2.6),d=q(-.9,s*2.6,4.1);m.face(a,c,d,d,B,.6)}
    for(const s of[-2.9,-1.9,2.9]){pole(m,[q(2.7,s,0),q(2.7,s,2.5)],.07,.9,6);solid(x+2.7,z+s,.1)}m.tube([[...q(2.7,2.9,1.1),.04],[...q(2.7,.2,1.1),.04]],5,B,.9);b(1.6,1.6,.3,.5,.45,1.5,.8);m.tube([[...q(-1.8,-1.2,3.4),.12],[...q(-1.8,-1.2,4.9),.12]],8,T,.5);
    wall(x-.9,z,4.3,5.5);wall(x+2.7,z+1.55,.1,2.7);for(let i=0;i<7;i++)m.tube([[x-.6+(i%4)*.3,y+.1+(i>3?.26:0),z+3.3,.13],[x-.6+(i%4)*.3,y+.1+(i>3?.26:0),z+4.1,.13]],7,B,.8)}
  function board(x,z,w){const m=cell(x,z),y=Y(x,z),P=loc(x,z,w),b=(u,v,h,sx,sy,sz,a,k=B)=>{const p=P(u,v);m.box(p[0],y+h,p[1],sx,sy,sz,w,k,a)};b(-.85,0,-.2,.11,2.3,.11,.9);b(.85,0,-.2,.11,2.3,.11,.9);b(0,0,.9,1.7,1,.06,.85);const r=P(0,0);m.box(r[0],y+2.05,r[1],2.1,.07,.6,w,B,.9);b(-.3,.05,1.15,.7,.5,.03,1,T);b(.45,.05,1.3,.35,.45,.03,1,T);b(.42,.05,1.02,.3,.2,.03,1,T);solid(...P(-.85,0),.12);solid(...P(.85,0),.12)}
  function van(){const[x,z]=W.van,m=cell(x,z),y=Y(x,z)+.38,b=(u,v,h,sx,sy,sz,a=.9,k=B)=>m.box(x+u,y+h,z+v,sx,sy,sz,0,k,a),q=(u,v,h)=>[x+u,y+h,z+v];
    // the side seen from the side: nose to -z
    const out=[[2.3,0],[2.3,1.75],[2.15,1.9],[-.9,1.9],[-1.75,1.05],[-2.35,.85],[-2.42,.2],[-2.35,0]];for(const s of[-1,1])for(const k of[[[2.3,0],[-2.35,0],[-2.42,.2],[2.3,.2]],[[2.3,.2],[-2.42,.2],[-2.35,.85],[2.3,.85]],[[2.3,.85],[-2.35,.85],[-1.75,1.05],[2.3,1.05]],[[2.3,1.05],[-1.75,1.05],[-.9,1.9],[2.3,1.9]]]){const P=k.map(c=>q(s*.95,...c));s<0?m.face(P[1],P[0],P[3],P[2],B,.8,1):m.face(...P,B,.8,1)}
    out.forEach((a,i)=>{const c=out[(i+1)%out.length];m.face(q(-.95,...a),q(.95,...a),q(.95,...c),q(-.95,...c),B,i===3?.12:.85)});
    for(const s of[-1,1]){b(s*.96,-.85,1.08,.03,.6,1,.12);b(s*.97,.9,.9,.02,.5,1.3,1,T);b(s*.975,.9,1,.02,.3,.3,.05,T);b(s*1.1,-1.35,1.05,.25,.22,.1,.5);for(const k of[-1.55,1.45]){m.tube([[x+s*.98,y+.02,z+k,.36],[x+s*.8,y+.02,z+k,.36]],14,B,.25);m.ball(x+s*.98,y+.02,z+k,.04,.17,.17,8,T,.7)}m.ball(x+s*.66,y+.62,z-2.4,.15,.13,.07,10,MAT.LAMP,6)}
    b(0,-2.45,.05,1.95,.18,.1,.9,T);b(0,-2.44,.5,.9,.2,.05,.3);wall(x,z,2,4.9);W.lights=[x,y+.62,z-2.55]}
  return W})();
