/* Lüfer: the look of the screens. Everything here is drawn in code: the textures (planks, ledger paper, rope and brass),
   and the little pictures used wherever a word needs one. Text may say {coin} or {star}: it is swapped for the drawing. */
const cv2=(w,h,f)=>{const c=document.createElement('canvas');c.width=w;c.height=h;f(c.getContext('2d'),w,h);return c};
const hx=c=>'#'+c.toString(16).padStart(6,'0');
/* ---------- textures ---------- */
function grain(x,w,h,base,seed){const r=rng(seed),ch=(c,k)=>'rgb('+[c>>16&255,c>>8&255,c&255].map(v=>Math.max(0,Math.min(255,v*k|0))).join()+')';
  x.fillStyle=ch(base,1);x.fillRect(0,0,w,h);for(let y=0;y<h;y+=2)for(let i=0;i<w;i+=2){x.fillStyle=ch(base,.9+r()*.2);x.fillRect(i,y,2,2)}return ch}
const planks=(base,seed)=>cv2(128,128,(x,w,h)=>{const r=rng(seed+5),ch=grain(x,w,h,base,seed);
  for(let row=0;row<4;row++){const y=row*32,k=.86+r()*.26;x.fillStyle=ch(base,k);x.globalAlpha=.45;x.fillRect(0,y,w,32);x.globalAlpha=1;
    for(let i=0;i<9;i++){let yy=y+4+r()*24;x.fillStyle=ch(base,.62+r()*.2);for(let px=0;px<w;px+=2){yy+=(r()-.5)*1.2;if(r()<.82)x.fillRect(px,Math.max(y+2,Math.min(y+29,yy))|0,2,1)}}
    const kx=8+r()*112|0,ky=y+10+(r()*12|0);x.fillStyle=ch(base,.55);x.beginPath();x.ellipse(kx,ky,6,3,0,0,7);x.fill();x.fillStyle=ch(base,.8);x.beginPath();x.ellipse(kx,ky,3,1.4,0,0,7);x.fill();
    x.fillStyle=ch(base,.36);x.fillRect(0,y,w,2);x.fillStyle=ch(base,1.34);x.fillRect(0,y+2,w,1);const s=(row*53+seed*7)%112+6;x.fillStyle=ch(base,.4);x.fillRect(s,y,2,32);
    for(const nx of[s-6,s+6]){x.fillStyle='#1d1612';x.fillRect(nx,y+8,3,3);x.fillStyle='#b9a78a';x.fillRect(nx,y+8,1,1)}}});
const paper=(base,seed)=>cv2(96,96,(x,w,h)=>{const r=rng(seed+2),ch=grain(x,w,h,base,seed);
  for(let i=0;i<150;i++){x.fillStyle=ch(base,r()<.5?.78:1.12);const px=r()*w|0,py=r()*h|0;x.fillRect(px,py,r()<.3?3+r()*5|0:1,1)}
  for(let i=0;i<4;i++){x.fillStyle=ch(base,.86);x.globalAlpha=.3;x.beginPath();x.arc(r()*w,r()*h,5+r()*9,0,7);x.fill();x.globalAlpha=1}});
/* a hand-cut frame: wobbly ink edge, lit bevel, the middle left for border-image to fill */
const plate=(tex,edge,light,seed,rivets)=>cv2(48,48,(x,w,h)=>{const r=rng(seed);x.fillStyle=x.createPattern(tex,'repeat');x.fillRect(2,2,44,44);
  const band=(c,i,j)=>{x.fillStyle=c;for(let p=0;p<48;p+=2){const a=(r()<.22?1:0);x.fillRect(p,i+a,2,j);x.fillRect(p,48-i-j-a,2,j);x.fillRect(i+a,p,j,2);x.fillRect(48-i-j-a,p,j,2)}};
  x.clearRect(0,0,48,2);x.clearRect(0,46,48,2);x.clearRect(0,0,2,48);x.clearRect(46,0,2,48);band(edge,1,3);band(light,4,2);
  x.fillStyle='#0006';x.fillRect(6,40,36,2);x.fillStyle='#fff3';x.fillRect(6,6,36,2);
  for(const[a,b]of[[0,0],[45,0],[0,45],[45,45]])x.clearRect(a,b,3,3);
  if(rivets)for(const[a,b]of[[8,8],[36,8],[8,36],[36,36]]){x.fillStyle=edge;x.fillRect(a-1,b-1,6,6);x.fillStyle='#e7c677';x.fillRect(a,b,4,4);x.fillStyle='#fff3c8';x.fillRect(a,b,2,1);x.fillStyle='#8a6428';x.fillRect(a+2,b+3,2,1)}});
