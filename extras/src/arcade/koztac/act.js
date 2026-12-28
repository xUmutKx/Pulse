'use strict';
/* The Ember Crown: the same fight, live. One runs with the stick, strikes, rolls and casts from behind the shoulder;
   friends and foes think with the same head as on the board, only on a clock of their own. The rules, dice and wounds are those of rules.js. */
let A=null;
const BEAT=3,LONG=7.5,HARDS=[[3.4,.22],[4,.26],[4.2,.29]];let HARD=HARDS[1];// how much more of them there is here, and how much less each blow does
const PAD=[[150,150,82],[62,168,62],[78,92,58],[146,72,58],[10,112,54],[24,42,54],[92,20,54]];// main, roll, then the skills: x, y, size
function beginAct(){const S=B.S,h=S.u.filter(u=>u.hero&&!u.side),me=h.find(u=>u.who==='sen')||h[0];
  A={me,live:1,t:0,rt:LONG,q:[],shots:[],lock:null,page:0,hk:'',pk:'',stop:0,slow:0,over:0,cam:0,at:u=>{const v=UV(u),o=(u.z-1)/2;return[wx(v.x+o),wz(v.y+o)]}};
  S.round=1;S.mild=.3;HARD=HARDS[S.lv];for(const u of S.u){const v=UV(u);u.react=0;u.act=u.bon=1;u.mv=u.spd;v.cd={};v.beat=BEAT*(.4+Math.random()*.6);v.rest=u.side?.8+Math.random()*1.4:.4+Math.random()*.6;v.x=u.x;v.y=u.y;v.plan=null;if(!B.o.wavy&&(u.side===1||u.npc)){u.max=u.hp=Math.round(u.max*(u.npc?1.5:u.thing?S.goal==='break'?3.5:1:HARD[0]*(B.k==='regent'?.7:1)));v.hp=v.max=u.hp}if(u.hero){u.hit+=5;u.ac+=1}}
  A.boss=S.u.some(u=>u.boss&&u.side===1);bot.innerHTML='';hk='';$('stick').hidden=false;$('pad').hidden=false;$('pad').innerHTML='';$('use').className='act';joy.on=0;joy.id=null;joy.dx=joy.dy=0;sh.dist=innerHeight>innerWidth?4.2:3.7;sh.pitch=-.3;boardKey='';B.shape='';remesh();say(titleOf(),2.4);hudAct()}
function endAct(){A=null;$('use').className='';$('stick').hidden=true;$('pad').hidden=true;$('pad').innerHTML='';$('use').hidden=true;$('boss').hidden=true;joy.on=0;joy.id=null}

// ---------------------------------------------------------------- where one may stand
const REAL=(S,u,x,y)=>{if(u.z>1){for(let j=0;j<u.z;j++)for(let i=0;i<u.z;i++)if(R0.solid(S,Math.round(x)+i,Math.round(y)+j,u))return false;return true}const r=.27;for(const[a,b]of[[r,0],[-r,0],[0,r],[0,-r]])if(R0.solid(S,Math.round(x+a),Math.round(y+b),u))return false;return true};
/** Goes [dx, dy] as far as walls let one; says how far it was. */
function glide(u,v,dx,dy){const S=B.S,x=v.x,y=v.y;if(!REAL(S,u,x,y)){const f=R0.solid(S,Math.round(x),Math.round(y),u)?R0.spot(S,u,Math.round(x),Math.round(y)):[Math.round(x),Math.round(y)];if(f){v.x+=(f[0]-x)*.3;v.y+=(f[1]-y)*.3}}
  else if(REAL(S,u,x+dx,y+dy)){v.x+=dx;v.y+=dy}else if(REAL(S,u,x+dx,y))v.x+=dx;else if(REAL(S,u,x,y+dy))v.y+=dy;settle(u,v);return Math.hypot(v.x-x,v.y-y)}
/** The square one stands on now, and what lies there. */
function settle(u,v){const x=Math.round(v.x),y=Math.round(v.y);if(x===u.x&&y===u.y)return;u.x=x;u.y=y;if(u.roll||v.hot>A.t)return;const E=[];u.mv=1;R0.tread(B.S,u,E);if(E.length){v.hot=A.t+1.4;R0.done(B.S,E);showAct(E)}}
const pace=u=>(u.st.stun||u.st.root||u.down||u.gone?0:(2.1+u.spd*.24)*(u.st.slow?.55:1)*(u.npc?.5:1)*(u.st.haste?1.3:1)*(R0.at(B.S,u.x,u.y)===','&&!u.fly?.65:1));
const apart=(a,b)=>{const p=A.at(a),q=A.at(b);return Math.hypot(p[0]-q[0],p[1]-q[1])-(a.z+b.z)/2+1};
const look2=(u,v,T)=>{const p=A.at(u),q=T.z?A.at(T):[wx(T.x),wz(T.y)];if(p[0]!==q[0]||p[1]!==q[1])v.want=Math.atan2(q[0]-p[0],q[1]-p[1])};
/** Does [f] while [T] counts as the one who stands on its square. */
function first(T,f){const l=B.S.u;if(!T)return f();const i=l.indexOf(T);l.splice(i,1);l.unshift(T);const r=f();l.shift();l.splice(i,0,T);return r}
const later=(t,f)=>A.q.push({t,f});

