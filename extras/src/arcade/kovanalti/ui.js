'use strict';
// Kovan Altı: thumbs and keys, the panels (all painted on the canvas), the people, the map and the endings.
const IN={l:0,r:0,u:0,d:0,j:0,a:0,k:0,s:0,q:{},press(k){if(!this[k]){this[k]=1;this.q[k]=1}},lift(k){this[k]=0},take(k){const v=this.q[k]|0;this.q[k]=0;return v},clear(){for(const k of'lrudjaks'){this[k]=0;this.q[k]=0}}};
let SCR=null,HITS=[],DIRTY=true,SNAP=null,TOUCH=true,toastMsg=null;
const toast=x=>{toastMsg={x,t:2.4};DIRTY=true};
// ---------- where the thumbs go
function pads(){const R=VW-SAFE.r,B=VH-SAFE.b,k=clamp(Math.min(VW,VH)/400,.85,1.15);return{j:{x:R-60*k,y:B-70*k,r:45*k,i:'jump'},a:{x:R-157*k,y:B-62*k,r:37*k,i:'needle'},k:{x:R-55*k,y:B-177*k,r:32*k,i:'dash'},s:{x:R-145*k,y:B-159*k,r:32*k,i:'drop'}}}
const topPads=()=>({menu:{x:VW-SAFE.r-30,y:SAFE.t+31,r:21,i:'pause'},map:{x:VW-SAFE.r-82,y:SAFE.t+31,r:21,i:'map'}});
const talkPad=()=>{const o=nearTalk();if(!o)return null;const txt=o.k==='bench'?t('Rest','Dinlen'):o.k==='stone'?t('Read','Oku'):o.k==='throne'?t('Decide','Karar ver'):o.k==='station'?t('Travel','Yolculuk'):t('Talk','Konuş');const w=textW(txt,13)+54,h=40;return{x:(VW-w)/2,y:VH>VW?VH-SAFE.b-276:VH-SAFE.b-62,w,h,txt,o}};
const stickHome=()=>({x:SAFE.l+86,y:VH-SAFE.b-98});
let sid=null,so=null,sp=null;const fingers=new Map();
const inC=(c,x,y,pad)=>Math.hypot(x-c.x,y-c.y)<c.r+(pad||0);
function under(x,y){const P_=pads();let best=null,bd=22;for(const k in P_){const d=Math.hypot(x-P_[k].x,y-P_[k].y)-P_[k].r;if(d<bd){bd=d;best=k}}return best}
function acting(){const on=new Set(fingers.values());for(const k of['j','a','k','s'])on.has(k)?IN.press(k):IN.lift(k)}
function steerStick(x,y){let dx=x-so.x,dy=y-so.y;const m=Math.hypot(dx,dy);if(m>54){so.x+=dx*(1-54/m);so.y+=dy*(1-54/m);dx*=54/m;dy*=54/m}sp={x:dx,y:dy};const set=(k,v)=>v?IN.press(k):IN.lift(k);set('l',dx<-11);set('r',dx>11);set('u',dy<-30&&-dy>Math.abs(dx)*.8);set('d',dy>30&&dy>Math.abs(dx)*.8)}
let drag=null;
cv.addEventListener('pointerdown',e=>{e.preventDefault();wake();const x=e.clientX,y=e.clientY;TOUCH=e.pointerType!=='mouse';
  if(SCR){drag={id:e.pointerId,x,y,s:SCR.scroll,moved:false};return}
  const tp=topPads();if(inC(tp.menu,x,y,6)){menu();return}if(inC(tp.map,x,y,6)){mapScreen();return}
  const tk=talkPad();if(tk&&x>tk.x-8&&x<tk.x+tk.w+8&&y>tk.y-8&&y<tk.y+tk.h+8){talk(tk.o);return}
  const k=under(x,y);if(k){fingers.set(e.pointerId,k);acting()}else if(x<VW*.48&&y>VH*.3&&sid===null){sid=e.pointerId;so={x,y};steerStick(x,y)}
  try{cv.setPointerCapture(e.pointerId)}catch(_){}});
cv.addEventListener('pointermove',e=>{const x=e.clientX,y=e.clientY;if(SCR){if(drag&&drag.id===e.pointerId){if(Math.abs(y-drag.y)>8)drag.moved=true;if(drag.moved){SCR.scroll=clamp(drag.s+drag.y-y,0,SCR.max||0);DIRTY=true}}return}
  if(e.pointerId===sid)steerStick(x,y);else if(fingers.has(e.pointerId)){const k=under(x,y);if(k&&k!==fingers.get(e.pointerId)){fingers.set(e.pointerId,k);acting()}}});
function lift(e){if(e.type==='pointerup')wake();if(SCR&&drag&&drag.id===e.pointerId){const d=drag;drag=null;if(!d.moved&&e.type!=='pointercancel'){const h=[...HITS].reverse().find(h=>e.clientX>=h.x&&e.clientX<=h.x+h.w&&e.clientY>=h.y&&e.clientY<=h.y+h.h);if(h&&!h.dis){wake();snd('pick');h.fn()}}return}
  if(e.pointerId===sid){sid=null;sp=null;for(const k of'lrud')IN.lift(k)}if(fingers.delete(e.pointerId))acting()}
cv.addEventListener('pointerup',lift);cv.addEventListener('pointercancel',lift);
cv.addEventListener('wheel',e=>{if(SCR){SCR.scroll=clamp(SCR.scroll+e.deltaY,0,SCR.max||0);DIRTY=true}});
addEventListener('contextmenu',e=>e.preventDefault());
// ---------- keys and gamepad
const KEYS={ArrowLeft:'l',ArrowRight:'r',ArrowUp:'u',ArrowDown:'d',z:'j',Z:'j',' ':'j',x:'a',X:'a',c:'k',C:'k',Shift:'k',a:'s',A:'s',v:'s'};
function focus(d){const n=HITS.length;if(!n)return;SCR.focus=((SCR.focus<0?(d>0?-1:0):SCR.focus)+d+n)%n;const h=HITS[SCR.focus];if(h.inner){if(h.y<SCR.top)SCR.scroll-=SCR.top-h.y+8;if(h.y+h.h>SCR.bot)SCR.scroll+=h.y+h.h-SCR.bot+8;SCR.scroll=clamp(SCR.scroll,0,SCR.max||0)}DIRTY=true}
function accept(){const h=HITS[SCR.focus<0?HITS.length-1:SCR.focus];if(h&&!h.dis){snd('pick');h.fn()}}
addEventListener('keydown',e=>{wake();if(SCR){e.preventDefault();if(e.key==='Escape')back();else if(e.key==='ArrowDown'||e.key==='ArrowRight'||e.key==='Tab')focus(1);else if(e.key==='ArrowUp'||e.key==='ArrowLeft')focus(-1);else if((e.key==='Enter'||e.key===' '||e.key==='z')&&!e.repeat)accept();else if(e.key==='m'&&SCR.name==='map')close();return}
  TOUCH=false;if(e.key==='Escape'){menu();return}if(e.key==='m'||e.key==='M'){mapScreen();return}
  if((e.key==='ArrowUp'||e.key==='Enter')&&!e.repeat&&nearTalk()){talk(nearTalk());return}const k=KEYS[e.key];if(k){e.preventDefault();if(!e.repeat)IN.press(k)}});
