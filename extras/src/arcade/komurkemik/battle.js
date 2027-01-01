/* Coal & Bone: above. The night comes from both sides; the men stand, the towers fire, the mortar falls where a finger points. */
'use strict';
const WALLX=92,EDGE=300,TWX=[-76,76,-54,54,-33,33];
let Z=[],SH=[],POOL=[],B={q:[],t:0,len:0,load:0,boss:null,zid:1,bell:0,last:0,hurtL:0,hurtR:0,hurtC:0};
const sideHp=s=>s<0?G.hpL:G.hpR,hitWall=(s,d)=>{d*=DIFF[G.diff].d;if(s<0){G.hpL=Math.max(0,G.hpL-d);B.hurtL=.15;if(G.hpL<=0)tell('wall',-1)}else{G.hpR=Math.max(0,G.hpR-d);B.hurtR=.15;if(G.hpR<=0)tell('wall',1)}};
const hpK=n=>Math.pow(1.082,n-1)*(1+n*.028)*DIFF[G.diff].hp*(1+G.ng*1.6),dmK=n=>Math.pow(1.064,n-1)*DIFF[G.diff].d*(1+G.ng*.8);
function resetBattle(){Z=[];SH=[];POOL=[];B={q:[],t:0,len:0,load:0,boss:null,zid:1,bell:0,last:0,hurtL:0,hurtR:0,hurtC:0};G.men.forEach((m,i)=>{m.x=post(m);m.cd=rnd();m.y=0;m.st=0;m.an=rnd()*9;m.tg=null;m.act='idle';m.rev=0})}
/* ---- the night's list ---- */
const purse=n=>(4.6+n*1.55+Math.pow(n,1.42)*.24)*DIFF[G.diff].p;
function traitsOf(n){const L=TRK.filter(k=>{const T=TRAIT[k];return n>=T.f||G.said['b_'+k]&&n>=T.f-3});return L.slice(-4)}
/** What the night will bring, told at dusk: [kinds], [traits], boss. Always the same for one night. */
function nightPlan(n){const r=RNG(G.seed^n*7919^G.ng*31),F=Object.keys(FOE).filter(k=>FOE[k].f<=n),T=traitsOf(n),boss=n%5===0?BOSS[(n/5-1)%BOSS.length]:null;let pu=purse(n)*(boss?.55:1);const L=[],main=T.length?T[r.i(0,T.length-1)]:'',sec=T.length>1?T[r.i(0,T.length-1)]:'',fav=F.length>2?r.p(F):null;let g=0;
  while(pu>0&&L.length<62&&g++<300){const k=fav&&r.c(.3)?fav:r.c(.38)?'walker':r.p(F),q=FOE[k];if(q.p>pu+1&&q.p>2)continue;if(q.big&&L.filter(a=>FOE[a.k].big).length>2+n/8)continue;pu-=q.p;L.push({k,tr:main&&r.c(.2+Math.min(.6,n*.012))?(r.c(.7)?main:sec):''})}
  // what is left of a big purse makes the ones who come stronger
  const over=Math.max(0,pu)/Math.max(6,L.length);
  const bias=r.c(.5)?.5:r.r(.25,.75);return{n,L,boss,main,sec,over,bias,seed:r.i(1,1e9)}}
function startNight(){const p=nightPlan(G.night),r=RNG(p.seed),n=p.L.length,len=clamp(40+n*1.1,48,104);B.q=[];const clumps=Math.min(5,2+Math.floor(G.night/6));p.L.forEach((z,i)=>{const c=Math.floor(i/n*clumps),t0=3+c*(len-10)/clumps+r()*((len-10)/clumps)*.55;B.q.push({t:t0,k:z.k,tr:z.tr,s:r()<p.bias?-1:1,m:1+p.over*.35})});
  if(p.boss)B.q.push({t:len*.42,boss:p.boss,s:r()<.5?-1:1});if(G.fl.lastNight){B.q.push({t:4,boss:BOSS[9],s:-1},{t:len*.5,boss:BOSS[4],s:1},{t:len*.7,boss:BOSS[7],s:-1})}B.q.sort((a,b)=>a.t-b.t);B.t=0;B.len=len;B.plan=p;G.phase='night';G.tod=0;B.bell=0;B.boss=null;for(const m of G.men){m.rev=0;if(!(m.out>0))m.hp=Math.min(m.hp,manHp(m))}tell('night',G.night,p);if(G.night===1)say('night1');if(G.night===5)say('night5');if(G.night===20)say('night20');if(G.night===30)say('night30');if(G.night===40)say('night40')}
