/* Woven Road: every picture is drawn here, stitch by stitch. A Grid is a piece of cloth; each of its places is one stitch.
   bake() sews it: knit for the figures, flat weave for the ground. Nothing is read back from a canvas. */
const C={m:'#a93428',M:'#cb5a3e',q:'#74201f',i:'#28436f',I:'#4a73a6',j:'#172646',s:'#dca43c',S:'#f4cf78',k:'#a8701f',c:'#efe3c6',d:'#cfbb92',e:'#9c8660',w:'#6a452b',W:'#8d6340',n:'#3a241b',g:'#5f8040',G:'#8dab59',h:'#38532f',t:'#3f8f89',T:'#78bdb0',u:'#235a5c',b:'#1a1216',p:'#cf8377',v:'#6d4470',V:'#9a6c9c',x:'#3e2746',z:'#8f887f',Z:'#bdb6aa',y:'#5d5751',o:'#d9773a'};
const rnd=n=>{let x=Math.sin(n*127.1+311.7)*43758.5453;return x-Math.floor(x)};
class Grid{constructor(w,h,f){this.w=w;this.h=h;this.d=new Array(w*h).fill(f||0)}
 set(x,y,c){x=Math.round(x);y=Math.round(y);if(x>=0&&y>=0&&x<this.w&&y<this.h)this.d[y*this.w+x]=c;return this}
 get(x,y){return x>=0&&y>=0&&x<this.w&&y<this.h?this.d[y*this.w+x]:0}
 each(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const c=f(x,y,this.d[y*this.w+x]);if(c!==undefined)this.d[y*this.w+x]=c}return this}
 rect(x,y,w,h,c){for(let b=y;b<y+h;b++)for(let a=x;a<x+w;a++)this.set(a,b,c);return this}
 ell(X,Y,a,b,c){for(let y=Math.floor(Y-b);y<=Y+b;y++)for(let x=Math.floor(X-a);x<=X+a;x++)if(((x-X)/a)**2+((y-Y)/b)**2<=1)this.set(x,y,c);return this}
 poly(P,c){let a=1e9,b=-1e9;for(const p of P){a=Math.min(a,p[1]);b=Math.max(b,p[1])}for(let y=Math.round(a);y<=Math.round(b);y++){const X=[];for(let i=0;i<P.length;i++){const[p,q]=P[i],[r,s]=P[(i+1)%P.length];if((q<=y&&s>y)||(s<=y&&q>y))X.push(p+(y-q)/(s-q)*(r-p))}X.sort((m,n)=>m-n);for(let i=0;i+1<X.length;i+=2)for(let x=Math.round(X[i]);x<=Math.round(X[i+1]);x++)this.set(x,y,c)}return this}
 line(x,y,X,Y,c,w=1){const n=Math.max(Math.abs(X-x),Math.abs(Y-y),1);for(let i=0;i<=n;i++){const a=x+(X-x)*i/n,b=y+(Y-y)*i/n;for(let k=0;k<w;k++)this.set(a+k,b,c)}return this}
 mir(){for(let y=0;y<this.h;y++)for(let x=0;x<this.w>>1;x++)this.d[y*this.w+this.w-1-x]=this.d[y*this.w+x];return this}
 rim(c){const o=this.d.slice();for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++)if(!o[y*this.w+x]&&[[1,0],[-1,0],[0,1],[0,-1]].some(([a,b])=>x+a>=0&&y+b>=0&&x+a<this.w&&y+b<this.h&&o[(y+b)*this.w+x+a]))this.d[y*this.w+x]=c;return this}
 put(g,X,Y,flip){for(let y=0;y<g.h;y++)for(let x=0;x<g.w;x++){const c=g.d[y*g.w+(flip?g.w-1-x:x)];if(c)this.set(X+x,Y+y,c)}return this}
 str(s,X,Y,m){s.split('\n').forEach((r,y)=>[...r].forEach((q,x)=>{if(q!=='.'&&q!==' ')this.set(X+x,Y+y,m?m[q]||q:q)}));return this}}
const cv=(w,h)=>{const c=document.createElement('canvas');c.width=Math.max(1,Math.round(w));c.height=Math.max(1,Math.round(h));return c};
/* one stitch, s dots wide */
const STI={};function stitch(kind,s){const k=kind+s;if(STI[k])return STI[k];const c=cv(s,s),g=c.getContext('2d'),q=s/10;g.scale(q,q);
 if(kind==='knit'){g.fillStyle='rgba(20,8,12,.24)';g.fillRect(0,0,10,10);const leg=(f,a,b)=>{g.fillStyle=f;g.beginPath();g.moveTo(a[0],a[1]);g.bezierCurveTo(...b);g.closePath();g.fill()};
  g.globalCompositeOperation='destination-out';for(const m of[1,-1]){g.save();if(m<0){g.translate(10,0);g.scale(-1,1)}g.beginPath();g.moveTo(.5,-1);g.quadraticCurveTo(3.4,-.6,4.9,5.6);g.lineTo(4.9,10.5);g.quadraticCurveTo(1,9,.5,3);g.closePath();g.fill();g.restore()}
  g.globalCompositeOperation='source-over';g.fillStyle='rgba(255,246,224,.24)';g.beginPath();g.moveTo(.8,-.6);g.quadraticCurveTo(3,0,4.4,6);g.quadraticCurveTo(1.600,5,.8,2);g.fill();g.fillStyle='rgba(20,8,12,.09)';g.beginPath();g.moveTo(9.500,-.6);g.quadraticCurveTo(6.600,0,5.200,6);g.lineTo(5.200,10);g.quadraticCurveTo(9,8,9.500,3);g.fill()}
 else{g.fillStyle='rgba(20,8,12,.26)';g.fillRect(0,0,10,10);g.globalCompositeOperation='destination-out';for(const[x,y]of[[-5,.2],[5,.2],[0,5.2]]){g.beginPath();g.roundRect?g.roundRect(x+.3,y,9.400,4.500,2.200):g.rect(x,y,9.5,4.5);g.fill()}g.globalCompositeOperation='source-over';g.fillStyle='rgba(255,246,224,.2)';for(const[x,y]of[[-5,.5],[5,.5],[0,5.5]])g.fillRect(x+1.4,y,7.2,1.5)}
 return STI[k]=c}
