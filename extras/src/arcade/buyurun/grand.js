'use strict';
/* Light and setting. Every room is a little stage: daylight stays outside, each hall is lit in its own colour and each piece stands in a pool of light.
   The lamps are painted once into a picture of the floor plan (ENV.glow) whenever the plan changes, so there may be hundreds of them. */
// ---------------------------------------------------------------- new things and rooms
const big1=(k,e,u,h,c,look,w,d)=>{put1_(k,e,u,h,c,look);Object.assign(ROOMS[k],{rows:Array(d).fill('#'.repeat(w)),w,d,put:[[k,(w-1)/2,(d-1)/2,0]]})};
big1('garden','Fern Garden','Eğrelti Bahçesi',KINDS.slice(),900,12,3,2);big1('rexb','Giant Hunter Bones','Dev Avcı İskeleti',['muse'],3200,16,3,2);big1('spikeb','Plated Beast Bones','Dikenli Dev İskeleti',['muse'],1900,12,2,1);big1('vship','Longship','Uzun Gemi',['muse'],2600,14,3,2);big1('ruin1','Sunken Temple','Batık Tapınak',['muse'],4200,18,4,4);big1('relief','Carved Table','Oymalı Taş Masa',['muse'],1100,9,2,1);big1('ribgate','Rib Gate','Kaburga Kapısı',['muse'],1300,11,3,1);
put1_('amber','Giant Amber','Dev Kehribar',['muse'],900,9);put1_('glowcol','Light Column','Işık Sütunu',['muse','ship','hotel'],380,6);put1_('jellyh','Glass Jellyfish','Cam Denizanaları',['muse','hotel'],620,8);put1_('infob','Information Board','Bilgi Panosu',['muse'],160,4);put1_('donate','Donation Box','Bağış Kutusu',['muse'],120,2);
const HALL_=(k,rows,at,put,min)=>{const r=ROOMS[k];r.heart={x:1,z:1,rows,w:rows[0].length,d:rows.length,put};r.put=put;r.min=min;r.rest_=r.rest_.filter(p=>p[0]!=='plant'&&p[0]!=='bin')};
for(const r of[
  ['m_giant','Hall of Giants','Devler Salonu','The neck alone took three winters to put together.','Sadece boynunu birleştirmek üç kış sürdü.',9000,'doc',12,1500,0xb06a3a,'dino',{rexb:1,garden:1},['infob','amber','donate'],{cures:'v_giant',plan:'stand',stars:1}],
  ['m_deep','Deep Sea Hall','Derin Deniz Salonu','Dark, blue and very quiet.','Karanlık, mavi ve çok sessiz.',7600,'help',11,1240,0x2f6fb0,'glowcol',{vship:1,jellyh:2,glowcol:2},['infob','donate'],{cures:'v_deep',plan:'stand',stars:1}],
  ['m_lost','Lost Temple','Kayıp Tapınak','Found under a car park.','Bir otoparkın altından çıktı.',8200,'doc',11,1360,0x3f8f7a,'bust',{garden:1,relief:1},['infob','donate','amber'],{cures:'v_lost',plan:'stand',stars:2}]])houseRoom('muse',r);
HALL_('m_giant',['#####','#####','.SV..'],0,[['bigdino',2,.5,0]],[8,6]);HALL_('m_deep',['S#','.#','.V'],0,[['glowcol',1,.5,0]],[7,6]);HALL_('m_lost',['####','####','####','####','.SV.'],0,[['ruin1',1.5,1.5,0]],[8,7]);
ill('v_giant','Giants','Devler','Wants to stand under something enormous.','Kocaman bir şeyin altında durmak istiyor.','#a8602a');ill('v_deep','The Deep Sea','Derin Deniz','Speaks in bubbles.','Kabarcık çıkararak konuşuyor.','#2f6fb0');ill('v_lost','Lost Places','Kayıp Yerler','Brought a map with a cross on it.','Üstünde çarpı olan bir harita getirmiş.','#3f8f7a');
REGS.muse.ills[1].push('v_giant','v_deep');REGS.muse.ills[2].push('v_lost');
for(const[k,f,c]of[['m_giant','fParq',0x8a5238],['m_deep','fSlab',0x28384e],['m_lost','fSlab',0x5a7a68]])ROOMS[k].floor=[f,c];

