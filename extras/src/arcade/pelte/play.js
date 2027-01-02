'use strict';
/* The rules of the pasture: things that roll and hop, hunger, the bellows, pens, beds, the trader. Nothing here draws or needs a page. */
const G={o:[],p:null,t:0,on:false,held:null,pull:0,push:0,cd:0,zone:'',hail:null,near:null,ev:[],hint:0};
const say=(s,k)=>G.ev.push(['say',s,k]),snd=(n,x,y,z,v=1)=>G.ev.push(['snd',n,x,y,z,v]);
const RAD={s:.56,f:.21,b:.17};
const make=(tt,k,x,y,z,o={})=>{const e={t:tt,k,k2:-1,x,y,z,vx:0,vy:0,vz:0,r:RAD[tt],yaw:any(0,TAU),sq:0,sv:0,age:0,rest:0,pen:-1,ph:any(0,9),sp:0,...o};if(tt==='s'){e.hun=o.hun??any(.15,.7);e.wait=any(.4,3);e.mood=0;e.eat=0;e.bl=any(0,4);e.home=o.home||null;e.r=.56*(o.sz||(e.sz=any(.9,1.12)))}G.o.push(e);return e};
const inPlot=(x,z,m=4.25)=>{for(let i=0;i<PLOTS.length;i++)if(Math.abs(x-PLOTS[i][0])<m&&Math.abs(z-PLOTS[i][1])<m)return i;return-1};
const penH=i=>S.plots[i]&&S.plots[i].k==='pen'?(S.plots[i].tall?2.4:1.25):0;
const FL=4.2,isNight=()=>S.tod<.235||S.tod>.79;
const ZC={meadow:[0,-4,22],wood:[-60,-5,24],terrace:[66,-8,20],tarn:[-5,-62,34],night:[0,-10,46],dunes:[76,-76,24],bloom:[-78,74,24],frost:[-76,-78,24],stones:[78,74,24]},ZK={dunes:[3,0],bloom:[2,0],frost:[4,1],stones:[3,4]};
function newPlayer(){return{x:0,y:FL,z:58,vx:0,vy:0,vz:0,yaw:0,pitch:-.05,gr:true,st:1,bob:0,step:0}}
function begin(s){S=s||FRESH();G.o=[];G.t=0;G.ev=[];G.pull=0;G.cd=0;for(const q of W.spots){q.o=null;q.next=0}for(const p of S.plots)if(p&&p.k==='bed')for(const c of p.g||[])c.o=null;
 G.p=S.p?{...newPlayer(),...S.p,vx:0,vy:0,vz:0}:newPlayer();
 if(S.objs)for(const q of S.objs){const o=ofKey(q[0]);make(o.t,o.k,q[1],q[2],q[3],{k2:o.k2,hun:q[4]||0,pen:q[5]??-1,home:q[6]||null})}else for(const k in ZC)if(k!=='night')stock(k,true);
 for(const q of W.spots)grow(q);if(isNight())stock('night',true)}
