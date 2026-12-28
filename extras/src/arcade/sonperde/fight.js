/* Son Perde: the play itself. Bodies, blows, shots and what they leave behind. Nothing here touches the page. */
const GATE=6,GRAV=1500;
let L=null,RUN=null,S=null;
const V={h:null,foes:[],shots:[],bits:[],drops:[],pets:[],zones:[],nums:[],marks:[],t:0,stop:0,shake:0,flash:0,boss:null,slow:0,shadow:0,seen:null,kills:0,quake(a){V.shake=Math.max(V.shake,a)}};
const IN={x:0,y:0,p:{},hold:{},press(k){IN.p[k]=.15},take(k){if(IN.p[k]>0){IN.p[k]=0;return true}return false},clear(){IN.x=IN.y=0;IN.p={};IN.hold={}}};
const cell=(x,y)=>L.at(Math.floor(x/T),Math.floor(y/T));
const hard=(v,e)=>v===SOLID||v===BOARD||v===GATE&&!(e&&e.thin&&S.joints.incelme)||v===GATE+1;
const dist=(a,b)=>Math.hypot(a.x-b.x,(a.y-a.h/2)-(b.y-b.h/2));
/* ---------- moving ---------- */
function shift(e,dt){const n=Math.max(1,Math.ceil(Math.max(Math.abs(e.vx),Math.abs(e.vy))*dt/14));const d=dt/n;e.wall=0;const was=e.ground;e.ground=false;for(let i=0;i<n;i++){
  if(e.vx){const nx=e.x+e.vx*d,s=sgn(e.vx),edge=nx+s*e.w/2;let hit=false;for(let y=e.y-2;y>e.y-e.h;y-=14)if(hard(cell(edge,y),e)){hit=true;break}if(!hit&&hard(cell(edge,e.y-e.h+2),e))hit=true;if(hit){e.x=s>0?Math.floor(edge/T)*T-e.w/2-.01:Math.floor(edge/T)*T+T+e.w/2+.01;e.wall=s;if(!e.ghost)e.vx=e.bouncy?-e.vx*.7:0}else e.x=nx}
  const ny=e.y+e.vy*d;if(e.vy>=0){const r0=Math.floor((e.y-.01)/T),r1=Math.floor(ny/T);let land=null;for(let r=r0;r<=r1&&land===null;r++){if(r*T<e.y-.5)continue;for(const x of[e.x-e.w/2+2,e.x,e.x+e.w/2-2]){const v=L.at(Math.floor(x/T),r);if(hard(v,e)||(v===PLAT||v===ROPE&&e.ropeTop)&&!e.drop&&r*T>=e.y-.5){land=r;e.on=v;break}}}if(land!==null){e.y=land*T;e.land=e.vy;e.vy=0;e.ground=true}else e.y=ny}
  else{let hit=false;for(const x of[e.x-e.w/2+2,e.x+e.w/2-2])if(hard(cell(x,ny-e.h),e))hit=true;if(hit){e.y=(Math.floor((ny-e.h)/T)+1)*T+e.h+.01;e.vy=0}else e.y=ny}}
  if(e.ground&&!was&&e.onland)e.onland(e.land)}
/* ---------- the hero ---------- */
const dye=c=>RUN.dye[c]||0;
const has=n=>RUN.nak.includes(n);
const maxHp=()=>Math.round((100+(S.stitch.post||0)*10+dye('zer')*13+(dye('al')+dye('civit'))*6)*(has('can')?1.3:1));
const itemMul=(it,c)=>{const d=it.fx.includes('bilgin')?dye('al')+dye('civit')+dye('zer'):dye(c);return RANK[it.r].m*(1+.2*(it.l-1))*(1+.13*d)};
function newHero(x,y){return V.h={id:0,x,y,w:18,h:46,vx:0,vy:0,face:1,ground:false,tm:0,ph:0,st:'free',k:0,t:0,jumps:0,coyote:0,inv:0,combo:[0,0],ct:[0,0],cds:[0,0],hit:null,dodgeCd:0,rally:0,rallyT:0,lamp:S.stitch.fitilb?(S.stitch.fitilb>1?60:33):0,rage:0,rageT:0,fresh:0,hide:0,pose:{},shotN:0,curse:0,kbx:0,ghostT:0,trail:[],onland(v){if(v>420){dust(this.x,this.y,6);A.play('land')}if(this.st==='slam')slamLand()}}}
function hurtHero(d,src,o={}){const h=V.h;if(h.inv>0||h.st==='dead'||V.end)return false;const dir=src?sgn(h.x-src.x):-h.face;
  if(h.st==='guard'){const it=RUN.w[h.slot],w=WEAPON[it.id],front=!src||sgn((src.sx??src.x)-h.x)===h.face||o.all;if(front){if(h.t<w.par){A.play('parry');V.stop=.09;V.flash=.25;sparks(h.x+h.face*18,h.y-28,14,'#fff2c8');h.inv=.25;fill(has('dua')?25:6);if(w.mend)heal(maxHp()*w.mend);if(src&&src.f){stun(src,1.1);harm(src,w.d*1.6*itemMul(it,'zer'),{crit:1,dir:h.face,push:200,it})}return'parry'}d*=1-w.cut;A.play('block');h.vx=dir*120;sparks(h.x+h.face*18,h.y-28,6,'#f2ac6a')}}
  d*=1+.0*RUN.step;if(has('kalkan'))d*=.82;if(h.curse>0)d*=2;d=Math.max(1,Math.round(d));
  if(d>=RUN.hp&&has('inat')&&!RUN.stub){RUN.stub=1;RUN.hp=1;h.inv=1.4;A.play('lamp');V.flash=.4;num(h.x,h.y-60,0,'#ffd24a');return true}
  RUN.hp-=d;h.rally=Math.min(maxHp()-Math.max(0,RUN.hp),h.rally*.5+d*.65);h.rallyT=has('dikis')?6:3;h.inv=.55;V.stop=.05;V.quake(6);V.red=.35;num(h.x,h.y-56,d,'#ff5a3a');A.play('hurt');RUN.hits=(RUN.hits||0)+1;if(V.boss)V.boss.touched=1;stuffing(h.x,h.y-26,8);
  if(o.st==='fire')h.burn=2.4;if(has('soguk'))for(const f of V.foes)if(dist(f,h)<130)afflict(f,'ice',2);if(has('diken')&&src&&src.f)harm(src,14*(1+.2*RUN.step),{dir:-dir});
  const heavy=has('agir')&&h.st==='blow'&&WEAPON[RUN.w[h.slot].id].heavy;if(!heavy&&h.st!=='slam'&&h.st!=='climb'){h.st='hurt';h.t=0;h.vx=dir*(o.push||170);h.vy=Math.min(h.vy,-120)}
  if(RUN.hp<=0){RUN.hp=0;h.st='dead';h.t=0;h.vx=dir*160;h.vy=-260;V.slow=1.4;A.play('fall');V.end='dead';if(typeof GAME!=='undefined')GAME.fallen(src)}return true}
