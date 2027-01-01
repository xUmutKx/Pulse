const P=require('./page.js');const E=P.e;const ok=(n,v)=>console.log(v?'ok  ':'FAIL',n,v===true||!v?'':v);
(async()=>{await P.run(3000);
// trials
P.shot('p_title.png');for(let i=0;i<12;i++){E(`DO.trial(${i})`);await P.wait(700);E('shut()');await P.run(4000);if(!E('GAME.on')||!E('WD.trial'))console.log('TRIAL',i);}

ok('errors',!P.errs.length);process.exit()})().catch(e=>{console.log(e.stack);process.exit(1)});
