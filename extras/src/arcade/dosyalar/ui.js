/* Cold Files: the desk, the phone, the board, the questions and the verdict. */
(function(){
'use strict';
const{CASES,build,fresh,has,pin,unpin,tie,ask,show,order,judge,needs}=Cold;
const $=s=>document.querySelector(s),app=$('#app'),ov=$('#ov');
let K={snd:1,lang:'',cases:{},last:null};try{K={...K,...JSON.parse(localStorage.getItem('dosyalar')||'{}')}}catch(e){}
let TR=K.lang?K.lang==='tr':(navigator.language||'').toLowerCase().startsWith('tr');
const t=s=>{const a=String(s).split('|');return a[TR&&a.length>1?1:0]},T=(e,r)=>TR?r:e;
const esc=s=>String(s).replace(/[&<>"]/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[m]));
const save=()=>{try{localStorage.setItem('dosyalar',JSON.stringify(K))}catch(e){}};
let c=null,s=null,tab='desk',ph={app:null,who:null},who=null,sel=null,btab='strings',tline=[],acc={who:null,why:null,how:null,ev:[null,null,null]},photoItem=null,zoom=false,flipped=false,openDoc=null;
// ---------------------------------------------------------------- sound
let ac=null;const tone=(f,d=.08,v=.06,ty='triangle',at=0,to=0)=>{if(!K.snd)return;try{ac=ac||new(window.AudioContext||window.webkitAudioContext)();if(ac.state==='suspended')ac.resume();const o=ac.createOscillator(),g=ac.createGain(),n=ac.currentTime+at;o.type=ty;o.frequency.setValueAtTime(f,n);if(to)o.frequency.exponentialRampToValueAtTime(to,n+d);g.gain.setValueAtTime(v,n);g.gain.exponentialRampToValueAtTime(.0005,n+d);o.connect(g).connect(ac.destination);o.start(n);o.stop(n+d+.02)}catch(e){}};
const snd={tap:()=>tone(420,.04,.04),pin:()=>{tone(880,.06);tone(1320,.08,.04,'triangle',.05)},no:()=>tone(160,.18,.07,'square',0,90),yes:()=>[520,660,880].forEach((f,i)=>tone(f,.22,.06,'triangle',i*.08)),win:()=>[392,523,659,784,1046].forEach((f,i)=>tone(f,.4,.07,'triangle',i*.12))};
// ---------------------------------------------------------------- icons
const I={back:'M15 5l-7 7 7 7',snd:'M4 9v6h4l5 4V5L8 9zM16 9a4 4 0 0 1 0 6',mute:'M4 9v6h4l5 4V5L8 9zM16 9l5 6M21 9l-5 6',hint:'M9 18h6M10 21h4M12 3a6 6 0 0 1 4 10.500c-1 1-1 2-1 2H9s0-1-1-2A6 6 0 0 1 12 3',desk:'M4 4h10l5 5v11H4zM14 4v5h5M8 12h7M8 16h7',phone:'M8 2h8a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V3a1 1 0 0 1 1-1M11 18h2',board:'M12 3v7M9 3h6l-1 6 3 3H7l3-3zM12 12v9',ask:'M4 5h16v11H10l-5 4v-4H4zM9 9h6M9 12h4',gavel:'M12 3l8 4-8 4-8-4zM6 10v5c3 3 9 3 12 0v-5',pin:'M12 17v5M8 3h8l-1 7 3 4H6l3-4z',x:'M6 6l12 12M18 6L6 18',zoom:'M10 4a6 6 0 1 0 .01 0M15 15l5 5M10 7v6M7 10h6',flip:'M4 12a8 8 0 0 1 14-5l2 2M20 4v5h-5M20 12a8 8 0 0 1-14 5l-2-2M4 20v-5h5',msg:'M4 5h16v12H9l-5 4z',call:'M5 4h4l2 5-2.500 1.500a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2',pic:'M4 5h16v14H4zM4 16l5-5 4 4 3-3 4 4M15 9h.01',note:'M5 4h14v16H5zM8 9h8M8 13h8M8 17h5',gps:'M12 21s-7-6-7-11a7 7 0 0 1 14 0c0 5-7 11-7 11M12 8a2 2 0 1 0 .01 0',cal:'M4 6h16v14H4zM4 10h16M8 3v4M16 3v4',bank:'M3 9l9-5 9 5M5 10v8M10 10v8M14 10v8M19 10v8M3 20h18',feed:'M12 3c3 4 6 7 6 11a6 6 0 0 1-12 0c0-2 1-4 2-5 0 2 1 3 2 3 2-2 2-6 2-9',lock:'M6 11h12v9H6zM8 11V8a4 4 0 0 1 8 0v3'};
const ico=(n,z=22)=>`<svg class="i" width="${z}" height="${z}" viewBox="0 0 24 24"><path d="${I[n]}"/></svg>`;
const name=k=>c.p[k]?c.p[k][0].split('|')[TR&&c.p[k][0].includes('|')?1:0]:k,role=k=>t(c.p[k][1]),face=k=>Art.face(c.p[k][2]);
const HANDLE={lawyer:'Lawyer|Avukat',team:'Team chat|Ekip sohbeti',unknown:'Unknown number|Bilinmeyen numara',neighbour:'Neighbour|Komşu',ferit_dr:'Dr. Selin (dentist)|Dr. Selin (dişçi)',aysel_d:'Aysel’s daughter|Aysel’in kızı',audience:'A theatregoer|Bir seyirci',office_cat:'Office cat|Ofis kedisi',seda_friends:'Bride’s friend|Gelinin arkadaşı',guest:'A guest|Bir davetli',aylin_neighbour:'Aylin’s neighbour|Aylin’in komşusu',kerem_fans:'Kerem fan page|Kerem hayran sayfası',cemil_bakery:'Cemil’s bakery|Cemil’in fırını',choir:'Town choir|İlçe korosu',hospital_friends:'Ward friends|Koğuş arkadaşları'};
const nm=k=>c.p[k]?name(k):t(HANDLE[k]||k);
const APPS={msg:['msg','Messages|Mesajlar','#2f8f5b'],calls:['call','Calls|Aramalar','#3d77c2'],pics:['pic','Photos|Galeri','#b0589a'],notes:['note','Notes|Notlar','#c99a2e'],gps:['gps','Places|Konumlar','#c4553d'],cal:['cal','Calendar|Takvim','#7a62c4'],bank:['bank','Bank|Banka','#2f7f8a'],feed:['feed','Fener','#d97a2b'],dm:['msg','Fener messages|Fener mesajları','#a85a20']};
function src(id){const q=c.cl[id],k=q.src;if(k==='*')return T('Deduction','Çıkarım');if(k[0]==='='){return T('Questioning','Sorgu')+': '+nm(k.slice(1))}if(k[0]==='@')return T('Message','Mesaj')+': '+nm(k.slice(1));if(k[0]==='#'){return t(APPS[k.slice(1)][1])}return t(k)}
const txt=id=>t(c.cl[id].t);
const meta=id=>{const q=c.cl[id];return[q.when&&q.when!==''?t(q.when):'',q.w?nm(q.w):'',q.amt||''].filter(Boolean).join(' · ')};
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
function home(){app.innerHTML=`<div id="home" data-scroll="home"><header><h1>${T('Cold Files','Kapanmamış Dosyalar')}</h1><div>${btn('lang',TR?'TR':'EN','ib')}${sndBtn()}</div></header><div class="folders">${CASES.map((k,i)=>{const st=K.cases[k.id];return btn('case:'+k.id,`<span class="tabn">${String(i+1).padStart(2,'0')}</span><b>${esc(t(k.t))}</b><small>${esc(t(k.k))}</small><span class="dif">${[1,2,3,4,5].map(n=>`<i class="${n<=k.d?'on':''}"></i>`).join('')}</span>${st?.done?`<span class="stamp">${T('SOLVED','ÇÖZÜLDÜ')} ${'★'.repeat(stars(st))}</span>`:st?.pin.length?`<span class="stamp open">${T('OPEN','AÇIK')}</span>`:''}`,'folder')}).join('')}</div></div>`}
function intro(){app.innerHTML=`<div id="intro"><div class="sheet paper"><h2>${esc(t(c.t))}</h2><p>${esc(t(c.in))}</p><div class="cast">${Object.keys(c.p).map(k=>`<figure>${face(k)}<figcaption><b>${esc(name(k))}</b><small>${k===c.v?T('Victim','Kurban'):esc(role(k))}</small></figcaption></figure>`).join('')}</div><div class="row">${btn('home',T('Back','Geri'),'bt')}${btn('open',T('Open the file','Dosyayı aç'),'bt go')}</div></div></div>`}
function game(){const tabs=[['desk','desk',T('Desk','Masa')],['phone','phone',T('Phone','Telefon')],['board','board',T('Board','Pano')],['ask','ask',T('Question','Sorgu')],['verdict','gavel',T('Verdict','Karar')]];
  app.innerHTML=`<div id="game"><header>${btn('home',ico('back'),'ib','aria-label="back"')}<h1>${esc(t(c.t))}</h1><div>${btn('hint',ico('hint'),'ib','aria-label="hint"')}${sndBtn()}</div></header><nav>${tabs.map(([k,i,l])=>btn('tab:'+k,ico(i)+`<span>${l}</span>`+(k==='board'&&s.pin.length?`<em>${s.pin.length}</em>`:''),tab===k?'on':'')).join('')}</nav><main id="main"></main></div>`;
  ({desk,phone,board,ask:askView,verdict})[tab]($('#main'))}
// ---------------------------------------------------------------- the desk
function thumb(d){const k=d.k;if(k==='photo')return`<div class="pol">${Art.scene(d.doc,d.items)}</div>`;return`<div class="lines ${k}">${k==='say'?face(d.who):''}<i></i><i></i><i></i><i></i></div>`}
function desk(m){c.docs.forEach((d,i)=>d.doc=c.doc[i][2]);
  m.innerHTML=`<div id="desk" data-scroll="desk"><div class="surface">${c.docs.map((d,i)=>`<button class="doc ${d.k}${s.seen[i]?'':' new'}" data-drag="d${i}" data-a="doc:${i}" style="--r:${((i*47)%7-3)*.7}deg">${thumb(d)}<span>${esc(t(d.title))}</span></button>`).join('')}</div></div>`;
  place(m.querySelector('.surface'),m.querySelectorAll('.doc'),170,178)}
function place(surf,els,w,h){const W=surf.clientWidth,cols=Math.max(2,Math.floor(W/w)),cell=W/cols;let max=0;els.forEach((e,i)=>{const k=e.dataset.drag,p=s.pos[k];e.style.width=Math.min(w-10,cell-10)+'px';let x=p?p[0]*W:(i%cols)*cell+5,y=p?p[1]:Math.floor(i/cols)*h+8;x=Math.max(0,Math.min(x,W-e.offsetWidth));e.style.left=x+'px';e.style.top=y+'px';max=Math.max(max,y+e.offsetHeight)});surf.style.height=max+90+'px'}
function docView(){const d=c.docs[openDoc],k=d.k;let body='';
  if(flipped)body=`<div class="paper back">${d.back.map(l=>line(l.id)).join('')}</div>`;
  else if(k==='photo'){body=`<div class="ph${zoom?' z':''}" data-scroll="photo"><div>${Art.scene(c.doc[openDoc][2],d.items,q=>has(s,q.id))}</div></div><div class="cap">${photoItem==null?`<span class="mute">${T('Tap something in the photograph.','Fotoğrafta bir şeye dokun.')}</span>`:line(d.items[photoItem].id)}</div>`}
  else body=`<div class="paper ${k}" data-scroll="paper">${k==='say'?`<div class="who">${face(d.who)}<div><b>${esc(name(d.who))}</b><small>${esc(role(d.who))}</small></div></div>`:''}<h3>${esc(t(d.title))}</h3>${d.lines.map(l=>line(l.id)).join('')}</div>`;
  overlay(`<div class="view"><div class="vbar"><b>${esc(t(d.title))}</b>${k==='photo'?btn('zoom',ico('zoom'),'ib'):''}${d.back.length?btn('flip',ico('flip'),'ib','aria-label="turn over"'):''}${btn('close',ico('x'),'ib')}</div>${body}</div>`,'doc')}
const line=id=>`<button class="ln${has(s,id)?' pinned':''}" data-a="pin:${id}"><span>${esc(txt(id))}${c.cl[id].amt?` <b>${esc(c.cl[id].amt)}</b>`:''}</span>${ico('pin',16)}</button>`;
// ---------------------------------------------------------------- the phone
const P=()=>c.phone;const appData=k=>({msg:P().chats,calls:P().log,pics:P().shots,notes:P().memo,gps:P().trail,cal:P().diary,bank:P().money,feed:P().wall,dm:P().dms}[k]);
function phone(m){const v=c.p[c.v];let in_='';
  if(!s.unlocked){in_=`<div class="lock">${ico('lock',30)}<b>${esc(name(c.v))}</b><p>${esc(t(c.lock[1]))}</p><div class="dots">${[0,1,2,3].map(i=>`<i class="${i<(ph.code||'').length?'on':''}"></i>`).join('')}</div><div class="keys">${[1,2,3,4,5,6,7,8,9,'',0,'⌫'].map(n=>n===''?'<span></span>':btn('key:'+n,n,'key')).join('')}</div></div>`}
  else if(!ph.app){in_=`<div class="apps"><div class="owner">${Art.face(v[2])}<b>${esc(name(c.v))}</b></div>${Object.entries(APPS).filter(([k])=>appData(k).length).map(([k,[i,l,col]])=>btn('app:'+k,`<i style="background:${col}">${ico(i,26)}</i><span>${esc(t(l))}</span>`,'ap')).join('')}</div>`}
  else{const k=ph.app,chat=(k==='msg'||k==='dm')&&ph.who!=null,g=chat?appData(k).find(q=>q.w===ph.who):null;
    let body='';
    if(chat)body=g.m.map(q=>{const cls='bub'+(q.me?' me':'');if(q.need!==null&&!has(s,q.id)){const ok=!q.need||has(s,q.need);return`<div class="${cls} del"><i>${T('Message deleted','Mesaj silindi')} · ${esc(t(q.when))}</i>${ok?btn('restore:'+q.id,T('Recover','Geri getir'),'bt sm'):`<small>${T('The backup is missing something.','Yedekte bir parça eksik.')}</small>`}</div>`}return btn('pin:'+q.id,`<span>${esc(txt(q.id))}</span><small>${esc(t(q.when))}${q.need!==null?' · '+T('recovered','geri getirildi'):''}</small>`,cls+(has(s,q.id)?' pinned':''))}).join('');
    else if(k==='msg'||k==='dm')body=appData(k).map(q=>btn('chat:'+q.w,`${c.p[q.w]?face(q.w):'<i class="anon">?</i>'}<span><b>${esc(nm(q.w))}</b><small>${esc(q.m[q.m.length-1].need!==null&&!has(s,q.m[q.m.length-1].id)?T('Message deleted','Mesaj silindi'):txt(q.m[q.m.length-1].id))}</small></span>`,'thr')).join('');
    else if(k==='calls')body=P().log.map(q=>btn('pin:'+q.id,`<span><b>${esc(nm(q.w))}</b><small class="${q.dir}">${q.dir==='miss'?T('Missed','Cevapsız'):q.dir==='in'?T('Incoming','Gelen'):T('Outgoing','Giden')} · ${esc(t(q.when))}${q.dur?' · '+q.dur:''}</small></span>${ico('pin',16)}`,'ln'+(has(s,q.id)?' pinned':''))).join('');
    else if(k==='pics')body=P().shots.map(q=>`<figure class="shot"><div>${Art.scene(q.scene,q.items.map(a=>({p:a[0],x:a[1],y:a[2]})))}</div><small>${esc(t(q.when))} · ${esc(t(q.place))}</small>${line(q.id)}</figure>`).join('');
    else if(k==='notes')body=P().memo.map(q=>`<h4>${esc(t(q.title))}</h4>${line(q.id)}`).join('');
    else if(k==='feed')body=P().wall.map(q=>`<article><header>${c.p[q.w]?face(q.w):'<i class="anon">'+esc(nm(q.w)[0])+'</i>'}<b>${esc(nm(q.w))}</b><small>${esc(t(q.when))}</small></header>${q.scene?`<div>${Art.scene(q.scene,(q.items||[]).map(a=>({p:a[0],x:a[1],y:a[2]})))}</div>`:''}${line(q.id)}</article>`).join('');
    else body=appData(k).map(q=>`<small class="when">${esc(t(q.when))}</small>${line(q.id)}`).join('');
    in_=`<div class="pbar">${btn('pback',ico('back'),'ib')}<b>${chat?esc(nm(ph.who)):esc(t(APPS[k][1]))}</b></div><div class="pbody${chat?' chat':''}" data-scroll="p${k}${ph.who}">${body}</div>`}
  m.innerHTML=`<div id="phonewrap"><div class="device">${in_}</div></div>`}
// ---------------------------------------------------------------- the board
function board(m){m.innerHTML=`<div class="seg">${btn('b:strings',T('Strings','İpler'),btab==='strings'?'on':'')}${btn('b:time',T('Timeline','Zaman çizelgesi'),btab==='time'?'on':'')}</div><div id="boardwrap" data-scroll="board"></div>`;const w=$('#boardwrap');
  if(btab==='time')return timeline(w);
  if(!s.pin.length){w.innerHTML=`<p class="empty">${T('Pin lines from papers, the phone and answers. Then tie two that belong together.','Kâğıtlardan, telefondan ve cevaplardan satır iğnele. Sonra birbirine ait ikisini iple bağla.')}</p>`;return}
  w.innerHTML=`<div class="surface cork"><svg class="strings"></svg>${s.pin.map(id=>`<div class="clue${c.cl[id].src==='*'?' idea':''}${sel===id?' sel':''}" data-drag="${id}" data-a="sel:${id}"><button class="rm" data-a="unpin:${id}">×</button><p>${esc(txt(id))}</p><small>${esc(src(id))}${meta(id)?' · '+esc(meta(id)):''}</small></div>`).join('')}</div>`;
  place(w.firstChild,w.querySelectorAll('.clue'),150,158);strings()}
function strings(){const sv=$('.strings');if(!sv)return;const mid=id=>{const e=document.querySelector(`.clue[data-drag="${id}"]`);return e?[e.offsetLeft+e.offsetWidth/2,e.offsetTop+7]:null};sv.innerHTML=s.links.map(i=>{const l=c.links[i],a=mid(l.a),b=mid(l.b),d=mid(l.id);if(!a||!b)return'';return`<path d="M${a} Q${(a[0]+b[0])/2} ${(a[1]+b[1])/2+28} ${b}"/>`+(d?`<path class="thin" d="M${(a[0]+b[0])/2} ${(a[1]+b[1])/2+14} L${d}"/>`:'')}).join('')}
function timeline(w){const found=c.tl.filter(x=>has(s,x)),all=found.length===c.tl.length,mix=found.map((x,i)=>[(x.length*31+x.charCodeAt(x.length-1)*17+x.charCodeAt(0)*7)%97,x]).sort((a,b)=>a[0]-b[0]).map(a=>a[1]);
  if(s.tl){w.innerHTML=`<ol class="tl">${c.tl.map(x=>`<li><b>${esc(txt(x))}</b><small>${esc(src(x))}</small></li>`).join('')}</ol><p class="concl">${esc(txt(c.tlid))}</p>`;return}
  tline=tline.filter(x=>found.includes(x));
  w.innerHTML=`<p class="empty">${found.length} / ${c.tl.length} ${T('moments pinned. Tap them in the order they happened.','an iğnelendi. Olduğu sırayla dokun.')}</p><ol class="tl">${tline.map(x=>`<li>${btn('tl-:'+x,esc(txt(x)),'ln')}</li>`).join('')}</ol><div class="pool">${mix.filter(x=>!tline.includes(x)).map(x=>btn('tl+:'+x,`<span>${esc(txt(x))}</span><small>${esc(src(x))}</small>`,'ln')).join('')}</div>${all&&tline.length===c.tl.length?`<div class="row">${btn('tlcheck',T('This is the order','Sıra bu'),'bt go')}</div>`:''}`}
// ---------------------------------------------------------------- questions
function askView(m){const others=Object.keys(c.asks);if(!who||!c.asks[who])who=others[0];
  m.innerHTML=`<div class="faces">${others.map(k=>btn('who:'+k,face(k)+`<span>${esc(name(k))}</span>`,who===k?'on':'')).join('')}</div><div id="talk" data-scroll="talk${who}"><p class="mute">${esc(name(who))} · ${esc(role(who))}</p>${c.asks[who].map((q,i)=>{if(q.need&&!has(s,q.need))return'';const done=s.asked[who+i];if(!done)return btn('q:'+i,esc(t(q.q)),'q');const broke=s.broke[who+i];return`<div class="bub me">${esc(t(q.q))}</div><button class="bub${has(s,q.id)?' pinned':''}${broke?' lie':''}" data-a="pin:${q.id}"><span>${esc(t(q.a))}</span></button>${broke?`<button class="bub truth${has(s,q.tid)?' pinned':''}" data-a="pin:${q.tid}"><span>${esc(t(q.truth))}</span></button>`:q.brk?btn('show:'+i,T('Show evidence','Kanıt göster'),'bt sm'):btn('doubt:'+i,T('Show evidence','Kanıt göster'),'bt sm')}`}).join('')}</div>`}
function picker(title,then,exclude=[]){overlay(`<div class="view"><div class="vbar"><b>${title}</b>${btn('close',ico('x'),'ib')}</div><div class="paper" data-scroll="pick">${s.pin.filter(x=>!exclude.includes(x)).map(id=>btn(then+':'+id,`<span>${esc(txt(id))}<small>${esc(src(id))}</small></span>`,'ln')).join('')||`<p class="mute">${T('Nothing pinned yet.','Henüz iğnelenen yok.')}</p>`}</div></div>`,'pick')}
// ---------------------------------------------------------------- the verdict
const shuffled=(n,k)=>{const a=[0,1,2,3];let h=0;for(const ch of c.id+k)h=(h*31+ch.charCodeAt(0))>>>0;for(let i=3;i>0;i--){h=(h*1103515245+12345)>>>0;const j=(h>>>16)%(i+1);[a[i],a[j]]=[a[j],a[i]]}return a.slice(0,n)};
function verdict(m){const e=c.end,ready=acc.who&&acc.why!=null&&acc.how!=null&&acc.ev.every(Boolean);
  m.innerHTML=`<div id="verdict" data-scroll="verdict"><h3>${T('Who?','Kim?')}</h3><div class="faces wrap">${Object.keys(c.p).filter(k=>k!==c.v).map(k=>btn('v-who:'+k,face(k)+`<span>${esc(name(k))}</span>`,acc.who===k?'on':'')).join('')}</div>
  <h3>${T('Why?','Neden?')}</h3>${shuffled(4,'why').map(i=>btn('v-why:'+i,esc(t(e.why[i])),'opt'+(acc.why===i?' on':''))).join('')}
  <h3>${T('How?','Nasıl?')}</h3>${shuffled(4,'how').map(i=>btn('v-how:'+i,esc(t(e.how[i])),'opt'+(acc.how===i?' on':''))).join('')}
  <h3>${T('Which three pieces of evidence?','Hangi üç kanıt?')}</h3><p class="mute">${T('Why, how, and what puts them there.','Neden, nasıl ve onu oraya koyan.')}</p>${acc.ev.map((id,i)=>btn('v-slot:'+i,id&&has(s,id)?`<span>${esc(txt(id))}</span>`:`<span class="mute">+ ${T('Evidence','Kanıt')} ${i+1}</span>`,'opt slot')).join('')}
  <div class="row">${btn('accuse',T('Close the file','Dosyayı kapat'),'bt go','style="min-width:200px"'+(ready?'':' disabled'))}</div></div>`}
function result(ok){overlay(`<div class="view"><div class="paper result"><span class="stamp big${ok?'':' open'}">${ok?T('CASE CLOSED','DOSYA KAPANDI'):T('STILL OPEN','DOSYA AÇIK')}</span>${ok?`<p class="st">${'★'.repeat(stars(s))}${'☆'.repeat(3-stars(s))}</p>`:''}<p>${esc(t(ok?c.end.win:c.end.lose))}</p><div class="row">${ok?btn('home',T('All files','Tüm dosyalar'),'bt go')+btn('redo',T('Play again','Baştan oyna'),'bt'):btn('close',T('Keep looking','Aramaya devam'),'bt go')}</div></div></div>`,'result')}
function hint(){s.hints++;save();if(!s.unlocked)return toast(has(s,c.lock[2])?t(c.cl[c.lock[2]].t):T('The code is on the desk, in: ','Kod masada: ')+src(c.lock[2]));
  const want=needs(c).find(id=>!has(s,id));if(!want){return toast(!s.tl?T('Try the timeline.','Zaman çizelgesini dene.'):T('You have what you need. Give your verdict.','Gereken elinde. Kararını ver.'))}
  const l=c.links.find(l=>l.id===want);if(l)return toast(T('On the board, tie: “','Panoda bağla: “')+txt(l.a).slice(0,48)+T('…” with its partner.','…” ve eşi.'));
  if(want===c.tlid)return toast(T('Put the timeline in order.','Zaman çizelgesini sırala.'));toast(T('Look again at: ','Bir daha bak: ')+src(want))}
// ---------------------------------------------------------------- what a touch does
function overlay(h,kind){const keep=ov.dataset.kind===kind?[...ov.querySelectorAll('[data-scroll]')].map(e=>[e.dataset.scroll,e.scrollTop,e.scrollLeft]):[];ov.innerHTML=h;ov.hidden=false;ov.dataset.kind=kind;for(const[k,y,x]of keep){const e=ov.querySelector(`[data-scroll="${k}"]`);if(e){e.scrollTop=y;e.scrollLeft=x}}}
function closeOv(){ov.hidden=true;ov.innerHTML='';ov.dataset.kind='';openDoc=null}
function toggle(id){if(has(s,id)){unpin(s,id);if(sel===id)sel=null;snd.tap()}else{pin(s,id);snd.pin();toast(T('Pinned to the board','Panoya iğnelendi'))}}
let slot=0,asking=0;
function act(a){const i=a.indexOf(':'),k=i<0?a:a.slice(0,i),v=i<0?'':a.slice(i+1);
  if(k==='snd'){K.snd^=1;save()}
  else if(k==='lang'){TR=!TR;K.lang=TR?'tr':'en'}
  else if(k==='case'){c=build(CASES.find(q=>q.id===v));s=K.cases[v]=K.cases[v]||fresh();tab='desk';ph={app:null,who:null};who=null;sel=null;btab='strings';tline=[];acc={who:null,why:null,how:null,ev:[null,null,null]};snd.tap()}
  else if(k==='home'){closeOv();hush();c=null}
  else if(k==='open'){s.open=1;snd.yes()}
  else if(k==='tab'){hush();tab=v;sel=null;snd.tap()}
  else if(k==='doc'){openDoc=+v;s.seen[v]=1;zoom=flipped=false;photoItem=null;save();snd.tap();render();return docView()}
  else if(k==='close'){closeOv()}
  else if(k==='zoom'){zoom=!zoom;return docView()}
  else if(k==='flip'){flipped=!flipped;snd.tap();return docView()}
  else if(k==='pin'){toggle(v);save();if(openDoc!=null){render();return docView()}}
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
  else if(k==='who'){who=v;snd.tap()}
  else if(k==='q'){ask(c,s,who,+v);snd.tap()}
  else if(k==='show'||k==='doubt'){asking=+v;return picker(T('What do you show?','Neyi gösteriyorsun?'),k==='show'?'ev':'no',[c.asks[who][+v].id])}
  else if(k==='ev'){closeOv();if(show(c,s,who,asking,v)){snd.yes();toast(T('That changes the story.','Bu hikâyeyi değiştirdi.'),'good')}else{snd.no();toast(name(who)+T(' shrugs. That proves nothing here.',' omuz silkti. Bu burada bir şey kanıtlamaz.'),'bad')}}
  else if(k==='no'){closeOv();snd.no();toast(name(who)+T(' has nothing to add.',' ekleyecek bir şey bulamadı.'))}
  else if(k==='v-who'){acc.who=v;snd.tap()}
  else if(k==='v-why'){acc.why=+v;snd.tap()}
  else if(k==='v-how'){acc.how=+v;snd.tap()}
  else if(k==='v-slot'){slot=+v;return picker(T('Choose evidence','Kanıt seç'),'v-ev',acc.ev.filter(Boolean))}
  else if(k==='v-ev'){acc.ev[slot]=v;closeOv();snd.pin()}
  else if(k==='accuse'){const ok=judge(c,s,acc.who,acc.why,acc.how,acc.ev);save();ok?snd.win():snd.no();return result(ok)}
  else if(k==='redo'){K.cases[c.id]=s=fresh();closeOv();tab='desk';ph={app:null,who:null};acc={who:null,why:null,how:null,ev:[null,null,null]};tline=[];sel=null}
  save();render()}
// papers and cards: a swipe scrolls, a short hold picks one up (a mouse drags at once), a touch is a tap
let drag=null,moved=false;
const arm=()=>{if(drag){drag.armed=1;drag.d.classList.add('dr')}};
const let_go=()=>{if(!drag)return;clearTimeout(drag.h);drag.d.classList.remove('dr');drag=null};
addEventListener('pointerdown',e=>{moved=false;let_go();const d=e.target.closest('[data-drag]');if(!d||e.target.closest('.rm'))return;drag={d,x:e.clientX,y:e.clientY,l:d.offsetLeft,t:d.offsetTop,id:e.pointerId,armed:0};if(e.pointerType==='mouse')drag.armed=1;else drag.h=setTimeout(arm,190)});
addEventListener('pointermove',e=>{if(!drag||e.pointerId!==drag.id)return;const dx=e.clientX-drag.x,dy=e.clientY-drag.y;if(!moved&&Math.hypot(dx,dy)<9)return;if(!drag.armed)return let_go();moved=true;const{d}=drag,p=d.parentElement;d.classList.add('dr');d.style.left=Math.max(0,Math.min(p.clientWidth-d.offsetWidth,drag.l+dx))+'px';d.style.top=Math.max(0,drag.t+dy)+'px';strings()});
addEventListener('touchmove',e=>{if(drag&&drag.armed&&e.cancelable)e.preventDefault()},{passive:false});
const drop=e=>{if(!drag||e.pointerId!==drag.id)return;const{d}=drag;if(moved){const p=d.parentElement;s.pos[d.dataset.drag]=[d.offsetLeft/p.clientWidth,d.offsetTop];p.style.height=Math.max(p.offsetHeight,d.offsetTop+d.offsetHeight+90)+'px';save()}let_go()};
addEventListener('pointerup',drop);addEventListener('pointercancel',drop);
addEventListener('click',e=>{if(moved){moved=false;e.preventDefault();return}
  const it=e.target.closest('.ph .it');if(it&&openDoc!=null){photoItem=+it.dataset.i;snd.tap();return docView()}
  const b=e.target.closest('[data-a]');if(b&&!b.disabled)return act(b.dataset.a);
  if(e.target===ov&&ov.dataset.kind!=='result')closeOv()});
function back(){if(!ov.hidden){closeOv();return render()}if(!c)return;if(tab==='phone'&&ph.app){act('pback')}else if(s.open&&tab!=='desk')act('tab:desk');else act('home')}
history.pushState(1,'');addEventListener('popstate',()=>{if(c||!ov.hidden){history.pushState(1,'');back()}});
addEventListener('keydown',e=>{if(e.key==='Escape')back()});
addEventListener('resize',()=>{layout();render()});document.addEventListener('contextmenu',e=>e.preventDefault());
layout();render();
})();
