'use strict';
/* The museum's new wings: fossils, motor cars, flying machines, and a little zoo with live beasts. */
[['mammoth','Mammoth Bones','Mamut İskeleti',1500,9],['ammonite','Stone Snail','Taşlaşmış Sarmal',350,5],['oldcar','Old Motor Car','Eski Otomobil',1300,9],['bigwheel','High Wheel Bicycle','Büyük Tekerli Bisiklet',420,5],['biplane','Biplane','Çift Kanatlı Uçak',1600,9],
  ['zrock','Sunning Rock','Güneşlenme Kayası',300,4],['zbush','Flowering Bush','Çiçekli Çalı',140,3],['acacia','Flat-topped Tree','Akasya',360,6],['climb','Climbing Frame','Tırmanma Direkleri',320,5],['pond','Ice Pond','Buzlu Havuz',480,6]].forEach(([k,e,u,c,look])=>put1_(k,e,u,['muse'],c,look));
for(const r of[
  ['m_fossil','Fossil Hall','Fosil Salonu','Everything here was alive once, a very long time ago.','Buradaki her şey bir zamanlar canlıydı, çok eskiden.',3000,'help',9,580,0xb09a6a,'mammoth',{ammonite:2},['skull','nest','rope'],{cures:'v_fossil',plan:'stand'}],
  ['m_cars','Motor Hall','Otomobil Salonu','Do not honk.','Kornaya basmak yasak.',3400,'help',9,640,0x5a6a7a,'oldcar',{bigwheel:1},['oldcar','rope','gears'],{cures:'v_car',plan:'stand',stars:1}],
  ['m_air','Flight Hall','Havacılık Salonu','Canvas, string and a great deal of courage.','Bez, ip ve epeyce cesaret.',3900,'doc',10,740,0x6fa0c8,'biplane',{rocket:1},['bigmap','rope','orrery'],{cures:'v_air',plan:'stand',stars:1}],
  ['z_lion','Lion Yard','Aslan Bahçesi','He is asleep. Come back and he will still be asleep.','Uyuyor. Sonra gel, yine uyuyordur.',3200,'help',9,610,0xc8a45a,'zrock',{zbush:2},['zbush','zrock'],{cures:'v_lion',plan:'stand'}],
  ['z_giraffe','Savanna','Savan','Look up. Further.','Yukarı bak. Daha yukarı.',3600,'help',9,690,0xc8b060,'acacia',{zbush:1},['acacia','zrock','zbush'],{cures:'v_giraffe',plan:'stand',stars:1}],
  ['z_monkey','Monkey House','Maymun Evi','Hold on to your hat.','Şapkana sahip çık.',3000,'help',8,560,0x8a9a5a,'climb',{zbush:2},['climb','zbush'],{cures:'v_monkey',plan:'stand'}],
  ['z_pengu','Penguin Pool','Penguen Havuzu','They walk as if late, and swim as if they are not.','Geç kalmış gibi yürür, hiç acelesi yokmuş gibi yüzer.',3500,'help',9,660,0x8fc8e0,'pond',{pond:1},['pond','zrock'],{cures:'v_pengu',plan:'stand',stars:1}]])houseRoom('muse',r);
ill('v_fossil','Fossils','Fosiller','Found a stone shaped like something.','Bir şeye benzeyen bir taş bulmuş.','#8a7a50');ill('v_car','Motor Cars','Otomobiller','Keeps making engine noises.','Durmadan motor sesi çıkarıyor.','#3f5a70');ill('v_air','Flying','Uçaklar','Arms out, all the way here.','Yol boyunca kollarını kanat yapmış.','#3f7fb0');
ill('v_lion','Lions','Aslanlar','Practising a roar.','Kükreme çalışıyor.','#c8862a');ill('v_giraffe','Giraffes','Zürafalar','Has a stiff neck already.','Boynu şimdiden tutulmuş.','#b89030');ill('v_monkey','Monkeys','Maymunlar','Brought a banana. That is not allowed.','Muz getirmiş. O yasak.','#7a5a34');ill('v_pengu','Penguins','Penguenler','Waddled in.','Badi badi geldi.','#3f90b0');
[['v_fossil','v_monkey','v_lion'],['v_car','v_giraffe','v_pengu'],['v_air']].forEach((l,i)=>REGS.muse.ills[i].push(...l));
REGS.muse.d=t('Bones, paintings, motor cars and live beasts. Sell tickets, show the way, keep it shining.','Kemikler, tablolar, otomobiller ve canlı hayvanlar. Bilet sat, yol göster, pırıl pırıl tut.');
for(const[k,f,c,w]of[['m_fossil','fSlab',0xd0bc90,2],['m_cars','fCheck',0xb8c4d0,0],['m_air','fStripe',0x88b8d8,1],['z_lion','fDots',0xd8b468,1],['z_giraffe','fDots',0xc8c070,1],['z_monkey','fDots',0x86b45c,1],['z_pengu','fWave',0xcfe8f4,1]]){ROOMS[k].floor=[f,c];ROOMS[k].wt=w}
/* Who lives where, how many, how big, and how quick. */
const ZOO={z_lion:['lion',2,1,.28],z_giraffe:['giraffe',2,1,.22],z_monkey:['monkey',4,.9,.75],z_pengu:['penguin',5,.9,.5]};
const LEGS={lion:[[-.19,.25,.09],[.15,.25,.09],0xd9a24a],giraffe:[[-.17,.52,.085],[.13,.52,.085],0xf0c050,2.2]};
function beasts(){if(!S)return;for(const r of S.rooms){const z=ZOO[r.k];if(!z||(r.f||0)!==flr||r.mk>0)continue;const[kind,n,s,sp]=z,[mx,mz]=midOf(r),[w,d]=sizeOf(r),rx=Math.max(.4,w/2-1),rz=Math.max(.4,d/2-1.2);
    for(let i=0;i<n;i++){const u=tm*sp*(i%2?-1:1)*.55+i*TAU/n+r.id,k=.55+.45*((i*7)%3)/2,X=mx+Math.cos(u)*rx*k,Z=mz+Math.sin(u)*rz*k,dir=(i%2?-1:1),ry=Math.atan2(-Math.cos(u)*rz*dir,-Math.sin(u)*rx*dir),
        /* now and then it stops for a think */ rest=Math.sin(tm*.35+i*2.1)>.75,ph=tm*sp*13+i,hop=kind==='monkey'&&!rest?Math.abs(Math.sin(ph*.6))*.16:0,L=LEGS[kind],size=s*(i>1?.75:1);
      const g=G3.st;g.push().move(X,hop,Z).ry(ry).size(size);if(kind==='penguin')g.rx(rest?0:Math.sin(ph)*.18);
      if(L){const h=L[3]||1;for(let a=0;a<2;a++)for(const side of[-1,1]){const[x,y,q]=L[a];g.push().move(x,y,side*q).rz(rest?0:Math.sin(ph*.6+(a+(side>0?1:0))*PI)*.4).size(1,h,1);G3.draw(M.zleg,L[2]);g.pop()}}
      G3.draw(M[kind],0xffffff);g.pop()}}}
