'use strict';
/* Tin Moon: the yard at work, the one who walks in it, and the picture. */
let S=null,M=null,T=0,cam={x:0,y:6,z:10,yaw:.3,pitch:-.45,d:9,tl:.5,ty:.3},shake=0,title=1,near=null,pops=[];
const blank=()=>({c:0,own:{},till:0,made:0,sec:0,rocks:0,won:0});
/** The yard [s] with all that moves in it; only [s] is saved. */
function open(s){S={...s,own:{...s.own},born:{},l:[],drop:[],rk:[],ck:{},hit:{},h:{x:0,y:0,z:2.4,vx:0,vz:0,vy:0,a:Math.PI,step:0,air:0,carry:0,spin:0,key:0,still:0},dog:{x:5.2,z:12.4,a:0,c:0},ro:{t:0,y:0,load:0},nr:3,stand:0,sh:0,rate:[],inc:0};for(const k in S.own)S.born[k]=-99;S.disc=ITEMS.filter(i=>open1(i));return S}
const has=k=>!!S.own[k],open1=i=>!S.own[i.id]&&(!i.need||S.own[i.need]),price=i=>{const k=[.7,1,1.4][Plus.level]??1;return Math.round(i.p*k/(i.p>200?10:1))*(i.p>200?10:1)};
const bonus=()=>ITEMS.reduce((n,i)=>n+(i.plus&&has(i.id)?i.plus:0),1);
const save=()=>{if(title)return;Kit.keep.y={c:S.c,own:S.own,till:S.till,made:S.made,sec:S.sec,rocks:S.rocks,won:S.won};Kit.save()};
const age=k=>T-(S.born[k]??1e9),there=k=>has(k)&&age(k)>1.5;
/** How big a thing just bought is: it springs up. */
const spring=k=>{if(!has(k))return 0;const a=age(k);if(a>1.4)return 1;if(a<0)return 0;return 1-Math.exp(-5*a)*Math.cos(a*15)};
const deck=(x,z)=>{for(const k in BAYS)if(k==='home'||there(k)){const b=BAYS[k];if(Math.abs(x-b[0]*BAY)<=7&&Math.abs(z-b[1]*BAY)<=7)return true}return false};
const beltFrom=()=>there('west')?-20.5:-6.5;
/** What can be stood on or bumped into: x, z, half width, half depth, height. */
function solids(){const o=[];for(const i of ITEMS)if(i.box&&has(i.id))o.push(...i.box);const a=beltFrom();for(const[b,,x,z]of PROPS)if(b==='home'||there(b))o.push([x,z,.5,.5,1]);o.push([(a+TILL-.7)/2,BZ,(TILL-.7-a)/2,.72,.5],[TILL,BZ,.72,.9,1.5],[...HOP,.5,.5,1.2]);return o}
let wall=[],wallN='';
function floor(x,z,y){let g=deck(x,z)?0:-99;for(const b of wall)if(b[4]<=y+.52&&b[4]>g&&Math.abs(x-b[0])<b[2]+.12&&Math.abs(z-b[1])<b[3]+.12)g=b[4];return g}
function say2(x,y,z,s,c){pops.push({x,y,z,s,c,t:0});if(pops.length>7)pops.shift()}
function buy(i){const s=S,p=price(i);s.c-=p;s.own[i.id]=1;s.born[i.id]=T;s.stand=0;s.disc=ITEMS.filter(open1);s.ck[i.id]=.4;shake=i.bay?.5:.25;Kit.tune(i.bay?[196,262,330,392,523,659]:[392,523,659,784],.07,.11);Kit.tone(90,.25,'square',.06,50);
  for(let k=0;k<26;k++)Bits.add(i.x,.6,i.z,{c:[TN.brass,TN.red,TN.cream,TN.teal][k&3],v:4,vy:3,s:.07,l:1,f:.3});
  say2(i.x,1.9,i.z,i.n,1);if(i.bay)Plus.hit('bay');if(i.id==='dog')Plus.hit('dog');if(i.id==='paint')Plus.hit('paint');if(i.id==='rocket')Plus.hit('rocket');const n=Object.keys(s.own).length;if(i.id==='star'){s.won=1;Plus.hit('star');setTimeout(ending,4200)}save();return n}
