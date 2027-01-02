'use strict';
/* Other phones. The host runs the evening (the box, where things go, the bots, the socks); every phone runs its own animal and tells where it is. The room is ../_net.js. */
const Online={role:'',room:null,code:'',list:[],guests:[],nick:'',state:'',since:0,late:0,
  far(q){return!!this.role&&(q.far||this.role==='guest'&&q.i!==ME)},
  /** A player of another phone moves on as they were going until the next word of them. */
  glide(q){const p=q.p;if(!p.s){p.x+=p.vx*DT;if(!p.g)p.y+=p.vy*DT}},
  send(m){if(this.room&&this.role==='guest')this.room.send(null,m)},
  all(m){if(this.room&&this.role==='host')for(const s of this.guests)this.room.send(s.id,m)},
  put(q){if(this.role==='guest'){if(fits(q))this.send({k:'drop',g:q.g});else Snd.play('no')}else drop(q)},
  sheet(h){page(`<div class="sheet">${h}</div>`)},
  back:()=>`<button class="ink w" data-go="title">${t('Leave','Çık')}</button>`,
  act(a){if(a==='menu'){let n='';try{n=localStorage.getItem(KEY+'.nick')||''}catch(e){}
      if(typeof Net==='undefined'||!Net.can()){this.sheet(`<p>${t('This phone cannot open a room.','Bu telefon oda açamıyor.')}</p><div class="row">${this.back()}</div>`);return}
      this.sheet(`<h2>Online</h2><input id="nick" maxlength="14" placeholder="${t('Your name','Adın')}" value="${Net.nick(n)}"><div class="row"><button class="ink" data-online="host">${t('Open a room','Oda aç')}</button></div><input id="code" maxlength="12" autocapitalize="characters" placeholder="${t('Room code','Oda kodu')}"><div class="row"><button class="ink y" data-online="join">${t('Join','Katıl')}</button>${this.back()}</div><p id="say2"></p>`)}
    else if(a==='host'||a==='join')this.open(a);else if(a==='cast')this.start();else if(a==='stay')closePage()},
  open(what){const nick=Net.nick($('nick').value)||t('Player','Oyuncu'),code=what==='host'?Net.fresh():Net.tidy($('code').value);if(code.length<Net.LEN){$('say2').textContent=t('That is not a room code.','Bu bir oda kodu değil.');return}
    try{localStorage.setItem(KEY+'.nick',nick)}catch(e){}
    this.leave();this.role=what==='host'?'host':'guest';this.code=code;this.nick=nick;this.list=[nick];this.wait();
    const on={room:()=>{},knock:(id,name)=>{const yes=this.role==='host'&&this.guests.length<4&&(!G||G.demo);this.room.admit(id,yes);if(yes){this.guests.push({id,name:Net.nick(name),i:0});this.roster()}},
      msg:(id,m)=>this.take(id,m),live:(id,m)=>this.take(id,m),here:()=>{if(this.role==='host'&&(!G||G.demo))this.roster()},
      away:id=>{if(this.role!=='host')return;const s=this.guests.find(s=>s.id===id);if(!s)return;this.guests=this.guests.filter(q=>q!==s);if(!G||G.demo){this.roster();return}const q=G.pl[s.i];if(q){q.far=false;q.bot=true;q.gone=1;q.ign=new Set();q.stuck=1;q.done=true}},
      host:mine=>{if(!mine&&this.role==='host'){this.leave();G=null;title()}},state:s=>{this.state=s;if(this.role!=='guest')return;if(s==='lost'&&G&&!G.demo){this.leave();G=null;title()}else if(!G||G.demo)this.wait()}};
    Net.open({code,nick,host:what==='host',direct:true,secret:Math.random().toString(36).slice(2),on}).then(r=>{if(this.code===code&&this.role)this.room=r;else r.bye()}).catch(()=>{this.leave();this.act('menu')})},
  roster(){this.list=[this.nick,...this.guests.map(s=>s.name)];this.all({k:'who',l:this.list});this.wait()},
  wait(){const host=this.role==='host';this.sheet(`<h2>${Net.show(this.code)}</h2>${this.list.map(n=>`<p><b>${Net.nick(n)}</b></p>`).join('')}<p>${host?t('The others write this code on their phones.','Diğerleri bu kodu kendi telefonlarına yazar.'):this.state==='ok'||this.state==='fast'?t('Waiting for the host.','Kurucu bekleniyor.'):t('Looking for the room…','Oda aranıyor…')}</p><div class="row">${host?`<button class="ink" data-online="cast"${this.guests.length?'':' disabled'}>${t('Start','Başla')}</button>`:''}${this.back()}</div>`)},
  menu(){if(!$('pg').hidden)return;this.sheet(`<h2>${Net.show(this.code)}</h2><div class="row"><button class="ink" data-online="stay">${t('Carry on','Devam')}</button>${this.back()}</div>`)},
  /** Host: a new evening for everybody in the room; bots fill what is left of the chosen number. */
  start(){if(this.role!=='host'||!this.guests.length)return;this.room.shut=true;const humans=1+this.guests.length,bots=Math.max(0,Math.min(M.bots,5-humans)),who=[M.who];while(who.length<humans+bots){const k=rnd()*6|0;if(!who.includes(k))who.push(k)}
    const set={k:'new',who,humans,map:MK[M.map]||MK[rnd()*MK.length|0],goal:LEN[M.len][1],lv:Plus.level};this.guests.forEach((s,n)=>{s.i=n+1;this.room.send(s.id,{...set,me:n+1})});this.begin({...set,me:0});draft()},
  begin(m){ME=m.me;newGame({who:m.who[0],bots:m.who.length-1,lv:m.lv,goal:m.goal,map:m.map});G.pl.forEach((q,i)=>{q.w=m.who[i];q.bot=i>=m.humans;q.far=this.role==='host'&&i>0&&i<m.humans});paused=false;closePage()},
  take(id,m){if(!m||typeof m!=='object')return;
    if(this.role==='host'){const s=this.guests.find(s=>s.id===id),q=s&&G&&!G.demo&&G.pl[s.i];if(!q)return;
      if(m.k==='take'&&G.phase==='draft')take(q,m.i|0);else if(m.k==='drop'&&G.phase==='build'&&m.g&&!q.done){q.g={k:q.item,x:m.g.x|0,y:m.g.y|0,r:m.g.r&3,f:m.g.f?1:0,id:900+q.i};drop(q)}else if(m.k==='me'&&G.phase==='run')this.hear(q,m.v);return}
    if(m.k==='who'&&Array.isArray(m.l)){this.list=m.l.slice(0,5).map(String);if(!G||G.demo)this.wait();return}
    if(m.k==='new'&&Array.isArray(m.who)&&MAPS[m.map]){this.begin(m);return}
    if(!G||G.demo)return;
    if(m.k==='draft'){G.items=m.items;G.id=m.id;G.round=m.round-1;G.stuck=m.stuck;closePage();draft(m.l.filter(k=>ITEMS[k]))}
    else if(m.k==='took'){const q=G.pl[m.q];if(q)take(q,m.i)}else if(m.k==='build'){G.next=0;placing()}else if(m.k==='put'){const q=G.pl[m.q];if(q){q.g=m.g;drop(q,1)}}else if(m.k==='ready'){G.next=0;ready()}
    else if(m.k==='all'&&G.phase==='run'){m.l.forEach((v,i)=>{if(i!==ME&&G.pl[i])this.set(G.pl[i],v)})}
    else if(m.k==='count'){m.l.forEach((v,i)=>{const q=G.pl[i];if(!q)return;q.p.s=v[0];q.when=v[1];q.p.co=v[2]});G.outs=m.outs.map(([a,b])=>[G.pl[a],G.items.find(o=>o.id===b)]);G.stop=0;count()}},
  pack(q){const p=q.p,r=v=>Math.round(v*100)/100;return[r(p.x),r(p.y),r(p.vx),r(p.vy),p.g,p.f,p.s,p.co,p.kk,p.kb,q.hit||0]},
  set(q,v){if(!Array.isArray(v))return;const p=q.p,was=p.s;[p.x,p.y,p.vx,p.vy,p.g,p.f]=v;if(was)return;p.s=v[6]|0;p.co=v[7]|0;p.kk=v[8];p.kb=v[9];if(p.s===2){q.when=G.tick;q.vf=0;q.seat=G.pl.filter(a=>a.p.s===2).length-1;people()}else if(p.s===1){q.fall={x:p.x+PW/2,y:p.y+PH,vx:-p.f*3,vy:-12,a:0,w:-p.f*7};people()}},
  /** Host: what a guest says of itself; whose thing caught them is kept for the socks. */
  hear(q,v){const was=q.p.s;this.set(q,v);if(!was&&q.p.s===1){const o=G.items.find(o=>o.id===v[10]-1);if(o){G.outs.push([q,o]);const b=G.pl[o.by];if(b&&b!==q)b.kills++}}},
  tick(dt){if(!this.role||!this.room||!G||G.demo)return;
    // a guest who does not answer is not waited for: a thing is taken for them from the box, and their turn to put it down ends
    if(this.role==='host'&&G.phase==='draft'&&G.clock>40){for(const q of G.pl)if(q.far&&!q.item)take(q,G.offer.findIndex(o=>o.by<0))}
    if(this.role==='host'&&G.phase==='build'&&G.clock>53){let any_=0;for(const q of G.pl)if(q.far&&!q.done){q.done=true;any_=1}if(any_&&G.pl.every(q=>q.done))G.next=G.clock+.5}
    if(G.phase!=='run')return;this.since+=dt;this.late+=dt;if(this.since<.07)return;this.since=0;const late=this.late>.3;if(late)this.late=0;
    if(this.role==='guest'){const q=me();const m={k:'me',v:this.pack(q)},done=q.p.s&&!q.told;if(done){q.told=1;this.room.send(null,m)}else if(!this.room.dart(null,m)&&late)this.room.send(null,m)}
    else{const m={k:'all',l:G.pl.map(q=>this.pack(q))};for(const s of this.guests)if(!this.room.dart(s.id,m)&&late)this.room.send(s.id,m)}},
  leave(){const r=this.room;this.room=null;this.role='';this.guests=[];this.list=[];this.code='';ME=0;if(r)r.bye()}};
