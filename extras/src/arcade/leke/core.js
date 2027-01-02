/* Blot: the rules. No page and no picture in here, so the same file also runs on its own for the balance test. */
const TR=(typeof navigator!=='undefined'&&(navigator.language||'').toLowerCase().startsWith('tr')),t=(e,r)=>TR?r:e;
const clamp=(v,a,b)=>v<a?a:v>b?b:v;
/** What the ink can become: [id, branch, price, what must come first, name, what it does, effect]. */
const CH=[
 ['w1','w',5,0,t('Letters','Mektuplar'),t('Sealed letters carry it over every land border.','Mühürlü mektuplar onu kara sınırlarından geçirir.'),{land:1.2,spread:.012}],
 ['w2','w',7,0,t('Handshakes','Tokalaşma'),t('One hand stains the next.','Bir el ötekini lekeler.'),{spread:.030}],
 ['w3','w',8,0,t('Bilge water','Sintine suyu'),t('Every ship takes some along.','Her gemi biraz götürür.'),{sea:1.4}],
 ['w4','w',10,'w1',t('Sky post','Hava postası'),t('Airships drop stained mail sacks far inland.','Zeplinler lekeli posta çuvallarını uzaklara bırakır.'),{air:1.6}],
 ['w5','w',12,'w2',t('Blue rain','Mavi yağmur'),t('It comes down with the rain in wet lands.','Yağışlı yerlerde yağmurla iner.'),{wet:.45,spread:.012}],
 ['w6','w',17,'w4',t('Newsprint','Gazete baskısı'),t('The morning paper stains a whole city by noon.','Sabah gazetesi öğlene kadar bütün şehri lekeler.'),{spread:.040,rich:.2,mark:.5}],
 ['m1','m',4,0,t('Blue fingertips','Mavi parmak uçları'),t('Small, and easily passed on. Someone may notice.','Küçük ve kolay bulaşır. Biri fark edebilir.'),{spread:.020,mark:.4}],
 ['m2','m',8,'m1',t('Written dreams','Yazılı rüyalar'),t('Sleepers write all night. Drops gather faster.','Uyuyanlar bütün gece yazar. Damlalar daha hızlı birikir.'),{drops:.45,mark:.4}],
 ['m3','m',11,'m1',t('Lost words','Kayıp sözcükler'),t('Scholars forget the word they need. The powder is late.','Bilginler aradıkları sözcüğü unutur. Toz gecikir.'),{slow:.18,mark:.7}],
 ['m4','m',14,'m2',t('Paper skin','Kâğıt ten'),t('Spreads very fast, and nobody can miss it.','Çok hızlı yayılır, görmeyen kalmaz.'),{spread:.050,mark:1.5}],
 ['m5','m',15,'m3',t('Grey sleep','Gri uyku'),t('The stained begin to fade into sleep. Sleepers pass nothing on, and make no powder.','Lekeliler solup uykuya dalar. Uyuyan bulaştırmaz, toz da yapamaz.'),{fade:.006,mark:1}],
 ['m6','m',23,'m5',t('Blank pages','Boş sayfalar'),t('The fading quickens and the workshops fall silent.','Solma hızlanır, atölyeler susar.'),{fade:.014,slow:.22,mark:1.2}],
 ['n1','n',7,0,t('Frostproof','Donmaz'),t('Cold lands no longer slow it.','Soğuk yerler onu yavaşlatmaz.'),{cold:1}],
 ['n2','n',7,0,t('Sunfast','Solmaz'),t('Heat and dust no longer dry it.','Sıcak ve toz onu kurutmaz.'),{hot:1}],
 ['n3','n',10,0,t('Soapfast','Çıkmaz'),t('Rich cities scrub in vain.','Zengin şehirler boşuna ovalar.'),{rich:.7}],
 ['n4','n',13,'n3',t('Second recipe','İkinci tarif'),t('The workshops must begin a page again: the powder falls back.','Atölyeler bir sayfayı baştan yazar: toz geriler.'),{back:9,slow:.08}],
 ['n5','n',14,'n1',t('Under the door','Kapı altından'),t('Closed harbours and borders let a little through.','Kapalı liman ve sınırlardan biraz sızar.'),{leak:1}],
 ['n6','n',21,'n4',t('Never the same','Hep başka'),t('It changes while they study it. The powder needs more work.','Onlar incelerken değişir. Toz daha çok iş ister.'),{need:.35}]];
