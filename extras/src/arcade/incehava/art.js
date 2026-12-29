'use strict';
/* Thin Air: the mountain. Eight themes, each with its own rock, coat, thorns, skies and weather. */
const TH=[
{ // The Skirts
 rock:['#170f2a','#2c1d45','#4d325f','#80526f','#c98f7d'],coat:['#1f4a3a','#4a8a3e','#a8cf4e','#ecf08a'],kind:'grass',tex:'basalt',wall:['#1d1636','#2a1f48'],thorn:['#5a1c40','#e0486c','#ffdcc8'],deco:['tuft','poppy','poppy','stone','tuft','thistle'],glow:'#ffb870',
 sky:[{c:['#2c2f6b','#6a4c93','#d8697a','#ffb072','#ffe3a0'],m:['#8a5a94','#5b3f7c','#37305f','#231f45'],sun:[.72,.42,'#fff1c0'],see:'lake',wx:'petal'},
  {c:['#1f5f8b','#3f9aa8','#8ed0b0','#f3e6a4','#ffe9bd'],m:['#6fb0a6','#3f7f86','#2b5a6c','#1e3c54'],sun:[.3,.2,'#ffffe4'],see:'walls',wx:'petal'},
  {c:['#6b2d5c','#b4405e','#f07a4a','#ffb850','#fff0a8'],m:['#b0566a','#7a3a62','#4c2a56','#2c1d42'],sun:[.55,.55,'#fff6c8'],see:'camp',wx:'petal'},
  {c:['#0d1030','#1c1f52','#3a3478','#6a4a90','#b0709a'],m:['#4a3d7c','#322c62','#22204c','#151534'],moon:[.7,.24,'#f6f0dc'],stars:1,see:'camp',wx:'fly'}]},
{ // Bell Pasture
 rock:['#0b1a28','#143444','#28595f','#53897a','#b3cf9a'],coat:['#2a5a2e','#6a9a34','#cfd24a','#fff3a0'],kind:'grass',tex:'slab',wall:['#0f2836','#183a44'],thorn:['#4a3a18','#d8a030','#fff4b0'],deco:['tuft','daisy','tuft','stone','daisy','cairn'],glow:'#ffd870',
 sky:[{c:['#1e6f9c','#4aa8b8','#a0dcc0','#f0f0b0','#fff6d0'],m:['#80c0b0','#4c9490','#306a70','#1c4652'],sun:[.25,.22,'#fffff0'],see:'flock',wx:'seed'},
  {c:['#234a8c','#4a7ec0','#8cc0e0','#d8ecd8','#fdf6d8'],m:['#90b8c8','#5a8aa4','#38607e','#22405a'],sun:[.6,.16,'#ffffff'],see:'flock',wx:'seed'},
  {c:['#40306c','#8a4a7c','#e07a68','#ffc070','#ffeaa8'],m:['#a86a80','#744a74','#483660','#2a2444'],sun:[.45,.5,'#fff0b8'],see:'palace',wx:'leaf'},
  {c:['#101a3c','#1d3560','#3a6480','#7a9a8c','#e0c080'],m:['#4a6e80','#325068','#20384e','#142438'],moon:[.25,.22,'#fff4d0'],stars:1,see:'bell',wx:'fly'}]},
{ // Rope Gorge
 rock:['#230c1c','#4a1a2a','#833430','#c2623a','#f7b268'],coat:['#6a3a24','#b07a30','#e8bc50','#fff0a0'],kind:'dry',tex:'strata',wall:['#341424','#48202c'],thorn:['#2a1420','#6a3a5a','#ffe8b0'],deco:['tuft','stone','bone','tuft','cairn','thistle'],glow:'#ffc080',
 sky:[{c:['#2a7a9c','#5cb4b4','#b8dcb0','#ffe4a0','#fff2cc'],m:['#e0a070','#b86a50','#80403c','#4c2430'],sun:[.7,.2,'#fffbe0'],see:'arch',wx:'dust'},
  {c:['#3c5cae','#7a90d0','#d0b0d0','#ffd0b0','#ffeccc'],m:['#d08a80','#a05860','#6a3850','#3c203a'],sun:[.3,.3,'#fff8e0'],see:'bridge',wx:'dust'},
  {c:['#7a3a30','#c06838','#eca04c','#ffd478','#fff0b0'],m:['#c87848','#944c38','#602e30','#381a26'],sun:[.5,.36,'#fff8d0'],see:'arch',wx:'dust2'},
  {c:['#1c1440','#40246a','#8a3a7c','#e0647a','#ffa87c'],m:['#883c6c','#5c2858','#3a1c44','#220f2e'],sun:[.62,.6,'#ffd8a0'],see:'bridge',wx:'dust'}]},
{ // Blue Ice
 rock:['#081238','#122a70','#2354ae','#4f9fe2','#bff0ff'],coat:['#7ab4e8','#c4e8ff','#ffffff','#ffffff'],kind:'snow',tex:'ice',wall:['#0c1d50','#143070'],thorn:['#3a3a9c','#c0a0ff','#ffffff'],deco:['mound','crystal','mound','cairn','crystal'],glow:'#a0f0ff',
 sky:[{c:['#1450a0','#3a8cd4','#84c8f0','#cdeefa','#ffffff'],m:['#a4d4f0','#6aaee0','#3c7cc0','#1f4c90'],sun:[.7,.2,'#ffffff'],see:'berg',wx:'snow'},
  {c:['#0c2c6c','#1f5cae','#4a9cd8','#a0dcee','#e8fff8'],m:['#78b8e0','#4688c4','#285c9c','#163a70'],sun:[.3,.3,'#f4ffff'],see:'berg',wx:'snow'},
  {c:['#061038','#0f2468','#1c4c98','#3c88c0','#80c8d8'],m:['#346cac','#234c88','#163264','#0c1e44'],moon:[.6,.25,'#e8ffff'],stars:1,see:'fall',wx:'glint'},
  {c:['#101038','#1c2a6c','#2c6a8c','#4cc09c','#b8f0b0'],m:['#3a78a0','#26547c','#183858','#0e2240'],aurora:1,stars:1,see:'slope',wx:'snow2'}]},
{ // Breath of Fire
 rock:['#12050e','#2e0c1a','#5a1a22','#93392a','#f08a3c'],coat:['#2c2030','#574452','#94808a','#d8c8c0'],kind:'ash',tex:'lava',wall:['#1c0914','#2c0f1c'],thorn:['#3a1018','#d04a20','#ffe080'],deco:['stone','vent','crystalr','stone','vent'],glow:'#ff9050',
 sky:[{c:['#1e0a24','#48123a','#8c2a3c','#d8603c','#ffb060'],m:['#8a3038','#5e1f30','#3a1426','#220b1a'],see:'plume',wx:'ember'},
  {c:['#0e1a30','#1c3c4c','#3c6c64','#8c9c64','#e8c068'],m:['#5a6a58','#3c4c4c','#283440','#182030'],see:'pool',wx:'ember'},
  {c:['#2c0c2c','#6a1c44','#b83c4c','#f08048','#ffd078'],m:['#a44048','#6c283c','#421a30','#280f20'],see:'plume',wx:'ash'},
  {c:['#140410','#3c0818','#801818','#d84018','#ffa030'],m:['#701c1c','#4c1218','#300a14','#1c060e'],see:'crater',wx:'ember2'}]},
{ // The Ship in the Ice
 rock:['#160c1c','#341c2c','#603634','#96603e','#dfae6c'],coat:['#6a9cc8','#b4def4','#f4ffff','#ffffff'],kind:'frost',tex:'wood',wall:['#22132a','#301c34'],thorn:['#3a4a6c','#a8c4e0','#ffffff'],deco:['lamp','jar','rope','crystal','jar'],glow:'#ffd080',
 sky:[{c:['#0c1838','#183864','#2c6890','#5aa0b4','#a8dcd0'],m:['#3c7898','#285878','#1c3c5a','#12263e'],see:'ribs',wx:'glint'},
  {c:['#170c34','#34185c','#643088','#a858a8','#f0a0b8'],m:['#6a3c88','#4a2a6c','#301c50','#1c1034'],see:'beasts',wx:'mote'},
  {c:['#1a1018','#3c2028','#6c3c34','#a86c44','#e8b068'],m:['#7a4a3c','#563230','#382026','#22131c'],see:'ribs',wx:'mote'},
  {c:['#080424','#1a0c50','#3c1c90','#7a40d0','#f088e0'],m:['#4c2c9c','#341f78','#221454','#140c34'],moon:[.5,.3,'#ffe8ff'],stars:2,see:'beasts',wx:'mote2'}]},
{ // White Storm
 rock:['#141830','#2a3154','#4c5a86','#8597c0','#e2eeff'],coat:['#94a8d0','#d4e0f4','#ffffff','#ffffff'],kind:'snow',tex:'crag',wall:['#1c2240','#28304f'],thorn:['#2a2a5c','#8a7ae0','#ffffff'],deco:['mound','cairn','mound','flag','mound'],glow:'#d0e0ff',
 sky:[{c:['#4a5a80','#7488b0','#a4b8d4','#d0dcec','#f4f8ff'],m:['#b0c0d8','#8498b8','#5c7098','#3c4c74'],see:'cairns',wx:'storm'},
  {c:['#2c3454','#4c5a80','#7888ac','#a8b8d0','#dce4f0'],m:['#8494b4','#5e6e94','#404e76','#283456'],see:'flags',wx:'storm2'},
  {c:['#3c3464','#6c5890','#a884b0','#e0b4c0','#ffe4d8'],m:['#a890b8','#7a6a9c','#524c7c','#343058'],see:'clouds',wx:'storm'},
  {c:['#0c0e24','#1a2044','#303c6c','#546494','#8ca0c4'],m:['#48588a','#323e6a','#20294c','#121730'],see:'eyes',wx:'storm2'}]},
{ // Thin Air
 rock:['#180c38','#381b62','#76388a','#d06e9e','#ffd8b8'],coat:['#c890d0','#ffd8ec','#ffffff','#ffffff'],kind:'snow',tex:'crag',wall:['#22124a','#30185c'],thorn:['#582a80','#e890c8','#ffffff'],deco:['mound','flag','mound','cairn','crystal'],glow:'#ffd0e0',
 sky:[{c:['#050618','#0e0f38','#24205e','#4c3484','#8c5aa0'],m:['#4a3a80','#342a66','#221c4a','#141230'],stars:2,see:'sea',wx:'snow'},
  {c:['#0c0c34','#28206c','#6a3c9c','#c46aa4','#ffb0a0'],m:['#8a5aa4','#5e4088','#3e2c68','#241a46'],stars:1,see:'sea',wx:'glint'},
  {c:['#2c1c60','#6c3c90','#c46098','#ff9c88','#ffdc9c'],m:['#b06a98','#7e4a88','#54346e','#32204c'],sun:[.7,.7,'#fff4cc'],see:'sea',wx:'snow'},
  {c:['#100828','#2c1450','#6c2470','#d04c74','#ffa468'],m:['#7c3478','#562460','#381848','#200e30'],stars:1,see:'eyes',wx:'storm2'}]}];
