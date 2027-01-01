let c=createCanvas(1500,1100),g=c.getContext('2d');g.fillStyle=STONEC;g.fillRect(0,0,1500,1100);let x=10;
for(const k of ['bed','desk','pot','counter','tray','table','shower','basin','linen','clay','press'])(c2=>{g.drawImage(c2,x,10);x+=c2.width+4})(thing(k));x=10;
for(const k of ['pallet','tools','boxes','gdesk','locker','gbench','weights','bench','lamp','tree','tower','goal'])(c2=>{g.drawImage(c2,x,170);x+=c2.width+4})(thing(k));x=10;
g.drawImage(thing('bed',{s:'d'}),1390,10);g.drawImage(thing('bed',{s:'s'}),1390,170);
[{me:1,skin:0},{g:1,skin:1,face:1},...FOLK].forEach((m,i)=>{for(const d of[0,1,2])g.drawImage(man(m,d,d?1:0),10+i*210+d*68,350)});
for(let i=0;i<5;i++)g.drawImage(man({me:1,skin:0},1,i),10+i*70,460);for(let i=0;i<5;i++)g.drawImage(man({me:1,skin:0},0,i),400+i*70,460);
x=10;for(const m of[0,2,10,8,5,4,1,15,11])g.drawImage(wall(m,1),x+=64,580);for(const d of[1,2,3])g.drawImage(wall(10,1,d),x+=64,580);g.drawImage(hole(),x+=64,580);for(const f of['h','ho','v','vo'])g.drawImage(fence(f),x+=64,580);
for(const k of['cell','plain','staff','yard'])for(const o of[false,true])g.drawImage(doorPic(k,false,o),x=(x+60)%1440,690);g.drawImage(doorPic('yard',true,false),20,690);g.drawImage(doorPic('yard',true,true),84,690);
x=10;for(const k in ITEMS){g.drawImage(icon(k,80),x,800);x+=88}word(g,'HEADCOUNT SAYIM 0123456789',10,900,60,INK);word(g,'ABCDEFGIJKLMNOPQRSTUVWXYZ ÇĞİÖŞÜ!',10,1000,50,RED);
out(c,'/home/claude/t/sheet.png');
for(const[w,h,n]of[[900,630,'pl'],[500,900,'pp']]){const p=createCanvas(w,h);poster(p,w,h);out(p,'/home/claude/t/'+n+'.png')}
