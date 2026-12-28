'use strict';
/* The cabin: the room behind, the table in front, the walk between games. The rules live in duel.js; here they are shown. */
const $=i=>document.getElementById(i),ui=$('ui'),veil=$('veil'),KEY='mumpayi';
const L=a=>TR?a[1]:a[0];

// ---------------------------------------------------------------- kept
let M={act:0,friends:[],mine:[],wins:0,deaths:0,room:{},seed:Date.now()%100000,met:{},end:0,sound:1,run:null};
try{M={...M,...JSON.parse(localStorage.getItem(KEY)||'{}')}}catch(e){}
const save=()=>{try{localStorage.setItem(KEY,JSON.stringify(M))}catch(e){}};

// ---------------------------------------------------------------- sound
let AC=null,NB=null;
const wake=()=>{try{AC=AC||new(window.AudioContext||window.webkitAudioContext)();if(AC.state==='suspended')AC.resume();drone()}catch(e){}};
function tone(f,l,ty='triangle',v=.1,to=0,w=0){if(!AC||!M.sound)return;const o=AC.createOscillator(),g=AC.createGain(),n=AC.currentTime+w;o.type=ty;o.frequency.setValueAtTime(f,n);if(to)o.frequency.exponentialRampToValueAtTime(to,n+l);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0006,n+l);o.connect(g).connect(AC.destination);o.start(n);o.stop(n+l+.02)}
function hiss(l,f,v=.2,to=0,ty='lowpass',w=0){if(!AC||!M.sound)return;if(!NB){NB=AC.createBuffer(1,AC.sampleRate*2,AC.sampleRate);const d=NB.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1}const s=AC.createBufferSource(),q=AC.createBiquadFilter(),g=AC.createGain(),n=AC.currentTime+w;s.buffer=NB;s.loop=true;q.type=ty;q.frequency.setValueAtTime(f,n);if(to)q.frequency.exponentialRampToValueAtTime(to,n+l);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0006,n+l);s.connect(q).connect(g).connect(AC.destination);s.start(n,Math.random());s.stop(n+l)}
let droned=null;function drone(){if(droned||!AC)return;const g=AC.createGain();g.gain.value=0;g.connect(AC.destination);for(const[f,d]of[[55,0],[55.6,0],[82.4,0]]){const o=AC.createOscillator();o.type='sine';o.frequency.value=f;o.connect(g);o.start()}droned=g;setInterval(()=>{if(!droned)return;droned.gain.setTargetAtTime(M.sound&&!document.hidden?.012+Math.random()*.01:0,AC.currentTime,1.5);if(Math.random()<.14&&M.sound&&!document.hidden){Math.random()<.5?tone(58+Math.random()*14,1.6,'sine',.03,40):hiss(.5,300,.03,90)}},2200)}
const SND={tap:()=>tone(330,.05,'triangle',.07),card:()=>hiss(.09,2600,.14,500,'bandpass'),land:()=>{tone(110,.12,'sine',.2,60);hiss(.08,900,.14)},hit:()=>{hiss(.14,1800,.22,200);tone(90,.14,'sine',.2,50)},die:()=>{hiss(.4,1200,.16,100);tone(200,.35,'sawtooth',.05,60)},weigh:(n)=>{tone(880+n*60,.25,'sine',.07);tone(1320+n*60,.3,'sine',.04,0,.03)},bell:()=>{tone(660,1.1,'sine',.12);tone(1320,.7,'sine',.05);tone(1785,.5,'sine',.03)},melt:()=>{hiss(.5,500,.14,3000);tone(300,.4,'sine',.05,120)},win:()=>[392,523,659,784].forEach((f,i)=>tone(f,.4,'triangle',.11,0,i*.13)),lose:()=>[220,208,175,131].forEach((f,i)=>tone(f,.6,'triangle',.11,0,i*.28)),latch:()=>{tone(150,.08,'square',.12);tone(90,.16,'square',.09,0,.09)},speak:()=>{for(let i=0;i<5;i++)tone(140+Math.random()*90,.07,'sawtooth',.03,0,i*.075)}};

// ---------------------------------------------------------------- the room behind the table
const bg=$('bg'),B=bg.getContext('2d');
let host={mask:null,mode:'wax',mood:0,look:0,blink:0,dead:0},grainC=null,dust=[];
const masks={};
function sizeBg(){const d=Math.min(1.5,devicePixelRatio||1);bg.width=innerWidth*d|0;bg.height=innerHeight*d|0;B.setTransform(d,0,0,d,0,0);grainC=cv(180,180);const g=grainC.getContext('2d'),im=g.createImageData(180,180);for(let i=0;i<im.data.length;i+=4){const v=Math.random()*255;im.data[i]=im.data[i+1]=im.data[i+2]=v;im.data[i+3]=16}g.putImageData(im,0,0);dust=[...Array(36)].map(()=>({x:Math.random(),y:Math.random(),s:Math.random()*1.6+.4,p:Math.random()*9}))}
addEventListener('resize',()=>{sizeBg();layout()});
let lastBg=0;
function drawBg(now){requestAnimationFrame(drawBg);if(document.hidden||now-lastBg<50)return;lastBg=now;const W=innerWidth,H=innerHeight,T=now/1000,m=host.mode,f=.86+Math.sin(T*9.3)*.05+Math.sin(T*23)*.03+Math.random()*.04;
  const pal=m==='volt'?['#020b07','#0a2416','#5cffb0','90,255,170']:m==='ink'?['#111110','#2e2c28','#e8e0d0','220,215,200']:['#0b0604','#2a170c','#ffb050','255,150,60'];
  B.fillStyle=pal[0];B.fillRect(0,0,W,H);
  // planks of the wall
  const pw=Math.max(46,W/11);for(let i=0;i*pw<W;i++){B.fillStyle=pal[1];B.globalAlpha=.42+((i*7)%5)*.07;B.fillRect(i*pw+1,0,pw-3,H*.5);B.globalAlpha=.25;B.fillStyle='#000';for(let k=0;k<3;k++)B.fillRect(i*pw+pw*(.2+k*.27),(i*53+k*71)%(H*.4),1,H*.12)}B.globalAlpha=1;
  // the table
  let g=B.createLinearGradient(0,H*.3,0,H);g.addColorStop(0,pal[1]);g.addColorStop(1,pal[0]);B.fillStyle=g;B.beginPath();B.moveTo(W*.05,H*.3);B.lineTo(W*.95,H*.3);B.lineTo(W*1.15,H);B.lineTo(-W*.15,H);B.fill();
  B.strokeStyle='#0007';B.lineWidth=2;for(let i=-4;i<=4;i++){B.beginPath();B.moveTo(W/2+i*W*.1,H*.3);B.lineTo(W/2+i*W*.16,H);B.stroke()}
  // the one who sits across
  const s=Math.min(W*.5,H*.26),cx=W/2+Math.sin(T*.4)*6,cy=H*.17+Math.sin(T*.7)*3;
  g=B.createRadialGradient(cx,cy+s*.5,s*.1,cx,cy+s*.5,s*1.2);g.addColorStop(0,'#000');g.addColorStop(.7,'#000d');g.addColorStop(1,'#0000');B.fillStyle=g;B.fillRect(cx-s*1.3,cy-s*.8,s*2.6,s*2.6);
  B.fillStyle='#030202';B.beginPath();B.ellipse(cx,cy,s*.34,s*.42,0,0,TAU);B.fill();B.beginPath();B.ellipse(cx,cy+s*.75,s*.75,s*.5,0,PI,TAU);B.fill();
  if(host.mask){const im=masks[host.mask]||(masks[host.mask]=maskOf(host.mask));B.globalAlpha=.78*f;B.drawImage(im,cx-s*.5,cy-s*.52,s,s);B.globalAlpha=1}
  if(T>host.blink)host.blink=T+2+Math.random()*4;const shut=host.blink-T<.13||host.dead;
  if(!shut){const ex=host.look*s*.03,ey=cy-s*.04;for(const d of[-1,1]){const x=cx+d*s*.12+ex;g=B.createRadialGradient(x,ey,0,x,ey,s*.09);const c=host.mood<0?'255,70,40':pal[3];g.addColorStop(0,'rgba('+c+',.95)');g.addColorStop(.25,'rgba('+c+',.5)');g.addColorStop(1,'rgba('+c+',0)');B.fillStyle=g;B.fillRect(x-s*.1,ey-s*.1,s*.2,s*.2);B.fillStyle='#fff6dc';B.beginPath();B.ellipse(x,ey,s*.022,s*.012+(host.mood>0?.004*s:0),0,0,TAU);B.fill()}}
  // the candle
  const x=W*(W>H?.09:.88),y=H*(W>H?.55:.2);g=B.createRadialGradient(x,y,4,x,y,Math.max(W,H)*.75);g.addColorStop(0,'rgba('+pal[3]+','+.3*f+')');g.addColorStop(.35,'rgba('+pal[3]+','+.08*f+')');g.addColorStop(1,'rgba(0,0,0,0)');B.fillStyle=g;B.globalCompositeOperation='lighter';B.fillRect(0,0,W,H);B.globalCompositeOperation='source-over';
  B.fillStyle='#cdbb94';B.fillRect(x-7,y+8,14,42);B.fillStyle='#e8d8b0';B.fillRect(x-7,y+8,5,30);B.fillStyle=pal[2];B.beginPath();const fl=Math.sin(T*7)*2;B.moveTo(x-6,y+6);B.quadraticCurveTo(x-7,y-6,x+fl,y-20*f);B.quadraticCurveTo(x+7,y-6,x+6,y+6);B.fill();B.fillStyle='#fff4d0';B.beginPath();B.ellipse(x,y+1,3,6,0,0,TAU);B.fill();
  for(const d of dust){d.y-=.0004*d.s;if(d.y<0)d.y=1;B.fillStyle='rgba('+pal[3]+','+(.12+.1*Math.sin(T+d.p))+')';B.fillRect((d.x+Math.sin(T*.3+d.p)*.01)*W,d.y*H,d.s,d.s)}
  // dark corners and grain
  g=B.createRadialGradient(W/2,H*.52,Math.min(W,H)*.25,W/2,H*.52,Math.max(W,H)*.75);g.addColorStop(0,'#0000');g.addColorStop(1,'#000e');B.fillStyle=g;B.fillRect(0,0,W,H);
  if(grainC){B.save();B.translate(-(Math.random()*180|0),-(Math.random()*180|0));B.fillStyle=B.createPattern(grainC,'repeat');B.fillRect(0,0,W+180,H+180);B.restore()}
  if(m==='volt'){B.fillStyle='#0003';for(let y=0;y<H;y+=4)B.fillRect(0,y,W,1.5)}}

