const fs=require('fs'),path=require('path'),{JSDOM,VirtualConsole}=require('jsdom'),{createCanvas,GlobalFonts,Path2D}=require('@napi-rs/canvas');
const SRC='/home/claude/pulse/extras/src/arcade';for(const f of['Bold','Regular'])GlobalFonts.registerFromPath('/usr/share/fonts/truetype/liberation/LiberationSans-'+f+'.ttf','Roboto');
module.exports=async(o={})=>{const W=o.w||390,H=o.h||844,errs=[],vc=new VirtualConsole();vc.on('jsdomError',e=>{if(!/Not implemented/.test(e.message))errs.push(e.detail?.stack||e.message)});vc.on('error',(...a)=>errs.push(a.join(' ')));vc.on('log',(...a)=>console.log(...a));
 const html=fs.readFileSync(SRC+'/heybe/index.html','utf8').replace(/<script src="([^"]+)"><\/script>/g,(m,f)=>'<script>\n'+fs.readFileSync(path.join(SRC,'heybe',f),'utf8')+'\n//# sourceURL='+f+'\n</script>');
 let now=0;const raf=[];const real=new WeakMap(),R=c=>{let r=real.get(c);if(!r){r=createCanvas(300,150);real.set(c,r)}return r};
 const dom=new JSDOM(html,{url:'https://x.test/heybe/index.html?lang='+(o.lang||'en'),runScripts:'dangerously',pretendToBeVisual:true,virtualConsole:vc,beforeParse(w){w.innerWidth=W;w.innerHeight=H;w.devicePixelRatio=o.d||1;w.matchMedia=()=>({matches:o.touch!==false});w.Path2D=Path2D;for(const k in o.store||{})w.localStorage.setItem(k,o.store[k]);
  for(const k of['width','height'])Object.defineProperty(w.HTMLCanvasElement.prototype,k,{get(){return R(this)[k]},set(v){R(this)[k]=Math.max(1,v|0)}});
  w.HTMLCanvasElement.prototype.getContext=function(){const r=R(this),c=r.getContext('2d');if(!c._p){c._p=1;const di=c.drawImage.bind(c);c.drawImage=(i,...a)=>di(real.get(i)||i,...a);const cp=c.createPattern.bind(c);c.createPattern=(i,m)=>cp(real.get(i)||i,m)}return c};
  w.performance.now=()=>now;w.requestAnimationFrame=f=>{raf.push(f);return 1};w.HTMLElement.prototype.setPointerCapture=()=>{};w.PointerEvent=class extends w.MouseEvent{constructor(t,i){super(t,i);this.i=i}get pointerId(){return this.i.pointerId||1}get pointerType(){return'touch'}};
  const gb=w.Element.prototype.getBoundingClientRect}});
 const w=dom.window,ev=s=>w.eval(s),p={w,errs,ev,step(n=1,dt=1/60){for(let i=0;i<n;i++){now+=dt*1000;const l=raf.splice(0);for(const f of l)f(now)}},tick:ms=>new Promise(r=>setTimeout(r,ms)),
  P(t,x,y,id=1){w.document.getElementById('c').dispatchEvent(new w.PointerEvent(t,{bubbles:true,cancelable:true,clientX:x,clientY:y,pointerId:id}))},
  drag(a,b,c,d){p.P('pointerdown',a,b);for(let i=1;i<=5;i++){p.P('pointermove',a+(c-a)*i/5,b+(d-b)*i/5);p.step()}p.P('pointerup',c,d);p.step(2)},
  click(s){const e=w.document.querySelector(s);if(!e)throw Error('no '+s);e.click();p.step(2)},shot(f){fs.writeFileSync(f,R(w.document.getElementById('c')).toBuffer(/jpg$/.test(f)?'image/jpeg':'image/png',90))},R,createCanvas};
 await p.tick(60);p.step(3);return p};
