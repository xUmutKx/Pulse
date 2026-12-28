/* Sky Marble: the first garden. */
Guide.kit({first:()=>{const at=o=>o&&Guide.at([o.X,(o.y??o.h)+.4,o.Z],1),far=()=>L.cells.find(c=>c.k==='F');return[{h:t('The goal','Hedef'),p:t('Roll the marble to the bright ring without falling off.','Bilyeyi düşürmeden parlayan halkaya götür.'),at:()=>{const c=far();return c&&Guide.at([c.X,c.h+1,c.Z],1.4)}},
  Guide.stick(t('Roll','Yuvarla'),t('Slide a finger on the left side. It keeps rolling, so ease off before the edge.','Sol tarafta parmağını kaydır. Bilye hız alır, kenara gelmeden bırak.')),
  Guide.look(t('Turn the view','Görüntüyü çevir'),t('Slide a finger on the right side.','Sağ tarafta parmağını kaydır.')),
  {h:t('Three stars','Üç yıldız'),p:t('One for arriving, one for all the gems, one for beating this time.','Biri varmak, biri bütün taşlar, biri de bu süreyi geçmek için.'),at:()=>[2,3].map(n=>document.querySelector(Guide.num(n)))}]}});