const heal=v=>{const b=RUN.hp;RUN.hp=Math.min(maxHp(),RUN.hp+v);const g=Math.round(RUN.hp-b);if(g>0)num(V.h.x,V.h.y-58,g,'#9be07a')};
const fill=v=>{V.h.lamp=Math.min(100,V.h.lamp+v*(has('bilge')?1.5:1))};
function heroStep(dt){const h=V.h;h.tm+=dt;h.t+=dt;for(const k in IN.p)IN.p[k]-=dt;for(const k of['inv','dodgeCd','coyote','fresh','hide','rageT','dropT'])h[k]=Math.max(0,(h[k]||0)-dt);for(let i=0;i<2;i++){if(h.cds[i]>0){h.cds[i]-=dt;if(h.cds[i]<=0)A.play('ready')}h.ct[i]-=dt}if(h.rageT<=0)h.rage=0;
  if(h.rallyT>0){h.rallyT-=dt;if(h.rallyT<=0)h.rally=0}else h.rally=0;if(h.burn>0){h.burn-=dt;if((h.bt=(h.bt||0)+dt)>.5){h.bt=0;if(RUN.hp>3)RUN.hp-=Math.max(1,maxHp()*.012);ember(h.x,h.y-20,3)}}
  h.drop=h.dropT>0;const sp=(has('hiz')?1.12:1)*(h.st==='guard'?.25:1),run=226*sp;let ax=Math.abs(IN.x)>.25?sgn(IN.x):0;
  if(h.st==='dead'||V.end==='win'){h.vx=near(h.vx,0,500*dt);h.vy+=GRAV*dt;shift(h,dt);return}
  if(h.st==='hurt'){if(h.t>.26)h.st='free'}
  if(h.st==='climb')return climb(h,dt);
  /* turning edge-on */
  if(h.st!=='dodge'&&h.st!=='slam'&&h.dodgeCd<=0&&(h.st!=='hurt'||h.t>.12)&&IN.take('dodge')){if(ax)h.face=ax;h.st='dodge';h.t=0;h.inv=Math.max(h.inv,.36);h.thin=1;h.vx=h.face*430;h.vy=Math.min(h.vy,0)*.3;A.play('turn');dust(h.x,h.y,4)}
  if(h.st==='dodge'){h.vx=h.face*lerp(450,260,h.t/.34);h.vy=h.ground?0:Math.min(h.vy+GRAV*.35*dt,120);if((h.ghostT-=dt)<0){h.ghostT=.05;h.trail.push({x:h.x,y:h.y,t:.25,f:h.face})}if(h.t>.34&&!hard(cell(h.x-6,h.y-20))&&!hard(cell(h.x+6,h.y-20))||h.t>.7){h.st='free';h.thin=0;h.dodgeCd=.14;h.fresh=1;h.vx=h.face*run*.8}}
  const free=h.st==='free',act=h.st==='blow';
  /* rope */
  if(free&&IN.y<-.5&&cell(h.x,h.y-20)===ROPE&&!(h.ropeT>0)){h.st='climb';h.vx=0;h.vy=0;return}h.ropeT=(h.ropeT||0)-dt;
  if(free&&IN.y>.6&&h.ground&&h.on===PLAT&&cell(h.x,h.y+T+4)===ROPE&&(h.dn=(h.dn||0)+dt)>.1){h.y+=6;h.st='climb';h.vx=h.vy=0;h.dn=0;return}
  if(IN.y>.75&&h.ground&&h.on===PLAT&&free){h.dn=(h.dn||0)+dt;if(h.dn>.16){h.dropT=.2;h.dn=0;h.y+=2}}else if(IN.y<=.6)h.dn=0;
  if(h.ground){h.coyote=.09;h.jumps=0}
  if((free||act||h.st==='guard')&&IN.p.jump>0){if(!h.ground&&IN.y>.55&&h.coyote<=0){IN.take('jump');h.st='slam';h.t=0;h.vx=0;h.vy=-160;A.play('up')}else if(h.ground&&IN.y>.55&&h.on===PLAT){IN.take('jump');h.dropT=.2;h.y+=2}else if(h.coyote>0||h.jumps<1){IN.take('jump');const second=h.coyote<=0;if(second)h.jumps++;h.vy=second?-500:-566;h.coyote=0;h.ground=false;h.jh=1;if(act&&h.t>.05||h.st==='guard')h.st='free';A.play(second?'jump2':'jump');if(second)ringFx(h.x,h.y,'#ffe9a8',26);else dust(h.x,h.y,4)}}
  if(h.jh&&!IN.hold.jump&&h.vy<-200&&h.vy>-560){h.vy*=.5;h.jh=0}if(h.vy>=0)h.jh=0;
  if(h.st==='slam'){h.thin=0;if(h.t>.16)h.vy=880;h.inv=Math.max(h.inv,.05)}
  if(free||h.st==='guard'){if(ax){if(h.st!=='guard')h.face=ax;h.vx=near(h.vx,ax*run*(LAW.slick?1.08:1)+(h.ground?LAW.drift:0),(h.ground?LAW.slick?1250:2600:1700)*dt)}else h.vx=near(h.vx,h.ground?LAW.drift:0,(h.ground?LAW.slick?620:2800:900)*dt)}else if(act){h.vx=near(h.vx,h.ground?0:ax*run*.6,(h.ground?1100:700)*dt)}else if(h.st==='hurt')h.vx=near(h.vx,0,500*dt);
  if(h.st!=='dodge'){h.vy+=GRAV*(h.vy>0?1.12:1)*dt;if(h.vy>760&&h.st!=='slam')h.vy=760}
  const vx0=h.vx;shift(h,dt);
  /* a hand on the ledge */
  if(h.wall&&!h.ground&&(free||act)&&ax===h.wall&&h.vy>-220){const wx=h.x+h.wall*(h.w/2+6),fy=Math.floor((h.y-8)/T);let top=null;for(let r=fy;r>=fy-1;r--)if(hard(L.at(Math.floor(wx/T),r),h)&&!hard(L.at(Math.floor(wx/T),r-1),h)&&!hard(L.at(Math.floor(wx/T),r-2),h)){top=r;break}if(top!==null&&h.y-top*T<44&&h.y-top*T>2){h.vy=-Math.sqrt(2*GRAV*(h.y-top*T+7));h.vx=vx0}}
  if(h.ground&&h.on!==SPIKE_&&cell(h.x,h.y-4)!==SPIKE_)h.safe=[h.x,h.y-1];h.ph+=Math.abs(h.vx)*dt*.062;if(h.ground&&Math.abs(h.vx)>60&&Math.floor(h.ph/Math.PI)!==h.lastStep){h.lastStep=Math.floor(h.ph/Math.PI);A.play('step')}
  if(cell(h.x,h.y-4)===SPIKE_&&h.inv<=0){hurtHero(maxHp()*.09+6,null);h.vy=-520;h.jumps=0}
  if(h.y>L.h*T+200){h.x=L.start[0];h.y=L.start[1];h.vy=0}
  /* hands */
  if(h.st==='free'||h.st==='guard'){for(let i=0;i<2;i++){const k=i?'b':'a',w=WEAPON[RUN.w[i]&&RUN.w[i].id];if(!w)continue;if(h.st==='guard'&&h.slot===i)continue;if((IN.p[k]>0||IN.hold[k]&&!w.guard)&&h.gap<=0){IN.take(k);blow(i);break}}
    for(let i=0;i<2;i++)if(IN.take(i?'s2':'s1'))useSkill(i);if(IN.take('sip'))sip();if(IN.take('lamp'))lampOut()}
  h.gap=(h.gap||0)-dt;if(h.st==='guard'&&!IN.hold[h.slot?'b':'a']&&h.t>.2){h.st='free'}
  if(h.st==='blow')blowStep(h,dt);if(h.st==='sip'){h.vx=near(h.vx,0,1500*dt);if(h.t>.55){h.st='free';RUN.flask--;heal(maxHp()*.55*(has('sofra')?1.4:1));A.play('heal');ringFx(h.x,h.y-24,'#9be07a',40)}}
  for(const q of h.trail)q.t-=dt;h.trail=h.trail.filter(q=>q.t>0)}
