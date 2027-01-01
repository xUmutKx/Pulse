'use strict';
/* Thin Air: the eight who bar the way. How they move and strike is part of the room's clockwork (phys.js asks here), so every fight can be played through by the prover before it is given to anybody.
   A guardian is never fought with a weapon: it is waited out, and once its heart lies open a dash or a landing on it is a breath given back. */
const BOSSF=P=>{const{I,V,HW,HH}=P,{X,Y,VX,VY,DTM,DWU,LAU,JVT,JVS,DASH,STAM,GR,ROPE,CLB,EV,DEAD,WJT,T:TT}=I,BH=P.boss;
const HP=0,M=1,MT=2,BX=3,BY=4,BVX=5,BVY=6,A1=7,A2=8,INV=9,N=10,OP=11,D=12,A3=13,A4=14,A5=15;
const rnd=(a,b)=>{let h=Math.imul(a+7|0,374761393)+Math.imul(b+3|0,668265263)|0;h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const set=(s,o,m)=>{s[o+M]=m;s[o+MT]=0},cue=s=>{s[EV]|=V.cue},boom=s=>{s[EV]|=V.boom},cx=s=>s[X]+4,cy=s=>s[Y]+5.5,cl=(v,a,b)=>v<a?a:v>b?b:v,ease=u=>u<=0?0:u>=1?1:u*u*(3-2*u);
const S=[];/* what flies: [x, y, half width, half height, kind, turn] */
const shot=(x,y,w,h,k,a)=>{S.push([x,y,w,h||w,k||0,a||0])};
/* things that fall from above: n of them since the step t0, each with a warning first */
function rain(s,t,t0,n,salt,x0,x1,fy,v,gap,k){const q=t-t0;if(t0<=0||q<0)return;for(let i=0;i<n;i++){const u=q-34-i*(gap||11);if(u<-34)continue;const x=x0+12+rnd(salt*17+i,i*3)*(x1-x0-24),y=u<0?-1e3:-14+u*(v||2.1)+u*u*.012;if(u<0)shot(x,7,0,0,90,u/-34);else if(y<fy-3)shot(x,y,3.4,5,k||1,i)}}
const K={
/* 1. Tumbler: a round old stone in a coat of brambles. It rolls at whoever wakes it, and is dizzy when it meets the wall. */
tumbler:{hp:3,R:18,init(r,s,o){s[o+BX]=r.boss.x1-34;s[o+BY]=r.boss.y-18},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],R=18,fy=b.y-R,m=s[o+M],q=s[o+MT];
  if(m===0){if(q>80)set(s,o,1)}
  else if(m===1){if(q===1){s[o+D]=cx(s)<s[o+BX]?-1:1;cue(s)}if(q>44-hp*6){set(s,o,2);s[o+BVX]=0;s[o+A1]=hp>1?1:0;s[o+N]++}}
  else if(m===2){const top=104+hp*18;s[o+BVX]+=s[o+D]*380/60;if(Math.abs(s[o+BVX])>top)s[o+BVX]=s[o+D]*top;if(hp>0&&s[o+BY]>=fy&&q%78===58)s[o+BVY]=-190-hp*14;
   s[o+BX]+=s[o+BVX]/60;if(s[o+BX]<b.x0+R||s[o+BX]>b.x1-R){s[o+BX]=cl(s[o+BX],b.x0+R,b.x1-R);boom(s);if(s[o+A1]>0){s[o+A1]--;s[o+D]*=-1;s[o+BVX]=s[o+D]*50}else{set(s,o,3);s[o+A4]=t}}}
  else if(m===3){s[o+OP]=q>12?1:0;if(q>150-hp*10){s[o+OP]=0;set(s,o,1)}}
  else if(m===4&&q>58)set(s,o,1);
  if(s[o+BY]<fy||s[o+BVY]<0){s[o+BVY]+=720/60;s[o+BY]+=s[o+BVY]/60;if(s[o+BY]>=fy){s[o+BY]=fy;s[o+BVY]=0;boom(s)}}s[o+A3]+=s[o+M]===2?s[o+BVX]/60/R:0},
 body(r,s,o,f){f(s[o+BX],s[o+BY],15)},heart(r,s,o){return[s[o+BX],s[o+BY]-5,19]},shots(r,s,o,t){rain(s,t,s[o+A4],2+s[o+HP],s[o+N],r.boss.x0,r.boss.x1,r.boss.y,2.2,14,1)}},
/* 2. Ironmouth: the great bell swings; when both hand bells have answered it, it hangs still and listens. */
bell:{hp:3,init(r,s,o){s[o+BX]=r.boss.px;s[o+BY]=r.boss.py+r.boss.L},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],m=s[o+M],q=s[o+MT];
  if(m===0){const w=1.35+hp*.22,am=[.56,.72,.86][Math.min(2,hp)];if(q>40){s[o+A2]=Math.min(am,s[o+A2]+.005);s[o+A3]+=w/60}
    const per=210-hp*24;if(q>90&&q%per===per-1){s[o+A4]=t;s[o+N]++;boom(s);s[EV]|=V.toll}
    b.hb.forEach((h,i)=>{if(!(s[o+A1]&1<<i)&&s[X]<h[0]+12&&s[X]+HW>h[0]&&s[Y]<h[1]+12&&s[Y]+HH>h[1]){s[o+A1]|=1<<i;s[EV]|=V.bell;if(!s[o+A5])s[o+A5]=560-hp*80}});
    if(s[o+A5]>0&&--s[o+A5]===0)s[o+A1]=0;if(s[o+A1]===(1<<b.hb.length)-1){set(s,o,1);s[o+A5]=0;cue(s)}}
  else if(m===1){s[o+A2]*=.95;s[o+A3]+=.02;s[o+OP]=q>26?1:0;if(q>230-hp*20){s[o+OP]=0;s[o+A1]=0;set(s,o,0)}}
  else if(q>50){s[o+A1]=0;set(s,o,0)}
  const th=s[o+A2]*Math.sin(s[o+A3]);s[o+BX]=b.px+Math.sin(th)*b.L;s[o+BY]=b.py+Math.cos(th)*b.L},
 body(r,s,o,f){f(s[o+BX],s[o+BY],14)},heart(r,s,o){return[s[o+BX],s[o+BY],20]},
 shots(r,s,o,t){const q=t-s[o+A4],b=r.boss;if(s[o+A4]>0&&q>=0&&q<150)for(const d of[-1,1]){const x=b.px+d*(14+q*1.75);if(x>b.x0+4&&x<b.x1-4)shot(x,b.y-5,4,5,2,d)}}},
