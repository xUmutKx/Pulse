'use strict';
/* Thin Air: the room builder. It plays first and builds afterwards: a run through empty air is made of moves (jumps, dashes, walls, bells, ropes ...), a ledge is put under every landing,
   the rock is grown round the way that was run, and the same keys are then played again in the finished room with the real physics. Only a room whose replay reaches the exit is given out:
   so every room, also in the endless climb, carries its own proof. */
const GENF=P=>{
const {I,E0,V,T}=P,{L,R,U,D,J,K,G}=P.key,GW=230,GH=190,CAP=90;
const {X,Y,VX,VY,GR,EV,DTM,DASH,T:TT}=I;
const FAIL={fail:1};
function rng(a){a|=0;return()=>{a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
function build(seed,spec){
  const rnd=rng(seed*7919+13),ri=(a,b)=>a+Math.floor(rnd()*(b-a+1)),pick=a=>a[Math.floor(rnd()*a.length)],ch=p=>rnd()<p;
  const wpick=o=>{let n=0;for(const k in o)n+=o[k];let q=rnd()*n;for(const k in o)if((q-=o[k])<=0)return k;return Object.keys(o)[0]};
  const g=new Uint8Array(GW*GH),sw=new Uint8Array(GW*GH),plat=new Uint8Array(GW*GH);let e=[],fr=[];
  const r={w:GW,h:GH,cells:g,e,x:[],wind:spec.wind||null,chase:null,dash:spec.dash||1};const relink=()=>{r.e=e;P.link(r);r.size=E0+CAP*2};relink();
  const at=(x,y)=>g[y*GW+x];let s,d=1,cur,plats=[];const diff=spec.diff??.3;
  const F=()=>d>0?R:L,Bk=()=>d>0?L:R;
  const mark=()=>{const x=s[X],y=s[Y];for(let ty=Math.floor(y/T);ty<=Math.floor((y+10)/T);ty++)for(let tx=Math.floor(x/T);tx<=Math.floor((x+7)/T);tx++)sw[ty*GW+tx]=1};
  const st=k=>{P.step(r,s,k);fr.push(k);if(s[I.DEAD]||fr.length>2600)throw FAIL;mark()};
  const run=(k,n)=>{for(let i=0;i<n;i++)st(k)};
  const till=(k,f,m)=>{for(let i=0;i<(m||90);i++){if(f())return true;st(k)}if(f())return true;throw FAIL};
  const free=(x,y,w,h,c)=>{for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++){if(i<2||j<2||i>=GW-2||j>=GH-2)return false;const q=j*GW+i;if(sw[q]||(c?g[q]&&g[q]!==c:g[q]))return false}
    for(const o of e)if(o.k!=='n'&&o.k!=='u'&&o.x<(x+w)*T&&o.x+o.w>x*T&&o.y<(y+h)*T&&o.y+o.h>y*T)return false;return true};
  const put=(x,y,w,h,c)=>{if(!free(x,y,w,h,c))throw FAIL;for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)g[j*GW+i]=c};
  const grow=(x,y,w,h,c)=>{for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++){const q=j*GW+i;if(i>1&&j>1&&i<GW-2&&j<GH-2&&!sw[q]&&!g[q]&&free(i,j,1,1))g[q]=c}};
  const clear=(o,m)=>{ // may a thing stand here? it keeps its room free
    const x0=Math.floor(o.x/T),x1=Math.floor((o.x+o.w-1)/T),y0=Math.floor(o.y/T),y1=Math.floor((o.y+o.h-1)/T);if(!m)for(let j=y0;j<=y1;j++)for(let i=x0;i<=x1;i++)if(g[j*GW+i])throw FAIL;
    for(const q of e)if(q!==o&&q.k!=='n'&&!(o.k==='u'||q.k==='u')&&q.x<o.x+o.w&&q.x+q.w>o.x&&q.y<o.y+o.h&&q.y+q.h>o.y)throw FAIL;for(let j=y0;j<=y1;j++)for(let i=x0;i<=x1;i++)sw[j*GW+i]=sw[j*GW+i]||2};
  const add=(o,m)=>{if(e.length>=CAP-6)throw FAIL;clear(o,m);e.push(o);relink();return o};
  const swept=(o)=>{for(let q=0;q<=20;q++){let x,y;if(o.loop){x=o.x+Math.cos(q/20*6.283)*o.dx;y=o.y+Math.sin(q/20*6.283)*o.dy}else{x=o.x+o.dx*q/20;y=o.y+o.dy*q/20}for(let j=Math.floor(y/T);j<=Math.floor((y+o.h-1)/T);j++)for(let i=Math.floor(x/T);i<=Math.floor((x+o.w-1)/T);i++){if(g[j*GW+i])throw FAIL;sw[j*GW+i]=sw[j*GW+i]||2}}};
  const setP=(x0,x1,ty,k)=>{cur={x0,x1,ty,k};plats.push(cur);for(let x=x0;x<=x1;x++)plat[ty*GW+x]=1;return cur};
  const surf=()=>wpick(spec.surf||{rock:1});
  const tw=()=>ri(3,diff>.75?4:diff>.4?5:6);
  /** Puts something under her feet while she falls. */
  function land(kind,len){kind=kind||surf();if(s[VY]<=0)till(F(),()=>s[VY]>10,80);const cx=Math.floor((s[X]+4)/T);len=len||tw();
    const back=ri(1,Math.max(1,len-2));let x0=d>0?cx-back:cx-(len-1-back);const x1=()=>x0+len-1;let ty=Math.ceil((s[Y]+11)/T);
    if(kind==='rock'||kind==='ice'){const c=kind==='ice'?2:1;for(let q=0;;q++){if(free(x0,ty,len,2,c))break;if(q>3)throw FAIL;ty++}put(x0,ty,len,1,c);grow(x0+(ch(.5)?1:0),ty+1,len-1,ri(1,3),1);till(q0(),()=>s[GR],40);return setP(x0,x1(),ty,kind)}
    if(kind==='plank'){put(x0,ty,len,1,3);till(q0(),()=>s[GR],40);return setP(x0,x1(),ty,kind)}
    if(kind==='crumb'){len=Math.min(len,4);const o=add({k:'c',x:x0*T,y:ty*T,w:len*T,h:8});till(q0(),()=>s[GR],40);return setP(x0,x0+len-1,ty,kind)}
    if(kind==='bronze'||kind==='toll'){if(kind==='bronze'){if(!r.bells.some(b=>s[b.s]>0))throw FAIL;add({k:'z',g:0,x:x0*T,y:ty*T,w:len*T,h:8})}else{len=Math.max(4,len);const Pd=spec.toll||80;const t=s[TT]+4;const gg=Math.floor(t/Pd)&1;if(Pd-t%Pd<16)throw FAIL;add({k:'T',g:gg,P:Pd,x:x0*T,y:ty*T,w:len*T,h:8})}till(q0(),()=>s[GR],40);return setP(x0,x0+len-1,ty,kind)}
    if(kind==='cloud'){add({k:'k',x:x0*T,y:ty*T,w:24,h:8});till(q0(),()=>s[GR],40);return setP(x0,x0+2,ty,kind)}
    throw FAIL}
  const q0=()=>Math.abs(s[VX])>60&&ch(.0)?0:0;
  /** To the far end of the ledge, m px before its edge. */
  function edge(m){if(!cur)throw FAIL;m=m??ri(1,5);const tx=d>0?(cur.x1+1)*T-8-m:cur.x0*T+m;if(d>0?s[X]<tx:s[X]>tx)till(F(),()=>d>0?s[X]>=tx:s[X]<=tx,220);if(!s[GR]&&s[I.COY]<2)throw FAIL}
  const jump=h=>{st(F()|J);if(s[VY]>=0&&!(s[EV]&V.jump))throw FAIL;run(F()|J,h)};
  const fall=(a,b)=>{till(F(),()=>s[VY]>6,80);run(F(),ri(a,b))};
  const dash=(dir,hold)=>{if(s[DASH]<1)throw FAIL;st(dir);st(dir|K);if(!(s[EV]&V.dash))throw FAIL;run(dir|(hold||0),2);till(dir|(hold||0),()=>s[DTM]<=0,20)};
  const gap=()=>ri(2,Math.round(6+16*Math.min(1,diff+.35)));
  /** The end of most moves: down on something. */
  const down=(k)=>{fall(1,gap());return land(k)};
  const M={
    hop(){edge();jump(ri(7,14));down()},
    leap(){edge(ri(0,3));jump(13);run(F(),ri(0,6));down()},
    dash1(){edge();jump(ri(8,14));run(F(),ri(0,12));const q=wpick({f:4,fu:4,u:2,fd:.7});if(q==='u')dash(U);else if(q==='fu')dash(F()|U);else if(q==='fd'){dash(F()|D)}else dash(F());if(q!=='fd')fall(1,gap()+3);land()},
    super(){const w=cur.x1-cur.x0;if(w<4||cur.k==='ice')M.runup();edge(30);st(F());st(F()|K);run(F(),ri(5,7));st(F()|J);if(!(s[EV]&V.super))throw FAIL;run(F()|J,12);down()},
    runup(){const n=ri(5,8);if(!cur||(cur.k!=='rock'&&cur.k!=='ice'))throw FAIL;const c=cur.k==='ice'?2:1,x=d>0?cur.x1+1:cur.x0-n;put(x,cur.ty,n,1,c);grow(x,cur.ty+1,n,2,1);for(let i=x;i<x+n;i++)plat[cur.ty*GW+i]=1;if(d>0)cur.x1+=n;else cur.x0-=n},
    wall(){edge(ri(2,6));jump(ri(9,13));run(F(),ri(0,8));const n=ri(3,spec.tall||7),tr=Math.floor(s[Y]/T)-n,col=d>0?Math.floor((s[X]+8)/T)+1:Math.floor(s[X]/T)-1,wd=ri(3,6),x0=d>0?col:col-wd+1,by=Math.floor((s[Y]+11)/T)+ri(1,3);put(x0,tr,wd,by-tr+1,1);
      till(F()|G,()=>s[I.CLB],30);till(F()|G|U,()=>!s[I.CLB],220);till(F(),()=>s[GR],40);setP(x0,x0+wd-1,tr,'rock')},
    kick(){ // up between two walls
      edge(ri(2,6));jump(11);let n=ri(2,3+Math.round(diff*3));const seg=()=>{const col=d>0?Math.floor((s[X]+8)/T)+(((s[X]+8)%T)?1:0):Math.floor(s[X]/T)-1,y=Math.floor(s[Y]/T);const a=ri(1,2),b=ri(2,3);put(d>0?col:col-1,y-a,2,a+b+1,1);return[col,y-a]};
      run(F(),ri(0,5));seg();till(F(),()=>P.solid(r,s,s[X]+d,s[Y]),30);run(F(),ri(1,6));
      while(n--){st(0);st(Bk()|J);if(!(s[EV]&V.wall))throw FAIL;d=-d;run(F()|J,11);run(F(),ri(0,6));if(n){seg();till(F(),()=>P.solid(r,s,s[X]+d,s[Y]),40);run(F(),ri(0,4))}}
      if(ch(.35)&&s[DASH]>0)dash(F()|(ch(.6)?U:0));down()},
    kickdash(){edge();jump(12);run(F(),ri(0,4));const col=d>0?Math.floor((s[X]+8)/T)+1:Math.floor(s[X]/T)-1,y=Math.floor(s[Y]/T);put(d>0?col:col-1,y-3,2,7,1);till(F(),()=>P.solid(r,s,s[X]+d,s[Y]),30);run(F(),2);st(0);st(Bk()|J);if(!(s[EV]&V.wall))throw FAIL;run(Bk()|J,11);run(F(),ri(0,3));dash(F()|U);fall(0,6);if(d>0?s[X]>col*T-6:s[X]<(col+1)*T-2){land()}else throw FAIL},
    drop(){edge(-2);till(F(),()=>!s[GR],30);const n=ri(14,34);run(F(),ri(4,12));for(let i=0;i<n;i+=6){const k=pick([0,F(),F(),Bk()]);run(k,6)}land()},
    fastdrop(){edge(-2);till(F(),()=>!s[GR],30);run(F()|D,ri(20,34));land('rock',ri(5,7))},
    drum(){edge();jump(ri(6,12));fall(2,14);const cx=Math.floor((s[X]+4)/T),ty=Math.ceil((s[Y]+17)/T);put(cx-1,ty,3,1,1);grow(cx-1,ty+1,3,2,1);add({k:'s',d:0,x:cx*T-4,y:ty*T-6,w:16,h:6});sw[(ty-1)*GW+cx]=1;till(0,()=>s[EV]&V.spring,30);const k=ch(.65)?F():Bk();if(k!==F())d=-d;run(k,ri(12,26));if(ch(.45))dash(F()|(ch(.5)?U:0));down()},
    sidedrum(){edge();jump(ri(8,13));run(F(),ri(2,8));if(ch(.4))dash(F()|(ch(.5)?U:0));const fx=d>0?Math.ceil((s[X]+8+7)/T)*T-6:Math.floor((s[X]-7)/T)*T;const o={k:'s',d:-d,x:fx,y:Math.round(s[Y]/T)*T-4,w:6,h:20};const wx=d>0?(fx+6)/T:fx/T-2;put(wx,Math.floor(o.y/T)-1,2,4,1);add(o);till(F(),()=>s[EV]&V.spring,30);d=-d;run(F(),ri(8,16));if(ch(.5))dash(F()|(ch(.6)?U:0));down()},
    curl(){edge();jump(ri(9,13));run(F(),ri(0,8));let n=ri(1,1+Math.round(diff*2.4));dash(F()|(ch(.6)?U:0));while(n--){run(F(),ri(0,5));const o=add({k:'o',x:Math.round(s[X]+d*5-2),y:Math.round(s[Y]),w:12,h:12});till(F(),()=>s[EV]&V.refill,14);run(F(),ri(0,7));dash(wpick({a:3,b:3,c:1.5})==='a'?F():ch(.6)?F()|U:U)}down()},
    bells(){let n=ri(2,3+Math.round(diff*2.5));if(!cur||cur.k==='bronze')throw FAIL;const N=600;const mode=ch(.45);if(mode){edge(9);const o=add({k:'b',g:0,N,x:Math.round(s[X]+d*4),y:s[Y]-ri(3,14),w:12,h:12});if(!(s[I.JB])){st(F());}till(F(),()=>s[EV]&V.bell||s[Y]<o.y-20,14);if(!s[o.s])throw FAIL;ring=o}else{edge();jump(12);const o=add({k:'b',g:0,N,x:Math.round(s[X]+d*6),y:s[Y]-2,w:12,h:12});till(F(),()=>s[EV]&V.bell,14);ring=o;fall(1,gap());land('bronze',ri(3,5));n--}
      const t0=s[TT];while(n-->0){edge();jump(ri(7,14));if(ch(.3+diff*.3)){run(F(),ri(0,8));dash(F()|(ch(.6)?U:0))}fall(1,gap());land(n?'bronze':ch(.6)?'bronze':'rock',ri(3,5))}ring.N=Math.round((s[TT]-t0+60)*(1.9-diff*.75));ring=null},
    rope(){edge();jump(ri(8,13));run(F(),ri(0,8));let n=ri(1,1+Math.round(diff*2.4));for(;;){const up=ri(20,64),dn=ri(8,40),up2=ch(.75);const rx=Math.round(s[X]+4+d*8-3),ry=Math.round(s[Y])-(up2?up:ri(8,16));const o=add({k:'r',x:rx,y:ry,w:6,h:s[Y]+dn+10-ry+(up2?0:40)});const ax=Math.floor(rx/T);if(free(ax-1,Math.floor(ry/T)-2,3,2,1)&&ch(.8))put(ax-1,Math.floor(ry/T)-2,3,2,1);till(F()|U|G,()=>s[I.ROPE]===1,16);if(up2)run(U|G,ri(10,Math.min(50,up)));else run(D|G,ri(8,30));run(G,2);if(ch(.25))d=-d;st(F()|J);if(!(s[EV]&V.jump))throw FAIL;run(F()|J,ri(8,12));run(F(),ri(0,7));if(ch(.3)&&!n)dash(F()|(ch(.5)?U:0));if(--n<=0)break}down()},
    basket(){edge();jump(ri(7,12));fall(1,12);const w=pick([24,24,32]),cx=s[X]+4;const dx=d*ri(8,22)*T,dy=pick([0,0,-1,-1,1])*ri(3,9)*T,o={k:'B',dx,dy,x:Math.round((cx-w/2)/T)*T,y:Math.ceil((s[Y]+11)/T)*T,w,h:8};add(o);swept(o);till(0,()=>s[GR],30);const N=P.bN(o);till(0,()=>s[o.s]>P.BW+N-ri(1,4),200);for(const q of fr.slice(-1));if(ch(.8)){st(F()|J);run(F()|J,ri(6,13));if(ch(.3))dash(F()|(ch(.5)?U:0));down()}else{cur={x0:Math.floor(o.cx/T),x1:Math.floor((o.cx+w)/T)-1,ty:Math.floor(o.cy/T),k:'x'};edge(0);jump(12);down()}},
    floe(){let n=ri(1,1+Math.round(diff*2));edge();jump(ri(7,13));while(n--){fall(1,12);const w=pick([24,32,32,40]),v=ch(.6),amp=ri(5,11)*T,o={k:'M',x:0,y:0,dx:v?d*amp:0,dy:v?0:pick([-1,1])*amp,w,h:pick([8,16,16]),P:Math.round(amp*pick([3.2,3.8,4.6])),ph:0};o.ph=ri(0,o.P-1);P.pathAt(o,s[TT]);const ox=o.cx,oy=o.cy;o.x=Math.round(s[X]+4-w/2)-ox;o.y=Math.ceil(s[Y]+12)-oy;add(o);swept(o);till(0,()=>s[GR]&&s[I.RIDE],30);run(0,ri(4,o.P*.5|0));P.pathAt(o,s[TT]);const ex=d>0?o.cx+w-10:o.cx+2;for(let q=0;q<40&&(d>0?s[X]<o.cx+w-10:s[X]>o.cx+2);q++)st(F());st(F()|J);run(F()|J,ri(8,13));if(!n&&ch(.4))dash(F()|(ch(.5)?U:0))}down()},
    icicles(){M.runup();if(ch(.6))M.runup();let k=0;const h=ri(5,8);for(let x=cur.x0+2;x<=cur.x1-1;x+=ri(3,5)){const y=cur.ty-h;if(!free(x-1,y-2,3,2,1)||!free(x,y,1,2))continue;put(x-1,y-2,3,2,1);e.push({k:'i',x:x*T,y:y*T,w:8,h:12,rg:ri(10,18)});sw[y*GW+x]=2;sw[(y+1)*GW+x]=2;k++}if(!k)throw FAIL;relink();edge(4)},
    wheels(){M.runup();const n=ri(1,1+Math.round(diff*1.6));const x=ri(cur.x0+3,cur.x1-2),v=ch(.6);const o=v?{k:'x',x:x*T,y:(cur.ty-ri(6,8))*T,dx:0,dy:0,w:14,h:14,P:ri(100,150),ph:ri(0,99)}:{k:'x',x:(cur.x0+1)*T,y:cur.ty*T-15,dx:(cur.x1-cur.x0-3)*T,dy:0,w:14,h:14,P:ri(150,220),ph:ri(0,99)};if(v)o.dy=cur.ty*T-16-o.y;const s0=s.slice(),f0=fr.length;add(o,1);swept(o);for(let q=0;q<4;q++){try{run(0,q*22);if(v)edge(4);else{till(F(),()=>Math.abs(s[X]-o.cx)<26,120);jump(13);run(F(),8);till(F(),()=>s[GR],50);edge(4)}return}catch(x){if(x!==FAIL)throw x;s.set(s0);fr.length=f0}}throw FAIL},
    pulse(){M.runup();const n=ri(1,2);const xs=[];for(let q=0;q<n;q++)xs.push(ri(cur.x0+2,cur.x1-2));const Pd=ri(100,140);const f0=fr.length,s0=s.slice();for(const x of new Set(xs)){add({k:'f',x:x*T,y:cur.ty*T-pick([8,16,24]),w:pick([8,16]),h:0,P:Pd,on:Math.round(Pd*.5),ph:ri(0,Pd-1)},1).h=8;const o=e[e.length-1];o.h=cur.ty*T-o.y}relink();for(let q=0;q<5;q++){try{run(0,q*20);edge(4);return}catch(x){if(x!==FAIL)throw x;s.set(s0);fr.length=f0}}throw FAIL},
    draught(){edge();jump(ri(6,13));const h=ri(8,16)*T,w=pick([24,32,32]);const o={k:'u',x:Math.round(s[X]+4+d*10-w/2),y:0,w,h};o.y=Math.round(s[Y])+ri(20,40)-h;add(o);const top=o.y+ri(0,8);till(F(),()=>Math.abs(s[X]+4-(o.x+w/2))<4,30);till(0,()=>s[Y]<top,170);run(F(),ri(6,14));if(ch(.35))dash(F()|(ch(.5)?U:0));down()},
    geyser(){if(cur.k!=='rock')throw FAIL;const w=24,h=ri(7,13)*T;edge(8);const o={k:'u',x:Math.floor((s[X]+4-12)/T)*T,y:cur.ty*T-h,w,h,v:175,P:ri(130,170),on:60,ph:ri(0,120)};add(o,1);swept({...o,dx:0,dy:0});till(0,()=>!s[GR]&&s[Y]<o.y+ri(0,18),260);run(F(),ri(8,16));if(ch(.35))dash(F()|(ch(.5)?U:0));down()},
    rings(){edge();jump(ri(8,13));run(F(),ri(0,6));let n=ri(1,2+Math.round(diff*2));while(n--){const q=wpick({f:3,fu:3,u:1.6,fd:.6,b:.5}),dx=q==='u'?0:q==='b'?-d:d,dy=q==='f'||q==='b'?0:q==='fd'?1:-1;const o=add({k:'g',dx,dy,n:ri(12,17),x:Math.round(s[X]+d*4-4),y:Math.round(s[Y]-2),w:16,h:16});till(F(),()=>s[EV]&V.ring,14);if(q==='b')d=-d;till(F(),()=>s[DTM]<=0,24);run(F(),ri(0,n?5:9));if(!n&&ch(.4))dash(F()|(ch(.6)?U:0))}down()},
    dream(){edge();jump(ri(8,13));run(F(),ri(0,8));let n=ri(1,1+Math.round(diff*2));while(n--){const q=wpick({f:4,fu:3,u:1.3}),x=s[X],y=s[Y];let o;const ln=ri(4,10)*T;if(q==='f')o={x:d>0?Math.ceil((x+12)/T)*T:Math.floor((x-4)/T)*T-ln,y:Math.floor(y/T)*T-ri(1,2)*T,w:ln,h:ri(4,5)*T};else if(q==='u')o={x:Math.floor(x/T)*T-T,y:Math.floor((y-6)/T)*T-ln*.75,w:4*T,h:ln*.75};else{const q2=Math.max(4*T,ln*.7);o={x:d>0?Math.ceil((x+11)/T)*T:Math.floor((x-3)/T)*T-q2,y:Math.floor((y+6)/T)*T-q2,w:q2,h:q2}}
        o.x=Math.round(o.x/T)*T;o.w=Math.round(o.w/T)*T;o.y=Math.round(o.y/T)*T;o.h=Math.round(o.h/T)*T;const dir=q==='f'?F():q==='u'?U:F()|U;if(s[DASH]<1)throw FAIL;add({k:'d',...o});const a0=s[TT];st(dir);st(dir|K);if(!(s[EV]&V.dash))throw FAIL;till(dir,()=>s[I.DRM],20);till(dir,()=>!s[I.DRM],60);if(ch(.5)&&q!=='u'){st(F()|J);run(F()|J,ri(5,11))}run(F(),ri(1,7))}if(ch(.3))dash(F()|(ch(.6)?U:0));down()},
    tolls(){let n=ri(2,3+Math.round(diff*2.4));edge();while(n--){jump(ri(7,14));if(ch(.25+diff*.2)){run(F(),ri(0,8));dash(F()|(ch(.6)?U:0))}fall(1,gap());land(n?'toll':ch(.5)?'toll':'rock',4);if(n)edge(ri(2,8))}},
    cloud(){let n=ri(1,1+Math.round(diff*2));edge();jump(ri(8,13));while(n--){fall(1,gap());land('cloud');till(0,()=>s[EV]&V.cloud,40);run(F()|J,16);run(F(),ri(0,8));if(ch(.35))dash(F()|(ch(.5)?U:0))}down()},
    crumbs(){let n=ri(2,3+Math.round(diff*2));while(n--){edge();jump(ri(7,13));if(ch(.15+diff*.25)){run(F(),ri(0,8));dash(F()|(ch(.5)?U:0))}fall(1,gap());land('crumb',ri(3,4))}},
    long(){edge();jump(13);run(F(),ri(2,10));dash(F());if((spec.dash||1)>1){run(F(),ri(0,8));dash(F()|(ch(.6)?U:0))}down()},
    twice(){edge();jump(13);run(F(),ri(0,6));dash(ch(.5)?U:F()|U);run(F(),ri(0,6));dash(ch(.4)?U:F()|U);if(ch(.4))d=-d;down()}
  };
  let ring=null;
  const S0={x:60,y:120};
  // the start
  s=P.fresh(r,0,0,1);s[Y]=S0.y*T-11;s[X]=S0.x*T+20;s=Float64Array.from(s);let en=spec.enter||'L';
  if(en==='D'){for(let x=S0.x+2;x<S0.x+5;x++)g[S0.y*GW+x]=3;put(S0.x,S0.y,2,2,1);put(S0.x+5,S0.y,3,2,1);for(let y=S0.y+1;y<GH-2;y++)for(let x=S0.x+2;x<S0.x+5;x++)sw[y*GW+x]=3;s[X]=(S0.x+3)*T;setP(S0.x,S0.x+7,S0.y,'rock');for(let x=S0.x+2;x<S0.x+5;x++)plat[S0.y*GW+x]=1}
  else{put(S0.x-4,S0.y,11,3,1);setP(S0.x-4,S0.x+6,S0.y,'rock');s[X]=(S0.x+1)*T;for(let y=S0.y-3;y<S0.y;y++)for(let x=S0.x-4;x<S0.x+2;x++)sw[y*GW+x]=1}
  mark();const sx=s[X],sy=s[Y];run(0,6);
  // the way
  const lo=(S0.x-2)*T,W0=(spec.wide||48)*T,seq=[];let n=ri(spec.n[0],spec.n[1]),bad=0,notes=0;const wantN=spec.note?1:0;
  const snap=()=>({g:g.slice(),sw:sw.slice(),plat:plat.slice(),e:e.map(o=>({...o})),f:fr.length,s:s.slice(),d,cur:{...cur},np:plats.length});
  const back=o=>{g.set(o.g);sw.set(o.sw);plat.set(o.plat);e.length=0;for(const q of o.e)e.push(q);relink();fr.length=o.f;s=o.s.slice();d=o.d;cur={...o.cur};plats.length=o.np;ring=null};
  const way=spec.way||'R',ex0=spec.exit||'R';let last='';
  for(let i=0;i<n||(way==='R'&&en==='L'&&s[X]<lo+(ex0==='R'?41:20)*T);){if(i>n+6)return null;const o=snap();const m=wpick(spec.beats);if(m===last&&ch(.75)&&Object.keys(spec.beats).length>3){if(++bad>60)return null;continue}
    if(way==='U'||way==='Z'){if(s[X]>lo+W0-70)d=-1;else if(s[X]<lo+60)d=1;else if(ch(way==='U'?.3:.12)&&i)d=-d}
    else d=1;
    try{M[m]();if(!s[GR]&&!s[I.RIDE])till(0,()=>s[GR],30);
      const minX=lo;if(s[X]<minX)throw FAIL;for(let f=o.f;f<fr.length;f+=1);
      if((way==='U'||way==='Z')&&(s[X]>lo+W0||s[Y]>S0.y*T+60))throw FAIL;if(way==='U'&&s[Y]>o.s[Y]+24)throw FAIL;if(way==='D'&&s[Y]<o.s[Y]-8)throw FAIL;if(way==='R'&&Math.abs(s[Y]-S0.y*T)>(spec.hi||13)*T)throw FAIL;if(way==='R'&&s[X]<o.s[X]+24)throw FAIL;
      if(s[X]>(GW-40)*T||s[Y]<26*T||s[Y]>(GH-26)*T)throw FAIL;
      seq.push(m);last=m;i++;
      // a note a little off the way
      if(wantN>notes&&i>=1&&(ch(.4)||i>=n-1)&&(cur.k==='rock'||cur.k==='ice'||cur.k==='plank')){const q=snap();for(let t=0;t<9&&notes<wantN;t++){try{const kd=ri(0,3);run(ch(.5)?Bk():0,ri(0,8));const dd=ch(.6)?Bk():F();st(dd|J);run(dd|J,ri(8,13));if(kd){run(dd,ri(0,8));dash(kd===1?U:kd===2?dd|U:dd)}run(dd,ri(0,5));if(plats.some(p=>Math.abs(p.ty*T-s[Y])<20&&s[X]>p.x0*T-14&&s[X]<(p.x1+1)*T+8))throw FAIL;
            const no={k:'n',x:Math.round(s[X]-2),y:Math.round(s[Y]),w:12,h:12};const sw2=sw.slice();back(q);for(let a=0;a<sw2.length;a++)if(sw2[a]&&!sw[a])sw[a]=2;add(no,0);notes=1}catch(x){if(x!==FAIL)throw x;back(q)}}}
    }catch(x){if(x!==FAIL)throw x;back(o);if(++bad>60)return null}}
  if(notes<wantN)return null;
  // the way out
  let minY=GH,maxY=0,minX=GW,maxX=0;const ext=()=>{minY=GH;maxY=0;minX=GW;maxX=0;for(let y=0;y<GH;y++)for(let x=0;x<GW;x++){const q=y*GW+x;if(sw[q]&&sw[q]!==3||g[q]){if(y<minY)minY=y;if(y>maxY)maxY=y;if(x<minX)minX=x;if(x>maxX)maxX=x}}};ext();
  let exits,ox,oy,w,h;const ex=spec.exit||'R';
  try{
    if(ex==='R'){d=1;if(cur.k!=='rock'){edge();jump(9);fall(1,5);land('rock',5)}ext();const end=Math.max(maxX+1,cur.x1+3);if(end-cur.x1>16)throw FAIL;const x=cur.x1+1;put(x,cur.ty,end-x+1,1,1);grow(x,cur.ty+1,end-x+1,2,1);for(let i=x;i<=end;i++){plat[cur.ty*GW+i]=1;for(let j=1;j<4;j++)sw[(cur.ty-j)*GW+i]=1}till(F(),()=>s[X]>=(end+1)*T-9,260);run(F(),6);
      exits=[{s:'R',a:cur.ty-4,b:cur.ty+1}];ox=S0.x-4;w=end+1-ox;if(en==='D')ox=Math.min(minX-2,S0.x-2),w=end+1-ox}
    else{const q=wpick({rope:1,wall:2,drum:1.4});const up=(s[Y]/T|0)-minY+3;if(up>13)throw FAIL;let topR;
      if(q==='wall'){edge(3);jump(12);const col=d>0?Math.floor((s[X]+8)/T)+1:Math.floor(s[X]/T)-1;topR=minY-4;put(d>0?col:col-2,topR-6,3,cur.ty-topR+5,1);till(F()|G,()=>s[I.CLB],30);till(F()|G|U,()=>s[Y]<topR*T-14,320)}
      else if(q==='rope'){edge(ri(2,8));jump(8);topR=minY-4;const rx=Math.round(s[X]+4+d*8-3);add({k:'r',x:rx,y:topR*T-24,w:6,h:s[Y]+20-topR*T+24});till(F()|U|G,()=>s[I.ROPE]===1,16);till(U|G,()=>s[Y]<topR*T-14,320)}
      else{if(up>8)throw FAIL;edge();jump(8);fall(2,8);const cx=Math.floor((s[X]+4)/T),ty=Math.ceil((s[Y]+17)/T);put(cx-1,ty,3,1,1);grow(cx-1,ty+1,3,2,1);add({k:'s',d:0,x:cx*T-4,y:ty*T-6,w:16,h:6});sw[(ty-1)*GW+cx]=1;till(0,()=>s[EV]&V.spring,30);const y0=s[Y];let m=y0;run(0,24);if(s[DASH])dash(U);topR=Math.ceil(s[Y]/T)+3;if(topR>minY-1)throw FAIL}
      const c=Math.floor((s[X]+4)/T);exits=[{s:'U',a:c-3,b:c+4}];ext();for(let y=topR-3;y<topR+3;y++)for(let x=c-1;x<=c+1;x++)if(!g[y*GW+x])sw[y*GW+x]=sw[y*GW+x]||1;oy=topR;ox=en==='L'?S0.x-4:Math.min(minX-2,S0.x-2);w=maxX+3-ox}
  }catch(x){if(x!==FAIL)throw x;return null}
  if(en==='L'){for(let y=0;y<GH;y++)for(let x=0;x<ox;x++)if(sw[y*GW+x]&&sw[y*GW+x]!==3)return null}
  ext();if(oy===undefined)oy=Math.max(1,minY-ri(3,5));h=maxY+4-oy;if(h<23){if(ex==='U')h=23;else{const m=23-h;oy-=m>>1;h=23}}if(oy<1||oy+h>GH-1)return null;
  if(w<50){const m=50-w;if(ex==='R'&&en==='L')return null;if(en==='L')w=50;else if(ex==='R'){ox-=m;w=50}else{ox-=m>>1;w=50}}if(ox<1||ox+w>GW-1)return null;
  if(w>(spec.maxW||130)||h>(spec.maxH||70))return null;
  // cut it out and grow the rock
  const c=new Uint8Array(w*h),q=new Uint8Array(w*h),pl=new Uint8Array(w*h);for(let y=0;y<h;y++)for(let x=0;x<w;x++){const k=(y+oy)*GW+x+ox;c[y*w+x]=g[k];q[y*w+x]=sw[k];pl[y*w+x]=plat[k]}
  for(const o of e){o.x-=ox*T;o.y-=oy*T}for(const o of exits)if(o.s==='R'){o.a-=oy;o.b-=oy}else{o.a=Math.max(0,o.a-ox);o.b=Math.min(w,o.b-ox)}
  fill(spec,c,q,pl,w,h,e,rnd,exits,en,sx/T-ox|0);
  const room={w,h,g:null,cells:c,e:e.map(o=>{const z={...o};for(const k of['i','s','cx','cy','N'])if(k!=='N'||z.k==='b')if(k!=='N')delete z[k];return z}),x:exits,sx:sx-ox*T,sy:sy-oy*T,sf:1,wind:spec.wind||null,dash:spec.dash||1,en,seq};
  P.link(room);
  if(spec.chase){const cd=ex==='U'?'U':'R';const u=P.fresh(room);let v=1e9;const wait=spec.chase.wait||70;for(let i=0;i<fr.length;i++){P.step(room,u,fr[i]);if(u[I.DEAD])return null;if(u[I.WON])break;if(i>wait+40){const q=i-wait;v=Math.min(v,cd==='U'?(h*T+30-(u[Y]+11)-26)*60/q:(u[X]+40-26)*60/q)}}if(v<14)return null;room.chase={d:cd,v:Math.round(v*(spec.chase.k||.8)),wait}}
  const t=prove(room,fr);if(!t)return null;fr.length=t;return{room,fr:fr.slice(),seq}}
