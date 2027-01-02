'use strict';
/* The table of the contests: who plays, the controls at the edges, the keyboard and game pads, bots for the empty seats, the score over many rounds, and a room for several phones (../_net.js):
   the host plays the contest and sends its state; a guest sends only what its control does. */
const TR=(window.Lang?Lang.now||Lang.get&&Lang.get():navigator.language||'').toString().slice(0,2)==='tr';
const t=(en,tr)=>TR?tr:en;
const $=id=>document.getElementById(id);
const KEY='kose',D={v:1,humans:2,bots:1,rounds:10,snd:1,wins:0,matches:0,nick:'',level:1,teams:0,looks:'',presets:'',fav:'',played:'',xp:0};
try{const o=JSON.parse(localStorage.getItem(KEY)||'{}');for(const k in D)if(typeof o[k]===typeof D[k])D[k]=o[k]}catch(e){}
const save=()=>{try{localStorage.setItem(KEY,JSON.stringify(D))}catch(e){}};
D.humans=cl(D.humans|0,1,8);
const J=(s,d)=>{try{const o=JSON.parse(s);return o&&typeof o==='object'?o:d}catch(e){return d}};
J(D.looks,[]).forEach&&J(D.looks,[]).forEach((l,i)=>{if(i<8)LOOKS[i]=cleanLook(l)});
let PRE=[].concat(J(D.presets,[])).slice(0,10).map(cleanLook),FAV=[].concat(J(D.fav,[])),PLAYED=J(D.played,{});
const keep=()=>{D.looks=JSON.stringify(LOOKS);D.presets=JSON.stringify(PRE);D.fav=JSON.stringify(FAV);D.played=JSON.stringify(PLAYED);save()};
const LEVELS=[t('Easy bots','Kolay bot'),t('Fair bots','Orta bot'),t('Hard bots','Zor bot')];
const CATS={all:t('All','Hepsi'),fav:'★',race:t('Races','Yarış'),jump:t('Jumping','Zıplama'),arena:t('Arena','Arena'),sport:t('Sport','Spor'),reflex:t('Reflex','Refleks'),mind:t('Puzzle','Zekâ'),table:t('Table','Masa'),ride:t('Vehicles','Araç'),beast:t('Animals','Hayvan'),art:t('Territory','Alan'),team:t('Together','Takım'),party:t('Party','Parti')};
/** What there is to wear opens with playing: every 40 points one more of each part. */
const open_=(k,j)=>j<3+Math.floor(D.xp/40);
document.documentElement.lang=TR?'tr':'en';document.title=t('Corner Clash','Köşe Kapışması');

let ac=null;const beep=(f,d=.09,v=.12,type='triangle')=>{if(!D.snd)return;try{ac=ac||new AudioContext;const o=ac.createOscillator(),g=ac.createGain();o.type=type;o.frequency.value=f;g.gain.setValueAtTime(v,ac.currentTime);g.gain.exponentialRampToValueAtTime(.001,ac.currentTime+d);o.connect(g).connect(ac.destination);o.start();o.stop(ac.currentTime+d)}catch(e){}};

