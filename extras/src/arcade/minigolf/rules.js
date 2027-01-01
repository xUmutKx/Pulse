/* Mini golf: the eighteen holes, how the ball rolls on them, and whose stroke it is. u runs along a hole (-9.5..9.5), v across (-4.6..4.6).
   While a ball rolls only + - * / and roots are used, turning things take their angle from a table of rounded numbers, and every picture is as long as the last: each phone comes to the same end. */
const Rules=(()=>{const R=.24,CUP=.4,MAX=25,TOP=9,root=Math.sqrt,SIN=Array.from({length:720},(_,i)=>Math.round(Math.sin(i*Math.PI/360)*1e6)/1e6),sn=i=>SIN[((i%720)+720)%720],cs=i=>sn(i+180);
  /* P the edge · b blocks [x,y,w,h,turned (half degrees),what it is] · c round things [x,y,r,bounce,what] · s slopes [x0,y0,x1,y1,pull u,pull v] · w sand · a water · k push pads [x,y,w,h,u,v]
     m mills [x,y,length,arms,half degrees a picture] · g gates [x,y,w,h,du,dv,pictures there and back] · t tubes [x,y,X,Y,out u,out v] */
  const box=(a,b,c,d)=>[[a,b],[c,b],[c,d],[a,d]];
  const ROOM=[
    {n:['The Rug','Halı'],par:2,tee:[-7,0],cup:[6.5,0],P:box(-8.5,-2,8.5,2),b:[[0,1.25,1.1,1.5,0,'dice'],[0,-1.25,1.1,1.5,0,'dice']]},
    {n:['Two Books','İki Kitap'],par:2,tee:[-7,-1.8],cup:[6.8,1.8],P:box(-8.5,-3.2,8.5,3.2),b:[[-2.6,-1.3,1.1,3.8,0,'book'],[2.6,1.3,1.1,3.8,0,'book']]},
    {n:['Round the Corner','Köşeyi Dön'],par:3,tee:[-7.4,2.6],cup:[6.8,-2.6],P:[[-9,1],[-1.6,1],[-1.6,-4.2],[8.6,-4.2],[8.6,-1],[1.6,-1],[1.6,4.2],[-9,4.2]],c:[[0,2.6,.5,1.1,'cup']]},
    {n:['Dominoes','Domino'],par:3,tee:[-7.5,0],cup:[7.3,0],P:box(-9,-3.4,9,3.4),b:[[-4.6,-1.9,.45,2.6,0,'domino'],[-2.3,1.9,.45,2.6,0,'domino'],[0,-1.2,.45,2.6,0,'domino'],[2.3,1.9,.45,2.6,0,'domino'],[4.6,-1.9,.45,2.6,0,'domino'],[4.6,1.9,.45,1.5,0,'domino']]},
    {n:['Spilt Sugar','Dökülen Şeker'],par:3,tee:[-7.4,-2],cup:[7,2],P:box(-9,-3.8,9,3.8),w:[[-2.4,-3.8,1.4,.2],[2.6,.2,5,3.8]],c:[[-4,1.8,.75,1,'tea'],[1.8,-2.2,.75,1,'tea'],[5.8,-1,.6,1.1,'cup']]},
    {n:['The Ruler Bridge','Cetvel Köprü'],par:3,tee:[-7.6,0],cup:[7.4,0],P:box(-9,-3.4,9,3.4),a:[[-3.4,-3.4,3.4,-.75],[-3.4,.75,3.4,3.4]],c:[[5.2,0,.4,1.1,'pawn'],[-5.2,-1.6,.4,1.1,'pawn'],[-5.2,1.6,.4,1.1,'pawn']]},
    {n:['Chess Match','Satranç Maçı'],par:3,tee:[-7.6,-3],cup:[7.4,3],P:box(-9,-4.2,9,4.2),c:[[-4,-2.2,.42,1.1,'pawn'],[-4,.4,.42,1.1,'pawn'],[-4,3,.42,1.1,'pawn'],[-1.4,-.9,.5,1.1,'rook'],[-1.4,1.8,.5,1.1,'rook'],[-1.4,-3.4,.5,1.1,'rook'],[1.4,.4,.55,1.1,'queen'],[1.4,-2.2,.42,1.1,'pawn'],[1.4,3,.42,1.1,'pawn'],[4.2,-.9,.5,1.1,'rook'],[4.2,1.8,.55,1.1,'king'],[4.2,-3.4,.5,1.1,'rook']]},
    {n:['The Cardboard Mill','Karton Değirmen'],par:3,tee:[-7.6,0],cup:[7.2,0],P:[[-9,-2.2],[-1,-2.2],[-1,-3.6],[9,-3.6],[9,3.6],[-1,3.6],[-1,2.2],[-9,2.2]],m:[[1.6,0,2.5,4,2]],s:[[4.6,-3.6,5.8,3.6,-7,0]]},
    {n:['Down the Drawers','Çekmecelerden Aşağı'],par:4,tee:[-8,3.2],cup:[7.8,-3.2],P:box(-9.2,-4.4,9.2,4.4),b:[[-5.4,1.2,.5,6.4,0,'book'],[-1.8,-1.2,.5,6.4,0,'book'],[1.8,1.2,.5,6.4,0,'book'],[5.4,-1.2,.5,6.4,0,'book']],g:[[-3.6,0,1.1,.5,0,2.6,260],[3.6,0,1.1,.5,0,2.6,200]],c:[[0,2.2,.4,1.2,'cup']]}];
  const NEON=[
    {n:['Ignition','Ateşleme'],par:2,tee:[-7.6,0],cup:[7,0],P:box(-9,-2.4,9,2.4),k:[[-3.4,0,1.6,1.8,16,0]],c:[[2.2,0,.6,1.35,'bump']]},
    {n:['Zigzag','Zikzak'],par:3,tee:[-8,-3],cup:[8,3],P:[[-9.2,-4.2],[-3.4,-4.2],[-3.4,-.9],[1.8,-.9],[1.8,1.8],[9.2,1.8],[9.2,4.2],[-.6,4.2],[-.6,1.5],[-5.8,1.5],[-5.8,-1.8],[-9.2,-1.8]]},
    {n:['Pinball','Tilt'],par:3,tee:[-7.8,0],cup:[7.4,0],P:box(-9,-4,9,4),c:[[-3,-1.8,.8,1.45,'bump'],[-3,1.8,.8,1.45,'bump'],[0,0,.9,1.45,'bump'],[3,-1.8,.8,1.45,'bump'],[3,1.8,.8,1.45,'bump'],[5.4,0,.5,1.3,'bump']]},
    {n:['Wormhole','Solucan Deliği'],par:2,tee:[-7.6,-2.6],cup:[7.4,2.6],P:box(-9,-4.2,9,4.2),b:[[0,0,.5,8.4,0,'bar']],t:[[-2.4,2.2,2.6,-2.4,1,0]],s:[[2.4,.2,5,4.2,0,-6]]},
    {n:['The Rotor','Rotor'],par:3,tee:[-7.8,0],cup:[7.6,0],P:box(-9.2,-3.8,9.2,3.8),m:[[-2.6,0,3,2,3],[3,0,3,2,-3]]},
    {n:['Current','Akıntı'],par:3,tee:[-8,-3],cup:[7.8,-3],P:box(-9.2,-4.2,9.2,4.2),b:[[0,-2.1,.5,4.2,0,'bar']],s:[[-4.5,-4.2,-.25,4.2,0,7],[.25,-4.2,4.5,4.2,0,-7]],c:[[0,2.8,.45,1.3,'bump']]},
    {n:['Islands','Adalar'],par:3,tee:[-7.8,0],cup:[7.6,0],P:box(-9.2,-4,9.2,4),a:[[-4.6,-4,-2.4,-.9],[-4.6,.9,-2.4,4],[-1.2,-1.5,1.2,1.5],[2.4,-4,4.6,-.9],[2.4,.9,4.6,4]],c:[[6.2,-1.5,.45,1.3,'bump'],[6.2,1.5,.45,1.3,'bump']]},
    {n:['Airlock','Hava Kilidi'],par:3,tee:[-8,0],cup:[7.8,0],P:box(-9.2,-3.2,9.2,3.2),b:[[-3.2,-2.1,.5,2.2,0,'bar'],[-3.2,2.1,.5,2.2,0,'bar'],[1.2,-2.1,.5,2.2,0,'bar'],[1.2,2.1,.5,2.2,0,'bar']],g:[[-3.2,0,.36,1.5,0,1.6,150],[1.2,0,.36,1.5,0,-1.6,210]],m:[[4.9,0,1.9,3,-2]]},
    {n:['Supernova','Süpernova'],par:4,tee:[-8.2,3.4],cup:[0,0],P:box(-9.4,-4.5,9.4,4.5),b:[[0,-2,3,.4,0,'bar'],[0,2,3,.4,0,'bar'],[-1.7,-1.1,.4,2.2,0,'bar'],[1.7,1.1,.4,2.2,0,'bar'],[-5,1.4,.4,6.2,0,'bar'],[5,-1.4,.4,6.2,0,'bar']],m:[[-3.3,-2.9,1.2,2,4]],k:[[7.2,3.2,1.6,1.4,-15,0]],c:[[7.2,-3.3,.5,1.4,'bump'],[-7.2,-3.3,.5,1.4,'bump']],w:[[2.4,-4.5,4.6,-2.6]]}];
  const COURSES=[ROOM,NEON];
  for(const C of COURSES)for(const h of C){h.E=[];const ring=l=>l.forEach((p,i)=>{const q=l[(i+1)%l.length];h.E.push([p[0],p[1],q[0],q[1]])});ring(h.P);for(const[x,y,w,g,a]of h.b||[]){const C=cs(a||0),N=sn(a||0);ring([[-w/2,-g/2],[w/2,-g/2],[w/2,g/2],[-w/2,g/2]].map(([p,q])=>[x+p*C-q*N,y+p*N+q*C]))}}
  const hole=S=>COURSES[S.c][S.h],inside=(P,x,y)=>{let o=false;for(let i=0,j=P.length-1;i<P.length;j=i++)if(P[i][1]>y!==P[j][1]>y&&x<(P[j][0]-P[i][0])*(y-P[i][1])/(P[j][1]-P[i][1])+P[i][0])o=!o;return o},at=(l,x,y)=>(l||[]).find(q=>x>q[0]&&x<q[2]&&y>q[1]&&y<q[3]);
  /** How far a gate has slid at picture [f]. */
  const slide=(g,f)=>{const n=g[6],t=((f%n)+n)%n/n,u=t<.5?t*2:2-t*2;return u*u*(3-2*u)*2-1};
  /** The ball b={x,y,a,b} rolls on hole [H] from picture [f0] of its clock. o: {cup, water, ev, n}. */
  function run(H,b,f0,see){const o={cup:0,water:0,ev:[],n:0};let gone=0;const say=(f,k,v=0)=>o.ev.push([f,k,v]);
    for(let f=0;f<1500;f++){if(see)see(b.x,b.y,f);o.n=f+1;let v=root(b.a*b.a+b.b*b.b);const s0=at(H.s,b.x,b.y);if(v<.12&&!s0){const k=at2(H.k,b.x,b.y);if(!k&&!near(H,b,f0+f))break}const n=Math.max(2,Math.ceil(v/60/.1)),t=1/60/n;
      for(let i=0;i<n;i++){const F=f0+f+i/n,sand=at(H.w,b.x,b.y),sl=at(H.s,b.x,b.y),pad=at2(H.k,b.x,b.y);if(sl){b.a+=sl[4]*t;b.b+=sl[5]*t}if(pad){b.a+=pad[4]*t*2.4;b.b+=pad[5]*t*2.4}v=root(b.a*b.a+b.b*b.b);const d=(sand?15:2.3)+v*(sand?1.6:.3),w=v>d*t?1-d*t/v:0;b.a*=w;b.b*=w;if(v>MAX*1.15){b.a*=MAX*1.15/v;b.b*=MAX*1.15/v}b.x+=b.a*t;b.y+=b.b*t;
        const hit=(x,y,e,va,vb,k)=>{/* away from the point x,y */const X=b.x-x,Y=b.y-y,q=X*X+Y*Y;if(q>=R*R||q===0)return;const l=root(q),p=X/l,r=Y/l;b.x=x+p*R;b.y=y+r*R;const c=(b.a-va)*p+(b.b-vb)*r;if(c<0){b.a-=(1+e)*c*p;b.b-=(1+e)*c*r;if(c<-.8)say(f,k,-c)}},seg=(x0,y0,x1,y1,e,va,vb,k)=>{const X=x1-x0,Y=y1-y0,z=Math.max(0,Math.min(1,((b.x-x0)*X+(b.y-y0)*Y)/(X*X+Y*Y)));hit(x0+X*z,y0+Y*z,e,typeof va==='function'?va(z):va,typeof vb==='function'?vb(z):vb,k)};
        for(const e of H.E)seg(e[0],e[1],e[2],e[3],.74,0,0,'wall');
        for(const c of H.c||[]){const X=b.x-c[0],Y=b.y-c[1],q=X*X+Y*Y,z=c[2]+R;if(q<z*z&&q>0){const l=root(q),p=X/l,r=Y/l;b.x=c[0]+p*z;b.y=c[1]+r*z;const u=b.a*p+b.b*r;if(u<0){const e=c[3]>1.25?c[3]:.8;let j=-(1+e*(c[3]>1.25?.72:1))*u;if(c[3]>1.25)j=Math.max(j,-u+4.5);b.a+=j*p;b.b+=j*r;say(f,c[3]>1.25?'bump':'thing',-u);if(c[3]>1.25)o.ev[o.ev.length-1][3]=H.c.indexOf(c)}}}
        for(const m of H.m||[])for(let k=0;k<m[3];k++){const a=Math.round(F*m[4]+k*720/m[3]),C=cs(a),N=sn(a),sp=m[4]*.00872665*60;seg(m[0],m[1],m[0]+C*m[2],m[1]+N*m[2],.5,z=>-N*m[2]*z*sp,z=>C*m[2]*z*sp,'mill')}
        for(const g of H.g||[]){const u=slide(g,F),u2=slide(g,F+1),x=g[0]+g[4]*u,y=g[1]+g[5]*u,va=g[4]*(u2-u)*60,vb=g[5]*(u2-u)*60,a=g[2]/2,c=g[3]/2;for(const[p,q,r,s]of[[-a,-c,a,-c],[a,-c,a,c],[a,c,-a,c],[-a,c,-a,-c]])seg(x+p,y+q,x+r,y+s,.5,va,vb,'mill')}
        for(const q of H.t||[])if(!gone&&(b.x-q[0])**2+(b.y-q[1])**2<.2){const l=Math.max(5,v);b.x=q[2]+q[4]*.5;b.y=q[3]+q[5]*.5;b.a=q[4]*l*.8;b.b=q[5]*l*.8;gone=1;say(f,'tube')}
        if(at(H.a,b.x,b.y)){o.water=1;say(f,'splash',v);return o}
        const X=b.x-H.cup[0],Y=b.y-H.cup[1],q=X*X+Y*Y;if(q<CUP*CUP){v=root(b.a*b.a+b.b*b.b);if(v<10.5||q<.02&&v<14){b.x=H.cup[0];b.y=H.cup[1];o.cup=1;say(f,'cup',v);return o}/* too fast: the lip turns it a little */const s=b.a*Y-b.b*X>0?1:-1,w=.05*s;const a=b.a*.985-b.b*w,c=b.b*.985+b.a*w;b.a=a;b.b=c}}
      if(!inside(H.P,b.x,b.y)){o.water=1;say(f,'splash');return o}}
    return o}
  const at2=(l,x,y)=>(l||[]).find(q=>Math.abs(x-q[0])<q[2]/2&&Math.abs(y-q[1])<q[3]/2);
  /** Does something that moves reach the ball soon? It is not at rest then. */
  function near(H,b,F){for(const m of H.m||[])if((b.x-m[0])**2+(b.y-m[1])**2<(m[2]+R)**2)return true;for(const g of H.g||[])if(Math.abs(b.x-g[0])<Math.abs(g[4])+g[2]/2+R&&Math.abs(b.y-g[1])<Math.abs(g[5])+g[3]/2+R)return true;return false}
  const make=(c,n)=>({c,n,h:0,turn:0,pos:[],st:[],done:[],card:[],phase:'play',shots:0}),tee=S=>{const t=hole(S).tee;S.pos=Array.from({length:S.n},()=>t.slice());S.st=Array(S.n).fill(0);S.done=Array(S.n).fill(0);S.phase='play';/* who was best begins */const l=S.card[S.card.length-1];S.turn=l?l.indexOf(Math.min(...l)):0;return S};
  const ok=n=>typeof n==='number'&&isFinite(n);
  /** Player [j] strikes: v={d:[u,v], f:0..1, c: the picture the clock of the hole shows}. */
  function shoot(S,j,v,see){if(S.phase!=='play'||S.turn!==j||S.done[j])throw Error('turn');if(!v||!Array.isArray(v.d)||![v.d[0],v.d[1],v.f,v.c].every(ok)||v.f<0||v.f>1||v.c<0||v.c>1e9||v.c%1)throw Error('kind');const n=root(v.d[0]**2+v.d[1]**2);if(!(n>.5&&n<2))throw Error('kind');
    const p=S.pos[j],s=1+(MAX-1)*v.f*(.35+.65*v.f),b={x:p[0],y:p[1],a:v.d[0]/n*s,b:v.d[1]/n*s},o=run(hole(S),b,v.c,see);S.st[j]++;S.shots++;if(o.water)S.st[j]++;else S.pos[j]=[b.x,b.y];if(o.cup)S.done[j]=1;else if(S.st[j]>=TOP){S.st[j]=TOP+1;S.done[j]=2;o.lost=1}
    if(S.done.every(Boolean)){S.card.push(S.st.slice());S.phase=S.card.length>=9?'end':'next'}else do S.turn=(S.turn+1)%S.n;while(S.done[S.turn]);return o}
  const next=S=>{S.h++;return tee(S)},sum=(S,j)=>S.card.reduce((a,l)=>a+l[j],0),par=S=>COURSES[S.c].slice(0,S.card.length).reduce((a,h)=>a+h.par,0);

  // ---------------------------------------------------------------- the house: how far it still is from everywhere, and the stroke that ends nearest
  const Q=.3,GW=66,GH=34,far=new Map(),gi=(x,y)=>Math.max(0,Math.min(GW-1,Math.round((x+9.75)/Q)))+GW*Math.max(0,Math.min(GH-1,Math.round((y+4.95)/Q)));
  function field(H){let D=far.get(H);if(D)return D;const open=new Uint8Array(GW*GH);D=new Float32Array(GW*GH).fill(99);for(let j=0;j<GH;j++)for(let i=0;i<GW;i++){const x=i*Q-9.75,y=j*Q-4.95;if(!inside(H.P,x,y)||at(H.a,x,y))continue;let c=1;for(const e of H.E){const X=e[2]-e[0],Y=e[3]-e[1],z=Math.max(0,Math.min(1,((x-e[0])*X+(y-e[1])*Y)/(X*X+Y*Y)));if((x-e[0]-X*z)**2+(y-e[1]-Y*z)**2<R*R)c=0}for(const b of H.b||[])if(Math.abs(x-b[0])<b[2]/2&&Math.abs(y-b[1])<b[3]/2)c=0;for(const o of H.c||[])if((x-o[0])**2+(y-o[1])**2<(o[2]+R)**2)c=0;open[j*GW+i]=c}
    const l=[gi(...H.cup)];D[l[0]]=0;const S8=[[1,0,1],[-1,0,1],[0,1,1],[0,-1,1],[1,1,1.414],[1,-1,1.414],[-1,1,1.414],[-1,-1,1.414]];for(let q=0;q<l.length;q++){const k=l[q],i=k%GW,j=k/GW|0;for(const[a,b,c]of S8){const I=i+a,J=j+b;if(I<0||J<0||I>=GW||J>=GH)continue;const m=J*GW+I;if(!open[m])continue;const d=D[k]+c*Q;if(d<D[m]-1e-4){D[m]=d;l.push(m)}}for(const t of H.t||[])if(Math.abs(i*Q-9.75-t[2])+Math.abs(j*Q-4.95-t[3])<.5){const m=gi(t[0],t[1]);if(D[k]+.6<D[m]){D[m]=D[k]+.6;l.push(m)}}}far.set(H,D);return D}
  const dist=(H,x,y)=>{let m=99;const D=field(H);for(const a of[-.2,.2])for(const b of[-.2,.2])m=Math.min(m,D[gi(x+a,y+b)]);return m};
  function choose(S,lv=1,c=0,r=Math.random){const j=S.turn,H=hole(S),p=S.pos[j],cost=(d,f)=>{const s=1+(MAX-1)*f*(.35+.65*f),b={x:p[0],y:p[1],a:d[0]*s,b:d[1]*s},o=run(H,b,c);if(o.cup)return-20+o.n*.002+f;if(o.water)return 40;const t=dist(H,b.x,b.y);return t+(at(H.w,b.x,b.y)?3:0)+(t>.9?1.4:0)};let best=null;const look=(a,f)=>{const d=[Math.cos(a),Math.sin(a)],v=cost(d,f);if(!best||v<best.v)best={a,f,d,v}},N=[28,54,84][lv],dx=H.cup[0]-p[0],dy=H.cup[1]-p[1],a0=Math.atan2(dy,dx);
    for(let k=0;k<N;k++)for(const f of lv?[.18,.34,.5,.7,.95]:[.25,.5,.8])look(a0+k/N*6.2832,f);{const d=root(dx*dx+dy*dy);for(const g of[.8,1,1.25,1.6])look(a0,Math.min(1,root(d/34)*g))}if(lv){const b=best;for(const a of[-.05,-.025,.025,.05])for(const q of[.85,1,1.15])look(b.a+a,Math.min(1,b.f*q))}
    const bell=()=>r()+r()+r()-1.5,a=best.a+bell()*[.1,.035,.01][lv];return{d:[Math.cos(a),Math.sin(a)],f:Math.max(.04,Math.min(1,best.f*(1+bell()*[.2,.08,.03][lv]))),c}}
  return{R,CUP,MAX,TOP,COURSES,hole,run,make,tee,next,shoot,choose,slide,sum,par,dist,sn,cs}})();
