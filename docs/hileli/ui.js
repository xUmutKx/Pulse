'use strict';
// Loaded Dice: the table on the screen. One canvas; every frame the page is laid out, drawn, and what can be touched is noted down.
const KEY='hileli',$=i=>document.getElementById(i),clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k;
const freshP=()=>({v:1,opt:{snd:.8,mus:.5,crt:1,lite:0,shake:1,speed:1},run:null,st:{},seen:{},goals:{},wins:{},dares:{},daily:{},past:[],hi:0,night:0,coin:0,teach:{},lastBoard:'ceviz',lastTea:0});
let P0=freshP(),S=null;
// ---------- the save. What cannot be read is set aside, never dropped
function aside(raw){try{for(let i=1;i<100;i++){const k=KEY+'.old'+i,h=localStorage.getItem(k);if(h===raw)return;if(h===null){localStorage.setItem(k,raw);return}}}catch(e){}}
function readSave(raw){try{const o=JSON.parse(raw);if(!o||o.v!==1||typeof o.st!=='object')return null;const p={...freshP(),...o,opt:{...freshP().opt,...o.opt}};return p}catch(e){return null}}
function load(){let raw=null;try{raw=localStorage.getItem(KEY)}catch(e){}if(raw){const p=readSave(raw);if(p){P0=p;if(p.run&&!sound(p.run)){aside(raw);p.run=null}}else aside(raw)}S=P0.run}
let saveWarn=0;function save(){P0.run=S&&!S.demo?S:S?P0.run:null;try{localStorage.setItem(KEY,JSON.stringify(P0));saveWarn=0}catch(e){if(!saveWarn)toast(t('Could not save','Kaydedilemedi'));saveWarn=1}}
onNote=(k,n)=>{if(!S||!S.demo)P0.st[k]=(P0.st[k]||0)+n};onSeen=(k,n)=>{P0.seen[k+':'+n]=1};
function locks(){const h=new Set;for(const g of GOALS)if(g.gives&&!P0.goals[g.k])h.add(g.gives);LOCK.have=h}
function checkGoals(){let n=0;if(S){P0.hi=Math.max(P0.hi,S.best||0);P0.night=Math.max(P0.night,S.night);P0.coin=Math.max(P0.coin,S.coins)}for(const g of GOALS)if(!P0.goals[g.k]&&g.cur(P0)>=g.need){P0.goals[g.k]=1;n++;news.push(g)}if(n)locks()}
const news=[],toasts=[];const toast=s=>{toasts.push({s,t:0})};
// ---------- layout
let VW=252,VH=440,LAND=false,SAFE={t:0,r:0,b:0,l:0},L={},cv;
const probe=()=>{const e=$('safe'),c=getComputedStyle(e);return{t:parseFloat(c.paddingTop)||0,r:parseFloat(c.paddingRight)||0,b:parseFloat(c.paddingBottom)||0,l:parseFloat(c.paddingLeft)||0}};
let boardKey='';
function layout(){const s=probe(),W=innerWidth,H=innerHeight,w=W-s.l-s.r,h=H-s.t-s.b;LAND=w>h*1.04;let U=LAND?Math.min(w/446,h/238):Math.min(w/254,h/436);U=Math.min(U,LAND?3.4:3.4);const dpr=P0.opt.lite?Math.min(devicePixelRatio||1,1.25):Math.min(devicePixelRatio||1,2);
  VW=w/U;VH=h/U;SAFE={t:s.t/U,r:s.r/U,b:s.b/U,l:s.l/U,x:s.l,y:s.t,u:U};G.lite=!!P0.opt.lite;G.crt=!!P0.opt.crt;resize(cv,W,H,U,dpr);
  if(LAND){const lw=clamp(VW-250-76-12,110,150),rw=clamp(VW-250-lw-12,72,104),x0=(VW-lw-250-rw-8)/2,bh=clamp(VH-62,160,236),y=Math.max(2,(VH-bh-60)/2);L={left:[x0,y,lw,VH-2*y],box:[x0+lw+4,y,250+rw-72,54],itm:[x0+lw+4+250+rw-68,y,72,54],board:[x0+lw+4,y+58,bh],dice:[x0+lw+258,y+58,rw,bh]}}
  else{const x0=(VW-250)/2,bh=clamp(VH-46-30-56-44-34-14,164,236),ex=Math.max(0,VH-46-30-56-44-34-14-bh),g=Math.min(12,ex/6),y=Math.max(1,(ex-g*5)/2);let q=y;L={hud:[x0,q,250,46]};q+=47+g;L.score=[x0,q,250,30];q+=32+g;L.box=[x0,q,178,54];L.itm=[x0+180,q,70,54];q+=57+g;L.board=[x0,q,bh];q+=bh+3+g;L.dice=[x0,q,250,42];q+=44+g;L.act=[x0,q,250,32]}
  L.boxY=L.box[1];L.page=[Math.max(4,(VW-(LAND?620:340))/2),3,Math.min(VW-8,LAND?620:340),VH-6];paintBoard()}