function climb(h,dt){h.thin=0;h.ground=false;const cx=Math.floor(h.x/T)*T+T/2;h.x=near(h.x,cx,200*dt);h.vy=Math.abs(IN.y)>.3?sgn(IN.y)*(IN.y<0?190:250):0;h.ph+=Math.abs(h.vy)*dt*.06;const ny=h.y+h.vy*dt;h.jumps=0;
  if(IN.p.jump>0&&!(Math.abs(IN.x)<.25&&IN.y<-.5)){IN.take('jump');h.st='free';h.vy=IN.y>.5?0:-500;h.vx=(Math.abs(IN.x)>.25?sgn(IN.x):0)*220;h.ropeT=.3;h.coyote=0;A.play('jump');return}if(IN.p.dodge>0){h.st='free';h.ropeT=.2;return}
  if(h.vy<0&&cell(h.x,ny-22)!==ROPE){/* out through the top */const r=Math.floor((ny-22)/T);if(L.at(Math.floor(h.x/T),r)===PLAT||!hard(L.at(Math.floor(h.x/T),r))){h.y=ny;if(cell(h.x,ny-2)!==ROPE&&cell(h.x,ny-2)!==PLAT){h.st='free';h.vy=-120;h.ropeT=.25}return}return}
  if(h.vy>0&&hard(cell(h.x,ny+1))){h.st='free';h.ground=true;return}if(h.vy>0&&cell(h.x,ny-6)!==ROPE&&cell(h.x,ny-6)!==PLAT){h.st='free';h.y=ny;return}h.y=ny}
function slamLand(){const h=V.h;h.st='free';h.t=0;V.quake(8);A.play('slam');dust(h.x,h.y,14);ringFx(h.x,h.y,'#ffd766',70);const m=(16+8*RUN.step)*(1+.05*(dye('al')+dye('zer')));for(const f of V.foes)if(Math.abs(f.x-h.x)<74&&Math.abs(f.y-h.y)<44)harm(f,m,{dir:sgn(f.x-h.x),push:200,stun:.5});
  if(S.joints.topuk){const cx=Math.floor(h.x/T),cy=Math.floor(h.y/T+.02);let b=false;for(let x=cx-3;x<=cx+3;x++)if(L.at(x,cy)===BOARD){L.set(x,cy,0);b=true;for(let i=0;i<5;i++)bit({x:(x+.5)*T,y:cy*T+8,vx:rnd(-160,160),vy:rnd(-260,-60),r:rnd(3,6),c:'#9a4e26',t:1})}if(b){A.play('crash');V.quake(12)}}}
/* ---------- the hero's blows ---------- */
function blow(i){const h=V.h,it=RUN.w[i],w=WEAPON[it.id];if(w.guard){h.st='guard';h.slot=i;h.t=0;h.gap=.1;A.play('swing');const b=w.set[0];strike(h,b,it,w);return}if(h.ct[i]<=0)h.combo[i]=0;const n=h.combo[i]%w.set.length;h.st='blow';h.slot=i;h.t=0;h.n=n;h.k=0;h.done=0;h.hitSet=new Set();h.phase='wind';h.spd=(it.fx.includes('cabuk')?1.15:1)*(has('hiz')?1.12:1);
  if(Math.abs(IN.x)>.25)h.face=sgn(IN.x);else if(w.far)aimFace(h)}
function aimFace(h){let b=null,bd=520;for(const f of V.foes){if(f.dead||f.hideme)continue;const d=Math.abs(f.x-h.x)+Math.abs(f.y-h.y)*1.5;if(d<bd&&sgn(f.x-h.x)===h.face){bd=d;b=f}}if(b)return;for(const f of V.foes){const d=Math.abs(f.x-h.x)+Math.abs(f.y-h.y)*1.5;if(!f.dead&&d<200){h.face=sgn(f.x-h.x);return}}}
function blowStep(h,dt){const it=RUN.w[h.slot],w=WEAPON[it.id],b=w.set[h.n],s=h.spd,wi=b[1]/s,ac=b[2]/s,re=b[3]/s;h.blow=b[0];
  if(h.t<wi){h.phase='wind';h.k=h.t/wi}else if(h.t<wi+ac){if(h.phase==='wind'){A.play(w.far?w.shot.pic==='saçma'?'bang':'shoot':w.heavy?'swingH':'swing');if(b[10]&&h.ground)h.vx=h.face*b[10]*2.6;if(w.far)fire(h,it,w,b)}h.phase='hit';h.k=(h.t-wi)/ac;if(!w.far)strike(h,b,it,w)}else{if(h.phase==='hit'&&w.wave&&h.n===1&&h.ground)wave(h,it,w);h.phase='rec';h.k=(h.t-wi-ac)/re;if(h.t>=wi+ac+re){h.st='free';h.combo[h.slot]++;h.ct[h.slot]=.55;h.gap=w.cd||0}
    /* a turn or a leap may cut the end short */}}
function boxOf(e,b){const x=b[0],w=b[2];return e.face>0?[e.x+x,e.y+b[1],w,b[3]]:[e.x-x-w,e.y+b[1],w,b[3]]}
const touch=(q,f)=>q[0]<f.x+f.w/2&&q[0]+q[2]>f.x-f.w/2&&q[1]<f.y&&q[1]+q[3]>f.y-f.h;
function strike(h,b,it,w){const q=boxOf(h,[b[4],b[5],b[6],b[7]]);h.hitSet=h.hitSet&&h.st==='blow'?h.hitSet:new Set();const L1=[];for(const f of V.foes)if(!f.dead&&!f.hideme&&!h.hitSet.has(f)&&touch(q,f))L1.push(f);for(const f of L1){h.hitSet.add(f);hitWith(f,it,w,b[8],{push:b[9],two:h.hitSet.size>1||L1.length>1,last:h.n===w.set.length-1,n:h.combo[h.slot],far:Math.abs(f.x-h.x)>b[4]+b[6]-34})}
  for(const s of V.shots)if(s.own==='f'&&!s.big&&s.x>q[0]-4&&s.x<q[0]+q[2]+4&&s.y>q[1]&&s.y<q[1]+q[3]&&!w.guard){s.life=0;sparks(s.x,s.y,4,'#ffe9a8')}
  for(const o of L.objs)if(o.k==='crate')0}
