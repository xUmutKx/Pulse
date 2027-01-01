/* Load Bearing: everything that moves. Each loose thing is a grid of voxels with a weight; its skin is felt against the world and against the others.
   Blows are soft springs solved in four small steps (so that heaps come to rest), hard blows crush what they meet. */
'use strict';
const SUB=4,HZ=60,DT=1/HZ,H_=DT/SUB,SMAX=520;
const BV=new Float64Array(SMAX*12),BM=new Float64Array(SMAX*7);           // velocities and small moves; 1/mass and 1/inertia
const CS=44,CMAX=3000,CC=new Float64Array(CMAX*CS),CA=new Int16Array(CMAX),CB=new Int16Array(CMAX);let CN=0;
const TMPN=6000,T_=new Float64Array(TMPN*8);let TN=0;                            // points found: x y z nx ny nz depth id
let BODYID=1;
class Body{
  /** g: {v,sx,sy,sz,x,y,z,n}; x y z is where the grid stood in the world. */
  constructor(g,lazy){this.id=BODYID++;this.v=g.v;this.sx=g.sx;this.sy=g.sy;this.sz=g.sz;this.ox=g.x;this.oy=g.y;this.oz=g.z;this.q=[0,0,0,1];this.R=[1,0,0,0,1,0,0,0,1];this.vx=this.vy=this.vz=this.wx=this.wy=this.wz=0;
    this.px=this.py=this.pz=0;this.cx=this.cy=this.cz=0;this.iw=[0,0,0,0,0,0];this.il=[0,0,0,0,0,0];this.still=0;this.asleep=false;this.hold=0;this.gone=false;this.age=0;this.chunks=[];this.fric=.62;this.touch=0;this.slot=0;this.lo=[0,0,0];this.hi=[0,0,0];this.tag=null;this.man=new Map();this.grav=1;this.drag=0;this.lastHit=0;this.load=0;if(lazy){this.n=g.n;this.hold=2;this.px=g.x;this.py=g.y;this.pz=g.z;this.lo=[g.x,g.y,g.z];this.hi=[g.x+g.sx,g.y+g.sy,g.z+g.sz];return}this.weigh();
    this.px=g.x+this.cx;this.py=g.y+this.cy;this.pz=g.z+this.cz;this.fit()}
  /** Weight, middle and how hard it is to turn, from the voxels themselves. */
  weigh(later){const{v,sx,sy,sz}=this;let m=0,x1=0,y1=0,z1=0,n=0,xx=0,yy=0,zz=0,xy=0,xz=0,yz=0,i=0,f=0;const w4=sx%4===0&&v.byteOffset%4===0?new Int32Array(v.buffer,v.byteOffset,v.length>>2):null;for(let y=0;y<sy;y++)for(let z=0;z<sz;z++)for(let x=0;x<sx;x++,i++){if(w4&&!(x&3)&&!w4[i>>2]){x+=3;i+=3;continue}const a=v[i];if(!a)continue;const d=DENS[a],X=x+.5,Y=y+.5,Z=z+.5;n++;m+=d;x1+=d*X;y1+=d*Y;z1+=d*Z;xx+=d*X*X;yy+=d*Y*Y;zz+=d*Z*Z;xy+=d*X*Y;xz+=d*X*Z;yz+=d*Y*Z;f|=FLAG[a]}
    this.n=n;this.flags=f;m=Math.max(m,.5);const mm=this.mass0?Math.max(this.mass0*n/this.n0,m*.2):m,k=mm/m;this.m=mm;this.im=1/mm;const a=x1/m,b=y1/m,c=z1/m;this.cx=a;this.cy=b;this.cz=c;xx=(xx-m*a*a)*k;yy=(yy-m*b*b)*k;zz=(zz-m*c*c)*k;xy=(xy-m*a*b)*k;xz=(xz-m*a*c)*k;yz=(yz-m*b*c)*k;const e=mm/6+.2,A=yy+zz+e,B=xx+zz+e,C=xx+yy+e,D=-xy,E=-xz,F=-yz;
    const q=A*(B*C-F*F)-D*(D*C-F*E)+E*(D*F-B*E),r=1/q;this.il=[(B*C-F*F)*r,(E*F-D*C)*r,(D*F-E*B)*r,(A*C-E*E)*r,(D*E-A*F)*r,(A*B-D*D)*r];this.rad=.5*Math.hypot(sx,sy,sz);if(!later)this.shell();this.turn()}
  /** The outside, as points in bags of 8x8x8. */
  shell(){const{v,sx,sy,sz}=this,q=sx*sz,n=this.n,thin=n>40000?4:n>9000?3:n>2200?2:n>420?1:0,bx=Math.ceil(sx/8),by=Math.ceil(sy/8),bz=Math.ceil(sz/8),pts=[],bags=[];const cnt=new Int32Array(bx*by*bz+1);let P=SHB;let k=0;
    const put=(x,y,z,b)=>{if((k+1)*4>P.length){const o=new Float32Array(P.length*2);o.set(P);P=SHB=o}P[k*4]=x;P[k*4+1]=y;P[k*4+2]=z;P[k*4+3]=b;k++;cnt[b+1]++};
    const w4=sx%4===0&&v.byteOffset%4===0?new Int32Array(v.buffer,v.byteOffset,v.length>>2):null;let i=0;for(let y=0;y<sy;y++)for(let z=0;z<sz;z++)for(let x=0;x<sx;x++,i++){if(w4&&!(x&3)&&!w4[i>>2]){x+=3;i+=3;continue}if(!v[i])continue;const l=x===0||!v[i-1],r=x===sx-1||!v[i+1],d=y===0||!v[i-q],u=y===sy-1||!v[i+q],f=z===0||!v[i-sx],g=z===sz-1||!v[i+sx];if(!(l||r||d||u||f||g))continue;const e=(l||r?1:0)+(d||u?1:0)+(f||g?1:0);
      if(thin){if(e===1){if(thin===1?(x+y+z&1):l||r?y%thin||z%thin:d||u?x%thin||z%thin:x%thin||y%thin)continue}else if(e===2&&(x+y+z)%(thin<3?2:thin))continue}
      const b=(x>>3)+(z>>3)*bx+(y>>3)*bx*bz,dx=(r?.5:0)-(l?.5:0),dy=(u?.5:0)-(d?.5:0),dz=(g?.5:0)-(f?.5:0),X=x+.5-this.cx,Y=y+.5-this.cy,Z=z+.5-this.cz;
      if(dx||dy||dz)put(X+dx,Y+dy,Z+dz,b);else if(d&&u){put(X,Y-.5,Z,b);put(X,Y+.5,Z,b)}else if(l&&r){put(X-.5,Y,Z,b);put(X+.5,Y,Z,b)}else{put(X,Y,Z-.5,b);put(X,Y,Z+.5,b)}}
    for(let b=0;b<cnt.length-1;b++)cnt[b+1]+=cnt[b];const at=cnt.slice(),o=new Float32Array(k*3);for(let j=0;j<k;j++){const s=at[P[j*4+3]]++*3;o[s]=P[j*4];o[s+1]=P[j*4+1];o[s+2]=P[j*4+2]}
    for(let b=0;b<cnt.length-1;b++)if(cnt[b+1]>cnt[b]){const X=b%bx,Z=Math.floor(b/bx)%bz,Y=Math.floor(b/(bx*bz));bags.push([X*8+4-this.cx,Y*8+4-this.cy,Z*8+4-this.cz,cnt[b],cnt[b+1]])}
    this.pts=o;this.np=k;this.bags=bags;/* which eighths are empty, one row wider all round */const X=bx+2,Y=by+2,Z=bz+2,oc=new Uint8Array(X*Y*Z);for(let b=0;b<cnt.length-1;b++)if(cnt[b+1]>cnt[b]){const x=b%bx,z=Math.floor(b/bx)%bz,y=Math.floor(b/(bx*bz));for(let d=0;d<27;d++)oc[x+d%3+(z+Math.floor(d/3)%3)*X+(y+Math.floor(d/9))*X*Z]=1}this.oc=oc;this.ocx=X;this.ocz=Z}
  turn(){const[x,y,z,w]=this.q,R=this.R;R[0]=1-2*(y*y+z*z);R[1]=2*(x*y-z*w);R[2]=2*(x*z+y*w);R[3]=2*(x*y+z*w);R[4]=1-2*(x*x+z*z);R[5]=2*(y*z-x*w);R[6]=2*(x*z-y*w);R[7]=2*(y*z+x*w);R[8]=1-2*(x*x+y*y);
    const[a,b,c,d,e,f]=this.il,A=R[0]*a+R[1]*b+R[2]*c,B=R[0]*b+R[1]*d+R[2]*e,C=R[0]*c+R[1]*e+R[2]*f,D=R[3]*a+R[4]*b+R[5]*c,E=R[3]*b+R[4]*d+R[5]*e,F=R[3]*c+R[4]*e+R[5]*f,G=R[6]*a+R[7]*b+R[8]*c,H=R[6]*b+R[7]*d+R[8]*e,I=R[6]*c+R[7]*e+R[8]*f,o=this.iw;
    o[0]=A*R[0]+B*R[1]+C*R[2];o[1]=A*R[3]+B*R[4]+C*R[5];o[2]=A*R[6]+B*R[7]+C*R[8];o[3]=D*R[3]+E*R[4]+F*R[5];o[4]=D*R[6]+E*R[7]+F*R[8];o[5]=G*R[6]+H*R[7]+I*R[8]}
  fit(){const R=this.R,a=[-this.cx,this.sx-this.cx],b=[-this.cy,this.sy-this.cy],c=[-this.cz,this.sz-this.cz],p=[this.px,this.py,this.pz];for(let i=0;i<3;i++){const x=R[i*3],y=R[i*3+1],z=R[i*3+2];this.lo[i]=p[i]+Math.min(x*a[0],x*a[1])+Math.min(y*b[0],y*b[1])+Math.min(z*c[0],z*c[1])-.2;this.hi[i]=p[i]+Math.max(x*a[0],x*a[1])+Math.max(y*b[0],y*b[1])+Math.max(z*c[0],z*c[1])+.2}}
  /** From the grid to the world and back. */
  out(x,y,z){const R=this.R;x-=this.cx;y-=this.cy;z-=this.cz;return[this.px+R[0]*x+R[1]*y+R[2]*z,this.py+R[3]*x+R[4]*y+R[5]*z,this.pz+R[6]*x+R[7]*y+R[8]*z]}
  in(x,y,z){const R=this.R;x-=this.px;y-=this.py;z-=this.pz;return[R[0]*x+R[3]*y+R[6]*z+this.cx,R[1]*x+R[4]*y+R[7]*z+this.cy,R[2]*x+R[5]*y+R[8]*z+this.cz]}
  dir(x,y,z){const R=this.R;return[R[0]*x+R[1]*y+R[2]*z,R[3]*x+R[4]*y+R[5]*z,R[6]*x+R[7]*y+R[8]*z]}
  undir(x,y,z){const R=this.R;return[R[0]*x+R[3]*y+R[6]*z,R[1]*x+R[4]*y+R[7]*z,R[2]*x+R[5]*y+R[8]*z]}
  vel(x,y,z){x-=this.px;y-=this.py;z-=this.pz;return[this.vx+this.wy*z-this.wz*y,this.vy+this.wz*x-this.wx*z,this.vz+this.wx*y-this.wy*x]}
  get(x,y,z){return x<0||y<0||z<0||x>=this.sx||y>=this.sy||z>=this.sz?0:this.v[x+z*this.sx+y*this.sx*this.sz]}
  wake(){if(this.asleep){this.asleep=false;this.still=0}}
  push(jx,jy,jz,x,y,z){if(this.hold)return;this.wake();this.still=0;const o=this.iw,im=this.im;this.vx+=jx*im;this.vy+=jy*im;this.vz+=jz*im;if(x===undefined)return;x-=this.px;y-=this.py;z-=this.pz;const a=y*jz-z*jy,b=z*jx-x*jz,c=x*jy-y*jx;this.wx+=o[0]*a+o[1]*b+o[2]*c;this.wy+=o[1]*a+o[3]*b+o[4]*c;this.wz+=o[2]*a+o[4]*b+o[5]*c}
  setq(q){this.q=q;this.turn();this.fit()}
  /** A ray against this thing alone: {t,x,y,z (grid),nx,ny,nz (world),m}. */
  ray(ox,oy,oz,dx,dy,dz,max){const p=this.in(ox,oy,oz),d=this.undir(dx,dy,dz),S=[this.sx,this.sy,this.sz];let a=0,b=max;for(let i=0;i<3;i++){if(Math.abs(d[i])<1e-9){if(p[i]<0||p[i]>=S[i])return null;continue}let u=-p[i]/d[i],w=(S[i]-p[i])/d[i];if(u>w){const q=u;u=w;w=q}if(u>a)a=u;if(w<b)b=w}if(a>=b)return null;let t=a+1e-4,ax=-1;if(a>0){for(let i=0;i<3;i++){const e=p[i]+d[i]*a;if(Math.abs(e)<1e-3&&d[i]>0||Math.abs(e-S[i])<1e-3&&d[i]<0)ax=i}}
    const c=[0,1,2].map(i=>clamp(Math.floor(p[i]+d[i]*t),0,S[i]-1)),s=d.map(v=>v>0?1:-1),iv=d.map(v=>v?1/Math.abs(v):1e30),T=[0,1,2].map(i=>d[i]?(d[i]>0?c[i]+1-p[i]:p[i]-c[i])*iv[i]:1e30);t=a;
    for(let n=0;n<900;n++){const m=this.v[c[0]+c[2]*this.sx+c[1]*this.sx*this.sz];if(m){const l=[0,0,0];if(ax>=0)l[ax]=-s[ax];else{l[0]=-d[0];l[1]=-d[1];l[2]=-d[2]}const w=this.dir(l[0],l[1],l[2]);return{t,x:c[0],y:c[1],z:c[2],nx:w[0],ny:w[1],nz:w[2],m,body:this}}ax=T[0]<=T[1]&&T[0]<=T[2]?0:T[1]<=T[2]?1:2;t=T[ax];if(t>b)return null;T[ax]+=iv[ax];c[ax]+=s[ax];if(c[ax]<0||c[ax]>=S[ax])return null}return null}
}
let SHB=new Float32Array(1<<16);
/** The loose parts of a grid after voxels were taken out. Gives lists of cell numbers, the biggest first; null when it is still one. */
function parts(v,sx,sy,sz,n){const q=sx*sz,N=v.length,L=new Uint8Array(N);if(PST.length<n+8)PST=new Int32Array(n*2);const S=PST,out=[];let got=0;for(let s=0;s<N&&got<n;s++){if(!v[s]||L[s])continue;let h=0,e=0;L[s]=1;const a=got;S[e++]=s;const buf=S;h=0;
    // the stack grows over the same array it is read from, so the piece is left standing in it
    while(h<e){const i=buf[h++],x=i%sx,r=(i-x)/sx,z=r%sz,y=(r-z)/sz;let j;if(x>0&&v[j=i-1]&&!L[j]){L[j]=1;buf[e++]=j}if(x<sx-1&&v[j=i+1]&&!L[j]){L[j]=1;buf[e++]=j}if(z>0&&v[j=i-sx]&&!L[j]){L[j]=1;buf[e++]=j}if(z<sz-1&&v[j=i+sx]&&!L[j]){L[j]=1;buf[e++]=j}if(y>0&&v[j=i-q]&&!L[j]){L[j]=1;buf[e++]=j}if(y<sy-1&&v[j=i+q]&&!L[j]){L[j]=1;buf[e++]=j}}
    got+=e;if(e===n&&!out.length)return null;out.push(buf.slice(0,e))}
  return out.sort((a,b)=>b.length-a.length)}