/** Sews a grid; s dots a stitch. [o.fuzz] little hairs round it, [o.kind] knit or weave, [o.band] the dye runs in bands as in an old carpet. */
function bake(g,s,o={}){const c=cv(g.w*s,g.h*s),x=c.getContext('2d'),sd=o.seed||7;for(let j=0;j<g.h;j++)for(let i=0;i<g.w;i++){const q=g.d[j*g.w+i];if(!q)continue;x.fillStyle=C[q]||q;x.fillRect(i*s,j*s,s,s);const r=rnd(i*13+j*71+sd)*.13-.065+(o.band?(rnd(j*3+sd)*.1-.05):0);x.fillStyle=r>0?'rgba(255,240,210,'+r+')':'rgba(20,8,20,'+-r+')';x.fillRect(i*s,j*s,s,s)}
 if(s>=3){x.globalCompositeOperation='source-atop';x.fillStyle=x.createPattern(stitch(o.kind||'knit',s),'repeat');x.fillRect(0,0,c.width,c.height);x.globalCompositeOperation='source-over'}
 if(o.fuzz&&s>=3){x.lineWidth=Math.max(.6,s*.11);for(let j=0;j<g.h;j++)for(let i=0;i<g.w;i++){const q=g.d[j*g.w+i];if(!q||rnd(i*7+j*31+sd)>.42)continue;const e=!g.get(i-1,j)?-1:!g.get(i+1,j)?1:0,u=!g.get(i,j-1)?-1:0;if(!e&&!u)continue;x.strokeStyle=(C[q]||q)+'aa';const a=(i+.5+e*.5)*s,b=(j+.5+u*.5)*s;x.beginPath();x.moveTo(a,b);x.quadraticCurveTo(a+e*s*.5,b+u*s*.6-s*.2,a+(e||rnd(i+j)-.5)*s*.8,b+(u||rnd(i*3+j)-.5)*s*.9);x.stroke()}}
 return c}

