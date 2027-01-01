/* All Hours: everything on the sheet is printed by hand here. Flat inks, a black plate that sits a hair off, dots for shade. */
const INK='#1d2a35',CREAM='#f4e8cb',BRICK='#d1502f',MUST='#e6a92f',TEAL='#1f7d84',ROSE='#e59a82',OLIVE='#7b893b',NAVY='#223a54',WOOD='#a8683a',SAND='#dccba0',SAGE='#8fb7a3',SKYB='#86aebb';
const Art=(()=>{let g=null;
const R=(x,y,w,h,c)=>{g.fillStyle=c;g.fillRect(x,y,w,h)},P=(p,c)=>{g.fillStyle=c;g.beginPath();for(let i=0;i<p.length;i+=2)i?g.lineTo(p[i],p[i+1]):g.moveTo(p[i],p[i+1]);g.closePath();g.fill()},
 C=(x,y,r,c,ry)=>{g.fillStyle=c;g.beginPath();g.ellipse(x,y,r,ry||r,0,0,7);g.fill()},A=(x,y,r,a,b,c)=>{g.fillStyle=c;g.beginPath();g.moveTo(x,y);g.arc(x,y,r,a,b);g.fill()},
 L=(p,w=1,c=INK)=>{g.strokeStyle=c;g.lineWidth=w;g.lineCap=g.lineJoin='round';g.beginPath();for(let i=0;i<p.length;i+=2)i?g.lineTo(p[i],p[i+1]):g.moveTo(p[i],p[i+1]);g.stroke()},
 O=(x,y,r,w=1,c=INK,a=0,b=7)=>{g.strokeStyle=c;g.lineWidth=w;g.beginPath();g.arc(x,y,r,a,b);g.stroke()},
 Q=(x,y,w,h,r,c)=>{g.fillStyle=c;g.beginPath();g.roundRect(x,y,w,h,r);g.fill()},
 box=(x,y,w,h)=>L([x+.9,y+.8,x+w+.9,y+.8,x+w+.9,y+h+.8,x+.9,y+h+.8,x+.9,y+.8],.8);
const FL=67;
const WALLS=[['#e8bd58','#d9a63c'],['#9dc0ad','#84ab97'],['#e7a78f','#d98d74'],['#e6d7b0','#d3c08f'],['#8db4bf','#759fac'],['#c9bd72','#b3a558'],['#d8806a','#c56b55'],['#b9c9b4','#a0b49b']];
function wall(w,v){const[c,d]=WALLS[v%WALLS.length],k=(v*5+(v>>2))%6;R(0,0,w,FL,c);g.save();g.beginPath();g.rect(0,0,w,FL-14);g.clip();
 if(k===0)for(let x=3;x<w;x+=9)R(x,0,4,FL,d);
 else if(k===1)for(let y=6,j=0;y<FL;y+=9,j++)for(let x=j%2*6+2;x<w;x+=12)P([x,y-4,x+3,y,x,y+4,x-3,y],d);
 else if(k===2)for(let y=10,j=0;y<FL;y+=10,j++)for(let x=j%2*7;x<w+7;x+=14)A(x,y,6,Math.PI,0,d);
 else if(k===3)for(let y=5,j=0;y<FL;y+=10,j++)for(let x=j%2*5+3;x<w;x+=10)C(x,y,1.5,d);
 else if(k===4)for(let y=7,j=0;y<FL;y+=13,j++)for(let x=j%2*9+5;x<w;x+=18){L([x-4,y+3,x,y-2,x+4,y+3],1.800,d)}
 else for(let x=6;x<w;x+=13){L([x,0,x,FL],.9,d);for(let y=8;y<FL;y+=12){C(x-2.500,y,2.200,d,1.1);C(x+2.500,y+5,2.200,d,1.1)}}
 g.restore();R(0,FL-14,w,14,d);R(0,FL-14,w,1.400,CREAM);R(0,FL-3,w,3,INK+'55')}
/* a window is a hole in the print: the sky and the city behind it are the real ones */
function win(x,y,w,h,cur,n=2){g.clearRect(x,y,w,h);R(x-2,y-2,w+4,2,CREAM);R(x-2,y+h,w+4,2.500,CREAM);R(x-2,y,2,h,CREAM);R(x+w,y,2,h,CREAM);for(let i=1;i<n;i++)R(x+w*i/n-.7,y,1.400,h,CREAM);R(x,y+h*.38,w,1.200,CREAM);if(cur){P([x-3,y-4,x+w*.3,y-4,x+1,y+h*.6,x+2,y+h+3,x-3,y+h+3],cur);P([x+w+3,y-4,x+w*.7,y-4,x+w-1,y+h*.6,x+w-2,y+h+3,x+w+3,y+h+3],cur);R(x-5,y-5,w+10,2,INK)}L([x-2,y+h+2.800,x+w+3,y+h+2.800],.8)}
const lampUp=(x,y,c)=>{L([x,0,x,y-5],.9);P([x-7,y,x+7,y,x+3,y-6,x-3,y-6],c);A(x,y,3,0,Math.PI,'#fff2bd')},globe=(x,y)=>{L([x,0,x,y-5],.9);C(x,y,5,'#fff2c8');O(x+.7,y+.6,5,.7)};
const plant=(x,s=1)=>{for(const[a,b]of[[-7,-17],[-3,-22],[3,-21],[7,-15],[0,-16]])P([x,FL-9*s,x+a*s-2,FL+b*s,x+a*s+2.500,FL+b*s-2],b%2?OLIVE:'#4f7a46');P([x-5*s,FL-9*s,x+5*s,FL-9*s,x+3.500*s,FL,x-3.500*s,FL],BRICK);L([x-5*s,FL-8*s,x+5.500*s,FL-8*s],.8)};
const desk=(x,w,c=WOOD)=>{R(x,FL-20,w,3,c);R(x+1,FL-17,w*.36,13,c);R(x+2,FL-15,w*.36-2,4,'#00000022');R(x+2,FL-10,w*.36-2,4,'#00000022');L([x+w-2,FL-17,x+w-4,FL],1.600,INK);L([x+.8,FL-19.400,x+w+.8,FL-19.400],.8);L([x+2,FL-4,x+2,FL],1.400)};
const chair=(x,c,d=1)=>{Q(x-5,FL-12,10,3,1.500,c);Q(x-5*d-1.500,FL-25,3,13,1.500,c);L([x,FL-9,x,FL-3],1.400);L([x-4,FL,x,FL-3,x+4,FL],1.300)};
const cab=(x,n=3,c=TEAL)=>{const h=n*9;R(x,FL-h,13,h,c);for(let i=0;i<n;i++){L([x+1,FL-h+i*9+9,x+12,FL-h+i*9+9],.7);R(x+5,FL-h+i*9+3.500,3.500,1.400,CREAM)}box(x,FL-h,13,h)};
const shelf=(x,y,w,v)=>{R(x,y,w,2,WOOD);let p=x+1,i=v;while(p<x+w-3){const b=2+Sim.hash(i*9)*2.500,h=6+Sim.hash(i*13)*5;R(p,y-h,b,h,[BRICK,TEAL,CREAM,MUST,NAVY,OLIVE][Math.floor(Sim.hash(i*3)*6)]);p+=b+.5;if(Sim.hash(i*5)>.85)p+=4;i++}L([x+1,y+2.600,x+w+1,y+2.600],.7)};
const pic=(x,y,w,h,v)=>{R(x,y,w,h,CREAM);R(x+1.500,y+1.500,w-3,h-3,[TEAL,MUST,BRICK,NAVY][v%4]);v%3===0?C(x+w*.6,y+h*.4,h*.18,CREAM):v%3===1?P([x+2,y+h-2,x+w*.45,y+h*.35,x+w-2,y+h-2],SAND):R(x+w*.3,y+3,w*.2,h-6,CREAM);box(x,y,w,h)};
const clock=(x,y,r=5)=>{C(x,y,r,CREAM);O(x+.5,y+.5,r,1);L([x,y,x,y-r*.6],.9);L([x,y,x+r*.45,y+r*.15],.9)};
const phone=(x,y)=>{P([x-4,y,x+4,y,x+2.500,y-4,x-2.500,y-4],INK);Q(x-5,y-6.500,10,2.400,1.200,INK);C(x,y-2,1.300,CREAM)};
const typew=(x,y)=>{P([x-6,y,x+6,y,x+4.500,y-5,x-4.500,y-5],NAVY);R(x-3.500,y-10,7,6,CREAM);R(x-6,y-6,12,1.600,INK);L([x-2,y-8,x+2,y-8],.5)};
const dlamp=(x,y,c=MUST)=>{L([x,y,x-1,y-6,x+4,y-11],1.100);P([x+1,y-9,x+9,y-9,x+6,y-14,x+3,y-13],c);R(x-3,y-1.200,6,1.400,INK)};
const sofa=(x,w,c)=>{Q(x,FL-21,w,15,4,c);Q(x-2,FL-15,6,12,2.500,c);Q(x+w-4,FL-15,6,12,2.500,c);R(x+3,FL-12,w-6,2,'#00000024');L([x+w/2,FL-20,x+w/2,FL-11],.7);L([x+2,FL-3,x+1,FL],1.300);L([x+w-2,FL-3,x+w-1,FL],1.300)};
const bed=(x,w,c)=>{R(x,FL-26,2.500,26,WOOD);R(x+w-2,FL-16,2.500,16,WOOD);R(x+2,FL-9,w-3,3,WOOD);Q(x+3,FL-15,w-6,7,2,CREAM);Q(x+w*.34,FL-16,w*.62-2,8.500,2,c);for(let i=0;i<3;i++)L([x+w*.44+i*w*.16,FL-15.500,x+w*.44+i*w*.16,FL-8],.7,CREAM);Q(x+4,FL-18,w*.24,4.500,2,'#fff8e6')};
const stove=(x,c=CREAM)=>{R(x,FL-22,16,22,c);R(x,FL-23.500,16,2,INK);R(x+2.500,FL-14,11,9,INK);R(x+4,FL-12.500,8,5,MUST);for(let i=0;i<3;i++)C(x+4+i*4,FL-18,1.100,BRICK);box(x,FL-22,16,22);P([x+4,FL-23.500,x+12,FL-23.500,x+11,FL-30,x+5,FL-30],TEAL);L([x+12,FL-28,x+15,FL-29.500],1.400,TEAL);L([x+6,FL-31,x+10,FL-31],1.300)};
const tablec=(x,w=18)=>{R(x-w/2,FL-17,w,2.500,WOOD);L([x,FL-15,x,FL-2],1.800);L([x-5,FL,x,FL-3,x+5,FL],1.400)},cup=(x,y)=>{P([x-2,y-4,x+2,y-4,x+1,y,x-1,y],BRICK)};
const slamp=(x,c=BRICK)=>{L([x,FL-1,x,FL-36],1.200);R(x-4,FL-1.500,8,1.500,INK);P([x-7,FL-34,x+7,FL-34,x+4,FL-44,x-4,FL-44],c)};
/* what tells one tenant from another */
const PROP={
 brolly(x,y){for(let i=0;i<3;i++){const c=[BRICK,TEAL,MUST][i],X=x-8+i*8;A(X,y-8,6,Math.PI,0,c);L([X,y-14,X,y-1],.9);O(X+1.300,y-1,1.300,.9,INK,0,3.200)}},
 type(x,y){for(let i=0;i<2;i++)typew(x-7+i*14,y)},post(x,y){R(x-10,y-20,20,20,WOOD);for(let i=0;i<12;i++){const X=x-9+i%4*4.700,Y=y-19+Math.floor(i/4)*6.300;R(X,Y,4,5.400,'#5b3620');if(Sim.hash(i)>.35)P([X+.4,Y+5,X+3.500,Y+4.600,X+3,Y+1.500,X+.8,Y+2],CREAM)}box(x-10,y-20,20,20)},
 hat(x,y){L([x,y,x,y-30],1.300);L([x-5,y-26,x,y-22,x+5,y-26],1.200);R(x-9,y-28,8,1.500,INK);Q(x-7.500,y-32,5,4.500,1.500,INK);P([x+2,y-25,x+8,y-25,x+9,y-9,x+1,y-9],OLIVE)},
 frames(x,y){for(let i=0;i<4;i++)pic(x-11+i%2*12,y-24+Math.floor(i/2)*12,10,10,i+3)},clocks(x,y){clock(x-7,y-18,4);clock(x+4,y-21,5.500);clock(x-3,y-8,5);clock(x+8,y-8,3.500)},
 scope(x,y){L([x-7,y,x,y-14,x+7,y],1.500);L([x,y-14,x,y],1);P([x-9,y-12,x-7,y-8,x+12,y-20,x+10,y-26],MUST);L([x-8,y-10,x-12,y-8],2.200,INK)},
 horn(x,y){P([x-2,y-14,x+12,y-24,x+12,y-6],MUST);L([x-12,y-14,x-1,y-15],2.400,MUST);O(x-5,y-13,3.500,1.300,WOOD);L([x+12.800,y-24,x+12.800,y-6],.9)},
 map(x,y){R(x-13,y-25,26,20,CREAM);P([x-10,y-10,x-7,y-18,x-1,y-20,x,y-13,x-5,y-8],SAGE);P([x+3,y-12,x+6,y-21,x+11,y-17,x+8,y-9],ROSE);C(x+2,y-8,1.200,BRICK);box(x-13,y-25,26,20)},
 radio(x,y){Q(x-10,y-15,20,15,3,BRICK);C(x-4,y-7.500,4.500,SAND);for(let i=-2;i<3;i++)L([x-4+i*1.600,y-11,x-4+i*1.600,y-4],.6);R(x+3,y-12,5,3,CREAM);C(x+5.500,y-5,1.700,INK);L([x+7,y-15,x+12,y-27],.9)},
 press(x,y){R(x-13,y-16,26,16,NAVY);C(x-6,y-18,6,TEAL);C(x+6,y-18,6,TEAL);C(x-6,y-18,1.500,CREAM);C(x+6,y-18,1.500,CREAM);P([x-2,y-24,x+15,y-28,x+17,y-22,x,y-18],CREAM);L([x+3,y-23.500,x+13,y-26],.7);box(x-13,y-16,26,16)},
 ship(x,y){C(x,y-18,13,MUST,5.500);P([x-12,y-18,x-17,y-23,x-16,y-14],BRICK);for(const i of[-1,1])L([x-12,y-18+i*2,x+12,y-18+i*2],.6);R(x-5,y-12,10,3,WOOD);L([x,0,x,y-23],.6)},
 cake(x,y){R(x-9,y-3,18,3,CREAM);P([x-8,y-3,x-7,y-10,x+7,y-10,x+8,y-3],WOOD);for(let i=0;i<3;i++)C(x-5+i*5,y-10.500,3,MUST)},
 tram(x,y){Q(x-12,y-14,24,11,2,BRICK);for(let i=0;i<4;i++)R(x-10+i*5.500,y-12,3.800,4,CREAM);C(x-6,y-2.500,2,INK);C(x+6,y-2.500,2,INK);L([x-3,y-14,x,y-19,x+3,y-14],.9)},
 chess(x,y){for(let i=0;i<8;i++)R(x-10+i*2.500,y-1.500,2.500,1.500,i%2?CREAM:INK);P([x-7,y-1.500,x-3,y-1.500,x-4,y-7,x-6,y-7],CREAM);C(x-5,y-8.500,1.700,CREAM);P([x+3,y-1.500,x+7,y-1.500,x+6,y-8,x+4,y-8],INK);C(x+5,y-9,1.700,INK)},
 plants(x,y){plant(x-7,.8);plant(x+6,1.150);L([x+1,0,x+1,18],.8);P([x-3,18,x+5,18,x+3.500,24,x-1.500,24],MUST);for(let i=-3;i<4;i++)L([x+1+i*1.600,19,x+1+i*3,27+i%2*3],1.300,OLIVE)},
 toys(x,y){R(x-9,y-7,7,7,MUST);R(x-2,y-6,6,6,TEAL);R(x-7,y-13,6,6,BRICK);C(x+9,y-4,4,BRICK);L([x+5.500,y-5,x+12,y-4],1,CREAM)},
 parrot(x,y){L([x,y,x,y-24],1.200);O(x,y-30,8,1.100);L([x-6,y-25,x+6,y-25],1);P([x-2,y-34,x+3,y-33,x+2,y-24,x-4,y-18],OLIVE);C(x,y-34,2.800,BRICK);P([x+2,y-35,x+5,y-33,x+2,y-32.500],MUST)},
 fish(x,y){for(let i=0;i<2;i++){const Y=y-20+i*10;C(x,Y,9,SKYB,3.600);P([x-8,Y,x-14,Y-4,x-14,Y+4],SKYB);C(x+5,Y-1,.9,INK);L([x+1,Y-3,x,Y+3],.7)}L([x+12,y,x+15,y-44],1)},
 film(x,y){for(const[a,b]of[[-6,-26],[6,-25]]){C(x+a,y+b,6,NAVY);for(let i=0;i<5;i++)C(x+a+Math.cos(i*1.256)*3.300,y+b+Math.sin(i*1.256)*3.300,1.200,CREAM)}Q(x-8,y-19,17,10,1.500,BRICK);P([x+9,y-17,x+14,y-19,x+14,y-9,x+9,y-11],INK);L([x-6,y,x,y-9,x+6,y],1.500)},
 piano(x,y){Q(x-16,y-26,32,20,2,INK);R(x-17,y-15,34,4,CREAM);for(let i=0;i<11;i++)R(x-15+i*3,y-15,1.400,2.300,INK);R(x-14,y-6,2.500,6,INK);R(x+12,y-6,2.500,6,INK);R(x-5,y-24,10,7,CREAM);L([x-3,y-22,x+3,y-22],.6);L([x-3,y-20,x+3,y-20],.6)}};
const WALLP=new Set(['frames','clocks','map','fish']),TOP=new Set(['type','cake','chess','radio','tram']);
function prop(k,x){if(!k)return;const y=WALLP.has(k)?40:TOP.has(k)?FL-20:FL;if(TOP.has(k)&&k!=='chess'){R(x-15,FL-20,30,2.500,WOOD);L([x-12,FL-17,x-12,FL],1.400);L([x+12,FL-17,x+12,FL],1.400)}else if(k==='chess')tablec(x,24);if(PROP[k])PROP[k](x,k==='chess'?FL-17:y)}
const DRAW={
 off2(w,v,p){wall(w,v);win(8,14,26,24,null);globe(56,15);desk(6,34);phone(13,FL-20);chair(44,BRICK,-1);if(p)prop(p,62);else cab(60)},
 off3(w,v,p){wall(w,v);win(10,13,30,26,null,3);win(80,13,30,26,null,3);lampUp(30,11,BRICK);lampUp(92,11,BRICK);P([8,FL-27,38,FL-21,38,FL-18,8,FL-24],SAND);L([12,FL-23,10,FL],1.400);L([34,FL-19,37,FL],1.400);L([12,FL-25,24,FL-22.500],.6);chair(46,TEAL,-1);p?prop(p,62):cab(56);desk(78,34);dlamp(84,FL-20);phone(102,FL-20)},
 off5(w,v,p){wall(w,v);for(let i=0;i<4;i++)win(8+i*49,12,35,26,null,3);for(let i=0;i<3;i++)lampUp(46+i*50,10,TEAL);for(let i=0;i<3;i++){desk(8+i*40,32);i%2?phone(20+i*40,FL-20):typew(28+i*40,FL-20);chair(43+i*40,[BRICK,MUST,NAVY][i],-1)}prop(p||'map',152);cab(170,4);cab(184,3,BRICK)},
 flat2(w,v,p){wall(w,v);win(38,13,24,24,[BRICK,TEAL,OLIVE,NAVY][v%4]);bed(3,36,[TEAL,BRICK,MUST,NAVY][(v>>1)%4]);pic(10,18,13,11,v);if(p)prop(p,60);else slamp(56);},
 flat3(w,v,p){wall(w,v);win(6,14,22,22,[MUST,TEAL,BRICK][v%3]);stove(4);tablec(36,18);cup(33,FL-17);cup(39,FL-17);R(50,8,3,FL-8,CREAM);R(50.800,8,.8,FL-8,INK);win(62,13,26,24,[BRICK,NAVY,TEAL][(v>>1)%3]);sofa(60,30,[TEAL,BRICK,OLIVE][v%3]);globe(75,9);prop(p||'plants',104)},
 flat5(w,v,p){wall(w,v);win(8,12,24,26,BRICK);win(70,10,40,30,NAVY,3);win(150,12,36,26,BRICK,3);bed(4,42,BRICK);R(54,6,3,FL-6,CREAM);R(54.800,6,.8,FL-6,INK);sofa(66,38,MUST);slamp(112,TEAL);globe(90,8);shelf(36,34,16,v);prop(p||'plants',132);tablec(168,26);cup(162,FL-17);cup(174,FL-17);chair(153,TEAL);chair(184,TEAL,-1);L([168,0,168,9],.9);P([158,15,178,15,173,9,163,9],BRICK)},
 tea(w,v){R(0,0,w,FL,'#c9593a');for(let x=0;x<w;x+=8)R(x,FL-16,4,16,'#b24a2e');R(0,FL-17,w,1.600,CREAM);win(6,18,38,26,null,3);for(let i=0;i<9;i++)P([i*14-4,4,i*14+10,4,i*14+8,13,i*14-2,13],i%2?CREAM:MUST);R(0,3,w,1.500,INK);
  R(78,FL-22,38,22,WOOD);R(76,FL-24,42,3,CREAM);L([77,FL-20.500,119,FL-20.500],.8);Q(92,FL-42,12,16,4,MUST);C(98,FL-43,5,MUST,2.400);R(96,FL-49,4,5,MUST);L([104,FL-33,109,FL-33,109,FL-30],1.400);R(90,FL-26,16,2,INK);shelf(78,24,38,9);tablec(20);tablec(54,18);cup(17,FL-17);cup(24,FL-17);cup(54,FL-17);globe(20,22);globe(60,22)},
 grocer(w,v){R(0,0,w,FL,'#5f9488');for(let y=8;y<FL;y+=8)R(0,y,w,.8,'#4e8278');for(let i=0;i<9;i++)P([i*14-4,4,i*14+10,4,i*14+8,13,i*14-2,13],i%2?CREAM:OLIVE);R(0,3,w,1.500,INK);win(8,20,30,20,null);for(let j=0;j<3;j++){const x=4+j*19;P([x,FL-12,x+17,FL-12,x+15,FL,x+2,FL],WOOD);for(let i=0;i<5;i++)C(x+3+i*2.800,FL-13-(i%2)*1.600,2.200,[BRICK,OLIVE,MUST][j])}
  shelf(46,30,32,3);shelf(46,44,32,14);R(82,FL-22,34,22,CREAM);for(let i=0;i<4;i++)R(84+i*8,FL-18,6,16,'#00000014');R(80,FL-24,38,3,WOOD);P([90,FL-24,104,FL-24,102,FL-30,92,FL-30],BRICK);C(97,FL-35,5,CREAM);O(97.500,FL-34.500,5,.9);L([97,FL-35,99,FL-38],.9);globe(97,16)},
 barber(w,v){R(0,0,w,FL,'#e6d9b8');for(let y=0,j=0;y<FL-14;y+=7,j++)for(let x=j%2*7;x<w;x+=14)R(x,y,7,7,'#d8c89f');R(0,FL-14,w,14,TEAL);Q(30,12,22,26,10,SKYB);P([34,32,46,14,49,18,38,36],'#ffffff66');O(41.500,25,13,1);R(8,10,7,24,CREAM);for(let i=0;i<4;i++)P([8,13+i*6,15,10+i*6,15,13+i*6,8,16+i*6],i%2?BRICK:NAVY);box(8,10,7,24);Q(30,FL-18,18,5,2,BRICK);Q(45,FL-34,4.500,18,2,BRICK);L([39,FL-13,39,FL-3],3);R(32,FL-3,14,3,INK);R(58,FL-24,18,2.500,CREAM);for(let i=0;i<4;i++)R(60+i*4,FL-30-i%2*2,2.500,6+i%2*2,[TEAL,BRICK,MUST,OLIVE][i]);globe(62,14)},
 clean(w){R(0,0,w,FL,'#b7c4ae');for(let x=0;x<w;x+=10)R(x,0,.8,FL,'#9db094');for(let y=0;y<FL;y+=10)R(0,y,w,.8,'#9db094');L([12,FL-4,20,16],1.500,WOOD);for(let i=-3;i<4;i++)L([12,FL-7,10+i*1.800,FL],1.600,CREAM);P([24,FL-12,38,FL-12,36,FL,26,FL],TEAL);O(31,FL-12,7,.9,INK,3.140,6.280);R(48,FL-40,26,40,CREAM);box(48,FL-40,26,40);for(let j=0;j<3;j++)for(let i=0;i<4;i++)R(51+i*5.500,FL-35+j*13,4,7,[BRICK,MUST,TEAL,NAVY][(i+j)%4]);globe(38,13)},
 cellar(w){R(0,0,w,FL,'#6b6a63');for(let y=0,j=0;y<FL;y+=8,j++)for(let x=j%2*8-8;x<w;x+=16)R(x+.5,y+.5,15,7,(x*7+j*13)%5<2?'#75746c':'#706f67')},
 power(w){DRAW.cellar(w);for(let i=0;i<2;i++){const x=10+i*52;R(x,FL-34,44,30,i?TEAL:'#2b6d74');for(let k=0;k<7;k++)R(x+4+k*5.500,FL-30,2.500,22,'#00000030');for(let k=0;k<3;k++){R(x+8+k*12,FL-44,4,10,CREAM);C(x+10+k*12,FL-45,3,BRICK)}box(x,FL-34,44,30);R(x+3,FL-4,6,4,INK);R(x+35,FL-4,6,4,INK)}L([20,FL-46,20,0],1.200);L([72,FL-46,72,0],1.200);P([57,20,67,20,62,30,68,30,54,46,58,34,53,34],MUST)},
 pump(w){DRAW.cellar(w);Q(8,FL-44,26,42,8,SKYB);for(let i=0;i<3;i++)L([8,FL-34+i*13,34,FL-34+i*13],.9);O(21.600,FL-22,13.500,.1);L([34,FL-12,52,FL-12],4,BRICK);L([21,FL-44,21,0],4,BRICK);C(60,FL-13,11,MUST);C(60,FL-13,4,INK);R(50,FL-3,20,3,INK);C(44,FL-22,5,CREAM);O(44.500,FL-21.500,5,.9);L([44,FL-22,46.500,FL-25],.9);L([44,FL-17,44,FL-12],1.400)},
 motor(w){DRAW.cellar(w);C(36,FL-26,22,BRICK);C(36,FL-26,17,'#b24326');for(let i=0;i<6;i++)L([36,FL-26,36+Math.cos(i*1.047)*17,FL-26+Math.sin(i*1.047)*17],2.400,CREAM);C(36,FL-26,4,INK);L([15,FL-30,15,0],1.300);L([57,FL-30,57,0],1.300);Q(66,FL-28,38,24,4,TEAL);for(let k=0;k<5;k++)R(72+k*6,FL-26,2.500,20,'#00000030');L([58,FL-16,66,FL-16],4);R(62,FL-4,46,4,INK);box(66,FL-28,38,24)},
 fuse(w){DRAW.cellar(w);R(12,14,40,36,WOOD);for(let j=0;j<2;j++)for(let i=0;i<4;i++){C(19+i*8.500,23+j*13,3,CREAM);R(18+i*8.500,23+j*13,2,5,INK)}box(12,14,40,36);L([32,14,32,0],1.300);L([52,42,66,42,66,FL],1.300);R(60,FL-10,12,10,OLIVE)},
 tap(w){DRAW.cellar(w);P([26,FL,46,FL,42,FL-34,30,FL-34],OLIVE);R(28,FL-38,16,5,OLIVE);L([36,FL-38,36,FL-46,62,FL-52],2.600,INK);L([30,FL-28,18,FL-28,18,FL-20],4,OLIVE);P([10,FL-12,26,FL-12,24,FL,12,FL],TEAL);C(18,FL-15,1.300,SKYB,2)}};
const keep=new Map();
/** The picture of a room, printed once for each size it is seen in. */
function room(k,v,p,res){const id=k+v+(p||'')+'@'+res;let c=keep.get(id);if(c)return c;const w=ROOMS[k].w*CELL;c=document.createElement('canvas');c.width=w*res;c.height=FH*res;const o=g;g=c.getContext('2d');g.scale(res,res);DRAW[k](w,v,p);R(0,FL,w,FH-FL,INK);g=o;keep.set(id,c);if(keep.size>260){const a=keep.keys().next().value;keep.delete(a)}return c}
const COATS=[BRICK,TEAL,MUST,NAVY,OLIVE,'#8a4a5c','#c77b3b','#4f6f8f',ROSE,'#5a5148'],SKIN=['#e8b48f','#c98a62','#8f5d3f','#f0c9a6','#a8704a'],HAIR=['#2a2320','#5b3a22','#b9772f','#8b8680','#1d2a35'];
/** Somebody, 31 high, standing with the feet at x,y. */
function person(G,x,y,v,walk,dir,cap){g=G;const c=COATS[v%10],s=SKIN[v%5],h=HAIR[(v>>1)%5],kind=v%3,a=walk?Math.sin(walk*.24):0,bob=walk?Math.abs(a)*.9:0,kid=v%11===7?.72:1;g.save();g.translate(x,y);g.scale(dir*kid,kid);g.translate(0,-bob);
 L([0,-12,a*5,0+bob],1.900,INK);L([0,-12,-a*5+(walk?0:1.500),0+bob],1.900,INK);
 if(kind===0)P([-3.200,-23.500,3.200,-23.500,5.800,-8,-5.800,-8],c);else if(kind===1)P([-4,-23.500,4,-23.500,3.600,-10.500,-3.600,-10.500],c);else P([-2.800,-23.500,2.800,-23.500,3,-16,6.500,-6.500,-6.500,-6.500,-3,-16],c);
 L([0,-21.500,3+a*3.500,-15+Math.abs(a)],1.700,c==='#223a54'?'#3a5a7a':INK+'aa');C(.4,-26.500,3.200,s);A(.2,-27,3.500,Math.PI*.95,Math.PI*2.050,h);if(v%4===1){R(-4.500,-29.500,9.500,1.300,INK);R(-2.800,-33,5.800,3.800,INK)}else if(v%4===2){C(-3.200,-27.500,1.900,h)}else if(v%7===3)A(0,-28,4,Math.PI,0,BRICK);if(v%5===0&&walk){R(4,-13,5,4.500,WOOD)}g.restore()}
/* ---- sky, city, street ---- */
const KEY=[[0,'#14233f','#1d3354','#2a4468'],[4.500,'#1c3050','#34496a','#5d6280'],[6,'#4f6f8c','#d98f72','#f0bd7c'],[8,'#8fbfc2','#c9d8bd','#f2e2b4'],[13,'#7fb8bf','#a9cfc4','#dfe3c2'],[17,'#8db4b0','#e2c88c','#efb065'],[19,'#4a5d80','#c76a55','#eea052'],[20.500,'#25395c','#5b4a6e','#a65f63'],[22,'#14233f','#1d3354','#2a4468'],[24,'#14233f','#1d3354','#2a4468']];
const hex=c=>[parseInt(c.slice(1,3),16),parseInt(c.slice(3,5),16),parseInt(c.slice(5,7),16)],KH=KEY.map(k=>[k[0],...k.slice(1).map(hex)]),mixc=(a,b,f)=>'rgb('+a.map((v,i)=>Math.round(v+(b[i]-v)*f)).join()+')',lerp=(a,b,f)=>a.map((v,i)=>v+(b[i]-v)*f);
function sky(h){let i=0;while(KH[i+1][0]<h&&i<KH.length-2)i++;const a=KH[i],b=KH[i+1],f=(h-a[0])/(b[0]-a[0]);return[1,2,3].map(j=>lerp(a[j],b[j],f))}
const night=h=>h<5||h>21.500?1:h<7.500?1-(h-5)/2.500:h>18.500?(h-18.500)/3:0;
return{get g(){return g},set g(v){g=v},R,P,C,A,L,O,Q,box,room,person,sky,night,mixc,hex,lerp,FL,win}})();
