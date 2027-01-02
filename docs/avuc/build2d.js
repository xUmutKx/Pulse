'use strict';
/* Buildings as flat pixel drawings, for the flat view. Each is three layers over one another:
   walls and roof drawn in greys (tinted by the people's colours when shown) and the details in their own colours. */
const B2={};
const b2Of=(kind,roof,tex,era)=>{
  const DW={hut:[2,1,16],house:[3,1,22],manor:[3,2,20],hall:[4,1,30],school:[3,2,18],barrack:[3,1,20]};
  if(DW[kind]&&era===0){const sh=roof==='dome'?'mound':roof==='leaf'||roof==='cap'?roof:'tent';return'b_0_'+sh+'_'+DW[kind][0]}
  if(DW[kind]&&era>=3)return'b_3_'+kind;
  if(DW[kind])return'b_1_'+kind+'_'+roof+'_'+tex;
  return'b_k_'+kind};
(()=>{
  const S=20,G=v=>[v,v,v],INK='#241a14';
  const layers=(w,h)=>[new P(w,h),new P(w,h),new P(w,h)];
  /* a wall of planks or stones, lit from the left, with an outline */
  const wall=(p,x,y,w,h,tex)=>{p.r(x,y,w,h,G(168));if(tex==='stone'){for(let j=0;j<h;j+=5){p.r(x,y+j,w,1,G(122));for(let i=(j/5%2)*4;i<w;i+=8)p.r(x+i,y+j,1,5,G(130))}}else if(tex==='brick'){for(let j=0;j<h;j+=4){p.r(x,y+j,w,1,G(190));for(let i=(j/4%2)*3;i<w;i+=7)p.r(x+i,y+j,1,4,G(188))}}else{for(let i=0;i<w;i+=5){p.r(x+i,y,1,h,G(126));p.r(x+i+1,y,1,h,G(186))}}
    p.r(x,y,Math.max(2,w*.12|0),h,G(196));p.r(x+w-Math.max(2,w*.16|0),y,Math.max(2,w*.16|0),h,G(132));p.r(x,y,w,2,G(110));p.r(x,y,1,h,G(56));p.r(x+w-1,y,1,h,G(56));p.r(x,y+h-1,w,1,G(56))};
  /* roofs: x,y is the left eave, w the width, h the rise */
  const roofs={
    gable:(p,x,y,w,h)=>{for(let j=0;j<h;j++){const in_=Math.round((h-1-j)*(w*.3)/h),a=x+in_,n=w-in_*2;p.r(a,y-h+j,n,1,G(j%4===3?128:j%4===0?205:172));for(let i=(j/4|0)%2*3;i<n;i+=6)p.r(a+i,y-h+j,1,1,G(135));p.r(a,y-h+j,2,1,G(70));p.r(a+n-2,y-h+j,2,1,G(70))}p.r(x+Math.round(w*.3),y-h,w-Math.round(w*.3)*2,2,G(90));p.r(x,y-1,w,2,G(84))},
    cone:(p,x,y,w,h)=>{for(let j=0;j<h;j++){const n=Math.max(2,Math.round(w*(j+1)/h)),a=x+((w-n)>>1);p.r(a,y-h+j,n>>1,1,G(j%4===3?140:204));p.r(a+(n>>1),y-h+j,n-(n>>1),1,G(j%4===3?106:150));p.r(a,y-h+j,1,1,G(70));p.r(a+n-1,y-h+j,1,1,G(70))}p.r(x,y-1,w,2,G(84))},
    dome:(p,x,y,w,h)=>{for(let j=0;j<h;j++){const t=1-(j+.5)/h,n=Math.round(w*Math.sqrt(Math.max(0,1-t*t))),a=x+((w-n)>>1);p.r(a,y-h+j,n,1,G(170));p.r(a+(n*.14|0),y-h+j,n*.3|0,1,G(212));p.r(a+(n*.72|0),y-h+j,n*.28|0,1,G(128));p.r(a,y-h+j,1,1,G(70));p.r(a+n-1,y-h+j,1,1,G(70))}for(let i=5;i<w-4;i+=9)p.r(x+i,y-(h*.4|0),3,2,G(232));p.r(x+1,y-1,w-2,2,G(90))},
    flat:(p,x,y,w,h)=>{const t=Math.max(5,h*.4|0);p.r(x,y-t,w,t,G(176));p.r(x,y-t,w,2,G(214));p.r(x,y-2,w,2,G(100));for(let i=0;i<w;i+=8)p.r(x+i,y-t-3,4,3,G(160));p.r(x,y-t,1,t,G(70));p.r(x+w-1,y-t,1,t,G(70))}};
  roofs.leaf=(p,x,y,w,h)=>{roofs.dome(p,x,y,w,h);for(let i=0;i<w*h/9;i++){const a=x+((i*37)%(w-3))+1,b=y-h+2+((i*17)%(h-3));if(p.a(a,b))p.r(a,b,2,1,G(i%3?222:122))}};
  roofs.cap=(p,x,y,w,h)=>{roofs.dome(p,x,y,w,h);for(let i=0;i<5;i++)p.e(x+w*(.18+i*.16),y-h*(i%2?.55:.3),2.2,2.2,G(240))};
  const win=(d,x,y,w=5,h=6,lit)=>{d.r(x-1,y-1,w+2,h+2,'#4a3020');d.r(x,y,w,h,lit?'#ffd874':'#5a88a8');d.r(x,y,w,2,lit?'#fff0b0':'#9cc4d8');d.r(x+(w>>1),y,1,h,'#4a3020');d.r(x-1,y+h+1,w+2,1,'#e8dcc0')};
  const door=(d,x,y,w=8,h=12)=>{d.r(x-1,y-h-1,w+2,h+1,'#3a2416');d.r(x,y-h,w,h,'#8a5a30');for(let i=2;i<w;i+=3)d.r(x+i,y-h,1,h,'#6a4222');d.px(x+w-2,y-(h>>1),'#f0d060');d.r(x-2,y-1,w+4,2,'#a8a094')};
  const add=(key,L,wW)=>{const[a,b,c]=L;put(key+'_w',a);put(key+'_r',b);put(key+'_d',c);B2[key]={w:a.w/S,h:a.h/S,l:[key+'_w',key+'_r',key+'_d']}};
  /* dwellings of wood or stone */
  const DW={hut:[2,1,16,18],house:[3,1,22,22],manor:[3,2,18,22],hall:[4,1,28,28],school:[3,2,17,18],barrack:[3,1,20,16]};
  for(const kind in DW){const[tw,floors,fh,rh]=DW[kind],W=tw*S,ww=W-8,H=floors*fh+rh+8,base=H-1,top=base-floors*fh,id='b_1_'+kind;
    for(const tex of['plank','stone']){const a=new P(W,H);wall(a,4,top,ww,floors*fh,tex);put(id+'_w_'+tex,a)}
    for(const roof of['gable','cone','dome','flat','leaf','cap']){const b=new P(W,H);roofs[roof](b,0,top+1,W,rh);put(id+'_r_'+roof,b)}
    for(const chim of[0,1]){if(chim&&kind==='hut')continue;const d=new P(W,H);
      if(chim){d.r(W-18,top-rh,7,rh*.6|0,'#8c8078');d.r(W-19,top-rh,9,3,'#5c524c');d.r(W-18,top-rh+3,2,rh*.6-3|0,'#a89c92')}
      door(d,(W>>1)-4,base,8,Math.min(13,fh-3));
      for(let f=0;f<floors;f++){const y=base-(f+1)*fh+Math.max(3,fh*.25|0);for(const x of tw>2?[10,W-15]:[8])win(d,x,y);if(f)win(d,(W>>1)-2,y);if(tw>3){win(d,20,y);win(d,W-25,y)}}
      if(kind==='house'||kind==='manor'){for(const x of[9,W-16]){d.r(x,base-4,7,2,'#7a4a28');for(let i=0;i<3;i++)d.px(x+1+i*2,base-5,['#e05050','#f0c040','#e888c0'][i])}}
      if(kind==='hall'){d.r((W>>1)-8,top+3,16,6,'#e0b84a');d.r((W>>1)-6,top+5,12,2,'#8a6420')}
      if(kind==='school'){d.e(W/2,top-rh*.35,4,4,'#f4ecd8');d.r(W/2,top-rh*.35-3,1,4,INK);d.r(W/2,top-rh*.35,3,1,INK)}
      if(kind==='barrack'){for(const x of[7,W-14]){d.r(x,base-9,2,9,'#6a4222');d.r(x+4,base-9,2,9,'#6a4222');d.r(x-1,base-10,8,2,'#c8ccd0')}}
      put(id+'_d_'+chim,d)}
    for(const roof of['gable','cone','dome','flat','leaf','cap'])for(const tex of['plank','stone'])B2[id+'_'+roof+'_'+tex]={w:tw,h:H/S,l:[id+'_w_'+tex,id+'_r_'+roof,id+'_d_'+(roof==='gable'&&kind!=='hut'?1:0)]}}
  /* the first age: hides, mounds, leaves */
  for(const tw of[2,3,4])for(const sh of['tent','mound','leaf','cap']){const W=tw*S,h=tw*13,[a,b,d]=layers(W,h+8),base=h+7;
    if(sh==='tent'){roofs.cone(b,3,base+1,W-6,h);for(let i=0;i<3;i++){const x=(W>>1)-5+i*5;d.r(x,base-h-5,1,9,'#5c3c22')}for(let j=0;j<12;j++){const n=1+(j*.8|0);d.r((W>>1)-(n>>1),base-12+j,n,1,'#2c1c12')}for(let i=8;i<W-8;i+=7)d.px(i,base-6,'#6a4a30')}
    else if(sh==='mound'){roofs.dome(b,2,base+1,W-4,h*.72|0);for(let i=0;i<tw*6;i++){const x=6+(i*23)%(W-12),y=base-2-(i*11)%(h*.5|0);if(b.a(x,y))d.r(x,y,3,2,'#8a847a')}d.r((W>>1)-5,base-9,10,9,'#241a14');d.r((W>>1)-7,base-11,14,3,'#a09a90')}
    else{wall(a,(W>>1)-3,base-(h*.6|0),6,h*.6|0,'plank');(sh==='cap'?roofs.cap:roofs.leaf)(b,1,base-(h*.45|0),W-2,h*.55|0);d.r((W>>1)-1,base-6,3,6,'#241a14')}
    add('b_0_'+sh+'_'+tw,[a,b,d])}
  /* after steam: blocks of flats */
  const AP={hut:[2,3],house:[3,4],manor:[3,6],hall:[4,5],school:[3,3],barrack:[3,3]};
  for(const kind in AP){const[tw,n]=AP[kind],W=tw*S,ww=W-6,fh=13,H=n*fh+22,[a,b,d]=layers(W,H),base=H-1,top=base-n*fh;
    wall(a,3,top,ww,n*fh,'brick');b.r(1,top-4,W-2,5,G(180));b.r(1,top-4,W-2,2,G(220));for(let f=1;f<n;f++)b.r(3,base-f*fh,ww,1,G(150));b.r(3,base-fh,ww,3,G(170));
    for(let f=0;f<n;f++){const y=base-(f+1)*fh+4;for(let x=8,i=0;x<=W-12;x+=11,i++){if(!f&&Math.abs(x+2-W/2)<9)continue;win(d,x,y,5,6,(i*7+f*5+tw)%4===0);if(f&&kind!=='school'&&(i+f)%3===1){d.r(x-3,y+7,11,1,'#3c3c44');for(let k=-3;k<8;k+=2)d.r(x+k,y+8,1,2,'#3c3c44')}}}
    door(d,(W>>1)-4,base,8,11);d.r((W>>1)-8,base-14,16,3,'#c84a3a');for(let i=0;i<16;i+=4)d.r((W>>1)-8+i,base-14,2,3,'#f4ecd8');
    d.r(W-19,top-12,10,8,'#9a9ea8');d.r(W-18,top-13,8,1,'#c4c8d0');d.r(W-19,top-4,2,2,'#5c5c64');d.r(W-11,top-4,2,2,'#5c5c64');d.r(11,top-18,1,14,'#5c5c64');d.r(8,top-17,7,1,'#5c5c64');d.r(9,top-14,5,1,'#5c5c64');d.px(11,top-19,'#e04040');
    if(kind==='school'){d.e(W/2,top+8,4,4,'#f4ecd8');d.r(W/2,top+5,1,4,INK)}
    add('b_3_'+kind,[a,b,d])}
  /* the other buildings, the same through the ages */
  const one=(kind,tw,h,f)=>{const W=tw*S,L=layers(W,h);f(...L,W,h-1);add('b_k_'+kind,L)};
  one('fire',2,30,(a,b,d,W,y)=>{for(let i=0;i<7;i++)d.e(8+i*4,y-3-(i%2),3,3,'#9a948c');d.r(10,y-8,20,3,'#6a4222');for(let j=0;j<13;j++){const n=12-j;d.r(20-(n>>1),y-9-j,n,1,j<4?'#e8582c':j<8?'#f8a030':'#ffe070')}});
  one('tower',2,88,(a,b,d,W,y)=>{wall(a,9,y-58,22,58,'stone');a.r(5,y-62,30,5,G(150));roofs.cone(b,4,y-61,32,22);door(d,16,y,8,12);win(d,17,y-32,5,7);win(d,17,y-50,5,7)});
  one('castle',5,104,(a,b,d,W,y)=>{wall(a,16,y-52,68,52,'stone');for(let x=18;x<80;x+=11)a.r(x,y-58,6,6,G(160));for(const x of[3,75]){wall(a,x,y-70,22,70,'stone');roofs.cone(b,x-3,y-69,28,26);win(d,x+8,y-56,5,8);win(d,x+8,y-34,5,8)}door(d,42,y,16,22);for(let x=45;x<58;x+=4)d.r(x,y-22,1,22,'#3a3a40');for(const x of[28,66])win(d,x,y-40,6,9);d.r(46,y-46,8,12,'#c8342c');d.r(48,y-43,4,4,'#f0c040')});
  one('forge',3,62,(a,b,d,W,y)=>{wall(a,5,y-26,36,26,'stone');roofs.gable(b,1,y-25,44,18);d.r(43,y-40,13,40,'#78706c');d.r(41,y-42,17,4,'#564e4a');d.r(44,y-36,3,34,'#948a84');d.r(45,y-13,9,10,'#2a1a14');d.r(47,y-9,5,6,'#f89030');d.r(48,y-7,3,3,'#ffe070');door(d,13,y,11,15);d.r(30,y-8,10,3,'#4a4a52');d.r(33,y-5,4,5,'#3a3a40')});
  one('mill',3,64,(a,b,d,W,y)=>{for(let j=0;j<40;j++){const n=22+(j*.35|0);a.r(30-(n>>1),y-39+j,n,1,G(j%5?176:130));a.r(30-(n>>1),y-39+j,3,1,G(206));a.r(30+(n>>1)-4,y-39+j,4,1,G(128))}roofs.cone(b,14,y-38,32,20);door(d,26,y,8,12);win(d,27,y-26,5,6)});
  one('mine',3,48,(a,b,d,W,y)=>{for(let j=0;j<34;j++){const n=20+Math.round(38*Math.sin(Math.min(1,(j+4)/34)*1.5));a.r(30-(n>>1),y-33+j,n,1,G(150));a.r(30-(n>>1),y-33+j,n*.3|0,1,G(182))}for(let i=0;i<22;i++)a.r(8+(i*17)%42,y-26+(i*7)%24,5,3,G(i%2?122:190));d.r(20,y-20,20,20,'#1c140e');for(const x of[18,39])d.r(x,y-22,3,22,'#8a5a30');d.r(17,y-24,26,4,'#a46c3a');d.r(42,y-8,12,6,'#5c5c64');d.r(44,y-10,8,3,'#d8a83c');d.px(44,y-1,'#2a2a2e');d.px(51,y-1,'#2a2a2e')});
  one('market',3,44,(a,b,d,W,y)=>{for(const[x,h,k]of[[2,22,'#d8483c'],[22,28,'#e8b040'],[41,20,'#3c88b8']]){d.r(x+1,y-h,2,h,'#6a4222');d.r(x+14,y-h,2,h,'#6a4222');d.r(x,y-10,17,10,'#a46c3a');d.r(x,y-10,17,2,'#c8904e');for(let i=0;i<5;i++)d.e(x+3+i*3,y-12,1.8,1.8,['#e05040','#f0c040','#68a848'][(i+x)%3]);for(let i=0;i<17;i+=3)d.r(x+i,y-h-5,3,6+(i%2),(i/3)%2?'#f4ecd8':k)}});
  one('shrine',3,66,(a,b,d,W,y)=>{for(let i=0;i<3;i++)a.r(2+i*5,y-4-i*4,56-i*10,5,G(196-i*10));for(const x of[12,22,34,44])wall(a,x,y-38,5,26,'stone');a.r(9,y-43,43,6,G(205));roofs.cone(b,6,y-42,48,20);d.e(30,y-22,4,4,'#ffe890');d.r(29,y-18,3,6,'#c8a040')});
  one('well',1,36,(a,b,d,W,y)=>{wall(a,3,y-10,14,10,'stone');roofs.gable(b,0,y-22,20,10);d.r(4,y-22,2,12,'#6a4222');d.r(14,y-22,2,12,'#6a4222');d.r(5,y-10,10,3,'#3c88b8');d.r(9,y-19,1,6,'#3a2416');d.r(8,y-14,4,3,'#8a5a30')});
  one('factory',3,80,(a,b,d,W,y)=>{wall(a,3,y-34,54,34,'brick');for(let i=0;i<3;i++)for(let j=0;j<10;j++)b.r(4+i*18,y-44+j,3+(j*1.6|0),1,G(j<2?210:160));for(const[x,h]of[[38,72],[49,60]]){d.r(x,y-h,8,h-30,'#a85a46');d.r(x,y-h,2,h-30,'#c47460');d.r(x-1,y-h,10,3,'#5c524c');d.r(x,y-h+6,8,2,'#e8e4dc')}door(d,8,y,12,16);for(let x=26;x<54;x+=10)win(d,x,y-24,6,9,x===36)});
  one('plant',3,66,(a,b,d,W,y)=>{wall(a,4,y-22,52,22,'stone');for(const x of[8,32]){for(let j=0;j<32;j++){const n=18-Math.round(5*Math.sin(j/32*2.6));a.r(x+10-(n>>1),y-52+j,n,1,G(206));a.r(x+10-(n>>1),y-52+j,n*.3|0,1,G(232));a.r(x+10+(n>>1)-4,y-52+j,4,1,G(164))}b.r(x+3,y-55,14,4,G(190))}door(d,26,y,9,13);for(let x=10;x<52;x+=30)win(d,x,y-16,8,7,1);d.r(3,y-25,54,3,'#e0b030')});
  one('pad',3,104,(a,b,d,W,y)=>{d.r(6,y-6,48,6,'#8c8882');d.r(6,y-6,48,2,'#b4b0a8');d.r(8,y-94,3,88,'#c85a3c');d.r(16,y-94,3,88,'#c85a3c');for(let j=y-92;j<y-8;j+=10){d.r(8,j,11,2,'#c85a3c');d.r(10,j+5,7,1,'#a4442c')}wall(a,26,y-72,16,60,'plank');d.r(26,y-52,16,5,'#d8483c');d.e(34,y-62,3,3,'#5a88a8');roofs.cone(b,26,y-71,16,20);for(const x of[20,42])for(let j=0;j<16;j++)d.r(x+(x<30?6-(j*.4|0):0),y-28+j,2+(j*.4|0),1,'#c83c34');d.r(29,y-12,10,6,'#5c5c64')});
  one('dock',3,40,(a,b,d,W,y)=>{d.r(2,y-8,56,5,'#a46c3a');for(let x=2;x<58;x+=7)d.r(x,y-8,1,5,'#6a4222');for(const x of[4,28,52])d.r(x,y-5,4,5,'#5c3c22');wall(a,6,y-26,26,18,'plank');roofs.gable(b,2,y-25,34,13);door(d,15,y-8,8,11);d.r(46,y-24,3,16,'#6a4222');d.r(49,y-23,8,8,'#f4ecd8')});
})();
/* Homes, drawn with the same fineness as the trees and folk (32 pixels to a tile): real thatch, shingles, planks and stones,
   lit from the upper left. Each people keeps its own shape and mark, and the materials follow the age it has reached:
   0 the stone age, 1 the age of iron, 2 the frontier with its false fronts and porches. */
