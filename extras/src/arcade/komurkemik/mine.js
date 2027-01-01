/* Coal & Bone: below. The digger, what flies out of the rock, who crawls in it, what is thrown. */
'use strict';
const IN={x:0,y:0,use:false};
let M={dig:null,swing:0,hurt:0,calm:9,air:6,stuck:0,walk:0,act:'idle',dropT:0,lift:0,ld:0,open:0,shock:5,bio:-1,cl:0},DROP=[],CR=[],BOMB=[],crT=3;
const px=()=>Math.floor(G.m.x/TS),py=()=>Math.floor(G.m.y/TS);
const bioAt=(x,y)=>inW(x,y)?W.b[cell(x,y)]:0;
const inShaft=()=>Math.abs(G.m.x-(MID*TS+8))<TS*1.6&&py()<=W.shaft;
function resetMine(){DROP=[];CR=[];BOMB=[];M={dig:null,swing:0,hurt:0,calm:9,air:6,stuck:0,walk:0,act:'idle',dropT:0,lift:0,ld:0,open:0,shock:5,bio:-1,cl:0}}
const free=(x,y)=>{const a=4.4,b=6;return!solid(Math.floor((x-a)/TS),Math.floor((y-b)/TS))&&!solid(Math.floor((x+a)/TS),Math.floor((y-b)/TS))&&!solid(Math.floor((x-a)/TS),Math.floor((y+b)/TS))&&!solid(Math.floor((x+a)/TS),Math.floor((y+b)/TS))&&y>b-1};
function hurtMe(d,why){if(G.fl.god||d<=0)return;if(P.dodge&&d>3&&chance(P.dodge/100))return;G.m.hp-=d*DIFF[G.diff].m;M.calm=0;if(d>2){M.hurt=.25;tell('ouch',d,why)}if(G.m.hp<=0)faint(why)}
/** He is carried up; half of the bag stays where he fell. */
function faint(why){const b={};let n=0;for(const k in G.m.bag){const h=Math.floor(G.m.bag[k]/2);if(h){b[k]=h;G.m.bag[k]-=h;n+=h}}if(n)G.grave={x:G.m.x,y:G.m.y,bag:b};G.m.x=MID*TS+8;G.m.y=4*TS+6;G.m.hp=hpMax()*.5;M.calm=9;M.dig=null;CR=[];tell('faint',why,n);unload()}
function drop(x,y,e,n){for(let i=0;i<DROP.length;i++){const d=DROP[i];if(d.e===e&&hyp(d.x-x,d.y-y)<12&&d.n<40){d.n+=n;return}}DROP.push({x,y,e,n,vx:rr(-26,26),vy:rr(-50,-14),t:0});if(DROP.length>90)DROP.shift()}
/** One cell is opened. by: pick, blast */
function breakCell(x,y,by){const k=tAt(x,y);if(k===BED||!SOLID[k])return false;const i=cell(x,y),o=W.o[i];W.t[i]=AIR;W.o[i]=0;W.hurt.delete(i);W.fog[i]=1;if(W.at.has(i-WW))W.at.delete(i-WW);G.stats.blocks++;tell('broke',x,y,k,o,W.b[i],by);
  if(o){const e=EL[o-1];let n=1+(chance(.55)?1:0)+(e.f<8?1:0);if(chance((P.luck||0)/100))n*=2;drop(x*TS+8,y*TS+8,o-1,n)}touch(x,y);return true}
