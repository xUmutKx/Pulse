const P=require('./run.js');(async()=>{const p=P(390,844,1,'en'),G=p.G;await p.start();G.keep.o.role=1;G.begin();G.go('play');p.step(.2);G.S.p.forEach(q=>{if(q.i)q.b.idle=1e9});
const s=Math.min(390-28,844-118,430),x0=(390-s)/2,y0=(844-s)/2+14,at=(x,y)=>({clientX:x0+x/300*s,clientY:y0+y/300*s});const drag=(a,b,c,d,n=8)=>{p.ev('pointerdown',at(a,b));p.step(.04);for(let i=1;i<=n;i++){p.ev('pointermove',at(a+(c-a)*i/n,b+(d-b)*i/n));p.step(.02)}p.ev('pointerup',at(c,d));p.step(.04)};
const run=(k,i,f)=>{G.openJob(i);p.step(.05);f();p.step(1.2);console.log(k,G.job?'NOT done':'done')};
run('dust',1,()=>{for(let r=0;r<3;r++)for(let y=50;y<250;y+=16)drag(25,y,275,y,24)});
run('hang',3,()=>{p.ev('pointerdown',at(150,150));let x=150;for(let i=0;i<400&&G.job&&!G.job.end;i++){/* read the bubble through the draw */const j=G.job.j;let a;const c={save(){},restore(){},rotate(v){a=v}};const px=new Proxy(c,{get:(t,k)=>k in t?t[k]:(k==='createLinearGradient'||k==='createRadialGradient')?()=>({addColorStop(){}}):()=>{},set:()=>true});j.draw(px);x+=Math.sign(a)*Math.min(4,Math.abs(a)/.0035);if(Math.abs(a)>.02)p.ev('pointermove',at(x,150));p.step(.05)}p.ev('pointerup',at(x,150))});
run('wind',10,()=>{p.ev('pointerdown',at(230,150));for(let a=0;a<27;a+=.2){p.ev('pointermove',at(150+80*Math.cos(a),150+80*Math.sin(a)));p.step(.01,.01)}p.ev('pointerup',at(230,150))});
run('mend',0,()=>{const mid=[[0,1.1],[1.1,2.5],[2.5,3.7],[3.7,5.1],[5.1,Math.PI*2]].map(([a,b])=>[150+52*Math.cos((a+b)/2),150+52*Math.sin((a+b)/2)]);[[42,52],[256,58],[46,250],[252,246],[150,276]].forEach((q,i)=>drag(q[0],q[1],mid[i][0],mid[i][1]))});
run('coins',5,()=>{for(let r=0;r<3;r++)for(let t=0;t<3;t++){for(let i=0;i<9;i++)drag(50+(i%5)*50+(i>4?25:0),52+(i/5|0)*54,55+t*96,230);for(let i=0;i<20;i++)drag(20+(i%10)*28,130,55+t*96,230)}});
run('label',7,()=>{for(let r=0;r<3;r++)for(let a=0;a<3;a++)for(let b=0;b<3;b++)drag(54+a*96,262,54+b*96,198)});
console.log('jobs counted',G.S.p[0].jobs.filter(j=>j.d).length)})()
