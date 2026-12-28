'use strict';
/* The house: the table in front, the walk between games, what is kept. The rules live in duel.js and run.js; here they are shown. */
const $=i=>document.getElementById(i),ui=$('ui'),veil=$('veil'),KEY='mumpayi';
const el=(tag,cls,html)=>{const e=document.createElement(tag);if(cls)e.className=cls;if(html!==undefined)e.innerHTML=html;return e};
const ico=(k,s=20)=>markSvg(k,s);

// ---------------------------------------------------------------- kept
let M={act:0,friends:[],mine:[],wins:0,deaths:0,room:{},seed:Date.now()%100000,met:{},end:0,sound:1,fast:0,d3:1,v:3,run:null,dayrun:null,rushrun:null,kurarun:null,secmerun:null,kisarun:null,slot:'run',clue:{},ask:{},ends:{},brew:{},best:{},drunk:0,neck:0,tale:null,beat:{},cards:{},joins:{},seen:{},pages:[],badge:{},puz:{},heat:0,vows:0,top:0,venus:0,rush:0,fame:0,far:0,sewn:0,day:{},rseed:null};
/** The save carries the number of the shape it has. What cannot be read, or comes from another shape, is laid aside whole before anything is written over it. */
const SHAPE=3;let keeps=true;
(()=>{let raw=null;try{raw=localStorage.getItem(KEY)}catch(e){keeps=false;return}
  const aside=tag=>{try{if(!localStorage.getItem(KEY+'.'+tag))localStorage.setItem(KEY+'.'+tag,raw);return localStorage.getItem(KEY+'.'+tag)===raw}catch(e){return false}};
  if(!raw)return;let old=null;try{old=JSON.parse(raw)}catch(e){}
  if(!old||typeof old!=='object'||Array.isArray(old)){keeps=aside('unread-'+Math.abs(hash(raw)));return}
  if(old.v!==SHAPE){const ok=aside('v'+(old.v||1)+(old.v>SHAPE?'-newer':''));if(old.v>SHAPE&&!ok)keeps=false}
  for(const k in old)if(old[k]!==undefined&&(old[k]!==null||M[k]===null))M[k]=old[k];
  if(old.act!==undefined&&!old.beat){BOSS.forEach((b,i)=>{if(i<M.act*3||M.end)M.beat[b.id]=1});M.friends=[...new Set(M.friends)]}
  if(M.end&&!old.ends)M.ends={son:1};M.v=SHAPE})();
if(M.rseed===null)M.rseed=M.seed;
for(const s of['run','dayrun','rushrun','kurarun','secmerun','kisarun']){try{mend(M[s])}catch(e){try{localStorage.setItem(KEY+'.'+s,JSON.stringify(M[s]))}catch(x){}M[s]=null}}
const save=()=>{if(!keeps)return;try{localStorage.setItem(KEY,JSON.stringify(M))}catch(e){}};
addEventListener('pagehide',()=>save());
/** The walk one is on: the story and the endless path share a place, the day's table and the long evening have their own. */
const RUN=()=>M[M.slot]||null,setRun=R=>{M[M.slot]=R};
function badges(){for(const b of BADGE)if(!M.badge[b[0]]){let ok=false;try{ok=b[3](M)}catch(e){}if(ok){M.badge[b[0]]=1;save();toast('star',b[1])}}}
function addPage(){const left=PAGES.map((_,i)=>i).filter(i=>!M.pages.includes(i));if(!left.length)return -1;M.pages.push(left[0]);save();return left[0]}
const befriend=id=>{if(!M.friends.includes(id))M.friends.push(id);const R=M.run;if(R&&!R.deck.some(e=>e.id===id))R.deck.push({id})};

// ---------------------------------------------------------------- sound
let AC=null,NB=null;
const wake=()=>{try{AC=AC||new(window.AudioContext||window.webkitAudioContext)();if(AC.state==='suspended')AC.resume();drone()}catch(e){}};
function tone(f,l,ty='triangle',v=.1,to=0,w=0){if(!AC||!M.sound)return;const o=AC.createOscillator(),g=AC.createGain(),n=AC.currentTime+w;o.type=ty;o.frequency.setValueAtTime(f,n);if(to)o.frequency.exponentialRampToValueAtTime(to,n+l);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0006,n+l);o.connect(g).connect(AC.destination);o.start(n);o.stop(n+l+.02)}
function hiss(l,f,v=.2,to=0,ty='lowpass',w=0){if(!AC||!M.sound)return;if(!NB){NB=AC.createBuffer(1,AC.sampleRate*2,AC.sampleRate);const d=NB.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1}const s=AC.createBufferSource(),q=AC.createBiquadFilter(),g=AC.createGain(),n=AC.currentTime+w;s.buffer=NB;s.loop=true;q.type=ty;q.frequency.setValueAtTime(f,n);if(to)q.frequency.exponentialRampToValueAtTime(to,n+l);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0006,n+l);s.connect(q).connect(g).connect(AC.destination);s.start(n,Math.random());s.stop(n+l)}
/** A plucked string: the lute on the wall plays by itself now and then. */
const HICAZ=[0,1,4,5,7,8,10,12],pluck=(i,w=0,v=.05)=>{const f=146.8*Math.pow(2,HICAZ[((i%8)+8)%8]/12+Math.floor(i/8));tone(f,1.5,'triangle',v,0,w);tone(f*2.003,.7,'sawtooth',v*.16,0,w);tone(f*3,.3,'sine',v*.3,0,w)};
let droned=0,phraseAt=6;function drone(){if(droned||!AC)return;droned=1;setInterval(()=>{if(!M.sound||document.hidden)return;if(--phraseAt<=0){phraseAt=5+Math.random()*7|0;let n=4+Math.random()*3|0,w=0;const k=4+Math.random()*5|0;for(let i=0;i<k;i++){pluck(n,w,.028);w+=[.3,.3,.6,.45][Math.random()*4|0];n=clamp(n+[-2,-1,-1,1,1,2][Math.random()*6|0],0,10)}pluck(0,w,.03)}else if(Math.random()<.4)hiss(2,420,.02,160);if(Math.random()<.25)hiss(.05,2400,.03,900,'bandpass')},2400)}
const SND={tap:()=>tone(330,.05,'triangle',.07),card:()=>hiss(.09,2600,.14,500,'bandpass'),land:()=>{tone(110,.12,'sine',.2,60);hiss(.08,900,.14)},hit:()=>{hiss(.14,1800,.22,200);tone(90,.14,'sine',.2,50)},die:()=>{hiss(.4,1200,.16,100);tone(200,.35,'sawtooth',.05,60)},weigh:n=>{tone(880+n*40,.25,'sine',.07);tone(1320+n*40,.3,'sine',.04,0,.03)},bell:()=>{tone(660,1.1,'sine',.12);tone(1320,.7,'sine',.05);tone(1785,.5,'sine',.03)},melt:()=>{hiss(.5,500,.14,3000);tone(300,.4,'sine',.05,120)},win:()=>[3,4,6,7,8].forEach((n,i)=>pluck(n,i*.14,.09)),lose:()=>[7,5,4,1,0].forEach((n,i)=>pluck(n,i*.28,.09)),latch:()=>{tone(150,.08,'square',.12);tone(90,.16,'square',.09,0,.09)},speak:()=>{for(let i=0;i<5;i++)tone(120+Math.random()*60,.07,'sawtooth',.022,0,i*.08)},flame:()=>{hiss(.25,900,.1,2600);tone(520,.25,'sine',.04,760)},knife:()=>{hiss(.16,3400,.12,900,'highpass')},coin:()=>{tone(1480,.12,'sine',.08);tone(2210,.2,'sine',.05,0,.06)}};