function mined(e,n){const a=stepOf(e);G.mined[e]=(G.mined[e]||0)+n;if(!G.seen[e])see(e);const b=stepOf(e);if(b>a){tally();tell('learn',e,b)}}
function stepMine(dt){const m=G.m,sh=inShaft();M.swing=Math.max(0,M.swing-dt);M.hurt=Math.max(0,M.hurt-dt);M.calm+=dt;M.cl=Math.max(0,M.cl-dt);flow(dt);
  let ix=IN.x,iy=IN.y;const len=hyp(ix,iy);if(len>1){ix/=len;iy/=len}const go=len>.18;
  const cx=px(),cy=py(),B=BIO[bioAt(cx,clamp(cy,0,WH-1))],here=tAt(cx,cy),wet=here===WATER,hz=HAZ[B.hz];
  if(cy>=0&&M.bio!==bioAt(cx,cy)){M.bio=bioAt(cx,cy);if(!sh||B.k==='loam'){if(!G.said['b_'+B.k]){G.said['b_'+B.k]=1;tell('land',B.k);say(B.k);checkGoal()}else tell('land2',B.k)}}
  if(cy>G.stats.deep)G.stats.deep=cy;
  // the lift carries him fast along the shaft
  let sp=66*kit('boot').v*(1+((P.move||0)+(P.all||0))/100);if(wet)sp*=has('helm')?.85:.62;if(B.k==='candy'&&!has('soles')&&!sh)sp*=.58;if(has('soles')&&B.k==='candy')sp*=1.05;
  if(sh&&iy&&sgn(iy)!==M.ld){M.ld=sgn(iy);M.lift=0}/* turned round: slow again, so that a row can be met */
  if(sh&&Math.abs(iy)>.5){M.lift=Math.min(1,M.lift+dt*2.2);sp*=1+M.lift*(3.2+G.b.lift*.55)}else M.lift=Math.max(0,M.lift-dt*3);
  if(sh&&Math.abs(iy)<.2){const c=cy*TS+8;m.y+=clamp(c-m.y,-60*dt,60*dt)}
  let moved=false;M.act=go?'walk':'idle';
  if(go){if(Math.abs(ix)>.2)m.f=sgn(ix);
    const main=Math.abs(ix)>=Math.abs(iy)?0:1,go_=sp*dt*(sp>360?2:1);let tx=null;
    const tryAxis=ax=>{const v=ax?iy:ix;if(Math.abs(v)<.25)return false;const s=sgn(v)*Math.min(Math.abs(v)*1.15,1)*go_/steps,nx=ax?m.x:m.x+s,ny=ax?m.y+s:m.y;
      if(free(nx,ny)){m.x=nx;m.y=ny;return true}
      // slide round a corner when the way straight on is open
      const gx=ax?cx:cx+sgn(v),gy=ax?cy+sgn(v):cy;if(!solid(gx,gy)){const c=(ax?cx:cy)*TS+8,p=ax?m.x:m.y,d=clamp(c-p,-go_/steps,go_/steps);if(ax)m.x+=d;else m.y+=d;if(free(m.x+(ax?0:s),m.y+(ax?s:0))){if(ax)m.y+=s;else m.x+=s}return true}
      if(!tx)tx=[gx,gy,ax];return false};
    /* fast in the lift, but never more than four points at once: a longer jump would stand still above a short way */const steps=Math.ceil(go_/4)||1;for(let q=0;q<steps;q++){moved=tryAxis(main)||moved;if(!moved||Math.abs(main?ix:iy)>.38)moved=tryAxis(1-main)||moved}
    if(!free(m.x,m.y)){for(const[a,b]of[[0,0],[1,0],[-1,0],[0,-1],[0,1]])if(!solid(cx+a,cy+b)){m.x=(cx+a)*TS+8;m.y=(cy+b)*TS+8;break}}
    const want=main?[cx,cy+sgn(iy),1]:[cx+sgn(ix),cy,0];if(solid(want[0],want[1]))tx=want;else if(tx&&moved)tx=null;
    if(tx&&solid(tx[0],tx[1])){// dig
      const[gx,gy,ax]=tx,i=cell(gx,gy);M.act='dig';const c=(ax?cx:cy)*TS+8,p=ax?m.x:m.y,d=clamp(c-p,-40*dt,40*dt);if(ax){if(free(m.x+d,m.y))m.x+=d}else if(free(m.x,m.y+d))m.y+=d;
      M.dig={x:gx,y:gy};const h=hard(gx,gy),pk_=kit('pick');if(h>pk_.s+.01){M.stuck+=dt;if(M.swing<=0){M.swing=.38;tell('clink',gx,gy,h)}}
      else{M.stuck=0;const pw=5.2*pk_.v*(1+((P.dig||0)+(P.all||0))/100);if(M.swing<=0){M.swing=clamp(.3-.012*pk_.v,.13,.3);const need=toil(gx,gy),q=(W.hurt.get(i)||0)+pw*M.swing;if(B.hz==='sharp'&&!has('gloves')&&tAt(gx,gy)!==BRICK&&chance(.3))hurtMe(2.4,'sharp');
          if(q>=need){W.hurt.delete(i);M.dig=null;breakCell(gx,gy,'pick')}else{W.hurt.set(i,q);tell('chip',gx,gy,W.b[i],W.o[i],q/need)}}}}
    else M.dig=null}
  else M.dig=null;
  M.walk+=(moved?sp*dt:0);if(!moved&&M.act==='walk')M.act='idle';if(moved&&!solid(cx,cy+1)&&!sh)M.act=M.act==='dig'?'dig':'climb';
  // what the place does to him
  if(here===LAVA){hurtMe((has('apron')?5:34)*dt,'lava');if(M.hurt<=0){M.hurt=.2;tell('ouch',5,'lava')}}
  if(wet&&!has('helm')){M.air-=dt;if(M.air<0)hurtMe(9*dt,'water')}else M.air=Math.min(6,M.air+dt*3);
  if(here===GAS&&B.k==='fungus'&&!has('mask'))hurtMe(7*dt,'gas');
  if(hz&&!sh&&!has(hz[1])&&hz[2]&&B.hz!=='water'&&B.hz!=='sharp'&&B.hz!=='shock'){hurtMe(hz[2]*1.5*dt,B.hz)}
  if(B.hz==='shock'&&!sh){M.shock-=dt;if(M.shock<0){M.shock=rr(4,8);const sx=m.x+rr(-60,60);tell('bolt',sx,m.y);if(!has('rubber'))hurtMe(15,'shock')}}
  if(here===GAS&&B.k==='coal'&&chance(dt*1.4))boomGas(cx,cy);
  for(let a=-1;a<2;a++)for(let b=-2;b<1;b++)if(tAt(cx+a,cy+b)===LOOSE&&b<0&&a===0&&W.active.has(cell(cx,cy+b))&&false)0;
  const calm=M.calm>4;if(sh)m.hp=Math.min(hpMax(),m.hp+18*dt);else if(calm)m.hp=Math.min(hpMax(),m.hp+(2.2+hpMax()*.012)*dt);m.hp=Math.min(m.hp,hpMax());
  // the light finds the way
  const R=5;for(let y=-R;y<=R;y++)for(let x=-R;x<=R;x++)if(x*x+y*y<=R*R&&inW(cx+x,cy+y))W.fog[cell(cx+x,cy+y)]=1;
  // emptying
  if(sh||G.hop.some(h=>Math.abs(h.x*TS+8-m.x)<20&&Math.abs(h.y*TS+8-m.y)<20)){M.dropT-=dt;if(M.dropT<=0&&bagN()>0){unload();M.dropT=.5}}
  if(G.grave&&hyp(G.grave.x-m.x,G.grave.y-m.y)<16){for(const k in G.grave.bag)G.m.bag[k]=(G.m.bag[k]||0)+G.grave.bag[k];G.grave=null;tell('grave')}
  stepDrops(dt);stepThings(dt,cx,cy);stepCrit(dt,cx,cy);stepBombs(dt)}
