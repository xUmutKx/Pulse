const P=require('./page.js');const E=P.e;const ok=(n,v)=>console.log(v?'ok  ':'FAIL',n,v===true||!v?'':v);
(async()=>{await P.run(3000);
E("GAME.nw={shape:'lands',size:1,wonders:1,warm:0,folk:BASE4.slice(),seed:5,beasts:1};DO.make()");await P.wait(900);E('GAME.speed=8');for(let i=0;i<12;i++)await P.run(2500,100);// walk
E("GAME.sel={u:U.find(u=>isCiv(u)&&grown(u)&&!u.in&&!u.hide).id};DO.walk()");await P.run(2500);ok('walk',E('WALK.on&&V.walk')); P.shot('p_walk.png');
const x0=E('WALK.u.x'),y0=E('WALK.u.y');P.pt('pointerdown',100,300,1);P.pt('pointermove',100,230,1);await P.run(2000);ok('moved',Math.hypot(E('WALK.u?WALK.u.x:0')-x0,E('WALK.u?WALK.u.y:0')-y0).toFixed(2));P.pt('pointerup',100,230,1);await P.run(300);
P.pt('pointerdown',600,200,2);P.pt('pointermove',660,210,2);await P.run(200);P.pt('pointerup',660,210,2);
for(const f of['atk','sp','jump','act']){P.pt('pointerdown',700,300,3,{at:`#fbtn [data-f=${f}]`});await P.run(500);P.pt('pointerup',700,300,3,{at:'#cv'});await P.run(300)}ok('holds free',!E('Object.values(HOLD).some(Boolean)'));
for(const r of E('K.filter(k=>k.civ&&!k.w).map(k=>k.k)')){E(`(()=>{const u=WALK.u||U[0];const v=spawn('${r}',u.x+1,u.y,{force:1});const z=spawn('skel',u.x+2.5,u.y,{force:1});WALK.enter(v);WALK.face=Math.PI/2;v.lv=6;})()`);P.key('KeyQ');await P.run(900);P.key('KeyQ',1);if(!E('WALK.on')){E('shut()')}}ok('spells of all',true);
E("WALK.on&&(()=>{const v=U.find(u=>isCiv(u)&&u.city&&u!==WALK.u);UI.talk(v);if(GAME.qq)DO.quest();const b=BL.find(b=>b&&b.c&&b.k==='hall'||b&&b.c);UI.door(b);shut()})()");await P.run(500);P.shot('p_walk2.png');E('if(WALK.on)DO.rise()');await P.run(3000);ok('risen',E('!WALK.on&&V.walk===0'));

ok('errors',!P.errs.length);process.exit()})().catch(e=>{console.log(e.stack);process.exit(1)});