function pack(){S.p={x:+G.p.x.toFixed(2),y:+G.p.y.toFixed(2),z:+G.p.z.toFixed(2),yaw:+G.p.yaw.toFixed(2),pitch:+G.p.pitch.toFixed(2)};S.objs=G.o.filter(o=>!o.hang&&!o.dead).map(o=>{const a=[keyOf(o),+o.x.toFixed(1),+o.y.toFixed(1),+o.z.toFixed(1)];if(o.t==='s')a.push(+o.hun.toFixed(2),o.pen,o.home);else a.push(0,o.pen);return a});const c={...S,plots:S.plots.map(p=>p&&p.k==='bed'?{...p,g:(p.g||[]).map(q=>({...q,o:undefined}))}:p)};return JSON.stringify(c)}
const store=()=>{if(!S||G.stage)return;try{localStorage.setItem(KEY,pack())}catch(e){}};
const far=(x,z)=>!G.p||hyp(x-G.p.x,z-G.p.z)>26;
/** Wild jellies come back to their own ground while nobody looks. */
function stock(zone,all){const[cx,cz,cr]=ZC[zone];for(let k=0;k<KIND.length;k++){const own=KIND[k].zone===zone;if(!own&&!(ZK[zone]||[]).includes(k))continue;const want=own?KIND[k].want:3;let n=0;for(const o of G.o)if(o.t==='s'&&o.home===zone&&o.k===k&&o.pen<0)n++;for(let g=0;n<want&&g<80;g++){const a=any(0,TAU),d=Math.sqrt(Math.random())*cr,x=cx+Math.cos(a)*d,z=cz+Math.sin(a)*d;if(H(x,z)<waterAt(x,z)+.3||foldD(x,z)<33||!all&&!far(x,z)||solidsAt(x,z).some(s=>hyp(s.x-x,s.z-z)<s.r+.7))continue;make('s',k,x,H(x,z)+.5,z,{home:zone});n++;if(!all)return}}}
const grow=q=>{if(!q.o||q.o.dead||!q.o.hang)q.o=make('f',q.f,q.x,q.y,q.z,{hang:1})};
const kick=(o,v)=>{o.sv+=v;o.rest=0};
const addCoin=n=>{S.coin+=n;if(n>0)S.n.earn+=n;G.ev.push(['coin',n])};
const wild=o=>o.home&&o.pen<0;
const canEat=(o,f)=>f.t==='f'?KIND[o.k].eats.includes(f.k)||o.k2>=0&&KIND[o.k2].eats.includes(f.k):f.t==='b'&&o.k2<0&&f.k!==o.k&&(!wild(o)||f.fly!==undefined);
function eat(o,f){f.dead=1;o.hun=0;o.eat=1.3;o.tgt=null;kick(o,2.6);snd('eat',o.x,o.y,o.z);G.ev.push(['crumb',f.x,f.y,f.z,f.t==='f'?FOOD[f.k].c:KIND[f.k].a]);if(f.t==='b'){o.k2=f.k;const c=Math.min(o.k,f.k)+'.'+Math.max(o.k,f.k);o.out=[];if(!S.cross[c]){S.cross[c]=1;say(t('A cross: ','Kırma: ')+nameOf(keyOf(o)),2)}snd('cross',o.x,o.y,o.z);G.ev.push(['ring',o.x,o.y+.6,o.z,KIND[f.k].a]);return}
 const fav=KIND[o.k].fav===f.k||o.k2>=0&&KIND[o.k2].fav===f.k;o.out=[];for(const k of o.k2>=0?[o.k,o.k2]:[o.k])for(let i=0;i<(fav?2:1);i++)o.out.push(k);if(o.pen>=0)S.n.fed++}
