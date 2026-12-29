/* Every stored puzzle: the answer solves it, doing nothing does not, and no single machine can do it alone. */
const P=require('../puzzles.js'),R=require('../rules.js'),B=require('./bot.js');let bad=0;R.light=1;const n={safe:0,kill:0,both:0},need={};
P.l.forEach((p,i)=>{const s=P.open(p),end=q=>{const z=R.clone(q);R.resolve(z);return P.check(p,s,z)},z=R.clone(s);let ok=p.a.every(a=>R.act(z,a))&&end(z)&&!end(s);for(const u of s.u.filter(u=>u.s===0))for(const q of B.options(s,u))if(end(q.s))ok=false;if(!ok){bad++;console.log('puzzle',i+1,'WRONG')}n[p.g]++;need[p.n]=(need[p.n]||0)+1});
console.log(P.l.length,'puzzles,',bad,'wrong; aims',JSON.stringify(n),'machines needed',JSON.stringify(need));process.exit(bad?1:0);
