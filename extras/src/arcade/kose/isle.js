'use strict';
/* The island: a board game over the contests. Everybody throws the die in turn and walks the road; when all have moved, one contest is played and the first three
   walk on (3, 2, 1). The squares help or hinder. The first to the end of the road has the treasure. Four lands, each with its own road. */
let IS=null;
const LANDS=[
  {n:['Island','Ada'],ic:'🏝',sea:['#1c7fc4','#36b7d8'],land:'#f2d38a',top:'#6cc551',road:'#fff4d0',deco:['🌴','🥥','🦀','🐚','⛵'],
    way:[[90,880],[860,880],[900,690],[130,660],[110,470],[870,450],[880,250],[150,240],[150,90],[700,100]]},
  {n:['Volcano','Yanardağ'],ic:'🌋',sea:['#3a0d0d','#a3261a'],land:'#4a3430',top:'#6a4a40',road:'#ffb45a',deco:['🌋','🔥','🦖','🪨','💀'],
    way:[[500,930],[110,860],[100,300],[330,110],[780,110],[900,300],[880,700],[650,790],[300,700],[290,370],[640,300],[620,560],[470,520]]},
  {n:['Snowland','Kar Ülkesi'],ic:'⛄',sea:['#6f9fd8','#bfe0ff'],land:'#dcecff',top:'#f7fbff',road:'#7fb6e8',deco:['⛄','🌲','🐧','❄','🛷'],
    way:[[100,100],[330,880],[450,140],[610,880],[760,120],[900,860]]},
  {n:['Space','Uzay'],ic:'🚀',sea:['#0a0720','#2a1a58'],land:'#2a2160',top:'#3a2f7a',road:'#b9a8ff',deco:['🪐','⭐','👽','☄','🛸'],
    way:[[500,520],[640,450],[660,620],[470,690],[310,560],[350,330],[610,250],[840,400],[840,720],[560,890],[200,820],[110,500],[170,170],[520,90],[880,130]]}];
const SQUARES=28,TILE={f:['🚀','#3fce50'],b:['🍌','#ff5a4a'],r:['🎲','#ffc93a'],s:['🌀','#b06aff'],g:['🪙','#ffe27a']};
/** [SQUARES] places evenly along a land's road. */
function isleRoad(way){const len=[0];for(let i=1;i<way.length;i++)len.push(len[i-1]+Math.hypot(way[i][0]-way[i-1][0],way[i][1]-way[i-1][1]));const all=len.at(-1);
  return Array.from({length:SQUARES},(_,k)=>{const d=all*k/(SQUARES-1);let i=1;while(i<way.length-1&&len[i]<d)i++;const u=cl((d-len[i-1])/(len[i]-len[i-1]||1),0,1);return[way[i-1][0]+(way[i][0]-way[i-1][0])*u,way[i-1][1]+(way[i][1]-way[i-1][1])*u]})}
function isle(){const n=M.n,L=LANDS[D.map%4];M.rounds=999;M.teams=0;
  // the special squares lie differently every time, never on the first two or the last
  const kinds=Array(SQUARES).fill(''),free=[...Array(SQUARES-3).keys()].map(i=>i+2).sort(()=>Math.random()-.5);[...'fffbbbrrsggg'].forEach(k=>kinds[free.pop()]=k);
  IS={L,at:isleRoad(L.way),kinds,pos:Array(n).fill(0),show:Array(n).fill(0),who:0,turn:1,die:0,state:'ask',wait:0,left:0,dir:1,say:t('Throw the die!','Zar at!'),won:-1,then:performance.now()};
  layout([...Array(M.h).keys()]);dress();phase='isle';isleAsk()}
function isleAsk(){const i=IS.who;IS.state='ask';IS.wait=i<M.h?0:.9;IS.die=0;
  actions(i<M.h?`<button class="btn go" data-a="roll" style="background:${COL[i]}">🎲 ${Net_.name(i)}</button>${btn('home',t('Leave','Çık'))}`:btn('home',t('Leave','Çık')))}