// ---------------------------------------------------------------- words
let sayT=0;function hint(s,n=2.6){const e=$('say');e.innerHTML=coins(s);e.style.opacity=1;clearTimeout(sayT);sayT=setTimeout(()=>e.style.opacity=0,n*1000)}
const speak=(who,line,n)=>{SND.speak();if(d3()&&(who===HOST||G&&G.D.boss&&who===G.D.boss.n))DEN.talk=performance.now()+Math.min(3200,500+line.length*38);hint((who?'<b>'+who+'</b> ':'')+line,n||3.4)};
let toasts=0;function toast(k,s){const e=el('div','toast chip',ico(k,22)+'<span>'+s+'</span>');e.style.bottom=(14+toasts*52)+'px';toasts++;document.body.append(e);SND.coin();setTimeout(()=>{e.remove();toasts--},3200)}
/** Coins are drawn, never typed. */
const coins=s=>s.replace(/\(?(\d+) ₵( [^)<]*)?\)?/g,(_,n,w)=>'<i class="cost">'+n+ico('coin',15)+(w&&w.trim()?w:'')+'</i>').replace(/ ?₵/g,' '+ico('coin',15));
function panel(h,on={},cls=''){$('say').style.opacity=0;veil.className=cls;veil.innerHTML=coins(h);veil.hidden=false;for(const e of veil.querySelectorAll('[data-k]'))e.onclick=ev=>{ev.stopPropagation();wake();SND.tap();on[e.dataset.k]&&on[e.dataset.k](e.dataset.v,e)}}
const sheet=(title,body,buttons='',cls='')=>'<div class="card p '+cls+'">'+(title?'<h2>'+cutWords(title,20)+'</h2>':'')+body+(buttons?'<div class="row">'+buttons+'</div>':'')+'</div>';
const btn=(k,label,go,extra='')=>'<button class="btn'+(go?' go':'')+'" data-k="'+k+'" '+extra+'>'+label+'</button>';
const shut=()=>{$('say').style.opacity=0;veil.hidden=true;veil.innerHTML='';$('info').hidden=true};
const HOST=t('The Host','Ev sahibi'),FACE={k:['kirpi',CARD.kirpi[0]],s:['saksagan',CARD.saksagan[0]],p:['kaplumbaga',CARD.kaplumbaga[0]],g:['akguve',CARD.akguve[0]]},whoIs={kirpi:'k',saksagan:'s',kaplumbaga:'p',akguve:'g'};
const picture=(id,s=120)=>{const c=cv(232),g=c.getContext('2d');g.drawImage(paper('wax',1),0,0,232,232);g.globalCompositeOperation='multiply';g.drawImage(art(id),0,0);c.className='pic';c.style.width=s+'px';return c};
function talk(lines,then){let i=0;const show=()=>{if(i>=lines.length){shut();then&&then();return}const[w,en,tr]=lines[i];if(w==='h'){SND.speak();if(d3())DEN.talk=performance.now()+Math.min(4200,500+(TR?tr:en).length*42)}else if(w)pluck(9+i%4,0,.06);
    panel('<div id="talk" class="p"><div class="who"></div><div class="what"><b>'+whoName(w)+'</b><p>'+(TR?tr:en)+'</p><div class="row right">'+btn('skip',t('Skip','Geç'))+btn('n','<span aria-label="'+t('Next','İleri')+'">'+ico('right',18)+'</span>',1)+'</div></div></div>',{n:()=>{i++;show()},skip:()=>{i=lines.length;show()}},'low');
    if(w==='h'&&d3())veil.querySelector('.who').remove();else if(w==='h'){const c=cv(220);drawHost(c,{mode:SC.mode,mask:null,mood:0,look:.4,shut:0});c.className='pic';veil.querySelector('.who').append(c)}else if(w)veil.querySelector('.who').append(picture(FACE[w][0]));else veil.querySelector('.who').remove()};show()}
const whoName=w=>w==='h'?(M.end?'Ziya':HOST):w?FACE[w][1]:'';
const quip=k=>speak(HOST,QUIPS[k][Math.random()*QUIPS[k].length|0]);

// ---------------------------------------------------------------- cards as pictures
const faces=new Map();
function faceFor(e,v,mode){const k=mode+JSON.stringify([e.id,e.sw,e.n,e.r,e.dr&&e.dr.length,v.p,v.h,v.s,v.cost,v.black,v.hurt,v.sh,v.pale]);let c=faces.get(k);if(!c){c=face(e,v,mode);if(faces.size>220)faces.clear();faces.set(k,c)}const o=cv(FW,FH);o.getContext('2d').drawImage(c,0,0);o.className='cd';return o}
const viewOf=(e,mode,cost=true)=>{const f=facts(e);return{p:f.p,h:f.h,s:f.s,pale:e.pale,cost:cost?price(e,mode):{}}};
const thumb=(e,mode='wax')=>faceFor(e,viewOf(e,mode),mode);
const backs={};const backFor=mode=>{const c=backs[mode]||(backs[mode]=backOf(mode)),o=cv(FW,FH);o.getContext('2d').drawImage(c,0,0);o.className='cd';return o};
const tokens={};const tokenFor=(k,mode)=>{const q=k+mode,c=tokens[q]||(tokens[q]=token(k,mode)),o=cv(128);o.getContext('2d').drawImage(c,0,0);return o};
function info(e,card){const f=card?{p:card.p,h:card.h,s:card.s}:facts(e),b=$('info');b.innerHTML='<h3>'+cut(nameOf(e),15)+'<span>'+f.p+' / '+f.h+'</span></h3>'+f.s.map(s=>'<p>'+ico(s,18)+'<span><b>'+SEAL[s][1]+'</b> '+SEAL[s][2]+'</span></p>').join('')+joinsOf(f.s).map(j=>'<p>'+ico('star',18)+'<span><b>'+j[2]+'</b> '+j[3]+'</span></p>').join('')+(f.s.length?'':'<p>'+t('No seals.','Mührü yok.')+'</p>')+(e.go?'<p>'+ico('han',18)+'<span>'+t('Stays for ','Kalacağı oyun: ')+e.go+t(' more games.','.')+'</span></p>':'');b.hidden=false}
$('info').onclick=()=>$('info').hidden=true;

// ---------------------------------------------------------------- one game at the table
let G=null; // {D, node, sel, melts, item, busy, v, z riddle number}
const isLand=()=>innerWidth>innerHeight;
function sizeCards(){const W=innerWidth,H=innerHeight,land=isLand(),r=document.documentElement.style;let cw,hw;
  if(land){cw=Math.min((W*.56-44)/4,(H-96)/3.42,150);hw=Math.min(W*.4/4.3,(H*.42)/1.4,cw*1.06)}
  else{const host=H<660?H*.09:clamp(H*.17,84,190);hw=Math.min(W/4.7,H*.132,120);cw=Math.min((W-34)/4,(H-host-44-hw*1.4-118-62)/3.32,150)}
  r.setProperty('--cw',Math.floor(cw)+'px');r.setProperty('--gap',land?'5px':'6px');r.setProperty('--hw',Math.floor(hw)+'px')}
addEventListener('resize',()=>{refit();sizeCards();if(G&&!G.busy)render();else if($('walk')&&veil.hidden&&wide!==isLand())backToWalk()});
function viewState(){const D=G.D,rows={};for(const w of['me','foe','q'])rows[w]=D[w].map((c,i)=>c&&{...snap(c),p:w==='q'?c.p:power(D,w,i),fz:c.fz});return{rows,hand:D.hand.map(c=>({...snap(c),black:c.black,free:c.free})),scale:D.scale,lit:D.lit,wick:D.wick}}
function startDuel(node,row){const R=RUN();if(!M.met.les&&M.wins+M.deaths<3){lesson(()=>startDuel(node,row));return}if(R.duel&&R.duel.r===row&&R.duel.D&&!R.duel.D.over){G={D:R.duel.D,node,row,sel:null,melts:[],item:null,busy:false,v:null,said:{}};G.D.ev=[]}
  else{const o=duelFor(R,node,row);const D=newDuel({...o,deck:R.deck,seed:Rng(node.s+R.n*977+M.deaths*31)()*1e9|0,items:R.items});G={D,node,row,sel:null,melts:[],item:null,busy:false,v:null,said:{}};D.ev=[];keepDuel()}
  sitDown()}
