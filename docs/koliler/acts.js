/* Every Box: what things do when they are pressed, and the stickers for small deeds nobody asked for. */
const STICK=[
 ['night1','donkey','First night','İlk gece','The donkey sleeps where you sleep.','Eşek senin yattığın yerde yatar.'],
 ['tea2','teaglass','Tea for two','İki kişilik çay','Two glasses, one table.','İki bardak, bir masa.'],
 ['tower','plate','Do not breathe','Nefes alma','Five in one stack.','Üst üste beş.'],
 ['saz','sazold','The third string','Üçüncü tel','Played until the neighbours knew it too.','Komşular da ezberleyene kadar çalındı.'],
 ['duet','sazkid','Duet','Düet','A big one and a small one.','Biri büyük, biri küçük.'],
 ['radio','radio','Radio play','Radyo tiyatrosu','Radio and saz at once.','Radyo da saz da aynı anda.'],
 ['dues','tavla','Double six','Düşeş','It happens to patient people.','Sabredene gelir.'],
 ['pair','slipold','Side by side','Yan yana','Two pairs by the door.','Kapıda iki çift terlik.'],
 ['three','slipkid','Three pairs','Üç çift','Big, middle, small.','Büyük, orta, küçük.'],
 ['half','phtorn','Out of sight','Gözden ırak','Some pictures lie face down.','Bazı resimler görünmez yerde durur.'],
 ['wall','phcouple','Not today','Bugün değil','Turned to the wall.','Duvara döndürüldü.'],
 ['cathigh','catasleep','Queen of the wardrobe','Dolabın kraliçesi','Nobody knows how she got there.','Oraya nasıl çıktığını kimse bilmiyor.'],
 ['catlap','cattoy','Best seat','En iyi yer','The cat has the armchair now.','Koltuk artık kedinin.'],
 ['purr','catsit','Eight times purr','Sekiz kere mır','And once more.','Bir kere daha.'],
 ['duck','duck','Captain Duck','Kaptan Ördek','Where a duck belongs.','Ördeğin yeri belli.'],
 ['brush','tbgreen','Two toothbrushes','İki diş fırçası','Very close together.','Birbirine çok yakın.'],
 ['mugs','mugclay1','From the same hands','Aynı ellerden','Two clay mugs side by side.','Yan yana iki toprak kupa.'],
 ['cold','novelblue','Cold reading','Soğuk okuma','A book in the fridge.','Buzdolabında bir kitap.'],
 ['shoe','heels','Very late supper','Çok geç bir akşam yemeği','Shoes in the kitchen cupboard.','Mutfak dolabında ayakkabı.'],
 ['gong','copperpot','Supper is ready','Yemek hazır','Everyone heard it.','Herkes duydu.'],
 ['draft','lantern','A draught','Cereyan','Every door in the room open.','Odadaki bütün kapaklar açık.'],
 ['lamps','tablelamp','Lights on the hill','Tepedeki ışıklar','Three lamps in the evening.','Akşam vakti üç lamba.'],
 ['alarm','alarm','Good morning','Günaydın','An alarm in the middle of the evening.','Akşamın ortasında çalan saat.'],
 ['lemon','lemon1','A place in the sun','Güneş gören yer','The lemon on the window sill.','Limon pencerenin içinde.'],
 ['key','oldkey','It still fits','Hâlâ uyuyor','The old key on its hook.','Eski anahtar askısında.'],
 ['copper','copperpot2','Two generations','İki kuşak','Coffee pot and copper pot on one stove.','Cezveyle bakır tencere aynı ocakta.'],
 ['zoo','teddy','Meeting on the bed','Yatakta toplantı','Four soft friends.','Dört yumuşak arkadaş.'],
 ['books','archi1','Under the pillow','Yastık altı','A book to sleep on.','Üstünde uyunacak bir kitap.'],
 ['sure','keepbox','Knows the way','Yolunu bilir','A whole home, everything right at once.','Koca ev, tek seferde hepsi yerinde.'],
 ['small','sugarbox','One small box','Bir küçük koli','The first box of the day.','Günün ilk kolisi.'],
 ['own','lamp','My own house','Kendi evim','Thirty things in a room of your own.','Kendi odanda otuz eşya.'],
 ['photo','camera','Hold still','Kıpırdama','The first photograph.','İlk fotoğraf.'],
 ['all','lemon6','Every box','Bütün koliler','Ten homes, none forgotten.','On ev, hiçbiri unutulmadan.']];
