/* Small canvas kit: one canvas, its own text, buttons, sound, store. Everything on the page is drawn; only the dialog for carrying a save is made of page parts. */
const K=(()=>{const cv=document.getElementById('cv'),g=cv.getContext('2d'),TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
  const k={cv,g,W:0,H:0,D:1,t,TR,now:0,safe:{t:0,b:0,l:0,r:0},font:'sans-serif',hot:[],cur:null,mouse:{x:-1,y:-1,on:false},keys:{},dirty:true,live:()=>true};
  const probe=document.createElement('div');probe.style.cssText='position:fixed;visibility:hidden;pointer-events:none;padding:env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)';document.body.append(probe);
  k.size=()=>{k.W=innerWidth;k.H=innerHeight;k.D=Math.min(2.5,Math.max(1,devicePixelRatio||1));cv.width=Math.round(k.W*k.D);cv.height=Math.round(k.H*k.D);const s=getComputedStyle(probe),n=v=>parseFloat(v)||0;k.safe={t:n(s.paddingTop),r:n(s.paddingRight),b:n(s.paddingBottom),l:n(s.paddingLeft)};k.dirty=true;if(k.resized)k.resized()};
  addEventListener('resize',k.size);
  k.surface=(w,h)=>{const c=document.createElement('canvas');c.width=Math.ceil(w);c.height=Math.ceil(h);return[c,c.getContext('2d')]};
  /* words */
  const wraps=new Map(),widths=new Map();
  k.measure=(s,size,f)=>{const key=s+'|'+size+'|'+(f||'');let w=widths.get(key);if(w===undefined){if(widths.size>900)widths.clear();g.font=size+'px '+(f||k.font);w=g.measureText(s).width;widths.set(key,w)}return w};
  k.text=(s,x,y,size,col,al='left',max=0,f)=>{s=String(s);if(max){const w=k.measure(s,size,f);if(w>max)size=Math.max(7,Math.floor(size*max/w*10)/10)}g.font=size+'px '+(f||k.font);g.textAlign=al;g.textBaseline='middle';g.fillStyle=col;g.fillText(s,x,y);return size};
  k.lines=(s,w,size,f)=>{const key=s+'|'+Math.round(w)+'|'+size+'|'+(f||'');let l=wraps.get(key);if(l)return l;if(wraps.size>300)wraps.clear();l=[];g.font=size+'px '+(f||k.font);for(const par of String(s).split('\n')){let a='';for(const q of par.split(' ')){const b=a?a+' '+q:q;if(a&&g.measureText(b).width>w){l.push(a);a=q}else a=b}l.push(a)}wraps.set(key,l);return l};
  k.para=(s,x,y,w,size,lh,col,al='left',f)=>{const l=k.lines(s,w,size,f);g.font=size+'px '+(f||k.font);g.textAlign=al;g.textBaseline='middle';g.fillStyle=col;for(let i=0;i<l.length;i++)g.fillText(l[i],x,y+lh*(i+.5));return l.length*lh};
  k.forget=()=>{wraps.clear();widths.clear()};
  k.rr=(x,y,w,h,r,c=g)=>{r=Math.min(r,w/2,h/2);c.beginPath();c.moveTo(x+r,y);c.arcTo(x+w,y,x+w,y+h,r);c.arcTo(x+w,y+h,x,y+h,r);c.arcTo(x,y+h,x,y,r);c.arcTo(x,y,x+w,y,r);c.closePath()};
  /* places that can be pressed: laid anew with every picture */
  k.spot=(id,x,y,w,h,fn)=>{k.hot.push({id,x,y,w,h,fn})};
  k.at=(x,y)=>{for(let i=k.hot.length-1;i>=0;i--){const h=k.hot[i];if(x>=h.x&&y>=h.y&&x<=h.x+h.w&&y<=h.y+h.h)return h}return null};
  const P=new Map();k.fingers=P;
  const pos=e=>({x:e.clientX,y:e.clientY});
  k.down=(x,y,id=0)=>{k.wake();k.byKey=id==='key';k.dirty=true;const h=P.size?null:k.at(x,y);P.set(id,{x,y,sx:x,sy:y,h,t:performance.now()});if(k.onDown&&!h)k.onDown(x,y,id)};
  k.move=(x,y,id=0)=>{k.mouse.x=x;k.mouse.y=y;const p=P.get(id);if(p){const ox=p.x,oy=p.y;p.x=x;p.y=y;if(Math.hypot(x-p.sx,y-p.sy)>9)p.far=true;if(!p.h&&k.onMove)k.onMove(x,y,ox,oy,id);k.dirty=true}else if(k.onHover)k.onHover(x,y)};
  k.up=(x,y,id=0)=>{const p=P.get(id);if(!p)return;P.delete(id);k.dirty=true;if(p.h){const h=k.at(x,y);if(h&&h.id===p.h.id){k.snd.tap();h.fn(x,y)}}else if(k.onUp)k.onUp(x,y,id,!p.far&&performance.now()-p.t<400)};
  cv.addEventListener('pointerdown',e=>{k.cur=null;k.mouse.on=e.pointerType==='mouse';try{cv.setPointerCapture(e.pointerId)}catch(x){}const q=pos(e);k.down(q.x,q.y,e.pointerId)});
  cv.addEventListener('pointermove',e=>{k.mouse.on=e.pointerType==='mouse';const q=pos(e);k.move(q.x,q.y,e.pointerId)});
  for(const n of['pointerup','pointercancel'])cv.addEventListener(n,e=>{const q=pos(e);k.up(q.x,q.y,e.pointerId)});
  cv.addEventListener('wheel',e=>{e.preventDefault();if(k.onWheel)k.onWheel(e.deltaY,e.clientX,e.clientY);k.dirty=true},{passive:false});
  cv.addEventListener('contextmenu',e=>e.preventDefault());
  addEventListener('keydown',e=>{if(k.dialog)return;k.wake();k.keys[e.key]=true;k.dirty=true;if(['ArrowUp','ArrowDown','ArrowLeft','ArrowRight',' ','Tab','Enter'].includes(e.key))e.preventDefault();if(!e.repeat&&k.onKey)k.onKey(e.key,e)});
  addEventListener('keyup',e=>{k.keys[e.key]=false;if(k.onKeyUp)k.onKeyUp(e.key)});addEventListener('blur',()=>{k.keys={}});
  /* arrows step from one pressable place to the next, Enter presses it */
  k.step=key=>{const c=k.cur&&k.hot.find(h=>h.id===k.cur),l=k.hot;if(!l.length)return;if(!c){k.cur=l[0].id;return}if(key==='Tab'){k.cur=l[(l.indexOf(c)+1)%l.length].id;return}const d={ArrowLeft:[-1,0],ArrowRight:[1,0],ArrowUp:[0,-1],ArrowDown:[0,1]}[key];if(!d)return;const X=c.x+c.w/2,Y=c.y+c.h/2;let b=null,m=1e9;for(const h of l){if(h===c)continue;const x=h.x+h.w/2-X,y=h.y+h.h/2-Y,a=x*d[0]+y*d[1],o=Math.abs(x*d[1])+Math.abs(y*d[0]);if(a<4)continue;const s=a+o*2.2;if(s<m){m=s;b=h}}if(b)k.cur=b.id};
  k.press=()=>{const c=k.cur&&k.hot.find(h=>h.id===k.cur);if(c){k.snd.tap();c.fn(c.x+c.w/2,c.y+c.h/2)}return!!c};
  /* sound */
  let ac=null,out=null;k.vol=1;
  k.wake=()=>{if(ac){if(ac.state==='suspended'&&!document.hidden)ac.resume();return}const A=window.AudioContext||window.webkitAudioContext;if(!A)return;try{ac=new A();out=ac.createGain();out.gain.value=.5*k.vol;out.connect(ac.destination)}catch(e){ac=null}};
  k.volume=v=>{k.vol=v;if(out)out.gain.value=.5*v};
  k.tone=(f,d=.12,ty='triangle',v=.25,to=0,wait=0)=>{if(!ac||!k.vol)return;const o=ac.createOscillator(),a=ac.createGain(),T=ac.currentTime+wait;o.type=ty;o.frequency.setValueAtTime(f,T);if(to)o.frequency.exponentialRampToValueAtTime(to,T+d);a.gain.setValueAtTime(0,T);a.gain.linearRampToValueAtTime(v,T+.008);a.gain.exponentialRampToValueAtTime(.0008,T+d);o.connect(a);a.connect(out);o.start(T);o.stop(T+d+.02)};
  let nb=null;k.hiss=(d=.12,f=1800,v=.2,wait=0,q=1)=>{if(!ac||!k.vol)return;if(!nb){nb=ac.createBuffer(1,ac.sampleRate,ac.sampleRate);const a=nb.getChannelData(0);for(let i=0;i<a.length;i++)a[i]=Math.random()*2-1}const s=ac.createBufferSource(),b=ac.createBiquadFilter(),a=ac.createGain(),T=ac.currentTime+wait;s.buffer=nb;b.type='bandpass';b.frequency.value=f;b.Q.value=q;a.gain.setValueAtTime(v,T);a.gain.exponentialRampToValueAtTime(.0008,T+d);s.connect(b);b.connect(a);a.connect(out);s.start(T,Math.random()*.5,d+.05)};
  k.snd={tap(){k.tone(420,.05,'sine',.14)}};
  document.addEventListener('visibilitychange',()=>{if(ac)document.hidden?ac.suspend():ac.resume();if(document.hidden&&k.away)k.away();k.dirty=true});
  /* store */
  k.load=(id,def)=>{try{const o=JSON.parse(localStorage.getItem(id)||'null');return o&&typeof o==='object'?{...def,...o}:{...def}}catch(e){return{...def}}};
  k.keep=(id,o)=>{try{localStorage.setItem(id,JSON.stringify(o))}catch(e){}};
  /** The save as words: copied out, or pasted in from another phone. */
  k.carry=(id,look,done)=>{const d=document.createElement('div');k.dialog=d;d.className='carry';d.innerHTML='<div><b>'+t('Your save','Kaydın')+'</b><p>'+t('Copy these words to keep them, or paste the ones you kept.','Saklamak için bu yazıyı kopyala ya da sakladığını yapıştır.')+'</p><textarea spellcheck="false"></textarea><i></i><span><button data-a="copy">'+t('Copy','Kopyala')+'</button><button data-a="put">'+t('Load','Yükle')+'</button><button data-a="no">'+t('Close','Kapat')+'</button></span></div>';document.body.append(d);const a=d.querySelector('textarea'),note=d.querySelector('i');a.value=localStorage.getItem(id)||'';const end=()=>{d.remove();k.dialog=null;k.dirty=true};
    d.addEventListener('keydown',e=>{if(e.key==='Escape')end()});
    d.addEventListener('click',e=>{const b=e.target.closest('[data-a]');if(!b)return;if(b.dataset.a==='no')return end();if(b.dataset.a==='copy'){a.select();const ok=()=>{note.textContent=t('Copied.','Kopyalandı.')};if(navigator.clipboard&&navigator.clipboard.writeText)navigator.clipboard.writeText(a.value).then(ok,()=>{document.execCommand('copy');ok()});else{document.execCommand('copy');ok()}return}
      try{const o=JSON.parse(a.value);if(!o||o.game!==id)throw 0;localStorage.setItem(id,JSON.stringify(o));end();done()}catch(x){note.textContent=t('These are not the words of a save of this game.','Bu yazı bu oyunun kaydı değil.')}})};
  /* the clock */
  let last=0;const tick=n=>{requestAnimationFrame(tick);if(document.hidden){last=n;return}const dt=Math.min(.05,(n-last)/1000||0);last=n;k.now+=dt;if(k.frame)k.frame(dt)};
  k.paint=()=>{k.hot.length=0;g.setTransform(k.D,0,0,k.D,0,0);g.globalAlpha=1;k.draw();if(k.cur){const c=k.hot.find(h=>h.id===k.cur);if(c){g.setTransform(k.D,0,0,k.D,0,0);g.lineWidth=3;g.strokeStyle=k.ring||'#fff';k.rr(c.x-3,c.y-3,c.w+6,c.h+6,12);g.stroke()}}};
  k.go=async fonts=>{k.size();try{await Promise.all(fonts.map(f=>document.fonts.load('20px '+f,'AğşİıÖ12')))}catch(e){}k.forget();requestAnimationFrame(tick)};
  return k})();
