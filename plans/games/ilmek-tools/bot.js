const{boot}=require('./run.js');
exports.play=async(o={})=>{const G=await boot('ilmek',{w:1280,h:800,d:1,seed:o.seed||5,tr:o.tr,...o});G.fast();G.hit('new');const E=G.ev;G.run(.3);
 const scr=(x,y)=>E(`[( ${x}-cam.x)*cam.z+K.W/2,(${y}-cam.y)*cam.z+K.H/2]`);
 const view=()=>E('cam.z=.62;cam.x=WW/2;cam.y=560;hold()');
 // drag the piece with card of kind k (top-most such) onto stack containing kind q, or to pocket
 const where=(k,idle)=>{const st=E('S.st');let b=null;for(const s of st){if(s.to)continue;for(let i=s.c.length-1;i>=0;i--)if(s.c[i].k===k){if(idle&&s.j&&!idle(s))continue;if(!b||i===s.c.length-1&&b.i!==b.s.c.length-1)b={s,i};break}}return b};
 const grab=b=>{const y=b.s.y+b.i*29+12;return scr(b.s.x+50,y+ (b.i===b.s.c.length-1?40:0))};
 const move=(b,X,Y)=>{view();const[a,c]=grab(b),off=(b.i===b.s.c.length-1?52:12),[x,y]=scr(X+50,Y+off);G.drag(a,c,x,y)};
 const onto=(b,s)=>move(b,s.x+2,s.y+(s.c.length-1)*29+4);
 return{G,E,where,move,onto,view,scr}};
if(require.main===module)(async()=>{const B=await exports.play({seed:+process.argv[2]||5}),{G,E,where,move,onto}=B;const n=k=>E(`count('${k}')`);
 for(let i=0;i<6;i++){const b=where('bundle');if(!b)break;B.view();const[x,y]=B.scr(b.s.x+50,b.s.y+70);G.tap(x,y);G.run(.6)}
 const log=[];let day=0,guard=0;const need={fire:{wood:2,stone:1},loom:{wood:3,thread:1}};
 const free=()=>{const st=E('S.st');for(const s of st)if(!s.to)for(let i=s.c.length-1;i>=0;i--)if(s.c[i].k==='soul'&&!s.j)return{s,i};return null};
 const gather=(list)=>{// bring items to an anchor, then soul
   const[a,...r]=list;let A=where(a[0],()=>false);if(!A)return false;const tgt=A.s;return true};
 const combine=(items)=>{ // items: [[k,n]..], first is anchor
   const st=()=>E('S.st');let anchor=null;const[k0]=items[0];for(const s of st())if(!s.to&&!s.j&&s.c.every(c=>c.k===k0)&&s.c.length){anchor=s;break}if(!anchor)return false;
   if(anchor.c.length>items[0][1]){/* take exact number off */const b={s:anchor,i:anchor.c.length-items[0][1]};move(b,300+Math.random()*700,500+Math.random()*300);G.run(.4);anchor=st().filter(s=>s.c.length===items[0][1]&&s.c.every(c=>c.k===k0)&&!s.to).pop();if(!anchor)return false}
   let guard=0;for(const[k,m]of items){while(anchor.c.filter(c=>c.k===k).length<m){if(guard++>12)return false;const b=(()=>{for(const s of st()){if(s===anchor||s.to||s.j)continue;const i=s.c.length-1;if(s.c[i]&&s.c[i].k===k)return{s,i}}return null})();if(!b)return false;onto(b,anchor);G.run(.25);const id=st().find(s=>s===anchor||s.c[0]===anchor.c[0]);if(!id)return false;anchor=id}}
   const p=free();if(!p)return false;onto(p,anchor);G.run(.2);return true};
 while(guard++<700){const pg=E('page');if(pg==='dusk'){log.push(`d${E('S.day')} souls ${n('soul')} food ${n('berry')}+${n('jam')}j btn ${n('button')} wish ${E('S.wish')}`);G.hit('go');G.run(.2);continue}if(pg==='over'){log.push('OVER');break}if(pg==='won'){log.push('WON day '+E('S.day'));if(process.env.SHOT)G.shot('won.png');break}
  if(E('!!eat')){G.run(.5);continue}
  const b=where('bundle');if(b){B.view();const[x,y]=B.scr(b.s.x+50,b.s.y+70);G.tap(x,y);G.run(.5);continue}
  const btn=(()=>{for(const s of E('S.st'))if(!s.to&&s.c.every(c=>c.k==='button'))return{s,i:0}})();
  if(btn&&n('button')>=1){const w=n('soul')<2&&n('button')+E('S.paid[2]')>=9?3:(E('S.day')%2&&n('sheep')<1?2:1);const pi=E('S.f.bought')?(E('S.paid[2]')>0||n('button')>=9&&n('soul')<3?3:1):1;move(btn,E(`PX(${pi})+11`),60);G.run(.4);continue}
  const p=free();if(p&&!where('moth')){const food=n('berry')+5*n('jam'),nd=n('soul')*2;let ok=false;
   const T=(c,f)=>{if(!ok&&c)ok=f()};
   T(n('cloth')>=3&&n('thread')>=2,()=>combine([['square',1],['cloth',3],['thread',2]]));
   T(food<nd&&n('bush'),()=>combine([['bush',1]]));
   T(n('loom')&&n('thread')>=2&&n('cloth')<3,()=>combine([['loom',1],['thread',2]]));
   T(!n('loom')&&n('wood')>=3&&n('thread'),()=>combine([['wood',3],['thread',1]]));
   T(n('wool'),()=>combine([['wool',1]]));T(n('fibre'),()=>combine([['fibre',1]]));T(n('flax'),()=>combine([['flax',1]]));
   T(n('fire')&&n('berry')>=nd+2,()=>combine([['fire',1],['berry',2]]));
   T(!n('fire')&&n('loom')&&n('wood')>=2&&n('stone'),()=>combine([['wood',2],['stone',1]]));
   T(n('wood')<4&&n('tree'),()=>combine([['tree',1]]));T(n('bush')&&food<nd*2,()=>combine([['bush',1]]));T(n('rock'),()=>combine([['rock',1]]));T(n('tree'),()=>combine([['tree',1]]));T(n('bush'),()=>combine([['bush',1]]));
   if(!ok||Math.random()<.5)for(const k of['stone','wood','rock'])if(n(k)>(k==='wood'?4:k==='stone'?1:1)){const s=where(k,()=>false);if(s&&s.s.c.every(c=>c.k===k)){move({s:s.s,i:s.s.c.length-1},E('PX(0)+11'),60);G.run(.3);break}}
  }else if(p&&where('moth')){const m=where('moth');move(p,m.s.x+120,m.s.y)}
  G.run(1)}
 console.log(log.join('\n'),guard,E('JSON.stringify(Object.keys(S.f))'));G.shot('bot.png')})().catch(e=>{console.error(e.stack.slice(0,1800));process.exit(1)})
