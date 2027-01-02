'use strict';
/* The table of the contests: who plays, the controls at the edges, the keyboard and game pads, bots for the empty seats, the score over many rounds, and a room for several phones (../_net.js):
   the host plays the contest and sends its state; a guest sends only what its control does. */
const TR=(window.Lang?Lang.now||Lang.get&&Lang.get():navigator.language||'').toString().slice(0,2)==='tr';
const t=(en,tr)=>TR?tr:en;
const $=id=>document.getElementById(id);
const KEY='kose',D={v:1,humans:2,bots:1,rounds:10,snd:1,wins:0,matches:0,nick:'',level:1,teams:0,looks:'',presets:'',fav:'',played:'',xp:0,mode:0,auto:1,bg:0,three:0,sw:'',day:''};
try{const o=JSON.parse(localStorage.getItem(KEY)||'{}');for(const k in D)if(typeof o[k]===typeof D[k])D[k]=o[k]}catch(e){}
const save=()=>{try{localStorage.setItem(KEY,JSON.stringify(D))}catch(e){}};
D.humans=cl(D.humans|0,1,8);
const J=(s,d)=>{try{const o=JSON.parse(s);return o&&typeof o==='object'?o:d}catch(e){return d}};
const BASE=LOOKS.map(l=>({...l}));J(D.looks,[]).forEach&&J(D.looks,[]).forEach((l,i)=>{if(i<8)BASE[i]=cleanLook(l)});
let PRE=[].concat(J(D.presets,[])).slice(0,10).map(cleanLook),FAV=[].concat(J(D.fav,[])),PLAYED=J(D.played,{});
const keep=()=>{D.looks=JSON.stringify(BASE);D.presets=JSON.stringify(PRE);D.fav=JSON.stringify(FAV);D.played=JSON.stringify(PLAYED);save()};
const LEVELS=[t('Easy bots','Kolay bot'),t('Fair bots','Orta bot'),t('Hard bots','Zor bot')];
const CATS={all:t('All','Hepsi'),fav:'★',race:t('Races','Yarış'),jump:t('Jumping','Zıplama'),arena:t('Arena','Arena'),sport:t('Sport','Spor'),reflex:t('Reflex','Refleks'),mind:t('Puzzle','Zekâ'),table:t('Table','Masa'),ride:t('Vehicles','Araç'),beast:t('Animals','Hayvan'),art:t('Territory','Alan'),team:t('Together','Takım'),party:t('Party','Parti')};
/** What there is to wear opens with playing: every 40 points one more of each part. */
const open_=(k,j)=>j<3+Math.floor(D.xp/40);
document.documentElement.lang=TR?'tr':'en';document.title=t('Corner Clash','Köşe Kapışması');

let ac=null;const beep=(f,d=.09,v=.12,type='triangle')=>{if(!D.snd)return;try{ac=ac||new AudioContext;const o=ac.createOscillator(),g=ac.createGain();o.type=type;o.frequency.value=f;g.gain.setValueAtTime(v,ac.currentTime);g.gain.exponentialRampToValueAtTime(.001,ac.currentTime+d);o.connect(g).connect(ac.destination);o.start();o.stop(ac.currentTime+d)}catch(e){}};

// ------------------------------------------------ the match
let M=null,phase='menu',G=null,S=null,wait=0,order=[],In=[],keys=new Set(),pads=[],K=null,winAt=0,boardAt=0;
const idle=()=>({x:0,y:0,down:false,press:false});
const count=()=>{const h=Net_.role==='host'?Net_.seats.length+1:D.humans;return D.bots?Math.max(h,h>4?8:4):Math.max(2,h)};
const humans=()=>Net_.role==='host'?Net_.seats.length+1:D.humans;
/** What a contest puts on everybody when costumes are left to it. */
const DRESS={race:{hat:9},sport:{shirt:1},arena:{shirt:5},table:{shirt:7,hat:1},ride:{shirt:6,hat:5},mind:{extra:1}},COLD=['icerace','iceberg','downhill','curl','rush','hover'];
function dress(){for(let i=0;i<8;i++){const q=M&&M.who?M.who[i]:i,b=BASE[q===undefined?i:q];COL[i]=SEAT[q===undefined?i:q];NUM[i]=(q===undefined?i:q)+1;LOOKS[i]=D.auto&&G?{...b,...(DRESS[G.cat]||{}),...(COLD.includes(G.id)?{hat:10,shirt:1}:{}),...(G.dress||{})}:{...b}}}
let human=i=>M&&(M.who?M.who[i]<M.hh:i<M.h);
function match(one){K=null;const n=count();M={n,h:Math.min(n,humans()),teams:D.teams&&n%2===0&&!one?1:0,score:Array(n).fill(0),was:Array(n).fill(0),round:0,rounds:one?1:D.rounds,one:one||null,last:null};order=[];if(!one&&D.mode&&!Net_.role){knock();return}if(!Net_.role)layout([...Array(M.h).keys()]);else layout([Net_.me]);next()}
function choose(){if(!order.length)order=GAMES.map((g,i)=>i).sort(()=>Math.random()-.5);return GAMES[order.pop()]}
function next(){G=M.one?GAMES.find(g=>g.id===M.one):choose();begin()}
function begin(){S={t:0,done:0};G.init(S,M.n);M.round++;dress();phase='ready';wait=3.2;sheet('');botMem.length=0;In=Array.from({length:M.n},idle)}
function finish(){const r=G.rank(S,M.n),add=Array(M.n).fill(0);r.forEach((i,k)=>add[i]=Math.max(0,(M.n>4?5:M.n)-1-k));if(M.teams){const u=[0,0];add.forEach((v,i)=>u[i&1]+=v);add.forEach((v,i)=>add[i]=u[i&1])}
  PLAYED[G.id]=(PLAYED[G.id]||0)+1;D.xp+=2+(human(r[0])?4:0);keep();M.was=[...M.score];add.forEach((v,i)=>M.score[i]+=v);M.last={add,first:r[0],r};M.firsts=M.firsts||Array(M.n).fill(0);M.firsts[r[0]]++;{const w=M.who?M.who[r[0]]:r[0];SW[w]=(SW[w]||0)+1;D.sw=SW.join()}phase='win';winAt=performance.now();cheer();
  if(!K&&M.round>=M.rounds&&!M.one){D.matches++;if(by(M.n,i=>M.score[i])[0]===0)D.wins++;save()}Net_.tell();setTimeout(()=>{if(phase==='win'&&Net_.role!=='guest')board()},2900)}
