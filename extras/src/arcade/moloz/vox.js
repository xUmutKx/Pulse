/* Load Bearing: the world that stands still. Voxels, which pieces hang on to which, what each storey carries, and the light that finds its way in.
   Blocks of 16 know their own pieces; a hole only looks again at the blocks it touched. */
'use strict';
const SKY=24,LC=4;
class World{
  constructor(W,H,D){this.W=W;this.H=H;this.D=D;this.WD=W*D;this.v=new Uint8Array(W*H*D);
    this.w8=W>>3;this.h8=H>>3;this.d8=D>>3;this.c8=new Uint16Array(this.w8*this.h8*this.d8);
    this.bw=W>>4;this.bh=H>>4;this.bd=D>>4;this.nb=this.bw*this.bh*this.bd;this.info=new Array(this.nb).fill(null);this.stat=new Array(this.nb).fill(null);this.mul=new Float32Array(this.nb);
    this.cw=Math.ceil(W/32);this.ch=Math.ceil(H/32);this.cd=Math.ceil(D/32);this.nc=this.cw*this.ch*this.cd;this.dirty=new Uint8Array(this.nc);this.dirtyList=[];
    this.lw=W>>2;this.lh=H>>2;this.ld=D>>2;const n=this.lw*this.lh*this.ld;this.g4=new Uint8Array(n);this.sky=new Uint8Array(n);this.lit=new Uint16Array(n*3);this.tex=null;
    this.lamps=[];this.lbox=null;this.removed=0;this.rim=0;this.touched=new Set();this.changed=new Set();this.opened=[];this.lampHit=new Set()}
  i(x,y,z){return x+z*this.W+y*this.WD}
  get(x,y,z){return x<0||z<0||x>=this.W||z>=this.D||y>=this.H?0:y<0?MAT.bedrock:this.v[x+z*this.W+y*this.WD]}
  /* ---- made once, after the map is built ---- */
  count(){const{W,H,D,v,c8,g4,w8,d8,lw,ld}=this;c8.fill(0);g4.fill(0);let i=0;for(let y=0;y<H;y++)for(let z=0;z<D;z++){const a=(z>>3)*w8+(y>>3)*w8*d8,b=(z>>2)*lw+(y>>2)*lw*ld;for(let x=0;x<W;x++,i++){const m=v[i];if(m){c8[a+(x>>3)]++;if(!(FLAG[m]&(F_GLASS|F_SOFT|F_LAMP)))g4[b+(x>>2)]++}}}}
  /* ---- edits ---- */
  /** Takes one voxel away and notes what has to be looked at again. */
  del(x,y,z,i){const m=this.v[i];this.v[i]=0;this.c8[(x>>3)+(z>>3)*this.w8+(y>>3)*this.w8*this.d8]--;
    if(!(FLAG[m]&(F_GLASS|F_SOFT|F_LAMP))){const g=(x>>2)+(z>>2)*this.lw+(y>>2)*this.lw*this.ld;if(--this.g4[g]===9)this.opened.push(g)}
    else if(FLAG[m]&F_LAMP)this.lampHit.add(x+y*4096+z*16777216);
    this.mark(x,y,z);this.removed++;return m}
  add(x,y,z,m){if(x<0||y<0||z<0||x>=this.W||y>=this.H||z>=this.D)return;const i=this.i(x,y,z);if(this.v[i])return;this.v[i]=m;this.c8[(x>>3)+(z>>3)*this.w8+(y>>3)*this.w8*this.d8]++;this.g4[(x>>2)+(z>>2)*this.lw+(y>>2)*this.lw*this.ld]++;this.mark(x,y,z)}
  paint(x,y,z,m){const i=this.i(x,y,z);if(!this.v[i]||this.v[i]===m)return;this.v[i]=m;this.mark(x,y,z)}
  mark(x,y,z){const cx=x>>5,cy=y>>5,cz=z>>5,a=x&31,b=y&31,c=z&31;this.dc(cx,cy,cz);
    if(a===0)this.dc(cx-1,cy,cz);else if(a===31)this.dc(cx+1,cy,cz);if(b===0)this.dc(cx,cy-1,cz);else if(b===31)this.dc(cx,cy+1,cz);if(c===0)this.dc(cx,cy,cz-1);else if(c===31)this.dc(cx,cy,cz+1);
    const B=(x>>4)+(z>>4)*this.bw+(y>>4)*this.bw*this.bd;this.touched.add(B);this.changed.add(B);if((y&15)===15&&B+this.bw*this.bd<this.nb)this.stat[B+this.bw*this.bd]=null;
    // a piece cut exactly at the edge of a block hangs on in the next one
    if((x&15)===0&&x)this.changed.add(B-1);if((x&15)===15&&x<this.W-1)this.changed.add(B+1);if((z&15)===0&&z)this.changed.add(B-this.bw);if((z&15)===15&&z<this.D-1)this.changed.add(B+this.bw);if((y&15)===0&&y)this.changed.add(B-this.bw*this.bd);if((y&15)===15&&y<this.H-1)this.changed.add(B+this.bw*this.bd)}
  dc(x,y,z){if(x<0||y<0||z<0||x>=this.cw||y>=this.ch||z>=this.cd)return;const c=x+z*this.cw+y*this.cw*this.cd;if(!this.dirty[c]){this.dirty[c]=1;this.dirtyList.push(c)}}
  forget(){const u=this.bw,q=this.bw*this.bd;for(const b of this.touched){this.info[b]=null;this.stat[b]=null;for(const o of[1,-1,u,-u,q,-q]){const k=this.info[b+o];if(k)k.adj=null}}this.touched.clear()}
  /* ---- pieces ---- */
  /** The pieces inside one block of 16: how many, which of them touch the ground itself, and a map of them when there is more than one. */
  pieces(b){let k=this.info[b];if(k)return k;const{W,WD,v,bw,bd,w8,d8,c8}=this,bx=b%bw,bz=Math.floor(b/bw)%bd,by=Math.floor(b/(bw*bd)),x0=bx<<4,y0=by<<4,z0=bz<<4;let sum=0;
    for(let q=0;q<8;q++)sum+=c8[(bx<<1|q&1)+(bz<<1|q>>1&1)*w8+(by<<1|q>>2)*w8*d8];
    if(!sum)return this.info[b]=EMPTY;const L=LBUF,S=SBUF;let n=0;const anch=[0],size=[0];L.fill(0);let p=0;
    for(let y=0;y<16;y++)for(let z=0;z<16;z++){const r=x0+(z0+z)*W+(y0+y)*WD;for(let x=0;x<16;x++,p++){const m=v[r+x];if(m)L[p]=FLAG[m]&F_LAND||y0+y===0?254:255}}
    for(let s=0;s<4096;s++)if(L[s]>=254){n++;let a=0,c=0,h=0;const id=n>250?250:n;S[h++]=s;if(L[s]===254)a=1;L[s]=id;
      while(h){const i=S[--h];c++;const x=i&15,z=i>>4&15,y=i>>8;let j;
        if(x>0&&L[j=i-1]>=254){if(L[j]===254)a=1;L[j]=id;S[h++]=j}if(x<15&&L[j=i+1]>=254){if(L[j]===254)a=1;L[j]=id;S[h++]=j}
        if(z>0&&L[j=i-16]>=254){if(L[j]===254)a=1;L[j]=id;S[h++]=j}if(z<15&&L[j=i+16]>=254){if(L[j]===254)a=1;L[j]=id;S[h++]=j}
        if(y>0&&L[j=i-256]>=254){if(L[j]===254)a=1;L[j]=id;S[h++]=j}if(y<15&&L[j=i+256]>=254){if(L[j]===254)a=1;L[j]=id;S[h++]=j}}
      if(n>250){anch[250]|=a;size[250]+=c;n=250}else{anch.push(a);size.push(c)}}
    return this.info[b]={n,anch,size,lab:n>1?L.slice():null,adj:null}}
  /** Which pieces of the six blocks around touch which of this one: [mine, block, theirs, ...], the way down last. */
  around(b){const k=this.pieces(b);if(k.adj)return k.adj;const o=[];if(k.n){const{bw,bd,bh,v,W,WD}=this,bx=b%bw,bz=Math.floor(b/bw)%bd,by=Math.floor(b/(bw*bd));
      for(const[dx,dy,dz]of DIRS6){const X=bx+dx,Y=by+dy,Z=bz+dz;if(X<0||Y<0||Z<0||X>=bw||Y>=bh||Z>=bd)continue;const b2=X+Z*bw+Y*bw*bd,q=this.pieces(b2);if(!q.n)continue;
        const x0=bx<<4,y0=by<<4,z0=bz<<4,seen=new Set();for(let i=0;i<16;i++)for(let j=0;j<16;j++){let x,y,z;if(dx){x=dx>0?15:0;y=i;z=j}else if(dy){y=dy>0?15:0;x=i;z=j}else{z=dz>0?15:0;x=i;y=j}
          const a=x0+x+(z0+z)*W+(y0+y)*WD;if(!v[a]||!v[a+dx+dz*W+dy*WD])continue;const m=k.lab?k.lab[x|z<<4|y<<8]:1,t2=q.lab?q.lab[(x+dx&15)|(z+dz&15)<<4|(y+dy&15)<<8]:1;if(!m||!t2)continue;const s=m*256+t2;if(!seen.has(s)){seen.add(s);o.push(m,b2,t2)}}}}
    return k.adj=o}
  /** After a hole: every piece that no longer reaches the ground, each as a list of [block*256+piece]. */
  loose(){this.forget();const ok=new Map(),out=[],st=[];for(const b of this.changed){const k=this.pieces(b);for(let c=1;c<=k.n;c++){const s=b*256+c;if(ok.has(s))continue;const seen=[s];ok.set(s,3);st.length=0;st.push(s);let held=0;
        while(st.length){const q=st.pop(),B=Math.floor(q/256),C=q&255;if(this.pieces(B).anch[C]){held=1;break}const a=this.around(B);for(let i=0;i<a.length;i+=3)if(a[i]===C){const u=a[i+1]*256+a[i+2],w=ok.get(u);if(w===1){held=1;break}if(w===undefined){ok.set(u,3);seen.push(u);st.push(u)}}if(held)break}
        for(const q of seen)ok.set(q,held?1:2);if(!held)out.push(seen)}}
    return out}
  /** Lifts a loose piece out of the world into a grid of its own: {v,sx,sy,sz,x,y,z,n}. A great one goes block by block, its corner on the 32s, so that its old skin can be used again. */
  lift(list){const{bw,bd,W,WD,v}=this;let x0=1e9,y0=1e9,z0=1e9,x1=-1,y1=-1,z1=-1,n=0;const q=bw*bd,each=(s,f)=>{const b=Math.floor(s/256),c=s&255,k=this.info[b],X=(b%bw)<<4,Z=(Math.floor(b/bw)%bd)<<4,Y=Math.floor(b/q)<<4,L=k.lab;let p=0;for(let y=0;y<16;y++)for(let z=0;z<16;z++){const r=X+(Z+z)*W+(Y+y)*WD;for(let x=0;x<16;x++,p++)if(L?L[p]===c:v[r+x])f(X+x,Y+y,Z+z,r+x)}};
    if(list.length>40){for(const s of list){const b=Math.floor(s/256),X=(b%bw)<<4,Z=(Math.floor(b/bw)%bd)<<4,Y=Math.floor(b/q)<<4;x0=Math.min(x0,X);x1=Math.max(x1,X+15);y0=Math.min(y0,Y);y1=Math.max(y1,Y+15);z0=Math.min(z0,Z);z1=Math.max(z1,Z+15)}}
    else{for(const s of list)each(s,(x,y,z)=>{n++;if(x<x0)x0=x;if(x>x1)x1=x;if(y<y0)y0=y;if(y>y1)y1=y;if(z<z0)z0=z;if(z>z1)z1=z});if(!n)return null}
    const k32=Math.max(x1-x0,y1-y0,z1-z0)>=40;if(k32){x0&=~31;y0&=~31;z0&=~31}let str=0;for(const s of list)str=Math.max(str,this.mul[Math.floor(s/256)]);const sx=x1-x0+4&~3,sy=y1-y0+1,sz=z1-z0+1,o=new Uint8Array(sx*sy*sz),was=k32?new Set(this.dirtyList):null;n=0;
    for(const s of list){const b=Math.floor(s/256),k=this.info[b];if(k.lab||list.length<=40){each(s,(x,y,z,i)=>{if(list.length>40)n++;o[x-x0+(z-z0)*sx+(y-y0)*sx*sz]=v[i];this.del(x,y,z,i);this.removed--});continue}
      const X=(b%bw)<<4,Z=(Math.floor(b/bw)%bd)<<4,Y=Math.floor(b/q)<<4;for(let y=0;y<16;y++)for(let z=0;z<16;z++){const r=X+(Z+z)*W+(Y+y)*WD;o.set(v.subarray(r,r+16),X-x0+(Z+z-z0)*sx+(Y+y-y0)*sx*sz);v.fill(0,r,r+16)}n+=k.size[1];this.bare(b,X,Y,Z)}
    return{v:o,sx,sy,sz,x:x0,y:y0,z:z0,n,k32,was,str:str||1}}
  /** A block that was emptied whole. */
  bare(b,X,Y,Z){const{w8,d8,lw,ld,bw,bd,bh}=this;for(let y=0;y<2;y++)for(let z=0;z<2;z++)for(let x=0;x<2;x++)this.c8[(X>>3)+x+((Z>>3)+z)*w8+((Y>>3)+y)*w8*d8]=0;
    for(let y=0;y<4;y++)for(let z=0;z<4;z++)for(let x=0;x<4;x++){const g=(X>>2)+x+((Z>>2)+z)*lw+((Y>>2)+y)*lw*ld;if(this.g4[g]>9)this.opened.push(g);this.g4[g]=0}
    for(const L of this.lamps)if(L.m&&L.sx>>4===X>>4&&L.sy>>4===Y>>4&&L.sz>>4===Z>>4)this.lampHit.add(1);
    const cx=X>>5,cy=Y>>5,cz=Z>>5;this.dc(cx,cy,cz);if(X&16)this.dc(cx+1,cy,cz);else this.dc(cx-1,cy,cz);if(Y&16)this.dc(cx,cy+1,cz);else this.dc(cx,cy-1,cz);if(Z&16)this.dc(cx,cy,cz+1);else this.dc(cx,cy,cz-1);
    const q=bw*bd,x=b%bw,z=Math.floor(b/bw)%bd,y=Math.floor(b/q);this.touched.add(b);this.changed.add(b);if(x)this.changed.add(b-1);if(x<bw-1)this.changed.add(b+1);if(z)this.changed.add(b-bw);if(z<bd-1)this.changed.add(b+bw);if(y)this.changed.add(b-q);if(y<bh-1){this.changed.add(b+q);this.stat[b+q]=null}}
  /* ---- what carries what ---- */
  layers(b){let s=this.stat[b];if(s)return s;s=new Float64Array(16*9);const{bw,bd,W,WD,v}=this,X=(b%bw)<<4,Z=(Math.floor(b/bw)%bd)<<4,Y=Math.floor(b/(bw*bd))<<4;
    for(let y=0;y<16;y++){const o=y*9;for(let z=0;z<16;z++){const r=X+(Z+z)*W+(Y+y)*WD;for(let x=0;x<16;x++){const m=v[r+x];if(!m||FLAG[m]&F_LAND)continue;const d=DENS[m];s[o]+=d;s[o+1]+=d*x;s[o+2]+=d*z;if(Y+y===0)continue;const u=v[r+x-WD];if(!u)continue;const land=FLAG[u]&F_LAND,a=land?STREN[m]:Math.min(STREN[m],STREN[u]);s[o+3]+=a;s[o+4]+=a*x;s[o+5]+=a*z;s[o+6]+=a*x*x;s[o+7]+=a*z*z;if(land)s[o+8]+=a}}}
    return this.stat[b]=s}
  /** The whole building a block belongs to. Ground is where it ends. */
  building(s0,seen){const list=[],st=[s0];seen.add(s0);while(st.length){const q=st.pop(),B=Math.floor(q/256),C=q&255;list.push(q);const held=this.pieces(B).anch[C];if(held&&q!==s0)continue;const a=this.around(B);for(let i=0;i<a.length;i+=3)if(a[i]===C){const u=a[i+1]*256+a[i+2];if(seen.has(u))continue;if(held&&this.pieces(a[i+1]).anch[a[i+2]])continue;seen.add(u);st.push(u)}if(list.length>24000)break}return list}
  /** How much of its strength each storey of a building uses: the worst one, as {k, y}. */
  load(list,all){const bl=new Set(list.map(s=>Math.floor(s/256))),{bw,bd,H}=this,q=bw*bd;let mul=0,y0=H,y1=0;const A=LAY;A.fill(0);let cx=0,cz=0,cn=0;for(const b of bl){cx+=b%bw;cz+=Math.floor(b/bw)%bd;cn++;if(this.mul[b])mul=Math.max(mul,this.mul[b])}cx=Math.round(cx/cn)*16;cz=Math.round(cz/cn)*16;
    for(const b of bl){const s=this.layers(b),ox=((b%bw)<<4)-cx,oz=((Math.floor(b/bw)%bd)<<4)-cz,Y=Math.floor(b/q)<<4;y0=Math.min(y0,Y);y1=Math.max(y1,Y+16);for(let y=0;y<16;y++){const i=y*9,o=(Y+y)*9,m=s[i],a=s[i+3];if(!m&&!a)continue;A[o]+=m;A[o+1]+=s[i+1]+ox*m;A[o+2]+=s[i+2]+oz*m;A[o+3]+=a;A[o+4]+=s[i+4]+ox*a;A[o+5]+=s[i+5]+oz*a;A[o+6]+=s[i+6]+2*ox*s[i+4]+ox*ox*a;A[o+7]+=s[i+7]+2*oz*s[i+5]+oz*oz*a;A[o+8]+=s[i+8]}}
    let N=0,nx=0,nz=0,best={k:0,y:-1};const prof=all?[]:null;for(let y=y1-1;y>Math.max(1,y0);y--){const o=y*9;N+=A[o];nx+=A[o+1];nz+=A[o+2];const a=A[o+3];if(a<=0||N<60)continue;const X=A[o+4]/a,Z=A[o+5]/a,sx=Math.sqrt(Math.max(.4,A[o+6]/a-X*X)),sz=Math.sqrt(Math.max(.4,A[o+7]/a-Z*Z)),k=N/a*(1+1.5*Math.abs(nx/N-X)/sx+1.5*Math.abs(nz/N-Z)/sz)/LOADK/(mul||1);if(k>best.k)best={k,y,X:X+cx,Z:Z+cz,N};if(prof)prof.push([y,k]);const f=1-A[o+8]/a;if(f<1){N*=f;nx*=f;nz*=f}}
    best.bl=bl;best.prof=prof;return best}
  /** Every building gets just so much strength that it stands safely and falls once most of what carries it is gone. */
  calibrate(){const seen=new Set();this.forget();let n=0;for(let b=0;b<this.nb;b++){const k=this.pieces(b);for(let c=1;c<=k.n;c++){const s=b*256+c;if(seen.has(s)||k.anch[c])continue;const l=this.building(s,seen),r=this.load(l);if(r.k>0){const m=clamp(r.k/.34,.18,400);for(const q of r.bl)this.mul[q]=Math.max(this.mul[q],m)}n++}}this.changed.clear();return n}
  /** Looks at the buildings round the last holes. Gives those whose weakest storey is over its limit, and how near the worst of the others is. */
  strain(blocks){this.forget();const seen=new Set(),fail=[];let worst=0,at=null;for(const b of blocks){const k=this.pieces(b);for(let c=1;c<=k.n;c++){const s=b*256+c;if(seen.has(s))continue;const l=this.building(s,seen);if(l.length<2&&k.anch[c]&&l.length<3)continue;const r=this.load(l);if(r.k>1)fail.push(r);else if(r.k>worst){worst=r.k;at=r}}}return{fail,worst,at}}
  /** A storey gives way: what touches along that plane is crushed. */
  crush(r,each){const{bw,bd,W,WD,v}=this,q=bw*bd,by=r.y>>4;let n=0;for(const b of r.bl){if(Math.floor(b/q)!==by)continue;const X=(b%bw)<<4,Z=(Math.floor(b/bw)%bd)<<4;for(let z=Z;z<Z+16;z++)for(let x=X;x<X+16;x++){const i=x+z*W+r.y*WD,m=v[i];if(m&&!(FLAG[m]&(F_LAND|F_PROOF))&&v[i-WD]){this.del(x,r.y,z,i);n++;if(each)each(x,r.y,z,m)}}}return n}
  /* ---- a hole ---- */
  /** Breaks a ball out. rad[h] is how far it reaches into stuff of hardness h. Gives what broke: {n, by:{material:count}, some:[x,y,z,m,...]}. */
  hole(cx,cy,cz,rad,o={}){const R=Math.max(rad[1],rad[2],rad[3],rad[4],rad[5],rad[6]),{W,H,D,WD,v}=this,out={n:0,by:{},some:[],w:0},keep=o.some??60;if(R<=0)return out;const x0=Math.max(0,Math.floor(cx-R)),x1=Math.min(W-1,Math.ceil(cx+R)),y0=Math.max(1,Math.floor(cy-R)),y1=Math.min(H-1,Math.ceil(cy+R)),z0=Math.max(0,Math.floor(cz-R)),z1=Math.min(D-1,Math.ceil(cz+R)),rag=o.rag??.22;
    for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++){const a=(y+.5-cy)**2+(z+.5-cz)**2;if(a>R*R)continue;const r0=z*W+y*WD;for(let x=x0;x<=x1;x++){const m=v[r0+x];if(!m||FLAG[m]&F_PROOF)continue;const r=rad[HARD[m]]*(FLAG[m]&F_LAND?.72:1);if(!r)continue;const d=Math.sqrt(a+(x+.5-cx)**2);if(d>r*(1-rag*h3(x,y,z)))continue;this.del(x,y,z,r0+x);out.n++;out.w+=DENS[m];out.by[m]=(out.by[m]||0)+1;if(FLAG[m]&F_BOOM)(out.boom=out.boom||[]).push(x,y,z,m);if(out.some.length<keep*4)out.some.push(x,y,z,m);else if(Math.random()<keep/out.n){const q=Math.floor(Math.random()*keep)*4;out.some[q]=x;out.some[q+1]=y;out.some[q+2]=z;out.some[q+3]=m}}}
    return out}
  /* ---- a straight look ---- */
  /** Walks a ray through the voxels: {t,x,y,z,nx,ny,nz,m} or null. pass: flags it goes through. */
  ray(ox,oy,oz,dx,dy,dz,max,pass=0){const{W,H,D,WD,v,c8,w8,d8}=this;let t0=0;
    // into the box first
    for(const[o,d,s]of[[ox,dx,W],[oy,dy,H],[oz,dz,D]]){if(Math.abs(d)<1e-9){if(o<0||o>=s)return null;continue}const a=(0-o)/d,b=(s-o)/d;t0=Math.max(t0,Math.min(a,b));max=Math.min(max,Math.max(a,b))}if(t0>=max)return null;if(t0>0)t0+=1e-4;
    let x=Math.floor(ox+dx*t0),y=Math.floor(oy+dy*t0),z=Math.floor(oz+dz*t0);x=clamp(x,0,W-1);y=clamp(y,0,H-1);z=clamp(z,0,D-1);const sx=dx>0?1:-1,sy=dy>0?1:-1,sz=dz>0?1:-1,ix=dx?1/Math.abs(dx):1e30,iy=dy?1/Math.abs(dy):1e30,iz=dz?1/Math.abs(dz):1e30;
    let tx=dx?((dx>0?x+1-ox:ox-x)*ix):1e30,ty=dy?((dy>0?y+1-oy:oy-y)*iy):1e30,tz=dz?((dz>0?z+1-oz:oz-z)*iz):1e30,ax=-1,T=t0;
    for(let n=0;n<4096;n++){
      if(!c8[(x>>3)+(z>>3)*w8+(y>>3)*w8*d8]){const X=(dx>0?(x>>3)+1<<3:x>>3<<3),Y=(dy>0?(y>>3)+1<<3:y>>3<<3),Z=(dz>0?(z>>3)+1<<3:z>>3<<3),a=dx?(X-ox)/dx:1e30,b=dy?(Y-oy)/dy:1e30,c=dz?(Z-oz)/dz:1e30;T=Math.min(a,b,c);if(T>max)return null;
        if(a<=b&&a<=c){ax=0;x=dx>0?X:X-1;y=clamp(Math.floor(oy+dy*T),y>>3<<3,(y>>3<<3)+7);z=clamp(Math.floor(oz+dz*T),z>>3<<3,(z>>3<<3)+7)}else if(b<=c){ax=1;y=dy>0?Y:Y-1;x=clamp(Math.floor(ox+dx*T),x>>3<<3,(x>>3<<3)+7);z=clamp(Math.floor(oz+dz*T),z>>3<<3,(z>>3<<3)+7)}else{ax=2;z=dz>0?Z:Z-1;x=clamp(Math.floor(ox+dx*T),x>>3<<3,(x>>3<<3)+7);y=clamp(Math.floor(oy+dy*T),y>>3<<3,(y>>3<<3)+7)}
        if(x<0||y<0||z<0||x>=W||y>=H||z>=D)return null;tx=dx?((dx>0?x+1-ox:ox-x)*ix):1e30;ty=dy?((dy>0?y+1-oy:oy-y)*iy):1e30;tz=dz?((dz>0?z+1-oz:oz-z)*iz):1e30;continue}
      const m=v[x+z*W+y*WD];if(m&&!(pass&&FLAG[m]&pass))return{t:T,x,y,z,nx:ax===0?-sx:0,ny:ax===1?-sy:0,nz:ax===2?-sz:0,m};
      if(tx<=ty&&tx<=tz){T=tx;tx+=ix;x+=sx;ax=0;if(x<0||x>=W)return null}else if(ty<=tz){T=ty;ty+=iy;y+=sy;ax=1;if(y<0||y>=H)return null}else{T=tz;tz+=iz;z+=sz;ax=2;if(z<0||z>=D)return null}if(T>max)return null}
    return null}
  /* ---- light: cells of 4 voxels. The sky falls in from above and creeps round corners; lamps add their own colour ---- */
  daylight(){const{lw,lh,ld,g4,sky}=this,q=lw*ld;sky.fill(0);const Q=this.Q=new Int32Array(Math.max(4096,lw*ld*lh));let n=0;for(let z=0;z<ld;z++)for(let x=0;x<lw;x++)for(let y=lh-1;y>=0;y--){const i=x+z*lw+y*q;if(g4[i]>=10)break;sky[i]=SKY}
    for(let y=0;y<lh;y++)for(let z=0;z<ld;z++)for(let x=0;x<lw;x++){const i=x+z*lw+y*q;if(sky[i]!==SKY)continue;if(x&&!sky[i-1]&&g4[i-1]<10||x<lw-1&&!sky[i+1]&&g4[i+1]<10||z&&!sky[i-lw]&&g4[i-lw]<10||z<ld-1&&!sky[i+lw]&&g4[i+lw]<10)Q[n++]=i}this.seep(n)}
  seep(n){const{lw,lh,ld,g4,sky,Q}=this,q=lw*ld,N=Q.length;let h=0;while(h!==n){const i=Q[h];h=(h+1)%N;const l=sky[i];if(l<2)continue;const x=i%lw,z=Math.floor(i/lw)%ld,y=Math.floor(i/q);this.lb(x,y,z);
      const go=(j,v)=>{if(g4[j]<10&&sky[j]<v){sky[j]=v;Q[n]=j;n=(n+1)%N}};if(x)go(i-1,l-1);if(x<lw-1)go(i+1,l-1);if(z)go(i-lw,l-1);if(z<ld-1)go(i+lw,l-1);if(y)go(i-q,l===SKY?SKY:l-1);if(y<lh-1)go(i+q,l-1)}}
  lb(x,y,z){const b=this.lbox;if(!b){this.lbox=[x,y,z,x,y,z];return}if(x<b[0])b[0]=x;if(y<b[1])b[1]=y;if(z<b[2])b[2]=z;if(x>b[3])b[3]=x;if(y>b[4])b[4]=y;if(z>b[5])b[5]=z}
  /** A lamp: {x,y,z,c:[r,g,b],r cells}. Keeps what it lit, so that it can go out again. */
  shine(L,on=true){const{lw,lh,ld,g4,lit}=this,q=lw*ld;if(L.cells){for(let k=0;k<L.cells.length;k++){const i=L.cells[k]*3,a=L.amt[k];lit[i]-=L.c[0]*a>>6;lit[i+1]-=L.c[1]*a>>6;lit[i+2]-=L.c[2]*a>>6}this.lampBox(L);L.cells=null}
    if(!on||L.off)return;const X=L.x>>2,Y=L.y>>2,Z=L.z>>2,R=L.r||12,seen=new Map(),Q=[];let s=X+Z*lw+Y*q;if(X<0||Y<0||Z<0||X>=lw||Y>=lh||Z>=ld)return;seen.set(s,R);Q.push(s);
    for(let h=0;h<Q.length;h++){const i=Q[h],l=seen.get(i);if(l<=1)continue;const x=i%lw,z=Math.floor(i/lw)%ld,y=Math.floor(i/q),go=j=>{if(!seen.has(j)&&g4[j]<10){const a=j%lw-X,b=Math.floor(j/q)-Y,c=Math.floor(j/lw)%ld-Z;if(a*a+b*b+c*c<R*R){seen.set(j,l-1);Q.push(j)}}};if(x)go(i-1);if(x<lw-1)go(i+1);if(z)go(i-lw);if(z<ld-1)go(i+lw);if(y)go(i-q);if(y<lh-1)go(i+q)}
    L.cells=new Int32Array(Q);L.amt=new Uint8Array(Q.length);for(let k=0;k<Q.length;k++){const i=Q[k],a=i%lw-X,b=Math.floor(i/q)-Y,c=Math.floor(i/lw)%ld-Z,d=Math.sqrt(a*a+b*b+c*c)/R,e=Math.max(0,1-d)*Math.max(.1,seen.get(i)/R),p=Math.round(64*Math.pow(e,1.1));L.amt[k]=p;lit[i*3]+=L.c[0]*p>>6;lit[i*3+1]+=L.c[1]*p>>6;lit[i*3+2]+=L.c[2]*p>>6}this.lampBox(L)}
  lampBox(L){const X=L.x>>2,Y=L.y>>2,Z=L.z>>2,R=L.r||12;this.lb(Math.max(0,X-R),Math.max(0,Y-R),Math.max(0,Z-R));this.lb(Math.min(this.lw-1,X+R),Math.min(this.lh-1,Y+R),Math.min(this.ld-1,Z+R))}
  /** Lets light in where the last holes opened a way, and puts out lamps that were broken. */
  relight(){const{lw,lh,ld,g4,sky,Q}=this,q=lw*ld;if(this.opened.length){let n=0;const near=new Set();for(const i of this.opened){if(g4[i]>=10)continue;const x=i%lw,z=Math.floor(i/lw)%ld,y=Math.floor(i/q);let l=0;if(x)l=Math.max(l,sky[i-1]-1);if(x<lw-1)l=Math.max(l,sky[i+1]-1);if(z)l=Math.max(l,sky[i-lw]-1);if(z<ld-1)l=Math.max(l,sky[i+lw]-1);if(y)l=Math.max(l,sky[i-q]-1);if(y<lh-1)l=Math.max(l,sky[i+q]===SKY?SKY:sky[i+q]-1);else l=SKY;this.lb(x,y,z);if(l>sky[i]){sky[i]=l;if(n<Q.length-1)Q[n++]=i}
        for(let k=0;k<this.lamps.length;k++){const L=this.lamps[k];if(!L.off&&Math.abs((L.x>>2)-x)<(L.r||12)&&Math.abs((L.y>>2)-y)<(L.r||12)&&Math.abs((L.z>>2)-z)<(L.r||12))near.add(L)}}
      this.opened.length=0;this.seep(n);let c=0;for(const L of near){if(c++<4)this.shine(L);else this.late=(this.late||new Set()).add(L)}}
    else if(this.late&&this.late.size){const L=this.late.values().next().value;this.late.delete(L);this.shine(L)}
    if(this.lampHit.size){const gone=[];for(const L of this.lamps)if(!L.off&&L.m&&this.get(L.sx,L.sy,L.sz)!==L.m){L.off=true;this.shine(L,false);gone.push(L)}this.lampHit.clear();return gone}return null}
  /** The light as the picture wants it, for one box of cells. */
  lightBytes(b){const[x0,y0,z0,x1,y1,z1]=b,{lw,ld,sky,lit,g4}=this,q=lw*ld,nx=x1-x0+1,ny=y1-y0+1,nz=z1-z0+1,o=new Uint8Array(nx*ny*nz*4);let k=0;for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++,k+=4){const i=x+z*lw+y*q;let s=sky[i],r=lit[i*3],g=lit[i*3+1],c=lit[i*3+2];
      if(g4[i]>=10){/* inside a wall: the mean of what is round it, so that no dark rim shows */let n=0;s=r=g=c=0;const w=j=>{if(g4[j]<10){s+=sky[j];r+=lit[j*3];g+=lit[j*3+1];c+=lit[j*3+2];n++}};if(x)w(i-1);if(x<lw-1)w(i+1);if(z)w(i-lw);if(z<ld-1)w(i+lw);if(y)w(i-q);if(y<this.lh-1)w(i+q);if(n){s/=n;r/=n;g/=n;c/=n}}
      o[k]=r>255?255:r;o[k+1]=g>255?255:g;o[k+2]=c>255?255:c;const e=s/SKY;o[k+3]=255*e*e*(1.6-.6*e)}return o}
}
const LBUF=new Uint8Array(4096),SBUF=new Int16Array(4096*2),LAY=new Float64Array(1024*9),EMPTY={n:0,anch:[0],size:[0],lab:null,adj:[]},DIRS6=[[0,1,0],[1,0,0],[-1,0,0],[0,0,1],[0,0,-1],[0,-1,0]],LOADK=60;
/** How far a blow reaches into each hardness: pow(2.4, 1.6, .8, 0, 0, 0). */
const reach=(a,b=0,c=0,d=0,e=0,f=0)=>[0,a,b,c,d,e,f,0,0,0];
if(typeof module!=='undefined')module.exports=0;