const HOMES={};
const YARD=[['hay','wood','fence','veg','flowers'],['wood','veg','fence','flowers','barrels','wash','hay'],['barrels','lamp','fence','bench','wash','veg','wood'],['lamp','bench','flowers','lamp','fence']];
const roleOf=b=>({hall:'bank',manor:'inn',school:'school',barrack:'watch'})[b.k]||(b.k==='house'?[null,'store',null,'bakery',null,'smith',null,'inn',null,'bank'][b.id%10]:null);
(()=>{
  const INK='#241a14',DARK='#2a1c14';
  const paint=(p,x0,y0,x1,y1,inside,mat)=>{for(let y=y0|0;y<y1;y++)for(let x=x0|0;x<x1;x++)if(!inside||inside(x,y)){const c=mat(x,y);if(c)p.px(x,y,c)}};
  /* materials: each is (x,y) -> colour, made from one base colour */
  const M={
    plank:c=>(x,y)=>{const j=y%5,r=h2((x+(y/5|0)*13)/17|0,y/5|0);return mul(c,j===4?.62:j===0?1.16:(x+(y/5|0)*13)%17===0?.72:.94+r*.14+(h2(x,y)>.9?-.08:0))},
    post:c=>(x,y)=>mul(c,x%4===3?.66:x%4===0?1.14:.96+h2(x,y/3|0)*.1),
    stone:c=>(x,y)=>{const row=y/6|0,o=row%2*5,k=(x+o)/10|0;return y%6===5||(x+o)%10===0?mul(c,.6):y%6===0?mul(c,1.18):mul(c,.88+h2(k,row)*.24+(h2(x,y)>.92?-.1:0))},
    thatch:c=>(x,y)=>{const s=h2(x,(y+(x*7)%5)/5|0),e=(y+(x*3)%4)%7;return mul(c,e===6?.66:s>.68?1.2:s<.28?.8:1)},
    shingle:c=>(x,y)=>{const row=y/5|0,o=(x+row%2*3)%6,j=y%5;return mul(c,j===4?.6:o===0?.74:j===0?1.2:.9+h2((x+row%2*3)/6|0,row)*.2)},
    hide:c=>(x,y)=>{const k=h2((x+(y>>3)*5)/11|0,(y+(x>>4)*3)/9|0);return (x+y*2)%23===0||(x*2-y+400)%31===0?mul(c,.62):mul(c,.84+k*.3+(h2(x,y)>.9?-.07:0))},
    mud:c=>(x,y)=>mul(c,h2(x/3|0,y/3|0)>.75?.86:h2(x,y)>.93?1.16:1)};
  /* shapes, x in the middle, b the ground */
  const box=(p,x,y,w,h,m)=>{paint(p,x,y,x+w,y+h,null,m);p.r(x+w-(w*.18|0),y,w*.18|0,h,DARK,255);paint(p,x+w-(w*.18|0),y,x+w,y+h,null,(i,j)=>mul(m(i,j),.76))};
  const gable=(p,cx,eave,w,h,m)=>{paint(p,cx-w/2,eave-h,cx+w/2+1,eave,(x,y)=>Math.abs(x+.5-cx)<=w/2*Math.min(1,(y-(eave-h)+3)/h),(x,y)=>x>cx?mul(m(x,y),.8):m(x,y));p.r(cx-w/2,eave-1,w,2,'#3a2618')};
  const dome=(p,cx,b,rx,ry,m)=>paint(p,cx-rx,b-ry,cx+rx+1,b,(x,y)=>((x+.5-cx)/rx)**2+((y+.5-b)/ry)**2<=1,(x,y)=>{const u=(x-cx)/rx,v=(y-b)/ry,s=1-u*.22-(v+.5)*.24;return mul(m(x,y),Math.round(s*10)/10)});
  const ball=(p,x,y,rx,ry,c,a=255)=>{p.e(x,y,rx,ry,c,a)};
  const leaves=(p,x,y,r,c)=>{ball(p,x,y,r,r*.8,c);for(let i=0;i<r*r*.9;i++){const a=h2(i,r|0)*TAU,d=h2(i+7,x|0)*r*.92,X=x+Math.cos(a)*d|0,Y=y+Math.sin(a)*d*.8|0;if(p.a(X,Y))p.r(X,Y,2,1,mul(c,i%2?1.28:.72))}};
  /* openings: by age a dark hole, a shuttered window, a glazed one */
  const door=(p,cx,b,w,h,age,c='#7a4c28')=>{const x=cx-w/2|0;if(age===0){p.e(cx,b-h+w/2,w/2,w/2,DARK,255,0);p.r(x,b-h+w/2,w,h-w/2,DARK);return}p.r(x-2,b-h-2,w+4,h+2,'#4a3020');paint(p,x,b-h,x+w,b,null,M.post(C(c)));p.r(x,b-h,w,1,DARK);p.r(x+w-4,b-h/2,2,2,'#f0c050');p.r(x+1,b-h+3,3,2,'#3a3a40');p.r(x+1,b-5,3,2,'#3a3a40')};
  const win=(p,x,y,age,lit)=>{if(age===0){p.e(x+3,y+4,3,4,DARK,255,0);return}p.r(x-1,y-1,10,11,'#4a3020');p.r(x,y,8,9,lit?'#ffd874':'#6a90b0',lit?EM:255);p.r(x,y,8,2,lit?'#fff0b0':'#b8d4e8',lit?EM:255);p.r(x+3,y,2,9,'#4a3020');p.r(x,y+4,8,1,'#4a3020');p.r(x-2,y+10,12,2,'#c89a60');if(age===1){p.r(x-4,y,3,9,'#8a5a30');p.r(x+9,y,3,9,'#6a4222')}};
  const barrel=(p,x,b)=>{p.r(x,b-12,9,12,'#8a5a30');p.r(x+1,b-12,2,12,'#b07a44');p.r(x,b-10,9,1,'#3a3a40');p.r(x,b-4,9,1,'#3a3a40')};
  const chimney=(p,x,y,h,age)=>{if(age<1)return;paint(p,x,y,x+8,y+h,null,M.stone(C('#9a8c80')));p.r(x-1,y-2,10,3,'#5c524c')};
  /* the marks of a people, set on the top of whatever stands there */
  const MARK={
    catf:(p,cx,y,w,c)=>{for(const d of[-1,1]){const x=cx+d*w*.27;p.tri(x-9,y+5,x,y-13,x+9,y+5,c);p.tri(x-4,y+3,x,y-6,x+4,y+3,'#e8909c')}},
    fox:(p,cx,y,w)=>{for(const d of[-1,1]){const x=cx+d*w*.27;p.tri(x-8,y+5,x+d*2,y-15,x+8,y+5,'#d8762c');p.tri(x-2,y-6,x+d*2,y-15,x+4,y-6,'#fff0dc')}},
    saur:(p,cx,y)=>{for(let i=-2;i<3;i++)p.tri(cx+i*8-4,y+5,cx+i*8,y-7+Math.abs(i)*2,cx+i*8+4,y+5,'#d86a34')},
    orc:(p,cx,y)=>{p.l(cx-12,y+6,cx-18,y-9,'#ece4cc',255,3);p.l(cx+10,y+6,cx+16,y-9,'#d8ccb0',255,3);ball(p,cx,y+2,5,4,'#ece4cc');p.r(cx-3,y+1,2,2,DARK).r(cx+2,y+1,2,2,DARK)},
    ogre:(p,cx,y,w)=>{for(const[d,r]of[[-.28,6],[.05,8],[.3,5]])ball(p,cx+w*d,y+3,r,r*.75,'#948c80')},
    bonef:(p,cx,y)=>{ball(p,cx,y,7,6,'#ece4cc');p.r(cx-4,y-1,3,3,DARK).r(cx+2,y-1,3,3,DARK);p.l(cx-18,y+9,cx-7,y+2,'#ece4cc',255,3);p.l(cx+16,y+9,cx+5,y+2,'#d8ccb0',255,3)},
    shade:(p,cx,y)=>{ball(p,cx,y-7,6,6,'#f0ecd8');ball(p,cx+3,y-9,5,5,'#3a3058')},
    starf:(p,cx,y)=>{const Y=y-8;p.tri(cx,Y-9,cx-3,Y+2,cx+3,Y+2,'#ffe890',EM);p.tri(cx,Y+9,cx-3,Y-2,cx+3,Y-2,'#ffd860',EM);p.tri(cx-9,Y,cx+2,Y-3,cx+2,Y+3,'#ffe890',EM);p.tri(cx+9,Y,cx-2,Y-3,cx-2,Y+3,'#ffd860',EM)},
    clock:(p,cx,y)=>{for(let a=0;a<8;a++)p.r(cx+Math.cos(a*.785)*9-2,y-3+Math.sin(a*.785)*9-2,4,4,'#a8863c');ball(p,cx,y-3,8,8,'#d8b058');ball(p,cx,y-3,3,3,'#5a4428')},
    pearl:(p,cx,y)=>{ball(p,cx,y-5,6,6,'#f4ecf8');p.r(cx-3,y-9,2,2,'#ffffff')},
    elf:(p,cx,y,w)=>{leaves(p,cx-w*.28,y+6,9,'#5aa048');leaves(p,cx+w*.3,y+9,8,'#4a8c40')},
    moonf:(p,cx,y)=>{p.r(cx-1,y-14,2,16,'#8a8c94');ball(p,cx,y-14,6,4,'#e8f0ff');p.r(cx-1,y-20,2,4,'#5c5c64');p.r(cx-1,y-22,3,3,'#ff6a50',EM)},
    coral:(p,cx,y)=>{for(const[d,h,c]of[[-10,14,'#ff6a50'],[0,20,'#f890a8'],[11,12,'#f8b040']]){p.l(cx+d,y+5,cx+d,y-h,c,255,3);p.l(cx+d,y-h*.4,cx+d-6,y-h*.8,c,255,2);p.l(cx+d,y-h*.6,cx+d+6,y-h,c,255,2)}},
    turtf:(p,cx,y)=>{ball(p,cx,y+2,12,7,'#5a7a3a');for(const d of[-6,0,6])ball(p,cx+d,y+1-(d?0:3),3,2.5,'#8aa84c')},
    frogf:(p,cx,y,w)=>{for(const d of[-1,1]){const x=cx+d*w*.22;ball(p,x,y-2,7,7,'#6ab84a');ball(p,x,y-3,4,4,'#f8f4d8');p.r(x-1,y-4,3,3,DARK)}},
    human:(p,cx,y)=>{p.r(cx,y-12,2,14,'#6a4222');p.tri(cx+2,y-12,cx+14,y-8,cx+2,y-4,'#c8382e')},
    dwarf:(p,cx,y)=>{p.r(cx-1,y-10,3,12,'#6a4222');p.r(cx-7,y-12,15,5,'#8a8c94');p.r(cx-7,y-12,15,2,'#c4c8d0')},
    goblin:(p,cx,y)=>{p.r(cx+6,y-14,5,16,'#5c5c64');p.r(cx+6,y-14,13,5,'#6c6c74');ball(p,cx+22,y-18,4,3,'#c8c8d0',200)}};
  /* walls and roof of each people: [roof shape, roof material, roof colour, wall material, wall colour] */
  const LOOK={human:['gable','shingle','#b8503a','plank','#c8a874'],elf:['dome','shingle','#5a9a78','plank','#d8dcb0'],dwarf:['flat','stone','#8a847c','stone','#a09890'],orc:['gable','hide','#8a6448','post','#7a5034'],saur:['dome','thatch','#b89850','stone','#a89a68'],fox:['gable','shingle','#c86a2c','plank','#e8c490'],
    catf:['gable','shingle','#a8604c','plank','#e8bc80'],starf:['dome','shingle','#4a58a8','stone','#c8ccf0'],clock:['flat','plank','#7a5a2a','plank','#c8a060'],bonef:['gable','hide','#6a584c','post','#8a7a68'],shade:['gable','shingle','#3a3060','plank','#6a6090'],ogre:['flat','stone','#948c80','post','#7a5a40'],goblin:['gable','hide','#5a8a78','plank','#a47c50'],turtf:['dome','shingle','#6a8a44','mud','#b8a868'],pearl:['dome','stone','#d8d0ec','stone','#ece4f4'],moonf:['dome','stone','#8a98c0','stone','#d8dce8'],coral:['dome','shingle','#e8705a','mud','#f0d0b0']};
  const house=(p,W,b,race,age,sz)=>{const[rs,rm,rc0,wm,wc0]=LOOK[race]||LOOK.human,cx=W>>1,ww=(W*(sz===3?.8:.74))|0,x=cx-(ww>>1),wh=sz===3?40:26,eave=b-wh,rise=sz===3?30:20,
      wc=C(wc0),rc=C(rc0),wall=age===0?(wm==='stone'?M.stone(mul(wc,.86)):M.hide(mixc(wc,[150,112,76],.45))):M[wm](wc),roof=age===0?M.thatch(mixc(rc,[190,158,92],.6)):M[rm](rc);
    box(p,x,eave,ww,wh,wall);
    if(age===1){paint(p,x,b-7,x+ww,b,null,M.stone(C('#8c847a')));for(const i of[0,ww-3,(ww/3|0),(ww*2/3|0)])p.r(x+i,eave,3,wh-7,'#5a3c24');p.r(x,eave,ww,3,'#5a3c24');if(sz===3)p.r(x,eave+18,ww,3,'#5a3c24')}
    if(age===0){for(let i=0;i<=ww;i+=(ww/4|0))p.r(x+i-1,eave-3,3,wh+3,'#6a4a2c');for(let i=0;i<5;i++)ball(p,x+4+i*(ww-8)/4,b-2,5,3,'#8a847a')}
    let top;
    if(age===2){/* the false front of the frontier: a tall boarded face with its sign, the roof low behind */
      const fw=ww+2,fh=sz===3?26:18,fx=cx-(fw>>1);paint(p,fx,eave-fh,fx+fw,eave,null,M.plank(mixc(wc,rc,.25)));p.r(fx+(fw*.28|0),eave-fh-6,fw*.44|0,6,mul(rc,.9));p.r(fx-2,eave-fh,fw+4,3,mul(rc,1.1));p.r(fx+(fw*.28|0)-2,eave-fh-7,(fw*.44|0)+4,3,mul(rc,1.15));
      p.r(cx-14,eave-fh+6,28,9,'#e8d4a0');p.r(cx-14,eave-fh+6,28,1,'#fff0c8');/* an emblem, not scribbles: a horseshoe nailed over a star */p.e(cx,eave-fh+10,5,4,'#5a3420');p.e(cx,eave-fh+10,2.4,2.4,'#e8d4a0');p.r(cx-2,eave-fh+11,4,4,'#e8d4a0');for(const d of[-10,9])p.r(cx+d-1,eave-fh+9,3,3,'#a8402c');top=eave-fh-6}
    else if(rs==='dome'){dome(p,cx,eave+2,ww/2+6,rise+2,roof);top=eave-rise+2}
    else if(rs==='flat'){paint(p,x-4,eave-9,x+ww+4,eave+1,null,roof);p.r(x-5,eave-11,ww+10,3,mul(rc,1.25));top=eave-10}
    else{gable(p,cx,eave+1,ww+12,rise,roof);top=eave-rise+1}
    chimney(p,x+ww-(sz===3?16:12),top+(age===2?-2:4),sz===3?20:12,age);
    /* openings */
    const dw=sz===3?16:12,dh=sz===3?24:18;door(p,cx,b,dw,dh,age);
    if(age===2){/* swing doors, a porch roof on posts and a barrel */p.r(cx-dw/2,b-dh,dw,dh,DARK);paint(p,cx-dw/2,b-dh+5,cx-1,b-4,null,M.plank(C('#a46c3a')));paint(p,cx+1,b-dh+5,cx+dw/2,b-4,null,M.plank(C('#a46c3a')))}
    const wy=b-(sz===3?19:18);win(p,x+5,wy,age,(x+sz)%2===0);win(p,x+ww-15,wy,age,1);
    if(sz===3){win(p,x+6,eave+6,age,0);win(p,cx-4,eave+6,age,1);win(p,x+ww-16,eave+6,age,0)}
    if(age===2){const py=b-(sz===3?28:24);paint(p,x-5,py,x+ww+5,py+5,null,M.shingle(rc));p.r(x-5,py+5,ww+10,1,DARK);for(const i of[x-3,cx-dw/2-6,cx+dw/2+3,x+ww])p.r(i,py+5,3,b-py-5,'#8a5a30').r(i,py+5,1,b-py-5,'#b88450');barrel(p,x-2,b)}
    if(sz===3&&age>0&&age<3&&rs!=='flat'&&age!==2){const dy=eave-14;box(p,cx-8,dy,16,12,wall);gable(p,cx,dy+1,22,11,roof);win(p,cx-4,dy+2,age,1)}
    if(age>0){for(const[fx,fy]of[[x+5,wy+12],[x+ww-15,wy+12]]){p.r(fx-1,fy,10,3,'#7a4c28');for(let i=0;i<9;i+=2)p.r(fx+i,fy-2,2,2,['#e8584a','#f8d050','#f090c0','#f8f4f0'][(i+race.length+fx)%4])}
      for(const d of[-1,1]){const lx=cx+d*(dw/2+4)-1;p.r(lx,b-dh+2,3,2,'#3a3a40');p.r(lx,b-dh+4,3,4,'#ffd874',EM)}
      for(let i=0;i<22;i++){const ix=x+1+(h2(i,race.length)*6|0),iy=b-3-(h2(race.length,i)*wh*.7|0);p.r(ix,iy,2,2,i%3?'#4a8a3a':'#6cb452')}}
    (MARK[race]||MARK.human)(p,cx,top+2,ww,wc);
    return top};
  /* peoples whose home is no house of boards at all; the age adds the door frame, the chimney and the porch */
  const extras=(p,cx,b,age,sz,dw,dh,ring)=>{door(p,cx,b,dw,dh,age,ring);if(age>=1){const o=sz===3?26:18;win(p,cx-o-4,b-dh+2,age,0);win(p,cx+o-4,b-dh+2,age,1)}
    if(age===2){const w=dw+16,y=b-dh-9;paint(p,cx-w/2,y,cx+w/2,y+5,null,M.plank(C('#a46c3a')));p.r(cx-w/2,y+5,w,1,DARK);p.r(cx-w/2+1,y+5,3,b-y-5,'#8a5a30');p.r(cx+w/2-4,y+5,3,b-y-5,'#6a4222');barrel(p,cx+w/2+1,b)}};
  const OWN={
    frost:(p,W,b,age,sz)=>{const cx=W>>1,rx=W*.42,ry=sz===3?58:40,ice=(x,y)=>{const row=(b-y)/8|0,o=row%2*6;return(b-y)%8===0||(x+o)%13===0?C('#9cc0dc'):mul(C('#e6f2fc'),.94+h2((x+o)/13|0,row)*.1)};dome(p,cx,b,rx,ry,ice);dome(p,cx,b,sz===3?19:14,sz===3?30:23,ice);extras(p,cx,b,age,sz,sz===3?15:11,sz===3?22:16,'#5a7a98');chimney(p,cx+rx*.4|0,b-ry+2,12,age);if(age===2)ball(p,6,b-12,5,8,'#242830'),ball(p,6,b-10,3,5,'#f4f8fb'),p.r(4,b-17,5,2,'#f8a030')},
    spore:(p,W,b,age,sz)=>{const cx=W>>1,sw=W*.46|0,sh=sz===3?40:28,cap=sz===3?'#c03a30':'#c8463a';box(p,cx-sw/2,b-sh,sw,sh,(x,y)=>mul(C('#eee0c6'),x%7===0?.86:h2(x,y>>2)>.85?.92:1));dome(p,cx,b-sh+6,W*.48,sz===3?46:32,(x,y)=>C(cap));p.r(cx-W*.44,b-sh+5,W*.88,3,'#e8d4b0');for(let i=-W*.4;i<W*.4;i+=4)p.r(cx+i,b-sh+8,1,3,'#b8a080');for(const[u,v,r]of[[-.26,14,5],[.04,26,6],[.28,12,4],[-.06,8,2.5],[.16,20,2.5]])ball(p,cx+W*u,b-sh+6-v*(sz===3?1.4:1),r,r*.8,'#fff4e4');extras(p,cx,b,age,sz,sz===3?15:11,sz===3?22:17,'#a4643a');chimney(p,cx+W*.2|0,b-sh-(sz===3?40:28),12,age)},
    tree:(p,W,b,age,sz)=>{const cx=W>>1,tw=W*.4|0,th=sz===3?48:34,bark=(x,y)=>mul(C('#8a6844'),(x+(y>>3))%5===0?.68:h2(x,y>>1)>.8?1.18:1);box(p,cx-tw/2,b-th,tw,th,bark);for(const d of[-1,1])p.l(cx+d*tw*.4,b-10,cx+d*tw*.8,b-1,'#7a5a3a',255,5);const R_=sz===3?24:17;for(const[u,v,r]of[[-.26,2,1],[.27,0,1],[0,12,1.1],[-.06,-3,.9]])leaves(p,cx+W*u,b-th-v,R_*r,'#4a9a3a');for(const[u,v]of[[-.3,8],[.14,20],[.34,4]]){ball(p,cx+W*u,b-th-v,3,3,'#e05040')}extras(p,cx,b,age,sz,sz===3?15:11,sz===3?22:17,'#6a4a2a')},
    bird:(p,W,b,age,sz)=>{const cx=W>>1,py=b-(sz===3?26:16);for(const d of[-.3,.3])paint(p,cx+W*d-2,py,cx+W*d+3,b,null,M.post(C('#7a5632')));dome(p,cx,py+4,W*.44,sz===3?16:12,M.thatch(C('#b89050')));for(let i=0;i<W*.8;i+=3)p.l(cx-W*.42+i,py+2,cx-W*.42+i+(i%7)-3,py-7,i%2?'#d8b470':'#8a6434');const nb=py-5;house(p,W,nb,'elf',age||1,2);p.l(cx-W*.46,py+1,cx+W*.46,py+1,'#6a4a28',255,3);if(age>0){p.l(cx-4,py+4,cx-9,b,'#8a5a30',255,2);p.l(cx+5,py+4,cx,b,'#8a5a30',255,2);for(let y=py+7;y<b;y+=5)p.r(cx-8,y,12,1,'#c89a60')}for(const d of[-.4,.4])ball(p,cx+W*d,py-3,5,6,'#f4f0e4')},
    mer:(p,W,b,age,sz)=>{const cx=W>>1,ry=sz===3?62:44;dome(p,cx,b,W*.45,ry,(x,y)=>{const a=Math.atan2(b-y,x-cx)/Math.PI*9;return mul(C('#f0a8b8'),a%1<.16?.74:a%1<.34?1.16:1)});paint(p,cx-W*.46,b-5,cx+W*.46,b,null,M.stone(C('#6a9aa8')));extras(p,cx,b,age,sz,sz===3?17:13,sz===3?24:19,'#2a6a7a');ball(p,cx,b-ry+8,4,4,'#f8f4ff');for(const d of[-1,1])p.l(cx+d*W*.42,b,cx+d*W*.47,b-20,'#3aa070',255,3)},
    frogf:(p,W,b,age,sz)=>{const cx=W>>1,ry=sz===3?46:32;p.e(cx,b-4,W*.48,7,'#3c8840');dome(p,cx,b-3,W*.38,ry,M.mud(C('#68b048')));MARK.frogf(p,cx,b-ry,W);extras(p,cx,b-3,age,sz,sz===3?16:12,sz===3?22:16,'#4a7a3a');ball(p,cx+W*.42,b-9,4,4,'#f0a0c0')},
    emberk:(p,W,b,age,sz)=>{const cx=W>>1,h=sz===3?58:40;paint(p,0,b-h,W,b,(x,y)=>Math.abs(x+.5-cx)<=W*.16+(y-(b-h))*W*.3/h,M.stone(C('#5c3a34')));p.r(cx-W*.16,b-h-2,W*.32,4,'#ff9030',EM);for(const[d,l]of[[-.1,.5],[.12,.34]])p.l(cx+W*d,b-h+2,cx+W*d*2.4,b-h*(1-l),'#ff7a20',EM,3);for(const[x,y,r]of[[0,h+9,5],[7,h+17,3],[-5,h+20,2]])p.e(cx+x,b-y,r,r,'#ffc850',EM,0);extras(p,cx,b,age,sz,sz===3?15:11,sz===3?22:17,'#8a3a1a');if(age===0)p.r(cx-3,b-7,6,7,'#ffb040',EM)},
    crystf:(p,W,b,age,sz)=>{const cx=W>>1,k=sz===3?1.4:1;for(const[u,h,w,c]of[[-.27,34,.24,'#b090e0'],[.28,40,.24,'#8ac8e0'],[0,54,.34,'#c8e8ff']]){const x=cx+W*u,hw=W*w/2,H=h*k;p.r(x-hw,b-H+10,hw,H-10,c);p.r(x,b-H+10,hw,H-10,mul(c,.76));p.tri(x-hw,b-H+10,x,b-H-4,x,b-H+10,'#e8f8ff');p.tri(x,b-H-4,x+hw,b-H+10,x,b-H+10,c);p.l(x-hw+2,b-H+13,x-hw+2,b-6,'#ffffff',EM)}extras(p,cx,b,age,sz,sz===3?15:11,sz===3?22:17,'#5a4a8a')},
    hill:(p,W,b,age,sz)=>{const cx=W>>1,ry=sz===3?50:34;dome(p,cx,b,W*.48,ry,(x,y)=>mul(C('#78a848'),h2(x,y)>.8?1.2:h2(x,y)<.2?.82:1));for(let i=0;i<14;i++)p.r(cx-W*.34+(i*23)%(W*.68),b-ry+6+(i*7)%(ry*.4),2,2,['#f8e060','#f090b0','#ffffff'][i%3]);const r=sz===3?17:13;p.e(cx,b-r,r+3,r+3,'#c89a60',255,0);p.e(cx,b-r,r,r,age?'#3c7a48':DARK,255,.2);p.r(cx-r-3,b,r*2+6,4,[0,0,0],0);if(age)p.r(cx+3,b-r,3,3,'#f0c040');if(age>=1)for(const d of[-1,1])win(p,cx+d*(r+12)-4,b-19,age,d>0);chimney(p,cx+W*.22|0,b-ry+2,12,age);if(age===2)paint(p,cx-r-8,b-r*2-6,cx+r+8,b-r*2-1,null,M.plank(C('#a46c3a'))),p.r(cx-r-7,b-r*2-1,3,r*2+1,'#8a5a30'),p.r(cx+r+4,b-r*2-1,3,r*2+1,'#6a4222')}};
  /* after steam: blocks of flats in the people's own colours, with their mark still on top */
  const CITY={frost:['#d4e6f4','#8ab0d0'],moonf:['#d8dce8','#6a78a0'],coral:['#f0d0b0','#e06a5a'],spore:['#eee0c6','#c8463a'],tree:['#a4845c','#4a9a3a'],bird:['#d8dcb0','#3a6ab8'],mer:['#f0c0cc','#2a8a9a'],frogf:['#b8d890','#4a9a3a'],emberk:['#8a5a4c','#e0602a'],crystf:['#c8d8f8','#8a6ac0'],hill:['#d0c090','#5a8a3a']};
  const block=(p,W,b,race,sz)=>{const l=LOOK[race],[wc0,rc0]=CITY[race]||[l[4],l[2]],wc=mixc(C(wc0),[216,208,196],.2),rc=C(rc0),cx=W>>1,ww=(W*.8)|0,x=cx-(ww>>1),fh=22,n=sz===3?5:3,h=n*fh+6,top=b-h;
    box(p,x,top,ww,h,(i,j)=>{const row=j/4|0,o=row%2*4;return j%4===3||(i+o)%9===0?mul(wc,.84):mul(wc,.96+h2((i+o)/9|0,row)*.1)});
    p.r(x-3,top-5,ww+6,7,mul(rc,.95));p.r(x-3,top-5,ww+6,2,mul(rc,1.25));for(let f=1;f<n;f++)p.r(x,b-f*fh-3,ww,2,mul(rc,.9));
    const cols=sz===3?5:3,gap=(ww-8)/cols;for(let f=0;f<n;f++)for(let i=0;i<cols;i++){const wx=x+4+i*gap+(gap-8)/2|0,wy=b-(f+1)*fh+4;if(!f&&Math.abs(wx+4-cx)<12)continue;win(p,wx,wy,2,(i*7+f*5)%4===0);if(f&&(i+f)%3===1){p.r(wx-3,wy+11,14,2,'#4a4a54');for(let k=-3;k<11;k+=3)p.r(wx+k,wy+13,1,3,'#4a4a54')}}
    door(p,cx,b,sz===3?16:12,18,2);p.r(cx-13,b-24,26,5,rc);for(let i=-13;i<13;i+=6)p.r(cx+i,b-24,3,5,'#f4ecd8');
    p.r(x+ww-16,top-15,11,11,'#9a9ea8');p.r(x+ww-16,top-15,11,2,'#c4c8d0');p.r(x+6,top-18,2,14,'#5c5c64');p.r(x+2,top-16,10,1,'#5c5c64');
    (MARK[race]||(race==='spore'?(q,cX,y)=>{dome(q,cX,y+4,15,13,()=>C('#c8463a'));ball(q,cX-6,y-4,3,2,'#fff4e4');ball(q,cX+5,y-2,2,2,'#fff4e4')}:race==='tree'||race==='bird'||race==='hill'?(q,cX,y)=>leaves(q,cX,y-4,11,'#4a9a3a'):race==='frost'?(q,cX,y)=>dome(q,cX,y,16,12,(i,j)=>j%5===0||i%7===0?C('#9cc0dc'):C('#eef8ff')):race==='crystf'?(q,cX,y)=>{q.tri(cX-8,y,cX,y-18,cX,y,'#e8f8ff');q.tri(cX,y-18,cX+8,y,cX,y,'#90c0e8')}:race==='mer'?(q,cX,y)=>ball(q,cX,y-5,7,7,'#f4ecf8'):(q,cX,y)=>ball(q,cX,y-3,6,6,'#ff9030',EM)))(p,cx,top-6,ww,wc)};
  /* a people whose home is no house of boards never moves into a block: its own shape grows tall, with floors of windows */
  const GROWN={
    spore:(p,cx,b,W,H,k)=>{const sw=W*.5|0,sh=H*.62|0;box(p,cx-sw/2,b-sh,sw,sh,(x,y)=>mul(C('#eee0c6'),x%7===0?.86:h2(x,y>>2)>.85?.92:1));const capY=b-sh+10,ry=H*.38;dome(p,cx,capY,W*.49,ry,()=>C('#c8463a'));p.r(cx-W*.46,capY-2,W*.92,4,'#e8d4b0');for(let i=-W*.42;i<W*.42;i+=4)p.r(cx+i,capY+2,1,4,'#b8a080');for(const[u,v,r]of[[-.3,.3,6],[.02,.72,8],[.3,.38,5],[-.14,.56,4],[.18,.16,3]])ball(p,cx+W*u,capY-ry*v,r*k,r*k*.8,'#fff4e4');for(const d of[-1,1]){const mx=cx+d*W*.38;p.r(mx-2,b-12,5,12,'#eee0c6');dome(p,mx,b-9,8,9,()=>C('#c8463a'));p.r(mx-3,b-15,2,2,'#fff4e4')}return[b-sh+14,sw]},
    tree:(p,cx,b,W,H,k)=>{const tw=W*.46|0,th=H*.66|0;box(p,cx-tw/2,b-th,tw,th,(x,y)=>mul(C('#8a6844'),(x+(y>>3))%5===0?.68:h2(x,y>>1)>.8?1.18:1));for(const d of[-1,1])p.l(cx+d*tw*.4,b-14,cx+d*tw*.8,b-1,'#7a5a3a',255,6);for(const[u,v,r]of[[-.25,0,.26],[.26,-2,.25],[0,.1,.3],[-.05,-.04,.24]])leaves(p,cx+W*u,b-th-H*v,W*r,'#4a9a3a');for(const[u,v]of[[-.32,.06],[.16,.18],[.34,0]])ball(p,cx+W*u,b-th-H*v,3,3,'#e05040');return[b-th+14,tw]},
    frost:(p,cx,b,W,H)=>{dome(p,cx,b,W*.44,H*.9,(x,y)=>{const row=(b-y)/9|0,o=row%2*7;return(b-y)%9===0||(x+o)%15===0?C('#9cc0dc'):mul(C('#e6f2fc'),.94+h2((x+o)/15|0,row)*.1)});return[b-H*.68,W*.6]},
    mer:(p,cx,b,W,H)=>{dome(p,cx,b,W*.46,H*.92,(x,y)=>{const a=Math.atan2(b-y,x-cx)/Math.PI*11;return mul(C('#f0a8b8'),a%1<.16?.74:a%1<.34?1.16:1)});paint(p,cx-W*.47,b-6,cx+W*.47,b,null,M.stone(C('#6a9aa8')));ball(p,cx,b-H*.92+6,5,5,'#f8f4ff');return[b-H*.68,W*.62]},
    frogf:(p,cx,b,W,H,k)=>{dome(p,cx,b,W*.42,H*.8,M.mud(C('#68b048')));MARK.frogf(p,cx,b-H*.8,W);return[b-H*.6,W*.56]},
    hill:(p,cx,b,W,H)=>{dome(p,cx,b,W*.48,H*.88,(x,y)=>mul(C('#78a848'),h2(x,y)>.8?1.2:h2(x,y)<.2?.82:1));for(let i=0;i<20;i++)p.r(cx-W*.3+(i*23)%(W*.6),b-H*.8+(i*11)%(H*.14),2,2,['#f8e060','#f090b0','#ffffff'][i%3]);return[b-H*.66,W*.66]},
    emberk:(p,cx,b,W,H)=>{const h=H*.8;paint(p,0,b-h,W,b,(x,y)=>Math.abs(x+.5-cx)<=W*.18+(y-(b-h))*W*.28/h,M.stone(C('#5c3a34')));p.r(cx-W*.18,b-h-2,W*.36,4,'#ff9030',EM);for(const[d,l]of[[-.14,.24],[.15,.16]])p.l(cx+W*d,b-h+2,cx+W*d*2,b-h*(1-l),'#ff7a20',EM,3);for(const[x,y,r]of[[0,10,5],[7,19,3],[-5,23,2]])p.e(cx+x,b-h-y,r,r,'#ffc850',EM,0);return[b-h*.66,W*.56]},
    crystf:(p,cx,b,W,H)=>{for(const[u,h,w,c]of[[-.28,.62,.28,'#b090e0'],[.29,.72,.28,'#8ac8e0'],[0,.92,.46,'#c8e8ff']]){const x=cx+W*u,hw=W*w/2,Hh=H*h;p.r(x-hw,b-Hh+14,hw,Hh-14,c);p.r(x,b-Hh+14,hw,Hh-14,mul(c,.76));p.tri(x-hw,b-Hh+14,x,b-Hh-4,x,b-Hh+14,'#e8f8ff');p.tri(x,b-Hh-4,x+hw,b-Hh+14,x,b-Hh+14,c);p.l(x-hw+2,b-Hh+18,x-hw+2,b-8,'#ffffff',EM)}return[b-H*.72,W*.5]},
    bird:(p,cx,b,W,H,k)=>{for(const d of[-.22,.22])paint(p,cx+W*d-3,b-H*.86,cx+W*d+3,b,null,M.post(C('#7a5632')));const floors=3;for(let f=0;f<floors;f++){const y=b-H*.22-f*H*.23,rx=W*(.44-f*.05);box(p,cx-rx*.62,y-H*.15,rx*1.24,H*.15,M.plank(C('#d8dcb0')));dome(p,cx,y+H*.06,rx,H*.07,M.thatch(C('#b89050')));win(p,cx-rx*.4|0,y-H*.12|0,2,f%2);win(p,cx+rx*.4-8|0,y-H*.12|0,2,1)}dome(p,cx,b-H*.82,W*.26,H*.12,M.shingle(C('#3a6ab8')));return null}};
  const grown=(p,W,b,race,sz)=>{const cx=W>>1,H=p.h-18,k=sz===3?1:.7,r=GROWN[race](p,cx,b,W,H,k);
    if(r){const[y0,span]=r,cols=sz===3?3:2,gap=span/cols;for(let y=y0|0,f=0;y<b-34;y+=sz===3?22:19,f++)for(let i=0;i<cols;i++)win(p,cx-span/2+i*gap+(gap-8)/2|0,y,2,(f+i)%2)}
    door(p,cx,b,sz===3?18:13,sz===3?26:20,2);barrel(p,cx+(sz===3?14:10),b)};
  /* signs: what a house is, shown as a picture hung over its door */
  const ICON={bank:(p,x,y)=>{ball(p,x,y,6,6,'#f0c040');p.r(x-1,y-4,2,8,'#8a6410');p.r(x-3,y-3,6,2,'#8a6410').r(x-3,y+1,6,2,'#8a6410')},
    inn:(p,x,y)=>{p.r(x-5,y-4,8,10,'#c8862a');p.r(x-5,y-6,8,3,'#fff8e8');p.r(x+3,y-2,3,2,'#8a5a20').r(x+5,y-2,2,6,'#8a5a20').r(x+3,y+3,3,2,'#8a5a20')},
    store:(p,x,y)=>{ball(p,x,y+2,6,5,'#b89458');p.r(x-2,y-5,5,4,'#a07c44');p.r(x-3,y-3,7,2,'#6a4a28')},
    bakery:(p,x,y)=>{ball(p,x,y,7,4,'#d89448');for(const i of[-3,0,3])p.l(x+i-1,y-2,x+i+1,y+1,'#f8d090')},
    smith:(p,x,y)=>{p.r(x-6,y-4,11,4,'#8a8c94').r(x+5,y-3,2,2,'#8a8c94').r(x-3,y,6,2,'#5c5e66').r(x-5,y+2,10,3,'#6c6e76')},
    school:(p,x,y)=>{p.r(x-7,y-4,14,9,'#f4ecd8');p.r(x-1,y-4,2,9,'#c8382e');for(const i of[-5,2])p.r(x+i,y-2,3,1,'#5a4a40').r(x+i,y+1,3,1,'#5a4a40')},
    watch:(p,x,y)=>{p.tri(x,y-7,x-4,y+4,x+4,y+4,'#f0c040');p.tri(x-7,y-2,x+7,y-2,x,y+4,'#f0c040');ball(p,x,y,2,2,'#8a6410')}};
  for(const k in ICON){const p=new P(22,22);p.r(3,1,16,2,'#3a3a40');ball(p,11,12,10,9,'#6a4426');ball(p,11,12,8,7,'#e8d4a0');ICON[k](p,11,12);p.o();put('sg_'+k,p)}
  /* the town's own houses, for the peoples who build with boards: [walls, roof] */
  const TOWN={bank:['#d8d0bc','#5a6a78'],inn:['#b86a4a','#6a3a2a'],store:['#8aa8a0','#a8503a'],bakery:['#e8c890','#c8683a'],smith:['#8c847c','#4a4448'],school:['#c8584a','#4a4a6a'],watch:['#a89878','#3a5a3a']};
  const town=(p,W,b,role,age)=>{const[wc0,rc0]=TOWN[role],wc=C(wc0),rc=C(rc0),cx=W>>1,ww=78,x=cx-39,stone=role==='bank'||role==='smith'||age===1&&role==='watch',wall=age===3?(i,j)=>mul(wc,j%4===3||(i+(j/4|0)%2*4)%9===0?.84:.96+h2(i/9|0,j/4|0)*.1):stone?M.stone(wc):M.plank(wc),two=age>1||role==='inn',wh=two?54:38,eave=b-wh;
    box(p,x,eave,ww,wh,wall);if(age===1){paint(p,x,b-8,x+ww,b,null,M.stone(C('#8c847a')));for(const i of[0,24,51,ww-3])p.r(x+i,eave,3,wh-8,'#5a3c24');p.r(x,eave,ww,3,'#5a3c24')}
    let top;if(age===2){paint(p,x-2,eave-18,x+ww+2,eave,null,M.plank(mixc(wc,rc,.2)));p.r(cx-22,eave-27,44,9,mul(rc,.95));p.r(x-4,eave-19,ww+8,3,mul(rc,1.2));p.r(cx-24,eave-29,48,3,mul(rc,1.2));top=eave-28}
    else if(age===3){p.r(x-3,eave-6,ww+6,8,mul(rc,1.1));p.r(x-3,eave-6,ww+6,2,mul(rc,1.35));top=eave-6}
    else{gable(p,cx,eave+1,ww+12,28,M.shingle(rc));top=eave-27}
    if(role==='bank'){p.tri(x-2,eave+2,cx,eave-20,x+ww+2,eave+2,'#e8e2d0');p.tri(x+8,eave-1,cx,eave-15,x+ww-8,eave-1,'#c8c0a8');for(const i of[4,18,52,66]){p.r(x+i,eave+4,8,wh-8,'#f0ecdc');p.r(x+i+5,eave+4,3,wh-8,'#c4bca4');p.r(x+i-1,eave+2,10,3,'#f8f4e8');p.r(x+i-1,b-5,10,5,'#c4bca4')}top=eave-20}
    if(role==='school'){const ty=top-16;p.r(cx-9,ty,18,18,wc);p.r(cx+3,ty,6,18,mul(wc,.78));p.tri(cx-13,ty+1,cx,ty-15,cx+13,ty+1,rc);ball(p,cx,ty+8,4,5,'#f0c040');p.r(cx-1,ty-21,2,7,'#5c5c64')}
    if(role==='watch'){p.r(x+ww-20,top-14,18,18,wc);p.r(x+ww-22,top-18,22,5,mul(rc,1.1));win(p,x+ww-15,top-11,age||1,1);p.r(x+ww-12,top-34,2,17,'#6a4222');p.tri(x+ww-10,top-34,x+ww+2,top-29,x+ww-10,top-25,'#c8382e')}
    if(role==='smith'||role==='bakery'){chimney(p,x+ww-16,top-6,24,2);for(const[u,v,r]of[[0,12,4],[4,19,3]])p.e(x+ww-12+u,top-6-v,r,r,'#d8d4d0',255,.2)}
    door(p,cx,b,16,24,2,role==='bank'?'#6a5a30':'#7a4c28');
    if(role!=='bank'){for(const i of[6,ww-16])win(p,x+i,b-19,age===1?1:2,1)}if(two&&role!=='bank')for(const i of[8,35,ww-18])win(p,x+i,eave+7,age===1?1:2,i===35);
    if(age>=2&&role!=='bank'){const ay=b-31,ac=role==='inn'?'#3a6a4a':role==='store'?'#c8382e':role==='bakery'?'#d87a3a':null;if(ac){paint(p,x-4,ay,x+ww+4,ay+7,null,(i)=>C(((i-x)/6|0)%2?'#f4ecd8':ac));for(let i=x-4;i<x+ww+4;i+=6)p.r(i+1,ay+7,4,2,(((i-x)/6|0)%2)?'#f4ecd8':ac)}}
    if(role==='inn'){barrel(p,x+1,b);barrel(p,x+11,b);if(age===2){const py=b-31;for(const i of[-2,ww-1])p.r(x+i,py+7,3,24,'#8a5a30')}}
    if(role==='store'){p.r(x+2,b-9,12,9,'#a87c44').r(x+2,b-9,12,2,'#d8a860').r(x+6,b-9,2,9,'#6a4a28');ball(p,x+ww-7,b-5,6,6,'#b89458')}
    if(role==='bakery')for(let i=0;i<3;i++)ball(p,x+8+i*8,b-3,4,3,'#d89448');
    if(role==='smith'){p.r(x+ww-22,b-9,16,4,'#6c6e76').r(x+ww-18,b-5,8,5,'#4a4c54');p.r(x+6,b-6,12,6,'#5c524c');p.r(x+8,b-8,8,3,'#ff8a30',EM)}
    if(role==='watch'){p.r(x+4,b-14,3,14,'#6a4222').r(x+10,b-16,3,16,'#6a4222').r(x+2,b-11,14,2,'#6a4222')}
    const sy=age===2?eave-13:b-36;if(role!=='bank'){p.r(cx-9,sy-9,18,18,'#6a4426');p.r(cx-8,sy-8,16,16,'#e8d4a0');ICON[role](p,cx,sy)}else{ball(p,cx,eave-6,8,8,'#e8d4a0');ICON.bank(p,cx,eave-6)}};
  for(const role in TOWN)for(let age=1;age<4;age++){const p=new P(96,124);town(p,96,123,role,age);p.o();const k=`t_${role}_${age}`;put(k,p);HOMES[k]={w:3,h:124/32,k}}
  /* what stands about a yard */
  const DECO={fence:p=>{for(let x=1;x<30;x+=6)p.r(x,14,3,14,'#b88450').r(x,13,3,2,'#d8a870');p.r(0,18,32,2,'#8a5a30').r(0,23,32,2,'#8a5a30')},
    flowers:p=>{ball(p,16,24,15,5,'#4a8a3a');for(let i=0;i<22;i++){const x=3+(h2(i,2)*26|0),y=17+(h2(2,i)*9|0);p.r(x,y,3,3,['#e8584a','#f8d050','#f090c0','#f8f4f0','#a078e0'][i%5]);p.px(x+1,y+1,'#fff0a0')}},
    wood:p=>{for(const[x,y]of[[8,24],[16,24],[24,24],[12,17],[20,17],[16,10]]){ball(p,x,y,4.4,4.4,'#8a5a30');ball(p,x,y,2.6,2.6,'#d8a868')}},
    barrels:p=>{barrel(p,4,28);barrel(p,15,28);barrel(p,10,18)},
    lamp:p=>{p.r(15,6,3,22,'#3a3a40');p.r(11,3,11,9,'#3a3a40');p.r(13,5,7,6,'#ffd874',EM);p.r(12,27,9,2,'#3a3a40')},
    hay:p=>{ball(p,16,20,13,9,'#d8b048');for(let i=0;i<30;i++)p.r(5+(h2(i,5)*22|0),13+(h2(5,i)*13|0),3,1,i%2?'#f0d070':'#a8842c');p.r(3,21,26,2,'#8a5a30')},
    wash:p=>{p.r(1,8,3,20,'#8a5a30').r(28,8,3,20,'#8a5a30');p.l(2,10,29,10,'#d8d0c0');p.r(6,11,7,10,'#f4f0e8').r(15,11,6,8,'#e8685a').r(22,11,5,11,'#5a88c8')},
    veg:p=>{p.r(1,17,30,11,'#7a5230');for(let y=19;y<28;y+=4)for(let x=3;x<29;x+=5){ball(p,x+1,y,2.4,2,'#5aa844');p.px(x+1,y,(x+y)%3?'#e87a30':'#c8382e')}},
    bench:p=>{p.r(3,19,26,3,'#b88450').r(3,14,26,3,'#a47444').r(5,22,3,6,'#6a4222').r(24,22,3,6,'#6a4222').r(5,16,2,4,'#6a4222').r(25,16,2,4,'#6a4222')}};
  for(const k in DECO){const p=new P(32,30);DECO[k](p);p.o();put('dc_'+k,p)}
  const RACES=Object.keys(LOOK).concat(Object.keys(OWN));
  for(const race of RACES)for(const[sz,w,h]of[[2,64,100],[3,96,144]]){const p=new P(w,h);(GROWN[race]?grown:block)(p,w,h-1,race,sz);p.o();const k=`h_${race}_3_${sz}`;put(k,p);HOMES[k]={w:w/32,h:h/32,k}}
  for(const race of RACES)for(let age=0;age<3;age++)for(const[sz,w,h]of[[2,64,66],[3,96,94]]){const p=new P(w,h);if(OWN[race])OWN[race](p,w,h-1,age,sz);else house(p,w,h-1,race,age,sz);p.o();
    const k=`h_${race}_${age}_${sz}`;put(k,p);HOMES[k]={w:w/32,h:h/32,k}}
})();
/* What is worn changes with the age: furs and a bone band, leather and iron, the frontier's broad hat, vest and neckerchief,
   then cap and jacket. Each is a layer laid exactly over the walking figure (the same 18 by 22 drawing). */
