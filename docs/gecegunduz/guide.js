/* All Hours: the first room is built and let together. */
const roomAt=f=>()=>{const r=S.rooms.find(f);if(!r)return null;return View.spot(r.f,r.x,ROOMS[r.k].w)},first=()=>S.rooms.find(r=>r.k==='off2'||r.k==='flat2');
Guide.page({id:'gecegunduz',tr:()=>TRK,look:{bg:CREAM,ink:INK,edge:INK,accent:BRICK,on:CREAM,head:'#a93a1d',radius:0,line:2,size:16,font:'Jost,sans-serif',z:30},hold(v){Guide.holdOn=v},wait:500,
 when:()=>playing&&$('#pause').hidden&&!Plus.shown,shown:()=>playing,leave:()=>!playing,key:()=>'first',
 first:()=>S.rooms.length>2?[]:[
  {h:t('An empty house','Boş bir ev'),p:t('One floor, an old lift, and a landlady who wants lit windows. Start with an office.','Tek kat, eski bir asansör ve ışıklı pencere isteyen bir ev sahibi. Bir ofisle başla.'),at:'#tabs button[data-g=off]',block:0,until:()=>tab==='off'||U.mode},
  {h:t('The smallest will do','En küçüğü yeter'),p:t('Take the one-desk office.','Tek masalı ofisi seç.'),at:'#cards [data-k=off2]',block:0,until:()=>U.mode==='off2'||first()},
  {h:t('Where?','Nereye?'),p:t('Any bright place on the first floor.','Birinci katta aydınlık görünen herhangi bir yere.'),at:()=>[View.spot(1,0,5),View.spot(1,7,5)],keep:'#place',block:0,dim:0,until:()=>!!first()},
  {h:t('Let time pass','Zaman aksın'),p:t('The builders need three hours. This makes the clock run faster.','Ustaların üç saate ihtiyacı var. Bu düğme saati hızlandırır.'),at:'#run button[data-v="3"]',block:0,hold:0,before(){openTab(null)},until:()=>{const r=first();return r&&Sim.ready(S,r)}},
  {h:t('To let','Kiralık'),p:t('Touch the room to see who wants it.','Kimlerin istediğini görmek için odaya dokun.'),at:roomAt(r=>r.k==='off2'||r.k==='flat2'),block:0,dim:0,until:()=>!!U.sel||Sim.let(S).length},
  {h:t('Everyone keeps hours','Herkesin bir saati var'),p:t('Yellow on the dial: they are in. Red outside it: they are loud. Midnight is at the top. Loud people beside somebody who is in at the same hours means trouble.','Kadranda sarı: içerideler. Dışındaki kırmızı: gürültü yapıyorlar. En üst gece yarısı. Aynı saatte içeride olan birinin yanına gürültücü koyma.'),at:'#sheet .di'},
  {h:t('Give somebody the key','Birine anahtarı ver'),p:t('Rent comes every morning at eight. Happy tenants pay more.','Kira her sabah sekizde gelir. Mutlu kiracı daha çok öder.'),at:'#sheet .key',block:0,until:()=>Sim.let(S).length>0},
  {h:t('The whole day at once','Bütün gün bir arada'),p:t('Power and water, hour by hour, and a line for how much there is. Mix offices with flats and the bars stay under the line.','Saat saat elektrik ve su, bir de ne kadar olduğunu gösteren çizgi. Ofisle daireyi karıştır, çubuklar çizginin altında kalsın.'),at:'#load'},
  {h:t('And up','Ve yukarı'),p:t('When you have the money, touch the dashed floor on the roof. Enjoy the view.','Paran olunca çatıdaki kesik çizgili kata dokun. Manzaranın tadını çıkar.'),at:()=>U.up}],
 menu:[{in:'#pause .bt',go:'#pause .go'}]});
document.fonts.load('800 20px Jost').then(()=>document.fonts.load('500 20px Jost','ğış')).catch(()=>{}).then(()=>{dirty=1});
title();requestAnimationFrame(loop);
