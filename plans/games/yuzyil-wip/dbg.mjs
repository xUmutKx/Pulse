import {launch,page} from './lib.mjs';
const t0=Date.now(),L=(...a)=>console.log(((Date.now()-t0)/1000).toFixed(1),...a);
const b=await launch();L('launched');const p=await page(b,{w:640,h:360,init:'window.HALT=1'});L('page');
L(await p.evaluate(()=>{const g=Gfx.r.getContext(),e=g.getExtension('WEBGL_debug_renderer_info');return g.getParameter(e.UNMASKED_RENDERER_WEBGL)}));
await p.evaluate(()=>{Keep.set.q=0;Gfx.quality();Title.stop()});L('title stop');
L(await p.evaluate(async()=>{const T=[performance.now()];G.mode='solo';G.me=0;const o=Room.prototype.env;Keep.d.seed=7;Main.start(0,0,0);await new Promise((ok,no)=>{const T=performance.now(),f=()=>G.rooms[0]&&G.rooms[1]&&!UI.busy?ok():performance.now()-T>15000?no(Error("slow")):setTimeout(f,30);f()});T.push(performance.now());for(let i=0;i<10;i++)Main.step(.04,1,1);T.push(performance.now());Main.step(.02,1);Gfx.r.getContext().finish();T.push(performance.now());Main.step(.02,1);Gfx.r.getContext().finish();T.push(performance.now());return T.map(x=>Math.round(x-T[0])).join(' ')}));
L(p.errs.slice(0,5).join('\n'));await p.screenshot({path:'/tmp/s/dbg.png'});L('shot');await b.close();
