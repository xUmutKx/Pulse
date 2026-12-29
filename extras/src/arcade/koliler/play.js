/* Every Box: the hands. A room on the screen, the boxes, what is held, where it may land. */
const R2=v=>Math.round(v*100)/100,clamp=(v,a,b)=>v<a?a:v>b?b:v,now=()=>performance.now();
const ALLROOMS=HOMES.flatMap((h,i)=>h.rooms.map((r,j)=>({h:i,r:j,def:r})));
const LEFTOVER=(()=>{const u=new Set;for(const h of HOMES)for(const i of Rules.items(h))u.add(i.id);return TL.filter(i=>!u.has(i))})();
/** what is known by now, for the free rooms and the small box */
const known=()=>{const o=new Set(Object.keys(S.seen).filter(i=>T[i]));HOMES.forEach((h,i)=>{if(S.homes[h.k]&&S.homes[h.k].done)for(let j=i;j<LEFTOVER.length;j+=HOMES.length)o.add(LEFTOVER[j])});return TL.filter(i=>o.has(i))};
const ROOMS=new Map();// full rooms, a few kept
function fullRoom(def,tag,open){let R=ROOMS.get(tag);if(R){ROOMS.delete(tag);ROOMS.set(tag,R);return R}R=new Room(def,{open:open||{},night:0,lite:!!OPT.lite});R.cv=document.createElement('canvas');R.cv.width=R.w;R.cv.height=R.h;R.cx=R.cv.getContext('2d');R.img=new ImageData(new Uint8ClampedArray(R.out.buffer),R.w,R.h);ROOMS.set(tag,R);while(ROOMS.size>3)ROOMS.delete(ROOMS.keys().next().value);return R}
const show=(R,q)=>{if(q)R.cx.putImageData(R.img,0,0,q[0],q[1],q[2]-q[0],q[3]-q[1])};
/** pictures made in small bites, so that nothing stops */
async function warm(l,alive){let a=now();for(const i of l){if(!i)continue;const k=i.id+'~'+(i.f||'')+(i.r||0);if(!SPR.has(k)){thingSprite(i.id,i.f||'',i.r||0);if(now()-a>12){await new Promise(r=>setTimeout(r));if(alive&&!alive())return false;a=now()}}}return true}

/* how a thing at its place is written down: [room,surface,x,y,z,turn,form,on,off] */
const pack=(i,ri)=>{const a=[ri,i.s,R2(i.x),R2(i.y),R2(i.z),i.r,i.f||'',i.on??-1,i.off?1:0];return a};
const unpack=(it,a)=>{const z=size(it.id,Rules.draws(a[6]),a[5]);return Object.assign(it,{s:a[1],x:a[2],y:a[3],z:a[4],r:a[5],f:a[6],w:z[0],d:z[1],h:z[2],b:z[3],on:a[7]<0?undefined:a[7],off:a[8]?1:0})};

