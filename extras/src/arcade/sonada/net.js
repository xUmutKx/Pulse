'use strict';
/* Other phones: one of them is the host and plays the world; the others send their thumbs and get the world back many times a second. The room is ../_net.js (code, sealed letters). */
const Online={role:'',room:null,code:'',list:[],guests:[],q:0,at:0,since:0,late:0,taps:0,meds:0,nick:'',state:'',
  card(h){page(`<div class="card">${h}</div>`)},
  act(a){if(a==='menu'){let n='';try{n=localStorage.getItem(KEY+'.nick')||''}catch(e){}
      if(typeof Net==='undefined'||!Net.can()){this.card(`<p>${t('This phone cannot open a room.','Bu telefon oda açamıyor.')}</p><div class="row"><button class="pill" data-menu="1">${t('Back','Geri')}</button></div>`);return}
      this.card(`<h1>Online</h1><input id="nick" maxlength="14" placeholder="${t('Your name','Adın')}" value="${Net.nick(n)}"><div class="row"><button class="go" data-online="host">${t('Open a room','Oda aç')}</button></div><input id="code" maxlength="12" autocapitalize="characters" placeholder="${t('Room code','Oda kodu')}"><div class="row"><button class="pill" data-online="join">${t('Join','Katıl')}</button><button class="pill" data-menu="1">${t('Back','Geri')}</button></div><p id="say"></p>`)}
    else if(a==='host'||a==='join')this.open(a);else if(a==='cast')this.start()},
  open(what){const nick=Net.nick($('nick').value)||t('Player','Oyuncu'),code=what==='host'?Net.fresh():Net.tidy($('code').value);if(code.length<Net.LEN){$('say').textContent=t('That is not a room code.','Bu bir oda kodu değil.');return}
    try{localStorage.setItem(KEY+'.nick',nick)}catch(e){}
    this.leave();this.role=what==='host'?'host':'guest';this.code=code;this.nick=nick;this.list=[nick];this.wait();
    const on={room:()=>{},knock:(id,name)=>{const yes=this.role==='host'&&!G&&this.guests.length<7;this.room.admit(id,yes);if(yes){this.guests.push({id,name:Net.nick(name),taps:0,meds:0,i:0});this.roster()}},
      msg:(id,m)=>this.take(id,m),live:(id,m)=>this.take(id,m),here:()=>{if(this.role==='host'&&!G)this.roster()},
      away:id=>{if(this.role!=='host')return;const s=this.guests.find(s=>s.id===id);if(!s)return;this.guests=this.guests.filter(q=>q!==s);if(!G)this.roster();else if(G.tanks[s.i]){G.tanks[s.i].bot=true}},
      host:mine=>{if(!mine&&this.role==='host')menu()},state:s=>{this.state=s;if(this.role!=='guest')return;if(s==='lost'&&G)menu();else if(!G)this.wait()}};
    Net.open({code,nick,host:what==='host',direct:true,secret:Math.random().toString(36).slice(2),on}).then(r=>{if(this.code===code&&this.role)this.room=r;else r.bye()}).catch(()=>{this.leave();this.act('menu')})},
  roster(){this.list=[this.nick,...this.guests.map(s=>s.name)];for(const s of this.guests)this.room.send(s.id,{k:'who',l:this.list});this.wait()},
  wait(){const host=this.role==='host';this.card(`<h1>${Net.show(this.code)}</h1>${this.list.map(n=>`<p><b>${Net.nick(n)}</b></p>`).join('')}<p>${host?t('The others write this code on their phones.','Diğerleri bu kodu kendi telefonlarına yazar.'):this.state==='ok'||this.state==='fast'?t('Waiting for the host.','Kurucu bekleniyor.'):t('Looking for the room…','Oda aranıyor…')}</p><div class="row">${host?`<button class="go" data-online="cast"${this.guests.length?'':' disabled'}>${t('Start','Başla')}</button>`:''}<button class="pill" data-menu="1">${t('Leave','Çık')}</button></div>`)},
  start(){if(this.role!=='host'||!this.guests.length)return;this.room.shut=true;this.guests.forEach((s,q)=>{s.i=q+1;s.taps=s.meds=0});ME=0;newGame([this.nick,...this.guests.map(s=>s.name)]);shown();this.late=1},
  leave(){const r=this.room;this.room=null;this.role='';this.guests=[];this.list=[];this.code='';this.q=this.at=this.taps=this.meds=0;if(r)r.bye()},
  // ------------------------------------------------ the host's side
  pack(s){const n=Math.round,o=G.tanks[s.i];return{k:'s',q:this.q,me:s.i,map:G.map,mode:G.mode,man:G.man?1:0,tm:+G.time.toFixed(2),br:G.broken,sc:G.score,z:n(G.zone.r),msg:G.msg,over:G.over,
    t:G.tanks.map(k=>[n(k.x),n(k.y),+k.a.toFixed(2),+k.t.toFixed(2),Math.ceil(k.hp),n(k.ar),k.out,+Math.max(0,k.fall).toFixed(2),n(k.vx||0),n(k.vy||0),k.team,k.flag,k.bot?k.name:k.i?k.name:this.nick,k.col,k.kills,k.deaths,k.place||0,Math.min(99,k.wait)|0,+k.cd.toFixed(2),k.sel,k.med,+Math.max(0,k.boost).toFixed(1),k.inv.map(w=>[w.k,w.ammo]),k.hat|0,k.skin|0]),
    s:G.shots.filter(q=>hyp(q.x-o.x,q.y-o.y)<VIEW+250).map(q=>[n(q.x),n(q.y),n(q.vx),n(q.vy),q.c,q.big?1:0]),l:G.loot.filter(q=>hyp(q.x-o.x,q.y-o.y)<VIEW+150).map(q=>[q.x,q.y,q.k]),f:G.flags.map(f=>[n(f.x),n(f.y),f.by,f.team])}},
  send(dt){if(this.role!=='host'||!this.room||!G)return;this.since+=dt;this.late+=dt;if(this.since<.07)return;this.since=0;this.q++;const late=this.late>.35;if(late)this.late=0;for(const s of this.guests){const m=this.pack(s);if(!this.room.dart(s.id,m)&&late)this.room.send(s.id,m)}},
  take(id,m){if(!m||typeof m!=='object')return;
    if(this.role==='host'){const s=this.guests.find(s=>s.id===id),k=s&&G&&G.tanks[s.i];if(!k||m.k!=='in')return;const v=w=>Number.isFinite(w)?cl(w,-1,1):0;k.in.x=v(m.x);k.in.y=v(m.y);k.in.aim=Number.isFinite(m.a)?m.a:null;k.in.fire=!!m.f;if((m.tp|0)>s.taps){s.taps=m.tp|0;k.in.tap=true}if((m.md|0)>s.meds){s.meds=m.md|0;heal(k)}const n=m.s|0;if(n===0||k.inv[n-1])k.sel=n;return}
    if(m.k==='who'&&Array.isArray(m.l)){this.list=m.l.slice(0,8).map(String);if(!G)this.wait();return}
    if(m.k==='s'&&m.q>this.at)this.apply(m)},
  // ------------------------------------------------ a guest's side
  apply(m){if(!MAPS[m.map]||!Array.isArray(m.t)||!(m.me>0&&m.me<m.t.length))return;this.at=m.q;ME=m.me;
    const fresh=!G||G.over&&!m.over;if(fresh){G={m:MAPS[m.map],map:m.map,man:!!m.man,mode:m.mode,grid:field(MAPS[m.map],m.mode),done:0,time:0,tanks:[],shots:[],loot:[],fx:[],score:[0,0],over:null,zone:{x:SIZE/2,y:SIZE/2,r:m.z},flags:[],base:[[0,0],[0,0]],msg:null};
      const b=spots('B');G.base=[0,1].map(s=>{const l=b.filter(([x])=>(x>SIZE/2)===!!s);return[l.reduce((a,p)=>a+p[0],0)/l.length,l.reduce((a,p)=>a+p[1],0)/l.length]})}
    for(const key of(m.br||[]).slice(G.done)){const[i,j]=String(key).split(',').map(Number);if(G.grid[j]&&G.grid[j][i]==='x'){G.grid[j][i]='.';if(!fresh)boom((i+.5)*CELL,(j+.5)*CELL,'#c98a52',14,200)}}G.done=(m.br||[]).length;
    const was=G.tanks;G.tanks=m.t.map((a,i)=>{const k={i,x:a[0],y:a[1],a:a[2],t:a[3],hp:a[4],ar:a[5],out:a[6],fall:a[7],vx:a[8],vy:a[9],team:a[10],flag:a[11],name:i===ME?t('You','Sen'):Net.nick(a[12]),col:String(a[13]),kills:a[14],deaths:a[15],place:a[16],wait:a[17],cd:a[18],sel:a[19],med:a[20],boost:a[21],inv:a[22].filter(w=>GUNS[w[0]]).map(w=>({k:w[0],ammo:w[1]})),hat:a[23]|0,skin:a[24]|0,walk:was[i]?was[i].walk:0,hit:was[i]&&was[i].hp>a[4]?.15:0,bot:false,in:was[i]?was[i].in:{}};
      if(was[i]&&!was[i].out&&k.out){boom(k.x,k.y,'#ff6a2a',26,320);boom(k.x,k.y,k.col,14,260)}return k});
    if(fresh)shown();
    G.time=m.tm;G.score=m.sc;G.zone.r=m.z;G.msg=m.msg;G.shots=m.s.map(a=>({x:a[0],y:a[1],vx:a[2],vy:a[3],c:String(a[4]),big:!!a[5]}));G.loot=m.l.filter(a=>LOOT[a[2]]).map(a=>({x:a[0],y:a[1],k:a[2]}));G.flags=m.f.map(a=>({x:a[0],y:a[1],by:a[2],team:a[3]}));
    if(m.over&&!G.over)finish(m.over)},
  /** Between two letters of the host the world goes on as it was going; the thumbs are sent off. */
  guest(dt){if(!G||!this.room)return;for(const k of G.tanks){if(k.out)continue;k.x+=(k.vx||0)*dt;k.y+=(k.vy||0)*dt;k.hit-=dt;if(hyp(k.vx||0,k.vy||0)>30)k.walk+=dt*13}for(const s of G.shots){s.x+=s.vx*dt;s.y+=s.vy*dt}
    for(const p of G.fx){p.life-=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.z=Math.max(0,p.z+p.vz*dt);p.vz-=600*dt}G.fx=G.fx.filter(p=>p.life>0);
    if(me.tap){me.tap=false;this.taps++}this.since+=dt;if(this.since<.06)return;this.since=0;const m={k:'in',x:Math.round(me.x*50)/50,y:Math.round(me.y*50)/50,a:me.aim===null?null:+me.aim.toFixed(2),f:me.fire?1:0,tp:this.taps,md:this.meds,s:G.tanks[ME].in.sel??G.tanks[ME].sel};
    this.late+=.06;const s=JSON.stringify(m);if(!this.room.dart(null,m)&&(s!==this.sent||this.late>.5)){this.room.send(null,m);this.sent=s;this.late=0}}};
