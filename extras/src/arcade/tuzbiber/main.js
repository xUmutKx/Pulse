'use strict';
/* Starts it all, listens to keys, fingers, mouse and pads, and lets time pass. */
const Q=new URLSearchParams(location.search);let sim=null,bots=null,state='title',on=0,last=0,raf=0,keep=null,acc=0;
const keysDown=new Set(),stick={id:null,x:0,y:0,dx:0,dy:0,t:0};
document.documentElement.lang=TR?'tr':'en';document.title=t('Pinch & Dash','Tuz Biber');if(window.Lang)Lang.when(()=>state==='title'&&$('sheet').hidden);
const coarse=matchMedia('(pointer:coarse)').matches;document.body.classList.toggle('touch',coarse);document.body.classList.toggle('left',!!Save.d.left);

// ------------------------------------------------ what the kitchen tells, seen and heard
function heard(n,a,b,c,d,e){const live=state==='play'||state==='lesson';if(live&&n!=='order'||live&&!sim.lesson){Snd.play(n);if(Crew.role==='host'&&Crew.evs.length<12)Crew.evs.push(n)}const at=s=>[WX(s.x),TOP+.3,WZ(s.tr===undefined?s.z:sim.z(s))];
  if(n==='order')live&&UI.order(a);else if(n==='served'){Scene.gulls.push({t:0,z:WZ(a==='x'?2:2.5)});if(live){UI.off(e,'gone');UI.pop(KW-1,3.2,2.5,'+'+b,'#ffd24a');if(c>1)UI.pop(KW-1.2,4.6,2.5,'x'+c,'#fff')}Bits.burst(16,WX(KW-1),TOP+.6,WZ(2.5),{v:5,vy:3,s:.13,c:0xffcf4d,f:.4,l:.8})}
  else if(n==='missed'){if(live){UI.off(a,'bad');Scene.shake=.35}}else if(n==='chop'){const[x,y,z]=at(a),col=FOODS[b.k].c2;Bits.burst(4,x,y+.1,z,{v:2.2,vy:2,s:.09,c:col,l:.5})}
  else if(n==='cut'){const[x,y,z]=at(a);Bits.burst(8,x,y+.2,z,{v:2.6,vy:2,s:.08,c:0xffffff,l:.5,f:.6})}else if(n==='scrub'){const[x,y,z]=at(a);Bits.burst(4,x,y,z,{v:1.5,vy:1.6,s:.14,c:0xf4fdff,l:.8,g:3})}else if(n==='splash'){const[x,y,z]=at(a);Bits.burst(10,x,y,z,{v:2,vy:3,s:.11,c:0x9fe3ee,l:.6})}
  else if(n==='got'){if(live){Snd.play('served');UI.pop(a.x,2.6,a.z,{boots:t('Quick boots!','Hızlı ayak!'),knife:t('Sharp hands!','Keskin eller!'),clock:t('More time!','Ek süre!'),frost:t('Nothing burns!','Hiçbir şey yanmaz!'),coin:t('Double coins!','Çift para!')}[a.k],'#ffd24a')}Bits.burst(20,WX(a.x),.9,WZ(a.z),{v:4,vy:3,s:.12,c:0xffe27a,l:.7,f:.4})}
  else if(n==='dash'){for(let i=0;i<9;i++)Bits.add(WX(a.x)-a.fx*any(0,.6),any(.1,1.4),WZ(a.z)-a.fz*any(0,.6),{v:1.2,vx:-a.fx*3,vz:-a.fz*3,s:.085,c:a.i?0x2a2024:0xffffff,l:.6,g:8})}
  else if(n==='spray'){for(let i=0;i<2;i++)Bits.add(WX(a.x)+a.fx*1.5,1.5,WZ(a.z)+a.fz*1.5,{v:1.1,vx:a.fx*10,vz:a.fz*10,s:.16,c:0xffffff,l:.42,g:2,grow:2.2})}
  else if(n==='put'&&b||n==='thud'){const s=b||a,x=WX(s.x),z=WZ(s.tr===undefined?s.z:sim.z(s));Bits.burst(3,x,b?TOP+.1:.1,z,{v:1.6,s:.07,c:0xfff4da,l:.35})}else if(n==='fire')Scene.shake=.5;else if(n==='bump')Scene.shake=.55;else if(n==='out'){const[x,y,z]=at(a);Bits.burst(10,x,y,z,{v:1.4,vy:2,s:.3,c:0xffffff,l:.9,g:-1,grow:1.6})}
  else if(n==='nobody'&&live)UI.pop(KW-1.4,3.2,2.5,t('Nobody asked','Kimse istemedi'),'#ffb9a8');else if(n==='over')finish()}