function ending(){if(title||!Kit.on)return;const m=S.sec/60|0;save();Kit.page('<h2>'+t('The beacon is lit','Fener yandı')+'</h2><p>'+t('You built the whole yard in ','Avlunun tamamını ')+m+t(' minutes, a piece at a time. This is as far as the first stage goes: Tin Moon is under construction, and more moons come next.',' dakikada, parça parça kurdun. İlk aşama burada bitiyor: Teneke Ay yapım aşamasında, sırada yeni aylar var.')+'</p><div class="row"><button class="go" id="g">'+t('Stay in the yard','Avluda kal')+'</button><button id="q">'+t('Menu','Menü')+'</button></div>',{g:()=>Kit.go(),q:()=>{Kit.cfg.leave();Kit.title()}})}
function pay(v,x,z){S.c+=v;const h=S.h;for(let k=0;k<Math.min(16,4+Math.log2(v+1)*2);k++)S.drop.push({x:x+any(-.4,.4),y:1.5+any(0,.5),z:z+any(-.4,.4),t:-k*.035});say2(h.x,1.7,h.z,'+'+fm(v),0);Kit.tune([659,880,1175],.05,.07)}
const colours=[0xd8402e,0xe9a92c,0x2f9c95,0x3f74c4,0xe08a92,0x8d7bc8];
function lump(x,v,src,y=1.35){if(S.l.length<90)S.l.push({x,y,vy:0,v,src,k:0,r:any(0,6),c:colours[Math.random()*6|0]})}
const rock=(x,z)=>{S.rk.push({x,z,y:17,t:0,on:0,r:any(0,6)})};
function step(dt,mx,my,jump){const s=S,h=s.h,K=Kit;s.sec+=dt;
  // ---- machines and the belt
  for(const i of ITEMS)if(i.raw&&has(i.id)&&age(i.id)>1.2){s.ck[i.id]=(s.ck[i.id]??any(0,1))-dt;if(s.ck[i.id]<=0){s.ck[i.id]+=i.every;s.hit[i.id]=1;lump(i.x,i.raw,i.id);if(!title&&Math.hypot(h.x-i.x,h.z+5)<9)K.tone(150+i.x*3,.06,'square',.018,90)}}
  for(const k in s.hit)s.hit[k]=Math.max(0,s.hit[k]-dt*4);
  const sp=1.7;let got=0;for(const o of s.l){if(o.y>.62||o.vy){o.vy-=14*dt;o.y+=o.vy*dt;if(o.y<=.62){o.y=.62;o.vy=o.vy<-2?-o.vy*.25:0}}else{const x=o.x;o.x+=sp*dt;for(const g of GATES)if(x<g.x&&o.x>=g.x&&there(g.id)&&o.k<g.k){o.v=g.f(o.v);o.k=g.k;s.hit[g.id]=1;if(g.id==='press'&&!title&&Math.hypot(h.x-g.x,h.z+4)<8)K.tone(110,.09,'triangle',.05,60);if(g.id==='paint')for(let k=0;k<3;k++)Bits.add(g.x,1.3,BZ,{c:o.c,v:1,s:.05,l:.4})}if(o.x>TILL-.7){o.end=1;got+=o.v}}}
  if(got){s.l=s.l.filter(o=>!o.end);const v=got*bonus();s.till+=v;s.made+=v;s.rate.push([s.sec,v]);s.hit.till=1}while(s.rate.length&&s.rate[0][0]<s.sec-20)s.rate.shift();s.inc=s.rate.reduce((n,r)=>n+r[1],0)*60/Math.min(20,Math.max(6,s.sec));
  // ---- star rocks fall, lie about, and are carried to the chute
  s.nr-=dt;if(s.nr<0&&s.rk.length<6&&has('g1')){s.nr=any(5,9);const bs=Object.keys(BAYS).filter(k=>k==='home'||there(k)),b=BAYS[bs[Math.random()*bs.length|0]];for(let n=0;n<12;n++){const x=b[0]*BAY+any(-6,6),z=b[1]*BAY+any(-1.2,6);if(!wall.some(w=>Math.abs(x-w[0])<w[2]+.5&&Math.abs(z-w[1])<w[3]+.5)&&deck(x,z)){rock(x,z);break}}}
  const mag=there('mag');for(const r of s.rk){r.t+=dt;if(r.y>.3&&!r.on){r.y=Math.max(.3,r.y-dt*9);if(r.y<=.3){Bits.burst(8,r.x,.3,r.z,{c:0xffe9a8,f:.8,v:3,s:.06,l:.5});if(Math.hypot(h.x-r.x,h.z-r.z)<12&&!title)K.tone(900,.12,'triangle',.05,420)}}else if(mag&&r.y<=.31&&r.t>2.6||r.fly){r.fly=1;const dx=HOP[0]-r.x,dz=HOP[1]-r.z,d=Math.hypot(dx,dz);r.y=ease(r.y,d>1?2.2:1.4,3,dt);if(d<.25){r.end=1;feed(1)}else{r.x+=dx/d*dt*6;r.z+=dz/d*dt*6}}
    else if(h.carry<3&&Math.hypot(h.x-r.x,h.z-r.z)<.75&&Math.abs(h.y-.0)<1.2&&!title){r.end=1;h.carry++;K.tune([784,988],.05,.06);Plus.add('rocks')}}
  if(there('dog')){const d=s.dog;let g=null,b=1e9;if(d.c)g={x:HOP[0]+.5,z:HOP[1]+1};else for(const r of s.rk)if(r.y<=.31&&!r.fly){const q=Math.hypot(r.x-d.x,r.z-d.z);if(q<b){b=q;g=r}}const to=g||{x:h.x+Math.sin(h.a)*1.5+.5,z:h.z+Math.cos(h.a)*1.5},dx=to.x-d.x,dz=to.z-d.z,q=Math.hypot(dx,dz);if(q>(g?.3:1.2)){const v=Math.min(4.6,q*3);d.a+=turn(Math.atan2(-dx,-dz)-d.a)*(1-Math.exp(-9*dt));const nx=d.x+dx/q*v*dt,nz=d.z+dz/q*v*dt;if(deck(nx,d.z))d.x=nx;if(deck(d.x,nz))d.z=nz;d.r=(d.r||0)+v*dt/.13}else if(g){if(d.c){d.c=0;feed(1)}else{g.end=1;d.c=1}}}
  if(s.rk.some(r=>r.end))s.rk=s.rk.filter(r=>!r.end);
  // ---- the rocket takes the till along
  if(there('rocket')){const r=s.ro;r.t+=dt;if(r.t<14)r.y=0;else if(r.t<19){if(!r.load&&s.till>=1){r.load=s.till;s.till=0;if(!title)K.tone(70,1.6,'sawtooth',.06,160)}const k=r.t-14;r.y=k*k*1.9;if(r.y<14&&Math.random()<dt*50)Bits.add(13,.6+r.y,-2.6,{c:0xe8dccb,v:2.2,vy:-3,s:.2,l:.9,g:0,grow:2})}else if(r.t<24){if(r.load){const v=r.load;r.load=0;s.c+=v;if(!title){say2(h.x,1.7,h.z,'+'+fm(v),0);K.tune([523,659,784],.06,.05)}}r.y=(24-r.t)**2*1.9}else{r.t=0;r.y=0}}
  for(const c of s.drop){c.t+=dt*2.2;if(c.t>0){const k=clamp(c.t,0,1);c.X=mix(c.x,h.x,k*k);c.Z=mix(c.z,h.z,k*k);c.Y=mix(c.y,h.y+.7,k)+Math.sin(k*PI)*1.3}}if(s.drop.length)s.drop=s.drop.filter(c=>c.t<1);
  // ---- the one who walks
  const nw=Object.keys(s.own).length+(there('west')?'w':'');if(nw!==wallN){wallN=nw;wall=solids()}
  const bo=has('boots'),v=bo?7.2:5.2,cy=Math.cos(cam.yaw),sy=Math.sin(cam.yaw),ax=(mx*cy+my*sy)*v,az=(-mx*sy+my*cy)*v;h.vx=ease(h.vx,ax,h.air?4:12,dt);h.vz=ease(h.vz,az,h.air?4:12,dt);const sp2=Math.hypot(h.vx,h.vz);if(sp2>.4){h.a+=turn(Math.atan2(-h.vx,-h.vz)-h.a)*(1-Math.exp(-12*dt));h.still=0}else h.still+=dt;
  let bx=0;if(!h.air&&h.y>.4&&h.y<.6&&Math.abs(h.z-BZ)<.75)bx=sp;let nx=h.x+(h.vx+bx)*dt,nz=h.z+h.vz*dt;
  if(has('rail')&&h.y>-.3){if(!deck(nx+Math.sign(nx-h.x)*.25,h.z))nx=h.x;if(!deck(nx,nz+Math.sign(nz-h.z)*.25))nz=h.z}
  for(const b of wall)if(b[4]>h.y+.52&&h.y>-.5){const px=clamp(nx,b[0]-b[2],b[0]+b[2]),pz=clamp(nz,b[1]-b[3],b[1]+b[3]),dx=nx-px,dz=nz-pz,q=Math.hypot(dx,dz);if(q<.32){if(q>.001){nx=px+dx/q*.32;nz=pz+dz/q*.32}else{const ex=b[2]-Math.abs(nx-b[0]),ez=b[3]-Math.abs(nz-b[1]);if(ex<ez)nx=b[0]+Math.sign(nx-b[0]||1)*(b[2]+.32);else nz=b[1]+Math.sign(nz-b[1]||1)*(b[3]+.32)}}}
  h.x=nx;h.z=nz;h.vy-=17*dt;h.y+=h.vy*dt;const g=floor(h.x,h.z,h.y);if(h.y<=g){if(h.vy<-5)K.tone(160,.07,'triangle',.05,90);h.y=g;h.vy=0;h.air=0}else if(h.y>g+.06)h.air=1;
  if(jump&&!h.air){h.vy=bo?8.800:6.6;h.air=1;K.tone(bo?300:240,.18,'sine',.07,bo?760:460)}
  h.step+=sp2*dt*(h.air?.3:1);h.key+=dt*(1.2+sp2);if(!h.air&&sp2>1&&(h.step%1.1)<sp2*dt)K.tone(520+any(-60,60),.03,'square',.012);
  if(h.y<-9){h.x=0;h.z=2.4;h.y=7;h.vx=h.vz=h.vy=0;s.falls=(s.falls||0)+1;K.say(t('The moon pulls you back','Ay seni geri çekti'));K.tone(420,.5,'sine',.07,140)}
  if(title)return;
  // ---- the discs and the chute
  let on=null;near=null;let nb=3.4;for(const i of s.disc){if(i.bay?false:!deck(i.x,i.z))continue;const d=Math.hypot(h.x-i.x,h.z-i.z);if(d<nb){nb=d;near=i}if(d<.85&&!h.air)on=i}
  if(on&&s.c>=price(on)){s.stand+=dt*2.6;if(s.stand>=1)buy(on)}else s.stand=Math.max(0,s.stand-dt*4);s.on=on;
  if(s.till>=1&&Math.hypot(h.x-COL[0],h.z-COL[1])<1){const v2=Math.floor(s.till);s.till-=v2;pay(v2,TILL,BZ)}
  if(h.carry&&Math.hypot(h.x-HOP[0],h.z-HOP[1])<1.35){s.sh-=dt;if(s.sh<=0){s.sh=.28;h.carry--;feed(0)}}
  if((s.sv=(s.sv||0)+dt)>10){s.sv=0;save()}music(dt)}
