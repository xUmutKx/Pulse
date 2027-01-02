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
{const u=daylight;daylight=()=>{u();if(!onShip())return;ENV.sunC=PT(ENV.sunC,0xffc890,.3)}}
{const u=folks;folks=()=>{u();if(!onShip())return;for(const[x,z]of LAMPS)if(Math.hypot(x-cam.x,z-cam.z)<cam.d*.9){G3.put(M.slamp,x,0,z);if(ENV.lights.length<40)ENV.lights.push([x,1.1,z,2.4,0xffd090,.5])}}}
