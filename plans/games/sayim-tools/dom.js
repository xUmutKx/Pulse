const {JSDOM,VirtualConsole}=require('jsdom'),{createCanvas}=require('@napi-rs/canvas'),fs=require('fs');
const vc=new VirtualConsole();let errs=[];vc.on('jsdomError',e=>{errs.push(e.message+' '+(e.detail&&e.detail.stack||'').slice(0,300))});vc.on('error',e=>errs.push(String(e)));
const S=Symbol();const real=e=>e&&e[S]?e[S]:e;
const dom=new JSDOM(fs.readFileSync('/home/claude/pulse/extras/src/arcade/sayim/index.html','utf8'),{url:'file:///home/claude/pulse/extras/src/arcade/sayim/index.html',runScripts:'dangerously',resources:'usable',pretendToBeVisual:true,virtualConsole:vc,beforeParse(w){
 w.innerWidth=+process.argv[2]||390;w.innerHeight=+process.argv[3]||800;Object.defineProperty(w.navigator,'language',{value:process.env.L||'en-GB',configurable:true});w.matchMedia=()=>({matches:true});
 const st={};Object.defineProperty(w,'localStorage',{value:{getItem:k=>k in st?st[k]:null,setItem:(k,v)=>{st[k]=String(v)},removeItem:k=>{delete st[k]}}});w._st=st;if(process.env.L==='tr')st['pulse.lang']='tr';
 w.requestAnimationFrame=f=>{w._raf=f;return 1};
 const P=w.HTMLCanvasElement.prototype;P.getContext=function(){const W=this.width||1,H=this.height||1;if(!this[S]||this[S].width!==W||this[S].height!==H)this[S]=createCanvas(W,H),this._c=null;if(this._c)return this._c;const g=this[S].getContext('2d'),d=g.drawImage.bind(g),cp=g.createPattern.bind(g);g.drawImage=(i,...a)=>d(real(i),...a);g.createPattern=(i,r)=>cp(real(i),r);return this._c=g};P.setPointerCapture=()=>{}}});
const w=dom.window,$=s=>w.document.querySelector(s);const E=s=>w.eval(s);
const click=s=>{const e=typeof s==='string'?$(s):s;if(!e)throw Error('no '+s);e.dispatchEvent(new w.MouseEvent('click',{bubbles:true}))};
let now=0;const wait=ms=>new Promise(r=>setTimeout(r,ms));const run=(sec,f)=>{for(let i=0;i<sec*30;i++){now+=33.3;const r=w._raf;r(now);if(f&&f())return true}return false};
const ok=(n,v)=>console.log((v?'ok   ':'FAIL ')+n);
(async()=>{await wait(900);ok('title',!!$('#tr .y'));console.log($('#ti').textContent);click('#tr .y');ok('hud',!$('#hud').hidden);run(1);await wait(900);run(.1);ok('guide up',!!$('#gd'));console.log('  guide:',$('#gd')&&$('#gd').textContent);
 E('G.p.x=16.5;G.p.y=12.5;path=[]');run(4);await wait(300);E('sx=1');run(.9);await wait(500);E('sx=0');run(1);ok('counted',E('G.counted'));for(let i=0;i<8;i++){await wait(350);const b=$('#gd .gd-y');if(b){console.log('  guide:',$('#gd').textContent.slice(0,70));click(b)}}
 ok('guide over',!$('#gd'));console.log('  clk:',$('#clk').textContent,'| st:',$('#st').textContent);
 run(20);E('go(10.5,15.5)');ok('spoon',run(12,()=>E("has('spoon')")));
 E("give('file')");run(.3);click('#low .s');ok('bag open',!$('#pg').hidden);click('[data-a=make]:not([disabled])');ok('digger',E("has('digger')"));click('[data-a=shut]');
 E('goal=null;go(39.5,15.5)');ok('tool box',run(20,()=>!$('#pg').hidden));const n=w.document.querySelectorAll('[data-a=take]').length;click('[data-a=take]');ok('took',w.document.querySelectorAll('[data-a=take]').length===n-1);click('[data-a=shut]');
 E('talk(G.men[0])');ok('talk',$('#pg').textContent.includes(E('tt(FOLK[0].n)')));console.log('  ',$('#pg').textContent);click('[data-a=shut]');
 click('#pa');ok('pause',!!$('#pr'));console.log('  ',$('#pr').textContent);click('#pr [data-plus]');ok('goals',!!w.document.getElementById('plx'));w.document.querySelector('#plx [data-x],#plx header button').dispatchEvent(new w.MouseEvent('click',{bubbles:true}));click('[data-a=title]');ok('resume offered',$('#tr .y').dataset.a==='on');click('#tr .y');ok('kept',E("has('digger')"));
 E("taken('x')");ok('taken page',!$('#pg').hidden);click('[data-a=shut]');
 E("G.p.x=15.5;G.p.y=1.95;path=[];sy=-1;G.dmg[key(15,2)]=100;");run(1);ok('end page',!!$('#ec'));console.log('  ',$('#pg').textContent);click('[data-a=new]');run(.5);ok('again',E('G.day')===1);
 console.log('errors',errs.length,errs.slice(0,4).join('\n'));fs.writeFileSync('/home/claude/t/dom.png',$('#cv')[S].toBuffer('image/png'));process.exit()})().catch(e=>{console.log('CRASH',e.stack,errs.slice(0,5).join('\n'));process.exit(1)});