addEventListener('keyup',e=>{const k=KEYS[e.key];if(k)IN.lift(k)});
let padWas={};function pad(){let gp=null;try{gp=navigator.getGamepads&&[...navigator.getGamepads()].find(Boolean)}catch(e){}if(!gp)return;const b=i=>!!(gp.buttons[i]&&gp.buttons[i].pressed);
  const now={l:gp.axes[0]<-.4||b(14),r:gp.axes[0]>.4||b(15),u:gp.axes[1]<-.5||b(12),d:gp.axes[1]>.5||b(13),j:b(0),a:b(2),k:b(1)||b(7),s:b(3),st:b(9)};
  for(const k in now){const down=now[k]&&!padWas[k],up=!now[k]&&padWas[k];if(k==='st'){if(down)SCR?back():menu()}else if(SCR){if(down){if(k==='d'||k==='r')focus(1);else if(k==='u'||k==='l')focus(-1);else if(k==='j')accept();else if(k==='k')back()}}else{if(down){IN.press(k);if(k==='u'&&nearTalk())talk(nearTalk())}else if(up)IN.lift(k)}}
  padWas=now}
// ---------- panels: a list of blocks, measured and then painted
function panel(blocks,foot,opt){opt=opt||{};if(!SCR&&!opt.noSnap)SNAP=null;PAUSE=true;IN.clear();fingers.clear();sid=null;sp=null;SCR={blocks,foot:foot||[],scroll:opt.keep&&SCR?SCR.scroll:0,focus:-1,name:opt.name||'',low:opt.low,paper:opt.paper,bare:opt.bare,back:opt.back||null,born:time};HITS=[];DIRTY=true}
function close(){SCR=null;HITS=[];PAUSE=false;IN.clear();SNAP=null}
function back(){if(!SCR||SCR.name==='title'||SCR.name==='end'||SCR.name==='tale')return;if(SCR.back)SCR.back();else close()}
const B=(label,fn,o)=>({t:label,fn,...o});
// each block: returns its height; paints when draw is true
function block(b,x,y,w,draw){
  switch(b.k){
  case'title':{const h=fitH(b.s,b.h||19,w);if(draw)printed(g,b.s,x+w/2,y+8,h,.5);return h+22}
  case'who':{const h=fitH(b.s,13,w-40);if(draw){comb(g,x+8,y+12,8,HONEY,INK);letter(g,b.s,x+22,y+6,h,INK,0)}return 30}
  case'text':{const fs=b.size||15;g.font=(b.italic?'italic ':'')+fs+'px '+SERIF;const lines=wrap(g,b.s,w-8),lh=fs*1.42;if(draw){g.fillStyle=b.col||(b.dim?SOFT:INK);g.textBaseline='middle';g.textAlign=b.left?'left':'center';lines.forEach((l,i)=>g.fillText(l,b.left?x+4:x+w/2,y+4+lh*i+lh/2))}return lines.length*lh+10}
  case'pic':{const h=Math.min(b.h||200,VH*.36,w*.62);if(draw){g.save();g.translate(x,y);roughPath(g,0,0,w,h,10,5,1.5);g.save();g.clip();picture(g,b.name,w,h,time);g.restore();roughPath(g,0,0,w,h,10,5,1.5);g.strokeStyle=INK;g.lineWidth=5;g.stroke();g.strokeStyle=HONEY;g.lineWidth=2;g.stroke();g.restore()}return h+10}
  case'folk':{if(draw){g.save();g.translate(x+w/2,y+76);g.scale(1.35,1.35);drawFolk(g,b.reg,0,0,time);g.restore()}return 90}
  case'icon':{if(draw){comb(g,x+w/2+3,y+37,32,INK,null);comb(g,x+w/2,y+34,32,HONEY,INK);icon(g,b.name,x+w/2,y+34,40)}return 74}
  case'res':{const items=b.list;g.font='15px '+SERIF;const ws=items.map(([ic,tx])=>26+textW(tx,11)+14),tot=ws.reduce((a,c)=>a+c,0);if(draw){let cx=x+(w-tot)/2;items.forEach(([ic,tx],i)=>{roughPath(g,cx+2,y+2,ws[i]-6,26,12,i+3,.8);g.fillStyle=CREAM;g.fill();g.strokeStyle=INK;g.lineWidth=1.2;g.stroke();icon(g,ic,cx+17,y+15,18);letter(g,tx,cx+30,y+9.5,11,INK,0);cx+=ws[i]})}return 36}
  case'pips':{const n=Math.max(b.n,b.used);if(draw){const x0=x+w/2-n*11;for(let i=0;i<n;i++){comb(g,x0+i*22+11,y+12,9,CREAM,i<b.n?INK:'#c83828');if(i<b.used)comb(g,x0+i*22+11,y+12,5.5,HONEY)}}return 30}
  case'rows':{const cols=w>470?2:1,cw=(w-(cols-1)*8)/cols;let cy=y;for(let i=0;i<b.list.length;i+=cols){const row=b.list.slice(i,i+cols).map(r=>{g.font='12.5px '+SERIF;const sub=r.sub?wrap(g,r.sub,cw-(r.icon?52:20)-(r.val?58:8)):[];return{r,sub,h:Math.max(46,28+sub.length*15)}});const rh=Math.max(...row.map(q=>q.h));
      if(draw)row.forEach((q,c)=>{const r=q.r,rx=x+c*(cw+8);const idx=HITS.length;if(r.fn)HITS.push({x:rx,y:cy,w:cw,h:rh,fn:r.fn,dis:r.dis,inner:true,label:r.t});plank(g,rx,cy,cw,rh,r.dis?'off':r.on?'go':'wood',i*7+c+3,SCR.focus===idx&&r.fn);g.globalAlpha=r.dis?.5:1;let tx=rx+14;if(r.icon){icon(g,r.icon,rx+27,cy+rh/2,28);tx=rx+46}
          const vw_=r.val?textW(r.val,11)+(r.valIcon?36:20):0;const th=fitH(r.t,11.5,rx+cw-tx-vw_-6);letter(g,r.t,tx,cy+(q.sub.length?11:rh/2-th/2),th,INK,0);g.font='12.5px '+SERIF;g.textAlign='left';g.textBaseline='middle';g.fillStyle=r.on?INK:SOFT;q.sub.forEach((l,k)=>g.fillText(l,tx,cy+31+k*15));
          if(r.val){letter(g,r.val,rx+cw-18,cy+rh/2-5.5,11,r.on?INK:'#8a5200',1);if(r.valIcon)icon(g,r.valIcon,rx+cw-textW(r.val,11)-31,cy+rh/2,16)}g.globalAlpha=1});
      cy+=rh+7}return cy-y+2}
  case'btns':{const col=b.col;let cy=y;const bw=col?Math.min(300,w):0;const list=b.list.filter(Boolean);
      if(col){list.forEach((r,i)=>{const h=r.sub?52:44,rx=x+(w-bw)/2;if(draw){const idx=HITS.length;HITS.push({x:rx,y:cy,w:bw,h,fn:r.fn,dis:r.dis,inner:!b.foot,label:r.t});plank(g,rx,cy,bw,h,r.dis?'off':r.go?'go':'wood',i*5+2,SCR.focus===idx);const th=fitH(r.t,13,bw-(r.icon?84:30));g.globalAlpha=r.dis?.55:1;letter(g,r.t,rx+bw/2,cy+(r.sub?11:h/2-th/2),th,INK,.5);if(r.sub){g.font='italic 12.5px '+SERIF;g.textAlign='center';g.textBaseline='middle';g.fillStyle=r.go?INK:SOFT;g.fillText(r.sub,rx+bw/2,cy+36,bw-24)}if(r.icon)icon(g,r.icon,rx+28,cy+h/2,24);g.globalAlpha=1}cy+=h+9});return cy-y}
      const ws=list.map(r=>Math.max(r.t?textW(r.t,12)+(r.icon?58:36):52,r.sub?textW(r.sub,9)+30:0,70));let rows=[[]],rw=0;list.forEach((r,i)=>{if(rw+ws[i]>w&&rows[rows.length-1].length){rows.push([]);rw=0}rows[rows.length-1].push(i);rw+=ws[i]+9});
      for(const row of rows){const tot=row.reduce((a,i)=>a+ws[i]+9,-9);let cx=x+(w-tot)/2;const h=row.some(i=>list[i].sub)?50:42;for(const i of row){const r=list[i],bwid=Math.min(ws[i],w);if(draw){const idx=HITS.length;HITS.push({x:cx,y:cy,w:bwid,h,fn:r.fn,dis:r.dis,inner:!b.foot,label:r.t||r.icon});plank(g,cx,cy,bwid,h,r.dis?'off':r.go?'go':'wood',i*5+9,SCR.focus===idx);g.globalAlpha=r.dis?.55:1;if(r.t){const tx=cx+bwid/2+(r.icon?11:0),th=fitH(r.t,12,bwid-(r.icon?44:18));letter(g,r.t,tx,cy+(r.sub?11:h/2-th/2),th,INK,.5);if(r.icon)icon(g,r.icon,tx-textW(r.t,th)/2-16,cy+(r.sub?17:h/2),20)}else icon(g,r.icon,cx+bwid/2,cy+h/2,24);if(r.sub)letter(g,r.sub,cx+bwid/2,cy+31,9,r.go?INK:'#8a5200',.5);g.globalAlpha=1}cx+=bwid+9}cy+=h+8}return cy-y}
  case'cards':{const cols=Math.max(2,Math.floor(w/108)),cw=(w-(cols-1)*7)/cols;const rows=Math.ceil(b.list.length/cols),ch=112;if(draw)b.list.forEach((c,i)=>{const cx=x+(i%cols)*(cw+7),cy=y+(i/cols|0)*(ch+7);if(cy>SCR.bot||cy+ch<SCR.top)return;roughPath(g,cx,cy,cw,ch,10,i+2,1.2);g.fillStyle=pat(g,'wood');g.fill();g.strokeStyle=INK;g.lineWidth=2;g.stroke();g.save();g.beginPath();g.rect(cx+3,cy+3,cw-6,78);g.clip();comb(g,cx+cw/2,cy+44,37,'#f6dc92',null);g.translate(cx+cw/2,cy+68);c.draw(g);g.restore();const th=fitH(c.t,9.5,cw-10);letter(g,c.t,cx+cw/2,cy+86,th,INK,.5);if(c.sub)letter(g,c.sub,cx+cw/2,cy+100,8,'#8a5200',.5)});return rows*(ch+7)}
  case'custom':{const h=b.h();if(draw)b.draw(g,x,y,w,h);return h+6}
  case'gap':return b.h||10}
  return 0}
