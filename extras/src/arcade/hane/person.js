/* Hane: a person: how she is made and how she moves. Bones are turned by a pose, a list of angles; one pose flows into the next. Facing +z her left hand is at +x. */
'use strict';
const LOOKS={defne:{name:'Defne',skin:'#e3ab86',hair:'#4b2b20',top:'#dfa43a',low:'#2f5d66',shoe:'#f3ece0',band:'#c4573a'}};
function makePerson(L){const B={},mk=(k,f)=>{const g=new Geo;f(g);B[k]=g.done()},sk=hex(L.skin),skD=sk.map((v,i)=>v*[.97,.9,.88][i]);
  const top=(g,c=L.top)=>g.ink(c,LN,.04,0,.22),low=g=>g.ink(L.low,LN,.05,0,.2),skin=g=>g.ink(sk,0,.18);
  mk('pelvis',g=>{low(g).loft([{y:-.13,a:.1,b:.085,k:2.3},{y:-.09,a:.15,b:.108,k:2.3},{y:-.02,a:.158,b:.112,k:2.3},{y:.06,a:.142,b:.103,k:2.2},{y:.12,a:.128,b:.096,k:2.1}],20)});
  mk('chest',g=>{top(g).loft([{y:-.1,a:.158,b:.118,k:2.2},{y:-.085,a:.166,b:.124,k:2.2},{y:-.045,a:.16,b:.118,k:2.2},{y:.06,a:.142,b:.108,k:2.2},{y:.18,a:.153,b:.118,z:.01,k:2.25},{y:.27,a:.168,b:.114,z:.005,k:2.35},{y:.34,a:.172,b:.096,k:2.3},{y:.385,a:.13,b:.08,k:2.1},{y:.41,a:.075,b:.066},{y:.44,a:.062,b:.06},{y:.455,a:.058,b:.056}],24,{open:1});g.ink(hex(L.top).map(v=>v*.86),LN,.04,0,.12).loft([{y:-.108,a:.16,b:.12,k:2.2},{y:-.1,a:.17,b:.128,k:2.2},{y:-.06,a:.169,b:.127,k:2.2},{y:-.052,a:.16,b:.118,k:2.2}],24,{open:1}).lathe(0,.425,0,[[.058,0],[.07,.008],[.068,.035],[.055,.042]],18)});
  mk('neck',g=>{skin(g).lathe(0,-.06,.004,[[.05,0],[.045,.06],[.05,.12]],14)});
  /* the head: its front half carries the face */
  const hy=.155,rings=[-1,-.94,-.8,-.55,-.25,.05,.35,.62,.82,.95,1].map(k=>{const s=Math.sqrt(Math.max(0,1-k*k)),j=k<0?1-.2*k*k:1;return{y:hy+k*.135,a:s*.112*j+.0005,b:s*.118*(k<0?1-.08*k*k:1)+.0005,z:k<0?-k*.014:0}});
  const S=128/.235,uv=p=>[(64+p[0]*S)/512,(64-(p[1]-hy+.012)*S)/512];
  mk('head',g=>{skin(g).loft(rings,28,{skip:a=>Math.sin(a)>0,open:1});g.ink(sk,TX.face,.2).loft(rings,28,{skip:a=>Math.sin(a)<0,open:1,uv});skin(g);g.ink(skD,0,.2).ball(0,hy-.022,.121,.0125,.014,.013,10);skin(g);});
  mk('hair',g=>{g.ink(L.hair,W,.35,0,.35,1);const H=[-.62,-.45,-.15,.15,.42,.66,.85,.96,1].map(k=>{const s=Math.sqrt(Math.max(0,1-k*k*.98));return{y:hy+.012+k*.142,a:s*.124+.002,b:s*.13+.002,z:-.008}});g.loft(H,30,{open:1,skip:(a,r,q)=>{const s=Math.sin(a),y=(r.y+q.y)/2-hy;return s>.42&&y<.062},f:(a,r)=>{const w=1+.018*Math.sin(a*11+r.y*30);return[w,w]}});
    /* a fringe swept to one side, two locks, a bun with a band */
    for(let i=0;i<7;i++){const k=i/6,x=-.078+k*.15;g.at(x,hy+.088-Math.abs(k-.62)*.022,.098-Math.pow(Math.abs(x)/.09,2)*.022,x*3.2,.35,.95-k*.55,q=>q.ball(0,0,0,.027,.05,.015,10))}
    for(const s of[-1,1])g.at(s*.106,hy-.03,.056,s*.5,.08,s*.05,q=>q.ball(0,0,0,.014,.085,.024,10));
    g.loft([{y:hy+.1,a:.03,b:.03,z:-.07},{y:hy+.125,a:.06,b:.055,z:-.075},{y:hy+.165,a:.068,b:.064,z:-.08},{y:hy+.205,a:.05,b:.05,z:-.082},{y:hy+.225,a:.012,b:.012,z:-.083}],16,{f:(a,r)=>{const w=1+.07*Math.sin(a*4+r.y*70);return[w,w]}});g.ink(L.band,LN,.1,0,.1).at(0,hy+.108,-.073,0,-.15,0,q=>q.lathe(0,0,0,[[.045,0],[.058,.008],[.056,.022],[.044,.028]],16));g.ink(CO.brass,0,.95);for(const s of[-1,1])g.ball(s*.122,hy-.075,.03,.01,.013,.01,8)});
  for(const[s,N]of[[1,'L'],[-1,'R']]){
    mk('arm'+N,g=>top(g).loft([{y:.04,a:.01,b:.012},{y:.032,a:.03,b:.034},{y:.008,a:.047,b:.05},{y:-.04,a:.05,b:.052},{y:-.14,a:.046,b:.048},{y:-.27,a:.043,b:.044},{y:-.3,a:.03,b:.03}],14));
    mk('fore'+N,g=>{top(g).loft([{y:.035,a:.02,b:.02},{y:.02,a:.039,b:.04},{y:-.02,a:.044,b:.045},{y:-.13,a:.04,b:.041},{y:-.19,a:.037,b:.038},{y:-.2,a:.03,b:.031}],14);skin(g).loft([{y:-.18,a:.022,b:.024},{y:-.215,a:.021,b:.026},{y:-.235,a:.022,b:.036},{y:-.27,a:.02,b:.038},{y:-.3,a:.016,b:.03},{y:-.318,a:.008,b:.018}],12).at(0,-.232,.03,0,-.55,0,q=>q.ball(0,-.02,0,.011,.03,.012,8))});
    mk('thigh'+N,g=>low(g).loft([{y:.06,a:.03,b:.04},{y:.04,a:.066,b:.078},{y:0,a:.084,b:.095},{y:-.12,a:.082,b:.09},{y:-.3,a:.071,b:.074},{y:-.4,a:.066,b:.068},{y:-.44,a:.045,b:.045}],16));
    mk('shin'+N,g=>{low(g).loft([{y:.045,a:.035,b:.035},{y:.02,a:.06,b:.062},{y:-.04,a:.067,b:.069},{y:-.2,a:.066,b:.069},{y:-.325,a:.07,b:.073},{y:-.33,a:.064,b:.067}],16);skin(g).lathe(0,-.37,-.004,[[.034,0],[.036,.06]],10)});
    mk('foot'+N,g=>{g.ink(L.shoe,0,.3).loft([{y:-.065,a:.042,b:.115,z:.045,k:2.6},{y:-.045,a:.045,b:.12,z:.045,k:2.6},{y:-.02,a:.042,b:.1,z:.032,k:2.3},{y:.015,a:.038,b:.055,z:-.004},{y:.03,a:.036,b:.045,z:-.008}],18);g.ink(L.band,0,.3).box(0,-.068,.045,.094,.016,.24,.007,2)})}
  return B}
