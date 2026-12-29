/* Figures built in code, and things that fall, roll and knock together. Needs _g3.js. */
class Fig extends Mesh{
  B(c,x,y,z,a,b=a,d=a,k=PLAIN,n=12,m=8,cut=0){return this.ink(c,k).push().move(x,y,z).ball(a,b,d,n,m,cut).pop()}
  P(c,x,y,z,a,b,h,k=PLAIN,n=12,rx=0,rz=0){return this.ink(c,k).push().move(x,y,z).rz(rz).rx(rx).post(a,b,h,n).pop()}
  X(c,x,y,z,a,b,d,k=PLAIN,t=1,ry=0,rz=0,rx=0){return this.ink(c,k).push().move(x,y,z).ry(ry).rz(rz).rx(rx).box(a,b,d,t).pop()}
  V(c,l,r,k=PLAIN,n=8){this.ink(c,k);for(let i=0;i<l.length-1;i++){const f=j=>Array.isArray(r)?mix(r[0],r[1],j/(l.length-1)):r;this.limb(l[i],l[i+1],f(i),f(i+1),n);if(i)this.push().move(...l[i]).ball(f(i),f(i),f(i),n,6).pop()}return this}
  /** A turned shape: [l] its outline as [radius, height] from the foot up, [sz] how deep against its width, [wob] folds round it; [c] a colour or f(u, height, row). */
  L(c,l,{k=PLAIN,n=24,sz=1,wob=0,wn=9,a0=0,a1=TAU,x=0,y=0,z=0}={}){this.push().move(x,y,z);const P=(i,j)=>{const a=a0+(a1-a0)*i/n,[r,h]=l[j],q=Math.max(r,.002)*(1+wob*Math.sin(a*wn)*Math.max(0,1-(h-l[0][1])/(l[l.length-1][1]-l[0][1])*1.6));return[Math.sin(a)*q,h,Math.cos(a)*q*sz]},N=(i,j)=>{const d=(a,b)=>a.map((v,q)=>v-b[q]),u=d(P(i+.4,j),P(i-.4,j)),v=j===0?d(P(i,1),P(i,0)):j===l.length-1?d(P(i,j),P(i,j-1)):d(P(i,j+1),P(i,j-1));const o=[u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]],q=Math.hypot(...o)||1;return o.map(w=>w/q)};
    for(let j=0;j<l.length-1;j++)for(let i=0;i<n;i++){this.ink(typeof c==='function'?c(i/n,(l[j][1]+l[j+1][1])/2,j):c,k);this.quad(P(i,j),P(i+1,j),P(i+1,j+1),P(i,j+1),[N(i,j),N(i+1,j),N(i+1,j+1),N(i,j+1)])}return this.pop()}
  E(c,x,y,z,r=.12,dark=0){for(const s of[-1,1]){this.B(c,s*x,y,z,r,r*1.1,r*.6,GLOW,8,6);if(dark)this.B(dark,s*x*.96,y-.01,z+r*.5,r*.45,r*.6,r*.3,GLOSS,6,5)}return this}
  /** A person: [o] skin, top, legs, hair, tall. */
  man(o){const s=o.skin||0xe0b088,T=o.top,l=o.legs||0x3a3430;for(const a of[-1,1]){this.V(l,[[a*.34,1.5,0],[a*.38,.2,0]],[.3,.24]);this.B(o.shoe||0x2a1c14,a*.4,.14,.14,.25,.16,.4)}
    this.P(T,0,2.15,0,o.w?o.w*.86:.72,o.w||.8,1.7,PLAIN,14);this.B(T,0,3,0,(o.w||.8)*1.06,.34,.56,PLAIN,14,7);this.B(s,0,3.85,0,.56,.64,.58,PLAIN,14,10);this.P(s,0,3.3,0,.24,.22,.4);this.B(s,0,3.78,.58,.09,.13,.13);for(const a of[-1,1]){this.B(0xf6f2ea,a*.21,3.94,.5,.1,.08,.06,GLOSS,8,5);this.B(0x201812,a*.21,3.94,.55,.05,.06,.03,GLOSS,6,5);this.X(o.hair,a*.21,4.1,.52,.24,.05,.07)}return this}}
