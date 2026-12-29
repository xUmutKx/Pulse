// A sensible player: looks through every way to play the throw, re-rolls when the turn falls short, buys what would have raised its last turns.
module.exports=`
const Bot={
 plan(S){const T=S.T,seen=new Set();let best=null,bv=-1e9,n=0;const need=T.target-T.score,seq=[];
  const val=E=>{let v=E.total;const dz=0;let s=Math.min(v,need*1.05)+(v>need?need*.2:0);let r=0;for(let p=1;p<25;p++)if(T.own[p]===1)r++;const pos=(E.g*.03-r*.012-T.own[25]*.05)*Math.min(need,T.target)*.3;return s+pos+E.c*need*.004};
  const go=(depth)=>{if(n>Bot.max)return;const key=T.own.join()+T.kbar+'|'+T.dice.map(d=>d.u).join('')+(T.bonus?T.bonus.n:'')+(S.mk?T.pos.join():'');if(seen.has(key))return;seen.add(key);n++;
   const l=legal(S);if(!mustPlay(S)||!l.length){const E=evaluate(S,true);const v=val(E);if(v>bv){bv=v;best={seq:seq.slice(),v,total:E.total}}}
   const ks=new Set();for(const m of l){const q=S.men[m.i],k=m.from+'_'+m.to+'_'+m.d+m.b+(q.m||'')+(q.s||'')+(q.e||'');if(ks.has(k))continue;ks.add(k);play(S,m);seq.push(m);go(depth+1);seq.pop();undo(S)}};
  S.mk=S.men.some(m=>m.m||m.s||m.e);go(0);delete S.mk;return best},
 turn(S){const T=S.T;let b=Bot.plan(S);for(let g=0;g<6&&T.rer>0;g++){const need=T.target-T.score,left=T.rolls;if(b.total>=need)break;if(b.total>=need/(left+1)*1.15&&left>0)break;
   const used=new Set(b.seq.filter(m=>!m.b).map(m=>m.d));let idx=T.dice.map((d,j)=>j).filter(j=>!used.has(j)&&!T.dice[j].gone);if(!idx.length||b.total<need/(left+1)*.5)idx=T.dice.map((d,j)=>j).filter(j=>!T.dice[j].gone);if(T.rer>1&&left>0&&T.rused>=S.base.rer-1&&b.total>need/(left+1)*.7)break;
   if(!reroll(S,idx))break;b=Bot.plan(S)}
  for(const m of b.seq)play(S,m);const snap=Bot.snap(S);S.snaps=(S.snaps||[]).concat([snap]).slice(-4);const R=commit(S);if(!R)throw new Error('commit refused');return R},
 snap(S){return JSON.parse(JSON.stringify(S.T))},
 worth(S,boxes){const T0=S.T,b0=S.boxes;S.boxes=boxes;let n=1;for(const s of S.snaps||[]){S.T=s;const m=s.boss;s.boss=null;const E=evaluate(S,true);s.boss=m;n+=Math.log(1+E.total)}S.T=T0;S.boxes=b0;return n/((S.snaps||[]).length||1)},
 fit(S,it){const D=BOX[it.k],b={k:it.k,id:-9,ed:it.ed||null,n:D.init};const m=D.mod||{};let base=Bot.worth(S,S.boxes),v=Bot.worth(S,S.boxes.concat([b]))-base;if(D.init!==undefined&&D.end)v*=1.35;v+=(m.roll||0)*.22+(m.rer||0)*.1+(m.dice||0)*.3+(m.play||0)*.4+(m.dbl||0)*.12;if(D.again)v+=.0;if(D.won)v+=S.night<4?.18:.03;if(D.copy)v+=.1;if(/1 in/.test(D.d))v+=.15;if(D.flag==='luck')v+=.05;return v*(Bot.love&&Bot.love===it.k?100:1)},
 low(S){let bi=-1,bv=1e9;S.boxes.forEach((b,i)=>{if(b.stick||(Bot.love&&b.k===Bot.love))return;const v=Bot.worth(S,S.boxes)-Bot.worth(S,S.boxes.filter(q=>q!==b));if(v<bv){bv=v;bi=i}});return[bi,bv]},
 useAll(S){for(let g=0;g<12&&S.items.length;g++){let done=false;for(let i=0;i<S.items.length;i++){const it=S.items[i],sel=Bot.sel(S,it);if(!sel)continue;if(use(S,i,sel)===true){done=true;break}}if(!done)break}},
 sel(S,it){if(it.t==='cup')return{};const D=TRICK[it.k];const pl=S.men.map((m,i)=>[m,i]).filter(q=>!q[0].m).map(q=>q[1]);if(D.mat){const l=pl.slice(0,D.men);return l.length?{men:l}:null}if(D.seal){const l=S.men.map((m,i)=>i).filter(i=>!S.men[i].s);return l.length?{men:[l[0]]}:null}if(it.k==='mcopy'){const g=S.men.findIndex(m=>m.m&&m.s);const h=g>=0?g:S.men.findIndex(m=>m.m);return h>=0&&pl.length?{men:[pl[0],h]}:null}if(it.k==='ring')return{men:S.men.map((m,i)=>i).filter(i=>!S.men[i].s).slice(0,3)};
  if(it.k==='die'){const j=S.dice.findIndex(d=>d.k==='plain');return j>=0?{dice:[j]}:null}if(it.k==='dcopy'){const j=S.dice.findIndex(d=>d.k==='plain'),g=S.dice.findIndex(d=>d.k!=='plain');return j>=0&&g>=0?{dice:[j,g]}:null}if(it.k==='cast'){const g=S.dice.findIndex(d=>DIE[d.k].r>1);return g>=0?{dice:[g]}:null}if(D.box)return S.boxes.length===1&&!S.boxes[0].stick?{box:0}:null;if(it.k==='moonbox')return S.base.roll>4?{}:null;if(it.k==='money')return S.coins>8?{}:null;if(it.k==='rarebox')return S.coins<8?{}:null;return{}},
 shop(S){const say=Bot.stats;Bot.useAll(S);for(let g=0;g<40;g++){
   if(S.pack){Bot.pack(S);continue}
   let did=false;for(let i=0;i<S.shop.items.length;i++){const it=S.shop.items[i];if(!it)continue;const c=costOf(S,it);if(it.t==='box'){let v=Bot.fit(S,it);if(say&&!it.x){it.x=1;say.offer(it.k,v,S.night)}if(!canPay(S,c)){if(S.boxes.length&&v>.35){const[l,lv]=Bot.low(S);if(l>=0&&v>lv+.25&&S.coins+sellOf(S,S.boxes[l])>=c&&S.boxes.length>=slots(S)){sellBox(S,l);did=true;break}}continue}
      if(S.boxes.length<slots(S)){if(v>.02||S.boxes.length<3){if(buy(S,i)===true){if(say)say.buy(it.k);did=true;break}}}else{const[l,lv]=Bot.low(S);if(l>=0&&v>lv+.12){sellBox(S,l);if(buy(S,i)===true&&say)say.buy(it.k);did=true;break}}}
     else if(it.t==='die'){const j=S.dice.findIndex(d=>d.k==='plain');if(j>=0&&canPay(S,c)&&S.coins-c>=(S.night>2?8:2)){buy(S,i,j);did=true;break}}
     else if(canPay(S,c)&&S.items.length<tray(S)&&S.coins-c>=(S.boxes.length<4?6:3)){const ok=it.t==='cup'?(S.fc[it.k]||0)>S.st.turn*.12||it.k==='step':1;if(ok){buy(S,i);Bot.useAll(S);did=true;break}}}
   if(did)continue;const spare=S.boxes.length<slots(S)?5:S.night>3?12:16;
   const cr=price(S,10);if(S.rgt&&S.coins-cr>=(S.boxes.length>3?0:6)){buyRight(S);continue}
   const pi=S.shop.packs.findIndex(p=>p&&(S.boxes.length<slots(S)||p.t!=='box'));if(pi>=0&&S.coins-packCost(S,S.shop.packs[pi])>=(S.boxes.length<3?2:spare-5)){if(openPack(S,pi))continue}
   if(S.coins-freshCost(S)>=(S.boxes.length<4&&S.night<3?6:S.night>5?12:25)&&S.shop.n<12){refresh(S);continue}
   break}},
 pack(S){const K=S.pack;if(K.t==='box'){let b=-1,bv=-1e9;K.cards.forEach((c,i)=>{const v=Bot.fit(S,c);if(Bot.stats)Bot.stats.offer(c.k,v,S.night);if(v>bv){bv=v;b=i}});if(S.boxes.length>=slots(S)){const[l,lv]=Bot.low(S);if(l>=0&&bv>lv+.1)sellBox(S,l);else return skipPack(S)}if(Bot.stats)Bot.stats.buy(K.cards[b].k);if(!takePack(S,b))skipPack(S);return}
  if(K.t==='cup'){let b=0,bv=-1;K.cards.forEach((c,i)=>{const v=(S.fc[c.k]||0)*FIG[c.k].lh+(c.k==='step'?S.st.turn*.5:0);if(v>bv){bv=v;b=i}});if(!takePack(S,b,undefined,{}))skipPack(S);return}
  if(K.t==='die'){const j=S.dice.findIndex(d=>d.k==='plain');if(j<0||!takePack(S,0,j))skipPack(S);return}
  if(K.t==='man'){const j=S.men.findIndex(m=>!m.m&&!m.s&&!m.e);if(j<0||!takePack(S,0,j))skipPack(S);return}
  for(let i=0;i<K.cards.length;i++){const sel=Bot.sel(S,K.cards[i]);if(sel&&takePack(S,i,undefined,sel))return}skipPack(S)},
 max:900,love:null,stats:null,
 run(o){const S=newRun(o);for(let g=0;g<3000;g++){if(S.phase==='pick'){startTable(S)}else if(S.phase==='play'){Bot.useAll(S);Bot.turn(S)}else if(S.phase==='pay')cashOut(S);else if(S.phase==='shop'){if(Bot.each)Bot.each(S);Bot.shop(S);goOn(S);if(S.night>(o.upto||8))break}else if(S.phase==='won'){if(o.endless){endless(S)}else break}else if(S.phase==='lost')break;if(g===2999)throw new Error('stuck '+S.seed)}return S}
};`;
