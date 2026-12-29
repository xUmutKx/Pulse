/* Every Box: the drawing table. A thing is a handful of small solids (a mug is a cup and a wire); a ray per pixel finds what is seen, and the
   pixels get a warm ramp of few tones, a dark rim and bright edges. Nothing is read back from a canvas: every picture is an array of our own.
   World: x runs down to the right, y down to the left, z up. Screen: sx = x-y, sy = (x+y)/2 - z*KZ. The depth of a pixel is its height z:
   on the ray through one pixel a greater z is nearer. */
const KZ=1.22,R3=(()=>{
const VL=Math.hypot(KZ,KZ,1),VX=KZ/VL,VZ=1/VL;
const hex=h=>{if(h.length===3)h=h[0]+h[0]+h[1]+h[1]+h[2]+h[2];return parseInt(h,16)},rgb=n=>[n>>16&255,n>>8&255,n&255];
const mats=new Map();
/* a material in one word: colour/pattern/second colour/scale, then * gloss, ~ metal, % glass, ! its own light, - no edge */
function mat(s){let m=mats.get(s);if(m)return m;let q=s,f={};while('*~%!-'.includes(q[q.length-1])){f[q[q.length-1]]=1;q=q.slice(0,-1)}const p=q.split('/');
  m={c:hex(p[0]),p:p[1]||'',c2:p[2]?hex(p[2]):0,s:+p[3]||0,gl:f['*'],me:f['~'],gs:f['%'],em:f['!'],ne:f['-']};mats.set(s,m);return m}
/* light on a base colour: shade goes to plum, light to cream */
const ramps=new Map();
function ramp(c,l){const k=c*32+(Math.max(0,Math.min(31,Math.round(l*16)|0)));let v=ramps.get(k);if(v!==undefined)return v;const L=(k%32)/16;let[r,g,b]=rgb(c);
  if(L<1){const d=(1-L);r=r*(1-d*.92)+34*d*.5;g=g*(1-d*.98)+20*d*.5;b=b*(1-d*.97)+34*d*.5}else{const d=Math.min(1,(L-1)*1.05);r+=(255-r)*d;g+=(250-g)*d;b+=(226-b)*d}
  v=(255<<24|(Math.max(0,Math.min(255,b))|0)<<16|(Math.max(0,Math.min(255,g))|0)<<8|(Math.max(0,Math.min(255,r))|0))>>>0;ramps.set(k,v);return v}
const hash=(a,b)=>{let h=Math.imul(a|0,374761393)+Math.imul(b|0,668265263)|0;h=Math.imul(h^h>>>13,1274126177);h=Math.imul(h^h>>>15,-2048144777);return((h^h>>>14)>>>0)/4294967296};
const fl=Math.floor,md=(a,n)=>((a%n)+n)%n;
/* patterns: give 1 for the second colour, or a change of tone in out[0] */
const out=[0];
const PAT={
  st:(u,v,s)=>md(u,2*(s||2))<(s||2)?1:0, hs:(u,v,s)=>md(v,2*(s||2))<(s||2)?1:0,
  ck:(u,v,s)=>(fl(u/(s||3))+fl(v/(s||3)))&1, pl:(u,v,s)=>{s=s||5;const a=md(u,s)<s*.4,b=md(v,s)<s*.4;if(a!==b)out[0]=-.04;else if(a)out[0]=-.12;return a||b?1:0},
  dt:(u,v,s)=>{s=s||4;const r=fl(v/s)&1;return Math.hypot(md(u+r*s/2,s)-s/2,md(v,s)-s/2)<s*.27?1:0},
  gd:(u,v,s)=>md(u,s||4)<1||md(v,s||4)<1?1:0, tl:(u,v,s)=>{s=s||8;if(md(u,s)<.8||md(v,s)<.8)return 1;out[0]=(hash(fl(u/s),fl(v/s))-.5)*.1;return 0},
  wd:(u,v,s)=>{const a=v+Math.sin(u*.13)*1.4;out[0]=hash(fl(a/(s||2)),7)*.2-.12+(hash(fl(u/7),fl(a/(s||2)))>.86?-.08:0);return 0},
  wu:(u,v,s)=>{const a=u+Math.sin(v*.13)*1.4;out[0]=hash(fl(a/(s||2)),9)*.2-.12+(hash(fl(v/7),fl(a/(s||2)))>.86?-.08:0);return 0},
  pk:(u,v,s)=>{s=s||8;const r=fl(v/s),q=u+hash(r,3)*60;if(md(v,s)<.8||md(q,46)<.8){out[0]=-.26;return 0}out[0]=hash(r,fl(q/46))*.2-.12+(hash(fl(q/6),fl(v/1.7))>.84?-.07:0);return 0},
  pq:(u,v,s)=>{s=s||12;const a=fl(u/s),b=fl(v/s),h=(a+b)&1,w=h?md(u,s):md(v,s);if(md(w,s/3)<.8){out[0]=-.2;return 0}out[0]=hash(a*3+fl(w/(s/3)),b)*.2-.1;return 0},
  wv:(u,v,s)=>{s=s||2;out[0]=(fl(u/s)+fl(v/s))&1?-.12:.04;return 0}, kn:(u,v,s)=>{s=s||2;out[0]=md(v+(md(u,2*s)<s?md(u,s):s-md(u,s))*.8,s)<s*.45?-.14:.03;return 0},
  zz:(u,v,s)=>{s=s||4;const a=Math.abs(md(u,2*s)-s);return md(v+a,2*s)<s?1:0}, di:(u,v,s)=>{s=s||6;const a=Math.abs(md(u,s)-s/2)+Math.abs(md(v,s)-s/2);return a<s*.3?1:0},
  kl:(u,v,s)=>{s=s||10;const b=fl(v/s),y=md(v,s),x=Math.abs(md(u,s)-s/2);if(y<1)return 1;if(b&1)return x+Math.abs(y-s/2)<s*.36&&x+Math.abs(y-s/2)>s*.12?1:0;return md(y+x,s*.5)<s*.2?1:0},
  fw:(u,v,s)=>{s=s||7;const r=fl(v/s),q=fl((u+(r&1)*s/2)/s),x=md(u+(r&1)*s/2,s)-s/2,y=md(v,s)-s/2,d=Math.abs(x)+Math.abs(y);if(d<.9){out[0]=.2;return 0}if(d<s*.33)return 1;if(hash(q,r)>.5&&Math.abs(x-s*.38)<.7&&Math.abs(y+s*.3)<.9)out[0]=-.18;return 0},
  sp:(u,v,s)=>hash(fl(u),fl(v))<(s||12)/100?1:0, tx:(u,v,s)=>{s=s||2;return md(v,s)<1&&hash(fl(u/2),fl(v/s))>.22?1:0}, ln:(u,v,s)=>md(v,s||3)<.9?1:0,
  br:(u,v,s)=>{s=s||6;const r=fl(v/s),q=u+(r&1)*s;if(md(v,s)<1||md(q,2*s)<1)return 1;out[0]=hash(fl(q/(2*s)),r)*.24-.12;return 0},
  hb:(u,v,s)=>{s=s||4;const a=md(u,2*s)<s?u+v:u-v;out[0]=md(a,s)<1?-.2:(hash(fl(a/s),fl(u/s))*.12-.05);return 0},
  lc:(u,v,s)=>{s=s||4;const x=md(u,s)-s/2,y=md(v,s)-s/2;out[0]=x*x+y*y<1.1?-.2:(Math.abs(x)<.6||Math.abs(y)<.6?.08:-.06);return 0},
  bk:(u,v,s)=>{s=s||2;const i=fl(u/s);out[0]=md(u,s)<.7?-.3:hash(i,2)*.3-.1;return hash(i,5)>.5?1:0}, mr:(u,v)=>{const a=Math.sin(u*.21+Math.sin(v*.17)*2.2)+Math.sin(v*.31+u*.1);out[0]=a>1.45?-.13:a<-1.3?.05:0;return 0},
  gr:(u,v,s)=>{out[0]=hash(fl(u),fl(v))*.1-.05+(hash(fl(u/9),fl(v/6))-.5)*.05;return 0}, ru:(u,v,s)=>{out[0]=md(v,s||2)<1?-.16:0;return 0}, rv:(u,v,s)=>{out[0]=md(u,s||2)<1?-.18:0;return 0},
  // what stands outside a window: 1 hills and roofs, 2 sea, 3 town, 4 trees, 5 night town, 6 snow, 7 yard with the lemon tree
  sk:(u,v,s)=>{const k=s|0,n=hash(fl(u/9),k+11),h2=Math.sin(u*.16+k)*3;out[0]=v*.004;
    if(k===2){if(v<13+(md(fl(u*.5),7)<1?1:0)){out[0]=-.52+(hash(fl(u/3),fl(v))>.8?.3:0);return 0}if(Math.abs(u-15)<4-Math.abs(v-15)&&v<17){out[0]=.2;return 0}}
    else if(k===3||k===5){const b=8+fl(n*20);if(v<b){const w=md(u,9);out[0]=w<1?-.7:-.55;if(md(u,3)<1.4&&md(v,4)<2&&w>1.5&&hash(fl(u/3),fl(v/4))>(k===5?.45:.72))out[0]=.25;return 0}}
    else if(k===4||k===7){const t=16+h2+Math.sin(u*.7)*2.5+hash(fl(u/2),3)*3;if(v<t){out[0]=-.6+hash(fl(u/2),fl(v/2))*.26;if(k===7&&hash(fl(u/2),fl(v/2)+5)>.93)out[0]=.18;return 1}}
    else{const t=11+h2;if(v<t){out[0]=-.36+hash(fl(u/4),fl(v/3))*.1;return 1}if(v<t+5+n*3&&md(u,9)<6&&n>.35){out[0]=v>t+3+n*2?-.3:-.08;return 0}}
    if(k===6&&hash(fl(u),fl(v)+3)>.93)out[0]=.3;
    if(k!==5&&Math.sin(u*.18+fl(v/3)*1.9)+Math.sin(u*.07+v*.6)>1.25)out[0]+=.16;if(k===5){out[0]=-.62+v*.004;if(hash(fl(u),fl(v))>.97)out[0]=.1}return 0},
  wp:(u,v,s)=>{s=s||12;const x=md(u,s)-s/2;if(Math.abs(x)<.55)return 1;const r=fl(v/9),y=md(v,9)-4.5,h=(r&1?x-3:x+3);return Math.hypot(h,y*.8)<1.7?1:0}
};
const RQ=[[1,0,0,1],[0,1,-1,0],[-1,0,0,-1],[0,-1,1,0]]; // quarter turns: world x = a*x+b*y, y = c*x+d*y
const ID=[1,0,0,0,1,0,0,0,1];
const mul=(a,b)=>{const o=[];for(let i=0;i<3;i++)for(let j=0;j<3;j++)o.push(a[i*3]*b[j]+a[i*3+1]*b[j+3]+a[i*3+2]*b[j+6]);return o};
const rotm=(rx,ry,rz)=>{const c=Math.cos,s=Math.sin,d=Math.PI/180;rx*=d;ry*=d;rz*=d;return mul(mul([c(rz),-s(rz),0,s(rz),c(rz),0,0,0,1],[c(ry),0,s(ry),0,1,0,-s(ry),0,c(ry)]),[1,0,0,0,c(rx),-s(rx),0,s(rx),c(rx)])};
const app=(m,x,y,z)=>[m[0]*x+m[1]*y+m[2]*z,m[3]*x+m[4]*y+m[5]*z,m[6]*x+m[7]*y+m[8]*z];
/** The pen a thing is drawn with. All in units of 2 cm, the middle of the foot at 0,0,0, its face to +y. */
class Pen{constructor(){this.p=[];this.M=ID;this.T=[0,0,0]}
  put(k,x,y,z,o,h){const q=app(this.M,x,y,z);o.k=k;o.R=this.M;o.o=[q[0]+this.T[0],q[1]+this.T[1],q[2]+this.T[2]];o.h=h;this.p.push(o);return this}
  /** box from a corner */ b(x,y,z,w,d,h,m,mt){return this.put('b',x+w/2,y+d/2,z+h/2,{m,mt},[w/2,d/2,h/2])}
  /** box round the middle of its foot */ B(x,y,z,w,d,h,m,mt){return this.b(x-w/2,y-d/2,z,w,d,h,m,mt)}
  /** standing cylinder or cone, r2 at the top */ c(x,y,z,r,h,m,r2,mt){r2=r2??r;const q=Math.max(r,r2);return this.put('c',x,y,z+h/2,{m,r1:r,r2,mt},[q,q,h/2])}
  /** a hollow one, open at the top; mi inside, fill 0..1 with mf */ k(x,y,z,r,h,m,r2,mi,fill,mf,wall){r2=r2??r;const q=Math.max(r,r2);return this.put('k',x,y,z+h/2,{m,r1:r,r2,mi:mi||m,fl:fill||.12,mf:mf||mi||m,wa:wall||.8},[q,q,h/2])}
  /** ellipsoid */ s(x,y,z,rx,ry,rz,m){return this.put('s',x,y,z,{m},[rx,ry??rx,rz??rx])}
  /** a cord through points */ w(pts,r,m){for(let i=0;i+1<pts.length;i++){const a=pts[i],b=pts[i+1],L=Math.hypot(b[0]-a[0],b[1]-a[1],b[2]-a[2])||.01,n=Math.max(1,Math.ceil(L/Math.max(.55,r*.8)));for(let j=i?1:0;j<=n;j++){const t=j/n;this.s(a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t,r,r,r,m)}}return this}
  /** a ring; ax the axis it goes round */ o(x,y,z,R,r,m,ax,a0,a1){const p=[],n=Math.max(8,Math.ceil(R*3));a0=(a0??0)*Math.PI/180;a1=(a1??360)*Math.PI/180;for(let i=0;i<=n;i++){const a=a0+(a1-a0)*i/n,c=Math.cos(a)*R,s=Math.sin(a)*R;p.push(ax==='x'?[x,y+c,z+s]:ax==='z'?[x+c,y+s,z]:[x+c,y,z+s])}return this.w(p,r,m)}
  /** a picture cut out of board: rows from the top, '/' between them, a letter per colour, '.' is air. up: standing, face to +y; flat: lying, last row in front */
  m(x,y,z,rows,pal,o={}){const r=rows.split('/'),H=r.length,W=Math.max(...r.map(q=>q.length)),px=o.px||1,th=o.th||1;const P={};for(const e of pal.split(',')){P[e[0]]=e.slice(1)}
    return this.put('m',x,y,o.flat?z+th/2:z+H*px/2,{r,P,W,H,px,flat:o.flat},o.flat?[W*px/2,H*px/2,th/2]:[W*px/2,th/2,H*px/2])}
  /** draws f turned by degrees about x, y, z, with its 0 at the given place */
  at(x,y,z,rx,ry,rz,f){const M=this.M,T=this.T,q=app(M,x,y,z);this.T=[T[0]+q[0],T[1]+q[1],T[2]+q[2]];this.M=mul(M,rotm(rx,ry,rz));f(this);this.M=M;this.T=T;return this}
}
function bounds(P,r){const q=RQ[r],B=[1e9,1e9,1e9,-1e9,-1e9,-1e9];for(const p of P){const R=p.R,h=p.h;for(let i=0;i<3;i++){let e;if(p.k==='s')e=Math.hypot(R[i*3]*h[0],R[i*3+1]*h[1],R[i*3+2]*h[2]);else if(p.k==='c'||p.k==='k')e=Math.hypot(R[i*3],R[i*3+1])*h[0]+Math.abs(R[i*3+2])*h[2];else e=Math.abs(R[i*3])*h[0]+Math.abs(R[i*3+1])*h[1]+Math.abs(R[i*3+2])*h[2];p['e'+i]=e;B[i]=Math.min(B[i],p.o[i]-e);B[i+3]=Math.max(B[i+3],p.o[i]+e)}}
  if(!r)return B;const xs=[B[0],B[3]].flatMap(x=>[B[1],B[4]].map(y=>[q[0]*x+q[1]*y,q[2]*x+q[3]*y]));return[Math.min(...xs.map(v=>v[0])),Math.min(...xs.map(v=>v[1])),B[2],Math.max(...xs.map(v=>v[0])),Math.max(...xs.map(v=>v[1])),B[5]]}
const LX=.36,LY=.56,LZ=.75; // where the light comes from
/** Draws solids into a picture: {w,h,ox,oy,c (colours),z (depths), n (face: 1 top, 2 left, 3 right, 0 round)}. ox,oy: where the foot is. */
function draw(P,r=0,o={}){const q=RQ[r],B=bounds(P,r);if(!P.length)return{w:1,h:1,ox:0,oy:0,c:new Uint32Array(1),z:new Float32Array(1).fill(-1e9),n:new Uint8Array(1)};
  const X0=Math.floor(B[0]-B[4])-2,X1=Math.ceil(B[3]-B[1])+2,Y0=Math.floor((B[0]+B[1])/2-B[5]*KZ)-2,Y1=Math.ceil((B[3]+B[4])/2-B[2]*KZ)+2,W=X1-X0+1,H=Y1-Y0+1,N=W*H;
  const C=new Uint32Array(N),Z=new Float32Array(N).fill(-1e9),base=new Int32Array(N).fill(-1),lev=new Float32Array(N),id=new Int16Array(N),fc=new Uint8Array(N),flg=new Uint8Array(N);let G=null;
  const hit=[0,0,0,0,0];
  const draw1=(p,pi,glass)=>{const m0=p.m?mat(p.m):null,R=p.R,h=p.h;
    // from object to world and back
    const cx=q[0]*p.o[0]+q[1]*p.o[1],cy=q[2]*p.o[0]+q[3]*p.o[1],cz=p.o[2],ex=(r&1)?p.e1:p.e0,ey=(r&1)?p.e0:p.e1,ez=p.e2;
    const x0=Math.max(X0,Math.floor(cx-cy-ex-ey)),x1=Math.min(X1,Math.ceil(cx-cy+ex+ey)),y0=Math.max(Y0,Math.floor((cx+cy-ex-ey)/2-(cz+ez)*KZ)),y1=Math.min(Y1,Math.ceil((cx+cy+ex+ey)/2-(cz-ez)*KZ));
    // world to local: rows of W = transposed (Q*R)
    const a00=q[0]*R[0]+q[1]*R[3],a01=q[0]*R[1]+q[1]*R[4],a02=q[0]*R[2]+q[1]*R[5],a10=q[2]*R[0]+q[3]*R[3],a11=q[2]*R[1]+q[3]*R[4],a12=q[2]*R[2]+q[3]*R[5],a20=R[6],a21=R[7],a22=R[8];
    const dx=a00*KZ+a10*KZ+a20,dy=a01*KZ+a11*KZ+a21,dz=a02*KZ+a12*KZ+a22;
    for(let py=y0;py<=y1;py++)for(let px=x0;px<=x1;px++){const wx=(2*py+px)/2-cx,wy=(2*py-px)/2-cy,wz=-cz;const ox=a00*wx+a10*wy+a20*wz,oy=a01*wx+a11*wy+a21*wz,oz=a02*wx+a12*wy+a22*wz;
      let t=-1e9,nx=0,ny=0,nz=0,u=0,v=0,mm=m0,face=0,isTop=0;const i=(py-Y0)*W+px-X0;
      if(p.k==='b'||p.k==='m'){let lo=-1e9,hi=1e9,ax=0;const O=[ox,oy,oz],D=[dx,dy,dz];let miss=0;for(let k=0;k<3;k++){const d=D[k];if(Math.abs(d)<1e-6){if(Math.abs(O[k])>h[k])miss=1;continue}let a=(-h[k]-O[k])/d,b=(h[k]-O[k])/d;if(a>b){const s=a;a=b;b=s}if(b<hi){hi=b;ax=k}if(a>lo)lo=a}
        if(miss||lo>hi)continue;
        if(p.k==='b'){t=hi;const s=D[ax]>0?1:-1;const lx=ox+t*dx,ly=oy+t*dy,lz=oz+t*dz;if(ax===0){nx=s;u=ly+h[1];v=lz+h[2]}else if(ax===1){ny=s;u=lx+h[0];v=lz+h[2]}else{nz=s;u=lx+h[0];v=ly+h[1];if(p.mt)mm=mat(p.mt)}face=ax+1}
        else{const px_=p.px;let ch=null,fr=1;const L=hi-lo,st=.35;for(let s=1e-3;s<=L+st;s+=st){const tt=hi-Math.min(s,L-1e-3);const lx=ox+tt*dx,ly=oy+tt*dy,lz=oz+tt*dz;const c=fl((lx+h[0])/px_),rw=p.flat?fl((ly+h[1])/px_):p.H-1-fl((lz+h[2])/px_);const g=p.r[rw]&&p.r[rw][c];if(g&&g!=='.'&&g!==' '){t=tt;ch=g;if(fr){const s2=D[ax]>0?1:-1;if(ax===0)nx=s2;else if(ax===1)ny=s2;else nz=s2;face=ax+1;u=lx;v=p.flat?ly:lz}else{ // inside: which cell side was crossed
              if(p.flat){const gx=(lx+h[0])/px_-c,gy=(ly+h[1])/px_-rw;if((dx>0?1-gx:gx)<(dy>0?1-gy:gy)){nx=dx>0?1:-1;face=1}else{ny=dy>0?1:-1;face=2}}else{const gx=(lx+h[0])/px_-c,gz=(lz+h[2])/px_%1;if((dx>0?1-gx:gx)/Math.abs(dx||1e-3)<(dz>0?1-gz:gz)/Math.abs(dz||1e-3)){nx=dx>0?1:-1;face=1}else{nz=dz>0?1:-1;face=3}}}break}fr=0;if(s>L)break}
          if(ch===null)continue;mm=mat(p.P[ch]||'f0f');if((p.flat?face!==3:face!==2))isTop=2}}
      else if(p.k==='s'){const ax=dx/h[0],ay=dy/h[1],az=dz/h[2],bx=ox/h[0],by=oy/h[1],bz=oz/h[2],A=ax*ax+ay*ay+az*az,Bb=ax*bx+ay*by+az*bz,Cc=bx*bx+by*by+bz*bz-1,D=Bb*Bb-A*Cc;if(D<0)continue;t=(-Bb+Math.sqrt(D))/A;const lx=ox+t*dx,ly=oy+t*dy,lz=oz+t*dz;nx=lx/(h[0]*h[0]);ny=ly/(h[1]*h[1]);nz=lz/(h[2]*h[2]);const l=Math.hypot(nx,ny,nz);nx/=l;ny/=l;nz/=l;u=Math.atan2(lx,ly)*Math.max(h[0],h[1]);v=lz+h[2]}
      else{// cone, with or without a hollow
        const hz=h[2],r1=p.r1,r2=p.r2,sl=(r2-r1)/(2*hz),rm=(r1+r2)/2;const side=(rr,s,far)=>{// |xy| = rr + s*z ; far: the inner wall as seen from inside
          const a=ox,b=oy,A=dx*dx+dy*dy-s*s*dz*dz,Bb=a*dx+b*dy-s*dz*(rr+s*oz),Cc=a*a+b*b-(rr+s*oz)*(rr+s*oz);if(Math.abs(A)<1e-6)return null;const D=Bb*Bb-A*Cc;if(D<0)return null;const S=Math.sqrt(D),t1=(-Bb+S)/A,t2=(-Bb-S)/A;let hi=Math.max(t1,t2),lo=Math.min(t1,t2);return far?[lo,hi]:[hi,lo]};
        let best=-1e9,kind=0;if(Math.abs(dz)>1e-6){for(const s of[1,-1]){const tt=(s*hz-oz)/dz,lx=ox+tt*dx,ly=oy+tt*dy,rr=s>0?r2:r1;if(lx*lx+ly*ly<=rr*rr&&tt>best){best=tt;kind=s>0?1:2}}}
        const sd=side(rm,sl,0);if(sd)for(const tt of sd){const lz=oz+tt*dz;if(lz<-hz||lz>hz||rm+sl*lz<0)continue;if(tt>best){best=tt;kind=3}break}
        if(!kind)continue;t=best;let lx=ox+t*dx,ly=oy+t*dy,lz=oz+t*dz;
        if(kind===1&&p.k==='k'&&lx*lx+ly*ly<(r2-p.wa)*(r2-p.wa)){// down into it
          const fz=-hz+2*hz*p.fl,tf=(fz-oz)/dz,fx=ox+tf*dx,fy=oy+tf*dy,rf=rm+sl*fz-p.wa;let ok=0;if(fx*fx+fy*fy<=rf*rf){t=tf;nz=1;mm=mat(p.mf);u=fx+rf;v=fy+rf;ok=1;face=3;out[1]=p.fl<.3?-.2:-.03}
          else{const si=side(rm-p.wa,sl,1);if(si)for(const tt of si){const z=oz+tt*dz;if(z>fz-1e-3&&z<hz&&tt<=t){t=tt;const ix=ox+t*dx,iy=oy+t*dy,l=Math.hypot(ix,iy)||1;nx=-ix/l;ny=-iy/l;mm=mat(p.mi);u=Math.atan2(ix,iy)*r2;v=z+hz;ok=1;out[1]=-.14-.2*(hz-z)/(2*hz);break}}}if(!ok){nz=1;out[1]=-.3}isTop=3}
        else if(kind===1){nz=1;u=lx+r2;v=ly+r2;face=3;if(p.mt)mm=mat(p.mt);if(p.k==='k')isTop=4}else if(kind===2){nz=-1;face=3}else{const l=Math.hypot(lx,ly)||1,f=1/Math.hypot(1,sl);nx=lx/l*f;ny=ly/l*f;nz=-sl*f;u=Math.atan2(lx,ly)*Math.max(r1,r2);v=lz+hz}}
      if(!!mm.gs!==glass)continue;if(t<=Z[i]&&!glass)continue;if(glass&&t<=Z[i])continue;
      // the face in the world
      const X=a00*nx+a01*ny+a02*nz,Y=a10*nx+a11*ny+a12*nz,Zn=a20*nx+a21*ny+a22*nz;let L=.3+.92*Math.max(0,X*LX+Y*LY+Zn*LZ);if(isTop===3){L+=out[1]||0;out[1]=0}
      if(glass){if(!G)G={c:new Int32Array(N).fill(-1),a:new Float32Array(N),z:new Float32Array(N).fill(-1e9),l:new Float32Array(N)};if(t<=G.z[i]&&G.c[i]>=0)continue;const f=Math.abs((X+Y)*VX+Zn*VZ);G.z[i]=t;G.c[i]=mm.c;G.a[i]=Math.min(.95,(mm.s||.24)+.75*(1-f)*(1-f)+(isTop===4?.4:0));const s=X*.1+Y*.62+Zn*.55;G.l[i]=1+(s>.8?.7:0)+(isTop===4?.35:0);if(s>.8)G.a[i]=.85;continue}
      let col=mm.c;if(mm.p){out[0]=0;const f=PAT[mm.p];if(f&&f(u,v,mm.s))col=mm.c2;L+=out[0]}
      if(mm.gl||mm.me){const s=X*.2+Y*.66+Zn*.6;if(s>.93)L+=mm.me?.5:.55;else if(mm.me)L+=s>.8?.18:s<.35?-.14:Math.sin((X-Y)*7)*.07}
      if(mm.em)L=1.05+(mm.p?out[0]:0);
      Z[i]=t;base[i]=col;lev[i]=L;id[i]=pi*2+(isTop===3?1:0);fc[i]=Zn>.86?1:Zn<-.5?0:face?(Y>Math.abs(X)?2:X>.5?3:0):0;flg[i]=(mm.em?1:0)|(mm.ne?2:0)|(isTop===2?4:0)}};
  P.forEach((p,i)=>draw1(p,i,false));P.forEach((p,i)=>{if(p.k==='m'?Object.values(p.P).some(s=>mat(s).gs):mat(p.m).gs)draw1(p,i,true)});
  const rim=o.rim??.3,ao=o.ao??1,L2=new Float32Array(lev);
  for(let y=0;y<H;y++)for(let x=0;x<W;x++){const i=y*W+x;if(base[i]<0||flg[i]&1)continue;let L=lev[i];const z=Z[i];if(o.lift&&fc[i]===3)L+=o.lift;
    const gone=j=>base[j]<0&&!(G&&G.c[j]>=0);
    const dn=y+1<H?i+W:i,up=y?i-W:i,lt=x?i-1:i,rt=x+1<W?i+1:i;
    if(!(flg[i]&2)){
      // bright edge where a top turns into a side
      if(fc[i]>=2&&base[up]>=0&&fc[up]===1&&Math.abs(Z[up]-z)<1.6)L+=.1;
      else if(fc[i]===3&&base[lt]>=0&&fc[lt]===2&&Math.abs(Z[lt]-z)<1.3)L+=.07;
      // the far rim of another thing in front
      if(ao)for(const j of[dn,rt,lt,up])if(base[j]>=0&&Z[j]-z>2.2){L-=.16;break}
      if(ao){let k=0;for(const[a,b]of AOS){const X=x+a,Yy=y+b;if(X<0||Yy<0||X>=W||Yy>=H)continue;const j=Yy*W+X;if(base[j]>=0){const d=Z[j]-z;if(d>1.4&&d<14)k++}}L-=k*.034*ao}
      if(rim){const bc=base[i],k=1.12-((bc>>16&255)+(bc>>8&255)+(bc&255))/765*.42;if(gone(dn)||gone(rt)||gone(lt))L-=rim*k*(L>.8?1.15:1);else if(gone(up))L-=rim*k*.55}}
    L2[i]=L}
  for(let i=0;i<N;i++){if(base[i]>=0){let c=ramp(base[i],Math.max(.12,L2[i]));if(G&&G.c[i]>=0&&G.z[i]>Z[i]){const g=ramp(G.c[i],G.l[i]),a=G.a[i]*.85,mx=s=>((c>>>s&255)*(1-a)+(g>>>s&255)*a)|0;c=(255<<24|mx(16)<<16|mx(8)<<8|mx(0))>>>0;Z[i]=Math.max(Z[i],G.z[i]-.5)}C[i]=c}
    else if(G&&G.c[i]>=0){const x=i%W;let a=G.a[i];const e=j=>j<0||j>=N||(base[j]<0&&G.c[j]<0);if(e(i-1)||e(i+1)||e(i+W)||e(i-W))a=Math.max(a,.72);const g=ramp(G.c[i],G.l[i]*(e(i+W)||e(i+1)?.72:1));C[i]=((a*255|0)<<24|g&0xffffff)>>>0;Z[i]=G.z[i];fc[i]=0}}
  return{w:W,h:H,ox:-X0,oy:-Y0,c:C,z:Z,n:fc,e:flg}}
const AOS=[[-3,0],[3,0],[0,-3],[0,3],[-5,2],[5,2],[-2,5],[2,5]];
return{Pen,draw,bounds,mat,ramp,rgb,hex,hash,PAT,RQ}})();
if(typeof module!=='undefined')module.exports={R3,KZ};
