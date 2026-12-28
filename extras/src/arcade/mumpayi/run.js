'use strict';
/* One night's walk: the paths, what waits on them, and what is carried along. Plain data, no drawing. */
const KINDS={start:t('Start','Başlangıç'),duel:t('A game','Oyun'),hard:t('A hard game','Çetin oyun'),boss:t('The end of the path','Yolun sonu'),pick:t('Three cards','Üç kart'),ocak:t('Hearth','Ocak başı'),muhur:t('Seal stone','Mühür taşı'),terzi:t('Tailor','Terzi'),cerci:t('Peddler','Çerçi'),kuyu:t('Wishing well','Dilek kuyusu'),heybe:t('Saddlebag','Heybe'),bilmece:t('Riddle','Bilmece'),fal:t('Reading','Fal')};
const ROWS=['start','duel','pick','ev','duel','pick','ev','duel','ev','pick','duel','ev','boss'];
function makeMap(r){const rows=[];let evs=[];const ev=()=>{if(!evs.length)evs=r.mix(['ocak','muhur','terzi','cerci','kuyu','heybe','bilmece','fal','ocak','terzi']);return evs.pop()};
  ROWS.forEach((k,i)=>{const n=k==='start'||k==='boss'?1:i===1?2:2+r.i(2),row=[];const taken={};for(let j=0;j<n;j++){let q=k;if(k==='ev'){q=ev();for(let z=0;z<6&&taken[q];z++)q=ev();taken[q]=1}if(k==='pick'&&r()<.22)q=r.of(['heybe','kuyu','cerci']);if(k==='duel'&&i>4&&j===n-1&&r()<.7)q='hard';
      row.push({k:q,x:n===1?.5:(j+.5)/n+(r()-.5)*.14,y:i+(n===1?0:(r()-.5)*.34),to:[],s:r()*1e9|0})}rows.push(row)});
  for(let i=0;i<rows.length-1;i++){const a=rows[i],b=rows[i+1];a.forEach((p,j)=>{const at=a.length===1?null:j/(a.length-1)*(b.length-1);if(at===null)b.forEach((_,q)=>p.to.push(q));else{p.to.push(Math.round(at));const o=clamp(Math.round(at)+(r()<.5?1:-1),0,b.length-1);if(!p.to.includes(o)&&r()<.6)p.to.push(o)}});
    b.forEach((_,q)=>{if(!a.some(p=>p.to.includes(q)))a[clamp(Math.round(b.length===1?0:q/(b.length-1)*(a.length-1)),0,a.length-1)].to.push(q)});a.forEach(p=>p.to.sort())}
  return rows}
function newRun(act,seed,meta={},endless=0){const r=Rng(seed);const R={act,reg:0,seed,deck:STARTERS[act].map(id=>({id})),items:[],coins:3,wax:3,map:null,at:[0,0],st:[],endless,n:0,won:0,rs:r.s};
  for(const id of meta.friends||[])if(!R.deck.some(e=>e.id===id))R.deck.push({id});if(meta.mine&&meta.mine.length){R.deck.push(copy(meta.mine[meta.mine.length-1]))}
  R.items.push(act?'dirhem':'kav');if(meta.gift)R.items.push('makas');region(R);return R}
const dice=(R,f)=>{const r=Rng(R.rs),v=f(r);R.rs=r.s;return v};
function region(R){R.map=dice(R,makeMap);R.at=[0,0];R.st=[[0,0]]}
const modeOf=R=>MODES[R.act];
const levelOf=(R,row,kind)=>{const e=R.endless,reg=R.endless?e-1:R.reg;return(e?4+reg*2.4:[0,2.4,2][R.act]+R.reg*[1.7,1.4,1][R.act])+row*.16+(kind==="hard"?1.2:0)};
const POOLKEY='abc';
function duelFor(R,node,row){return dice(R,r=>{const act=R.act,L=levelOf(R,row,node.k),mode=modeOf(R),rg=Rng(node.s);
  if(node.k==='boss'){const src=BOSS[act*3+R.reg],b=copy(src),k=b.sets.length;b.plans=b.sets.map((s,i)=>makePlan(rg,L*(.6+i*.08)+(k>2?-1:0),s,s[s.length-1]).map(a=>a));return{mode,plan:b.plans[0],boss:b,L,scale:[2,1,0][act]}}
  const th=rg.of(THEMES[POOLKEY[act]+(R.reg+1)]),start=[];if(rg()<.45){const l=rg.i(4);start.push(['foe',l,rg.of(['cam','kaya','cam'])]);if(rg()<.4)start.push(['me',(l+2)%4,'cira'])}
  const plan=makePlan(rg,L,th.k,th.top);if(R.endless>3)plan.forEach(a=>a.forEach(e=>{if(rg()<(R.endless-3)*.08)e.p=1+(R.endless>8?1:0);if(rg()<(R.endless-3)*.08)e.h=1}));return{mode,plan,start,L,scale:[2,1,0][act]}})}
/** Cards on offer. [rare] asks for one from the tales. */
function offer(R,n=3,rare=0,mine=[]){return dice(R,r=>{const all=Object.keys(CARD).filter(id=>CARD[id][6]<2),out=[];const c=all.filter(id=>!CARD[id][6]),q=all.filter(id=>CARD[id][6]===1);
  for(let i=0;i<n;i++){const from=rare?q:r()<.1+R.act*.05?q:c;let id;do{id=r.of(from)}while(out.some(o=>o.id===id));const e={id};if(!rare&&r()<.12){const s=r.of(Object.keys(SEAL).filter(k=>SEAL[k][0]>0));if(!CARD[id][5].includes(s))e.s=[s]}out.push(e)}
  if(mine.length&&r()<.3)out[r.i(n)]=copy(r.of(mine));return out})}
const COIN={card:2,rare:5,item:3};
/** Two cards sewn into one. */
function sew(a,b){const o={id:a.id,sw:b.id,p:(a.p||0)+(b.p||0),h:(a.h||0)+(b.h||0),s:[...new Set([...(a.s||[]),...(b.s||[])])]};const f=facts(o);if(f.s.length>4){const keep=f.s.slice().sort((x,y)=>SEAL[y][0]-SEAL[x][0]).slice(0,4);o.x=f.s.filter(k=>!keep.includes(k));o.s=o.s.filter(k=>keep.includes(k))}return o}
const sewable=e=>!e.sw&&!e.f&&!extra(e.id).talk;
/** Seals of [a] go over to [b]; [a] is spent. */
function press(a,b){const s=facts(a).s,o=copy(b),h=facts(b).s;o.x=(o.x||[]).filter(k=>!s.includes(k));o.s=[...(o.s||[]),...s.filter(k=>!h.includes(k))];while(facts(o).s.length>5)o.s.shift();return o}