function sitDown(){const D=G.D;Object.assign(SC,{mode:D.mode,mask:D.boss?D.boss.mask:null,mood:0});look('table');{const r=!D.boss&&!D.quiz&&G.node&&rivalAt(G.node);SC.sit=r?r.id:null}if(DEN)DEN.lookUp=false;G.v=viewState();render();
  if(D.quiz||G.les)return;if(D.boss&&D.turn<2)speak(D.boss.n,D.boss.rule,6);else if(D.air&&D.turn<2)hint('<b>'+AIR[D.air][0]+'</b> '+AIR[D.air][1],4.4);}
/** The game under way is kept, so that a closed phone does not lose it. */
function keepDuel(){if(!G||G.D.quiz||G.les)return;const R=RUN();if(R){const D=G.D;R.duel={r:G.row,D:{...D,ev:[]}};save()}}
const resName=m=>m==='wax'?t('Ash','Kül'):m==='volt'?t('Power','Akım'):t('Ink','Mürekkep');
function render(){if(!G)return;if(G.les)setTimeout(lesTick,0);const D=G.D,v=G.v,R=RUN(),m=D.mode;sizeCards();SC.tall=D.wick/D.tall;SC.dark=D.wick<=0;SC.mode=m;
  const deep=d3();ui.innerHTML=(deep?'<div id="pit"></div>':'')+'<div id="table" class="'+m+'"><div id="hud"><button class="sq" data-a="menu">'+ico('menu')+'</button><span class="ttl">'+cut(D.quiz?t('Riddle ','Bilmece ')+(G.z+1):G.les?t('First table','İlk masa'):D.boss?D.boss.n:t('Night ','Gece ')+(R.act+1),14)+'</span>'+(D.air?'<button class="chip" data-a="air">'+ico(D.air,18)+'<span>'+AIR[D.air][0]+'</span></button>':'')+(D.boss?'<button class="chip" data-a="rule">'+ico('boss',18)+(D.cry?'<b>'+D.cry+'</b>':'')+'</button>':'')+(D.quiz||G.les?'':'<span class="lights">'+ico('flame',18).repeat(Math.max(0,R.wax))+'</span>')+'<button class="sq" data-a="help">'+ico('help')+'</button></div>'+
    '<div id="mid"><div id="board"><div id="ray"></div><div class="lanes" id="q"></div><div class="lanes" id="foe"></div><div id="beam"></div><div class="lanes" id="me"></div><div class="lanes" id="sock"></div></div></div><div id="low"><div id="shelf"></div><div id="bar"></div><div id="hand"></div></div></div>';
  for(const w of['q','foe','me']){const box=$(w);for(let i=0;i<4;i++){const d=el('div','slot');d.dataset.w=w;d.dataset.i=i;box.append(d);fillSlot(d,w,i)}}
  for(let i=0;i<4;i++){const b=el('button','sk'+(v.lit===i&&v.wick>0?' on':'')+(D.moved||v.wick<=0?' off':''),ico('flame',18));b.dataset.lit=i;$('sock').append(b)}
  $('ray').style.setProperty('--at',v.lit);$('ray').hidden=v.wick<=0;$('ray').classList.toggle('all',D.me.some(c=>has(c,'gunes')&&has(c,'isik')));
  drawBeam(true);
  // the hand
  const h=$('hand');for(const c of v.hand){const b=el('button');b.dataset.u=c.u;const real=D.hand.find(q=>q.u===c.u),cost=real?costOf(D,real):price(c.e,m);if(!deep)b.append(faceFor(c.e,{p:c.p,h:c.h,s:c.s,cost,black:c.black,pale:c.e.pale},m));b.className=(G.sel===c.u?'on ':'')+(real&&canPlay(D,real)?'':'no');h.append(b)}h.classList.toggle('still',h.scrollWidth<=h.clientWidth+2);
  // things and charms
  const s=$('shelf');D.items.forEach((k,i)=>{const b=el('button','tok'+(G.item===i?' on':''));b.dataset.it=i;if(!deep)b.append(tokenFor(k,m));s.append(b)});(D.v||[]).forEach((k,i)=>{const b=el('button','tok vil'+(G.item==='v'+i?' on':''));b.dataset.vl=i;if(!deep)b.append(vialFor(k,m));s.append(b)});const own=D.c.filter(k=>k[0]!=='~');for(const k of own){const b=el('button','chm',ico(k,18));b.dataset.ch=k;s.append(b)}s.classList.toggle('many',D.items.length+(D.v||[]).length+own.length>8)
  // the bar: piles, what one can spend, the candle, the bell
  const bar=$('bar'),pile=(a,n,c)=>{const b=el('button','pile'+(!G.busy&&!D.drew&&n?' go':''));b.dataset.a=a;if(!deep)b.append(c());b.append(el('i','',n));b.disabled=D.drew||!n;return b};
  if(!D.quiz)bar.append(pile('deck',D.deck.length,()=>backFor(m)),pile('side',D.side,()=>thumb(sideCard(D),m)));
  bar.append(el('div','res','<span>'+ico(m==='wax'?'kulc':m,20)+'<b>'+(m==='wax'?D.ash:D.res)+'</b>'+(m==='volt'?'<small>/'+D.max+'</small>':'')+'</span>'+(m==='wax'&&D.wax?'<span>'+ico('mum',20)+'<b>'+D.wax+'</b></span>':'')+'<small>'+resName(m)+'</small>'));
  const cd=el('button','cndl','<span class="wk"><i style="height:'+Math.round(v.wick/D.tall*100)+'%"></i></span><span><b>'+v.wick+'</b><small>'+t('Shave','Pay kes')+'</small></span>');cd.dataset.a='shave';cd.disabled=!canShave(D)||G.busy;bar.append(cd);
  const bell=el('button','bell',ico('bell',34));bell.dataset.a='bell';bell.disabled=G.busy;if(!G.busy&&!mustDraw(D)&&!D.hand.some(c=>canPlay(D,c)))bell.classList.add('go');bar.append(bell);if(deep)openPit()}
function fillSlot(d,w,i){const D=G.D,c=G.v.rows[w][i];d.innerHTML='';d.className='slot';
  if(c&&!d3())d.append(w==='q'&&D.air==='sis'?backFor(D.mode):faceFor(c.e,{p:c.p,h:c.h,s:c.s,cost:{},hurt:w!=='q'&&c.h<c.m,sh:c.sh,pale:c.e.pale},D.mode));
  if(c&&c.fz)d.classList.add('cold');
  if(D.boss){if(D.dark===i&&w!=='q')d.classList.add('dark');if(w==='me'){if(D.lock===i)d.classList.add('lock');if(D.aim===i)d.classList.add('aim');if(D.wet===i)d.classList.add('wet');if(D.snow===i)d.classList.add('snow');if(D.mark&&c&&c.u===D.mark)d.classList.add('aim')}}
  if(w==='me'&&!G.busy){if(G.melts.includes(i))d.classList.add('melt');const sel=G.sel&&D.hand.find(q=>q.u===G.sel);if(sel&&lanesFor(sel).includes(i))d.classList.add('can');else if(sel&&needMelt(sel)&&meltable(D.me[i]))d.classList.add('may');if(aimOf(G.item)===2&&c)d.classList.add('can')}
  if(w==='foe'&&aimOf(G.item)===1&&c&&!G.busy)d.classList.add('can')}
