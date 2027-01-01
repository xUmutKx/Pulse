# bals.sh years size seeds...  sums up
y=$1;s=$2;shift 2;rm -f b_*.json;for i in "$@";do timeout 280 node bal.js $i $y $s > b_$i.json 2>b_$i.err & done;wait;cat b_*.err|head -5
node -e "
const fs=require('fs');const R=fs.readdirSync('.').filter(f=>/^b_\d+\.json$/.test(f)).map(f=>{try{return JSON.parse(fs.readFileSync(f))}catch(e){console.log('bad',f)}}).filter(Boolean);
for(const r of R)console.log(r.seed,'ms',r.ms,'max',r.mx,'units',r.units,'cities',r.cities,'realms',r.realms,'wars',r.wars,'dead',r.dead,'tech',r.techs.join());
const ks='human,elf,dwarf,orc,spore,saur,frost,fox,hill,ogre,goblin,catf,bird,tree,mer,turtf,frogf,pearl,emberk,crystf,shade,starf,clock,bonef'.split(',');const T=R[0].at.length;
const row=k=>[...Array(T)].map((_,t)=>R.reduce((s,r)=>s+(r.at[t][k]||0),0)/R.length);console.log('people'.padEnd(8),[...Array(T)].map((_,t)=>('y'+(t+1)*20).padStart(6)).join(''),' alive at end');
ks.map(k=>[k,row(k)]).sort((a,b)=>b[1][T-1]-a[1][T-1]).forEach(([k,v])=>console.log(k.padEnd(8),v.map(x=>x.toFixed(0).padStart(6)).join(''),'  ',R.filter(r=>(r.at[T-1][k]||0)>4).length+'/'+R.length,Object.entries(R.reduce((m,r)=>{for(const h in r.dth[k]||{})m[h]=(m[h]||0)+r.dth[k][h];return m},{})).sort((a,b)=>b[1]-a[1]).slice(0,6).map(a=>a.join(' ')).join(', ')));"
