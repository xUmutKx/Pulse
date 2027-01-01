// node harness: runs a game page's scripts on a real skia canvas. usage: const G=await boot('ilmek',{w,h,d,tr})
const fs=require('fs'),vm=require('vm'),path=require('path');const C=require('@napi-rs/canvas');
const A='/home/claude/pulse/extras/src/arcade/';
for(const[f,n]of[['ilmek','Ilmek'],['kibrita','KibritA'],['kibritb','KibritB']])C.GlobalFonts.registerFromPath(__dirname+'/'+f+'.ttf',n);
exports.C=C;
exports.boot=(id,o={})=>{const w=o.w||390,h=o.h||780,d=o.d||1,L={};const cv=C.createCanvas(10,10);const store=o.store||{};let raf=null,T=0;
 const el=()=>({style:{},classList:{add(){},toggle(){}},append(){},addEventListener(){},remove(){},setAttribute(){},hidden:false});
 cv.addEventListener=()=>{};cv.setPointerCapture=()=>{};cv.style={};
 const els={cv};const win={innerWidth:w,innerHeight:h,devicePixelRatio:d,Path2D:C.Path2D,navigator:{language:o.tr?'tr-TR':'en-GB'},console,Math:Object.create(Math),performance:{now:()=>T},requestAnimationFrame:f=>{raf=f},getComputedStyle:()=>({}),setTimeout:(f)=>{f()},setInterval(){},
  localStorage:{getItem:k=>k in store?store[k]:null,setItem:(k,v)=>{store[k]=String(v)}},addEventListener:(n,f)=>{(L[n]=L[n]||[]).push(f)},
  document:{getElementById:i=>els[i]||(els[i]=el()),createElement:n=>n==='canvas'?C.createCanvas(10,10):el(),body:el(),addEventListener(){},hidden:false,fonts:{load:async()=>{}}}};
 for(const n of Object.getOwnPropertyNames(Math))win.Math[n]=Math[n];if(o.seed){let s=o.seed;win.Math.random=()=>{s=(s*1664525+1013904223)>>>0;return s/4294967296}}
 win.window=win;const cx=vm.createContext(win);const html=fs.readFileSync(A+id+'/index.html','utf8');let src='';for(const m of html.matchAll(/<script src="([^"]+)"/g)){if(m[1].startsWith('../'))continue;src+='\n'+fs.readFileSync(A+id+'/'+m[1],'utf8')}
 src+='\n;window.__={K,ev:s=>eval(s)}';vm.runInContext(src,cx,{filename:id});
 const G=win.__;G.win=win;G.store=store;G.cv=cv;G.run=(sec,dt=1/30)=>{for(let t=0;t<sec;t+=dt){T+=dt*1000;const f=raf;raf=null;if(f)f(T)}};
 G.tap=(x,y)=>{G.K.down(x,y,1);T+=40;G.K.up(x,y,1)};const real=G.K.paint;G.fast=()=>{G.K.paint=()=>{}};G.hit=id=>{real();const h=G.K.hot.find(q=>q.id===id);if(!h)throw Error('no spot '+id+' in '+G.K.hot.map(q=>q.id));G.tap(h.x+h.w/2,h.y+h.h/2)};
 G.drag=(a,b,c,e)=>{G.K.down(a,b,1);for(let i=1;i<=6;i++){T+=16;G.K.move(a+(c-a)*i/6,b+(e-b)*i/6,1)}G.run(.1);G.K.up(c,e,1)};
 G.key=(k)=>{for(const f of L.keydown||[])f({key:k,preventDefault(){}});for(const f of L.keyup||[])f({key:k})};
 G.size=(W,H,D)=>{win.innerWidth=W;win.innerHeight=H;if(D)win.devicePixelRatio=D;for(const f of L.resize)f()};
 G.shot=(f,q)=>{real();fs.writeFileSync(f,f.endsWith('png')?cv.toBuffer('image/png'):cv.toBuffer('image/jpeg',q||88))};
 return new Promise(r=>setImmediate(()=>setImmediate(()=>{G.run(.1);r(G)})))};
