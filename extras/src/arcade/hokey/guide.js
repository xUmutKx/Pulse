/* Air Hockey: whose goal is whose, and the hand on the mallet. */
{const goal=j=>()=>Guide.area([-1,1].flatMap(s=>[0,1].map(d=>{const p=at((j?1:-1)*(L-.2+d*.8),s*GOAL);return[p.x,.6,p.z]})),2),mal=()=>{const p=at(S.m[0].u,S.m[0].v);return Guide.at([p.x,.4,p.z],MR*1.3)};
Guide.kit({first:()=>Link.on?[]:[{h:t('The goal','Hedef'),p:t('Send the puck into this goal. The first to '+S.goal+' wins.','Pulu bu kaleye sok. Önce '+S.goal+' gol atan kazanır.'),at:goal(1)},
  {h:t('Yours','Senin kalen'),p:t('Guard this one. You are the blue side.','Burayı koru. Mavi taraf sensin.'),at:goal(0)},
  ()=>{const u=S.m[0].tu,v=S.m[0].tv;return{h:t('Hit it','Vur'),p:t('Put a finger on the blue mallet and slide it. The faster you go, the harder the puck flies.','Parmağını mavi tokmağa koyup kaydır. Ne kadar hızlı çekersen pul o kadar sert gider.'),at:mal,drag:T.tall?{x:70,y:-40}:{x:60,y:-50},block:0,hold:0,side:'top',until:()=>Math.hypot(S.m[0].tu-u,S.m[0].tv-v)>1.2||S.over}},
  ...(S.two?[{h:t('Two players','İki kişi'),p:t('The other one holds the red mallet from the far side.','Öteki oyuncu karşı taraftan kırmızı tokmağı tutar.')}]:[])]})}
