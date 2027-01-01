/* Plays the house without a screen: node _test/bot.js [level] [days] */
const fs=require('fs'),vm=require('vm'),path=require('path');const d=path.join(__dirname,'..');
global.navigator||={};const ctx={console,Math,JSON,Date,navigator:{language:'en'}};vm.createContext(ctx);
vm.runInContext(fs.readFileSync(d+'/data.js','utf8')+fs.readFileSync(d+'/sim.js','utf8')+';this.Sim=Sim;this.ROOMS=ROOMS;this.JOBS=JOBS;this.WHO=WHO',ctx);
const{Sim,ROOMS,JOBS}=ctx,lv=+(process.argv[2]??1),days=+(process.argv[3]||40);
const S=Sim.fresh(lv);S.ev=[];Sim.Crowd.reset(S);let jobs=[],left=0,cuts=0;const smart=process.argv[4]!=='dumb';
function think(){const A=Sim.act;
 for(const r of S.rooms)if(!r.w&&Sim.ready(S,r)&&['off','flat'].includes(ROOMS[r.k].g)){const o=Sim.offers(S,r).map(w=>({w,g:Sim.goal(S,r,w)+w.rent/30-near(r,w)}));o.sort((a,b)=>b.g-a.g);A.rent(S,r,smart?o[0].w:o[Math.floor(Math.random()*o.length)].w)}
 const[P,W]=Sim.caps(S);let p=0,w=0;for(let h=0;h<24;h++){const l=Sim.load(S,h+.5);p=Math.max(p,l[0]);w=Math.max(w,l[1])}
 const pend=k=>S.rooms.some(r=>r.k===k&&!Sim.ready(S,r)),b=k=>{const l=Sim.places(S,k);if(!l.length)return 0;if(S.money>=ROOMS[k].cost+150){const q=l[0];A.build(S,k,q[0],q[1])}return 1};
 if(p>P-3&&!pend('power')){if(b('power'))return}if(w>W-3&&!pend('pump')){if(b('pump'))return}
 if(S.job>0&&!S.rooms.some(r=>r.k==='tea')){if(b('tea'))return}if(Sim.let(S).length>4+10*S.rooms.filter(r=>r.k==='clean').length){if(b('clean'))return}
 if(S.rooms.filter(r=>r.w&&r.wait>4).length>1&&S.rooms.filter(r=>r.k==='motor').length<3){if(b('motor'))return}
 if(Sim.let(S).length>5&&!S.rooms.some(r=>r.k==='grocer')){if(b('grocer'))return}
 const empt=S.rooms.filter(r=>!r.w&&!Sim.ready(S,r)).length;if(empt<2){const ks=['flat2','off2','flat3','off3','off2','flat3'];if(!b(ks[S.n%6]))for(const k of ks)if(b(k))return;}
 if(!Sim.places(S,'off2').length||S.job===5)A.floor(S)}
function near(r,w){let n=0;for(const o of Sim.near(S,r))if(o.w&&w.loud)for(let h=0;h<24;h++)if(Sim.on(w.loud,h)&&Sim.on(o.w.in,h))n+=w.loud[2];return n*2}
let worst=0;const dt=1/30;for(let i=0;i<days*24*Sim.HOUR/dt;i++){Sim.step(S,dt);for(const e of S.ev){if(e[0]==='job')jobs.push(e[1].id+'@'+S.T/24);if(e[0]==='left')left++;if(e[0]==='dark'||e[0]==='dry')cuts++}S.ev.length=0;if(i%60===0)think();
 if(i%Math.round(24*Sim.HOUR/dt*5)===0){const l=Sim.let(S);console.log('day',Sim.day(S),'money',S.money|0,'floors',S.floors,'let',l.length,'mood',l.length?(l.reduce((a,r)=>a+r.mood,0)/l.length|0):0,'wait',l.length?Math.max(...l.map(r=>r.wait)).toFixed(1):0,'net',S.paid.slice(-1)[0],'people',Sim.Crowd.l.length)}}
console.log(jobs.map(j=>j.replace(/(\.\d)\d+/,'$1')).join(' '),'left',left,'cuts',cuts);const q=Sim.read(Sim.save(S));if(q.rooms.length!==S.rooms.length)throw Error('save');
