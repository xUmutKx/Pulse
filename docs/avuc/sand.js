/* Handful of World: the flat look, the wooden dress and others, things to be found, and the giant crab. Runs after main. */
'use strict';
if(!OPT.dressed){OPT.dressed=1;OPT.sharp=1;OPT.theme='wood';saveOpt()}
/* ---- the dress of the panels ---- */
const THEMES=[['wood','Wood','Ahşap'],['night','Night','Gece'],['stone','Stone','Taş'],['leaf','Leaf','Yaprak']];
const dress=()=>{document.documentElement.dataset.theme=OPT.theme||'wood';const m=document.querySelector('meta[name=theme-color]');if(m)m.content=getComputedStyle(document.documentElement).getPropertyValue('--deep').trim()};
/* ---- flat ground: the classic look. The tall one stays in the settings ---- */
const yTall=yOf;
yOf=function(i){return OPT.d3?yTall(i):lev[i]<3?-.02:top_[i]===TOP.wall?.3:0};
const relook=()=>{if(!N)return;DIRTY.mesh.fill(1);DIRTY.prop.fill(1);V.pt=OPT.d3?1.16:1.32};
const beginBase=GAME.begin;GAME.begin=(...a)=>{beginBase(...a);if(!OPT.d3){V.pt=1.32;V.pitch=1.4}crabOff();found()};
/* ---- what has been found ---- */
const FOUND=new Set(LS.json('.found',[])),LOCKS=['folk','beast','foe'];
const locked=p=>LOCKS.includes(p.tab)&&!OPT.all&&PW.filter(q=>q.tab===p.tab).indexOf(p)>=4&&!FOUND.has(p.k);
const keepFound=()=>LS.set('.found',JSON.stringify([...FOUND]));
function find(){const l=PW.filter(locked);if(!l.length)return;const p=l[ri(Math.min(3,l.length))];FOUND.add(p.k);keepFound();if(GAME.on){UI.say(`<b>${t('Found','Keşfedildi')}: ${esc(L(p.n))}</b>`,3200,'feat');$('#tools')._t='';tabs()}}
function found(){}
const tickBase=tickWorld;
tickWorld=function(){tickBase();if(GAME.on&&WD.tick%(YEAR*3)===0&&!WD.trial)find()};
const pickBase=pickTool;
pickTool=function(k){if(locked(PK[k])){UI.say(t('Not found yet: let the years pass','Daha keşfedilmedi: yıllar geçsin'),1800);return}pickBase(k)};
const tabsBase=tabs;
tabs=function(){tabsBase();for(const b of $('#tools').children){const p=PK[b.dataset.p];if(p)b.classList.toggle('lock',locked(p))}};
/* ---- fireworks, and a charge that goes off by itself ---- */
const FCOL=[[240,80,80],[250,200,70],[90,200,240],[150,230,110],[230,120,240],[250,250,250]];
EVT.fwork=e=>{e.t++;if(e.t<26){e.z+=.55;fxP('flame',e.x,e.y,e.z,rr(-.2,.2),rr(-.2,.2),-1,{s:.35});return false}const c=pick(FCOL),c2=pick(FCOL);for(let i=0;i<70;i++){const a=i/70*TAU*3,s=rr(2,5);fxP('confet',e.x,e.y,e.z,Math.cos(a)*s,Math.sin(a)*s*.6,Math.sin(i*1.7)*s*.7,{c:i%2?c:c2})}fxAt2('flash',e.x,e.y,e.z);sfx3('boom',e.x,e.y);return true};
const rocketUp=(x,y)=>event('fwork',x,y,{z:yAt(x,y)+.5,t:0});
pw('ruin','fwork','Fireworks','Havai fişek','d',(x,y)=>{rocketUp(x,y);for(let n=1;n<5;n++)setTimeoutT(n*4,()=>rocketUp(x+rr(-5,5),y+rr(-5,5)))},['Only for joy.','Yalnız eğlence için.'],{ic:'bomb',rate:8});
pw('ruin','tntx','TNT','TNT','d',(x,y)=>{setTimeoutT(12,()=>boom(x,y,4.5,160));for(let n=0;n<12;n++)setTimeoutT(n,()=>fxP('flame',x,y,yAt(x,y)+.6,rr(-.6,.6),rr(-.6,.6),2,{s:.3}))},['Goes off a moment later.','Biraz sonra patlar.'],{ic:'tntp',rate:12});
pw('bless','grow','Growing draught','Büyüme iksiri','b',i=>{for(const u of U)if((u.x|0)===i%W&&(u.y|0)===(i/W|0)&&addTrait(u,'giant'))fxAt(i,'plus')},['Makes a giant of whoever it touches.','Değdiği kim olursa dev olur.'],{ic:'plus'});
pw('bless','shrink','Shrinking draught','Küçülme iksiri','b',i=>{for(const u of U)if((u.x|0)===i%W&&(u.y|0)===(i/W|0)&&addTrait(u,'tiny'))fxAt(i,'plus')},['Makes whoever it touches tiny.','Değdiği kim olursa minicik olur.'],{ic:'plus'});
/* ---- the giant crab: walk it about, strike with either claw ---- */
let CRAB=null;const CCV=document.createElement('canvas'),CUI=document.createElement('div');CCV.id='crabc';CUI.id='crabui';CCV.hidden=CUI.hidden=true;
CUI.innerHTML=`<div id="cstick"><u></u></div><button class="btn cl" data-c="0" aria-label="${t('Left claw','Sol kıskaç')}"></button><button class="btn cr" data-c="1" aria-label="${t('Right claw','Sağ kıskaç')}"></button><button class="btn cx" data-c="x" aria-label="${t('Send it away','Gönder')}">✕</button>`;
/* A shore crab painted a pixel at a time: rounded shapes lit from the upper left, every part edged. Each half is
   painted by the same hand and the right one mirrored, so the two sides match; only the claws and the step differ. */
