'use strict';
/* Nar: the two nights, drawn. N=0 the old night: few colours, hard edges, black. N=1 the new night: many shades, moon from the right, moss and water. */
const H=s=>s.split(' ').map(hex);
const INK=[hex('#05040c'),hex('#1a0c22')];
/* ---------- Nar */
const HEAD=['......h.h.h.....','......rhrhr.....','.....kkrrrkk....','....krrrrrhhk...','...kRrrrrrrhhk..','...kRrrrrrrrhk..','...kRrkkkkkkkk..','...kRrkssseSek..','...kRRkkkkkkkk..','....kRRrrrrrk...'];
const BODY=['.....kkRRRkk....','....kRrrrrhk....','....kRrrrrhk....','....kggggGGk....','....kRrrrrrk....'];
const LEGS={stand:['....kRrkkrrk....','....kRrk.krk....','....kwwk.kwk....','....kwWwkkwWk...','.....kkk..kkk...'],
  r0:['....kRrkkrrk....','...kRrk..krrk...','..kRrk....krwk..','..kwwk....kwWk..','...kk......kk...'],r1:['....kRrrrrk.....','.....kRrrk......','.....kRwwk......','.....kwkWk......','......k.kk......'],
  r2:['....krrkkRrk....','...krrk..kRrk...','...kwwk...kRk...','....kk....kwWk..','...........kk...'],r3:['.....kRrrrk.....','.....kRrrk......','.....kwRwk......','.....kwkwk......','......kk.k......'],
  up:['....kRrkrrk.....','....kRrkkrrk....','...kRwk..kwwk...','...kwWk...kk....','....kk..........'],down:['....kRrkkrrk....','...kRrk..krrk...','...kwk....kwk...','...kwWk...kwWk..','....kk.....kk...']};
const PNAR=[{k:'#05040c',r:'#e02840',h:'#e02840',R:'#8a1030',s:'#f8b890',S:'#f8b890',e:'#05040c',g:'#f8c030',G:'#f8c030',w:'#3848a8',W:'#3848a8'},{k:'#2a0a20',r:'#d8344a',h:'#ff8a5c',R:'#8a1c44',s:'#e8a080',S:'#ffd0a0',e:'#2a0a20',g:'#d8962c',G:'#ffe27a',w:'#4a3a70',W:'#8a78b8'}].map(o=>{for(const k in o)o[k]=hex(o[k]);return o});
const NAR=PNAR.map(p=>{const o={};for(const k in LEGS)o[k]=spr([...HEAD,...BODY,...LEGS[k]],p);return o});
/* ---------- the watch: lamp men, bowmen; in the new night their empty coats still walk */
const GHEAD=['......wwwww.....','....kwwwwWWwk...','...kwwkwwwkWWk..','...kwwwkwwwkWk..','....kkkkkkkkk...','....kssssSSk....','....kssseSek....','....kbbsSbbk....','.....kkssk......'];
const GBODY=['....kkcccckk....','...kcccyccCCk...','...kcccyccCCk...','...kcccyccCCk...','....kyyyyyyk....','....kcccycCk....'];
const GLEG=[['....kcckkcCk....','....kddk.kdk....','....kddk.kdk....','....kxxkkkxxk...','.....kk...kk....'],['....kcckkcCk....','...kddk..kddk...','...kdk....kdk...','...kxxk...kxxk..','....kk.....kk...']];
const PW=[{k:'#05040c',w:'#e8e8f8',W:'#e8e8f8',s:'#f8b890',S:'#f8b890',e:'#05040c',b:'#05040c',c:'#2868c8',C:'#2868c8',y:'#f8c030',d:'#e8e8f8',x:'#8a1030'},{k:'#101a2c',w:'#7a9a98',W:'#d0dcb8',s:'#14182c',S:'#1c2038',e:'#ffb040',b:'#3c6a5c',c:'#2c6a72',C:'#5ab09a',y:'#c88a3c',d:'#24425c',x:'#3a2a50'}].map(o=>{for(const k in o)o[k]=hex(o[k]);return o});
const PB=[{...PW[0],c:hex('#208850'),C:hex('#208850'),w:hex('#f8c030'),W:hex('#f8c030')},{...PW[1],c:hex('#6a4a8a'),C:hex('#b07ac0'),w:hex('#8a6a4c'),W:hex('#e0b878')}];
const GUARD=PW.map(p=>GLEG.map(l=>spr([...GHEAD,...GBODY,...l],p))),ARCHER=PB.map(p=>GLEG.map(l=>spr([...GHEAD,...GBODY,...l],p)));
const MOTH=[['#05040c','#f8c030','#f8f0d0','#e02840'],['#38184a','#e88a4c','#ffe8a8','#ff5a5a']].map(c=>{const p={k:hex(c[0]),a:hex(c[1]),b:hex(c[2]),r:hex(c[3])};return[
  ['.kkk........kkk.','kaabk..kk..kbaak','kabbakkrrkkabbak','karabbkrrkbbarak','.kaabbkrrkbbaak.','..kkabkrrkbakk..','.kabbakrrkabbak.','.kabakkrrkkabak.','..kkk..kk..kkk..'],
  ['....k......k....','...kak.kk.kak...','..kabakrrkabak..','..karbkrrkbrak..','..kabbkrrkbbak..','...kabkrrkbak...','...kabkrrkbak...','....kakrrkak....','.....k.kk.k.....']].map(r=>spr(r,p))});
