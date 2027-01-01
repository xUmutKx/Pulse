/* Patika: the eye. It follows from above and behind, turned the way the trail runs and not the way the bar is turned. */
'use strict';
function makeCam(W){const c={yaw:W.T[0],eye:[0,0,0],at:[0,0,0],lift:0,fov:.85,sh:0,first:true};
  c.step=(r,dt,asp,o={})=>{const i=Math.min(W.N-15,r.i),a=Math.atan2(W.X[i+13]-W.X[i],W.Z[i+13]-W.Z[i]),sp=Math.hypot(r.vx,r.vz),v=sp>2?Math.atan2(r.vx,r.vz):r.yaw,off=sstep(4,14,W.off(r.x,r.z)),want=a+clamp(turnTo(v-a),-1.3,1.3)*lerp(.3,.7,off),tall=asp<.8;
    c.yaw=c.first?want:c.yaw+turnTo(want-c.yaw)*(1-Math.exp(-1.5*dt));const back=(tall?9.6:8.8)+sp*.16,up=(tall?9:6.9)+(o.up||0),s=Math.sin(c.yaw),k=Math.cos(c.yaw);
    const px=r.x,py=r.y,pz=r.z;c.px=c.first?px:damp(c.px,px,14,dt);c.py=c.first?py:damp(c.py,py,r.ground?9:6,dt);c.pz=c.first?pz:damp(c.pz,pz,14,dt);
    let ex=c.px-s*back,ez=c.pz-k*back,ey=c.py+up;let need=0;for(const q of[0,.25,.5,.75]){const x=lerp(ex,c.px,q),z=lerp(ez,c.pz,q),y=lerp(ey,c.py+1,q);need=Math.max(need,(W.height(x,z)+lerp(1.5,.5,q)-y)/(1-q))}
    c.lift=c.first?Math.max(0,need):damp(c.lift,Math.max(0,need),need>c.lift?7:2,dt);ey+=c.lift;c.sh*=Math.exp(-6*dt);const j=c.sh*.12;
    c.eye=[ex+(hash2(r.x*50|0,1)-.5)*j,ey+(hash2(r.z*50|0,2)-.5)*j,ez];const ah=(tall?2.6:3.4)+sp*.1;c.at=[c.px+s*ah,c.py+.7-clamp(-(r.sf||0))*1.2,c.pz+k*ah];c.fov=damp(c.fov,(tall?1.02:.82)+sp*.006,3,dt);c.first=false};
  return c}
