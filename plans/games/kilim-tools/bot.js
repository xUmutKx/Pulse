const C=require('/home/claude/pulse/extras/src/arcade/kilim/core.js');
function play(b,lv,skill){const G=C.newRun(b,lv);let B=null,T=0;const ev=()=>{};
 while(T<3600){T+=.1;if(G.due){const o=C.offer(G);G.tr.push(o[Math.floor(Math.random()*o.length)]);G.due--}
  for(let n=G.bag.length-1;n>=0;n--){const i=G.bag[n];if(i&&C.worth(i)>C.worth(G.gear[i.slot])*1.02)C.wear(G,n)}
  if(!B){const S=C.stats(G);for(let n=0;n<G.hand.length;n++){const k=G.hand[n];if(['nest','burr','wolf'].includes(k)&&G.hp<S.hp*.5)continue;const l=[];for(let x=0;x<C.MW;x++)for(let y=0;y<C.MH;y++)if(C.can(G,k,x,y)){let s=Math.random();if(skill){if(G.land[C.key(16-x,y)]===k)s+=2;if(k==='peak')for(const[a,c]of[[1,0],[0,1],[-1,0],[0,-1]])if(G.land[C.key(x+a,y+c)]==='peak')s+=1}l.push([s,x,y])}if(l.length){l.sort((a,b)=>b[0]-a[0]);C.lay(G,n,l[0][1],l[0][2]);n--}}
   B=C.walk(G,.1,ev)}
  else{const r=C.blow(G,B,.1);B.ev.length=0;if(r==='lost')return{r:'lost'+(B.boss?'B':''),G,T};if(r==='won'){C.spoils(G,B);if(B.boss)return{r:'win',G,T};B=null}}}return{r:'time',G,T}}
for(const[nm,b]of[['none',{}],['mid',{kitchen:1,smith:1,dye:1}],['more',{kitchen:2,smith:2,dye:2,watch:1,loom:1}],['all',{kitchen:3,smith:3,dye:3,watch:2,loom:2}]])for(const lv of[0,1,2]){const r=[];for(let i=0;i<40;i++)r.push(play(b,lv,1));const c={};r.forEach(q=>c[q.r]=(c[q.r]||0)+1);const av=f=>(r.reduce((n,q)=>n+f(q),0)/r.length).toFixed(1);console.log(nm,lv,JSON.stringify(c),'lap',av(q=>q.G.lap),'min',av(q=>q.T/60),'weave',av(q=>q.G.weave),'res',av(q=>q.G.res.wool),av(q=>q.G.res.dye),av(q=>q.G.res.silver),'lvl',av(q=>q.G.lvl))}