// ---------------------------------------------------------------- a deed
const restOf=(u,k)=>{const s=SK[k],r=u.rk&&u.rk[k]||0;return s.cd?Math.max(2,(s.cd-(r>1?1:0)-(u.f&&u.f.cdr&&s.cd>2?1:0))*2.3):k===u.sk[0]?0:s.item?1.2:2.5};
const canNow=(u,v,k)=>!(v.cd[k]>0)&&(!SK[k].item||B.S.bag[k]>0);
/** [u] begins [k] at [T], or at the square x, y; it lands after [w] seconds. */
function begin1(u,v,k,T,x,y,w){const s=SK[k],a=deedOf(u,s),mine=u===A.me;v.an={a,t:0,d:w+.28,h:w};v.busy=w+(mine?.12:.3);v.cd[k]=restOf(u,k)+w;v.want=undefined;if(T)look2(u,v,T);else if(x!==u.x||y!==u.y)look2(u,v,{x,y});if(v.want!==undefined&&mine)v.face=v.want;
  const area=u.side&&!s.ally&&s.to!=='one'&&s.to!=='self'&&!s.tele&&!s.call,mark={by:'w'+u.id,l:[]};if(u.side){v.wind={t:0,d:w};if(area){mark.l=R0.shape(B.S,u,k,x,y);B.V.tl.push(mark)}}
  const from=T&&[...A.at(T)];
  later(w,()=>{B.V.tl=B.V.tl.filter(q=>q!==mark);v.wind=null;if(u.gone||u.down||u.st.stun)return;const fly=s.to==='one'&&(s.r||1)>1&&!s.rush;
    if(!fly)return deed(u,k,T,x,y,from);
    const p=A.at(u),aim=T?[...A.at(T)]:[wx(x),wz(y)],d=Math.max(.07,Math.hypot(aim[0]-p[0],aim[1]-p[1])/(u.side?11:17)),c={fire:0xffa030,ice:0x90d8ff,poison:0x90e050,dark:0xb070ff,bolt:0xd8d0ff}[s.k]||0xe8d8b0;B.bolts.push({a:[p[0],.95,p[1]],b:[aim[0],.75,aim[1]],t:0,d,c});snd(s);
    later(d,()=>deed(u,k,T,x,y,aim))})}
const snd=s=>s.k==='fire'?SND.fire():s.k==='ice'?SND.ice():s.k==='bolt'?SND.bolt():s.k==='dark'||s.tele?SND.dark():s.heal?SND.heal():s.ally||s.to==='ally'||s.to==='self'?SND.buff():hiss(.16,1100,.13,2600,'bandpass');
/** It lands: whoever stepped away from where it was meant to land is not there any more. */
function deed(u,k,T,x,y,from){if(!A)return;const S=B.S,s=SK[k],v=UV(u);if(u.gone||u.down||S.over||s.item&&!(S.bag[k]>0))return;
  if(T){if(T.gone)return;const q=A.at(T);if(u.side!==T.side){if((s.r||1)<2&&!s.rush?apart(u,T)>(u.side?1.75:2.1):s.r>1&&!s.rush&&from&&Math.hypot(q[0]-from[0],q[1]-from[1])>(u.side?.75+T.z*.1:9)){float(T,t('dodged','kaçtı'),'#c8d8e8',14);SND.miss();return}if(T.roll){float(T,t('dodged','kaçtı'),'#c8d8e8',14);SND.miss();return}}x=T.x;y=T.y}
  const E=[];u.act=u.bon=1;u.cd={};u.mv=4;const basic=k===u.sk[0],soft=u.soft;if(u.hero)u.soft=u===A.me?basic?.55:1.15:.85;else if(u.side)u.soft=soft*HARD[1]*(u.boss?.7:1);
  const ok=first(T,()=>{if((s.r||1)<2&&T&&s.to==='one'&&R0.gap(u,T)>1){const f=[u.x,u.y],n=R0.landing?0:0;void n;const a=Math.sign(T.x-u.x),b=Math.sign(T.y-u.y);u.x=T.x-a;u.y=T.y-b;E.push(...R0.use(S,u,k,x,y));if(u.x===T.x-a&&u.y===T.y-b){u.x=f[0];u.y=f[1]}return true}E.push(...R0.use(S,u,k,x,y));return true});void ok;u.soft=soft;u.cd={};u.react=0;
  if(!(s.to==='one'&&s.r>1&&!s.rush))snd(s);if(!basic&&u.hero)say(uname(u)+': '+L(s.n),1);showAct(E)}