// ------------------------------------------------ the match
let M=null,phase='menu',G=null,S=null,wait=0,order=[],In=[],keys=new Set(),pads=[];
const idle=()=>({x:0,y:0,down:false,press:false});
const count=()=>{const h=Net_.role==='host'?Net_.seats.length+1:D.humans;return D.bots?Math.max(h,4):Math.max(2,h)};
const humans=()=>Net_.role==='host'?Net_.seats.length+1:D.humans;
function match(one){const n=count();M={n,h:Math.min(n,humans()),teams:D.teams&&n%2===0&&!one?1:0,score:Array(n).fill(0),round:0,rounds:one?1:D.rounds,one:one||null,last:null};order=[];if(!Net_.role)layout(M.h);else layout(1);next()}
function next(){if(!order.length)order=GAMES.map((g,i)=>i).sort(()=>Math.random()-.5);G=M.one?GAMES.find(g=>g.id===M.one):GAMES[order.pop()];S={t:0,done:0};G.init(S,M.n);M.round++;phase='ready';wait=3.2;sheet('');In=Array.from({length:M.n},idle)}
function finish(){phase='score';const r=G.rank(S,M.n),add=Array(M.n).fill(0);r.forEach((i,k)=>add[i]=Math.max(0,(M.n>4?5:M.n)-1-k));if(M.teams){const u=[0,0];add.forEach((v,i)=>u[i&1]+=v);add.forEach((v,i)=>add[i]=u[i&1])}PLAYED[G.id]=(PLAYED[G.id]||0)+1;D.xp+=2+(r[0]<M.h?4:0);keep();add.forEach((v,i)=>M.score[i]+=v);M.last={add,first:r[0]};beep(520,.12);setTimeout(()=>beep(780,.18),110);if(M.round>=M.rounds&&!M.one){D.matches++;if(by(M.n,i=>M.score[i])[0]===0)D.wins++;save()}scores();Net_.tell()}
function scores(){if(!M||!M.last)return;const end=M.round>=M.rounds,o=by(M.n,i=>M.score[i]*100+M.last.add[i]),guest=Net_.role==='guest';sheet(`<div class="card"><h2>${M.one?G.n[TR?1:0]:end?t('Final table','Son durum'):G.n[TR?1:0]+' · '+M.round+'/'+M.rounds}</h2><div class="rank">${o.map((i,k)=>`<div style="--c:${COL[i]}"><i></i><span>${k+1}. ${Net_.name(i)}</span><small>+${M.last.add[i]}</small><b>${M.score[i]}</b></div>`).join('')}</div><div class="row">${guest?`<span>${t('Waiting for the host.','Kurucu bekleniyor.')}</span>`:`<button class="btn go" data-a="${end?'again':'next'}">${end?t('Again','Bir daha'):t('Next','Sıradaki')}</button>`}<button class="btn" data-a="home">${t('Leave','Çık')}</button></div></div>`)}

// ------------------------------------------------ controls: one round button each, corners first
function layout(k){const box=$('ctls');box.textContent='';pads=[];const me=Net_.role?Net_.me:null;for(let j=0;j<k;j++){const i=me===null?j:me,p={i,id:null,x:0,y:0,dx:0,dy:0,down:false,taps:0,seen:0};const e=document.createElement('div');e.className='ctl';e.style.setProperty('--c',COL[i]);e.innerHTML=`<b>${i+1}</b><i></i>`;box.append(e);p.e=e;pads.push(p);const knob=e.lastElementChild;
    e.addEventListener('pointerdown',v=>{v.preventDefault();if(p.id!==null)return;p.id=v.pointerId;e.setPointerCapture(v.pointerId);p.x=v.clientX;p.y=v.clientY;p.dx=p.dy=0;p.down=true;p.taps++;e.classList.add('in')});
    e.addEventListener('pointermove',v=>{if(v.pointerId!==p.id)return;let x=v.clientX-p.x,y=v.clientY-p.y;const l=Math.hypot(x,y),R0=44;if(l>R0){p.x+=x*(1-R0/l);p.y+=y*(1-R0/l);x*=R0/l;y*=R0/l}if(l<8){p.dx=p.dy=0}else{p.dx=x/R0;p.dy=y/R0}knob.style.transform=`translate(${x*.6}px,${y*.6}px)`});
    const up=v=>{if(v.pointerId!==p.id)return;p.id=null;p.down=false;p.dx=p.dy=0;knob.style.transform='';e.classList.remove('in')};e.addEventListener('pointerup',up);e.addEventListener('pointercancel',up)}
  fit()}