/* is this one a sure blow? */
function sure(f,w,o){const h=V.h,k=w.crit;if(h.hide>0||o.sure)return true;if(!k)return false;switch(k){case'third':return o.n%3===2;case'low':return f.hp<f.max*.5;case'back':return sgn(h.x-f.x)!==f.face&&!f.boss||f.boss&&f.stunT>0;case'stun':return f.stunT>0||f.fx.ice>0;case'shield':return !!f.shield;case'two':return o.two;case'far':return o.far;case'wall':return !!f.nearWall||hard(cell(f.x+h.face*(f.w/2+14),f.y-20));case'bleed':return f.fx.bleed>0;case'dash':return h.fresh>0;case'many':return V.foes.filter(q=>q.fx.bleed>0&&dist(q,h)<170).length>=3||f.boss&&f.fx.bleed>0;case'beat':return o.last;case'air':return !f.ground;case'fire':return f.fx.fire>0;case'back2':return !!o.back;case'long':return Math.abs(f.x-h.x)>210;case'close':return Math.abs(f.x-h.x)<100;case'marked':return(f.mark||0)>=3;case'bounced':return !!o.bounced;case'still':return Math.abs(f.vx)<12}return false}
function hitWith(f,it,w,pow,o){const h=V.h;const c=sure(f,w,o);let d=w.d*pow*itemMul(it,w.c)*rnd(.94,1.06);d*=bonus(f,it);if(c)d*=1.75;if(o.last&&has('uclu')&&!w.far)d*=1.45;if(w.crit==='marked')f.mark=(f.mark||0)+1;harm(f,d,{crit:c,dir:o.dir||h.face,push:(o.push||0)*(c?1.2:1),it,st:w.st,heavy:w.heavy||pow>=1.5,back:w.crit==='back'&&c});if(c&&has('kan'))heal(maxHp()*.015);if(!w.far&&!w.guard){V.stop=Math.max(V.stop,c?.075:w.heavy?.06:.035);V.quake(c?4:2)}}
function bonus(f,it){const h=V.h,a=it?it.fx:[];let m=1;if(a.includes('keskin'))m*=1.2;if(a.includes('ates2')&&f.fx.fire>0)m*=1.4;if(a.includes('buz2')&&f.fx.ice>0)m*=1.4;if(a.includes('zehir2')&&f.fx.poison>0)m*=1.4;if(a.includes('kan2')&&f.fx.bleed>0)m*=1.4;m*=1+.15*h.rage;if(has('ofke')&&RUN.hp<maxHp()*.5)m*=1.45;if(has('arka')&&h.fresh>0)m*=1.5;if(has('uzak')&&Math.abs(f.x-h.x)>160)m*=1.3;if(has('sabir')&&f.hp>=f.max)m*=1.6;return m}
function fire(h,it,w,b){const n=b[4]||1,sp=b[5]||.22;h.shotN++;const tw=has('cifte')&&h.shotN%4===0?2:1;let base=0;if(w.shot.aim||w.shot.home||w.far){const f=target(h,480);if(f){base=clamp(Math.atan2((f.y-f.h/2)-(h.y-30),Math.abs(f.x-h.x)),-.7,.7);if(w.shot.g)base-=Math.min(.35,Math.abs(f.x-h.x)*w.shot.g/(2*w.shot.sp*w.shot.sp))}}
  for(let k=0;k<n*tw;k++){const a=base+(n>1?(k%n-(n-1)/2)*sp/Math.max(1,n-1)*(n>3?1:1.6):0)+(k>=n?.06:0);V.shots.push({own:'h',x:h.x+h.face*16,y:h.y-30-(k>=n?7:0),vx:Math.cos(a)*w.shot.sp*h.face,vy:Math.sin(a)*w.shot.sp,...w.shot,it,w,seen:new Map(),a:0,x0:h.x,t:0,left:w.shot.pierce||0,bn:w.shot.bounce||0})}if(w.push&&!h.ground===false)h.vx-=h.face*w.push;V.quake(w.shot.boom?6:1)}
function target(h,R){let b=null,bd=R;for(const f of V.foes){if(f.dead||f.hideme||sgn(f.x-h.x)!==h.face)continue;const d=Math.abs(f.x-h.x)+Math.abs(f.y-h.y)*1.4;if(d<bd&&Math.abs(f.y-h.y)<260&&sight(h.x,h.y-30,f.x,f.y-f.h/2)){bd=d;b=f}}return b}
function sight(x0,y0,x1,y1){const n=Math.ceil(Math.hypot(x1-x0,y1-y0)/20);for(let i=1;i<n;i++)if(hard(cell(lerp(x0,x1,i/n),lerp(y0,y1,i/n))))return false;return true}
function wave(h,it,w){V.zones.push({k:'wave',x:h.x+h.face*50,y:h.y,vx:h.face*330,t:.6,own:'h',it,w,seen:new Set(),r:22})}
/* ---------- the lamp behind the screen ---------- */
function lampOut(){const h=V.h;if(h.lamp<100){A.play('no');return}h.lamp=0;V.shadow=1.1;V.stop=.12;V.flash=.8;V.quake(14);h.inv=1.3;A.play('lamp');for(const s of V.shots)if(s.own==='f')s.life=0;const m=(70+26*RUN.step)*(1+.06*(dye('al')+dye('civit')+dye('zer')));for(const f of V.foes)if(!f.dead&&Math.abs(f.x-h.x)<380&&Math.abs(f.y-h.y)<260)harm(f,m,{dir:sgn(f.x-h.x),push:320,stun:1.2,crit:1})}
function sip(){const h=V.h;if(RUN.flask<1||RUN.hp>=maxHp()){A.play('no');return}h.st='sip';h.t=0;A.play('sip')}
/* ---------- tools ---------- */
function useSkill(i){const h=V.h,it=RUN.s[i];if(!it||h.cds[i]>0){A.play('no');return}const k=SKILL[it.id],m=itemMul(it,k.c)*(has('tuzakci')?1.35:1)*(it.fx.includes('keskin')?1.2:1),D=k.d*m,wd=it.fx.includes('cifte')?1.5:1;h.cds[i]=h.cdm=k.cd*(it.fx.includes('seri')?.8:1)*(has('donus')?.8:1);h.cdm2=h.cdm2||[];h.cdm2[i]=h.cds[i];h.cast=.22;A.play('tool');const f=h.face,X=h.x,Y=h.y;
  switch(it.id){case'fici':V.shots.push({own:'h',x:X+f*14,y:Y-22,vx:f*260,vy:-190,g:800,r:10,life:1.15,pic:'fici',spin:7,bn:3,soft:1,boom:92*wd,bd:D,it,t:0,a:0,seen:new Map(),left:0});break;
   case'kapan':for(let q=0;q<2;q++)V.pets.push({k:'kapan',x:X+f*(30+q*46),y:Y-14,vy:0,h:10,w:20,t:14,D,it});break;
   case'nobetci':V.pets.push({k:'nobetci',x:X+f*26,y:Y-10,vy:0,w:16,h:26,t:11,cd:0,D,it,face:f});break;
   case'serbet':ringFx(X,Y-24,'#a0e0ea',120*wd);A.play('ice');for(const q of V.foes)if(dist(q,h)<130*wd){harm(q,D,{it,dir:sgn(q.x-X)});afflict(q,'ice',4.5)}for(const s of V.shots)if(s.own==='f'&&Math.hypot(s.x-X,s.y-Y)<140)s.life=0;break;
   case'testi':V.shots.push({own:'h',x:X+f*14,y:Y-30,vx:f*250,vy:-240,g:800,r:9,life:3,pic:'testi',spin:8,oil:1,bd:D,wd,it,t:0,a:0,seen:new Map(),left:0});break;
   case'koruk':A.play('wind');for(let q=0;q<14;q++)bit({x:X+f*20,y:Y-rnd(6,46),vx:f*rnd(300,620),vy:rnd(-30,30),r:rnd(2,4),c:'#fff2c8',t:.4,g:0,glow:1});for(const q of V.foes)if(sgn(q.x-X)===f&&Math.abs(q.x-X)<190*wd&&Math.abs(q.y-Y)<70)harm(q,D,{it,dir:f,push:620,stun:.5});for(const s of V.shots)if(s.own==='f'&&sgn(s.x-X)===f&&Math.abs(s.x-X)<200){s.own='h';s.vx=Math.abs(s.vx)*f;s.bd=D;s.seen=new Map();s.left=0;s.it=it}break;
   case'topac':V.pets.push({k:'topac',x:X+f*20,y:Y-10,vx:f*190,vy:0,w:16,h:20,t:6,D,it,tick:0});break;
   case'zurna':ringFx(X,Y-24,'#ffd766',230*wd);A.play('zurna');for(const q of V.foes)if(dist(q,h)<240*wd){harm(q,D,{it,dir:sgn(q.x-X),stun:1.8})}break;
   case'fener':h.aura=8;h.auraD=D;h.auraIt=it;break;case'boncuk':h.beads=9;h.beadD=D;h.beadIt=it;break;
   case'kanca':{const q=target(h,360);if(q){A.play('hook');V.marks.push({k:'rope',a:h,b:q,t:.25});harm(q,D,{it,dir:-f,stun:.7});if(!q.big&&!q.boss){q.vx=-f*Math.min(620,Math.abs(q.x-X)*3.2);q.vy=-160;q.kb=.3}else{h.vx=f*560;h.vy=-160;h.inv=.3}}else{h.cds[i]=.6}break}
   case'hacivat':V.pets.push({k:'hacivat',x:X+f*30,y:Y-10,vy:0,w:18,h:28,t:9,it,sw:0});break;
   case'ucurtma':{A.play('zap');const q=V.foes.filter(q=>!q.dead&&dist(q,h)<320).sort((a,b)=>dist(a,h)-dist(b,h)).slice(0,it.fx.includes('cifte')?8:4);let p={x:X,y:Y-60,h:0};for(const g of q){V.marks.push({k:'bolt',x0:p.x,y0:p.y-(p.h||0)/2,x1:g.x,y1:g.y-g.h/2,t:.22});harm(g,D,{it,dir:sgn(g.x-X),stun:.4});p=g}break}
   case'tekir':V.pets.push({k:'tekir',x:X-f*16,y:Y,vx:0,vy:0,w:20,h:20,t:14,D,it,face:f,ph:0,tm:0,ground:1,st:''});break;
   case'duman':h.hide=4;for(let q=0;q<16;q++)bit({x:X+rnd(-20,20),y:Y-rnd(0,50),vx:rnd(-60,60),vy:rnd(-60,10),r:rnd(6,13),c:'#a09488',t:1,g:-20,fade:1});for(const q of V.foes)q.lost=2.5;break;
   case'suluk':h.leech=6;h.leechD=D;h.leechIt=it;break}
  if(it.fx.includes('buzlu'))for(const q of V.foes)if(dist(q,h)<100)afflict(q,'ice',1.5)}