/** What the picked thing is meant for: 1 a card of his, 2 one of mine, 0 the whole table. */
const aimOf=q=>q===null||q===undefined?null:typeof q==='string'?VIAL[G.D.v[+q.slice(1)]][2]:AIMED[G.D.items[q]]||0;
function needMelt(c){const D=G.D,k=costOf(D,c);if(D.mode!=='wax'||!k.w)return 0;return Math.max(0,k.w-D.wax-G.melts.reduce((a,i)=>a+(D.me[i]?waxOf(D.me[i]):0),0))}
/** Lanes the chosen card may go to right now. */
function lanesFor(c){const D=G.D;if(!canPlay(D,c))return[];const out=[];for(let i=0;i<4;i++){if(i===D.lock)continue;const occ=D.me[i];if(D.mode==='volt'){out.push(i);continue}if(!occ){if(!needMelt(c))out.push(i)}else if(D.mode==='wax'&&G.melts.includes(i)&&!has(occ,'dokuz')&&!needMelt(c))out.push(i)}return out}
/** The steelyard: an iron beam with a sliding brass bob, and faint bobs where it would stand after my blows and after his. */
function drawBeam(fresh){const b=$('beam');if(!b)return;const D=G.D,g=D.goal,v=clamp(G.v.scale,-g,g),X=n=>200+n*(184/g);
  if(fresh||!b.firstChild){let s='<svg viewBox="0 0 400 44"><path d="M8 20H392" stroke="var(--pap)" stroke-width="11"/><path d="M11 20H389" stroke="var(--ink)" stroke-width="7"/><path class="lead" d="" stroke-width="7" stroke-linecap="round"/>';for(let i=-g;i<=g;i++)s+='<path d="M'+X(i)+' '+(i%g?15:9)+'V'+(i%g?25:31)+'" stroke="'+(i===g?'var(--lit)':i===-g?'var(--hot)':'var(--pap)')+'" stroke-width="'+(i%g?1.4:5)+'"/>';
    s+='<path d="M200 2V16" stroke="var(--pap)" stroke-width="4"/><circle cx="200" cy="4" r="4" fill="none" stroke="var(--pap)" stroke-width="2.4"/><g class="gh a"><path d="M0 26l8 5v9h-16v-9z"/></g><g class="gh b"><path d="M0 26l8 5v9h-16v-9z"/></g><g class="bob"><path d="M0 12V27" stroke="var(--pap)" stroke-width="5"/><path d="M-7 25H7L13 43H-13Z" fill="var(--pap)"/><text y="40" text-anchor="middle" font-size="13" font-weight="700" fill="var(--ink)"></text></g></svg>';b.innerHTML=s}
  const q=c=>b.querySelector(c);q('.bob').style.transform='translateX('+X(v)+'px)';q('.bob text').textContent=Math.abs(G.v.scale);const L=q('.lead');L.setAttribute('d',v?'M200 20H'+X(v):'');L.setAttribute('stroke',v>0?'var(--lit)':'var(--hot)');
  const f=!G.busy&&!D.over&&foresee(D);for(const[k,c]of[['a','.a'],['b','.b']]){const e=q(c);e.style.display=f&&f[k]!==G.v.scale&&!(k==='b'&&(D.air==='sis'||D.quiz||f.a>=g))?'':'none';if(f)e.style.transform='translateX('+X(clamp(f[k],-g,g))+'px)'}G.f=f}
const sleep=ms=>new Promise(r=>setTimeout(r,ms*(M.fast?.4:1)));
const slotEl=(w,i)=>document.querySelector('.slot[data-w="'+w+'"][data-i="'+i+'"]');
function where(u){for(const w of['me','foe','q']){const i=G.v.rows[w].findIndex(c=>c&&c.u===u);if(i>=0)return[w,i]}return null}
function pop(at,s,cls){if(!at)return;const r=at3(at)||at.getBoundingClientRect(),e=el('div','pop '+(cls||''),s);e.style.left=r.left+r.width/2+'px';e.style.top=r.top+r.height*.4+'px';document.body.append(e);setTimeout(()=>e.remove(),900)}
/** Shows what the rules did, in order, on the picture of the table. */
async function show(){const g=G,D=g.D,ev=D.ev.splice(0),den=d3()?DEN:null,fx=(k,w,i,d,o)=>den&&den.hit({k,w,i,d:d*(M.fast?.55:1),...o});const redraw=(w,i)=>{const d=slotEl(w,i);if(d)fillSlot(d,w,i)};
  for(const e of ev){if(G!==g)return;const R=g.v.rows;
    if(den){den.stir=performance.now()+700;if(e.k==='queue')den.reach('foe',e.l,-2.32);else if(e.k==='land'&&e.who==='foe'&&!R.q[e.l])den.reach('foe',e.l);else if(e.k==='foe'){den.rise=performance.now()+1100;fx('nod',0,0,700)}else if(e.k==='strike')fx('strike',e.who,e.i,430,{j:e.j});else if(e.k==='hurt'||e.k==='burn'||e.k==='shot')fx('hurt',e.who||'me',e.l,420);else if(e.k==='melt')fx('glow','me',e.l,420);else if(['stat','heal','grow'].includes(e.k)){const p=where(e.c.u);if(p)fx('glow',p[0],p[1],500)}}
    switch(e.k){
    case'land':{R[e.who][e.l]={...e.c};if(e.who==='foe'&&R.q[e.l]&&R.q[e.l].u===e.c.u){R.q[e.l]=null;redraw('q',e.l)}redraw(e.who,e.l);const c=slotEl(e.who,e.l)?.firstChild;if(c)c.animate([{transform:'translateY('+(e.who==='me'?40:-40)+'px) scale(1.15)',opacity:0},{transform:'none',opacity:1}],{duration:220,easing:'ease-out'});SND.land();if(e.who==='me'&&!M.cards[e.c.e.id])M.cards[e.c.e.id]=1;await sleep(170);break}
    case'queue':R.q[e.l]={...e.c};redraw('q',e.l);break;
    case'draw':SND.card();break;
    case'move':{const c=R[e.who][e.a];if(!e.turn||!c||c.u===e.c.u)R[e.who][e.a]=null;R[e.who][e.b]={...e.c};if(!e.turn){redraw(e.who,e.a);redraw(e.who,e.b);const x=slotEl(e.who,e.b)?.firstChild;if(x)x.animate([{transform:'translateX('+(e.a-e.b)*105+'%)'},{transform:'none'}],{duration:220});SND.card();await sleep(160)}break}
    case'turned':g.v.rows={...R,...(({me,foe})=>({me,foe}))(viewState().rows)};for(const w of['me','foe'])for(let i=0;i<4;i++){redraw(w,i);slotEl(w,i)?.firstChild?.animate([{transform:'translateX(-100%)'},{transform:'none'}],{duration:320,easing:'ease-out'})}SND.latch();await sleep(320);break;
    case'swap':R.me[e.a]={...e.m};R.foe[e.b]={...e.f};redraw('me',e.a);redraw('foe',e.b);SND.card();await sleep(300);break;
    case'strike':{const x=slotEl(e.who,e.i)?.firstChild;if(x){const dx=(e.j-e.i)*105,dy=e.who==='me'?-55:55;x.animate([{transform:'none'},{transform:'translate('+dx+'%,'+dy+'%) scale(1.08)',offset:.45},{transform:'none'}],{duration:M.fast?170:330,easing:'ease-in-out'})}await sleep(150);if(!e.scale)SND.hit();await sleep(150);break}
    case'hurt':{const w=e.who;if(R[w][e.l]&&R[w][e.l].u===e.u){R[w][e.l]={...R[w][e.l],h:e.c.h,sh:e.c.sh,m:Math.max(e.c.m,e.c.h+1)};redraw(w,e.l);const x=slotEl(w,e.l);pop(x,'-'+e.n,'bad');x?.animate([{transform:'translateX(-5px)'},{transform:'translateX(5px)'},{transform:'none'}],{duration:160})}await sleep(110);break}
    case'shell':{const p=where(e.u);if(p){R[p[0]][p[1]].sh=0;redraw(...p);pop(slotEl(...p),ico('kabuk',22))}tone(1200,.2,'sine',.08);await sleep(150);break}
    case'bead':pop($('beam'),ico('boncuk',26));tone(1500,.5,'sine',.08,700);await sleep(300);break;
    case'burn':{const x=slotEl(e.who,e.l);pop(x,ico('kor',24),'bad');SND.flame();await sleep(140);break}
    case'shot':hiss(.2,2600,.3,200);pop(slotEl('me',e.l),ico('avci',26),'bad');await sleep(200);break;
    case'frost':slotEl('foe',e.l)?.classList.add('cold');tone(1800,.4,'sine',.06,2600);await sleep(120);break;
    case'die':{const w=e.who,c=R[w][e.l];if(c&&c.u===e.u){const x=slotEl(w,e.l)?.firstChild;if(x&&!e.quiet){SND.die();x.animate([{opacity:1,transform:'none',filter:'none'},{opacity:0,transform:'translateY(20px) rotate(8deg) scale(.7)',filter:'sepia(1) brightness(.3)'}],{duration:M.fast?140:300,fill:'forwards'});await sleep(280)}R[w][e.l]=null;redraw(w,e.l);if(w==='me'&&!e.melted&&Math.random()<.12&&!D.quiz)quip('die')}break}
    case'melt':SND.melt();{const x=slotEl('me',e.l)?.firstChild;if(x)x.animate([{filter:'none'},{filter:'sepia(1) brightness(1.8) saturate(3)'},{filter:'none'}],{duration:280});await sleep(200)}break;
    case'over':{const p=where(e.u);if(p){R[p[0]][p[1]]=null;redraw(...p)}break}
    case'scale':{const d=e.v-g.v.scale;g.v.scale=e.v;drawBeam();if(d){SND.weigh(Math.abs(e.v));pop($('beam'),(d>0?'+':'')+d,d>0?'good':'bad');SC.mood=e.v>3?-1:e.v<-3?1:0;if(Math.abs(d)>=4&&Math.random()<.5&&!D.quiz)quip('big');await sleep(190)}break}
    case'stat':case'heal':case'grow':{const p=where(e.c.u);if(p){R[p[0]][p[1]]={...e.c};redraw(...p);slotEl(...p)?.firstChild?.animate([{filter:'brightness(2)'},{filter:'none'}],{duration:350})}await sleep(e.k==='grow'?260:90);break}
    case'join':{const j=JOIN[e.j];if(where(e.u)?.[0]==='me'&&!M.joins[e.j]){M.joins[e.j]=1;toast('star',j[2])}else hint('<b>'+j[2]+'</b> '+j[3],2.2);pluck(7,0,.07);pluck(11,.1,.07);await sleep(250);break}
    case'lit':g.v.lit=e.l;$('ray').style.setProperty('--at',e.l);document.querySelectorAll('.sk').forEach((s,i)=>s.classList.toggle('on',i===e.l));SND.flame();await sleep(e.wind?260:120);break;
    case'shave':SND.knife();if(Math.random()<.25)quip('shave');break;
    case'burnt':g.v.wick=e.v;SC.tall=e.v/D.tall;break;
    case'out':SC.dark=1;$('ray').hidden=true;hiss(.8,700,.2,80);quip('dark');await sleep(700);break;
    case'quake':hiss(.8,180,.4,50);$('board').animate([{transform:'translate(4px,3px)'},{transform:'translate(-5px,-2px)'},{transform:'translate(3px,-3px)'},{transform:'none'}],{duration:420});await sleep(300);break;
    case'rule':if(D.boss){hint('<b>'+D.boss.n+'</b> '+D.boss.rule,2.8);SND.speak();await sleep(500)}break;
    case'dark':case'lock':case'aim':case'wet':for(let i=0;i<4;i++){redraw('me',i);redraw('foe',i)}await sleep(150);break;
    case'black':hint(t('One of your cards is blacked out.','Kartlarından biri karalandı.'),2);break;
    case'post':hint(e.back?t('A letter for you: one of your cards, 1 stronger.','Sana mektup var: kartlarından biri, 1 güçlü.'):t('He has taken one of your cards. It will be back.','Kartlarından birini aldı. Geri gelecek.'),2.4);SND.card();await sleep(300);break;
    case'press':if(e.on){const d=slotEl('me',e.l);d?.animate([{transform:'scaleY(.8)'},{transform:'none'}],{duration:220});SND.latch();await sleep(200)}break;
    case'tired':hint(t('No cards left. The beam leans to him.','Kart kalmadı. Kantar ona yatıyor.'),2.4);await sleep(500);break;
    case'phase':{SND.bell();const l=PHASE[D.boss.id]||PHASE.def,q=l[Math.min(e.n-1,l.length-1)];hint((q[0]?'<b>'+(q[0]==='h'&&D.boss.id!=='ziya'&&D.boss.id!=='gecit'?D.boss.n:whoName(q[0]))+'</b> ':'')+(TR?q[2]:q[1]),4);await sleep(1300);break}
    case'drink':{const v=VIAL[e.id];hint('<b>'+v[0]+'</b>',1.6);if(e.l!==undefined)pop(slotEl(v[2]===1?'foe':'me',e.l),ico(e.id,30),v[2]===1?'bad':'good');else pop($('beam'),ico(e.id,34),'good');hiss(.5,700,.1,2400);await sleep(320);break}
    case'cry':hint('<b>'+D.boss.n+'</b> '+t('Every ','Gücü ')+e.n+t(' stands still!',' olan kıpırdamasın!'),2.6);SND.speak();await sleep(400);break;
    case'air':hint('<b>'+AIR[e.a][0]+'</b> '+AIR[e.a][1],3);hiss(1,300,.12,900);await sleep(300);break;
    case'snow':hiss(1.2,500,.12,140);for(let i=0;i<4;i++)redraw('me',i);await sleep(200);break;
    case'mode':SC.mode=e.m;await sleep(500);break;
    case'foe':await sleep(120);break}}
  if(G!==g)return;g.v=viewState();render()}