function spawn(k,tr,s,mul,x){const q=FOE[k],T=TRAIT[tr||''],n=G.night,hp=q.hp*hpK(n)*(T.hp||1)*(mul||1);const z={id:B.zid++,k,tr:tr||'',x:x??s*(EDGE+rr(0,16)),y:q.fly?-58-rr(0,22):0,s,f:-s,hp,mx:hp,v:q.v*(T.v||1)*rr(.9,1.1),d:q.d*dmK(n),cd:rr(0,1),an:rnd()*9,big:q.big||0,up:0,slow:0,burn:0,bd:0,pois:0,pd:0,stun:0,act:'walk',lk:ri(0,999)};if(q.dig)z.under=1;Z.push(z);return z}
function spawnBoss(b,s){const n=G.night,loop=Math.floor((n-1)/50),hp=b.hp*DIFF[G.diff].hp*(loop?hpK(n)/hpK(50)*1.4:1)*(1+G.ng*1.6);const z={id:B.zid++,k:'boss',boss:b,tr:b.tr,x:s*(EDGE+20),y:0,s,f:-s,hp,mx:hp,v:b.v,d:b.d*DIFF[G.diff].d*(loop?dmK(n)/dmK(50):1)*(1+G.ng*.8),cd:1,an:0,big:3,up:0,slow:0,burn:0,bd:0,pois:0,pd:0,stun:0,act:'walk',sp:6,ph:0,lk:1};Z.push(z);B.boss=z;tell('boss',b,z)}
function dawn(){G.phase='day';G.tod=0;const n=G.night;G.night++;G.stats.nights++;B.q=[];for(const z of Z)tell('puff2',z.x,z.y,'#cfd');Z=[];SH=[];POOL=[];B.boss=null;const c=Math.round((12+n*5)*pc('coin'));G.coin+=c;G.meal=null;for(const m of G.men)if(!(m.out>0))gainXp(m,8*Math.pow(1.11,n));if(!(G.fl.lastNight))0;tally();newDay();tell('dawn',n,c);if(n===1)say('dawn1');if(G.fl.lastNight){G.fl.lastNight=0;G.fl.end=2;say('end2');tell('end',2)}checkGoal()}
function nightLost(){G.stats.lost++;G.phase='day';G.tod=0;Z=[];SH=[];POOL=[];B.q=[];B.boss=null;G.meal=null;G.fl.lastNight=0;for(const k in G.inv)G.inv[k]=Math.floor(G.inv[k]*.9);mendAll();G.core*=.6;for(const m of G.men){m.out=0;m.hp=manHp(m)*.5}tally();tell('lost',G.night)}
/** The bell brings the night at once, for some coins. */
function ringBell(){if(G.phase!=='day'||G.fl.hold)return;const left=1-G.tod/DAYLEN;G.coin+=Math.round(left*(6+G.night*2));startNight()}

/* ---- where the men stand ---- */
const FAR=new Set(['bow','xbow','gun','sniper','throw','medic','bell','arc']);
function sideOf(m){if(!G.st)return m.side;if(m.side===G.st)return m.side;const L=G.men.filter(q=>q.side===m.side);return L.indexOf(m)%2===0?G.st:m.side}
function post(m){const s=sideOf(m),c=m.wep?MK[m.wep].cls:'fist',L=G.men.filter(q=>sideOf(q)===s&&FAR.has(q.wep?MK[q.wep].cls:'fist')===FAR.has(c)),i=L.indexOf(m);if(FAR.has(c))return s*(82-i*Math.min(11,60/L.length));if(c==='spray')return s*(WALLX+11+i*9);return s*(WALLX+16+i*11)}
function gainXp(m,v){v*=pc('xp')*(1+qk(m,'xp')+ch(m,'xp'));m.xp+=v;while(m.lv<30&&m.xp>=xpFor(m.lv)){m.xp-=xpFor(m.lv);m.lv++;m.hp+=7;tell('level',m)}}

