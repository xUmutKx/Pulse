/* Son Perde: what hangs in the air of each place, and how its light behaves. */
const AIR=(()=>{const R=(i,k=1)=>{const v=Math.sin(i*127.1+k*311.7)*43758.5453;return v-Math.floor(v)},wrap=(v,m)=>((v%m)+m)%m;
return{
bake(P){const{cut,ball,dot,disc}=H;
 P('bg.ay',[-66,-66,132,132],c=>{ball(c,0,0,58,['#a88c5a','#fff0c0','#fffdf0'],{line:3,holes:9,hr:1.5,in:7});for(const[x,y,r]of[[-18,-12,9],[14,8,13],[-8,24,6],[22,-22,5]]){c.beginPath();c.arc(x,y,r,0,TAU);c.fillStyle='rgba(120,96,70,.28)';c.fill()}});
 P('bg.gunes',[-92,-92,184,184],c=>{for(let i=0;i<20;i++){c.save();c.rotate(i/20*TAU);cut(c,i%2?[[-7,-60],[0,-88,1],[7,-60]]:[[-4,-60],[-8,-74],[0,-82,1],[4,-72],[4,-60]],i%2?'zer':'kor',{line:1.8});c.restore()}ball(c,0,0,56,['#e89a1e','#ffe05a','#fffbe0'],{line:3,holes:8,hr:1.4,in:7})});
 P('fx.yaprak',[-6,-4,12,8],c=>{c.beginPath();H.run([[-5,0,1],[0,-3],[5,0,1],[0,3]],true,c);c.fillStyle='#fff';c.fill()});
 P('fg.dalga',[-1,-30,130,66],c=>{for(const[y,d]of[[0,'su'],[14,'civit']])cut(c,[[-6,40+y,1],[-6,y],[8,y-12],[24,y-20],[38,y-16],[42,y-6],[34,y-4],[44,y+6],[64,y+2],[72,y-10],[88,y-20],[102,y-16],[106,y-6],[98,y-4],[108,y+6],[134,y],[134,40+y,1]],d,{line:1.8,holes:6,hr:.9,in:4})});
 P('fx.balya',[-26,-40,52,44],c=>{cut(c,[[-22,0],[-25,-16],[-20,-31],[0,-36],[20,-31],[25,-16],[22,0]],'mor',{holes:5});for(const x of[-9,9])cut(c,[[x-2,0],[x-2.6,-34],[x+2,-34],[x+2,0]],'zer',{line:1});c.lineWidth=2.4;c.strokeStyle=H.LINE;c.beginPath();c.arc(0,-36,4,Math.PI,TAU);c.stroke()});
 P('fx.bez',[-26,-60,52,64],c=>{cut(c,[[-22,-56],[20,-52],[24,-20],[14,-26],[10,0,1],[0,-18],[-10,2,1],[-14,-20],[-24,-12]],'al',{holes:5});for(const x of[-10,2,12])cut(c,[[x-4,-2],[x-5,-12],[x,-24,1],[x+5,-12],[x+4,-2]],'kor',{line:1})})},
back(x0,y0,vw,vh,S,ox,oy){
 if(S.moon&&!L.boss)G.at(SP('bg.ay'),x0+vw*.73,y0+vh*.27,V.t*.004,1,1,C32(0xffffff,.95));if(S.moon&&L.boss)G.at(SP('bg.ay'),x0+vw*.5,y0+vh*.3,0,1.7,1.7,C32(0xffffff,.95));
 if(S.sun&&!L.boss)G.at(SP('bg.gunes'),x0+vw*.26,y0+vh*.26,V.t*.05,.95,.95,C32(0xffffff,.95))},
front(x0,y0,vw,vh,S,ox,oy,dt){const t=V.t,x1=x0+vw,y1=y0+vh;
 switch(S.air){
 case'storm':for(let i=0;i<70;i++){const z=.5+R(i)*.5,X=x0+wrap(R(i,2)*vw-t*90*z-ox*.5*z,vw),Y=y0+wrap(R(i,3)*vh+t*620*z-oy*.5,vh);G.line(X,Y,X-4*z,Y+20*z,1.1*z,C32(0xb8c8ff,.5*z))}break;
 case'steam':for(let i=0;i<9;i++){const X=x0-90+wrap(R(i,2)*vw+t*(7+R(i)*9)-ox*.6,vw+180),Y=y0+wrap(R(i,3)*vh-t*(10+R(i,4)*8)-oy*.6,vh+160)-60;G.glow(X,Y,70+R(i,5)*60,C32(0xe8fff8,.13+.05*Math.sin(t*.6+i)))}break;
 case'petal':for(let i=0;i<26;i++){const z=.6+R(i)*.6,X=x0+wrap(R(i,2)*vw+t*24*z+Math.sin(t*1.3+i)*16-ox*z*.7,vw),Y=y0+wrap(R(i,3)*vh+t*30*z-oy*z*.7,vh);G.at(SP('fx.yaprak'),X,Y,t*1.6*z+i,z*1.1,Math.cos(t*2.4+i)*z,C32([0xff5a6a,0xffd24a,0xff9ad0,0xffffff][i%4],.95))}break;
 case'sea':for(let l=0;l<2;l++){const p=l?1.35:1.15,w=128*(l?1:.8),Y=y1-(l?6:20)+Math.sin(t*1.1+l*1.7)*5+(D.land?0:-0),s=l?1:.8;let sx=-wrap(ox*p+t*(l?26:-16),w);for(let X=x0+sx;X<x1;X+=w)G.at(SP('fg.dalga'),X,Y+(D.land?6:14),0,s,s,C32(l?0xffffff:0xb8d4e0,1))}break;
 case'lamps':for(let i=0;i<22;i++){const X=x0+wrap(R(i,2)*vw+Math.sin(t*.4+i)*20-ox*.8,vw),Y=y0+wrap(R(i,3)*vh-t*7*(.4+R(i))-oy*.8,vh);G.glow(X,Y,2.4+R(i,4)*2,C32(0xffe49a,.4+.3*Math.sin(t*2+i*2)))}break;
 case'ember':for(let i=0;i<30;i++){const z=.5+R(i)*.7,X=x0+wrap(R(i,2)*vw+Math.sin(t*1.7+i*2)*14-ox*z*.6,vw),Y=y0+wrap(R(i,3)*vh-t*46*z-oy*z*.6,vh);G.glow(X,Y,3.4*z,C32(i%3?0xff6a1e:0xffc04a,.9))}break;
 case'key':case'slit':for(let i=0;i<16;i++){const X=x0+wrap(R(i,2)*vw+Math.sin(t*.3+i)*18-ox*.7,vw),Y=y0+wrap(R(i,3)*vh+t*5*R(i)-oy*.7,vh);G.glow(X,Y,2+R(i,4)*2.2,C32(0xffe8c0,.28+.2*Math.sin(t+i*3)))}break;
 case'lattice':for(let i=0;i<14;i++){const k=Math.max(0,Math.sin(t*1.4+i*2.3)),X=x0+wrap(R(i,2)*vw-ox,vw),Y=y0+wrap(R(i,3)*vh-oy,vh);if(k>.6)for(const[a,b]of[[7,0],[0,7]])G.line(X-a*k,Y-b*k,X+a*k,Y+b*k,1.3,C32(0xffe8a0,(k-.6)*2))}break}
 for(const q of V.sky||[]){const k=clamp(q.t/q.warn,0,1);if(!q.hit){if(q.k==='bolt'){G.line(q.x,q.y-560,q.x,q.y,2+k*3,C32(0xc8d8ff,.12+k*.3));G.ring(q.x,q.y-2,30*(1.4-k*.6),C32(0xdce6ff,.4+k*.5),.3)}else{G.ring(q.x,q.y-2,28*(1.5-k*.5),C32(q.k==='bale'?0x40102a:0xff6a1e,.95),.3);const fall=clamp((q.t-q.warn+.28)/.28,0,1),Y=lerp(q.top,q.y,fall*fall);G.at(SP(q.k==='bale'?'fx.balya':'fx.bez'),q.x,fall?Y:q.top+4+Math.random()*k*5,fall?0:Math.sin(V.t*26)*.05*k,1,1,WHITE)}}
  else{const a=1-(q.t-q.warn)/.45;if(q.k==='bolt'){let px=q.x,py=q.y;for(let i=1;i<=11;i++){const X=q.x+(R(i,q.s+Math.floor(q.t*24))-.5)*44,Y=q.y-i*54;G.line(px,py,X,Y,5*a+1,C32(0xf4f8ff,a));px=X;py=Y}}else G.at(SP(q.k==='bale'?'fx.balya':'fx.bez'),q.x,q.y,0,1+.3*(1-a),a*.7+.3,C32(0xffffff,a))}}},
light(x0,y0,vw,vh,S,ox,oy){const t=V.t,x1=x0+vw,y1=y0+vh,Q=(a,b,c,d,e,f,g,h,k,al)=>G.quad(a,b,c,d,e,f,g,h,C32(k,al));if(L.boss&&S.air!=='ember'&&S.air!=='storm'&&S.air!=='sea')return;
 switch(S.air){
 case'key':for(let i=-1;i<3;i++){const X=x0+wrap(i*420-ox*.7,vw+420)-160;for(const[w,a]of[[46,.10],[22,.16]])Q(X-w*.3,y0-20,X+w*.3,y0-20,X+230+w*1.9,y1+20,X+230-w*1.9,y1+20,0xffe08a,a)}break;
 case'slit':{const X=x0+vw*.5+Math.sin(t*.21)*vw*.28;for(const[w,a]of[[60,.12],[24,.22],[8,.3]])Q(X-w*.25,y0,X+w*.25,y0,X+w,y1,X-w,y1,0xffc27a,a)}break;
 case'storm':if(V.flash>.05)Q(x0,y0,x1,y0,x1,y1,x0,y1,0xc8d8ff,Math.min(.8,V.flash*1.6));for(const q of V.sky||[])if(q.k==='bolt')G.glow(q.x,q.y-40,q.hit?360:120*q.t,C32(0xb8c8ff,q.hit?.8:.4));G.glow(x0+vw*.73,y0+vh*.27,240,C32(0xd8e0ff,.4));break;
 case'steam':for(let i=0;i<4;i++){const X=x0+wrap(i*250-ox*.5,vw+200)-100;Q(X,y0-10,X+34,y0-10,X+120,y1,X-70,y1,0xe8fff8,.13)}break;
 case'lamps':for(let i=0;i<7;i++){const X=x0+wrap(i*170-ox*.85,1190)-100+Math.sin(t*1.1+i)*34,Y=y0+vh*(.3+.3*R(i));G.glow(X,Y,150,C32([0xff5a3a,0x3ae0c8,0xffd23a,0xc86aff][i%4],.42))}break;
 case'petal':for(let i=0;i<5;i++){const X=x0+vw*.2+i*vw*.2+Math.sin(t*.4+i)*12;Q(X-10,y0-10,X+20,y0-10,X+150,y1,X+70,y1,0xfff8b0,.10)}break;
 case'sea':for(let r=0;r<7;r++){const Y=y0+vh*(r+.5)/7;for(let i=0;i<8;i++){const X=x0+vw*i/8,k=Math.sin(t*1.5+i*1.1+r*2.2+ox*.01)*Math.sin(t*.9-i*.7+r);if(k>.1)Q(X,Y+Math.sin(i+t)*8,X+vw/8,Y+Math.sin(i+1+t)*8,X+vw/8,Y+7+Math.sin(i+1+t)*8,X,Y+7+Math.sin(i+t)*8,0xc8f8ff,k*.34)}}break;
 case'lattice':{const g=74,dx=wrap(-ox*.75+t*7,g*2),dy=wrap(-oy*.75+t*3,g*2);for(let y=-2;y<vh/g+2;y++)for(let x=-2;x<vw/g+2;x++)if((x+y)%2===0){const X=x0+x*g+dx-g,Y=y0+y*g+dy-g,z=g*.62;Q(X,Y-z,X+z*.72,Y,X,Y+z,X-z*.72,Y,0xffc8e8,.15*(1-(V.dimK||0)))}}break;
 case'ember':G.glow(x0+vw/2,y1+40,vw*.8,C32(0xff4a0a,.34+.05*Math.sin(t*5)),vh*.5);for(const q of V.sky||[])G.glow(q.x,q.y-20,110,C32(0xff7a2a,.5));break}}}})();
