/* Every Box: a room cut open. The shell, the furniture and the things are put together in arrays with their depths, then the light is laid on. */
const WH=104; // height of the walls
class Room{
  constructor(def,o={}){this.def=def;this.W=def.W;this.D=def.D;this.open=o.open||{};this.night=o.night||0;this.lite=!!o.lite;const W=this.W,D=this.D;
    this.OX=D+14;this.OY=Math.ceil(WH*KZ)+16;this.w=W+D+28;this.h=this.OY+Math.ceil((W+D)/2)+18;const N=o.dry?1:this.w*this.h;
    this.C=new Uint32Array(N);this.Z=new Float32Array(N);this.N=new Uint8Array(N);this.O=new Int16Array(N);this.E=new Uint8Array(N);this.S=new Float32Array(N);this.out=new Uint32Array(N);
    this.furn=(def.furn||[]).map((f,i)=>this.place(f,i));this.sprites=new Map();this.places();if(!o.dry)this.stat()}
  /** [name, side, u, options] at a wall ('r': the right one, 'l': the left one), or [name,'f',x,y,turn,options] */
  place(f,i){const[n,s,a,b,c,d]=f;let o,r,x,y,z;if(s==='f'){o=d||{};r=c;x=a;y=b}else{o=b||{};r=s==='l'?1:0;x=s==='l'?(o.off||0):a;y=s==='l'?a:(o.off||0)}z=o.z||0;if(typeof F[n]!=='function')throw Error('no furniture '+n);
    const q=F[n]({...(this.def.style||{}),...o}),W=(r&1)?q.d:q.w,D=(r&1)?q.w:q.d;for(const e of q.doors)if(e.hinge)e.hinge=r===1||r===2?'r':'l';return{n,i,q,r,x,y,z,W,D,o}}
  /** a rectangle of a piece of furniture in the room */
  rect(f,x,y,w,d){const{q,r}=f;return r===0?[f.x+x,f.y+y,w,d]:r===1?[f.x+y,f.y+q.w-x-w,d,w]:r===2?[f.x+q.w-x-w,f.y+q.d-y-d,w,d]:[f.x+q.d-y-d,f.y+x,d,w]}
  places(){const d=this.def,P=this.surf=[],S=this.solid=[];P.push({id:'floor',t:['floor','floor.'+d.kind],x:1,y:1,w:this.W-2,d:this.D-2,z:0,h:96,r:-1,m:d.fm||'wood'});this.doors=[];
    for(const f of this.furn){for(const b of f.q.solid){const[x,y,w,e]=this.rect(f,b[0],b[1],b[3],b[4]);S.push({x,y,w,d:e,z:b[2]+f.z,h:b[5],f:f.i})}
      for(const s of f.q.surf){const[x,y,w,e]=this.rect(f,s.x,s.y,s.w,s.d);P.push({...s,id:f.i+':'+s.id,x,y,w,d:e,z:s.z+f.z,r:f.r,f:f.i,g:s.g&&f.i+':'+s.g,ng:s.ng&&f.i+':'+s.ng,m:s.m||f.o.sm||({sofa:'cloth',bed:'cloth',rod:'metal',fridge:'glass',stove:'metal',tub:'tile',bsink:'tile',ttop:'tile',sinkin:'metal',kc:'stone',sinkside:'stone',towel:'metal',win:'stone'}[s.t[0]]||'wood')})}
      for(const e of f.q.doors){const op=e.k==='drawer'?0:0,[x,y,w,dd]=this.rect(f,e.b[0],e.b[1],e.b[3],e.d||1.6);this.doors.push({id:f.i+':'+e.id,f:f.i,e,k:e.k,x,y,w,d:dd,z:e.b[2]+f.z,h:e.b[4]})}}
    (d.win||[]).forEach((w,i)=>{const s=w.s==='l'?{x:0,y:w.u+1,w:7,d:w.w-2}:{x:w.u+1,y:0,w:w.w-2,d:7};if(!w.ns)P.push({id:'win'+i,t:['win'],...s,z:w.z,h:w.h,r:w.s==='l'?1:0,m:'stone'})});
    (d.walls||[]).forEach((w,i)=>{const[s,u,l,z0,z1,t]=w;P.push({id:'wall'+i,k:'wall',t:[t||'wall'],s,u,l,z0,z1,r:s==='l'?1:0,m:'wall'})});this.byId={};for(const s of P)this.byId[s.id]=s}
  zones(x,y){const o=[];for(const z of this.def.zone||[])if(x>=z[1]&&y>=z[2]&&x<=z[1]+z[3]&&y<=z[2]+z[4])o.push(z[0]);return o}
  isOpen(s){return s.ng?!this.open[s.ng]:!s.g||!!this.open[s.g]}
  sprite(k,f){let s=this.sprites.get(k);if(!s){s=f();this.sprites.set(k,s);if(this.sprites.size>160)this.sprites.delete(this.sprites.keys().next().value)}return s}
  /** the shell: floor, two walls with their openings, the cut edge */
  shell(){const d=this.def,g=new R3.Pen(),W=this.W,D=this.D,cut=d.cut||'d8b48c/br/c39a72/4',H=WH,[wl,wr]=Array.isArray(d.wall)?d.wall:[d.wall,d.wall];
    g.b(-5,-5,-7,W+5,D+5,7,'8a5f42/hs/6f4a35/2',d.floor);
    const wall=(s,m)=>{const L=s==='l'?D:W,op=[...(d.win||[]).filter(w=>w.s===s),...(d.door&&[].concat(d.door)||[]).filter(w=>w.s===s).map(w=>({...w,z:0,h:w.h||78,w:w.w||36,door:1}))].sort((a,b)=>a.u-b.u);const put=(u,l,z,h,mm,mt)=>{if(l<=0||h<=0)return;s==='l'?g.b(-5,u,z,5,l,h,mm,mt):g.b(u,-5,z,l,5,h,mm,mt)};let u=0;
      const piece=(u,l,z0,z1)=>{const low=d.low;if(low){const lh=low[1];if(z0<lh)put(u,l,z0,Math.min(z1,lh)-z0,low[0],cut);if(z1>lh)put(u,l,Math.max(z0,lh),z1-Math.max(z0,lh),m,cut)}else put(u,l,z0,z1-z0,m,cut)};
      for(const o of op){piece(u,o.u-u,0,H);piece(o.u,o.w,0,o.z);piece(o.u,o.w,o.z+o.h,H);u=o.u+o.w}piece(u,L-u,0,H);
      const bx=(u,v,z,l,e,h,mm)=>s==='l'?g.b(v,u,z,e,l,h,mm):g.b(u,v,z,l,e,h,mm);const tr=d.trim||'f0e6d2';let q=0;for(const o of[...op.filter(o=>o.door),{u:L,w:0}]){bx(q,0,0,o.u-q,.8,5,tr);if(d.low)bx(q,0,d.low[1]-1.5,o.u-q,.9,2.4,tr);q=o.u+o.w}bx(0,0,H-3.4,L,1,3.4,tr);
      for(const o of op)if(o.door){const dm=o.m||'a9713f/wu';bx(o.u,-3.6,0,o.w,1.6,o.h,dm);bx(o.u+4,-2,8,o.w-8,.8,24,dm);bx(o.u+4,-2,38,o.w-8,.8,o.h-44,dm);bx(o.u-2.4,-.6,0,2.6,1.6,o.h+2.4,tr);bx(o.u+o.w-.2,-.6,0,2.6,1.6,o.h+2.4,tr);bx(o.u-2.4,-.6,o.h,o.w+4.8,1.6,2.8,tr);if(s==='l')g.s(-1.4,o.u+4.6,34,1.2,1.2,1.2,'c9a24a~');else g.s(o.u+o.w-4.6,-1.4,34,1.2,1.2,1.2,'c9a24a~')}
      else{const sc=o.sc||d.sc||1,sky={1:'8ec6df/sk/86ad6a',2:'7fc0dc/sk/3f8fae',3:'a9c9d6/sk/8a8f9c',4:'9fd0e0/sk/86ad6a',5:'8f8cb0/sk/8a8f9c',6:'c9d6e2/sk/e8eef2',7:'9fd0e0/sk/86ad6a'}[sc]+'/'+sc+'!';
        bx(o.u,-4.6,o.z,o.w,.6,o.h,sky);bx(o.u,-4.4,o.z,o.w,2.4,1.2,tr);bx(o.u,-4.4,o.z+o.h-1.6,o.w,2.4,1.6,tr);bx(o.u,-4.4,o.z,1.4,2.4,o.h,tr);bx(o.u+o.w-1.4,-4.4,o.z,1.4,2.4,o.h,tr);bx(o.u+o.w/2-.7,-4.2,o.z,1.4,1.8,o.h,tr);if(o.h>34)bx(o.u,-4.2,o.z+o.h*.62,o.w,1.8,1.3,tr);
        bx(o.u-2.6,-.4,o.z-1,2.8,1.4,o.h+3,tr);bx(o.u+o.w-.2,-.4,o.z-1,2.8,1.4,o.h+3,tr);bx(o.u-2.6,-.4,o.z+o.h,o.w+5.2,1.6,2.6,tr);if(!o.ns)bx(o.u-2,-2,o.z-2,o.w+4,9.6,2,tr);
        if(o.cu){const c=o.cu,zt=o.z+o.h+4;bx(o.u-7,1.6,zt,o.w+14,1.2,1.2,'8a6a3a~');const n=5;for(let i=0;i<n;i++){const wv=i&1?.6:0;bx(o.u-6+i*1.8,1.4+wv,o.z-8+(o.cs?8:0),1.8,1.2,o.h+12-(o.cs?8:0),c);bx(o.u+o.w+6-(i+1)*1.8,1.4+wv,o.z-8+(o.cs?8:0),1.8,1.2,o.h+12-(o.cs?8:0),c)}}
        else if(o.lace){bx(o.u-1,1,o.z+o.h*.45,o.w+2,.7,1,'8a6a3a~');bx(o.u,1.1,o.z+2,o.w/2-3,.5,o.h*.44,'f6efe0/lc//4');bx(o.u+o.w/2+3,1.1,o.z+2,o.w/2-3,.5,o.h*.44,'f6efe0/lc//4')}}};
    wall('l',wl);wall('r',wr);(d.deco||(()=>{}))(g,this);return R3.draw(g.p,0,{rim:.22,ao:.6,lift:.13})}
  blit(s,X,Y,Z,own,tr){const W=this.w,H=this.h,bx=Math.round(X-Y)+this.OX-s.ox,by=Math.round((X+Y)/2-Z*KZ)+this.OY-s.oy,{C,Z:ZB,N,O,E}=this,b=own?.7:0;
    const Q=this.clip,x0=Math.max(0,-bx,Q?Q[0]-bx:0),x1=Math.min(s.w,W-bx,Q?Q[2]-bx:1e9),y0=Math.max(0,-by,Q?Q[1]-by:0),y1=Math.min(s.h,H-by,Q?Q[3]-by:1e9);
    for(let y=y0;y<y1;y++){let i=y*s.w+x0,j=(y+by)*W+x0+bx;for(let x=x0;x<x1;x++,i++,j++){const c=s.c[i],a=c>>>24;if(!a)continue;const z=s.z[i]+Z;if(z+b<ZB[j])continue;if(a===255)C[j]=c;else{const o=C[j],k=a/255,m=q=>((o>>>q&255)*(1-k)+(c>>>q&255)*k)|0;C[j]=(255<<24|m(16)<<16|m(8)<<8|m(0))>>>0}ZB[j]=z;N[j]=s.n[i];O[j]=own;E[j]=s.e?s.e[i]&1:0}}}
  furnSprite(f){const st={};let k=f.i+'';for(const e of f.q.doors){const o=!!this.open[f.i+':'+e.id];st[e.id]=o;k+=o?1:0}return this.sprite('f'+k,()=>{const g=new R3.Pen();f.q.draw(g,st);return R3.draw(g.p,f.r,{ao:1,rim:.26})})}
  orig(f){const{q,r}=f;return[f.x+(r===2?q.w:r===3?q.d:0),f.y+(r===1?q.w:r===2?q.d:0)]}
  /** what does not move: kept until a door is opened */
  stat(){if(!this.sh)this.sh=this.shell();this.C.fill(0);this.Z.fill(-1e9);this.N.fill(0);this.O.fill(0);this.E.fill(0);this.blit(this.sh,0,0,0,0);for(const f of this.furn){const[x,y]=this.orig(f);this.blit(this.furnSprite(f),x,y,f.z,0)}
    this.b={C:this.C.slice(),Z:this.Z.slice(),N:this.N.slice(),E:this.E.slice()};this.dirty=null}
  setOpen(id,v){if(v)this.open[id]=1;else delete this.open[id];this.stat()}
  px(x,y,z){return[x-y+this.OX,(x+y)/2-z*KZ+this.OY]}
  /** the point of the room that shows at a pixel */
  at(px,py){const x=Math.round(px),y=Math.round(py);if(x<0||y<0||x>=this.w||y>=this.h)return null;const i=y*this.w+x,z=this.Z[i];if(z<-1e8)return null;const s=x-this.OX,t=2*(y-this.OY+z*KZ);return{x:(t+s)/2,y:(t-s)/2,z,o:this.O[i],n:this.N[i]}}
  /** the door or drawer at a point */
  doorAt(p){if(!p)return null;let best=null;for(const d of this.doors){const f=this.furn[d.f],op=!!this.open[d.id];let{x,y,w,d:dd,z,h}=d;if(op){if(d.k==='drawer'){const[a,b,c,e]=this.rect(f,d.e.b[0],d.e.b[1],d.e.b[3],d.e.pull+3);x=a;y=b;w=c;dd=e;z=d.z;h=d.h}else if(d.k==='lid'){h=d.e.d;}else{const l=d.e.hinge!=='r',[a,b,c,e]=this.rect(f,l?d.e.b[0]-.6:d.e.b[0]+d.e.b[3]-1.8,d.e.b[1]+1,2.4,Math.min(d.e.b[3],LEAF));x=a;y=b;w=c;dd=e}}
      if(p.x>=x-1&&p.y>=y-1&&p.x<=x+w+1.8&&p.y<=y+dd+1.8&&p.z>=z-.6&&p.z<=z+h+.6)best=d}return best}
  /** where the picture of a thing lies: [x0,y0,x1,y1] */
  area(t,m=9){const x=Math.round(t.x-t.y)+this.OX-t.s.ox,y=Math.round((t.x+t.y)/2-t.z*KZ)+this.OY-t.s.oy;return[x-m,y-m,x+t.s.w+m,y+t.s.h+m]}
  /** puts the things in: list of {s (sprite), x,y,z, fw,fd,fh (size), wall}; owner numbers are index+1. rect: only this part is made anew */
  compose(list,rect){const b=this.b,w=this.w;if(rect){const r=[Math.max(0,rect[0]|0),Math.max(0,rect[1]|0),Math.min(w,Math.ceil(rect[2])),Math.min(this.h,Math.ceil(rect[3]))];if(r[2]<=r[0]||r[3]<=r[1])return null;this.clip=r;for(let y=r[1];y<r[3];y++){const i=y*w+r[0],e=y*w+r[2];this.C.set(b.C.subarray(i,e),i);this.Z.set(b.Z.subarray(i,e),i);this.N.set(b.N.subarray(i,e),i);this.E.set(b.E.subarray(i,e),i);this.O.fill(0,i,e)}}
    else{this.clip=null;this.C.set(b.C);this.Z.set(b.Z);this.N.set(b.N);this.E.set(b.E);this.O.fill(0)}
    list.forEach((t,i)=>{if(t&&!t.hid)this.blit(t.s,t.x,t.y,t.z,i+1)});this.light(list);const c=this.clip;this.clip=null;return c||[0,0,w,this.h]}
  light(list){const{w,h,C,Z,N,E,O,S,out,def:d}=this,OX=this.OX,OY=this.OY,W=this.W,D=this.D,[X0,Y0,X1,Y1]=this.clip||[0,0,w,h];for(let y=Y0;y<Y1;y++)S.fill(1,y*w+X0,y*w+X1);
    const flat=(x0,y0,x1,y1,z,r,k,own)=>{const a=Math.max(X0,Math.floor(x0-r-y1-r)+OX),b=Math.min(X1-1,Math.ceil(x1+r-y0+r)+OX),t=Math.max(Y0,Math.floor((x0+y0-2*r)/2-z*KZ)+OY),e=Math.min(Y1-1,Math.ceil((x1+y1+2*r)/2-z*KZ)+OY);for(let j=t;j<=e;j++)for(let i=a;i<=b;i++){const q=j*w+i;if(Math.abs(Z[q]-z)>1.1||O[q]===own&&own)continue;const s=i-OX,v=2*(j-OY+z*KZ),x=(v+s)/2,y=(v-s)/2,dx=Math.max(x0-x,0,x-x1),dy=Math.max(y0-y,0,y-y1),m=Math.hypot(dx,dy)/r;if(m<1){const f=1-k*(1-m);if(f<S[q])S[q]=f}}};
    const onwall=(s,u0,u1,z0,z1,r,k)=>{u0-=.5;u1+=2.5;z0-=3;for(let u=Math.floor(u0-r);u<=u1+r;u++){for(let sy=0;sy<(z1-z0+2*r)*KZ;sy++){const z=z1+r-sy/KZ,X=s==='l'?0:u,Y=s==='l'?u:0,i=Math.round(X-Y)+OX,j=Math.round((X+Y)/2-z*KZ)+OY;if(i<X0||j<Y0||i>=X1||j>=Y1)continue;const q=j*w+i;if(O[q]||Math.abs(Z[q]-z)>2.4)continue;const dx=Math.max(u0-u,0,u-u1),dz=Math.max(z0-z,0,z-z1),m=Math.hypot(dx,dz)/r;if(m<1){const f=1-k*(1-m);if(f<S[q])S[q]=f}}}};
    if(!this.lite){for(const s of this.solid)if(s.z<14)flat(s.x,s.y,s.x+s.w,s.y+s.d,0,7,.34,0);(list||[]).forEach((t,i)=>{if(!t||t.hid||t.mat)return;if(t.wall)onwall(t.wall,t.wall==='l'?t.y-t.fd/2:t.x-t.fw/2,t.wall==='l'?t.y+t.fd/2:t.x+t.fw/2,t.z,t.z+t.fh,3,.34);else if(!t.hang)flat(t.x-t.fw/2+.6,t.y-t.fd/2+.6,t.x+t.fw/2-.6,t.y+t.fd/2-.6,t.z,3.6,.4,i+1)})}
    // the hour: day through the windows, or lamps in the evening
    const nt=this.night,wins=(d.win||[]).map(q=>({l:q.s==='l',u:q.u,w:q.w,z:q.z,h:q.h})),lamps=[];(list||[]).forEach(t=>{if(t&&!t.hid&&t.lamp&&t.on)lamps.push([t.x,t.y,t.z+t.fh*.7,t.lamp])});for(const q of d.lamp||[])lamps.push(q);if(nt&&this.ceil)lamps.push([W/2,D/2,92,1.5]);
    const tn=d.tint||[1,1,1],sol=this.solid;
    for(let j=Y0;j<Y1;j++)for(let i=X0;i<X1;i++){const q=j*w+i,c=C[q];if(!(c>>>24)){out[q]=0;continue}const z=Z[q],s=i-OX,v=2*(j-OY+z*KZ),x=(v+s)/2,y=(v-s)/2,by=(((i&1)*2+(j&1)*3)&3)/4-.375;let r,g,b;
      if(E[q]){if(nt){r=.34;g=.36;b=.55;if(O[q]){r=g=1.02;b=1}}else r=g=b=1;const sm=O[q]&&nt?1:1;r*=sm}
      else{let a=S[q];if(!this.lite){const wx=N[q]===3||x>1.2?Math.max(0,x):0,wy=Math.max(0,y);if(x>-2&&y>-2&&z>=0){a*=1-(x<1.6?.07:.17*Math.exp(-wx/8))-(y<1.6?.07:.17*Math.exp(-wy/8));if(N[q]!==1)a*=1-.16*Math.exp(-z/7)}else if(z<0)a*=.82}
        if(nt){r=.46*a;g=.45*a;b=.64*a;for(const l of lamps){const dx=x-l[0],dy=y-l[1],dz=z-l[2],e=Math.hypot(dx,dy,dz*.9)/(46*l[3]);if(e<1.35){let k=Math.max(0,1-e/1.35);k=Math.round((k*k*(3-2*k)+by*.09)*9)/9;k*=(N[q]===1&&dz>2?.45:1)*(.6+.4*a);r+=k*.74;g+=k*.52;b+=k*.16}}}
        else{let gl=0,sun=0;for(const e of wins){const cu=e.u+e.w/2,dx=e.l?x:x-cu,dy=e.l?y-cu:y,dz=z-e.z-e.h/2;gl+=Math.max(0,1-Math.hypot(dx,dy,dz)/110)*.12;if(N[q]===1||N[q]===0){const k=e.l?x:y;if(k>0){const u=(e.l?y:x)-k*.42,zz=z+k*.78;if(u>e.u+1.5&&u<e.u+e.w-1.5&&zz>e.z+1.5&&zz<e.z+e.h-1.5&&Math.abs(u-cu)>1.1&&!(e.h>34&&Math.abs(zz-e.z-e.h*.64)<1)){let sh=0;for(const p of sol){let t0=.03,t1=k-.5;const ox=x,oy=y,oz=z+.4,ddx=e.l?-1:-.42,ddy=e.l?-.42:-1,ddz=.78;const f=(o,dd,lo,hi)=>{let A=(lo-o)/dd,B=(hi-o)/dd;if(A>B){const t=A;A=B;B=t}if(A>t0)t0=A;if(B<t1)t1=B};f(ox,ddx,p.x,p.x+p.w);if(t0<t1)f(oy,ddy,p.y,p.y+p.d);if(t0<t1)f(oz,ddz,p.z,p.z+p.h);if(t0<t1){sh=1;break}}if(!sh)sun=Math.max(sun,N[q]===1?.3:.16)}}}}
          a*=.93+Math.min(.16,gl);a=Math.round((a+by*.03)*32)/32;r=(a+sun)*tn[0];g=(a+sun*.82)*tn[1];b=(a*.985+sun*.42)*tn[2]}}
      const R=Math.min(255,(c&255)*r),G=Math.min(255,(c>>>8&255)*g),B=Math.min(255,(c>>>16&255)*b);out[q]=(255<<24|B<<16|G<<8|R)>>>0}
    // the far outline of the cut
  }
}
if(typeof module!=='undefined')module.exports={Room,WH};
