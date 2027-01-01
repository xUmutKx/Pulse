/* One More Glass: the hours of the tea house. Keeps the save, the cupboard, the guests, the paper and the goals. */
const $=id=>document.getElementById(id),KEY='bardak',VER=1;
let playing=false,page='',dead=false,tab=0,amt=1,lastT=0,acc=0,slow=0,sec=0,cold=0,shopKey='',hidden=0,moonN=0;
/* --- the save: never cleared, and what can not be read is put aside --- */
const load=()=>{let r=null;try{r=localStorage.getItem(KEY);if(r){const o=JSON.parse(r);if(o&&o.v<=VER){S=numbers(o);return}throw 0}}catch(e){if(r)try{localStorage.setItem(KEY+'.aside',r)}catch(x){}}};
const save=()=>{if(dead)return;/* on the title page the clock of the absence runs on */if(playing)S.last=Date.now();try{localStorage.setItem(KEY,JSON.stringify(S))}catch(e){}};
load();S.cps=base();
/* --- sounds, made here --- */
const Snd=(()=>{let a=null,out=null;const on=()=>{if(!S.snd)return null;if(!a){const A=window.AudioContext||window.webkitAudioContext;if(!A)return null;try{a=new A();out=a.createGain();out.gain.value=.5;out.connect(a.destination)}catch(e){return null}}if(a.state==='suspended'&&!document.hidden)a.resume();return a};
  const bell=(f,l,v,d=0,ty='sine')=>{const x=on();if(!x)return;const n=x.currentTime+d,o=x.createOscillator(),g=x.createGain();o.type=ty;o.frequency.value=f;g.gain.setValueAtTime(0,n);g.gain.linearRampToValueAtTime(v,n+.004);g.gain.exponentialRampToValueAtTime(.0001,n+l);o.connect(g);g.connect(out);o.start(n);o.stop(n+l+.02)};
  let last=0;return{clink(){const n=performance.now();if(n-last<45)return;last=n;const k=.92+Math.random()*.16+Brew.v/700;bell(2093*k,.16,.1);bell(3322*k,.1,.05);bell(523*k,.06,.06,0,'triangle')},buy(){bell(392,.12,.16,0,'triangle');bell(784,.3,.12,.07);bell(1176,.35,.07,.07)},up(){[523,659,784,1047].forEach((f,i)=>bell(f,.35,.1,i*.07))},door(){bell(1319,.8,.14);bell(1047,1,.14,.22)},served(){[784,988,1175].forEach((f,i)=>bell(f,.3,.1,i*.08))},no(){bell(180,.1,.1,0,'triangle')},purr(){for(let i=0;i<5;i++)bell(70+i%2*8,.09,.25,i*.07,'triangle')},moon(){bell(440,1.2,.1);bell(660,1.4,.08,.2);bell(554,1.6,.08,.4)},hush(){if(a&&a.state==='running')a.suspend()},wake(){if(a&&S.snd)a.resume()}}})();
/* --- goals --- */
const named=a=>[a[0],a[4]&&!Plus.has(a[0])?'? ? ?':pick(a[1]),a[4]&&!Plus.has(a[0])?t('A secret of the house','Çayevinin bir sırrı'):pick(a[2])];
const AL=AIMS.map(a=>[a[0],'','']);
const relabel=()=>AIMS.forEach((a,i)=>{const n=named(a);AL[i][1]=n[1];AL[i][2]=n[2]});
Plus.setup({id:KEY,aims:AL,keys:[],flush:save,loaded(){dead=true},look:{bg:'#f6e7c6',ink:'#2b1410',line:'#2b1410',accent:'#b3261b',on:'#f6e7c6',radius:12,width:2.5,font:'Cay,Georgia,serif'}});relabel();
const check=()=>{AIMS.forEach((a,i)=>{if(!Plus.has(a[0])&&a[3](S)){AL[i][1]=pick(a[1]);AL[i][2]=pick(a[2]);Plus.hit(a[0]);Snd.up()}})};
/* --- the glass --- */
const pour=()=>{if(!playing||page)return;const hot=Brew.in,n=perTap();Brew.tap();gain(n);S.hand+=n;S.taps++;cold=0;Room.tap('+'+fmt(n,1),hot);Snd.clink();plate();if(navigator.vibrate&&S.taps%1===0)try{navigator.vibrate(5)}catch(e){}};
const press=(x,y)=>{const[u,v]=Room.toW(x,y);
  if(Room.night>.5&&Math.hypot(u-318,v-122)<58){if(++moonN>=3){moonN=0;S.x.moon=1;Room.moon=6;Snd.moon()}else Snd.clink();return}
  if(Math.abs(u-772)<66&&v>596&&v<676){S.x.cat=(S.x.cat||0)+1;Room.cat=1.6;Snd.purr();return}
  if(S.laid?u>352&&u<560&&v>344&&v<402:u>572&&u<686&&v>610&&v<712){S.laid=S.laid?0:1;if(S.laid){S.x.spoon=1;Guest.go()}Snd.served();paper(S.laid?t('The spoon lies across the glass: no more guests for now.','Kaşık bardağın üstünde: şimdilik misafir gelmez.'):t('The spoon is back on the saucer. The door is open.','Kaşık tabağa döndü. Kapı açık.'));return}
  pour()};