/* the great frame: rope all round and brass at the corners */
const ropeFrame=()=>cv2(72,72,(x,w,h)=>{x.fillStyle='#241409';x.fillRect(0,0,72,72);x.clearRect(16,16,40,40);
  const knot=(cx,cy,dx,dy)=>{for(const[c,rx,off]of[['#3a2410',5.6,0],['#b98d4e',4.6,0],['#e3bd7c',2.4,-1]]){x.fillStyle=c;x.beginPath();x.ellipse(cx+off,cy+off,rx,rx*.62,Math.atan2(dy,dx)+.75,0,7);x.fill()}};
  for(let p=10;p<64;p+=5){knot(p,8,1,0);knot(p,64,1,0);knot(8,p,0,1);knot(64,p,0,1)}
  for(const[a,b,sx,sy]of[[0,0,1,1],[72,0,-1,1],[0,72,1,-1],[72,72,-1,-1]]){const P1=(c,pts)=>{x.fillStyle=c;x.beginPath();pts.forEach(([u,v],i)=>x[i?'lineTo':'moveTo'](a+u*sx,b+v*sy));x.fill()};
    P1('#2a1a08',[[0,0],[27,0],[27,8],[14,12],[12,14],[8,27],[0,27]]);P1('#b98c38',[[2,2],[25,2],[25,7],[13,10],[10,13],[7,25],[2,25]]);P1('#f0d183',[[2,2],[24,2],[22,4],[4,4],[4,22],[2,24]]);
    for(const[u,v]of[[6,6],[19,5],[5,19]]){x.fillStyle='#3a2606';x.beginPath();x.arc(a+u*sx,b+v*sy,2.4,0,7);x.fill();x.fillStyle='#ffe9a8';x.fillRect(a+u*sx-1,b+v*sy-1,1,1)}}
  x.fillStyle='#0008';x.fillRect(15,15,42,1);x.fillRect(15,15,1,42);x.fillStyle='#e3bd7c55';x.fillRect(15,56,42,1);x.fillRect(56,15,1,42)});
/* a porthole: brass ring, bolts, deep glass */
const porthole=(glass,seed)=>cv2(96,96,(x,w,h)=>{const r=rng(seed);const disc=(c,rr,oy=0)=>{x.fillStyle=c;x.beginPath();x.arc(48,48+oy,rr,0,7);x.fill()};
  disc('#1c1006',47);disc('#8c6426',45);disc('#d8ad55',43,-1);disc('#a87b30',39);disc('#2a1a08',35);disc(glass[0],33);disc(glass[1],29,-2);
  for(let i=0;i<260;i++){const a=r()*7,d=Math.sqrt(r())*29;x.fillStyle=r()<.5?glass[0]:glass[2];x.fillRect(48+Math.cos(a)*d|0,46+Math.sin(a)*d|0,2,2)}
  x.strokeStyle='#ffffff55';x.lineWidth=4;x.beginPath();x.arc(48,47,25,3.5,4.6);x.stroke();
  for(let i=0;i<8;i++){const a=i*.785+.39,px=48+Math.cos(a)*40,py=48+Math.sin(a)*40;x.fillStyle='#3a2606';x.beginPath();x.arc(px,py,3.4,0,7);x.fill();x.fillStyle='#ffe2a0';x.fillRect(px-2|0,py-2|0,2,2)}});