/** Rods and balls under gravity: each is one or two heavy points held apart, so they tumble, roll and come to rest by themselves. */
const Rods={l:[],floor:0,wall:null,g:34,deep:null,
  /** [o] at, to (the other end, if it is a rod), r, v speed, spin, bounce, mesh, tint. */
  add(o){const n=o.to?2:1,p=[[...o.at]],v=o.v||[0,0,0];if(n>1)p.push([...o.to]);const b={p,q:p.map((x,i)=>x.map((c,k)=>c-(v[k]+(o.spin?(i?1:-1)*o.spin[k]:0))/180)),r:o.r,len:n>1?Math.hypot(...[0,1,2].map(k=>o.to[k]-o.at[k])):0,bounce:o.bounce??.35,still:0,age:0,...o.more,o};this.l.push(b);return b},
  drop(b){const i=this.l.indexOf(b);if(i>=0)this.l.splice(i,1)},clear(){this.l.length=0},
  step(dt){const n=Math.max(1,Math.round(dt*180)),l=this.l;if(!l.length)return false;let any=false;for(const b of l)b.age+=dt;for(let s=0;s<n;s++){for(const b of l){if(b.still>.6&&!b.wake)continue;for(let i=0;i<b.p.length;i++){const p=b.p[i],q=b.q[i],w=this.deep?this.deep(p,b):null,drag=w?w.drag:.9995;for(let k=0;k<3;k++){const v=(p[k]-q[k])*drag;q[k]=p[k];p[k]+=v+(k===1?-this.g*(w?w.lift:1)/32400:w?w.push[k]/32400:0)}}
        if(b.len){const[a,c]=b.p,d=[0,1,2].map(k=>c[k]-a[k]),L=Math.hypot(...d)||1,e=(L-b.len)/L/2;for(let k=0;k<3;k++){a[k]+=d[k]*e;c[k]-=d[k]*e}}
        for(let i=0;i<b.p.length;i++){const p=b.p[i],q=b.q[i];if(p[1]<this.floor+b.r&&!(b.over&&b.over(p))){const vy=p[1]-q[1];p[1]=this.floor+b.r;q[1]=p[1]+vy*b.bounce;for(const k of[0,2])q[k]=p[k]-(p[k]-q[k])*.982;if(vy<-.012&&b.hit)b.hit(-vy*180)}if(this.wall)this.wall(p,q,b)}}
      // knocks between them: two or three balls along each
      for(let i=0;i<l.length;i++)for(let j=i+1;j<l.length;j++){const a=l[i],b=l[j];if(a.still>.6&&b.still>.6)continue;const A=a.len?[0,.5,1]:[0],B=b.len?[0,.5,1]:[0],R=a.r+b.r;for(const u of A)for(const v of B){const P=k=>a.len?a.p[0][k]*(1-u)+a.p[1][k]*u:a.p[0][k],Q=k=>b.len?b.p[0][k]*(1-v)+b.p[1][k]*v:b.p[0][k],d=[0,1,2].map(k=>Q(k)-P(k)),L=Math.hypot(...d);if(L>=R||L<1e-6)continue;const m=(R-L)/L*.5;for(let k=0;k<3;k++){a.p[0][k]-=d[k]*m*(a.len?1-u:1);if(a.len)a.p[1][k]-=d[k]*m*u;b.p[0][k]+=d[k]*m*(b.len?1-v:1);if(b.len)b.p[1][k]+=d[k]*m*v}a.still=Math.min(a.still,.5);b.still=Math.min(b.still,.5)}}}
    for(const b of l){let v=0;b.p.forEach((p,i)=>p.forEach((c,k)=>v+=Math.abs(c-b.q[i][k])));b.still=v<.0035?b.still+dt:0;if(b.still<.6)any=true}return any},
  /** Lays the stack along a rod: its mesh stands on its middle, along Y. */
  pose(st,b){const a=b.p[0],c=b.p[1];st.push();if(!c)return st.move(...a);const d=[0,1,2].map(k=>c[k]-a[k]),L=Math.hypot(...d)||1;return st.move((a[0]+c[0])/2,(a[1]+c[1])/2,(a[2]+c[2])/2).ry(Math.atan2(d[0],d[2])).rx(Math.acos(clamp(d[1]/L,-1,1)))}};
/** A number that is pulled to where it should be by a spring: it overshoots and settles. */
class Spring{constructor(x=0,k=140,d=14){this.x=x;this.to=x;this.v=0;this.k=k;this.d=d}step(dt){for(let i=0;i<3;i++){this.v+=((this.to-this.x)*this.k-this.v*this.d)*dt/3;this.x+=this.v*dt/3}return Math.abs(this.v)>.01||Math.abs(this.to-this.x)>.003}}
