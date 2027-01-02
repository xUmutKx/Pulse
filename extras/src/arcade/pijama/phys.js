'use strict';
/* What is solid, and the figure that flops about in it. Nothing here draws; the tests run this file alone.
   Y is up, metres, kilograms. A yaw of 0 looks along -Z. */
const C=LIB.CANNON,GRAV=12,STEP=1/120,clamp=(v,a,b)=>v<a?a:v>b?b:v,mix=(a,b,k)=>a+(b-a)*k,turn=d=>Math.atan2(Math.sin(d),Math.cos(d));
const ON={WORLD:1,OBJ:2,BODY:4,HAND:8,FOOT:16,HELD:32},SOLID=ON.WORLD|ON.OBJ|ON.HELD;

class Yard{
  constructor(){const w=this.w=new C.World({gravity:new C.Vec3(0,-GRAV,0)});w.broadphase=new C.SAPBroadphase(w);w.solver.iterations=14;w.allowSleep=true;/* the solver takes the slip force for an impulse: without this a crate sticks to the floor like glue */w.frictionGravity=new C.Vec3(0,-GRAV*STEP,0);w.defaultContactMaterial.friction=.3;w.defaultContactMaterial.restitution=0;w.defaultContactMaterial.contactEquationStiffness=5e7;
    this.hard=new C.Material({friction:.55,restitution:0});this.cloth=new C.Material({friction:.12,restitution:0});this.wet=new C.Material({friction:1,restitution:0});
    this.things=[];this.parts=[];this.ev=[];this.time=0}
  say(n,o){if(this.ev.length<40)this.ev.push([n,o])}
  _turn(b,o){if(o.ry||o.rx||o.rz)b.quaternion.setFromEuler(o.rx||0,o.ry||0,o.rz||0,'YXZ')}
  /** A box that never moves; x,y,z is its middle. */
  wall(x,y,z,w,h,d,o={}){const b=new C.Body({mass:0,material:this.hard,collisionFilterGroup:ON.WORLD,collisionFilterMask:-1});b.addShape(new C.Box(new C.Vec3(w/2,h/2,d/2)));b.position.set(x,y,z);this._turn(b,o);this.w.addBody(b);b.tag=o.tag;return b}
  /** A round post that never moves. */
  post(x,y,z,r,h){const b=new C.Body({mass:0,material:this.hard,collisionFilterGroup:ON.WORLD,collisionFilterMask:-1});b.addShape(new C.Cylinder(r,r,h,10));b.position.set(x,y,z);this.w.addBody(b);return b}
  /** A thing that can be pushed, carried and dropped. [round] makes it a drum. */
  thing(k,x,y,z,w,h,d,m,o={}){const b=new C.Body({mass:m,material:this.hard,collisionFilterGroup:ON.OBJ,collisionFilterMask:-1,linearDamping:.05,angularDamping:o.ad??.25,allowSleep:true,sleepSpeedLimit:.12,sleepTimeLimit:.8});
    b.addShape(o.round?new C.Cylinder(w/2*(o.top||1),w/2,h,12):new C.Box(new C.Vec3(w/2,h/2,d/2)));b.position.set(x,y,z);this._turn(b,o);b.home={p:b.position.clone(),q:b.quaternion.clone()};b.kind=k;b.size=[w,h,d];this.w.addBody(b);this.things.push(b);return b}
  /** A plate that wants [need] kilograms on it; [then](0..1) hears how far it is down. */
  plate(x,y,z,s,need,then){const p={x,y,z,s,need,then,k:0,on:false,body:this.wall(x,y+.02,z,s,.06,s,{tag:'plate'}),step:(h,f)=>{let m=0;for(const b of this.things)if(Math.abs(b.position.x-x)<s*.56&&Math.abs(b.position.z-z)<s*.56&&b.position.y-y<1.1&&b.position.y>y-.1&&b.collisionFilterGroup===ON.OBJ)m+=b.mass;
      if(f.ground&&f.at&&Math.abs(f.at.x-x)<s*.55&&Math.abs(f.at.z-z)<s*.55&&Math.abs(f.at.y-y)<.2)m+=12;p.m=m;const on=m>=need;if(on!==p.on){p.on=on;this.say(on?'plate':'unplate',p)}p.k+=((on?1:clamp(m/need,0,1)*.35)-p.k)*(1-Math.exp(-9*h));then(p.on,h)}};this.parts.push(p);return p}
  /** A shutter that slides up by [lift] while it is told to. */
  shutter(x,y,z,w,h,d,lift,slow=1){const b=new C.Body({mass:0,type:C.Body.KINEMATIC,material:this.hard,collisionFilterGroup:ON.WORLD,collisionFilterMask:-1,allowSleep:false});b.addShape(new C.Box(new C.Vec3(w/2,h/2,d/2)));b.position.set(x,y,z);this.w.addBody(b);const s={body:b,k:0,y,lift,size:[w,h,d],go(on,dt){const was=s.k;s.k=clamp(s.k+(on?dt/1.5:-dt/2.6)/slow,0,1);b.velocity.set(0,(s.k-was)*lift/dt,0);b.position.y=y+lift*s.k;b.aabbNeedsUpdate=true}};return s}
  /** A handle on a slanting line: it runs down while somebody hangs on it, and is drawn back up when let go. */
  line(a,b,o={}){const t=this.thing('handle',a[0],a[1],a[2],.62,.09,.09,4,{ry:o.ry||0});t.fixedRotation=true;t.updateMassProperties();t.allowSleep=false;const A=new C.Vec3(...a),U=new C.Vec3(b[0]-a[0],b[1]-a[1],b[2]-a[2]),L=U.length();U.scale(1/L,U);const s={body:t,a,b,L,u:0,step:()=>{},after:(h,f)=>{const held=f.hold(t);let u=(t.position.x-A.x)*U.x+(t.position.y-A.y)*U.y+(t.position.z-A.z)*U.z,v=t.velocity.dot(U);if(!held)v+=((u>.05?-2.2:0)-v)*(1-Math.exp(-5*h));else v*=Math.exp(-.12*h);if(u<0){u=0;v=Math.max(0,v)}if(u>L){u=L;if(v>1.5)this.say('clank');v=Math.min(0,-v*.2)}s.u=u/L;s.v=v;t.position.set(A.x+U.x*u,A.y+U.y*u,A.z+U.z*u);t.velocity.set(U.x*v,U.y*v,U.z*v)}};this.parts.push(s);return s}
  /** Puts a thing that fell away back where it belongs. */
  back(b){b.position.copy(b.home.p);b.position.y+=.4;b.quaternion.copy(b.home.q);b.velocity.setZero();b.angularVelocity.setZero();b.wakeUp()}
  step(h,f,inp,low){this.time+=h;f.before(h,inp);for(const p of this.parts)p.step&&p.step(h,f);this.w.step(h);f.after(h,inp);for(const p of this.parts)p.after&&p.after(h,f);for(const b of this.things)if(b.position.y<low&&!f.hold(b)){this.back(b);this.say('back',b)}}
}

