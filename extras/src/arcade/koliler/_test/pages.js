/* every page in one size: pages.js name w h dpr lang [touch 0] [full page names] */
const fs=require('fs');const[,,nm,w,h,d,lang,tch,only]=process.argv;const SV=fs.readFileSync('/tmp/claude-0/-home-user-Pulse/2ae7cffc-bdb0-54fb-91e9-a8e13a0bb9ce/scratchpad/indie/koliler/save.json','utf8');
require('./b.js').go(async open=>{const p=await open({w:+w,h:+h,d:+d,lang,touch:tch!=='0'});await p.evaluate(s=>{const g={};for(const k of['first','rooms','marks','key'])g[k]=1;onpagehide=null;S=JSON.parse(s);save(1);localStorage.setItem('koliler.guide',JSON.stringify({v:1,seen:g}))},SV);await p.reload();const W=n=>p.waitForTimeout(n),go=async(k,f,ms=900)=>{if(only&&!only.split(',').includes(k))return;await p.evaluate(f);await W(ms);await p.shot(nm+'_'+k)};await W(3500);
 await go('title',()=>0);await go('homes',()=>Pages.homes());await go('daily',()=>Pages.daily());await go('opts',()=>Pages.opts(()=>Pages.title()));await go('saves',()=>Pages.saves(()=>0));
 await go('album',()=>Pages.album(0),7000);await go('stick',()=>Pages.album(2));
 await go('play',()=>{delete S.homes.h8;openHome(7);setTimeout(()=>{Veil.close();for(let i=0;i<22;i++){const it=P.queue[0][0],r=Rules.solve([P.R],[{id:it.id,n:it.n,only:it.only,room:0}],{lists:[P.lists[0]],nice:1});if(!r.left.length){const o=r.lists[0].at(-1);P.queue[0].shift();P.put(it,o)}else{P.queue[0].shift();P.tray.push(it)}}after()},2500)},4500);
 await go('sel',()=>{const i=P.lists[0].find(i=>i&&i.id==='radio')||P.lists[0].find(i=>i&&!T[i.id].mat);press(i)},300);
 await go('night',()=>P.light(),500);await go('pause',()=>{P.light();Pages.pause()});await go('over',()=>Pages.over(),6000);
 await go('photo',()=>{Veil.close();Photo.start();Photo.fi=2;Photo.fr=2;Photo.cv=0;draw()});
 await go('photos',()=>{for(const[a,b]of[[0,2],[1,3],[2,1],[5,4],[7,5],[6,6]]){Photo.fi=a;Photo.fr=b;Photo.cv=0;Photo.snap()}Photo.stop(1);Pages.album(1)},5000);
 await go('done',()=>{openHome(8);setTimeout(()=>Pages.done(8),2500)},4500);await go('end',()=>Pages.ending(),7000);
 await go('free',()=>{S.free.push({room:[5,0],w:11,f:7,st:{}});openFree(S.free.length-1)},3500);await go('walls',()=>{Cat.tab=5;HUD.sync()});await go('shell',()=>Pages.shell(),7000);await go('freel',()=>Pages.free(),2500);await go('ask',()=>Pages.ask(t('Clear this room away?','Bu oda kaldırılsın mı?'),t('Clear it','Kaldır'),()=>0,()=>0));
})