async function act(f){const g=G;if(!g||g.busy)return;g.busy=true;$('info').hidden=true;g.D.ev=g.D.ev||[];f();render();await show();if(G!==g)return;g.busy=false;g.v=viewState();render();if(g.D.over)finish();else{keepDuel();whisper()}}
/** One's own talking cards look at the table too. */
function whisper(){const D=G.D;if(D.quiz||G.les||G.lastSay===D.turn)return;for(let i=0;i<WHISPER.length;i++){const[who,when,words]=WHISPER[i];if(G.said[i]||!RUN().deck.some(e=>e.id===who))continue;let ok=false;try{ok=when(D,G.f)}catch(e){}if(!ok)continue;G.said[i]=1;G.lastSay=D.turn;const f=FACE[whoIs[who]];hint('<b>'+f[1]+'</b> '+(typeof words==='function'?words(D):words),3.6);pluck(10,0,.05);return}}
function ring(){const D=G.D;if(D.quiz){SND.bell();act(()=>{ringTable(D)});return}if(mustDraw(D)){hint(t('Draw first: the deck, or ','Önce çek: deste ya da ')+CARD[SIDE[D.mode]][0]+'.',2);return}G.sel=G.item=null;G.melts=[];SND.bell();act(()=>endTurn(D))}
function pickHand(u){const D=G.D,c=D.hand.find(q=>q.u===u);if(!c)return;SND.card();G.item=null;G.melts=[];if(G.sel===u){G.sel=null;$('info').hidden=true}else{G.sel=u;if(!lesStep())info(c.e,c);clearTimeout(G.it);G.it=setTimeout(()=>$('info').hidden=true,3000);if(mustDraw(D))hint(t('Draw first.','Önce çek.'),1.6);else if(!canPlay(D,c))hint(c.black?t('It is blacked out.','Karalanmış.'):t('Not enough yet.','Henüz yetmiyor.'),1.6)}render()}
const pour=(i,l)=>{M.drunk++;SND.melt();act(()=>drink(G.D,i,l))};
function tapSlot(w,i){const D=G.D;
  if(G.item!==null){const am=aimOf(G.item);if(am===1&&w==='foe'&&D.foe[i]||am===2&&w==='me'&&D.me[i]){const it=G.item;G.item=null;if(typeof it==='string'){pour(+it.slice(1),i);return}const k=D.items[it];if(k==='yular'&&!sides(D,i).some(j=>!D.foe[j])){hint(t('No empty lane beside it.','Yanında boş yol yok.'),1.6);render();return}act(()=>use(D,it,i))}return}
  const c=G.sel&&D.hand.find(q=>q.u===G.sel);
  if(c&&w==='me'&&!mustDraw(D)){if(lanesFor(c).includes(i)){const u=c.u,m=G.melts.slice();act(()=>{if(play(D,u,i,m)){G.sel=null;G.melts=[]}});return}
    if(D.mode==='wax'&&costOf(D,c).w&&meltable(D.me[i])&&canPlay(D,c)){const k=G.melts.indexOf(i);if(k>=0)G.melts.splice(k,1);else if(needMelt(c))G.melts.push(i);SND.tap();render();return}}
  const card=G.v.rows[w][i];if(card&&!(w==='q'&&D.air==='sis'))info(card.e,card)}