const cheer=()=>[523,659,784,1047].forEach((f,i)=>setTimeout(()=>beep(f,.2,.13,'square'),i*110));
function board(){if(K){const w=M.who[M.last.first];K.r[K.k].won=w;K.k++;knockBoard();return}phase='score';boardAt=performance.now();scores();Net_.tell()}
const actions=b=>sheet(`<div class="low">${b}</div>`);
function scores(){if(!M||!M.last)return;const end=M.round>=M.rounds;actions(Net_.role==='guest'?`<span>${t('Waiting for the host.','Kurucu bekleniyor.')}</span>${btn('home',t('Leave','Çık'))}`:`<button class="btn go" data-a="${end?'again':'next'}">${end?t('Again','Bir daha'):t('Next','Sıradaki')}</button>${btn('home',t('Leave','Çık'))}`)}
// ------------------------------------------------ the knockout: two by two until one is left
function knock(){const h=Math.min(8,D.humans),n=h<=2&&!D.bots?2:h<=4?4:8,l=[...Array(n).keys()].sort(()=>Math.random()-.5),r=[];for(let i=0;i<n;i+=2)r.push({a:l[i],b:l[i+1]});K={n,h,r,k:0,first:n/2};for(let m=n/4,from=0;m>=1;m/=2){for(let i=0;i<m;i++)r.push({from:[from+i*2,from+i*2+1]});from+=m*2}layout([]);knockBoard()}
function knockBoard(){const q=K.r[K.k];if(q){if(q.from){q.a=K.r[q.from[0]].won;q.b=K.r[q.from[1]].won}}else{D.matches++;if(K.r.at(-1).won<K.h)D.wins++;save();cheer()}M={...M,who:null};G=null;dress();phase='tree';boardAt=performance.now();actions(q?`<button class="btn go" data-a="duel">${t('Next','Sıradaki')}</button>${btn('home',t('Leave','Çık'))}`:`<button class="btn go" data-a="again">${t('Again','Bir daha')}</button>${btn('home',t('Leave','Çık'))}`)}
function duel(){const q=K.r[K.k];M={n:2,h:2,hh:K.h,who:[q.a,q.b],teams:0,score:[0,0],was:[0,0],round:0,rounds:1,one:null,last:null};G=choose();
  if(q.a>=K.h&&q.b>=K.h){S={t:0,done:0};G.init(S,2);const p=[false,false];for(let k=0;k<60*G.t&&!S.done;k++){const I=p.map((v,i)=>{const c={...idle(),...G.bot(S,i,2)};c.down=!!c.down;c.press=c.down&&!v;p[i]=c.down;return c});G.step(S,1/60,I,2)}q.won=M.who[G.rank(S,2)[0]];K.k++;knockBoard();return}
  layout([0,1].filter(human));begin()}

// ------------------------------------------------ controls: one round button each, corners first
function layout(list){dress();const box=$('ctls');box.textContent='';pads=[];for(const i of list){const p={i,id:null,x:0,y:0,dx:0,dy:0,down:false,taps:0,seen:0};const e=document.createElement('div');e.className='ctl';e.style.setProperty('--c',COL[i]);e.style.setProperty('--d',shade(COL[i],.18));e.innerHTML=`<b>${NUM[i]}</b><i><u></u></i>`;box.append(e);p.e=e;pads.push(p);const knob=e.lastElementChild;
    e.addEventListener('pointerdown',v=>{v.preventDefault();if(p.id!==null)return;p.id=v.pointerId;e.setPointerCapture(v.pointerId);p.x=v.clientX;p.y=v.clientY;p.dx=p.dy=0;p.down=true;p.taps++;e.classList.add('in')});
    e.addEventListener('pointermove',v=>{if(v.pointerId!==p.id)return;let x=v.clientX-p.x,y=v.clientY-p.y;const l=Math.hypot(x,y),R0=44;if(l>R0){p.x+=x*(1-R0/l);p.y+=y*(1-R0/l);x*=R0/l;y*=R0/l}if(l<8){p.dx=p.dy=0}else{p.dx=x/R0;p.dy=y/R0}knob.style.transform=`translate(${x*.6}px,${y*.6}px)`});
    const up=v=>{if(v.pointerId!==p.id)return;p.id=null;p.down=false;p.dx=p.dy=0;knob.style.transform='';e.classList.remove('in')};e.addEventListener('pointerup',up);e.addEventListener('pointercancel',up)}
  fit()}
let view={x:0,y:0,s:1},W0=0,H0=0;
/* Where every seat plays from: the four corners for the first four, then the middles of the four edges, the long ones first. */
function fit(){const c=$('c'),d=Math.min(2,devicePixelRatio||1);W0=innerWidth;H0=innerHeight;c.width=W0*d;c.height=H0*d;const tall=H0>W0,n=pads.length,sh=Math.min(W0,H0),lg=Math.max(W0,H0),corner=['bl','tr','br','tl'],edge=tall?['b','t','l','r']:['l','r','b','t'];
  const DC=Math.round(cl(Math.min(sh/2.9,lg/4.2),78,150)),DE=Math.round(cl(Math.min(DC*.9,(sh-DC*2)*.96),58,120)),has={};
  pads.forEach((p,i)=>{const at=i<4?corner[i]:edge[i-4],s=p.e.style,D=i<4?DC:DE;has[at]=1;s.width=(i<4||at==='b'||at==='t'?D:D*.72)+'px';s.height=(i<4||at==='l'||at==='r'?D:D*.72)+'px';s.left=s.right=s.top=s.bottom='';s.translate='';
    if(at.includes('b'))s.bottom='0';if(at.includes('t'))s.top='0';if(at.includes('l'))s.left='0';if(at.includes('r'))s.right='0';if(i>=4){if(at==='t'||at==='b'){s.left='50%';s.translate='-50%'}else{s.top='50%';s.translate='0 -50%'}}p.e.className='ctl '+at+(i>=4?' mid':'')});
  // the field takes what is left between them: along the long way the corners keep their own room, a narrow shape lets it reach between
  const E=DE*.72,g4=8;let l=g4,r=g4,u=g4,o=g4;if(tall){if(n)o=DC+6;u=n>1?DC+6:64;if(has.l)l=E*.62;if(has.r)r=E*.62}else{if(n)l=DC+6;if(n>1)r=DC+6;else r=58;if(has.b)o=E*.7;if(has.t)u=E*.7}
  const box=[l,u,W0-l-r,H0-u-o];
  const s=Math.max(.1,Math.min(box[2],box[3])/W);view={s,x:box[0]+(box[2]-W*s)/2,y:box[1]+(box[3]-W*s)/2};
  const b=$('bPause').style;if(tall){b.left=(W0/2-23)+'px';b.top=has.t?`calc(${E+8}px + var(--T))`:'calc(8px + var(--T))';b.right=''}else{b.left='';b.right=(n>1?DC+8:8)+'px';b.top='8px'}}
