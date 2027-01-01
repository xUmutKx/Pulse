/* Misprint: one sheet on the press, drawn whole. Used by the game and by the tool that makes its pictures. */
(function(G){const A=G.Art,R=G.Rules;
const ORDER={iron:0,water:1,thorn:2,wall:3,fire:3,stone:4,moon:4,fox:6,hare:7,type:5};
let pap=null,papKey='';
/** Where the sheet lies in the room that is left. */
function place(S,box){const k=.62*2,cell=Math.max(12,Math.floor(Math.min(box[2]/(S.w+k),box[3]/(S.h+k),box[4]||150)));const m=Math.round(cell*.62);return{cell,m,x:Math.round(box[0]+(box[2]-(S.w*cell+2*m))/2),y:Math.round(box[1]+(box[3]-(S.h*cell+2*m))/2)}}
/** o: {S,L laws,prev Map id->{x,y},p 0..1 how far the step is, hit Map id->0..1 pressed just now, bits [], shake, tint, seed} */
function sheet(c,at,o){const{S,L}=o,{cell,m}=at,k=S.w+','+S.h+','+cell+','+o.tint;if(papKey!==k){pap=A.paper(S.w,S.h,cell,o.tint,S.w*31+S.h);papKey=k}
  c.save();c.translate(at.x,at.y+(o.shake||0));c.fillStyle='#00000055';c.fillRect(cell*.09,cell*.13,pap.W,pap.H);c.fillStyle='#d8c9a8';c.fillRect(cell*.03,cell*.05,pap.W,pap.H);c.drawImage(pap.q,0,0);c.translate(m,m);
  const e=o.p==null?1:1-(1-o.p)*(1-o.p),list=S.o.slice().sort((a,b)=>ORDER[a.k]-ORDER[b.k]||a.y-b.y);
  // words that have just been printed leave a breath of ink around
  for(const q of list){const b=o.prev&&o.prev.get(q.id),x=(b?b.x+(q.x-b.x)*e:q.x)*cell,y=(b?b.y+(q.y-b.y)*e:q.y)*cell;let im,s=1;
    if(q.k==='type'){const lit=L.lit.has(q.id),h=o.hit&&o.hit.get(q.id)||0;im=A.piece(q.w,lit,q.s,G.Words.split(q.w),cell,q.id%3);s=1-h*.16;if(h>.02){c.fillStyle='rgba(200,55,31,'+h*.28+')';c.beginPath();c.arc(x+cell/2,y+cell/2,cell*(.78-h*.16),0,7);c.fill()}}
    else im=A.thing(q.k,cell,q.k==='wall'||q.k==='water'||q.k==='iron'?(q.x*3+q.y*5)%4:q.id%2);
    const live=q.k==='hare'||q.k==='fox',mv=b&&(b.x!==q.x||b.y!==q.y);c.save();c.translate(x+cell/2,y+cell/2);
    if(live){if(q.d===3)c.scale(-1,1);if(mv&&e<1)c.translate(0,-Math.sin(e*Math.PI)*cell*.16)}
    if(!live&&q.k!=='type'&&q.k!=='iron'&&has(L,q,'me')){c.fillStyle='#c8371f';for(let i=0;i<4;i++){c.save();c.rotate(i*Math.PI/2);c.beginPath();c.moveTo(-cell*.48,-cell*.48);c.lineTo(-cell*.24,-cell*.48);c.lineTo(-cell*.48,-cell*.24);c.fill();c.restore()}}
    if(q.k==='type'&&!q.s){c.fillStyle='#00000030';c.fillRect(-cell*.44,-cell*.36,cell*.97,cell*.92)}
    if(s!==1)c.scale(s,s);c.drawImage(im,-cell/2,-cell/2);c.restore()}
  if(o.bits)for(const b of o.bits){const u=b.t/b.l;c.globalAlpha=1-u;c.fillStyle=b.c;c.beginPath();c.arc((b.x+b.vx*u)*cell,(b.y+b.vy*u+b.g*u*u)*cell,b.r*cell*(1-u*.5),0,7);c.fill();c.globalAlpha=1}
  c.restore()}
const has=(L,o,p)=>!!(L.is[o.k]&&L.is[o.k].has(p));
/** The strip of proofs: all that is true on this sheet just now. */
function strip(c,x,y,w,h,L,title){const u=Math.min(w/8.5,h/3.2),lh=Math.min(u*.98,(h-u*1.85)/Math.max(L.lines.length,1)),H=Math.min(h,u*1.55+lh*L.lines.length+u*.3);c.save();c.translate(x,y);c.fillStyle='#00000050';c.fillRect(4,6,w,H);c.fillStyle=A.INK.paper;c.beginPath();c.moveTo(0,0);c.lineTo(w,0);c.lineTo(w,H);const n=Math.round(w/12);for(let i=n;i>=0;i--)c.lineTo(i*w/n,H+(i%2?5:0));c.closePath();c.fill();
  c.fillStyle=A.INK.red;A.set(c,title,u*.5,u*.42,w-u,u*.5,A.INK.red,1.2,0);c.fillRect(u*.5,u*1.18,w-u,1.5);
  L.lines.forEach((l,i)=>{const s=l.map(q=>q),yy=u*1.42+i*lh,hh=lh*.56;const ws=s.map(q=>q==='>'||q==='&'?8.4:A.wide(G.Words.plain(q))+1.2),W=ws.reduce((a,b)=>a+b,0),sx=Math.min((w-u)/W,hh/7*1.15);let p=u*.5;s.forEach((q,j)=>{const ww=ws[j]*sx;if(q==='>'||q==='&'){c.save();c.translate(p+ww/2-sx*.6,yy+hh/2);const z=Math.min(ww*1.05,hh*1.75)/100;c.scale(z,z);c.translate(-50,-50);q==='>'?A.hand(c,A.INK.ochre,A.INK.paper):A.amp(c,A.INK.ochre);c.restore()}else A.set(c,G.Words.plain(q),p,yy,ww-sx*1.2,hh,R.isP(q)?A.INK.red:A.INK.black,1.15,0);p+=ww})});c.restore();return H}
/** A big stamp of the press: the sheet is good. */
function seal(c,x,y,r,txt,u){c.save();c.translate(x,y);c.rotate(-.16);const s=u<1?2.2-1.2*u*u:1;c.scale(s*r/100,s*r/100);c.globalAlpha=Math.min(1,u*1.6);c.strokeStyle=A.INK.red;c.lineWidth=7;c.strokeRect(-118,-46,236,92);c.lineWidth=2.5;c.strokeRect(-108,-36,216,72);c.fillStyle='#efe3cbe8';c.fillRect(-106,-34,212,68);A.set(c,txt,-94,-22,188,44,A.INK.red,1.2);c.restore()}
/** The title: big wooden letters on the bed, one of them the wrong way up, and the hare that walked off. */
function title(c,W,H,box,word,turned,sub){const[x,y,w,h]=box,n=word.length,rows=word.split(' '),most=Math.max(...rows.map(r=>r.length)),s=Math.min(w/most,h/rows.length/1.28);const r=A.rnd(4);rows.forEach((ro,j)=>{const x0=x+(w-ro.length*s)/2;[...ro].forEach((ch,i)=>{const X=x0+i*s,Y=y+(h-rows.length*s*1.28)/2+j*s*1.28,idx=i+(j?rows[0].length:0),tn=idx===turned,red=idx%4===1;c.save();c.translate(X+s/2,Y+s*.62);c.rotate((r()-.5)*.035+(tn?.13:0));c.fillStyle='#00000066';c.fillRect(-s*.45,-s*.52,s*.97,s*1.2);c.fillStyle='#6d4420';c.fillRect(-s*.475,-s*.58,s*.95,s*1.2);c.fillStyle='#d2a468';c.fillRect(-s*.475,-s*.6,s*.95,s*1.12);c.strokeStyle='#7d4f2440';c.lineWidth=s*.012;for(let k=0;k<9;k++){const yy=-s*.56+k*s*.125;c.beginPath();c.moveTo(-s*.47,yy);c.bezierCurveTo(-s*.1,yy+(r()-.5)*s*.1,s*.1,yy+(r()-.5)*s*.1,s*.47,yy);c.stroke()}
    c.fillStyle=red?A.INK.red:A.INK.black;c.fillRect(-s*.43,-s*.555,s*.86,s*1.03);c.fillStyle='#ffffff1c';c.fillRect(-s*.4,-s*.53,s*.8,s*.045);if(tn)c.rotate(Math.PI);const tall=/[İĞÜÖ]/.test(ch),hh=s*(tall?.66:.76),cy=-s*.04;A.set(c,ch,-s*.36,(tn?-cy:cy)-hh/2+(tall&&!tn?s*.05:0),s*.72,hh,A.INK.paper,1.3);c.restore()})});return s}
G.View={place,sheet,strip,seal,title,fresh(){papKey=''}};
if(typeof module!=='undefined')module.exports=G.View;
})(typeof window!=='undefined'?window:globalThis);