/** A star rock down the chute: it is worth several lumps of the best there is. */
function feed(q){const b=Math.max(...ITEMS.map(i=>i.raw&&has(i.id)?i.raw:1)),v=Math.max(5,b*4);lump(HOP[0]+.1,v,'star',1);S.rocks++;if(!title&&!q)Kit.tone(360,.16,'triangle',.08,720)}
// a tin music box: our own slow tune of five notes, wound again and again
const TUNE=[0,2,4,7,4,2,-1,2, 5,4,2,0,-1,0,2,-1, 4,7,9,7,4,2,4,-1, 2,0,-3,0,2,4,0,-1];let mt=0,mi=0;
function music(dt){if((mt-=dt)>0)return;mt+=.42;const n=TUNE[mi++%TUNE.length],up=(mi/TUNE.length|0)%3===2?12:0;if(n!==-1)Kit.tone(523.25*2**((n+up)/12),.9,'sine',.022);if(mi%8===1)Kit.tone(130.8*2**([0,5,-3,-5][(mi>>3)%4]/12),1.6,'triangle',.02)}

// ---------------------------------------------------------------- the picture
const far=[];function scenery(){seed(21);for(let i=0;i<46;i++){const a=R(0,TAU),r=R(26,70);far.push([Math.cos(a)*r,R(-16,26),Math.sin(a)*r,R(.25,.95),R(0,6),[0xffe08a,0xf3e3bd,0xff9a7a,0x9fe0d8,0xc8b8ff][rnd()*5|0]])}}
function person(h){const P=G3.st,w=Math.sin(h.step*5.4),k=Math.min(1,Math.hypot(h.vx,h.vz)/4),air=h.air?1:0,hop=Math.abs(w)*.05*k;P.push().move(h.x,h.y+.58+hop,h.z).ry(h.a).rx(-.12*k).rz(w*.05*k);G3.draw(M.body);P.push().move(0,.47,0).ry(h.still>3?Math.sin(T*.9)*.5:0).rz(Math.sin(T*2)*.02);G3.draw(M.head);P.pop();
  for(const s of[-1,1]){const c=h.carry>0;P.push().move(s*.29,.2,0).rz(s*(c?.25:.16)).rx(c?2.7:air?2.2:-w*s*.8*k);G3.draw(M.arm);P.pop();P.push().move(s*.12,-.25,0).rx(air?s*.5:w*s*.75*k);G3.draw(has('boots')?M.legs:M.leg);P.pop()}
  P.push().move(0,.04,.24).rz(h.key*2).size(.72);G3.draw(M.key);P.pop();for(let i=0;i<h.carry;i++){P.push().move((i-1)*.02,.98+i*.42,-.05).ry(i*2);G3.draw(M.rock,0xffffff,.02);P.pop()}P.pop()}