/* ---------- the ground: 20 x 20 stitches, kilim motifs ---------- */
const N=20,U=x=>Math.abs(x-9.5),field=(a,b,n=.16)=>{const g=new Grid(N,N);return g.each((x,y)=>rnd(x*3+y*57)<n?b:a)};
const rim2=(g,a,b)=>{for(let i=0;i<N;i++){const c=(i>>1)%2?a:b;g.set(i,0,c).set(i,19,c).set(0,i,c).set(19,i,c)}return g};
const diamond=(g,X,Y,r,c)=>g.each((x,y)=>Math.abs(x-X)+Math.abs(y-Y)<=r?c:undefined);
const TILES={
 peak(v=0,hi=0){const g=field('j','i');for(let i=0;i<5;i++)g.set(2+rnd(i+v*9)*16,1+rnd(i*5+v)*5,'c');
  const P=(X,top,h,a,b,sn)=>{for(let y=0;y<h;y++){const w=Math.floor(y/2)*1.25+1.5;for(let x=Math.ceil(X-w);x<X+w;x++){const e=Math.abs(x+.5-X),z=(Math.floor(e+ (y>>1)))%4;g.set(x,top+y,y<sn-(Math.round(e)%2)*2?(x<X?'c':'d'):z===0?b:x<X?a:'n')}}};
  P(4.5,9,10,'w','k',3);P(15.5,8,11,'w','k',3);P(10,2,17,hi?'s':'W',hi?'m':'s',6);if(hi)P(10,2,17,'M','s',8);return g.rect(0,18,20,2,'i').each((x,y,c)=>y===18&&x%4<2?'s':undefined)},
 poplar(v=0){const g=field('S','s',.35);g.rect(9,3,2,15,'w');for(let i=0;i<4;i++){const y=14-i*3.4,w=8-i*1.6;for(let a=1;a<=w;a++){const q=Math.round(y-a*.55);for(const s of[-1,1]){const x=s<0?9-a:10+a;g.set(x,q,'h').set(x,q-1,'g');if(a%2)g.set(x,q-2,'G');if(a>=w-1)g.set(x,q-1,i%2?'m':'M')}}}
  diamond(g,9.5,2.5,2,'m');g.rect(4,17,12,1,'n').rect(6,18,8,1,'m');return g},
 pasture(v=0){const g=field('g','G',.3);for(let y=0;y<N;y++)for(let x=0;x<N;x++)if((x+y*3+v*3)%11===0&&rnd(x+y*9+v)>.45)g.set(x,y,'h');
  for(const[X,Y,c]of[[4,4,'c'],[14,13,'S'],[4,14,'M'],[15,5,'p']])if(!v||rnd(v+X*Y)>.3)g.set(X,Y,'s').set(X-1,Y,c).set(X+1,Y,c).set(X,Y-1,c).set(X,Y+1,c);
  const q=v%2?10:7;g.ell(q+1.5,9,3.4,2.4,'c').rect(q-1,10,5,1,'d').rect(q+4,7,2,3,'n').set(q,12,'n').set(q+3,12,'n').set(q,11,'n').set(q+3,11,'n');return g},
 stream(v=0){const g=new Grid(N,N);return g.each((x,y)=>{const z=Math.abs((x+v*0)%10-5),q=(y+z+40)%10;return q<1?'c':q<2?'T':q<5?'t':q<6?'u':q<7?'I':'u'})},
 horn(v=0){const g=field('m','M',.14);const H=`..........
..ccccc...
.cc...cc..
.c.cc..cc.
.c..c...cc
.cc.c...cc
..ccc...cc
........cc
.....ccccc
....cccccc`;g.str(H,0,0);g.str(H.split('\n').reverse().join('\n'),0,10,{c:'s'});g.mir();diamond(g,9.5,10.5,2,'j');return rim2(g,'q','s')},
 star(v=0){const g=field('I','u',.18);rim2(g,'c','T');diamond(g,9.5,9.5,7,'c');diamond(g,9.5,9.5,5,'t');for(const[a,b]of[[9.5,2.5],[9.5,16.5],[2.5,9.5],[16.5,9.5]])diamond(g,a,b,1.5,'j');diamond(g,9.5,9.5,2.5,'j');diamond(g,9.5,9.5,1,'s');for(let i=0;i<N;i++)if(i%5===2){g.set(i,i,'s').set(19-i,i,'s')}return g},
 hips(v=0){const g=field('s','k',.2);rim2(g,'m','c');const H=`.........c
........cc
.......c.c
..cccc.c..
.c....cc..
c..jj..c..
c..jj..c..
.c....cc..
..cccc.c..
.......c.c`;g.str(H,0,0);g.str(H.split('\n').reverse().join('\n'),0,10);g.mir();diamond(g,9.5,9.5,1.5,'m');return g},
 scorp(v=0){const g=field('d','e',.22);rim2(g,'n','c');g.rect(9,3,2,14,'c');for(let i=0;i<4;i++){const y=5+i*3;g.rect(4,y,12,1,'c').set(4,y-1,'c').set(15,y-1,'c').set(3,y-2,'j').set(16,y-2,'j')}g.rect(8,1,4,2,'j').rect(9,17,2,2,'m').set(8,18,'m').set(11,18,'m');return g},
 nest(v=0){const g=field('x','v',.2);for(const[X,Y,r]of[[5,7,3.4],[13.5,5,2.8],[11,13,4.2],[4,15,2.4]]){g.ell(X,Y,r*.8,r*1.15,'n').ell(X,Y-.3,r*.62,r*.95,'e').ell(X-.5,Y-.8,r*.35,r*.6,'d');g.line(X-r*.6,Y+.6,X+r*.6,Y-.4,'w');g.ell(X+.3,Y+r*.55,.9,.9,'b')}for(let i=0;i<5;i++)g.line(rnd(i)*20,0,rnd(i+9)*20,3+rnd(i*2)*3,'Z');return g},
 eye(v=0){const g=field('c','d',.25);rim2(g,'i','c');for(const[r,c]of[[9,'j'],[8,'I'],[6,'c'],[4,'T'],[2.6,'i'],[1.4,'b']])g.each((x,y)=>U(x)*1+U(y)*1.05<=r?c:undefined);g.set(8,8,'c');for(const[a,b]of[[3,3],[16,3],[3,16],[16,16]])g.set(a,b,'m').set(a+1-2*(a>9),b,'m').set(a,b+1-2*(b>9),'m');return g},
 han(v=0){const g=field('k','s',.3);g.rect(2,8,16,10,'d').rect(2,8,16,1,'c').rect(2,17,16,1,'e');g.rect(7,4,6,14,'c').rect(8,9,4,9,'n').rect(9,8,2,1,'n').rect(9,11,2,7,'o').rect(7,4,6,1,'m').rect(7,6,6,1,'i');for(const x of[3,14])g.rect(x,11,3,4,'n').set(x+1,10,'n').set(x+1,12,'S').set(x+1,13,'s');for(const x of[2,4,6,13,15,17])g.set(x,7,'d');g.ell(9.5,3,2.4,2,'t').set(9,0,'s').set(10,0,'s');return g}};
