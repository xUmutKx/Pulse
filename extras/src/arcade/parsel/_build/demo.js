/* The city on the title page: a mayor with a plan and a deep purse builds it here, the page only loads it. node _build/demo.js */
const fs=require('fs'),d=__dirname+'/../',src=['data.js','sim.js','shelf.js'].map(f=>fs.readFileSync(d+f,'utf8')).join('\n');
const{Sim,THING,SHELF}=new Function('navigator','PLG',src+';const Plug={get:id=>{const j=SHELF.find(q=>q.id===id);return j&&{id,plug:1,s:j.width||1,cost:0,nice:4,pw:j.type==="energy"?30:0,wet:j["needs water"]?1:0}}};return{Sim,THING,SHELF,Plug}')({language:'en'});for(const k in THING){THING[k].id=k;THING[k].at=0}
Sim.fresh(+process.argv[2]||12345,'Demo',0);const G=Sim.G,N=Sim.N,y=G.gate;G.money=1e9;G.best=5000;
const line=(a,b,c,e)=>{const l=[];for(let v=Math.min(b,e);v<=Math.max(b,e);v++)for(let u=Math.min(a,c);u<=Math.max(a,c);u++)l.push([u,v]);return l},R=(...a)=>Sim.lay(line(...a),Sim.road),Z=(k,...a)=>Sim.lay(line(...a).filter(p=>p[0]>=0&&p[1]>=0),Sim.zoner(k)),B=(k,x,z)=>{const q=Sim.build(THING[k],x,z);if(!q)console.log('no',k,x,z,Sim.bars(THING[k],x,z))};
const yb=y,cols=[3,8,13,18,23],rows=[y-12,y-8,y-4,y,y+5,y+10];for(const c of cols)R(c,rows[0],c,rows[5]);for(const r of rows)R(3,r,23,r);for(const r of rows)if(r!==y)R(23,r,r<y-6?39:36,r);R(23,y,39,y);R(39,y-6,39,y+6);R(39,y-6,46,y-6);R(39,y+6,46,y+6);R(46,y-6,46,y+6);R(39,y,46,y);
for(const r of rows){const g=r===y-4||r===y?4:1}
const park=[['bigpark',9,y+1],['hall',11,y-3],['park0',9,y-3],['park1',19,y-7],['park2',4,y-11],['park0',14,y+6],['park1',4,y+6],['bigpark',19,y+6],['park0',17,y-3],['park2',22,y-11],['park1',12,y-7],['park0',40,y-1],['park2',45,y+1],['bigpark',14,y-11]];for(const p of park)B(...p);
for(const p of[['coal',4,y+11],['coal',7,y+11],['pump',0,0]])if(p[0]==='coal')B(...p);
Sim.after();let pumps=0;for(let v=y-13;v<y+14;v++)for(let u=22;u<42;u++)if(pumps<16&&Sim.near[Sim.I(u,v)]===1&&!Sim.bars(THING.pump,u,v)){Sim.build(THING.pump,u,v);pumps++}console.log('pumps',pumps);
for(let k=0;k<4;k++)B('tank',2,y-9+k*2);for(let k=0;k<5;k++)B('wind',12+k*2,y+11);
const PL={get:id=>SHELF.find(j=>j.id===id)};for(const[id,u,v]of[['castle_ruins.kt101',25,y-12],['pond.kt101',5,y-11],['picnicsml.kt101',6,y-11],['village.kt101',41,y-5],['wishing_well.kt101',42,y-5],['horses.kt101',43,y-3]]){const i=Sim.I(u,v);if(G.kind[i]===0&&G.ter[i]!==1)Sim.raise({x:u,y:v,n:1,t:id,p:1,f:0,st:0})}
Z('c',9,y-3,22,y-1);Z('c',9,y+1,22,y+2);Z('r',4,y+1,7,y+4);Z('r',9,y+3,22,y+4);Z('i',4,y+6,7,y+9);Z('i',9,y+6,12,y+9);Z('r',14,y+6,22,y+9);for(const a of[y-11,y-7])Z('r',4,a,22,a+2);Z('r',4,y-3,7,y-1);Z('c',40,y-2,45,y+1);Z('r',40,y-5,45,y-1);Z('r',40,y+2,45,y+5);
Sim.after();for(let q=0;q<1500;q++){Sim.day();G.money=1e9}
Sim.ev.length=0;G.money=184000;G.tree=G.tree;const s=Sim.S;console.log('pop',s.pop,s.jc,s.ji,'power',s.up,s.pw,'water',s.uw,s.wt,[1,2,3].map(l=>G.list.filter(b=>b.lv===l).length).join(),s.dr,s.dc,s.di);
const o=JSON.parse(Sim.out());o.look=[14,y-1];fs.writeFileSync(d+'demo.js','/* made by _build/demo.js: the city on the title page */\nconst DEMO='+JSON.stringify(o)+';\n');console.log(fs.statSync(d+'demo.js').size);
if(process.argv[3]){const c={};for(const b of G.list)if(b.z&&b.lv===1){const n=Sim.needs(b).filter(a=>!a[0]).map(a=>a[1].replace(/\(.*/,'')).join('+')||('ok fill '+(b.fill<.7?'low':'high'));c[b.z+' '+n]=(c[b.z+' '+n]||0)+1}console.log(c)}
