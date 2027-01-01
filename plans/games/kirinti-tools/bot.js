const H=require('./h.js');const fs=require('fs');const g=H(844,390,2,'en');g.run(1);g.btn('t0');g.x('globalThis.P0=paint;paint=()=>{}');
g.x(`globalThis.need=()=>{const A=AIMS[S.aim];if(!A)return null;
 const w=k=>S.works.find(q=>q.k===k),want={},add=(c)=>{for(const k in c)want[k]=Math.max(want[k]||0,c[k])};
 const plan=(k,n)=>{ if(S.inv[k]>=n)return true; const d=n-S.inv[k];
   for(const wk in WORKS){const i=WORKS[wk].make.findIndex(m=>m.o&&m.o[k]);if(i<0||!w(wk))continue;const b=w(wk),q=b.q.filter(x=>x.r===i).reduce((a,x)=>a+x.n,0),m=WORKS[wk].make[i],left=Math.ceil(d/m.o[k])-q;if(k==='coal'&&S.obj.some(o=>o.k==='coalrock'))break;if(left<=0)return true;if(isFree(m.i)){queue(b,i,left);return false}for(const z in m.i)if(!plan(z,m.i[z]))return false;return false}
   if(H.job)return false;const src=Object.keys(THINGS).filter(t=>THINGS[t].give[k]);let b=null,bd=1e9;for(const o of S.obj)if(src.includes(o.k)){const q=Math.hypot(o.x*16-H.x,o.y*16-H.y);if(q<bd){bd=q;b=o}}if(b)order({o:b});else {const o=nearest('any',H.x,H.y,999);if(o)order({o})}return false};
 globalThis.plan=plan;
 if(S.power<12){for(const k in FOOD)if(S.inv[k]){eat(k);break}}
 if(S.star){const k=Object.keys(SKILLS).find(k=>!S.skill[k]&&canLearn(k));if(k&&S.aim>=5)learn(k)}
 const build=k=>{for(const c in WORKS[k].cost)if(!plan(c,WORKS[k].cost[c]))return;for(let t=0;t<400;t++){const x=13+Math.random()*13|0,y=11+Math.random()*11|0;if(spot(k,x,y)){place(k,x,y);return}}};
 const make=(wk,i)=>{const m=WORKS[wk].make[i],b=w(wk);if(b.q.some(q=>q.r===i))return;if(isFree(m.i)){queue(b,i,1);return}for(const z in m.i)if(!plan(z,m.i[z]))return};
 const a=S.aim;if(a===0)plan('wood',S.inv.wood+1);else if(a===1)plan('stone',99);else if(a===2)build('kiln');else if(a===3)make('kiln',0);else if(a===4){if(S.inv.berry)eat('berry');else plan('berry',1)}else if(a===5)plan('wood',999);else if(a===6)plan('fibre',99);else if(a===7)build('bench');else if(a===8)make('bench',1);else if(a===9)make('kiln',1);else if(a===10)make('kiln',2);else if(a===11)build('mint');else if(a===13)make('bench',2);else if(a===15)build('well');else if(a===17)make('bench',3);
 else{const n=[1,2,3,4].find(n=>!S.land.includes(n));if(S.inv.coin>=LANDS[n].cost)buy(n);else make('mint',0)}}`);
let a=-1,t=0,ta=0;const marks=[];
for(let i=0;i<4*60*150;i++){g.x('need()');g.run(.25,1/20);t+=.25;const s=g.x('S.aim');if(t-ta>900)break;if(s!==a){a=s;ta=t;console.log((t/60).toFixed(1)+' min aim',a,g.x('AIMS[S.aim]?AIMS[S.aim].n[0]:"ALL"'),'lv',g.x('S.level'),'power',g.x('S.power|0'),'obj',g.x('S.obj.length'),g.x('JSON.stringify(S.inv)').replace(/"\w+":0,?/g,''));if([8,12,15].includes(a)){g.x('tuck()');fs.writeFileSync('/tmp/save'+a+'.json',g.store['kirinti.v1'])}}if(a>=g.x('AIMS.length')){g.x('tuck()');break}}
g.x('paint=P0');g.run(.3);g.shot('/tmp/end.png');fs.writeFileSync('/tmp/save.json',g.store['kirinti.v1']);
console.log(t,g.x('JSON.stringify({h:[H.x,H.y],way:H.way,job:H.job,panel:UI.panel,ghost:UI.ghost,pw:S.power,sw:H.sw,now:NOW})'));
if(g.x('S.aim')<18){console.log(g.x('"need "+(need(),JSON.stringify(H.job)+JSON.stringify(H.way))'));for(let i=0;i<12;i++){g.run(.1,1/20);console.log(g.x('JSON.stringify([H.x|0,H.y|0,H.way,H.job])'))}
console.log(g.x('(()=>{let s="";const a=H.x/16|0,b=H.y/16|0;for(let y=b-3;y<=b+3;y++){for(let x=a-4;x<=a+4;x++){const o=OCC[y*GW+x];s+=x===a&&y===b?"@":!ground(x*16+8,y*16+8)?"~":!o?".":WORKS[o.k]?"W":solidR(o)?"O":"t"}s+="\\n"}return s})()'));}
if(g.x('S.aim')<18)console.log(g.x('(()=>{const r=[];for(let d=0;d<12;d+=2){const x=H.x+d,y=H.y;r.push([d,canStand(x,y,H.x,H.y),ground(x-3,y),ground(x+3,y),ground(x,y+2),ground(x,y-2)])}r.push(S.obj.filter(o=>Math.hypot(o.x*16+8-H.x,o.y*16+10-H.y)<26).map(o=>[o.k,o.x,o.y,Math.hypot(o.x*16+8-H.x,o.y*16+10-H.y)]));r.push([KEYS.size,STICK,S.works.map(w=>[w.k,w.x,w.y])]);return JSON.stringify(r)})()'));
if(g.x('S.aim')<18)console.log(g.x('need(),JSON.stringify([H.job,H.job&&way(H.x,H.y,H.job.o.x*16+8,H.job.o.y*16+8,.9,1),S.inv,S.works])'),g.x('(()=>{let s="";for(let y=0;y<GH;y++){for(let x=0;x<GW;x++){const o=OCC[y*GW+x];s+=!ground(x*16+8,y*16+8)?"~":!o?".":WORKS[o.k]?"W":solidR(o)?"O":"t"}s+="\\n"}return s})()'));
