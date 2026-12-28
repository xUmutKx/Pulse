/* Son Perde: joints and pins. A figure is flat pieces of hide pinned to one another; a pose is a handful of angles. Forward is positive. */
const PUP={},AT=[];let ATL=null;
/* parts: [name, parent, joint x, joint y, depth, [x0,y0,w,h], draw] */
function puppet(id,h,parts,anim,o={}){const P={id,h,anim,parts:parts.map(([n,par,jx,jy,z,b,draw])=>({n,par,jx,jy,z,b,draw,spr:null,pi:-1,rest:n==='wp'||n==='wpB'?TAU/4:0})),...o};P.parts.forEach(p=>p.pi=P.parts.findIndex(q=>q.n===p.par));P.order=P.parts.map((_,i)=>i).sort((a,b)=>P.parts[a].z-P.parts[b].z);P.m=P.parts.map(()=>[1,0,0,1,0,0]);PUP[id]=P;return P}
function bakePuppets(){for(const id in PUP)for(const p of PUP[id].parts)if(p.draw)p.spr=ATL.put(id+'.'+p.n,p.b[0],p.b[1],p.b[2],p.b[3],p.draw,PUP[id].res||1)}
/* works out where every piece is; pose q: angles by part name, plus x y r sx sy for the whole figure */
function solve(P,q,x,y,face,sc=1,sx=1,sy=1){const c0=Math.cos(q.r||0),s0=Math.sin(q.r||0),R=P.parts,kx=face*sc*sx,ky=sc*sy;const ra=c0*kx,rb=s0*ky,rc=-s0*kx,rd=c0*ky,rx=x+(q.x||0)*kx,ry=y+(q.y||0)*ky;
  for(let i=0;i<R.length;i++){const p=R[i],m=P.m[i];let a,b,c,d,e,f;if(p.pi<0){a=ra;b=rb;c=rc;d=rd;e=rx;f=ry}else{const n=P.m[p.pi];a=n[0];b=n[1];c=n[2];d=n[3];e=n[4];f=n[5]}
    const an=p.rest-(q[p.n]||0),C=Math.cos(an),S=Math.sin(an),st=q['s_'+p.n]||1;m[4]=a*p.jx+c*p.jy+e;m[5]=b*p.jx+d*p.jy+f;m[0]=(a*C+c*S);m[1]=(b*C+d*S);m[2]=(-a*S+c*C)*st;m[3]=(-b*S+d*C)*st}return P.m}
function drawPup(P,col=0xffffffff,mx=0,dx=0,dy=0,skip){for(const i of P.order){const p=P.parts[i];if(!p.spr||skip&&skip[p.n])continue;const m=P.m[i];G.spr(p.spr,m[0],m[1],m[2],m[3],m[4]+dx,m[5]+dy,col,mx)}}
const partAt=(P,n)=>P.m[P.parts.findIndex(p=>p.n===n)];
/* the same figure on paper, for the talking heads and the cover */
function paint2d(c,P,q,x,y,face,sc,skip){const m=solve(P,q,x,y,face,sc).map(a=>a.slice());for(const i of P.order){const p=P.parts[i];if(!p.draw||skip&&skip[p.n])continue;c.save();c.transform(...m[i]);p.draw(c);c.restore()}}
/* poses run after their wish, like leather on a string */
function chase(cur,want,k){for(const n in want)cur[n]=(cur[n]||0)+(want[n]-(cur[n]||0))*k;for(const n in cur)if(!(n in want))cur[n]*=1-k;return cur}
const mixPose=(a,b,k)=>{const o={};for(const n in a)o[n]=a[n]*(1-k);for(const n in b)o[n]=(o[n]||0)+b[n]*k;return o};
const add=(a,b,k=1)=>{for(const n in b)a[n]=(a[n]||0)+b[n]*k;return a};

