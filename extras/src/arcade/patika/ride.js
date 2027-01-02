/* Patika: how a bike rides. No drawing here, so that _test can ride every trail without a screen.
   In: {steer -1..1, pedal 0..1, brake 0..1, sprint, hop}. */
'use strict';
const GR=9.81,EASY=[{land:1.35,hit:1.6,t:1.3},{land:1,hit:1,t:1},{land:.82,hit:.8,t:.9}];
function makeRider(W,bike,diff=1){
  const r={W,bike,x:0,y:0,z:0,vx:0,vy:0,vz:0,yaw:0,steer:0,lean:0,pitch:0,roll:0,ground:true,air:0,u:0,wind:1,crank:0,wheel:0,sus:0,susV:0,slide:0,i:0,down:0,why:'',landed:0,skid:0,hopT:0,ev:[],surf:'trail',bump:0};
  const E=EASY[diff];
  r.swap=b=>{bike=b;r.bike=b};
  r.place=(i,go=0)=>{const x=W.X[i],z=W.Z[i];Object.assign(r,{x,z,y:W.floor(x,z,1e9),yaw:W.T[i],vy:0,ground:true,air:0,steer:0,lean:0,pitch:0,roll:0,u:go,down:0,slide:0,i,landed:0,sus:0,susV:0,hopT:0,skid:0});r.vx=Math.sin(r.yaw)*go;r.vz=Math.cos(r.yaw)*go;r.prevGV=0;r.wind=1};
  const fall=w=>{if(r.down)return;r.down=1e-6;r.why=w;r.ev.push(['crash',w]);r.fv=[r.vx,Math.max(r.vy,1.2),r.vz]};
  r.fall=fall;
  r.step=(c,dt)=>{
    if(r.down){r.down+=dt;return}
    const b=bike,f0=Math.sin(r.yaw),f1=Math.cos(r.yaw);
    r.steer+=(clamp(c.steer,-1,1)-r.steer)*(1-Math.exp(-(r.ground?9:5)*dt));
    let u=r.vx*f0+r.vz*f1,l=r.vx*f1-r.vz*f0;
    const off=W.off(r.x,r.z),rim=W.rim(r.x,r.z),deck=W.onDeck(r.x,r.z,r.y),liq=W.liquid(r.x,r.z),gy=W.floor(r.x,r.z,r.y),soft=deck?0:sstep(rim,rim+1.6,off),ice=!deck&&W.M.liquid==='ice'&&liq>-1e8,wet=W.M.air==='rain'||W.M.k==='white';
    r.surf=deck?'wood':ice?'ice':soft>.5?'rough':'trail';
    let grip=b.grip*(ice?.24:1)*(wet&&b.k!=='badger'?.88:1)*lerp(1,.9,soft);
    if(r.ground){
      const hf=W.floor(r.x+f0*.55,r.z+f1*.55,r.y+.5),hb=W.floor(r.x-f0*.55,r.z-f1*.55,r.y+.5),hr=W.height(r.x+f1*.45,r.z-f0*.45),hl=W.height(r.x-f1*.45,r.z+f0*.45),sf=clamp((hf-hb)/1.1,-1.6,1.6),sa=deck?0:clamp((hr-hl)/.9,-1.4,1.4);
      r.sf=sf;r.sa=sa;
      r.wind=clamp(r.wind+(c.sprint&&c.pedal?-.3:.16)*dt);const sp=c.sprint&&r.wind>.02?1:0,top=b.top*(sp?1.16:1),push=c.pedal*b.push*(sp?1.55:1)*clamp(1.15-u/top);
      let a=-GR*sf/(1+sf*sf)*.82+push-.25-.0062*u*u-soft*b.drag*(.5+u*.085);
      const br=c.brake*7.4*Math.min(1,grip+.1);if(u>0)u=Math.max(0,u+(a-br)*dt);else u=Math.min(u+(a>0||sf>.02||u<-.5?a+(u<0?br:0):0)*dt,u>-2.5?9:-2.5);
      if(u<0&&!c.brake&&c.pedal)u=Math.min(0,u+4*dt);u=Math.max(u,-2.5);
      // turning: no faster than the tyres hold; braking lets the back wheel come round
      const v=Math.abs(u),hold=grip*GR*(1.02+clamp(-sa*Math.sign(r.steer),-.3,.5)),max=Math.min(2.9*b.turn,hold*b.turn/Math.max(1.5,v)),tight=c.brake>.3&&v>3?1.45:1,w=r.steer*max*tight*clamp(v/1.6);
      r.yaw+=w*dt*(u<0?-1:1);r.skid=damp(r.skid,(c.brake>.3&&v>3?.6+.4*Math.abs(r.steer):0)+clamp((Math.abs(l)-1)*.3),10,dt);
      l+=-GR*sa/(1+sa*sa)*.8*dt;l*=Math.exp(-(tight>1?4.5:9)*grip*(Math.abs(sa)>.8?.35:1)*dt);
      const g0=Math.sin(r.yaw),g1=Math.cos(r.yaw);r.vx=g0*u+g1*l;r.vz=g1*u-g0*l;
      r.hopT=Math.max(0,r.hopT-dt);if(c.hop&&!r.hopT&&u>.5){r.vy=Math.max(r.vy,0)*.4+b.hop;r.y+=.08;r.ground=false;r.hopT=.35;r.susV=-2;r.ev.push(['hop'])}
      r.pitch=damp(r.pitch,Math.atan(sf),16,dt);r.roll=damp(r.roll,Math.atan(sa)*.35,8,dt);r.air=0;
      r.lean=damp(r.lean,Math.atan2(w*Math.max(v,2)*.9,GR),9,dt);r.u=u;
      r.crank+=(c.pedal&&v<top?Math.min(11,2.2+v*.8):0)*dt*(sp?1.25:1);
    }else{
      r.yaw+=r.steer*dt*(b.air||1.15);r.air+=dt;/* the hop held: the coat fills and the fall slows */r.gliding=!!(c.hold&&r.air>.3&&r.vy<-(b.glide||3.6));if(r.gliding)r.vy=damp(r.vy,-(b.glide||3.6),7,dt);r.pitch=damp(r.pitch,clamp(Math.atan2(r.vy,Math.max(4,Math.hypot(r.vx,r.vz)))*.75,-.9,.7),3.2,dt);r.lean=damp(r.lean,r.steer*.35,4,dt);r.roll=damp(r.roll,0,3,dt);r.u=u;r.skid=0;
      if(b.air){const k=r.steer*b.air*.9*dt;r.vx+=f1*k;r.vz-=f0*k}r.wind=clamp(r.wind+.05*dt)}
    r.wheel+=r.u*dt/.35;
    const ox=r.x,oz=r.z;r.x+=r.vx*dt;r.z+=r.vz*dt;
    /* the ground again: staying on it, leaving it, coming back to it */
    const h=W.floor(r.x,r.z,r.y+.25),gv=(h-gy)/dt;
    if(r.ground){const sp=Math.hypot(r.vx,r.vz);r.gv=damp(r.gv||0,clamp(gv,-14,9),22,dt);
      if(h-r.y>.55+sp*.02&&gv>6){/* a step too high to climb */const k=h-r.y>.9?1:.5;if(sp*k>b.hit*E.hit*1.5)return fall('rock');r.x=ox;r.z=oz;r.vx*=-.15;r.vz*=-.15;r.u*=-.15;r.ev.push(['bump',sp]);return}
      const free=r.y+(r.vy-GR*dt)*dt;
      if(free>h+.05&&(r.vy-r.gv>lerp(1.5,2.3,clamp(sp/14))||r.y-h>.34)){r.ground=false;r.vy-=GR*dt;r.y=free;r.ev.push(['leave'])}else{r.vy=clamp(r.gv,-14,7);r.susV+=clamp((h-r.y)*3-(.0),-1,1)*.6;r.bump=Math.abs(h-r.y);r.y=h}
    }else{r.vy-=GR*dt;r.y+=r.vy*dt;
      if(r.y<=h){const sx=(W.height(r.x+.5,r.z)-W.height(r.x-.5,r.z)),sz=(W.height(r.x,r.z+.5)-W.height(r.x,r.z-.5)),sl=deck?[0,0]:[clamp(sx,-1.5,1.5),clamp(sz,-1.5,1.5)],want=sl[0]*r.vx+sl[1]*r.vz,hit=(want-r.vy)/Math.sqrt(1+sl[0]**2+sl[1]**2);r.y=h;r.ground=true;r.landed=hit;r.gv=clamp(want,-14,7);r.vy=r.gv;r.susV+=clamp(hit*.55,0,6);
        if(r.air>.14)r.ev.push(['land',hit,r.air]);const sp=Math.hypot(r.vx,r.vz),way=sp>3?Math.abs(turnTo(Math.atan2(r.vx,r.vz)-r.yaw)):0;
        if(hit>b.land*E.land)return fall(hit>17?'fall':'land');if(way>1.15&&r.air>.3&&sp>4)return fall('side');
        if(hit>b.land*E.land*.62){r.vx*=.82;r.vz*=.82;r.ev.push(['heavy'])}}}
    const sp=Math.hypot(r.vx,r.vz);r.sus+=r.susV*dt;r.susV+=(-r.sus*150-r.susV*14)*dt;r.sus=clamp(r.sus,-.08,.24);
    /* trees, rocks, logs */
    for(const o of W.hits(r.x,r.z)){const dx=r.x-o.x,dz=r.z-o.z;
      if(o.k==='log'){const a=dx*o.ax+dz*o.az,q=dx*o.az-dz*o.ax;if(Math.abs(a)>o.l||Math.abs(q)>.3||r.y>o.top-.05||r.onLog===o)continue;r.onLog=o;if(sp>b.hit*E.hit*2.1)return fall('log');const k=b.sus>.6?.75:.55;r.vx*=k;r.vz*=k;r.vy=1.9;r.y+=.1;r.ground=false;r.ev.push(['bump',sp]);continue}
      const q=Math.hypot(dx,dz),R=o.r+.2;if(q>=R||r.y>o.top)continue;const nx=dx/(q||1),nz=dz/(q||1),vn=-(r.vx*nx+r.vz*nz);
      if(o.k==='rock'&&o.top-r.y<.3){/* small ones are ridden over */if(r.onLog!==o){r.onLog=o;r.susV+=1.6;r.vx*=.95;r.vz*=.95;if(sp>5&&r.ground){r.vy=.9+sp*.06;r.y+=.05;r.ground=false}r.ev.push(['bump',sp*.5])}continue}
      if(vn>b.hit*E.hit)return fall(o.k);if(vn>0){r.vx+=nx*vn*1.25;r.vz+=nz*vn*1.25;r.ev.push(['bump',vn])}r.x=o.x+nx*R;r.z=o.z+nz*R}
    /* water and worse */
    if(liq>-1e8&&!deck){const k=W.M.liquid;if(k==='lava'&&r.y<liq+.08)return fall('lava');if(k==='water'&&r.y<liq){const d=liq-r.y;if(d>.55)return fall('water');r.vx*=Math.exp(-d*3*dt);r.vz*=Math.exp(-d*3*dt);r.wet=(r.wet||0)+dt;if(sp>2)r.ev.push(['splash',sp])}}
    r.i=W.along(r.x,r.z,r.i,36);const far=Math.hypot(r.x-W.X[r.i],r.z-W.Z[r.i]);if(far>62)return fall('lost')};
  r.place(2);return r}