function boomGas(x,y){const q=[[x,y]],s=new Set();while(q.length&&s.size<46){const[a,b]=q.pop(),i=cell(a,b);if(!inW(a,b)||s.has(i)||W.t[i]!==GAS)continue;s.add(i);q.push([a+1,b],[a-1,b],[a,b+1],[a,b-1])}for(const i of s){W.t[i]=AIR;const a=i%WW,b=i/WW|0;W.ver++;if(chance(.4))tell('boom',a*TS+8,b*TS+8,14,'fire')}const n=s.size;if(!n)return;tell('boom',G.m.x,G.m.y,30,'fire');hurtMe(Math.min(46,12+n*1.2),'blast')}
function stepDrops(dt){const m=G.m,r=(24+(P.pull||0)*.3)*(has('magnet')?2.1:1);for(let i=DROP.length-1;i>=0;i--){const d=DROP[i];d.t+=dt;const dx=m.x-d.x,dy=m.y-d.y,l=hyp(dx,dy),room=bagMax()-bagN();if(d.t>.22&&l<r&&room>0){const v=170*dt;d.x+=dx/l*Math.min(v,l);d.y+=dy/l*Math.min(v,l);if(l<9){const n=Math.min(d.n,room);G.m.bag[d.e]=(G.m.bag[d.e]||0)+n;mined(d.e,n);d.n-=n;tell('got',d.e,n);checkGoal();if(d.n<=0)DROP.splice(i,1);if(bagN()>=bagMax())tell('full')}}
    else{d.vy+=220*dt;const nx=d.x+d.vx*dt,ny=d.y+d.vy*dt;if(!solid(Math.floor(nx/TS),Math.floor(d.y/TS)))d.x=nx;else d.vx*=-.4;if(!solid(Math.floor(d.x/TS),Math.floor((ny+4)/TS)))d.y=ny;else{d.vy*=-.3;d.vx*=.7;if(Math.abs(d.vy)<12)d.vy=0}}}}
