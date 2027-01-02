'use strict';
/* Every thing in the kitchen, made in code: glazed clay, enamel, copper and wood. A square of the floor is 2 wide, a counter 1.7 high. Needs _g3.js and _fig.js. */
const U=2,TOP=1.7,WX=x=>(x-6)*U,WZ=z=>(z-3.5)*U;
const COB=0x1f4fa3,COB2=0x3f74c4,TUR=0x1f9c98,TOM=0xd6402a,CREAM=0xfaf2df,MUST=0xf0ae2c,NAVY=0x16264c,BRASS=0xd9a441,COPPER=0xd07a45,STEEL=0xc4ccd2,OAKC=0xc98f54,PINE=0xe2b57c;
/** A flat petal on the floor or a lid, pointing along [a]. */
Fig.prototype.petal=function(c,x,y,z,a,l,w,k=PLAIN){const s=Math.sin(a),q=Math.cos(a),P=(u,v)=>[x+s*u+q*v,y,z+q*u-s*v],p=[[0,0],[l*.3,w*.8],[l*.6,w],[l*.85,w*.55],[l,0],[l*.85,-w*.55],[l*.6,-w],[l*.3,-w*.8]];this.ink(c,k);for(let i=1;i<7;i++)this.tri(P(...p[0]),P(...p[i+1]),P(...p[i]));return this};
Fig.prototype.disc=function(c,x,y,z,r,n=14,k=PLAIN,sq=1){this.ink(c,k);for(let i=0;i<n;i++){const a=i/n*TAU,b=(i+1)/n*TAU;this.tri([x,y,z],[x+Math.sin(a)*r,y,z+Math.cos(a)*r*sq],[x+Math.sin(b)*r,y,z+Math.cos(b)*r*sq])}return this};
Fig.prototype.ring=function(c,x,y,z,r,q,n=22,k=PLAIN){this.ink(c,k);for(let i=0;i<n;i++){const a=i/n*TAU,b=(i+1)/n*TAU,p=(t,h)=>[x+Math.sin(t)*h,y,z+Math.cos(t)*h];this.quad(p(a,q),p(a,r),p(b,r),p(b,q))}return this};
Fig.prototype.torus=function(c,x,y,z,r,t,o={}){const n=o.n||22,m=o.m||8,up=o.up;const P=(i,j)=>{const a=i/n*TAU,b=j/m*TAU,q=r+Math.cos(b)*t,h=Math.sin(b)*t;return up?[x+Math.cos(a)*q,y+Math.sin(a)*q,z+h]:[x+Math.sin(a)*q,y+h,z+Math.cos(a)*q]},N=(i,j)=>{const a=i/n*TAU,b=j/m*TAU,q=Math.cos(b),h=Math.sin(b);return up?[Math.cos(a)*q,Math.sin(a)*q,h]:[Math.sin(a)*q,h,Math.cos(a)*q]};for(let i=0;i<n;i++)for(let j=0;j<m;j++){this.ink(typeof c==='function'?c(i/n):c,o.k||PLAIN);this.quad(P(i,j),P(i+1,j),P(i+1,j+1),P(i,j+1),[N(i,j),N(i+1,j),N(i+1,j+1),N(i,j+1)])}return this};
const MX={};
const blendC=(a,b,k)=>[16,8,0].reduce((o,s)=>o|Math.round((a>>s&255)*(1-k)+(b>>s&255)*k)<<s,0);
function buildMeshes(){
  // ---- food, each standing on its foot at 0
  const F=f=>{const m=new Fig();f(m);return m.done()};
  MX['tomato.raw']=F(m=>{m.B(0xe23a22,0,.36,0,.43,.37,.43,GLOSS,16,10);for(let i=0;i<5;i++){const a=i/5*TAU;m.ink(0x4c9a35).push().move(0,.7,0).ry(a).rx(1.25).move(0,.13,0).ball(.055,.16,.03,6,5).pop()}m.P(0x3d7f2c,0,.79,0,.035,.03,.14)});
  MX['tomato.cut']=F(m=>{[[-.3,.02,.1,.1],[.02,.1,-.08,-.25],[.32,.04,.14,.3]].forEach(([x,y,z,r])=>{m.push().move(x,y+.07,z).rz(r);m.P(0xd93a22,0,0,0,.33,.33,.12,GLOSS,16);m.disc(0xff8a66,0,.064,0,.27,16);for(let i=0;i<4;i++){const a=i/4*TAU+.4;m.petal(0xd8331f,0,.068,0,a,.23,.075,GLOSS);m.disc(0xffe2a0,Math.sin(a)*.15,.073,Math.cos(a)*.15,.03,6)}m.pop()})});
  MX['cuke.raw']=F(m=>{m.V(0x3d8f3c,[[-.52,.2,.16],[-.2,.21,-.03],[.2,.21,-.05],[.54,.2,.1]],[.17,.19],GLOSS,9);m.B(0x2f7a33,-.56,.2,.18,.17,.17,.17,GLOSS,9,5);m.B(0x56a548,.57,.2,.12,.19,.19,.19,GLOSS,9,5);for(let i=0;i<9;i++)m.B(0x6cb554,-.45+i*.115,.37+Math.sin(i)*.02,.1-Math.sin(i*.45)*.14,.03,.025,.03,PLAIN,5,3)});
  MX['cuke.cut']=F(m=>{for(let i=0;i<5;i++){m.push().move(-.42+i*.21,.14,(i%2)*.12-.05).rz(-.95);m.P(0x2f8036,0,0,0,.25,.25,.09,GLOSS,14);for(const s of[-1,1]){m.disc(0xc9ec9a,0,s*.05,0,.215,14);for(let j=0;j<5;j++)m.disc(0xf0fbd6,Math.sin(j*1.257)*.1,s*.054,Math.cos(j*1.257)*.1,.03,5)}m.pop()}});
  MX['onion.raw']=F(m=>{m.L((u,h)=>(u*16|0)%2?0xb95a86:0xa44674,[[.05,0],[.26,.04],[.42,.2],[.43,.38],[.3,.58],[.12,.7],[.05,.86],[.02,.95]],{k:GLOSS,n:16});for(let i=0;i<5;i++)m.V(0xd9c29a,[[0,.03,0],[Math.sin(i*1.3)*.1,-.0,Math.cos(i*1.3)*.1]],.015,PLAIN,4)});
  MX['onion.cut']=F(m=>{[[-.24,.05,.05,.3],[.2,.05,.16,.27],[.06,.13,-.14,.32]].forEach(([x,y,z,r],i)=>{m.torus(0xb0527f,x,y,z,r,.05,{k:GLOSS,m:6,n:18});m.torus(0xf6e4ee,x,y,z,r*.68,.045,{m:6,n:16});m.torus(0xf6e4ee,x,y,z,r*.34,.04,{m:6,n:12})})});
  const fish=(m,a,b,c)=>{m.B(a,0,.2,0,.56,.2,.26,GLOSS,16,10);m.B(b,0,.15,0,.53,.17,.27,GLOSS,14,8);m.petal(a,-.45,.22,0,-PI/2-.55,.42,.13,GLOSS).petal(a,-.45,.22,0,-PI/2+.55,.42,.13,GLOSS);m.petal(c,-.05,.41,0,-PI/2,.3,.1);for(const s of[-1,1]){m.B(0xffffff,.36,.27,s*.16,.07,.07,.05,GLOSS,8,6);m.B(0x14141c,.38,.28,s*.195,.04,.04,.03,GLOSS,6,5)}for(let i=0;i<4;i++)m.torus(c,.16-i*.15,.2,0,.19-i*.018,.014,{up:1,m:4,n:12})};
  MX['fish.raw']=F(m=>{m.size(1.15);fish(m,0x4f86b8,0xdbe7ee,0x2f5f92)});
  const fil=(m,a,b,k)=>{for(const s of[-1,1]){m.push().move(s*.06,.09+(s>0?.05:0),s*.2).ry(s*.12);m.B(a,0,0,0,.52,.11,.18,k,14,7);for(let i=0;i<5;i++)m.X(b,-.32+i*.16,.095,0,.03,.02,.26-Math.abs(i-2)*.05,PLAIN,1,.5);m.pop()}};
  MX['fish.cut']=F(m=>fil(m,0xf6b7a0,0xffdccb,GLOSS));MX['fish.fried']=F(m=>fil(m,0xdf9238,0xa85c1c,GLOSS));
  MX['bread.raw']=F(m=>{m.B(0xd6944a,0,.26,0,.6,.28,.33,PLAIN,18,10);m.B(0xefcf95,0,.12,0,.56,.13,.31);for(let i=0;i<3;i++)m.push().ink(0xf6dfb0).move(-.28+i*.28,.49-Math.abs(i-1)*.045,0).ry(.5).ball(.045,.045,.2,8,6).pop()});
  MX.board=F(m=>{m.X(0xe9c48d,0,.06,0,1.45,.12,1.2,OAK,.97);m.X(0xb5793f,0,.03,0,1.5,.06,1.25,OAK);m.P(0x8a5a2c,.58,.125,-.42,.07,.07,.01)});
  MX.knife=F(m=>{m.X(0xdfe6ea,.28,.13,0,.72,.24,.035,METAL,.96);m.X(0x23304e,-.3,.17,0,.44,.13,.1,GLOSS,.9);for(const x of[-.4,-.2])m.B(BRASS,x,.17,.05,.025,.025,.02,METAL,6,5)});
  MX.plate=F(m=>{m.L((u,h,j)=>j===2||j===3||j===4&&(u*24|0)%2?COB2:0xfdfaf2,[[.01,0],[.42,.01],[.7,.11],[.7,.15],[.64,.135],[.52,.1],[.44,.07],[.4,.05],[.34,.03],[.01,.035]],{k:GLOSS,n:24});for(let i=0;i<6;i++)m.petal(0x8fb2e0,0,.04,0,i/6*TAU,.24,.06,GLOSS)});
  MX.dirty=F(m=>{m.L(0xe6ddc6,[[.01,0],[.42,.01],[.7,.11],[.7,.15],[.64,.135],[.44,.07],[.34,.03],[.01,.035]],{k:GLOSS,n:20});m.disc(0xa6652f,.08,.05,.05,.26,9);m.disc(0x7d8f3a,-.17,.055,-.1,.12,7);m.disc(0xc24a2c,.2,.06,-.16,.1,7)});
  MX.bowl=F(m=>{m.L((u,h)=>h>.3?COB:0xfdfaf2,[[.24,0],[.42,.1],[.52,.26],[.55,.38],[.51,.38],[.47,.28]],{k:GLOSS,n:22});m.disc(0xe8642a,0,.31,0,.49,22,GLOSS);m.ring(0xf0904c,.05,.314,.02,.3,.22,18,GLOSS);for(let i=0;i<5;i++)m.petal(0x4fa03a,Math.sin(i*2.4)*.2,.325,Math.cos(i*2.1)*.2,i*1.9,.14,.045);m.B(0xfff3dc,0,.315,0,.12,.02,.1)});
  MX.pot=F(m=>{m.L(COPPER,[[.5,0],[.62,.06],[.66,.3],[.66,.62],[.72,.66],[.72,.71],[.61,.71],[.6,.4],[.55,.1],[.01,.08]],{k:METAL,n:24});for(const s of[-1,1]){m.V(BRASS,[[s*.66,.5,-.16],[s*.86,.54,-.14],[s*.86,.54,.14],[s*.66,.5,.16]],.05,METAL,7)}});
  MX.pan=F(m=>{m.L(0x2c2f38,[[.44,0],[.52,.03],[.63,.24],[.6,.25],[.5,.07],[.01,.06]],{k:GLOSS,n:24});m.V(0x2c2f38,[[.1,.14,.58],[.14,.2,.8]],.05,GLOSS,6);m.V(0xb0642e,[[.14,.2,.78],[.2,.26,1.2]],[.07,.085],OAK,8)});
  MX.liq=F(m=>m.disc(0xffffff,0,0,0,.59,22,GLOSS));MX.bub=F(m=>m.B(0xffffff,0,0,0,1,.5,1,GLOSS,8,5));
  MX.ext=F(m=>{m.L(TOM,[[.26,0],[.3,.06],[.3,.72],[.24,.84],[.09,.92],[.07,1]],{k:GLOSS,n:16});m.P(CREAM,0,.42,0,.306,.306,.26,GLOSS,16);m.petal(MUST,0,.3,.31,0,.01,.01);m.X(0x23262e,.06,1.04,0,.34,.06,.1,METAL);m.X(0x23262e,.1,1.13,0,.36,.05,.08,METAL,1,0,.25);m.V(0x23262e,[[-.08,1.02,0],[-.34,.94,.05],[-.42,.6,.1]],.045,PLAIN,7);m.P(0x23262e,-.43,.5,.1,.09,.05,.2)});
  // ---- the rest of the pantry, each from its shape and its two colours
  for(const k in FOODS){if(MX[k+'.raw'])continue;const{c,c2,sh}=FOODS[k];
    MX[k+'.raw']=F(m=>{if(sh==='ball'){m.B(c,0,.34,0,.4,k==='egg'?.46:.36,.4,GLOSS,16,10);if(k!=='egg'&&k!=='coconut')m.P(0x3d7f2c,0,.74,0,.035,.03,.12)}
      else if(sh==='long'){m.V(c,[[-.52,.18,.14],[-.18,.24,-.06],[.2,.24,-.08],[.54,.18,.1]],[.15,k==='chili'?.05:.17],GLOSS,9);m.B(0x4c9a35,-.56,.18,.15,.09,.09,.09,PLAIN,7,5)}
      else if(sh==='block'){m.X(c,0,.2,0,.8,.38,.56,GLOSS,.9);m.X(c2,0,.4,0,.6,.04,.4,PLAIN)}
      else if(sh==='leaf'){for(let i=0;i<9;i++){const a=i/9*TAU;m.push().move(0,.2,0).ry(a).rx(.6+(i%3)*.25);m.ink(i%2?c2:c,PLAIN).ball(.18,.38,.06,8,6);m.pop()}m.B(c,0,.34,0,.24,.3,.24,PLAIN,10,8)}
      else if(sh==='cap'){m.P(k==='strawberry'?c:c2,0,.2,0,.14,.18,.34,PLAIN,10);m.B(c,0,.46,0,.4,.24,.4,GLOSS,14,8);if(k==='strawberry')m.B(0x3d7f2c,0,.7,0,.2,.05,.2)}
      else if(sh==='drop'){m.P(0x9a6a3a,0,.24,0,.3,.34,.46,OAK,14);m.torus(0x5a6470,0,.42,0,.31,.035,{k:METAL,up:1});m.disc(c,0,.45,0,.3,14,GLOSS);m.V(0x5a6470,[[-.3,.46,0],[0,.82,0],[.3,.46,0]],.03,METAL,6)}
      else if(sh==='curl'){for(let i=0;i<7;i++){const a=i*.62-1.9;m.B(i%2?c:c2,Math.cos(a)*.3,.16,Math.sin(a)*.3,.17-i*.012,.15-i*.01,.17-i*.012,GLOSS,9,6)}}
      else{m.B(0xd8c49a,0,.22,0,.44,.24,.44,PLAIN,14,8);m.B(c,0,.42,0,.34,.12,.34,PLAIN,12,6);for(let i=0;i<10;i++)m.B(c2,Math.sin(i*2.4)*.24,.52,Math.cos(i*2.4)*.24,.05,.035,.08,PLAIN,6,4)}});
    MX[k+'.cut']=F(m=>{for(let i=0;i<6;i++){const a=i*2.4,d=i?.32:0;if(sh==='drop'){if(!i){m.disc(c,0,.08,0,.34,16,GLOSS);m.disc(c2,.08,.085,.06,.12,10,GLOSS)}}else if(sh==='block'||sh==='curl'||sh==='pile')m.X(i%2?c:c2,Math.sin(a)*d,.1+(i%3)*.02,Math.cos(a)*d,.22,.18,.22,GLOSS,.9,a);else if(sh==='leaf')m.petal(i%2?c:c2,Math.sin(a)*d*.5,.06+i*.015,Math.cos(a)*d*.5,a,.36,.13,PLAIN);else{m.P(c,Math.sin(a)*d,.08+i*.008,Math.cos(a)*d,.18,.18,.09,GLOSS,12);m.disc(c2,Math.sin(a)*d,.13+i*.008,Math.cos(a)*d,.14,12)}}});
    MX[k+'.fried']=k==='egg'?F(m=>{m.B(0xfdfaf0,0,.07,0,.52,.07,.46,GLOSS,16,6);m.B(0xffb818,.06,.14,0,.2,.12,.2,GLOSS,12,8)}):F(m=>{for(let i=0;i<5;i++){const a=i*2.4,d=i?.28:0;m.X(blendC(c2,0xa85c1c,.55),Math.sin(a)*d,.1+(i%2)*.03,Math.cos(a)*d,.3,.16,.2,GLOSS,.9,a);m.X(0x7a3c12,Math.sin(a)*d,.19+(i%2)*.03,Math.cos(a)*d,.2,.012,.04,PLAIN,1,a)}})}
  MX.glass=F(m=>{m.L(0xcfeef4,[[.22,0],[.24,.04],[.3,.62],[.27,.62],[.22,.1],[.01,.08]],{k:GLOSS,n:18});m.V(0xd6402a,[[.05,.4,0],[.2,.86,.06]],.03,PLAIN,6)});
  MX.mix=F(m=>{m.L(0x3d4653,[[.46,0],[.5,.08],[.42,.24],[.34,.28]],{k:METAL,n:20});m.L(0xd8f0f4,[[.34,.28],[.46,.9],[.5,.94],[.43,.94],[.31,.34]],{k:GLOSS,n:20});m.torus(0x3d4653,.56,.62,0,.18,.04,{k:GLOSS,up:1});m.B(0xf0ae2c,0,.12,.46,.08,.08,.05,GLOW,8,6)});
  MX.plant=F(m=>{m.P(0x9a6a3a,-.5,.5,-.5,.09,.13,1.1,WOOD,8);for(let i=0;i<7;i++){const a=i/7*TAU;m.petal(i%2?0x3c9a44:0x2f8038,-.5,1.06+(i%2)*.04,-.5,a,.75,.16,PLAIN)}});
  MX.cat=F(m=>{m.B(0xe8923a,0,.34,-.06,.26,.24,.4,PLAIN,12,8);m.B(0xf2a44c,0,.64,.3,.23,.21,.2,PLAIN,12,8);for(const s of[-1,1]){m.P(0xe8923a,s*.13,.86,.28,.01,.08,.18,PLAIN,6);m.B(0x14141c,s*.09,.68,.48,.035,.05,.02,GLOSS,6,5);for(const z of[-.28,.16])m.B(0xfff3dc,s*.15,.09,z,.08,.1,.09,PLAIN,7,5)}m.B(0xf08a72,0,.6,.5,.03,.025,.02);m.V(0xe8923a,[[0,.4,-.42],[0,.62,-.66],[0,.9,-.6]],.06,PLAIN,7)});
  MX.tray=F(m=>{m.X(0x8a949e,0,.04,0,1.12,.07,1.12,METAL,.94);for(const s of[-1,1]){m.X(0xaab4be,s*.54,.1,0,.08,.08,1.12,METAL);m.X(0xaab4be,0,.1,s*.54,1.12,.08,.08,METAL)}});
  MX.pizza=F(m=>{m.P(0xd89a4a,0,.05,0,.5,.52,.1,MATTE,18);m.torus(0xc8843a,0,.1,0,.45,.07,{up:1})});
  MX.sweet=F(m=>{m.B(0xffffff,0,.12,0,.17,.13,.15,GLOSS,10,7);for(const s of[-1,1])for(const t of[-1,1])m.X(0xffffff,s*.23,.12,t*.05,.14,.06,.06,GLOSS,.5,s*t*.5)});
  // ---- fire
  MX.flame=(()=>{const m=new Fig();m.L((u,h)=>h<.35?0xfff0a0:h<.75?0xffb02e:0xff5a1e,[[.05,0],[.26,.14],[.3,.34],[.2,.68],[.08,.98],[.01,1.25]],{k:GLOW,n:9});return m.done({shade:false})})();
  MX.puff=(()=>{const m=new Mesh();m.ink(0xffffff).ball(1,1,1,10,7);return m.done({shade:false})})();
  // ---- the two cooks: a salt and a pepper shaker. Front is +z.
  const body=(glaze,band,leaf,dot)=>F(m=>{m.L((u,h)=>h>.5&&h<.58||h>1.0&&h<1.06?band:h<.1?band:glaze,[[.3,.12],[.5,.14],[.6,.3],[.63,.5],[.62,.58],[.57,.86],[.5,1.0],[.48,1.06],[.43,1.3],[.4,1.42]],{k:GLOSS,n:28});for(let i=0;i<9;i++){const a=i/9*TAU+.35;if(Math.cos(a)>.72)continue;m.push().ry(a).move(0,.78,.585).rx(-.17);m.ink(leaf,GLOSS).ball(.07,.15,.025,8,6);m.ink(dot,GLOSS).move(0,.02,.015).ball(.032,.07,.022,6,5);m.pop();m.push().ry(a+.35).move(0,.32,.6);m.ink(dot,GLOSS).ball(.045,.045,.03,7,5).pop()}});
  MX.salt=body(0xfbf8f0,COB,COB2,TOM);MX.pepper=body(0x45343c,BRASS,0xc8553a,MUST);
  const cap=(c,hi,pat)=>F(m=>{m.L((u,h)=>h<.1?hi:c,[[.42,0],[.47,.02],[.47,.1],[.43,.12],[.42,.26],[.33,.42],[.17,.52],[.01,.55]],{k:GLOSS,n:24});for(const[x,z]of pat){const y=.55-(x*x+z*z)*1.35;m.B(0x1c1c22,x,y,z,.042,.02,.042,PLAIN,7,4)}});
  MX.capS=cap(0xc9d2da,COB2,[[0,0],[.16,0],[-.16,0],[0,.16],[0,-.16],[.13,.13],[-.13,-.13]]);MX.capP=cap(BRASS,0x8a3b22,[[0,0],[.15,.09],[-.15,.09],[0,-.17]]);
  // ---- the other six of the crew, each with a glaze and a hat of their own
  for(const[i,a,b,c,d]of[[2,0xf6e4ee,0xe86a9a,0x7ec8e0,0xffd24a],[3,0xc42a1c,0xf0ae2c,0x3f7d2c,0xfff3dc],[4,0x9fd8b8,0x2f7a5a,0x4f9a38,0xffffff],[5,0xe8a828,0x7a4a12,0x2a2024,0xfff3dc],[6,0xf6e24a,0x3a8a3a,0xf08a2a,0xffffff],[7,0x7a4630,0xe8c878,0xb8603a,0xfff3dc]])MX['body'+i]=body(a,b,c,d);
  MX.body0=MX.salt;MX.body1=MX.pepper;MX.hat0=null;
  const hat=[null,null,m=>{m.P(0xffffff,0,.16,0,.3,.28,.34,PLAIN,14);for(let i=0;i<6;i++){const a=i/6*TAU;m.B(0xffffff,Math.sin(a)*.2,.44,Math.cos(a)*.2,.2,.18,.2,PLAIN,10,7)}m.B(0xffffff,0,.54,0,.22,.18,.22,PLAIN,10,7)},
    m=>{m.B(0xd82a1c,0,.14,0,.34,.24,.34,GLOSS,14,9);m.V(0xd82a1c,[[0,.28,0],[.14,.52,0],[.34,.6,0]],[.18,.03],GLOSS,9);m.V(0x3f7d2c,[[0,.3,0],[-.08,.52,0],[-.2,.56,0]],.05,PLAIN,6)},
    m=>{m.B(0x2f7a5a,0,.08,0,.38,.12,.38,PLAIN,14,7);for(let i=0;i<7;i++)m.petal(i%2?0x4fae48:0x78c85a,0,.18+(i%2)*.04,0,i/7*TAU,.52,.17,PLAIN)},
    m=>{m.P(0xffc22a,0,.1,0,.36,.34,.2,GLOSS,6);for(let i=0;i<6;i++){const a=i/6*TAU;m.B(i%2?0xffc22a:0xfff0a0,Math.sin(a)*.32,.28,Math.cos(a)*.32,.08,.11,.08,GLOSS,8,6)}},
    m=>{m.P(0xf6d02f,0,.08,0,.42,.44,.08,GLOSS,18);m.disc(0xfff6b0,0,.125,0,.36,18);for(let i=0;i<6;i++){const a=i/6*TAU;m.X(0xf6d02f,Math.sin(a)*.18,.13,Math.cos(a)*.18,.03,.02,.34,PLAIN,1,a)}},
    m=>{m.B(0x5a3422,0,.14,0,.42,.22,.42,MATTE,14,9);m.B(0x5a3422,0,.38,0,.08,.08,.08,MATTE,7,5);m.torus(0xe8c878,0,.1,0,.4,.04,{up:1})}];
  for(let i=2;i<8;i++)MX['hat'+i]=F(hat[i]);MX.hat0=MX.capS;MX.hat1=MX.capP;
  // ---- the courier's scooter, that waits by the hatch while a phone order is cooking
  MX.courier=F(m=>{for(const z of[-.6,.6]){m.P(0x24262e,0,.26,z,.26,.26,.16,GLOSS,14,0,PI/2);m.P(0xc9d2da,0,.26,z,.1,.1,.18,METAL,10,0,PI/2)}m.X(0x2a8a7a,0,.42,0,.34,.2,1,GLOSS,.9);m.X(0x2a8a7a,0,.7,.52,.3,.62,.18,GLOSS,.8);m.P(0x3a3e49,0,1.1,.55,.04,.04,.5,METAL,8,0,PI/2);m.X(0x24262e,0,.64,-.2,.3,.12,.5,MATTE);m.X(0xf0ae2c,0,.98,-.66,.62,.54,.5,GLOSS,.94);m.B(0xfbf8f0,0,1.22,.02,.24,.24,.24,GLOSS,12,8);m.B(0x2a6db4,0,1.34,.02,.26,.16,.26,GLOSS,12,7);m.B(0x2a6db4,0,.94,.02,.22,.26,.18,PLAIN,10,7)});
  MX.gift=F(m=>{m.X(0xffd24a,0,0,0,.52,.52,.52,GLOW,.92);m.X(0xd82a6a,0,0,0,.54,.14,.54,GLOSS);m.X(0xd82a6a,0,0,0,.14,.54,.54,GLOSS);for(const s of[-1,1])m.petal(0xd82a6a,0,.3,0,s*PI/2,.34,.13,PLAIN)});
  MX.face=F(m=>{for(const s of[-1,1]){m.B(0xffffff,s*.19,1.2,.4,.125,.155,.07,GLOSS,12,8);m.B(0x1a1420,s*.175,1.19,.455,.062,.09,.035,GLOSS,9,7);m.B(0xffffff,s*.175+.025,1.225,.487,.02,.024,.012,GLOW,5,4);m.B(0xf08a72,s*.33,1.05,.4,.085,.05,.03,PLAIN,8,5)}});
  MX.lids=F(m=>{for(const s of[-1,1])m.B(0xffffff,s*.19,1.2,.41,.135,.165,.078,PLAIN,12,8)});
  MX.mous=F(m=>{for(const s of[-1,1])m.push().ink(0xf3ead6).move(s*.13,1.02,.49).rz(s*.35).ball(.15,.06,.06,10,6).pop()});
  MX.smile=F(m=>{m.ink(0x7c2a20);for(let i=0;i<6;i++){const a=-.9+i*.3,b=a+.3;m.limb([Math.sin(a)*.13,1.13-Math.cos(a)*.11,.478+Math.cos(a)*.012],[Math.sin(b)*.13,1.13-Math.cos(b)*.11,.478+Math.cos(b)*.012],.021,.021,5)}});
  MX.scarf=F(m=>{m.torus(0xffffff,0,.99,0,.49,.085,{n:20,m:7});m.push().ink(0xffffff).move(.1,.82,.57).rx(-.2).box(.3,.28,.05,1.2,1).pop()});
  MX.apron=F(m=>{m.L(0xfffaf0,[[.645,.24],[.655,.5],[.6,.84],[.545,.95]],{n:10,a0:-.85,a1:.85});m.L(TOM,[[.655,.2],[.66,.27]],{n:10,a0:-.88,a1:.88});m.push().ink(0xe9dfc8).move(0,.46,.66).box(.4,.2,.03).pop()});
  MX.foot=F(m=>m.B(0x2a2230,0,.09,.06,.17,.11,.25,GLOSS,10,6));MX.hand=F(m=>m.B(0xffffff,0,0,0,.14,.13,.14,GLOSS,10,7));
  MX.arm=F(m=>{m.ink(0xffffff,GLOSS).push().move(0,.5,0).post(.075,.065,1,8,false).pop()});
  MX.mark=(()=>{const m=new Fig();for(let i=0;i<8;i++){const a=i/8*TAU;for(let j=0;j<4;j++){const p=a+j*.13,q=p+.13,P=(t,r)=>[Math.sin(t)*r,0,Math.cos(t)*r];m.ink(0xffffff,GLOW).quad(P(p,.78),P(p,.92),P(q,.92),P(q,.78))}}m.ink(0xffffff,GLOW).tri([-.2,0,1],[.2,0,1],[0,0,1.28]);return m.done({shade:false})})();
  MX.point=(()=>{const m=new Fig();m.ink(0xffc928,GLOW).push().rx(PI).post(.34,.01,.5,4).pop();m.ink(0xffffff,GLOW).push().move(0,.42,0).box(.2,.36,.2).pop();return m.done({shade:false})})();
  // ---- the trolley on its rails: four squares of end-grain on a red cart
  const car=(frame,woods)=>F(m=>{const L=TLEN*U;m.X(frame,0,TOP-.1,0,1.96,.2,L-.04,PLAIN);for(let i=0;i<4;i++)for(let j=0;j<16;j++)m.X(woods[(i*3+j*7+(i*j%3))%4],-.735+i*.49,TOP+.005,-L/2+.25+j*.5,.475,.02,.485,PLAIN);m.X(0xb2331f,0,.92,0,1.7,1.2,L-.3,GLOSS);m.X(0x8c2415,0,.34,0,1.5,.2,L-.5,PLAIN);for(const s of[-1,1]){for(let i=0;i<4;i++){const z=-L/2+1+i*2;m.X(0xd6492f,s*.86,1,z,.04,.95,1.5,GLOSS);m.X(CREAM,s*.885,1,z,.03,.6,1.1,GLOSS);m.X(0xd6492f,s*.9,1,z,.03,.46,.94,GLOSS);m.P(BRASS,s*.95,1.2,z,.03,.03,.5,METAL,8,PI/2)}m.P(BRASS,s*1.02,TOP-.12,0,.05,.05,L-.3,METAL,8,PI/2);for(const z of[-3.2,-1.1,1.1,3.2]){m.P(0x2a2c34,s*.62,.2,z,.2,.2,.14,METAL,16,0,PI/2);m.P(BRASS,s*.7,.2,z,.07,.07,.04,METAL,10,0,PI/2)}}for(const s of[-1,1])m.X(MUST,0,.55,s*(L/2-.13),1.5,.26,.06,PLAIN)});
  for(const k in STYLE){const[f,...w]=STYLE[k][1];MX['car.'+k]=car(f,w)}MX.car=MX['car.ferry'];
  MX.gull=F(m=>{m.B(0xfdfdfb,0,0,0,.26,.24,.5,PLAIN,12,8);m.B(0xffffff,0,.2,.42,.19,.19,.2,PLAIN,10,8);m.P(0xf2a324,0,.17,.68,.06,.015,.24,PLAIN,7,PI/2);for(const s of[-1,1])m.B(0x16161c,s*.13,.25,.53,.03,.04,.03,GLOSS,6,5);m.petal(0xc9d2da,0,.02,-.4,PI,.4,.16);m.ink(TOM,GLOSS);m.X(TOM,-.08,.06,.56,.13,.11,.05,GLOSS);m.X(TOM,.08,.06,.56,.13,.11,.05,GLOSS);m.B(0x8f2414,0,.06,.58,.035,.04,.03)});
  MX.wing=F(m=>{m.ink(0xe8edf1);const P=[[0,0,.22],[.55,.07,.2],[1.15,0,-.12],[.55,.04,-.22],[0,0,-.24]];m.quad(P[0],P[1],P[3],P[4]).tri(P[1],P[2],P[3]);m.ink(0x3c424c);m.tri([.9,.035,.03],[1.25,0,-.16],[.85,.02,-.18])});
  MX.foam=(()=>{const m=new Fig();for(let i=0;i<7;i++)m.disc(0xffffff,Math.sin(i*2.3)*.7*(i/7+.3),.0+i*.002,Math.cos(i*1.7)*.35,.22+.2*((i*37%10)/10),9,PLAIN,.6);return m.done({shade:false})})();
  MX.buoy=F(m=>{m.L((u,h)=>h>.5&&h<.9?CREAM:TOM,[[.5,0],[.62,.3],[.56,.5],[.36,.9],[.14,1.7],[.1,1.8]],{k:GLOSS,n:14});m.B(MUST,0,1.95,0,.16,.16,.16,GLOW,8,6)});
  MX.boat=F(m=>{const hull=(c,w,y0,y1,l)=>{m.ink(c,GLOSS);const P=[[-l,0],[-l*.9,w],[l*.3,w],[l,0],[l*.3,-w],[-l*.9,-w]];for(let i=0;i<6;i++){const a=P[i],b=P[(i+1)%6];m.quad([a[0]*.9,y0,a[1]*.7],[b[0]*.9,y0,b[1]*.7],[b[0],y1,b[1]],[a[0],y1,a[1]])}for(let i=1;i<5;i++)m.tri([P[0][0],y1,P[0][1]],[P[i][0],y1,P[i][1]],[P[i+1][0],y1,P[i+1][1]])};hull(0x2a6db4,1,0,.9,2.6);m.X(CREAM,-.9,1.4,0,1.3,1,1.1,GLOSS);m.X(TOM,-.9,1.98,0,1.5,.16,1.3,GLOSS);m.P(0x6b4a2c,.7,1.9,0,.06,.05,2);for(let i=0;i<4;i++)m.B(MUST,1.1-i*.1,1.05,.3-i*.2,.2,.14,.2)});
}

