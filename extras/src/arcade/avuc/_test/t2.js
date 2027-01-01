const P=require('./page.js');const E=P.e;const ok=(n,v)=>console.log(v?'ok  ':'FAIL',n,v===true||!v?'':v);
(async()=>{await P.run(3000);
// new clean world, live a while
E("GAME.nw={shape:'lands',size:1,wonders:1,warm:0,folk:BASE4.slice(),seed:5,beasts:1};DO.make()");await P.wait(900);E('GAME.speed=8');for(let i=0;i<40;i++)await P.run(2500,100);console.log('year',E('yrT()'),'units',E('U.length'),'cities',E('live(CT).length'));P.shot('p_year.png');
for(const a of['realms','stats','world','chron'])E(`DO.${a}()`);E('if(live(KD)[0])WIN.realm(live(KD)[0].id);shut()');
E("GAME.sel={c:live(CT)[0].id};info();GAME.sel={u:U.find(isCiv).id};info()");ok('info',P.w.document.querySelector('#info').innerHTML.length);
// save and open
E('U.splice(0,U.length,...U.filter(u=>!u.dead))');const a=E('KEEP.out()');ok('save size',a.length);const pop=E('U.length'),tk=E('WD.tick'),nm=E('WD.name');ok('in',E(`KEEP.in(${JSON.stringify(a)})`));ok('same units',(console.log(pop,E('U.length'),tk,E('WD.tick'),nm,E('WD.name'),E('U.filter(u=>u.in).length')),E('U.length')===pop)&&E('WD.tick')===tk&&E('WD.name')===nm);const b=E('KEEP.out()');console.log('again',b.length);E('GAME.begin(1)');await P.run(3000);ok('bad text refused',E('KEEP.in("AVUC1:abc")')===false&&E('U.length')>0);
E('KEEP.last();DO.home()');await P.run(1500);ok('cont button',!!P.w.document.querySelector('[data-a=cont]'));P.click('[data-a=cont]');await P.wait(300);ok('continued',E('GAME.on')&&E('WD.name')===nm);

ok('errors',!P.errs.length);process.exit()})().catch(e=>{console.log(e.stack);process.exit(1)});
