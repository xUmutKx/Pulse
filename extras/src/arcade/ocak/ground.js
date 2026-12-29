'use strict';
/* The Last Hearth: the ground of a map, 512 by 512 dots that repeat. It asks maps.js what lies where. */
const DITH=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5];
function paintGround(m,W=512,H=512,ox=0,oy=0){const N=512,out=new Uint8Array(W*H*4),[k,a,b,c]=m.gr,T=m.ter?TER[m.ter]:null,s=MAPL.indexOf(m.id)*7+40;
  const flat=k==='pave'||k==='marble'||k==='mosaic'||k==='carpet';
  for(let Y=0;Y<H;Y++)for(let Q=0;Q<W;Q++){const y=(Y+oy)%N,x=(Q+ox)%N;const d=(DITH[(y&3)*4+(x&3)]+.5)/16-.5,n1=vnoise(x,y,6,s),n2=vnoise(x,y,22,s+1),n3=vnoise(x,y,72,s+2),h=hsh(x,y,s);let col;const t=T?T(x,y):0;
    if(flat){let w,hh,off;if(k==='pave'){w=24;hh=16;off=((y/hh|0)&1)*12}else if(k==='marble'){w=32;hh=32;off=0}else if(k==='mosaic'){w=16;hh=16;off=0}else{w=32;hh=16;off=((y/hh|0)&1)*16}const X=(x+off)%N,tx=X/w|0,ty=y/hh|0,u=X%w,v=y%hh,q=hsh(tx,ty,s+3);let l=0;if(u===0||v===0)l=-2;else if(u===1||v===1)l=1;else if(u===w-1||v===hh-1)l=-1;col=tone(q<.5?a:q<.86?mixc(a,b,.5):b,0);if(k==='marble'&&(tx+ty)%2)col=mixc(a,b,.55);if(n2+n3*.5+d*.2>1.02&&l!==-2)l--;if(k==='marble'&&Math.abs(Math.sin(x*.05+n2*7+y*.03))<.05)l--;if(k==='pave'&&n1+n2*.4+d*.2>.95){col=c;l=h<.1?-1:0}
      if(k==='mosaic'){const e=Math.max(Math.abs(u-8),Math.abs(v-8));if(q<.3&&e<5)col=[0x3a88a8,0xb8604a,0xd8b060][q*10|0];if(n1+n2*.4+d*.15>.98){col=mixc(0x4a7a58,col,.3);l=0}}
      if(k==='carpet'){const px=mod(x-256,512)-256,py=mod(y-256,512)-256,ax=Math.abs(px),ay=Math.abs(py);if(ax<30||ay<30){const e=Math.min(ax,ay);if(e>27)col=0xd8a040;else if(e>24)col=0x5a1a2a;else{const z=Math.min((x+y)%16,16-(x+y)%16)+Math.abs(((x-y)%16+16)%16-8);col=z<4?0xd8a040:c;}l=(x+y*3)%5===0?-1:0}}
      if(h<.03&&l===0)l=1;col=tone(col,l)}
    else{/* wild ground: two kinds that run into each other, with grain */const g=n1*.72+n2*.28+d*.09;let base=g<.5?a:b,l=0;if(Math.abs(g-.5)<.018)l=-1;const e=n3+d*.5;if(e>.9)l++;else if(e<.1)l--;const bare=vnoise(x,y,9,s+4)*.7+n2*.3+d*.07;if(bare>.7){base=c;l=bare<.715?-1:h<.12?1:h>.93?-1:0}
      if(k==='grass'||k==='marsh'){if(h<.05)l=1;else if(h>.965)l=-1;const st=hsh(x>>1,y>>2,s+6);if(base!==c&&st<.05)l=(y&3)<2?1:-1}
      else if(k==='snow'){if(l<-1)l=-1;if(h>.992)l=2;const w=Math.sin((x+y*.4)*.049+n1*9);if(w>.94)l--}else if(k==='salt'){/* plates with raised edges */let m1=9,m2=9;const cx=x/32,cy=y/32;for(let j=-1;j<2;j++)for(let i=-1;i<2;i++){const ix=Math.floor(cx)+i,iy=Math.floor(cy)+j,qx=ix+hsh(mod(ix,16),mod(iy,16),s),qy=iy+hsh(mod(ix,16),mod(iy,16),s+1),dd=hyp(cx-qx,cy-qy);if(dd<m1){m2=m1;m1=dd}else if(dd<m2)m2=dd}l=m2-m1<.05?2:m2-m1<.1?-1:l>0?0:l;if(base===c)base=mixc(b,c,.5)}
      else if(k==='rock'||k==='ash'){if(n3>.86)l-=2;if(h<.02)l=2}
      else if(k==='dirt'){if(h<.03)l=1;else if(h>.97)l=-2}
      col=tone(base,clamp(l,-3,2))}
    if(t){const dn=T(x,y-3)===t,up=T(x,y+2)===t,sd=T(x-2,y)===t&&T(x+2,y)===t;const w=Math.sin(x*.12+n2*9+y*.3);if(t===1){const wc=k==='marble'?0x4ab0c8:k==='mosaic'?0x2f88a4:0x3a7078;col=!dn?tone(wc,-3):!sd||!up?tone(wc,1):tone(wc,w>.9?1:n2+d*.3>.62?0:-1)}
      else if(t===2)col=!dn||!sd||!up?0xffffff:tone(0x90c4e8,(x+y*2+(n1*40|0))%37<2?2:w>.93?1:n2+d*.3>.55?0:-1);
      else col=!dn?0x2a1420:!sd||!up?0x7a2a20:n2+w*.18+d*.2>.62?0xffc040:n2+w*.18+d*.2>.42?0xf07a20:0xc8401c}
    const i=(Y*W+Q)*4;out[i]=col>>16;out[i+1]=col>>8&255;out[i+2]=col&255;out[i+3]=255}
  return out}