const ARM=.82,REACH=.7,LEG=.74,TALL=.80,_a=new C.Vec3(),_b=new C.Vec3(),_c=new C.Vec3(),_d=new C.Vec3(),_e=new C.Vec3(),_f=new C.Vec3(),_gv=new C.Vec3(),_s=new C.Vec3(),UP=new C.Vec3(0,1,0),sub=(a,b,o)=>{o.set(a.x-b.x,a.y-b.y,a.z-b.z);return o};
/** The pyjamas: a top and a seat joined at the waist, two mittens and two socks on sleeves and legs with nothing in them. */
class Figure{
  constructor(y,x,h,z){this.y=y;const mk=(r,m,g)=>{const b=new C.Body({mass:m,material:y.cloth,collisionFilterGroup:g,collisionFilterMask:SOLID,linearDamping:.02,angularDamping:.3,allowSleep:false});b.addShape(new C.Sphere(r));b.r=r;y.w.addBody(b);b.mine=true;return b};
    this.chest=mk(.235,5,ON.BODY);this.hips=mk(.225,5,ON.BODY);this.hand=[mk(.12,.6,ON.HAND),mk(.12,.6,ON.HAND)];this.foot=[mk(.1,.6,ON.FOOT),mk(.1,.6,ON.FOOT)];this.all=[this.chest,this.hips,...this.hand,...this.foot];
    this.waist=new C.PointToPointConstraint(this.hips,new C.Vec3(0,.19,0),this.chest,new C.Vec3(0,-.19,0));this.waist.collideConnected=false;y.w.addConstraint(this.waist);
    this.grip=[null,null];this.yaw=0;this.up=1;this.limpT=0;this.ground=null;this.air=0;this.at=null;this.load=0;this.dip=0;this.low=0;this.wait=0;this.vault=0;this.phase=0;this.jumpT=0;this.ray=new C.RaycastResult();this.ropt={collisionFilterMask:ON.WORLD|ON.OBJ,skipBackfaces:true};this.put(x,h,z)}
  /** Lays the whole figure down somewhere, standing height over [y]. */
  put(x,y,z,yaw=this.yaw,v=0){this.yaw=yaw;this.free(0);this.free(1);const c=Math.cos(yaw),s=Math.sin(yaw),P=(b,a,u,f)=>{b.position.set(x+a*c-f*s,y+u,z-a*s-f*c);b.velocity.set(0,v,0);b.angularVelocity.setZero();b.quaternion.setFromAxisAngle(UP,yaw);b.previousPosition.copy(b.position);b.interpolatedPosition.copy(b.position)};P(this.hips,0,TALL,0);P(this.chest,0,TALL+.38,0);P(this.hand[0],-.34,TALL,0);P(this.hand[1],.34,TALL,0);P(this.foot[0],-.12,.1,0);P(this.foot[1],.12,.1,0);this.ground=null;this.air=1}
  hold(b){return!!(this.grip[0]&&this.grip[0].b===b||this.grip[1]&&this.grip[1].b===b)}
  free(i){const g=this.grip[i];if(!g)return;this.grip[i]=null;this.hand[i].collisionResponse=true;if(!this.hold(g.b)&&g.b.collisionFilterGroup===ON.HELD)g.b.collisionFilterGroup=ON.OBJ}
  limp(t){this.limpT=Math.max(this.limpT,t);}
  shoulder(i,o){return this.chest.pointToWorldFrame(_f.set(i?.235:-.235,.13,0),o)}
  hipAt(i,o){return this.hips.pointToWorldFrame(_f.set(i?.11:-.11,-.08,0),o)}
  /** Where a mitten wants to be from its shoulder: where the eye looks, a bit over it. */
  aim(i,inp,o){let e=clamp(inp.pitch*(inp.pitch<0&&this.fixed0&&!this.ground?2.5:1.55)+.12,-1.45,1.5);/* hanging from an edge, half a look down is enough *//* in the air the sleeves fly up by themselves, so that a jump and a grip reach an edge */if(!this.ground&&!this.fixed0&&!this.grip[i]&&inp.pitch>-.6)e=Math.max(e,1.02);const y=inp.yaw,s=i?-.07:.07,q=Math.cos(e)*REACH;return o.set(-Math.sin(y)*q+Math.cos(y)*s,Math.sin(e)*REACH,-Math.cos(y)*q-Math.sin(y)*s)}
  /** A thing within reach draws the mitten to itself, so that nobody has to look for its edge with the eye. */
  near(i,I,S,D){let bd=this.ground?1.5:.98,bx,by,bz;for(const b of this.y.things){if(Math.abs(b.position.x-S.x)+Math.abs(b.position.y-S.y)+Math.abs(b.position.z-S.z)>5)continue;const s=b.size;_s.set(S.x+D.x*.7,S.y+D.y*.7,S.z+D.z*.7);b.pointToLocalFrame(_s,_s);_s.set(clamp(_s.x,-s[0]/2,s[0]/2),clamp(_s.y,-s[1]/2,s[1]/2),clamp(_s.z,-s[2]/2,s[2]/2));b.pointToWorldFrame(_s,_s);const x=_s.x-S.x,y=_s.y-S.y,z=_s.z-S.z,l=Math.hypot(x,y,z);if(l>=bd||l<.05)continue;if((-Math.sin(I.yaw)*x-Math.cos(I.yaw)*z)<.35*Math.hypot(x,z)||Math.abs(Math.asin(clamp(y/l,-1,1))-Math.asin(clamp(D.y/REACH,-1,1)))>1.25)continue;bd=l;bx=x;by=y;bz=z}
    if(bx!==undefined){if(bd>.72){this.dip=Math.max(this.dip,clamp((bd-.6)/.4,0,1)*(by<-.45?1:0));const k=Math.min(1,.88/bd);bx*=k;by*=k;bz*=k}D.set(bx,by,bz)}return D}
  before(h,I){const{chest:c,hips:p}=this,w=this.y.w,M=c.mass+p.mass;this.limpT=Math.max(0,this.limpT-h);this.jumpT=Math.max(0,this.jumpT-h);const awake=!(this.limpT>0||I.limp);this.up+=((awake?1:0)-this.up)*(1-Math.exp(-(awake?4.5:22)*h));if(!awake){this.up=Math.min(this.up,.5)}
    const up=this.up<.03?0:this.up,mat=up>.5?this.y.cloth:this.y.wet;if(c.material!==mat)for(const b of this.all)b.material=mat;
    // what is under the legs
    let best=null,bd=9;const far=TALL+(this.ground?.24:.06),q=p.position;if(up>.2&&this.jumpT<=0)for(let i=0;i<5;i++){const a=i*Math.PI/2,x=q.x+(i<4?Math.cos(a)*.13:0),z=q.z+(i<4?Math.sin(a)*.13:0);this.ray.reset();if(w.raycastClosest(_a.set(x,q.y,z),_b.set(x,q.y-far,z),this.ropt,this.ray)&&this.ray.hitNormalWorld.y>.55&&this.ray.distance<bd&&this.ray.distance>.02){bd=this.ray.distance;best=this.ray.body;(this.at||(this.at=new C.Vec3())).copy(this.ray.hitPointWorld);(this.nor||(this.nor=new C.Vec3())).copy(this.ray.hitNormalWorld)}}
    const gv=_gv;gv.set(0,0,0);if(best){best.getVelocityAtWorldPoint(this.at,gv);const fall=(p.velocity.y+c.velocity.y)/2-gv.y;if(!this.ground){if(fall<-9.6){if(!this.limpT)this.y.say('thud',-fall);this.limp(1.15);best=null}else if(fall<-2.2)this.y.say('land',-fall)}}
    if(!best&&this.ground)this.left=this.y.time;if(best)this.vault=0;this.ground=best;this.air=best?0:this.air+h;
    // bending down for what lies on the ground
    {const e=clamp(I.pitch*1.55+.12,-1.45,1.5);let t=0;if(best&&(I.l||I.r)&&!this.fixed0)t=Math.max(clamp((-e-.35)/.6,0,1),this.grip[0]||this.grip[1]?0:this.dip||0);this.low=(this.low||0)+(t-(this.low||0))*(1-Math.exp(-7*h));this.dip=0}const tall=TALL-.5*this.low;
    const held=(this.grip[0]?1:0)+(this.grip[1]?1:0),wl=Math.min(1,Math.hypot(I.x,I.z));
    if(best){const v=(p.velocity.y+c.velocity.y)/2-gv.y,F=clamp(M*(GRAV+190*(tall-bd)-22*v)+this.load,0,M*55+this.load)*up;p.force.y+=F*.5;c.force.y+=F*.5;
      // walking: the legs push as hard as cloth legs can
      const sp=3.5*(held&&!this.fixed0?.82:1),sl=this.nor.y<.9?.9:1,tx=I.x*sp*sl+gv.x,tz=I.z*sp*sl+gv.z,vx=(p.velocity.x*.6+c.velocity.x*.4),vz=(p.velocity.z*.6+c.velocity.z*.4);let ax=(tx-vx)*13,az=(tz-vz)*13;const al=Math.hypot(ax,az),am=wl>.05?34:26;if(al>am){ax*=am/al;az*=am/al}ax*=up*M;az*=up*M;p.force.x+=ax*.55;p.force.z+=az*.55;c.force.x+=ax*.45;c.force.z+=az*.45;
      if(best.mass>0){best.wakeUp();const k=Math.min(1,260/(F+1));_a.set(-ax*.6*k,-F*k,-az*.6*k);best.applyForce(_a,sub(this.at,best.position,_b))}
      if(I.jump&&up>.6){I.jump=false;this.jumpT=.22;if(this.fixed0){this.free(0);this.free(1);this.wait=.16}this.ground=null;for(const b of this.all)b.velocity.y=Math.max(b.velocity.y,gv.y)+4.9;this.y.say('jump')}
    }else{const k=(held?13:6.5)*M*Math.max(.25,up),vx=p.velocity.x,vz=p.velocity.z,f=wl>.05&&(vx*I.x+vz*I.z)<4?1:0;for(const b of[p,c]){b.force.x+=I.x*k*.5*f;b.force.z+=I.z*k*.5*f}
      // over the edge: once the arms have done what they can, the seat swings up after the chest
      let top=-99;for(const g of this.grip)if(g&&!(g.b.mass>0)){g.b.pointToWorldFrame(g.at,_a);top=Math.max(top,_a.y)}
      if(top>-90&&c.position.y>top+.12&&-(Math.sin(I.yaw)*I.x+Math.cos(I.yaw)*I.z)>.3)this.vault=.34;
      if(this.vault>0){this.vault-=h;const v=(p.velocity.y+c.velocity.y)/2,F=M*GRAV+M*clamp((2.5-v)*16,-10,22);p.force.y+=F*.5;c.force.y+=F*.5}
      if(I.jump&&this.y.time-(this.left??-9)<.13&&this.jumpT<=0&&!held){I.jump=false;this.jumpT=.22;this.left=-9;for(const b of this.all)b.velocity.y=Math.max(0,b.velocity.y)+4.9;this.y.say('jump')}}
    // which way it stands
    const busy=I.l||I.r;if(busy)this.yaw+=turn(I.yaw-this.yaw)*(1-Math.exp(-11*h));else if(wl>.08)this.yaw+=turn(Math.atan2(-I.x,-I.z)-this.yaw)*(1-Math.exp(-9*h));
    const st=up*(best?1:held?.3:.5),lean=best?clamp(wl*.16+Math.hypot(p.velocity.x,p.velocity.z)*.02,0,.26):.05,bow=best?this.low*1.05:0,lx=wl>.05?I.x:0,lz=wl>.05?I.z:0;
    for(const[b,n]of[[p,.35],[c,1]]){const t=_a.set(lx*lean*n+Math.sin(this.y.time*2.3)*.03*n-Math.sin(this.yaw)*bow*n,1,lz*lean*n+Math.cos(this.y.time*1.9)*.02*n-Math.cos(this.yaw)*bow*n);t.normalize();b.quaternion.vmult(UP,_b);_b.cross(t,_c);const k=78*st,d=.9+7.4*st;b.torque.x+=_c.x*k-b.angularVelocity.x*d;b.torque.y+=-b.angularVelocity.y*d;b.torque.z+=_c.z*k-b.angularVelocity.z*d;b.quaternion.vmult(_d.set(0,0,-1),_d);b.torque.y+=turn(this.yaw-Math.atan2(-_d.x,-_d.z))*(40*st)}
    // cloth can be folded, but not through itself
    p.quaternion.vmult(UP,_a);c.quaternion.vmult(UP,_b);{const d=_a.dot(_b),k=d<.45?22:3;_a.cross(_b,_c);p.torque.x+=_c.x*k;p.torque.y+=_c.y*k;p.torque.z+=_c.z*k;c.torque.x-=_c.x*k;c.torque.y-=_c.y*k;c.torque.z-=_c.z*k}
    // the sleeves
    this.wait=Math.max(0,(this.wait||0)-h);let down=0;this.fixed=false;for(let i=0;i<2;i++){const b=this.hand[i],want=(i?I.r:I.l)&&awake,S=this.shoulder(i,_a),g=this.grip[i];if(g&&!want)this.free(i),this.y.say('let',i);
      if(this.grip[i]){const o=g.b,P=o.pointToWorldFrame(g.at,_b),d=sub(P,S,_c),L=d.length(),m=o.mass>0?10*o.mass/(10+o.mass)*.62:9;if(o.mass>0)o.wakeUp();else this.fixed=true;
        if(L>ARM*1.75||this.vault>0&&L>ARM*.99){this.free(i);this.y.say('slip',i);continue}
        o.getVelocityAtWorldPoint(P,_d);c.getVelocityAtWorldPoint(S,_e);sub(_d,_e,_d);const D=this.aim(i,I,new C.Vec3()),k=m*150,q=m*17;let fx=k*(D.x-d.x)-q*_d.x,fy=k*(D.y-d.y)-q*_d.y,fz=k*(D.z-d.z)-q*_d.z;const fl=Math.hypot(fx,fy,fz),top=o.mass>0?150:108;if(fl>top){fx*=top/fl;fy*=top/fl;fz*=top/fl}
        if(L>ARM){const n=1/L,nx=d.x*n,ny=d.y*n,nz=d.z*n,T=Math.max(0,m*1000*(L-ARM)+m*36*(_d.x*nx+_d.y*ny+_d.z*nz));fx-=nx*T;fy-=ny*T;fz-=nz*T}
        if(o.mass>0)o.applyForce(_e.set(fx,fy,fz),sub(P,o.position,_f));
        c.force.x-=fx;c.force.y-=fy;c.force.z-=fz;down+=fy;sub(S,c.position,_f);_f.cross(_e.set(-fx*.22,-fy*.22,-fz*.22),_e);c.torque.x+=_e.x;c.torque.y+=_e.y;c.torque.z+=_e.z;
      }else if(want){const D=this.near(i,I,S,this.aim(i,I,_c));const fx=(S.x+D.x-b.position.x)*300+(c.velocity.x-b.velocity.x)*21,fy=(S.y+D.y-b.position.y)*300+(c.velocity.y-b.velocity.y)*21+GRAV*b.mass,fz=(S.z+D.z-b.position.z)*300+(c.velocity.z-b.velocity.z)*21,l=Math.hypot(fx,fy,fz),s=l>70?70/l:1;b.force.x+=fx*s;b.force.y+=fy*s;b.force.z+=fz*s}
      else if(up>.3){const sw=best?Math.sin(this.phase+(i?Math.PI:0))*.2*wl:0,y=this.yaw,a=i?.1:-.1,f=.04+sw;_c.set(Math.cos(y)*a-Math.sin(y)*f,best?-.56:-.2,-Math.sin(y)*a-Math.cos(y)*f);for(const[k,u]of[['x',0],['y',best?0:.2],['z',0]])b.force[k]+=(S[k]+_c[k]-b.position[k])*26*up+(c.velocity[k]-b.velocity[k])*2.2*up}}
    this.fixed0=this.fixed;this.load=mix(this.load,best&&!this.fixed?clamp(down,0,260):0,.3);
    // the legs: thrown forward one after the other, and lifted
    if(best){const v=Math.hypot(p.velocity.x-gv.x,p.velocity.z-gv.z);const o=this.phase;this.phase+=h*(wl>.05||v>.5?3.2+v*2.3:0);if(Math.floor(o/Math.PI)!==Math.floor(this.phase/Math.PI)&&v>.6)this.y.say('step',v);const dx=v>.3?(p.velocity.x-gv.x)/v:0,dz=v>.3?(p.velocity.z-gv.z)/v:0,s=Math.min(1,v/3);
      for(let i=0;i<2;i++){const b=this.foot[i],H=this.hipAt(i,_a),a=this.phase+(i?Math.PI:0),f=Math.sin(a)*.36*s,l=Math.max(0,Math.cos(a))*.26*s,sx=Math.cos(this.yaw)*(i?.05:-.05),sz=-Math.sin(this.yaw)*(i?.05:-.05);b.force.x+=((H.x+dx*f+sx-b.position.x)*170+(p.velocity.x-b.velocity.x)*9)*up;b.force.z+=((H.z+dz*f+sz-b.position.z)*170+(p.velocity.z-b.velocity.z)*9)*up;b.force.y+=((this.at.y+.1+l-b.position.y)*170-(b.velocity.y-gv.y)*9+GRAV*b.mass)*up}}
    else if(up>.4&&!held)for(let i=0;i<2;i++){const b=this.foot[i],a=this.y.time*9+i*Math.PI;b.force.x+=-Math.sin(this.yaw)*Math.sin(a)*3;b.force.z+=-Math.cos(this.yaw)*Math.sin(a)*3}
    this.pv=p.velocity.y}
  after(h,I){const w=this.y.w;
    // a mitten that touches takes hold
    for(const q of w.contacts){const a=q.bi,b=q.bj;for(let i=0;i<2;i++){const H=this.hand[i];if(a!==H&&b!==H||this.grip[i]||!(i?I.r:I.l)||this.wait>0||this.limpT>0||I.limp)continue;const o=a===H?b:a;if(o.mine||o.slip)continue;const P=new C.Vec3();if(a===H)H.position.vadd(q.ri,P);else H.position.vadd(q.rj,P);const at=o.pointToLocalFrame(P);this.grip[i]={b:o,at,n:this.y.time};H.collisionResponse=false;if(o.mass>0){o.wakeUp();o.collisionFilterGroup=ON.HELD}this.y.say('grip',o)}}
    const lim=(b,S,V,L,s)=>{const d=sub(b.position,S,_c),l=d.length();if(l>L){d.scale(1/l,d);b.position.set(S.x+d.x*L,S.y+d.y*L,S.z+d.z*L);const v=(b.velocity.x-V.x)*d.x+(b.velocity.y-V.y)*d.y+(b.velocity.z-V.z)*d.z;if(v>0){b.velocity.x-=d.x*v;b.velocity.y-=d.y*v;b.velocity.z-=d.z*v}}};
    for(let i=0;i<2;i++){const g=this.grip[i],b=this.hand[i];if(g){g.b.pointToWorldFrame(g.at,b.position);b.velocity.copy(this.chest.velocity)}else lim(b,this.shoulder(i,_a),this.chest.velocity,ARM,i);lim(this.foot[i],this.hipAt(i,_a),this.hips.velocity,LEG,i)}
    // never faster than the yard can catch it
    for(const b of[this.chest,this.hips]){const v=b.velocity.length();if(v>21)b.velocity.scale(21/v,b.velocity);const a=b.angularVelocity.length();if(a>18)b.angularVelocity.scale(18/a,b.angularVelocity)}}
  /** The middle of it all. */
  mid(o){return o.set((this.chest.position.x+this.hips.position.x)/2,(this.chest.position.y+this.hips.position.y)/2,(this.chest.position.z+this.hips.position.z)/2)}
}