function paintPanel(){const S_=SCR,W=Math.min(640,VW-14-SAFE.l-SAFE.r),pad=18,iw=W-pad*2;const blocks=S_.blocks,foot=S_.foot.length?{k:'btns',list:S_.foot,foot:1}:null;
  const hs=blocks.map(b=>block(b,0,0,iw,false)),content=hs.reduce((a,c)=>a+c,0),fh=foot?block(foot,0,0,iw,false):0;
  const maxH=VH-14-SAFE.t-SAFE.b-(S_.low?0:8);const H=Math.min(maxH,content+fh+pad*2+(foot?6:0)),x=(VW-W)/2,y=S_.low?VH-SAFE.b-H-8:Math.max(SAFE.t+7,(VH-H)/2);
  const view=H-pad*2-fh-(foot?6:0);S_.max=Math.max(0,content-view);S_.scroll=clamp(S_.scroll,0,S_.max);S_.top=y+pad;S_.bot=y+pad+view;HITS=[];
  if(!S_.bare)frame9(g,x,y,W,H,S_.paper,(S_.name.length+3)*7);
  g.save();g.beginPath();g.rect(x+4,y+pad-6,W-8,view+10);g.clip();let cy=y+pad-S_.scroll;blocks.forEach((b,i)=>{if(cy<S_.bot+20&&cy+hs[i]>S_.top-20||b.k==='rows'||b.k==='cards')block(b,x+pad,cy,iw,true);cy+=hs[i]});g.restore();
  HITS=HITS.filter(h=>!h.inner||h.y+h.h/2>S_.top&&h.y+h.h/2<S_.bot);
  if(S_.max>0){const th=Math.max(24,view*view/content),ty=S_.top+(view-th)*(S_.scroll/S_.max);roughPath(g,x+W-10,ty,4,th,2,3,.3);g.fillStyle=INK;g.fill()}
  if(foot)block(foot,x+pad,y+H-pad-fh+8,iw,true)}
function paintControls(){const tp=topPads();for(const k in tp)seal(tp[k],false,.95);
  const tk=talkPad();if(tk){plank(g,tk.x,tk.y,tk.w,tk.h,'go',4);icon(g,'next',tk.x+24,tk.y+tk.h/2,15);letter(g,tk.txt,tk.x+tk.w/2+9,tk.y+tk.h/2-6.5,13,INK,.5)}
  if(!TOUCH)return;const P_=pads(),on=new Set(fingers.values());for(const k in P_)seal(P_[k],on.has(k),k==='s'&&P.soul<33?.45:.88);
  const h=sid!==null?so:stickHome();g.globalAlpha=sid!==null?.92:.55;comb(g,h.x,h.y,56,'#fff9e8b0',null);comb(g,h.x,h.y,56,null,INK);comb(g,h.x,h.y,48,null,INK);for(let i=0;i<4;i++){const a=i*TAU/4;comb(g,h.x+Math.cos(a)*36,h.y+Math.sin(a)*36,4.6,INK,null)}
  const kx=h.x+(sp?sp.x*.8:0),ky=h.y+(sp?sp.y*.8:0);comb(g,kx+2,ky+3,23,INK,null);comb(g,kx,ky,23,HONEY,INK);comb(g,kx,ky,10,CREAM,INK);g.globalAlpha=1}
