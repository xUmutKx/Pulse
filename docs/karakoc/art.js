/* Kara Koç: everything is cut out of paper here. The palette is ink, purple, red and bone, and nothing else but fire. */
const C={ink:'#170a1e',ink2:'#24102f',pl:'#3a1a49',pu:'#5b2a72',vi:'#8846a0',li:'#c08fce',lp:'#e3c8e6',wine:'#5e1226',red:'#c3202f',cor:'#ee5a44',bone:'#f3e6ca',bs:'#d9c39d',bd:'#a98f78',fire:'#ffb347',fl:'#ffe08a'};
const ART=(()=>{
  const rng=s=>()=>(s=s*48271%2147483647)/2147483647;
  const p2=d=>d instanceof Path2D?d:new Path2D(d);
  const mix=(a,b,k)=>{const h=s=>[1,3,5].map(i=>parseInt(s.slice(i,i+2),16)),x=h(a),y=h(b);return'#'+x.map((v,i)=>Math.round(v+(y[i]-v)*k).toString(16).padStart(2,'0')).join('')};
  /** One cut piece: thick ink edge, a lit upper rim, a dark lower rim, and a cast shadow on whatever lies below it. */
  function pc(x,d,fill,o){o=o||{};const p=p2(d),ow=o.ow===undefined?4:o.ow;x.save();x.lineJoin='round';x.lineCap='round';
    if(o.cast!==0){x.save();x.shadowColor='rgba(16,4,26,.55)';x.shadowBlur=(o.cast||5)*1.2;x.shadowOffsetX=(o.cast||5)*.5;x.shadowOffsetY=(o.cast||5)*.8;x.fillStyle=fill;if(o.in){x.clip(p2(o.in))}x.fill(p);x.restore()}
    if(o.in)x.clip(p2(o.in));
    if(ow){x.strokeStyle=o.line||C.ink;x.lineWidth=ow*2;x.stroke(p)}
    x.fillStyle=fill;x.fill(p);x.clip(p);
    const b=o.box||[0,0,120,120],g=x.createLinearGradient(b[0],b[1],b[0]+b[2]*.45,b[1]+b[3]);g.addColorStop(0,'rgba(255,240,214,.20)');g.addColorStop(.45,'rgba(255,240,214,0)');g.addColorStop(1,'rgba(38,6,52,'+(o.dk===undefined?.34:o.dk)+')');x.fillStyle=g;x.fillRect(b[0]-20,b[1]-20,b[2]+40,b[3]+40);
    if(o.draw)o.draw(x);
    if(o.rim!==0){const w=o.rw||2.6;x.save();x.translate(w*.55,w*.8);x.lineWidth=w;x.strokeStyle='rgba(255,244,222,'+(o.rim||.42)+')';x.stroke(p);x.restore();x.save();x.translate(-w*.7,-w*1.1);x.lineWidth=w*1.5;x.strokeStyle='rgba(30,6,44,.30)';x.stroke(p);x.restore()}
    x.restore()}
  const el=(x,y,a,b,r)=>{const p=new Path2D();p.ellipse(x,y,a,b===undefined?a:b,r||0,0,7);return p};
  const poly=a=>{const p=new Path2D();a.forEach((q,i)=>i?p.lineTo(q[0],q[1]):p.moveTo(q[0],q[1]));p.closePath();return p};
  /** Bumpy wool edge round an ellipse. */
  const wool=(cx,cy,a,b,n,k,ph)=>{const p=new Path2D();for(let i=0;i<=n;i++){const t=(ph||0)+i/n*6.2832,X=cx+Math.cos(t)*a,Y=cy+Math.sin(t)*b;if(!i)p.moveTo(X,Y);else{const m=t-3.1416/n;p.quadraticCurveTo(cx+Math.cos(m)*a*(1+k),cy+Math.sin(m)*b*(1+k),X,Y)}}p.closePath();return p};
  const star=(cx,cy,r1,r2,n,ph)=>{const p=new Path2D();for(let i=0;i<n*2;i++){const t=(ph||0)+i/n*3.1416,r=i&1?r2:r1;p[i?'lineTo':'moveTo'](cx+Math.sin(t)*r,cy-Math.cos(t)*r)}p.closePath();return p};
  const ln=(x,d,c,w,o)=>{x.save();x.lineCap=o&&o.cap||'round';x.lineJoin='round';x.strokeStyle=c;x.lineWidth=w;if(o&&o.dash)x.setLineDash(o.dash);x.stroke(p2(d));x.restore()};
  const fi=(x,d,c)=>{x.fillStyle=c;x.fill(p2(d))};
  /** The ram's horn motif of the old rugs, w wide. */
  function motif(x,cx,cy,w,c,lw){x.save();x.translate(cx,cy);x.scale(w/40,w/40);x.strokeStyle=c;x.lineWidth=lw||4;x.lineCap='butt';x.lineJoin='miter';x.stroke(new Path2D('M0 14V-4C0 -14 -16 -16 -17 -5C-17 2 -8 3 -8 -3M0 -4C0 -14 16 -16 17 -5C17 2 8 3 8 -3'));x.fillStyle=c;x.fill(new Path2D('M0 10L5 15L0 20L-5 15Z'));x.restore()}
  const band=(x,x0,x1,y,h,bg,fg,n)=>{x.fillStyle=bg;x.fillRect(x0,y,x1-x0,h);const w=(x1-x0)/n;x.fillStyle=fg;for(let i=0;i<n;i++){const c=x0+w*(i+.5);x.beginPath();x.moveTo(c-w*.42,y+h);x.lineTo(c,y+h*.18);x.lineTo(c+w*.42,y+h);x.fill()}};
  const D=[];const def=(n,w,h,ax,ay,f,s)=>D.push({n,w,h,ax,ay,f,s:s||1.25});
  const take=()=>D.splice(0);

  // ------------------------------------------------------------ the black ram
  def('pLeg',26,46,13,5,x=>{pc(x,'M6 3H20L19 33H7Z',C.ink2,{ow:3,box:[0,0,26,40]});pc(x,'M5 31H20L23 42H4Z',C.bs,{ow:3,box:[0,28,26,16]});ln(x,'M13 35V42',C.ink,2)});
  def('pArm',28,52,14,7,x=>{pc(x,'M8 5Q14 1 20 5L23 34Q14 40 5 34Z','#33173f',{ow:3,box:[0,0,28,40]});pc(x,'M4 31H24V38H4Z',C.red,{ow:2.5,box:[0,30,28,10]});pc(x,'M8 38H20L20 47Q14 51 8 47Z',C.ink2,{ow:3})});
  def('pBody',96,92,48,86,x=>{
    pc(x,'M30 12Q48 2 66 12L82 78Q66 88 48 84Q30 88 14 78Z','#2b1337',{box:[10,0,80,90],draw:x=>{for(let i=0;i<5;i++)ln(x,`M${30+i*9} 22Q${26+i*11} 50 ${18+i*15} 86`,'rgba(136,70,160,.35)',2)}});
    pc(x,'M41 14H55L60 82Q48 88 36 82Z',C.red,{ow:3,box:[36,10,24,76],draw:x=>{motif(x,48,40,17,C.bone,4);motif(x,48,63,17,C.bone,4);}});
    ln(x,'M16 76Q30 86 48 81Q66 86 80 76',C.bone,2.5,{dash:[5,4]});
  });
  def('pCape',120,104,60,10,x=>{pc(x,'M38 8Q60 0 82 8L108 88L96 82L88 97L74 86L60 100L46 86L32 97L24 82L12 88Z',C.wine,{box:[10,0,100,100],draw:x=>{for(let i=0;i<6;i++)ln(x,`M${44+i*7} 8L${20+i*16} 100`,'rgba(20,4,26,.35)',3);ln(x,'M24 72L34 84L46 74L60 87L74 74L86 84L96 72',C.cor,3)}})});
  def('pScarf',74,40,37,14,x=>{pc(x,'M8 12Q37 -4 66 12Q70 24 60 28Q37 36 14 28Q4 24 8 12Z',C.red,{box:[4,0,66,34],draw:x=>{ln(x,'M12 20Q37 30 62 20','rgba(23,10,30,.4)',3);ln(x,'M20 8Q37 20 54 8','rgba(255,200,170,.35)',2)}})});
  def('pBell',30,36,15,3,x=>{ln(x,'M15 1V8',C.ink,5);pc(x,'M9 9Q15 3 21 9L25 25H5Z',C.bone,{ow:3,box:[4,4,22,24]});pc(x,'M3 24H27V30H3Z',C.bs,{ow:3});fi(x,'M12 16H18V21H12Z',C.ink)});
  const horn=(x,f)=>{x.save();if(f){x.translate(150,0);x.scale(-1,1)}
    pc(x,'M58 40C40 14 6 20 6 54C6 86 42 92 46 66C48 52 30 48 28 60C27 66 33 68 35 64C34 74 18 70 19 55C20 38 42 38 50 56L62 58Z',C.bone,{ow:4.5,box:[4,14,60,76],draw:x=>{for(const l of['M44 28L52 46','M30 21L36 41','M15 27L25 45','M5 45L22 53','M6 64L21 61','M16 80L25 68','M34 85L34 71'])ln(x,l,C.bd,3.4)}});x.restore()};
  def('pHead',150,122,75,104,x=>{
    // ears
    for(const s of[0,1]){x.save();if(s){x.translate(150,0);x.scale(-1,1)}pc(x,'M50 62Q26 62 20 78Q36 88 54 76Z',C.ink2,{ow:4,box:[18,60,40,28],draw:x=>ln(x,'M50 70Q36 70 27 77',C.red,5)});x.restore()}
    // wool
    pc(x,wool(75,50,33,25,11,.2,.3),'#2f1540',{box:[40,20,70,60]});
    horn(x,0);horn(x,1);
    // face: long, soft muzzle
    pc(x,'M53 54Q56 38 77 38Q100 38 100 58Q100 74 95 88Q90 104 77 104Q63 104 58 88Q52 72 53 54Z','#241030',{box:[52,36,50,70],rim:.3});
    fi(x,'M66 96Q77 104 89 96Q86 90 77 90Q69 90 66 96Z','#4b2160');ln(x,'M72 94L74 97M83 94L81 97',C.ink,2.5);
    pc(x,wool(77,38,17,9,7,.35,.1),'#3b1b4c',{ow:3,box:[60,28,34,20]});
    motif(x,77,53,11,C.red,5);
  },1.35);
  // eyes: holes in the paper with a lamp behind
  const eyes=(n,f,w,h)=>def(n,w||46,h||24,(w||46)/2,(h||24)/2,f,1.5);
  eyes('pEye',x=>{for(const s of[10,36]){pc(x,el(s,12,7.5,9),C.bone,{ow:2,cast:0});fi(x,el(s+1,12,4.2,6),C.red);fi(x,'M'+(s-.5)+' 7H'+(s+2.5)+'V17H'+(s-.5)+'Z',C.ink)}});
  eyes('pEyeR',x=>{for(const s of[10,36]){pc(x,s<20?'M2 7L18 13Q16 21 9 20Q3 18 2 7Z':'M44 7L28 13Q30 21 37 20Q43 18 44 7Z',C.red,{ow:2,cast:0});fi(x,el(s+(s<20?1:-1),15,1.8,4),C.fl)}});
  eyes('pEyeK',x=>{for(const s of[10,36]){pc(x,el(s,12,8,9.5),C.bone,{ow:2,cast:0});fi(x,el(s+1,13,5.2,7),C.pu);fi(x,el(s+1,14,2.6,4.6),C.ink);fi(x,el(s+3,9,2.2),C.bone)}});
  eyes('eShut',x=>{for(const s of[10,36])ln(x,`M${s-7} 11Q${s} 17 ${s+7} 11`,C.ink,3.6)});
  eyes('eShutP',x=>{for(const s of[10,36])ln(x,`M${s-7} 11Q${s} 17 ${s+7} 11`,C.bone,3)});
  eyes('eHole',x=>{for(const s of[10,36]){fi(x,el(s,12,6,8),C.ink);fi(x,el(s+2,8.5,2,2.5),C.bone);fi(x,el(s-1.6,15.5,1.2),C.li)}});
  eyes('eHappy',x=>{for(const s of[10,36])ln(x,`M${s-7} 15Q${s} 5 ${s+7} 15`,C.ink,4)});
  eyes('eTired',x=>{for(const s of[10,36]){fi(x,el(s,13,6,7),C.ink);x.fillStyle=C.bd;x.fillRect(s-8,3,16,9);ln(x,`M${s-7} 12H${s+7}`,C.ink,3);ln(x,`M${s-5} 22Q${s} 24 ${s+5} 22`,C.vi,2)}});
  eyes('eAngry',x=>{for(const s of[10,36]){fi(x,el(s,13,5.6,7),C.ink);fi(x,el(s,14,1.8),C.cor);ln(x,s<20?'M2 3L17 9':'M44 3L29 9',C.ink,4.5)}});
  eyes('eSpell',x=>{for(const s of[10,36]){fi(x,el(s,12,8.5,9.5),C.ink);ln(x,el(s,12,5.4,6.4),C.red,2);fi(x,el(s,12,2),C.bone)}});
  eyes('eCross',x=>{for(const s of[10,36])ln(x,`M${s-5} 7L${s+5} 17M${s+5} 7L${s-5} 17`,C.ink,3.8)});
  // ------------------------------------------------------------ followers
  def('fLeg',22,34,11,4,x=>{pc(x,'M5 3H17L16 22H6Z',C.pl,{ow:2.8,box:[0,0,22,26]});pc(x,'M4 20H16Q21 23 20 30H3Z',C.bs,{ow:2.8,box:[0,18,22,14]})});
  def('fArm',24,42,12,6,x=>{pc(x,'M7 4Q12 1 17 4L20 28Q12 33 4 28Z',C.bone,{ow:3,box:[0,0,24,32]});pc(x,'M7 28H17Q19 38 12 38Q5 38 7 28Z',C.bs,{ow:2.8})});
  def('fRobe',84,74,42,68,x=>{pc(x,'M27 9Q42 1 57 9L73 60Q58 70 42 66Q26 70 11 60Z',C.bone,{box:[10,0,64,72],draw:x=>{for(let i=0;i<4;i++)ln(x,`M${32+i*7} 16Q${28+i*9} 40 ${20+i*15} 68`,'rgba(60,20,70,.22)',2)}});
    x.save();x.clip(p2('M27 9Q42 1 57 9L73 60Q58 70 42 66Q26 70 11 60Z'));ln(x,'M11 52Q27 62 42 58Q58 62 73 52','rgba(23,10,30,.75)',9);ln(x,'M11 52Q27 62 42 58Q58 62 73 52',C.bone,2.6,{dash:[4,5]});x.restore()});
  def('fSash',60,54,30,6,x=>{pc(x,'M8 4H20L32 34L26 50L16 42Z',C.red,{ow:3,box:[8,2,26,50]})});
  def('fCollar',66,26,33,12,x=>{pc(x,'M6 6L16 14L24 6L33 17L42 6L50 14L60 6Q58 22 33 23Q8 22 6 6Z',C.red,{ow:3,box:[4,2,58,22]})});
  const H=(n,f)=>def('h_'+n,120,130,60,110,f,1.25);
  const face=(x,d,c)=>pc(x,d,c||C.bone,{box:[24,40,74,72]});
  const FACE='M28 74Q28 46 61 46Q94 46 94 75Q94 108 61 108Q28 108 28 74Z';
  const cheeks=x=>{x.globalAlpha=.5;fi(x,el(38,90,6,4),C.cor);fi(x,el(86,90,6,4),C.cor);x.globalAlpha=1};
  const nose=(x,y,w)=>{fi(x,`M${62-w} ${y}H${62+w}L62 ${y+w*1.1}Z`,C.ink);ln(x,`M62 ${y+w}V${y+w+4}M56 ${y+w+7}Q62 ${y+w+1} 68 ${y+w+7}`,C.ink,2.4)};
  const both=(x,f)=>{f(x);x.save();x.translate(122,0);x.scale(-1,1);f(x);x.restore()};
  H('sheep',x=>{both(x,x=>pc(x,'M34 74Q12 68 6 84Q20 96 36 86Z',C.bs,{box:[4,66,34,28]}));pc(x,wool(61,64,40,33,13,.2,.1),C.bone,{box:[16,24,90,80]});pc(x,'M38 74Q38 56 62 56Q86 56 86 76Q86 106 62 106Q38 106 38 74Z',C.bs,{box:[36,54,52,54]});pc(x,wool(61,51,22,11,8,.3,.2),C.bone,{ow:3,box:[36,38,50,24]});nose(x,92,5)});
  H('goat',x=>{both(x,x=>{pc(x,'M44 50Q40 26 20 10Q24 34 32 56Z',C.bs,{box:[18,8,28,50],draw:x=>{for(let i=0;i<4;i++)ln(x,`M${22+i*4} ${28+i*8}L${36+i*3} ${20+i*9}`,C.bd,3)}});pc(x,'M34 68Q14 62 4 72Q16 84 34 80Z',C.bs,{box:[2,62,34,22]})});face(x,'M32 70Q34 46 61 46Q90 46 91 70Q90 94 78 106Q62 114 46 106Q33 94 32 70Z');pc(x,'M52 104Q62 110 72 104L64 127Z',C.bone,{ow:3,box:[50,102,24,26]});fi(x,'M55 48L62 74L69 48Z',C.bs);nose(x,90,6)});
  H('hare',x=>{both(x,x=>pc(x,'M42 56Q22 34 30 5Q50 8 57 50Z',C.bone,{box:[24,4,34,52],draw:x=>fi(x,'M45 46Q32 32 34 16Q46 22 51 44Z',C.cor)}));face(x,FACE);cheeks(x);nose(x,86,4);fi(x,'M57 98H67V104H57Z',C.bone);ln(x,'M57 97V104H67V97M62 98V104',C.ink,1.8)});
  H('fox',x=>{both(x,x=>pc(x,'M30 66L24 20L56 46Z',C.bone,{box:[22,18,36,50],draw:x=>fi(x,'M34 52L30 31L47 46Z',C.pl)}));face(x,'M22 74Q30 46 61 46Q94 46 100 74Q90 92 62 112Q34 92 22 74Z');fi(x,'M27 76Q46 80 62 106Q78 80 96 76Q86 92 62 109Q38 92 27 76Z','#fff6e4');ln(x,'M27 76Q46 80 62 104Q78 80 96 76','rgba(90,42,114,.35)',2);fi(x,el(62,103,5.5,4.5),C.ink)});
  H('hog',x=>{pc(x,(()=>{const p=new Path2D();for(let i=0;i<=26;i++){const t=2.75+i/26*3.94,r=i&1?40:57;p[i?'lineTo':'moveTo'](61+Math.cos(t)*r,72+Math.sin(t)*r*.98)}p.closePath();return p})(),C.pu,{box:[4,14,114,80],draw:x=>{for(let i=0;i<12;i++){const t=3+i/11*3.4;ln(x,`M${61+Math.cos(t)*34} ${72+Math.sin(t)*34}L${61+Math.cos(t)*48} ${72+Math.sin(t)*48}`,C.lp,3)}}});both(x,x=>pc(x,el(36,62,9,10),C.bs,{ow:3}));face(x,'M32 76Q34 54 61 54Q90 54 91 76Q88 98 62 108Q35 98 32 76Z');cheeks(x);fi(x,el(62,98,6.5,5.5),C.ink);fi(x,el(60,96,2),C.lp)});
  H('bear',x=>{both(x,x=>pc(x,el(32,48,14),C.bone,{box:[16,32,30,30],draw:x=>fi(x,el(32,50,7),C.li)}));face(x,'M24 74Q24 42 61 42Q98 42 98 76Q98 109 61 109Q24 109 24 74Z');fi(x,el(62,94,17,12.5),'#fff3dc');fi(x,el(62,87,7,5),C.ink);ln(x,'M62 91V97M54 99Q62 105 70 99',C.ink,2.4)});
  H('cat',x=>{both(x,x=>pc(x,'M29 68L26 26L58 48Z',C.bone,{box:[24,24,36,44],draw:x=>fi(x,'M35 54L33 36L48 47Z',C.cor)}));face(x,FACE);fi(x,'M56 47H67L62 64Z',C.bd);fi(x,'M43 49L50 47L50 58ZM74 47L81 49L74 58Z',C.bd);nose(x,87,4.6);ln(x,'M34 88L12 84M34 94L14 97M90 88L112 84M90 94L110 97',C.ink,1.8)});
  H('owl',x=>{both(x,x=>pc(x,'M30 60Q18 36 20 22Q38 28 54 46Z',C.bs,{box:[18,20,38,40]}));face(x,'M24 72Q26 42 61 42Q98 42 99 72Q99 108 61 110Q24 108 24 72Z',C.bs);both(x,x=>{fi(x,el(48,76,18,20),C.bone);ln(x,el(48,76,18,20),C.bd,2)});pc(x,'M55 84H69L62 100Z',C.cor,{ow:2.6,box:[54,82,16,18]});for(let i=0;i<4;i++)ln(x,`M${50+i*8} 50L${52+i*7} 57`,C.bd,2.6)});
  H('crow',x=>{pc(x,'M52 46Q46 28 36 22Q58 18 70 40Q74 26 70 18Q86 26 82 46Z',C.bs,{box:[34,16,50,32]});face(x,FACE,C.bs);pc(x,'M50 84Q62 76 76 84Q92 92 98 104Q76 102 62 104Q52 98 50 84Z',C.pl,{ow:3.4,box:[48,78,52,28],draw:x=>ln(x,'M54 93Q74 91 95 103',C.li,2)});});
  H('badger',x=>{both(x,x=>pc(x,el(33,52,10,11),C.pl,{box:[22,40,24,24]}));face(x,'M26 76Q26 46 61 46Q96 46 96 76Q92 98 72 110Q62 113 52 110Q30 98 26 76Z');both(x,x=>fi(x,'M38 49Q50 62 54 98Q40 92 32 70Q32 56 38 49Z',C.pl));fi(x,el(62,101,7,5.5),C.ink)});
  H('deer',x=>{both(x,x=>{pc(x,'M46 52L40 34L22 26L18 8L28 20L36 24L32 4L44 22L54 48Z',C.bs,{ow:3.6,box:[16,2,40,50]});pc(x,'M36 70Q16 60 8 66Q14 82 34 82Z',C.bone,{box:[6,58,32,26],draw:x=>ln(x,'M32 76Q20 70 14 69',C.cor,4)})});face(x,'M34 70Q36 48 61 48Q88 48 89 70Q88 92 76 106Q62 114 48 106Q35 92 34 70Z');for(const q of[[52,58],[62,54],[72,58]])fi(x,el(q[0],q[1],2.6),C.bd);fi(x,el(62,99,8,6),C.ink)});
  H('mole',x=>{face(x,'M26 78Q26 44 61 44Q96 44 96 78Q96 109 61 109Q26 109 26 78Z',C.bs);pc(x,'M50 88Q62 78 74 88Q78 98 62 102Q46 98 50 88Z',C.cor,{ow:3,box:[48,80,30,22]});fi(x,el(57,92,2.2),C.ink);fi(x,el(67,92,2.2),C.ink);both(x,x=>ln(x,'M42 94L28 92M43 98L30 101',C.ink,1.8));ln(x,'M52 48Q58 38 54 32M62 46Q64 36 70 32',C.ink,3)});
  // accessories by rank and state
  def('aCap',70,40,35,34,x=>{pc(x,'M8 30Q10 6 36 4Q60 6 62 30Q36 38 8 30Z',C.red,{ow:3.4,box:[6,2,58,34]});ln(x,'M12 28Q36 35 58 28',C.bone,3,{dash:[5,4]});pc(x,el(36,5,4),C.bone,{ow:2.6})});
  def('aHood',96,70,48,62,x=>{pc(x,'M8 62Q2 8 48 5Q94 8 88 62Q84 30 48 26Q12 30 8 62Z',C.pu,{ow:3.6,box:[4,2,88,62],draw:x=>ln(x,'M12 48Q18 22 48 18Q78 22 84 48',C.bone,2.4,{dash:[5,5]})})});
  def('aCrown',60,38,30,34,x=>{pc(x,'M6 32L3 8L17 20L30 3L43 20L57 8L54 32Z',C.bone,{ow:3.4,box:[2,2,56,32]});fi(x,'M30 14L35 22L30 30L25 22Z',C.red)});
  def('aCrook',40,130,20,64,x=>{ln(x,'M20 126V30Q20 6 8 10Q0 16 8 24',C.ink,11);ln(x,'M20 126V30Q20 6 8 10Q0 16 8 24',C.bs,5)});
  def('tAxe',44,64,10,52,x=>{ln(x,'M10 60L18 8',C.ink,9);ln(x,'M10 60L18 8',C.bs,4);pc(x,'M14 6Q34 2 40 16Q34 26 14 24Z',C.lp,{ow:3,box:[12,2,30,24]})});
  def('tHoe',44,64,10,52,x=>{ln(x,'M10 60L18 8',C.ink,9);ln(x,'M10 60L18 8',C.bs,4);pc(x,'M12 4L38 10L36 18L14 14Z',C.lp,{ow:3})});
  def('tBroom',40,70,12,52,x=>{ln(x,'M12 62L18 34',C.ink,8);ln(x,'M12 62L18 34',C.bs,4);pc(x,'M12 32L26 34L36 6L22 10L14 4L8 12Z',C.fire,{ow:3})});
  def('tSpoon',36,64,10,52,x=>{ln(x,'M10 60L18 20',C.ink,8);ln(x,'M10 60L18 20',C.bs,4);pc(x,el(20,12,9,11),C.bs,{ow:3})});
  // ------------------------------------------------------------ the gate keeper, the rag man
  def('tosBody',150,120,70,112,x=>{pc(x,'M36 86H54V110H34ZM92 86H112V110H90Z',C.bs,{box:[30,84,84,28]});pc(x,'M12 88Q10 26 70 18Q130 26 132 88Q72 104 12 88Z',C.pu,{ow:5,box:[10,16,124,84],draw:x=>{for(const q of[[70,50,20],[38,64,14],[102,64,14]]){x.save();x.translate(q[0],q[1]);ln(x,poly([0,1,2,3,4,5].map(i=>[Math.cos(i*1.047)*q[2],Math.sin(i*1.047)*q[2]])),C.lp,3.4);motif(x,0,-2,q[2]*1.1,C.red,5);x.restore()}ln(x,'M12 82Q72 98 132 82',C.bone,4)}});});
  def('tosHead',90,84,22,66,x=>{pc(x,'M10 74Q14 48 26 34Q38 10 62 14Q84 20 82 42Q78 58 54 56Q44 62 40 78Z',C.bone,{box:[8,12,76,66],draw:x=>{for(let i=0;i<4;i++)ln(x,`M${16+i*3} ${66-i*8}Q${26+i*2} ${70-i*8} ${38+i} ${66-i*8}`,C.bd,2)}});fi(x,el(66,30,4.5,5.5),C.ink);fi(x,el(68,28,1.6),C.bone);ln(x,'M56 21Q64 16 74 22',C.ink,4);ln(x,'M60 46Q72 46 81 40',C.ink,2.6);pc(x,'M48 34Q58 28 58 38Q56 44 48 42Z',C.bone,{ow:2,cast:0});pc(x,'M30 22Q36 2 58 4Q72 8 72 18Q50 12 30 22Z',C.red,{ow:3.4,box:[28,2,46,20]})});
  def('magpie',120,164,58,156,x=>{x.translate(0,14);ln(x,'M48 118V140M66 118V140M40 141H54M58 141H74',C.ink,5);pc(x,'M20 70L4 124L36 104Z',C.pl,{box:[4,68,34,58]});pc(x,'M28 60Q34 34 60 34Q88 38 88 76Q86 118 56 122Q26 118 28 60Z',C.bone,{box:[26,32,64,92]});pc(x,'M60 40Q92 48 86 104Q62 100 56 62Z',C.pl,{box:[54,38,36,66],draw:x=>{ln(x,'M66 58L82 96M74 56L86 84',C.vi,4)}});pc(x,'M34 38Q32 8 60 8Q84 12 82 38Q58 50 34 38Z',C.ink2,{box:[32,6,52,38]});pc(x,'M78 22L112 34L78 36Z',C.bs,{ow:3.4,box:[76,20,36,18]});pc(x,el(64,25,6.5,7),C.bone,{ow:2,cast:0});fi(x,el(66,25,3,4),C.red);pc(x,'M26 12L92 4L88 12L78 13L74 -6L42 -2L44 16L28 20Z',C.red,{ow:3.4,box:[24,-6,68,24]})});
  def('sack',100,90,50,84,x=>{pc(x,'M36 22Q8 40 12 72Q18 86 50 84Q84 86 88 70Q90 38 62 22Z',C.bd,{box:[8,20,84,66],draw:x=>{x.save();x.translate(56,58);x.rotate(.2);x.fillStyle=C.red;x.fillRect(-12,-11,24,22);ln(x,'M-12 -11H12V11H-12Z',C.bone,2,{dash:[3,3]});x.restore()}});pc(x,'M34 6L44 22H58L68 4L52 12Z',C.bs,{ow:3.4,box:[32,2,38,20]});ln(x,'M34 23H64',C.red,6)});
  // ------------------------------------------------------------ weapons (anchor in the grip, pointing up)
  const W=(n,w,h,ax,ay,f)=>def('w_'+n,w,h,ax,ay,f,1.25);
  W('makas',60,124,30,100,x=>{pc(x,'M27 78L14 10L24 4L36 76Z',C.lp,{ow:3.6,box:[12,2,26,78]});pc(x,'M33 78L46 10L36 4L24 76Z',C.bone,{ow:3.6,box:[22,2,26,78]});fi(x,el(30,74,4),C.ink);for(const s of[16,44])ln(x,el(s,100,10,14),C.ink,11),ln(x,el(s,100,10,14),C.red,5);ln(x,'M27 80L20 90M33 80L40 90',C.ink,9)});
  W('degnek',60,170,30,120,x=>{ln(x,'M30 164V40Q30 8 14 12Q4 20 14 34',C.ink,14);ln(x,'M30 164V40Q30 8 14 12Q4 20 14 34',C.bs,7);ln(x,'M30 60V90',C.red,8,{dash:[4,4],cap:'butt'});pc(x,'M30 164L24 150H36Z',C.lp,{ow:3})});
  W('tokmak',96,140,48,112,x=>{ln(x,'M48 134V40',C.ink,16);ln(x,'M48 134V40',C.bd,8);pc(x,'M8 10L88 4L92 48L6 52Z',C.bone,{ow:5,box:[4,2,90,52],draw:x=>{motif(x,49,28,28,C.pu,4);ln(x,'M16 8L15 52M81 4L84 50',C.bd,4)}});});
  W('orak',90,120,20,100,x=>{ln(x,'M20 114V66',C.ink,14);ln(x,'M20 114V66',C.red,7);pc(x,'M14 66Q10 14 52 6Q80 8 86 40Q66 20 46 28Q28 36 28 66Z',C.bone,{ow:4,box:[10,4,76,64]})});
  W('igne',44,130,22,104,x=>{for(const s of[14,30]){pc(x,`M${s-4} 90L${s} 4L${s+4} 90Z`,C.lp,{ow:3.2,box:[s-6,2,12,90]});}pc(x,'M8 88H36V96H8Z',C.red,{ow:3});ln(x,'M22 96V124',C.ink,12);ln(x,'M22 98V122',C.bs,5)});
  W('yelpaze',200,116,100,104,x=>{for(let i=0;i<7;i++){x.save();x.translate(100,104);x.rotate(-1.05+i*.35);pc(x,'M-13 -88Q0 -98 13 -88L4 0H-4Z',i&1?C.red:C.bone,{ow:3.4,box:[-14,-96,28,96]});x.restore()}fi(x,el(100,102,6),C.ink)});
  def('slash',190,150,20,75,x=>{const g=x.createLinearGradient(0,0,190,0);g.addColorStop(0,'rgba(243,230,202,0)');g.addColorStop(.75,'rgba(243,230,202,.95)');g.addColorStop(1,'#fff');x.fillStyle=g;x.fill(new Path2D('M20 6Q188 -10 184 75Q180 150 40 146Q150 128 148 74Q146 22 20 6Z'));x.strokeStyle=C.red;x.lineWidth=4;x.stroke(new Path2D('M70 12Q172 14 170 75Q168 128 90 138'))},1);
  // ------------------------------------------------------------ small things
  def('blob',64,64,32,32,x=>{const g=x.createRadialGradient(32,32,2,32,32,31);g.addColorStop(0,'rgba(255,255,255,1)');g.addColorStop(.4,'rgba(255,255,255,.45)');g.addColorStop(1,'rgba(255,255,255,0)');x.fillStyle=g;x.fillRect(0,0,64,64)},1);
  def('bit1',18,18,9,9,x=>pc(x,'M3 4L15 2L13 15L5 13Z',C.bone,{ow:1.5,cast:0,box:[0,0,18,18]}),1);
  def('bit2',18,18,9,9,x=>pc(x,'M9 2L16 14L2 13Z',C.red,{ow:1.5,cast:0,box:[0,0,18,18]}),1);
  def('bit3',18,18,9,9,x=>pc(x,'M3 7L9 2L15 7L11 16H6Z',C.vi,{ow:1.5,cast:0,box:[0,0,18,18]}),1);
  def('leaf',22,14,11,7,x=>pc(x,'M2 8Q10 -1 20 6Q12 14 2 8Z',C.red,{ow:1.5,cast:0,box:[0,0,22,14]}),1);
  def('spark',26,26,13,13,x=>fi(x,star(13,13,12,3,4),'#fff'),1);
  def('flame',40,60,20,54,x=>{fi(x,'M20 2Q36 24 34 40Q32 56 20 56Q8 56 6 40Q6 28 14 20Q16 28 20 26Q22 14 20 2Z',C.cor);fi(x,'M20 22Q30 34 28 44Q26 54 20 54Q13 54 12 44Q12 36 17 32Q20 36 20 22Z',C.fire);fi(x,'M20 38Q25 44 24 49Q22 54 20 54Q16 53 16 48Q16 44 20 38Z',C.fl)});
  def('smoke',40,40,20,20,x=>pc(x,wool(20,20,13,13,7,.35),C.lp,{ow:2,cast:0,box:[0,0,40,40]}),1);
  def('ring',200,200,100,100,x=>{x.lineWidth=6;x.strokeStyle='#fff';x.stroke(el(100,100,94));x.globalAlpha=.3;x.fillStyle='#fff';x.fill(el(100,100,94));x.globalAlpha=1;x.setLineDash([16,12]);x.lineWidth=4;x.stroke(el(100,100,80))},.8);
  def('disc',200,200,100,100,x=>{x.fillStyle='#fff';x.fill(star(100,100,98,88,26))},.8);
  def('lane',200,60,0,30,x=>{const g=x.createLinearGradient(0,0,200,0);g.addColorStop(0,'rgba(255,255,255,.75)');g.addColorStop(1,'rgba(255,255,255,.2)');x.fillStyle=g;x.fillRect(0,6,200,48);x.fillStyle='#fff';for(let i=0;i<6;i++)x.fill(new Path2D(`M${14+i*32} 14L${32+i*32} 30L${14+i*32} 46H${20+i*32}L${38+i*32} 30L${20+i*32} 14Z`))},1);
  def('mark',50,64,25,60,x=>{pc(x,'M25 60L8 34Q2 6 25 4Q48 6 42 34Z',C.red,{ow:4,box:[4,2,42,58]});motif(x,25,20,22,C.bone,5)});
  def('bub',62,60,20,54,x=>{pc(x,'M20 56L22 44Q4 42 5 24Q8 5 32 5Q57 6 57 25Q56 44 32 45Z',C.bone,{ow:3.4,box:[4,4,54,50]})});
  const B=(n,f)=>def('b_'+n,40,40,20,20,f);
  B('ask',x=>{ln(x,'M20 8V23',C.red,7);fi(x,el(20,32,4),C.red)});
  B('zz',x=>{ln(x,'M8 22H18L8 34H18M22 8H32L22 20H32',C.pu,4)});
  B('hun',x=>{pc(x,'M7 18H33Q32 33 20 33Q8 33 7 18Z',C.red,{ow:2.6,cast:0});ln(x,'M15 13Q12 9 16 5M24 13Q21 9 25 5',C.pu,3)});
  B('sick',x=>{pc(x,'M20 5Q32 20 30 27Q28 35 20 35Q12 35 10 27Q9 20 20 5Z',C.vi,{ow:2.6,cast:0})});
  B('grr',x=>{ln(x,'M8 12L16 18L8 24M32 12L24 18L32 24M12 33H28',C.red,4.4)});
  B('hrt',x=>{pc(x,'M20 34L7 20Q3 8 13 7Q19 8 20 14Q22 7 29 7Q37 9 33 20Z',C.red,{ow:2.6,cast:0,box:[4,6,32,28]})});
  B('note',x=>{ln(x,'M14 30V10L28 6V26',C.pu,3.6);fi(x,el(11,30,5,4),C.pu);fi(x,el(25,26,5,4),C.pu)});
  B('up',x=>{pc(x,'M20 5L34 21H26V34H14V21H6Z',C.red,{ow:2.6,cast:0})});
  // drops and goods
  const T=(n,f)=>def('i_'+n,56,56,28,50,f,1.2);
  T('odun',x=>{for(const q of[[8,34],[24,36],[15,20]]){pc(x,`M${q[0]} ${q[1]}H${q[0]+22}V${q[1]+13}H${q[0]}Z`,C.bd,{ow:3,box:[q[0],q[1],24,14]});pc(x,el(q[0]+1,q[1]+6.5,5,7),C.bone,{ow:3,cast:0});ln(x,el(q[0]+1,q[1]+6.5,1.8,3),C.bd,1.6)}});
  T('tas',x=>{pc(x,'M6 46L12 24L28 14L46 26L50 46Z',C.li,{ow:3.4,box:[4,12,48,36],draw:x=>{fi(x,'M12 24L28 14L32 30L20 34Z',C.lp);fi(x,'M32 30L46 26L50 46H36Z',C.vi)}})});
  T('kemik',x=>{pc(x,'M16 40L36 18Q32 8 40 8Q46 9 45 14Q52 14 51 20Q48 26 41 23L22 45Q24 52 17 51Q11 50 12 45Q5 45 6 39Q9 34 16 40Z',C.bone,{ow:3.2,box:[4,6,48,46]})});
  T('bez',x=>{pc(x,'M8 18L44 12L48 40L12 48Z',C.red,{ow:3.2,box:[6,10,44,40]});ln(x,'M12 22L44 17M15 44L46 37',C.bone,2.4,{dash:[4,4]});motif(x,28,29,18,C.bone,4)});
  T('yemis',x=>{ln(x,'M30 8Q26 18 18 26M30 8Q36 18 38 28',C.ink,4);pc(x,el(17,34,11),C.red,{ow:3.2,box:[4,22,26,24]});pc(x,el(38,38,11),C.cor,{ow:3.2,box:[26,26,26,24]});pc(x,'M30 9Q42 2 50 10Q40 18 30 9Z',C.li,{ow:2.6})});
  T('kok',x=>{pc(x,'M14 18Q36 8 42 22Q42 40 24 52Q8 34 14 18Z',C.bs,{ow:3.2,box:[10,12,34,40],draw:x=>ln(x,'M16 28L26 26M22 38L32 34',C.bd,2.6)});ln(x,'M26 15L18 3M29 14L31 2M32 15L42 5',C.ink,7);ln(x,'M26 15L18 3M29 14L31 2M32 15L42 5',C.li,3)});
  T('mantar',x=>{pc(x,'M20 30H36L38 50H18Z',C.bone,{ow:3.2,box:[16,28,24,22]});pc(x,'M4 32Q8 8 28 8Q48 8 52 32Q28 40 4 32Z',C.pu,{ow:3.2,box:[2,6,52,30],draw:x=>{for(const q of[[16,22,4],[30,16,5],[41,25,3.5]])fi(x,el(...q),C.lp)}})});
  T('basak',x=>{ln(x,'M28 52V14',C.ink,6);ln(x,'M28 52V14',C.fire,2.5);for(let i=0;i<4;i++)for(const s of[-1,1])pc(x,el(28+s*8,18+i*8,4.4,7,s*.6),C.fire,{ow:2.4,cast:0,box:[14,8,28,40]});pc(x,el(28,9,4,7),C.fire,{ow:2.4,cast:0})});
  T('kalp',x=>{pc(x,'M28 48L8 27Q2 8 18 8Q26 10 28 18Q31 9 40 8Q54 10 48 27Z',C.red,{ow:3.6,box:[4,6,48,42]});ln(x,'M14 18Q15 14 20 14',C.bone,3)});
  T('kart',x=>{x.save();x.translate(28,28);x.rotate(.14);pc(x,'M-15 -22H15V22H-15Z',C.pu,{ow:3.4,box:[-16,-22,32,44]});ln(x,'M-11 -18H11V18H-11Z',C.bone,1.8);motif(x,0,-2,20,C.red,5);x.restore()});
  T('zil',x=>{ln(x,'M28 4V12',C.ink,6);pc(x,'M18 14Q28 4 38 14L44 38H12Z',C.fire,{ow:3.4,box:[10,8,36,34]});pc(x,'M8 38H48V46H8Z',C.fl,{ow:3.2});fi(x,el(28,50,4),C.ink)});
  def('pellet',34,18,17,11,x=>{for(const q of[[8,11],[16,6],[24,11],[16,13]])pc(x,el(q[0],q[1],4.6,3.8),C.pl,{ow:2,cast:0,box:[0,0,34,18]})});
  def('mess2',50,30,25,16,x=>{pc(x,wool(25,16,17,9,8,.3),C.vi,{ow:2,cast:0,box:[0,0,50,30]});fi(x,el(20,13,3,2),C.lp);fi(x,el(31,17,2,1.4),C.lp)});
  def('grass',44,34,22,32,x=>{pc(x,'M4 32L8 12L15 26L19 3L26 26L33 9L34 27L41 18L40 32Z','#ffffff',{ow:2.4,box:[2,2,40,32],cast:0,dk:.4})},1);
  def('flower',28,44,14,42,x=>{ln(x,'M14 42Q12 28 14 16',C.ink,4);ln(x,'M14 42Q12 28 14 16',C.li,1.8);pc(x,star(14,11,10,5,6),C.red,{ow:2,cast:0});fi(x,el(14,11,3),C.bone)},1);
  // bullets
  def('bSeed',30,30,15,15,x=>{pc(x,star(15,15,13,8,8),C.red,{ow:2.6,cast:0,box:[0,0,30,30]});fi(x,el(15,15,3.6),C.fl)});
  def('bOrb',30,30,15,15,x=>{pc(x,el(15,15,10),C.li,{ow:3,cast:0,box:[0,0,30,30]});fi(x,el(15,15,4.5),C.ink);fi(x,el(13,12,2.6),'#fff')});
  def('bBone',34,16,17,8,x=>{pc(x,'M7 5L26 5Q29 0 32 4Q34 8 32 12Q29 16 26 11L7 11Q4 16 1 12Q-1 8 1 4Q4 0 7 5Z',C.bone,{ow:2.4,cast:0,box:[0,0,34,16]})});
  def('bEmb',30,30,15,15,x=>{pc(x,star(15,15,13,7,5),C.fire,{ow:2.6,cast:0,line:C.wine,box:[0,0,30,30]});fi(x,el(15,15,4),'#fff')});
  def('bInk',40,26,24,13,x=>{pc(x,'M2 13Q14 2 26 3Q38 5 38 13Q38 22 26 23Q14 24 2 13Z',C.pu,{ow:2.6,cast:0,box:[0,0,40,26]});fi(x,el(28,10,4,3),C.lp)});
  def('bCrow',56,40,28,20,x=>{pc(x,'M2 22Q14 12 22 16Q20 4 34 2Q32 12 36 15Q46 12 54 20Q44 22 38 26Q24 32 2 22Z',C.ink2,{ow:2.4,cast:0,box:[0,0,56,40],line:C.bone});fi(x,el(44,18,2),C.red)});
  def('bBlade',46,46,23,23,x=>pc(x,'M4 23Q8 4 30 3Q42 8 43 22Q32 14 22 20Q14 28 20 42Q6 38 4 23Z',C.bone,{ow:3,cast:0,box:[0,0,46,46]}));
  def('thorn',40,70,20,66,x=>{pc(x,'M20 3Q28 34 34 66H6Q14 40 20 3Z',C.wine,{ow:3,box:[4,2,32,64],draw:x=>ln(x,'M20 14Q18 40 14 66',C.cor,3)})});
  def('wool',110,110,55,55,x=>{x.globalAlpha=.88;pc(x,wool(55,55,40,40,12,.22),'#2f1540',{ow:3,box:[0,0,110,110],cast:0,line:C.li});x.globalCompositeOperation='destination-out';x.globalAlpha=1;x.fill(el(55,55,30))},1);
  def('chain',30,60,15,4,x=>{for(let i=0;i<4;i++)ln(x,el(15,10+i*13,5,8),C.ink,7),ln(x,el(15,10+i*13,5,8),C.bs,3)});
  def('crack',120,60,60,30,x=>{ln(x,'M6 30L30 24L44 34L62 26L80 38L114 30M44 34L38 50M62 26L68 10M80 38L90 52',C.ink,4)},1);
  def('rug',220,150,110,75,x=>{pc(x,'M8 8H212V142H8Z',C.red,{box:[0,0,220,150],ow:4,draw:x=>{x.fillStyle=C.pl;x.fillRect(22,22,176,106);x.fillStyle=C.red;x.fillRect(34,34,152,82);for(let i=0;i<3;i++){motif(x,62+i*48,72,40,C.bone,4)}for(let i=0;i<14;i++){fi(x,`M${16+i*14} 15L${20+i*14} 11L${24+i*14} 15L${20+i*14} 19Z`,C.bone);fi(x,`M${16+i*14} 135L${20+i*14} 131L${24+i*14} 135L${20+i*14} 139Z`,C.bone)}}});for(let i=0;i<14;i++)ln(x,`M3 ${14+i*9.4}H9M211 ${14+i*9.4}H217`,C.bone,3)},1);
  def('sel',130,130,65,65,x=>{x.strokeStyle='#fff';x.lineWidth=7;x.setLineDash([30,18]);x.stroke(el(65,65,56))},.8);
  // horns of a kind or feared leader
  def('hFlow',44,30,22,15,x=>{for(const q of[[12,16,9],[31,14,9],[22,9,8]]){pc(x,star(q[0],q[1],q[2],q[2]*.55,5,q[0]),q[0]>20&&q[0]<30?C.red:C.bone,{ow:2,cast:0});fi(x,el(q[0],q[1],2.4),C.fire)}});
  def('hSpike',40,34,20,31,x=>{for(const q of[[8,14],[20,2],[32,12]])pc(x,`M${q[0]-6} 32L${q[0]} ${q[1]}L${q[0]+6} 32Z`,C.wine,{ow:2.6,cast:0,box:[0,0,40,34]})});
  const CM=take().map(d=>({...d,s:d.s*1.3})),common=()=>CM;
  return{C,pc,el,poly,wool,star,ln,fi,motif,band,def,take,common,mix,rng,both}
})();
const SPEC=['sheep','goat','hare','fox','hog','bear','cat','owl','crow','badger','deer','mole'];
const COAT=[[1,1,1],[.82,.66,.9],[.95,.56,.5],[.66,.5,.68],[1,.8,.77],[.74,.72,.88],[.98,.86,.66],[.56,.42,.62]];
