/* Handful of World: the late ages (steam to Mars), the troubles of a realm, and taking one in hand. */
'use strict';
const spaceOf=k=>{const s=WD.space||(WD.space={});return s[k.id]||(s[k.id]={born:k.born,p:0,st:0,moon:0,mars:0,next:0})};
const capTech=(k,n)=>{const c=CT[k.cap];return !!c&&!c.gone&&knows(c,n)};
/* 0 stone age, 1 wood and tile, 2 stone and iron, 3 steam and after */
const ERA={};const eraOf=c=>{const q=c&&CU[c.cul];if(!q)return 1;return q.tech<3?0:q.tech<9?1:knows(c,'steam')?3:2};
/* ---- a rocket goes up ---- */
EVT.rocket=e=>{e.t++;const z=e.z+e.t*e.t*.012;for(let i=0;i<3;i++)fxP('flame',e.x+rr(-.15,.15),e.y+rr(-.15,.15),z,rr(-.3,.3),rr(-.3,.3),-1.5,{s:.5});fxP('smoke',e.x+rr(-.4,.4),e.y+rr(-.4,.4),z-.8);return e.t>55};
function launch(k,c,b){const s=spaceOf(k),x=b.x+b.w/2,y=b.y+b.h/2;s.p++;event('rocket',x,y,{z:yAt(x,y)+1,t:0});sfx3('horn',x,y);quake(.1);
  if(s.p===1)logE('star',t(`${k.name} sends its first rocket up`,`${k.name} ilk roketini göğe yolladı`),x,y,2);
  if(capTech(k,'station')&&s.st<100){s.st=Math.min(100,s.st+12);if(s.st===100)logE('star',t(`${k.name} has a station among the stars`,`${k.name} yıldızların arasında bir istasyon kurdu`),x,y,2)}
  else if(capTech(k,'moon')&&s.st>=100&&(s.moon<60||!capTech(k,'mars'))){if(!s.moon)logE('star',t(`${k.name} settles the Moon`,`${k.name} Ay'a yerleşti`),x,y,2);s.moon+=10+ri(6)}
  else if(capTech(k,'mars')&&s.moon>=40){if(!s.mars)logE('star',t(`${k.name} reaches Mars`,`${k.name} Mars'a ulaştı`),x,y,2);s.mars+=8+ri(6)}}
