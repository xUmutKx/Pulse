/* node promo.js : five 1280x720 pictures of the game's own room, without lettering */
const mk=require('./play.js'),nc=require('@napi-rs/canvas'),fs=require('fs');(async()=>{const out=process.argv[2]||'.';
const base={v:1,last:Date.now(),n:10,all:9e9,hand:1,taps:0,u:{},g:0,met:{},best:0,x:{},laid:0,snd:0};
const shot=async(n,h,day,o={})=>{const a=await mk({w:900,h:760,dpr:2,save:{bardak:JSON.stringify({...base,h})}}),R=a.g.Room,B=a.g.Brew,draw=R.draw;R.draw=()=>{};const v=o.v??68;B.v=v;a.run(o.t||8,()=>{B.v=v});R.lvl=o.lvl??.74;if(o.who){R.who=o.who;R.hide=o.who==='cat'}R.day=day;a.g.S.laid=o.laid||0;a.run(1.6,()=>{B.v=v;if(o.pour){R.hold=1;R.pour=.2}});if(o.tap){R.tap('+384',1);R.float[0].x=520;a.run(.25,()=>{B.v=v})}R.lvl=o.lvl??.74;if(o.pour)R.pour=.2;if(o.moon)R.moon=3;R.draw=draw;B.v=v;R.draw();
 const c=nc.createCanvas(1280,720),x=c.getContext('2d'),y=(o.y??150)*2;x.drawImage(a.canvas(),0,y,1800,1012,0,0,1280,720);fs.writeFileSync(out+'/'+n+'.jpg',c.toBuffer('image/jpeg',80));return a};
await shot(1,[9,3,9,3,14,12,3,2],20,{pour:1,tap:1,t:9,y:128});
await shot(2,[7,2,10,2,12,12,4,3],250,{t:6.500,y:92,moon:0});
await shot(3,[5,1,8,2,8,0,1,1],30,{who:'star',v:60,y:150,t:4});
const a=await shot(4,[0,0,0,0,0,0,0,0],30,{v:40,lvl:.4,pour:1,y:170});
/* the regulars, all at one table */
const e=a.w.document.createElement('canvas');e.width=1280;e.height=720;const x=e.getContext('2d'),A=a.g.Art;A.use(x);A.forget();x.fillStyle='#1d6166';x.fillRect(0,0,1280,720);x.save();x.translate(640,760);x.fillStyle='#17555a';for(let i=0;i<40;i+=2){const p=Math.PI+i/40*Math.PI,q=p+Math.PI/40;x.beginPath();x.moveTo(0,0);x.lineTo(Math.cos(p)*1200,Math.sin(p)*1200);x.lineTo(Math.cos(q)*1200,Math.sin(q)*1200);x.fill()}x.restore();
['lost','post','cap','cat','teach','star'].forEach((w,i)=>A.at(130+i*206,520+(i%2)*6,1.620,A.WHO[w]));
x.save();x.translate(0,-88);x.scale(1280/900,1);A.ink('M-20 600C160 584 740 584 920 600L920 900L-20 900Z',A.RED,{lw:4,sh:'M-20 690L920 690L920 900L-20 900Z',sk:1,sa:.34});x.restore();for(let i=0;i<20;i++)A.at(i*70-10,690,1.400,()=>{A.ink('M0 -15l15 15l-15 15l-15 -15Z',i%2?A.GOLD:A.CREAM,{lw:1.800});A.circ(0,0,4,i%2?A.TEAL:A.RED,{lw:1.200})});
['lost','post','cap','cat','teach','star'].forEach((w,i)=>A.at(130+i*206,628,.42,()=>{A.saucer();A.glass(w==='cat'?.2:.8,A.brew([30,60,70,68,72,50][i]),0,i,0)}));A.grain(1280,720);fs.writeFileSync(out+'/5.jpg',a.real(e).toBuffer('image/jpeg',80));process.exit()})()
