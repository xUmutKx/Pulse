/* every home: does everything fit at once where it belongs? */
const m=require('./all.js')(['r3.js','furn.js','room.js','things1.js','things2.js','things3.js','homes.js','rules.js'],'HOMES,T,F,Room,TL,Rules,size');
let bad=0;const only=process.argv[2];for(const h of m.HOMES){if(only&&h.k!==only)continue;const t=Date.now(),rooms=h.rooms.map(r=>new m.Room(r,{dry:1})),it=m.Rules.items(h);
 for(const i of it){const ok=m.Rules.okOf(i);if(!rooms.some(R=>R.surf.some(s=>ok.some(g=>s.t.includes(g)||(R.def.zone||[]).some(z=>z[0]===g))&&(q=>q&&m.Rules.range(s,q))(m.Rules.fit(m.T[i.id],s,0)||m.Rules.fit(m.T[i.id],s,1)))))console.log('  no place at all:',h.k,i.id,ok.join('+'))}
 const s=m.Rules.solve(rooms,it,{tries:30});bad+=s.left.length;console.log(h.k,it.length,'things, left over',s.left.length,s.left.map(i=>i.id+'@'+i.room).join(' '),(Date.now()-t)+'ms');
 // check it again with nothing but the rules
 s.lists.forEach((l,ri)=>l.forEach(i=>{if(!m.Rules.right(rooms[ri],i,l))console.log('WRONG',i.id);if(!m.Rules.free(rooms[ri],rooms[ri].byId[i.s],i,m.T[i.id],l,i)&&i.on==null)console.log('OVERLAP',i.id)}))}
console.log(bad?bad+' LEFT':'ALL FIT');process.exit(bad?1:0)