addEventListener('resize',fit);fit();
const KEYS=[{KeyW:[0,-1],KeyS:[0,1],KeyA:[-1,0],KeyD:[1,0],b:['Space','KeyF','KeyE']},{ArrowUp:[0,-1],ArrowDown:[0,1],ArrowLeft:[-1,0],ArrowRight:[1,0],b:['Enter','ShiftRight','Period']}];
addEventListener('keydown',e=>{if(e.target.tagName==='INPUT')return;if(e.code==='Escape'||e.code==='KeyP'){pause();return}if(phase==='play'||phase==='ready'){e.preventDefault();if(!e.repeat){keys.add(e.code);KEYS.forEach((k,j)=>{if(k.b.includes(e.code))keys.add('tap'+j)})}}});
addEventListener('keyup',e=>keys.delete(e.code));addEventListener('blur',()=>keys.clear());
/** What the hands on this phone do now, for the seat [i]. */
const was={};
function hand(i){let x=0,y=0,down=false,tap=false;for(const p of pads)if(p.i===i){x+=p.dx;y+=p.dy;down=down||p.down;if(p.taps!==p.seen){p.seen=p.taps;tap=true}}
  const local=Net_.role?Net_.me:null,j=local===null?pads.length===1?pads[0].i===i?0:-1:i:i===local?0:-1;if(KEYS[j]){const K=KEYS[j];for(const c in K)if(c!=='b'&&keys.has(c)){x+=K[c][0];y+=K[c][1]}if(K.b.some(c=>keys.has(c)))down=true;if(keys.delete('tap'+j))tap=true;if(!Net_.role&&M&&pads.length===1&&j===0){const A=KEYS[1];for(const c in A)if(c!=='b'&&keys.has(c)){x+=A[c][0];y+=A[c][1]}if(A.b.some(c=>keys.has(c)))down=true;if(keys.delete('tap1'))tap=true}}
  const g=j>=0&&navigator.getGamepads&&navigator.getGamepads()[j];if(g&&g.connected){const ax=g.axes[0]||0,ay=g.axes[1]||0;if(Math.hypot(ax,ay)>.25){x+=ax;y+=ay}const d=!!(g.buttons[0]&&g.buttons[0].pressed);if(d){down=true;if(!was[j])tap=true}was[j]=d;if(g.buttons[9]&&g.buttons[9].pressed&&!was['s'+j])pause();was['s'+j]=!!(g.buttons[9]&&g.buttons[9].pressed)}
  const m=Math.hypot(x,y);if(m>1){x/=m;y/=m}return{x,y,down:down||tap,press:tap}}

/** A bot's hand, made slower and clumsier on easy, quicker to turn on hard. */
const botMem=[];
function botHand(i,dt,was0){const m=botMem[i]||(botMem[i]={t:0,c:idle(),x:0,y:0}),lv=D.level;m.t-=dt;if(m.t<=0||lv===2){const c={...idle(),...G.bot(S,i,M.n)};if(lv===0){c.x=c.x*.75+(Math.random()-.5)*.6;c.y=c.y*.75+(Math.random()-.5)*.6;if(Math.random()<.25)c.down=false}m.c=c;m.t=lv===0?.12+Math.random()*.16:lv===1?.04:0}const c={...m.c};c.down=!!c.down;c.press=c.down&&!was0;return c}
// ------------------------------------------------ time
function step(dt){if(phase==='ready'){const a=Math.ceil(wait);wait-=dt;if(Math.ceil(wait)!==a&&wait>0)beep(440);if(wait<=0){phase='play';goAt=performance.now();beep(880,.16);In.forEach(c=>c.down=false);pads.forEach(p=>p.seen=p.taps);keys.forEach(k=>{if(k.startsWith('tap'))keys.delete(k)})}return}
  if(phase!=='play')return;for(let i=0;i<M.n;i++){const was0=In[i].down;let c;if(Net_.role==='host'&&i>0&&i<M.h)c=Net_.input(i);else if(human(i)){c=hand(i)}else{c=botHand(i,dt,was0)}In[i]=c}
  G.step(S,dt,In,M.n);if(In.some((c,i)=>c.press&&human(i)))beep(300,.04,.05);if(S.done||S.t>=G.t)finish()}
