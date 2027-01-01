/* Load Bearing: voxels to skins. Same faces beside each other become one; the dark in the corners is worked out here and travels with the corner.
   A corner is 8 bytes: x y z, side|dark<<4, stuff, 0 0 0. Four corners a face; the order of the triangles is the same for all (Gfx.quads). */
'use strict';
const P34=new Uint8Array(34*34*34),MASK=new Int32Array(1024);let OUTA=new Uint8Array(1<<20),OUTG=new Uint8Array(1<<18);
const SOLID=new Uint8Array(256),CLEAR=new Uint8Array(256);for(let i=1;i<NMAT;i++){CLEAR[i]=FLAG[i]&F_GLASS&&!(FLAG[i]&F_LAND)?1:0;SOLID[i]=CLEAR[i]||FLAG[i]&F_LAMP?0:1}
/** Fills the 34-cube with a piece of a grid and one row round it. */
function pad(v,sx,sy,sz,x0,y0,z0,floor){const P=P34;P.fill(0);let any=0;const A=Math.max(0,1-x0-0),q=sx*sz;
  for(let y=-1;y<33;y++){const Y=y0+y;if(Y<0){if(floor)P.fill(1,0,1156);continue}if(Y>=sy)break;for(let z=-1;z<33;z++){const Z=z0+z;if(Z<0)continue;if(Z>=sz)break;let a=-1,b=33;if(x0+a<0)a=-x0;if(x0+b>sx)b=sx-x0;if(b<=a)continue;const s=x0+a+Z*sx+Y*q,o=(z+1)*34+(y+1)*1156+a+1;for(let k=0,n=b-a;k<n;k++){const m=v[s+k];P[o+k]=m;any|=m}}}
  return any}
/** Gives {a:bytes, na:faces, g:bytes, ng:faces}; a holds the solid faces, g the glass. */
function skin(edge){const P=P34;let na=0,ng=0;
  for(let d=0;d<3;d++){const sd=d===0?1:d===1?1156:34,u=d===0?2:0,w=d===1?2:1,su=u===0?1:34,sw=w===1?1156:34;
    for(let s=0;s<2;s++){const nd=s?-sd:sd,side=d*2+s;
      for(let k=0;k<32;k++){let hit=0,p=0;const b0=1+34+1156+k*sd;
        for(let j=0;j<32;j++){let i=b0+j*sw;for(let c=0;c<32;c++,i+=su,p++){const m=P[i];if(!m){MASK[p]=0;continue}const q=P[i+nd];if(q&&(!CLEAR[q]||CLEAR[m])){MASK[p]=0;continue}hit=1;
          const e=i+nd,a=SOLID[P[e-su]],b=SOLID[P[e+su]],f=SOLID[P[e-sw]],g=SOLID[P[e+sw]];
          if(a|b|f|g||SOLID[P[e-su-sw]]|SOLID[P[e+su-sw]]|SOLID[P[e+su+sw]]|SOLID[P[e-su+sw]]){const A=a&f?0:3-a-f-SOLID[P[e-su-sw]],B=b&f?0:3-b-f-SOLID[P[e+su-sw]],C=b&g?0:3-b-g-SOLID[P[e+su+sw]],D=a&g?0:3-a-g-SOLID[P[e-su+sw]];MASK[p]=m|A<<8|B<<10|C<<12|D<<14}
          else MASK[p]=m|0xff00}}
        if(!hit)continue;
        for(let j=0;j<32;j++)for(let c=0;c<32;){const q=MASK[c+j*32];if(!q){c++;continue}const A=q>>8&3,B=q>>10&3,C=q>>12&3,D=q>>14&3;let n=1,h=1;if(A===B&&C===D)while(c+n<32&&MASK[c+n+j*32]===q)n++;
          if(A===D&&B===C)out:for(;j+h<32;h++){for(let x=0;x<n;x++)if(MASK[c+x+(j+h)*32]!==q)break out}
          for(let y=0;y<h;y++)MASK.fill(0,c+(j+y)*32,c+n+(j+y)*32);
          const m=q&255,gl=CLEAR[m];if(gl){if((ng+1)*32>OUTG.length){const o=new Uint8Array(OUTG.length*2);o.set(OUTG);OUTG=o}}else if((na+1)*32>OUTA.length){const o=new Uint8Array(OUTA.length*2);o.set(OUTA);OUTA=o}
          const O=gl?OUTG:OUTA;let o=gl?ng++*32:na++*32;const N=s?k:k+1,cu=[c,c+n,c+n,c],cw=[j,j,j+h,j+h],ao=[A,B,C,D],fl=(d<2)!==(s===1),turn=A+C<B+D?1:0;
          for(let z=0;z<4;z++){let e=fl?(4-z)&3:z;e=e+turn&3;const U=cu[e],V=cw[e];O[o]=d===0?N:U;O[o+1]=d===1?N:V;O[o+2]=d===2?N:d===0?U:V;O[o+3]=side|ao[e]<<4;O[o+4]=m;O[o+5]=GLOW[m];O[o+6]=O[o+7]=0;o+=8}
          c+=n}}}}
  return{na,ng,a:OUTA,g:OUTG}}
if(typeof module!=='undefined')module.exports=0;
