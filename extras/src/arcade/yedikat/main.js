/* Starts everything, beats sixty times a second, rests when nobody looks. */
'use strict';
let DEMO=true,READY=false,ACC=0,LASTT=0,RAF=0,SAVET=0,SLOWN=0;OPT.upjump=1;
const LANGK=LS.get('yedikat.lang');if(LANGK)TR=LANGK==='tr';document.title=t('Seven Deep','Yedi Kat');document.documentElement.lang=TR?'tr':'en';
try{Object.assign(OPT,JSON.parse(LS.get('yedikat.opt')||'{}'))}catch(e){}IN.auto=!!OPT.auto;IN.smart=!!OPT.smart;
const saveOpt=()=>LS.set('yedikat.opt',JSON.stringify(OPT));
const waitEl=document.getElementById('wait');function waiting_(p,s){waitEl.hidden=false;$('u',waitEl).style.transform='scaleX('+p+')';$('b',waitEl).textContent=s||''}const waitOff=()=>waitEl.hidden=true;
const breathe=()=>new Promise(r=>setTimeout(r,0));
function resize(){readSafe();zoomNow(cv,innerWidth,innerHeight,Math.min(3,devicePixelRatio||1));if(G)camStep(true);layHud();if(P.k&&P.k!=='text'&&P.k!=='wtext'&&P.k!=='look'&&P.k!=='world'&&!page.hidden)redo();if(READY&&G)draw(DEMO?{nohero:1,clean:1}:undefined)}
let rsT=0;addEventListener('resize',()=>{clearTimeout(rsT);rsT=setTimeout(resize,60)});
async function generate(o,label){const g=genWorld(o);let r,tm=performance.now();for(;;){r=g.next();if(r.done)return r.value;if(performance.now()-tm>40){if(label)waiting_(r.value[0],label);await breathe();tm=performance.now()}}}
async function boot(){waiting_(.05);await breathe();try{await document.fonts.load('15px YediKat')}catch(e){}makeMats();waiting_(.3);await breathe();makeObjs();makeSky();lightInit();mapInit();waiting_(.5);await breathe();if(!initGL(cv)){waitEl.innerHTML='<b>'+t('This phone cannot draw the game (no WebGL).','Bu telefon oyunu çizemiyor (WebGL yok).')+'</b>';return}
  cv.addEventListener('webglcontextlost',e=>{e.preventDefault();GLX.lost=true});cv.addEventListener('webglcontextrestored',()=>{GLX.lost=false;LT.tw=0;initGL(cv);GLX.all=1});buildHud();hud.hidden=true;await demo();READY=true;waitOff();show('title');loop()}