let view={x:0,y:0,s:1},W0=0,H0=0;
function fit(){const c=$('c'),d=Math.min(2,devicePixelRatio||1);W0=innerWidth;H0=innerHeight;c.width=W0*d;c.height=H0*d;const tall=H0>W0,n=pads.length,rows=[[],[]];if(n===1)rows[0].push(pads[0]);else pads.forEach((p,i)=>rows[[0,1,0,1,0,1,0,1][i]].push(p));
  const most=Math.max(rows[0].length,rows[1].length,1),Dm=Math.round(cl((tall?W0:H0)/Math.max(3,most)-10,70,112));
  rows.forEach((row,side)=>{const o=row.length>1?[row[0],...row.slice(2),row[1]]:row;o.forEach((p,j)=>{const f=o.length===1?(side?1:.5):j/(o.length-1),s=p.e.style;s.width=s.height=Dm+'px';s.left=s.right=s.top=s.bottom='';if(tall){s.left=`calc(8px + ${f} * (100% - ${Dm+16}px))`;if(side)s.top='calc(8px + var(--T))';else s.bottom='calc(10px + var(--B))'}else{s.top=`calc(8px + ${side?f:1-f} * (100% - ${Dm+16}px))`;if(side)s.right='8px';else s.left='8px'}})});
  const pl=n?Dm+18:6,box=tall?[4,rows[1].length?pl:64,W0-8,0]:[rows[0].length?pl:6,6,0,H0-12];if(tall)box[3]=H0-box[1]-(rows[0].length?pl:6);else box[2]=W0-box[0]-(rows[1].length?pl:58);
  const s=Math.max(.1,Math.min(box[2],box[3])/W);view={s,x:box[0]+(box[2]-W*s)/2,y:box[1]+(box[3]-W*s)/2};
  const b=$('bPause').style;if(tall){b.left=(W0/2-23)+'px';b.top=rows[1].length&&rows[1].length>2?'calc('+(Dm+14)+'px + var(--T))':'calc(8px + var(--T))';b.right=''}else{b.left='';b.right=(rows[1].length?Dm+14:8)+'px';b.top='8px'}}
addEventListener('resize',fit);
const KEYS=[{KeyW:[0,-1],KeyS:[0,1],KeyA:[-1,0],KeyD:[1,0],b:['Space','KeyF','KeyE']},{ArrowUp:[0,-1],ArrowDown:[0,1],ArrowLeft:[-1,0],ArrowRight:[1,0],b:['Enter','ShiftRight','Period']}];
addEventListener('keydown',e=>{if(e.target.tagName==='INPUT')return;if(e.code==='Escape'||e.code==='KeyP'){pause();return}if(phase==='play'||phase==='ready'){e.preventDefault();if(!e.repeat){keys.add(e.code);KEYS.forEach((k,j)=>{if(k.b.includes(e.code))keys.add('tap'+j)})}}});
addEventListener('keyup',e=>keys.delete(e.code));addEventListener('blur',()=>keys.clear());
/** What the hands on this phone do now, for the seat [i]. */
const was={};
function hand(i){let x=0,y=0,down=false,tap=false;for(const p of pads)if(p.i===i){x+=p.dx;y+=p.dy;down=down||p.down;if(p.taps!==p.seen){p.seen=p.taps;tap=true}}
  const local=Net_.role?Net_.me:null,j=local===null?i:i===local?0:-1;if(KEYS[j]){const K=KEYS[j];for(const c in K)if(c!=='b'&&keys.has(c)){x+=K[c][0];y+=K[c][1]}if(K.b.some(c=>keys.has(c)))down=true;if(keys.delete('tap'+j))tap=true;if(!Net_.role&&M&&M.h===1&&j===0){const A=KEYS[1];for(const c in A)if(c!=='b'&&keys.has(c)){x+=A[c][0];y+=A[c][1]}if(A.b.some(c=>keys.has(c)))down=true;if(keys.delete('tap1'))tap=true}}
  const g=j>=0&&navigator.getGamepads&&navigator.getGamepads()[j];if(g&&g.connected){const ax=g.axes[0]||0,ay=g.axes[1]||0;if(Math.hypot(ax,ay)>.25){x+=ax;y+=ay}const d=!!(g.buttons[0]&&g.buttons[0].pressed);if(d){down=true;if(!was[j])tap=true}was[j]=d;if(g.buttons[9]&&g.buttons[9].pressed&&!was['s'+j])pause();was['s'+j]=!!(g.buttons[9]&&g.buttons[9].pressed)}
  const m=Math.hypot(x,y);if(m>1){x/=m;y/=m}return{x,y,down:down||tap,press:tap}}