function isleRoll(){if(!IS||IS.state!=='ask')return;IS.die=1+Math.random()*6|0;IS.state='die';IS.wait=.8;IS.say=Net_.name(IS.who)+': '+IS.die;beep(520,.09,.12,'square');actions(btn('home',t('Leave','Çık')))}
function isleGo(steps){IS.left=Math.abs(steps);IS.dir=Math.sign(steps);IS.state='walk';IS.wait=.16}
function isleStep(dt){const i=IS.who;if(IS.state==='end')return;for(let k=0;k<M.n;k++)IS.show[k]+=(IS.pos[k]-IS.show[k])*Math.min(1,dt*12);if((IS.wait-=dt)>0)return;
  if(IS.state==='ask'){if(i>=M.h)isleRoll()}
  else if(IS.state==='die')isleGo(IS.die);
  else if(IS.state==='walk'){if(IS.left>0){IS.left--;IS.pos[i]=cl(IS.pos[i]+IS.dir,0,SQUARES-1);IS.wait=.22;beep(300+IS.pos[i]*18,.05,.08);if(IS.pos[i]===SQUARES-1)IS.left=0;return}isleLand()}
  else if(IS.state==='next')isleNext()
  else if(IS.state==='game'){IS.state='playing';next()}
  else if(IS.state==='bonus'){if(!IS.queue.length){IS.turn++;IS.who=0;IS.say=t('Throw the die!','Zar at!');isleAsk();return}const[w,s]=IS.queue.shift();IS.who=w;IS.say=Net_.name(w)+' +'+s;IS.after='bonus';isleGo(s)}}
/** What the square a walker stops on does. One square's push never sets off another's. */
function isleLand(){const i=IS.who,p=IS.pos[i];if(p>=SQUARES-1){isleWin(i);return}const k=IS.pushed?'':IS.kinds[p];IS.pushed=0;IS.state='next';IS.wait=.7;
  if(k==='f'){IS.say=t('Rocket! +3','Roket! +3');IS.pushed=1;isleGo(3);IS.wait=.6;cheer()}
  else if(k==='b'){IS.say=t('Banana! −3','Muz kabuğu! −3');IS.pushed=1;isleGo(-3);IS.wait=.6;beep(160,.3,.14,'sawtooth')}
  else if(k==='r'&&!IS.after){IS.say=t('Again!','Bir daha!');IS.state='again'}
  else if(k==='s'){let w=i;IS.pos.forEach((q,j)=>{if(q>IS.pos[w])w=j});if(w!==i){const a=IS.pos[i];IS.pos[i]=IS.pos[w];IS.pos[w]=a;IS.say=t('Swap with ','Yer değiş: ')+Net_.name(w);beep(700,.25,.12,'triangle')}IS.wait=1.1}
  else if(k==='g'){if(i<M.h){D.gold+=20;save()}IS.say='+20 🪙';beep(900,.15,.12)}
  if(IS.state==='again'){IS.wait=.8;IS.state='ask';isleAsk();IS.wait=i<M.h?0:.9}}
function isleNext(){if(IS.after==='bonus'){IS.state='bonus';IS.wait=.4;return}if(IS.who<M.n-1){IS.who++;isleAsk()}else{IS.state='game';IS.say=t('Game time!','Oyun zamanı!');IS.wait=1.2}}
/** After the contest: back to the road, the first three walk on. */
function isleBonus(){const r=M.last.r;IS.queue=r.slice(0,Math.min(3,M.n-1)).map((w,k)=>[w,3-k]);IS.after='bonus';IS.state='bonus';IS.wait=1;IS.say=t('Prizes!','Ödüller!');phase='isle';dress();actions(btn('home',t('Leave','Çık')))}
function isleWin(i){IS.state='end';IS.won=i;IS.say=Net_.name(i)+' '+t('has the treasure!','hazineyi buldu!');D.matches++;if(i<M.h){D.wins++;D.gold+=50}save();cheer();
  actions(`<button class="btn go" data-a="again">${t('Again','Bir daha')}</button>${btn('home',t('Leave','Çık'))}`)}
