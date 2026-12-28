'use strict';
/* One night's walk: the paths, what waits on them, and what is carried along. Plain data, no drawing. */
const KINDS={start:t('Start','Başlangıç'),duel:t('A game','Oyun'),hard:t('Someone in the way','Yol kesen'),boss:t('The end of the path','Yolun sonu'),pick:t('Three cards','Üç kart'),ocak:t('Hearth','Ocak başı'),muhur:t('Seal stone','Mühür taşı'),terzi:t('Tailor','Terzi'),cerci:t('Peddler','Çerçi'),kuyu:t('Wishing well','Dilek kuyusu'),heybe:t('Saddlebag','Heybe'),bilmece:t('Riddle','Bilmece'),fal:t('Coffee reading','Kahve falı'),olay:t('Something on the road','Yolda bir şey'),asik:t('Knucklebones','Aşık oyunu'),adak:t('Vow tree','Adak ağacı'),demirci:t('Smith','Demirci'),han:t('Inn','Han'),aktar:t('Herbalist','Aktar')};
const ROWS=['start','duel','pick','ev','duel','ev','pick','duel','ev','duel','pick','ev','duel','ev','boss'];
const BAG=['ocak','muhur','terzi','cerci','kuyu','heybe','bilmece','fal','ocak','terzi','olay','olay','olay','olay','olay','asik','demirci','han','adak','aktar','aktar'];
/** The short way: one path, one evening. */
const SHORT=['start','duel','ev','pick','duel','ev','duel','ev','boss'];
const md=(R,k)=>(R.mods||[]).includes(k),MAXCHARM=12,vialRoom=R=>3+(R.charms.includes('raf')?2:0)+(md(R,'siseli')?2:0);
const AIRS=Object.keys(AIR);
function makeMap(r,R={}){const rows=[];let evs=[];const ev=()=>{if(!evs.length)evs=r.mix(BAG);return evs.pop()},rv=r.mix(RIVAL.map((_,i)=>i));let air0='';
  if(R.pass)return makePass(r);(R.mode==='kisa'?SHORT:ROWS).forEach((k,i)=>{const n=k==='start'||k==='boss'?1:i===1?2:2+r.i(2),row=[];const taken={};for(let j=0;j<n;j++){let q=k;if(k==='ev'){q=ev();for(let z=0;z<9&&taken[q];z++)q=ev();taken[q]=1}if(k==='pick'&&r()<.22)q=r.of(['heybe','kuyu','cerci','olay']);if(k==='duel'&&(i>4&&j===n-1&&r()<(R.heat>6?1:.75)||md(R,'yolkesen')))q='hard';
      const p={k:q,x:n===1?.5:(j+.5)/n+(r()-.5)*.14,y:i+(n===1?0:(r()-.5)*.34),to:[],s:r()*1e9|0};if(q==='hard')p.v=rv[(i+j)%rv.length];
      if(q==='duel'&&(R.heat>4||r()<(i<4?(R.act?.35:0):.5))){let a=r.of(AIRS);if(a===air0)a=r.of(AIRS);p.air=air0=a}if(q==='duel'&&md(R,'sisli'))p.air='sis';row.push(p)}rows.push(row)});
  weave(rows,r);return rows}
function weave(rows,r){for(let i=0;i<rows.length-1;i++){const a=rows[i],b=rows[i+1];a.forEach((p,j)=>{const at=a.length===1?null:j/(a.length-1)*(b.length-1);if(at===null)b.forEach((_,q)=>p.to.push(q));else{p.to.push(Math.round(at));const o=clamp(Math.round(at)+(r()<.5?1:-1),0,b.length-1);if(!p.to.includes(o)&&r()<.6)p.to.push(o)}});
    b.forEach((_,q)=>{if(!a.some(p=>p.to.includes(q)))a[clamp(Math.round(b.length===1?0:q/(b.length-1)*(a.length-1)),0,a.length-1)].to.push(q)});a.forEach(p=>p.to.sort())}}
