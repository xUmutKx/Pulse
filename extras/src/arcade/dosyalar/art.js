/* Cold Files: our own drawings. Scene "photographs", faces and icons, all made here in SVG. */
(function(){
'use strict';
const R=(x,y,w,h,f,r=0,e='')=>`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${f}" ${e}/>`,
 E=(x,y,a,b,f,e='')=>`<ellipse cx="${x}" cy="${y}" rx="${a}" ry="${b}" fill="${f}" ${e}/>`,
 P=(d,f,e='')=>`<path d="${d}" fill="${f}" ${e}/>`,
 L=(d,s,w=3,e='')=>`<path d="${d}" fill="none" stroke="${s}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round" ${e}/>`;
const INK='#23201c';
const floor=(wall,ground,y=170)=>R(0,0,400,260,wall)+R(0,y,400,260-y,ground)+L(`M0 ${y}H400`,INK,2,'opacity=".35"');
const planks=(y,c)=>{let s='';for(let i=0;i<8;i++)s+=L(`M${i*60-20} 260L${i*44+40} ${y}`,c,1.5,'opacity=".5"');return s};
const BG={
 stair:()=>{let s=floor('#8c8478','#5e574e',190);for(let i=0;i<7;i++)s+=R(90+i*26,180-i*24,200,24,i&1?'#a29a8c':'#978f82')+L(`M${90+i*26} ${180-i*24}h200`,'#cfc8ba',2);return s+L('M80 150L260 -10',INK,5)+L('M80 150v40M140 96v60M200 44v62',INK,3)},
 study:()=>floor('#6e5a48','#4a3526')+planks(170,'#2a1c12')+R(130,10,140,90,'#a9c3cf',4)+L('M200 10v90M130 55h140','#e8dcc4',5)+R(90,170,230,14,'#7b4f31',3)+R(105,184,12,70,'#5c3a22')+R(292,184,12,70,'#5c3a22'),
 prop:()=>floor('#4c4754','#35303a')+R(20,40,340,8,'#6d5a40')+L('M50 48v18M90 48v18M130 48v18M170 48v18M210 48v18',INK,2)+[50,130,170,210,250].map(x=>R(x-12,66,24,30,'#55524e',3)).join('')+R(300,110,80,80,'#6b4d33',4)+L('M300 110l80 80M380 110l-80 80','#3b2a1c',3),
 room:()=>floor('#9aa5a0','#6e5f50')+planks(170,'#3e332a')+R(20,185,360,12,'#8a6a4c',3)+R(330,30,50,140,'#7d6a58',3),
 roof:()=>R(0,0,400,260,'#25334f')+[[40,30],[90,60],[230,24],[300,70],[370,34],[180,48]].map(([x,y])=>E(x,y,1.6,1.6,'#fff')).join('')+P('M0 160L400 140V260H0Z','#dfe7f0')+R(250,60,150,110,'#5b4a44')+P('M240 62L325 20 410 62Z','#e8eef6')+R(30,95,60,70,'#6c5a50')+R(24,88,72,12,'#e8eef6'),
 yard:()=>R(0,0,400,150,'#2b3040')+E(340,40,18,18,'#e9e2c8')+R(0,150,400,110,'#4b463f')+R(20,40,190,130,'#6a5248')+P('M10 44L115 8 220 44Z','#4a3a36')+[40,100,160].map(x=>R(x,70,34,40,'#d89a46',2)+L(`M${x+17} 70v40M${x} 90h34`,INK,2)).join(''),
 stage:()=>R(0,0,400,260,'#2a1620')+P('M0 0h90q-30 110 0 200H0Z','#7e1f2c')+P('M400 0h-90q30 110 0 200h90Z','#7e1f2c')+R(0,190,400,70,'#6b4a32')+planks(190,'#2a1c12')+P('M200 0L90 195h220Z','#fff6c8','opacity=".13"'),
 office:()=>floor('#c9ced3','#7f8790')+R(40,20,120,90,'#8fb0c4',3)+R(230,50,110,70,'#2b2f36',4)+R(236,56,98,58,'#3d6d8c')+R(278,120,14,20,'#2b2f36')+R(20,165,360,16,'#b59a78',3)+R(36,181,10,70,'#7b6a55')+R(354,181,10,70,'#7b6a55'),
 garden:()=>R(0,0,400,260,'#bcd9ea')+R(0,150,400,110,'#6f9457')+[40,110,300,360].map(x=>E(x,150,34,30,'#4f7a45')+R(x-4,160,8,30,'#6a4a30')).join(''),
 hall:()=>floor('#e8dfd0','#a98d70')+[30,90,150,210,270,330].map(x=>L(`M${x} 0q30 40 60 0`,'#c9a24a',2)+E(x+30,21,4,5,'#ffe9a0')).join('')+R(40,175,320,20,'#fbf7ef',6)+R(52,195,296,50,'#efe8da'),
 deck:()=>R(0,0,400,130,'#384866')+R(0,130,400,60,'#24465a')+[0,80,170,260,340].map(x=>L(`M${x} 150q20-8 40 0t40 0`,'#7fa9bd',2,'opacity=".6"')).join('')+R(0,185,400,75,'#8a755c')+planks(185,'#4a3a28')+L('M0 120H150M255 120H400','#d8dde2',5)+[10,60,110,150,255,300,350,395].map(x=>L(`M${x} 120v66`,'#d8dde2',4)).join(''),
 sea:()=>R(0,0,400,140,'#4a5a82')+E(70,45,16,16,'#f0e6c0')+R(0,140,400,120,'#1f4156')+[20,100,190,280,350].map((x,i)=>L(`M${x} ${165+i*16}q14-7 28 0t28 0`,'#8fb9cc',2,'opacity=".55"')).join(''),
 shop:()=>{let s=floor('#5a4535','#3c2d22');for(let r=0;r<3;r++){let x=12;for(let i=0;x<380;i++){const w=8+(i*7+r*5)%9;s+=R(x,14+r*48+(i%3)*3,w,40-(i%3)*3,['#8a3b32','#31574a','#b08a3c','#3b466e','#6a4a6e'][(i+r*2)%5],1);x+=w+2}s+=R(0,54+r*48,400,5,'#2a1d14')}return s+R(60,188,280,14,'#76502f',3)},
 set:()=>floor('#3a3a40','#5a5248')+[20,380].map(x=>L(`M${x} 0v200`,'#8d9096',4)+E(x,14,16,12,'#ffdf8a')).join('')+planks(170,'#2c261e')};
const g=(x,y,s,k=1)=>`<g transform="translate(${x} ${y})${k===1?'':` scale(${k})`}">${s}</g>`;
const prop=p=>PROPS[p]||PROPS.paper;
// what a thing casts: a tight dark line where it touches and a soft one away from the light; on a wall, a double behind it
function shade1(p,x,y){const[draw,foot,kind,sz]=prop(p),w=({car:74,wall:92,boat:44,box:42,book:52,tray:48,mat:52}[p]||26)*sz;
  if(kind==='m'||kind==='h')return'';if(kind==='w')return`<g transform="translate(${x+5} ${y+6}) scale(${sz})" filter="url(#shadow)">${draw()}</g>`;
  const by=y+foot*sz;return E(x+w*.28,by+2.500,w*1.05,w*.2+2,'#000','opacity=".26"')+E(x,by,w*.82,2.600,'#000','opacity=".55"')}
// the clutter that makes a room somebody's room, and the weather out of doors
const pic=(x,y,w,h,c)=>R(x,y,w,h,'#6a4a30',2)+R(x+4,y+4,w-8,h-8,c)+P(`M${x+4} ${y+h-4}l${w*.3} ${-h*.45} ${w*.2} ${h*.2} ${w*.2} ${-h*.35} ${w*.2} ${h*.6}Z`,'#0003'),
 plant=(x,y)=>P(`M${x-10} ${y}h20l-4 22h-12Z`,'#8a4b36')+[-40,-15,10,35].map((d,i)=>`<ellipse cx="${x+d/3}" cy="${y-14-(i%2)*8}" rx="6" ry="17" fill="${i%2?'#3f6b3a':'#527f45'}" transform="rotate(${d} ${x+d/3} ${y-6})"/>`).join(''),
 shade=(x,y,w,h)=>R(x,y,w,h,'#000',0,'opacity=".12"');
const DECOR={
 stair:()=>R(14,100,44,90,'#5c4a38',2)+L('M24 120h24M24 132h24',INK,2)+E(48,148,3,3,'#d8b13c')+pic(96,30,44,34,'#9fb3b8')+[0,1,2,3].map(i=>R(322+i*17,120,13,18,'#4a423a',1)).join('')+L('M0 188h400','#0004',6)+shade(0,0,400,30),
 study:()=>pic(20,30,62,48,'#b5a46a')+pic(300,24,70,54,'#8aa0a8')+R(12,100,78,70,'#5c3a22',2)+[0,1].map(r=>Array.from({length:8},(_,i)=>R(18+i*9,106+r*32,7,26,['#8a3b32','#31574a','#b08a3c','#3b466e'][(i+r)%4],1)).join('')).join('')+plant(370,148)+P('M130 100l-18 70h40Z','#fff5d0','opacity=".10"')+E(200,245,150,14,'#7a2f38','opacity=".5"'),
 prop:()=>R(322,130,50,50,'#7a5a3a',2)+L('M322 130l50 50M372 130l-50 50',INK,2)+E(36,190,20,34,'#6a5a7e')+P('M20 80q16-20 32 0v70h-32Z','#8a3b32')+L('M36 80v-22',INK,2)+pic(280,50,44,52,'#c9b27a')+L('M0 8h400','#2a2620',5),
 room:()=>pic(100,30,58,44,'#9ab0a0')+pic(176,44,40,52,'#c9a98a')+E(264,48,18,18,'#f3eee0',`stroke="${INK}" stroke-width="3"`)+L('M264 48v-11M264 48h8',INK,2)+plant(368,158)+R(336,60,38,4,'#5c3a22')+R(336,100,38,4,'#5c3a22'),
 roof:()=>E(350,40,16,16,'#e9e6d2')+L('M20 160h380','#c3cfe0',3)+R(90,100,20,44,'#4a3c38')+R(86,94,28,8,'#e8eef6')+[280,330].map(x=>R(x,160,0,0,'#000')).join('')+P('M0 230q100-24 200 0t200-6v36H0Z','#c9d4e4'),
 yard:()=>[220,262,304,346].map((x,i)=>L(`M${x} 150v-${28+i%2*8}`,'#3a342c',5)).join('')+L('M214 130h150','#3a342c',3)+[30,70,320,380].map(x=>E(x,234,16,7,'#3a3730')).join('')+L('M0 205q120-10 400 8','#0003',8),
 stage:()=>[60,340].map(x=>E(x,20,12,9,'#ffdf8a')+P(`M${x} 24l-34 130h68Z`,'#fff0b0','opacity=".07"')).join('')+R(130,40,140,110,'#3a2a3e',4)+[0,1,2].map(i=>L(`M${142+i*46} 150q10-60 36-100`,'#5a4660',3)).join('')+Array.from({length:9},(_,i)=>E(24+i*44,258,18,20,'#14090e')).join(''),
 office:()=>pic(352,36,36,48,'#c9d8a0')+plant(20,140)+R(70,150,44,14,'#d9dde2',2)+R(150,154,60,9,'#2b2f36',2)+[0,1,2,3].map(i=>R(182,26+i*18,44,5,'#6a7178')).join('')+L('M286 140q14 40-6 110','#22252a',2),
 garden:()=>R(150,60,110,90,'#e6d8bd')+P('M140 62L205 30 270 62Z','#8a4b36')+R(190,100,30,50,'#6a4a30')+Array.from({length:16},(_,i)=>E(14+i*26,236+(i%3)*6,4,4,['#d96a8a','#e8c14a','#fff'][i%3])).join(''),
 hall:()=>[46,354].map(x=>plant(x,140)).join('')+[80,160,240,320].map(x=>E(x,184,9,4,'#c9a24a')+R(x-1,166,2,18,'#f3eee0')+E(x,162,3,5,'#ffcf5a')).join(''),
 deck:()=>E(330,34,14,14,'#e9e6d2')+P('M0 122q60-36 120-12t120-6 160 14v12H0Z','#27324a')+[60,90,300].map(x=>E(x,108,2,2,'#ffd45c')).join('')+E(362,162,20,20,'none',`stroke="#d9563a" stroke-width="9"`)+R(20,186,70,18,'#6a5236',2),
 sea:()=>P('M0 142q50-26 110-8t130-10 160 12v8H0Z','#25304a')+[36,66,210,330].map(x=>E(x,128,2,2,'#ffd45c')).join(''),
 shop:()=>E(330,200,26,26,'#31574a')+L('M306 200h48M330 176v48','#d8c7a8',1.500)+R(14,206,46,12,'#8a3b32',2)+R(18,218,42,10,'#3b466e',2)+R(12,228,50,14,'#b08a3c',2)+P('M200 0l-60 190h120Z','#ffe9a0','opacity=".07"'),
 set:()=>R(30,60,40,30,'#222',3)+E(78,74,10,10,'#3a3d42')+L('M50 90l-16 90M50 90l16 90M50 90v80','#222',3)+R(330,150,52,34,'#4a3c2a',2)+L('M0 214q140 20 400-14','#1b1b1e',4)+pic(150,20,100,30,'#e6d8bd')};
const WEATHER={roof:'snow',deck:'spray',sea:'spray',yard:'rain',stair:''};
function weather(kind){if(!kind)return'';let o='';for(let i=0;i<(kind==='spray'?14:34);i++){const x=(i*97)%400,y=(i*53)%260,d=1.4+(i%5)*.35;o+=kind==='snow'?`<circle cx="${x}" cy="${y}" r="${1+(i%3)*.6}" fill="#fff" opacity=".8"><animate attributeName="cy" values="-6;266" dur="${d*3}s" begin="-${(i%9)/2}s" repeatCount="indefinite"/></circle>`:kind==='rain'?`<path d="M${x} -20l-4 14" stroke="#b9cbe0" opacity=".45"><animateTransform attributeName="transform" type="translate" values="0 0;-60 290" dur="${d/2.4}s" begin="-${(i%11)/10}s" repeatCount="indefinite"/></path>`:`<circle cx="${x}" cy="${150+y/3}" r="1.3" fill="#cfe6f0" opacity=".6"><animate attributeName="opacity" values="0;.8;0" dur="${d}s" begin="-${(i%7)/3}s" repeatCount="indefinite"/></circle>`}return`<g pointer-events="none">${o}</g>`}
// wallpaper, brick, boards and shading laid over the flat colours of each place
const T=(x,y,w,h,p,o=1)=>R(x,y,w,h,`url(#${p})`,0,`stroke="none" opacity="${o}"`);
const SKIN={stair:()=>T(0,0,400,190,'stripe')+T(0,190,400,70,'plank')+P('M80 190L260 0H400V190Z','url(#hatch)','stroke="none" opacity=".12"'),
 study:()=>T(0,0,400,170,'stripe')+T(0,170,400,90,'plank'),prop:()=>T(0,0,400,170,'brick')+T(0,170,400,90,'plank',.7),room:()=>T(0,0,400,170,'stripe')+T(0,170,400,90,'plank'),
 roof:()=>T(250,60,150,110,'brick',1)+P('M0 190q100-20 200 0t200-10v80H0Z','url(#hatchw)','stroke="none" opacity=".25"'),
 yard:()=>T(20,40,190,130,'brick')+T(0,150,400,110,'hatch',.14),stage:()=>T(0,0,90,200,'plank',.4)+T(0,190,400,70,'plank'),office:()=>T(0,0,400,170,'brick',.35)+T(0,170,400,90,'plank',.5),
 garden:()=>T(0,150,400,110,'hatch',.18),hall:()=>T(0,0,400,170,'stripe',.8)+T(0,170,400,90,'plank',.6)+T(52,195,296,50,'hatch',.08),deck:()=>T(0,185,400,75,'plank')+T(0,130,400,55,'hatchw',.12),
 sea:()=>T(0,140,400,120,'hatchw',.14),shop:()=>T(0,190,400,70,'plank'),set:()=>T(0,0,400,170,'brick',.7)+T(0,170,400,90,'plank')};
const art={
 scene(name,items,pinned,extra,live){return `<svg viewBox="0 0 400 260" xmlns="http://www.w3.org/2000/svg"><g pointer-events="none"${live?' filter="url(#wob2)"':''}><g stroke="#1c130c" stroke-width=".9" stroke-opacity=".55" stroke-linejoin="round">${(BG[name]||BG.room)()}${(SKIN[name]||SKIN.room)()}${(DECOR[name]||DECOR.room)()}</g>${T(0,0,400,260,'stip')}${T(0,0,400,260,'fall')}${T(0,0,400,260,'lit')}${(items||[]).map(it=>shade1(it.p,it.x,restAt(name,it.p,it.x,it.y))).join('')}</g>${(items||[]).map((it,i)=>{const y=restAt(name,it.p,it.x,it.y),[draw,foot,,sz]=prop(it.p);return`<g class="it" data-i="${i}"><g stroke="#1c130c" stroke-width="1.1" stroke-opacity=".75" stroke-linejoin="round">${g(it.x,y,draw(),sz)}</g><circle cx="${it.x}" cy="${y}" r="30" fill="#000" fill-opacity="0"/>${pinned&&pinned(it)?`<circle cx="${it.x+24}" cy="${Math.max(10,y-24)}" r="7" fill="#d9382c" stroke="#fff" stroke-width="2"/>`:''}</g>`}).join('')}${live?weather(WEATHER[name]):''}<rect width="400" height="260" fill="url(#v)" pointer-events="none"/>${extra||''}</svg>`},
 thing:p=>{const[draw,foot]=prop(p),r=Math.max(36,Math.min(80,foot*1.6+14));return`<svg viewBox="${-r} ${-r} ${2*r} ${2*r}"><g stroke="#1c130c" stroke-width="1.200" stroke-linejoin="round">${draw()}</g></svg>`},
 face(look,mood){const[s,h,c,x,k]=[...look].map(Number),skin=['#efc39c','#d99f74','#bd8156','#9c6440'][s%4],shade=['#c98a64','#b07650','#94603c','#74442a'][s%4],hair=['#2a1b14','#5e3520','#a5502a','#c6c0b6','#cf9f4c'][c%5],coat=['#3d4a66','#7a2f38','#2f5d50','#655678','#8a6a3a','#3a3a40','#a89d8a'][k%7],n=(s*7+h*5+c*3+x*2+k)%6,I='#1c120b';
  let o=R(0,0,100,100,['#cdbb98','#aebcb2','#c4a9a2','#b9b6c4'][(s+k+x)%4],0,'stroke="none"')+R(0,0,100,100,'url(#hatch)',0,'stroke="none" opacity=".13"')+E(50,42,38,42,'url(#lit)','stroke="none"');
  if(h===1||h===4)o+=P(h===4?'M19 46q0-38 31-38t31 38q4 28-4 44h-54q-8-16-4-44Z':'M24 46q-2-36 26-36t26 36q2 16-4 26h-44q-6-10-4-26Z',hair);
  o+=P('M13 101q4-31 37-31t37 31Z',coat)+P('M58 72q22 6 27 29H66Z','url(#hatch)','stroke="none" opacity=".35"')+P('M39 70l11 17 11-17q-11 6-22 0Z','#f0e8d6')+P('M39 70l-7 8 14 14 4-5ZM61 70l7 8-14 14-4-5Z',coat);
  if(n%3===0)o+=P('M50 82l-4 5 4 14 4-14Z',['#9e2a20','#2a4a6a','#c9a243'][k%3]);else if(n%3===1)o+=E(50,92,2,2,'#e8dcc0')+E(50,99,2,2,'#e8dcc0');
  o+=P('M42 58h16v14q-8 7-16 0Z',skin)+P('M42 62q8 8 16 0v5q-8 7-16 0Z',shade,'stroke="none" opacity=".6"')+E(28,48,4.500,6.500,skin)+E(72,48,4.500,6.500,skin)+L('M27 46q3 2 1 5M73 46q-3 2-1 5',shade,1.200)+P(n%2?'M28 42q0-24 22-24t22 24q0 26-22 30q-22-4-22-30Z':'M29 42q-1-24 21-24t21 24q2 18-9 25l-12 5-12-5q-11-7-9-25Z',skin)+P('M64 30q10 14 5 30q-4 8-14 11q10-12 9-41Z',shade,'stroke="none" opacity=".45"')+E(37,55,5,3,'#c2604a','stroke="none" opacity=".18"');
  o+=h===0?P('M27 42q-3-30 24-29q24 0 22 29q-4-8-7-14q-14 8-32 2q-4 4-7 12Z',hair):h===1||h===4?P('M28 42q2-28 27-27q18 3 17 27q-14-3-23-16q-7 11-21 16Z',hair):h===2?P('M27 52q-6-10 1-22q1 8 4 9q-4 4-5 13ZM73 52q6-10-1-22q-1 8-4 9q4 4 5 13Z',hair)+L('M40 21q10-5 20 0',hair,1.200)+E(44,26,7,3,'#fff','stroke="none" opacity=".25"'):h===3?E(50,15,12,10,hair)+P('M28 43q0-27 22-27t22 27q-8-14-22-15q-14 1-22 15Z',hair):P('M27 40q2-30 30-27q20 2 16 29q-3-11-14-16q-12 8-32 14Z',hair);
  o+=L('M34 22q8-7 20-6M58 19q8 3 11 12',  '#fff', 1.100).replace('stroke="#fff"','stroke="#fff" opacity=".22"');
  const ey=n%2?45:46;o+=E(40,ey,5,3.400,'#fbf6ea')+E(60,ey,5,3.400,'#fbf6ea')+E(40.500,ey,2.300,2.700,I,'stroke="none"')+E(59.500,ey,2.300,2.700,I,'stroke="none"')+E(41.300,ey-1,.8,.8,'#fff','stroke="none"')+E(60.300,ey-1,.8,.8,'#fff','stroke="none"')+L(['M34 39q6-4 12-1M54 38q6-3 12 1','M34 40l12-3M54 37l12 3','M34 37q6-1 12 2M54 39q6-3 12-2'][n%3],c===3?'#8a847a':hair,2.800)+L('M50 46q1 7-3 10q3 2 6 0',shade,1.700)+P('M43 63q3.500-3 7-1q3.500-2 7 1q-7 7-14 0Z',x===5||h===3||h===4?'#a8463c':'#a8655a','stroke-width=".8"')+L('M43 63q7 2 14 0','#5a241e',1);
  if(x===2||x===4)o+=P('M29 52q2 32 21 32t21-32q-5 14-12 9q-9-6-18 0q-7 5-12-9Z',hair)+L('M40 70l3 8M50 74v8M60 70l-3 8','#0006',1)+L('M43 64q7 3 14 0','#5a241e',1.600);
  if(x===3)o+=P('M36 61q8-9 14-4q6-5 14 4q-8 1-14-2q-6 3-14 2Z',hair);
  if(x===1||x===4)o+=L('M31 46a9 8 0 1 0 18 0a9 8 0 1 0-18 0M51 46a9 8 0 1 0 18 0a9 8 0 1 0-18 0M49 45q1-2 2 0M31 44l-5-3M69 44l5-3','#24170d',1.800)+L('M34 43l5-3M54 43l5-3','#fff',1.200);
  if(x===5)o+=E(28,58,3,4,'#e6c66a')+E(72,58,3,4,'#e6c66a');
  if(s%2&&(x===0||x===3))o+=L('M40 29q10-3 20 0M36 54q-2 5 1 8M64 54q2 5-1 8',shade,1);
  if(mood===1)o+=P('M75 28q7 10 0 13q-7-3 0-13Z','#8fc4e8')+P('M22 34q4 6 0 8q-4-2 0-8Z','#8fc4e8');
  if(mood===2)o+=L('M34 36l13 6M66 36l-13 6',I,3)+L('M42 66q8-6 16 0','#5a241e',2.600)+E(34,57,6,3,'#c2463c','stroke="none" opacity=".5"')+E(66,57,6,3,'#c2463c','stroke="none" opacity=".5"');
  return `<svg viewBox="0 0 100 100"><g stroke="${I}" stroke-width="1.300" stroke-linejoin="round" stroke-linecap="round" filter="url(#wob2)">${o}</g>${R(0,0,100,100,'url(#stip)')}</svg>`}};
window.Art=art;
})();