/* 3. The gorge vulture: it marks its line, comes down it, and its beak sticks in the rock at the far side. */
vulture:{hp:3,init(r,s,o){s[o+BX]=(r.boss.x0+r.boss.x1)/2;s[o+BY]=46},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],m=s[o+M],q=s[o+MT];const go=(x,y,v)=>{const dx=x-s[o+BX],dy=y-s[o+BY],l=Math.hypot(dx,dy);if(l<v){s[o+BX]=x;s[o+BY]=y}else{s[o+BX]+=dx/l*v;s[o+BY]+=dy/l*v}};
  if(m===0){go(cl(cx(s),b.x0+40,b.x1-40),34+Math.sin(t*.05)*6,1.5);if(q===1){s[o+A4]=hp>0?t:0;s[o+N]++}if(q>130-hp*12){set(s,o,1);s[o+D]=cx(s)>(b.x0+b.x1)/2?1:-1;s[o+A2]=cl(cy(s),b.ya,b.yb);cue(s)}}
  else if(m===1){go(s[o+D]>0?b.x0+14:b.x1-14,s[o+A2],6.4);if(q>62-hp*5)set(s,o,2)}
  else if(m===2){s[o+BX]+=s[o+D]*(3.1+hp*.35);s[o+BY]=s[o+A2]+(hp>1?Math.sin(q*.09)*9:0);if(s[o+BX]<b.x0+13||s[o+BX]>b.x1-13){s[o+BX]=cl(s[o+BX],b.x0+13,b.x1-13);set(s,o,3);boom(s)}}
  else if(m===3){s[o+OP]=q>8?1:0;if(q>150-hp*10){s[o+OP]=0;set(s,o,0)}}
  else if(q>40)set(s,o,0)},
 body(r,s,o,f){f(s[o+BX],s[o+BY],9)},heart(r,s,o){return[s[o+BX]-s[o+D]*5,s[o+BY],17]},
 shots(r,s,o,t){const q=t-s[o+A4],b=r.boss;if(s[o+A4]>0&&q<260)for(let i=0;i<2+s[o+HP];i++){const u=q-20-i*24;if(u<0)continue;const y=10+u*.95;if(y<b.y)shot(b.x0+30+rnd(s[o+N]*5+i,i)*(b.x1-b.x0-60)+Math.sin(u*.07+i)*12,y,4,3,3,u)}}},
