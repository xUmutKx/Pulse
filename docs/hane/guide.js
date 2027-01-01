/* Hane: the first minutes, shown while they are lived. */
'use strict';
Guide.page({id:KEY,look:{bg:'#1c3a46',ink:'#f3e6cb',edge:'#f3e6cb66',accent:'#dba23c',on:'#1c2a30',head:'#f2c878',radius:14},hold(v){Game.still=v},tap(){Snd.tap()},
  when:()=>Game.on&&!Game.hold&&Game.lift>=1&&$('page').hidden,shown:()=>Game.on&&$('page').hidden,leave:()=>!Game.on,
  first:()=>[
    {h:t('This is Defne','Bu Defne'),p:t('She has just moved in. You say what she does, she walks there and does it.','Buraya yeni taşındı. Ne yapacağını sen söylersin, gider yapar.'),at:()=>Game.boxOf('me'),pad:8},
    {h:t('She is a little hungry','Karnı biraz aç'),p:t('Touch the fridge.','Buzdolabına dokun.'),at:()=>Game.boxOf('fridge'),block:0,hold:0,until:()=>!$('tag').hidden||Life.now||Life.q.length},
    {p:t('Every thing in the house has its own paper tag. Pick something to eat.','Evdeki her eşyanın kendi kâğıt etiketi var. Yiyecek bir şey seç.'),at:'#tag',block:0,hold:0,until:()=>Life.now&&Life.now.a!=='go'||Life.q.length||$('tag').hidden},
    {h:t('What she needs','Neye ihtiyacı var'),p:t('These run down through the day. When one turns red, look after it first.','Bunlar gün boyunca azalır. Biri kızarırsa önce onunla ilgilen.'),at:'#needs'},
    {h:t('Time','Zaman'),p:t('Stop it, or let it run faster. She sleeps the night in a moment.','Durdur ya da hızlandır. Gece uykusu göz açıp kapayana kadar geçer.'),at:'#pace'},
    {h:t('One house, two looks','Tek ev, iki görünüm'),p:t('Change between modern 3D and pixel whenever you like. The life inside goes on.','Modern 3B ile piksel arasında istediğin an geç. İçerideki hayat sürer.'),at:'#bLook'}
  ],
  menu:[{in:'#page .two.m',go:'#page [data-m=go]'}]});