let P=null;
class Play{
  /** kind: 'home' k, 'daily', 'free' index, 'view' (a kept picture) */
  constructor(o){Object.assign(this,{kind:o.kind,key:o.key,defs:o.defs,st:o.st,name:o.name||null,cur:0,tray:[],undoable:0});this.open=this.defs.map((_,i)=>({...((o.st.open||[])[i]||{})}));this.rooms=this.defs.map((d,i)=>new Room(d,{dry:1,open:this.open[i]}));this.night=o.st.night||0;
    this.items=o.items;this.byN=new Map(this.items.map(i=>[i.n,i]));this.lists=this.defs.map(()=>[]);this.queue=this.defs.map(()=>[]);this.log=o.st.log||(o.st.log=[]);this.cur=Math.min(o.st.cur||0,this.defs.length-1);this.R=null;this.any=o.any;this.marks=[];
    const w=o.st.i||(o.st.i={});for(const i of this.items){const a=w[i.n];i.r=i.r||0;if(Array.isArray(a)&&this.rooms[a[0]]&&this.rooms[a[0]].byId[a[1]]&&(!a[9]||a[9]===i.id)){unpack(i,a);this.lists[a[0]].push(i)}else if(a===1)this.tray.push(i);else if(this.kind!=='free')this.queue[i.box??i.room].push(i)}
    for(const l of this.lists)for(const i of l)if(i.on!=null&&!l.includes(this.byN.get(i.on)))i.on=undefined;
    this.boxes=this.queue.map((q,ri)=>this.items.filter(i=>(i.box??i.room)===ri&&!i.pre).length)}
  keep(){const st=this.st,w=st.i={};this.lists.forEach((l,ri)=>{for(const i of l)if(i)w[i.n]=pack(i,ri)});for(const i of this.tray)w[i.n]=1;const h=HELD&&HELD.i;if(h)w[h.n]=1;if(h)for(const k of HELD.kids)w[k.i.n]=1;st.open=this.open;st.night=this.night;st.cur=this.cur;st.log=this.log;if(this.kind==='free')st.items=this.items.filter(i=>w[i.n]).map(i=>[i.n,i.id])}
  get left(){return this.queue.reduce((a,q)=>a+q.length,0)+this.tray.length}
  boxOf(){const q=this.queue[this.cur],all=this.boxes[this.cur],per=14;const nb=Math.max(1,Math.ceil(all/per)),done=all-q.length,each=Math.ceil(all/nb),k=Math.min(nb-1,Math.floor(done/each));return{n:q.length,boxes:q.length?nb-k:0,first:done%each===0,inBox:Math.min(q.length,each*(k+1)-done)}}
  async enter(ri,fast){const me=this,first=!this.R;this.cur=ri;this.loading=1;this.sel=null;HOLD.clear();Veil.dim(1);await new Promise(r=>setTimeout(r,fast?0:first?30:140));if(P!==me||this.cur!==ri)return;
    const tag=this.kind+(this.key||'')+':'+ri+(this.st.wall||'');this.R=fullRoom(this.defs[ri],tag,this.open[ri]);const R=this.R;R.open=this.open[ri];if(R.night!==this.night||R.lite!==!!OPT.lite){R.night=this.night;R.lite=!!OPT.lite}R.ceil=0;R.stat();show(R,R.compose([]));Cam.fit(this.ttl?'all':first?0:1);Back.paint();this.loading=2;Veil.dim(0);HUD.sync();draw();
    await warm(this.lists[ri],()=>P===me&&me.cur===ri);if(P!==me||this.cur!==ri)return;this.full();this.loading=0;this.mark();HUD.sync();draw();save()}
  full(){show(this.R,this.R.compose(listOf(this.R,this.lists[this.cur])));draw()}
  /** only the part of the picture round these things */
  part(...l){const L=listOf(this.R,this.lists[this.cur]);let b=null;for(const i of l){if(!i)continue;const a=Array.isArray(i)?i:i.x===undefined?null:this.R.area({x:i.x,y:i.y,z:i.z,s:thingSprite(i.id,i.f,i.r)});if(!a)continue;b=b?[Math.min(a[0],b[0]),Math.min(a[1],b[1]),Math.max(a[2],b[2]),Math.max(a[3],b[3])]:a}if(b){if(this.night&&l.some(i=>T[i.id]&&T[i.id].lamp))return this.full();show(this.R,this.R.compose(L,b))}draw()}
  slot(i){const l=this.lists[this.cur],k=l.indexOf(null);if(k>=0)l[k]=i;else l.push(i)}
  roomOf(i){return this.lists.findIndex(l=>l.includes(i))}
  kidsOf(i,l=this.lists[this.cur]){const o=[];const go=p=>{for(const c of l)if(c&&c.on===p.n&&!o.includes(c)){o.push(c);go(c)}};go(i);return o}
  /** takes a thing out of the room, with all that stands on it */
  lift(i){const l=this.lists[this.cur],kids=this.kidsOf(i,l),a=[];for(const q of[i,...kids]){a.push(this.R.area({x:q.x,y:q.y,z:q.z,s:thingSprite(q.id,q.f,q.r)}));l[l.indexOf(q)]=null}const k=kids.map(q=>({i:q,dx:q.x-i.x,dy:q.y-i.y,dz:q.z-i.z,r:q.r}));for(const b of a)this.part(b);if(this.night&&[i,...kids].some(q=>T[q.id].lamp))this.full();return k}
  put(i,o,kids){Object.assign(i,{s:o.s,x:R2(o.x),y:R2(o.y),z:R2(o.z),w:o.w,d:o.d,h:o.h,f:o.f,r:o.r,b:o.b,on:o.on});this.slot(i);const back=[];for(const k of kids||[]){const z=size(k.i.id,'',k.r),q={s:o.s,x:i.x+k.dx,y:i.y+k.dy,z:i.z+k.dz,w:z[0],d:z[1],h:z[2],b:z[3],f:'',r:k.r};if(i.f===''&&Rules.free(this.R,this.R.byId[o.s],q,T[k.i.id],this.lists[this.cur],k.i)){Object.assign(k.i,q);this.slot(k.i)}else{k.i.on=undefined;this.tray.push(k.i);back.push(k.i)}}
    const all=[i,...(kids||[]).map(k=>k.i).filter(k=>!back.includes(k))];if(this.log.length<3000)for(const q of all)this.log.push([q.n,...pack(q,this.cur)]);this.part(...all);S.seen[i.id]=1;return back}
  ok(i,ri){return Rules.right(this.rooms[ri],i,this.lists[ri])}
  wrong(){const o=[];if(this.kind==='free'||this.kind==='view'||OPT.rule===2)return o;this.lists.forEach((l,ri)=>{for(const i of l)if(i&&!this.ok(i,ri))o.push({i,ri})});return o}
  /** the gentle word: which things would rather be somewhere else */
  mark(sound){const was=this.marks.length;this.marks=[];const w=this.left&&OPT.rule!==1?[]:this.wrong();this.bad=w.length;if(w.length){for(const{i,ri}of w)if(ri===this.cur)this.marks.push(i);let op=0;if(this.R&&!this.left)for(const i of this.marks){const s=this.R.byId[i.s];if(s&&s.g&&!this.R.isOpen(s)){this.R.open[s.g]=1;op=1}}if(op){this.R.stat();this.full()}if(sound&&!was)A_.fx('hint')}
    this.outline();const fin=this.kind!=='free'&&this.kind!=='view'&&!this.left&&!w.length&&!HELD;if(fin!==!!this.fin){this.fin=fin;if(fin&&sound&&!this.st.done){A_.fx('bell');Bits.rain()}}HUD.sync();draw()}
  outline(){const R=this.R;if(!R||this.loading===1)return;const l=this.lists[this.cur],ids=new Set(this.marks.map(i=>l.indexOf(i)+1));if(this.sel&&l.includes(this.sel))ids.add(-1);this.ol=null;if(!ids.size)return;const m=document.createElement('canvas');m.width=R.w;m.height=R.h;const im=new ImageData(R.w,R.h),d=new Uint32Array(im.data.buffer),O=R.O,w=R.w,si=this.sel?l.indexOf(this.sel)+1:0;for(let y=1;y<R.h-1;y++)for(let x=1;x<w-1;x++){const q=y*w+x,o=O[q];for(const n of[O[q-1],O[q+1],O[q-w],O[q+w]])if(n!==o){if(n&&ids.has(n)){d[q]=0xff3a51e8;break}if(n&&n===si&&!ids.has(o)){d[q]=0xffd8f4ff}}}m.getContext('2d').putImageData(im,0,0);this.ol=m}
  toggle(d,auto){const R=this.R,o=!!R.open[d.id];const l=this.lists[this.cur];if(!o||1){const bl=l.some(i=>i&&(q=>q&&q.ng===d.id)(R.byId[i.s]));if(bl&&!o){if(!auto){A_.fx('no');Bits.at(R.px(d.x+d.w/2,d.y+d.d/2,d.z+d.h),'dust',3)}return false}}
    R.setOpen(d.id,!o);if(this.sel){const s=R.byId[this.sel.s];if(s&&!R.isOpen(s))this.sel=null}this.full();this.outline();A_.fx(d.k==='drawer'?'drawer':o?'shut':'door');Acts.doors(this);save();return true}
  light(){this.night=this.night?0:1;const R=this.R;R.night=this.night;A_.fx('lamp');this.full();Back.paint();HUD.sync();Acts.night(this);save()}
}