for(const t of TH){t.R=t.rock.map(hex);t.C=t.coat.map(hex);t.W=t.wall.map(hex);t.H=t.thorn.map(hex)}
/* The pattern of the stone: a number from -1 (a crack) over 0 to 1 (a lit face). */
const TEX={
 basalt(x,y,s){const n=vnoise(x*.03,y*.05,s)*8,u=x+n+Math.sin(y*.11)*1.6,k=Math.floor(u/9),f=u/9-k,h=hash2(k,s,3)*22,v=(y+h)/(19+hash2(k,s,5)*12),g=v-Math.floor(v);if(f<.12||g<.06)return -1;return(f<.36?.55:f>.8?-.45:0)+(hash2(k,Math.floor(v),s)-.5)*.7+(g<.16?.35:0)},
 slab(x,y,s){const j=Math.floor((y+vnoise(x*.05,2,s)*5)/11),o=hash2(j,1,s)*30,w=17+hash2(j,2,s)*13,k=Math.floor((x+o)/w),f=(x+o)/w-k,g=(y+vnoise(x*.05,2,s)*5)/11-j;if(g<.1||f<.06)return -1;return(g<.26?.55:g>.82?-.5:0)+(hash2(k,j,s)-.5)*.8},
 strata(x,y,s){const q=y+vnoise(x*.018,y*.02,s)*16+vnoise(x*.09,1,s)*3,k=Math.floor(q/6),h=hash2(k,3,s),f=q/6-k;if(f<.18&&h>.35)return -1;const c=vnoise(x*.16,k*3.1,s);return(h-.5)*1.1+(f<.4?.35:0)+(c>.8?-.6:0)},
 ice(x,y,s){const a=vnoise(x*.045+y*.02,y*.045-x*.015,s)*5,k=Math.floor(a),f=a-k,b=((x+y*1.7+vnoise(x*.03,y*.03,s+4)*26)%37+37)%37;if(f<.09)return .9;return(k%2?.22:-.2)+(b<3?.8:b<4?-.4:0)+(f>.86?-.6:0)},
 lava(x,y,s){const a=vnoise(x*.06,y*.06,s),b=vnoise(x*.06+31,y*.06+9,s),q=Math.abs(a-b);if(q<.022)return vnoise(x*.02,y*.02,s+9)>.5?2:-1;const k=Math.floor(vnoise(x*.12,y*.12,s+3)*5);return(k-2)*.28+(q<.05?-.4:0)},
 wood(x,y,s){const j=Math.floor(y/8),g=y-j*8,o=hash2(j,1,s)*60,w=54+hash2(j,2,s)*30,k=Math.floor((x+o)/w),f=(x+o)-k*w;if(g===0||f<1)return -1;if((f>2&&f<4||f>w-4&&f<w-2)&&g>2&&g<5)return -.8;const gr=vnoise(x*.05+k*7,y*.9+j*3,s);return(g===1?.6:g===7?-.4:0)+(gr-.5)*1.1+(hash2(k,j,s)-.5)*.6},
 crag(x,y,s){const u=x*.055+vnoise(y*.05,x*.02,s)*1.5,v=y*.04+vnoise(x*.05,y*.03,s+2)*1.5;let a=9,b=9,id=0;const i=Math.floor(u),j=Math.floor(v);for(let q=-1;q<2;q++)for(let p=-1;p<2;p++){const px=i+p+hash2(i+p,j+q,s),py=j+q+hash2(i+p,j+q,s+1),d=Math.hypot(px-u,(py-v)*1.3);if(d<a){b=a;a=d;id=hash2(i+p,j+q,s+7)}else if(d<b)b=d}if(b-a<.06)return -.9;return(id-.5)*1.3+(b-a<.16?.4:0)},
 brick(x,y,s){const j=Math.floor(y/8),g=y-j*8,k=Math.floor((x+(j&1)*8)/16),f=(x+(j&1)*8)-k*16;if(g===0||f===0)return -1;const w=hash2(k,j,s);return(g===1||f===1?.5:g===7||f===15?-.45:0)+(w-.5)*.8+(vnoise(x*.3,y*.3,s)-.5)*.5}};