/** Shows what happened, all of it at once: nobody waits for anybody here. */
function showAct(E){const S=B.S;for(let i=0;i<E.length;i++){const e=E[i],u=e.u!=null?byId(e.u):null,v=u?UV(u):null,go=(x,y,d,h=0)=>{v.tw={a:v.x,b:v.y,x,y,t:0,d,h}};
  switch(e.e){
    case'leap':if(v){hiss(.2,600,.1,2000,'bandpass');go(e.x,e.y,.26,e.low?.3:1)}break;
    case'move':if(v){const p=e.p[e.p.length-1];go(p[0],p[1],.2)}break;
    case'push':if(v){go(e.x,e.y,.16);if(e.h)boom(wx(e.x),0,wz(e.y),e.h==='lava'?0xff6a20:e.h==='deep'?0x5a90c0:0x3a3038,16)}break;
    case'climb':if(v)go(e.x,e.y,.3,.4);break;
    case'bump':SND.hit();view.shake=Math.max(view.shake,.4);break;
    case'slip':if(u){float(u,t('slips!','kaydı!'),'#8ad8ff',14);v.busy=.5}break;
    case'area':{const c={fire:0xff8a20,ice:0x90d8ff,poison:0x80d040,dark:0x9050e0,bolt:0xd8d0ff,light:0xfff0a0}[e.d]||(SK[e.k]&&(SK[e.k].ally||SK[e.k].heal)?0x90f0a0:0xf0d8a0);for(const[x,y]of e.l){B.flash.push({x,y,t:0,d:.45,c});if(e.l.length<30)boom(wx(x),.2,wz(y),c,e.d?3:2,{vy:e.d==='ice'?-.5:2.5,g:e.d==='fire'?-2:6})}if(e.d==='fire'&&e.l.length>3)view.shake=.6;break}
    case'chain':{let a=center(u);for(const id of e.l){const b=center(byId(id));B.bolts.push({a:[a[0],a[1]+.6,a[2]],b:[b[0],b[1]+.6,b[2]],t:0,d:.18,c:0xe8e0ff});a=b}SND.bolt();break}
    case'roll':{const w=byId(e.v);if(!e.ok){SND.miss();float(w,t('miss','ıska')+' '+e.r,'#c0b8b0',13)}else if(e.crit){SND.crit();float(w,t('CRITICAL','KRİTİK'),'#ffd040',16);if(u===A.me){A.stop=.07;view.shake=.7}}break}
    case'dmg':{if(!v)break;v.hp=e.hp;v.flash=1;if(e.ab)float(u,'('+e.ab+')','#a8d0ff',15);if(e.n)float(u,'-'+e.n,KC[e.k]||'#fff',e.c?27:19);if(!v.an&&!v.wind)v.an={a:'hurt',t:0,d:.26};SND.hit();const p=center(u);boom(p[0],p[1]+.6,p[2],e.k==='fire'?0xff8a20:e.k==='ice'?0xa0e0ff:e.k==='poison'?0x80d040:e.k==='dark'?0x9050e0:0xc03028,6);view.shake=Math.max(view.shake,u===A.me?.5:e.c?.4:.12);if(u===A.me)A.red=1;break}
    case'form':if(u){SND.dark();const p=center(u);boom(p[0],p[1]+.4,p[2],0x90e060,26,{vy:2,g:1});A.pk=''}break;
    case'tmp':if(u)float(u,'+'+e.n,'#a8d0ff',17);break;
    case'counter':if(u){float(u,t('riposte!','karşılık!'),'#ffd080',15);v.an={a:'hit',t:0,d:.4}}break;
    case'heal':if(v){v.hp=e.hp;if(e.n>1)float(u,'+'+e.n,'#70f090');const p=center(u);boom(p[0],p[1]+.3,p[2],0x80f0a0,7,{vy:2.2,g:-1,v:.8});if(e.n>4)SND.heal()}break;
    case'st':if(u&&e.n>0&&STN[e.k])float(u,L(STN[e.k]),STC[e.k],13);break;
    case'down':if(v){v.down=1;v.an=v.plan=v.wind=null;SND.down();float(u,t('down!','düştü!'),'#ff6050')}break;
    case'up':if(v){v.down=0;v.rest=.6;float(u,t('up!','kalktı!'),'#80f0a0')}break;
    case'rise':if(v){v.hp=e.hp;float(u,t('rises!','dirildi!'),'#ffc040')}break;
    case'die':if(v){SND.die();v.wind=v.plan=null;v.end=.001;B.V.tl=B.V.tl.filter(q=>q.by!=='w'+u.id)}break;
    case'out':if(v){float(u,t('safe','kurtuldu'),'#80f0a0');v.gone=1}break;
    case'new':{const n=UV(u);n.show=0;n.grow=1;n.x=u.x;n.y=u.y;n.cd={};n.beat=BEAT;n.rest=.9;u.react=0;u.act=u.bon=1;u.mv=u.spd;u.wait=0;if(u.side===1&&!B.o.wavy){u.max=u.hp=Math.round(u.max*HARD[0]*(A.boss?.42:.75))}n.hp=n.max=u.hp;SND.dark();boom(wx(u.x),.1,wz(u.y),0x9060c0,12,{vy:2.5,g:2});break}
    case'phase':if(u){say(uname(u)+t(' grows fiercer!',' daha da hırçınlaştı!'),1.8);SND.dark();view.shake=1}break;
    case'say':if(u)say(uname(u)+': “'+L(e.t)+'”',2.8);break;
    case'cell':B.V.c[e.y*S.w+e.x]=e.c;A.dirty=1;if(e.door)SND.lever();if(e.crack)SND.ice();break;
    case'boom':SND.boom();view.shake=1;boom(wx(e.x),.4,wz(e.y),0xff9a20,40,{v:4,vy:3,s:.12});boom(wx(e.x),.5,wz(e.y),0xffe080,16,{v:2,s:.09});break;
    case'surf':for(const[x,y,k]of e.l){const q=y*S.w+x;if(k)B.V.sf[q]=k;else delete B.V.sf[q]}break;
    case'tele':B.V.tl.push({by:e.u,l:e.l});SND.dark();break;
    case'untele':case'fall':B.V.tl=B.V.tl.filter(q=>q.l!==e.l);if(e.e==='fall'){SND.boom();view.shake=.9;const c={fire:0xff8a20,ice:0x90d8ff,dark:0x9050e0,poison:0x80d040}[e.d]||0xc8b090;for(const[x,y]of e.l){B.flash.push({x,y,t:0,d:.5,c});if(e.l.length<50)boom(wx(x),1.2,wz(y),c,3,{vy:-3,g:9})}}break;
    case'loot':SND.chest();say(t('Found: ','Bulundu: ')+gname(e.g),2.2);break;
    case'mimic':say(t('The chest has teeth!','Sandığın dişleri var!'),2);SND.dark();break;
    case'lever':SND.lever();break;
    case'took':say(t('Taken! Now get out.','Alındı! Şimdi kaç.'),2);SND.chest();break;
    case'free':if(u){say(uname(u)+t(' is free',' serbest'),1.6);SND.chest();v.cd={};v.beat=BEAT;v.rest=.5}break}}}