// ---------------------------------------------------------------- words
let sayT=0;function hint(s,n=2.6){const e=$('say');e.textContent=s;e.style.opacity=1;clearTimeout(sayT);sayT=setTimeout(()=>e.style.opacity=0,n*1000)}
const speak=(who,line,n)=>{SND.speak();hint((who?who+': ':'')+line,n||3.4)};
function panel(h,on={},low){veil.className=low?'low':'';veil.innerHTML=h;veil.hidden=false;veil.onclick=null;for(const e of veil.querySelectorAll('[data-k]'))e.onclick=ev=>{ev.stopPropagation();wake();SND.tap();on[e.dataset.k]&&on[e.dataset.k](e.dataset.v,e)}}
const shut=()=>{veil.hidden=true;veil.innerHTML='';veil.onclick=null;$('info').hidden=true};
const HOST=t('The Host','Ev sahibi'),KIRPI=t('Hedgehog','Kirpi');
function talk(lines,then){let i=0;const show=()=>{if(i>=lines.length){shut();then&&then();return}const[w,en,tr]=lines[i];if(w==='h')SND.speak();panel('<div id="talk" class="p"><b>'+({h:HOST,k:KIRPI,s:t('Magpie','Saksağan'),p:t('Tortoise','Kaplumbağa'),'':''}[w])+'</b><p>'+(TR?tr:en)+'</p><div class="row" style="justify-content:flex-end"><button class="btn" data-k="skip">'+t('Skip','Geç')+'</button><button class="btn go" data-k="n">▶</button></div></div>',{n:()=>{i++;show()},skip:()=>{i=lines.length;show()}},true)};show()}
const STORY={
 begin:[['','The road ran out at a cabin. The door was open, the candle already lit.','Yol bir kulübede bitti. Kapı açıktı, mum çoktan yakılmıştı.'],['h','Sit. Nobody walks past my table at this hour.','Otur. Bu saatte kimse masamın yanından geçip gitmez.'],['h','We play for the candle. Seven weights on your side and you keep your share of it. Seven on mine...','Mumuna oynuyoruz. Senin kefende yedi ağırlık olursa payın sende kalır. Benimkinde yedi olursa...'],['k','Psst. In your hand. Yes, me. Kindling costs nothing, put it down and melt it to pay for the rest of us.','Hişt. Elindeyim. Evet, ben. Çıra bedava; masaya koy, sonra eritip bizim bedelimizi öde.']],
 act1:[['h','You walked all three of my paths. Few do.','Üç yolumu da yürüdün. Azı yürür.'],['','He turns something under the table. The candle goes green.','Masanın altında bir şeyi çeviriyor. Mum yeşile dönüyor.'],['h','Wax is old fashioned. Let us play it the new way.','Balmumu eski moda. Bir de yeni usul oynayalım.'],['k','I have seen this screen. I lost on it. Power grows every turn, and you may lay a card over a card.','Bu ekranı gördüm. Burada kaybettim. Akım her tur artar; kartın üstüne kart koyabilirsin.']],
 act2:[['h','Still here. Then I will print you properly.','Hâlâ buradasın. O zaman seni adam gibi basayım.'],['','The smell of ink. Somewhere a press begins to thump.','Mürekkep kokusu. Bir yerde baskı makinesi güm güm çalışıyor.'],['k','Listen. Before I was a card I sat where you sit. He printed me. Do not let the press finish your page.','Dinle. Kart olmadan önce senin yerinde oturuyordum. Beni bastı. Makine senin sayfanı bitirmesin.']],
 end:[['h','...Seven. You tipped it. Nobody has ever tipped it on my own night.','...Yedi. Kefeyi devirdin. Benim gecemde kimse deviremedi.'],['h','My name is Ziya. I lit that candle for someone who did not come back, and I could not bear an empty chair.','Adım Ziya. O mumu dönmeyen biri için yakmıştım; boş sandalyeye dayanamadım.'],['k','Then let us all up from the table, Ziya.','O zaman hepimizi masadan kaldır Ziya.'],['','He pinches the wick. In the dark there is the sound of many chairs, pushed back at once.','Fitili parmaklarıyla söndürüyor. Karanlıkta aynı anda geri itilen bir sürü sandalye sesi.'],['','Outside it is morning.','Dışarıda sabah.']]};
const QUIPS={win:[['Hm.','Hım.'],['The candle favours you. Tonight.','Mum senden yana. Bu gecelik.'],['Well cut.','İyi kestin.']],die:[['A pity. It was a pretty card.','Yazık. Güzel karttı.'],['Wax to wax.','Mumdan geldi muma gider.'],['One fewer.','Bir eksildin.']],big:[['That hurt the scale.','Terazi bunu hissetti.'],['Careful now.','Yavaş ol bakalım.']],idle:[['The wick is patient.','Fitil sabırlıdır.'],['Count your wax.','Mumunu say.'],['I knew a player who thought too long. He is on your left now.','Fazla düşünen bir oyuncu tanırdım. Şimdi solunda duruyor.']]};
const quip=k=>{const q=QUIPS[k][Math.random()*QUIPS[k].length|0];speak(HOST,L(q))};

// ---------------------------------------------------------------- cards as pictures
const faces=new Map();
function faceFor(e,v,mode){const k=mode+JSON.stringify([e,v.p,v.h,v.s,v.cost,v.black,v.hurt,v.sh,v.pale]);let c=faces.get(k);if(!c){c=face(e,v,mode);if(faces.size>260)faces.clear();faces.set(k,c)}const o=cv(FW,FH);o.getContext('2d').drawImage(c,0,0);o.className='cd';return o}
const viewOf=(e,mode,cost=true)=>{const f=facts(e);return{p:f.p,h:f.h,s:f.s,cost:cost?price(e,mode):{}}};
const thumb=(e,mode='wax')=>faceFor(e,viewOf(e,mode),mode);
function info(e,card){const f=card?{p:card.p,h:card.h,s:card.s}:facts(e),el=$('info');el.innerHTML='<h3>'+nameOf(e)+' · '+f.p+' / '+f.h+'</h3>'+f.s.map(s=>'<p><b>'+SEAL[s][1]+'</b> — '+SEAL[s][2]+'</p>').join('')+joinsOf(f.s).map(j=>'<p><b>✦ '+j[2]+'</b> — '+j[3]+'</p>').join('')+(f.s.length?'':'<p>'+t('No seals.','Mührü yok.')+'</p>');el.hidden=false}
$('info').onclick=()=>$('info').hidden=true;

