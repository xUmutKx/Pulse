/* Redoubt: the board on the screen. It is told what to show (V.s) and what has happened (play), and knows no rules of its own. */
const STAGE=(()=>{
const{HW,HH,P,mix}=PX,{T,X:cx,Y:cy,C,step}=R;const MX=28,MY=28;/* room round the board in drawn pixels */
let cv,g,dpr=1,K=2,OX=0,OY=0,W=0,H=0,box=null,shake=0,time=0,dirty=true,lite=false,speed=1,parts=[],floats=[],queue=[],an=null,ends=null,shown=0,fogC=null,fogK='',gro=null,groK=[],gg=null;
const V={s:null,mark:{},ghost:null,arrows:[],pips:{},skull:{},sel:-1,cur:-1,intents:[],hot:-1,order:true,zone:null,env:true,threat:{},dim:false};
/* ---- pictures, made once ---- */
const pic=new Map(),jobs=[];const frame=(k,make)=>{let c=pic.get(k);if(!c){c=PX.canvas(make());pic.set(k,c)}return c};
const ice=p=>p.map((c,x,y)=>mix(c,(x+y)%5?0x9adcf0:0xf0fcff,.62)),white=p=>p.map(()=>0xffffff),FK=1.18;
const figOpt=u=>({el:u.el||0,wreck:u.wr||0,col:u.col});
const figKey=(u,f,rot,v)=>u.kind+(u.el?'e':'')+(u.wr?'w':'')+(u.col?u.col.join(''):'')+'|'+f+rot+(v||'');
function figure(u,f,rot,v){if(u.wr||u.ic)f=0;const k=figKey(u,f,rot,v);let c=pic.get(k);if(c)return c;const k0=figKey(u,0,rot,v);
  if(f&&pic.has(k0)){if(!jobs.some(j=>j.k===k))jobs.push({k,u:{kind:u.kind,el:u.el,wr:u.wr,col:u.col},f,rot,v});return pic.get(k0)}return makeFig(k,u,f,rot,v)}
function makeFig(k,u,f,rot,v){let p=CAST.figure(u.kind,Object.assign({f,rot,k:u.ld?1.05:u.kind==='bomb'||u.kind==='dam'?1:FK},figOpt(u)));if(v==='i')p=ice(p);else if(v==='h')p=white(p);const c=PX.canvas(p);pic.set(k,c);return c}
const rotOf=u=>u.kind==='dam'?0:((u.d!=null?u.d:u.s===0?1:3)+3)&3;
const tileC=(s,c,f,o)=>{const t=s.ter[c],x=cx(c),y=cy(c),st=t===T.ROCK||t===T.FOREST||t===T.HOUSE?0:t;const same=(q)=>q>=0&&s.ter[q]===t;const d=[3,8,9].includes(s.dec[c])?s.dec[c]:0,ac=s.acid[c],an=t===1||t===7||ac||s.belt[c],fr=an?f:0;const nl=!same(step(c,3)),nr=!same(step(c,0)),cr=s.sp.some(q=>q.c===c)?1:null;
  const k='t'+[s.isl,st,c,d,s.belt[c],st===5?s.thp[c]:0,nl?1:0,nr?1:0,ac,fr,cr].join();return frame(k,()=>LAND.tile(s.isl,st,x,y,{f:fr,dec:d,belt:s.belt[c],hp:s.thp[c],nl,nr,acid:ac,pool:ac,crack:cr}))};
const cliffC=(s,side,i,f)=>{const c=side?C(7,i):C(i,7),t=s.ter[c],l=t===1||t===7,k='c'+[s.isl,side,i,l?t:0,l?f&3:0,s.acid[c]&&l?1:0].join();return frame(k,()=>{const p=LAND.cliff(s.isl,side,i,l?t:0,f&3);if(s.acid[c]&&t===1)p.map(q=>{const r=q>>16,b=q&255;return b>r+18?(q>>8&255)<<16|Math.min(255,(q>>8&255)*1.25)<<8|60:q});return p})};
/* flat signs laid on a square: seen from the board's own angle */
const lay=(k,f)=>frame('l'+k,()=>{const p=new P(44,32);for(let y=0;y<32;y++)for(let x=0;x<44;x++){const[u,v]=LAND.uv(x,y);if(!LAND.inside(u,v))continue;const c=f(u,v,x,y);if(c)p.set(x,y,c[0],c[1])}return p});
const rim=(u,v)=>Math.min(u,v,1-u,1-v);
const MARK={
 move:()=>lay('move',(u,v)=>{const r=rim(u,v);return r<.07?null:r<.13?[0xbff6a0,235]:[0x7fe05a,92]}),
 move2:()=>lay('move2',(u,v)=>{const r=rim(u,v);return r<.04?null:r<.14?[0xffffff,255]:[0xb8ff8a,150]}),
 aim:()=>lay('aim',(u,v)=>{const r=rim(u,v);return r<.07?null:r<.14?[0xffd06a,240]:[0xf0962e,96]}),
 aim2:()=>lay('aim2',(u,v)=>{const r=rim(u,v);return r<.04?null:r<.15?[0xfff6c0,255]:[0xffb03a,160]}),
 path:()=>lay('path',(u,v)=>{const r=rim(u,v);return r<.3?null:[0xffd06a,120]}),
 foe:()=>lay('foe',(u,v,x,y)=>{const r=rim(u,v);return r<.05?null:r<.12?[0xff5a48,235]:[0xd8302a,(x+y)%4<2?120:70]}),
 foe2:()=>lay('foe2',(u,v,x,y)=>{const r=rim(u,v);return r<.03?null:r<.14?[0xffc0b0,255]:[0xff3a2a,(x+y)%4<2?170:120]}),
 zone:()=>lay('zone',(u,v)=>{const r=rim(u,v);return r<.06?null:r<.12?[0x9adcff,220]:[0x4a9ae0,80]}),
 sel:()=>lay('sel',(u,v)=>{const r=rim(u,v),m=Math.max(Math.abs(u-.5),Math.abs(v-.5)),n=Math.min(Math.abs(u-.5),Math.abs(v-.5));return r<.11&&n>.2?[0xffffff,255]:null}),
 cur:()=>lay('cur',(u,v)=>{const r=rim(u,v);return r<.09?[0xffe05a,255]:null}),
 bolt:()=>lay('bolt',(u,v,x,y)=>{const r=rim(u,v);return r<.12&&((u+v)*8|0)%2?[0xffe05a,255]:r>.12?[0x6a5a10,(x-y)&3?60:130]:null}),
 cold:()=>lay('cold',(u,v,x,y)=>{const r=rim(u,v);return r<.12&&((u+v)*8|0)%2?[0xc8f4ff,255]:r>.12?[0x4aa0d8,(x-y)&3?70:140]:null}),
 heat:()=>lay('heat',(u,v,x,y)=>{const r=rim(u,v);return r<.12&&((u+v)*8|0)%2?[0xff8a3a,255]:r>.12?[0xa02a10,(x-y)&3?70:140]:null}),
 fall:()=>lay('fall',(u,v,x,y)=>{const r=rim(u,v);return r<.12&&((u+v)*8|0)%2?[0xe8e0d0,255]:r>.12?[0x18121f,(x-y)&3?90:160]:null}),
 sea:()=>lay('sea',(u,v,x,y)=>{const r=rim(u,v);return r<.12&&((u+v)*8|0)%2?[0x8fd4f0,255]:r>.12?[0x2a6ab0,(x-y)&3?80:150]:null}),
 good:()=>lay('good',(u,v)=>{const r=rim(u,v);return r<.1?[0xffd24a,((u+v)*10|0)%2?255:0]:null})
};
const ENVM={bolt:'bolt',rock:'fall',vent:'heat',frost:'cold',tide:'sea',sink:'fall'},ENVI={bolt:'bolt',rock:'rock',vent:'vent',frost:'ice',tide:'wave',sink:'pit'};
/** An arrow over the near edge of a square. */
const arrow=(d,col)=>frame('a'+d+col,()=>{const p=new P(44,36);const c={y:[0xffe05a,0xfff6c0],r:[0xff5a48,0xffc0b0],w:[0xc8f4ff,0xffffff]}[col];for(let y=0;y<36;y++)for(let x=0;x<44;x++){const a=(x+.5-22)/HW,b=(y+.5-2)/HH,u=(a+b)/2-.5,v=(b-a)/2-.5;const f=[-v,u,v,-u][d],s=Math.abs([u,v,u,v][d]);if(f>.02&&f<.24&&s<.1||f>=.24&&f<.47&&s<(.47-f)*1.05)p.set(x,y,f>.36?c[1]:c[0])}return p.outline(0x1a1018)});
const sgn=k=>frame('s'+k,()=>ICON.sign(k));
const num=(n,col)=>frame('n'+n+col,()=>{const D=['###,#.#,#.#,#.#,###','.#.,##.,.#.,.#.,###','###,..#,###,#..,###','###,..#,.##,..#,###','#.#,#.#,###,..#,..#','###,#..,###,..#,###','###,#..,###,#.#,###','###,..#,..#,.#.,.#.','###,#.#,###,#.#,###','###,#.#,###,..#,###'],t=String(n),p=new P(t.length*4+1,7);[...t].forEach((ch,i)=>{if(ch==='-'){p.rect(i*4+1,3,3,1,col);return}(D[ch]||D[0]).split(',').forEach((r,j)=>{for(let k=0;k<3;k++)if(r[k]==='#')p.set(i*4+1+k,j+1,col)})});return p.outline(0x140e18)});
/* ---- places ---- */
const pos=c=>[(cx(c)-cy(c))*HW,(cx(c)+cy(c))*HH+HH];
const scr=(x,y)=>[OX+x*K,OY+y*K];
const put=(c,x,y,a)=>{if(a!=null&&a<1)g.globalAlpha=Math.max(0,a);g.drawImage(c,Math.round(OX+Math.round(x)*K),Math.round(OY+Math.round(y)*K),c.width*K,c.height*K);if(a!=null)g.globalAlpha=1};
const dot=(x,y,c,s=1)=>{g.fillStyle=c;g.fillRect(OX+Math.round(x)*K,OY+Math.round(y)*K,s*K,s*K)};
const css=c=>'#'+(c&0xffffff).toString(16).padStart(6,'0');
function init(c){cv=c;g=cv.getContext('2d');resize()}
/** [b] the free part of the page (css pixels) where the board goes. */
function resize(b){if(b)box=b;dpr=Math.min(4,window.devicePixelRatio||1);const w=Math.round(innerWidth*dpr),h=Math.round(innerHeight*dpr);if(cv.width!==w||cv.height!==h){cv.width=w;cv.height=h}W=w;H=h;const q=box||{x:0,y:0,w:innerWidth,h:innerHeight};const fw=q.w*dpr/356,fh=q.h*dpr/(HH*16+62);K=Math.max(1,Math.floor(Math.min(fw,fh)+.04));if(K<2&&dpr>1&&Math.min(fw,fh)>1.5)K=1.5;OX=Math.round((q.x+q.w/2)*dpr);OY=Math.round((q.y+q.h/2)*dpr-(HH*8-4)*K);g.imageSmoothingEnabled=false;fogK='';dirty=true}
/** Which square is under a finger; [list]: only these, the nearest one within reach. */
function pick(px,py,list){const x=(px*dpr-OX)/K,y=(py*dpr-OY)/K;const a=x/HW,b=y/HH,u=Math.floor((a+b)/2),v=Math.floor((b-a)/2),c=C(u,v);if(!list)return c;if(list.includes(c))return c;let best=-1,bd=30;for(const q of list){const[p,w]=pos(q),d=Math.hypot(p-x,(w-y)*1.25);if(d<bd){bd=d;best=q}}return best}
const where=c=>{const[x,y]=pos(c);return{x:(OX+(x-HW)*K)/dpr,y:(OY+(y-HH)*K)/dpr,w:2*HW*K/dpr,h:2*HH*K/dpr}};
/* ---- the ground, painted again only where something changed ---- */
function ground(s,f){if(!gro){gro=document.createElement('canvas');gro.width=44*8+MX*2;gro.height=HH*16+MY+64;gg=gro.getContext('2d');groK=[]}
  const ox=HW*8+MX,oy=MY;let all=groK.isl!==s.isl;if(all){gg.clearRect(0,0,gro.width,gro.height);groK=[];groK.isl=s.isl}
  for(let k=0;k<15;k++)for(let x=0;x<8;x++){const y=k-x;if(y<0||y>7)continue;const c=C(x,y),im=tileC(s,c,f);if(groK[c]!==im){groK[c]=im;gg.drawImage(im,ox+(x-y)*HW-HW,oy+(x+y)*HH)}
   if(y===7){const q=cliffC(s,0,x,f);if(groK[64+x]!==q){groK[64+x]=q;const px=ox+(x-7)*HW-HW,py=oy+(x+7)*HH+HH;edge(px,py,0,q)}}if(x===7){const q=cliffC(s,1,y,f);if(groK[72+y]!==q){groK[72+y]=q;const px=ox+(7-y)*HW,py=oy+(7+y)*HH+HH;edge(px,py,1,q)}}}
  put(gro,-ox,-oy)}
const edge=(x,y,side,q)=>{gg.save();gg.beginPath();if(side){gg.moveTo(x,y+HH);gg.lineTo(x+HW,y);gg.lineTo(x+HW,y+70);gg.lineTo(x,y+70)}else{gg.moveTo(x,y);gg.lineTo(x+HW,y+HH);gg.lineTo(x+HW,y+70);gg.lineTo(x,y+70)}gg.restore();gg.clearRect(x,y+HH+1,HW,60);gg.drawImage(q,x,y)};
function fog(isl){const k=[isl,W,H].join();if(k!==fogK){fogK=k;fogC=document.createElement('canvas');const S=Math.max(2,K)*2,w=Math.ceil(W/S),h=Math.ceil(H/S);fogC.width=w;fogC.height=h;const p=new P(w,h),[a,b]=LAND.TH[isl].fog;for(let y=0;y<h;y++)for(let x=0;x<w;x++){const n=PX.noise(x*.022,y*.05,70)*.7+PX.noise(x*.07,y*.13,71)*.3,q=n+((x+y)&1?.03:-.03)+(y/h-.5)*.25;p.set(x,y,q>.62?mix(a,b,.9):q>.52?mix(a,b,.55):q>.42?mix(a,b,.25):a);if(PX.hash2(x,y,72)>.9986)p.set(x,y,mix(b,0xffffff,.45))}fogC=PX.canvas(p);fogC.S=S}
  g.drawImage(fogC,0,0,fogC.width*fogC.S,fogC.height*fogC.S)}
/* ---- one picture ---- */
const lerp=(a,b,k)=>a+(b-a)*k,ez=k=>k<.5?2*k*k:1-2*(1-k)*(1-k);
function unitAt(u){let[x,y]=pos(u.c<0?0:u.c),z=0,sx=0;if(an&&an.e.i===u.i){const e=an.e,k=an.k;if(e.k==='walk'){const n=e.path.length-1,q=k*n,i=Math.min(n-1,q|0),f=q-i,[a,b]=pos(e.path[i]),[c,d]=pos(e.path[i+1]);x=lerp(a,c,f);y=lerp(b,d,f);z=u.jump?-Math.sin(f*Math.PI)*0:Math.abs(Math.sin(f*Math.PI))*(u.fl?0:3)}
   else if(e.k==='push'||e.k==='dash'){const[a,b]=pos(e.c),[c,d]=pos(e.to),q=e.k==='push'?1-(1-k)*(1-k):k*k;x=lerp(a,c,q);y=lerp(b,d,q)}
   else if(e.k==='leap'||e.k==='fly'||e.k==='swap'){const[a,b]=pos(e.c),[c,d]=pos(e.to);x=lerp(a,c,k);y=lerp(b,d,k);z=Math.sin(k*Math.PI)*(e.k==='swap'?10:26)}
   else if(e.k==='bump'){const[a,b]=pos(e.c),t=e.to>=0?pos(e.to):[a,b],q=Math.sin(k*Math.PI)*.38;x=lerp(a,t[0],q);y=lerp(b,t[1],q)}
   else if(e.k==='swing'){const[a,b]=pos(e.c),t=pos(e.to),q=k<.4?-k*.35:Math.sin((k-.4)/.6*Math.PI)*.45;x=lerp(a,t[0],q);y=lerp(b,t[1],q)}
   else if(e.k==='shot'||e.k==='lob'||e.k==='beam'){const q=Math.sin(Math.min(1,k*3)*Math.PI)*3;x-=(R.DX[e.d||0]-R.DY[e.d||0])*q;y-=(R.DX[e.d||0]+R.DY[e.d||0])*q*.7}
   else if(e.k==='dmg'){sx=(k*30|0)%2?1.5:-1.5}else if(e.k==='rise'){z=(1-ez(k))*-1}}
  else if(an&&an.e.k==='rise'&&an.e.c===u.c)z=-(1-ez(an.k))*18;else if(an&&an.e.k==='die'&&an.e.i===u.i){}else if(an&&an.e.k==='swap'&&u.c===an.e.to&&u.i!==an.e.i){const[a,b]=pos(an.e.to),[c,d]=pos(an.e.c);x=lerp(a,c,an.k);y=lerp(b,d,an.k);z=0}
  return[x+sx,y,z]}
function drawUnit(s,u,f){const[x,y,z]=unitAt(u),fl=u.fl&&!u.ic&&!u.wr,wat=s.ter[u.c]===T.WATER&&!fl,hop=fl?4+Math.sin(time*2.4+u.i)*1.5:0,dying=an&&an.e.k==='die'&&an.e.i===u.i;
  const big=u.ld||u.kind==='bomb';const sh=frame('sh'+(fl?1:big?2:0),()=>{const p=new P(40,22);p.ell(20,11,fl?9:big?15:12,fl?5:big?9:7,0x0c0812,fl?80:110);return p});if(!wat)put(sh,x-20,y-10,z<0?.4:1);
  const hurtNow=an&&an.e.k==='dmg'&&an.e.i===u.i&&an.k<.5;const im=figure(u,f,rotOf(u),hurtNow?'h':u.ic?'i':'');let dy=wat?5:0;
  if(dying&&an.k>.05){const k=an.k;g.globalAlpha=1-k;put(im,x-29,y-46-k*4);g.globalAlpha=1;return}
  if(z<0){/* comes out of the ground */const h=im.height+Math.round(z*1.4);g.save();g.beginPath();g.rect(OX+(x-40)*K,OY+(y-70)*K,80*K,(70+5)*K);g.clip();put(im,x-29,y-46-z*1.6);g.restore();return}
  if(wat){g.save();g.beginPath();g.rect(OX+Math.round(x-40)*K,OY+Math.round(y-70)*K,80*K,72*K);g.clip();put(im,x-29,y-46+dy);g.restore();const w=frame('rip'+(f&1),()=>{const p=new P(34,10);for(let i=0;i<34;i++){const q=Math.round(4+Math.sin(i*.5+(f&1)*2)*1);if((i+(f&1)*3)%7<5&&i>3&&i<31)p.set(i,q,0xbfe8ee)}return p});put(w,x-17,y-3);}
  else put(im,x-29,y-46-z-hop);
  if(u.ic){const q=frame('iceb',()=>{const p=new P(40,34);p.poly([[20,33],[2,22],[2,12],[20,1],[38,12],[38,22]],0x9adcf0,70);p.line(2,12,20,22,0xe8fbff,200);p.line(38,12,20,22,0xe8fbff,200);p.line(20,22,20,33,0xe8fbff,200);p.line(2,12,2,22,0xe8fbff,170);p.line(38,12,38,22,0xe8fbff,170);p.line(20,1,2,12,0xffffff,220);p.line(20,1,38,12,0xffffff,220);p.line(2,22,20,33,0xe8fbff,200);p.line(38,22,20,33,0xe8fbff,200);p.line(8,17,8,21,0xffffff,220);return p});put(q,x-20,y-24)}
  if(u.sh){const q=frame('shl'+(f&1),()=>{const p=new P(44,46);for(let i=0;i<120;i++){const a=i/120*6.283;p.set(22+Math.cos(a)*18,23+Math.sin(a)*20,(i+f*7)%20<6?0xffffff:0x8fe0f4,230);p.set(22+Math.cos(a)*17,23+Math.sin(a)*19,0x8fe0f4,120)}return p});put(q,x-22,y-40-hop)}
  if(u.fi&&!u.ic)put(frame('fl'+(((time*9|0)+u.i)%8),()=>LAND.flame(((time*9|0)+u.i)%8)),x-20,y-33-hop,.92);
  if(u.ac){const q=frame('drip'+(f&3),()=>{const p=new P(26,28);const R_=PX.rng(5);for(let i=0;i<9;i++){const a=R_()*22,b=(R_()*20+(f&3)*4)%26;p.rect(2+a,b,1,2,0xb6e05a);p.set(2+a,b,0xf0ffb0)}return p});put(q,x-13,y-30-hop)}
  if(R.held(s,u)&&!fl){const q=frame('rootw',()=>{const p=new P(36,18);for(const[a,b,c,d]of[[2,12,12,5],[34,12,24,4],[8,17,16,10],[28,17,20,9],[18,17,18,8]]){p.line(a,b,c,d,0x7a6238);p.line(a,b-1,c,d-1,0xa88a52)}return p.outline(0x2a1c14)});put(q,x-18,y-13)}
  if(u.mark&&!an)put(sgn('crown'),x-6,y-54-hop-(u.ld?8:0)+Math.round(Math.sin(time*3)))
  if(u.au){const q=frame('au'+(f&3),()=>{const p=new P(48,34);for(let i=0;i<90;i++){const a=i/90*6.283;if((i+f*3)%12<7)p.set(24+Math.cos(a)*22,17+Math.sin(a)*15,0xffd23a,170)}return p});put(q,x-24,y-17,.8)}}
/* health as little lights; [d] how many go out */
function bar(x,y,hp,mx,d,foe,arm){const n=Math.min(mx,9),w=n*4+1,im=frame('b'+[hp,mx,Math.min(d,hp),foe,arm,d?(time*4|0)&1:0].join(),()=>{const p=new P(w+(arm?6:0),6);p.rect(0,0,w,6,0x140e18);for(let i=0;i<n;i++){const on=i<hp,go=on&&i>=hp-d;p.rect(1+i*4,1,3,4,on?(go?((time*4|0)&1?0xffffff:0x8a2a2a):foe===2?0xffd24a:foe?0xf05a48:0x7fe05a):0x3a3242);if(on&&!go)p.rect(1+i*4,1,3,1,foe===2?0xfff0a0:foe?0xffa090:0xd0ffb0)}if(arm)p.rect(w+1,1,4,3,0xc8ccd6).rect(w+2,4,2,1,0xc8ccd6);return p});put(im,x-(w>>1),y)}
function lineDots(a,b,arc,col,ph){const[x0,y0]=pos(a),[x1,y1]=pos(b),L=Math.hypot(x1-x0,y1-y0),n=Math.max(3,L/6|0);g.fillStyle=col;for(let i=0;i<n;i++){const k=(i+ph)/n;if(k>1)break;const x=lerp(x0,x1,k),y=lerp(y0,y1,k)-(arc?Math.sin(k*Math.PI)*(16+L*.24):8);g.fillStyle='#1a1018';g.fillRect(OX+(Math.round(x)-1)*K,OY+(Math.round(y)-1)*K,4*K,4*K);g.fillStyle=col;g.fillRect(OX+Math.round(x)*K,OY+Math.round(y)*K,2*K,2*K)}}
function draw(){const s=V.s;if(!s)return;const af=(time*5|0)%8,ff=(time*3.2|0)%4;g.setTransform(1,0,0,1,0,0);g.imageSmoothingEnabled=false;fog(s.isl);const ox=OX,oy=OY;if(shake>0){OX+=Math.round((Math.random()-.5)*shake*K);OY+=Math.round((Math.random()-.5)*shake*K)}else OY+=lite?0:Math.round(Math.sin(time*.7)*1)*K;
  ground(s,lite?0:af);
  /* flat signs */
  if(s.env&&V.env&&!an)for(const c of s.env.c){const[x,y]=pos(c);put(MARK[ENVM[s.env.k]||'fall'](),x-HW,y-HH)}
  if(V.zone)for(const c of V.zone){const[x,y]=pos(c);put(MARK.zone(),x-HW,y-HH)}
  if(!an)for(const it of V.intents)for(const c of it.cells){const[x,y]=pos(c);put(MARK[it.hot?'foe2':'foe'](),x-HW,y-HH,it.hot?1:.8)}
  if(!an)for(const c in V.mark){const[x,y]=pos(+c);const m=V.mark[c];put(MARK[m](),x-HW,y-HH)}
  if(s.obj&&!an)for(const c of s.obj.cells)if(s.ter[c]===T.HOUSE){const[x,y]=pos(c);put(MARK.good(),x-HW,y-HH)}
  if(V.sel>=0&&!an){const[x,y]=pos(V.sel);put(MARK.sel(),x-HW,y-HH,.65+.35*Math.sin(time*5))}if(V.cur>=0&&!an){const[x,y]=pos(V.cur);put(MARK.cur(),x-HW,y-HH)}
  /* standing things, far ones first */
  const by={};for(const u of s.u)if(u.c>=0&&!u.dead){let c=u.c;if(an&&an.e.i===u.i&&an.e.path){const n=an.e.path.length-1;c=an.e.path[Math.min(n,Math.ceil(an.k*n))]}else if(an&&an.e.i===u.i&&an.e.to>=0&&'push dash leap fly'.includes(an.e.k)){const a=an.e.c,b=an.e.to;c=cx(a)+cy(a)>cx(b)+cy(b)?a:b}(by[c]||(by[c]=[])).push(u)}
  for(let k=0;k<15;k++)for(let xx=0;xx<8;xx++){const yy=k-xx;if(yy<0||yy>7)continue;const c=C(xx,yy),t=s.ter[c],[x,y]=pos(c);
   if(s.item[c]){const q=s.item[c];put(frame('it'+q,()=>LAND.item(q)),x-22,y-36+(q===3?Math.round(Math.sin(time*2)):0))}
   if(t===T.ROCK)put(frame('pk'+[s.isl,c%3,s.thp[c]<2?1:0],()=>LAND.peak(s.isl,c%3,s.thp[c]<2)),x-24,y-42);
   else if(t===T.FOREST)put(frame('wd'+[s.isl,c%4],()=>LAND.woods(s.isl,c%4)),x-24,y-38);
   else if(t===T.HOUSE){const kk=s.isl===4?4:s.dec[c],anm=kk===11||kk===13||kk===4,hf=lite?0:anm?(kk===11?af:af>>1&1):0;put(frame('hs'+[s.isl,kk,s.thp[c]>1?2:1,hf,c%3],()=>LAND.house(s.isl,kk,s.thp[c]>1?2:1,hf,c%3)),x-26,y-48);if(s.hs[c])put(frame('hsh'+s.hs[c],()=>{const p=new P(48,48);const q=s.hs[c]===1?0x9adcf0:0x8fe0f4;p.ell(24,26,21,20,q,60);for(let i=0;i<130;i++){const a=i/130*6.283;p.set(24+Math.cos(a)*21,26+Math.sin(a)*20,i%16<5?0xffffff:q,220)}return p}),x-24,y-36)}
   else if(s.dec[c]===1&&!by[c])put(frame('rn'+s.isl+c%2,()=>LAND.ruin(s.isl,c%2)),x-24,y-32);else if(s.dec[c]===2&&!by[c]&&t===0)put(frame('rb'+s.isl+c%2,()=>LAND.rubble(s.isl,c%2)),x-24,y-32,.9);
   if(s.fire[c]&&t!==T.HOUSE)put(frame('fl'+((af+c)%8),()=>LAND.flame((af+c)%8)),x-20,y-31);
   if(by[c])for(const u of by[c])drawUnit(s,u,lite?0:(ff+u.i)&3);
   if(V.ghost&&V.ghost.c===c){const u=V.ghost.u;put(figure(u,0,rotOf(u),''),x-29,y-46-(u.fl?4:0),.62)}
   if(s.smoke[c])put(frame('sm'+((af+c)%8),()=>LAND.smoke((af+c)%8)),x-24,y-34,by[c]?.72:.9)}
  /* what hangs over the board */
  if(!an){const ph=(time*1.6)%1;for(const it of V.intents){if(it.from!=null&&it.to!=null&&it.from!==it.to){lineDots(it.from,it.to,it.arc,it.hot?'#ffd0b8':'#ff6a50',ph);if(!it.arc&&(R.X(it.from)===R.X(it.to)||R.Y(it.from)===R.Y(it.to))){const d=R.dirTo(it.from,it.to),a=pos(it.from),q=.62+(ph>.5?.06:0);put(arrow(d,'r'),a[0]-22+(R.DX[d]-R.DY[d])*HW*q,a[1]-18+(R.DX[d]+R.DY[d])*HH*q)}}}
   if(V.env&&s.env){for(const c of s.env.c){const[x,y]=pos(c);const q=sgn(ENVI[s.env.k]||'skull');put(q,x-(q.width>>1),y-(q.height>>1)-1,.55+.45*Math.sin(time*4+c))}if(s.env.k==='wind')for(const c of[18,21,42,45]){const[x,y]=pos(c),k=(time*.8+c*.13)%1;put(arrow(s.env.d,'w'),x-22+(R.DX[s.env.d]-R.DY[s.env.d])*k*16,y-18+(R.DX[s.env.d]+R.DY[s.env.d])*k*12,Math.sin(k*Math.PI)*.75)}}
   for(const c of s.sp){if((time*1.5+c.c*.3)%2<1.2)continue;const[x,y]=pos(c.c);dot(x-6+(time*31+c.c*7)%12,y-4-(time*13%9),'#ff9a4a',1);dot(x-4+(time*17+c.c*3)%9,y-2-(time*19%11),'#8a4a3a',1)}
   for(const a of V.arrows){const[x,y]=pos(a.c);const k=Math.round(Math.sin(time*6));const q=arrow(a.d,a.bump?'r':'y');put(q,x-22+(R.DX[a.d]-R.DY[a.d])*(11+k),y-18+(R.DX[a.d]+R.DY[a.d])*(8+k)-6)}}
  let no=0;if(!V.bare)for(const u of s.u){if(u.c<0||u.dead)continue;const[x,y,z]=unitAt(u);if(z<0||an&&an.e.k==='die'&&an.e.i===u.i)continue;const top=y-(u.ld?56:u.kind==='bomb'?50:u.minor||u.s===2&&u.kind!=='wagon'?30:42)-z;if(!u.wr){const d=an?0:(V.pips[u.i]||0);bar(x,top,u.hp,u.mx,d,u.s===0?0:u.s===2?2:1,u.ar||u.s===1&&!u.au&&R.aura(s,'shell')?1:0)}
    if(!an&&u.s===1&&u.q&&!u.minor&&V.order){no++;const n=num(no,0xffb0a0);put(n,x+12,y-6)}
    let ix=x-14;if(!an){for(const[k,i]of[['fi','fire'],['ac','acid'],['ic','ice']])if(u[k]&&V.hot===u.c){const q=sgn(i);put(q,ix,top-13);ix+=q.width}if(V.skull[u.i]){const q=sgn('skull');put(q,x-(q.width>>1),top-13+Math.round(Math.sin(time*7)))}}}
  if(!an&&!V.bare)for(let c=0;c<64;c++)if(s.ter[c]===T.HOUSE){const[x,y]=pos(c),d=V.threat[c]||0;bar(x,y-(s.dec[c]===13?56:s.dec[c]===0?34:42),s.thp[c],s.thp[c],d,2,0)}
  fx();OX=ox;OY=oy}
/* ---- flying bits and things that happen ---- */
const spark=(c,n,cols,o={})=>{if(lite)n>>=1;const[x,y]=pos(c);for(let i=0;i<n&&parts.length<220;i++){const a=Math.random()*6.283,v=(o.v||26)*(.4+Math.random());parts.push({x:x+(Math.random()-.5)*(o.w||8),y:y-(o.h??10)+(Math.random()-.5)*6,vx:Math.cos(a)*v,vy:Math.sin(a)*v*.6-(o.up||18),g:o.g??70,t:0,l:(o.l||.5)*(.6+Math.random()*.7),c:css(cols[i%cols.length]),s:Math.random()<(o.big||.35)?2:1})}};
function fx(){if(an&&an.d)an.d(an.k);for(const p of parts){g.globalAlpha=Math.min(1,(p.l-p.t)/p.l*2);dot(p.x,p.y,p.c,p.s)}g.globalAlpha=1;for(const f of floats){const k=f.t/f.l;put(f.im,f.x-(f.im.width>>1),f.y-12-k*14,k>.6?(1-k)/.4:1)}}
const floatN=(c,n,col,sign)=>{const[x,y]=pos(c);floats.push({x,y:y-26,im:sign?sgn(sign):num(n,col),t:0,l:.8})};
const projectile=(e,arc,col,big)=>k=>{const[x0,y0]=pos(e.c),[x1,y1]=pos(e.to),L=Math.hypot(x1-x0,y1-y0),q=arc?Math.max(0,(k-.12)/.88):k;const x=lerp(x0,x1,q),y=lerp(y0,y1,q)-14-(arc?Math.sin(q*Math.PI)*(20+L*.35):0);for(let i=4;i>0;i--){const z=Math.max(0,q-i*.035),tx=lerp(x0,x1,z),ty=lerp(y0,y1,z)-14-(arc?Math.sin(z*Math.PI)*(20+L*.35):0);g.globalAlpha=.7-i*.14;dot(tx,ty,css(col[1]),2)}g.globalAlpha=1;const s=big||3;g.fillStyle='#140e18';g.fillRect(OX+Math.round(x-s/2-1)*K,OY+Math.round(y-s/2-1)*K,(s+2)*K,(s+2)*K);g.fillStyle=css(col[0]);g.fillRect(OX+Math.round(x-s/2)*K,OY+Math.round(y-s/2)*K,s*K,s*K);dot(x-s/2,y-s/2,'#ffffff',1)};
const COL={ball:[0x9aa2b2,0xffe0a0],mud:[0x8a6a48,0x5a4030],acid:[0xb6e05a,0x6f9230],coal:[0xff8a2a,0xffd45a],spark:[0xfffbd0,0xffe05a],hook:[0xc9963e,0x8a5e3a],rock:[0x9a948a,0x6a645a],bell:[0xd9a441,0xfff0b0],seed:[0xb8dc6a,0x6f8a42],ice:[0xd8f8ff,0x9adcf0],puff:[0xa8a4b4,0x7d798c],wave:[0x8fd4f0,0x3f83a6],needle:[0xe8f0f8,0x9aa2b2],dome:[0xd0fff0,0x8fe0f4],sign:[0xf0dca0,0xb06a86]};
/** What one happening looks like: [seconds, sound, start, while it lasts]. */
function show(e){const k=e.k,c=e.c,big=n=>{if(V.shake!==false)shake=Math.max(shake,n)};switch(k){
 case'walk':return[.085*(e.path.length-1)+.02,e.s.u.find(u=>u.i===e.i)?.s===0?'step':'fstep',null,null,.085];
 case'dash':return[.05*R.dist(e.c,e.to)+.06,'push'];case'push':return[.13,'push'];case'bump':return[.2,'bump',()=>{big(3);spark(c,5,[0xffffff,0xffe0a0])}];case'edge':return[0];
 case'swing':return[.2,'swing'];case'fly':case'swap':return[.26,'swing'];case'leap':return[.28,'swing'];
 case'shot':return[.05+.035*R.dist(e.c,e.to),'shot',()=>{},k2=>{projectile(e,0,COL[e.fx]||COL.ball)(k2);if(e.both>=0)projectile({c:e.c,to:e.both},0,COL[e.fx]||COL.ball)(k2)}];
 case'lob':return[.42,'lob',null,projectile(e,1,COL[e.fx]||COL.rock,4)];
 case'beam':return[.28,'beam',null,k2=>{const[x0,y0]=pos(e.c),[x1,y1]=pos(e.to),n=Math.hypot(x1-x0,y1-y0)/2|0,hot=e.fx==='flame',cs=hot?['#ff8a2a','#fff2b0']:['#8fe0f4','#ffffff'];for(let i=0;i<=n;i++){const q=i/n;if(q>k2*2)break;const x=lerp(x0,x1,q),y=lerp(y0,y1,q)-13;dot(x-1,y-1+(Math.random()*2-1),cs[0],4);dot(x,y,cs[1],2)}}];
 case'arc':return[.3,'arc',null,()=>{let p=e.c;for(const q of e.l){const[a,b]=pos(p),[x,y]=pos(q);for(let i=0;i<=8;i++){const z=i/8;dot(lerp(a,x,z)+(Math.random()*6-3),lerp(b,y,z)-14+(Math.random()*6-3),i&1?'#ffe05a':'#ffffff',2)}p=q}}];
 case'pulse':return[.22,'pulse',null,k2=>{const[x,y]=pos(c),r=8+k2*22;for(let i=0;i<28;i++){const a=i/28*6.283;dot(x+Math.cos(a)*r*1.1,y-6+Math.sin(a)*r*.75,i%3?'#ffe0a0':'#ffffff',2)}}];
 case'call':return[.3,e.fx==='heal'?'heal':e.fx==='bell'?'star':'arc',null,k2=>{const[x,y]=pos(c);if(e.fx==='bolt')bolt(x,y,k2)}];
 case'wind':return[.35,'gust',null,k2=>{for(let i=0;i<26;i++){const q=(i*.37+k2)%1,a=(i*53%300)-150,b=(i*31%240);dot(a+(R.DX[e.d]-R.DY[e.d])*q*90,b+(R.DX[e.d]+R.DY[e.d])*q*65,'#e8f4ff',2)}}];
 case'hit':return[0];
 case'dmg':return[.16,e.s.u.find(u=>u.i===e.i)?.s===0?'clank':'hit',()=>{floatN(c,'-'+e.n,0xff8a70);big(e.n>2?4:2);spark(c,6+e.n*2,e.s.u.find(u=>u.i===e.i)?.s===0?[0xffe0a0,0xc8ccd6,0x8b93a3]:[0x8a6a48,0x6e5844,0xd8c8a0])}];
 case'house':return[.24,'house',()=>{big(6);floatN(c,'-'+e.n,0xffd24a);spark(c,16,[0xeadfc4,0xb8513a,0x5a3b2c,0xffd86a],{up:30,v:34,l:.8})}];case'ruin':return[.2,'ruin',()=>spark(c,22,[0x8a8290,0x5a4a4a,0xeadfc4],{up:26,l:1})];
 case'clank':return[.12,'clank',()=>{floatN(c,0,0xc8ccd6,'armor');spark(c,4,[0xffffff,0xffe05a])}];case'pop':return[.14,'pop',()=>spark(c,14,[0xd8f8ff,0x8fe0f4,0xffffff],{v:40})];
 case'thaw':return[.14,'thaw',()=>spark(c,14,[0xe8fbff,0x9adcf0],{v:36})];case'ice':return[.16,'ice',()=>spark(c,12,[0xffffff,0x9adcf0],{g:-10,up:6})];case'burn':return[.1,'burn',()=>spark(c,8,[0xffc84a,0xff8a2a],{g:-50,up:16})];case'scorch':return[.08,'burn'];
 case'fire':return[.08,'fire',()=>spark(c,8,[0xffc84a,0xff8a2a,0xd8481e],{g:-50})];case'smoke':return[.1,'smoke',()=>spark(c,8,[0xa8a4b4,0x7d798c],{g:-20,up:8})];case'acid':return[.1,'acid',()=>spark(c,8,[0xb6e05a,0xe8ffa0])];
 case'shield':return[.16,'shield'];case'heal':return[.18,'heal',()=>{floatN(c,'+'+e.n,0x9af07a);spark(c,8,[0x9af07a,0xffffff],{g:-40,up:10})}];
 case'die':return[.26,e.how==='drown'?'water':'die',()=>{spark(c,18,e.how==='drown'?[0xbfe8ee,0x5fa8c0,0xffffff]:[0x8a6a48,0x6e5844,0x7a6238,0xd8c8a0],{up:28,v:32,l:.8})}];
 case'wreck':return[.4,'wreck',()=>{big(6);spark(c,26,[0xffc84a,0x8b93a3,0xc9963e,0xff8a2a],{up:36,v:40,l:1})}];
 case'crush':return[.14,'ruin',()=>spark(c,16,[0x8b8790,0x6a645a,0xc8c4c0],{up:24})];case'chip':return[.12,'bump',()=>spark(c,8,[0x8b8790,0xc8c4c0])];case'crack':return[.1,'thaw',()=>spark(c,6,[0xffffff,0x9adcf0])];
 case'melt':case'flood':return[.1,'water',()=>spark(c,10,[0xbfe8ee,0x5fa8c0,0xffffff],{up:26})];case'sink':return[.14,'ruin',()=>{big(4);spark(c,14,[0x5a4c58,0x2f2630],{up:12})}];case'fall':return[.1,'rock'];
 case'boom':return[.26,'boom',()=>{big(7);spark(c,28,[0xfff2b0,0xffc84a,0xff8a2a,0x4e4a5c],{v:52,up:20,l:.6,big:.7})},k2=>{if(k2>.5)return;const[x,y]=pos(c),r=6+k2*30;g.globalAlpha=.9;for(let i=0;i<22;i++){const a=i*2.4,q=r*Math.sqrt(i/22);dot(x+Math.cos(a)*q-1,y-10+Math.sin(a)*q*.75,i%3?'#ffc84a':'#fff6d0',3)}g.globalAlpha=1}];
 case'bolt':return[.24,'arc',()=>big(5),k2=>{const[x,y]=pos(c);bolt(x,y,k2)}];case'rock':return[.3,'rock',()=>big(4),k2=>{const[x,y]=pos(c),z=(1-k2*k2)*120;for(let i=0;i<9;i++)dot(x-4+i%3*3,y-10-z+(i/3|0)*3,i%2?'#9a948a':'#6a645a',3)}];
 case'env':return[.25,e.e==='wind'?'gust':e.e==='belt'?'wind':null];case'rise':return[.34,'rise',()=>{big(3);spark(c,14,[0x7d5638,0x5a3b2c,0xa87840],{up:24,h:2})}];case'crackle':return[.12,'crackle',()=>spark(c,6,[0xff8a3a,0x5a3b2c],{h:2})];
 case'block':return[.22,'block',()=>{big(3);spark(c,10,[0x7d5638,0xffe0a0],{h:2})}];case'web':return[.14,'web'];case'aim':return[.05,'sel'];case'crate':return[.2,'star',()=>floatN(c,0,0,'core')];case'turn':return[.2,'wind',()=>floatN(c,0,0,'undo')];
 case'turnof':return[.12];case'fizzle':return[.12,null,()=>floatN(c,0,0,'cross')];case'phase':return[.3,e.n==='foes'?'foes':e.n==='you'?'turn':null];case'gone':return[.2,'star'];case'lay':return[.1,'tap'];case'end':return[.35];default:return[0]}}
const bolt=(x,y,k)=>{if(k>.7&&(k*20|0)%2)return;let a=x+18,b=y-150;for(let i=0;i<13;i++){const n=x+(12-i)*1.5+(Math.random()*12-6)*(i<12?1:0),m=y-150+i*12;for(let j=0;j<5;j++)dot(lerp(a,n,j/5),lerp(b,m,j/5),j&1?'#ffffff':'#ffe05a',2);a=n;b=m}};
/** Shows a list of happenings one after the other, then calls [done]. */
function play(l,done,on){queue=l.slice();ends=done;V.on=on;nextEv()}
function nextEv(){an=null;while(queue.length){const e=queue.shift();const[d,snd,st,wh,stepT]=show(e);if(V.on)V.on(e);if(!d){V.s=e.s;continue}if(snd)A.play(snd);if(st)st();
   /* things that come up are already there while they rise; the rest still shows the board as it was */
   if(e.k==='rise'||e.k==='turnof'||e.k==='phase'||e.k==='dmg'&&0)V.s=e.s;if(e.i!=null&&e.d!=null&&'swing shot lob beam dash walk'.includes(e.k)){const u=V.s.u.find(u=>u.i===e.i);if(u)u.d=e.d}if(e.k==='walk'){const u=V.s.u.find(u=>u.i===e.i);if(u&&e.path.length>1)u.d=R.dirTo(e.path[e.path.length-2],e.path[e.path.length-1])}
   an={e,t:0,dur:d,k:0,d:wh,sn:snd,st:stepT};face(e);return}
 if(ends){const d=ends;ends=null;dirty=true;d()}}
/* the way a figure looks is kept on the copies, the rules never see it */
const facing={};const face=e=>{for(const u of V.s.u)if(u.d!=null&&u.kind!=='wagon')facing[u.i]=u.d;else if(facing[u.i]!=null&&u.kind!=='wagon')u.d=facing[u.i]};
function adopt(s){V.s=R.clone(s);for(const u of V.s.u)if(facing[u.i]!=null&&u.kind!=='wagon')u.d=facing[u.i];dirty=true}
const clearFacing=()=>{for(const k in facing)delete facing[k]};
function tick(dt){time+=dt;if(jobs.length){const j=jobs.shift();if(!pic.has(j.k))makeFig(j.k,j.u,j.f,j.rot,j.v)}
  if(shake>0)shake=Math.max(0,shake-dt*22);for(const p of parts){p.t+=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=p.g*dt}parts=parts.filter(p=>p.t<p.l);for(const f of floats)f.t+=dt;floats=floats.filter(f=>f.t<f.l);
  if(an){const o=an.t;an.t+=dt*speed;an.k=Math.min(1,an.t/an.dur);if(an.st&&an.sn&&(an.t/an.st|0)>(o/an.st|0)&&an.k<1)A.play(an.sn);if(an.k>=1){const e=an.e;V.s=e.s;face(e);nextEv()}}}
return{V,init,resize,draw,tick,play,adopt,pick,where,clearFacing,frame,figure,sgn,get busy(){return!!an||queue.length>0},get K(){return K/dpr},set speed(v){speed=v},set lite(v){lite=v;dirty=true},get lite(){return lite},get still(){return!an&&!parts.length&&!floats.length&&!jobs.length&&shake<=0},skip(){if(queue.length||an){const l=queue.length?queue[queue.length-1].s:an.e.s;queue=[];an=null;V.s=l;face();if(ends){const d=ends;ends=null;d()}}},pos,arrow,num,get pics(){return pic.size}}})();
