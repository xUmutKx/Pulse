'use strict';
// Erlik's Gate: state, player, blows, foes
const KEY='erlik1';
const NEWSAVE=()=>({v:1,night:0,nail:0,key:0,bead:0,mirror:{},wlv:{sabre:0},own:{sabre:1},weapon:'sabre',decor:{},keeps:{},keep:'',runs:0,wins:0,deaths:0,kills:0,best:0,talk:{},seen:{},heat:0,opt:{sfx:1,music:1,shake:1},run:null});
let SV=NEWSAVE();
// a save that cannot be read is set aside, never written over
try{const r=localStorage.getItem(KEY);if(r){let ok=false;try{ok=JSON.parse(r).v===1}catch(e){}if(!ok)localStorage.setItem(KEY+'.old',r)}}catch(e){}
try{const s=JSON.parse(localStorage.getItem(KEY)||'null');if(s&&s.v===1)SV={...SV,...s,opt:{...SV.opt,...s.opt}}}catch(e){}
const store=()=>{try{localStorage.setItem(KEY,JSON.stringify(SV))}catch(e){}};
const G={mode:'boot',room:null,p:null,foes:[],spots:[],visit:{},shots:[],haz:[],parts:[],orbs:[],npcs:[],jars:[],bolts:[],run:null,paused:false,time:0,freeze:0,cleared:false,waves:[],waveT:0,fade:1,fadeTo:0,fadeCb:null,red:0,busy:false,frameDue:true};
const M={},SL={};
const pct=k=>(M[k]||0)/100;
const mir=k=>SV.mirror[k]||0;
const boonVal=(b,o)=>FLAT[b.k]?b.v*o.lv:(v=>v>=5?Math.round(v):Math.round(v*10)/10)(b.v*RARM[o.rar]*(1+.35*(o.lv-1)));
function calcMods(){for(const k in M)delete M[k];for(const k in SL)delete SL[k];const r=G.run;if(!r)return;
 for(const id in r.boons){const b=BOON[id],o=r.boons[id];if(!b)continue;if(b.s==='duo'){M[b.k]=1;continue}if(b.s==='p'||b.s==='leg'){M[b.k]=(M[b.k]||0)+(b.k==='revive'?b.v:b.k==='cloud'?o.lv:boonVal(b,o));continue}SL[b.s]={god:b.g,v:boonVal(b,o)}}
 const add=(k,v)=>M[k]=(M[k]||0)+v;add('dmg',mir('dmg')*5);add('armor',mir('armor')*4);add('castN',mir('cast'));add('dashN',mir('dash'));add('naraGain',mir('nara')*12);add('luck',mir('luck')*12);
 extraMods(add);if(r.keep==='sekiz')add('dmg',12);if(r.keep==='magpie')add('move',14);if(M.duo_wall)add('armor',18);
 const p=G.p;if(p){const mx=maxHp();if(p.hp>mx)p.hp=mx;p.max=mx}}
const maxHp=()=>{const r=G.run;return 100+mir('hp')*12+(r?r.extraHp||0:0)+(M.maxHp||0)+(r&&r.keep==='tepe'?35:0)};
const maxDash=()=>max(0,1+(M.dashN||0));
const maxCast=()=>3+(M.castN||0);

// ---------------- input
const In={mx:0,mz:0,atk:false,atkP:false,spec:false,cast:false,dash:false,nara:false,aim:null,pad:false};
// screen direction to the floor, the camera sits at a quarter turn
const toWorld=(sx,sy)=>[(sx+sy)*.7071,(-sx+sy)*.7071];

// ---------------- particles
function part(o){if(G.parts.length<420)G.parts.push(Object.assign({x:0,y:1,z:0,vx:0,vy:0,vz:0,life:.5,t:0,s:.2,s1:0,spr:S.glow,col:[1,1,1],al:1,add:false,rot:0,vr:0,g:0},o))}
function burst(x,y,z,n,col,spr,sp=4,s=.18,add=false){for(let i=0;i<n;i++){const a=Math.random()*TAU,v=sp*(.3+Math.random()*.7);part({x,y,z,vx:cos(a)*v,vz:sin(a)*v,vy:rnd(1,sp),g:11,life:rnd(.25,.6),s:s*rnd(.6,1.3),spr,col,add,rot:rnd(TAU),vr:rnd(-8,8)})}}
function ringFx(x,z,r,col,life=.35,add=true){part({x,y:.08,z,life,s:r*.3,s1:r*1.18,spr:S.ring,col,ground:true,add})}
function numFx(x,y,z,n,col,big){const s=String(max(1,Math.round(n))),h=big?.34:.23;part({x:x+rnd(-.25,.25),y,z:z+rnd(-.25,.25),vy:2.2,g:3.5,life:.65,num:s,s:h,col})}
function boltFx(x,z,y0=6){G.bolts.push({x,z,t:0,y0,seed:Math.random()*99});part({x,y:.1,z,life:.3,s:1.1,spr:S.crack,col:[.7,.9,1],ground:true,add:true});burst(x,.6,z,6,[.75,.92,1],S.streak,5,.22,true);Snd.play('zap')}

// ---------------- foes
function mkActor(model,wp){const rg=rigOf(model),a=new Actor(rg);const it=[{m:rg.mesh,bones:a.bones,ol:.0017,y:0}];if(wp)it.push({m:wmesh(wp,model),bones:a.bones,ol:.0015,y:0});return{a,it,kind:rg.par===QPAR?'quad':rg.par===HPAR?'man':'x'}}
const newSt=()=>({burn:0,burnD:0,burnN:0,burnAcc:0,stun:0,charm:0,mark:0,markV:0,weak:0,slow:0});
function mkFoe(k,x,z,o={}){const D0=FOES[k],r=G.run,depth=r?r.reg*5+r.depth:0;
 const hpk=(1+(r?r.reg:0)*.42+(r?r.depth:0)*.06)*(1+(r?r.heat:0)*.16),elite=!!o.elite;
 const snake=k==='leech';const A=mkActor(D0.model||k,D0.wp);
 const f={k,d:D0,x,z,y:0,yaw:PI/4,r:D0.r*(elite?1.15:1),hp:D0.hp*hpk*(elite?2.4:1),elite,A,tint:D0.tint,st:newSt(),state:'spawn',t:o.delay||.85,cd:rnd(.3,1.2),clip:null,ct:0,clipDur:.6,kx:0,kz:0,flash:0,ph:rnd(TAU),seed:rnd(9),run:0,sc:(elite?1.18:1)*(D0.size||1),alive:true,depth};
 f.max=f.hp;if(snake){f.trail=[];f.pts=Array.from({length:SN},(_,i)=>[x,.2,z-i*.15])}
 if(elite){for(const it of A.it){it.rim=[1,.85,.2];it.ol=.003;it.glowOl=1}f.armor=.2;crown(f,o.champ?2:1);if(o.champ){f.champ=1;f.hp=f.max=f.max*2.1;f.sc*=1.22;f.r*=1.15}}
 G.foes.push(f);part({x,y:.05,z,life:f.t,s:f.r*1.9,spr:S.rune,col:elite?[1,.8,.2]:[1,.25,.3],ground:true,vr:4,add:true,hold:true});return f}

const liveFoes=()=>G.foes.filter(f=>f.alive&&f.state!=='spawn'&&!f.hidden);
function nearest(x,z,max_=99,skip){let best=null,bd=max_;for(const f of G.foes){if(!f.alive||f.state==='spawn'||f.hidden||f===skip||(skip&&skip.has&&skip.has(f)))continue;const d=hyp(f.x-x,f.z-z)-f.r;if(d<bd){bd=d;best=f}}return best}

// ---------------- hurting foes
function zap(f,dmg,proc){if(!f||!f.alive)return;const d=dmg*(1+pct('shockDmg'));boltFx(f.x,f.z);hitFoe(f,d,{slot:'proc',quiet:true});if(M.duo_fireBolt)burn(f,8);
 if(M.twice&&!proc)G.haz.push({shape:'none',t:0,wind:.18,fire:()=>zap(f,dmg*M.twice/100,true)})}
