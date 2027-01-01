/* A duel: three streets, six rounds. Everything that happens is one step of a walk, so the page can show it step by step and a rival can think it through in an instant. */
const Rules=(()=>{const cap=L=>L.id==='market'&&L.on?3:4;let uid=1;
  const make=k=>({k,b:0,u:uid++,m:0});
  const shuffle=(l,R=Math.random)=>{l=l.slice();for(let i=l.length-1;i>0;i--){const j=Math.floor(R()*(i+1));[l[i],l[j]]=[l[j],l[i]]}return l};
  function start(deckA,deckB,places){const all=Object.keys(PLACE),pl=places||shuffle(all).slice(0,3),w=shuffle([-1,1,1,-1,0]);w.push([-1,0,1][Math.floor(Math.random()*3)]);const D={r:1,w,st:pl.map(id=>({id,on:false,s:[[],[]]})),p:[deckA,deckB].map(d=>({deck:shuffle(d),hand:[],more:0,drift:0}))};D.st[0].on=true;for(const p of D.p)for(let i=0;i<4;i++)p.hand.push(make(p.deck.pop()));return D}
  const copy=D=>({r:D.r,w:D.w.slice(),st:D.st.map(L=>({id:L.id,on:L.on,s:L.s.map(s=>s.map(c=>({...c})))})),p:D.p.map(p=>({deck:[],hand:p.hand,more:p.more,drift:p.drift}))});
  const matches=(D,i)=>D.r+D.p[i].more;
  const has=(L,i,k)=>L.s[i].some(c=>c.k===k&&!c.f);
  /** What a card gives where it lies now. f: still face down. */
  function light(D,l,i,c){if(c.f)return 0;const L=D.st[l],d=CARD[c.k];let v=d.p+c.b;if(L.on){if(L.id==='bakery'&&d.c<3)v++;if(L.id==='tower'&&d.c>4)v+=3;if(L.id==='tannery')v--}for(const o of L.s[i])if(o!==c&&o.k==='lantern'&&!o.f)v++;for(const q of[l-1,l+1])if(D.st[q])for(const o of D.st[q].s[i])if(o.k==='lighthouse'&&!o.f)v++;return Math.max(0,v)}
  const sum=(D,l,i)=>D.st[l].s[i].reduce((n,c)=>n+light(D,l,i,c),0);
  const lead=D=>{let n=0,z=0;for(let l=0;l<3;l++){const d=sum(D,l,0)-sum(D,l,1);n+=Math.sign(d);z+=d}return n?Math.sign(n):Math.sign(z)};
  const dim=(D,l,i,c,n)=>{if(has(D.st[l],i,'umbrella'))return false;c.b-=n;return true};
  function*lit(D,l,i,c){const L=D.st[l],me=L.s[i],foe=L.s[1-i],times=L.on&&L.id==='theatre'?2:1;for(let n=0;n<times;n++){const k=c.k;let hit=null;
      if(k==='owl')D.p[i].next=(D.p[i].next||0)+1,hit=[];else if(k==='cat'){if(foe.some(o=>o.r===D.r)){c.b+=3;hit=[c]}}else if(k==='teapot'){hit=me.filter(o=>o!==c&&!o.f);for(const o of hit)o.b++}else if(k==='rooster'){c.b+=D.r;hit=[c]}
      else if(k==='bucket'){let b=null;for(const o of foe)if(!o.f&&(!b||light(D,l,1-i,o)>light(D,l,1-i,b)))b=o;if(b&&dim(D,l,1-i,b,3))hit=[b]}else if(k==='vane'){D.w[D.r-1]=-D.w[D.r-1]||0;hit=[];yield{e:'turn'};continue}
      else if(k==='accordion'){c.b+=2*D.p[i].drift;hit=D.p[i].drift?[c]:null}else if(k==='fireworks'){hit=[];D.st.forEach((q,m)=>{if(m!==l)for(const o of q.s[i])if(!o.f){o.b++;hit.push(o)}})}else if(k==='comet'){hit=[];D.st.forEach((q,m)=>{for(const o of q.s[1-i])if(!o.f&&dim(D,m,1-i,o,1))hit.push(o)})}
      if(hit&&hit.length)yield{e:'fx',c,hit,bad:k==='bucket'||k==='comet'}}}
  /** One round, from two plans [[card, street], …]. */
  function*round(D,plans){const first=lead(D)<0?1:0;for(const i of[0,1])for(const[c,l]of plans[i]){c.f=1;c.r=D.r;D.st[l].s[i].push(c);const h=D.p[i].hand,q=h.findIndex(o=>o.u===c.u);if(q>=0&&D.p[i].deck)D.p[i].hand=h.filter((_,n)=>n!==q)}
    yield{e:'down'};for(const i of[first,1-first])for(const[c,l]of plans[i]){c.f=0;yield{e:'lit',c,i,l};yield*lit(D,l,i,c)}
    yield*close(D)}
  function*close(D){const wnd=D.w[D.r-1];if(wnd){const moves=[];for(const i of[0,1])for(const l of wnd>0?[1,0]:[1,2]){const A=D.st[l],B=D.st[l+wnd];if(!B)continue;if(A.on&&A.id==='arcade'||B.on&&B.id==='arcade'||has(A,0,'anchor')||has(A,1,'anchor')||has(A,i,'umbrella'))continue;for(const c of A.s[i].slice()){if(!CARD[c.k].w||B.s[i].length>=cap(B)||c.g===D.r)continue;c.g=D.r;A.s[i].splice(A.s[i].indexOf(c),1);B.s[i].push(c);c.m++;D.p[i].drift++;if(c.k==='moth')c.b+=2;if(c.k==='kite')for(const o of B.s[i])if(o!==c)o.b++;if(B.on&&B.id==='bridge')c.b+=2;moves.push(c)}}
      // those in the last street, toward which the wind blows, stay where they are
      yield{e:'wind',dir:wnd,moves}}
    let ch=[];D.st.forEach((L,l)=>{for(const i of[0,1]){for(const c of L.s[i])if(c.k==='candle'&&CARD.candle.p+c.b>0&&!has(L,i,'umbrella')){c.b--;ch.push(c)}if(L.on&&L.id==='well'&&L.s[i].length){const c=L.s[i][L.s[i].length-1];c.b++;ch.push(c)}if(L.on&&L.id==='station'&&D.r===4&&L.s[i].length<cap(L)){const c=make('spark');L.s[i].push(c);ch.push(c)}}});if(ch.length)yield{e:'after',hit:ch}}
  function next(D){D.r++;for(const p of D.p){p.more=p.next||0;p.next=0;if(p.deck.length&&p.hand.length<7)p.hand.push(make(p.deck.pop()))}if(D.r<=3)D.st[D.r-1].on=true}
  const run=g=>{for(const _ of g);};
  /** The rival weighs up to a few hundred ways to spend the matches. */
  function think(D,i,noise){const H=D.p[i].hand,M=matches(D,i),plans=[[]],go=(n,left,plan,room)=>{if(plans.length>420)return;for(let q=n;q<H.length;q++){const d=CARD[H[q].k];if(d.c>left)continue;for(let l=0;l<3;l++)if(room[l]>0){const r=room.slice();r[l]--;const p=[...plan,[H[q],l]];plans.push(p);go(q+1,left-d.c,p,r)}}};go(0,M,[],D.st.map(L=>cap(L)-L.s[i].length));
    let best=null,m=-1e9;const soft=1.800+(6-D.r)*1.700;for(const p of plans){const E=copy(D),q=[[],[]];q[i]=p.map(([c,l])=>[{...c},l]);const u=uid;run(round(E,q));uid=u;let v=0;for(let l=0;l<3;l++){const d=sum(E,l,i)-sum(E,l,1-i);v+=1/(1+Math.exp(-d/soft))+d*.002}const used=p.reduce((n,[c])=>n+CARD[c.k].c,0);v+=used*.012*(D.r<6)+(Math.random()-.5)*noise;if(v>m){m=v;best=p}}return best}
  const result=D=>{let a=0,b=0,z=0;for(let l=0;l<3;l++){const d=sum(D,l,0)-sum(D,l,1);if(d>0)a++;if(d<0)b++;z+=d}return a>b?1:b>a?-1:Math.sign(z)};
  return{start,copy,matches,light,sum,round,next,think,result,cap,make,run,shuffle}})();