const g=$('c').getContext('2d');
// ------------------------------------------------ the picture: what lies behind, the contest, the banners, the boards
const lean=[0,0];addEventListener('deviceorientation',e=>{lean[0]+=(cl((e.gamma||0)/30,-1,1)-lean[0])*.1;lean[1]+=(cl(((e.beta||45)-45)/30,-1,1)-lean[1])*.1});
const MARKS=['★','●','♦','✚','▲','⚡'];
/** The wall behind everything: two layers of marks that slide at their own speed as the phone is tilted. */
const BG=[['#4a35a8','#241a62'],['#000000','#000000'],['#2f4fc0','#172a74'],['#1f8f7a','#0e4a44'],['#3a9a3a','#1a5224'],['#d8662c','#7a2c14'],['#c0357a','#611a4a'],['#3b4152','#1c2029']];
function tone(){const[a,b]=BG[D.bg]||BG[0],s=document.documentElement.style;s.setProperty('--bg',b);s.setProperty('--card',D.bg===1?'#14141a':shade(a,-.06));s.setProperty('--well',D.bg===1?'#24242e':shade(b,-.05));s.setProperty('--tile',D.bg===1?'#33333f':shade(a,-.2))}
function wall(a=(BG[D.bg]||BG[0])[0],b=(BG[D.bg]||BG[0])[1]){const now=performance.now()/1000,q=g.createLinearGradient(0,0,0,H0);q.addColorStop(0,a);q.addColorStop(1,b);g.fillStyle=q;g.fillRect(0,0,W0,H0);g.textAlign='center';g.textBaseline='middle';for(const[st,sp,al,sz]of[[92,7,.07,30],[150,15,.1,58]]){g.font='900 '+sz+'px system-ui';g.fillStyle='#fff';g.globalAlpha=al;const ox=(now*sp+lean[0]*sp*3)%st,oy=(now*sp*.6+lean[1]*sp*3)%st;for(let i=-1;i<W0/st+1;i++)for(let j=-1;j<H0/st+1;j++){g.save();g.translate(i*st+ox+(j&1)*st/2,j*st+oy);g.rotate(.3*Math.sin(i*3+j*5));g.fillText(MARKS[((i*5+j*3)%6+6)%6],0,0);g.restore()}}g.globalAlpha=1}
function wrap(s,y,size,w){g.font='900 '+size+'px system-ui,sans-serif';let l='';const out=[];for(const word of s.split(' ')){const q=l?l+' '+word:word;if(g.measureText(q).width>w&&l){out.push(l);l=word}else l=q}out.push(l);out.forEach((q,i)=>text(g,q,MID,y+i*size*1.2,size))}
/** Letters as stickers on a bow, each with a hop of its own. */
function banner(s,x,y,size,f,age,bow=.5){const l=[...s],wd=l.map(c=>{g.font='900 '+size+'px system-ui';return Math.max(size*.34,g.measureText(c).width+size*.05)}),tot=wd.reduce((a,b)=>a+b,0);let u=-tot/2;for(const pass of[0,1]){u=-tot/2;l.forEach((c,i)=>{const m=u+wd[i]/2,k=m/(tot/2||1),p=cl((age-i*.045)*4,0,1),e=p<1?1+Math.sin(p*Math.PI)*.5:1;g.save();g.translate(x+m,y+k*k*size*bow*.5-(p<1?(1-p)*60:0));g.rotate(k*bow*.35);g.scale(p*e,p*e);g.font='900 '+size+'px "Arial Rounded MT Bold",ui-rounded,system-ui';g.textAlign='center';g.textBaseline='middle';g.lineJoin='round';if(!pass){g.lineWidth=size*.44;g.strokeStyle=INKC;g.strokeText(c,0,size*.05)}else{g.lineWidth=size*.2;g.strokeStyle='#fff';g.strokeText(c,0,0);g.fillStyle=f;g.fillText(c,0,0);g.save();g.beginPath();g.rect(-size,size*.08,size*2,size*.6);g.clip();g.fillStyle=shade(f,.17);g.fillText(c,0,0);g.restore()}g.restore();u+=wd[i]})}}
const rays=(x,y,r,c,sp=.3)=>{g.save();g.translate(x,y);g.rotate(performance.now()/1000*sp);g.fillStyle=c;for(let i=0;i<12;i++){g.rotate(TAU/12);g.beginPath();g.moveTo(0,0);g.lineTo(r,-r*.13);g.lineTo(r,r*.13);g.fill()}g.restore()};
function confetti(age,w,h){for(let i=0;i<70;i++){const x=(i*137.5%w)+Math.sin(age*2+i)*24,y=((i*71%h)+age*(150+i%5*45))%(h+60)-30;g.save();g.translate(x,y);g.rotate(age*(2+i%4)+i);g.fillStyle=SEAT[i%8];g.fillRect(-7,-4,14,9);g.restore()}}
/** A cup of our own: two ears, a star, a dark foot. */
function cup(x,y,s,f='#ffcf3a'){const d=shade(f,.22);g.save();g.translate(x,y);g.scale(s,s);g.lineJoin='round';for(const q of[-1,1])curve(g,q*38,-28,20,0,TAU,INKC,20),curve(g,q*38,-28,20,0,TAU,f,9);g.beginPath();g.moveTo(-42,-58);g.lineTo(42,-58);g.quadraticCurveTo(42,6,8,14);g.lineTo(10,34);g.lineTo(-10,34);g.lineTo(-8,14);g.quadraticCurveTo(-42,6,-42,-58);g.closePath();inked(g,12);g.fillStyle=f;g.fill();g.save();g.clip();g.fillStyle=d;g.fillRect(12,-70,40,120);g.fillStyle='#ffffff88';g.fillRect(-32,-70,9,80);g.restore();box(g,-50,-66,100,14,f,7);box(g,-32,34,64,20,'#2b2d44',5);g.beginPath();for(let j=0;j<10;j++){const q=j/10*TAU-Math.PI/2,w=j&1?7:16;g.lineTo(Math.cos(q)*w,-24+Math.sin(q)*w)}g.closePath();g.fillStyle='#fff';g.fill();g.restore()}
const isSide=()=>pads.length>1&&!Net_.role&&H0>W0;
function winScene(){const age=(performance.now()-winAt)/1000,i=M.last.first,c=COL[i],s=Math.min(W0,H0)/1000,k=cl(age*3,0,1),e=1-(1-k)**3;g.globalAlpha=.94*k;wall(shade(c,.05),shade(c,.45));g.globalAlpha=1;g.save();g.translate(W0/2,H0/2);rays(0,40*s,Math.max(W0,H0),'#ffffff26');g.scale(s*e,s*e);
  const o=M.last.r||by(M.n,j=>M.last.add[j]);o.slice(1,8).forEach((j,q)=>{const n=o.length-1,x=(q-(n-1)/2)*(840/Math.max(4,n));figure(g,LOOKS[j],COL[j],x,400,Math.min(70,300/n),null,age+j,'sad')});
  const hop=Math.abs(Math.sin(age*5))*36;if(!(D.three&&stage(i,age))){figure(g,LOOKS[i],c,0,130-hop,175,null,age,'lift');cup(0,-150-hop,1.3)}g.restore();const word=M.teams||K&&0?t('WINNERS!','KAZANANLAR!'):t('WINNER!','KAZANDI!');banner(word,W0/2,H0/2-400*s-20,Math.min(W0*.15,H0*.11),shade(c,-.12),age);if(isSide()){g.save();g.translate(W0/2,H0);g.scale(1,1);g.restore()}confetti(age,W0,H0)}