/* ---------- people: how a body stands, runs, falls ---------- */
const STAND=(tm,o=1)=>({torso:.03+Math.sin(tm*2.4)*.03*o,head:-.03+Math.sin(tm*2.4+.8)*.04*o,armF:.25+Math.sin(tm*2.4)*.05,foreF:.55,armB:-.2,foreB:.5,legF:.16,shinF:-.14,legB:-.2,shinB:-.12,wp:-.25,y:Math.sin(tm*2.4)*.5});
const RUN=(ph,v=1)=>{const s=Math.sin(ph),c=Math.cos(ph);return{torso:.24*v,head:-.14*v,legF:s*.95*v,shinF:-.25-Math.max(0,c)*1.25*v,legB:-s*.95*v,shinB:-.25-Math.max(0,-c)*1.25*v,armF:-s*.8*v+.15,foreF:.9,armB:s*.8*v,foreB:.8,skirt:-.22*v+Math.abs(c)*.06,y:-Math.abs(c)*3*v+1,wp:-.3}};
const JUMP=vy=>vy<0?{torso:.1,head:.12,legF:.75,shinF:-1.2,legB:-.35,shinB:-.5,armF:1.6,foreF:.7,armB:-1.1,foreB:.4,skirt:-.3,wp:-.2}:{torso:.05,head:-.1,legF:.45,shinF:-.5,legB:-.5,shinB:-.8,armF:2.1,foreF:.5,armB:-1.9,foreB:.3,skirt:.35,wp:.1};
/* blows: wind-up, contact */
const BLOW={
 slash:[{torso:-.3,head:.15,armF:2.75,foreF:.9,armB:.7,foreB:.6,legF:.35,shinF:-.35,legB:-.35,wp:-.1},{torso:.42,head:-.2,armF:.95,foreF:.1,armB:-1.1,foreB:.3,legF:.65,shinF:-.45,legB:-.65,shinB:-.1,wp:-1.7,x:3}],
 up:[{torso:.35,armF:-.7,foreF:.3,armB:.5,legF:.3,shinF:-.5,legB:-.4,wp:-1.2,y:3},{torso:-.12,armF:2.2,foreF:.2,armB:-.9,legF:.45,shinF:-.2,legB:-.5,wp:-1.1,x:3}],
 over:[{torso:-.45,head:.25,armF:3.3,foreF:.5,armB:3.0,foreB:.6,legF:.3,shinF:-.5,legB:-.3,wp:.1},{torso:.75,head:-.35,armF:.75,foreF:.05,armB:.9,foreB:.2,legF:.75,shinF:-.75,legB:-.65,wp:-1.75,x:4,y:3}],
 thrust:[{torso:-.15,armF:-.6,foreF:1.9,armB:.9,foreB:.4,legF:.25,shinF:-.4,legB:-.25,wp:-1.35},{torso:.45,head:-.3,armF:1.35,foreF:.12,armB:-1.2,foreB:.2,legF:.85,shinF:-.6,legB:-.8,shinB:.05,wp:-1.52,x:6}],
 spin:[{torso:-.3,armF:-.9,foreF:.5,armB:1.2,legF:.2,shinF:-.6,legB:-.2,wp:-1.4,y:3},{torso:.2,armF:1.5,foreF:0,armB:-1.6,legF:.5,shinF:-.4,legB:-.5,wp:-1.55}],
 cast:[{torso:-.2,head:.2,armF:.4,foreF:1.9,armB:.5,foreB:1.8,legF:.2,shinF:-.3,legB:-.2},{torso:.18,armF:1.9,foreF:.1,armB:2.3,foreB:.1,legF:.4,shinF:-.3,legB:-.45}],
 bow:[{torso:-.08,armB:1.5,foreB:.08,armF:1.45,foreF:1.6,legF:.35,shinF:-.35,legB:-.35,wp:.0},{torso:-.12,armB:1.5,foreB:.08,armF:-.5,foreF:1.3,legF:.35,shinF:-.35,legB:-.35}],
 gun:[{torso:-.1,armF:1.3,foreF:.5,armB:.6,foreB:.8,legF:.3,shinF:-.3,legB:-.3,wp:-1.6},{torso:-.18,armF:2.0,foreF:.3,armB:.4,foreB:.8,legF:.35,shinF:-.3,legB:-.35,wp:-1.2,x:-2}],
 throw:[{torso:-.35,armF:2.9,foreF:1.2,armB:1.2,foreB:.2,legF:.4,shinF:-.3,legB:-.3},{torso:.4,armF:.9,foreF:.1,armB:-.8,legF:.6,shinF:-.5,legB:-.6,x:2}],
 stomp:[{torso:.1,armF:2.4,foreF:.8,armB:2.4,foreB:.8,legF:1.3,shinF:-1.5,legB:-.1,y:-3},{torso:.35,armF:.4,foreF:.3,armB:.4,foreB:.3,legF:.6,shinF:-.9,legB:-.6,shinB:-.6,y:5}],
 butt:[{torso:-.35,head:.4,armF:-.6,foreF:.8,armB:-.7,foreB:.8,legF:.2,shinF:-.6,legB:-.3},{torso:.95,head:-.5,armF:-.8,foreF:.5,armB:-.9,foreB:.4,legF:.7,shinF:-.8,legB:-.9}],
 block:[{torso:-.12,armB:1.35,foreB:.35,armF:-.4,foreF:.9,legF:.45,shinF:-.6,legB:-.45,shinB:-.2,y:2},{torso:.1,armB:1.5,foreB:.1,armF:-.6,foreF:.9,legF:.55,shinF:-.6,legB:-.55,x:3}]};