ui.addEventListener('click',e=>{wake();const b=e.target.closest('button'),slot=e.target.closest('.slot');if(b&&b.dataset.a==='menu'){menu();return}
  if(!G)return;if(G.dragged){G.dragged=false;return}const D=G.D;
  if(b&&b.dataset.a==='help'){tableHelp();return}
  if(b&&b.dataset.a==='air'){hint('<b>'+AIR[D.air][0]+'</b> '+AIR[D.air][1],3.4);return}
  if(b&&b.dataset.a==='rule'){hint('<b>'+D.boss.n+'</b> '+D.boss.rule,4);return}
  if(b&&b.dataset.ch){hint('<b>'+CHARM[b.dataset.ch][0]+'</b> '+CHARM[b.dataset.ch][1],3);return}
  if(G.busy||D.over)return;
  if(G.les&&(b||slot)&&!lesMay(b?{a:b.dataset.a,u:+b.dataset.u||-1,lit:b.dataset.lit===undefined?-1:+b.dataset.lit}:{w:slot.dataset.w,i:+slot.dataset.i}))return;
  if(b&&b.dataset.lit!==undefined){const l=+b.dataset.lit;if(l===D.lit)return;if(D.moved){hint(t('The candle has moved this turn.','Mum bu tur yer değiştirdi.'),1.6);return}act(()=>shine(D,l));return}
  if(b&&b.dataset.a){const a=b.dataset.a;if(a==='deck'||a==='side')act(()=>{draw(D,a==='side')});else if(a==='bell')ring();else if(a==='shave')act(()=>shave(D));return}
  if(b&&b.dataset.it!=null){const i=+b.dataset.it,k=D.items[i];hint(ITEM[k][0],2.6);G.sel=null;G.melts=[];if(!AIMED[k]){if(G.item===i){G.item=null;act(()=>use(D,i))}else{G.item=i;render()}return}G.item=G.item===i?null:i;render();return}
  if(b&&b.dataset.vl!=null){const i=+b.dataset.vl,q='v'+i,v=VIAL[D.v[i]];hint('<b>'+v[0]+'</b> '+v[1],3.4);G.sel=null;G.melts=[];if(v[2]===3)return;if(!v[2]&&G.item===q){G.item=null;pour(i);return}G.item=G.item===q?null:q;render();return}
  if(b&&b.dataset.u){pickHand(+b.dataset.u);return}
  if(slot)tapSlot(slot.dataset.w,+slot.dataset.i)});
// a card can also be carried to its lane
let drag=null;
ui.addEventListener('pointerdown',e=>{const b=e.target.closest('#hand button');if(!b||!G||G.busy)return;const u=+b.dataset.u;drag={u,x:e.clientX,y:e.clientY,b,on:false,free:$('hand').classList.contains('still')};drag.t=setTimeout(()=>{const c=G&&G.D.hand.find(q=>q.u===u);if(c&&drag&&!drag.on)info(c.e,c)},450)});
addEventListener('pointermove',e=>{SC.look=clamp((e.clientX/innerWidth-.5)*2,-1,1);if(!drag||!G)return;const dx=e.clientX-drag.x,dy=e.clientY-drag.y;if(!drag.on){if(drag.free?Math.hypot(dx,dy)>16:dy<-16&&Math.abs(dy)>Math.abs(dx)*(isLand()?.35:.8)){const D=G.D,c=D.hand.find(q=>q.u===drag.u);clearTimeout(drag.t);if(!c||mustDraw(D)||!canPlay(D,c)){drag=null;return}drag.on=true;if(G.sel!==drag.u){G.sel=drag.u;G.melts=[]}$('info').hidden=true;render();if(d3()){drag.px=e.clientX;drag.py=e.clientY;return}drag.g=faceFor(c.e,{p:c.p,h:c.h,s:c.s,cost:{}},D.mode);drag.g.className='ghost';document.body.append(drag.g)}else return}drag.px=e.clientX;drag.py=e.clientY;if(!drag.g)return;drag.g.style.left=e.clientX+'px';drag.g.style.top=e.clientY+'px'},{passive:true});
const dropCard=e=>{if(!drag)return;clearTimeout(drag.t);const d=drag;drag=null;if(!d.on)return;if(d.g)d.g.remove();if(!G||G.busy)return;G.dragged=e.pointerType==='mouse';const q3=d3()&&DEN.under(e.clientX,e.clientY,a=>a.k==='slot'&&a.w==='me'),x=d3()?null:document.elementFromPoint(e.clientX,e.clientY),s=q3?slotEl('me',q3.i):x&&x.closest('.slot');if(!s||s.dataset.w!=='me')return;if(lesStep()&&(LES.i<1||LES.i>6||d.u!==inHand(LES.i<3?'cira':'esek'))){G.sel=null;render();return}const i=+s.dataset.i,D=G.D,c=D.hand.find(q=>q.u===d.u);if(!c)return;
  // what must be melted is chosen by itself when there is only one way
  if(needMelt(c)&&!G.melts.length){const ix=[0,1,2,3].filter(j=>meltable(D.me[j])),sets=[];for(let m=1;m<1<<ix.length;m++){const q=ix.filter((_,j)=>m>>j&1),w=q.reduce((a,j)=>a+waxOf(D.me[j]),D.wax),n=costOf(D,c).w;if(w>=n&&!q.some(j=>w-waxOf(D.me[j])>=n)&&(!D.me[i]||q.includes(i)&&!has(D.me[i],'dokuz')))sets.push(q)}if(sets.length===1)G.melts=sets[0]}
  if(lanesFor(c).includes(i))tapSlot('me',i);else{render();hint(needMelt(c)?t('Mark what to melt for it.','Bedeli için eriteceklerini işaretle.'):t('Not there.','Oraya olmaz.'),1.8)}};
addEventListener('pointerup',dropCard);addEventListener('pointercancel',e=>{if(drag){clearTimeout(drag.t);drag.g&&drag.g.remove();drag=null}});
function tableHelp(){const m=G.D.mode;panel(sheet(t('At the table','Masada'),'<div class="help">'+[
  [m==='wax'?'mum':m,m==='wax'?t('Cards cost wax: mark your own cards to melt them. Some cost ash, left by cards that fell.','Kartların bedeli balmumu: kendi kartlarını işaretleyip eritirsin. Bazıları düşen kartlardan kalan külü ister.'):m==='volt'?t('Power fills and grows each turn. A card may be plugged in over another. The first lane is wired to the last.','Akım her tur dolar ve artar. Kartın üstüne kart takılabilir. İlk yol son yola bağlıdır.'):t('Two ink a turn. The press walks your lanes and copies what it finds.','Her tur iki mürekkep. Baskı makinesi yollarında gezip bulduğunu basar.')],
  ['flame',t('The candle lights one lane: your card there is 1 stronger. Move it once a turn with the row of small flames.','Mum bir yolu aydınlatır: oradaki kartın 1 güçlenir. Küçük alev sırasıyla her tur bir kez kaydırırsın.')],
  ['fitil',t('Shaving takes 3 notches off the candle and gives 1 wax, power or ink. It also burns 1 notch a turn. When it is out, his cards are 1 stronger.','Pay kesmek mumdan 3 çentik alır, 1 balmumu, akım ya da mürekkep verir. Mum her tur 1 çentik de kendi erir. Bitince onun kartları 1 güçlenir.')],
  ['dirhem',t('A blow into an empty lane goes to the beam. Tip it to the end on your side. The faint weights show where it will stand after your blows, and after his.','Boş yola inen vuruş kantara gider. Kendi ucuna devir. Soluk ağırlıklar, senin ve onun vuruşlarından sonra nerede duracağını gösterir.')]].map(([k,s])=>'<p>'+ico(k,26)+'<span>'+s+'</span></p>').join('')+'</div>',btn('ok',t('Close','Kapat'),1)),{ok:shut})}