// ---------------------------------------------------------------- the player
/** Whom a blow would go to: near, and more or less ahead. */
function pickFoe(R){const me=A.me,v=UV(me),l=R0.foes(B.S,me).filter(q=>!q.caged&&!(q.st.hide&&apart(me,q)>1.6));let b=null;const[wx1,wz1,m]=wish(),f=m?Math.atan2(wx1,wz1):v.face;for(const q of l){const p=A.at(q),o=A.at(me),d=apart(me,q);if(d>R)continue;const a=Math.abs(turn(Math.atan2(p[0]-o[0],p[1]-o[1])-f)),k=d+a*(m?1.6:.9)+(q.thing&&B.S.goal!=='break'?5:0)-(q===A.lock?.6:0);if(!b||k<b[1])b=[q,k]}return b&&b[0]}
function tryDeed(k,held){const u=A.me,v=UV(u),S=B.S,s=SK[k];if(!u||u.down||u.gone||S.over||u.st.stun)return false;if(v.busy>0||v.roll||v.tw){if(!held)A.next={k,t:.35};return false}if(!canNow(u,v,k)){if(!held)SND.miss();return false}
  const r=R0.range(u,s),reach=(s.r||1)<2&&!s.rush?2.05:r+.6;let T=null,x=u.x,y=u.y;
  if(s.to==='one'){T=pickFoe(reach)||pickFoe(reach+3.2);if(!T){if(k===u.sk[0]&&(s.r||1)<2){v.an={a:'hit',t:0,d:.42};v.busy=.38;hiss(.12,900,.1,2400,'bandpass')}return false}A.lock=T;if(apart(u,T)>reach||(s.r||1)>1&&!first(T,()=>R0.can(S,u,k,T.x,T.y))){A.chase={k,T,t:1.3};return false}}
  else if(s.to==='ally'){const l=R0.mates(S,u).filter(q=>first(q,()=>R0.can(S,u,k,q.x,q.y)));if(k==='help'){T=l.find(q=>q.down)}else if(s.heal||s.down)T=l.sort((a,b)=>(a.down?-1:a.hp/a.max)-(b.down?-1:b.hp/b.max))[0];else T=l.sort((a,b)=>(b===u)-(a===u))[0];if(!T)return false}
  else if(s.to==='ball'||s.to==='cone'||s.to==='line'){const q=pickFoe(s.to==='ball'?r+.6:s.to==='line'?s.r:s.a+1.5);if(q){A.lock=q;x=q.x+(q.z>>1);y=q.y+(q.z>>1)}else{const d=s.to==='ball'?Math.min(r,3):2;x=clamp(Math.round(v.x+Math.sin(v.face)*d),0,S.w-1);y=clamp(Math.round(v.y+Math.cos(v.face)*d),0,S.h-1)}if(x===u.x&&y===u.y){x+=Math.round(Math.sin(v.face));y+=Math.round(Math.cos(v.face))}if(!R0.can(S,u,k,x,y)){if(s.to!=='ball')return false;let b=null;for(let j=-3;j<4;j++)for(let i=-3;i<4;i++)if(R0.can(S,u,k,x+i,y+j)){const d=Math.hypot(i,j);if(!b||d<b[2])b=[x+i,y+j,d]}if(!b)return false;x=b[0];y=b[1]}}
  else if(s.to==='cell'){const[a,b,m]=wish(),q=m?[a,b]:s.sum||s.surf?[Math.sin(v.face),Math.cos(v.face)]:[Math.sin(v.face),Math.cos(v.face)],far=s.sum||s.surf?1.6:r;let g=null;for(let d=far;d>.9&&!g;d-=.5)for(const w of[0,.4,-.4,.8,-.8]){const c=Math.cos(w),n=Math.sin(w),X=Math.round(v.x+(q[0]*c-q[1]*n)*d),Y=Math.round(v.y+(q[0]*n+q[1]*c)*d);if((X!==u.x||Y!==u.y)&&R0.can(S,u,k,X,Y)){g=[X,Y];break}}if(!g)return false;x=g[0];y=g[1]}
  if(s.run){v.run=2.4;v.cd[k]=7;SND.buff();return true}
  begin1(u,v,k,T,x,y,k===u.sk[0]?(s.r||1)<2?.15:.2:s.q?.14:.26);if(k===u.sk[0]){v.busy=(s.r||1)<2?.4:.55;if((s.r||1)<2&&T){const p=A.at(T),o=A.at(u),d=apart(u,T);if(d>1.15&&!u.st.root){const l=Math.min(.7,d-1);v.tw={a:v.x,b:v.y,x:v.x+(p[0]-o[0])/(d+.01)*l,y:v.y+(p[1]-o[1])/(d+.01)*l,t:0,d:.14,h:0,soft:1}}}}
  return true}
