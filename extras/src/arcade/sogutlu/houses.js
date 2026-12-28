'use strict';
/* Houses: plaster, timber, tiles. o = {w,h wall,r roof height,wall,roof,door,win:[[x,y,shutters,box]],up:[x,w] bay window,...} */
const TILE=R('#6a2a2c','#96402f','#bf5c38','#dc8048','#f0a968'),TILE2=R('#5a2c2c','#7d4034','#a05a40','#bd7a52','#d8a074'),TILE3=R('#6d2834','#9a3b3c','#c65546','#e27a58','#f6ac80'),SLATE=R('#2e3046','#454a63','#626a82','#8791a2','#b3bcc4'),THATCH=R('#6a4a2a','#8f6a36','#b58f48','#d3b261','#ecd48c'),PLAS={ak:R('#a8957f','#cbb99c','#e6d8ba','#f5ebd3','#fffbec'),mavi:R('#5d7d92','#7fa3b2','#a4c4cb','#c4dcdb','#e4f1ea'),gul:R('#9a5f5c','#bd8076','#d9a394','#ecc3b1','#f9e0cf'),sari:R('#a5793e','#c99c50','#e4bf6d','#f2d894','#fdedbf'),yesil:R('#5a7558','#7c9673','#a0b691','#c1d1ae','#e0e8cc'),tas:STONE};
const LIT=C('#ffd98a');
function win(p,x,y,o={}){const w=o.w||10,h=o.h||11;p.rect(x-1,y-1,w+2,h+2,WOOD[1]);p.rect(x,y,w,h,GLASS[1]);for(let j=0;j<h;j++)for(let i=0;i<w;i++){const d=i+j;p.set(x+i,y+j,GLASS[d<4?3:d<7?2:d<9?3:d<13?1:0])}p.vl(x+(w>>1),y,h,WOOD[3]).hl(x,y+(h>>1),w,WOOD[3]);p.hl(x,y,w,GLASS[0]);
 if(o.sh){const c=ramp5(o.sh);for(const s of[x-6,x+w+1]){p.rect(s,y-1,5,h+2,c[2]);for(let j=1;j<h+1;j+=2)p.hl(s+1,y-1+j,3,c[1]);p.vl(s,y-1,h+2,c[3]).vl(s+4,y-1,h+2,c[0])}}
 p.rect(x-2,y+h+1,w+4,2,WOOD[3]).hl(x-2,y+h+2,w+4,WOOD[1]);if(o.box){p.rect(x-1,y+h-1,w+2,3,'#9a4c34').hl(x-1,y+h+1,w+2,'#6d3028');for(let i=0;i<w+2;i++){const q=h2(i,x,9);p.set(x-1+i,y+h-2,q>.5?PAL[1].tree[3]:PAL[1].tree[1]);if(q>.6)p.set(x-1+i,y+h-3,o.box)}}
 if(o.cur){const c=C(o.cur);p.rect(x,y+1,2,h-2,c).rect(x+w-2,y+1,2,h-2,c);p.hl(x,y+1,w,c)}}
function door(p,x,y,w,h,col,o={}){const c=ramp5(col||'#7c4a30');p.rect(x-2,y-2,w+4,h+2,WOOD[1]);p.vl(x-2,y-2,h+2,WOOD[2]);p.hl(x-2,y-2,w+4,WOOD[3]);for(let i=0;i<w;i++)for(let j=0;j<h;j++)p.set(x+i,y+j,c[i%4===3?0:i%4===0?3:2]);p.hl(x,y,w,c[0]);p.rect(x+1,y+4,w-2,1,IRON[1]).rect(x+1,y+h-5,w-2,1,IRON[1]);p.rect(x+w-3,y+(h>>1),2,2,'#e8c060');if(o.glass){p.rect(x+2,y+3,w-4,6,GLASS[2]);p.set(x+3,y+4,GLASS[4]).set(x+4,y+4,GLASS[4]);p.vl(x+(w>>1),y+3,6,c[1])}p.rect(x-3,y+h,w+6,2,STONE[3]).hl(x-3,y+h+1,w+6,STONE[1])}
function roof(p,x,y,w,h,ins,rp,s=1){for(let j=0;j<h;j++){const f=j/(h-1),a=Math.round(ins*(1-f));for(let i=a;i<w-a;i++){const lh=ins?i-a<(ins*.0):0;let row=Math.floor(j/5),m=j%5,u=(i+(row&1)*3)%6,q=h2(((i+(row&1)*3)/6)|0,row,s);let k=m===4?0:u===0?1:u<3?3:2;if(m===0&&k>0&&u>0)k++;if(q>.82)k=Math.min(4,k+1);else if(q<.18)k=Math.max(0,k-1);let c=rp[clamp(k,0,4)];if(i-a<2)c=rp[3];if(w-a-i<=2)c=rp[1];if(j>h-3)c=dk(c,.12);p.set(x+i,y+j,c)}}
 for(let i=ins-1;i<w-ins+1;i++){p.set(x+i,y-1,rp[4]);p.set(x+i,y,rp[(i%5)===0?1:3]);p.set(x+i,y+1,rp[(i%5)===0?0:2])}
 p.rect(x-1,y+h,w+2,1,dk(rp[0],.3)).rect(x,y+h+1,w,1,WOOD[1])}
