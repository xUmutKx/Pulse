const W=1280,H=720,R=require('./rig.cjs')(W,H,['core','mats','vox','mesh','phys','sim','gl','view','fx','build','tools','cars','hero','bots','maps','game']);const k=process.argv[2];
R.run(`const gfx=new Gfx(null,{gl:GLX});gfx.size(RW,RH);const G=new Game(gfx,NOFX,{map:'${k==='d'?'yard':'street'}',tools:TOOLS.map(q=>q.id)});for(const q of G.load());G.tool=TOOL.rocket;G.hero.god=true;const C={x:0,y:0,run:false,jump:false,crouch:false,fire:false,fireHit:false,alt:false,altHit:false};const go=(n,c={})=>{for(let i=0;i<n;i++)G.tick(1/60,{...C,...c})};go(20);const cam=(e,to,fov)=>{const d=to.map((v,i)=>v-e[i]);G.shot={e,yaw:Math.atan2(d[0],-d[2]),pitch:Math.atan2(d[1],Math.hypot(d[0],d[2])),fov:fov||1.1};for(let i=0;i<6;i++)G.frame(.016)};`);
const S={a:`for(let i=0;i<4;i++)for(const z of[100,178])G.sim.blast(272+i*26,24,z,1.1);for(const z of[120,150])G.sim.blast(262,24,z,1.1),G.sim.blast(357,24,z,1.1);go(8);for(let i=0;i<3;i++)for(let j=0;j<3;j++)G.sim.blast(290+i*26,24,120+j*22,1.2);go(95);cam([222,46,236],[300,62,150],1.15);console.log(G.sim.p.list.length)`,
b:`G.sim.blast(300,60,180,1.1);G.sim.blast(330,90,180,.9);go(7);cam([232,34,226],[310,62,160],1.15);`,
c:`go(5);cam([30,120,330],[240,40,150]);`,
d:`G.sim.blast(300,24,76,1.3);G.sim.blast(300,22,84,1);go(50);cam([215,50,240],[300,58,90],1.1);`};
R.run(S[k]);R.shot('/tmp/w/p_'+k+'.png');
