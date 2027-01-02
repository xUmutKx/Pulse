'use strict';
/* The ship dressed like an old ocean liner: red runners along the passages, mahogany and brass, portholes and lamps
   that glow, and a grand hall with its staircase. */
put1_('gstair','Grand Staircase','Büyük Merdiven',['ship'],2400,14);
houseRoom('ship',['s_hall','Grand Hall','Büyük Salon','A staircase with a clock, made for coming down slowly.','Saatli merdiven, ağır ağır inmek için.',3600,'help',8,640,0x7a3a24,'gstair',{chandelier:1},['fireplace','palm','caketrolley'],{cures:'g_stroll',plan:'stand'}]);
ill('g_stroll','A Stroll','Salon Gezintisi','Wants to come down the stairs in a fine hat.','Şık şapkasıyla merdivenden inmek istiyor.','#8a4228');
REGS.ship.ills[0].push('g_stroll');ROOMS.s_hall.floor=['fRoyal',0x8a2a30];ROOMS.s_hall.wt=2;
const onShip=()=>kindNow()==='ship',LAMPS=[];
{const u=plan;let keep;plan=()=>{u();keep=keep||[M.outHi,M.outLo,M.outCn,M.pane];[M.outHi,M.outLo,M.outCn]=onShip()?[M.linHi,M.linLo,M.linCn]:keep;LAMPS.length=0;if(!onShip())return;
  for(let c=flr*FL;c<(flr+1)*FL;c++){if(own[c]!==0)continue;tk[c]='fRed';tcol[c]=0xffffff;
    /* a lamp by the wall every few paces, never in a doorway */
    if((c%W+(c/W|0)*2)%5)continue;const d=STEPS.find(d=>own[c+d]>0&&!doors.has(ek(c,c+d)));if(d!==undefined)LAMPS.push([cx(c)+(d===1?.34:d===-1?-.34:0),cz(c)+(d===W?.34:d===-W?-.34:0)])}}}
{const u=wallsOf;wallsOf=(r,tint)=>{if(!onShip()||r.wt!==undefined)return u(r,tint);r.wt=2;u(r,tint);delete r.wt}}
/* Below decks it is always evening: less daylight, warm pools from every lamp, sconce and room. */
{const u=daylight;daylight=()=>{u();if(!onShip())return;ENV.power*=.5;ENV.sunC=PT(ENV.sunC,0xff9c58,.55);ENV.amb=[PT(ENV.amb[0],0x3a2c50,.55),PT(ENV.amb[1],0x50241c,.5)];ENV.ambK*=.85;dusk=Math.max(dusk,.55);
  const near=p=>Math.hypot(p[0]-cam.x,p[2]-cam.z),own_=ENV.lights.map(l=>[l[0],l[1],l[2],l[3]*.8,0xffc880,1.7]),lamps=LAMPS.map(([x,z],i)=>[x,1.05,z,2.6,i%4?0xffb860:0xff9870,1.9+Math.sin(tm*7+i*3)*.08]);
  ENV.lights=own_.concat(lamps).sort((a,b)=>near(a)-near(b))}}
{const u=folks;folks=()=>{u();if(!onShip())return;for(const[x,z]of LAMPS)if(Math.hypot(x-cam.x,z-cam.z)<cam.d*.9){G3.put(M.slamp,x,0,z);}
  /* a pair of sconces on the far wall of every room, and a slow glint over the dance floor */
  for(const r of S.rooms){if((r.f||0)!==flr||ROOMS[r.k].thing||ROOMS[r.k].open)continue;const[x,z]=midOf(r),[w,d]=sizeOf(r);if(Math.hypot(x-cam.x,z-cam.z)>cam.d*.9)continue;
    for(const s of[-1,1]){G3.put(M.dot,x+s*w*.28,.86,z-d/2+.16,0,1.5,0xffe2a0,1);G3.put(M.dot,x-w/2+.16,.86,z+s*d*.24,0,1.5,0xffe2a0,1)}
    if(DANCE.has(r.k))for(let i=0;i<5;i++){const a=tm*1.3+i*TAU/5;G3.put(M.dot,x+Math.cos(a)*w*.28,.05,z+Math.sin(a)*d*.28,0,3,DCOL[i],1);if(i<3)ENV.lights.unshift([x+Math.cos(a)*w*.25,.9,z+Math.sin(a)*d*.25,2.2,DCOL[i],1.6])}}}}
