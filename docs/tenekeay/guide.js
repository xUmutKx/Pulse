/* Tin Moon: the first two minutes. */
Guide.kit({look:{bg:'#2a2336f2',edge:'#e2b65a',radius:12,line:2},first:()=>{const at=(x,z,r=.9,y=0)=>()=>Guide.at([x,y,z],r),d=()=>S.disc[0];return[
  {h:t('The yard is yours','Avlu senin'),p:t('Machines make lumps, the belt carries them to the till, and with the cogs you build more.','Makineler parça çıkarır, bant kasaya taşır, biriken çarklarla yenisini kurarsın.'),at:()=>Guide.at([TILL,1,BZ],1.3)},
  Guide.stick(t('Walk','Yürü'),t('Slide a finger on the left side.','Sol tarafta parmağını kaydır.')),
  Guide.look(t('Look round','Etrafa bak'),t('Slide a finger on the right side.','Sağ tarafta parmağını kaydır.')),
  ()=>has('g1')?null:{h:t('Stand on the disc','Diskin üstünde dur'),p:t('The first grinder is free. Stand still on it for a moment.','İlk öğütücü bedava. Üstünde bir an bekle.'),at:at(IT.g1.x,IT.g1.z),block:0,hold:0,side:'top',until:()=>has('g1')},
  ()=>({h:t('Empty the till','Kasayı boşalt'),p:t('When the jar has cogs in it, step on the green disc before it.','Kavanozda çark birikince önündeki yeşil diske bas.'),at:at(...COL),block:0,hold:0,side:'top',until:()=>S.c>=3||has('g2')}),
  ()=>({h:t('Star rocks','Yıldız taşları'),p:t('They fall now and then. Touch one and bring it to the blue-green chute: it is worth several lumps.','Ara sıra düşerler. Birine dokun, turkuaz huniye götür: birkaç parça eder.'),at:at(...HOP,.8,.6),side:'top'}),
  ()=>({h:t('Now grow','Şimdi büyü'),p:t('Every disc shows what it builds and what it costs. Whole decks can be added at the edge.','Her disk ne kurduğunu ve fiyatını gösterir. Kenarlara koca güverteler eklenir.'),at:()=>{const i=d();return i&&Guide.at([i.x,0,i.z],.9)}})]}});
