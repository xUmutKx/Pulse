/* Deep Lantern: the first dive, one hand after the other. */
Guide.kit({first:()=>[{h:t('The goal','Hedef'),p:t('Collect old things from the sea bed and bring them up to the boat. They pay for a stronger hull and more air, so you can go deeper.','Deniz dibindeki eski eşyaları topla, yukarıdaki tekneye getir. Onların parasıyla gövdeyi ve havayı büyütür, daha derine inersin.')},
  {h:t('Air','Hava'),p:t('If this runs out, everything in the net is lost. Turn back in time.','Bu biterse ağdaki her şey gider. Zamanında geri dön.'),at:()=>[1,2].map(n=>document.querySelector(Guide.num(n)))},
  Guide.stick(t('Swim','Yüz'),t('Slide a finger up on the left side to go where the lantern points.','Sol tarafta parmağını yukarı kaydır, fenerin baktığı yöne git.')),
  Guide.look(t('Steer','Yön ver'),t('Slide a finger on the right side. Look down to dive.','Sağ tarafta parmağını kaydır. Dalmak için aşağı bak.')),
  Guide.press('ping',t('Listen','Dinle'),t('Sends out a sound; whatever lies near answers with a mark.','Bir ses yollar; yakındaki eşyalar işaretle cevap verir.')),
  {h:t('Then swim to a mark','Sonra işarete yüz'),p:t('Touch a thing and it is in the net. When the net is full, come up under the boat.','Eşyaya değince ağa girer. Ağ dolunca teknenin altına çık.'),at:Guide.num(4)}],
 later:[{k:'air',when:()=>G&&P.air<airMax()*.4,s:{h:t('Go up','Yukarı çık'),p:t('Your air is going. Swim up to the boat, or breathe at a column of bubbles.','Havan azalıyor. Tekneye çık ya da kabarcık çıkan bir yerde soluklan.'),at:Guide.num(1)}},
  {k:'deep',when:()=>G&&-P.y>deepMax()-6,s:{h:t('Deep enough','Bu kadar derin yeter'),p:t('Below this the water crushes the hull. Buy a stronger one on the boat.','Bundan aşağısı gövdeyi ezer. Teknede daha sağlamını al.'),at:Guide.num(3)}}]});