Room.cv.addEventListener('pointerdown',e=>{e.preventDefault();const b=Room.cv.getBoundingClientRect();press(e.clientX-b.left,e.clientY-b.top)});
/* --- the guest at the door --- */
const Guest={g:null,left:0,len:1,next:32,done:0,box:$('guest'),
  wait(){this.next=(has('g1')?55:85)+Math.random()*(has('g1')?40:60)},
  come(){if(S.laid||this.g)return;const l=GUEST.filter(g=>g.id!==S.x.lastGuest);/* whoever was never here comes first */const q=l.filter(g=>!S.met[g.id]);this.g=(q.length?q:l)[Math.floor(Math.random()*(q.length||l.length))];this.len=this.left=has('g2')?40:20;this.done=0;Room.who=this.g.id;/* the cat can not be in two places, but see its third visit */Room.hide=this.g.id==='cat'&&(S.met.cat||0)%3!==2;Snd.door();this.show()},
  show(){const g=this.g;this.box.innerHTML='<b>'+pick(g.n)+'</b><button class="go">'+(g.id==='cat'?t('A saucer, then','Bir tabak öyleyse'):t('Pour a glass','Çay doldur'))+'</button><i><u></u></i>';this.box.querySelector('button').onclick=()=>this.serve();this.box.hidden=false;this.place()},
  place(){if(this.box.hidden)return;const r=$('room').getBoundingClientRect(),[x,y]=Room.toS(700,388),w=this.box.offsetWidth,h=this.box.offsetHeight;this.box.style.left=Math.max(w/2+8,Math.min(r.width-w/2-8,x))+'px';this.box.style.top=Math.max(h+76,y)+'px'},
  serve(){if(!this.g||this.done)return;const g=this.g,k=gift(Math.random()),m=S.met[g.id]||0,long=has('g3')?1.5:1;this.done=5.5;S.g++;S.met[g.id]=m+1;S.x.lastGuest=g.id;let w='';
    if(k==='order'){const n=order();gain(n);w='+'+fmt(n)+' '+t('glasses','bardak')}else if(k==='crowd'){Luck.crowd=40*long;w=t('everything ×5, ','her şey ×5, ')+Luck.crowd+t(' seconds',' saniye')}else if(k==='hands'){Luck.hands=14*long;w=t('your pouring ×12, ','senin eline ×12, ')+Luck.hands+t(' seconds',' saniye')}else{Luck.friend=40*long;w=t('20% off in the cupboard, ','dolapta %20 indirim, ')+Luck.friend+t(' seconds',' saniye')}
    this.box.innerHTML='<b>'+pick(g.n)+'</b><p>'+pick(g.say[m%3])+'</p><p class="gf">'+pick(GIFT[k])+': '+w+'</p>';this.place();Snd.served();shopKey=''},
  go(){this.g=null;Room.who=null;Room.hide=false;this.box.hidden=true;this.wait()},
  tick(d){if(this.g){if(this.done){this.done-=d;if(this.done<=0)this.go()}else{this.left-=d;const u=this.box.querySelector('u');if(u)u.style.width=Math.max(0,this.left/this.len*100)+'%';if(this.left<=0)this.go()}}else if(!S.laid&&!Guide.busy&&S.taps>12){this.next-=d;if(this.next<=0)this.come()}}};