/** The winner in the round, on a drum, the cup over its head. */
function stage(i,age){g.restore();g.save();const q=Math.min(W0*.9,H0*.56);const ok=Solid.scene(g,(c,d)=>{c.fillStyle='#0000';disc(c,500,560,250,'#3a2f78');disc(c,500,560,225,'#ffcf3a');d.man(c,LOOKS[i],COL[i],500,500,165,Math.PI/2+Math.sin(age*1.3)*.5,'lift')},{bare:1,el:.3,box:[(W0-q)/2,H0*.5-q*.42,q,q]});g.translate(W0/2,H0/2);const s=Math.min(W0,H0)/1000;g.scale(s,s);return ok}
/** The table of the cup: everybody runs a lane towards the cup, as far as their points. */
function boardScene(){const age=(performance.now()-boardAt)/1000,end=M.round>=M.rounds;wall();const s=Math.min(W0/1000,(H0-110)/1000);g.save();g.translate((W0-1000*s)/2,Math.max(8,(H0-110-1000*s)/2));g.scale(s,s);banner(M.one?G.n[TR?1:0]:end?t('FINAL','SON DURUM'):t('ROUND ','TUR ')+M.round+'/'+M.rounds,MID,90,92,'#ffcf3a',age,.35);
  if(end&&!M.one){podium(by(M.n,i=>M.score[i]),age);g.restore();confetti(age,W0,H0);return}
  const n=M.n,h=Math.min(190,770/n),y0=200+(770-h*n)/2,top=Math.max(6,(M.n>4?4:M.n-1)*(M.one?1:M.rounds)*.62,...M.score),u=cl((age-.5)*1.1,0,1),ee=u*u*(3-2*u);for(let i=0;i<n;i++){const y=y0+i*h,v=M.was[i]+(M.score[i]-M.was[i])*ee,x=110+v/top*640;box(g,20,y+8,960,h-16,shade(COL[i],.3),24);g.save();g.beginPath();g.roundRect(20,y+8,960,h-16,24);g.clip();g.fillStyle=COL[i];g.fillRect(20,y,x,h);g.fillStyle='#ffffff22';for(let q=0;q<22;q++){g.save();g.translate(q*52-(u<1&&M.last.add[i]?age*200%52:0),y);g.transform(1,0,-.4,1,0,0);g.fillRect(0,0,20,h);g.restore()}g.restore();figure(g,LOOKS[i],COL[i],x,y+h*.54,h*.34,0,age+i,i===M.last.first&&u>=1?'win':'');cup(900,y+h*.52,h/170);text(g,''+Math.round(v),830,y+h/2,h*.4,'#fff','right');if(M.last.add[i]&&u<1)text(g,'+'+M.last.add[i],x,y+h*.2-20*u,h*.34,'#ffcf4d')}g.restore()}
function podium(o,age){rays(MID,470,620,'#ffffff18');[[1,250,620,'#cfd6e4'],[0,500,500,'#ffcf3a'],[2,750,690,'#e0955a']].forEach(([k,x,y,f])=>{if(o[k]===undefined)return;const p=cl((age-.3-(2-k)*.35)*2.4,0,1),yy=1040-(1040-y)*(1-(1-p)**3);box(g,x-115,yy,230,1000-yy+40,f,16);text(g,''+(k+1),x,yy+90,110);if(M.score.length>o[k]&&!K){text(g,''+M.score[o[k]],x,yy+185,50,'#fff');if(M.firsts)text(g,'🏆 '+M.firsts[o[k]],x,yy+250,34)};figure(g,LOOKS[o[k]],COL[o[k]],x,yy-95,k?88:112,null,age+k,k?'':'lift')});o.slice(3).forEach((i,k)=>figure(g,LOOKS[i],COL[i],k%2?945-(k>>1)*70:55+(k>>1)*70,940,42,null,age+i,'sad'));cup(500,500-95-112*1.42,.78)}
/** The tree of the knockout. */
function treeScene(){const age=(performance.now()-boardAt)/1000;wall();const s=Math.min(W0/1000,(H0-110)/1000);g.save();g.translate((W0-1000*s)/2,Math.max(8,(H0-110-1000*s)/2));g.scale(s,s);banner(K.k>=K.r.length?t('CHAMPION!','ŞAMPİYON!'):t('KNOCKOUT','ELEMELER'),MID,90,92,'#ffcf3a',age,.35);
  if(K.k>=K.r.length){const w=K.r.at(-1),semi=K.r.length>2?K.r.slice(-3,-1).map(q=>q.won===q.a?q.b:q.a):[];podium([w.won,w.won===w.a?w.b:w.a,...semi],age);g.restore();confetti(age,W0,H0);return}
  const cols=Math.log2(K.n),pos=[];let k=0;for(let c=0;c<cols;c++){const m=K.n>>(c+1);for(let i=0;i<m;i++,k++)pos[k]=[130+c*(740/cols),190+(i+.5)*(780/m),780/m]}pos.forEach(([x,y,sp],k)=>{const q=K.r[k],hh=Math.min(95,sp*.25),nx=pos.findIndex((_,j)=>K.r[j].from&&K.r[j].from.includes(k));g.lineCap='round';const line=(f,w)=>{g.strokeStyle=f;g.lineWidth=w;g.beginPath();for(const d of[-hh,hh]){g.moveTo(x+40,y+d);g.lineTo(x+95,y+d);g.lineTo(x+95,y)}const to=nx>=0?[pos[nx][0],pos[nx][1]+(K.r[nx].from[0]===k?-1:1)*Math.min(95,pos[nx][2]*.25)]:[x+170,y];g.lineTo(x+130,y);g.lineTo(x+130,to[1]);g.lineTo(to[0]-20,to[1]);g.stroke()};line(INKC,24);line(q.won!==undefined?SEAT[q.won]:'#7a6ad8',11)});
  pos.forEach(([x,y,sp],k)=>{const q=K.r[k],hh=Math.min(95,sp*.25),r=Math.min(52,hh*.62);[[q.a,-hh],[q.b,hh]].forEach(([i,d])=>{disc(g,x,y+d,r*1.35,i===undefined?'#4a3aa0':shade(SEAT[i],.25));if(i!==undefined)figure(g,BASE[i],SEAT[i],x,y+d,r,null,age+i,q.won===undefined?k===K.k?'win':'':q.won===i?'':'sad');else text(g,'?',x,y+d,r)})});cup(930,pos.at(-1)[1],.95);g.restore()}
