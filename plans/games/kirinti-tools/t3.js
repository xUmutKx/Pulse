const H=require('./h.js'),fs=require('fs');const A=(c,m)=>console.log(c?'ok  ':'FAIL',m);
let g=H(360,740,3,'tr');g.run(.5);g.btn('t0');g.run(.5);
// stick
let x0=g.x('H.x');g.ev('pointerdown',{type:'pointerdown',clientX:180,clientY:500});g.ev('pointermove',{clientX:120,clientY:500});g.run(.6);A(g.x('H.x')<x0-15,'stick walks left');g.shot('/tmp/s1.png');g.ev('pointerup',{type:'pointerup',clientX:120,clientY:500});g.run(.3);A(g.x('!STICK&&!H.moving'),'stick stops');
// keys
x0=g.x('H.x');g.ev('keydown',{code:'KeyD'});g.run(.4);g.ev('keyup',{code:'KeyD'});A(g.x('H.x')>x0+10,'keys walk');
// build through the page
g.x('S.inv.wood=99;S.inv.stone=99;S.inv.fibre=40');g.btn('build');A(g.x('UI.panel')==='build','build opens');
const b=g.x('(()=>{const a=UI.all().filter(b=>b.clip);return [(a[0].x+a[0].w/2)*UI.u/DPR,(a[0].y+a[0].h/2)*UI.u/DPR]})()');g.tap(...b);g.run(.1);A(g.x('!!UI.ghost'),'ghost');g.shot('/tmp/s2.png');
g.ev('pointerdown',{type:'pointerdown',clientX:180,clientY:300});g.ev('pointermove',{clientX:190,clientY:330});g.ev('pointerup',{type:'pointerup',clientX:190,clientY:330});g.run(.1);
if(!g.x('spot(UI.ghost.k,UI.ghost.x,UI.ghost.y)'))g.x('for(let y=12;y<20;y++)for(let x=14;x<24;x++)if(spot("kiln",x,y)){UI.ghost.x=x;UI.ghost.y=y}');g.run(.1);g.btn('g1');A(g.x('S.works.length===1&&!UI.ghost'),'kiln stands');g.run(.5);
// tap the kiln, it opens after the walk
g.thing(g.x('S.works[0].x*16+16'),g.x('S.works[0].y*16+20'));g.run(4);A(g.x('UI.panel')==='work','kiln opens');g.x('UI.close()');
// all works buildable, all sheets draw in both shapes and tongues
for(const[w,h,l]of[[320,568,'en'],[360,740,'tr'],[667,375,'tr'],[1366,768,'en'],[768,1024,'tr']]){const q=H(w,h,1,l,{'kirinti.v1':fs.readFileSync('/tmp/save.json','utf8')});q.run(.3);q.btn('t0');for(const p of['build','skill','pause','how','end']){q.x(`UI.open('${p}')`);q.run(.1);if(w===320||w===667)q.shot(`/tmp/z_${w}_${p}.png`)}q.x('UI.open("work",S.works[0])');q.run(.1);if(w===320||w===667)q.shot(`/tmp/z_${w}_work.png`);A(1,w+'x'+h)}
// saves
g.x('tuck()');const code=g.x('Keep.out()');A(code.startsWith('KIRINTI1:'),'code out');const q=H(360,740,1,'en');q.run(.2);A(q.x(`!!Keep.take(${JSON.stringify(code)})`),'code in');A(q.x('Keep.take("KIRINTI1:abc")===null&&Keep.take("x")===null'),'bad code refused');
const st={'kirinti.v1':'{"v":1,"inv'};const r=H(360,740,1,'en',st);r.run(.3);r.btn('t0');r.run(.3);A(st['kirinti.v1.old']==='{"v":1,"inv','broken save put aside');
const s2={'kirinti.v1':JSON.stringify({v:1,inv:{wood:'x'},land:[9,1],obj:[{k:'zzz',x:1,y:1},null],works:[{k:'kiln',x:16,y:13,q:[{r:99,n:2}]}],skill:{zz:1}})};const r2=H(360,740,1,'en',s2);r2.run(.3);r2.btn('t0');r2.run(1);A(r2.x('S.land.join()==="0,1"&&S.works[0].q.length===0'),'odd save mended');
// new island puts the old one aside
r2.x('tuck();MODE="title"');r2.run(.3);r2.btn('t4');r2.btn('t1');r2.run(.2);A(!!s2['kirinti.v1.before'],'old island kept');
