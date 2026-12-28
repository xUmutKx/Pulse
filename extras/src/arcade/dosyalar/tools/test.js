// node tools/test.js : every case builds, can be solved from what it shows, and only one person fits.
const path=require('path'),Cold=require('../core.js');global.Cold=Cold;global.window=global;for(const f of['play1','play2'])require('../'+f+'.js');for(const f of['cases1','cases2','cases3','more1','more2','more3','story'])require('../'+f+'.js');
let bad=0;const fail=(c,m)=>{bad++;console.log(c.id+': '+m)};
for(const c of Cold.CASES){Cold.build(c);const{have,phone}=Cold.reach(c),e=c.end,ids=x=>Cold.build(c).cl[x];
  if(!phone)fail(c,'phone stays locked');
  if(!ids(c.lock[2]))fail(c,'no lock clue');
  const outside=new Set();for(const d of c.docs)for(const l of[...d.lines,...(d.items||[]),...d.back])outside.add(l.id);
  if(!outside.has(c.lock[2]))fail(c,'lock code clue is inside the phone');
  if(!/^\d{4}$/.test(c.lock[0]))fail(c,'lock code');
  for(const id of Object.keys(c.cl))if(!have.has(id))fail(c,'unreachable '+id+' '+c.cl[id].t.slice(0,40));
  const ref=[c.lock[2],...c.links.flatMap(l=>[l.a,l.b]),...(c.tl||[]),...e.proof.flat(),...Object.values(e.clear),...Object.values(c.asks).flat().flatMap(q=>[...(q.brk||[]),q.need].filter(Boolean)),...[...c.phone.chats,...c.phone.dms].flatMap(g=>g.m.map(m=>m.need).filter(Boolean))];
  for(const r of ref)if(!c.cl[r])fail(c,'no such clue: '+r);
  if(!c.p[e.who])fail(c,'culprit unknown');
  const suspects=Object.keys(c.p).filter(k=>k!==c.v);
  for(const s of suspects){if(s!==e.who&&!e.clear[s])fail(c,'nothing clears '+s)}
  if(e.clear[e.who])fail(c,'culprit has a clearing clue');
  for(const k of Object.keys(c.asks))if(!c.p[k])fail(c,'asks unknown person '+k);
  for(const t of Object.values(c.cl))if(!/\|/.test(t.t))fail(c,'one language only: '+t.t);
  if(e.why.length!==4||e.how.length!==4)fail(c,'options');
  // the solver: play it through with the rules alone
  const s=Cold.fresh();for(const id of have)if(!c.links.some(l=>l.id===id)&&id!==c.tlid)Cold.pin(s,id);
  for(const l of c.links)if(!Cold.tie(c,s,l.a,l.b))fail(c,'string does not tie');
  if(!Cold.order(c,s,c.tl))fail(c,'timeline');
  const picks=[];const go=i=>i===e.proof.length||e.proof[i].some(x=>have.has(x)&&!picks.includes(x)&&(picks.push(x),go(i+1)||(picks.pop(),false)));
  if(!go(0))fail(c,'no three proofs');
  if(!Cold.judge(c,s,e.who,0,0,picks))fail(c,'right answer refused');
  for(const w of suspects)if(w!==e.who&&Cold.judge(c,Cold.fresh(),w,0,0,picks))fail(c,'wrong person accepted '+w);
  if(Cold.judge(c,Cold.fresh(),e.who,0,0,[picks[0],picks[0],picks[0]]))fail(c,'one proof thrice accepted');
  // hints walk towards the answer without going round in circles
  if(Cold.needs(c).some(x=>!c.cl[x]))fail(c,'hint list');
  // the puzzles and the who-was-where
  for(const q of c.puz){if(q.k==='torn'&&q.lines.length<3)fail(c,'torn too short');if(q.k==='diff'){const d=Cold.diffs(q);if(d.length<2)fail(c,'nothing to spot')}if(q.k==='dial'&&!/^\d{3}$/.test(q.code))fail(c,'dial');if(q.k==='cipher'&&!(q.shift>0))fail(c,'cipher')}
  for(const w of suspects)if(!(e.clear[w]||w===e.who)||!(c.al.who[w]>=0&&c.al.who[w]<c.al.places.length))fail(c,'alibi place '+w);
  if(suspects.some(w=>w!==e.who&&c.al.who[w]===c.al.who[e.who]))fail(c,'culprit shares a place');
  if(!Cold.alibi(c,Cold.fresh(),c.al.who))fail(c,'alibi refused');
  console.log(c.id.padEnd(8),Object.keys(c.cl).length,'clues,',suspects.length,'suspects,',c.links.length,'strings, ok so far')}
// the save: nothing written before is ever lost
const Save=require('../save.js'),box=init=>{const m=new Map(Object.entries(init));return{m,getItem:k=>m.has(k)?m.get(k):null,setItem:(k,v)=>m.set(k,String(v))}},say=(ok,w)=>{if(!ok){bad++;console.log('save: '+w)}};
{const b=box({});const r=Save.load(b);Save.writer(b,r.data,r.safe)();say(JSON.parse(b.m.get('dosyalar')).v===Save.VER,'fresh')}
{const b=box({dosyalar:'{broken'});const r=Save.load(b);Save.writer(b,r.data,r.safe)();say(b.m.get('dosyalar.bak-unreadable')==='{broken','unreadable kept');say(r.note==='unreadable','unreadable told')}
{const old=JSON.stringify({snd:0,cases:{stairs:{pin:['a']}}});const b=box({dosyalar:old});const r=Save.load(b);Save.writer(b,r.data,r.safe)();say(b.m.get('dosyalar.bak-v1')===old,'old kept');say(r.data.cases.stairs.pin[0]==='a'&&r.data.snd===0,'old carried over')}
{const nw=JSON.stringify({v:99,cases:{},extra:1});const b=box({dosyalar:nw});const r=Save.load(b);Save.writer(b,r.data,r.safe)();say(b.m.get('dosyalar.bak-v99')===nw,'newer kept');say(JSON.parse(b.m.get('dosyalar')).extra===1,'unknown fields kept')}
{const b=box({dosyalar:'{broken'});const set=b.setItem;b.setItem=(k,v)=>{if(k.includes('bak'))throw 1;set(k,v)};const r=Save.load(b);Save.writer(b,r.data,r.safe)();say(b.m.get('dosyalar')==='{broken','no backup, no overwrite')}
console.log(Cold.CASES.length,'cases,',bad,'problems');process.exit(bad?1:0);