const CI=Object.fromEntries(CH.map(c=>[c[0],c]));
/** What falls on the atlas: [id, name, how it differs, stain colours]. */
const KINDS=[['ink',t('Ink','Mürekkep'),t('Goes anywhere, good at nothing in particular.','Her yere gider, hiçbir şeyde ayrıca usta değildir.'),['#4a58c0','#6348b4']],
 ['mould',t('Mould','Küf'),t('Slow and quiet. Loves wet lands; hardly anyone notices it.','Yavaş ve sessiz. Yağışlı yerleri sever, kimse kolay fark etmez.'),['#4e7a34','#6d8a2c']],
 ['frost',t('Rime','Kırağı'),t('Races through cold lands, struggles in hot ones. The powder comes slowly.','Soğuk yerlerde koşar, sıcakta zorlanır. Toz ağır gelir.'),['#3a93b8','#5aa9c9']],
 ['moth',t('Paper moths','Kâğıt güveleri'),t('Fly over seas and now and then eat a page of the recipe. Poor walkers.','Denizleri uçup geçer, arada tarifin bir sayfasını yer. Karada ağırdır.'),['#7a6248','#93805e']],
 ['rust',t('Rust','Pas'),t('Thrives on the iron of rich cities; slow among the poor.','Zengin şehirlerin demirinde coşar, yoksul yerlerde yavaştır.'),['#b4581e','#c9772c']]];
/** The atlas it falls on: [id, name, what is different]. */
const SCEN=[['std',t('The old atlas','Eski atlas'),t('The world as it is.','Dünya olduğu gibi.')],
 ['noship',t('No ships','Gemisiz dünya'),t('Hard: the harbours are silted up, airships do the work.','Zor: limanlar dolmuş, iş zeplinlerde.')],
 ['winter',t('The long winter','Uzun kış'),t('Everything moves slowly, and warm lands are not warm.','Her şey ağır ilerler, sıcak yerler bile sıcak değil.')],
 ['guard',t('On its guard','Dünya tetikte'),t('They know from the first day. You start with more drops.','İlk günden biliyorlar. Daha çok damlayla başlarsın.')],
 ['isles',t('Island world','Ada dünyası'),t('Land borders barely leak; ships carry everything.','Kara sınırları zor geçilir, her şeyi gemiler taşır.')],
 ['fairs',t('Year of fairs','Fuar yılı'),t('A great fair opens again and again.','Durmadan büyük bir fuar açılır.')]];