/* ---------- pain ---------- */
function afflict(f,k,t){if(f.dead)return;if(k==='ice'&&f.boss)t*=.35;if(k==='stun')return stun(f,t);f.fx[k]=Math.max(f.fx[k]||0,t);if(k==='fire'&&f.fx.oil>0)f.fx.fire=t*1.8}
function stun(f,t){if(f.dead)return;if(f.boss){f.dazed=(f.dazed||0)+t;if(f.dazed<4.2)return;f.dazed=0;t=2.2;A.play('daze')}f.stunT=Math.max(f.stunT||0,t);f.st='stun';f.t=0;f.atk=null}
function harm(f,d,o={}){const h=V.h;if(f.dead||f.immune)return;const it=o.it,a=it?it.fx:[];
  if(f.shield&&!(f.stunT>0)&&!(f.broke>0)&&o.dir&&o.dir!==f.face&&f.st!=='rec'&&!o.back){if(o.heavy){f.broke=3;stun(f,.8);A.play('crash')}else{d*=.15;A.play('clank');sparks(f.x+f.face*f.w*.6,f.y-f.h*.55,6,'#f2ac6a');o.push*=.3}}
  if(f.shell&&f.st!=='rec'&&!(f.stunT>0)&&!o.heavy){d*=.35;A.play('clank')}if(f.thorn&&o.melee)0;
  if(f.fx.ice>0&&!f.boss)d*=1.15;if(f.guardT>0)d*=.4;d=Math.max(1,Math.round(d));f.hp-=d;f.flash=.12;f.hurtT=1;f.awake=1;num(f.x+rnd(-8,8),f.y-f.h-4,d,o.crit?'#ffd24a':'#fff6dc',o.crit);A.play(o.crit?'crit':'hit');sparks(f.x-(o.dir||0)*f.w*.3,f.y-f.h*.5,o.crit?9:4,o.crit?'#ffe9a8':'#ffcf8a');stuffing(f.x,f.y-f.h*.5,o.crit?4:2);
  if(!o.dot){fill(Math.min(5,(o.crit?1.9:1.1)*(a.includes('ince')?1.6:1)));if(h.rally>0){const g=Math.min(h.rally,d*.16+1);h.rally-=g;RUN.hp=Math.min(maxHp(),RUN.hp+g)}}
  if(o.st)afflict(f,...o.st);if(a.includes('alevli'))afflict(f,'fire',2.4);if(a.includes('buzlu'))afflict(f,'ice',1.2);if(a.includes('zehirli'))afflict(f,'poison',3.5);if(a.includes('kanli'))afflict(f,'bleed',2.5);
  if(a.includes('yay2')&&!o.jumped&&!o.dot&&Math.random()<.35){const q=V.foes.find(q=>q!==f&&!q.dead&&dist(q,f)<130);if(q){V.marks.push({k:'bolt',x0:f.x,y0:f.y-f.h/2,x1:q.x,y1:q.y-q.h/2,t:.18});harm(q,d*.4,{jumped:1,dot:1})}}
  if(o.stun)stun(f,o.stun);if(has('son')&&!f.boss&&f.hp>0&&f.hp<f.max*.18)f.hp=0;
  if(f.hp<=0)return fell(f,o);
  if(!f.boss&&!o.dot){const k=f.big?.35:1;if(o.push&&!f.still&&!f.fly){f.vx=(o.dir||0)*o.push*k;f.kb=.14}else if(o.push&&f.fly){f.vx+=(o.dir||0)*o.push*.7;f.kb=.16}if(o.push>300&&!f.still)f.nearWall=.5;if((!f.big||o.crit)&&f.st!=='stun'&&(f.st!=='hit')&&(f.poise=(f.poise||0)+1)<5){f.st='hurt';f.t=0;f.atk=null;f.cd=Math.max(f.cd,.25)}else if(f.poise>=5)f.poise-=.0}}
