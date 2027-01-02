/* Hane: living. Needs run down, things in the house give them back, each in steps done at their own places. Nothing here draws or touches the page. One minute of the game is one second at the plain speed. */
'use strict';
const NEEDS={food:['Hunger','Açlık',5.2],sleep:['Energy','Enerji',4.6],clean:['Hygiene','Temizlik',4.2],loo:['Toilet','Tuvalet',8],joy:['Fun','Neşe',5.4],talk:['Company','Sohbet',3.8]},NK=Object.keys(NEEDS);
/* who she is (three of these, drawn for each new life) and how she feels (each with a cause, for a while): names, what runs down slower or faster, and for feelings what they add to the mood */
const TRAITS={cheer:[['Cheerful','Neşeli'],{joy:.75}],tidy:[['Tidy','Titiz'],{clean:.8}],owl:[['Night owl','Gece kuşu'],{}],food:[['Foodie','Boğazına düşkün'],{food:1.1}],art:[['Artistic','Sanatçı ruhlu'],{}],social:[['Sociable','Sosyal'],{talk:1.25,joy:.9}],book:[['Bookworm','Kitap kurdu'],{}],hard:[['Hard-working','Çalışkan'],{sleep:1.08}]};
const MOODS={fed:[['Well fed','Tok'],{food:.7},6],fresh:[['Fresh','Tertemiz'],{clean:.7},5],fun:[['Had fun','Eğlendi'],{joy:.65},6],rested:[['Well rested','Dinlenmiş'],{sleep:.8},7],glad:[['Glad','Sevinçli'],{},10],worked:[['Tired of work','İşten bıkkın'],{joy:1.3},-6],hungry:[['Starving','Kurt gibi aç'],{},-12],dirty:[['Grubby','Kirli hissediyor'],{},-8],lonely:[['Lonely','Yalnız'],{},-8],sleepy:[['Worn out','Bitkin'],{},-10]};
const SKILLS={cook:['Cooking','Aşçılık'],paint:['Painting','Resim'],work:['Computer','Bilgisayar'],green:['Gardening','Bahçe']};
const WEAR=[['#dfa43a','#2f5d66'],['#b8452f','#33363f'],['#8fa98a','#6a4a3a'],['#e9e1d3','#3d5f8a'],['#6a3b6c','#39424a']];
/* a step: at (which thing), n (which one of its kind), s where one stands [x,z] in the thing's own measure, t the turn there; seat [x,y,z] where one then is; pose; h what is held; m minutes; g what it gives by its end */
const ACT={
  snack:{on:'fridge',n:['Have a snack','Atıştır'],i:'food',cost:3,steps:[{at:'fridge',pose:'take',m:3},{at:'chair',s:[.52,0],seat:[0,.06,.04],pose:'eat',h:'cup',m:9,g:{food:30}}]},
  cook:{on:'fridge',n:['Cook tomato and eggs','Menemen yap'],i:'cook',cost:11,sk:'cook',steps:[{at:'fridge',pose:'take',m:3},{at:'counter',s:[-.12,.62],pose:'chop',h:'knife',m:9},{at:'stove',pose:'cook',h:'spoon',pan:1,m:15,fx:'steam'},{at:'chair',s:[.52,0],seat:[0,.06,.04],pose:'eat',h:'spoon',plate:1,m:18,g:{food:66,joy:9}}]},
  stove:{same:'cook',on:'stove'},eat:{same:'snack',on:'table'},
  tv:{on:'tv',n:['Watch a film','Film izle'],i:'tv',steps:[{at:'sofa',s:[-.44,.72],seat:[-.44,.03,.06],pose:'sit',m:50,g:{joy:34,sleep:2},scr:'tv'}]},
  sofatv:{same:'tv',on:'sofa'},
  nap:{on:'sofa',n:['Take a nap','Biraz kestir'],i:'sleep',steps:[{at:'sofa',s:[.44,.72],seat:[.44,.03,.06],pose:'sit',m:70,g:{sleep:24},z:1}]},
  read:{on:'books',n:['Read a book','Kitap oku'],i:'book',steps:[{at:'books',pose:'take',m:2},{at:'sofa',s:[.44,.72],seat:[.44,.03,.06],pose:'read',h:'book',m:50,g:{joy:24,sleep:2}}]},
  paint:{on:'easel',n:['Paint','Resim yap'],i:'brush',sk:'paint',steps:[{at:'easel',s:[0,.72],pose:'paint',h:'brush',m:80,g:{joy:16,clean:-5},art:1}]},
  sell:{on:'easel',n:['Sell the picture','Resmi sat'],i:'cash',steps:[{at:'easel',s:[0,.72],pose:'phone',h:'phone',m:5}],can:L=>L.S.art>=1},
  dance:{on:'music',n:['Put on a record and dance','Plak koy, dans et'],i:'music',steps:[{at:'music',pose:'take',m:2},{at:'music',s:[-.2,1.3],pose:'dance',m:32,g:{joy:36,sleep:-5,clean:-6},fx:'note',turn:1}]},
  water:{on:'plant',n:['Water it','Sula'],i:'water',sk:'green',steps:[{at:'plant',s:[-.62,.1],t:PI/2,pose:'water',h:'can',m:7,g:{joy:5},fx:'drip'}]},
  sleep:{on:'bed',n:['Sleep','Uyu'],i:'sleep',steps:[{at:'bed',s:[.98,.45],t:-PI/2,seat:[0,.13,-.12],face:0,pose:'sleep',m:540,z:1,bed:1,g:{}}]},
  work:{on:'desk',n:['Work for two hours','İki saat çalış'],i:'work',sk:'work',steps:[{at:'stool',s:[-.55,0],seat:[0,.07,0],pose:'type',m:120,g:{joy:-9},scr:'work'}]},
  game:{on:'desk',n:['Play a game','Oyun oyna'],i:'game',steps:[{at:'stool',s:[-.55,0],seat:[0,.07,0],pose:'play',m:45,g:{joy:36},scr:'game'}]},
  loo:{on:'toilet',n:['Use the toilet','Tuvaleti kullan'],i:'loo',steps:[{at:'toilet',s:[0,.68],t:0,seat:[0,.02,.02],face:0,pose:'sit',m:6,g:{loo:100}}]},
  shower:{on:'shower',n:['Take a shower','Duş al'],i:'clean',steps:[{at:'shower',s:[-.25,.8],seat:[.02,.09,.0],face:.4,pose:'wash',m:16,g:{clean:100,joy:4},fx:'rain'}]},
  teeth:{on:'basin',n:['Brush teeth','Diş fırçala'],i:'clean',steps:[{at:'basin',pose:'brushing',h:'brush',m:5,g:{clean:20}}]},
  wear:{on:'robe',n:['Change clothes','Kıyafet değiştir'],i:'wear',steps:[{at:'robe',pose:'take',m:4}]},
  stars:{on:'bench',n:['Look at the sky','Gökyüzünü izle'],i:'star',steps:[{at:'bench',s:[.3,.72],seat:[.3,.0,.02],pose:'gaze',m:35,g:{joy:18,sleep:3}}]},
  tend:{on:'flowers',n:['Tend the flowers','Çiçeklerle ilgilen'],i:'flower',sk:'green',steps:[{at:'flowers',s:[.1,.66],pose:'tend',m:26,g:{joy:16,clean:-8}}]},
  apple:{on:'tree',n:['Pick an apple','Elma kopar'],i:'apple',steps:[{at:'tree',s:[.5,.5],pose:'take',m:4,g:{food:12}}],can:L=>L.S.apples>0},
  letter:{on:'post',n:['Read the letter','Mektubu oku'],i:'letter',steps:[{at:'post',s:[0,-.55],t:0,pose:'read_',h:'book',m:6,g:{talk:24,joy:4}}],can:L=>L.S.letter},
  call:{on:'me',n:['Call a friend','Arkadaşını ara'],i:'talk',steps:[{pose:'phone',h:'phone',m:25,g:{talk:48,joy:6},fx:'talk'}]},
  stretch:{on:'me',n:['Hum a tune','Şarkı mırıldan'],i:'music',steps:[{pose:'dance',m:8,g:{joy:8},fx:'note'}]}
};
POSE.read_=T=>({chest:[.02],head:[.3],armL:[-.62,0,.1],armR:[-.62,0,-.1],foreL:[-1.25,-.4],foreR:[-1.25,.4],thighL:[0,.08,.03],thighR:[0,-.08,-.03]});
for(const k in ACT)if(ACT[k].same){const a=ACT[k];ACT[k]={...ACT[a.same],on:a.on,key:a.same}}else ACT[k].key=k;
const WISH={cook:['Cook a proper meal','Güzel bir yemek pişir'],paint:['Spend time at the easel','Şövalenin başına geç'],read:['Read something','Bir şeyler oku'],dance:['Dance to a record','Plakla dans et'],stars:['See the stars','Yıldızlara bak'],call:['Hear a friend\'s voice','Bir dostun sesini duy'],tend:['Get hands into the soil','Ellerini toprağa sok'],work:['Earn a little','Biraz para kazan'],game:['Beat that level','Şu bölümü geç'],wear:['Wear something else','Başka bir şey giy'],apple:['Taste an apple','Bir elma tat']};
const Life={S:null,on(){},pace:[0,1,3,9],
  fresh:()=>({v:1,day:1,min:8*60+10,cash:340,x:4.55,z:4.7,ry:.5,need:{food:58,sleep:88,clean:62,loo:54,joy:56,talk:48},traits:(()=>{const l=Object.keys(TRAITS);for(let i=l.length;i-->1;){const j=Math.random()*(i+1)|0;[l[i],l[j]]=[l[j],l[i]]}return l.slice(0,3)})(),moods:{},skill:{cook:0,paint:0,work:0,green:0},art:0,pic:0,sold:0,apples:3,letter:1,free:1,wish:['cook','dance','read'],mem:0,wear:0,lamp:{},paid:1}),
  load(d){const f=Life.fresh();Life.S=d&&d.v===1?{...f,...d,need:{...f.need,...d.need},skill:{...f.skill,...d.skill},traits:d.traits||['cheer','art','food'],moods:d.moods||{}}:f;Life.q=[];Life.now=null;Life.idle=0;Life.A={k:'stand',T:0,q:0,y:0,sit:0};return Life.S},
  q:[],now:null,idle:0,A:{k:'stand',T:0,q:0,y:0,sit:0},
  get hour(){return Life.S.min/60},get asleep(){return!!(Life.now&&Life.step&&Life.step.bed&&Life.A.sit>.9)},
  mood(){const S=Life.S,n=S.need,v=NK.map(k=>n[k]),a=v.reduce((x,y)=>x+y)/6,m=Math.min(...v);let b=0;for(const k in S.moods||{})if(MOODS[k])b+=MOODS[k][2];return clamp(a*.55+m*.45+b,0,100)},
  has:k=>(Life.S.traits||[]).includes(k),
  /** how fast a need runs down now: her character and her feelings */
  rate(k){const S=Life.S;let r=1;for(const q of S.traits||[])if(TRAITS[q])r*=TRAITS[q][1][k]||1;for(const q in S.moods||{})if(MOODS[q])r*=MOODS[q][1][k]||1;if(k==='sleep'&&Life.has('owl')&&(Life.hour>=20||Life.hour<3))r*=.7;return r},
  feel(k,min){const S=Life.S;S.moods=S.moods||{};const had=k in S.moods;S.moods[k]=Math.max(S.moods[k]||0,min);if(!had){Life.on('mood',k)}},
  lvl:k=>Math.floor(Math.sqrt(Life.S.skill[k]/12)),
  things:k=>ITEMS.filter(i=>i.k===k),
  acts(it){const k=it==='me'?'me':it.k;return Object.keys(ACT).filter(a=>ACT[a].on===k&&(!ACT[a].can||ACT[a].can(Life))).map(a=>({a,...ACT[a]}))},
  ask(a,own){if(Life.q.length>5)return false;if(!own&&Life.now&&Life.now.own)Life.stop();if(!own)Life.q=Life.q.filter(q=>!q.own);Life.q.push({a,own});Life.idle=0;Life.on('queue');return true},
  go(x,z){if(Life.now&&Life.now.own)Life.stop();Life.q=Life.q.filter(q=>!q.own);Life.q.push({a:'go',x,z});Life.on('queue')},
  cancel(i){if(i<0)Life.stop();else Life.q.splice(i,1);Life.on('queue')},
  stop(){if(!Life.now)return;Life.now=null;Life.step=null;Life.way=null;Life.on('queue')},
  place(s){const it=Life.things(s.at)[s.n||0],c=Math.cos(it.ry),d=Math.sin(it.ry),p=s.s||[0,it.s.f[1]/2+.34],w=(x,z)=>[it.x+x*c+z*d,it.z-x*d+z*c];const[x,z]=w(...p),r={x,z,ry:s.t!=null?it.ry+s.t:Math.atan2(it.x-x,it.z-z),it};if(s.at==='stool'||s.at==='chair'||s.at==='sofa'||s.at==='bench')r.ry=it.ry;if(s.seat){const[a,b]=w(s.seat[0],s.seat[2]);r.seat={x:a,z:b,y:s.seat[1]+floorY(it.x,it.z),ry:it.ry+(s.face||0)}}return r},
  begin(){const q=Life.q.shift();if(!q)return;const S=Life.S;Life.idle=0;if(q.a==='go'){Life.now={a:'go',i:0};Life.step={pose:'stand',m:.01};Life.way=Map_.way(S.x,S.z,q.x,q.z)||[];Life.at=null;Life.left=.01;Life.on('queue');return}
    const a=ACT[q.a];if(a.can&&!a.can(Life)){Life.on('say',t('Not now.','Şimdi olmaz.'));return}if(a.cost&&S.cash<a.cost){Life.on('say',t('Not enough money for that.','Buna para yetmiyor.'));return}if(a.cost){S.cash-=a.cost;Life.on('cash',-a.cost)}
    Life.now={a:q.a,i:0,own:q.own};Life.next();Life.on('queue');Life.on('start',q.a)},
  next(){const s=Life.step=ACT[Life.now.a].steps[Life.now.i],S=Life.S;Life.left=s.m;Life.gone=0;if(s.at){Life.at=Life.place(s);Life.way=Map_.way(S.x,S.z,Life.at.x,Life.at.z)||[[Life.at.x,Life.at.z]]}else{Life.at=null;Life.way=[]}},
  /** dt in seconds of the page, v the speed chosen (0 to 3) */
  tick(dt,v){const S=Life.S,A=Life.A;let p=Life.pace[v];if(!p)return;if(Life.asleep)p*=v===1?7:5;const m=dt*p;S.min+=m;A.T+=dt*Math.min(p,2.2);if(S.min>=1440){S.min-=1440;S.day++;S.apples=3;S.letter=S.day%2?1:S.letter;Life.on('day')}if(S.paid<S.day&&S.min>540){S.paid=S.day;S.cash-=35;Life.on('say',t('Bills: 35 went out.','Faturalar: 35 gitti.'));Life.on('cash',-35)}
    const z=Life.step&&Life.step.z&&A.sit>.9;for(const k of NK){let r=NEEDS[k][2]/60*m*Life.rate(k);if(z)r*=k==='sleep'?0:.32;S.need[k]=clamp(S.need[k]-r,0,100)}
    S.moods=S.moods||{};let ch=0;for(const k in S.moods){S.moods[k]-=m;if(S.moods[k]<=0){delete S.moods[k];ch=1}}if(ch)Life.on('mood');for(const[n,q]of[['food','hungry'],['clean','dirty'],['talk','lonely'],['sleep','sleepy']])if(S.need[n]<10)Life.feel(q,30);
    if(!Life.now){A.k='stand';if(A.sit>0){A.sit=Math.max(0,A.sit-dt*2.4);Life.slide()}else{A.y+=(floorY(S.x,S.z)-A.y)*Math.min(1,dt*10);if(Life.q.length)Life.begin();else{Life.idle+=m;if(S.free&&Life.idle>14)Life.wander()}}return}
    const s=Life.step;
    if(Life.way.length||Life.up){if(A.sit>0){A.sit=Math.max(0,A.sit-dt*2.4);Life.slide();return}Life.up=null;let d=dt*1.35*Math.min(p,4.5);A.k='walk';A.q+=d*4.1;while(d>0&&Life.way.length){const[x,z2]=Life.way[0],X=x-S.x,Z=z2-S.z,l=Math.hypot(X,Z);if(l>.02)S.ry=turnTo(S.ry,Math.atan2(X,Z),Math.min(1,dt*9*Math.min(p,3)));if(l<=d){S.x=x;S.z=z2;d-=l;Life.way.shift()}else{S.x+=X/l*d;S.z+=Z/l*d;d=0}}A.y+=(floorY(S.x,S.z)-A.y)*Math.min(1,dt*12);return}
    if(Life.at){S.ry=A.sit>0?S.ry:turnTo(S.ry,Life.at.ry,Math.min(1,dt*10));if(Life.at.seat){if(!A.from)A.from=[S.x,A.y,S.z,Life.at.ry];if(A.sit<1){A.sit=Math.min(1,A.sit+dt*2.2);A.seat=Life.at.seat;Life.slide()}}}
    A.k=s.pose;A.T0=A.T0||0;if(s.turn)S.ry+=dt*.5*Math.sin(A.T*.5);
    const u=Math.min(m,Life.left);Life.left-=u;Life.gone+=u;for(const k in s.g||{})S.need[k]=clamp(S.need[k]+s.g[k]*u/s.m,0,100);
    if(s.bed){S.need.sleep=clamp(S.need.sleep+u*100/480,0,100);if(S.need.sleep>=99.5||S.need.loo<4&&S.need.sleep>30||S.need.food<3&&S.need.sleep>40)Life.left=0}
    const a=ACT[Life.now.a];if(a&&a.sk){const o=Life.lvl(a.sk);S.skill[a.sk]+=u*.11*(a.sk==='paint'&&Life.has('art')?1.35:1);if(Life.lvl(a.sk)>o)Life.on('level',a.sk)}if(s.art){const was=S.art;S.art=Math.min(1,S.art+u/260*(1+Life.lvl('paint')*.18)*(Life.has('art')?1.3:1));if(S.art>=1&&was<1)Life.on('say',t('The picture is finished. It can be sold.','Resim bitti. Satılabilir.'))}
    if(s.g)for(const k of['clean','loo'])if(s.g[k]===100&&S.need[k]>=99.9)Life.left=0;
    if(Life.left<=0)Life.ended()},
  /** sits down, lies down or gets up again: between where one stood and the seat */
  slide(){const A=Life.A,S=Life.S,f=A.from,g=A.seat;if(!f||!g)return;const k=smooth(0,1,A.sit);S.x=lerp(f[0],g.x,k);S.z=lerp(f[2],g.z,k);A.y=lerp(f[1],g.y,k);S.ry=turnTo(f[3],g.ry,k);if(A.sit<=0){A.from=A.seat=null}},
  ended(){const S=Life.S,k=Life.now.a,a=ACT[k];if(!a){Life.now=Life.step=null;Life.on('queue');return}
    if(Life.now.i<a.steps.length-1){Life.now.i++;Life.up=Life.A.sit>0;Life.next();return}
    const key=a.key;{const F={cook:['fed',Life.has('food')?360:240],shower:['fresh',240],tv:['fun',150],dance:['fun',150],game:['fun',150],sleep:['rested',480],work:['worked',Life.has('hard')?0:120]}[key];if(F&&F[1]&&(key!=='sleep'||S.need.sleep>=90))Life.feel(F[0],F[1]);if(key==='cook'&&Life.has('food'))S.need.food=clamp(S.need.food+10,0,100);if(key==='read'&&Life.has('book'))S.need.joy=clamp(S.need.joy+12,0,100)}
    if(key==='work'){const c=Math.round(44*(1+Life.lvl('work')*.16)*(.7+Life.mood()/160)*(Life.has('hard')?1.15:1));S.cash+=c;Life.on('cash',c)}else if(key==='sell'){const c=60+Life.lvl('paint')*28+S.sold*3;S.cash+=c;S.art=0;S.sold++;S.pic=(S.pic+1)%4;Life.on('cash',c)}else if(key==='wear'){S.wear=(S.wear+1)%WEAR.length;Life.on('wear')}else if(key==='apple')S.apples--;else if(key==='letter')S.letter=0;
    const w=S.wish.indexOf(key);if(w>=0&&(key!=='stars'||Life.hour>19.5||Life.hour<5.5)){const rest=Object.keys(WISH).filter(q=>!S.wish.includes(q));S.wish[w]=rest[Math.random()*rest.length|0];S.mem++;S.need.joy=clamp(S.need.joy+14,0,100);Life.feel('glad',300);Life.on('wish',key)}
    Life.now=Life.step=null;Life.idle=0;Life.on('done',key);Life.on('queue')},
  /** what she does when nobody asks anything of her */
  wander(){const n=Life.S.need,h=Life.hour,low=NK.slice().sort((a,b)=>n[a]-n[b])[0],one=l=>l[Math.random()*l.length|0];Life.idle=0;let a=null;if(n.loo<30)a='loo';else if((h>22.5||h<5)&&n.sleep<70||n.sleep<16)a='sleep';else if(n[low]<56)a={food:Life.S.cash>=11?'cook':Life.S.cash>=3?'snack':'apple',sleep:'nap',clean:'shower',loo:'loo',joy:one(['tv','read','dance','game']),talk:'call'}[low];else if(Math.random()<.5)a=one(['water','read','stars','tend','stretch']);if(a)Life.ask(a,1)}
};