/* the tea hedgehog: the same one in both nights, and does not say how */
const KIRPI=[{k:'#05040c',q:'#885018',Q:'#885018',f:'#f8b890',F:'#f8b890',e:'#05040c',a:'#e8e8f8',g:'#f8c030'},{k:'#2a1428',q:'#6a4040',Q:'#c08a60',f:'#e0a880',F:'#ffd8a8',e:'#2a1428',a:'#d8d0e0',g:'#ffe27a'}].map(o=>{for(const k in o)o[k]=hex(o[k]);return spr(['....q.q.Q.Q.....','...kqkqkQkQk....','..qqqqqqQQQQk...','.kqqqqqqqQFFkk..','.qqqqqqqqFFFFFk.','.kqqqqqqfFeFFFkk','.qqqqqqqfFFFFFkk','.kqqqqqqffFFkk..','.qqqqqqkaaaak...','..kqqqqkaaaagk..','...kqqqkaaaagk..','....kkkffkffk...','......kkkkkkk...'],o)});
/* ---------- small things */
const SEED=[['#05040c','#e02840','#f8b890','#8a1030'],['#3a0a24','#e8304c','#ffd0c0','#9a1840']].map(c=>spr(['...k....','..krk...','.krhrk..','.krhrrk.','krhrrrk.','krrrrRk.','krrrRRk.','.kkkkk..'],{k:hex(c[0]),r:hex(c[1]),h:hex(c[2]),R:hex(c[3])}));
const LAN=[['#05040c','#f8c030','#f8f0d0','#8a1030','#e02840'],['#3a1428','#f09030','#fff0b0','#8a3040','#d85040']].map(c=>{const p={k:hex(c[0]),a:hex(c[1]),b:hex(c[2]),R:hex(c[3]),r:hex(c[4])};return spr(['......kk......','.....krrk.....','...kkrrrrkk...','..krrrrrrrrk..','.kkkkkkkkkkkk.','.kabakbbkabak.','.kabakbbkabak.','.kabakbbkabak.','.kabakbbkabak.','.kkkkkkkkkkkk.','..kRRRrrrRRk..','...kkRRRRkk...','.....krrk.....','......rr......','......rr......','.......r......'],p)});
const COIN=[0,1].map(n=>{const b=new Buf(18,18),d=H(n?'#4a2030 #a85a30 #f0a840 #ffe8a0':'#05040c #3848a8 #98b8f8 #f0f8f8');b.disc(8.5,8.5,8.5,d[0]);b.disc(8.5,8.5,7,(x,y,u)=>u<0?d[2]:d[1]);b.disc(6.5,7,2,d[3]);b.disc(12,11,2,n?d[2]:d[2]);return b});
/* ---------- houses */
const WALLS=[[H('#2c2878 #18154c'),H('#105058 #0a3038'),H('#581c48 #380e30')],[H('#2a1c46 #4a2c60 #7a4468 #b0706a #d89a74'),H('#142c40 #20485a #3a7470 #6ea082 #a8c490'),H('#36143a #64264c #984250 #c8705a #e8a070')]];
const TILE0=[H('#b83030 #701030 #f07050'),H('#3858c8 #1c2a80 #88a8f8'),H('#c87020 #783810 #f8c060')],TILE1=[H('#4a1834 #8a2c3c #c8503c #f09050'),H('#1c2850 #2c4c78 #4a84a0 #90c8b8'),H('#4a2430 #8a4a38 #c88040 #ffc870')];
const MOSS=H('#14342c #245a3a #4a8a40 #90b850 #d8e088');
function house(o,n,sd){const w=o.w*T,h=(LH-o.y)*T+24,b=new Buf(w,h),k=INK[n],W=WALLS[n][o.st],R=(n?TILE1:TILE0)[o.st];
  if(!n){b.rect(0,0,w,h,W[0]);for(let y=22;y<h;y+=8)b.rect(0,y,w,1,W[1]);for(let y=16;y<h;y+=16)for(let x=(y>>4&1)*12;x<w;x+=24)b.rect(x,y+6,1,8,W[1]);
    b.rect(0,0,w,13,k);for(let x=0;x<w;x+=8){b.rect(x,1,7,10,R[0]);b.rect(x+5,1,2,10,R[1]);b.rect(x+1,1,4,1,R[2]);b.rect(x+1,2,1,3,R[2]);b.rect(x,6,7,1,R[1])}b.rect(0,13,w,4,W[1]);b.rect(0,12,1,h,k);b.rect(w-1,12,1,h,k);
    for(let y=24,r=0;y<h-20;y+=38,r++)for(let x=10,i=0;x<w-16;x+=30,i++){const on=hsh(i,r,sd)<.55;b.rect(x-2,y-2,16,22,k);b.rect(x,y,12,18,on?hex('#f8c030'):hex('#0c1038'));if(on)b.rect(x,y+12,12,6,hex('#e87018'));b.rect(x+5,y,2,18,k);b.rect(x,y+8,12,2,k);b.rect(x-3,y+20,18,2,R[0])}
    return b}
  // plaster that has come off, damp from below, light from the right
  for(let y=0;y<h;y++)for(let x=0;x<w;x++){const e=Math.min(x,w-1-x),d=hsh(x>>3,y>>3,sd)*.12+hsh(x>>1,y>>1,sd+5)*.1;let v=.62-y/260+d+(x/w-.5)*.22;if(w-1-x<2)v+=.3;if(x<3)v-=.25;const q=hsh(x+(y>>5)*7>>5,y>>5,sd+9)+hsh(x>>2,y>>2,sd)*.16;if(q<.3){const r=y%6===0||(x+(y/6&1)*5)%10===0;v-=r?.26:.1}b.d[y*w+x]=ramp(W,v,x,y)}
  b.rect(0,0,w,14,k);for(let x=0;x<w;x+=8)for(let j=1;j<12;j++)for(let i=0;i<8;i++){const u=(i-3.5)/4,v=.72-u*u*.5+u*.25-(j%6===5?.45:0)-j*.02+(hsh(x>>3,j/6|0,sd)-.5)*.35;if(x+i<w)b.px(x+i,j,ramp(R,v,x+i,j))}
  for(let y=14;y<22;y++)b.shade(0,y,w,1,k,170-(y-14)*22);
  for(let y=28,r=0;y<h-20;y+=38,r++)for(let x=10,i=0;x<w-16;x+=30,i++){const q=hsh(i,r,sd+3);b.rect(x-2,y-2,16,22,W[0]);for(let j=0;j<18;j++)for(let z=0;z<12;z++)b.px(x+z,y+j,ramp(H('#120c28 #2a1a48 #5a2c5c #a84c5c #f08a50'),.16+(z-j+8)/34+(q<.3?-.2:0),z,j));b.rect(x+5,y,2,18,W[1]);b.rect(x,y+8,12,1,W[1]);b.rect(x-3,y+20,18,2,W[3]);b.rect(x-3,y+22,18,1,W[0]);
    if(q>.45){for(let j=0;j<18;j++){b.rect(x+14,y+j+(j>>3),4,1,j%3?TILE1[2][1]:TILE1[2][0]);if(q>.7)b.rect(x-6,y+j,4,1,j%3?TILE1[2][2]:TILE1[2][0])}}if(q<.5){for(let z=0;z<14;z++)leaf(b,x+hsh(z,i,sd)*12,y+18+hsh(z,r,sd+1)*4,.3+hsh(z,2,sd)*.6)}}
  // ivy from the eaves, moss on the tiles
  for(let x=0;x<w;x+=3){const q=hsh(x/14|0,1,sd);if(q>.46){const l=(q-.4)*90*hsh(x,2,sd)+6;for(let y=3;y<l+6;y+=2)leaf(b,x+Math.sin(y*.4+x)*1.5,y,.35+hsh(x,y,sd)*.5+(x/w-.5)*.3);if(hsh(x,7,sd)>.72){b.rect(x,l,2,2,hex('#ff7a6a'));b.px(x+1,l,hex('#ffe0c0'))}}if(hsh(x,3,sd)>.55){b.px(x,1,MOSS[3]);b.px(x+1,1,MOSS[4]);b.px(x,2,MOSS[2]);b.px(x+1,2,MOSS[2])}}
  return b}