function rollAway(){const u=A.me,v=UV(u);if(u.down||u.gone||v.roll||v.tw||v.cd.roll>0||pace(u)<=0)return;const[a,b,m]=wish();v.roll={x:m?a:-Math.sin(v.face)*-1,y:m?b:Math.cos(v.face),t:0,d:.4};if(m)v.face=Math.atan2(a,b);u.roll=1;v.an=null;v.busy=0;v.cd.roll=1;A.chase=null;hiss(.22,500,.14,1500,'bandpass')}
/** Takes another of the party in hand. */
function takeHand(id){const u=byId(id);if(!A||!u||!u.hero||u.down||u.gone||u===A.me)return;UV(A.me).rest=.4;UV(A.me).plan=null;A.me=u;UV(u).plan=null;UV(u).wind=null;A.lock=null;A.chase=null;A.page=0;A.pk='';SND.tap();sh.yaw=UV(u).face+PI}
/** What is within reach of the hand: a chest, a lever, a cage, a fallen friend. */
function handNear(){const S=B.S,u=A.me,d=S.u.find(q=>q.hero&&q.side===u.side&&q.down&&q!==u&&apart(u,q)<1.9);if(d)return{d,i:'hand',n:t('Lift up','Kaldır')};const g=R0.handy(S,u)[0];return g?{g,i:g[2]==='l'?'lever':g[2]==='C'?'chest':'hand',n:g[2]==='C'?t('Open','Aç'):g[2]==='l'?t('Pull','Çek'):g[2]==='K'?t('Take','Al'):t('Free','Kurtar')}:null}
function useHand(){const h=A&&!paused&&handNear();if(!h||A.me.down)return false;const u=A.me,v=UV(u);if(v.busy>0)return true;v.busy=.4;v.an={a:'cast',t:0,d:.4};if(h.d){look2(u,v,h.d);later(.3,()=>{if(h.d.down)deed(u,'help',h.d,h.d.x,h.d.y)})}else showAct(R0.grab(B.S,u,h.g[0],h.g[1]));SND.tap();return true}

// ---------------------------------------------------------------- those who think for themselves
function mind(u,v,dt){const S=B.S;v.rest-=dt;if(v.busy>0||v.tw||u.st.stun)return;const p=v.plan;
  if(p){p.t-=dt;const s=SK[p.k];if(p.T&&(p.T.gone||p.T.down&&s&&s.to==='one'))return void(v.plan=null);
    if(p.k&&(p.T?first(p.T,()=>R0.can(S,u,p.k,p.T.x,p.T.y))&&((s.r||1)>1||apart(u,p.T)<1.5):!p.way.length&&R0.can(S,u,p.k,p.x,p.y))){v.plan=null;const big=u.boss?1.15:1,w=(u.side?(s.to==='one'&&(s.r||1)<2?.5:.72)*big*[1.25,1,.82][S.lv]:.26);begin1(u,v,p.k,p.T,p.T?p.T.x:p.x,p.T?p.T.y:p.y,s.tele||s.call||s.ai?.5:w);v.rest=(u.side?[1.9,1.45,1.15][S.lv]*(u.boss?.75:1)+Math.random()*.7:.55+Math.random()*.4)+(s.q?-.3:0);return}
    if(p.g&&Math.abs(u.x-p.g[0])<2&&Math.abs(u.y-p.g[1])<2){v.plan=null;showAct(R0.grab(S,u,p.g[0],p.g[1]));v.rest=.6;return}
    if(p.t<0||!p.way.length&&!p.T){v.plan=null;if(!p.k)v.rest=.15;return}
    let to=p.way[0];if(!to&&p.T){const q=A.at(p.T),o=A.at(u);to=[v.x+q[0]-o[0],v.y+q[1]-o[1]]}const dx=to[0]-v.x,dy=to[1]-v.y,l=Math.hypot(dx,dy),sp=pace(u)*(u.side?.86:1)*(v.run>0?1.4:1)*dt;if(l<.14||l<=sp){p.way.shift();return}if(sp<=0){v.v=0;return}const g=glide(u,v,dx/l*sp,dy/l*sp);v.want=Math.atan2(dx,dy);moving(v,Math.min(1,g/dt/3.2),dt);if(g<sp*.2&&(p.stuck=(p.stuck||0)+dt)>.5)v.plan=null;return}
  v.v=0;if(v.rest>0)return;if(A.think)return;A.think=1;// one of them thinks in a frame, never two
  u.act=u.bon=1;u.mv=u.side?u.spd:u.spd+2;u.cd={};for(const k in v.cd)if(v.cd[k]>0)u.cd[k]=1;const E=R0.reach(S,u),q=R0.think(S,u);u.cd={};
  if(!q){v.rest=.5;const me=A.me;if(!u.side&&!u.npc&&u!==me&&apart(u,me)>3.2&&pace(u)>0){const o=R0.flood(S,u,me.x,me.y);let x=u.x,y=u.y;const way=[];for(let i=0;i<6;i++){let b=null;for(let j=-1;j<2;j++)for(let k=-1;k<2;k++){const c=o[R0.id(S,x+k,y+j)];if(c!=null&&R0.at(S,x+k,y+j)!==' '&&(!b||c<b[2]))b=[x+k,y+j,c]}if(!b||b[2]<2)break;x=b[0];y=b[1];way.push([x,y])}if(way.length)v.plan={way,t:2.5}}return}
  const to=q.mv||q.walk,way=to&&E[R0.id(S,to[0],to[1])]?R0.path(S,E,R0.id(S,to[0],to[1])).slice(1):[],s=q.k&&SK[q.k],T=s&&(s.to==='one'||s.to==='ally')?R0.who(S,q.x,q.y):null;v.plan={k:q.k,x:q.x,y:q.y,T,way,t:3,g:q.grab};if(!q.k&&!way.length&&!q.grab){v.plan=null;v.rest=.5}}

