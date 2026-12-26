import fs from 'fs';
const K=process.argv[2];
export const man=JSON.parse(fs.readFileSync(K+'/man.json','utf8')); const raw=fs.readFileSync(K+'/bin'); const ab=raw.buffer.slice(raw.byteOffset,raw.byteOffset+raw.length); const wl=new Uint8Array(ab);
export const On=([i,t,e],n=1)=>{const s=n?new Int16Array(t):new Uint16Array(t),r=t/e;for(let a=0;a<e;a++){let o=0;for(let l=0;l<r;l++){const c=a*r+l,h=wl[i+c]|wl[i+t+c]<<8,u=h&1?~(h>>1)&32767|32768:h>>1;o=(o+u)&65535;s[l*e+a]=o}}return s};
export const Ti=(i,t)=>Float32Array.from(i,x=>x/t);
export function part(k){const t=man.parts[k];const f=k=='head'||k=='body';return{k,p:Ti(On(t.p),1500),n:Ti(On(t.n),k.startsWith('H_')?100:700),u:f?new Float32Array(ab.slice(t.u[0],t.u[0]+t.u[1]*4)):Ti(On(t.u),500),h:new Uint8Array(ab,t.h[0],t.h[1]),t:Uint32Array.from(On(t.t,0)),i:On(t.i,0),w:new Uint8Array(ab,t.w[0],t.w[1]),tg:t.tg?Ti(On(t.tg),100):null,a:t.a?Ti(new Uint8Array(ab,t.a[0],t.a[1]),63):null,bits:t.b?new Uint32Array(ab.slice(t.b[0],t.b[0]+t.b[1]*4)):null,e:['e0','e1','e2'].map(c=>t[c]?Ti(On(t[c]),5e3):null)}}
export const src=Ti(On(man.src.p),1500); export const morph=k=>Ti(On(man.morphs[k]),2500);
