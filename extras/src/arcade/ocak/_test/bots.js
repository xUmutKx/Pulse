/* Bots that play the rules without a screen.  node bots.js <what> ...
   first: a plain player from nothing, several runs in a row with what the gold buys;  maps: all maps; heroes: all heroes; weapons: share of blows */
const fs=require('fs'),path=require('path'),vm=require('vm'),dir=path.join(__dirname,'..');
const src=['px.js','mon1.js','mon2.js','heroes.js','data.js','maps.js','sim.js'].map(f=>fs.readFileSync(path.join(dir,f),'utf8')).join('\n').replace(/'use strict';/g,'');
const X=vm.runInThisContext('(function(){'+src+'\nreturn{Sim,MON,MONL,HERO,HEROL,WPN,WPNL,CHM,CHML,CUPL,UPG,upCost,MAP,MAPL,FREE,GOAL,foeHp}})()');
const DT=1/30;
/* a plain player: walks round the crowd towards sparks, now and then slow to see; takes mostly what he has already */
function play(o,skill=.6){const G=X.Sim({len:20,have:{w:new Set(X.FREE.w),c:new Set(X.FREE.c)},cupl:X.FREE.u,upg:{},seed:1,vw:270,vh:560,...o});let ax=0,ay=0,th=0,peak=0,rr=o.seed*9301%233280;const rnd=()=>(rr=(rr*9301+49297)%233280)/233280;let n=0,cpu=0,tick=0;const lim=o.till||(o.len||20)*60+70;const log=[];
  while(!G.over&&G.t<lim){if(G.ask){const a=G.ask;if(a.k==='level'){let b=0,bs=-1;a.opts.forEach((q,i)=>{const evoc=q.k==='c'&&G.w.some(w=>X.WPN[w.id].ch===q.id);let s=rnd()*(1.6-skill)+(q.lv>1?.55:G.w.length+G.c.length<8?.4:.2)+(q.k==='w'?.35:.12)+(evoc?.5*skill:0);if(s>bs){bs=s;b=i}});G.choose(b)}else if(a.k==='cup')G.choose(Math.floor(rnd()*a.opts.length));else G.choose(0);continue}
    th-=DT;if(th<=0){th=.16+.2*(1-skill)*rnd();let bx=0,by=0,bs=-1e9;for(let i=0;i<13;i++){const a=i/12*6.283,c=i===12?0:Math.cos(a),s=i===12?0:Math.sin(a);let v=i===12?-.6:0;const px=G.x+c*34,py=G.y+s*34;for(const f of G.foes){const d=Math.hypot(f.x-px,f.y-py)-f.r;if(d<76)v-=(76-Math.max(0,d))**2/2600*(f.d/8)*(d<14?2.4:1)}for(const e of G.es){const d=Math.hypot(e.x+e.vx*.35-px,e.y+e.vy*.35-py);if(d<22)v-=1.6*skill}for(const h of G.hz){const d=Math.hypot(h.x-px,h.y-py);if(d<h.r+8)v-=2.4*skill}
          let near=1e9;for(const g of G.gems){const d=Math.hypot(g.x-px,g.y-py);if(d<near)near=d}if(near<220)v+=(220-near)/220*1.5;for(const g of G.items){const d=Math.hypot(g.x-px,g.y-py);if(d<260)v+=(260-d)/260*(g.k==='chest'?3:g.k==='bread'&&G.hp<G.stat.max*.7?3:.6)}v+=(c*ax+s*ay)*.3+(rnd()-.5)*(1.2-skill);
          if(G.map.by&&Math.abs(py)>G.map.by-40)v-=2;if(G.map.bx&&Math.abs(px)>G.map.bx-40)v-=2;if(G.terr(px,py)===3)v-=6;const wx=G.x+c*20,wy=G.y+s*20;if(i!==12&&G.free&&!G.free(wx,wy))v-=1.2;if(v>bs){bs=v;bx=c;by=s}}ax=bx;ay=by}
    const t0=o.time?process.hrtime.bigint():0n;G.step(DT,ax,ay);if(o.time){const c=Number(process.hrtime.bigint()-t0)/1e6;cpu+=c;tick++;peak=Math.max(peak,c)}G.ev.length=0;n=Math.max(n,G.foes.length);if(o.log&&G.t>log.length*60)log.push(Math.floor(G.t/60)+':L'+G.lvl+' hp'+Math.round(G.hp)+' f'+G.foes.length+' k'+G.kills)}
  return{t:G.t,win:G.win,lvl:G.lvl,kills:G.kills,gold:Math.round(G.gold),foes:n,evos:G.evos.length,w:G.w,c:G.c,G,cpu:cpu/tick,peak,log,secret:G.secret}}
const mm=t=>Math.floor(t/60)+':'+String(Math.floor(t%60)).padStart(2,'0');
const med=a=>a.slice().sort((x,y)=>x-y)[a.length>>1];
const upTo=k=>{const u={};for(const q of X.UPG)if(!['cu','rr','sk','bn'].includes(q[0]))u[q[0]]=Math.min(q[5],Math.round(q[5]*k));if(k<.6){u.am=0;u.rv=0}return u};
module.exports={X,play,mm,med,upTo};
if(require.main===module){const what=process.argv[2]||'first',N=+(process.argv[3]||5);
  if(what==='first')for(const k of[0,.3,.6,1]){const r=[];for(let s=1;s<=N;s++)r.push(play({hero:X.HEROL[(s-1)%3===2?3:(s-1)%3],map:'bozkir',seed:s*77,upg:upTo(k)}));console.log('upgrades',k,'|',r.map(q=>mm(q.t)+(q.win?'*':'')+' L'+q.lvl+' k'+q.kills+' g'+q.gold+' e'+q.evos).join(' | '))}
  if(what==='log'){const r=play({hero:process.argv[4]||'elif',map:process.argv[5]||'bozkir',seed:+(process.argv[3]||3),upg:upTo(+(process.argv[6]||0)),log:1,time:1});console.log(r.log.join('\n'));console.log(mm(r.t),r.win,'step ms',r.cpu.toFixed(3),'peak',r.peak.toFixed(1),'most',r.foes);console.log(r.w.map(w=>w.id+w.lv+(w.evo?'E':'')+' '+Math.round(w.dmg)).join(', '),r.c.map(c=>c.id+c.lv).join(' '))}
}