/** [n] more of the kind of [old], from where nobody of the party stands. */
function come(old,n){const S=B.S,E=[];let g=[S.w-2,S.h>>1],b=-1;for(let y=0;y<S.h;y++)for(let x=0;x<S.w;x++)if(R0.at(S,x,y)==='.'&&!R0.who(S,x,y)){const d=Math.min(...S.u.filter(u=>u.hero).map(u=>Math.hypot(u.x-x,u.y-y)));if(d>b){b=d;g=[x,y]}}say(t('More of them!','Yenileri geliyor!'),1.8);SND.dark();for(let i=0;i<n;i++)R0.call(S,pick(old).kind,{x:g[0],y:g[1],side:1},E,1);showAct(E)}

// ---------------------------------------------------------------- the clock of the live fight
function stepAct(dt){if(A.stop>0){A.stop-=dt;return}const S=B.S;if(A.slow>0){A.slow-=dt;dt*=.35}A.t+=dt;A.think=0;A.red=Math.max(0,(A.red||0)-dt*2.5);
  if(S.over){if(!A.over){A.over=1.3;A.slow=.9;A.live=0;$('pad').hidden=true;$('stick').hidden=true;$('use').hidden=true;joy.on=0}A.over-=dt;if(A.over<=0){A.over=99;const w=UV(A.me);w.v=0;finish();return}}
  const E=[];A.rt-=dt;if(A.rt<=0&&!S.over){A.rt=LONG;S.round++;R0.round(S,E)}if(E.length){showAct(E);if(!A)return}
  for(const q of A.q)q.t-=dt;const due=A.q.filter(q=>q.t<=0);A.q=A.q.filter(q=>q.t>0);for(const q of due){q.f();if(!A)return}
  // where one has only to get away, more keep coming
  if(/reach|steal|rescue|free/.test(S.goal)&&!S.over&&(A.came||0)<4&&A.t>(A.late||12)){A.late=A.t+15;const l=S.u.filter(u=>u.side===1&&!u.thing&&!u.boss&&u.z<2);if(l.length&&l.filter(u=>!u.gone).length<7){A.came=(A.came||0)+1;come(l,2)}}
  // when few are left, those who heard the noise come running, once
  if((A.more||0)<(S.tier>1?2:1)&&S.goal==='kill'&&!S.over&&!B.o.wavy&&A.t>8+(A.more||0)*22){const l=S.u.filter(u=>u.side===1&&!u.thing&&!u.pet),up=l.filter(u=>!u.gone);if(up.length<=l.length*.4){A.more=(A.more||0)+1;const old=l.filter(u=>u.gone&&!u.boss&&u.z<2&&R0.F[u.kind].sk.length),L0=[];void L0;if(old.length>1)come(old,Math.min(6,Math.ceil(l.length/A.more*(A.more>1?.35:.55))))}}
  if(A.next&&(A.next.t-=dt)<0)A.next=null;
  for(const u of S.u.slice()){const v=UV(u);if(v.end){v.end+=dt/.45;v.fall=Math.min(1,v.end);v.show=1-v.fall*.75;if(v.end>=1){v.end=0;v.gone=1;const p=center(u);boom(p[0],p[1]+.2,p[2],0x8a7a6a,12,{vy:1.4})}continue}
    if(v.grow){v.show=Math.min(1,v.show+dt*3);if(v.show>=1)v.grow=0}if(u.gone||v.gone)continue;
    for(const k in v.cd)if(v.cd[k]>0)v.cd[k]-=dt;if(v.busy>0)v.busy-=dt;if(v.run>0)v.run-=dt;if(v.wind){v.wind.t+=dt}
    // one's own turn of the clock: wounds burn, blessings fade
    if(!S.over&&!u.caged&&!u.thing&&(v.beat-=dt)<=0){v.beat=BEAT;const L0=[];S.cur=u.id;L0.push(...R0.end(S));if(!S.over&&!u.gone){const so=u.soft;if(u.side)u.soft=so*HARD[1]*1.9;R0.upkeep(S,u,L0);u.soft=so}u.react=0;R0.done(S,L0);S.cur=A.me.id;if(L0.length)showAct(L0);if(u.gone)continue}
    if(v.tw){const w=v.tw;w.t+=dt;const q=Math.min(1,w.t/w.d);const nx=mix(w.a,w.x,q),ny=mix(w.b,w.y,q);if(!w.soft||REAL(S,u,nx,ny)){v.x=nx;v.y=ny}v.lift=Math.sin(q*PI)*w.h;if(q>=1){v.tw=null;v.lift=0;settle(u,v)}}
    if(u.down){v.v=0;continue}
    if(u===A.me&&(!AUTO||v.roll))stepMe(u,v,dt);else if(!S.over&&!u.caged&&!u.thing)mind(u,v,dt);
    if(v.want!==undefined){const d=turn(v.want-v.face);v.face+=d*Math.min(1,dt*(u.side?9:13))}}
  // nobody stands in anybody
  const l=S.u.filter(u=>!u.gone&&!u.down&&!UV(u).tw&&!UV(u).roll&&!u.caged);for(let i=0;i<l.length;i++)for(let j=i+1;j<l.length;j++){const a=l[i],b=l[j],p=A.at(a),q=A.at(b),dx=q[0]-p[0],dy=q[1]-p[1],R=(a.z+b.z)*.38+.06,d=Math.hypot(dx,dy);if(d>=R)continue;const n=d||.01,k=(R-d)*Math.min(1,dt*9),wa=a.thing||a.z>b.z?0:b.thing||b.z>a.z?1:.5;if(wa)glide(a,UV(a),-dx/n*k*wa,-dy/n*k*wa);if(wa<1)glide(b,UV(b),dx/n*k*(1-wa),dy/n*k*(1-wa))}
  if(A.me.down||A.me.gone){const n=S.u.find(u=>u.hero&&u.side===0&&!u.down&&!u.gone);if(n)takeHand(n.id)}
  if(A.lock&&(A.lock.gone||A.lock.down||apart(A.me,A.lock)>9))A.lock=null;if(!A.lock&&!S.over)A.lock=pickFoe(7);
  if(A.lock&&!(sh.free>0)&&!S.over){const p=A.at(A.me),q=A.at(A.lock),d=Math.hypot(q[0]-p[0],q[1]-p[1]);if(d>.8){const w=turn(Math.atan2(-(q[0]-p[0]),-(q[1]-p[1]))-sh.yaw);sh.yaw+=w*Math.min(1,dt*(Math.abs(w)>1.2?1.6:.8))}}sh.free=Math.max(0,(sh.free||0)-dt);
  if(A.dirty){A.dirty=0;remesh()}
  if(B.o.tick&&!S.over)B.o.tick(S,dt);if(A)hudAct()}