function leaf(b,x,y,v){x|=0;y|=0;const c=i=>ramp(MOSS,v+i,x,y);b.px(x,y,c(0));b.px(x+1,y,c(.15));b.px(x,y+1,c(-.2));b.px(x+1,y+1,c(-.05));b.px(x+2,y+1,c(-.25))}
/* ---------- single squares */
function beam(n,w){const b=new Buf(w*T,n?14:10),W=b.w,c=n?H('#3a1c30 #7a4638 #b87848 #f0b870'):H('#05040c #783810 #c87020 #f8c060');
  if(!n){b.rect(0,0,W,7,c[0]);b.rect(1,1,W-2,4,c[2]);b.rect(1,1,W-2,1,c[3]);for(let x=7;x<W;x+=16)b.rect(x,1,2,4,c[1]);b.rect(2,7,4,3,c[0]);b.rect(W-6,7,4,3,c[0])}
  else{for(let y=0;y<7;y++)for(let x=0;x<W;x++)b.px(x,y,y===0?c[3]:y===6?c[0]:ramp(c,.62-y*.07+(hsh(x>>2,y,3)-.5)*.3,x,y));b.rect(0,0,1,7,c[0]);for(let x=2;x<W-2;x+=3)if(hsh(x,0,w)>.5)for(let y=6;y<7+hsh(x,1,w)*8;y+=2)leaf(b,x,y,.3+hsh(x,y,1)*.4)}return b}