function arcChain(from,dmg){const seen=new Set([from]);let cur=from;const n=2+(M.shockChain||0);for(let i=0;i<n;i++){const f=nearest(cur.x,cur.z,3.8,seen);if(!f)break;seen.add(f);const d=dmg*(1+pct('shockDmg'));G.bolts.push({a:[cur.x,1,cur.z],b:[f.x,1,f.z],t:0,seed:Math.random()*99});hitFoe(f,d,{slot:'proc',quiet:true});if(M.duo_fireBolt)burn(f,8);cur=f}if(seen.size>1)Snd.play('zap')}
function burn(f,dps){if(!f.alive)return;const s=f.st,cap=max(1,M.burnStack||1);if(s.burn<=0)s.burnN=0;s.burnN=min(cap,s.burnN+1);s.burnD=max(s.burnD*(s.burn>0?1:0),dps);s.burn=4*(1+pct('burnLong'))}
function stun(f,t){if(f.boss)t*=.25;f.st.stun=max(f.st.stun,t*(1+pct('stunLong')));if(!f.boss&&f.state==='wind'){f.state='chase';f.clip=null;dropHaz(f)}}
function charm(f,t){if(f.boss){f.st.weak=max(f.st.weak,t);return}f.st.charm=max(f.st.charm,t*(1+pct('markLong')));dropHaz(f);if(f.state==='wind'){f.state='chase';f.clip=null}}
function mark(f,v){f.st.mark=4*(1+pct('markLong'));f.st.markV=v}
function knock(f,ang,p){if(f.boss||f.d.spd===0||p<=0)return;const k=p*(1+pct('kb'))*2.6/(f.r>.7?2.2:1)/(f.elite?1.6:1);f.kx+=sin(ang)*k;f.kz+=cos(ang)*k;f.flung=.35;
 if(M.duo_wildfire&&f.st.burn>0){const o=nearest(f.x,f.z,3,f);if(o)burn(o,f.st.burnD)}}
function dropHaz(f){G.haz=G.haz.filter(h=>h.from!==f||h.keep)}

// the god of the slot lays its hand on the foe
function godTouch(f,slot,ang){const s=SL[slot];if(!s)return;const v=s.v;
 switch(s.god){
  case'od':if(slot==='atk'||slot==='spec'||slot==='nara')burn(f,v);break;
  case'ulgen':if(slot==='atk')arcChain(f,v);else if(slot==='spec')zap(f,v);else if(slot==='nara')G.haz.push({shape:'none',t:0,wind:rnd(.05,.5),fire:()=>zap(f,v)});break;
  case'umay':if(slot==='atk'&&Math.random()<.14)heal(v,true);break;
  case'kayra':if(slot==='atk')stun(f,.12);else if(slot==='spec')stun(f,1);else if(slot==='nara')stun(f,2);break;
  case'ayzit':if(slot==='atk')mark(f,v);else if(slot==='spec'){if(Math.random()<.45)charm(f,v)}else if(slot==='nara'||slot==='cast')charm(f,v);break;
  case'yel':if(slot==='atk')knock(f,ang,3);else if(slot==='spec'||slot==='nara')knock(f,ang,7);else if(slot==='cast')knock(f,ang,5);break}}

function hitFoe(f,base,o={}){if(!f.alive||f.state==='spawn'||f.hidden||f.invul)return false;const p=G.p,slot=o.slot||'atk',ang=o.ang===undefined?Math.atan2(f.x-p.x,f.z-p.z):o.ang,proc=slot==='proc';
 let m=1+pct('dmg');const SD={atk:'dmgAtk',spec:'dmgSpec',cast:'dmgCast',dash:'dmgDash',nara:'naraDmg'}[slot];if(SD)m+=pct(SD);
 const sl=SL[slot];if(sl&&sl.god==='kayra'&&(slot==='atk'||slot==='spec'||slot==='cast'))m+=sl.v/100;
 if(p.hp>=p.max*.8)m+=pct('highHp');if(p.hp<=p.max*.35)m+=pct('lowHp');if(f.boss)m+=pct('bossDmg');if(f.boss||f.elite)m+=pct('eliteDmg');if(f.hp>=f.max)m+=pct('firstHit');if(f.st.stun>0)m+=pct('stunDmg');
 if(f.st.mark>0)m*=1+(f.st.markV+(M.markDmg||0))/100;
 let d=base*m;if(sl&&sl.god==='yel'&&!proc&&slot!=='dash')d+=sl.v;
 let crit=false;if(!proc&&!o.dot){const ch=.04+pct('crit')+(M.duo_petal&&f.st.mark>0?.25:0);if(Math.random()<ch){crit=true;d*=1.6+pct('critDmg')}}
 d*=1-(f.armor||f.d&&f.d.armor||0);if(f.ward>0)d*=.5;
 if(f.k==='drowned'&&!proc&&!f.st.stun&&abs(angd(f.yaw,ang+PI))<1){d*=.45;burst(f.x+sin(f.yaw)*.5,1,f.z+cos(f.yaw)*.5,4,[.8,1,.7],S.shard,4,.14)}
 if(M.execute&&!f.boss&&f.hp-d<f.max*M.execute/100)d=f.hp+1;
 const dealt=min(d,f.hp);f.hp-=d;f.flash=.12;onHit(f,d,o);
 if(!o.quiet||d>6)numFx(f.x,1.7*f.sc+(f.boss?1:0),f.z,d,crit?[1,.85,.2]:o.dot?[1,.55,.2]:[1,1,1],crit);
 if(!o.dot){p.nara=min(100,p.nara+dealt*.09*(1+pct('naraGain')));if(!o.quiet){Snd.play(crit?'crit':'hit');burst(f.x-sin(ang)*f.r*.5,1,f.z-cos(ang)*f.r*.5,crit?9:5,G.room?PAL[G.room.reg].acc:[1,1,1],S.streak,7,.24,true);part({x:f.x,y:1,z:f.z,life:.14,s:crit?1.1:.7,spr:S.star,col:[1,.95,.8],add:true,rot:rnd(TAU)});G.freeze=max(G.freeze,crit?.06:.025);shake(crit?.14:.05)}}
 if(M.lifesteal&&!proc)heal(dealt*M.lifesteal/100,true,true);
 if(o.kb)knock(f,ang,o.kb);
 if(!proc&&!o.dot)godTouch(f,slot,ang);
 if(f.hp<=0&&f.alive)killFoe(f,ang);
 else if(!f.boss&&!proc&&!o.dot&&f.state==='chase'&&d>f.max*.18){f.clip='hurt';f.ct=0;f.clipDur=.3;f.state='rest';f.t=.3}
 return true}

function killFoe(f,ang){if(!f.alive)return;f.alive=false;f.state='dead';f.t=f.boss?2.4:.8;f.clip='die';f.ct=0;f.clipDur=.55;dropHaz(f);if(f.d&&f.d.spd){f.kx+=sin(ang||0)*4;f.kz+=cos(ang||0)*4}
 SV.kills++;if(G.run)G.run.kills++;Snd.play('die');burst(f.x,1,f.z,14,[.08,.02,.1],S.blot,5,.3);burst(f.x,1,f.z,10,PAL[G.room.reg].acc,S.shard,7,.2);part({x:f.x,y:.05,z:f.z,life:2.5,s:f.r*1.8,spr:S.splat,col:[.05,0,.05],al:.75,ground:true,rot:rnd(TAU),hold:true});
 const p=G.p;if(M.killBlast){const R=2.2*(1+pct('aoe'));ringFx(f.x,f.z,R,[.8,.9,1]);G.haz.push({shape:'none',t:0,wind:.08,fire:()=>{for(const o of liveFoes())if(hyp(o.x-f.x,o.z-f.z)<R+o.r)hitFoe(o,M.killBlast,{slot:'proc'})}})}
 if(M.burnSpread&&f.st.burn>0){const seen=new Set([f]);for(let i=0;i<M.burnSpread;i++){const o=nearest(f.x,f.z,4,seen);if(!o)break;seen.add(o);burn(o,f.st.burnD)}}
 if(M.duo_hearth&&f.st.burn>0)heal(3,true);
 onKill(f);if(M.killHeal&&Math.random()<.35)heal(M.killHeal,true);if(M.killNara)p.nara=min(100,p.nara+M.killNara);
 if(M.duo_motes&&Math.random()<.25)G.orbs.push({k:'mote',x:f.x,z:f.z,t:0});
 if(G.run&&!f.boss&&Math.random()<(f.elite?1:.22)){const n=Math.round((f.elite?22:4)*(1+pct('coinUp')));G.orbs.push({k:'akce',x:f.x,z:f.z,n,t:0})}}

