/* Which goals does the looking-ahead player reach by itself? node goals.js [runs]. What it never reaches is listed, not an error. */
const RUN=require('../run.js'),G=require('../goals.js'),B=require('./bot.js'),N=+process.argv[2]||40,m={goals:{},medals:0,stat:{},puz:{}};const bk=RUN.book,pd=RUN.placeDone;let n=0;
RUN.book=(r,sp,s)=>{for(const k in s.sc)m.stat[k]=k==='best'?Math.max(m.stat[k]||0,s.sc[k]):(m.stat[k]||0)+(+s.sc[k]||0);const out=bk(r,sp,s);G.check(m,{t:'battle',s,run:r,sp,out});return out};
RUN.placeDone=(r,i,out)=>{pd(r,i,out);if(i==='boss'&&out.win)G.check(m,{t:'isle',run:r,all:r.isl[r.cur].all,clean:r.hist.slice(-5).every(q=>!q.lost)})};
for(let i=0;i<N;i++){const list=i%13===12;const q=B.play({seed:9000+i*31,diff:i%4===3?1:0,squad:list?['gate1','fire2','nom2']:i%10,wide:3,isles:2+(i%5===0?2:0)});if(list)q.run.sq=-1;G.check(m,{t:'end',run:q.run});n+=q.won}
for(let i=0;i<48;i++){m.puz[i]=1;G.check(m,{t:'puzzle'})}G.check(m,{t:'daily'});
console.log(N,'runs,',n,'won;',Object.keys(m.goals).length,'of',G.G.length,'goals reached; never:',G.G.filter(g=>!m.goals[g.id]).map(g=>g.id+' '+g.d[0]).join(' | '));