const BEAM=[0,1].map(n=>[0,1,2,3,4,5,6].map(w=>w?beam(n,w):null));
const WALLQ=[0,1].map(n=>{const b=new Buf(T,T);if(!n){b.rect(0,0,T,T,hex('#05040c'));const c=H('#6878d8 #98a8f8 #384890');b.rect(0,0,15,7,c[0]);b.rect(0,0,15,1,c[1]);b.rect(0,6,15,1,c[2]);b.rect(0,8,7,7,c[0]);b.rect(8,8,8,7,c[0]);b.rect(0,8,7,1,c[1]);b.rect(8,8,8,1,c[1]);b.rect(0,14,7,1,c[2]);b.rect(8,14,8,1,c[2])}
  else for(let y=0;y<T;y++)for(let x=0;x<T;x++){const r=y>>3,xx=(x+r*8)%16,ed=y%8===0||xx===0,lo=y%8===7||xx===15;b.px(x,y,ed?hex('#f0c088'):lo?hex('#3a1838'):ramp(H('#5a2848 #8a4454 #c07860 #e0a878'),.45+(hsh(x>>1,y>>1,4)-.5)*.5,x,y))}return b});
const THORN=[0,1].map(n=>{const b=new Buf(T,T),c=n?H('#1a2c30 #3a6a48 #88b050 #ff6a70'):H('#05040c #98a8d8 #f0f8f8 #e02840');if(!n)for(const x of[0,5,10]){for(let j=0;j<12;j++){b.rect(x+2-(j>>2),4+j,1+(j>>2)*2,1,c[1]);b.px(x+2-(j>>2)-1,4+j,c[0]);b.px(x+3+(j>>2),4+j,c[0])}b.rect(x+2,4,1,7,c[2])}
  else{const arc=(x0,x1,h,q)=>{for(let i=0;i<=24;i++){const u=i/24,x=x0+(x1-x0)*u,y=15-Math.sin(u*3.14)*h;b.rect(x,y,2,2,i%5===0?c[2]:q);if(i%5===2){const o=u<.5?-1:1;b.px(x+o,y-1,c[2]);b.px(x+o*2,y-2,hex('#e8f0a0'))}}};arc(0,11,11,c[0]);arc(5,15,8,c[1]);arc(-3,7,6,c[1]);arc(9,18,12,c[0]);arc(2,14,4,c[0]);b.rect(5,5,2,2,c[3]);b.rect(12,8,2,2,c[3]);b.px(5,5,hex('#ffd0c0'))}return b});