function toss(o,tx,tz,up,sp){const d=hyp(tx-o.x,tz-o.z)||1;o.vx=(tx-o.x)/d*sp;o.vz=(tz-o.z)/d*sp;o.vy=up;o.gr=false;kick(o,3.2)}
function brain(o,dt){if(o.dance>0){o.dance-=dt;if(o.gr&&!o.held&&(o.dh=(o.dh||0)-dt)<=0){o.dh=.5;o.vy=3.2;o.gr=false;o.turn=(o.yaw||0)+PI*.95;kick(o,2.4);G.ev.push(['note',o.x,o.y+2.1,o.z,o.k])}return}
 if(o.pen>=0&&o.gr&&o.mood===3&&!o.held&&Math.random()<dt/45)o.dance=any(2.5,4);
 o.bl-=dt;if(o.bl<-.14)o.bl=any(1.6,5);if(o.eat>0){o.eat-=dt;if(o.eat<=0&&o.out){for(const k of o.out){const a=any(0,TAU);make('b',k,o.x,o.y+1.1,o.z,{vx:Math.cos(a)*1.7,vz:Math.sin(a)*1.7,vy:4.2,pen:o.pen})}if(o.out.length){snd('pop',o.x,o.y,o.z);kick(o,-3)}o.out=null}return}
 const K=KIND[o.k],slp=isNight()&&o.k!==5&&o.hun<.8;o.slp=slp&&o.gr;o.hun=Math.min(1,o.hun+dt/(slp||wild(o)?400:150));o.mood=o.hun>.85?3:o.hun>.45?2:o.glad>0?1:0;if(o.glad>0)o.glad-=dt;if(slp)return;
 if(!o.gr||o.held)return;o.wait-=dt;
 if(o.hun>.35&&(o.look=(o.look||0)-dt)<=0){o.look=.6;o.tgt=null;let b=o.pen>=0?12:9;for(const f of G.o)if(f.t!=='s'&&!f.dead&&f.pen===o.pen&&Math.abs(f.y-o.y)<1.3&&canEat(o,f)){if(f.t==='b'&&(o.hun<.55||f.age<2))continue;const d=hyp(f.x-o.x,f.z-o.z)+(f.t==='b'?3:0);if(d<b){b=d;o.tgt=f}}}
 if(o.tgt){if(o.tgt.dead||o.tgt.held){o.tgt=null}else if(hyp(o.tgt.x-o.x,o.tgt.z-o.z)<1.05&&o.hun>.3){eat(o,o.tgt);return}}
 if(o.wait<=0){const hop=K.hop;let tx,tz,up=any(2.6,3.9)*hop,sp=any(1.6,2.7)*hop;if(o.tgt){tx=o.tgt.x;tz=o.tgt.z;sp=Math.min(3.4,1.2+hyp(tx-o.x,tz-o.z));o.wait=any(.25,.6)}else{let a=any(0,TAU);if(o.home&&o.pen<0){const c=ZC[o.home];if(hyp(o.x-c[0],o.z-c[1])>c[2]+4)a=Math.atan2(c[1]-o.z,c[0]-o.x)+any(-.5,.5)}tx=o.x+Math.cos(a);tz=o.z+Math.sin(a);o.wait=any(1,4.2);if(o.hun>.85){up=any(4,7.4)*hop**.5;o.wait=any(.5,1.4)}const wx=o.x+Math.cos(a)*2.2,wz=o.z+Math.sin(a)*2.2;if(H(wx,wz)<waterAt(wx,wz)+.1){o.wait=.2;return}}
  o.turn=Math.atan2(tx-o.x,tz-o.z);toss(o,tx,tz,up,sp);if(!far(o.x,o.z))snd('hop',o.x,o.y,o.z,.5)}
 else if(G.p&&!o.tgt&&hyp(G.p.x-o.x,G.p.z-o.z)<7)o.turn=Math.atan2(G.p.x-o.x,G.p.z-o.z)}
function body(o,dt){o.age+=dt;if(o.hang||o.held)return;
 if(o.rest>1.2&&o.t!=='s')return;
 o.vy-=17*dt;const wl=waterAt(o.x,o.z),deep=wl-(o.y-o.r);if(deep>0&&wl>-50){o.vy+=Math.min(deep/(o.r*1.1),1.6)*17*dt;const d=Math.exp(-2.4*dt);o.vx*=d;o.vz*=d;o.vy*=Math.exp(-3.5*dt);if(o.t==='s'){o.gr=true}}
 let nx=o.x+o.vx*dt,nz=o.z+o.vz*dt;o.y+=o.vy*dt;
 // the sides of a pen hold what is in it, and what comes flying goes over or through only when it was blown in
 const P=o.pen;if(P>=0){const h=penH(P);if(!h)o.pen=-1;else{const c=PLOTS[P],m=4.15-o.r,top=FL+h;const a=nx-c[0],b=nz-c[1];if(Math.abs(a)>m||Math.abs(b)>m){if(o.y-o.r*.5>top){if(Math.abs(a)>4.3||Math.abs(b)>4.3){o.pen=-1;if(o.t==='s')G.ev.push(['out',o])}}else{if(Math.abs(a)>m){nx=c[0]+Math.sign(a)*m;o.vx*=-.45}if(Math.abs(b)>m){nz=c[1]+Math.sign(b)*m;o.vz*=-.45}if(o.t==='s')kick(o,.8)}}}}
 else{const i=inPlot(nx,nz);if(i>=0&&penH(i)){const c=PLOTS[i],in0=inPlot(o.x,o.z)===i;if(o.fly>0||in0||o.y-o.r*.5>FL+penH(i)){if(Math.abs(nx-c[0])<3.9&&Math.abs(nz-c[1])<3.9){o.pen=i;if(o.t==='s'&&o.fly>0){S.n.penned++;o.home=null}}}else{nx=o.x;nz=o.z;o.vx*=-.4;o.vz*=-.4}}}
 if(o.fly>0)o.fly-=dt;
 for(const s of solidsAt(nx,nz)){const dx=nx-s.x,dz=nz-s.z,q=s.r+o.r,d=dx*dx+dz*dz;if(d<q*q&&o.y-o.r*.6<s.h){const l=Math.sqrt(d)||.01,u=dx/l,w=dz/l;nx=s.x+u*q;nz=s.z+w*q;const v=o.vx*u+o.vz*w;if(v<0){o.vx-=1.5*v*u;o.vz-=1.5*v*w}}}
 if(hyp(nx,nz)>RIM){const l=RIM/hyp(nx,nz);nx*=l;nz*=l;o.vx*=-.3;o.vz*=-.3}
 const gy=H(nx,nz)+o.r*(o.t==='s'?.02:.9);if(o.t==='s'){// its foot is at y
  if(o.y<=gy){const v=-o.vy;if(v>1.2){o.sv-=Math.min(v*.95,9);if(v>3&&o.age>.3)G.ev.push(['dust',nx,gy,nz,o.k])}o.y=gy;o.vy=v>5?v*.28:0;o.gr=o.vy<.5;const sx=slopeX(nx,nz),sz=slopeZ(nx,nz);if(hyp(sx,sz)>.75){o.vx-=sx*9*dt;o.vz-=sz*9*dt}const f=Math.exp(-(o.gr?7:1)*dt);o.vx*=f;o.vz*=f}else if(o.y>gy+.1&&deep<=0)o.gr=false}
 else if(o.y<=gy){const v=-o.vy;o.y=gy;o.vy=v>1.4?v*.42:0;if(v>2.2)snd('tap',nx,gy,nz,.3);const sx=slopeX(nx,nz),sz=slopeZ(nx,nz);o.vx-=sx*7*dt;o.vz-=sz*7*dt;const f=Math.exp(-3.2*dt);o.vx*=f;o.vz*=f;o.sp+=hyp(o.vx,o.vz)*dt*4;if(hyp(o.vx,o.vz)<.35&&hyp(sx,sz)<.5){o.rest+=dt}else o.rest=0}else o.rest=0;
 o.x=nx;o.z=nz}