/** The floor, the counters that stay where they are, and the ferry round them. Returns the two meshes that never move. */
/* The counters of each place: [sides, the dark panel, the door, the foot, the edge of the top, the top] and the middle table [frame, four woods] */
const STYLE={ferry:[[0x2b7f93,0x1f6678,0x3a97a8,NAVY,0x9a5a2a,0xd89e5c],[0xa8652f,0xc98a4c,0xbd7c40,0xd39a5c,0xb87438]],
  train:[[0x6a2028,0x4a141c,0x8a3038,0x1c1014,0x3a2014,0x7a4a2c],[0xc8a050,0x6a4028,0x5a3420,0x7a4c30,0x543020]],
  snow:[[0x8a5a34,0x6a4226,0xa87446,0x3a281a,0xb8c8d4,0xeaf4fa],[0x4a6a8a,0xdfeef6,0xcfe4f0,0xeef8fc,0xc4dcea]],
  tropic:[[0xc8a24a,0x9a7a2e,0xe0c06a,0x6a5020,0x2f8a5a,0xf0d890],[0x8a6a2a,0xd8b458,0xc8a246,0xe6c46c,0xbc943c]],
  volcano:[[0x3a3236,0x262024,0x52464a,0x140e10,0x6a2a1a,0x8a7a74],[0x5a2a1a,0x6a5c5a,0x584a48,0x7a6a66,0x4e4240]],
  farm:[[0xb8402e,0x8a2a1e,0xf4ead8,0x4a2a1a,0x8a6a3a,0xe8c888],[0x6a4a2a,0xd8b070,0xc8a060,0xe4bc80,0xbc9050]],
  market:[[0x2a2446,0x1a1530,0x8a2a5a,0x0e0c18,0xc8963a,0x5a4060],[0xc8963a,0x5a3a50,0x4a2e42,0x6a465e,0x422838]]};