/* ---- harm ---- */
function hitZ(z,d,h,by,o){if(z.hp<=0)return 0;o=o||{};const T=TRAIT[z.tr],q=z.k==='boss'?null:FOE[z.k];let k=harm(h);k*=T.no[h]??1;k*=T.ow[h]??1;if(z.k==='boss'){if(T.no[h]<.5)k*=1.8;if(by&&by.lv)k*=1+qk(by,'boss');if(z.boss.a==='wind'&&z.ph)k*=2.4;if(z.mir>0&&(h==='pierce'||h==='shock')){tell('mirror',z);if(by&&by.lv&&chance(.2))hitMan(by,z.d*.3);return 0}}
  let ar=(q&&q.ar||0)+(T.ar||0);if(h==='blunt'||h==='blast'||h==='shock')ar*=.35;if(by&&by.lv)ar*=1-ch(by,'pen');k*=1-Math.min(.8,ar);
  let c=.05+(P.crit||0)/100;if(by&&by.lv){c+=qk(by,'crit')+ch(by,'crit');if(by.q==='night'&&B.t>B.len*.5)k*=1.3;if(by.q==='stubborn'&&by.hp<manHp(by)*.35)k*=1.5;let au=0;for(const m of G.men)if(m!==by&&!(m.out>0)&&Math.abs(m.x-by.x)<54){const a=clsOf(m).aura;if(a)au=Math.max(au,a*(1+MK[m.wep].s*.05));if(m.q==='singer')au+=.05}k*=1+au}
  const cr=chance(c);if(cr)k*=2;const dealt=d*k*rr(.88,1.12);z.hp-=dealt;z.hit=.1;tell('hit',z,dealt,h,cr,o.quiet);
  if(by&&by.lv){const l=ch(by,'leech')+(wepOf(by)&&wepOf(by).x==='leech'?.16:0)+((P.leech||0)+(T.leech?-2:0))/100;if(l>0)by.hp=Math.min(manHp(by),by.hp+dealt*l*.5);for(const w of['toxin','shock','fire','holy']){const v=ch(by,w)+(w==='holy'?qk(by,w):0);if(v&&!o.extra)hitZ(z,d*v,w,by,{extra:1,quiet:1})}if(ch(by,'slow'))z.slow=Math.max(z.slow,1.6)}
  const x=o.x;if(x==='burn'||h==='fire'&&chance(.3)){z.burn=3;z.bd=Math.max(z.bd,d*.22)}if(x==='poison'){z.pois=5;z.pd=Math.max(z.pd,d*.16)}if(x==='slow')z.slow=Math.max(z.slow,2.4);if(x==='stick'){z.slow=Math.max(z.slow,4)}if((x==='stun'||o.st)&&chance(z.big?.18:.6))z.stun=Math.max(z.stun,o.st||.8);if(x==='pull'&&!z.big)z.x+=(by.x-z.x)*.12;if(o.kb&&!z.big)z.x+=z.s*o.kb*(z.k==='knight'?.4:1);
  if(z.hp<=0)dieZ(z,by);return dealt}
function dieZ(z,by){if(z.dead)return;z.dead=1;const q=z.k==='boss'?null:FOE[z.k],T=TRAIT[z.tr];G.stats.kills++;let c=q?q.c*(1+G.night*.03):60+G.night*12;c=Math.max(1,Math.round(c*pc('coin')*(chance(.5)?1:.6)));if(by&&by.q==='thrifty')c++;G.coin+=c;const x=(q?q.p*3:60)*Math.pow(1.1,G.night);if(by&&by.lv){gainXp(by,x*.7);by.k=(by.k||0)+1}for(const m of G.men)if(!(m.out>0))gainXp(m,x*.3/G.men.length);tell('zdie',z,c,by);
  if(z.boss){if(B.boss===z)B.boss=null;const first=!G.done['boss'+G.night+G.ng];G.done['boss'+G.night+G.ng]=1;if(first)G.bosses++;tell('bossdie',z.boss);for(const k of['medic']);checkGoal()}
  if(T.die==='spore')POOL.push({x:z.x,w:24,t:4,d:3*dmK(G.night),h:'men',c:'spore'});else if(T.die==='fire')POOL.push({x:z.x,w:18,t:4,d:5*dmK(G.night),h:'men',c:'fire'});else if(T.die==='split'&&!z.small&&!z.boss)for(const a of[-5,5]){const s=spawn('runner','candy',z.s,.5,z.x+a);s.small=1}else if(T.die==='rise'&&!z.rose&&!z.boss&&chance(.35)){const s=spawn(z.k,'bone',z.s,.4,z.x);s.rose=1;s.up=1;s.stun=1.6}}
function hitMan(m,d,src){if(m.out>0)return;const dg=qk(m,'dodge')+ch(m,'dodge');if(dg&&chance(dg)){tell('miss',m);return}let k=1-manDef(m);const A=m.arm?MK[m.arm]:null;if(A&&src&&(A.gd===({fungus:'toxin',ice:'frost',lava:'fire',storm:'shock',star:'holy',clock:'blunt',bone:'cut'})[src.tr]||A.gd==='all'))k*=.6;if(A&&A.gd==='mirror'&&src&&chance(.25))hitZ(src,d,'pierce',m,{quiet:1});if(m.wep&&MK[m.wep].x==='thorn'&&src)hitZ(src,d*.5,'pierce',m,{quiet:1});m.hp-=d*k;m.hit=.12;tell('mhit',m,d*k);
  if(src){const T=TRAIT[src.tr];if(T.chill)m.slow=1.5;if(T.burn)m.burn=2}
  if(m.hp<=0){if(ch(m,'revive')&&!m.rev){m.rev=1;m.hp=manHp(m)*.6;tell('revive',m);return}m.hp=0;m.out=CAMP.clinic.v[G.b.clinic]*42;m.act='down';tell('mdown',m)}}
