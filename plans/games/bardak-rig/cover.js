/* node cover.js : cover.jpg (English) and cover-tr.jpg (Turkish), 900x630, the game's own drawing */
const mk=require('./play.js'),nc=require('@napi-rs/canvas'),fs=require('fs');(async()=>{
const S={v:1,last:Date.now(),n:10,all:9e9,hand:1,taps:0,h:[6,1,8,2,14,12,0,2],u:{},g:0,met:{},best:0,x:{},laid:0,snd:0};
for(const lang of['en','tr']){const a=await mk({w:900,h:760,dpr:2,lang,save:{bardak:JSON.stringify(S)}});a.g.Room.day=20;a.g.Brew.v=68;a.run(7,()=>{a.g.Brew.v=68});a.g.Room.lvl=.72;a.g.Room.who='cat';a.g.Room.hide=true;a.run(2,()=>{a.g.Brew.v=68});a.g.Room.hold=9;a.g.Room.pour=.2;a.run(.8,()=>{a.g.Brew.v=68;a.g.Room.pour=.2;a.g.Room.hold=1});
 const o=nc.createCanvas(900,630),x=o.getContext('2d');x.drawImage(a.canvas(),0,170,1800,1260,0,0,900,630);
 const e=a.w.document.createElement('canvas');e.width=1800;e.height=1260;const l=a.real(e),y=e.getContext('2d');const A=a.g.Art;A.use(y);A.forget();y.setTransform(2,0,0,2,900,2*168);A.name(...(lang==='en'?['ONE MORE','GLASS']:['BİR BARDAK','DAHA']),510);x.drawImage(l,0,0,900,630);
 fs.writeFileSync(lang==='en'?'cover.jpg':'cover-tr.jpg',o.toBuffer('image/jpeg',86))}process.exit()})()