function skinUI(){const u=(k,c)=>'url('+Pics.file(k,()=>c)+')',wood=planks(0x4a3020,3),deep=planks(0x2e2119,11),pale=paper(0xe6d3a4,4),pale2=paper(0xcdb47e,9),red=planks(0x8a3524,6),sea=planks(0x1f4556,8),gold=paper(0xc8912f,13),night=planks(0x14222c,15);
  const css=`:root{--ink:#3a2414;--wood:${u('wood',wood)};--deep:${u('deep',deep)};--paper:${u('paper',pale)};--frame:${u('frame',ropeFrame())};
--btn:${u('btn',plate(sea,'#1a0f06','#d8ad55',2,0))};--go:${u('go',plate(red,'#1a0f06','#f0c468',5,1))};--on:${u('on',plate(gold,'#3a2204','#fff0b8',7,0))};--card:${u('card',plate(pale,'#4a2f16','#f7ecc6',9,0))};--cardoff:${u('cardoff',plate(pale2,'#4a3a26','#d8c494',10,0))};--tag:${u('tag',plate(night,'#120a04','#a8843c',12,0))};
--port:${u('port',porthole(['#0e3348','#155069','#1f6c86'],3))};--portred:${u('portred',porthole(['#5a1e14','#7a2c1c','#9a4128'],4))};--porton:${u('porton',porthole(['#8a5c10','#b8821e','#d8a434'],5))}}
.p{background:var(--wood) repeat;background-size:128px;border:16px solid transparent;border-image:var(--frame) 16 round;border-radius:0;box-shadow:0 0 0 1px #120a04,0 10px 28px #000a;image-rendering:pixelated}
.card{padding:6px}
.card h1{font:700 52px/1 Georgia,"Times New Roman",serif;font-style:italic;color:#ffdc82;text-shadow:0 3px 0 #5a2a14,0 5px 0 #1c0e06,0 0 18px #ffb04055;letter-spacing:3px;padding:6px 0 2px}
.card h2{font:700 italic 20px Georgia,serif;color:#fbe7b0;background:var(--deep);border-bottom:3px solid #c9a35a;box-shadow:0 3px 0 #1c0e06;padding:6px 8px;margin:-6px -6px 10px;text-shadow:0 2px 0 #1c0e06}
.card h3{font:700 italic 16px Georgia,serif;color:#ffdc82;text-shadow:0 2px 0 #1c0e06;border-bottom:2px dotted #c9a35a88;padding-bottom:2px}
.card p{color:#f8edd0;text-shadow:0 1px 0 #1c0e06}
.btn,.tile,.li,.sq,.chip,.pills span,.goals span,#toast div,#dlg .skip,.room button{border-style:solid;border-width:7px;border-radius:0;background:none;image-rendering:pixelated}
.btn{border-image:var(--btn) 8 fill round;color:#fbeecb;text-shadow:0 1px 0 #000c;padding:4px 10px;font-weight:600;min-height:44px}
.btn.go{border-image-source:var(--go);background:none}.btn.on{border-image-source:var(--on);background:none;color:#2a1804;text-shadow:0 1px 0 #fff6}
.btn:active,.act:active,.tile:active{transform:translateY(2px);filter:brightness(1.15)}
.btn:disabled{opacity:1;filter:grayscale(.85) brightness(.7)}
.li,.tile{border-image:var(--card) 8 fill round;background:none;color:var(--ink)}
.li{padding:3px 5px}.li b{font-family:Georgia,serif;color:#5a2410}.li small{opacity:1;color:var(--ink)}
.tile{padding:3px 2px}.tile b{font-family:Georgia,serif;color:#5a2410}.tile small{opacity:1}
.tile.on{border-image-source:var(--on);background:none}
.tile:disabled{opacity:1;border-image-source:var(--cardoff);filter:brightness(.8) saturate(.7)}
.li span[style],.li b[style]{text-shadow:none}
.quote{color:#f8edd0}
.chip,.sq,.pills span,.goals span,#toast div,#dlg .skip{border-image:var(--tag) 8 fill round;color:#f8edd0;text-shadow:0 1px 0 #000}
.chip{padding:0 5px}.chip b{color:#ffdc82}.sq{display:grid;place-items:center;width:46px;height:46px}
.pills span,.goals span{border-width:4px;padding:0 5px}.goals span.ok,.pills span.ok{color:#a8f08f}
#toast div{padding:1px 8px}
.act{border:0;background:var(--port) center/contain no-repeat;color:#fdf0c8;font-weight:700;text-shadow:0 1px 2px #000,0 0 4px #000;image-rendering:pixelated}
.act.big{background-image:var(--portred)}.act.on{background:var(--porton) center/contain no-repeat}
.belt button{border:0;background:var(--port) center/contain no-repeat;image-rendering:pixelated;width:50px;height:50px}.belt button.on{background-image:var(--porton)}
.belt small{background:#1c1006;border:1px solid #c9a35a}
.air i,.tension i{border:2px solid #c9a35a;border-radius:0;background:#1c1006;height:12px}.air i s,.tension i s{image-rendering:pixelated;box-shadow:inset 0 3px 0 #ffffff66,inset 0 -3px 0 #00000055}
#stick{border:0;background:var(--port) center/contain no-repeat;opacity:.55}#stick i{background:var(--porton) center/contain no-repeat}
#dlg b{font:700 italic 17px Georgia,serif;text-shadow:0 2px 0 #1c0e06}#dlg .box{padding:2px}#dlg canvas,#dlg .pic{background:var(--paper);border:3px solid #c9a35a;box-shadow:0 0 0 2px #1c0e06}#dlg p{color:#fbf0d4}
.room{background:var(--deep);border:4px solid #c9a35a;border-radius:0;gap:1px;padding:2px}.room button{border-width:0;background:var(--paper);background-size:48px}.room button.fx{background:var(--wood);background-size:48px}.room button.tb{background:#e8c88a}.room button.dc{background:#9ab88a}.room button.st{background:#c89a68}.room button.rg{background:#b85a40}.room img{height:100%;max-height:20px}
.cup{border-color:#e8d9b0;border-width:4px}
.ic16{height:1.35em;width:auto;vertical-align:-.3em;image-rendering:pixelated}
.tile>.big,.tile>span>.ic16{height:30px}.act .ic16{height:28px;display:block;margin:0 auto}.belt .ic16,.sq .ic16{height:26px;vertical-align:middle}.li .ic .ic16{height:34px}
.tile small .ic16,.tile b .ic16,.btn small .ic16{display:inline;margin:0;height:1.3em}
.meter{height:8px;background:#1c1006;border:1px solid #8a6a30;margin-top:3px}.meter s{display:block;height:100%;background:#6aa84a}`;
  const el=document.createElement('style');el.textContent=css;document.head.appendChild(el)}

