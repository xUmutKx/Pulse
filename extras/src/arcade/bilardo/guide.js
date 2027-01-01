/* Pool: which balls, aiming, power, spin. */
{const box=e=>()=>{const r=e.getBoundingClientRect();return{x:r.x,y:r.y,w:r.width,h:r.height}};
Guide.kit({first:()=>Link.on?[]:[{h:t('The goal','Hedef'),p:S.kind===9?t('Always strike the lowest number first. Whoever pots the 9 wins.','Her vuruşta önce en küçük numaraya değ. 9 numarayı sokan kazanır.'):t('The first ball you pot says which seven are yours: full or striped. When they are all down, pot the black 8.','Soktuğun ilk top, hangi yedinin senin olduğunu belirler: düz ya da parçalı. Hepsi bitince siyah 8 numarayı sok.')},
  ()=>{const a=A.a;return{h:t('Aim','Nişan al'),p:t('Draw a finger over the table, or tap the place to aim at. The cue points where the white ball will go.','Parmağını masada gezdir ya da nişan alacağın yere dokun. Beyaz top ıstakanın gösterdiği yere gider.'),dim:0,block:0,hold:0,side:'top',until:()=>Math.abs(A.a-a)>.03||!ask}},
  ()=>({h:t('Strike','Vur'),p:t('Draw the cue down and let go. Back up to the top is no strike.','Istakayı aşağı çek ve bırak. En üste geri götürürsen vurmaz.'),at:box(pw),block:0,hold:0,until:()=>!ask}),
  ]})}