const PAPER=[0,1].map(n=>{const b=new Buf(14,48),c=n?H('#4a2430 #c89878 #f0d8b0 #d85a50'):H('#05040c #98a8d8 #f0f8f8 #e02840');b.rect(0,0,14,48,c[0]);for(let j=0;j<3;j++){b.rect(2,2+j*15,10,13,c[2]);b.rect(2,12+j*15,10,3,c[1]);b.rect(6,2+j*15,1,13,c[0])}b.disc(7,24,4,c[3]);b.px(5,20,c[3]);b.px(7,19,c[3]);b.px(9,20,c[3]);return b});
const TEA=[0,1].map(n=>{const b=new Buf(40,34),k=INK[n],c=n?H('#8a4a38 #c88040 #ffc870 #2c6a72 #5ab09a'):H('#783810 #c87020 #f8c060 #e02840 #f0f8f8');for(let i=0;i<40;i+=8){b.rect(i,0,8,7,i&8?c[3]:c[4]);b.rect(i+1,7,6,2,i&8?c[3]:c[4])}b.rect(0,0,40,1,k);b.rect(0,9,40,1,k);b.rect(2,9,2,25,k);b.rect(36,9,2,25,k);b.rect(18,20,20,14,k);b.rect(19,22,18,12,c[0]);b.rect(18,20,20,2,c[2]);b.rect(21,24,6,8,c[1]);b.rect(29,24,6,8,c[1]);/* the kettle */b.disc(30,15,4,k);b.disc(30,15,3,c[2]);b.rect(28,10,4,2,k);b.rect(34,13,2,2,k);return b});
const SOIL=[0,1].map(n=>{const b=new Buf(24,12),c=n?H('#3a1c30 #8a4a38 #c88040 #ffc870'):H('#05040c #783810 #c87020 #f8c060');b.rect(0,2,24,10,c[0]);b.rect(1,3,22,3,c[2]);b.rect(2,6,20,5,c[1]);b.rect(1,3,22,1,c[3]);b.rect(3,1,18,2,n?hex('#4a2c3a'):hex('#583010'));return b});
const SPROUT=spr(['..k...k..','.kGk.kGk.','kGGGkGGGk','.kkGkGkk.','...kGk...','....G....','....G....'],{k:INK[0],G:hex('#38b048')});
/* ---------- the pomegranate tree of the new night */
const TREE=(()=>{const b=new Buf(11*T,10*T),k=hex('#24102a'),bark=H('#3a1c30 #6a3a3c #a86a4c #e8b078');const X=150*T+8-145*T,lim=(x0,y0,x1,y1,w0,w1,bend)=>{for(let i=0;i<=60;i++){const q=i/60,x=x0+(x1-x0)*q+Math.sin(q*3.1)*bend,y=y0+(y1-y0)*q,w=w0+(w1-w0)*q;b.disc(x,y,w/2+1,(a,c,u,v)=>b.at(a,c)||k)}for(let i=0;i<=60;i++){const q=i/60,x=x0+(x1-x0)*q+Math.sin(q*3.1)*bend,y=y0+(y1-y0)*q,w=w0+(w1-w0)*q;b.disc(x,y,w/2,(a,c,u)=>ramp(bark,.42+u*.4+(hsh(a>>1,c>>2,8)-.5)*.3,a,c))}};
  // y: square 2 of the map is the top of the picture
  const Y=r=>(r-2)*T;lim(X,Y(11)+4,X+6,Y(4),17,6,7);lim(X+4,Y(10),X+62,Y(9)+5,8,3,0);lim(X+6,Y(8),X-46,Y(7)+5,7,3,0);lim(X+5,Y(6),X+80,Y(5)+5,6,3,0);
  const blob=(cx,cy,rx,ry,sd)=>{for(let p=0;p<2;p++)for(let i=0;i<rx*ry*.55;i++){const a=hsh(i,1,sd)*6.283,r=Math.sqrt(hsh(i,2,sd)),x=cx+Math.cos(a)*r*rx,y=cy+Math.sin(a)*r*ry;if(!p)b.rect(x-1,y-1,4,4,k);else leaf(b,x,y,.5+Math.cos(a)*r*.25-Math.sin(a)*r*.38+(hsh(i,3,sd)-.5)*.25)}for(let i=0;i<rx*ry/60;i++){const x=cx+(hsh(i,5,sd)-.5)*rx*1.5,y=cy+(hsh(i,6,sd)-.3)*ry;b.disc(x,y,3.6,k);b.disc(x,y,2.6,(a,c,u,v)=>ramp(H('#7a1438 #d8344a #ff8a5c #ffe0b0'),.4+u*.35-v*.35,a,c));b.rect(x-1,y+3,1,2,hex('#d8344a'));b.rect(x+1,y+3,1,2,hex('#d8344a'))}};
  blob(X+4,Y(4)-4,44,17,1);blob(X+50,Y(9)+8,38,8,2);blob(X-30,Y(7)+8,30,8,3);blob(X+58,Y(5)+8,40,8,4);return b})();