/** A bot's hand, made slower and clumsier on easy, quicker to turn on hard. */
const botMem=[];
function botHand(i,dt,was0){const m=botMem[i]||(botMem[i]={t:0,c:idle(),x:0,y:0}),lv=D.level;m.t-=dt;if(m.t<=0||lv===2){const c={...idle(),...G.bot(S,i,M.n)};if(lv===0){c.x=c.x*.75+(Math.random()-.5)*.6;c.y=c.y*.75+(Math.random()-.5)*.6;if(Math.random()<.25)c.down=false}m.c=c;m.t=lv===0?.12+Math.random()*.16:lv===1?.04:0}const c={...m.c};c.down=!!c.down;c.press=c.down&&!was0;return c}
// ------------------------------------------------ time
function step(dt){if(phase==='ready'){const a=Math.ceil(wait);wait-=dt;if(Math.ceil(wait)!==a&&wait>0)beep(440);if(wait<=0){phase='play';beep(880,.16);In.forEach(c=>c.down=false);pads.forEach(p=>p.seen=p.taps);keys.forEach(k=>{if(k.startsWith('tap'))keys.delete(k)})}return}
  if(phase!=='play')return;for(let i=0;i<M.n;i++){const was0=In[i].down;let c;if(Net_.role==='host'&&i>0&&i<M.h)c=Net_.input(i);else if(i<M.h){c=hand(i)}else{c=botHand(i,dt,was0)}In[i]=c}
  G.step(S,dt,In,M.n);if(In.some((c,i)=>c.press&&i<M.h))beep(300,.04,.05);if(S.done||S.t>=G.t)finish()}
const g=$('c').getContext('2d');
function draw(){const d=$('c').width/W0;g.setTransform(d,0,0,d,0,0);g.clearRect(0,0,W0,H0);if(!S||phase==='menu'){const s=Math.max(W0,H0)/10;for(let i=0;i<8;i++){g.globalAlpha=.16;disc(g,(i*.37%1)*W0,(i*.61+performance.now()/60000)%1*H0,s*(.5+i%3*.25),COL[i]);g.globalAlpha=1}return}
  g.translate(view.x,view.y);g.scale(view.s,view.s);G.draw(g,S,M.n);if(phase==='ready'){box(g,60,330,880,340,'#0d1024e8',40);text(g,G.n[TR?1:0],MID,420,74,'#ffcf4d');wrap(G.d[TR?1:0],500,40,800);text(g,''+Math.max(1,Math.ceil(wait)),MID,610,80)}}
function wrap(s,y,size,w){g.font='900 '+size+'px system-ui,sans-serif';let l='';const out=[];for(const word of s.split(' ')){const q=l?l+' '+word:word;if(g.measureText(q).width>w&&l){out.push(l);l=word}else l=q}out.push(l);out.forEach((q,i)=>text(g,q,MID,y+i*size*1.2,size))}
let last=performance.now();
function frame(now){const real=Math.min(.1,(now-last)/1000);last=now;if(Net_.role!=='guest')step(real);else Net_.guestStep(real);Net_.send(real);draw();requestAnimationFrame(frame)}
function pause(){if(phase!=='play'&&phase!=='ready'||Net_.role==='guest')return;const was0=phase;phase='pause';sheet(`<div class="card"><h2>${t('Paused','Mola')}</h2><div class="row"><button class="btn go" data-a="on">${t('Carry on','Devam')}</button><button class="btn" data-a="skip">${t('Skip','Atla')}</button><button class="btn" data-a="home">${t('Leave','Çık')}</button></div></div>`);pause.was=was0}
document.addEventListener('visibilitychange',()=>{if(document.hidden&&!Net_.role)pause()});
$('bPause').textContent='II';$('bPause').setAttribute('aria-label',t('Pause','Duraklat'));$('bPause').onclick=pause;