function fell(f,o={}){f.dead=1;f.hp=0;const h=V.h;V.kills++;RUN.kills++;if(typeof BURST!=='undefined')BURST(f,o.dir||1);A.play(f.boss?'bossfall':'snap');V.quake(f.big||f.elite?6:3);
  if(h.curse>0){h.curse--;if(!h.curse){A.play('up');num(h.x,h.y-66,0,'#9be07a')}}if(has('kizil')){h.rage=Math.min(4,h.rage+1);h.rageT=6}if(has('nefes'))for(let i=0;i<2;i++)h.cds[i]=Math.max(0,h.cds[i]-.6);
  const a=o.it?o.it.fx:[];if(a.includes('emici'))heal(maxHp()*.012);if(a.includes('patlak'))setTimeout0(()=>blast(f.x,f.y-f.h/2,60,f.max*.22,'h'));
  if(f.boss){V.boss=null;V.shots=V.shots.filter(s=>s.own==='h');for(const q of V.foes)if(q!==f&&!q.dead)fell(q);GAME.bossDown(f);return}
  const mul=(has('bolluk')?1.6:1)*(a.includes('bol')?1.4:1),R=Math.random;const c=Math.round((4+3*RUN.step)*(f.elite?6:1)*mul*rnd(.7,1.4));if(!f.called){coins(f.x,f.y-f.h/2,c);const il=f.elite?6:R()<.42?1:0;for(let i=0;i<il;i++)drop('ilmek',f.x,f.y-f.h/2,1);if(f.elite)itemDrop(f.x,f.y-20,rollItem({rank:1+(R()<.5)}));else if(R()<.016)itemDrop(f.x,f.y-20,rollItem());if(R()<(f.elite?.6:.022))patternDrop(f.x,f.y-20);if(R()<.035)drop('ekmek',f.x,f.y-20,1)}
  if(f.onfell)f.onfell()}
const later=[];const setTimeout0=(fn,t=.01)=>later.push([t,fn]);
function blast(x,y,r,d,own,o={}){A.play('boom');V.quake(r/9);V.flash=Math.max(V.flash,.12);ringFx(x,y,'#ffb43a',r);for(let i=0;i<12;i++)bit({x,y,vx:rnd(-1,1)*r*4,vy:rnd(-1,.4)*r*4,r:rnd(4,9),c:pick(['#ffb43a','#d0420c','#ffe9a8']),t:rnd(.2,.5),g:-100,glow:1});V.marks.push({k:'boom',x,y,r,t:.22});if(own==='h'||own==='a'){for(const f of V.foes)if(!f.dead&&Math.hypot(f.x-x,f.y-f.h/2-y)<r+f.w/2)harm(f,d,{dir:sgn(f.x-x),push:240,it:o.it,heavy:1})}if(own==='f'||own==='a'){const h=V.h;if(Math.hypot(h.x-x,h.y-24-y)<r+8)hurtHero(o.hd||d,{x,y,h:0,kind:o.kind},{push:260,all:1,st:o.st})}}
/* ---------- what lies on the floor ---------- */
function drop(k,x,y,n,e={}){V.drops.push({k,x,y,vx:rnd(-90,90),vy:rnd(-300,-140),n,t:0,w:10,h:8,bouncy:1,...e})}
function coins(x,y,c){let n=Math.min(9,Math.ceil(c/6));for(let i=0;i<n;i++)drop('akce',x,y,Math.ceil(c/n))}
function itemDrop(x,y,it){if(!it)return;L.objs.push({k:'item',x,y:y,it,vy:-200,loose:1,w:16,h:14})}
function patternDrop(x,y){const l=Object.keys(PATTERN).filter(k=>S.pattern[k]==null&&!RUN.pat.includes(k));if(!l.length)return;drop('kalip',x,y,1,{id:pick(l)})}
/* deals a thing from what has been stitched so far */
function rollItem(o={}){const pool=[...START_POOL,...Object.keys(PATTERN).filter(k=>S.pattern[k]===1)];let l=pool.filter(k=>o.kind==='w'?WEAPON[k]:o.kind==='s'?SKILL[k]:true);if(o.kind==='far')l=pool.filter(k=>WEAPON[k]&&WEAPON[k].far);const own=[...RUN.w,...RUN.s].filter(Boolean).map(i=>i.id);const fresh=l.filter(k=>!own.includes(k));const id=o.id||pick(fresh.length?fresh:l),R=Math.random()-(RUN.step*.012);const r=Math.min(3,Math.max(o.rank??0,R<.05?3:R<.2?2:R<.5?1:0));return makeItem(id,r,lvlNow()+(o.l||0))}
const lvlNow=()=>1+ROAD.slice(0,RUN.step+1).filter(q=>q.p).length-1+0;
function makeItem(id,r,l){const w=WEAPON[id]?'w':'s',g=WEAPON[id]&&WEAPON[id].guard;const k=Object.keys(AFFIX).filter(a=>AFFIX[a][w]&&!(g&&['cabuk'].includes(a)));const fx=[];while(fx.length<RANK[r].a){const a=pick(k);if(!fx.includes(a))fx.push(a)}return{id,r,l:Math.max(1,l),fx}}
/* ---------- the rest of the world ---------- */
function shotsStep(dt){const h=V.h;for(const s of V.shots){s.t+=dt;s.life-=dt;s.a+=(s.spin||0)*dt*sgn(s.vx||1);if(s.g)s.vy+=s.g*dt;
  if(s.back&&s.own==='h'){const k=s.t/.42;if(k>.5&&!s.home2){s.home2=1;s.seen=new Map();s.bk=1;s.life=2}if(s.home2){const dx=h.x-s.x,dy=h.y-28-s.y,d=Math.hypot(dx,dy)||1;s.vx=lerp(s.vx,dx/d*560,8*dt);s.vy=lerp(s.vy,dy/d*560,8*dt);if(d<20)s.life=0}}
  if(s.home){let b=null,bd=300;if(s.own==='h'){for(const f of V.foes)if(!f.dead&&!f.hideme&&!s.seen.has(f)){const d=Math.hypot(f.x-s.x,f.y-f.h/2-s.y);if(d<bd){bd=d;b=[f.x,f.y-f.h/2]}}}else b=[h.x,h.y-24];if(b){const a=Math.atan2(b[1]-s.y,b[0]-s.x),v=Math.hypot(s.vx,s.vy);let c=Math.atan2(s.vy,s.vx),d=a-c;while(d>Math.PI)d-=TAU;while(d<-Math.PI)d+=TAU;c+=clamp(d,-s.home*dt,s.home*dt);s.vx=Math.cos(c)*v;s.vy=Math.sin(c)*v}}
  const n=Math.max(1,Math.ceil(Math.hypot(s.vx,s.vy)*dt/16));for(let i=0;i<n&&s.life>0;i++){s.x+=s.vx*dt/n;s.y+=s.vy*dt/n;const v=s.nowall?0:cell(s.x,s.y);if(hard(v)&&!s.home2||s.g&&s.own!=='x'&&v===PLAT&&s.vy>0&&(s.oil||s.cloud||s.fire||s.soft)){if((s.bn||0)>0){s.bn--;s.bounced=1;s.seen&&s.seen.clear();s.x-=s.vx*dt/n;s.y-=s.vy*dt/n;const hx=hard(cell(s.x+s.vx*dt/n,s.y));if(hx)s.vx*=s.soft?-.5:-1;else s.vy*=s.soft?-.45:-1;if(s.soft)s.vx*=.8;A.play('tick')}else{endShot(s,true);break}}
   if(s.own==='h'){for(const f of V.foes){if(f.dead||f.hideme)continue;if(Math.abs(s.x-f.x)<f.w/2+s.r&&s.y>f.y-f.h-s.r&&s.y<f.y+s.r){const last=s.seen.get(f);if(last!=null&&(!s.tick||s.t-last<s.tick))continue;s.seen.set(f,s.t);if(s.w)hitWith(f,s.it,s.w,1,{push:s.back?60:90,dir:sgn(s.vx),back:s.bk,bounced:s.bounced,n:0});else harm(f,s.bd||10,{it:s.it,dir:sgn(s.vx),push:100});if(s.boom||s.oil){endShot(s);break}if(s.left>0)s.left--;else{s.life=0;break}}}}
   else if(s.own==='f'&&Math.abs(s.x-h.x)<h.w/2+s.r&&s.y>h.y-h.h-s.r&&s.y<h.y+s.r){const r=hurtHero(s.dmg,{x:s.x,y:s.y,h:0,sx:s.x-s.vx,kind:s.kind},{st:s.st});if(r==='parry'){const w=WEAPON[RUN.w[h.slot].id];s.own='h';s.vx*=-1.3;s.vy*=-.6;s.bd=s.dmg*2*(w.mirror||1)*(1+.13*dye('zer'));s.seen=new Map();s.left=0;s.life=2;s.g=0;s.boom=0;s.cloud=0}else if(r){endShot(s);break}}}
  if(s.life<=0&&!s.ended)endShot(s,false,true);if(s.pic==='ates'||s.own==='h'&&s.it&&s.it.fx.includes('alevli'))if(Math.random()<.4)ember(s.x,s.y,1)}V.shots=V.shots.filter(s=>s.life>0)}
