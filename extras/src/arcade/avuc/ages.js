/* Handful of World: the late ages (steam to Mars), the troubles of a realm, and taking one in hand. */
'use strict';
const spaceOf=k=>{const s=WD.space||(WD.space={});return s[k.id]||(s[k.id]={born:k.born,p:0,st:0,moon:0,mars:0,next:0})};
const capTech=(k,n)=>{const c=CT[k.cap];return !!c&&!c.gone&&knows(c,n)};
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
cityTick=function(c){cityBase(c);if(c.gone||!c.pop)return;const k=KD[c.kd];if(!k||k.gone)return;const h=c.h||{},q=CU[c.cul];
  if(k.tax===0){c.joy=Math.min(100,c.joy+.8);c.loyal=Math.min(100,c.loyal+.4)}else if(k.tax===2){c.gold+=c.pop*.01;c.joy=Math.max(0,c.joy-.9);c.loyal=Math.max(0,c.loyal-.35)}
  if(k.foc==='food')c.food+=c.pop*.025;else if(k.foc==='build'){c.wood+=.7;c.stone+=.5}else if(k.foc==='wit'&&q)q.pts+=.04*c.pop;else if(k.foc==='space'&&q)q.pts+=.025*c.pop;else if(k.foc==='war'&&hit(.2)){const u=pick(c.all);if(u&&grown(u)&&u.job!=='soldier'&&u.rank!=='king'&&c.sol<c.ad*.4){u.job='soldier';u.tk=null;arm(u,c);c.sol++}}
  if(h._factory){c.metal=Math.min(60+c.pop*3,c.metal+.5);c.gold+=.15}if(h._plant){if(q)q.pts+=4;c.joy=Math.min(100,c.joy+.2)}if((h._factory||h._plant)&&hit(.2))fxAt2('smoke',(h._factory||h._plant).x+.7,(h._factory||h._plant).y+.7,yAt(c.x,c.y)+4)};
/* creatures are not all of one size */
const restatBase=restat;
restat=function(u){restatBase(u);if(!S(u).civ&&S(u).tab==='beast')u.sz*=.8+h2(u.id,71)*.45};
/* ---- what the page shows of it ---- */
if(typeof DO!=='undefined'){
  const FOC=[['food','Harvest','Hasat'],['build','Building','Yapı'],['wit','Learning','Bilgi'],['war','Army','Ordu'],['space','Sky','Gök']],TAX=[['Light','Az'],['Fair','Orta'],['Heavy','Ağır']];
  const btn=(a,v,k,n,on)=>`<button class="btn sm${on?' on':''}" data-a="${a}" data-v="${v}" data-k="${k}">${n}</button>`;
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
    open(`<canvas id="skyc" style="width:100%;height:260px;border-radius:12px;display:block"></canvas><div style="height:8px"></div>`+(l.map(q=>`<div class="li"><i data-b="${q.k.id}" data-z="2.5"></i><p><b>${esc(q.k.name)}</b><small>${q.s.p} ${t('launches','fırlatış')} · ${t('station','istasyon')} %${q.s.st} · ${t('Moon','Ay')} ${q.s.moon} · Mars ${q.s.mars}</small></p></div>`).join('')||`<p class="dim">${t('No one has reached the sky yet. Learning leads there: steam, then electricity, then rockets and a launch pad.','Daha kimse göğe çıkmadı. Yol bilgiden geçer: buhar, sonra elektrik, sonra roket ve fırlatma rampası.')}</p>`),t('The sky','Gökyüzü'),'sky','menu');drawSky($('#skyc'),l)};
  function drawSky(c,l){if(!c)return;const r=2,w=c.width=c.clientWidth*r,h=c.height=c.clientHeight*r,x=c.getContext('2d'),E=(a,b,rad,col)=>{x.fillStyle=col;x.beginPath();x.arc(a,b,rad,0,TAU);x.fill()};
    x.fillStyle='#070718';x.fillRect(0,0,w,h);for(let i=0;i<150;i++){x.fillStyle=`rgba(255,255,255,${.2+h2(i,3)*.7})`;x.fillRect(h2(i,1)*w,h2(i,2)*h,r,r)}
    const ball=(a,b,R_,c1,c2)=>{const g=x.createRadialGradient(a-R_*.4,b-R_*.4,R_*.1,a,b,R_);g.addColorStop(0,c1);g.addColorStop(1,c2);E(a,b,R_,g)};
    const ex=w*.18,ey=h*1.02,er=h*.46;ball(ex,ey,er,'#6ac8f0','#123a6a');x.save();x.beginPath();x.arc(ex,ey,er,0,TAU);x.clip();for(let i=0;i<14;i++)E(ex+(h2(i,7)-.5)*er*1.8,ey-h2(i,9)*er,er*(.06+h2(i,11)*.14),'#4a9a52');x.restore();
    x.strokeStyle='rgba(255,255,255,.18)';x.lineWidth=r;x.beginPath();x.arc(ex,ey,er*1.28,Math.PI*1.08,TAU*.98);x.stroke();
    const mx=w*.5,my=h*.26,mr=h*.13,ax=w*.82,ay=h*.52,ar=h*.19;ball(mx,my,mr,'#e8e8ee','#6a6a78');for(let i=0;i<7;i++)E(mx+(h2(i,13)-.5)*mr*1.3,my+(h2(i,15)-.5)*mr*1.3,mr*(.05+h2(i,17)*.1),'rgba(80,80,95,.5)');ball(ax,ay,ar,'#f0a070','#7a2a18');E(ax,ay-ar*.82,ar*.28,'rgba(255,240,230,.7)');
    l.slice(0,8).forEach((q,n)=>{const col=REALM[q.k.col],a=Math.PI*1.52+n*.13,sx=ex+Math.cos(a)*er*1.28,sy=ey+Math.sin(a)*er*1.28;if(q.s.st){x.fillStyle=col;x.fillRect(sx-14*r,sy-2*r,28*r*q.s.st/100,4*r);if(q.s.st===100){E(sx,sy,6*r,'#e8ecf4');x.fillStyle=col;x.fillRect(sx-16*r,sy-5*r,8*r,10*r);x.fillRect(sx+8*r,sy-5*r,8*r,10*r)}}else E(sx,sy,3*r,col);if(q.s.st&&q.s.st<100){x.strokeStyle=col;x.strokeRect(sx-14*r,sy-2*r,28*r,4*r)}
      const dome=(cx,cy,R_,cnt)=>{for(let i=0;i<Math.min(9,Math.ceil(cnt/12));i++){const u=cx+(h2(n*31+i,21)-.5)*R_*1.4,v=cy+(h2(n*31+i,23)-.5)*R_*1.4;x.fillStyle=col;x.beginPath();x.arc(u,v,5*r,Math.PI,TAU);x.fill();x.fillStyle='#fff8c0';x.fillRect(u-1*r,v-3*r,2*r,2*r)}};dome(mx,my,mr,q.s.moon);dome(ax,ay,ar,q.s.mars)});
    x.fillStyle='#d8d0f0';x.font=`${13*r}px Avuc`;x.textAlign='center';x.fillText(t('Moon','Ay'),mx,my+mr+18*r);x.fillText('Mars',ax,ay+ar+18*r)}
}
