'use strict';
// Puts benches, people, treasure, creatures and hazards into the finished rooms, and writes ../world.js
const fs=require('fs'),path=require('path');
const FOES={loam:['crawl','crawl','hop','gnat','shell'],comb:['crawl','gnat','guardlet','spit','mite'],mould:['puffer','hop','gnat','crawl','spit'],resin:['tar','charge','spit','mite','shell'],cistern:['skim','spit','crawl','drop','gnat'],
  thorn:['charge','sting','drop','spit','shell'],winter:['sting','frost','crawl','mite','hop'],archive:['louse','moth','moth','guardlet','drop'],queen:['guardlet','sting','moth','charge','spit']};
const FLY={gnat:1,sting:1,moth:1,frost:1,skim:1},CEIL={drop:1};
const GIFT={mole:'dash',puff:'claw',amber:'auger',dragon:'wing',registrar:'veil'};
// what lies in each region, best first. Numbers are charms
const LOOT={loam:['name','c1','heart','wire','notch','c2'],comb:['name','heart','soul','c3','notch'],mould:['name','c4','heart','c5','spell1','soul'],resin:['name','c6','heart','wire','notch','c7'],cistern:['name','c8','heart','c9','soul','c10'],
  thorn:['name','c11','heart','wire','notch','c12'],winter:['name','spell2','heart','c13','soul','c14'],archive:['name','c15','heart','wire','notch','heart'],queen:['name','c16','heart','soul','heart']};