/* 4. The ice worm: a rumble under the feet, a crack, and it comes up. */
worm:{hp:4,init(r,s,o){s[o+BX]=r.boss.x1-60;s[o+BY]=r.boss.y+20},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],m=s[o+M],q=s[o+MT];
  if(m===0){if(q>60){set(s,o,1);s[o+A1]=0}}
  else if(m===1){const d=cl(cx(s),b.x0+22,b.x1-22)-s[o+BX];s[o+BX]+=cl(d,-2.1-hp*.3,2.1+hp*.3);s[o+A2]=0;if(q>(s[o+A1]>0?52:92)-hp*6){set(s,o,2);cue(s)}}
  else if(m===2){if(q>34-hp*2){set(s,o,3);s[o+A4]=t;s[o+N]++;boom(s)}}
  else if(m===3){s[o+A2]=Math.min(46,q*5.2);if(q>26){if(s[o+A1]>0){s[o+A1]--;set(s,o,5)}else set(s,o,4)}}
  else if(m===4){s[o+OP]=1;s[o+A2]=46+Math.sin(q*.06)*2;if(q>150-hp*10){s[o+OP]=0;set(s,o,5)}}
  else if(m===5){s[o+A2]=Math.max(0,s[o+A2]-3.4);if(q>24){if(s[o+A1]<=0&&!s[o+A5])s[o+A1]=hp;s[o+A5]=s[o+A1]>0?1:0;set(s,o,1)}}
  else{s[o+A2]=Math.max(0,s[o+A2]-3.4);if(q>50){s[o+A1]=s[o+HP];s[o+A5]=1;set(s,o,1)}}
  s[o+BY]=b.y-s[o+A2]},
 body(r,s,o,f){const h=s[o+A2];if(h>5&&s[o+M]===3)for(let y=h-6;y>0;y-=10)f(s[o+BX],r.boss.y-y,9)},heart(r,s,o){return[s[o+BX],s[o+BY]+7,15]},
 shots(r,s,o,t){rain(s,t,s[o+A4],2+s[o+HP],s[o+N],r.boss.x0,r.boss.x1,r.boss.y,2.3,12,4)}},