const grid=new Map();
function crowd(){grid.clear();const A=G.o;for(const o of A){if(o.hang||o.held||o.dead)continue;if(o.t!=='s'&&o.rest>1.2&&o.pen<0&&far(o.x,o.z))continue;const k=Math.floor(o.x/1.3)*4096+Math.floor(o.z/1.3);let c=grid.get(k);if(!c)grid.set(k,c=[]);c.push(o)}
 for(const[k,c]of grid)for(const d of[0,1,4096,4097,4095]){const e=d?grid.get(k+d):c;if(!e)continue;for(let i=0;i<c.length;i++)for(let j=d?0:i+1;j<e.length;j++){const a=c[i],b=e[j],ra=a.r,rb=b.r,dx=b.x-a.x,dz=b.z-a.z,dy=(b.y+(b.t==='s'?rb:0))-(a.y+(a.t==='s'?ra:0)),q=ra+rb,l=dx*dx+dy*dy+dz*dz;if(l>=q*q)continue;const s=Math.sqrt(l)||.01,p=(q-s)*.5,ma=ra*ra*ra,mb=rb*rb*rb,wa=mb/(ma+mb),wb=1-wa,u=dx/s,v=dy/s,w=dz/s;a.x-=u*p*2*wa;a.z-=w*p*2*wa;b.x+=u*p*2*wb;b.z+=w*p*2*wb;if(v>.3)b.y+=v*p*wb;else if(v<-.3)a.y-=v*p*wa;const r=(b.vx-a.vx)*u+(b.vy-a.vy)*v+(b.vz-a.vz)*w;if(r<0){const g=-r*1.1;a.vx-=u*g*wa;a.vz-=w*g*wa;a.vy-=v*g*wa;b.vx+=u*g*wb;b.vz+=w*g*wb;b.vy+=v*g*wb;if(r<-1.5){if(a.t==='s')kick(a,-1.6);if(b.t==='s')kick(b,-1.6)}}if(b.t==='s'&&a.t!=='s'||r<-.4){a.rest=0;b.rest=0}}}}
