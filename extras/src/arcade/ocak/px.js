'use strict';
/* The Last Hearth: the pixel brush. Every figure in the game is painted with these few strokes at its real size: light falls from the upper left,
   shadows go to violet, lights to warm yellow, and a dark line is laid round the whole at the end. */
const mixc=(a,b,k)=>{const r=(a>>16&255)+((b>>16&255)-(a>>16&255))*k,g=(a>>8&255)+((b>>8&255)-(a>>8&255))*k,l=(a&255)+((b&255)-(a&255))*k;return(r|0)<<16|(g|0)<<8|(l|0)};
const RAMP=new Map();
/** Colour c, k steps lighter (to 3) or darker (to -4). */
const tone=(c,k)=>{if(!k)return c;const q=c*16+k+8;let v=RAMP.get(q);if(v===undefined){v=k<0?mixc(c,0x1c1038,Math.min(.86,-k*.24)):mixc(c,0xfff2c8,Math.min(.85,k*.26));RAMP.set(q,v)}return v};
const hsh=(x,y,s=0)=>{let h=Math.imul(x|0,374761393)+Math.imul(y|0,668265263)+Math.imul(s|0,1274126177)|0;h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const LINE=0x150d1e;
class Px{
  constructor(w,h){this.w=w|0;this.h=h|0;this.c=new Int32Array(this.w*this.h).fill(-1);this.a=null}
  px(x,y,c){x=Math.round(x);y=Math.round(y);if(x>=0&&y>=0&&x<this.w&&y<this.h)this.c[y*this.w+x]=c;return this}
  at(x,y){x=Math.round(x);y=Math.round(y);return x>=0&&y>=0&&x<this.w&&y<this.h?this.c[y*this.w+x]:-1}
  pxs(c,...l){for(let i=0;i<l.length;i+=2)this.px(l[i],l[i+1],c);return this}
  rect(x,y,w,h,c){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.px(x+i,y+j,c);return this}
  /** A box with a lit top and left and a dark foot. */
  box(x,y,w,h,c){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.px(x+i,y+j,tone(c,j===0?1:j===h-1||i===w-1?-1:i===0?1:0));return this}
  ln(x0,y0,x1,y1,c){const n=Math.max(1,Math.ceil(Math.max(Math.abs(x1-x0),Math.abs(y1-y0))));for(let i=0;i<=n;i++)this.px(x0+(x1-x0)*i/n,y0+(y1-y0)*i/n,c);return this}
  /** A ball, lit from the upper left. f: 0 round light, 1 flat. */
  ell(cx,cy,rx,ry,c,f=0){for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const u=(x-cx)/(rx+.35),v=(y-cy)/(ry+.35),d=u*u+v*v;if(d>1)continue;const l=-.55*u-.75*v;this.px(x,y,f?c:tone(c,l>.52?1:l>-.18?0:l>-.62?-1:-2))}return this}
  /** A limb from one point to another, r1 to r2 thick. */
  cap(x1,y1,r1,x2,y2,r2,c,k=0){const dx=x2-x1,dy=y2-y1,L=dx*dx+dy*dy||1e-6,R=Math.max(r1,r2)+1;for(let y=Math.floor(Math.min(y1,y2)-R);y<=Math.max(y1,y2)+R;y++)for(let x=Math.floor(Math.min(x1,x2)-R);x<=Math.max(x1,x2)+R;x++){let t=((x-x1)*dx+(y-y1)*dy)/L;t=t<0?0:t>1?1:t;const u=x-x1-dx*t,v=y-y1-dy*t,r=r1+(r2-r1)*t+.3;if(u*u+v*v>r*r)continue;const l=(-.55*u-.75*v)/r;this.px(x,y,tone(c,k+(r<1?0:l>.45?1:l>-.35?0:-1)))}return this}
  poly(p,c,k=0){let a=1e9,b=-1e9;for(const q of p){a=Math.min(a,q[1]);b=Math.max(b,q[1])}for(let y=Math.floor(a);y<=b;y++){const X=[];for(let i=0;i<p.length;i++){const q=p[i],r=p[(i+1)%p.length],yy=y+.01;if(q[1]<=yy!==r[1]<=yy)X.push(q[0]+(yy-q[1])/(r[1]-q[1])*(r[0]-q[0]))}X.sort((m,n)=>m-n);for(let i=0;i+1<X.length;i+=2)for(let x=Math.round(X[i]);x<=Math.round(X[i+1]);x++)this.px(x,y,tone(c,k))}return this}
  /** A cloth: like poly, with light to the left and folds. */
  robe(x1,x2,y1,x3,x4,y2,c,fold=3,ph=0){for(let y=Math.round(y1);y<=y2;y++){const t=(y-y1)/Math.max(1,y2-y1),l=Math.round(x1+(x3-x1)*t),r=Math.round(x2+(x4-x2)*t);for(let x=l;x<=r;x++){const u=(x-l)/Math.max(1,r-l);let k=u<.2?1:u>.78?-2:u>.55?-1:0;if(t>.35&&fold&&(x-l+ph)%fold===0&&u>.2)k--;this.px(x,y,tone(c,k))}}return this}
  /** Hair and fur: broken strokes over what is painted already. */
  fur(x,y,w,h,c,s=1,d=.3){for(let j=0;j<h;j++)for(let i=0;i<w;i++)if(this.at(x+i,y+j)>=0&&hsh(i+x,j+y,s)<d)this.px(x+i,y+j,tone(c,hsh(i,j,s+9)<.5?1:-1));return this}
  /** Tufts that stick out of the outline. */
  tuft(cx,cy,rx,ry,c,n=12,l=2,s=1){for(let i=0;i<n;i++){const a=i/n*6.283+hsh(i,s)*.4,k=l*(.6+hsh(i,s,2)*.7);this.ln(cx+Math.cos(a)*rx,cy+Math.sin(a)*ry,cx+Math.cos(a)*(rx+k),cy+Math.sin(a)*(ry+k)+.6,tone(c,Math.sin(a)<-.2?1:Math.sin(a)>.5?-1:0))}return this}
  put(o,x,y,flip){for(let j=0;j<o.h;j++)for(let i=0;i<o.w;i++){const c=o.c[j*o.w+(flip?o.w-1-i:i)];if(c>=0)this.px(x+i,y+j,c)}return this}
  swap(a,b){for(let i=0;i<this.c.length;i++)if(this.c[i]===a)this.c[i]=b;return this}
  /** The dark line. soft: the colour of the neighbour, much darker, in place of near black. */
  line(c=LINE,soft=0){const o=this.c.slice(),w=this.w,h=this.h;for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=y*w+x;if(o[i]>=0)continue;let n=-1;if(x&&o[i-1]>=0)n=o[i-1];else if(x<w-1&&o[i+1]>=0)n=o[i+1];else if(y&&o[i-w]>=0)n=o[i-w];else if(y<h-1&&o[i+w]>=0)n=o[i+w];if(n>=0)this.c[i]=soft?tone(n,-3):c}return this}
  turn(k){const o=new Px(this.h,this.w);for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++)o.c[x*o.w+(this.h-1-y)]=this.c[y*this.w+x];return k>1?o.turn(k-1):o}
}
/* ---- bodies. All look to the right; f is the frame of the walk (0..3) ---- */
const SW=[0,1,0,-1],BOB=[0,-1,0,-1];
/** A figure on two legs. o: h height, r head, b body length, l leg length, w half width, colours skin coat leg boot hair, look: pose, robe, eye... Returns the points that hands and hats need. */
function hum(p,f,o){const s=SW[f&3],bob=o.nobob?0:BOB[f&3],cx=o.x??(p.w>>1),by=(o.y??p.h-2),R=o.R??4,B=o.B??6,L=o.L??4,W=o.W??3.4,lean=o.lean??0,sk=o.skin??0xd9a27a,co=o.coat??0x8a4a3a,hip=by-L,sh=hip-B+bob,hx=cx+lean,hy=sh-R+1.4;
  const J={cx,by,hip,sh,hx,hy,R,s,bob,W,B};if(o.back)o.back(J);
  const far=o.arms??'walk',ac=o.sleeve??co,ar=o.ar??1.3,al=o.al??B*.85;let hand;
  const arm=(side,k)=>{let x0=cx+lean*.7+side*W*.75,y0=sh+1.5,x1,y1;if(far==='out'){x1=x0+al*1.05+side*-.5;y1=y0+1+(side*s)*.8}else if(far==='up'){x0+=side*.8;x1=x0+side*3;y1=y0-al*.95+s*side}else if(far==='hip'){x1=x0+side*1.5;y1=y0+al*.7}else{x1=x0+s*side*-1.8+(side>0?1:0);y1=y0+al}
    p.cap(x0,y0,ar,x1,y1,ar*.85,ac,k);p.cap(x1,y1,ar*.7,x1+.3,y1+.4,ar*.7,o.glove??sk,k);return[x1,y1]};
  if(far!=='none')J.far=arm(1,-1);
  if(!o.robe){const lg=o.leg??0x4a3a4a,bt=o.boot??0x2e2230,lr=o.lr??1.1;if(!o.oneleg){p.cap(cx+W*.55,hip,lr,cx+W*.6-s*2.4,by-1-(s<0?1:0),lr*.85,lg,-1);p.cap(cx+W*.6-s*2.4,by-(s<0?1:0),lr*.8,cx+W*.6-s*2.4+1.4,by-(s<0?1:0),lr*.6,bt,-1)}p.cap(cx-W*.55,hip,lr,cx-W*.6+s*2.4,by-1-(s>0?1:0),lr*.85,lg);p.cap(cx-W*.6+s*2.4,by-(s>0?1:0),lr*.8,cx-W*.6+s*2.4+1.4,by-(s>0?1:0),lr*.6,bt)}
  if(o.robe)p.robe(cx+lean*.6-W,cx+lean*.6+W,sh,cx-W-(o.flare??1.5),cx+W+(o.flare??1.5),by+(o.robe===2?s*.5:0),co,o.fold??3,f&1);
  else if(o.fat)p.ell(cx+lean*.4,(sh+hip)/2+.6,W+1,B/2+1.4,co);else p.robe(cx+lean-W*(o.sho??1),cx+lean+W*(o.sho??1),sh,cx-W*.85,cx+W*.85,hip+1,co,0);
  if(o.body)o.body(J);
  if(o.belt!=null)p.ln(cx-W*.9,hip-.5,cx+W*.9,hip-.5,o.belt);
  if(!o.headless){if(o.hairback)o.hairback(J);p.ell(hx,hy,R,R*(o.hr??.95),sk);if(o.eye!==-1){const e=o.eye??0x1a1020,ey=hy+(o.ey??.4);if(o.eyes===1)p.ell(hx+R*.35,ey-.3,1.6,1.4,o.white??0xfff6e0,1).px(hx+R*.5,ey,e);else{p.px(hx+R*.15,ey,e);p.px(hx+R*.75,ey,e);if(R>=4.5&&!o.small){p.px(hx+R*.15,ey-1,e);p.px(hx+R*.75,ey-1,e)}}}if(o.head)o.head(J)}
  if(o.front)o.front(J);
  if(far!=='none')J.near=arm(-1,0);if(o.hold)o.hold(J);return J}
