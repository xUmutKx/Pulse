/* Reckons once how light lies in the house and writes ../light.bin: node light.js */
const R=require('./rig.js'),X=R.load(['core','gl','map'],'House,Shape');X.House.build();const f=X.House.light();require('fs').writeFileSync(require('path').join(__dirname,'../light.bin'),Buffer.from(f.data));console.log(f.w,f.h,f.data.length);