/** Paints a room once: the wall far behind, then the rock with its coat. Gives two canvases, a little larger than the room (M px on every side). */
const RM_M=64;
/** The hollow behind false rock where a hidden door is: six tiles long, seen only from inside. */
const nicheOf=(r,e)=>{const x=Math.floor(e.x/8),y=Math.floor(e.y/8);return[PHY.cell(r,x-3,y)===8||PHY.cell(r,x-1,y)===8?x-4:x,y]};
function* paintRoom(r,th,seed,shape){const t=TH[th],M=RM_M,W=r.w*8+2*M,H=r.h*8+2*M,n=W*H,d=new Uint8Array(n).fill(0),bk=new Pix(W,H),fr=new Pix(W,H),tex=TEX[shape==='ruin'&&th!==3&&th!==4?'brick':t.tex],s=seed|0;
  const cellAt=(tx,ty)=>PHY.cell(r,tx,ty),sol=(tx,ty)=>{const c=cellAt(tx,ty);return c===1||c===2};
  // how deep in the rock is this pixel
  const kind=new Uint8Array((r.w+16)*(r.h+16)),kw=r.w+16;for(let ty=-8;ty<r.h+8;ty++)for(let tx=-8;tx<r.w+8;tx++){let c;if(ty<0&&r.x.some(q=>q.s==='U'&&tx>=q.a&&tx<q.b))c=0;else c=cellAt(tx,ty);if(ty>=r.h&&r.en==='D'&&c===0)c=0;kind[(ty+8)*kw+tx+8]=c}
  for(const e of r.e)if(e.k==='h'){e.box=nicheOf(r,e);for(let j=0;j<2;j++)for(let i=0;i<6;i++){const a=e.box[0]+i,b=e.box[1]+j;kind[(b+8)*kw+a+8]=8}}
  for(let y=0;y<H;y++){const ky=(y>>3)*kw;for(let x=0;x<W;x++){const c=kind[ky+(x>>3)];d[y*W+x]=c===1||c===2||c===8?60:0}}yield;
  for(let y=0;y<H;y++)for(let x=0;x<W;x++){const i=y*W+x;if(d[i]){let v=d[i];if(x)v=Math.min(v,d[i-1]+1);if(y)v=Math.min(v,d[i-W]+1);if(x&&y)v=Math.min(v,d[i-W-1]+1);d[i]=v}}
  for(let y=H-1;y>=0;y--)for(let x=W-1;x>=0;x--){const i=y*W+x;if(d[i]){let v=d[i];if(x<W-1)v=Math.min(v,d[i+1]+1);if(y<H-1)v=Math.min(v,d[i+W]+1);if(x<W-1&&y<H-1)v=Math.min(v,d[i+W+1]+1);if(x&&y<H-1)v=Math.min(v,d[i+W-1]+1);d[i]=v}}yield;
  // distance outwards, for the wall behind
  const o=new Uint8Array(n);for(let i=0;i<n;i++)o[i]=d[i]?0:90;for(let y=0;y<H;y++)for(let x=0;x<W;x++){const i=y*W+x;if(o[i]){let v=o[i];if(x)v=Math.min(v,o[i-1]+1);if(y)v=Math.min(v,o[i-W]+1);o[i]=v}}for(let y=H-1;y>=0;y--)for(let x=W-1;x>=0;x--){const i=y*W+x;if(o[i]){let v=o[i];if(x<W-1)v=Math.min(v,o[i+1]+1);if(y<H-1)v=Math.min(v,o[i+W]+1);o[i]=v}}yield;
  const R=t.R,C=t.C,ice=TH[3].R,open=shape==='isle'?0:shape==='ridge'?.3:shape==='half'?.62:1.25,W1=t.W[0],W2=t.W[1],W3=mixc(t.W[1],R[2],.32),W0=mixc(t.W[0],R[0],.5);
  for(let y=0;y<H;y++){if((y&63)===63)yield;for(let x=0;x<W;x++){const i=y*W+x,q=o[i],D=d[i];
      if(q>0&&q<90||q===90){ // the wall behind
        const lim=(fbm(x*.016,y*.02,s+50,3)-.28)*70*open;if(q<lim){const v=tex(x+500,y+300,s+9),e=lim-q;bk.d[i]=e<2?W3:v<=-.8?W0:v>.45?W3:(v+(bay(x,y)-.5)*.6>.05?W2:W1)}}
      if(!D)continue;
      const c=kind[(y>>3)*kw+(x>>3)],isI=c===2,rk=isI?ice:R,v=isI?TEX.ice(x,y,s+2):tex(x,y,s);
      const up=y>0&&d[i-W]===0,dn=y<H-1&&d[i+W]===0,lf=x>0&&d[i-1]===0,rt=x<W-1&&d[i+1]===0;
      let g=D<3?3.1:D<7?2.55:D<13?2:D<22?1.35:D<34?.75:.2;g+=v*(D<22?.85:.42);if(up)g=4.4;else if(dn)g=Math.min(g,1);else if(lf)g=Math.max(g,3.2);else if(rt)g=Math.min(g,1.7);g+=(bay(x,y)-.5)*.75;
      if(v===2&&D>2){fr.d[i]=hex(bay(x,y)>.4?'#ffb040':'#ff6a20');continue}
      fr.d[i]=rk[g<=.5?0:g>=3.6?4:Math.round(g)]}}yield;
  // the coat: what grows or lies on the ledges
  const top=(x,y)=>{const i=y*W+x;return d[i]&&y>0&&!d[i-W]};
  for(let y=1;y<H;y++)for(let x=0;x<W;x++){if(!top(x,y))continue;const c=kind[(y>>3)*kw+(x>>3)];const I2=c===2,h0=vnoise(x*.22,y,s+70),k=t.kind,side=x&&!d[y*W+x-1]||x<W-1&&!d[y*W+x+1];
      if(I2){fr.set(x,y,hex('#ffffff'));if(h0>.35)fr.set(x,y+1,hex('#dcf8ff'));continue}
      let th2=k==='grass'?2+h0*4:k==='dry'?1.6+h0*3:k==='snow'?3+h0*3.4:k==='frost'?1+h0*2.4:1.5+h0*2;if(side)th2+=1.4;const dr=hash2(x>>1,y,s+3)>.7?2:0;th2+=k==='snow'?0:dr;
      for(let j=0;j<th2;j++){const i=(y+j)*W+x;if(!d[i])break;fr.d[i]=j===0?C[2]:j<th2*.5?(bay(x,y+j)>.5?C[2]:C[1]):j<th2-1?C[1]:C[0]}
      if(k==='grass'||k==='dry'){const b=hash2(x,y,s+11);if(b>.42){fr.set(x,y-1,b>.8?C[3]:C[2]);if(b>.72)fr.set(x,y-2,C[2]);if(b>.93)fr.set(x+1,y-3,C[1])}}
      else if(k==='snow'){const b=vnoise(x*.16,y,s+12);if(b>.45)fr.set(x,y-1,C[2]);if(b>.7)fr.set(x,y-2,C[2])}}yield;
  // under the ledges: icicles, roots
  for(let y=1;y<H-8;y++)for(let x=1;x<W-1;x++){const i=y*W+x;if(!d[i]||d[i+W])continue;const b=hash2(x,y,s+21);if(b<.9)continue;const L=2+Math.floor((b-.9)*60),icy=t.kind==='snow'||t.kind==='frost';for(let j=1;j<=L&&!d[(y+j)*W+x];j++){fr.set(x,y+j,icy?(j<L*.6?C[1]:C[2]):t.kind==='grass'?(j<L*.7?C[0]:C[1]):R[2]);if(icy&&j<L*.4)fr.set(x+1,y+j,C[0])}}
  // false rock is a little different: a crack and a cold breath
  // small things on the ledges
  const occ=(tx,ty)=>r.e.some(e=>e.k!=='n'&&e.x<tx*8+16&&e.x+e.w>tx*8-8&&e.y<ty*8+8&&e.y+e.h>ty*8-8);const T2=t.deco;
  for(let ty=1;ty<r.h;ty++)for(let tx=1;tx<r.w-1;tx++){if(cellAt(tx,ty)!==0||!sol(tx,ty+1))continue;const b=hash2(tx,ty,s+33);if(b>.4||occ(tx,ty)||cellAt(tx,ty+1)===2&&b>.2)continue;const x=tx*8+M+Math.floor(hash2(tx,ty,s+34)*6),y=(ty+1)*8+M,p=T2[Math.floor(hash2(tx,ty,s+35)*T2.length)];if((p==='cairn'||p==='lamp'||p==='flag')&&(!sol(tx+1,ty+1)||b>.12))continue;deco(fr,p,x,y,t,hash2(tx,ty,s+36));if(r.lamps&&r.lamps.length>40)r.lamps.length=0;if(p==='lamp')(r.lamps||(r.lamps=[])).push([x-M,y-M-7])}
  yield;
  // planks and thorns
  const wd=['#2c1a20','#5c3a30','#96643c','#d8a45c'].map(hex);
  for(let ty=0;ty<r.h;ty++)for(let tx=0;tx<r.w;tx++){const c=cellAt(tx,ty),x=tx*8+M,y=ty*8+M;if(c===3){const L=cellAt(tx-1,ty)!==3,Rr=cellAt(tx+1,ty)!==3;for(let i=0;i<8;i++){fr.set(x+i,y,wd[3]);fr.set(x+i,y+1,hash2(tx*8+i>>2,ty,s)>.5?wd[2]:wd[3]);fr.set(x+i,y+2,wd[2]);fr.set(x+i,y+3,wd[1]);fr.set(x+i,y+4,wd[0])}fr.set(x,y+1,wd[1]);fr.set(x,y+2,wd[1]);if(L||Rr)for(let j=0;j<5;j++){fr.set(x+(L?1+j:6-j),y+9-j,wd[1]);fr.set(x+(L?1:6),y+4+j,wd[2])}}
    else if(c>3&&c<8)thorn(fr,c,x,y,t,hash2(tx,ty,s+41),th,s+tx)}
  return{back:bk.out(),front:fr.out()}}