function wall(p,x,y,w,h,rp,s,o={}){for(let j=0;j<h;j++)for(let i=0;i<w;i++){let c;if(rp===STONE||o.stone)c=stone(x+i,y+j,STONE,10,7,s,.1);else{const n=vn(i/9,j/7,s)*.7+vn(i/3,j/3,s)*.3;c=rp[n<.3?2:n>.66?4:3];if(j<4)c=dk(c,.34-j*.06);if(i>w-4)c=dk(c,.12);if(vn(i/6,j/5,s+9)>.86)c=o.br?((j%3===0||(i+(j/3|0)*2)%5===0)?C('#8a4a3a'):C('#b56a4c')):rp[2]}p.set(x+i,y+j,c)}
 if(!o.nob)for(let j=h-6;j<h;j++)for(let i=0;i<w;i++)p.set(x+i,y+j,dk(stone(x+i,y+j,STONE,8,5,s+3,.12),j===h-1?.35:0));
 if(o.tim){const b=(a,b2,c,d)=>{p.rect(x+a,y+b2,c,d,WOOD[1]);if(c<=3)p.vl(x+a,y+b2,d,WOOD[2]);else p.hl(x+a,y+b2,c,WOOD[2])};b(0,0,3,h-6);b(w-3,0,3,h-6);b(0,h-8,w,2);for(const q of o.tim)b(q,0,2,h-6)}}
function chimney(p,x,y,h){for(let j=0;j<h;j++)for(let i=0;i<8;i++)p.set(x+i,y+j,(j%4===3||(i+(j>>2)*3)%6===5)?C('#6d3a34'):i<3?C('#c87858'):C('#a45844'));p.rect(x-1,y-2,10,3,STONE[3]).hl(x-1,y,10,STONE[1]);p.rect(x+2,y-2,4,1,'#1c1226')}
function house(o){return(sea,v)=>{const w=o.w*16,rh=o.r||34,wh=o.h||32,W=w+12,H=rh+wh+16,p=P(W,H),x=6,y=12,rp=o.roof||TILE;const wy=y+rh-3;
 wall(p,x,wy,w,wh+3,PLAS[o.wall||'ak'],o.s||3,{tim:o.tim,br:o.br,stone:o.wall==='tas'});
 const L_=[],top=[];if(o.chim)chimney(p,x+o.chim,y-9,20);roof(p,x-4,y,w+8,rh,o.ins===undefined?14:o.ins,rp,o.s||3);
 const dx=x+(o.door===undefined?(w>>1)-7:o.door);if(o.door!==-1){door(p,dx,wy+wh+3-(o.dh||22),o.dw||14,(o.dh||22)-2,o.dc,{glass:o.glass});if(o.awn){const c=[C(o.awn),C('#f5ead2')];for(let i=-6;i<20;i++)for(let j=0;j<7;j++)p.set(dx+i,wy+wh-27+j+(j===6?0:0),j===6&&(i&3)===3?0:dk(c[(i+6>>2)&1],j===0?0:j>4?.3:.1))}}
 for(const q of o.win||[]){const k={sh:q[2],box:q[3]&&sea<3?q[3]:0,cur:q[4]||'#e8d8b8'};win(p,x+q[0],wy+q[1],k);L_.push([x+q[0],wy+q[1],10,11])}
 if(o.bay){const[bx,bw]=o.bay,by=y+rh-20;p.rect(x+bx-1,by-1,bw+2,26,WOOD[1]);wall(p,x+bx,by,bw,22,PLAS[o.baywall||o.wall||'ak'],(o.s||3)+5,{nob:1,tim:[]});p.rect(x+bx-1,by+21,bw+2,3,WOOD[2]).hl(x+bx-1,by+23,bw+2,WOOD[0]);for(let i=2;i<bw-2;i+=7)p.rect(x+bx+i,by+24,2,3,WOOD[1]);roof(p,x+bx-3,by-11,bw+6,11,5,rp,9);const n=bw>34?3:2,sp=bw/n;for(let i=0;i<n;i++){const wx=Math.round(x+bx+sp*(i+.5)-4);win(p,wx,by+5,{w:8,h:11,cur:'#e8d8b8',box:sea<3&&o.baybox});L_.push([wx,by+5,8,11])}}
 if(o.sign){const s=P(18,16);s.rect(0,2,18,12,WOOD[1]).rect(1,3,16,10,WOOD[3]).hl(1,3,16,WOOD[4]);SIGN[o.sign](s);p.vl(dx+20,wy+4,3,IRON[1]);p.put(s,dx+18,wy+5)}
 if(o.vine&&sea<3){const g=PAL[sea].tree,r=rng(o.s||4);for(let i=0;i<150;i++){const a=r(),yy=wy+wh-a*(wh+6),xx=x+(r()*12*(1-a*.4));p.rect(xx,yy,2,1,g[1+(r()*3|0)])}}
 if(o.x)o.x(p,x,wy,w,wh,sea,L_);
 p.outline(.6);if(sea===3)snowRoof(p,x-4,y,w+8,rh);
 return{p:under(p,W/2,H-3,W/2-1,4),ax:W>>1,ay:H-4,lit:L_,door:[dx+7-(W>>1)],smoke:o.chim?[x+o.chim+4-(W>>1),y-12-(H-4)]:0,top:1}}}