/* ---- troubles. each choice: words, what it does, who likes it ---- */
const each=(k,f)=>{for(const c of k.cts||[])f(c)},joyA=(k,n)=>each(k,c=>c.joy=clamp(c.joy+n,0,100)),loyA=(k,n)=>each(k,c=>c.loyal=clamp(c.loyal+n,0,100)),res=(k,r,m,n=0)=>each(k,c=>c[r]=Math.max(0,(c[r]||0)*m+n)),sicken=(k,n)=>each(k,c=>{for(const u of c.all||[])if(hit(n))u.st.plague=300});
const TROUBLE=[
 {k:'famine',n:['The granaries are low','Ambarlar boşalıyor'],o:[[['Buy grain','Tahıl satın al'],k=>{res(k,'gold',.4);res(k,'food',1,30)},'kind'],[['Ration it','Karneye bağla'],k=>{res(k,'food',1,10);joyA(k,-12)},'order'],[['Let them fend','Başlarının çaresine baksınlar'],k=>{res(k,'food',.6);loyA(k,-14)},'greed']]},
 {k:'drought',n:['No rain for a season','Bir mevsimdir yağmur yok'],o:[[['Dig wells','Kuyu kazdır'],k=>{res(k,'stone',.5);res(k,'food',.85,8);joyA(k,5)},'wise'],[['Pray','Yağmur duası'],k=>{each(k,c=>c.devo=Math.min(100,c.devo+15));if(hit(.5))joyA(k,10);else res(k,'food',.6)},'faith'],[['Wait','Bekle'],k=>res(k,'food',.6),'greed']]},
 {k:'plague',n:['A sickness is spreading','Bir hastalık yayılıyor'],o:[[['Shut the gates','Kapıları kapat'],k=>{sicken(k,.04);res(k,'gold',.7);joyA(k,-6)},'order'],[['Pay the healers','Hekimlere para ver'],k=>{res(k,'gold',.3);sicken(k,.02);loyA(k,8)},'kind'],[['Carry on','Aldırma'],k=>sicken(k,.22),'greed']]},
 {k:'quake',n:['The ground has shaken','Yer sarsıldı'],o:[[['Rebuild all','Her şeyi onar'],k=>{res(k,'wood',.4);res(k,'stone',.4);each(k,c=>{for(const i of c.blds){const b=BL[i];if(b)b.hp=b.max}});loyA(k,10)},'kind'],[['Rebuild the halls','Yalnız büyük yapıları'],k=>{res(k,'stone',.7);loyA(k,-4)},'order'],[['Leave it','Bırak öyle kalsın'],k=>{each(k,c=>{for(const i of c.blds){const b=BL[i];if(b&&hit(.3))hurtB(b,b.max*.6)}});joyA(k,-10)},'greed']]},
 {k:'locust',n:['Locusts over the fields','Tarlalarda çekirge'],o:[[['Burn the fields','Tarlaları yak'],k=>{res(k,'food',.8);joyA(k,-3)},'war'],[['Call every hand','Herkesi tarlaya çağır'],k=>{res(k,'food',.9);res(k,'wood',.8)},'wise'],[['Nothing to do','Yapacak bir şey yok'],k=>res(k,'food',.45),'faith']]},
 {k:'plot',n:['Whispers of a plot','Bir suikast fısıltısı'],o:[[['Arrest them','Tutukla'],k=>{loyA(k,6);joyA(k,-8)},'war'],[['Hear them out','Dinle'],k=>{loyA(k,14);res(k,'gold',.8)},'kind'],[['Ignore it','Aldırma'],k=>{loyA(k,-18)},'greed']]},
 {k:'feast',n:['The people ask for a festival','Halk şenlik istiyor'],o:[[['A great feast','Büyük şölen'],k=>{res(k,'food',.7);res(k,'gold',.7);joyA(k,20);loyA(k,8)},'kind'],[['A small one','Küçük bir şenlik'],k=>{res(k,'food',.9);joyA(k,8)},'order'],[['No','Hayır'],k=>joyA(k,-10),'greed']]},
 {k:'scholar',n:['A scholar asks for gold','Bir bilgin altın istiyor'],o:[[['Pay them','Parasını ver'],k=>{res(k,'gold',.5);const c=CT[k.cap],q=c&&CU[c.cul];if(q)q.pts+=900},'wise'],[['Half now','Yarısını ver'],k=>{res(k,'gold',.75);const c=CT[k.cap],q=c&&CU[c.cul];if(q)q.pts+=350},'order'],[['Send them away','Yolla gitsin'],k=>{},'greed']]}];