const BOUGH=[0,0,0,1,1,1].map((_,w)=>{if(!w)return null;const b=new Buf(w*T,6);for(let x=0;x<w*T;x++){b.px(x,0,MOSS[4]);b.px(x,1,MOSS[3]);b.px(x,2,x&1?MOSS[2]:MOSS[3]);if(x%3)b.px(x,3,MOSS[1]);if(x%5<2)b.px(x,4,MOSS[1])}return b});
/* ---------- skies */
const SKW=640;
/** A row of roofs, domes and chimneys, the clock tower among them: a strip that closes on itself. */
function skyline(n,sd,h,col,rim,lit,tower){const b=new Buf(SKW,h),top=new Int16Array(SKW).fill(h);const up=(x,y)=>{x=((x%SKW)+SKW)%SKW;if(y<top[x])top[x]=Math.max(0,y)};let x=0,i=0;
  while(x<SKW){const w=22+hsh(i,1,sd)*40|0,y=h*.42+hsh(i,2,sd)*h*.34|0,q=hsh(i,3,sd);for(let j=0;j<w;j++){const u=(j-w/2)/(w/2);up(x+j,q<.3?y-Math.sqrt(1-u*u)*w*.42:q<.75?y-(1-Math.abs(u))*w*.3:y)}if(q<.3)for(let j=0;j<8;j++)up(x+(w>>1),y-w*.42-j);if(q>.5){const c=x+w*.7|0;for(let j=0;j<4;j++)up(c+j,y-14)}x+=w;i++}
  if(tower){const c=tower;for(let j=-11;j<=11;j++)up(c+j,h*.2);for(let j=-14;j<=14;j++)if(n?j<8:1)up(c+j,h*.14);for(let j=-9;j<=9;j++)if(!n||j<4)up(c+j,h*.14-(9-Math.abs(j))*1.5)}
  for(let a=0;a<SKW;a++)for(let y=top[a];y<h;y++)b.d[y*SKW+a]=typeof col==='function'?col(a,y,y-top[a],h):col;
  if(rim)for(let a=0;a<SKW;a++){const z=top[a];if(top[(a+1)%SKW]>z)b.rect(a,z,1,Math.min(5,top[(a+1)%SKW]-z),rim);b.px(a,z,rim)}
  if(lit)for(let a=6;a<SKW;a+=9)for(let y=h*.5|0;y<h-4;y+=11)if(hsh(a,y,sd)<.3&&b.at(a-2,y-4)&&b.at(a+4,y-4)){b.rect(a,y,3,4,lit)}
  if(tower){const y=h*.2+15;b.disc(tower,y,8,n?hex('#ffe0a0'):hex('#f0f8f8'));b.disc(tower,y,7,n?hex('#f0a060'):hex('#f8c030'));const k=n?hex('#5a2450'):INK[0];b.line(tower,y,tower,y-5,k);b.line(tower,y,tower+3,y-4,k);b.px(tower,y,k)}
  return b}
const DEEP=H('#3a1650 #5c2458');
const SKYL=[[skyline(0,11,110,hex('#1c2878'),0,hex('#98a8f8'),210),skyline(0,23,84,hex('#0e1448'),0,hex('#f8c030'),0)],
  [skyline(1,11,124,(x,y,d,h)=>ramp(H('#a04468 #c8606a #f08c68'),y/h*.95,x,y),hex('#ffc080'),0,210),skyline(1,37,98,(x,y,d,h)=>ramp(H('#5c2458 #803460 #a84864'),y/h*.9,x,y),hex('#e87a60'),hex('#ffb060'),0),skyline(1,23,74,(x,y,d,h)=>ramp(H('#2c1240 #44204e #6a3058'),y/h*.8,x,y),hex('#a04c60'),0,0)]];