/** A beast on four legs. o: bw bh body half sizes, l leg, c colour, head r, neck, snout, ear, tail, horn. */
function quad(p,f,o){const s=SW[f&3],cx=o.x??(p.w>>1)-1,by=o.y??p.h-2,L=o.l??5,bw=o.bw??7,bh=o.bh??3.4,c=o.c,bob=f&1?-.6:0,cy=by-L-bh*.7+bob,lr=o.lr??1.2,lc=o.lc??c;
  const leg=(x,k,d)=>{const k2=k*(o.st??2.2);p.cap(cx+x,cy+bh*.4,lr+.3,cx+x+k2*.4,by-L*.45,lr,lc,d);p.cap(cx+x+k2*.4,by-L*.45,lr*.9,cx+x+k2,by-(k>0?.8:0),lr*.75,o.hoof??lc,d)};
  leg(bw*.72,-s,-1);leg(-bw*.6,s,-1);
  const hx=cx+bw+(o.nx??2.4),hy=cy-(o.ny??3)+(o.graze?2:0);if(o.tail)o.tail({cx,cy,bw,bh,s,f});
  p.cap(cx+bw*.6,cy-.6,bh*.75,hx-1,hy+.6,o.nr??1.8,c);p.ell(cx,cy,bw,bh,c);if(o.bel!=null)p.cap(cx-bw*.5,cy+bh*.7,.8,cx+bw*.5,cy+bh*.7,.8,o.bel);
  leg(bw*.55,s,0);leg(-bw*.75,-s,0);
  const R=o.r??2.8,J={cx,cy,hx,hy,R,bw,bh,s,f,by};if(o.mane)o.mane(J);if(!o.headless){p.ell(hx,hy,R,R*.9,o.hc??c);if(o.sn!==0)p.cap(hx+R*.5,hy+R*.3,R*.55,hx+R*.5+(o.sn??2.6),hy+R*.45,R*.35,o.hc??c);p.px(hx+R*.4,hy-.4,o.eye??0xff5030);if(o.nose!=null)p.px(hx+R*.5+(o.sn??2.6)+.4,hy+R*.2,o.nose)}
  if(o.head)o.head(J);return J}