// ---------------------------------------------------------------- one game at the table
let G=null; // {D, node, sel, melts, item, busy, view}
const sizeCards=()=>{const W=innerWidth,H=innerHeight,land=W>H&&H<=560;const cw=land?Math.min((W*.6-40)/4,(H-84)/3.95):Math.min((W-28)/4,(H-250)/4.4,132);document.documentElement.style.setProperty('--cw',Math.floor(cw)+'px');document.documentElement.style.setProperty('--gap','6px');document.documentElement.style.setProperty('--hw',Math.floor(land?Math.min(W*.085,cw*1.1):Math.min(W/5.2,cw*1.05,104))+'px')};
function layout(){sizeCards()}
function viewState(){const D=G.D,rows={};for(const w of['me','foe','q'])rows[w]=D[w].map((c,i)=>c&&{...snap(c),p:w==='q'?c.p:power(D,w,i)});return{rows,hand:D.hand.map(c=>({...snap(c),black:c.black,free:c.free})),scale:D.scale}}
function startDuel(node,row){const R=M.run,o=duelFor(R,node,row);const D=newDuel({...o,deck:R.deck,seed:Rng(node.s+R.n*977+M.deaths*31)()*1e9|0,items:R.items});
  G={D,node,sel:null,melts:[],item:null,busy:false,v:null};host.mode=D.mode;host.mask=D.boss?D.boss.mask:null;host.mood=0;G.v=viewState();render();
  if(D.boss){speak(D.boss.n,D.boss.rule,6)}else if(!M.met.first){M.met.first=1;save();speak(KIRPI,t('Tap a card, then a lane. When you are done, ring the bell.','Bir karta, sonra bir yola dokun. İşin bitince zili çal.'),5)}}
function render(){if(!G)return;const D=G.D,v=G.v;sizeCards();
  ui.innerHTML='<div id="table"><div id="hud"><span>'+(D.boss?'<b>'+D.boss.n+'</b>':t('Night ','Gece ')+(M.run.act+1)+' · '+t('path ','yol ')+(M.run.reg+1))+'</span><span>'+'🕯'.repeat(Math.max(0,M.run.wax))+'</span><span><button class="sq" data-a="help">?</button> <button class="sq" data-a="menu">❚❚</button></span></div><div id="mid"><div id="board"><div class="lanes" id="q"></div><div class="lanes" id="foe"></div><div id="scale"></div><div class="lanes" id="me"></div></div></div><div id="low"><div id="res"></div><div id="hand"></div></div></div>';
  for(const w of['q','foe','me']){const el=$(w);for(let i=0;i<4;i++){const d=document.createElement('div');d.className='slot';d.dataset.w=w;d.dataset.i=i;el.appendChild(d);fillSlot(d,w,i)}}
  drawScale(v.scale);
  // the hand
  const h=$('hand');for(const c of v.hand){const b=document.createElement('button');b.dataset.u=c.u;const real=D.hand.find(q=>q.u===c.u),cost=real?costOf(D,real):price(c.e,D.mode);b.appendChild(faceFor(c.e,{p:c.p,h:c.h,s:c.s,cost,black:c.black},D.mode));b.className=(G.sel===c.u?'on ':'')+(real&&canPlay(D,real)?'':'no');h.appendChild(b)}
  const res=$('res'),mode=D.mode;let s='';
  s+='<span class="chip">'+(mode==='wax'?t('Ash ','Kül ')+D.ash:mode==='volt'?t('Power ','Akım ')+D.res+'/'+D.max:t('Ink ','Mürekkep ')+D.res)+'</span>';
  s+='<button class="btn" data-a="deck"'+(D.drew||!D.deck.length?' disabled':'')+'>'+t('Deck','Deste')+' '+D.deck.length+'</button><button class="btn" data-a="side"'+(D.drew||!D.side?' disabled':'')+'>'+CARD[SIDE[mode]][0]+' '+D.side+'</button>';
  res.innerHTML=s;D.items.forEach((k,i)=>{const b=document.createElement('button');b.className='tok'+(G.item===i?' on':'');b.dataset.it=i;const c=token(k,mode);b.appendChild(c);b.title=ITEM[k][0];res.appendChild(b)});
  const bell=document.createElement('button');bell.className='btn go';bell.dataset.a='bell';bell.textContent='🔔';bell.disabled=G.busy;res.appendChild(bell);
  if(!G.busy&&mustDraw(D))for(const e of res.querySelectorAll('[data-a="deck"],[data-a="side"]'))e.classList.add('go')}
function fillSlot(d,w,i){const D=G.D,c=G.v.rows[w][i];d.innerHTML='';d.className='slot';
  if(c){const can=faceFor(c.e,{p:c.p,h:c.h,s:c.s,cost:{},hurt:w!=='q'&&G.hurt&&G.hurt[c.u],sh:c.sh},D.mode);d.appendChild(can);}
  if(w==='me'&&D.boss){if(D.dark===i)d.classList.add('dark');if(D.lock===i)d.classList.add('lock')}if(w==='foe'&&D.dark===i)d.classList.add('dark');
  if(w==='me'&&!G.busy){if(G.melts.includes(i))d.classList.add('melt');const sel=G.sel&&D.hand.find(q=>q.u===G.sel);if(sel&&lanesFor(sel).includes(i))d.classList.add('can');if(G.item!==null&&AIMED[D.items[G.item]]===2&&c)d.classList.add('can')}
  if(w==='foe'&&G.item!==null&&AIMED[D.items[G.item]]===1&&c&&!G.busy)d.classList.add('can')}
function needMelt(c){const D=G.D,k=costOf(D,c);if(D.mode!=='wax'||!k.w)return 0;return Math.max(0,k.w-G.melts.reduce((a,i)=>a+(D.me[i]?waxOf(D.me[i]):0),0))}
/** Lanes the chosen card may go to right now. */
function lanesFor(c){const D=G.D;if(!canPlay(D,c))return[];const out=[];for(let i=0;i<4;i++){if(i===D.lock)continue;const occ=D.me[i];if(D.mode==='volt'){out.push(i);continue}if(!occ){if(!needMelt(c))out.push(i)}else if(D.mode==='wax'&&G.melts.includes(i)&&!has(occ,'dokuz')&&!needMelt(c))out.push(i)}return out}
function drawScale(v){const s=$('scale');if(!s)return;let h='';for(let i=WIN;i>=1;i--)h+='<i class="'+(-v>=i?'foe':'')+'"></i>';h+='<i class="z"></i>';for(let i=1;i<=WIN;i++)h+='<i class="'+(v>=i?'me':'')+'"></i>';s.innerHTML=h}
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
const slotEl=(w,i)=>document.querySelector('.slot[data-w="'+w+'"][data-i="'+i+'"]');
function where(u){for(const w of['me','foe','q']){const i=G.v.rows[w].findIndex(c=>c&&c.u===u);if(i>=0)return[w,i]}return null}
/** Shows what the rules did, in order, on the picture of the table. */
async function show(){const g=G,D=g.D,ev=D.ev.splice(0);g.hurt=g.hurt||{};const redraw=(w,i)=>{const d=slotEl(w,i);if(d)fillSlot(d,w,i)};
  for(const e of ev){if(G!==g)return;const R=g.v.rows;
    switch(e.k){
    case'land':{R[e.who][e.l]={...e.c};if(e.who==='foe'&&R.q[e.l]&&R.q[e.l].u===e.c.u){R.q[e.l]=null;redraw('q',e.l)}redraw(e.who,e.l);const c=slotEl(e.who,e.l)?.firstChild;if(c)c.animate([{transform:'translateY('+(e.who==='me'?40:-40)+'px) scale(1.15)',opacity:0},{transform:'none',opacity:1}],{duration:220,easing:'ease-out'});SND.land();await sleep(170);break}
    case'queue':R.q[e.l]={...e.c};redraw('q',e.l);break;
    case'draw':SND.card();break;
    case'move':{const c=R[e.who][e.a];R[e.who][e.a]=null;R[e.who][e.b]={...e.c};redraw(e.who,e.a);redraw(e.who,e.b);const el=slotEl(e.who,e.b)?.firstChild;if(el)el.animate([{transform:'translateX('+(e.a-e.b)*105+'%)'},{transform:'none'}],{duration:220});SND.card();await sleep(160);break}
    case'strike':{const el=slotEl(e.who,e.i)?.firstChild;if(el){const dx=(e.j-e.i)*105,dy=e.who==='me'?-55:55;el.animate([{transform:'none'},{transform:'translate('+dx+'%,'+dy+'%) scale(1.08)',offset:.45},{transform:'none'}],{duration:330,easing:'ease-in-out'})}await sleep(150);if(!e.scale)SND.hit();await sleep(150);break}
    case'hurt':{const w=e.who;if(R[w][e.l]&&R[w][e.l].u===e.u){R[w][e.l]={...R[w][e.l],h:e.c.h,sh:e.c.sh};g.hurt[e.u]=1;redraw(w,e.l);slotEl(w,e.l)?.animate([{transform:'translateX(-5px)'},{transform:'translateX(5px)'},{transform:'none'}],{duration:160})}await sleep(110);break}
    case'shell':{const p=where(e.u);if(p){R[p[0]][p[1]].sh=0;redraw(...p)}tone(1200,.2,'sine',.08);await sleep(150);break}
    case'die':{const w=e.who,c=R[w][e.l];if(c&&c.u===e.u){const el=slotEl(w,e.l)?.firstChild;if(el&&!e.quiet){SND.die();el.animate([{opacity:1,transform:'none',filter:'none'},{opacity:0,transform:'translateY(20px) rotate(8deg) scale(.7)',filter:'sepia(1) brightness(.3)'}],{duration:300,fill:'forwards'});await sleep(280)}R[w][e.l]=null;redraw(w,e.l);if(w==='me'&&!e.melted&&Math.random()<.18)quip('die')}break}
    case'melt':SND.melt();{const el=slotEl('me',e.l)?.firstChild;if(el)el.animate([{filter:'none'},{filter:'sepia(1) brightness(1.8) saturate(3)'},{filter:'none'}],{duration:280});await sleep(200)}break;
    case'over':{const p=where(e.u);if(p){R[p[0]][p[1]]=null;redraw(...p)}break}
    case'scale':{const d=e.v-g.v.scale;g.v.scale=e.v;drawScale(e.v);if(d){SND.weigh(Math.abs(e.v));const s=$('scale');s?.animate([{transform:'scale(1.25)'},{transform:'none'}],{duration:250});host.mood=e.v>2?-1:e.v<-2?1:0;if(Math.abs(d)>=3)quip('big');await sleep(170)}break}
    case'stat':case'heal':case'grow':{const p=where(e.c.u);if(p){R[p[0]][p[1]]={...e.c};redraw(...p);const el=slotEl(...p)?.firstChild;el?.animate([{filter:'brightness(2)'},{filter:'none'}],{duration:350})}await sleep(e.k==='grow'?260:90);break}
    case'join':{const j=JOIN[e.j];hint('✦ '+j[2],2.2);tone(523,.5,'sine',.08);tone(784,.5,'sine',.07,0,.1);await sleep(250);break}
    case'res':break;
    case'rule':if(D.boss){hint(D.boss.rule,2.8);SND.speak();await sleep(600)}break;
    case'dark':case'lock':for(let i=0;i<4;i++){redraw('me',i);redraw('foe',i)}await sleep(150);break;
    case'black':hint(t('One of your cards is blacked out.','Kartlarından biri karalandı.'),2);break;
    case'press':if(e.on){const d=slotEl('me',e.l);d?.animate([{transform:'scaleY(.8)'},{transform:'none'}],{duration:220});SND.latch();await sleep(200)}break;
    case'tired':hint(t('No cards left. His pan grows heavier.','Kart kalmadı. Onun kefesi ağırlaşıyor.'),2.4);await sleep(500);break;
    case'phase':host.dead=1;SND.bell();hint(t('The host is not finished.','Daha bitmedi.'),2.4);await sleep(700);host.dead=0;break;
    case'mode':host.mode=e.m;await sleep(500);break;
    case'foe':await sleep(120);break;
    case'item':case'miss':case'end':case'you':case'over_':break}}
  if(G!==g)return;g.hurt={};g.v=viewState();render()}