const CW_=176,CH_=112,CRS=['#d9542f','#f27a3c','#ffa559','#ffd08a'],CRD=['#8e241c','#b03422','#cd4829','#e4683a'],CRL=['#c89870','#e8c090','#f8dcb0','#fff0d4'],CRCACHE=new Map();
function crabHalf(step,strikeK){const N_=CW_/2*CH_,id=new Uint8Array(N_),col=new Array(N_),hw=CW_/2;let part=0;
  const put=(x,y,c)=>{if(x<0||y<0||x>=hw||y>=CH_)return;const q=y*hw+x;id[q]=part;col[q]=c};
  const shade=(nx,ny,x,y,R_)=>R_[clamp((1.55-nx*1.1-ny*1.6+(((x+y)&1)?.22:-.22))|0,0,3)];
  /* a tapered limb from a to b */const limb=(ax,ay,bx,by,ra,rb,R_)=>{part++;const dx=bx-ax,dy=by-ay,L2=dx*dx+dy*dy||1,m=Math.max(ra,rb);for(let y=Math.floor(Math.min(ay,by)-m);y<=Math.max(ay,by)+m;y++)for(let x=Math.floor(Math.min(ax,bx)-m);x<=Math.max(ax,bx)+m;x++){const k=clamp(((x-ax)*dx+(y-ay)*dy)/L2,0,1),px=ax+dx*k,py=ay+dy*k,r=ra+(rb-ra)*k,d=Math.hypot(x-px,y-py);if(d<=r)put(x,y,shade((x-px)/r,(y-py)/r,x,y,R_))}};
  const oval=(cx,cy,rx,ry,R_)=>{part++;for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const u=(x-cx)/rx,v=(y-cy)/ry;if(u*u+v*v<=1)put(x,y,shade(u*.8,v,x,y,R_))}};
  /* four walking legs, three joints each, the pale tip on the sand */
  for(let i=3;i>=0;i--){const up=Math.sin(step+i*1.7)*3,sx=50+i*3,sy=62+i*7,kx=27-i*1.5+i*i*.6,ky=50+i*12-up,fx=11+i*3,fy=66+i*12-up,tx=7+i*6,ty=80+i*10-up;limb(sx,sy,kx,ky,5,4,CRD);limb(kx,ky,fx,fy,4.3,3,CRS);limb(fx,fy,tx,ty,2.8,.8,CRL);oval(kx,ky,3.4,3.4,CRS)}
  /* the shell, wider than long, toothed along the front */
  for(const[x,y]of[[39,50],[46,43],[55,39],[64,37]])limb(x+7,y+7,x-3,y-4,4,.6,CRS);
  oval(hw+1,62,50,27,CRS);oval(hw+1,73,44,16,CRD);oval(hw+1,58,44,21,CRS);
  for(const[x,y,r]of[[58,52,4],[71,47,3],[66,62,5],[80,55,3],[50,62,3],[76,68,3.5]])oval(x,y,r,r*.7,y<56?[CRS[1],CRS[2],CRS[3],CRS[3]]:CRD);
  /* mouth parts and the belly edge */limb(hw-9,80,hw-4,88,4,2.5,CRL);limb(hw-1,81,hw-1,89,2.5,2,CRL);
  /* eye on a short stalk */limb(75,44,73,28,3.4,2.8,CRS);oval(73,26,6,6.5,['#08060a','#140c14','#2a1c2a','#4a3448']);part++;put(71,23,'#fff');put(72,23,'#fff');put(71,24,'#fff');put(75,28,'#8a7a90');limb(79,45,88,31,.7,.7,CRD);
  /* the arm and the great claw; striking, it swings down and shuts */
  const d=strikeK*30,ex=20,ey=46+d*.55,cx=22+strikeK*7,cy=25+d;limb(42,62,ex,ey,7,6,CRD);oval(ex,ey,6,6,CRS);limb(ex,ey,cx,cy+9,6,8,CRS);
  oval(cx,cy+3,14,13,CRS);oval(cx-3,cy,8,7,[CRS[1],CRS[2],CRS[2],CRS[3]]);const open_=(1-strikeK)*5;
  limb(cx-8,cy-4,cx-9-open_,cy-17,6.5,3.5,CRS);limb(cx-9-open_,cy-17,cx-3-open_*.4,cy-24,3.5,.7,CRL);
  limb(cx+7,cy-5,cx+10+open_,cy-16,5.5,3,CRS);limb(cx+10+open_,cy-16,cx+4+open_*.4,cy-23,3,.6,CRL);
  part++;for(let n=0;n<3;n++){const y=cy-9-n*4;for(let q=0;q<2;q++){put((cx-4-open_*.7)+q|0,y,'#fff0d4');put((cx+5+open_*.7)-q|0,y+1,'#fff0d4')}}
  for(const[x,y]of[[cx-6,cy+8],[cx+1,cy+11],[cx+7,cy+6]]){oval(x,y,1.6,1.4,CRL)}
  /* edges: dark where a part ends against the air, a softer line where it lies on another */
  const out=col.slice();for(let y=0;y<CH_;y++)for(let x=0;x<hw;x++){const q=y*hw+x;const nb=[[x-1,y],[x+1,y],[x,y-1],[x,y+1]];if(!id[q]){if(nb.some(([a,b])=>a>=0&&b>=0&&a<hw&&b<CH_&&id[b*hw+a]))out[q]='#3a0c10'}else if(nb.some(([a,b])=>a>=0&&b>=0&&a<hw&&b<CH_&&id[b*hw+a]>id[q]))out[q]='#6a1a16'}
  const c=document.createElement('canvas');c.width=hw;c.height=CH_;const g=c.getContext('2d');for(let q=0;q<N_;q++)if(out[q]){g.fillStyle=out[q];g.fillRect(q%hw,q/hw|0,1,1)}return c}