/* ---- the camera: whole numbers of dots, so that the drawing stays sharp ---- */
const Cam={x:0,y:0,s:1,tx:0,ty:0,ts:1,
  area(){const W=innerWidth,H=innerHeight,i=SAFE();if(P&&P.ttl&&!Photo.on){const m=$('.ttl .menu'),g=$('.ttl .logo');if(m){const a=m.getBoundingClientRect(),b=g.getBoundingClientRect();return W>H?{x:b.right-20,y:i.t+6,w:a.left-b.right+26,h:H-i.t-i.b-12}:{x:6,y:b.bottom,w:W-12,h:a.top-b.bottom-4}}}if(document.body.classList.contains('bare'))return{x:i.l+4,y:i.t+4,w:W-i.l-i.r-8,h:H-i.t-i.b-8};if(W>H)return{x:i.l+8+(OPT.left?HUD.side:64),y:i.t+8,w:W-i.l-i.r-16-HUD.side-64,h:H-i.t-i.b-16};return{x:i.l+4,y:i.t+58,w:W-i.l-i.r-8,h:H-i.t-i.b-58-HUD.low}},
  snap(s){const d=devicePixelRatio||1,k=s*d;return(k<4?Math.max(1,Math.round(k*2)/2):Math.round(k))/d},down(s){const d=devicePixelRatio||1,k=s*d;return(k<4||innerHeight>innerWidth?Math.max(.5,Math.floor(k*4)/4):Math.floor(k))/d},
  size(){const R=P.R,a=this.area(),f=this.down(Math.min(a.w/R.w,a.h/(R.h-8)));return{f,n:innerHeight>innerWidth?f:Math.max(f,this.snap(Math.min(Math.max(1.72,f),Math.max(f,a.h/R.h*1.45)))),m:this.snap(Math.max(4.5,f*2)),a}},
  fit(how){if(!P||!P.R)return;const z=this.size(),R=P.R,a=z.a,s=how==='all'?z.f:how==='near'?z.n:how?clamp(this.ts,z.f,z.m):z.n;this.ts=s;this.tx=a.x+a.w/2-R.w*s/2;this.ty=a.y+a.h/2-(R.h+6)*s/2;this.bound();this.x=this.tx;this.y=this.ty;this.s=this.ts;draw()},
  bound(){const R=P.R,a=this.area(),s=this.ts,g=24,b=(v,p,l,n)=>n<=l?p+(l-n)/2:clamp(v,p+l-n-g,p+g);this.tx=b(this.tx,a.x,a.w,R.w*s);this.ty=b(this.ty,a.y,a.h,R.h*s)},
  zoom(s,cx,cy,snap){const z=this.size();s=clamp(s,z.f,z.m);if(snap)s=this.snap(s);const k=s/this.ts;this.tx=cx-(cx-this.tx)*k;this.ty=cy-(cy-this.ty)*k;this.ts=s;this.bound()},
  to(px,py){return[(px-this.x)/this.s,(py-this.y)/this.s]},from(x,y){return[x*this.s+this.x,y*this.s+this.y]},
  step(){const k=.35,dx=this.tx-this.x,dy=this.ty-this.y,ds=this.ts-this.s;if(Math.abs(dx)+Math.abs(dy)<.3&&Math.abs(ds)<.002){const m=this.x!==this.tx||this.y!==this.ty||this.s!==this.ts;this.x=this.tx;this.y=this.ty;this.s=this.ts;return m}this.x+=dx*k;this.y+=dy*k;this.s+=ds*k;return true}};