// a cell of a button
const SEALS=new Map();
function stamp(key,w,h,paint){const k=key+'@'+DPR;let im=SEALS.get(k);if(!im){im=document.createElement('canvas');im.width=Math.ceil(w*DPR);im.height=Math.ceil(h*DPR);const q=im.getContext('2d');q.scale(DPR,DPR);q.translate(w/2,h/2);paint(q);SEALS.set(k,im)}return im}
function seal(c,down,al){const w=c.r*2+16;g.globalAlpha=al;g.drawImage(stamp(c.i+c.r.toFixed(1)+(down?'d':''),w,w,q=>paintSeal(q,{x:0,y:0,r:c.r,i:c.i},down)),c.x-w/2,c.y-w/2,w,w);g.globalAlpha=1}
function paintSeal(g,c,down){const r=c.r*1.08,d=down?2:0;comb(g,c.x+2,c.y+4,r,INK,null);comb(g,c.x+d,c.y+d,r,down?HONEY:CREAM,null);comb(g,c.x+d,c.y+d,r,null,INK);comb(g,c.x+d,c.y+d,r-5,null,down?INK:HONEY);icon(g,c.i,c.x+d,c.y+d,c.r*1.12)}
function paintToast(dt){if(!toastMsg)return;toastMsg.t-=dt;if(toastMsg.t<0){toastMsg=null;DIRTY=true;return}const x=toastMsg.x,h=fitH(x,12,VW-60),w=textW(x,h)+36,px=(VW-w)/2,py=SAFE.t+(VH>VW?150:62);g.globalAlpha=Math.min(1,toastMsg.t*2);plank(g,px,py,w,34,'wood',6);letter(g,x,VW/2,py+17-h/2,h,INK,.5);g.globalAlpha=1}
function snapshot(){SNAP=document.createElement('canvas');SNAP.width=cv.width;SNAP.height=cv.height;const q=SNAP.getContext('2d');draw(0);q.drawImage(cv,0,0)}
function paintScreen(dt){if(SCR.name==='title'){g.setTransform(DPR,0,0,DPR,0,0);coverPage();paintPanel();paintToast(dt);return}
  if(!SNAP||SNAP.width!==cv.width||SNAP.height!==cv.height)snapshot();g.setTransform(1,0,0,1,0,0);g.drawImage(SNAP,0,0);g.setTransform(DPR,0,0,DPR,0,0);
  const q=g.createLinearGradient(0,0,0,VH);q.addColorStop(0,'#f2e9d288');q.addColorStop(1,SCR.low?'#f2e9d2e8':'#f2e9d2aa');g.fillStyle=q;g.fillRect(0,0,VW,VH);
  paintPanel();paintToast(dt)}
const live=()=>SCR&&(SCR.name==='title'||toastMsg||SCR.blocks.some(b=>b.k==='pic'||b.k==='folk'));
// ---------- little helpers for panels
const title_=s=>({k:'title',s}),text_=(s,o)=>({k:'text',s,...o}),ok=fn=>B('',fn||close,{icon:'check',go:1});
const clockText=()=>{const m=S.time/60|0;return(m/60|0)+':'+String(m%60).padStart(2,'0')};
function card(k){const G_=GIFTS[k];const how={dash:t('Tap the gust button to dash.','Atılmak için yel düğmesine dokun.'),claw:t('Jump against a wall, then jump again.','Duvara doğru zıpla, sonra yine zıpla.'),auger:t('Hold down and tap the gust button to dive.','Aşağı tut ve yel düğmesine dokun: yeri delersin.'),wing:t('Jump once more while in the air.','Havadayken bir kez daha zıpla.'),veil:t('Dash through violet veils and through shots.','Mor örtülerin ve atışların içinden atıl.')}[k];
  panel([{k:'icon',name:G_.i},title_(L(G_.n)),text_(how)],[ok(()=>{close();recall(k)})],{name:'tale'})}
function tale(pages,then,o){let i=0;const show=()=>{const[pic,en,tr]=pages[i];panel([{k:'pic',name:pic,h:260},text_(t(en,tr),{size:17})],[B(t('Skip','Geç'),done),B(i<pages.length-1?t('Next','İleri'):t('Onward','Haydi'),()=>{if(++i<pages.length)show();else done()},{go:1,icon:'next'})],{name:'tale',...o})};const done=()=>{close();then&&then()};show()}
const recall=k=>tale(RECALL[k],()=>{});
function memory(id,then){const m=BOSSTALE[id];panel([{k:'who',s:L(BOSSD[id].n)},{k:'custom',h:()=>110,draw:(q,x,y,w)=>{const s=Math.min(1,96/BOSSD[id].h);q.save();q.translate(x+w/2,y+106);q.scale(s,s);drawBoss(q,{id,x:0,y:0,face:1,hit:0,st:'idle'},time);q.restore()}},text_(t(m[2],m[3]),{size:17,italic:1})],[ok(()=>{close();then&&then()})],{name:'tale',low:true})}
function dialog(who,lines,then,head){let i=0;const show=()=>{panel([...(head?[head]:[]),{k:'who',s:who},text_(lines[i],{size:17,left:1})],[B(i<lines.length-1?t('Next','İleri'):'',()=>{if(++i<lines.length)show();else{close();then&&then()}},{go:1,icon:i<lines.length-1?'next':'check'})],{name:'talk',low:true})};show()}
// ---------- the people and places
function talk(o){const reg=RM.reg;snd('pick');
  if(o.k==='bench')return rest(o);
  if(o.k==='stone'){S.read[o.key]=1;const i=o.arg%2;save();return dialog(t('Carved stone','Oyma taş'),[L(STONES[reg][i])])}
  if(o.k==='elder')return elder();
  if(o.k==='folk')return folk(o.reg);
  if(o.k==='shop')return shop();
  if(o.k==='smith')return smith();
  if(o.k==='mapper')return mapper(o.arg||reg);
  if(o.k==='station')return station(o);
  if(o.k==='throne')return chooseEnd()}
function questHave(reg,q){const F=FOLK[reg];return F.kind==='larva'?S.larvae:F.kind==='hunt'?(S.kills[F.foe]||0)-q.base:F.kind==='elite'?S.elites-q.base:F.kind==='stones'?Object.keys(S.read).length:q.got.length}
function folk(reg){const F=FOLK[reg],q=S.q[reg]||(S.q[reg]={s:0,base:0,got:[]}),who=L(F.n),head={k:'folk',reg},say_=a=>a.map(L);
  const finish=()=>{q.s=2;const g_=F.gift;if(g_==='heart'){S.pieces++;P.hp=maxHp()}else if(g_==='piece2'){S.pieces+=2;P.hp=maxHp()}else if(g_==='notch')S.notch++;else if(g_==='wire')S.wire++;else if(g_==='soul'){S.vessel++;P.soul=maxSoul()}else S.pollen+=350;snd('item');toast(L(GIFTWORD[g_]));save()};
  if(q.s===2)return dialog(who,[say_(F.done)[1]],null,head);
  if(q.s===0){q.s=1;q.base=F.kind==='hunt'?S.kills[F.foe]||0:F.kind==='elite'?S.elites:0;save();return dialog(who,say_(F.hi),()=>{toast(t('A new errand','Yeni bir iş'));RM.objs=RM.objs.filter(o=>o.k!=='qthing');const Q=QUEST[reg];Q.things.forEach((s,n)=>{if(s.room===RM.i&&F.kind==='fetch'&&!q.got.includes(n))RM.objs.push({k:'qthing',x:s.x,y:s.y,reg,n,key:RM.i+':q'+n,tm:0})})},head)}
  const have=questHave(reg,q);if(have>=F.need)return dialog(who,say_(F.done),finish,head);
  return dialog(who,[L(F.wait)+'  ('+Math.max(0,have)+'/'+F.need+')'],null,head)}