/* the road itself: l = which of its four sides go on [right, left, down, up] */
function roadTile(l,k){const g=field('m','M',.12);const E=(f)=>g.each((x,y)=>f(x,y));const[r,a,d,u]=l;
 const ed=(n,F)=>{for(let i=0;i<N;i++){F(i,0,'j');F(i,1,'j');F(i,2,(i>>1)%2?'c':'s');F(i,3,'c')}};
 if(!u)ed(0,(i,z,c)=>g.set(i,z,c));if(!d)ed(0,(i,z,c)=>g.set(i,19-z,c));if(!a)ed(0,(i,z,c)=>g.set(z,i,c));if(!r)ed(0,(i,z,c)=>g.set(19-z,i,c));
 const cor=(x,y)=>{for(let i=0;i<4;i++)for(let j=0;j<4;j++){const z=Math.max(i,j);g.set(x?19-i:i,y?19-j:j,z<2?'j':z===2?'s':'c')}};if(a&&u)cor(0,0);if(r&&u)cor(1,0);if(a&&d)cor(0,1);if(r&&d)cor(1,1);
 if(!k){diamond(g,9.5,9.5,4,'j');diamond(g,9.5,9.5,3,'s');diamond(g,9.5,9.5,1,'m');if(r&&a){g.set(0,9,'s').set(0,10,'s').set(19,9,'s').set(19,10,'s').set(1,9,'j').set(1,10,'j').set(18,9,'j').set(18,10,'j')}if(u&&d){g.set(9,0,'s').set(10,0,'s').set(9,19,'s').set(10,19,'s').set(9,1,'j').set(10,1,'j').set(9,18,'j').set(10,18,'j')}}
 if(k==='knot'){g.each((x,y)=>{const q=Math.hypot(U(x),U(y));return q<9.4?(q>8.2?'s':q>7?'j':q>6?'c':'q'):undefined});g.poly([[9.5,3],[15,14],[4,14]],'c').poly([[9.5,3],[15,14],[10,14]],'d').poly([[9.5,7],[12,14],[7,14]],'n').rect(4,14,12,1,'i').set(9,2,'s').set(10,2,'s').rect(5,11,2,1,'m').rect(13,11,2,1,'m')}
 if(k==='burr'){g.each((x,y)=>{const A=U(x),B=U(y);return A+B<7.5&&(A<1.2||B<1.2||Math.abs(A-B)<1.1)?'h':A+B<4?'g':undefined});for(const[x,y]of[[9,1],[10,1],[9,18],[10,18],[1,9],[1,10],[18,9],[18,10],[3,3],[16,3],[3,16],[16,16]])g.set(x,y,'G');g.rect(8,8,4,4,'v').rect(9,9,2,2,'p')}
 if(k==='wolf'){diamond(g,9.5,9.5,8,'b');for(let i=0;i<4;i++){for(const[x,y]of[[4+i*3,6],[4+i*3,13]])g.set(x,y,'c').set(x+1,y,'c').set(x+(y<9?0:1),y+(y<9?1:-1),'c')}g.rect(5,9,9,2,'q');g.set(9,3,'o').set(7,4,'o').set(12,4,'o')}
 if(k==='village'){for(const[x,y,c,e]of[[2,2,'i','c'],[11,1,'t','d'],[1,11,'s','d'],[12,11,'m','c']]){g.rect(x,y+4,7,4,e).rect(x+3,y+5,2,3,'n').set(x+1,y+5,'S').poly([[x+3,y],[x+7,y+4],[x-1,y+4]],c).rect(x-1,y+4,9,1,'n')}}
 return g}