let safeV=null;const SAFE=()=>{if(!safeV){const c=getComputedStyle($('#safe'));safeV={t:parseFloat(c.paddingTop)||0,r:parseFloat(c.paddingRight)||0,b:parseFloat(c.paddingBottom)||0,l:parseFloat(c.paddingLeft)||0}}return safeV};

/* ---- bits in the air ---- */
const Bits={l:[],MAP:{dust:['a',{a:'#efe2c6'}],note:['..aa/..aa/..a./aaa./aaa.',{a:'#3b2618'}],heart:['aa.aa/aaaaa/.aaa./..a..',{a:'#d8574a'}],z:['aaaa/..a./.a../aaaa',{a:'#4a5a8a'}],star:['..a../..a../aaaaa/.aaa./.a.a.',{a:'#f0b83a'}],steam:['.a./a.a/.a.',{a:'#fffaf0'}],drop:['.a./aaa/aaa',{a:'#5aa0d0'}],leaf:['.aa/aaa/aa.',{a:'#5f9e46'}]},
  at(p,k,n=4){if(OPT.lite)n=Math.ceil(n/2);for(let i=0;i<n&&this.l.length<60;i++)this.l.push({x:p[0]+(Math.random()-.5)*10,y:p[1]+(Math.random()-.5)*4,vx:(Math.random()-.5)*(k==='dust'?.9:.4),vy:k==='dust'?-.25-Math.random()*.3:-.45-Math.random()*.35,t:0,m:k==='dust'?22:60+Math.random()*30,k,d:i*(k==='dust'?0:9)});draw()},
  rain(){if(!P||!P.R)return;for(let i=0;i<26;i++)this.l.push({x:Math.random()*P.R.w,y:P.R.h*.15+Math.random()*P.R.h*.4,vx:0,vy:-.12,t:0,m:80+Math.random()*50,k:'star',d:Math.random()*40});draw()},
  step(){this.l=this.l.filter(b=>{if(b.d-->0)return true;b.t++;b.x+=b.vx+(b.k==='note'||b.k==='steam'?Math.sin(b.t*.12)*.25:0);b.y+=b.vy;if(b.k==='leaf')b.vy+=.02;return b.t<b.m});return this.l.length},
  draw(c){for(const b of this.l){if(b.d>0)continue;const[m,pal]=this.MAP[b.k],[x,y]=Cam.from(b.x,b.y),k=Math.max(1,Cam.s*(b.k==='dust'?1.2:.9));c.globalAlpha=Math.min(1,(b.m-b.t)/(b.m*.4));dots(c,m,Math.round(x),Math.round(y),k,pal)}c.globalAlpha=1}};

