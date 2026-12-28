/* plays whole nights without a page: walks to the way out, fights what it meets, opens what it can. node bot.js [nights] [skill 0..1] */
const load=require('./node.js');const ctx=load(['base.js','data.js','level.js','fight.js','foes.js','story.js','game.js']);const X=ctx.X;
const props={a:['f',44,48],b:['f',30,60],c:['w',44,44],e:['h',20,64]};
ctx.PROPS=props;ctx.ARG=process.argv.slice(2);
X(`(()=>{for(const id of[...Object.keys(PLACE),'kulis'])SETS_LITE[id]={out:['mahalle','bostan','deniz'].includes(id),props:PROPS,gate:{sandik:'fitil',mahalle:'topuk',hamam:'topuk',carsi:'incelme',bostan:'incelme',deniz:'fitil',saray:'fitil'}[id]||null}})()`);
X(`globalThis.A={play(){},music(){},init(){}};globalThis.LOG={};
globalThis.score=it=>{const w=WEAPON[it.id],s=SKILL[it.id];const c=(w||s).c;let v=RANK[it.r].m*(1+.2*(it.l-1))*(1+.13*(it.fx.includes('bilgin')?dye('al')+dye('civit')+dye('zer'):dye(c)));if(w){const cyc=w.set.reduce((a,b)=>a+b[1]+b[2]+b[3],0),p=w.set.reduce((a,b)=>a+(w.far?(b[4]||1):b[8]),0);v*=w.d*p/cyc*(w.guard?.3:1)}else v*=(s.d+14)/s.cd*4;return v};
globalThis.UI={enter(){},note(){},talk(l,cb){cb&&cb()},shout(){},joint(){},curtain(cb){NEXT=cb},scene(){},travel(){},npc(who){},credits(){},sentence(cb){cb()},
 finish(r,win,by){OVER={win,step:r.step,time:r.time,by,place:r.place,kills:r.kills}},
 dyes(cb){const c=WEAPON[RUN.w[0].id].c;cb(Math.random()<.65?c:'zer')},
 item(it,price,cb){if(price&&RUN.coin<price)return cb(false);const w=WEAPON[it.id];if(w){if(w.guard){return cb(false)}const i=w.far?1:0;if(!RUN.w[i]||score(it)>score(RUN.w[i])*1.05){if(price)RUN.coin-=price;RUN.w[i]=it;return cb(true)}}else{let i=RUN.s[1]?(score(RUN.s[0])<score(RUN.s[1])?0:1):1;if(!RUN.s[i]||score(it)>score(RUN.s[i])*1.05){if(price)RUN.coin-=price;RUN.s[i]=it;return cb(true)}}if(!price)RUN.coin+=8;cb(!price)}};
globalThis.NEXT=null;globalThis.OVER=null;`);
X(`
/* road over the grid with the same leaps the builder counts on */
globalThis.route=(tx,ty)=>{const{w,h}=L,dir=new Int32Array(w*h).fill(-1),cost=new Float32Array(w*h).fill(1e9);const st=(x,y)=>{const v=L.at(x,y+1);return hard(v)||v===PLAT||L.at(x,y)===ROPE};const air=(x,y)=>{const v=L.at(x,y);return !hard(v)&&v!==SPIKE_};
 /* backwards from the goal over standing places: edges are leaps */
 const q=[[tx,ty]];cost[ty*w+tx]=0;for(let qi=0;qi<q.length;qi++){const[x,y]=q[qi],c=cost[y*w+x];
  for(let dy=-14;dy<=5;dy++)for(let dx=-6;dx<=6;dx++){const x0=x+dx,y0=y+dy;if(!dx&&!dy||x0<1||y0<1||x0>=w-1||y0>=h-1)continue;const i=y0*w+x0;const e=c+1+Math.abs(dx)*.5+Math.abs(dy)*.6+(dy>0?1:0);if(cost[i]<=e||!air(x0,y0)||!st(x0,y0)||!air(x0,y0-1))continue;
   const rise=y0-y;if(rise>5)continue;let ok=true;if(rise>=0){/* up then over */for(let k=y0;k>=y-1&&ok;k--)if(!air(x0,k))ok=false;for(let k=Math.min(x,x0);k<=Math.max(x,x0)&&ok;k++)if(!air(k,y)||!air(k,y-1))ok=false}else{/* over then down */for(let k=Math.min(x,x0);k<=Math.max(x,x0)&&ok;k++)if(!air(k,y0)||!air(k,y0-1))ok=false;for(let k=y0;k<=y&&ok;k++)if(!air(x,k)&&!(L.at(x,k)===PLAT))ok=false;if(-rise>5&&L.at(x,y)!==ROPE&&0)ok=false}
   if(!ok)continue;cost[i]=e;dir[i]=y*w+x;q.push([x0,y0])}}return{dir,cost}};
globalThis.standCell=o=>{let x=Math.floor(o.x/T),y=Math.floor((o.y-6)/T);for(let k=0;k<10&&!(hard(L.at(x,y+1))||L.at(x,y+1)===PLAT||L.at(x,y)===ROPE);k++)y++;return[x,y]};
globalThis.think=(B,dt)=>{const h=V.h;IN.x=IN.y=0;IN.hold={jump:B.jh>0};B.jh-=dt;B.rt-=dt;
 /* fight */
 let f=null,bd=330;for(const q of V.foes){if(q.dead)continue;const d=Math.abs(q.x-h.x)+Math.abs(q.y-h.y)*2;if(d<bd&&sight(h.x,h.y-26,q.x,q.y-q.h/2)){bd=d;f=q}}
 const thr=V.foes.some(q=>!q.dead&&(q.st==='wind'&&q.k>.62||q.st==='hit')&&Math.abs(q.x-h.x)<150&&Math.abs(q.y-h.y)<90)||V.shots.some(s=>s.own==='f'&&Math.hypot(s.x+s.vx*.18-h.x,s.y+s.vy*.18-(h.y-24))<44)||V.zones.some(z=>z.own==='f'&&Math.abs(z.x-h.x)<60&&Math.abs(z.y-h.y)<50)||V.sweep&&Math.abs(V.sweep.x-h.x)<70;
 B.dg-=dt;if(thr&&B.dg<=0&&h.dodgeCd<=0){B.dg=.5;if(Math.random()<B.skill){IN.x=f?(Math.random()<.6?sgn(f.x-h.x):-sgn(f.x-h.x)):h.face;IN.press('dodge');return}}
 if(RUN.hp<maxHp()*.42&&RUN.flask>0&&(!f||bd>150)){IN.press('sip');return}
 if(h.lamp>=100&&f&&bd<220)IN.press('lamp');
 if(f&&h.st!=='climb'){for(let i=0;i<2;i++)if(RUN.s[i]&&h.cds[i]<=0&&bd<200&&Math.random()<.1)IN.press(i?'s2':'s1');const dx=f.x-h.x;const w0=WEAPON[RUN.w[0].id],reach=w0.far?200:w0.set[0][4]+w0.set[0][6]*.8;B.stall=f.hp<f.lastHp?0:(B.stall||0)+dt;f.lastHp=f.hp;if(B.stall<7){
   if(Math.abs(dx)<reach+f.w/2&&Math.abs(f.y-h.y)<70){IN.hold.a=1;IN.x=Math.abs(dx)>8?sgn(dx)*.3:0;if(h.st==='free')h.face=sgn(dx)||h.face;return}
   if(RUN.w[1]&&!WEAPON[RUN.w[1].id].guard&&Math.abs(dx)<330&&(f.fly||Math.abs(f.y-h.y)<90)){if(h.st==='free')h.face=sgn(dx)||h.face;IN.hold.b=1;if(!f.fly&&!f.boss&&Math.abs(f.y-h.y)<60&&Math.random()<.5)IN.x=sgn(dx);if(f.boss)IN.x=Math.abs(dx)>90?sgn(dx):0;return}
   if(f.boss){IN.x=sgn(dx);if(f.y<h.y-90&&h.ground&&Math.random()<.05){IN.press('jump');B.jh=.3}return}}}else B.stall=0;
 /* walk */
 let g=null;const lk=o=>L.rooms.find(r=>r.lock&&o.x/T>=r.X&&o.x/T<r.X+r.w&&o.y/T>r.Y&&o.y/T<=r.Y+r.h);
 if(!B.goal||B.goal.used||!L.objs.includes(B.goal)||B.gt>40){B.gt=0;const l=L.objs.filter(o=>!o.used&&!o.skip&&['kup','chest','item','word','shop'].includes(o.k)&&!lk(o)&&!(o.k==='shop'&&(RUN.coin<o.price||o.free)));if(B.goal&&!B.goal.used&&B.goal.k!=='exit'&&B.goal.k!=='door')B.goal.skip=1;let r=null;if(l.length&&B.explore){const[cx,cy]=standCell(h);l.sort((a,b)=>Math.hypot(a.x-h.x,a.y-h.y)-Math.hypot(b.x-h.x,b.y-h.y));B.goal=l.find(o=>!o.skip)||null}else B.goal=null;if(!B.goal)B.goal=L.objs.find(o=>o.k==='exit')||L.objs.filter(o=>o.k==='door')[Math.random()*L.objs.filter(o=>o.k==='door').length|0];if(!B.goal)return;B.way=route(...standCell(B.goal))}
 B.gt=(B.gt||0)+dt;const o=B.goal;if(Math.abs(o.x-h.x)<20&&Math.abs(o.y-h.y)<34){GAME.near=o;const k=o.k;GAME.use();if(!o.used&&L.objs.includes(o)&&k!=='exit'&&k!=='door')o.skip=1;B.goal=null;return}
 const[cx,cy]=standCell(h);const w=L.w;let c=B.way.dir[cy*w+cx];if(h.ground||h.st==='climb'){if(c>=0){B.nx=c%w;B.ny=Math.floor(c/w);B.lx=cx;B.ly=cy}else if(B.way.cost[cy*w+cx]>1e8){B.nx=cx+(Math.random()<.5?-1:1);B.ny=cy;if(Math.random()<.05)IN.press('jump')}}
 if(B.nx==null)return;const px=(B.nx+.5)*T,py=(B.ny+1)*T,dx=px-h.x,up=h.y-py;if(h.st==='climb'){const v=L.at(B.nx,B.ny);if(up>6)IN.y=-1;else if(up<-6)IN.y=1;if(Math.abs(dx)>18&&Math.abs(up)<T*2){IN.x=sgn(dx);IN.y=0;if(Math.random()<.2)IN.press('jump')}return}
 if(L.at(B.nx,B.ny)===ROPE&&Math.abs(dx)<14&&Math.abs(up)>10){IN.y=up>0?-1:1;if(up>0&&h.ground&&cell(h.x,h.y-20)!==ROPE){IN.press('jump');B.jh=.3}return}
 IN.x=Math.abs(dx)>7?sgn(dx):0;if(up<-20&&h.on===PLAT&&h.ground&&Math.abs(dx)<14){IN.y=1;IN.press('jump')}
 const gap=h.ground&&IN.x&&!ahead(h,IN.x)&&up>-T;const sp=cell(h.x+IN.x*30,h.y-8)===SPIKE_;if((up>12||gap||sp)&&h.ground){IN.press('jump');B.jh=up>60?.4:.2}else if(!h.ground&&h.vy>-60&&(up>6||cell(h.x,h.y+20)===SPIKE_||cell(h.x+IN.x*16,h.y+40)===SPIKE_)&&h.jumps<1){IN.press('jump');B.jh=.4}
 B.st=Math.abs(h.x-(B.px||0))+Math.abs(h.y-(B.py||0))<3?(B.st||0)+dt:0;B.px=h.x;B.py=h.y;if(B.st>1.6){IN.press('jump');B.jh=.35;IN.x=Math.random()<.5?-1:1;if(B.st>2.4){B.st=0;IN.press('dodge')}}};
globalThis.playNight=(skill,opt={})=>{OVER=null;NEXT=null;GAME.night();const B={skill,jh:0,rt:0,dg:0,explore:1};const log=[];let t=0,last='',lt=0,ph0=0;const dt=1/60;while(!OVER&&t<opt.max){t+=dt;if(NEXT){const n=NEXT;NEXT=null;log.push([GAME.mode==='kulis'?'':RUN.place,Math.round(t-lt),Math.round(RUN.hp)+'/'+maxHp(),RUN.kills]);lt=t;n();B.goal=null;B.nx=null;B.explore=1;if(GAME.mode==='kulis'&&RUN.offer){RUN.nak.push(RUN.offer[0]);RUN.offer=null}if(GAME.mode==='kulis'){for(const it of[...RUN.w,...RUN.s])if(it&&RUN.coin>forgeCost(it)&&it.r<3){RUN.coin-=forgeCost(it);it.r++;}for(const k in STITCH){const n=S.stitch[k]||0;if(STITCH[k].cost[n]&&S.thread>=STITCH[k].cost[n]){S.thread-=STITCH[k].cost[n];S.stitch[k]=n+1}}for(const k in S.pattern)if(S.pattern[k]===0&&S.thread>=PATTERN[k]){S.thread-=PATTERN[k];S.pattern[k]=1}}}
  GAME.look();think(B,dt);beat(dt)}if(!OVER){log.push(['STUCK '+RUN.place+' goal '+(B.goal&&B.goal.k)+' at '+Math.round(V.h.x/T)+','+Math.round(V.h.y/T)+' next '+B.nx+','+B.ny+' st '+V.h.st,Math.round(t-lt),RUN.hp,RUN.kills])}return{over:OVER,t:Math.round(t),log}};
`);
if(require.main===module){const n=+process.argv[2]||3,sk=+(process.argv[3]||.75);X('loadSave')();const fa=X('playNight');let tot=0,win=0;for(let i=0;i<n;i++){const r=fa(sk,{max:3600});tot+=r.t;if(r.over&&r.over.win)win++;console.log(i+1,r.over?(r.over.win?'WIN':'fell step '+r.over.step+' '+r.over.place+' by '+r.over.by):'--',r.t+'s',JSON.stringify(r.log.filter(l=>l[0])))}console.log('total',(tot/60).toFixed(0),'min, wins',win,JSON.stringify(X('S').stitch),'words',X('words()'),Object.keys(X('S').joints))}