async function act(f){const g=G;if(!g||g.busy)return;g.busy=true;$('info').hidden=true;g.D.ev=g.D.ev||[];f();render();g.busy=true;await show();if(G!==g)return;g.busy=false;g.v=viewState();render();if(g.D.over)finish()}
ui.addEventListener('click',e=>{wake();const b=e.target.closest('button'),slot=e.target.closest('.slot');if(b&&b.dataset.a==='menu'){menu();return}
  if(!G)return;const D=G.D;
  if(b&&b.dataset.a==='help'){const el=$('info');el.innerHTML='<h3>'+t('At the table','Masada')+'</h3><p>'+(D.mode==='wax'?t('Cards cost wax: mark your own cards to melt them. Some cost ash, left by cards that fell.','Kartların bedeli balmumu: kendi kartlarını işaretleyip eritirsin. Bazıları düşen kartlardan kalan külü ister.'):D.mode==='volt'?t('Power fills and grows each turn. A card may be laid over another.','Akım her tur dolar ve artar. Kartın üstüne kart konabilir.'):t('Two ink a turn. The press walks your lanes and copies what it finds.','Her tur iki mürekkep. Baskı makinesi yollarında gezip bulduğunu basar.'))+'</p><p>'+t('A blow into an empty lane lands on the scale. Seven wins. Hold a card to read it.','Boş yola vuran teraziye gider. Yedi olan kazanır. Kartı okumak için basılı tut.')+'</p>';el.hidden=false;return}
  if(G.busy)return;
  if(b&&b.dataset.a){const a=b.dataset.a;if(a==='deck'||a==='side'){act(()=>{draw(D,a==='side')});return}
    if(a==='bell'){if(mustDraw(D)){hint(t('Draw first: the deck, or ','Önce çek: deste ya da ')+CARD[SIDE[D.mode]][0]+'.',2);return}G.sel=G.item=null;G.melts=[];SND.bell();act(()=>endTurn(D));return}}
  if(b&&b.dataset.it!=null){const i=+b.dataset.it,k=D.items[i];hint(ITEM[k][0],2.4);if(!AIMED[k]){act(()=>use(D,i));G.item=null;return}G.item=G.item===i?null:i;G.sel=null;G.melts=[];render();return}
  if(b&&b.dataset.u){const u=+b.dataset.u,c=D.hand.find(q=>q.u===u);if(!c)return;SND.card();G.item=null;G.melts=[];if(G.sel===u){G.sel=null;$('info').hidden=true}else{G.sel=u;info(c.e,c);setTimeout(()=>$('info').hidden=true,2600);if(mustDraw(D))hint(t('Draw first.','Önce çek.'),1.6);else if(!canPlay(D,c))hint(c.black?t('It is blacked out.','Karalanmış.'):t('Not enough yet.','Henüz yetmiyor.'),1.6)}render();return}
  if(slot){const w=slot.dataset.w,i=+slot.dataset.i;
    if(G.item!==null){const k=D.items[G.item];if(AIMED[k]===1&&w==='foe'&&D.foe[i]||AIMED[k]===2&&w==='me'&&D.me[i]){const it=G.item;G.item=null;act(()=>use(D,it,i))}return}
    const c=G.sel&&D.hand.find(q=>q.u===G.sel);
    if(c&&w==='me'&&!mustDraw(D)){if(lanesFor(c).includes(i)){const u=c.u,m=G.melts.slice();act(()=>{if(play(D,u,i,m)){G.sel=null;G.melts=[]}});return}
      if(D.mode==='wax'&&costOf(D,c).w&&meltable(D.me[i])&&canPlay(D,c)){const k=G.melts.indexOf(i);if(k>=0)G.melts.splice(k,1);else if(needMelt(c))G.melts.push(i);SND.tap();render();return}}
    const card=G.v.rows[w][i];if(card)info(card.e,card)}});
let holdT=0;ui.addEventListener('pointerdown',e=>{const b=e.target.closest('#hand button');if(!b||!G)return;holdT=setTimeout(()=>{const c=G.D.hand.find(q=>q.u===+b.dataset.u);if(c)info(c.e,c)},450)});addEventListener('pointerup',()=>clearTimeout(holdT));addEventListener('pointercancel',()=>clearTimeout(holdT));

// ---------------------------------------------------------------- what comes after a game
function finish(){const D=G.D,R=M.run,node=G.node,won=D.over===1;R.items=D.items;R.n++;
  if(!won){SND.lose();R.wax--;host.mood=1;save();
    if(R.wax<=0||node.k==='boss'&&R.wax<=1){setTimeout(death,900);return}
    setTimeout(()=>panel('<div class="card p"><h2>'+t('Your flame gutters','Alevin titredi')+'</h2><p>'+'🕯'.repeat(R.wax)+'</p><p>'+t('One share of the candle is gone.','Mum payından biri gitti.')+'</p><div class="row"><button class="btn go" data-k="ok">'+t('Sit again','Yeniden otur')+'</button></div></div>',{ok:()=>{G=null;shut();backToWalk()}}),700);return}
  SND.win();quip('win');R.coins+=D.coins+(node.k==='hard'?3:node.k==='boss'?5:2);R.won++;M.wins++;const boss=node.k==='boss';save();
  setTimeout(()=>{G=null;host.mask=null;host.mood=0;
    pickCard(boss||node.k==='hard',()=>{if(boss)bossDown();else{advance();backToWalk()}})},900)}