const HURT={torso:-.5,head:.5,armF:1.3,foreF:.4,armB:1.0,foreB:.4,legF:.4,shinF:-.2,legB:.1,shinB:-.5,x:-2};
const DIZZY=tm=>({torso:.25+Math.sin(tm*5)*.12,head:.4+Math.sin(tm*5+1)*.2,armF:.1,foreF:.1,armB:-.05,foreB:.1,legF:.2,shinF:-.4,legB:-.2,shinB:-.3,y:2,wp:-1});
/* what a body wants to look like right now. e: vx vy ground tm ph st (wind hit rec hurt stun) k (0..1 in that state) blow */
function bodyPose(e,o={}){let q;if(!e.ground&&!e.fly)q=JUMP(e.vy);else if(Math.abs(e.vx)>14)q=RUN(e.ph,clamp(Math.abs(e.vx)/130,.45,1.05));else q=STAND(e.tm+(e.id||0));
  if(o.carry)add(q,o.carry);if(e.st==='stun')return DIZZY(e.tm);if(e.st==='hurt')return HURT;
  const b=e.blow&&BLOW[e.blow];if(b){if(e.st==='wind')q=mixPose(q,b[0],smooth(e.k*1.6));else if(e.st==='hit')q=mixPose(b[0],b[1],smooth(e.k*3+.35));else if(e.st==='rec')q=mixPose(b[1],q,smooth(e.k*1.2-.1))}return q}

/* ---------- people: the cutting ---------- */
const limb=(c,l,w0,w1,d,o)=>H.cut(c,[[-w0,-1.2],[0,-w0*.95],[w0,-1.2],[w1,l-1],[0,l+w1*.7],[-w1,l-1]],d,o);
function face(c,o){const n=o.nose??3,sk=o.skin||'ten';H.cut(c,[[-5.6,-2],[-7.4,-9.5],[-4.2,-16.4],[2.6,-17.2],[6.6,-13.4],[7,-10.6],[7.4+n,-7.4],[6.9,-5.4],[7.3,-3.6],[6,-1.6],[4.6,1.2],[-1.6,1.6]],sk,{line:1.7});
  if(!o.noEye){const ex=o.ex??3,ey=o.ey??-10;c.beginPath();c.ellipse(ex,ey,o.er||2.7,(o.er||2.7)*.72,0,0,TAU);c.fillStyle=o.eye||'#fff6d8';c.fill();c.lineWidth=.9;c.strokeStyle=H.LINE;c.stroke();c.beginPath();c.arc(ex+.7,ey+.1,1.15,0,TAU);c.fillStyle=H.LINE;c.fill();if(o.brow!==0)H.ink(c,[[ex-3.2,ey-(o.brow||2.6)+.2],[ex,ey-(o.brow||2.6)-1.2],[ex+3.2,ey-(o.brow||2.6)+(o.angry?1.6:0)]],1.5)}
  H.ink(c,[[7,-3.7],[5,-3.6+(o.smile?-.0:.3)],[3.8,-3.8-(o.smile?1:-.6)]],.9);H.ink(c,[[-3.4,-9.6],[-4.8,-8.2],[-3.4,-6.6]],.9);if(o.cheek!==0)H.dot(c,1.2,-5.4,.55)}
const BEARD={biyik:(c,d)=>H.cut(c,[[3,-4.6],[7.6,-5.6],[12,-7.4],[9.6,-4],[5.6,-3.2]],d,{line:1.1}),pos:(c,d)=>H.cut(c,[[2,-4.6],[7.6,-5.8],[14,-3],[12,-.4],[7,-2.6],[3.6,-2.2]],d,{line:1.1}),
 sakal:(c,d)=>H.cut(c,[[-3.4,-6],[1,-4],[7.2,-4.6],[9,-1],[6,6],[2.4,9.4,1],[-.6,4],[-4,0]],d,{line:1.3,holes:3,hr:.45,in:2}),top:(c,d)=>H.cut(c,[[-5,-7],[-1,-3.4],[4,-3.6],[7.2,-4.4],[8.4,-1],[5,4.6],[0,5.4],[-5,2]],d,{line:1.3}),uzun:(c,d)=>H.cut(c,[[-3,-6],[2,-4],[7,-4.6],[9,0],[7.6,9],[4,18,1],[1.4,10],[-2,3]],d,{line:1.3,holes:3.2,hr:.45,in:2})};