/* ---------- figures: 32 x 36, sewn on ---------- */
const FIG={
 hero(){const g=new Grid(32,36);g.rect(10,30,5,4,'w').rect(17,30,5,4,'w').rect(9,33,6,2,'n').rect(17,33,6,2,'n');
  g.poly([[12,14],[20,14],[26,31],[6,31]],'i').poly([[12,14],[15,14],[12,31],[6,31]],'I').poly([[18,14],[20,14],[26,31],[21,31]],'j');for(let x=6;x<27;x++)g.set(x,30,x%4<2?'s':'m').set(x,31,x%2?'c':0);g.rect(9,23,14,2,'m').rect(14,22,4,4,'s').rect(15,23,2,2,'q');for(let i=0;i<4;i++)g.set(15,15+i*2,'s').set(16,16+i*2,'s');
  g.ell(16,10,8.4,8.4,'i').poly([[16,0],[23,7],[9,7]],'i').ell(13,8,4.5,5,'I').ell(17,11,5.6,5.4,'c').ell(18,13,4,3,'d').rect(13,6,9,2,'j');g.rect(15,10,2,3,'b').rect(20,10,2,3,'b').set(15,10,'c').set(20,10,'c').set(18,14,'p').set(19,14,'p').set(14,13,'p').set(22,13,'p');g.rect(9,16,15,3,'m').rect(9,18,15,1,'q').poly([[9,17],[4,20],[3,26],[7,25]],'m').set(4,26,'M').set(6,26,'M');
  g.rect(23,19,4,4,'i').rect(25,20,3,3,'c');return g.rim('b')},
 sword(){const g=new Grid(8,30);g.rect(3,3,2,24,'Z').rect(3,3,1,24,'c').set(3,27,'Z').set(4,28,'c').rect(2,1,4,5,'Z').rect(3,2,2,3,'b').rect(2,1,1,5,'c');g.set(5,5,'m').set(6,6,'M').set(6,7,'m').set(7,8,'m').set(6,9,'M').set(7,10,'m');return g.rim('b')},
 lint(){const g=new Grid(32,36);for(let i=0;i<26;i++){const a=i/26*6.28,r=8+rnd(i)*3;g.ell(16+Math.cos(a)*r,24+Math.sin(a)*r*.75,2.4,2.2,i%3?'Z':'z')}g.ell(16,24,9,7,'Z').ell(13,21,5,3.5,'c').ell(18,28,6,3,'z');g.rect(11,22,3,4,'b').rect(18,22,3,4,'b').set(11,22,'c').set(18,22,'c').rect(14,28,4,1,'b');for(let i=0;i<5;i++)g.line(6+i*5,14+rnd(i)*3,8+i*5+rnd(i*7)*3,18,'Z');g.set(9,27,'m').set(23,20,'i').set(20,17,'s').set(7,22,'t');return g.rim('b')},
 ravel(){const g=new Grid(32,36);for(let i=0;i<7;i++){let x=8+i*2.8;for(let y=12;y<34;y++){x+=Math.sin(y*.7+i*2)*.5;if(y>28&&rnd(i*9+y)>.8)continue;g.set(x,y,i%3===0?'t':i%3===1?'T':'u').set(x+1,y,i%2?'u':'t')}}g.ell(16,12,8,8,'t');for(let r=7;r>1;r-=2)for(let a=0;a<6.28;a+=.12)g.set(16+Math.cos(a+r)*r,12+Math.sin(a+r)*r*.95,r%4===1?'T':'u');g.rect(11,10,4,5,'b').rect(18,10,4,5,'b').rect(12,11,1,2,'S').rect(19,11,1,2,'S').poly([[13,17],[20,17],[16,21]],'b');g.line(3,20,9,16,'T').line(3,20,1,25,'t').line(29,20,23,16,'T').line(29,20,31,25,'t');return g.rim('b')},
 moth(){const g=new Grid(32,36);g.poly([[15,14],[2,4],[0,14],[5,21],[15,19]],'d').poly([[14,19],[4,21],[5,29],[11,29],[15,23]],'e').poly([[13,15],[4,8],[3,14],[7,18]],'c');g.ell(5.5,12,2.6,2.6,'m').ell(5.5,12,1.3,1.3,'b').ell(8,25,1.800,1.800,'s');g.line(1,8,1,15,'w').line(5,28,11,29,'w');g.rect(13,11,3,15,'W').rect(12,11,4,5,'c').rect(14,26,2,4,'w');for(let y=17;y<27;y+=3)g.rect(13,y,3,1,'n');g.line(14,8,10,2,'n').set(9,1,'s').set(9,2,'s');g.mir();g.rect(12,9,8,6,'c').rect(12,11,3,3,'b').rect(17,11,3,3,'b').set(12,11,'M').set(17,11,'M');return g.rim('b')},
 grub(){const g=new Grid(32,36);for(const[x,y,r]of[[26,29,4.5],[21,27,5.5],[15,27,6.2]])g.ell(x,y,r,r*.95,'G').ell(x-1,y-1.6,r*.6,r*.45,'S').rect(x+r*.5,y-3,1,7,'g');g.ell(9,23,7,7,'G').ell(7.5,20.5,4,2.8,'S');g.rect(4,21,3,4,'b').rect(10,21,3,4,'b').set(4,21,'c').set(10,21,'c').rect(5,27,7,1,'n').set(6,28,'c').set(10,28,'c');g.line(6,16,4,11,'n').line(11,16,13,11,'n').set(4,10,'m').set(13,10,'m');for(const x of[12,17,22,27])g.rect(x,32,2,2,'h');return g.rim('b')},
 burr(){const g=new Grid(32,36);for(let i=0;i<14;i++){const a=i/14*6.28+.2;g.line(16,20,16+Math.cos(a)*13.5,20+Math.sin(a)*13,i%2?'h':'g',2);g.set(16+Math.cos(a)*13.5,20+Math.sin(a)*13,'S')}g.ell(16,20,8.5,8.5,'g').ell(14,17.5,5,4,'G');g.ell(16,10,5,3,'v').rect(12,7,1,4,'V').rect(15,5,1,5,'p').rect(18,6,1,5,'V').rect(20,8,1,3,'p');g.rect(11,18,4,3,'b').rect(18,18,4,3,'b').set(12,19,'o').set(19,19,'o').line(10,16,14,18,'h').line(22,16,18,18,'h').rect(13,24,7,2,'b').set(14,24,'c').set(16,24,'c').set(18,24,'c');g.rect(11,31,3,3,'w').rect(18,31,3,3,'w');return g.rim('b')},
 wolf(){const g=new Grid(32,36);g.poly([[25,18],[31,12],[31,20],[27,26]],'y').poly([[9,18],[26,17],[28,27],[12,28]],'z').poly([[9,18],[26,17],[26,20],[9,22]],'Z');for(const[x,c]of[[11,'z'],[15,'y'],[22,'z'],[26,'y']])g.rect(x,26,3,8,c).rect(x-1,33,4,1,'b');g.poly([[2,16],[14,9],[18,22],[10,26],[1,22]],'z').poly([[3,16],[14,10],[15,14],[5,18]],'Z');g.poly([[9,11],[10,3],[14,10]],'y').poly([[13,11],[17,4],[18,13]],'y').set(11,7,'p').set(16,8,'p');g.rect(7,15,3,2,'S').set(8,15,'b').set(0,18,'b').rect(0,17,3,2,'b').rect(1,22,10,1,'b').set(3,23,'c').set(5,23,'c').set(7,23,'c').set(4,21,'c').set(6,21,'c');for(let i=0;i<6;i++)g.set(16+i*2,16+(i%2),'y');g.rect(14,20,3,3,'m').set(15,21,'s');return g.rim('b')},
 boss(){const g=new Grid(64,56);g.poly([[30,20],[6,2],[0,10],[2,28],[14,34],[30,30]],'v').poly([[28,22],[8,6],[4,12],[6,25],[16,29]],'V').poly([[30,30],[10,35],[8,48],[18,54],[28,42]],'x').poly([[28,32],[13,37],[12,46],[18,50],[26,40]],'v');
  for(let i=0;i<12;i++){g.line(2+i*.6,10+i*1.6,1+i*.9,12+i*1.7,'s')}g.ell(12,17,6.5,6.5,'s').ell(12,17,5.2,5.2,'c').ell(12,17,3.600,3.600,'m').ell(12,17,1.800,1.800,'b').set(11,16,'c');g.ell(17,43,3.4,3.4,'s').ell(17,43,2,2,'j');for(let i=0;i<7;i++)g.line(28-i*2,24+i*.2,20-i*2,12+i*1.2,'x');for(let i=0;i<8;i++)g.set(4+i*3,30+(i%2)*2,'S').set(10+i*2,50-(i%2)*2+ (i>4?-i+4:0),'p');
  g.rect(26,18,6,10,'W').rect(27,28,5,16,'w').rect(29,44,3,7,'n');for(let y=28;y<46;y+=3)g.rect(26,y,6,1,'s');g.ell(28,16,7,7,'e').ell(28,14,5,4,'d');g.poly([[27,10],[16,0],[14,4],[25,12]],'n');for(let i=0;i<5;i++)g.line(17+i*2,2+i*1.700,15+i*2,6+i*1.700,'s');g.ell(26,16,4,4.5,'b').ell(25.500,15,2.2,2.5,'m').set(24,14,'S').set(25,14,'S');g.mir();g.rect(29,21,6,2,'n').line(29,23,27,28,'b').line(34,23,36,28,'b').poly([[28,7],[35,7],[36,2],[33,5],[32,0],[31,5],[27,2]],'s').rect(28,7,8,1,'k').set(31,4,'m').set(32,4,'m');return g.rim('b')}};
