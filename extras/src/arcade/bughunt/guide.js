/* Bug Hunt: the first night, one hand after the other. */
Guide.kit({first:()=>[{h:t('The goal','Hedef'),p:t('Clear the insects each night. This is how many are left; in the morning you spend your coins on better gear.','Her gece bütün böcekleri temizle. Kalan sayısı burada; sabah olunca paranla daha iyi donanım alırsın.'),at:Guide.num(4)},
  Guide.stick(t('Walk','Yürü'),t('Slide a finger on the left side.','Sol tarafta parmağını kaydır.')),
  Guide.look(t('Look round','Çevrene bak'),t('Slide a finger on the right side. Find the insects.','Sağ tarafta parmağını kaydır. Böcekleri bul.')),
  Guide.press('fire',t('Shoot','Ateş et'),t('Bring the ring in the middle over an insect and hold this.','Ortadaki halkayı böceğin üstüne getir, buna basılı tut.')),
  {h:t('Get away','Kaç'),p:t('The right one dashes, the left one jumps. Too close is too late.','Biri atılır, öteki zıplar. Dibine gelmelerini bekleme.'),at:()=>Kit.touch?['#b_dash','#b_jump'].map(q=>document.querySelector(q)):null}],
 later:[{k:'load',when:()=>P&&P.am[P.g]<8&&P.load<=0,s:Guide.press('load',t('Reload','Şarjörü doldur'),t('You are nearly out. Fill up before they come.','Mermin bitmek üzere. Onlar gelmeden doldur.'))},
  {k:'next',when:()=>G&&(lv('gun1')||lv('gun2')),s:Guide.press('next',t('Your new tool','Yeni silahın'),t('This changes the tool in your hand.','Bununla elindeki silahı değiştirirsin.'))},
  {k:'heal',when:()=>P&&P.hp<maxHp()*.45&&P.hp>0,s:{h:t('Health is low','Canın azaldı'),p:t('Red balls that insects drop heal you. Back off and pick one up.','Böceklerden düşen kırmızı toplar can verir. Geri çekil, birini al.'),at:Guide.num(1)}}]});
