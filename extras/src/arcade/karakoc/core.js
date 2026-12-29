'use strict';
/* Kara Koç: what every part shares: the save, the sheets of paper on screen, the fingers. */
const $=id=>document.getElementById(id);
const clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,rand=(a,b)=>a+Math.random()*(b-a),irand=n=>Math.random()*n|0,choice=a=>a[Math.random()*a.length|0],dist=(a,b)=>Math.hypot(a.x-b.x,a.z-b.z);
const shuffle=a=>{for(let i=a.length-1;i>0;i--){const j=irand(i+1);[a[i],a[j]]=[a[j],a[i]]}return a};
const KEY='karakoc';
let S=null,opt={sound:1};
try{opt={...opt,...JSON.parse(localStorage.getItem(KEY+'.opt')||'{}')}}catch(e){}
const saveOpt=()=>{try{localStorage.setItem(KEY+'.opt',JSON.stringify(opt))}catch(e){}};
const loadSave=()=>{try{const s=JSON.parse(localStorage.getItem(KEY)||'null');return s&&s.v===1?s:null}catch(e){return null}};
// a save that cannot be read is set aside, never written over
try{const r=localStorage.getItem(KEY);if(r){let ok=false;try{ok=JSON.parse(r).v===1}catch(e){}if(!ok)localStorage.setItem(KEY+'.old',r)}}catch(e){}
const save=()=>{if(!S||!S.flags.intro)return;try{localStorage.setItem(KEY,JSON.stringify(S))}catch(e){}};
function fresh(){return{v:1,day:1,tod:.2,res:{odun:6,tas:0,kemik:0,bez:0,yemis:4,kok:3,mantar:0,basak:0},meals:[],fol:[],nid:1,bld:[],gone:[],mourn:0,tree:[],pts:1,dev:0,lean:0,laws:{},lawQ:null,lawDay:2,cd:{},sermon:0,empty:0,awake:0,
  cloaks:['kara'],cloak:'kara',weps:['makas','degnek'],curses:['murekkep','karga'],guard:[],spirit:[],spare:{},flags:{},mess:[],cut:{},evT:70,runs:0,ended:0}}

// ---------------------------------------------------------------- little pictures cut from the sheet
const ICONS={};
function icon(n){if(n[0]==='@')return Skin.ico(n.slice(1));if(ICONS[n])return ICONS[n];const s=G.SP[n];if(!s)return'';const src=G.page['c'+s.g],c=document.createElement('canvas'),A=src.width,w=(s.u1-s.u0)*A,h=(s.v1-s.v0)*A;c.width=Math.max(1,w|0);c.height=Math.max(1,h|0);c.getContext('2d').drawImage(src,s.u0*A,s.v0*A,w,h,0,0,c.width,c.height);Pics.set('a-'+n,c);return ICONS[n]=Pics.of('a-'+n)}
const img=(n,a)=>`<img src="${icon(n)}" alt="" ${a||''}>`;
const costHTML=c=>Object.entries(c).map(([k,n])=>`<span class="cost${(S.res[k]||0)<n?' bad':''}">${img('i_'+k)}${n}</span>`).join('');
const can=c=>Object.entries(c).every(([k,n])=>(S.res[k]||0)>=n);
const pay=c=>{for(const[k,n]of Object.entries(c))S.res[k]-=n;hudDirty=true};
const gain=(k,n)=>{S.res[k]=(S.res[k]||0)+n;hudDirty=true};
let hudDirty=true;

// ---------------------------------------------------------------- sheets laid over the stage
const veil=$('veil');
let busy=0,closer=null;
/** h: the sheet. on: what each data-k does. o.close: what the back button does (null: it cannot be left). */
/** A sheet that is waited for ([keep]) and gets covered by another comes back when that one is closed: nothing in the tale may hang on it. */
let owner=null;const held=[];
function panel(h,on,o){o=o||{};if(owner&&owner!==o.keep)held.push(owner);owner=o.keep||null;if(owner&&!owner.redo)owner.redo=()=>panel(h,on,o);veil.onclick=null;veil.className=o.cls||'';veil.innerHTML=h;veil.hidden=false;busy=1;closer=o.close===undefined?shut:o.close;stopStick();
  for(const e of veil.querySelectorAll('[data-k]'))e.onclick=ev=>{ev.stopPropagation();SND.init();SND.play('tap');const f=on&&on[e.dataset.k];if(f)f(e.dataset.v,e)}}
function shut(){veil.hidden=true;veil.innerHTML='';veil.onclick=null;busy=0;closer=null;hudDirty=true;owner=null;const q=held.pop();if(q)q.redo()}
const card=(title,body,foot)=>`<div class="card p">${title?`<h2>${title}</h2>`:''}${body}<div class="row">${foot===undefined?`<button class="btn" data-k="x">${t('Close','Kapat')}</button>`:foot}</div></div>`;
const sheet=(title,body,on,foot)=>panel(card(title,body,foot),{x:shut,...on});
/** Lines one after another: [who, [en,tr]] or ready strings. */
function talk(lines,who){return new Promise(res=>{let i=0;const keep={redo(){i--;next()}},next=()=>{if(i>=lines.length){shut();res();return}const l=lines[i++],w=l[0]?T(l[0]):'';
  const face=w&&typeof Tale!=='undefined'?Tale.portrait(l[0][0],l[2]):null;
  panel(`<div id="talk" class="p${w?'':' tale'}">${face?img(face,'class="face"'):''}${w?`<b>${w}</b>`:''}<p>${T(l[1])}</p><div class="row"><button class="btn go" data-k="n">${img('@next')}</button></div></div>`,{n:next},{cls:'low',close:null,keep});veil.onclick=()=>{SND.play('page');next()};SND.play(w?'say':'page',w?w.length:0)};next()})}