// ------------------------------------------------ pages
function sheet(h){$('sheet').innerHTML=h;$('bPause').hidden=!!h||phase==='menu'}
function home(){Net_.leave();phase='menu';M=S=G=null;$('ctls').textContent='';pads=[];menu()}
const btn=(a,label,on,extra='')=>`<button class="btn" data-a="${a}"${on===undefined?'':` aria-pressed="${!!on}"`} ${extra}>${label}</button>`;
function menu(){const st=(k,v,label,lo,hi)=>`<div class="step"><button data-k="${k}" data-d="-1" aria-label="−"${v<=lo?' disabled':''}>−</button><span><small>${label}</small><b>${v}</b></span><button data-k="${k}" data-d="1" aria-label="+"${v>=hi?' disabled':''}>+</button></div>`;
  sheet(`<div class="card"><h1>${t('Corner<em>Clash</em>','Köşe<em>Kapışması</em>')}</h1><div class="row">${st('humans',D.humans,t('Players here','Bu telefonda'),1,8)}</div><div class="row">${[5,10,20].map(v=>btn('cup'+v,'🏆 '+v,D.rounds===v)).join('')}</div><div class="row">${btn('bots',t('Bots fill to four','Botlar dörde tamamlar'),D.bots)}${btn('level',LEVELS[D.level])}${btn('teams',t('Two teams','İki takım'),D.teams)}</div><div class="row"><button class="btn go" data-a="play">${t('Start','Başla')}</button></div><div class="row">${btn('pick',t('Games','Oyunlar')+' ('+GAMES.length+')')}${btn('lucky','🎲')}${btn('studio','🙂 '+t('Characters','Karakterler'))}</div><div class="row">${btn('net',t('Other phones','Başka telefonlar'))}${btn('snd','♪',D.snd,`aria-label="${t('Sound','Ses')}"`)}</div><p class="dim">🏆 ${D.wins}/${D.matches} · ★ ${D.xp}</p></div>`)}
let cat='all';
function pick(){const have=new Set(GAMES.map(g=>g.cat)),l=GAMES.filter(g=>cat==='all'||(cat==='fav'?FAV.includes(g.id):g.cat===cat));
  sheet(`<div class="card wide"><div class="chips">${Object.entries(CATS).filter(([k])=>k==='all'||k==='fav'||have.has(k)).map(([k,v])=>`<button data-cat="${k}" aria-pressed="${cat===k}">${v}</button>`).join('')}</div><div class="grid">${l.map(q=>`<div class="tile"><button data-one="${q.id}"><b>${q.ic}</b>${q.n[TR?1:0]}</button><button class="star" data-fav="${q.id}" aria-pressed="${FAV.includes(q.id)}" aria-label="★">★</button></div>`).join('')}</div><div class="row">${btn('menu',t('Back','Geri'))}</div></div>`)}
