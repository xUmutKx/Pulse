/* A private room for up to a dozen people, from page to page, with no server of ours.
   Finding each other: a few public Nostr relays carry short-lived notes (kinds 20000..29999, which relays pass on and do not keep). All they see is a topic and sealed
   letters: topic and key both come from the room's code (PBKDF2), and what is meant for one player only is sealed once more with a key those two alone share (ECDH).
   Who comes with the code only knocks, with a name and nothing else; the host lets them in or not, and while a game goes on the door is shut to strangers. A relay sees the
   network address of whoever talks to it, a topic that means nothing, and sealed letters; the others at the table see no address at all. Only when BOTH the host and a guest have said so
   (a game that is too fast for the relays) do those two connect directly (WebRTC), and then these two can see each other's address; guests never connect to each other.
   One of the room is its host. Everyone else talks to the host alone; when the host is gone the one who came next takes over.
   Nothing here knows of any game: Net.open({code, nick, host, hide, on}) gives a room; [on] is told room(), knock(id, name), msg(id, m), here(id, back), away(id), host(mine), state(word). */
const Net=(()=>{
  const RELAYS=window.NET_RELAYS||['wss://relay.primal.net','wss://relay.damus.io','wss://relay.ditto.pub','wss://relay.snort.social','wss://nostr.data.haus','wss://nostr-pub.wellorder.net'],STUN=window.NET_STUN||['stun:stun.cloudflare.com:3478','stun:stun.l.google.com:19302'];
  const enc=new TextEncoder(),dec=new TextDecoder(),C=()=>crypto.subtle,rnd=n=>crypto.getRandomValues(new Uint8Array(n)),hex=b=>Array.from(new Uint8Array(b),v=>v.toString(16).padStart(2,'0')).join(''),sha=async b=>new Uint8Array(await C().digest('SHA-256',b)),now=()=>Date.now();
  const b64=u=>{let s='';for(let i=0;i<u.length;i+=4096)s+=String.fromCharCode(...u.subarray(i,i+4096));return btoa(s)},un64=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0));

  // ---------------------------------------------------------------- the signature relays ask for (BIP 340), made with a key thrown away with the page
  const P=2n**256n-2n**32n-977n,N=0xfffffffffffffffffffffffffffffffebaaedce6af48a03bbfd25e8cd0364141n,GX=0x79be667ef9dcbbac55a06295ce870b07029bfcdb2dce28d959f2815b16f81798n,GY=0x483ada7726a3c4655da4fbfc0e1108a8fd17b448a68554199c47d08ffb10d4b8n;
  const mod=(a,m=P)=>{const r=a%m;return r<0n?r+m:r},inv=a=>{let r=1n,e=P-2n;for(a=mod(a);e;e>>=1n){if(e&1n)r=r*a%P;a=a*a%P}return r},big=b=>BigInt('0x'+hex(b)),out=v=>Uint8Array.from(v.toString(16).padStart(64,'0').match(/../g),h=>parseInt(h,16));
  const dbl=([x,y,z])=>{const a=x*x%P,b=y*y%P,c=b*b%P,d=mod(2n*((x+b)*(x+b)-a-c)),e=3n*a%P,X=mod(e*e-2n*d);return[X,mod(e*(d-X)-8n*c),2n*y*z%P]};
  /** [p] and a point [x, y] with z = 1. */
  const plus=([x,y,z],[a,b])=>{if(!z)return[a,b,1n];const q=z*z%P,u=a*q%P,s=b*q%P*z%P,h=mod(u-x),r=mod(2n*(s-y));if(!h)return r?[0n,1n,0n]:dbl([x,y,z]);const i=4n*h*h%P,j=h*i%P,v=x*i%P,X=mod(r*r-j-2n*v);return[X,mod(r*(v-X)-2n*y*j),mod((z+h)*(z+h)-q-h*h)]};
  const flat=([x,y,z])=>{const i=inv(z),q=i*i%P;return[x*q%P,y*q%P*i%P]};let steps=null;
  function times(k){if(!steps){steps=[[GX,GY]];let p=[GX,GY,1n];for(let i=1;i<256;i++)steps.push(flat(p=dbl(p)))}let r=[0n,1n,0n];for(let i=0;k;i++,k>>=1n)if(k&1n)r=plus(r,steps[i]);return flat(r)}
  const tagged=async(tag,...l)=>{const h=await sha(enc.encode(tag)),b=new Uint8Array(64+l.reduce((a,x)=>a+x.length,0));b.set(h);b.set(h,32);let at=64;for(const x of l){b.set(x,at);at+=x.length}return big(await sha(b))};
  function signer(){let d=mod(big(rnd(32)),N-1n)+1n;const[x,y]=times(d);if(y&1n)d=N-d;const px=out(x);return{pub:hex(px),async sign(m){let k=mod(big(rnd(32)),N-1n)+1n;const[a,b]=times(k);if(b&1n)k=N-k;const e=await tagged('BIP0340/challenge',out(a),px,m)%N;return hex(out(a))+hex(out(mod(k+e*d,N)))}}}

  // ---------------------------------------------------------------- relays
  /** Some relays at once: whatever is said goes to several, whatever comes is heard once. */
  class Relays{constructor(topic,hear,change){this.topic=topic;this.hear=hear;this.change=change;this.me=null;this.sent=new Map();this.seen=new Set();this.kind=20000+parseInt(topic.slice(0,6),16)%9999;this.l=RELAYS.map(u=>({u,s:null,up:false,wait:1500,rest:0,at:0,no:false}));this.l.forEach(r=>this.dial(r));this.back=()=>{if(!document.hidden)this.wake()};document.addEventListener('visibilitychange',this.back);addEventListener('online',this.back)}
    dial(r){clearTimeout(r.t);if(this.shut||r.no||r.s)return;let s;try{s=new WebSocket(r.u)}catch(e){r.no=true;return}r.s=s;const late=setTimeout(()=>{if(s.readyState===0)s.close()},9000);
      s.onopen=()=>{clearTimeout(late);r.up=true;this.want(r);this.change()};
      s.onmessage=e=>{if(typeof e.data!=='string'||e.data.length>6e4)return;let m;try{m=JSON.parse(e.data)}catch(x){return}if(!Array.isArray(m))return;r.last=now();if(m[0]==='EOSE'){r.ask=0;r.wait=1500}else if(m[0]==='EVENT')r.ask=0;if(m[0]==='EVENT'&&m[2]&&typeof m[2].content==='string'){const id=String(m[2].id);r.at=now();if(this.seen.has(id))return;this.seen.add(id);if(this.seen.size>3000)this.seen=new Set([...this.seen].slice(1500));if(!this.me||m[2].pubkey!==this.me.pub)this.hear(m[2].content)}
        else if(m[0]==='OK'&&m[2]!==false){const q=this.sent.get(m[1]);if(q)r.ms=r.ms?r.ms*.7+(now()-q)*.3:now()-q}else if(m[0]==='OK'&&m[2]===false){if(/rate|slow|many|noting/i.test(m[3]))r.rest=now()+15000;else if(/block|restrict|auth|pay|pow|invalid|not.*(allow|accept)/i.test(m[3]))this.off(r)}else if(m[0]==='CLOSED'&&/auth|restrict|pay/i.test(m[2]))this.off(r)};
      s.onclose=s.onerror=()=>{clearTimeout(late);if(r.s!==s)return;r.s=null;r.up=false;this.change();r.wait=Math.min(60000,r.wait*1.8);r.t=setTimeout(()=>this.dial(r),r.wait*(.7+Math.random()*.6))}}
    /** Asks for this room's letters. A relay answers at once (EOSE); asked again when it has been quiet for long, which also shows that the road is still there. */
    want(r){r.ask=r.last=now();r.s.send(JSON.stringify(['REQ','r',{kinds:[this.kind],'#x':[this.topic],since:Math.floor(now()/1000)-20}]))}
    tick(){const t=now();for(const r of this.l){if(!r.up||!r.s||r.s.readyState!==1)continue;if(r.ask?t-r.ask>7000:false){const s=r.s;s.onclose();try{s.close()}catch(e){}}else if(!r.ask&&t-r.last>30000)this.want(r)}}
    off(r){r.no=true;r.up=false;const s=r.s;r.s=null;if(s)s.close();this.change()}
    /** The page is looked at again, or the phone has a network again (Wi-Fi left for mobile data): roads that broke are laid at once instead of when their turn comes, and the others have three seconds to show that they still lead somewhere. */
    wake(){const t=now();for(const r of this.l){if(r.no)continue;if(!r.s){r.wait=1500;this.dial(r)}else if(r.up&&r.s.readyState===1&&t-r.last>2500&&!r.ask){this.want(r);r.ask=t-4000}}}
    get open(){return this.l.filter(r=>r.up).length}
    /** [few]: only the two quickest of the relays the others were heard on in the last minute, once there are such. (By who was heard last it was the slowest that was taken: its copy of a letter comes in last.) */
    async say(content,few){if(!this.me)this.me=signer();const t=Math.floor(now()/1000),tags=[['x',this.topic]],id=await sha(enc.encode(JSON.stringify([0,this.me.pub,t,this.kind,tags,content]))),s=JSON.stringify(['EVENT',{id:hex(id),pubkey:this.me.pub,created_at:t,kind:this.kind,tags,content,sig:await this.me.sign(id)}]);
      let l=this.l.filter(r=>r.up&&r.s.readyState===1);const rested=l.filter(r=>r.rest<now());if(rested.length)l=rested;if(few){const good=l.filter(r=>now()-r.at<60000).sort((a,b)=>(a.ms||900)-(b.ms||900));if(good.length)l=good.slice(0,2)}this.sent.set(hex(id),now());if(this.sent.size>40)this.sent.delete(this.sent.keys().next().value);for(const r of l)r.s.send(s);return l.length}
    /** How many milliseconds the quickest road takes. */
    get ms(){const l=this.l.filter(r=>r.up&&r.ms).map(r=>r.ms);return l.length?Math.round(Math.min(...l)):0}
    /** Dials the ones that say nothing anew. */
    redo(){for(const r of this.l)if(r.up&&!r.ask&&now()-r.at>15000&&r.s&&r.s.readyState===1)this.want(r)}
    close(){this.shut=true;document.removeEventListener('visibilitychange',this.back);removeEventListener('online',this.back);for(const r of this.l){const s=r.s;r.s=null;r.up=false;if(s)s.close()}}}

  const seal=async(k,o)=>{const iv=rnd(12),c=new Uint8Array(await C().encrypt({name:'AES-GCM',iv},k,enc.encode(JSON.stringify(o)))),b=new Uint8Array(12+c.length);b.set(iv);b.set(c,12);return b64(b)},unseal=async(k,s)=>{const b=un64(s);return JSON.parse(dec.decode(await C().decrypt({name:'AES-GCM',iv:b.subarray(0,12)},k,b.subarray(12))))},aes=b=>C().importKey('raw',b,'AES-GCM',false,['encrypt','decrypt']);

  // ---------------------------------------------------------------- one line between two pages
  /** Letters arrive once and in order, whichever way they came: directly when that road is open, else over the relays. */
  class Line{constructor(room,id,sid,key,first){Object.assign(this,{room,id,sid,key,first,n:0,got:0,box:[],early:new Map(),heard:now(),said:0,dc:null,pc:null,tries:0,busy:Promise.resolve(),due:0})}
    get fast(){return!!this.dc&&this.dc.readyState==='open'}
    send(d){const p={n:++this.n,d,at:0};this.box.push(p);this.put(p)}
    put(p){p.at=now();this.raw({n:p.n,a:this.got,d:p.d})}
    raw(o){this.said=now();if(this.fast){try{this.dc.send(JSON.stringify(o));return}catch(e){}}this.busy=this.busy.then(async()=>{if(!this.dead)this.room.mail({t:this.id,s:this.sid,c:await seal(this.key,o)})}).catch(()=>{})}
    take(o){if(this.dead||!o||typeof o!=='object')return;this.heard=now();this.due=0;if(o.a>0)this.box=this.box.filter(p=>p.n>o.a);if(!(o.n>0))return;if(o.n<=this.got){this.owe=1;return}if(o.n>this.got+400)return;this.early.set(o.n,o.d);this.owe=1;while(this.early.has(this.got+1)){const d=this.early.get(++this.got);this.early.delete(this.got);if(d&&d.k==='rtc'){if(!this.room.mine||this.known)this.signal(d)}else this.room.got(this,d)}}
    tick(){const t=now(),q=t-this.heard,rto=this.fast?1500:4200;for(const p of this.box)if(t-p.at>rto)this.put(p);if(this.owe&&t-this.said>(this.fast?250:1200)||t-this.said>(this.fast?3000:8000)){this.owe=0;this.raw({n:0,a:this.got})}
      // the direct road went quiet: the relays are tried before the other is given up
      if(this.fast&&q>8000)this.drop();if((this.due&&t>this.due||q>21000)&&!this.dead)this.room.gone(this);
      if(this.first&&!this.pc&&this.tries&&this.tries<3&&t>this.again)this.direct()}
    drop(){const d=this.dc,p=this.pc;if(d&&!this.dead){this.due=now()+8000;setTimeout(()=>this.dead||this.raw({n:0,a:this.got}),0)}this.dc=this.pc=this.fc=null;this.again=now()+20000;try{d&&d.close();p&&p.close()}catch(e){}this.room.mood()}
    peer(){const p=new RTCPeerConnection({iceServers:STUN.length?[{urls:STUN}]:[]});this.pc=p;p.onconnectionstatechange=()=>{if(this.pc===p&&(p.connectionState==='failed'||p.connectionState==='closed'))this.drop()};return p}
    wire(d){d.onopen=()=>{if(this.dead)return d.close();this.dc=d;this.heard=now();for(const p of this.box)this.put(p);this.room.mood()};d.onmessage=e=>{if(typeof e.data!=='string'||e.data.length>6e4)return;let o;try{o=JSON.parse(e.data)}catch(x){return}this.take(o)};d.onclose=()=>{if(this.dc===d)this.drop()}}
    /** For what is worth nothing a moment later (where the puck is just now): lost ones stay lost, late ones are dropped. */
    dash(d){this.fc=d;let last=0;d.onmessage=e=>{if(this.dead||typeof e.data!=='string'||e.data.length>4000)return;let o;try{o=JSON.parse(e.data)}catch(x){return}if(!Array.isArray(o)||!(o[0]>last))return;last=o[0];this.heard=now();this.room.flash(this,o[1])}}
    hurl(m){const d=this.fc;if(!d||d.readyState!=='open'||d.bufferedAmount>4000)return false;try{d.send(JSON.stringify([this.fn=(this.fn||0)+1,m]))}catch(e){return false}return true}
    /** Every way to reach this page, gathered into one letter. */
    async sdp(p){await new Promise(ok=>{if(p.iceGatheringState==='complete')return ok();setTimeout(ok,2200);p.addEventListener('icegatheringstatechange',()=>{if(p.iceGatheringState==='complete')ok()})});return{type:p.localDescription.type,sdp:p.localDescription.sdp}}
    async direct(){if(!this.first||this.fast||this.pc)return;this.tries++;this.again=now()+25000;if(this.room.hide||typeof RTCPeerConnection==='undefined')return;try{const p=this.peer();this.wire(p.createDataChannel('g',{ordered:true}));this.dash(p.createDataChannel('f',{ordered:false,maxRetransmits:0}));await p.setLocalDescription(await p.createOffer());this.send({k:'rtc',v:await this.sdp(p)});setTimeout(()=>{if(this.pc===p&&!this.fast)this.drop()},20000)}catch(e){this.drop()}}
    async signal({v}){try{if(!v)return this.pc&&this.drop();if(v.type==='offer'){if(this.first)return;if(this.room.hide||typeof RTCPeerConnection==='undefined')return this.send({k:'rtc'});if(this.pc&&!this.fast)this.drop();const p=this.peer();p.ondatachannel=e=>e.channel.label==='f'?this.dash(e.channel):this.wire(e.channel);await p.setRemoteDescription(v);await p.setLocalDescription(await p.createAnswer());this.send({k:'rtc',v:await this.sdp(p)})}else if(this.pc&&v.type==='answer')await this.pc.setRemoteDescription(v)}catch(e){this.drop()}}
    end(){this.dead=true;clearTimeout(this.t);this.drop()}}

  const ABC='ABCDEFGHJKMNPQRSTUVWXYZ23456789',LEN=8;
  const tidy=s=>String(s||'').normalize('NFD').toUpperCase().replace(/[^A-Z0-9]/g,'').split('').filter(c=>ABC.includes(c)).join('').slice(0,LEN),fresh=()=>{let s='';while(s.length<LEN){const v=rnd(1)[0];if(v<248)s+=ABC[v%31]}return s};
  /** A name to be shown to others: letters, digits, blanks; short. */
  const nick=s=>(typeof s==='string'?s.slice(0,60):'').normalize('NFC').replace(/[^\p{L}\p{N} _.-]/gu,'').replace(/\s+/g,' ').trim().slice(0,14);

  class Room{constructor(o){Object.assign(this,{code:o.code,nick:nick(o.nick),hide:!o.direct,on:o.on,shut:false,pass:new Set(o.pass||[]),barred:new Set(),hits:[],outbox:[],no:0,proof:o.proof||'',lines:new Map(),mine:!!o.host,epoch:o.host?1:0,order:[],last:{},live:true,phase:o.host?'host':'seek'})}
    async start(secret){/* another name in every room, so that nobody is known again by it */if(!/^[0-9a-f]{64}$/.test(this.proof))this.proof=hex(await sha(enc.encode('me'+this.code+secret)));this.id=hex(await sha(enc.encode('id'+this.proof))).slice(0,16);const base=await C().importKey('raw',enc.encode('pulse-table:'+this.code),'PBKDF2',false,['deriveBits']),k=new Uint8Array(await C().deriveBits({name:'PBKDF2',hash:'SHA-256',salt:enc.encode('pulse rooms 2'),iterations:600000},base,512));this.key=await aes(k.slice(0,32));this.salt=k.slice(48);this.pair=await C().generateKey({name:'ECDH',namedCurve:'P-256'},false,['deriveBits']);this.pk=b64(new Uint8Array(await C().exportKey('raw',this.pair.publicKey)));if(!this.live)return this;
      if(this.mine){this.hostId=this.id;this.order=[this.id]}this.relays=new Relays(hex(k.slice(32,48)),s=>this.hear(s),()=>this.mood());this.t=setInterval(()=>this.tick(),500);this.began=this.met=now();if(this.mine)this.beacon=now()+4000;return this}
    async post(o,few){if(!this.live)return;return this.relays.say(await seal(this.key,{...o,f:this.id}),few)}
    /** Letters for lines: those of one moment travel in one envelope. */
    mail(o){this.outbox.push(o);if(this.outbox.length===1)setTimeout(()=>{let l=[],n=0;const go=()=>{if(l.length)this.post({k:'b',l},true).catch(()=>{});l=[];n=0};for(const x of this.outbox.splice(0)){if(n+x.c.length>40000)go();l.push(x);n+=x.c.length}go()},35)}
    /** Too many of one kind in ten seconds are not answered. */
    calm(k,max){const t=now();this.hits=this.hits.filter(h=>t-h[1]<10000);if(this.hits.filter(h=>h[0]===k).length>=max)return false;this.hits.push([k,t]);return true}
    async with(pk){const k=await C().importKey('raw',un64(pk),{name:'ECDH',namedCurve:'P-256'},false,[]),b=new Uint8Array(await C().deriveBits({name:'ECDH',public:k},this.pair.privateKey,256)),x=new Uint8Array(48);x.set(b);x.set(this.salt,32);return aes(await sha(x))}
    async hear(s){let m;try{m=await unseal(this.key,s)}catch(e){return}if(!this.live||!m||typeof m!=='object'||typeof m.f!=='string'||!/^[0-9a-f]{16}$/.test(m.f)||m.f===this.id||m.t&&m.t!==this.id)return;try{await this.letter(m)}catch(e){}}
    async letter(m){if(this.going&&m.k!=='b')return;if(m.k==='b'){if(!Array.isArray(m.l))return;for(const x of m.l.slice(0,40)){if(!x||x.t!==this.id||typeof x.c!=='string')continue;const l=this.lines.get(m.f);if(l&&l.sid===x.s)try{l.take(await unseal(l.key,x.c))}catch(e){}else if(!this.mine&&m.f===this.hostId&&!l)this.phase='seek'}return}
      if(m.k==='hi'&&this.mine){if(m.e>this.epoch){this.post({k:'who'});return}if(typeof m.pk!=='string'||typeof m.s!=='string'||m.s.length>40||m.pk.length>120||this.barred.has(m.f))return;const old=this.order.includes(m.f)||this.pass.has(m.f);if(!this.calm(old?'old':'hi',old?30:8))return;const l=this.lines.get(m.f);if(l&&l.sid===m.s){this.post({k:'yo',t:m.f,s:m.s,pk:this.pk,e:this.epoch});return}if(!l&&(this.lines.size>=11||!old&&[...this.lines.values()].filter(x=>!x.known).length>=3))return;const key=await this.with(m.pk);if(l)l.end();const L=new Line(this,m.f,m.s,key,false);L.known=false;this.lines.set(m.f,L);await this.post({k:'yo',t:m.f,s:m.s,pk:this.pk,e:this.epoch});return}
      if(m.k==='yo'&&!this.mine){if(m.s!==this.sid||this.phase!=='call'||m.e<this.epoch)return;this.phase='in';this.epoch=m.e;this.hostId=m.f;const L=new Line(this,m.f,m.s,await this.with(m.pk),true);this.lines.set(m.f,L);L.send({k:'me',v:this.proof,n:this.nick,e:this.epoch});this.mood();return}
      if(m.k==='who'&&this.mine){if(this.calm('who',6))this.post({k:'host',e:this.epoch});return}
      if(m.k==='host'){this.met=now();const e=m.e|0;if(e<this.epoch)return;if(this.mine){if(e===this.epoch&&this.id<m.f){this.post({k:'host',e});return}this.yield(e,m.f);return}if(m.f===this.hostId&&e===this.epoch&&this.phase==='in')return;if(m.f===this.hostId&&e===this.epoch&&(this.phase==='call'))return;this.epoch=e;this.hostId=m.f;this.leave();this.call();return}
      if(m.k==='bye'&&m.f===this.hostId&&!this.mine){this.hostGone();return}}
    /** Someone else is the host by now: this page goes back to being a guest. */
    yield(e,id){this.mine=false;for(const l of this.lines.values())l.end();this.lines.clear();this.epoch=e;this.hostId=id;this.on.host(false);this.call()}
    leave(){for(const l of this.lines.values())l.end();this.lines.clear()}
    call(){this.phase='call';this.sid=hex(rnd(8));this.rang=0;this.mood()}
    /** Letters of one line are dealt with one after the other: the first says who it is, and nothing counts before that is proven. */
    got(l,d){if(!d||typeof d!=='object')return;if(this.mine){l.turn=(l.turn||Promise.resolve()).then(()=>this.guest(l,d)).catch(()=>{});return}
      if(d.k==='order'){this.order=Array.isArray(d.v)?d.v.filter(x=>typeof x==='string').slice(0,16):[];return}if(d.k==='heir'){this.on.msg(l.id,d);this.take();return}if(d.k==='kick'||d.k==='no'){this.on.state(d.k==='no'?d.v==='play'?'shut':'refused':'kicked');this.close();return}if(d.k==='in'){this.inside=true;this.order=Array.isArray(d.o)?d.o.filter(x=>typeof x==='string').slice(0,16):this.order;this.way=!!d.d;if(this.way&&!this.hide)l.direct();this.mood();return}if(d.k==='way'){this.way=!!d.v;if(this.way&&!this.hide){l.tries=0;l.direct()}return}this.on.msg(l.id,d)}
    async guest(l,d){if(l.known){if(d.k==='bye'){l.end();if(this.lines.get(l.id)===l)this.lines.delete(l.id);this.order=this.order.filter(x=>x!==l.id);this.on.away(l.id,true)}else this.on.msg(l.id,d);return}if(d.k!=='me')return;if(typeof d.v!=='string'||hex(await sha(enc.encode('id'+d.v))).slice(0,16)!==l.id){l.end();this.lines.delete(l.id);return}l.nick=nick(d.n);if(this.order.includes(l.id)||this.pass.has(l.id)){this.admit(l.id,true);return}
      // a stranger: nothing is told to them, and nothing asked, before the host has said yes
      if(this.shut||this.no>7){this.refuse(l,'play');return}l.knocks=now();this.on.knock(l.id,l.nick)}
    refuse(l,v){l.send({k:'no',v});setTimeout(()=>{l.end();if(this.lines.get(l.id)===l)this.lines.delete(l.id)},2500)}
    /** Lets in the one who knocked, or not; one who was turned away does not get to knock again, and after eight of them nobody does. */
    admit(id,yes){const l=this.lines.get(id);if(!l||l.known)return;l.knocks=0;if(!yes){this.no++;this.barred.add(id);this.refuse(l,'');return}l.known=true;const back=this.order.includes(id);if(!back)this.order.push(id);l.send({k:'in',d:this.hide?0:1,o:this.order});this.on.here(id,back||this.pass.has(id),l.nick);this.all({k:'order',v:this.order});this.mood()}
    /** Those who wait at the door. */
    get knocks(){return this.mine?[...this.lines.values()].filter(l=>l.knocks&&!l.dead).map(l=>({id:l.id,nick:l.nick})):[]}
    /** A direct road is allowed on this side, or no longer. */
    allow(v){this.hide=!v;for(const l of this.lines.values()){if(!v)l.drop();else if(l.first){l.tries=0;if(this.way)l.direct()}}if(this.mine)this.all({k:'way',v:v?1:0})}
    /** To one of the room; a guest's letters all go to the host. */
    send(id,m){const l=this.lines.get(this.mine?id:this.hostId);if(l&&(!this.mine||l.known))l.send(m)}
    /** Something short-lived to one of the room, only where there is a direct road. */
    dart(id,m){const l=this.lines.get(this.mine?id:this.hostId);return!!l&&(!this.mine||l.known)&&l.hurl(m)}
    flash(l,m){if(this.on.live&&(!this.mine||l.known))this.on.live(l.id,m)}
    direct(id){const l=this.lines.get(this.mine?id:this.hostId);return!!l&&l.fast}
    all(m,but){for(const l of this.lines.values())if(l.known&&l.id!==but)l.send(m)}
    kick(id){const l=this.lines.get(id);this.barred.add(id);this.pass.delete(id);if(!l)return;l.send({k:'kick'});this.order=this.order.filter(x=>x!==id);setTimeout(()=>{l.end();if(this.lines.get(id)===l)this.lines.delete(id)},1200)}
    gone(l){l.end();if(this.lines.get(l.id)===l)this.lines.delete(l.id);if(this.mine){if(l.known)this.on.away(l.id)}else this.hostGone()}
    hostGone(){if(this.phase!=='in'&&this.phase!=='call')return;this.leave();this.inside=false;this.phase='seek';this.asked=0;this.cries=0;this.since=now();this.on.state('lost');this.mood()}
    /** This page becomes the host. */
    take(){this.leave();this.epoch++;const old=this.hostId;this.mine=true;this.phase='host';this.hostId=this.id;this.order=[this.id,...this.order.filter(x=>x!==this.id&&x!==old),...(old?[old]:[])];this.post({k:'host',e:this.epoch});this.beacon=now()+3000;this.on.host(true);this.mood()}
    tick(){const t=now();this.relays.tick();for(const l of[...this.lines.values()]){l.tick();if(l.knocks&&t-l.knocks>180000){l.knocks=0;this.refuse(l,'');this.on.state(this.state)}}if(!this.relays.open)this.since=t;if(this.mine){if(t>this.beacon){this.beacon=t+(this.epoch>1?12000:6e8);this.post({k:'host',e:this.epoch})}return}
      if(this.phase==='call'){if(t-this.rang>2600&&this.relays.open){this.rang=t;this.post({k:'hi',s:this.sid,pk:this.pk,e:this.epoch});if(++this.calls>9){this.calls=0;this.phase='seek';this.asked=0;this.since=t}}return}
      if(this.phase==='seek'&&this.relays.open){if(!this.epoch){this.calls=0;this.call();return}if(!(t-this.asked<2000)){this.asked=t;this.calls=0;this.post({k:'who'});if(++this.cries%8===0)this.relays.redo()}
        // nobody answers for the host: those who are left take over in the order in which they came
        const q=this.order.filter(x=>x!==this.hostId),i=q.indexOf(this.id);if(i>=0&&t-this.since>5000+i*5000)this.take()}}
    get state(){if(this.mine)return this.relays&&this.relays.open||[...this.lines.values()].some(l=>l.fast)?'ok':'off';const l=this.lines.get(this.hostId);return this.phase==='in'&&l?!this.inside?'knock':l.fast?'fast':'ok':this.relays&&this.relays.open?'seek':'off'}
    mood(){if(this.live&&this.on.state)this.on.state(this.state)}
    /** Leaves. The host hands [heir] (the game as it stands) to the next in line first. */
    async bye(heir){this.going=true;/* one who leaves answers nobody any more, least of all the new host */if(this.mine){const n=this.order.map(id=>this.lines.get(id)).find(l=>l&&l.known);if(n&&heir)n.send({k:'heir',v:heir(n.id)});else await this.post({k:'bye'})}else this.send(this.hostId,{k:'bye'});const l=[...this.lines.values()];for(let i=0;i<8&&l.some(x=>x.box.length);i++){await new Promise(ok=>setTimeout(ok,120))}this.close()}
    close(){if(!this.live)return;this.live=false;clearInterval(this.t);this.leave();if(this.relays)this.relays.close()}}
  return{Room,tidy,fresh,nick,show:c=>c.slice(0,4)+'-'+c.slice(4),LEN,sign:signer,
    can:()=>typeof WebSocket!=='undefined'&&typeof crypto!=='undefined'&&!!crypto.subtle,open(o){const r=new Room(o);return r.start(o.secret)},hex,rnd}})();