/* ---- drawing ---- */
const cv=$('#c'),cx=cv.getContext('2d');let need=0,raf=0,ticks=0,pulse=0;
function draw(){need=1;if(!raf&&!document.hidden)raf=requestAnimationFrame(tick)}
function sizeUp(){const d=devicePixelRatio||1;safeV=null;cv.width=Math.round(innerWidth*d);cv.height=Math.round(innerHeight*d);const r=document.documentElement.style;r.setProperty('--p',Math.max(1,Math.round(2*d))/d+'px');r.setProperty('--fs',12*Math.max(1,Math.round(1.55*d))/d+'px');r.setProperty('--fb',12*Math.max(1,Math.round(2*d))/d+'px');r.setProperty('--fh',12*Math.max(1,Math.round((innerWidth<420?2.6:3.2)*d))/d+'px');HUD.place();if(P&&P.R)Cam.fit(P.ttl?'all':1);Back.paint();draw()}
const FT=[];
function tick(ts){raf=0;need=0;ticks++;const a=now();let go=Cam.step();if(HELD)go=HOLD.step()||go;if(Bits.l.length)go=Bits.step()>0||go;render(cx);if(P&&P.R&&(P.marks.length||P.sel)&&!paused()){clearTimeout(pulse);pulse=setTimeout(draw,120)}FT.push(now()-a);if(FT.length>600)FT.shift();if(go||need)draw()}
function render(c){const d=devicePixelRatio||1;c.setTransform(d,0,0,d,0,0);c.clearRect(0,0,innerWidth,innerHeight);if(!P||!P.R)return;c.imageSmoothingEnabled=false;const R=P.R,s=Cam.s,x=Math.round(Cam.x*d)/d,y=Math.round(Cam.y*d)/d;
  c.fillStyle=P.night?'#0a0c1a66':'#3a24182e';const b=R.D,W=R.W,ox=x+R.OX*s,oy=y+(R.OY+9)*s;c.beginPath();c.moveTo(ox-(b+6)*s,oy+(b/2+2)*s);c.lineTo(ox+(W-b)*s,oy+((W+b)/2+10)*s);c.lineTo(ox+(W+6)*s,oy+(W/2+2)*s);c.lineTo(ox+(W+22)*s,oy+(W/2+12)*s);c.lineTo(ox+(W-b+12)*s,oy+((W+b)/2+22)*s);c.lineTo(ox-(b-2)*s,oy+(b/2+12)*s);c.fill();
  c.drawImage(R.cv,x,y,R.w*s,R.h*s);if(P.ol&&!HELD){c.globalAlpha=P.marks.length?.6+.4*Math.sin(now()/260):.95;c.drawImage(P.ol,x,y,R.w*s,R.h*s);c.globalAlpha=1}
  Bits.draw(c);if(HELD)HOLD.draw(c);if(Photo.on)Photo.draw(c);if(Cur.on)Cur.draw(c)}