const crabPart=(st,k)=>{const key=st*10+k;let c=CRCACHE.get(key);if(!c){c=crabHalf(st*Math.PI/4,k/6);CRCACHE.set(key,c)}return c};
function crabPic(g,wk,s0,s1){g.clearRect(0,0,CW_,CH_);const st=Math.round(wk*3/(Math.PI/4))&7,ot=(st+4)&7;g.drawImage(crabPart(st,Math.round(s0*6)),0,0);g.save();g.translate(CW_,0);g.scale(-1,1);g.drawImage(crabPart(ot,Math.round(s1*6)),0,0);g.restore()}
function crabOn(x,y){if(!GAME.on)return;CRAB={x,y,jx:0,jy:0,s:[0,0],wk:0,keys:{}};shut();CCV.hidden=CUI.hidden=false;$('#dock')&&($('#dock').style.display='none');V.dist=clamp(46,V.dmin,V.dmax);V.cx=x;V.cy=y;GAME.foll=false;quake(.4);sfx3('horn',x,y)}
function crabOff(){CRAB=null;CCV.hidden=CUI.hidden=true;$('#dock')&&($('#dock').style.display='')}
function strike(side){const c=CRAB;if(!c||c.s[side]>0)return;c.s[side]=1.001;setTimeout(()=>{if(CRAB!==c)return;const x=clamp(c.x+(side?3:-3),1,W-2),y=clamp(c.y+1.5,1,H-2);boom(x,y,2.6,120);quake(.35)},110)}
let cwas=performance.now();
function crabStep(now){requestAnimationFrame(crabStep);const dt=Math.min(.05,(now-cwas)/1000);cwas=now;const c=CRAB;if(!c)return;if(!GAME.on){crabOff();return}
  const k=c.keys,x=c.jx+(k.ArrowRight||k.KeyD?1:0)-(k.ArrowLeft||k.KeyA?1:0),y=c.jy+(k.ArrowDown||k.KeyS?1:0)-(k.ArrowUp||k.KeyW?1:0),l=Math.hypot(x,y);
  if(l>.15){const v=9*dt/Math.max(1,l);c.x=clamp(c.x+x*v,2,W-3);c.y=clamp(c.y+y*v,2,H-3);c.wk+=dt*9;c.tread=(c.tread||0)+dt;if(c.tread>.28){c.tread=0;brush(c.x|0,c.y|0,1,i=>{if(lev[i]>2){if(obj[i]&&OBJ[obj[i]].g==='t')setObj(i,0);const b=bat[i]&&BL[bat[i]];if(b)hurtB(b,b.max*.4)}});quake(.06)}}
  V.cx+=(c.x-V.cx)*Math.min(1,dt*5);V.cy+=(c.y-V.cy)*Math.min(1,dt*5);
  for(const i of[0,1])if(c.s[i]>0)c.s[i]=Math.max(0,c.s[i]-dt*2.6);
  const h=yAt(c.x,c.y),a=toScreen(c.x-3.6,h,c.y),b=toScreen(c.x+3.6,h,c.y),m=toScreen(c.x,h,c.y);if(!a||!b||!m)return;
  const wd=Math.max(120,(b[0]-a[0])*1.05),ht=wd*CH_/CW_,g=CCV.getContext('2d'),sw=v=>v>0?Math.sin(Math.min(1,(1-v)*2.2)*Math.PI/2)*Math.min(1,v*2.5):0;crabPic(g,c.wk,sw(c.s[0]),sw(c.s[1]));
  CCV.style.width=wd+'px';CCV.style.height=ht+'px';CCV.style.transform=`translate(${m[0]-wd/2}px,${m[1]-ht*.72}px)`}
