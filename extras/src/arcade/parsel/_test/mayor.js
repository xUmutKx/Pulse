/* A simple mayor plays without a page: node _test/mayor.js [seed] [level] [days]. Shows how the city and the purse go. */
const fs=require('fs'),d=__dirname+'/../',src=['data.js','sim.js'].map(f=>fs.readFileSync(d+f,'utf8')).join('\n');
const{Sim,THING}=new Function('navigator','Plug',src+';return{Sim,THING}')({language:'en'},{get(){}});for(const k in THING)THING[k].id=k;
Sim.fresh(+process.argv[2]||12345,'x',+(process.argv[3]??1));const y=Sim.G.gate,G=Sim.G,N=Sim.N;
const line=(a,b,c,e)=>{const l=[];for(let v=b;v<=e;v++)for(let u=a;u<=c;u++)l.push([u,v]);return l};
Sim.lay(line(7,y,24,y),Sim.road);for(const c of[10,17,24])Sim.lay(line(c,y-9,c,y+9),Sim.road);
Sim.lay(line(11,y-4,16,y-1),Sim.zoner('r'));Sim.lay(line(11,y+1,14,y+2),Sim.zoner('c'));Sim.lay(line(2,y-4,7,y-2),Sim.zoner('i'));
const put=k=>{for(let v=0;v<N;v++)for(let u=0;u<N;u++)if(Sim.near[v*N+u]<=1&&Sim.G.kind[v*N+u]!==2&&!Sim.bars(THING[k],u,v))return Sim.build(THING[k],u,v);return null};
put('wind');const T=Date.now(),days=+process.argv[4]||2400;
for(let q=0;q<days;q++){Sim.day();if(q%5===0){const a=Sim.advice(),m=Sim.G.money;if(a&&m>1700){if(a[0]==='power')(m>11000&&put('coal'))||put('wind');if(a[0]==='water')put('pump')||put('tank');if(a[0]==='sewer')put('sewage');if(a[0]==='gas')put('gasw');if(a[0]==='fire')put('fire');if(a[0]==='police')put('police');if(a[0]==='value')put('park0');if(a[0]==='zone'){const k=[['r',Sim.S.dr],['c',Sim.S.dc],['i',Sim.S.di]].sort((a,b)=>b[1]-a[1])[0][0],l=[];for(let i=0;i<N*N&&l.length<8;i++)if(Sim.near[i]<=2&&Sim.near[i]>0&&!Sim.G.kind[i])l.push([i%N,i/N|0]);Sim.lay(l,Sim.zoner(k))}}}
 if(q%200===100&&Sim.S.pop>350&&Sim.G.money>4000){for(const k of['school','clinic'])if(Sim.G.list.filter(b=>b.t===k).length<1+Sim.S.pop/900)put(k)}
 if(q%120===0){const s=Sim.S;console.log(q,'pop',s.pop,'shops',s.jc,'works',s.ji,'wish',s.dr.toFixed(2),s.dc.toFixed(2),s.di.toFixed(2),'money',Sim.G.money,'net',s.net.toFixed(0),'power',s.up+'/'+s.pw,'water',s.uw+'/'+s.wt,'mood',s.happy.toFixed(2),(Sim.advice()||['-'])[0],'levels',[1,2,3].map(l=>Sim.G.list.filter(b=>b.lv===l).length).join())}}
if(process.argv[5]){let m='';for(let v=0;v<32;v++){for(let u=0;u<34;u++){const i=v*N+u,b=Sim.at(i);m+=b?(b.z?b.z+b.lv:'##'):['. ','= ',Sim.ZK[Sim.G.z[i]]+'.'][Sim.G.kind[i]]}m+='\n'}console.log(m)}
const o=Sim.out(),p=Sim.S.pop;Sim.load(o);console.log('save',o.length,'same',p===Sim.S.pop,'ms a day',((Date.now()-T)/days).toFixed(3));