function hitCore(d){G.core-=d*DIFF[G.diff].d;B.hurtC=.15;if(G.core<=0){G.core=0;nightLost();return true}return false}
function shoot(o){SH.push(o)}
const nearZ=(x,r,f)=>{let b=null,d=r;for(const z of Z){if(z.hp<=0||z.under||f&&!f(z))continue;const q=Math.abs(z.x-x)-(z.big?6:0);if(q<d){d=q;b=z}}return b};
function fire(by,z,C,d,h,x,y){const s=C.sh,o={by,d,h,x:C.x||x};const X=by.x,Y=y??-11;
  if(s==='arrow'||s==='bolt'||s==='shot')shoot({k:s,x:X,y:Y,tx:z.x,ty:z.y-9,v:s==='shot'?420:s==='bolt'?330:250,z,pc:C.pc||1,...o,t:1.6,hitn:[]});
  else if(s==='pel')for(let i=0;i<C.pl;i++)shoot({k:'pel',x:X,y:Y,tx:z.x,ty:z.y-9+rr(-9,7),v:330*rr(.85,1.1),pc:1,...o,t:.34,hitn:[],wild:1});
  else if(s==='rail'){const s_=sgn(z.x-X)||1;let n=C.pc;const L=Z.filter(q=>q.hp>0&&!q.under&&(q.x-X)*s_>0&&Math.abs(q.y-z.y)<26).sort((a,b)=>Math.abs(a.x-X)-Math.abs(b.x-X));tell('rail',X,Y,z.x+s_*30,z.y-10,h);if(!L.includes(z)){L.unshift(z)}for(const q of L){if(n--<=0)break;hitZ(q,d,h,by,{x:o.x})}}
  else if(s==='lob')shoot({k:'lob',x:X,y:Y,x0:X,y0:Y,tx:z.x+z.f*z.v*.5,ty:0,t:0,T:.75,w:C.w,...o});
  else if(s==='spray'){const s_=sgn(z.x-X)||1;tell('spray',X+s_*6,Y+2,s_,C.g,h);let n=5;for(const q of Z)if(q.hp>0&&!q.under&&(q.x-X)*s_>-4&&Math.abs(q.x-X)<C.g+6&&q.y>-30&&n-->0)hitZ(q,d,h,by,{x:o.x,quiet:1})}
  else if(s==='arc'){let from={x:X,y:Y},L=[],cur=z;for(let i=0;i<C.ch&&cur;i++){L.push(cur);tell('arc',from.x,from.y,cur.x,cur.y-9);hitZ(cur,d*Math.pow(.8,i),h,by,{x:o.x});from={x:cur.x,y:cur.y-9};const c0=cur;cur=null;let b=46;for(const q of Z)if(q.hp>0&&!q.under&&!L.includes(q)&&Math.abs(q.x-c0.x)<b){b=Math.abs(q.x-c0.x);cur=q}}}
  else if(s==='ring'){tell('ring',X,0,C.w,h);for(const q of Z)if(q.hp>0&&!q.under&&Math.abs(q.x-X)<C.w)hitZ(q,d,h,by,{x:o.x,st:C.st,kb:2})}}