/** Every host one after the other, with a breath in between. */
function makeRush(r){const rows=[[{k:'start',x:.5,y:0,to:[],s:1}],[0,1].map(j=>({k:'pick',x:.3+j*.4,y:1,to:[],s:r()*1e9|0}))];const all=[0,1,2,3,4,5,6,7,8].flatMap(b=>HOSTS(b/3|0,b%3).map((_,i)=>[b,i]));
  for(let a=0;a<3;a++){const l=r.mix(all.filter(q=>(q[0]/3|0)===a&&!(q[0]%3===2&&!q[1]))).concat([[a*3+2,0]]);l.forEach(q=>{rows.push([{k:'boss',x:.5,y:rows.length,to:[],s:r()*1e9|0,b:q}]);if(q[0]!==8)rows.push(r.mix(['ocak','cerci','terzi','muhur','demirci','heybe','aktar','pick','pick']).slice(0,3).map((k,j)=>({k,x:.2+j*.3,y:rows.length,to:[],s:r()*1e9|0})))})}
  weave(rows,r);return rows}
/** The last stretch: one night on the pass, with a choice of what to carry. */
function makePass(r){const rows=[[{k:'start',x:.5,y:0,to:[],s:1}],['han','ocak','aktar'].map((k,j)=>({k,x:.2+j*.3,y:1,to:[],s:r()*1e9|0})),['pick','muhur','cerci'].map((k,j)=>({k,x:.2+j*.3,y:2,to:[],s:r()*1e9|0})),[{k:'boss',x:.5,y:3,to:[],s:r()*1e9|0}]];weave(rows,r);return rows}
/** o: {bag, heat, mode} mode '' the story, 'day' one shared table a day, 'rush' all the hosts, 'secme' the same with a deck one picks, 'kisa' a single path, 'kura' a night with [mods]. */
function newRun(act,seed,meta={},endless=0,o={}){const r=Rng(seed),bag=BAGS.find(b=>b.id===o.bag);const own=bag&&bag.deck?bag.deck:STARTERS[act];
  const R={act,reg:0,seed,deck:own.map(e=>typeof e==='string'?{id:e}:copy(e)),items:[],coins:3,wax:(o.heat||0)>2?2:3,map:null,at:[0,0],st:[],endless,n:0,won:0,rs:r.s,charms:[],alt:[0,1,2].map(g=>{const n=HOSTS(act,g).length;return g===2&&!o.mode&&!endless&&!(meta.beat&&meta.beat[BOSS[act*3+2].id])?r.i(1):r.i(n)}),vials:[],mods:o.mods||[],heat:o.heat||0,mode:o.mode||'',flags:{},seen:[],vow:null,bag:o.bag||'yolcu'};
  if(bag&&bag.c)R.charms.push(bag.c);
  if(o.mode==='day'){R.deck=r.mix(Object.keys(CARD).filter(id=>!CARD[id][6])).slice(0,8).map(id=>({id}));R.deck.push({id:'kedi'},{id:'keci'});R.charms=r.mix(Object.keys(CHARM).filter(k=>(CHARM[k][2]||0)<2)).slice(0,2);R.coins=5}
  else{for(const id of meta.friends||[])if(!R.deck.some(e=>e.id===id))R.deck.push({id});if(meta.mine&&meta.mine.length)R.deck.push(copy(meta.mine[meta.mine.length-1]))}
  if(R.mods.includes('karisik'))R.deck=r.mix(Object.keys(CARD).filter(id=>CARD[id][6]<2)).slice(0,9).map(id=>({id}));if(R.mods.includes('zengin'))R.coins=20;if(R.mods.includes('tekpay'))R.wax=1;if(R.mods.includes('muskali'))R.charms.push(...r.mix(Object.keys(CHARM).filter(k=>(CHARM[k][2]||0)<2&&!R.charms.includes(k))).slice(0,3));
  if(o.mode==='secme'){R.deck=[];R.coins=8;R.rush=1;R.draft=10}if(o.mode==='kisa'){R.coins=6;R.charms.push(r.of(Object.keys(CHARM).filter(k=>(CHARM[k][2]||0)<2)))}
  if(o.mode==='rush'){R.charms.push(...r.mix(Object.keys(CHARM).filter(k=>(CHARM[k][2]||0)<2&&!R.charms.includes(k))).slice(0,2));R.coins=8;R.rush=1}
  R.items.push(act?'dirhem':'kav');if(meta.gift)R.items.push('kibrit');if(!endless||o.mode)R.vials.push(r.of(BREW));region(R);return R}