function paintBoard(){const b=S?S.board:P0.lastBoard,k=b+L.board[2];if(k===boardKey)return;boardKey=k;setBoard(boardPix(BOARD[b].c,Math.round(L.board[2])))}
// ---------- springs: everything that lies on the table has one
const AC=new Map();let fno=0;
function act(k,x,y,o){let a=AC.get(k);if(!a){a={x:o&&o.fx!==undefined?o.fx:x,y:o&&o.fy!==undefined?o.fy:y,vx:0,vy:0,r:0,vr:0,s:o&&o.fs||1,vs:0,ph:Math.random()*6.3,flash:0};AC.set(k,a)}a.f=fno;a.tx=x;a.ty=y;return a}
const kick=(k,v=.28,r=.12)=>{const a=AC.get(k);if(a){a.vs+=v*14;a.vr+=(Math.random()<.5?-1:1)*r*14}};
function springs(dt){const n=Math.min(3,Math.ceil(dt/.012)),h=Math.min(dt,.04)/n;for(const[k,a]of AC){if(a.f<fno-2){AC.delete(k);continue}for(let i=0;i<n;i++){const st=a.hold?1400:260,da=a.hold?60:23;a.vx+=((a.tx-a.x)*st-a.vx*da)*h;a.vy+=((a.ty-a.y)*st-a.vy*da)*h;a.x+=a.vx*h;a.y+=a.vy*h;a.vr+=(-a.r*210-a.vr*11)*h;a.r+=a.vr*h;a.vs+=((1-a.s)*300-a.vs*14)*h;a.s+=a.vs*h}a.flash=Math.max(0,a.flash-dt*4)}}
const sway=(a,k=1)=>G.lite?0:Math.sin(G.time*1.5+a.ph)*.018*k;
/** How a thing leans: with its speed, and with the finger over it. */
const lean=(a,o={})=>{o.r=(o.r||0)+a.r+clamp(a.vx*.0011,-.32,.32)+sway(a,o.sw??1);o.s=(o.s??1)*a.s;o.tx=G.lite?0:Math.sin(G.time*1.1+a.ph)*.18;o.ty=G.lite?0:Math.cos(G.time*.9+a.ph*2)*.18;return o};
// ---------- small lights: sparks, coins, words that jump off
const FX=[];const spark=(x,y,n,c,sp=60,o={})=>{n=G.lite?Math.ceil(n/3):n;for(let i=0;i<n&&FX.length<170;i++){const a=Math.random()*6.3,v=sp*(.3+Math.random());FX.push({k:o.k||'star',x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v-(o.up||0),g:o.g??90,l:.4+Math.random()*.5,t:0,c:Array.isArray(c)?c[i%c.length]:c,s:o.s||1})}};
const fire=(x,y,w,n=1)=>{if(G.lite)return;for(let i=0;i<n&&FX.length<170;i++)FX.push({k:'fire',x:x+(Math.random()-.5)*w,y,vx:(Math.random()-.5)*8,vy:-28-Math.random()*30,g:-20,l:.35+Math.random()*.3,t:0,s:.6+Math.random()*.6})};
const word=(x,y,s,c,big_)=>{FX.push({k:'w',x:clamp(x,22,VW-22),y,s:String(s),c,l:.95,t:0,b:big_,r:(Math.random()-.5)*.3})};
const coins=(x,y,n)=>{for(let i=0;i<Math.min(8,n)&&FX.length<170;i++)FX.push({k:'coin',x,y,vx:(Math.random()-.5)*80,vy:-60-Math.random()*50,g:260,l:.7,t:0,s:1})};
function drawFx(dt){for(let i=FX.length-1;i>=0;i--){const f=FX[i];f.t+=dt;if(f.t>=f.l){FX.splice(i,1);continue}const q=f.t/f.l;if(f.k==='w'){const p=Math.min(1,f.t*9),y=f.y-16*Math.min(1,f.t*3.2),s=(f.b?1:.8)*(p<1?p*1.35:1+.35*Math.max(0,1-(f.t-.11)*7));const al=q>.7?(1-q)/.3:1;txt(f.s,f.x,y-8*s,f.c,{k:'B',s,al:.5,a:al});continue}
    f.vy+=f.g*dt;f.x+=f.vx*dt;f.y+=f.vy*dt;if(f.k==='fire')spr('fl'+((f.t*16+i|0)%4),f.x,f.y,{s:f.s*(1-q*.6),a:1-q});else spr(f.k,f.x,f.y,{s:f.s*(1-q*.5),a:1-q*q,c:f.c??0xffffff,r:f.t*(f.k==='star'?5:0)})}}
