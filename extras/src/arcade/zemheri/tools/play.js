// plays whole winters without a page: node tools/play.js [games] [hard 0-2]
const{Sim,LONG,TECH,PLACES,WEEK,winter,B,LAW,SLOT,SITE,TALE,LEVER,route}=require('../sim.js');
const N=+process.argv[2]||40,H=+(process.argv[3]??1);
function bot(cfg,how){const g=new Sim(cfg,H),s=g.s;let free=SLOT.map(q=>q.i);const has=k=>s.build.filter(b=>b.k===k).length;const put=k=>{const ring=free[0];if(ring!=null&&g.put(k,ring)){free.shift();return 1}};const hist=[];
  for(let i=0;i<cfg.days*24*2+60&&!s.over;i++){
    if(s.ask){const o=TALE[s.ask].o(g);g.answer(how==='kind'?0:how==='lazy'?2%o.length:0)}
    if(how!=='lazy'){
      const beds=s.build.reduce((a,b)=>a+g.beds(b),0);
      if(beds<s.folk.length&&s.day<4)put('tent');else if(!has('hunt'))put('hunt');else if(!has('cook'))put('cook');else if(!has('clinic'))put('clinic');else if(!has('tea'))put('tea');else if(has('house')*6<s.folk.length)put('house');
      for(const b of s.build)if(!b.left&&B[b.k].jobs){const want=b.k==='hunt'?6:B[b.k].jobs;while(g.crew(b.id).filter(p=>!p.sick).length<want&&(g.hire(b.id)||g.fire('wood')&&g.hire(b.id)));}
      if(cfg.id==='long'){if(!has('work')&&s.day>1)put('work');for(const b of s.build)if(b.k==='work'&&!b.left)g.hire(b.id,4-g.crew(b.id).length);if(!s.res)s.res=['saws','picks','tap','walls','herbs','shoes'].find(k=>!s.tech[k])||null;const p=PLACES[s.seenPl];if(p&&!s.exp&&s.food>30&&g.free().length>=5)g.send(p.id);if(s.snow>.35)g.hire('snow',5-g.crew('snow').length);else if(s.snow<.1)g.fire('snow',9)}
      const f=g.free().length;if(f){g.hire('coal',Math.ceil(f*.62));g.hire('wood',f)}
      if(s.day>=4&&g.crew('coal').length<14&&g.fire('wood'))g.hire('coal');
      if(g.council){const l=LAW.find(l=>!s.laws[l.id]);g.sign(l.id,l.o[how==='hard'?0:1].id)}
      const far=Math.max(0,...s.build.filter(b=>!b.left).map(b=>SLOT[b.s].ring)),T=g.T;let L=far+1;if(T<-22)L=3;else if(T<-14)L=Math.max(L,2);else L=Math.min(L,2);if(s.hour>8&&s.hour<17)L=Math.min(L,T<-16?2:1);if(g.storm)L=3;s.lever=L;
    }
    g.step(.5);if(i%48===47)hist.push([s.day,Math.round(s.coal),Math.round(s.wood),Math.round(s.food),s.folk.length,s.folk.filter(p=>p.sick).length,Math.round(s.hope),Math.round(s.unrest)])}
  return{s,hist}}
for(const[n,cfg]of[['week',WEEK],['long',LONG],['own hard',winter({days:12,chill:2,folk:40,goods:0,storm:1,tale:1})],['own easy',winter({days:5,chill:0,folk:20,goods:2})]])for(const how of['kind','hard','lazy']){const R=[];let one;for(let i=0;i<N;i++){one=bot(cfg,how);R.push(one.s.over||{k:'none'})}
  const c={};for(const r of R)c[r.k]=(c[r.k]||0)+1;console.log(n,how,JSON.stringify(c),'dead',(R.reduce((a,r)=>a+(r.dead||0),0)/N).toFixed(1),'hope',(R.reduce((a,r)=>a+(r.hope||0),0)/N).toFixed(0),'day',(R.reduce((a,r)=>a+(r.day||0),0)/N).toFixed(1));if(how!=='hard')console.log('  ',one.hist.map(h=>h.join(',')).join(' | '))}
// every way through the streets stays off the plots
let bad=0;const P=[...SLOT.map(q=>{const r=q.r-3.2;return[Math.cos(q.a)*r,Math.sin(q.a)*r]}),[SITE.coal.x,SITE.coal.z],[SITE.wood.x,SITE.wood.z],[7,0],[0,-62]];for(const a of P)for(const b of P){if(a===b)continue;let p=a;for(const q of route(...a,...b)){const d=Math.hypot(q[0]-p[0],q[1]-p[1]);for(let k=0;k<d;k+=.5){const x=p[0]+(q[0]-p[0])*k/d,z=p[1]+(q[1]-p[1])*k/d;if(SLOT.some(s=>Math.hypot(s.x-x,s.z-z)<2.3))bad++}p=q}}console.log('steps through a plot:',bad);