// ---------------- the player
function mkPlayer(){const A=mkActor('hero',null),w=SV.weapon;A.it.push({m:wmesh(WEAPONS[w].mesh,'hero'),bones:A.a.bones,ol:.0015,y:0});
 return{x:0,z:0,yaw:PI*1.25,A,w,hp:100,max:100,act:null,combo:0,comboT:0,dashT:0,dashes:1,dashCd:0,dx:0,dz:0,casts:3,castT:0,specT:0,nara:0,iv:0,shield:0,shieldT:0,ph:0,run:0,buf:null,trailT:0,hits:new Set(),dead:0,vx:0,vz:0,cloudT:0}}
function heal(n,quietly,noNum){const p=G.p;if(!p||p.dead||n<=0)return;n*=1+pct('healUp');const before=p.hp;p.hp=min(p.max,p.hp+n);const got=p.hp-before;if(got>=1&&!noNum){numFx(p.x,2,p.z,got,[.4,1,.5]);part({x:p.x,y:1.4,z:p.z,vy:1,life:.6,s:.4,spr:S.plus,col:[.4,1,.55]})}if(!quietly)Snd.play('heal')}
function addShield(n){const p=G.p;const cap=M.bigShield||45;p.shield=min(cap,p.shield+n);p.shieldT=M.bigShield?9999:4}
function shake(v){if(SV.opt.shake)Cam.shake=max(Cam.shake,v)}

function hurtPlayer(dmg,from){if(dmg<=0)return false;const p=G.p;if(p.dead||p.iv>0||G.mode!=='room')return false;
 if(Math.random()<pct('dodge')){p.iv=.4;part({x:p.x,y:1.8,z:p.z,vy:1,life:.5,s:.4,spr:S.wave,col:[.8,1,1]});return false}
 let d=dmg*(1+(G.run?G.run.heat:0)*.1);if(from&&from.st&&from.st.weak>0)d*=1-min(.6,(.25+pct('weakAmt')));d*=1-min(.6,pct('armor'));
 if(p.shield>0){const a=min(p.shield,d);p.shield-=a;d-=a;if(a>0)ringFx(p.x,p.z,.9,[1,.9,.5])}
 p.iv=.65;if(d<=0){Snd.play('hit');return true}
 p.hp-=d;G.hurtHall=true;if(from&&from.aff&&from.aff.includes('drink'))from.hp=min(from.max,from.hp+d*4);p.nara=min(100,p.nara+d*.45*(1+pct('naraGain')));G.red=1;shake(.3);G.freeze=.06;Snd.play('hurt');numFx(p.x,2,p.z,d,[1,.3,.3],true);burst(p.x,1,p.z,8,[.9,.1,.15],S.drop,5,.2);
 if(navigator.vibrate&&SV.opt.shake)navigator.vibrate(30);
 if(from&&from.alive){if(M.thorns)hitFoe(from,M.thorns,{slot:'proc'});if(M.duo_guard)zap(from,60)}
 if(!p.act||p.act.type==='atk'){p.act={type:'hurt',clip:'hurt',t:0,dur:.22,done:{}}}
 if(p.hp<=0){const r=G.run;if(r.revives>0||M.revive&&!r.usedCradle){let k=.5;if(r.revives>0)r.revives--;else{r.usedCradle=1;k=M.revive/100}p.hp=p.max*k;p.iv=2.2;ringFx(p.x,p.z,4,[1,.9,.6],.6);burst(p.x,1.2,p.z,26,[1,.92,.7],S.feather,6,.25);for(const f of liveFoes())knock(f,Math.atan2(f.x-p.x,f.z-p.z),9);Snd.play('gift')}
   else{p.hp=0;p.dead=1;p.act={type:'die',clip:'die',t:0,dur:1.1,done:{}};Snd.play('die');G.haz.length=0;G.killer=from&&from.boss?from.k:'any';G.haz.push({shape:'none',t:0,wind:1.7,keep:true,fire:()=>fadeThen(()=>goHome(true))})}}
 return true}

// whom to swing at
function aimDir(range){const p=G.p;if(In.aim!==null)return In.aim;const mv=hyp(In.mx,In.mz)>.2,base=mv?Math.atan2(In.mx,In.mz):p.yaw;
 let best=null,bs=1e9;for(const f of G.foes){if(!f.alive||f.state==='spawn'||f.hidden)continue;const d=hyp(f.x-p.x,f.z-p.z)-f.r;if(d>range+1.2)continue;const da=abs(angd(base,Math.atan2(f.x-p.x,f.z-p.z))),s=d+da*(mv?2.2:.8);if(s<bs){bs=s;best=f}}
 p.tgt=best;return best?Math.atan2(best.x-p.x,best.z-p.z):base}
const atkSpeed=()=>1+pct('atkSpd');
function startAtk(){const p=G.p,w=WEAPONS[p.w];if(p.comboT<=0)p.combo=0;const c=shapeAtk(w.combo[p.combo%w.combo.length],p.combo%w.combo.length);p.combo++;
 p.yaw=aimDir(c.r||9);p.act={type:'atk',c,clip:c.clip,t:0,dur:c.dur/atkSpeed(),done:{},charge:0};Snd.play(c.kind==='shot'?'ui':p.w==='mace'?'heavy':c.kind==='cone'?'ui':'swing')}
function startSpec(){const p=G.p,w=WEAPONS[p.w],c=w.spec;if(p.specT>0)return Snd.play('no');p.specMax=c.cd*(1-min(.6,pct('specCd')));p.specT=p.specMax;p.yaw=aimDir(c.r||9);p.act={type:'spec',c,clip:c.clip,t:0,dur:c.dur/sqrt(atkSpeed()),done:{},yaw0:p.yaw};
 const s=SL.spec;if(s&&s.god==='umay')addShield(s.v);if(c.kind==='slam'){const t=p.tgt,dist=t?min(c.leap,hyp(t.x-p.x,t.z-p.z)):c.leap*.7;p.act.from=[p.x,p.z];p.act.to=[p.x+sin(p.yaw)*dist,p.z+cos(p.yaw)*dist]}if(c.kind==='rush'){p.iv=max(p.iv,.4);p.hits=new Set()}Snd.play('heavy')}
function startCast(){const p=G.p;if(p.casts<1||cursed('empty'))return Snd.play('no');p.casts--;p.yaw=aimDir(10);p.act={type:'cast',clip:'cast',t:0,dur:.34,done:{}}}
function startNara(){const p=G.p;if(p.nara<100||cursed('mute'))return Snd.play('no');p.nara=0;p.iv=max(p.iv,1.3);p.act={type:'nara',clip:'nova',t:0,dur:.95,done:{}};Snd.play('nara')}
function startDash(){const p=G.p;if(p.dashes<1||p.dashT>0)return;p.dashes--;if(p.dashCd<=0)p.dashCd=.7*(1-min(.6,pct('dashCd')));
 const mv=hyp(In.mx,In.mz)>.2,a=mv?Math.atan2(In.mx,In.mz):p.yaw;p.yaw=a;p.dx=sin(a);p.dz=cos(a);p.dashT=.19;p.iv=max(p.iv,.3);p.act={type:'dash',clip:'dash',t:0,dur:.24,done:{}};p.hits=new Set();Snd.play('dash');
 const s=SL.dash;if(s){if(s.god==='umay')addShield(s.v);if(s.god==='kayra'){ringFx(p.x,p.z,2.2,GODS.kayra.c);areaHit(p.x,p.z,2.2*(1+pct('aoe')),s.v,{slot:'dash',kb:3})}if(s.god==='ayzit'){ringFx(p.x,p.z,2.4,GODS.ayzit.c);for(const f of liveFoes())if(hyp(f.x-p.x,f.z-p.z)<2.6+f.r)f.st.weak=s.v}}
 if(M.blades)for(let i=0;i<M.blades;i++){const an=a+i/M.blades*TAU;shoot({x:p.x,z:p.z,a:an,speed:14,life:.35,dmg:14,slot:'proc',kind:'wave',pierce:9,col:GODS.yel.c})}}
function areaHit(x,z,r,dmg,o){let n=0;for(const f of liveFoes())if(hyp(f.x-x,f.z-z)<r+f.r){hitFoe(f,dmg,{ang:Math.atan2(f.x-x,f.z-z),...o});n++}breakJars(x,z,r);return n}
function sectorHit(x,z,yaw,r,arc,dmg,o){let n=0;for(const f of liveFoes()){const dx=f.x-x,dz=f.z-z,d=hyp(dx,dz);if(d>r+f.r)continue;if(d>f.r+.5&&abs(angd(yaw,Math.atan2(dx,dz)))>arc/2+Math.atan2(f.r,d))continue;hitFoe(f,dmg,{ang:Math.atan2(dx,dz),...o});n++}
 for(const j of G.jars.slice()){const d=hyp(j.x-x,j.z-z);if(d<r+.4&&abs(angd(yaw,Math.atan2(j.x-x,j.z-z)))<arc/2+.4)breakJar(j)}return n}