function stepMe(u,v,dt){const S=B.S;if(v.roll){const r=v.roll;r.t+=dt;const q=r.t/r.d;glide(u,v,r.x*dt*7.2,r.y*dt*7.2);v.spin=q;v.lift=Math.sin(Math.min(1,q)*PI)*.12;if(r.t>.3)u.roll=0;if(q>=1){v.roll=null;v.spin=0;v.lift=0;u.roll=0;const L0=[];R0.tread(S,u,L0);R0.done(S,L0);showAct(L0)}return}
  const[a,b,m]=wish();if(m>.3)A.chase=A.chase&&A.chase.t>1.1?A.chase:null;
  if(A.hold&&!(v.busy>0)&&!A.chase)tryDeed(u.sk[0],1);if(A.next&&!(v.busy>0)&&!v.tw){const k=A.next.k;A.next=null;tryDeed(k)}
  if(v.tw)return;let sp=pace(u)*(v.busy>0?.32:1)*(v.run>0?1.5:1);
  if(m>0&&!A.chase){v.want=undefined;if(!(v.busy>0))v.face+=turn(Math.atan2(a,b)-v.face)*Math.min(1,dt*13);const g=glide(u,v,a*m*sp*dt,b*m*sp*dt);moving(v,Math.min(1.2,g/dt/3.4),dt);if(v.v>.3){v.foot=(v.foot||0)+g;if(v.foot>.95){v.foot=0;SND.step()}}}
  else if(A.chase&&!(v.busy>0)){const c=A.chase;c.t-=dt;if(c.t<0||c.T.gone||c.T.down){A.chase=null;v.v=0;return}const s=SK[c.k],r=(s.r||1)<2&&!s.rush?1.9:R0.range(u,s)+.5;if(apart(u,c.T)<=r&&((s.r||1)<2||first(c.T,()=>R0.can(S,u,c.k,c.T.x,c.T.y)))){A.chase=null;tryDeed(c.k);return}const p=A.at(u),q=A.at(c.T),l=Math.hypot(q[0]-p[0],q[1]-p[1])||1,g=glide(u,v,(q[0]-p[0])/l*sp*1.1*dt,(q[1]-p[1])/l*sp*1.1*dt);v.want=Math.atan2(q[0]-p[0],q[1]-p[1]);moving(v,Math.min(1.2,g/dt/3.4),dt)}
  else v.v=0}

// ---------------------------------------------------------------- what is seen over it
function drawAct(){const l=A.lock;if(l&&!l.gone){const p=A.at(l),y=hAt(clamp(l.x,0,B.S.w-1),clamp(l.y,0,B.S.h-1));G3.put(ring(),p[0],y+.05,p[1],clockT,l.z*1.05+Math.sin(clockT*6)*.04,0xff5030,.8)}
  for(const u of B.S.u){const v=UV(u);if(v.wind&&!u.gone){const p=A.at(u),q=clamp(v.wind.t/v.wind.d,0,1);G3.put(ring(),p[0],.07,p[1],0,u.z*(1.9-q*.9),0xffb020,.9)}}}
