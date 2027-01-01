/* The Salt Bulletin: every picture is printed here, in five inks on paper, the way a small press prints a poster: flat shapes cut a little unevenly,
   inks that lie over each other and do not quite meet, tone made of dots. Nothing is read back from a canvas. The world of a place is 1600 x 900. */
const INK={K:'#1f2546',R:'#ee6a4b',Y:'#f3b63e',T:'#3a9690',S:'#f6b9a6',L:'#b5d8cc',D:'#c9793f',W:'#fdf8ec',P:'#f4e9d3',G:'#8c93a5'};
const Art=(()=>{
  let g=null,R=Math.random;
  const seed=s=>{let a=s>>>0;return()=>{a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};
  const OFF={R:[3,-2],Y:[-2,3],T:[-3,-1],S:[2,2],L:[0,0],K:[0,0],D:[2,1],W:[0,0],P:[0,0],G:[1,0]};
  const trace=(p,j)=>{g.beginPath();for(let i=0;i<p.length;i++){const a=p[i],b=p[(i+1)%p.length],d=Math.hypot(b[0]-a[0],b[1]-a[1]),n=Math.max(1,Math.round(d/34));for(let k=0;k<n;k++){const u=k/n,q=(k?1:.5)*j;g.lineTo(a[0]+(b[0]-a[0])*u+(R()-.5)*2*q,a[1]+(b[1]-a[1])*u+(R()-.5)*2*q)}}g.closePath()};
  const box=p=>{let x=1e9,y=1e9,X=-1e9,Y=-1e9;for(const[a,b]of p){x=Math.min(x,a);y=Math.min(y,b);X=Math.max(X,a);Y=Math.max(Y,b)}return[x,y,X,Y]};
  const el=(x,y,a,b=a,n=0,r=0)=>Array.from({length:n||Math.max(14,Math.round((a+b)/5))},(_,i,m=n||Math.max(14,Math.round((a+b)/5)))=>{const k=i/m*Math.PI*2,c=Math.cos(k)*a,s=Math.sin(k)*b;return[x+c*Math.cos(r)-s*Math.sin(r),y+c*Math.sin(r)+s*Math.cos(r)]});
  const re=(x,y,w,h)=>[[x,y],[x+w,y],[x+w,y+h],[x,y+h]];
  /** dots of ink c over the box b, f(x,y) from 0 to 1 says how much of it */
  const dots=(c,b,f,s=9,a=1)=>{g.fillStyle=INK[c];g.globalAlpha=a;g.beginPath();const d=s*.7071;let r=0;for(let y=b[1];y<b[3]+s;y+=d,r++)for(let x=b[0]+(r%2?d:0);x<b[2]+s;x+=2*d){const v=f(x,y);if(v<=.02)continue;const q=s*.62*Math.sqrt(Math.min(1,v));g.moveTo(x+q,y);g.arc(x,y,q,0,7)}g.fill();g.globalAlpha=1};
  /** A cut shape: ink, points, {over: covers what is under it, a: how strong, j: how uneven, ht: [ink, f, size, strength]} */
  const C=(c,p,o={})=>{g.save();const f=OFF[c]||[0,0];g.translate(f[0],f[1]);g.globalCompositeOperation=o.over||c==='W'||c==='P'?'source-over':'multiply';g.globalAlpha=o.a??1;trace(p,o.j??1.5);g.fillStyle=INK[c]||c;g.fill();if(o.ht){g.clip();g.globalCompositeOperation=o.ht[4]||'multiply';dots(o.ht[0],box(p),o.ht[1],o.ht[2]||9,o.ht[3]??1)}g.restore()};
  /** the paper is laid bare first, so that an ink keeps its own colour on top of others */
  const K=(c,p,o={})=>{g.save();const f=OFF[c]||[0,0];g.translate(f[0],f[1]);trace(p,o.j??1.5);g.fillStyle=INK.P;g.fill();g.globalCompositeOperation='multiply';g.fillStyle=INK[c]||c;g.globalAlpha=o.a??1;g.fill();if(o.ht){g.clip();dots(o.ht[0],box(p),o.ht[1],o.ht[2]||9,o.ht[3]??1)}g.restore()};
  const line=(c,p,w=3,o={})=>{g.save();g.globalCompositeOperation=o.over||c==='W'||c==='P'?'source-over':'multiply';g.globalAlpha=o.a??1;g.strokeStyle=INK[c];g.lineWidth=w;g.lineCap='round';g.lineJoin='round';g.beginPath();p.forEach(([x,y],i)=>{if(i&&!o.s){const[a,b]=p[i-1],n=Math.max(1,Math.round(Math.hypot(x-a,y-b)/40));for(let k=1;k<n;k++)g.lineTo(a+(x-a)*k/n+(R()-.5)*1.6,b+(y-b)*k/n+(R()-.5)*1.6)}g.lineTo(x,y)});g.stroke();g.restore()};
  const up=(a,b)=>(x,y)=>(y-a)/(b-a),side=(a,b)=>x=>(x-a)/(b-a);
  const grain=(w,h)=>{g.save();g.fillStyle=INK.P;for(let i=0;i<5200;i++){g.globalAlpha=.25+R()*.5;const s=.6+R()*R()*2.6;g.fillRect(R()*w,R()*h,s,s*(.6+R()))}g.fillStyle=INK.K;for(let i=0;i<1300;i++){g.globalAlpha=.1+R()*.25;const s=.5+R()*1.3;g.fillRect(R()*w,R()*h,s,s)}
    g.fillStyle=INK.P;for(let i=0;i<26;i++){g.globalAlpha=.05;g.fillRect(0,R()*h,w,2+R()*9)}g.restore()};

  /* ---- what stands in the places ---- */
  const heap=(x,y,w,h)=>{const top=[x+w*.47,y-h];C('W',[[x,y],[x+w*.2,y-h*.46],top,[x+w*.56,y-h*.93],[x+w*.84,y-h*.38],[x+w,y]]);C('L',[top,[x+w*.56,y-h*.93],[x+w*.84,y-h*.38],[x+w,y],[x+w*.55,y],[x+w*.6,y-h*.4]],{ht:['T',side(x+w*.4,x+w*1.3),8,.8]});line('K',[[x+w*.2,y-h*.46],top,[x+w*.56,y-h*.93]],2,{a:.5})};
  const crust=(y0,y1,a=.3)=>{/* salt dries into plates: rows of cells that grow towards the eye */let y=y0,h=9,n=0;while(y<y1){const w=h*3.4,o=(n%2)*w*.5;for(let x=-w+o;x<1650;x+=w){const j=()=>(R()-.5)*h*.5;line('K',[[x,y+j()],[x+w*.3,y+h*.5+j()],[x+w*.72,y+h*.46+j()],[x+w,y+j()]],Math.max(1,h*.045),{a,s:1});if(R()>.2)line('K',[[x+w*.3,y+h*.5],[x+w*.24+j(),y+h*1.02]],Math.max(1,h*.04),{a,s:1})}y+=h;h*=1.2;n++}};
  const hills=(y,c,hgt,s,a=1)=>{const p=[[-20,y+4]];let x=-20;while(x<1640){x+=40+R()*90;p.push([x,y-hgt*(.25+.75*Math.abs(Math.sin(x*s)*Math.cos(x*s*.37+1)))-R()*10])}p.push([1640,y+4]);C(c,p,{a,ht:['K',up(y-hgt,y+hgt*.8),8,.35]})};
  const sky=(c,f,c2,f2)=>{if(c)C(c,re(-10,-10,1620,920),{j:0,a:.55});if(f)dots2('R',[0,0,1600,560],f);if(c2)dots2(c2,[0,0,1600,560],f2)};
  const dots2=(c,b,f,s=10)=>{g.save();g.globalCompositeOperation='multiply';dots(c,b,f,s);g.restore()};
  const sun=(x,y,r)=>{C('R',el(x,y,r),{j:1});g.save();g.globalCompositeOperation='multiply';g.beginPath();g.arc(x+3,y-2,r,0,7);g.clip();dots('Y',[x-r,y-r,x+r,y+r],(a,b)=>1-(b-y+r)/(1.6*r),9);g.restore()};
  const bush=(x,y,s,n=9)=>{for(let i=0;i<n;i++){const a=-1.57+(i/(n-1)-.5)*1.5+(R()-.5)*.2,l=s*(.6+R()*.5);line('K',[[x+i*2-n,y],[x+i*2-n+Math.cos(a)*l*.5,y+Math.sin(a)*l*.6],[x+i*2-n+Math.cos(a)*l,y+Math.sin(a)*l*.95]],2.4)}};
  const bird=(x,y,s)=>{C('S',el(x,y,11*s,7*s),{j:.6});C('R',[[x-10*s,y-2*s],[x-20*s,y+3*s],[x-6*s,y+5*s]],{j:.4});line('S',[[x+8*s,y-3*s],[x+15*s,y-12*s],[x+12*s,y-22*s],[x+18*s,y-26*s]],3.4*s);line('K',[[x+18*s,y-26*s],[x+22*s,y-21*s]],2.6*s);line('R',[[x,y+6*s],[x+1*s,y+27*s]],1.6*s)};
  const sack=(x,y,s=1,c='D')=>{K(c,[[x-38*s,y],[x-44*s,y-20*s],[x-30*s,y-40*s],[x+26*s,y-42*s],[x+42*s,y-22*s],[x+37*s,y]],{j:1.6,ht:['K',side(x-50*s,x+90*s),7,.55]});line('K',[[x+24*s,y-41*s],[x+36*s,y-52*s],[x+44*s,y-44*s]],3*s)};
  const board=(x,y,w,h,r)=>{g.save();g.translate(x,y);g.rotate(r);K('Y',re(-w/2,-h/2,w,h),{j:1.4,ht:['D',(a,b)=>.25+.4*Math.abs(Math.sin(b*.5+a*.02)),6,.9]});line('K',[[-w*.4,-h*.15],[w*.1,-h*.1],[w*.42,-h*.2]],1.6,{a:.6});for(const k of[-1,1]){g.beginPath();g.fillStyle=INK.K;g.arc(k*(w/2-14),0,3.6,0,7);g.fill()}g.restore()};

  const PL={
  house(F){
    C('L',re(-10,-10,1620,704),{j:0});for(let x=40;x<1600;x+=78)line('K',[[x,40],[x+2,690]],2,{a:.2});dots2('T',[0,0,1600,760],(x,y)=>.62-y/700+Math.max(0,(x-1100)/2600),10);
    C('D',[[-10,690],[1610,690],[1610,910],[-10,910]],{j:1});dots2('K',[0,690,1600,910],(x,y)=>.1+(y-690)/420,9);for(let i=-5;i<22;i++)line('K',[[800+(i*90-770)*.8,692],[800+(i*90-770)*1.25,910]],2.4,{a:.5});
    K('K',re(-10,-10,1620,46),{j:2});C('D',re(-10,36,1620,12));C('K',re(-10,682,1620,12),{a:.85});
    // the west window
    K('K',re(138,168,324,324));C('P',re(156,186,288,288),{j:.6});g.save();g.beginPath();g.rect(156,186,288,288);g.clip();dots('R',[156,186,444,380],(x,y)=>(y-200)/260,8);C('T',[[150,372],[220,340],[300,362],[380,332],[450,366],[450,386],[150,386]]);C('W',re(150,384,300,100));C('S',[[190,402],[330,396],[350,420],[170,430]]);C('R',[[240,440],[430,428],[450,470],[220,480]],{a:.5});g.restore();
    K('Y',re(292,186,16,288));K('Y',re(156,318,288,14));K('D',re(120,486,360,24),{ht:['K',up(486,530),6,.6]});
    if(F.window){board(300,232,352,46,-.05);board(298,300,356,44,.04);board(302,368,350,46,-.03);board(300,436,354,44,.05)}
    // the bed, or what is left of it when the blankets went up
    K('K',[[86,540],[108,540],[108,800],[86,800]]);K('K',re(520,610,20,190));K('D',re(96,690,436,34));
    if(!F.raise){K('W',[[112,690],[112,640],[150,622],[214,630],[220,690]],{ht:['T',side(90,330),7,.5]});K('R',[[206,694],[214,634],[300,622],[420,630],[522,640],[526,722],[470,746],[330,736],[214,748]],{ht:['K',up(640,830),8,.5]});for(const k of[290,380,464])line('Y',[[k,628],[k+6,736]],9)}
    else line('K',[[112,688],[520,688]],3,{a:.6});
    // the stove
    K('K',re(672,-6,34,470),{j:1});line('G',[[682,20],[682,440]],4,{a:.5});K('K',[[610,470],[770,470],[782,500],[776,770],[604,770],[598,500]]);line('G',[[612,506],[768,506]],4);K('K',[[618,770],[638,770],[632,812],[616,812]]);K('K',[[742,770],[762,770],[766,812],[750,812]]);K('R',re(640,560,100,84),{ht:['Y',(x,y)=>(y-560)/90,7]});for(const x of[664,690,716])line('K',[[x,562],[x,642]],5);K('T',[[640,470],[646,430],[724,430],[730,470]]);line('K',[[646,434],[662,398],[708,398],[722,434]],4);
    // the shelf with the stores
    K('D',re(860,262,340,18),{ht:['K',up(262,300),6,.5]});line('K',[[890,280],[890,316],[866,282]],5);line('K',[[1172,280],[1172,316],[1196,282]],5);
    [[884,46,64,'R'],[940,40,50,'Y'],[986,52,78,'T'],[1046,40,58,'S'],[1094,44,70,'Y'],[1146,36,48,'R']].forEach(([x,w,h,c])=>{K(c,[[x,262],[x-1,262-h*.8],[x+w*.2,262-h],[x+w*.8,262-h],[x+w+1,262-h*.8],[x+w,262]],{j:1,ht:['K',side(x-10,x+w*2.3),6,.6]});K('K',re(x+w*.14,262-h-8,w*.72,10),{j:.6})});
    if(F.raise){K('R',[[866,186],[880,142],[1020,132],[1060,186]],{ht:['K',up(130,260),7,.5]});line('Y',[[930,140],[936,184]],8);sack(1122,188,.9);sack(1030,140,.7)}else{sack(930,800,1.15);sack(1012,806,1.05)}
    // the table and the radio
    K('D',re(842,566,360,26),{ht:['K',up(566,620),6,.6]});K('K',[[862,592],[884,592],[878,800],[862,800]]);K('K',[[1160,592],[1182,592],[1184,800],[1168,800]]);line('K',[[880,640],[1164,640]],8);
    line('K',[[1010,440],[1014,330],[1230,300],[1236,40]],3.4);K('R',[[890,566],[886,440],[900,424],[1118,424],[1132,440],[1128,566]],{ht:['K',side(820,1420),8,.55]});K('Y',[[912,546],[912,466],[942,446],[986,446],[1012,466],[1012,546]],{j:1});for(let y=466;y<546;y+=13)line('K',[[918,y],[1006,y]],3.4,{a:.75});K('P',re(1030,452,80,34),{j:.6});for(let i=0;i<7;i++)line('K',[[1038+i*11,458],[1038+i*11,i%3?466:474]],2);K('K',el(1046,522,15),{j:.6});K('K',el(1094,522,15),{j:.6});line('P',[[1046,522],[1040,511]],3);line('P',[[1094,522],[1103,514]],3);
    K('W',[[1140,566],[1146,536],[1176,536],[1180,566]],{j:.6});
    // the chest
    K('T',[[1196,790],[1194,716],[1206,690],[1292,690],[1302,716],[1300,790]],{ht:['K',up(680,860),7,.6]});line('K',[[1196,722],[1300,722]],6);K('Y',re(1238,712,20,26),{j:.6});
    // the door
    K('K',re(1336,196,216,606));K('T',re(1352,212,184,580),{ht:['K',side(1300,1700),8,.5]});for(const x of[1398,1444,1490])line('K',[[x,216],[x+1,788]],3,{a:.6});for(const y of[280,690])K('D',re(1352,y,184,26),{ht:['K',up(y,y+40),6,.6]});K('Y',el(1374,520,11),{j:.6});
    if(F.sacks){sack(1380,806,1.15);sack(1462,810,1.2);sack(1536,808,1.1);sack(1420,766,1.1);sack(1504,768,1.1)}else{line('Y',[[1354,798],[1534,798]],6);line('W',[[1362,806],[1416,812],[1500,806]],4)}
    // the drain in the floor
    // what the later days put in the house
    if(F.curtain||F.blind){K(F.blind?'K':'T',[[140,170],[462,170],[470,492],[420,470],[360,496],[290,474],[220,498],[132,478]],{ht:['K',side(100,640),9,.7]});line('Y',[[134,170],[466,170]],9)}
    if(F.chink)for(const[x,y]of[[1316,300],[1318,520],[640,560],[1200,420]]){line('S',[[x,y],[x+6,y+40],[x-4,y+80]],13);line('R',[[x+2,y+20],[x-6,y+52]],6)}
    if(F.wood)for(let i=0;i<14;i++){const x=540+(i%4)*34+(i/4|0)*12,y=800-(i/4|0)*30;K('D',el(x,y,17),{j:1});K('Y',el(x,y,9),{j:.6})}
    if(F.wrap){sack(1228,716,.8,'S');sack(1276,718,.75,'W')}
    if(F.barred){line('K',[[1322,470],[1566,450]],20);K('K',re(1318,446,28,50));K('K',re(1542,428,28,50))}
    if(F.shore)for(const x of[300,700,1100])K('Y',[[x,868],[x+200,852],[x+204,872],[x+4,888]],{ht:['D',()=>.4,6]});
    K('K',el(480,856,66,21),{j:1});if(F.drain){K('K',el(480,852,50,15));K('D',el(482,848,40,10))}else{for(let i=-3;i<4;i++)line('P',[[480+i*15,843],[480+i*15,869]],4)}
  },
  yard(F){
    sky('S',(x,y)=>.1+y/1100,'Y',(x,y)=>.5-y/520);sun(1214,236,132);
    hills(452,'T',90,.006,.55);hills(456,'T',56,.011,1);
    C('W',re(-10,450,1620,460),{j:1});C('L',re(-10,450,1620,60),{a:.5});
    // the pans: brine left to dry in squares
    [[640,474,150,22,'S'],[830,472,170,24,'R'],[1040,474,160,22,'S'],[1240,470,210,26,'R'],[600,512,210,36,'R'],[862,510,214,40,'S'],[1130,510,250,38,'R'],[1430,508,260,40,'S']].forEach(([x,y,w,h,c])=>{C(c,[[x+14,y],[x+w-8,y],[x+w+6,y+h],[x-8,y+h]],{a:.95,ht:['R',up(y-4,y+h*2.4),7,.7]});line('W',[[x+w*.3,y+h*.5],[x+w*.6,y+h*.5]],3)});
    bird(1010,536,.8);bird(1052,530,.7);bird(1090,540,.85);
    crust(560,905,.3);dots2('L',[0,560,1600,910],(x,y)=>(y-660)/700,11);
    heap(850,690,250,170);heap(1040,716,330,226);heap(1310,694,260,170);
    // the keepers' house
    C('K',[[20,800],[690,800],[790,836],[60,840]],{a:.35});K('R',[[56,800],[56,410],[300,250],[560,410],[560,800]],{ht:['K',side(-100,1150),10,.7]});for(let y=440;y<800;y+=34)line('K',[[58,y],[558,y+1]],2.4,{a:.5});
    K('K',[[16,432],[300,226],[606,432],[586,452],[300,262],[38,452]]);
    K('D',re(404,196,62,150),{ht:['K',side(390,520),7,.7]});K('K',re(394,184,82,20));if(F.chimney){K('T',[[388,236],[382,176],[412,160],[462,160],[490,178],[482,238],[458,226],[434,240],[410,226]],{ht:['K',up(150,290),7,.5]});line('Y',[[388,212],[434,218],[482,210]],6)}
    K('K',re(236,520,150,282));K('T',re(250,534,122,266),{ht:['K',side(220,470),8,.6]});K('Y',el(354,672,8),{j:.5});
    K('K',re(96,540,104,110));K('Y',re(106,550,84,90),{ht:['R',up(540,680),7,.8]});line('K',[[148,550],[148,640]],6);line('K',[[106,594],[190,594]],6);if(F.window){board(148,566,122,26,-.06);board(148,598,120,26,.05);board(148,630,122,24,-.03)}
    K('W',re(262,352,92,52),{j:1});line('K',[[276,370],[340,369]],4);line('K',[[276,386],[326,386]],4);
    if(F.sacks){sack(262,816,.8);sack(312,820,.85);sack(364,816,.8);sack(290,790,.75);sack(338,790,.75)}
    // the barrel under the gutter
    line('K',[[556,420],[600,440],[602,640]],8);K('T',[[560,664],[552,720],[560,796],[652,796],[660,720],[652,664]],{ht:['K',side(540,740),8,.7]});line('K',[[554,692],[658,692]],6);line('K',[[555,768],[657,768]],6);if(F.barrel){K('Y',el(606,660,58,13),{ht:['D',()=>.4,6]});sack(606,654,.5)}else{K('K',el(606,664,46,11),{j:.8});line('L',[[580,663],[624,665]],3)}
    if(F.lag){K('R',[[548,668],[606,648],[668,668],[670,770],[542,770]],{ht:['K',side(520,760),7,.6]});line('Y',[[546,712],[668,716]],8)}
    if(F.walk)for(let i=0;i<4;i++)K('Y',[[300+i*92,826+i*14],[384+i*92,830+i*14],[380+i*92,848+i*14],[296+i*92,844+i*14]],{ht:['D',()=>.35,6]});
    if(F.stakes)for(const[x,y]of[[640,850],[730,880],[860,862],[960,884],[1040,850]]){line('D',[[x,y],[x+2,y-60]],12);K('R',[[x+2,y-60],[x+32,y-50],[x+2,y-40]],{j:.6})}
    // the mast
    const mx=760;line('K',[[mx-24,798],[mx,56]],6);line('K',[[mx+24,798],[mx,56]],6);for(let i=0;i<9;i++){const y=790-i*80,w=24*(y-56)/742,y2=y-80,w2=24*Math.max(0,y2-56)/742;line('K',[[mx-w,y],[mx+w2,y2],[mx-w2,y2],[mx+w,y]],3)}line('R',[[mx,56],[mx,20]],7);line('K',[[mx-38,92],[mx+38,92]],5);line('K',[[mx-26,120],[mx+26,120]],5);line('K',[[mx,120],[640,300],[540,392]],2.4);
    if(F.mast){line('Y',[[mx,180],[930,806]],6);line('Y',[[mx,180],[604,820]],6);line('K',[[922,812],[940,794]],8);line('K',[[596,826],[612,808]],8)}else line('K',[[mx,180],[mx+26,420],[mx+16,620],[mx+60,800]],2.4,{a:.8});
    // the rack
    line('K',[[838,690],[838,808]],9);line('K',[[936,690],[936,808]],9);line('K',[[826,706],[948,704]],9);line('D',[[862,694],[858,800]],7);line('D',[[910,690],[914,796]],7);K('K',[[896,796],[932,796],[930,816],[898,816]]);if(!F.shovel){line('D',[[888,660],[884,780]],8);K('G',[[868,770],[902,772],[900,812],[884,826],[868,808]],{ht:['K',side(860,920),6,.7]})}
    bush(24,880,70);bush(1540,880,90,12);bush(1480,896,60);bush(700,896,40)
  },
  siding(F){
    sky('Y',(x,y)=>(y-120)/900,'S',(x,y)=>.55-y/560);sun(330,214,96);
    hills(470,'T',120,.005,.6);hills(474,'D',60,.009,.7);
    C('W',re(-10,468,1620,442),{j:1});dots2('Y',[0,468,1600,910],(x,y)=>.16+(y-468)/2400,11);crust(520,905,.16);
    // poles that walk away
    [[1500,110,660,7],[1352,214,590,5],[1262,284,548,4],[1204,330,524,3]].forEach(([x,y,b,w],i,l)=>{line('K',[[x,y],[x+2,b]],w*1.7);line('K',[[x-w*6,y+w*3],[x+w*6,y+w*3]],w);const n=l[i+1];if(n)for(const k of[-1,1])line('K',[[x+k*w*5,y+w*3],[(x+n[0])/2+k*w*3,(y+n[1])/2+22],[n[0]+k*n[3]*5,n[1]+n[3]*3]],1.8,{s:1,a:.8})});
    // the line
    for(let i=0;i<26;i++)K('D',[[i*70-40,752],[i*70-4,752],[i*70-14,792],[i*70-56,792]],{j:2,ht:['K',()=>.25,7]});K('K',re(-10,752,1620,8));K('K',re(-10,778,1620,10));
    // the van that never left
    C('K',[[170,800],[930,800],[1000,838],[230,842]],{a:.3});K('R',[[190,706],[190,352],[226,316],[870,316],[906,352],[906,706]],{ht:['K',side(-100,1500),11,.75]});for(let x=232;x<900;x+=40)line('K',[[x,324],[x,702]],2.4,{a:.5});K('K',[[170,360],[200,304],[896,304],[926,360],[906,360],[884,330],[212,330],[190,360]]);K('K',re(176,700,744,22));
    for(const x of[272,392,704,824]){K('K',el(x,744,38));K('G',el(x,744,17))}K('K',re(140,706,40,14));K('K',re(916,706,40,14));
    K('K',re(440,366,216,338));if(F.van){dots2('D',[446,372,650,700],(x,y)=>.1+(y-400)/900);K('D',re(470,610,70,86),{ht:['K',up(590,740),6,.6]});K('Y',re(560,640,70,56),{ht:['K',up(620,740),6,.6]});K('R',re(664,362,212,344),{ht:['K',side(400,1000),9,.7]});line('K',[[700,366],[700,702]],5);line('K',[[840,366],[840,702]],5);line('K',[[668,530],[872,420]],6)}else{K('R',re(450,376,196,320),{ht:['K',side(260,900),9,.7]});line('K',[[452,690],[644,384]],8);line('K',[[548,376],[548,696]],5);K('Y',re(620,520,22,46),{j:.8})}
    K('W',re(250,410,150,70),{j:1});line('K',[[266,430],[380,430]],5);line('K',[[266,448],[350,448]],5);line('K',[[266,464],[370,464]],5);
    if(!F.tarp){K('T',[[560,306],[584,262],[700,246],[806,262],[846,306],[820,346],[780,312],[740,352],[690,314],[640,350],[600,312]],{ht:['K',up(240,400),8,.6]});line('L',[[600,290],[690,266],[790,284]],3)}
    // the signal
    line('K',[[1120,808],[1120,250]],13);line('K',[[1090,812],[1150,812]],12);for(let y=340;y<790;y+=44)line('K',[[1120,y],[1152,y]],5);line('K',[[1152,320],[1152,806]],4);K('R',[[1126,262],[1244,214],[1252,240],[1130,294]],{j:1});line('W',[[1200,232],[1210,256]],10);K('K',re(1088,300,64,84));K(F.lamp&&!F.dark?'Y':'L',el(1120,342,23),{j:.6});if(F.lamp&&!F.dark){g.save();g.globalCompositeOperation='multiply';dots('Y',[930,160,1310,530],(x,y)=>.6-Math.hypot(x-1120,y-342)/300,10);g.restore()}line('K',[[1092,300],[1120,276],[1150,300]],8);
    // the bench and the crates
    K('D',re(940,690,120,14));line('K',[[954,704],[950,806]],8);line('K',[[1046,704],[1050,806]],8);
    K('Y',re(1256,700,110,104),{ht:['D',up(660,900),7,.9]});line('K',[[1258,702],[1364,802]],5);K('D',re(1380,724,92,84),{ht:['K',up(690,900),7,.6]});line('K',[[1382,766],[1470,766]],5);if(!F.nails){K('G',re(1284,672,54,30),{j:1,ht:['K',side(1270,1370),6,.6]});line('K',[[1288,682],[1334,682]],3)}
    bush(60,890,90,12);bush(1010,898,50);bush(1560,884,80,11)
  },
  pump(F){
    sky('L',(x,y)=>(y-250)/800,'T',(x,y)=>.5-y/420);sun(1390,300,70);hills(486,'T',70,.007,.7);
    C('W',re(-10,482,1620,428),{j:1});for(let i=0;i<9;i++)bird(1000+i*58+R()*20,520+R()*18,.62+R()*.2);crust(560,905,.24);
    // the channel
    C('T',[[1010,604],[1610,560],[1610,910],[900,910],[930,760]],{ht:['K',up(560,1200),10,.6]});for(let i=0;i<9;i++){const y=640+i*28;line('W',[[1060+R()*300,y],[1120+R()*400,y-4]],3,{a:.8})}C('D',[[1000,600],[1020,604],[944,764],[918,910],[880,910],[916,752]],{ht:['K',side(880,1060),7,.6]});
    // the pump house, brick by brick
    C('K',[[60,800],[700,800],[790,836],[90,842]],{a:.3});K('D',[[80,800],[80,330],[680,330],[680,800]],{ht:['R',(x,y)=>.55+(x-400)/1400,8]});for(let y=352;y<800;y+=24)for(let x=82+(y/24%2|0)*30;x<676;x+=60)if(R()>.3)line('K',[[x,y],[Math.min(676,x+46),y]],2.2,{a:.55});K('K',[[44,346],[100,262],[660,262],[716,346]],{ht:['G',(x,y)=>.25-(y-262)/400,8,.6]});K('D',re(560,150,62,130),{ht:['K',side(540,660),7,.7]});K('K',re(552,140,78,16));
    K('K',[[140,800],[140,520],[170,470],[230,450],[290,470],[320,520],[320,800]]);dots2('D',[146,470,316,800],(x,y)=>.15);line('G',[[300,470],[300,800]],4,{a:.5});K('T',[[320,800],[320,520],[352,500],[396,540],[396,820]],{ht:['K',side(300,460),8,.6]});
    // the wheel in the arch
    K('K',el(512,560,118));K('L',el(512,560,92),{ht:['T',(x,y)=>(y-470)/260,8]});for(let i=0;i<6;i++){const a=i*Math.PI/3+.2;line('K',[[512,560],[512+Math.cos(a)*96,560+Math.sin(a)*96]],11)}line('R',[...el(512,560,66,66,22),[578,560]],12);K('R',el(512,560,20));
    if(!F.rope){line('Y',[...el(226,610,40,48,20),[266,610]],11,{over:1});line('D',[...el(230,618,32,38,18),[262,618]],8,{over:1});line('G',[[226,560],[226,540]],7,{over:1})}
    K('K',re(676,640,300,34));line('G',[[690,650],[960,650]],4,{a:.7});for(const x of[730,880])K('K',re(x,630,18,54));
    if(F.stay){line('Y',[[412,470],[612,650]],10);line('Y',[[612,474],[414,652]],10)}
    // planks, drum, tins
    if(!F.planks)for(let i=0;i<5;i++)K('Y',[[420+i*9,800-i*17],[700+i*5,800-i*17],[704+i*5,784-i*17],[424+i*9,784-i*17]],{ht:['D',(x,y)=>.3+.3*Math.sin(x*.05+i),6]});
    K('R',re(746,690,92,116),{ht:['K',side(720,900),8,.75]});for(const y of[694,746,798])line('K',[[746,y],[838,y]],6);K('K',el(792,690,45,10));
    K('G',re(864,764,44,42),{ht:['K',side(850,930),6,.7]});line('K',[[866,766],[886,742],[906,766]],3);K('K',[[866,778],[906,778],[906,792],[866,792]]);
    if(!F.bar)line('K',[[350,804],[388,640],[402,628]],8);
    // the gate in the channel
    K('K',re(1076,372,26,380));K('K',re(1254,372,26,380));K('K',re(1060,360,236,26));const gy=F.sluice?452:566;K('D',re(1100,gy,156,190),{ht:['K',up(gy-80,gy+340),8,.6]});for(const y of[30,96,160])line('K',[[1102,gy+y],[1254,gy+y]],6);line('K',[[1178,300],[1178,gy+10]],9);for(let y=306;y<gy;y+=11)line('G',[[1172,y],[1184,y+4]],2.4);K('K',re(1146,330,64,40));K('G',re(1166,286,24,22),{j:.6});if(F.sluice){line('R',[[1178,296],[1250,296],[1250,262]],10);C('W',[[1102,746],[1254,746],[1310,830],[1060,840]],{a:.85});dots2('T',[1060,742,1310,840],(x,y)=>.35,9)}
    bush(30,890,80,11);bush(960,900,46);bush(770,896,40)
  },
  dorm(F){
    C('L',re(-10,-10,1620,700),{j:0});for(let x=30;x<1600;x+=96)line('K',[[x,40],[x+2,686]],2,{a:.2});dots2('S',[0,0,1600,700],(x,y)=>.5-y/900,10);
    C('D',[[-10,688],[1610,688],[1610,910],[-10,910]],{j:1});dots2('K',[0,688,1600,910],(x,y)=>.14+(y-688)/380,9);for(let i=-5;i<22;i++)line('K',[[800+(i*90-770)*.8,690],[800+(i*90-770)*1.25,910]],2.4,{a:.5});
    K('K',re(-10,-10,1620,46),{j:2});K('K',re(-10,680,1620,12),{a:.85});
    // high small windows with the lake in them
    for(const x of[190,560,1130]){K('K',re(x,96,190,150));C('W',re(x+14,110,162,122));C('T',re(x+14,176,162,56),{a:.8});line('K',[[x+95,110],[x+95,232]],9);line('K',[[x+14,170],[x+176,170]],9)}
    // two rows of bunks on iron springs
    for(const[bx,by,s]of[[640,560,.8],[920,560,.8],[700,640,1],[1010,640,1]]){for(const px_ of[0,250*s])line('K',[[bx+px_,by-190*s],[bx+px_,by+60*s]],11*s);for(const dy of[-110,0]){K('K',re(bx,by+dy*s,250*s,10*s));for(let i=1;i<10;i++)line('G',[[bx+i*25*s,by+dy*s+8],[bx+i*25*s-8,by+dy*s+24*s]],3);if(dy||!F.springs)K(dy?'T':'R',re(bx+16*s,by+(dy-22)*s,200*s,22*s),{ht:['K',side(bx-60,bx+400),7,.5]})}if(F.springs){line('Y',[[bx,by-100*s],[bx+250*s,by+8*s]],6);line('Y',[[bx,by+8*s],[bx+250*s,by-100*s]],6)}}
    // the blanket chest, the rag sack
    K('T',[[210,810],[208,690],[226,662],[378,662],[396,690],[394,810]],{ht:['K',side(190,480),7,.6]});line('K',[[208,702],[396,702]],7);K('Y',re(288,690,30,36),{j:.6});
    sack(556,806,1.5,'S');for(const[a,b,c]of[[520,712,'R'],[562,704,'T'],[596,720,'W']])K(c,el(a,b,22,14),{j:3});
    // loose boards and the locker
    if(!F.walk)for(let i=0;i<4;i++)K('Y',[[1140+i*12,852-i*16],[1390+i*8,846-i*16],[1394+i*8,862-i*16],[1144+i*12,868-i*16]],{ht:['D',(x,y)=>.35,6]});
    K('G',re(1368,340,124,340),{ht:['K',side(1300,1600),8,.6]});line('K',[[1430,344],[1430,676]],6);for(const y of[380,400,420])line('K',[[1386,y],[1414,y]],5);K('Y',re(1412,500,10,34),{j:.6});line('W',[[1440,366],[1478,374]],9)
  }};

  /* ---- people: paper dolls with pins at the joints ---- */
  const limb=(c,x,y,a,l,w,b,l2)=>{const ex=x+Math.sin(a)*l,ey=y+Math.cos(a)*l,hx=ex+Math.sin(a+b)*l2,hy=ey+Math.cos(a+b)*l2;g.strokeStyle=c;g.lineWidth=w;g.lineCap='round';g.lineJoin='round';g.beginPath();g.moveTo(x,y);g.lineTo(ex,ey);g.lineTo(hx,hy);g.stroke();return[hx,hy]};
  const fl=(c,p)=>{g.fillStyle=c;g.beginPath();p.forEach(([x,y],i)=>i?g.lineTo(x,y):g.moveTo(x,y));g.closePath();g.fill()};
  const ci=(c,x,y,a,b=a,r=0)=>{g.fillStyle=c;g.beginPath();g.ellipse(x,y,a,b,r,0,7);g.fill()};
  const WHO={
    derya:{coat:'#eda832',coat2:'#c87f2a',leg:'#1f2546',boot:'#a8442f',skin:'#c98a63',hair:'#1f2546'},
    halil:{coat:'#2f6f74',coat2:'#1f4d57',leg:'#3a3550',boot:'#1f2546',skin:'#b97a55',hair:'#d9d4cc'},
    nazli:{coat:'#b8453a',coat2:'#86302f',leg:'#1f2546',boot:'#1f2546',skin:'#a86a48',hair:'#f4e9d3'}};
  /** who, feet at x,y, size, which way, pose walk|stand|sit|work, t a phase */
  function doll(G,who,x,y,s,dir,pose,t,light){g=G;const w=WHO[who];g.save();g.translate(x,y);g.globalAlpha=.3;ci('#1f2546',0,2,54*s,9*s);g.globalAlpha=1;g.scale(s*dir,s);if(light)g.globalAlpha=light;
    const k=Math.sin(t),wk=pose==='walk',sit=pose==='sit',work=pose==='work',hip=sit?-84:-132+(wk?-Math.abs(Math.cos(t))*5:0),L=68;
    const leg=(a,b)=>{const[fx,fy]=limb(w.leg,0,hip,a,L,23,b,L-6);fl(w.boot,[[fx-12,fy-16],[fx+10,fy-16],[fx+26,fy+2],[fx+26,fy+8],[fx-13,fy+8]])};
    const arm=(c,a,b)=>{if(c===w.coat)limb(w.coat2,-4,hip-95,a,48,25,b,42);const[hx,hy]=limb(c,-2,hip-96,a,48,18,b,42);ci(w.skin,hx,hy+3,9);return[hx,hy]};
    arm(w.coat2,wk?k*.6:sit?.7:work?1.1+k*.3:-.1,wk?.4:sit?.5:.5);
    if(sit){leg(1.45,-1.3);leg(1.25,-1.2)}else{leg(wk?-k*.55:-.1,wk?-Math.max(0,k)*.7:0);leg(wk?k*.55:.12,wk?-Math.max(0,-k)*.7:0)}
    // coat
    const b=hip-112;fl(w.coat,[[-26,b+4],[-6,b-4],[18,b],[30,b+22],[34,hip-10],[sit?44:42,hip+(sit?14:36)],[-34,hip+(sit?16:38)],[-30,hip-16],[-34,b+40]]);fl(w.coat2,[[-26,b+4],[-34,b+40],[-30,hip-16],[-34,hip+(sit?16:38)],[-12,hip+(sit?14:36)],[-16,b+30]]);
    g.globalAlpha*=.5;g.fillStyle=w.leg;for(let i=0;i<4;i++){g.beginPath();g.arc(14,b+26+i*22,3,0,7);g.fill()}for(let yy=b+30;yy<hip+26;yy+=9)for(let xx=-28+((yy/9|0)%2)*4;xx<-4;xx+=8){g.beginPath();g.arc(xx+(yy-b)*.03,yy,2.1*(1-(xx+28)/34),0,7);g.fill()}g.globalAlpha=light||1;
    // head
    const hy=b-36+(sit?3:0),n=work?.12:0;g.save();g.translate(4,hy);g.rotate(n);fl(w.skin,[[-8,16],[12,16],[12,40],[-8,40]]);
    if(who==='derya'){ci(w.hair,-6,-2,29,31);ci(w.skin,8,4,21,24);fl(w.skin,[[26,0],[35,9],[26,13]]);fl('#ee6a4b',[[-32,-14],[-14,-36],[14,-36],[30,-16],[28,-8],[2,-19],[-26,-4]]);fl('#ee6a4b',[[-30,-8],[-52,-2+k*3],[-46,12+k*4],[-30,4]]);ci(w.hair,-4,6,9,12);g.strokeStyle='#1f2546';g.lineWidth=5;g.beginPath();g.arc(-2,38,23,2.6,6.6);g.stroke();ci('#ee6a4b',20,42,7,10,.3)}
    if(who==='halil'){ci(w.hair,-4,2,25,27);ci(w.skin,6,4,21,25);fl(w.skin,[[24,0],[35,10],[24,14]]);fl(w.hair,[[6,15],[30,13],[28,23],[8,25]]);fl('#1f2546',[[-29,-10],[-26,-30],[6,-37],[30,-24],[46,-12],[42,-7],[20,-11]])}
    if(who==='nazli'){ci('#f4e9d3',-4,2,32,36);ci(w.skin,9,4,19,23);fl(w.skin,[[24,2],[34,11],[24,15]]);fl('#f4e9d3',[[-26,18],[10,24],[30,40],[24,64],[-30,60]]);g.fillStyle='#3a9690';for(let i=0;i<6;i++){g.beginPath();g.arc(-26+i*9,40+((i*7)%15),3,0,7);g.fill()}}
    ci('#1f2546',who==='nazli'?17:16,3,2.6,3.6);g.restore();
    const h=arm(w.coat,wk?-k*.6:sit?.9:work?1.5+k*.35:.14,wk?.4:sit?.2:work?.6:.1);if(work){g.strokeStyle='#c9793f';g.lineWidth=7;g.beginPath();g.moveTo(h[0]-6,h[1]+12);g.lineTo(h[0]+16,h[1]-26);g.stroke();fl('#1f2546',[[h[0]+2,h[1]-34],[h[0]+30,h[1]-20],[h[0]+24,h[1]-8],[h[0]-4,h[1]-22]])}
    g.restore()}

  return{seed,doll,places:Object.keys(PL),
    /** prints a place, with what was done there, on a canvas of its own */
    print(G,name,F,scale,s=7){g=G;R=seed(s+name.length*131);g.save();g.setTransform(scale,0,0,scale,0,0);g.globalCompositeOperation='source-over';g.globalAlpha=1;g.fillStyle=INK.P;g.fillRect(0,0,1600,900);PL[name](F);grain(1600,900);g.restore()},
    use(G,s=7){g=G;R=seed(s)},C,K,line,dots,el,re,sack,board,heap,bird,sun,hills,crust,bush,grain,dots2,up,side}
})();
