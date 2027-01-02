'use strict';
/* What lives, grows and is sold on the pasture. */
// a: body, b: deep inside, l: its light; fav: the food it loves, eats: what it eats at all; v: what a bead of it brings
const KIND=[
 {id:'honey',n:t('Honeydrop','Ballıca'),a:0xf2a51c,b:0xb8480a,l:0xffe08a,fav:0,eats:[0,2,4],v:8,zone:'meadow',want:7,hop:1,d:t('Warm, slow and sticky. It sleeps in the sun and wakes for apples.','Sıcak, ağırkanlı, yapışkan. Güneşte uyur, elmaya uyanır.')},
 {id:'moss',n:t('Fernling','Eğrelti'),a:0x5fb53c,b:0x1f6a34,l:0xd6f58a,fav:1,eats:[1,3,5],v:9,zone:'wood',want:6,hop:.85,d:t('A fern has taken root on its head and neither of them minds.','Başında bir eğrelti kök salmış, ikisi de hâlinden memnun.')},
 {id:'thistle',n:t('Thistlepuff','Dikence'),a:0xa65bd0,b:0x4f1f86,l:0xf0b6ff,fav:2,eats:[0,2,4],v:14,zone:'wood',want:5,hop:1.15,d:t('All spikes outside, all jam inside.','Dışı diken, içi reçel.')},
 {id:'cinder',n:t('Cinder','Közcük'),a:0xe8452a,b:0x6d0f12,l:0xffc04a,fav:3,eats:[1,3,5],v:18,zone:'terrace',want:6,hop:1.3,d:t('Born in the warm spring. Cracks hazelnuts with its own heat.','Ilıcada doğar. Fındığı kendi ateşiyle kırar.')},
 {id:'rime',n:t('Rime','Kırağı'),a:0x7cc9ea,b:0x2b62b0,l:0xf2fdff,fav:4,eats:[0,2,4],v:20,zone:'tarn',want:5,hop:1,d:t('The first frost of every autumn starts on its back.','Her güzün ilk kırağısı onun sırtında başlar.')},
 {id:'moon',n:t('Moonlet','Aycık'),a:0x4a4fb8,b:0x120f40,l:0xdfe0ff,fav:5,eats:[0,1,2,3,4,5],v:34,zone:'night',want:4,hop:1.1,d:t('Comes down after dark and is gone by morning, unless it has a bed.','Karanlıkta iner, yatağı yoksa sabaha gider.')}];
const FOOD=[{id:'apple',n:t('Apple','Elma'),c:0xd8402c},{id:'mushroom',n:t('Mushroom','Mantar'),c:0xc98a4e},{id:'black',n:t('Blackberry','Böğürtlen'),c:0x5a2a66},{id:'nut',n:t('Hazelnut','Fındık'),c:0xb0733a},{id:'blue',n:t('Blueberry','Yaban mersini'),c:0x4668b4},{id:'carrot',n:t('Carrot','Havuç'),c:0xe8832a}];
const ZONE={fold:t('The Fold','Çiftlik'),meadow:t('Bell Meadow','Çan Çayırı'),wood:t('Bramble Wood','Böğürtlenlik'),terrace:t('Ember Terrace','Kızıl Set'),tarn:t('Glass Tarn','Cam Göl'),dunes:t('Sand Dunes','Kum Tepeleri'),bloom:t('Blossom Wood','Pembe Koru'),frost:t('Frost Hill','Kırağı Tepesi'),stones:t('Stone Field','Taşlık')};
const PLOTS=[[-15,42],[15,42],[-15,54],[15,54],[-15,66],[15,66]];// the middles of the six plots, 9 m a side
const COST={pen:120,bed:80,tall:70,feed:110};
const UPS=[
 {id:'sack',n:t('Bigger sacks','Büyük torbalar'),d:t('Ten more of everything in each sack.','Her torbaya on tane daha.'),c:[150,400,900]},
 {id:'reach',n:t('Long nozzle','Uzun ağızlık'),d:t('The bellows pull from farther away.','Körük daha uzaktan çeker.'),c:[120,350]},
 {id:'boot',n:t('Felt boots','Keçe çizme'),d:t('Run longer and jump higher.','Daha uzun koş, daha yüksek zıpla.'),c:[100,300]}];