// ------------------------------------------------ the character studio
let seat=0,part='kind';
function studio(){const p=PARTS.find(p=>p.k===part),L=LOOKS[seat];
  sheet(`<div class="card wide"><div class="row">${[0,1,2,3].map(i=>`<button class="seat" data-seat="${i}" aria-pressed="${seat===i}" style="--c:${COL[i]}">${i+1}</button>`).join('')}</div><canvas id="me" width="440" height="360"></canvas><div class="chips">${PARTS.map(q=>`<button data-part="${q.k}" aria-pressed="${part===q.k}">${q.n[TR?1:0]}</button>`).join('')}</div><div class="grid small">${p.v.map((v,j)=>`<div class="tile"><button data-wear="${j}" aria-pressed="${L[part]===j}"${open_(part,j)?'':' disabled'}${part==='tint'?` style="background:${v}"`:''}>${part==='tint'?'&nbsp;':open_(part,j)?`<b>${v}</b>`:'🔒'}</button></div>`).join('')}</div><div class="row">${btn('dice','🎲')}${btn('store','💾 '+PRE.length+'/10',undefined,PRE.length>=10?'disabled':'')}${PRE.map((_,j)=>`<button class="seat" data-pre="${j}">${j+1}</button>`).join('')}${PRE.length?btn('forget','🗑'):''}</div><div class="row">${btn('menu',t('Done','Tamam'))}</div></div>`)}
/** The chosen one, large and moving: it walks, hops and cheers. */
(function preview(now){const c=$('me');if(c){const g=c.getContext('2d'),s=now/1000,ph=(s%6)/2|0;g.clearRect(0,0,440,360);const x=220+(ph===0?Math.sin(s*3)*60:0),y=205-(ph===1?Math.abs(Math.sin(s*5))*50:0);g.save();g.translate(x,y);if(ph===2)g.rotate(Math.sin(s*8)*.18);figure(g,LOOKS[seat],COL[seat],0,0,95,ph===0?Math.cos(s*3)>0?0:Math.PI:Math.PI/2,s);g.restore()}requestAnimationFrame(preview)})(0);
document.addEventListener('click',e=>{const b=e.target.closest('button');if(!b||b.id==='bPause')return;beep(600,.04,.07);const a=b.dataset.a,d=b.dataset;
  if(d.k){D[d.k]=cl(D[d.k]+ +d.d,1,8);save();menu();return}
  if(d.cat){cat=d.cat;pick();return}
  if(d.fav){FAV=FAV.includes(d.fav)?FAV.filter(q=>q!==d.fav):FAV.concat(d.fav);keep();pick();return}
  if(d.seat){seat=+d.seat;studio();return}if(d.part){part=d.part;studio();return}
  if(d.wear){LOOKS[seat][part]=+d.wear;keep();studio();return}
  if(d.pre){LOOKS[seat]={...PRE[+d.pre]};keep();studio();return}
  if(d.one){if(Net_.role==='host')Net_.start(d.one);else match(d.one);return}
  if(a&&a.startsWith('cup')){D.rounds=+a.slice(3);save();menu()}
  else if(a==='bots'){D.bots^=1;save();menu()}else if(a==='level'){D.level=(D.level+1)%3;save();menu()}else if(a==='teams'){D.teams^=1;save();menu()}else if(a==='snd'){D.snd^=1;save();menu()}
  else if(a==='play')match();else if(a==='pick')pick();else if(a==='lucky')match(GAMES[Math.random()*GAMES.length|0].id);else if(a==='studio')studio();
  else if(a==='dice'){for(const p of PARTS){const l=p.v.map((_,j)=>j).filter(j=>open_(p.k,j));LOOKS[seat][p.k]=l[Math.random()*l.length|0]}keep();studio()}
  else if(a==='store'){PRE.push({...LOOKS[seat]});keep();studio()}else if(a==='forget'){PRE.pop();keep();studio()}
  else if(a==='menu'){Net_.role?Net_.wait():menu()}else if(a==='next'){next();Net_.tell()}else if(a==='again'){if(M.one){const o=M.one;match(o)}else match()}else if(a==='home')home();else if(a==='on'){phase=pause.was;sheet('')}else if(a==='skip'){M.round--;next()}
  else if(a==='net')Net_.menu();else if(a==='host'||a==='join')Net_.open(a);else if(a==='cast')Net_.start();else if(a==='room-pick')pick()});