function elder(){const rew=[[6,()=>{S.pieces+=2;P.hp=maxHp()},t('a whole honeycomb','tam bir petek')],[12,()=>S.notch++,t('a charm loop','bir uğur halkası')],[18,()=>{S.wire+=2;S.pollen+=600},t('old fibres and pollen','eski lifler ve polen')]];
  const due=rew.filter((r,i)=>S.larvae>=r[0]&&!(S.paid&1<<i));const who=t('Old Bee','Yaşlı Arı');
  if(due.length){const i=rew.indexOf(due[0]);S.paid|=1<<i;due[0][1]();save();return dialog(who,[t('You brought them home. Take ','Onları eve getirdin. Al: ')+due[0][2]+'.'],elder)}
  const lines=S.names.length>=4?ELDER2.map(L):ELDER.map(L);const bounty=nextBounty();
  if(bounty)lines.push(bounty.done?t('Fewer of these now, I hear: ','Bunlar azalmış diyorlar: ')+bounty.n+'. '+t('Your pollen: ','Polenin: ')+bounty.pay:t('A favour: thin these out: ','Bir iş: şunları azalt: ')+bounty.n+' ('+bounty.have+'/'+bounty.need+').');
  if(S.larvae<18)lines.push(t('Little ones are lost out there: ','Yavrular dışarıda kayıp: ')+S.larvae+'/18.');
  dialog(who,lines,()=>{if(bounty&&bounty.done){S.bounty=(S.bounty||0)+1;S.pollen+=bounty.pay;save();toast('+'+bounty.pay)}})}
const BNAME={crawl:['Crawler','Sürüngen'],hop:['Hopper','Sıçrayan'],gnat:['Gnat','Sivri'],shell:['Shellback','Kabuklu'],guardlet:['Lost Guard','Yitik Nöbetçi'],spit:['Spitter','Tüküren'],mite:['Mite','Akar'],puffer:['Puffer','Puf'],tar:['Sap Blob','Özsu Topağı'],charge:['Rammer','Toslayan'],skim:['Skimmer','Su Kayan'],drop:['Hanger','Sarkan'],sting:['Wasp','Yabanarısı'],frost:['Rime Wasp','Kırağı Arısı'],louse:['Booklouse','Kitap Biti'],moth:['Moth','Güve'],roller:['Roller','Gübre Yuvarlayan'],sporeling:['Sporeling','Sporcuk'],webber:['Thread Spider','İpli Örümcek'],burrow:['Burrower','Toprak Pusucusu'],ward:['Shield Ant','Kalkanlı Karınca'],wisp:['Wisp','Ateş Böcüğü']};
const BOUNTY=[['crawl',10],['gnat',8],['spit',6],['hop',10],['roller',5],['shell',8],['sporeling',6],['charge',8],['tar',6],['guardlet',10],['webber',5],['sting',10],['ward',6],['moth',10],['wisp',6],['frost',8]];
function nextBounty(){const b=BOUNTY[S.bounty||0];if(!b)return null;const have=Math.min(b[1],S.kills[b[0]]||0);return{n:L(BNAME[b[0]]),have,need:b[1],done:have>=b[1],pay:60+(S.bounty||0)*30}}
const EXI={heart:'heartp',notch:'notch',soul:'soul',wire:'wire'};
function shop(keep){const stock=[];for(const id in CHARMS)if(CHARMS[id][3]&&!S.charms.includes(id))stock.push({id,icon:id,t:L(CHARMS[id][0]),sub:L(CHARMS[id][2])+'  ('+t('slots ','yuva ')+CHARMS[id][1]+')',p:CHARMS[id][3]});
  SHOPEXTRA.forEach(([k,p],i)=>{if(!S.got['buy'+i])stock.push({k,i,icon:EXI[k],t:L(ITEMS[k]),p})});
  const buy=s=>{if(S.pollen<s.p)return;S.pollen-=s.p;if(s.k){S.got['buy'+s.i]=1;if(s.k==='heart'){S.pieces++;if(S.pieces%2===0)P.hp=maxHp()}else if(s.k==='notch')S.notch++;else if(s.k==='soul')S.vessel++;else if(s.k==='wire')S.wire++}else S.charms.push(s.id);snd('item');save();shop(true)};
  panel([title_(t('The Snail’s Stall','Salyangoz Tezgâhı')),{k:'res',list:[['pollen',String(S.pollen)]]},{k:'rows',list:stock.map(s=>({icon:s.icon,t:s.t,sub:s.sub,val:String(s.p),valIcon:'pollen',dis:S.pollen<s.p,fn:()=>buy(s)}))}],[ok()],{name:'shop',keep})}
const UP=[120,260,450,700];
function smith(){const lv=S.needle,cost=UP[lv];const rows=[];
  if(lv<4)rows.push({icon:'needle',t:t('Harden the needle','İğneyi sertleştir'),sub:t('Level ','Kademe ')+(lv+1)+'/5  +  1 '+L(ITEMS.wire),val:String(cost),valIcon:'pollen',dis:S.wire<1||S.pollen<cost,fn:()=>{S.pollen-=cost;S.wire--;S.needle++;snd('item');save();smith()}});
  rows.push({icon:'dash',t:t('Whirl Strike','Fırıl Vuruşu'),sub:t('Hold attack, then let go.','Saldırıyı basılı tut, sonra bırak.'),val:S.arts.spin?'':'200',valIcon:S.arts.spin?'':'pollen',on:S.arts.spin,dis:!S.arts.spin&&S.pollen<200,fn:()=>{if(S.arts.spin)return;S.pollen-=200;S.arts.spin=1;snd('item');save();smith()}});
  rows.push({icon:'jump',t:t('Gust Strike','Yel Vuruşu'),sub:t('Attack while dashing.','Atılırken saldır.'),val:S.arts.lunge?'':'350',valIcon:S.arts.lunge?'':'pollen',on:S.arts.lunge,dis:!S.arts.lunge&&(S.pollen<350||!S.ab.dash),fn:()=>{if(S.arts.lunge)return;S.pollen-=350;S.arts.lunge=1;snd('item');save();smith()}});
  panel([title_(t('The Stag Smith','Geyik Böceği Usta')),{k:'res',list:[['pollen',String(S.pollen)],['wire',String(S.wire)]]},{k:'rows',list:rows}],[ok()],{name:'smith'})}