/** Which way a counter's front looks: to the floor beside it. */
const faces=(sim,s)=>sim.floorAt(s.x,s.z+1)?0:sim.floorAt(s.x,s.z-1)?PI:sim.floorAt(s.x+1,s.z)?PI/2:-PI/2;
function buildShip(sim){
  const f=new Fig(),P=sim.place||'ferry';
  // the floor's colours: tiles on the ferry, dark boards on the train, blue ice in the snow
  const FL={farm:[0x6a4a2a,0xc89a64,0xbc8c58,0x7a9a3a,0x5a7a2a,0xf0d890],market:[0x1a1826,0x4a4660,0x403c56,0xe8a83a,0xc84a5a,0xffd87a],tropic:[0xb08850,0xf4dca0,0xecd090,0x5fb89a,0x3f9c6a,0xffffff],volcano:[0x120c0c,0x3a3030,0x322828,0x8a3018,0x5a2016,0xff7a2a],ferry:[0x8fa3b0,0xdfe4de,0xd2dcdc,0x7fa6d6,0x6fbdb6,0xdc8468],train:[0x2a1a14,0x7a4a2c,0x6c4026,0xd8a850,0x8a2430,0xe8c878],snow:[0x8fb8d0,0xe4f4fb,0xcfeaf6,0xffffff,0xbfe4f4,0xffffff]}[P];
  // the tiled floor: a flower in every square, a quarter of a rosette in every corner, so that four squares make one
  for(let z=0;z<sim.h;z++)for(let x=0;x<KW;x++){if(!sim.floorAt(x,z)&&sim.map[z][x]!=='~')continue;const X=WX(x),Z=WZ(z);
    if(P==='farm'&&z>=5){f.X(0x7a4e2c,X,-.04,Z,2,.1,2,MATTE);for(let i=0;i<7;i++){const a=i*2.4+x,d=.25+(i%3)*.28;for(let j=0;j<3;j++)f.petal(j%2?0x5a9a38:0x3f7d2c,X+Math.sin(a)*d,.02,Z+Math.cos(a)*d,a+j*2.1,.24,.07,PLAIN)}continue}f.X(FL[0],X,-.06,Z,2,.1,2,PLAIN);f.X((x+z)%2?FL[1]:FL[2],X,-.02,Z,1.94,.06,1.94,MATTE,.995);const y=.0125;
    for(let i=0;i<8;i++)f.petal(i%2?FL[3]:FL[4],X,y+(i%2)*.002,Z,i/8*TAU,i%2?.38:.46,i%2?.1:.085,PLAIN);f.disc(FL[5],X,y+.006,Z,.1,10);
    for(const a of[-1,1])for(const b of[-1,1]){const A=Math.atan2(-a,-b);for(const d of[-.52,0,.52])f.petal(FL[3],X+a*.95,y,Z+b*.95,A+d,.4,.09,PLAIN);f.petal(FL[5],X+a*.95,y+.003,Z+b*.95,A,.2,.05,PLAIN)}}
  
  // the rails of the trolley, where the floor moves
  const rails=sim.trolley;
  if(rails)for(const s of[-1,1]){f.X(BRASS,WX(TX)+s*.62,.03,0,.12,.06,12,METAL);f.X(0x8b98a3,WX(TX)+s*.62,.014,0,.3,.02,12,PLAIN)}
  if(rails)for(let z=1;z<sim.h-1;z++)if(sim.map[z][TX]==='t')for(const d of[-.5,.5])f.X(0xbcc7cf,WX(TX),.016,WZ(z)+d,1.3,.02,.14,PLAIN);
  // ---- what stands in the middle: a stream, crevices of lava, frozen ponds, stacks of luggage
  for(const[a,b,c,d]of sim.isles||[]){const X=(WX(a)+WX(c))/2,Z=(WZ(b)+WZ(d))/2,w=WX(c)-WX(a),h=WZ(d)-WZ(b);
    if(P==='train'){f.X(0x3a2418,X,.1,Z,w,.2,h,PLAIN);for(let i=0;i<Math.floor(w/1.1);i++){const u=X-w/2+.6+i*1.1;f.X([0x9a4a30,0x2f6a5a,0x6a4a8a,0xc8963a][i%4],u,.5,Z,1,.6,h*.8,GLOSS,.94);f.X(0xe8c878,u,.82,Z,.5,.06,.14,METAL);if(i%2===0)f.X([0x2f6a5a,0x9a4a30][i%4?1:0],u,1.05,Z,.8,.4,h*.6,GLOSS,.94)}continue}
    if(P==='farm'){for(let u=X-w/2+.5;u<X+w/2;u+=1){f.P(0xe0bc54,u,.42,Z,.44,.44,h-.1,PLAIN,12,PI/2);for(const s of[-.3,.3])f.torus(0x9a7a2a,u,.42,Z+s*(h/2),.43,.025,{up:0})}f.X(0xc8a444,X,.08,Z,w,.14,h,PLAIN);continue}
    if(P==='market'){f.X(0x6a4a30,X,.4,Z,w,.8,h,OAK);f.X(0x8a5a32,X,.84,Z,w+.12,.1,h+.12,OAK);f.X(0x2a2430,X,1.4,Z,.1,1,.1,PLAIN);f.B(0xffb840,X,2,Z,.32,.4,.32,GLOW,12,8);f.X(0xc8402e,X,2.44,Z,.4,.1,.4,PLAIN);for(let i=0;i<5;i++)f.B([0xe23a22,0x6cb54a,0xf4c430,0x5a2a72,0xf08a6a][i],X+Math.sin(i*1.3)*w*.3,.98,Z+Math.cos(i*2.1)*h*.32,.18,.15,.18,GLOSS,8,6);continue}
    const[edge,fill,kind]=P==='tropic'?[0xc89a5a,0x2fb0c8,LAKE]:P==='volcano'?[0x1c1414,0xff6a14,GLOW]:[0xffffff,0x5aa8d8,LAKE];
    f.X(edge,X,.06,Z,w+.16,.1,h+.16,MATTE);f.X(fill,X,.12,Z,w-.14,.04,h-.14,kind);
    for(let i=0;i<Math.round(w*h/1.3);i++){const u=X+Math.sin(i*2.4)*(w/2-.3),v=Z+Math.cos(i*1.7)*(h/2-.3);if(P==='tropic'){if(i%2)f.petal(0x3c9a44,u,.15,v,i,.3,.22,PLAIN);else f.torus(0xd8f6fc,u,.145,v,.18,.014,{up:1})}else if(P==='volcano')f.B(i%2?0xffc040:0x3a201a,u,.14,v,.2,.07,.2,i%2?GLOW:PLAIN,8,5);else f.B(0xeefaff,u,.13,v,.26,.05,.2,GLOSS,8,5)}
    for(let i=0;i<14;i++){const t=i/14,L=2*(w+h),q=t*L,[u,v]=q<w?[X-w/2+q,Z-h/2]:q<w+h?[X+w/2,Z-h/2+q-w]:q<2*w+h?[X+w/2-(q-w-h),Z+h/2]:[X-w/2,Z+h/2-(q-2*w-h)];f.B(P==='tropic'?0x9a9488:P==='volcano'?0x342624:0xdcecf4,u,.14,v,.16+(i%3)*.04,.12,.16,MATTE,7,5)}}
  // ---- counters
  const base=(x,z,rot,t)=>{const X=WX(x),Z=WZ(z);if(t==='V'){f.push().move(X,TOP,Z).ry(rot);for(const s of[-1,1])f.X(0xb8603a,s*.86,.5,-.1,.26,1,1.5,MATTE);f.X(0x2a1a14,0,.55,-.82,1.6,1.1,.14,PLAIN);f.X(0xffa030,0,.3,-.72,1.1,.34,.04,GLOW);f.B(0xc87048,0,1.02,-.16,1.02,.46,.86,MATTE,18,9);f.P(0x8a4a2c,.4,1.6,-.4,.14,.17,.5,MATTE,10);f.pop()}f.push().move(X,0,Z).ry(rot);const hot=t==='P'||t==='N',bod=hot?0xd9dee2:t==='S'?0xe9ede9:STYLE[P][0][0];
    const C=STYLE[P][0];f.X(C[3],0,.12,-.08,1.96,.24,1.76,PLAIN);f.X(bod,0,.86,0,1.98,1.3,1.9,GLOSS);if(!hot){f.X(C[1],0,.88,.955,1.66,1.02,.03,PLAIN);f.X(t==='S'?0xcfe0e4:C[2],0,.88,.97,1.5,.86,.04,GLOSS);for(let i=0;i<8;i++){f.push().move(0,.92,.995).rx(PI/2);f.petal(i%2?CREAM:0x9fdad6,0,0,0,i/8*TAU,i%2?.2:.28,.055);f.pop()}f.P(BRASS,.56,.92,1.03,.05,.05,.07,METAL,10,PI/2)}
    else{f.X(0x2a2e37,0,.72,.955,1.5,.72,.04,GLOSS);f.X(0xffa63c,0,.7,.975,1.15,.34,.02,GLOW);f.P(STEEL,0,1.16,1.05,.035,.035,1.4,METAL,8,0,PI/2);for(const s of[-.6,-.2,.2,.6])f.P(s<0?TOM:CREAM,s,1.4,.98,.085,.07,.1,GLOSS,12,PI/2)}
    if(hot){f.X(0xb9c2c9,0,TOP-.1,0,2,.18,2,METAL);f.X(0x23262e,0,TOP-.005,0,1.6,.03,1.6,GLOSS);f.torus(0x3a3e49,0,TOP+.02,0,.55,.045,{k:GLOSS,m:6});f.torus(0xff7a2a,0,TOP+.012,0,.4,.03,{k:GLOW,m:5});for(let i=0;i<4;i++)f.X(0x3a3e49,Math.sin(i*PI/2)*.5,TOP+.035,Math.cos(i*PI/2)*.5,i%2?.5:.08,.05,i%2?.08:.5,GLOSS)}
    else if(t==='S'){f.X(0xe2e6e6,0,TOP-.1,.86,2,.2,.28,GLOSS);f.X(0xe2e6e6,0,TOP-.1,-.8,2,.2,.4,GLOSS);for(const s of[-1,1])f.X(0xe2e6e6,s*.88,TOP-.1,0,.24,.2,1.6,GLOSS);f.X(0x8fa4ae,0,1.2,.06,1.54,.05,1.4,METAL);f.X(0x57b7c9,0,1.5,.06,1.54,.03,1.4,LAKE);f.V(BRASS,[[0,TOP,-.78],[0,TOP+.75,-.78],[0,TOP+.9,-.55],[0,TOP+.78,-.3]],.07,METAL,8);for(const s of[-1,1])f.X(s<0?TOM:COB2,s*.3,TOP+.1,-.78,.22,.14,.14,GLOSS)}
    else{f.X(C[4],0,TOP-.12,0,2,.2,2,OAK);f.X(C[5],0,TOP-.015,0,1.9,.03,1.9,OAK)}
    f.pop()};
  const side=s=>faces(sim,s);
  for(const s of sim.st)if(s.tr<0){const r=side(s);base(s.x,s.z,r,s.t);const X=WX(s.x),Z=WZ(s.z);f.push().move(X,TOP,Z).ry(r);
    if(s.box){const k=SOURCE[s.box],wd=blendC(FOODS[s.box].c,0xb8803f,.3),tint=FOODS[s.box].c,frame=()=>{for(const[a,b,w,d]of[[0,.74,1.62,.14],[0,-.74,1.62,.14],[.74,0,.14,1.48],[-.74,0,.14,1.48]])f.X(wd,a,.12,b,w,.22,d,OAK)};
      if(k==='bed'){frame();f.X(0x4a2e1a,0,.14,0,1.36,.14,1.36,MATTE);for(let i=0;i<9;i++){const a=(i%3-1)*.44,b=(i/3|0)*.44-.44;for(let j=0;j<4;j++)f.petal(j%2?0x4f9a38:0x3c8230,a,.22,b,j*PI/2+i,.24,.09,PLAIN)}f.X(0xd8b078,.58,.62,-.58,.05,.8,.05,OAK);f.X(0xfff3dc,.58,1,-.58,.34,.22,.05,PLAIN)}
      else if(k==='tree'){f.P(0x8a5a32,-.5,.6,-.5,.12,.2,1.2,OAK,8);for(const[a,b,y,r]of[[-.5,-.5,1.5,.52],[-.14,-.56,1.28,.36],[-.6,-.12,1.26,.36]]){f.B(blendC(0x3c9440,tint,.25),a,y,b,r,r*.8,r,PLAIN,12,8);f.B(blendC(0x52ac48,tint,.3),a+.1,y+.2,b+.08,r*.6,r*.45,r*.6,PLAIN,10,6)}f.P(0x6b4522,0,.04,0,.86,.9,.08,PLAIN,18)}
      else if(k==='pond'){f.X(0x8a94a0,0,.16,0,1.66,.3,1.66,METAL);f.X(0x2f90b8,0,.32,0,1.4,.03,1.4,LAKE);for(let i=0;i<3;i++)f.torus(0xbfeaf8,Math.sin(i*2.1)*.35,.345,Math.cos(i*2.1)*.35,.16+i*.04,.012,{k:PLAIN,up:1});f.petal(0x4f9a38,-.4,.35,.4,.6,.3,.22,PLAIN)}
      else if(k==='nest'){for(let i=0;i<26;i++){const a=i*.7,r=.5+(i%4)*.07;f.push().move(Math.sin(a)*r,.12+(i%3)*.07,Math.cos(a)*r).ry(a+1.6+(i%5)*.2);f.X(i%2?0xd8b058:0xbc9440,0,0,0,.5,.05,.07,PLAIN);f.pop()}f.P(0xb08838,0,.05,0,.55,.6,.1,PLAIN,14)}
      else if(k==='log'){for(const[b,r]of[[-.28,.3],[.34,.24]]){f.P(0x6e4a2a,0,r,b,r,r,1.5,OAK,12,0,PI/2);for(const s of[-1,1])f.P(0xd8a86a,s*.76,r,b,r*.8,r*.8,.03,PLAIN,12,0,PI/2)}for(let i=0;i<6;i++)f.B(0x5a8a3a,-.6+i*.24,.5,-.3,.12,.07,.16,PLAIN,7,5)}
      else if(k==='well'){for(let i=0;i<12;i++){const a=i/12*TAU;f.X(i%2?0x9aa4b0:0x808a98,Math.sin(a)*.62,.24,Math.cos(a)*.62,.34,.46,.26,MATTE,.9,a)}f.disc(0x3aa8d0,0,.34,0,.56,18,GLOSS);for(const s of[-1,1])f.X(wd,s*.7,.8,-.4,.09,1.4,.09,OAK);f.X(0xb8503a,0,1.52,-.4,1.72,.14,.56,PLAIN);f.P(0x5a6470,0,1.2,-.4,.07,.07,1.3,METAL,8,0,PI/2)}
      else if(k==='sack'){f.X(0x8a6a40,0,.05,0,1.6,.08,1.6,OAK);for(const[a,b,r]of[[-.34,-.36,.46],[.4,-.28,.4]]){f.B(blendC(0xd0b080,tint,.5),a,r*.8,b,r,r*.9,r*.9,MATTE,12,9);f.P(blendC(0xd0b080,tint,.5),a,r*1.7,b,r*.5,r*.25,.18,MATTE,10);f.torus(0x8a5a32,a,r*1.6,b,r*.28,.035,{up:1})}}
      else{f.X(0xb8c4cc,0,.08,0,1.62,.14,1.62,METAL);f.X(0xe8eef2,0,.16,0,1.46,.05,1.46,GLOSS);for(const s of[-1,1])f.X(wd,s*.72,.6,-.7,.1,1,.1,OAK);f.X(wd,0,1.08,-.7,1.6,.1,.14,OAK);for(let i=0;i<5;i++)f.X(i%2?0xffffff:0x2b7f93,-.6+i*.3,.94,-.66,.28,.2,.04,PLAIN)}}
    if(s.t==='R'){f.X(0x9db4c4,0,.03,0,1.5,.05,1.5,GLOSS);for(const q of[-1,1])f.V(BRASS,[[q*.74,0,-.7],[q*.74,.3,-.7],[q*.74,.3,.7],[q*.74,0,.7]],.035,METAL,6)}
    if(s.t==='D'){f.X(0x8f6a45,0,.05,0,1.5,.08,1.5,WOOD);for(const q of[-1,1])f.X(TOM,q*.74,.14,0,.06,.26,1.5,GLOSS);f.X(TOM,0,.14,-.74,1.5,.26,.06,GLOSS)}
    if(s.t==='X'){f.X(0x2f3440,0,.02,0,1.5,.04,1.5,METAL);f.disc(0x07080b,0,.045,0,.6,22);f.torus(MUST,0,.06,0,.62,.07,{k:GLOSS})}
    if(s.t==='K')f.pop().push();
    f.pop()}
  // the corners nobody reaches: a teapot, jars, a radio, a lamp
  const cor=[[0,0],[KW-1,0],[0,KH-1],[KW-1,KH-1]];for(const[x,z]of cor){base(x,z,z?PI:0,'#');const X=WX(x),Z=WZ(z);f.push().move(X,TOP,Z);
    if(!x&&!z){f.L(COPPER,[[.3,0],[.44,.1],[.46,.34],[.3,.6],[.2,.68],[.24,.72],[.1,.84],[.02,.96]],{k:METAL});f.V(COPPER,[[.36,.2,.1],[.66,.44,.2],[.78,.66,.24]],[.09,.04],METAL);f.torus(0x23262e,-.5,.36,0,.22,.045,{k:GLOSS,up:1})}
    else if(!z){for(let i=0;i<3;i++){const a=-.5+i*.5;f.P([0xd64a2c,0x7da23a,0xe7b23a][i],a,.32,-.2+i%2*.35,.19,.19,.55,GLOSS,14);f.P(BRASS,a,.64,-.2+i%2*.35,.21,.21,.1,METAL,14)}}
    else if(!x){f.X(0x8a3b22,0,.36,0,1.1,.68,.46,GLOSS,.95);f.X(0xf3dfae,-.22,.4,-.24,.5,.42,.04,PLAIN);f.P(BRASS,.32,.42,-.25,.13,.13,.06,METAL,14,PI/2);f.V(STEEL,[[.45,.68,0],[.8,1.5,.1]],.02,METAL,5)}
    else{for(let i=0;i<6;i++){const a=i/6*TAU;f.L((u,h)=>h>.3?0xdfe9ea:0xa8401c,[[.1,0],[.14,.04],[.1,.14],[.13,.3],[.15,.34]],{k:GLOSS,n:10,x:Math.sin(a)*.45,z:Math.cos(a)*.45})}f.disc(0xd03a28,0,.01,0,.72,20,GLOSS)}
    f.pop()}
  // the hatch: a brass bell, a striped cloth outside
  {const X=WX(KW-1)+1,Z=WZ(2.5);for(let i=0;i<10;i++)f.X(i%2?CREAM:TOM,X+.5,1.5-.1,Z-1.8+i*.4,1.1,.06,.4,PLAIN,1,0,-.35);for(let i=0;i<10;i++)f.petal(i%2?CREAM:TOM,X+1.02,1.2,Z-1.8+i*.4,PI/2,.34,.2);f.push().move(X-1.0,TOP+.03,WZ(2));for(const z of[0,2])for(let i=0;i<3;i++){f.X(0xfff6df,-.3+i*.35,0,z-.2,.5,.03,.1,GLOSS,1,-.75);f.X(0xfff6df,-.3+i*.35,0,z+.13,.5,.03,.1,GLOSS,1,.75)}f.pop();f.push().move(X-.35,TOP,Z);f.P(0x7a2a18,0,.05,0,.3,.34,.1,GLOSS,16);f.B(BRASS,0,.12,0,.27,.27,.27,METAL,16,8,.5);f.B(BRASS,0,.42,0,.05,.05,.05,METAL,8,6);f.pop()}
  const still=f.done();
  if(P!=='ferry')return{still,...round(P)};
  // ---- the ferry
  const h=new Fig(),x0=WX(-2.4),x1=WX(KW+1.6),zz=WZ(KH+.35),l=[];const nose=8;for(let i=0;i<=nose;i++){const a=i/nose*PI;l.push([x1+Math.sin(a)*5.5,-zz*Math.cos(a)])}l.push([x0,zz]);for(let i=1;i<5;i++){const a=i/5*PI;l.push([x0-Math.sin(a)*1.8,zz*Math.cos(a)])}l.push([x0,-zz]);
  const wall=(c,k,a,b,s0,s1)=>{h.ink(c,k);for(let i=0;i<l.length;i++){const p=l[i],q=l[(i+1)%l.length];h.quad([q[0]*s0,a,q[1]*s0],[p[0]*s0,a,p[1]*s0],[p[0]*s1,b,p[1]*s1],[q[0]*s1,b,q[1]*s1])}};
  wall(0xa83222,PLAIN,-4.4,-2.6,.95,.965);wall(0xfbf6e8,GLOSS,-2.6,-1.2,.965,.985);wall(COB,GLOSS,-1.2,-.8,.985,.99);wall(0xfbf6e8,GLOSS,-.8,.16,.99,1);wall(0xb9783f,GLOSS,.16,.16,1,.975);wall(0xe8dcc0,GLOSS,.16,-.1,.975,.97);
  // planks, cut to the shape of the deck
  const at=x=>{let m=0;for(let i=0;i<l.length;i++){const p=l[i],q=l[(i+1)%l.length];if((p[0]-x)*(q[0]-x)<=0&&p[0]!==q[0])m=Math.max(m,Math.abs(p[1]+(q[1]-p[1])*(x-p[0])/(q[0]-p[0])))}return m*.968};
  h.ink(0x4a2f1a);for(let i=1;i<l.length-1;i++)h.tri([l[0][0]*.97,-.24,l[0][1]*.97],[l[i][0]*.97,-.24,l[i][1]*.97],[l[i+1][0]*.97,-.24,l[i+1][1]*.97]);
  let n=0;for(let z=-zz;z<zz;z+=.62){let x=x0-1.6+((n*3.7)%5);n++;let a=x0-1.9;while(a<x1+5.3){const b=Math.min(x1+5.3,x);const ok=u=>at(u)>Math.max(Math.abs(z),Math.abs(z+.62));let s=a,e=b;while(s<e&&!ok(s))s+=.25;while(e>s&&!ok(e))e-=.25;if(e-s>.3)h.X([0x9c6a3e,0x925f35,0xa67446,0x87562e][(n*5+(a*3|0))&3],(s+e)/2,-.2,z+.31,e-s-.05,.1,.58,WOOD);a=b;x+=6.2}}
  // the railing with its rope, and lifebuoys on it. Low on the near sides so that nothing hides the kitchen
  const len=[];let T=0;for(let i=0;i<l.length;i++){const p=l[i],q=l[(i+1)%l.length],d=Math.hypot(q[0]-p[0],q[1]-p[1]);len.push([T,d,p,q]);T+=d}const along=s=>{s=(s%T+T)%T;const e=len.find(e=>s>=e[0]&&s<=e[0]+e[1])||len[0],k=(s-e[0])/e[1];return[(e[2][0]+(e[3][0]-e[2][0])*k)*.985,(e[2][1]+(e[3][1]-e[2][1])*k)*.985,Math.atan2(e[3][0]-e[2][0],e[3][1]-e[2][1])]};
  const N=Math.round(T/2.6);for(let i=0;i<N;i++){const[a,b]=along(i/N*T),[c,d]=along((i+1)/N*T);h.P(0xfdfaf2,a,.55,b,.09,.07,.9,GLOSS,8);h.B(BRASS,a,1.05,b,.1,.1,.1,METAL,8,6);h.V(0xe9d3a2,[[a,.98,b],[(a+c)/2,.8,(b+d)/2],[c,.98,d]],.045,PLAIN,6);if(i%4===1){const A=Math.atan2(b,a);h.push().move((a+c)/2*1.01,.45,(b+d)/2*1.01).ry(Math.atan2(d-b,c-a)*-1);h.torus(u=>(u*8|0)%2?0xfffaf0:TOM,0,0,0,.42,.13,{up:1,k:GLOSS,n:24});h.pop()}}
  // the funnel, a bench, a coil of rope, crates of lemons, an anchor winch
  h.push().move(WX(-1.75),0,WZ(1.1));h.L((u,y)=>y>2.6&&y<3.2?TOM:y>3.7?0x23262e:MUST,[[.95,0],[.9,.4],[.88,2.6],[.87,3.2],[.86,3.7],[.9,3.72],[.9,4.1],[.72,4.1],[.7,3.4]],{k:GLOSS,n:24});h.torus(CREAM,0,2.6,0,.89,.05,{k:GLOSS});h.torus(CREAM,0,3.2,0,.88,.05,{k:GLOSS});h.pop();
  h.push().move(WX(-1.7),.2,WZ(5.2));for(let i=0;i<4;i++)h.X(0x2f8f8a,-.5+i*.28,.55,0,.22,.08,3.4,GLOSS);for(const z of[-1.3,1.3])h.X(0x23262e,-.1,.25,z,.9,.5,.12,METAL);for(let i=0;i<3;i++)h.X(0x2f8f8a,-.72-i*.05,.85+i*.26,0,.07,.2,3.4,GLOSS);h.pop();
  const B=WX(KW+2.2);h.push().move(B,-.1,WZ(6));for(let i=0;i<4;i++)h.torus(0xe2c48c,0,.1+i*.13,0,.62-i*.05,.11,{n:20,m:6});h.pop();
  h.push().move(WX(KW+1.1),-.1,WZ(.4));for(const[x,y,z]of[[0,0,0],[1.5,0,.25],[.6,1,.1]]){h.X(0xb9783f,x,y+.45,z,1.3,.9,1.2,OAK);h.X(0x6b4522,x,y+.91,z,1.1,.02,1,PLAIN);for(let i=0;i<9;i++)h.B([0xf6d02f,0xf9dc4e][i&1],x-.36+(i%3)*.36,y+.98+(i%2)*.06,z-.33+(i/3|0)*.33,.2,.17,.17,GLOSS,8,6)}h.pop();
  h.push().move(WX(KW+3.1),-.1,WZ(3.5));h.P(0x3d4653,0,.3,0,.5,.42,.6,METAL,16);h.P(0x59636f,0,.75,0,.3,.3,.4,METAL,14);h.torus(0x3d4653,0,.95,0,.36,.09,{k:METAL});for(let i=0;i<9;i++)h.torus(0x59636f,.6+i*.3,.05,Math.sin(i)*.08,.13,.045,{k:METAL,m:5,n:10});h.pop();
  const ferry=h.done();
  const w=new Mesh();w.land(170,44,()=>0,(x,z)=>{const d=Math.hypot(x/1.6,z);return d<30?0x2aa7b4:d<48?0x1f97a8:0x198498},WATER);const sea=w.done({shade:false});
  return{still,ferry,sea}}

