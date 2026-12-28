const fs=require('fs');let s=fs.readFileSync(__dirname+'/worldgen.js','utf8');s=s.slice(0,s.indexOf('if(require.main===module){'));
fs.writeFileSync(__dirname+'/dbg2.js',s+`
const seed=S,w=world();for(const id of process.argv.slice(3).map(Number)){const r=w.rooms[id];let last;for(let k=0;k<4;k++){S=seed*7919+r.id*104729+k*31;r.cnt=null;build(r);const g0=r.g.map(a=>a.join(''));const e=solveRoom(r);console.log(id,r.reg,r.ab,r.closed||'',e,JSON.stringify(r.doors.map(d=>[d.s,d.x,d.y,d.l.gate,d.l.from===r])));if(k===0||!e){console.log(g0.map((a,i)=>a+'   '+r.g[i].join('')).join('\\n'));}if(!e)break}}`);
require('child_process').execFileSync('node',[__dirname+'/dbg2.js',...process.argv.slice(2)],{stdio:'inherit'});