/* --- the paper --- */
let newsT=0,newsL=-1;const paper=s=>{const e=$('news');e.style.opacity=0;newsT=10;setTimeout(()=>{e.textContent=s;e.style.opacity=1},300)};
const news=()=>{const l=NEWS.map((n,i)=>i).filter(i=>i!==newsL&&NEWS[i][0](S));if(!l.length)return;newsL=l[Math.floor(Math.random()*l.length)];paper(pick(NEWS[newsL][1]))};
/* --- the plate and the gauge --- */
const txt=(e,s)=>{if(e._s!==s){e._s=s;e.textContent=s}};
const plate=()=>{txt($('cn'),fmt(S.n)+(S.n<1e6?' '+t('glasses','bardak'):''));txt($('cs'),fmt(now(),1)+t(' a second',' / saniye'))};
const gauge=()=>{$('ned').style.left=Brew.v+'%';$('bar').className=has('b2')?'w':'';txt($('bt'),Brew.v<12?t('Cold glass','Soğuk bardak'):Brew.v<Brew.lo()?t('Pale','Açık'):Brew.in?t('The perfect red','Tavşan kanı'):t('Too dark','Fazla koyu'));txt($('bx'),Brew.in?'×'+new Intl.NumberFormat(LOC,{minimumFractionDigits:1,maximumFractionDigits:1}).format(Brew.mul):'×1');
  const l=[];if(Luck.crowd>0)l.push(t('Everything','Her şey')+' ×5 · '+Math.ceil(Luck.crowd));if(Luck.hands>0)l.push(t('Pouring','Doldurma')+' ×12 · '+Math.ceil(Luck.hands));if(Luck.friend>0)l.push(t('Cupboard −20%','Dolap −%20')+' · '+Math.ceil(Luck.friend));const h=l.map(s=>'<span>'+s+'</span>').join(''),e=$('luck');if(e._s!==h){e._s=h;e.innerHTML=h}};
