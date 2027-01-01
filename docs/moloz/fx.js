/* Load Bearing: dust, chips, sparks, flames and smoke, and which sound belongs to what. */
'use strict';
const CUBN=1900,PUFN=700;
class Fx{
  constructor(w,snd){this.w=w;this.snd=snd||NOFX;this.c=new Float32Array(CUBN*16);this.ci=0;this.p=new Float32Array(PUFN*18);this.pi=0;this.shake=0;this.flash=[];this.lines=[];this.amount=1;this.lastS={};this.eye=[0,0,0];this.time=0}
  say(n,x,y,z,v=1,p=1,gap=.05){const t=this.time;if(t-(this.lastS[n]||-9)<gap)return;this.lastS[n]=t;this.snd.at(n,x,y,z,v,p)}
  /* a small cube: pos3 vel3 rot3 spin3 size life mat glow */
  cube(x,y,z,vx,vy,vz,m,s=1,life=3){const o=this.ci*16,c=this.c;this.ci=(this.ci+1)%CUBN;c[o]=x;c[o+1]=y;c[o+2]=z;c[o+3]=vx;c[o+4]=vy;c[o+5]=vz;c[o+6]=rnd()*6;c[o+7]=rnd()*6;c[o+8]=rnd()*6;c[o+9]=rr(-9,9);c[o+10]=rr(-9,9);c[o+11]=s;c[o+12]=life;c[o+13]=m;c[o+14]=rnd();c[o+15]=0}
  /* a puff: pos3 vel3 size grow life max r g b a kind seed drag rise */
  puff(x,y,z,vx,vy,vz,s,gr,life,r,g,b,a,kind=0,drag=2,rise=0){const o=this.pi*18,p=this.p;this.pi=(this.pi+1)%PUFN;p.set([x,y,z,vx,vy,vz,s,gr,life,life,r,g,b,a,kind,rnd(),drag,rise],o)}
  line(a,b,w,c,life){this.lines.push({a,b,w,c,t:life,l:life})}
  far(x,y,z){return Math.hypot(x-this.eye[0],y-this.eye[1],z-this.eye[2])}
  dust(x,y,z,s,n=4,m=0){const c=m?matRGB(m):[170,160,145];n=Math.ceil(n*this.amount);for(let i=0;i<n;i++)this.puff(x+rr(-s,s)*.6,y+rr(-s,s)*.4,z+rr(-s,s)*.6,rr(-1,1)*s*1.5,rr(0,1)*s*.8,rr(-1,1)*s*1.5,s*rr(.5,.9),s*rr(.5,1),rr(1.2,2.8),c[0]/255*.85+.1,c[1]/255*.85+.1,c[2]/255*.85+.1,rr(.25,.5),0,1.6,1)}
  chip(x,y,z,m,v=10){this.cube(x,y,z,rr(-v,v),rr(-v*.3,v),rr(-v,v),m,rr(.5,1),rr(1.5,3.5))}
  broke(h,x,y,z,m,o){const n=Math.min(h.some.length/4,Math.ceil((o.blast?70:o.hit?14:34)*this.amount)),s=h.some,d=o.dir,f=o.blast?46:o.hit?9:14,tot=s.length/4;for(let i=0;i<n;i++){const k=Math.floor(i*tot/n)*4,X=s[k]+.5,Y=s[k+1]+.5,Z=s[k+2]+.5;let vx=X-x,vy=Y-y,vz=Z-z;const l=Math.hypot(vx,vy,vz)||1,q=f*rr(.3,1.2);vx=vx/l*q+(d?-d[0]*f*.6:0);vy=vy/l*q+f*.35+(d?-d[1]*f*.6:0);vz=vz/l*q+(d?-d[2]*f*.6:0);this.cube(X,Y,Z,vx+rr(-3,3),vy,vz+rr(-3,3),s[k+3],rr(.6,1.05),rr(1.6,4.5))}
    const F=FLAG[m],r=Math.cbrt(h.n);if(!(F&F_GLASS)&&!(F&F_METAL)&&r>1.5)this.dust(x,y,z,clamp(r*.8,1.5,11),clamp(r*.7,1,7),m);if(F&F_METAL||o.spark)this.sparks(x,y,z,Math.min(14,4+h.n*.2),o.dir);if(h.by[MAT.paper]||h.by[MAT.books])for(let i=0;i<5;i++)this.cube(x,y,z,rr(-9,9),rr(4,16),rr(-9,9),MAT.paper,1.3,6);
    const v=clamp(r/7,.12,1);if(h.w>0){let gl=0;for(const k in h.by)if(FLAG[k]&F_GLASS&&!(FLAG[k]&F_LAND))gl+=h.by[k];if(gl>2)this.say('glass',x,y,z,clamp(gl/40,.25,1),rr(.85,1.2),.07)}if(!(F&F_GLASS))this.say(SOUNDOF(m),x,y,z,v,rr(.85,1.15)*(1.25-v*.4),o.hit?.09:.04)}
  crumbs(l,b){for(let i=0;i<l.length;i+=4){if(i>120)break;this.cube(l[i],l[i+1],l[i+2],(b?b.vx:0)+rr(-3,3),(b?b.vy:0)+rr(-1,3),(b?b.vz:0)+rr(-3,3),l[i+3],1,rr(2,5))}}
  sparks(x,y,z,n,d){n*=this.amount;for(let i=0;i<n;i++)this.puff(x,y,z,rr(-26,26)-(d?d[0]*22:0),rr(-6,34)-(d?d[1]*22:0),rr(-26,26)-(d?d[2]*22:0),.13,0,rr(.15,.55),1,.72,.3,1,2,.6,-70)}
  flame(x,y,z,k=1){this.puff(x,y,z,rr(-2,2),rr(7,15),rr(-2,2),rr(1.8,3.2)*k,-.8,rr(.35,.7),1,.48,.13,.55,1,1,6);if(rnd()<.35*this.amount)this.puff(x,y+3,z,rr(-2,2),rr(7,13),rr(-2,2),rr(2,4)*k,3.4,rr(1.6,3),.13,.12,.12,.4,0,.8,5);if(rnd()<.06)this.puff(x,y,z,rr(-5,5),rr(10,24),rr(-5,5),.12,0,rr(.5,1.2),1,.6,.2,1,2,.8,-10)}
  blast(x,y,z,k){const n=this.amount,d=this.far(x,y,z);this.shake=Math.min(2.2,this.shake+2.4*k/(1+d*d*.00022));this.flash.push({x,y,z,r:95*k+30,c:[9,5.4,2.4],t:.28,l:.28});for(let i=0;i<9*n;i++)this.puff(x+rr(-4,4)*k,y+rr(-3,5)*k,z+rr(-4,4)*k,rr(-26,26)*k,rr(-6,30)*k,rr(-26,26)*k,rr(5,10)*k,14*k,rr(.2,.5),1,rr(.4,.65),.15,.8,1,4,0);
    for(let i=0;i<16*n;i++){const a=rnd()*TAU,q=rr(10,46)*k,c=rr(.2,.42);this.puff(x+Math.cos(a)*5*k,y+rr(-2,6)*k,z+Math.sin(a)*5*k,Math.cos(a)*q,rr(2,26)*k,Math.sin(a)*q,rr(5,9)*k,rr(5,9)*k,rr(1.6,4.4),c,c*.95,c*.88,rr(.35,.6),0,2.4,3)}this.sparks(x,y,z,22*k);this.say(k>.8?'boom':'boomS',x,y,z,clamp(.5+k*.5,.4,1),rr(.85,1.1)/Math.sqrt(Math.max(.5,k)),.06)}
  crash(x,y,z,s){const k=clamp(s/40,.15,1.3),d=this.far(x,y,z);this.shake=Math.min(1.8,this.shake+k*1.5/(1+d*d*.0002));this.dust(x,y+3,z,clamp(s*.28,3,15),8+k*9);this.say('crash',x,y,z,clamp(k,.3,1),rr(.7,1)/Math.sqrt(k+.3),.16)}
  giveWay(x,y,z,N){this.say('giveway',x,y,z,1,rr(.8,1),.3);this.shake=Math.min(1.5,this.shake+.5);this.dust(x,y,z,9,8)}
  groan(x,y,z,k){this.say('groan',x,y,z,k,rr(.7,1.1),1.4);for(let i=0;i<4;i++)this.chip(x+rr(-20,20),y+rr(4,20),z+rr(-20,20),MAT.plaster,2)}
  thud(x,y,z,E,b,m){const k=clamp(Math.log10(E/900)*.28,.05,1),d=this.far(x,y,z);if(d>420)return;const t=b&&b.flags&F_METAL&&b.n<9000?'clang':b&&b.flags&F_BURN?'knock':'thud';this.say(t,x,y,z,k,rr(.8,1.2)*clamp(1.5-Math.log10((b?b.n:100)+10)*.18,.45,1.4),.05);if(E>3e4)this.dust(x,y,z,clamp(Math.cbrt(E)*.05,1,7),2,m);if(t==='clang'&&E>8e3)this.sparks(x,y,z,4)}
  tick(dt){this.time+=dt;this.beat=(this.beat||0)+1;const c=this.c,w=this.w,v=w.v,W=w.W,H=w.H,D=w.D,WD=w.WD;for(let o=0;o<c.length;o+=16){if(c[o+12]<=0)continue;if(c[o+15]>.5){/* crumbs lie about for a good while */c[o+12]-=dt*.07;if((o>>4)%30===this.beat%30&&!v[Math.floor(c[o])+Math.floor(c[o+2])*W+Math.max(0,Math.floor(c[o+1]-c[o+11]*.5-.4))*WD])c[o+15]=0;continue}c[o+12]-=dt;c[o+4]-=GRAV*dt;const dr=c[o+13]===MAT.paper?.9:.995;c[o+3]*=dr;c[o+5]*=dr;if(dr<.95)c[o+4]*=.92;let nx=c[o]+c[o+3]*dt,ny=c[o+1]+c[o+4]*dt,nz=c[o+2]+c[o+5]*dt;const ix=Math.floor(nx),iy=Math.floor(ny-c[o+11]*.4),iz=Math.floor(nz);if(iy<0){c[o+12]=0;continue}
        if(ix>=0&&iz>=0&&ix<W&&iz<D&&iy<H&&v[ix+iz*W+iy*WD]){const oy=Math.floor(c[o+1]-c[o+11]*.4),f=oy!==iy;if(f){c[o+4]*=-.3;c[o+3]*=.6;c[o+5]*=.6;ny=c[o+1];c[o+9]*=.5;c[o+10]*=.5;if(Math.abs(c[o+4])<4){c[o+15]=1;c[o+6]=c[o+8]=0;c[o+1]=iy+1+c[o+11]*.5;continue}}else{c[o+3]*=-.35;c[o+5]*=-.35;nx=c[o];nz=c[o+2]}}
        c[o]=nx;c[o+1]=ny;c[o+2]=nz;c[o+6]+=c[o+9]*dt;c[o+7]+=c[o+10]*dt}
    const p=this.p;for(let o=0;o<p.length;o+=18){if(p[o+8]<=0)continue;p[o+8]-=dt;const d=Math.exp(-p[o+16]*dt);p[o+3]*=d;p[o+4]=p[o+4]*d+p[o+17]*dt;p[o+5]*=d;p[o]+=p[o+3]*dt;p[o+1]+=p[o+4]*dt;p[o+2]+=p[o+5]*dt;p[o+6]=Math.max(.05,p[o+6]+p[o+7]*dt)}
    for(const l of[this.flash,this.lines])for(let i=l.length-1;i>=0;i--)if((l[i].t-=dt)<=0)l.splice(i,1);this.shake=Math.max(0,this.shake-dt*2.4*(1+this.shake))}
  draw(g){const c=this.c;for(let o=0;o<c.length;o+=16){if(c[o+12]<=0)continue;const m=c[o+13],q=ML[m].c[c[o+14]<.3?1:c[o+14]<.75?0:2],s=c[o+11]*Math.min(1,c[o+12]*(c[o+15]>.5?8:2));g.cube(c[o],c[o+1],c[o+2],s,q[0]/255,q[1]/255,q[2]/255,GLOW[m]/255,c[o+6],c[o+7],c[o+8])}
    const e=this.eye,p=this.p,L=ORD;L.length=0;for(let o=0;o<p.length;o+=18)if(p[o+8]>0){p[o+15]=p[o+15];L.push(o)}const d=o=>(p[o]-e[0])**2+(p[o+1]-e[1])**2+(p[o+2]-e[2])**2;L.sort((a,b)=>d(b)-d(a));for(const o of L){const k=p[o+14],q=p[o+8]/p[o+9],a=p[o+13]*(k===0?Math.min(1,q*1.6)*Math.min(1,(1-q)*9+.25):Math.min(1,q*2));if(k===2)g.puff(p[o],p[o+1],p[o+2],p[o+6],p[o+10],p[o+11],p[o+12],a,2,p[o+3]*.03,p[o+4]*.03,p[o+5]*.03);else g.puff(p[o],p[o+1],p[o+2],p[o+6],p[o+10],p[o+11],p[o+12],a,k,p[o+15]*6.3+this.time*(p[o+15]-.5)*.5,p[o+15],0)}
    for(const l of this.lines){const q=l.t/l.l;g.puff(l.a[0],l.a[1],l.a[2],l.w*(l.keep?1:q),l.c[0],l.c[1],l.c[2],q,2,l.b[0]-l.a[0],l.b[1]-l.a[1],l.b[2]-l.a[2])}}
  lights(){return this.flash.map(f=>({x:f.x,y:f.y,z:f.z,r:f.r,c:f.c.map(v=>v*f.t/f.l)}))}
}
const ORD=[];
const SOUNDOF=m=>{const f=FLAG[m],h=HARD[m];return f&F_GLASS?'glass':f&F_METAL?'clang':f&F_LAND?'dig':f&F_SOFT?'soft':h===2?'wood':h===1?'plaster':'stone'};
if(typeof module!=='undefined')module.exports=0;