function laneHit(x,z,yaw,len,w,dmg,o){const sx=sin(yaw),sz=cos(yaw);for(const f of liveFoes()){const dx=f.x-x,dz=f.z-z,al=dx*sx+dz*sz,side=abs(dx*sz-dz*sx);if(al>-.4&&al<len+f.r&&side<w+f.r)hitFoe(f,dmg,{ang:yaw,...o})}
 for(const j of G.jars.slice()){const dx=j.x-x,dz=j.z-z,al=dx*sx+dz*sz;if(al>0&&al<len&&abs(dx*sz-dz*sx)<w+.4)breakJar(j)}}
function breakJar(j){const i=G.jars.indexOf(j);if(i<0)return;G.jars.splice(i,1);Snd.play('hit');burst(j.x,.5,j.z,10,hex('#c88a4a'),S.shard,5,.2);if(Math.random()<.6)G.orbs.push({k:'akce',x:j.x,z:j.z,n:3+flr(Math.random()*5),t:0});const o=G.room.obs.indexOf(j.ob);if(o>=0)G.room.obs.splice(o,1)}
function breakJars(x,z,r){for(const j of G.jars.slice())if(hyp(j.x-x,j.z-z)<r+.3)breakJar(j)}

function shoot(o){const a=o.a;G.shots.push(Object.assign({side:'p',x:0,z:0,y:1,vx:sin(a)*o.speed,vz:cos(a)*o.speed,life:1,t:0,r:.25,pierce:0,hit:new Set(),kind:'arrow',col:[1,.95,.8],yaw:a},o))}

function swingFx(p,c,i){const col=SL.atk?GODS[SL.atk.god].c:[1,.96,.85],r=c.r*(1+pct('reach'));const dirn=c.clip==='slashL'||c.clip==='punchL'?-1:1,a0=p.yaw-dirn*c.a/2,a1=p.yaw+dirn*c.a/2;
 part({arc:true,x:p.x,y:c.clip==='over'?.5:.95,z:p.z,r0:r*.4,r1:r,a0,a1,life:.17,col,row:i&1,add:false});part({arc:true,x:p.x,y:c.clip==='over'?.52:.97,z:p.z,r0:r*.75,r1:r*1.06,a0,a1,life:.12,col:[1,1,1],row:0,add:true})}

function fireAtk(p,c,a){const w=WEAPONS[p.w],lvl=1+(SV.wlv[p.w]||0)*.1,base=w.dmg*c.m*lvl,reach=1+pct('reach'),aoe=1+pct('aoe'),kb=c.kb||0;
 if(c.kind==='arc'){swingFx(p,c,p.combo);if(!sectorHit(p.x,p.z,p.yaw,c.r*reach,c.a,base,{slot:'atk',kb}))Snd.play('swing');if(p.w==='mace'){const x=p.x+sin(p.yaw)*1.7,z=p.z+cos(p.yaw)*1.7;shake(.18);Snd.play('slam');part({x,y:.06,z,life:.5,s:1.4,spr:S.crack,col:[0,0,0],ground:true,rot:rnd(TAU)})}}
 else if(c.kind==='lane'){laneHit(p.x,p.z,p.yaw,c.r*reach,c.w,base,{slot:'atk',kb});part({line:true,a:[p.x+sin(p.yaw)*.6,1,p.z+cos(p.yaw)*.6],b:[p.x+sin(p.yaw)*c.r*reach,1,p.z+cos(p.yaw)*c.r*reach],w:.3,life:.15,col:SL.atk?GODS[SL.atk.god].c:[1,.95,.85],spr:S.streak,add:true})}
 else if(c.kind==='cone'){Snd.play('drum');const r=c.r*reach*aoe;sectorHit(p.x,p.z,p.yaw,r,c.a,base,{slot:'atk',kb});for(let i=0;i<3;i++)part({arc:true,x:p.x,y:.5+i*.3,z:p.z,r0:.6,r1:.8,grow:r-.8,a0:p.yaw-c.a/2,a1:p.yaw+c.a/2,life:.24+i*.05,col:SL.atk?GODS[SL.atk.god].c:[1,.85,.45],row:1,add:true})}
 else if(c.kind==='shot'){Snd.play('bow');const k=a.charge,n=1+(M.projN||0)+(M.asp_bow1?2:0);for(let i=0;i<n;i++)shoot({x:p.x+sin(p.yaw)*.5,z:p.z+cos(p.yaw)*.5,a:p.yaw+(i-(n-1)/2)*.14,speed:c.speed*(1+k*.5),life:c.life*(1+k*.4),dmg:base*(1+k*1.4)*(M.asp_bow1?.55:1),slot:'atk',pierce:(M.pierce||0)+(k>.95?2:0)+(M.h_through?99:0),split:!!M.h_split,boltHit:!!M.asp_bow2&&k>.95,r:.25+k*.15,col:SL.atk?GODS[SL.atk.god].c:[1,.96,.8],big:k>.95})}
 afterAtk(p,c,a)}
function fireSpec(p,c,i){afterSpec(p,c,i);const w=WEAPONS[p.w],lvl=1+(SV.wlv[p.w]||0)*.1,base=w.dmg*c.m*lvl,aoe=1+pct('aoe'),col=SL.spec?GODS[SL.spec.god].c:[1,.9,.6],kb=c.kb||3;
 if(c.kind==='ring'){const r=c.r*aoe;areaHit(p.x,p.z,r,base/(c.at.length>1?1.6:1),{slot:'spec',kb});ringFx(p.x,p.z,r,col);if(p.w==='drum'){Snd.play('slam');shake(.25)}else{Snd.play('swing');part({arc:true,x:p.x,y:1,z:p.z,r0:r*.45,r1:r,a0:p.yaw+i*PI,a1:p.yaw+i*PI+TAU*.95,life:.22,col,row:i,add:false})}}
 else if(c.kind==='slam'){const r=c.r*aoe;areaHit(p.x,p.z,r,base,{slot:'spec',kb:9});ringFx(p.x,p.z,r,col,.45);Snd.play('slam');shake(.45);part({x:p.x,y:.06,z:p.z,life:1.2,s:r,spr:S.crack,col:[0,0,0],ground:true,rot:rnd(TAU)});burst(p.x,.3,p.z,18,[.2,.15,.15],S.shard,8,.22)}
 else if(c.kind==='shot'){Snd.play('bow');const n=c.n+(M.projN||0)*2;for(let j=0;j<n;j++)shoot({x:p.x,z:p.z,a:p.yaw+(j/(n-1)-.5)*c.spread,speed:c.speed,life:c.life,dmg:base,slot:'spec',pierce:M.pierce||0,col})}
 else if(c.kind==='boom'){Snd.play('bow');shoot({x:p.x,z:p.z,a:p.yaw,speed:c.speed,life:c.r/c.speed,dmg:base,slot:'spec',kind:'spear',pierce:99,r:.45,boom:true,col})}}
function fireCast(p){Snd.play('cast');const s=SL.cast,col=s?GODS[s.god].c:[.55,1,.95],n=1+(M.projN||0),big=s&&s.god==='kayra';
 for(let i=0;i<n;i++)shoot({x:p.x+sin(p.yaw)*.6,z:p.z+cos(p.yaw)*.6,a:p.yaw+(i-(n-1)/2)*.22,speed:13,life:.85,dmg:40,slot:'cast',kind:'soul',r:big?.6:.35,pierce:(M.pierce||0)+(s&&s.god==='yel'?5:0),col})}
function castBurst(x,z){const s=SL.cast;const col=s?GODS[s.god].c:[.55,1,.95];ringFx(x,z,1.4,col);burst(x,1,z,10,col,S.shard,5,.22,true);if(!s)return;const aoe=1+pct('aoe');
 if(s.god==='ulgen'){boltFx(x,z);areaHit(x,z,2.4*aoe,s.v*(1+pct('shockDmg')),{slot:'proc'})}
 else if(s.god==='od')G.haz.push({shape:'pool',side:'p',x,z,r:1.6*aoe,t:0,wind:0,linger:3.5,tick:0,keep:true,col,fire:o=>burn(o,s.v)});
 else if(s.god==='umay')G.haz.push({shape:'pool',side:'heal',x,z,r:1.7*aoe,t:0,wind:0,linger:4,tick:0,keep:true,col,heal:s.v})}
