'use strict';
/* The first page, the night you ran, the frame clock and the two endings. */
const Main=(()=>{
const M={mode:'title',paused:false};
const topEl=$('top'),pad=$('pad'),bossEl=$('boss');
let hudKey='',hudT=0,last=performance.now(),titleT=0,slowT=0,frames=0;

// ---------------------------------------------------------------- the strip along the top
function hud(){const run=M.mode==='run'&&Run.R,pl=M.mode==='place',show=M.mode==='camp'||run||pl;topEl.hidden=!show;pad.hidden=!show||!!busy;
  if(!show){bossEl.hidden=true;hudKey='';return}
  const R=Run.R,b=run&&R.room&&R.room.boss;bossEl.hidden=!b||b.dead||!!busy;
  if(!bossEl.hidden){const k=b.boss+b.i;if(bossEl.dataset.k!==k){bossEl.dataset.k=k;bossEl.innerHTML=`${Run.bossName(b)}<i><s></s></i>`}bossEl.querySelector('s').style.width=clamp(b.hp/b.max*100,0,100)+'%'}
  let h;
  if(run){const loot=Object.entries(R.loot).filter(([,n])=>n>0);
    h=`<div id="hp" class="p">${Array.from({length:R.max},(_,i)=>img('i_kalp',i<R.hp?'':'class="off"')).join('')}${img('pellet').repeat(R.wool)}<div id="ink"><i style="width:${R.ink|0}%"></i></div></div>${R.kind==='final'&&!loot.length?'':`<div id="res" class="p">${R.kind==='final'?'':`<span>${T(DB.land[R.k].n)} ${R.kind==='endless'?R.depth:R.n+1+'/'+R.total}</span>`}${loot.map(([k,n])=>`<span>${img('i_'+k)}${n}</span>`).join('')}</div>`}`}
  else{const res=Object.entries(S.res).filter(([k,n])=>n>0||k==='odun'||k==='yemis');
    h=`<div id="res" class="p">${res.map(([k,n])=>`<span>${img('i_'+k)}${n}</span>`).join('')}<span class="z">${img('b_hun')}${Camp.servings()}</span></div>`}
  h=`<div id="tl">${h}</div><button id="gear" class="p">${img('@pause')}</button>`;
  if(run&&R.kind!=='tut'&&R.kind!=='final')h+=`<button id="mapb" class="p">${img('@map')}</button>`;
  if(pl)h+=`<div class="p" id="goal"><b>${T(Places.D[Places.cur]?Places.D[Places.cur].n:'')}</b></div>`;
  if(!run&&!pl)h+=`<div id="goal" class="p"><small>${img('@book','style="width:15px;height:15px;display:inline-block;vertical-align:middle"')} ${t('Day','Gün')} ${S.day} · ${S.tod<.6?t('day','gündüz'):S.tod<.76?t('dusk','akşam'):t('night','gece')}</small>${Camp.goal()}</div>`;
  if(h!==hudKey){hudKey=h;topEl.innerHTML=h;$('gear').onclick=()=>{SND.init();SND.play('tap');pause()};const mb=$('mapb');if(mb)mb.onclick=()=>{if(busy)return;SND.init();SND.play('page');Trail.mapSheet()};const g=$('goal');if(g&&!pl)g.onclick=()=>{if(busy)return;SND.init();SND.play('page');Tale.sheetTale()}}}

// ---------------------------------------------------------------- stopping
function pause(){if(busy||M.mode==='title')return;M.paused=true;const run=M.mode==='run';
  const draw=()=>panel(card(t('Paused','Duraklatıldı'),`<p class="dim">${run?t('Leaving now gives up what you carry.','Şimdi dönersen topladıkların burada kalır.'):''}</p>`,
    `<button class="btn go" data-k="c">${t('Continue','Devam')}</button><button class="btn" data-k="s">${t('Settings','Ayarlar')}</button>${run||M.mode==='place'?`<button class="btn" data-k="h">${t('Back to camp','Obaya dön')}</button>`:`<button class="btn" data-k="a">${t('The tale','Masal')}</button><button class="btn" data-k="d">${t('Notebook','Defter')}</button><button class="btn" data-k="t">${t('First page','İlk sayfa')}</button>`}`),
    {c:resume,d:()=>More.book('ach',draw),a:()=>{resume();Tale.sheetTale()},s:()=>Options.sheet(draw),h:()=>{resume();if(M.mode==='place')Places.leave();else leaveRun()},t:()=>{M.paused=false;shut();save();title()}},{close:resume});draw()}
function resume(){M.paused=false;shut()}
function leaveRun(){if(Run.R&&Run.R.kind==='tut'){title();return}Run.abort();M.mode='camp';Camp.enter();save();SND.music('camp')}

// ---------------------------------------------------------------- the first page
function title(){held.length=0;owner=null;M.mode='title';M.paused=false;const sv=loadSave();S=sv||fresh();topEl.hidden=pad.hidden=bossEl.hidden=true;$('say').textContent='';
  G.page(1,ART.camp.list());for(const k in ICONS)delete ICONS[k];G.ground(ART.camp.ground());SND.music('title');
  const menu=()=>panel(`<div class="card" style="margin-top:auto"><h1>${t('BLACK RAM','KARA KOÇ')}</h1><p>${t('A paper flock, and one bell without a tongue.','Kâğıttan bir sürü, dilsiz bir çan.')}</p><div class="row">${sv&&sv.flags.intro?`<button class="btn go" data-k="c">${t('Continue','Devam')}<small>${t('day','gün')} ${sv.day} · ${sv.fol.length} ${t('souls','can')}</small></button><button class="btn" data-k="n">${t('New game','Yeni oyun')}</button>`:`<button class="btn go" data-k="n">${t('Begin','Başla')}</button>`}<button class="btn" data-k="s">${t('Settings','Ayarlar')}</button></div></div>`,
    {c:()=>{shut();SND.set(!!opt.sound);M.mode='camp';Camp.enter();SND.music('camp')},
     n:async()=>{if(sv&&sv.flags.intro){shut();const y=await ask(t('Start over?','Baştan mı?'),`<p>${t('The old camp will be lost.','Eski oba silinecek.')}</p>`,[{k:1,n:t('Start over','Baştan başla'),go:1},{k:0,n:t('Cancel','Vazgeç')}]);if(!y){menu();return}}else shut();begin()},
     s:()=>Options.sheet(menu)},{close:null,cls:'low'});
  menu()}
async function begin(){S=fresh();SND.set(!!opt.sound);M.mode='story';panel('<div></div>',{}, {cls:'full',close:null});await talk(DB.intro);await talk(DB.gate);Run.tutorial()}

async function ending(){const k=S.lean>-15,f=S.lean<15;const v=await ask(T(DB.end.ask),'',[{k:'k',ic:'pBell',n:T(DB.end.k.b),d:k?'':T(DB.end.no),off:!k,go:1},{k:'f',ic:'mark',n:T(DB.end.f.b),d:f?'':T(DB.end.f.bad||DB.end.bad),off:!f},{k:'',n:t('Not yet','Daha değil')}]);
  if(!v)return;SND.play('bigbell');
  await talk(v==='k'?[[['The bell','Çan'],['You would break me. After everything I said for you.','Beni kıracaksın demek. Senin yerine söylediğim onca sözden sonra.']],[['The bell','Çan'],['Then you had better hear what I sound like.','O zaman sesimi bir duy bakalım.']]]:[[['Nine','Dokuz'],['Put the rope down, child.','Bırak o ipi çocuğum.']],[['Nine','Dokuz'],['I went left once. This time I am standing in the way.','Bir kere sola sapmıştım. Bu sefer yolun ortasındayım.']]]);
  Run.final(v==='k'?4:5)}
/** After the last fight: the ending, drawn. */
let fin=null;
async function finale(v){const e=DB.end[v];fin={v,t:0,i:0};M.mode='end';G.page(1,ART.camp.list());for(const q in ICONS)delete ICONS[q];G.ground(ART.camp.ground());hudDirty=true;SND.music(v==='k'?'camp':'title');
  for(let i=0;i<e.t.length;i++){fin.i=i;fin.t=0;await talk([[null,e.t[i]]])}
  const first=!S.ended;S.ended=v==='k'?1:2;const x=Trail.X();x.ends=x.ends||{};x.ends[v]=1;if(first)S.pts+=2;save();
  await ask(T(e.n),`<p>${t('Day','Gün')} ${S.day} · ${S.fol.length} ${t('souls','can')} · ${S.runs} ${t('nights out','akın')}</p><p class="dim">${v==='k'?t('The slope behind the mountain is open.','Dağın ardındaki yokuş açık.'):t('Something still climbs behind the mountain.','Dağın ardında hâlâ bir şey tırmanıyor.')}</p>`,[{k:1,n:t('Stay in the camp','Obada kal'),go:1}],{cls:'low'});
  fin=null;M.mode='camp';Camp.enter();SND.music('camp')}
function finDraw(dt){const f=fin,c=G.cam,e=G.env,k=f.v==='k',i=f.i;f.t+=dt;frame(c,k?.86:.92);c.x=Math.sin(f.t*.1)*.8;c.z=(k?-1.2:-2.6)+(innerHeight<520?1.7:0);c.y=.6;c.yaw=0;c.sh=0;
  if(k){e.amb=[1.2,1,.86];e.sky0=[1,.62,.42];e.sky1=[.5,.25,.4];e.fog=[.5,.32,.4];e.night=.25;e.rim=[1,.8,.5]}else{e.amb=[.46,.36,.6];e.sky0=[.4,.07,.14];e.sky1=[.06,.01,.06];e.fog=[.2,.05,.12];e.night=.9;e.rim=[1,.3,.25]}
  e.rk=.6;e.bounce=[.5,.45,.5];e.shade=.38;e.sx=k?-.6:.3;e.sz=.34;const T0=f.t;G.begin();
  for(const[n,x,z,s,tn]of Camp.scenery()){if(Math.abs(x)>13||Math.abs(x)<2.4&&z>-7&&z<4)continue;G.plate(x,0,z,0,-.16,{ns:n==='grass'||n==='flower'||n[0]==='h'});G.part(n,mat(0,0,0,s),tn?{t:tn}:undefined)}
  G.plate(0,0,-8.8,0,-.14);G.part('gatedark',mat(0,0,0,1));G.plate(0,0,-8.7,0,-.14);G.part('gate',mat(0,0,0,1));RIG.tor({x:2.7,z:-7.4,t:T0,yaw:3.14});
  const F=S.fol.length?S.fol:[],blob=(x,z)=>G.lay('blob',x,z,{sx:.8,sz:.4,t:[.08,0,.12],a:.4,gl:1});
  if(k){if(i===0){for(let q=0;q<5;q++)G.lay('splat',Math.cos(q*2)*1.1,-2+Math.sin(q*2)*.6,{r:q,sx:.5,sz:.35,t:[.75,.5,.15],a:.8});G.plate(0,0,-2.2,.0,-.5);G.part('pBell',mat(0,.2,1.2,3.2));e.lights.push({x:0,z:-1.6,r:5,c:[1,.75,.35],i:.8});G.glow(0,.8,-1.8,3,[1,.7,.3],.5)}
    else{for(let q=-2;q<=2;q++)G.lay('rug',q*1.5,-.6,{sx:.8});G.plate(-3.8,0,.4,0,-.16);G.part('pot',mat(0,0,0,.95));for(let q=0;q<3;q++)G.part('flame',mat(-.3+q*.3,.02,0,.55,.55+Math.sin(T0*11+q*2)*.12),{gl:1.3,ns:1});e.lights.push({x:-3.8,z:.5,r:4,c:[1,.6,.25],i:.7});G.plate(0,0,-.5,0,-.16);G.part('flowerbed',mat(0,.0,0,.8))}
    F.forEach((o,q)=>{const a=q/F.length*6.283+(i===2?T0*.25:0),r=3.1+(q%2)*.8,x=Math.cos(a)*r*1.15,z=-1.2+Math.sin(a)*r*.75;blob(x,z);RIG.fol(o,{x,z,t:T0,mv:0,pose:i===2?'dance':q%3?'cheer':'eat',yaw:x>0?3.34:-.2})});
    if(Tale.X().ch>=2){blob(4.6,.6);RIG.ram({x:4.6,z:.6,t:T0*.5,mv:0,s:.8,cloak:'kemik',lean:0,yaw:3.3,w:'degnek',blink:T0%5<.5})}
    blob(0,.9);RIG.ram({x:0,z:.9,t:T0,mv:0,yaw:-.3,cloak:S.cloak,lean:S.lean/100,blink:T0%3.3<.1,up:i===2})}
  else{G.plate(0,0,-3.4,0,-.14);G.part('bellpost',mat(0,0,0,1.25));for(let q=0;q<4;q++){const w=(T0*.3+q/4)%1;G.lay('ring',0,-2.4,{sx:1+w*9,sz:.7+w*6.4,t:[1,.25,.2],a:(1-w)*.7,gl:1.3})}e.lights.push({x:0,z:-2.4,r:7,c:[1,.25,.2],i:.8+.2*Math.sin(T0*2)});G.glow(0,2.2,-3.1,3.4,[1,.25,.15],.5);
    if(i<2)F.forEach((o,q)=>{const w=q%7,l=q/7|0,x=(w-3)*1.25,z=.8+l*1.15;blob(x,z);RIG.fol(o,{x,z,t:i?T0:T0+q*.02-(o.id||0)*1.7,mv:0,pose:'pray',yaw:0,eyes:'eShut'})});
    else{blob(0,1.4);RIG.ram({x:0,z:1.4,t:T0*.8,mv:0,s:.55,cloak:'kara',lean:0,yaw:0,blink:T0%4<.2});e.lights.push({x:0,z:1.6,r:2.6,c:[.9,.85,1],i:.9})}
    if(i<2){blob(0,-1.6);RIG.ram({x:0,z:-1.6,t:T0,mv:0,s:1.15,yaw:-.3,cloak:S.cloak,lean:-1})}}
  for(let q=0;q<26;q++){const a=q*1.7,x=((a*3.1+T0*(k?.5:.2))%18)-9,y=k?5-((q*.77+T0*.5)%5):(q*.61+T0*.7)%5;G.plate(x,y,-5+(q*2.3)%9,0,-.1,{ns:1,nf:1,full:1});k?G.part('petal',mat(0,0,T0*1.5+a,1),{t:[[1,.45,.4],[1,.85,.6],[1,1,1]][q%3],a:.95,ns:1}):G.part('blob',mat(0,0,0,.2),{add:1,t:[1,.3,.15],a:.8,ns:1})}
  G.end()}

// ---------------------------------------------------------------- the back button of the app: true when there was something to step out of
window.back=()=>{if(M.mode==='camp'&&!busy&&Camp.placing()){In.hit[1]=1;return true}if(busy){if(closer){closer();return true}return M.mode!=='title'}if(M.mode==='end')return true;if(M.mode==='title')return false;pause();return true};
document.addEventListener('visibilitychange',()=>{if(document.hidden){SND.hush(true);save();if(!busy&&M.mode!=='title')pause()}else SND.hush(false)});
addEventListener('pagehide',save);setInterval(save,20000);

// ---------------------------------------------------------------- the clock
function titleDraw(dt){titleT+=dt;const c=G.cam,e=G.env,T0=titleT,wide=innerWidth>innerHeight;frame(c,wide?.86:.8);c.x=Math.sin(T0*.08)*.9;c.z=wide?-1.7:-1.1;c.y=1;c.yaw=0;c.sh=0;
  e.amb=[.52,.44,.8];e.sky0=[.5,.16,.36];e.sky1=[.07,.03,.16];e.fog=[.2,.08,.26];e.night=.85;e.shade=.36;e.sx=.4;e.sz=.3;e.rim=[1,.5,.35];e.rk=.8;e.bounce=[.5,.4,.7];
  G.begin();const F=1+Math.sin(T0*9)*.04;e.lights.push({x:0,z:-4.6,r:6,c:[1,.24,.22],i:.95},{x:0,z:.6,r:3.4,c:[1,.75,.55],i:.55});G.glow(0,2,-5.6,3.6,[1,.22,.2],.6);
  for(const[n,x,z,s,tn]of Camp.scenery()){if(Math.abs(x)>12.5||z>6||z<-7.2&&Math.abs(x)<4)continue;if(Math.abs(x)<2.2&&z>-6)continue;G.plate(x,0,z,0,-.16,{ns:n==='grass'||n==='flower'||n==='fern'||n[0]==='h'});G.part(n,mat(0,0,n[0]==='t'?Math.sin(T0*.8+x)*.012:0,s),tn?{t:tn}:undefined)}
  G.plate(0,0,-6,0,-.14);G.part('gatedark',mat(0,0,0,1.15));G.plate(0,0,-5.9,0,-.14);G.part('gate',mat(0,0,0,1.15));
  const cast=[['fox',3,'cicek',2],['bear',4,'takke',3],['frog',8,'',1],['owl',10,'mum',5],['hog',1,'hasir',7],['sheep',0,'mantar',6],['wolf',9,'maske',8],['duck',14,'bere',4]];
  cast.forEach((q,i)=>{const sd=i%2?1:-1,l=i>>1,x=sd*(2.1+l*.95),z=-1.7-l*.95+(i%2)*.1;G.lay('blob',x,z,{sx:.8,sz:.4,t:[.05,0,.08],a:.45,gl:1});RIG.fol({id:i,n:i,sp:q[0],coat:q[1],rank:0,tr:[],lk:{h:q[2],r:q[3],m:''}},{x,z,t:T0,mv:0,pose:i<4?'pray':'',yaw:sd>0?3.34:-.2,s:1.05,blink:(T0+i)%4<.12})});
  for(let i=0;i<10;i++){const sd=i%2?1:-1,x=sd*(1.35+(i>>1)*.12),z=-4.6+(i>>1)*1.15;G.plate(x,0,z,0,-.16);G.part('candles',mat(0,0,0,.6));G.glow(x,.35,z+.05,.6*F,[1,.6,.25],.5);if(i%4<2)e.lights.push({x,z,r:1.8*F,c:[1,.62,.28],i:.6})}
  G.lay('blob',0,-.9,{sx:1.5,sz:.7,t:[.05,0,.08],a:.5,gl:1});RIG.ram({x:0,z:-.9,t:T0,mv:0,yaw:-.25,s:1.5,cloak:S.cloak,lean:S.lean/100,blink:T0%3.3<.12});
  if(!G.lite)for(let i=0;i<26;i++){const a=i*1.7,y=(i*.61+T0*.5*(1+i%3*.3))%5;G.plate(c.x+((a*3.1+T0*.2)%15)-7.5,y,-5+(i*2.3)%8,0,-.1,{ns:1,nf:1,full:1});G.part('blob',mat(0,0,0,.18),{add:1,t:[1,.42,.2],a:.7*(1-y/5),ns:1})}
  G.end()}
let rest=0;addEventListener('resize',()=>rest=0);document.addEventListener('visibilitychange',()=>rest=0);
function loop(now){requestAnimationFrame(loop);topEl.classList.toggle('q',!!busy&&veil.className.includes('side'));const real=(now-last)/1000,dt=Math.min(.05,Math.max(0,real));last=now;if(document.hidden)return;Options.pad();
  if(sayT>0){sayT-=dt;$('say').style.opacity=clamp(sayT*2.5,0,1);if(sayT<=0)$('say').textContent=''}
  const still=M.paused||busy;
  if(!still){if(M.mode==='camp')Camp.update(dt);else if(M.mode==='run'&&Run.R&&Run.R.room)Run.update(dt);else if(M.mode==='place')Places.update(dt)}
  if(still&&(frames++&1))return;
  // a paused picture stands still: nothing is drawn again until something changes
  if(M.paused&&!Guide.busy){if(++rest>4)return}else rest=0;
  G.size();
  if(M.mode==='camp')Camp.draw();else if(M.mode==='run'&&Run.R&&Run.R.room)Run.draw();else if(M.mode==='place')Places.draw();else if(M.mode==='end'&&fin)finDraw(dt);else titleDraw(dt);
  if((hudT-=dt)<=0||hudDirty){hudT=.25;hudDirty=false;hud()}else{pad.hidden=!(M.mode==='camp'||M.mode==='run'||M.mode==='place')||!!busy;if(M.mode==='run'&&Run.R&&Run.R.room&&Run.R.room.boss)hud()}
  if(!still&&real<.5){slowT+=real;if(++frames>=90){const f=frames/slowT;if(f<34&&G.quality>.6){G.quality=G.quality*.85}frames=0;slowT=0}}}

function boot(){if(!G.init($('c'))){document.body.innerHTML='<p style="padding:30px;text-align:center">WebGL</p>';return}
  const base=()=>{G.page(0,ART.common());G.page(2,ART.more.list())};base();G.onRestore=()=>{base();if(M.mode==='run')Run.repage();else if(M.mode==='place')Places.repage();else{G.page(1,ART.camp.list());G.ground(ART.camp.ground())}};
  Skin.init();Options.apply();document.fonts.load('800 40px KKHead').then(()=>G.page(2,ART.more.list())).catch(()=>{});title();requestAnimationFrame(loop)}
Object.assign(M,{title,ending,finale,pause,boot,hud});return M
})();
Main.boot();