// ---------------------------------------------------------------- what light falls where
/* day: how much daylight comes in, base: [colour, strength] over the whole room, spot: over each piece, rim: along the walls, lamp: what hangs there, leaf: ferns along the walls */
const WARM_=0xffd9a0,MOOD={
  m_giant:{day:.08,base:[0xff8048,.3],spot:[0xffe2b0,1.9],rim:[0xff7a3a,.7],lamp:'spotw',leaf:1},m_fossil:{day:.08,base:[0xff8048,.3],spot:[0xffe2b0,1.9],rim:[0xff7a3a,.7],lamp:'torchw',leaf:1},m_dino:{day:.16,base:[0xe8b070,.45],spot:[0xfff0c0,1.5],rim:[0xa0d040,.5],lamp:'torchw',leaf:1},
  m_deep:{day:.01,base:[0x1838d0,.26],spot:[0x58c8ff,1.5],rim:[0x1890ff,1.1],lamp:'tubew',lc:0x58c8ff},m_aqua:{day:.02,base:[0x1838d0,.3],spot:[0x58c8ff,1.4],rim:[0x10a0ff,1],lamp:'tubew',lc:0x58c8ff},
  m_lost:{day:.08,base:[0x30b088,.34],spot:[0xc8ffd8,1.35],rim:[0x30c8a0,.7],lamp:'torchw',leaf:1},m_egypt:{day:.1,base:[0xffa040,.4],spot:[0xffd890,1.5],rim:[0xff7a20,.9],lamp:'torchw'},m_old:{day:.16,base:[0xffb878,.4],spot:[0xffe2b0,1.3],rim:[0xff9050,.5],lamp:'spotw',leaf:1},
  m_knight:{day:.1,base:[0x9a8ad8,.35],spot:[0xffe2c0,1.4],rim:[0xff5a30,.8],lamp:'torchw'},m_sky:{day:.04,base:[0x5a48e0,.45],spot:[0xc8b0ff,1.3],rim:[0xa040ff,.9],lamp:'tubew',lc:0xb070ff},m_cars:{day:.12,base:[0x8ab0ff,.35],spot:[0xfff4e0,1.8],rim:[0xff3a4a,.6],lamp:'tubew',lc:0xff6070},
  m_air:{day:.2,base:[0x80c0ff,.45],spot:[0xffffff,1.5],rim:[0xffb050,.6],lamp:'spotw'},m_paint:{day:.14,base:[0xffc088,.4],spot:[0xfff0d8,1.5],rim:[0xffd8a0,.8],lamp:'spotw'},m_zoo:{day:.14,base:[0x90d070,.4],spot:[0xfff0c0,1.4],rim:[0x40c060,.6],lamp:'torchw',leaf:1},
  s_disco:{day:.04,base:[0x8040ff,.4],spot:[0xff60d0,1.1],rim:[0x20c0ff,1],lamp:'tubew',lc:0xff60d0},s_cinema:{day:.03,base:[0x6040a0,.3],spot:[0xa0c0ff,.9],rim:[0xff4060,.7],lamp:'tubew',lc:0xff5070},s_arcade:{day:.05,base:[0x6040ff,.4],spot:[0x60ffe0,1.1],rim:[0xff40c0,1],lamp:'tubew',lc:0xff60d0},
  r_party:{day:.06,base:[0xff60a0,.4],spot:[0xffe090,1.2],rim:[0x8060ff,.9],lamp:'tubew',lc:0xb070ff},h_ball:{day:.1,base:[0xffb060,.5],spot:[0xffe0a0,1.3],rim:[0xff8040,.7],lamp:'torchw'}};