function draw(){const s=S,h=s.h,P=G3.st;
  G3.put(M.moon,0,-12.3,0,.4);for(const k in BAYS){if(k!=='home'&&!has(k))continue;const b=BAYS[k],e=k==='home'?0:Math.pow(1-clamp(age(k)/1.5,0,1),3);G3.put(M[k],b[0]*(BAY+e*46),-e*9,b[1]*(BAY+e*46),e*1.2)}
  const B=(b,x,z)=>G3.put(M.belt,x,0,z);const a=beltFrom();for(let x=a+.5;x<TILL-.5;x++)B(0,x,BZ);for(let x=a+((T*1.7)%.5);x<TILL-.6;x+=.5)G3.put(M.slat,x,.45,BZ);
  const at=(m,i,x,z,ry=0,y=0,tint,glow)=>{const k=spring(i);if(k>0)G3.put(m,x,y*k,z,ry,k,tint,glow)};
  for(const i of ITEMS)if(i.raw&&has(i.id)){const k=spring(i.id),j=s.hit[i.id]||0,m=i.id==='w3'?M.gold:i.id[0]==='w'?M.w:M.g;P.push().move(i.x,0,-6).size(k*(1+j*.05),k*(1-j*.08),k*(1+j*.05));G3.draw(m);P.push().move(0,1.2,-.5).ry(PI).rz(T*2.2+i.x);G3.draw(M.key);P.pop();P.push().move(Math.sin(T*.8+i.x)*.07,1.78+Math.cos(T*.6+i.x)*.05,.66);G3.draw(M.puff2);P.pop();P.pop()}
  at(M.wash,'wash',.7,BZ);if(has('wash')){P.push().move(.7,1.34,BZ).rz(-T*7);const k=spring('wash');P.size(k);G3.draw(M.brush);P.pop()}
  at(M.press,'press',2.4,BZ);if(has('press')){const j=s.hit.press||0;G3.put(M.ram,2.4,.78+(1-Math.sin(Math.min(1,j)*PI*.5))*.62*spring('press'),BZ,0,spring('press'))}at(M.paint,'paint',4,BZ);
  for(const o of s.l){const c=o.src==='star'?0xffe08a:o.src==='w3'?0xf0b838:o.src[0]==='w'?0xd0784a:0xa49ab0;if(o.k<2)G3.put(M.lump,o.x,o.y+.02,BZ+Math.sin(o.r*7)*.18,o.r+o.x*.3,1,o.k?c:(c>>1&0x7f7f7f)+0x1a1420,o.src==='star'?.06:0);else G3.put(M.cog,o.x,o.y-.06,BZ+Math.sin(o.r*7)*.18,o.r,1,o.k>2?o.c:c,o.src==='star'?.06:0)}
  // the till and what is in its jar
  {const j=s.hit.till||0;P.push().move(TILL,0,BZ).ry(0).size(1+j*.03,1-j*.05,1+j*.03);G3.draw(M.till);const n=Math.min(26,Math.ceil(Math.log2(s.till+1)*2));for(let i=0;i<n;i++){const a=i*2.4,r=.14+.22*((i*.37)%1);P.push().move(Math.cos(a)*r,1.57+(i/5|0)*.11,Math.sin(a)*r).ry(a).rx(.5*Math.sin(i*3));G3.draw(M.cog,[0xd89a30,0xe0b050,0xb87820][i%3],0);P.pop()}G3.draw(M.jar);P.pop()}
  for(const[b,m,x,z,a]of PROPS)if(b==='home'||has(b)){const k=b==='home'?1:spring(b);if(k>0&&(b==='home'||there(b)))G3.put(M[m],x,0,z,a)}
  G3.put(M.hop,HOP[0],0,HOP[1]);G3.put(M.disc,COL[0],0,COL[1],0,1.05,s.till>=1?0x3ab878:0x6a6f88,s.till>=1?.08+.06*Math.sin(T*5):0);
  // what is for sale: a disc each, and for a bay its outline where it will lie
  if(!title)for(const i of s.disc){if(!deck(i.x,i.z))continue;const ok=s.c>=price(i),q=ok?.06+.06*Math.sin(T*4):0;G3.put(M.disc,i.x,0,i.z,0,1,ok?0xf0a820:0x9a8c90,q);if(s.on===i&&s.stand>0)G3.put(M.fill,i.x,.02,i.z,0,s.stand,0x7af0a8,.3);if(i.bay){const b=BAYS[i.id];G3.put(M.ghost,b[0]*(BAY+.1),-.25+Math.sin(T*1.6)*.06,b[1]*(BAY+.1),0,1,ok?0xffd25a:0x6a78b0)}}
  if(has('rail')){const k=spring('rail');for(const n of['home',...Object.keys(BAYS).slice(1).filter(there)]){const b=BAYS[n];for(const[dx,dz,ry]of[[1,0,PI/2],[-1,0,-PI/2],[0,1,0],[0,-1,PI]]){const o=Object.keys(BAYS).find(q=>(q==='home'||there(q))&&BAYS[q][0]===b[0]+dx&&BAYS[q][1]===b[1]+dz);if(o)continue;for(let i=0;i<7;i++){const u=-6+i*2;G3.put(M.rail,b[0]*BAY+dx*6.85+(dx?0:u),0,b[1]*BAY+dz*6.85+(dz?0:u),ry,k)}}}}
  if(has('glow')){const k=spring('glow'),c=[[-6.5,-6.6],[6.5,-6.6],[6.5,6.5],[-6.5,6.5]];c.forEach((p,i)=>{G3.put(M.pole,p[0],0,p[1],0,k);const q=c[(i+1)%4];for(let j=1;j<12;j++){const u=j/12,x=mix(p[0],q[0],u),z=mix(p[1],q[1],u);G3.put(M.bulb,x,(3.2-Math.sin(u*PI)*.75)*k,z,0,k*1.15,(Math.sin(T*2.4+j+i*3)>-.3?[0xff9a2a,0xf0452a,0x2ac0a0,0xffc860]:[0x8a5018,0x80281c,0x1a6a5a,0x8a6c38])[(i+j)%4],0)}})}
  at(M.house,'house',-3.4,16.6);at(M.glass,'glass',3.2,16.800);at(M.dome,'glass',3.2,16.8);at(M.ken,'dog',5.2,10.2,0);if(has('dog')&&spring('dog')>.5){const d=s.dog;P.push().move(d.x,0,d.z).ry(d.a);G3.draw(M.dog);for(const x of[-.2,.2])for(const z of[-.24,.24]){P.push().move(x,.13,z).rx(-(d.r||0));G3.draw(M.wheel);P.pop()}P.push().move(0,.5,.1).ry(0).rx(-PI/2).rz(T*3).size(.55);G3.draw(M.key);P.pop();if(d.c){P.push().move(0,.62,-.8).size(.8);G3.draw(M.rock);P.pop()}P.pop()}
  at(M.tower,'mag',-16.5,3.8);if(has('mag')){P.push().move(-16.5,2.72,3.8).ry(Math.sin(T*.5)*.8).size(spring('mag'));G3.draw(M.mag);P.pop()}
  at(M.pad,'rocket',13,-2.6);if(has('rocket')){const r=s.ro,k=spring('rocket');if(r.y<60){const j=r.t>13&&r.y<.2?Math.sin(T*60)*.03:0;G3.put(M.rocket,13+j,.9+r.y,-2.6,r.y*.06,k);if(r.t>13.6)G3.put(M.flame,13,.55+r.y+any(-.05,.05),-2.6,0,any(.9,1.25),0xff7a18,.25)}}
  at(M.fen,'star',17,5);if(has('star')){P.push().move(17,4.5,5).ry(T*.9).size(1.15*spring('star'));G3.draw(M.star,0xffb428,.16);P.pop()}
  for(const r of s.rk){if(r.y>.31&&!r.fly)G3.put(M.fill,r.x,.01,r.z,0,.4+r.y*.04,0xffb04a,.1);G3.put(M.rock,r.x,r.y+(r.y<=.31?Math.sin(T*3+r.r)*.05:0),r.z,r.r+T,1,0xffffff,.02);if(r.y>.5&&!r.fly)for(let i=1;i<5;i++)G3.put(M.puff,r.x,r.y+i*.5,r.z,0,.2-i*.04,0xffa030,.2)}
  for(const c of s.drop)if(c.t>0)G3.put(M.cog,c.X,c.Y,c.Z,c.t*9,.8,0xf0c870,.25);
  if(!s.hide&&(h.y>-8.5))person(h);
  for(const[x,y,z,q,a,c]of far){P.push().move(x,y+Math.sin(T*.5+a)*.3,z).ry(a+Math.sin(T*.35+a)*.7).size(q);G3.draw(M.star,c,.12+.1*Math.sin(T*1.4+a*3));P.pop();P.push().move(x,y+q+18,z).size(1,36,1);G3.draw(M.string,0x8a86b8,.05);P.pop()}
  P.push().move(-46,17,-120).rz(.34).rx(.3).ry(T*.02).size(21);G3.draw(M.world,0xffffff,.08);P.pop();Bits.draw()}