function snowRoof(p,x,y,w,h){const W=R('#c3d3ea','#dde8f5','#f3f8fd','#ffffff');for(let i=x-1;i<x+w+1;i++){const n=h*.62+vn(i/7,3,8)*h*.42;for(let j=y-3;j<y+n;j++){const c=p.get(i,j);if(!c)continue;const f=(j-y)/n;p.set(i,j,W[f>.9?0:f>.8?1:((j-y)%5===4&&h2(i>>1,j,3)>.55)?1:h2(i>>2,j>>2,4)>.7?2:3])}}p.snow(.6,3)}
const SIGN={
 bread(s){s.ell(9,8,5,3,'#b5743a').ell(9,7,4,2,'#e0a860');s.line(7,6,8,8,'#8a4f2a').line(10,6,11,8,'#8a4f2a')},
 anvil(s){s.rect(4,5,10,3,IRON[1]).rect(7,8,4,2,IRON[1]).rect(5,10,8,2,IRON[0]).hl(4,5,10,IRON[3])},
 cup(s){s.rect(6,5,5,6,'#f4ead6').rect(11,6,2,3,'#f4ead6').rect(6,5,5,1,'#5a3020').hl(5,11,7,'#c9b48e')},
 bag(s){s.ell(9,9,4,3.5,'#c9a05a').rect(7,4,4,2,'#a87f3e').set(8,8,'#7a5528').set(10,9,'#7a5528')},
 fish(s){s.ell(8,8,4,2.5,'#7fb0c4').poly([[11,8],[15,5],[15,11]],'#5a8fa8').set(6,7,'#1c1226')},
 saw(s){s.poly([[4,6],[13,8],[13,10],[4,10]],IRON[3]).rect(12,6,3,5,WOOD[1])},
 cross(s){s.ell(9,8,5,5,'#f4ead6').rect(8,5,3,7,'#3f8a52').rect(6,7,7,3,'#3f8a52')},
 yarn(s){s.ell(9,8,4.5,4,'#c84f6a').line(6,6,11,10,'#e88aa0').line(6,9,10,5,'#8f2f4a')},
 post(s){s.rect(4,4,10,8,'#f4ead6').line(4,4,9,8,'#a8957f').line(13,4,9,8,'#a8957f')},
 book(s){s.rect(4,5,5,7,'#f4ead6').rect(9,5,5,7,'#e6d8ba').vl(9,5,7,'#8a6a4a')},
 paw(s){s.ell(9,10,3,2,'#6d4634').rect(5,6,2,2,'#6d4634').rect(8,5,2,2,'#6d4634').rect(11,6,2,2,'#6d4634')},
 clock(s){s.ell(9,8,5,5,'#f4ead6').line(9,8,9,4,'#1c1226').line(9,8,12,9,'#1c1226')}};
