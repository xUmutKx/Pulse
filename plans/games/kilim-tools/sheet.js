const{createCanvas}=require('@napi-rs/canvas'),fs=require('fs'),vm=require('vm');
global.document={createElement:()=>createCanvas(1,1)};const src=fs.readFileSync('/home/claude/pulse/extras/src/arcade/kilim/art.js','utf8');
const A=vm.runInThisContext('(()=>{'+src+';return{Grid,bake,TILES,roadTile,FIG,ICO,folk,word,land,stage}})()');
const out=createCanvas(1500,1900),x=out.getContext('2d');x.fillStyle='#6b5138';x.fillRect(0,0,1500,1900);let X=5,Y=5,H=0;const add=(g,s,o)=>{const c=A.bake(g,s,o);if(X+c.width>1495){X=5;Y+=H+6;H=0}x.drawImage(c,X,Y);X+=c.width+6;H=Math.max(H,c.height)};
const w={kind:'weave',band:1};for(const k in A.TILES)add(A.TILES[k](1),6,w);add(A.TILES.peak(0,1),6,w);for(const l of[[1,1,0,0],[0,0,1,1],[1,0,1,0],[0,1,0,1]])add(A.roadTile(l),6,w);for(const k of['knot','burr','wolf','village'])add(A.roadTile([1,1,0,0],k),6,w);
X=5;Y+=H+6;H=0;for(const k in A.FIG)add(A.FIG[k](),5,{fuzz:1});for(let i=0;i<6;i++)add(A.folk(i),5,{fuzz:1});for(const k in A.ICO)add(A.ICO[k](1),5);add(A.TILES.horn(),8,w);add(A.land({kitchen:3,dye:3,smith:3,watch:2},0),5);add(A.land({kitchen:1,loom:2},1),4);add(A.stage(0,0),5);add(A.stage(1,1),5);add(A.word('WOVEN ROAD'),5,{fuzz:1});add(A.word('İLMEK'),5,{fuzz:1});
fs.writeFileSync('/tmp/sheet.png',out.toBuffer('image/png'))