function fireNara(p){const R=5.6*(1+pct('aoe')),s=SL.nara,col=s?GODS[s.god].c:[1,.55,.2];shake(.55);Snd.play('slam');G.freeze=.09;
 ringFx(p.x,p.z,R,col,.55);ringFx(p.x,p.z,R*.66,[1,1,1],.4);burst(p.x,1.2,p.z,34,col,S.streak,12,.4,true);
 for(const h of G.shots.slice())if(h.side==='f')G.shots.splice(G.shots.indexOf(h),1);
 if(s&&s.god==='umay')heal(s.v);areaHit(p.x,p.z,R,85+(SV.wlv[p.w]||0)*8,{slot:'nara',kb:8})}

function updatePlayer(dt){const p=G.p,a=p.act,calm=G.mode!=='room';p.max=maxHp();
 p.iv=max(0,p.iv-dt);p.comboT-=dt;p.specT=max(0,p.specT-dt);
 if(p.shieldT>0){p.shieldT-=dt;if(p.shieldT<=0)p.shield=0}
 if(p.dashes<maxDash()){p.dashCd-=dt;if(p.dashCd<=0){p.dashes++;if(p.dashes<maxDash())p.dashCd=.7*(1-min(.6,pct('dashCd')))}}else p.dashes=maxDash();
 if(p.casts<maxCast()){p.castT+=dt;if(p.castT>=3.2*(1-min(.6,pct('castCd')))){p.castT=0;p.casts++}}else{p.casts=maxCast();p.castT=0}
 if(M.cloud&&!calm&&!G.cleared){p.cloudT+=dt;if(p.cloudT>6/M.cloud){const f=nearest(p.x,p.z,9);if(f){p.cloudT=0;zap(f,30)}}}
 // wishes: what was pressed, kept for a moment
 if(!p.dead&&!calm){if(In.dash)p.buf={k:'dash',t:.15};else if(In.nara)p.buf={k:'nara',t:.3};else if(In.spec)p.buf={k:'spec',t:.3};else if(In.cast)p.buf={k:'cast',t:.3};else if(In.atkP)p.buf={k:'atk',t:.3};
  const free=!a||a.type==='dash'&&a.t>.17||a.type==='atk'&&a.done.hit&&a.t>a.dur*.68||a.type==='cast'&&a.done.hit;
  if(p.buf){const k=p.buf.k;if(k==='dash'&&p.dashes>0&&p.dashT<=0&&(!a||a.type!=='nara'&&!(a.c&&a.c.kind==='slam'))){startDash();p.buf=null}
   else if(free&&k!=='dash'){({atk:startAtk,spec:startSpec,cast:startCast,nara:startNara})[k]();p.buf=null}
   else{p.buf.t-=dt;if(p.buf.t<=0)p.buf=null}}
  else if(In.atk&&free&&!WEAPONS[p.w].charge)startAtk();else if(In.atk&&!a&&WEAPONS[p.w].charge)startAtk()}
 let sp=5.3*(1+pct('move')),mv=hyp(In.mx,In.mz);if(p.dead||G.busy)mv=0;
 const act=p.act;
 if(act){act.t+=dt;const k=act.t/act.dur;
  if(act.type==='atk'){const c=act.c;sp*=.12;
   if(c.kind==='shot'&&In.atk&&k>.42&&!act.done.hit&&act.charge<1){act.t=act.dur*.42;act.charge=min(1,act.charge+dt*(M.h_draw?3:1.5));sp=2.2;if(In.aim!==null||mv>.3)p.yaw=aimDir(10);if(act.charge>=1&&!act.done.full){act.done.full=1;ringFx(p.x,p.z,.9,[1,.9,.5],.25);Snd.play('ui')}}
   if(c.step&&k>.3&&k<.55){const t=p.tgt;if(!t||hyp(t.x-p.x,t.z-p.z)>t.r+1.1){p.x+=sin(p.yaw)*c.step*dt*7;p.z+=cos(p.yaw)*c.step*dt*7}}
   if(!act.done.hit&&k>=.47){act.done.hit=1;fireAtk(p,c,act);p.comboT=act.dur*.6+.25}}
  else if(act.type==='spec'){const c=act.c;sp*=c.kind==='ring'&&p.w==='sabre'?.55:.08;
   if(c.kind==='slam'){const u=smooth((k-.22)/.58);p.x=lerp(act.from[0],act.to[0],u);p.z=lerp(act.from[1],act.to[1],u);p.y=sin(clamp((k-.22)/.6)*PI)*1.6;p.iv=max(p.iv,.1)}
   if(c.kind==='rush'){if(k>.15&&k<.85){const v=c.r*(M.h_hunt?1.5:1)/(act.dur*.7);p.x+=sin(p.yaw)*v*dt;p.z+=cos(p.yaw)*v*dt;for(const f of liveFoes())if(!p.hits.has(f)&&hyp(f.x-p.x,f.z-p.z)<f.r+c.w){p.hits.add(f);hitFoe(f,WEAPONS[p.w].dmg*c.m*(1+(SV.wlv[p.w]||0)*.1),{slot:'spec',ang:p.yaw})}breakJars(p.x,p.z,.6);p.trailT-=dt;if(p.trailT<=0){p.trailT=.04;part({x:p.x,y:1,z:p.z,life:.2,s:.9,spr:S.streak,col:SL.spec?GODS[SL.spec.god].c:[1,.6,.3],add:true,rot:rnd(TAU)})}}}
   else{const at=c.at||[.5];for(let i=0;i<at.length;i++)if(!act.done['h'+i]&&k>=at[i]){act.done['h'+i]=1;act.done.hit=1;fireSpec(p,c,i)}}}
  else if(act.type==='cast'){sp*=.25;if(!act.done.hit&&k>=.45){act.done.hit=1;fireCast(p)}}
  else if(act.type==='nara'){sp*=0;if(!act.done.hit&&k>=.5){act.done.hit=1;fireNara(p)}}
  else if(act.type==='dash'){sp=0}
  else if(act.type==='hurt'){sp*=.6}
  else if(act.type==='die'){sp=0}
  if(act.t>=act.dur&&act.type!=='die'){p.act=null;p.y=0}}
 if(p.dashT>0){const v=3.2/.19;p.x+=p.dx*v*dt;p.z+=p.dz*v*dt;p.dashT-=dt;p.trailT-=dt;
  if(p.trailT<=0){p.trailT=.025;part({x:p.x,y:1,z:p.z,life:.22,s:.55,spr:S.smoke,col:SL.dash?GODS[SL.dash.god].c:[.95,.3,.25],al:.7,rot:rnd(TAU)})}
  const s=SL.dash;for(const f of liveFoes())if(!p.hits.has(f)&&hyp(f.x-p.x,f.z-p.z)<f.r+.55){p.hits.add(f);if(s&&s.god==='yel')hitFoe(f,s.v,{slot:'dash',ang:p.yaw})}
  if(p.dashT<=0&&!calm){if(s&&s.god==='ulgen'){ringFx(p.x,p.z,2,GODS.ulgen.c);for(const f of liveFoes())if(hyp(f.x-p.x,f.z-p.z)<2.2+f.r)zap(f,s.v)}if(M.duo_tempest){const f=nearest(p.x,p.z,8);if(f)zap(f,28)}}
  else if(s&&s.god==='od'&&!calm){act&&(act.trail=(act.trail||0)-dt);if(!act||act.trail<=0){if(act)act.trail=.06;G.haz.push({shape:'pool',side:'p',x:p.x,z:p.z,r:.7,t:0,wind:0,linger:1.4,tick:0,keep:true,col:GODS.od.c,fire:o=>burn(o,s.v)})}}}
 else if(mv>.12){const k=min(1,mv),vx=In.mx/mv*sp*k,vz=In.mz/mv*sp*k;p.x+=vx*dt;p.z+=vz*dt;if(!p.act||p.act.type==='hurt')p.yaw+=angd(p.yaw,Math.atan2(In.mx,In.mz))*min(1,dt*16)}
 const moving=!p.act&&mv>.12&&p.dashT<=0;p.run=lerp(p.run,moving?min(1,mv):0,min(1,dt*12));p.ph+=dt*sp*1.9*(moving?1:0);
 if(G.room){G.room.clampIn(p,.36)}
 const A=p.A.a;poseHuman(A,{t:G.time,run:p.run,ph:0,phase:p.ph,style:WEAPONS[p.w].style,clip:p.act?p.act.clip:null,ct:p.act?min(1,p.act.t/p.act.dur):0,vf:p.run*5+(p.dashT>0?9:0),seed:1},dt);
 A.solve(p.x,p.y||0,p.z,p.yaw+(A.spin||0),1,A.lean||0,0);
 for(const it of p.A.it)it.tint=p.iv>.4&&p.dashT<=0&&!(p.act&&p.act.type==='nara')&&(G.time*14&1)?[1,.3,.3,.55]:null}