/** The land behind the first page: a small world of its own, by day. */
async function demo(){const w=await generate({size:0,seed:'yedi kat '+(new Date().getDate()%5)});w.id='demo';w.diff=1;w.demo=1;w.time=9000;w.nospawn=1;DEMO=true;SND.title=true;const h=newHero('',{skin:'#d8a880',hair:'#2a1a18',hs:1,shirt:'#b8433c',pants:'#4a3a34'},'normal');w.flags.met=1;CHUNK.forEach(C=>GLX.gl.deleteBuffer(C.b));CHUNK.clear();enter(w,h);w.nospawn=1;h.god=1;let x=w.spawn[0]+60;CAM.at=[x*S,(w.surf[x]-9)*S];CAM.demo=x;resize();camStep(true);warmUp()}
const warmUp=()=>{GLX.all=1;GLX.lt=undefined;draw(DEMO?{nohero:1,clean:1}:undefined);GLX.all=0};
function demoStep(){VT++;CAM.demo+=.012;if(CAM.demo>G.w-80)CAM.demo=80;const x=Math.floor(CAM.demo),y=(G.surf[x]+G.surf[Math.min(G.w-1,x+12)]+G.surf[Math.max(0,x-12)])/3-7;CAM.at[0]=CAM.demo*S;CAM.at[1]+=(y*S-CAM.at[1])*.006;G.time=6000+(G.time+2-6000)%22000;TK++;for(let i=SP_.length;i--;){const p=SP_[i];p.x+=p.vx;p.y+=p.vy;if(--p.t<=0)SP_.splice(i,1)}ambient()}
async function makeWorld(o){page.hidden=true;page.innerHTML='';const lb=t('The land is taking shape','Yeryüzü biçimleniyor');waiting_(0,lb);await breathe();const w=await generate({size:o.size,seed:(o.seed||'').trim()||Math.random().toString(36).slice(2,9)},lb);w.id='w'+Date.now().toString(36);w.name=(o.name||'').trim()||t('World','Dünya');w.diff=o.diff;w.made=Date.now();freshStrip(w).strip.fill(1);P.nw=null;P.world=w.id;await play(w)}
async function startGame(){page.hidden=true;page.innerHTML='';waiting_(.3,t('Waking the world','Dünya uyanıyor'));await breathe();try{const w=await readWorld(P.world);await play(w)}catch(e){console.warn(e);waitOff();show('who');note(t('This world could not be opened. It was kept aside.','Bu dünya açılamadı. Bir kenarda saklandı.'))}}
async function play(w){const L=heroList(),q=L.find(h=>h.id===P.hero)||L[0];if(!q){waitOff();return show('who')}const h=readyHero(Object.assign(newHero(q.name,q.look,q.mode),q));DEMO=false;SND.title=false;SND.mood=null;CAM.at=null;CHUNK.forEach(C=>GLX.gl.deleteBuffer(C.b));CHUNK.clear();MV.c=null;SP_.length=TXT.length=0;w.demo=0;enter(w,h);P.k=null;P.d=null;page.hidden=true;page.innerHTML='';hud.hidden=false;for(const k in HUDK)delete HUDK[k];TOUCH.clear();resize();camStep(true);warmUp();waitOff();SAVET=0;if(w.older)note(t('The newest copy was broken; the one before it is open.','Son kayıt bozuktu, bir öncekiyle açıldı.'));saveSoon()}
async function leaveGame(){waiting_(.6,t('Keeping everything','Her şey saklanıyor'));await breathe();G.chestDirty=0;try{await saveAll(true)}catch(e){}P.hero=H.id;P.world=G.id;page.hidden=true;await demo();waitOff();show('title')}
let saveTm=0;const saveSoon=()=>{clearTimeout(saveTm);saveTm=setTimeout(()=>{if(!DEMO)saveAll().catch(()=>{})},700)};
/* ---- the beat ---- */
const FT=[];function loop(){cancelAnimationFrame(RAF);LASTT=performance.now();ACC=0;const f=n=>{RAF=requestAnimationFrame(f);if(GLX.lost)return;const dt=Math.min(100,n-LASTT);LASTT=n;const held_=typeof Guide!=='undefined'&&Guide.busy&&UIQ.hold;const run=page.hidden||P.k==='dead'&&!DEMO,open=!run&&!DEMO;if(open&&!UIQ.once){ACC=0;return}ACC+=dt;let c=0;const t0=performance.now();while(ACC>=16.4&&c<4){ACC-=16.667;c++;if(DEMO)demoStep();else if(!held_){gather();beat();camStep();fxStep()}else{gather();fxStep()}if(DEMO)camStep()}if(ACC>50)ACC=0;if(!c)return;UIQ.once=0;draw(DEMO?{nohero:1,clean:1}:undefined);if(!DEMO){if(page.hidden)hudStep();if(!held_&&(SAVET+=c)>3600&&!bossAlive()){SAVET=0;saveSoon()}}
  const d=performance.now()-t0;FT.push(d);if(FT.length>120)FT.shift();
  // a phone that cannot keep up gets the lighter picture by itself, once
  if(!DEMO&&!OPT.lite&&!OPT.kept){SLOWN=dt>30?SLOWN+1:Math.max(0,SLOWN-.4);if(SLOWN>220){OPT.lite=1;OPT.kept=1;saveOpt();resize()}}};RAF=requestAnimationFrame(f)}
const rest=()=>{cancelAnimationFrame(RAF);RAF=0;sndPause(true);if(READY&&!DEMO&&G&&H){TOUCH.clear();clearTimeout(saveTm);saveAll(true).catch(()=>{});if(page.hidden&&!H.dead)show('pause')}};
const wakeUp=()=>{if(!READY||RAF)return;sndPause(false);loop();UIQ.once=1};
document.addEventListener('visibilitychange',()=>document.hidden?rest():wakeUp());addEventListener('pagehide',rest);addEventListener('pageshow',wakeUp);
history.pushState&&(()=>{try{history.replaceState({y:0},'');history.pushState({y:1},'');addEventListener('popstate',()=>{if(goBack())history.pushState({y:1},'');else history.back()})}catch(e){}})();
boot();