// ------------------------------------------------ rounds
function begin(lesson){Snd.wake();UI.sheet('');UI.clear();$('title').hidden=true;$('hud').hidden=false;bots=null;on=0;Scene.gulls=[];Bits.l=[];const n=lesson?1:Crew.size();sim=new Sim({mode:lesson?'calm':Save.d.mode,lesson,say:heard,cooks:Math.max(2,n),chef:lesson?0:Save.d.chef,place:lesson?'ferry':Save.d.place});Scene.go(sim.place);if(!lesson&&n===1&&Save.d.mate)bots=[new Helper(sim,1)];Crew.start(lesson?1:n);document.body.classList.toggle('mate',!!bots);state=lesson?'lesson':'play';UI.washed=0;Snd.fast=1;Snd.beat=0;if(lesson)sim.order('salad');else Snd.horn();fit();wakeUp()}
function home(){Crew.stop();UI.sheet('');UI.clear();$('hud').hidden=true;state='title';on=0;sim=new Sim({mode:'calm',say:heard,place:Save.d.place,chef:Save.d.chef});Scene.go(sim.place);bots=[new Helper(sim,0),new Helper(sim,1)];for(let i=0;i<60*26;i++){bots.forEach(b=>b.think(1/60));sim.step(1/60)}Scene.gulls=[];Bits.l=[];UI.title();fit();wakeUp()}
function finish(){if(state==='title'){home();return}const d=Save.d,m=sim.mode,alone=Crew.n<2,best=alone&&sim.coins>(d.best[m]||0);if(best)d.best[m]=sim.coins;if(alone)d.stars[m]=Math.max(d.stars[m]||0,sim.stars());d.rounds++;d.dishes+=sim.served;Save.put();state='end';setTimeout(()=>{if(state==='end')UI.end(sim,best&&d.rounds>1)},900)}
function rest(){if(state!=='play'&&state!=='lesson'||Crew.role&&document.hidden)return;keep=state;state='pause';Snd.quiet(true);UI.pause()}
function carry(){if(state!=='pause')return;state=keep;UI.sheet('');Snd.quiet(false);wakeUp()}
function swap(){if(state!=='play'&&state!=='lesson'||bots||Crew.n>1)return;const c=sim.cooks[on];c.mx=c.mz=0;sim.stop(c);on^=1;Snd.play('swap');sim.cooks[on].hop=.18}
const me=()=>sim.cooks[on],busy=()=>state==='play'||state==='lesson';
function press(k,down=true){if(!busy())return;if(k==='act'&&!down){sim.stop(me());return}if(!down)return;me().go=null;if(k==='use')sim.use(me());else if(k==='act')sim.act(me());else if(k==='dash')sim.dash(me());else if(k==='swap')swap()}