// ---------------- hazards: every blow of a foe is shown on the floor before it lands
function addHaz(o){const h=Object.assign({t:0,wind:.8,side:'f',dmg:10,x:0,z:0,a:0},o);if(h.from&&h.from.st&&h.from.st.charm>0)h.side='c';G.haz.push(h);return h}
function inHaz(h,x,z,rr){const dx=x-h.x,dz=z-h.z,d=hyp(dx,dz);
 if(h.shape==='disc')return d<h.r+rr*.6;
 if(h.shape==='cone')return d<h.r+rr*.6&&(d<.6||abs(angd(h.a,Math.atan2(dx,dz)))<h.arc/2+.08);
 if(h.shape==='lane'){const sx=sin(h.a),sz=cos(h.a),al=dx*sx+dz*sz;return al>-.3&&al<h.len+rr*.5&&abs(dx*sz-dz*sx)<h.w/2+rr*.6}
 if(h.shape==='ring')return abs(d-h.rr)<.38+rr*.3;return false}
function updateHaz(dt){const p=G.p;for(let i=G.haz.length-1;i>=0;i--){const h=G.haz[i];if(!h)continue;h.t+=dt;
 if(h.delay>0){h.delay-=dt;h.t=0;continue}
 if(h.shape==='pool'){h.tick-=dt;if(h.tick<=0){h.tick=.45;if(h.side==='p')for(const f of liveFoes()){if(hyp(f.x-h.x,f.z-h.z)<h.r+f.r)h.fire(f)}else if(h.side==='heal'){if(hyp(p.x-h.x,p.z-h.z)<h.r)heal(h.heal*.45,true)}else if(hyp(p.x-h.x,p.z-h.z)<h.r)hurtPlayer(h.dmg,null)}
   if(Math.random()<dt*10*h.r)part({x:h.x+rnd(-h.r,h.r)*.7,y:.1,z:h.z+rnd(-h.r,h.r)*.7,vy:rnd(1,2),life:.5,s:.22,spr:h.side==='heal'?S.plus:S.flame,col:h.col});if(h.t>h.linger)G.haz.splice(i,1);continue}
 if(h.shape==='ring'){h.rr=(h.r0||.8)+h.t*h.speed;if(!h.got&&inHaz(h,p.x,p.z,.36)&&hurtPlayer(h.dmg,h.from))h.got=true;if(h.rr>h.r)G.haz.splice(i,1);continue}
 if(h.track&&h.t<h.wind*.65){h.x+=(p.x-h.x)*min(1,dt*h.track);h.z+=(p.z-h.z)*min(1,dt*h.track)}
 if(h.t>=h.wind){G.haz.splice(i,1);if(h.fire)h.fire(h);if(h.shape==='none'||h.quiet)continue;
  if(h.side==='f'){if(inHaz(h,p.x,p.z,.36))hurtPlayer(h.dmg,h.from)}else for(const f of liveFoes())if(f!==h.from&&inHaz(h,f.x,f.z,f.r))hitFoe(f,h.dmg*(M.charmPow||1.5),{slot:'proc'});
  const col=h.col||PAL[G.room.reg].acc;if(h.shape==='disc'){ringFx(h.x,h.z,h.r,col,.25);burst(h.x,.3,h.z,8,col,S.shard,5,.18)}
  else if(h.shape==='cone')part({arc:true,x:h.x,y:.6,z:h.z,r0:h.r*.35,r1:h.r,a0:h.a-h.arc/2,a1:h.a+h.arc/2,life:.18,col,row:0})
  else if(h.shape==='lane'&&!h.noFx)part({line:true,a:[h.x,.7,h.z],b:[h.x+sin(h.a)*h.len,.7,h.z+cos(h.a)*h.len],w:h.w*.5,life:.18,col,spr:S.streak,add:true})}}}

// ---------------- what foes do
function faceTo(f,x,z,dt,rate){f.yaw+=angd(f.yaw,Math.atan2(x-f.x,z-f.z))*min(1,dt*rate)}
function walk(f,a,spd,dt){const sx=f.x,sz=f.z;f.x+=sin(a)*spd*dt;f.z+=cos(a)*spd*dt;const hit=G.room.clampIn(f,f.r*.8);
 if(hit&&hyp(f.x-sx,f.z-sz)<spd*dt*.4){f.side=f.side||(Math.random()<.5?-1:1);f.x+=sin(a+f.side*PI/2)*spd*dt;f.z+=cos(a+f.side*PI/2)*spd*dt;G.room.clampIn(f,f.r*.8)}else if(!hit)f.side=0}
function startWind(f,target,dt){const d=f.d,a=Math.atan2(target.x-f.x,target.z-f.z),heat=1-(G.run.heat*.05),w=d.wind*heat*(f.elite?.85:1)*(G.run.reg===0&&G.run.depth<2?1.2:1);
 f.state='wind';f.yaw=a;f.clip=d.clip||null;f.ct=0;f.wind=w;f.t=w;f.clipDur=w*2;const dmg=d.dmg*(1+G.run.reg*.18)*(f.elite?1.3:1);Snd.play('warn');
 const H0={from:f,wind:w,dmg};
 if(['ward','brood','mend','warp','pull'].includes(d.ai)){craft(f,target,w);return}
 switch(d.ai){
  case'melee':addHaz({...H0,shape:'cone',x:f.x,z:f.z,a,r:d.range+.5,arc:d.arc||1.7,keepYaw:1});break;
  case'slam':addHaz({...H0,shape:'disc',x:f.x+sin(a)*1.3,z:f.z+cos(a)*1.3,r:d.area});break;
  case'leap':{const dist=min(d.range,hyp(target.x-f.x,target.z-f.z));f.from=[f.x,f.z];f.to=[f.x+sin(a)*dist,f.z+cos(a)*dist];addHaz({...H0,shape:'disc',x:f.to[0],z:f.to[1],r:d.area,wind:w+.4});f.t=w;break}
  case'shoot':addHaz({...H0,shape:'lane',x:f.x,z:f.z,a,len:11,w:.3,quiet:true,fire:()=>{if(f.alive){Snd.play('bow');for(let i=0;i<(f.elite?3:1);i++)shoot({side:'f',from:f,x:f.x,z:f.z,a:f.yaw+(i-(f.elite?1:0))*.2,speed:13,life:1,dmg,kind:'arrow',col:[1,.5,.2]})}}});break;
  case'fan':addHaz({...H0,shape:'none',fire:()=>{if(!f.alive)return;Snd.play('fire');const n=f.elite?5:3;for(let i=0;i<n;i++)shoot({side:'f',from:f,x:f.x,z:f.z,a:f.yaw+(i-(n-1)/2)*.3,speed:7,life:1.6,dmg,kind:'fire',r:.3,col:[1,.5,.15]})}});break;
  case'ringer':addHaz({...H0,shape:'none',fire:()=>{if(!f.alive)return;Snd.play('cast');const n=f.elite?14:10;for(let i=0;i<n;i++)shoot({side:'f',from:f,x:f.x,z:f.z,a:i/n*TAU+f.seed,speed:5.5,life:1.8,dmg,kind:'nail',col:[1,.55,.25]})}});break;
  case'charge':{const len=min(9,d.range+2);addHaz({...H0,shape:'lane',x:f.x,z:f.z,a,len,w:f.r*2,quiet:true,fire:()=>{if(f.alive&&f.state==='wind'){f.state='charge';f.t=len/13;f.hitDone=false;f.clip=null}}});break}
  case'swoop':{const len=min(8,hyp(target.x-f.x,target.z-f.z)+2);addHaz({...H0,shape:'lane',x:f.x,z:f.z,a,len,w:1,quiet:true,fire:()=>{if(f.alive&&f.state==='wind'){f.state='charge';f.t=len/14;f.hitDone=false}}});break}
  case'lob':{const n=f.elite?3:1;for(let i=0;i<n;i++){const x=target.x+(i?rnd(-2.2,2.2):0),z=target.z+(i?rnd(-2.2,2.2):0);part({lob:true,a:[f.x,1.2,f.z],b:[x,0,z],life:w,s:.3,spr:S.disc,col:[.9,1,.4]});addHaz({...H0,shape:'disc',x,z,r:d.area,col:[.85,1,.3]})}break}
  case'grab':addHaz({...H0,shape:'disc',x:target.x,z:target.z,r:d.area,track:5,fire:h=>{if(f.alive)burst(h.x,.2,h.z,14,hex('#6a72b8'),S.shard,6,.3)}});break;
  case'bomb':addHaz({...H0,shape:'disc',x:f.x,z:f.z,r:d.area,keep:true,fire:()=>{if(f.alive){shake(.2);Snd.play('slam');burst(f.x,.5,f.z,18,[1,.55,.15],S.flame,6,.3);f.hp=0;killFoe(f,0)}}});break;
  case'snake':addHaz({...H0,shape:'disc',x:f.x+sin(a)*.8,z:f.z+cos(a)*.8,r:.8});break}}

