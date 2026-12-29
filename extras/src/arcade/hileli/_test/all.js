// node all.js <runs> : win rate of every board, tea and challenge (part i of n)
const bot=require('./bot'),R=require('./load')('Bot,newRun,BOARDS,DARES',bot);const n=+process.argv[2]||40,part=+process.argv[3]||0,of=+process.argv[4]||1;R.Bot.max=500;
const L=[...R.BOARDS.map(b=>({board:b})),...R.DARES.map(d=>({dare:d})),...[1,2,3,4,5,6,7].map(t=>({tea:t}))];L.forEach((o,q)=>{if(q%of!==part)return;let w=0,nt=0;for(let i=0;i<n;i++){const S=R.Bot.run({seed:'A'+i,...o});if(S.won)w++;nt+=S.won?9:S.night}console.log(JSON.stringify(o),(100*w/n).toFixed(0)+'%','night',(nt/n).toFixed(1))});