(()=>{CCV.width=CW_;CCV.height=CH_;document.body.append(CCV,CUI);requestAnimationFrame(crabStep);
  const st=CUI.querySelector('#cstick');let id=null;const move=e=>{const r=st.getBoundingClientRect();let x=(e.clientX-r.left-r.width/2)/(r.width/2),y=(e.clientY-r.top-r.height/2)/(r.height/2);const l=Math.hypot(x,y);if(l>1){x/=l;y/=l}CRAB.jx=x;CRAB.jy=y;st.firstChild.style.transform=`translate(${x*36}px,${y*36}px)`},up=()=>{id=null;if(CRAB)CRAB.jx=CRAB.jy=0;st.firstChild.style.transform=''};
  st.addEventListener('pointerdown',e=>{if(!CRAB)return;e.preventDefault();id=e.pointerId;st.setPointerCapture(id);move(e)});st.addEventListener('pointermove',e=>{if(CRAB&&e.pointerId===id)move(e)});st.addEventListener('pointerup',up);st.addEventListener('pointercancel',up);
  CUI.addEventListener('pointerdown',e=>{const b=e.target.closest('[data-c]');if(!b)return;e.preventDefault();if(b.dataset.c==='x')crabOff();else strike(+b.dataset.c)});
  for(const b of CUI.querySelectorAll('.cl,.cr')){const p=new P(16,16),m=b.classList.contains('cr');for(const[x,y,w,h,col]of[[3,6,10,9,'#4a0f10'],[4,7,8,7,'#d8432c'],[3,1,4,6,'#4a0f10'],[4,2,2,5,'#f07a48'],[10,2,4,5,'#4a0f10'],[11,3,2,4,'#a8261f'],[5,8,3,2,'#f07a48']])for(let i=0;i<w;i++)for(let j=0;j<h;j++)p.px(m?15-x-i:x+i,y+j,col);b.append(pic(p,4))}
  addEventListener('keydown',e=>{if(!CRAB)return;if(e.code==='Escape')crabOff();else if(e.code==='KeyZ')strike(0);else if(e.code==='KeyX')strike(1);else CRAB.keys[e.code]=1});addEventListener('keyup',e=>{if(CRAB)CRAB.keys[e.code]=0})})();