(()=>{
  const FUR='#8a6238',FUR2='#5c3c22';
  for(let d=0;d<3;d++){const side=d===1,x0=side?6:5,w=side?6:8,front=d===0;
    for(let age=0;age<4;age++){const b=new P(18,22),h=new P(18,22);
      if(age===0){b.r(x0-1,10,w+2,2,FUR);for(let i=0;i<w+2;i+=2)b.px(x0-1+i,12,FUR);b.px(x0+1,10,FUR2).px(x0+w-2,11,FUR2);if(!side)for(let i=0;i<6;i++)b.px(x0+1+i,11+i*.8,FUR2);b.r(x0,14,w,3,FUR);for(let i=0;i<w;i+=2)b.px(x0+i,17,FUR);b.px(x0+2,15,FUR2).px(x0+w-3,15,FUR2);h.r(x0,4,w,1,'#e8dcc0');if(front)h.r(8,3,2,1,'#c8382e')}
      else if(age===1){b.r(x0,10,2,2,'#9a9ea8');b.r(x0+w-2,10,2,2,'#7c808a');b.r(x0,14,w,1,'#4a2e1c');if(!side){b.r(8,11,2,3,'#7a4a28');b.px(8,14,'#f0c050').px(9,14,'#f0c050')}for(let i=0;i<w;i++)b.px(x0+i,16,i%2?'#6a4428':'#8a5a34')}
      else if(age===2){const V_='#6a3c22';b.r(x0,10,2,6,V_);b.r(x0+w-2,10,2,6,'#52301c');if(d===2)b.r(x0,10,w,5,V_);else{b.r(x0+2,10,w-4,1,'#c8342c');b.px(8,11,'#c8342c').px(9,11,'#a8241e').px(8,12,'#a8241e')}b.r(x0,14,w,1,'#2c1c12');if(front)b.r(8,14,2,1,'#ffd050');b.r(x0,20,2,1,'#c89a50').r(x0+w-2,20,2,1,'#c89a50');
        h.r(side?3:2,3,side?13:14,2,'#8a5c30');h.r(5,0,8,3,'#9a6c3c');h.r(8,0,2,1,'#6a4424');h.r(5,2,8,1,'#3a2416');h.px(side?3:2,3,'#b08048')}
      else{b.r(x0,10,2,6,'#34405c');b.r(x0+w-2,10,2,6,'#28324a');if(d===2)b.r(x0,10,w,6,'#34405c');else{b.px(8,10,'#f4f0e8').px(9,10,'#f4f0e8').px(8,11,'#c8342c')}h.r(5,2,8,2,'#3c4660');h.r(side?11:6,4,side?4:6,1,'#28324a')}
      put(`u_wb${age}_${d}`,b);put(`u_wh${age}_${d}`,h.o())}}
})();
