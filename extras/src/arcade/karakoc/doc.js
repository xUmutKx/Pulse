'use strict';
/* The Book: sixteen pages, each written one way or the other for good, and what the ram learns by speaking. */
const Doc=(()=>{
const X=()=>{const x=More.X();if(!x.doc)x.doc={};if(!x.boon)x.boon={};if(x.sxp===undefined)x.sxp=0;return x};
const B=[
{k:'work',n:['Work','İş'],i:'tHoe',p:[
 {id:'w1',a:{n:['The early bell','Erken çan'],d:['Work goes a fifth faster. Everyone tires a quarter sooner','İş beşte bir hızlanır. Herkes dörtte bir çabuk yorulur']},b:{n:['The long noon','Uzun öğle'],d:['Everyone tires a third slower. Work goes a tenth slower','Herkes üçte bir geç yorulur. İş onda bir yavaşlar']}},
 {id:'w2',a:{n:['The tithe','Ondalık'],d:['Each pair of souls brings a bone a day. Faith falls by two','Her iki can günde bir kemik getirir. İnanç iki düşer']},b:{n:['Wages','Yevmiye'],d:['Each four souls cost a bone a day. Faith rises by five','Her dört can günde bir kemik ister. İnanç beş artar']}},
 {id:'w3',a:{n:['Masters','Ustalar'],d:['They learn their trade twice as fast. Changing a trade costs faith','İşini iki kat hızlı öğrenir. İş değiştirmek inanç götürür']},b:{n:['All hands','Eli boş kalmasın'],d:['The idle help wherever they can. Nobody learns quickly','Boş duran nereye yetişirse koşar. Kimse çabuk ustalaşmaz']}},
 {id:'w4',a:{n:['The night shift','Gece nöbeti'],d:['One in three works on after dark, and sleeps badly','Üçte biri karanlıkta da çalışır, kötü uyur']},b:{n:['The rest day','Dinlenme günü'],d:['Every fifth day nobody works and faith rises by fifteen','Beş günde bir kimse çalışmaz, inanç on beş artar']}}]},
{k:'table',n:['Table','Sofra'],i:'i_basak',p:[
 {id:'t1',a:{n:['Praise the fast','Oruca övgü'],d:['Hunger comes a third slower. Food gives no faith','Açlık üçte bir geç gelir. Yemek inanç vermez']},b:{n:['Second helpings','İkinci tabak'],d:['Food gives twice the faith. They eat a fifth more','Yemek iki kat inanç verir. Beşte bir çok yerler']}},
 {id:'t2',a:{n:['Grass is holy','Ot kutsaldır'],d:['Grass mush harms nobody and pleases them. Rich food pleases them less','Ot bulamacı kimseye dokunmaz, sevilir. Zengin yemek daha az sevilir']},b:{n:['A fine palate','İnce damak'],d:['Good food pleases them far more. Grass is an insult','İyi yemek çok daha fazla sevilir. Ot hakaret sayılır']}},
 {id:'t3',a:{n:['One pot','Tek kazan'],d:['Two more bowls from every pot. Illness spreads easily','Her kazandan iki kâse fazla. Hastalık kolay bulaşır']},b:{n:['A bowl each','Herkese kendi kâsesi'],d:['Illness does not spread. One bowl fewer from every pot','Hastalık bulaşmaz. Her kazandan bir kâse eksik']}},
 {id:'t4',a:{n:['The great table','Büyük sofra'],d:['A feast costs nothing. The day after, everyone is worn out','Toy bedava. Ertesi gün herkes yorgun düşer']},b:{n:['Prayers for rain','Yağmur duası'],d:['Fields grow half as fast again. No feasts','Tarla yarı yarıya hızlanır. Toy yapılmaz']}}]},
{k:'road',n:['The last road','Son yol'],i:'grave',p:[
 {id:'d1',a:{n:['Flowers on stones','Taşa çiçek'],d:['Each ram stone with a name gives faith every day','Adı yazılı her koç taşı her gün inanç verir']},b:{n:['Back to the field','Toprağa dön'],d:['Whoever is laid in the ground feeds the fields. Stones give nothing','Toprağa verilen tarlayı besler. Taşlar bir şey vermez']}},
 {id:'d2',a:{n:['They walk with you','Yanında yürürler'],d:['Four names on stones: one more heart beyond the gate','Taşta dört ad: kapının ardında bir kalp fazla']},b:{n:['Leave nothing behind','Arkada bir şey kalmaz'],d:['Falling costs you no spoils. Nobody mourns, nobody remembers','Devrilince ganimet kaybolmaz. Kimse yas tutmaz, anmaz']}},
 {id:'d3',a:{n:['Unfolding','Katı açmak'],d:['A rite that brings one of the gone back','Gidenlerden birini geri getiren tören']},b:{n:['Letting go','Bırakmak'],d:['When an elder sleeps for good, faith rises and a word is found','Bir yaşlı gidince inanç artar, bir söz bulunur']}},
 {id:'d4',a:{n:['Pilgrims','Hacılar'],d:['Those sent out bring half as much again, and stay a day longer','Yola çıkan yarı yarıya çok getirir, bir gün geç döner']},b:{n:['Criers','Tellallar'],d:['Those sent out rarely fail. When they do, they come back ill','Yola çıkan nadiren boş döner. Dönerse hasta döner']}}]},
{k:'herd',n:['Herd','Sürü'],i:'h_sheep',p:[
 {id:'h1',a:{n:['Names on doors','Kapıda adlar'],d:['Friendships grow twice as fast. So do quarrels','Dostluk iki kat hızlı büyür. Küslük de']},b:{n:['One herd','Tek sürü'],d:['No quarrels at all. No friendships either','Hiç kavga olmaz. Dostluk da olmaz']}},
 {id:'h2',a:{n:['The open gate','Açık kapı'],d:['A stranger comes every third day. They believe little at first','Üç günde bir yabancı gelir. Başta pek inanmaz']},b:{n:['Closed ranks','Sıkı saflar'],d:['Faith falls a third slower. Nobody comes by themselves','İnanç üçte bir yavaş düşer. Kendiliğinden gelen olmaz']}},
 {id:'h3',a:{n:['The confession stool','Dert taburesi'],d:['Listen to somebody every day: much faith, a little of your time','Her gün birini dinle: çok inanç, biraz zaman']},b:{n:['Every ear is mine','Her kulak benim'],d:['Grumblers work half as fast again out of worry','Homurdanan, telaştan yarı yarıya hızlı çalışır']}},
 {id:'h4',a:{n:['The ram among us','Aramızda'],d:['Your own hands do twice the work in camp. You hit a little softer','Obada elin iki kat iş görür. Biraz yumuşak vurursun']},b:{n:['The ram above','Yukarıda'],d:['You hit an eighth harder. Your blessing means half as much','Sekizde bir sert vurursun. Okşaman yarı işler']}}]}];
const all=B.flatMap(b=>b.p);
const on=(id,v)=>S.x&&S.x.doc?S.x.doc[id]===v:false;
const next=b=>b.p.find(p=>!X().doc[p.id]);
const PRICE=3;
const BO={kalp:{n:['Broad chest','Geniş göğüs'],d:['One more heart','Bir kalp fazla'],m:2,i:'i_kalp'},guc:{n:['Hard word','Sert söz'],d:['You hit 6% harder','%6 sert vurursun'],m:5,i:'w_tokmak'},tez:{n:['Quick step','Tez adım'],d:['Dodge returns sooner','Sıyrılma erken dolar'],m:3,i:'@dodge'},hokka:{n:['Full well','Dolu hokka'],d:['Nights start with more ink','Akın daha çok mürekkeple başlar'],m:4,i:'@c_dolu'},heybe:{n:['Deep bag','Derin heybe'],d:['A tenth more spoils','Ganimet onda bir artar'],m:4,i:'sack'},yol:{n:['Good company','İyi yoldaş'],d:['Your companion hits harder','Yoldaşın sert vurur'],m:4,i:'h_wolf'}};
const boon=k=>S.x&&S.x.boon&&S.x.boon[k]||0;
const sneed=()=>8+Object.values(X().boon).reduce((a,b)=>a+b,0)*5;
const dmg=()=>(1+boon('guc')*.06)*(on('h4','a')?.93:on('h4','b')?1.125:1)*Herd.hornMul();
/** After a sermon: the ram learns, and picks what. */
async function learn(n){const x=X();x.sxp+=n;while(x.sxp>=sneed()){const l=shuffle(Object.keys(BO).filter(k=>boon(k)<BO[k].m)).slice(0,3);if(!l.length)return;x.sxp-=sneed();SND.play('card');
  const k=await new Promise(res=>panel(`<div class="card"><h2>${t('Speaking made you stronger','Konuştukça güçlendin')}</h2><div class="pick">${l.map(k=>`<button class="tarot" data-k="c" data-v="${k}">${img(BO[k].i)}<b>${T(BO[k].n)}</b><small>${T(BO[k].d)}</small><small>${boon(k)}/${BO[k].m}</small></button>`).join('')}</div></div>`,{c:v=>{shut();res(v)}},{close:null,keep:{}}));x.boon[k]=boon(k)+1;save()}}
function sheet_(back,tab){const x=X();tab=tab||'work';const b=B.find(b=>b.k===tab),n=next(b),have=S.res.soz||0;
  sheet(t('The Book','Kitap')+` · ${have}/${PRICE} ${T(DB.res.soz).toLowerCase()}`,`<div class="row tabs">${B.map(q=>`<button class="btn ${q.k===tab?'on':''}" data-k="t" data-v="${q.k}">${img(q.i)}</button>`).join('')}</div><h2 class="sec">${T(b.n)}</h2>${b.p.map(p=>{const v=x.doc[p.id],now=p===n;return`<div class="page2 ${v?'done':now?'':'shut'}">${['a','b'].map(s=>`<button class="leaf ${v===s?'got':v?'lost':''}" data-k="p" data-v="${p.id},${s}" ${now&&have>=PRICE?'':'disabled'}><b>${T(p[s].n)}</b><small>${T(p[s].d)}</small></button>`).join('')}</div>`}).join('')}`,
  {t:v=>{SND.play('page');sheet_(back,v)},p:async v=>{const[id,s]=v.split(','),p=all.find(p=>p.id===id);shut();const y=await ask(T(p[s].n),`<p>${T(p[s].d)}</p><p class="dim">${t('What is written stays written.','Yazılan silinmez.')}</p>`,[{k:1,n:t('Write it','Yaz'),go:1},{k:0,n:t('Not yet','Daha değil')}]);if(y){S.res.soz-=PRICE;x.doc[id]=s;SND.play('bigbell');Camp.faithAll(4);x.docs=(x.docs||0)+1;save()}sheet_(back,tab)},b:back},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}
const ready=()=>(S.res.soz||0)>=PRICE&&B.some(next);
return{B,on,boon,BO,dmg,learn,sheet:sheet_,ready,sneed,X}
})();
Object.assign(DB.res,{soz:['Word shard','Söz kırığı'],kiymik:['Splinter','Kıymık'],kumas:['Fine cloth','Süslü kumaş'],papatya:['Chamomile','Papatya'],bal:['Honey','Bal']});