/* people of the village, 12 x 18 */
function folk(n){const g=new Grid(12,18),a=['m','i','g','v','o','t'][n%6],b=['s','c','S','T'][n%4];g.poly([[4,7],[8,7],[10,16],[2,16]],a).rect(2,15,9,1,b).rect(4,16,2,2,'n').rect(7,16,2,2,'n').ell(6,4.5,3,3,'p').ell(6,4.7,2.6,2.4,n%3?'p':'d');if(n%2)g.rect(3,1,7,3,b).rect(3,3,1,5,b).rect(9,3,1,5,b);else g.rect(4,1,5,2,'n').rect(4,0,5,1,a);g.set(5,5,'b').set(7,5,'b').rect(4,10,5,1,b);return g.rim('b')}

/* ---------- small things ---------- */
const ICO={wool(){const g=new Grid(14,14);g.ell(6.500,7,5.6,5.4,'c');for(let i=-5;i<9;i+=3)g.line(i+1,11,i+7,2,'e');const o=new Grid(14,14).ell(6.500,7,5.6,5.4,1);g.each((x,y,c)=>o.get(x,y)?c:0);g.line(10,11,13,13,'d');return g.rim('b')},
 dye(){const g=new Grid(14,14);g.rect(3,5,8,7,'w').rect(2,4,10,2,'W').rect(4,12,6,1,'n').rect(3,3,8,2,'m').rect(4,3,3,1,'M').rect(4,6,2,3,'m').set(9,6,'m').set(9,7,'m');return g.rim('b')},
 silver(){const g=new Grid(14,14);g.ell(6.500,6.500,5.5,5.5,'Z').ell(6,6,4,4,'c').ell(6.500,6.500,3,3,'z');g.rect(6,4,2,6,'Z').rect(4,6,6,2,'Z');return g.rim('b')},
 heart(){const g=new Grid(14,14);g.str('..mm...mm..\n.mMMm.mmmm.\nmMMmmmmmmmm\nmMmmmmmmmmq\nmmmmmmmmmmq\n.mmmmmmmmq.\n..mmmmmmq..\n...mmmmq...\n....mmq....\n.....q.....',1,2);return g.rim('b')},
 needle(k=0){const g=new Grid(18,18),a='ZIcs'[k],b='zicS'[k];g.line(3,15,14,4,a,2).line(3,14,14,3,'c');g.ell(14,4,2.6,2.6,a).ell(14,4,1,1,'b');g.line(16,6,17,10,'m').line(17,10,14,13,'m').line(14,13,15,16,'M');return g.rim('b')},
 thimble(k=0){const g=new Grid(18,18),a='zItk'[k],b='ZTTs'[k];g.poly([[5,3],[12,3],[14,15],[3,15]],a).poly([[5,3],[8,3],[7,15],[3,15]],b).rect(3,13,12,2,'n').rect(5,2,8,2,b);for(let y=5;y<12;y+=2)for(let x=5+(y%4>2?1:0);x<13;x+=2)g.set(x,y,'y');return g.rim('b')},
 coat(k=0){const g=new Grid(18,18),a='WiVm'[k],b='dsSs'[k];g.poly([[5,2],[12,2],[17,8],[14,10],[14,16],[3,16],[3,10],[0,8]],a).rect(8,2,2,15,b).rect(3,15,12,2,b).rect(6,2,6,2,b).set(5,11,b).set(12,11,b).rect(4,9,10,1,'n');return g.rim('b')},
 charm(k=0){const g=new Grid(18,18),a='wtvs'[k],b='csSm'[k];g.line(3,1,8,6,'d').line(14,1,9,6,'d');g.poly([[1,6],[16,6],[8.500,15]],a).poly([[5,8],[12,8],[8.500,12]],b).set(8,9,'b').set(9,9,'b');g.set(8,16,'m').set(9,16,'m').set(8,17,'m');return g.rim('b')}};

/* ---------- letters of the name, 7 rows of chunky stitches ---------- */
const ABC={W:'X..X..X\nX..X..X\nX..X..X\nXX.X.XX\nXX.X.XX\n.XXXXX.\n..X.X..',O:'.XXXX.\nXX..XX\nX....X\nX.XX.X\nX....X\nXX..XX\n.XXXX.',V:'X....X\nX....X\nXX..XX\n.X..X.\n.XXXX.\n..XX..\n..XX..',E:'XXXXX\nXX..X\nXX...\nXXXX.\nXX...\nXX..X\nXXXXX',N:'X...XX\nXX..XX\nXXX.XX\nXXXXXX\nXX.XXX\nXX..XX\nXX...X',R:'XXXXX.\nXX..XX\nXX..XX\nXXXXX.\nXXXX..\nXX.XX.\nXX..XX',A:'..XX..\n.XXXX.\nXX..XX\nXX..XX\nXXXXXX\nXX..XX\nXX..XX',D:'XXXXX.\nXX..XX\nXX...X\nXX.X.X\nXX...X\nXX..XX\nXXXXX.',I:'XXXX\n.XX.\n.XX.\n.XX.\n.XX.\n.XX.\nXXXX',L:'XX...\nXX...\nXX...\nXX...\nXX...\nXX..X\nXXXXX',M:'X.....X\nXX...XX\nXXX.XXX\nXXXXXXX\nXX.X.XX\nXX...XX\nXX...XX',Y:'X....X\nXX..XX\n.XXXX.\n..XX..\n..XX..\n..XX..\n..XX..',U:'XX..XX\nXX..XX\nXX..XX\nXX..XX\nXX..XX\nXXXXXX\n.XXXX.',K:'XX..XX\nXX.XX.\nXXXX..\nXXX...\nXXXX..\nXX.XX.\nXX..XX'};
/** The name as cloth: each part of a letter is a block of z stitches. */
function word(s,z=2){const L=[...s].map(c=>c===' '?null:ABC[c==='İ'?'I':c].split('\n')),W=L.reduce((n,l)=>n+(l?l[0].length+1:3),0),g=new Grid(W*z+4,10*z+4);let x=2;[...s].forEach((c,i)=>{const l=L[i];if(!l){x+=3*z;return}l.forEach((r,y)=>[...r].forEach((q,a)=>{if(q==='X')g.rect(x+a*z,2+(y+2)*z,z,z,y<2?'S':y<5?'s':'o')}));if(c==='İ')g.rect(x+z,2,2*z,z,'S');x+=(l[0].length+1)*z});return g.rim('q').rim('b')}

