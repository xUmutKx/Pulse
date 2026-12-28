'use strict';
/* What the hosts wear: cloth that hangs in folds, lapels, braid, buttons, fur, aprons, chains. One cut for each trade, told apart by colour and by what is sewn on. */
/** Cloth hung round a body: rows of radius and height, the radius rippling into folds. */
function drape(G,rows,{n=48,amp=.05,fr=8,sz=1,ph=0,tw=.6,lean=0}={}){const u=G.u,P=(i,j)=>{j=clamp(j,0,rows.length-1);const[r,y,m=1]=rows[j],t=i/n*TAU,R=r*(1+amp*m*(Math.sin(fr*t+ph+y*tw)+.55*Math.sin(fr*2.27*t+1.7+y*1.3+ph)));return[Math.cos(t)*R,y,Math.sin(t)*R*sz+lean*y]},N=(i,j)=>{const a=V3.sub(P(i+1,j),P(i-1,j)),b=V3.sub(P(i,j+1),P(i,j-1)),q=[b[1]*a[2]-b[2]*a[1],b[2]*a[0]-b[0]*a[2],b[0]*a[1]-b[1]*a[0]],l=Math.hypot(...q)||1;return q.map(v=>v/l)};
  for(let j=0;j+1<rows.length;j++)for(let i=0;i<n;i++){const U=(i)/n*rows[0][0]*TAU/u,U2=(i+1)/n*rows[0][0]*TAU/u,v=rows[j][1]/u,w=rows[j+1][1]/u;G.quad(P(i+1,j),P(i,j),P(i,j+1),P(i+1,j+1),[N(i+1,j),N(i,j),N(i,j+1),N(i+1,j+1)],[[U2,v],[U,v],[U,w],[U2,w]])}return G}
