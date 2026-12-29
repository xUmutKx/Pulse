/* Paper dolls with pins at the joints. */
const RIG=(()=>{
  const sin=Math.sin,cos=Math.cos,ab=Math.abs,cl=(v,a,b)=>v<a?a:v>b?b:v;
  const pt=(R,n,m,o)=>G.part(n,mul(R,m),o);
  const ease=k=>{k=cl(k,0,1);return 1+2.2*Math.pow(k-1,3)+1.2*Math.pow(k-1,2)};
  /** Scenery that folds up out of the ground: k 0..1. */
  const lean=k=>k>=1?-.16:-.16-(1-ease(k))*1.38;
  const YE={sheep:[.02,.34],goat:[.02,.38],hare:[.02,.35],fox:[.02,.35],hog:[.02,.27],bear:[.02,.38],cat:[.02,.35],owl:[.01,.34],crow:[.02,.38],badger:[.02,.38],deer:[.02,.37],mole:[.02,.44],wolf:[.01,.40],frog:[.01,.58],squirrel:[.02,.34],turtle:[.01,.36],boar:[.02,.36],duck:[.02,.36]};
  const HY={sheep:.70,goat:.60,hare:.58,fox:.60,hog:.64,bear:.64,cat:.60,owl:.64,crow:.62,badger:.60,deer:.58,mole:.62,wolf:.60,frog:.64,squirrel:.58,turtle:.80,boar:.62,duck:.62};
  /** What a follower wears; those from before the wardrobe get something of their own that never changes. */
  const lookOf=f=>f.lk||(f.lk={h:'',r:(f.id*7+f.n)%9,m:(f.id*5+f.n)%3?'':ART.more.MARKS[(f.id+f.n)%6]});
  const ROBE=[[1,1,1],[.80,.62,.92],[.95,.45,.42],[.55,.38,.68],[1,.80,.5]];
  /** The black ram. o: x y z yaw t mv(0..1) atk{k,w,side} roll fl a lean(-1..1) cloak blink dead look */
  function ram(o){
    const k=o.mv||0,ph=o.t*11,b=ab(sin(ph))*.09*k,br=sin(o.t*2.4)*.018*(1-k),s=o.s||.92,sq=(o.sq||0)+(ab(cos(ph))-.5)*.10*k,lag=o.lag||0;
    G.plate(o.x,o.y||0,o.z,o.yaw||0,-.10,{k:o.k||0});const tr=(DB.cloak[o.cloak]||DB.cloak.kara).t,f=o.fl||0,a=o.a===undefined?1:o.a,op={f,a},oc={f,a,t:tr};
    let R=mat(0,0,0,s*(1+sq*.5),s*(1-sq*.5));
    if(o.roll){const q=o.roll;R=mul(mat(0,.75*s,-q*6.283,s*.82,s*.82),mat(0,-.8,0))}
    if(o.dead)R=mul(R,mat(0,.1,-1.45*ease(o.dead)));
    const ti=-.10*k+(o.tilt||0);
    pt(R,'pCape',mat(-.03,1.10+b,ti*.4+.16*k+lag*.5+sin(o.t*3)*.03,1+ab(lag)*.12,1-.05*sin(ph)),oc);
    const at=o.atk,ar=at?at.a:0;
    pt(R,'pArm',mat(-.27,1.0+b,-.35-sin(ph)*.7*k+(o.up?2.5:0)),op);
    for(const q of[-1,1])pt(R,'pLeg',mat(q*(.13+.02*k),.42+b*.6,sin(ph+(q>0?0:3.14))*.75*k,1,1),op);
    const B=mul(R,mat(0,.30+b,ti,1+br,1-br));pt(B,'pBody',mat(0,0,0),op);
    const hx=.02,hy=.80;pt(B,'pScarf',mat(hx,hy-.02,sin(ph)*.05*k),op);pt(B,'pBell',mat(hx+.02,hy-.16,sin(o.t*5+1)*.16*(k+.25)),op);
    const Hd=mul(B,mat(hx,hy+.0,-ti*.8+sin(ph+.6)*.05*k+(o.nod||0),1,1+br));pt(Hd,'pHead',mat(0,0,0),op);
    const ln_=o.lean||0;if(ln_>.25){pt(Hd,'hFlow',mat(-.42,.78,.4),op);if(ln_>.6)pt(Hd,'hFlow',mat(.44,.74,-.4),op)}else if(ln_<-.25){pt(Hd,'hSpike',mat(-.40,.78,.35),op);if(ln_<-.6)pt(Hd,'hSpike',mat(.42,.76,-.35),op)}
    pt(Hd,o.dead||o.blink?'eShutP':ln_<-.45?'pEyeR':ln_>.45?'pEyeK':'pEye',mat(.03,.36,0),{f,a,gl:ln_<-.45?1.2:0});
    if(o.w){const A=mul(B,mat(.27,.70,at?ar:.35+sin(ph)*.5*k));pt(A,'w_'+o.w,mat(.0,-.42,at?-.15:-.5,.94),op);pt(A,'pArm',mat(0,0,0),op)}else pt(R,'pArm',mat(.27,1.0+b,.35+sin(ph)*.7*k-(o.up?2.5:0)),op);
    if(o.wool){G.part('wool',mat(0,.95*s,o.t*.8,1.05+sin(o.t*4)*.03),{a:.8,ns:1})}
  }
  /** A follower: f has sp, coat, rank; o has x z yaw t mv pose eyes. */
  function fol(f,o){
    const k=o.mv||0,ph=o.t*10+(f.id||0),s=(o.s||1)*(f.kid?.72:1)*.98,lk=lookOf(f),po=o.pose,C_=COAT[f.coat%COAT.length],a=o.a===undefined?1:o.a,op={f:o.fl||0,a},oc={t:C_,f:op.f,a},or={t:lk.r?o.pale?[.8,.8,.95]:[1,1,1]:ROBE[Math.min(4,f.rank||0)],f:op.f,a},RB=lk.r?'fR'+lk.r:'fRobe';
    const HEAD=(H,ey)=>{pt(H,'h_'+f.sp,mat(0,0,0),oc);if(lk.m)pt(H,'k_'+lk.m,mat(0,0,0),op);if(ey)pt(H,ey,mat(...YE[f.sp],0),op);if(lk.h==='maske')pt(H,'hat_maske',mat(.02,YE[f.sp][1]+.02,0,.95),op);else if(lk.h)pt(H,'hat_'+lk.h,mat(.01,HY[f.sp],-.06),op)};
    let b=ab(sin(ph))*.09*k,ti=-.08*k,la=0,ra=0,hy=0,hr=0,sq=0,kn=0,ey=o.eyes||'eHole';const t=o.t+(f.id||0)*1.7;
    if(o.blink)ey='eShut';
    if(po==='sleep'){G.plate(o.x,.16,o.z,o.yaw||0,-1.1,{k:.1});const R=mul(mat(-.05,.12,1.5,s*.95),mat(0,-.55,0));pt(R,RB,mat(0,.26,0,1.05,.9+.03*sin(t*1.6)),or);const H=mul(R,mat(0,.80,-.15+.02*sin(t*1.6)));HEAD(H,'eShut');return}
    G.plate(o.x,o.y||0,o.z,o.yaw||0,-.10,{k:o.k||0});
    if(po==='pray'){const q=(sin(t*1.8)+1)/2;ti=-.10-.35*q;la=2.4-1.2*q;ra=-2.4+1.2*q;kn=.16;ey=o.blink?'eShut':ey}
    else if(po==='work'){const q=(t*1.5)%1,w=q<.6?q/.6:1-(q-.6)/.4;ra=2.3-2.5*(1-w);ti=.05-.22*(1-w);la=.5}
    else if(po==='eat'){ra=1.5+.35*sin(t*5);la=-1.2;hr=-.08+.06*sin(t*10)}
    else if(po==='dance'){b=ab(sin(t*6))*.22;la=-2.4+sin(t*6)*.6;ra=2.4+sin(t*6+1)*.6;ti=sin(t*3)*.16;hr=-ti*1.2;ey='eHappy'}
    else if(po==='sick'){ti=-.12;hr=.2+.03*sin(t*2);ey='eTired'}
    else if(po==='grr'){la=.9;ra=-.9;hr=.05*sin(t*9);ey='eAngry'}
    else if(po==='cheer'){b=ab(sin(t*7))*.14;la=-2.7;ra=2.7;ey='eHappy'}
    else if(po==='tied'){la=.25;ra=-.25;hr=.12*sin(t*2.5);ti=.05*sin(t*2.5)}
    else if(po==='sit')kn=.2;
    else if(po==='chat'){hr=.10*sin(t*6);ra=.9+.5*sin(t*5);la=-.3;ey=o.blink?'eShut':'eHappy'}
    else if(po==='heave'){const q=ab(sin(t*7));la=-1.9-q*.5;ra=1.9+q*.5;ti=.12*sin(t*7);ey='eAngry';b=q*.05}
    else if(po==='carry'){la=-2.5;ra=2.5;b=ab(sin(ph))*.07*k}
    else if(po==='row'){const q=sin(t*2);la=1.2+q*.6;ra=-1.2-q*.6;ti=q*.16}
    else{hr=.04*sin(t*1.3);sq=.015*sin(t*2.2)}
    sq+=(ab(cos(ph))-.45)*.12*k+(o.sq||0);if(po==='dance'||po==='cheer')sq+=(ab(cos(t*6))-.5)*.14;
    const R=mat(0,-kn,0,s*(1+sq),s*(1-sq));
    if(!kn)for(const q of[-1,1])pt(R,'fLeg',mat(q*.12,.30+b,sin(ph+(q>0?0:3.14))*.7*k),op);
    const B=mul(R,mat(0,.25+b+(kn?.0:0),ti));
    pt(B,'fArm',mat(-.21,.50,(la||-.18-sin(ph)*.5*k)),oc);
    pt(B,RB,mat(0,0,0),or);
    if(f.rank>=1)pt(B,'fCollar',mat(0,.55,0),op);if(f.rank>=2)pt(B,'fSash',mat(-.04,.52,-.25),op);
    const A=mul(B,mat(.21,.50,(ra||.18+sin(ph)*.5*k)));if(o.tool)pt(A,o.tool,mat(.0,-.30,po==='work'?1.0:.4,1),op);
    pt(A,'fArm',mat(0,0,0),oc);
    const H=mul(B,mat(0,.56+hy+sin(ph*2+1)*.012*k,hr-ti*.6+sin(ph+.8)*.05*k,1+sq*.3,1-sq*.3));if(f.kid){H[0]*=1.12;H[3]*=1.12}HEAD(H,ey);
    if(!lk.h||lk.h==='maske'){if(f.rank>=4)pt(H,'aCrown',mat(.01,HY[f.sp]+.06,-.06),op);else if(f.rank===3)pt(H,'aCap',mat(.0,HY[f.sp],-.08),op)}
    if(f.old)pt(B,'aCrook',mat(.36,.32,0,.9),op);
    if(po==='tied')for(const y of[.18,.34])G.part('chain',mul(B,mat(-.27,y,1.57,1)),op);
  }
  const tor=(o)=>{G.plate(o.x,0,o.z,o.yaw||0,-.10);const b=sin(o.t*1.4)*.02,R=mat(0,0,0,1.0);pt(R,'tosHead',mat(.42,.46+b,sin(o.t*.9)*.06),{});pt(R,'tosBody',mat(0,b*.5,0,1,1+b),{})};
  const mag=(o)=>{G.plate(o.x,0,o.z,o.yaw||0,-.10);const h=ab(sin(o.t*2.1))>.97?.05:0;G.part('sack',mat(-.75,0,.05,.9));G.part('magpie',mat(0,h,sin(o.t*1.7)*.04,1.05),{})};
  /** A speech bubble with a sign in it over a head. */
  const bub=(x,z,h,ic,t)=>{G.plate(x,h+sin(t*3)*.05,z+.02,0,-.10,{ns:1,full:1,nf:1});G.part('bub',mat(.1,0,0,.92),{ns:1});G.part('b_'+ic,mat(.23,.29,0,.72),{ns:1})};
  // ------------------------------------------------------------ enemies. e: x y z yaw t mv k(0..1 wind up) act hit
  const E=[[],[],[],[]];
  const R0=(e,h)=>{G.plate(e.x,e.y||0,e.z,e.yaw||0,-.10);const w=e.k||0,sq=(e.sq||0);const s=(e.s||1);return mat(0,0,e.rot||0,s*(1+w*.16+sq),s*(1-w*.2-sq))};
  const fx=e=>({f:e.fl||0,a:e.a===undefined?1:e.a,t:e.tint});
  E[0][0]=e=>{const R=R0(e),o=fx(e),p=e.t*13,b=ab(sin(p))*.08*e.mv;for(const q of[-1,1])pt(R,'e1l',mat(q*.15,.30+b,sin(p+(q>0?0:3.14))*.9*e.mv),o);pt(R,'e1',mat(0,.24+b,sin(p)*.12*e.mv+(e.k||0)*.3),o)};
  E[0][1]=e=>{const R=R0(e),o=fx(e),b=ab(sin(e.t*7))*.16*e.mv;const B=mul(R,mat(0,.38+b,sin(e.t*3)*.05));pt(B,'e2a',mat(-.24,.70,-.9-(e.k||0)*1.4),o);pt(B,'e2',mat(0,0,0),o);pt(B,'e2h',mat(0,.72,sin(e.t*3+1)*.08),o);pt(B,'e2a',mat(.24,.70,.9+(e.k||0)*1.4),o)};
  E[0][2]=e=>{const R=R0(e),o=fx(e);pt(R,'e3',mat(0,.5,-(e.roll||0)),o);pt(R,'e3f',mat(.04,.5,0,1,e.k?.6:1),o)};
  E[0][3]=e=>{const R=R0(e),o=fx(e),w=sin(e.t*2)*.07;pt(R,'e4',mat(0,0,w),o);pt(R,'e4h',mat(-.08+w*-1,1.0,w*2,1+(e.k||0)*.25),o)};
  E[1][0]=e=>{const R=R0(e),o=fx(e);pt(R,(e.k||0)>.15||e.y>.2?'e1o':'e1',mat(0,.08,0),o)};
  E[1][1]=e=>{const R=R0(e),o=fx(e),w=.55+.45*sin(e.t*17),y=.9+sin(e.t*2.6)*.12;pt(R,'e2w',mat(-.02,y,.0,-w,1),o);pt(R,'e2w',mat(.02,y,.0,w,1),o);pt(R,'e2',mat(0,y,0),o)};
  E[1][2]=e=>{const R=R0(e),o=fx(e);const q=sin(e.t*4)*.05*e.mv;pt(R,'e3',mat(0,.08,0,1+q,1-q),o)};
  E[1][3]=e=>{const R=R0(e),o=fx(e);pt(R,'e4',mat(0,.05,sin(e.t*2.2)*.09,1,1+sin(e.t*4.4)*.03),o)};
  const quad=(b,h,l,hx,hy,ly,ls)=>e=>{const R=R0(e),o=fx(e),p=e.t*14,bb=ab(sin(p))*.07*e.mv;const lg=(x,q)=>pt(R,l,mat(x,ly+bb,sin(p+q)*.8*e.mv+(e.k||0)*.4,ls||1),o);lg(-.26,0);lg(.34,2);const B=mul(R,mat(0,ly+.12+bb,sin(p)*.06*e.mv-(e.k||0)*.12));pt(B,b,mat(0,0,0),o);pt(B,h,mat(hx,hy,sin(e.t*3)*.06+(e.k||0)*.35),o);lg(-.16,3.1);lg(.24,5)};
  E[2][0]=quad('e1','e1h','e1l',.42,.18,.46,1);
  E[2][1]=e=>{const R=R0(e),o=fx(e);pt(R,'e2',mat(0,.56,-(e.roll||0)),o);pt(R,'e2f',mat(.02,.56,sin(e.t*4)*.08),o)};
  E[2][2]=e=>{const R=R0(e),o=fx(e);pt(R,'e3',mat(0,.28+sin(e.t*2.4)*.08,sin(e.t*1.7)*.07),o)};
  E[2][3]=e=>{const R=R0(e),o=fx(e),p=e.t*12;pt(R,'e4',mat(0,.12+ab(sin(p))*.14*e.mv,sin(p)*.1*e.mv,1+(e.fuse||0)*.35),o);if(e.fuse)pt(R,'flame',mat(0,.98,0,.6),{gl:1.3,ns:1})};
  E[3][0]=e=>{const R=R0(e),o=fx(e),p=e.t*10,bb=ab(sin(p))*.05*e.mv;for(const q of[-.2,.2])pt(R,'e1l',mat(q,.36+bb,sin(p+q*9)*.7*e.mv),o);pt(R,'e1',mat(0,.24+bb,0),o);pt(R,'e1h',mat(.36,.42+bb,sin(e.t*2)*.05),o)};
  E[3][1]=quad('e2','e2h','e1l',.44,.2,.40,1.05);
  E[3][2]=e=>{const R=R0(e),o=fx(e);pt(R,'e3',mat(0,.08+sin(e.t*2)*.05,sin(e.t*1.4)*.05,1,1+sin(e.t*3)*.02),o);pt(R,'aCrook',mat(.62,.62,(e.k||0)*1.6-(e.sw||0)*2.4,1.05),o)};
  E[3][3]=e=>{const R=R0(e),o=fx(e),w=.5+.5*sin(e.t*15),y=1+sin(e.t*3)*.12;pt(R,'e4w',mat(-.12,y,.3,-(.4+w*.6),1),o);pt(R,'e4w',mat(.12,y,-.3,.4+w*.6,1),o);pt(R,'e4',mat(0,y,sin(e.t*2)*.1),{...o,gl:1.05})};
  // guardians
  const Gd=[];
  Gd[0]=e=>{const R=R0(e),o=fx(e),p=e.t*6,b=ab(sin(p))*.08*e.mv,k=e.k||0;const B=mul(R,mat(0,.62+b,sin(p)*.05*e.mv-k*.08));pt(B,'ga',mat(-.52,1.65,-.25-sin(p)*.2),o);pt(B,'g',mat(0,0,0),o);const A=mul(B,mat(.5,1.65,.5+k*1.7-(e.sw||0)*2.6));pt(A,'gw',mat(0,-1.12,.35,.95),o);pt(A,'ga',mat(0,0,0),o);pt(B,'gh',mat(.02,1.72,sin(e.t*2)*.05+k*.1),o)};
  Gd[1]=e=>{const R=R0(e),o=fx(e),k=e.k||0,b=ab(sin(e.t*7))*.1*e.mv;const B=mul(R,mat(0,b,-k*.12+(e.sw||0)*.2));pt(B,'g',mat(0,0,0),o);pt(B,'gh',mat(.52,1.42,.1-k*.5+(e.sw||0)*1.0+sin(e.t*1.6)*.05),o);const L=mul(B,mat(-.55,1.7,sin(e.t*2.2)*.2));pt(L,'gw',mat(0,0,0,.8),{...o,gl:1.1})};
  Gd[2]=e=>{const R=R0(e),o=fx(e),p=e.t*6,b=ab(sin(p))*.08*e.mv,k=e.k||0;const B=mul(R,mat(0,b,sin(p)*.05*e.mv));pt(B,'ga',mat(-.85,1.6,-.3-sin(p)*.2),o);pt(B,'g',mat(0,.02,0,1+sin(e.t*3)*.015,1-sin(e.t*3)*.015),o);pt(B,'gh',mat(.03,1.75,sin(e.t*2.4)*.06),o);const A=mul(B,mat(.85,1.6,.3+k*2.2-(e.sw||0)*2.8));pt(A,'gw',mat(0,-1.0,.4,.85),o);pt(A,'ga',mat(0,0,0),o)};
  Gd[3]=e=>{const R=R0(e),o=fx(e),p=e.t*(8+e.mv*5),b=ab(sin(p))*.1*e.mv,k=e.k||0;for(const q of[[-.72,0],[.62,2]])pt(R,'ga',mat(q[0],.82+b,sin(p+q[1])*.6*e.mv,1),o);const B=mul(R,mat(0,.62+b,sin(p)*.04*e.mv-k*.14));pt(B,'g',mat(0,.1,0),o);for(const q of[[-.5,3.1],[.42,5]])pt(R,'ga',mat(q[0],.82+b,sin(p+q[1])*.6*e.mv,1),o);pt(B,'gh',mat(1.05,.75,sin(e.t*2)*.05-k*.5),o);pt(B,'gw',mat(.95,.30,sin(e.t*6)*.2*(e.mv+.2),.7),o)};
  // the four
  const Sp=[];
  Sp[0]=e=>{const R=R0(e),o=fx(e),k=e.k||0,w=sin(e.t*1.3)*.04;const B=mul(R,mat(0,0,w));const ar=(s,a)=>{const A=mul(B,mat(s*1.05,2.3,s*(a),s,1));pt(A,'sa',mat(0,0,0,1.05),o)};ar(-1,-.9-k*1.5+sin(e.t*1.7)*.15);ar(1,-.9-k*1.5+sin(e.t*1.7+1)*.15);pt(B,'s',mat(0,-.1,0,1+sin(e.t*2)*.012,1),o);pt(B,'sh',mat(0,2.55,-w*1.5+sin(e.t*1.1)*.05,1.05+k*.06),o)};
  Sp[1]=e=>{const R=R0(e),o=fx(e),k=e.k||0,br=sin(e.t*1.4)*.02,op=e.open||0;const B=mul(R,mat(0,-.05,0,1+br+k*.06,1-br-k*.08));pt(B,'s',mat(0,0,0),o);if(e.mouth)pt(B,'sh',mat(0,1.05,0,1.15,e.mouth),o);for(const q of[[-1.25,2.55,.0,1.15],[1.2,2.6,1,1.15],[-.45,3.05,2,.95],[.5,3.0,3,1],[0,2.42,4,.8],[-1.75,1.95,5,.7],[1.75,2.0,6,.75]]){const on=op>q[2]/7;pt(B,on?'seye':'seyec',mat(q[0],q[1]-.55,sin(e.t+q[2])*.05,q[3],q[3]*(on?.92+.08*sin(e.t*2+q[2]):1)),{...o,gl:on&&G.env.night>.3?1:0})}for(const s of[-1,1])pt(R,'sa',mat(s*1.75,.05+(e.slam&&e.slam===s?1.4*k:0),0,s*1.1,1.1),o)};
  Sp[2]=e=>{const R=R0(e),o=fx(e),k=e.k||0;const B=mul(R,mat(0,-.05,sin(e.t*1.1)*.03));pt(B,'sx',mat(0,3.4,e.t*(.4+(e.spin||0)*5),1.0),o);pt(B,'s',mat(0,0,0,1+sin(e.t*1.8)*.012,1),o);pt(B,'sh',mat(0,2.55,sin(e.t*1.5)*.05,1.12),o);for(const s of[-1,1])pt(B,'sa',mat(s*(1.95+.15*sin(e.t*1.9+s)),1.35+(e.slam===s||e.slam===2?1.7*k:0)+.12*sin(e.t*2.3+s),s*.15,s*1.05,1.05),o)};
  Sp[3]=e=>{const R=R0(e),o=fx(e),k=e.k||0,h=.12+sin(e.t*1.2)*.1;const B=mul(R,mat(0,h,sin(e.t*.9)*.03));const A=mul(B,mat(1.75,2.2,k*.9-(e.sw||0)*1.6+sin(e.t)*.04));pt(A,'gx',mat(0,.1,0,1.02),o);pt(B,'s',mat(0,0,0,1+sin(e.t*2)*.01,1),o);pt(A,'sa',mat(-.02,-.05,0,.95),o);pt(B,'sa',mat(-1.6,1.75+sin(e.t*1.6)*.1+k*.9,.2,-.95,.95),o);pt(B,'sh',mat(0,3.15,sin(e.t*1.1)*.05-k*.06,1.1),o)};
  // the two who stand there at the very end: the bell that will not be broken, and Nine
  Gd[4]=e=>{const R=R0(e),o=fx(e),k=e.k||0,w=sin(e.t*1.6)*.05;const B=mul(R,mat(0,.35+ab(sin(e.t*1.6))*.12,w+k*.08));pt(B,'tongue',mat(0,.55,-w*4+sin(e.t*3)*.3+(e.sw||0)*1.4),o);pt(B,'voice',mat(0,0,0,.95*(1+k*.05),.95*(1-k*.04)),o);pt(B,'voiceh',mat(0,3.45,-w,.98),o)};
  Gd[5]=e=>{const at=e.st==='wind'||e.sw>0;ram({x:e.x,z:e.z,yaw:e.yaw,t:e.t*.8,mv:e.mv,s:1.25*(e.s||1),cloak:'kemik',lean:0,w:'degnek',atk:at?{a:e.st==='wind'?.6+e.k*1.9:-1.1+(1-e.sw)*1.2}:null,fl:e.fl,blink:sin(e.t*.9)>.96})};
  return{lookOf,YE,HY,ram,fol,tor,mag,bub,E,Gd,Sp,lean,ease,cl}
})();