pw('ruin','gcrab','Giant crab','Dev yengeç','d',(x,y)=>{if(!CRAB)crabOn(x,y)},['You drive it: walk, and strike with the claws.','Sen yönetirsin: yürü, kıskaçlarla vur.'],{ic:'crab',rate:1});
const titleBase=GAME.title;GAME.title=(...a)=>{crabOff();titleBase(...a);relook()};
/* ---- settings: dress, tall or flat, and the little seal that opens everything ---- */
{const optsBase=WIN.opts;let taps=0;
  WIN.opts=(...a)=>{optsBase(...a);const box=document.querySelector('#win .in');if(!box)return;const d=document.createElement('div');d.innerHTML=`<h3>${t('Dress','Görünüm')}</h3><div class="row">${THEMES.map(x=>`<button class="btn sm${(OPT.theme||'wood')===x[0]?' on':''}" data-a="theme" data-v="${x[0]}">${t(x[1],x[2])}</button>`).join('')}</div><button class="tog${OPT.d3?' on':''}" data-a="d3"><span>${t('Tall ground (3D)','Yükseltili zemin (3B)')}</span><u></u></button>`;box.prepend(d);
    const seal=document.createElement('button');seal.className='seal';seal.dataset.a='seal';seal.setAttribute('aria-label',t('Handful of World','Bir Avuç Dünya'));seal.append(sign('hand',56));box.append(seal)};
  DO.theme=v=>{OPT.theme=v;saveOpt();dress();WIN.opts()};DO.d3=()=>{OPT.d3=OPT.d3?0:1;saveOpt();relook();WIN.opts()};
  DO.seal=()=>{if(OPT.all)return UI.say(t('Everything is open','Her şey açık'),1500);if(++taps>=7){OPT.all=1;saveOpt();$('#tools')._t='';if(GAME.on)tabs();UI.say(`<b>${t('Everything is open','Her şey açıldı')}</b>`,3000,'feat')}else if(taps>3)UI.say(String(7-taps),700)}}
dress();relook();