function thorn(p,c,x,y,t,h,th,s){const H=t.H,at=(a,b,k)=>{ // a across, b up from the rock
    if(c===4)p.set(x+a,y+7-b,k);else if(c===5)p.set(x+a,y+b,k);else if(c===6)p.set(x+7-b,y+a,k);else p.set(x+b,y+a,k)};
  if(th===0||th===1||th===2){ // brambles
    for(let q=0;q<2;q++){const a0=1+q*4+Math.floor(hash2(s,q,9)*2),L=5+Math.floor(hash2(s,q,5)*3);for(let b=0;b<L;b++){const a=a0+(b>L*.6?(hash2(s,q,6)>.5?1:0):0);at(a,b,b<2?H[0]:b>L-2?H[2]:H[1]);if(b===2)at(a+1,b,H[1]);if(b===3)at(a-1,b,H[1]);if(b===1)at(a+1,b,H[0])}}
    for(let a=0;a<8;a++)if(hash2(a,s,7)>.35)at(a,0,H[0])}
  else{ // shards
    for(const[a0,w,L]of h>.5?[[0,4,7],[4,3,5],[6,2,4]]:[[0,3,5],[2,4,8],[5,3,6]])for(let b=0;b<L;b++){const ww=Math.max(1,Math.round(w*(1-b/L)));for(let i=0;i<ww;i++)at(a0+Math.floor((w-ww)/2)+i,b,i===0?H[2]:i>=ww-1&&ww>1?H[0]:H[1])}for(let a=0;a<8;a++)at(a,0,H[0])}}
