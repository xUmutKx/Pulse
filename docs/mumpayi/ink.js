'use strict';
/* The cutter's bench. Every picture in the game is cut here: solid ink, a thin white line kept round whatever stands in front,
   and light carved out as short tapering ticks on the side the candle is. Pictures live in a 100 x 100 box, y down. */
const LX=-.55,LY=-.83;
class Ink{
  constructor(c,ink='#1b1410',paper=null){this.c=c;this.ink=ink;this.paper=paper;this.r=Rng(7);this.a=[];this.tone=0}
  seed(n){this.r=Rng(n);return this}
  /** Closes the shapes gathered so far as one body. [tone] 1 leaves it as ruled lines: a thing further off. */
  L(tone=0){const c=this.c,a=this.a;this.a=[];if(!a.length)return this;
    const cut=f=>{c.save();if(this.paper){c.fillStyle=c.strokeStyle=this.paper}else c.globalCompositeOperation='destination-out';f();c.restore()};
    c.lineJoin=c.lineCap='round';
    cut(()=>{c.lineWidth=2.6;for(const s of a)if(s.p){c.stroke(s.p);c.fill(s.p)}});
    if(tone){c.save();const u=new Path2D();for(const s of a)if(s.p)u.addPath(s.p);c.clip(u,'nonzero');c.strokeStyle=this.ink;c.lineWidth=1.05;c.beginPath();for(let y=-20;y<230;y+=1.9){c.moveTo(-10,y+this.r()*.5);c.lineTo(110,y-34)}c.stroke();c.restore();
      c.strokeStyle=this.ink;c.lineWidth=.9;c.save();for(const s of a)if(s.p&&a.length<2)c.stroke(s.p);c.restore();
      if(a.length>1){c.save();c.lineWidth=.9;for(const s of a){c.save();const q=new Path2D();q.rect(-20,-20,140,140);for(const o of a)if(o!==s&&o.p)q.addPath(o.p);c.clip(q,'evenodd');c.stroke(s.p);c.restore()}c.restore()}
    }else{c.fillStyle=this.ink;for(const s of a)if(s.p)c.fill(s.p);
      cut(()=>{for(const s of a)if(s.t)this.light(s.t,s.k)})}
    return this}
  spline(q,n,closed){const P=[],m=q.length;const at=i=>closed?q[(i%m+m)%m]:q[clamp(i,0,m-1)];const e=closed?m:m-1;
    for(let i=0;i<e;i++){const a=at(i-1),b=at(i),c=at(i+1),d=at(i+2),k=Math.max(2,n);for(let j=0;j<k;j++){const u=j/k,v=u*u,w=v*u;P.push(b.map((_,x)=>.5*((2*b[x])+(-a[x]+c[x])*u+(2*a[x]-5*b[x]+4*c[x]-d[x])*v+(-a[x]+3*b[x]-3*c[x]+d[x])*w)))}}
    if(!closed)P.push(q[m-1]);return P}
  tube(f,raw){const q=[];for(let i=0;i<f.length;i+=3)q.push([f[i],f[i+1],f[i+2]]);const S=raw?q:this.spline(q,7),l=[],r=[];
    S.forEach((s,i)=>{const a=S[Math.max(0,i-1)],b=S[Math.min(S.length-1,i+1)];let dx=b[0]-a[0],dy=b[1]-a[1];const d=Math.hypot(dx,dy)||1;dx/=d;dy/=d;s[3]=dx;s[4]=dy;const w=Math.max(.05,s[2]);s[2]=w;l.push([s[0]+dy*w,s[1]-dx*w]);r.push([s[0]-dy*w,s[1]+dx*w])});
    const p=new Path2D(),A=S[0],Z=S[S.length-1];p.moveTo(...l[0]);for(const v of l)p.lineTo(...v);let g=Math.atan2(Z[4],Z[3]);p.arc(Z[0],Z[1],Z[2],g-PI/2,g+PI/2);for(let i=r.length-1;i>=0;i--)p.lineTo(...r[i]);g=Math.atan2(A[4],A[3]);p.arc(A[0],A[1],A[2],g+PI/2,g+PI*1.5);p.closePath();return[p,S]}
  /** A limb, a body, a tail: x,y,half-width triples. [k]: f fur, w feather, s scale, b bark, 0 bare. */
  T(f,k='f'){const[p,t]=this.tube(f);this.a.push({p,t:k?t:0,k});return this}
  /** A closed soft shape. */
  B(f){const q=[];for(let i=0;i<f.length;i+=2)q.push([f[i],f[i+1]]);const p=new Path2D();this.spline(q,8,true).forEach((v,i)=>i?p.lineTo(...v):p.moveTo(...v));p.closePath();this.a.push({p});return this}
  /** A closed shape with corners. */
  P(f){const p=new Path2D();for(let i=0;i<f.length;i+=2)i?p.lineTo(f[i],f[i+1]):p.moveTo(f[0],f[1]);p.closePath();this.a.push({p});return this}
  O(x,y,r,s=r,g=0){const p=new Path2D();p.ellipse(x,y,r,s,g,0,TAU);this.a.push({p});return this}
  /** Straight to the block: a cut line (white) or an ink line. */
  C(f){const c=this.c,[p]=this.tube(f);c.save();if(this.paper)c.fillStyle=this.paper;else c.globalCompositeOperation='destination-out';c.fill(p);c.restore();return this}
  I(f){const[p]=this.tube(f);this.c.fillStyle=this.ink;this.c.fill(p);return this}
  hole(x,y,r,s=r,g=0){const c=this.c;c.save();if(this.paper)c.fillStyle=this.paper;else c.globalCompositeOperation='destination-out';c.beginPath();c.ellipse(x,y,r,s,g,0,TAU);c.fill();c.restore();return this}
  dot(x,y,r,s=r,g=0){const c=this.c;c.fillStyle=this.ink;c.beginPath();c.ellipse(x,y,r,s,g,0,TAU);c.fill();return this}
  eye(x,y,r=1.7,look=-.3){this.hole(x,y,r*1.25,r);return this.dot(x+look*r*.6,y,r*.55,r*.62)}
  tick(x,y,g,l,w){const c=this.c,a=Math.cos(g),b=Math.sin(g);c.beginPath();c.moveTo(x-a*l,y-b*l);c.quadraticCurveTo(x-b*w,y+a*w,x+a*l,y+b*l);c.quadraticCurveTo(x+b*w,y-a*w,x-a*l,y-b*l);c.fill()}
  light(S,k){const r=this.r;let d=0;for(let i=1;i<S.length;i++){const s=S[i];d+=Math.hypot(s[0]-S[i-1][0],s[1]-S[i-1][1]);const step=k==='b'?1.6:k==='s'?2.6:k==='w'?2.4:1.7;if(d<step)continue;d=0;const w=s[2];if(w<1.3)continue;const n=Math.max(2,Math.round(w/(k==='s'?1.5:1.05)));
      for(let j=0;j<=n;j++){const v=-0.86+1.72*(j+r()*.6)/n;if(Math.abs(v)>.9)continue;const nx=s[4]*-v*-1,ny=-s[3]*v,li=(nx*LX+ny*LY);if(li<.12+r()*.34)continue;const x=s[0]+nx*w,y=s[1]+ny*w,g=Math.atan2(s[4],s[3]),e=Math.min(1,li*1.25);
        if(k==='s'){const c=this.c;c.lineWidth=.55*e+.15;c.beginPath();c.arc(x,y,1.35,g+PI*.6,g+PI*1.4);c.stroke()}
        else if(k==='w'){this.tick(x,y,g+(v>0?.35:-.35),1.9*e+.5,.62*e)}
        else if(k==='b')this.tick(x,y,g+(r()-.5)*.2,2.6*e,.4*e);
        else this.tick(x,y,g+(v>0?.28:-.28)+(r()-.5)*.35,(1.15+Math.min(1.1,w*.09))*e+.3,.46*e+.1)}}}
  /** Rough ground with blades, from x to x. */
  ground(y,a=6,b=94,grass=1){const r=this.r,c=this.c;c.fillStyle=this.ink;for(let i=0;i<4;i++){const x=mix(a,b,r()*.35)+i*3,X=mix(a,b,.6+r()*.4)-i*3;this.tick((x+X)/2,y+i*2.1+r(),0,(X-x)/2,.75-i*.1)}
    if(grass)for(let x=a;x<b;x+=2.2+r()*5)if(r()<grass)for(let k=0;k<3;k++)this.I([x+k*.8,y+1,.5,x+k*.9+(r()-.5)*3,y-2-r()*4,.12]);return this}
  /** Ruled sky: long broken strokes. */
  sky(y0,y1,d=.6,x0=5,x1=95){const r=this.r;this.c.fillStyle=this.ink;for(let y=y0;y<y1;y+=2.7){let x=x0+r()*20;while(x<x1){const l=5+r()*18;if(r()<d&&x+l<x1)this.tick(x+l/2,y+r()*.8,0,l/2,.42);x+=l+2+r()*12}}return this}
  moon(x,y,q,full){this.c.strokeStyle=this.ink;this.c.lineWidth=.8;for(let i=0;i<26;i++){const a=i/26*TAU,b=q+2+(i%2)*1.6;this.I([x+Math.cos(a)*b,y+Math.sin(a)*b,.42,x+Math.cos(a)*(b+3+(i%3)*2),y+Math.sin(a)*(b+3+(i%3)*2),.1])}
    this.hole(x,y,q+.6);const c=this.c;c.beginPath();c.arc(x,y,q,0,TAU);c.stroke();if(!full){c.fillStyle=this.ink;c.beginPath();c.arc(x,y,q,-PI*.42,PI*.58);c.arc(x-q*.42,y-q*.2,q*.98,PI*.46,-PI*.3,true);c.fill()}else{this.dot(x-q*.3,y-q*.1,q*.16);this.dot(x+q*.25,y+q*.3,q*.22,q*.14);this.dot(x+q*.3,y-q*.35,q*.1)}return this}
  waves(y0,y1){const r=this.r;for(let y=y0,k=0;y<y1;y+=3.4,k++)for(let x=4+(k%2)*5;x<92;x+=10.5)if(r()<.86)this.I([x,y,.15,x+2.6,y-1.3,.6,x+5.4,y+.2,.6,x+9,y-.5,.12]);return this}
  tree(x,y,h,w=2.2,lean=0){this.T([x,y,w*1.5,x+lean*.4,y-h*.4,w,x+lean,y-h,w*.4],'b');for(let i=0;i<5;i++){const k=.4+i*.13,s=i%2?1:-1,X=x+lean*k,Y=y-h*k,l=h*(.34-i*.03);this.T([X,Y,w*.5,X+s*l*.5,Y-l*.35,w*.3,X+s*l,Y-l*.9,.2],0);this.T([X+s*l*.5,Y-l*.35,w*.26,X+s*l*.9,Y-l*.3,.15],0)}return this}
  /** Four legs and what they carry, looking left. See arts.js for what each name means. */
  beast(o){const L=o.len||40,h=o.leg||26,g=o.g||84,cx=o.x||52,R=o.r||11,bk=o.tilt||0,S=[cx-L/2,g-h-R*.55+bk],H=[cx+L/2,g-h-R*.62-bk],th=o.th||3.6,f=o.foot||1.9,k=o.k===undefined?'f':o.k,st=o.step||[2,-5,-3,6],pw=o.paw||0;
    const fore=(d,far)=>{const x=S[0]+(far?3:0),y=S[1];this.T([x+1,y+R*.1,R*.56,x+1.8+d*.2,y+h*.5+R*.1,th*.86,x+d*.62,g-h*.36,th*.52,x+d,g-h*.1,f*.72,x+d-1.2-pw,g-1.1,f],k)};
    const hind=(d,far)=>{const x=H[0]-(far?3:0),y=H[1];this.T([x-1,y+R*.12,R*.68,x-3+d*.3,y+h*.42+R*.18,th*1.18,x+3.2+d*.75,g-h*.4,th*.52,x+1.4+d,g-h*.1,f*.7,x+d-.6-pw,g-1.1,f],k)};
    fore(st[1],1);hind(st[2],1);this.L(1);if(o.back)o.back(S,H);
    this.T([S[0]-R*.18,S[1]+R*.05,R*(o.chest||.98),mix(S[0],H[0],.3),S[1]+R*.12+(o.sag||0),R*(o.mid||.98),mix(S[0],H[0],.65),H[1]+R*(o.tuck?-.1:.12)+(o.sag||0),R*(o.loin||.84),H[0],H[1],R*(o.rump||.9)],k);
    if(o.neck){const n=o.neck;this.T([S[0]+1,S[1]-R*.1,R*.86,mix(S[0],n[0],.5)+(n[3]||0),mix(S[1],n[1],.5)+(n[4]||0),n[2]*1.25,n[0],n[1],n[2]],k)}
    if(o.tail)this.T(o.tail(H[0]+R*.72,H[1]-R*.28),o.tk||k);
    if(o.head)o.head(o.neck?o.neck[0]:S[0]-R,o.neck?o.neck[1]:S[1]);this.L();fore(st[0]);hind(st[3]);this.L();this.I([S[0]-R*.1,S[1]-R*.2,R*.5,S[0]+R*.35,S[1]+R*.05,R*.5]);this.I([H[0]-R*.3,H[1]-R*.12,R*.62,H[0]-R*.05,H[1]+R*.05,R*.6]);if(o.front)o.front(S,H);return this}
}
// ------------------------------------------------------------------ the letters, cut by hand: strokes on a ten-high body
const ABC={A:[7,'0,10 3.5,0 7,10','1.4,6.6 5.6,6.6'],B:[6,'0.6,0 0.6,10','0.6,0 3.4,0 5,1.3 5,3.2 3.4,4.6 0.6,4.6','3.4,4.6 5.5,6 5.5,8.6 3.6,10 0.6,10'],C:[6.4,'6,1.8 4.6,0 2.2,0 0.6,2.4 0.6,7.6 2.2,10 4.6,10 6,8.2'],D:[6.6,'0.6,0 0.6,10','0.6,0 3.4,0 6,2.6 6,7.4 3.4,10 0.6,10'],E:[5.4,'0.6,0 0.6,10','0.6,0 5,0','0.6,4.8 4,4.8','0.6,10 5.2,10'],F:[5.2,'0.6,0 0.6,10','0.6,0 5,0','0.6,4.8 4,4.8'],G:[6.8,'6,1.8 4.6,0 2.2,0 0.6,2.4 0.6,7.6 2.2,10 4.6,10 6.2,8.4 6.2,5.6 4,5.6'],H:[6.8,'0.6,0 0.6,10','6.2,0 6.2,10','0.6,4.9 6.2,4.9'],I:[1.6,'0.8,0 0.8,10'],J:[4.6,'4,0 4,7.8 2.6,10 0.8,9.4'],K:[6.4,'0.6,0 0.6,10','5.6,0 0.8,5.6','2.4,4.4 6.2,10'],L:[5,'0.6,0 0.6,10 5,10'],M:[8.4,'0.6,10 1,0 4.2,7 7.4,0 7.8,10'],N:[6.8,'0.6,10 0.6,0 6.2,10 6.2,0'],O:[7,'3.5,0 1.6,0.7 0.6,3 0.6,7 1.6,9.3 3.5,10 5.4,9.3 6.4,7 6.4,3 5.4,0.7 3.5,0'],P:[5.8,'0.6,0 0.6,10','0.6,0 3.6,0 5.4,1.5 5.4,3.7 3.6,5.3 0.6,5.3'],Q:[7,'3.5,0 1.6,0.7 0.6,3 0.6,7 1.6,9.3 3.5,10 5.4,9.3 6.4,7 6.4,3 5.4,0.7 3.5,0','4,7.4 6.8,11'],R:[6.2,'0.6,0 0.6,10','0.6,0 3.6,0 5.2,1.4 5.2,3.5 3.6,4.9 0.6,4.9','2.8,4.9 6,10'],S:[5.8,'5.2,1.5 4,0 1.9,0 0.6,1.5 0.8,3.5 4.8,6.2 5.3,8.2 4,10 1.7,10 0.4,8.5'],T:[6.4,'0,0 6.4,0','3.2,0 3.2,10'],U:[6.6,'0.6,0 0.6,7.4 2,10 4.6,10 6,7.4 6,0'],V:[6.6,'0,0 3.3,10 6.6,0'],W:[9.4,'0,0 2.4,10 4.7,2.6 7,10 9.4,0'],X:[6.6,'0.2,0 6.4,10','6.2,0 0.2,10'],Y:[6.4,'0,0 3.2,5 6.4,0','3.2,5 3.2,10'],Z:[6.2,'0.4,0 5.8,0 0.4,10 6,10'],
 0:[5.8,'2.9,0 0.8,1.8 0.6,5 0.8,8.2 2.9,10 5,8.2 5.2,5 5,1.8 2.9,0'],1:[3.6,'0.2,2 2.2,0 2.2,10'],2:[5.6,'0.6,2.2 1.8,0 4,0 5,1.8 4.6,4 0.4,10 5.4,10'],3:[5.6,'0.6,0.8 2.4,0 4.4,0.6 4.8,2.6 3.6,4.5 2,4.7','3.6,4.7 5.2,6.4 4.9,8.8 3,10 1.2,10 0.2,8.8'],4:[6,'4.2,10 4.2,0 0.2,6.9 5.8,6.9'],5:[5.6,'5,0 1.1,0 0.8,4.4 3.4,4 5.1,5.8 4.9,8.6 3,10 0.6,9.4'],6:[5.8,'4.8,0.4 2.4,1.6 0.7,5 0.8,8.2 2.6,10 4.6,9.2 5.2,7 4,5 2.2,4.9 0.8,6.4'],7:[5.4,'0.2,0 5.2,0 1.9,10'],8:[5.8,'2.9,4.6 1,3.2 1.1,1.2 2.9,0 4.7,1.2 4.8,3.2 2.9,4.6 0.7,6.6 0.8,8.8 2.9,10 5,8.8 5.1,6.6 2.9,4.6'],9:[5.8,'5,3.6 3.6,5.1 1.7,5 0.6,3 1.2,0.8 3.2,0 5,1.8 5.1,5 3.4,8.4 1,9.6'],
 '.':[1.8,'0.9,9.3 0.9,10'],',':[1.8,'1,9 0.5,11.4'],"'":[1.6,'0.9,0 0.6,2.4'],'-':[4.4,'0.6,5.4 3.8,5.4'],'+':[6,'0.5,5.4 5.5,5.4','3,3 3,8'],'!':[1.8,'0.9,0 0.9,6.6','0.9,9.3 0.9,10'],'?':[5,'0.4,2 1.6,0 3.8,0.2 4.6,2 4,4 2.4,5.4 2.4,7','2.4,9.3 2.4,10'],':':[1.8,'0.9,3.4 0.9,4.1','0.9,9.2 0.9,9.9'],'/':[4.6,'4.4,0 0.2,10'],'·':[3,'1.5,5 1.5,5.7'],' ':[3.2],'<':[4,'3.6,2 0.6,5.4 3.6,8.8'],'>':[4,'0.4,2 3.4,5.4 0.4,8.8'],'_':[6,'0,10 6,10'],'=':[5.6,'0.4,4 5.2,4','0.4,7 5.2,7'],'(':[3,'2.4,-0.6 0.7,3 0.7,7 2.4,10.6'],')':[3,'0.6,-0.6 2.3,3 2.3,7 0.6,10.6'],'%':[7,'6,0 1,10','1.4,0.6 1.4,2.4','5.6,7.6 5.6,9.4']};
{const a=(k,b,...m)=>ABC[k]=[ABC[b][0],...ABC[b].slice(1),...m];a('Ç','C','3.4,10 3.9,11.6 2.6,12.8');a('Ş','S','2.9,10 3.4,11.6 2.1,12.8');a('Ö','O','2,-2.4 2,-1.7','5,-2.4 5,-1.7');a('Ü','U','1.9,-2.4 1.9,-1.7','4.7,-2.4 4.7,-1.7');a('Ğ','G','1.6,-2.8 3,-1.6 4.8,-2.8');a('İ','I','0.8,-2.4 0.8,-1.7');a('Â','A','1.8,-1.4 3.5,-3 5.2,-1.4');a('Û','U','1.8,-1.4 3.3,-3 4.8,-1.4')}
const up=s=>TR?s.toLocaleUpperCase('tr'):s.toUpperCase();
/** Width of a line of cut letters at size [h] (cap height). */
const typeW=(s,h,sp=1.7)=>{let w=0;for(const k of s)w+=((ABC[k]||ABC[' '])[0]+sp)*h/10;return w-sp*h/10};
/** Sets a line in the cut letters. al 0 left, .5 middle, 1 right. */
function type(c,s,x,y,h,{al=0,w=1,sp=1.7,col,rough=.12,seed=3}={}){const r=Rng(seed+s.length),k=h/10;x-=typeW(s,h,sp)*al;if(col)c.fillStyle=col;
  for(const ch of s){const g=ABC[ch]||ABC[' '];for(let i=1;i<g.length;i++){const q=g[i].split(' ').map(v=>v.split(',').map(Number)).map(v=>[x+(v[0]+(r()-.5)*rough)*k,y+(v[1]+(r()-.5)*rough)*k]);
      for(let j=0;j+1<q.length;j++){const a=q[j],b=q[j+1],d=Math.hypot(b[0]-a[0],b[1]-a[1])||1,ux=(b[0]-a[0])/d,uy=(b[1]-a[1])/d,th=(Math.abs(uy)>.35?(uy*ux>0||Math.abs(ux)<.2?.92:.62):.46)*k*w,e=th*.42;
        c.beginPath();c.moveTo(a[0]-uy*th-ux*e,a[1]+ux*th-uy*e);c.lineTo(b[0]-uy*th*.94+ux*e,b[1]+ux*th*.94+uy*e);c.lineTo(b[0]+uy*th*.94+ux*e,b[1]-ux*th*.94+uy*e);c.lineTo(a[0]+uy*th-ux*e,a[1]-ux*th-uy*e);c.fill()}}
    x+=(g[0]+sp)*k}}