/* --- the cupboard --- */
const icon=(e,f,z=.5)=>{const D=Math.min(2,devicePixelRatio||1)*1.15,x=e.getContext('2d');e.width=e.height=58*D;Art.use(x);x.setTransform(D,0,0,D,0,0);x.save();x.translate(29,54);x.scale(z,z);f();x.restore();Art.use(Room.cv.getContext('2d'))};
const MARK={hand:()=>Art.at(0,-4,.3,()=>{Art.glass(.7,Art.brew(66),0,1)}),brew:()=>Art.at(0,0,1,()=>{Art.ink('M0 -92C30 -60 34 -40 28 -20C20 2 -20 2 -28 -20C-34 -38 -14 -46 -12 -66C-6 -60 -2 -56 0 -50C4 -62 4 -78 0 -92Z',Art.RED,{lw:3});Art.ink('M2 -46C18 -28 14 -6 0 -6C-14 -6 -18 -22 -6 -34C-4 -28 0 -28 2 -46Z',Art.GOLD,{lw:2.400})}),guest:()=>Art.at(0,-4,1,()=>{Art.ink('M-34 -14C-26 -24 -28 -60 0 -74C28 -60 26 -24 34 -14Z',Art.GOLD,{lw:3,sh:'M6 -72C28 -60 26 -24 34 -14L12 -14C18 -30 20 -56 6 -72Z'});Art.circ(0,-79,6,Art.GOLD,{lw:2.600});Art.circ(0,-9,7,Art.RED,{lw:2.600})}),away:()=>Art.at(0,-46,1.100,()=>Art.moon(0)),link:()=>Art.at(0,-44,1,()=>{for(const[x,k]of[[-17,Art.RED],[17,Art.TEAL]]){Art.circ(x,0,22,null,{lw:13});Art.circ(x,0,22,null,{lw:7,st:k})}})};
const shown=()=>{let k=0;for(let i=0;i<HELP.length;i++)if(S.h[i]>0)k=i+1;return Math.min(HELP.length,Math.max(2,k+1)+(k>=1?1:0))};
const few=()=>amt===0?0:amt;
function shop(){const l=offered(),key=[tab,tab?l.map(u=>u.id).join():shown(),S.h.map(n=>n>0?1:0).join('')].join('|');
  txt($('amt'),amt?'×'+amt:t('Max','Hepsi'));const can=l.filter(u=>Math.ceil(u.cost*off())<=S.n).length,h=t('Upgrades','Yükseltmeler')+(can?'<em>'+can+'</em>':'');if($('t1')._s!==h){$('t1')._s=h;$('t1').innerHTML=h}
  $('t0').className=tab?'':'on';$('t1').className=tab?'on':'';$('amt').style.visibility=tab?'hidden':'';
  const L=$('list');if(key!==shopKey){shopKey=key;const y=L.scrollTop,same=L._t===tab;L._t=tab;L.innerHTML='';
    if(!tab)for(let i=0;i<shown();i++){const H=HELP[i],q=S.h[i]===0&&i>0&&S.h[i-1]===0,b=document.createElement('button');b.className='it'+(q?' q0':'');b.dataset.i=i;b.innerHTML='<canvas class="ic"></canvas><div><b>'+(q?'? ? ?':pick(H.n))+'</b><span class="ds"></span><span class="pr"></span></div><div class="q"></div>';L.append(b);const e=b.firstChild;if(q)icon(e,()=>{Art.at(0,-4,.300,()=>Art.glass(0,'#000',0,0))});else icon(e,Art.THING[i],[.58,.58,.56,.5,.49,.58,.54,.57][i])}
    else{if(!l.length){const e=document.createElement('div');e.id='none';e.textContent=t('Nothing new just now. Hire helpers, pour, and look again.','Şimdilik yeni bir şey yok. Yardımcı al, çay doldur, yine bak.');L.append(e)}for(const u of l){const b=document.createElement('button');b.className='it';b.dataset.u=u.id;b.innerHTML='<canvas class="ic"></canvas><div><b>'+pick(u.n)+'</b><span>'+pick(u.d)+'</span><span class="pr"></span></div><div></div>';L.append(b);icon(b.firstChild,u.g==='help'?()=>{Art.at(0,0,1,Art.THING[u.i]);Art.at(30,-74,.9,()=>{Art.ink('M0 -16L5 -5L17 -4L8 4L11 16L0 9L-11 16L-8 4L-17 -4L-5 -5Z',Art.GOLD,{lw:2.600})})}:MARK[u.g],.5)}}
    L.scrollTop=same?y:0}
  for(const b of L.children){if(b.dataset.i!=null){const i=+b.dataset.i,k=amt||Math.max(1,most(i)),p=cost(i,k),[,m,q]=b.children,sp=m.children;txt(sp[1],S.h[i]?t('each ','tanesi ')+fmt(each(i),1)+t(' a second',' / saniye')+(S.cps?' · %'+Math.round(S.h[i]*each(i)/S.cps*100):'').replace(/%(\d+)/,TR?'%$1':'$1%'):b.classList.contains('q0')?t('Someone you have not met yet','Henüz tanışmadığın biri'):pick(HELP[i].d));txt(sp[2],(k>1?k+' × ':'')+fmt(p)+' '+t('glasses','bardak'));txt(q,S.h[i]?String(S.h[i]):'');b.classList.toggle('no',p>S.n)}
    else if(b.dataset.u){const u=UPS.find(x=>x.id===b.dataset.u),p=Math.ceil(u.cost*off());txt(b.querySelector('.pr'),fmt(p)+' '+t('glasses','bardak'));b.classList.toggle('no',p>S.n)}}}