function isleScene(){const now=performance.now(),dt=Math.min(.1,(now-IS.then)/1000),age=now/1000;IS.then=now;if(!IS.after&&IS.state==='die')IS.after='';isleStep(dt);if(!IS||phase!=='isle')return;
  const L=IS.L;wall(L.sea[0],L.sea[1]);const s=Math.min(W0/1000,(H0-100)/1060);g.save();g.translate((W0-1000*s)/2,Math.max(4,(H0-100-1060*s)/2)+60*s);g.scale(s,s);
  // the land: a broad band under the road, then the road itself
  g.lineCap=g.lineJoin='round';for(const[w,f]of[[190,INKC],[174,L.land],[136,L.top],[34,INKC],[24,L.road]]){g.beginPath();L.way.forEach(([x,y],k)=>k?g.lineTo(x,y):g.moveTo(x,y));g.strokeStyle=f;g.lineWidth=w;g.stroke()}
  for(let k=0;k<14;k++){const x=(k*379+130)%940+30,y=(k*263+90)%940+30;if(IS.at.every(([a,b])=>Math.hypot(a-x,b-y)>92))text(g,L.deco[k%L.deco.length],x,y+Math.sin(age*1.5+k)*4,56)}
  IS.at.forEach(([x,y],k)=>{const q=TILE[IS.kinds[k]];disc(g,x,y+4,34,'#0004');disc(g,x,y,34,INKC);disc(g,x,y,29,k===SQUARES-1?'#ffcf3a':q?q[1]:'#fff8e8');if(k===SQUARES-1)text(g,'👑',x,y,40);else if(q)text(g,q[0],x,y,32);else text(g,''+(k+1),x,y,24,'#6a5a4a')});
  // the walkers; those on one square stand side by side
  const order=[...Array(M.n).keys()].sort((a,b)=>(a===IS.who)-(b===IS.who));for(const i of order){const f=IS.show[i],a=IS.at[Math.floor(f)],b=IS.at[Math.min(SQUARES-1,Math.ceil(f))],u=f%1,here=IS.pos.map((p,j)=>p===IS.pos[i]?j:-1).filter(j=>j>=0),q=here.indexOf(i),dx=here.length>1?(q-(here.length-1)/2)*Math.min(34,110/here.length):0,mine=i===IS.who&&IS.state!=='end';
    const x=a[0]+(b[0]-a[0])*u+dx,y=a[1]+(b[1]-a[1])*u-26-(mine?Math.abs(Math.sin(age*5))*14:0)-Math.sin(u*Math.PI)*30;figure(g,LOOKS[i],COL[i],x,y,mine?40:30,null,age+i,IS.won===i?'lift':'');if(mine)text(g,'▼',x,y-62,34,COL[i])}
  // what is going on, over the board
  text(g,IS.say,MID,-18,46,'#fff');text(g,t('Turn ','Tur ')+IS.turn,90,-18,30,'#fffb');
  if(IS.state==='die'||IS.state==='ask'){const v=IS.state==='die'?IS.die:1+(age*11|0)%6;g.save();g.translate(MID,MID);g.rotate(IS.state==='ask'?Math.sin(age*9)*.25:0);box(g,-70,-70,140,140,'#fff',30);for(const[x,y]of[[],[[0,0]],[[-1,-1],[1,1]],[[-1,-1],[0,0],[1,1]],[[-1,-1],[1,-1],[-1,1],[1,1]],[[-1,-1],[1,-1],[0,0],[-1,1],[1,1]],[[-1,-1],[1,-1],[-1,0],[1,0],[-1,1],[1,1]]][v])disc(g,x*36,y*36,14,COL[IS.who]);g.restore()}
  g.restore();if(IS.state==='end')confetti((now-(IS.end||(IS.end=now)))/1000,W0,H0)}