/** Wings and a body in the air. o: c, wing colour w, span, r. kind: bat, bird or bug. */
function flyr(p,f,o){const cx=o.x??p.w>>1,cy=(o.y??(p.h>>1))+(f&1?-1:0),S=o.span??8,up=[-1,-.25,.7,-.25][f&3]*(o.flap??5),wc=o.w??o.c,R=o.r??3;const wing=(d,k)=>{const x0=cx+d*(R*.5),x1=cx+d*(R+S*.55),x2=cx+d*(R+S),y0=cy-1,y1=cy+up*.7-2,y2=cy+up;
    if(o.kind==='bat'){p.poly([[x0,y0-1],[x1,y1],[x2,y2],[x2-d*1.5,y2+3],[x1+d*.5,y1+3.2],[x1-d*1.5,y1+5],[x0,cy+2]],wc,k);p.ln(x0,y0-1,x1,y1,tone(wc,1));p.ln(x1,y1,x2,y2,tone(wc,1))}
    else if(o.kind==='bug'){for(let i=0;i<2;i++)p.ell(cx+d*(S*.55),cy-1+up*.3-i*2.2,S*.55,1.6,mixc(wc,0xffffff,i*.3),1)}
    else{p.poly([[x0,y0-1],[x1,y1-.5],[x2,y2],[x2-d*2,y2+2],[x1,y1+3.5],[x0,cy+2]],wc,k);for(let i=0;i<3;i++)p.ln(x1+d*i*1.6,y1+2,x1+d*(i*1.6+.6),y1+4+(i===0?1:0),tone(wc,k-1))}};
  wing(1,-1);if(o.tail)o.tail(cx,cy,f);p.ell(cx,cy,R,R*(o.ry??1),o.c);if(o.body)o.body(cx,cy,f);wing(-1,0);if(o.head)o.head(cx,cy,f);return{cx,cy}}