// ------------------------------------------------ several phones
const Net_={role:'',room:null,seats:[],me:0,names:[],code:'',state:'',since:0,late:0,got:{},q:0,at:0,taps:0,sentTaps:'',
  name(i){return this.role&&this.names[i]?Net.nick(this.names[i]):M&&i>=M.h?'Bot '+(i+1):t('Player','Oyuncu')+' '+(i+1)},
  menu(){if(typeof Net==='undefined'||!Net.can()){sheet(`<div class="card"><p>${t('This phone cannot open a room.','Bu telefon oda açamıyor.')}</p><div class="row"><button class="btn" data-a="menu">${t('Back','Geri')}</button></div></div>`);return}
    sheet(`<div class="card"><h2>${t('Other phones','Başka telefonlar')}</h2><input id="nick" maxlength="14" placeholder="${t('Your name','Adın')}" value="${Net.nick(D.nick)}"><div class="row"><button class="btn go" data-a="host">${t('Open a room','Oda aç')}</button></div><input id="code" maxlength="12" autocapitalize="characters" placeholder="${t('Room code','Oda kodu')}"><div class="row"><button class="btn" data-a="join">${t('Join','Katıl')}</button><button class="btn" data-a="menu">${t('Back','Geri')}</button></div><p id="say"></p></div>`)},
  open(what){const nick=Net.nick($('nick').value)||t('Player','Oyuncu'),code=what==='host'?Net.fresh():Net.tidy($('code').value);if(code.length<Net.LEN){$('say').textContent=t('That is not a room code.','Bu bir oda kodu değil.');return}
    D.nick=nick;save();this.leave();this.role=what==='host'?'host':'guest';this.code=code;this.names=[nick];this.wait();
    const on={room:()=>{},knock:(id,name)=>{if(this.seats.length<7&&phase==='menu'){this.room.admit(id,true);this.seats=this.seats.filter(s=>s.id!==id).concat({id,nick:name,c:idle(),taps:0,seen:0});this.roster()}else this.room.admit(id,false)},
      msg:(id,m)=>this.take(id,m),live:(id,m)=>this.take(id,m),here:()=>{if(this.role==='host'&&phase==='menu')this.roster()},
      away:id=>{if(this.role!=='host')return;const s=this.seats.find(s=>s.id===id);if(!s)return;if(phase==='menu'){this.seats=this.seats.filter(q=>q!==s);this.roster()}else s.c=idle()},
      host:mine=>{if(!mine&&this.role==='host')home()},state:s=>{this.state=s;if(this.role==='guest'){if(s==='lost'&&phase!=='menu')home();else if(phase==='menu')this.wait()}}};
    Net.open({code,nick,host:what==='host',direct:true,secret:Math.random().toString(36).slice(2),on}).then(r=>{if(this.role&&this.code===code)this.room=r;else r.bye()}).catch(()=>{this.leave();this.menu()})},
  roster(){this.names=[D.nick,...this.seats.map(s=>s.nick)];this.room.all({k:'who',l:this.names});this.wait()},
  wait(){const host=this.role==='host';sheet(`<div class="card"><h2>${t('Room','Oda')} ${Net.show(this.code)}</h2><div class="rank">${this.names.map((n,i)=>`<div style="--c:${COL[i]}"><i></i><span>${Net.nick(n)}</span></div>`).join('')}</div><p>${host?t('The others write this code on their phones.','Diğerleri bu kodu kendi telefonlarına yazar.'):this.state==='ok'||this.state==='fast'?t('Waiting for the host.','Kurucu bekleniyor.'):t('Looking for the room…','Oda aranıyor…')}</p><div class="row">${host?`<button class="btn go" data-a="cast"${this.seats.length?'':' disabled'}>${t('Start','Başla')}</button><button class="btn" data-a="room-pick"${this.seats.length?'':' disabled'}>${t('One contest','Tek oyun')}</button>`:''}<button class="btn" data-a="home">${t('Leave','Çık')}</button></div></div>`)},
  start(one){if(!this.seats.length)return;this.room.shut=true;this.me=0;this.seats.forEach((s,k)=>s.i=k+1);match(one);this.tell()},
  leave(){const r=this.room;this.room=null;this.role='';this.seats=[];this.names=[];this.code='';this.me=0;this.at=0;if(r)r.bye()},
  input(i){const s=this.seats.find(s=>s.i===i);if(!s)return idle();const c={...s.c,press:s.taps!==s.seen};s.seen=s.taps;if(c.press)c.down=true;return c},
  pack(s){return{k:'s',q:++this.q,me:s.i,ph:phase,w:wait,g:G.id,n:M.n,h:M.h,r:M.round,of:M.rounds,one:M.one,sc:M.score,last:M.last,names:this.names,lk:LOOKS,S:phase==='score'?null:S}},
  /** Something that must arrive: the turn of a phase. */
  tell(){if(this.role!=='host'||!M)return;for(const s of this.seats)this.room.send(s.id,this.pack(s))},
  send(dt){if(this.role!=='host'||!this.room||!M||phase==='score'||phase==='menu')return;this.since+=dt;this.late+=dt;if(this.since<.066)return;this.since=0;const late=this.late>.3;if(late)this.late=0;for(const s of this.seats){if(!this.room.dart(s.id,this.pack(s))&&late)this.room.send(s.id,this.pack(s))}},
  guestStep(dt){if(!M||phase==='menu'||!this.room)return;const c=hand(this.me);if(this.late>.45)this.lk=LOOKS[0];if(c.press)this.taps++;this.since+=dt;this.late+=dt;const m={k:'in',x:Math.round(c.x*50)/50,y:Math.round(c.y*50)/50,d:c.down?1:0,n:this.taps,lk:this.lk},s=[m.x,m.y,m.d,m.n].join();if(s===this.sentTaps&&this.late<.5)return;if(this.since<.05&&!c.press)return;this.since=0;if(!this.room.dart(null,m)||c.press)this.room.send(null,m);this.sentTaps=s;this.late=0},
  take(id,m){if(!m||typeof m!=='object')return;
    if(this.role==='host'){const s=this.seats.find(s=>s.id===id);if(!s||m.k!=='in')return;if(m.lk)LOOKS[s.i||this.seats.indexOf(s)+1]=cleanLook(m.lk);const v=w=>Number.isFinite(w)?cl(w,-1,1):0;s.c={x:v(m.x),y:v(m.y),down:!!m.d,press:false};if(m.n>s.taps)s.taps=m.n;return}
    if(m.k==='who'&&Array.isArray(m.l)){this.names=m.l.slice(0,8).map(String);if(phase==='menu')this.wait();return}
    if(m.k!=='s'||!(m.q>this.at))return;this.at=m.q;const game=GAMES.find(q=>q.id===m.g);if(!game||!(m.n>=2&&m.n<=8))return;const fresh=!M||this.me!==m.me;this.me=cl(m.me|0,1,7);this.names=Array.isArray(m.names)?m.names.map(String):this.names;if(Array.isArray(m.lk))m.lk.slice(0,8).forEach((l,i)=>LOOKS[i]=cleanLook(l));
    M={n:m.n,h:cl(m.h|0,1,8),round:m.r,rounds:m.of,one:m.one,score:m.sc,last:m.last};G=game;wait=+m.w||0;if(fresh||!pads.length){phase='ready';sheet('');layout(1)}
    if(m.ph==='score'){if(phase!=='score'){phase='score';scores();beep(520,.12)}}else{if(!m.S)return;S=m.S;const was0=phase;phase=m.ph;if(was0!==phase)sheet(phase==='pause'?`<div class="card"><h2>${t('Paused','Mola')}</h2></div>`:'')}}};
menu();requestAnimationFrame(frame);