function boomZ(x,w,d,h,by,ex){tell('zboom',x,w,h);for(const q of Z)if(q.hp>0&&!q.under&&Math.abs(q.x-x)<w&&q.y>-40-w)hitZ(q,d*(1-.45*Math.abs(q.x-x)/w),h,by,{x:ex,kb:3})}
/* ---- the men's turn ---- */
function stepMan(m,dt){m.an+=dt;m.hit=Math.max(0,(m.hit||0)-dt);if(m.out>0){m.out-=dt;m.act='down';if(m.out<=0){m.out=0;m.hp=manHp(m)*.7;m.x=sideOf(m)*20;tell('back',m)}return}
  const C=clsOf(m),w=wepOf(m),mx=manHp(m),s=sideOf(m);m.hp=Math.min(mx,m.hp+dt*((P.mealregen?mx*.012:0)+mx*.0016*((P.regen||0)+(P.all||0))*.1+ch(m,'regen')*mx*.006+(m.arm&&MK[m.arm].gd==='regen'?mx*.006:0)+(G.phase==='day'?mx*(.03+.02*G.b.clinic):0)));
  if(m.burn>0){m.burn-=dt;m.hp=Math.max(1,m.hp-dt*2.2*dmK(G.night))}if(m.stun>0){m.stun-=dt;m.act='stun';return}m.slow=Math.max(0,(m.slow||0)-dt);m.cd-=dt*(m.slow>0?.6:1);
  const home=post(m),far_=FAR.has(w?w.cls:'fist');let gx=home,act='idle';
  if(C.heal){let b=null,v=.97;for(const q of G.men)if(q!==m&&!(q.out>0)&&Math.abs(q.x-m.x)<C.g){const k=q.hp/manHp(q);if(k<v){v=k;b=q}}if(b&&m.cd<=0){m.cd=manRate(m)*1.3;const h=C.heal*Math.pow(1.38,w.s-1)*(1+m.lv*.05);b.hp=Math.min(manHp(b),b.hp+h);tell('mend',m,b);gainXp(m,1.2*Math.pow(1.09,G.night));m.at=.25}}
  else if(C.fix&&m.cd<=0){const k=sideHp(s)/wallMax();if(k<1&&!Z.some(z=>Math.abs(z.x-m.x)<20&&z.hp>0)){m.cd=.9;const v=C.fix*Math.pow(1.42,w.s-1)*(1+m.lv*.05);if(s<0)G.hpL=Math.min(wallMax(),G.hpL+v);else G.hpR=Math.min(wallMax(),G.hpR+v);tell('fix',s);m.at=.25;gx=s*(WALLX-8)}}
  if(G.phase==='night'&&!C.heal){
    if(far_){const z=nearZ(m.x,C.g,z=>z.x*s>-30||Math.abs(z.x-m.x)<60);if(z){m.f=sgn(z.x-m.x)||1;if(m.cd<=0){m.cd=manRate(m);m.at=.2;act='shoot';const n=w&&w.x==='multi'?3:1;if(n>1){const L=Z.filter(q=>q.hp>0&&!q.under&&Math.abs(q.x-m.x)<C.g).slice(0,n);for(const q of L)fire(m,q,C,manDmg(m)*.75,w.h,w.x)}else fire(m,z,C,manDmg(m),w?w.h:'blunt',w&&w.x);tell('fire',m,w)}}}
    else{const z=nearZ(m.x,96,z=>(z.x*s>0||Math.abs(z.x)<WALLX)&&z.y>-30&&Math.abs(z.x)<WALLX+92);if(z){const d=Math.abs(z.x-m.x);m.f=sgn(z.x-m.x)||m.f;if(d<=C.g+(z.big?6:0)){gx=m.x;if(m.cd<=0){m.cd=manRate(m);m.at=.2;const D=manDmg(m),h=w?w.h:'blunt';if(C.sh==='spray')fire(m,z,C,D,h,w.x);else if(C.w)for(const q of Z){if(q.hp>0&&!q.under&&Math.abs(q.x-z.x)<C.w&&q.y>-20)hitZ(q,q===z?D:D*.6,h,m,{x:w.x,kb:C.kb})}else if(C.pc){let n=C.pc+1;for(const q of Z)if(n>0&&q.hp>0&&!q.under&&(q.x-m.x)*m.f>-3&&Math.abs(q.x-m.x)<C.g+6&&q.y>-20){n--;hitZ(q,D,h,m,{x:w.x})}}else hitZ(z,D,h,m,{x:w&&w.x,kb:C.kb});if(C.sh!=='spray')tell('swing',m,w)}}else gx=z.x-sgn(z.x-m.x)*(C.g-2)}}}
  m.at=Math.max(0,(m.at||0)-dt);const dx=gx-m.x;if(Math.abs(dx)>1.5){const v=(G.phase==='day'?30:44)*(m.slow>0?.55:1)*dt;m.x+=clamp(dx,-v,v);m.act='walk';if(!Z.length||Math.abs(dx)>8)m.f=sgn(dx)}else{m.act=act;if(!Z.length)m.f=s}}
