/* pictures for the eye, from node: no browser needed */
const zlib=require('zlib'),fs=require('fs');
const T=[];for(let n=0;n<256;n++){let c=n;for(let k=0;k<8;k++)c=c&1?0xedb88320^c>>>1:c>>>1;T[n]=c>>>0}
const crc=b=>{let c=~0;for(const x of b)c=T[(c^x)&255]^c>>>8;return~c>>>0};
const chunk=(t,d)=>{const l=Buffer.alloc(4);l.writeUInt32BE(d.length);const b=Buffer.concat([Buffer.from(t),d]),c=Buffer.alloc(4);c.writeUInt32BE(crc(b));return Buffer.concat([l,b,c])};
class Sheet{constructor(w,h,bg=0xffcfe0ea){this.w=w;this.h=h;this.d=new Uint32Array(w*h).fill(bg>>>0)}
 px(x,y,c){if(x<0||y<0||x>=this.w||y>=this.h)return;const a=c>>>24;if(!a)return;const i=y*this.w+x;if(a===255){this.d[i]=c;return}const o=this.d[i],k=a/255,m=s=>((o>>>s&255)*(1-k)+(c>>>s&255)*k)|0;this.d[i]=(255<<24|m(16)<<16|m(8)<<8|m(0))>>>0}
 spr(s,x,y,k=1){for(let j=0;j<s.h;j++)for(let i=0;i<s.w;i++){const c=s.c[j*s.w+i];if(c>>>24)for(let a=0;a<k;a++)for(let b=0;b<k;b++)this.px(x+(i-s.ox)*k+a,y+(j-s.oy)*k+b,c)}}
 save(f){const r=Buffer.alloc((this.w*4+1)*this.h);const b=Buffer.from(this.d.buffer);for(let y=0;y<this.h;y++)b.copy(r,y*(this.w*4+1)+1,y*this.w*4,(y+1)*this.w*4);const h=Buffer.alloc(13);h.writeUInt32BE(this.w);h.writeUInt32BE(this.h,4);h[8]=8;h[9]=6;fs.writeFileSync(f,Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',h),chunk('IDAT',zlib.deflateSync(r)),chunk('IEND',Buffer.alloc(0))]))}}
module.exports={Sheet};
