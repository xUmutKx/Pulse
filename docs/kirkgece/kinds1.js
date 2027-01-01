'use strict';
/* The dead of the first siege: the harvest road. [id, names, first night, strength, speed, walk, traits, look, more] */
const KIND={},KINDS={},K0=(siege,rows)=>{KINDS[siege]=[];rows.forEach(([id,n,w0,m,v,walk,tr,look,o],i)=>{KINDS[siege].push(KIND[id]={id,n,w0,m,v,walk,tr:tr||{},look:{...look},siege,no:i+1,...o})})};
/* traits: h hidden, f flies, s shield (share of its health), ar armour, re mends itself, ra angry when half dead, sp splits into [who, how many], ex bursts on the crews near, gh comes and goes, dg walks under the ground first, he heals, au hurries the others, ca2 covers the others, wa a last ward, an knows no cold and no stun */
K0('harvest',[
 ['stray',['Stray','Başıboş'],1,1,1.5,'shamble',{},{top:0x6a6a4a,low:0x4a4a5a,hst:'short',x:['ribs',['rag',0x6a6a4a]]}],
 ['hand',['Field Hand','Irgat'],1,1.5,1.4,'shoulder',{},{top:0x8a5a3a,low:0x5a6a7a,sl:1,hat:['brim',0xc8a452],it:'fork',x:['patch']}],
 ['crawl',['Crawler','Sürünen'],2,.7,1.25,'crawl',{},{g:'slim',top:0x7a6a5a,low:0x3a3a34,x:[['tatters',0x5a5040]],sk:0x7a8a6a}],
 ['runner',['Runner','Koşucu'],3,.75,3.0,'run',{},{b:'slim',top:0xa8443a,low:0x3a3a40,sl:0,hst:'mohawk',hair:0x1a1a1a,x:['patch']}],
 ['maid',['Milkmaid','Sütçü Kız'],3,1.3,1.6,'reach',{},{b:'slim',top:0xc8b8a0,sl:1,hat:['veil',0xe0d8c4],hst:'long',hair:0x6a3a1e,x:[['dress',0x5a7a9a],['apron',0xe0d8c4]]}],
 ['plump',['Plump','Tombul'],4,3.4,1.05,'waddle',{},{b:'fat',top:0x9a8a4a,low:0x4a4438,sl:1,x:['gut',['sash',0x6a3a2a]],beard:'walrus',hair:0x8a7a6a},{sz:1.08}],
 ['pup',['Farm Dog','Çoban Köpeği'],5,.9,3.6,'gallop',{},{b:'beast',hd:'wolf',hc:0x8a6a44,sk:0x8a6a44,x:['ribs']},{die:'die4b'}],
 ['crowm',['Crowman','Kargalı'],6,1.1,2.1,'fly',{f:1},{b:'slim',g:'bony',hd:'crow',sk:0x3a343c,low:0x2a2830,boot:0,x:[['wings',0x23212a],'plume'],eye:0xff5a3a},{die:'drop'}],
 ['scare',['Scarecrow','Korkuluk'],7,1.7,1.5,'reach',{h:1},{b:'tall',g:'bony',hd:'sack',top:0x7a3a2a,low:0x4a4a3a,hat:['brim',0x5a4028],x:[['rag',0xc8a452]],eye:0xffa83a}],
 ['mayor',['The Mayor','Muhtar'],8,26,.95,'waddle',{},{b:'fat',top:0x2a2c3a,low:0x2a2c3a,hat:['officer',0x2a2c3a,0xc8a84a],beard:'walrus',hair:0xb8b4a8,it:'staff',x:[['coat',0x2a2c3a],['sash',0xb02a2a]],eye:0xff4a3a},{boss:1,sz:2.0,ab:[{k:'call',c:11,n:5,w:['stray','hand']}]}],
 ['dig',['Digger','Kazıcı'],9,1.6,1.7,'shoulder',{dg:.38},{top:0x5a5248,low:0x4a4034,hat:['lamp',0x5a5a50],it:'spade',sk:0x8a8a74}],
 ['lantern',['Lantern Bearer','Fenerci'],9,2,1.5,'shoulder',{au:1},{top:0x4a3a2c,low:0x3a3228,hd:'hoodvoid',hc:0x4a3a2c,it:'lantern',eye:0xffc86a,x:[['half',0x4a3a2c]]}],
 ['pump',['Pumpkin Head','Balkabağı'],10,2.4,1.4,'reach',{sp:['sprout',2]},{hd:'pumpkin',top:0x3a4a2a,low:0x3a3228,x:[['weed',0x5a7a2a]]}],
 ['sprout',['Sprout','Filiz'],10,.55,2.2,'hop',{},{b:'child',hd:'pumpkin',hc:0xe08a2a,top:0x4a6a2a,low:0x3a4a24},{sz:.95}],
 ['reap',['Reaper','Orakçı'],11,2.2,2.1,'shoulder',{},{b:'tall',g:'tall',top:0xd0c4a4,low:0x5a5040,hat:['brim',0xb8984c],it:'scythe',x:['patch']}],
 ['butch',['Butcher','Kasap'],12,6.5,1.1,'wield',{ar:.2},{b:'fat',top:0xc8c0b0,low:0x4a4a50,sl:1,it:'cleaver',x:[['apron',0xa84438],'gut'],hst:'crop',beard:'tash'},{sz:1.15}],
 ['doorm',['Door Bearer','Kapı Taşıyan'],12,2.2,1.25,'guard',{s:1.6},{top:0x5a6a5a,low:0x4a4438,it:'door',hat:['band',0x5a3a2a]}],
 ['wolf',['Wolf','Kurt'],13,1.9,3.4,'gallop',{},{b:'beast',hd:'wolf',sk:0x50545c,hs:1.1,x:[['mane',0x30343a]],eye:0xff5a2a},{sz:1.15,die:'die4b'}],
 ['bee',['Beekeeper','Arıcı'],14,3,1.35,'march',{ex:2.6},{top:0xe0d4a8,low:0xe0d4a8,hat:['veil',0xe8e0c8],glove:0x8a6a3a,x:[['tanks',0xd8a83a,0x3a2a1a],['eggs',0xd8a83a]]}],
 ['bride',['The Bride','Gelin'],15,3.2,1.3,'float',{he:.12},{b:'slim',top:0xe8e4da,hat:['veil',0xf0ece4],hst:'long',hair:0x3a2a24,nolegs:1,x:[['shroud',0xe8e4da]],eye:0x9ad8ff,sk:0xa8b8b0}],
 ['iron',['Old Iron','Koca Demir'],16,52,.9,'wield',{ar:.35},{b:'brute',hd:'iron',top:0,sk:0x8a8a7a,low:0x3a3632,it:'bigham',x:[['pads',0x50545a],['chains'],['greaves',0x50545a]],eye:0xff5a2a},{boss:1,sz:1.9,ab:[{k:'stun',c:10,r:8,d:3.2},{k:'call',c:19,n:6,w:['doorm','stray']}]}],
 ['boar',['Wild Boar','Yaban Domuzu'],17,5,2.2,'gallop',{ra:1},{b:'beast',g:'fat',gw:1.5,lg:1.3,hd:'boar',sk:0x54402f,hoof:1,x:[['mane',0x2a2018]]},{sz:1.25,die:'die4b'}],
 ['logm',['Logger','Oduncu'],17,6,1.15,'carry',{},{b:'broad',g:'broad',top:0xa83a2a,low:0x4a5a6a,sl:1,hat:['cap',0x3a4a2a],it:'log',beard:'full',hair:0x5a3018},{sz:1.1}],
 ['keg',['Barrel Man','Fıçıcı'],18,2.6,2.0,'carry',{ex:3.2},{top:0x6a4a3a,low:0x4a3c30,sl:0,it:'keg',hat:['band',0x8a2a20]}],
 ['soldier',['Old Soldier','Eski Asker'],18,4,1.5,'march',{ar:.3},{top:0x6a7048,low:0x5a5a40,hat:['helm',0x5a6242],x:[['vest',0x4c5236],'knife','patch'],it:'rifle'}],
 ['hayman',['Hay Man','Saman Adam'],19,6,1.3,'stomp',{},{b:'broad',g:'fat',hd:'sack',hc:0xc8a452,sk:0xc8a452,skL:'hay',top:0xc8a452,topL:'hay',low:0xb89244,lowL:'hay',boot:0xa88438,bootL:'hay',x:[['rag',0xd8b458]]},{res:{shot:.5,fire:2.2},sz:1.15}],
 ['candle',['Candle Keeper','Mumcu'],20,3.5,1.25,'shoulder',{ca2:4},{hd:'candle',top:0x5a2a2a,it:'torch',x:[['robe',0x5a2a2a,0xc8a84a]],eye:0xffb03a}],
 ['gravem',['Gravedigger','Mezarcı'],20,6,1.2,'shoulder',{},{b:'hunch',g:'hunch',top:0x3a3c34,low:0x2a2a26,hat:['brim',0x2a2620],it:'spade',x:[['half',0x2a2a26],['belt']]},{ab:[{k:'call',c:9,n:3,w:['stray','crawl'],clip:'cast',hold:1}],sz:1.1}],
 ['moth',['Night Moth','Gece Kelebeği'],21,2.2,2.3,'fly',{f:1,he:.06},{b:'slim',g:'bony',hd:'hoodvoid',hc:0x6a5a7a,sk:0x8a7a9a,low:0x5a4a6a,boot:0,x:[['wings',0xa890b8,'fur']],eye:0xffe07a},{die:'drop'}],
 ['goat',['Goat Head','Keçi Baş'],22,3,2.5,'hop',{},{hd:'goat',b:'man',top:0,sk:0x7a6a5a,skL:'fur',low:0x4a3c30,lowL:'fur',boot:0x2a2018,bh:.01,x:[['rag',0x6a2a24]]}],
 ['smith',['Blacksmith','Nalbant'],22,13,1.0,'wield',{ar:.45},{b:'brute',top:0,sk:0x9a8a74,low:0x3a3430,it:'hammer',x:[['apron',0x4a3426],['wraps',0x3a2a20]],beard:'full',hair:0x2a1c14,hst:'crop'},{sz:1.2,res:{fire:.4}}],
 ['chain',['Chained One','Zincirli'],23,8,1.3,'limp',{an:1},{b:'broad',g:'broad',top:0x8a8a7a,low:0x8a8a7a,x:['chains','ball'],hst:'crop'},{sz:1.1}],
 ['queen',['Queen of Crows','Kargalar Kraliçesi'],24,70,1.15,'fly',{f:1},{b:'tall',g:'tall',hd:'crow',hs:1.2,sk:0x2a2630,top:0x2a2230,low:0x1e1a24,boot:0,hat:['crown',0xc8a84a],x:[['wings',0x1a1820],'plume',['dress',0x2a2230]],eye:0xff3a5a},{boss:1,sz:2.1,die:'drop',ab:[{k:'call',c:9,n:5,w:['crowm','crowm','moth']},{k:'dark',c:21,d:8}]}],
 ['rider',['Headless Rider','Başsız Atlı'],25,9,2.6,'gallop',{},{b:'bigbeast',hd:'goat',hc:0x4a4048,sk:0x2e2a30,hoof:1,x:[['rider',0x3a1e1e,'pumpkin'],['mane',0x16141a],['saddle',0x5a1e1e]],eye:0xff5a2a},{sz:1.0,die:'die4b'}],
 ['ghost',['Girl in White','Beyazlı Kız'],25,2.6,1.9,'float',{gh:1},{b:'child',g:'child',top:0xe4e8ec,sk:0xc8d8e0,hst:'long',hair:0x1a1a22,nolegs:1,x:[['shroud',0xe4e8ec]],eye:0x6ad8ff},{sz:1.1}],
 ['torchm',['Torch Mob','Meşaleli'],26,5,1.8,'shoulder',{au:1},{top:0x7a4a2a,low:0x3a3228,sl:1,it:'torch',hat:['hood',0x5a3420]},{res:{fire:0}}],
 ['shroom',['Mushroom','Mantar'],26,7,1.1,'waddle',{re:.05},{b:'dwarf',hd:'shroom',sk:0xd8ccb0,top:0xd8ccb0,topL:'moss',low:0xc8bca0,x:[['boils',0xe8a0a0]]},{sz:1.15}],
 ['tomb',['Tomb Back','Mezar Sırtlı'],27,11,1.05,'creep',{ar:.6},{b:'hunch',g:'hunch',top:0,sk:0x7a8070,low:0x4a4840,x:['grave',['chains']],claw:1},{sz:1.2}],
 ['doc',['Beak Doctor','Gagalı Hekim'],28,7,1.35,'shoulder',{he:.16},{b:'tall',hd:'beak',top:0x1e1c20,low:0x1e1c20,hat:['brim',0x16141a],it:'staff',x:[['coat',0x1e1c20]],glove:0x3a2a20}],
 ['bucket',['Bucket Knight','Kovalı Şövalye'],29,9,1.4,'shoulder',{ar:.55,s:.4},{hd:'bucket',top:0x6a6e74,topL:'metal',low:0x4a4c50,it:'sword',x:[['plate',0x8a8e94],['pads',0x8a8e94],['greaves',0x6a6e74],['half',0x8a2a22]]}],
 ['coff',['Coffin Porter','Tabutçu'],30,10,1.15,'shamble',{sp:['stray',4,1.4]},{b:'broad',g:'broad',top:0x3a3430,low:0x2a2622,x:['coffin'],hat:['band',0x1a1a1a]},{sz:1.15}],
 ['bell',['Bell Head','Çan Kafa'],30,8,1.45,'stomp',{au:1,ar:.3},{b:'broad',g:'broad',hd:'bell',top:0x5a3a24,low:0x3a2e24,x:[['spikes',0xc8b88a],['belt']]},{sz:1.1}],
 ['bear',['Night Bear','Gece Ayısı'],31,20,1.6,'lumber',{ra:1},{b:'bigbeast',gw:1.45,lg:1.5,hd:'wolf',hc:0x3a2c22,hs:1.15,sk:0x3a2c22,x:[['spikes',0xc8b88a]],eye:0xff8a3a},{sz:1.1,die:'die4b'}],
 ['harv',['The Harvester','Hasatçı'],32,118,1.25,'shoulder',{},{b:'tall',g:'broad',hd:'pumpkin',hc:0xb84a12,hs:1.35,top:0x3a2418,low:0x2a1e16,it:'scythe',x:[['cape',0x5a2a14],['spines',0x5a7a2a,'moss'],['rag',0xc8a452]],eye:0xffe04a},{boss:1,sz:2.3,ab:[{k:'leap',c:8,l:9,h:4},{k:'call',c:14,n:6,w:['pump','scare','reap']},{k:'stun',c:17,r:7,d:3}]}],
 ['miller',['The Miller','Değirmenci'],33,24,.9,'carry',{an:1,ar:.2},{b:'brute',g:'brute',top:0xe8e0d0,low:0xc8c0b0,sk:0xd8d0c0,it:'rock',hat:['toque',0xe8e0d0],beard:'walrus',hair:0xe8e4dc},{sz:1.35}],
 ['banner',['Standard Bearer','Sancaktar'],34,12,1.5,'shoulder',{au:1,wa:1},{b:'broad',g:'broad',hd:'skull',top:0x4a1e1e,low:0x2a2224,it:'banner',x:[['plate',0x5a4a3a],['pads',0x5a4a3a],['cape',0x4a1414]]},{sz:1.1}],
 ['stagm',['Stag Head','Geyik Başlı'],35,18,1.75,'march',{ar:.25},{b:'tall',g:'broad',hd:'stag',top:0x3a3a2c,low:0x2e2a22,it:'club',x:[['half',0x4a4434],['pads',0x6a5a3a,'fur']],eye:0x7affb0},{sz:1.3}],
 ['nstag',['King Stag','Kral Geyik'],36,140,1.7,'gallop',{},{b:'bigbeast',gw:1.2,hd:'stag',hs:1.25,sk:0x26302c,hoof:1,x:[['crys',0x6affb0],['mane',0x141a18]],eye:0x6affb0},{boss:1,sz:1.9,die:'die4b',ab:[{k:'rush',c:10,d:4},{k:'heal',c:18,p:.06},{k:'call',c:15,n:5,w:['wolf','boar']}]}],
 ['bones',['Bone Giant','Kemik Dev'],37,34,1.1,'stomp',{ar:.3,sp:['stray',3,1.6]},{b:'brute',g:'bony',hd:'skull',sk:0xd6cba6,skL:'bone',top:0,low:0,boot:0,x:['ribs',['spikes',0xd6cba6],['rag',0x4a3a2a]],hs:1.4},{sz:1.6}],
 ['forty',['The Fortieth','Kırkıncı'],40,330,.95,'wield',{ar:.25},{b:'brute',g:'brute',hd:'skull',hs:1.45,hc:0xc8bc98,sk:0x4a4a44,top:0x2a2024,low:0x1e1a1e,it:'sword',hat:['crown',0xc8a84a],x:[['plate',0x3a2e34,0xff3a2a],['pads',0x3a2e34],['spikes',0xd6cba6],['cape',0x5a1414],['greaves',0x3a2e34],'halo'],eye:0xff3a2a},{boss:1,sz:2.7,ab:[{k:'call',c:10,n:8,w:['soldier','bucket','tomb','rider']},{k:'stun',c:14,r:10,d:4},{k:'shield',c:26,p:.10},{k:'dark',c:31,d:7},{k:'leap',c:19,l:7,h:3}]}]]);
