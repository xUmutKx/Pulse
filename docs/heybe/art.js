/* The felt painter: everything in the game is cut from felt, sewn at the edge and laid on a woven rug. No picture files. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
const Art=(()=>{
  let seed=11;const rnd=()=>(seed=seed*16807%2147483647)/2147483647,mk=(w,h)=>{const c=document.createElement('canvas');c.width=Math.max(1,Math.ceil(w));c.height=Math.max(1,Math.ceil(h));return c};
  const C={cream:'#f4e3c1',red:'#c8402f',wine:'#7c2431',gold:'#e8ad3c',teal:'#2f8b85',blue:'#3d63a8',indigo:'#2b2350',plum:'#6b3f7c',green:'#5f8f46',wood:'#b9793f',dark:'#3a2430',steel:'#b9c4cf',pink:'#e58a8f',brown:'#7a4a30'};
  // loose fibres, pressed flat
  const fib=mk(220,220);{const g=fib.getContext('2d');g.lineCap='round';for(let i=0;i<2300;i++){const x=rnd()*220,y=rnd()*220,a=rnd()*6.28,l=4+rnd()*9,b=a+(rnd()-.5)*1.6;g.strokeStyle=rnd()<.52?'rgba(255,250,235,'+(.05+rnd()*.12)+')':'rgba(25,8,20,'+(.05+rnd()*.12)+')';g.lineWidth=.5+rnd()*.8;
    for(const[ox,oy]of[[0,0],[x>200?-220:x<20?220:0,y>200?-220:y<20?220:0]]){g.beginPath();g.moveTo(x+ox,y+oy);g.quadraticCurveTo(x+ox+Math.cos(a)*l*.5,y+oy+Math.sin(a)*l*.5,x+ox+Math.cos(a)*l*.5+Math.cos(b)*l*.5,y+oy+Math.sin(a)*l*.5+Math.sin(b)*l*.5);g.stroke();if(!ox&&!oy)break}}}
  const P=d=>new Path2D(d),el=(x,y,a,b=a,r=0)=>{const p=new Path2D();p.ellipse(x,y,a,b,r,0,6.2832);return p},rr=(x,y,w,h,r)=>{r=Math.min(r,w/2,h/2);return P(`M${x+r} ${y}h${w-2*r}q${r} 0 ${r} ${r}v${h-2*r}q0 ${r} ${-r} ${r}h${2*r-w}q${-r} 0 ${-r} ${-r}v${2*r-h}q0 ${-r} ${r} ${-r}z`)};
  /** A piece of felt. [o.st] colour of the blanket stitch, [o.up] how high it lies, [o.k] how coarse. */
  function felt(g,p,col,o={}){const k=o.k||1,up=o.up??2;g.save();g.lineJoin=g.lineCap='round';
    if(up){g.save();g.translate(up*.35,up);g.fillStyle='rgba(18,6,20,.34)';g.fill(p);g.restore()}
    g.fillStyle=g.strokeStyle=col;g.fill(p);g.lineWidth=1.5*k;g.setLineDash([.9*k,1.9*k]);g.stroke(p);g.setLineDash([]);
    g.save();g.clip(p);g.save();g.scale(.62*k,.62*k);g.fillStyle=g.createPattern(fib,'repeat');g.fillRect(-900,-900,2600,2600);g.restore();
    g.lineWidth=4.5*k;g.save();g.translate(-.9*k,-1.5*k);g.strokeStyle='rgba(20,5,25,.26)';g.stroke(p);g.restore();g.lineWidth=2.4*k;g.save();g.translate(.5*k,1.1*k);g.strokeStyle='rgba(255,246,225,.3)';g.stroke(p);g.restore();
    if(o.st){g.lineCap='butt';g.lineWidth=(o.sl||7)*k;g.setLineDash([1.35*k,(o.sg||5)*k]);g.strokeStyle=o.st;g.stroke(p)}g.restore();g.restore()}
  const line=(g,d,col,w,dash)=>{g.save();g.strokeStyle=col;g.lineWidth=w;g.lineCap=g.lineJoin='round';if(dash)g.setLineDash(dash);g.stroke(typeof d==='string'?P(d):d);g.restore()};
  const knob=(g,x,y,r,col,n=4)=>{felt(g,el(x,y,r),col,{k:r/11,up:r*.16});g.save();g.strokeStyle='rgba(20,5,20,.25)';g.lineWidth=r*.13;g.beginPath();g.arc(x,y,r*.68,0,6.3);g.stroke();g.fillStyle='rgba(25,8,20,.8)';for(let i=0;i<n;i++){const a=i*6.283/n+.785;g.beginPath();g.arc(x+Math.cos(a)*r*.27,y+Math.sin(a)*r*.27,r*.13,0,6.3);g.fill()}g.restore()};
  const eye=(g,x,y,r)=>{g.fillStyle='#1b0f1c';g.beginPath();g.arc(x,y,r,0,6.3);g.fill();g.fillStyle='#fff';g.beginPath();g.arc(x-r*.3,y-r*.35,r*.34,0,6.3);g.fill()};
  // the sewn alphabet, six high
  const c6='M4 1Q3.4 0 2.2 0Q0 0 0 3T2.2 6Q3.4 6 4 5',g6='M4 1Q3.4 0 2.2 0Q0 0 0 3T2.2 6Q4 6 4 4V3.2H2.4',o6='M2.2 0Q0 0 0 3T2.2 6T4.4 3T2.2 0Z',s6='M3.8 .9Q3.2 0 2 0Q.2 0 .2 1.5T2 3T4 4.5T2 6Q.6 6 0 5',u6='M0 0V3.8Q0 6 2 6T4 3.8V0',tail='M2.1 6V6.5Q3.100 7 2 7.500',dots='M1.1 -1.500V-1.400M3.100 -1.500V-1.400';
  const F={A:[4,'M0 6L2 0L4 6M.8 4H3.2'],B:[4,'M0 0V6M0 0H2Q3.600 0 3.600 1.500T2 3H0M2 3Q4 3 4 4.500T2 6H0'],C:[4,c6],Ç:[4,c6+tail],D:[4,'M0 0V6H1.600Q4 6 4 3T1.600 0Z'],E:[3.5,'M3.500 0H0V6H3.500M0 3H2.700'],F:[3.5,'M3.500 0H0V6M0 3H2.700'],G:[4,g6],Ğ:[4,g6+'M1 -1.800Q2.200 -.700 3.400 -1.800'],H:[4,'M0 0V6M4 0V6M0 3H4'],I:[.1,'M0 0V6'],İ:[.1,'M0 0V6M0 -1.600V-1.500'],J:[3,'M3 0V4.400Q3 6 1.500 6T0 4.600'],K:[4,'M0 0V6M3.800 0L0 3.400M1.200 2.400L4 6'],L:[3.3,'M0 0V6H3.300'],M:[5,'M0 6V0L2.500 3.600L5 0V6'],N:[4,'M0 6V0L4 6V0'],O:[4.4,o6],Ö:[4.4,o6+dots],P:[4,'M0 6V0H2Q4 0 4 1.700T2 3.400H0'],Q:[4.4,o6+'M2.800 4.400L4.500 6.400'],R:[4,'M0 6V0H2Q4 0 4 1.700T2 3.400H0M1.800 3.400L4 6'],S:[4,s6],Ş:[4,s6+tail],T:[4,'M0 0H4M2 0V6'],U:[4,u6],Ü:[4,u6+dots],V:[4,'M0 0L2 6L4 0'],W:[5.4,'M0 0L1.300 6L2.700 1.600L4.100 6L5.400 0'],X:[4,'M0 0L4 6M4 0L0 6'],Y:[4,'M0 0L2 3L4 0M2 3V6'],Z:[4,'M0 0H4L0 6H4'],
    0:[4,'M2 0Q0 0 0 3T2 6T4 3T2 0Z'],1:[1.6,'M0 1.200L1.600 0V6'],2:[4,'M.2 1.400Q.4 0 2 0T3.800 1.600Q3.800 2.800 0 6H4'],3:[4,'M.2 .8Q.8 0 2 0T3.600 1.500T1.400 2.900Q4 2.900 4 4.400T2 6Q.6 6 0 5'],4:[4,'M3 6V0L0 4H4'],5:[4,'M3.600 0H.6L.3 2.600Q4 1.800 4 4.100T1.900 6Q.6 6 0 5.100'],6:[4,'M3.400 .3Q0 1 0 4Q0 6 2 6T4 4.200T2 2.500T0 4'],7:[4,'M0 0H4L1.400 6'],8:[4,'M2 0Q.3 0 .3 1.500T2 3T4 4.500T2 6T0 4.500T2 3T3.700 1.500T2 0'],9:[4,'M.6 5.700Q4 5 4 2Q4 0 2 0T0 1.800T2 3.500T4 2'],
    '-':[2,'M0 3H2'],'+':[3,'M0 3H3M1.500 1.500V4.500'],'.':[.1,'M0 5.900V6'],':':[.1,'M0 2V2.100M0 5V5.100'],'!':[.1,'M0 0V3.800M0 5.900V6'],'/':[3,'M0 6L3 0'],"'":[.1,'M0 0V1.200'],'%':[4,'M0 6L4 0M.6 .7V.8M3.400 5.200V5.300'],' ':[1.6,'']};
  const FP={};for(const k in F)FP[k]=P(F[k][1]);
  const up=s=>String(s).toLocaleUpperCase(TR?'tr':'en'),wide=(s,h)=>{let w=0;for(const c of up(s))w+=(F[c]||F[' '])[0]+2;return(w-2)*h/6};
  /** Words sewn with yarn: [h] height of a capital. */
  function say(g,s,x,y,h,o={}){s=up(s);const k=h/6,w=wide(s,h);g.save();g.translate(x-(o.al==='l'?0:o.al==='r'?w:w/2),y-h/2);g.scale(k,k);g.lineCap=g.lineJoin='round';
    const run=(col,lw,dy,dash,cap)=>{g.save();g.translate(0,dy);g.strokeStyle=col;g.lineWidth=lw;if(cap)g.lineCap=cap;if(dash)g.setLineDash(dash);let q=0;for(const c of s){if(FP[c]){g.stroke(FP[c])}const a=(F[c]||F[' '])[0]+2;g.translate(a,0);q+=a}g.restore()};const b=o.b||1.35;
    if(o.edge!==0)run(o.edge||'rgba(24,8,26,.72)',b+1.100,.35);run(o.col||C.cream,b,0);if(h>17){run('rgba(255,255,255,.28)',b*.34,-b*.2);run(o.th||'rgba(60,20,30,.5)',b*.5,0,[.16,.62],'butt')}g.restore();return w}
  const txt=(g,s,x,y,px,o={})=>{g.font=(o.w||700)+' '+px+'px "Segoe UI",Roboto,system-ui,sans-serif';g.textAlign={l:'left',r:'right'}[o.al]||'center';g.textBaseline='middle';g.fillStyle=o.col||C.cream;g.fillText(s,x,y,o.max)};
  const wrap=(g,s,x,y,w,px,lh,o={})=>{g.font=(o.w||600)+' '+px+'px "Segoe UI",Roboto,system-ui,sans-serif';let l='',n=0;for(const q of s.split(' ')){if(l&&g.measureText(l+' '+q).width>w){txt(g,l,x,y+n++*lh,px,{w:600,...o});l=q}else l=l?l+' '+q:q}if(l)txt(g,l,x,y+n++*lh,px,{w:600,...o});return n*lh};
  // what is drawn often is painted once, at the size it is shown
  const keep=new Map();let S=2;
  const spr=(k,w,h,f)=>{const q=k+'@'+S;let c=keep.get(q);if(!c){c=mk(w*S,h*S);const g=c.getContext('2d');g.scale(S,S);g.translate(w/2,h/2);f(g);c.w2=w/2;c.h2=h/2;c.W=w;c.H=h;keep.set(q,c)}return c};
  /** The same piece all in pale wool, for the moment it is struck. */
  const pale=(k,c)=>{const q=k+'@'+S+'!';let p=keep.get(q);if(!p){p=mk(c.width,c.height);const g=p.getContext('2d');g.drawImage(c,0,0);g.globalCompositeOperation='source-atop';g.fillStyle='rgba(255,246,228,.82)';g.fillRect(0,0,p.width,p.height);p.w2=c.w2;p.h2=c.h2;p.W=c.W;p.H=c.H;keep.set(q,p)}return p};
  return{C,P,el,rr,felt,line,knob,eye,say,wide,txt,wrap,spr,pale,mk,rnd,set scale(v){v=Math.min(4,Math.max(1,Math.round(v*4)/4));if(v!==S){S=v;keep.clear()}},get scale(){return S}}})();