let shakeV=0,shx=0,shy=0,hotV=0;const shake=v=>{if(P0.opt.shake)shakeV=Math.min(9,shakeV+v)};
// ---------- what can be touched
let HIT=[],HITS=[],press=null,ptr={x:-99,y:-99,down:false},focus=null,keyed=false;
const hit=(id,x,y,w,h,fn,o)=>{if(w<27){x-=(27-w)/2;w=27}if(h<27&&!(o&&o.thin)){y-=(27-h)/2;h=27}HIT.push({id,x:x+OX,y:y+OY,w,h,fn,...o,clip:CLIP})};
let CLIP=null;const clip=(x,y,w,h)=>{flush();const gl=G.gl;if(x===undefined){CLIP=null;gl.disable(gl.SCISSOR_TEST);return}CLIP=[x+OX,y+OY,w,h];gl.enable(gl.SCISSOR_TEST);const u=G.U;gl.scissor(Math.floor((x+OX)*u),Math.floor(G.H-(y+OY+h)*u),Math.ceil(w*u),Math.ceil(h*u))};
const at=(x,y)=>{for(let i=HITS.length-1;i>=0;i--){const h=HITS[i];if(x>=h.x&&x<h.x+h.w&&y>=h.y&&y<h.y+h.h&&(!h.clip||(x>=h.clip[0]&&y>=h.clip[1]&&x<h.clip[0]+h.clip[2]&&y<h.clip[1]+h.clip[3])))return h}return null};
const COL={red:0xd8483c,blue:0x4a78cc,green:0x54a058,gold:0xe0a030,dark:0x5a4458,teal:0x2f9a92,violet:0x8858b8,off:0x4a4048};
/** A button of the house: thick, coloured, sinks when pressed. */
function btn(id,x,y,w,h,s,c,fn,o={}){const off=o.off,dn=press&&press.id===id&&!off,py=dn?2:0,fo=keyed&&focus===id;nine(dn?'btp':'btn',x,y+(dn?1:0),w,h-(dn?1:0),6,off?COL.off:COL[c]||c);const k=o.k||'b',ic=o.i,sub=o.sub;let W=s?tw(s,k):0,isz=ic?(o.is||.75)*24:0;const tot=W+(ic&&s?3:0)+isz;let X=x+(w-tot)/2;const cy=y+(h-3)/2+py;if(tot>w-6&&s&&k==='b'&&!sub){o={...o,k:'f'};W=tw(s,'f');X=x+(w-(W+(ic?isz+2:0)))/2}
  if(ic){spr(ic,X+isz/2,cy,{s:o.is||.75,sx:o.fl?-1:1,a:off?.5:1});X+=isz+3}if(s){const two=sub?5:0;txt(s,X,cy-6-two,off?0x9a8c98:0xffffff,{k:o.k||'b'});if(sub)txt(sub,x+w/2,cy+4,off?0x9a8c98:0xffe9b0,{al:.5})}if(fo||o.hi&&Math.sin(G.time*5)>0)nine('rim',x-2,y-2,w+4,h+4,4,o.hi?0xffe070:0xffffff);
  hit(id,x,y,w,h,off?()=>Snd.play('no'):fn,{btn:1})}