/** Rides by itself along the trail; for the title page and for _test. */
function pilot(r,o={}){const W=r.W,v=Math.max(0,r.u),la=Math.round(3.2+v*.55),k=Math.min(W.N-1,r.i+la),off=o.off||0,tx=W.X[k]+Math.cos(W.T[k])*off,tz=W.Z[k]-Math.sin(W.T[k])*off,want=turnTo(Math.atan2(tx-r.x,tz-r.z)-r.yaw);
  let lim=99;for(let j=2;j<26;j++){const q=Math.abs(W.K[Math.min(W.N-1,r.i+j)]);if(q>.012){const a=Math.sqrt(r.bike.grip*6.2/q);lim=Math.min(lim,Math.sqrt(a*a+2*3.4*Math.max(0,j-3)))}}
  let hop=false;for(const q of W.note){const d=q[0]-r.i;if(q[1]==='log'&&d>-2&&d<22){lim=Math.min(lim,7)}if(q[1]==='rocks'&&d>-13&&d<8)lim=Math.min(lim,6.2);if(q[1]==='drop'&&d>-1&&d<12)lim=Math.min(lim,8.5)}
  for(const s of W.streams)for(const c of s.cross){const d=c.i-r.i;if(c.how==='bridge'&&d>-5&&d<14)lim=Math.min(lim,7.5)}
  let st=clamp(want*2.6,-1,1);
  // round what stands in the way
  let near=null,bd=1e9;const f0=Math.sin(r.yaw),f1=Math.cos(r.yaw);for(let q=1;q<8;q+=1.5)for(const ob of W.hits(r.x+f0*q,r.z+f1*q)){const dx=ob.x-r.x,dz=ob.z-r.z,a=dx*f0+dz*f1,s=dx*f1-dz*f0;if(ob.k==='log'){if(a>.4&&a<1+v*.16&&Math.abs(s)<ob.l+.2)hop=true;continue}if(ob.top-r.y<.3)continue;if(a>0&&a<2+v*.75&&Math.abs(s)<ob.r+.75&&a<bd){bd=a;near=[s,ob]}}
  if(near){const s=near[0];st=clamp(st*.35+(s>0?-1:1)*clamp(1.25-Math.abs(s)/(near[1].r+.9)+.35),-1,1)}
  lim=Math.min(lim,o.max||12);return{steer:st,pedal:v<lim-.4?1:0,brake:v>lim+.5?clamp((v-lim)*.5):0,sprint:false,hop}}

/** A key is all or nothing: the bars come round over a fifth of a second, so a short press is a small turn. */
const keyed=(v,to,dt)=>{const w=to&&v*to>=0?4.6:11;return v+clamp(to-v,-w*dt,w*dt)};
/** While the hands are still the bike looks for the trail by itself, a little; on Gentle more, on Hard not at all. */
function help(r,c,raw,diff){const k=[.5,.24,0][diff];if(!k||r.down||!r.ground||Math.abs(raw)>=.5||r.u<2||r.W.off(r.x,r.z)>3.4)return c;c.steer=clamp(c.steer+pilot(r).steer*k*(1-Math.abs(raw)*2),-1,1);return c}
