'use strict';
/* The dolls and how they move. Each is twelve points tied with threads: muscles pull the points to where a standing, walking or striking doll would have them,
   and never quite manage it. Nothing here draws. */
const NP=12,HEAD=0,CHEST=1,HIP=2,EL=3,ER=4,HL=5,HR=6,KL=7,KR=8,FL=9,FR=10,TIP=11;
const REACH_X=27,REACH_Z=17;
const Ground=(()=>{const n=noise2(11),sm=(a,b,v)=>{v=clamp((v-a)/(b-a),0,1);return v*v*(3-2*v)},hill=(x,z,a,b,r,h)=>{const d=((x-a)**2+(z-b)**2)/(r*r);return d<1?h*(1-d)*(1-d):0};
  return(x,z)=>n(x*.09+9,z*.09+4)*1.5-.75+hill(x,z,-17,-9,10,2.6)+hill(x,z,18,9,10,2.6)+hill(x,z,1,15,9,1.2)+sm(21,40,Math.abs(z))*5+sm(30,50,Math.abs(x))*6})();
const Sim={buff:[{hp:1,hit:1},{hp:1,hit:1}],u:[],shots:[],pops:[],threads:[],on:false,time:0,over:0,win:-1,props:[],ev:[],
  clear(){this.u.length=this.shots.length=this.pops.length=this.threads.length=0;this.time=0;this.on=false;this.over=0;this.win=-1},
  add(kind,side,x,z){const K=UNITS[kind],s=K.s,f=side?-1:1,g=Ground(x,z),p=new Float32Array(NP*3),o={K,kind,side,x0:x,z0:z,p,q:new Float32Array(NP*3),v:new Float32Array(NP*3),hp:K.hp*this.buff[side].hp,dead:0,down:0,bal:1,yaw:side?PI/2:-PI/2,ph:Math.random()*TAU,cd:Math.random()*.7,at:-1,tgt:null,think:Math.random()*.4,flash:0,sewn:0,sew:K.sew||0,still:0,skin:Math.random()*4|0,hair:Math.random()*5|0,hits:null,cheer:0,mass:K.mass||1,wob:Math.random()*9,kills:0,pop:0};
    const S=(i,a,b,c)=>{p[i*3]=x+a*s*f;p[i*3+1]=g+b*s;p[i*3+2]=z+c*s*f};S(HEAD,0,1.9,0);S(CHEST,0,1.36,0);S(HIP,0,.86,0);S(EL,.05,1.2,-.5);S(ER,.05,1.2,.5);S(HL,.3,1,-.5);S(HR,.3,1,.5);S(KL,.04,.45,-.16);S(KR,.04,.45,.16);S(FL,0,.08,-.16);S(FR,0,.08,.16);S(TIP,.3+K.len,1.3,.4);this.u.push(o);return o},
  count(s){let n=0;for(const u of this.u)if(u.side===s&&!u.dead)n++;return n},
  cost(s){let n=0;for(const u of this.u)if(u.side===s)n+=u.K.cost;return n},
  near(u,far=1e9,f){let b=null,d=far*far;const x=u.p[HIP*3],z=u.p[HIP*3+2];for(const o of this.u){if(!f(o))continue;const a=o.p[HIP*3]-x,c=o.p[HIP*3+2]-z,e=a*a+c*c;if(e<d){d=e;b=o}}return b},
  kick(u,i,x,y,z){const k=1/u.mass,v=u.v;v[i*3]+=x*k;v[i*3+1]+=y*k;v[i*3+2]+=z*k},
  shove(u,x,y,z,part=CHEST){for(let i=0;i<TIP;i++)this.kick(u,i,x*(i===part?1.5:.62),y*(i===part?1.3:.7),z*(i===part?1.5:.62))},
  hurt(u,dmg,by,x,y,z,part){if(u.dead)return;const K=u.K;if(K.dodge&&!u.down&&Math.random()<K.dodge){this.ev.push(['miss',u.p[3],u.p[4],u.p[5]]);return}if(by&&by.K){dmg*=this.buff[by.side].hit*(by.K.rage?1+.8*(1-by.hp/by.K.hp):1);if(by.K.burn){u.burn=Math.max(u.burn||0,3);u.bd=by.K.burn;u.bb=by}}/* a button held in front takes most of it */
    if(K.block&&!u.down){const c=-Math.sin(u.yaw),d=-Math.cos(u.yaw),l=Math.hypot(x,z)||1;if(-(x*c+z*d)/l>.25){dmg*=1-K.block;x*=.5;y*=.4;z*=.5;this.ev.push(['clank',u.p[HL*3],u.p[HL*3+1],u.p[HL*3+2]])}}
    u.hp-=dmg;u.flash=1;u.still=0;this.shove(u,x,y,z,part);u.bal-=(Math.hypot(x,y,z)/u.mass)*.055+dmg/K.hp*.35;if(u.bal<.18&&!u.down)u.down=.7+Math.random()*.6;
    const q=part*3;this.ev.push(['hit',u.p[q],u.p[q+1],u.p[q+2],dmg,u]);if(u.hp<=0){u.dead=.0001;u.hp=0;if(by&&by.K)by.kills++;this.ev.push(['rip',u.p[3],u.p[4],u.p[5],dmg,u])}},
  blast(x,y,z,by,K){this.ev.push(['boom',x,y,z]);for(const u of this.u){const q=u.p,dx=q[3]-x,dy=q[4]-y+.4,dz=q[5]-z,d=Math.hypot(dx,dy,dz),R=3.7;if(d>R)continue;const k=1-d/R,f=K.push*k/(d+.2);if(u.side!==by.side&&!u.dead)this.hurt(u,K.hit*(.45+k),by,dx*f,6*k+4,dz*f,CHEST);else this.shove(u,dx*f*.6,5*k,dz*f*.6);u.still=0;if(k>.3)u.down=Math.max(u.down,.9)}},
  step(dt){const n=Math.max(1,Math.ceil(dt/.0168)),h=dt/n;for(let i=0;i<n;i++)this.tick(h)},
  tick(dt){this.time+=dt;const U=this.u;
    for(const u of U){if(u.dead){u.dead+=dt;if(u.K.rise&&!u.rose&&u.dead>2.6&&!this.over){u.rose=1;u.dead=0;u.hp=u.K.hp*.5;u.down=.5;u.still=0;u.bal=.4;u.pop=0;u.burn=0;this.ev.push(['sewn',u.p[3],u.p[4],u.p[5],0,u])}else if(u.still>1.2)continue}
      else{if(u.burn>0){u.burn-=dt;u.hp-=u.bd*dt;if(u.hp<=0)this.hurt(u,1,u.bb,0,.5,0,CHEST)}if(u.K.aura&&this.on&&!this.over){u.au=(u.au||0)-dt;if(u.au<=0){u.au=.5;for(const o of U)if(o.side===u.side&&!o.dead&&o!==u&&o.hp<o.K.hp*this.buff[o.side].hp&&Math.hypot(o.p[6]-u.p[6],o.p[8]-u.p[8])<4.5)o.hp=Math.min(o.K.hp*this.buff[o.side].hp,o.hp+u.K.aura*.5)}}}
      this.mind(u,dt);this.body(u,dt)}
    // they do not stand inside each other
    for(let i=0;i<U.length;i++){const a=U[i];if(a.still>1.2)continue;const A=a.p;for(let j=i+1;j<U.length;j++){const b=U[j],B=b.p,R=.4*(a.K.s+b.K.s)*(a.dead||b.dead?.55:1);let x=B[6]-A[6],z=B[8]-A[8];if(x>R||x<-R||z>R||z<-R)continue;for(const k of[3,6]){x=B[k]-A[k];z=B[k+2]-A[k+2];const y=(B[k+1]-A[k+1])*.6,l=Math.hypot(x,y,z);if(l<R&&l>1e-4){const w=b.mass/(a.mass+b.mass),m=(R-l)/l*.5;A[k]-=x*m*w*2*.5;A[k+2]-=z*m*w;B[k]+=x*m*(1-w);B[k+2]+=z*m*(1-w)}}}}
    this.fly(dt);
    for(let i=this.threads.length;i--;){const t=this.threads[i];t.t+=dt;if(t.t>t.l)this.threads.splice(i,1)}
    if(this.on&&!this.over){const a=this.count(0),b=this.count(1);if(!a||!b||this.time>150){this.over=.001;this.win=a&&!b?0:b&&!a?1:-1;for(const u of U)if(!u.dead){u.cheer=1+Math.random();u.at=-1}}}else if(this.over)this.over+=dt},
  mind(u,dt){const K=u.K,p=u.p,s=K.s;u.flash=Math.max(0,u.flash-dt*5);u.go=0;if(u.dead)return;if(u.down>0){u.down-=dt;if(u.down<=0){u.down=0;u.bal=.45}u.at=-1;return}u.bal=Math.min(1,u.bal+dt*.9);u.cd-=dt;
    if(!this.on)return;if(this.over){u.ph+=dt*9;return}
    u.think-=dt;if(u.think<=0||!u.tgt||u.tgt.dead&&u.job!=='sew'||u.job==='sew'&&!u.tgt.dead){u.think=.35+Math.random()*.3;u.job='';u.tgt=null;
      if(u.sew>0){const o=this.near(u,40,o=>o.side===u.side&&o.dead>.8&&o.sewn<1&&!o.K.sew&&(!o.by||o.by===u||o.by.dead));if(o){u.tgt=o;u.job='sew';o.by=u}else{const w=this.near(u,40,o=>o!==u&&o.side===u.side&&!o.dead&&!o.K.sew);if(w){u.tgt=w;u.job='follow'}}}
      if(!u.tgt)u.tgt=this.near(u,1e4,o=>o.side!==u.side&&!o.dead)}
    const T=u.tgt;if(!T)return;const x=T.p[6]-p[6],z=T.p[8]-p[8],d=Math.hypot(x,z)||.01,w=Math.atan2(-x,-z),R=(u.job==='sew'?1.9:u.job==='follow'?4:K.r*(K.shot?1:1)+(T.K.s-1)*.5);u.yaw+=turn(w-u.yaw)*Math.min(1,dt*(K.mass?3:6.5));
    if(u.at>=0){this.swing(u,T,dt,d);return}
    if(d>R*.92){u.go=Math.min(1,(d-R*.9)*1.6+.25);let gx=x/d,gz=z/d;/* round the spools */for(const o of this.props){const a=o.x-p[6],b=o.z-p[8],e=Math.hypot(a,b),r=o.r+.9*s;if(e<r+1.6&&a*gx+b*gz>0){const c=gx*b-gz*a>0?1:-1;gx+=gz*c*.9;gz-=gx*c*.9;const l=Math.hypot(gx,gz);gx/=l;gz/=l}}u.gx=gx;u.gz=gz}
    else if(u.job==='sew'){u.work=(u.work||0)+dt;if(!this.threads.some(t=>t.a===u))this.threads.push({a:u,b:T,t:0,l:.25});if(u.work>1.5){u.work=0;u.sew--;T.sewn++;T.dead=0;T.hp=T.K.hp*.6;T.down=.35;T.still=0;T.bal=.4;T.pop=0;T.by=null;u.tgt=null;this.ev.push(['sewn',T.p[3],T.p[4],T.p[5],0,T])}return}
    if(u.job!=='follow'&&d<R*1.08&&u.cd<=0&&Math.abs(turn(w-u.yaw))<.5){u.at=0;u.hits=new Set();u.let=0}},
  swing(u,T,dt,d){const K=u.K,q=K.cd<1?1.35:K.mass?.72:1;u.at+=dt*q;const a=u.at;if(a>.95){u.at=-1;u.cd=K.cd*(.8+Math.random()*.45);return}
    if(K.shot){if(a>.5&&!u.let){u.let=1;const p=u.p,i=(K.hold==='mortar'?TIP:HR)*3,g=K.shot==='bomb'?13:15,x=T.p[3]-p[i]+T.v[6]*.35,y=T.p[4]-p[i+1],z=T.p[5]-p[i+2],D=Math.hypot(x,z),t=K.shot==='bomb'?clamp(D/9,.75,1.75):clamp(D/17,.25,.85),e=D*.035;this.shots.push({k:K.shot,K,by:u,side:u.side,x:p[i],y:p[i+1],z:p[i+2],vx:(x+any(-e,e))/t,vy:y/t+g*t/2,vz:(z+any(-e,e))/t,g,t:0,r:Math.random()*6});this.ev.push([K.shot==='bomb'?'thump':'whip',p[i],p[i+1],p[i+2]]);const f=K.shot==='bomb'?7:1.5;this.kick(u,CHEST,-x/D*f,1,-z/D*f)}return}
    if(a>.36&&a<.72){const p=u.p,x=[p[HR*3],p[HR*3+1],p[HR*3+2]],y=[p[TIP*3],p[TIP*3+1],p[TIP*3+2]],fx=-Math.sin(u.yaw),fz=-Math.cos(u.yaw);for(const o of this.u){if(o.side===u.side||o.dead||u.hits.has(o))continue;if(!K.wide&&u.hits.size)break;const q=o.p,R=(.36*o.K.s+.2*K.s);let best=9,bp=CHEST;for(const c of[HEAD,CHEST,HIP,KL])for(let m=0;m<=1;m+=.25){const e=Math.hypot(q[c*3]-mix(x[0],y[0],m),(q[c*3+1]-mix(x[1],y[1],m))*.7,q[c*3+2]-mix(x[2],y[2],m))-(c===KL?-.15:0);if(e<best){best=e;bp=c===KL?HIP:c}}
        // a blow aimed at someone this close lands even if the arm wobbles past
        const dx=q[6]-p[6],dz=q[8]-p[8],l=Math.hypot(dx,dz)||1,sure=o===T&&a>.6&&l<K.r+.5+(o.K.s-1)*.5&&(dx*fx+dz*fz)/l>.6;if(best<R||sure){u.hits.add(o);const sp=Math.hypot(u.v[TIP*3],u.v[TIP*3+1],u.v[TIP*3+2]),k=clamp(.7+sp/(26*K.s),.7,1.45);this.hurt(o,K.hit*k,u,(dx/l*.75+fx*.5)*K.push*k,K.push*(.22+Math.random()*.25),(dz/l*.75+fz*.5)*K.push*k,bp)}}}},
  fly(dt){for(let i=this.shots.length;i--;){const s=this.shots[i];s.t+=dt;s.vy-=s.g*dt;s.x+=s.vx*dt;s.y+=s.vy*dt;s.z+=s.vz*dt;s.r+=dt*12;let hit=null,part=CHEST;for(const u of this.u){if(u.side===s.side||u.dead)continue;for(const c of[HEAD,CHEST,HIP]){const q=c*3,e=Math.hypot(u.p[q]-s.x,u.p[q+1]-s.y,u.p[q+2]-s.z);if(e<(s.k==='bomb'?.62:.45)*u.K.s){hit=u;part=c;break}}if(hit)break}
      const g=s.y<Ground(s.x,s.z)+.1;if(!hit&&!g&&s.t<6)continue;if(s.k==='bomb')this.blast(s.x,s.y+.1,s.z,s.by,s.K);else if(hit){const l=Math.hypot(s.vx,s.vz)||1;this.hurt(hit,s.K.hit*(part===HEAD?1.5:1),s.by,s.vx/l*s.K.push,1.5,s.vz/l*s.K.push,part)}else this.ev.push(['tick',s.x,s.y,s.z]);this.shots.splice(i,1)}},
  body(u,dt){const K=u.K,s=K.s,p=u.p,q=u.q,v=u.v,y=u.yaw,fx=-Math.sin(y),fz=-Math.cos(y),rx=-fz,rz=fx,up=!u.dead&&!u.down,B=up?u.bal:0,g=Ground(p[6],p[8]);
    for(let i=0;i<NP;i++)v[i*3+1]-=(i===TIP?9:17)*dt;
    // to where point i should be: k how hard, c how much it is slowed
    const pull=(i,x,Y,z,k,c)=>{const a=i*3,e=1-Math.exp(-c*dt);k*=B*dt;v[a]+=(x-p[a])*k-v[a]*e*B;v[a+1]+=(Y-p[a+1])*k-v[a+1]*e*B;v[a+2]+=(z-p[a+2])*k-v[a+2]*e*B};
    if(up){const go=u.go||0,sp=K.v*go,W=this.time*1.0+u.wob,ch=u.cheer&&this.over;if(go)u.ph+=dt*sp*3.1/s;
      if(go){for(const i of[HEAD,CHEST,HIP,FL,FR,KL,KR]){const a=i*3,k=1-Math.exp(-dt*(i>6?3:7));v[a]+=(u.gx*sp-v[a])*k*B;v[a+2]+=(u.gz*sp-v[a+2])*k*B}}
      else for(const i of[CHEST,HIP]){const a=i*3,k=1-Math.exp(-dt*5);v[a]-=v[a]*k*B;v[a+2]-=v[a+2]*k*B}
      const bob=Math.abs(Math.sin(u.ph))*.1*go,jump=ch?Math.max(0,Math.sin(u.ph+u.wob))*.55:0,sway=Math.sin(u.ph)*.16*go+Math.sin(W*1.7)*.03,cx=p[6],cz=p[8],lean=go*.22+(u.at>.36&&u.at<.8?.34:u.at>=0?-.16:0);
      const hy=g+(.84+bob+jump)*s;v[7]+=((hy-p[7])*190-v[7]*13)*B*dt;
      pull(CHEST,cx+(fx*lean+rx*sway)*s,p[7]+.5*s,cz+(fz*lean+rz*sway)*s,150,7);
      pull(HEAD,p[3]+(fx*(lean*.5+.02)-rx*sway*1.6)*s,p[4]+.55*s,p[5]+(fz*(lean*.5+.02)-rz*sway*1.6)*s,85,3.6);
      for(const[f,k,S,o]of[[FL,KL,-1,0],[FR,KR,1,PI]]){const a=u.ph+o,st=Math.cos(a)*.42*go,li=Math.max(0,Math.sin(a))*.34*go+jump*.8,X=cx+(rx*S*.17+fx*st)*s,Z=cz+(rz*S*.17+fz*st)*s;pull(f,X,Ground(X,Z)+(.09+li)*s,Z,420,16);pull(k,(X+cx)/2+fx*.2*s,g+(.46+li*.7)*s,(Z+cz)/2+fz*.2*s,60,5)}
      this.arms(u,fx,fz,rx,rz,pull,ch)}
    const drag=Math.exp(-dt*(u.dead?1.1:.55));for(let i=0;i<NP*3;i++){v[i]*=drag;if(v[i]>34)v[i]=34;else if(v[i]<-34)v[i]=-34;q[i]=p[i];p[i]+=v[i]*dt}
    // the threads
    const L=(a,b,d,wa,wb,only)=>{a*=3;b*=3;const x=p[b]-p[a],Y=p[b+1]-p[a+1],z=p[b+2]-p[a+2],l=Math.sqrt(x*x+Y*Y+z*z)||1e-5;if(only&&l<d)return;const m=(l-d)/l/(wa+wb);p[a]+=x*m*wa;p[a+1]+=Y*m*wa;p[a+2]+=z*m*wa;p[b]-=x*m*wb;p[b+1]-=Y*m*wb;p[b+2]-=z*m*wb};
    for(let k=0;k<4;k++){L(CHEST,HIP,.5*s,1,1);L(HEAD,CHEST,.54*s,1,.7);L(CHEST,EL,.44*s,.35,1);L(CHEST,ER,.44*s,.35,1);L(EL,HL,.38*s,.7,1);L(ER,HR,.38*s,.7,1);L(HIP,KL,.44*s,.3,1);L(HIP,KR,.44*s,.3,1);L(KL,FL,.4*s,.7,1);L(KR,FR,.4*s,.7,1);L(HR,TIP,K.len,.35,1);
      if(K.hold==='two'||K.hold==='mortar'||K.hold==='pike'){/* the other hand holds on */const a=HL*3,b=HR*3,c=TIP*3,m=K.hold==='two'?.12:K.hold==='pike'?.28:.5,e=.45;for(let j=0;j<3;j++)p[a+j]+=(mix(p[b+j],p[c+j],m)-p[a+j])*e*(up?1:0)}
      L(HEAD,HIP,.86*s,1,1,false);/* arms and legs stay out of the belly */for(const[a,b,d]of[[EL,ER,.62],[HL,HIP,.3],[HR,HIP,.3],[FL,FR,.24],[KL,KR,.24]]){const A=a*3,Bb=b*3;if(Math.hypot(p[A]-p[Bb],p[A+1]-p[Bb+1],p[A+2]-p[Bb+2])<d*s)L(a,b,d*s,1,1)}}
    let mv=0;for(let i=0;i<NP;i++){const a=i*3,r=(i===HEAD?.3:i===CHEST?.25:i===HIP?.22:i===TIP?.06:.09)*s,h=Ground(p[a],p[a+2])+r;for(const o of this.props){const x=p[a]-o.x,z=p[a+2]-o.z,l=Math.hypot(x,z);if(l<o.r+r&&p[a+1]<h+o.h){p[a]=o.x+x/l*(o.r+r);p[a+2]=o.z+z/l*(o.r+r)}}
      p[a]=clamp(p[a],-REACH_X-6,REACH_X+6);p[a+2]=clamp(p[a+2],-REACH_Z-5,REACH_Z+5);let low=0;if(p[a+1]<h){p[a+1]=h;low=1}for(let j=0;j<3;j++)v[a+j]=(p[a+j]-q[a+j])/dt;if(low){const f=Math.exp(-dt*(up&&i>8?9:11));v[a]*=f;v[a+2]*=f;if(v[a+1]<0)v[a+1]=0}mv+=Math.abs(v[a])+Math.abs(v[a+1])+Math.abs(v[a+2])}
    if(u.dead)u.still=mv<4*s||u.dead>6?u.still+dt:0},
  arms(u,fx,fz,rx,rz,pull,ch){const K=u.K,s=K.s,p=u.p,a=u.at,cx=p[3],cy=p[4],cz=p[5],len=K.len,
    // places told as forward, up, to the right of the chest
    P=(i,f,y,r,k,c)=>pull(i,cx+(fx*f+rx*r)*s,cy+y*s,cz+(fz*f+rz*r)*s,k,c),T=(f,y,r,k,c)=>{const l=Math.hypot(f,y,r),h=HR*3;pull(TIP,p[h]+(fx*f+rx*r)/l*len,p[h+1]+y/l*len,p[h+2]+(fz*f+rz*r)/l*len,k,c)};
    if(ch){const w=Math.sin(u.ph*1.3)*.2;P(HL,.1,.85,-.35+w,150,7);P(HR,.1,.85,.35+w,150,7);T(0,1,w,120,6);return}
    const up=a>=0&&a<.38,hit=a>=.38&&a<.68,w=Math.sin(u.ph)*.3*(u.go||0);
    switch(K.hold){
      case'fist':{const l=u.fist=up&&a<.05?!u.fist:u.fist;/* a punch comes from alternating sides, both hands count as the right one's line */P(HL,hit?.72:up?-.1:.3+w,hit?.1:up?.15:-.1,-.3,hit?420:130,hit?6:8);P(HR,hit?.85:up?-.35:.3-w,hit?.12:up?.25:-.1,hit?.05:.38,hit?520:130,hit?5:8);T(1,.1,0,90,6);break}
      case'pike':P(HR,hit?.62:up?-.28:.12,hit?-.05:-.12,.28,hit?520:150,hit?6:9);T(1,hit?-.06:u.go?.35:.12,-.06,hit?300:150,9);break;
      case'shield':P(HL,hit?.3:.5,.02,-.08,200,10);P(HR,hit?.75:up?-.3:.1,hit?0:.1,.4,hit?480:130,hit?6:8);T(1,hit?-.05:.5,-.1,hit?260:120,8);break;
      case'two':{const big=K.mass?1:0;if(up){P(HR,-.05,.45,.5,220,9);T(-.7,.55,.8,190,7)}else if(hit){const m=(a-.38)/.3,ang=mix(1.5,-1.3,m);P(HR,.55*Math.cos(ang*.5),mix(.35,-.2,m),.5*Math.sin(ang*.7),430,7);T(Math.cos(ang),big?mix(.35,-.5,m):mix(.3,-.25,m),Math.sin(ang),big?560:640,5)}else{P(HR,.3,-.05,.25+w*.3,150,9);T(.55,.9,.25,110,7)}break}
      case'throw':P(HL,hit?-.1:up?.5:.2+w,up?.25:-.1,-.35,140,8);P(HR,hit?.75:up?-.45:.2-w,hit?.35:up?.45:-.15,.3,hit?560:160,hit?5:8);T(hit?1:-.3,hit?.1:up?-.6:-1,0,90,5);break;
      case'mortar':P(HR,a>.5&&a<.7?-.05:.22,-.12,.2,220,10);T(1,.95,0,260,12);break;
      case'wand':P(HL,.3+w,-.05,-.35,120,8);P(HR,hit?.7:u.job==='sew'&&!u.go?.5+Math.sin(this.time*16)*.15:.3-w,hit?.05:.2,.25,hit?420:170,7);T(1,.5,0,130,7);break}}
};