/* ---------- the little pictures: 16 by 16 ---------- */
const ICONS={
 coin:p=>{p.ell(8,8,6.4,6.4,0xd89a28);p.ell(8,8,4.4,4.4,0xf4c84a);p.cap(8,5,.9,8,11,.9,0x8a5a10);p.cap(6,7,.6,10,7,.6,0x8a5a10)},
 star:p=>{const q=[];for(let i=0;i<10;i++){const a=-1.57+i*.628,r=i%2?3:7;q.push([8+Math.cos(a)*r,8.5+Math.sin(a)*r])}p.poly(q,0xf0c030,.65)},
 ok:p=>{p.cap(3,8,1.5,6,12,1.5,0x5aa83a);p.cap(6,12,1.5,13,3,1.5,0x5aa83a)},
 close:p=>{p.cap(4,4,1.6,12,12,1.6,0xc8482a);p.cap(12,4,1.6,4,12,1.6,0xc8482a)},
 pause:p=>{p.cap(5,3,1.7,5,12,1.7,0xe8d8a8);p.cap(11,3,1.7,11,12,1.7,0xe8d8a8)},
 skip:p=>{p.poly([[2,3],[8,8],[2,13]],0xe8d8a8,.6);p.poly([[8,3],[14,8],[8,13]],0xe8d8a8,.6)},
 up:p=>{p.poly([[8,2],[14,9],[2,9]],0xe8d8a8,.65);p.cap(8,9,2,8,13,2,0xe8d8a8)},
 arrow:p=>{p.cap(2,8,1.3,10,8,1.3,0xc87a3a);p.poly([[8,3],[14,8],[8,13]],0xc87a3a,.55)},
 sound:p=>{p.poly([[2,6],[5,6],[9,2],[9,13],[5,10],[2,10]],0xe8d8a8,.55);p.ln(11,5,12,8,0xe8d8a8);p.ln(12,8,11,11,0xe8d8a8);p.ln(13,3,15,8,0xe8d8a8);p.ln(15,8,13,13,0xe8d8a8)},
 mute:p=>{p.poly([[2,6],[5,6],[9,2],[9,13],[5,10],[2,10]],0x9a8a6a,.55);p.ln(11,5,15,11,0xd8502a);p.ln(15,5,11,11,0xd8502a)},
 moon:p=>{p.ell(8,8,6,6,0xd8e0ff,{clip:(x,y)=>(x-11.5)**2+(y-5.5)**2>22})},
 sun:p=>{p.ell(8,8,3.6,3.6,0xf8c838);for(let i=0;i<8;i++){const a=i*.785;p.ln(8+Math.cos(a)*5,8+Math.sin(a)*5,8+Math.cos(a)*7,8+Math.sin(a)*7,0xf0a028)}},
 cam:p=>{p.poly([[2,5],[14,5],[14,13],[2,13]],0x6a5a4a,.5);p.poly([[4,3],[8,3],[9,5],[3,5]],0x8a7a5a,.6);p.ell(8.5,9,3.2,3.2,0x2a4a6a);p.ell(8.5,9,1.6,1.6,0x6ab0d8);p.dot(12,6,0xf8e8a0)},
 plate:p=>{p.ell(8,9,7,4.4,0xe8e4d8);p.ell(8,8.6,4.6,2.8,0xc8d0d4);p.cap(5,8,1.4,11,8,1.2,0xd8883a);p.poly([[11,8],[14,6],[14,10]],0xd8883a,.5)},
 mask:p=>{p.ell(8,7,6.5,5,0xb8862a);p.ell(8,7,4.6,3.2,0x4aa8c0);p.ln(5,6,7,5,0xe8ffff);p.cap(5,13,1.6,11,13,1.6,0x8a6a3a)},
 scroll:p=>{p.poly([[4,3],[12,3],[12,13],[4,13]],0xe8d8a8,.65);p.cap(3,3,1.6,13,3,1.6,0xc8a86a);p.cap(3,13,1.6,13,13,1.6,0xc8a86a);for(const y of[6,8,10])p.ln(6,y,10,y,0x6a4a2a)},
 wrench:p=>{p.cap(4,12,1.6,10,6,1.6,0xa8b0b8);p.ell(11,5,3.4,3.4,0xa8b0b8,{clip:(x,y)=>!((x>=11&&y<=4)&&(x-y>7))});p.dot(12,4,0x1c1420);p.dot(13,3,0x1c1420);p.ell(4,12,2.2,2.2,0xa8b0b8)},
 leaf:p=>{p.ell(9,7,6,3.6,0x5a9a3a,{rot:-.75});p.ln(3,14,11,5,0xbfe08a)},
 chef:p=>{p.ell(5,6,3.2,3.2,0xf4f0e4);p.ell(11,6,3.2,3.2,0xf4f0e4);p.ell(8,4.5,3.6,3.4,0xf4f0e4);p.poly([[4,7],[12,7],[11,13],[5,13]],0xf4f0e4,.7);p.ln(5,11,11,11,0xb0a890)},
 chair:p=>{p.cap(4,2,1.2,4,14,1.2,0x9a6a3a);p.cap(4,8,1.4,12,8,1.4,0xb8834a);p.cap(12,8,1.2,12,14,1.2,0x9a6a3a);p.cap(4,4,.9,8,4,.9,0x9a6a3a)},
 basket:p=>{p.ell(8,6,5,4.6,0x8a6030,{clip:(x,y)=>y<6&&((x-8)**2/16+(y-6)**2/13)>.55});p.poly([[2,7],[14,7],[12,14],[4,14]],0xc89048,.55);for(const x of[5,8,11])p.ln(x,8,x,13,0x6a4420);p.ln(3,10,13,10,0x6a4420)},
 fish:p=>{p.ell(7,8,5.4,3.6,0x5a9ab8);p.poly([[11,8],[15,4],[15,12]],0x4a82a0,.5);p.dot(4,7,0x101018);p.ln(6,10,9,10,0xd8ecf0)},
 book:p=>{p.poly([[3,3],[13,3],[13,13],[3,13]],0x8a3a2a,.5);p.poly([[4,12],[13,12],[13,14],[4,14]],0xf0e6c8,.7);p.cap(4.5,3,1,4.5,13,1,0x5a2016);p.ell(9,7,2,2,0xe8c04a)},
 lock:p=>{p.ell(8,6,3.8,4,0x9aa0a8,{clip:(x,y)=>y<8&&((x-8)**2+(y-6)**2)>4});p.poly([[3,7],[13,7],[13,14],[3,14]],0xc89a38,.55);p.cap(8,10,1.1,8,12,.8,0x3a2408)},
 jar:p=>{p.poly([[4,5],[12,5],[13,13],[3,13]],0x88c0c8,.6);p.cap(5,3,1.3,11,3,1.3,0x9a6a3a);p.ell(7,11,2,1.5,0xf4c84a);p.ell(10,10,1.8,1.4,0xd89a28)},
 walk:p=>{p.ell(8,3,2,2,0xe0ac82);p.cap(8,5,1.8,8,9,1.6,0x4a7ab0);p.cap(8,9,1.1,5,14,1,0x3a2a20);p.cap(8,9,1.1,11,14,1,0x3a2a20);p.cap(8,6,.8,12,8,.8,0x4a7ab0)},
 heart:p=>{p.ell(5.4,6,3.4,3.2,0xd83a3a);p.ell(10.6,6,3.4,3.2,0xd83a3a);p.poly([[2,7],[14,7],[8,14]],0xd83a3a,.55);p.dot(4,5,0xffc0b8)},
 heart0:p=>{p.ell(5.4,6,3.4,3.2,0x8a7a62);p.ell(10.6,6,3.4,3.2,0x8a7a62);p.poly([[2,7],[14,7],[8,14]],0x8a7a62,.55)},
 charm:p=>{p.poly([[8,1],[10,6],[15,8],[10,10],[8,15],[6,10],[1,8],[6,6]],0x8ad8d0,.7);p.dot(7,7,0xffffff)},
 envelope:p=>{p.poly([[2,4],[14,4],[14,12],[2,12]],0xf0e2b8,.7);p.ln(2,4,8,9,0x8a6a3a);p.ln(8,9,14,4,0x8a6a3a);p.ell(8,9,1.6,1.6,0xc8382a)},
 tablet:p=>{p.poly([[3,4],[8,1],[13,4],[13,15],[3,15]],0xb0a080,.55);for(const y of[6,9,12])p.ln(5,y,11,y,0x5a4a38)},
 anchor:p=>{p.ell(8,3,2,2,0x8a98a8,{clip:(x,y)=>((x-8)**2+(y-3)**2)>1});p.cap(8,5,1,8,13,1.2,0x8a98a8);p.cap(4,6,.9,12,6,.9,0x8a98a8);p.cap(3,9,1.1,5,12,1.1,0x8a98a8);p.cap(5,12,1.1,8,13,1.1,0x8a98a8);p.cap(8,13,1.1,11,12,1.1,0x8a98a8);p.cap(11,12,1.1,13,9,1.1,0x8a98a8)},
 bell:p=>{p.ell(8,3,1.4,1.4,0xc8923a);p.poly([[6,4],[10,4],[12,10],[14,12],[2,12],[4,10]],0xd8a038,.55);p.ell(8,13.4,1.8,1.6,0x6a4a22)},
 search:p=>{p.ell(6.5,6.5,4.8,4.8,0xc8a04a);p.ell(6.5,6.5,3,3,0x8ad0e8);p.cap(10,10,1.4,14,14,1.4,0x8a5a2a)},
 ring:p=>{p.ell(8,8,6,6,0xf0b030,{clip:(x,y)=>((x-8)**2+(y-8)**2)>12})},
 valve:p=>{p.ell(8,8,6,6,0xc8482a,{clip:(x,y)=>((x-8)**2+(y-8)**2)>16});p.cap(8,3,.8,8,13,.8,0xc8482a);p.cap(3,8,.8,13,8,.8,0xc8482a);p.ell(8,8,2,2,0xe8d8a8)},
 bang:p=>{p.cap(8,2.5,2,8,9,1.3,0xf0b830);p.ell(8,13,1.8,1.8,0xf0b830)},
 spark:p=>{for(const[x,y,r]of[[5,6,3],[11,10,2.6],[11,3,1.8]]){p.cap(x-r,y,.7,x+r,y,.7,0xc8a878);p.cap(x,y-r,.7,x,y+r,.7,0xc8a878)}},
 arrowhead:p=>{p.poly([[8,1],[13,9],[9,8],[9,15],[7,15],[7,8],[3,9]],0xb8c4cc,.6)},
 head_std:p=>{p.cap(3,13,1,10,6,1,0x9a6a3a);p.poly([[14,2],[13,9],[7,3]],0xc8d4dc,.6)},
 head_shock:p=>{p.poly([[9,1],[3,9],[7,9],[5,15],[13,6],[9,6],[11,1]],0xf8d030,.65)},
 head_sleep:p=>{const z=(x,y,s)=>{p.ln(x,y,x+s,y,0x9ab8ff);p.ln(x+s,y,x,y+s,0x9ab8ff);p.ln(x,y+s,x+s,y+s,0x9ab8ff)};z(2,8,6);z(9,3,4);z(11,11,3)},
 head_heavy:p=>{p.poly([[8,1],[14,8],[8,15],[2,8]],0x6a7480,.55);p.ell(8,8,2.4,2.4,0x9aa4b0)},
 head_triple:p=>{for(const x of[3,8,13]){p.cap(x,3,.8,x,9,.8,0xc8d4dc);p.poly([[x-2,4],[x,1],[x+2,4]],0xc8d4dc,.6)}p.cap(3,9,1,13,9,1,0xa8b4c0);p.cap(8,9,1,8,15,1,0x9a6a3a)},
 bait:p=>{p.ell(8,9,5,5,0xc87a4a);for(const[x,y]of[[6,7],[10,8],[7,11],[9,10]])p.dot(x,y,0x6a3a1a);p.ln(8,4,11,1,0xd8d0c0)},
 flare:p=>{p.cap(5,14,1.8,9,8,1.8,0xc8382a);p.ell(11,5,3.4,3.4,0xf8a028);p.ell(11,5,1.6,1.6,0xfff0a0);p.dot(14,2,0xf8c038);p.dot(7,3,0xf8c038)},
 airbottle:p=>{p.cap(8,6,3.6,8,12,3.6,0x3f9a7a);p.cap(8,2,1.4,8,3,1.4,0xc8c8c0);p.cap(6,6,.7,6,11,.7,0xc8ffe8)},
 harpoon:p=>{p.cap(2,14,1.1,11,5,1.1,0x9a6a3a);p.poly([[15,1],[13,8],[8,3]],0xd8e4ec,.65);p.ln(3,11,6,14,0xc8a04a)},
 gun_sling:p=>{p.cap(2,11,1.6,11,6,1.2,0x9a6a3a);p.ln(3,9,12,3,0xd8b05a);p.ln(12,3,11,7,0xd8b05a);p.poly([[15,3],[12,7],[11,3]],0xd8e4ec,.65);p.cap(4,11,1.2,5,14,1,0x6a4426)},
 gun_spring:p=>{p.cap(2,9,2.2,11,7,1.8,0xc8923a);for(let x=4;x<11;x+=2)p.ln(x,6,x+1,11,0x8a5a1a);p.cap(11,7,.8,15,6,.8,0xd8e4ec);p.cap(4,10,1.3,4,14,1.2,0x5a3a22)},
 gun_air:p=>{p.cap(2,8,2.4,9,8,2.4,0x4a8a9a);p.cap(9,8,1.4,15,8,1,0xa8b8c0);p.ell(5,4,2,2,0xe8e0c8);p.cap(5,10,1.3,6,14,1.2,0x3a3a44)},
 gun_bell:p=>{p.cap(1,15,1,9,7,1,0x9a6a3a);p.poly([[10,2],[14,6],[15,11],[11,9],[9,7],[5,1]],0xd8a038,.6);p.dot(12,6,0xfff0c0)},
 boat:p=>{p.poly([[1,9],[15,9],[12,14],[4,14]],0x2f6a9a,.55);p.cap(8,3,.8,8,9,.8,0x8a5a2a);p.poly([[9,3],[13,8],[9,8]],0xf0e6c8,.7)},
 engine:p=>{p.poly([[3,4],[11,4],[11,9],[3,9]],0xc8482a,.55);p.cap(4,3,.8,9,3,.8,0x6a6a74);p.cap(7,9,1.2,7,13,1.2,0x8a9098);p.cap(4,13,.9,10,13,.9,0xb8c0c8);p.ell(13,6,1.6,1.6,0x8a9098)},
 scooter:p=>{p.cap(5,8,3.8,11,8,3.2,0xd8a028);p.ell(12,8,2,2.6,0x3a3a44);p.ln(1,4,3,12,0xb8c4cc);p.ln(3,4,1,12,0xb8c4cc);p.cap(6,4,.8,10,4,.8,0x4a4a54);p.dot(6,7,0xfff0a0)},
 fuel:p=>{p.poly([[3,5],[12,5],[12,14],[3,14]],0xc8482a,.55);p.cap(5,3,1,9,3,1,0x8a2a1a);p.cap(12,5,.8,14,3,.8,0x8a98a8);p.ln(5,8,10,12,0xf0c060);p.ln(10,8,5,12,0xf0c060)},
 feed:p=>{p.poly([[4,5],[12,5],[14,14],[2,14]],0xc8a868,.55);p.cap(5,3,1,11,3,1,0x8a6a3a);p.ell(6,10,1,1,0x8a5a20);p.ell(9,9,1,1,0x8a5a20);p.ell(10,12,1,1,0x8a5a20)},
 bone:p=>{p.cap(3,8,1,12,8,.8,0xe8e0d0);for(const x of[5,7,9,11]){p.ln(x,8,x+1,4,0xe8e0d0);p.ln(x,8,x+1,12,0xe8e0d0)}p.poly([[1,5],[4,8],[1,11]],0xe8e0d0,.7)},
 compost:p=>{p.ell(8,12,6.5,3.6,0x6a4426);p.ell(7,9,3.6,3,0x7a5232);p.cap(9,7,.6,9,3,.6,0x5a9a3a);p.ell(11,3.6,2,1.2,0x6ab04a,{rot:-.5})},
 water:p=>{p.ell(8,10.5,4.6,4.4,0x4aa8d8);p.poly([[8,1],[12,9],[4,9]],0x4aa8d8,.6);p.dot(6,10,0xe8ffff)},
 gear:p=>{for(let i=0;i<8;i++)p.ell(8+Math.cos(i*.785)*5.6,8+Math.sin(i*.785)*5.6,1.6,1.6,0xb8923a);p.ell(8,8,5,5,0xc8a04a);p.ell(8,8,2,2,0x3a2a14)},
 pearl:p=>{p.ell(8,8,5,5,0xe8e0f4);p.ell(6,6,1.6,1.6,0xffffff)},
 brass:p=>{p.poly([[2,11],[6,4],[14,4],[10,11]],0xd8a43a,.65);p.poly([[2,11],[10,11],[10,13],[2,13]],0x9a6a20,.5);p.poly([[10,11],[14,4],[14,6],[10,13]],0x7a5018,.4)},
 rope:p=>{for(let i=0;i<3;i++)p.ell(8,11-i*3,6,2.6,0xc9a56a,{dark:i%2*.12});p.ell(8,5,2.4,1,0x3a2a20)},
 cloth:p=>{p.cap(4,10,3,12,10,3,0x5f8fa8);p.cap(4,6,2.4,12,6,2.4,0xb5604a);p.ln(12,4,12,13,0x2a4a5a)},
 plank:p=>{p.cap(2,11,2,13,8,2,0x9a6a3a);p.cap(3,6,2,14,4,2,0xb8834a);p.dot(4,11,0x3a2414)},
 weed:p=>{for(let i=0;i<4;i++)p.cap(8,14,1,3+i*3.4,3+Math.abs(i-1.5)*2,1.2,i%2?0x4f8f4a:0x7ab04a)},
 copper:p=>{p.cap(3,12,2,13,4,2,0xc8703a);p.cap(3,6,1.4,8,3,1.4,0xa8562a);p.dot(6,10,0x6ac8a8);p.dot(11,6,0x6ac8a8)},
 scale:p=>{for(const[x,y]of[[5,5],[11,5],[8,8],[5,11],[11,11]])p.ell(x,y,3.2,3.2,0x8ab8c8,{clip:(X,Y)=>Y>=y-1})},
 crystal:p=>{p.poly([[5,2],[9,6],[7,14],[3,9]],0x6ad8e8,.65);p.poly([[11,5],[14,9],[11,14],[8,11]],0x9ab0ff,.6)},
 bronze:p=>{p.poly([[3,4],[13,3],[14,12],[2,13]],0xa87a3a,.5);p.ell(8,8,3,3,0xc89a50,{clip:(x,y)=>((x-8)**2+(y-8)**2)>3});p.dot(4,5,0x6ac8a8)},
 part:p=>{p.ell(6,6,4,4,0x9aa4b0,{clip:(x,y)=>((x-6)**2+(y-6)**2)>2});p.cap(8,8,1.6,13,13,1.6,0xc8a04a)},
 plotempty:p=>{p.poly([[2,6],[14,6],[15,13],[1,13]],0x7a5232,.5);for(const y of[8,11])p.ln(3,y,13,y,0x4a2f1a)},
 sprout:p=>{p.cap(8,14,.9,8,8,.9,0x5a9a3a);p.ell(5,7,3,1.8,0x6ab04a,{rot:.5});p.ell(11,6,3,1.8,0x6ab04a,{rot:-.5})},
 counter:p=>{p.poly([[1,6],[15,6],[15,13],[1,13]],0x8a5a34,.5);p.cap(1,6,1.2,15,6,1.2,0xc8a04a)},
 door:p=>{p.poly([[4,2],[12,2],[12,15],[4,15]],0x2f6a70,.5);p.dot(10,9,0xf0c84a);p.ln(6,4,10,4,0x1c3a40)},
 f_plant:p=>{p.poly([[5,10],[11,10],[10,15],[6,15]],0xb8603a,.55);p.ell(8,6,4.6,4.4,0x5a8a4a);p.dot(6,5,0x9ac86a)},
 f_barrel:p=>{p.cap(8,5,4.6,8,11,4.6,0x8a5a32);p.ln(3,6,13,6,0x4a4a54);p.ln(3,11,13,11,0x4a4a54)},
 f_crates:p=>{p.poly([[2,7],[10,7],[10,15],[2,15]],0xa9783f,.55);p.poly([[7,2],[14,2],[14,9],[7,9]],0xc09058,.55);p.ln(2,7,10,15,0x5a3a22);p.ln(7,2,14,9,0x5a3a22)},
 f_lamp:p=>{p.cap(8,6,.8,8,14,.8,0x6a6a74);p.cap(5,14,1,11,14,1,0x6a6a74);p.poly([[5,2],[11,2],[13,7],[3,7]],0xf8d878,.75)},
 f_stove:p=>{p.poly([[3,5],[13,5],[13,15],[3,15]],0x3f8a92,.5);p.cap(10,1,1,10,5,1,0x3a3a44);p.ell(8,10,2.4,2.4,0xf8802a);p.ln(3,7,13,7,0xe8e0c8)},
 f_aqua:p=>{p.poly([[1,4],[15,4],[15,13],[1,13]],0x3a98b8,.55);p.ell(7,8,2.6,1.8,0xf0a030);p.poly([[9,8],[12,6],[12,10]],0xf0a030,.5);p.cap(2,13,1,14,13,1,0x8a6a42)},
 f_shelf:p=>{p.poly([[2,2],[14,2],[14,15],[2,15]],0x7a4a28,.45);for(const y of[4,9])for(let i=0;i<5;i++)p.cap(4+i*2.2,y,.8,4+i*2.2,y+3,.8,[0xc8482a,0x3a7a9a,0xd8a43a,0x5a9a4a,0x8a5a9a][(i+y)%5])},
 f_clock:p=>{p.poly([[4,1],[12,1],[12,15],[4,15]],0x8a5a32,.5);p.ell(8,5,3,3,0xf0e8d0);p.ln(8,5,8,3,0x1c1420);p.ln(8,5,10,6,0x1c1420);p.ell(8,11,1.6,1.6,0xe8c04a)},
 f_wheel:p=>{for(let i=0;i<8;i++){const a=i*.785;p.cap(8,8,.8,8+Math.cos(a)*7,8+Math.sin(a)*7,.9,0x9a6a3a)}p.ell(8,8,4.6,4.6,0xb8834a,{clip:(x,y)=>((x-8)**2+(y-8)**2)>9})},
 f_piano:p=>{p.poly([[1,4],[15,4],[15,12],[1,12]],0x2a2028,.45);p.poly([[2,9],[14,9],[14,12],[2,12]],0xf4f0e4,.75);for(let x=3;x<14;x+=2)p.ln(x,9,x,10,0x14101a)},
 f_fount:p=>{p.ell(8,12,7,3,0x9aa4b0);p.ell(8,11.4,5,1.8,0x4aa8d8);p.cap(8,11,1.2,8,6,1,0x9aa4b0);p.ln(8,5,4,9,0xa8e0f8);p.ln(8,5,12,9,0xa8e0f8);p.dot(8,3,0xe8ffff)},
 f_tele:p=>{p.cap(3,9,1.6,13,3,2.2,0xc8a04a);p.ln(8,8,5,15,0x6a4a2a);p.ln(8,8,11,15,0x6a4a2a)},
 f_column:p=>{p.cap(8,3,2.6,8,13,2.6,0xb8c0b4);p.cap(4,2,1.2,12,2,1.2,0xd0d8cc);p.cap(4,14,1.2,12,14,1.2,0x9aa49a);for(const x of[7,9])p.ln(x,4,x,12,0x7a847a)},
 f_statue:p=>{p.ell(8,4,2.4,2.4,0xa8b0a4);p.poly([[5,6],[11,6],[12,12],[4,12]],0x98a094,.55);p.poly([[3,12],[13,12],[13,15],[3,15]],0x7a8478,.5)},
 f_cat:p=>{p.ell(8,13,7,2.6,0xb8482a);p.ell(8,10,4.4,3.2,0xd98a3a);p.ell(11.4,8,2.8,2.6,0xd98a3a);p.poly([[9,7],[10,3],[12,6]],0xd98a3a,.55);p.poly([[12,6],[14,3],[14,8]],0xd98a3a,.45)}};