/* ---- their turn ---- */
function stepZ(z,dt){const q=z.k==='boss'?z.boss:FOE[z.k],T=TRAIT[z.tr];z.an+=dt;z.hit=Math.max(0,(z.hit||0)-dt);z.at=Math.max(0,(z.at||0)-dt);
  if(z.burn>0){z.burn-=dt;z.hp-=z.bd*harm('fire')*dt*(T.no.fire??1);if(chance(dt*4))tell('ember',z)}if(z.pois>0){z.pois-=dt;z.hp-=z.pd*harm('toxin')*dt*(T.no.toxin??1)}if(T.rg_)z.hp=Math.min(z.mx,z.hp+z.mx*T.rg_*dt);if(z.hp<=0){dieZ(z,null);return}
  if(z.stun>0){z.stun-=dt;z.act='stun';return}let v=z.v;if(z.slow>0){z.slow-=dt;v*=.5-Math.min(.25,(P.slow||0)/100*.5)}if(z.fast>0){z.fast-=dt;v*=1.55}z.cd-=dt*(z.slow>0?.75:1)*(z.fast>0?1.3:1);
  const ax=Math.abs(z.x),s=z.x<0?-1:1;
  if(z.boss)bossTurn(z,dt);if(z.boss&&z.ph&&z.boss.a==='wind')return;
  if(q.aura&&z.cd<0){z.cd=3;tell('scream',z);for(const o of Z)if(Math.abs(o.x-z.x)<q.aura)o.fast=2.6}
  if(q.raise&&(z.rt=(z.rt||4)-dt)<0){z.rt=7;const o=spawn('walker',z.tr,z.s,.8,z.x+rr(-16,16));o.up=1;tell('rise',o.x)}
  if(T.blink&&(z.bt=(z.bt??rr(2,5))-dt)<0){z.bt=rr(4,7);if(ax>WALLX+50){tell('puff2',z.x,-8,T.gl);z.x-=s*34;tell('puff2',z.x,-8,T.gl)}}
  if(z.up>0){z.up-=dt;z.act='rise';return}
  if(z.under){z.x-=s*v*dt;if(ax<WALLX-34){z.under=0;z.up=.7;tell('rise',z.x)}else if(chance(dt*6))tell('dirt',z.x);return}
  if(q.fly){let m=null,b=1e9;for(const o of G.men)if(!(o.out>0)&&FAR.has(o.wep?MK[o.wep].cls:'')&&Math.abs(o.x-z.x)<b){b=Math.abs(o.x-z.x);m=o}const tx=m?m.x:0,ty=m&&b<46?-15:-58,dx=tx-z.x;z.f=sgn(dx)||1;if(Math.abs(dx)>4)z.x+=clamp(dx,-v*dt,v*dt);z.y+=clamp(ty-z.y,-60*dt,60*dt);if(Math.abs(dx)<11&&z.y>-22&&z.cd<0){z.cd=q.r;z.y=-46;if(m)hitMan(m,z.d,z);else if(hitCore(z.d))return}z.act='fly';return}
  if(z.air){z.vy+=260*dt;z.y+=z.vy*dt;z.x-=z.s*58*dt;if(z.y>=0){z.y=0;z.air=0}return}
  // whom does he reach
  let tm=null,bd=(q.g||z.boss&&20)+(z.big?8:2);for(const m of G.men)if(!(m.out>0)){const d=Math.abs(m.x-z.x);const taunt=m.wep&&MK[m.wep].cls==='shield'?6:0;if(d-taunt<bd){bd=d-taunt;tm=m}}
  const wall_=sideHp(s)>0&&ax>WALLX-4&&ax<WALLX+(q.sh&&q.g?q.g*.55:12+(z.big?6:0)),core=ax<24+(z.big?8:0);
  if(q.ram&&wall_)tm=null;
  if(tm||wall_||core){z.act='hit';z.f=tm?sgn(tm.x-z.x)||z.f:-s;
    if(q.leap&&wall_&&!tm&&!z.lept){z.lept=1;z.air=1;z.vy=-118;return}
    if(z.cd<0){z.cd=q.r>5?.01:q.r;z.at=.25;
      if(q.boom){boomZ(z.x,10,z.mx*.2,'blast');for(const m of G.men)if(Math.abs(m.x-z.x)<q.boom)hitMan(m,z.d,z);if(wall_)hitWall(s,z.d*1.5);tell('zboom',z.x,q.boom,'blast');z.hp=0;dieZ(z,null);return}
      if(q.sh){shoot({k:q.sh,foe:1,x:z.x,y:-12,x0:z.x,y0:-12,tx:tm?tm.x:wall_?s*WALLX:0,ty:-7,t:0,T:.8,d:z.d,z,tm,wall:!tm&&wall_?s:0,core:!tm&&!wall_});tell('spit',z)}
      else if(tm){hitMan(tm,z.d,z);if(z.boss||q.w)for(const m of G.men)if(m!==tm&&Math.abs(m.x-z.x)<(q.w||18))hitMan(m,z.d*.6,z);if(T.zap)for(const m of G.men)if(m!==tm&&Math.abs(m.x-tm.x)<24){hitMan(m,z.d*.4,z);tell('arc',tm.x,-9,m.x,-9)}tell('zhit',z)}
      else if(wall_){hitWall(s,z.d*(z.boss?1.3:1));tell('zwall',z,s)}else if(hitCore(z.d))return}}
  else{z.act='walk';z.f=-s;z.x-=s*v*dt}}