// ------------------------------------------------ keys
const MAPK={Space:'use',Enter:'use',KeyE:'use',KeyF:'act',ControlLeft:'act',ControlRight:'act',KeyK:'act',ShiftLeft:'dash',ShiftRight:'dash',KeyQ:'swap',Tab:'swap'};
addEventListener('keydown',e=>{if(/TEXTAREA|INPUT/.test(e.target.tagName))return;if(e.code==='Escape'||e.code==='KeyP'){if(state==='pause')carry();else if(busy())rest();else if(state==='title')UI.sheet('');return}if(!busy())return;if(Crew.n>1){e.preventDefault();if(!e.repeat){Snd.wake();keysDown.add(e.code);Crew.key(e.code,true)}return}if(MAPK[e.code]||/^Arrow|^Key[WASD]$/.test(e.code))e.preventDefault();if(e.code==='KeyV'&&!e.repeat){view();return}if(e.repeat)return;Snd.wake();document.body.classList.remove('touch');keysDown.add(e.code);if(MAPK[e.code])press(MAPK[e.code])});
addEventListener('keyup',e=>{keysDown.delete(e.code);if(Crew.n>1){Crew.key(e.code,false);return}if(MAPK[e.code]==='act')press('act',false)});addEventListener('blur',()=>keysDown.clear());
function view(){Save.d.view^=1;Save.put();Snd.play('swap')}
function keyWay(){const k=(...c)=>c.some(x=>keysDown.has(x))?1:0;return[k('KeyD','ArrowRight')-k('KeyA','ArrowLeft'),k('KeyS','ArrowDown')-k('KeyW','ArrowUp')]}
// ------------------------------------------------ fingers and mouse: drag to walk, tap a counter to go there and do what belongs there
const C0=$('c');
function tapAt(px,py){const r=G3.ray(px,py),c=G3.cam;let best=null,bd=.62;const at=y=>{const k=(y-c.y)/r[1];return[(c.x+r[0]*k)/U+6,(c.z+r[2]*k)/U+3.5]};const[x,z]=at(TOP+.2);for(const s of sim.st){const d=Math.max(Math.abs(s.x-x),Math.abs(sim.z(s)-z));if(d<bd){bd=d;best=s}}const[fx,fz]=at(0),[hx,hz]=at(1.4),o=sim.cooks[on^1];if(!best&&Math.hypot(o.x-hx,o.z-hz)<.7){swap();return}const k=me();k.work=null;
  if(best)k.go={s:best,x:best.x,t:0,then:()=>{if(!k.hold&&sim.job(best))sim.act(k);else sim.use(k)}};else k.go={x:clamp(fx,1,KW-2),z:clamp(fz,1,KH-2),t:0}}
C0.addEventListener('pointerdown',e=>{Snd.wake();if(!busy()||Crew.n>1)return;if(e.pointerType==='touch'){document.body.classList.add('touch');if(stick.id!==null)return;Object.assign(stick,{id:e.pointerId,x:e.clientX,y:e.clientY,dx:0,dy:0,t:performance.now(),far:0});const s=$('stick');s.style.left=e.clientX+'px';s.style.top=e.clientY+'px';C0.setPointerCapture(e.pointerId)}else if(e.button===0)tapAt(e.clientX,e.clientY);else if(e.button===2)press('act')});
C0.addEventListener('pointermove',e=>{if(e.pointerId!==stick.id)return;let x=e.clientX-stick.x,y=e.clientY-stick.y;const l=Math.hypot(x,y);stick.far=Math.max(stick.far,l);if(l>58){stick.x+=x*(1-58/l);stick.y+=y*(1-58/l);x*=58/l;y*=58/l}stick.dx=x/58;stick.dy=y/58;const s=$('stick');if(stick.far>10){s.classList.add('on');s.style.left=stick.x+'px';s.style.top=stick.y+'px';s.firstElementChild.style.transform=`translate(${x*.7}px,${y*.7}px)`;if(busy())me().go=null}});
const drop=e=>{if(e.pointerId!==stick.id)return;stick.id=null;$('stick').classList.remove('on');stick.dx=stick.dy=0;if(e.type==='pointerup'&&stick.far<10&&performance.now()-stick.t<320&&busy())tapAt(e.clientX,e.clientY)};C0.addEventListener('pointerup',drop);C0.addEventListener('pointercancel',drop);addEventListener('contextmenu',e=>{if(e.target.tagName!=='TEXTAREA')e.preventDefault()});
for(const b of document.querySelectorAll('#pads button')){b.addEventListener('pointerdown',e=>{e.preventDefault();b.classList.add('in');b.setPointerCapture(e.pointerId);Snd.wake();press(b.dataset.k)});const up=()=>{b.classList.remove('in');press(b.dataset.k,false)};b.addEventListener('pointerup',up);b.addEventListener('pointercancel',up)}
// ------------------------------------------------ game pads
const padWas={};function pads(){const l=navigator.getGamepads?navigator.getGamepads():[];for(const p of l){if(!p||!p.connected)continue;const b=(i,f)=>{const d=p.buttons[i]&&p.buttons[i].pressed;if(d!==!!padWas[i]){padWas[i]=d;f(d)}};b(0,d=>press('use',d));b(2,d=>press('act',d));b(1,d=>press('dash',d));b(3,d=>press('swap',d));b(5,d=>press('swap',d));b(9,d=>{if(d)state==='pause'?carry():rest()});const x=p.axes[0]||0,y=p.axes[1]||0;if(Math.hypot(x,y)>.25)return[x,y]}return null}

