const P=require('./page.js');const E=P.e;const ok=(n,v)=>console.log(v?'ok  ':'FAIL',n,v===true||!v?'':v);
(async()=>{await P.run(3000);
ok('title',!P.w.document.querySelector('#title').hidden);P.shot('p_title.png');console.log('demo units',E('U.length'),E('WD.tick'));
P.click('[data-a=neww]');ok('new window',P.w.document.querySelectorAll('#make .shp button').length);await P.run(300);P.shot('mk.png');P.click('[data-a=make]');await P.wait(900);ok('on',E('GAME.on'));await P.run(6000);console.log('units',E('U.length'),'tick',E('WD.tick'),'dist',E('V.dist'));P.shot('p_new.png');
// every power once
let bad=0;const pw=E('PW.map(p=>p.k)');for(const k of pw){try{E(`pickTool('${k}');(()=>{const p=PK['${k}'];if(!p.f)return;const u=pick(U)||{x:40,y:40};for(const ph of [0,1,2])useP(p,clamp(u.x+ph,1,W-2),clamp(u.y,1,H-2),2,ph)})()`);await P.run(200)}catch(e){bad++;console.log('POWER',k,e.stack.split('\n').slice(0,3).join('|'))}}ok('powers '+pw.length,!bad);
await P.run(20000);
P.click('[data-a=menu]');for(const a of['realms','chron','stats','ages','laws','marked','worlds','neww','trials','feats','opts','folkb','world'])try{E(`DO.${a}()`)}catch(e){console.log('WIN',a,e.stack.split('\n').slice(0,3).join('|'))}
E('shut()');

ok('errors',!P.errs.length);process.exit()})().catch(e=>{console.log(e.stack);process.exit(1)});