const ENV=()=>({sun:[.5,.72,.52],sunC:0xfff0d2,power:1.5,sky:[0x0a1238,0x46306e,0x1a1038],amb:[0x8f9ae0,0x7a5a78],ambK:.62,fog:[0x3a2c62,.0016],star:.8,time:T,far:420,shade:15,at:[S.h.x,0,S.h.z-1],lights:LT()});
function LT(){const l=[];if(has('glow'))l.push([-6.5,2.6,0,7,0xffc070,.9],[6.5,2.6,0,7,0xffc070,.9]);if(has('house'))l.push([-3.4,1.6,14.2,5,0xffc878,1.2]);if(has('star'))l.push([17,4.5,5,13,0xffe08a,2]);if(has('rocket')&&S.ro.t>13.6)l.push([13,.8+S.ro.y,-2.6,9,0xff9a40,2.4]);if(has('paint'))l.push([4,1.4,BZ,3,0xd0b0ff,.7]);return l}
/** The name of the game, hung before the eye on the title page; it is held at one place of the screen and sized to it. */
function nameplate(e){const as=innerWidth/innerHeight,po=as<1,ty=Math.tan(e.fov*(po?1.18:1)/2),tx=ty*as,D=9,W=2*D*tx,H=2*D*ty,k=Math.min((po?.78:.44)*W/M.sw,(po?.25:.5)*H/M.sh),x=po?0:-W/2+W*.045+M.sw*k/2,y=po?H*.17:-H*.07,P=G3.st;P.push().move(e.x,e.y,e.z).ry(e.yaw).rx(e.pitch).move(x,y,-D).rz(Math.sin(T*.9)*.012).ry(po?0:.16+Math.sin(T*.5)*.03).size(k);G3.draw(M.sign);G3.draw(M.signB,0xffffff,.08+.14*(Math.sin(T*3)>0?1:.1));for(const s of[-1,1]){P.push().move(s*M.sw*.36,M.sh+5,-.2).size(1.6,10,1.6);G3.draw(M.string,0xc8c0e0,.1);P.pop()}P.pop()}
function frame(dt,on){T+=dt;if(!M){M=models();M.puff2=(()=>{const q=new Mesh();q.ink(0xf8fbff,GLOSS).ball(.1,.1,.03,12,7);q.ink(0x14202c,GLOSS).push().move(0,0,.025).ball(.055,.055,.02,10,6).pop();return q.done()})();scenery();if(!S)shown()}
  const K=Kit;if(title||SHOT){step(dt,0,0,0);if(!SHOT)S.h.still=9}else if(on){const n=dt>.03?2:1;for(let i=0;i<n;i++){step(dt/n,K.mx,K.my,i?0:K.hit.jump||K.b.jump&&!S.h.air&&K.hit.jump);if(!K.on)break}}
  Bits.step(dt,(x,z)=>deck(x,z)?0:-99);shake*=Math.exp(-5*dt);const h=S.h,po=innerWidth<innerHeight;let e;
  if(SHOT)e=SHOT(dt);else if(title){const a=T*.07+.5,d=po?25:19;e={x:Math.sin(a)*d-(po?0:0),y:po?11:7.5,z:Math.cos(a)*d,yaw:a+(po?0:.42),pitch:po?-.5:-.3,fov:.95}}
  else{cam.ty-=K.look.x*(K.touch?.0062:.0042);cam.tl=clamp(cam.tl+K.look.y*(K.touch?.0045:.003),.14,1.25);cam.yaw=ease(cam.yaw,cam.yaw+turn(cam.ty-cam.yaw),14,dt);cam.d=ease(cam.d,(cam.zoom||1)*(po?10.5:8.6),6,dt);cam.X=ease(cam.X??h.x,h.x,10,dt);cam.Z=ease(cam.Z??h.z,h.z,10,dt);cam.Y=ease(cam.Y??h.y,Math.max(h.y,-3),7,dt);const c=Math.cos(cam.tl),q=shake*.16;e={x:cam.X+Math.sin(cam.yaw)*c*cam.d+any(-q,q),y:cam.Y+1+Math.sin(cam.tl)*cam.d+any(-q,q),z:cam.Z+Math.cos(cam.yaw)*c*cam.d,yaw:cam.yaw,pitch:-cam.tl+.02,fov:.95}}
  K.look.x=K.look.y=0;const E=ENV();if(title&&!SHOT){E.at=[0,0,3];E.shade=26}if(SHOT&&e.at){E.at=e.at;E.shade=e.shade||24}G3.begin(e,E);draw();if(title&&!SHOT||SHOT&&e.name)nameplate(e);G3.end({bloom:.8,dark:.6,light:1.13});
  tags(dt);if(!title)K.hud([[fm(S.c),t('cogs','çark')],[fm(S.inc),t('a minute','dakikada')],...(h.carry?[[h.carry+'/3',t('star rocks','yıldız taşı')]]:[]),[Object.keys(S.own).length+'/'+ITEMS.length,t('built','kuruldu')]])}
