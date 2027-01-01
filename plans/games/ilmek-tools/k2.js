const{boot}=require('./run.js');(async()=>{const G=await boot('kibrit',{w:390,h:780,d:2,seed:7,tr:1});const E=G.ev;G.hit('play');G.shot('a1.png');G.hit('go');G.run(1);
const go=(G,n,mid)=>{for(let r=0;r<n;r++){const l=G.ev('Rules.think(D,0,.1).map(([c,l])=>[c.u,l])');for(const[u,q]of l){G.hit('c'+u);G.run(.3);if(mid&&r===n-1)G.shot(mid);G.hit('st'+q);G.run(.3)}G.hit('burn');for(let i=0;i<40&&G.ev('phase')==='show';i++)G.run(.5)}};
go(G,6,'a2.png');G.run(2);E('res=1;page="end"');G.shot('a3.png');G.hit('go');G.shot('a4.png');G.hit('g1');G.shot('a5.png');G.hit('d3');G.run(.1);G.shot('a6.png');G.hit('deck');G.hit('d2');G.shot('a7.png');G.hit('go');
E('store.step=2');G.hit('play');G.hit('go');go(G,6);E('res=1;page="end"');G.hit('go');G.hit('g0');G.hit('d0');G.shot('a8.png');
const L=await boot('kibrit',{w:844,h:390,d:2,seed:9});L.hit('play');L.hit('go');L.run(1);go(L,4,'b1.png');L.shot('b2.png');L.ev('view="title";page="deck"');L.shot('b3.png');
const M=await boot('kibrit',{w:1280,h:720,d:1,seed:4});M.hit('play');M.hit('go');go(M,5);M.shot('b4.png');
// drag a label by hand
const c=M.ev('D.p[0].hand[0].u'),h=M.K.hot.find(q=>q.id==='c'+c);const before=M.ev('plan.length');M.drag(h.x+20,h.y+20,M.ev('V.bx+V.cw*1.5'),M.ev('V.bot-40'));console.log('drag',before,M.ev('plan.length'),M.ev('JSON.stringify(tip)'));
// keys only
const Q=await boot('kibrit',{w:390,h:780,seed:3});for(const k of['Enter','Enter'])Q.key(k),Q.run(.1);console.log(Q.ev('view+page'));
})().catch(e=>console.error(e.stack.slice(0,1500)))
