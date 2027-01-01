// the whole page without a browser: node page.js  (env LANGG, VW, VH, DIR)
const {JSDOM,VirtualConsole}=require('jsdom'),fs=require('fs'),path=require('path'),GL=require('gl'),{PNG}=require('pngjs');
const D=require('path').resolve(__dirname,'..')+'/',VW=+(process.env.VW||844),VH=+(process.env.VH||390);
const errs=[];const vc=new VirtualConsole();vc.on('jsdomError',e=>{if(!/Not implemented/.test(e.message)){errs.push(e.message);console.log('ERR',e.message,(e.detail&&e.detail.stack||'').split('\n').slice(0,4).join('|'))}});vc.on('log',(...a)=>console.log(...a));vc.on('error',(...a)=>{errs.push(a.join(' '));console.log('CERR',...a)});
const html=fs.readFileSync(D+'index.html','utf8');const scripts=[...html.matchAll(/<script src="([^"]+)"/g)].map(m=>m[1]);
const dom=new JSDOM(html.replace(/<script[^>]*><\/script>/g,''),{url:'https://x.test/avuc/index.html',runScripts:'outside-only',pretendToBeVisual:false,virtualConsole:vc});const w=dom.window;
const ctx=GL(VW,VH,{stencil:true,preserveDrawingBuffer:true});
Object.defineProperty(w.document,'hidden',{get:()=>false});w.innerWidth=VW;w.innerHeight=VH;w.devicePixelRatio=1;
const c2=()=>new Proxy({},{get:(o,k)=>k in o?o[k]:k==='measureText'?s=>({width:s.length*10}):k==='createImageData'?(a,b)=>({data:new Uint8ClampedArray(a*b*4)}):()=>{},set:(o,k,v)=>{o[k]=v;return true}});
w.HTMLCanvasElement.prototype.getContext=function(k){return k==='webgl'?ctx:k==='2d'?(this._c||(this._c=c2())):null};
w.HTMLCanvasElement.prototype.setPointerCapture=()=>{};
for(const k of['Float32Array','Uint8Array','Uint16Array','Int16Array','Int32Array','Int8Array','Uint32Array','Uint8ClampedArray','ArrayBuffer','DataView'])w[k]=global[k];w.TextEncoder=TextEncoder;w.TextDecoder=TextDecoder;w.Blob.prototype.text=w.Blob.prototype.text;
Object.defineProperty(w.navigator,'language',{value:process.env.LANGG||'en',configurable:true});
if(process.env.LANGG)w.localStorage.setItem('pulse.lang',process.env.LANGG);
if(!process.env.GUIDE)w.localStorage.setItem('pulse.avuc.guide','{"v":1,"seen":{"hand":1,"foot":1,"pray":1}}');let raf=[];w.requestAnimationFrame=f=>{raf.push(f);return raf.length};let clock=1000;w.performance.now=()=>process.env.REAL?require('perf_hooks').performance.now():clock;
const src=scripts.map(s=>fs.readFileSync(path.resolve(D,s),'utf8').replace(/^'use strict';/m,'')).join('\n;\n');
w.eval(src+`\n;window.__e=s=>eval(s);`);
const P={w,errs,ctx,e:s=>w.__e(s),async run(ms,step=50){const end=clock+ms;while(clock<end){clock+=step;const q=raf;raf=[];for(const f of q)f(clock);await new Promise(r=>setImmediate(r))}},
 async wait(ms){await new Promise(r=>setTimeout(r,ms));await P.run(200)},
 click(s){const b=typeof s==='string'?w.document.querySelector(s):s;if(!b)throw Error('no '+s);b.dispatchEvent(new w.MouseEvent('click',{bubbles:true}))},
 pt(type,x,y,id=1,o={}){const ev=new w.MouseEvent(type,{bubbles:true,clientX:x,clientY:y,button:o.button||0,cancelable:true});ev.pointerId=id;Object.defineProperty(ev,'pointerId',{value:id});Object.defineProperty(ev,'pointerType',{value:o.mouse?'mouse':'touch'});(o.at?w.document.querySelector(o.at):w.document.querySelector('#cv')).dispatchEvent(ev)},
 key(code,up){w.dispatchEvent(new w.KeyboardEvent(up?'keyup':'keydown',{code,bubbles:true}))},
 shot(f){const b=new Uint8Array(VW*VH*4);ctx.readPixels(0,0,VW,VH,ctx.RGBA,ctx.UNSIGNED_BYTE,b);const o=new PNG({width:VW,height:VH});for(let y=0;y<VH;y++)for(let x=0;x<VW;x++){const i=((VH-1-y)*VW+x)*4,j=(y*VW+x)*4;o.data[j]=b[i];o.data[j+1]=b[i+1];o.data[j+2]=b[i+2];o.data[j+3]=255}fs.writeFileSync(f,PNG.sync.write(o))}};
module.exports=P;
