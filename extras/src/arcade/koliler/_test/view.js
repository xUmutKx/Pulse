/* a solved home as pictures: view.js home room out.png [night] [open] [scale] */
const m=require('./all.js')(['r3.js','furn.js','room.js','things1.js','things2.js','things3.js','homes.js','rules.js','scene.js'],'HOMES,T,F,Room,TL,Rules,size,R3,solids,listOf');const{Sheet}=require('./png.js');
const[,,hk,ri,out,night,op,k]=process.argv;const h=m.HOMES.find(h=>h.k===hk),rooms=h.rooms.map(r=>new m.Room(r,{dry:1})),sol=m.Rules.solve(rooms,m.Rules.items(h),{tries:30,nice:1});
const R=new m.Room(h.rooms[ri],{night:+night||0});R.ceil=0;if(op)for(const d of R.doors)if(op==='all'||d.id.includes(op))R.open[d.id]=1;R.stat();let t=Date.now();const l=m.listOf(R,sol.lists[ri]);R.compose(l);console.log('first',Date.now()-t);t=Date.now();R.compose(l);console.log('again',Date.now()-t,R.w,R.h);t=Date.now();for(let i=0;i<20;i++)R.compose(l,R.area(l[5]));console.log('part',(Date.now()-t)/20);
const K=+k||3,s=new Sheet(R.w*K,R.h*K,0xffb7a48f);s.spr({w:R.w,h:R.h,ox:0,oy:0,c:R.out},0,0,K);s.save(out);