/* the village */
OB.h_home=house({w:6,r:36,h:32,wall:'ak',s:4,chim:70,door:30,dc:'#4f7a52',tim:[24,48],win:[[7,10,'#4f7a52','#e8604a'],[60,10,'#4f7a52','#e8604a']],vine:1});
OB.h_home2=house({w:7,r:40,h:34,wall:'ak',s:4,chim:84,door:50,dc:'#4f7a52',tim:[44,68],bay:[4,36],baybox:'#e8604a',win:[[78,11,'#4f7a52','#e8604a']],vine:1});
OB.h_bakkal=house({w:7,r:36,h:32,wall:'sari',s:7,door:48,dc:'#8a3f36',glass:1,awn:'#b8443a',sign:'bag',win:[[8,11,0,0],[26,11,0,0],[93,11,'#8a3f36','#fff0f4']]});
OB.h_kahve=house({w:7,r:36,h:32,wall:'mavi',s:8,chim:14,door:49,dc:'#3f5f86',glass:1,sign:'cup',bay:[70,36],baybox:'#f2c84a',win:[[10,11,'#3f5f86','#f2c84a'],[30,11,0,0]]});
OB.h_firin=house({roof:TILE2,w:6,r:34,h:32,wall:'gul',s:9,chim:10,door:41,dc:'#7a4632',sign:'bread',br:1,win:[[10,11,'#7a4632','#ffffff'],[81,11,0,0]]});
OB.h_demir=house({w:7,r:32,h:32,wall:'tas',roof:SLATE,s:5,chim:86,door:20,dc:'#4a3a3a',sign:'anvil',win:[],x(p,x,y,w,h,sea,L){p.rect(x+62,y+9,38,h-7,'#1c1226');for(let j=0;j<h-7;j++)for(let i=0;i<38;i++){const d=Math.hypot(i-20,j-22);if(d<15)p.set(x+62+i,y+9+j,d<4?C('#fff0a8'):d<7?C('#ffb84a'):d<10?C('#d8602c'):C('#6d2a2a'))}p.rect(x+60,y+7,42,3,WOOD[2]).hl(x+60,y+9,42,WOOD[0]);p.vl(x+60,y+8,h-6,WOOD[2]).vl(x+61,y+8,h-6,WOOD[1]).vl(x+101,y+8,h-6,WOOD[1]);p.rect(x+66,y+h-6,14,3,IRON[2]).hl(x+66,y+h-6,14,IRON[4]).rect(x+70,y+h-3,6,3,IRON[1]);L.push([x+64,y+11,34,h-10,1])}});
OB.h_marangoz=house({roof:TILE2,w:6,r:34,h:32,wall:'yesil',s:11,door:36,dc:'#8a5a34',sign:'saw',tim:[22,66],win:[[6,11,0,0],[81,11,0,'#f4a8b8']]});
OB.h_oda=house({roof:TILE3,w:9,r:42,h:36,wall:'ak',s:12,chim:120,door:64,dw:18,dh:26,dc:'#7a3a34',glass:1,tim:[40,102],bay:[50,46],baybox:'#e8604a',win:[[12,14,'#7a3a34','#fff0f4'],[122,14,'#7a3a34','#fff0f4']]});
OB.h_okul=house({w:7,r:36,h:32,wall:'sari',roof:SLATE,s:13,door:49,dc:'#3f6a58',sign:'book',win:[[8,11,'#3f6a58'],[30,11],[93,11,'#3f6a58']]});
OB.h_doktor=house({w:6,r:34,h:32,wall:'ak',s:14,door:41,dc:'#3f7a7a',sign:'cross',win:[[10,11,'#3f7a7a','#ffffff'],[81,11,0,'#ffffff']]});
OB.h_terzi=house({roof:TILE3,w:6,r:34,h:32,wall:'gul',s:15,door:20,dc:'#6a3f6a',sign:'yarn',chim:74,win:[[67,11,'#6a3f6a','#c0b6f6']]});
OB.h_saat=house({w:5,r:32,h:32,wall:'yesil',s:16,door:32,dc:'#4a4a5a',sign:'clock',win:[[10,11,'#4a4a5a']]});
OB.h_nine=house({roof:TILE2,w:5,r:32,h:28,wall:'mavi',s:17,chim:8,door:32,dc:'#a2603a',vine:1,win:[[13,9,'#a2603a','#e8604a'],[60,9,0,'#f2c84a']]});
OB.h_posta=house({roof:TILE3,w:5,r:32,h:30,wall:'sari',s:18,door:14,dc:'#a24a34',sign:'post',win:[[60,10,'#a24a34']]});
OB.h_balik=house({w:5,r:30,h:30,wall:'mavi',roof:SLATE,s:19,door:32,dc:'#8a6a4a',sign:'fish',win:[[10,10,0,0]]});
OB.h_vet=house({w:6,r:34,h:32,wall:'yesil',s:20,door:41,dc:'#5a6a3a',sign:'paw',chim:76,win:[[10,11,'#5a6a3a','#f2c84a'],[81,11]]});
OB.h_coban=house({w:4,r:30,h:26,wall:'tas',roof:THATCH,s:21,chim:46,door:14,dc:'#6a4a34',win:[[42,8]]});
OB.h_maden=house({w:5,r:30,h:28,wall:'tas',roof:SLATE,s:22,chim:60,door:32,dc:'#5a3a34',win:[[10,9,0,0]]});
OB.h_ozan=house({w:5,r:32,h:30,wall:'sari',roof:THATCH,s:23,door:32,dc:'#c08a3a',vine:1,win:[[10,10,0,'#c0b6f6']]});
OB.h_ahir=house({roof:TILE2,w:7,r:42,h:36,wall:'gul',s:24,door:42,dw:28,dh:28,dc:'#8a4636',ins:8,win:[[12,14],[92,14]],x(p,x,y){p.line(x+42,y+12,x+69,y+37,'#e8d8b8',2).line(x+69,y+12,x+42,y+37,'#e8d8b8',2)}});
OB.h_kumes=house({w:5,r:30,h:28,wall:'sari',s:25,door:33,dh:20,dc:'#8a5a34',ins:8,win:[[10,9],[58,9]]});
OB.h_mill=(sea,v)=>{const W=132,H=150,p=P(W,H),x=14,w=104,wy=52,wh=88;// v 0 closed, 1 open
 wall(p,x,wy+38,w,wh-40,STONE,31,{stone:1,nob:1});wall(p,x-3,wy,w+6,40,PLAS.ak,33,{nob:1,tim:[20,48,76]});p.rect(x-4,wy+38,w+8,3,WOOD[2]).hl(x-4,wy+40,w+8,WOOD[0]);for(let i=2;i<w;i+=12)p.rect(x+i,wy+41,3,4,WOOD[1]);chimney(p,x+18,4,20);roof(p,x-8,12,w+16,42,20,TILE,30);
 const l=[[x+7,wy+13],[x+31,wy+13],[x+59,wy+13],[x+86,wy+13]];l.forEach(q=>win(p,q[0],q[1],{sh:0,box:sea<3&&v?'#e8604a':0,cur:'#e8d8b8'}));door(p,x+44,wy+wh-26,18,24,'#5a6f86',{});p.rect(x+43,wy+wh-30,20,3,STONE[4]);if(!v){p.line(x+40,wy+wh-6,x+66,wy+wh-20,WOOD[3],3).line(x+40,wy+wh-20,x+66,wy+wh-6,WOOD[2],3)}
 win(p,x+14,wy+56,{});win(p,x+80,wy+56,{});
 if(sea<3){const g=PAL[sea].tree,r=rng(8);for(let i=0;i<420;i++){const a=r()*r(),yy=wy+wh-2-a*92,xx=x+w-3-r()*(22-a*10)+Math.sin(yy/6)*3;p.rect(xx,yy,2,1+(r()>.6),g[1+(r()*3|0)])}}
 p.outline(.6);if(sea===3)snowRoof(p,x-8,12,w+16,42);return{p:under(p,66,140,58,5),ax:66,ay:139,lit:l.map(q=>[q[0],q[1],10,11]),smoke:[x+22-66,2-139],top:1}};