// ---------------------------------------------------------------- what comes after a game
function finish(){const D=G.D;if(D.quiz)return puzzleDone();if(G.les)return lessonDone();const R=RUN(),node=G.node,won=D.over===1,boss=node.k==='boss';R.items=D.items;R.vials=D.v||[];R.n++;delete R.duel;M.neck=Math.max(M.neck,R.charms.length);const lines=[];
  const known=fame(R,D);for(const e of known){lines.push(['star',nameOf(e)+t(': its name is known now.',': artık adı biliniyor.')]);M.fame=Math.max(M.fame,e.r)}
  for(const e of partWays(R))lines.push(['han',nameOf(e)+t(' goes home.',' evine dönüyor.')]);
  if(!won){SND.lose();R.wax--;SC.mood=1;R.bet=null;save();
    if(R.wax<=0){setTimeout(R.mode?()=>runOver(false):death,900);return}
    lines.unshift(['flame',t('One share of the candle is gone.','Mum payından biri gitti.')]);setTimeout(()=>panel(sheet(t('Your flame gutters','Alevin titredi'),'<p class="lights big">'+ico('flame',34).repeat(R.wax)+'</p>'+listOf(lines),btn('ok',t('Sit again','Yeniden otur'),1)),{ok:()=>{G=null;shut();backToWalk()}}),700);return}
  SND.win();quip('win');const c=md(R,'zengin')?0:D.coins+(node.k==='hard'?3:boss?5:2)+(R.charms.includes('kese')?2:0)+(R.charms.includes('altindis')?4:0)+(R.charms.includes('kefe')&&D.scale-D.goal>=3?3:0);R.coins+=c;R.won++;M.wins++;M.top=Math.max(M.top,D.scale-D.goal);lines.unshift(['coin',c+t(' coins',' akçe')]);
  if(D.boss)M.beat[D.boss.id]=1;{const v=vialLuck(R);if(v)lines.push(['sise',VIAL[v][0]+': '+VIAL[v][1]])}
  if(R.bet){const b=BET[R.bet],ok=b[1](D);if(ok)R.coins+=BETOUT;lines.push([ok?'ok':'no',b[0]+(ok?' +'+BETOUT+' ₵':'')]);R.bet=null}
  if(R.vow){const v=VOW[R.vow.k];R.vow.n+=v[2](D);if(R.vow.n>=v[1]){R.vow=null;R.coins+=3;M.vows++;R.owed=(R.owed||0)+1;lines.push(['adak',t('Vow kept: a charm and 3 coins.','Adak tutuldu: bir tılsım ve 3 akçe.')])}else lines.push(['adak',v[0]+' '+Math.min(R.vow.n,v[1])+'/'+v[1]])}
  advance();if(boss)R.bossdown=1;save();
  const next=()=>{G=null;SC.mask=null;SC.mood=0;const after=()=>{if(R.owed){R.owed--;save();return pickCharm(after)}if(boss){R.bossdown=0;pickCharm(bossDown,1)}else backToWalk()};
    if(node.k==='hard')panel(sheet(t('Your due','Hakkın'),'',btn('c',ico('pick',28)+'<br>'+t('A card from the tales','Masallardan bir kart'))+btn('t',ico('kese',28)+'<br>'+t('A charm','Bir tılsım'))),{c:()=>pickCard(true,after),t:()=>pickCharm(after)});else pickCard(boss||node.twice,after)};
  setTimeout(()=>panel(sheet(t('The beam is yours','Kantar senin'),listOf(lines),btn('ok',t('Go on','Devam'),1)),{ok:next}),900);badges()}
const listOf=l=>'<div class="lines">'+l.map(([k,s])=>'<p>'+ico(k,20)+'<span>'+s+'</span></p>').join('')+'</div>';
function pickCard(rare,then){const R=RUN(),l=offer(R,3,rare?1:0,R.mode?[]:M.mine);save();
  panel(sheet(rare?t('A card from the tales','Masallardan bir kart'):t('Take one','Birini al'),'<div class="cards"></div>',btn('no',t('Take none (+2 coins)','Alma (+2 akçe)'))),{no:()=>{R.coins+=2;save();shut();then()}});
  cardRow(veil.querySelector('.cards'),l,e=>{R.deck.push(e);SND.card();save();shut();then()})}
/** Cards to choose from: one tap shows, the second takes. */
function cardRow(box,list,pick,label){let sel=-1;const mode=modeOf(RUN()||{act:0});list.forEach((e,i)=>{const b=el('button');b.append(thumb(e,mode));if(label)b.append(el('small','',label(e,i)));b.onclick=()=>{wake();if(sel===i){$('info').hidden=true;pick(e,i);return}sel=i;SND.tap();[...box.children].forEach((c,j)=>c.classList.toggle('on',j===i));info(e)};box.append(b)})}
const charmRow=(l,label)=>'<div class="charms">'+l.map((k,i)=>'<button data-k="c" data-v="'+i+'"'+(CHARM[k][2]===2?' class="heavy"':'')+'><span class="tk" data-t="'+k+'"></span><span><b>'+CHARM[k][0]+'</b>'+CHARM[k][1]+(label?'<em>'+label+'</em>':'')+'</span></button>').join('')+'</div>';
const dressTokens=()=>{for(const s of veil.querySelectorAll('.tk'))s.append(tokenFor(s.dataset.t,modeOf(RUN()||{act:0})))};
function pickCharm(then,heavy){const R=RUN();if(R.charms.length>=MAXCHARM){R.coins+=4;save();note(t('Charms','Tılsımlar'),t('The edge of the table is full. 4 coins instead.','Masanın kenarı dolu. Yerine 4 akçe.'),then);return}
  const l=charmOffer(R,3,heavy);if(!l.length){then();return}panel(sheet(t('Hang one from the table','Birini masaya as'),charmRow(l),btn('no',t('None (+3 coins)','Hiçbiri (+3 akçe)'))),{no:()=>{R.coins+=3;save();shut();then()},c:i=>{R.charms.push(l[+i]);SND.win();save();shut();then()}});dressTokens()}
/** The node under one's feet is done. */
function advance(){const R=RUN();R.pending=null;save()}
function bossDown(){const R=RUN();R.wax=Math.min(md(R,'tekpay')?1:3,R.wax+1);save();badges();
  if(R.mode==='day'||R.mode==='kisa')return runOver(true);
  if(R.rush){const n=R.map.slice(0,R.at[0]+1).filter(r=>r[0].k==='boss').length;if(R.mode==='secme')M.best.secmeN=Math.max(M.best.secmeN||0,n);else M.rush=Math.max(M.rush,n);save();badges();if(R.at[0]>=R.map.length-1)return runOver(true);backToWalk();return}
  if(R.mode==='kura'){if(R.reg<2){R.reg++;R.vow=null;region(R);save();backToWalk()}else runOver(true);return}
  if(R.pass)return theEnd(R.deck.some(e=>e.id==='akguve')?'ev':'sabah');
  const pg=Math.random()<.7||M.pages.length<3?addPage():-1,go=f=>pg>=0?readPage(pg,f):f();
  if(R.endless){R.endless++;M.far=Math.max(M.far,R.endless);R.act=(R.act+1)%3;R.reg=(R.reg+1)%3;region(R);save();badges();go(()=>talk([['h','Another path, then. They only get longer.','Bir yol daha. Gittikçe uzuyorlar.']],backToWalk));return}
  if(R.reg<2){const a=R.act,g=R.reg;R.reg++;R.vow=null;region(R);save();SC.mode=modeOf(R);look('room');go(()=>play_([...BETWEEN[a][g],...TALE.between[a][g]],backToWalk));return}
  const a=R.act;if(a<2){M.act=Math.max(M.act,a+1);const c=R.charms.slice(0,3),v=R.vials.slice(),bag=R.bag,heat=R.heat;const N=newRun(a+1,M.seed+M.wins*13,M,0,{heat,bag:'yolcu'});N.charms=[...new Set([...N.charms,...c])];N.bag=bag;N.vials=v;setRun(N);save();badges();SC.mode=MODES[a+1];look('room');go(()=>play_(a?STORY.act2:STORY.act1,backToWalk));return}
  look('room');const T=T0();if(!T.told)return theEnd(T.hush?'sus':'son');if(!solved('sir'))return theEnd('af');
  const over=()=>play_(TALE.end.gec,()=>{R.pass=1;R.act=0;R.reg=2;R.wax=3;R.vow=null;R.deck.push({id:'yolcu',n:'Ziya',f:[3,4,1,0],s:['isik','kalkan']});region(R);save();backToWalk()});
  // out over the pass, with Ziya's own card in the hand
  panel(sheet('','<p class="tale big">'+t('...Tipped. I know, you know. About the hut. Sleep now. It will be lighter in the morning.','...Devrildi. Biliyorum, biliyor musun. Kulübeyi. Uyu şimdi. Sabaha hafiflersin.')+'</p><div class="menu says">'+btn('a',t('"How many times have I told you?"','"Bunu sana kaçıncı söyleyişim?"'))+btn('b',t('Let him trim the wick','Bırak fitili düzeltsin'))+'</div>'),{a:()=>{shut();over()},b:()=>{shut();theEnd('af')}})}