// ---------------------------------------------------------------- words that stand over things
const TG=[];function tags(dt){const box=$('tags');if(!box)return;const l=[];if(!title&&Kit.on){const s=S;for(const i of s.disc)if(deck(i.x,i.z)){const p=price(i),d=Math.hypot(s.h.x-i.x,s.h.z-i.z);if(d<16)l.push([i.x,near===i?1.15:.9,i.z,(near===i?'n ':'')+(s.c>=p?'ok':''),'<b>'+i.n+'</b>'+(near===i?'<small>'+i.d+'</small>':'')+'<i>'+COGS+(p?fm(p):t('free','bedava'))+'</i>'])}
    if(s.till>=1)l.push([TILL,2.7,BZ,'till','<i>'+COGS+fm(s.till)+'</i>']);if(s.h.carry)l.push([HOP[0],1.9,HOP[1],'till','<b>'+t('Drop them here','Buraya bırak')+'</b>'])}
  for(const p of pops){p.t+=dt;l.push([p.x,p.y+p.t*1.1,p.z,p.c?'pop big':'pop',p.s,1-clamp((p.t-.7)/.6,0,1)])}pops=pops.filter(p=>p.t<1.3);
  while(TG.length<l.length){const e=document.createElement('div');box.append(e);TG.push({e,h:'',c:''})}TG.forEach((g,i)=>{const o=l[i],q=o&&G3.spot(o[0],o[1],o[2]);if(!q||q[0]<-60||q[0]>innerWidth+60||q[1]<30){if(!g.off){g.off=1;g.e.style.display='none'}return}if(g.off){g.off=0;g.e.style.display=''}if(g.h!==o[4]){g.h=o[4];g.e.innerHTML=o[4]}if(g.c!==o[3]){g.c=o[3];g.e.className='tg '+o[3]}g.e.style.opacity=o[5]??1;g.e.style.zIndex=o[3][0]==='n'?3:1;const w=g.e.offsetWidth/2+6;g.e.style.transform='translate('+clamp(q[0],w,innerWidth-w).toFixed(1)+'px,'+q[1].toFixed(1)+'px) translate(-50%,-100%) scale('+clamp(11/q[2],.72,1).toFixed(2)+')'})}
