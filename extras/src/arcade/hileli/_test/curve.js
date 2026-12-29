// node curve.js [runs] [tea] [board]: turns and scores by night
const bot=require('./bot'),R=require('./load')('Bot,newRun,startTable,commit,FIGS,LOCK',bot+';const _c=commit;');
const n=+process.argv[2]||60,tea=+process.argv[3]||0,b=process.argv[4]||'ceviz';const N={};const T0=R.Bot.turn;R.Bot.turn=S=>{const g=N[S.night]=N[S.night]||{t:[],tb:0,c:[],r:0,bx:0};if(S.T.turn===1){g.tb++;g.c.push(S.coins);g.bx+=S.boxes.length}const x=T0(S);g.t.push(x.E.total/(S.T?S.T.target:1));(g.s=g.s||[]).push(x.E.total);return x};
let w=0;for(let i=0;i<n;i++)if(R.Bot.run({seed:'C'+i,tea,board:b}).won)w++;const q=(l,p)=>{l=l.slice().sort((a,b)=>a-b);return l[Math.floor(p*(l.length-1))]};
console.log('won',w/n);for(const k in N){const g=N[k];console.log(k,'tables',g.tb,'turns/table',(g.t.length/g.tb).toFixed(2),'score q25/50/75',q(g.s,.25),q(g.s,.5),q(g.s,.75),q(g.s,.95),'coins',q(g.c,.5),'boxes',(g.bx/g.tb).toFixed(1))}
