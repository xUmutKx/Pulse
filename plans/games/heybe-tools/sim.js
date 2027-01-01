// headless bot: buys greedily, kites. balance probe
const fs=require('fs'),vm=require('vm'),d='/home/claude/pulse/extras/src/arcade/heybe/';
const ctx={Math,JSON,console,Map,Set,setTimeout:()=>{},localStorage:{getItem:()=>null,setItem(){}},Rug:{W:1500,H:1100},t:e=>e,Plus:{level:+process.argv[2]??1}};vm.createContext(ctx);
for(const f of['data','bag','game'])vm.runInContext(fs.readFileSync(d+f+'.js','utf8').replace(/\bconst (G|WAVES|WARE)=/g,'var $1='),ctx);
vm.runInContext(`
function shop(){let guard=0;for(;;){let did=0;for(const o of [...G.offers]){if(o.sold||o.$>G.money)continue;const it={id:o.id,g:o.g,r:0};
 const tw=G.bag.items.find(q=>q.id===o.id&&q.g===o.g&&q.g<3);if(tw){tw.g++;G.money-=o.$;o.sold=1;did=1;continue}
 let best=null,bs=-1e9;for(const r of[0,1,2,3])for(const p of[0,1])for(let y=0;y<G.bag.rows;y++)for(let x=0;x<3;x++)if(G.bag.fits(it,p,x,y,r)){G.bag.put(it,p,x,y,r);const s=G.bag.arms().reduce((n,a)=>n+a.d/a.cd*(1+a.crit),0)+G.bag.poise*2+G.bag.heal()*3-(WARE[o.id].ch?0:0);if(s>bs){bs=s;best={p,x,y,r}}G.bag.drop(it)}
 if(best){const s0=G.bag.arms().reduce((n,a)=>n+a.d/a.cd*(1+a.crit),0)+G.bag.poise*2+G.bag.heal()*3;if(bs>s0){G.bag.put(it,best.p,best.x,best.y,best.r);G.money-=o.$;o.sold=1;did=1}}}
 if(G.bag.rows<6&&G.money>=rowCost()+10){G.money-=rowCost();G.bag.rows++;did=1}
 if(!did){if(G.money>=rerollCost()+14&&guard++<6){G.money-=rerollCost();G.roll++;stock()}else break}}}
function steer(){let ax=0,ay=0;const M=G.me;for(const e of G.foes){const dx=M.x-e.x,dy=M.y-e.y,d=Math.hypot(dx,dy);if(d<170){const k=(170-d)/170/d*2;ax+=dx*k;ay+=dy*k}}for(const s of G.shots)if(s.foe){const dx=M.x-s.x,dy=M.y-s.y,d=Math.hypot(dx,dy);if(d<90){ax+=-s.vy/150*(dx*-s.vy+dy*s.vx>0?1:-1);ay+=s.vx/150*(dx*-s.vy+dy*s.vx>0?1:-1)}}
 const cx=Rug.W/2-M.x,cy=Rug.H/2-M.y;ax+=cx*.0016;ay+=cy*.0016;let b=null,bd=260;for(const q of G.drops){const d=Math.hypot(q.x-M.x,q.y-M.y);if(d<bd){bd=d;b=q}}if(b&&Math.hypot(ax,ay)<.7){ax+=(b.x-M.x)/bd*.6;ay+=(b.y-M.y)/bd*.6}G.mx=ax;G.my=ay}
function run(){newRun();const log=[];for(let i=0;i<20;i++){shop();const a=G.bag.arms();startWave();const m0=G.money;let min=30,mf=0,T=0;while(G.on==='fight'&&T<240){steer();tick(1/60);T+=1/60;min=Math.min(min,G.hp);mf=Math.max(mf,G.foes.length)}log.push((G.wave)+':dps'+a.reduce((n,x)=>n+x.d/x.cd,0).toFixed(0)+' arms'+a.length+' min'+min+' foes'+mf+' +'+G.earned+' T'+T.toFixed(0));if(G.on==='over')return{win:G.win,w:G.wave+1,log};if(T>=240)return{win:'TIME',w:G.wave+1,log}}}
var out=[];for(let i=0;i<30;i++)out.push(run());`,ctx);
const o=ctx.out;const h={};for(const r of o)h[(r.win?'WIN'+r.win:'dead@')+r.w]=(h[(r.win?'WIN'+r.win:'dead@')+r.w]||0)+1;console.log(h);console.log(o[0].log.join('\n'));