/* whoever has no mood of their own: bright and friendly in a hospital, cosier where people come for pleasure */
const COSY={muse:[.2,1.3,'spotw'],ship:[.14,1.2,'torchw'],hotel:[.3,1.1,'torchw'],rest:[.3,1.1,'torchw'],camp:[.55,.7,'spotw']},GENTLE=[.62,.55,null];
function moodOf(k){const q=ROOMS[k];if(MOOD[k])return MOOD[k];const[day,n,lamp]=COSY[kindNow()]||GENTLE,c=q.col||0xc0a080,hi=Math.max(c>>16,c>>8&255,c&255,1),v=x=>Math.min(255,Math.round(255*Math.pow((x&255)/hi,1.7)));return MOOD[k]={day,base:[PT(WARM_,(v(c>>16)<<16)|(v(c>>8)<<8)|v(c),.35),.42*n],spot:[0xffe6bc,1*n],rim:[(v(c>>16)<<16)|(v(c>>8)<<8)|v(c),.5*n],lamp}}
const LQ=4,LW=W*LQ,LH=H*LQ,LIT=new Float32Array(LW*LH*3),LDAY=new Float32Array(LW*LH),LPX=new Uint8Array(LW*LH*4),FIX=[],LEAVES=[],EDGE=[];
const lin_=c=>[c>>16&255,c>>8&255,c&255].map(v=>Math.pow(v/255,2.2));
/** Adds a lamp at a place in the world, kept within the region it hangs in (its room, or the hall). */
function lampAt(x,z,r,col,k,id){const C=lin_(col),X=(x+W/2)*LQ,Z=(z+ZO+.5)*LQ,R=r*LQ,base=flr*FL;for(let j=Math.max(0,Z-R|0);j<Math.min(LH,Z+R+1);j++)for(let i=Math.max(0,X-R|0);i<Math.min(LW,X+R+1);i++){if(own[base+(i>>2)+(j>>2)*W]!==id)continue;const d=Math.hypot(i+.5-X,j+.5-Z)/R;if(d>=1)continue;const f=(1-d*d)*(1-d*d)*k,o=(i+j*LW)*3;LIT[o]+=C[0]*f;LIT[o+1]+=C[1]*f;LIT[o+2]+=C[2]*f}}
function lightUp(){const base=flr*FL,at={},kind=kindNow(),hallDay=kind==='muse'?.2:kind==='ship'?.16:kind==='hotel'||kind==='rest'?.5:.74,hallCol=kind==='muse'?0xffb890:kind==='ship'?0xffa050:WARM_,camp=RG().camp;LIT.fill(0);FIX.length=LEAVES.length=EDGE.length=0;
  for(const r of S?S.rooms:[])at[r.id]=r;const memo={};
  for(let j=0;j<LH;j++)for(let i=0;i<LW;i++){const c=base+(i>>2)+(j>>2)*W,id=own[c],o=i+j*LW;if(id<0||camp&&!id||tk[c]==='fGrass'){LDAY[o]=1;continue}const m=id>0?memo[id]||(memo[id]=ZOO[at[id]?.k]?{day:1,base:[0,0]}:moodOf(at[id]?.k||'gp')):{day:hallDay,base:[hallCol,kind==='muse'?.34:.22]};LDAY[o]=m.day;const C=m.c||(m.c=lin_(m.base[0]).map(v=>v*m.base[1]));LIT[o*3]=C[0];LIT[o*3+1]=C[1];LIT[o*3+2]=C[2]}
  for(const m of Object.values(memo))delete m.c;if(!S)return;
  for(const r of S.rooms){const q=ROOMS[r.k];if((r.f||0)!==flr||q.lift)continue;const[x,z]=midOf(r),[w,d]=sizeOf(r),id=own[r.in];
    if(q.thing){if(q.flat||q.wall)continue;const big=Math.max(w,d),c=ci(r.x,r.z,flr),o=own[c],m=o>0&&at[o]?moodOf(at[o].k):null,g={glowcol:[0x38a8ff,1.6,2.4],jellyh:[0xa070ff,1.3,2],amber:[0xff7a10,1.7,2],stove:[0xff7a20,1.3,2.4],fireplace:[0xff7a20,1.8,2.8],lamp:[0xffc070,1.5,2.4],lamp2:[0xffc070,1.1,1.8],chandelier:[0xffcf80,1.6,3.2],vend:[0x90c8ff,.8,1.5],tank:[0x40b0ff,1,1.7],aquarium:[0x30a0ff,1.5,2.2]}[r.k];if(o>0&&at[o]&&ZOO[at[o].k])continue;
      if(g)lampAt(x,z,g[2],g[0],g[1],o);else if(m)lampAt(x,z,.95+big*.55,m.spot[0],m.spot[1]*(q.look>7?1:.55),o);else if(!o&&q.look>5)lampAt(x,z,.95+big*.55,0xffe2b0,COSY[kind]?1.2:.5,0);continue}
    if(q.open||ZOO[r.k])continue;const m=moodOf(r.k),k=planR(r),a=(r.r&3)*PI/2,co=Math.cos(a),si=Math.sin(a);
    for(const[n,lx,lz]of k.put){if(!M[n]||M[n].r<.35)continue;const u=lx-(k.w-1)/2,v=lz-(k.d-1)/2;lampAt(x+co*u+si*v,z-si*u+co*v,clamp(M[n].r*1.35,1.2,3.4),m.spot[0],m.spot[1],r.id)}
    /* lamps along the walls: one every couple of paces */
    for(const[len,fx,fz,ry,dx,dz]of[[w,x-w/2,z-d/2,0,1,0],[w,x-w/2,z+d/2,PI,1,0],[d,x-w/2,z-d/2,PI/2,0,1],[d,x+w/2,z-d/2,-PI/2,0,1]]){const n=Math.max(1,Math.round(len/2.6));for(let i=0;i<n;i++){const s=(i+.5)*len/n,px=fx+dx*s,pz=fz+dz*s,ix=px+Math.sin(ry)*.3,iz=pz+Math.cos(ry)*.3;lampAt(ix,iz,1.7,m.rim[0],m.rim[1],r.id);if(m.lamp)FIX.push([m.lamp,px+Math.sin(ry)*.05,pz+Math.cos(ry)*.05,ry,m.lc||0xffffff])}}
    /* a little of the room spills out of its door */
    if(r.out>=0)lampAt(cx(r.out),cz(r.out),2,m.rim[0],Math.min(.8,m.rim[1]),0)}
  /* pools of light along the hall */
  if(!camp)for(let j=1;j<H;j+=3)for(let i=1;i<W;i+=3){const c=base+i+j*W;if(own[c]===0&&tk[c]!=='fGrass')lampAt(cx(c)+(j%2?.6:-.3),cz(c),2.5,hallCol,kind==='muse'?.62:kind==='ship'?.6:.3,0)}
  if(typeof LAMPS!=='undefined')for(const[x,z]of LAMPS)lampAt(x,z,2.4,0xffb050,1.5,0)}
