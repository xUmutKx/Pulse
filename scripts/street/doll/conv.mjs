import fs from 'fs'; import {createRequire} from 'module'; import {man,part,src,morph} from './dec.mjs';
const S=process.argv[3]; const {MeshoptSimplifier:M}=await import(S+'/node/node_modules/meshoptimizer/index.js').catch(async()=>await import(S+'/node/node_modules/meshoptimizer/meshopt_simplifier.module.js')); await M.ready;
const N=src.length/3, SC=.104, Y0=-8.3;
// ---- which bone a point of the bare body hangs on: 0 none, 1/2 legs, 3/4 arms, and how much
const ss=(a,b,x)=>{const t=Math.max(0,Math.min(1,(x-a)/(b-a)));return t*t*(3-2*t)};
let arm=new Float32Array(N), leg=new Float32Array(N);
for(let v=0;v<N;v++){const x=Math.abs(src[v*3]),y=src[v*3+1];
  let a=0; if(y<3.35){ const g=y>2.6?1.30:y>1.7?1.40:y>.9?1.66:y>0?1.9:y>-1.5?1.95:9; a=x>g?1:0 } else a=ss(1.12+Math.max(0,(y-4.2))*.1,1.80,x+.10*(3.8-y)); if(y>5.2)a=0; if(y<-1.6)a=0; arm[v]=a;
  leg[v]=a>0&&y<3?0:ss(.55,-.95,y)*(y>-1.35?ss(-.02,.30,x):1); }
const B=part('body'),H=part('head'); const nb=Array.from({length:N},()=>new Set()); for(const q of [B,H])for(let i=0;i<q.t.length;i+=3){const a=[0,1,2].map(j=>q.i[q.t[i+j]*4]);for(const x of a)for(const y of a)if(x!=y)nb[x].add(y)}
for(let it=0;it<7;it++)for(const q of [arm,leg]){const o=q.slice();for(let v=0;v<N;v++){if(!nb[v].size)continue;let s=0;for(const u of nb[v])s+=o[u];q[v]=o[v]*.5+s/nb[v].size*.5}}
// ---- every garment's levels
const CAP={H:[20000,3400,620,160],body:[10000,2300,700,170],head:[7318,1700,440,100],d:[5200,1100,330,90]}; const small=/^(k_|a_buckle|s_boot_m|s_boot_b|s_lace|u_button|u_cord|h_|g_edge|l_band|a_belt|a_pocket|u_pocket|H_twin_t|H_pony_t|lash)/;
const KEEP=Object.keys(man.parts).filter(k=>k!='lash'); const out=[]; let rep=[];
for(const k of KEEP.concat('lash')){ const q=part(k), nv=q.p.length/3; const at=new Float32Array(nv*5); for(let v=0;v<nv;v++){for(let j=0;j<3;j++)at[v*5+j]=q.n[v*3+j];at[v*5+3]=q.u[v*2];at[v*5+4]=q.u[v*2+1]}
  const hair=k.startsWith('H_')&&q.tg; const c=hair?CAP.H:CAP[k]||(small.test(k)?[Math.min(q.t.length/3,2600),Math.max(60,q.t.length/3*.2|0),Math.max(0,q.t.length/3*.04|0),0]:CAP.d); const uvw=k=='head'||k=='body'?1.2:hair?.25:.02;
  const lv=[]; let cur=q.t; for(let l=0;l<4;l++){ const goal=Math.floor(c[l])*3; if(goal<=0){lv.push(new Uint32Array(0));continue} if(cur.length>goal){ const fl=(k=='body'||k=='head')&&l<3?['LockBorder']:[]; let [r]=M.simplifyWithAttributes(cur,q.p,3,at,5,[.35,.35,.35,uvw,uvw],null,goal,l<2?.05:.5,fl); if(r.length>goal*1.35&&(l>1||hair)){ [r]=M.simplifySloppy?M.simplifySloppy(cur,q.p,3,null,goal,1):[r] } cur=r } lv.push(cur) }
  // only corners that are used
  const map=new Int32Array(nv).fill(-1); let n=0; const order=[]; for(const l of [3,2,1,0])for(const x of lv[l])if(map[x]<0){map[x]=n++;order.push(x)}
  out.push({k,q,order,lv:lv.map(l=>Uint16Array.from(l,x=>map[x]))}); rep.push(k+' '+nv+'>'+n+' '+lv.map(l=>l.length/3).join('/')) }