function pickCard(rare,then){const R=M.run,l=offer(R,3,rare?1:0,M.mine);R.offered=l;save();
  panel('<div class="card p"><h2>'+(rare?t('A card from the tales','Masallardan bir kart'):t('Take one','Birini al'))+'</h2><div class="cards"></div><div class="row"><button class="btn" data-k="no">'+t('Take none (+2 coins)','Alma (+2 akçe)')+'</button></div></div>',{no:()=>{R.coins+=2;save();shut();then()}});
  cardRow(veil.querySelector('.cards'),l,e=>{R.deck.push(e);SND.card();save();shut();then()})}
/** Cards to choose from: one tap shows, the second takes. */
function cardRow(el,list,pick,label){let sel=-1;list.forEach((e,i)=>{const b=document.createElement('button');b.appendChild(thumb(e,modeOf(M.run)));if(label){const s=document.createElement('small');s.textContent=label(e,i);b.appendChild(s)}b.onclick=()=>{wake();if(sel===i){$('info').hidden=true;pick(e,i);return}sel=i;SND.tap();[...el.children].forEach((c,j)=>c.classList.toggle('on',j===i));info(e)};el.appendChild(b)})}
/** The node under one's feet is done. */
function advance(){const R=M.run;R.pending=null;save()}
function bossDown(){const R=M.run;R.pending=null;R.wax=Math.min(3,R.wax+1);
  if(R.endless){R.endless++;R.reg=(R.reg+1)%3;region(R);save();talk([['h','Another path, then. They only get longer.','Bir yol daha. Gittikçe uzuyorlar.']],backToWalk);return}
  if(R.reg<2){R.reg++;region(R);save();talk([['h',['The first path is behind you. The second is not so kind.','Two down. Sit closer to the light.'][R.reg-1],['İlk yol arkanda. İkincisi bu kadar insaflı değil.','İki yol bitti. Işığa yaklaş.'][R.reg-1]]],backToWalk);return}
  const a=R.act;if(a<2){M.act=Math.max(M.act,a+1);M.run=newRun(a+1,M.seed+M.wins*13,M);save();talk(a?STORY.act2:STORY.act1,backToWalk);host.mode=MODES[a+1];return}
  M.end=1;M.run=null;save();talk(STORY.end,()=>panel('<div class="card p"><h1>'+t('The End','Son')+'</h1><p>'+t('The table is still there if you want it: an endless path is open.','Masa yine de orada: sonsuz yol açıldı.')+'</p><div class="row"><button class="btn go" data-k="t">'+t('Menu','Menü')+'</button></div></div>',{t:title}))}
// ---------------------------------------------------------------- death, and the card one leaves behind
function death(){const R=M.run,deck=R.deck.filter(e=>!['cira','bit','harf'].includes(e.id));M.deaths++;G=null;host.mask=null;host.mood=1;save();
  const pool=()=>{const r=Rng(Date.now()%1e6);return r.mix(deck).slice(0,3)};const got={};
  const step=n=>{const titles=[t('Whose strength?','Kimin gücü?'),t('Whose life?','Kimin canı?'),t('Whose seals?','Kimin mühürleri?')];if(n>=3)return drawOwn(got);
    panel('<div class="card p"><h2>'+titles[n]+'</h2><div class="cards"></div></div>');const l=pool();cardRow(veil.querySelector('.cards'),l,e=>{got[n]=facts(e);if(n===2)got.cost=facts(e);step(n+1)})};
  talk([['h','Your candle is out. Do not look like that. Nobody leaves empty handed.','Mumun söndü. Öyle bakma. Kimse eli boş gitmez.'],['h','Before you go, you will make me a card.','Gitmeden bana bir kart yapacaksın.']],()=>step(0))}
function drawOwn(got){const strokes=[];let cur=null;
  panel('<div class="card p"><h2>'+t('Draw it, and name it','Çiz ve adını koy')+'</h2><canvas id="draw" width="300" height="300"></canvas><p><input id="nm" maxlength="14" style="font:18px Georgia;padding:6px 10px;border-radius:8px;border:1px solid #8a6a3a;background:#20160c;color:#eadcc0;text-align:center" value="'+t('Stranger','Yabancı')+'"></p><div class="row"><button class="btn" data-k="clr">'+t('Wipe','Sil')+'</button><button class="btn go" data-k="ok">'+t('Leave it on the table','Masaya bırak')+'</button></div></div>',{
    clr:()=>{strokes.length=0;paint()},ok:()=>{const nm=($('nm').value||t('Stranger','Yabancı')).slice(0,14);const p=got[0].p,h=got[1].h,s=got[2].s.slice(0,3),w=got.cost.w||1,a=got.cost.a;
      const e={id:'yolcu',n:nm,f:[p,h,w,a],s,dr:strokes.length?strokes:null};if(!e.dr)delete e.dr;M.mine.push(e);M.mine=M.mine.slice(-4);const act=M.run.act,endless=M.run.endless;M.run=newRun(act,M.seed+M.deaths*101,M,endless?1:0);save();shut();backToWalk()}});
  const c=$('draw'),g=c.getContext('2d'),paint=()=>{g.clearRect(0,0,300,300);g.strokeStyle='#1b1410';g.lineWidth=6;g.lineCap=g.lineJoin='round';for(const s of strokes){g.beginPath();g.moveTo(s[0]*3,s[1]*3);for(let i=2;i<s.length;i+=2)g.lineTo(s[i]*3,s[i+1]*3);if(s.length<4)g.lineTo(s[0]*3+1,s[1]*3+1);g.stroke()}};
  const at=e=>{const r=c.getBoundingClientRect();return[Math.round(clamp((e.clientX-r.left)/r.width*100,2,98)),Math.round(clamp((e.clientY-r.top)/r.height*100,2,98))]};
  c.onpointerdown=e=>{c.setPointerCapture(e.pointerId);cur=at(e);strokes.push(cur);paint()};c.onpointermove=e=>{if(!cur)return;const[x,y]=at(e);if(Math.hypot(x-cur[cur.length-2],y-cur[cur.length-1])>2&&cur.length<120){cur.push(x,y);paint()}};c.onpointerup=c.onpointercancel=()=>cur=null}

// ---------------------------------------------------------------- the walk
const NODE_ICON={start:'⌂',duel:'⚔',hard:'☠',boss:'👁',pick:'❖',ocak:'♨',muhur:'✪',terzi:'✂',cerci:'₵',kuyu:'◎',heybe:'✚',bilmece:'?',fal:'☾'};
function backToWalk(){G=null;shut();const R=M.run;if(!R){title();return}host.mode=modeOf(R);host.mask=null;host.mood=0;
  const rows=R.map,[ar,ai]=R.at,H=rows.length*88+60,pos=(r,i)=>[30+rows[r][i].x*340,H-50-rows[r][i].y*88];
  let lines='',nodes='';rows.forEach((row,r)=>row.forEach((p,i)=>{const[x,y]=pos(r,i);for(const j of p.to){const[a,b]=pos(r+1,j),walked=R.st.some((s,k)=>s[0]===r&&s[1]===i&&R.st[k+1]&&R.st[k+1][1]===j);lines+='<path d="M'+x+' '+y+' Q'+(x+a)/2+' '+((y+b)/2+10)+' '+a+' '+b+'" fill="none" stroke="'+(walked?'#e8b860':'#8a6a44')+'" stroke-width="'+(walked?3.5:2)+'" stroke-dasharray="'+(walked?'':'3 7')+'"/>'}
    const can=!R.pending&&r===ar+1&&rows[ar][ai].to.includes(i),here=r===ar&&i===ai,pend=R.pending&&here;
    nodes+='<g class="node" data-r="'+r+'" data-i="'+i+'" opacity="'+(can||here?1:r<=ar?.35:.75)+'"><circle cx="'+x+'" cy="'+y+'" r="'+(p.k==='boss'?30:23)+'" fill="'+(here?'#8a4a14':can?'#4a3018':'#1c120a')+'" stroke="'+(can||pend?'#ffd070':'#8a6a3a')+'" stroke-width="'+(can||pend?3:1.5)+'">'+(can||pend?'<animate attributeName="stroke-opacity" values="1;.3;1" dur="1.6s" repeatCount="indefinite"/>':'')+'</circle><text x="'+x+'" y="'+(y+8)+'" text-anchor="middle" font-size="'+(p.k==='boss'?28:22)+'" fill="#f0dcb0">'+NODE_ICON[p.k]+'</text></g>'}));
  const boss=R.endless?null:BOSS[R.act*3+R.reg];
  ui.innerHTML='<div style="display:flex;flex-direction:column;height:100%"><div id="hud"><span>'+(R.endless?t('Endless path ','Sonsuz yol ')+R.endless:t('Night ','Gece ')+(R.act+1)+' · '+boss.n)+'</span><span>'+'🕯'.repeat(R.wax)+' · '+R.coins+' ₵</span><button class="sq" data-a="menu">❚❚</button></div><div id="map"><svg viewBox="0 0 400 '+H+'">'+lines+nodes+'</svg></div><div class="row" style="margin:6px"><button class="btn" data-a="deck">'+t('My cards ','Kartlarım ')+R.deck.length+'</button><button class="btn" data-a="room">'+t('Get up','Masadan kalk')+'</button></div></div>';
  const mp=$('map');mp.scrollTop=pos(Math.min(ar+1,rows.length-1),0)[1]*(mp.clientWidth/400)-mp.clientHeight*.6;
  mp.onclick=e=>{const n=e.target.closest('.node');if(!n)return;wake();const r=+n.dataset.r,i=+n.dataset.i,cur=R.at;if(R.pending){if(r===cur[0]&&i===cur[1])enter();return}if(r!==cur[0]+1||!rows[cur[0]][cur[1]].to.includes(i)){hint(KINDS[rows[r][i].k],1.4);return}R.at=[r,i];R.st.push([r,i]);R.pending=1;SND.latch();save();hint(KINDS[rows[r][i].k],1.4);enter()};
  ui.querySelector('[data-a="deck"]').onclick=()=>showDeck();ui.querySelector('[data-a="room"]').onclick=()=>room()}