let goalX=null;
function hudAct(){if(!A||!B)return;const S=B.S,u=A.me,v=UV(u);
  const h=S.u.filter(q=>q.hero&&q.side===0),th='<div id="goal" class="p"><b>'+titleOf()+'</b>'+(B.o.goal?B.o.goal():goalText(B.b,B.k)+(S.n&&/hold|guard/.test(S.goal)?' · '+Math.max(0,S.n-S.round+1):''))+'</div><div id="order">'+h.map(q=>'<i data-w="'+q.id+'" class="'+(q===u?'on':'')+(q.down?' out':'')+'"><u style="background-image:url('+face(figOf(q))+')"></u><em><s style="width:'+Math.round(Math.max(0,q.hp/q.max*100))+'%"></s></em></i>').join('')+'</div><button class="sq" data-a="menu">'+svg('pause')+'</button>';
  if(th!==A.hk){A.hk=th;top0.innerHTML=th}
  const bs=S.u.find(q=>q.boss&&q.side===1&&!q.gone),b=$('boss');if(bs){const s='<span>'+uname(bs)+'</span><span class="bar foe"><i style="width:'+(bs.hp/bs.max*100).toFixed(1)+'%"></i></span>';if(b.hidden)b.hidden=false;if(b._s!==s){b._s=s;b.innerHTML=s}}else if(!b.hidden)b.hidden=true;
  if(!A.live)return;
  const w='<div id="who" class="p"><b>'+uname(u)+'</b><span class="bar"><i style="width:'+Math.round(u.hp/u.max*100)+'%"></i>'+(u.tmp>0?'<s style="width:'+Math.min(100,Math.round(u.tmp/u.max*100))+'%"></s>':'')+'</span><span>'+Math.max(0,u.hp)+'/'+u.max+'</span></div>';if(w!==A.wk){A.wk=w;bot.hidden=false;bot.innerHTML=w}
  const all=u.sk.slice(1).concat(u.form?[]:[]),items=R0.BAG.filter(k=>S.bag[k]>0&&k!=='potion'),l=all.concat(items),heal=S.bag.potion>0?'potion':S.bag.grand>0?'grand':null,pages=Math.max(1,Math.ceil(l.length/4));A.page%=pages;const now=l.slice(A.page*4,A.page*4+4),slots=[u.sk[0],'roll',...now];while(slots.length<6)slots.push(null);
  const pk=u.id+slots.join()+pages+heal+(heal?S.bag[heal]:'')+innerWidth;const pad=$('pad');
  if(pk!==A.pk){A.pk=pk;const bt=(p,k,i,c,x='')=>'<button data-p="'+k+'" class="'+c+'" style="left:'+p[0]+'px;top:'+p[1]+'px;width:'+p[2]+'px;height:'+p[2]+'px">'+i+x+'<b hidden></b></button>';
    pad.innerHTML=slots.map((k,i)=>!k?'':k==='roll'?bt(PAD[1],'roll',svg('step'),'q'):bt(PAD[i],k,skSign(k),i?SK[k].q?'q':'':'main',SK[k].item?'<em>'+S.bag[k]+'</em>':'')).join('')+(heal?bt([176,18,50],heal,skSign(heal),'q','<em>'+S.bag[heal]+'</em>'):'')+(pages>1?bt([205,100,36],'page',svg('next'),''):'')}
  for(const q of pad.children){const k=q.dataset.p,c=k==='page'?0:v.cd[k]||0,n=q.lastChild,s=c>.25&&k!==u.sk[0]?c<1?c.toFixed(1):String(Math.ceil(c)):'';if(n._s!==s){n._s=s;n.textContent=s;n.hidden=!s}}
  const g=handNear(),e=$('use');if(g){const k=g.i+g.n;if(e.hidden||e.dataset.k!==k){e.dataset.k=k;e.hidden=false;e.innerHTML=svg(g.i)+'<span>'+g.n+'</span>'}}else if(!e.hidden)e.hidden=true}
$('pad').addEventListener('pointerdown',e=>{const b=e.target.closest('button');if(!b||!A||paused)return;e.preventDefault();e.stopPropagation();wake();const k=b.dataset.p;b.classList.add('hit');setTimeout(()=>b.classList.remove('hit'),110);if(k==='roll')rollAway();else if(k==='page'){A.page++;SND.tap()}else{if(k===A.me.sk[0]){A.hold=1;A.hid=e.pointerId}tryDeed(k)}});
for(const n of['pointerup','pointercancel'])addEventListener(n,e=>{if(A&&A.hold&&e.pointerId===A.hid)A.hold=0});
top0.addEventListener('click',e=>{const i=e.target.closest('[data-w]');if(i&&A)takeHand(+i.dataset.w)});
addEventListener('keydown',e=>{if(!A||!A.live||paused||!veil.hidden||e.repeat)return;const c=e.code;if(c==='Space'){e.preventDefault();rollAway()}else if(c==='KeyJ'){A.hold=1;A.hid=-9;tryDeed(A.me.sk[0])}else if(c==='KeyE'||c==='Enter')useHand();else if(c==='Tab'){e.preventDefault();const h=B.S.u.filter(q=>q.hero&&q.side===0&&!q.down&&!q.gone),i=h.indexOf(A.me);takeHand(h[(i+1)%h.length].id)}else if(c==='KeyQ'){const k=B.S.bag.potion>0?'potion':'grand';if(B.S.bag[k]>0)tryDeed(k)}else if(/^Digit[1-9]$/.test(c)){const k=A.me.sk[+c[5]];if(k)tryDeed(k)}});
addEventListener('keyup',e=>{if(A&&e.code==='KeyJ')A.hold=0});
