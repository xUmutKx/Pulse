/* Redoubt: forty-eight goals. Each gives a medal; medals open squads. test(e) gets
   {t:'battle'|'isle'|'end'|'puzzle'|'daily', s board, run, sp, out, m the book of all runs}. */
const GOALS=(()=>{
const D=typeof DATA!=='undefined'?DATA:require('./data.js');
const sq=(e,i)=>e.run&&e.run.sq===i,bt=e=>e.t==='battle'&&e.out.win,wn=e=>e.t==='end'&&e.run.won;
const G=[];const add=(id,q,n,d,test)=>G.push({id,q,n,d,test});
/* three for every squad */
add('g1',0,['Domino','Domino'],['Gatekeepers: 3 foes fall by collision in one battle','Kapı Bekçileri: bir savaşta 3 düşman çarpışmadan ölsün'],e=>bt(e)&&sq(e,0)&&e.s.sc.bump>=3);
add('g2',0,['None Shall Pass','Geçit Yok'],['Gatekeepers: no spring lost on a whole island','Kapı Bekçileri: bir adada hiç zemberek yitirme'],e=>e.t==='isle'&&sq(e,0)&&e.clean);
add('g3',0,['Gate Held','Kapı Tutuldu'],['Win a run with the Gatekeepers','Kapı Bekçileri ile bir sefer kazan'],e=>wn(e)&&sq(e,0));
add('s1',1,['Thick Air','Ağır Hava'],['Smokehouse: 5 squares of smoke at the end of a battle','Tütsühane: savaş sonunda 5 kare duman'],e=>bt(e)&&sq(e,1)&&e.s.smoke.filter(Boolean).length>=5);
add('s2',1,['Choked','Boğuldular'],['Smokehouse: 6 foes killed in one battle','Tütsühane: bir savaşta 6 düşman öldür'],e=>bt(e)&&sq(e,1)&&e.s.sc.kill>=6);
add('s3',1,['Well Smoked','İyi Tütsülenmiş'],['Win a run with the Smokehouse','Tütsühane ile bir sefer kazan'],e=>wn(e)&&sq(e,1));
add('f1',2,['To the Bottom','Dibe'],['Ferrymen: drown 3 foes in one battle','Sandalcılar: bir savaşta 3 düşman boğ'],e=>bt(e)&&sq(e,2)&&e.s.sc.drown>=3);
add('f2',2,['Dry Feet','Ayaklar Kuru'],['Ferrymen: win a battle without losing health','Sandalcılar: can yitirmeden savaş kazan'],e=>bt(e)&&sq(e,2)&&!e.s.sc.hull);
add('f3',2,['Other Shore','Karşı Kıyı'],['Win a run with the Ferrymen','Sandalcılar ile bir sefer kazan'],e=>wn(e)&&sq(e,2));
add('b1',3,['Wildfire','Yangın'],['Stokers: 5 things set on fire in one battle','Ateşçiler: bir savaşta 5 kez tutuştur'],e=>bt(e)&&sq(e,3)&&e.s.sc.ignite>=5);
add('b2',3,['Scorched Field','Yanık Tarla'],['Stokers: 10 burning squares at the end','Ateşçiler: savaş sonunda 10 kare yansın'],e=>bt(e)&&sq(e,3)&&e.s.fire.filter(Boolean).length>=10);
add('b3',3,['Banked Embers','Küllenen Kor'],['Win a run with the Stokers','Ateşçiler ile bir sefer kazan'],e=>wn(e)&&sq(e,3));
add('i1',4,['Cold Storage','Soğuk Hava Deposu'],['Frostwrights: freeze 4 foes in one battle','Ayaz Ustaları: bir savaşta 4 düşman dondur'],e=>bt(e)&&sq(e,4)&&e.s.sc.freeze>=4);
add('i2',4,['Clean Break','Temiz Kırık'],['Frostwrights: kill an elder','Ayaz Ustaları: bir kocamış öldür'],e=>bt(e)&&sq(e,4)&&e.s.sc.elite>=1);
add('i3',4,['Long Winter','Uzun Kış'],['Win a run with the Frostwrights','Ayaz Ustaları ile bir sefer kazan'],e=>wn(e)&&sq(e,4));
add('a1',5,['Chain','Zincir'],['Spark Guild: 3 kills with one order','Kıvılcım Loncası: tek işle 3 öldür'],e=>bt(e)&&sq(e,5)&&e.s.sc.best>=3);
add('a2',5,['Short Circuit','Kısa Devre'],['Spark Guild: 7 kills in one battle','Kıvılcım Loncası: bir savaşta 7 öldür'],e=>bt(e)&&sq(e,5)&&e.s.sc.kill>=7);
add('a3',5,['Grounded','Topraklandı'],['Win a run with the Spark Guild','Kıvılcım Loncası ile bir sefer kazan'],e=>wn(e)&&sq(e,5));
add('w1',6,['Crowd Pleaser','Meydan Güreşi'],['Wrestlers: foes kill 2 of their own in one battle','Pehlivanlar: düşman bir savaşta kendinden 2 öldürsün'],e=>bt(e)&&sq(e,6)&&e.s.sc.ff>=2);
add('w2',6,['Shoulder to Shoulder','Omuz Omuza'],['Wrestlers: block 4 cracks in one battle','Pehlivanlar: bir savaşta 4 çatlak kapat'],e=>bt(e)&&sq(e,6)&&e.s.sc.block>=4);
add('w3',6,['Champion','Başpehlivan'],['Win a run with the Wrestlers','Pehlivanlar ile bir sefer kazan'],e=>wn(e)&&sq(e,6));
add('l1',7,['Through and Through','Bir Uçtan Bir Uca'],['Glaziers: 2 kills with one order','Camcılar: tek işle 2 öldür'],e=>bt(e)&&sq(e,7)&&e.s.sc.best>=2);
add('l2',7,['Not a Scratch','Çizik Yok'],['Glaziers: win a battle with no loss at all','Camcılar: hiç kayıp vermeden kazan'],e=>bt(e)&&sq(e,7)&&!e.s.sc.hull&&!e.s.sc.lost);
add('l3',7,['Clear View','Açık Görüş'],['Win a run with the Glaziers','Camcılar ile bir sefer kazan'],e=>wn(e)&&sq(e,7));
add('t1',8,['Pickled','Salamura'],['Tanners: kill a leader','Sepiciler: bir reis öldür'],e=>bt(e)&&sq(e,8)&&e.s.sc.leader>=1);
add('t2',8,['Soft Leather','Yumuşak Deri'],['Tanners: 6 kills in one battle','Sepiciler: bir savaşta 6 öldür'],e=>bt(e)&&sq(e,8)&&e.s.sc.kill>=6);
add('t3',8,['Tanned Hide','Sepilenmiş Post'],['Win a run with the Tanners','Sepiciler ile bir sefer kazan'],e=>wn(e)&&sq(e,8));
add('n1',9,['Wrong Turning','Yanlış Sapak'],['Nomads: foes kill 3 of their own in one battle','Göçerler: düşman bir savaşta kendinden 3 öldürsün'],e=>bt(e)&&sq(e,9)&&e.s.sc.ff>=3);
add('n2',9,['Light Luggage','Hafif Yük'],['Nomads: complete an island perfectly','Göçerler: bir adayı kusursuz bitir'],e=>e.t==='isle'&&sq(e,9)&&e.all);
add('n3',9,['Home at Last','Nihayet Yuva'],['Win a run with the Nomads','Göçerler ile bir sefer kazan'],e=>wn(e)&&sq(e,9));
/* for everybody */
add('x1',-1,['First Watch','İlk Nöbet'],['Win a battle','Bir savaş kazan'],bt);
add('x2',-1,['Island Saved','Ada Kurtuldu'],['Clear an island','Bir adayı temizle'],e=>e.t==='isle');
add('x3',-1,['Every Bell Rings','Bütün Çanlar'],['Clear all four islands in one run','Bir seferde dört adayı da temizle'],e=>e.t==='isle'&&e.run.done.length===4);
add('x4',-1,['Perfect Island','Kusursuz Ada'],['Reach every aim on an island','Bir adada bütün hedeflere ulaş'],e=>e.t==='isle'&&e.all);
add('x5',-1,['Steady Hand','Şaşmaz El'],['Win a run on Steady','Dengeli’de bir sefer kazan'],e=>wn(e)&&e.run.diff>=1);
add('x6',-1,['Hard as Iron','Demir Gibi'],['Win a run on Hard','Zor’da bir sefer kazan'],e=>wn(e)&&e.run.diff>=2);
add('x7',-1,['Without Mercy','Merhametsiz'],['Win a run on Merciless','Amansız’da bir sefer kazan'],e=>wn(e)&&e.run.diff>=3);
add('x8',-1,['Hundred','Yüz'],['100 foes killed in all runs','Bütün seferlerde 100 düşman öldür'],e=>e.m.stat.kill>=100);
add('x9',-1,['Five Hundred','Beş Yüz'],['500 foes killed in all runs','Bütün seferlerde 500 düşman öldür'],e=>e.m.stat.kill>=500);
add('y1',-1,['Lid On','Kapağı Kapat'],['Block 25 cracks in all runs','Bütün seferlerde 25 çatlak kapat'],e=>e.m.stat.block>=25);
add('y2',-1,['Old Hand','Kurt Pilot'],['A pilot learns two traits','Bir pilot iki huy edinsin'],e=>e.run&&e.run.team.some(t=>t.p&&t.p.lv>=2));
add('y3',-1,['All Aboard','Tam Kadro'],['Win a run without losing a pilot','Pilot yitirmeden bir sefer kazan'],e=>wn(e)&&!e.run.fallen.length);
add('y4',-1,['Full Spring','Tam Kurulu'],['Have the mainspring fully wound after an island','Ada bitince zemberek tam kurulu olsun'],e=>e.t==='isle'&&e.run.grid>=e.run.gmax);
add('y5',-1,['Dealer’s Choice','Karışık Deste'],['Win a run with a mixed or random squad','Karma ya da rastgele takımla bir sefer kazan'],e=>wn(e)&&e.run.sq===-1);
add('y6',-1,['Riddle Me','Bilmece'],['Solve 10 puzzles','10 bulmaca çöz'],e=>Object.keys(e.m.puz).length>=10);
add('y7',-1,['Master of Riddles','Bilmece Ustası'],['Solve 40 puzzles','40 bulmaca çöz'],e=>Object.keys(e.m.puz).length>=40);
add('y8',-1,['Today’s Bread','Günün Ekmeği'],['Finish a daily run','Bir günlük sefer bitir'],e=>e.t==='end'&&e.run.mode==='day');
add('y9',-1,['Well Armed','Tam Donanım'],['8 cores in one run','Bir seferde 8 çekirdek'],e=>e.run&&e.run.cores>=8);
/** Looks what is new; writes it into the book and answers the list. */
const check=(m,e)=>{const l=[];for(const g of G)if(!m.goals[g.id]){let ok=false;try{ok=g.test(Object.assign({m},e))}catch(_){}if(ok){m.goals[g.id]=1;m.medals++;l.push(g)}}return l};
return{G,check}})();
if(typeof module!=='undefined')module.exports=GOALS;