function draw(){$('ctls').hidden=!(phase==='play'||phase==='ready');const d=$('c').width/W0;g.setTransform(d,0,0,d,0,0);if(phase==='win'&&performance.now()-winAt>450){winScene();return}if(phase==='score'&&M&&M.last){boardScene();return}if(phase==='tree'){treeScene();return}
  if(!S||phase==='menu'){wall();const n=W0>H0?6:4;for(let i=0;i<n;i++)figure(g,BASE[i],SEAT[i],W0*(i+.5)/n,H0-Math.min(60,W0*.09),Math.min(64,W0*.1),null,performance.now()/1000+i,i===(performance.now()/2500|0)%n?'win':'');return}
  wall();const solid=D.three&&Solid.frame(g,G,S,M.n),now=performance.now()/1000;g.save();g.translate(view.x,view.y);g.scale(view.s,view.s);if(!solid){g.fillStyle='#0005';g.beginPath();g.roundRect(lean[0]*8+6,16+lean[1]*8,W,W,34);g.fill();g.save();g.beginPath();g.rect(-20,-60,W+40,W+120);g.clip();G.draw(g,S,M.n);g.restore()}
  if(phase==='ready'){g.fillStyle='#0b0d2299';g.beginPath();g.roundRect(0,0,W,W,30);g.fill();const age=3.2-wait;banner(G.n[TR?1:0],MID,250,Math.min(110,1500/G.n[TR?1:0].length),'#ffcf3a',age,.35);wrap(G.d[TR?1:0],400,42,820);const c=Math.max(1,Math.ceil(wait)),f=1-(wait%1);g.save();g.translate(MID,650);g.scale(1+.5*(1-f)**3,1+.5*(1-f)**3);text(g,''+c,0,0,190,['#39c34a','#ffc21a','#ff4a3a'][cl(c,1,3)-1]);g.restore();M.n<=8&&[...Array(M.n).keys()].forEach(i=>figure(g,LOOKS[i],COL[i],MID+(i-(M.n-1)/2)*(860/Math.max(4,M.n)),870,Math.min(62,360/M.n),null,age+i,Math.floor(now*2+i)%3?'':'win'))}
  else if(phase==='play'&&goAt&&performance.now()-goAt<900){const a=(performance.now()-goAt)/1000;g.globalAlpha=cl((.9-a)*4,0,1);banner(t('START!','BAŞLA!'),MID,MID,170,'#39c34a',a*2,.4);g.globalAlpha=1}
  if(phase==='play'&&G.t-S.t<5&&G.t-S.t>0)text(g,''+Math.ceil(G.t-S.t),MID,120,90,'#ff6a5a');g.restore()}
let goAt=0;
// ------------------------------------------------ small pictures of the contests, taken from the contests themselves
const THUMB={};let want=[];
function thumb(id){if(THUMB[id])return THUMB[id];const q=GAMES.find(g=>g.id===id),c=document.createElement('canvas');c.width=c.height=220;const x=c.getContext('2d'),T={t:0,done:0},p=[false,false,false,false],G0=G;try{const hold=[...COL];for(let i=0;i<8;i++){COL[i]=SEAT[i];LOOKS[i]={...BASE[i],...(DRESS[q.cat]||{}),...(q.dress||{})}}q.init(T,4);for(let k=0;k<200&&!T.done;k++)q.step(T,1/60,p.map((v,i)=>{const z={...idle(),...q.bot(T,i,4)};z.down=!!z.down;z.press=z.down&&!v;p[i]=z.down;return z}),4);x.scale(.22,.22);q.draw(x,T,4);hold.forEach((v,i)=>COL[i]=v)}catch(e){}THUMB[id]=c.toDataURL('image/webp',.8);dress();return THUMB[id]}
function thumbs(){const l=[...document.querySelectorAll('[data-th]')],o=new IntersectionObserver(v=>v.forEach(e=>{if(e.isIntersecting&&e.target.dataset.th){want.push(e.target);o.unobserve(e.target)}}),{root:$('sheet'),rootMargin:'200px'});l.forEach(e=>o.observe(e))}
setInterval(()=>{const e=want.shift();if(e&&e.isConnected)e.style.backgroundImage=`url(${thumb(e.dataset.th)})`},24);
let last=performance.now();
function frame(now){const real=Math.min(.1,(now-last)/1000);last=now;if(Net_.role!=='guest')step(real);else Net_.guestStep(real);Net_.send(real);draw();requestAnimationFrame(frame)}
function pause(){if(phase!=='play'&&phase!=='ready'||Net_.role==='guest')return;const was0=phase;phase='pause';sheet(`<div class="card"><h2>${t('Paused','Mola')}</h2><div class="row"><button class="btn go" data-a="on">${t('Carry on','Devam')}</button><button class="btn" data-a="skip">${t('Skip','Atla')}</button><button class="btn" data-a="home">${t('Leave','Çık')}</button></div></div>`);pause.was=was0}
document.addEventListener('visibilitychange',()=>{if(document.hidden&&!Net_.role)pause()});
$('bPause').textContent='II';$('bPause').setAttribute('aria-label',t('Pause','Duraklat'));$('bPause').onclick=pause;

