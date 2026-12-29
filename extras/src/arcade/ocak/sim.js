'use strict';
/* The Last Hearth: the rules of a run, without a picture or a sound. sim.step(dt) moves the night on; what the eye and ear should know is left in G.ev.
   When something has to be chosen G.ask is set and the night waits. Bots play it in _test/bots.js. */
const TAU=Math.PI*2,clamp=(v,a,b)=>v<a?a:v>b?b:v,hyp=Math.hypot;
const MAXF=420,GC=40,GN=44,CELL=40;
const foeHp=m=>1+.27*m+.049*m*m+(m>20?Math.pow(m-20,2)*.5:0);
const need=l=>l<20?5+(l-1)*7:l<40?140+(l-20)*14:420+(l-40)*32;
function Sim(o){
  /* o: hero, map, len (minutes), upg {id:n}, have {w:Set,c:Set}, cups (bool), curse, hyper, endless, seed, daily, vw, vh */
  const map=MAP[o.map],hero=HERO[o.hero],mapi=MAPL.indexOf(o.map);
  let rs=(o.seed||1)>>>0;const R=()=>{rs=rs+0x6D2B79F5|0;let t=Math.imul(rs^rs>>>15,1|rs);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296},ri=n=>R()*n|0,pick=a=>a[ri(a.length)];
  const G={o,map,t:0,x:0,y:0,fx:1,fy:0,dir:1,mv:0,vx:0,vy:0,hp:100,lvl:1,xp:0,need:need(1),gold:0,kills:0,vw:o.vw||270,vh:o.vh||560,w:[],c:[],cups:[],ban:{},rr:0,sk:0,bn:0,rv:0,foes:[],ps:[],zs:[],es:[],hz:[],gems:[],items:[],marks:[],lights:[],fxs:[],ev:[],ask:null,over:null,win:0,slow:0,inv:0,froz:0,sh:0,sht:0,shake:0,by:{},boss:null,secret:0,smin:0,elites:0,evos:[],hurtN:0,bread:0,chests:0,brk:0,asked:0,coinT:0,packN:0,ms:0,dist:0,stat:{},ender:0,pend:0,still:0,follow:null,tm:{moon:0,sun:0,ship:0,haz:12,wind:20,lamp:0},mt:{},ph:0,dice:{}};
  const S=G.stat,seed=mapi*977+13;
  const ev=(...a)=>{if(G.ev.length<260)G.ev.push(a)};
  const has=k=>G.sp[k];
  /* ---- what the hero can do ---- */
  function recalc(){const s={mi:1,ar:1,ps:1,du:1,cd:0,am:0,mv:1,mg:1,lu:1,gr:1,gd:1,cu:1,hp:100,hpm:1,ht:0,rg:0,rv:0,cr:0,kb:1,th:0,sh:0,rr:0,sk:0,bn:0};
    const add=(q,n=1)=>{for(const k in q)s[k]+=q[k]*n};add(hero.st);G.sp={};
    for(const u of UPG){const n=o.upg&&o.upg[u[0]]||0;if(n&&!(o.upgoff&&o.upgoff[u[0]]))s[u[3]]+=u[4]*n}
    if(hero.sp){const q=hero.sp;G.sp[q[0]]=q;if(q[0]==='lvl'){const n=Math.floor(G.lvl/q[1]);for(const k in q[2])s[k]+=Math.min(q[3]??9,q[2][k]*n)}if(q[0]==='kills')s.hp+=Math.min(q[2],Math.floor(G.kills/q[1]));if(q[0]==='time'&&G.t>q[1])add(q[2])}
    for(const c of G.c)add(CHM[c.id].st,c.lv);for(const u of G.cups){add(CUP[u].st);if(CUP[u].sp)G.sp[CUP[u].sp]=G.sp[CUP[u].sp]||[CUP[u].sp,2]}
    add(G.dice);s.cu+=(o.curse||0)*.11+(o.hyper?.08:0);s.cd=Math.min(.62,s.cd);s.am=Math.floor(s.am+1e-6);s.mi=Math.max(.2,s.mi);
    const was=S.max||0;s.max=Math.max(20,Math.round(s.hp*s.hpm));for(const k in s)S[k]=s[k];if(was&&S.max>was)G.hp+=S.max-was;G.hp=Math.min(G.hp,S.max);
    const rv=Math.floor(S.rv+1e-6);if(rv>(G.rvs||0)){G.rv+=rv-(G.rvs||0);G.rvs=rv}for(const k of['rr','sk','bn'])if(S[k]>(G['g'+k]||0)){G[k]+=S[k]-(G['g'+k]||0);G['g'+k]=S[k]}
    for(const w of G.w)wstat(w)}
  function wstat(w){const d=WPN[w.id],b={...d.b};for(let i=0;i<w.lv-1&&i<7;i++)for(const k in d.lv[i])b[k]+=d.lv[i][k];if(w.evo)for(const k in d.ev)b[k]=k==='ar'||k==='sp'?Math.max(b[k],d.ev[k]):d.ev[k];
    w.s={dm:b.dm*S.mi,cd:Math.max(b.cd?.07:0,b.cd*(1-S.cd)),n:Math.round(b.n+S.am*(d.beh==='sweep'||d.beh==='beam'||d.beh==='ring'||d.beh==='frost'||d.beh==='aura'||d.beh==='trail'?0:1)),ar:b.ar*S.ar,sp:b.sp*S.ps,du:b.du*S.du,pi:b.pi,kb:b.kb*(b.kb>0?S.kb:1)}}
  const addW=id=>{const w={id,lv:1,t:.3,evo:0,dmg:0,at:G.t,q:0,qt:0,pets:[],a:0};G.w.push(w);return w};
  /* ---- foes ---- */
  let uid=1;
  function spawn(id,x,y,k={}){if(G.foes.length>=MAXF&&!k.el&&!k.boss)return null;const m=MON[id],wm=G.wm,hpS=foeHp(wm)*map.hp*(1+(S.cu-1)*.9),el=k.el,sz=k.sz||(el?1.45:1);
    const f={id,m,u:uid++,x,y,hp:0,mh:0,s:m.s*(1+(S.cu-1)*.35)*(o.hyper?1.3:1)*(.92+R()*.16)*(el?1.08:1)*(1+Math.min(.18,wm*.009)),d:m.d*.7*(1+wm*.062)*(1+(S.cu-1)*.5)*(el?1.5:1),r:m.r*sz*.92,sz,el:el||0,boss:m.boss?1:0,ph:R()*4,face:1,vx:0,vy:0,kx:0,ky:0,fl:0,fz:0,sl:0,ac:0,q:R()*2+1,st:0,hc:[0,0,0,0,0,0,0,0,0],lx:0,ly:0,air:m.air||m.a==='fly'||m.a==='sway'||0,line:k.line||0,ttl:k.ttl||0,kr:m.boss?.04:el?.2:1/Math.max(1,m.t*.55),n:0,ven:0};
    f.mh=f.hp=m.boss?(m.ender?6e5*(1+(S.mi-1)*.5):m.t*10*hpS*(k.half||1)*(.6+G.lvl*.013)):m.t*10*hpS*(el?9+wm*.7:1);if(k.line){f.vx=k.vx;f.vy=k.vy;f.s=hyp(k.vx,k.vy)}G.foes.push(f);return f}
  const inside=(x,y,p=10)=>(!map.bx||Math.abs(x)<map.bx-p)&&(!map.by||Math.abs(y)<map.by-p);
  function edge(p=26){const hw=G.vw/2+p,hh=G.vh/2+p;for(let i=0;i<14;i++){const a=R()*TAU,c=Math.cos(a),s=Math.sin(a),k=Math.min(hw/Math.abs(c||1e-6),hh/Math.abs(s||1e-6)),x=G.x+c*k,y=G.y+s*k;if(inside(x,y))return[x,y]}const a=R()*TAU;return[clamp(G.x+Math.cos(a)*hw,-(map.bx||1e9)+20,(map.bx||1e9)-20),clamp(G.y+Math.sin(a)*hh,-(map.by||1e9)+20,(map.by||1e9)-20)]}
  /* the waves of a minute: a window of three or four kinds that slides through the map's list, now and then with a leap ahead */
  function wave(m){const l=map.foes,n=l.length,c=Math.min(1,m/18)*(n-2.2);const a=[];for(let i=0;i<3;i++){const q=clamp(Math.round(c-1+i),0,n-1);if(!a.includes(q))a.push(q)}if(m%4===3&&m<17)a.push(clamp(Math.round(c+2),0,n-1));if(m%5===2)return[l[a[0]],l[a[a.length-1]]];return a.map(i=>l[i])}
  const target=m=>Math.min(o.lite?230:340,(14+m*11.5+m*m*.22)*map.den*(1+(S.cu-1)*.8)*(o.hyper?1.25:1));
  function events(m){/* what comes with the stroke of the minute */
    const sw=m>12?map.foes[Math.min(map.foes.length-1,4+(m>>2))]:map.sw;
    if(m>=2&&m%3===2)swarm(MON[map.sw].t<2?map.sw:sw,14+m*2,m);if(m>=4&&m%5===4)ring(m>12?map.foes[(map.foes.length*.55)|0]:map.ri,18+m*2);
    if(m>=1&&m%2===1&&m!==17){elite(m)}
    if(m===10)bossIn(mapi%2?'tepegoz':'gulyabani',.42);if(m===17)bossIn(map.boss,1);
    if(m>20&&m%5===0)bossIn(pick(MONL.filter(i=>MON[i].boss&&!MON[i].ender)),1)}
  function elite(m){const l=map.foes,i=clamp(Math.round(Math.min(1,m/18)*(l.length-2))+1,0,l.length-1),[x,y]=edge(30);if(spawn(l[i],x,y,{el:1}))ev('elite',l[i]);G.elites++}
  function bossIn(id,half){const[x,y]=edge(50),f=spawn(id,x,y,{half});if(f){f.q=3;G.boss=f.u;ev('boss',id)}}
  function swarm(id,n,m){const a=R()*TAU,d=Math.max(G.vw,G.vh)*.62+40,sp=MON[id].s*1.35+20,cx=G.x+Math.cos(a)*d,cy=G.y+Math.sin(a)*d,vx=-Math.cos(a)*sp,vy=-Math.sin(a)*sp;for(let i=0;i<n;i++)spawn(id,cx+(R()-.5)*130,cy+(R()-.5)*130,{line:1,vx,vy,ttl:(d*2.4)/sp})}
  function ring(id,n){const rx=Math.max(150,G.vw*.56),ry=Math.max(150,G.vh*.42),t=MON[id];for(let i=0;i<n;i++){const a=i/n*TAU,x=G.x+Math.cos(a)*rx,y=G.y+Math.sin(a)*ry;if(!inside(x,y))continue;const f=spawn(id,x,y,{ttl:26});if(f){f.s*=.42;f.hp=f.mh*=1.6;f.kr*=.3}}ev('ring')}
  /* ---- grid ---- */
  const head=new Int32Array(GN*GN),nxt=new Int32Array(MAXF+80),near=[];let gx=0,gy=0;
  function grid(){head.fill(-1);gx=G.x-GN*CELL/2;gy=G.y-GN*CELL/2;for(let i=0;i<G.foes.length;i++){const f=G.foes[i],a=clamp((f.x-gx)/CELL|0,0,GN-1),b=clamp((f.y-gy)/CELL|0,0,GN-1),k=b*GN+a;f.gi=k;nxt[i]=head[k];head[k]=i}}
  /** All that touch a round spot, into near; feet stand at y, bodies a little above it. */
  function hits(x,y,r){near.length=0;const p=r+24,a0=clamp((x-p-gx)/CELL|0,0,GN-1),a1=clamp((x+p-gx)/CELL|0,0,GN-1),b0=clamp((y-p-gy)/CELL|0,0,GN-1),b1=clamp((y+p+10-gy)/CELL|0,0,GN-1);for(let b=b0;b<=b1;b++)for(let a=a0;a<=a1;a++)for(let i=head[b*GN+a];i>=0;i=nxt[i]){const f=G.foes[i];if(f.hp<=0)continue;const dx=f.x-x,dy=f.y-f.r*.7-y,q=r+f.r;if(dx*dx+dy*dy<q*q)near.push(f)}return near}
  const seen=(f,p=0)=>Math.abs(f.x-G.x)<G.vw/2+p&&Math.abs(f.y-G.y)<G.vh/2+p;
  function closest(x,y,d=1e9,skip){let b=null,m=d*d;for(const f of G.foes){if(f.hp<=0||skip&&skip.includes(f.u)||!seen(f,8))continue;const q=(f.x-x)**2+(f.y-y)**2;if(q<m){m=q;b=f}}return b}
  /** Where a cry, a rope or steam goes: at the nearest, or the way one walks. */
  const aim=()=>{const f=closest(G.x,G.y,170);return f?Math.atan2(f.y-f.r*.6-G.y+8,f.x-G.x):Math.atan2(G.fy,G.fx)};
  const ahead=()=>{const l=hyp(G.fx,G.fy)||1,c=G.fx/l,q=G.fy/l;for(const f of G.foes){const x=f.x-G.x,y=f.y-G.y,d=x*c+y*q;if(f.hp>0&&d>0&&d<190&&Math.abs(y*c-x*q)<d*.4+14)return Math.atan2(G.fy,G.fx)}return aim()};
  const inView=()=>{const l=[];for(const f of G.foes)if(f.hp>0&&seen(f,-4))l.push(f);return l};
  /* ---- blows ---- */
  function hurt(f,dm,w,kx=0,ky=0,o2={}){if(f.hp<=0)return;let d=dm*(.88+R()*.24),cr=0;if(!o2.raw){if(R()<S.cr+(o2.cr||0)){d*=2;cr=1}if(has('low')&&G.hp<S.max/2)d*=1+G.sp.low[1];if(has('run'))d*=1+G.sp.run[1]*clamp(G.mv*(S.mv),0,1.6);if(has('still')&&G.still>.35)d*=1+G.sp.still[1];if(has('cold')&&(f.fz>0||f.sl>0))d*=1+G.sp.cold[1];if(has('air')&&f.air)d*=1+G.sp.air[1];if(has('far'))d*=1+G.sp.far[1]*Math.min(1.5,hyp(f.x-G.x,f.y-G.y)/130);if(has('pack'))d*=1+Math.min(.4,Math.floor(G.kills/100)*.01)}
    if(f.m.arm)d=Math.max(d*.3,d-f.m.arm*2*(1+G.wm*.1));if(f.m.ender)d=Math.min(d,f.mh*.002+d*.12);
    f.hp-=d;f.fl=.1;if(w)w.dmg+=Math.min(d,f.hp+d);G.by.all=(G.by.all||0)+1;if(has('slow'))f.sl=Math.max(f.sl,1.2);if(has('venom')&&!o2.raw&&!f.ven){f.ven=1;f.vd=d*.45}
    if(kx||ky){const k=f.kr*62;f.kx+=kx*k;f.ky+=ky*k}ev('n',f.x+(R()-.5)*8,f.y-f.m.h*.6*f.sz,Math.round(d),cr);if(f.hp<=0)die(f,w)}
  function die(f,w){if(f.dead)return;f.dead=1;G.kills++;G.by[f.id]=(G.by[f.id]||0)+1;ev('die',f.x,f.y,f.id,f.face,f.sz,f.el||f.boss);const m=f.m;
    if(f.boss){G.boss=null;if(m.ender){G.ender=2;ev('ender')}else{item('chest',f.x,f.y,f.sz>1.2||G.wm>16?3:2);for(let i=0;i<8;i++)item('coin',f.x+(R()-.5)*60,f.y+(R()-.5)*50,5);gem(f.x,f.y,60+G.wm*4)}(G.bosses||(G.bosses={}))[f.id]=1}
    else if(f.el){item('chest',f.x,f.y,1);gem(f.x,f.y,12+G.wm)}
    else{const g=m.g;if(R()<.94)gem(f.x,f.y,g===1?(G.wm>8&&R()<.3?2:1):g===2?3:8);if(R()<.012*S.lu)item('coin',f.x,f.y,1)}
    if(m.split&&!f.ttl)for(let i=0;i<(m.split==='narcik'?4:2);i++)spawn(m.split,f.x+(i-.5)*10,f.y+(R()-.5)*8);
    if(m.boom)G.hz.push({x:f.x,y:f.y,r:m.boom>1?44:32,t:.55,m:.55,d:f.d*1.3,k:'boom'});
    if(w&&w.evo&&w.id==='tutsu'&&R()<.12)heal(1);if(has('kills')&&G.kills%G.sp.kills[1]===0)recalc()}
  function heal(n){if(G.hp<=0)return;const a=Math.min(n,S.max-G.hp);if(a>0){G.hp+=a;if(n>=2)ev('heal',Math.round(a))}}
  function wound(d,f){if(G.inv>0||G.win===2)return;if(S.sh&&G.sh>0){G.sh--;G.inv=.5;G.sht=0;ev('shield');return}let h=S.ht+(has('still')&&G.still>.35?G.sp.still[2]:0);d=Math.max(d*.18,d-h);G.hp-=d;G.hurtN+=d;G.inv=.25;G.shake=Math.min(1,G.shake+.35);ev('hurt',Math.round(d));
    if(G.hp<=0){if(G.rv>0){G.rv--;G.hp=S.max*.5;G.inv=3;ev('revive');blast(G.x,G.y,170,60*foeHp(G.wm)*.5,null,2)}else{G.hp=0;finish()}}}
  function finish(){if(G.over)return;G.over={win:G.win>0,t:G.t};ev(G.win?'won':'lost')}
  function blast(x,y,r,d,w,kb=1,o2){const l=hits(x,y,r).slice();for(const f of l){const a=Math.atan2(f.y-y,f.x-x);hurt(f,d,w,Math.cos(a)*kb,Math.sin(a)*kb,o2)}return l.length}
  /* ---- what lies on the ground ---- */
  function gem(x,y,v){if(G.gems.length>260){let b=G.gems[ri(G.gems.length)];b.v+=v;return}G.gems.push({x:x+(R()-.5)*6,y:y+(R()-.5)*6,v,s:0,p:R()*6})}
  function item(k,x,y,v=1){if(!inside(x,y,16)){x=clamp(x,-(map.bx||1e9)+24,(map.bx||1e9)-24);y=clamp(y,-(map.by||1e9)+24,(map.by||1e9)-24)}G.items.push({k,x,y,v,s:0,p:R()*6})}
  function take(k,v,x,y){G.took=k;if(k==='coin'||k==='bag'||k==='pot'){gold(k==='coin'?v:k==='bag'?10:50);ev('coin',x,y)}
    else if(k==='bread'){G.bread++;heal((G.sp.bread?G.sp.bread[1]:1)*30);ev('eat');if(has('roar')){ev('roar');blast(G.x,G.y,120,40*S.mi*foeHp(G.wm)*.6,null,3)}}
    else if(k==='pull'){for(const g of G.gems)g.s=1;ev('pull')}
    else if(k==='bomb'){ev('bomb');for(const f of G.foes)if(seen(f,20)&&!f.boss)hurt(f,f.el?f.mh*.25:70*foeHp(G.wm),null,0,0,{raw:1})}
    else if(k==='frost'){G.froz=6;ev('freeze')}else if(k==='breath'){G.breath=9;ev('breath')}
    else if(k==='dice'){G.rr++;ev('coin',x,y)}
    else if(k==='chest'){G.chests++;openChest(v)}}
  function gold(n){n*=S.gd*map.gold*(o.hyper?1.4:1)*(1+(o.curse||0)*.15);G.gold+=n;if(has('tea')){G.coinT+=n;while(G.coinT>=G.sp.tea[1]){G.coinT-=G.sp.tea[1];heal(G.sp.tea[2])}}}
  function addXp(v){G.xp+=v*S.gr*(o.len<20?1.9:1)*1.0;if(has('fish')&&++G.packN%8===0)gold(1);while(G.xp>=G.need){G.xp-=G.need;G.lvl++;G.need=need(G.lvl);G.pend++;ev('level');if(has('seed')){for(let i=0;i<14;i++){const a=i/14*TAU;shot({b:'lin',x:G.x,y:G.y-8,vx:Math.cos(a)*170,vy:Math.sin(a)*170,s:'seed',d:14*S.mi*foeHp(G.wm)*.6,pi:4,r:5,l:1.2,kb:.6})}}if(has('dice')&&G.lvl%G.sp.dice[1]===0){const k=pick(['mi','ar','cd','mv','gr','lu','cr']);G.dice[k]=(G.dice[k]||0)+({cd:.03,cr:.03}[k]||.07);ev('dice',k)}}
    if(has('lvl')||has('dice'))recalc()}
  /* ---- choosing ---- */
  const lvOf=(l,id)=>{const e=l.find(q=>q.id===id);return e?e.lv:0};
  function options(){const c=[],lk=S.lu;for(const w of G.w)if(!w.evo&&w.lv<8)c.push({k:'w',id:w.id,lv:w.lv+1,wt:2.1});for(const q of G.c)if(q.lv<5)c.push({k:'c',id:q.id,lv:q.lv+1,wt:1.5});
    if(G.w.length<6)for(const id of WPNL)if(o.have.w.has(id)&&!G.w.some(w=>w.id===id)&&!G.ban[id])c.push({k:'w',id,lv:1,wt:.72});
    if(G.c.length<6)for(const id of CHML)if(o.have.c.has(id)&&!G.c.some(w=>w.id===id)&&!G.ban[id])c.push({k:'c',id,lv:1,wt:G.w.some(w=>WPN[w.id].ch===id)?1.25:.62});
    const out=[],n=3+(R()<(lk-1)*.55+.06?1:0);while(out.length<n&&c.length){let s=0;for(const q of c)s+=q.wt;let r=R()*s,i=0;while(i<c.length-1&&(r-=c[i].wt)>0)i++;out.push(c.splice(i,1)[0])}
    if(!out.length)out.push({k:'g',id:'gold',lv:0},{k:'g',id:'bread',lv:0});return out}
  function askLevel(){const l=options();if(l[0].k==='g'){/* nothing left to learn: no question, a little gold and life */G.pend--;gold(15);heal(12);return}G.ask={k:'level',opts:l}}
  function gain(q){if(q.k==='w'){const w=G.w.find(w=>w.id===q.id);if(w)w.lv++;else addW(q.id)}else if(q.k==='c'){const c=G.c.find(c=>c.id===q.id);if(c)c.lv++;else G.c.push({id:q.id,lv:1})}else if(q.id==='gold')gold(25);else heal(30);recalc()}
  const ripe=()=>G.w.find(w=>w.lv>=8&&!w.evo&&G.c.some(c=>c.id===WPN[w.id].ch));
  function openChest(v){const n=(v>=3?5:v===2?3:R()<.03*S.lu?5:R()<.13*S.lu?3:1)+(has('key')?2:0)+(has('chest')?1:0),got=[];for(let i=0;i<n;i++){const e=ripe();if(e){e.evo=1;e.t=.2;e.pets=[];e.dv=0;G.evos.push(e.id);got.push({k:'e',id:e.id});recalc();continue}const c=[...G.w.filter(w=>!w.evo&&w.lv<8).map(w=>({k:'w',id:w.id,lv:w.lv+1})),...G.c.filter(q=>q.lv<5).map(q=>({k:'c',id:q.id,lv:q.lv+1}))];if(!c.length){got.push({k:'g',id:'gold',lv:0});gold(25);continue}const q=pick(c);gain(q);got.push(q)}
    const g=Math.round((v*22+R()*30+G.wm*2)*(n>=5?2.4:n>=3?1.6:1));const a=G.gold;gold(g);G.ask={k:'chest',got,gold:Math.round(G.gold-a),n}}
  function choose(i){const a=G.ask;if(!a)return;if(a.k==='level'){if(i==='skip'){if(G.sk<=0)return;G.sk--;G.pend--;G.ask=null}else if(i==='reroll'){if(G.rr<=0)return;G.rr--;a.opts=options();return}else if(typeof i==='string'&&i.startsWith('ban')){const q=a.opts[+i.slice(3)];if(G.bn<=0||!q||q.lv!==1)return;G.bn--;G.ban[q.id]=1;a.opts=options();return}else{gain(a.opts[i]);G.pend--;G.ask=null}}
    else if(a.k==='cup'){G.cups.push(a.opts[i]);G.ask=null;recalc()}else G.ask=null}
  function askCup(){const l=[...o.cupl].filter(u=>!G.cups.includes(u));if(!l.length)return;const out=[];while(out.length<3&&l.length)out.push(l.splice(ri(l.length),1)[0]);G.ask={k:'cup',opts:out}}
  /* ---- shots of the hero ---- */
  function shot(p){if(G.ps.length>420)return p;p.h=[];p.a=p.a??Math.atan2(p.vy||0,p.vx||0);p.t=0;p.pi=p.pi??1;p.kb=p.kb??1;G.ps.push(p);return p}
  const zone=(x,y,r,d,l,w,k,o2)=>{if(G.zs.length<170)G.zs.push({x,y,r,d,l,m:l,w,k,...o2})};
  const fx=(k,x,y,r,l,o2)=>{if(G.fxs.length<120)G.fxs.push({k,x,y,r,l,m:l,...o2})};
  const once=(f,i,s)=>{if(f.hc[i]>G.t)return false;f.hc[i]=G.t+s;return true};
  const thick=()=>{const l=inView();if(!l.length)return null;let b=null,m=-1;for(let i=0;i<9;i++){const f=pick(l),n=hits(f.x,f.y,46).length;if(n>m){m=n;b=f}}return b};
  const FIRE={
    sling(w,s,i){let t=closest(G.x,G.y-8);if(i&&!w.evo){const l=inView().sort((a,b)=>hyp(a.x-G.x,a.y-G.y)-hyp(b.x-G.x,b.y-G.y));t=l[Math.min(i,l.length-1)]||t}if(!t)return 0;const a=Math.atan2(t.y-t.r*.7-(G.y-8),t.x-G.x)+(w.evo?(R()-.5)*.3:0),v=w.evo?250:215;shot({b:'lin',x:G.x,y:G.y-8,vx:Math.cos(a)*v*s.sp,vy:Math.sin(a)*v*s.sp,s:w.evo?'fireball':'coal',d:s.dm,pi:s.pi,r:(w.evo?9:5)*s.ar,l:1.5,kb:.5*s.kb,w,z:s.ar,lit:1})},
    sweep(w,s,i){const d=i%2?-G.dir:G.dir,R0=52*s.ar;if(w.evo){fx('moon',G.x,G.y-8,R0*1.15,.3,{a:0});let n=0;for(const f of hits(G.x,G.y-8,R0*1.15).slice()){const a=Math.atan2(f.y-G.y,f.x-G.x);hurt(f,s.dm,w,Math.cos(a)*s.kb,Math.sin(a)*s.kb);n++}if(n)heal(Math.min(3,n*.25))}else{fx('sweep',G.x+d*6,G.y-8-(i>>1)*8,R0,.22,{d});for(const f of hits(G.x+d*R0*.45,G.y-8-(i>>1)*8,R0*.72).slice())if((f.x-G.x)*d>-8)hurt(f,s.dm,w,d*s.kb,0)}ev('sweep')},
    lob(w,s,i){if(w.evo){const a=i/s.n*TAU+w.a;if(i===s.n-1)w.a+=.4;shot({b:'lin',x:G.x,y:G.y-8,vx:Math.cos(a)*165*s.sp,vy:Math.sin(a)*165*s.sp,s:'bigaxe',spin:11,d:s.dm,pi:99,r:13*s.ar,l:2.6,kb:s.kb,w,z:s.ar*.8})}else shot({b:'lob',x:G.x,y:G.y-10,vx:(G.dir*30+(R()-.5)*120)*s.sp,vy:-(250+R()*50),g:430,s:'axe',spin:12,d:s.dm,pi:s.pi,r:10*s.ar,l:2.6,kb:s.kb,w,z:s.ar});ev('throw')},
    zone(w,s,i){const f=thick()||{x:G.x+(R()-.5)*G.vw*.7,y:G.y+(R()-.5)*G.vh*.5},a=R()*TAU,k=i?30+R()*46:R()*14;zone(f.x+Math.cos(a)*k,f.y+Math.sin(a)*k*.7,30*s.ar,s.dm,s.du,w,'salt',{ht:.45,gr:w.evo?9:0,fo:w.evo?26:0});ev('salt')},
    bolt(w,s,i){const l=inView();if(!l.length)return 0;const f=pick(l);fx('bolt',f.x,f.y,20*s.ar,.22,{se:ri(1e6)});blast(f.x,f.y-6,20*s.ar,s.dm,w,s.kb);if(w.evo)w.re=[...(w.re||[]),{x:f.x,y:f.y,t:.28}];ev('bolt')},
    knife(w,s,i){if(!i)w.ca=ahead();const a=w.ca??0,o1=w.evo?(R()-.5)*22:((i%3)-1)*7,v=300*s.sp;shot({b:'lin',x:G.x-Math.sin(a)*o1,y:G.y-8+Math.cos(a)*o1,vx:Math.cos(a)*v,vy:Math.sin(a)*v,s:'knife',d:s.dm,pi:s.pi,r:5,l:1.3,kb:s.kb,w});if(!w.evo||ri(3)===0)ev('knife')},
    boom(w,s,i){const t=closest(G.x,G.y),a=(t?Math.atan2(t.y-G.y,t.x-G.x):R()*TAU)+(i?(i%2?1:-1)*Math.ceil(i/2)*(w.evo?1.57:.5):0),v=230*s.sp;shot({b:'boom',x:G.x,y:G.y-8,vx:Math.cos(a)*v,vy:Math.sin(a)*v,ax:-Math.cos(a)*250*s.sp,ay:-Math.sin(a)*250*s.sp,s:'crescent',spin:14,d:s.dm,pi:99,r:10*s.ar,l:3.2,kb:s.kb,w,z:s.ar,cr:w.evo?.25:0,re:.5});ev('throw')},
    ring(w,s){fx('ring',G.x,G.y-4,72*s.ar,.34,{});w.rg={x:G.x,y:G.y-4,r:0,m:72*s.ar,u:[]};ev('drum')},
    cone(w,s,i){w.cn=s.du;w.ca=aim();ev('steam')},
    bounce(w,s,i){const a=R()*TAU,v=125*s.sp;shot({b:'bounce',x:G.x,y:G.y-6,vx:Math.cos(a)*v,vy:Math.sin(a)*v,s:'stone',spin:7,d:s.dm,pi:99,r:11*s.ar,l:s.du,kb:s.kb,w,z:s.ar,re:.5});ev('stone')},
    home(w,s,i){const a=R()*TAU;shot({b:'home',x:G.x,y:G.y-10,vx:Math.cos(a)*110,vy:Math.sin(a)*110,s:'charm',v:165*s.sp,d:s.dm,pi:s.pi,r:6,l:3.4,kb:s.kb,w,tu:7,re:.4});ev('paper')},
    frost(w,s){const r=78*s.ar;fx('frost',G.x,G.y-4,r,.5,{});for(const f of hits(G.x,G.y-4,r).slice()){if(!f.boss){f.fz=Math.max(f.fz,s.du*(f.el?.4:1))}else f.sl=Math.max(f.sl,1.5);hurt(f,s.dm,w)}ev('bell')},
    mine(w,s,i){const a=R()*TAU,k=12+R()*26;zone(G.x+Math.cos(a)*k,G.y+Math.sin(a)*k*.7,11,s.dm,s.du,w,'nut',{br:34*s.ar,kb:s.kb,arm_:.35,ev:w.evo});ev('drop')},
    beam(w,s){w.on=s.du;ev('beam')},
    chain(w,s,i){let f=i?pick(inView()):closest(G.x,G.y);if(!f)return 0;let x=G.x,y=G.y-10;const u=[],p=[x,y];for(let j=0;j<s.pi&&f;j++){u.push(f.u);p.push(f.x,f.y-f.r*.7);const d=s.dm*Math.pow(.93,j),q=f;f=closest(f.x,f.y,78*s.ar,u);hurt(q,d,w)}fx('chain',G.x,G.y,0,.2,{p});ev('zap')},
    turret(w,s,i){const a=R()*TAU,k=i?26+R()*36:16;const mx=w.evo?10:6;w.pets.push({x:G.x+Math.cos(a)*k,y:G.y+Math.sin(a)*k*.7,l:s.du,m:s.du,t:.2});if(w.pets.length>mx)w.pets.shift();ev('drop')},
    torn(w,s,i){const a=R()*TAU;shot({b:'torn',x:G.x+Math.cos(a)*30,y:G.y+Math.sin(a)*22,vx:Math.cos(a)*46*s.sp,vy:Math.sin(a)*46*s.sp,s:'whirl',d:s.dm,pi:1e9,r:20*s.ar,l:s.du,kb:0,w,z:s.ar,re:.35,pull:w.evo?90:46});ev('wind')},
    rain(w,s){const f=thick();if(!f)return 0;w.rn=(w.rn||[]);w.rn.push({x:f.x,y:f.y,n:s.n,t:0,r:40*s.ar});ev('rain')},
    wave(w,s,i){if(!i)w.ca=aim();const a=w.ca+(w.evo?i*TAU/4:i*Math.PI),v=175*s.sp;shot({b:'lin',x:G.x,y:G.y-8,vx:Math.cos(a)*v,vy:Math.sin(a)*v,s:'cry',d:s.dm,pi:99,r:17*s.ar,l:.95,kb:s.kb,w,z:s.ar,gw:.8});ev('shout')},
    spear(w,s,i){const l=inView();if(!l.length)return 0;let b=l[0],m=-1;for(const f of l){const d=hyp(f.x-G.x,f.y-G.y)+(f.el||f.boss?400:0)+R()*60;if(d>m){m=d;b=f}}const a=Math.atan2(b.y-b.r*.7-G.y+10,b.x-G.x),v=380*s.sp;shot({b:'lin',x:G.x,y:G.y-10,vx:Math.cos(a)*v,vy:Math.sin(a)*v,s:w.evo?'skyspear':'javelin',d:s.dm,pi:s.pi,r:8*Math.sqrt(s.ar),l:1.4,kb:s.kb,w,z:s.ar,zap:w.evo});ev('spear')},
    dice(w,s,i){const f=i?pick(inView()):closest(G.x,G.y);if(!f)return 0;const a=Math.atan2(f.y-G.y,f.x-G.x);shot({b:'dice',x:G.x,y:G.y-8,vx:Math.cos(a)*220,vy:Math.sin(a)*220,s:'bonedie',spin:13,v:220*s.sp,d:s.dm,pi:s.pi,r:6,l:3,kb:s.kb,w,to:f.u});ev('dicer')},
    bees(w,s,i){const a=R()*TAU;shot({b:'home',x:G.x,y:G.y-12,vx:Math.cos(a)*90,vy:Math.sin(a)*90,s:w.evo&&i===0?'queen':'bee',v:(130+R()*40)*s.sp,d:s.dm*(w.evo&&i===0?4:1),pi:s.pi,r:5,l:s.du,kb:s.kb,w,tu:9,re:.5});if(!i)ev('bees')},
    whip(w,s,i){const L=118*s.ar,base=i?w.ca:(w.ca=aim()),a=w.evo?base+i/s.n*TAU:base+(i%2?Math.PI:0)+(i>1?.5:0);fx('whip',G.x,G.y-8,L,.24,{a});const c=Math.cos(a),q=Math.sin(a);for(const f of hits(G.x+c*L/2,G.y-8+q*L/2,L/2+6).slice()){const dx=f.x-G.x,dy=f.y-f.r*.6-G.y+8,al=dx*c+dy*q,pe=Math.abs(-dx*q+dy*c);if(al>0&&al<L+f.r&&pe<11+f.r){hurt(f,s.dm,w,-c*1.5*Math.min(1,al/60),-q*1.5*Math.min(1,al/60));if(!f.boss)f.fz=Math.max(f.fz,f.el?.25:.65)}}ev('whip')},
    seed(w,s,i){const t=pick(inView())||{x:G.x+(R()-.5)*160,y:G.y+(R()-.5)*160},d=hyp(t.x-G.x,t.y-G.y),T=.55;shot({b:'fruit',x:G.x,y:G.y-8,vx:(t.x-G.x)/T,vy:(t.y-G.y)/T-140*T*1,g:280,s:'fruitp',spin:6,d:s.dm*2,pi:99,r:7,l:T,kb:s.kb,w,ns:w.evo?12:8,sd:s.dm,sp_:s.pi,again:w.evo});ev('throw')}};
  /* ---- weapons that live by themselves ---- */
  const TICK={
    orbit(w,s,dt,i){if(w.evo||w.on>0){if(!w.evo)w.on-=dt;const n=s.n,r=46*Math.sqrt(s.ar)*(w.evo?1.15:1);w.a+=dt*2.7*s.sp;for(let j=0;j<n;j++){const a=w.a+j/n*TAU,x=G.x+Math.cos(a)*r,y=G.y-8+Math.sin(a)*r*.86;for(const f of hits(x,y,8*s.ar).slice())if(once(f,i,.42/Math.max(1,Math.sqrt(s.sp)))){const b=Math.atan2(f.y-G.y,f.x-G.x);hurt(f,s.dm,w,Math.cos(b)*s.kb,Math.sin(b)*s.kb)}}}else{w.t-=dt;if(w.t<=0){w.on=s.du;w.t=s.cd;ev('bead')}}},
    aura(w,s,dt,i){const r=36*s.ar;for(const f of hits(G.x,G.y-6,r).slice())if(once(f,i,s.cd)){const a=Math.atan2(f.y-G.y,f.x-G.x);hurt(f,s.dm,w,Math.cos(a)*s.kb*.45,Math.sin(a)*s.kb*.45)}},
    wolf(w,s,dt,i){while(w.pets.length<Math.min(9,s.n))w.pets.push({x:G.x+(R()-.5)*30,y:G.y+(R()-.5)*30,t:0,to:0,ph:R()*4,face:1});for(const p of w.pets){p.t-=dt;let f=p.to&&G.foes.find(q=>q.u===p.to&&q.hp>0);if(!f||hyp(f.x-G.x,f.y-G.y)>170){p.to=0;f=null;if(p.t<=0){const l=[];for(const q of G.foes)if(q.hp>0&&hyp(q.x-G.x,q.y-G.y)<135)l.push(q);if(l.length){f=pick(l);p.to=f.u}}}
      let tx=G.x-G.dir*20,ty=G.y+6,v=95;if(f){tx=f.x;ty=f.y;v=190*s.sp}else if(hyp(G.x-p.x,G.y-p.y)>60)v=170*S.mv;const d=hyp(tx-p.x,ty-p.y);if(d>4){p.x+=(tx-p.x)/d*Math.min(d,v*dt);p.y+=(ty-p.y)/d*Math.min(d,v*dt);p.face=tx>p.x?1:-1;p.ph+=dt*(f?14:8)}if(d>420){p.x=G.x;p.y=G.y}
      if(f&&d<f.r+9&&p.t<=0){const a=Math.atan2(f.y-p.y,f.x-p.x);if(w.evo)blast(f.x,f.y-5,16*s.ar,s.dm,w,s.kb);else hurt(f,s.dm,w,Math.cos(a)*s.kb,Math.sin(a)*s.kb);p.t=s.cd;if(R()<.5)p.to=0;if(R()<.25)ev('bite')}}},
    cone(w,s,dt,i){w.t-=dt;if(w.t<=0){FIRE.cone(w,s);w.t=s.cd+s.du}if(w.cn>0){w.cn-=dt;const L=72*s.ar,n=w.evo?4:s.n;if(w.evo)w.ca+=dt*1.6;else w.ca=aim();for(let j=0;j<n;j++){const a=w.ca+j/n*TAU,c=Math.cos(a),q=Math.sin(a);for(const f of hits(G.x+c*L*.55,G.y-8+q*L*.55,L*.52).slice())if(once(f,i,.2)){hurt(f,s.dm,w,c*s.kb*.35,q*s.kb*.35);f.sl=Math.max(f.sl,.8)}if(R()<dt*26)fx('steam',G.x+c*10,G.y-8+q*10,L*.3,.5,{vx:c*L*1.8,vy:q*L*1.8})}}},
    bird(w,s,dt,i){if(w.evo||w.on>0){if(!w.evo)w.on-=dt;w.a+=dt*1.9*s.sp;w.bt=(w.bt||0)-dt;const drop=w.bt<=0;if(drop)w.bt=.17;for(let j=0;j<(w.evo?2:1);j++){const a=w.a+j*Math.PI,x=G.x+Math.cos(a)*78,y=G.y+Math.sin(a)*62;w.pets[j]={x,y:y-30,face:Math.sin(a)>0?-1:1,ph:G.t*9};if(drop){zone(x+(R()-.5)*12,y+(R()-.5)*10,17*s.ar,s.dm,w.evo?1:.45,w,'flame',{ht:.4});if(R()<.3)ev('fire')}}}else{w.pets.length=0;w.t-=dt;if(w.t<=0){w.on=s.du;w.t=s.cd;ev('birdc')}}},
    trail(w,s,dt){w.t-=dt;if(w.t<=0&&G.mv>.1&&hyp(G.x-(w.lx??1e9),G.y-(w.ly??1e9))>13){w.t=s.cd;w.lx=G.x;w.ly=G.y;zone(G.x-G.fx*8,G.y-G.fy*8,12*s.ar,s.dm,s.du,w,'flame',{ht:.38,on:'iz'})}},
    beam(w,s,dt,i){if(w.evo||w.on>0){if(!w.evo)w.on-=dt;w.a+=dt*1.5;const L=104*s.ar;for(let j=0;j<s.n;j++){const a=w.a+j/s.n*TAU,c=Math.cos(a),q=Math.sin(a);for(const f of hits(G.x+c*L/2,G.y-8+q*L/2,L/2+4).slice()){const dx=f.x-G.x,dy=f.y-f.r*.6-G.y+8,al=dx*c+dy*q;if(al>0&&al<L+f.r&&Math.abs(-dx*q+dy*c)<6+f.r&&once(f,i,.24))hurt(f,s.dm,w,c*s.kb*.4,q*s.kb*.4)}}}else{w.t-=dt;if(w.t<=0){FIRE.beam(w,s);w.t=s.cd}}},
    turret(w,s,dt){for(const p of w.pets){p.l-=dt;p.t-=dt;if(p.t<=0){let b=null,m=150*150;for(const f of G.foes){const q=(f.x-p.x)**2+(f.y-p.y)**2;if(q<m&&f.hp>0){m=q;b=f}}if(b){p.t=.62/s.sp;const a=Math.atan2(b.y-b.r*.7-p.y+16,b.x-p.x);p.face=b.x>p.x?1:-1;shot({b:'lin',x:p.x,y:p.y-16,vx:Math.cos(a)*230,vy:Math.sin(a)*230,s:'straw',d:s.dm,pi:s.pi,r:5,l:.8,kb:s.kb,w})}else p.t=.15}}w.pets=w.pets.filter(p=>p.l>0)},
    pupp(w,s,dt,i){while(w.pets.length<Math.min(5,s.n))w.pets.push({x:G.x,y:G.y,t:.3,ph:0,face:1,at:0});w.pets.forEach((p,j)=>{p.t-=dt;p.at-=dt;let f=null,m=1e9;for(const q of G.foes){if(q.hp<=0)continue;const d=hyp(q.x-G.x,q.y-G.y);if(d>120)continue;const e=hyp(q.x-p.x,q.y-p.y)-(q.el||q.boss?60:0)+((q.u+j)%3)*22;if(e<m){m=e;f=q}}const a=j/w.pets.length*TAU+G.t*.8,tx=f?f.x:G.x+Math.cos(a)*34,ty=f?f.y:G.y+Math.sin(a)*26,d=hyp(tx-p.x,ty-p.y),v=f?150:120*S.mv;if(d>(f?14:4)){p.x+=(tx-p.x)/d*Math.min(d,v*dt);p.y+=(ty-p.y)/d*Math.min(d,v*dt);p.ph+=dt*9}if(Math.abs(tx-p.x)>2)p.face=tx>p.x?1:-1;if(d>400){p.x=G.x;p.y=G.y}if(f&&d<30&&p.t<=0){p.t=s.cd;p.at=.2;fx('dark',p.x+p.face*12,p.y-8,26*s.ar,.2,{d:p.face});for(const q of hits(p.x+p.face*12,p.y-8,24*s.ar).slice())hurt(q,s.dm,w,p.face*s.kb*.7,0);ev('puppet')}})}};
  function weapons(dt){G.w.forEach((w,i)=>{const s=w.s,beh=WPN[w.id].beh,tk=TICK[beh];if(tk)tk(w,s,dt,i);
      if(w.rg){const g=w.rg;g.r+=dt*g.m*3.2;for(const f of hits(g.x,g.y,Math.min(g.r,g.m)).slice())if(!g.u.includes(f.u)){g.u.push(f.u);const a=Math.atan2(f.y-g.y,f.x-g.x);hurt(f,s.dm,w,Math.cos(a)*s.kb,Math.sin(a)*s.kb);if(w.evo&&!f.boss)f.fz=Math.max(f.fz,.7)}if(g.r>=g.m)w.rg=null}
      if(w.re){for(const q of w.re){q.t-=dt;if(q.t<=0){fx('bolt',q.x,q.y,20*s.ar,.22,{se:ri(1e6)});blast(q.x,q.y-6,20*s.ar,s.dm*.8,w,s.kb)}}w.re=w.re.filter(q=>q.t>0)}
      if(w.rn){for(const q of w.rn){q.t-=dt;while(q.t<=0&&q.n>0){q.t+=.07;q.n--;const a=R()*TAU,k=Math.sqrt(R())*q.r,x=q.x+Math.cos(a)*k,y=q.y+Math.sin(a)*k*.8;fx('arrow',x,y,12,.3,{});w.dr=(w.dr||[]);w.dr.push({x,y,t:.16})}}w.rn=w.rn.filter(q=>q.n>0)}
      if(w.dr){for(const q of w.dr){q.t-=dt;if(q.t<=0)blast(q.x,q.y-4,13*Math.sqrt(s.ar),s.dm,w,s.kb)}w.dr=w.dr.filter(q=>q.t>0)}
      if(w.q>0){w.qt-=dt;while(w.q>0&&w.qt<=0){FIRE[beh](w,s,w.qn-w.q);w.q--;w.qt+=beh==='bolt'?.07:beh==='sweep'?.13:beh==='bees'?.05:.075}}
      if(FIRE[beh]&&!['cone','beam'].includes(beh)&&s.cd){w.t-=dt;let g=0;while(w.t<=0&&g++<4){w.t+=s.cd;const n=beh==='ring'||beh==='frost'||beh==='rain'?1:s.n;if(FIRE[beh](w,s,0)===0){w.t=Math.min(w.t,.2);break}if(beh==='turret'||beh==='seed'||beh==='torn'||beh==='mine'||beh==='wave'||beh==='whip'&&w.evo||beh==='lob'&&w.evo||beh==='boom'){for(let j=1;j<n;j++)FIRE[beh](w,s,j)}else if(n>1){w.qn=n;w.q=n-1;w.qt=.075}}}});
    if(G.breath>0){G.breath-=dt;G.bt=(G.bt||0)-dt;while(G.bt<=0){G.bt+=.05;const a=Math.atan2(G.fy,G.fx)+(R()-.5)*.8;shot({b:'lin',x:G.x,y:G.y-8,vx:Math.cos(a)*230,vy:Math.sin(a)*230,s:'fireball',d:12*S.mi*foeHp(G.wm)*.5,pi:9,r:9,l:.62,kb:.7,z:.9,lit:1})}}}
  function shots(dt){const ps=G.ps;for(let i=ps.length-1;i>=0;i--){const p=ps[i];p.t+=dt;p.l-=dt;if(p.spin)p.a+=p.spin*dt;
      if(p.b==='lob'||p.b==='fruit')p.vy+=p.g*dt;else if(p.b==='boom'){if(p.t<.9){p.vx+=p.ax*dt;p.vy+=p.ay*dt}else{const a=Math.atan2(G.y-8-p.y,G.x-p.x),v=Math.min(330,hyp(p.vx,p.vy)+320*dt);p.vx=Math.cos(a)*v;p.vy=Math.sin(a)*v;if(hyp(G.x-p.x,G.y-8-p.y)<14)p.l=0}}
      else if(p.b==='bounce'){const hw=G.vw/2-8,hh=G.vh/2-8;let b=0;if(p.x<G.x-hw&&p.vx<0||p.x>G.x+hw&&p.vx>0){p.vx*=-1;b=1}if(p.y<G.y-hh&&p.vy<0||p.y>G.y+hh&&p.vy>0){p.vy*=-1;b=1}if(b){p.h.length=0;ev('stone');if(p.w.evo)for(let j=0;j<5;j++){const a=R()*TAU;shot({b:'lin',x:p.x,y:p.y,vx:Math.cos(a)*170,vy:Math.sin(a)*170,s:'shard',d:p.d*.4,pi:2,r:5,l:.9,kb:.5,w:p.w,spin:9})}}}
      else if(p.b==='home'){let f=p.to&&G.foes.find(q=>q.u===p.to&&q.hp>0&&!(p.last===q.u));if(!f){p.rt=(p.rt||0)-dt;if(p.rt<=0){p.rt=.12;f=closest(p.x,p.y,190,p.last?[p.last]:null);p.to=f?f.u:0}}if(f){const a=Math.atan2(f.y-f.r*.7-p.y,f.x-p.x),k=Math.min(1,p.tu*dt);p.vx+=(Math.cos(a)*p.v-p.vx)*k;p.vy+=(Math.sin(a)*p.v-p.vy)*k}else{const a=G.t*2+i,k=Math.min(1,2*dt);p.vx+=(G.x+Math.cos(a)*40-p.x-p.vx)*k;p.vy+=(G.y-20+Math.sin(a)*30-p.y-p.vy)*k}p.a=Math.atan2(p.vy,p.vx)}
      else if(p.b==='dice'){const f=G.foes.find(q=>q.u===p.to);if(f&&f.hp>0){const a=Math.atan2(f.y-f.r*.7-p.y,f.x-p.x);p.vx=Math.cos(a)*p.v;p.vy=Math.sin(a)*p.v}}
      else if(p.b==='torn'){p.vx+=(R()-.5)*160*dt;p.vy+=(R()-.5)*160*dt;for(const f of hits(p.x,p.y-8,p.r+p.pull).slice())if(!f.boss){const dx=p.x-f.x,dy=p.y-f.y,d=hyp(dx,dy)||1,k=Math.min(d,(f.el?18:58)*dt);f.x+=dx/d*k;f.y+=dy/d*k}}
      if(p.gw)p.gz=1+p.t*p.gw*2;p.x+=p.vx*dt;p.y+=p.vy*dt;
      if(p.b==='fruit'){if(p.l<=0){for(let j=0;j<p.ns;j++){const a=j/p.ns*TAU+R()*.3;shot({b:'lin',x:p.x,y:p.y,vx:Math.cos(a)*165,vy:Math.sin(a)*165,s:'seed',d:p.sd,pi:p.sp_,r:5,l:.75,kb:.5,w:p.w,pop:p.again})}ev('burst',p.x,p.y)}}
      else{const r=p.r*(p.gz||1);for(const f of hits(p.x,p.y,r).slice()){if(p.b==='dice'&&f.u!==p.to)continue;if(p.re){const q=p.h.indexOf(f.u);if(q>=0){if(p.h[q+1]>G.t)continue;p.h[q+1]=G.t+p.re}else p.h.push(f.u,G.t+p.re)}else{if(p.h.includes(f.u))continue;p.h.push(f.u)}
          const v=hyp(p.vx,p.vy)||1;let d=p.d;if(p.b==='dice'){const n=p.w.evo?5+ri(2):1+ri(6);d*=n}const kv=p.b==='torn'?0:p.kb;hurt(f,d,p.w,p.vx/v*kv,p.vy/v*kv,{cr:p.cr});p.last=f.u;p.to=p.b==='home'?0:p.to;
          if(p.zap&&R()<.5){fx('bolt',f.x,f.y,16,.2,{se:ri(1e6)});blast(f.x,f.y,24,p.d*.35,p.w,.2)}
          if(--p.pi<=0){p.l=0;if(p.pop&&R()<.35)for(let j=0;j<4;j++){const a=R()*TAU;shot({b:'lin',x:p.x,y:p.y,vx:Math.cos(a)*150,vy:Math.sin(a)*150,s:'seed',d:p.d*.6,pi:1,r:4,l:.5,kb:.3,w:p.w})}break}
          if(p.b==='dice'){const q=closest(f.x,f.y,130,[f.u]);if(q){p.to=q.u;p.h.length=0}else p.l=0;break}}
        if((p.b==='lin'||p.b==='lob')&&(Math.abs(p.x-G.x)>G.vw/2+60||Math.abs(p.y-G.y)>G.vh/2+90))p.l=0;
        /* light sources break under anything thrown */if(p.l>0)for(const q of G.lights)if(q.hp>0&&Math.abs(q.x-p.x)<9+r*.5&&Math.abs(q.y-9-p.y)<13+r*.5)smash(q)}
      if(p.l<=0){ps[i]=ps[ps.length-1];ps.pop()}}}
  function smash(q){if(q.hp<=0)return;q.hp=0;G.brk++;ev('smash',q.x,q.y);const r=R(),l=S.lu;const hb=has('honey')?2:1;if(r<.1*hb*Math.min(1.6,l))item('bread',q.x,q.y);else if(r<.26)item('bag',q.x,q.y);else if(r<.285)item('pot',q.x,q.y);else if(r<.32)item('pull',q.x,q.y);else if(r<.34)item('bomb',q.x,q.y);else if(r<.36)item('frost',q.x,q.y);else if(r<.376)item('breath',q.x,q.y);else if(r<.386)item('dice',q.x,q.y);else item('coin',q.x,q.y,ri(3)+1)}
  function zones(dt){const z=G.zs;for(let i=z.length-1;i>=0;i--){const q=z[i];q.l-=dt;if(q.k==='nut'){q.arm_-=dt;if(q.arm_<=0){const n=hits(q.x,q.y-3,q.r);if(n.length||q.l<=0){q.l=0;fx('boom',q.x,q.y-6,q.br,.34,{});blast(q.x,q.y-4,q.br,q.d,q.w,q.kb);ev('boom',q.x,q.y);if(q.ev)for(let j=0;j<3;j++){const a=R()*TAU;zone(q.x+Math.cos(a)*q.br*.8,q.y+Math.sin(a)*q.br*.6,9,q.d*.45,1+R(),q.w,'nut',{br:q.br*.55,kb:q.kb*.5,arm_:.4})}for(const l of G.lights)if(l.hp>0&&hyp(l.x-q.x,l.y-q.y)<q.br)smash(l)}}else if(q.l<.1)q.l=.1}
        else{if(q.gr)q.r+=q.gr*dt;if(q.fo){const a=Math.atan2(G.y-q.y,G.x-q.x);q.x+=Math.cos(a)*q.fo*dt;q.y+=Math.sin(a)*q.fo*dt}q.tk=(q.tk||0)-dt;if(q.tk<=0){q.tk=q.ht;const wi=q.w?G.w.indexOf(q.w):8;for(const f of hits(q.x,q.y-3,q.r).slice())if(q.k!=='flame'||once(f,wi<0?8:wi,q.ht*.92))hurt(f,q.d,q.w)}}
        if(q.l<=0){z[i]=z[z.length-1];z.pop()}}}
  /* ---- solid ground ---- */
  const chunks=new Map();const chunkAt=(cx,cy)=>{const k=cx+','+cy;let c=chunks.get(k);if(!c){if(chunks.size>90)chunks.clear();c=chunk(map,cx,cy,seed);chunks.set(k,c)}return c};
  function push(e,r){const cx=Math.floor(e.x/256),cy=Math.floor(e.y/256),lx=e.x-cx*256,ly=e.y-cy*256;for(let b=ly<44?-1:0;b<=(ly>212?1:0);b++)for(let a=lx<44?-1:0;a<=(lx>212?1:0);a++)for(const s of chunkAt(cx+a,cy+b)){if(!s.hw)continue;const dx=e.x-s.x,dy=e.y-s.y,px=s.hw+r-Math.abs(dx),py=s.hh+r*.6-Math.abs(dy);if(px>0&&py>0){if(px<py)e.x+=dx<0?-px:px;else e.y+=dy<0?-py:py}}}
  const big=map.lay.k==='rooms'||map.lay.k==='houses';
  const pushB=(e,r)=>{push(e,r);if(big){/* long walls reach over their square */const cx=Math.floor(e.x/256),cy=Math.floor(e.y/256);for(let b=-1;b<2;b++)for(let a=-1;a<2;a++)for(const s of chunkAt(cx+a,cy+b)){if(!s.hw)continue;const dx=e.x-s.x,dy=e.y-s.y,px=s.hw+r-Math.abs(dx),py=s.hh+r*.6-Math.abs(dy);if(px>0&&py>0){if(px<py)e.x+=dx<0?-px:px;else e.y+=dy<0?-py:py}}}};
  const terr=(x,y)=>map.ter?TER[map.ter](x,y):0;
  function free(x,y){if(!inside(x,y,20)||terr(x,y)===3||terr(x,y)===1)return false;const cx=Math.floor(x/256),cy=Math.floor(y/256);for(let b=-1;b<2;b++)for(let a=-1;a<2;a++)for(const s of chunkAt(cx+a,cy+b))if(s.hw&&Math.abs(s.x-x)<s.hw+14&&Math.abs(s.y-y)<s.hh+14)return false;return true}
  /* ---- shots of the foes ---- */
  const eshot=(f,a,v,s,l=3.4,r=4)=>{if(G.es.length<120)G.es.push({x:f.x,y:f.y-f.m.h*.45*f.sz,vx:Math.cos(a)*v,vy:Math.sin(a)*v,s,l,r,d:f.d*.9,a})};
  const haz=(x,y,r,t,d,k)=>G.hz.push({x,y,r,t,m:t,d,k});
  const kid=(f,n)=>{for(let i=0;i<n;i++){const a=R()*TAU;spawn(f.m.kid,f.x+Math.cos(a)*34,f.y+Math.sin(a)*24)}ev('summon')};
  const BAI={charge(f,a){f.st=3;f.q=.6;f.lx=Math.cos(a);f.ly=Math.sin(a);f.nx=a},ring(f){for(let i=0;i<14;i++)eshot(f,i/14*TAU+f.n*.2,82,'orb',4);ev('bossshot')},shots(f,a){for(let i=-2;i<3;i++)eshot(f,a+i*.2,112,'orb');ev('bossshot')},summon(f){kid(f,6)},zones(f){for(let i=0;i<5;i++)haz(G.x+(R()-.5)*150+G.vx*.6,G.y+(R()-.5)*150+G.vy*.6,28,1.15,f.d,'dark')},stomp(f){haz(f.x,f.y,74,.9,f.d*1.2,'stomp');f.fz=.95},throw(f,a){for(let i=0;i<3;i++)haz(G.x+(i-1)*46+G.vx*.5,G.y+(R()-.5)*50+G.vy*.5,30,1.1+i*.12,f.d,'rock')},breath(f,a){for(let i=0;i<11;i++)eshot(f,a+(i-5)*.1,96+(i%3)*22,'flamee',2.4);ev('fire')},fear(f){G.slow=1.6;ev('fear')}};
  function foes(dt){const l=G.foes,hx=G.x,hy=G.y,froz=G.froz>0;const far=Math.max(G.vw,G.vh)*.5+190;G.ph^=1;
    for(let i=0;i<l.length;i++){const f=l[i],m=f.m;if(f.fl>0)f.fl-=dt;if(f.ven){f.vt=(f.vt||0)+dt;if(f.vt>1){f.ven=0;f.vt=0;hurt(f,f.vd,null,0,0,{raw:1});if(f.hp<=0)continue}}
      if(f.ttl>0){f.ttl-=dt;if(f.ttl<=0){if(f.line&&!seen(f,20)){f.dead=2;f.hp=0;continue}f.line=0;f.ttl=0}}
      const dx=hx-f.x,dy=hy-f.y,d=hyp(dx,dy)||1;
      if(f.kx||f.ky){f.x+=f.kx*dt;f.y+=f.ky*dt;const k=Math.pow(.0009,dt);f.kx*=k;f.ky*=k;if(Math.abs(f.kx)+Math.abs(f.ky)<2)f.kx=f.ky=0}
      if(froz&&!m.ender){continue}if(f.fz>0){f.fz-=dt;continue}if(f.sl>0)f.sl-=dt;let v=f.s*(f.sl>0?.55:1),ux=dx/d,uy=dy/d,mv=1;
      if(f.line){ux=f.vx/f.s;uy=f.vy/f.s}else if(f.boss&&!m.ender){f.q-=dt;if(f.st===3){mv=0;if(f.q<=0){f.st=4;f.q=.75}}else if(f.st===4){ux=f.lx;uy=f.ly;v=f.s*5.4;if(f.q<=0){f.st=0;f.q=2.4}}else if(f.q<=0){f.n++;f.q=3.1-(f.hp<f.mh/2?.9:0);BAI[m.bai[f.n%m.bai.length]](f,Math.atan2(dy,dx))}}
      else switch(m.a){case'fly':{const w=Math.sin(G.t*2.2+f.u)*.45;const a=ux;ux=ux-uy*w;uy=uy+a*w;break}
        case'sway':{const w=Math.sin(G.t*3.4+f.u*1.7)*.85;const a=ux;ux=ux-uy*w;uy=uy+a*w;break}
        case'charge':f.q-=dt;if(f.st===0){if(f.q<=0&&d<150){f.st=1;f.q=.42;f.lx=ux;f.ly=uy}}else if(f.st===1){mv=-.15;if(f.q<=0){f.st=2;f.q=.6}}else{ux=f.lx;uy=f.ly;v*=2.7;if(f.q<=0){f.st=0;f.q=2+R()*2}}break;
        case'shoot':f.q-=dt;if(d<100)mv=d<70?-.5:0;if(f.q<=0){if(d<Math.max(170,G.vw*.6)){f.q=3.4+R()*1.6;eshot(f,Math.atan2(dy,dx),88+Math.min(40,G.wm*2),m.shot);ev('eshot')}else f.q=.6}break;
        case'hop':f.q-=dt;if(f.st===0){mv=0;if(f.q<=0){f.st=1;f.q=.5}}else{v*=2.3;if(f.q<=0){f.st=0;f.q=.45+R()*.3}}break;
        case'blink':f.q-=dt;if(f.q<=0&&d>60&&d<230){f.q=3.6+R()*2;const a=R()*TAU;ev('blink',f.x,f.y);f.x=hx+Math.cos(a)*64;f.y=hy+Math.sin(a)*52;f.fz=.45}break}
      f.vx2=ux*v*mv;f.x+=ux*v*mv*dt;f.y+=uy*v*mv*dt;if(Math.abs(dx)>3&&!f.line)f.face=dx>0?1:-1;else if(f.line)f.face=f.vx>0?1:-1;f.ph+=dt*(4+v*.07)*(mv?1:.3);
      /* room for each other: half of them each time */
      if(!f.line&&(i&1)===G.ph&&!f.boss)for(let j=head[f.gi],n=0;j>=0&&n<9;j=nxt[j],n++){const g=l[j];if(g===f||!g||g.line)continue;const ex=f.x-g.x,ey=(f.y-g.y)*1.25,q=(f.r+g.r)*.82,e=ex*ex+ey*ey;if(e<q*q){const r=Math.sqrt(e)||.1,k=(q-r)/r*.3;f.x+=(ex||(R()-.5))*k;f.y+=(ey||(R()-.5))*k*.8}}
      if(!f.air&&!f.line&&!f.boss&&(i&1)===G.ph&&seen(f,40))pushB(f,Math.min(6,f.r*.7));
      f.ac-=dt;if(f.ac<=0&&d<f.r+6&&Math.abs(dy)<f.r+7){f.ac=.45;if(m.spike)f.ac=.35;wound(f.d);if(m.leech)f.hp=Math.min(f.mh,f.hp+f.mh*.3);if(S.th)hurt(f,S.th*S.mi*(1+G.wm*.35),null,-ux,-uy);if(has('twirl'))hurt(f,G.sp.twirl[1]*S.mi*(1+G.wm*.35),null,-ux*4,-uy*4);if(G.over)return}
      if(d>far&&!f.line){if(f.ttl){f.dead=2;f.hp=0}else if(!m.ender){const[x,y]=edge(30);f.x=x;f.y=y}}}
    let n=0;for(let i=0;i<l.length;i++)if(l[i].hp>0&&!l[i].dead)l[n++]=l[i];l.length=n;grid()}
  function hazards(dt){for(let i=G.es.length-1;i>=0;i--){const e=G.es[i];if(G.froz<=0){e.x+=e.vx*dt;e.y+=e.vy*dt;e.l-=dt}if(Math.abs(e.x-G.x)<e.r+4&&Math.abs(e.y-G.y+8)<e.r+8){wound(e.d);e.l=0}if(e.l<=0){G.es[i]=G.es[G.es.length-1];G.es.pop()}}
    for(let i=G.hz.length-1;i>=0;i--){const h=G.hz[i];h.t-=dt;if(h.t<=0){const dx=G.x-h.x,dy=(G.y-h.y)*1.4;if(hyp(dx,dy)<h.r+2&&!h.soft)wound(h.d);fx(h.k==='steam'?'puff':h.k==='bolt'?'bolt':'boom',h.x,h.y,h.r,.35,{se:i*77,dk:h.k==='dark'});ev(h.k==='bolt'?'bolt':'boom',h.x,h.y);if(h.k==='boom')blast(h.x,h.y,h.r,20*foeHp(G.wm)*.5,null,1);if(h.k==='fruit'&&R()<.3)item(R()<.25?'bread':'coin',h.x,h.y,2);G.hz.splice(i,1)}}
    if(map.hz&&!G.froz){const T=G.tm;T.haz-=dt;if(T.haz<=0){const k=map.hz,d=9+G.wm*.9;const at=()=>[G.x+(R()-.5)*G.vw*.9,G.y+(R()-.5)*G.vh*.7];if(k==='rock'||k==='steam'||k==='lava'||k==='bolt'||k==='fruit'){T.haz=k==='fruit'?4:3.2;for(let i=0;i<(k==='lava'?3:2);i++){const[x,y]=at();if(inside(x,y))haz(x,y,k==='fruit'?14:26,1.3,d,k)}}else if(k==='snow'){T.haz=17;const y0=G.y+(R()-.5)*120,s=R()<.5?1:-1;for(let i=0;i<9;i++)haz(G.x+s*(i-4)*48,y0+(i-4)*16,30,1.4+i*.13,d*1.3,'snow');ev('avalanche')}else{T.haz=k==='leaf'?99:22;if(k!=='leaf'){G.gust={a:R()*TAU,t:6};ev('gust')}}}
      if(G.gust){G.gust.t-=dt;const k=26*Math.min(1,G.gust.t);G.x+=Math.cos(G.gust.a)*k*dt;G.y+=Math.sin(G.gust.a)*k*.7*dt;if(G.gust.t<=0)G.gust=null}}}
  function pickups(dt){const reach=26*Math.sqrt(S.mg)*Math.sqrt(S.mg),r2=reach*reach;for(const l of[G.gems,G.items])for(let i=l.length-1;i>=0;i--){const g=l[i],dx=G.x-g.x,dy=G.y-6-g.y,q=dx*dx+dy*dy;if(!g.s&&(l===G.gems||g.k!=='chest')&&q<r2)g.s=1;if(g.s){const d=Math.sqrt(q)||1;g.s=Math.min(460,g.s+(g.s<2?60:620*dt));const v=g.s;g.x+=dx/d*Math.min(d,v*dt);g.y+=dy/d*Math.min(d,v*dt)}if(q<(g.k==='chest'?220:90)){l[i]=l[l.length-1];l.pop();if(g.k)take(g.k,g.v,g.x,g.y);else{addXp(g.v);ev('gem',g.v)}if(G.ask)return}}}
  function lamps(dt){G.tm.lamp-=dt;if(G.tm.lamp<=0){G.tm.lamp=1.4;for(let i=G.lights.length-1;i>=0;i--)if(G.lights[i].hp<=0||hyp(G.lights[i].x-G.x,G.lights[i].y-G.y)>Math.max(G.vw,G.vh)*1.1)G.lights.splice(i,1);if(G.lights.length<8&&R()<.42*Math.min(1.5,S.lu)){const[x,y]=edge(10+R()*30);if(free(x,y))G.lights.push({x,y,hp:1})}}}
  /* weapons without a shot of their own break what they reach */
  const reachLights=()=>{let r=0;for(const w of G.w){const b=WPN[w.id].beh,s=w.s;if(b==='aura')r=Math.max(r,36*s.ar);if(b==='orbit'&&(w.evo||w.on>0))r=Math.max(r,52*s.ar);if(b==='sweep'&&w.t>s.cd*.8)r=Math.max(r,52*s.ar);if(b==='ring'&&w.rg)r=Math.max(r,w.rg.r);if(b==='beam'&&(w.evo||w.on>0))r=Math.max(r,80*s.ar);if(['cone','whip','chain','bolt','frost','wolf','pupp'].includes(b))r=Math.max(r,46*s.ar)}if(r)for(const q of G.lights)if(q.hp>0&&hyp(q.x-G.x,q.y-G.y)<r)smash(q)};
  /* ---- the hidden thing of each map ---- */
  function hide(){const[k,n]=map.sec,m=G.marks;if(k==='stones'||k==='lamps'||k==='hearths'){for(let i=0;i<n;i++){let x=0,y=0;for(let q=0;q<60;q++){const a=(i+R()*.8)/n*TAU,d=260+R()*560;x=Math.cos(a)*d;y=Math.sin(a)*d;if(map.by){x=(i-(n-1)/2)*330+(R()-.5)*120;y=(R()-.5)*(map.by*1.5);if(map.bx)x=clamp(x,-map.bx+60,map.bx-60)}else if(map.bx){y=(i-(n-1)/2)*330;x=(R()-.5)*map.bx*1.5}if(free(x,y)&&hyp(x,y)>150)break}m.push({x,y,k,on:0,p:0})}}else if(k==='follow')G.follow={x:map.bx?90:220,y:map.bx?-330:-260,ph:0,face:1,p:0,a:-1.6}}
  function found(){if(G.secret)return;G.secret=1;ev('secret');item('chest',G.x+26,G.y-20,3);for(let i=0;i<10;i++)item('coin',G.x+(R()-.5)*90,G.y+(R()-.5)*70,8)}
  function secrets(dt){if(G.secret)return;const[k,n]=map.sec;if(G.marks.length){let all=1;for(const m of G.marks){if(!m.on){const d=hyp(m.x-G.x,m.y-G.y);if(d<34){m.p+=dt/(k==='hearths'?2.2:.25);if(m.p>=1){m.on=1;ev('mark',G.marks.filter(q=>q.on).length,G.marks.length)}}else m.p=Math.max(0,m.p-dt)}if(!m.on)all=0}if(all)found()}
    else if(G.follow){const f=G.follow,dx=f.x-G.x,dy=f.y-G.y,d=hyp(dx,dy);if(d<120){f.p+=dt;f.a+=(R()-.5)*3*dt;const w=Math.atan2(dy,dx);let da=((w-f.a+Math.PI)%TAU+TAU)%TAU-Math.PI;f.a+=da*dt*2;const v=d<74?S.mv*72:28;f.x+=Math.cos(f.a)*v*dt;f.y+=Math.sin(f.a)*v*dt;if(map.bx&&Math.abs(f.x)>map.bx-40){f.x=clamp(f.x,-map.bx+40,map.bx-40);f.a=Math.PI-f.a}f.ph+=dt*8;f.face=Math.cos(f.a)>0?1:-1;if(f.p>=20){found();G.follow=null}}else f.p=Math.max(0,f.p-dt*.5)}
    else if(k==='dig'){if(G.brk>=n)found()}else if(k==='still'){if(G.still>=9)found()}}
  /* ---- one step ---- */
  function step(dt,ix,iy){if(G.ask||G.over)return;G.t+=dt;G.wm=Math.max(0,G.t/60*(20/o.len));const L=o.len*60;
    /* walking */let q=hyp(ix,iy);if(q>1){ix/=q;iy/=q;q=1}const te=terr(G.x,G.y),v=74*S.mv*(te===1?.72:1)*(G.slow>0?.55:1);if(G.slow>0)G.slow-=dt;if(te===2){const k=Math.min(1,dt*2.6);G.vx+=(ix*v*1.12-G.vx)*k;G.vy+=(iy*v*1.12-G.vy)*k}else{G.vx=ix*v;G.vy=iy*v}G.mv=q;G.dist+=hyp(G.vx,G.vy)*dt;G.still=q<.05?G.still+dt:0;if(q>.05){G.fx=ix/q;G.fy=iy/q;if(Math.abs(ix)>.08)G.dir=ix>0?1:-1}
    const ox=G.x,oy=G.y;G.x+=G.vx*dt;G.y+=G.vy*dt;if(terr(G.x,G.y)===3){if(terr(G.x,oy)!==3)G.y=oy;else if(terr(ox,G.y)!==3)G.x=ox;else{G.x=ox;G.y=oy}}pushB(G,6);if(map.bx)G.x=clamp(G.x,-map.bx+16,map.bx-16);if(map.by)G.y=clamp(G.y,-map.by+22,map.by-16);if(terr(G.x,G.y)===3){G.x=ox;G.y=oy}
    if(G.inv>0)G.inv-=dt;if(G.froz>0)G.froz-=dt;G.shake=Math.max(0,G.shake-dt*3);if(S.rg&&G.hp<S.max)G.hp=Math.min(S.max,G.hp+S.rg*dt);if(S.sh){const m=S.sh>=5?2:1;if(G.sh<m){G.sht+=dt;if(G.sht>13-S.sh*1.7){G.sht=0;G.sh++;ev('shup')}}}
    /* the clock */const mi=Math.floor(G.wm);if(mi>G.ms){G.ms=mi;if(mi<20||o.endless)events(mi);if(has('time')||mi%2===0)recalc()}
    if(!o.endless||G.t<L){if(G.t>=L&&!G.win){G.win=1;ev('dawn');for(const f of G.foes)if(!f.boss)f.hp=0,f.dead=2;G.foes=G.foes.filter(f=>f.hp>0);const[x,y]=edge(60);spawn('songuest',x,y)}}else if(!G.win){G.win=1;ev('dawn')}
    if(G.win&&!o.endless&&G.ender<2){G.eg=(G.eg||0)+dt;if(G.eg>25&&G.eg-dt<=25){const[x,y]=edge(60);spawn('songuest',x,y)}}if(G.ender===2&&!G.over){G.win=2;finish();return}
    if(!G.win||o.endless){G.pt=(G.pt||0)-dt;if(G.pt<=0){const iv=Math.max(.24,.62-G.wm*.016);G.pt=iv;const T=target(G.wm),l=wave(mi);let n=G.foes.length,c=0;const cap=Math.max(2,T*.09+(T-n)*.09);while(n<T&&c<cap){const id=l[ri(l.length)],[x,y]=edge();spawn(id,x,y);n++;c++}if(n>=T&&n<T*1.3&&n<MAXF-60&&c===0){const[x,y]=edge();spawn(l[ri(l.length)],x,y)}}}
    if(o.cups&&G.asked<3&&G.t>=[.05,o.len*20,o.len*40][G.asked]){G.asked++;askCup();if(G.ask)return}
    const T=G.tm;if(has('moon')&&(T.moon+=dt)>50){T.moon=0;G.froz=3.5;ev('freeze')}if(has('sun')&&(T.sun+=dt)>20){T.sun=0;fx('sun',G.x,G.y-6,130,.5,{});blast(G.x,G.y-6,130,30*S.mi*foeHp(G.wm)*.7,null,2);ev('sun')}if(has('ship')&&(T.ship+=dt)>40){T.ship=0;for(const g of G.gems)g.s=1;ev('pull')}
    grid();weapons(dt);shots(dt);zones(dt);foes(dt);if(G.over)return;hazards(dt);if(G.over)return;lamps(dt);if(G.ph)reachLights();secrets(dt);
    for(let i=G.fxs.length-1;i>=0;i--){const e=G.fxs[i];e.l-=dt;if(e.vx){e.x+=e.vx*dt;e.y+=e.vy*dt}if(e.l<=0){G.fxs[i]=G.fxs[G.fxs.length-1];G.fxs.pop()}}
    pickups(dt);if(!G.ask&&G.pend>0)askLevel()}
  /* ---- a run that is laid aside and taken up again ---- */
  function dump(){const r=v=>Math.round(v*10)/10;const g={};for(const k of['t','x','y','fx','fy','dir','hp','lvl','xp','gold','kills','cups','ban','rr','sk','bn','rv','rvs','grr','gsk','gbn','by','secret','elites','evos','hurtN','bread','chests','brk','asked','coinT','packN','ms','dist','ender','pend','win','eg','tm','sh','bosses','dice'])g[k]=G[k];
    return{v:1,o:{...o,have:{w:[...o.have.w],c:[...o.have.c]},cupl:[...o.cupl]},rs,g,w:G.w.map(w=>({id:w.id,lv:w.lv,evo:w.evo,dmg:Math.round(w.dmg),at:w.at,dv:w.dv})),c:G.c,f:G.foes.filter(f=>!f.line).map(f=>[f.id,r(f.x),r(f.y),r(f.hp),r(f.mh),f.el,f.u===G.boss?1:0,r(f.s),r(f.d),f.sz]),ge:G.gems.map(e=>[r(e.x),r(e.y),e.v]),it:G.items.map(e=>[e.k,r(e.x),r(e.y),e.v]),ma:G.marks,fo:G.follow,ask:G.ask&&G.ask.k!=='chest'?G.ask:null}}
  function restore(d){rs=d.rs;Object.assign(G,d.g);G.wm=G.t/60*(20/o.len);G.need=need(G.lvl);G.w=[];for(const w of d.w){const n=addW(w.id);Object.assign(n,w)}G.c=d.c;recalc();G.hp=Math.min(d.g.hp,S.max);for(const a of d.f){if(!MON[a[0]])continue;const f=spawn(a[0],a[1],a[2],{el:a[5],sz:a[9]});if(f){f.hp=a[3];f.mh=a[4];f.s=a[7];f.d=a[8];if(a[6])G.boss=f.u}}G.gems=d.ge.map(e=>({x:e[0],y:e[1],v:e[2],s:0,p:R()*6}));G.items=d.it.map(e=>({k:e[0],x:e[1],y:e[2],v:e[3],s:0,p:R()*6}));G.marks=d.ma;G.follow=d.fo;G.ask=d.ask;G.inv=1.5;G.ev.length=0}
  recalc();G.hp=S.max;G.wm=0;const w0=addW(hero.wp);if(has('born')){w0.lv=8;w0.evo=1}recalc();if(!o.resume)hide();
  G.step=step;G.choose=choose;G.dump=dump;G.restore=restore;G.recalc=recalc;G.terr=terr;G.chunkAt=chunkAt;G.free=free;G.spawn=spawn;G.finish=finish;G.item=item;G.ripe=ripe;G.wave=wave;G.R=R;
  return G}
Sim.load=d=>{const o={...d.o,have:{w:new Set(d.o.have.w),c:new Set(d.o.have.c)},resume:1};if(!MAP[o.map]||!HERO[o.hero])return null;const g=Sim(o);g.restore(d);return g};