// -------- the one who walks
function walk(p,I,dt){const run=I.run&&p.st>.02&&(I.x||I.y)?1:0;p.st=clamp(p.st+(run?-dt/(5+S.up.boot*4):dt/4),0,1);const v=(run?8.2:4.9)*(G.pull||G.push?.82:1),sy=Math.sin(p.yaw),cy=Math.cos(p.yaw);let ix=I.x,iy=I.y;const l=hyp(ix,iy);if(l>1){ix/=l;iy/=l}const wx=(cy*ix+sy*iy)*v,wz=(sy*ix-cy*iy)*v,k=p.gr?11:3;p.vx=ease(p.vx,wx,k,dt);p.vz=ease(p.vz,wz,k,dt);
 if(I.jump&&p.gr){p.vy=6.4+S.up.boot*.9;p.gr=false;I.jump=0;snd('jump',p.x,p.y,p.z)}p.vy-=17*dt;let nx=p.x+p.vx*dt,nz=p.z+p.vz*dt;
 const sx=slopeX(nx,nz),sz=slopeZ(nx,nz),sl=hyp(sx,sz);if(sl>.95&&p.vx*sx+p.vz*sz>0&&p.y<H(nx,nz)+.5){const u=sx/sl,w=sz/sl,q=p.vx*u+p.vz*w;nx-=q*u*dt;nz-=q*w*dt;if(sl>1.25){nx-=u*dt*2;nz-=w*dt*2}}
 const wl=waterAt(nx,nz);if(wl-H(nx,nz)>1.05){const a=wl-H(nx,p.z)>1.05,b=wl-H(p.x,nz)>1.05;if(a)nx=p.x;if(b)nz=p.z;if(!a&&!b){nx=p.x;nz=p.z}}
 for(const s of solidsAt(nx,nz)){const dx=nx-s.x,dz=nz-s.z,q=s.r+.38,d=dx*dx+dz*dz;if(d<q*q){if(p.y>=s.h-.35&&s.h<p.y+1){continue}const l=Math.sqrt(d)||.01;nx=s.x+dx/l*q;nz=s.z+dz/l*q}}
 if(hyp(nx,nz)>RIM-2){const l=(RIM-2)/hyp(nx,nz);nx*=l;nz*=l}
 for(const o of G.o)if(o.t==='s'&&!o.held&&!o.dead&&Math.abs(o.y-p.y)<1.3){const dx=o.x-nx,dz=o.z-nz,d=hyp(dx,dz),q=o.r+.36;if(d<q&&d>.01){const g=(q-d)/d;o.x+=dx*g;o.z+=dz*g;o.vx+=dx/d*1.5;o.vz+=dz/d*1.5;if(o.gr)kick(o,-.7);o.glad=2}}
 p.x=nx;p.z=nz;p.y+=p.vy*dt;let gy=H(nx,nz);for(const s of solidsAt(nx,nz))if(s.h<9&&hyp(nx-s.x,nz-s.z)<s.r+.2&&p.y>=s.h-.4&&s.h>gy&&s.h<gy+2.4)gy=s.h;if(p.y<=gy||p.gr&&p.y<gy+.35&&p.vy<=0){if(!p.gr&&p.vy<-5)snd('land',p.x,p.y,p.z);p.y=gy;p.vy=0;p.gr=true}else p.gr=false;
 const sp=hyp(p.vx,p.vz);if(p.gr&&sp>.5){p.bob+=sp*dt*1.45;if(Math.floor(p.bob/PI)!==p.step){p.step=Math.floor(p.bob/PI);snd(wl-H(nx,nz)>0?'splash':dirtAt(nx,nz)>.5?'step2':'step',p.x,p.y,p.z,.5)}}}