function showDeck(){const R=M.run;panel('<div class="card p"><h2>'+t('My cards','Kartlarım')+'</h2><div class="cards"></div><div class="row"><button class="btn go" data-k="ok">'+t('Close','Kapat')+'</button></div></div>',{ok:()=>{shut()}});const el=veil.querySelector('.cards');for(const e of R.deck){const b=document.createElement('button');b.appendChild(thumb(e,modeOf(R)));b.onclick=()=>info(e);el.appendChild(b)}}
function note(h,p,then){panel('<div class="card p"><h2>'+h+'</h2><p>'+p+'</p><div class="row"><button class="btn go" data-k="ok">'+t('Go on','Devam')+'</button></div></div>',{ok:()=>{shut();then()}})}
/** Whatever waits where one stands. */
function enter(){const R=M.run,[r,i]=R.at,p=R.map[r][i],done=()=>{advance();backToWalk()},r0=Rng(p.s);
  if(p.k==='start'){done();return}
  if(p.k==='duel'||p.k==='hard'||p.k==='boss'){const go=()=>{shut();startDuel(p,r)};if(p.k==='boss'&&!R.endless){const b=BOSS[R.act*3+R.reg];host.mask=b.mask;note(b.n,b.rule,go)}else go();return}
  if(p.k==='pick'){pickCard(false,done);return}
  if(p.k==='heybe'){const l=Object.keys(ITEM);const got=[];while(R.items.length<3&&got.length<2){const k=r0.of(l);R.items.push(k);got.push(ITEM[k][0])}SND.card();save();note(KINDS.heybe,got.length?got.join('<br>'):t('Your pockets are full.','Ceplerin dolu.'),done);return}
  if(p.k==='ocak'){const fire=(twice)=>{panel('<div class="card p"><h2>'+KINDS.ocak+'</h2><p>'+(twice?t('Warm it once more? The fire may take it.','Bir daha ısıtılsın mı? Ateş alabilir.'):t('Warm one card by the fire.','Bir kartı ateşte ısıt.'))+'</p><div class="row"><button class="btn" data-k="s" data-v="p">'+t('Strength +1','Güç +1')+'</button><button class="btn" data-k="s" data-v="h">'+t('Life +2','Can +2')+'</button><button class="btn" data-k="no">'+t('Walk on','Yürü')+'</button></div></div>',{no:()=>{shut();done()},s:v=>{panel('<div class="card p"><h2>'+t('Which card?','Hangi kart?')+'</h2><div class="cards"></div></div>');cardRow(veil.querySelector('.cards'),R.deck,(e,ix)=>{const c=R.deck[ix];if(twice&&Math.random()<.4){R.deck.splice(ix,1);SND.die();save();note(KINDS.ocak,t('The fire kept it.','Ateş onu aldı.'),done);return}if(v==='p')c.p=(c.p||0)+1;else c.h=(c.h||0)+2;SND.melt();save();if(!twice&&!c.sw)panel('<div class="card p"><h2>'+KINDS.ocak+'</h2><p>'+t('Stay a little longer?','Biraz daha kalınsın mı?')+'</p><div class="row"><button class="btn" data-k="y">'+t('Stay','Kal')+'</button><button class="btn go" data-k="n">'+t('Walk on','Yürü')+'</button></div></div>',{y:()=>fire(true),n:()=>{shut();done()}});else{shut();done()}})}})};fire(false);return}
  if(p.k==='muhur'){const from=R.deck.filter(e=>facts(e).s.length);const none=()=>note(KINDS.muhur,t('The stone stays cold.','Taş soğuk kaldı.'),done);if(!from.length||R.deck.length<3){none();return}
    panel('<div class="card p"><h2>'+KINDS.muhur+'</h2><p>'+t('One card gives its seals and is gone.','Bir kart mührünü verip gider.')+'</p><div class="cards"></div><div class="row"><button class="btn" data-k="no">'+t('Walk on','Yürü')+'</button></div></div>',{no:()=>{shut();done()}});
    cardRow(veil.querySelector('.cards'),from,a=>{panel('<div class="card p"><h2>'+t('Who receives them?','Kime geçsin?')+'</h2><div class="cards"></div></div>');const to=R.deck.filter(e=>e!==a&&!e.f);cardRow(veil.querySelector('.cards'),to,b=>{const n=press(a,b);R.deck.splice(R.deck.indexOf(b),1,n);R.deck.splice(R.deck.indexOf(a),1);SND.latch();save();note(nameOf(n),t('The seals took.','Mühürler tuttu.'),done)})});return}
  if(p.k==='terzi'){const l=R.deck.filter(sewable);if(l.length<2){note(KINDS.terzi,t('Nothing to sew.','Dikilecek bir şey yok.'),done);return}
    panel('<div class="card p"><h2>'+KINDS.terzi+'</h2><p>'+t('Two cards sewn into one.','İki kart tek kart olur.')+'</p><div class="cards"></div><div class="row"><button class="btn" data-k="no">'+t('Walk on','Yürü')+'</button></div></div>',{no:()=>{shut();done()}});
    cardRow(veil.querySelector('.cards'),l,a=>{panel('<div class="card p"><h2>'+t('Sew with?','Neyle dikilsin?')+'</h2><div class="cards"></div></div>');cardRow(veil.querySelector('.cards'),l.filter(e=>e!==a&&e.id!==a.id),b=>{const n=sew(a,b);R.deck.splice(R.deck.indexOf(a),1);R.deck.splice(R.deck.indexOf(b),1,n);SND.card();save();panel('<div class="card p"><h2>'+nameOf(n)+'</h2><div class="cards"></div><div class="row"><button class="btn go" data-k="ok">'+t('Go on','Devam')+'</button></div></div>',{ok:()=>{shut();done()}});veil.querySelector('.cards').appendChild(thumb(n,modeOf(R)))})});return}
  if(p.k==='cerci'){const l=offer(R,3,0,[]).concat(offer(R,1,1,[])),sold={};const items=[r0.of(Object.keys(ITEM)),r0.of(Object.keys(ITEM))];
    const draw0=()=>{panel('<div class="card p"><h2>'+KINDS.cerci+' · '+R.coins+' ₵</h2><div class="cards"></div><div class="row">'+items.map((k,j)=>'<button class="btn" data-k="it" data-v="'+j+'"'+(sold['i'+j]||R.coins<COIN.item||R.items.length>=3?' disabled':'')+'>'+ITEM[k][0]+'<small>'+COIN.item+' ₵</small></button>').join('')+'</div><div class="row"><button class="btn go" data-k="ok">'+t('Walk on','Yürü')+'</button></div></div>',{ok:()=>{shut();done()},it:j=>{if(R.coins<COIN.item)return;R.coins-=COIN.item;R.items.push(items[+j]);sold['i'+j]=1;save();draw0()}});
      const left=l.filter((_,j)=>!sold[j]);cardRow(veil.querySelector('.cards'),left,e=>{const j=l.indexOf(e),c=j===3?COIN.rare:COIN.card;if(R.coins<c){hint(t('Not enough coins.','Akçen yetmiyor.'),1.4);return}R.coins-=c;R.deck.push(e);sold[j]=1;SND.weigh(2);save();draw0()},e=>(l.indexOf(e)===3?COIN.rare:COIN.card)+' ₵')};draw0();return}
  if(p.k==='kuyu'){panel('<div class="card p"><h2>'+KINDS.kuyu+'</h2><p>'+t('A coin goes down. Something comes up.','Bir akçe iner. Bir şey çıkar.')+'</p><div class="row"><button class="btn go" data-k="y"'+(R.coins<1?' disabled':'')+'>'+t('Throw a coin','Akçe at')+'</button><button class="btn" data-k="no">'+t('Walk on','Yürü')+'</button></div></div>',{no:()=>{shut();done()},y:()=>{R.coins--;const q=Math.random();if(q<.3){R.coins+=4;save();note(KINDS.kuyu,t('Four coins come back up.','Dört akçe geri çıktı.'),done)}else if(q<.55&&R.wax<3){R.wax++;save();note(KINDS.kuyu,t('A candle stub. Your flame grows.','Bir mum dibi. Alevin büyüdü.'),done)}else if(q<.8){save();pickCard(true,done)}else if(R.items.length<3){R.items.push('muska');save();note(KINDS.kuyu,ITEM.muska[0],done)}else{save();note(KINDS.kuyu,t('Only an echo.','Yalnız bir yankı.'),done)}}});return}
  if(p.k==='bilmece'){const q=r0.of(RIDDLES),opts=r0.mix(q.a.map((a,j)=>({a,j})));panel('<div class="card p"><h2>'+KINDS.bilmece+'</h2><p><i>'+L(q.q)+'</i></p><div class="row">'+opts.map(o=>'<button class="btn" data-k="a" data-v="'+o.j+'">'+L(o.a)+'</button>').join('')+'</div></div>',{a:v=>{if(+v===0){R.coins+=3;save();SND.win();pickCard(Math.random()<.4,done)}else{SND.lose();note(KINDS.bilmece,t('No. The answer was: ','Değil. Cevap: ')+L(q.a[0]),done)}}});return}
  if(p.k==='fal'){const b=R.endless?null:BOSS[R.act*3+R.reg];const gift=r0.of(['coin','wax','item','buff']);let line='';if(gift==='coin'){R.coins+=3;line=t('Money comes: 3 coins.','Para var: 3 akçe.')}else if(gift==='wax'&&R.wax<3){R.wax++;line=t('A long light: one candle back.','Uzun bir ışık: bir mum geri geldi.')}else if(gift==='item'&&R.items.length<3){R.items.push('kum');line=ITEM.kum[0]}else{const c=R.deck[r0.i(R.deck.length)];c.h=(c.h||0)+1;line=nameOf(c)+t(' grows hardier: +1 life.',' dirençlendi: +1 can.')}save();note(KINDS.fal,(b?'<i>'+b.n+': '+b.rule+'</i><br><br>':'')+line,done);return}
  done()}