/** Chests, cages, relics and seals open when he stands at them. */
function stepThings(dt,cx,cy){let q=null;for(let a=-1;a<2;a++)for(let b=-1;b<2;b++){const o=inW(cx+a,cy+b)&&W.objAt.get(cell(cx+a,cy+b));if(o&&!G.done['o'+o.id])q=o}if(!q){M.open=0;M.at=null;return}if(M.at!==q){M.at=q;M.open=0}
  const need=q.k==='cage'?1.4:q.k==='seal'?9/Math.max(.5,kit('pick').v/8.2):q.k==='relic'?.7:.45;if(q.k==='seal'&&kit('pick').s<8)return;M.open+=dt/need;if(q.k==='seal'&&chance(dt*.45)&&CR.length<7)spawnCrit('clot',cx+ri(-4,4),cy-2);if(M.open<1)return;M.open=0;G.done['o'+q.id]=1;const x=q.x*TS+8,y=q.y*TS+8,B=BIO[q.b];
  if(q.k==='chest'){G.stats.chests++;const c=Math.round((9+q.y*.26)*(q.q*.8+.4)*rr(.8,1.3)*pc('coin'));G.coin+=c;const L=EL.filter(e=>e.b[0]===q.b);for(let i=0;i<q.q+1;i++){const e=pick(L);drop(x,y-4,e.i,clamp(Math.round(40/e.f*rr(.7,1.3)),3,9))}let item=null;const S=MKL.filter(m=>(q.q===3?m.g==='cha'||m.g==='arm'||m.g==='wep':m.g==='bomb'||m.g==='shell')&&Math.abs(m.s-Math.min(10,B.t+(q.q===3?1:0)))<=1);if(S.length&&(q.q===3||chance(.6))){item=pick(S);G.stock[item.k]=(G.stock[item.k]||0)+(item.many||1)}tell('chest',q,c,item&&item.k)}
  else if(q.k==='cage'){G.stats.freed++;const m=hire(2);if(!m){G.wait++;G.coin+=40}tell('freed',q,m)}
  else if(q.k==='relic'){const r=RELIC[q.r];G.rel[r.k]=1;tally();tell('relic',q,r);if(r.k==='brasstag')say('tag')}
  else if(q.k==='seal'){G.seals++;tell('seal',q,G.seals);say(G.seals>=4?'seals':'seal');if(G.seals>=4)G.fl.choose=1;for(let i=0;i<5;i++)spawnCrit('clot',cx+ri(-4,4),cy-2)}
  checkGoal()}