const iconUrls={},iconCvs={};
function iconCv(k){return iconCvs[k]||(iconCvs[k]=(()=>{const p=new P(18,18,9,9),q=new P(16,16,8,8);(ICONS[k]||ICONS.spark)(q);for(let y=0;y<16;y++)p.d.set(q.d.subarray(y*64,y*64+64),((y+1)*18+1)*4);return p.outline(.25).canvas()})())}
const iconPic=k=>(Pics.set('u-'+k,iconCv(k)),Pics.of('u-'+k));
const icon=(k,h)=>'<img class="ic16" src="'+(iconUrls[k]||(iconUrls[k]=iconPic(k)))+'"'+(h?' style="height:'+h+'px"':'')+' alt="">';
const drawIcon=(ctx,k,x,y,s=20)=>{const sm=ctx.imageSmoothingEnabled;ctx.imageSmoothingEnabled=false;ctx.drawImage(iconCv(k),x-s/2,y-s/2,s,s);ctx.imageSmoothingEnabled=sm};
/* swap {name} for its picture wherever text reaches the page */
const TOKEN=/\{([a-z][a-z0-9_]*)\}/g;
const plainText=s=>String(s).replace(TOKEN,'').trim();
function swapNode(n){const s=n.nodeValue;if(!s||s.indexOf('{')<0||!n.parentNode||/^(SCRIPT|STYLE)$/.test(n.parentNode.nodeName))return;TOKEN.lastIndex=0;if(!TOKEN.test(s))return;TOKEN.lastIndex=0;const f=document.createDocumentFragment();let at=0,m;
  while((m=TOKEN.exec(s))){if(!ICONS[m[1]])continue;f.appendChild(document.createTextNode(s.slice(at,m.index)));const i=document.createElement('img');i.className='ic16';i.alt='';i.src=iconUrls[m[1]]||(iconUrls[m[1]]=iconPic(m[1]));f.appendChild(i);at=m.index+m[0].length}
  if(!at)return;f.appendChild(document.createTextNode(s.slice(at)));n.parentNode.replaceChild(f,n)}
function swapAll(el){if(el.nodeType===3){swapNode(el);return}const w=document.createTreeWalker(el,NodeFilter.SHOW_TEXT),list=[];while(w.nextNode())list.push(w.currentNode);list.forEach(swapNode)}
skinUI();
new MutationObserver(ms=>{for(const m of ms){if(m.type==='characterData')swapNode(m.target);else for(const n of m.addedNodes)if(n.isConnected)swapAll(n)}}).observe(document.body,{subtree:true,childList:true,characterData:true});
