const H=require('./h.js'),fs=require('fs'),{createCanvas,loadImage}=require('@napi-rs/canvas');
const sv=f=>({'kirinti.v1':fs.readFileSync(f,'utf8')}),G='/home/claude/pulse/extras/src/arcade/kirinti/';
const save=(cv,f,q=86)=>fs.writeFileSync(f,cv.toBuffer('image/jpeg',q));
const noUI=g=>g.x('UI.frame=()=>{};S.aim=99;S.done=1;TOASTS.length=0');
const near=(g,k,n)=>g.x(`(()=>{const L=LANDS[${n}],X=(L.gx+.5)*PW*16,Y=(L.gy+.5)*PH*16;const o=nearest(${JSON.stringify(k)},X,Y,140);H.x=o.x*16-9;H.y=o.y*16+14;H.way=null;H.f=1;CAM.to=null;CAM.x=H.x;CAM.y=H.y-8;order({o})})()`);
const go=(f,lang='en')=>{const g=H(1280,720,1,lang,sv(f));g.run(.5);g.btn('t0');g.run(.2);g.x('UI.close();Z=4');return g};
// 1: home, everything at work
let g=go('/tmp/save.json');noUI(g);g.x('S.works.forEach(w=>{if(w.k!=="well"){w.q=[{r:0,n:50}];w.p=.3}});S.works.forEach(w=>w.p=.4)');g.x('H.x=(1.5*PW)*16-4;H.y=(1.5*PH)*16+4');near(g,'tree',0);g.x('CAM.to=[1.5*PW*16,1.5*PH*16+4];CAM.t=99;CAM.x=CAM.to[0];CAM.y=CAM.to[1]');g.run(3.1);save(g.cv,G+'promo/1.jpg');
// 2: playing, with everything one sees
g=go('/tmp/save12.json');g.run(3);near(g,'tree',0);g.run(1.45);save(g.cv,G+'promo/2.jpg');
// 3: land comes up
g=go('/tmp/save12.json');noUI(g);g.x('S.inv.coin=60;H.x=(2*PW-1.6)*16;H.y=(1.5*PH)*16;H.f=1;buy(2);CAM.to=[2.18*PW*16,1.5*PH*16];CAM.x=CAM.to[0];CAM.y=CAM.to[1];Z=4');g.run(2);save(g.cv,G+'promo/3.jpg');
// 4, 5: ice and gold
g=go('/tmp/save.json');noUI(g);near(g,'ice',3);g.x('CAM.to=[(LANDS[3].gx+.5)*PW*16,(LANDS[3].gy+.5)*PH*16+4];CAM.t=99;CAM.x=CAM.to[0];CAM.y=CAM.to[1]');g.run(2.2);save(g.cv,G+'promo/4.jpg');
g=go('/tmp/save.json');noUI(g);near(g,'goldrock',4);g.x('CAM.to=[(LANDS[4].gx+.5)*PW*16,(LANDS[4].gy+.5)*PH*16+4];CAM.t=99;CAM.x=CAM.to[0];CAM.y=CAM.to[1]');g.run(2.6);save(g.cv,G+'promo/5.jpg');
for(const[l,f]of[['en','cover.jpg'],['tr','cover-tr.jpg']]){g=H(900,630,1,l,sv('/tmp/save.json'));g.run(.5);g.btn('t0');g.run(.2);g.x('UI.close();Z=3');noUI(g);g.x('S.works.forEach(w=>{w.q=WORKS[w.k].make.length?[{r:0,n:50}]:[];w.p=.4});H.x=1.5*PW*16;H.y=1.5*PH*16+20;H.f=1;CAM.to=[1.5*PW*16,1.5*PH*16-16];CAM.t=99;CAM.x=CAM.to[0];CAM.y=CAM.to[1]');g.run(.5);
 g.x(`(()=>{const L=logo(t('CRUMBS','KIRINTI')),z=900*.8/L.w,X2=X;X2.setTransform(1,0,0,1,0,0);X2.imageSmoothingEnabled=false;X2.fillStyle='#1a0f2644';X2.fillRect(0,0,900,210);X2.fillRect(0,210,900,9);X2.fillRect(0,228,900,4);X2.drawImage(L.c,Math.round(450-L.w*z/2),34,L.w*z,L.h*z);const n=ART.nib[0];X2.drawImage(ART.item.pick4.c,775,420,112,112);X2.drawImage(n.c,600,320,220,286)})()`);save(g.cv,G+f,88)}
// the small picture
g=H(400,400,1,'en');g.run(.1);g.x(`globalThis.IC=canvas(64,64);(()=>{const q=IC.getContext('2d');q.imageSmoothingEnabled=false;const s=draw(64,64,P=>{P.box(0,0,64,64,'#1f8491');for(const[x,y,w]of[[4,8,9],[46,6,12],[2,24,6],[54,26,8],[6,58,10],[44,60,12]])P.box(x,y,w,1,'#58bdb9');P.ball(32,46,30,15,['#e6fbf0']);P.ball(32,46,28,14,[INK]);P.ball(32,47,27,13,['#6d3a49']);P.ball(32,45,27,12,['#9a5b4b']);P.ball(32,43,27,12,['#e6b06a']);P.ball(32,41,27,12,['#5fae52']);P.ball(32,40,27,12,['#b4e06f']);P.ball(32,41,26,11,['#7dc557'])},0);q.drawImage(s.c,0,0);q.drawImage(ART.tree[1].c,0,4);q.globalAlpha=.25;q.drawImage(SHADE(28,8).c,18,46);q.globalAlpha=1;q.save();q.translate(40,34);q.drawImage(ART.item.pick4.c,0,-12,22,22);q.restore();q.drawImage(ART.nib[0].c,8,1,40,52)})()`);
const ic=g.x('IC');for(const[w,f]of[[512,'/home/claude/pulse/docs/site/icons/kirinti.png'],[192,'/home/claude/pulse/app/src/main/assets/gameicons/kirinti.webp']]){const c=createCanvas(w,w),x=c.getContext('2d');x.imageSmoothingEnabled=false;x.drawImage(ic,0,0,w,w);fs.writeFileSync(f,f.endsWith('png')?c.toBuffer('image/png'):c.toBuffer('image/webp',90))}
