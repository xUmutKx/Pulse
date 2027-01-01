/* The cover and the promo pictures, made by the game's own drawing code: node _art/make.js <folder with node_modules/@napi-rs/canvas> */
const path=require('path'),fs=require('fs'),vm=require('vm'),D=path.join(__dirname,'..'),{createCanvas}=require(path.join(path.resolve(process.argv[2]),'node_modules/@napi-rs/canvas'));
global.document={createElement:()=>createCanvas(10,10)};Object.defineProperty(global,'navigator',{value:{language:'en-GB'},configurable:true});for(const f of['data.js','art.js','world.js','view.js'])vm.runInThisContext(fs.readFileSync(path.join(D,f),'utf8'));
global.C=createCanvas;global.jpg=(c,f,q)=>fs.writeFileSync(path.join(D,f),c.toBuffer('image/jpeg',q));
vm.runInThisContext(`{const P=C(1800,1260);poster(P,1800,1260,{base:.76,moon:[.9,.36],tower:4.3});const p=P.getContext('2d');sign(p,'HEADCOUNT',900,84,196);sign(p,'SAYIM',900,326,74,OCHRE,INK);const c=C(900,630);c.getContext('2d').drawImage(P,0,0,900,630);jpg(c,'cover.jpg',84);
const w=C(1280,720);poster(w,1280,720,{base:.74});jpg(w,'promo/1.jpg',84);
fresh();const snap=(n,z)=>{const c=C(1280,720);cam.z=z;cam.low=.2;view(c,1280,720);jpg(c,'promo/'+n+'.jpg',82)},to=m=>{let n=0;while(Math.abs(G.min-m)>.2&&n++<60000){G.counted=true;step(1/30,0,0)}},put=(x,y,d)=>{G.p.x=x;G.p.y=y;G.p.dir=d||0;path=[];act=null};ON.bark=(o,s)=>barks.push({o,s,t:1});
put(16.5,12.5);to(600);put(33,17.100,2);G.hand='clay';cam.mark=reach();barks=[];snap(2,78);
put(20.5,24.5,0);to(872);cam.mark=null;barks=[];put(20.5,24.2,0);snap(3,70);
put(17,12);to(1262);put(17,12);to(1285);put(15.5,7.5);to(1439);G.dummy=true;to(64);put(15.5,6.35,2);G.inv=['digger','snips'];G.dmg[key(15,5)]=62;act={k:'dig',x:15,y:5,t:1.3,hold:1e9,tick(){}};cam.mark=act;cam.low=0;barks=[];snap(4,88);
G.dmg[key(15,5)]=100;put(15.5,3.7,2);G.dmg[key(15,2)]=45;act={k:'dig',x:15,y:2,t:1.3,hold:1e9,tick(){}};cam.mark=act;beams[0].x=20.5;beams[0].y=4;beams[1].x=27;beams[1].y=3.6;Object.assign(G.guards[3],{x:9.5,y:4,a:3.14,dir:3});snap(5,74)}`);
