const {chromium}=require('playwright');const fs=require('fs');const K=process.argv[2];(async()=>{const b=await chromium.launch();const p=await b.newPage();const im=[0,1,2,3].map(i=>'data:image/jpeg;base64,'+fs.readFileSync(`${K}/i${i}.jpg`).toString('base64'));const k=fs.readFileSync(K+'/k.js','utf8');
const cut=(a,z)=>{const i=k.indexOf(a);const j=k.indexOf(z,i);return k.slice(i,j)};
const qg=cut('qg=tn(1024,1024',');function mh(')+')';const Vg=cut('Vg=tn(512,512',',Hg=tn(');const dh=cut('dh={duz:null','},Vg=tn(')+'}';
await p.goto('about:blank');const url=await p.evaluate(async([im,qg,Vg,dh,box])=>{const tn=(i,t,e)=>{const n=document.createElement('canvas');n.width=i;n.height=t;e(n.getContext('2d'),i,t);return n};let El=7;const we=()=>(El=El*16807%2147483647)/2147483647,ve=(i,t)=>i+(t-i)*we(),zs=2*Math.PI;
 const mod=new Function('tn','we','ve','zs','const '+qg+','+Vg+','+dh+';return {qg,Vg,dh}')(tn,we,ve,zs);
 const I=await Promise.all(im.map(s=>new Promise(r=>{const e=new Image;e.onload=()=>r(e);e.src=s})));
 return tn(2048,2048,(c)=>{c.fillStyle='#b98d72';c.fillRect(0,0,2048,2048);c.imageSmoothingQuality='high';
  c.drawImage(I[0],0,0,1970,2048,0,0,985,1024); // the body at half size, without the maker's mark at the edge
  c.drawImage(I[0],1300,350,748,1410,1040,0,748,1410);c.fillStyle='#c4967c';c.fillRect(1715,1330,77,88);
  c.fillStyle='#000';c.fillRect(0,1024,1032,1024);c.fillRect(1032,1418,1016,630);c.fillRect(1792,0,256,1418);
  c.drawImage(I[1],0,1030,512,700);c.drawImage(I[2],516,1030,512,700);c.drawImage(I[3],1792,0,256,256);
  c.drawImage(mod.qg,1040,1424,1008,624);
  const til=(k,x,y)=>{c.save();c.beginPath();c.rect(x-4,y-4,264,264);c.clip();for(const a of[-1,0,1])for(const b of[-1,0,1])c.drawImage(k,x+a*256,y+b*256,256,256);c.restore()};
  til(mod.Vg,1792,270); til(mod.dh.kalp('#000','#f00'),1792,540);
  // flowers and camouflage as weights: red the second colour, green leaf or dark, blue white or grey
  const src=mod.dh.cicek.toString().replace('#5d7f52','#0f0').replace('#ffffff','#00f').replace('#f0c24b','#f0f'); const ci=new Function('tn','we','ve','zs','return '+src)(tn,we,ve,zs); til(ci('#000','#f00'),1792,810);
  const s2=mod.dh.kamuflaj.toString().replace('#1d1d1f','#0f0').replace('#8c8a80','#00f'); til(new Function('tn','we','ve','zs','return '+s2)(tn,we,ve,zs)('#000','#f00'),1792,1080);
 }).toDataURL('image/png')},[im,qg,Vg,dh]);fs.writeFileSync('atlas.png',Buffer.from(url.split(',')[1],'base64'));await b.close()})();