const icb=(id,x,y,i,c,fn,o)=>btn(id,x,y,28,28,'',c,fn,{i,is:.7,...o});
const panel=(x,y,w,h,k='pan')=>nine(k,x,y,w,h,5);
const ins=(x,y,w,h)=>nine('ins',x,y,w,h,3);
// pages that scroll: one offset by name
const SC={};let scr=null;function scroll(k,x,y,w,h,total,draw){const s=SC[k]=SC[k]||{y:0,v:0};const mx=Math.max(0,total-h);s.max=mx;if(!(press&&press.scr===s)){s.y+=s.v;s.v*=.93;if(Math.abs(s.v)<.05)s.v=0;}s.y=clamp(s.y,0,mx);HIT.push({id:'scr'+k,x:x+OX,y:y+OY,w,h,scr:s,thin:1});clip(x,y,w,h);draw(y-s.y);clip();if(mx>0){const bh=Math.max(14,h*h/total);box(x+w-3,y+(h-bh)*s.y/mx,2,bh,0xe0ae62,.8)}}
// ---------- the page on top of all: a stack
const PG=[];const open=(p,o={})=>{Snd.play('page');PG.push({p,t:0,...o});focus=null;tip=null};const close=()=>{if(PG.length){Snd.play('page');PG.pop();focus=null;tip=null}};
// ---------- the course of things: a queue in which every step waits for the one before
let busy=0,fast=0,scene='menu',skipT=0;const wait=ms=>new Promise(r=>{const e=performance.now(),n=ms/(P0.opt.speed||1);const go=()=>{if(performance.now()-e>=(fast?n*.18:n)||document.hidden)r();else setTimeout(go,8)};go()});
let view=null,sel=null,pref=-1,mark=new Set,fore=null,targets=null,tip=null,shown={p:0,h:1,live:1,s:0},drag=null,dropAt=null,lastFig='',figT=0;
const tbl=()=>view||S.T;
// where things stand on the board
const bx=()=>L.board[0],by=()=>L.board[1],bh=()=>Math.round(L.board[2]);
const ptX=p=>{const c=p<13?12-p:p-13;return bx()+colX(p<13?12-p:c)};const ptTop=p=>p>12;
function manXY(p,n,of,foe){const x0=bx(),y0=by(),h=bh(),half=h/2-15;if(p===25||p===0&&foe===2){const X=x0+BRD.x0+102+8.5;const step=Math.min(11,(half-26)/Math.max(1,of-1));return foe?[X,y0+h/2+14+n*step]:[X,y0+h/2-16-n*step]}if(p<1||p===26){const X=x0+BRD.w-11;const st=Math.min(5,(h/2-26)/15);return foe?[X,y0+14+n*st]:[X,y0+h-17-n*st]}
  const step=of>1?Math.min(14,half/(of-.2)):14;return[ptX(p),ptTop(p)?y0+15+n*step:y0+h-17-n*step]}