console.log(rep.join('\n'));
// ---- writing: all numbers of a kind together, each as the step from the one before, low bytes and high bytes apart, so that it packs well
const bufs=[]; const w8=x=>bufs.push(Buffer.from(x)); const u16=x=>w8([x&255,x>>8&255]); const u32=x=>w8([x&255,x>>8&255,x>>16&255,x>>>24]); const str=s=>{w8([s.length]);bufs.push(Buffer.from(s,'latin1'))};
const pack=(a,comp)=>{const n=a.length/comp;const lo=Buffer.alloc(a.length),hi=Buffer.alloc(a.length);let p=0;for(let c=0;c<comp;c++){let last=0;for(let i=0;i<n;i++){const v=a[i*comp+c]&65535;let d=(v-last)&65535;if(d>32767)d-=65536;last=v;const z=((d<<1)^(d>>31))&65535;lo[p]=z&255;hi[p++]=z>>8}}bufs.push(lo,hi)};
const toG=(x,y,z)=>[-x*SC,z*SC,(y-Y0)*SC];
w8([68,49]); u16(N); const G=new Int16Array(N*3); for(let v=0;v<N;v++){const g=toG(src[v*3],src[v*3+1],src[v*3+2]);for(let j=0;j<3;j++)G[v*3+j]=Math.round(g[j]*16000)} pack(G,3); u16(man.foot[0]); for(const e of [man.src.eyL,man.src.eyR]){u16(e[0]);u16(e[1])}
const mk=Object.keys(man.morphs); w8([mk.length]); for(const k of mk){str(k);const m=morph(k);const o=new Int16Array(N*3);let mx=0;for(let v=0;v<N;v++){const d=[-m[v*3]*SC,m[v*3+2]*SC,m[v*3+1]*SC];for(let j=0;j<3;j++){o[v*3+j]=Math.round(d[j]*16000);mx=Math.max(mx,Math.abs(o[v*3+j]))}}pack(o,3)}
w8([man.cov.length]); man.cov.forEach(str);
w8([out.length]); for(const {k,q,order,lv} of out){ const n=order.length,hair=k.startsWith('H_')&&q.tg,f=k=='head'||k=='body'; str(k); u16(n); w8([(hair?1:0)|(f?2:0)|(q.bits?4:0)|(k=='head'?8:0)]);
  const P=new Int16Array(n*3),I=new Uint16Array(n*4),U=new Uint16Array(n*2),W=new Uint8Array(n*4),R=new Int8Array(n*3),L=new Uint8Array(n*2),T=new Int8Array(n*3),A=new Uint8Array(n*2);
  const skirt=/^a_(tier|pleat|flare|gown)/.test(k);
  // cloth is measured the same along and across, so that a print is not drawn out
  let us=1; if(!f&&!hair){ let sw=0,su=0; for(let i=0;i<q.t.length;i+=3)for(const [a,b] of [[0,1],[1,2],[2,0]]){const x=q.t[i+a],y=q.t[i+b];const d=Math.hypot(q.p[x*3]-q.p[y*3],q.p[x*3+1]-q.p[y*3+1],q.p[x*3+2]-q.p[y*3+2]);const dy=Math.abs(q.p[x*3+1]-q.p[y*3+1]);const du=Math.abs(q.u[x*2]-q.u[y*2]);if(d>.004&&dy<.2*d&&du/d<9){sw+=d;su+=du}} if(sw>0&&su>0)us=Math.min(1.6,Math.max(.2,sw/su)); }
  order.forEach((v,i)=>{const g=toG(q.p[v*3],q.p[v*3+1],q.p[v*3+2]);for(let j=0;j<3;j++)P[i*3+j]=Math.round(g[j]*16000);R[i*3]=Math.round(-q.n[v*3]*127);R[i*3+1]=Math.round(q.n[v*3+2]*127);R[i*3+2]=Math.round(q.n[v*3+1]*127);
    let a=0,l=0,sx=0;for(let j=0;j<4;j++){I[i*4+j]=q.i[v*4+j];W[i*4+j]=q.w[v*4+j];const u=q.i[v*4+j];const ww=q.w[v*4+j]/255;a+=arm[u]*ww;l+=leg[u]*ww;sx+=src[u*3]*ww}
    const px=q.p[v*3],py=q.p[v*3+1]; if(/^(H_|h_|head|k_ear|k_choker|k_neck|u_hood$|lash)/.test(k)){a=0;l=0} if(/^k_(corset|strap|metal)/.test(k)){a=0;l*=.5} if(k=='k_spine'){a=0;l=ss(.6,-1.4,py)*.85} if(skirt){a=0;l=ss(.9,-1.3,py)*.92} if(/^u_|^o_|^b_top/.test(k)&&a<.02)a=0;
    // the game's left is the page's right
    let part=0,wt=0; if(a>=l){part=(px>0?3:4);wt=a}else{part=((skirt||k=='k_spine'?px:sx)>0?1:2);wt=l} if(wt<.012){part=0;wt=0} L[i*2]=part;L[i*2+1]=Math.round(wt*255);
    U[i*2]=f?Math.round(Math.max(0,Math.min(1,q.u[v*2]))*65535):Math.round(q.u[v*2]*(hair?60000:500*us))&65535;U[i*2+1]=f?Math.round(Math.max(0,Math.min(1,q.u[v*2+1]))*65535):Math.round(q.u[v*2+1]*(hair?60000:500))&65535;
    if(hair){T[i*3]=Math.round(-q.tg[v*3]*127);T[i*3+1]=Math.round(q.tg[v*3+2]*127);T[i*3+2]=Math.round(q.tg[v*3+1]*127);A[i*2]=Math.min(255,Math.round(q.a[v*2]*255));A[i*2+1]=Math.min(255,Math.round(q.a[v*2+1]*255))}});
  pack(P,3);bufs.push(Buffer.from(R.buffer));pack(U,2);pack(I,4);bufs.push(Buffer.from(W.buffer),Buffer.from(L.buffer)); if(hair)bufs.push(Buffer.from(T.buffer),Buffer.from(A.buffer)); if(q.bits)for(const v of order)u32(q.bits[v]);
  for(const l of lv){u16(l.length/3);pack(Uint16Array.from(l),1)} }
const o=Buffer.concat(bufs); fs.writeFileSync(process.argv[4],o); const z=await import('zlib'); console.log(o.length,z.deflateRawSync(o,{level:9}).length);
