/* contact sheets of the figures: node sheet.js mon1.js,mon2.js out.png [from] [n] [scale] */
const fs=require('fs'),path=require('path'),zlib=require('zlib'),vm=require('vm');const dir=path.join(__dirname,'..');
const files=process.argv[2].split(','),out=process.argv[3],from=+(process.argv[4]||0),n=+(process.argv[5]||200),S=+(process.argv[6]||3),what=process.argv[7]||'MON';
let src=fs.readFileSync(dir+'/px.js','utf8');for(const f of files)src+='\n'+fs.readFileSync(dir+'/'+f,'utf8');
const list=vm.runInNewContext(src.replace(/'use strict';/g,'')+`\n;Object.values(${what})`,{console,globalThis:{}});
function png(w,h,rgb){const t=[];for(let i=0;i<256;i++){let c=i;for(let k=0;k<8;k++)c=c&1?0xedb88320^c>>>1:c>>>1;t[i]=c>>>0}const crc=b=>{let c=~0;for(const x of b)c=t[(c^x)&255]^c>>>8;return~c>>>0},ch=(n,d)=>{const b=Buffer.concat([Buffer.from(n),d]),o=Buffer.alloc(d.length+12);o.writeUInt32BE(d.length);b.copy(o,4);o.writeUInt32BE(crc(b),d.length+8);return o};const H=Buffer.alloc(13);H.writeUInt32BE(w);H.writeUInt32BE(h,4);H[8]=8;H[9]=2;const raw=Buffer.alloc((w*3+1)*h);for(let y=0;y<h;y++)rgb.copy(raw,y*(w*3+1)+1,y*w*3,(y+1)*w*3);return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),ch('IHDR',H),ch('IDAT',zlib.deflateSync(raw)),ch('IEND',Buffer.alloc(0))])}
const W=1500;let x=4,y=4,rh=0;const pl=[];for(const m of list.slice(from,from+n)){const fr=m.n?Math.min(m.n,3):m.big?2:3,w=(m.w+2)*S*fr+8,h=(m.h+2)*S+6;if(x+w>W){x=4;y+=rh;rh=0}pl.push([m,x,y,fr]);x+=w;rh=Math.max(rh,h)}
const H=y+rh+4,buf=Buffer.alloc(W*H*3);for(let i=0;i<W*H;i++){buf[i*3]=86;buf[i*3+1]=112;buf[i*3+2]=78}
const PxC=vm.runInNewContext(src.replace(/'use strict';/g,'')+'\n;Px',{globalThis:{}});
for(const[m,X,Y,fr]of pl)for(let f=0;f<fr;f++){const p=vm.runInNewContext.call?new PxC(m.w,m.h):0;m.draw(p,f);if(!m.noline)p.line();for(let j=0;j<m.h;j++)for(let i=0;i<m.w;i++){const c=p.c[j*m.w+i];if(c<0)continue;for(let a=0;a<S;a++)for(let b=0;b<S;b++){const q=((Y+j*S+a)*W+X+(i+f*(m.w+2))*S+b)*3;buf[q]=c>>16&255;buf[q+1]=c>>8&255;buf[q+2]=c&255}}}
fs.writeFileSync(out,png(W,H,buf));console.log(list.length,'figures',W,H);
