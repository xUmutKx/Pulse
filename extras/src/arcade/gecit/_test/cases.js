// thousands of made-up travellers: what was put wrong is what the judge finds, no more and no less; every case can be shown with two facts and solved
const M=require('./load')(['core.js','rules.js']);const per=+process.argv[2]||1000;
const r=M.run('('+function(per){let n=0,bad=0;const kinds={},right={yes:0,no:0,hold:0};
for(let day=1;day<=31;day++)for(let i=0;i<per;i++){const seed=day*100000+i,R=RNG(seed),w=wantedOf(i%50,day),T=makeTraveller(R,day,w);n++;
  const found=Object.keys(judge(T,day,w)).sort(),exp=[...new Set(T.exp)].sort(),want=exp.includes('contra*')?[]:exp,why=m=>{if(bad++<12)console.log('day',day,'seed',seed,T.kind,T.land,T.err,m,'| planted',exp.join(),'| found',found.join())};
  if(found.join()!==want.join())why('differs');for(const c of exp)kinds[c]=(kinds[c]||0)+1;
  // a careful clerk: looks, asks, takes prints, searches
  const st={searched:hasRule('search',day)&&T.land==='kas'&&T.kind!=='envoy'};if(T.late){T.docs.push(T.late);if(Object.keys(judge(T,day,w)).length)why('late paper is wrong too')}
  const f=Object.keys(judge(T,day,w)),real=f.filter(c=>c!==T.soft);
  if(day>=CAN.print&&(f.includes('name')||f.includes('photo'))){const r=printRecord(T),ok=T.docs.filter(d=>d.name).every(d=>r.name.includes(d.name));if(ok!==!!T.soft)why('print says the wrong thing')}
  const act=real.includes('wanted')?'hold':real.length||T.hidden?'no':'yes';if(hasRule('obrun',day)&&act==='yes'&&fromObrun(T))st.kept=true;
  right[act]++;const v=verdict(T,act,day,w,st);if(v)why('careful clerk is told off: '+act+' '+v);
  if(act==='yes'&&!verdict(T,'no',day,w,st))why('refusing a good one passes');if(act!=='yes'&&!verdict(T,'yes',day,w,st))why('letting a bad one in passes');if(act==='yes'&&!verdict(T,'hold',day,w,st))why('holding a good one passes');
  for(const d of T.docs)for(const k in d)if(d[k]==null||Number.isNaN(d[k]))why('hole '+d.t+'.'+k)}
return{n,bad,right,kinds}}+')('+per+')');
console.log(JSON.stringify(r));process.exit(r.bad?1:0);
