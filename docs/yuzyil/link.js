/* The journey two people share. One page (the host's) holds it; the other tries its own moves at once and is set right by what comes back.
   The road between them is ../_net.js: a room with a code, sealed letters over public relays, and the host lets in who knocks. Nobody sees an address unless both want to speak by voice. */
'use strict';
const WIRE=1,PUZ={},CH=[],RID=(id,def)=>{PUZ[id]={id,...def}};
const G={J:null,mode:'solo',me:0,rooms:[null,null],pend:[],aid:0,ack:0,clockT:0,
  get R(){return this.rooms[this.me]},get P(){return PUZ[CH[this.J.ch].rooms[this.J.room]]},
  D(){const J=this.J,k=J.n+'|'+J.ch+'|'+J.room+'|'+J.st+'|'+J.lv+'|'+J.flip+'|'+J.seed;if(this.dk!==k){this.dk=k;this.dv=makeStage(this.P,J)}return this.dv},
  fresh(ch=0,room=0){const K=Keep.d;if(!K.seed)K.seed=(Math.random()*4e9>>>0)||7;this.J={v:WIRE,seed:K.seed,ch,room,st:0,s:null,n:1,won:0,hint:0,at:[0,0],flip:K.flip,lv:K.lv,t0:0,sides:{},letters:K.letters,end:null};this.J.s=copy(this.P.start(this.D(),this.J.lv))},
  // ---------------------------------------------------------------- moves
  /** A move of mine in the riddle. Answers false when it does nothing. */
  act(v){const J=this.J;if(!J||J.won||UI.busy)return false;const s=copy(J.s);let r;try{r=this.P.act(s,this.D(),this.me,v)}catch(e){console.warn(e);r=false}if(r===false)return false;if(this.mode==='guest'){const id=++this.aid;this.pend.push({id,v});Link.send({t:'a',n:J.n,id,v});J.s=s;this.sync()}else{J.s=s;this.sync();this.check();Link.tell()}return true},
  /** The host's page plays what the other one sent. */
  their(m){const J=this.J,who=1-this.me;this.ack=Math.max(this.ack,m.id|0);if(m.n!==J.n||J.won){Link.tell();return}const s=copy(J.s);let r;try{r=this.P.act(s,this.D(),who,m.v)}catch(e){r=false}if(r!==false){J.s=s;this.sync();this.check()}Link.tell()},
  check(){const J=this.J;if(this.mode==='guest'||J.won)return;if(this.P.won(J.s,this.D())){J.won=1;this.onWon();Link.tell();const n=J.n;setTimeout(()=>{if(this.J===J&&J.n===n)this.next()},2600)}},
  next(){const J=this.J,P=this.P;if(J.st+1<(P.stages||3)){J.st++;J.n++;J.won=0;J.hint=0;J.s=null;J.s=copy(P.start(this.D(),J.lv));this.mountAll()}else{J.won=2;this.openAll()}Link.tell(true)},
  /** One stands in the open door. When both do, on they go. */
  door(who){const J=this.J;if(J.won!==2||J.at[who])return;J.at[who]=1;if(this.mode==='solo')J.at=[1,1];if(J.at[0]&&J.at[1])this.onward();else{Link.tell(true);UI.state()}},
  onward(){const J=this.J,c=CH[J.ch],id=c.rooms[J.room];Keep.d.rooms[id]=1;J.n++;J.at=[0,0];J.won=0;J.st=0;J.hint=0;J.s=null;if(J.room+1<c.rooms.length)J.room++;else{Keep.d.done[c.id]=1;J.end=c.id;J.won=3;Keep.save();Link.tell(true);UI.chapterEnd(c);return}J.s=copy(this.P.start(this.D(),J.lv));this.enter();Link.tell(true)},
  /** The next chapter: the two change places in time. */
  nextChapter(ch){const J=this.J;if(ch>=CH.length)return;J.ch=ch;J.room=0;J.st=0;J.won=0;J.n++;J.at=[0,0];J.hint=0;J.end=null;J.s=null;if(this.mode!=='solo'){for(const k in J.sides)J.sides[k]=1-J.sides[k];this.me=J.sides[Link.id]}J.s=copy(this.P.start(this.D(),J.lv));this.enter();Link.tell(true)},
  hint(lv){const J=this.J;if(this.mode==='guest'){Link.send({t:'h',n:J.n,v:lv});return}if(lv>J.hint&&!J.won){J.hint=lv;Keep.d.hints++;if(lv>=3){const d=this.D();let s=copy(this.P.start(d,J.lv));for(const[w,a]of this.P.sol(d,s))this.P.act(s,d,w,a);J.s=s;this.sync();this.check()}Link.tell(true)}UI.hints()},
  // ---------------------------------------------------------------- what is seen of it
  sync(){const J=this.J;for(const i of[0,1]){const R=this.rooms[i];if(R&&R.view&&R.view.sync&&R.n===J.n){Era.old=i;try{R.view.sync(J.s,i===this.me)}catch(e){console.error(this.P.id,e)}}}Era.old=this.me;UI.state();this.keep()},
  keep(){clearTimeout(this.kt);this.kt=setTimeout(()=>{const J=this.J,K=Keep.d;if(!J)return;Object.assign(K,{ch:J.ch,room:J.room,st:J.st,s:J.won?null:J.s,seed:J.seed,flip:J.flip,lv:J.lv,on:1});if(J.letters)K.letters=J.letters;K.me=this.me;Keep.save()},400)},
  mount(i){const R=this.rooms[i],J=this.J,P=this.P;if(!R)return;Era.old=i;R.n=J.n;const d=this.D();R.view=R.mount(r=>{try{return(i?P.then:P.now).call(P,r,d,v=>{if(this.me!==i)return false;const ok=this.act(v);if(ok===false)Snd.no();return ok},J)||{}}catch(e){console.error(P.id,e);return{}}});R.stages(J.won===2?9:J.st,P.stages||3);if(R.view.sync)try{R.view.sync(J.s,false)}catch(e){console.error(P.id,e)}Era.old=this.me},
  mountAll(){if(Me.near)Me.leave();for(const i of[0,1])this.mount(i);Tex.ready();UI.state();UI.stage()},
  onWon(){Snd.done(this.J.st);for(const i of[0,1]){const R=this.rooms[i];if(R)R.stages(this.J.st+1,this.P.stages||3)}Keep.d.solved++;UI.state()},
  openAll(){for(const R of this.rooms)if(R){R.stages(9,this.P.stages||3);R.openDoor()}if(Me.near)setTimeout(()=>Me.leave(),500);UI.state()},
  /** Walks into the room the journey is in. */
  async enter(){const J=this.J,P=this.P;UI.busy=true;await UI.dark(true);for(const i of[0,1])if(this.rooms[i]){this.rooms[i].end();this.rooms[i]=null}Me.near=null;Me.back=0;UI.near(false);const c=CH[J.ch];Heal.value=clamp(J.ch/9,0,1);
    for(const i of this.mode==='solo'?[this.me,1-this.me]:[this.me]){const o={...c.room,...(P.room||{}),era:i};if(typeof P.shell==='function')Object.assign(o,P.shell(i));const R=this.rooms[i]=new Room(o);if(P.decor)P.decor.call(P,R,i);if(c.decor&&!P.bare)c.decor(R,i);this.mount(i)}
    Era.old=this.me;await Promise.race([Tex.ready(),new Promise(ok=>setTimeout(ok,6000))]);this.look();Snd.place(P.snd||c.snd||'sea');if(J.won===2)this.openAll();UI.room();UI.state();await UI.dark(false);UI.busy=false;this.t1=performance.now();this.keep()},
  look(){const R=this.R;for(const q of this.rooms)if(q)Gfx.scene.remove(q.root);R.enter();Me.R=R;Me.near=null;Me.back=0;Me.fy=null},
  /** Alone: to the other side of the hundred years. */
  swap(){if(this.mode!=='solo'||UI.busy)return;Me.leave();this.me=1-this.me;Era.old=this.me;Gfx.scene.remove(this.rooms[1-this.me].root);this.rooms[this.me].enter();Me.R=this.rooms[this.me];Me.fy=null;Snd.radio();UI.flash();UI.state();UI.room(true)},
  // ---------------------------------------------------------------- what the host says
  take(j,ack){const o=this.J,first=!o||!this.rooms[this.me];if(!j||j.v!==WIRE||!CH[j.ch]||!CH[j.ch].rooms[j.room])return;const me=j.sides[Link.id]??1;this.pend=this.pend.filter(p=>p.id>ack);this.J=j;const ch=first||o.ch!==j.ch||o.room!==j.room||me!==this.me||o.end&&!j.end;this.me=me;
    if(j.end){if(!o||!o.end){Keep.d.done[j.end]=1;Keep.save();UI.chapterEnd(CH[j.ch])}return}if(ch){this.pend=[];this.enter();return}
    if(o.n!==j.n){this.pend=[];if(j.won===2){if(o.won!==2)this.openAll()}else this.mountAll()}else{if(j.won&&!o.won)this.onWon();if(j.won===2&&o.won!==2)this.openAll();if(j.hint!==o.hint)UI.hints(true);for(const p of this.pend){const s=copy(j.s);try{if(this.P.act(s,this.D(),this.me,p.v)!==false)j.s=s}catch(e){}}this.sync()}UI.state()}};
