/* The Pass: its own letters, a raster of its own and small tools for pixels. */
const FONT=(()=>{const g={},put=(s,l)=>{const c=[...s];l.split(' ').forEach((q,i)=>g[c[i]]=q.split(',').map(h=>parseInt(h,16)))};
  put('ABCDEFGHIJKLMNOPQRSTUVWXYZ','7E,9,9,7E 7F,49,49,36 3E,41,41,22 7F,41,41,3E 7F,49,49,41 7F,9,9,1 3E,41,49,7A 7F,8,8,7F 41,7F,41 20,40,40,3F 7F,8,14,63 7F,40,40,40 7F,2,C,2,7F 7F,4,8,10,7F 3E,41,41,3E 7F,9,9,6 3E,41,61,BE 7F,9,19,66 26,49,49,32 1,1,7F,1,1 3F,40,40,3F F,30,40,30,F 3F,40,38,40,3F 63,14,8,14,63 7,8,70,8,7 61,59,45,43');
  put('abcdefghijklmnopqrstuvwxyz','20,54,54,78 7F,44,44,38 38,44,44,28 38,44,44,7F 38,54,54,58 4,7E,5 138,144,144,FC 7F,4,4,78 7D 100,FD 7F,10,28,44 3F,40 7C,4,78,4,78 7C,4,4,78 38,44,44,38 1FC,44,44,38 38,44,44,1FC 7C,8,4 48,54,54,24 4,3F,44 3C,40,40,7C C,30,40,30,C 3C,40,30,40,3C 44,28,10,28,44 3C,140,140,FC 64,54,54,4C');
  put('0123456789','3E,41,41,3E 0,42,7F,40 62,51,49,46 22,41,49,36 18,16,7F,10 27,45,45,39 3E,49,49,32 1,71,9,7 36,49,49,36 26,49,49,3E');
  put('.,!?\'":;-–+=/()%*…·&°×<>[]_#№','60 100,C0 5F 2,51,9,6 3 3,0,3 28 80,68 10,10,10 10,10,10,10,10 10,10,7C,10,10 28,28,28,28 60,18,6,1 3E,41 41,3E 63,13,8,64,63 A,4,A 40,0,40,0,40 10 36,49,56,20,50 2,5,2 28,10,28 10,28,44 44,28,10 7F,41 41,7F 40,40,40,40 14,7F,14,7F,14 7F,6,18,7F,0,24,2A,24');
  g['\ue000']=[0x7C,0x7C,4,0x7C,0x78,4,0x7C,0x78];/* a bold m: doubled by one it would be a block */
  g.ı=[0x7C];const A={'’':"'",'‘':"'",'“':'"','”':'"','—':'–'};for(const k in A)g[k]=g[A[k]];return g})();
const MARKSUP={ç:['c','ced'],Ç:['C','ced'],ş:['s','ced'],Ş:['S','ced'],ğ:['g','bre'],Ğ:['G','BRE'],ö:['o','dot'],Ö:['O','DOT'],ü:['u','dot'],Ü:['U','DOT'],İ:['I','ONE'],â:['a','cir'],Â:['A','CIR'],Î:['I','CIR'],Û:['U','CIR'],î:['ı','cir'],û:['u','cir'],é:['e','acu']};
const glyph=c=>MARKSUP[c]?FONT[MARKSUP[c][0]]:FONT[c]||FONT['?'];
const chW=c=>c===' '?3:glyph(c).length+1;
const textW=(s,b)=>{let w=0;for(const c of s)w+=b&&c==='m'?9:chW(c)+(b?1:0);return Math.max(0,w-1)};
const mk=(w,h)=>{const c=document.createElement('canvas');c.width=Math.max(1,w|0);c.height=Math.max(1,h|0);const x=c.getContext('2d');x.imageSmoothingEnabled=false;c.x=x;return c};
const SHEETS={},SHEETC=[...'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzı0123456789.,!?\'":;-–+=/()%*…·&°×<>[]_#№’‘“”—\ue000',...Object.keys(MARKSUP)],SHEETI=Object.fromEntries(SHEETC.map((c,i)=>[c,i]));
function sheet(col){if(SHEETS[col])return SHEETS[col];const k=Object.keys(SHEETS);if(k.length>60)delete SHEETS[k[0]];const c=mk(SHEETC.length*9,13),x=c.x;x.fillStyle=col;SHEETC.forEach((ch,i)=>{const g=glyph(ch),X=i*9;g.forEach((b,q)=>{for(let y=0;y<9;y++)if(b>>y&1)x.fillRect(X+q,y+3,1,1)});const m=MARKSUP[ch]&&MARKSUP[ch][1],P=(a,y)=>x.fillRect(X+a,y+3,1,1),w=g.length;
    if(m==='ced'){P(2,7);P(1,8)}if(m==='dot'){P(0,0);P(w-1,0)}if(m==='DOT'){P(0,-2);P(w-1,-2)}if(m==='ONE')P(1,-2);if(m==='bre'){P(0,-1);P(3,-1);P(1,0);P(2,0)}if(m==='BRE'){P(0,-3);P(3,-3);P(1,-2);P(2,-2)}if(m==='cir'){if(w<3)P(0,0);else{P(1,0);P(2,0);P(0,1-1)}}if(m==='CIR'){P(1,-3);P(2,-3);P(0,-2);P(3,-2)}if(m==='acu'){P(2,0);P(1,0)}});return SHEETS[col]=c}
