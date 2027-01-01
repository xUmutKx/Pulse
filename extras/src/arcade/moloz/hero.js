/* Load Bearing: you. A round post 1.75 m tall that walks, climbs low steps, swims, rides, and is hurt by what it should not stand beside. */
'use strict';
const HR=2.3,HT=14,HC=8;
class Hero{
  constructor(G,x,y,z,yaw=0){this.G=G;this.x=x;this.y=y;this.z=z;this.vx=this.vy=this.vz=0;this.yaw=yaw;this.pitch=0;this.h=HT;this.ground=false;this.hp=100;this.car=null;this.step=0;this.bob=0;this.hurtT=0;this.air=0;this.lookH=0;this.wet=false;this.on=null;this.god=false;this.camD=46;this.dead=false}
  dir(){const c=Math.cos(this.pitch);return[Math.sin(this.yaw)*c,Math.sin(this.pitch),-Math.cos(this.yaw)*c]}
  right(){return[Math.cos(this.yaw),0,Math.sin(this.yaw)]}
  eye(){if(this.car){const c=this.G.cam;return c?c.slice():[this.x,this.y+12,this.z]}return[this.x,this.y+this.h-1.4+this.lookH,this.z]}
  /** Is the post free here? */
  free(x,y,z,h=this.h){const w=this.G.sim.w,x0=Math.floor(x-HR),x1=Math.floor(x+HR),z0=Math.floor(z-HR),z1=Math.floor(z+HR),y0=Math.floor(y+.01),y1=Math.floor(y+h);if(x<HR||z<HR||x>w.W-HR||z>w.D-HR)return false;for(let b=y0;b<=y1;b++){if(b<1)return false;if(b>=w.H)break;for(let c=z0;c<=z1;c++)for(let a=x0;a<=x1;a++){const m=w.v[a+c*w.W+b*w.WD];if(!m||m===MAT.leaf||m===MAT.leafdark||m===MAT.leafgold||m===MAT.leafpink)continue;const dx=clamp(x,a,a+1)-x,dz=clamp(z,c,c+1)-z;if(dx*dx+dz*dz<HR*HR)return false}}
    const q=this.thing(x,y,z,h);if(q){this.hit=q;return false}return true}
  /** A loose thing in the way. */
  thing(x,y,z,h){for(const b of this.G.sim.p.list){if(b===this.skip||b.ghost||b.lo[0]>x+HR||b.hi[0]<x-HR||b.lo[2]>z+HR||b.hi[2]<z-HR||b.lo[1]>y+h||b.hi[1]<y)continue;if(b.hold===2&&!b.pts){/* not awake yet: still where it stood */}for(let k=0;k<5;k++){const Y=y+.3+k*(h-.5)/4;for(let i=0;i<9;i++){const a=i*TAU/8,r=i===8?0:HR*.96,c=b.in(x+Math.cos(a)*r,Y,z+Math.sin(a)*r);if(b.get(Math.floor(c[0]),Math.floor(c[1]),Math.floor(c[2])))return b}}}return null}
  walk(dt,c){const G=this.G,S=G.sim,w=S.w;this.hurtT-=dt;if(this.hp<100&&this.hurtT<-4)this.hp=Math.min(100,this.hp+dt*14);
    if(this.car){const b=this.car.b;if(b.gone){this.leave(true);return}this.x=b.px;this.y=b.py;this.z=b.pz;return}
    const want=c.crouch?HC:HT;if(want<this.h)this.h=Math.max(want,this.h-dt*50);else if(want>this.h&&this.free(this.x,this.y,this.z,Math.min(want,this.h+dt*40)))this.h=Math.min(want,this.h+dt*40);
    const wl=S.p.water,deep=wl>0?wl-this.y:0;this.wet=deep>8;const sp=(c.run?54:34)*(this.h<12?.5:1)*(this.wet?.55:1)*(G.fast||1),f=[Math.sin(this.yaw),-Math.cos(this.yaw)],r=[Math.cos(this.yaw),Math.sin(this.yaw)];let mx=f[0]*c.y+r[0]*c.x,mz=f[1]*c.y+r[1]*c.x;const l=Math.hypot(mx,mz);if(l>1){mx/=l;mz/=l}const a=Math.min(1,dt*(this.ground?13:this.wet?5:3.2));if(this.ground||this.wet||l>.1){this.vx+=(mx*sp-this.vx)*a;this.vz+=(mz*sp-this.vz)*a}
    if(this.fly){this.vy+=((c.jump?60:c.crouch?-60:0)-this.vy)*Math.min(1,dt*8)}else if(this.wet){this.vy+=(clamp((deep-10)*4,-20,26)+(c.jump?18:0)-this.vy)*Math.min(1,dt*3)}else{this.vy-=GRAV*dt;if(c.jump&&this.ground&&this.h>11){this.vy=34;this.ground=false;G.fx.say('step',this.x,this.y,this.z,.4,1.4)}}
    const vx=this.vx+(this.on&&this.ground?this.on.vx:0),vz=this.vz+(this.on&&this.ground?this.on.vz:0);
    // stuck inside something: up and out
    if(!this.free(this.x,this.y,this.z)){let out=false;for(let k=1;k<12&&!out;k++)for(const[a,b,e]of[[0,1,0],[1,.3,0],[-1,.3,0],[0,.3,1],[0,.3,-1]])if(this.free(this.x+a*k*.8,this.y+b*k*.8,this.z+e*k*.8)){this.x+=a*k*.8;this.y+=b*k*.8;this.z+=e*k*.8;out=true;break}if(!out){this.y+=dt*40;this.vy=0}}
    this.go(vx*dt,0);this.go(0,vz*dt);
    // up and down
    const was=this.vy,dy=this.vy*dt;let n=Math.max(1,Math.ceil(Math.abs(dy)/.45)),d=dy/n,g=false;this.on=null;for(let i=0;i<n;i++){this.hit=null;if(this.free(this.x,this.y+d,this.z))this.y+=d;else{if(d<0){g=true;this.y=this.hit?this.y:Math.max(Math.ceil(this.y+d-.001)>this.y?this.y:Math.ceil(this.y+d-.001),this.y+d);this.on=this.hit}this.vy=0;break}}
    if(g&&!this.ground){if(was<-66&&!this.wet)this.harm((-was-62)*1.05,'fall');if(was<-16){G.fx.say('land',this.x,this.y,this.z,clamp(-was/90,.15,.8));this.lookH=-Math.min(2.6,-was*.03)}}this.ground=g;this.lookH+=(0-this.lookH)*Math.min(1,dt*9);
    const m=Math.hypot(this.vx,this.vz);if(g&&m>6){this.step+=m*dt;this.bob=Math.min(1,this.bob+dt*5);if(this.step>17){this.step=0;const q=w.get(Math.floor(this.x),Math.floor(this.y-.5),Math.floor(this.z));G.fx.say(q&&FLAG[q]&F_BURN?'stepw':FLAG[q]&F_METAL?'stepm':'step',this.x,this.y,this.z,c.run?.34:.2,rr(.9,1.1))}}else this.bob=Math.max(0,this.bob-dt*5)}
  /** Sideways, over low steps. */
  go(dx,dz){const n=Math.max(1,Math.ceil(Math.max(Math.abs(dx),Math.abs(dz))/.8));dx/=n;dz/=n;for(let i=0;i<n;i++){this.hit=null;if(this.free(this.x+dx,this.y,this.z+dz)){this.x+=dx;this.z+=dz;/* down steps without leaving the ground */if(this.ground&&this.vy<=0){for(let k=.5;k<=3.2;k+=.5){if(!this.free(this.x,this.y-k,this.z)){if(k>.5&&k<3.3)this.y-=k-.5;break}}}continue}const b=this.hit;if(b&&!b.hold&&!b.asleep||b&&!b.hold){const J=Math.min(b.m*22,26000);if(b.m<30000)b.push(Math.sign(dx)*Math.min(1,Math.abs(dx)*3)*J*.3,0,Math.sign(dz)*Math.min(1,Math.abs(dz)*3)*J*.3,this.x+dx*2,this.y+8,this.z+dz*2)}
      let up=false;if(this.ground||this.wet)for(let s=.6;s<=(this.wet?9:3.7);s+=.5)if(this.free(this.x+dx*1.2,this.y+s,this.z+dz*1.2)&&this.free(this.x,this.y+s,this.z)){this.y+=s;this.x+=dx;this.z+=dz;up=true;break}if(!up){if(dx)this.vx*=.3;if(dz)this.vz*=.3;break}}}
  harm(n,why){if(this.god||this.dead||this.G.over)return;n*=this.G.hurtMul||1;if(n<1)return;this.hp-=n;this.hurtT=0;this.why=why;this.G.fx.say('hurt',...this.eye(),clamp(n/40,.2,.9),1,.25);this.G.fx.shake=Math.max(this.G.fx.shake,Math.min(1,n/40));if(this.hp<=0){this.hp=0;this.dead=true;if(this.car)this.leave(true);this.G.fell&&this.G.fell(why)}}
  ride(c){this.car=c;this.skip=c.b;this.G.fx.say('door',this.x,this.y,this.z,.6);const f=c.fwd();this.yaw=Math.atan2(f[0],-f[2]);this.pitch=-.18;this.cy=this.yaw}
  leave(hard){const c=this.car;this.car=null;this.skip=null;if(!c)return;const b=c.b,s=b.dir(0,0,1),W=b.sz/2+4;this.h=HT;let ok=false;for(const[k,u]of[[W,2],[-W,2],[W+4,6],[-W-4,6],[0,b.sy+2],[W+10,10],[0,b.sy+10]]){const x=b.px+s[0]*k,z=b.pz+s[2]*k,y=(u>b.sy?b.hi[1]:b.lo[1])+u;if(this.free(x,y,z)){this.x=x;this.y=y;this.z=z;ok=true;break}}if(!ok){this.x=b.px;this.y=b.hi[1]+2;this.z=b.pz}this.vx=b.vx;this.vy=Math.max(0,b.vy);this.vz=b.vz;this.pitch=0;if(!hard)this.G.fx.say('door',this.x,this.y,this.z,.6,.9)}
  /** Where the picture is taken from. */
  view(dt){const G=this.G;if(this.car){const c=this.car,b=c.b,d=this.dir(),s=c.k.seat,R=Math.max(40,b.sx*1.05)*(G.camFar||1),p=[b.px,b.py+(c.k.ball?30:s[1]*.55+4),b.pz],h=G.sim.w.ray(p[0],p[1],p[2],-d[0],-d[1],-d[2],R,F_GLASS),L=Math.max(9,(h?h.t-2:R));this.camD+=(L-this.camD)*Math.min(1,dt*(L<this.camD?16:3));G.cam=[p[0]-d[0]*this.camD,Math.max(2,p[1]-d[1]*this.camD),p[2]-d[2]*this.camD];return G.cam}const e=this.eye(),k=this.bob*Math.min(1,Math.hypot(this.vx,this.vz)/34),a=this.step/17*Math.PI;e[1]+=Math.abs(Math.sin(a))*.5*k*(G.calm?0:1);G.cam=null;return e}
}
if(typeof module!=='undefined')module.exports=0;
