/* The Pass: the month itself. No pictures here: the page and the tests both play through these. */
const UPS=[
 {id:'tray',cost:26,from:1,x:['Paper tray','Evrak tepsisi'],d:['Lays all papers out in rows.','Bütün belgeleri sıraya dizer.'],key:'T'},
 {id:'cord',cost:30,from:3,x:['Stamp cord','Damga ipi'],d:['The passport slides under the stamps by itself.','Pasaport damgaların altına kendi kayar.'],key:'S'},
 {id:'hook',cost:34,from:5,x:['Rule hooks','Kural çengeli'],d:['Marks the rules that concern the traveller at the window.','Penceredeki yolcuyu ilgilendiren kuralları işaretler.'],key:'R'},
 {id:'tap',cost:38,from:7,x:['Quick lens','Hızlı mercek'],d:['Press long on a fact to start comparing it.','Bir bilgiye uzun basınca kıyas başlar.'],key:'C'},
 {id:'bell',cost:46,from:9,x:['Spring bell','Yaylı zil'],d:['The next one is called as soon as the last has gone.','Biri gidince sıradaki kendiliğinden çağrılır.'],key:'N'},
 {id:'lamp',cost:60,from:12,x:['Comparing lamp','Kıyas lambası'],d:['Pick a fact and everything of its kind lights up.','Bir bilgi seçince aynı türden her şey aydınlanır.'],key:'L'},
 {id:'stove',cost:66,from:15,x:['Booth stove','Kulübe sobası'],d:['Warm hands: the shift lasts a little longer.','Eller sıcak: mesai biraz daha uzun sürer.'],key:''}];
const MEDALS=[
 ['first',['First stamp','İlk damga'],['Finish the first day','İlk günü bitir']],['clean',['White sheet','Ak sayfa'],['A day without a slip','Fişsiz bir gün']],['clean5',['White week','Ak hafta'],['Five days without a slip','Fişsiz beş gün']],['twelve',['Twelve hands','On iki el'],['Twelve travellers in one shift','Bir mesaide on iki yolcu']],
 ['hundred',['Hundred faces','Yüz yüz'],['A hundred right decisions','Yüz doğru karar']],['held',['Iron gate','Demir kapı'],['Hold ten lawbreakers','On suçluyu alıkoy']],['wanted',['Good eyes','Keskin göz'],['Hold a wanted person','Bir arananı alıkoy']],['print',['Ten fingers','On parmak'],['Clear someone by their prints','Birini parmak iziyle akla']],
 ['perize',['Nine scarves','Dokuz yazma'],['Meet Aunt Perize five times','Perize teyzeyle beş kez karşılaş']],['mule',['Old soldier','Eski asker'],['Bring Duman home','Duman’ı eve kavuştur']],['whole',['Four plates','Dört tabak'],['Reach the 31st with everyone well','31’ine herkesle sağ salim var']],['month',['The whole month','Koca bir ay'],['Finish the 31st day','31. günü bitir']],
 ['ends5',['Five roads','Beş yol'],['See five endings','Beş son gör']],['ends16',['Every road','Bütün yollar'],['See every ending','Bütün sonları gör']],['endless',['Night shift','Gece mesaisi'],['Score 100 in the endless queue','Bitmeyen kuyrukta 100 puan']]];
const freshState=seed=>({v:1,seed,day:1,phase:'news',money:22,f:{},fam:Object.fromEntries(Object.keys(FAM).map(k=>[k,{hunger:0,cold:0,sick:0}])),up:{},slips:0,right:0,wrong:0,held:0,cleanRun:0,met:0,shift:null,today:null,end:null});
/* how long a shift lasts, in seconds of play */
/* how many come in one shift at most: a few on the first days, never more than about twenty (people of the story come on top) */
/* slips that send the clerk to the mines at the audit and at the end (the queue is shorter than it was, so fewer) */
const MINES=20;
const capOf=S=>S.day===1?7:S.day<4?9:S.day<8?11:S.day<13?13:S.day<20?15:S.day<26?17:19;
const shiftLen=S=>(S.day===1?230:S.day<5?270:S.day<13?310:350)*(S.up.stove?1.1:1)*(S.f.clock?1.03:1);
function beginShift(S){S.phase='shift';S.shift={i:0,t:0,told:[],over:0};S.today={done:0,right:0,wrong:0,fines:0,pay:0,held:0,gift:0,slips:[]};return S}
/** Three faces of the morning; people of the story hang there on their day. */
function wantedFor(S,day){if(day<8)return[];const w=wantedOf(S.seed,day),s=TALE.find(s=>s.day===day&&s.wanted);if(s)w[1]=storyFace(s);return w}
const nm=n=>Array.isArray(n)?n[0]:n;
const storyFace=s=>{const m=s.make;return makeFace(RNG(hash('face'+nm(m.name))),{id:'n'+hash(nm(m.name)),sex:m.sex,age:m.age,set:m.look,story:1})};
function storyT(S,s){const R=RNG(hash(S.seed+s.id)),m=s.make,T=person(R,S.day,{...m,name:nm(m.name),face:storyFace(s)});T.sid=s.id;T.label=m.name;T.exp=(s.must||[]).slice();if(s.wanted)T.wanted=1;if(s.id==='nessa3'&&S.f.ledger==='press'){T.nessaBook=1;T.exp=['weight']}if(s.talk)T.docs=[],T.talk=1;else if(s.mut)s.mut(T,R,S.day);
  if(s.soft){T.exp=SOFT.oldphoto.do(T,R)}return T}