/** Who comes on which night. The same for everyone; grows by strength [units], not only by number. */
const NIGHTS=(siege,o={})=>(w,sim)=>{const K=KINDS[siege],R=rollR(w*977+siege.length*131),list=[],pool=K.filter(k=>!k.boss&&k.w0<=w),boss=w<=40?K.filter(k=>k.boss&&k.w0===w):[K.filter(k=>k.boss)[(w-41)%Math.max(1,K.filter(k=>k.boss).length)]].filter((_,i)=>w%4===0);
  const units=(7+w*2.5+Math.pow(w,1.75)*.30)*(o.k||1)*(boss.length?.72:1)*(w>40?1+(w-40)*.06:1),fresh=K.filter(k=>!k.boss&&k.w0===w);const kinds=['mix','mix','rush','horde','mix','heavy','air','sly'];let th=w<4?'mix':w%5===0?'horde':kinds[(w*3+(o.turn||0))%8];
  const fit=k=>{const t=k.tr;return th==='rush'?(k.v>=2?3:.15):th==='heavy'?(k.m/Math.max(1,w*.12)>=1||t.ar||t.s?2.5:.3):th==='air'?(t.f?3.5:.5):th==='sly'?(t.h||t.gh||t.dg?3:.5):th==='horde'?(k.m<=Math.max(1.6,w*.10)?3:.08):1};
  const bag=pool.map(k=>{let c=fit(k)*(1/(1+Math.max(0,w-k.w0-9)*.10));if(k.w0===w)c*=5;if(k.m>units*.35)c=0;return[k,c*(.5+R())]}).sort((a,b)=>b[1]-a[1]).slice(0,Math.min(6,2+(w/7|0)+(fresh.length>1?1:0)));const tot=bag.reduce((s,b)=>s+b[1],0)||1;const parts=[];let pow=0;for(const[k,c]of bag){const n=Math.max(1,Math.min(th==='horde'?170:90,Math.round(units*(c/tot)/k.m)));parts.push([k,n]);pow+=n*k.m}
  // in waves: each kind in two or three groups, set off against one another
  const dur=14+w*.55+(th==='horde'?6:0);parts.forEach(([k,n],i)=>{const g=Math.min(n,n<4?1:2+(n>24?1:0));let left=n;for(let j=0;j<g;j++){const m=Math.ceil(left/(g-j));left-=m;const t0=(i*.13+j/g)*dur*(.95),gap=Math.min(.9,Math.max(.09,(k.v>2.4?.34:.55)*(k.sz||1)*(m>20?.55:1)));const r=sim&&sim.roads.length>1?(o.split?(i+j)%sim.roads.length:undefined):undefined;for(let q=0;q<m;q++)list.push({t:t0+q*gap+R()*.12,k:k.id,r})}});
  for(const b of boss)list.push({t:dur*.45,k:b.id,boss:1});list.sort((a,b)=>a.t-b.t);const t0=list.length?list[0].t:0;const money=(95+30*w+w*w*.35)*(o.pay||1)*(sim?sim.G.cash:1);for(const q of list){q.t-=t0;q.pay=q.boss?0:money*KIND[q.k].m/pow}return{list,th,boss:boss.map(b=>b.id),kinds:parts.map(p=>p[0].id).concat(boss.map(b=>b.id)),n:list.length}};