function mapper(reg){const R=RG[reg],own=S.maps[reg];
  panel([title_(t('The Ink Grub','Mürekkep Tırtılı')),{k:'icon',name:'map'},text_(own?t('You already carry my map of ','Haritam zaten sende: ')+L(R.n)+'.':L(R.n)+': '+t('drawn by me, wall by wall.','duvar duvar kendim çizdim.')),{k:'res',list:[['pollen',String(S.pollen)]]}],
    [own?null:B(t('Buy','Al'),()=>{S.pollen-=R.map;S.maps[reg]=1;snd('item');save();mapScreen()},{go:1,sub:String(R.map),dis:S.pollen<R.map}),ok()].filter(Boolean),{name:'mapper'})}
function station(o){S.got['st'+RM.i]=[o.x,o.y];save();const list=Object.keys(S.got).filter(k=>/^st\d+$/.test(k)).map(k=>+k.slice(2)).filter(i=>i!==RM.i);
  panel([title_(t('Firefly Post','Ateşböceği Durağı')),list.length?{k:'rows',list:list.map(i=>({icon:'lantern',t:L(RG[WORLD.rooms[i].r].n),fn:()=>{const[x,y]=S.got['st'+i];loadRoom(i);spawnAt(x,y-.01);fade=.6;snd('blink');close();banner={a:L(RG[RM.reg].n),b:'',t:2.4};save()}}))}:text_(t('Find another post first.','Önce başka bir durak bul.'))],[ok()],{name:'station'})}
function rest(o){S.bench=[RM.i,o.x/T,o.y/T];P.x=o.x;P.vx=0;P.sit=1;P.hp=maxHp();P.shield=has('c21')?2:0;S.breath=1;KILLED=new Set();snd('bench');save();benchMenu()}
const getUp=()=>{loadRoom(S.bench[0]);close()};
function benchMenu(){panel([title_(t('Wax Bench','Balmumu Bank')),{k:'btns',col:1,list:[B(t('Charms','Uğurlar'),()=>charms(true,benchMenu),{go:1,icon:'c22'}),B(t('Journal','Anı defteri'),()=>journal(benchMenu),{icon:'memory'}),B(t('Bestiary','Böcek defteri'),()=>book(benchMenu),{icon:'book'}),Object.keys(S.boss).length?B(t('Echo Dream','Yankı Rüyası'),rushMenu,{icon:'sleep'}):null,S.ab.dash?B(t('Sash colour','Kuşak rengi'),()=>{S.sash=((S.sash||0)+1)%SASH.length;save();benchMenu()},{icon:'dash',sub:L(SASH[S.sash||0])}):null,B(t('Get up','Kalk'),getUp,{icon:'bench'})]}],[],{name:'bench',back:getUp})}
const SASH=[['Sea green','Deniz yeşili','#63c8c0'],['Rose','Gül','#ff6a88'],['Violet','Menekşe','#b090ff'],['Leaf','Yaprak','#90e070']].map(a=>Object.assign([a[0],a[1]],{c:a[2]}));
function charms(edit,backTo,keep){const own=[...S.charms].sort((a,b)=>+a.slice(1)-+b.slice(1)),used=worn(),n=notches();
  panel([title_(t('Charms','Uğurlar')+' '+S.charms.length+'/30'),{k:'pips',n,used},own.length?{k:'rows',list:own.map(id=>{const c=CHARMS[id],w=S.worn.includes(id);return{icon:id,t:L(c[0]),sub:L(c[2]),val:String(c[1]),on:w,dis:!edit?false:!w&&used+c[1]>n,fn:edit?()=>{if(w)S.worn=S.worn.filter(x=>x!==id);else S.worn.push(id);P.hp=Math.min(P.hp,maxHp());P.shield=has('c21')?2:0;save();charms(edit,backTo,true)}:null}})}:text_(t('No charms yet.','Henüz uğurun yok.')),edit?{k:'gap'}:text_(t('Change them on a bench.','Bankta değiştirilir.'),{dim:1,size:13})],[ok(backTo||close)],{name:'charms',back:backTo,keep})}
function book(backTo){const ids=Object.keys(FOE),seen=ids.filter(k=>S.kills[k]),bs=Object.keys(BOSSD).filter(k=>S.boss[k]);
  const list=seen.map(k=>({t:L(BNAME[k]),sub:'× '.replace('× ','')+S.kills[k],draw:q=>{q.scale(1.45,1.45);drawFoe(q,{t:k,x:0,y:0,face:1,hit:0,st:k==='burrow'?2:0,vx:0,hx:0,hy:0},1.3)}})).concat(bs.map(k=>({t:L(BOSSD[k].n),sub:S.best[k]?S.best[k].toFixed(1)+' s':'',draw:q=>{const s=Math.min(1.1,58/BOSSD[k].h);q.scale(s,s);drawBoss(q,{id:k,x:0,y:0,face:1,hit:0,st:'idle'},1.3)}})));
  panel([title_(t('Bestiary','Böcek Defteri')+' '+list.length+'/'+(ids.length+15)),list.length?{k:'cards',list}:text_(t('Nothing written yet.','Henüz bir şey yazılmadı.'))],[ok(backTo||close)],{name:'book',back:backTo})}
function journal(backTo){const blocks=[title_(t('Journal','Anı Defteri'))];const sec=s=>blocks.push({k:'who',s});const par=(s,o)=>blocks.push(text_(s,{left:1,size:14,...o}));
  sec(t('Names','Adlar')+' '+S.names.length+'/9');if(S.names.length)par(S.names.map(i=>L(NAMES[i])).join(', '));else par(t('Not one yet.','Henüz biri bile yok.'),{dim:1});
  const gifts=Object.keys(RECALL).filter(k=>S.ab[k]);if(gifts.length){sec(t('Her days','Onun günleri'));for(const k of gifts)par(RECALL[k].map(a=>t(a[1],a[2])).join(' '),{italic:1})}
  const bs=Object.keys(BOSSTALE).filter(k=>S.boss[k]);if(bs.length){sec(t('Those at rest','Dinlenenler'));for(const k of bs)par(L(BOSSD[k].n)+'. '+t(BOSSTALE[k][2],BOSSTALE[k][3]))}
  const qs=Object.keys(FOLK).filter(r=>S.q[r]&&S.q[r].s>0);if(qs.length){sec(t('Errands','İşler'));for(const r of qs){const F=FOLK[r],q=S.q[r];par(L(F.n)+' ('+L(RG[r].n)+'): '+(q.s===2?L(F.done[1]):L(F.wait)+'  '+Math.max(0,Math.min(F.need,questHave(r,q)))+'/'+F.need))}}
  panel(blocks,[ok(backTo||close)],{name:'journal',back:backTo,paper:'paper'})}
// ---------- dreaming a fight again
const bossRoom=id=>WORLD.rooms.find(r=>r.b===(id==='forget'?'queen':id));
function rushMenu(){const list=Object.keys(BOSSD).filter(k=>S.boss[k]);
  panel([title_(t('Echo Dream','Yankı Rüyası')),{k:'rows',list:list.map(k=>({icon:'beetle',t:L(BOSSD[k].n),val:S.best[k]?S.best[k].toFixed(1)+' s':'',fn:()=>startRush([],k,false)}))}],[B(t('All in a row','Hepsi sırayla'),()=>startRush(list.slice(1),list[0],true),{dis:list.length<2}),ok(benchMenu)],{name:'rush',back:benchMenu})}
