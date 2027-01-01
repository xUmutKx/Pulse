const {JSDOM}=require('jsdom'),fs=require('fs');const SRC=fs.readFileSync('/tmp/_pad.js','utf8');
function mk(id,html){const d=new JSDOM('<body>'+html+'</body>',{url:'https://x.io/Pulse/'+id+'/',runScripts:'outside-only'});const w=d.window;w.innerWidth=800;w.innerHeight=600;
 const P=w.Element.prototype;const rc=e=>{const a=(e.getAttribute&&e.getAttribute('data-r'));if(a){const[x,y,W,H]=a.split(',').map(Number);return{left:x,top:y,width:W,height:H,right:x+W,bottom:y+H}}return{left:0,top:0,width:0,height:0,right:0,bottom:0}};P.getBoundingClientRect=function(){return rc(this)};P.getClientRects=function(){return[1]};P.scrollIntoView=()=>{};P.setPointerCapture=()=>{throw Error('native')};
 w.document.elementFromPoint=(x,y)=>{let b=null;for(const e of w.document.querySelectorAll('[data-r]')){if(e.closest('[hidden]'))continue;const r=rc(e);if(x>=r.left&&x<=r.right&&y>=r.top&&y<=r.bottom)b=e}return b||w.document.body};
 w.PointerEvent=class extends w.MouseEvent{constructor(t,o){super(t,o);this.pointerId=o.pointerId;this.pointerType=o.pointerType}};
 const pad={connected:true,timestamp:1,axes:[0,0,0,0],buttons:Array.from({length:17},()=>({pressed:false,value:0}))};w.navigator.getGamepads=()=>[pad];w.requestAnimationFrame=()=>0;let n=1000;Object.defineProperty(w.performance,'now',{value:()=>n});
 w.eval(SRC.replaceAll('!e.isTrusted||',''));const log=[];for(const k of['keydown','keyup'])w.addEventListener(k,e=>log.push(k[3]+':'+e.code));
 return{w,pad,log,step(k=1){for(let i=0;i<k;i++){n+=16;w.Pad.step(n,.016)}},btn(i,v){pad.buttons[i]={pressed:!!v,value:v?1:0}},q:s=>w.document.querySelector(s)}}
const ok=(n,c,x)=>{console.log(c?'ok  ':'FAIL',n,c?'':JSON.stringify(x));if(!c)process.exitCode=1};

{const g=mk('katmer','<div data-r="0,0,800,600"><button id="a" data-r="100,300,200,50"></button><button id="b" data-r="400,300,200,50"></button></div>');const c=[];for(const i of'ab')g.q('#'+i).onclick=()=>c.push(i);
const tap=code=>{for(const t of['keydown','keyup']){const e=new g.w.KeyboardEvent(t,{code,key:code,bubbles:true,cancelable:true});g.w.document.body.dispatchEvent(e)}g.step(3)};
tap('ArrowRight');tap('ArrowLeft');tap('ArrowLeft');tap('Enter');tap('ArrowRight');tap('Enter');ok('quick taps of the keys',c.join()==='a,b',c)}