/** Plays the keys in the room. Gives the step of the way out, or 0. */
function prove(room,fr){const s=P.fresh(room);for(let i=0;i<fr.length;i++){P.step(room,s,fr[i]);if(s[I.DEAD])return 0;if(s[I.WON])return i+1}return 0}
function noise(rnd){const a=[];for(let i=0;i<1024;i++)a.push(rnd());const v=(x,y)=>a[(x*37+y*101)&1023],m=(p,q,u)=>p+(q-p)*u*u*(3-2*u);return(x,y,s)=>{x/=s;y/=s;const i=Math.floor(x),j=Math.floor(y),u=x-i,w=y-j;return m(m(v(i,j),v(i+1,j),u),m(v(i,j+1),v(i+1,j+1),u),w)}}
function fill(spec,c,q,pl,w,h,e,rnd,exits,en,sx){const nz=noise(rnd),dist=new Float32Array(w*h).fill(99);const ok=(x,y)=>x>=0&&y>=0&&x<w&&y<h;
  for(let y=0;y<h;y++)for(let x=0;x<w;x++)if(q[y*w+x]&&q[y*w+x]!==3)dist[y*w+x]=0;
  for(let p=0;p<2;p++){for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=y*w+x;for(const[a,b,k]of[[-1,0,1],[0,-1,1],[-1,-1,1.4],[1,-1,1.4]])if(ok(x+a,y+b))dist[i]=Math.min(dist[i],dist[(y+b)*w+x+a]+k)}for(let y=h-1;y>=0;y--)for(let x=w-1;x>=0;x--){const i=y*w+x;for(const[a,b,k]of[[1,0,1],[0,1,1],[1,1,1.4],[-1,1,1.4]])if(ok(x+a,y+b))dist[i]=Math.min(dist[i],dist[(y+b)*w+x+a]+k)}}
  const shape=spec.shape||'cave',keep=c.slice(),near=1.9;
  const setR=(x,y)=>{const i=y*w+x;if(!c[i]&&!q[i])c[i]=1};
  if(shape==='cave'||shape==='ruin'||shape==='ship')for(let y=0;y<h;y++)for(let x=0;x<w;x++){let a=x,b=y,lim=2.2+nz(x+7,y+3,7)*4.2;if(shape!=='cave'){a=Math.min(w-1,(x/3|0)*3+1);b=Math.min(h-1,(y/3|0)*3+1);let m=99;for(let j=-1;j<2;j++)for(let i=-1;i<2;i++)if(ok(a+i,b+j))m=Math.min(m,dist[(b+j)*w+a+i]);if(m>1.6+nz(a,b,9)*3)setR(x,y);continue}if(dist[y*w+x]>lim)setR(x,y)}
  if(shape==='ridge'||shape==='isle'||shape==='half'){for(let x=0;x<w;x++)for(let y=0;y<h-1;y++){if(keep[y*w+x]===1||keep[y*w+x]===2){const dep=shape==='isle'?2+nz(x,y,4)*5:200;for(let j=y+1,m=0;j<h&&m<dep;j++,m++){if(q[j*w+x]===1||q[j*w+x]===2||dist[j*w+x]<near&&!keep[j*w+x]&&m>1)break;setR(x,j)}}}
    if(shape==='half')for(let y=0;y<h;y++)for(let x=0;x<w;x++)if(y>h*.45&&dist[y*w+x]>2.4+nz(x,y,6)*4)setR(x,y);
    if(shape==='ridge')for(let x=0;x<w;x++){const top=h-2-Math.floor(nz(x,5,9)*6);for(let y=top;y<h;y++)if(dist[y*w+x]>3)setR(x,y)}}
  // tidy: no crumbs of rock, no single holes
  const solidC=(x,y)=>{if(x<0)x=0;if(x>=w)x=w-1;if(y<0)y=0;if(y>=h)y=h-1;const k=c[y*w+x];return k===1||k===2};
  for(let p=0;p<3;p++){const n=c.slice();for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=y*w+x,k=(solidC(x-1,y)?1:0)+(solidC(x+1,y)?1:0)+(solidC(x,y-1)?1:0)+(solidC(x,y+1)?1:0);if(c[i]===1&&!keep[i]&&(k<=1||!solidC(x-1,y)&&!solidC(x+1,y)||!solidC(x,y-1)&&!solidC(x,y+1)))n[i]=0;else if(!c[i]&&!q[i]&&k>=3&&dist[i]>near)n[i]=1}c.set(n)}
  // the walls of the room are closed, but for its doors
  const door=(x,y)=>exits.some(o=>o.s==='R'?x>w-3&&y>=o.a&&y<o.b:y<2&&x>=o.a&&x<o.b);
  if(shape!=='isle')for(let y=0;y<h;y++){const Lx=0,Rx=w-1;for(const x of[Lx,Rx]){if(!q[y*w+x]&&!door(x,y)&&(shape==='cave'||shape==='ruin'||shape==='ship'||en==='D'&&x===0&&y>h*.6))setR(x,y)}}
  // under the door she came through from below: rock left and right of the shaft
  if(en==='D')for(let y=0;y<h;y++)for(const x of[sx-2,sx-1,sx+3,sx+4])if(ok(x,y)&&c[y*w+x]===0&&!q[y*w+x]&&y>0&&(c[(y-1)*w+x]===1))setR(x,y);
  // ice on it
  if(spec.ice)for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=y*w+x;if(c[i]===1&&!keep[i]&&nz(x+40,y,6)<spec.ice)c[i]=2}
  // thorns: whole stretches, never on the ledges of the way
  const sp=spec.spikes??.5,marg=spec.near??1.5;const occ=(x,y)=>e.some(o=>o.k!=='n'&&o.k!=='u'&&o.k!=='r'&&o.x<x*8+8&&o.x+o.w>x*8&&o.y<y*8+8&&o.y+o.h>y*8);
  const cand=(x,y,dx,dy)=>{if(!ok(x,y)||c[y*w+x]||q[y*w+x]||dist[y*w+x]<marg||occ(x,y))return false;const a=x+dx,b=y+dy;if(!ok(a,b))return false;const k=c[b*w+a];if(k!==1&&k!==2)return false;if(pl[b*w+a])return false;if(door(x,y))return false;return true};
  const line=(horizontal,dx,dy,code,p)=>{const A=horizontal?h:w,B=horizontal?w:h;for(let a=0;a<A;a++){let b=0;while(b<B){const at=k=>horizontal?[k,a]:[a,k];if(!cand(...at(b),dx,dy)){b++;continue}let z=b;while(z<B&&cand(...at(z),dx,dy))z++;for(let k=b;k<z;){const len=Math.min(z-k,3+Math.floor(rnd()*6));if(rnd()<p)for(let u=k;u<k+len;u++){const[x,y]=at(u);c[y*w+x]=code}k+=len}b=z}}};
  line(true,0,1,4,Math.min(.95,sp*1.5));line(true,0,-1,5,sp*.55);line(false,1,0,6,sp*.5);line(false,-1,0,7,sp*.5)}
const CH='.#i=^v<>q';
const pack=room=>{let o='',a=0,p=-1;const f=()=>{if(p>=0)o+=(a>1?a:'')+CH[p]};for(const k of room.cells){if(k===p)a++;else{f();p=k;a=1}}f();return o};
const unpack=(str,w,h)=>{const c=new Uint8Array(w*h);let i=0;str.replace(/(\d*)([^\d])/g,(_,n,k)=>{const v=CH.indexOf(k);for(let q=0;q<(+n||1);q++)c[i++]=v;return''});return c};
return{build,prove,rng,pack,unpack,noise,CH}};
const GEN=GENF(typeof PHY!=='undefined'?PHY:require('./phys.js'));
if(typeof module!=='undefined')module.exports=GEN;