/** Writes one line; y is the top of the capitals. o={b bold, s scale, a align 0/.5/1, sh shadow colour} */
function txt(x,s,X,Y,col='#1b1713',o={}){s=String(s);const k=o.s||1,w=textW(s,o.b)*k;X=Math.round(X-(o.a||0)*w);Y=Math.round(Y);if(o.sh)txt(x,s,X+k,Y+k,o.sh,{...o,a:0,sh:0});const S=sheet(col);for(const c of s){if(o.b&&c==='m'){x.drawImage(S,SHEETI['\ue000']*9,0,9,13,X,Y-3*k,9*k,13*k);X+=9*k;continue}if(c!==' '){const i=SHEETI[c]??SHEETI['?'];for(let b=0;b<=(o.b?1:0);b++)x.drawImage(S,i*9,0,9,13,X+b*k,Y-3*k,9*k,13*k)}X+=(chW(c)+(o.b?1:0))*k}return w}
/** Breaks words into lines of at most w. */
function wrap(s,w,b){const out=[];for(const p of String(s).split('\n')){let l='';for(let q of p.split(' ')){while(textW(q,b)>w){let i=q.length;while(i>1&&textW(q.slice(0,i),b)>w)i--;if(l){out.push(l);l=''}out.push(q.slice(0,i));q=q.slice(i)}const n=l?l+' '+q:q;if(textW(n,b)>w){out.push(l);l=q}else l=n}out.push(l)}return out}
const para=(x,s,X,Y,w,col,o={})=>{const l=wrap(s,w/(o.s||1),o.b),h=(o.lh||10)*(o.s||1);l.forEach((q,i)=>txt(x,q,X+(o.a||0)*w,Y+i*h,col,o));return l.length*h};
/* what is said must fit: letters are dropped at the end */
const fitT=(s,w,b)=>{s=String(s);if(textW(s,b)<=w)return s;while(s.length>1&&textW(s+'.',b)>w)s=s.slice(0,-1);return s.trimEnd()+'.'};