/** One of the five ways it can close. */
function theEnd(k){const R=M.run,far=k==='ev'||k==='sabah',first=!M.ends[k];M.ends[k]=1;M.end=Math.max(M.end,far?2:1);M.heat=Math.max(M.heat,Math.min(8,(R.heat||0)+1));if(k==='sus')M.mine=[...M.mine,{id:'yolcu',n:t('The Doctor','Hekim'),f:[1,4,1,0],s:['isik','emici']}].slice(-4);M.tale=null;setRun(null);save();badges();SC.mode=far?'wax':'ink';look('room');
  play_(TALE.end[k],()=>panel(sheet('','<h1>'+cutWords(ENDNAME[k][0],30)+'</h1><p class="tale">'+ENDNAME[k][1]+'</p><div class="ends">'+Object.keys(ENDNAME).map(e=>'<span class="'+(M.ends[e]?'':'dim')+'">'+ico(M.ends[e]?(e==='ev'?'gunes':e==='sabah'?'flame':e==='af'?'mum':e==='sus'?'pick':'start'):'lock',26)+'</span>').join('')+'</div>'+(first?listOf([['flame',t('Wick ','Fitil ')+M.heat+': '+HEAT[M.heat]],...(Object.keys(M.ends).length===1?[['start',t('More tables are open','Başka sofralar açıldı')]]:[])]):''),btn('t',t('Menu','Menü'),1)),{t:title}))}
/** The end of a day's table or of the long evening. */
function runOver(won){const R=RUN();G=null;SC.mask=null;const pts=R.won*10+R.coins+R.wax*15+(won?50:0),day=R.mode==='day',key=R.mode==='rush'?'':R.mode;if(won&&R.mode==='kura')M.best.kuraW=(M.best.kuraW||0)+1;if(!day&&key)M.best[key]=Math.max(M.best[key]||0,pts);if(day){const b=M.day[R.key]||0;M.day={[R.key]:Math.max(b,pts),best:Math.max(M.day.best||0,pts)}}setRun(null);save();badges();look('room');
  panel(sheet(won?t('Well played','Güzel oynadın'):t('Your candle is out','Mumun söndü'),'<p class="huge">'+pts+'</p>'+listOf([['duel',R.won+t(' games won',' oyun kazandın')],['coin',R.coins+t(' coins',' akçe')],['star',t('Best ','En iyi ')+(day?M.day.best:R.mode==='secme'?(M.best.secmeN||0)+' '+t('hosts','ev sahibi'):key?M.best[key]:M.rush+'/'+ALLHOSTS().length)]]),btn('t',t('Menu','Menü'),1)),{t:title})}

// ---------------------------------------------------------------- the candle goes out: one leaves a likeness behind
function death(){const R=RUN();if(R.pass){G=null;SC.mask=null;look('room');R.wax=3;region(R);save();talk(TALE.passLost,backToWalk);return}M.deaths++;G=null;SC.mask=null;SC.mood=1;save();badges();look('room');
  const all=[...new Set(R.deck.flatMap(e=>facts(e).s))].filter(s=>SEAL[s][0]>0),seals=Rng(R.rs).mix(all.length?all:['kabuk','isik','kosucu']).slice(0,3),up=Math.min(2,R.won/5|0),got={};
  const build=()=>{const forms=[[2+(up>1?1:0),1+up,1,t('Light on your feet','Hafif adımlı')],[2+(up>0?1:0),3+up,2,t('Steady','Dengeli')],[3+up,5,3,t('Slow and heavy','Ağır ve sağlam')]];panel(sheet(t('How did you walk?','Nasıl yürüdün?'),'<p>'+t('Strength, life, and what it costs.','Güç, can ve bedeli.')+'</p>',forms.map((f,i)=>btn('f','<b>'+f[0]+' / '+f[1]+'</b> '+ico('mum',16).repeat(f[2])+'<small>'+f[3]+'</small>',0,'data-v="'+i+'"')).join('')),{f:i=>{got.f=forms[+i].slice(0,3);soul()}})};
  const soul=()=>panel(sheet(t('What did you learn on the way?','Yolda ne öğrendin?'),'<div class="charms">'+seals.map((s,i)=>'<button data-k="s" data-v="'+i+'"><span class="mk">'+ico(s,30)+'</span><span><b>'+SEAL[s][1]+'</b>'+SEAL[s][2]+'</span></button>').join('')+'</div>'),{s:i=>{got.s=seals[+i];drawOwn(got)}});
  talk([['h','Your candle is out. Do not look like that. The bench by the hearth is free.','Mumun söndü. Öyle bakma. Ocağın yanındaki sedir boş.'],['h','Before you sleep, make me a likeness of yourself. I like to remember my guests.','Uyumadan bana bir suretini yap. Konuklarımı hatırlamayı severim.']],build)}
function drawOwn(got){const strokes=[];let cur=null;
  panel(sheet(t('Draw it, and name it','Çiz ve adını koy'),'<canvas id="draw" width="300" height="300"></canvas><p><input id="nm" maxlength="14" value="'+t('Stranger','Yabancı')+'"></p>',btn('clr',t('Wipe','Sil'))+btn('ok',t('Leave it on the table','Masaya bırak'),1)),{
    clr:()=>{strokes.length=0;paint()},ok:()=>{const nm=($('nm').value||t('Stranger','Yabancı')).replace(/[<>&"]/g,'').slice(0,14);const e={id:'yolcu',n:nm,f:[...got.f,0],s:[got.s],dr:strokes.length?strokes:null};if(!e.dr)delete e.dr;M.mine.push(e);M.mine=M.mine.slice(-4);const R=RUN(),act=R.act,endless=R.endless;setRun(newRun(act,M.seed+M.deaths*101,M,endless?1:0,{bag:R.bag,heat:R.heat}));save();badges();shut();if(endless)backToWalk();else{look('room');play_([...TALE.wake[Math.min(M.deaths-1,3)],...(M.deaths%3?[]:TALE.begin)],backToWalk)}}});
  const c=$('draw'),g=c.getContext('2d'),paint=()=>{g.clearRect(0,0,300,300);g.strokeStyle='#1b1410';g.lineWidth=6;g.lineCap=g.lineJoin='round';for(const s of strokes){g.beginPath();g.moveTo(s[0]*3,s[1]*3);for(let i=2;i<s.length;i+=2)g.lineTo(s[i]*3,s[i+1]*3);if(s.length<4)g.lineTo(s[0]*3+1,s[1]*3+1);g.stroke()}};
  const at=e=>{const r=c.getBoundingClientRect();return[Math.round(clamp((e.clientX-r.left)/r.width*100,2,98)),Math.round(clamp((e.clientY-r.top)/r.height*100,2,98))]};
  c.onpointerdown=e=>{c.setPointerCapture(e.pointerId);cur=at(e);strokes.push(cur);paint()};c.onpointermove=e=>{if(!cur)return;const[x,y]=at(e);if(Math.hypot(x-cur[cur.length-2],y-cur[cur.length-1])>2&&cur.length<120){cur.push(x,y);paint()}};c.onpointerup=c.onpointercancel=()=>cur=null}