/* 5. The ember toad: it spits, it leaps, and then it has to breathe in. */
toad:{hp:4,init(r,s,o){const b=r.boss;s[o+A1]=2;s[o+BX]=b.seat[2];s[o+BY]=b.y-15},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],m=s[o+M],q=s[o+MT],fy=b.y-15;
  if(m===0){if(q>60)set(s,o,1)}
  else if(m===1){s[o+D]=cx(s)<s[o+BX]?-1:1;if(q===1)cue(s);if(q===22){s[o+A4]=t;s[o+A2]=s[o+BX];s[o+N]++}if(q>130)set(s,o,2)}
  else if(m===2){s[o+D]=cx(s)<s[o+BX]?-1:1;s[o+OP]=q>10?1:0;if(q===2)s[EV]|=V.inh;if(q>150-hp*12){s[o+OP]=0;set(s,o,3)}}
  else if(m===3){if(q===1){let k=(s[o+A1]+1+Math.floor(rnd(s[o+N],9)*2))%3;s[o+A3]=s[o+BX];s[o+A1]=k;cue(s)}const u=(q-20)/46;if(u>0){const e=Math.min(1,u);s[o+BX]=s[o+A3]+(b.seat[s[o+A1]]-s[o+A3])*e;s[o+BY]=fy-Math.sin(e*Math.PI)*72;if(u>=1){s[o+BY]=fy;s[o+A5]=t;boom(s);set(s,o,5)}}}
  else if(m===5){if(q>34-hp*6){if(hp>1&&s[o+N]%2){s[o+N]++;set(s,o,3)}else set(s,o,1)}}
  else if(q>46)set(s,o,3)},
 wind(r,s,o){return s[o+M]===2&&s[o+OP]?Math.sign(s[o+BX]-cx(s))*(30+s[o+HP]*6):0},
 body(r,s,o,f){f(s[o+BX],s[o+BY],13)},heart(r,s,o){return[s[o+BX],s[o+BY]-2,19]},
 shots(r,s,o,t){const b=r.boss,n=3+s[o+HP];if(s[o+A4]>0)for(let i=0;i<n;i++){const u=(t-s[o+A4]-i*17)/60;if(u<0||u>2.6)continue;const d=i&1?-1:1,vx=d*(34+rnd(s[o+N]*3+i,4)*66),vy=-(190+rnd(s[o+N]+i*5,7)*50),x=s[o+A2]+vx*u,y=b.y-30+vy*u+190*u*u;if(y<b.y-2&&x>b.x0&&x<b.x1)shot(x,y,3.6,3.6,5,u)}
  const q=t-s[o+A5];if(s[o+A5]>0&&q<62)for(const d of[-1,1]){const x=b.seat[s[o+A1]]+d*(18+q*1.6);if(x>b.x0+3&&x<b.x1-3)shot(x,b.y-4,4,4,6,d)}}},
/* 6. The helmsman of a ship that never sailed: here, there, and solid only after the throw. */
helmsman:{hp:5,init(r,s,o){const p=r.boss.spot[2];s[o+BX]=p[0];s[o+BY]=p[1]},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],m=s[o+M],q=s[o+MT];
  if(m===0){if(q>50)set(s,o,1)}
  else if(m===1){if(q>36)set(s,o,2)}
  else if(m===2){if(q===1)cue(s);if(q===24-hp*3){s[o+A4]=t;s[o+A1]=s[o+BX];s[o+A2]=s[o+BY];s[o+A3]=Math.atan2(cy(s)-s[o+BY],cx(s)-s[o+BX]);s[o+N]++;boom(s)}if(q>58)set(s,o,3)}
  else if(m===3){s[o+OP]=1;if(q>130-hp*12){s[o+OP]=0;set(s,o,4)}}
  else if(m===4||m===6){if(q>28){let k=Math.floor(rnd(s[o+N],hp+5)*b.spot.length);for(let i=0;i<b.spot.length;i++){const p=b.spot[(k+i)%b.spot.length];if(Math.abs(p[0]-s[o+BX])>20&&Math.hypot(p[0]-cx(s),p[1]-cy(s))>56){s[o+BX]=p[0];s[o+BY]=p[1];break}}set(s,o,1)}}
  else if(q>30)set(s,o,4);s[o+D]=cx(s)<s[o+BX]?-1:1},
 body(r,s,o,f){if(s[o+M]===2)f(s[o+BX],s[o+BY],10)},heart(r,s,o){return[s[o+BX],s[o+BY],17]},
 shots(r,s,o,t){const q=t-s[o+A4],n=2+(s[o+HP]>>1)+(s[o+HP]>0?1:0);if(s[o+A4]>0&&q<230)for(let i=0;i<n;i++){const a=s[o+A3]+(i-(n-1)/2)*.42,x=s[o+A1]+Math.cos(a)*q*1.5,y=s[o+A2]+Math.sin(a)*q*1.5;if(x>-20&&x<r.w*8+20&&y<r.h*8+20&&y>-20)shot(x,y,5,5,7,q)}}},
