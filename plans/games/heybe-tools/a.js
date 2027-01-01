const open=require('./h.js');(async()=>{const o='/home/claude/t/out/';require('fs').mkdirSync(o,{recursive:true});
 const job=async(n,w,h,lang)=>{const p=await open({w,h,lang,d:1.5});p.shot(o+n+'-title.png');p.click('[data-a=new]');p.step(5);p.shot(o+n+'-bag0.png');
  p.ev(`G.money=90;G.bag=new Bag({rows:4,items:[{id:'sling',g:1,p:0,x:0,y:0,r:0},{id:'whet',g:0,p:0,x:1,y:0,r:0},{id:'pin',g:0,p:0,x:0,y:2,r:1},{id:'shears',g:2,p:1,x:0,y:0,r:0},{id:'oil',g:0,p:1,x:2,y:0,r:0},{id:'blunder',g:0,p:1,x:0,y:2,r:3},{id:'bead',g:3,p:0,x:2,y:0,r:0}]});G.wave=4;stock();V.sel=G.bag.items[3];V.dirty=1`);p.step(60);p.shot(o+n+'-bag1.png');
  p.ev(`G.bag=new Bag({rows:6,items:ARMS.slice(0,12).map(id=>({id,g:0,r:0,p:0,x:0,y:0})).reduce((l,i)=>{const b=new Bag({rows:6,items:l}),q=b.room(i);return q?[...l,{...i,...q}]:l},[])});V.sel=null;go();V.hold=0`);
  for(let k=0;k<40;k++){p.ev(`G.mx=Math.cos(${k}/5);G.my=Math.sin(${k}/5);G.hp=30;V.hold=0`);p.step(18)}p.shot(o+n+'-fight.png');
  p.ev(`G.wave=7;go();V.hold=0`);for(let k=0;k<20;k++){p.ev(`G.mx=Math.cos(${k}/5);G.my=Math.sin(${k}/5);G.hp=30;V.hold=0`);p.step(12)}p.shot(o+n+'-boss.png');console.log(n,p.errs.slice(0,4));p.w.close()};
 await Promise.all([job('p',390,844,'tr'),job('l',844,390,'en'),job('d',1280,720,'en')]);process.exit()})();