function rle(g){let o='';const s=g.map(a=>a.join('')).join('');for(let i=0;i<s.length;){let j=i;while(j<s.length&&s[j]===s[i])j++;o+=(j-i>1?j-i:'')+s[i];i=j}return o}
exports.place=(w,U)=>{const{rnd,ri,pick,shuf,dirOf,T,SOLID,CH,CW}=U;const by={};w.rooms.forEach(r=>(by[r.reg]=by[r.reg]||[]).push(r));
  const doorPts=r=>r.doors.map(d=>d.s==='L'?[1,d.y]:d.s==='R'?[r.w*CW-1,d.y]:d.s==='U'?[d.x+2,3]:[d.x+2,r.h*CH-3]);
  for(const r of w.rooms){r.o=[];r.e=[];r.taken=[];
    r.stand=[...r.reach.nodes.values()].filter(n=>!n.c).map(n=>({x:Math.floor(n.x/T),y:Math.round((n.y+.02)/T)})).filter((n,i,a)=>a.findIndex(m=>m.x===n.x&&m.y===n.y)===i)}
  const solid=(r,x,y)=>{const c=r.g[y]&&r.g[y][x];return c&&SOLID[c]&&c!=='m'&&c!=='s'&&c!=='b'&&c!=='L'},air=(r,x,y)=>r.g[y]&&r.g[y][x]==='.';
  const flat=(r,n,hw,hh)=>{for(let i=-hw;i<=hw;i++){if(!solid(r,n.x+i,n.y))return 0;for(let j=1;j<=hh;j++)if(!air(r,n.x+i,n.y-j))return 0}return 1};
  const far=(r,x,y,d)=>doorPts(r).every(p=>Math.hypot(p[0]-x,p[1]-y)>d)&&r.taken.every(p=>Math.hypot(p[0]-x,(p[1]-y)*2)>(p[2]||4));
  const spot=(r,hw,hh,dd)=>{for(const dist of[dd||6,4,3])for(const w2 of[hw,Math.max(1,hw-1)]){const c=r.stand.filter(n=>flat(r,n,w2,hh)&&far(r,n.x,n.y,dist));if(c.length)return pick(c)}return null};
  const put=(r,k,hw,hh,arg,dd)=>{const n=spot(r,hw,hh,dd);if(!n)return 0;r.o.push([k,n.x+.5,n.y,arg===undefined?0:arg]);r.taken.push([n.x,n.y,hw+3]);return 1};
  const must=(rs,k,hw,hh,arg)=>{for(const r of rs)if(put(r,k,hw,hh,arg)){r.has=(r.has||0)+1;return r}throw Error('no place for '+k+' '+arg)};
  for(const reg in by){const rs=by[reg],Rg=w.R[reg];const plain=rs.filter(r=>!r.boss&&!r.after&&!r.closed).sort((a,b)=>a.depth-b.depth);
    // the gift behind a boss
    for(const t of Rg.tr){const g=GIFT[t.bs];if(g)must([t.L],'gift',2,4,g)}
    // benches: one near the way in, one near each hard boss
    if(reg==='comb'){const c=plain.find(r=>r.town);for(const[k,hw,a]of[['bench',2],['shop',2],['smith',2],['mapper',2,reg],['station',3]])must([c,...plain.filter(r=>r!==c)],k,hw,4,a);must([c,...plain],'elder',1,3)}
    else{must(plain.filter(r=>r.depth>=1),'mapper',2,3,reg);must(plain.filter(r=>r.depth>=(reg==='loam'?0:1)&&!r.has),'bench',2,3)}
    for(const t of Rg.tr)if(t.bs!=='pill'){const near=[t.Q,...plain.filter(r=>t.Q.links.some(l=>l.a===r||l.b===r))];if(!near.some(r=>r.o.some(o=>o[0]==='bench'))&&(t===Rg.tr[Rg.tr.length-1]||reg==='queen'))must(near.concat(plain.slice().reverse()),'bench',2,3)}
    if(['mould','cistern','archive','thorn','loam','winter'].includes(reg))must(plain.filter(r=>r.depth>=2&&!r.has).concat(plain),'station',3,4);
    // words on stones, and one still scene per region
    const mid=shuf(plain.slice()).sort((a,b)=>(a.has||0)-(b.has||0));must(mid,'scene',2,4,reg);for(let k=0;k<2;k++)must(shuf(mid.slice()).sort((a,b)=>(a.has||0)-(b.has||0)),'stone',1,3,k);
    // treasure: closed leaves first, then behind bosses, then dead ends, then the hardest corners
    const loot=LOOT[reg].slice();const closed=shuf(rs.filter(r=>r.closed)),aft=rs.filter(r=>r.after&&!GIFT[r.after]&&r.after!=='pill'&&r.after!=='guard'&&r.after!=='queen'),dead=shuf(plain.filter(r=>r.links.length===1&&!r.start));
    const seq=[...aft,...closed,...dead,...shuf(plain.filter(r=>r.links.length>1&&!r.start&&!r.town))];
    for(const it of loot){let r,c=[];while(!c.length){r=seq.shift();if(!r)throw Error('no room for '+it);
        for(const d of[3.5,2,0]){c=r.stand.filter(n=>air(r,n.x,n.y-1)&&air(r,n.x,n.y-2)&&far(r,n.x,n.y,d));if(c.length)break}}
      const dp=doorPts(r);const sc=n=>Math.min(...dp.map(p=>Math.hypot(p[0]-n.x,p[1]-n.y)))+(n.y<CH*r.h-6?5:0)+rnd()*4;c.sort((a,b)=>sc(b)-sc(a));r.o.push(['item',c[0].x+.5,c[0].y,it]);r.taken.push([c[0].x,c[0].y,3]);r.has=(r.has||0)+1}
    // pollen clots
    for(const r of rs)if(!r.boss){const k=r.closed?2:rnd()<.55?1:0;for(let i=0;i<k;i++){const n=spot(r,1,2,4);if(n){r.o.push(['clot',n.x+.5,n.y,ri(0,2)]);r.taken.push([n.x,n.y,2])}}}
    // creatures
    for(const r of rs){if(r.boss||r.town||r.o.some(o=>o[0]==='gift'))continue;let k=Math.round(r.w*r.h*1.25+rnd()*1.4)+(r.closed?0:0);if(r.o.some(o=>o[0]==='bench'||o[0]==='mapper'))k=Math.min(k,Math.floor(r.w*r.h*.6));if(r.start)k=1;
      for(let i=0,tr=0;i<k&&tr<60;tr++){const f=r.start?'crawl':pick(FOES[reg]);const W=r.w*CW,H=r.h*CH;
        if(FLY[f]){const x=ri(4,W-5),y=ri(4,H-6);let ok=far(r,x,y,8);for(let a=-2;a<=2&&ok;a++)for(let b=-2;b<=1;b++)if(!air(r,x+a,y+b)){ok=0;break}if(!ok)continue;r.e.push([f,x+.5,y]);r.taken.push([x,y,4]);i++}
        else if(CEIL[f]){const x=ri(5,W-6);let y=-1;for(let j=3;j<H-6;j++)if(air(r,x,j)&&solid(r,x,j-1)&&air(r,x,j+1)&&air(r,x,j+2)&&air(r,x,j+3)){y=j;break}if(y<0||!far(r,x,y,6))continue;r.e.push([f,x+.5,y]);r.taken.push([x,y,4]);i++}
        else{const c=r.stand.filter(n=>flat(r,n,2,3)&&far(r,n.x,n.y,8));if(!c.length){tr+=9;continue}const n=pick(c);r.e.push([f,n.x+.5,n.y]);r.taken.push([n.x,n.y,5]);i++}}
      // the region's own trouble
      if(reg==='resin'||reg==='thorn')for(let i=0;i<r.w*r.h;i++){const c=r.stand.filter(n=>flat(r,n,1,4)&&far(r,n.x,n.y,6));if(!c.length)break;const n=pick(c);
        if(reg==='thorn'){r.o.push(['vine',n.x+.5,n.y,ri(0,3)]);r.taken.push([n.x,n.y,4])}
        else{let y=n.y-1;while(y>0&&air(r,n.x,y))y--;if(n.y-y>4&&solid(r,n.x,y)){r.o.push(['drip',n.x+.5,y+1,ri(0,3)]);r.taken.push([n.x,n.y,3])}}}}}
  // handles for latched doors
  for(const r of w.rooms)for(const d of r.doors)if(d.l.gate==='L'&&d.l.from===r)r.o.push(['lever',d.s==='L'?4.6:r.w*CW-4.6,d.y,r.doors.indexOf(d)]);
  const out=w.rooms.map(r=>({i:r.id,r:r.reg,x:r.x,y:r.y,w:r.w,h:r.h,g:rle(r.g),d:r.doors.map(d=>[d.s,d.s==='L'||d.s==='R'?d.y:d.x,d.to.id,d.to.doors.findIndex(q=>q.l===d.l),d.l.gate,d.l.from===r?1:0]),e:r.e,o:r.o,...(r.boss?{b:r.boss,ar:r.arena}:{}),...(r.start?{st:1}:{}),...(r.town?{tn:1}:{}),...(r.closed?{cl:r.closed}:{})}));
  const st=w.rooms.find(r=>r.start),sp=spot(st,2,3,8)||st.stand[0];
  fs.writeFileSync(path.join(__dirname,'../world.js'),"'use strict';\n// made by _build/worldgen.js, checked by _build/check.js; do not edit by hand\nconst WORLD={start:["+st.id+','+(sp.x+.5)+','+sp.y+'],rooms:[\n'+out.map(o=>JSON.stringify(o)).join(',\n')+"\n]};\nif(typeof module!=='undefined')module.exports=WORLD;\n");
  console.log('world.js',fs.statSync(path.join(__dirname,'../world.js')).size,'items',out.reduce((n,r)=>n+r.o.filter(o=>o[0]==='item').length,0),'creatures',out.reduce((n,r)=>n+r.e.length,0))};