// ------------------------------------------------ pages
function sheet(h){$('sheet').innerHTML=h;$('bPause').hidden=!!h||phase==='menu'}
function home(){Net_.leave();phase='menu';M=S=G=null;$('ctls').textContent='';pads=[];menu()}
const btn=(a,label,on,extra='')=>`<button class="btn" data-a="${a}"${on===undefined?'':` aria-pressed="${!!on}"`} ${extra}>${label}</button>`;
const SW=(D.sw||'').split(',').map(v=>+v||0);tone();
const step_=(k,v,label,lo,hi)=>`<div class="step"><button data-k="${k}" data-d="-1" aria-label="−"${v<=lo?' disabled':''}>−</button><span><small>${label}</small><b>${v}</b></span><button data-k="${k}" data-d="1" aria-label="+"${v>=hi?' disabled':''}>+</button></div>`;
function menu(){sheet(`<div class="hub"><div class="top"><button class="rnd" data-a="set" aria-label="${t('Settings','Ayarlar')}">⚙</button><button class="rnd" data-a="stats" aria-label="${t('Statistics','İstatistik')}">📊</button></div><h1>${t('Corner<em>Clash</em>','Köşe<em>Kapışması</em>')}</h1>
  <div class="panel"><div class="row">${step_('humans',D.humans,t('Players','Oyuncu'),1,8)}</div><div class="row">${[5,10,20].map(v=>btn('cup'+v,'🏆 '+v,!D.mode&&D.rounds===v)).join('')}${btn('knock','⚔ '+t('Knockout','Eleme'),D.mode)}</div><div class="row two"><button data-a="flat" aria-pressed="${!D.three}">2D</button><button data-a="solid" aria-pressed="${!!D.three}">3D</button></div><div class="row"><button class="btn go" data-a="play">${t('Start','Başla')}</button></div></div>
  <div class="tiles"><button class="big" data-a="pick" style="--t:#22c3dd"><i>🎮</i>${t('Games','Oyunlar')}<small>${GAMES.length}</small></button><button class="big" data-a="studio" style="--t:#ff62b0"><canvas id="mini" width="160" height="120"></canvas>${t('Characters','Karakterler')}</button><button class="big" data-a="lucky" style="--t:#ff8a1f"><i>🎲</i>${t('Any one','Rastgele')}</button><button class="big" data-a="net" style="--t:#3fce50"><i>📶</i>${t('Other phones','Başka telefonlar')}</button></div></div>`);const c=$('mini');if(c)[0,1].forEach(i=>figure(c.getContext('2d'),BASE[i],SEAT[i],46+i*68,64,42,null,1,'win'))}
function setup(){sheet(`<div class="card"><div class="row">${btn('bots',t('Bots join','Botlar katılır'),D.bots)}${btn('level',LEVELS[D.level])}</div><div class="row">${btn('teams',t('Two teams','İki takım'),D.teams)}${btn('auto',t('Costumes','Kostümler'),D.auto)}${btn('snd','♪',D.snd,`aria-label="${t('Sound','Ses')}"`)}</div><div class="row">${BG.map((c,i)=>`<button class="seat" data-bg="${i}" aria-pressed="${D.bg===i}" style="--c:${c[0]}" aria-label="${i+1}"></button>`).join('')}</div><div class="row">${btn('menu',t('Done','Tamam'))}</div></div>`)}
function stats(){const top=by(8,i=>SW[i]||0).filter(i=>SW[i]),most=Object.entries(PLAYED).sort((a,b)=>b[1]-a[1]).slice(0,6),all=Object.values(PLAYED).reduce((a,b)=>a+b,0),q=Math.max(1,...SW);sheet(`<div class="card wide"><div class="nums"><div><b>${all}</b>${t('Games','Oyun')}</div><div><b>${Object.keys(PLAYED).length}/${GAMES.length}</b>${t('Tried','Denenen')}</div><div><b>${D.wins}/${D.matches}</b>${t('Cups','Kupa')}</div><div><b>${D.xp}</b>★</div></div>${top.map(i=>`<div class="bar"><canvas width="88" height="88" data-face="${i}"></canvas><span><i style="width:${SW[i]/q*100}%;background:${SEAT[i]}"></i></span><b>${SW[i]}</b></div>`).join('')}<div class="grid">${most.map(([id,v])=>{const g=GAMES.find(g=>g.id===id);return g?`<div class="tile"><button data-one="${id}"><b data-th="${id}"></b><span>${g.n[TR?1:0]} · ${v}</span></button></div>`:''}).join('')}</div><div class="row">${btn('menu',t('Back','Geri'))}</div></div>`);document.querySelectorAll('[data-face]').forEach(c=>{const i=+c.dataset.face;figure(c.getContext('2d'),BASE[i],SEAT[i],44,48,30,null,1,i===top[0]?'win':'')});thumbs()}
let cat='all';
function pick(){const have=new Set(GAMES.map(g=>g.cat)),l=GAMES.filter(g=>cat==='all'||(cat==='fav'?FAV.includes(g.id):g.cat===cat));
  sheet(`<div class="card wide"><div class="chips">${Object.entries(CATS).filter(([k])=>k==='all'||k==='fav'||have.has(k)).map(([k,v])=>`<button data-cat="${k}" aria-pressed="${cat===k}">${v}</button>`).join('')}</div><div class="grid">${l.map(q=>`<div class="tile"><button data-one="${q.id}"><b data-th="${q.id}"></b><span>${q.n[TR?1:0]}</span></button><button class="star" data-fav="${q.id}" aria-pressed="${FAV.includes(q.id)}" aria-label="★">★</button></div>`).join('')}</div><div class="row">${btn('menu',t('Back','Geri'))}</div></div>`);thumbs()}
// ------------------------------------------------ the character studio
let seat=0,part='kind';
function studio(){const p=PARTS.find(p=>p.k===part),L=BASE[seat];
  sheet(`<div class="card wide"><div class="row">${[0,1,2,3,4,5,6,7].map(i=>`<button class="seat" data-seat="${i}" aria-pressed="${seat===i}" style="--c:${SEAT[i]}">${i+1}</button>`).join('')}</div><canvas id="me" width="440" height="360"></canvas><div class="chips">${PARTS.map(q=>`<button data-part="${q.k}" aria-pressed="${part===q.k}">${q.n[TR?1:0]}</button>`).join('')}</div><div class="grid small">${p.v.map((v,j)=>`<div class="tile"><button data-wear="${j}" aria-pressed="${L[part]===j}"${open_(part,j)?'':' disabled'}${part==='tint'?` style="background:${v}"`:''}>${part==='tint'?'&nbsp;':`<canvas width="150" height="150" data-try="${j}"></canvas>${open_(part,j)?'':'<em>🔒</em>'}`}</button></div>`).join('')}</div><div class="row">${btn('dice','🎲')}${btn('store','💾 '+PRE.length+'/10',undefined,PRE.length>=10?'disabled':'')}${PRE.map((_,j)=>`<button class="seat" data-pre="${j}">${j+1}</button>`).join('')}${PRE.length?btn('forget','🗑'):''}</div><div class="row">${btn('menu',t('Done','Tamam'))}</div></div>`);document.querySelectorAll('[data-try]').forEach(c=>{const o={...L,[part]:+c.dataset.try,pet:part==='pet'?+c.dataset.try:0};figure(c.getContext('2d'),o,SEAT[seat],part==='pet'?88:75,88,46,null,1)})}