function startRush(rest_,id,chain){const r=bossRoom(id);RUSH={id,queue:rest_,chain,t0:time,hp:chain&&RUSH?P.hp:maxHp()};loadRoom(r.i);RM.objs=[];const d=r.d[0];spawnAt(d[0]==='L'?(r.ar[0]+4)*T:(r.ar[1]-4)*T,(RM.th-3)*T-.01);P.hp=RUSH.hp;P.shield=has('c21')?2:0;close();startFight(id);fade=.5}
function endRush(won){const R=RUSH,sec=time-R.t0;if(won){if(!S.best[R.id]||sec<S.best[R.id])S.best[R.id]=sec;if(R.queue.length){const q=R.queue.slice(),n=q.shift();P.hp=Math.min(maxHp(),P.hp+2);RUSH=R;startRush(q,n,true);return}}
  const chain=R.chain;RUSH=null;const[i,bx,by]=S.bench;P=null;loadRoom(i);spawnAt(bx*T,by*T-.01);P.hp=maxHp();P.sit=1;fade=0;save();
  panel([{k:'icon',name:won?'crown':'sleep'},title_(won?(chain?t('Every echo stilled','Bütün yankılar sustu'):sec.toFixed(1)+' s'):t('You woke up','Uyandın'))],[ok()],{name:'rushend'})}
// ---------- the map
function mapScreen(){if(!RM)return;const cur=WORLD.rooms[RM.i];
  const paint=(q,X,Y,W,H)=>{roughPath(q,X,Y,W,H,10,4,1.4);q.fillStyle=pat(q,'paper');q.fill();q.strokeStyle='#5a3a14';q.lineWidth=2;q.stroke();q.save();roughPath(q,X+3,Y+3,W-6,H-6,8,4,1);q.clip();q.translate(X,Y);
    const show=WORLD.rooms.filter(r=>S.maps[r.r]||S.seen[r.i]);let x0=cur.x,x1=cur.x+cur.w,y0=cur.y,y1=cur.y+cur.h;for(const r of show){x0=Math.min(x0,r.x);x1=Math.max(x1,r.x+r.w);y0=Math.min(y0,r.y);y1=Math.max(y1,r.y+r.h)}
    const u=Math.min(36,(W-16)/(x1-x0),(H-16)/(y1-y0)/.75),uy=u*.75,ox=(W-(x1-x0)*u)/2,oy=(H-(y1-y0)*uy)/2,PX=x=>ox+(x-x0)*u,PY=y=>oy+(y-y0)*uy;
    for(const r of show){const seen=S.seen[r.i],col=RG[r.r].c[6];roughPath(q,PX(r.x)+1,PY(r.y)+1,r.w*u-2,r.h*uy-2,3,r.i,.7);q.fillStyle=seen?col+'cc':col+'38';q.fill();q.strokeStyle=seen?'#2a1804':'#6a4a2090';q.lineWidth=1.2;q.stroke();
      for(const d of r.d){const n=WORLD.rooms[d[2]];if(!seen&&!S.seen[n.i])continue;const gx=d[0]==='L'?r.x:d[0]==='R'?r.x+r.w:r.x+(d[1]+2)/24,gy=d[0]==='U'?r.y:d[0]==='D'?r.y+r.h:r.y+d[1]/14;const locked=d[4]&&d[5]&&d[4]!=='b'&&!(d[4]==='L'?S.open['L'+r.i+'_'+r.d.indexOf(d)]:S.ab[{d:'dash',c:'claw',a:'auger',w:'wing',v:'veil'}[d[4]]]);ell(q,PX(gx),PY(gy),2.4,2.4,locked?'#a0201c':'#fff4d8','#2a1804',.7)}}
    for(const r of show){if(!S.seen[r.i])continue;let mx=PX(r.x+r.w/2),my=PY(r.y+r.h/2);const marks=[];for(const o of r.o){if(o[0]==='bench')marks.push('bench');if(o[0]==='station')marks.push('lantern');if(o[0]==='shop')marks.push('shell');if(o[0]==='smith')marks.push('hammer');if(o[0]==='mapper'&&!S.maps[r.r])marks.push('quill')}if(r.b&&!S.boss[r.b])marks.push('beetle');const Q=QUEST[r.r];if(Q&&Q.room===r.i&&(!S.q[r.r]||S.q[r.r].s<2))marks.push('hand');
      const s=clamp(u*.72,11,18);mx-=(marks.length-1)*s*.45;for(const m of marks){ell(q,mx,my,s*.58,s*.58,'#2a1c10','#f4e4c0',.8);icon(q,m,mx,my,s);mx+=s*.95}
      if(has('c17')&&r.o.some((o,j)=>(o[0]==='item'||o[0]==='gift')&&!S.got[r.i+':'+j]))icon(q,'name',PX(r.x)+7,PY(r.y)+7,11)}
    const hx=PX(cur.x+P.x/RM.w*cur.w),hy=PY(cur.y+P.y/RM.h*cur.h);ell(q,hx,hy,7,7,'#ffd040','#2a1804',2);line(q,[hx-3,hy-6,hx-6,hy-11],'#2a1804',1.4);line(q,[hx+3,hy-6,hx+6,hy-11],'#2a1804',1.4);line(q,[hx-5,hy,hx+5,hy],'#2a1804',2);
    if(S.shadow){const r=WORLD.rooms[S.shadow.room];ell(q,PX(r.x+S.shadow.x/768),PY(r.y+S.shadow.y/448),5,5,'#0a0810','#c0c8f0',1.4)}q.restore()};
  panel([title_(L(RG[RM.reg].n)),{k:'custom',h:()=>clamp(VH-230,180,460),draw:paint},text_((S.maps[RM.reg]?'':t('No map of this place yet. ','Buranın haritası henüz yok. '))+t('Names','Adlar')+' '+S.names.length+'/9',{size:13,dim:1})],
    [B(t('Charms','Uğurlar'),()=>charms(false,mapScreen)),B(t('Journal','Anılar'),()=>journal(mapScreen)),ok()],{name:'map'})}
function menu(){if(!RM||!P||P.hp<=0||SCR&&SCR.name!=='menu')return;
  panel([title_(t('Paused','Ara')),{k:'res',list:[['sleep',clockText()],['map',Object.keys(S.seen).length+'/'+WORLD.rooms.length],['name',S.names.length+'/9'],['larva',S.larvae+'/18']]},{k:'btns',col:1,list:[B(t('Continue','Sürdür'),close,{go:1,icon:'next'}),B(t('Map','Harita'),mapScreen,{icon:'map'}),B(t('Journal','Anı defteri'),()=>journal(menu),{icon:'memory'}),B(t('Charms','Uğurlar'),()=>charms(false,menu),{icon:'c22'}),B(t('Bestiary','Böcek defteri'),()=>book(menu),{icon:'book'}),B(t('How to play','Nasıl oynanır'),()=>{close();Guide.again()},{icon:'next'}),B(t('Sound','Ses'),()=>{S.sound=S.sound?0:1;save();menu()},{icon:S.sound?'sound':'mute'}),
    RUSH?B(t('Wake from the dream','Rüyadan uyan'),()=>{close();endRush(false)},{icon:'sleep'}):B(t('Back to the bench','Banka dön'),()=>{close();P.hp=maxHp();respawn();fade=.5},{icon:'bench'}),B(t('Title screen','Ana ekran'),()=>{if(RUSH)RUSH=null;else save();title()},{icon:'home'})]}],[],{name:'menu'})}
