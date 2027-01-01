/* a grown house, by day and by night, both shapes */
const mk=require('./play.js'),fs=require('fs');(async()=>{
const S={v:1,last:Date.now(),n:4.2e9,all:9e9,hand:1e7,taps:2400,h:[34,26,18,22,15,12,6,3],u:{h00:1,h10:1,b1:1},g:7,met:{post:2,cap:1},best:64,x:{},laid:0,snd:0,cps:1,time:9000};
const shot=(a,n)=>fs.writeFileSync(n,a.canvas().toBuffer('image/png'));
let a=await mk({w:390,h:844,lang:'en',dpr:2,save:{bardak:JSON.stringify(S)}});a.g.start();a.g.Guide.mark('first');a.run(1);a.g.Guest.come();a.run(1);shot(a,'b0.png');
a=await mk({w:1280,h:720,lang:'en',dpr:1,save:{bardak:JSON.stringify(S)}});a.g.start();a.g.Guide.mark('first');a.g.Room.day=30;a.run(6,i=>{if(i%8==0)a.g.press(400,500)});shot(a,'b1.png');a.g.Room.day=250;a.g.S.laid=1;a.run(1);shot(a,'b2.png');console.log(a.errs);
a=await mk({w:800,h:360,lang:'en',dpr:2,save:{bardak:JSON.stringify(S)}});a.g.start();a.g.Guide.mark('first');a.g.Guest.come();a.run(1);shot(a,'b3.png');process.exit()})()
