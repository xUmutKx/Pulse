/* Redoubt: the pencil. Little solids (box, ball, drum, roof) are seen from the board's own angle and laid down as pixels: few tones, a dark outline, no soft edges. */
const PX=(()=>{
const HW=22,HH=16,DZ=.485,DU=.7274,ZP=21.4;/* half a square on the screen, the way to the eye, pixels for one step up */
class P{constructor(w,h){this.w=w;this.h=h;this.d=new Uint8ClampedArray(w*h*4)}
 set(x,y,c,a=255){x|=0;y|=0;if(x<0||y<0||x>=this.w||y>=this.h||a<=0)return;const i=(y*this.w+x)*4,d=this.d;if(a>=255||!d[i+3]){d[i]=c>>16;d[i+1]=c>>8&255;d[i+2]=c&255;d[i+3]=a}else{const k=a/255;d[i]+=((c>>16)-d[i])*k;d[i+1]+=((c>>8&255)-d[i+1])*k;d[i+2]+=((c&255)-d[i+2])*k;d[i+3]=Math.max(d[i+3],a)}}
 a(x,y){return x<0||y<0||x>=this.w||y>=this.h?0:this.d[(y*this.w+x)*4+3]}
 at(x,y){const i=(y*this.w+x)*4,d=this.d;return d[i]<<16|d[i+1]<<8|d[i+2]}
 rect(x,y,w,h,c,a){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.set(x+i,y+j,c,a);return this}
 line(x0,y0,x1,y1,c,a){const n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0),1);for(let i=0;i<=n;i++)this.set(Math.round(x0+(x1-x0)*i/n),Math.round(y0+(y1-y0)*i/n),c,a);return this}
 ell(cx,cy,rx,ry,c,a){for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++)if(((x+.5-cx)/rx)**2+((y+.5-cy)/ry)**2<=1)this.set(x,y,c,a);return this}
 poly(pt,c,a){let y0=1e9,y1=-1e9;for(const p of pt){y0=Math.min(y0,p[1]);y1=Math.max(y1,p[1])}for(let y=Math.floor(y0);y<=y1;y++){const X=[];for(let i=0;i<pt.length;i++){const[a0,b0]=pt[i],[a1,b1]=pt[(i+1)%pt.length],Y=y+.5;if(b0<=Y&&b1>Y||b1<=Y&&b0>Y)X.push(a0+(Y-b0)/(b1-b0)*(a1-a0))}X.sort((p,q)=>p-q);for(let i=0;i+1<X.length;i+=2)for(let x=Math.round(X[i]);x<Math.round(X[i+1]);x++)this.set(x,y,c,a)}return this}
 blit(q,x,y,flip){for(let j=0;j<q.h;j++)for(let i=0;i<q.w;i++){const k=(j*q.w+(flip?q.w-1-i:i))*4,a=q.d[k+3];if(a)this.set(x+i,y+j,q.d[k]<<16|q.d[k+1]<<8|q.d[k+2],a)}return this}
 outline(c=0x120e1a,a=255,diag){const l=[];for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++)if(!this.a(x,y)&&(this.a(x-1,y)>90||this.a(x+1,y)>90||this.a(x,y-1)>90||this.a(x,y+1)>90))l.push(x,y);for(let i=0;i<l.length;i+=2)this.set(l[i],l[i+1],c,a);return this}
 map(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++)if(this.a(x,y)){const c=f(this.at(x,y),x,y);if(c!=null){const i=(y*this.w+x)*4;this.d[i]=c>>16;this.d[i+1]=c>>8&255;this.d[i+2]=c&255}}return this}
 copy(){const q=new P(this.w,this.h);q.d.set(this.d);return q}
}
const mix=(a,b,k)=>{const f=s=>Math.round((a>>s&255)+((b>>s&255)-(a>>s&255))*k);return f(16)<<16|f(8)<<8|f(0)};
const hex=s=>parseInt(s.slice(1),16);
const RC={};
/** Six tones of a colour: shadows go to blue violet, lights to warm cream. */
const ramp=c=>RC[c]||(RC[c]=[mix(c,0x120c22,.74),mix(c,0x1a1230,.54),mix(c,0x241a3a,.3),c,mix(c,0xffeec0,.24),mix(c,0xfff6dc,.52)]);
/* a turn: rows of a matrix that brings the world into the solid's own directions */
const rot=(rx=0,ry=0,rz=0)=>{const a=Math.cos(rx),b=Math.sin(rx),c=Math.cos(ry),d=Math.sin(ry),e=Math.cos(rz),f=Math.sin(rz);/* R=Rz*Ry*Rx, transposed */return[e*c,f*c,-d,e*d*b-f*a,f*d*b+e*a,c*b,e*d*a+f*b,f*d*a-e*b,c*a]};
const I3=[1,0,0,0,1,0,0,0,1];
/** Collects solids: centre x,y,z and half sizes, in squares of the board. r:[x,y,z] turns, em glows, mt metal shine */
class Mod{constructor(){this.l=[];this.o=[0,0,0];this.k=1}
 add(t,x,y,z,a,b,c,col,o={}){const k=this.k;this.l.push({t,c:[x*k+this.o[0],y*k+this.o[1],z*k+this.o[2]],s:[a*k,b*k,c*k],m:o.r?rot(...o.r):I3,col:typeof col==='string'?hex(col):col,em:o.em||0,tp:o.tp??1,mt:o.mt||0,g:o.g||0});return this}
 box(x,y,z,a,b,c,col,o){return this.add(0,x,y,z,a,b,c,col,o)}
 ball(x,y,z,a,b,c,col,o){return this.add(1,x,y,z,a,b,c,col,o)}
 /** a drum standing on z; tp: how wide the top is against the foot */
 drum(x,y,z,r,h,col,o){return this.add(2,x,y,z,r,r,h,col,o)}
 roof(x,y,z,a,b,c,col,o){return this.add(3,x,y,z,a,b,c,col,o)}
 /** a rod between two points */
 rod(x0,y0,z0,x1,y1,z1,r,col,o={}){const dx=x1-x0,dy=y1-y0,dz=z1-z0,L=Math.hypot(dx,dy,dz)||1e-6,Z=[dx/L,dy/L,dz/L];let X=Math.abs(Z[2])<.9?[-Z[1],Z[0],0]:[0,-Z[2],Z[1]];const n=Math.hypot(...X);X=X.map(v=>v/n);const Y=[Z[1]*X[2]-Z[2]*X[1],Z[2]*X[0]-Z[0]*X[2],Z[0]*X[1]-Z[1]*X[0]];this.add(o.box?0:2,(x0+x1)/2,(y0+y1)/2,(z0+z1)/2,r,r*(o.fl||1),L/2,col,o);this.l[this.l.length-1].m=[...X,...Y,...Z];return this}
 at(x,y,z,k=1){this.o=[x,y,z];this.k=k;return this}}