/** What turns behind the title: one's own yard once it has grown a little, else the yard of this stage as it can be built. */
function shown(){const y=Kit.keep.y,n=y?Object.keys(y.own).length:0;title=1;open(n>3?y:{...blank(),own:Object.fromEntries(ITEMS.map(i=>[i.id,1])),till:400});wallN='';S.ro.t=6;S.h.z=3;for(let i=0;i<500;i++)step(.05,0,0,0);Bits.l=[]}
function play(fresh){const y=Kit.keep.y;if(fresh&&y&&Object.keys(y.own).length)Kit.keep.before=y;if(fresh)Kit.keep.y=null;title=0;open(fresh||!y?blank():{...blank(),...y});wallN='';pops=[];cam.X=cam.Y=cam.Z=null;cam.yaw=cam.ty=0;cam.tl=.5;S.h.a=0;near=null;const own=Object.keys(S.own);for(const k of own)S.born[k]=T-99;save()}
// pictures of the game for its page: ?pose=1..6 puts the yard and the eye where they are good to look at; nothing is saved then
let SHOT=null;const pose=+(/[?&]pose=(\d)/.exec(location.search)||[])[1]||0;
function shoot(n){const all=ITEMS.map(i=>i.id),upto=k=>Object.fromEntries(all.slice(0,all.indexOf(k)+1).map(k=>[k,1])),sets=[0,all.at(-1),'wash','dog','rocket','star','star'],own=upto(sets[n]||'star');if(n===6)delete own.glass;title=1;open({...blank(),own,till:260});wallN='';const h=S.h,V=[0,
    ()=>({x:15,y:9.5,z:21.5,yaw:.58,pitch:-.37,fov:.95,at:[-1,0,2],shade:25}),()=>({x:3.4,y:3.6,z:4.9,yaw:.42,pitch:-.27,fov:.95,at:[-1,0,-2],shade:12}),()=>({x:10.2,y:3.3,z:17.6,yaw:.66,pitch:-.2,fov:.95,at:[3,0,11],shade:13}),()=>({x:18.5,y:2.3,z:6.3,yaw:.5,pitch:.1,fov:1,at:[12,0,0],shade:15}),()=>({x:-8.2,y:3.2,z:3.8,yaw:.62,pitch:-.14,fov:1,at:[-13,0,-2],shade:14}),()=>({x:5.2,y:3.1,z:19.4,yaw:.22,pitch:-.15,fov:.98,at:[3,0,8],shade:17,name:1})];
  const go=(x,z,a,c=0)=>{h.x=x;h.z=z;h.a=a;h.carry=c};S.ro.t=n===4?10:5;for(let i=0;i<420;i++)step(.05,0,0,0);S.rk=S.rk.filter(r=>!r.fly);
  [0,()=>go(1.8,4.4,-.5,0),()=>go(1.1,-.2,2.5,1),()=>{go(3.6,13.1,-2.3,2);S.dog={x:5.3,z:13.5,a:.9,c:1,r:0};S.rk=[{x:2.2,z:11.2,y:.3,t:0,r:1},{x:7.4-1.2,z:9+6.4,y:3.6,t:0,r:2}]},()=>{go(14.9,1.6,.55)},()=>go(-10.6,-1.2,.9,3),()=>{go(4.9,14.3,PI+.3,1);S.dog={x:3.1,z:14.1,a:PI-.5,c:0,r:0}}][n]();h.still=0;
  const q=n===1||n===6?'star':'';h.step=.15;h.vx=h.vz=0;const d0={...S.dog};SHOT=dt=>{h.vx=h.vz=0;h.still=0;Object.assign(S.dog,d0);S.ro.t=n===6?15.25:n===4?10:5;S.ro.load=0;S.ro.y=n===6?2.9:0;return V[n]()};Bits.l=[];$('veil').style.display='none';for(const e of['lngc','lngx'])document.head.insertAdjacentHTML('beforeend','<style>#'+e+',#hud,#pads,#uc{display:none!important}</style>')}
