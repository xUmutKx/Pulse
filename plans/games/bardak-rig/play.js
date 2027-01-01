/* the page in a stand-in: jsdom + a real canvas; layout numbers are given by hand */
const {JSDOM}=require('jsdom'),nc=require('@napi-rs/canvas'),fs=require('fs');const D='/home/claude/pulse/extras/src/arcade/';
nc.GlobalFonts.registerFromPath('/home/claude/rig/cay.ttf','Cay');
module.exports=async function(o={}){const html=fs.readFileSync(D+'bardak/index.html','utf8'),W=o.w||390,H=o.h||844,land=W>H&&W>=640,rw=land?W-Math.max(300,Math.min(430,W*.37)):W,rh=land?H:H-Math.max(210,H*.43);
 const errs=[];const{VirtualConsole}=require('jsdom');const vc=new VirtualConsole();vc.on('jsdomError',e=>errs.push(String(e.detail||e)));vc.on('error',(...a)=>errs.push(a.join(' ')));
 const dom=new JSDOM(html.replace(/<script src=.*?<\/script>/g,''),{runScripts:'outside-only',pretendToBeVisual:false,url:'https://x.test/bardak/?lang='+(o.lang||'en'),virtualConsole:vc}),w=dom.window;
 Object.defineProperty(w.document,'hidden',{get:()=>false});w.innerWidth=W;w.innerHeight=H;w.devicePixelRatio=o.dpr||1;w.matchMedia=()=>({matches:!!o.touch});w.Path2D=nc.Path2D;
 const cvs=new WeakMap();const real=e=>{let c=cvs.get(e);if(!c){c=nc.createCanvas(e.width||1,e.height||1);cvs.set(e,c)}if(c.width!==e.width||c.height!==e.height){c.width=e.width;c.height=e.height}return c};
 const P=w.HTMLCanvasElement.prototype;const ow=Object.getOwnPropertyDescriptor(P,'width'),oh=Object.getOwnPropertyDescriptor(P,'height');
 Object.defineProperty(P,'width',{get(){return ow.get.call(this)},set(v){ow.set.call(this,Math.floor(v));const c=cvs.get(this);if(c)c.width=Math.floor(v)}});Object.defineProperty(P,'height',{get(){return oh.get.call(this)},set(v){oh.set.call(this,Math.floor(v));const c=cvs.get(this);if(c)c.height=Math.floor(v)}});
 P.getContext=function(){const c=real(this),x=c.getContext('2d');if(!x._w){x._w=1;const di=x.drawImage.bind(x),cp=x.createPattern.bind(x);x.drawImage=(e,...a)=>di(e instanceof w.HTMLCanvasElement?real(e):e,...a);x.createPattern=(e,r)=>cp(e instanceof w.HTMLCanvasElement?real(e):e,r)}return x};P.toDataURL=P.toBlob=()=>{throw Error('no')};
 w.Element.prototype.getBoundingClientRect=function(){if(this.id==='cv'||this.id==='room'){const t=w.document.body.classList.contains('t');return{left:0,top:0,x:0,y:0,width:t?W:rw,height:t?H:rh,right:rw,bottom:rh}}return{left:10,top:10,x:10,y:10,width:this.id==='logo'?Math.min(620,W*.94):100,height:50,right:110,bottom:60}};
 let now=1e6,wall=Date.now(),raf=[];w.performance.now=()=>now;w.Date.now=()=>wall;w.requestAnimationFrame=f=>{raf.push(f)};if(o.save)for(const k in o.save)w.localStorage.setItem(k,o.save[k]);
 const src=['_lang.js','bardak/data.js','bardak/core.js','bardak/art.js','_plus.js','_guide.js','bardak/room.js','bardak/game.js','bardak/guide.js'].map(f=>fs.readFileSync(D+f,'utf8')).join('\n;');
 w.eval(src+`;window.__={Art,get S(){return S},Brew,Luck,Room,Guest,Plus,Guide,pour,press,start,title,menu,shop,hire,take,offered,UPS,save,check,cost,base,get page(){return page},get playing(){return playing},set tab(v){tab=v}}`);
 await new Promise(r=>setTimeout(r,30));
 const api={w,errs,g:w.__,canvas:()=>real(w.document.getElementById('cv')),el:id=>w.document.getElementById(id),real,run(sec,f,step=.034){const n=Math.round(sec/step);for(let i=0;i<n;i++){now+=step*1000;wall+=step*1000;const l=raf;raf=[];l.forEach(q=>q(now));if(f)f(i)}},skip(sec){wall+=sec*1000},W:rw,H:rh};return api};