const LIGHT=(()=>{const v=[.1,.52,.85],n=Math.hypot(...v);return v.map(q=>q/n)})();
/** Looks at the solids. o: w,h size, ox,oy where the square's middle lies, k scale, rot quarter turns, line outline colour, fl flat pictures for the panel */
function see(mod,o={}){const w=o.w||48,h=o.h||56,ox=o.ox??w/2,oy=o.oy??h-14,k=o.k||1,p=new P(w,h),L=mod.l,q=((o.rot||0)%4+4)%4,C=[1,0,-1,0][q],S=[0,1,0,-1][q];
 const id=new Int16Array(w*h).fill(-1),tone=new Float32Array(w*h),dep=new Float32Array(w*h).fill(-99),fac=new Int8Array(w*h);
 /* the light stands still while the thing turns */
 const lx=C*LIGHT[0]+S*LIGHT[1],ly=-S*LIGHT[0]+C*LIGHT[1],lz=LIGHT[2],Dx=C*DZ+S*DZ,Dy=-S*DZ+C*DZ,Dz=DU;
 const pre=L.map(s=>{const m=s.m,z=s.s;return[(m[0]*Dx+m[1]*Dy+m[2]*Dz)/z[0],(m[3]*Dx+m[4]*Dy+m[5]*Dz)/z[1],(m[6]*Dx+m[7]*Dy+m[8]*Dz)/z[2]]});
 for(let py=0;py<h;py++)for(let px=0;px<w;px++){const sx=(px+.5-ox)/k/HW,sy=(py+.5-oy)/k/HH,wx=(sx+sy)/2,wy=(sy-sx)/2,Ox=C*wx+S*wy,Oy=-S*wx+C*wy;let bt=-99,bi=-1,bn=0,nx=0,ny=0,nz=0;
  for(let i=0;i<L.length;i++){const s=L[i],m=s.m,z=s.s,a=Ox-s.c[0],b=Oy-s.c[1],c=-s.c[2],ax=(m[0]*a+m[1]*b+m[2]*c)/z[0],ay=(m[3]*a+m[4]*b+m[5]*c)/z[1],az=(m[6]*a+m[7]*b+m[8]*c)/z[2],d=pre[i],dx=d[0],dy=d[1],dz=d[2];let t0=-99,t1=99,f=-1,X=0,Y=0,Z=0;
   if(s.t===1){const A=dx*dx+dy*dy+dz*dz,B=ax*dx+ay*dy+az*dz,Q=ax*ax+ay*ay+az*az-1,D=B*B-A*Q;if(D<0)continue;t1=(-B+Math.sqrt(D))/A;X=ax+dx*t1;Y=ay+dy*t1;Z=az+dz*t1;f=0}
   else{const cut=(n0,n1,n2,e,fi)=>{const u=n0*dx+n1*dy+n2*dz,v=e-(n0*ax+n1*ay+n2*az);if(Math.abs(u)<1e-9){if(v<0)t1=-99;return}const t=v/u;if(u>0){if(t<t1){t1=t;f=fi;X=n0;Y=n1;Z=n2}}else if(t>t0)t0=t};
    if(s.t===0){cut(1,0,0,1,1);cut(-1,0,0,1,2);cut(0,1,0,1,3);cut(0,-1,0,1,4);cut(0,0,1,1,5);cut(0,0,-1,1,6)}
    else if(s.t===3){cut(1,0,.5,.5,1);cut(-1,0,.5,.5,2);cut(0,1,0,1,3);cut(0,-1,0,1,4);cut(0,0,-1,1,6)}
    else{cut(0,0,1,1,5);cut(0,0,-1,1,6);/* round wall, may taper */const g=(s.tp-1)/2,e=(s.tp+1)/2,A=dx*dx+dy*dy-g*g*dz*dz,R0=e+g*az,B=ax*dx+ay*dy-g*dz*R0,Q=ax*ax+ay*ay-R0*R0,D=B*B-A*Q;if(D<0)continue;if(Math.abs(A)>1e-9){const r=Math.sqrt(D);let u=(-B-r)/A,v=(-B+r)/A;if(u>v){const c0=u;u=v;v=c0}if(A>0){if(u>t0)t0=u;if(v<t1){t1=v;f=7}}else{/* steep cone: keep the part with a real radius */if(R0+g*dz*v>=0&&v>t0&&!(R0+g*dz*u>=0&&u<t1&&u>t0)){t0=v}else if(u<t1){t1=u;f=7}}if(f===7){const zz=az+dz*t1;X=ax+dx*t1;Y=ay+dy*t1;Z=-g*(e+g*zz)}}else if(Q>0)continue}}
   if(t0>=t1||t1<=bt||f<0)continue;const u=X/z[0],v=Y/z[1],e=Z/z[2];bt=t1;bi=i;bn=f;nx=m[0]*u+m[3]*v+m[6]*e;ny=m[1]*u+m[4]*v+m[7]*e;nz=m[2]*u+m[5]*v+m[8]*e}
  if(bi<0)continue;const j=py*w+px,n=Math.hypot(nx,ny,nz)||1,li=(nx*lx+ny*ly+nz*lz)/n;id[j]=bi;dep[j]=bt;fac[j]=bn;const s=L[bi];let T=1.05+Math.max(-.35,li)*2.9;if(s.mt&&li>.9)T+=1.2;tone[j]=T}
 for(let y=0;y<h;y++)for(let x=0;x<w;x++){const j=y*w+x,i=id[j];if(i<0)continue;const s=L[i];if(s.em){p.set(x,y,s.em===2&&(x+y)%2?mix(s.col,0xffffff,.4):s.col);continue}let T=tone[j];const lf=x>0?j-1:-1,rt=x<w-1?j+1:-1,up=y>0?j-w:-1,dn=y<h-1?j+w:-1;
   /* a dark seam where something nearer begins, a light rim on upper edges */
   const nearer=n=>n>=0&&id[n]>=0&&dep[n]-dep[j]>.12;if(nearer(up)||nearer(lf)||nearer(rt)||nearer(dn))T-=1;
   else if(up>=0&&(id[up]<0||dep[j]-dep[up]>.14)&&s.t!==1)T+=.75;
   if(dn>=0&&id[dn]===i&&fac[j]===5&&fac[dn]!==5&&s.t!==3)T+=.7;
   const r=ramp(s.col);p.set(x,y,r[Math.max(0,Math.min(5,Math.round(T)))])}
 if(o.line!==0)p.outline(o.line||0x150f1c);return p}
/* chance that is always the same */
const rng=n=>()=>{n=(n+0x6D2B79F5)>>>0;let t=n;t=Math.imul(t^t>>>15,t|1);t^=t+Math.imul(t^t>>>7,t|61);return((t^t>>>14)>>>0)/4294967296};
const hash2=(x,y,s=0)=>{let h=Math.imul(x*374761393+y*668265263+s*2147483647|0,1274126177);h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const noise=(x,y,s=0)=>{const a=Math.floor(x),b=Math.floor(y),u=x-a,v=y-b,f=t=>t*t*(3-2*t),g=(p,q)=>hash2(p,q,s);return(g(a,b)*(1-f(u))+g(a+1,b)*f(u))*(1-f(v))+(g(a,b+1)*(1-f(u))+g(a+1,b+1)*f(u))*f(v)};
const canvas=p=>{const c=document.createElement('canvas');c.width=p.w;c.height=p.h;c.getContext('2d').putImageData(new ImageData(p.d,p.w,p.h),0,0);return c};
return{P,Mod,see,mix,hex,ramp,rng,hash2,noise,canvas,HW,HH,ZP}})();
if(typeof module!=='undefined')module.exports=PX;