const storyOf=T=>T.sid?TALE.find(s=>s.id===T.sid):null;
/** Who stands at the window next; null when the queue is done. After the bell only people with a story still come in. */
function nextTraveller(S,closed){const q=S.shift,left=TALE.filter(s=>s.day===S.day&&!q.told.includes(s.id)&&(!s.if||s.if(S.f))).sort((a,b)=>a.at-b.at);
  if(left.length&&(left[0].at<=q.i||closed)){return storyT(S,left[0])}if(closed)return null;const T=makeTraveller(RNG(hash(S.seed+'.'+S.day+'.'+q.i)),S.day,wantedFor(S,S.day));T.n=q.i;return T}
const applyFx=(S,fx)=>{if(fx)fx(S)};
/** What the clerk decided. act: yes, no, hold or talk. Returns {why,fine,pay}. */
function decide(S,T,act,st={}){const q=S.shift,s=storyOf(T),d=S.today,r={why:null,fine:0,pay:0};if(st.kept)d.kept=1;else delete d.kept;
  if(act!=='talk'){r.why=verdict(T,act,S.day,wantedFor(S,S.day),st);d.done++;if(r.why){d.wrong++;S.wrong++;S.slips++;r.fine=d.wrong<=2?0:5*(d.wrong-2);S.money-=r.fine;d.fines+=r.fine;d.slips.push(r.why)}else{r.pay=5+(act==='hold'&&S.day>=14?2:0);S.money+=r.pay;d.pay+=r.pay;d.right++;S.right++;if(act==='hold'){S.held++;d.held++}}}
  if(s){q.told.push(s.id);applyFx(S,s.fx&&s.fx[act]);if(s.id.startsWith('perize'))S.met++}q.i++;if(act==='hold'&&!r.why&&T.wanted!=null)S.f.gotWanted=1;if(act==='yes'&&!r.why&&T.soft&&st.printed)S.f.cleared=1;
  // the inspector reads the slips, and his men look under the floor
  if(s&&s.audit){if(S.slips>=MINES)S.end='mines';S.slips=0}if(s&&s.search&&S.f.gold===1)S.end='gold';return r}
/** An answer to a question; false when there is not enough money. */
function choose(S,opt){const c=opt.cost?opt.cost(S):0;if(c>0&&c>S.money)return false;S.money-=c;applyFx(S,opt.fx);return true}
/* ---------- the evening ---------- */
const rentOf=S=>15+2*(S.day/7|0)+(S.f.room?4:0)+(S.day>=20?3:0),foodOf=S=>S.f.loaf?0:3*alive(S).length,heatOf=S=>(S.day<11?8:S.day<21?10:12)+(S.f.plough==='no'&&S.day>=14?3:0),medOf=S=>S.f.ilse?3:6;
const homeOf=S=>HOME.filter(h=>h.day===S.day&&(!h.if||h.if(S.f))&&(!h.who||!S.fam[h.who].gone));
function beginHome(S){S.phase='home';S.home={asked:0,rent:rentOf(S)};S.money-=S.home.rent;S.cleanRun=S.today.wrong?0:S.cleanRun+1;return S}
/** w={food,heat,med:{who:1}}; what cannot be paid is not bought. Returns what happened. */
function night(S,w){const ev=[],buy=c=>{if(c>S.money&&c>0)return false;S.money-=c;return true};const food=(w.food||!!S.f.loaf)&&buy(foodOf(S)),heat=w.heat&&buy(heatOf(S));delete S.f.loaf;const R=RNG(hash('home'+S.seed+S.day));
  for(const k of alive(S)){const m=S.fam[k];m.hunger=food?Math.max(0,m.hunger-1):m.hunger+1;if(heat)m.cold=0;else m.cold+=S.f.room||S.f.socks===1?.7:1;
    if(m.sick){if(w.med&&w.med[k]&&buy(medOf(S))){m.sick=0;ev.push([k,'well'])}else{m.sick+=food&&heat?.5:1;if(m.sick>=4){m.gone=S.day;ev.push([k,'gone'])}else ev.push([k,'worse'])}}
    else if(m.hunger>=2||m.cold>=2||R.ok(S.f.serum==='no'&&S.day>16?.09:.035)){m.sick=1;ev.push([k,'ill'])}}
  if(S.money<0){if(S.f.owe)S.end='debt';else{S.f.owe=1;ev.push([null,'owe'])}}else delete S.f.owe;
  if(!alive(S).length)S.end='alone';if(!S.end&&S.day===24&&S.f.trap===1&&(S.f.bribe||0)>=2)S.end='bribe';return ev}
