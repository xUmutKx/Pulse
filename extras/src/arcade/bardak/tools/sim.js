/* How long does it take? node tools/sim.js [pours a second in the first ten minutes] [later]. Buys whatever pays itself back soonest. */
const fs=require('fs'),path=require('path'),rd=f=>fs.readFileSync(path.join(__dirname,'..',f),'utf8');
const A=+process.argv[2]||4,B=+(process.argv[3]??1);
new Function('A','B','console',rd('data.js')+rd('data2.js')+rd('core.js')+`
const T=s=>Math.floor(s/3600)+'h'+String(Math.floor(s/60)%60).padStart(2,'0')+'m'+String(Math.floor(s%60)).padStart(2,'0');
let s=0,ta=0,ng=45,wait=0,long=0,lastBuy=0,first=S.h.map(()=>0),seen={};const dt=.25;
for(;s<6*3600;s+=dt){const r=s<600?A:B;ta+=r*dt;S.cps=base();while(ta>=1){ta--;gain(perTap());S.taps++;Brew.tap()}Brew.tick(dt);Luck.tick(dt);gain(now()*dt);
 if(s>ng){ng=s+(has('g1')?75:115);S.g++;const g=gift((s*7.13)%1);if(g==='order')gain(order());else Luck[g]=g==='crowd'?40:g==='hands'?15:40}
 let best=null,bp=1/0;const q=(c,d,f,n)=>{const p=c/Math.max(1e-9,S.cps+.5)+c/Math.max(1e-9,d);if(p<bp){bp=p;best={c,f,n}}};
 HELP.forEach((h,i)=>{if(i===0||S.h[i-1]>0||S.all>h.cost*.5)q(cost(i),each(i),()=>buy(i),'+'+h.id)});
 for(const u of offered()){if(u.g==='help')q(u.cost,S.h[u.i]*each(u.i),()=>take(u),u.n[0]);else q(u.cost*1.5,S.cps*.15+(u.id[0]==='t'?r*perTap()*.5:0),()=>take(u),u.n[0])}
 if(best&&S.n>=best.c&&best.f()){if(s-lastBuy>long){long=s-lastBuy}lastBuy=s;S.h.forEach((n,i)=>{if(n&&!first[i]){first[i]=1;console.log(T(s),'first',HELP[i].id,'cps',fmt(base(),1),'all',fmt(S.all),'longest wait so far',Math.round(long)+'s')}})}
 for(const m of AIMS)if(!seen[m[0]]&&!m[4]&&m[3](S)){seen[m[0]]=s}
}
console.log('6h',S.h.join(' '),'cps',fmt(base()),'all',fmt(S.all),'longest wait',Math.round(long),'betterments',Object.keys(S.u).length+'/'+UPS.length);console.log(Object.entries(seen).map(([k,v])=>k+' '+T(v)).join('  '));`)(A,B,console);