/* ---- a thing in the hand ---- */
let HELD=null;
const HOLD={
  take(i,from,px,py,touch){if(HELD||!P||P.loading===1||P.replay)return false;const kids=from==='room'?P.lift(i):[];const back=from==='room'?{s:i.s,x:i.x,y:i.y,z:i.z,w:i.w,d:i.d,h:i.h,f:i.f,r:i.r,b:i.b,on:i.on,ri:P.cur}:null;if(from==='tray')P.tray.splice(P.tray.indexOf(i),1);else if(from==='box')P.queue[P.cur].splice(P.queue[P.cur].indexOf(i),1);P.sel=null;P.ol=null;
    HELD={i,from,kids,back,r:i.r||0,px,py,touch,vx:px,vy:py,place:null,st:now(),hov:null,ht:0};i.on=undefined;A_.fx('pick');HUD.sync();HUD.say(tt([T[i.id].en,T[i.id].tr]));this.seek();draw();return true},
  /** the foot of the thing on the screen */
  foot(){const h=HELD,z=size(h.i.id,'',h.r);return h.touch?[h.px,h.py-46]:[h.px,h.py+Math.min(z[2]*KZ/2,40)*Cam.s]},
  move(px,py){if(!HELD)return;HELD.px=px;HELD.py=py;HELD.dirty=1;draw()},
  seek(){const h=HELD;h.dirty=0;const z=HUD.zone(h.px,h.py);h.zone=z;if(z){h.place=null;return}const[fx,fy]=this.foot(),[x,y]=Cam.to(fx,fy);h.x=x;h.y=y;if(!P.R||P.loading)return;h.place=Rules.seek(P.R,h.i,x,y,h.r,P.lists[P.cur],{lim:h.i.id&&T[h.i.id].mat?40:26,belong:0})},
  turn(){const h=HELD;if(!h)return;h.r=(h.r+1)&3;for(const k of h.kids){const x=k.dx;k.dx=-k.dy;k.dy=x;k.r=(k.r+1)&3}A_.fx('turn');h.dirty=1;draw()},
  step(){const h=HELD;if(!h)return false;if(h.dirty)this.seek();
    // near the edge the room comes along
    const a=Cam.area(),e=34;let mx=0,my=0;if(!h.zone&&P.R){if(h.px<a.x+e)mx=6;else if(h.px>a.x+a.w-e)mx=-6;if(h.py<a.y+e)my=5;else if(h.py>a.y+a.h-e*.6)my=-5}if(mx||my){const x=Cam.tx,y=Cam.ty;Cam.tx+=mx;Cam.ty+=my;Cam.bound();if(Cam.tx!==x||Cam.ty!==y)h.dirty=1}
    // over a closed door it opens, over an arrow one walks on
    const t=now();let key=null,act=null;if(h.zone==='prev'||h.zone==='next'){key=h.zone;act=()=>HUD.go(h.zone==='next'?1:-1)}else if(!h.zone&&P.R&&!P.loading){const p=P.R.at(...Cam.to(h.px,h.touch?h.py-40:h.py).map(Math.round)),d=p&&!p.o?P.R.doorAt(p):null;if(d&&!P.R.open[d.id]){key=d.id;act=()=>{P.toggle(d,1);h.dirty=1}}}
    if(key!==h.hov){h.hov=key;h.ht=t}else if(key&&t-h.ht>(key==='prev'||key==='next'?650:420)){h.hov=null;h.ht=t+1e9;act();h.ht=t;h.hov=key+'!'}
    let tx,ty;if(h.place){const q=P.R.px(h.place.o.x,h.place.o.y,h.place.o.z);[tx,ty]=Cam.from(...q)}else if(h.zone)[tx,ty]=[h.px,h.py-(h.touch?20:0)];else[tx,ty]=this.foot();const k=OPT.soft?1:.45;h.vx+=(tx-h.vx)*k;h.vy+=(ty-h.vy)*k;return Math.abs(tx-h.vx)+Math.abs(ty-h.vy)>.4||!!key||!!mx||!!my||h.dirty},
  draw(c){const h=HELD,f=h.place?h.place.o.f:'',r=h.place?h.place.o.r:h.r,one=(id,f,r,x,y,s)=>{const q=spriteCv(thingSprite(id,f,r),h.place?'fff4d8':h.zone?'e9b44c':'');c.drawImage(q,Math.round(x-q.ox*s),Math.round(y-q.oy*s),q.width*s,q.height*s)};
    const all=(x,y,s)=>{c.globalAlpha=h.place||h.zone?1:.72;one(h.i.id,f,r,x,y,s);if(f==='')for(const k of h.kids)one(k.i.id,'',k.r,x+(k.dx-k.dy)*s,y+((k.dx+k.dy)/2-k.dz*KZ)*s,s);c.globalAlpha=1};all(h.vx,h.vy,Cam.s);
    // a glass for small dots
    if(OPT.lens&&h.touch&&Cam.s<1.7&&P.R&&!h.zone&&now()-h.st>160){const rd=62,m=Math.max(3,Cam.s*2.4),a=Cam.area(),x=h.vx<a.x+a.w/2?a.x+a.w-rd-6:a.x+rd+6,y=a.y+rd+4;c.save();c.beginPath();c.arc(x,y,rd,0,TAU);c.fillStyle='#d9c6a2';c.fill();c.clip();const q=Cam.to(h.vx,h.vy),z=size(h.i.id,f?Rules.draws(f):'',r),qy=q[1]-z[2]*KZ/2;c.drawImage(P.R.cv,x-q[0]*m,y-qy*m,P.R.w*m,P.R.h*m);all(x,y+(q[1]-qy)*m,m);c.restore();c.lineWidth=5;c.strokeStyle='#6a4326';c.beginPath();c.arc(x,y,rd,0,TAU);c.stroke();c.lineWidth=2;c.strokeStyle='#e9b44c';c.beginPath();c.arc(x,y,rd-1,0,TAU);c.stroke()}},
  /** lets go */
  drop(cancel){const h=HELD;if(!h)return;if(h.dirty)this.seek();HELD=null;const i=h.i;let pl=cancel?null:h.place;i.r=h.r;
    if(h.zone==='bin'&&!cancel){for(const q of[i,...h.kids.map(k=>k.i)]){P.items.splice(P.items.indexOf(q),1);P.byN.delete(q.n)}A_.fx('paper');after();return}
    if(!pl&&h.back&&h.back.ri===P.cur&&h.zone!=='tray'){pl={o:h.back};i.r=h.back.r;for(const k of h.kids){for(let n=(h.back.r-h.r+4)&3;n>0;n--){const x=k.dx;k.dx=-k.dy;k.dy=x;k.r=(k.r+1)&3}}}
    if(pl){const back=P.put(i,pl.o,h.kids);const s=P.R.byId[i.s],p=P.R.px(i.x,i.y,i.z),z=size(i.id,'',0);A_.land(i.id,T[i.id].snd,z[0]*z[1]*z[2],s&&s.m||'wood',(p[0]/P.R.w-.5)*.9);if(i.f==='')Bits.at(p,'dust',5);if(back.length)HUD.bump();Acts.placed(P,i)}
    else if(P.kind==='free'&&h.from==='cat'){P.items.splice(P.items.indexOf(i),1);P.byN.delete(i.n);A_.fx('no')}
    else{for(const q of[i,...h.kids.map(k=>k.i)]){q.on=undefined;P.tray.push(q)}A_.fx('paper');HUD.bump()}
    after()},
  clear(){if(HELD)this.drop(1)}};