let PST=new Int32Array(1<<16);
/** Cells of one grid as a grid of their own. big: the corner stays on the 32s, so that whole pieces of the old skin can be used again. */
function cut(v,sx,sy,sz,cells,keep32){const q=sx*sz;let x0=1e9,y0=1e9,z0=1e9,x1=-1,y1=-1,z1=-1;for(let k=0;k<cells.length;k++){const i=cells[k],x=i%sx,r=(i-x)/sx,z=r%sz,y=(r-z)/sz;if(x<x0)x0=x;if(x>x1)x1=x;if(y<y0)y0=y;if(y>y1)y1=y;if(z<z0)z0=z;if(z>z1)z1=z}if(keep32){x0&=~31;y0&=~31;z0&=~31}const X=x1-x0+4&~3,Y=y1-y0+1,Z=z1-z0+1,o=new Uint8Array(X*Y*Z);for(let k=0;k<cells.length;k++){const i=cells[k],x=i%sx,r=(i-x)/sx,z=r%sz,y=(r-z)/sz;o[x-x0+(z-z0)*X+(y-y0)*X*Z]=v[i]}return{v:o,sx:X,sy:Y,sz:Z,x:x0,y:y0,z:z0,n:cells.length}}

class Phys{
  constructor(w){this.w=w;this.list=[];this.joints=[];this.g=GRAV;this.crushed=[];this.water=-1;this.onCrush=null;this.onHit=null;this.cars=[];this.rr=0;this.hits=0;this.awake=0}
  add(b){this.list.push(b);return b}
  drop(b){b.gone=true;const i=this.list.indexOf(b);if(i>=0)this.list.splice(i,1);for(let k=this.joints.length-1;k>=0;k--){const j=this.joints[k];if(j.a===b||j.b===b)this.joints.splice(k,1)}this.stir(b.lo,b.hi)}
  /** Wakes what lies round a box. */
  stir(lo,hi,e=1.5){for(const b of this.list)if(b.asleep&&b.hi[0]>lo[0]-e&&b.lo[0]<hi[0]+e&&b.hi[1]>lo[1]-e&&b.lo[1]<hi[1]+e&&b.hi[2]>lo[2]-e&&b.lo[2]<hi[2]+e)b.wake()}
  /* ---- finding where things touch ---- */
  static(b){const{W,H,D,WD,v,c8,w8,h8,d8,rim}=this.w,R=b.R,px=b.px,py=b.py,pz=b.pz,P=b.pts,wh=w8*d8;TN=0;const r=7.2;
    for(const g of b.bags){const X=px+R[0]*g[0]+R[1]*g[1]+R[2]*g[2],Y=py+R[3]*g[0]+R[4]*g[1]+R[5]*g[2],Z=pz+R[6]*g[0]+R[7]*g[1]+R[8]*g[2];
      const x0=X-r<0?0:X-r>>3,x1=Math.min(w8-1,X+r>>3),y0=Y-r<0?0:Y-r>>3,y1=Math.min(h8-1,Y+r>>3),z0=Z-r<0?0:Z-r>>3,z1=Math.min(d8-1,Z+r>>3);let any=Y-r<0||(Y-r<rim&&(X-r<0||Z-r<0||X+r>W||Z+r>D));for(let y=y0;y<=y1&&!any;y++)for(let z=z0;z<=z1&&!any;z++)for(let x=x0;x<=x1;x++)if(c8[x+z*w8+y*wh]){any=true;break}if(!any)continue;
      for(let i=g[3];i<g[4];i++){const a=P[i*3],c=P[i*3+1],e=P[i*3+2],x=px+R[0]*a+R[1]*c+R[2]*e,y=py+R[3]*a+R[4]*c+R[5]*e,z=pz+R[6]*a+R[7]*c+R[8]*e,ix=Math.floor(x),iy=Math.floor(y),iz=Math.floor(z);
        if(iy<0){this.pt(x,y,z,0,1,0,-y,i);continue}if(ix<0||iz<0||ix>=W||iz>=D){if(y<rim)this.pt(x,y,z,0,1,0,Math.min(2.5,rim-y),i);continue}if(iy>=H)continue;const k=ix+iz*W+iy*WD;if(!v[k])continue;
        // the nearest open side, as seen from the skin of the thing
        const nx=R[0]*a+R[1]*c+R[2]*e,ny=R[3]*a+R[4]*c+R[5]*e,nz=R[6]*a+R[7]*c+R[8]*e,fx=x-ix,fy=y-iy,fz=z-iz;let best=9,ax=0,ay=0,az=0;
        if(iy===H-1||!v[k+WD]){const d=1-fy+(ny>0?.5:0);if(d<best){best=d;ax=0;ay=1;az=0}}if(ix>0&&!v[k-1]){const d=fx+(nx<0?.6:.12);if(d<best){best=d;ax=-1;ay=0;az=0}}if(ix<W-1&&!v[k+1]){const d=1-fx+(nx>0?.6:.12);if(d<best){best=d;ax=1;ay=0;az=0}}
        if(iz>0&&!v[k-W]){const d=fz+(nz<0?.6:.12);if(d<best){best=d;ax=0;ay=0;az=-1}}if(iz<D-1&&!v[k+W]){const d=1-fz+(nz>0?.6:.12);if(d<best){best=d;ax=0;ay=0;az=1}}if(iy>0&&!v[k-WD]){const d=fy+(ny<0?.8:.12);if(d<best){best=d;ax=0;ay=-1;az=0}}
        if(best===9){for(let s=2;s<6;s++){if(iy+s>=H||!v[k+s*WD]){best=s-fy;ay=1;break}if(ix-s<0||!v[k-s]){best=s-1+fx;ax=-1;break}if(ix+s>=W||!v[k+s]){best=s-fx;ax=1;break}if(iz-s<0||!v[k-s*W]){best=s-1+fz;az=-1;break}if(iz+s>=D||!v[k+s*W]){best=s-fz;az=1;break}}if(best===9)ay=1;this.pt(x,y,z,ax,ay,az,Math.min(best,2.5),i);continue}
        this.pt(x,y,z,ax,ay,az,ax?(ax>0?1-fx:fx):ay?(ay>0?1-fy:fy):az>0?1-fz:fz,i)}}}
  pt(x,y,z,nx,ny,nz,d,i){if(TN>=TMPN)return;const o=TN++*8;T_[o]=x;T_[o+1]=y;T_[o+2]=z;T_[o+3]=nx;T_[o+4]=ny;T_[o+5]=nz;T_[o+6]=d;T_[o+7]=i}
  /** The skin of b felt against the voxels of a. */
  pair(a,b){TN=0;const A=a.R,B=b.R,P=b.pts,{v,sx,sy,sz}=a,q=sx*sz,
      // b's grid straight into a's
      r0=A[0]*B[0]+A[3]*B[3]+A[6]*B[6],r1=A[0]*B[1]+A[3]*B[4]+A[6]*B[7],r2=A[0]*B[2]+A[3]*B[5]+A[6]*B[8],r3=A[1]*B[0]+A[4]*B[3]+A[7]*B[6],r4=A[1]*B[1]+A[4]*B[4]+A[7]*B[7],r5=A[1]*B[2]+A[4]*B[5]+A[7]*B[8],r6=A[2]*B[0]+A[5]*B[3]+A[8]*B[6],r7=A[2]*B[1]+A[5]*B[4]+A[8]*B[7],r8=A[2]*B[2]+A[5]*B[5]+A[8]*B[8],
      dx=b.px-a.px,dy=b.py-a.py,dz=b.pz-a.pz,ox=A[0]*dx+A[3]*dy+A[6]*dz+a.cx,oy=A[1]*dx+A[4]*dy+A[7]*dz+a.cy,oz=A[2]*dx+A[5]*dy+A[8]*dz+a.cz;
    for(const g of b.bags){const X=ox+r0*g[0]+r1*g[1]+r2*g[2],Y=oy+r3*g[0]+r4*g[1]+r5*g[2],Z=oz+r6*g[0]+r7*g[1]+r8*g[2];if(X<-7.2||Y<-7.2||Z<-7.2||X>=sx+7.2||Y>=sy+7.2||Z>=sz+7.2||!a.oc[(X+8>>3)+(Z+8>>3)*a.ocx+(Y+8>>3)*a.ocx*a.ocz])continue;
      for(let i=g[3];i<g[4];i++){const c=P[i*3],d=P[i*3+1],e=P[i*3+2],x=ox+r0*c+r1*d+r2*e,y=oy+r3*c+r4*d+r5*e,z=oz+r6*c+r7*d+r8*e;if(x<0||y<0||z<0||x>=sx||y>=sy||z>=sz)continue;const ix=x|0,iy=y|0,iz=z|0,k=ix+iz*sx+iy*q;if(!v[k])continue;
        const nx=r0*c+r1*d+r2*e,ny=r3*c+r4*d+r5*e,nz=r6*c+r7*d+r8*e,fx=x-ix,fy=y-iy,fz=z-iz;let best=9,l=0,s=0;const t=(f,o,ax,sg)=>{if(f&&o<best){best=o;l=ax;s=sg}};
        t(iy===sy-1||!v[k+q],1-fy+(ny>0?.6:0),1,1);t(iy===0||!v[k-q],fy+(ny<0?.6:0),1,-1);t(ix===sx-1||!v[k+1],1-fx+(nx>0?.6:0),0,1);t(ix===0||!v[k-1],fx+(nx<0?.6:0),0,-1);t(iz===sz-1||!v[k+sx],1-fz+(nz>0?.6:0),2,1);t(iz===0||!v[k-sx],fz+(nz<0?.6:0),2,-1);
        let dp;if(best===9){const u=Math.hypot(nx,ny,nz)||1;l=-1;dp=1.2;this.pt(a.px+A[0]*(x-a.cx)+A[1]*(y-a.cy)+A[2]*(z-a.cz),a.py+A[3]*(x-a.cx)+A[4]*(y-a.cy)+A[5]*(z-a.cz),a.pz+A[6]*(x-a.cx)+A[7]*(y-a.cy)+A[8]*(z-a.cz),-(A[0]*nx+A[1]*ny+A[2]*nz)/u,-(A[3]*nx+A[4]*ny+A[5]*nz)/u,-(A[6]*nx+A[7]*ny+A[8]*nz)/u,dp,i);continue}
        dp=l===0?(s>0?1-fx:fx):l===1?(s>0?1-fy:fy):s>0?1-fz:fz;this.pt(a.px+A[0]*(x-a.cx)+A[1]*(y-a.cy)+A[2]*(z-a.cz),a.py+A[3]*(x-a.cx)+A[4]*(y-a.cy)+A[5]*(z-a.cz),a.pz+A[6]*(x-a.cx)+A[7]*(y-a.cy)+A[8]*(z-a.cz),A[l]*s,A[3+l]*s,A[6+l]*s,dp,i)}}}
  /** Of many points keeps the few that hold it: for each side the deepest and the three that lie widest apart. */
  few(man){const keep=KEEP;keep.length=0;const cls=CLS;for(const c of cls)c.length=0;for(let i=0;i<TN;i++){const o=i*8,x=T_[o+3],y=T_[o+4],z=T_[o+5],ax=Math.abs(x),ay=Math.abs(y),az=Math.abs(z);cls[ay>=ax&&ay>=az?(y>0?0:1):ax>=az?(x>0?2:3):z>0?4:5].push(o)}
    for(const c of cls){if(!c.length)continue;if(c.length<=4){for(const o of c)keep.push(o);continue}const u=Math.abs(T_[c[0]+4])>.7?0:1,w=u===0?2:Math.abs(T_[c[0]+3])>.7?2:0;let a=0,b=0,e=0,f=0,sa=-1e9,sb=-1e9,se=-1e9,sf=-1e9;
      for(const o of c){const X=T_[o+u],Z=T_[o+w],old=man.has(T_[o+7])?.6:0,d=T_[o+6]*.5+old;let s=X+Z+d;if(s>sa){sa=s;a=o}s=X-Z+d;if(s>sb){sb=s;b=o}s=-X+Z+d;if(s>se){se=s;e=o}s=-X-Z+d;if(s>sf){sf=s;f=o}}
      keep.push(a);if(b!==a)keep.push(b);if(e!==a&&e!==b)keep.push(e);if(f!==a&&f!==b&&f!==e)keep.push(f)}return keep}
  /** Turns found points into springs for the solver, and crushes where the blow is too hard. a may be null (the world). */
  meet(a,b){if(!TN)return;const key=a?a.id:0;let man=b.man.get(key);if(!man){man=new Map();b.man.set(key,man)}const keep=this.few(man),next=new Map(),sa=a&&!a.asleep?a.slot:0,sb=b.slot;if(a)a.touch++;b.touch++;const k=keep.length,fr=a?Math.sqrt(a.fric*b.fric):b.fric;let hit=0,hx=0,hy=0,hz=0,hv=0,land=false;
    for(const o of keep){if(CN>=CMAX)break;const x=T_[o],y=T_[o+1],z=T_[o+2],nx=T_[o+3],ny=T_[o+4],nz=T_[o+5],d=T_[o+6],id=T_[o+7],c=CN*CS,rbx=x-b.px,rby=y-b.py,rbz=z-b.pz,rax=a?x-a.px:0,ray=a?y-a.py:0,raz=a?z-a.pz:0;CA[CN]=sa;CB[CN]=sb;
      let vx=b.vx+b.wy*rbz-b.wz*rby,vy=b.vy+b.wz*rbx-b.wx*rbz,vz=b.vz+b.wx*rby-b.wy*rbx;if(a){vx-=a.vx+a.wy*raz-a.wz*ray;vy-=a.vy+a.wz*rax-a.wx*raz;vz-=a.vz+a.wx*ray-a.wy*rax}const vn=vx*nx+vy*ny+vz*nz;
      // two ways along the face
      let ux,uy,uz;if(Math.abs(ny)>.7){ux=1;uy=0;uz=0}else{ux=0;uy=1;uz=0}const dt=ux*nx+uy*ny+uz*nz;ux-=nx*dt;uy-=ny*dt;uz-=nz*dt;const ul=1/Math.sqrt(ux*ux+uy*uy+uz*uz);ux*=ul;uy*=ul;uz*=ul;const wx=ny*uz-nz*uy,wy=nz*ux-nx*uz,wz=nx*uy-ny*ux;
      CC[c]=nx;CC[c+1]=ny;CC[c+2]=nz;CC[c+3]=ux;CC[c+4]=uy;CC[c+5]=uz;CC[c+6]=wx;CC[c+7]=wy;CC[c+8]=wz;CC[c+9]=rax;CC[c+10]=ray;CC[c+11]=raz;CC[c+12]=rbx;CC[c+13]=rby;CC[c+14]=rbz;CC[c+15]=-Math.max(0,d-.08);
      const ma=sa*7,mb=sb*7,K=(X,Y,Z)=>{let s=BM[ma]+BM[mb];let p=ray*Z-raz*Y,q=raz*X-rax*Z,r=rax*Y-ray*X;s+=p*(BM[ma+1]*p+BM[ma+2]*q+BM[ma+3]*r)+q*(BM[ma+2]*p+BM[ma+4]*q+BM[ma+5]*r)+r*(BM[ma+3]*p+BM[ma+5]*q+BM[ma+6]*r);p=rby*Z-rbz*Y;q=rbz*X-rbx*Z;r=rbx*Y-rby*X;s+=p*(BM[mb+1]*p+BM[mb+2]*q+BM[mb+3]*r)+q*(BM[mb+2]*p+BM[mb+4]*q+BM[mb+5]*r)+r*(BM[mb+3]*p+BM[mb+5]*q+BM[mb+6]*r);return s>0?1/s:0};
      const kn=K(nx,ny,nz);CC[c+16]=kn;CC[c+17]=K(ux,uy,uz);CC[c+18]=K(wx,wy,wz);const old=man.get(id);if(old){CC[c+19]=old[0];CC[c+20]=old[1];CC[c+21]=old[2]}else CC[c+19]=CC[c+20]=CC[c+21]=0;CC[c+22]=fr;CC[c+23]=1e30;const rec=old||[0,0,0];next.set(id,rec);CREC[CN]=rec;
      if(vn<-9||vn<-3.5&&kn*vn*vn>6e5){land=!a&&(FLAG[this.w.get(Math.floor(x-nx*.3),Math.floor(y-ny*.3),Math.floor(z-nz*.3))]&F_LAND)>0;const E=.5*kn*vn*vn;if(E>hit){hit=E;hx=x-nx*.3;hy=y-ny*.3;hz=z-nz*.3;hv=vn}if(E>2600&&!b.tough){if(this.blow(a,b,x,y,z,nx,ny,nz,E,vn,k))CC[c+23]=kn*-vn*(a||land?.8:.62)}}
      if(b.m>9000&&!b.tough){/* a point can carry no more than the stuff there bears */const B=b.in(x+nx*.5,y+ny*.5,z+nz*.5),mb=b.get(Math.floor(B[0]),Math.floor(B[1]),Math.floor(B[2]));let ma,la=false;if(a){const A=a.in(x-nx*.3,y-ny*.3,z-nz*.3);ma=a.get(Math.floor(A[0]),Math.floor(A[1]),Math.floor(A[2]))}else{ma=this.w.get(Math.floor(x-nx*.3),Math.floor(y-ny*.3),Math.floor(z-nz*.3));la=!ma||(FLAG[ma]&F_LAND)>0}const sb=mb?STREN[mb]:16,sa=la?1e3:ma?STREN[ma]:16,ar=Math.max(6,TN*(b.np>12000?6:b.np>4000?3:1.5))/k,cap=Math.min(sa,sb)*(b.str||1)*ar*130*(1+Math.max(0,b.age-1.5)*.6);if(cap<CC[c+23]){CC[c+23]=cap;CC[c+19]=Math.min(CC[c+19],cap);YI[CN]=sa<=sb?1:2}else YI[CN]=0}else YI[CN]=0;
      CN++}
    b.man.set(key,next);if(hit>900&&this.onHit)this.onHit(hx,hy,hz,hit,hv,a,b);
    // a great weight coming down grinds everything along the face
    if(hit>4e6&&TN>3||hv<-13&&b.m>5000&&hit>2e5)this.grind(a,b,hit)}
  /** A blow: how many voxels its energy pays for, on the weaker side. */
  blow(a,b,x,y,z,nx,ny,nz,E,vn,k){if(this.crushed.length>40)return false;const[lx,ly,lz]=b.in(x+nx*.5,y+ny*.5,z+nz*.5),mb=b.get(Math.floor(lx),Math.floor(ly),Math.floor(lz)),ma=a?(()=>{const p=a.in(x-nx*.3,y-ny*.3,z-nz*.3);return a.get(Math.floor(p[0]),Math.floor(p[1]),Math.floor(p[2]))})():this.w.get(Math.floor(x-nx*.3),Math.floor(y-ny*.3),Math.floor(z-nz*.3)),sb=mb?STREN[mb]:20,sa=ma?STREN[ma]*(FLAG[ma]&F_LAND?9:1):20,T=a&&a.tough?0:1;let did=false;
    const e=E*.5,na=T?e*sb/(sa+sb)/(520*sa+300):0,nb=e*sa/(sa+sb)/(520*sb+300);
    if(na>1.2){this.crushed.push([a,x,y,z,Math.min(7,Math.cbrt(na*.6)+.35),sa]);did=true}if(nb>1.2){this.crushed.push([b,x,y,z,Math.min(7,Math.cbrt(nb*.6)+.35),sb]);did=true}return did}
  grind(a,b,E){const s=Math.max(1,Math.floor(TN/420)),dp=clamp(Math.sqrt(2*E*b.im)/5,1,4);let land=0,n=0;for(let i=0;i<TN;i+=s){const o=i*8,x=T_[o]-T_[o+3]*.3,y=T_[o+1]-T_[o+4]*.3,z=T_[o+2]-T_[o+5]*.3;n++;if(a)continue;if(FLAG[this.w.get(Math.floor(x),Math.floor(y),Math.floor(z))]&F_LAND)land++;else GR.push([x,y,z,-T_[o+3],-T_[o+4],-T_[o+5],dp])}if(!b.smash||b.smash[3]<E)b.smash=[T_[0],T_[1],T_[2],E,a?1:land/n]}
  /* ---- one beat ---- */
  step(){this.beat=(this.beat||0)+1;const L=this.list,W=this.w;CN=0;let ns=1;const act=ACT;act.length=0;
    for(const b of L){if(b.hold||b.asleep)continue;if(ns>=SMAX)break;b.slot=ns++;b.touch=0;act.push(b);const s=b.slot*7,o=b.iw;BM[s]=b.im;BM[s+1]=o[0];BM[s+2]=o[1];BM[s+3]=o[2];BM[s+4]=o[3];BM[s+5]=o[4];BM[s+6]=o[5]}
    this.awake=act.length;IDS.clear();for(const b of L)IDS.add(b.id);
    // what touches what
    L.sort((a,b)=>a.lo[0]-b.lo[0]);for(let i=0;i<L.length;i++){const a=L[i];if(a.hold)continue;for(let j=i+1;j<L.length;j++){const b=L[j];if(b.lo[0]>a.hi[0])break;if(b.hold||a.asleep&&b.asleep||a.lo[1]>b.hi[1]||b.lo[1]>a.hi[1]||a.lo[2]>b.hi[2]||b.lo[2]>a.hi[2]||a.mate&&a.mate===b.mate||a.ghost||b.ghost)continue;
        const s=a.asleep?a:b.asleep?b:null;if(s){const o=s===a?b:a,e=o.vx*o.vx+o.vy*o.vy+o.vz*o.vz;if(e>40&&o.m*6>s.m||e>900){if(ns<SMAX){s.wake();s.slot=ns++;s.touch=0;act.push(s);const k=s.slot*7,q=s.iw;BM[k]=s.im;BM[k+1]=q[0];BM[k+2]=q[1];BM[k+3]=q[2];BM[k+4]=q[3];BM[k+5]=q[4];BM[k+6]=q[5]}}}
        let p=a,q=b;if(q.np>p.np){p=b;q=a}if(q.asleep){/* the one that feels has to be awake */const z=p;p=q;q=z}this.pair(p,q);if(TN)this.meet(p,q)}}
    for(const b of act)if(!b.nostat){this.static(b);if(TN)this.meet(null,b)}
    for(const b of act){b.age+=DT;if(b.man.size>12)for(const k of b.man.keys())if(k&&!IDS.has(k))b.man.delete(k)}
    // load
    BV.fill(0,0,ns*12);for(const b of act){const s=b.slot*12;if(this.water>0)this.float(b);BV[s]=b.vx;BV[s+1]=b.vy;BV[s+2]=b.vz;BV[s+3]=b.wx;BV[s+4]=b.wy;BV[s+5]=b.wz}
    const J=this.joints;for(const j of J)this.jprep(j);
    const w=TAU*30,z=10,a1=2*z+H_*w,a2=H_*w*a1,a3=1/(1+a2),br=w/a1,ms=a2*a3,is=a3;
    for(let s=0;s<SUB;s++){for(const b of act){const k=b.slot*12;BV[k+1]-=this.g*b.grav*H_}this.warm();for(const j of J)this.jsolve(j,true);this.solve(br,ms,is);
      for(let k=12;k<ns*12;k+=12){BV[k+6]+=BV[k]*H_;BV[k+7]+=BV[k+1]*H_;BV[k+8]+=BV[k+2]*H_;BV[k+9]+=BV[k+3]*H_;BV[k+10]+=BV[k+4]*H_;BV[k+11]+=BV[k+5]*H_}
      for(const j of J)this.jsolve(j,false);this.solve(0,1,0)}
    YIELD.length=0;for(let c=0;c<CN;c++){const r=CREC[c],o=c*CS;r[0]=CC[o+19];r[1]=CC[o+20];r[2]=CC[o+21];if(YI[c]&&CC[o+19]>CC[o+23]*.97&&YIELD.length<60){const b=act[CB[c]-1],a=CA[c]?act[CA[c]-1]:null;YIELD.push([YI[c]===1?a:b,b.px+CC[o+12],b.py+CC[o+13],b.pz+CC[o+14],CC[o],CC[o+1],CC[o+2],b,YI[c]])}}
    // back, and who may rest
    for(const b of act){const s=b.slot*12;b.vx=BV[s];b.vy=BV[s+1];b.vz=BV[s+2];b.wx=BV[s+3];b.wy=BV[s+4];b.wz=BV[s+5];b.px+=BV[s+6];b.py+=BV[s+7];b.pz+=BV[s+8];const x=BV[s+9]*.5,y=BV[s+10]*.5,z=BV[s+11]*.5,q=b.q,[a,c,d,e]=q;let A=a+x*e+y*d-z*c,B=c+y*e+z*a-x*d,C=d+z*e+x*c-y*a,F=e-x*a-y*c-z*d;const l=1/Math.sqrt(A*A+B*B+C*C+F*F);q[0]=A*l;q[1]=B*l;q[2]=C*l;q[3]=F*l;
      const sp=b.vx*b.vx+b.vy*b.vy+b.vz*b.vz;if(sp>67600){const k=260/Math.sqrt(sp);b.vx*=k;b.vy*=k;b.vz*=k}const ws=b.wx*b.wx+b.wy*b.wy+b.wz*b.wz,wl=Math.min(22,900/b.rad);if(ws>wl*wl){const k=wl/Math.sqrt(ws);b.wx*=k;b.wy*=k;b.wz*=k}const dr=b.touch>2?.975:b.touch?.992:.9995;if(b.touch>2&&sp<400){b.vx*=.985;b.vz*=.985}b.wx*=dr;b.wy*=dr;b.wz*=dr;
      b.turn();b.fit();const e2=sp+ws*b.rad*b.rad*.25;if(e2<(b.touch>1&&b.age>1.5?20:b.touch?9:1)&&(b.touch||b.wet))b.still+=DT;else b.still=Math.min(0,b.still);if(b.py<-60||b.px<-400||b.pz<-400||b.px>W.W+400||b.pz>W.D+400)b.lost=true}
    // heaps fall asleep together
    for(const b of act)UF[b.slot]=b.slot;const find=x=>{while(UF[x]!==x){UF[x]=UF[UF[x]];x=UF[x]}return x};for(let c=0;c<CN;c++){if(CA[c]&&CB[c])UF[find(CA[c])]=find(CB[c])}for(const j of J)if(j.a&&j.b&&!j.a.asleep&&!j.b.asleep)UF[find(j.a.slot)]=find(j.b.slot);
    for(const b of act)MINS[b.slot]=1e9;for(const b of act){const r=find(b.slot);MINS[r]=Math.min(MINS[r],b.awakeFor>0?0:b.still)}for(const b of act){if(b.awakeFor>0)b.awakeFor-=DT;if(MINS[find(b.slot)]>.45||b.still>1.6&&!(b.awakeFor>0)){b.asleep=true;b.vx=b.vy=b.vz=b.wx=b.wy=b.wz=0}}
    // now and then a sleeper feels for what it lies on
    for(let k=0;L.length&&k<(L.length>20?2:this.beat%8?0:1);k++){const b=L[this.rr++%L.length];if(!b.asleep||b.hold||b.wet)continue;this.static(b);let ok=TN>0;if(!ok){for(const o of L)if(o!==b&&!o.hold&&o.hi[0]>b.lo[0]&&o.lo[0]<b.hi[0]&&o.hi[1]>b.lo[1]&&o.lo[1]<b.hi[1]&&o.hi[2]>b.lo[2]&&o.lo[2]<b.hi[2]){ok=true;break}}if(!ok&&!J.some(j=>j.a===b||j.b===b))b.wake()}}
  warm(){for(let n=0;n<CN;n++){const c=n*CS,a=CA[n]*12,b=CB[n]*12,p=CC[c+19],q=CC[c+20],r=CC[c+21];if(!p)continue;this.imp(n,c,a,b,CC[c]*p+CC[c+3]*q+CC[c+6]*r,CC[c+1]*p+CC[c+4]*q+CC[c+7]*r,CC[c+2]*p+CC[c+5]*q+CC[c+8]*r)}}
  imp(n,c,a,b,x,y,z){let m;if(a){m=CA[n]*7;const k=BM[m];BV[a]-=x*k;BV[a+1]-=y*k;BV[a+2]-=z*k;const u=CC[c+9],v=CC[c+10],w=CC[c+11],p=v*z-w*y,q=w*x-u*z,r=u*y-v*x;BV[a+3]-=BM[m+1]*p+BM[m+2]*q+BM[m+3]*r;BV[a+4]-=BM[m+2]*p+BM[m+4]*q+BM[m+5]*r;BV[a+5]-=BM[m+3]*p+BM[m+5]*q+BM[m+6]*r}
    m=CB[n]*7;const k=BM[m];BV[b]+=x*k;BV[b+1]+=y*k;BV[b+2]+=z*k;const u=CC[c+12],v=CC[c+13],w=CC[c+14],p=v*z-w*y,q=w*x-u*z,r=u*y-v*x;BV[b+3]+=BM[m+1]*p+BM[m+2]*q+BM[m+3]*r;BV[b+4]+=BM[m+2]*p+BM[m+4]*q+BM[m+5]*r;BV[b+5]+=BM[m+3]*p+BM[m+5]*q+BM[m+6]*r}
  solve(br,ms,is){const V=BV,C=CC;for(let n=0;n<CN;n++){const c=n*CS,a=CA[n]*12,b=CB[n]*12,nx=C[c],ny=C[c+1],nz=C[c+2],ax=C[c+9],ay=C[c+10],az=C[c+11],bx=C[c+12],by=C[c+13],bz=C[c+14];
      // how far apart now
      const s=C[c+15]+(V[b+6]+V[b+10]*bz-V[b+11]*by-V[a+6]-V[a+10]*az+V[a+11]*ay)*nx+(V[b+7]+V[b+11]*bx-V[b+9]*bz-V[a+7]-V[a+11]*ax+V[a+9]*az)*ny+(V[b+8]+V[b+9]*by-V[b+10]*bx-V[a+8]-V[a+9]*ay+V[a+10]*ax)*nz;
      let dx=V[b]+V[b+4]*bz-V[b+5]*by-V[a]-V[a+4]*az+V[a+5]*ay,dy=V[b+1]+V[b+5]*bx-V[b+3]*bz-V[a+1]-V[a+5]*ax+V[a+3]*az,dz=V[b+2]+V[b+3]*by-V[b+4]*bx-V[a+2]-V[a+3]*ay+V[a+4]*ax;
      let bias=0,m=1,i=0;if(s>0)bias=s/H_;else if(br){bias=Math.max(br*s,-26);m=ms;i=is}const o=C[c+19];let p=-C[c+16]*m*(dx*nx+dy*ny+dz*nz+bias)-i*o;let v=o+p;if(v<0)v=0;else if(v>C[c+23])v=C[c+23];p=v-o;C[c+19]=v;if(p)this.imp(n,c,a,b,nx*p,ny*p,nz*p);
      // rubbing
      const f=C[c+22]*v;dx=V[b]+V[b+4]*bz-V[b+5]*by-V[a]-V[a+4]*az+V[a+5]*ay;dy=V[b+1]+V[b+5]*bx-V[b+3]*bz-V[a+1]-V[a+5]*ax+V[a+3]*az;dz=V[b+2]+V[b+3]*by-V[b+4]*bx-V[a+2]-V[a+3]*ay+V[a+4]*ax;
      const ux=C[c+3],uy=C[c+4],uz=C[c+5],wx=C[c+6],wy=C[c+7],wz=C[c+8],q0=C[c+20],r0=C[c+21];let q=q0-C[c+17]*(dx*ux+dy*uy+dz*uz),r=r0-C[c+18]*(dx*wx+dy*wy+dz*wz);const l=q*q+r*r;if(l>f*f){const k=l>0?f/Math.sqrt(l):0;q*=k;r*=k}C[c+20]=q;C[c+21]=r;q-=q0;r-=r0;if(q||r)this.imp(n,c,a,b,ux*q+wx*r,uy*q+wy*r,uz*q+wz*r)}}
  /* ---- pins and ropes: {a,b (b may be null: the world), la,lb (grid points), len (0: a pin)} ---- */
  jprep(j){const A=j.a,B=j.b,p=A.out(j.la[0],j.la[1],j.la[2]),q=B?B.out(j.lb[0],j.lb[1],j.lb[2]):j.lb;j.p=p;j.q=q;const live=!(A.asleep||A.hold)||B&&!(B.asleep||B.hold);j.live=live;if(!live)return;if(B&&B.asleep!==A.asleep){A.wake();B.wake()}if(A.asleep&&!B)return;j.sa=A.asleep||A.hold?0:A.slot;j.sb=B&&!B.asleep&&!B.hold?B.slot:0;if(!j.sa&&!j.sb){j.live=false;return}
    j.r=[p[0]-A.px,p[1]-A.py,p[2]-A.pz];j.s=B?[q[0]-B.px,q[1]-B.py,q[2]-B.pz]:[0,0,0];j.d=[p[0]-q[0],p[1]-q[1],p[2]-q[2]];j.f=0}
  jsolve(j,bias){if(!j.live)return;const V=BV,a=j.sa*12,b=j.sb*12,[rx,ry,rz]=j.r,[sx,sy,sz]=j.s;let dx=j.d[0]+(V[a+6]+V[a+10]*rz-V[a+11]*ry)-(V[b+6]+V[b+10]*sz-V[b+11]*sy),dy=j.d[1]+(V[a+7]+V[a+11]*rx-V[a+9]*rz)-(V[b+7]+V[b+11]*sx-V[b+9]*sz),dz=j.d[2]+(V[a+8]+V[a+9]*ry-V[a+10]*rx)-(V[b+8]+V[b+9]*sy-V[b+10]*sx);
    const go=(nx,ny,nz,err)=>{const ma=j.sa*7,mb=j.sb*7,vx=V[a]+V[a+4]*rz-V[a+5]*ry-V[b]-V[b+4]*sz+V[b+5]*sy,vy=V[a+1]+V[a+5]*rx-V[a+3]*rz-V[b+1]-V[b+5]*sx+V[b+3]*sz,vz=V[a+2]+V[a+3]*ry-V[a+4]*rx-V[b+2]-V[b+3]*sy+V[b+4]*sx;const p=ry*nz-rz*ny,q=rz*nx-rx*nz,r=rx*ny-ry*nx,P=sy*nz-sz*ny,Q=sz*nx-sx*nz,S=sx*ny-sy*nx;
      const ia=BM[ma+1]*p+BM[ma+2]*q+BM[ma+3]*r,ib=BM[ma+2]*p+BM[ma+4]*q+BM[ma+5]*r,ic=BM[ma+3]*p+BM[ma+5]*q+BM[ma+6]*r,ja=BM[mb+1]*P+BM[mb+2]*Q+BM[mb+3]*S,jb=BM[mb+2]*P+BM[mb+4]*Q+BM[mb+5]*S,jc=BM[mb+3]*P+BM[mb+5]*Q+BM[mb+6]*S,k=BM[ma]+BM[mb]+p*ia+q*ib+r*ic+P*ja+Q*jb+S*jc;if(k<=0)return;
      let l=-(vx*nx+vy*ny+vz*nz+(bias?clamp(err*60,-160,160):0))/k;if(j.len&&l>0)l=0;if(j.max)l=clamp(l,-j.max*H_,j.max*H_);j.f+=Math.abs(l);V[a]+=nx*l*BM[ma];V[a+1]+=ny*l*BM[ma];V[a+2]+=nz*l*BM[ma];V[a+3]+=ia*l;V[a+4]+=ib*l;V[a+5]+=ic*l;if(b){V[b]-=nx*l*BM[mb];V[b+1]-=ny*l*BM[mb];V[b+2]-=nz*l*BM[mb];V[b+3]-=ja*l;V[b+4]-=jb*l;V[b+5]-=jc*l}};
    if(j.len){const d=Math.hypot(dx,dy,dz);if(d<=j.len||d<.01)return;go(dx/d,dy/d,dz/d,d-j.len)}else{go(1,0,0,dx);go(0,1,0,dy);go(0,0,1,dz)}}
  /** Water carries what is lighter than itself. */
  float(b){const wl=this.water;if(b.lo[1]>wl){b.wet=0;return}const h=b.hi[1]-b.lo[1],k=clamp((wl-b.lo[1])/h,0,1);b.wet=k;const vol=b.hull||b.n*1.02,up=vol*k*this.g*DT;b.vy+=Math.min(up*b.im,this.g*DT*2.2);const d=1-.045*k;b.vx*=d;b.vy*=1-.07*k;b.vz*=d;b.wx*=d;b.wy*=d;b.wz*=d;
    // it rights itself a little: its top looks for the sky
    if(b.hull){const R=b.R;b.wx+=-R[7]*-1*-1.2*DT*k*3;b.wz+=-R[1]*1.2*DT*k*3*-1*-1}}
}
const YI=new Uint8Array(CMAX),YIELD=[];const IDS=new Set(),KEEP=[],CLS=[[],[],[],[],[],[]],CREC=new Array(CMAX),ACT=[],UF=new Int32Array(SMAX),MINS=new Float64Array(SMAX),GR=[];
if(typeof module!=='undefined')module.exports=0;