const eyeAt=p=>[p.x,p.y+1.56+Math.sin(p.bob*2)*.035*Math.min(1,hyp(p.vx,p.vz)/5),p.z];
const aim=p=>[Math.sin(p.yaw)*Math.cos(p.pitch),Math.sin(p.pitch),-Math.cos(p.yaw)*Math.cos(p.pitch)];
function room(q){for(let i=0;i<4;i++){const s=S.slots[i];if(s&&s[0]===q)return s[1]<cap()?i:-1}for(let i=0;i<4;i++)if(!S.slots[i])return i;return-1}
function take(o){const q=keyOf(o),i=room(q);if(i<0)return false;if(S.slots[i])S.slots[i][1]++;else{S.slots[i]=[q,1];if(!S.slots[S.sel])S.sel=i}if(!S.slots[S.sel])S.sel=i;o.dead=1;if(o.t==='s'){S.n.take++;for(const k of o.k2>=0?[o.k,o.k2]:[o.k])if(!S.seen[k]){S.seen[k]=1;G.ev.push(['new',k])}}if(o.t==='b'&&o.pen>=0)S.n.bead++;G.ev.push(['take',i,q]);snd('take',G.p.x,G.p.y,G.p.z);return true}
/** The bellows: they pull what stands before them, or push out what is in the chosen sack. */
function bellows(p,I,dt){const e=eyeAt(p),f=aim(p),mx=e[0]+f[0]*.9+Math.cos(p.yaw)*.18,my=e[1]+f[1]*.9-.22,mz=e[2]+f[2]*.9+Math.sin(p.yaw)*.18;G.mouth=[mx,my,mz];G.pull=I.pull?1:0;G.push=!I.pull&&I.push?1:0;G.cd-=dt;G.full=0;
 if(G.pull){const R=reach();for(const o of G.o){if(o.dead||o.fly>.9)continue;const cy=o.y+(o.t==='s'?o.r*.8:0),dx=o.x-e[0],dy=cy-e[1],dz=o.z-e[2],d=hyp(dx,dy,dz);if(d>R)continue;const c=(dx*f[0]+dy*f[1]+dz*f[2])/d;if(c<(d<2.2?.55:.9)){continue}const ux=mx-o.x,uy=my-cy,uz=mz-o.z,l=hyp(ux,uy,uz);if(l<(o.t==='s'?1.05:.7)){if(!take(o)){G.full=1;o.vx+=f[0]*3;o.vz+=f[2]*3;o.vy+=1}else if(o.hang){o.hang=0}continue}
   if(o.hang){o.pl=(o.pl||0)+dt*(1.6-d/R);if(o.pl<.3)continue;o.hang=0;o.rest=0}const a=(1-d/R*.55)*(o.t==='s'?44:58);o.vx+=ux/l*a*dt;o.vy+=(uy/l*a+15)*dt;o.vz+=uz/l*a*dt;const dr=Math.exp(-3.4*dt);o.vx*=dr;o.vy*=dr;o.vz*=dr;o.rest=0;o.gr=false;o.sucked=.2;if(o.t==='s'){o.sq=ease(o.sq,clamp(.55-l*.06,0,.4),8,dt);o.wait=1;o.turn=Math.atan2(-ux,-uz)+PI;o.mood=2}
   // out of its pen along with the draught
   if(o.pen>=0&&l<4&&inPlot(p.x,p.z)!==o.pen)o.pen=-1}}
 else if(G.push&&G.cd<=0){const s=S.slots[S.sel];if(s){const q=ofKey(s[0]),v=13.5;const o=make(q.t,q.k,mx+f[0]*.35,my+f[1]*.35-(q.t==='s'?.35:0),mz+f[2]*.35,{k2:q.k2,vx:f[0]*v+p.vx*.5,vy:f[1]*v+1.4,vz:f[2]*v+p.vz*.5,fly:1.6,hun:q.t==='s'?.5:0,yaw:p.yaw});if(q.t==='s'){o.turn=o.yaw=Math.atan2(f[0],f[2]);o.sq=.35;o.mood=1;o.glad=2}if(!--s[1])S.slots[S.sel]=null;G.cd=.17;G.kick=1;snd('blow',mx,my,mz);G.ev.push(['puff',mx,my,mz,f])}
  else{G.cd=.5;G.kick=1;snd('gust',mx,my,mz);G.ev.push(['puff',mx,my,mz,f]);for(const o of G.o){if(o.dead||o.hang)continue;const dx=o.x-e[0],dy=o.y-e[1],dz=o.z-e[2],d=hyp(dx,dy,dz);if(d>6||(dx*f[0]+dy*f[1]+dz*f[2])/d<.8)continue;const a=(1-d/8)*9;o.vx+=f[0]*a;o.vy+=3;o.vz+=f[2]*a;o.rest=0;o.gr=false;if(o.t==='s')kick(o,2)}}}}
