/* Load Bearing: what things are made of. Each has a hardness (which tool bites), a weight, a strength (how much it carries) and a drawing of its own,
   64x64 dots over 16x16 voxels, made here dot by dot. */
'use strict';
const MAT={},ML=[null];            // name -> number, number -> record
const HARD=new Uint8Array(256),DENS=new Float32Array(256),STREN=new Float32Array(256),FLAG=new Uint8Array(256),GLOW=new Uint8Array(256);
const F_GLASS=1,F_BURN=2,F_LAND=4,F_METAL=8,F_BOOM=16,F_LAMP=32,F_PROOF=64,F_SOFT=128;
/* hardness: 1 glass, plaster, leaves · 2 wood, plastic · 3 brick, earth, tile · 4 concrete, stone · 5 sheet metal · 6 steel · 9 never */
const DEFS=`
grass land #5f8a3c #4a7230 #7ba24a 3 1.6 L
grassdry land #a89a54 #8f8142 #c0b26c 3 1.6 L
dirt land #6e5138 #5a412c #83644a 3 1.6 L
sand land #d8bd86 #c7a96f #e7cf9d 3 1.5 L
snow land #e9eff5 #d3deea #ffffff 1 .4 L
mud land #4c3d2c #3e3123 #5d4c38 3 1.7 L
gravel stones #8b857b #6f6a62 #a8a297 3 1.7 L
rock rock #77736c #5e5a55 #918d85 4 2.5 L
redrock rock #a8633f #8a4d30 #c07a52 4 2.5 L
bedrock rock #4a4744 #3a3836 #5a5754 9 3 LP
asphalt tar #45464a #393a3e #54555a 3 2.2 L
roadline tar #d9d5c4 #bfbba9 #ebe8da 3 2.2 L
roadyel tar #dca93a #bd8c28 #efc260 3 2.2 L
paving slab #a7a298 #8f8a81 #bdb8ad 3 2.2 L
pavered brick #a86a50 #8f5540 #bc8066 3 2.2 L
quay slab #8a8a86 #72726f #a0a09b 4 2.4 L
ice land #b9dcec #9cc8de #daf0f8 2 .9 LG
concrete concrete #a3a098 #8b8881 #b8b5ad 4 2.4
concdark concrete #74736f #605f5c #888782 4 2.4
concwarm concrete #b9aa92 #a0927b #cdbfa8 4 2.4
badconc badconc #a9a18c #8a806a #c6b98f 3 2.1
stone ashlar #9a9485 #7f7a6d #b1ab9b 4 2.5
stonedark ashlar #6c6a68 #565452 #82807d 4 2.5
sandstone ashlar #cfb07a #b59761 #e2c793 4 2.2
marble marble #dcd8d0 #bcb6ae #f1eee8 4 2.6
brick brick #9c4c38 #7f3a2a #b66250 3 1.9
brickold brick #87543e #6c4130 #a06b52 3 1.9
brickyel brick #c39b5c #a67f45 #d8b478 3 1.9
brickgrey brick #85827d #6c6a66 #9d9a95 3 1.9
plaster plaster #ddd6c6 #c8c0ae #ebe5d8 1 1
plblue plaster #8fb0bd #7898a5 #a8c6d1 1 1
plgreen plaster #9db58c #84a073 #b3c8a4 1 1
plpink plaster #d9a79a #c48f82 #e7bdb2 1 1
plyellow plaster #dfc27c #cba962 #ecd498 1 1
plred plaster #b1584a #984639 #c67264 1 1
plgrey plaster #8f9296 #7b7e82 #a5a8ac 1 1
plwhite plaster #ecebe6 #d9d8d2 #f9f8f4 1 1
tilewhite tile #e4e8e8 #b9c2c4 #f6f8f8 3 1.8
tileblue tile #5d93a8 #39687a #7db0c3 3 1.8
tilegreen tile #5f8f72 #3c6650 #7fac90 3 1.8
tilecheck check #e0dccf #3a3a3c #f0ede3 3 1.8
tileterra tile #b8704c #8b4d31 #cf8c69 3 1.8
roofred rooftile #a84a34 #7f3424 #c76750 3 1.5
roofdark rooftile #4d4a4c #363436 #646062 3 1.5
roofgreen rooftile #4b7560 #355547 #63907a 3 1.5
thatch thatch #b6974f #93773a #d0b36a 1 .4 B
wood planks #a87845 #855a30 #c2935c 2 .6 B
wooddark planks #6b4529 #4e301b #845a39 2 .6 B
woodlight planks #cfa873 #b28a55 #e2c08e 2 .6 B
woodgrey planks #8d8578 #6f685d #a69e90 2 .6 B
woodred planks #8f3e2e #702c20 #a95343 2 .6 B
woodblue planks #4f7893 #395c74 #6a93ad 2 .6 B
woodwhite planks #dcd6c8 #bdb6a6 #eee9de 2 .6 B
woodgreen planks #56785a #3f5c44 #709374 2 .6 B
beam grain #7d5632 #5f3f22 #98704a 3 .8 B
ply grain #c9a56d #b08c56 #dcbc88 1 .5 B
bark bark #5c4630 #443322 #75593e 2 .7 B
leaf leaf #4d7d35 #39612a #6c9c48 1 .1 BS
leafdark leaf #335c36 #25462a #4a7848 1 .1 BS
leafgold leaf #c68a34 #a46d26 #dda650 1 .1 BS
leafpink leaf #d993a8 #bf7690 #ecb4c4 1 .1 BS
cactus leaf #5c8a4f #456e3c #7aa76a 1 .5 S
hay thatch #cfae57 #ab8b3e #e3c676 1 .2 BS
cloth cloth #b04a44 #8f3833 #c86760 1 .2 BS
clothblue cloth #45688f #34506f #5f83ab 1 .2 BS
clothgreen cloth #587a52 #43603e #73966c 1 .2 BS
clothgrey cloth #7a7a7c #626264 #929294 1 .2 BS
clothcream cloth #ddcfb0 #c5b694 #ebdfc6 1 .2 BS
carpet carpet #8a3038 #6d232a #b06a4a 1 .3 BS
carpetgrey carpet #585c64 #484b52 #6f747d 1 .3 BS
rubber flat #2c2c2e #222224 #3a3a3c 2 1 B
plastic flat #c9c9c4 #b0b0ab #dcdcd8 2 .6 B
plasred flat #c23a30 #a02c24 #d8574c 2 .6 B
plasblue flat #2f6ab0 #245490 #4b85c8 2 .6 B
plasyellow flat #e3b32c #c29420 #f2c94e 2 .6 B
plasgreen flat #3f9455 #307543 #5aae70 2 .6 B
plasorange flat #dd7426 #b95c1a #ef9148 2 .6 B
plasblack flat #262729 #1c1d1f #353639 2 .6 B
sheet sheet #98a0a5 #7d858a #b2b9be 5 2.2 M
sheetred sheet #a63a2c #862b20 #bf5646 5 2.2 M
sheetblue sheet #37648c #294e70 #5280a7 5 2.2 M
sheetgreen sheet #47745a #345846 #629077 5 2.2 M
sheetyel sheet #d9a32c #b6851f #eabb52 5 2.2 M
sheetwhite sheet #dde0df #c0c4c3 #f0f2f1 5 2.2 M
sheetrust rust #8f5a3a #6a3d26 #ac7a52 5 2.1 M
sheetorange sheet #d0692a #ac521d #e38649 5 2.2 M
paintred gloss #b3251e #8f1a15 #cf443a 5 1.5 M
paintblue gloss #1f5796 #174376 #3a74b6 5 1.5 M
paintwhite gloss #e6e7e6 #cccecd #f6f7f6 5 1.5 M
paintblack gloss #232528 #191a1d #373a3e 5 1.5 M
paintgreen gloss #2f6b46 #225135 #4a8862 5 1.5 M
paintyel gloss #e2ab1e #bf8c12 #f2c246 5 1.5 M
paintsilver gloss #a9afb3 #8f9599 #c5cacd 5 1.5 M
painttan gloss #8d8560 #746d4d #a59d78 5 1.5 M
steel steel #6d757b #575e63 #868e94 6 4 M
steeldark steel #434a50 #343a3f #586067 6 4 M
girder girder #9a4a30 #783622 #b56346 6 3.6 M
girdergrey girder #7b858b #626b70 #96a0a6 6 3.6 M
plate diamond #7c8388 #646a6f #979ea3 6 3.6 M
chrome steel #c5cbcf #a4abb0 #e2e6e8 6 4 M
gold steel #d9a934 #b0831f #f3cf6a 5 6 M
glass glass #a9c9d3 #93b6c2 #c4dee6 1 1.2 G
glassdark glass #34454f #2a3941 #475a65 1 1.2 G
glassgreen glass #86b89a #6fa284 #a3ceb4 1 1.2 G
glassred glass #c2564c #a8453c #d8756b 1 1.2 G
glassblue glass #5585bb #436fa2 #749ecb 1 1.2 G
glasshard glass #8fa8a4 #7c9490 #a7bdb9 4 2.4 G
paper paper #e2dac4 #c9c0a8 #f1ebda 1 .3 BS
books books #7a3f35 #3d5a6c #b08a4c 1 .5 BS
screen screen #16242c #0f191f #2f5a66 1 1 
neonpink lamp #ff5fa8 #e03f8c #ffa0cc 1 .5 Y
neonblue lamp #4fb8ff #3198e0 #a0dcff 1 .5 Y
neongreen lamp #6dff9a #48dc78 #b0ffc8 1 .5 Y
lampwarm lamp #ffd48a #f2be68 #ffe8bc 1 .5 Y
lampwhite lamp #f2f6ff #dce6f6 #ffffff 1 .5 Y
lampred lamp #ff4a36 #dc3322 #ff8a78 1 .5 Y
lampgreen lamp #50e070 #36c058 #98f0a8 1 .5 Y
lava lamp #ff7a24 #d84c10 #ffb648 9 2.5 YLP
boom hazard #c8281e #2a2624 #e8c43c 1 .8 X
gas hazard2 #d8dcd8 #b0302a #eef0ee 5 .6 MX
fuel hazard #b5502a #33231a #d98a3a 2 .7 BX
server server #22262b #15181b #3ce08a 5 2 M
target target #e8b23a #b0251e #fff0c0 6 3 MP
safe safe #4a5a52 #37453e #6f8478 9 5 MP
alarmbox lamp #ff3020 #c01810 #ff7060 5 1 Y
plank planks #d9b178 #bd935a #ecc994 2 .6 B
rope thatch #b59a64 #947c4b #cdb480 1 .3 B
charcoal bark #1f1c1a #151311 #322d29 1 .4 S
painted flat #ffffff #e6e6e6 #ffffff 2 .6
bone plaster #e6dcc0 #cdc1a1 #f4ecd6 2 .9
coral leaf #d8705a #b85642 #ec9580 1 .5
skin flat #d9a07a #c0885f #e8b894 1 1
acrylic gloss #f4f5f6 #dfe2e4 #ffffff 2 .9
bluefloor check #2c4a6a #20364e #3c618a 3 1.8
hullred rust #8a2f24 #6b2119 #a5493b 6 3.4 M
hullblack steel #2a2d31 #202327 #3b3f44 6 3.4 M
hullwhite gloss #e9ebea #cfd3d2 #f8f9f8 5 2 M
foil steel #c9a24a #a07c2e #ecd084 1 .5 M
solar solar #1b2f55 #101d38 #3f6298 1 1.3 
turf carpet #3f8a44 #33743a #4f9c52 2 .4 BS
court flat #b2573a #9c482e #c26a4c 3 2 
circuit circuit #1f5a3c #143f2a #c8a84a 2 1
dye lamp #ff4f9a #e83a84 #ff8cc0 3 1.9 
dyehard lamp #ff4f9a #e83a84 #ff8cc0 4 2.4 
mesh mesh #8a9196 #5a6166 #a8afb4 5 1.2 M
frost land #b9dcec #9cc8de #daf0f8 1 .9
`;
for(const l of DEFS.trim().split('\n')){const[n,p,a,b,c,h,d,f='']=l.trim().split(/\s+/),i=ML.length;MAT[n]=i;ML.push({n,p,c:[hex(a),hex(b),hex(c)]});HARD[i]=+h;DENS[i]=+d;
  let q=0;if(f.includes('G'))q|=F_GLASS;if(f.includes('B'))q|=F_BURN;if(f.includes('L'))q|=F_LAND;if(f.includes('M'))q|=F_METAL;if(f.includes('X'))q|=F_BOOM;if(f.includes('Y'))q|=F_LAMP;if(f.includes('P'))q|=F_PROOF;if(f.includes('S'))q|=F_SOFT;FLAG[i]=q;
  STREN[i]=[0,2.2,9,16,34,60,130,0,0,999][+h]*(f.includes('S')?.15:1);if(p==='lamp')GLOW[i]=255}GLOW[MAT.dye]=GLOW[MAT.dyehard]=40;
