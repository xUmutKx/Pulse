/* rides trails with the pilot: node run.js [from] [to] */
const P=require('./load.js')();const a=+process.argv[2]||0,b=+process.argv[3]||56;
for(let id=a;id<b;id++){const t0=Date.now(),W=P.makeTrail(id,null),tg=Date.now()-t0;const r=P.makeRider(W,P.BIKES[0],1);let t=0,cr={},gate=2,last=0,stuck=0,mi=0;
  while(t<400&&r.i<W.L){r.step(P.pilot(r),1/60);t+=1/60;if(r.i>mi){mi=r.i;last=t}if(t-last>9){r.fall('stuck');last=t}if(r.down){cr[r.why+'@'+r.i]=1;for(const g of W.gates)if(g<=mi)gate=Math.max(gate,g);const n=Object.keys(cr).length;if(n>12)break;r.place(Math.min(W.L-2,Math.max(gate,mi+ (0)+4)),3);mi=r.i;last=t}r.ev.length=0}
  console.log(id,W.M.k,'L',W.L,'drop',(W.H[0]-W.H[W.L]).toFixed(0),'grid',W.nx+'x'+W.nz,'ms',tg,'t',t.toFixed(0),'bells',W.bellTry.length,W.bells.length,'gates',W.gates.length,'feat',W.note.map(n=>n[1][0]+n[1][1]).join(' '),'decks',W.decks.length,'CR',JSON.stringify(cr),r.i>=W.L?'':'UNFINISHED@'+r.i)}