function endShot(s,wall,out){if(s.ended)return;s.ended=1;s.life=0;if(s.boom&&!(out&&!s.soft&&s.own==='h'&&s.w)){blast(s.x,s.y,s.boom,s.bd||s.dmg||(s.w?s.w.d*.6*itemMul(s.it,s.w.c):10),s.own,{it:s.it,hd:s.dmg,kind:s.kind})}else if(s.oil||s.fire){A.play('crash');V.zones.push({k:'fire',x:s.x,y:floorY(s.x,s.y-6),r:(s.oil?64:34)*(s.wd||1),t:s.oil?5:2.6,own:s.own,kind:s.kind,D:s.oil?s.bd*.35:s.dmg*.5,it:s.it,tk:0})}else if(s.cloud){A.play('puff');V.zones.push({k:'cloud',x:s.x,y:s.y,r:44,t:3.2,own:s.own,kind:s.kind,D:s.dmg*.55,tk:0,c:s.cloud})}else if(wall){sparks(s.x,s.y,3,'#ffe9a8');A.play('tick')}}
function floorY(x,y){for(let i=0;i<12;i++){const v=cell(x,y+i*T);if(hard(v)||v===PLAT)return Math.floor((y+i*T)/T)*T}return y}
function zonesStep(dt){const h=V.h;for(const z of V.zones){z.t-=dt;if(z.k==='wave'){z.x+=z.vx*dt;const fl=cell(z.x,z.y+6);if(hard(cell(z.x,z.y-10))||!(hard(fl)||fl===PLAT)){z.t=0;continue}if(Math.random()<.7)bit({x:z.x,y:z.y,vx:rnd(-30,30),vy:rnd(-180,-60),r:rnd(2,5),c:z.own==='h'?'#ffd766':'#d0420c',t:.35});if(z.own==='h'){for(const f of V.foes)if(!f.dead&&!z.seen.has(f)&&Math.abs(f.x-z.x)<f.w/2+z.r&&Math.abs(f.y-z.y)<30){z.seen.add(f);hitWith(f,z.it,z.w,.9,{push:160,dir:sgn(z.vx),n:0})}}else if(!z.seen.has(h)&&Math.abs(h.x-z.x)<h.w/2+z.r*.7&&h.y>z.y-20&&h.y<z.y+10){if(hurtHero(z.D,{x:z.x-sgn(z.vx)*20,y:z.y,h:0,kind:z.kind},{all:0}))z.seen.add(h)}continue}
  z.tk-=dt;if(z.k==='fire'&&Math.random()<.5)ember(z.x+rnd(-z.r,z.r),z.y-2,1);if(z.k==='cloud'&&Math.random()<.35)bit({x:z.x+rnd(-z.r,z.r)*.8,y:z.y+rnd(-z.r,z.r)*.6,vx:rnd(-12,12),vy:rnd(-20,6),r:rnd(7,13),c:z.c===2?'#2c1040':'#d8921e',t:.8,g:0,fade:1});if(z.tk>0)continue;z.tk=.4;const hitq=(x,y,hh)=>z.k==='fire'?Math.abs(x-z.x)<z.r&&Math.abs(y-z.y)<26:Math.hypot(x-z.x,y-hh/2-z.y)<z.r+8;if(z.own==='h'){for(const f of V.foes)if(!f.dead&&hitq(f.x,f.y,f.h)){harm(f,z.D,{it:z.it,dot:1});if(z.k==='fire')afflict(f,'fire',1.5)}}else if(hitq(h.x,h.y,h.h))hurtHero(z.D,z.kind?{x:z.x,y:z.y,h:0,kind:z.kind}:null,{push:40,st:z.k==='fire'?'fire':0})}V.zones=V.zones.filter(z=>z.t>0)}