/** A walk saved by an earlier version lacks what came later. */
function mend(R){if(!R)return R;R.charms=R.charms||[];R.flags=R.flags||{};R.seen=R.seen||[];R.heat=R.heat||0;R.mode=R.mode||'';R.vials=R.vials||[];R.mods=R.mods||[];if(R.items.length>3)R.items.length=3;return R}
const dice=(R,f)=>{const r=Rng(R.rs),v=f(r);R.rs=r.s;return v};
function region(R){R.map=dice(R,r=>R.rush?makeRush(r):makeMap(r,R));R.at=[0,0];R.st=[[0,0]]}
const modeOf=R=>MODES[R.act];
const levelOf=(R,row,kind)=>{const e=R.endless,reg=R.endless?e-1:R.reg;return(e?5+reg*2.4:[1,5,5.2][R.act]+R.reg*[2,1.9,1.7][R.act])+row*.17+(kind==="hard"?1:0)+(R.heat>0?1:0)+(R.mode==='day'?2:0)};
const POOLKEY='abc';
const bossAt=(R,node)=>node.b?HOSTS(node.b[0]/3|0,node.b[0]%3)[node.b[1]]:hostOf(R);
const rivalAt=node=>node.k==='hard'&&node.v!==undefined?RIVAL[node.v]:null;
/** Everything newDuel wants to know about the game at a node. */
function duelFor(R,node,row){return dice(R,r=>{const act=R.act,mode=modeOf(R),rg=Rng(node.s),lead=[2,0,0][act]-(R.heat>3&&node.k==='boss'?1:0),more={charms:R.charms,air:node.air||'',heat:R.heat,scale:lead,vials:R.vials,mods:R.mods};
  if(node.k==='boss'){const b=copy(bossAt(R,node)),L=R.pass?13+R.heat*.4:node.b?4+node.b[0]*1.5:levelOf(R,row,node.k),k=b.sets.length;b.plans=b.sets.map((s,i)=>makePlan(rg,L*((act?1:.64)+i*.08)+(k>2?-1:0),s,s[s.length-1]));return{mode:R.pass?'wax':node.b?MODES[b.act]:mode,plan:b.plans[0],boss:b,L,...more}}
  const L=levelOf(R,row,node.k),v=rivalAt(node);
  if(v){const b={id:v.id,mask:v.id,n:v.n,rule:v.rule,sets:[v.k],rival:1};b.plans=[makePlan(rg,L-(v.id==='kahya'||v.id==='nisanci'?2:.6),v.k,v.k[v.k.length-1])];return{mode,plan:b.plans[0],boss:b,L,...more}}
  const th=rg.of(THEMES[POOLKEY[act]+(R.reg+1)]),start=[];if(rg()<.45){const l=rg.i(4);start.push(['foe',l,rg.of(['cam','kaya','cam'])]);if(rg()<.4)start.push(['me',(l+2)%4,'cira'])}
  const plan=makePlan(rg,L,th.k,th.top);if(R.endless>3)plan.forEach(a=>a.forEach(e=>{if(rg()<(R.endless-3)*.08)e.p=1+(R.endless>8?1:0);if(rg()<(R.endless-3)*.08)e.h=1}));return{mode,plan,start,L,...more}})}