function spawnCrit(k,x,y){if(!inW(x,y)||solid(x,y))return null;const D=CRIT[k],c={k,x:x*TS+8,y:y*TS+8,vx:0,vy:0,hp:D.hp*DIFF[G.diff].hp,mx:D.hp*DIFF[G.diff].hp,t:rr(0,9),cd:1,f:1,z:0};CR.push(c);return c}
function stepCrit(dt,cx,cy){crT-=dt;if(crT<0){crT=rr(2.6,5.5)/DIFF[G.diff].m;const near=CR.length;if(near<5&&cy>8&&Math.abs(cx-MID)>4)for(let p=0;p<24;p++){const a=rnd()*TAU,r=rr(8,14),x=Math.round(cx+Math.cos(a)*r),y=Math.round(cy+Math.sin(a)*r);if(!inW(x,y)||SOLID[tAt(x,y)]||tAt(x,y)===LAVA)continue;const L=CRB[BIO[bioAt(x,y)].k];if(L){spawnCrit(pick(L),x,y);break}}}
  const m=G.m,sh=inShaft();
  for(let i=CR.length-1;i>=0;i--){const c=CR[i];if(!c)break;const D=CRIT[c.k];c.t+=dt;c.cd-=dt;c.z=Math.max(0,c.z-dt);c.hit=Math.max(0,(c.hit||0)-dt);const dx=m.x-c.x,dy=m.y-c.y,l=hyp(dx,dy)||1;if(l>TS*24){CR.splice(i,1);continue}if(c.z>0)continue;
    const v=D.v,see_=l<TS*9&&!sh;let ax=0,ay=0;const ok=(x,y)=>!solid(Math.floor(x/TS),Math.floor(y/TS));
    if(D.m==='fly'||D.m==='shoot'){const far_=D.m==='shoot'&&l<64;if(see_){ax=dx/l*(far_?-.3:1);ay=dy/l*(far_?-.3:1)}ax+=Math.cos(c.t*1.9+i)*.6;ay+=Math.sin(c.t*2.6+i)*.6;const nx=c.x+ax*v*dt,ny=c.y+ay*v*dt;if(ok(nx+sgn(ax)*5,c.y))c.x=nx;if(ok(c.x,ny+sgn(ay)*5))c.y=ny;if(D.m==='shoot'&&see_&&c.cd<0&&l<130){c.cd=2.3;BOMB.push({k:'spark',x:c.x,y:c.y,vx:dx/l*95,vy:dy/l*95,t:2.4,d:D.d,c:D.g||D.c})}}
    else if(D.m==='dig'){if(see_){ax=dx/l;ay=dy/l}c.x+=(ax+Math.cos(c.t*3)*.5)*v*dt;c.y+=(ay+Math.sin(c.t*3)*.5)*v*dt}
    else{c.vy+=330*dt;const gr=!ok(c.x,c.y+7);if(D.m==='hop'){if(gr){c.vx=0;if(c.cd<0||c.vy>0&&!c.w){c.w=rr(.4,1);}c.w-=dt;if(c.w<=0){c.w=0;c.vy=-rr(105,150);c.vx=(see_?sgn(dx):pick([-1,1]))*v*1.6}}}else{if(see_)c.vx=sgn(dx)*v;else if(chance(dt))c.vx=pick([-1,0,1])*v*.5;if(gr&&!ok(c.x+sgn(c.vx)*8,c.y)&&see_)c.vy=-130}
      const nx=c.x+c.vx*dt,ny=c.y+clamp(c.vy,-200,200)*dt;if(ok(nx+sgn(c.vx)*5,c.y))c.x=nx;if(ok(c.x,ny+(c.vy>0?6:-5)))c.y=ny;else c.vy=c.vy>0?0:20}
    c.f=sgn(ax||c.vx||1);if(l<14&&c.cd<.2&&!sh){c.cd=1;hurtMe(D.d,c.k);tell('bite',c)}
    // his pick answers by itself
    if(l<25&&M.cl<=0){M.cl=.36;M.swing=Math.max(M.swing,.18);m.f=-sgn(c.x<m.x?1:-1);const d=5.5*kit('pick').v*rr(.85,1.2);c.hp-=d;c.hit=.12;c.vx=-dx/l*70;c.x-=dx/l*5;tell('whack',c,d);if(c.hp<=0)killCrit(i)}}}
function killCrit(i){const c=CR[i];if(!c)return;CR.splice(i,1);G.stats.crit++;const q=Math.round((1+CRIT[c.k].hp*.09)*pc('coin'));G.coin+=q;tell('critdie',c,q);if(chance(.3)){const B=bioAt(Math.floor(c.x/TS),Math.floor(c.y/TS)),L=EL.filter(e=>e.b[0]===B);if(L.length)drop(c.x,c.y,pick(L).i,1)}}
/* ---- thrown things ---- */
function useBomb(k){k=k||G.use;const q=MK[k];if(!q||q.g!=='bomb'||!(G.stock[k]>0))return false;if(k==='jelly'&&G.m.hp>=hpMax()-1)return false;if(k==='hopper'&&(inShaft()||G.hop.length>=4&&!G.hop.shift()))return false;G.stock[k]--;const m=G.m;
  if(k==='jelly'){m.hp=Math.min(hpMax(),m.hp+hpMax()*.6);tell('heal')}
  else if(k==='hopper'){G.hop.push({x:px(),y:py()});tell('hopper')}
  else if(k==='flare'){const cx=px(),cy=py(),R=11;for(let y=-R;y<=R;y++)for(let x=-R;x<=R;x++)if(x*x+y*y<R*R&&inW(cx+x,cy+y)){const i=cell(cx+x,cy+y);W.fog[i]=1;if(W.o[i])W.lit.set(i,26)}tell('flare')}
  else BOMB.push({k,x:m.x,y:m.y,vx:k==='fizzbomb'?m.f*10:0,vy:0,t:k==='cracker'?.9:1.3,f:m.f});
  tell('throw',k);return true}