// ------------------------------------------------ buttons of the pages
document.addEventListener('click',e=>{const b=e.target.closest('button');if(!b)return;Snd.wake();const g=b.dataset.go,d=Save.d;if(b.id==='bPause'){rest();return}if(b.id==='bView'){view();return}if(g||b.dataset.m||b.dataset.sw)Snd.play('ui');if(b.dataset.n){d.players=Math.max(1,Math.min(4,d.players+ +b.dataset.n));Snd.play('ui');Save.put();UI.title();return}if(b.dataset.mate){d.mate=d.mate?0:1;Snd.play('ui');Save.put();UI.title();return}
  if(b.dataset.net){Snd.play('ui');Crew.net(b.dataset.net);return}
  if(b.dataset.p){d.place=b.dataset.p;Snd.play('ui');Save.put();home();return}
  if(b.dataset.m){d.mode=b.dataset.m;Save.put();UI.title();return}
  if(b.dataset.sw){const k=b.dataset.sw;d[k]=d[k]?0:1;b.setAttribute('aria-checked',!!d[k]);Save.put();Snd.on=d.snd;Snd.mus=d.mus;Snd.vol();document.body.classList.toggle('left',!!d.left);return}
  if(g==='play'){if(!d.lesson&&!d.rounds&&state==='title'&&Crew.size()<2)begin(true);else begin(false)}else if(g==='lesson')begin(true);else if(g==='set')UI.settings();else if(g&&g.startsWith('book'))UI.book(g.slice(5));else if(g==='chef')UI.chefs();else if(g&&g.startsWith('chef')){d.chef=+g.slice(4);Save.put();home()}else if(g==='close'){UI.sheet('');UI.title()}else if(g==='on')carry();else if(g==='again'&&Crew.role){if(Crew.role==='host'){UI.sheet('');Crew.net('go')}else UI.sheet(`<h2>${t('Waiting for the host.','Kurucu bekleniyor.')}</h2><div class="col"><button class="btn t s" data-go="home">${t('Leave','Ayrıl')}</button></div>`)}else if(g==='again'){Snd.quiet(false);begin(state==='pause'&&keep==='lesson')}else if(g==='home'){Snd.quiet(false);home()}
  else if(g==='copy'){const a=$('save');a.value=Save.out();a.select();const ok=()=>UI.settings(t('Copied','Kopyalandı'));if(navigator.clipboard)navigator.clipboard.writeText(a.value).then(ok,()=>document.execCommand('copy')&&ok());else if(document.execCommand('copy'))ok()}
  else if(g==='load')UI.settings(Save.in($('save').value)?t('Loaded','Yüklendi'):t('That is not a save','Bu bir kayıt değil'))});

// ------------------------------------------------ the camera's place on the page
function fit(){const w=innerWidth,h=innerHeight,tall=h>w*1.05,touch=document.body.classList.contains('touch');if(state==='title'&&!Q.has('shot')){Scene.fit(w,h,tall?[w*.02,h*.2,w*.96,h*.6]:[w*.04,h*.16,w*.92,h*.8],{pitch:tall?-1:-.9})}else if(Crew.n>1)Scene.fit(w,h,Crew.box(w,h));else if(tall)Scene.fit(w,h,[6,226,w-12,h-226-(touch?206:26)]);else if(h<520)Scene.fit(w,h,[88,14,w-88-(touch?204:12),h-22]);else Scene.fit(w,h,[touch?w*.06:w*.02,h*.155,touch?w*.88:w*.96,h*.825]);if(shot&&shot.cam)Object.assign(Scene.base,shot.cam);Crew.lay();still=2}
let still=2;addEventListener('resize',()=>{fit();wakeUp()});

