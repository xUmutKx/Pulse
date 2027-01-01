/* Dama, drawn flat: an inlaid board and turned pieces. */
{const F=Flat,P=F.P;F.tagAt={x:-30,z:-4.6};F.view=tall=>({mid:1,...(tall?{w:T.hw-.2,h:T.hd+.4,low:62,z:0}:{})});
P.brd={w:18.3,h:18.3,y:-.01,sh:[17.9,17.9,0,.4],on:-.6,d(x){F.rr(x,0,0,17.9,17.9,.4);F.fs(x,'#5a2f18',0);x.save();x.clip();F.wood(x,0,0,18,18,0x5a2f18,6,120);x.restore();F.rr(x,0,0,17.9,17.9,.4);F.fs(x,null,.13);F.rr(x,0,0,16.95,16.95,.1);F.fs(x,null,.1,'#e0b661');
  for(let i=0;i<64;i++){const r=i>>3,c=i&7,d=(r+c)&1,k=d?0x8c5230:0xf0d9a8,X=(c-3.5)*Q,Y=(r-3.5)*Q;x.fillStyle=F.sh(k,.95+((i*37)%7)*.02);x.fillRect(X-1,Y-1,2,2);x.save();x.translate(X,Y);if(d)x.rotate(PI/2);F.wood(x,0,0,2,2,k,i+5,9);x.restore()}
  x.lineWidth=.045;x.strokeStyle='rgba(33,18,11,.55)';for(let i=1;i<8;i++){x.beginPath();x.moveTo(-8,(i-4)*2);x.lineTo(8,(i-4)*2);x.moveTo((i-4)*2,-8);x.lineTo((i-4)*2,8);x.stroke()}x.lineWidth=.1;x.strokeStyle=F.ink;x.strokeRect(-8,-8,16,16);for(const a of[-1,1])for(const b of[-1,1]){F.ci(x,a*8.48,b*8.48,.24,a+b);F.fs(x,'#e0ae45',.06)}}};
P.man={...F.disc(CR),on:TOP};
P.king={...F.disc(CR,(x,c)=>{const l=[[-.46,.26],[-.52,-.22],[-.22,.02],[0,-.38],[.22,.02],[.52,-.22],[.46,.26]];F.po(x,l);F.fs(x,'#f0b32c',.06);F.line(x,[[-.4,.13],[.4,.13]],.04,'#9a6410');for(const[a,b]of[[-.52,-.25],[0,-.42],[.52,-.25]]){x.beginPath();x.arc(a,b,.075,0,TAU);F.fs(x,'#ffe08a',.04)}}),on:TOP};
P.ring=F.ring(CR+.1,.14);P.dot=F.dot(.28);P.sq=F.sq(Q-.06,.45);
if(T.cam)T.shape()}