function updateFoe(f,dt){const p=G.p,s=f.st;
 if(!f.alive){f.t-=dt;f.ct=min(1,f.ct+dt/f.clipDur);f.x+=f.kx*dt;f.z+=f.kz*dt;f.kx*=1-min(1,dt*6);f.kz*=1-min(1,dt*6);if(f.t<=0)G.foes.splice(G.foes.indexOf(f),1);return}
 f.flash=max(0,f.flash-dt);
 if(f.state==='spawn'){f.t-=dt;if(f.t<=0){f.state='chase';burst(f.x,.4,f.z,8,[.1,0,.1],S.smoke,3,.35)}return}
 // ailments
 if(s.burn>0){s.burn-=dt;s.burnAcc+=dt;if(Math.random()<dt*14)part({x:f.x+rnd(-f.r,f.r),y:rnd(.4,1.4),z:f.z+rnd(-f.r,f.r),vy:1.6,life:.4,s:.24,spr:S.flame,col:[1,.6,.15]});
  if(s.burnAcc>=.45){s.burnAcc=0;let d=s.burnD*s.burnN*.45*(1+pct('burnDmg'));if(M.duo_forge&&s.stun>0)d*=3;if(M.duo_passion&&s.mark>0)d*=2;hitFoe(f,d,{slot:'proc',dot:true,quiet:false});if(!f.alive)return}}
 s.mark=max(0,s.mark-dt);s.weak=max(0,s.weak-dt);s.charm=max(0,s.charm-dt);
 if(s.stun>0){s.stun-=dt;if(M.duo_anvil){f.anvil=(f.anvil||0)-dt;if(f.anvil<=0){f.anvil=.6;zap(f,22);if(!f.alive)return}}if(Math.random()<dt*6)part({x:f.x+rnd(-.3,.3),y:2*f.sc,z:f.z+rnd(-.3,.3),life:.35,s:.18,spr:S.star,col:[1,.9,.4],add:true})}
 if(M.duo_spark&&s.charm>0){f.spk=(f.spk||0)-dt;if(f.spk<=0){f.spk=.8;arcChain(f,16)}}
 // flung
 if(abs(f.kx)+abs(f.kz)>.05){f.x+=f.kx*dt;f.z+=f.kz*dt;const sp=hyp(f.kx,f.kz),hit=G.room.clampIn(f,f.r*.8);if(hit&&M.duo_slam&&f.flung>0&&sp>6){f.flung=0;burst(f.x,1,f.z,10,[1,1,1],S.shard,7,.25);shake(.2);hitFoe(f,70,{slot:'proc'});if(!f.alive)return}f.kx*=1-min(1,dt*7);f.kz*=1-min(1,dt*7);f.flung=(f.flung||0)-dt}else G.room.clampIn(f,f.r*.8);
 if(f.boss){updateBoss(f,dt);return}
 f.ward=max(0,(f.ward||0)-dt);affixTick(f,dt);if(cursed('haste')&&!f.hasty){f.hasty=1;f.d={...f.d,spd:f.d.spd*1.25,wind:f.d.wind*.85}}
 // whom to go for
 let tg=p;if(s.charm>0){const o=nearest(f.x,f.z,20,f);tg=o||{x:f.x+sin(G.time+f.seed)*2,z:f.z+cos(G.time+f.seed)*2,r:.4}}
 const d=f.d,dx=tg.x-f.x,dz=tg.z-f.z,dist=hyp(dx,dz),slow=(s.slow>0||M.duo_thrall&&s.mark>0?.6:1);let moving=0;f.cd-=dt;
 if(s.stun>0){}
 else if(f.state==='chase'){if(d.ai!=='lob'&&d.ai!=='grab')faceTo(f,tg.x,tg.z,dt,9);else faceTo(f,tg.x,tg.z,dt,3);
  const rng_=d.ai==='melee'?d.range:d.ai==='slam'?d.range-.3:d.range;
  if(!p.dead&&f.cd<=0&&dist<rng_+(tg.r||0)*.5&&(s.charm<=0||tg.hp!==undefined))startWind(f,tg,dt);
  else if(d.spd>0){const ranged=['shoot','fan','ringer','ward','brood','mend'].includes(d.ai);let a=Math.atan2(dx,dz),go=1;
   if(ranged){if(dist<3.2){a+=PI;go=1}else if(dist<d.range*.8){a+=PI/2*(f.seed>4.5?1:-1);go=.45}}else if(dist<rng_*.8+(tg.r||0))go=0;
   if(go){// keep apart from each other
    let px=sin(a),pz=cos(a);for(const o of G.foes)if(o!==f&&o.alive&&o.state!=='spawn'){const ox=f.x-o.x,oz=f.z-o.z,q=hyp(ox,oz),m=f.r+o.r+.35;if(q<m&&q>.01){px+=ox/q*(m-q)*1.6;pz+=oz/q*(m-q)*1.6}}
    walk(f,Math.atan2(px,pz),d.spd*go*slow*(f.elite?1.1:1),dt);moving=go}}}
 else if(f.state==='wind'){f.t-=dt;f.ct=min(.5,f.ct+dt/f.clipDur);
  if(d.ai==='shoot'&&f.t>f.wind*.4){faceTo(f,tg.x,tg.z,dt,6);for(const h of G.haz)if(h.from===f&&h.shape==='lane'){h.a=f.yaw;h.x=f.x;h.z=f.z}}
  if(d.ai==='leap'&&f.t<=0){const u=clamp(-f.t/.4);f.x=lerp(f.from[0],f.to[0],u);f.z=lerp(f.from[1],f.to[1],u);f.y=sin(u*PI)*1.8;f.ct=.3+u*.6;if(u>=1){f.y=0;f.state='rest';f.t=.7;f.cd=rnd(.8,1.6);shake(.12);Snd.play('slam')}}
  else if(f.t<=0&&d.ai!=='leap'&&d.ai!=='charge'&&d.ai!=='swoop'){f.state='strike';f.t=.22;if(d.ai==='slam'){shake(.25);Snd.play('slam');const x=f.x+sin(f.yaw)*1.3,z=f.z+cos(f.yaw)*1.3;part({x,y:.05,z,life:1,s:d.area,spr:S.crack,col:[0,0,0],ground:true,rot:rnd(TAU)})}else if(d.ai==='melee')Snd.play('swing')}}
 else if(f.state==='strike'){f.t-=dt;f.ct=min(1,f.ct+dt/.22*.22);if(f.t<=0){f.state='rest';f.t=rnd(.35,.7);f.cd=rnd(.7,1.7)*(f.elite?.7:1);if(d.blink&&Math.random()<.6){const q=G.room.spot(.6,p,3);burst(f.x,1,f.z,12,[.3,.4,1],S.smoke,3,.4);f.x=q[0];f.z=q[1];f.cd=.3;burst(f.x,1,f.z,12,[.3,.4,1],S.smoke,3,.4)}}}
 else if(f.state==='charge'){f.t-=dt;const v=d.ai==='swoop'?14:13;f.x+=sin(f.yaw)*v*dt;f.z+=cos(f.yaw)*v*dt;const hit=G.room.clampIn(f,f.r*.8);f.ct=min(.9,f.ct+dt);moving=1;
  if(Math.random()<dt*30)part({x:f.x,y:.3,z:f.z,life:.35,s:.45,spr:S.smoke,col:[.7,.55,.4],al:.6});
  if(!f.hitDone){if(s.charm>0){const o=nearest(f.x,f.z,f.r+.3,f);if(o){f.hitDone=true;hitFoe(o,d.dmg*2,{slot:'proc'})}}else if(dist<f.r+.6){f.hitDone=hurtPlayer(d.dmg*(1+G.run.reg*.18),f)}}
  if(f.t<=0||hit){f.state='rest';f.t=hit?1:.55;f.cd=rnd(1,2)}}
 else if(f.state==='rest'){f.t-=dt;if(f.clip)f.ct=min(1,f.ct+dt/.5);if(f.t<=0){f.state='chase';f.clip=null}}
 f.run=lerp(f.run,moving,min(1,dt*10));f.ph+=dt*d.spd*2.1*moving}