/* the host tells what happened by doing it and then saying so */
const live=()=>Online.role==='host'&&!G.demo;
{const d=draft;draft=g=>{d(g);if(live())Online.all({k:'draft',l:G.offer.map(o=>o.k),items:G.items,id:G.id,round:G.round,stuck:G.stuck})};
 const tk=take;take=(q,i)=>{const had=q.item;tk(q,i);if(Online.role==='host'&&!had&&q.item)Online.all({k:'took',q:q.i,i})};
 const pl=placing;placing=()=>{if(live())Online.all({k:'build'});pl()};
 const dr=drop;drop=(q,f)=>{const was=q.done,g={...q.g};dr(q,f);if(Online.role==='host'&&!was&&q.done)Online.all({k:'put',q:q.i,g})};
 const rd=ready;ready=()=>{if(live())Online.all({k:'ready'});rd();for(const q of G.pl){q.told=0;q.hit=0;if(q.gone){q.p.s=1}}};
 const hd=heard;heard=(k,p,o)=>{if(k==='out'&&o){const q=G.pl.find(q=>q.p===p);if(q)q.hit=o.id+1}hd(k,p,o)};
 const ct=count;count=()=>{if(live())Online.all({k:'count',l:G.pl.map(q=>[q.p.s,q.when||0,q.p.co]),outs:G.outs.filter(([q,o])=>o).map(([q,o])=>[q.i,o.id])});ct()}}