/** Cards on offer. [rare] asks for one from the tales. */
function offer(R,n=3,rare=0,mine=[]){n+=(R.charms.includes('anahtar')?1:0)-(R.charms.includes('altindis')?1:0);if(md(R,'tekpay'))rare=1;n=Math.max(1,n);return dice(R,r=>{const all=Object.keys(CARD).filter(id=>CARD[id][6]<2),out=[];const c=all.filter(id=>!CARD[id][6]),q=all.filter(id=>CARD[id][6]===1);
  for(let i=0;i<n;i++){const from=rare?q:r()<.1+R.act*.05?q:c;let id;do{id=r.of(from)}while(out.some(o=>o.id===id));const e={id};if(!rare&&r()<.14){const s=r.of(Object.keys(SEAL).filter(k=>SEAL[k][0]>0));if(!CARD[id][5].includes(s))e.s=[s]}out.push(e)}
  if(mine.length&&r()<.3)out[r.i(n)]=copy(r.of(mine));return out})}
/** Charms not yet hanging from the table. */
const charmOffer=(R,n=3,heavy=0)=>dice(R,r=>{const l=r.mix(Object.keys(CHARM).filter(k=>!R.charms.includes(k)&&(CHARM[k][2]||0)<2)),h=r.mix(Object.keys(CHARM).filter(k=>!R.charms.includes(k)&&CHARM[k][2]===2));return heavy?[...h.slice(0,1),...l.slice(0,n-1)]:l.slice(0,n)});
/** Room for one more flask? */
const addVial=(R,k)=>{if(R.vials.length>=vialRoom(R))return false;R.vials.push(k||dice(R,r=>r()<.06?'sondamla':r()<.08?'unutma':r.of(BREW)));return true};
/** After a game: a flask now and then, sooner the longer there was none. */
function vialLuck(R){const c=md(R,'siseli')?1:.34+(R.dry||0)*.16;if(dice(R,r=>r())<c){R.dry=0;const n=R.vials.length;return addVial(R)?R.vials[n]:null}R.dry=(R.dry||0)+1;return null}
const COIN={card:2,rare:5,item:3,charm:7,vial:3};
const priceOf=(R,k)=>Math.max(1,COIN[k]+(R.heat>5?1:0)-(R.charms.includes('defter')?1:0));
/** Two cards sewn into one. */
function sew(a,b){const o={id:a.id,sw:b.id,p:(a.p||0)+(b.p||0),h:(a.h||0)+(b.h||0),s:[...new Set([...(a.s||[]),...(b.s||[])])]};if(a.r||b.r)o.r=Math.max(a.r||0,b.r||0);const f=facts(o);if(f.s.length>4){const keep=f.s.slice().sort((x,y)=>SEAL[y][0]-SEAL[x][0]).slice(0,4);o.x=f.s.filter(k=>!keep.includes(k));o.s=o.s.filter(k=>keep.includes(k))}return o}
const sewable=e=>!e.sw&&!e.f&&!extra(e.id).talk;
/** Seals of [a] go over to [b]; [a] is spent. */
function press(a,b){const s=facts(a).s,o=copy(b),h=facts(b).s;o.x=(o.x||[]).filter(k=>!s.includes(k));o.s=[...(o.s||[]),...s.filter(k=>!h.includes(k))];while(facts(o).s.length>5)o.s.shift();return o}
/** What the cards of the deck lived through in a game: who earned a name. */
function fame(R,D){const up=[];for(const i in D.tally){const e=R.deck[i],q=D.tally[i];if(!e)continue;e.k=(e.k||0)+q.f*2+q.w;const r=e.k>=30?2:e.k>=12?1:0;if(r>(e.r||0)){e.r=r;up.push(e)}}return up}
/** Those hired for a while go their way. */
function partWays(R){const gone=R.deck.filter(e=>e.go!==undefined&&--e.go<=0);R.deck=R.deck.filter(e=>!gone.includes(e));return gone}