function poseFoe(f,dt){const A=f.A.a,d=f.d||{},kind=f.A.kind;
 const flash=f.flash>0?[1,1,1,.8]:f.st.stun>0?[.9,.8,.3,.35]:f.st.charm>0?[1,.35,.75,.45]:f.st.burn>0?[1,.45,.1,.25]:f.st.mark>0?[1,.3,.6,.2]:null;
 let tint=flash||(f.ward>0?[1,.6,.15,.45]:f.tint||null);if(!f.alive)tint=[.05,0,.08,clamp(1-f.t/.8)];
 for(const it of f.A.it)it.tint=tint;
 let y=f.y||0;if(f.state==='spawn'){y=-1.9*clamp(f.t/.7)}else if(!f.alive&&!f.boss)y=-max(0,.45-f.t)*2.5;
 if(f.k==='leech'){const sc=f.sc,head=[f.x,.22+y+abs(sin(G.time*5+f.seed))*.06,f.z];const tr=f.trail;if(!tr.length||hyp(tr[0][0]-head[0],tr[0][2]-head[2])>.05){tr.unshift(head.slice());if(tr.length>80)tr.pop()}
  let acc=0,j=1,prev=head;f.pts[0]=head;for(let i=1;i<SN;i++){const want=i*.15*sc;while(j<tr.length&&acc+hyp(tr[j][0]-prev[0],tr[j][2]-prev[2])<want){acc+=hyp(tr[j][0]-prev[0],tr[j][2]-prev[2]);prev=tr[j];j++}const n=tr[j]||[prev[0]-sin(f.yaw)*(want-acc),.2,prev[2]-cos(f.yaw)*(want-acc)],q=hyp(n[0]-prev[0],n[2]-prev[2])||1,k=min(1,(want-acc)/q),w=sin(G.time*9-i*.8+f.seed)*.07;f.pts[i]=[lerp(prev[0],n[0],k)+cos(f.yaw)*w,.18+y,lerp(prev[2],n[2],k)-sin(f.yaw)*w]}
  poseSerpent(A,f.pts,f.state==='wind'?.7:.15,sc);return}
 if(kind==='man'){poseHuman(A,{t:G.time,run:f.run,phase:f.ph,clip:f.clip,ct:f.ct,seed:f.seed,float:d.float,hunch:f.k==='kormos'||f.k==='drowned'?.5:0,vf:f.run*3},dt);A.solve(f.x,y,f.z,f.yaw+(A.spin||0),f.sc,A.lean||0,0);return}
 if(kind==='quad'){const clip=f.state==='wind'?(f.k==='ox'?'kick':'bite'):null;poseQuad(A,{t:G.time,run:f.run,phase:f.ph*1.2,gallop:f.state==='charge',clip,ct:f.ct,seed:f.seed,arm:d.arm,low:f.k==='ox'?.3:0},dt);A.solve(f.x,y,f.z,f.yaw,f.sc,A.lean||0,0);return}
 A.a.fill(0);A.o.fill(0);const T=G.time+f.seed,w=f.state==='wind'?smooth(1-f.t/f.wind):0;let yy=y,tilt=0;
 if(f.k==='beetle'){for(let i=0;i<6;i++)A.set(3+i,sin(f.ph*3+i*2)*.5*f.run,sin(f.ph*3+i*2+1.5)*.35*f.run,0);A.o[1*3+1]=abs(sin(f.ph*6))*.03;if(f.state==='wind')for(const it of f.A.it)it.tint=(G.time*16&1)?[1,.8,.2,.75]:null}
 else if(f.k==='hawk'){const flap=sin(T*(f.state==='charge'?22:9))*.6;A.set(3,0,0,flap);A.set(4,0,0,flap*.8);A.set(5,0,0,-flap);A.set(6,0,0,-flap*.8);yy=f.state==='charge'?.8:1.5+sin(T*2)*.15;tilt=f.state==='charge'?.35:0}
 else if(f.k==='flower'){A.set(2,sin(T)*.08-w*.5,0,sin(T*.7)*.08);A.set(3,-w*.4+(f.state==='strike'?.7:0),0,0);for(let i=0;i<6;i++){const a=i/6*TAU,o=.25+.15*sin(T*2+i)-w*.7;A.set(4+i,-sin(a)*o,0,cos(a)*o)}}
 else if(f.k==='hand'){A.set(1,sin(T*1.3)*.07,0,cos(T)*.07);A.set(2,-w*.45+(f.state==='strike'?.9:0),0,0);for(let i=0;i<5;i++){A.set(3+i*2,sin(T*2+i)*.2-w*.5+(f.state==='strike'?1:0),0,(i-2)*w*.2);A.set(4+i*2,sin(T*2+i+1)*.3-w*.6+(f.state==='strike'?1.2:0),0,0)}}
 A.solve(f.x,yy,f.z,f.yaw,f.sc,tilt,0);if(!f.alive)for(const it of f.A.it)it.tint=tint}

// ---------------- shots and little things on the floor
function updateShots(dt){const p=G.p;for(let i=G.shots.length-1;i>=0;i--){const s=G.shots[i];if(!s)continue;s.t+=dt;
 if(s.boom&&s.t>s.life){const a=Math.atan2(p.x-s.x,p.z-s.z);s.vx=sin(a)*18;s.vz=cos(a)*18;s.yaw=a;if(!s.back){s.back=true;s.hit=new Set()}if(hyp(p.x-s.x,p.z-s.z)<.7){G.shots.splice(i,1);continue}}
 s.x+=s.vx*dt;s.z+=s.vz*dt;let done=!s.boom&&s.t>s.life||s.t>4;const out=!G.room.inside(s.x,s.z,0);if(out&&!s.boom)done=true;
 let block=false;if(!s.boom)for(const o of G.room.obs)if(hyp(s.x-o.x,s.z-o.z)<o.r*.8&&!o.low){block=true;break}
 if(block)done=true;
 if(s.side==='p'){for(const f of liveFoes()){if(s.hit.has(f)||hyp(f.x-s.x,f.z-s.z)>f.r+s.r)continue;s.hit.add(f);hitFoe(f,s.dmg,{slot:s.slot,ang:s.yaw});if(s.boltHit){boltFx(f.x,f.z);areaHit(f.x,f.z,2.2,34,{slot:'proc'})}if(s.split){s.split=false;for(const q of[-.6,0,.6])shoot({x:f.x,z:f.z,a:s.yaw+q,speed:14,life:.3,dmg:s.dmg*.35,slot:'proc',col:s.col,hit:new Set([f])})}if(s.kind==='soul')castBurst(s.x,s.z);if(s.pierce>0)s.pierce--;else{done=true}break}
   for(const j of G.jars.slice())if(hyp(j.x-s.x,j.z-s.z)<.45)breakJar(j)}
 else{if(!p.dead&&hyp(p.x-s.x,p.z-s.z)<.36+s.r*.7){if(p.dashT<=0&&hurtPlayer(s.dmg,s.from&&s.from.alive?s.from:null))done=true}}
 if(Math.random()<dt*22&&(s.kind==='fire'||s.kind==='soul'))part({x:s.x,y:s.y,z:s.z,life:.3,s:s.r*.9,spr:s.kind==='fire'?S.flame:S.glow,col:s.col,add:true});
 if(done){if(s.kind==='soul'&&s.pierce>=0&&(out||block||s.t>s.life))castBurst(s.x,s.z);else burst(s.x,1,s.z,3,s.col,S.streak,4,.16,true);G.shots.splice(i,1)}}}
function updateOrbs(dt){const p=G.p;for(let i=G.orbs.length-1;i>=0;i--){const o=G.orbs[i];o.t+=dt;const d=hyp(p.x-o.x,p.z-o.z);if(o.t>.45&&(d<2.6||G.cleared)){const v=min(1,dt*(G.cleared?5:9));o.x+=(p.x-o.x)*v;o.z+=(p.z-o.z)*v}
 if(o.t>.45&&d<.55){G.orbs.splice(i,1);if(o.k==='akce'){G.run.coin+=o.n;Snd.play('coin');numFx(p.x,1.8,p.z,o.n,[1,.85,.3])}else heal(6)}}}
