/* The Salt Bulletin: the first morning, shown while it is played. */
Guide.page({id:'tuzbulteni',look:{bg:'#fdf8ec',ink:'#1f2546',edge:'#1f2546',accent:'#e05a3c',on:'#fff8ea',head:'#b23a1e',radius:4,line:3,size:17,z:26},
 when:()=>!!S&&mode==='play'&&!busy&&$('veil').hidden,
 first:()=>[{h:t('Twelve hours','On iki saat'),p:t('You have from six in the morning to six in the evening. Nothing moves the clock but what you do.','Sabah altıdan akşam altıya kadar vaktin var. Saati yalnız senin yaptıkların ilerletir.'),at:'#clock'},
  {h:t('What is here','Burada ne var'),p:t('Pick a name here, or its mark in the picture. Each thing you can do says how many minutes it takes and what it needs.','Buradan bir ad ya da resimdeki işaretini seç. Her iş kaç dakika sürdüğünü ve ne istediğini söyler.'),at:'#body',before(){tab='here';sel=null;panel()}},
  {h:t('Tonight','Bu akşam'),p:t('What the bulletin warned of, and how much of it you have answered. You need not do it all, but below sixty the house will not hold.','Bültenin uyardıkları ve kaçına hazır olduğun. Hepsi şart değil ama altmışın altında ev dayanmaz.'),at:'#tb_night'},
  {h:t('The map','Harita'),p:t('The van is at the siding, the planks are at the pump house. Walking eats the day, and the bag holds sixteen kilos.','Vagon kör hatta, kalaslar pompa binasında. Yol günü yer, çanta on altı kilo alır.'),at:'#tb_map'}],
 menu:[{in:'#pausebt',cls:'b q',go:'#resume'}]});