/** A thing of cloth and air with a waving hem. */
function wisp(p,f,o){const cx=o.x??p.w>>1,top=o.top??3,by=o.y??p.h-3,W=o.wd??5,c=o.c,bob=[0,-1,-1,0][f&3];for(let y=top;y<=by;y++){const t=(y-top)/(by-top),w=W*(t<.3?Math.sqrt(t/.3)*.95:1-.1*Math.sin(t*3))*(o.thin?1-t*.65:1),sx=Math.sin(t*4+f*1.57)*(t*1.8);for(let x=Math.round(cx-w+sx);x<=Math.round(cx+w+sx);x++){const u=(x-cx-sx)/Math.max(1,w);if(t>.82&&((x+f*2)%4+4)%4<(t-.82)*12)continue;p.px(x,y+bob,tone(c,(u<-.45?1:u>.75?-2:u>.35?-1:0)-(t>.7?1:0)))}}const J={cx,top:top+bob,W,by,bob,f};if(o.face)o.face(J);return J}
/** A lump that squeezes as it goes. */
function lump(p,f,o){const q=[0,.8,0,-.6][f&3],cx=o.x??p.w>>1,by=o.y??p.h-2,rx=(o.rx??6)+q,ry=(o.ry??5)-q;p.ell(cx,by-ry+.5,rx,ry,o.c);if(!o.round)p.robe(cx-rx,cx+rx,by-1,cx-rx-.6,cx+rx+.6,by,tone(o.c,-1),0);const J={cx,cy:by-ry+.5,rx,ry,by,f,q};if(o.face)o.face(J);return J}
/** A body that winds. o: n pieces, step, r0 r1, amp. */
function worm(p,f,o){const n=o.n??9,cx=o.x??p.w-6,by=o.y??p.h-4,pts=[];for(let i=n;i>=0;i--){const t=i/n;pts.push([cx-i*(o.step??2),by+Math.sin(i*(o.k??.9)-f*1.57)*(o.amp??1.6)*(o.flat?1:.6)-(o.rise?Math.max(0,(1-t*3))*o.rise:0),(o.r0??2.2)+((o.r1??.8)-(o.r0??2.2))*t,i])}for(const q of pts)p.ell(q[0],q[1],q[2],q[2],o.band&&q[3]%o.band===0?o.c2:o.c);const h=pts[pts.length-1];if(o.head)o.head(h[0],h[1],h[2],f);return pts}
/** Six, eight or more legs round a body. */
function bugs(p,f,o){const cx=o.x??p.w>>1,cy=o.y??p.h-7,n=o.n??4,L=o.l??5;for(const d of[1,-1])for(let i=0;i<n;i++){const k=(i-(n-1)/2)*(o.sp??2.2),w=((i+(d>0?0:1)+f)&1)*1.2,x1=cx+k*1.3+(o.side?0:0),x2=cx+k*2+d*0;p.ln(cx+k*.6,cy,x1+k*.2,cy+d*(L*.35)-(o.arch??2.4)-(d<0?0:0)+(d<0?-1:0),tone(o.lc??o.c,d<0?-1:0));p.ln(x1+k*.2,cy+d*(L*.35)-(o.arch??2.4)+(d<0?-1:0),x2,cy+(d>0?L-1:L-3)-w,tone(o.lc??o.c,d<0?-2:-1))}if(o.under)o.under(cx,cy,f);p.ell(cx,cy,o.rx??4,o.ry??3,o.c);if(o.head)o.head(cx,cy,f);return{cx,cy}}
const flame=(p,x,y,h,f,a=0xff7a20,b=0xffd84a,c=0xfff6c0)=>{for(let i=0;i<h;i++){const t=i/h,w=(1-t)*h*.34*(1+.2*Math.sin(f*2+i)),sx=Math.sin(f*1.57+i*.8)*t*1.6;for(let q=-w;q<=w;q++)p.px(x+q+sx,y-i,Math.abs(q)<w*.35&&t<.5?c:Math.abs(q)<w*.7&&t<.75?b:a)}};
const bone=0xe8dfc4;
/** A skull. */
const skull=(p,x,y,r,e=0x2a1020,c=bone)=>{p.ell(x,y,r,r*.9,c);p.rect(x-r*.3,y+r*.7,r*1.1,2,tone(c,-1));for(const k of[-.1,.62])p.rect(Math.round(x+r*k),Math.round(y-.2),r>3.4?2:1,r>3.4?2:1,e);p.pxs(tone(c,-3),x+r*.4,y+r*.65);for(let i=0;i<r;i+=2)p.px(x-r*.2+i,y+r*.7+1,tone(c,-3))};
if(typeof module!=='undefined')Object.assign(globalThis,{mixc,tone,hsh,Px,hum,quad,flyr,wisp,lump,worm,bugs,flame,skull,SW,BOB,LINE,bone});