// mill wheel, 4 frames; v 0-3 frame, 8 broken
OB.wheel=(sea,v)=>{const p=P(52,60),cx=26,cy=30,r=23,br=v===8;const a0=br?.3:v*Math.PI/32;for(let i=0;i<360;i++){const a=i/57.3;if(br&&(i>190&&i<262))continue;for(const q of[r,r-1,r-5,r-6])p.set(cx+Math.cos(a)*q*.8,cy+Math.sin(a)*q,WOOD[q>r-2?3:1])}
 for(let i=0;i<8;i++){const a=a0+i*Math.PI/4;if(br&&(i===4||i===5))continue;p.line(cx,cy,cx+Math.cos(a)*(r-3)*.8,cy+Math.sin(a)*(r-3),WOOD[2],2)}for(let i=0;i<16;i++){const a=a0+i*Math.PI/8;if(br&&(i>7&&i<12||i===2))continue;const x=cx+Math.cos(a)*(r)*.8,y=cy+Math.sin(a)*r;p.rect(x-3,y-1,6,3,WOOD[3]).hl(x-3,y+1,6,WOOD[1])}
 p.ell(cx,cy,4,4.6,IRON[2]).ell(cx-.6,cy-.8,2,2,IRON[4]);p.outline(.55);if(sea===3&&br)p.snow(.8);return{p,ax:26,ay:57}};