const blastP=()=>harm('blast');
function blast(x,y,r,pw,d){const cx=Math.floor(x/TS),cy=Math.floor(y/TS);for(let b=-Math.ceil(r);b<=r;b++)for(let a=-Math.ceil(r);a<=r;a++){if(a*a+b*b>r*r+.3)continue;if(hard(cx+a,cy+b)<=pw)breakCell(cx+a,cy+b,'blast');if(tAt(cx+a,cy+b)===GAS){W.t[cell(cx+a,cy+b)]=AIR}}tell('boom',x,y,r*TS,'blast');for(let i=CR.length-1;i>=0;i--){const c=CR[i];if(hyp(c.x-x,c.y-y)<r*TS+10){c.hp-=d*blastP();c.hit=.2;if(c.hp<=0)killCrit(i)}}if(hyp(G.m.x-x,G.m.y-y)<r*TS*.8&&!inShaft())hurtMe(9,'blast')}
function stepBombs(dt){for(let i=BOMB.length-1;i>=0;i--){const b=BOMB[i];b.t-=dt;
    if(b.k==='spark'){b.x+=b.vx*dt;b.y+=b.vy*dt;if(hyp(b.x-G.m.x,b.y-G.m.y)<10){hurtMe(b.d,'spark');b.t=0}if(b.t<=0||solid(Math.floor(b.x/TS),Math.floor(b.y/TS))){tell('puff',b.x,b.y,b.c);BOMB.splice(i,1)}continue}
    if(b.k==='fizzbomb'||b.k==='borer'){if(b.t<.9){b.step=(b.step||0)+dt;if(b.step>.05){b.step=0;b.n=(b.n||0)+1;const pw=kit('pick').s+1,X=Math.floor(b.x/TS),Y=Math.floor(b.y/TS);if(b.k==='fizzbomb'){b.x+=b.f*TS;for(const a of[0,-1])if(hard(X+b.f,Y+a)<=pw)breakCell(X+b.f,Y+a,'blast')}else{b.y+=TS;if(hard(X,Y+1)<=pw)breakCell(X,Y+1,'blast')}tell('puff',b.x,b.y,'#fff');if(b.n>(b.k==='borer'?16:13)||hard(X,Y)===99)b.t=0}else if(b.t<.1&&(b.n||0)<16)b.t=.1}if(b.t<=0)BOMB.splice(i,1);continue}
    if(!solid(Math.floor(b.x/TS),Math.floor((b.y+5)/TS)))b.y+=70*dt;
    if(b.t<=0){BOMB.splice(i,1);const pw=kit('pick').s;if(b.k==='cracker')blast(b.x,b.y,1.5,pw,18);else if(b.k==='dynamite')blast(b.x,b.y,3.1,pw+1,60);else if(b.k==='iceflask'){const cx=Math.floor(b.x/TS),cy=Math.floor(b.y/TS);for(let y=-5;y<6;y++)for(let x=-5;x<6;x++)if(x*x+y*y<27&&tAt(cx+x,cy+y)===LAVA)setT(cx+x,cy+y,GLASS);for(const c of CR)if(hyp(c.x-b.x,c.y-b.y)<90)c.z=6;tell('boom',b.x,b.y,70,'frost')}}}}
/** Hired diggers, the same pace day and night. */
function stepWork(dt){for(const w of G.work){w.a+=workRate(w.e)*dt/60;if(w.a>=1){const n=Math.floor(w.a);w.a-=n;G.inv[w.e]=(G.inv[w.e]||0)+n;const a=stepOf(w.e);G.mined[w.e]=(G.mined[w.e]||0)+n;if(stepOf(w.e)>a){tally();tell('learn',w.e,stepOf(w.e))}tell('work',w.e,n)}}}