function deco(p,k,x,y,t,h){const C=t.C,R=t.R,s=(a,b,c)=>p.set(x+a,y-1-b,typeof c==='string'?hex(c):c);switch(k){
  case'tuft':for(let i=0;i<5;i++){const L=2+Math.floor(hash2(i,x,y)*5),l=i-2;for(let j=0;j<L;j++)s(i+(j>2?Math.sign(l):0),j,j===L-1?C[3]:j>1?C[2]:C[1])}break;
  case'poppy':for(let j=0;j<5;j++)s(2,j,C[1]);s(1,2,C[1]);for(const[a,b]of[[1,5],[2,5],[3,5],[1,6],[3,6],[2,6],[0,6],[4,6]])s(a,b,b===5?'#c02a3a':'#ff5a4a');s(2,6,'#3a1020');s(1,7,'#ff8a6a');s(3,7,'#ff5a4a');break;
  case'daisy':for(let j=0;j<4;j++)s(2,j,C[1]);for(const[a,b]of[[1,4],[3,4],[2,5],[2,3]])s(a,b,'#ffffff');s(2,4,'#ffc83a');if(h>.5){for(let j=0;j<3;j++)s(5,j,C[1]);for(const[a,b]of[[4,3],[6,3],[5,4]])s(a,b,h>.75?'#b8a0ff':'#ffffff');s(5,3,'#ffc83a')}break;
  case'thistle':for(let j=0;j<7;j++)s(2,j,C[0]);s(1,3,C[1]);s(0,4,C[1]);s(3,2,C[1]);s(4,3,C[1]);for(const[a,b,c]of[[1,7,'#7a3a9a'],[2,7,'#9a4ab8'],[3,7,'#7a3a9a'],[1,8,'#c070e0'],[2,8,'#d890ff'],[3,8,'#c070e0'],[0,9,'#d890ff'],[2,9,'#f0c0ff'],[4,9,'#d890ff']])s(a,b,c);break;
  case'stone':{const w=4+Math.floor(h*4);for(let i=0;i<w;i++){const L=Math.round(Math.sin((i+.7)/w*3.1)*3)+1;for(let j=0;j<L;j++)s(i,j,j===L-1?R[4]:i<w/2?R[3]:R[2])}break}
  case'cairn':{let b=0;for(const w of[9,7,6,4,3]){const H=w>5?3:2,o=Math.floor((9-w)/2)+(b%2);for(let j=0;j<H;j++)for(let i=0;i<w;i++){if((j===0||j===H-1)&&(i===0||i===w-1))continue;s(o+i,b+j,j===H-1?R[4]:i<w*.4?R[3]:R[2])}b+=H}break}
  case'mound':{const w=8+Math.floor(h*9);for(let i=0;i<w;i++){const L=Math.round(Math.sin((i+.5)/w*3.14)*(2+h*2));for(let j=0;j<L;j++)s(i,j,j===L-1?C[2]:C[1])}break}
  case'crystal':case'crystalr':{const a=k==='crystal'?['#3a80d8','#8ce0ff','#ffffff']:['#a02818','#ff7830','#ffe090'];for(const[o,L,l]of[[0,5,-1],[2,9,0],[5,6,1]])for(let j=0;j<L;j++){const q=o+Math.round(l*j*.3);s(q,j,a[1]);s(q+1,j,j>L-2?a[2]:a[0]);if(j<L-2)s(q-1,j,a[2])}break}
  case'vent':for(let i=0;i<7;i++){const L=[1,2,3,2,3,2,1][i];for(let j=0;j<L;j++)s(i,j,j===L-1?R[3]:R[1])}s(3,1,'#ffb040');s(3,2,'#ff7020');break;
  case'bone':for(let i=0;i<7;i++)s(i,1,'#e8d8b8');s(0,2,'#fff4d8');s(0,0,'#c8b090');s(7,2,'#fff4d8');s(7,0,'#c8b090');break;
  case'jar':for(const[b,a,w]of[[0,1,4],[1,0,6],[2,0,6],[3,0,6],[4,1,4],[5,2,2],[6,1,4]])for(let i=0;i<w;i++)s(a+i,b,b===6?'#d89058':i<1?'#e0a068':i<w-2?'#b06a40':'#7a4030');s(1,3,'#f0d090');s(3,3,'#f0d090');break;
  case'lamp':for(let j=0;j<9;j++)s(0,j,R[1]);for(let i=0;i<4;i++)s(i,9,R[1]);for(const[a,b]of[[2,8],[3,8],[4,8]])s(a,b,R[1]);for(let b=4;b<8;b++)for(let a=2;a<5;a++)s(a,b,b===5&&a===3?'#ffffff':'#ffd070');for(const a of[2,3,4])s(a,3,R[1]);break;
  case'rope':for(let i=0;i<8;i++){s(i,0,'#8a6040');s(i,1,(i&1)?'#c89a60':'#a87848')}for(let i=1;i<7;i++){s(i,2,'#8a6040');s(i,3,(i&1)?'#e0b878':'#a87848')}break;
  case'flag':for(let j=0;j<14;j++)s(0,j,R[1]);{const c=['#e84a5a','#ffd05a','#5ac8d8','#ffffff'];for(let q=0;q<4;q++)for(let i=0;i<4;i++)for(let j=0;j<4-Math.abs(i-1.5);j++)s(1+q*4+i,12-j-Math.round(q*q*.35),c[q])}break}}
