import {launch,page} from './lib.mjs';
const t0=Date.now(),L=(...a)=>console.log(((Date.now()-t0)/1000).toFixed(1),...a);
const b=await launch();const p=await page(b,{w:640,h:360,init:'window.HALT=1'});p.on('console',m=>L(m.text().slice(0,300)));
await p.evaluate(()=>{Keep.set.q=0;Gfx.quality();Title.stop();for(const[o,k]of[[Room.prototype,'env'],[Room.prototype,'rect'],[Room.prototype,'ruin'],[Room.prototype,'mount'],[window,'melt'],[G,'mount'],[G,'look'],[PUZ.fuse,'now'],[PUZ.fuse,'then'],[P,'shelf']]){const f=o[k]||eval(k);if(!o[k])continue;o[k]=function(...a){console.log('> '+k);const r=f.apply(this,a);console.log('< '+k);return r}}});
p.evaluate(()=>{G.mode='solo';G.me=0;Keep.d.seed=7;Main.start(0,0,0)}).catch(()=>{});
await new Promise(r=>setTimeout(r,14000));L(p.errs.slice(0,5).join('\n'));process.exit()