/* how the bones hang together: name, from which, where, which angles of the pose */
const BONE=[['hip',-1,0,0,0],['chest',0,0,.1,0],['neck',1,0,.43,.004],['head',2,0,.03,.006],['armL',1,.17,.335,0],['foreL',4,0,-.27,0],['armR',1,-.17,.335,0],['foreR',6,0,-.27,0],['thighL',0,.088,-.06,0],['shinL',8,0,-.4,0],['footL',9,0,-.38,0],['thighR',0,-.088,-.06,0],['shinR',11,0,-.4,0],['footR',12,0,-.38,0]];
const BI=Object.fromEntries(BONE.map((b,i)=>[b[0],i])),HIP=.907,NP=3+BONE.length*3;
/* a pose: {y,z,x: how the hip is moved; bone:[about x, about y, about z]} */
const put=(o,P)=>{o.fill(0);o[0]=P.x||0;o[1]=P.y||0;o[2]=P.z||0;for(const k in P)if(k in BI){const i=3+BI[k]*3,v=P[k];o[i]=v[0]||0;o[i+1]=v[1]||0;o[i+2]=v[2]||0}return o};
const s_=Math.sin,SIT={y:-.43,thighL:[-1.5,.06,.05],thighR:[-1.5,-.06,-.05],shinL:[1.5],shinR:[1.5]};
const POSE={
  stand:T=>({y:s_(T*1.9)*.002,chest:[.02+s_(T*1.9)*.014],head:[.0,s_(T*.43)*.25],armL:[.04,0,.11+s_(T*1.9)*.01],armR:[.04,0,-.11-s_(T*1.9)*.01],foreL:[-.16],foreR:[-.16],thighL:[0,.08,.03],thighR:[0,-.08,-.03]}),
  walk:(T,q)=>{const a=s_(q),b=s_(q+PI);return{y:-.012+Math.abs(Math.cos(q))*.022,hip:[.03,a*.07,0],chest:[.05,-a*.13],head:[-.03,a*.06],thighL:[-.05-a*.5],thighR:[-.05-b*.5],shinL:[.14+Math.max(0,s_(q-1.1+PI))*.85],shinR:[.14+Math.max(0,s_(q-1.1))*.85],footL:[.05-Math.max(0,-a)*.3],footR:[.05-Math.max(0,-b)*.3],armL:[a*.48,0,.09],armR:[b*.48,0,-.09],foreL:[-.34-Math.max(0,-a)*.35],foreR:[-.34-Math.max(0,-b)*.35]}},
  sit:T=>({...SIT,chest:[-.1+s_(T*1.7)*.012],head:[.08,s_(T*.5)*.2],armL:[-.32,0,.16],armR:[-.32,0,-.16],foreL:[-.75,-.3],foreR:[-.75,.3]}),
  eat:T=>{const k=smooth(.1,.45,s_(T*1.5)*.5+.5);return{...SIT,chest:[.1+k*.03],head:[.16-k*.1],armL:[-.72,0,.18],foreL:[-.95,-.45],armR:[-.62-k*.42,0,-.2],foreR:[-1.05-k*.95,.45]}},
  read:T=>({...SIT,chest:[-.04],head:[.34,s_(T*.8)*.08],armL:[-.72,0,.1],armR:[-.72,0,-.1],foreL:[-1.1,-.42],foreR:[-1.1,.42]}),
  type:T=>({...SIT,chest:[.05],head:[.05,s_(T*.7)*.06],armL:[-.74,0,.08],armR:[-.74,0,-.08],foreL:[-.82+s_(T*13)*.05,-.2],foreR:[-.82+s_(T*11+1)*.05,.2]}),
  play:T=>({...SIT,chest:[.12+s_(T*3)*.04,0,s_(T*2.1)*.06],head:[0,0,s_(T*2.1)*.1],armL:[-.74,0,.08],armR:[-.74,0,-.08],foreL:[-.82+s_(T*19)*.06,-.2],foreR:[-.82+s_(T*17)*.06,.2]}),
  cook:T=>({chest:[.1],head:[.34,s_(T*.6)*.08],armL:[-.42,0,.16],foreL:[-.95,-.2],armR:[-.62+s_(T*5)*.07,0,-.14+Math.cos(T*5)*.07],foreR:[-1+s_(T*5)*.06,.2],thighL:[0,.1,.05],thighR:[0,-.1,-.05]}),
  chop:T=>({chest:[.14],head:[.4],armL:[-.5,0,.1],foreL:[-.95,-.55],armR:[-.5+Math.max(0,s_(T*11))*.1,0,-.1],foreR:[-1+Math.max(0,s_(T*11))*-.18,.4],thighL:[0,.1,.05],thighR:[0,-.1,-.05]}),
  take:T=>({chest:[.16],head:[.14],armL:[-.5,0,.1],foreL:[-.5],armR:[-1.1+s_(T*2)*.14,0,-.05],foreR:[-.35]}),
  paint:T=>({chest:[0,-.1+s_(T*.5)*.06],head:[.04,s_(T*.8)*.12,s_(T*.37)*.09],armL:[-.3,0,.12],foreL:[-1.35,-.3],armR:[-1.12+s_(T*2.3)*.16,0,-.05+s_(T*1.3)*.16],foreR:[-.62+s_(T*3.1)*.12,.1],thighL:[0,.15,.05],thighR:[-.08,-.15,-.05],shinR:[.1]}),
  dance:T=>{const a=s_(T*5.2),b=s_(T*2.6);return{x:b*.05,y:-.035+Math.abs(a)*.04,hip:[0,b*.25,a*.07],chest:[.03,-b*.2,-a*.09],head:[0,b*.15,a*.14],armL:[-.5-a*.55,0,.7+b*.5],foreL:[-1.2+a*.3],armR:[-.5+a*.55,0,-.7+b*.5],foreR:[-1.2-a*.3],thighL:[-.16-Math.max(0,a)*.35,.1,.05],thighR:[-.16-Math.max(0,-a)*.35,-.1,-.05],shinL:[.3+Math.max(0,a)*.5],shinR:[.3+Math.max(0,-a)*.5],footL:[-.12],footR:[-.12]}},
  phone:T=>({y:0,chest:[0,s_(T*.6)*.1],head:[.05+s_(T*2.2)*.05,-.12,-.12],armR:[-.62,0,-.34],foreR:[-2.25,.35],armL:[-.15+s_(T*1.4)*.16,0,.16],foreL:[-.85+s_(T*2.1)*.3,-.2],thighL:[0,.1,.05],thighR:[-.1,-.1,-.05],shinR:[.14]}),
  wash:T=>({chest:[-.04,s_(T*.9)*.15],head:[-.14,0,s_(T*3)*.08],armL:[-2.25+s_(T*6)*.1,0,.45],foreL:[-1.55,-.5],armR:[-2.25-s_(T*6)*.1,0,-.45],foreR:[-1.55,.5]}),
  brushing:T=>({chest:[.1],head:[.12],armR:[-.85,0,-.36],foreR:[-1.95+s_(T*14)*.07,.55],armL:[-.42,0,.14],foreL:[-.6]}),
  water:T=>({chest:[.2],head:[.35],armR:[-.8+s_(T*1.5)*.06,s_(T*.9)*.2,-.06],foreR:[-.3],armL:[.05,0,.14],foreL:[-.25]}),
  tend:T=>({y:-.5,chest:[.42],head:[.1],thighL:[-1.75,.15,.1],shinL:[1.95],thighR:[-.3,-.1,-.05],shinR:[1.75],footL:[-.15],footR:[.7],armL:[-.7+s_(T*3)*.1,0,.1],foreL:[-.55],armR:[-.8-s_(T*3)*.1,0,-.1],foreR:[-.5]}),
  sleep:T=>({y:-.42,hip:[-PI/2],chest:[.03+s_(T*1.1)*.02],head:[.12,.25],armL:[0,0,.14],armR:[0,0,-.14],foreL:[-.5,-.5],foreR:[-.5,.5],thighL:[-.04],thighR:[-.1],shinL:[.05],shinR:[.15],footL:[.5],footR:[.5]}),
  gaze:T=>({...SIT,chest:[-.16],head:[-.3,s_(T*.3)*.3],armL:[-.1,0,.3],armR:[-.1,0,-.3],foreL:[-.5,-.3],foreR:[-.5,.3]})
};
class Body{constructor(L){this.parts=makePerson(L);this.cur=put(new Float32Array(NP),POSE.stand(0));this.to=new Float32Array(NP);this.M=BONE.map(()=>M4.id());this.R=M4.id();this.l=M4.id();this.q=0}
  /** pose k at time T; x y z and facing in the house; dt for how far to flow */
  set(k,T,x,y,z,ry,dt){const P=POSE[k]||POSE.stand;put(this.to,P(T,this.q));const c=this.cur,o=this.to,f=dt<0?1:1-Math.exp(-dt*(k==='walk'?14:9));for(let i=0;i<NP;i++)c[i]+=(o[i]-c[i])*f;const s=Math.sin(ry),n=Math.cos(ry);M4.trs(x+c[0]*n+c[2]*s,y+HIP+c[1],z-c[0]*s+c[2]*n,ry,0,0,1,this.R);for(let i=0;i<BONE.length;i++){const b=BONE[i],j=3+i*3;M4.trs(b[2],b[3],b[4],c[j+1],c[j],c[j+2],1,this.l);M4.mul(b[1]<0?this.R:this.M[b[1]],this.l,this.M[i])}}
  hand(side,o,x=0,y=-.28,z=.03){return M4.mul(this.M[BI['fore'+side]],M4.trs(x,y,z),o)}
}
/* which part hangs on which bone */
const PART={pelvis:'hip',chest:'chest',neck:'neck',head:'head',hair:'head',armL:'armL',foreL:'foreL',armR:'armR',foreR:'foreR',thighL:'thighL',shinL:'shinL',footL:'footL',thighR:'thighR',shinR:'shinR',footR:'footR'};
