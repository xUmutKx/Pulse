'use strict';
/* Evenbell: the brush. Everything seen in the game is drawn here dot by dot when it is first needed; nothing is read back from a canvas. */
const Cv=(w,h)=>{const c=document.createElement('canvas');c.width=Math.max(1,w|0);c.height=Math.max(1,h|0);return c};
const hsh=(x,y=0,s=0)=>{let h=Math.imul(x|0,374761393)^Math.imul(y|0,668265263)^Math.imul(s|0,1274126177);h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const rgb=c=>{if(typeof c!=='string')return c;if(c[0]==='r')return c.slice(4,-1).split(',').map(Number);const n=parseInt(c.slice(1),16);return[n>>16,n>>8&255,n&255]},CC=new Map();
/** A colour made lighter (towards warm) or darker (towards night blue): t from -1 to 1. */
const sh=(c,t)=>{t=Math.round(t*16)/16;if(!t)return typeof c==='string'?c:`rgb(${c})`;const k=c+'|'+t;let r=CC.get(k);if(r)return r;const a=rgb(c),b=t>0?[255,240,206]:[20,14,44],q=Math.min(1,Math.abs(t));r='rgb('+a.map((v,i)=>Math.round(v+(b[i]-v)*q))+')';CC.set(k,r);return r};
const mixc=(a,b,t)=>{a=rgb(a);b=rgb(b);return'rgb('+a.map((v,i)=>Math.round(v+(b[i]-v)*t))+')'};
/* ways a surface is made: how much lighter or darker a dot is */
const TEX={
 plank:(x,y,s)=>{const b=x/4|0;return x%4===0?-.34:hsh(b,0,s)*.2-.1+(hsh(x,y>>2,s)<.16?-.1:0)+((y+b*5)%19===0?-.22:0)},
 log:(x,y,s)=>[.16,.03,-.08,-.34][y%4]+(hsh(x>>2,y>>2,s)-.5)*.14,
 stone:(x,y,s)=>{const r=y/5|0,o=(hsh(r,1,s)*6|0)+x,w=7+(r%2)*2,c=o/w|0;if(y%5===4||o%w===0)return-.38;return hsh(c,r,s)*.26-.15+(y%5===0?.12:0)+(hsh(x,y,s)<.1?-.1:0)},
 brick:(x,y,s)=>{const r=y/3|0,o=x+(r%2)*3;if(y%3===2||o%6===0)return-.24;return hsh(o/6|0,r,s)*.24-.13},
 plaster:(x,y,s)=>(hsh(x>>1,y>>1,s)-.5)*.1+(hsh(x>>3,y>>3,s+3)<.13?-.13:0),
 conc:(x,y,s)=>(x%13===0||y%11===0?-.2:0)+(hsh(x,y>>3,s)-.5)*.1+(hsh(x,y,s)<.05?-.14:0),
 metal:(x,y,s)=>x%11===0||y%9===0?-.28:(x%11===2||x%11===9)&&(y%9===2||y%9===7)?.3:Math.sin(x*.5)*.07+(hsh(x,y>>2,s)-.5)*.08,
 rib:(x,y,s)=>[.14,0,-.2][x%3]+(hsh(x>>2,y>>2,s)-.5)*.1,
 tech:(x,y,s)=>(y%8===7?-.22:0)+(x%17===0?-.22:0)+((x+y)%23===0?.06:0)+(hsh(x>>2,y>>3,s)<.1?.1:0),
 glass:(x,y,s)=>x%7===0||y%8===0?.34:((x+y*.7|0)%14<3?.22:-.04),
 cloth:(x,y,s)=>(x%5<2?.1:-.08)+(hsh(x,y,s)-.5)*.06,
 flat:()=>0,thatch:(x,y,s)=>hsh(x,y>>1,s)*.36-.22+(y%5===4?-.16:0),
 tile:(x,y,s)=>{const r=y/3|0,o=x+(r%2)*2;return y%3===2?-.3:o%4===0?-.18:hsh(o>>2,r,s)*.2-.06+(y%3===0?.1:0)},
 slate:(x,y,s)=>{const r=y/4|0,o=x+(r%2)*3;return y%4===3||o%6===0?-.26:hsh(o/6|0,r,s)*.22-.1},
 sand:(x,y,s)=>(hsh(x,y,s)-.5)*.16
};
class Px{constructor(w,h){this.w=w;this.h=h;this.c=Cv(w,h);this.x=this.c.getContext('2d');this.g=null;this.lights=[];this.smoke=[];this.flags=[];this.sd=1;this.x0=w;this.y0=h;this.x1=0;this.y1=0}
 see(x,y,w,h){if(x<this.x0)this.x0=x;if(y<this.y0)this.y0=y;if(x+w>this.x1)this.x1=x+w;if(y+h>this.y1)this.y1=y+h}
 r(x,y,w,h,c){if(w<=0||h<=0)return this;this.see(x,y,w,h);this.x.fillStyle=c;this.x.fillRect(x|0,y|0,w|0,h|0);return this}
 p(x,y,c){this.see(x,y,1,1);this.x.fillStyle=c;this.x.fillRect(x|0,y|0,1,1);return this}
 clr(x,y,w,h){this.x.clearRect(x|0,y|0,w|0,h|0);return this}
 /** What shines by itself. */
 gl(x,y,w,h,c){if(!this.g){this.g=Cv(this.w,this.h);this.gx=this.g.getContext('2d')}this.gx.fillStyle=c;this.gx.fillRect(x|0,y|0,w|0,h|0);return this}
 ln(x0,y0,x1,y1,c,w=1){const n=Math.max(1,Math.ceil(Math.max(Math.abs(x1-x0),Math.abs(y1-y0)))),o=(w-1)/2;this.see(Math.min(x0,x1)-o,Math.min(y0,y1)-o,Math.abs(x1-x0)+w,Math.abs(y1-y0)+w);this.x.fillStyle=c;for(let i=0;i<=n;i++)this.x.fillRect(Math.round(x0+(x1-x0)*i/n-o),Math.round(y0+(y1-y0)*i/n-o),w,w);return this}
 gE(cx,cy,r,c,q=1){for(let y=-r;y<=r;y++){const w=Math.floor(Math.sqrt(Math.max(0,r*r+r*.6-y*y)));this.gl(Math.round(cx-w),Math.round(cy+y*q),w*2+1,1,c)}return this}
 gln(x0,y0,x1,y1,c,w=1){const n=Math.max(1,Math.ceil(Math.max(Math.abs(x1-x0),Math.abs(y1-y0))));for(let i=0;i<=n;i++)this.gl(Math.round(x0+(x1-x0)*i/n),Math.round(y0+(y1-y0)*i/n),w,w,c);return this}
 /** A wall standing with its foot at b (dots above the ground), lit from the upper left. */
 W(x,b,w,h,c,k='plaster',o={}){const f=TEX[k],y0=this.h-b-h,s=this.sd+x;for(let j=0;j<h;j++)for(let i=0;i<w;i++){let t=f(i,j,s);if(!o.raw){if(i===0)t+=.16;if(i>w*.72)t-=.13;if(i===w-1)t-=.1;if(j<2&&!o.top)t-=.26;if(j>h-3)t-=.1;if(!o.dry&&j>h-5&&hsh(i>>1,j,s)<.28-(h-1-j)*.05){this.p(x+i,y0+j,sh('#4c6a34',-.2-t*-.2));continue}}this.p(x+i,y0+j,sh(c,t))}return this}
 /** A roof: rows from the ridge down, l and r say how far a row stands in at the top. */
 R(x,b,w,h,c,k='tile',l=8,r=l,o={}){const f=TEX[k],y0=this.h-b-h,s=this.sd+x*3;for(let j=0;j<h;j++){const q=1-j/(h-1||1),a=Math.round(l*q),z=Math.round(w-r*q);for(let i=a;i<z;i++){let t=f(i,j,s);if(i===a)t+=.12;if(i>w*.6)t-=.14*(i/w);if(j===0)t+=.2;if(j===h-1)t-=.34;if(k==='thatch'&&j===h-1&&hsh(i,3,s)<.4)continue;this.p(x+i,y0+j,sh(c,t))}}return this}
 /** A round thing with light on it; leaf: with a ragged edge. */
 E(cx,cy,rx,ry,c,o={}){const s=this.sd+(cx*7+cy*13|0);for(let y=Math.floor(-ry);y<=ry;y++)for(let x=Math.floor(-rx);x<=rx;x++){const d=(x*x)/(rx*rx)+(y*y)/(ry*ry);if(d>1)continue;const n=hsh(cx+x|0,cy+y|0,s);if(o.leaf&&d>.62&&n<(d-.62)*1.9)continue;let t=(-x/rx*.42-y/ry*.62)*(o.k||.5)+(o.leaf?(n-.5)*.42:0)+(o.tx?TEX[o.tx](x+40,y+40,s):0);if(d>.8)t-=.1;t=Math.round(t*7)/7;this.p(cx+x,cy+y,sh(c,t))}return this}
 win(x,b,w,h,o={}){const y=this.h-b-h,c=o.c||'#ffc663';this.r(x-1,y-1,w+2,h+2,sh(o.f||'#3a2a22',0));this.r(x,y,w,h,o.g||'#28394e');this.r(x,y,w,1,sh(o.g||'#28394e',.25));if(w>3)this.p(x+w-2,y+1,'#8fb0c4');if(o.x!==0){if(w>3)this.r(x+(w>>1),y,1,h,sh(o.f||'#3a2a22',.1));if(h>4)this.r(x,y+(h>>1),w,1,sh(o.f||'#3a2a22',.1))}this.gl(x,y,w,h,c);if(o.x!==0&&w>3)this.gx.clearRect(x+(w>>1),y,1,h);if(o.sill)this.r(x-1,y+h+1,w+2,1,sh('#8a7458',.1));if(o.l!==0)this.lights.push([x+w/2,y+h/2,o.r||22,c,.55]);return this}
 door(x,b,w=7,h=11,c='#5a3a22',o={}){const y=this.h-b-h;this.r(x-1,y-1,w+2,h+1,sh(c,-.5));for(let i=0;i<w;i++)this.r(x+i,y,1,h,sh(c,i%3===0?-.25:.04));if(o.arch)this.p(x,y,sh(c,-.5)).p(x+w-1,y,sh(c,-.5));this.p(x+w-2,y+(h>>1),'#e0b050');return this}
 chim(x,b,w,h,c='#7a5a4a',k='brick',o={}){this.W(x,b,w,h,c,k,{raw:0,top:1,dry:1});this.r(x-1,this.h-b-h-1,w+2,2,sh(c,-.3));this.smoke.push([x+w/2,this.h-b-h-2,o.s||1]);return this}
 lamp(x,b,c='#ffc663',r=46,i=.9){const y=this.h-b;this.r(x-1,y-1,3,1,'#2a2226');this.r(x-1,y,3,3,'#ffe6a8');this.gl(x-1,y,3,3,c);this.lights.push([x+.5,y+1,r,c,i]);return this}
 barrel(x,b,c='#8a5a30'){const y=this.h-b-8;this.r(x,y,6,8,c).r(x,y,1,8,sh(c,.2)).r(x+4,y,2,8,sh(c,-.25)).r(x,y+1,6,1,'#4a4a52').r(x,y+5,6,1,'#4a4a52');return this}
 crate(x,b,s=8,c='#9a7040'){const y=this.h-b-s;this.r(x,y,s,s,c).r(x,y,s,1,sh(c,.2)).r(x,y+s-1,s,1,sh(c,-.35)).r(x,y,1,s,sh(c,.1)).r(x+s-1,y,1,s,sh(c,-.35)).ln(x+1,y+s-2,x+s-2,y+1,sh(c,-.2));return this}
 sack(x,b,c='#c0a878'){const y=this.h-b;this.r(x,y-5,6,5,c).r(x+1,y-6,4,1,c).r(x+2,y-7,2,1,sh(c,-.2)).r(x+4,y-5,2,5,sh(c,-.2));return this}
 bush(x,b,w=10,c='#4f7a36'){for(let i=0;i<w;i+=4)this.E(x+i+2,this.h-b-3-(hsh(i,x)*2|0),4,3.4,c,{leaf:1,k:.7});return this}
 flag(x,b,c){this.flags.push([x,this.h-b,c]);return this}
 sign(x,b,w,h,c,g){const y=this.h-b-h;this.r(x-1,y-1,w+2,h+2,'#1a1622').r(x,y,w,h,sh(c,-.3));if(g)this.gl(x,y,w,h,c);return this}
 neon(x0,y0,x1,y1,c,l=1){this.ln(x0,this.h-y0,x1,this.h-y1,sh(c,.25));this.gln(x0,this.h-y0,x1,this.h-y1,c);if(l)this.lights.push([(x0+x1)/2,this.h-(y0+y1)/2,30,c,.7]);return this}
 /** A dark line round everything. */
 line(c='#1b1426'){const o=Cv(this.w,this.h),x=o.getContext('2d');for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])x.drawImage(this.c,a,b);x.globalCompositeOperation='source-in';x.fillStyle=c;x.fillRect(0,0,this.w,this.h);x.globalCompositeOperation='source-over';x.drawImage(this.c,0,0);this.c=o;this.x=x;return this}
 /** The other way round, for what walks to the left. */
 flip(){const f=c=>{if(!c)return null;const o=Cv(c.width,c.height),x=o.getContext('2d');x.translate(c.width,0);x.scale(-1,1);x.drawImage(c,0,0);return o};const q=Object.create(Px.prototype);Object.assign(q,this);q.c=f(this.c);q.g=f(this.g);q.lights=this.lights.map(([x,...r])=>[this.w-x,...r]);return q}}