STREN[MAT.badconc]=7;GLOW[MAT.screen]=60;GLOW[MAT.server]=40;
const NMAT=ML.length;
/* the drawings: for a dot (x,y) of 64x64 give [which colour 0..2 mixed, light, gloss]. 4 dots are one voxel. */
const PAT={};
{const n=(x,y,s,f)=>{/* noise that closes at 64 */const g=64/f,i=Math.floor(x/f),j=Math.floor(y/f);let u=x/f-i,v=y/f-j;u=u*u*(3-2*u);v=v*v*(3-2*v);const a=(p,q)=>h3((p%g+g)%g,(q%g+g)%g,s);return lerp(lerp(a(i,j),a(i+1,j),u),lerp(a(i,j+1),a(i+1,j+1),u),v)};
 const w=(x,y,s)=>h3(x,y,s),sp=(x,y,s,p)=>w(x,y,s)<p;
 // each returns [dark 0..1, bright 0..1, gloss 0..1]
 PAT.land=(x,y)=>{const a=n(x,y,1,8)*.6+n(x,y,2,4)*.4;return[a<.45?.8*(.45-a)*2+.2*w(x,y,3):.15*w(x,y,3),a>.55?(a-.55)*1.6+(sp(x,y,4,.08)?.5:0):sp(x,y,4,.04)?.4:0,0]};
 PAT.stones=(x,y)=>{const i=x>>2,j=y>>2,k=w(i,j,5),e=(x&3)===0||(y&3)===0;return[e?.9:k<.4?.5:0,!e&&k>.6?(k-.5)*1.6:0,.05]};
 PAT.rock=(x,y)=>{const a=n(x,y,6,16)*.5+n(x,y*2%64,7,8)*.3+n(x,y,8,4)*.2,c=Math.abs(n(x,y,9,16)-.5)<.025;return[c?.95:a<.5?(.5-a)*2.4:0,a>.55?(a-.55)*2.6:0,.05]};
 PAT.tar=(x,y)=>{const k=w(x,y,10);return[k<.3?.55:0,k>.86?.9:0,.12+.1*n(x,y,11,16)]};
 PAT.slab=(x,y)=>{const e=(x&31)===0||(y&31)===0||(x&31)===31&&0,k=w(x>>5,y>>5,12);return[e?.95:k*.3+.25*(n(x,y,13,8)<.35),e?0:(x&31)===1||(y&31)===30?.5:.2*w(x,y,14)*(k>.5),.08]};
 PAT.brick=(x,y)=>{const r=y>>2,o=(r&1)*4,bx=(x+o)%64>>3,m=(y&3)===0||((x+o)&7)===0,k=w(bx,r,15);return m?[.15,.75,.02]:[k<.4?(.45-k)*2:0,k>.62?(k-.6)*1.8:(y&3)===3?.18:0,.05]};
 PAT.ashlar=(x,y)=>{const r=y>>4,o=(r&1)*16,bx=(x+o)%64>>5,m=(y&15)===0||((x+o)&31)===0,hi=(y&15)===15||((x+o)&31)===1,k=w(bx,r,16);return[m?.95:k*.25+.3*(n(x,y,17,4)<.3),hi&&!m?.55:k>.7?.25:0,.06]};
 PAT.concrete=(x,y)=>{const a=n(x,y,18,16)*.5+n(x,y,19,4)*.5,s=(y&31)===0;return[s?.5:sp(x,y,20,.03)?.8:a<.42?(.42-a)*2:0,a>.6?(a-.6)*2:0,.06]};
 PAT.badconc=(x,y)=>{const a=n(x,y,21,4),k=w(x,y,22),sh=w(x>>1,y>>1,23)<.06;return sh?[0,1,.1]:[k<.18?.9:a<.4?.5:0,a>.66?.5:0,0]};
 PAT.marble=(x,y)=>{const v=Math.abs(n(x,y,24,32)+n(x,y,25,8)*.35-.66);return[v<.035?.9:v<.08?.35:0,.3*n(x,y,26,16),.55]};
 PAT.plaster=(x,y)=>{const a=n(x,y,27,16)*.7+w(x,y,28)*.3;return[a<.38?(.38-a)*1.8:0,a>.62?(a-.62)*1.6:0,.03]};
 PAT.tile=(x,y)=>{const e=(x&7)===0||(y&7)===0,k=w(x>>3,y>>3,29);return[e?1:k<.25?.25:0,e?0:(x&7)===1||(y&7)===7?.7:k>.75?.3:0,e?.1:.7]};
 PAT.check=(x,y)=>{const c=(x>>4)+(y>>4)&1,e=(x&15)===0||(y&15)===0;return[c?.97:e?.3:0,e?0:!c&&((y&15)===15)?.5:0,.5]};
 PAT.rooftile=(x,y)=>{const r=y>>3,o=(r&1)*4,u=(x+o)&7,v=y&7,k=w((x+o)%64>>3,r,30);return[v===0?1:u===0?.7:k<.3?.4:0,v>=6?.5:u===3||u===4?.3*(k+.4):0,.14]};
 PAT.thatch=(x,y)=>{const k=w(x,y>>3,31),j=w(x,y,32);return[k<.35?.7:j<.1?.6:0,k>.7?.7:0,0]};
 PAT.planks=(x,y)=>{const r=x>>3,c=(y+r*19)%64,e=(x&7)===0,end=c%48===0&&(r&1)||c%64===0,g=n((x*3)%64,y>>1,33+r,4),k=w(r,c>>5,34),kn=Math.hypot(x%16-8.5,(y%32-14)*.6)<1.6&&w(x>>4,y>>5,35)<.3;return[e||end?.95:kn?.8:g<.36?.5:k<.3?.2:0,e?0:(x&7)===1?.25:g>.7?.45:0,.08]};
 PAT.grain=(x,y)=>{const g=n(x,(y>>2),36,4),h=n((x*2)%64,y>>3,37,2);return[g<.36?.6:h<.2?.4:0,g>.68?.5:0,.06]};
 PAT.bark=(x,y)=>{const g=n((x*2)%64,y>>1,38,4);return[g<.45?.95*(1-g):0,g>.68?.6:0,0]};
 PAT.leaf=(x,y)=>{const i=x>>1,j=y>>1,k=w(i,j,39),l=n(x,y,40,8);return[k<.4?.9*(1-l*.5):0,k>.68?.8*l+.2:0,.04]};
 PAT.cloth=(x,y)=>[(x+y)%4===0?.45:0,(x-y+64)%4===0?.3:0,0];
 PAT.carpet=(x,y)=>{const b=(x%32===4||x%32===27||y%32===4||y%32===27)&&0,d=Math.abs(x%32-16)+Math.abs(y%32-16);return[w(x,y,41)<.3?.5:b?1:0,d>7&&d<10?.8:w(x,y,42)<.1?.3:0,0]};
 PAT.flat=(x,y)=>[w(x,y,43)<.12?.35:0,w(x,y,44)<.08?.4:0,.3];
 PAT.sheet=(x,y)=>{const u=x&7;return[u<2?.75:u===2?.3:w(x>>1,y>>2,45)<.05?.5:0,u===5?.75:u===4?.35:0,.42]};
 PAT.rust=(x,y)=>{const a=n(x,y,46,8)*.6+n(x,y,47,2)*.4;return[a<.45?(.5-a)*2.6:0,a>.62?(a-.58)*2:0,.16]};
 PAT.gloss=(x,y)=>[w(x,y,48)<.05?.15:0,n(x,y,49,32)*.15,.85];
 PAT.steel=(x,y)=>{const r=(x&31)<2&&(y&31)<2,e=(x&31)===0&&0,g=w(x>>3,y,50);return[g<.22?.4:r?.9:0,g>.84?.4:r?0:0,.6]};
 PAT.girder=(x,y)=>{const r=Math.hypot((x&15)-7.5,(y&15)-7.5)<2.1,a=n(x,y,51,8);return[r?.2:a<.35?.6:0,r?((x&15)<8?.9:.3):a>.72?.4:0,.3]};
 PAT.diamond=(x,y)=>{const a=(x&7)+(y&7),b=(x+4&7)-(y&7),d=(x>>2)+(y>>2)&1?(a===6||a===7):(b===3||b===4);return[d?0:.35,d?.9:0,.5]};
 PAT.glass=(x,y)=>{const d=(x+y)%64;return[0,d<5||d>9&&d<12?.5:0,1]};
 PAT.paper=(x,y)=>[(y&3)===1&&w(x>>1,y>>2,52)>.25?.9:0,0,0];
 PAT.books=(x,y)=>{const c=w(x>>1,y>>4,53),top=(y&15)>11+Math.floor(c*4);return top?[1,0,0].map(v=>v):[c<.33?0:c<.66?1:0,c>=.66?1:(y&15)===9?.7:0,.1]};
 PAT.screen=(x,y)=>{const l=(y&3)===0,q=w(x>>2,y>>2,54);return[l?.8:0,!l&&q>.55?.9:0,.6]};
 PAT.lamp=(x,y)=>[0,(x&7)>1&&(y&7)>1?.4:0,.2];
 PAT.hazard=(x,y)=>{const b=y>=20&&y<44;return b?[(x+y&15)<8?1:0,(x+y&15)<8?0:1,.3]:[w(x,y,55)<.1?.2:0,(x&15)===3?.25:0,.4]};
 PAT.hazard2=(x,y)=>{const b=y>=26&&y<38;return[b?1:0,(x&15)===3&&!b?.6:0,.5]};
 PAT.server=(x,y)=>{const r=y&7;return[r<2?.9:0,r===5&&w(x>>1,y>>3,56)>.62?1:0,.4]};
 PAT.target=(x,y)=>{const d=Math.hypot(x%32-15.5,y%32-15.5);return[d<5||d>9&&d<13?1:0,d>=5&&d<=9?.7:0,.5]};
 PAT.safe=(x,y)=>{const e=(x&31)<2||(y&31)<2,d=Math.hypot(x%32-16,y%32-16);return[e?.9:d<3?.9:0,d>=6&&d<8?.9:(x&31)===2?.4:0,.5]};
 PAT.solar=(x,y)=>{const e=(x&15)===0||(y&15)===0;return[e?0:(x&3)===0?.6:0,e?1:0,.9]};
 PAT.circuit=(x,y)=>{const a=w(x>>3,y>>3,57),l=a<.5?(y&7)===3:(x&7)===3,d=(x&7)===3&&(y&7)===3;return[w(x>>2,y>>2,58)<.15?.9:0,l||d?.9:0,.4]};
 PAT.mesh=(x,y)=>{const d=(x+y&7)<2||(x-y+64&7)<2;return[d?0:1,d?.6:0,.4]};
}
/** One picture stack for the graphics card: NMAT layers of 64x64, alpha is the gloss. */
function matTexture(){const o=new Uint8Array(NMAT*64*64*4);for(let m=1;m<NMAT;m++){const r=ML[m],f=PAT[r.p],[a,d,b]=r.c;let i=m*64*64*4;for(let y=0;y<64;y++)for(let x=0;x<64;x++){const[k,l,g]=f(x,y),q=.97+.06*h3(x,y,m+99);for(let c=0;c<3;c++){let v=a[c]+(d[c]-a[c])*k;v+=(b[c]-v)*l;o[i+c]=clamp(v*q,0,255)}o[i+3]=clamp(g*255,0,255);i+=4}}return o}
const matRGB=(m,k=.5)=>{const c=ML[m].c;return k<.33?c[1]:k<.66?c[0]:c[2]};
if(typeof module!=='undefined')module.exports=0;