function bossTurn(z,dt){const b=z.boss;z.sp-=dt;z.mir=Math.max(0,(z.mir||0)-dt);const a=b.a==='all'?['graves','bell','charge','mirror','flood','cannon'][z.an/8%6|0]:b.a,s=z.x<0?-1:1,men=G.men.filter(m=>!(m.out>0));
  if(a==='wind'){z.w=(z.w||0)+dt;const c=z.w%15;z.ph=c>9.5?1:0;if(z.ph)z.act='stun';else z.fast=.2;return}
  if(z.ch>0){z.ch-=dt;const nx=z.x-s*92*dt;if(Math.abs(nx)<WALLX+12&&sideHp(s)>0){z.ch=0;hitWall(s,z.d*4);tell('zboom',z.x,24,'blast')}else if(Math.abs(nx)<26)z.ch=0;else{z.x=nx;for(const m of men)if(Math.abs(m.x-z.x)<14&&!(m.kh>0)){m.kh=1;hitMan(m,z.d*.7,z)}}return}for(const m of men)m.kh=0;
  if(a==='split'){const k=z.hp/z.mx;if(k<.66-(z.ph||0)*.33&&z.ph<2){z.ph++;for(const o of[-12,12]){const q=spawn('brute','candy',z.s,.8,z.x+o);q.small=1}tell('scream',z)}return}
  if(z.sp>0)return;z.sp=b.a==='all'?4.5:7.5;
  if(a==='graves'){for(let i=0;i<3;i++){const o=spawn('walker',b.a==='all'?'heart':'',z.s,.7,z.x-s*rr(8,46));o.up=1.1;tell('rise',o.x)}}
  else if(a==='spores')for(let i=0;i<3;i++)POOL.push({x:s*(WALLX+rr(-20,30)),w:22,t:6,d:z.d*.2,h:'men',c:'spore'});
  else if(a==='bell'){tell('ring',z.x,0,150,'frost');for(const m of men)if(Math.abs(m.x-z.x)<150)m.stun=1.7}
  else if(a==='charge'){if(Math.abs(z.x)>WALLX+30)z.ch=3;else z.sp=2;tell('scream',z)}
  else if(a==='cannon'){const tm=pick(men);for(let i=0;i<3;i++)shoot({k:'ball',foe:1,x:z.x,y:-26,x0:z.x,y0:-26,tx:(tm?tm.x:s*WALLX)+rr(-22,22),ty:0,t:-i*.25,T:1.1,d:z.d*.8,z,area:16,core:!tm});tell('spit',z)}
  else if(a==='mirror'){z.mir=3.6;tell('mirror',z)}
  else if(a==='flood'){for(let i=0;i<3;i++)POOL.push({x:z.x-s*(20+i*22),w:16,t:5,d:z.d*.22,h:'men',c:'fire'});spawn('runner','lava',z.s,.8,z.x)}}
/* ---- towers and mortar ---- */
function stepTower(i,dt){const q=G.tw[i];if(!q||i>=twSlots())return;const C=TOW[q.k];q.cd=(q.cd||0)-dt;if(q.cd>0||G.phase!=='night')return;const X=TWX[i],z=nearZ(X,C.g,z=>C.sh!=='ring'||Math.abs(z.x-X)<C.w*.9);if(!z)return;q.cd=C.r;q.at=.2;q.f=sgn(z.x-X)||1;const d=C.d*(1+(q.l-1)*.5)*pc('tower')*(1+G.night*.012);fire({x:X,tower:1},z,C,d,C.h,C.x,C.sh==='spray'?-24:-40);tell('tfire',i,q.k)}
const shellWait=()=>2.6*Math.pow(.84,G.b.mortar);
function mortar(x){if(!G.b.mortar||B.load>0||G.phase!=='night'||!(G.stock[G.sh]>0))return false;G.stock[G.sh]--;B.load=shellWait();G.stats.shells++;const q=MK[G.sh];shoot({k:'mortar',x:0,y:-30,x0:0,y0:-30,tx:clamp(x,-EDGE,EDGE),ty:0,t:0,T:.85,w:q.w*(1+.06*G.b.mortar),d:q.dmg*(1+.22*(G.b.mortar-1)),h:q.h,x_:q.x,sh:G.sh});tell('mortar',G.sh);if(!(G.stock[G.sh]>0)){const n=MKL.find(m=>m.g==='shell'&&G.stock[m.k]>0);if(n)G.sh=n.k}checkGoal();return true}
function stepShots(dt){for(let i=SH.length-1;i>=0;i--){const o=SH[i];
    if(o.k==='arrow'||o.k==='bolt'||o.k==='shot'||o.k==='pel'){o.t-=dt;if(!o.vx){const l=hyp(o.tx-o.x,o.ty-o.y)||1;o.vx=(o.tx-o.x)/l*o.v;o.vy=(o.ty-o.y)/l*o.v}if(o.z&&o.z.hp>0&&!o.hitn.length){const l=hyp(o.z.x-o.x,o.z.y-9-o.y)||1;o.vx=(o.z.x-o.x)/l*o.v;o.vy=(o.z.y-9-o.y)/l*o.v}const px_=o.x;o.x+=o.vx*dt;o.y+=o.vy*dt;let gone=o.t<=0||o.y>1;const lo=Math.min(px_,o.x)-6,hi=Math.max(px_,o.x)+6;
      for(const z of Z){if(gone)break;if(z.hp<=0||z.under||o.hitn.includes(z.id)||z.x<lo-(z.big?6:0)||z.x>hi+(z.big?6:0)||Math.abs(z.y-9-o.y)>(z.big?26:14))continue;if(FOE[z.k]&&FOE[z.k].low&&chance(.25)){o.hitn.push(z.id);continue}if(TRAIT[z.tr].mirror&&o.h==='pierce'&&chance(TRAIT[z.tr].mirror)&&!z.boss){tell('mirror',z);gone=1;break}hitZ(z,o.d,o.h,o.by,{x:o.x_||o.ex,kb:o.k==='pel'?3:0});o.hitn.push(z.id);if(--o.pc<=0)gone=1}
      if(gone)SH.splice(i,1);continue}
    o.t+=dt;if(o.t<0)continue;const k=Math.min(1,o.t/o.T);o.x=lerp(o.x0,o.tx,k);o.y=lerp(o.y0,o.ty,k)-Math.sin(k*Math.PI)*(o.k==='mortar'?120:o.k==='ball'?60:o.foe?22:44);
    if(k>=1){SH.splice(i,1);if(o.foe){if(o.area){tell('zboom',o.x,o.area,'blast');for(const m of G.men)if(Math.abs(m.x-o.x)<o.area)hitMan(m,o.d,o.z);const s=o.x<0?-1:1;if(Math.abs(o.x-s*WALLX)<o.area&&sideHp(s)>0)hitWall(s,o.d);if(o.core&&hitCore(o.d))return}else if(o.tm){if(Math.abs(o.tm.x-o.tx)<16)hitMan(o.tm,o.d,o.z);if(o.k==='hex'&&!(o.tm.out>0))o.tm.slow=2}else if(o.wall){if(sideHp(o.wall)>0)hitWall(o.wall,o.d)}else if(hitCore(o.d))return}
      else{boomZ(o.x,o.w,o.d,o.h,o.by,o.x_||o.ex);if(o.x_==='stick')POOL.push({x:o.x,w:o.w,t:6,d:0,h:'z',c:'syrup'});else if(o.x_==='burn')POOL.push({x:o.x,w:o.w*.8,t:4,d:o.d*.12,h:'z',c:'fire'})}}}}