for(const[s,c]of[[SKYL[1][1],.5],[SKYL[1][2],.8]])for(let i=0;i<SKW/9;i++){const x=i*9+hsh(i,1,77)*6,y=s.h*(.34+hsh(i,2,77)*.4);if(hsh(i>>2,3,77)<.55)for(let j=0;j<20;j++){const a=hsh(j,i,5)*6.28,r=Math.sqrt(hsh(j,i,6))*9;s.rect(x+Math.cos(a)*r,y+Math.sin(a)*r*.7,3,2,ramp(c<.6?H('#4c2856 #70405c #b06a60'):H('#1e1236 #34244a #5a4052'),.5+Math.cos(a)*r/22-Math.sin(a)*r/22,x+j,y))}}
/** The sky behind it all, for a window of this size. */
const SKYC={};
function sky(n,w,h){const k=n+'.'+w+'.'+h;if(SKYC[k])return SKYC[k];const b=new Buf(w,h);if(!n){const c=H('#05061c #0a0e38 #101a58');for(let y=0;y<h;y++)b.rect(0,y,w,1,c[y<h*.3?0:y<h*.58?1:2]);for(const q of[.3,.58])for(let x=0;x<w;x+=2)b.px(x,h*q|0,c[q<.5?0:1]);for(let i=0;i<w*h/900;i++){const x=hsh(i,1,3)*w,y=hsh(i,2,3)*h*.7;b.px(x,y,hex(i%3?'#6878d8':'#f0f8f8'));if(i%11===0){b.px(x-1,y,hex('#6878d8'));b.px(x+1,y,hex('#6878d8'));b.px(x,y-1,hex('#6878d8'));b.px(x,y+1,hex('#6878d8'))}}
    const mx=w*.74|0,my=h*.24|0,r=Math.min(w,h)*.13|0;b.disc(mx,my,r,hex('#f0f8f8'));b.disc(mx-r*.3,my+r*.2,r*.3,hex('#98a8d8'));b.disc(mx+r*.4,my-r*.3,r*.2,hex('#98a8d8'));b.disc(mx+r*.3,my+r*.5,r*.14,hex('#98a8d8'))}
  else{const c=H('#170c38 #2c1450 #561e60 #943062 #d85458 #f89050 #ffd080');for(let y=0;y<h;y++)for(let x=0;x<w;x++)b.d[y*w+x]=ramp(c,Math.pow(y/h,1.1)*1.25,x,y);for(let i=0;i<w*h/1400;i++)b.px(hsh(i,1,9)*w,hsh(i,2,9)*h*.34,hex(i%4?'#a070b0':'#ffe0c0'));
    const mx=w*.68|0,my=h*.33|0,r=Math.min(w,h)*.23|0;b.glow(mx,my,r*2.6|0,hex('#ff9858'),150);b.disc(mx,my,r,(x,y,u,v)=>{let q=.82-v*.22+(hsh(x>>2,y>>2,1)-.5)*.1;for(const[a,d,z]of[[-.35,.2,.3],[.4,-.35,.2],[.25,.45,.16],[-.1,-.5,.13]])if((u-a)**2+(v-d)**2<z*z)q-=.24;return ramp(H('#e86a50 #ff9c58 #ffc878 #fff0b8'),q,x,y)});
    // long thin clouds over the moon
    for(let i=0;i<9;i++){const y=my-r+i*r*.32+hsh(i,1,4)*6,x=mx-r*2+hsh(i,2,4)*r*2.4,l=r*(.8+hsh(i,3,4)*1.5);for(let a=0;a<l;a++){const th=Math.sin(a/l*3.14)*(1+hsh(i,4,4)*3)+.5;for(let j=0;j<th;j++)b.px(x+a,y+j,ramp(H('#8a2c60 #c84c5c #f88858'),.3+j*.2+a/l*.3,x+a|0,y+j|0))}}}
  return SKYC[k]=b}
const CLOUD=(()=>{const b=new Buf(SKW,40);for(let i=0;i<16;i++){const x=hsh(i,1,55)*SKW,y=8+hsh(i,2,55)*24,l=30+hsh(i,3,55)*70;for(let a=0;a<l;a++){const th=Math.sin(a/l*3.14)*(3+hsh(i,4,55)*4)*(.7+.3*Math.sin(a*.3+i));for(let j=0;j<th;j++){const X=(x+a)%SKW|0;if(j/th<.55||dith(X,j)>.45)b.px(X,y-j,hex(j>th-2?'#ffb070':'#b84460'))}}}return b})();
/* ---------- the drummer of the watch */
const PDR=[H('#05040c #2868c8 #1c2a80 #2868c8 #f8b890 #f8b890 #e8e8f8 #f8c030 #e02840 #8a1030 #c87020'),H('#0e1628 #2c6a72 #1a3c54 #6ac0a0 #14182c #24304c #a8b898 #e0a048 #b04858 #5a2048 #8a5a48')];
/** x,y: between his feet. a: the arm with the mallet, 0 hanging .. 1 raised; sq: how far he is pressed together */
function drummer(b,x,y,f,n,o={}){const c=PDR[n],a=o.a||0,sq=o.sq||0,st=o.st||0,w=o.w,P=(X,Y)=>[x+X*f,y+Y+sq*(-Y/46)*9],C=i=>w||c[i],ov=(X,Y,rx,ry,i)=>{const[p,q]=P(X,Y);b.oval(p,q,rx,ry,C(i))},vol=(X,Y,rx,ry,l,d,hi)=>{const[p,q]=P(X,Y);b.oval(p,q,rx,ry,w||(n?(i,j,u,v)=>ramp([c[d],c[l],c[hi]],.45+u*.38-v*.3,i,j):(i,j,u,v)=>u*f<-.55?c[d]:c[l]))};
  for(const[X,s]of[[-9,st],[8,-st]]){const[p,q]=P(X+s*4,-3);b.rect(p-5,q-9,11,10,C(0));b.rect(p-4,q-8,9,6,C(6));b.rect(p-5+(f>0?0:-3),q-1,14,4,C(0));b.rect(p-4+(f>0?0:-3),q-1,12,3,C(9))}
  ov(-2,-25,18,18,0);vol(-2,-25,17,17,1,2,3);{const[p,q]=P(-2,-14);b.rect(p-16,q-1,33,5,C(0));b.rect(p-15,q,31,3,C(7))}
  // head and turban
  ov(0,-46,10,9,0);vol(0,-46,9,8,4,4,5);ov(-1,-53,13,7,0);vol(-1,-53,12,6,6,n?1:6,6);for(let i=-2;i<3;i++){const[p,q]=P(-1+i*5,-54);b.line(p-3,q+3,p+3,q-3,C(0))}ov(4,-59,3,4,0);ov(4,-59,2,3,8);
  {const[p,q]=P(4,-46);const e=w||(n?hex('#ffb040'):c[0]);b.rect(p-1,q,2,n?2:3,e);b.rect(p+5*f-1,q,2,n?2:3,e);if(n)b.glow(p+2*f,q,9,hex('#ffb040'),120);b.rect(p-5,q+5,13,3,C(n?2:0));b.rect(p-7,q+4,3,2,C(n?2:0));b.rect(p+6,q+4,3,2,C(n?2:0))}
  // the drum
  ov(15,-22,8,15,0);ov(15,-22,7,14,8);ov(19,-22,6,14,0);vol(19,-22,5,13,6,6,n?7:6);for(let i=-1;i<2;i++){const[p,q]=P(10,-22+i*7);b.line(p,q,p+5*f,q+3,C(7))}
  // arm and mallet
  const g=.9-a*3.1,[sx,sy]=P(-6,-33),ex=sx+Math.cos(g)*15*f,ey=sy+Math.sin(g)*15;b.line(sx,sy,ex,ey,C(0),9);b.line(sx,sy,ex,ey,C(1),6);const mx=ex+Math.cos(g-.35)*17*f,my=ey+Math.sin(g-.35)*17;b.line(ex,ey,mx,my,C(0),5);b.line(ex,ey,mx,my,C(10),2.5);b.disc(mx,my,8,C(0));b.disc(mx,my,6.6,C(n?6:8));b.disc(ex,ey,3.5,C(4));
  if(n&&!w)for(let i=0;i<12;i++){const[p,q]=P(-14+hsh(i,1,8)*20,-38+hsh(i,2,8)*26);leaf(b,p,q,.3+hsh(i,3,8)*.6)}
  return[mx,my]}
