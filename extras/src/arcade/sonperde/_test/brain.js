/* the test player: finds a road, fights, opens things. Runs in node and in the page */
globalThis.score=it=>{const w=WEAPON[it.id],s=SKILL[it.id];const c=(w||s).c;let v=RANK[it.r].m*(1+.2*(it.l-1))*(1+.13*(it.fx.includes('bilgin')?dye('al')+dye('civit')+dye('zer'):dye(c)));if(w){const cyc=w.set.reduce((a,b)=>a+b[1]+b[2]+b[3],0),p=w.set.reduce((a,b)=>a+(w.far?(b[4]||1):b[8]),0);v*=w.d*p/cyc*(w.guard?.3:1)}else v*=(s.d+14)/s.cd*4;return v};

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
 let f=null,bd=330;for(const q of V.foes){if(q.dead||q.stall>5)continue;const d=Math.abs(q.x-h.x)+Math.abs(q.y-h.y)*2;if(d<bd&&sight(h.x,h.y-26,q.x,q.y-q.h/2)){bd=d;f=q}}
 const thr=V.foes.some(q=>!q.dead&&(q.st==='wind'&&q.k>.62||q.st==='hit')&&Math.abs(q.x-h.x)<150&&Math.abs(q.y-h.y)<90)||V.shots.some(s=>s.own==='f'&&Math.hypot(s.x+s.vx*.18-h.x,s.y+s.vy*.18-(h.y-24))<44)||V.zones.some(z=>z.own==='f'&&Math.abs(z.x-h.x)<60&&Math.abs(z.y-h.y)<50)||V.sweep&&Math.abs(V.sweep.x-h.x)<70;
 B.dg-=dt;if(thr&&B.dg<=0&&h.dodgeCd<=0){B.dg=.5;if(Math.random()<B.skill){IN.x=f?(Math.random()<.6?sgn(f.x-h.x):-sgn(f.x-h.x)):h.face;IN.press('dodge');return}}
 if(RUN.hp<maxHp()*.42&&RUN.flask>0&&(!f||bd>150)){IN.press('sip');return}
 if(h.lamp>=100&&f&&bd<220)IN.press('lamp');
 if(f&&h.st!=='climb'){for(let i=0;i<2;i++)if(RUN.s[i]&&h.cds[i]<=0&&bd<200&&Math.random()<.1)IN.press(i?'s2':'s1');const dx=f.x-h.x;const w0=WEAPON[RUN.w[0].id],reach=w0.far?200:w0.set[0][4]+w0.set[0][6]*.8;f.stall=f.hp<f.lastHp||f.boss?0:(f.stall||0)+dt;f.lastHp=f.hp;{
   if(Math.abs(dx)<reach+f.w/2&&Math.abs(f.y-h.y)<70){IN.hold.a=1;IN.x=Math.abs(dx)>8?sgn(dx)*.3:0;if(h.st==='free')h.face=sgn(dx)||h.face;return}
   if(RUN.w[1]&&!WEAPON[RUN.w[1].id].guard&&Math.abs(dx)<330&&(f.fly||Math.abs(f.y-h.y)<90)){if(h.st==='free')h.face=sgn(dx)||h.face;IN.hold.b=1;if(!f.fly&&!f.boss&&Math.abs(f.y-h.y)<60&&Math.random()<.5)IN.x=sgn(dx);if(f.boss)IN.x=Math.abs(dx)>90?sgn(dx):0;return}
   if(f.boss){IN.x=sgn(dx);if(f.y<h.y-90&&h.ground&&Math.random()<.05){IN.press('jump');B.jh=.3}return}}}
 /* walk */
 let g=null;const lk=o=>L.rooms.find(r=>r.lock&&o.x/T>=r.X&&o.x/T<r.X+r.w&&o.y/T>r.Y&&o.y/T<=r.Y+r.h);
 if(!B.goal||B.goal.used||!L.objs.includes(B.goal)||B.gt>40){B.gt=0;const l=L.objs.filter(o=>!o.used&&!o.skip&&['kup','chest','item','word','shop'].includes(o.k)&&!lk(o)&&!(o.k==='shop'&&(RUN.coin<o.price||o.free)));if(B.goal&&!B.goal.used&&B.goal.k!=='exit'&&B.goal.k!=='door')B.goal.skip=1;let r=null;if(l.length&&B.explore){const[cx,cy]=standCell(h);l.sort((a,b)=>Math.hypot(a.x-h.x,a.y-h.y)-Math.hypot(b.x-h.x,b.y-h.y));B.goal=l.find(o=>!o.skip)||null}else B.goal=null;if(!B.goal)B.goal=L.objs.find(o=>o.k==='exit')||L.objs.filter(o=>o.k==='door')[Math.random()*L.objs.filter(o=>o.k==='door').length|0];if(!B.goal)return;B.way=route(...standCell(B.goal))}
 B.gt=(B.gt||0)+dt;const o=B.goal;if(Math.abs(o.x-h.x)<20&&Math.abs(o.y-h.y)<34){GAME.near=o;const k=o.k;GAME.use();if(!o.used&&L.objs.includes(o)&&k!=='exit'&&k!=='door')o.skip=1;B.goal=null;return}
 const[cx,cy]=standCell(h);const w=L.w;let c=B.way.dir[cy*w+cx];if((h.ground||h.st==='climb')&&cy===Math.floor((h.y-6)/T)){if(c>=0){B.nx=c%w;B.ny=Math.floor(c/w);B.lx=cx;B.ly=cy}else if(B.way.cost[cy*w+cx]>1e8){B.nx=cx+(Math.random()<.5?-1:1);B.ny=cy;if(Math.random()<.05)IN.press('jump')}}
 if(B.nx==null)return;const px=(B.nx+.5)*T,py=(B.ny+1)*T,dx=px-h.x,up=h.y-py;if(h.st==='climb'){const above=cell(h.x,h.y-40)===ROPE||cell(h.x,h.y-22)===ROPE;if(up>6&&above)IN.y=-1;else if(up<-6&&(cell(h.x,h.y+8)===ROPE||cell(h.x,h.y+36)===ROPE||cell(h.x,h.y+8)===PLAT))IN.y=1;else if(Math.abs(dx)>10||up>6){IN.x=Math.abs(dx)>10?sgn(dx):0;IN.y=0;IN.press('jump');B.jh=.4}return}
 if(L.at(B.nx,B.ny)===ROPE&&Math.abs(dx)<14&&Math.abs(up)>10){IN.y=up>0?-1:1;if(up>0&&h.ground&&cell(h.x,h.y-20)!==ROPE){IN.press('jump');B.jh=.3}return}
 IN.x=Math.abs(dx)>7?sgn(dx):0;if(up<-20&&h.on===PLAT&&h.ground&&Math.abs(dx)<14){IN.y=1;IN.press('jump')}
 const gap=h.ground&&IN.x&&!ahead(h,IN.x)&&up>-T;const sp=cell(h.x+IN.x*30,h.y-8)===SPIKE_;if((up>12||gap||sp)&&h.ground){IN.press('jump');B.jh=up>60?.4:.2}else if(!h.ground&&h.vy>-60&&(up>6||cell(h.x,h.y+20)===SPIKE_||cell(h.x+IN.x*16,h.y+40)===SPIKE_)&&h.jumps<1){IN.press('jump');B.jh=.4}
 B.st=Math.abs(h.x-(B.px||0))+Math.abs(h.y-(B.py||0))<3?(B.st||0)+dt:0;B.px=h.x;B.py=h.y;if(B.st>1.6){IN.press('jump');B.jh=.35;IN.x=Math.random()<.5?-1:1;if(B.st>2.4){B.st=0;IN.press('dodge')}}};