/* ---------- the home village, and the cloth behind a fight ---------- */
const HOUSE={
 tent(){const g=new Grid(40,34);g.poly([[20,3],[38,30],[2,30]],'c').poly([[20,3],[38,30],[20,30]],'d');for(const y of[9,10,18,19,27,28])for(let x=0;x<40;x++)if(g.get(x,y))g.set(x,y,(x+(y%2))%4<2?'m':'i');g.poly([[20,13],[27,30],[13,30]],'n').poly([[20,13],[16,30],[13,30]],'m');g.line(20,0,20,4,'w',2).line(20,1,25,2,'m').line(20,2,24,3,'s');return g.rim('b')},
 kitchen(l){const g=new Grid(40,34);g.rect(6,16,26,15,'c').rect(6,28,26,3,'d').poly([[19,4],[37,16],[2,16]],'m').poly([[19,4],[37,16],[19,16]],'q').rect(3,16,33,1,'n').rect(13,20,7,11,'n').rect(14,21,5,10,'w').rect(23,20,6,6,'n').rect(24,21,4,4,'S').rect(27,3,4,8,'z');if(l>1)g.rect(32,24,7,7,'n').ell(35,23,4,2,'o').rect(33,29,5,2,'o');if(l>2)g.rect(8,20,3,5,'t').rect(6,13,26,1,'s');return g.rim('b')},
 dye(l){const g=new Grid(40,34);g.rect(2,10,2,21,'w').rect(35,10,2,21,'w').line(2,10,36,10,'w');['m','s','i','t','v'].forEach((c,i)=>{if(i<l*2)g.rect(5+i*6,11,5,11-(i%2)*2,c).rect(5+i*6,13,5,1,'c')});['m','i','s'].forEach((c,i)=>{if(i<l)g.ell(8+i*12,28,5,4,'w').ell(8+i*12,25.5,4.6,1.8,c)});return g.rim('b')},
 smith(l){const g=new Grid(40,34);g.rect(5,14,28,17,'z').each((x,y,c)=>c==='z'&&(y%4===0||(x+(y>>2)*3)%6===0)?'y':undefined).rect(3,11,32,3,'n').poly([[8,5],[30,5],[35,11],[3,11]],'i').rect(9,18,10,13,'b').rect(11,25,6,6,'o').rect(12,27,4,4,'S').rect(25,0,5,8,'y').line(22,29,33,17,'Z',2).line(22,28,32,17,'c');g.ell(33,17,2.6,2.6,'Z').set(33,17,'b');if(l>1)g.rect(23,22,4,8,'I').rect(24,21,2,1,'T');if(l>2)g.rect(28,23,7,8,'m').rect(31,23,1,8,'s');return g.rim('b')},
 watch(l){const g=new Grid(40,34);g.poly([[12,31],[28,31],[25,10],[15,10]],'w').poly([[20,31],[28,31],[25,10],[20,10]],'n');for(let y=13;y<30;y+=5)g.line(13,y,27,y+3,'W');g.rect(11,6,18,5,'W').rect(11,6,18,1,'s').poly([[20,0],[31,6],[9,6]],'g').poly([[20,0],[31,6],[20,6]],'h');g.rect(18,7,4,3,'S');if(l>1){g.ell(20,19,4,4,'i').ell(20,19,2.8,2.8,'c').ell(20,19,1.6,1.6,'T').set(20,19,'b')}return g.rim('b')},
 stitch(l){const g=new Grid(40,34);g.rect(5,15,30,16,'d').rect(5,28,30,3,'n').poly([[20,5],[38,15],[2,15]],'W').poly([[20,5],[38,15],[20,15]],'w').rect(3,15,35,1,'n').rect(16,20,7,11,'n').rect(17,21,5,10,'b');
  g.line(6,17,34,17,'w');const cols=['m','s','i'];for(let i=0;i<l;i++){const x=8+i*9;g.rect(x,18,6,9,'c');diamond(g,x+2.5,22.5,2,cols[i]);g.set(x+2,22,'j').set(x+3,22,'j')}return g},
 loom(l){const g=new Grid(40,34);g.rect(4,4,3,27,'w').rect(33,4,3,27,'w').rect(3,5,34,3,'W').rect(3,27,34,3,'W');for(let x=8;x<33;x+=2)g.rect(x,8,1,19,'c');const h=6+l*6;for(let y=27-h;y<27;y++)for(let x=8;x<33;x++){const u=Math.abs(x-20),v=(y-20);g.set(x,y,(u+Math.abs(v))%8<2?'s':(u+Math.abs(v))%8<4?'i':'m')}return g.rim('b')}};
