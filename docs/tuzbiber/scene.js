'use strict';
/* Lays the picture of a moment: the ferry on its sea, the kitchen, the cooks and all that lies about. Needs mesh.js and a Sim. */
/* Eight who can be told apart: salts and peppers in turn, each with a scarf and a ring of its own. */
const LOOK=[[0x2f62b8,0x3f74c4,0x7fc4ff],[0xe0542f,0xf0ae2c,0xffc44a],[0x2f8a4a,0x3fa05a,0x8ee07a],[0x8a3fb0,0x9a5ac0,0xd89aff],[0xd8342c,0xe0504a,0xff8a80],[0x1f9c98,0x2cb0a8,0x7ae8e0],[0xd8a018,0xe8b830,0xffe45a],[0xd04a90,0xe06aa8,0xff9ad0]].map(([scarf,mitt,ring],i)=>({scarf,mitt,ring,css:'#'+scarf.toString(16).padStart(6,'0')}));
const CHEFSKIN=[0xfbf8f0,0x45343c,0xf6e4ee,0xc42a1c,0x9fd8b8,0xe8a828,0xf6e24a,0x7a4630],GIFTC={boots:0x3f74c4,knife:0x8a96a4,clock:0x2fa05a,frost:0x4ac0e8,coin:0xf0ae2c};
const CS=1.24;
const Scene={t:0,cam:{x:0,y:30,z:20,yaw:0,pitch:-1,roll:0,fov:.5,near:3},shake:0,knife:{},gulls:[],base:null,
  init(sim){buildMeshes();this.place=sim.place;Object.assign(this,buildShip(sim));this.w=Array.from({length:26},(_,i)=>({x:any(-46,46),z:any(-34,30),s:any(.7,2.2),p:any(0,6)}))},
  /** Another place: its floor and what is round it are made anew. */
  go(p){if(!this.place||p===this.place)return;this.place=p;const old=[this.still,this.ferry,this.sea];Object.assign(this,buildShip(new Sim({seed:1,place:p})));G3.meshes=G3.meshes.filter(m=>!old.includes(m))},
  // ---- the camera stands so that the whole kitchen is seen in the free part of the page (a rectangle in CSS pixels)
  toPage(p,c,w,h){const as=w/h,fv=c.fov*(as<1?1.18:1),ty=Math.tan(fv/2),tx=ty*as,f=[-Math.sin(c.yaw)*Math.cos(c.pitch),Math.sin(c.pitch),-Math.cos(c.yaw)*Math.cos(c.pitch)],r=[Math.cos(c.yaw),0,-Math.sin(c.yaw)],u=[r[1]*f[2]-r[2]*f[1],r[2]*f[0]-r[0]*f[2],r[0]*f[1]-r[1]*f[0]],d=[p[0]-c.x,p[1]-c.y,p[2]-c.z],D=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],z=D(d,f);return[(D(d,r)/z/tx*.5+.5)*w,(.5-D(d,u)/z/ty*.5)*h,z]},
  fit(w,h,box,o={}){const deep=sim?sim.h:KH;const yaw=o.yaw??(h>w*1.05?PI/2:0),c=this.cam;c.yaw=yaw;c.pitch=o.pitch??-1.0;c.fov=.46;const m=o.edge??1.08,X=WX(0)-m,Y=WX(KW-1)+m,Z=WZ(KH-1)+m,Z2=WZ(deep-1)+m,P=[[X,TOP,-Z],[Y,TOP,-Z],[X,TOP,Z2],[Y,TOP,Z2],[X,0,Z2],[Y,0,Z2],[Y,0,-Z],[X,3,-Z],[Y,2.6,-Z]];
    const f=()=>[-Math.sin(yaw)*Math.cos(c.pitch),Math.sin(c.pitch),-Math.cos(yaw)*Math.cos(c.pitch)];let a=[0,1,0],lo=12,hi=160;const see=d=>{const F=f();c.x=a[0]-F[0]*d;c.y=a[1]-F[1]*d;c.z=a[2]-F[2]*d;const q=P.map(p=>this.toPage(p,c,w,h));return[Math.min(...q.map(v=>v[0])),Math.max(...q.map(v=>v[0])),Math.min(...q.map(v=>v[1])),Math.max(...q.map(v=>v[1]))]};
    let D=40;for(let k=0;k<7;k++){lo=12;hi=160;for(let i=0;i<22;i++){D=(lo+hi)/2;const b=see(D);if(b[1]-b[0]>box[2]||b[3]-b[2]>box[3])lo=D;else hi=D}const b=see(D),dx=(b[0]+b[1])/2-(box[0]+box[2]/2),dy=(b[2]+b[3])/2-(box[1]+box[3]/2),k2=2*Math.tan(c.fov*(w<h?1.18:1)/2)*D/h,r=[Math.cos(yaw),0,-Math.sin(yaw)],F=f(),u=[r[1]*F[2]-r[2]*F[1],r[2]*F[0]-r[0]*F[2],r[0]*F[1]-r[1]*F[0]];for(let i=0;i<3;i++)a[i]+=(r[i]*dx-u[i]*dy)*k2}
    see(D);this.base={...c};this.dist=D},
  /** A way on the page as a way on the floor: the camera may have been turned. */
  way(sx,sy){const y=this.cam.yaw;return[Math.cos(y)*sx+Math.sin(y)*sy,-Math.sin(y)*sx+Math.cos(y)*sy]},
  spot(x,y,z){return G3.spot(WX(x),y,WZ(z))},

  item(i,x,y,z,a=0,s=1){if(!i)return;const M=(m,X=0,Y=0,Z=0,r=0,k=1,t,g)=>{const c=Math.cos(a),q=Math.sin(a);G3.put(m,x+(X*c+Z*q)*s,y+Y*s,z+(Z*c-X*q)*s,a+r,s*k,t,g)};
    if(i.k==='plate'){M(MX.plate);const done=i.on.find(f=>f.s==='done'),rest=i.on.filter(f=>f!==done);if(done){const d=DISHES[done.k];if(d.kind==='o'){this.baked(d,M,1);return}if(d.kind==='d'){M(MX.glass,0,.05,0,0,1.15);M(MX.liq,0,.6,0,0,.5,d.c)}else{M(MX.bowl,0,.05,0,0,1);M(MX.liq,0,.38,0,0,.84,d.c)}return}
      const br=rest.find(f=>f.k==='bread'),l=rest.filter(f=>f!==br);if(br)M(MX['bread.raw'],0,.04,0,.2,.92);l.forEach((f,n)=>{const q=n*TAU/Math.max(1,l.length)+.5,d=l.length>1?.22:0;M(MX[keyOf(f)],Math.sin(q)*d,.06+(br?.42:0)+n*.03,Math.cos(q)*d,q,l.length>2?.6:.74)});return}
    if(i.k==='dirty'){for(let j=0;j<i.n;j++)M(MX.dirty,Math.sin(j*2)*.03,j*.11,0,j*1.3);return}
    if(i.k==='oven'){M(MX.tray);if(i.burnt)return M(MX.liq,0,.1,0,0,.7,0x1b1512);if(!i.on.length)return;const n=i.on.length,k=clamp(i.heat/(n*COOK_POT),0,1),to=brew(i);if(to&&k>=1)return this.baked(DISHES[to],M,.9);i.on.forEach((f,j)=>{const q=j*TAU/n+.4,d=n>1?.22:0;M(MX[keyOf(f)],Math.sin(q)*d,.08,Math.cos(q)*d,q,.6,blend(0xffffff,0xc89860,k))});return}
    if(i.k==='pot'||i.k==='mix'){const mix=i.k==='mix';M(mix?MX.mix:MX.pot);if(i.on.length||i.burnt){const n=i.on.length,h=(mix?.4:.26)+n*.09,r=mix?.62:1,k=clamp(i.heat/Math.max(1,n*(mix?1.1:COOK_POT)),0,1),late=mix?0:clamp((i.heat-n*COOK_POT-3)/7,0,1),to=brew(i),goal=to?DISHES[to].c:FOODS[i.on[0]?.k]?.c||0xd9c9a0,c=i.burnt?0x1b1512:blend(blend(0xd9c9a0,goal,k),0x5a2a16,late);M(MX.liq,0,h,0,0,r,c);if(!i.burnt){i.on.forEach((f,j)=>{if(k<.9){const q=j*2.1+this.t*(mix&&i.hot?9:.25);M(MX[keyOf(f)],Math.sin(q)*.27*r,h-.04-k*.1,Math.cos(q)*.27*r,q,.5*r)}});if(i.hot&&!mix)for(let j=0;j<5;j++){const q=(this.t*1.3+j*.37)%1,a=j*2.4;M(MX.bub,Math.sin(a)*.36,h,Math.cos(a)*.36,0,.04+q*.07,0xffb27a)}}}return}
    if(i.k==='pan'){M(MX.pan);if(i.on.length){const f=i.on[0],d=i.heat/COOK_PAN;M(MX[d<.6?keyOf(f):f.k+'.fried'],0,.1,0,.3,.82,d<.6?blend(0xffffff,0xf0c890,d*1.6):blend(0xffffff,0x4a2c1c,clamp((i.heat-COOK_PAN-3)/7,0,1)))}else if(i.burnt)M(MX['fish.fried'],0,.08,0,.3,.7,0x1a1210);return}
    if(i.k==='ext')return M(MX.ext);
    M(MX[keyOf(i)],0,0,0,0,keyOf(i)==='fish.raw'?.95:1)},

  /** What came out of the oven: a pizza, a cake, or a few sweets. */
  baked(d,M,k){if(d.base[0]==='flour'){M(MX.pizza,0,.05,0,0,k);M(MX.liq,0,.15,0,0,.72*k,d.c);d.base.slice(1).forEach((f,j)=>{for(let i=0;i<3;i++){const q=i*TAU/3+j*1.1;M(MX[f+(FOODS[f].cut?'.cut':'.raw')],Math.sin(q)*.22*k,.17,Math.cos(q)*.22*k,q,.28*k)}});return}for(let i=0;i<4;i++){const q=i*1.7;M(MX.sweet,Math.sin(q)*.24,.06,Math.cos(q)*.24,q,k,d.c)}},
  /** The cook whose eyes the camera looks through, if it does. */
  eye(){return Save.d.view&&Crew.n<2&&(state==='play'||state==='lesson')?sim.cooks[on]:null},
  limb(a,b,tint){const d=[b[0]-a[0],b[1]-a[1],b[2]-a[2]],l=Math.hypot(...d)||1;G3.st.push().move(...a).ry(Math.atan2(d[0],d[2])).rx(Math.acos(clamp(d[1]/l,-1,1))).size(1,l,1);G3.draw(MX.arm,tint);G3.st.pop()},
  cook(c,sim,on){if(this.eye()===c){if(c.hold){const f=1.5;this.item(c.hold,WX(c.x)+Math.sin(c.a)*f,1.7,WZ(c.z)+Math.cos(c.a)*f,c.a)}return}const L=LOOK[c.i],st=G3.st,sp=clamp(Math.hypot(c.vx,c.vz)/4.5,0,1),w=c.step*4.2,s=Math.sin(w),busy=c.work,h=c.hold,bl=this.t*.37+c.i*.5,blink=bl%1<.035;if(on)G3.put(MX.mark,WX(c.x),.06,WZ(c.z),c.a,1.25,L.ring);const who=c.chef|0,mo=who%2===1;
    st.push().move(WX(c.x),c.hop?Math.sin(c.hop/.18*PI)*.25:0,WZ(c.z)).ry(c.a).size(CS);const y=Math.abs(Math.cos(w))*.09*sp+Math.sin(this.t*2.3+c.i*2)*.012;for(const q of[-1,1]){const f=q*s*sp;st.push().move(q*.26,Math.max(0,f)*.2,Math.cos(w)*q*.22*sp).rx(-Math.max(0,f)*.6);G3.draw(MX.foot);st.pop()}
    st.push().move(0,.06+y,0).rz(s*.075*sp).rx(c.dash>0?.38:sp*.1+(busy?.12:0));if(c.dash>0)st.size(.94,.94,1.1);else{const b=1+Math.sin(this.t*2.3+c.i*2)*.012;st.size(1,b,1)}
    G3.draw(MX['body'+who]);G3.draw(MX.apron);G3.draw(MX.scarf,L.scarf);G3.draw(MX.face);if(blink)G3.draw(MX.lids,CHEFSKIN[who]);G3.draw(mo?MX.mous:MX.smile);st.push().move(0,1.42,0).rz(Math.sin(w*2)*.03*sp);G3.draw(MX['hat'+who]);st.pop();
    const sh=q=>[q*.5,.92,.08];let hands;if(h){const r=h.k==='pot'||h.k==='plate'||h.k==='pan'||h.k==='dirty'?.56:h.k==='ext'?.26:.34;hands=[[-r,.74,.74],[r,.74,.74]]}else if(busy){const k=busy.t==='K'?Math.abs(Math.sin(c.chop/.19*PI)):0,z=busy.t==='K'?0:Math.sin(c.chop*11)*.14;hands=busy.t==='K'?[[-.34,1.36,1.16],[.3,1.5+k*.42,1.0]]:[[-.22+z,1.45,1.12],[.24+z,1.45,1.12]]}else{const a=s*.3*sp;hands=[[-.74,.5+sp*.1,.1-a],[.74,.5+sp*.1,.1+a]]}
    hands.forEach((p,j)=>{const q=j?1:-1;this.limb(sh(q),p,L.skin);st.push().move(...p);G3.draw(MX.hand,L.mitt);st.pop()});
    if(busy&&busy.t==='K'){const k=Math.abs(Math.sin(c.chop/.19*PI));st.push().move(.28,1.52+k*.42,1.02).ry(-PI/2).rz(-k*.35).size(.95);G3.draw(MX.knife);st.pop()}
    st.pop();st.pop();if(h){const k=h.k==='pot'||h.k==='pan'?.92:1,f=(h.k==='ext'?.66:.84)*CS;this.item(h,WX(c.x)+Math.sin(c.a)*f,((h.k==='ext'?.44:.7)+y)*CS,WZ(c.z)+Math.cos(c.a)*f,c.a+(h.k==='pan'?PI/4:h.k==='ext'?PI/2:0),k)}},
  gull(x,y,z,a,f,s=1,plate=0){const st=G3.st;st.push().move(x,y,z).ry(a).size(s);G3.draw(MX.gull);for(const q of[-1,1]){st.push().move(q*.18,.08,0);if(q<0)st.ry(PI);st.rz(f).size(1,1,q);G3.draw(MX.wing);st.pop()}if(plate){st.push().move(0,-.62,.1).size(.9);G3.draw(MX.plate);st.pop()}st.pop()},

  draw(sim,dt,o={}){this.t+=dt;const c=this.cam,b=this.base,lean=sim.car.lean,T=this.t;this.shake=Math.max(0,this.shake-dt*2.2);const q=this.shake*this.shake*.4,cs=Math.cos(b.yaw),sn=Math.sin(b.yaw);Object.assign(c,b);c.x+=Math.sin(T*47)*q;c.y+=Math.sin(T*53)*q;c.roll=(Math.sin(T*.5)*.004+lean*.035)*sn;c.pitch=b.pitch+(Math.sin(T*.6)*.0025+lean*.012)*cs;
    const eye=this.eye();if(eye){const want=Math.atan2(-eye.fx,-eye.fz);this.look??=want;this.look+=Math.atan2(Math.sin(want-this.look),Math.cos(want-this.look))*(1-Math.exp(-dt*9));const sy=Math.sin(this.look),cy=Math.cos(this.look);Object.assign(c,{x:WX(eye.x)+sy*.9,y:6.2,z:WZ(eye.z)+cy*.9,yaw:this.look,pitch:-.72,roll:lean*.02,fov:1.15,near:.4})}else{this.look=null;c.near=b.near}
    const fires=sim.st.filter(s=>s.fire>0),lights=fires.slice(0,8).map(s=>[WX(s.x),3.2,WZ(sim.z(s)),9,0xff7a2a,(2.2+Math.sin(T*17+s.x*3)*.5)*s.fire]);
    const P=this.place,night=P==='train',ice=P==='snow';/* on the train a tunnel comes every half minute and only the lamps are left */const dark=night?clamp(Math.min((T%34)-26,32-(T%34))*1.6,0,1):0;if(night)for(const x of[-9,0,9])lights.push([x,3.4,WZ(.4),11,0xffc070,.9+dark*1.3]);
    G3.begin(c,{time:T,sun:[b.yaw>.9?.62:-.62,1,.42],sunC:night?0x9ab4ff:0xfff0d2,power:night?.75*(1-dark*.9):ice?1.45:1.7,sky:night?[0x0a1228,0x243058,0x101828]:ice?[0x8ab8e0,0xeaf4fa,0xbcd8e8]:[0x58aee6,0xd6edf4,0x2b8fa4],amb:night?[0x5a6a9a,0x4a3a2c]:ice?[0xe8f4ff,0xb8c8d8]:[0xdfeefc,0xb9a98c],ambK:night?.6-dark*.42:.62,fog:[night?0x101a30:0xbfe3ee,0],at:[0,0,0],shade:21,lights,far:260,cloud:.35});
    // the sea, its foam, what floats by
    const st=G3.st;if(P==='ferry'){st.push().move(0,-3.1+Math.sin(T*.7)*.12,0).rx(lean*.045+Math.sin(T*.6)*.006);G3.draw(this.sea);for(const f of this.w){let x=f.x-((T*3.2+50)%100)+50;x=((x+50)%100+100)%100-50;const in_=Math.abs(f.z)<11&&x>-22&&x<26;if(in_)continue;st.push().move(x,.16,f.z).ry(.1*Math.sin(f.p)).size(f.s*(1+.15*Math.sin(T*1.3+f.p)),1,f.s*.5);G3.draw(MX.foam,0xe9fbff);st.pop()}
    for(let i=0;i<22;i++){const k=((T*.42+i/22)%1),s=i&1?1:-1;st.push().move(26-k*60,.17,s*(6.6+Math.sin(k*3.1)*5.3+k*3.4)).size(1.5+k*1.6,1,(.5+k*.7)*(1+.2*Math.sin(T*3+i)));G3.draw(MX.foam,0xf4ffff);st.pop()}
    {const x=((60-T*3.2)%130+130)%130-65;st.push().move(x,-.1+Math.sin(T*1.5)*.12,-17).rz(Math.sin(T*1.2)*.12);G3.draw(MX.buoy);st.pop();const u=((20-T*2.1)%150+150)%150-75;st.push().move(u,-.25+Math.sin(T*1.1)*.1,20.5).ry(PI).rz(Math.sin(T*.9)*.04);G3.draw(MX.boat);st.pop();st.push().move(((90-T*2.4)%170+170)%170-85,-.25+Math.sin(T*1.3+2)*.1,-24).rx(Math.sin(T*.8)*.05);G3.draw(MX.boat);st.pop()}st.pop();}else{G3.put(this.sea,0,night?-2.7:-.62,0);
      // the line runs by under the train: sleepers, rails, posts; in the camp the snow falls
      if(night){for(let i=0;i<40;i++){const x=((i*2.2-T*22)%88+88)%88-44;st.push().move(x,-2.62,0).size(.5,.1,8);G3.draw(MX.puff,0x4a3322);st.pop()}for(const s of[-1,1]){st.push().move(0,-2.52,s*3.1).size(60,.08,.09);G3.draw(MX.puff,0x9aa4b4);st.pop()}for(let i=0;i<9;i++){const x=((i*11-T*22)%99+99)%99-50;st.push().move(x,-.4,-14).size(.16,3.2,.16);G3.draw(MX.puff,0x14181c);st.pop();st.push().move(x,2.9,-14).size(.34,.34,.34);G3.draw(MX.puff,0xffd080,1);st.pop()}}
      else if(P==='volcano')for(let i=0;i<50;i++){const x=((i*7.3+Math.sin(T*.6+i)*1.5)%40+40)%40-20,y=((T*.9+i*.71)%9),z=(i*4.7)%28-14;st.push().move(x,y,z).size(.06,.06,.06);G3.draw(MX.puff,0xff8a2a,1);st.pop()}
      else if(P==='snow')for(let i=0;i<70;i++){const x=((i*7.3+Math.sin(T*.6+i)*1.5)%40+40)%40-20,y=9-((T*1.3+i*.71)%9),z=(i*4.7)%28-14;st.push().move(x,y,z).size(.07,.07,.07);G3.draw(MX.puff,0xffffff,.3);st.pop()}}
    G3.put(this.ferry,0,0,0);G3.put(this.still,0,0,0);
    // smoke of the funnel
    if(P==='ferry')for(let i=0;i<6;i++){const k=(T*.22+i/6)%1;G3.put(MX.puff,WX(-1.75)-k*7,4.3+k*3.4,WZ(1.1)+Math.sin(k*5+i)*.4,0,(.35+k*1.1)*(k>.75?(1-k)*4:1),0xf2f0ea)}
    if(sim.trolley)G3.put(MX['car.'+(this.place||'ferry')],WX(TX),0,WZ(2.5+sim.car.at));
    for(const s of sim.st){const x=WX(s.x),z=WZ(sim.z(s)),r=s.tr>=0?0:faces(sim,s);
      if(s.t==='K')G3.put(MX.board,x,TOP,z,r);if(s.box){const m=MX[s.box+'.raw'],k=SOURCE[s.box],n=s.grow?(s.item?0:s.n):k==='well'||s.item?0:3;for(let i=0;i<n;i++){let a=i*1.65+.7,d=.4,y=.22,q=.6;if(k==='tree'){const p=[[-.08,-.1,1.36],[-.66,.16,1.14],[.2,-.6,1.16],[-.34,-.24,1.76]][i];G3.put(m,x+p[0],TOP+p[2],z+p[1],a,.56);continue}if(k==='pond'){a=this.t*.9+i*1.6;y=.22+Math.max(0,Math.sin(this.t*2.4+i*2))*.07}else if(k==='log'){G3.put(m,x-.5+i*.34,TOP+(i%2?.4:.54),z+(i%2?.34:-.28),i,.56);continue}else if(k==='nest')d=.24,y=.14,q=.5;else if(k==='sack'||k==='shelf')d=.34,y=k==='sack'?.06:.2,a=i*1.2+5.2;G3.put(m,x+Math.sin(a)*d,TOP+y,z+Math.cos(a)*d,k==='pond'?a+1.6:a*1.7,q)}}
      if(s.t==='R')for(let i=0;i<s.n;i++)G3.put(MX.plate,x,TOP+.06+i*.11,z,i*.4);if(s.t==='D'&&s.n)this.item({k:'dirty',n:s.n},x,TOP+.08,z);if(s.t==='S')for(let i=0;i<Math.min(3,s.n);i++)G3.put(MX.dirty,x+i*.14-.1,TOP-.22+i*.1,z+.06,i,.86);
      if(s.item){s.item.hot=(s.t==='P'||s.t==='N'||s.t==='M')&&s.item.on&&s.item.on.length&&s.fire<=0;const v=s.item,y=TOP+(s.t==='K'?.12:s.t==='P'||s.t==='N'||s.t==='M'?.06:s.box?.5:.02),j=v.hot?Math.sin(T*31)*.012:0;const a=v.k==='pan'?r+.5:s.t==='K'?r+.25:v.k==='ext'?.6:r;this.item(v,x+j,y,z,a);if(s.t==='K'&&!sim.cooks.some(c=>c.work===s))G3.put(MX.knife,x+Math.cos(r)*.5,TOP+.11,z+.1,r+1.9,.8);
        if(v.hot&&v.heat>1&&v.k!=='mix'){const late=sim.ready(v)&&v.heat-sim.need(v)>LATE-3;for(let i=0;i<3;i++){const k=(T*.6+i/3)%1;G3.put(MX.puff,x+Math.sin(k*4+i*2)*.2,y+.7+k*1.5,z,0,(.1+k*.22)*(k>.6?(1-k)*2.5:1),late?0x4a4440:0xffffff)}}}
      else if(s.t==='K')G3.put(MX.knife,x,TOP+.11,z,r+.35,.95);
      if(s.soot>0)for(let i=0;i<2;i++){const k=(T*.4+i/2)%1;G3.put(MX.puff,x,TOP+.2+k*2,z,0,(.16+k*.3)*(1-k),0x55504c)}
      if(s.fire>0)for(let i=0;i<6;i++){const a=i*1.05,d=i?.5:0,f=.8+.3*Math.sin(T*(11+i)+i*3);G3.st.push().move(x+Math.sin(a)*d,TOP+.03,z+Math.cos(a)*d).ry(T*3+i).size(1.05*s.fire,1.35*s.fire*f,1.05*s.fire);G3.draw(MX.flame,0xffffff,.25);G3.st.pop();if(i<3){const k=(T*.7+i/3)%1;G3.put(MX.puff,x+Math.sin(k*4+i)*.4,TOP+1.3+k*2.6,z,0,.18+k*.5,0x38322e)}}}
    if(sim.orders.some(o=>o.net))G3.put(MX.courier,WX(KW-1)+2.1,Math.abs(Math.sin(T*8))*.03,WZ(2.5),0,1.3);
    const g=sim.gift;if(g&&(g.t>3||T*6%1<.6))G3.put(MX.gift,WX(g.x),.75+Math.sin(T*3)*.14,WZ(g.z),T*1.6);
    if(sim.cat)G3.put(MX.cat,WX(sim.cat.x),Math.abs(Math.sin(T*9))*(sim.cat.go?.12:0),WZ(sim.cat.z),sim.cat.a,1.1);
    for(const f of sim.floor)this.item(f.item,WX(f.x),.06,WZ(f.z),f.item.id);
    for(const a of sim.air)this.item(a.item,WX(a.x),a.y*1.1+.8,WZ(a.z),T*13,1);
    for(const k of sim.cooks)this.cook(k,sim,o.play&&(o.all||k.i===o.on));
    if(o.point){const s=o.point,y=3+Math.sin(T*5)*.22;G3.put(MX.point,WX(s.x),y,WZ(s.tr===undefined?s.z:sim.z(s)),T*1.5,2.1,0xff6a3a)}
    // gulls: one waits at the hatch in a bow tie, each dish served is flown to its guest
    if(!this.gulls.some(g=>g.t<.9))this.gull(WX(KW-1)+2.1,1.55+Math.abs(Math.sin(T*2))*.05,WZ(2.5),-PI/2+Math.sin(T*.7)*.4,-.9,1.15);
    for(const g of this.gulls){g.t+=dt;const k=g.t;this.gull(WX(KW-1)+1.4+k*k*5+k*2,2+k*3.4,g.z-k*2.6,PI/2+.45,Math.sin(k*17)*.7,1.15,1)}this.gulls=this.gulls.filter(g=>g.t<2.2);
    for(let i=0;i<2;i++){const a=T*.22+i*2.6;this.gull(Math.cos(a)*(23+i*3),4.4+i,Math.sin(a)*(15+i*2),-a-(0),Math.sin(T*6+i)*.35,.95)}
    Bits.step(dt,()=>0);Bits.draw();G3.end({bloom:.5,dark:.38,light:1.02})}};
/** Between two colours. */
function blend(a,b,k){const f=s=>Math.round((a>>s&255)+((b>>s&255)-(a>>s&255))*k)<<s;return f(16)|f(8)|f(0)}
