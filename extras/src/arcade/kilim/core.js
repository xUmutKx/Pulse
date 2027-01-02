/* Woven Road / Kilim Yolu: the rules. No page here, so the same file can be played by a test.
   The world is 17 x 11 places; the road is a closed loop that is the same left and right, like a carpet. */
const TR=(typeof navigator!=='undefined'&&navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
const MW=17,MH=11,R=Math.random,ri=n=>Math.floor(R()*n),pick=l=>l[ri(l.length)],key=(x,y)=>x+','+y,N4=[[1,0],[-1,0],[0,1],[0,-1]];
/* at: land = any bare place, side = bare place that touches the road, road = a bare step of the road */
const CARDS={
 peak:{at:'land',w:10,n:t('Peak','Dağ'),d:t('+6 health. Each peak beside it adds 2 more. Four in a square become a High Peak.','+6 can. Yanındaki her dağ 2 can daha verir. Kare olan dört dağ Ulu Dağ olur.')},
 poplar:{at:'land',w:9,n:t('Tree of life','Hayat ağacı'),d:t('You strike 2% faster.','%2 daha hızlı vurursun.')},
 pasture:{at:'land',w:10,n:t('Pasture','Yayla'),d:t('Mends 2 health every dawn.','Her şafakta 2 can onarır.')},
 stream:{at:'land',w:6,n:t('Running water','Su yolu'),d:t('Every land motif that touches it works half as much again.','Ona değen her arazi motifi yarı yarıya daha güçlü olur.')},
 horn:{at:'land',w:6,n:t("Ram's horn",'Koçboynuzu'),d:t('+0.5 to every blow.','Her darbeye +0,5.')},
 nest:{at:'side',w:9,n:t('Moth nest','Güve yuvası'),d:t('Every second dawn a moth or a grub comes to the road beside it. They carry good things.','İki şafakta bir yanındaki yola güve ya da tırtıl iner. Üstlerinde iyi şeyler taşırlar.')},
 eye:{at:'side',w:6,n:t('Evil eye','Nazar'),d:t('Foes on the road beside it start a fight with a fifth of their health gone.','Yanındaki yolda duran düşman dövüşe canının beşte biri eksik başlar.')},
 han:{at:'side',w:6,n:t('Caravanserai','Kervansaray'),d:t('Walking past it mends 4% of your health.','Önünden geçmek canının %4’ünü onarır.')},
 burr:{at:'road',w:10,n:t('Burdock','Pıtrak'),d:t('Every second dawn a burr grows here. It pricks whoever strikes it, and gives dye.','İki şafakta bir burada pıtrak biter. Vuranı dikenler, boya bırakır.')},
 village:{at:'road',w:7,n:t('Hamlet','Oba'),d:t('Walking through mends 12 health and 4 more each lap. A pasture beside it gives wool each time.','İçinden geçmek 12 can onarır, her turda 4 fazlası. Yanında yayla varsa her geçişte yün verir.')},
 star:{at:'land',w:7,n:t('Star','Yıldız'),d:t('+3 dodge.','+3 kaçınma.')},
 hips:{at:'land',w:7,n:t('Hands on hips','Elibelinde'),d:t('+0.5 guard.','+0,5 koruma.')},
 scorp:{at:'land',w:6,n:t('Scorpion','Akrep'),d:t('+4 strike back.','+4 karşı vuruş.')},
 wolf:{at:'road',w:6,n:t("Wolf's mouth",'Kurt ağzı'),d:t('Every third dawn a wolf waits here. Hard to beat, better gear, silver.','Üç şafakta bir burada kurt bekler. Yenmesi zor; iyi eşya ve gümüş bırakır.')}};
const LANDS=['peak','poplar','pasture','horn','star','hips','scorp'];
const FOES={
 lint:{n:t('Lint','Tiftik'),hp:12,a:2.4,s:.7,x:1,r:'wool'},
 ravel:{n:t('Ravel','Sökük'),hp:10,a:3,s:.9,x:1,r:'wool',ev:.1},
 moth:{n:t('Moth','Güve'),hp:12,a:3,s:1.25,x:2,r:'dye',ev:.18,m:1},
 grub:{n:t('Grub','Tırtıl'),hp:26,a:3.6,s:.55,x:2,r:'wool',df:1,m:1},
 burr:{n:t('Burr','Pıtrak'),hp:18,a:2.8,s:.65,x:2,r:'dye',th:.15},
 wolf:{n:t('Wolf','Kurt'),hp:34,a:5.6,s:.85,x:4,r:'silver',cr:.2,lk:1},
 boss:{n:t("The Great Moth","Ulu Güve"),hp:270,a:7.8,s:.95,x:20,r:'silver',lk:2,m:1,big:1}};
const SLOT={needle:t('Needle','İğne'),thimble:t('Thimble','Yüksük'),coat:t('Coat','Kaftan'),charm:t('Charm','Muska')},SLOTS=Object.keys(SLOT);
const TIER=[t('Plain','Düz'),t('Dyed','Boyalı'),t('Silk','İpek'),t('Golden','Altın telli')];
const STAT={dmg:[t('blow','darbe'),0,1],hp:[t('health','can')],df:[t('guard','koruma'),0,1],spd:[t('speed','hız'),1],ev:[t('dodge','kaçınma'),1],vp:[t('drain','can çalma'),1],rg:[t('mending a second','saniyede onarım'),0,1],ct:[t('strike back','karşı vuruş'),1],sw:[t('hits all','hepsine vurma'),1]};
const TRAITS={
 twice:[t('Double stitch','Çift dikiş'),t('Every fourth blow lands twice.','Her dördüncü darbe iki kez iner.')],
 thick:[t('Thick wool','Kalın yün'),t('+15% health.','+%15 can.')],
 long:[t('Long thread','Uzun iplik'),t('20% of each blow reaches every foe.','Her darbenin %20’si bütün düşmanlara geçer.')],
 patch:[t('Patchwork','Yamalı'),t('Every card you lay mends 5 health.','Koyduğun her kart 5 can onarır.')],
 night:[t('Night eyes','Gece gözü'),t('You strike 25% faster after dusk.','Gün batınca %25 hızlı vurursun.')],
 bane:[t('Mothbane','Güve otu'),t('+35% against moths, grubs and their queen.','Güvelere, tırtıllara ve kraliçelerine +%35.')],
 tough:[t('Tight knot','Sıkı düğüm'),t('Below a third of your health, blows hurt 35% less.','Canın üçte birin altındayken darbeler %35 az yakar.')],
 magpie:[t('Magpie','Saksağan'),t('Finer gear drops more often.','İnce işli eşya daha sık düşer.')]};
/* the home village: [cost wool, dye, silver] for each step */
const BUILD={
 kitchen:{n:t('Soup kitchen','Aşevi'),c:[[10,2,0],[24,8,1],[50,18,5]],d:[t('+15 health on the road','Yolda +15 can'),t('+15 more, and the Knot mends more','+15 daha, Düğüm de daha çok onarır'),t('+20 more','+20 daha')]},
 dye:{n:t('Dyehouse','Boyahane'),c:[[14,4,0],[28,12,2],[46,22,5]],d:[t('New motif: Running water','Yeni motif: Su yolu'),t("New motif: Ram's horn",'Yeni motif: Koçboynuzu'),t('New motif: Caravanserai','Yeni motif: Kervansaray')]},
 smith:{n:t('Needle smith','İğneci'),c:[[16,6,0],[32,12,3],[60,24,8]],d:[t('You set out with a needle','Yola iğneyle çıkarsın'),t('...and a thimble','...bir de yüksükle'),t('...and a coat, all dyed','...bir de kaftanla; hepsi boyalı')]},
 watch:{n:t('Watchtower','Gözcü kulesi'),c:[[18,8,0],[34,16,3]],d:[t("New motif: Wolf's mouth",'Yeni motif: Kurt ağzı'),t('New motif: Evil eye','Yeni motif: Nazar')]},
 stitch:{n:t('Stitch house','Nakış evi'),c:[[16,8,1],[30,14,3],[52,24,6]],d:[t('New motif: Star','Yeni motif: Yıldız'),t('New motif: Hands on hips','Yeni motif: Elibelinde'),t('New motif: Scorpion','Yeni motif: Akrep')]},
 loom:{n:t('Loom house','Dokuma evi'),c:[[20,10,1],[44,20,5]],d:[t('You set out with 5 cards, not 3','Yola 3 değil 5 kartla çıkarsın'),t('Cards drop more often','Kart daha sık düşer')]}};
const deckOf=b=>['peak','poplar','pasture','nest','burr','village',...(b.dye>0?['stream']:[]),...(b.dye>1?['horn']:[]),...(b.dye>2?['han']:[]),...(b.watch>0?['wolf']:[]),...(b.watch>1?['eye']:[]),...(b.stitch>0?['star']:[]),...(b.stitch>1?['hips']:[]),...(b.stitch>2?['scorp']:[])];
const needs=k=>{for(const[b,l]of[['dye',['stream','horn','han']],['watch',['wolf','eye']]]){const i=l.indexOf(k);if(i>=0)return[b,i+1]}return null};

/** A closed road: the outline of a shape of cells two steps wide, the same left and right. */
function road(){for(;;){const S=new Set(['3,2','4,2']),has=(i,j)=>S.has(i+','+j);let per=0;
  for(let n=0;n<40;n++){per=0;for(const c of S){const[i,j]=c.split(',').map(Number);for(const[a,b]of N4)if(!has(i+a,j+b))per++}if(per>=16)break;
   const[i,j]=pick([...S]).split(',').map(Number),[a,b]=pick(N4),x=i+a,y=j+b;if(x<1||x>6||y<1||y>3)continue;S.add(x+','+y);S.add(7-x+','+y)}
  if(per<16||per>18||S.size>15)continue;
  let bad=0;for(let i=0;i<8&&!bad;i++)for(let j=0;j<5;j++){const a=has(i,j),b=has(i+1,j),c=has(i,j+1),d=has(i+1,j+1);if(a===d&&b===c&&a!==b){bad=1;break}}
  // a hole: some empty cell that cannot reach the edge
  const seen=new Set(['0,0']),q=[[0,0]];while(q.length){const[i,j]=q.pop();for(const[a,b]of N4){const x=i+a,y=j+b,k=x+','+y;if(x<0||x>7||y<0||y>4||has(x,y)||seen.has(k))continue;seen.add(k);q.push([x,y])}}
  if(bad||seen.size+S.size!==40)continue;
  const nx={};for(const c of S){const[i,j]=c.split(',').map(Number);if(!has(i,j-1))nx[i+','+j]=[i+1,j];if(!has(i+1,j))nx[i+1+','+j]=[i+1,j+1];if(!has(i,j+1))nx[i+1+','+(j+1)]=[i,j+1];if(!has(i-1,j))nx[i+','+(j+1)]=[i,j]}
  let b=-1;for(const c of S){const[i,j]=c.split(',').map(Number);if(i===4)b=Math.max(b,j)}let p=[4,b+1];const s=key(...p),out=[];do{const n=nx[key(...p)];if(!n)break;out.push([p[0]*2,p[1]*2],[p[0]+n[0],p[1]+n[1]]);p=n}while(key(...p)!==s);
  if(out.length===per*2)return out}}

const mkItem=(slot,lv,tier)=>{const s={},q=.85+R()*.3,f=(v,d=0)=>+v.toFixed(d);
  if(slot==='needle')s.dmg=f((1.6+1.25*lv)*q,1);if(slot==='thimble')s.df=f((.5+.42*lv)*q,1);if(slot==='coat')s.hp=f((9+7*lv)*q);
  const sub={dmg:()=>f(.3+.3*lv,1),hp:()=>f(4+3*lv),df:()=>f(.2+.16*lv,1),spd:()=>f(4+ri(4)+lv*.6),ev:()=>f(3+ri(3)+lv*.3),vp:()=>f(3+ri(3)+lv*.25),rg:()=>f(.15+.11*lv,1),ct:()=>f(6+ri(6)+lv*.5),sw:()=>f(8+ri(8))};
  let n=tier+(slot==='charm'?1:0);const l=Object.keys(sub).filter(k=>!s[k]&&!(slot==='charm'&&k==='dmg'));while(n-->0&&l.length){const k=l.splice(ri(l.length),1)[0];s[k]=sub[k]()}
  return{slot,lv,tier,s}};
const worth=i=>i?Object.entries(i.s).reduce((n,[k,v])=>n+v*({dmg:6,hp:.55,df:9,spd:1,ev:1.3,vp:1.9,rg:13,ct:.7,sw:.5})[k],0):0;

/** One walk. H: the home {b:{kitchen..}}, lv: 0 calm, 1 normal, 2 hard. */
function newRun(b,lv){const p=road(),G={v:1,lv,b:{...b},path:p,at:0,lap:1,day:0,clock:0,road:{},land:{},mobs:{},hand:[],bag:[],gear:{},hp:0,xp:0,lvl:1,due:0,tr:[],res:{wool:0,dye:0,silver:0},weave:0,need:36,boss:0,kills:0,pairs:0,home:0,last:0,steps:0};
  G.deck=deckOf(b);const s=b.smith||0;if(s>0)G.gear.needle=mkItem('needle',1,s>2?1:0);if(s>1)G.gear.thimble=mkItem('thimble',1,s>2?1:0);if(s>2)G.gear.coat=mkItem('coat',1,1);
  const st=['pasture','burr','peak','nest','pasture'];for(let i=0;i<(b.loom>0?5:3);i++)G.hand.push(st[i]);
  G.hp=stats(G).hp;for(let i=0;i<3;i++)spawn(G,pick(['lint','ravel']),5+i*Math.floor((p.length-8)/3)+ri(4));return G}
const spawn=(G,k,i)=>{i=(i+G.path.length)%G.path.length;if(i===0)return false;const l=G.mobs[i]=G.mobs[i]||[];if(l.length>=3)return false;l.push(k);return true};
const idx=(G,x,y)=>G.path.findIndex(p=>p[0]===x&&p[1]===y),by=(G,x,y)=>N4.map(([a,b])=>idx(G,x+a,y+b)).filter(i=>i>=0);
const twin=(G,x,y)=>{const k=G.land[key(x,y)];return!!k&&(x===8||G.land[key(16-x,y)]===k)};
const twinR=(G,i)=>{const k=G.road[i],[x,y]=G.path[i];return!!k&&x!==8&&G.road[idx(G,16-x,y)]===k};
const high=(G,x,y)=>{const p=(a,b)=>G.land[key(a,b)]==='peak';if(!p(x,y))return false;for(const a of[0,-1])for(const b of[0,-1])if(p(x+a,y+b)&&p(x+a+1,y+b)&&p(x+a,y+b+1)&&p(x+a+1,y+b+1))return true;return false};
function can(G,k,x,y){const c=CARDS[k];if(x<0||y<0||x>=MW||y>=MH)return false;const i=idx(G,x,y);if(c.at==='road')return i>0&&!G.road[i];if(i>=0||G.land[key(x,y)])return false;return c.at==='land'||by(G,x,y).length>0}
function stats(G){const s={hp:55,dmg:4,df:0,spd:0,ev:3,vp:0,rg:.15,ct:0,sw:0,dawn:0};const k=G.b.kitchen||0;s.hp+=[0,15,30,50][k];
  for(const q in G.land){const c=G.land[q];if(!LANDS.includes(c))continue;const[x,y]=q.split(',').map(Number);let m=twin(G,x,y)?1.5:1;for(const[a,b]of N4)if(G.land[key(x+a,y+b)]==='stream')m+=.5;
   if(c==='peak'){let v=6;for(const[a,b]of N4)if(G.land[key(x+a,y+b)]==='peak')v+=2;if(high(G,x,y))v+=5;s.hp+=v*m}else if(c==='poplar')s.spd+=2*m;else if(c==='pasture')s.dawn+=2*m;else if(c==='star')s.ev+=3*m;else if(c==='hips')s.df+=.5*m;else if(c==='scorp')s.ct+=4*m;else s.dmg+=.5*m}
  for(const q of SLOTS){const g=G.gear[q];if(g)for(const a in g.s)s[a]+=g.s[a]}
  if(G.tr.includes('thick'))s.hp*=1.15;if(G.tr.includes('long'))s.sw+=20;s.hp=Math.round(s.hp);s.ev=Math.min(45,s.ev);return s}
const night=G=>G.clock>.58;
const heal=(G,n,S)=>{const m=(S||stats(G)).hp,o=G.hp;G.hp=Math.min(m,G.hp+n);return Math.round(G.hp-o)};
/** Lays card number n of the hand. Gives what came of it, or null. */
function lay(G,n,x,y){const k=G.hand[n];if(!k||!can(G,k,x,y))return null;const was=stats(G).hp,hi=high(G,x-1,y)+high(G,x+1,y)+high(G,x,y-1)+high(G,x,y+1);G.hand.splice(n,1);const i=idx(G,x,y);if(i>=0)G.road[i]=k;else G.land[key(x,y)]=k;
  G.weave++;G.res.wool++;if(k==='peak')G.hp+=Math.max(0,stats(G).hp-was);if(G.tr.includes('patch'))heal(G,5);const pair=i>=0?twinR(G,i):twin(G,x,y)&&x!==8;if(pair)G.pairs++;
  if(!G.boss&&G.weave>=G.need)G.boss=1;return{k,pair,high:k==='peak'&&high(G,x,y)&&!hi}}
function dawn(G){G.day++;const S=stats(G),L=G.path.length,ev=[];const h=heal(G,S.dawn,S);if(h)ev.push(['dawn',h]);
  let n=2+(R()<.5?1:0)+Math.floor(G.lap/4);while(n-->0)for(let q=0;q<9;q++){const i=1+ri(L-1),f=(i-G.at+L)%L;if(f<2||(G.mobs[i]||[]).length>1)continue;spawn(G,pick(['lint','lint','ravel']),i);break}
  for(const i in G.road){const k=G.road[i],w=G.day+ +i;if(k==='burr'&&w%2===0)spawn(G,'burr',+i);if(k==='wolf'&&w%3===0&&!(G.mobs[i]||[]).includes('wolf'))spawn(G,'wolf',+i)}
  for(const q in G.land)if(G.land[q]==='nest'){const[x,y]=q.split(',').map(Number);if((G.day+x+y)%2===0){const l=by(G,x,y).filter(i=>i>0&&(G.mobs[i]||[]).length<3);if(l.length)spawn(G,R()<.65?'moth':'grub',pick(l))}}return ev}
/** Steps onto place i of the road. */
function enter(G,i){G.steps++;const[x,y]=G.path[i],ev=[],S=stats(G);if(i===0){G.lap++;ev.push(['lap',heal(G,S.hp*(.2+(G.b.kitchen>1?.1:0)),S)])}
  if(G.road[i]==='village'){ev.push(['mend',heal(G,12+4*(G.lap-1),S)]);if(N4.some(([a,b])=>G.land[key(x+a,y+b)]==='pasture')){G.res.wool+=2;ev.push(['got','wool',2])}}
  for(const[a,b]of N4)if(G.land[key(x+a,y+b)]==='han'){const h=heal(G,S.hp*.04,S);if(h)ev.push(['mend',h])}
  if(i===0&&G.boss===1)ev.push(['fight']);else if((G.mobs[i]||[]).length)ev.push(['fight']);else if(i===0&&G.home)ev.push(['home']);return ev}
const HARD=[.78,1,1.25];
function foe(G,k){const f=FOES[k],m=(1+.33*(G.lap-1)+.016*(G.lap-1)**2)*HARD[G.lv],hp=Math.round(f.hp*(f.big?1+.14*(G.lap-1):m)*(f.big?HARD[G.lv]:1));return{k,hp,max:hp,a:f.a*(f.big?(1+.12*(G.lap-1))*HARD[G.lv]:1+(m-1)*.72),s:f.s,cd:.5+R()*.8,hit:0,atk:0}}
function fight(G){const i=G.at,boss=i===0,B={i,boss,f:[],cd:.35,n:0,t:0,ev:[]};B.f=(boss?['moth','boss']:G.mobs[i]).map(k=>foe(G,k));const[x,y]=G.path[i];
  if(!boss&&N4.some(([a,b])=>G.land[key(x+a,y+b)]==='eye')){for(const f of B.f)f.hp=Math.ceil(f.hp*.8);B.eye=1}return B}
/** The fight goes on by d seconds. Gives 'won', 'lost' or nothing; what happened is added to B.ev: [who, what, number]. */
function blow(G,B,d){const S=stats(G);B.t+=d;G.hp=Math.min(S.hp,G.hp+S.rg*d);const strike=(j,m=1,back)=>{const f=B.f[j];if(!f||f.hp<=0)return;const F=FOES[f.k];if(R()<(F.ev||0)){B.ev.push([j,'miss']);return}let v=S.dmg*(.8+R()*.4)*m;if(F.m&&G.tr.includes('bane'))v*=1.35;v=Math.max(1,v-(F.df||0)*(1+G.lap*.12));f.hp-=v;f.hit=1;B.ev.push([j,back?'back':'hit',v]);if(S.vp)heal(G,v*S.vp/100,S);if(F.th&&!back&&m===1){const q=v*F.th;G.hp-=q;if(q>=.5)B.ev.push([-1,'prick',q])}};
  B.cd-=d;if(B.cd<=0){B.cd+=1.05/(1+(S.spd+(G.tr.includes('night')&&night(G)?25:0))/100);const j=B.f.findIndex(f=>f.hp>0);B.n++;B.sw=1;strike(j);if(G.tr.includes('twice')&&B.n%4===0)strike(j);if(S.sw)B.f.forEach((f,q)=>{if(q!==j)strike(q,S.sw/100)})}
  B.f.forEach((f,j)=>{if(f.hp<=0)return;const F=FOES[f.k];f.cd-=d;if(f.cd<=0){f.cd+=1.1/f.s;f.atk=1;if(R()*100<S.ev){B.ev.push([-1,'miss']);return}let v=f.a*(.8+R()*.4)*(R()<(F.cr||0)?1.7:1);v=Math.max(v*.25,v-S.df);if(G.tr.includes('tough')&&G.hp<S.hp*.34)v*=.65;G.hp-=v;B.ev.push([-1,'hurt',v]);if(R()*100<S.ct)strike(j,1,1);
   if(F.big&&!B.called&&f.hp<f.max*.5){B.called=1;B.f.push(foe(G,'moth'),foe(G,'moth'));B.ev.push([j,'call'])}}});
  if(G.hp<=0){G.hp=0;return'lost'}return B.f.every(f=>f.hp<=0)?'won':''}
/** What is left behind after a won fight: [[kind, what, n]]. */
function spoils(G,B){const out=[],pair=!B.boss&&twinR(G,B.i);for(const f of B.f){const F=FOES[f.k];G.kills++;G.xp+=F.x;const n=(F.big?6:1)+(pair?1:0);G.res[F.r]+=n;out.push(['res',F.r,n]);
   if(R()<(G.b.loom>1?.6:.5)+(F.lk?.3:0))out.push(give(G));
   if(R()<.3+(F.m?.12:0)+(F.lk?.45:0)){let q=R()+(F.lk||0)*.16+(G.tr.includes('magpie')?.12:0)+Math.min(.14,G.lap*.014);const it=mkItem(pick(SLOTS),G.lap+(F.lk?1:0),q>1.04?3:q>.86?2:q>.52?1:0);G.bag.push(it);out.push(['item',it]);while(G.bag.length>12){const o=G.bag.shift();G.res.dye+=1+o.tier}}}
  while(G.xp>=next(G)){G.xp-=next(G);G.lvl++;if(TR_LEFT(G).length>G.due)G.due++}if(B.boss)G.boss=2;else delete G.mobs[B.i];return out}
const next=G=>Math.round(7*Math.pow(G.lvl,1.35)),TR_LEFT=G=>Object.keys(TRAITS).filter(k=>!G.tr.includes(k));
function give(G){const w=G.deck.reduce((n,k)=>n+CARDS[k].w,0);let q=R()*w,k=G.deck[0];for(k of G.deck){q-=CARDS[k].w;if(q<=0)break}G.hand.push(k);let old=null;if(G.hand.length>9){old=G.hand.shift();G.res.wool+=2}return['card',k,old]}
const offer=G=>{const l=TR_LEFT(G),o=[];while(o.length<3&&l.length)o.push(l.splice(ri(l.length),1)[0]);return o};
const wear=(G,n)=>{const i=G.bag[n];if(!i)return;const o=G.gear[i.slot];G.bag.splice(n,1);G.gear[i.slot]=i;if(o)G.res.dye+=1+o.tier;G.hp=Math.min(G.hp,stats(G).hp)};
const SPEED=1.55,DAY=15;
/** Everything that goes on while one walks, for d seconds. cb(event) is told of what happens; returns a fight when one starts. */
function walk(G,d,cb){G.clock+=d/DAY;if(G.clock>=1){G.clock-=1;for(const e of dawn(G))cb(e);cb(['day'])}G.go=(G.go||0)+d*SPEED;if(G.go>=1){G.go-=1;G.at=(G.at+1)%G.path.length;for(const e of enter(G,G.at)){if(e[0]==='fight')return fight(G);cb(e)}}return null}
if(typeof module!=='undefined')module.exports={newRun,walk,blow,spoils,lay,can,stats,offer,wear,worth,CARDS,MW,MH,road,BUILD,night,idx,key,by};