const HAT={fes:(c,d)=>{H.cut(c,[[-7,-13],[-5,-23.4,1],[4,-24,1],[6.4,-14.4]],d,{holes:3});H.ink(c,[[-1,-24],[-6,-23],[-9,-15]],1.2);H.ball(c,-9,-13.4,1.8,'kara',{line:.8})},
 sarik:(c,d)=>{H.cut(c,[[-4,-18],[-3,-25],[1,-28],[4,-24],[4.6,-18]],'al');H.cut(c,[[-9.6,-14],[-8.6,-20.4],[-1,-22.4],[7,-20.6],[9.6,-15.4],[5,-12.6],[-4,-11.6]],d,{line:1.7});for(const q of[-5.4,-1.4,2.8])H.ink(c,[[q-1.6,-12.6],[q+.8,-17],[q+3.4,-21]],.9);H.MOT.rozet(c,1,-16.6,.32,null,6)},
 kavuk:(c,d)=>{H.cut(c,[[-8,-13.4],[-10.6,-24],[-5,-32],[4,-32.4],[9.6,-25],[7.6,-14]],d,{holes:3.2});for(const q of[-5,0,4.6])H.ink(c,[[q,-14],[q*1.35,-24],[q*.7,-31]],.9);H.cut(c,[[-8.6,-12],[-8.6,-16],[7.8,-17],[8.2,-12.8]],'kemik',{line:1.4})},
 kulah:(c,d)=>{H.cut(c,[[-7.4,-12.6],[-6,-20],[-3,-30],[-6,-37],[-3.4,-38.6],[1.6,-31],[5.4,-21],[7,-13.6]],d,{holes:3.2})},
 baslik:(c,d)=>{H.cut(c,[[-10,-3],[-9.6,-13],[-5,-20],[2,-20.6],[7.4,-15.6],[5,-14],[-1,-14.8],[-4.6,-9],[-4.4,-2]],d,{holes:3})},
 bandana:(c,d)=>{H.cut(c,[[-7.6,-10.4],[-6.6,-17],[1,-19.6],[7,-15],[6.6,-12.8]],d,{draw:H.FILL.mot('benek',.32,5,4,'#fff2c8')});H.cut(c,[[-6.8,-12],[-13,-13],[-16,-9],[-12,-9.6],[-7.6,-9.4]],d,{line:1.2})},
 migfer:(c,d)=>{H.cut(c,[[-8,-9],[-8,-17],[-3,-23],[-1,-29,1],[1.4,-23],[7,-17],[7.6,-11.6],[3,-12.4]],d,{holes:3,hr:.5});H.cut(c,[[5.6,-13],[8,-13],[8.6,-5],[7,-5]],d,{line:1.1})},
 kukuleta:(c,d)=>{H.cut(c,[[-9,2],[-10,-10],[-6,-20],[2,-24],[4,-23],[6,-16],[6.6,-12],[1,-13.6],[-2,-8],[-1,1]],d,{holes:3})},
 hasir:(c,d)=>{H.cut(c,[[-5,-14],[-4,-21],[3,-21.6],[5.4,-14.6]],d);H.cut(c,[[-14,-11],[-8,-14.6],[7,-15.4],[15,-13],[7,-11.6],[-6,-10.6]],d,{holes:3,hr:.45,in:1.9})},
 kaptan:(c,d)=>{H.cut(c,[[-10,-14],[-8,-22],[0,-19.6],[9,-23],[11,-15],[3,-12.4]],d,{holes:3});H.MOT.rozet(c,1,-16.4,.3,null,6)},
 sac:(c,d)=>H.cut(c,[[-6,0],[-10,-6],[-9.6,-14],[-3,-19.6],[4,-19],[6.8,-14.6],[1,-14.8],[-3,-11],[-3.6,-5]],d,{line:1.4}),yok:()=>{}};