const RIDDLES=[
 {q:['The more you take from me, the bigger I grow.','Benden aldıkça büyürüm.'],a:[['A hole','Çukur'],['A debt','Borç'],['A shadow','Gölge']]},
 {q:['I have a neck and no head, and I keep what you pour.','Boynum var başım yok, ne koyarsan saklarım.'],a:[['A jug','Testi'],['A goose','Kaz'],['A road','Yol']]},
 {q:['I weep while I give you light, and each tear makes me shorter.','Işık verirken ağlarım, her damlada kısalırım.'],a:[['A candle','Mum'],['A cloud','Bulut'],['The moon','Ay']]},
 {q:['By day full, by night empty, I wait by the door.','Gündüz dolu, gece boş, kapıda beklerim.'],a:[['Shoes','Ayakkabı'],['A lantern','Fener'],['A well','Kuyu']]},
 {q:['Two sisters on one beam: when one rises the other must fall.','Bir kirişte iki kardeş: biri çıkınca öbürü iner.'],a:[['Scale pans','Terazi kefeleri'],['Eyelids','Göz kapakları'],['Bellows','Körük']]},
 {q:['Say my name and I am gone.','Adımı söylersen yok olurum.'],a:[['Silence','Sessizlik'],['A secret smile','Gülümseme'],['A dream','Rüya']]},
 {q:['I run all day and never leave my house.','Bütün gün koşarım, evimden çıkmam.'],a:[['A clock','Saat'],['A river','Irmak'],['A mouse','Fare']]},
 {q:['Born of wood, I die giving birth to fire.','Ağaçtan doğar, ateşi doğururken ölürüm.'],a:[['A match','Kibrit'],['A chair','Sandalye'],['A leaf','Yaprak']]},
 {q:['I have teeth and never eat.','Dişim var, hiç yemem.'],a:[['A comb','Tarak'],['A wolf','Kurt'],['A mill','Değirmen']]},
 {q:['What is yours, yet others use it more than you?','Senindir ama en çok başkaları kullanır.'],a:[['Your name','Adın'],['Your coat','Paltonun'],['Your chair','Sandalyen']]}];