/* costumes a penned jelly can wear, each after an animal */
const SKINS=[{id:'cat',n:t('Cat ears','Kedi kulağı'),c:120},{id:'dog',n:t('Dog ears','Köpek kulağı'),c:120},{id:'bunny',n:t('Bunny ears','Tavşan kulağı'),c:150},{id:'bear',n:t('Bear ears','Ayı kulağı'),c:150},{id:'fox',n:t('Fox ears and tail','Tilki kulağı ve kuyruğu'),c:220},{id:'frog',n:t('Frog eyes','Kurbağa gözü'),c:180},{id:'bee',n:t('Bee wings','Arı kanadı'),c:240},{id:'fly',n:t('Firefly lantern','Ateş böceği feneri'),c:300}];
/* the pasture run: through seven gates, from the Fold round the valley and home */
const GATES=[[0,-4],[-52,-6],[-30,-36],[10,-40],[36,-22],[30,12],[8,20]];
const cap=()=>20+S.up.sack*10,reach=()=>9+S.up.reach*3;
const GOALS=[
 {n:4,k:'take',s:t('Take in 4 jellies with the bellows','Körükle 4 pelte topla')},
 {n:3,k:'penned',s:t('Blow 3 jellies into your pen','3 pelteyi ağıla üfle')},
 {n:3,k:'fed',s:t('Feed them: blow in food they eat','Besle: yedikleri yiyeceği üfle')},
 {n:5,k:'bead',s:t('Gather 5 beads from the pen','Ağıldan 5 boncuk topla')},
 {n:5,k:'sold',s:t('Blow 5 beads into the trader\'s basket','Çerçinin sepetine 5 boncuk üfle')},
 {n:1,k:'built',s:t('Build on an empty plot','Boş bir yere bir şey kur')},
 {n:1,f:()=>S.seen[3]?1:0,s:t('Climb to Ember Terrace and take a Cinder','Kızıl Set\'e çık, bir Közcük yakala')},
 {n:1,f:()=>Object.keys(S.cross).length,s:t('Feed a jelly another kind\'s bead','Bir pelteye başka türün boncuğunu yedir')},
 {n:6,f:()=>Object.keys(S.seen).length,s:t('Take all six kinds','Altı türün hepsini yakala')},
 {n:1000,k:'earn',s:t('Earn 1000 coins','1000 akçe kazan')}];
const goalN=g=>Math.min(g.n,g.f?g.f():S.n[g.k]||0);
const today=(k,d=S.day)=>{const r=rngOf(d*977+k*131)();return .78+r*.6};
const price=k=>Math.max(1,Math.round(KIND[k].v*today(k)*(1-Math.min(.45,(S.cut[k]||0)*.012))));
// a thing in a sack or on the ground: 's:0' a jelly, 's:0.3' a cross, 'f:1' food, 'b:2' a bead
const keyOf=o=>o.t==='s'?'s:'+(o.k2>=0?Math.min(o.k,o.k2)+'.'+Math.max(o.k,o.k2):o.k):o.t+':'+o.k;
const ofKey=q=>{const[a,b]=q.split(':'),[c,d]=b.split('.');return{t:a,k:+c,k2:d===undefined?-1:+d}};
const nameOf=q=>{const o=ofKey(q);return o.t==='f'?FOOD[o.k].n:o.t==='b'?t(KIND[o.k].n+' bead',KIND[o.k].n+' boncuğu'):o.k2>=0?KIND[o.k].n+' × '+KIND[o.k2].n:KIND[o.k].n};