/* 7. Ayaz, who holds every breath she ever held. He is not struck: the breaths he keeps are let go, one after another. */
ayaz:{hp:5,init(r,s,o){s[o+BX]=(r.boss.x0+r.boss.x1)/2;s[o+BY]=40},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],m=s[o+M],q=s[o+MT],mid=(b.x0+b.x1)/2;const tx=m===2?(s[o+D]>0?b.x0+26:b.x1-26):mid+Math.sin(t*.013)*64;s[o+BX]+=cl(tx-s[o+BX],-2.6,2.6);s[o+BY]+=cl((m===2?62:34+Math.sin(t*.027)*8)-s[o+BY],-1.4,1.4);
  if(m===0){if(q>60)set(s,o,1)}
  else if(m===1){if(q===1){s[o+A4]=t;s[o+N]++;cue(s)}if(q>150)set(s,o,2)}
  else if(m===2){if(q===1){s[o+D]=cx(s)<mid?1:-1;if(s[o+N]%2)s[o+D]*=-1;cue(s)}if(q===40)s[o+A5]=t;if(q>200)set(s,o,3)}
  else if(m===3){if(q===1){let k=Math.floor(rnd(s[o+N]*3,hp+1)*b.spot.length);for(let i=0;i<b.spot.length;i++){const p=b.spot[(k+i)%b.spot.length];if(Math.hypot(p[0]-cx(s),p[1]-cy(s))>70){s[o+A1]=p[0];s[o+A2]=p[1];break}}}s[o+OP]=q>20?1:0;if(q>330-hp*20){s[o+OP]=0;set(s,o,1)}}
  else if(q>60)set(s,o,1)},
 wind(r,s,o){const q=s[o+MT];return s[o+M]===2&&q>40&&q<190?s[o+D]*(34+s[o+HP]*7):0},any:1,
 body(){},heart(r,s,o){return[s[o+A1],s[o+A2]+Math.sin(s[TT]*.06)*3,13]},
 shots(r,s,o,t){const b=r.boss;rain(s,t,s[o+A4],4+s[o+HP],s[o+N],b.x0,b.x1,b.y,2.1,15,4);const q=t-s[o+A5];if(s[o+A5]>0&&q<190)for(let i=0;i<2+(s[o+HP]>1?1:0);i++){const u=q-i*44;if(u<0)continue;const d=s[o+D],x=d>0?b.x0-10+u*2.2:b.x1+10-u*2.2;if(x>b.x0-12&&x<b.x1+12)shot(x,b.y-[14,44,74][(i+s[o+N])%3],5,3,8,d)}}},
/* 8. The last cold: everything that was left behind, in one long body. */
cold:{hp:6,n:9,init(r,s,o){s[o+A3]=0;const p=K.cold.path(r,0);s[o+BX]=p[0];s[o+BY]=p[1]},
 path(r,a){const b=r.boss,mx=(b.x0+b.x1)/2,rx=(b.x1-b.x0)/2-22;return[mx+Math.sin(a)*rx,58+Math.sin(a*2)*34]},
 seg(r,s,o,i){const p=K.cold.path(r,s[o+A3]-i*.135),u=ease(s[o+BVX]),b=r.boss,d=s[o+D]||1;return[p[0]+(s[o+A1]-d*i*5.5-p[0])*u,p[1]+(s[o+A2]-i*i*.9-i*3-p[1])*u]},
 step(r,s,o,t){const b=r.boss,hp=s[o+HP],m=s[o+M],q=s[o+MT],mid=(b.x0+b.x1)/2;
  if(m===0){s[o+A3]+=.012;if(q>60)set(s,o,1)}
  else if(m===1){s[o+A3]+=.0165+hp*.0022;if(q===40){s[o+A4]=t;s[o+N]++}if(q>230-hp*16){set(s,o,2);s[o+D]=cx(s)>mid?-1:1;s[o+A1]=mid+s[o+D]*62;s[o+A2]=b.y-44;cue(s)}}
  else if(m===2){s[o+BVX]=Math.min(1,q/46);if(q>50){set(s,o,3);boom(s)}}
  else if(m===3){s[o+OP]=1;if(q>140-hp*10){s[o+OP]=0;set(s,o,4)}}
  else if(m===4){s[o+BVX]=Math.max(0,1-q/40);if(q>42)set(s,o,1)}
  else{s[o+BVX]=Math.max(0,1-q/30);if(q>60)set(s,o,1)}
  const p=K.cold.seg(r,s,o,0);s[o+BX]=p[0];s[o+BY]=p[1]},
 body(r,s,o,f){for(let i=0;i<9;i++){const p=K.cold.seg(r,s,o,i);f(p[0],p[1],i?8-i*.45:9)}},heart(r,s,o){return[s[o+BX],s[o+BY],18]},
 shots(r,s,o,t){const b=r.boss;rain(s,t,s[o+A4],4+s[o+HP],s[o+N],b.x0,b.x1,b.y,2.2,13,4)}}};