/* The rug the pedlar walks on, woven block by block. */
const Rug=(()=>{const{C,mk}=Art,W=1500,H=1100,B=6;let c=null;
  const M={dia:['....1....','...121...','..12321..','.1234321.','123454321','.1234321.','..12321..','...121...','....1....'],
    horn:['11...11','1.1.1.1','..111..','...1...','.11111.','...1...','..111..','1.1.1.1','11...11'],
    hand:['1.1.1.1','1.1.1.1','1111111','.11111.','..111..','..111..','.11111.'],
    star:['...1...','.1.1.1.','..111..','1112111','..111..','.1.1.1.','...1...'],
    tree:['....1....','..1.1.1..','..11111..','1...1...1','111111111','....1....','...111...']};
  const put=(g,m,x,y,cols,b=B)=>{const r=M[m],w=r[0].length,h=r.length;for(let j=0;j<h;j++)for(let i=0;i<w;i++){const v=+r[j][i];if(v){g.fillStyle=cols[v-1]||cols[0];g.fillRect(x+(i-w/2)*b,y+(j-h/2)*b,b+.3,b+.3)}}};
  const weave=(g,x,y,w,h,a=1)=>{const p=mk(8,8),q=p.getContext('2d');q.fillStyle='rgba(20,5,15,'+.17*a+')';q.fillRect(0,0,8,1);q.fillRect(0,4,8,1);q.fillStyle='rgba(255,240,215,'+.09*a+')';q.fillRect(0,2,8,1);q.fillRect(0,6,8,1);q.fillStyle='rgba(20,5,15,'+.15*a+')';q.fillRect(0,0,1,4);q.fillRect(4,4,1,4);g.fillStyle=g.createPattern(p,'repeat');g.fillRect(x,y,w,h)};
  const zig=(g,x,y,n,dx,dy,col,b=B)=>{g.fillStyle=col;for(let i=0;i<n;i++){const k=i%8,v=k<4?k:8-k;dx?g.fillRect(x+i*b,y-v*b,b+.3,b*2):g.fillRect(x-v*b,y+i*b,b*2,b+.3)}};
  function make(){const s=1.5,pad=40;c=mk((W+2*pad)*s,(H+2*pad)*s);const g=c.getContext('2d');g.scale(s,s);g.translate(pad,pad);
    // tassels on the two short sides
    for(let y=6;y<H;y+=11)for(const q of[-1,1]){const x=q<0?0:W,j=(y*7%5-2);Art.line(g,`M${x} ${y}q${q*14} ${j} ${q*27} ${j*1.5}`,y%22<11?'#e9d6ae':'#cdb283',5);Art.line(g,`M${x+q*9} ${y-2}v5`,'#8a5a3a',2.5)}
    g.fillStyle='#682731';g.fillRect(0,0,W,H);
    // the field: quiet figures, dark on dark, so that whoever walks there is seen
    for(let j=0;j<5;j++)for(let i=0;i<8;i++){const x=150+i*171.5,y=150+j*200,o=(i+j)%2;put(g,'dia',x,y,o?['#79303a','#86383c','#5a1f2b','#8d4540','#6b2a50']:['#5b202c','#4f1b28','#7c333a','#5b202c','#40506b'],9);if(i<7&&j<4)put(g,o?'horn':'star',x+86,y+100,['#58202d','#7c3a3c'],7)}
    // the border: cream, indigo, ochre
    const ring=(a,b,col)=>{g.fillStyle=col;g.fillRect(a,a,W-2*a,b);g.fillRect(a,H-a-b,W-2*a,b);g.fillRect(a,a,b,H-2*a);g.fillRect(W-a-b,a,b,H-2*a)};
    ring(0,12,'#2c2450');ring(12,54,'#d9c090');ring(66,8,'#b8362c');ring(74,5,'#2c2450');
    const ks=['hand','star','tree','horn'],cs=[['#b8362c'],['#2c2450','#c98a2c'],['#2f736c'],['#7c2431']];let n=0;
    for(let x=70;x<W-50;x+=68){const k=n++%4;put(g,ks[k],x,39,cs[k],5);put(g,ks[k],x,H-39,cs[k],5)}for(let y=107;y<H-80;y+=68){const k=n++%4;put(g,ks[k],39,y,cs[k],5);put(g,ks[k],W-39,y,cs[k],5)}
    weave(g,0,0,W,H);
    // where many feet have gone
    for(let i=0;i<26;i++){const x=Art.rnd()*W,y=Art.rnd()*H,r=40+Art.rnd()*90,q=g.createRadialGradient(x,y,0,x,y,r);q.addColorStop(0,i%2?'rgba(255,225,190,.05)':'rgba(10,0,15,.1)');q.addColorStop(1,'rgba(0,0,0,0)');g.fillStyle=q;g.fillRect(x-r,y-r,2*r,2*r)}
    c.pad=pad;c.s=s;return c}
  return{W,H,put,weave,zig,M,get c(){return c||make()}}})();