function slotsOf(T){const c={},pos=[];for(let i=0;i<T.pos.length;i++){const p=T.pos[i];c[p]=(c[p]||0)+1}const n={};for(let i=0;i<T.pos.length;i++){const p=T.pos[i];pos.push(manXY(p,n[p]=(n[p]??-1)+1,c[p],0))}return pos}
// ---------- the forecast
function look(){if(!S||S.phase!=='play'||view)return;fore=evaluate(S,true);if(shown.live){if(shown.p!==fore.p||shown.h!==fore.h){kick('sp');kick('sh')}shown.p=fore.p;shown.h=fore.h}markDanger=danger(S);srcs=new Set(legal(S).map(m=>m.i))}
let markDanger=[],srcs=new Set;
function choose(i){sel=i;targets=null;if(i===null){tip=null;return}const m={};for(const q of legal(S,i)){if(pref>=0&&q.d!==pref&&!q.b)continue;play(S,q);const E=evaluate(S,true);undo(S);const o=m[q.to];if(!o||E.total>o.total)m[q.to]={m:q,total:E.total,maybe:E.maybe}}targets=m;if(!Object.keys(m).length&&pref>=0){pref=-1;return choose(i)}Snd.play('lift');kick('m'+S.men[i].id,.2,.1)}
function doMove(m){const T=S.T,from=T.pos[m.i],hitN=m.hit,to=m.to;const [hx,hy]=to>0?manXY(to,0,1,1):manXY(0,T.own[0],1,0);const r=play(S,m);sel=null;targets=null;tip=null;const id='m'+S.men[m.i].id;if(hitN){for(let q=0;q<hitN;q++)flyMan('m_foe',hx,hy,...manXY(0,T.kbar-1-q,T.kbar,2),.38,()=>{});spark(hx,hy,16,[0xff8a3c,0xffd24a,0xffffff],90);shake(2.4);Snd.play('hit')}else if(r.off)Snd.play('off');else if(r.gate)Snd.play('gate');else Snd.play('put');if(r.gate){const l=T.pos.map((p,i)=>p===to?'m'+S.men[i].id:0).filter(Boolean);l.forEach(k=>kick(k,.24,.08));spark(ptX(to),hy,7,0xffe9b0,45)}setTimeout(()=>kick(id,.25,.1),130);
  if(r.b===0&&T.bonus&&T.bonus.on===1&&T.bonus.n>0&&!T.bsaid){T.bsaid=1;word(VW/2,by()+bh()/2,t('DOUBLES','ÇİFT'),0xffd24a,1);Snd.play('level')}
  look();if(!T.moves.length)pref=-1;if(pref>=0&&T.dice[pref].u)pref=-1;save()}