function makeStage(P,J){return P.make(new Rng(hash(J.seed+':'+P.id+':'+J.st+':'+J.flip+':'+J.lv)),J.st,J.lv)}
/* ---- the road to the other one */
const Link={room:null,id:'',other:null,nick:'',near:false,lag:0,
  get up(){return!!this.room&&!!this.other&&this.near},
  async open(code,host,proof){this.close();const on={room(){},knock:(id,n)=>UI.knock(id,n),here:(id,back,n)=>this.here(id,n),away:id=>this.away(id),msg:(id,m)=>{try{this.got(id,m)}catch(e){console.warn(e)}},state:s=>UI.net(s),host:mine=>this.turned(mine)};let sec=null;try{sec=localStorage.getItem('yuzyil.me')}catch(e){}if(!sec||sec.length<16){sec=Net.hex(Net.rnd(16));try{localStorage.setItem('yuzyil.me',sec)}catch(e){}}
    const r=this.room=new Net.Room({code:code||Net.fresh(),nick:Keep.set.nick,host,direct:false,proof:proof||'',on});await r.start(sec);if(this.room!==r)return;this.id=r.id;G.mode=host?'host':'guest';G.pend=[];G.ack=0;try{localStorage.setItem('yuzyil.room',JSON.stringify({code:r.code,proof:r.proof,t:Date.now()}))}catch(e){}return r},
  close(leave){const r=this.room;Voice.end();this.room=null;this.other=null;this.near=false;if(leave)try{localStorage.removeItem('yuzyil.room')}catch(e){}if(r)leave?r.bye():r.close()},
  here(id,n){if(this.other&&this.other!==id&&this.near){this.room.kick(id);return}this.other=id;this.near=true;this.nick=n||this.nick;const J=G.J;if(J&&G.mode==='host'){if(J.sides[this.id]==null)J.sides[this.id]=G.me;for(const k in J.sides)if(k!==this.id&&k!==id)delete J.sides[k];J.sides[id]=1-J.sides[this.id]}this.send({t:'hi',v:WIRE,nick:Keep.set.nick});if(J&&G.started)this.tell(true);UI.friend(true);this.room.shut=true},
  away(id){if(id!==this.other)return;this.near=false;this.room.shut=false;UI.friend(false)},
  /** This page became the host, or is no longer: the journey goes on with what this page knows. */
  turned(mine){G.mode=mine?'host':'guest';G.pend=[];if(mine){this.near=false;UI.friend(false)}UI.state()},
  send(o){const r=this.room;if(r)r.send(r.mine?this.other:r.hostId,{k:'x',...o})},
  tell(now){if(G.mode!=='host'||!this.near)return;if(this.tt&&!now)return;clearTimeout(this.tt);this.tt=setTimeout(()=>{this.tt=0;this.send({t:'j',j:G.J,ack:G.ack})},now?0:70)},
  got(id,m){if(!m||m.k!=='x')return;const mine=this.room.mine;if(mine&&id!==this.other)return;if(!mine){if(this.other!==id||!this.near){this.other=id;this.near=true;UI.friend(true)}}
    if(m.t==='hi'){this.nick=Net.nick(m.nick)||this.nick;if(!mine)this.send({t:'hi',v:WIRE,nick:Keep.set.nick});if(m.v!==WIRE)UI.toast(t('The two of you have different versions of the game. Load the page again on both.','İkinizde oyunun farklı sürümleri var. Sayfayı ikiniz de yeniden açın.'),9);UI.state()}
    else if(m.t==='j'&&!mine){G.started=1;UI.begin();G.take(m.j,m.ack|0)}
    else if(m.t==='a'&&mine&&G.J){G.their(m)}
    else if(m.t==='d'&&mine){if(m.n===G.J.n)G.door(1-G.me)}
    else if(m.t==='h'&&mine){if(m.n===G.J.n)G.hint(clamp(m.v|0,1,3))}
    else if(m.t==='w'&&mine&&G.J.end){UI.ready(1-G.me)}
    else if(m.t==='l'&&typeof m.v==='string'){G.J.letters[mine?1-G.me:1-G.me]=m.v.slice(0,600);G.keep();if(mine)this.tell()}
    else if(m.t==='c'){Radio.hear(m)}
    else if(m.t==='v')Voice.got(m);
    else if(m.t==='e')Ending.got(m)}};
