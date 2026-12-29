// node _test/prog.js [size] [seeds] : is everything from wood to the seven-headed one within reach? Digs out from the start with what can be made so far, nothing else.
const L=require('./load.js')(["core","data","gen","foes","world","hero","fight","town"],"genWorld,T,TL,TI,IT,IL,RC,ANY,BIO,BI,FL,BOSS,NPC,NL,wakeWorld,LOOT,layerOf,SOLID,FISH,HERB,CROP,LIQ,set:w=>{G=w}");
const size=+process.argv[2]||0,n=+process.argv[3]||20;let bad=0;
for(let s=1;s<=n;s++){const g=L.genWorld({size,seed:'p'+s});let r;while(!(r=g.next()).done);const w=r.value;L.set(w);const log=[];const H=w.h,have={},stations=new Set(['']);let pick=26,axe=30,ham=0,bosses=new Set(),steps=0;const got=(k,c)=>{if(L.IT[k])have[k]=(have[k]||0)+(c||1)};
 // reach: every block that can be dug to
 let seen,cnt;const flood=()=>{seen=new Uint8Array(w.w*H);cnt={};const st=[w.spawn[0]*H+w.spawn[1]-1];seen[st[0]]=1;const layers={},bio={};while(st.length){const i=st.pop(),x=i/H|0,y=i%H,k=w.tile[i],q=L.TL[k];if(k){if(q.by==='x'){cnt[q.k]=(cnt[q.k]||0)+1;continue}const pw=q.by==='a'?axe:q.by==='h'?Math.max(ham,0):pick;if(q.need>pw){if(L.SOLID[k])continue}else cnt[q.k]=(cnt[q.k]||0)+1}const l=L.layerOf(w,y);layers[l]=(layers[l]||0)+1;if(l<=3)bio[L.BIO[w.bio[x]].k]=1;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const X=x+a,Y=y+b;if(X<3||Y<3||X>w.w-4||Y>H-6)continue;const j=X*H+Y;if(!seen[j]){seen[j]=1;st.push(j)}}}return{layers,bio}};
 const have2=(k,c)=>{const A=L.ANY[k]||[k];let t=0;for(const a of A)t+=have[a]||0;return t>=c};
 for(let round=0;round<60;round++){const{layers,bio}=flood();let ch=false;const add=(k,c)=>{if(L.IT[k]&&(have[k]||0)<c){have[k]=c;ch=true}};
  for(const k in cnt){const q=L.TL[L.T[k]];if(q.d)add(q.d,cnt[k]);if(q.grass)add('dirt',999);if(q.tree){add('wood',999);add('resin',30);add('apple',10)}if(k==='weed'){add('fibre',99);L.CROP&&L.CROP.forEach&&L.CROP.forEach(c=>{add(c[0],20);add(c[0]+'s',20)})}if(k==='herb')L.HERB.forEach(c=>{add(c[0],30);add(c[0]+'s',9)});if(k==='gglow')add('moss',20);if(k==='soul')add('soulbit',20);if(k==='basalt')add('sulfur',20);if(k==='ice')add('icecore',20);if(k==='egg'){for(const z of['duskspear','ongcrow','hook','warband','sagebead','quiver'])add(z,1);add('duskore',cnt[k]*3)}if(k==='urn'){add('bottle',30);add('rope',99)}}
  for(const[i,c]of w.chests)if(seen[i])for(const z of c||[])if(z)add(z[0],Math.max(z[1],(have[z[0]]||0)));
  // beasts of the places reached
  const at=z=>{if(z==='sky')return true;if(z==='water'||z==='red'||z==='frost'||z==='raid')return true;if(/^L/.test(z))return layers[+z[1]]>300;if(z==='blight')return bio.blight;const m=z.match(/^c?[dn]:(.*)|^c:(.*)/);return m?bio[m[1]||m[2]]:false};
  for(const f of L.FL)if((!f.hard||bosses.has('kemikhan'))&&f.at.some(at))for(const[k,p,a,b]of f.drops)if(p>=.02)add(k,p>.2?60:6);for(const f of L.FL)if(f.give&&f.at.some(at))add(f.give,20);
  L.FISH.forEach(f=>{if(!f[4]||bio[f[4]])add(f[0],20)});add('stardust',60);add('worm',30);
  // folk who may sell (coin is no hindrance)
  for(const q of L.NL)if(q.k!=='nomad'){w.flags.met=1;let ok=false;try{ok=q.need({...w,npc:[1,2,3,4,5,6,7,8],flags:{...w.flags,bombed:1,rich:1,fished:1,gearfound:1,...Object.fromEntries([...bosses].map(b=>['dead:'+b,1])),...Object.fromEntries(Object.keys(have).map(k=>['got:'+k,1]))}})}catch(e){}if(ok)for(const z of q.shop){const[k,,f]=z.split(':');if(!f||bosses.has(f))add(k,99)}}
  for(const k of['bench','furnace','anvil','altar','loom','still','pot','sawmill','moonanvil','emberforge','skyloom','shaman','tinker'])0;
  for(let i=0;i<3;i++)for(const r of L.RC)if((!r.st||stations.has(r.st))&&r.need.every(([k,c])=>have2(k,c))){if(!have[r.out]||have[r.out]<r.n){ch=true}have[r.out]=Math.max(have[r.out]||0,L.IT[r.out].max>1?99:1)}
  for(const q of L.TL)if(q.station&&!stations.has(q.station)&&(cnt[q.k]||L.IL.some(it=>it.tile===q.id&&have[it.k]))){stations.add(q.station);ch=true}
  for(const k in have){const it=L.IT[k];if(it.pick>pick){pick=it.pick;ch=true;log.push(k)}if(it.axe>axe)axe=it.axe;if(it.ham>ham)ham=it.ham}
  if(!ch||round%2)for(const k in L.BOSS){if(bosses.has(k))continue;const b=L.BOSS[k],it=L.IL.find(i=>i.boss===k);const pl=b.place;const ok=it&&have[it.k]&&(pl==='night'||pl==='sky'||(pl==='snow'&&bio.snow)||(pl==='blight'&&bio.blight)||/^L/.test(pl)&&layers[+pl[1]]>300);if(ok){bosses.add(k);ch=true;log.push('*'+k);for(const[d,p,a,c]of b.drops)add(d,Math.max(a*3,p>=.3?a:0));if(k==='kemikhan'){w.flags['dead:kemikhan']=1;L.wakeWorld(w)}break}}
  if(!ch)break}
 const all=Object.keys(L.BOSS).length,miss=L.IL.filter(i=>!have[i.k]).map(i=>i.k);const ok=bosses.size===all&&have.sevenshard;if(!ok)bad++;if(s<=2||!ok)console.log(s,ok?'ok':'STUCK',log.join(' '),'| never within reach:',miss.length,miss.slice(0,60).join(' '))}
console.log((n-bad)+'/'+n+' worlds can be finished')