/** The chosen one, large and moving: it walks, hops and cheers. */
(function preview(now){const c=$('me');if(c){const g=c.getContext('2d'),s=now/1000,ph=(s%12)/3|0;g.clearRect(0,0,440,360);g.save();g.translate(220,210);figure(g,BASE[seat],SEAT[seat],ph===1?Math.sin(s*2.2)*110:0,0,112,ph===1?Math.cos(s*2.2)>0?0:Math.PI:null,s,['','','win','lift'][ph]);g.restore()}requestAnimationFrame(preview)})(0);
document.addEventListener('click',e=>{const b=e.target.closest('button');if(!b||b.id==='bPause')return;beep(600,.04,.07);const a=b.dataset.a,d=b.dataset;
  if(d.k){D[d.k]=cl(D[d.k]+ +d.d,1,8);save();menu();return}
  if(d.bg){D.bg=+d.bg;save();tone();setup();return}
  if(d.cat){cat=d.cat;pick();return}
  if(d.fav){FAV=FAV.includes(d.fav)?FAV.filter(q=>q!==d.fav):FAV.concat(d.fav);keep();pick();return}
  if(d.seat){seat=+d.seat;studio();return}if(d.part){part=d.part;studio();return}
  if(d.wear){BASE[seat][part]=+d.wear;keep();studio();return}
  if(d.pre){BASE[seat]={...PRE[+d.pre]};keep();studio();return}
  if(d.one){if(Net_.role==='host')Net_.start(d.one);else match(d.one);return}
  if(a&&a.startsWith('cup')){D.rounds=+a.slice(3);D.mode=0;save();menu()}
  else if(a==='bots'){D.bots^=1;save();setup()}else if(a==='level'){D.level=(D.level+1)%3;save();setup()}else if(a==='knock'){D.mode^=1;save();menu()}else if(a==='set')setup();else if(a==='flat'||a==='solid'){D.three=a==='solid'?1:0;save();menu()}else if(a==='stats')stats();else if(a==='auto'){D.auto^=1;save();setup()}else if(a==='duel')duel();
  else if(a==='teams'){D.teams^=1;save();setup()}else if(a==='snd'){D.snd^=1;save();setup()}
  else if(a==='play')match();else if(a==='pick')pick();else if(a==='lucky')match(GAMES[Math.random()*GAMES.length|0].id);else if(a==='studio')studio();
  else if(a==='dice'){for(const p of PARTS){const l=p.v.map((_,j)=>j).filter(j=>open_(p.k,j));BASE[seat][p.k]=l[Math.random()*l.length|0]}keep();studio()}
  else if(a==='store'){PRE.push({...BASE[seat]});keep();studio()}else if(a==='forget'){PRE.pop();keep();studio()}
  else if(a==='menu'){Net_.role?Net_.wait():menu()}else if(a==='next'){next();Net_.tell()}else if(a==='again'){if(M.one){const o=M.one;match(o)}else match()}else if(a==='home')home();else if(a==='on'){phase=pause.was;sheet('')}else if(a==='skip'){M.round--;if(K){G=choose();begin()}else next()}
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
  pack(s){return{k:'s',q:++this.q,me:s.i,ph:phase,w:wait,g:G.id,n:M.n,h:M.h,r:M.round,of:M.rounds,one:M.one,sc:M.score,last:M.last,names:this.names,lk:LOOKS,was:M.was,S:phase==='score'?null:S}},
  /** Something that must arrive: the turn of a phase. */
  tell(){if(this.role!=='host'||!M)return;for(const s of this.seats)this.room.send(s.id,this.pack(s))},
  send(dt){if(this.role!=='host'||!this.room||!M||phase==='score'||phase==='menu')return;this.since+=dt;this.late+=dt;if(this.since<.066)return;this.since=0;const late=this.late>.3;if(late)this.late=0;for(const s of this.seats){if(!this.room.dart(s.id,this.pack(s))&&late)this.room.send(s.id,this.pack(s))}},
  guestStep(dt){if(!M||phase==='menu'||!this.room)return;const c=hand(this.me);if(this.late>.45)this.lk=BASE[0];if(c.press)this.taps++;this.since+=dt;this.late+=dt;const m={k:'in',x:Math.round(c.x*50)/50,y:Math.round(c.y*50)/50,d:c.down?1:0,n:this.taps,lk:this.lk},s=[m.x,m.y,m.d,m.n].join();if(s===this.sentTaps&&this.late<.5)return;if(this.since<.05&&!c.press)return;this.since=0;if(!this.room.dart(null,m)||c.press)this.room.send(null,m);this.sentTaps=s;this.late=0},
  take(id,m){if(!m||typeof m!=='object')return;
    if(this.role==='host'){const s=this.seats.find(s=>s.id===id);if(!s||m.k!=='in')return;if(m.lk)BASE[s.i||this.seats.indexOf(s)+1]=cleanLook(m.lk);const v=w=>Number.isFinite(w)?cl(w,-1,1):0;s.c={x:v(m.x),y:v(m.y),down:!!m.d,press:false};if(m.n>s.taps)s.taps=m.n;return}
    if(m.k==='who'&&Array.isArray(m.l)){this.names=m.l.slice(0,8).map(String);if(phase==='menu')this.wait();return}
    if(m.k!=='s'||!(m.q>this.at))return;this.at=m.q;const game=GAMES.find(q=>q.id===m.g);if(!game||!(m.n>=2&&m.n<=8))return;const fresh=!M||this.me!==m.me;this.me=cl(m.me|0,1,7);this.names=Array.isArray(m.names)?m.names.map(String):this.names;if(Array.isArray(m.lk))m.lk.slice(0,8).forEach((l,i)=>LOOKS[i]=cleanLook(l));
    M={n:m.n,h:cl(m.h|0,1,8),round:m.r,rounds:m.of,one:m.one,score:m.sc,last:m.last};G=game;wait=+m.w||0;if(fresh||!pads.length){phase='ready';sheet('');layout([this.me])}
    if(m.ph==='score'){if(phase!=='score'){phase='score';boardAt=performance.now();scores();beep(520,.12)}}else{if(!m.S)return;S=m.S;const was0=phase;phase=m.ph;if(was0!==phase&&phase==='win')winAt=performance.now();if(was0!==phase&&phase==='play')goAt=performance.now();if(was0!==phase)sheet(phase==='pause'?`<div class="card"><h2>${t('Paused','Mola')}</h2></div>`:'')}}};
menu();requestAnimationFrame(frame);
