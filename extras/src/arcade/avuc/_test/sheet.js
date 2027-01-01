require('./load.js');const {PNG}=require('pngjs'),fs=require('fs');
load(['core','data','world','life','realm','acts','art'],`drawAll();globalThis.__S=SHEET;globalThis.__n=[ay,ah];globalThis.__p=PAT;globalThis.SP_=SP`);
const s=2,hh=Math.min(1024,__n[0]+__n[1]+2);console.log(__n);const bg=[70,110,80];
const o=new PNG({width:1024*s,height:hh*s});for(let y=0;y<hh*s;y++)for(let x=0;x<1024*s;x++){const i=((y/s|0)*1024+(x/s|0))*4,j=(y*1024*s+x)*4,a=__S[i+3];let c=a?[__S[i],__S[i+1],__S[i+2]]:bg;if(a===204)c=[c[0]*.9,c[1]*.4,c[2]*.35];if(a===150)c=[c[0]*1.4,c[1]*1.15,c[2]*.95].map(v=>Math.min(255,v));o.data[j]=c[0];o.data[j+1]=c[1];o.data[j+2]=c[2];o.data[j+3]=255}
fs.writeFileSync('sheet.png',PNG.sync.write(o));