/** The last night's choice becomes an ending; to sleep leads to the 31st. */
function lastNight(S,id){const f=S.f;if(id==='gate')S.end=(f.lan||0)>=5&&f.ledger==='lan'?'lights':'dark';else if(id==='path')S.end=(f.cart?2:0)+(f.pp||0)>=alive(S).length+1?'path':'fewer';else if(['car','ward','oath'].includes(id))S.end=id;return S.end}
function lastDay(S){const f=S.f;S.end=S.slips>=MINES?'mines':f.ledger==='press'&&f.nessaout?'press':f.ledger==='marn'&&f.named?'capital':(f.war||0)>=2?'war':'stay';return S.end}
function nextDay(S){S.day++;S.phase='news';S.shift=null;S.today=null;S.home=null;return S}
const newsOf=S=>NEWS[S.day].filter(n=>!n[5]||n[5](S.f));
/* ---------- the queue that does not end ---------- */
const MODES={shift:{x:['One Shift','Tek Mesai'],d:['Eight minutes. Every right one counts.','Sekiz dakika. Her doğru karar sayılır.']},clean:{x:['No Slips','Fişsiz'],d:['The first mistake ends it.','İlk hata bitirir.']},long:{x:['Burning Candle','Yanan Mum'],d:['The candle burns down; a right one lengthens it, a wrong one bites.','Mum erir; doğru karar uzatır, yanlış ısırır.']}};
const LEVELS=[[5,['Permits','İzinler']],[12,['Goods and prints','Yük ve parmak izi']],[18,['Fever and animals','Humma ve hayvanlar']],[25,['All papers','Bütün belgeler']]];
const newRun=(mode,day,seed)=>({mode,day,seed,i:0,t:0,left:mode==='shift'?480:mode==='long'?120:0,score:0,right:0,wrong:0,streak:0,over:0});
const runT=E=>{const T=makeTraveller(RNG(hash(E.seed+'e'+E.i)),E.day,wantedOf(E.seed,E.day));T.n=E.i;return T};
function runDecide(E,T,act,st){const why=verdict(T,act,E.day,wantedOf(E.seed,E.day),st);E.i++;if(why){E.wrong++;E.streak=0;if(E.mode==='clean')E.over=1;if(E.mode==='long')E.left-=30;if(E.mode==='shift')E.score=Math.max(0,E.score-5)}else{E.right++;E.streak++;E.score+=5+Math.min(5,E.streak>>1)+(T.docs.length>3?3:0);if(E.mode==='long')E.left=Math.min(150,E.left+22)}return{why,fine:0,pay:0}}
function medalCheck(S){const got=[],g=(k,c)=>{if(c&&!BOOK.medals[k]){BOOK.medals[k]=1;got.push(k)}};if(S){g('first',S.day>=1&&S.phase==='home');g('clean',S.phase==='home'&&S.today&&S.today.done>4&&!S.today.wrong);g('clean5',S.cleanRun>=5);g('twelve',S.today&&S.today.done>=12);g('held',S.held>=10);g('wanted',S.f.gotWanted);g('print',S.f.cleared);g('perize',S.met>=5);g('mule',S.f.duman===1);g('whole',S.day===31&&alive(S).length===4);g('month',S.day===31&&S.phase==='home')}
  g('hundred',BOOK.tot.right>=100);const e=Object.keys(BOOK.endings).length;g('ends5',e>=5);g('ends16',e>=Object.keys(ENDS).length);g('endless',Object.values(BOOK.best).some(v=>v>=100));return got}
/* mornings are kept in a tree */
function keepMorning(S){const id='n'+(++BOOK.n);BOOK.nodes[id]={p:BOOK.cur,day:S.day,s:copy(S)};BOOK.cur=id;BOOK.live=copy(S);saveBook();return id}
const keepLive=S=>{BOOK.live=copy(S);saveBook()};