function after(){P.sel=null;P.mark(1);HUD.say('');HUD.sync();save();draw()}

/** a press on a thing: it does what it does, or turns round */
function press(i,at){const D=T[i.id],l=P.lists[P.cur];P.sel=i;const p=P.R.px(i.x,i.y,i.z+i.h*.8);HUD.say(tt([D.en,D.tr]),P.marks.includes(i)?i:null);
  if(D.act){Acts.press(P,i,p)}else if(!D.r1&&!i.f)turnIt(i);else{A_.land(i.id,D.snd,300,'wood')}
  hop(i);P.outline();HUD.sync();draw()}
function hop(i){if(OPT.soft||!i||!P.lists[P.cur].includes(i))return;const z=i.z;i.z=z+1.6;const a=P.R.area({x:i.x,y:i.y,z:i.z,s:thingSprite(i.id,i.f,i.r)},12);P.part(a);const me=P,ri=P.cur;setTimeout(()=>{i.z=z;if(P===me&&P.cur===ri){P.part(a);P.outline()}},95);i.zz=z}
/** turns a thing where it stands, if there is room for it */
function turnIt(i){if(!i||P.replay)return;const l=P.lists[P.cur],D=T[i.id];if(D.r1&&!i.f||i.f==='wall'||i.f==='hook'||P.kidsOf(i).length){A_.fx('no');return}const from=P.R.area({x:i.x,y:i.y,z:i.z,s:thingSprite(i.id,i.f,i.r)}),[px,py]=P.R.px(i.x,i.y,i.z),q={...i};
  for(let n=1;n<4;n++){const r=(i.r+n)&3;if(i.f==='rod'){Object.assign(i,(o=>({r:o.r}))({r:(i.r+2)&3}));break}const b=Rules.seek(P.R,i,px,py,r,l,{lim:9});if(b&&b.s.id===i.s&&(b.o.on??-1)===(i.on??-1)){Object.assign(i,{x:R2(b.o.x),y:R2(b.o.y),z:R2(b.o.z),r:b.o.r,w:b.o.w,d:b.o.d,h:b.o.h,b:b.o.b});break}}
  if(i.r===q.r){A_.fx('no');return}A_.fx('turn');P.part(from,i);if(P.log.length<3000)P.log.push([i.n,...pack(i,P.cur)]);Acts.turned(P,i);P.mark();P.sel=i;P.outline();save();draw()}

/* ---- fingers ---- */
const FG=new Map();let pend=null,pan=null,pinch=null,lastTap=0;
function hit(px,py,touch){if(!P||!P.R||P.loading)return{};const[x,y]=Cam.to(px,py),R=P.R,l=P.lists[P.cur];let p=R.at(x,y),i=p&&p.o?l[p.o-1]:null;const small=i&&!T[i.id].mat;if(!small){const rm=(touch?11:4)/Cam.s;let b=null;for(let r=1.5;r<=rm&&!b;r+=1.5)for(let a=0;a<12;a++){const q=R.at(x+Math.cos(a*TAU/12)*r,y+Math.sin(a*TAU/12)*r);if(q&&q.o&&l[q.o-1]&&!T[l[q.o-1].id].mat){b=l[q.o-1];break}}const d=p&&!p.o&&R.doorAt(p);if(b&&(!d||!touch))i=b;else if(d)return{d,p}}return{i,p,d:!i&&p&&R.doorAt(p)}}
cv.addEventListener('pointerdown',e=>{A_.init();Cur.on=0;if(!P||paused())return;try{cv.setPointerCapture(e.pointerId)}catch(_){}const tch=e.pointerType!=='mouse';FG.set(e.pointerId,{x:e.clientX,y:e.clientY});if(HELD&&FG.size>1){HOLD.turn();return}if(HELD)return;if(e.button===2){const h=hit(e.clientX,e.clientY,tch);if(h.i)turnIt(h.i);return}
  if(FG.size===2){pend=null;pan=null;const[a,b]=[...FG.values()];pinch={d:Math.hypot(a.x-b.x,a.y-b.y)||1,s:Cam.ts,x:(a.x+b.x)/2,y:(a.y+b.y)/2};return}
  const h=hit(e.clientX,e.clientY,tch);pend={id:e.pointerId,x:e.clientX,y:e.clientY,h,tch,t:now(),mx:Cam.tx,my:Cam.ty};if(Photo.on||P.replay)pend.h={}});