function petsStep(dt){const h=V.h;for(const p of V.pets){p.t-=dt;if(p.k!=='tekir'){p.vy=(p.vy||0)+GRAV*dt;p.vx=p.vx||0;shift(p,dt)}
  if(p.k==='kapan'){if(p.ground&&!p.sh)for(const f of V.foes)if(!f.dead&&!f.fly&&Math.abs(f.x-p.x)<22&&Math.abs(f.y-p.y)<20){p.sh=1;p.t=1.4;A.play('clank');harm(f,p.D,{it:p.it,stun:1.6});break}}
  else if(p.k==='nobetci'){p.cd-=dt;let b=null,bd=300;for(const f of V.foes){const d=dist(f,p);if(!f.dead&&!f.hideme&&d<bd&&sight(p.x,p.y-18,f.x,f.y-f.h/2)){bd=d;b=f}}if(b){p.face=sgn(b.x-p.x);if(p.cd<=0){p.cd=.42;const a=Math.atan2(b.y-b.h/2-(p.y-17),b.x-p.x);V.shots.push({own:'h',x:p.x+p.face*10,y:p.y-17,vx:Math.cos(a)*560,vy:Math.sin(a)*560,r:4,life:.8,pic:'igne',bd:p.D,it:p.it,seen:new Map(),t:0,a:0,left:0});A.play('tick')}}}
  else if(p.k==='topac'){if(p.wall)p.vx=-p.wall*190;else p.vx=sgn(p.vx||1)*190;p.tick-=dt;const ah=cell(p.x+sgn(p.vx)*14,p.y+8);if(p.ground&&!(hard(ah)||ah===PLAT))p.vx*=-1;if(p.tick<=0){p.tick=.18;for(const f of V.foes)if(!f.dead&&Math.abs(f.x-p.x)<f.w/2+16&&f.y>p.y-34&&f.y-f.h<p.y)harm(f,p.D,{it:p.it,dir:sgn(p.vx),push:50})}}
  else if(p.k==='hacivat'){p.sw=near(p.sw,0,3*dt);for(const f of V.foes)if(!f.boss&&dist(f,p)<260)f.lure=p}
  else if(p.k==='tekir'){p.tm+=dt;p.cd=(p.cd||0)-dt;let b=null,bd=260;for(const f of V.foes){const d=dist(f,p);if(!f.dead&&!f.hideme&&d<bd){bd=d;b=f}}const gx=b?b.x:h.x-h.face*34;if(Math.hypot(p.x-h.x,p.y-h.y)>420){p.x=h.x;p.y=h.y}const dx=gx-p.x;p.vx=Math.abs(dx)>16?sgn(dx)*250:0;if(p.vx)p.face=sgn(dx);p.vy+=GRAV*dt;if(p.ground&&(p.wall||b&&b.y<p.y-30&&Math.abs(dx)<90||!b&&h.y<p.y-40&&h.ground))p.vy=-560;shift(p,dt);p.ph+=Math.abs(p.vx)*dt*.09;if(b&&bd<44&&p.cd<=0){p.cd=.45;harm(b,p.D,{it:p.it,dir:p.face,st:['bleed',2]});A.play('meow')}}}
  V.pets=V.pets.filter(p=>p.t>0);
  if(h.aura>0){h.aura-=dt;h.aT=(h.aT||0)-dt;if(Math.random()<.3)ember(h.x+rnd(-50,50),h.y-rnd(0,50),1);if(h.aT<=0){h.aT=.35;for(const f of V.foes)if(!f.dead&&dist(f,h)<96){harm(f,h.auraD,{it:h.auraIt,dot:1});afflict(f,'fire',2)}}}
  if(h.beads>0){h.beads-=dt;h.bT=(h.bT||0)-dt;for(const s of V.shots)if(s.own==='f'&&!s.big&&Math.hypot(s.x-h.x,s.y-h.y+24)<52){s.life=0;s.ended=1;sparks(s.x,s.y,5,'#6aa6e0');A.play('tick')}if(h.bT<=0){h.bT=.3;for(const f of V.foes)if(!f.dead&&dist(f,h)<58)harm(f,h.beadD,{it:h.beadIt,dir:sgn(f.x-h.x),push:60})}}
  if(h.leech>0){h.leech-=dt;h.lT=(h.lT||0)-dt;if(h.lT<=0){h.lT=.5;let n=0;for(const f of V.foes)if(!f.dead&&dist(f,h)<130&&n<4){n++;harm(f,h.leechD,{it:h.leechIt,dot:1});V.marks.push({k:'leech',x0:f.x,y0:f.y-f.h/2,x1:h.x,y1:h.y-24,t:.3})}if(n)heal(maxHp()*.008*n)}}}
function dropsStep(dt){const h=V.h;for(const d of V.drops){d.t+=dt;const near_=Math.hypot(d.x-h.x,d.y-h.y+20);if(d.t>.45&&(near_<130||d.pull)){d.pull=1;const a=Math.atan2(h.y-24-d.y,h.x-d.x),v=280+d.t*260;d.x+=Math.cos(a)*v*dt;d.y+=Math.sin(a)*v*dt;if(near_<24){d.got=1;if(d.k==='akce'){RUN.coin+=d.n;A.play('coin')}else if(d.k==='ilmek'){RUN.ilmek+=d.n;A.play('thread')}else if(d.k==='ekmek'){heal(maxHp()*.08);A.play('eat')}else if(d.k==='kalip'){RUN.pat.push(d.id);A.play('got');GAME.note('kalip',d.id)}}}else{d.vy+=900*dt;shift(d,dt);if(d.ground){d.vx*=.86;if(d.land>160)d.vy=-d.land*.4}}}V.drops=V.drops.filter(d=>!d.got&&d.t<60)}
/* ---------- crumbs for the eye ---------- */
const bit=b=>{if(V.bits.length<260)V.bits.push({g:700,t:.5,r:3,c:'#fff',...b,T:b.t||.5})};
const dust=(x,y,n)=>{for(let i=0;i<n;i++)bit({x:x+rnd(-8,8),y:y-2,vx:rnd(-70,70),vy:rnd(-60,-10),r:rnd(3,6),c:'#e8c890',t:rnd(.25,.45),g:0,fade:1})};
const sparks=(x,y,n,c)=>{for(let i=0;i<n;i++){const a=rnd(0,TAU),v=rnd(80,320);bit({x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v,r:rnd(1.4,3),c,t:rnd(.14,.34),g:200,glow:1,ln:1})}};
const stuffing=(x,y,n)=>{for(let i=0;i<n;i++)bit({x,y,vx:rnd(-150,150),vy:rnd(-220,-30),r:rnd(1.5,3.4),c:pick(['#d9a265','#c86a2e','#8a4a22','#fbf0cc']),t:rnd(.4,.8),sq:1,a:rnd(0,6),va:rnd(-9,9)})};
const ember=(x,y,n)=>{for(let i=0;i<n;i++)bit({x:x+rnd(-4,4),y,vx:rnd(-20,20),vy:rnd(-120,-40),r:rnd(1.5,3.4),c:pick(['#ffb43a','#ff6a2a','#ffe9a8']),t:rnd(.3,.7),g:-60,glow:1})};
const ringFx=(x,y,c,r)=>V.marks.push({k:'ring',x,y,c,r,t:.32});
const num=(x,y,n,c,big)=>{if(V.nums.length>26)V.nums.shift();V.nums.push({x,y,n:String(n||''),c,big,t:.8})};
function bitsStep(dt){for(const b of V.bits){b.t-=dt;b.vy+=b.g*dt;b.x+=b.vx*dt;b.y+=b.vy*dt;if(b.va)b.a+=b.va*dt;if(b.sp&&b.vy>0&&hard(cell(b.x,b.y+6))){b.vy*=-.35;b.vx*=.6;b.va*=.5;if(Math.abs(b.vy)<40)b.vy=0}}V.bits=V.bits.filter(b=>b.t>0);for(const n of V.nums){n.t-=dt;n.y-=(n.t>.6?90:22)*dt}V.nums=V.nums.filter(n=>n.t>0);for(const m of V.marks)m.t-=dt;V.marks=V.marks.filter(m=>m.t>0)}
/* ---------- one beat of the play ---------- */
function beat(dt){V.t+=dt;RUN.time+=dt;if(V.stop>0){V.stop-=dt;dt*=.08}if(V.slow>0){V.slow-=dt;dt*=.35}V.shake=Math.max(0,V.shake-dt*28);V.flash=Math.max(0,V.flash-dt*2.4);V.red=Math.max(0,(V.red||0)-dt);V.shadow=Math.max(0,V.shadow-dt);
  heroStep(dt);LAW.step(dt);foesStep(dt);shotsStep(dt);zonesStep(dt);petsStep(dt);dropsStep(dt);bitsStep(dt);for(const q of later.splice(0)){q[0]-=dt;q[0]<=0?q[1]():later.push(q)}
  for(const o of L.objs)if(o.loose){o.vy+=900*dt;o.vx=0;const e=o;shift(e,dt);if(o.ground)o.loose=0}}
function clearStage(){V.sky=null;V.roll=0;V.dimK=0;V.dim=0;V.foes=[];V.shots=[];V.bits=[];V.drops=[];V.pets=[];V.zones=[];V.nums=[];V.marks=[];V.boss=null;V.end=null;V.stop=V.slow=V.shake=V.flash=V.red=V.shadow=0;later.length=0}