const hire=i=>{if(i>=shown())return;if(buy(i,amt||Math.max(1,most(i)))){Snd.buy();shop();plate()}else Snd.no()};
$('list').addEventListener('click',e=>{const b=e.target.closest('.it');if(!b||!playing)return;if(b.dataset.i!=null)hire(+b.dataset.i);else{const u=UPS.find(x=>x.id===b.dataset.u);if(take(u)){Snd.up();shop();plate();gauge()}else Snd.no()}});
$('t0').onclick=()=>{tab=0;shop()};$('t1').onclick=()=>{tab=1;shop()};$('amt').onclick=()=>{amt=amt===1?10:amt===10?0:1;shop()};
txt($('t0'),t('Helpers','Yardımcılar'));
/* --- pages --- */
const close=()=>{$('veil').hidden=true;page=''};
const open=(k,h)=>{page=k;$('veil').innerHTML='<div class="pg plate">'+h+'</div>';$('veil').hidden=false};
const clock=s=>{const h=Math.floor(s/3600),m=Math.floor(s/60)%60;return h?h+t(' h ',' sa ')+m+t(' min',' dk'):m?m+t(' min',' dk'):Math.floor(s)+t(' s',' sn')};
const SV={on:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.400" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9.500v5h3.500L12 19V5L7.500 9.500z" fill="currentColor"/><path d="M15.500 9a4 4 0 0 1 0 6M18 6.500a7.500 7.500 0 0 1 0 11"/></svg>',no:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.400" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9.500v5h3.500L12 19V5L7.500 9.500z" fill="currentColor"/><path d="M16 9.500l5 5M21 9.500l-5 5"/></svg>',menu:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round"><path d="M5 7h14M5 12h14M5 17h14"/></svg>'};
const sndB=()=>{$('bs').innerHTML=S.snd?SV.on:SV.no;$('bs').setAttribute('aria-label',t('Sound','Ses'))};sndB();$('bs').onclick=()=>{S.snd=S.snd?0:1;sndB();if(S.snd)Snd.clink();else Snd.hush()};
$('bm').innerHTML=SV.menu;$('bm').setAttribute('aria-label',t('Menu','Menü'));
const menu=()=>{if(page)return;const r=(a,b)=>'<span>'+a+'</span><b>'+b+'</b>';open('menu','<h2>'+t('The tea house','Çayevi')+'</h2><p>'+t('It goes on working while this page is open.','Bu sayfa açıkken de çalışmaya devam ediyor.')+'</p><div class="col"><button class="go" id="mgo">'+t('Back to the glass','Bardağa dön')+'</button><div class="two">'+Plus.btn('go a')+'<button class="go a" id="msv">'+t('Carry the save','Kaydı taşı')+'</button><button class="go a" id="mhow">'+t('How to play','Nasıl oynanır')+'</button><button class="go a" id="mout">'+t('Title page','Ana sayfa')+'</button></div></div><div class="st">'+r(t('Glasses in all','Toplam bardak'),fmt(S.all))+r(t('Poured by your hand','Kendi elinle'),fmt(S.hand))+r(t('Guests served','Ağırlanan misafir'),fmt(S.g))+r(t('Longest perfect red','En uzun tavşan kanı'),clock(S.best))+r(t('Upgrades','Yükseltme'),Object.keys(S.u).length+'/'+UPS.length)+r(t('Time at the table','Masada geçen süre'),clock(S.time))+'</div>');
  $('mgo').onclick=close;$('msv').onclick=()=>Plus.carry();$('mhow').onclick=()=>{close();Guide.again()};$('mout').onclick=()=>{close();title()}};$('bm').onclick=menu;
$('veil').addEventListener('click',e=>{if(e.target===$('veil'))close()});
/** After an absence: what was brewed meanwhile. */
const back=d=>{const a=away(d);if(a.n<1)return;gain(a.n);if(d<90)return;open('away','<h2>'+t('You were missed','Seni aradık')+'</h2><p>'+t('You were away for ','Yokluğun ')+clock(d)+t('. Meanwhile the tea house made',' sürdü. Bu arada çayevinden çıkan:')+'</p><div class="big">'+fmt(a.n)+' '+t('glasses','bardak')+'</div>'+(a.full?'<p>'+t('The kettle ran dry after ','Çaydanlık ')+clock(a.sec)+t('. A thermos would help.',' sonra kurudu. Bir termos işe yarar.')+'</p>':'')+'<div class="col"><button class="go" id="ago">'+t('Well done, everyone','Elinize sağlık')+'</button></div>');$('ago').onclick=()=>{close();Snd.served()}};
const title=()=>{if(playing)save();playing=false;Guide.stop();Guest.go();document.body.classList.add('t');$('title').hidden=false;Room.size();relabel();txt($('goals'),t('Goals','Hedefler')+' '+Plus.count+'/'+AIMS.length);txt($('play'),S.all?t('One more glass','Bir bardak daha'):t('Put the kettle on','Çayı koy'));logo()};
const start=()=>{playing=true;document.body.classList.remove('t');$('title').hidden=true;Room.size();Snd.wake();const d=Math.max(0,(Date.now()-S.last)/1000);S.last=Date.now();shopKey='';shop();plate();gauge();newsT=0;if(S.all&&d>20)back(d)};
$('play').onclick=start;$('goals').onclick=()=>Plus.open();$('how').onclick=()=>{start();Guide.again()};
txt($('wip'),t('Under construction: first stage','Yapım aşamasında: ilk aşama'));txt($('how'),t('How to play','Nasıl oynanır'));document.title=t('One More Glass','Bir Bardak Daha');
const logo=()=>{const e=$('logo'),D=Math.min(2,devicePixelRatio||1),w=e.getBoundingClientRect().width||340,h=w*.44;e.style.height=h+'px';e.width=w*D;e.height=h*D;const x=e.getContext('2d');Art.use(x);x.setTransform(D,0,0,D,w/2*D,h*.66*D);Art.name(t('ONE MORE','BİR BARDAK'),t('GLASS','DAHA'),w*.9);Art.use(Room.cv.getContext('2d'))};
/* --- time --- */
function frame(n){requestAnimationFrame(frame);if(document.hidden)return;let d=(n-lastT)/1000;if(d<.030)return;lastT=n;if(d>1)d=1;/* a pause is counted by the clock, below */
  const real=(Date.now()-S.last)/1000;
  if(playing){if(real>20&&!page){S.last=Date.now();back(real)}else{const e=Math.min(20,Math.max(0,real));S.last=Date.now();gain(now()*e);S.time+=e;Brew.tick(e);Luck.tick(e);if(!page)Guest.tick(e);if(S.taps){cold+=e;if(cold>300)S.x.cold=1}acc+=e;slow+=e;sec+=e;newsT-=e}
    if(acc>.1){acc=0;plate();gauge()}if(slow>.25){slow=0;shop()}if(sec>1){sec=0;check()}if(newsT<=0)news()}
  Room.step(d);if(!page||page==='away')Room.draw()}
setInterval(()=>{if(playing)save()},8000);
document.addEventListener('visibilitychange',()=>{if(document.hidden){if(playing)save();Snd.hush()}else{lastT=performance.now();Snd.wake()}});addEventListener('pagehide',()=>{if(playing)save()});
const fit=()=>{Room.size();Guest.place();if(!playing)logo()};addEventListener('resize',fit);
addEventListener('keydown',e=>{if(Plus.shown||e.ctrlKey||e.metaKey||e.altKey)return;const k=e.code;
  if(!playing){if((k==='Enter'||k==='Space')&&document.activeElement.tagName!=='BUTTON'){e.preventDefault();start()}return}
  if(k==='Escape'){e.preventDefault();page?close():menu();return}if(page){if((k==='Enter'||k==='Space')&&document.activeElement.tagName!=='BUTTON'){e.preventDefault();close()}return}
  if(k==='Space'||k==='Enter'){if(document.activeElement&&document.activeElement.tagName==='BUTTON')document.activeElement.blur();e.preventDefault();if(!e.repeat)pour();return}
  if(e.repeat)return;if(/^Digit[1-8]$/.test(k)){tab=0;hire(+k[5]-1)}else if(k==='KeyU'||k==='Tab'){e.preventDefault();tab=tab?0:1;shop()}else if(k==='KeyB')$('amt').click();else if(k==='KeyG')Guest.serve();else if(k==='KeyM')$('bs').click()});
document.addEventListener('contextmenu',e=>e.preventDefault());
(document.fonts&&document.fonts.load?Promise.race([Promise.all([document.fonts.load('900 30px Cay','ABC'),document.fonts.load('900 30px Cay','İğ')]),new Promise(r=>setTimeout(r,1500))]):Promise.resolve()).catch(()=>{}).then(()=>{title();lastT=performance.now();requestAnimationFrame(frame)});