// ---------------------------------------------------------------- away from the table: the room and its locks
function room(){const rm=M.room,r=Rng(M.seed+7),code=[2+r.i(7),1+r.i(8),1+r.i(8)],hour=1+r.i(11),order=r.mix([0,1,2,3]),SYM=['☾','✶','❦','⚷'];host.mood=0;
  const tally=[...Array(code[1])].map((_,i)=>'<path d="M'+(250+i*9+(i>3?8:0))+' 72 l'+(i%5===4?-36:2)+' '+(i%5===4?8:22)+'" stroke="#b8a888" stroke-width="2.4"/>').join('');
  const candles=[...Array(code[0])].map((_,i)=>'<rect x="'+(56+i*11)+'" y="'+(92-(i%3)*4)+'" width="5" height="'+(18+(i%3)*4)+'" fill="#d8c8a0"/><circle cx="'+(58.500+i*11)+'" cy="'+(89-(i%3)*4)+'" r="2.5" fill="#ffb040"/>').join('');
  const birds=[...Array(code[2])].map((_,i)=>'<path d="M'+(170+(i%4)*14)+' '+(58+(i/4|0)*14)+' q4 -6 7 0 q3 -6 7 0" fill="none" stroke="#1a1208" stroke-width="2"/>').join('');
  ui.innerHTML='<div style="display:flex;flex-direction:column;height:100%;justify-content:center"><div id="room"><svg viewBox="0 0 400 300">'+
  '<rect width="400" height="300" fill="#1c120a"/>'+[...Array(10)].map((_,i)=>'<rect x="'+i*40+'" width="38" height="220" fill="#'+['2a1b10','301f12','261a0f'][i%3]+'"/>').join('')+'<rect y="220" width="400" height="80" fill="#140c07"/>'+
  '<g data-h="paint"><rect x="42" y="52" width="100" height="70" fill="#3a2a1a" stroke="#8a6a3a" stroke-width="4"/>'+candles+'</g>'+
  '<g data-h="window"><rect x="160" y="40" width="70" height="60" fill="#2a3648" stroke="#6a5030" stroke-width="4"/><path d="M195 40v60M160 70h70" stroke="#6a5030" stroke-width="3"/>'+birds+'</g>'+
  '<g data-h="wall">'+'<rect x="244" y="64" width="90" height="40" fill="#0000"/>'+tally+'</g>'+
  '<g data-h="door"><rect x="344" y="70" width="48" height="152" fill="#22160c" stroke="#6a5030" stroke-width="3"/><text x="368" y="62" text-anchor="middle" font-size="13" fill="#c8a860">'+order.map(i=>SYM[i]).join(' ')+'</text><circle cx="353" cy="146" r="4" fill="#caa050"/></g>'+
  '<g data-h="safe"><rect x="40" y="160" width="80" height="70" rx="6" fill="#3a3c40" stroke="#888c94" stroke-width="3"/><circle cx="80" cy="195" r="18" fill="'+(rm.safe?'#101010':'#22242a')+'" stroke="#c0c4cc" stroke-width="3"/>'+(rm.safe?'':'<path d="M80 195v-14" stroke="#e8e8f0" stroke-width="3"/>')+'</g>'+
  '<g data-h="clock"><rect x="142" y="120" width="44" height="110" fill="#4a2c16" stroke="#8a6a3a" stroke-width="3"/><circle cx="164" cy="143" r="17" fill="#e8d8b0"/><path d="M164 143l'+(rm.clock?Math.sin(hour/12*TAU)*9+' '+-Math.cos(hour/12*TAU)*9:'6 -7')+'M164 143v-13" stroke="#20140a" stroke-width="2.5"/><circle cx="164" cy="196" r="6" fill="#caa050"/></g>'+
  '<g data-h="cup"><rect x="212" y="138" width="100" height="92" fill="#3c2412" stroke="#8a6a3a" stroke-width="3"/><path d="M262 138v92" stroke="#8a6a3a" stroke-width="2"/>'+(rm.cup?'<rect x="216" y="142" width="42" height="84" fill="#0c0804"/>':'')+'<circle cx="254" cy="184" r="3" fill="#caa050"/><circle cx="270" cy="184" r="3" fill="#caa050"/></g>'+
  '<g data-h="table"><ellipse cx="300" cy="268" rx="70" ry="18" fill="#4a3018"/><rect x="294" y="236" width="8" height="24" fill="#d8c8a0"/><ellipse cx="298" cy="231" rx="4" ry="7" fill="#ffb040"/></g>'+
  '<radialGradient id="gl"><stop offset="0" stop-color="#ff9030" stop-opacity=".25"/><stop offset="1" stop-color="#ff9030" stop-opacity="0"/></radialGradient><circle cx="298" cy="236" r="150" fill="url(#gl)" pointer-events="none"/></svg></div><div class="row"><button class="btn go" data-a="sit">'+t('Sit down again','Masaya dön')+'</button></div></div>';
  ui.querySelector('[data-a="sit"]').onclick=()=>backToWalk();
  ui.querySelector('svg').onclick=e=>{const g=e.target.closest('[data-h]');if(!g)return;wake();const h=g.dataset.h;SND.tap();
    if(h==='paint')hint(t('A painting of candles. Someone counted them carefully.','Mumlu bir tablo. Biri dikkatle saymış.'),2.6);
    if(h==='window')hint(t('Birds, all flying the same way.','Kuşlar, hepsi aynı yöne uçuyor.'),2.4);
    if(h==='wall')hint(t('Scratches. A tally of nights.','Çentikler. Gecelerin hesabı.'),2.4);
    if(h==='table')backToWalk();
    if(h==='door')hint(t('Locked from outside. Signs are carved above it.','Dışarıdan kilitli. Üstüne işaretler kazınmış.'),2.8);
    if(h==='safe'){if(rm.safe)return hint(t('Empty.','Boş.'));const d=[0,0,0];const dr=()=>panel('<div class="card p"><h2>'+t('The safe','Kasa')+'</h2><p>'+t('Candles, nights, birds.','Mum, gece, kuş.')+'</p><div class="dial">'+d.map((v,i)=>'<button data-k="d" data-v="'+i+'">'+v+'</button>').join('')+'</div><div class="row"><button class="btn go" data-k="o">'+t('Open','Aç')+'</button><button class="btn" data-k="x">'+t('Leave','Bırak')+'</button></div></div>',{d:i=>{d[+i]=(d[+i]+1)%10;dr()},x:shut,o:()=>{if(d.every((v,i)=>v===code[i])){rm.safe=1;M.friends.push('saksagan');M.run.deck.push({id:'saksagan'});save();SND.latch();talk([['s','Air! Do you know how long I was folded in there? I am yours now. I notice things.','Hava! Orada ne kadar katlı kaldım biliyor musun? Artık seninim. Gözümden bir şey kaçmaz.']],room)}else{SND.die();hint(t('It does not give.','Açılmadı.'))}}});dr()}
    if(h==='clock'){if(rm.clock)return hint(t('It ticks now.','Artık işliyor.'));let v=12;const dr=()=>panel('<div class="card p"><h2>'+t('The clock','Saat')+'</h2><p>'+t('It stopped. When?','Durmuş. Kaçta?')+'</p><div class="dial"><button data-k="m">−</button><button>'+v+'</button><button data-k="p">+</button></div><p><small>'+(rm.safe?t('The Magpie: "His pocket watch in the safe said '+hour+'."','Saksağan: "Kasadaki köstekli saati '+hour+'\'i gösteriyordu."'):t('Something in this room knows the hour.','Bu odada saati bilen biri var.'))+'</small></p><div class="row"><button class="btn go" data-k="o">'+t('Set','Kur')+'</button><button class="btn" data-k="x">'+t('Leave','Bırak')+'</button></div></div>',{m:()=>{v=(v+10)%12+1;dr()},p:()=>{v=v%12+1;dr()},x:shut,o:()=>{if(v===hour&&rm.safe){rm.clock=1;save();SND.bell();shut();if(M.run.items.length>=3)M.run.items.pop();M.run.items.push('muska');M.run.coins+=5;save();hint(t('A drawer slides out: a paper charm and 5 coins.','Bir çekmece açıldı: bir muska ve 5 akçe.'),3.4);room()}else{SND.die();hint(t('The hands fall back.','Akrep geri düştü.'))}}});dr()}
    if(h==='cup'){if(rm.cup)return hint(t('Only dust now.','Artık yalnız toz.'));const got=[];const dr=()=>panel('<div class="card p"><h2>'+t('The cupboard','Dolap')+'</h2><div class="dial">'+[0,1,2,3].map(i=>'<button data-k="s" data-v="'+i+'"'+(got.includes(i)?' disabled style="opacity:.3"':'')+'>'+SYM[i]+'</button>').join('')+'</div><div class="row"><button class="btn" data-k="x">'+t('Leave','Bırak')+'</button></div></div>',{x:shut,s:i=>{got.push(+i);if(got.some((v,j)=>v!==order[j])){SND.die();got.length=0}else SND.latch();if(got.length===4){rm.cup=1;M.friends.push('kaplumbaga');M.run.deck.push({id:'kaplumbaga'});save();talk([['p','Slowly... there. I hold the first blow for anyone. Take me along.','Ağır ağır... işte. İlk vuruşu herkesin yerine ben yerim. Beni de al.']],room)}else dr()}});dr()}}}

// ---------------------------------------------------------------- title and pause
function title(){G=null;shut();host.mode='wax';host.mask=null;host.mood=0;ui.innerHTML='';
  const main=()=>panel('<div class="card p"><h1>'+t('A Share of the Candle','Mum Payı')+'</h1><p><i>'+t('Sit. The wick is lit.','Otur. Fitil yandı.')+'</i></p><div class="row">'+(M.run?'<button class="btn go" data-k="go">'+t('Continue','Devam')+'<small>'+(M.run.endless?t('endless path','sonsuz yol'):t('night ','gece ')+(M.run.act+1)+' · '+t('path ','yol ')+(M.run.reg+1))+'</small></button>':'')+'<button class="btn'+(M.run?'':' go')+'" data-k="new">'+t('New game','Yeni oyun')+'</button>'+(M.end?'<button class="btn" data-k="endless">'+t('Endless path','Sonsuz yol')+'</button>':'')+'</div><div class="row"><button class="btn" data-k="snd">'+(M.sound?t('Sound on','Ses açık'):t('Sound off','Ses kapalı'))+'</button></div></div>',{
    go:()=>{shut();backToWalk()},new:()=>{const start=a=>{M.run=newRun(a,M.seed=Date.now()%100000,M);M.room={};save();shut();talk(a===0?STORY.begin:a===1?STORY.act1:STORY.act2,backToWalk)};if(!M.act)return start(0);panel('<div class="card p"><h2>'+t('Which night?','Hangi gece?')+'</h2><div class="row">'+[t('First: wax','İlk: balmumu'),t('Second: the screen','İkinci: ekran'),t('Third: the press','Üçüncü: matbaa')].slice(0,M.act+1).map((n,i)=>'<button class="btn" data-k="a" data-v="'+i+'">'+n+'</button>').join('')+'<button class="btn" data-k="b">'+t('Back','Geri')+'</button></div></div>',{a:v=>start(+v),b:main})},
    endless:()=>{M.run=newRun(Math.random()*3|0,Date.now()%100000,M,1);save();shut();backToWalk()},snd:()=>{M.sound=M.sound?0:1;save();main()}});main()}
function menu(){if(!veil.hidden&&veil.dataset.m){shut();delete veil.dataset.m;return}const back=!veil.hidden;if(back)return;
  panel('<div class="card p"><h2>'+t('Paused','Duraklatıldı')+'</h2><div class="row"><button class="btn go" data-k="on">'+t('Go on','Devam')+'</button><button class="btn" data-k="ti">'+t('Menu','Menü')+'</button><button class="btn" data-k="snd">'+(M.sound?t('Sound on','Ses açık'):t('Sound off','Ses kapalı'))+'</button></div></div>',{on:shut,ti:title,snd:()=>{M.sound=M.sound?0:1;save();shut();menu()}})}
const esc=()=>{if(!veil.hidden&&veil.querySelector('[data-k="on"]'))shut();else if(ui.querySelector('[data-a="menu"]'))menu()};
addEventListener('keydown',e=>{if(e.code==='Escape')esc()});
let idle=0;setInterval(()=>{if(G&&!G.busy&&!document.hidden&&veil.hidden&&++idle>=4){idle=0;quip('idle')}},12000);addEventListener('pointerdown',()=>idle=0);
addEventListener('pointermove',e=>host.look=clamp((e.clientX/innerWidth-.5)*2,-1,1));
sizeBg();sizeCards();requestAnimationFrame(drawBg);title();
