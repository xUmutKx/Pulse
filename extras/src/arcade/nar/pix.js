'use strict';
/* Nar: every picture of this game is made here, point by point, in plain arrays. Nothing is read back from a canvas; the page only puts the finished frame on the screen. */
const HXC={},hex=s=>HXC[s]||(HXC[s]=(n=>(0xff000000|(n&255)<<16|(n&0xff00)|n>>16)>>>0)(parseInt(s.slice(1),16)));
const mix=(a,b,k)=>{const r=a&0xff00ff,g=a&0xff00;return(0xff000000|((r+(((b&0xff00ff)-r)*k>>8))&0xff00ff)|((g+(((b&0xff00)-g)*k>>8))&0xff00))>>>0};
const hsh=(x,y,s=0)=>{let h=Math.imul(x|0,374761393)+Math.imul(y|0,668265263)+Math.imul(s|0,1274126177)|0;h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const BAY=[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5];
const dith=(x,y)=>(BAY[(y&3)*4+(x&3)]+.5)/16;
/** A shade out of a list for v in 0..1, with the steps broken up point by point. */
const ramp=(l,v,x,y)=>{const f=Math.max(0,Math.min(.9999,v))*(l.length-1),i=f|0;return l[i+(f-i>dith(x,y)?1:0)]};
class Buf{
  constructor(w,h){this.w=w|0;this.h=h|0;this.d=new Uint32Array(this.w*this.h)}
  px(x,y,c){x|=0;y|=0;if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=c}
  at(x,y){return x<0||y<0||x>=this.w||y>=this.h?0:this.d[y*this.w+x]}
  rect(x,y,w,h,c){let a=Math.max(0,x|0),b=Math.max(0,y|0),e=Math.min(this.w,(x|0)+(w|0)),f=Math.min(this.h,(y|0)+(h|0));if(e<=a)return;for(;b<f;b++)this.d.fill(c,b*this.w+a,b*this.w+e)}
  shade(x,y,w,h,c,k){const a=Math.max(0,x|0),e=Math.min(this.w,(x|0)+(w|0)),f=Math.min(this.h,(y|0)+(h|0)),d=this.d;for(let j=Math.max(0,y|0);j<f;j++)for(let i=j*this.w+a,z=j*this.w+e;i<z;i++)d[i]=mix(d[i],c,k)}
  /** c: a colour, or a function of the point (x, y, and -1..1 across and down) */
  oval(cx,cy,rx,ry,c){const fn=typeof c==='function';for(let y=Math.max(0,Math.ceil(cy-ry));y<=Math.min(this.h-1,cy+ry);y++){const v=(y-cy)/ry,hw=rx*Math.sqrt(Math.max(0,1-v*v));for(let x=Math.max(0,Math.ceil(cx-hw));x<=Math.min(this.w-1,cx+hw);x++){const k=fn?c(x,y,(x-cx)/rx,v):c;if(k)this.d[y*this.w+x]=k}}}
  disc(cx,cy,r,c){this.oval(cx,cy,r,r,c)}
  line(x0,y0,x1,y1,c,w=1){const n=Math.max(1,Math.ceil(Math.max(Math.abs(x1-x0),Math.abs(y1-y0))));for(let i=0;i<=n;i++){const x=x0+(x1-x0)*i/n,y=y0+(y1-y0)*i/n;if(w<2)this.px(Math.round(x),Math.round(y),c);else this.disc(x,y,w/2,c)}}
  blit(s,x,y,flip,solid){x=Math.round(x);y=Math.round(y);const a=Math.max(0,-x),b=Math.min(s.w,this.w-x),sd=s.d,d=this.d;if(b<=a)return;for(let j=Math.max(0,-y),e=Math.min(s.h,this.h-y);j<e;j++){let o=(y+j)*this.w+x,q=j*s.w;if(flip)for(let i=a;i<b;i++){const c=sd[q+s.w-1-i];if(c)d[o+i]=solid||c}else for(let i=a;i<b;i++){const c=sd[q+i];if(c)d[o+i]=solid||c}}}
  /** Like blit, half seen: k 0..256. */
  veil(s,x,y,flip,k,tint){x=Math.round(x);y=Math.round(y);for(let j=Math.max(0,-y),e=Math.min(s.h,this.h-y);j<e;j++)for(let i=Math.max(0,-x),b=Math.min(s.w,this.w-x);i<b;i++){const c=s.d[j*s.w+(flip?s.w-1-i:i)];if(c){const o=(y+j)*this.w+x+i;this.d[o]=mix(this.d[o],tint||c,k)}}}
  /** A strip that goes round and round. */
  wrap(s,sx,y){sx=((Math.round(sx)%s.w)+s.w)%s.w;y=Math.round(y);const sd=s.d,d=this.d;for(let j=Math.max(0,-y),e=Math.min(s.h,this.h-y);j<e;j++){let o=(y+j)*this.w,q=j*s.w,u=sx;for(let i=0;i<this.w;i++){const c=sd[q+u];if(c)d[o+i]=c;if(++u===s.w)u=0}}}
  glow(cx,cy,r,c,k){cx=Math.round(cx);cy=Math.round(cy);const d=this.d,w=this.w,r2=r*r;for(let y=Math.max(0,cy-r);y<Math.min(this.h,cy+r);y++)for(let x=Math.max(0,cx-r);x<Math.min(w,cx+r);x++){const q=((x-cx)*(x-cx)+(y-cy)*(y-cy))/r2;if(q<1){const v=(1-q)*(1-q)*5,i=v|0,z=(i+(v-i>dith(x,y)?1:0))*k/5;if(z>0){const o=y*w+x;d[o]=mix(d[o],c,z|0)}}}}
  big(s,x,y,n,flip){for(let j=0;j<s.h;j++)for(let i=0;i<s.w;i++){const c=s.d[j*s.w+(flip?s.w-1-i:i)];if(c)this.rect(x+i*n,y+j*n,n,n,c)}}
}
/** A picture out of lines of letters; each letter a colour of the palette. */
const spr=(rows,pal)=>{const w=Math.max(...rows.map(r=>r.length)),b=new Buf(w,rows.length);rows.forEach((r,y)=>{for(let x=0;x<r.length;x++){const c=pal[r[x]];if(c)b.d[y*w+x]=c}});return b};
const outline=(b,c)=>{const o=new Buf(b.w+2,b.h+2);for(let y=0;y<o.h;y++)for(let x=0;x<o.w;x++){const v=b.at(x-1,y-1);o.d[y*o.w+x]=v||(b.at(x-2,y-1)||b.at(x,y-1)||b.at(x-1,y-2)||b.at(x-1,y)?c:0)}return o};
/* ---------- letters: our own, capitals only, five by seven; marks of Turkish letters are laid on */
const GL={A:'0e11111f111111',B:'1e11111e11111e',C:'0e11101010110e',D:'1e11111111111e',E:'1f10101e10101f',F:'1f10101e101010',G:'0e11101713110f',H:'1111111f111111',I:'0e04040404040e',J:'0702020202120c',K:'11121418141211',L:'1010101010101f',M:'111b1515111111',N:'11191915131311',O:'0e11111111110e',P:'1e11111e101010',Q:'0e11111115120d',R:'1e11111e141211',S:'0f10100e01011e',T:'1f040404040404',U:'1111111111110e',V:'11111111110a04',W:'1111111515150a',X:'11110a040a1111',Y:'11110a04040404',Z:'1f01020408101f',0:'0e11131519110e',1:'040c040404040e',2:'0e11010204081f',3:'1f02040201110e',4:'02060a121f0202',5:'1f101e0101110e',6:'0608101e11110e',7:'1f010204080808',8:'0e11110e11110e',9:'0e11110f01020c','.':'00000000000c0c',',':'000000000c0408','!':'04040404040004','?':'0e110102040004','-':'0000001f000000',"'":'04040800000000',':':'000c0c000c0c00','/':'01010204081010','%':'18190204081303','+':'0004041f040400','(':'02040808080402',')':'08040202020408','"':'0a0a0000000000','>':'08040201020408','<':'02040810080402','*':'00040e1f0e0a00'};
const GLY={};for(const k in GL){const a=[];for(let i=0;i<7;i++)a.push(parseInt(GL[k].substr(i*2,2),16));GLY[k]=a}
const MARK={'Ç':['C','c'],'Ş':['S','c'],'Ğ':['G','b'],'İ':['I','i'],'Ö':['O','u'],'Ü':['U','u'],'Â':['A','u'],'Î':['I','u']};
const TRL=(typeof navigator!=='undefined'&&navigator.language||'').toLowerCase().startsWith('tr');
const t=(e,r)=>TRL?r:e;
const cap=s=>String(s).toLocaleUpperCase(TRL?'tr':'en');
const NARROW={I:1,'İ':1,'!':1,'.':1,',':1,"'":1,':':1,'1':1};
const adv=c=>c===' '?4:NARROW[c]?(c==='I'||c==='İ'||c==='1'?5:4):6;
const textW=(s,n=1)=>{s=cap(s);let w=0;for(const c of s)w+=adv(c);return(w-1)*n};
/** o.n size, o.a 0 left .5 middle 1 right, o.s colour behind, o.f(row) colour of a row */
function text(b,s,x,y,c,o={}){s=cap(s);const n=o.n||1;if(o.a)x-=textW(s,n)*o.a;x=Math.round(x);y=Math.round(y);
  for(let p=o.s?0:1;p<2;p++){let q=x;for(const ch of s){const m=MARK[ch],g=GLY[m?m[0]:ch];if(g){const ox=q-(ch==='.'||ch===','||ch===':'||ch==='!'||ch==="'"||NARROW[ch]?1:0)*n,put=(i,j)=>{if(p)b.rect(ox+i*n,y+j*n,n,n,o.f?o.f(j):c);else for(const[u,v]of o.r||[[0,1]])b.rect(ox+i*n+u*n,y+j*n+v*n,n,n,o.s)};
      for(let j=0;j<7;j++)for(let i=0;i<5;i++)if(g[j]>>(4-i)&1)put(i,j);
      if(m){if(m[1]==='c'){put(2,7);put(1,8);put(2,8)}else if(m[1]==='i')put(2,-2);else if(m[1]==='u'){put(1,-2);put(3,-2)}else{put(1,-3);put(3,-3);put(2,-2)}}}q+=adv(ch)*n}}}
const RIM=[[0,1],[0,-1],[1,0],[-1,0],[1,1],[-1,1]];
const wrapT=(s,w)=>{const l=[];let c='';for(const k of String(s).split(' ')){const n=c?c+' '+k:k;if(textW(n)>w&&c){l.push(c);c=k}else c=n}if(c)l.push(c);return l};