/* ---------- colours ---------- */
const C={ink:'#1b1713',ink2:'#5a4b39',night:'#101317',slate:'#1c2227',slate2:'#2a3238',steel:'#46545a',fog:'#7d8d8b',pale:'#b9c1b0',paper:'#d9cda9',paper2:'#c3b48c',wood:'#3b2a1f',wood2:'#543b29',wood3:'#6f5138',wood0:'#241914',ochre:'#d29a3c',cream:'#eadfbd',red:'#a03a2a',red0:'#6d251d',green:'#4d7040',green0:'#304a2c',blue:'#3f5d73'};
const rgb=h=>[parseInt(h.slice(1,3),16),parseInt(h.slice(3,5),16),parseInt(h.slice(5,7),16)];
const mixC=(a,b,k)=>{const p=rgb(a),q=rgb(b);return'#'+p.map((v,i)=>Math.round(v+(q[i]-v)*k).toString(16).padStart(2,'0')).join('')};
const num=h=>{const[r,g,b]=rgb(h);return(255<<24|b<<16|g<<8|r)>>>0};
/** n tones from dark to light */
const ramp=(...l)=>l.map(num);
const BAY=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5].map(v=>v/16-.47);
/** A raster that is painted number by number and put on a canvas at the end; it is never read back from one. */
class Px{constructor(w,h){this.w=w|=0;this.h=h|=0;this.d=new Uint32Array(w*h)}
  set(x,y,c){x|=0;y|=0;if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=c}
  get(x,y){return x>=0&&y>=0&&x<this.w&&y<this.h?this.d[(y|0)*this.w+(x|0)]:0}
  rect(x,y,w,h,c){for(let j=Math.max(0,y|0);j<Math.min(this.h,(y|0)+h);j++)for(let i=Math.max(0,x|0);i<Math.min(this.w,(x|0)+w);i++)this.d[j*this.w+i]=c;return this}
  /** a tone k 0..1 of a ramp, broken up by a fine pattern */
  tone(x,y,r,k,dz=.5){if(x<0||y<0||x>=this.w||y>=this.h)return;const n=r.length;this.d[(y|0)*this.w+(x|0)]=r[clamp(Math.floor(k*n+BAY[(y&3)*4+(x&3)]*dz),0,n-1)]}
  line(x0,y0,x1,y1,c,w=1){const n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0),1);for(let i=0;i<=n;i++){const x=Math.round(x0+(x1-x0)*i/n),y=Math.round(y0+(y1-y0)*i/n);if(w===1)this.set(x,y,c);else this.rect(x-(w>>1),y-(w>>1),w,w,c)}return this}
  ell(cx,cy,rx,ry,c){for(let y=Math.ceil(cy-ry);y<=cy+ry;y++)for(let x=Math.ceil(cx-rx);x<=cx+rx;x++){const a=(x-cx)/rx,b=(y-cy)/ry;if(a*a+b*b<=1)typeof c==='function'?c(x,y,a,b):this.set(x,y,c)}return this}
  poly(p,c){let y0=1e9,y1=-1e9;for(const q of p){y0=Math.min(y0,q[1]);y1=Math.max(y1,q[1])}for(let y=Math.max(0,Math.floor(y0));y<=Math.min(this.h-1,y1);y++){const X=[];for(let i=0;i<p.length;i++){const a=p[i],b=p[(i+1)%p.length];if(a[1]<=y&&b[1]>y||b[1]<=y&&a[1]>y)X.push(a[0]+(y-a[1])/(b[1]-a[1])*(b[0]-a[0]))}X.sort((a,b)=>a-b);for(let i=0;i+1<X.length;i+=2)for(let x=Math.round(X[i]);x<Math.round(X[i+1]);x++)typeof c==='function'?c(x,y):this.set(x,y,c)}return this}
  outline(c){const o=this.d.slice();for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++)if(!o[y*this.w+x]){const g=(a,b)=>a>=0&&b>=0&&a<this.w&&b<this.h&&o[b*this.w+a];if(g(x-1,y)||g(x+1,y)||g(x,y-1)||g(x,y+1))this.d[y*this.w+x]=c}return this}
  cv(){const c=mk(this.w,this.h);c.x.putImageData(new ImageData(new Uint8ClampedArray(this.d.buffer),this.w,this.h),0,0);return c}}
/* noise that is the same each time */
const h2=(x,y,s=0)=>{let h=Math.imul(x|0,374761393)+Math.imul(y|0,668265263)+Math.imul(s,1274126177);h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const vn=(x,y,s)=>{const X=Math.floor(x),Y=Math.floor(y),a=x-X,b=y-Y,u=a*a*(3-2*a),v=b*b*(3-2*b);return lerp(lerp(h2(X,Y,s),h2(X+1,Y,s),u),lerp(h2(X,Y+1,s),h2(X+1,Y+1,s),u),v)};
const fbm=(x,y,s=0)=>vn(x,y,s)*.55+vn(x*2.1,y*2.1,s+1)*.3+vn(x*4.3,y*4.3,s+2)*.15;
/* pictures are drawn once and kept; the oldest go when there are too many */
const KEEP=new Map();function kept(k,f){let c=KEEP.get(k);if(c){KEEP.delete(k);KEEP.set(k,c);return c}c=f();KEEP.set(k,c);if(KEEP.size>260)KEEP.delete(KEEP.keys().next().value);return c}
/* a bevelled plate, the ground of every board and button */
function plate(x,X,Y,W,H,c,o={}){const hi=o.hi||mixC(c,'#ffffff',.18),lo=o.lo||mixC(c,'#000000',.38);x.fillStyle=o.out||'#0c0b0b';x.fillRect(X,Y,W,H);x.fillStyle=c;x.fillRect(X+1,Y+1,W-2,H-2);x.fillStyle=o.down?lo:hi;x.fillRect(X+1,Y+1,W-2,1);x.fillRect(X+1,Y+1,1,H-2);x.fillStyle=o.down?hi:lo;x.fillRect(X+1,Y+H-2,W-2,1);x.fillRect(X+W-2,Y+1,1,H-2)}