/** A question with answers; gives back the key picked. */
function ask(title,body,answers,o){return new Promise(res=>{const on={};answers.forEach((a,i)=>on['a'+i]=()=>{shut();res(a.k)});
  panel(card(title,body,(answers.some(a=>a.ic)?answers.map((a,i)=>a.ic?`<button class="btn pickrow ${a.go?'go':''}" data-k="a${i}" ${a.off?'disabled':''}>${img(a.ic)}<span>${a.n}${a.d?`<small>${a.d}</small>`:''}</span></button>`:`<button class="btn" data-k="a${i}">${a.n}</button>`):answers.map((a,i)=>`<button class="btn ${a.go?'go':''}" data-k="a${i}" ${a.off?'disabled':''}>${a.n}${a.d?`<small>${a.d}</small>`:''}</button>`)).join('')),on,{close:null,keep:{},...o})})}
let sayT=0;function say(s,n){$('say').textContent=s;sayT=n||2.2}

// ---------------------------------------------------------------- fingers and keys
const In={x:0,y:0,b:[0,0,0,0],hit:[0,0,0,0]};
let stickId=null,sx0=0,sy0=0;const keys={};
const stick=$('stick'),cv=$('c');
function stopStick(){stickId=null;stick.hidden=true;In.x=In.y=0;In.b=[0,0,0,0]}
cv.addEventListener('pointerdown',e=>{SND.init();SND.hush(false);if(busy||stickId!==null)return;e.preventDefault();if(Main.mode==='camp'&&Camp.drag(e.clientX,e.clientY)){stickId=-e.pointerId-9;return}stickId=e.pointerId;sx0=e.clientX;sy0=e.clientY;stick.style.left=sx0+'px';stick.style.top=sy0+'px';stick.firstChild.style.transform='';stick.hidden=false;try{cv.setPointerCapture(e.pointerId)}catch(_){}});
cv.addEventListener('pointermove',e=>{if(stickId===-e.pointerId-9){Camp.drag(e.clientX,e.clientY);return}if(e.pointerId!==stickId)return;let dx=e.clientX-sx0,dy=e.clientY-sy0;const d=Math.hypot(dx,dy),R=46;if(d>R){const k=(d-R)/d;sx0+=dx*k;sy0+=dy*k;stick.style.left=sx0+'px';stick.style.top=sy0+'px';dx-=dx*k;dy-=dy*k}stick.firstChild.style.transform=`translate(${dx}px,${dy}px)`;const m=Math.hypot(dx,dy);if(m<7){In.x=In.y=0}else{In.x=dx/R;In.y=dy/R}});
const lift=e=>{if(stickId===-e.pointerId-9){Camp.drag(0,0,1);stickId=null;return}if(e.pointerId===stickId)stopStick()};
cv.addEventListener('pointerup',lift);cv.addEventListener('pointercancel',lift);
for(let i=0;i<4;i++){const b=$('b'+i);const up=()=>{In.b[i]=0;b.classList.remove('down')};
  b.addEventListener('pointerdown',e=>{e.preventDefault();SND.init();SND.hush(false);if(busy)return;In.b[i]=1;In.hit[i]=1;b.classList.add('down')});b.addEventListener('pointerup',up);b.addEventListener('pointercancel',up);b.addEventListener('pointerleave',up)}
const KB={KeyJ:0,Space:0,KeyE:0,Enter:0,KeyK:1,KeyQ:1,KeyL:2,ShiftLeft:2,KeyI:3,KeyR:3};
addEventListener('keydown',e=>{if(e.code==='Escape'){window.back();return}if(busy)return;keys[e.code]=1;const b=KB[e.code];if(b!==undefined&&!e.repeat){In.hit[b]=1;In.b[b]=1;e.preventDefault()}});
addEventListener('keyup',e=>{keys[e.code]=0;const b=KB[e.code];if(b!==undefined)In.b[b]=0});
function axis(){let x=In.x+(In.gx||0),y=In.y+(In.gy||0);x+=(keys.KeyD||keys.ArrowRight?1:0)-(keys.KeyA||keys.ArrowLeft?1:0);y+=(keys.KeyS||keys.ArrowDown?1:0)-(keys.KeyW||keys.ArrowUp?1:0);const d=Math.hypot(x,y);return d>1?[x/d,y/d,1]:[x,y,d]}
const took=i=>{const v=In.hit[i];In.hit[i]=0;return v};
const btnCache=['','','',''];
function setButton(i,ic,label,off){const k=ic+'|'+label+'|'+(off?1:0),b=$('b'+i);if(btnCache[i]===k)return;btnCache[i]=k;b.innerHTML=(ic?img(ic):'')+(label?`<span>${label}</span>`:'');b.classList.toggle('no',!!off)}

/** How far the camera stands, so the same ground is seen on a tall and a wide screen. */
function frame(cam,near){const a=innerWidth/innerHeight;cam.fov=a<1?.74:.6;cam.p=a<1?.86:.74;cam.d=(a<.6?21:a<1?19:a<1.5?17:14.5)*(near||1);G.env.f0=cam.d+3;G.env.f1=cam.d+24}