function bake(){for(let i=0;i<LW*LH;i++){for(let k=0;k<3;k++)LPX[i*4+k]=Math.min(255,Math.sqrt(Math.min(1,LIT[i*3+k]/4))*255);LPX[i*4+3]=LDAY[i]*255}ENV.glow={px:LPX,pw:LW,ph:LH,ver:(ENV.glow?ENV.glow.ver:0)+1,x:-W/2,z:-ZO-.5,w:W,d:H,k:1}}

// ---------------------------------------------------------------- the museum's own setting
const TUFTS=[],WALLS_={};let HEDGE=[];const RUN={hotel:0xa82a30,camp:0x2f5f9a,rest:0x7a2438};
/* a runner from the gate to every door in hotels, schools and restaurants */
function carpet(){const col=RUN[kindNow()];if(!col)return;const f=field(ci(GATE[0],D+1)),path=new Set();for(const r of S.rooms){if(ROOMS[r.k].thing||(r.f||0)!==flr)continue;let c=r.out,n=0,dir=0;while(c>=0&&f[c]>0&&n++<160){if(own[c]===0)path.add(c);const go=STEPS.filter(d=>f[c+d]===f[c]-1&&(own[c+d]===own[c]||doors.has(ek(c,c+d))));if(!go.length)break;dir=go.find(d=>path.has(c+d))??(go.includes(dir)?dir:go[0]);c+=dir}}for(const c of path){tk[c]='fPathW';tcol[c]=col;for(const d of STEPS)if(!path.has(c+d)&&own[c+d]===0)EDGE.push([cx(c)+(d===1?.46:d===-1?-.46:0),cz(c)+(d===W?.46:d===-W?-.46:0),d===W||d===-W])}}