for(const s of STICK)if(!T[s[1]])s[1]='donkey';
const Acts={n:{},last:{},
  get(k){if(S.stick[k])return;const s=STICK.find(s=>s[0]===k);if(!s)return;S.stick[k]=1;save();setTimeout(()=>{A_.fx('stick');HUD.sticker(s)},350)},
  near(P,a,b,m){const l=P.lists[P.cur].filter(Boolean),x=l.filter(i=>i.id===a),y=l.filter(i=>i.id===b);return x.some(p=>y.some(q=>p!==q&&Math.hypot(p.x-q.x,p.y-q.y)<m&&Math.abs(p.z-q.z)<8))},
  placed(P,i){if(P.kind==='view')return;const l=P.lists[P.cur].filter(Boolean),g=Rules.tags(P.R,i,l),is=(...a)=>a.includes(i.id),SOFT=['donkey','donkeyold','teddy','ragdoll','bunny','cattoy'];
    if(is('donkey','donkeyold')&&(g.includes('bed')||g.includes('pillow')))this.get('night1');if(i.id==='teaglass'&&l.filter(q=>q.id==='teaglass'&&Rules.tags(P.R,q,l).some(t=>['table','table2','sini'].includes(t))).length>1)this.get('tea2');
    if(T[i.id].st){let n=1,q=i;while(q&&q.on!=null){q=l.find(e=>e.n===q.on);n++}if(n>=5)this.get('tower')}
    if(g.includes('door')){const s=l.filter(q=>/^slip/.test(q.id)&&Rules.tags(P.R,q,l).includes('door'));if(s.length>1)this.get('pair');if(s.length>2&&s.some(q=>q.id==='slipkid'))this.get('three')}
    if(i.id==='phtorn'&&g.some(t=>['drawer','ddrawer','ndrawer','under','trunk'].includes(t)))this.get('half');if(is('catasleep','catsit')){if(g.some(t=>['wtop','ctop','ftop','kutop'].includes(t)))this.get('cathigh');if(g.some(t=>['sofa','chair'].includes(t)))this.get('catlap')}
    if(i.id==='duck'&&g.includes('tub'))this.get('duck');if(is('tbyellow','tbgreen')&&this.near(P,'tbyellow','tbgreen',7))this.get('brush');if(is('mugclay1','mugclay2')&&this.near(P,'mugclay1','mugclay2',12))this.get('mugs');
    if(g.includes('fridge')&&T[i.id].ok.includes('desk')&&T[i.id].snd==='p')this.get('cold');if(g.some(t=>['kcab','kup','kc'].includes(t))&&T[i.id].ok.includes('shoe'))this.get('shoe');if(/^lemon/.test(i.id)&&g.includes('win'))this.get('lemon');if(i.id==='oldkey'&&g.some(t=>t==='hook'||t==='khook'))this.get('key');
    if(is('cezve','copperpot','copperpot2')&&g.includes('stove')&&l.some(q=>q!==i&&['cezve','copperpot','copperpot2'].includes(q.id)&&Rules.tags(P.R,q,l).includes('stove')))this.get('copper');
    if(SOFT.includes(i.id)&&l.filter(q=>T[q.id].snd==='h'&&Rules.tags(P.R,q,l).some(t=>t==='bed'||t==='pillow')).length>3)this.get('zoo');if(g.includes('pillow')&&T[i.id].snd==='p')this.get('books');if(P.kind==='free'&&l.length>=30)this.get('own')},
  turned(P,i){if(/^ph/.test(i.id)&&i.r>=2)this.get('wall')},
  doors(P){const d=P.R.doors;if(d.length>3&&d.every(q=>P.R.open[q.id]))this.get('draft')},
  night(P){if(P.night&&P.lists[P.cur].filter(i=>i&&T[i.id].lamp&&!i.off).length>=3)this.get('lamps')},
  press(P,i,p){const D=T[i.id],a=D.act,t=now(),L=this.last,n=this.n[i.id]=(this.n[i.id]||0)+1,pan=(p[0]/P.R.w-.5)*.9;
    if(D.lamp){i.off=i.off?0:1;A_.fx('lamp',1,pan);if(P.night)P.full();else P.part(i);this.night(P);save();return}
    A_.act(a,['saz','tune'].includes(a)?n%5:n%3,['clink','gong','knock'].includes(a)?i.id:'',pan);const mus=['saz','strum','bow','flute','harm','tune','scale','music','strings','jingle','drum'].includes(a);
    if(mus)Bits.at(p,'note',4);else if(a==='purr'||a==='squeak'&&D.snd==='h'||a==='photo')Bits.at(p,'heart',2);else if(a==='boil'||a==='steam'||a==='sizzle')Bits.at(p,'steam',4);else if(a==='leaves')Bits.at(p,'leaf',4);else if(a==='snow')Bits.at(p,'star',4);else if(a==='puff')Bits.at(p,'steam',3);else if(a==='squirt'||a==='plop')Bits.at(p,'drop',3);
    if(a==='saz'){if(n>=9)this.get('saz');if(t-(L.radio||-1e9)<4000)this.get('radio');if(L.saz&&L.sazid!==i.id&&t-L.saz<8000)this.get('duet');L.sazid=i.id}if(a==='tune'&&t-(L.saz||-1e9)<4000)this.get('radio');L[a==='tune'?'radio':a]=t;
    if(a==='purr'||a==='meow')if((this.cat=(this.cat||0)+1)>=8)this.get('purr');if(a==='gong'&&/^copperpot/.test(i.id)&&n>=4)this.get('gong');if(i.id==='alarm'&&P.night)this.get('alarm');
    if(a==='dice'){const x=1+Math.random()*6|0,y=1+Math.random()*6|0,q=n%11===0?[6,6]:[x,y];HUD.dice(q);if(q[0]===6&&q[1]===6)this.get('dues')}
    if(!D.r1&&!i.f&&['photo','creak','lid'].includes(a)===false&&0)turnIt(i)}
};
