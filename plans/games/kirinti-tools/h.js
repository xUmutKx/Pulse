// stand-in page: canvas from @napi-rs/canvas, the rest just enough
const {createCanvas,GlobalFonts}=require('@napi-rs/canvas'),fs=require('fs'),vm=require('vm');
const G='/home/claude/pulse/extras/src/arcade/kirinti/';
console.error(!!GlobalFonts.registerFromPath(G+'fonts/j15.woff2','J15'),!!GlobalFonts.registerFromPath(G+'fonts/j15-ext.woff2','J15x'));
module.exports=(w,h,dpr,lang,store={})=>{const L={};const on=(k,f)=>(L[k]=L[k]||[]).push(f);let raf=null,clk=0;const el={};
 const mkEl=()=>({style:{},append(){},querySelector(){return mkEl()},hidden:true,focus(){},addEventListener(){}});
 const cv=createCanvas(10,10);cv.addEventListener=on;cv.focus=()=>{};cv.setPointerCapture=()=>{};
 const doc={createElement:t=>t==='canvas'?createCanvas(1,1):mkEl(),getElementById:i=>i==='c'?cv:(el[i]=el[i]||mkEl()),addEventListener:on,hidden:false,fonts:null,documentElement:{style:{}},body:mkEl()};
 const ctx=vm.createContext({console,document:doc,innerWidth:w,innerHeight:h,devicePixelRatio:dpr,addEventListener:on,requestAnimationFrame:f=>{raf=f},setTimeout:(f,t)=>f(),performance:{now:()=>clk},getComputedStyle:()=>({}),localStorage:{getItem:k=>k in store?store[k]:null,setItem:(k,v)=>{store[k]=String(v)}},Lang:{now:lang},navigator:{},btoa,atob,escape,unescape,encodeURIComponent,decodeURIComponent,Math,JSON});ctx.window=ctx;
 const src=['art','data','save','sound','world','play','ui','main'].map(f=>fs.readFileSync(G+f+'.js','utf8').replace("'use strict';",'')).join('\n;');
 vm.runInContext(src,ctx,{filename:'game.js'});
 const P={store,ev:(k,e)=>{for(const f of L[k]||[])f({preventDefault(){},pointerId:1,...e})},run(s,dt=1/30){for(let i=0;i<s/dt;i++){clk+=dt*1000;const f=raf;raf=null;f(clk)}},x:c=>vm.runInContext(c,ctx),
  tap(x,y){P.ev('pointerdown',{type:'pointerdown',clientX:x,clientY:y});P.ev('pointerup',{type:'pointerup',clientX:x,clientY:y})},
  /** presses the button with this id */
  btn(id){const b=P.x(`(()=>{const b=UI.find(${JSON.stringify(id)});return b&&[(b.x+b.w/2)*UI.u/DPR,(b.y+b.h/2)*UI.u/DPR]})()`);if(!b)throw Error('no '+id);P.tap(...b);P.run(.1)},
  thing(x,y){const q=P.x(`[((${x})+Math.round(VX*Z)/Z)*Z/DPR,((${y})+Math.round(VY*Z)/Z)*Z/DPR]`);P.tap(...q)},
  shot(f){fs.writeFileSync(f,cv.toBuffer('image/png'))},cv};return P};
