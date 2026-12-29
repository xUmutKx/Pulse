Object.assign(global,require('../r3.js'),require('../furn.js'));const{Room}=require('../room.js'),{Sheet}=require('./png.js');
const def={kind:'bed',W:150,D:140,wall:['e8c9a0/wp/d99f7c/12','e8c9a0/wp/d99f7c/12'],low:['8fae9a/rv/7d9c8a/6',34],floor:'b98a5a/pk//9',style:{a:'a56a3c',b:'8a5230'},
win:[{s:'l',u:52,w:34,z:40,h:42,sc:7,lace:1},{s:'r',u:92,w:28,z:42,h:38,sc:1,cu:'d9604a/ck/f4e6cc/3'}],door:{s:'l',u:100},
furn:[['bed','r',4],['night','r',50],['ward','l',4,{off:0}],['desk','r',88],['sini','f',90,70,0],['soba','r',122,{off:0}].slice(0,0).length?0:['wshelf','r',54,{z:56,lace:1}]].filter(Boolean),walls:[]};
let t=Date.now();const R=new Room(def,{night:+process.argv[3]||0});console.log(Date.now()-t);t=Date.now();if(process.argv[4])R.setOpen('2:l',1);R.ceil=1;R.compose([]);console.log(Date.now()-t,R.w,R.h);
const s=new Sheet(R.w*3,R.h*3,0xffb7a48f);s.spr({w:R.w,h:R.h,ox:0,oy:0,c:R.out},0,0,3);s.save(process.argv[2]);
