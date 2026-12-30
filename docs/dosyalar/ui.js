/* Cold Files: the desk, the phone, the board, the questions and the verdict. */
(function(){
'use strict';
const{CASES,build,fresh,has,pin,unpin,tie,ask,show,order,judge,needs,solve,alibi,miss,cross,diffs}=Cold;
const $=s=>document.querySelector(s),app=$('#app'),ov=$('#ov');
let STORE;try{STORE=window.localStorage}catch(e){STORE={getItem(){throw e},setItem(){}}}
const LOADED=ColdSave.load(STORE),K=LOADED.data;
let TR=K.lang&&!(window.Lang&&Lang.chosen)?K.lang==='tr':(navigator.language||'').toLowerCase().startsWith('tr');
const t=s=>{const a=String(s).split('|');return a[TR&&a.length>1?1:0]},T=(e,r)=>TR?r:e;
const esc=s=>String(s).replace(/[&<>"]/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[m]));
const write=ColdSave.writer(STORE,K,LOADED.safe);
// where the player stands is part of the save: the file, the page, and anything half done on it
const save=()=>{K.ui=c?{id:c.id,tab,app:ph.app,who:ph.who,sit:who,btab}:null;if(c&&s)s.mid={al,tline,acc,pz};write()};
addEventListener('pagehide',()=>save());document.addEventListener('visibilitychange',()=>{if(document.hidden)save()});
let openPuz=null,c=null,s=null,tab='desk',ph={app:null,who:null},who=null,sel=null,btab='strings',tline=[],acc={who:null,why:null,how:null,ev:[null,null,null]},photoItem=null,zoom=false,flipped=false,openDoc=null;
// ---------------------------------------------------------------- sound
let ac=null;const tone=(f,d=.08,v=.06,ty='triangle',at=0,to=0)=>{if(!K.snd)return;try{ac=ac||new(window.AudioContext||window.webkitAudioContext)();if(ac.state==='suspended')ac.resume();const o=ac.createOscillator(),g=ac.createGain(),n=ac.currentTime+at;o.type=ty;o.frequency.setValueAtTime(f,n);if(to)o.frequency.exponentialRampToValueAtTime(to,n+d);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0005,n+d);o.connect(g).connect(ac.destination);o.start(n);o.stop(n+d+.02)}catch(e){}};
const snd={slap:()=>{tone(140,.09,.12,'square',0,60);tone(900,.05,.03,'sawtooth')},heart:()=>[0,.22,.75,.97,1.5,1.72].forEach(a=>tone(58,.16,.16,'sine',a,40)),tap:()=>tone(420,.04,.04),pin:()=>{tone(880,.06);tone(1320,.08,.04,'triangle',.05)},no:()=>tone(160,.18,.07,'square',0,90),yes:()=>[520,660,880].forEach((f,i)=>tone(f,.22,.06,'triangle',i*.08)),win:()=>[392,523,659,784,1046].forEach((f,i)=>tone(f,.4,.07,'triangle',i*.12))};
let bed=null,noiseBuf=null;
const noise=()=>{if(!noiseBuf){noiseBuf=ac.createBuffer(1,ac.sampleRate*2,ac.sampleRate);const d=noiseBuf.getChannelData(0);let l=0;for(let i=0;i<d.length;i++){l=(l+(Math.random()*2-1)*.04)*.985;d[i]=(Math.random()*2-1)*.35+l}}const n=ac.createBufferSource();n.buffer=noiseBuf;n.loop=true;return n};
const AMB={rain:['highpass',1400,.035,.3],wind:['bandpass',420,.09,.12],sea:['lowpass',520,.1,.1],room:['lowpass',180,.07,.05],crowd:['bandpass',700,.05,2.3],clock:['lowpass',150,.05,.05],hum:['lowpass',260,.08,.02]};
function ambience(kind){if(bed){try{bed.forEach(n=>n.stop&&n.stop())}catch(e){}bed=null}if(!kind||!K.snd||!AMB[kind])return;try{ac=ac||new(window.AudioContext||window.webkitAudioContext)();if(ac.state==='suspended')ac.resume();const[ty,f,v,rate]=AMB[kind],src=noise(),q=ac.createBiquadFilter(),g=ac.createGain(),o=ac.createOscillator(),a=ac.createGain();q.type=ty;q.frequency.value=f;g.gain.value=v;o.frequency.value=rate;a.gain.value=v*.6;o.connect(a).connect(g.gain);src.connect(q).connect(g).connect(ac.destination);src.start();o.start();bed=[src,o];
  if(kind==='clock'){const tick=ac.createOscillator(),tg=ac.createGain(),lfo=ac.createOscillator(),lg=ac.createGain();tick.type='square';tick.frequency.value=2100;tg.gain.value=0;lfo.type='square';lfo.frequency.value=1;lg.gain.value=.004;lfo.connect(lg).connect(tg.gain);tick.connect(tg).connect(ac.destination);tick.start();lfo.start();bed.push(tick,lfo)}}catch(e){}}
const NOISE={room:()=>tone(120,.6,.03,'sine'),door:()=>{tone(90,.25,.09,'square',.1,50);tone(70,.3,.07,'square',.9,40)},clock:()=>[0,.5,1,1.5].forEach(a=>tone(1900,.03,.03,'square',a)),thunder:()=>{[0,.18,.42].forEach(a=>tone(75,.8,.1,'sawtooth',a,28))},wind:()=>[0,.6].forEach(a=>tone(300,.9,.025,'sine',a,520)),hum:()=>tone(100,2,.05,'sawtooth'),crowd:()=>[210,260,190,330,240].forEach((f,i)=>tone(f,.3,.025,'triangle',i*.14,f*1.2)),sea:()=>{tone(147,.9,.08,'sawtooth',0,143);tone(110,1.1,.04,'sine',1,70)},hammer:()=>[0,.35,.7,1.3].forEach(a=>tone(520,.06,.08,'square',a,180))};
// ---------------------------------------------------------------- icons
const ico=(n,z=26)=>Ic(n,z);
const name=k=>c.p[k]?c.p[k][0].split('|')[TR&&c.p[k][0].includes('|')?1:0]:k,role=k=>t(c.p[k][1]),face=(k,m)=>Art.face(c.p[k][2],m);
const HANDLE={lawyer:'Lawyer|Avukat',team:'Team chat|Ekip sohbeti',unknown:'Unknown number|Bilinmeyen numara',neighbour:'Neighbour|Komşu',ferit_dr:'Dr. Selin (dentist)|Dr. Selin (dişçi)',aysel_d:'Aysel’s daughter|Aysel’in kızı',audience:'A theatregoer|Bir seyirci',office_cat:'Office cat|Ofis kedisi',seda_friends:'Bride’s friend|Gelinin arkadaşı',guest:'A guest|Bir davetli',aylin_neighbour:'Aylin’s neighbour|Aylin’in komşusu',kerem_fans:'Kerem fan page|Kerem hayran sayfası',cemil_bakery:'Cemil’s bakery|Cemil’in fırını',choir:'Town choir|İlçe korosu',hospital_friends:'Ward friends|Koğuş arkadaşları'};
const nm=k=>c.p[k]?name(k):t((c.h&&c.h[k])||HANDLE[k]||k);
const APPS={msg:['msg','Messages|Mesajlar','#2f8f5b'],calls:['call','Calls|Aramalar','#3d77c2'],pics:['pic','Photos|Galeri','#b0589a'],notes:['note','Notes|Notlar','#c99a2e'],gps:['gps','Places|Konumlar','#c4553d'],cal:['cal','Calendar|Takvim','#7a62c4'],bank:['bank','Bank|Banka','#2f7f8a'],feed:['feed','Fener','#d97a2b'],dm:['msg','Fener messages|Fener mesajları','#a85a20'],voice:['voice','Voice notes|Ses notları','#8a3f8f']};
function src(id){const q=c.cl[id],k=q.src;if(k==='*')return T('Deduction','Çıkarım');if(k[0]==='='){return T('Questioning','Sorgu')+': '+nm(k.slice(1))}if(k[0]==='@')return T('Message','Mesaj')+': '+nm(k.slice(1));if(k[0]==='#'){return t(APPS[k.slice(1)][1])}return t(k)}
const txt=id=>t(c.cl[id].t);
const sum=a=>TR?String(a).replace(/,/g,'.'):a;
const meta=id=>{const q=c.cl[id];return[q.when&&q.when!==''?t(q.when):'',q.w?nm(q.w):'',q.amt?sum(q.amt):''].filter(Boolean).join(' · ')};
// ---------------------------------------------------------------- shell
const btn=(a,inner,cls='',extra='')=>`<button class="${cls}" data-a="${a}" ${extra}>${inner}</button>`;
function toast(m,cls=''){let e=$('#toast');if(!e){e=document.createElement('div');e.id='toast';document.body.append(e)}e.className=cls;e.textContent=m;e.hidden=false;e.style.animation='none';e.offsetWidth;e.style.animation='';clearTimeout(toast.h);toast.h=setTimeout(()=>e.hidden=true,2600)}
const hush=()=>{const e=$('#toast');if(e)e.hidden=true};
function layout(){document.body.classList.toggle('land',innerWidth>innerHeight*1.15);document.body.classList.toggle('port',!(innerWidth>innerHeight*1.15))}
const sndBtn=()=>btn('snd',ico(K.snd?'snd':'mute'),'ib','aria-label="sound"');
function stars(st){return Math.max(1,3-Math.min(2,st.tries-1)-(st.hints>1?1:0))}
function render(){const keep=[...document.querySelectorAll('[data-scroll]')].map(e=>[e.dataset.scroll,e.scrollTop]);
  if(!c)home();else if(!s.open)intro();else game();
  for(const[k,y]of keep){const e=document.querySelector(`[data-scroll="${k}"]`);if(e)e.scrollTop=y}}
const RANKS=[[0,'Trainee|Aday'],[3,'Officer|Memur'],[8,'Detective|Dedektif'],[15,'Inspector|Komiser'],[22,'Chief inspector|Başkomiser'],[28,'Legend of the desk|Masanın efsanesi']];
const BADGES=[['first','First file closed|İlk dosya kapandı',a=>a.done.length>0],['clean','Solved without a hint|İpucusuz çözüm',a=>a.done.some(q=>!q.hints)],['sharp','Right at the first verdict|İlk kararda doğru',a=>a.done.some(q=>q.tries===1)],['hands','Ten desk puzzles|On masa bulmacası',a=>a.all.reduce((n,q)=>n+Object.keys(q.solved||{}).length,0)>=10],['half','Five files closed|Beş dosya',a=>a.done.length>=5],['all','Every file closed|Bütün dosyalar',a=>a.done.length>=CASES.length]];
function record(){const all=Object.values(K.cases),done=all.filter(q=>q.done),pts=done.reduce((n,q)=>n+stars(q),0);let r=0;RANKS.forEach((x,i)=>{if(pts>=x[0])r=i});const next=RANKS[r+1];
  return`<div class="rank">${ico('medal',34)}<div><b>${esc(t(RANKS[r][1]))}</b><small>${Ic('star',13,'in')} ${pts}${next?' / '+next[0]+' : '+esc(t(next[1])):''}</small><i><u style="width:${next?Math.round((pts-RANKS[r][0])/(next[0]-RANKS[r][0])*100):100}%"></u></i></div></div><div class="badges">${BADGES.map(([,l,f])=>`<span class="${f({all,done})?'on':''}">${esc(t(l))}</span>`).join('')}</div>`}
function home(){delete document.body.dataset.case;app.innerHTML=`<div id="home" data-scroll="home"><header><h1>${T('Cold Files','Kapanmamış Dosyalar')}</h1><div>${btn('lang',window.Lang?Lang.html():TR?'TR':'EN','ib','aria-label="language"')}${sndBtn()}</div></header>${record()}${postRow()}<div class="folders">${CASES.map((k,i)=>{const st=K.cases[k.id];return btn('case:'+k.id,`<span class="art">${Art.scene(k.doc.find(d=>d[0]==='photo')[2],k.doc.find(d=>d[0]==='photo')[3].map(a=>({p:a[0],x:a[1],y:a[2]})))}</span><span class="tabn">${String(i+1).padStart(2,'0')}</span><b>${esc(t(k.t))}</b><small>${esc(t(k.k))}</small><span class="dif">${[1,2,3,4,5].map(n=>`<i class="${n<=k.d?'on':''}"></i>`).join('')}</span>${st?.done?`<span class="stamp">${T('SOLVED','ÇÖZÜLDÜ')} ${Ic('star',13).repeat(stars(st))}</span>`:st?.pin.length?`<span class="stamp open">${T('OPEN','AÇIK')}</span>`:''}`,'folder')}).join('')}</div></div>`}
const talk=list=>`<div class="talk">${list.map(([w,l],i)=>`<div class="quip${w==='y'?' me':''}" style="animation-delay:${i*.35}s">${Art.face(w==='y'?Cold.CHIEF.you:Cold.CHIEF.look)}<p>${esc(t(l))}</p></div>`).join('')}</div>`;
function cards(){const n=Object.entries(K.cases).filter(([k,q])=>q.done&&k!=='cold').length,done=K.cases.cold&&K.cases.cold.done,have=Math.min(n,Cold.POSTS.length);return{have,done}}
function postRow(){const{have,done}=cards();if(!have&&!done)return'';return btn('posts',ico('post',44)+`<span>${done?T('The last card. It was him.','Son kart. Oymuş.'):esc(t(Cold.POSTS[have-1]).split('.')[0])+'…'}${have>(K.read||0)&&!done?` <em>${T('new','yeni')}</em>`:''}</span>`,'post')}
function postsView(){const{have,done}=cards();K.read=have;save();overlay(`<div class="view"><div class="vbar"><b>${T('Postcards','Kartpostallar')}</b>${btn('close',ico('x'),'ib')}</div><div class="paper" data-scroll="posts">${Cold.POSTS.slice(0,have).map(p=>`<p class="card">${esc(t(p))}</p>`).join('')}${done?`<p class="card last">${T('All nine were in Rauf Er’s handwriting.  He wanted to know how close you would come.','Dokuzu da Rauf Er’in el yazısıydı.  Ne kadar yaklaşacağını bilmek istemişti.')}</p>`:''}</div></div>`,'posts')}
function intro(){document.body.dataset.case=c.id;app.innerHTML=`<div id="intro"><div class="sheet paper"><h2>${esc(t(c.t))}</h2><p>${esc(t(c.in))}</p>${talk(Cold.TALK[c.id].in)}<div class="cast">${Object.keys(c.p).map(k=>`<figure>${face(k)}<figcaption><b>${esc(name(k))}</b><small>${k===c.v?T('Victim','Kurban'):esc(role(k))}</small></figcaption></figure>`).join('')}</div><div class="row">${btn('home',T('Back','Geri'),'bt')}${btn('open',T('Open the file','Dosyayı aç'),'bt go')}</div></div></div>`}
function game(){document.body.dataset.case=c.id;const tabs=[['desk','desk',T('Desk','Masa')],['phone','phone',T('Phone','Telefon')],['board','board',T('Board','Pano')],['ask','ask',T('Question','Sorgu')],['verdict','gavel',T('Verdict','Karar')]];
  app.innerHTML=`<div id="game"><header>${btn('home',ico('back'),'ib','aria-label="back"')}<h1>${esc(t(c.t))}</h1><div>${btn('hint',ico('hint'),'ib','aria-label="hint"')}${sndBtn()}</div></header><nav>${tabs.map(([k,i,l])=>btn('tab:'+k,ico(i)+`<span>${l}</span>`+(k==='board'&&s.pin.length?`<em>${s.pin.length}</em>`:''),tab===k?'on':'')).join('')}</nav><main id="main"></main></div>`;
  ({desk,phone,board,ask:askView,verdict})[tab]($('#main'))}
// ---------------------------------------------------------------- the desk
function thumb(d){const k=d.k;if(k==='photo')return`<div class="pol">${Art.scene(d.doc,d.items).replace('<svg ','<svg preserveAspectRatio="xMidYMid slice" ')}</div>`;return`<div class="lines ${k}">${k==='say'?face(d.who):''}${d.lines.map(l=>esc(t(c.cl[l.id].t))).join(' ')}</div>`}
function desk(m){c.docs.forEach((d,i)=>d.doc=c.doc[i][2]);
  m.innerHTML=`<div id="desk" data-scroll="desk">${c.lived?`<button class="lived${s.played?' done':''}" data-a="live">${ico(s.played?'pin':'play',44)}<span><small>${T('Reconstruct','Canlandır')}</small><b>${esc(t(PLAY[c.id].t))}</b></span></button>`:''}<div class="surface">${c.docs.map((d,i)=>`<button class="doc ${d.k}${s.seen[i]?'':' new'}" data-drag="d${i}" data-a="doc:${i}" style="--r:${((i*47)%7-3)*.7}deg">${thumb(d)}<span>${esc(t(d.title))}</span></button>`).join('')}${c.puz.map((q,i)=>`<button class="doc puz${s.solved[i]?' done':''}" data-drag="p${i}" data-a="puz:${i}" style="--r:${(i*31%5-2)}deg"><div class="pz">${ico(s.solved[i]?'pin':{dial:'lock',torch:'torch',print:'print',diff:'zoom'}[q.k]||'puz',58)}</div><span>${esc(t(q.t))}</span></button>`).join('')}</div></div>`;
  place(m.querySelector('.surface'),m.querySelectorAll('.doc'),170,178)}
// ---------------------------------------------------------------- desk puzzles
const ABC=['ABCDEFGHIJKLMNOPQRSTUVWXYZ','ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ'];
const turn=(str,n)=>{const a=ABC[TR?1:0],L=a.length;return[...str].map(ch=>{const i=a.indexOf(ch);return i<0?ch:a[((i+n)%L+L)%L]}).join('')};
function puzState(i){const q=c.puz[i],key=c.id+i;if(pz[key])return pz[key];const o={found:[],n:0,d:[0,0,0],order:null,lx:.5,ly:.45};
  if(q.k==='torn'){const n=q.lines.length;o.order=[...Array(n).keys()].map(j=>(j*(n>3?3:2)+1)%n);if(o.order.every((v,j)=>v===j)||new Set(o.order).size<n)o.order=[...Array(n).keys()].reverse()}
  if(q.k==='cipher')o.n=q.shift;return pz[key]=o}
// a print: rings, loops or arches, broken where this one person's ridges break
function fprint(key,lift){let h=7;for(const ch of c.id+key)h=(h*131+ch.charCodeAt(0))%2147483647;const r=()=>(h=(h*48271)%2147483647)/2147483647,kind=(h%3),ox=40+r()*20,oy=42+r()*22,tl=r()*50-25;let o='';
  for(let i=1;i<13;i++){const a=i*3.4+r()*1.6,b=i*4.1+r()*1.6,dash=`stroke-dasharray="${(14+r()*40).toFixed(0)} ${(2+r()*5).toFixed(0)} ${(8+r()*30).toFixed(0)} ${(2+r()*4).toFixed(0)}"`;
    o+=kind===0?`<ellipse cx="${ox+r()*3}" cy="${oy+r()*3}" rx="${a}" ry="${b}" transform="rotate(${tl} ${ox} ${oy})" ${dash}/>`:kind===1?`<path d="M${ox-a-6} 112C${ox-a-4} ${oy-b*.2} ${ox-a*.7} ${oy-b} ${ox+r()*4} ${oy-b}S${ox+a*1.3} ${oy} ${ox+a*.4} ${oy+b*.5}S${ox-a*.1} ${oy+b*1.3} ${ox+a*1.6+8} 112" ${dash}/>`:`<path d="M2 ${18+i*7.4+r()*3}Q${ox} ${18+i*7.4-(34-i*2.2)-r()*4} 98 ${22+i*7.4+r()*3}" ${dash}/>`}
  return`<svg viewBox="0 0 100 120"><defs><clipPath id="fc${lift?'l':''}${key}"><ellipse cx="50" cy="60" rx="${lift?38:45}" ry="${lift?44:56}"/></clipPath></defs><g clip-path="url(#fc${lift?'l':''}${key})" fill="none" stroke="#24170d" stroke-width="${lift?2.6:2}" stroke-linecap="round" filter="url(#wob)"${lift?' opacity=".8" transform="rotate(13 50 60)"':''}>${o}</g>${lift?'<g fill="#c9a165" opacity=".85"><circle cx="24" cy="30" r="9"/><circle cx="78" cy="88" r="12"/></g>':''}</svg>`}
// a dark room and a torch that follows the finger; what was left behind shows only in the light
function lamp(i){const q=c.puz[i],o=puzState(i),box=ov.querySelector('.dark'),cv=box.querySelector('canvas'),W=box.clientWidth,H=box.clientHeight,k=Math.min(2,devicePixelRatio||1),x=cv.getContext('2d');cv.width=W*k;cv.height=H*k;
  const draw=()=>{x.setTransform(k,0,0,k,0,0);x.globalCompositeOperation='source-over';x.clearRect(0,0,W,H);x.fillStyle='rgba(3,4,10,.965)';x.fillRect(0,0,W,H);x.globalCompositeOperation='destination-out';const R=W*.19,g=x.createRadialGradient(o.lx*W,o.ly*H,R*.2,o.lx*W,o.ly*H,R);g.addColorStop(0,'rgba(0,0,0,1)');g.addColorStop(.75,'rgba(0,0,0,.85)');g.addColorStop(1,'rgba(0,0,0,0)');x.fillStyle=g;x.fillRect(0,0,W,H);x.globalCompositeOperation='source-over';x.lineWidth=2.5;x.strokeStyle='#ffd45c';for(const j of o.found){const h=q.hidden[j];x.beginPath();x.arc(h[1]/400*W,restAt(q.scene,h[0],h[1],h[2])/260*H,W*.075,0,7);x.stroke()}};
  const at=e=>{const r=cv.getBoundingClientRect();return[(e.clientX-r.left)/r.width,(e.clientY-r.top)/r.height]};let from=null;
  cv.onpointerdown=e=>{from=[e.clientX,e.clientY];cv.setPointerCapture(e.pointerId);[o.lx,o.ly]=at(e);draw()};
  cv.onpointermove=e=>{if(from){[o.lx,o.ly]=at(e);draw()}};
  cv.onpointerup=e=>{if(!from)return;const still=Math.hypot(e.clientX-from[0],e.clientY-from[1])<12;from=null;if(!still)return;const[px,py]=at(e),j=q.hidden.findIndex((h,n)=>!o.found.includes(n)&&Math.hypot(px*400-h[1],py*260-restAt(q.scene,h[0],h[1],h[2]))<34);if(j<0)return;o.found.push(j);save();snd.pin();toast(t(q.hidden[j][3]));if(o.found.length===q.hidden.length)return void setTimeout(()=>{if(openPuz===i&&!s.solved[i])solved(i)},120);ov.querySelector('.count').textContent=o.found.length+' / '+q.hidden.length;draw()};
  draw()}
function puzView(i){const q=c.puz[i],o=puzState(i);let body='';
  if(q.need&&!has(s,q.need))body=`<div class="paper"><p>${T('A piece is missing. It will make sense once you have found more.','Bir parça eksik. Biraz daha şey bulunca anlam kazanacak.')}</p></div>`;
  else if(s.solved[i]&&q.k==='print')body=`<div class="paper"><div class="lifted">${fprint(q.who,1)}</div><div class="prints"><button>${fprint(q.who)}${esc(name(q.who))}</button></div>${line(q.id)}</div>`;
  else if(s.solved[i])body=`<div class="paper">${q.k==='torn'?q.lines.map(l=>`<p class="strip">${esc(t(l))}</p>`).join(''):q.k==='rub'?`<p class="strip hand">${esc(t(q.text))}</p>`:q.k==='cipher'?`<p class="strip hand">${esc(t(q.plain))}</p>`:''}${line(q.id)}</div>`;
  else if(q.k==='print')body=`<div class="paper" data-scroll="print"><div class="lifted">${fprint(q.who,1)}</div><div class="prints">${Object.keys(c.p).filter(k=>k!==c.v).map(k=>btn('fp:'+k,fprint(k)+esc(name(k)))).join('')}</div></div>`;
  else if(q.k==='torch')body=`<div class="paper"><p class="count">${o.found.length} / ${q.hidden.length}</p><div class="dark">${Art.scene(q.scene,q.items.concat(q.hidden).map(a=>({p:a[0],x:a[1],y:a[2]})))}<canvas></canvas></div></div>`;
  else if(q.k==='torn')body=`<div class="paper torn">${o.order.map((v,j)=>btn('strip:'+j,esc(t(q.lines[v])),'strip'+(o.sel===j?' on':''))).join('')}</div>`;
  else if(q.k==='rub')body=`<div class="paper"><div class="rub"><p class="hand">${esc(t(q.text))}</p><canvas></canvas></div></div>`;
  else if(q.k==='cipher')body=`<div class="paper cipher"><p class="code">${esc(turn(t(q.plain),o.n))}</p><div class="row">${btn('rot:-1',ico('left'),'bt')}<b class="shift">A → ${turn('A',-o.n)}</b>${btn('rot:1',ico('right'),'bt')}</div><div class="row">${btn('read',T('That reads','Bu okunuyor'),'bt go')}</div></div>`;
  else if(q.k==='dial')body=`<div class="paper dial"><p class="mute">${esc(t(q.hint))}</p><div class="wheels">${o.d.map((v,j)=>`<div>${btn('dial:'+j+':1',ico('up'),'ib')}<b>${v}</b>${btn('dial:'+j+':-1',ico('down'),'ib')}</div>`).join('')}</div><div class="row">${btn('unlatch',T('Open','Aç'),'bt go')}</div></div>`;
  else{const D=diffs(q),pic=(items,side)=>`<div class="half">${Art.scene(q.scene,items.filter(Boolean).map(a=>({p:a[0],x:a[1],y:a[2]})),null,D.map(j=>{const a=q.a[j]||q.b[j],b=q.b[j]||q.a[j],at=side?b:a;return`<circle class="spot" data-d="${j}" cx="${at[1]}" cy="${restAt(q.scene,at[0],at[1],at[2])}" r="30" fill="#000" fill-opacity="0"${o.found.includes(j)?' style="stroke:#e23b2e;stroke-width:4"':''}/>`}).join(''))}</div>`;
    body=`<div class="paper diff" data-scroll="diff"><p class="mute">${o.found.length} / ${D.length}</p><div class="pair">${pic(q.a,0)}${pic(q.b,1)}</div></div>`}
  overlay(`<div class="view${q.k==='diff'||q.k==='torch'?' wide':''}"><div class="vbar"><b>${esc(t(q.t))}</b>${btn('close',ico('x'),'ib')}</div>${body}</div>`,'puz');openPuz=i;
  if(q.k==='rub'&&!s.solved[i]&&ov.querySelector('.rub'))rubbing(i);if(q.k==='torch'&&ov.querySelector('.dark'))lamp(i)}
function solved(i){solve(c,s,i);save();snd.win();toast(txt(c.puz[i].id),'good');render();puzView(i)}
// a pencil rubbed over the pad: what was pressed into the sheet below comes up white
function rubbing(i){const box=ov.querySelector('.rub'),cv=box.querySelector('canvas'),W=box.clientWidth,H=box.clientHeight;cv.width=W;cv.height=H;const x=cv.getContext('2d');x.fillStyle='#d9d2bf';x.fillRect(0,0,W,H);x.strokeStyle='#b9b19c';for(let y=18;y<H;y+=22){x.beginPath();x.moveTo(6,y);x.lineTo(W-6,y);x.stroke()}x.globalCompositeOperation='destination-out';x.lineCap='round';x.lineWidth=30;
  const NX=10,NY=5,hit=new Set();let last=null;const at=e=>{const r=cv.getBoundingClientRect();return[(e.clientX-r.left)*W/r.width,(e.clientY-r.top)*H/r.height]};
  const paint=e=>{const p=at(e);x.globalAlpha=.55;x.beginPath();x.moveTo(...(last||p));x.lineTo(p[0]+.1,p[1]+.1);x.stroke();const a=last||p;for(let q=0;q<=6;q++){const px=a[0]+(p[0]-a[0])*q/6,py=a[1]+(p[1]-a[1])*q/6;if(px>=0&&py>=0&&px<W&&py<H)hit.add((px/W*NX|0)+NX*(py/H*NY|0))}last=p;if(Math.random()<.3)tone(2400+Math.random()*900,.03,.006,'sawtooth');if(hit.size>NX*NY*.72&&!s.solved[i])setTimeout(()=>{if(!s.solved[i])solved(i)},250)};
  cv.onpointerdown=e=>{last=null;cv.setPointerCapture(e.pointerId);paint(e)};cv.onpointermove=e=>{if(e.buttons||e.pointerType==='touch')paint(e)};cv.onpointerup=()=>last=null}
function place(surf,els,w,h){const W=surf.clientWidth,cols=Math.max(2,Math.floor(W/w)),cell=W/cols;let max=0;els.forEach((e,i)=>{const k=e.dataset.drag,p=s.pos[k];e.style.width=Math.min(w-10,cell-10)+'px';let x=p?p[0]*W:(i%cols)*cell+5,y=p?p[1]:Math.floor(i/cols)*h+8;x=Math.max(0,Math.min(x,W-e.offsetWidth));e.style.left=x+'px';e.style.top=y+'px';max=Math.max(max,y+e.offsetHeight)});surf.style.height=max+90+'px'}
function docView(){const d=c.docs[openDoc],k=d.k;let body='';
  if(flipped)body=`<div class="paper back">${d.back.map(l=>line(l.id)).join('')}</div>`;
  else if(k==='photo'){body=`<div class="ph${zoom?' z':''}" data-scroll="photo"><div>${Art.scene(c.doc[openDoc][2],d.items,q=>has(s,q.id),'',1)}</div></div><div class="cap">${photoItem!=null?`<div class="near">${Art.thing(d.items[photoItem].p)}</div>`:''}${photoItem==null?`<span class="mute">${T('Tap something in the photograph.','Fotoğrafta bir şeye dokun.')}</span>`:line(d.items[photoItem].id)}</div>`}
  else body=`<div class="paper ${k}" data-scroll="paper">${k==='say'?`<div class="who">${face(d.who)}<div><b>${esc(name(d.who))}</b><small>${esc(role(d.who))}</small></div></div>`:''}<h3>${esc(t(d.title))}</h3>${d.lines.map(l=>line(l.id)).join('')}</div>`;
  overlay(`<div class="view"><div class="vbar"><b>${esc(t(d.title))}</b>${k==='photo'?btn('zoom',ico('zoom'),'ib'):''}${d.back.length?btn('flip',ico('flip'),'ib','aria-label="turn over"'):''}${btn('close',ico('x'),'ib')}</div>${body}</div>`,'doc')}
const line=id=>`<button class="ln${has(s,id)?' pinned':''}" data-a="pin:${id}"><span>${esc(txt(id))}${c.cl[id].amt?` <b>${esc(sum(c.cl[id].amt))}</b>`:''}</span>${ico('pin',16)}</button>`;
// ---------------------------------------------------------------- the phone
const P=()=>c.phone;const appData=k=>({msg:P().chats,calls:P().log,pics:P().shots,notes:P().memo,gps:P().trail,cal:P().diary,bank:P().money,feed:P().wall,dm:P().dms,voice:P().voice}[k]);
function phone(m){const v=c.p[c.v];let in_='';
  if(!s.unlocked){in_=`<div class="lock">${ico('lock',30)}<b>${esc(name(c.v))}</b><p>${esc(t(c.lock[1]))}</p><div class="dots">${[0,1,2,3].map(i=>`<i class="${i<(ph.code||'').length?'on':''}"></i>`).join('')}</div><div class="keys">${[1,2,3,4,5,6,7,8,9,'',0,'⌫'].map(n=>n===''?'<span></span>':btn('key:'+n,n==='⌫'?ico('erase',28):n,'key')).join('')}</div></div>`}
  else if(!ph.app){in_=`<div class="apps"><div class="owner">${Art.face(v[2])}<b>${esc(name(c.v))}</b></div>${Object.entries(APPS).filter(([k])=>appData(k).length).map(([k,[i,l,col]])=>btn('app:'+k,`<i style="background:${col} var(--t-grain)">${ico(i,40)}</i><span>${esc(t(l))}</span>`,'ap')).join('')}</div>`}
  else{const k=ph.app,chat=(k==='msg'||k==='dm')&&ph.who!=null,g=chat?appData(k).find(q=>q.w===ph.who):null;
    let body='';
    if(chat)body=g.m.map(q=>{const cls='bub'+(q.me?' me':'');if(q.need!==null&&!has(s,q.id)){const ok=!q.need||has(s,q.need);return`<div class="${cls} del"><i>${T('Message deleted','Mesaj silindi')} · ${esc(t(q.when))}</i>${ok?btn('restore:'+q.id,T('Recover','Geri getir'),'bt sm'):`<small>${T('The backup is missing something.','Yedekte bir parça eksik.')}</small>`}</div>`}return btn('pin:'+q.id,`<span>${esc(txt(q.id))}</span><small>${esc(t(q.when))}${q.need!==null?' · '+T('recovered','geri getirildi'):''}</small>`,cls+(has(s,q.id)?' pinned':''))}).join('');
    else if(k==='msg'||k==='dm')body=appData(k).map(q=>btn('chat:'+q.w,`${c.p[q.w]?face(q.w):'<i class="anon">?</i>'}<span><b>${esc(nm(q.w))}</b><small>${esc(q.m[q.m.length-1].need!==null&&!has(s,q.m[q.m.length-1].id)?T('Message deleted','Mesaj silindi'):txt(q.m[q.m.length-1].id))}</small></span>`,'thr')).join('');
    else if(k==='calls')body=P().log.map(q=>btn('pin:'+q.id,`<span><b>${esc(nm(q.w))}</b><small class="${q.dir}">${q.dir==='miss'?T('Missed','Cevapsız'):q.dir==='in'?T('Incoming','Gelen'):T('Outgoing','Giden')} · ${esc(t(q.when))}${q.dur?' · '+q.dur:''}</small></span>${ico('pin',16)}`,'ln'+(has(s,q.id)?' pinned':''))).join('');
    else if(k==='pics')body=P().shots.map(q=>`<figure class="shot"><div>${Art.scene(q.scene,q.items.map(a=>({p:a[0],x:a[1],y:a[2]})))}</div><small>${esc(t(q.when))} · ${esc(t(q.place))}</small>${line(q.id)}</figure>`).join('');
    else if(k==='voice')body=P().voice.map(q=>`<article class="vn"><header>${c.p[q.w]?face(q.w):''}<b>${esc(nm(q.w))}</b><small>${esc(t(q.when))}</small></header><div class="wave">${btn('hear:'+q.id,ico('play'),'ib')}${Array.from({length:34},(_,j)=>`<i style="height:${5+(q.id.charCodeAt(j%q.id.length)*(j+3))%22}px"></i>`).join('')}</div>${line(q.id)}</article>`).join('');
    else if(k==='notes')body=P().memo.map(q=>`<h4>${esc(t(q.title))}</h4>${line(q.id)}`).join('');
    else if(k==='feed')body=P().wall.map(q=>`<article><header>${c.p[q.w]?face(q.w):'<i class="anon">'+esc(nm(q.w)[0])+'</i>'}<b>${esc(nm(q.w))}</b><small>${esc(t(q.when))}</small></header>${q.scene?`<div class="pic">${Art.scene(q.scene,(q.items||[]).map(a=>({p:a[0],x:a[1],y:a[2]})))}</div>`:''}${line(q.id)}</article>`).join('');
    else body=appData(k).map(q=>`<small class="when">${esc(t(q.when))}</small>${line(q.id)}`).join('');
    in_=`<div class="pbar">${btn('pback',ico('back'),'ib')}<b>${chat?esc(nm(ph.who)):esc(t(APPS[k][1]))}</b></div><div class="pbody${chat?' chat':''}" data-scroll="p${k}${ph.who}">${body}</div>`}
  m.innerHTML=`<div id="phonewrap"><div class="device">${in_}</div></div>`}
// ---------------------------------------------------------------- the board
function board(m){m.innerHTML=`<div class="seg">${btn('b:strings',T('Strings','İpler'),btab==='strings'?'on':'')}${btn('b:time',T('Timeline','Zaman çizelgesi'),btab==='time'?'on':'')}${c.al?btn('b:al',T('Who was where','Kim neredeydi'),btab==='al'?'on':''):''}</div><div id="boardwrap" data-scroll="board"></div>`;const w=$('#boardwrap');
  if(btab==='time')return timeline(w);
  if(btab==='al')return alibis(w);
  if(!s.pin.length){w.innerHTML=`<p class="empty">${T('Pin lines from papers, the phone and answers. Then tie two that belong together.','Kâğıtlardan, telefondan ve cevaplardan satır iğnele. Sonra birbirine ait ikisini iple bağla.')}</p>`;return}
  w.innerHTML=`<div class="surface cork"><svg class="strings"></svg>${s.pin.map(id=>`<div class="clue${c.cl[id].src==='*'?' idea':''}${sel===id?' sel':''}" data-drag="${id}" data-a="sel:${id}"><button class="rm" data-a="unpin:${id}">${ico('x',13)}</button><p>${esc(txt(id))}</p><small>${esc(src(id))}${meta(id)?' · '+esc(meta(id)):''}</small></div>`).join('')}</div>`;
  place(w.firstChild,w.querySelectorAll('.clue'),150,158);strings()}
function strings(){const sv=$('.strings');if(!sv)return;const mid=id=>{const e=document.querySelector(`.clue[data-drag="${id}"]`);return e?[e.offsetLeft+e.offsetWidth/2,e.offsetTop+7]:null};sv.innerHTML=s.links.map(i=>{const l=c.links[i],a=mid(l.a),b=mid(l.b),d=mid(l.id);if(!a||!b)return'';return`<path d="M${a} Q${(a[0]+b[0])/2} ${(a[1]+b[1])/2+28} ${b}"/>`+(d?`<path class="thin" d="M${(a[0]+b[0])/2} ${(a[1]+b[1])/2+14} L${d}"/>`:'')}).join('')}
function alibis(w){const a=c.al;w.innerHTML=`<p class="empty">${esc(t(a.t))}</p><div class="alibi">${Object.keys(a.who).map(k=>{const v=s.al?a.who[k]:al[k];return`<div>${face(k)}<span><b>${esc(name(k))}</b>${s.al?`<em>${esc(t(a.places[v]))}</em>`:btn('al:'+k,v==null?'?':esc(t(a.places[v])),'bt sm')}</span></div>`}).join('')}</div>${s.al?`<p class="concl">${esc(txt(c.alid))}</p>`:`<div class="row">${btn('alcheck',T('That is where they were','Herkes buradaydı'),'bt go',Object.keys(a.who).every(k=>al[k]!=null)?'':'disabled')}</div>`}`}
function timeline(w){const found=c.tl.filter(x=>has(s,x)),all=found.length===c.tl.length,mix=found.map((x,i)=>[(x.length*31+x.charCodeAt(x.length-1)*17+x.charCodeAt(0)*7)%97,x]).sort((a,b)=>a[0]-b[0]).map(a=>a[1]);
  if(s.tl){w.innerHTML=`<ol class="tl">${c.tl.map(x=>`<li><b>${esc(txt(x))}</b><small>${esc(src(x))}</small></li>`).join('')}</ol><p class="concl">${esc(txt(c.tlid))}</p>`;return}
  tline=tline.filter(x=>found.includes(x));
  w.innerHTML=`<p class="empty">${found.length} / ${c.tl.length} ${T('moments pinned. Tap them in the order they happened.','an iğnelendi. Olduğu sırayla dokun.')}</p><ol class="tl">${tline.map(x=>`<li>${btn('tl-:'+x,esc(txt(x)),'ln')}</li>`).join('')}</ol><div class="pool">${mix.filter(x=>!tline.includes(x)).map(x=>btn('tl+:'+x,`<span>${esc(txt(x))}</span><small>${esc(src(x))}</small>`,'ln')).join('')}</div>${all&&tline.length===c.tl.length?`<div class="row">${btn('tlcheck',T('This is the order','Sıra bu'),'bt go')}</div>`:''}`}
// ---------------------------------------------------------------- questions
// the room: what the suspect does follows what has happened to them
let talkAt=0,slid=null;
const moodOf=w=>c.asks[w].some((q,i)=>s.broke[w+i])?3:cross(s,w)?2:(s.wrong[w]||0)>0?1:s.nerves===w?1:0;
function mutter(w){const base=c.p[w][2][1]==='1'||c.p[w][2][1]==='3'||c.p[w][2][1]==='4'?250:140;for(let i=0;i<9;i++)tone(base*(1+((i*37)%7)/14),.07,.025,'triangle',i*.085)}
function askView(m){const others=Object.keys(c.asks);if(!who||!c.asks[who])who=others[0];const mood=moodOf(who),shown=slid&&slid.w===who&&Date.now()-slid.at<6000,talking=Date.now()-talkAt<1200;
  const list=c.asks[who].map((q,i)=>({q,i})).filter(({q})=>!q.need||has(s,q.need)),done=list.filter(({i})=>s.asked[who+i]),open=list.filter(({i})=>!s.asked[who+i]);
  const last=s.last&&s.last[0]===who?c.asks[who][s.last[1]]:null,said=last?(s.broke[who+s.last[1]]?last.truth:last.a):'';
  m.innerHTML=`<div class="interview mood${mood}"><div class="room">${Sitter(c.p[who][2],mood,{talk:talking,wall:c.wall,lamp:c.lampc})}<div class="faces">${others.map(k=>btn('who:'+k,face(k)+`<span>${esc(name(k).split(' ')[0])}</span>`,who===k?'on':'')).join('')}</div><div class="plate"><b>${esc(name(who))}</b><small>${esc(role(who))}</small><span class="nerve">${[0,1,2].map(n=>`<i class="${!cross(s,who)&&n<3-(s.wrong[who]||0)?'on':''}"></i>`).join('')}</span></div>${shown?`<div class="onTable">${esc(slid.t)}</div>`:''}${said?`<div class="subtitle"><span>${esc(t(said))}</span></div>`:''}</div><div id="talk" data-scroll="talk${who}">${cross(s,who)?`<p class="shut">${T('No more of this until you have something new.','Elinde yeni bir şey olmadan konuşmuyor.')}</p>`:''}${open.map(({q,i})=>btn('q:'+i,esc(t(q.q)),'q')).join('')}${done.slice().reverse().map(({q,i})=>{const broke=s.broke[who+i];return`<div class="rec"><p class="ask">${esc(t(q.q))}</p><button class="bub${has(s,q.id)?' pinned':''}${broke?' lie':''}" data-a="pin:${q.id}"><span>${esc(t(q.a))}</span></button>${broke?`<button class="bub truth${has(s,q.tid)?' pinned':''}" data-a="pin:${q.tid}"><span>${esc(t(q.truth))}</span></button>`:cross(s,who)?'':btn((q.brk?'show:':'doubt:')+i,T('Show evidence','Kanıt göster'),'bt sm')}</div>`}).join('')}</div></div>`}
function picker(title,then,exclude=[]){overlay(`<div class="view"><div class="vbar"><b>${title}</b>${btn('close',ico('x'),'ib')}</div><div class="paper" data-scroll="pick">${s.pin.filter(x=>!exclude.includes(x)).map(id=>btn(then+':'+id,`<span>${esc(txt(id))}<small>${esc(src(id))}</small></span>`,'ln')).join('')||`<p class="mute">${T('Nothing pinned yet.','Henüz iğnelenen yok.')}</p>`}</div></div>`,'pick')}
// ---------------------------------------------------------------- the verdict
const shuffled=(n,k)=>{const a=[0,1,2,3];let h=0;for(const ch of c.id+k)h=(h*31+ch.charCodeAt(0))>>>0;for(let i=3;i>0;i--){h=(h*1103515245+12345)>>>0;const j=(h>>>16)%(i+1);[a[i],a[j]]=[a[j],a[i]]}return a.slice(0,n)};
function verdict(m){const e=c.end,ready=acc.who&&acc.why!=null&&acc.how!=null&&acc.ev.every(Boolean);
  m.innerHTML=`<div id="verdict" data-scroll="verdict"><h3>${T('Who?','Kim?')}</h3><div class="faces wrap">${Object.keys(c.p).filter(k=>k!==c.v).map(k=>btn('v-who:'+k,face(k)+`<span>${esc(name(k))}</span>`,acc.who===k?'on':'')).join('')}</div>
  <h3>${T('Why?','Neden?')}</h3>${shuffled(4,'why').map(i=>btn('v-why:'+i,esc(t(e.why[i])),'opt'+(acc.why===i?' on':''))).join('')}
  <h3>${T('How?','Nasıl?')}</h3>${shuffled(4,'how').map(i=>btn('v-how:'+i,esc(t(e.how[i])),'opt'+(acc.how===i?' on':''))).join('')}
  <h3>${T('Which three pieces of evidence?','Hangi üç kanıt?')}</h3><p class="mute">${T('Why, how, and what puts them there.','Neden, nasıl ve onu oraya koyan.')}</p>${acc.ev.map((id,i)=>btn('v-slot:'+i,id&&has(s,id)?`<span>${esc(txt(id))}</span>`:`<span class="mute">+ ${T('Evidence','Kanıt')} ${i+1}</span>`,'opt slot')).join('')}
  <div class="row">${btn('accuse',T('Close the file','Dosyayı kapat'),'bt go','style="min-width:200px"'+(ready?'':' disabled'))}</div></div>`}
function result(ok){overlay(`<div class="view"><div class="paper result"><span class="stamp big${ok?'':' open'}">${ok?T('CASE CLOSED','DOSYA KAPANDI'):T('STILL OPEN','DOSYA AÇIK')}</span>${ok?`<div class="st">${Ic('star',44).repeat(stars(s))}${Ic('hollow',44).repeat(3-stars(s))}</div>`:''}<p>${esc(t(ok?c.end.win:c.end.lose))}</p>${ok?talk(Cold.TALK[c.id].out):''}<div class="row">${ok?btn('home',T('All files','Tüm dosyalar'),'bt go')+btn('redo',T('Play again','Baştan oyna'),'bt'):btn('close',T('Keep looking','Aramaya devam'),'bt go')}</div></div></div>`,'result')}
function hint(){s.hints++;save();if(!s.unlocked)return toast(has(s,c.lock[2])?t(c.cl[c.lock[2]].t):T('The code is on the desk, in: ','Kod masada: ')+src(c.lock[2]));
  const want=needs(c).find(id=>!has(s,id));if(want&&c.puz.some(q=>q.id===want))return toast(T('Something on the desk is still waiting to be worked out: ','Masada çözülmeyi bekleyen bir şey var: ')+t(c.puz.find(q=>q.id===want).t));if(!want){return toast(c.al&&!s.al?T('Try “Who was where” on the board.','Panoda “Kim neredeydi”yi dene.'):!s.tl?T('Try the timeline.','Zaman çizelgesini dene.'):T('You have what you need. Give your verdict.','Gereken elinde. Kararını ver.'))}
  const l=c.links.find(l=>l.id===want);if(l)return toast(T('On the board, tie: “','Panoda bağla: “')+txt(l.a).slice(0,48)+T('…” with its partner.','…” ve eşi.'));
  if(want===c.tlid)return toast(T('Put the timeline in order.','Zaman çizelgesini sırala.'));toast(T('Look again at: ','Bir daha bak: ')+src(want))}
// ---------------------------------------------------------------- what a touch does
function overlay(h,kind){const keep=ov.dataset.kind===kind?[...ov.querySelectorAll('[data-scroll]')].map(e=>[e.dataset.scroll,e.scrollTop,e.scrollLeft]):[];ov.innerHTML=h;ov.hidden=false;ov.dataset.kind=kind;for(const[k,y,x]of keep){const e=ov.querySelector(`[data-scroll="${k}"]`);if(e){e.scrollTop=y;e.scrollLeft=x}}}
function closeOv(){if(window.__play){window.__play.stop();if(c)ambience(c.amb)}ov.hidden=true;ov.innerHTML='';ov.dataset.kind='';openDoc=null;openPuz=null}
function toggle(id){if(has(s,id)){unpin(s,id);if(sel===id)sel=null;snd.tap()}else{pin(s,id);snd.pin();toast(T('Pinned to the board','Panoya iğnelendi'))}}
let slot=0,asking=0,al={},pz={};
function enter(id){c=build(CASES.find(q=>q.id===id));const old=K.cases[id];s=K.cases[id]=old?{...fresh(),...old}:fresh();tab='desk';ph={app:null,who:null};who=null;sel=null;btab='strings';const m=s.mid||{};tline=m.tline||[];acc=m.acc||{who:null,why:null,how:null,ev:[null,null,null]};al=m.al||{};pz=m.pz||{};}
function resume(){const u=K.ui;if(!u||!CASES.some(q=>q.id===u.id))return;enter(u.id);if(!s.open)return;tab=u.tab||'desk';ph={app:u.app||null,who:u.who??null};who=u.sit||null;btab=u.btab||'strings'}
function act(a){const i=a.indexOf(':'),k=i<0?a:a.slice(0,i),v=i<0?'':a.slice(i+1);
  if(k==='snd'){K.snd^=1;save();ambience(K.snd&&c&&s.open?c.amb:null)}
  else if(k==='lang'){if(window.Lang){save();Lang.turn();return}TR=!TR;K.lang=TR?'tr':'en'}
  else if(k==='case'){enter(v);snd.tap();if(s.open)ambience(c.amb)}
  else if(k==='home'){save();closeOv();hush();c=null;ambience(null)}
  else if(k==='open'){s.open=1;snd.yes();ambience(c.amb)}
  else if(k==='tab'){hush();tab=v;sel=null;snd.tap()}
  else if(k==='doc'){openDoc=+v;s.seen[v]=1;zoom=flipped=false;photoItem=null;save();snd.tap();render();return docView()}
  else if(k==='close'){closeOv()}
  else if(k==='zoom'){zoom=!zoom;return docView()}
  else if(k==='flip'){flipped=!flipped;snd.tap();return docView()}
  else if(k==='pin'){toggle(v);save();if(openDoc!=null){render();return docView()}if(openPuz!=null){render();return puzView(openPuz)}}
  else if(k==='hint'){return hint()}
  else if(k==='key'){ph.code=ph.code||'';if(v==='⌫')ph.code=ph.code.slice(0,-1);else if(ph.code.length<4)ph.code+=v;snd.tap();if(ph.code.length===4){if(ph.code===c.lock[0]){s.unlocked=1;snd.yes()}else{snd.no();toast(T('Wrong code','Yanlış kod'),'bad')}ph.code=''}}
  else if(k==='app'){ph.app=v;ph.who=null;snd.tap()}
  else if(k==='chat'){ph.who=v;snd.tap()}
  else if(k==='pback'){if(ph.who!=null)ph.who=null;else ph.app=null}
  else if(k==='restore'){pin(s,v);snd.yes();toast(T('Recovered and pinned','Geri getirildi, iğnelendi'))}
  else if(k==='b'){btab=v;sel=null}
  else if(k==='sel'){if(!sel)sel=v;else if(sel===v)sel=null;else{const l=tie(c,s,sel,v);if(l){snd.yes();toast(txt(l.id),'good')}else{snd.no();toast(T('These two do not connect.','Bu ikisi birbirine bağlanmıyor.'),'bad')}sel=null}}
  else if(k==='unpin'){unpin(s,v);if(sel===v)sel=null}
  else if(k==='tl+'){tline.push(v);snd.tap()}
  else if(k==='tl-'){tline=tline.filter(x=>x!==v)}
  else if(k==='tlcheck'){if(order(c,s,tline)){snd.yes();toast(txt(c.tlid),'good')}else{snd.no();toast(T('Something is out of order.','Sıra bir yerde yanlış.'),'bad');tline=[]}}
  else if(k==='who'){who=v;s.nerves=null;slid=null;snd.tap()}
  else if(k==='q'){ask(c,s,who,+v);s.last=[who,+v];s.nerves=null;talkAt=Date.now();mutter(who)}
  else if(k==='show'||k==='doubt'){asking=+v;s.nerves=who;render();return picker(T('What do you show?','Neyi gösteriyorsun?'),k==='show'?'ev':'no',[c.asks[who][+v].id])}
  else if(k==='ev'){closeOv();slid={w:who,t:txt(v),at:Date.now()};snd.slap();if(show(c,s,who,asking,v)){s.last=[who,asking];talkAt=Date.now();snd.heart();toast(T('That changes the story.','Bu hikâyeyi değiştirdi.'),'good')}else{miss(s,who);snd.no();toast(name(who)+T(' shrugs. That proves nothing here.',' omuz silkti. Bu burada bir şey kanıtlamaz.'),'bad')}}
  else if(k==='no'){closeOv();slid={w:who,t:txt(v),at:Date.now()};snd.slap();miss(s,who);snd.no();toast(name(who)+T(' has nothing to add.',' ekleyecek bir şey bulamadı.'))}
  else if(k==='posts'){snd.tap();postsView();return}
  else if(k==='live'){ambience(null);Stage.open(c.id,{ov,t,T,snd,tone,win:()=>{s.played=1;pin(s,c.lived);save()}});return}
  else if(k==='puz'){openPuz=+v;snd.tap();return puzView(+v)}
  else if(k==='fp'){if(v===c.puz[openPuz].who)return solved(openPuz);snd.no();return toast(T('The ridges do not match.','Çizgiler uymuyor.'),'bad')}
  else if(k==='strip'){const o=puzState(openPuz),q=c.puz[openPuz],j=+v;if(o.sel==null)o.sel=j;else{[o.order[o.sel],o.order[j]]=[o.order[j],o.order[o.sel]];o.sel=null}snd.tap();if(o.order.every((x,n)=>x===n))return solved(openPuz);save();return puzView(openPuz)}
  else if(k==='rot'){puzState(openPuz).n+=+v;snd.tap();save();return puzView(openPuz)}
  else if(k==='read'){const o=puzState(openPuz),L=ABC[TR?1:0].length;if(o.n%L===0)return solved(openPuz);snd.no();return toast(T('Still nonsense.','Hâlâ anlamsız.'),'bad')}
  else if(k==='dial'){const o=puzState(openPuz),[j,d]=v.split(':').map(Number);o.d[j]=(o.d[j]+d+10)%10;tone(900,.03,.05,'square');save();return puzView(openPuz)}
  else if(k==='unlatch'){if(puzState(openPuz).d.join('')===c.puz[openPuz].code)return solved(openPuz);snd.no();return toast(T('It stays shut.','Açılmıyor.'),'bad')}
  else if(k==='hear'){const q=c.phone.voice.find(q=>q.id===v);(NOISE[q.snd]||NOISE.room)();return}
  else if(k==='al'){const n=c.al.places.length;al[v]=al[v]==null?0:(al[v]+1)%n;snd.tap()}
  else if(k==='alcheck'){if(alibi(c,s,al)){snd.win();toast(txt(c.alid),'good')}else{snd.no();toast(T('At least one of them is somewhere else.','En az biri başka yerdeydi.'),'bad')}}
  else if(k==='v-who'){acc.who=v;snd.tap()}
  else if(k==='v-why'){acc.why=+v;snd.tap()}
  else if(k==='v-how'){acc.how=+v;snd.tap()}
  else if(k==='v-slot'){slot=+v;return picker(T('Choose evidence','Kanıt seç'),'v-ev',acc.ev.filter(Boolean))}
  else if(k==='v-ev'){acc.ev[slot]=v;closeOv();snd.pin()}
  else if(k==='accuse'){const ok=judge(c,s,acc.who,acc.why,acc.how,acc.ev);save();ok?snd.win():snd.no();return result(ok)}
  else if(k==='redo'){K.cases[c.id]=s=fresh();closeOv();tab='desk';ph={app:null,who:null};acc={who:null,why:null,how:null,ev:[null,null,null]};tline=[];sel=null}
  save();render()}
// papers and cards: a swipe scrolls, a short hold picks one up (a mouse drags at once), a touch is a tap
let drag=null,moved=false,downOnOv=false;
const arm=()=>{if(drag){drag.armed=1;drag.d.classList.add('dr')}};
const let_go=()=>{if(!drag)return;clearTimeout(drag.h);drag.d.classList.remove('dr');drag=null};
addEventListener('pointerdown',e=>{moved=false;downOnOv=e.target===ov;let_go();const d=e.target.closest('[data-drag]');if(!d||e.target.closest('.rm'))return;drag={d,x:e.clientX,y:e.clientY,l:d.offsetLeft,t:d.offsetTop,id:e.pointerId,armed:0};if(e.pointerType==='mouse')drag.armed=1;else drag.h=setTimeout(arm,190)});
addEventListener('pointermove',e=>{if(!drag||e.pointerId!==drag.id)return;const dx=e.clientX-drag.x,dy=e.clientY-drag.y;if(!moved&&Math.hypot(dx,dy)<9)return;if(!drag.armed)return let_go();moved=true;const{d}=drag,p=d.parentElement;d.classList.add('dr');d.style.left=Math.max(0,Math.min(p.clientWidth-d.offsetWidth,drag.l+dx))+'px';d.style.top=Math.max(0,drag.t+dy)+'px';strings()});
addEventListener('touchmove',e=>{if(drag&&drag.armed&&e.cancelable)e.preventDefault()},{passive:false});
const drop=e=>{if(!drag||e.pointerId!==drag.id)return;const{d}=drag;if(moved){const p=d.parentElement;s.pos[d.dataset.drag]=[d.offsetLeft/p.clientWidth,d.offsetTop];p.style.height=Math.max(p.offsetHeight,d.offsetTop+d.offsetHeight+90)+'px';save()}let_go()};
addEventListener('pointerup',drop);addEventListener('pointercancel',drop);
addEventListener('click',e=>{if(moved){moved=false;e.preventDefault();return}
  const sp=e.target.closest('.spot');if(sp&&openPuz!=null){const o=puzState(openPuz),j=+sp.dataset.d;if(!o.found.includes(j)){o.found.push(j);save();snd.pin();if(o.found.length===diffs(c.puz[openPuz]).length)return solved(openPuz);puzView(openPuz)}return}
  const it=e.target.closest('.ph .it');if(it&&openDoc!=null){photoItem=+it.dataset.i;snd.tap();return docView()}
  const b=e.target.closest('[data-a]');if(b&&!b.disabled)return act(b.dataset.a);
  if(e.target===ov&&downOnOv&&ov.dataset.kind!=='result'&&ov.dataset.kind!=='stage')closeOv()});
function back(){if(!ov.hidden){closeOv();return render()}if(!c)return;if(tab==='phone'&&ph.app){act('pback')}else if(s.open&&tab!=='desk')act('tab:desk');else act('home')}
history.pushState(1,'');addEventListener('popstate',()=>{if(c||!ov.hidden){history.pushState(1,'');back()}});
addEventListener('keydown',e=>{if(e.key==='Escape')back()});
addEventListener('resize',()=>{layout();render()});document.addEventListener('contextmenu',e=>e.preventDefault());
window.__desk=()=>({TR,T,c,s,tab,btab,ov});
layout();resume();render();
if(LOADED.note)setTimeout(()=>toast(LOADED.note==='unreadable'?T('The old save could not be read. It was kept aside, untouched.','Eski kayıt okunamadı. Silinmedi, kenara ayrıldı.'):LOADED.note==='blocked'?T('This device will not let the game keep a save.','Bu cihaz oyunun kayıt tutmasına izin vermiyor.'):T('A save from another version was copied aside and carried on.','Başka sürümün kaydı yedeklendi, kaldığın yerden devam.')),300);
})();
