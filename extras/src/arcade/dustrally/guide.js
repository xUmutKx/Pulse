/* Dust Rally: before the first start, then the first bends. */
Guide.kit({first:m=>m>4?[]:[{h:t('The goal','Hedef'),p:t('Finish in the first three and the next stage opens. The car speeds up by itself.','İlk üçte bitir, sıradaki etap açılsın. Araba gaza kendisi basar.'),at:()=>[1,2].map(n=>document.querySelector(Guide.num(n)))},
  async()=>{await Guide.til(()=>G.go>.6);return Guide.stick(t('Steer','Direksiyon'),t('Slide a finger left and right on the left side.','Sol tarafta parmağını sağa sola kaydır.'),{drag:Kit.touch?{x:50,y:0}:null})},
  Guide.press('hand',t('Slide','Kay'),t('Hold this in a bend: the tail comes round and the boost fills up.','Virajda buna basılı tut: arka savrulur, turbo dolar.')),
  Guide.press('boost',t('Boost','Turbo'),t('Spend it on the straights.','Düz yolda buna bas, harca.')),
  {h:t('Brake','Fren'),p:t('For the tight ones. Off the road the car is slow.','Dar virajlar için. Yoldan çıkınca araba yavaşlar.'),at:()=>Kit.touch?'#b_brake':null}]});
