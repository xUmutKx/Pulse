/* A duel: three streets, six rounds. Everything that happens is one step of a walk, so the page can show it step by step and a rival can think it through in an instant. */
const Rules=(()=>{let uid=1;
  /** Room for one side in a street: a lit key of the other side shuts it. */
  const base=L=>L.on?L.id==='market'?3:L.id==='park'?2:4:4;
  const cap=(L,i)=>{const b=base(L);if(i===undefined)return b;return L.s[1-i].some(c=>c.k==='key'&&!c.f)?Math.min(b,L.s[i].length):b};
  const make=k=>({k,b:0,u:uid++,m:0});
  const shuffle=(l,R=Math.random)=>{l=l.slice();for(let i=l.length-1;i>0;i--){const j=Math.floor(R()*(i+1));[l[i],l[j]]=[l[j],l[i]]}return l};
  /** o.gale: the wind never rests. o.more: matches the second side has over in round 1. */
  function start(deckA,deckB,places,o={}){const all=Object.keys(PLACE),pl=places||shuffle(all).slice(0,3);let w;if(o.gale)w=Array.from({length:6},()=>Math.random()<.5?-1:1);else{w=shuffle([-1,1,1,-1,0]);w.push([-1,0,1][Math.floor(Math.random()*3)])}
    const D={r:1,w,st:pl.map(id=>({id,on:false,s:[[],[]]})),p:[deckA,deckB].map(d=>({deck:shuffle(d),hand:[],more:0,drift:0}))};D.p[1].more=o.more||0;D.st[0].on=true;for(const p of D.p)for(let i=0;i<4;i++)p.hand.push(make(p.deck.pop()));return D}
  const copy=D=>({r:D.r,w:D.w.slice(),st:D.st.map(L=>({id:L.id,on:L.on,s:L.s.map(s=>s.map(c=>({...c})))})),p:D.p.map(p=>({deck:[],hand:p.hand,more:p.more,drift:p.drift,next:p.next}))});
  /** Turn the table round, so that side 1 sits where side 0 sat (two people on one phone). */
  const flip=D=>{D.p.reverse();for(const L of D.st)L.s.reverse()};
  const matches=(D,i)=>D.r+D.p[i].more;
  const has=(L,i,k)=>L.s[i].some(c=>c.k===k&&!c.f);
  /** What a card gives where it lies now. f: still face down. */
  function light(D,l,i,c){if(c.f)return 0;const L=D.st[l],d=CARD[c.k];let v=d.p+c.b;
    if(L.on){const id=L.id;if(id==='bakery'&&d.c<3)v++;if(id==='tower'&&d.c>4)v+=3;if(id==='tannery')v--;if(id==='fair'&&(d.c===3||d.c===4))v+=2;if(id==='pier'&&d.w)v++}
    for(const o of L.s[i])if(o!==c&&o.k==='lantern'&&!o.f)v++;for(const o of L.s[1-i])if(o.k==='bear'&&!o.f)v--;
    for(const q of[l-1,l+1])if(D.st[q])for(const o of D.st[q].s[i])if(o.k==='lighthouse'&&!o.f)v++;
    for(const M of D.st)for(const o of M.s[i])if(o!==c&&o.k==='moon'&&!o.f)v++;return Math.max(0,v)}
  const sum=(D,l,i)=>D.st[l].s[i].reduce((n,c)=>n+light(D,l,i,c),0);
  const lead=D=>{let n=0,z=0;for(let l=0;l<3;l++){const d=sum(D,l,0)-sum(D,l,1);n+=Math.sign(d);z+=d}return n?Math.sign(n):Math.sign(z)};
  const TOUGH=new Set(['hedgehog','rhino']);
  const dim=(D,l,i,c,n)=>{if(has(D.st[l],i,'umbrella')||TOUGH.has(c.k))return false;c.b-=n;return true};
  const brightest=(D,l,i,n=1)=>D.st[l].s[i].filter(o=>!o.f).sort((a,b)=>light(D,l,i,b)-light(D,l,i,a)).slice(0,n);
  const all=(D,i)=>D.st.flatMap((L,l)=>L.s[i].filter(o=>!o.f).map(o=>[o,l]));
  const BAD=new Set(['bucket','comet','fox','thunder','tiger','dragon']);
  /** "When lit". Each returns the cards it touched; {turn} when it changed the wind, {move} when the card rode away. */
  const FX={
    owl:(D,l,i)=>{D.p[i].next=(D.p[i].next||0)+1;return[]},
    cat:(D,l,i,c,me,foe)=>{if(foe.some(o=>o.r===D.r)){c.b+=3;return[c]}},
    teapot:(D,l,i,c,me)=>{const h=me.filter(o=>o!==c&&!o.f);for(const o of h)o.b++;return h},
    rooster:(D,l,i,c)=>{c.b+=D.r;return[c]},
    bucket:(D,l,i)=>{const[b]=brightest(D,l,1-i);if(b&&dim(D,l,1-i,b,3))return[b]},
    vane:D=>{D.w[D.r-1]=-D.w[D.r-1]||0;return{turn:1}},
    foghorn:D=>{D.w[D.r-1]=0;return{turn:1}},
    accordion:(D,l,i,c)=>{c.b+=2*D.p[i].drift;return D.p[i].drift?[c]:null},
    fireworks:(D,l,i)=>{const h=[];D.st.forEach((q,m)=>{if(m!==l)for(const o of q.s[i])if(!o.f){o.b++;h.push(o)}});return h},
    comet:(D,l,i)=>{const h=[];D.st.forEach((q,m)=>{for(const o of q.s[1-i])if(!o.f&&dim(D,m,1-i,o,1))h.push(o)});return h},
    mouse:(D,l,i,c,me)=>{if(me.length===1){c.b+=3;return[c]}},
    frog:(D,l,i,c)=>{if(!D.w[D.r-1]){c.b+=3;return[c]}},
    sparrow:(D,l,i,c)=>{if(l===2){c.b+=2;return[c]}},
    clover:(D,l,i,c,me,foe)=>{const n=me.length+foe.length-1;c.b+=n;return n?[c]:null},
    clock:(D,l,i,c)=>{if(D.r>=5){c.b+=3;return[c]}},
    horse:(D,l,i,c)=>{if(sum(D,l,1-i)>sum(D,l,i)){c.b+=4;return[c]}},
    bell:(D,l,i,c,me)=>{const h=me.filter(o=>o!==c&&o.r===D.r&&!o.f);for(const o of h)o.b++;return h},
    parrot:(D,l,i,c)=>{const[b]=brightest(D,l,1-i),v=b?light(D,l,1-i,b)-light(D,l,i,c):0;if(v>0){c.b+=v;return[c]}},
    mirror:(D,l,i,c)=>{const[b]=brightest(D,l,i,2).filter(o=>o!==c),v=b?light(D,l,i,b)-light(D,l,i,c):0;if(v>0){c.b+=v;return[c]}},
    fox:(D,l,i,c,me,foe)=>{const f=foe.filter(o=>!o.f),b=f[f.length-1];if(b&&dim(D,l,1-i,b,2))return[b]},
    gramophone:(D,l,i,c)=>{let n=0;for(let q=0;q<3;q++)if(sum(D,q,i)>sum(D,q,1-i))n++;c.b+=2*n;return n?[c]:null},
    bicycle:(D,l,i,c,me,foe)=>{if(!foe.length){c.b+=3;return[c]}},
    tram:(D,l,i,c)=>{const here=sum(D,l,i)-sum(D,l,1-i);let to=-1,m=1e9;for(const q of[l-1,l+1]){const L=D.st[q];if(!L||cap(L,i)-L.s[i].length<1)continue;const d=sum(D,q,i)-sum(D,q,1-i);if(d<m){m=d;to=q}}if(to<0||m>=here)return null;const A=D.st[l].s[i];A.splice(A.indexOf(c),1);D.st[to].s[i].push(c);return{move:to}},
    tent:(D,l,i,c)=>{const n=Math.min(5,all(D,1-i).length);c.b+=n;return n?[c]:null},
    grinder:(D,l,i)=>{const h=all(D,i).filter(([o])=>o.m>0).map(([o])=>o);for(const o of h)o.b++;return h},
    piano:(D,l,i,c)=>{const h=all(D,i).filter(([o])=>o!==c&&o.r===D.r).map(([o])=>o);for(const o of h)o.b++;return h},
    ferris:(D,l,i,c)=>{const n=all(D,i).length-1;c.b+=n;return n?[c]:null},
    bus:(D,l,i,c,me)=>{const h=me.filter(o=>o!==c&&!o.f);for(const o of h)o.b+=2;return h},
    thunder:(D,l,i,c,me,foe)=>foe.filter(o=>!o.f&&dim(D,l,1-i,o,2)),
    carousel:(D,l,i,c)=>{const n=D.p[0].drift+D.p[1].drift;c.b+=n;return n?[c]:null},
    dragon:(D,l,i,c,me)=>{const h=me.filter(o=>o!==c&&!o.f);for(const o of h)o.b--;return h},
    tiger:(D,l,i)=>brightest(D,l,1-i,2).filter(o=>dim(D,l,1-i,o,2))};
  function*lit(D,l,i,c){const L=D.st[l],times=L.on&&L.id==='theatre'?2:L.on&&L.id==='library'?0:1,f=FX[c.k];if(!f)return;
    for(let n=0;n<times;n++){const me=D.st[l].s[i],foe=D.st[l].s[1-i],q=f(D,l,i,c,me,foe);if(!q)continue;if(q.turn){yield{e:'turn'};continue}if(q.move!==undefined){l=q.move;yield{e:'fx',c,hit:[c]};continue}if(q.length)yield{e:'fx',c,hit:q,bad:BAD.has(c.k)}}}
  /** One round, from two plans [[card, street], …]. */
  function*round(D,plans){const first=lead(D)<0?1:0;for(const i of[0,1])for(const[c,l]of plans[i]){c.f=1;c.r=D.r;D.st[l].s[i].push(c);const h=D.p[i].hand,q=h.findIndex(o=>o.u===c.u);if(q>=0&&D.p[i].deck)D.p[i].hand=h.filter((_,n)=>n!==q)}
    yield{e:'down'};for(const i of[first,1-first])for(const[c]of plans[i]){c.f=0;const l=D.st.findIndex(L=>L.s[i].includes(c));yield{e:'lit',c,i,l};yield*lit(D,l,i,c)}
    yield*close(D)}
  function*close(D){const wnd=D.w[D.r-1];if(wnd){const moves=[];for(const i of[0,1])for(const l of wnd>0?[1,0]:[1,2]){const A=D.st[l],B=D.st[l+wnd];if(!B)continue;if(A.on&&A.id==='arcade'||B.on&&B.id==='arcade')continue;const held=has(A,0,'anchor')||has(A,1,'anchor')||has(A,i,'umbrella'),mill=A.on&&A.id==='mill';
        for(const c of A.s[i].slice()){const d=CARD[c.k];if(!(d.w||mill&&c.k!=='whale')||held&&c.k!=='zeppelin'||B.s[i].length>=cap(B,i)||c.g===D.r)continue;c.g=D.r;A.s[i].splice(A.s[i].indexOf(c),1);B.s[i].push(c);c.m++;D.p[i].drift++;
          if(c.k==='moth')c.b+=2;if(c.k==='stork')c.b+=3;if(c.k==='pigeon')D.p[i].next=(D.p[i].next||0)+1;if(c.k==='kite')for(const o of B.s[i])if(o!==c)o.b++;if(c.k==='gull'){const[b]=brightest(D,l+wnd,1-i);if(b)dim(D,l+wnd,1-i,b,2)}if(B.on&&B.id==='bridge')c.b+=2;moves.push(c)}}
      // those in the last street, toward which the wind blows, stay where they are
      yield{e:'wind',dir:wnd,moves}}
    const ch=[];D.st.forEach((L,l)=>{for(const i of[0,1]){for(const c of L.s[i]){if(c.f)continue;const k=c.k;if(k==='candle'&&CARD.candle.p+c.b>0&&!has(L,i,'umbrella')){c.b--;ch.push(c)}if(k==='snail'||k==='firefly'||k==='cricket'&&wnd){c.b++;ch.push(c)}if(k==='cuckoo'&&D.r===6){c.b+=5;ch.push(c)}}
      if(L.on&&L.id==='well'&&L.s[i].length){const c=L.s[i][L.s[i].length-1];c.b++;ch.push(c)}if(L.on&&L.id==='chimney'){const[b]=brightest(D,l,i);if(b&&dim(D,l,i,b,1))ch.push(b)}if(L.on&&L.id==='station'&&D.r===4&&L.s[i].length<cap(L,i)){const c=make('spark');L.s[i].push(c);ch.push(c)}}});if(ch.length)yield{e:'after',hit:ch}}
  function next(D){D.r++;for(const p of D.p){p.more=p.next||0;p.next=0;if(p.deck.length&&p.hand.length<7)p.hand.push(make(p.deck.pop()))}if(D.r<=3)D.st[D.r-1].on=true}
  const run=g=>{for(const _ of g);};
  /** The rival weighs up to a few hundred ways to spend the matches. */
  function think(D,i,noise){const H=D.p[i].hand,M=matches(D,i),plans=[[]],go=(n,left,plan,room)=>{if(plans.length>420)return;for(let q=n;q<H.length;q++){const d=CARD[H[q].k];if(d.c>left)continue;for(let l=0;l<3;l++)if(room[l]>0){const r=room.slice();r[l]--;const p=[...plan,[H[q],l]];plans.push(p);go(q+1,left-d.c,p,r)}}};go(0,M,[],D.st.map(L=>cap(L,i)-L.s[i].length));
    let best=null,m=-1e9;const soft=1.800+(6-D.r)*1.700;for(const p of plans){const E=copy(D),q=[[],[]];q[i]=p.map(([c,l])=>[{...c},l]);const u=uid;run(round(E,q));uid=u;let v=0;for(let l=0;l<3;l++){const d=sum(E,l,i)-sum(E,l,1-i);v+=1/(1+Math.exp(-d/soft))+d*.002}const used=p.reduce((n,[c])=>n+CARD[c.k].c,0);v+=used*.012*(D.r<6)+(Math.random()-.5)*noise;if(v>m){m=v;best=p}}return best}
  const result=D=>{let a=0,b=0,z=0;for(let l=0;l<3;l++){const d=sum(D,l,0)-sum(D,l,1);if(d>0)a++;if(d<0)b++;z+=d}return a>b?1:b>a?-1:Math.sign(z)};
  return{start,copy,flip,matches,light,sum,round,next,think,result,cap,make,run,shuffle}})();