function human(id,o){const b=o.bulk||1,co=o.coat||'al',tr=o.trim||'zer',pa=o.pants||'civit',sh=o.shoe||'kahve',sk=o.skin||'ten',sl=o.sleeve||co,L=o.skirt??9,lw=o.limb||1;
  const parts=[['torso',null,0,0,5,[-13*b-3,-27,26*b+8,34],c=>{H.cut(c,[[-6*b,3],[-7.4*b,-7],[-5.6*b,-18],[0,-21.6],[5.4*b,-18.4],[(o.belly||7.6)*b,-8],[6.8*b,3]],co,{holes:o.holes??3.2,draw:o.fill});if(o.vest)H.cut(c,[[-6.4*b,0],[-7*b,-9],[-5.4*b,-18],[-1,-20],[1,-8],[-.6,1]],o.vest,{line:1.2,holes:3,hr:.45,in:1.9});H.cut(c,[[-7*b,-.6],[7.6*b,-1.4],[7.8*b,3],[-6.8*b,3.6]],tr,{line:1.4});for(let i=-2;i<3;i++)H.dot(c,i*2.7*b,1.2,.5);o.torsoX&&o.torsoX(c)}],
   ['skirt','torso',0,1.5,4.5,[-15*b-2,-5,30*b+6,L+13],c=>{if(L)H.cut(c,[[-6.4*b,-2],[6.8*b,-2],[8.2*b,L*.5],[(8.6+L*.12)*b,L],[2*b,L+2],[-4*b,L+1.4],[-(9+L*.12)*b,L-1]],o.skirtDye||co,{holes:o.holes??3.2,draw:o.skirtFill||o.fill});o.skirtX&&o.skirtX(c)}],
   ['head','torso',.6,-19.6,6,[-22,-42,44,56],c=>{o.headB&&o.headB(c);if(o.faceDraw)o.faceDraw(c);else face(c,o);if(o.beard)BEARD[o.beard](c,o.hair||'kara');if(o.hat)HAT[o.hat](c,o.hatDye||'al');o.headX&&o.headX(c)}],
   ['armB','torso',-1.5*b,-16.6,2,[-6*b,-6,12*b,18],c=>limb(c,9.5,3.3*lw,2.8*lw,sl,{line:1.5,tex:1})],['foreB','armB',0,9,1.9,[-6*b,-6,12*b,20],c=>{limb(c,8.6,2.8*lw,2.3*lw,sl,{line:1.5});H.ball(c,0,10,2.5*lw,sk,{line:1.3})}],
   ['legB','torso',-1.8*b,2,3,[-7*b,-6,14*b,19],c=>limb(c,10,3.8*b,3.2*lw,pa,{line:1.5})],['shinB','legB',0,9.4,2.9,[-8,-6,20,22],c=>shin(c,pa,sh,lw,o)],
   ['legF','torso',2.2*b,2,4,[-7*b,-6,14*b,19],c=>limb(c,10,3.8*b,3.2*lw,pa,{line:1.5})],['shinF','legF',0,9.4,3.9,[-8,-6,20,22],c=>shin(c,pa,sh,lw,o)],
   ['armF','torso',1*b,-16.4,8,[-6*b,-6,12*b,18],c=>{limb(c,9.5,3.5*lw,2.9*lw,sl,{line:1.6});H.dot(c,0,0,.8,'#caa46a')}],['foreF','armF',0,9,8.1,[-6*b,-6,12*b,20],c=>{limb(c,8.6,2.9*lw,2.4*lw,sl,{line:1.6});H.slit(c,[[-2*lw,6.6],[2*lw,6.6]],.7);H.ball(c,0,10,2.7*lw,sk,{line:1.4})}]];
  if(o.wp)parts.push(['wp','foreF',0,10,o.wpz||7.9,ITEM[o.wp].b,c=>ITEM[o.wp].d(c)]);if(o.wpB)parts.push(['wpB','foreB',0,10,o.wbz||2.4,ITEM[o.wpB].b,c=>ITEM[o.wpB].d(c)]);if(o.more)parts.push(...o.more);
  return puppet(id,58,parts,o.anim||((e)=>bodyPose(e,o)),{hum:1,sc:o.k||1,foot:22.6,res:o.res||1,port:o.port})}
function shin(c,pa,sh,w,o){limb(c,8.6,3*w,2.1*w,o.sock||pa,{line:1.5});if(o.barefoot){H.cut(c,[[-2.4,7],[2.4,7],[8,10],[7,11.8],[-2.8,11.8]],o.skin||'ten',{line:1.3});return}H.cut(c,[[-3,6.4],[2.6,6.4],[6,9],[10,8.2],[12,4.6],[12.8,8],[9,12],[-3,12]],sh,{line:1.4});H.dot(c,1.2,9.6,.5)}