/** The ground of the village and its houses; spots give where each stands. */
const PLOT={kitchen:[4,36],dye:[100,38],smith:[7,71],watch:[106,2],loom:[92,70],stitch:[60,6],tent:[54,48]};
function land(b,dark){const W=150,H=108,g=new Grid(W,H);const sky=dark?['j','j','i','i']:['T','T','Z','S'];g.each((x,y)=>y<36?sky[Math.min(3,Math.floor((y+rnd(x)*2)/9))]:'g');
 if(!dark){g.ell(36,14,6,6,'s').ell(36,14,4.5,4.500,'S')}else{g.ell(36,14,5,5,'c').ell(38.500,13,4,4,'j');for(let i=0;i<40;i++)g.set(rnd(i)*150,rnd(i+50)*26,'c')}
 for(const[X,top,w,a,c]of[[20,18,30,'v','x'],[62,10,44,'i','j'],[118,15,40,'v','x'],[90,20,26,'I','i']])for(let y=top;y<37;y++){const q=(Math.floor((y-top)/2)+1)*w/((37-top));for(let x=Math.ceil(X-q);x<X+q;x++)g.set(x,y,y<top+5-(Math.abs(x-X)>>1)%2*2?'c':x<X?a:c)}
 g.each((x,y,c)=>{if(y<35)return;const r=rnd(x*3+y*41);if(y<37)return'h';return r<.14?'G':r>.93?'h':'g'});
 const way=(a,b,c,d)=>{const n=90;for(let i=0;i<=n;i++){const k=i/n,x=a+(c-a)*k+Math.sin(k*6)*3,y=b+(d-b)*k;g.ell(x,y,4,2.2,'e')}};way(74,84,74,107);way(74,84,24,70);way(74,84,118,72);way(74,86,40,98);way(74,86,110,102);g.ell(74,85,17,6,'e').ell(74,85,14,4.500,'d');g.each((x,y,c)=>c==='e'&&rnd(x*7+y)<.2?'d':undefined);
 for(let i=0;i<34;i++){const x=rnd(i*3)*148,y=40+rnd(i*5)*66;if(g.get(x|0,y|0)==='g')g.set(x,y,['c','S','M','p'][i%4]).set(x,y+1,'h')}
 for(const[x,y]of[[3,98],[142,62],[60,44],[95,42],[46,104]]){for(let k=0;k<4;k++)for(let a=-k*1.3-1;a<=k*1.3+1;a++)g.set(x+a,y-9+k*2,'h').set(x+a,y-8+k*2,a<0?'G':'h');g.rect(x,y-1,1,3,'w')}
 for(const k in PLOT){const l=k==='tent'?1:b[k]||0,[x,y]=PLOT[k];if(l){g.each((a,c,q)=>c>y+30&&c<y+35&&Math.abs(a-x-20)<19-(Math.abs(c-y-32)*3)&&c>36?'h':undefined);g.put(HOUSE[k](l),x,y)}else{for(let i=0;i<26;i++)g.set(x+7+i,y+22,i%4<2?'W':0||g.get(x+7+i,y+22)).set(x+7+i,y+32,i%4<2?'W':g.get(x+7+i,y+32));for(const[a,c]of[[7,20],[32,20],[7,30],[32,30]])g.rect(x+a,y+c,2,5,'w')}}
 for(let x=0;x<W;x++)for(let y=0;y<2;y++){g.set(x,H-1-y,(x>>1)%2?'m':'c');g.set(x,y,(x>>1)%2?'m':'c')}return g}
/** 120 x 64: hills, ground and a border. */
function stage(dark,boss){const W=120,H=64,g=new Grid(W,H),s=boss?['x','x','q','m']:dark?['j','j','i','x']:['T','T','Z','S'];g.each((x,y)=>s[Math.min(3,Math.floor((y+rnd(x*5)*1.6)/11))]);if(dark||boss){for(let i=0;i<30;i++)g.set(6+rnd(i)*108,5+rnd(i+70)*24,'c');g.ell(94,14,5,5,boss?'M':'c');if(!boss)g.ell(96.500,13,4.2,4.2,'j')}else g.ell(94,15,6,6,'s').ell(94,15,4.500,4.500,'S');
 for(const[X,t,w,a,b]of[[24,22,34,'i','j'],[66,17,44,'v','x'],[104,23,30,'i','j']])for(let y=t;y<44;y++){const q=(Math.floor((y-t)/3)+1)*w/(44-t)*1.5;for(let x=Math.ceil(X-q);x<X+q;x++)g.set(x,y,y<t+4?'c':x<X?a:b)}
 g.each((x,y)=>{if(y<42)return;if(y===42)return'j';if(y===43)return'c';const u=(x+2)%16-7.5,v=(y-52);return Math.abs(u)+Math.abs(v)*1.2<4?'s':Math.abs(u)+Math.abs(v)*1.2<6?'j':rnd(x*3+y*17)<.14?'M':'m'});
 for(let x=0;x<W;x++)for(let i=0;i<4;i++){const c=i===0||i===3?'b':((x+i)>>1)%2?'c':'q';g.set(x,i,c).set(x,H-1-i,c)}for(let y=0;y<H;y++)for(let i=0;i<4;i++){const c=i===0||i===3?'b':((y+i)>>1)%2?'c':'q';g.set(i,y,c).set(W-1-i,y,c)}return g}
if(typeof window!=='undefined')Object.assign(window,{HOUSE,PLOT,land,stage,Grid,bake,TILES,roadTile,FIG,ICO,folk,word,cv,stitch,C});