// -------- the trader and the plots
const BASKET=[5.45,5.0,45];
function sellOne(k,n=1){let v=0;for(let i=0;i<n;i++){v+=price(k);S.cut[k]=(S.cut[k]||0)+1}S.n.sold+=n;addCoin(v);return v}
function basket(){for(const o of G.o)if(!o.dead&&!o.held&&o.t!=='s'&&Math.abs(o.y-BASKET[1])<1.1&&hyp(o.x-BASKET[0],o.z-BASKET[2])<.95){if(o.t==='b'){const v=sellOne(o.k);o.dead=1;G.ev.push(['sold',v,o.x,o.y,o.z,o.k]);snd('coin',o.x,o.y,o.z)}else if(!o.back){o.back=1;o.vx=-3;o.vy=4}}}
function plotsStep(dt){S.plots.forEach((p,i)=>{if(!p)return;const[c,d]=PLOTS[i];
 if(p.k==='bed'){for(const o of G.o)if(!o.dead&&!o.held&&!o.hang&&o.t==='f'&&p.f===undefined&&o.y<FL+.9&&Math.abs(o.x-c)<3.4&&Math.abs(o.z-d)<3.4&&o.fly!==undefined){o.dead=1;p.f=o.k;p.g=[];for(let q=0;q<9;q++)p.g.push({a:-.02*q,o:null});snd('plant',c,FL,d);say(FOOD[o.k].n+t(' planted',' ekildi'),1)}
  if(p.g)p.g.forEach((q,n)=>{if(q.o&&(q.o.dead||!q.o.hang)){q.o=null;q.a=0}if(!q.o){q.a+=dt/150;if(q.a>=1){const x=c-2.6+(n%3)*2.6,z=d-2.6+(n/3|0)*2.6;q.o=make('f',p.f,x,FL+.52,z,{hang:1,bed:1})}}})}
 if(p.k==='pen'&&p.feed){p.food=p.food||[];for(const o of G.o)if(!o.dead&&!o.held&&!o.hang&&o.t==='f'&&p.food.length<30&&hyp(o.x-c,o.z-d)<1&&o.y>FL+1.1){o.dead=1;p.food.push(o.k);snd('tap',c,FL+1.5,d)}
  p.w=(p.w||0)-dt;if(p.w<=0&&p.food.length){p.w=3;for(const o of G.o)if(o.t==='s'&&o.pen===i&&o.hun>.55&&!o.slp&&!(o.eat>0)){const n=p.food.findIndex(k=>canEat(o,{t:'f',k}));if(n<0)continue;if(G.o.some(f=>f.t==='f'&&f.pen===i&&!f.dead&&canEat(o,f)))break;const k=p.food.splice(n,1)[0],a=Math.atan2(o.z-d,o.x-c);make('f',k,c+Math.cos(a)*.75,FL+.9,d+Math.sin(a)*.75,{pen:i,vx:Math.cos(a)*2,vz:Math.sin(a)*2,vy:1.5});break}}}})}