function setting(){const on_=onMuse(),K=['wallHi','wallLo','wallPa','doorHi'],kd_=kindNow(),st=kd_?{camp:'cam',hotel:'hot',rest:'res'}[kd_]:RG().bld&&RG().cold?'':'med';for(const k of K)WALLS_[k]=WALLS_[k]||M[k];M.wallHi=on_?M.musIn:WALLS_.wallHi;M.wallLo=on_?M.musInLo:WALLS_.wallLo;M.wallPa=on_?M.musPa:WALLS_.wallPa;M.doorHi=on_?M.musDoor:WALLS_.doorHi;if(on_){M.outHi=M.musHi;M.outLo=M.musLo;M.outCn=M.musCn}else if(st){M.outHi=M[st+'Hi'];M.outLo=M[st+'Lo'];M.outCn=M[st+'Cn'];M.wallHi=M[st+'In'];M.wallLo=M[st+'InLo'];M.doorHi=M[st+'Door'];M.wallPa=M.musPa;
    const fl={camp:['fHerring',0xb07a48,0xa87242],hotel:['fCheck',0xe8dcc0,0xe0d2b2],rest:['fCheck',0xc8b090,0xbca482]}[kd_],base=flr*FL;if(fl)for(let c=base;c<base+FL;c++)if(own[c]===0){tk[c]=fl[0];tcol[c]=(c%W+(c/W|0))&1?fl[1]:fl[2]}}
  HEDGE=[];TUFTS.length=0;if(!S)return;if(!on_){carpet();return}const base=flr*FL,at={};for(const r of S.rooms)at[r.id]=r;const wild=c=>c>=base&&c<base+FL&&(tk[c]==='fGrass'||own[c]>0&&at[own[c]]&&ZOO[at[own[c]].k]);
  /* no walls round the beasts: where the garden meets the outside there is only a low edge of stones */
  outs=outs.filter(o=>{const[x,z,a]=o,c=cellAt(x+Math.sin(a)*.5,z+Math.cos(a)*.5,flr),d=cellAt(x-Math.sin(a)*.5,z-Math.cos(a)*.5,flr);if(wild(c)||wild(d)){HEDGE.push(o);return false}return true});cors=cors.filter(([x,z])=>!HEDGE.some(h=>Math.hypot(h[0]-x,h[1]-z)<.75));
  for(let c=base;c<base+FL;c++)if(own[c]===0&&tk[c]!=='fGrass'){tk[c]='fParq';tcol[c]=(c%W+(c/W|0))&1?0x94583a:0x8c5236}
  /* a red carpet from the gate to every door */
  const f=field(ci(GATE[0],D+1)),path=new Set();for(const r of S.rooms){if(ROOMS[r.k].thing||(r.f||0)!==flr)continue;let c=r.out,n=0,dir=0;while(c>=0&&f[c]>0&&n++<160){if(own[c]===0&&tk[c]!=='fGrass')path.add(c);const go=STEPS.filter(d=>f[c+d]===f[c]-1&&(own[c+d]===own[c]||doors.has(ek(c,c+d))));if(!go.length)break;dir=go.find(d=>path.has(c+d))??(go.includes(dir)?dir:go[0]);c+=dir}}
  for(const c of path){tk[c]='fPath';tcol[c]=0xffffff;for(const d of STEPS)if(!path.has(c+d)&&own[c+d]===0)EDGE.push([cx(c)+(d===1?.46:d===-1?-.46:0),cz(c)+(d===W?.46:d===-W?-.46:0),d===W||d===-W])}
  for(let c=base;c<base+FL;c++)if(wild(c)&&!(own[c]>0&&tk[c]==='fWave'))for(let i=0;i<4;i++){const u=rnd2(c,i+11);if(u<.75)TUFTS.push([u<.09?'daisy':'tuft',cx(c)+rnd2(c,i+21)-.5,cz(c)+rnd2(c,i+31)-.5,u*9,.8+rnd2(c,i+41)*.8])}
  /* ferns along the walls, where nobody walks */
  for(let c=base;c<base+FL;c++){const o=own[c],r=o>0?at[o]:null;if(o<0||sol[c]||path.has(c)||tk[c]==='fGrass'||r&&(!MOOD[r.k]?.leaf||c===r.in||c===r.S||c===r.V))continue;if(STEPS.some(d=>doors.has(ek(c,c+d))))continue;if(!r&&(STEPS.some(d=>path.has(c+d))&&rnd2(c,3)<.5))continue;const d=STEPS.find(d=>own[c+d]!==o);if(d===undefined)continue;const along=d===1||d===-1?(c/W|0):c%W;if(((along/3|0)+(d&1))%2||rnd2(c,7)<.12)continue;LEAVES.push([rnd2(c,5)<.3?'bed2':'bed1',cx(c)+(d===1?.24:d===-1?-.24:0),cz(c)+(d===W?.24:d===-W?-.24:0),d===W?PI:d===1?-PI/2:d===-W?0:PI/2])}}
{const u=plan;plan=()=>{u();EDGE.length=LEAVES.length=0;lightUp();setting();if(kindNow()){const l=[...LEAVES],e=[...EDGE];lightUp();LEAVES.push(...l);EDGE.push(...e)}bake()}}
/* trees crowd round the museum, green and a few yellow */
{const u=scenery;scenery=()=>{u();if(!onMuse())return;const b=plots()[0],x0=b[0]-W/2,x1=x0+b[2],z0=b[1]-ZO-.5,z1=z0+b[3],G=[0x3f8a2a,0x4f9a2c,0x2a7030,0x6aa834,0xd8b428];let n=0;const add=(x,z,i)=>{if(land.some(q=>/^(column|obelisk|fount2|cannon|lush)/.test(q[0])&&Math.hypot(q[1]-x,q[2]-z)<1.5))return;land.push([rnd2(i,2)<.62?'lushA':'lushB',x,z,i,.95+rnd2(i,4)*.75,G[rnd2(i,6)*5|0],0]);n++};
  for(let i=0;i<30;i++){const s=i/30;add(x0+s*b[2]+rnd2(i,1)*.8,z0-1.9-rnd2(i,3)*3.2,i);if(i<20){add(x0-1.8-rnd2(i,8)*1.6,z0+i/20*b[3],i+40);add(x1+1.8+rnd2(i,9)*1.6,z0+i/20*b[3],i+70)}}
  for(let i=0;i<12;i++)for(const s of[-1,1])add(s*(4.6+i*1.35),z1+1.6+rnd2(i,5)*.6,i+100+s*9)}}
{const u=wallsOf;wallsOf=(r,tint)=>{const z=ZOO[r.k];if(!z||tint)return u(r,tint);const[w,d]=sizeOf(r),x0=r.x-W/2,z0=r.z-ZO-.5,o=r.out>=0?[cx(r.out),cz(r.out)]:null,at=(x,y,a,i,ax,az)=>{if(o&&Math.hypot(x-o[0],y-o[1])<.75)return;const c=cellAt(x+ax*.5,y+az*.5,flr);G3.put(c>=0&&own[c]>0?M.curb:z[4]?M.curb:M.railw,x,0,y,a)};
  for(let i=0;i<w;i++){at(x0+i+.5,z0,0,i,0,-1);at(x0+i+.5,z0+d,PI,i,0,1)}for(let j=0;j<d;j++){at(x0,z0+j+.5,PI/2,j,-1,0);at(x0+w,z0+j+.5,-PI/2,j,1,0)}}}
{const u=daylight;daylight=()=>{u();const g=ENV.glow;if(g)g.k=(.8+dusk*.45)*(pw<.97?.55+.45*Math.sin(tm*23):1);
  /* the picture of the lamps does the work of the old room lights: only the few that move stay */
  if(!onShip())ENV.lights=[];else{ENV.lights=ENV.lights.filter(l=>l[4]!==0xffc880&&l[1]!==1.05);ENV.power*=1.5}
  if(onMuse()){ENV.sunC=PT(ENV.sunC,0xffe0b0,.4);ENV.power*=1.22}}}
{const u=folks;folks=()=>{u();if(!S)return;const e=eye(),near=(x,z)=>Math.hypot(x-cam.x,z-cam.z)<cam.d*1.05+3;
  for(const[m,x,z,a]of LEAVES)if(near(x,z))G3.put(M[m],x,0,z,a);for(const[m,x,z,a,c]of FIX)if(near(x,z)&&faces(a,e)>.05)G3.put(M[m],x,0,z,a,1,c);for(const[x,z,h]of EDGE)if(near(x,z))slab(x,-.003,z,h?1:.05,.012,h?.05:1,0xd8a84a);
  if(cam.d<34)for(const[m,x,z,a,s]of TUFTS)if(near(x,z))G3.put(M[m],x,0,z,a,s);for(const[x,z,a]of HEDGE)if(near(x,z))G3.put(M.curb,x,0,z,a)}}
