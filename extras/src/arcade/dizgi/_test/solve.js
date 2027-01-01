/* Plays every sheet to its shortest end: node _test/solve.js [id]. Prints the way; `--write` puts it into levels.js as `sol`. */
const R=require('../rules.js'),L=require('../levels.js'),fs=require('fs');
const C='URDL.';
function solve(lv,max=1500000){const s0=R.read(lv);let q=[s0],seen=new Map([[R.key(s0),['',-1]]]);const wait=[...lv.map.matchAll(/WALKS/g)].length;
  while(q.length){const nx=[];for(const s of q){const ks=R.key(s);for(let d=0;d<(wait?5:4);d++){const n=R.step(s,d===4?-1:d);const k=R.key(n);if(seen.has(k))continue;seen.set(k,[ks,d]);
    if(n.won){let p='',c=k;while(seen.get(c)[1]>=0){p=C[seen.get(c)[1]]+p;c=seen.get(c)[0]}return{p,seen:seen.size,end:n}}
    if(R.alive(n)||wait)nx.push(n);if(seen.size>max)return{fail:'limit',seen:seen.size}}}q=nx}return{fail:'no way',seen:seen.size}}
module.exports=solve;
if(require.main===module){const only=process.argv.slice(2).filter(a=>a[0]!=='-'),T=Date.now();let src=fs.readFileSync(__dirname+'/../levels.js','utf8'),bad=0;
  for(const lv of L){if(only.length&&!only.includes(lv.id))continue;const r=solve(lv);if(r.fail)bad++;
    console.log(lv.id.padEnd(8),r.fail||r.p.length+' '+r.p,'|',r.seen,'states |',r.end?R.laws(r.end).lines.map(l=>l.join(' ')).join(' / '):'',(Date.now()-T)/1000+'s');
    if(r.p)src=src.replace(new RegExp("(\\{id:'"+lv.id+"',)(sol:'[^']*',)?"),"$1sol:'"+r.p+"',")}
  if(process.argv.includes('--write'))fs.writeFileSync(__dirname+'/../levels.js',src);process.exitCode=bad?1:0}