const flies=[];function flyMan(s,x0,y0,x1,y1,l,done){flies.push({s,x0,y0,x1,y1,l,t:0,done})}
function doUndo(){if(busy||!S.T.undo.length)return;undo(S);if(!S.T.bonus)delete S.T.bsaid;sel=null;targets=null;Snd.play('lift');look();save()}
// ---------- throwing
let rollT=0,rollSet=new Set;async function rollAnim(l){rollSet=new Set(l);rollT=1;Snd.play('shake');for(const j of l){const a=AC.get('d'+j);if(a){a.vy-=260+Math.random()*90;a.vr+=(Math.random()-.5)*50}}const t0=G.time;await wait(210);Snd.play('throw',l.length);await wait(240);rollT=0;for(const j of l)kick('d'+j,.3,.2)}
async function doReroll(){if(busy)return;const T=S.T;let l=[...mark];if(!l.length)l=T.dice.map((d,j)=>j).filter(j=>!T.dice[j].u);if(!T.rer||T.moves.length){Snd.play('no');return}busy++;mark.clear();sel=null;targets=null;const old=clone(T.dice);if(!reroll(S,l)){busy--;return}const now=clone(T.dice);await rollAnim(l);look();save();busy--}
// ---------- the count, step by step
const srcXY=(w,T)=>{if(!w||!view)return[VW/2,VH/2];const a=w[0]==='die'?AC.get('d'+w[1]):w[0]==='box'?AC.get('x'+(view.boxes[w[1]]||{}).id):w[0]==='man'||w[0]==='fig'&&w[2]>=0?AC.get('m'+(view.men[w[0]==='man'?w[1]:w[2]]||{}).id):null;return a?[a.x,a.y]:[bx()+125,by()+bh()/2]};
async function doCommit(){try{await commit_()}catch(e){console.error(e.stack||e);view=null;busy=0;hotV=0;shown.live=1;look();save()}}
async function commit_(){if(busy||S.phase!=='play')return;if(mustPlay(S)){toast(KEEP.must.d);Snd.play('no');return}busy++;fast=0;sel=null;targets=null;tip=null;mark.clear();pref=-1;const T=S.T;
  view={...clone(T),boxes:S.boxes.map(b=>({...b})),men:S.men.map(m=>({...m})),coins:S.coins,threw:1};const need=T.target,R=commit(S);checkGoals();save();const E=R.E,st=E.steps;shown.live=0;shown.p=0;shown.h=st.length&&bossWas(view,'cold')?0:1;let n=0,k=0;const tot=st.length,slow=tot>60?.45:tot>30?.7:1;
  await wait(160);
  for(const q of st){k++;const[x,y]=srcXY(q.w);const id=q.w&&(q.w[0]==='box'?'x'+view.boxes[q.w[1]].id:q.w[0]==='die'?'d'+q.w[1]:q.w[0]==='man'?'m'+view.men[q.w[1]].id:null);shown.p=q.p;shown.h=q.h;let d=0;const gap=Math.max(60,300-n*9)*slow;
    if(q.t==='fig'){lastFig=q.k;figT=1;Snd.play('fig',Math.min(20,n));if(q.w[2]>=0)kick('m'+view.men[q.w[2]].id,.3);d=gap*.55}else if(q.t==='f2'){kick('sp',.18);kick('sh',.18);word(x,y-6,'+'+big(q.n),0x8fe0f4);if(q.m)word(x+18,y+4,'+'+num(q.m),0xff9a4a);n++;d=gap}
    else if(q.t==='p'){if(!q.n)continue;kick('sp',.16);word(x,y-8,'+'+big(q.n),0x8fe0f4);Snd.play('pip',n++);d=gap}else if(q.t==='h'){kick('sh',.18);word(x,y-8,(q.n>0?'+':'')+num(q.n),0xff9a4a);Snd.play('heat',n++);d=gap}
    else if(q.t==='x'){kick('sh',.35);word(x,y-10,'×'+num(q.n),0xffd24a,1);Snd.play('times',n++);shake(1.2+Math.min(3,n*.08));spark(x,y,8,[0xff8a3c,0xffd24a],60);d=gap*1.15}else if(q.t==='c'){word(x,y-8,(q.n>0?'+':'')+q.n+'¢',0xffd24a);Snd.play('coin');coins(x,y,Math.abs(q.n));view.coins+=q.n;d=gap*.7}
    else if(q.t==='again'){word(x,y-14,t('AGAIN','TEKRAR'),0xffffff);d=gap*.6}else if(q.t==='crack'||q.t==='shatter'){Snd.play('crack');spark(x,y,14,[0xa6ece8,0xffffff],80);if(q.t==='crack')view.men[q.i].m=null;word(x,y-8,t('CRACK','ÇAT'),0xa6ece8);d=gap}else if(q.t==='no'){Snd.play('no');word(x,y-8,'0',0xb0a0a8);d=gap*.6}else if(q.t==='even'){Snd.play('times',n);kick('sp',.4);kick('sh',.4);d=gap}
    if(id){kick(id,q.t==='x'?.34:.22,.14);const a=AC.get(id);if(a)a.flash=1}if(q.w&&q.w[0]==='box'&&q.t!=='c'){fire(x,y-22,20,3)}
    hotV=clamp(Math.floor(q.p)*q.h/Math.max(1,need-R.before),0,1.6);Snd.heat(Math.min(1,hotV));if(d)await wait(d)}
  await wait(280);
  // pips times heat falls into the score
  shown.total=E.total;const pow=clamp(E.total/need,0,2);Snd.play('total',pow);shake(2+pow*3);kick('tot',.6);await wait(340);const from=R.before,to=from+E.total,t0=performance.now(),len=fast?120:480/(P0.opt.speed||1);while(performance.now()-t0<len&&!document.hidden){view.score=Math.round(lerp(from,to,(performance.now()-t0)/len));await new Promise(r=>setTimeout(r,16))}view.score=to;kick('score',.4);
  if(to>=need){spark(...scoreXY(),26,[0xffd24a,0xff8a3c,0xffffff],110)}
  for(const b of R.gone.concat(R.saved?[R.saved]:[])){const v=view.boxes.find(q=>q.id===b.id);if(v){v.burn=.01;Snd.play('burn');for(let i=0;i<14;i++){v.burn=i/13*1.2;const a=AC.get('x'+b.id);if(a)fire(a.x,a.y+10,26,2);await wait(38)}view.boxes=view.boxes.filter(q=>q.id!==b.id)}}
  shown.total=0;shown.p=0;shown.h=1;hotV=0;
  if(R.moon)toast(FIG.gate.n+' '+t('goes up a level','bir kademe yükseldi'));if(R.drop)toast(FIG[R.drop].n+' '+t('goes down a level','bir kademe düştü'));
  if(R.end!=='won'){// the keeper's turn
    if(R.wait){toast(t('The keeper waits','Ocakçı bekliyor'));await wait(400)}
    for(const q of R.k){if(q.none){kick('kd',.3);Snd.play('no');await wait(260);continue}await keeperWalk(q)}
    if(R.push!==undefined){view.pos[R.push]=25;vcount();Snd.play('hit');await wait(320)}}
  const end=R.end;view=null;shown.live=1;if(end==='won'){Snd.play('win');await wait(250);busy--;Snd.mood('shop')}else if(end==='lost'){Snd.play('lose');Snd.mood('menu');runOver();busy--}else{mark.clear();await rollAnim(S.T.dice.map((d,j)=>j));look();busy--}save()}
