'use strict';
/* The first page, the night you ran, the frame clock and the two endings. */
const Main=(()=>{
const M={mode:'title',paused:false};
const topEl=$('top'),pad=$('pad'),bossEl=$('boss');
let hudKey='',hudT=0,last=performance.now(),titleT=0,slowT=0,frames=0;

// ---------------------------------------------------------------- the strip along the top
function hud(){const run=M.mode==='run'&&Run.R,show=M.mode==='camp'||run;topEl.hidden=!show;pad.hidden=!show||!!busy;
  if(!show){bossEl.hidden=true;hudKey='';return}
  const R=Run.R,b=run&&R.room&&R.room.boss;bossEl.hidden=!b||b.dead||!!busy;
  if(!bossEl.hidden){const k=b.boss+b.i;if(bossEl.dataset.k!==k){bossEl.dataset.k=k;bossEl.innerHTML=`${T(DB.land[b.i][b.boss])}<i><s></s></i>`}bossEl.querySelector('s').style.width=clamp(b.hp/b.max*100,0,100)+'%'}
  let h;
  if(run){const loot=Object.entries(R.loot).filter(([,n])=>n>0);
    h=`<div id="hp" class="p">${Array.from({length:R.max},(_,i)=>img('i_kalp',i<R.hp?'':'class="off"')).join('')}${img('pellet').repeat(R.wool)}<div id="ink"><i style="width:${R.ink|0}%"></i></div></div><div id="res" class="p"><span>${T(DB.land[R.k].n)} ${R.n+1}/${R.total}</span>${loot.map(([k,n])=>`<span>${img('i_'+k)}${n}</span>`).join('')}</div>`}
  else{const res=Object.entries(S.res).filter(([k,n])=>n>0||k==='odun'||k==='yemis');
    h=`<div id="res" class="p">${res.map(([k,n])=>`<span>${img('i_'+k)}${n}</span>`).join('')}<span class="z">${img('b_hun')}${Camp.servings()}</span></div>`}
  h+=`<button id="gear" class="p">${img('@pause')}</button>`;
  if(!run)h+=`<div id="goal" class="p"><small>${img('@book','style="width:15px;height:15px;display:inline-block;vertical-align:middle"')} ${t('Day','Gün')} ${S.day} · ${S.tod<.6?t('day','gündüz'):S.tod<.76?t('dusk','akşam'):t('night','gece')}</small>${Camp.goal()}</div>`;
  if(h!==hudKey){hudKey=h;topEl.innerHTML=h;$('gear').onclick=()=>{SND.init();SND.play('tap');pause()};const g=$('goal');if(g)g.onclick=()=>{if(busy)return;SND.init();SND.play('page');Tale.sheetTale()}}}

// ---------------------------------------------------------------- stopping
function pause(){if(busy||M.mode==='title')return;M.paused=true;const run=M.mode==='run';
  const draw=()=>panel(card(t('Paused','Duraklatıldı'),`<p class="dim">${run?t('Leaving now gives up what you carry.','Şimdi dönersen topladıkların burada kalır.'):''}</p>`,
    `<button class="btn go" data-k="c">${t('Continue','Devam')}</button><button class="btn" data-k="s">${opt.sound?t('Sound: on','Ses: açık'):t('Sound: off','Ses: kapalı')}</button>${run?`<button class="btn" data-k="h">${t('Back to camp','Obaya dön')}</button>`:`<button class="btn" data-k="a">${t('The tale','Masal')}</button><button class="btn" data-k="d">${t('Notebook','Defter')}</button><button class="btn" data-k="t">${t('First page','İlk sayfa')}</button>`}`),
    {c:resume,d:()=>More.book('ach',draw),a:()=>{resume();Tale.sheetTale()},s:()=>{opt.sound=opt.sound?0:1;saveOpt();SND.set(!!opt.sound);draw()},h:()=>{resume();leaveRun()},t:()=>{M.paused=false;shut();save();title()}},{close:resume});draw()}
function resume(){M.paused=false;shut()}
function leaveRun(){if(Run.R&&Run.R.kind==='tut'){title();return}Run.abort();M.mode='camp';Camp.enter();save();SND.music('camp')}

// ---------------------------------------------------------------- the first page
function title(){M.mode='title';M.paused=false;const sv=loadSave();S=sv||fresh();topEl.hidden=pad.hidden=bossEl.hidden=true;$('say').textContent='';
  G.page(1,ART.camp.list());for(const k in ICONS)delete ICONS[k];G.ground(ART.camp.ground());SND.music('title');
  const menu=()=>panel(`<div class="card" style="margin-top:auto"><h1>${t('BLACK RAM','KARA KOÇ')}</h1><p>${t('A paper flock, and one bell without a tongue.','Kâğıttan bir sürü, dilsiz bir çan.')}</p><div class="row">${sv&&sv.flags.intro?`<button class="btn go" data-k="c">${t('Continue','Devam')}<small>${t('day','gün')} ${sv.day} · ${sv.fol.length} ${t('souls','can')}</small></button><button class="btn" data-k="n">${t('New game','Yeni oyun')}</button>`:`<button class="btn go" data-k="n">${t('Begin','Başla')}</button>`}<button class="btn" data-k="s">${opt.sound?t('Sound: on','Ses: açık'):t('Sound: off','Ses: kapalı')}</button></div></div>`,
    {c:()=>{shut();SND.set(!!opt.sound);M.mode='camp';Camp.enter();SND.music('camp')},
     n:async()=>{if(sv&&sv.flags.intro){shut();const y=await ask(t('Start over?','Baştan mı?'),`<p>${t('The old camp will be lost.','Eski oba silinecek.')}</p>`,[{k:1,n:t('Start over','Baştan başla'),go:1},{k:0,n:t('Cancel','Vazgeç')}]);if(!y){menu();return}}else shut();begin()},
     s:()=>{opt.sound=opt.sound?0:1;saveOpt();SND.set(!!opt.sound);menu()}},{close:null,cls:'low'});
  menu()}
async function begin(){S=fresh();SND.set(!!opt.sound);M.mode='story';panel('<div></div>',{}, {cls:'full',close:null});await talk(DB.intro);await talk(DB.gate);Run.tutorial()}

async function ending(){const k=S.lean>-15,f=S.lean<15;const v=await ask(T(DB.end.ask),'',[{k:'k',n:T(DB.end.k.b),d:k?'':T(DB.end.no),off:!k},{k:'f',n:T(DB.end.f.b),d:f?'':T(DB.end.f.bad||DB.end.bad),off:!f},{k:'',n:t('Not yet','Daha değil')}]);
  if(!v)return;const e=DB.end[v];SND.play('bigbell');await talk(e.t.map(l=>[null,l]));S.ended=v==='k'?1:2;save();
  await ask(T(e.n),`<p>${t('Day','Gün')} ${S.day} · ${S.fol.length} ${t('souls','can')}</p>`,[{k:1,n:t('Stay in the camp','Obada kal'),go:1}])}

// ---------------------------------------------------------------- the back button of the app: true when there was something to step out of
window.back=()=>{if(busy){if(closer){closer();return true}return M.mode!=='title'}if(M.mode==='title')return false;pause();return true};
document.addEventListener('visibilitychange',()=>{if(document.hidden){SND.hush(true);save();if(!busy&&M.mode!=='title')pause()}else SND.hush(false)});
addEventListener('pagehide',save);setInterval(save,20000);

// ---------------------------------------------------------------- the clock
function titleDraw(dt){titleT+=dt;const c=G.cam,e=G.env;frame(c,1.05);c.x=Math.sin(titleT*.08)*2.5;c.z=-3.5;c.y=1.2;c.yaw=0;c.sh=0;
  e.amb=[.62,.5,.82];e.sky0=[.36,.14,.42];e.sky1=[.09,.03,.14];e.fog=[.18,.08,.26];e.night=.8;e.shade=.34;e.sx=.4;e.sz=.3;
  G.begin();e.lights.push({x:-3.8,z:1.4,r:4,c:[1,.6,.25],i:1},{x:0,z:-1,r:5,c:[.9,.3,.4],i:.8});
  for(let i=0;i<10;i++){G.plate(-22+i*4.5,0,-11,0,-.16,{ns:1});G.part('hill'+(1+i%3),mat(0,0,0,1.7))}
  for(let i=0;i<16;i++){const x=(i%2?1:-1)*(5+(i*1.7)%6);G.plate(x,0,-8+i*.8,0,-.16);G.part('tree'+(1+i%3),mat(0,0,Math.sin(titleT*.8+i)*.012,.9))}
  G.plate(0,0,-6,0,-.14);G.part('gatedark',mat(0,0,0,1));G.plate(0,0,-5.9,0,-.14);G.part('gate',mat(0,0,0,1));
  G.plate(-3.8,0,1.4,0,-.16);G.part('pot',mat(0,0,0,.85));for(let i=0;i<3;i++)G.part('flame',mat(-.3+i*.3,.02,0,.55,.55+Math.sin(titleT*11+i*2)*.12),{gl:1.3,ns:1});
  RIG.ram({x:0,z:-1.5,t:titleT,mv:0,s:1.5,cloak:S.cloak,lean:S.lean/100,blink:titleT%3.3<.12});
  G.end()}
function loop(now){requestAnimationFrame(loop);const real=(now-last)/1000,dt=Math.min(.05,Math.max(0,real));last=now;if(document.hidden)return;
  if(sayT>0){sayT-=dt;$('say').style.opacity=clamp(sayT*2.5,0,1);if(sayT<=0)$('say').textContent=''}
  const still=M.paused||busy;
  if(!still){if(M.mode==='camp')Camp.update(dt);else if(M.mode==='run'&&Run.R&&Run.R.room)Run.update(dt)}
  if(still&&(frames++&1))return;
  G.size();
  if(M.mode==='camp')Camp.draw();else if(M.mode==='run'&&Run.R&&Run.R.room)Run.draw();else titleDraw(dt);
  if((hudT-=dt)<=0||hudDirty){hudT=.25;hudDirty=false;hud()}else{pad.hidden=!(M.mode==='camp'||M.mode==='run')||!!busy;if(M.mode==='run'&&Run.R&&Run.R.room&&Run.R.room.boss)hud()}
  if(!still&&real<.5){slowT+=real;if(++frames>=90){const f=frames/slowT;if(f<34&&G.quality>.6){G.quality=G.quality*.85}frames=0;slowT=0}}}

function boot(){if(!G.init($('c'))){document.body.innerHTML='<p style="padding:30px;text-align:center">WebGL</p>';return}
  G.page(0,ART.common());G.onRestore=()=>{G.page(0,ART.common());if(M.mode==='run')Run.repage();else{G.page(1,ART.camp.list());G.ground(ART.camp.ground())}};
  Skin.init();SND.set(!!opt.sound);title();requestAnimationFrame(loop)}
Object.assign(M,{title,ending,pause,boot,hud});return M
})();
Main.boot();
