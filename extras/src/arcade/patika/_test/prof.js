const P=require('./load.js')();for(const id of[0,23,31,55]){const t=performance.now();P.makeTrail(id,null);console.log(id,(performance.now()-t).toFixed(0)+'ms')}