const TRUNK=[[1.75,-1.3],[1.86,-.5],[1.92,.1],[1.86,.5],[1.66,.82],[1.28,1.06],[.86,1.24],[.58,1.42],[.5,1.62]],TZ=.64;
const trunkR=y=>{for(let i=0;i+1<TRUNK.length;i++){const[a,p]=TRUNK[i],[b,q]=TRUNK[i+1];if(y<=q)return a+(b-a)*clamp((y-p)/(q-p),0,1)}return .5},front=(x,y,k=0)=>{const R=trunkR(y);return[x,y,TZ*Math.sqrt(Math.max(.01,R*R-x*x))+k]};
/** A piece sewn on the front between two edges, each a function from 0 (hem) to 1 (neck) that gives x and y. */
function sewn(G,a,b,k=.06,n=14,vs=.7){const A=i=>front(...a(i/n),k),B=i=>front(...b(i/n),k);for(let i=0;i<n;i++){const p=A(i),q=B(i),r=B(i+1),s=A(i+1);G.quad(p,q,r,s,[0,.12,.99],[[0,p[1]*vs],[1,q[1]*vs],[1,r[1]*vs],[0,s[1]*vs]]);const e=v=>[v[0],v[1],v[2]-.1];G.quad(q,e(q),e(r),r,[Math.sign(q[0]-p[0])||1,0,.3]);G.quad(e(p),p,s,e(s),[-(Math.sign(q[0]-p[0])||1),0,.3])}}
const SEW={
  /** Two fronts that part over what is worn beneath. gap at the hem and at the neck, wide the width of the braid. */
  fronts(G,c,{gap=[.5,.3],wide=.24,under=0x5a4a3c,ut=HT.cloth,t=HT.brocade,k=.1}={}){const x=u=>gap[0]+(gap[1]-gap[0])*u,y=u=>-1.25+u*2.5;G.ink(under,ut,1);sewn(G,u=>[-x(u)-.05,y(u)],u=>[x(u)+.05,y(u)],.035,16,.6);G.ink(c,t,1);for(const s of[-1,1])sewn(G,u=>[s*x(u),y(u)],u=>[s*(x(u)+wide),y(u)],k,16,.6)},
  lapels(G,c,w=.62){G.ink(c,HT.cloth,.6);for(const s of[-1,1]){const p=(x,y,k)=>front(s*x,y,k),A=p(.06,-.55,.16),B=p(.42,.35,.2),C=p(w+.2,.62,.18),D=p(w,.86,.18),E=p(.42,1.2,.14);const q=(a,b,c,d)=>s>0?G.quad(a,b,c,d,[.1*s,.1,.98]):G.quad(b,a,d,c,[.1*s,.1,.98]);q(A,B,E,p(.28,.7,.17));q(B,C,D,E)}},
  buttons(G,c,xs,n=6,y0=-.95,y1=.7,r=.062){G.ink(c,HT.metal,1,.02);for(const x of xs)for(let i=0;i<n;i++){const p=front(x,y0+(y1-y0)*i/(n-1),.12);G.ball(...p,r,1,8)}},
  collar(G,c,t=HT.brocade,h=.42,r=.64){G.ink(c,t,.6).push();G.m=M4.mul(G.m,M4.pose(0,1.12,.03,-.08,0,0,1,1,.92));const n=26;for(let i=0;i<n;i++){const a=PI/2+.34+(i/n)*(TAU-.68),b=PI/2+.34+((i+1)/n)*(TAU-.68),q=(t,R,y)=>[Math.cos(t)*R,y,Math.sin(t)*R];G.quad(q(b,r+.06,0),q(a,r+.06,0),q(a,r+.12,h),q(b,r+.12,h),null,[[(i+1)/n*4,0],[i/n*4,0],[i/n*4,1],[(i+1)/n*4,1]]);G.quad(q(a,r+.02,0),q(b,r+.02,0),q(b,r+.07,h),q(a,r+.07,h))}G.pop()},
  fur(G,c,w=1,y=1.0){G.push();G.m=M4.mul(G.m,M4.pose(0,y,.1,0,0,0,1.18*w,1,.86));fur(G,c,[.62,-.22,.98,-.26,1.16,-.08,1.12,.14,.92,.32,.68,.4,.55,.34]);G.pop()},
  epaulettes(G,c,b){for(const s of[-1,1]){G.push().go(s*1.38,1.0,.12,0,0,-s*.42);G.ink(b,HT.brocade,.6).box(0,.06,0,.78,.09,.5);G.ink(c,HT.metal,1,.03);for(let i=0;i<9;i++)G.bar([s*.4,.06,-.24+i*.06],[s*.5,-.2,-.25+i*.062],.022,.018,5);G.ball(-s*.28,.13,0,.06,.6,8);G.pop()}},
  strap(G,c,b,s=1){G.ink(c,HT.felt,1);sewn(G,u=>[s*(-1.0+u*1.75),-1.2+u*2.25],u=>[s*(-.72+u*1.75),-1.2+u*2.25],.15,16,1);const p=front(s*-.05,.02,.2);G.ink(b,HT.metal,1,.02).push().go(...p,0,0,-s*.7).box(0,0,0,.36,.28,.05).pop()},
  chain(G,c,a,b,drop=.4,n=12,r=.026){G.ink(c,HT.metal,1,.03);let p=null;for(let i=0;i<=n;i++){const u=i/n,q=front(mix(a[0],b[0],u),mix(a[1],b[1],u)-Math.sin(u*PI)*drop,.17);if(p){G.bar(p,q,r,r,5);if(i%2)G.ball(...q,r*1.7,1,6)}p=q}},
  tie(G,c){G.ink(c,HT.cloth,.5);sewn(G,u=>[-.05-.09*(1-u),-.6+u*1.7],u=>[.05+.09*(1-u),-.6+u*1.7],.09,8,1);G.push().go(...front(0,1.14,.12)).ball(0,0,0,.1,.8,8).pop()},
  apron(G,c,b){G.ink(c,HT.felt,1.3);sewn(G,u=>[-.92+u*.1,-1.28+u*1.7],u=>[.92-u*.1,-1.28+u*1.7],.12,12,.6);G.ink(b,HT.felt,1);for(const s of[-1,1])sewn(G,u=>[s*(.66-u*.1),.36+u*.82],u=>[s*(.82-u*.1),.36+u*.82],.14,8,1);G.ink(b,HT.metal,1);for(const s of[-1,1])G.ball(...front(s*.72,.38,.18),.07,1,8);G.ink(b,HT.felt,.8);sewn(G,u=>[.12,-.85+u*.62],u=>[.72,-.85+u*.62],.16,4,1);G.ink(0x9a8a70,HT.metal,1);for(let i=0;i<3;i++)G.bar(front(.24+i*.16,-.4,.2),front(.22+i*.18,.02+i*.06,.22),.03,.022,6)},
  shawl(G,c,t=HT.kilim){G.ink(c,t,1.7);drape(G,[[2.18,-.32,1.6],[2.16,.1,1.3],[2.04,.48],[1.78,.84,.8],[1.36,1.12,.6],[.92,1.32,.5],[.68,1.44,.4]],{amp:.045,fr:7,sz:.7,n:52});G.ink(0xc8b48c,HT.hair,.4);for(let i=0;i<44;i++){const a=i/44*TAU,x=Math.cos(a)*2.2,z=Math.sin(a)*1.54;if(z>-.3)G.bar([x,-.3,z],[x*1.02,-.62-(i%3)*.05,z*1.02],.022,.012,4)}},
  drips(G,c){for(let i=0;i<22;i++){const a=i/22*TAU,y=.86+Math.sin(i*2.1)*.12,R=trunkR(y),x=Math.cos(a)*R,z=Math.sin(a)*R*TZ,l=.3+(i*7%5)*.16;if(z<-.3)continue;G.ink(c,HT.plain,1,.06).lathe(x*1.02,y-l,z*1.03+.04,[.01,-.05,.075,.02,.05,l*.6,.09,l,.01,l+.05],7)}},
  beads(G,c,n=22){for(let i=0;i<n;i++){const u=i/(n-1)*2-1,p=front(u*.62,1.02-(1-u*u)*1.15,.17);G.ink(i===(n>>1)?0x2a8a9a:c,HT.wood,1,.02).ball(...p,i===(n>>1)?.12:.062,1,8)}},
  coins(G,c){for(let r=0;r<2;r++)for(let i=0;i<13;i++){const u=i/12*2-1,p=front(u*(.8+r*.16),.86-(1-u*u)*(.46+r*.22),.2);G.ink(c,HT.metal,.6,.05).push().go(...p,.1,0,(i%3-1)*.12).lathe(0,0,0,[.01,0,.01,0],4).box(0,0,0,.13,.15,.025).pop()}},
  ruff(G,c){G.ink(c,HT.paper,1,.05);const n=30;for(let j=0;j<2;j++)for(let i=0;i<n;i++){const a=i/n*TAU,b=(i+1)/n*TAU,q=(t,r,y)=>[Math.cos(t)*r,1.18+j*.16+y,.05+Math.sin(t)*r*.86],k=i%2?.1:-.1;G.quad(q(a,.56,0),q(b,.56,0),q(b,1.2-j*.16,-k),q(a,1.2-j*.16,k))}},
  shells(G,c){SEW.strap(G,0x2a1a10,0x8a6a30);for(let i=0;i<9;i++){const u=.14+i*.085,p=front(-1.0+u*1.75+.14,-1.2+u*2.25,.22);G.ink(c,HT.metal,1,.02).push().go(...p,0,0,-.7).lathe(0,-.11,0,[.01,0,.045,0,.045,.16,.02,.24,.01,.24],7).pop()}},
  patches(G){[[-.95,.1,.4,0x24474a],[.9,-.3,.46,0x8a5a2a],[1.1,.45,.34,0x6a2a20],[-1.2,-.5,.4,0x5a5a3a]].forEach(([x,y,w,c],i)=>{const p=front(x,y,.05);G.ink(c,HT.cloth,.7).push().go(...p,0,x*.55,i*.3-.3).box(0,0,0,w,w*.9,.05);G.ink(0xd8c8a0,HT.plain,1);for(let j=0;j<4;j++)for(const s of[-1,1])G.box(s*w/2,(j-1.5)*w*.22,.03,.08,.02,.02);G.pop()})}
};
/** sl: colour of the sleeves when they are not the coat's own. */
const COAT={
  ziya:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x4a3c30,gap:[.55,.3]});SEW.buttons(G,0xb08a48,[0],6);SEW.fur(G,0x5a4a3c,.94)}},
  coban:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x4a3828,t:HT.felt,wide:.16});SEW.fur(G,0xa89a80,1.12);G.ink(0x5a3a20,HT.wood,1);for(let i=0;i<4;i++){const p=front(0,-.8+i*.45,.18);G.bar([p[0]-.24,p[1],p[2]],[p[0]+.24,p[1],p[2]],.05,.04,7)}}},
  degirmenci:{sl:0x8a8272,f:(G,a,b)=>{SEW.apron(G,0x9a9080,0x6a5a48);SEW.collar(G,0xa89c88,HT.cloth,.26,.6)}},
  mumcu:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x1c1410});SEW.drips(G,0xe8d8a0)}},
  nobetci:{f:(G,a,b)=>{SEW.fronts(G,b,{gap:[.02,.02],wide:.1});SEW.buttons(G,0xd8b050,[-.42,.42],6);SEW.epaulettes(G,0xd8b050,b);SEW.collar(G,0x8a2a1e,HT.cloth,.36,.6);SEW.strap(G,0x2a1a10,0xd8b050)}},
  bellek:{f:(G,a,b)=>{SEW.fronts(G,a,{under:0x6a7a7c,t:HT.cloth,gap:[.3,.26],wide:.1});SEW.lapels(G,b);SEW.tie(G,0x0e1a20);SEW.chain(G,0x9fe8ff,[-.9,.7],[.9,.7],.9,16,.02)}},
  dizge:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x3a3028,t:HT.felt});for(let i=0;i<5;i++)SEW.chain(G,[0x8a2a1e,0x24474a,0xb07a30][i%3],[-1.1+i*.16,.72-i*.05],[.5+i*.18,.7-i*.12],.34+i*.16,12,.03);SEW.collar(G,b,HT.felt,.3,.6)}},
  murettip:{sl:0x5a5650,f:(G,a,b)=>{SEW.apron(G,0x1c1a1a,0x6a5a48);SEW.collar(G,0x8a8478,HT.cloth,.24,.58);SEW.tie(G,0x7a1c16)}},
  sansur:{f:(G,a,b)=>{SEW.fronts(G,a,{under:0x8a8278,t:HT.cloth,gap:[.3,.28],wide:.1});SEW.lapels(G,0x1c1818);SEW.tie(G,b);SEW.buttons(G,0x8a1a16,[.02],3,-1.0,-.4)}},
  arici:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x6a5a3a});SEW.collar(G,b,HT.brocade,.36);SEW.buttons(G,0x4a3018,[0],6)}},
  kayikci:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x1c2824,t:HT.felt});G.ink(0x8a9a80,HT.net,.4);drape(G,[[2.1,-.5,1.6],[2.08,.1,1.2],[1.96,.5],[1.7,.86,.8],[1.24,1.14,.6],[.84,1.32,.5]],{amp:.06,fr:6,sz:.7});SEW.beads(G,0xb09a70,16)}},
  postaci:{f:(G,a,b)=>{SEW.fronts(G,b,{gap:[.02,.02],wide:.1});SEW.buttons(G,0xd8b050,[-.3,.3],6);SEW.collar(G,0x1c1614,HT.cloth,.32,.6);SEW.strap(G,0x6a4424,0xd8b050,-1);SEW.epaulettes(G,0x8a6a30,b)}},
  saatci:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x4a3a20,ut:HT.brocade,gap:[.42,.28],wide:.14});SEW.lapels(G,0x3a2c1e,.56);SEW.chain(G,0xe0b050,[-.4,-.1],[.42,-.15],.3);SEW.chain(G,0xe0b050,[-.36,.2],[.5,.05],.36);SEW.buttons(G,0xe0b050,[0],5,-.95,.3)}},
  ciltci:{sl:0x5a4438,f:(G,a,b)=>{SEW.apron(G,0x3a1c12,0x8a5a34);SEW.collar(G,0x6a3020,HT.felt,.3,.6);G.ink(0xd8c8a0,HT.plain,1);for(let i=0;i<12;i++){const p=front(-.8+i*.145,.3,.18);G.push().go(...p,0,0,i%2?.6:-.6).box(0,0,0,.02,.14,.02).pop()}}},
  hattat:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x14201e,gap:[.4,.22],wide:.34});SEW.collar(G,b,HT.brocade,.5);SEW.beads(G,0x1c1410,26)}},
  kazanci:{f:(G,a,b)=>{SEW.shawl(G,0xffffff);SEW.beads(G,0xc85a28,20)}},
  avcibasi:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x4a2a1a,t:HT.felt});SEW.fur(G,0x5a4028,1.24,.94);SEW.shells(G,0xc89a48)}},
  samdanci:{sl:0x6a5838,f:(G,a,b)=>{SEW.fronts(G,b,{gap:[.36,.26],wide:.42,under:0x3a2a14});SEW.collar(G,b,HT.brocade,.5);SEW.drips(G,0xeadfc0);SEW.chain(G,0xe0b050,[-1.0,.7],[1.0,.7],.8,18,.034)}},
  tellal:{sl:0x8a7a62,f:(G,a,b)=>{SEW.fronts(G,b,{gap:[.4,.3],wide:.4,under:0x8a7a62});SEW.buttons(G,0xe0b050,[-.62,.62],7,-1,.6,.05);SEW.collar(G,b,HT.brocade,.34)}},
  rasatci:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x3a4a54,t:HT.felt});SEW.fur(G,0x8a9aa0,1.06);SEW.strap(G,0x4a3424,0xa8a8a0)}},
  kagitci:{f:(G,a,b)=>{SEW.fronts(G,0x2a2826,{under:0xa89c88,ut:HT.paper,t:HT.cloth,wide:.12});SEW.ruff(G,0xe6dcc4);SEW.buttons(G,0x2a2826,[0],6)}},
  gecit:{f:(G,a,b)=>{SEW.shawl(G,0xa8c0d8,HT.cloth);SEW.fur(G,0xc8dcec,1.1);SEW.drips(G,0xbfe0ff)}},
  kolcu:{f:(G,a,b)=>{SEW.fronts(G,b,{gap:[.02,.02],wide:.1});SEW.buttons(G,0xc8a040,[-.34,.34],6);SEW.epaulettes(G,0xc8a040,b);SEW.collar(G,b,HT.cloth,.34,.6);SEW.strap(G,0x1c1614,0xc8a040)}},
  eskici:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x6a5a48});SEW.patches(G);SEW.fur(G,0x4a4038,.9)}},
  nisanci:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x5a5a40,t:HT.felt});SEW.shells(G,0xc89a48);SEW.collar(G,b,HT.felt,.34,.6)}},
  kahya:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x7a2018,ut:HT.brocade,gap:[.42,.28],wide:.1,t:HT.cloth});SEW.lapels(G,0x2c282c);SEW.chain(G,0xe0b050,[-.4,-.05],[.4,-.1],.3);SEW.collar(G,0x9a9284,HT.cloth,.26,.56);SEW.tie(G,0x1c1a1e)}},
  falci:{f:(G,a,b)=>{SEW.shawl(G,0xd8a0c0);SEW.coins(G,0xe0b050)}},
  ufurukcu:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x1c2a2c,gap:[.45,.26],wide:.32});SEW.beads(G,0x7a3a20,30);SEW.collar(G,b,HT.brocade,.4)}},
  ikizler:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x3a2a24,gap:[.04,.04],wide:.5});SEW.buttons(G,0xb08a48,[-.62,.62],6);SEW.collar(G,a,HT.kilim,.36)}},
  tahsildar:{f:(G,a,b)=>{SEW.fronts(G,a,{under:0x8a8478,t:HT.cloth,gap:[.34,.28],wide:.1});SEW.lapels(G,0x24201e);SEW.tie(G,0x2a3a5a);SEW.chain(G,0xc8a040,[-.5,-.2],[.5,-.24],.32)}},
  kuyumcu:{f:(G,a,b)=>{SEW.fronts(G,b,{under:0x3a1410,gap:[.5,.3],wide:.34});for(let i=0;i<4;i++)SEW.chain(G,0xe8c060,[-.6-i*.12,.9-i*.06],[.6+i*.12,.9-i*.06],.4+i*.22,16,.034);SEW.fur(G,0x4a2a20,.92)}}
};
/** The whole garment as one body for the graphics chip. */
function tailor(id,[a,b]){const R=new Geo(),c=COAT[id]||COAT.ziya;R.ink(a,HT.cloth,1.6);drape(R,TRUNK.flatMap((p,i)=>{const q=TRUNK[i+1],m=i<3?1:i<5?.8:.35;return q?[[p[0],p[1],m],[(p[0]+q[0])/2+(i>2&&i<5?.03:0),(p[1]+q[1])/2,m]]:[[p[0],p[1],.1]]}),{amp:.03,fr:9,sz:TZ});if(!/shawl/.test(c.f))R.ink(b,HT.kilim,1.3).lathe(0,1.16,.02,[.5,.06,.74,-.02,.78,.1,.66,.3,.52,.36],22);c.f(R,a,b);return R}
