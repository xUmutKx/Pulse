'use strict';
/* Zemheri: the town as numbers. Nothing here draws or needs a page, so it also runs under Node (tools/play.js plays whole winters with it). */
const TR=(typeof navigator!=='undefined'&&navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
const TAU=Math.PI*2,clamp=(v,a,b)=>v<a?a:v>b?b:v,mix=(a,b,k)=>a+(b-a)*k,turn=d=>Math.atan2(Math.sin(d),Math.cos(d));
const any=(a,b)=>a+Math.random()*(b-a),pick=a=>a[Math.random()*a.length|0];

// ---------------------------------------------------------------- the plan of the town: three rings of plots, six avenues, three places outside
const AVE=[30,90,150,210,270,330].map(d=>d*TAU/360),STREET=[10.4,19,27,35.4],SLOT=[];
[[15,2],[23,3],[31,4]].forEach(([r,n],ring)=>AVE.forEach((a,k)=>{const g=2.7/r,w=(TAU/6-2*g)/n;for(let i=0;i<n;i++){const q=a+g+w*(i+.5);SLOT.push({i:SLOT.length,ring,r,a:q,x:Math.cos(q)*r,z:Math.sin(q)*r})}}));
const at=(a,r)=>({x:Math.cos(a)*r,z:Math.sin(a)*r});
const SITE={coal:{...at(AVE[5],47),a:AVE[5],n:t('Coal pit','Kömür ocağı'),d:t('Black stone under white snow. It is out of the heat, but the gallery keeps the wind off.','Ak karın altında kara taş. Sıcağın dışında ama galeri rüzgârı keser.'),max:16,out:'coal'},
  wood:{...at(AVE[3],47),a:AVE[3],n:t('Frozen pines','Donmuş çamlık'),d:t('Trees frozen to the heart. They ring when the axe meets them.','Özüne kadar donmuş ağaçlar. Balta değince çınlar.'),max:14,out:'wood'},
  snow:{x:0,z:0,a:0,n:t('Snow shovels','Kar kürekleri'),d:t('Snow piles in the streets; through it everything goes slower. Four or five hands keep them open.','Sokaklara kar yığılır; içinden her iş yavaş yürür. Dört beş el yolları açık tutar.'),max:10,out:'snow'}};
const GATE=at(AVE[4],62);

// ---------------------------------------------------------------- what can be put up
const B={
  tent:{n:t('Felt tent','Keçe çadır'),d:t('Quick and thin. Six sleep in it.','Çabuk kurulur, incedir. Altı kişi yatar.'),wood:8,h:1.5,beds:6,ins:5,key:'1'},
  house:{n:t('Stone house','Taş ev'),d:t('Thick walls, two floors, six beds. Holds the warmth.','Kalın duvar, iki kat, altı yatak. Sıcağı tutar.'),wood:24,h:5,beds:6,ins:18,key:'2'},
  cook:{n:t('Soup house','Çorbahane'),d:t('Turns one piece of food into two bowls. Cold food wears people down.','Bir erzaktan iki tas çorba çıkarır. Soğuk yemek insanı yıpratır.'),wood:16,h:3,jobs:2,ins:12,key:'3'},
  hunt:{n:t('Hunters’ lodge','Avcı kulübesi'),d:t('They leave by the north gate at dawn and come back with food at dusk.','Şafakta kuzey kapısından çıkar, akşam erzakla dönerler.'),wood:14,h:3,jobs:8,ins:10,key:'4'},
  clinic:{n:t('Healer’s house','Şifahane'),d:t('Six sickbeds. Needs two people to look after them.','Altı hasta yatağı. Bakacak iki kişi ister.'),wood:20,h:4,jobs:2,care:6,ins:18,key:'5'},
  tea:{n:t('Tea house','Kıraathane'),d:t('A lit window and a story in the evening. Hope grows here.','Işıklı bir pencere, akşamları bir hikâye. Umut burada büyür.'),wood:26,h:4,jobs:1,ins:14,key:'6'},
  brazier:{n:t('Great brazier','Büyük mangal'),d:t('A bowl of fire for the street around it. Burns one coal an hour.','Çevresindeki sokağı ısıtan bir ateş çanağı. Saatte bir kömür yakar.'),wood:10,h:1,heat:13,r:10,key:'7'},
  work:{n:t('Workshop','Atölye'),d:t('Four clever hands work out better ways of doing things.','Dört usta el, işleri daha iyi yapmanın yolunu bulur.'),wood:22,h:4,jobs:4,ins:10,key:'8'}};

// ---------------------------------------------------------------- what the workshop can find out
const TECH={saws:{n:t('Frost saws','Ayaz testereleri'),d:t('Wood comes in a third faster.','Odun üçte bir daha çabuk gelir.'),c:24},
  picks:{n:t('Steel picks','Çelik kazmalar'),d:t('Coal comes in a third faster.','Kömür üçte bir daha çabuk çıkar.'),c:24},
  shoes:{n:t('Snowshoes and sledge','Hedik ve kızak'),d:t('Scouts travel faster and carry more.','Keşifçiler daha hızlı gider, daha çok taşır.'),c:18},
  herbs:{n:t('Dried herbs','Kurutulmuş otlar'),d:t('The ill get well twice as often.','Hastalar iki kat çabuk iyileşir.'),c:32},
  walls:{n:t('Lined walls','Astarlı duvarlar'),d:t('Every roof is 5° warmer.','Her çatının altı 5° daha sıcak.'),c:36},
  tap:{n:t('A tighter samovar','Sıkı semaver'),d:t('It burns a fifth less coal.','Beşte bir daha az kömür yakar.'),c:44}};
// ---------------------------------------------------------------- where the scouts can go, one after another
const PLACES=[
  {id:'cart',n:t('A stranded cart','Yolda kalmış araba'),h:6,get:{wood:30,food:12},x:t('Nobody with it. The load is still roped down.','Başında kimse yok. Yükü hâlâ bağlı.')},
  {id:'mill',n:t('The old mill','Eski değirmen'),h:9,get:{food:45},x:t('Sacks of flour under the floor boards.','Döşemenin altında un çuvalları.')},
  {id:'hut',n:t('Smoke in the valley','Vadide duman'),h:10,get:{folk:5,hope:6},x:t('Five people round a dying stove. They come back with us.','Sönen bir sobanın başında beş kişi. Bizimle dönüyorlar.')},
  {id:'depot',n:t('The railway store','Demiryolu ambarı'),h:12,get:{coal:150},x:t('A whole wagon of coal, frozen into one lump.','Bir vagon kömür, donup tek parça olmuş.')},
  {id:'library',n:t('The school in the pass','Geçitteki okul'),h:13,get:{rp:30,hope:4},x:t('Books of engines and stoves, dry in a trunk.','Bir sandıkta kupkuru, makine ve soba kitapları.')},
  {id:'camp',n:t('The loggers’ camp','Oduncu kampı'),h:14,get:{wood:140,folk:3},x:t('Stacks of seasoned wood, and three who were waiting beside them.','İstif istif kuru odun ve yanında bekleyen üç kişi.')},
  {id:'village',n:t('The silent village','Sessiz köy'),h:18,get:{coal:90,food:60,folk:6},x:t('The doors are open. In the last house, six are still breathing.','Kapılar açık. Son evde altı kişi hâlâ nefes alıyor.')},
  {id:'tower',n:t('The signal tower','İşaret kulesi'),h:24,get:{hope:25,rp:20,coal:80},x:t('From the top you can see it: other smoke, other towns. The winter will end for more than us.','Tepeden görülüyor: başka dumanlar, başka şehirler. Bu kış yalnız bizim için bitmeyecek.')}];
const PARTY=5;
const LEVER=[{n:t('Ember','Kor'),heat:3,r:12,burn:.6},{n:t('Low','Kısık'),heat:15,r:19.5,burn:4},{n:t('Full','Harlı'),heat:24,r:27.5,burn:8.5},{n:t('Roaring','Gürül gürül'),heat:35,r:36.5,burn:14}];

// ---------------------------------------------------------------- what the council can decide: four questions, each with two answers
const LAW=[
  {id:'work',q:t('How long is a day?','Gün ne kadar sürer?'),o:[
    {id:'long',n:t('Until the lamps go out','Lambalar sönene dek'),d:t('Work lasts two hours longer. People grumble.','İş iki saat uzar. Halk homurdanır.'),now:{un:8}},
    {id:'break',n:t('A glass of tea at noon','Öğlen bir bardak çay'),d:t('A tenth less work, far fewer fall ill at it.','Onda bir daha az iş, işte hasta olan çok azalır.'),now:{ho:8}}]},
  {id:'bowl',q:t('What goes in the bowl?','Tasa ne konur?'),o:[
    {id:'thin',n:t('Thin soup','Sulu çorba'),d:t('One piece of food makes three bowls.','Bir erzaktan üç tas çıkar.'),now:{un:9}},
    {id:'full',n:t('A full bowl','Dolu tas'),d:t('Food goes faster, people stay well and hopeful.','Erzak çabuk gider, halk sağlam ve umutlu kalır.'),now:{ho:9}}]},
  {id:'kids',q:t('What do the children do?','Çocuklar ne yapsın?'),o:[
    {id:'help',n:t('Light work','Hafif iş'),d:t('Children can be given work like anyone.','Çocuklara da herkes gibi iş verilebilir.'),now:{ho:-7,un:4}},
    {id:'school',n:t('School by the samovar','Semaver başı okul'),d:t('They learn in the warm. Hope grows a little every day.','Sıcakta ders görürler. Her gün biraz umut doğar.'),now:{ho:6}}]},
  {id:'home',q:t('Who sleeps where?','Kim nerede uyur?'),o:[
    {id:'share',n:t('Two more to a stove','Soba başına iki kişi daha'),d:t('Every roof takes two more people. It gets crowded.','Her çatı iki kişi daha alır. Kalabalık olur.'),now:{un:6}},
    {id:'watch',n:t('The stove watch','Soba nöbeti'),d:t('Stoves are kept in all night: homes are 6° warmer, one more coal an hour.','Sobalar gece boyu yanar: evler 6° ısınır, saatte bir kömür fazla gider.'),now:{ho:4}}]}];
const NAMES='Ayla Bekir Cemre Derya Emin Feride Gökçe Halil Ilgın İdris Kadir Leman Melek Nuri Oya Pelin Rıza Selma Şakir Tekin Ufuk Vildan Yusuf Zehra Asya Battal Ceren Dursun Elif Fikret Güneş Hasibe İlyas Kamer Lütfi Mercan Nazlı Orhan Perihan Recep Sevda Şirin Tahir Umay Veli Yıldız Zeki Aras Berfin Cafer Defne Ekrem Füsun Gaffar Hale İnci Kerem Lale Musa Nesrin Ozan Poyraz Rukiye Salih'.split(' ');
const TOWN=()=>({v:1,hour:6,day:1,coal:110,wood:64,food:34,lever:1,tech:{},rp:0,res:null,exp:null,seenPl:0,snow:.1,boost:0,press:0,crack:0,hope:55,unrest:18,laws:{},lawDay:0,build:[],site:{coal:{},wood:{}},folk:[],uid:1,ev:[],log:[],dead:0,sack:0,over:null,seen:{},cfg:null,meals:0});

// ---------------------------------------------------------------- the winters one can play
/* days: how long. cold: degrees of each day at noon. storm: whether the last day is the great storm. */
const WEEK={id:'week',n:t('The first week','İlk hafta'),d:t('Thirty people, one samovar, and a sky that says what is coming on the seventh day.','Otuz kişi, bir semaver ve yedinci gün ne geleceğini söyleyen bir gökyüzü.'),days:7,cold:[-7,-10,-16,-13,-21,-28,-42],folk:30,kids:6,coal:110,wood:64,food:34,storm:true,tale:true};
/** Thirty days: the long winter, with its own troubles on the way. */
const LONG={id:'long',n:t('The long winter','Uzun kış'),d:t('Thirty days. Workshops, scouts, wolves, fever, and a storm at the end.','Otuz gün. Atölye, keşif, kurtlar, salgın ve en sonda fırtına.'),days:30,cold:[-6,-8,-11,-9,-13,-15,-12,-18,-20,-16,-21,-24,-22,-26,-28,-23,-27,-30,-26,-31,-33,-28,-32,-35,-31,-36,-38,-34,-41,-46],folk:40,kids:8,coal:170,wood:110,food:52,storm:true,tale:true,
  events:[[4,16,'gate'],[7,9,'wolves'],[11,12,'thief'],[15,10,'fever'],[19,18,'leave'],[23,11,'trader'],[27,9,'sky']]};
function winter(o){const n=o.days,lo=[-18,-28,-40][o.chill],c=[];for(let i=0;i<n;i++){const k=i/Math.max(1,n-1);c.push(Math.round(-6+(lo+6)*k+(i%3===2?-4:i%3===0&&i?3:0)))}if(o.storm)c[n-1]=lo-14;const k=[.6,1,1.7][o.goods];return{id:'own',n:t('Your own winter','Kendi kışın'),days:n,cold:c,folk:o.folk,kids:Math.round(o.folk*.2),coal:Math.round(o.folk*3.7*k),wood:Math.round(o.folk*2.1*k),food:Math.round(o.folk*1.15*k),storm:!!o.storm,tale:!!o.tale,o}}

class Sim{
  constructor(cfg,hard=1){const s=this.s=TOWN();s.cfg=cfg;s.hard=hard;s.coal=cfg.coal;s.wood=cfg.wood;s.food=cfg.food;this.on={};this.bag=[];for(let i=0;i<cfg.folk;i++)this.join(i<cfg.kids)}
  static load(s){const o=Object.create(Sim.prototype);o.s=Object.assign(TOWN(),s);o.on={};o.bag=[];for(const p of o.s.folk)p.path=null;return o}
  tell(k,...a){if(this.on[k])this.on[k](...a)}
  note(e,kind=''){this.s.log.unshift({d:this.s.day,h:this.s.hour|0,x:e,k:kind});this.s.log.length=Math.min(40,this.s.log.length);this.tell('note',e,kind)}
  join(kid,far){const s=this.s,a=any(0,TAU),r=any(6.6,9);if(!this.bag.length){const have=new Set(s.folk.map(p=>p.n));this.bag=NAMES.filter(n=>!have.has(n));if(!this.bag.length)this.bag=NAMES.slice()}
    const p={id:s.uid++,n:this.bag.splice(Math.random()*this.bag.length|0,1)[0],kid:!!kid,look:Math.random()*1e6|0,home:0,job:null,sick:0,sickT:0,cold:0,hungry:0,x:far?GATE.x+any(-2,2):Math.cos(a)*r,z:far?GATE.z+any(-2,2):Math.sin(a)*r,path:null,in:0,goal:'',f:a};s.folk.push(p);return p}

  // ---- warmth
  get T(){const s=this.s,c=s.cfg.cold,d=s.day-1,h=s.hour,a=c[Math.min(d,c.length-1)],b=c[Math.min(d+1,c.length-1)];/* the next day's air comes in after dusk */const k=clamp((h-18)/6,0,1);return mix(a,b,k)+Math.cos((h-13)/24*TAU)*3-2-(s.hard-1)*3}
  get storm(){const s=this.s;return s.cfg.storm&&(s.day>=s.cfg.days||s.day===s.cfg.days-1&&s.hour>=20)}
  get lit(){const s=this.s;if(s.coal<=0)return LEVER[0];const L=LEVER[s.crack>0?Math.min(1,s.lever):s.lever],save=s.tech.tap?.8:1,b=s.boost&&s.lever>0;return{n:L.n,heat:L.heat+(b?11:0),r:L.r+(b?5:0),burn:L.burn*save*(b?1.6:1)}}
  /** How the snow in the streets slows every hand. */
  get slow(){return 1-clamp(this.s.snow-.15,0,1)*.45}
  /** Blow the samovar up: more heat for a while, and the pressure climbs. */
  blow(){const s=this.s;if(s.crack>0||s.coal<=0||!s.lever)return false;s.boost=s.boost?0:1;return true}
  send(id){const s=this.s,p=PLACES[s.seenPl];if(s.exp||!p||p.id!==id||s.food<10)return false;const l=this.free().slice(0,PARTY);if(l.length<PARTY)return false;s.food-=10;for(const q of l){q.job='away';q.me=0}s.exp={i:s.seenPl,left:p.h*(s.tech.shoes?.65:1),all:p.h*(s.tech.shoes?.65:1)};this.note(t('The scouts set out: ','Keşif yola çıktı: ')+p.n,'day');return true}
  back(){const s=this.s,p=PLACES[s.exp.i],k=s.tech.shoes?1.25:1,g=p.get,got=[],l=this.crew('away');for(const q of l)q.job=null;for(const r of['coal','wood','food'])if(g[r]){const v=Math.round(g[r]*k);s[r]+=v;got.push('+'+v+' '+{coal:t('coal','kömür'),wood:t('wood','odun'),food:t('food','erzak')}[r])}if(g.folk){for(let i=0;i<g.folk;i++)this.join(i<1,1);got.push('+'+g.folk+' '+t('people','kişi'));this.house()}if(g.rp){s.rp+=g.rp;this.study()}if(g.hope)this.mood(g.hope,-g.hope/2);if(this.storm&&l.length&&Math.random()<.6)this.lose(l[0]);s.exp=null;s.seenPl++;this.note(p.x+(got.length?' ('+got.join(', ')+')':''),'good');this.tell('back',p,got)}
  study(){const s=this.s,T_=TECH[s.res];if(T_&&s.rp>=T_.c){s.rp-=T_.c;s.tech[s.res]=1;this.note(t('Worked out: ','Bulundu: ')+T_.n,'good');s.res=null;this.tell('tech')}}
  heat(x,z){const L=this.lit,r=Math.hypot(x,z);let h=L.heat*clamp((L.r+2.5-r)/3.5,0,1);if(this.s.coal>0)for(const b of this.s.build)if(b.k==='brazier'&&b.on&&!b.left){const q=SLOT[b.s],d=Math.hypot(q.x-x,q.z-z);h=Math.max(h,0)+13*clamp((10.5-d)/4,0,1)}return h}
  /** How it feels inside a building. */
  feel(b){const q=SLOT[b.s];return this.T+this.heat(q.x,q.z)+(B[b.k].ins||0)+(this.s.laws.home==='watch'&&B[b.k].beds&&this.s.coal>0?6:0)}
  static tier(v){return v>=-5?0:v>=-14?1:v>=-24?2:3}
  beds(b){return(B[b.k].beds||0)+(B[b.k].beds&&this.s.laws.home==='share'?2:0)}

  // ---- people
  b(id){return this.s.build.find(b=>b.id===id)}
  crew(k){return this.s.folk.filter(p=>p.job===k)}
  can(p){return!p.sick&&(!p.kid||this.s.laws.kids==='help')}
  free(){return this.s.folk.filter(p=>p.job==null&&this.can(p)&&!p.me)}
  room(k){return typeof k==='string'?SITE[k].max:B[this.b(k).k].jobs||0}
  hire(k,n=1){let c=0;const max=this.room(k);for(const p of this.free()){if(c>=n||this.crew(k).length>=max)break;p.job=k;c++}return c}
  fire(k,n=1){const l=this.crew(k);let c=0;while(c<n&&l.length){l.pop().job=null;c++}return c}
  staffed(k){return this.s.build.find(b=>b.k===k&&!b.left&&this.crew(b.id).some(p=>!p.sick))}
  house(){const s=this.s,hs=s.build.filter(b=>B[b.k].beds&&!b.left).sort((a,b)=>this.feel(b)-this.feel(a)),use={};const ids=new Set(hs.map(b=>b.id));for(const p of s.folk)if(p.home){if(!ids.has(p.home)||(use[p.home]||0)>=this.beds(this.b(p.home)))p.home=0;else use[p.home]=(use[p.home]||0)+1}
    for(const p of s.folk.slice().sort((a,b)=>(b.kid||b.sick?1:0)-(a.kid||a.sick?1:0))){for(const b of hs){if((use[b.id]||0)>=this.beds(b))continue;if(!p.home||this.feel(b)>this.feel(this.b(p.home))+8){if(p.home)use[p.home]--;p.home=b.id;use[b.id]=(use[b.id]||0)+1}break}}}
  homeless(){return this.s.folk.filter(p=>!p.home).length}

  // ---- building
  put(k,slot){const s=this.s;if(s.wood<B[k].wood||s.build.some(b=>b.s===slot))return null;s.wood-=B[k].wood;const b={id:s.uid++,k,s:slot,left:B[k].h,on:1};s.build.push(b);return b}
  pull(id){const s=this.s,b=this.b(id);if(!b)return;s.wood+=Math.floor(B[b.k].wood*.5);for(const p of s.folk){if(p.job===id)p.job=null;if(p.home===id)p.home=0;if(p.in===id)p.in=0}s.build=s.build.filter(q=>q!==b);this.house()}

  // ---- the council
  get council(){const s=this.s;return!s.over&&LAW.some(l=>!s.laws[l.id])&&s.day>s.lawDay&&(s.day>1||s.hour>=9)}
  sign(l,o){const s=this.s,L=LAW.find(x=>x.id===l),O=L.o.find(x=>x.id===o);if(!this.council||s.laws[l])return false;s.laws[l]=o;s.lawDay=s.day;this.mood(O.now.ho||0,O.now.un||0);if(l==='home')this.house();this.note(t('The council: ','Meclis kararı: ')+O.n,'law');return true}
  mood(h,u){const s=this.s;s.hope=clamp(s.hope+h,0,100);s.unrest=clamp(s.unrest+u,0,100)}
  workday(){return[7,this.s.laws.work==='long'?20:18]}
  get rate(){return this.s.laws.work==='break'?.9:1}

  /** What the town would use and bring in a day as it stands now. */
  plan(){const s=this.s,L=LEVER[s.lever],[a,b]=this.workday(),n=b-a-1,br=s.build.filter(x=>x.k==='brazier'&&x.on&&!x.left).length,w=k=>this.crew(k).filter(p=>!p.sick).length,hunters=s.build.filter(x=>x.k==='hunt').reduce((q,x)=>q+w(x.id),0);return{coal:w('coal')*1.5*n*this.rate*this.slow*(s.tech.picks?1.3:1)-(this.lit.burn+br+(s.laws.home==='watch'?1:0))*24,wood:w('wood')*.85*n*this.rate*this.slow*(s.tech.saws?1.3:1),food:hunters*3.2*this.slow-s.folk.length/this.bowls()}}
  bowls(){const s=this.s;return this.staffed('cook')?(s.laws.bowl==='thin'?3:s.laws.bowl==='full'?1.6:2):1}

  // ---- time
  step(h){const s=this.s;if(s.over)return;let left=h;while(left>1e-9){const d=Math.min(left,.05);left-=d;this.small(d);if(s.over)return}}
  small(d){const s=this.s,was=s.hour|0;s.hour+=d;const L=this.lit;
    if(s.coal>0){let burn=L.burn;for(const b of s.build)if(b.k==='brazier'&&b.on&&!b.left)burn++;if(s.laws.home==='watch')burn++;s.coal=Math.max(0,s.coal-burn*d);if(!s.coal){this.note(t('The coal is gone. The samovar is down to its embers.','Kömür bitti. Semaver korda kaldı.'),'bad');this.tell('cold')}}
    const[a,b]=this.workday(),working=s.hour>=a+1&&s.hour<b;
    if(working){const k=this.storm?.6:1;for(const q of['coal','wood']){const n=this.crew(q).filter(p=>!p.sick).reduce((v,p)=>v+(p.kid?.6:1),0);s[q]+=n*(q==='coal'?1.5:.85)*this.rate*k*this.slow*(s.tech[q==='coal'?'picks':'saws']?1.3:1)*d}
      let rp=0;for(const b of s.build)if(b.k==='work'&&!b.left)rp+=this.crew(b.id).filter(p=>!p.sick).length;if(rp&&s.res){s.rp+=rp*d*.55;this.study()}}
    // the snow in the streets, the pressure in the copper, the scouts on the road
    {const sh=this.crew('snow').filter(p=>!p.sick).length;s.snow=clamp(s.snow+((this.storm?.06:.008)-(working?sh*.006:0))*d,0,1.2)}
    if(s.boost&&s.lever&&s.coal>0){s.press+=13*d;if(s.press>=100){s.press=100;s.boost=0;s.crack=6;this.mood(-6,6);this.note(t('A seam split! The samovar is held low for six hours.','Dikiş patladı! Semaver altı saat kısık kalacak.'),'bad');this.tell('cold')}}else s.press=Math.max(0,s.press-7*d);
    if(s.crack>0)s.crack=Math.max(0,s.crack-d);if(s.exp&&(s.exp.left-=d)<=0)this.back()
    for(const q of s.build)if(q.left>0){q.left=Math.max(0,q.left-d);if(!q.left){this.note(B[q.k].n+t(' stands',' hazır'),'good');if(B[q.k].beds)this.house();this.tell('built',q)}}
    if((s.hour|0)!==was){if(s.hour>=24){s.hour-=24;s.day++;this.dawn=true}this.tick(s.hour|0)}}
  tick(h){const s=this.s,kid=p=>p.kid;this.house();
    if(h===0&&s.day>s.cfg.days)s.last=1;
    if(s.last&&h===6)return this.end('won');
    // warmth: who sits where at this hour
    const[a,b]=this.workday(),work=h>=a&&h<b,night=h>=20||h<7;let chilled=0;
    for(const p of s.folk){let v;if(p.sick){const c=this.b(p.bed);v=c?this.feel(c):p.home?this.feel(this.b(p.home)):this.T+this.heat(7,0)}
        else if(p.job==='away')v=this.T+13;else if(work&&p.job!=null)v=typeof p.job==='string'?this.T+(p.job==='coal'?14:p.job==='snow'?10:9):this.b(p.job)?(this.b(p.job).k==='hunt'?this.T+11:this.feel(this.b(p.job))):this.T;
        else if(night||p.kid)v=p.home?this.feel(this.b(p.home))+(s.tech.walls?5:0):this.T+this.heat(7,0)+1;else v=this.T+this.heat(7,0);
      p.v=v;const q=Sim.tier(v);p.cold=clamp(p.cold+(q-1)*.5,0,10);if(q>=2)chilled++;
      if(!p.sick){let risk=[0,.0022,.008,.024][q]*(p.kid?1.3:1)*[.6,1,1.35][s.hard];if(work&&p.job!=null&&s.laws.work==='break')risk*=.5;if(s.laws.bowl==='full')risk*=.75;if(p.hungry)risk*=1.8;if(!p.me&&Math.random()<risk){p.sick=1;p.sickT=0;this.note(p.n+t(' is down with the cold',' soğuktan yatağa düştü'),'bad')}}
      else p.sickT++}
    // the healer's beds
    const care=s.build.filter(x=>x.k==='clinic'&&!x.left&&this.crew(x.id).some(p=>!p.sick));let beds=[];for(const c of care)for(let i=0;i<B.clinic.care;i++)beds.push(c.id);const ill=s.folk.filter(p=>p.sick).sort((x,y)=>y.sickT-x.sickT);ill.forEach((p,i)=>p.bed=beds[i]||0);
    for(const p of ill){const q=p.bed?0:Sim.tier(p.v);if(Math.random()<(p.bed?.034:.009)*(q>1?.3:1)*(s.tech.herbs?2:1)){p.sick=0;p.bed=0;p.cold=0;this.note(p.n+t(' is on their feet again',' yeniden ayakta'),'good')}else if(p.sickT>18&&Math.random()<(p.bed?.0012:.006+q*.004)*[.5,1,1.3][s.hard])this.lose(p)}
    // the mood of the town
    const n=s.folk.length||1,out=this.homeless()/n,cold=chilled/n,tea=this.staffed('tea');let ho=-.07,un=-.2;if(out>0&&night){ho-=out*.62;un+=out*1.2}ho-=cold*.62;un+=cold*.9;ho-=ill.length/n*.5;if(s.laws.work==='long')un+=.14;if(s.laws.kids==='school'&&s.folk.some(kid))ho+=.14;if(tea&&h>=17&&h<22){ho+=.8;un-=.4}if(s.coal<=0){ho-=.8;un+=.8}this.mood(ho*(ho<0?[.7,1,1.25][s.hard]:1),un*(un>0?[.7,1,1.25][s.hard]:1));
    if(h===18)this.supper();if(h===17){const g=s.build.filter(x=>x.k==='hunt'&&!x.left).reduce((q,x)=>q+this.crew(x.id).filter(p=>!p.sick).reduce((v)=>v+any(2.4,4)*(this.storm?.35:1),0),0);if(g>0){const f=Math.round(g);s.food+=f;this.note(t('The hunters bring '+f+' food','Avcılar '+f+' erzak getirdi'),'good')}}
    if(s.hope<=0)return this.end('left');if(s.unrest>=100)return this.end('council');if(!s.folk.length)return this.end('left');
    if(h===6){this.note(t('Day ','Gün ')+s.day,'day');this.tell('day')}
    this.tale(h);this.tell('hour',h)}
  supper(){const s=this.s,k=this.bowls(),need=s.folk.length/k,have=Math.min(need,s.food);s.food-=have;const fed=Math.round(have*k);let i=0;const q=s.folk.slice().sort((a,b)=>(b.kid?1:0)-(a.kid?1:0));for(const p of q)p.hungry=i++<fed?0:p.hungry+1;const un=s.folk.length-fed;
    if(un>0){this.mood(-4-un/s.folk.length*9,5+un/s.folk.length*12);this.note(un+t(' went to bed hungry',' kişi aç yattı'),'bad');for(const p of q)if(p.hungry>3&&!p.sick){p.sick=1;p.sickT=0}}else if(k===1){this.mood(-2,1);if(!s.seen.raw){s.seen.raw=1;this.note(t('They ate cold food by the samovar','Semaver başında soğuk yemek yediler'))}}else this.mood(s.laws.bowl==='full'?2.5:1,-1)}
  lose(p){const s=this.s;s.folk=s.folk.filter(q=>q!==p);s.dead++;this.mood(-7,5);this.note(t('We lost '+p.n,p.n+' öldü'),'dead');this.tell('lost',p)}
  end(k){const s=this.s;s.over={k,day:s.day,left:s.folk.length,dead:s.dead,hope:Math.round(s.hope)};this.tell('over',s.over)}

  // ---- what happens on the way
  tale(h){const s=this.s,c=s.cfg;if(!c.tale||s.ask)return;if(c.events){for(const[day,at,id]of c.events)if(s.day===day&&h===at&&!s.seen[id]){s.seen[id]=1;s.ask=id;this.tell('ask',id)}return}const d=k=>s.day===Math.max(2,Math.round(c.days*k)),ask=(id,o)=>{if(s.seen[id])return false;s.seen[id]=1;s.ask=id;this.tell('ask',id);return true};
    if(h===16&&d(.28)&&ask('gate'))return;if(h===12&&d(.57)&&ask('thief'))return;if(h===9&&d(.72)&&c.storm)ask('sky')}
  answer(i){const s=this.s,e=TALE[s.ask];if(!e)return;const o=e.o(this)[i];s.ask=null;if(o.go)o.go(this);if(o.say)this.note(o.say)}
}
const TALE={
  wolves:{n:t('Wolves at the fence','Çitin dibinde kurtlar'),p:()=>t('They have followed the smell of soup down the pass. At night their eyes show just past the last lamps.','Çorba kokusunun peşinden geçitten inmişler. Gece gözleri son lambaların hemen ötesinde parlıyor.'),
    o:()=>[{n:t('Burn the wood, keep fires all night','Odunu yak, sabaha dek ateş yaktır'),d:t('30 wood. Nobody is hurt.','30 odun. Kimseye bir şey olmaz.'),no:q=>q.s.wood<30,go:q=>{q.s.wood-=30;q.mood(4,-2)}},
      {n:t('Send men out with axes','Baltalarla dışarı çık'),d:t('Meat for the pot, and perhaps a life.','Tencereye et, belki de bir can.'),go:q=>{q.s.food+=22;const l=q.s.folk.filter(p=>!p.kid&&p.job!=='away');if(l.length&&Math.random()<.5)q.lose(l[0])}},
      {n:t('Shut the doors and wait','Kapıları kapa, bekle'),d:t('The stores by the gate are torn open.','Kapıdaki ambar parçalanır.'),go:q=>{q.s.food=Math.max(0,q.s.food-20);q.mood(-6,4)}}]},
  fever:{n:t('A fever in the houses','Evlerde bir ateş'),p:()=>t('It began under one roof and now it is under five. The healer asks for the warmest room and for fuel.','Bir çatının altında başladı, şimdi beş evde. Hekim en sıcak odayı ve yakacak istiyor.'),
    o:()=>[{n:t('Give what the healer asks','Hekimin istediğini ver'),d:t('40 coal. Few fall ill.','40 kömür. Az kişi hastalanır.'),no:q=>q.s.coal<40,go:q=>{q.s.coal-=40;q.s.folk.filter(p=>!p.sick).slice(0,2).forEach(p=>{p.sick=1;p.sickT=0});q.mood(3,0)}},
      {n:t('Shut the sick houses','Hasta evleri kapat'),d:t('It spreads less. It is not forgotten.','Az yayılır. Unutulmaz.'),go:q=>{q.s.folk.filter(p=>!p.sick).slice(0,4).forEach(p=>{p.sick=1;p.sickT=0});q.mood(-5,8)}},
      {n:t('Wait it out','Geçmesini bekle'),d:t('It will run through the town.','Şehri dolaşır.'),go:q=>{q.s.folk.filter(p=>!p.sick).slice(0,Math.round(q.s.folk.length*.25)).forEach(p=>{p.sick=1;p.sickT=0});q.mood(-4,2)}}]},
  leave:{n:t('Talk of leaving','Gidelim sözü'),p:()=>t('By the north gate they are packing sledges. “South,” they say. “There is still a south.”','Kuzey kapısında kızak yüklüyorlar. “Güneye,” diyorlar. “Güney hâlâ yerinde.”'),
    o:()=>[{n:t('Speak to them by the samovar','Semaver başında konuş'),d:t('If hope is high, they stay.','Umut yüksekse kalırlar.'),go:q=>{if(q.s.hope>=45)q.mood(10,-10);else{q.s.folk.filter(p=>p.job!=='away').slice(0,6).forEach(p=>q.s.folk.splice(q.s.folk.indexOf(p),1));q.mood(-6,4);q.house()}}},
      {n:t('Give them food and let them go','Erzak ver, bırak gitsinler'),d:t('Six leave, with 18 food. The rest breathe easier.','Altı kişi 18 erzakla gider. Kalanlar rahatlar.'),go:q=>{q.s.food=Math.max(0,q.s.food-18);q.s.folk.filter(p=>p.job!=='away').slice(0,6).forEach(p=>q.s.folk.splice(q.s.folk.indexOf(p),1));q.mood(2,-12);q.house()}},
      {n:t('Bar the gate','Kapıyı kilitle'),d:t('Nobody leaves. Nobody likes you for it.','Kimse gidemez. Seni bunun için sevmezler.'),go:q=>q.mood(-8,18)}]},
  trader:{n:t('A trader with a sledge','Kızaklı bir tüccar'),p:()=>t('Dogs, bells and a long sledge under a tarpaulin. “Coal for bread or wood for coal,” the trader says. “No credit.”','Köpekler, çıngıraklar, brandalı uzun bir kızak. “Kömüre ekmek, oduna kömür,” diyor tüccar. “Veresiye yok.”'),
    o:()=>[{n:t('60 coal for 45 food','60 kömüre 45 erzak'),d:t('A full pot for a while.','Bir süre tencere dolu.'),no:q=>q.s.coal<60,go:q=>{q.s.coal-=60;q.s.food+=45}},
      {n:t('60 wood for 90 coal','60 oduna 90 kömür'),d:t('The heap grows again.','Kömür yığını yine büyür.'),no:q=>q.s.wood<60,go:q=>{q.s.wood-=60;q.s.coal+=90}},
      {n:t('Send the trader on','Tüccarı yolla'),d:t('Nothing changes.','Bir şey değişmez.')}]},
  gate:{n:t('Seven at the north gate','Kuzey kapısında yedi kişi'),p:()=>t('They came down the pass with a sledge and no fire. Two of them are children. They ask for nothing; they only look at the samovar.','Geçitten bir kızakla indiler, ateşleri yok. İkisi çocuk. Bir şey istemiyorlar, yalnız semavere bakıyorlar.'),
    o:()=>[{n:t('Let all seven in','Yedisini de al'),d:t('Seven more mouths and seven more pairs of hands. Hope rises.','Yedi boğaz, yedi çift el. Umut artar.'),go:q=>{for(let i=0;i<7;i++)q.join(i<2,1);q.mood(8,2);q.house()}},
      {n:t('Give them soup and a sack of coal','Çorba ve bir çuval kömür ver'),d:t('12 coal and 6 food go with them.','12 kömür, 6 erzak onlarla gider.'),no:q=>q.s.coal<12||q.s.food<6,go:q=>{q.s.coal-=12;q.s.food-=6;q.mood(1,-2)}},
      {n:t('Keep the gate shut','Kapıyı açma'),d:t('Nothing is lost but what people think of it.','Halkın ne düşündüğünden başka bir şey gitmez.'),go:q=>q.mood(-12,5)}]},
  thief:{n:t('Coal under a coat','Palto altında kömür'),p:q=>{const p=q.s.folk.find(p=>!p.kid)||{n:'?'};return t(p.n+' was found at night with coal hidden under a coat. “My stove was out,” is all there is to hear. Everyone waits for what you will say.',p.n+' gece paltosunun altında kömürle yakalandı. Tek söylediği: “Sobam sönmüştü.” Herkes ne diyeceğini bekliyor.')},
    o:()=>[{n:t('Let it be, and carry more to that house','Bırak, o eve biraz daha taşıt'),d:t('10 coal. Hope rises.','10 kömür. Umut artar.'),go:q=>{q.s.coal=Math.max(0,q.s.coal-10);q.mood(6,1)}},
      {n:t('A day’s work at the pit','Ocakta bir gün çalışsın'),d:t('Fair, most would say. Unrest falls.','Çoğuna göre adil. Öfke azalır.'),go:q=>q.mood(-2,-8)},
      {n:t('Say it aloud in the square','Meydanda yüzüne söyle'),d:t('Nobody will take coal again, or trust you with a secret.','Bir daha kimse kömür almaz, sana sır da vermez.'),go:q=>q.mood(-7,-14)}]},
  sky:{n:t('The birds are gone','Kuşlar gitti'),p:q=>t('The old people read the sky this morning. Zemheri, the heart of winter, comes down on day '+q.s.cfg.days+'. It will be near '+(Math.min(...q.s.cfg.cold)-4)+'°. Fill the coal heap, get people out of the tents.','Yaşlılar bu sabah gökyüzünü okudu. Zemheri, yani kışın tam göbeği, '+q.s.cfg.days+'. gün çöküyor. Sıcaklık '+(Math.min(...q.s.cfg.cold)-4)+'° dolayına inecek. Kömürü yığ, halkı çadırlardan çıkar.'),
    o:()=>[{n:t('Ring the bell, tell everyone','Çanı çal, herkese söyle'),d:t('They will work with their jaws set.','Dişlerini sıkıp çalışacaklar.'),go:q=>q.mood(3,3)},{n:t('Tell only the council','Yalnız meclise söyle'),d:t('The town sleeps well, for now.','Şehir şimdilik rahat uyur.'),go:q=>q.mood(0,0)}]}};

// ---------------------------------------------------------------- the way through the streets: along a ring, in or out by an avenue
function route(x,z,X,Z){const ra=Math.hypot(x,z),rb=Math.hypot(X,Z),a=Math.atan2(z,x),b=Math.atan2(Z,X),near=(r,q)=>{/* a door opens to the ring inside of it */let m=0;for(let i=0;i<4;i++)if(STREET[i]<=r+1.6)m=i;return m},si=near(ra),sj=near(rb),o=[],arc=(r,f,g)=>{const d=turn(g-f),n=Math.ceil(Math.abs(d)/.2);for(let i=1;i<=n;i++)o.push([Math.cos(f+d*i/n)*r,Math.sin(f+d*i/n)*r])};
  const A=Math.min(ra>38?99:STREET[si],99),out=q=>q>38,ave=q=>AVE.reduce((m,v)=>Math.abs(turn(v-q))<Math.abs(turn(m-q))?v:m);
  let cur=a,r1;if(out(ra)){cur=ave(a);r1=null}else{r1=STREET[si];o.push([Math.cos(a)*r1,Math.sin(a)*r1])}
  const tgtA=out(rb)?ave(b):b,r2=out(rb)?null:STREET[sj];
  if(r1!=null&&r2!=null&&si===sj){arc(r1,cur,tgtA)}else{let v;if(r1==null)v=cur;else if(r2==null)v=tgtA;else v=AVE.reduce((m,q)=>{const c=w=>Math.abs(turn(w-cur))*r1+Math.abs(turn(tgtA-w))*r2;return c(q)<c(m)?q:m});
    if(r1==null&&r2==null&&Math.abs(turn(tgtA-cur))>.1){/* from one place outside to another: through the square */o.push([Math.cos(cur)*STREET[1],Math.sin(cur)*STREET[1]]);arc(STREET[1],cur,tgtA)}
    else{if(r1!=null&&Math.abs(turn(v-cur))>.02)arc(r1,cur,v);if(r2!=null){o.push([Math.cos(v)*r2,Math.sin(v)*r2]);if(Math.abs(turn(tgtA-v))>.02)arc(r2,v,tgtA)}}}
  o.push([X,Z]);return o}

if(typeof module!=='undefined')module.exports={Sim,LONG,TECH,PLACES,WEEK,winter,B,LAW,LEVER,SLOT,SITE,route,TALE,STREET,AVE};