function rulerPick(k,q){const u=UM.get(k.king),like=!u?'order':has(u,'kind')||has(u,'gentle')?'kind':has(u,'greedy')?'greed':has(u,'fierce')||has(u,'tyrant')||has(u,'brave')?'war':has(u,'wise')?'wise':u.tr.includes('magic')?'faith':'order';const i=q.o.findIndex(o=>o[2]===like);return i>=0?i:hit(.6)?0:1}
function solve(k,q,i,mine){const o=q.o[i];o[1](k);const c=CT[k.cap]||{x:W/2,y:H/2},u=UM.get(k.king);if(mine||hit(.35))logE('scroll',t(`${k.name}: ${q.n[0].toLowerCase()}. ${mine?'You':u?u.name:'The council'}: ${o[0][0]}`,`${k.name}: ${q.n[1]}. ${mine?'Sen':u?u.name:'Meclis'}: ${o[0][1]}`),c.x,c.y,mine?2:0)}
function askPlayer(k,q){if(!UI.crisis){solve(k,q,rulerPick(k,q));return}UI.crisis(k,q)}
/* ---- a realm's own beat ---- */
const kingdomBase=kingdomTick;
kingdomTick=function(k){kingdomBase(k);if(k.gone||!(k.cts||[]).length)return;const mine=WD.mine===k.id,u=UM.get(k.king);
  if(!k.foc||!mine&&hit(.03)){k.foc=!u?'food':capTech(k,'rocket')?'space':k.war||has(u,'fierce')?'war':has(u,'wise')?'wit':has(u,'builder')?'build':pick(['food','wit','build']);k.tax=u&&has(u,'greedy')?2:u&&has(u,'kind')?0:1}
  if(!k.cr)k.cr=WD.tick+YEAR*(3+ri(6));if(WD.tick>k.cr&&k.ppl>8){k.cr=WD.tick+YEAR*(5+ri(8));const q=pick(TROUBLE);if(mine)askPlayer(k,q);else solve(k,q,rulerPick(k,q))}
  for(const c of k.cts){if(!knows(c,'rocket'))continue;const b=c.h&&c.h._pad;if(!b)continue;const s=spaceOf(k);if(s.born!==k.born){delete WD.space[k.id];continue}if(WD.tick>s.next){s.next=WD.tick+YEAR*(k.foc==='space'?1:2);launch(k,c,b)}break}
  const s=WD.space&&WD.space[k.id];if(s&&s.born===k.born&&(s.moon||s.mars)&&hit(.12)){const c=CT[k.cap];if(s.moon)s.moon+=Math.ceil(s.moon*.01);if(s.mars)s.mars+=Math.ceil(s.mars*.012);s.moon=Math.min(999,s.moon);s.mars=Math.min(999,s.mars);if(c){c.gold+=(s.moon+s.mars)*.03;const q=CU[c.cul];if(q)q.pts+=(s.moon+s.mars)*.15}}};
const cityBase=cityTick;
cityTick=function(c){cityBase(c);if(c.gone||!c.pop)return;const er=eraOf(c);if(c.era!==er){const was=c.era;c.era=er;for(const i of c.blds){const b=BL[i];if(b)DIRTY.prop[(b.y/CH|0)*DIRTY.cw+(b.x/CH|0)]=1}if(was!==undefined&&er>was)logE('star',t(`${c.name} steps into a new age`,`${c.name} yeni bir çağa adım attı`),c.x,c.y)}const k=KD[c.kd];if(!k||k.gone)return;const h=c.h||{},q=CU[c.cul];
  if(k.tax===0){c.joy=Math.min(100,c.joy+.8);c.loyal=Math.min(100,c.loyal+.4)}else if(k.tax===2){c.gold+=c.pop*.01;c.joy=Math.max(0,c.joy-.9);c.loyal=Math.max(0,c.loyal-.35)}
  if(k.foc==='food')c.food+=c.pop*.025;else if(k.foc==='build'){c.wood+=.7;c.stone+=.5}else if(k.foc==='wit'&&q)q.pts+=.04*c.pop;else if(k.foc==='space'&&q)q.pts+=.025*c.pop;else if(k.foc==='war'&&hit(.2)){const u=pick(c.all);if(u&&grown(u)&&u.job!=='soldier'&&u.rank!=='king'&&c.sol<c.ad*.4){u.job='soldier';u.tk=null;arm(u,c);c.sol++}}
  if(h._factory){c.metal=Math.min(60+c.pop*3,c.metal+.5);c.gold+=.15}if(h._plant){if(q)q.pts+=4;c.joy=Math.min(100,c.joy+.2)}if((h._factory||h._plant)&&hit(.2))fxAt2('smoke',(h._factory||h._plant).x+.7,(h._factory||h._plant).y+.7,yAt(c.x,c.y)+4)};
