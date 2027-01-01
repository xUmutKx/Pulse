/* Mini golf: draw back, let go; what turns, what pushes. */
Guide.kit({first:()=>Link.on?[]:[{h:t('The goal','Hedef'),p:t('Nine holes. Whoever needs the fewest strokes in all wins.','Dokuz çukur. Toplamda en az vuruşla bitiren kazanır.')},
  ()=>({h:t('Strike','Vur'),p:t('Put a finger anywhere, draw it back and let go: the ball goes the other way, and the longer the pull, the harder.','Parmağını herhangi bir yere koy, geriye çek ve bırak: top ters yöne gider, ne kadar çekersen o kadar hızlı.'),dim:0,block:0,hold:0,side:'top',until:()=>!ask})]});