const bossWas=(v,k)=>v.boss===k&&!v.mute;const vcount=()=>{const S2={...S,T:view,men:view.men};count(S2)};
const scoreXY=()=>LAND?[L.left[0]+L.left[2]/2,L.left[1]+96]:[L.score[0]+46,L.score[1]+14];
async function keeperWalk(q){const T=view,f=q.from?manXY(q.from,Math.max(0,T.kp[q.from]-1),T.kp[q.from],1):manXY(0,T.kbar-1,T.kbar,2);if(q.from)T.kp[q.from]--;else T.kbar--;const n=q.to>24?T.koff:T.kp[q.to],to=manXY(q.to>24?26:q.to,n,n+1,1);kick('kd',.35);Snd.play('lift');await new Promise(r=>{flyMan('m_foe',f[0],f[1],to[0],to[1],.42/(P0.opt.speed||1)*(fast?.3:1),r)});
  if(q.to>24)T.koff++;else{if(q.hit>=0){T.pos[q.hit]=25;vcount();Snd.play('hit');shake(4);spark(to[0],to[1],18,[0xff4a3c,0xffd24a],90);word(to[0],to[1]-10,t('HIT','KIRDI'),0xff6a5a)}else Snd.play('put');T.kp[q.to]++}await wait(q.hit>=0?420:120)}
// ---------- phases
async function sit(){busy++;Snd.mood(S.table===2?'boss':'calm');startTable(S);if(S.teach===1){S.teach=2;teachTable()}if(S.table===2)Snd.play('deep');scene='run';shown={p:0,h:1,live:1};paintBoard();const n=S.T.pos.length;view=null;AC.clear();mark.clear();await wait(60);await rollAnim(S.T.dice.map((d,j)=>j));look();save();busy--}
function runOver(){const r={d:Date.now(),b:S.board,t:S.tea,n:S.night,w:S.won,best:S.best,s:S.seed,dare:S.dare};P0.past.unshift(r);P0.past.length=Math.min(P0.past.length,30);if(S.daily){const o=P0.daily[S.daily];const v=S.night*3+S.table;if(o===undefined||v>o)P0.daily[S.daily]=v}checkGoals()}
function wonRun(){if(S.dare)P0.dares[S.dare]=1;else P0.wins[S.board]=Math.max(P0.wins[S.board]||0,S.tea+1);if(!S.logged){S.logged=1}checkGoals()}
function begin_(o){if(S&&S.phase!=='lost'&&S.phase!=='won'&&S.st.turn&&!S.demo)runOver();locks();S=newRun(o);if(!P0.teach.done&&!o.dare&&!o.daily)S.teach=1;scene='run';PG.length=0;AC.clear();view=null;paintBoard();Snd.mood('shop');checkGoals();save()}