/* ---- speaking: only when both want it, for it needs a direct road, and on that the two can see each other's address */
const Voice={want:0,theirs:0,pc:null,on:false,mute:false,
  async ask(){if(!Link.up)return;if(this.want){this.end();Link.send({t:'v',a:'no'});UI.state();return}if(!navigator.mediaDevices||typeof RTCPeerConnection==='undefined'){UI.toast(t('This device gives no microphone to the page. Use a phone call, or write on the radio.','Bu cihaz sayfaya mikrofon vermiyor. Telefonla konuşun ya da telsize yazın.'));return}
    try{this.mic=await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:true,noiseSuppression:true}})}catch(e){UI.toast(t('No microphone: permission was not given.','Mikrofon yok: izin verilmedi.'));return}this.want=1;Link.send({t:'v',a:'yes'});UI.state();if(this.theirs)this.start()},
  peer(){const p=this.pc=new RTCPeerConnection({iceServers:[{urls:window.NET_STUN||['stun:stun.cloudflare.com:3478','stun:stun.l.google.com:19302']}]});for(const k of this.mic.getTracks())p.addTrack(k,this.mic);p.ontrack=e=>{const a=this.au||(this.au=new Audio());a.srcObject=e.streams[0]||new MediaStream([e.track]);a.play().catch(()=>{})};p.onconnectionstatechange=()=>{this.on=p.connectionState==='connected';if(p.connectionState==='failed'&&this.pc===p){UI.toast(t('The two phones found no direct way to each other for voice.','İki telefon ses için birbirine doğrudan yol bulamadı.'));this.end()}UI.state()};return p},
  done:p=>new Promise(ok=>{if(p.iceGatheringState==='complete')return ok();setTimeout(ok,2200);p.addEventListener('icegatheringstatechange',()=>{if(p.iceGatheringState==='complete')ok()})}),
  async start(){if(G.mode!=='host'||this.pc)return;const p=this.peer();await p.setLocalDescription(await p.createOffer());await this.done(p);Link.send({t:'v',a:'sdp',d:{type:p.localDescription.type,sdp:p.localDescription.sdp}})},
  async got(m){if(m.a==='yes'){this.theirs=1;if(this.want)this.start();else UI.toast(t('Your partner wants to speak by voice. Press the microphone if you want it too. You two could then see each other’s network address.','Eşin sesli konuşmak istiyor. Sen de istersen mikrofona bas. O zaman ikiniz birbirinizin ağ adresini görebilirsiniz.'),10);UI.state()}else if(m.a==='no'){this.theirs=0;this.end();UI.state()}else if(m.a==='sdp'&&this.want&&m.d){if(m.d.type==='offer'){if(this.pc)this.pc.close();const p=this.peer();await p.setRemoteDescription(m.d);await p.setLocalDescription(await p.createAnswer());await this.done(p);Link.send({t:'v',a:'sdp',d:{type:p.localDescription.type,sdp:p.localDescription.sdp}})}else if(this.pc&&m.d.type==='answer')await this.pc.setRemoteDescription(m.d)}},
  end(){this.want=0;this.on=false;if(this.pc)this.pc.close();this.pc=null;if(this.mic)for(const k of this.mic.getTracks())k.stop();this.mic=null}};
