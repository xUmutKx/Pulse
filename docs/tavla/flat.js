/* Tavla, drawn flat: the open box with its inlaid points. */
{const F=Flat,Z=F.P;F.tagAt={x:-30,z:-4.6};F.view=tall=>({mid:1,...(tall?{w:8.35,h:14.3,z:.2,low:60,top:54}:{w:15.1,h:8.9})});F.plain=1;
Z.tav={w:27.6,h:15.9,y:-.01,sh:0,d(x){const L=6*P,ol=L+BAR/2+.7,ov=VH+.7,box=(X,Y,w,h,c,s,r=.15)=>{F.rr(x,X,Y,w,h,r);F.fs(x,F.css(c),0);x.save();x.clip();F.wood(x,X,Y,w,h,c,s);x.restore();F.rr(x,X,Y,w,h,r);F.fs(x,null,.1)};
  x.fillStyle='rgba(16,8,5,.35)';F.rr(x,.2+OUT/2-ol/2+.4,.22,ol+OUT+.9,ov*2,.3);x.fill();box(0,0,ol*2,ov*2,0x6b3719,3,.3);F.rr(x,0,0,ol*2-.7,ov*2-.7,.16);F.fs(x,null,.08,'#e0b661');
  for(const s of[-1,1]){const X=s*(L/2+BAR/2);box(X,0,L,VH*2,0xd3a86f,7+s,.05);for(const e of[-1,1])F.line(x,[[X-L/2+.3,e*.42],[X+L/2-.3,e*.42]],.06,'#8a5426');for(let k=0;k<8;k++){const a=k/8*TAU,C=Math.cos,N=Math.sin,q=k&1?.34:.52;F.po(x,[[X,0],[X+C(a+.39)*.2,N(a+.39)*.2],[X+C(a)*q,N(a)*q],[X+C(a-.39)*.2,N(a-.39)*.2]]);F.fs(x,k&1?'#9a3b2a':'#4a2612',.03)}}
  // the points: three woods one inside the other
  for(let c=0;c<12;c++)for(const s of[-1,1]){const u=colU(c),dark=(c+(s>0?1:0))&1,tri=(w,l,f,lw)=>{F.po(x,[[u-w,s*VH],[u+w,s*VH],[u,s*(VH-l)]]);F.fs(x,f,lw)};tri(P*.47,5.9,dark?'#5a2b18':'#f3e2b8',.075);tri(P*.32,4.25,dark?'#a8472e':'#d8ad6c',.045);tri(P*.14,2,dark?'#efcf8a':'#6b3719',.04)}
  box(0,0,BAR-.1,VH*2,0x5a2c14,5,.06);for(const s of[-1,1]){F.rr(x,0,s*4.9,BAR*.74,.5,.1);F.fs(x,'#dba941',.07);for(const e of[-.45,.45]){x.beginPath();x.arc(e,s*4.9,.07,0,TAU);x.fillStyle='#6b4a12';x.fill()}}
  box(OUT,0,1.85,ov*2,0x4d2612,9,.16);for(const s of[-1,1]){F.rr(x,OUT,s*(ov/2+.02),1.5,ov-.6,.1);F.fs(x,'#2d1409',.05)}}};
Z.man={...F.disc(CR),on:.42,ob:.34,edge(x,c){F.rr(x,0,0,2*CR,.33,.1);F.fs(x,F.css(c),.06);F.line(x,[[-CR+.12,-.06],[CR-.12,-.06]],.05,F.sh(c,1.45));F.line(x,[[-CR+.12,.08],[CR-.12,.08]],.04,F.sh(c,.6))}};
Z.ring=F.ring(CR-.1,.13);Z.dot=F.dot(.26);
if(T.cam)T.shape()}
