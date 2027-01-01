/* Misprint: the rules. No drawing in here, so the solver (_test/solve.js) plays with exactly the same rules as the game.
   A thing is {k kind, w its word when it is type, s 1 when it is a cast slug, x, y, d the way it walks, id}. */
(function(G){
const NOUN=['hare','wall','stone','moon','water','thorn','fire','fox'],PROP=['me','end','loose','solid','deep','sharp','hot','wax','walks'];
const CODE={h:'hare','#':'wall',o:'stone',m:'moon','~':'water',t:'thorn',f:'fire',x:'fox','%':'iron'};
const DIR=[[0,-1],[1,0],[0,1],[-1,0]];
const isN=w=>NOUN.includes(w),isP=w=>PROP.includes(w);

/** A sheet from its text: cells parted by blanks, '.' empty, UPPER CASE a word, '!' in front a cast slug, '+' two things on one cell. */
function read(lv){const rows=lv.map.trim().split('\n').map(r=>r.trim().split(/\s+/)),w=rows[0].length,o=[];
  rows.forEach((r,y)=>{if(r.length!==w)throw Error(lv.id+' row '+y+' has '+r.length+' cells, not '+w);r.forEach((c,x)=>{if(c!=='.')for(let q of c.split('+')){const s=q[0]==='!'&&q.length>1;if(s)q=q.slice(1);
    const k=CODE[q];if(k)o.push({k,x,y,d:1,id:o.length});else{const word=q.toLowerCase();if(!isN(word)&&!isP(word)&&q!=='>'&&q!=='&')throw Error(lv.id+' unknown '+q);o.push({k:'type',w:word,s:s?1:0,x,y,d:1,id:o.length})}}})});
  return{w,h:rows.length,o}}

/** What the type on the sheet says just now. */
function laws(S){const at=new Map();for(const o of S.o)if(o.k==='type')at.set(o.y*64+o.x,o);
  const is={},to={},lit=new Set(),lines=[],ids=[];
  const add=(n,v)=>{if(isP(v))(is[n]=is[n]||new Set()).add(v);else(to[n]=to[n]||new Set()).add(v)};
  for(const a of at.values())if(isN(a.w))for(const[dx,dy]of[[1,0],[0,1]]){
    const g=i=>at.get((a.y+dy*i)*64+a.x+dx*i);
    const p=g(-1),pp=g(-2);if(p&&p.w==='&'&&pp&&isN(pp.w))continue; // the line starts further back
    const subj=[a],ink=[a];let i=1,c=g(1);
    while(c&&c.w==='&'){const n=g(i+1);if(!n||!isN(n.w))break;subj.push(n);ink.push(c,n);i+=2;c=g(i)}
    // "A & B" with no hand after it, or with a line that starts at B: take what there is
    if(!c||c.w!=='>')continue;ink.push(c);i++;c=g(i);const ob=[];
    while(c&&(isN(c.w)||isP(c.w))){ob.push(c);ink.push(c);const n=g(i+1);if(!n||n.w!=='&')break;const m=g(i+2);if(!m||!(isN(m.w)||isP(m.w)))break;ink.push(n);i+=2;c=m}
    if(!ob.length)continue;ink.forEach(t=>lit.add(t.id));lines.push(ink.map(t=>t.w));ids.push(ink.map(t=>t.id));
    for(const s of subj)for(const v of ob)add(s.w,v.w)}
  return{is,to,lit,lines,ids}}
const has=(L,o,p)=>o.k==='type'?(o.s?p==='solid':p==='loose'):o.k==='iron'?p==='solid':!!(L.is[o.k]&&L.is[o.k].has(p));

function step(S0,dir){const S={w:S0.w,h:S0.h,o:S0.o.map(o=>({...o}))};let L=laws(S);const ev=[];
  const cell=(x,y)=>S.o.filter(o=>o.x===x&&o.y===y);
  /** Can it go? Fills `out` with everything that goes along. */
  const go=(o,d,out)=>{const x=o.x+DIR[d][0],y=o.y+DIR[d][1];if(x<0||y<0||x>=S.w||y>=S.h)return false;
    for(const q of cell(x,y)){if(out.includes(q))continue;if(has(L,q,'loose')){if(!go(q,d,out))return false}else if(has(L,q,'solid'))return false}
    out.push(o);return true};
  const shift=(o,d)=>{const out=[];if(!go(o,d,out))return false;for(const q of out){q.x+=DIR[d][0];q.y+=DIR[d][1];if(q!==o)ev.push(['push',q.id])}return true};
  if(dir>=0){const me=S.o.filter(o=>has(L,o,'me'));me.sort((a,b)=>(b.x*DIR[dir][0]+b.y*DIR[dir][1])-(a.x*DIR[dir][0]+a.y*DIR[dir][1]));
    for(const o of me){if(dir===1||dir===3)o.d=dir;if(shift(o,dir))ev.push(['walk',o.id]);else ev.push(['bump',o.id])}L=laws(S)}
  for(const o of S.o.filter(o=>has(L,o,'walks')))if(!shift(o,o.d)){o.d=(o.d+2)%4;shift(o,o.d)}
  L=laws(S);
  for(const o of[...S.o]){const t=o.k!=='type'&&L.to[o.k];if(!t||t.has(o.k))continue;let first=1;for(const k of t){if(first){ev.push(['turn',o.id]);o.nk=k;first=0}else S.o.push({...o,nk:undefined,k,id:S.o.reduce((m,q)=>Math.max(m,q.id),0)+1})}}
  for(const o of S.o)if(o.nk){o.k=o.nk;delete o.nk}
  const gone=new Set(),kill=(o,why)=>{if(!gone.has(o)){gone.add(o);ev.push([why,o.id,o.x,o.y,o.k])}};
  for(const o of S.o)if(!gone.has(o)&&has(L,o,'deep')){const q=S.o.find(q=>q!==o&&!gone.has(q)&&q.x===o.x&&q.y===o.y);if(q){kill(o,'sink');kill(q,'sink')}}
  for(const o of S.o)if(!gone.has(o)&&has(L,o,'sharp'))for(const q of S.o)if(!gone.has(q)&&q.x===o.x&&q.y===o.y&&has(L,q,'me'))kill(q,'cut');
  for(const o of S.o)if(!gone.has(o)&&has(L,o,'hot'))for(const q of S.o)if(!gone.has(q)&&q.x===o.x&&q.y===o.y&&has(L,q,'wax'))kill(q,'melt');
  if(gone.size){S.o=S.o.filter(o=>!gone.has(o));L=laws(S)}
  S.won=S.o.some(o=>has(L,o,'me')&&S.o.some(q=>q.x===o.x&&q.y===o.y&&has(L,q,'end')));
  S.ev=ev;S.same=key(S)===key(S0);return S}
const key=S=>S.o.map(o=>o.k+(o.w||'')+(o.s||'')+','+o.x+','+o.y+(o.k==='type'||o.k==='iron'?'':','+o.d)).sort().join(';');
const alive=S=>{const L=laws(S);return S.o.some(o=>has(L,o,'me'))};
const api={NOUN,PROP,DIR,isN,isP,read,laws,has,step,key,alive};
if(typeof module!=='undefined')module.exports=api;else G.Rules=api;
})(typeof window!=='undefined'?window:globalThis);
