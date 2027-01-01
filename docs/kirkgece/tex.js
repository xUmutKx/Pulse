'use strict';
/* Every surface of the game, painted here by hand of numbers as the game opens: a stack of small pictures that repeat without a seam, each with its own relief. */
const TEX={arr:null,nrm:null,atl:null,N:256};
const LAYERS=['plain','cloth','leather','metal','planks','stone','brick','bark','skin','fur','grass','dirt','road','snow','sand','rock','tiles','plaster','rust','ice','concrete','lava','cobble','hull','crystal','camo','hay','mud','bone','moss','scale','slate'];
const LY={};LAYERS.forEach((k,i)=>LY[k]=i);
TEX.make=function(tick){const g=GX.gl,N=this.N,NN=N*N,R=rng(77);
  // fields that repeat: smooth noise at a few sizes, and cells
  const lat=(f,s)=>{const r=rng(s),a=new Float32Array(f*f);for(let i=0;i<a.length;i++)a[i]=r();const o=new Float32Array(NN);for(let y=0;y<N;y++){const v=y/N*f,j=v|0,w0=v-j,w=w0*w0*(3-2*w0),j1=(j+1)%f;for(let x=0;x<N;x++){const u=x/N*f,i=u|0,t0=u-i,t=t0*t0*(3-2*t0),i1=(i+1)%f;o[y*N+x]=(a[j*f+i]*(1-t)+a[j*f+i1]*t)*(1-w)+(a[j1*f+i]*(1-t)+a[j1*f+i1]*t)*w}}return o};
  const fbm=(f,s)=>{const o=new Float32Array(NN);let k=.5,t=0;for(let q=0;q<5&&f<=N/2;q++){const a=lat(f,s+q*13);for(let i=0;i<NN;i++)o[i]+=a[i]*k;t+=k;k*=.55;f*=2}for(let i=0;i<NN;i++)o[i]/=t;return o};
  const cells=(n,s)=>{const r=rng(s),p=[];for(let j=0;j<n;j++)for(let i=0;i<n;i++)p.push((i+r())/n,(j+r())/n,r());const d1=new Float32Array(NN),d2=new Float32Array(NN),id=new Float32Array(NN);for(let y=0;y<N;y++)for(let x=0;x<N;x++){const u=x/N,v=y/N,ci=u*n|0,cj=v*n|0;let a=9,b=9,q=0;for(let dj=-1;dj<2;dj++)for(let di=-1;di<2;di++){const i=(ci+di+n)%n,j=(cj+dj+n)%n,o=(j*n+i)*3;let dx=Math.abs(p[o]-u),dy=Math.abs(p[o+1]-v);if(dx>.5)dx=1-dx;if(dy>.5)dy=1-dy;const d=Math.hypot(dx,dy)*n;if(d<a){b=a;a=d;q=p[o+2]}else if(d<b)b=d}const o=y*N+x;d1[o]=a;d2[o]=b;id[o]=q}return{a:d1,b:d2,id}};
  const F=[fbm(4,1),fbm(8,2),fbm(16,3),fbm(32,4)],W=lat(128,9),C=[cells(6,5),cells(12,6),cells(24,7)];
  const at=(A,x,y)=>A[((y|0)&255)*N+((x|0)&255)],S=Math.sin,hash=(a,b)=>{const s=S(a*127.1+b*311.7)*43758.5453;return s-Math.floor(s)};
  // each gives [light, height, warm] : light about 0.5, warm moves red against blue
  const P={
    plain:(x,y,i)=>[.44+.12*F[1][i],F[1][i]*.8+F[3][i]*.2,0],
    cloth:(x,y,i)=>{const a=(x&3)<2^(y&3)<2,f=at(F[0],x*1.0+at(F[0],y,x)*50,y*.45);return[.36+.10*F[1][i]+.10*f+(a?.018:-.012)+W[i]*.04,.15+f*.75+(a?.03:0)+F[2][i]*.2,0]},
    leather:(x,y,i)=>{const c=C[2],e=smooth(.02,.22,c.b[i]-c.a[i]);return[.36+.12*F[1][i]+.08*e,.25+.6*e+F[2][i]*.2,.02]},
    metal:(x,y,i)=>{const s=at(W,x*.13,y*7),sc=at(F[3],x+y*3,y*2)>.66?.12:0;return[.42+.10*F[1][i]+.05*s+sc,.5+.25*F[2][i]+sc,0]},
    planks:(x,y,i)=>{const n=y>>5,f=(y&31)/31,g=S((at(F[1],x*.5+n*53,y*3+n*17)*18+y*.6)),e=smooth(0,.07,Math.min(f,1-f)),j=((x+n*97)&255)<3?0:1;return[(.34+.10*hash(n,3)+.06*g+.06*F[3][i])*(.55+.45*e*j),(.3+.25*g*.5+.45*e)*j,.03]},
    stone:(x,y,i)=>{const r=y>>6,xx=(x+(r&1)*32+r*13)&255,c=xx>>6,fx=(xx&63)/63,fy=(y&63)/63,n=F[2][i]*.10,e=smooth(.0,.10,Math.min(fx,1-fx,fy,1-fy)-n+.03),h=hash(c,r);return[(.30+.16*h+.10*F[1][i]+.07*F[3][i])*(.52+.48*e),e*.75+F[2][i]*.3,.02*(h-.5)]},
    brick:(x,y,i)=>{const r=y>>5,xx=(x+(r&1)*32)&255,c=xx>>6,fx=(xx&63)/63,fy=(y&31)/31,e=smooth(.0,.08,Math.min(fx*.8,(1-fx)*.8,fy*.5,(1-fy)*.5)-F[3][i]*.03),h=hash(c+9,r);return[(.34+.14*h+.10*F[3][i])*(.62+.38*e)+(1-e)*.10,e*.7+F[2][i]*.25,.05*e]},
    bark:(x,y,i)=>{const g=at(F[1],x*2,y*.5),q=Math.abs(S((g*9+x/256*TAU*5)));return[.26+.22*q+.08*F[3][i],q*.8+F[3][i]*.2,.02]},
    skin:(x,y,i)=>{const c=C[1],b=smooth(.55,.72,F[0][i]),v=smooth(.10,.0,Math.abs(F[1][i]-.5)*1.3);return[.42+.10*F[2][i]-.10*b-.07*v+.04*c.id[i],.5+.3*F[2][i]-.25*v+.15*smooth(.5,.1,c.a[i]),.03*b]},
    fur:(x,y,i)=>{const a=at(W,x+at(F[1],x,y)*14,y*.16),b=at(W,x*.5+60,y*.10);return[.30+.16*a+.12*b,.5*a+.5*b,0]},
    grass:(x,y,i)=>{const a=at(W,x+at(F[1],x,y)*20,y*.34),b=at(W,x*.5+at(F[1],y,x)*24,y*.3+31);return[.32+.15*a+.09*b+.12*F[1][i],.45*a+.35*b+.3*F[2][i],.03*F[0][i]-.012]},
    dirt:(x,y,i)=>{const c=C[2],s=c.id[i]>.8?smooth(.42,.2,c.a[i]):0;return[.36+.14*F[1][i]+.08*F[3][i]+.12*s,.35+.3*F[2][i]+.5*s,.02]},
    road:(x,y,i)=>{const c=C[2],d=C[1],s=smooth(.5,.16,c.a[i])*(.4+.6*c.id[i]),b=d.id[i]>.72?smooth(.4,.15,d.a[i]):0;return[.33+.10*F[1][i]+.10*s+.12*b,.25+.3*s+.5*b+.2*F[2][i],.01]},
    snow:(x,y,i)=>[.48+.06*F[1][i]+(W[i]>.93?.10:0),F[1][i]*.8+F[2][i]*.3,-.012],
    sand:(x,y,i)=>{const r=S((y/256*TAU*10+F[0][i]*9));return[.43+.045*r+.06*F[3][i]+.05*F[1][i],.5+.28*r+.15*F[3][i],.01]},
    rock:(x,y,i)=>{const l=S(y/256*TAU*4+F[0][i]*10),c=C[0],e=smooth(.0,.16,c.b[i]-c.a[i]);return[.30+.08*l+.14*F[2][i]+.10*e,.25*l+.35*e+.5*F[1][i],.01]},
    tiles:(x,y,i)=>{const r=y>>5,xx=(x+(r&1)*16)&31,c=((x+(r&1)*16)&255)>>5,fy=(y&31)/31,q=1-Math.pow((xx-15.5)/16,2),h=hash(c,r+5);return[(.28+.16*h+.08*F[3][i])*(.55+.45*q)*(.62+.5*fy),q*.5+fy*.5,.02]},
    plaster:(x,y,i)=>{const k=smooth(.03,.0,Math.abs(F[0][i]-.47))*smooth(.5,.6,F[1][i]),s=smooth(.60,.7,F[1][i]);return[.45+.07*F[2][i]-.18*k-.06*s,.6+.2*F[2][i]-.5*k-.2*s,.01]},
    rust:(x,y,i)=>{const s=smooth(.42,.6,F[1][i]);return[.40+.12*F[3][i]-.12*s,.5+.4*s*F[3][i],.07*s]},
    ice:(x,y,i)=>{const c=C[0],k=smooth(.07,.0,c.b[i]-c.a[i]);return[.44+.10*F[1][i]+.16*k,.6+.2*F[1][i]-.5*k,-.02]},
    concrete:(x,y,i)=>{const e=Math.min(x,255-x,y,255-y)<2?0:1,k=smooth(.02,.0,Math.abs(F[0][i]-.52));return[(.42+.10*F[1][i]+.05*W[i]-.12*k)*(.7+.3*e),(.55+.2*F[2][i]-.4*k)*e,0]},
    lava:(x,y,i)=>{const c=C[0],k=smooth(.16,.0,c.b[i]-c.a[i]);return[.24+.14*F[2][i]+.5*k,.7-.7*k+.2*F[2][i],.16*k]},
    cobble:(x,y,i)=>{const c=C[1],e=smooth(.0,.30,c.b[i]-c.a[i]);return[(.28+.18*c.id[i]+.08*F[3][i])*(.5+.5*e),e*.8+F[3][i]*.15,.01]},
    hull:(x,y,i)=>{const fx=x&127,fy=y&127,e=Math.min(fx,127-fx,fy,127-fy),b=Math.hypot((x&31)-16,Math.min(fy,127-fy)-7)<3||Math.hypot((y&31)-16,Math.min(fx,127-fx)-7)<3;return[(.40+.08*F[1][i]+.05*at(W,x*.2,y*5))*(e<2?.55:1)+(b?.08:0),e<2?0:.5+(b?.4:0)+.1*F[2][i],0]},
    crystal:(x,y,i)=>{const c=C[0];return[.30+.34*c.id[i]+.06*F[2][i],c.id[i]*.8+c.a[i]*.3,0]},
    camo:(x,y,i)=>{const a=F[0][i]>.52,b=at(F[0],x+90,y+40)>.56;return[(a?.34:b?.54:.44)+.05*((x^y)&1)+.05*F[2][i],.5+W[i]*.2,a?.01:0]},
    hay:(x,y,i)=>{const a=at(W,x*.2+at(F[1],x,y)*9,y),b=at(W,x*.12+40,y*.8+at(F[1],y,x)*12);return[.32+.20*a+.14*b,.5*a+.5*b,.03]},
    mud:(x,y,i)=>[.34+.14*F[0][i]+.07*F[2][i],F[0][i]*.7+F[2][i]*.3,.015],
    bone:(x,y,i)=>{const k=smooth(.03,.0,Math.abs(F[1][i]-.5));return[.44+.10*F[2][i]-.14*k,.6+.2*F[2][i]-.4*k,.015]},
    moss:(x,y,i)=>{const c=C[2];return[.30+.18*(1-c.a[i])+.10*F[1][i],.8-.7*c.a[i]+.2*F[2][i],0]},
    scale:(x,y,i)=>{const r=y>>4,xx=((x+(r&1)*8)&15)-7.5,yy=(y&15),d=Math.hypot(xx/8,(yy-2)/14);return[.30+.20*smooth(1,.2,d)+.06*F[1][i],smooth(1.05,.3,d),0]},
    slate:(x,y,i)=>{const r=y>>5,xx=(x+(r*37&255))&255,w=xx%43,e=Math.min(w,42-w,y&31)<2?0:1;return[(.34+.14*hash((xx/43)|0,r)+.06*F[3][i])*(.6+.4*e),(.3+.5*((y&31)/31))*e+F[3][i]*.1,-.01]}};
  const L=LAYERS.length,mk=()=>{const t=g.createTexture();g.bindTexture(g.TEXTURE_2D_ARRAY,t);g.texStorage3D(g.TEXTURE_2D_ARRAY,9,g.RGBA8,N,N,L);g.texParameteri(g.TEXTURE_2D_ARRAY,g.TEXTURE_MIN_FILTER,g.LINEAR_MIPMAP_LINEAR);g.texParameteri(g.TEXTURE_2D_ARRAY,g.TEXTURE_MAG_FILTER,g.LINEAR);return t};
  g.activeTexture(g.TEXTURE0);this.arr=mk();g.activeTexture(g.TEXTURE1);this.nrm=mk();const af=g.getExtension('EXT_texture_filter_anisotropic');if(af)for(const[k,t]of[[0,this.arr],[1,this.nrm]]){g.activeTexture(g.TEXTURE0+k);g.bindTexture(g.TEXTURE_2D_ARRAY,t);g.texParameterf(g.TEXTURE_2D_ARRAY,af.TEXTURE_MAX_ANISOTROPY_EXT,Math.min(4,g.getParameter(af.MAX_TEXTURE_MAX_ANISOTROPY_EXT)))}
  const px=new Uint8Array(NN*4),nm=new Uint8Array(NN*4),H=new Float32Array(NN);
  const one=l=>{const f=P[LAYERS[l]];for(let y=0,i=0;y<N;y++)for(let x=0;x<N;x++,i++){const[a,h,w]=f(x,y,i);H[i]=h;px[i*4]=clamp((a+w)*255,0,255);px[i*4+1]=clamp(a*255,0,255);px[i*4+2]=clamp((a-w)*255,0,255);px[i*4+3]=clamp(h*255,0,255)}for(let y=0,i=0;y<N;y++)for(let x=0;x<N;x++,i++){const dx=H[y*N+((x+255)&255)]-H[y*N+((x+1)&255)],dy=H[((y+255)&255)*N+x]-H[((y+1)&255)*N+x];nm[i*4]=clamp(127.5+dx*190,0,255);nm[i*4+1]=clamp(127.5+dy*190,0,255);nm[i*4+2]=255;nm[i*4+3]=255}
    g.activeTexture(g.TEXTURE0);g.bindTexture(g.TEXTURE_2D_ARRAY,this.arr);g.texSubImage3D(g.TEXTURE_2D_ARRAY,0,0,0,l,N,N,1,g.RGBA,g.UNSIGNED_BYTE,px);g.activeTexture(g.TEXTURE1);g.bindTexture(g.TEXTURE_2D_ARRAY,this.nrm);g.texSubImage3D(g.TEXTURE_2D_ARRAY,0,0,0,l,N,N,1,g.RGBA,g.UNSIGNED_BYTE,nm)};
  this.atlas(F,W);
  return(async()=>{let t=performance.now();for(let l=0;l<L;l++){one(l);if(performance.now()-t>24){tick&&tick((l+1)/L);await new Promise(r=>setTimeout(r));t=performance.now()}}g.activeTexture(g.TEXTURE0);g.bindTexture(g.TEXTURE_2D_ARRAY,this.arr);g.generateMipmap(g.TEXTURE_2D_ARRAY);g.activeTexture(g.TEXTURE1);g.bindTexture(g.TEXTURE_2D_ARRAY,this.nrm);g.generateMipmap(g.TEXTURE_2D_ARRAY)})()};