function moved(e){const f=FG.get(e.pointerId);if(f){f.x=e.clientX;f.y=e.clientY}if(HELD&&(HELD.pid===undefined||HELD.pid===e.pointerId)){HOLD.move(e.clientX,e.clientY);return}
  if(pinch&&FG.size>=2){const[a,b]=[...FG.values()],d=Math.hypot(a.x-b.x,a.y-b.y),x=(a.x+b.x)/2,y=(a.y+b.y)/2;Cam.zoom(pinch.s*d/pinch.d,x,y);Cam.tx+=x-pinch.x;Cam.ty+=y-pinch.y;pinch.x=x;pinch.y=y;Cam.bound();Cam.x=Cam.tx;Cam.y=Cam.ty;Cam.s=Cam.ts;draw();return}
  if(pend&&pend.id===e.pointerId){const dx=e.clientX-pend.x,dy=e.clientY-pend.y;if(!pend.pan&&Math.hypot(dx,dy)>(pend.tch?8:4)){if(pend.h.i&&!T[pend.h.i.id].fix){const i=pend.h.i,tch=pend.tch;pend=null;if(HOLD.take(i,'room',e.clientX,e.clientY,tch))HELD.pid=e.pointerId;return}pend.pan=1}if(pend.pan){Cam.tx=pend.mx+dx;Cam.ty=pend.my+dy;Cam.bound();Cam.x=Cam.tx;Cam.y=Cam.ty;draw()}}}
addEventListener('pointermove',moved);
function upped(e){FG.delete(e.pointerId);if(HELD&&(HELD.pid===undefined||HELD.pid===e.pointerId)&&!HELD.keys){if(e.type==='pointercancel')HOLD.drop(1);else{HELD.px=e.clientX;HELD.py=e.clientY;HELD.dirty=1;HOLD.drop()}return}
  if(pinch){if(FG.size<2){pinch=null;Cam.zoom(Cam.ts,innerWidth/2,innerHeight/2,1);draw()}pend=null;return}
  if(pend&&pend.id===e.pointerId){const q=pend;pend=null;if(q.pan||e.type==='pointercancel')return;const{i,d}=q.h;if(i){press(i,[e.clientX,e.clientY]);return}if(d){P.toggle(d);return}if(P.sel){P.sel=null;P.outline();HUD.say('');draw()}if(now()-lastTap<340&&!Photo.on){const z=Cam.size();const near=Cam.ts>z.f+.01;if(near)Cam.zoom(z.f,e.clientX,e.clientY,0);else Cam.zoom(Math.max(z.n,z.f*1.5),e.clientX,e.clientY,1);lastTap=0;draw()}else lastTap=now()}}
addEventListener('pointerup',upped);addEventListener('pointercancel',upped);
cv.addEventListener('contextmenu',e=>e.preventDefault());
cv.addEventListener('wheel',e=>{if(!P||paused())return;e.preventDefault();if(HELD){HOLD.turn();return}const d=devicePixelRatio||1,st=Cam.ts*d<4?.5:1;Cam.zoom(Cam.ts+(e.deltaY<0?st:-st)/d,e.clientX,e.clientY,1);draw()},{passive:false});

/* ---- a hand for keys and pads ---- */
const Cur={on:0,x:0,y:0,k:{},v:[0,0],
  start(){if(!this.on){this.on=1;const a=Cam.area();if(!this.x){this.x=a.x+a.w/2;this.y=a.y+a.h/2}}},
  go(vx,vy,dt){if(!vx&&!vy)return;this.start();const s=dt*.34;this.x=clamp(this.x+vx*s,4,innerWidth-4);this.y=clamp(this.y+vy*s,4,innerHeight-4);if(HELD)HOLD.move(this.x,this.y);else{const a=Cam.area(),e=26;if(this.x<a.x+e)Cam.tx+=5;else if(this.x>a.x+a.w-e)Cam.tx-=5;if(this.y<a.y+e)Cam.ty+=5;else if(this.y>a.y+a.h-e)Cam.ty-=5;if(P&&P.R)Cam.bound()}draw()},
  /** picks up, puts down, opens */
  act(){this.start();if(!P||P.loading)return;if(HELD){HOLD.drop();return}const h=hit(this.x,this.y,1);if(h.i){if(HOLD.take(h.i,'room',this.x,this.y,0))HELD.keys=1}else if(h.d)P.toggle(h.d);draw()},
  use(){if(HELD)HOLD.turn();else{this.start();const h=hit(this.x,this.y,1);if(h.i)press(h.i)}},
  box(){this.start();if(HELD||!P)return;const i=P.tray[P.tray.length-1]&&!P.queue[P.cur].length?P.tray[P.tray.length-1]:P.queue[P.cur][0];if(!i)return;if(HOLD.take(i,P.tray.includes(i)?'tray':'box',this.x,this.y,0))HELD.keys=1},
  draw(c){dots(c,'aa....../aba...../abba..../abbba.../abbbba../abbbbba./abbaaaa./aba...../aa......',Math.round(this.x),Math.round(this.y),2,{a:'#3b2618',b:'#fff4d8'})}};
