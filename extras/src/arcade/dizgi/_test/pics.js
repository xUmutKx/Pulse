/* Makes cover.jpg and promo/1..5.jpg with the game's own drawing. Needs @napi-rs/canvas: GD=<this folder>/ node _test/pics.js <folder of node_modules> */
const N=require(process.argv[2]+'/@napi-rs/canvas'),fs=require('fs'),D=__dirname+'/../';globalThis.Path2D=N.Path2D;globalThis.mkCanvas=(w,h)=>N.createCanvas(w,h);
Object.defineProperty(globalThis,'navigator',{value:{language:'en'},configurable:true});globalThis.Rules=require(D+'rules.js');const L=require(D+'levels.js');for(const f of['words','art','view'])require(D+f+'.js');
const R=Rules,out=(q,f,k=86)=>{const b=q.toBuffer('image/jpeg',k);fs.writeFileSync(D+f,b);console.log(f,b.length)};fs.mkdirSync(D+'promo',{recursive:true});
const big=(c,k,x,y,s,rot=0,w)=>{c.save();c.translate(x,y);c.rotate(rot);c.drawImage(w?Art.piece(k,1,0,Words.split(k),s):Art.thing(k,s),-s/2,-s/2);c.restore()};
{const W=900,H=630,q=N.createCanvas(W,H),c=q.getContext('2d');Art.bed(c,W,H,70);c.save();c.translate(450,420);c.rotate(-.035);c.translate(-450,-420);const s=R.read({id:'c',map:'. . . . .\n. . . . .'});View.fresh();View.sheet(c,{cell:150,m:93,x:-18,y:225},{S:s,L:R.laws(s),tint:0});
 big(c,'moon',720,400,210);big(c,'hare',235,425,290);for(const[i,k]of[[0,'hare'],[1,'>'],[2,'me']])big(c,k,420+i*92,i===2?520:512,96,i===2?.12:0,1);c.restore();View.title(c,W,H,[36,22,828,190],'MISPRINT',2);out(q,'cover.jpg')}
const scene=(n,lv,k,cam,opt={})=>{const W=1280,H=720,q=N.createCanvas(W,H),c=q.getContext('2d');let S=R.read(lv),prev=null,ids=[];for(let i=0;i<k;i++){const a=S;S=R.step(S,'URDL.'.indexOf(lv.sol[i])%4);prev=new Map(a.o.map(o=>[o.id,{x:o.x,y:o.y}]))}const l=R.laws(S);Art.bed(c,W,H,64);c.save();c.translate(640,360);c.rotate(opt.rot||0);c.translate(-640,-360);View.fresh();const st=opt.strip!==0,at=cam||View.place(S,[18,14,st?930:1244,692]);View.sheet(c,at,{S,L:l,prev,p:opt.p==null?1:opt.p,tint:opt.tint||0,hit:new Map((opt.hit||[]).flatMap(i=>l.ids[i]||[]).map(i=>[i,.25]))});c.restore();if(st)View.strip(c,968,40,288,330,l,'IN PRINT');out(q,'promo/'+n+'.jpg',84)};
const by=id=>L.find(l=>l.id===id);
scene(1,{id:'p1',map:`
. HARE > ME . . . . . .
. . . . . # # # # .
~ . . . # # . . # t
~ ~ h > # . . m # .
~ ~ . WALL . SOLID . . # t
. ~ . . # # # # # .
. x . . . . . . o .`,sol:''},0,{cell:122,m:76,x:-52,y:-84},{strip:0,rot:-.045,tint:1});
scene(2,by('wax'),15,null,{tint:5,hit:[2]});scene(3,by('spare'),11,null,{tint:4});scene(4,by('night'),14,null,{tint:3});scene(5,by('both'),10,null,{tint:2});