// ---------- the choice and the three endings
function chooseEnd(){if(RUSH)return;panel([{k:'icon',name:'crown'},title_(t('The crown lies still','Taç yerde duruyor')),{k:'btns',col:1,list:[B(t('Take the crown','Tacı al'),()=>ending(0)),B(t('Stay beside her','Yanında kal'),()=>ending(1)),B(t('Speak her name','Adını söyle'),()=>{close();const o=RM.objs.findIndex(o=>o.k==='throne');if(o>=0)RM.objs.splice(o,1);P.hp=maxHp();startFight('forget')},{go:1,dis:S.names.length<9,sub:t('names ','ad ')+S.names.length+'/9'}),B(t('Not yet','Daha değil'),close)]}],[],{name:'choose',low:true})}
function ending(i){S.ends[i]=1;save();const[n,txt]=ENDS[i];snd('win');
  panel([{k:'pic',name:['endcrown','endvigil','endece'][i],h:260},{k:'title',s:L(n),h:26},text_(L(txt),{size:17}),{k:'res',list:[['sleep',clockText()],['crown',Object.keys(S.ends).length+'/3']]}],[B(t('Keep exploring','Keşfe devam'),close,{go:1}),B(t('Title screen','Ana ekran'),title)],{name:'end'})}
// ---------- the title
const logo={k:'custom',h:()=>VH>VW?204:122,draw:(q,x,y,w,h)=>{const a=t('UNDER THE','KOVAN'),b=t('HIVE','ALTI'),s=VH>VW?44:30;if(VH>VW){for(let i=-3;i<=3;i++)comb(q,x+w/2+i*26,y+106+(i&1?7:0),15,i&1?CREAM:HONEY,INK);printed(q,a,x+w/2,y+46,fitH(a,s,w*.9),.5);printed(q,b,x+w/2,y+138,fitH(b,s*1.3,w*.9),.5)}else printed(q,a+' '+b,x+w/2,y+56,fitH(a+' '+b,s,w*.94),.5);
  sleeper(q,x+w/2,y+28,time)}};
// the title is the cover of the book: bare paper, a rule, and cells growing from two corners
function coverPage(){g.fillStyle=pat(g,'wood');g.fillRect(0,0,VW,VH);const r=Math.max(20,Math.min(VW,VH)/13);for(let j=0;j<5;j++)for(let i=0;i<5-j;i++){const k=hash(i,j,61),dx=i*r*1.74+(j%2)*r*.87,dy=j*r*1.5;if(k<.85){comb(g,dx,VH-dy,r*.94,k<.3?HONEY:k<.55?'#f6d98a':CREAM,INK);comb(g,VW-dx,dy,r*.94,k<.4?CREAM:k<.6?'#f6d98a':HONEY,INK)}}
  g.strokeStyle=INK;g.lineWidth=4;g.strokeRect(8+SAFE.l,8+SAFE.t,VW-16-SAFE.l-SAFE.r,VH-16-SAFE.t-SAFE.b);g.lineWidth=1.2;g.strokeRect(14+SAFE.l,14+SAFE.t,VW-28-SAFE.l-SAFE.r,VH-28-SAFE.t-SAFE.b)}
function title(){RUSH=null;LIVE=false;const raw=rawSave(),old=raw===null?null:parseSave(raw);PAUSE=true;S=old||freshSave(1);P=null;KILLED=new Set();const[i,bx,by]=S.bench;loadRoom(i);spawnAt(bx*T,by*T-.01);P.sit=1;CAM.update(.016);SNAP=null;LATER.length=0;banner=null;toastMsg=null;
  const start=()=>panel([logo,{k:'btns',col:1,list:[old?B(t('Continue','Devam et'),begin,{go:1,sub:L(RG[WORLD.rooms[old.bench[0]].r].n)}):null,B(t('New game','Yeni oyun'),hard,{go:!old})]},raw!==null&&!old?text_(t('A save was found that this version cannot read. It is kept.','Bu sürümün okuyamadığı bir kayıt bulundu. Saklanıyor.'),{size:13}):null].filter(Boolean),[],{name:'title',bare:true,noSnap:true});
  const hard=()=>panel([title_(t('How hard?','Ne kadar zor?')),...(old?[text_(t('Your present game will be set aside.','Şimdiki oyunun yedeğe alınacak.'),{size:13})]:[]),{k:'btns',col:1,list:[B(t('Gentle','Sakin'),()=>go(0),{icon:'dif0',sub:t('more health, softer foes','çok can, yumuşak düşman')}),B(t('Usual','Olağan'),()=>go(1),{go:1,icon:'dif1',sub:t('as it was meant','olması gerektiği gibi')}),B(t('Harsh','Çetin'),()=>go(2),{icon:'dif2',sub:t('every blow counts double','her darbe iki kat')})]}],[B('',start,{icon:'back'})],{name:'title',noSnap:true});
  const go=d=>{const was=rawSave();if(was!==null&&!setAside(was)){toast(t('No room to keep the old save','Eski kaydı saklayacak yer yok'));return}MINE=was;LIVE=true;S=freshSave(d);P=null;KILLED=new Set();loadRoom(S.room);spawnAt(S.bench[1]*T,S.bench[2]*T-.01);P.hp=maxHp();P.sit=1;save();SNAP=null;tale(INTRO,()=>{begin();const[en,tr]=ACTS[0];S.acts[0]=1;banner={a:L([en.split(': ')[1],tr.split(': ')[1]]),b:L([en.split(': ')[0],tr.split(': ')[0]]),t:3.8}})};
  start()}
function begin(){wake();MINE=rawSave();LIVE=true;P.hp=maxHp();P.shield=has('c21')?2:0;close();CAM.snap=1}
// ---------- the loop
let last=0;
function frame(now){requestAnimationFrame(frame);const dt=Math.min(.05,(now-last)/1000||.016);last=now;if(document.hidden)return;pad();
  if(SCR){if(live()){time+=dt;DIRTY=true}if(DIRTY){DIRTY=false;paintScreen(dt)}return}
  update(dt);if(time-SAVED>5||time<SAVED){SAVED=time;save()}
  if(SCR){DIRTY=true;return}draw(dt);g.setTransform(DPR,0,0,DPR,0,0);paintControls();paintToast(dt)}
addEventListener('touchend',()=>wake(),{passive:true});addEventListener('pagehide',()=>save());
document.addEventListener('visibilitychange',()=>{if(document.hidden){save();if(!SCR&&P)menu()}else DIRTY=true});
addEventListener('resize',()=>{resize();SNAP=null;DIRTY=true});
TOUCH=matchMedia('(pointer:coarse)').matches||navigator.maxTouchPoints>0;
resize();title();requestAnimationFrame(frame);