/* creatures are not all of one size */
const restatBase=restat;
restat=function(u){restatBase(u);if(!S(u).civ&&S(u).tab==='beast')u.sz*=.92+h2(u.id,71)*.18};
/* ---- what the page shows of it ---- */
if(typeof DO!=='undefined'){
  const FOC=[['food','Harvest','Hasat'],['build','Building','Yapı'],['wit','Learning','Bilgi'],['war','Army','Ordu'],['space','Sky','Gök']],TAX=[['Light','Az'],['Fair','Orta'],['Heavy','Ağır']];
  const btn=(a,v,k,n,on)=>`<button class="btn sm${on?' on':''}" data-a="${a}" data-v="${v}" data-k="${k}">${n}</button>`;
  const KINDS=[['round','Round','Yuvarlak',(x,y)=>x*x+y*y<=10],['square','Square','Kare',(x,y)=>Math.max(Math.abs(x),Math.abs(y))<=3],['diamond','Diamond','Baklava',(x,y)=>Math.abs(x)+Math.abs(y)<=3],['ring','Ring','Halka',(x,y)=>x*x+y*y<=11&&x*x+y*y>4],['spray','Scatter','Serpme',(x,y)=>x*x+y*y<=11&&h2(x+9,y+4)>.62]];
  const icon=f=>{let r='';for(let y=-3;y<=3;y++)for(let x=-3;x<=3;x++)if(f(x,y))r+=`<rect x="${x+3}" y="${y+3}" width="1" height="1"/>`;return`<svg viewBox="0 0 7 7" width="34" height="34" shape-rendering="crispEdges" fill="currentColor">${r}</svg>`};
  window.brushWin=()=>{const b=GAME.brush||'round';open(`<h3>${t('Size','Boy')}</h3><div class="row">${[0,1,2,4,7,11,16,24,32].map(n=>`<button class="btn sm${GAME.size===n?' on':''}" data-a="bsize" data-v="${n}" style="min-width:52px;min-height:52px;flex-direction:column"><i style="display:block;width:${6+n*.9}px;height:${6+n*.9}px;border-radius:${b==='square'?0:50}%;background:currentColor"></i><small>${n+1}</small></button>`).join('')}</div><h3>${t('Kind','Tür')}</h3><div class="row">${KINDS.map(k=>`<button class="btn${b===k[0]?' on':''}" data-a="bkind" data-v="${k[0]}" style="flex-direction:column">${icon(k[3])}<small>${t(k[1],k[2])}</small></button>`).join('')}</div>`,t('Brush','Fırça'),'brush')};
  DO.bsize=v=>{GAME.size=+v;sideBar();brushWin()};DO.bkind=v=>{GAME.brush=v;brushWin()};
  const realmBase=WIN.realm;
  WIN.realm=v=>{realmBase(v);const k=KD[+v];if(!k||k.gone||GAME.win!=='realm')return;const mine=WD.mine===k.id,box=document.querySelector('#win .in');if(!box)return;
    const d=document.createElement('div');d.innerHTML=`<div class="row">${btn('govern',k.id,'',mine?t('Let it go','Bırak'):t('Take it in hand','Yönetimi al'),mine)}</div>`+(mine?`<h3>${t('Where the strength goes','Güç nereye gitsin')}</h3><div class="row">${FOC.map(f=>btn('focus',k.id,f[0],t(f[1],f[2]),k.foc===f[0])).join('')}</div><h3>${t('Taxes','Vergi')}</h3><div class="row">${TAX.map((x,i)=>btn('tax',k.id,i,L(x),(k.tax??1)===i)).join('')}</div>`:'');
    box.insertBefore(d,box.children[1]||null)};
  DO.govern=v=>{const k=KD[+v];if(!k)return;WD.mine=WD.mine===k.id?0:k.id;if(WD.mine){k.tax??=1;k.foc=k.foc||'food';k.cr=WD.tick+YEAR}WIN.realm(v)};
  DO.focus=(v,f)=>{const k=KD[+v];if(k){k.foc=f;WIN.realm(v)}};DO.tax=(v,i)=>{const k=KD[+v];if(k){k.tax=+i;WIN.realm(v)}};
  let ask=null;
  UI.crisis=(k,q)=>{if(ask)return;ask={k,q,was:GAME.pause};GAME.pause=true;open(`<p><b>${esc(k.name)}</b></p><p>${L(q.n)}.</p><div style="height:10px"></div>${q.o.map((o,i)=>`<button class="li" data-a="answer" data-v="${i}"><p><b>${L(o[0])}</b></p></button>`).join('')}`,t('A matter of state','Devlet işi'),'crisis')};
  DO.answer=i=>{if(!ask)return;const a=ask;ask=null;solve(a.k,a.q,+i,true);GAME.pause=a.was;DO.shut()};
  const shutBase=DO.shut;DO.shut=(...x)=>{if(ask){const a=ask;ask=null;solve(a.k,a.q,rulerPick(a.k,a.q));GAME.pause=a.was}shutBase(...x)};
  const menuBase=WIN.menu;
  WIN.menu=(...x)=>{menuBase(...x);const g=document.querySelector('#win .grid');if(!g)return;const b=document.createElement('button');b.className='btn';b.dataset.a='sky';b.innerHTML=`<b style="font-size:26px;line-height:28px">🚀</b>${t('The sky','Gökyüzü')}`;g.prepend(b)};
  DO.sky=()=>{const l=live(KD).map(k=>({k,s:WD.space&&WD.space[k.id]})).filter(q=>q.s&&q.s.born===q.k.born&&q.s.p).sort((a,b)=>b.s.mars*2+b.s.moon+b.s.st-(a.s.mars*2+a.s.moon+a.s.st));
    open(`<canvas id="skyc" style="width:100%;height:330px;border-radius:12px;display:block;image-rendering:pixelated"></canvas><div class="row">${[[t("World","Dünya"),l.filter(q=>q.s.st===100).length+" "+t("stations","istasyon")],[t("Moon","Ay"),l.reduce((a,q)=>a+q.s.moon,0)+" "+t("settlers","yerleşimci")],["Mars",l.reduce((a,q)=>a+q.s.mars,0)+" "+t("settlers","yerleşimci")]].map(a=>`<p style="flex:1;text-align:center;margin:6px 0"><b>${a[0]}</b><br><small>${a[1]}</small></p>`).join("")}</div>`+(l.map(q=>`<div class="li"><i data-b="${q.k.id}" data-z="2.5"></i><p><b>${esc(q.k.name)}</b><small>${q.s.p} ${t('launches','fırlatış')} · ${t('station','istasyon')} %${q.s.st} · ${t('Moon','Ay')} ${q.s.moon} · Mars ${q.s.mars}</small></p></div>`).join('')||`<p class="dim">${t('No one has reached the sky yet. Learning leads there: steam, then electricity, then rockets and a launch pad.','Daha kimse göğe çıkmadı. Yol bilgiden geçer: buhar, sonra elektrik, sonra roket ve fırlatma rampası.')}</p>`),t('The sky','Gökyüzü'),'sky','menu');drawSky($('#skyc'),l)};
  /* the sky, painted a pixel at a time */
  const noise=noiser(911);
  function drawSky(c,l){if(!c)return;const S_=3,w=c.width=Math.max(120,c.clientWidth/S_|0),h=c.height=Math.max(80,c.clientHeight/S_|0),x=c.getContext('2d'),P=(a,b,col,wd=1,ht=1)=>{x.fillStyle=col;x.fillRect(a|0,b|0,wd,ht)};
    P(0,0,'#0a0a1e',w,h);for(let i=0;i<110;i++){const a=h2(i,1)*w,b=h2(i,2)*h;P(a,b,h2(i,3)>.85?'#ffffff':h2(i,3)>.5?'#a8a8d8':'#5a5a90');if(i%23===0){P(a-1,b,'#6a6aa0');P(a+1,b,'#6a6aa0');P(a,b-1,'#6a6aa0');P(a,b+1,'#6a6aa0')}}
    /* a round body, lit from the upper left, in four shades with a chequered step between them; surf gives each pixel its ground */
    const ball=(cx,cy,R_,surf,rim)=>{for(let b=-R_-1;b<=R_+1;b++)for(let a=-R_-1;a<=R_+1;a++){const d=Math.hypot(a+.5,b+.5);if(d>R_){if(rim&&d<=R_+1.3)P(cx+a,cy+b,rim);continue}const nx=a/R_,ny=b/R_,nz=Math.sqrt(Math.max(0,1-nx*nx-ny*ny));let lt=(-nx*.55-ny*.55+nz*.62)*3.4+((a+b&1)?.28:-.28);const q=clamp(lt|0,0,3);P(cx+a,cy+b,surf(a/R_,b/R_,nz)[q])}};
    const er=Math.round(h*.62),ex=Math.round(w*.14),ey=Math.round(h*.98);
    ball(ex,ey,er,(u,v,z)=>{const n=noise(u*3.1/(z*.5+.6)+7,v*3.1/(z*.5+.6),4),cl=noise(u*4+30,v*9,3);return Math.abs(v)>.86?['#6a86a8','#98b4cc','#c8dcea','#ffffff']:cl>.66?['#8aa8c0','#b8d0e0','#e0eef6','#ffffff']:n>.6?['#1e4a30','#2e6e3a','#4a9a48','#78c45a']:n>.565?['#6a5a38','#9a8450','#c8ac66','#e8d08a']:['#0e2a58','#17447e','#2468a8','#3c94cc']},'#5ab8e8');
    const mx=Math.round(w*.52),my=Math.round(h*.27),mr=Math.round(h*.16),ax=Math.round(w*.82),ay=Math.round(h*.5),ar=Math.round(h*.25);
    const crater=(u,v,n)=>{for(let i=0;i<n;i++){const cu=h2(i,13)*1.5-.75,cv=h2(i,15)*1.5-.75,cr=.08+h2(i,17)*.14,d=Math.hypot(u-cu,v-cv);if(d<cr)return d>cr*.68&&u+v>cu+cv?2:1}return 0};
    ball(mx,my,mr,(u,v)=>{const q=crater(u,v,9),n=noise(u*2.4+3,v*2.4,3);return q===1?['#3a3a48','#52525e','#6e6e7a','#8a8a94']:q===2?['#9a9aa4','#bcbcc4','#dcdce2','#ffffff']:n>.56?['#4a4a58','#6a6a76','#8c8c96','#aeaeb6']:['#5c5c6a','#82828c','#aaaab2','#d2d2d8']});
    ball(ax,ay,ar,(u,v,z)=>{const n=noise(u*2.6/(z*.5+.6)+19,v*3.4,4);return v<-.78+noise(u*5,3,2)*.14?['#b89a92','#d8c0b8','#f2e2dc','#ffffff']:Math.abs(v-.08-u*.12)<.05&&u>-.5&&u<.45?['#3a1610','#541f14','#6e2a1a','#8a3822']:crater(u,v,5)===1?['#52200f','#7a3218','#a04a22','#be6030']:n>.57?['#5a2412','#823418','#a84a22','#c86a32']:['#7a3418','#ac5026','#d07038','#eca058']},'#c8704a');
    /* the ring the stations ride on */
    for(let a=Math.PI*1.25;a<TAU;a+=.035)P(ex+Math.cos(a)*er*1.3,ey+Math.sin(a)*er*1.3,'#5a5aa0');
    l.slice(0,8).forEach((q,n)=>{const col=REALM[q.k.col],a=Math.PI*1.5+n*.14,sx=Math.round(ex+Math.cos(a)*er*1.3),sy=Math.round(ey+Math.sin(a)*er*1.3);if(q.s.st){const g=q.s.st;P(sx-1,sy-1,'#e8ecf4',3,3);P(sx,sy,col);if(g>=33){P(sx-5,sy-1,col,3,3);P(sx-2,sy,'#c8ccd8')}if(g>=66){P(sx+3,sy-1,col,3,3);P(sx+2,sy,'#c8ccd8')}if(g===100){P(sx,sy-4,'#c8ccd8',1,3);P(sx-1,sy-5,'#ffd84a',3,1)}}else P(sx,sy,col,2,2);
      const dome=(cx,cy,R_,cnt)=>{for(let i=0;i<Math.min(9,Math.ceil(cnt/12));i++){const u=Math.round(cx+(h2(n*31+i,21)-.5)*R_*1.35),v=Math.round(cy+(h2(n*31+i,23)-.5)*R_*1.35);P(u-1,v-2,col,3,1);P(u-2,v-1,col,5,2);P(u-1,v-1,'#fff8c0');P(u+1,v-1,'#fff8c0');P(u-2,v+1,'#181828',5,1)}};dome(mx,my,mr,q.s.moon);dome(ax,ay,ar,q.s.mars)})}
}