function stepPools(dt){for(let i=POOL.length-1;i>=0;i--){const p=POOL[i];p.t-=dt;if(p.t<=0){POOL.splice(i,1);continue}if(p.h==='men'){for(const m of G.men)if(!(m.out>0)&&Math.abs(m.x-p.x)<p.w&&!(m.arm&&(p.c==='spore'&&MK[m.arm].gd==='toxin'||p.c==='fire'&&MK[m.arm].gd==='fire'))){m.hp-=p.d*dt*(1-manDef(m));if(m.hp<=0)hitMan(m,1)}}else for(const z of Z)if(z.hp>0&&!z.under&&z.y>-12&&Math.abs(z.x-p.x)<p.w){if(p.c==='syrup')z.slow=Math.max(z.slow,.5);else{z.hp-=p.d*dt*harm('fire')*(TRAIT[z.tr].no.fire??1);if(z.hp<=0)dieZ(z,null)}}}}
function stepBattle(dt){G.tod+=dt;B.load=Math.max(0,B.load-dt);B.hurtL=Math.max(0,B.hurtL-dt);B.hurtR=Math.max(0,B.hurtR-dt);B.hurtC=Math.max(0,B.hurtC-dt);
  if(G.phase==='day'){const k=dt/DAYLEN*1.35;G.hpL=Math.min(wallMax(),G.hpL+wallMax()*k);G.hpR=Math.min(wallMax(),G.hpR+wallMax()*k);G.core=Math.min(coreMax(),G.core+coreMax()*k);for(const m of G.men)stepMan(m,dt);if(SH.length)stepShots(dt);if(G.tod>=DAYLEN&&!G.fl.hold)startNight();return}
  B.t+=dt;while(B.q.length&&B.q[0].t<=B.t&&Z.length<70){const q=B.q.shift();if(q.boss)spawnBoss(q.boss,q.s);else spawn(q.k,q.tr,q.s,q.m)}
  for(const m of G.men)stepMan(m,dt);for(let i=0;i<6;i++)stepTower(i,dt);for(const z of[...Z]){if(G.phase!=='night')return;if(z.hp>0)stepZ(z,dt)}if(G.phase!=='night')return;stepShots(dt);if(G.phase!=='night')return;stepPools(dt);
  for(let i=Z.length-1;i>=0;i--)if(Z[i].hp<=0){dieZ(Z[i],null);Z.splice(i,1)}
  if(!B.q.length&&!Z.length)B.end=(B.end||0)+dt;else B.end=0;if(B.end>1.6||B.t>B.len+150&&!B.boss)dawn()}
/** One step of everything. */
function stepAll(dt){G.stats.time+=dt;stepMine(dt);stepWork(dt);stepBattle(dt)}