// ------------------------------------------------ time
function step(dt){const c=me();if(busy()&&Crew.n>1){Crew.step(dt)}else if(busy()){let[x,y]=keyWay();const p=pads();if(p)[x,y]=p;if(stick.id!==null&&stick.far>10){x=stick.dx;y=stick.dy}c.lock=!!Scene.eye();if(c.lock){if(x||y){c.go=null;if(Math.abs(x)>.18){c.a-=x*dt*3;c.fx=Math.sin(c.a);c.fz=Math.cos(c.a);c.work=null}const v=Math.abs(y)>.22?-y:0;c.mx=c.fx*v;c.mz=c.fz*v}else c.mx=c.mz=0}else if(x||y){c.go=null;[c.mx,c.mz]=Scene.way(x,y)}else c.mx=c.mz=0}if(Crew.role==='guest'){Crew.glide(dt);return}if(bots)bots.forEach(b=>b.think(dt));sim.step(dt)}
let fps=60,slow=0;
function frame(now){raf=0;if(document.hidden)return;const real=Math.min(.25,(now-last)/1000||0);last=now;const go=(state!=='pause'||!!Crew.role)&&!(shot&&shot.done),dt=Math.min(.05,real);if(go){acc+=dt;let n=0;while(acc>=1/60&&n++<4){step(1/60);acc-=1/60}if(acc>.1)acc=0}
  let point=null;if(state==='lesson'){UI.tick(sim);point=UI.teach(sim,on);if(point===null&&UI.washed){Save.d.lesson=1;Save.put();state='end';UI.tell('');UI.learned()}}else if(state==='play'){UI.tick(sim);Snd.fast=sim.left<30?1.28:1}
  if(busy()&&Snd.siz)Snd.siz.gain.value=Snd.on&&sim.st.some(s=>s.item&&s.item.hot)?.035:0;
  Scene.draw(sim,go?dt:0,{play:shot?shot.play:busy(),on,all:Crew.n>1,point:point||null});if(!shot||shot.play)UI.signs(sim,go?dt:0,busy(),on);if(state!=='title'&&go)Snd.tick();Crew.send(real);
  // a phone that falls behind gets a smaller picture, then simpler shadows
  if(go&&real<.2){fps+=(1/Math.max(real,.004)-fps)*.04;slow+=real;if(slow>1.4){slow=0;if(fps<46){if(G3.q>.6){G3.q=Math.max(.6,G3.q*.87);G3.size()}else if(G3.lite<2){G3.lite++;G3.size()}}else if(fps>57&&G3.q<1&&(frame.up=(frame.up||0)+1)>8){frame.up=0;G3.q=Math.min(1,G3.q*1.08);G3.size()}}}
  if(go||still-->0)raf=requestAnimationFrame(frame)}
function wakeUp(){if(still<2)still=2;if(!raf&&!document.hidden){last=performance.now();raf=requestAnimationFrame(frame)}}
document.addEventListener('visibilitychange',()=>{if(document.hidden){rest();Snd.quiet(true)}else{if(state!=='pause')Snd.quiet(false);wakeUp()}});addEventListener('pagehide',()=>Save.put());

// ------------------------------------------------ ?shot=seconds: a picture of a real kitchen at work, held still (covers and promo pictures). ui=0 hides the page, name=1 writes the name, fire=1, cam=x,y,z,pitch,yaw
let shot=null;if(Q.has('shot')){const n=(Q.get('cam')||'').split(',').map(Number);shot={s:+Q.get('shot')||30,play:Q.get('ui')!=='0',done:false,cam:n.length>3?{x:n[0],y:n[1],z:n[2],pitch:n[3],yaw:n[4]||0,...(n[5]?{fov:n[5]}:{})}:null}}
G3.q=1;G3.init(C0);Snd.on=Save.d.snd;Snd.mus=Save.d.mus;UI.init();Scene.init(new Sim({seed:1}));
if(shot){document.body.classList.add('shot');state='play';const mute=Snd.play;Snd.play=()=>{};sim=new Sim({mode:Q.get('mode')||'normal',seed:+Q.get('seed')||5,say:heard});bots=[new Helper(sim,0),new Helper(sim,1)];$('hud').hidden=!shot.play;for(let i=0;i<shot.s*60;i++){bots.forEach(b=>b.think(1/60));sim.step(1/60);Bits.step(1/60,()=>0);for(const g of Scene.gulls)g.t+=1/60;Scene.gulls=Scene.gulls.filter(g=>g.t<2.2)}if(Q.get('fire')){const s=sim.st.filter(s=>s.t==='N')[1];s.fire=1;s.item.burnt=true;s.item.on=[]}Scene.t=+Q.get('t')||shot.s;UI.pops=UI.pops.filter(p=>p.t<1).slice(-1);UI.pops.forEach(p=>p.t=.3);UI.tick(sim);if(Q.get('name'))document.body.insertAdjacentHTML('beforeend',`<div class="named">${LOGO()}</div>`);shot.done=true;fit();still=3;wakeUp();setTimeout(()=>{still=2;wakeUp()},700)}
else home();