OB.greenhouse=(sea,v)=>{const W=108,H=92,p=P(W,H),g=GLASS;const br=!v;// frame
 for(let y=26;y<86;y++)for(let x=6;x<102;x++){const d=(x*2+y*3)%40;let c=g[d<6?4:d<14?3:y>62?1:2];if(y>70)c=mix(c,PAL[sea===3?1:sea].tree[1+(h2(x>>2,y>>2,2)*3|0)],.55);p.set(x,y,c)}
 for(let j=0;j<24;j++){const a=Math.round(16*(1-j/24));for(let x=6+a;x<102-a;x++){const d=(x*2+j*3)%40;p.set(x,4+j,g[d<6?4:d<16?3:2])}}
 for(let x=6;x<=102;x+=12)p.vl(Math.min(101,x),26,60,x%24===6?'#e8e4d6':'#c9c4b6');for(let i=0;i<=8;i++)p.line(22+i*8,4,6+i*12-(i===8?1:0),27,'#d8d4c6');p.hl(22,4,64,'#ffffff').rect(4,26,100,3,'#efeadb').hl(4,28,100,'#a8a294').hl(6,56,96,'#c9c4b6');for(let y=78;y<87;y++)for(let x=5;x<103;x++)p.set(x,y,stone(x,y,STONE,9,6,5));
 if(br){const r=rng(4);for(let i=0;i<12;i++){const cx=10+r()*86,cy=10+r()*60;for(let a=0;a<50;a++)p.set(cx+(r()-.5)*11,cy+(r()-.5)*9,C('#2c3a3e'))}for(let i=0;i<260;i++){const x=5+r()*98,y=86-r()*r()*70;p.rect(x,y,2,1,PAL[sea===3?2:sea].tree[(r()*3)|0])}}
 door(p,46,60,16,24,'#5d8a7a',{glass:1});p.outline(.55);if(sea===3)snowRoof(p,6,4,96,16);return{p:under(p,54,87,52,3.5),ax:54,ay:86,lit:br?[]:[[8,30,90,44]],top:1}};
OB.clocktower=(sea)=>{const W=44,H=120,p=P(W,H);wall(p,8,34,28,78,STONE,41,{stone:1,nob:1});p.rect(6,30,32,5,STONE[3]).hl(6,34,32,STONE[0]).rect(6,64,32,3,STONE[3]).hl(6,67,32,STONE[0]);p.poly([[22,2],[40,31],[4,31]],TILE[2]);for(let y=4;y<31;y++)for(let x=4;x<40;x++)if(p.get(x,y)===TILE[2]){const m=(y+((x>>2)&1)*2)%5;p.set(x,y,TILE[m===4?0:x<18?3:x<26?2:1])}p.vl(22,0,4,'#e8c060');p.ell(22,48,10,10,'#6a4a34').ell(22,48,8.6,8.6,'#f7efd8');for(let i=0;i<12;i++)p.set(22+Math.sin(i*.5236)*7,48+Math.cos(i*.5236)*7,'#6a4a34');p.line(22,48,22,42,'#1c1226').line(22,48,26,50,'#1c1226');door(p,16,92,12,19,'#5a4a3a');win(p,18,74,{w:8,h:9});p.outline(.6);if(sea===3)p.snow(1.6);return{p:under(p,22,112,20,3.5),ax:22,ay:111,lit:[[14,40,17,17],[18,74,8,9]],top:1}};
OB.cesme=(sea,v)=>{const p=P(46,54);// fountain; v 1 = runs
 wall(p,6,14,34,32,PLAS.ak,51,{nob:1});p.rect(3,10,40,5,STONE[3]).hl(3,10,40,STONE[4]).hl(3,14,40,STONE[1]);p.poly([[23,1],[41,11],[5,11]],STONE[3]);p.poly([[23,4],[34,10],[12,10]],'#4f8a96');p.set(23,7,'#f7d85e');for(let i=0;i<20;i++)for(let j=0;j<16;j++){const d=Math.hypot(i-9.5,(j-9)*1.05);if(j>8||d<9.6)p.set(13+i,18+j,((i^j)&3)===0?'#e8f0e0':((i+j)%6<3)?'#4f8a96':'#3a6a86')}p.rect(20,28,6,3,'#c9973f').set(21,28,'#f7d85e').rect(25,30,2,2,'#c9973f');
 p.rect(4,38,38,11,STONE[2]).rect(4,38,38,2,STONE[4]).hl(4,48,38,STONE[0]);p.rect(7,40,32,3,v?'#4790b2':'#5c5560');if(v){p.vl(25,32,9,'#bfe8dc').vl(26,33,8,'#77bcc9').hl(22,41,9,'#e8f8f4')}p.outline(.58);if(sea===3)p.snow(1);return{p:under(p,23,49,20,3),ax:23,ay:48}};