/* what flies through the air, sixteen pictures of 64: 0 soft glow 1 smoke 2 spark 3 ring 4 shard 5 flame 6 drop 7 star 8 leaf 9 snow 10 coin 11 scorch 12 splat 13 muzzle 14 cross 15 rune */
const PT={glow:0,smoke:1,spark:2,ring:3,shard:4,flame:5,drop:6,star:7,leaf:8,snow:9,coin:10,scorch:11,splat:12,muzzle:13,cross:14,rune:15};
TEX.atlas=function(F,W){const g=GX.gl,S=64,A=S*4,a=new Uint8Array(A*A*4),N=this.N,n=(k,x,y)=>F[k][((y*3.1+17|0)&255)*N+((x*3.1+5|0)&255)];
  const f=[(r)=>[1,Math.pow(Math.max(0,1-r),2.2)],
    (r,x,y,t)=>{const k=n(1,x,y),m=Math.max(0,1-r*(1.05+.5*(n(0,y,x)-.5)));return[.62+.5*k-(y/64)*.22,smooth(.05,.55,m*(.55+k*.9))]},
    (r,x,y)=>[1,Math.pow(Math.max(0,1-Math.abs(x/32-1)*6),1.2)*Math.pow(Math.max(0,1-Math.abs(y/32-1)),1)],
    (r)=>[1,smooth(.14,.0,Math.abs(r-.82))],
    (r,x,y)=>{const u=x/32-1,v=y/32-1;return[u*.3+v*.25+.75,(u+v*.4>-.45&&u-v*.9<.5&&v<.55&&v*.8-u<.62&&v>-.6)?1:0]},
    (r,x,y)=>{const u=x/32-1,v=1-y/64,w=.72*Math.sqrt(v)*(1-v*.55)*1.35,k=n(1,x,y*.7),e=1-Math.abs(u+(k-.5)*.5*(1-v))/Math.max(w,.05);return[.7+.5*e,smooth(0,.5,e*(.6+k))*smooth(0,.10,v)*smooth(1,.8,v)]},
    (r,x,y)=>{const u=x/32-1,v=y/32-1,d=Math.hypot(u*1.3,v+.2*(1-Math.abs(u)));return[1-d*.5+(u<-.1&&v<-.1?.4:0),smooth(.62,.5,d)]},
    (r,x,y)=>{const u=Math.abs(x/32-1),v=Math.abs(y/32-1);return[1,clamp(Math.pow(Math.max(0,1-u),5)*Math.max(0,1-v*9)+Math.pow(Math.max(0,1-v),5)*Math.max(0,1-u*9)+Math.pow(Math.max(0,1-r),4),0,1)]},
    (r,x,y)=>{const u=x/32-1,v=y/32-1,w=.42*(1-v*v);return[.7+.4*(Math.abs(u)<.05?-.5:u),Math.abs(u)<w?1:0]},
    (r,x,y,t)=>{const k=Math.abs(Math.cos(t*3));return[1,clamp(smooth(.9,.2,r)*(Math.pow(k,14)*1.2+smooth(.3,.05,r)),0,1)]},
    (r,x,y)=>[r<.62?.86+.3*(1-(x+y)/64):r<.70?.55:1.0,smooth(.9,.84,r)],
    (r,x,y,t)=>{const k=n(1,x,y);return[.3+.2*k,smooth(.95,.25,r+(k-.5)*.7+.12*Math.sin(t*9))*.85]},
    (r,x,y,t)=>{const k=.55+.24*Math.sin(t*3+1)+.16*Math.sin(t*7+2)+.1*Math.sin(t*11);return[.8+.3*n(2,x,y),smooth(.04,-.03,r-k)]},
    (r,x,y,t)=>[1,clamp(Math.pow(Math.max(0,1-r),1.2)*(.35+Math.pow(Math.abs(Math.cos(t*2.5)),6)*1.4),0,1)],
    (r,x,y)=>{const u=Math.abs(x/32-1),v=Math.abs(y/32-1);return[1,(u<.22&&v<.72)||(v<.22&&u<.72)?1:0]},
    (r,x,y,t)=>[1,clamp(smooth(.05,.01,Math.abs(r-.9))+smooth(.04,.01,Math.abs(r-.7))+(r<.9&&r>.7?smooth(.12,.05,Math.abs(Math.sin(t*6))*.3):0)+smooth(.05,.01,Math.abs(r*Math.cos(wrapA(((t+PI)%(TAU/5))-TAU/10))-.33)),0,1)]];
  for(let k=0;k<16;k++)for(let y=0;y<S;y++)for(let x=0;x<S;x++){const u=(x+.5)/32-1,v=(y+.5)/32-1,[c,al]=f[k](Math.hypot(u,v),x+.5,y+.5,Math.atan2(v,u)),o=(((k>>2)*S+(S-1-y))*A+(k&3)*S+x)*4,q=clamp(c*255,0,255);a[o]=a[o+1]=a[o+2]=q;a[o+3]=x<1||y<1||x>62||y>62?0:clamp(al*255,0,255)}
  this.atl=g.createTexture();g.activeTexture(g.TEXTURE7);g.bindTexture(g.TEXTURE_2D,this.atl);g.texStorage2D(g.TEXTURE_2D,6,g.RGBA8,A,A);g.texSubImage2D(g.TEXTURE_2D,0,0,0,A,A,g.RGBA,g.UNSIGNED_BYTE,a);g.generateMipmap(g.TEXTURE_2D);GX.par(g.TEXTURE_2D,g.LINEAR,g.CLAMP_TO_EDGE,g.LINEAR_MIPMAP_LINEAR)};
