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