OB.well=(sea)=>{const p=P(38,46);for(let y=26;y<41;y++)for(let x=6;x<32;x++)p.set(x,y,stone(x,y,STONE,7,5,4));p.ell(19,26,13,5,STONE[4]).ell(19,26,10,3.4,'#23222f').ell(19,27,8,2,'#34719b');p.rect(7,10,2,17,WOOD[2]).rect(29,10,2,17,WOOD[1]);roof(p,3,3,32,9,5,TILE,2);p.hl(9,15,20,WOOD[3]).vl(19,15,9,'#d8c79a').rect(17,22,5,4,WOOD[3]);p.outline(.58);if(sea===3)p.snow(1);return{p:under(p,19,41,16,3),ax:19,ay:40}};
OB.oven=(sea,v)=>{const p=P(52,50);// communal oven
 p.ball(26,26,21,20,R('#8a6a54','#ae8a6a','#cfae86','#e6cda4','#f7e8c8'),{n:.05,ln:.3});p.rect(4,30,44,14,0);for(let y=30;y<45;y++)for(let x=4;x<48;x++)p.set(x,y,stone(x,y,STONE,9,6,7));p.rect(3,28,46,3,STONE[4]).hl(3,30,46,STONE[1]);p.ell(26,24,8,7,'#23182a').rect(18,24,17,5,'#23182a');if(v){p.ell(26,26,5,3,'#d8602c').ell(26,27,3,2,'#ffb84a')}else{p.line(15,10,22,18,'#6d4634').line(22,18,19,24,'#6d4634').line(34,8,31,14,'#6d4634')}p.rect(32,1,8,12,STONE[2]).vl(32,1,12,STONE[3]).rect(31,0,10,3,STONE[4]);p.ell(26,38,6,5,'#23182a').rect(20,38,13,6,'#23182a');p.outline(.58);if(sea===3)p.snow(1.2);return{p:under(p,26,45,24,3),ax:26,ay:44,smoke:v?[10,-46]:0,lit:v?[[20,20,12,10,1]]:[]}};
OB.pergola=(sea)=>{const p=P(84,52);for(const x of[6,38,74])p.rect(x,14,4,34,WOOD[2]).vl(x,14,34,WOOD[3]).vl(x+3,14,34,WOOD[0]);p.rect(2,11,80,3,WOOD[3]).hl(2,13,80,WOOD[1]);for(let i=4;i<80;i+=8)p.rect(i,7,2,8,WOOD[3]);if(sea<3){const g=PAL[sea].tree,r=rng(3);for(let i=0;i<9;i++)leaf(p,7+i*9,10+(i%2)*2,8,5.5,g,i);if(sea!==0)for(let i=0;i<9;i++){const x=8+i*8.4,y=16+r()*4;for(const q of[[0,0],[2,0],[1,2],[0,1],[2,1],[1,3]])p.set(x+q[0],y+q[1],q[1]?'#5a3a72':'#8a6aa8')}}p.outline(.55);if(sea===3)p.snow(.8);return{p,ax:42,ay:48,see:1}};