/** What stands round the kitchen where it is not a ferry: a carriage of a night train, or a camp in the snow. [sea] is the ground that lies under all of it. */
function round(P){
  const h=new Fig(),x0=WX(-2.4),x1=WX(KW+1.4),zz=WZ(KH+.5),w=new Mesh();
  if(P==='tropic'){
    h.X(0xf4dca0,(x0+x1)/2,-.35,0,x1-x0+2,.4,zz*2+2,PLAIN);
    const palm=(x,z,k)=>{h.V(0x9a6a3a,[[x,0,z],[x+.3*k,1.6*k,z],[x+.8*k,3*k,z]],[.28*k,.16*k],WOOD,8);for(let i=0;i<8;i++)h.petal(i%2?0x3c9a44:0x2f8038,x+.8*k,3*k+(i%2)*.08,z,i/8*TAU,2*k,.42*k,PLAIN);for(let i=0;i<3;i++)h.B(0x7a4c2c,x+.8*k+Math.sin(i*2.1)*.22,2.8*k,z+Math.cos(i*2.1)*.22,.2,.2,.2,GLOSS,8,6)};
    for(const[x,z,k]of[[x0-2,-zz-2,1.3],[x0-3.6,1,1],[x0-2.2,zz+1.6,.9],[x1+2,-zz-2,1.2],[x1+3.6,1,1.35],[x1+2,zz+2,1],[0,-zz-3.4,1.1],[-7,-zz-2.6,.9],[8,-zz-3,1]])palm(x,z,k);
    for(let i=0;i<40;i++)h.B([0xffffff,0xf0a0b0,0x8fd0c0][i%3],x0-4+((i*7.7)%(x1-x0+8)),.05,(i%2?1:-1)*(zz+1.2+(i%5)*.5),.14,.06,.18,PLAIN,6,4);
    w.land(170,44,()=>0,(x,z)=>Math.abs(z)<13&&Math.abs(x)<19?0xe8cc8c:Math.hypot(x/1.6,z)<20?0x3fc8c0:0x1f97a8,WATER);
  }else if(P==='farm'){
    h.X(0x8a6a3a,(x0+x1)/2,-.35,0,x1-x0+2,.4,zz*2+2,PLAIN);
    for(let x=x0-1.5;x<=x1+1.5;x+=1.6)for(const z of[-zz-1.4,zz+1.4]){h.X(0xf4ead8,x,.5,z,.14,1,.14,OAK);h.X(0xf4ead8,x+.8,.7,z,1.6,.1,.06,OAK);h.X(0xf4ead8,x+.8,.4,z,1.6,.1,.06,OAK)}
    h.push().move(0,0,-zz-7);h.X(0xb8402e,0,1.9,0,8,3.8,4,MATTE);for(const s of[-1,1]){h.push().move(s*2.1,4.5,0).rz(-s*.55);h.X(0x5a3a2a,0,0,0,5,.28,4.4,MATTE);h.pop()}h.X(0xfff3dc,0,1.3,2.02,2.2,2.6,.06,PLAIN);h.X(0x8a2a1e,0,1.3,2.06,1.8,2.3,.06,MATTE);h.pop();
    const tree=(x,z,k)=>{h.P(0x7a4e2c,x,.9*k,z,.22*k,.34*k,1.8*k,WOOD,8);for(const[a,y,b,r]of[[0,2.5,0,1.3],[.7,2,.3,.8],[-.7,2.1,-.2,.85]])h.B(0x4c9a3c,x+a*k,y*k,z+b*k,r*k,r*.85*k,r*k,PLAIN,12,8);for(let i=0;i<6;i++)h.B(0xd8342c,x+Math.sin(i*2.4)*1.1*k,(2.2+(i%3)*.4)*k,z+Math.cos(i*2.4)*1.1*k,.16,.16,.16,GLOSS,7,5)};
    for(const[x,z,k]of[[x0-3,-zz-1,1],[x0-3.4,zz,1.2],[x1+3,-zz-2,1.1],[x1+3.4,zz-1,.95],[-9,-zz-5,1.2],[9,-zz-5,1]])tree(x,z,k);
    for(let i=0;i<24;i++){const x=x0-4+((i*5.7)%(x1-x0+8)),z=(i%2?1:-1)*(zz+2.4+(i%4)*.7);h.B(i%3?0xffffff:0xffd84a,x,.08,z,.14,.09,.14,PLAIN,6,4)}
    w.land(170,44,()=>0,(x,z)=>((Math.sin(x*.23)+Math.cos(z*.31))>.4?0x6aa83c:0x5c9834),PLAIN);
  }else if(P==='market'){
    h.X(0x2a2638,(x0+x1)/2,-.35,0,x1-x0+2,.4,zz*2+2,PLAIN);
    const stall=(x,z,c)=>{for(const s of[-1,1])h.X(0x6a4a30,x+s*1.4,1.1,z,.14,2.2,.14,OAK);h.X(0x8a5a32,x,.6,z,3,1.2,1.2,OAK);for(let i=0;i<7;i++)h.X(i%2?0xfff3dc:c,x-1.32+i*.44,2.3,z+.1,.44,.16,1.6,PLAIN);for(const s of[-1,0,1])h.B(0xffc850,x+s*.9,1.9,z+.8,.22,.28,.22,GLOW,10,7)};
    [[-9,-zz-2.4,0xd8402e],[-3,-zz-2.8,0x2a8a7a],[3,-zz-2.4,0xe8a020],[9,-zz-2.8,0x8a3a9a],[x0-3,-2,0x2a6ab8],[x0-3,3,0xd8402e],[x1+3,-2,0xe8a020],[x1+3,3,0x2a8a7a],[-5,zz+3,0x8a3a9a],[5,zz+3,0x2a6ab8]].forEach(a=>stall(...a));
    for(let i=0;i<26;i++){const x=x0-2+(i%13)*((x1-x0+4)/12),z=(i<13?-1:1)*(zz+1.3);h.B([0xff5a3a,0xffc850,0xff8a4a][i%3],x,3.1-(i%2)*.2,z,.2,.26,.2,GLOW,10,7);h.X(0x14121c,x,3.5,z,.9,.03,.03,PLAIN)}
    w.land(170,44,()=>0,(x,z)=>(((x*.8|0)+(z*.8|0))%2?0x2e2a3c:0x262234),PLAIN);
  }else if(P==='volcano'){
    h.X(0x2a2020,(x0+x1)/2,-.35,0,x1-x0+2,.4,zz*2+2,PLAIN);
    for(let i=0;i<60;i++){const x=x0-5+((i*9.3)%(x1-x0+10)),z=(i%2?1:-1)*(zz+1+(i%7)*.7);h.B(i%4?0x2c2422:0x453430,x,.1,z,.3+(i%3)*.2,.24+(i%5)*.07,.34,PLAIN,7,5);if(i%5===0)h.disc(0xff6a18,x+.7,.02,z,.4,10,GLOW)}
    h.push().move(0,0,-zz-9);h.L((u,y)=>y>5.4?0xff7a20:y>4.6?0x7a2a18:0x2e2422,[[7,0],[5,1.6],[3.2,3.6],[1.9,5.2],[1.5,5.8],[1.1,5.6]],{k:PLAIN,n:22});h.disc(0xffc040,0,5.62,0,1.15,18,GLOW);h.pop();
    w.land(170,44,()=>0,(x,z)=>((Math.sin(x*.9)+Math.cos(z*1.1))>1.75?0x9a3410:((x*x*.02+z*z*.03)|0)%2?0x1a1414:0x201818),PLAIN);
  }else if(P==='train'){
    // the carriage: a dark floor, panelled walls low on the near side, windows lit from inside, brass lamps; buffers and wheels
    h.X(0x3a2418,(x0+x1)/2,-.25,0,x1-x0,.2,zz*2,OAK);h.X(0x6a1f28,(x0+x1)/2,-1.1,0,x1-x0+.3,1.5,zz*2+.3,GLOSS);h.X(0xd8a850,(x0+x1)/2,-.42,0,x1-x0+.45,.12,zz*2+.45,METAL);h.X(0xd8a850,(x0+x1)/2,-1.75,0,x1-x0+.45,.12,zz*2+.45,METAL);
    for(let x=x0+1;x<x1-.5;x+=2.4)for(const s of[-1,1]){h.X(0xffd890,x,-1.05,s*(zz+.17),1.5,.8,.04,GLOW);h.X(0x2a1610,x,-1.05,s*(zz+.19),.1,.8,.03,PLAIN)}
    for(const x of[x0+1.6,x0+3.4,x1-3.4,x1-1.6])for(const s of[-1,1]){h.P(0x23262e,x,-2.15,s*(zz-.4),.55,.55,.25,METAL,16,PI/2);h.P(0xd8a850,x,-2.15,s*(zz-.24),.16,.16,.06,METAL,10,PI/2)}
    for(let x=x0+.5;x<x1;x+=1.2)h.X(0x4a2c1c,x,.5,-zz-.05,.14,1.4,.14,OAK);h.X(0x6b4024,(x0+x1)/2,1.2,-zz-.05,x1-x0,.18,.2,OAK);
    for(const x of[x0+.5,(x0+x1)/2,x1-.5]){h.X(0xd8a850,x,1.45,-zz-.05,.12,.4,.12,METAL);h.B(0xffe0a0,x,1.8,-zz-.05,.26,.3,.26,GLOW,10,8)}
    for(const s of[-1,1])for(const x of[x0-.5,x1+.5]){h.P(0x23262e,x,-.9,s*2.4,.2,.2,1,METAL,12,0,PI/2);h.P(0x59636f,x+(x>0?.55:-.55),-.9,s*2.4,.38,.38,.12,METAL,14,0,PI/2)}
    // the ground: dark fields, the bed of the line
    w.land(170,44,()=>0,(x,z)=>Math.abs(z)<11?0x3a342e:Math.abs(z)<14?0x2c2a26:0x14241c,PLAIN);
  }else{
    // the camp: trodden snow, a log fence, pines, tents and a fire with its pot
    h.X(0xeaf4fb,(x0+x1)/2,-.35,0,x1-x0+2,.4,zz*2+2,PLAIN);
    for(let x=x0;x<=x1;x+=1.1){h.P(0x7a5230,x,.35,-zz-.5,.14,.14,1,WOOD,10);h.B(0xffffff,x,.9,-zz-.5,.19,.1,.19,PLAIN,8,5)}h.X(0x6b4522,(x0+x1)/2,.55,-zz-.5,x1-x0,.16,.12,WOOD);
    const pine=(x,z,k)=>{h.P(0x6b4522,x,.4*k,z,.22*k,.26*k,1*k,WOOD,8);for(let i=0;i<3;i++){h.P(0x2f6a48,x,(1.4+i*.95)*k,z,.06,(1.6-i*.38)*k,1.4*k,PLAIN,10);h.P(0xf4fbff,x,(1.86+i*.95)*k,z,.04,(.95-i*.24)*k,.46*k,PLAIN,10)}};
    for(const[x,z,k]of[[x0-2,-zz-2,1.3],[x0-3.6,-2,1],[x0-2.4,zz+1.6,.8],[x1+2,-zz-2,1.1],[x1+4,1,1.4],[x1+2.4,zz+2,.9],[0,-zz-3.4,1.2],[-6,-zz-3,.9],[7,-zz-3.2,1],[x0-5.5,4,1.2]])pine(x,z,k);
    for(const[x,c]of[[x0-2.6,0xd6402a],[x1+2.4,0x1f4fa3]]){for(const s of[-1,1]){h.ink(c);h.quad([x-1.5,0,3+s*1.6],[x+1.5,0,3+s*1.6],[x+1.5,1.9,3],[x-1.5,1.9,3])}h.ink(0x2a1c14).tri([x+1.5,0,1.4],[x+1.5,0,4.6],[x+1.5,1.9,3])}
    for(let i=0;i<6;i++)h.X(0x6b4522,x1+2.2+Math.cos(i)*.5,.15,-3+Math.sin(i)*.5,1,.18,.2,WOOD,1,i);h.B(0xff8a2a,x1+2.2,.55,-3,.4,.6,.4,GLOW,8,6);h.B(0xffd060,x1+2.2,.5,-3,.24,.4,.24,GLOW,8,6);
    w.land(170,44,()=>0,(x,z)=>((x*x*.01+z*z*.02)|0)%2?0xdcecf6:0xe6f2fa,PLAIN);
  }
  return{ferry:h.done(),sea:w.done({shade:false})}}