const box=(s,x,y,w,h)=>Math.abs(x-cx(s))<w+3&&Math.abs(y-cy(s))<h+4.5;
const circ=(s,x,y,R)=>{const dx=Math.max(0,Math.abs(x-cx(s))-3),dy=Math.max(0,Math.abs(y-cy(s))-4.5);return dx*dx+dy*dy<R*R};
BH.kinds=K;BH.slots=16;
BH.init=(r,s)=>{const k=K[r.boss.k],o=r.bs;if(r.bossHits>=k.hp){s[o+HP]=k.hp;s[o+M]=99;s[o+MT]=999}else{k.init(r,s,o);s[o+HP]=r.bossHits||0}};
BH.down=(r,s)=>s[r.bs+HP]>=K[r.boss.k].hp;
BH.step=(r,s,t)=>{const o=r.bs,k=K[r.boss.k];s[o+MT]++;if(s[o+M]===99)return;if(s[o+INV]>0)s[o+INV]--;k.step(r,s,o,t)};
BH.wind=(r,s)=>{const k=K[r.boss.k];return s[r.bs+M]!==99&&k.wind?k.wind(r,s,r.bs):0};
BH.shots=(r,s)=>{S.length=0;const o=r.bs;if(s[o+M]!==99)K[r.boss.k].shots(r,s,o,s[TT]);return S};
/** What she meets: what flies, the body, and the heart when it is open. */
BH.touch=(r,s,maxD,god)=>{const o=r.bs,k=K[r.boss.k];if(s[o+M]===99)return;
 if(s[o+OP]&&s[o+INV]<=0){const h=k.heart(r,s,o);if(circ(s,h[0],h[1],h[2])&&(k.any||s[DTM]>0||s[VY]>24&&s[Y]+HH<h[1]+6)){const d=cx(s)<h[0]?-1:1;s[o+HP]++;s[o+INV]=70;s[o+OP]=0;s[DTM]=0;s[DWU]=0;s[LAU]=0;s[ROPE]=0;s[CLB]=0;s[GR]=0;s[VX]=k.any?s[VX]*.5:d*130;s[VY]=s[JVS]=-186;s[JVT]=7;s[WJT]=0;s[DASH]=Math.max(s[DASH],maxD);s[STAM]=P.C.st;s[EV]|=V.hit;if(s[o+HP]>=k.hp){set(s,o,99);s[EV]|=V.down}else set(s,o,r.boss.k==='worm'?6:r.boss.k==='helmsman'?6:r.boss.k==='bell'?2:r.boss.k==='toad'||r.boss.k==='cold'?7:4);return}}
 if(god||s[o+INV]>0&&s[o+INV]>20)return;
 for(const q of BH.shots(r,s))if(q[4]<90&&box(s,q[0],q[1],q[2],q[3])){s[DEAD]=1;s[EV]|=V.die;return}
 if(!s[o+OP]&&s[o+M]!==0)k.body(r,s,o,(x,y,R)=>{if(!s[DEAD]&&circ(s,x,y,R)){s[DEAD]=1;s[EV]|=V.die}})};
return K};
const BOSSK=BOSSF(typeof PHY!=='undefined'?PHY:require('./phys.js'));
if(typeof module!=='undefined')module.exports=BOSSK;