// ------------------------------------------------------------------ promises and bets
const VOW={
 kisa:[t('Win 2 games in 7 turns or fewer','7 turda ya da daha önce 2 oyun kazan'),2,D=>D.turn<=7?1:0],
 temiz:[t('Win 2 games losing at most 2 cards in each','Her birinde en çok 2 kart kaybederek 2 oyun kazan'),2,D=>D.n.lost<=2?1:0],
 mum:[t('Win 3 games without shaving the candle','Mumdan pay kesmeden 3 oyun kazan'),3,D=>D.n.shave?0:1],
 agir:[t('Tip the scale 2 past its end, twice','Kantarı iki kez sınırın 2 ötesine geçir'),2,D=>D.scale-D.goal>=2?1:0],
 av:[t('Fell 18 cards','18 kart düşür'),18,D=>D.n.fell],
 az:[t('Win a game laying 7 cards or fewer','En çok 7 kart koyarak bir oyun kazan'),1,D=>D.n.laid<=7?1:0]};
const BET={
 hizli:[t('Win within 7 turns','7 tur içinde kazan'),D=>D.turn<=7],
 kesme:[t('Win without shaving the candle','Mumdan pay kesmeden kazan'),D=>!D.n.shave],
 saglam:[t('Win losing at most 2 cards','En çok 2 kart kaybederek kazan'),D=>D.n.lost<=2],
 tas:[t('Tip the scale 2 past its end','Kantarı sınırın 2 ötesine geçir'),D=>D.scale-D.goal>=2]};
const BETIN=2,BETOUT=6;

// ------------------------------------------------------------------ knucklebones: four bones, three throws, keep what you like
const BONE=[t('Belly','Çik'),t('Back','Tök'),t('Side','Alçı'),t('Ear','Tava')],BONEV=[1,3,4,6];
/** How good four bones are: all different beats four alike beats three beats two pairs beats the sum. */
function boneRank(b){const n=[0,0,0,0];b.forEach(x=>n[x]++);const s=b.reduce((a,x)=>a+BONEV[x],0),m=Math.max(...n);if(m===1)return[4,s,t('All four sides','Dört yüz')];if(m===4)return[3,s,t('Four alike','Dördü bir')];if(m===3)return[2,s,t('Three alike','Üçü bir')];if(n.filter(x=>x===2).length===2)return[1,s,t('Two pairs','İki çift')];return[0,s,t('Sum ','Toplam ')+s]}
const boneBeats=(a,b)=>{const x=boneRank(a),y=boneRank(b);return x[0]-y[0]||x[1]-y[1]};
/** How the innkeeper plays: keeps the start of the best thing he sees. */
function boneKeep(b){const n=[0,0,0,0];b.forEach(x=>n[x]++);if(boneRank(b)[0]>=3)return[1,1,1,1];if(n.filter(x=>x).length===3){const seen={};return b.map(x=>seen[x]?0:(seen[x]=1))}const k=n.indexOf(Math.max(...n));return b.map(x=>x===k?1:0)}
/** A riddle on the table: the bell can ring once, and it has to be enough. */
function setTable(z){const D=newDuel({mode:z.mode,deck:[],plan:[[]],seed:1,items:z.it||[]});Object.assign(D,{quiz:1,deck:[],side:0,hand:[],q:[null,null,null,null],ash:z.a||0,res:z.r||0,max:z.r||0,scale:z.v,lit:z.l,wick:z.w,tall:11,drew:true,ev:[],turn:3,first:false});D.me=z.m.map(e=>e?mk(D,{id:e}):null);D.foe=z.f.map(e=>e?mk(D,{id:e}):null);D.hand=z.h.map(e=>mk(D,{id:e}));D.me.concat(D.foe).forEach(c=>{if(c)c.age=1});return D}
/** Rings the bell on a riddle: true when the scale goes over. */
function ringTable(D){D.ev=D.ev||[];strikes(D,'me');D.over=D.scale>=D.goal?1:-1;return D.over>0}