/* ---------- the name of the game */
const LOGO=(()=>{const g=['ooo.....ooo....ooooo....oooooooo..','oooo....ooo...ooooooo...ooooooooo.','ooooo...ooo..oooo.oooo..ooo....ooo','oooooo..ooo..ooo...ooo..ooo....ooo','ooo.ooo.ooo..ooo.s.ooo..ooo....ooo','ooo..oooooo..oo..ss.oo..ooooooooo.','ooo...ooooo..oo.sss.oo..oooooooo..','ooo....oooo..oo.sss.oo..ooo.ooo...','ooo.....ooo..oo..s..oo..ooo..ooo..','ooo.....ooo..ooooooooo..ooo...ooo.','ooo.....ooo..ooooooooo..ooo....ooo','ooo.....ooo..ooo...ooo..ooo....ooo'];return g})();
function logo(b,cx,y,n){const w=LOGO[0].length*n,x=Math.round(cx-w/2),cut=LOGO[0].length/2,each=f=>LOGO.forEach((r,j)=>{for(let i=0;i<r.length;i++)if(r[i]!=='.')f(i,j,r[i])});
  each((i,j)=>{b.rect(x+i*n-2,y+j*n-2,n+4,n+4+n,hex('#0c0618'))});each((i,j,q)=>b.rect(x+i*n,y+j*n+n,n,n,q==='s'?hex('#5a0c28'):i+j*.5<cut+3?hex('#384890'):hex('#8a2c3c')));
  each((i,j,q)=>{for(let a=0;a<n;a++)for(let d=0;d<n;d++){const X=x+i*n+a,Y=y+j*n+d;b.px(X,Y,q==='s'?ramp(H('#9a1840 #e8304c #ff9a80'),.75-(j*n+d)/(9*n)*.6,X,Y):i+j*.5<cut+3?(j<4?hex('#f0f8f8'):j<8?hex('#98a8f8'):hex('#6878d8')):ramp(H('#d8344a #f88848 #ffd070 #fff4c8'),1-(j*n+d)/(12*n),X,Y))}});
  // the crown of the fruit, over the A
  const ax=x+17.5*n;for(const q of[-3,0,3]){b.rect(ax+(q-1)*n-1,y-3*n-(q?0:n)-1,2*n+2,3*n+(q?0:n)+1,hex('#0c0618'))}for(const q of[-3,0,3]){b.rect(ax+(q-1)*n,y-2*n-(q?0:n),2*n,2*n+(q?0:n),hex('#e8304c'));b.rect(ax+(q-.5)*n,y-3*n-(q?0:n),n,n,hex('#ff8a5c'))}}