function build(i,k){const p=S.plots[i],c=COST[k];if(S.coin<c)return false;if((k==='pen'||k==='bed')&&p||(k==='tall'||k==='feed')&&(!p||p.k!=='pen'||p[k]))return false;S.coin-=c;if(k==='pen'||k==='bed'){S.plots[i]=k==='bed'?{k,g:[]}:{k};S.n.built++}else p[k]=1;snd('build',...[PLOTS[i][0],FL,PLOTS[i][1]]);G.ev.push(['built',i]);store();return true}
function upgrade(id){const u=UPS.find(q=>q.id===id),l=S.up[id];if(l>=u.c.length||S.coin<u.c[l])return false;S.coin-=u.c[l];S.up[id]++;snd('build',G.p.x,G.p.y,G.p.z);store();return true}
function clearBed(i){const p=S.plots[i];if(!p||p.k!=='bed')return;for(const q of p.g||[])if(q.o)q.o.dead=1;S.plots[i]={k:'bed',g:[]}}
function newDay(){S.day++;for(const k in S.cut)S.cut[k]=Math.max(0,S.cut[k]-14);G.ev.push(['day'])}
/** To bed until the morning: what was going on goes on. */
function sleep(){const h=S.tod>.3?1-S.tod+.3:.3-S.tod,sec=h*DAYLEN;if(S.tod>.3)newDay();S.tod=.3;for(const o of G.o){if(o.t==='s'){o.hun=Math.min(1,o.hun+sec/400);if(o.k===5&&o.home==='night'&&o.pen<0)o.dead=1}}S.plots.forEach(p=>{if(p&&p.g)for(const q of p.g)if(!q.o)q.a+=sec/150});for(const q of W.spots)q.next=0;G.ev.push(['woke']);store()}
const DAYLEN=720;
const nearWhat=p=>{if(hyp(p.x-5,p.z-45)<3.4)return{k:'cart'};if(hyp(p.x,p.z-65)<2.8)return{k:'house'};for(let i=0;i<6;i++){const c=PLOTS[i],s=c[0]<0?1:-1;if(hyp(p.x-c[0]-s*5.1,p.z-c[1]-2.2)<2.2)return{k:'plot',i}}return null};
let slow=0;
function dance(P){let n=0;for(const o of G.o)if(o.t==='s'&&o.pen===P&&!o.dead){o.dance=5+Math.random();o.dh=Math.random()*.5;n++}return n}
function startRace(){G.race={i:0,t:0};G.ev.push(['race',0])}
function raceStep(dt,p){const R=G.race;if(!R)return;R.t+=dt;if((R.u=(R.u||0)-dt)<=0){R.u=.2;G.ev.push(['tick'])}const g=GATES[R.i];if(hyp(p.x-g[0],p.z-g[1])<3.6){R.i++;G.ev.push(['gate',R.i]);if(R.i>=GATES.length){const s=Math.round(R.t*10)/10,b=S.race.best,won=!b||s<b;S.race.runs++;if(won)S.race.best=s;const c=won&&b?80:40;addCoin(c);G.ev.push(['raced',s,won,c]);G.race=null;store()}}else if(R.t>300){G.race=null;G.ev.push(['raced',0,false,0])}}
function step(dt,I){G.t+=dt;S.min+=dt/60;S.tod+=dt/DAYLEN;if(S.tod>=1){S.tod-=1;newDay()}
 const p=G.p;walk(p,I,dt);bellows(p,I,dt);raceStep(dt,p);slow=(slow+1)&3;let i=0;
 for(const o of G.o){if(o.dead)continue;const near=o.pen>=0||!far(o.x,o.z)||o.fly>0;const k=near?1:4;if(!near&&(i++&3)!==slow)continue;const q=dt*k;if(o.sucked>0)o.sucked-=q;if(o.t==='s'){if(!(o.sucked>0))brain(o,q);o.sv+=(-o.sq*150-o.sv*9)*Math.min(q,.03);o.sq=clamp(o.sq+o.sv*Math.min(q,.03),-.42,.5);if(o.turn!==undefined)o.yaw+=turn(o.turn-o.yaw)*(1-Math.exp(-9*q))}body(o,q)}
 crowd();basket();plotsStep(dt);
 let n=0;for(const o of G.o)if(!o.dead&&!(o.t!=='s'&&o.pen<0&&!o.hang&&o.age>240&&far(o.x,o.z)))G.o[n++]=o;G.o.length=n;
 if((G.tk=(G.tk||0)-dt)<=0){G.tk=4;for(const q of W.spots)if(!q.o||q.o.dead||!q.o.hang){if(q.o){q.o=null;q.next=G.t+any(70,150)}else if(G.t>q.next&&far(q.x,q.z))grow(q)}for(const k in ZC)if(k!=='night'||isNight())stock(k,false);if(!isNight())for(const o of G.o)if(o.t==='s'&&o.home==='night'&&o.pen<0&&(far(o.x,o.z)||S.tod>.3)){o.dead=1;if(!far(o.x,o.z))G.ev.push(['ring',o.x,o.y+.6,o.z,0xdfe0ff])}}
 const g=GOALS[S.goal];if(g&&goalN(g)>=g.n){S.goal++;addCoin(25+S.goal*5);G.ev.push(['goal',S.goal]);store()}
 const z=zoneAt(p.x,p.z);if(z!==G.zone){G.zone=z;G.ev.push(['zone',z])}G.near=nearWhat(p);
 if((G.sv=(G.sv||0)+dt)>12){G.sv=0;store()}}