/** The rules of one game, kept in S. say(kind, region, extra) tells the page what happened. */
function Sim(S,say=()=>{}){
  const R=MAP.R,N=R.length,POP=R.reduce((a,r)=>a+r.p,0),D=[{k:.0098,al:.75,sp:1.12},{k:.0120,al:1,sp:1},{k:.0150,al:1.25,sp:.93}][S.lv];
  const rnd=()=>{S.sd=(S.sd+0x6D2B79F5)|0;let x=Math.imul(S.sd^S.sd>>>15,1|S.sd);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296};
  const A={r:S.r,rnd,POP,T:null,stat:{i:0,f:0,h:1}};
  A.sum=()=>{const T={spread:.088*D.sp,land:1,sea:1,air:1,cold:0,hot:0,wet:0,rich:0,mark:.35,fade:0,slow:0,drops:0,leak:0,need:0};for(const k in S.got)for(const e in CI[k][6])if(e in T)T[e]+=CI[k][6][e];const k=S.k,sc=S.sc;if(k==='mould'){T.spread*=.86;T.wet+=.5;T.mark-=.18}if(k==='frost'){T.cold=1;T.need+=.18}if(k==='moth'){T.sea*=1.6;T.air*=1.7;T.land*=.65}
    if(sc==='noship'){T.sea*=.35;T.air*=2.6;T.land*=1.25}if(sc==='isles'){T.land*=.3;T.sea*=1.9;T.air*=1.3}if(sc==='winter')T.spread*=.88;A.T=T};
  A.can=k=>{const c=CI[k];return!S.got[k]&&(!c[3]||S.got[c[3]])};
  A.buy=k=>{const c=CI[k];if(!A.can(k)||S.drops<c[2])return false;S.drops-=c[2];S.got[k]=S.day||1;if(c[6].back&&S.cure>0)S.cure=Math.max(0,S.cure-c[6].back);A.sum();return true};
  A.seed=(j,amt,at)=>{const r=S.r[j];if(r.i+r.f>0)return false;r.i=amt;r.o=at||R[j].l;r.on=S.day;S.reach++;say('new',j);if(S.day>0)A.bubble(j,2+(rnd()<.4?1:0),1);return true};
  A.bubble=(j,v,nw)=>{const p=R[j].pt,k=Math.floor(rnd()*p.length/2);S.bub.push({j,v,x:p[2*k],y:p[2*k+1],d:S.day,nw:nw?1:0})};
  const ev=k=>S.ev&&S.ev.k===k?S.ev:null;
  A.speed=j=>{const q=R[j],r=S.r[j],T=A.T;let b=T.spread;if(S.k==='frost')b*=q.c==='c'?1.4:q.c==='h'?.72:1.05;if(S.k==='rust')b*=q.w>.6?1.5:q.w<.3?.8:1;if(S.sc==='winter'&&q.c==='h'&&!T.cold)b*=.9;if(q.c==='c')b*=.5+.5*T.cold;if(q.c==='h')b*=.74+.26*T.hot;if(q.r===0)b*=.84+.16*T.hot;if(q.r===2)b*=1.08+T.wet;b*=1-Math.max(0,.46*q.w*(1-(S.k==='rust'?1:T.rich)));
    b*=1-(r.al>.25?.14:0)-(r.al>.75?.2:0);if(ev('fair')&&S.ev.j===j)b*=1.5;if(ev('rain')&&q.r===2)b*=1.35;if(ev('cold')&&q.c==='c')b*=.7;return b};
  A.shut=(j,w)=>S.r[j].al>(w==='sea'?.45:w==='air'?.6:.75);
  /** One ship or airship sets out; it carries ink if somebody aboard does. */
  A.sail=(a,b,w)=>{const leak=A.T.leak&&rnd()<.3;if((A.shut(a,w)||A.shut(b,w))&&!leak)return null;if(w==='air'&&ev('post'))return null;const r=S.r[a];return{ink:r.i>0&&rnd()<clamp(Math.pow(r.i,.42)*.42*A.T[w],0,.93)}};
  A.land=(a,b,w)=>{if(A.shut(b,w)&&!A.T.leak)return;const q=R[b],at=w==='sea'&&q.port?q.port:q.l;A.seed(b,2e-4,at)};
  const EV=['fair','post','rain','print','moth','sale','cold'];
  A.tick=()=>{S.day++;const T=A.T;if(S.sc==='guard'&&!S.known&&S.day>1){S.known=1;say('known',Math.max(0,S.r.findIndex(r=>r.i>0)))}if(S.k==='moth'&&S.day%45===0&&S.cure>6){S.cure-=3;say('ev',-1,'moth')}if(S.sc==='fairs'&&S.day>=S.nx-14&&!S.ev){const c=R.map((r,j)=>j).filter(j=>R[j].air&&S.r[j].al<.5);if(c.length){S.ev={k:'fair',j:c[Math.floor(rnd()*c.length)],to:S.day+18};say('ev',S.ev.j,'fair')}}let I=0,F=0,vis=0,lab=0,full=0;
    for(let j=0;j<N;j++){const q=R[j],r=S.r[j];
      if(r.i>0){const h=1-r.i-r.f,b=A.speed(j);let d=b*r.i*h+(r.i>.5?h*.012:0);if(d>h)d=h;r.i+=d;if(T.fade){const g=r.i*T.fade;r.i-=g;r.f+=g}if(1-r.i-r.f<.004){r.i=1-r.f;if(!r.fu){r.fu=1;S.full++;say('full',j)}}
        if(r.i>.0008)for(const k of q.adj)if(S.r[k].i+S.r[k].f===0){let p=.05*T.land*Math.min(1,Math.pow(r.i,.6)*1.6);if(A.shut(j,'land')||A.shut(k,'land'))p*=T.leak?.25:.02;if(rnd()<p){const o=R[k].pt;let bd=1e9,at=null;for(let n=0;n<o.length;n+=2){const e=Math.hypot(o[n]-(r.o?q.l[0]:0),o[n+1]-q.l[1]);if(e<bd){bd=e;at=[o[n],o[n+1]]}}A.seed(k,2e-4,at)}}}
      const s=r.i+r.f,w=q.p/POP;I+=r.i*w;F+=r.f*w;const v=s*(.25+T.mark*.42);vis+=v*(.5*w+.5/N);
      const go=S.known?clamp(v*1.5*D.al+S.fear*.62,0,1):0,o=r.al;r.al+=(go-r.al)*.045;if(o<=.45&&r.al>.45&&q.port)say('sea',j);if(o<=.6&&r.al>.6&&q.air)say('air',j);if(o<=.75&&r.al>.75)say('gate',j);
      lab+=(w*.65+.35/N)*(.22+q.w)*(1-r.f)*(.15+r.al)}
    A.stat={i:I,f:F,h:1-I-F};S.fear=clamp(vis*1.5*D.al,0,1);
    if(!S.known&&vis*D.al>.022){S.known=S.day;say('known',S.r.reduce((m,r,j)=>r.i+r.f>S.r[m].i+S.r[m].f?j:m,0))}
    if(S.known){const o=S.cure;S.cure+=100*D.k*Math.max(.34,lab)*(1-Math.min(.6,T.slow))/(1+T.need)*(ev('print')?1.45:1);for(const m of[25,50,75,90])if(o<m&&S.cure>=m)say('cure',-1,m)}
    // drops come up where the ink is deep
    S.acc+=(.05+.30*Math.pow(I,.7))*(1+T.drops)*(S.day<40?1.5:1);if(S.acc>=1){S.acc=0;const l=[];for(let j=0;j<N;j++)if(S.r[j].i>.02)l.push(j);if(l.length)A.bubble(l[Math.floor(rnd()*l.length)],rnd()<.3?2:1)}
    if(S.known&&S.cure>6&&S.day%19===0&&rnd()<.8){const l=[];for(let j=0;j<N;j++)if(R[j].w>.4&&S.r[j].f<.6)l.push(j);if(l.length){A.bubble(l[Math.floor(rnd()*l.length)],0);S.bub[S.bub.length-1].sack=1}}
    for(let n=S.bub.length;n--;)if(S.day-S.bub[n].d>(S.bub[n].sack?16:30)){const b=S.bub[n];S.bub.splice(n,1);if(b.sack)S.cure+=.35;else say('dry',b.j,b)}
    if(S.ev&&S.day>S.ev.to)S.ev=null;if(S.day>=S.nx){S.nx=S.day+38+Math.floor(rnd()*30);let k=EV[Math.floor(rnd()*EV.length)];if(k==='moth'&&S.cure<12||k==='print'&&!S.known)k='sale';
      if(k==='moth'){S.cure-=5;say('ev',-1,k)}else if(k==='sale'){const l=S.r.map((r,j)=>r.i>.01?j:-1).filter(j=>j>=0);if(l.length){A.bubble(l[Math.floor(rnd()*l.length)],4);say('ev',-1,k)}}
      else{let j=-1;if(k==='fair'){const c=R.map((r,j)=>j).filter(j=>R[j].air&&S.r[j].al<.5);if(!c.length)return A.end(I);j=c[Math.floor(rnd()*c.length)]}S.ev={k,j,to:S.day+(k==='post'?16:26)};say('ev',j,k)}}
    A.end(I)};
  A.end=I=>{if(S.over)return;if(S.full>=N)S.over='win';else if(S.cure>=100){S.cure=100;S.over='cure'}else if(S.reach>0&&I<1e-9&&S.r.every(r=>r.i<1e-9))S.over='dry';if(S.over)say('over',-1,S.over)};
  A.sum();return A}
Sim.fresh=(lv,seed,k='ink',sc='std')=>({v:1,lv,k,sc,sd:seed|0,day:0,drops:[7,5,4][lv]+(sc==='guard'?6:0),got:{},r:MAP.R.map(()=>({i:0,f:0,al:0})),bub:[],cure:0,known:0,fear:0,acc:0,nx:46,ev:null,reach:0,full:0,col:0,spill:0,start:-1,over:''});
