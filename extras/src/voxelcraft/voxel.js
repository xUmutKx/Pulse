"use strict";
/* VoxelCraft: a pack of its own (downloaded when it is first played); it runs inside mega.html and uses its helpers */
/* ============ AAA: VOXELCRAFT 2 ============ */
/* ============================== PERLIN NOISE ============================== */
var PerlinNoise={
 p:new Array(512),
 init(){for(let i=0;i<256;i++)this.p[i]=i;for(let i=255;i>0;i--){const j=Math.floor(Math.random()*(i+1));const t=this.p[i];this.p[i]=this.p[j];this.p[j]=t}for(let i=0;i<256;i++)this.p[256+i]=this.p[i]},
 fade(t){return t*t*t*(t*(t*6-15)+10)},
 lerp(a,b,t){return a+t*(b-a)},
 grad(hash,x,y){const h=hash&15;const u=h<8?x:y;const v=h<8?y:x;return((h&1)===0?u:-u)+((h&2)===0?v:-v)},
 noise2D(x,y){const X=Math.floor(x)&255,Y=Math.floor(y)&255;const xf=x-Math.floor(x),yf=y-Math.floor(y);const u=this.fade(xf),v=this.fade(yf);
  const n00=this.grad(this.p[this.p[X]+Y],xf,yf);const n10=this.grad(this.p[this.p[X+1]+Y],xf-1,yf);
  const nx0=this.lerp(n00,n10,u);const n01=this.grad(this.p[this.p[X]+Y+1],xf,yf-1);const n11=this.grad(this.p[this.p[X+1]+Y+1],xf-1,yf-1);
  const nx1=this.lerp(n01,n11,u);return this.lerp(nx0,nx1,v)}
};
PerlinNoise.init();

Voxel={
 a:false,S:96,RS:64,VR:4,SH:48,CH:16,SEA:14,DAYLEN:600,
 buttons:{a:"mine",b:"place",c:"jump",jump:"cycle"},
 /* block table: tiles in terrain.png (16x16 grid) for [top, side, bottom], hardness, which pick tier it needs to drop, what it drops */
 B:{
  1:{n:"Grass",t:[0,3,2],h:.6,drop:2},2:{n:"Dirt",t:[2],h:.5},3:{n:"Stone",t:[1],h:1.5,tier:1,drop:12},4:{n:"Log",t:[21,20,21],h:2},
  5:{n:"Leaves",t:[52],h:.2,cut:1,drop:0},6:{n:"Planks",t:[4],h:2},7:{n:"Torch",t:[80],h:.05,cross:1,light:1},8:{n:"Snowy grass",t:[66,68,2],h:.6,drop:2},
  9:{n:"Sand",t:[18],h:.5},10:{n:"Water",t:[205],h:-1,liquid:1},11:{n:"Cactus",t:[69,70,71],h:.4,cut:1},12:{n:"Cobblestone",t:[16],h:2,tier:1},
  13:{n:"Bedrock",t:[17],h:-1},14:{n:"Gravel",t:[19],h:.6},15:{n:"Coal ore",t:[34],h:3,tier:1,drop:101},16:{n:"Iron ore",t:[33],h:3,tier:2},
  17:{n:"Gold ore",t:[32],h:3,tier:3},18:{n:"Diamond ore",t:[50],h:3,tier:3,drop:104},19:{n:"Glass",t:[49],h:.3,cut:1},20:{n:"Bricks",t:[7],h:2,tier:1},
  21:{n:"Crafting table",t:[43,59,4],h:2.5,craft:1},22:{n:"Furnace",t:[62,45,62],front:44,h:3.5,tier:1},23:{n:"Bookshelf",t:[4,35,4],h:1.5},24:{n:"TNT",t:[9,8,10],h:0},
  25:{n:"Obsidian",t:[37],h:15,tier:4},27:{n:"Ice",t:[67],h:.5,cut:1},28:{n:"Clay",t:[72],h:.6},29:{n:"Rose",t:[12],h:0,cross:1},
  30:{n:"Dandelion",t:[13],h:0,cross:1},31:{n:"Tall grass",t:[39],h:0,cross:1,drop:0},32:{n:"Mossy stone",t:[36],h:2,tier:1},33:{n:"Iron block",t:[22],h:5,tier:2},
  34:{n:"Gold block",t:[23],h:3,tier:3},35:{n:"Diamond block",t:[24],h:5,tier:3},36:{n:"Stone bricks",t:[54],h:1.5,tier:1},37:{n:"Lava",t:[237],h:-1,liquid:1,light:1},
  38:{n:"Sapling",t:[15],h:0,cross:1},39:{n:"Pumpkin",t:[102,118,102],h:1},40:{n:"Melon",t:[137,136,137],h:1},41:{n:"Sandstone",t:[176,192,208],h:.8},42:{n:"Chiseled sandstone",t:[176,229,208],h:.8},43:{n:"Glowstone",t:[105],h:.3,light:1},44:{n:"Lapis block",t:[25],h:3,tier:2},
  45:{n:"Hay bale",t:[231,230,231],h:.5},46:{n:"Snow block",t:[66],h:.2},47:{n:"White wool",t:[64],h:.4},48:{n:"Red wool",t:[232],h:.4},49:{n:"Quartz",t:[234,233,235],h:.8},50:{n:"Spruce planks",t:[236],h:2},51:{n:"Spruce log",t:[239,238,239],h:2},
  52:{n:"Netherrack",t:[81],h:.4,tier:1},53:{n:"Soul sand",t:[82],h:.5},54:{n:"Nether bricks",t:[83],h:2,tier:1},55:{n:"Nether quartz ore",t:[84],h:3,tier:1,drop:135},
  56:{n:"Nether portal",t:[85],h:-1,cross:1,portal:"n",light:1},57:{n:"End stone",t:[86],h:3,tier:1},58:{n:"End portal frame",t:[87,88,87],h:-1},59:{n:"End portal",t:[89],h:-1,cross:1,portal:"e",light:1},60:{n:"Dragon egg",t:[90],h:3},
  61:{n:"Aether grass",t:[91,92,93],h:.6,drop:62},62:{n:"Aether dirt",t:[93],h:.5},63:{n:"Holystone",t:[94],h:1.5,tier:1},64:{n:"Mossy holystone",t:[95],h:1.5,tier:1},65:{n:"Skyroot log",t:[97,96,97],h:2},
  66:{n:"Skyroot leaves",t:[98],h:.2,cut:1,drop:0},67:{n:"Skyroot planks",t:[99],h:2},68:{n:"Cold aercloud",t:[100],h:.3},69:{n:"Golden aercloud",t:[101],h:.3},70:{n:"Blue aercloud",t:[103],h:.3,bounce:1},
  71:{n:"Quicksoil",t:[104],h:.5},72:{n:"Ambrosium ore",t:[106],h:3,tier:1,drop:138},73:{n:"Zanite ore",t:[107],h:3,tier:2,drop:137},74:{n:"Gravitite ore",t:[108],h:4,tier:3},75:{n:"Aether portal",t:[109],h:-1,cross:1,portal:"a",light:1},
  76:{n:"Golden oak leaves",t:[110],h:.2,cut:1,drop:107},77:{n:"Icestone",t:[111],h:1,light:1},
  78:{n:"Birch log",t:[113,112,113],h:2},79:{n:"Birch leaves",t:[114],h:.2,cut:1,drop:0},80:{n:"Birch planks",t:[115],h:2},81:{n:"Granite",t:[116],h:1.5,tier:1},82:{n:"Mycelium",t:[117,119,2],h:.6,drop:2},
  83:{n:"Red sand",t:[120],h:.5},84:{n:"Red sandstone",t:[121,122,121],h:.8},85:{n:"Packed ice",t:[123],h:.5},86:{n:"Prismarine",t:[124],h:1.5,tier:1},87:{n:"Sea lantern",t:[125],h:.3,light:1},
  88:{n:"Terracotta",t:[126],h:1.2,tier:1},89:{n:"Orange terracotta",t:[127],h:1.2,tier:1},90:{n:"Brown mushroom block",t:[128],h:.3},91:{n:"Red mushroom block",t:[129],h:.3},92:{n:"Mushroom stem",t:[130],h:.3},
  93:{n:"Blue wool",t:[131],h:.4},94:{n:"Black wool",t:[132],h:.4},95:{n:"Dripstone",t:[134,133,134],h:1,tier:1},96:{n:"Amethyst",t:[135],h:1.5,tier:1,light:1},97:{n:"Calcite",t:[138],h:.8,tier:1},
  98:{n:"Tuff",t:[139],h:1.5,tier:1},99:{n:"Moss",t:[140],h:.2},26:{n:"Copper ore",t:[141],h:3,tier:1},
  150:{n:"Flowering azalea",t:[142],h:.2,cut:1,drop:0},151:{n:"Amethyst cluster",t:[143],h:.5,cross:1,light:1},152:{n:"Cave vines",t:[144],h:0,cross:1,drop:0},153:{n:"Copper block",t:[145],h:3,tier:1},154:{n:"Flowering leaves",t:[148],h:.2,cut:1,drop:0},155:{n:"Crimson nylium",t:[181,81,81],h:.4,tier:1,drop:52},156:{n:"Warped nylium",t:[251,81,81],h:.4,tier:1,drop:52},157:{n:"Crimson stem",t:[252],h:2},158:{n:"Warped stem",t:[253],h:2},159:{n:"Nether wart block",t:[254],h:1},160:{n:"Warped wart block",t:[217],h:1},161:{n:"Shroomlight",t:[218],h:1,light:1},162:{n:"Basalt",t:[219],h:1.3,tier:1},163:{n:"Magma block",t:[221],h:.5,tier:1,light:1},164:{n:"Spruce crafting table",t:[164,167,236],h:2.5,craft:1},165:{n:"Birch crafting table",t:[169,172,115],h:2.5,craft:1},166:{n:"Skyroot crafting table",t:[174,177,99],h:2.5,craft:1},167:{n:"Crimson crafting table",t:[178,179,186],h:2.5,craft:1},168:{n:"Warped crafting table",t:[183,184,187],h:2.5,craft:1},169:{n:"Crimson planks",t:[186],h:2},170:{n:"Warped planks",t:[187],h:2},171:{n:"Spruce leaves",t:[188],h:.2,cut:1,drop:0},172:{n:"Podzol",t:[189,2,2],h:.5,drop:2},173:{n:"Snowy leaves",t:[191,193,193],h:.2,cut:1,drop:0}
  ,174:{n:"Mithril ore",t:[256],h:3.5,tier:4,drop:400},175:{n:"Palladium ore",t:[257],h:3.5,tier:4,drop:401},176:{n:"Cinnabar ore",t:[258],h:3.5,tier:3,drop:402},177:{n:"Jurassoline ore",t:[259],h:3.5,tier:5,drop:403},178:{n:"Nebular ore",t:[260],h:3.5,tier:6,drop:404},179:{n:"Heliorite ore",t:[261],h:3.5,tier:4},180:{n:"Endurium ore",t:[262],h:3.5,tier:6,drop:406},181:{n:"Mithril block",t:[263],h:5,tier:4},182:{n:"Palladium block",t:[264],h:5,tier:4},183:{n:"Cinnabar block",t:[265],h:5,tier:3},184:{n:"Jurassoline block",t:[266],h:5,tier:4},185:{n:"Nebular block",t:[267],h:5,tier:4},186:{n:"Heliorite block",t:[268],h:5,tier:4},187:{n:"Endurium block",t:[269],h:5,tier:4},188:{n:"Fossil",t:[270],h:2,tier:1,drop:407},189:{n:"Red deepslate",t:[271],h:3,tier:1,drop:191},190:{n:"Red deepslate bricks",t:[272],h:3,tier:1},191:{n:"Cobbled red deepslate",t:[273],h:3,tier:1},192:{n:"Dwarven forge",t:[274,275,274],front:277,h:4,tier:1},193:{n:"Rooted dirt",t:[278],h:.5},194:{n:"Spore blossom",t:[279],h:0,cross:1,light:1},195:{n:"Azalea log",t:[281,280,281],h:2},196:{n:"Azalea leaves",t:[282],h:.2,cut:1,drop:0},197:{n:"Copper bricks",t:[283],h:3,tier:1},198:{n:"Weathered copper",t:[284],h:3,tier:1},199:{n:"Oxidized copper",t:[285],h:3,tier:1},200:{n:"Candle",t:[286],h:0,cross:1,light:1},201:{n:"Powder snow",t:[287],h:.2},202:{n:"Small dripleaf",t:[288],h:0,cross:1,drop:0},203:{n:"Lichen",t:[289],h:0,cross:1,drop:0},204:{n:"Budding amethyst",t:[290],h:1.5,tier:1,light:1,drop:460},205:{n:"Hanging roots",t:[291],h:0,cross:1,drop:0},206:{n:"Pink flowering leaves",t:[304],h:.2,cut:1,drop:0},207:{n:"Purple flowering leaves",t:[305],h:.2,cut:1,drop:0},208:{n:"Yellow flowering leaves",t:[306],h:.2,cut:1,drop:0},209:{n:"Red flowering leaves",t:[307],h:.2,cut:1,drop:0},210:{n:"Orange flowering leaves",t:[308],h:.2,cut:1,drop:0},211:{n:"Light blue flowering leaves",t:[309],h:.2,cut:1,drop:0},212:{n:"White crafting table",t:[320,321,6],front:322,h:2.5,craft:1},213:{n:"Red crafting table",t:[323,324,6],front:325,h:2.5,craft:1},214:{n:"Orange crafting table",t:[326,327,6],front:328,h:2.5,craft:1},215:{n:"Yellow crafting table",t:[329,330,6],front:331,h:2.5,craft:1},216:{n:"Lime crafting table",t:[332,333,6],front:334,h:2.5,craft:1},217:{n:"Light blue crafting table",t:[335,336,6],front:337,h:2.5,craft:1},218:{n:"Purple crafting table",t:[338,339,6],front:340,h:2.5,craft:1},219:{n:"Pink crafting table",t:[341,342,6],front:343,h:2.5,craft:1},220:{n:"Cherry log",t:[345,344,345],h:2},221:{n:"Cherry leaves",t:[346],h:.2,cut:1,drop:0},222:{n:"Cherry planks",t:[347],h:2},223:{n:"Pink petals",t:[348],h:0,cross:1},224:{n:"Dark oak log",t:[350,349,350],h:2},225:{n:"Dark oak leaves",t:[351],h:.2,cut:1,drop:0},226:{n:"Dark oak planks",t:[352],h:2},227:{n:"Twilight grass",t:[353,354,2],h:.6,drop:2},228:{n:"Cooking pot",t:[365,391,391],h:2.5,tier:1},229:{n:"Stove",t:[366,367,366],front:390,h:3.5,tier:1},240:{n:"Rice bale",t:[387,388,387],h:.5},241:{n:"Rich soil",t:[389],h:.6},242:{n:"Canopy log",t:[356,355,356],h:2},243:{n:"Canopy leaves",t:[357],h:.2,cut:1,drop:0},244:{n:"Mazestone",t:[358],h:4,tier:1},245:{n:"Maze bricks",t:[359],h:4,tier:1},246:{n:"Towerwood",t:[360],h:2.5},247:{n:"Firefly",t:[361],h:0,cross:1,light:1},248:{n:"Mushgloom",t:[362],h:0,cross:1,light:1},249:{n:"Twilight portal",t:[363],h:-1,cross:1,portal:"t",light:1,drop:0},250:{n:"Twilight portal frame",t:[364],h:-1},251:{n:"Oak fence",t:[4],h:2,fence:1},252:{n:"Oak slab",t:[4],h:1.5,slab:1},253:{n:"Oak slab",t:[4],h:1.5,slab:2,drop:252},254:{n:"Spruce slab",t:[236],h:1.5,slab:1},255:{n:"Spruce slab",t:[236],h:1.5,slab:2,drop:254},256:{n:"Dark oak slab",t:[352],h:1.5,slab:1},257:{n:"Dark oak slab",t:[352],h:1.5,slab:2,drop:256},258:{n:"Cherry slab",t:[347],h:1.5,slab:1},259:{n:"Cherry slab",t:[347],h:1.5,slab:2,drop:258},260:{n:"Snowy spruce slab",t:[66,236,236],h:1.5,slab:1},261:{n:"Snowy spruce slab",t:[66,236,236],h:1.5,slab:2,drop:260},262:{n:"Sandstone slab",t:[176,192,208],h:1.5,slab:1},263:{n:"Sandstone slab",t:[176,192,208],h:1.5,slab:2,drop:262},264:{n:"Red sandstone slab",t:[121,122,121],h:1.5,slab:1},265:{n:"Red sandstone slab",t:[121,122,121],h:1.5,slab:2,drop:264},266:{n:"Brick slab",t:[7],h:1.5,slab:1},267:{n:"Brick slab",t:[7],h:1.5,slab:2,drop:266},270:{n:"Oak stairs",t:[4],h:2,stair:1},271:{n:"Oak stairs",t:[4],h:2,stair:2,drop:270},272:{n:"Oak stairs",t:[4],h:2,stair:3,drop:270},273:{n:"Oak stairs",t:[4],h:2,stair:4,drop:270},274:{n:"Stone brick stairs",t:[54],h:2,stair:1},275:{n:"Stone brick stairs",t:[54],h:2,stair:2,drop:274},276:{n:"Stone brick stairs",t:[54],h:2,stair:3,drop:274},277:{n:"Stone brick stairs",t:[54],h:2,stair:4,drop:274},278:{n:"Spruce stairs",t:[236],h:2,stair:1},279:{n:"Spruce stairs",t:[236],h:2,stair:2,drop:278},280:{n:"Spruce stairs",t:[236],h:2,stair:3,drop:278},281:{n:"Spruce stairs",t:[236],h:2,stair:4,drop:278},282:{n:"Cobblestone stairs",t:[16],h:2,stair:1},283:{n:"Cobblestone stairs",t:[16],h:2,stair:2,drop:282},284:{n:"Cobblestone stairs",t:[16],h:2,stair:3,drop:282},285:{n:"Cobblestone stairs",t:[16],h:2,stair:4,drop:282},268:{n:"Cobblestone slab",t:[16],h:1.5,slab:1},269:{n:"Cobblestone slab",t:[16],h:1.5,slab:2,drop:268},1195:{n:"Farmland",t:[718,2,2],h:0.6,drop:2,farm:1},1196:{n:"Wheat",t:[719],h:0,cross:1,drop:649,grow:1197},1197:{n:"Wheat",t:[720],h:0,cross:1,drop:649,grow:1198},1198:{n:"Wheat",t:[721],h:0,cross:1,drop:649,grow:1199},1199:{n:"Wheat",t:[722],h:0,cross:1,drop:650,extra:[649,2]},1200:{n:"Carrots",t:[723],h:0,cross:1,drop:654,grow:1201},1201:{n:"Carrots",t:[724],h:0,cross:1,drop:654,grow:1202},1202:{n:"Carrots",t:[725],h:0,cross:1,drop:654,extra:[654,2]},1203:{n:"Potatoes",t:[726],h:0,cross:1,drop:655,grow:1204},1204:{n:"Potatoes",t:[727],h:0,cross:1,drop:655,grow:1205},1205:{n:"Potatoes",t:[728],h:0,cross:1,drop:655,extra:[655,2]},1206:{n:"Tomatoes",t:[729],h:0,cross:1,drop:501,grow:1207},1207:{n:"Tomatoes",t:[730],h:0,cross:1,drop:501,grow:1208},1208:{n:"Tomatoes",t:[731],h:0,cross:1,drop:501,extra:[501,2]},1209:{n:"Rail",t:[766],h:.7,cross:1,rail:1},1213:{n:"Waystone",t:[579,54,54],h:4,tier:1,way:1},1215:{n:"Street lantern",t:[763,764,763],h:1.5,light:1,lantern:1},1212:{n:"Quarry",t:[22,22,22],front:46,h:4,tier:1,quarry:1},1211:{n:"Transmutation table",t:[135,37,37],h:6,emc:1},1000:{n:"White concrete",t:[512],h:1.8},1001:{n:"Orange concrete",t:[513],h:1.8},1002:{n:"Magenta concrete",t:[514],h:1.8},1003:{n:"Light blue concrete",t:[515],h:1.8},1004:{n:"Yellow concrete",t:[516],h:1.8},1005:{n:"Lime concrete",t:[517],h:1.8},1006:{n:"Pink concrete",t:[518],h:1.8},1007:{n:"Gray concrete",t:[519],h:1.8},1008:{n:"Light gray concrete",t:[520],h:1.8},1009:{n:"Cyan concrete",t:[521],h:1.8},1010:{n:"Purple concrete",t:[522],h:1.8},1011:{n:"Blue concrete",t:[523],h:1.8},1012:{n:"Brown concrete",t:[524],h:1.8},1013:{n:"Green concrete",t:[525],h:1.8},1014:{n:"Red concrete",t:[526],h:1.8},1015:{n:"Black concrete",t:[527],h:1.8},1016:{n:"White glazed terracotta",t:[528],h:1.4},1017:{n:"Orange glazed terracotta",t:[529],h:1.4},1018:{n:"Magenta glazed terracotta",t:[530],h:1.4},1019:{n:"Light blue glazed terracotta",t:[531],h:1.4},1020:{n:"Yellow glazed terracotta",t:[532],h:1.4},1021:{n:"Lime glazed terracotta",t:[533],h:1.4},1022:{n:"Pink glazed terracotta",t:[534],h:1.4},1023:{n:"Gray glazed terracotta",t:[535],h:1.4},1024:{n:"Light gray glazed terracotta",t:[536],h:1.4},1025:{n:"Cyan glazed terracotta",t:[537],h:1.4},1026:{n:"Purple glazed terracotta",t:[538],h:1.4},1027:{n:"Blue glazed terracotta",t:[539],h:1.4},1028:{n:"Brown glazed terracotta",t:[540],h:1.4},1029:{n:"Green glazed terracotta",t:[541],h:1.4},1030:{n:"Red glazed terracotta",t:[542],h:1.4},1031:{n:"Black glazed terracotta",t:[543],h:1.4},1032:{n:"White stained glass",t:[544],h:0.3,cut:1},1033:{n:"Orange stained glass",t:[545],h:0.3,cut:1},1034:{n:"Magenta stained glass",t:[546],h:0.3,cut:1},1035:{n:"Light blue stained glass",t:[547],h:0.3,cut:1},1036:{n:"Yellow stained glass",t:[548],h:0.3,cut:1},1037:{n:"Lime stained glass",t:[549],h:0.3,cut:1},1038:{n:"Pink stained glass",t:[550],h:0.3,cut:1},1039:{n:"Gray stained glass",t:[551],h:0.3,cut:1},1040:{n:"Light gray stained glass",t:[552],h:0.3,cut:1},1041:{n:"Cyan stained glass",t:[553],h:0.3,cut:1},1042:{n:"Purple stained glass",t:[554],h:0.3,cut:1},1043:{n:"Blue stained glass",t:[555],h:0.3,cut:1},1044:{n:"Brown stained glass",t:[556],h:0.3,cut:1},1045:{n:"Green stained glass",t:[557],h:0.3,cut:1},1046:{n:"Red stained glass",t:[558],h:0.3,cut:1},1047:{n:"Black stained glass",t:[559],h:0.3,cut:1},1048:{n:"Red glowstone",t:[560],h:0.3,light:1},1049:{n:"Orange glowstone",t:[561],h:0.3,light:1},1050:{n:"Yellow glowstone",t:[562],h:0.3,light:1},1051:{n:"Lime glowstone",t:[563],h:0.3,light:1},1052:{n:"Cyan glowstone",t:[564],h:0.3,light:1},1053:{n:"Blue glowstone",t:[565],h:0.3,light:1},1054:{n:"Purple glowstone",t:[566],h:0.3,light:1},1055:{n:"Pink glowstone",t:[567],h:0.3,light:1},1056:{n:"Blue coral",t:[568],h:0,cross:1},1057:{n:"Cyan coral",t:[569],h:0,cross:1},1058:{n:"Green coral",t:[570],h:0,cross:1},1059:{n:"Pink coral",t:[571],h:0,cross:1},1060:{n:"Purple coral",t:[572],h:0,cross:1},1061:{n:"Red coral",t:[573],h:0,cross:1},1062:{n:"Yellow coral",t:[574],h:0,cross:1},1063:{n:"Sea grass",t:[575],h:0,cross:1,drop:0},1064:{n:"Light bulb",t:[576],h:0.3,light:1},1065:{n:"Carved obsidian",t:[577],h:8,tier:3},1066:{n:"Runic stone",t:[578],h:3,tier:1},1067:{n:"Chiseled runic stone",t:[579],h:3,tier:1},1068:{n:"Runic pillar",t:[578,580,578],h:3,tier:1},1069:{n:"Tower chest",t:[581,582,581],front:583,h:2.5,store:27},1070:{n:"Silver block",t:[584],h:5,tier:2},1071:{n:"Silver bricks",t:[585],h:4,tier:1},1072:{n:"Steel bricks",t:[586],h:5,tier:2},1073:{n:"Lazurite",t:[587],h:3,tier:1},1074:{n:"Lazurite bricks",t:[588],h:3,tier:1},1075:{n:"Carved lazurite",t:[589],h:3,tier:1},1076:{n:"Polished marble",t:[590,591,590],h:3,tier:1},1077:{n:"Carved marble",t:[592],h:3,tier:1},1078:{n:"Peridot",t:[593],h:3,tier:1},1079:{n:"Peridot bricks",t:[594],h:3,tier:1},1080:{n:"Quartz bricks",t:[595],h:3,tier:1},1081:{n:"Mud bricks",t:[596],h:2},1082:{n:"Bone block",t:[597,598,597],h:2},1083:{n:"Slime block",t:[599],h:0.1,bounce:1},1084:{n:"Sugar block",t:[600],h:0.6},1085:{n:"Leather block",t:[601],h:1},1086:{n:"Thatch",t:[602,603,602],h:0.6},1087:{n:"Tatami",t:[604],h:0.6},1088:{n:"Crate",t:[605],h:2,store:18},1089:{n:"Red crate",t:[606],h:2,store:18},1090:{n:"Blue crate",t:[607],h:2,store:18},1091:{n:"Green crate",t:[608],h:2,store:18},1092:{n:"Yellow crate",t:[609],h:2,store:18},1093:{n:"Maple log",t:[610,611,610],h:2},1094:{n:"Maple leaves",t:[612],h:0.2,cut:1,drop:0},1095:{n:"Jacaranda log",t:[613,614,613],h:2},1096:{n:"Jacaranda leaves",t:[615],h:0.2,cut:1,drop:0},1097:{n:"Mossy oak leaves",t:[616],h:0.2,cut:1,drop:0},1098:{n:"Silver lantern",t:[617],h:0.5,cross:1,light:1},1099:{n:"Silver chandelier",t:[618],h:0.5,cross:1,light:1},1100:{n:"Silver candelabra",t:[619],h:0.5,cross:1,light:1},1101:{n:"Carved skull",t:[621,622,623],front:620,h:1,light:1},1102:{n:"Pumice",t:[624],h:1.5},1103:{n:"Iron girder",t:[625],h:5,cut:1,tier:1},1104:{n:"Quartz glass",t:[626],h:0.3,cut:1},1105:{n:"Obsidian glass",t:[627],h:6,cut:1,tier:3},1106:{n:"Honey block",t:[628],h:0.5},1107:{n:"Beehive",t:[629,630,629],front:631,h:1,hive:1},1108:{n:"Apple pie",t:[632,633,634],h:0.4,bites:4,drop:0},1109:{n:"Chocolate cake",t:[635,636,637],h:0.4,bites:6,drop:0},1110:{n:"Pizza",t:[638,639,640],h:0.4,bites:4,drop:0},1111:{n:"Watermelon",t:[641,642,643],h:1,drop:108},1112:{n:"Berry bush",t:[644],h:0,cross:1,berry:1},1113:{n:"Cupboard",t:[645,646,647],front:646,h:2,store:18},1114:{n:"White paper wall",t:[648],h:0.4,cut:1},1115:{n:"Red paper wall",t:[649],h:0.4,cut:1},1116:{n:"Blue paper wall",t:[650],h:0.4,cut:1},1117:{n:"Green paper wall",t:[651],h:0.4,cut:1},1118:{n:"White crate",t:[652],h:2,store:18},1119:{n:"Orange crate",t:[653],h:2,store:18},1120:{n:"Magenta crate",t:[654],h:2,store:18},1121:{n:"Light blue crate",t:[655],h:2,store:18},1122:{n:"Lime crate",t:[656],h:2,store:18},1123:{n:"Pink crate",t:[657],h:2,store:18},1124:{n:"Gray crate",t:[658],h:2,store:18},1125:{n:"Light gray crate",t:[659],h:2,store:18},1126:{n:"Cyan crate",t:[660],h:2,store:18},1127:{n:"Purple crate",t:[661],h:2,store:18},1128:{n:"Brown crate",t:[662],h:2,store:18},1129:{n:"Black crate",t:[663],h:2,store:18},1130:{n:"Rough dirt",t:[664],h:0.6,drop:2},1131:{n:"Brimstone",t:[665],h:3,tier:1},1132:{n:"Scorched stone",t:[666,667,668],h:3,tier:1},1133:{n:"Soul slate",t:[669],h:3,tier:1},1134:{n:"Netherrack bricks",t:[670],h:3,tier:1},1135:{n:"Cobbled lazurite",t:[671],h:3,tier:1},1136:{n:"Cobbled peridot",t:[672],h:3,tier:1},1137:{n:"Polished lazurite",t:[673,674,673],h:3,tier:1},1138:{n:"Polished peridot",t:[675,676,675],h:3,tier:1},1139:{n:"Slate pillar",t:[677,678,677],h:3,tier:1},1140:{n:"Flint block",t:[679],h:3,tier:1},1141:{n:"Sulphur block",t:[680],h:1},1142:{n:"Raw copper block",t:[681],h:4,tier:1},1143:{n:"Raw iron block",t:[682],h:4,tier:1},1144:{n:"Raw gold block",t:[683],h:4,tier:2},1145:{n:"Gray mushroom block",t:[684],h:0.5},1146:{n:"Cloth block",t:[685],h:0.8},1147:{n:"Baked clay",t:[686],h:1.5},1148:{n:"Clay bricks",t:[687],h:2.5,tier:1},1149:{n:"Copper mesh",t:[688],h:3,cut:1,tier:1},1150:{n:"Copper pipe",t:[689],h:3,cut:1,tier:1},1151:{n:"Box",t:[690],h:1,store:9},1152:{n:"Moss",t:[691],h:0.3},1153:{n:"Cyan flower",t:[692],h:0,cross:1},1154:{n:"Light gray flower",t:[693],h:0,cross:1},1155:{n:"Lime flower",t:[694],h:0,cross:1},1156:{n:"Magenta flower",t:[695],h:0,cross:1},1157:{n:"Gray mushroom",t:[696],h:0,cross:1},1158:{n:"Maple sapling",t:[697],h:0,cross:1},1159:{n:"Jacaranda sapling",t:[698],h:0,cross:1},1160:{n:"Silver vase",t:[699],h:0.5,cross:1},1161:{n:"Silver wind chimes",t:[700],h:0.5,cross:1},1162:{n:"Soulwax candle",t:[701],h:0,cross:1,light:1},1163:{n:"Steel door",t:[702],h:5,cut:1,door:"lo",pair:[1163,1164,1165,1166]},1164:{n:"Steel door",t:[703],h:5,cut:1,door:"hi",drop:0,pair:[1163,1164,1165,1166]},1165:{n:"Steel door",t:[702],h:5,cross:1,door:"lo",open:1,drop:1163,pair:[1163,1164,1165,1166]},1166:{n:"Steel door",t:[703],h:5,cross:1,door:"hi",open:1,drop:0,pair:[1163,1164,1165,1166]},286:{n:"Dirt path",t:[760,2,2],h:.65,slab:1,path:1,drop:2},287:{n:"Oak door",t:[761],h:3,cut:1,door:"lo",pair:[287,288,289,290]},288:{n:"Oak door",t:[762],h:3,cut:1,door:"hi",drop:0,pair:[287,288,289,290]},289:{n:"Oak door",t:[761],h:3,cross:1,door:"lo",open:1,drop:287,pair:[287,288,289,290]},290:{n:"Oak door",t:[762],h:3,cross:1,door:"hi",open:1,drop:0,pair:[287,288,289,290]},291:{n:"Lamp post",t:[763],h:2,fence:1},1167:{n:"Copper door",t:[704],h:3,cut:1,door:"lo",pair:[1167,1168,1169,1170]},1168:{n:"Copper door",t:[705],h:3,cut:1,door:"hi",drop:0,pair:[1167,1168,1169,1170]},1169:{n:"Copper door",t:[704],h:3,cross:1,door:"lo",open:1,drop:1167,pair:[1167,1168,1169,1170]},1170:{n:"Copper door",t:[705],h:3,cross:1,door:"hi",open:1,drop:0,pair:[1167,1168,1169,1170]},1171:{n:"Marble door",t:[706],h:3,cut:1,door:"lo",pair:[1171,1172,1173,1174]},1172:{n:"Marble door",t:[707],h:3,cut:1,door:"hi",drop:0,pair:[1171,1172,1173,1174]},1173:{n:"Marble door",t:[706],h:3,cross:1,door:"lo",open:1,drop:1171,pair:[1171,1172,1173,1174]},1174:{n:"Marble door",t:[707],h:3,cross:1,door:"hi",open:1,drop:0,pair:[1171,1172,1173,1174]},1175:{n:"Granite door",t:[708],h:3,cut:1,door:"lo",pair:[1175,1176,1177,1178]},1176:{n:"Granite door",t:[709],h:3,cut:1,door:"hi",drop:0,pair:[1175,1176,1177,1178]},1177:{n:"Granite door",t:[708],h:3,cross:1,door:"lo",open:1,drop:1175,pair:[1175,1176,1177,1178]},1178:{n:"Granite door",t:[709],h:3,cross:1,door:"hi",open:1,drop:0,pair:[1175,1176,1177,1178]},1179:{n:"Slate door",t:[710],h:3,cut:1,door:"lo",pair:[1179,1180,1181,1182]},1180:{n:"Slate door",t:[711],h:3,cut:1,door:"hi",drop:0,pair:[1179,1180,1181,1182]},1181:{n:"Slate door",t:[710],h:3,cross:1,door:"lo",open:1,drop:1179,pair:[1179,1180,1181,1182]},1182:{n:"Slate door",t:[711],h:3,cross:1,door:"hi",open:1,drop:0,pair:[1179,1180,1181,1182]},1183:{n:"Obsidian glass door",t:[712],h:4,cut:1,door:"lo",pair:[1183,1184,1185,1186]},1184:{n:"Obsidian glass door",t:[713],h:4,cut:1,door:"hi",drop:0,pair:[1183,1184,1185,1186]},1185:{n:"Obsidian glass door",t:[712],h:4,cross:1,door:"lo",open:1,drop:1183,pair:[1183,1184,1185,1186]},1186:{n:"Obsidian glass door",t:[713],h:4,cross:1,door:"hi",open:1,drop:0,pair:[1183,1184,1185,1186]},1187:{n:"Basalt door",t:[714],h:3,cut:1,door:"lo",pair:[1187,1188,1189,1190]},1188:{n:"Basalt door",t:[715],h:3,cut:1,door:"hi",drop:0,pair:[1187,1188,1189,1190]},1189:{n:"Basalt door",t:[714],h:3,cross:1,door:"lo",open:1,drop:1187,pair:[1187,1188,1189,1190]},1190:{n:"Basalt door",t:[715],h:3,cross:1,door:"hi",open:1,drop:0,pair:[1187,1188,1189,1190]},1191:{n:"Silver door",t:[716],h:4,cut:1,door:"lo",pair:[1191,1192,1193,1194]},1192:{n:"Silver door",t:[717],h:4,cut:1,door:"hi",drop:0,pair:[1191,1192,1193,1194]},1193:{n:"Silver door",t:[716],h:4,cross:1,door:"lo",open:1,drop:1191,pair:[1191,1192,1193,1194]},1194:{n:"Silver door",t:[717],h:4,cross:1,door:"hi",open:1,drop:0,pair:[1191,1192,1193,1194]}
 },
 ITEMT:{500:85,501:86,502:87,503:88,504:89,505:90,506:91,507:92,508:93,509:94,510:95,511:96,512:97,513:98,514:99,515:100,516:101,517:102,518:103,519:104,520:105,521:106,522:107,523:108,524:109,525:110,526:111,527:112,528:113,529:114,530:115,531:116,532:117,533:118,534:119,535:120,536:121,537:122,538:123,539:124,540:125,470:81,471:82,472:83,473:84,400:36,401:37,402:38,403:39,404:40,405:41,406:42,407:43,408:44,409:45,410:46,411:47,412:48,413:49,420:50,421:51,422:52,423:53,424:54,425:55,426:56,430:57,431:58,432:59,433:60,434:61,435:62,436:63,437:64,438:65,440:66,441:67,442:68,443:69,450:70,451:71,452:72,453:73,454:74,455:75,456:76,457:77,460:78,461:79,462:80,100:0,101:1,102:2,103:3,104:4,105:5,106:6,107:7,108:8,110:9,111:10,112:11,113:12,120:13,121:14,122:15,123:16,114:17,115:18,116:19,117:20,118:21,119:22,109:23,124:24,125:25,126:26,127:27,128:28,131:29,134:30,135:31,137:32,138:33,139:34,140:35},
 /* items that are not blocks */
 I:{1214:"Magnet backpack",1210:"Minecart",666:"Hospital bed",667:"IV stand",668:"Medicine cabinet",669:"Wheelchair",670:"X-ray viewer",671:"Doctor's desk",672:"Examination table",673:"Heart monitor",674:"First aid kit",675:"Hospital screen",676:"Bandage",677:"Pills",678:"Syringe",649:"Wheat seeds",650:"Wheat",651:"Wooden hoe",1209:"Wooden shovel",1210:"Iron shovel",652:"Iron hoe",653:"Plow",654:"Carrot",655:"Potato",656:"Baked potato",657:"Scythe",658:"Nutcracker",659:"Snow globe",660:"Christmas wreath",661:"Star lamp",662:"Santa Claus",663:"Christmas candle",664:"Ornament",665:"Big Christmas tree",600:"Fridge",601:"Oven",602:"Microwave",603:"Sofa",604:"Armchair",605:"Coffee table",606:"Television",607:"Floor lamp",608:"Table lamp",609:"Wardrobe",610:"Kitchen counter",611:"Sink",612:"Bathtub",613:"Toilet",614:"Washing machine",615:"Grandfather clock",616:"Potted plant",617:"Desk",618:"Office chair",619:"Fireplace",620:"Christmas tree",621:"Red gift",622:"Green gift",623:"Blue gift",624:"Snowman",625:"Candy cane",626:"Gingerbread house",627:"Reindeer",628:"Christmas lights",629:"Sleigh",630:"Jack-o'-lantern",631:"Gravestone",632:"Witch's cauldron",633:"Scarecrow",634:"Skeleton",635:"Spider web",636:"Candles",637:"Coffin",638:"Red Easter egg",639:"Blue Easter egg",640:"Golden Easter egg",641:"Egg basket",642:"Bunny statue",643:"Chocolate bunny",644:"Atlas",645:"Honey bottle",646:"Sweet berries",647:"Candy",648:"Gingerbread cookie",500:"Cabbage",501:"Tomato",502:"Onion",503:"Rice",504:"Cabbage leaf",505:"Tomato sauce",506:"Wheat dough",507:"Raw pasta",508:"Cooked rice",509:"Minced beef",510:"Beef patty",511:"Cod slice",512:"Cooked cod slice",513:"Hamburger",514:"Vegetable soup",515:"Beef stew",516:"Pasta with meatballs",517:"Fried rice",518:"Mushroom rice",519:"Fish stew",520:"Ratatouille",521:"Pumpkin soup",522:"Apple pie slice",523:"Fruit salad",524:"Mixed salad",525:"Cod roll",526:"Melon juice",527:"Apple cider",528:"Noodle soup",529:"Vegetable noodles",530:"Cabbage rolls",531:"Barbecue stick",532:"Onion soup",533:"Dumplings",534:"Steak and potatoes",535:"Grilled salmon",536:"Honey glazed ham",537:"Shepherd's pie",538:"Stuffed pumpkin",539:"Hot cocoa",540:"Glow berry custard",470:"Leather Backpack",471:"Plated Backpack",472:"Gilded Backpack",473:"Bejeweled Backpack",400:"Raw mithril",401:"Raw palladium",402:"Cinnabar crystal",403:"Jurassoline crystal",404:"Nebular crystal",405:"Heliorite ingot",406:"Endurium crystal",407:"Fossilized bone",408:"Mithril ingot",409:"Palladium ingot",410:"Cinnabar ingot",411:"Jurassoline ingot",412:"Nebular ingot",413:"Endurium ingot",420:"Palladium pickaxe",421:"Mithril pickaxe",422:"Jurassoline pickaxe",423:"Nebular pickaxe",424:"Endurium pickaxe",425:"Heliorite pickaxe",426:"Cinnabar pickaxe",430:"Palladium sword",431:"Mithril sword",432:"Jurassoline sword",433:"Nebular sword",434:"Endurium sword",435:"Heliorite sword",436:"Cinnabar sword",437:"Andúril",438:"Narsil hilt",440:"Raw dino steak",441:"Dino schnitzel",442:"Toast",443:"Cherry jam toast",450:"Mithril helmet",451:"Mithril chestplate",452:"Mithril leggings",453:"Mithril boots",454:"Nebular helmet",455:"Nebular chestplate",456:"Nebular leggings",457:"Nebular boots",460:"Amethyst shard",461:"Glow berries",462:"Goat horn",141:"Iron helmet",142:"Iron chestplate",143:"Iron leggings",144:"Iron boots",145:"Diamond helmet",146:"Diamond chestplate",147:"Diamond leggings",148:"Diamond boots",100:"Stick",101:"Coal",102:"Iron ingot",103:"Gold ingot",104:"Diamond",105:"Raw meat",106:"Cooked meat",107:"Apple",108:"Melon slice",
  109:"Bread",134:"Flint and steel",135:"Nether quartz",137:"Zanite gemstone",138:"Ambrosium shard",139:"Ender pearl",140:"Blaze rod",114:"Water bottle",115:"Glass bottle",116:"Potion of healing",117:"Potion of swiftness",118:"Potion of poison",119:"Golden apple",124:"Spider eye",125:"Poisonous potato",126:"Raw fish",127:"Cooked fish",128:"Boat",129:"Chair",130:"Table",131:"Bed",110:"Wooden pickaxe",111:"Stone pickaxe",112:"Iron pickaxe",113:"Diamond pickaxe",120:"Wooden sword",121:"Stone sword",122:"Iron sword",123:"Diamond sword"},
 FOOD:{654:12,655:4,656:24,643:24,645:24,646:8,647:8,648:16,500:8,501:4,502:4,504:4,505:8,508:24,509:4,510:20,511:4,512:12,513:48,514:48,515:52,516:56,517:44,518:44,519:48,520:48,521:48,522:20,523:32,524:32,525:36,526:8,527:12,528:52,529:52,530:40,531:44,532:40,533:36,534:56,535:48,536:64,537:60,538:60,539:16,540:28,440:8,441:44,442:24,443:32,461:10,105:12,106:40,107:20,108:14},
 /* what eating or drinking each thing does: food, water, health, effects, and what is left in the hand */
 USE:{676:{f:1,hp:6},677:{f:1,hp:4,rg:8},678:{f:1,hp:10},654:{f:3},655:{f:1},656:{f:6},643:{f:6},645:{f:6,drink:1,hp:2},646:{f:2},647:{f:2,sp:1},648:{f:4},500:{f: 2},501:{f: 1},502:{f: 1},504:{f: 1},505:{f: 2},508:{f: 6},509:{f: 1, ps: 0.2, pt: 3},510:{f: 5},511:{f: 1},512:{f: 3},513:{f: 12},514:{f: 12},515:{f: 13},516:{f: 14},517:{f: 11},518:{f: 11},519:{f: 12},520:{f: 12},521:{f: 12},522:{f: 5},523:{f: 8, hp: 2},524:{f: 8},525:{f: 9},526:{w: 8, f: 2, back: 115, drink: 1},527:{w: 6, f: 3, back: 115, drink: 1, sp: 30},528:{f: 13},529:{f: 13},530:{f: 10},531:{f: 11},532:{f: 10},533:{f: 9},534:{f: 14},535:{f: 12},536:{f: 16, hp: 4},537:{f: 15},538:{f: 15},539:{w: 6, f: 4, rg: 6, back: 115, drink: 1},540:{f: 7, hp: 2},440:{f:2,ps:.2,pt:3},441:{f:11},442:{f:5},443:{f:7,hp:2},461:{f:2},105:{f:3},106:{f:10},107:{f:5},108:{f:3,w:2},109:{f:6},126:{f:2,ps:.3,pt:4},127:{f:7},119:{f:6,hp:6,rg:12},124:{f:1,ps:1,pt:6},125:{f:1,ps:.6,pt:5},
  114:{w:8,back:115,drink:1},138:{hp:2,drink:1},116:{hp:10,back:115,drink:1},117:{sp:60,back:115,drink:1},118:{ps:1,pt:10,back:115,drink:1}},
 SEED:{"649":1196,"654":1200,"655":1203,"501":1206},
 FURN:{1210:"cart",666:"hbed",667:"iv",668:"medcab",669:"wheelchair",670:"xray",671:"docdesk",672:"exam",673:"monitor",674:"fak",675:"screen",658:"nutcracker",659:"snowglobe",660:"wreath",661:"starlamp",662:"santa",663:"xcandle",664:"ornament",665:"xmastreebig",129:"chair",130:"table",131:"bed",128:"boat",600:"fridge",601:"oven",602:"microwave",603:"sofa",604:"armchair",605:"coffee",606:"tv",607:"floorlamp",608:"tablelamp",609:"wardrobe",610:"counter",611:"sink",612:"bathtub",613:"toilet",614:"washer",615:"clock",616:"plant",617:"desk",618:"officechair",619:"fireplace",620:"xmastree",621:"giftred",622:"giftgreen",623:"giftblue",624:"snowman",625:"candycane",626:"gingerhouse",627:"reindeer",628:"lights",629:"sleigh",630:"jack",631:"grave",632:"cauldron",633:"scarecrow",634:"skeleton",635:"web",636:"candles",637:"coffin",638:"eggred",639:"eggblue",640:"egggold",641:"basket",642:"bunny"},
 DECO:{"chest":{"b":[],"store":27,"h":0.9},"bench":{"b":[[1,0.08,0.38,0,0.42,0,4],[0.08,0.42,0.3,-0.42,0,0,4],[0.08,0.42,0.3,0.42,0,0,4],[1,0.3,0.06,0,0.5,0.17,4]],"h":0.5},"barrel":{"b":[[0.7,0.9,0.7,0,0,0,4],[0.74,0.06,0.74,0,0.15,0,"#3a3a3a"],[0.74,0.06,0.74,0,0.7,0,"#3a3a3a"]],"h":0.9},"flowerpot":{"b":[[0.36,0.3,0.36,0,0,0,"#a0522d"],[0.3,0.04,0.3,0,0.3,0,"#4b3621"],[0.06,0.3,0.06,0,0.32,0,"#2e7d32"],[0.16,0.14,0.16,0,0.6,0,"#e53935"]],"h":0},"mailbox":{"b":[[0.08,0.9,0.08,0,0,0,4],[0.3,0.25,0.45,0,0.9,0,"#1565c0"],[0.04,0.12,0.04,0.17,1.0,0.1,"#d32f2f"]],"h":0},"hbed":{"b":[[0.92,0.08,1.9,0,0.4,0.5,"#b0bec5"],[0.86,0.14,1.8,0,0.48,0.5,"#f4f4f4"],[0.7,0.1,0.4,0,0.62,-0.2,"#e3f2fd"],[0.06,0.4,0.06,-0.42,0,-0.4,"#90a4ae"],[0.06,0.4,0.06,0.42,0,-0.4,"#90a4ae"],[0.06,0.4,0.06,-0.42,0,1.4,"#90a4ae"],[0.06,0.4,0.06,0.42,0,1.4,"#90a4ae"],[0.92,0.5,0.06,0,0.4,-0.45,"#90a4ae"],[0.92,0.3,0.06,0,0.4,1.45,"#90a4ae"],[0.8,0.04,1.2,0,0.62,0.8,"#81d4fa"]],"sit":1,"two":1,"h":0.62,"heal":1},"iv":{"b":[[0.4,0.04,0.4,0,0,0,"#78909c"],[0.05,1.6,0.05,0,0.04,0,"#b0bec5"],[0.3,0.04,0.04,0,1.6,0,"#b0bec5"],[0.16,0.26,0.06,0.1,1.34,0,"#e1f5fe"],[0.02,0.6,0.02,0.1,0.74,0,"#e1f5fe"]],"h":0},"medcab":{"b":[[0.9,1.6,0.5,0,0,0.2,"#f4f4f4"],[0.02,1.4,0.01,0,0.1,-0.06,"#b0bec5"],[0.36,0.36,0.02,0,1.1,-0.065,"#e53935"],[0.12,0.3,0.02,0,1.13,-0.075,"#f4f4f4"],[0.3,0.12,0.02,0,1.22,-0.075,"#f4f4f4"]],"store":18,"h":0},"wheelchair":{"b":[[0.6,0.08,0.6,0,0.4,0,"#263238"],[0.6,0.55,0.08,0,0.45,0.28,"#263238"],[0.06,0.6,0.6,-0.33,0.05,0,"#90a4ae"],[0.06,0.6,0.6,0.33,0.05,0,"#90a4ae"],[0.04,0.15,0.15,-0.2,0,-0.3,"#424242"],[0.04,0.15,0.15,0.2,0,-0.3,"#424242"]],"sit":1,"h":0.48},"xray":{"b":[[0.9,0.7,0.08,0,0.6,0.3,"#455a64"],[0.8,0.6,0.01,0,0.65,0.255,"#e3f2fd","#bbdefb"],[0.3,0.4,0.01,-0.18,0.72,0.25,"#90a4ae"],[0.3,0.4,0.01,0.18,0.72,0.25,"#90a4ae"],[0.06,0.6,0.06,0,0,0.3,"#455a64"]],"toggle":1,"h":0},"docdesk":{"b":[[1,0.08,0.6,0,0.72,0,"#f4f4f4"],[0.08,0.72,0.6,-0.46,0,0,"#cfd8dc"],[0.34,0.72,0.6,0.33,0,0,"#cfd8dc"],[0.3,0.06,0.3,-0.2,0.8,0,"#e53935"],[0.14,0.18,0.14,0.25,0.8,0.05,"#fafafa"],[0.2,0.02,0.12,0.05,0.8,-0.15,"#1565c0"]],"h":0.8},"exam":{"b":[[0.8,0.5,1.9,0,0,0.5,"#eceff1"],[0.82,0.12,1.92,0,0.5,0.5,"#80cbc4"],[0.82,0.12,0.5,0,0.62,-0.2,"#80cbc4"],[0.84,0.04,1.94,0,0.48,0.5,"#90a4ae"]],"sit":1,"two":1,"h":0.62},"monitor":{"b":[[0.06,1,0.06,0,0,0,"#78909c"],[0.5,0.36,0.2,0,1,0,"#37474f"],[0.42,0.28,0.01,0,1.04,-0.105,"#0b1d12","#00e676"],[0.3,0.03,0.01,0,1.17,-0.11,"#00e676",1]],"toggle":1,"h":0},"fak":{"b":[[0.5,0.3,0.3,0,0,0,"#e53935"],[0.06,0.2,0.02,0,0.05,-0.16,"#f4f4f4"],[0.2,0.06,0.02,0,0.12,-0.16,"#f4f4f4"],[0.24,0.05,0.06,0,0.3,0,"#b71c1c"]],"heal":1,"h":0},"screen":{"b":[[0.05,1.5,0.05,-0.46,0,0,"#b0bec5"],[0.05,1.5,0.05,0.46,0,0,"#b0bec5"],[0.9,1.2,0.02,0,0.25,0,"#b3e5fc"]],"h":0},"nutcracker":{"b":[[0.1,0.4,0.1,-0.07,0,0,"#1a237e"],[0.1,0.4,0.1,0.07,0,0,"#1a237e"],[0.3,0.4,0.22,0,0.4,0,"#c62828"],[0.32,0.05,0.24,0,0.62,0,"#ffd54f"],[0.08,0.36,0.08,-0.2,0.42,0,"#c62828"],[0.08,0.36,0.08,0.2,0.42,0,"#c62828"],[0.24,0.24,0.22,0,0.8,0,"#ffe0b2"],[0.26,0.3,0.24,0,1.04,0,"#111"],[0.2,0.04,0.02,0,0.86,-0.12,"#fafafa"],[0.04,0.04,0.02,-0.06,0.94,-0.12,"#111"],[0.04,0.04,0.02,0.06,0.94,-0.12,"#111"]],"h":0},"snowglobe":{"b":[[0.5,0.14,0.5,0,0,0,"#5d4037"],[0.42,0.42,0.42,0,0.14,0,"#d6f0ff"],[0.14,0.18,0.14,0,0.18,0,"#2e7d32"],[0.16,0.08,0.16,0,0.14,0,"#fafafa"],[0.06,0.06,0.06,0.1,0.45,-0.1,"#ffffff",1]],"h":0,"light":1},"wreath":{"b":[[0.7,0.14,0.1,0,0.6,0,"#2e7d32"],[0.7,0.14,0.1,0,0.04,0,"#2e7d32"],[0.14,0.7,0.1,-0.28,0.04,0,"#2e7d32"],[0.14,0.7,0.1,0.28,0.04,0,"#2e7d32"],[0.22,0.14,0.12,0,0.62,0,"#c62828"],[0.07,0.07,0.12,-0.25,0.3,-0.02,"#e53935",1],[0.07,0.07,0.12,0.25,0.4,-0.02,"#fdd835",1],[0.07,0.07,0.12,0,0.08,-0.02,"#e53935",1]],"h":0},"starlamp":{"b":[[0.06,0.7,0.06,0,0,0,"#5d4037"],[0.4,0.12,0.1,0,0.82,0,"#ffd54f",1],[0.12,0.4,0.1,0,0.68,0,"#ffd54f",1],[0.24,0.24,0.1,0,0.76,0,"#fff59d",1]],"h":0,"light":1},"santa":{"b":[[0.14,0.3,0.14,-0.1,0,0,"#111"],[0.14,0.3,0.14,0.1,0,0,"#111"],[0.5,0.5,0.36,0,0.3,0,"#d32f2f"],[0.52,0.06,0.38,0,0.48,0,"#111"],[0.08,0.06,0.02,0,0.48,-0.2,"#ffd54f"],[0.12,0.4,0.14,-0.3,0.4,0,"#d32f2f"],[0.12,0.4,0.14,0.3,0.4,0,"#d32f2f"],[0.3,0.28,0.28,0,0.8,0,"#ffe0b2"],[0.32,0.2,0.08,0,0.74,-0.14,"#fafafa"],[0.32,0.14,0.3,0,1.06,0,"#d32f2f"],[0.1,0.1,0.1,0.12,1.2,0,"#fafafa"],[0.34,0.05,0.32,0,1.04,0,"#fafafa"]],"h":0},"xcandle":{"b":[[0.3,0.06,0.3,0,0,0,"#2e7d32"],[0.12,0.4,0.12,0,0.06,0,"#c62828"],[0.05,0.08,0.05,0,0.46,0,"#ffb300",1],[0.08,0.08,0.08,0.12,0.04,0.1,"#e53935"],[0.08,0.08,0.08,-0.12,0.04,-0.1,"#e53935"]],"h":0,"light":1},"ornament":{"b":[[0.36,0.36,0.36,0,0,0,"#c62828"],[0.4,0.12,0.4,0,0.12,0,"#ffd54f"],[0.1,0.08,0.1,0,0.36,0,"#bdbdbd"],[0.1,0.1,0.1,0.1,0.2,-0.18,"#ffffff",1]],"h":0,"light":1},"xmastreebig":{"b":[[0.2,0.4,0.2,0,0,0,238],[1.6,0.5,1.6,0,0.35,0,188],[1.3,0.5,1.3,0,0.8,0,188],[1.0,0.5,1.0,0,1.25,0,188],[0.7,0.5,0.7,0,1.65,0,188],[0.42,0.5,0.42,0,2.0,0,188],[0.1,0.1,0.1,0.8,0.6,0.0,"#e53935",1],[0.1,0.1,0.1,-0.48,1.05,0.44,"#fdd835",1],[0.1,0.1,0.1,0.04,1.5,-0.5,"#1e88e5",1],[0.1,0.1,0.1,0.21,1.9,0.28,"#8e24aa",1],[0.1,0.1,0.1,-0.21,2.25,-0.04,"#43a047",1],[0.1,0.1,0.1,0.68,0.6,-0.43,"#ff7043",1],[0.1,0.1,0.1,-0.17,1.05,0.63,"#e53935",1],[0.1,0.1,0.1,-0.23,1.5,-0.44,"#fdd835",1],[0.1,0.1,0.1,0.33,1.9,0.12,"#1e88e5",1],[0.1,0.1,0.1,-0.19,2.25,0.08,"#8e24aa",1],[0.1,0.1,0.1,0.34,0.6,-0.72,"#43a047",1],[0.1,0.1,0.1,0.19,1.05,0.62,"#ff7043",1],[0.1,0.1,0.1,-0.43,1.5,-0.25,"#e53935",1],[0.1,0.1,0.1,0.34,1.9,-0.07,"#fdd835",1],[0.1,0.1,0.1,-0.12,2.25,0.17,"#1e88e5",1],[0.1,0.1,0.1,-0.1,0.6,-0.79,"#8e24aa",1],[0.1,0.1,0.1,0.5,1.05,0.42,"#43a047",1],[0.1,0.1,0.1,-0.5,1.5,0.02,"#ff7043",1],[0.1,0.1,0.1,0.25,1.9,-0.25,"#e53935",1],[0.1,0.1,0.1,-0.01,2.25,0.21,"#fdd835",1],[0.1,0.1,0.1,-0.51,0.6,-0.61,"#1e88e5",1],[0.1,0.1,0.1,0.64,1.05,0.09,"#8e24aa",1],[0.2,0.2,0.2,0,2.5,0,"#ffd700",1],[0.36,0.26,0.36,0.45,0,-0.4,"#c62828"],[0.3,0.2,0.3,-0.45,0,-0.3,"#1565c0"],[0.26,0.3,0.26,0.1,0,-0.62,188]],"h":0,"light":1},"fridge":{"b":[[0.9,1.9,0.85,0,0,0.05,"#e9edf0"],[0.92,0.03,0.87,0,1.22,0.05,"#a7b0b6"],[0.05,0.45,0.05,0.36,1.38,-0.4,"#8a9399"],[0.05,0.55,0.05,0.36,0.45,-0.4,"#8a9399"],[0.6,0.2,0.01,-0.05,1.5,-0.385,"#d6dde2"]],"store":27,"h":0},"oven":{"b":[[0.92,0.88,0.9,0,0,0,"#2b2d31"],[0.72,0.45,0.02,0,0.2,-0.46,"#121417"],[0.6,0.33,0.01,0,0.26,-0.471,"#ff7a2a",1],[0.92,0.06,0.9,0,0.88,0,"#18191c"],[0.22,0.02,0.22,-0.22,0.94,-0.2,"#555"],[0.22,0.02,0.22,0.22,0.94,-0.2,"#555"],[0.22,0.02,0.22,-0.22,0.94,0.2,"#555"],[0.22,0.02,0.22,0.22,0.94,0.2,"#555"],[0.7,0.08,0.04,0,0.75,-0.46,"#3a3d42"]],"cook":1,"h":0.94},"microwave":{"b":[[0.72,0.42,0.52,0,0,0,"#dcdcdc"],[0.46,0.32,0.02,-0.09,0.05,-0.265,"#1d2a33","#ffcf6b"],[0.14,0.32,0.02,0.26,0.05,-0.265,"#9aa3a8"]],"cook":1,"toggle":1,"h":0.42},"sofa":{"b":[[0.9,0.42,1.94,0,0,0.5,"#6b4fa0"],[0.22,0.55,1.94,0.34,0.42,0.5,"#5a3f8c"],[0.9,0.62,0.2,0,0,-0.38,"#5a3f8c"],[0.9,0.62,0.2,0,0,1.38,"#5a3f8c"],[0.62,0.1,0.82,-0.08,0.42,0.03,"#7d61b3"],[0.62,0.1,0.82,-0.08,0.42,0.97,"#7d61b3"]],"sit":1,"two":1,"h":0.52},"armchair":{"b":[[0.86,0.4,0.86,0,0,0,"#b5523b"],[0.86,0.6,0.2,0,0.4,0.33,"#9c4431"],[0.16,0.6,0.86,-0.35,0,0,"#9c4431"],[0.16,0.6,0.86,0.35,0,0,"#9c4431"],[0.56,0.1,0.62,0,0.4,-0.06,"#c96a52"]],"sit":1,"h":0.5},"coffee":{"b":[[0.92,0.08,0.62,0,0.38,0,"W"],[0.08,0.38,0.08,-0.385,0,-0.23500000000000001,"W"],[0.08,0.38,0.08,-0.385,0,0.23500000000000001,"W"],[0.08,0.38,0.08,0.385,0,-0.23500000000000001,"W"],[0.08,0.38,0.08,0.385,0,0.23500000000000001,"W"]],"h":0.46},"tv":{"b":[[0.82,0.32,0.4,0,0,0.1,"#3a2a1f"],[0.06,0.18,0.06,0,0.32,0.1,"#222"],[1,0.62,0.07,0,0.48,0.1,"#111"],[0.9,0.54,0.01,0,0.52,0.06,"#0b1218","#4fb0ff"]],"toggle":1,"h":0},"floorlamp":{"b":[[0.36,0.05,0.36,0,0,0,"#333"],[0.06,1.45,0.06,0,0.05,0,"#444"],[0.44,0.36,0.44,0,1.36,0,"#f3e3b0",1]],"light":1,"h":0},"tablelamp":{"b":[[0.2,0.3,0.2,0,0,0,"#b5651d"],[0.38,0.26,0.38,0,0.3,0,"#fff2c4",1]],"light":1,"h":0},"wardrobe":{"b":[[0.96,1.92,0.62,0,0,0.17,"W"],[0.02,1.75,0.01,0,0.08,-0.145,"#3b2a18"],[0.05,0.12,0.03,-0.07,0.95,-0.15,"#d4af37"],[0.05,0.12,0.03,0.07,0.95,-0.15,"#d4af37"]],"store":27,"h":0},"counter":{"b":[[1,0.86,1,0,0,0,"#f0f0f0"],[1.02,0.06,1.02,0,0.86,0,"#5b5f66"],[0.4,0.05,0.02,-0.22,0.6,-0.51,"#888"],[0.4,0.05,0.02,0.22,0.6,-0.51,"#888"]],"craft":1,"h":0.92},"sink":{"b":[[1,0.86,1,0,0,0,"#f0f0f0"],[1.02,0.06,1.02,0,0.86,0,"#5b5f66"],[0.55,0.03,0.45,0,0.9,-0.05,"#8fd3ff"],[0.06,0.25,0.06,0,0.92,0.28,"#c0c0c0"],[0.06,0.06,0.2,0,1.13,0.2,"#c0c0c0"]],"drink":1,"h":0.92},"bathtub":{"b":[[0.92,0.55,1.92,0,0,0.5,"#f6f6f6"],[0.74,0.03,1.72,0,0.5,0.5,"#7cc4ff"],[0.06,0.25,0.06,0,0.55,1.35,"#c0c0c0"]],"sit":1,"two":1,"h":0.35},"toilet":{"b":[[0.46,0.38,0.56,0,0,0.05,"#fafafa"],[0.5,0.05,0.58,0,0.38,0.06,"#e8e8e8"],[0.52,0.46,0.22,0,0.36,-0.3,"#fafafa"]],"sit":1,"h":0.44},"washer":{"b":[[0.9,0.9,0.86,0,0,0,"#f2f2f2"],[0.52,0.52,0.02,0,0.17,-0.44,"#3b4d5c"],[0.42,0.42,0.01,0,0.22,-0.451,"#8fb7d9","#5fd0ff"],[0.7,0.1,0.02,0,0.76,-0.44,"#cfd8dc"]],"toggle":1,"h":0.9},"clock":{"b":[[0.6,1.9,0.46,0,0,0,"W"],[0.42,0.42,0.02,0,1.32,-0.24,"#f4efe0"],[0.03,0.16,0.01,0,1.5,-0.252,"#222"],[0.12,0.03,0.01,0.05,1.52,-0.252,"#222"],[0.04,0.5,0.02,0,0.55,-0.24,"#d4af37"],[0.14,0.14,0.02,0,0.48,-0.24,"#d4af37"]],"clock":1,"h":0},"plant":{"b":[[0.38,0.34,0.38,0,0,0,"#b5651d"],[0.6,0.45,0.6,0,0.34,0,"#3f8f3a"],[0.36,0.32,0.36,0,0.79,0,"#55b04f"],[0.12,0.12,0.12,0.15,0.7,-0.25,"#e84a5f"]],"h":0},"desk":{"b":[[1,0.08,0.62,0,0.72,0,"W"],[0.08,0.72,0.62,-0.46,0,0,"W"],[0.34,0.72,0.62,0.33,0,0,"W"],[0.28,0.18,0.02,0.33,0.4,-0.315,"#3b2a18"]],"h":0.8},"officechair":{"b":[[0.6,0.05,0.6,0,0,0,"#555"],[0.08,0.38,0.08,0,0.05,0,"#888"],[0.6,0.1,0.6,0,0.43,0,"#222"],[0.6,0.62,0.08,0,0.53,0.27,"#222"]],"sit":1,"h":0.53},"fireplace":{"b":[[1,1.05,0.55,0,0,0.22,20],[0.62,0.52,0.04,0,0.1,-0.06,"#111"],[0.48,0.3,0.03,0,0.12,-0.08,"#ff8a2a",1],[1.08,0.1,0.65,0,1.05,0.2,36]],"light":1,"h":0},"xmastree":{"b":[[0.15,0.3,0.15,0,0,0,238],[0.92,0.42,0.92,0,0.28,0,188],[0.72,0.4,0.72,0,0.66,0,188],[0.52,0.38,0.52,0,1.02,0,188],[0.3,0.34,0.3,0,1.36,0,188],[0.16,0.16,0.16,0,1.68,0,"#ffd700",1],[0.09,0.09,0.09,0.4,0.4,-0.3,"#e53935",1],[0.09,0.09,0.09,-0.38,0.45,0.2,"#1e88e5",1],[0.09,0.09,0.09,0.1,0.5,-0.46,"#fdd835",1],[0.09,0.09,0.09,-0.3,0.8,-0.3,"#8e24aa",1],[0.09,0.09,0.09,0.3,0.85,0.25,"#e53935",1],[0.09,0.09,0.09,0,1.15,-0.27,"#43a047",1],[0.09,0.09,0.09,0.2,1.2,0.15,"#fdd835",1],[0.09,0.09,0.09,-0.15,1.45,-0.1,"#1e88e5",1],[0.09,0.09,0.09,0.42,0.5,0.3,"#fdd835",1],[0.09,0.09,0.09,-0.2,0.55,0.43,"#e53935",1]],"light":1,"h":0},"giftred":{"b":[[0.6,0.44,0.6,0,0,0,"#c62828"],[0.62,0.46,0.1,0,0,0,"#ffd54f"],[0.1,0.46,0.62,0,0,0,"#ffd54f"],[0.24,0.12,0.08,-0.06,0.44,0,"#ffd54f"],[0.08,0.12,0.24,0.06,0.44,0,"#ffd54f"]],"gift":1,"h":0},"giftgreen":{"b":[[0.6,0.44,0.6,0,0,0,"#2e7d32"],[0.62,0.46,0.1,0,0,0,"#e53935"],[0.1,0.46,0.62,0,0,0,"#e53935"],[0.24,0.12,0.08,-0.06,0.44,0,"#e53935"],[0.08,0.12,0.24,0.06,0.44,0,"#e53935"]],"gift":1,"h":0},"giftblue":{"b":[[0.6,0.44,0.6,0,0,0,"#1565c0"],[0.62,0.46,0.1,0,0,0,"#f5f5f5"],[0.1,0.46,0.62,0,0,0,"#f5f5f5"],[0.24,0.12,0.08,-0.06,0.44,0,"#f5f5f5"],[0.08,0.12,0.24,0.06,0.44,0,"#f5f5f5"]],"gift":1,"h":0},"snowman":{"b":[[0.72,0.6,0.72,0,0,0,"#fafafa"],[0.52,0.46,0.52,0,0.58,0,"#f5f5f5"],[0.38,0.36,0.38,0,1.02,0,"#fafafa"],[0.05,0.05,0.04,-0.08,1.24,-0.2,"#111"],[0.05,0.05,0.04,0.08,1.24,-0.2,"#111"],[0.05,0.05,0.2,0,1.16,-0.28,"#ff8c00"],[0.46,0.04,0.46,0,1.38,0,"#111"],[0.3,0.24,0.3,0,1.41,0,"#111"],[0.55,0.08,0.55,0,0.98,0,"#d32f2f"],[0.05,0.05,0.04,0,0.85,-0.27,"#111"],[0.05,0.05,0.04,0,0.72,-0.27,"#111"]],"h":0},"candycane":{"b":[[0.12,0.15,0.12,0,0.0,0,"#fafafa"],[0.12,0.15,0.12,0,0.15,0,"#e53935"],[0.12,0.15,0.12,0,0.3,0,"#fafafa"],[0.12,0.15,0.12,0,0.44999999999999996,0,"#e53935"],[0.12,0.15,0.12,0,0.6,0,"#fafafa"],[0.12,0.15,0.12,0,0.75,0,"#e53935"],[0.12,0.15,0.12,0,0.8999999999999999,0,"#fafafa"],[0.12,0.12,0.15,0,1.0,-0.12,"#fafafa"],[0.12,0.15,0.12,0,0.88,-0.24,"#e53935"]],"h":0},"gingerhouse":{"b":[[0.8,0.5,0.8,0,0,0,"#a0522d"],[0.88,0.08,0.88,0,0.5,0,"#fafafa"],[0.62,0.2,0.62,0,0.58,0,"#8b4513"],[0.36,0.14,0.36,0,0.78,0,"#fafafa"],[0.2,0.3,0.02,0,0,-0.41,"#5d2e0c"],[0.14,0.14,0.02,0.25,0.25,-0.41,"#f5d76e",1],[0.14,0.14,0.02,-0.25,0.25,-0.41,"#f5d76e",1],[0.08,0.08,0.04,0.3,0.55,-0.44,"#e53935"],[0.08,0.08,0.04,-0.1,0.55,-0.44,"#43a047"]],"h":0},"reindeer":{"b":[[0.36,0.36,0.8,0,0.45,0,"#8b5a2b"],[0.09,0.45,0.09,-0.12,0,-0.3,"#6d4421"],[0.09,0.45,0.09,-0.12,0,0.3,"#6d4421"],[0.09,0.45,0.09,0.12,0,-0.3,"#6d4421"],[0.09,0.45,0.09,0.12,0,0.3,"#6d4421"],[0.18,0.3,0.18,0,0.75,-0.32,"#8b5a2b"],[0.26,0.24,0.34,0,0.98,-0.42,"#8b5a2b"],[0.08,0.08,0.06,0,1.02,-0.6,"#ff1744",1],[0.04,0.3,0.04,-0.1,1.2,-0.4,"#d7ccc8"],[0.04,0.3,0.04,0.1,1.2,-0.4,"#d7ccc8"],[0.16,0.04,0.04,-0.14,1.42,-0.4,"#d7ccc8"],[0.16,0.04,0.04,0.14,1.42,-0.4,"#d7ccc8"]],"h":0},"lights":{"b":[[0.07,1.45,0.07,-0.44,0,0,"#5b3a1e"],[0.07,1.45,0.07,0.44,0,0,"#5b3a1e"],[0.9,0.02,0.02,0,1.32,0,"#263238"],[0.07,0.09,0.07,-0.36,1.22,0,"#e53935",1],[0.07,0.09,0.07,-0.24,1.26,0,"#fdd835",1],[0.07,0.09,0.07,-0.12,1.22,0,"#43a047",1],[0.07,0.09,0.07,0.0,1.26,0,"#1e88e5",1],[0.07,0.09,0.07,0.12,1.22,0,"#e53935",1],[0.07,0.09,0.07,0.24,1.26,0,"#fdd835",1],[0.07,0.09,0.07,0.36,1.22,0,"#43a047",1]],"light":1,"h":0},"sleigh":{"b":[[0.04,0.06,1.7,-0.32,0,0.5,"#d4af37"],[0.04,0.06,1.7,0.32,0,0.5,"#d4af37"],[0.8,0.32,1.4,0,0.1,0.5,"#c62828"],[0.8,0.4,0.12,0,0.42,1.14,"#c62828"],[0.64,0.06,1.1,0,0.42,0.45,"#ffd54f"],[0.8,0.18,0.08,0,0.24,-0.22,"#d4af37"]],"sit":1,"two":1,"h":0.48},"jack":{"b":[[0.76,0.66,0.76,0,0,0,"#e67e22"],[0.64,0.7,0.64,0,-0.02,0,"#d35400"],[0.08,0.14,0.08,0,0.66,0,"#5d4037"],[0.12,0.1,0.01,-0.15,0.38,-0.385,"#ffcc33",1],[0.12,0.1,0.01,0.15,0.38,-0.385,"#ffcc33",1],[0.38,0.07,0.01,0,0.18,-0.385,"#ffcc33",1],[0.07,0.06,0.01,0,0.28,-0.385,"#ffcc33",1]],"light":1,"h":0},"grave":{"b":[[0.66,0.08,0.3,0,0,0,"#6e6e6e"],[0.56,0.76,0.16,0,0.08,0,"#8e8e8e"],[0.4,0.1,0.16,0,0.84,0,"#8e8e8e"],[0.04,0.32,0.01,0,0.38,-0.085,"#4a4a4a"],[0.2,0.04,0.01,0,0.56,-0.085,"#4a4a4a"],[0.7,0.05,0.6,0,0,-0.4,"#3e5a2e"]],"h":0},"cauldron":{"b":[[0.8,0.52,0.8,0,0.08,0,"#2b2b2b"],[0.66,0.04,0.66,0,0.56,0,"#4cff4c",1],[0.08,0.1,0.08,-0.31,0,-0.31,"#1d1d1d"],[0.08,0.1,0.08,-0.31,0,0.31,"#1d1d1d"],[0.08,0.1,0.08,0.31,0,-0.31,"#1d1d1d"],[0.08,0.1,0.08,0.31,0,0.31,"#1d1d1d"],[0.1,0.1,0.1,0.12,0.62,0.05,"#9cff9c",1],[0.08,0.08,0.08,-0.1,0.66,-0.1,"#9cff9c",1]],"light":1,"h":0},"scarecrow":{"b":[[0.09,1.4,0.09,0,0,0,"#6d4c41"],[1,0.08,0.08,0,1.05,0,"#6d4c41"],[0.5,0.5,0.26,0,0.68,0,"#8d6e63"],[0.34,0.3,0.3,0,1.18,0,"#e67e22"],[0.5,0.04,0.5,0,1.46,0,"#3e2723"],[0.26,0.2,0.26,0,1.48,0,"#3e2723"],[0.24,0.3,0.2,-0.4,0.82,0,"#c8a165"],[0.24,0.3,0.2,0.4,0.82,0,"#c8a165"]],"h":0},"skeleton":{"b":[[0.08,0.6,0.08,-0.1,0,0,"#e8e6dc"],[0.08,0.6,0.08,0.1,0,0,"#e8e6dc"],[0.3,0.08,0.14,0,0.6,0,"#e8e6dc"],[0.06,0.42,0.06,0,0.66,0,"#e8e6dc"],[0.34,0.04,0.18,0,0.72,0,"#e8e6dc"],[0.34,0.04,0.18,0,0.8099999999999999,0,"#e8e6dc"],[0.34,0.04,0.18,0,0.8999999999999999,0,"#e8e6dc"],[0.34,0.04,0.18,0,0.99,0,"#e8e6dc"],[0.06,0.5,0.06,-0.24,0.6,0,"#e8e6dc"],[0.06,0.5,0.06,0.24,0.6,0,"#e8e6dc"],[0.3,0.3,0.3,0,1.1,0,"#e8e6dc"],[0.07,0.07,0.02,-0.07,1.24,-0.15,"#111"],[0.07,0.07,0.02,0.07,1.24,-0.15,"#111"]],"h":0},"web":{"b":[[0.9,0.02,0.01,0,0.45,0,"#e0e0e0"],[0.02,0.9,0.01,0,0,0,"#e0e0e0"],[0.9,0.02,0.01,0,0.9,0,"#cfcfcf"],[0.65,0.02,0.01,0,0.78,0,"#cfcfcf"],[0.4,0.02,0.01,0,0.66,0,"#cfcfcf"],[0.9,0.02,0.01,0,0.0,0,"#cfcfcf"],[0.65,0.02,0.01,0,0.12,0,"#cfcfcf"],[0.4,0.02,0.01,0,0.24,0,"#cfcfcf"],[0.02,0.9,0.01,0.45,0.0,0,"#cfcfcf"],[0.02,0.65,0.01,0.33,0.125,0,"#cfcfcf"],[0.02,0.4,0.01,0.21000000000000002,0.25,0,"#cfcfcf"],[0.02,0.9,0.01,-0.45,0.0,0,"#cfcfcf"],[0.02,0.65,0.01,-0.33,0.125,0,"#cfcfcf"],[0.02,0.4,0.01,-0.21000000000000002,0.25,0,"#cfcfcf"]],"h":0},"candles":{"b":[[0.1,0.34,0.1,-0.15,0,0.05,"#f5f0e1"],[0.1,0.22,0.1,0.12,0,-0.1,"#f5f0e1"],[0.1,0.44,0.1,0.05,0,0.18,"#f5f0e1"],[0.05,0.07,0.05,-0.15,0.34,0.05,"#ffb300",1],[0.05,0.07,0.05,0.12,0.22,-0.1,"#ffb300",1],[0.05,0.07,0.05,0.05,0.44,0.18,"#ffb300",1]],"light":1,"h":0},"coffin":{"b":[[0.62,0.36,1.86,0,0,0.5,"#4a2c1a"],[0.66,0.06,1.9,0,0.36,0.5,"#3a2213"],[0.06,0.02,0.5,0,0.42,0.6,"#d4af37"],[0.3,0.02,0.06,0,0.42,0.45,"#d4af37"]],"two":1,"h":0.42},"eggred":{"b":[[0.3,0.36,0.3,0,0,0,"#e53935"],[0.22,0.12,0.22,0,0.36,0,"#e53935"],[0.32,0.06,0.32,0,0.14,0,"#fdd835"],[0.24,0.04,0.24,0,0.3,0,"#fdd835"]],"h":0},"eggblue":{"b":[[0.3,0.36,0.3,0,0,0,"#42a5f5"],[0.22,0.12,0.22,0,0.36,0,"#42a5f5"],[0.32,0.06,0.32,0,0.14,0,"#f48fb1"],[0.24,0.04,0.24,0,0.3,0,"#f48fb1"]],"h":0},"egggold":{"b":[[0.3,0.36,0.3,0,0,0,"#ffca28"],[0.22,0.12,0.22,0,0.36,0,"#ffca28"],[0.32,0.06,0.32,0,0.14,0,"#fff8e1"],[0.24,0.04,0.24,0,0.3,0,"#fff8e1"]],"h":0},"basket":{"b":[[0.7,0.28,0.5,0,0,0,"#c59b5f"],[0.06,0.5,0.06,-0.32,0.28,0,"#a1784a"],[0.06,0.5,0.06,0.32,0.28,0,"#a1784a"],[0.7,0.06,0.06,0,0.74,0,"#a1784a"],[0.6,0.06,0.42,0,0.26,0,"#8bc34a"],[0.16,0.2,0.16,-0.18,0.3,0,"#f48fb1"],[0.16,0.2,0.16,0,0.3,0.05,"#90caf9"],[0.16,0.2,0.16,0.18,0.3,-0.03,"#fff59d"]],"h":0},"bunny":{"b":[[0.42,0.44,0.5,0,0,0.05,"#f0e6dc"],[0.32,0.3,0.3,0,0.44,-0.12,"#f0e6dc"],[0.08,0.36,0.06,-0.08,0.72,-0.1,"#f0e6dc"],[0.08,0.36,0.06,0.08,0.72,-0.1,"#f0e6dc"],[0.04,0.26,0.02,-0.08,0.76,-0.135,"#f8bbd0"],[0.04,0.26,0.02,0.08,0.76,-0.135,"#f8bbd0"],[0.06,0.05,0.03,0,0.56,-0.28,"#f06292"],[0.04,0.04,0.02,-0.08,0.62,-0.275,"#111"],[0.04,0.04,0.02,0.08,0.62,-0.275,"#111"],[0.16,0.16,0.16,0,0.1,0.32,"#ffffff"]],"h":0}},
 RECIPES:[
  {o:1214,i:{47:4,102:3,100:1},at:21},{o:1213,i:{12:6,104:1},at:21},{o:1212,i:{102:6,104:1,22:1},at:21},{o:1211,i:{25:4,12:4,104:1},at:21},{o:1209,n:16,i:{102:6,100:1},at:21},{o:1210,i:{102:5},at:21},{o:1215,n:2,i:{102:2,7:1},at:21},{o:666,i:{47:3,102:3},at:21},{o:667,i:{102:2,19:1},at:21},{o:668,i:{102:3,19:2},at:21},{o:669,i:{102:4,94:1},at:21},{o:670,i:{102:2,19:2,43:1},at:21},{o:671,i:{6:5,47:1},at:21},{o:672,i:{47:2,102:2},at:21},{o:673,i:{102:2,19:1,43:1},at:21},{o:674,i:{48:2,47:1},at:21},{o:675,i:{102:2,47:2},at:21},{o:676,n:2,i:{47:1},at:21},{o:677,n:2,i:{45:1,108:1},at:21},{o:678,i:{19:1,102:1,677:1},at:21},
  {o:658,i:{6:2,48:1},at:21},{o:659,i:{19:3,46:1},at:21},{o:660,i:{171:4,48:1},at:21},{o:661,i:{43:1,103:1},at:21},{o:662,i:{48:3,47:2},at:21},{o:663,i:{7:1,48:1},at:21},{o:664,i:{19:1,29:1},at:21},{o:665,i:{171:12,51:2,43:2},at:21},{o:109,i:{650:3},at:21},{o:45,i:{650:9},at:21},{o:651,i:{6:2,100:2},at:21},{o:1209,i:{6:1,100:2},at:21},{o:1210,i:{102:1,100:2},at:21},{o:287,i:{6:6},at:21},{o:291,n:4,i:{102:1,101:1},at:21},{o:652,i:{102:2,100:2},at:21},{o:653,i:{102:3,6:4,100:2},at:21},{o:657,i:{102:3,100:2},at:21},{o:656,i:{655:1,fuel:1},at:22},{o:649,n:2,i:{650:1}},{o:1195,i:{2:1}},
  {o:1000,n:8,i:{9:4,14:4,47:1},at:21},{o:1016,n:4,i:{28:4,47:1},at:22},{o:1032,n:8,i:{19:8,47:1},at:21},{o:1001,n:8,i:{9:4,14:4,39:1},at:21},{o:1017,n:4,i:{28:4,39:1},at:22},{o:1033,n:8,i:{19:8,39:1},at:21},{o:1002,n:8,i:{9:4,14:4,96:1},at:21},{o:1018,n:4,i:{28:4,96:1},at:22},{o:1034,n:8,i:{19:8,96:1},at:21},{o:1003,n:8,i:{9:4,14:4,211:1},at:21},{o:1019,n:4,i:{28:4,211:1},at:22},{o:1035,n:8,i:{19:8,211:1},at:21},{o:1004,n:8,i:{9:4,14:4,30:1},at:21},{o:1020,n:4,i:{28:4,30:1},at:22},{o:1036,n:8,i:{19:8,30:1},at:21},{o:1005,n:8,i:{9:4,14:4,79:1},at:21},{o:1021,n:4,i:{28:4,79:1},at:22},{o:1037,n:8,i:{19:8,79:1},at:21},{o:1006,n:8,i:{9:4,14:4,206:1},at:21},{o:1022,n:4,i:{28:4,206:1},at:22},{o:1038,n:8,i:{19:8,206:1},at:21},{o:1007,n:8,i:{9:4,14:4,12:1},at:21},{o:1023,n:4,i:{28:4,12:1},at:22},{o:1039,n:8,i:{19:8,12:1},at:21},{o:1008,n:8,i:{9:4,14:4,3:1},at:21},{o:1024,n:4,i:{28:4,3:1},at:22},{o:1040,n:8,i:{19:8,3:1},at:21},{o:1009,n:8,i:{9:4,14:4,86:1},at:21},{o:1025,n:4,i:{28:4,86:1},at:22},{o:1041,n:8,i:{19:8,86:1},at:21},{o:1010,n:8,i:{9:4,14:4,207:1},at:21},{o:1026,n:4,i:{28:4,207:1},at:22},{o:1042,n:8,i:{19:8,207:1},at:21},{o:1011,n:8,i:{9:4,14:4,93:1},at:21},{o:1027,n:4,i:{28:4,93:1},at:22},{o:1043,n:8,i:{19:8,93:1},at:21},{o:1012,n:8,i:{9:4,14:4,2:1},at:21},{o:1028,n:4,i:{28:4,2:1},at:22},{o:1044,n:8,i:{19:8,2:1},at:21},{o:1013,n:8,i:{9:4,14:4,5:1},at:21},{o:1029,n:4,i:{28:4,5:1},at:22},{o:1045,n:8,i:{19:8,5:1},at:21},{o:1014,n:8,i:{9:4,14:4,29:1},at:21},{o:1030,n:4,i:{28:4,29:1},at:22},{o:1046,n:8,i:{19:8,29:1},at:21},{o:1015,n:8,i:{9:4,14:4,101:1},at:21},{o:1031,n:4,i:{28:4,101:1},at:22},{o:1047,n:8,i:{19:8,101:1},at:21},{o:1048,i:{43:1,29:1},at:21},{o:1049,i:{43:1,39:1},at:21},{o:1050,i:{43:1,30:1},at:21},{o:1051,i:{43:1,79:1},at:21},{o:1052,i:{43:1,86:1},at:21},{o:1053,i:{43:1,93:1},at:21},{o:1054,i:{43:1,207:1},at:21},{o:1055,i:{43:1,206:1},at:21},{o:1056,n:2,i:{38:1,93:1},at:21},{o:1057,n:2,i:{38:1,86:1},at:21},{o:1058,n:2,i:{38:1,5:1},at:21},{o:1059,n:2,i:{38:1,206:1},at:21},{o:1060,n:2,i:{38:1,207:1},at:21},{o:1061,n:2,i:{38:1,29:1},at:21},{o:1062,n:2,i:{38:1,30:1},at:21},{o:1064,i:{87:1,19:1},at:21},{o:1065,n:4,i:{25:4,104:1},at:21},{o:1066,n:4,i:{36:4,44:1},at:21},{o:1067,n:4,i:{1066:4},at:21},{o:1068,n:2,i:{1066:2},at:21},{o:1069,i:{6:8,1066:1},at:21},{o:1070,i:{33:1,49:1},at:21},{o:1071,n:4,i:{1070:1},at:21},{o:1072,n:4,i:{33:1,101:1},at:21},{o:1073,n:4,i:{44:1},at:21},{o:1074,n:4,i:{1073:4},at:21},{o:1075,n:2,i:{1073:2},at:21},{o:1076,n:4,i:{97:4},at:21},{o:1077,n:2,i:{1076:2},at:21},{o:1078,n:2,i:{99:2,3:2},at:21},{o:1079,n:4,i:{1078:4},at:21},{o:1080,n:4,i:{49:4},at:21},{o:1081,n:4,i:{2:3,45:1},at:21},{o:1082,i:{109:9},at:21},{o:1083,i:{99:4,79:4},at:21},{o:1084,i:{45:2,108:2},at:21},{o:1085,i:{105:4,101:1},at:21},{o:1086,n:4,i:{45:4},at:21},{o:1087,n:4,i:{45:2,47:1},at:21},{o:1088,i:{6:8},at:21},{o:1089,i:{6:8,29:1},at:21},{o:1090,i:{6:8,93:1},at:21},{o:1091,i:{6:8,5:1},at:21},{o:1092,i:{6:8,30:1},at:21},{o:1098,n:4,i:{1070:1,7:1},at:21},{o:1099,i:{1070:2,7:3},at:21},{o:1100,i:{1070:1,7:2},at:21},{o:1101,i:{109:6,7:1},at:21},{o:1102,n:2,i:{3:2,101:1},at:21},{o:1103,n:4,i:{102:3},at:21},{o:1104,n:4,i:{19:4,49:1},at:21},{o:1105,n:4,i:{19:4,25:1},at:21},{o:1106,i:{645:4},at:21},{o:1107,i:{6:6,45:3},at:21},{o:1108,i:{107:3,45:1,108:1},at:21},{o:1109,i:{539:2,45:2,108:1},at:21},{o:1110,i:{501:2,506:1,105:1},at:21},{o:1113,i:{6:6,100:2},at:21},{o:1130,n:4,i:{2:4,14:1},at:21},{o:1131,n:2,i:{52:2,163:1},at:21},{o:1132,n:4,i:{3:4,101:1},at:21},{o:1133,n:4,i:{53:2,3:2},at:21},{o:1134,n:4,i:{52:4},at:21},{o:1135,i:{1073:1},at:21},{o:1136,i:{1078:1},at:21},{o:1137,n:4,i:{1073:4},at:21},{o:1138,n:4,i:{1078:4},at:21},{o:1139,n:2,i:{98:2},at:21},{o:1140,i:{14:9},at:21},{o:1141,i:{101:4,30:1},at:21},{o:1142,i:{26:9},at:21},{o:1143,i:{16:9},at:21},{o:1144,i:{17:9},at:21},{o:1145,n:2,i:{82:2},at:21},{o:1146,n:4,i:{47:4},at:21},{o:1147,i:{28:1},at:21},{o:1148,n:4,i:{28:4},at:21},{o:1149,n:4,i:{153:1},at:21},{o:1150,n:3,i:{153:1},at:21},{o:1151,i:{6:4},at:21},{o:1152,n:4,i:{99:1},at:21},{o:1162,n:2,i:{7:1,53:1},at:21},{o:1118,i:{6:8,47:1},at:21},{o:1119,i:{6:8,39:1},at:21},{o:1120,i:{6:8,96:1},at:21},{o:1121,i:{6:8,211:1},at:21},{o:1122,i:{6:8,79:1},at:21},{o:1123,i:{6:8,206:1},at:21},{o:1124,i:{6:8,12:1},at:21},{o:1125,i:{6:8,3:1},at:21},{o:1126,i:{6:8,86:1},at:21},{o:1127,i:{6:8,207:1},at:21},{o:1128,i:{6:8,2:1},at:21},{o:1129,i:{6:8,101:1},at:21},{o:1163,i:{33:1,102:2},at:21},{o:1167,i:{153:2},at:21},{o:1171,i:{97:6},at:21},{o:1175,i:{81:6},at:21},{o:1179,i:{98:6},at:21},{o:1183,i:{25:2,19:4},at:21},{o:1187,i:{162:6},at:21},{o:1191,i:{1070:2},at:21},{o:1114,n:4,i:{47:1,6:1},at:21},{o:1115,n:4,i:{47:1,6:1,29:1},at:21},{o:1116,n:4,i:{47:1,6:1,93:1},at:21},{o:1117,n:4,i:{47:1,6:1,5:1},at:21},{o:1093,i:{4:1,29:1},at:21},{o:1095,i:{4:1,207:1},at:21},{o:600,i:{102:6,27:1},at:21},{o:601,i:{12:6,102:2,22:1},at:21},{o:602,i:{102:3,19:1,43:1},at:21},{o:603,i:{48:4,6:3},at:21},{o:604,i:{48:2,6:2},at:21},{o:605,i:{6:3,100:2},at:21},{o:606,i:{102:2,19:2,43:1},at:21},{o:607,i:{102:1,100:2,43:1},at:21},{o:608,i:{6:1,47:1,7:1},at:21},{o:609,i:{6:8},at:21},{o:610,i:{6:4,49:2},at:21},{o:611,i:{102:2,49:2},at:21},{o:612,i:{49:5},at:21},{o:613,i:{49:3},at:21},{o:614,i:{102:4,19:1},at:21},{o:615,i:{6:5,103:1},at:21},{o:616,i:{28:1,38:1},at:21},{o:617,i:{6:5},at:21},{o:618,i:{94:2,102:1},at:21},{o:619,i:{20:6,101:1},at:21},{o:620,i:{171:6,51:1,43:1},at:21},{o:621,i:{47:2,48:1},at:21},{o:622,i:{47:2,5:1},at:21},{o:623,i:{47:2,93:1},at:21},{o:624,i:{46:3,39:1},at:21},{o:625,i:{47:1,48:1},at:21},{o:626,i:{45:2,106:1},at:21},{o:627,i:{2:3,4:1},at:21},{o:628,i:{100:2,43:1,19:1},at:21},{o:629,i:{6:4,34:1,48:2},at:21},{o:630,i:{39:1,7:1},at:21},{o:631,i:{36:2},at:21},{o:632,i:{102:7},at:21},{o:633,i:{45:2,39:1,100:2},at:21},{o:634,i:{109:6},at:21},{o:635,i:{100:1,47:1},at:21},{o:636,i:{7:2,47:1},at:21},{o:637,i:{6:6,103:1},at:21},{o:638,i:{29:1,47:1},at:21},{o:639,i:{93:1,47:1},at:21},{o:640,i:{103:2,47:1},at:21},{o:641,i:{45:1,29:1,30:1},at:21},{o:642,i:{49:2,47:1},at:21},{o:643,i:{539:2},at:21},{o:644,i:{19:1,102:4,101:1},at:21},{o:645,n:4,i:{114:1,1106:1},at:21},{o:647,n:2,i:{45:1,108:1},at:21},{o:648,n:4,i:{506:1,645:1},at:22},
  {o:504,n:2,i:{500:1},at:21},{o:505,i:{501:2},at:228},{o:506,n:3,i:{45:1,114:1},at:21},{o:507,n:2,i:{506:1},at:21},{o:508,i:{503:1,114:1},at:228},{o:509,n:2,i:{105:1},at:21},{o:510,i:{509:1},at:229},{o:511,n:2,i:{126:1},at:21},{o:512,i:{511:1},at:229},{o:513,i:{109:1,510:1,504:1,501:1},at:21},{o:514,i:{500:1,501:1,502:1},at:228},{o:515,i:{105:1,502:1,501:1},at:228},{o:516,i:{507:1,509:1,505:1},at:228},{o:517,i:{508:1,502:1},at:229},{o:518,i:{508:1,90:1},at:228},{o:519,i:{126:1,505:1,502:1},at:228},{o:520,i:{501:2,502:1,39:1},at:228},{o:521,i:{39:1,502:1},at:228},{o:522,n:4,i:{107:3,506:1},at:229},{o:523,i:{107:1,108:1,461:1},at:21},{o:524,i:{504:1,501:1,502:1},at:21},{o:525,i:{508:1,511:1},at:21},{o:526,i:{108:4,115:1},at:21},{o:527,i:{107:2,115:1},at:228},{o:528,i:{507:1,106:1,502:1},at:228},{o:529,i:{507:1,500:1,501:1},at:228},{o:530,n:2,i:{504:2,509:1},at:228},{o:531,i:{106:1,501:1,502:1,100:1},at:229},{o:532,i:{502:2,109:1},at:228},{o:533,n:2,i:{506:1,500:1,509:1},at:228},{o:534,i:{106:1,505:1},at:229},{o:535,i:{127:1,502:1},at:229},{o:536,i:{106:2,503:1,502:1},at:228},{o:537,i:{509:1,506:1,502:1},at:229},{o:538,i:{39:1,508:1,502:1},at:229},{o:539,i:{115:1,461:2},at:228},{o:540,i:{461:2,114:1},at:228},{o:228,i:{102:3,100:1},at:21},{o:229,i:{12:5,22:1},at:21},{o:222,n:4,i:{220:1}},{o:226,n:4,i:{224:1}},{o:240,i:{503:9},at:21},{o:241,i:{2:4,105:1},at:21},
  {o:164,i:{50:4}},{o:165,i:{80:4}},{o:166,i:{67:4}},{o:169,n:4,i:{157:1}},{o:170,n:4,i:{158:1}},{o:167,i:{169:4}},{o:168,i:{170:4}},
  {o:141,i:{102:5},at:21},{o:142,i:{102:8},at:21},{o:143,i:{102:7},at:21},{o:144,i:{102:4},at:21},
  {o:145,i:{104:5},at:21},{o:146,i:{104:8},at:21},{o:147,i:{104:7},at:21},{o:148,i:{104:4},at:21},
  {o:134,i:{102:1,14:1}},{o:49,i:{135:4},at:21},{o:54,n:4,i:{52:4},at:22},{o:67,n:4,i:{65:1}},{o:80,n:4,i:{78:1}},{o:77,i:{63:4,138:1},at:21},{o:153,i:{102:9},at:21},
  {o:115,n:3,i:{19:3},at:21},{o:116,i:{114:1,108:1}},{o:117,i:{114:1,103:1}},{o:118,i:{114:1,124:1}},{o:119,i:{107:1,103:8},at:21},{o:109,n:3,i:{45:1}},{o:127,i:{126:1,fuel:1},at:22},
  {o:129,i:{6:4,100:2},at:21},{o:130,i:{6:3,100:4},at:21},{o:131,i:{47:3,6:3},at:21},{o:128,i:{6:5},at:21},
  {o:6,n:4,i:{4:1}},{o:100,n:4,i:{6:2}},{o:21,n:1,i:{6:4}},{o:7,n:4,i:{100:1,101:1}},
  {o:110,i:{6:3,100:2},at:21},{o:120,i:{6:2,100:1},at:21},
  {o:111,i:{12:3,100:2},at:21},{o:121,i:{12:2,100:1},at:21},
  {o:22,i:{12:8},at:21},
  {o:102,i:{16:1,fuel:1},at:22},{o:103,i:{17:1,fuel:1},at:22},{o:19,i:{9:1,fuel:1},at:22},{o:3,i:{12:1,fuel:1},at:22},
  {o:106,i:{105:1,fuel:1},at:22},{o:20,i:{28:1,fuel:1},at:22},
  {o:112,i:{102:3,100:2},at:21},{o:122,i:{102:2,100:1},at:21},
  {o:113,i:{104:3,100:2},at:21},{o:123,i:{104:2,100:1},at:21},
  {o:36,n:4,i:{3:4},at:21},{o:23,i:{6:6},at:21},{o:24,i:{9:4,14:4},at:21},
  {o:33,i:{102:9},at:21},{o:34,i:{103:9},at:21},{o:35,i:{104:9},at:21},{o:32,i:{12:1,5:1},at:21},{o:108,n:4,i:{40:1}},{o:41,n:4,i:{9:4},at:21},{o:50,n:4,i:{51:1},at:21},
  {o:470,i:{47:6,4:1},at:21},{o:471,i:{470:1,102:4},at:21},{o:472,i:{471:1,103:4},at:21},{o:473,i:{472:1,104:4},at:21},
  {o:408,i:{400:1,fuel:1},at:192},{o:409,i:{401:1,fuel:1},at:192},{o:410,i:{402:1,fuel:1},at:192},{o:411,i:{403:1,fuel:1},at:192},{o:412,i:{404:1,fuel:1},at:192},{o:413,i:{406:1,fuel:1},at:192},{o:405,i:{179:1,fuel:1},at:192},{o:192,i:{191:6,22:1,102:2},at:21},{o:191,n:1,i:{189:1}},{o:190,n:4,i:{191:4},at:21},{o:420,i:{409:3,100:2},at:21},{o:430,i:{409:2,100:1},at:21},{o:421,i:{408:3,100:2},at:21},{o:431,i:{408:2,100:1},at:21},{o:422,i:{411:3,100:2},at:21},{o:432,i:{411:2,100:1},at:21},{o:423,i:{412:3,100:2},at:21},{o:433,i:{412:2,100:1},at:21},{o:424,i:{413:3,100:2},at:21},{o:434,i:{413:2,100:1},at:21},{o:425,i:{405:3,100:2},at:21},{o:435,i:{405:2,100:1},at:21},{o:426,i:{410:3,100:2},at:21},{o:436,i:{410:2,100:1},at:21},{o:181,i:{408:9},at:21},{o:182,i:{409:9},at:21},{o:183,i:{410:9},at:21},{o:184,i:{411:9},at:21},{o:185,i:{412:9},at:21},{o:186,i:{405:9},at:21},{o:187,i:{413:9},at:21},{o:437,i:{438:1,408:4,412:2},at:192},{o:441,i:{440:1,fuel:1},at:22},{o:442,n:2,i:{109:1,fuel:1},at:22},{o:443,i:{442:1,461:2}},{o:450,i:{408:5},at:21},{o:454,i:{412:5},at:21},{o:451,i:{408:8},at:21},{o:455,i:{412:8},at:21},{o:452,i:{408:7},at:21},{o:456,i:{412:7},at:21},{o:453,i:{408:4},at:21},{o:457,i:{412:4},at:21},{o:96,i:{460:4},at:21},{o:200,n:2,i:{100:1,45:1}},{o:212,i:{21:1,47:1}},{o:213,i:{21:1,48:1}},{o:214,i:{21:1,89:1}},{o:215,i:{21:1,30:1}},{o:216,i:{21:1,31:1}},{o:217,i:{21:1,93:1}},{o:218,i:{21:1,94:1}},{o:219,i:{21:1,29:1}}
 ],
 GOALS:[["Punch a tree",s=>s.inv[4]>0],["Make a crafting table",s=>s.has(21)],["Craft a wooden pickaxe",s=>s.has(110)],["Mine stone",s=>s.inv[12]>0],
  ["Craft a stone pickaxe",s=>s.has(111)],["Build a furnace",s=>s.has(22)],["Find coal",s=>s.inv[101]>0],["Light a torch",s=>s.has(7)],["Smelt iron",s=>s.inv[102]>0],
  ["Iron pickaxe",s=>s.has(112)],["Find a diamond",s=>s.inv[104]>0],["Diamond sword",s=>s.has(123)],["Defeat a golem",s=>s.golems>0]],
 init(){this.a=true;this.ready=false;this.dim=this.dim||localStorage.getItem("vxDim")||"o";this.portal=null;this._outP=false;cv3d.innerHTML="";$("modOverlay").classList.add("hidden");
  hudTitle("VOXELCRAFT","");
  this.scene=new THREE.Scene();this._skyD=new THREE.Color(0x8cc4ff);this._skyN=new THREE.Color(0x05081a);this._skyC=new THREE.Color(0x8cc4ff);
  this.scene.background=this._skyC;this.scene.fog=new THREE.Fog(this._skyC,24,62);
  this.camera=new THREE.PerspectiveCamera(this.optGet().fov,innerWidth/innerHeight,.05,200);this.camera.rotation.order='YXZ';this.scene.add(this.camera);
  this.renderer=new THREE.WebGLRenderer({antialias:false,powerPreference:"high-performance"});this.renderer.setPixelRatio(Math.min(window.devicePixelRatio||1,1.3));this.renderer.setSize(innerWidth,innerHeight);
  this._w=innerWidth;this._h=innerHeight;cv3d.appendChild(this.renderer.domElement);
  this.amb=new THREE.AmbientLight(0xffffff,.55);this.scene.add(this.amb);
  this.sun=new THREE.DirectionalLight(0xfff4e0,.8);this.scene.add(this.sun);this.scene.add(this.sun.target);
  this._skyGr=new THREE.Color(0x707a86);this._skyG=new THREE.Color();this._white=new THREE.Color(0xffffff);
  this.fx=localStorage.getItem("vxFx")!=="0";this.sun.shadow.mapSize.set(1024,1024);{const sc=this.sun.shadow.camera;sc.left=sc.bottom=-26;sc.right=sc.top=26;sc.near=1;sc.far=140}this.sun.shadow.bias=-.0006;this.sun.shadow.normalBias=.04;this.applyFx();
  this.hemi=new THREE.HemisphereLight(0xbfdcff,0x6b5a40,.3);this.scene.add(this.hemi);
  const sunM=new THREE.Mesh(new THREE.PlaneGeometry(26,26),new THREE.MeshBasicMaterial({map:this.etex("sun"),blending:THREE.AdditiveBlending,transparent:true,depthWrite:false,fog:false}));this.sunMesh=sunM;this.scene.add(sunM);
  const mt=this.etex("moon_phases","m");mt.repeat.set(.25,.5);const ph=randi(0,7);mt.offset.set((ph%4)/4,ph<4?.5:0);const moonM=new THREE.Mesh(new THREE.PlaneGeometry(24,24),new THREE.MeshBasicMaterial({map:mt,blending:THREE.AdditiveBlending,transparent:true,depthWrite:false,fog:false}));this.moonMesh=moonM;this.scene.add(moonM);
  this.stars=(()=>{const g=new THREE.BufferGeometry(),p=[];/* small, few and high: none near the horizon (the far ones), each a fine point */for(let i=0;i<320;i++){const u=Math.random()*6.28,v=.32+Math.random()*1.15;p.push(Math.cos(u)*Math.cos(v)*150,Math.sin(v)*150,Math.sin(u)*Math.cos(v)*150)}g.setAttribute("position",new THREE.Float32BufferAttribute(p,3));const m=new THREE.Points(g,new THREE.PointsMaterial({color:0xdfe6ff,size:.55,fog:false,transparent:true,opacity:0}));this.scene.add(m);return m})();
  this.clouds=(()=>{const t=this.etex("clouds","c");t.repeat.set(1,1);const m=new THREE.Mesh(new THREE.PlaneGeometry(640,640),new THREE.MeshBasicMaterial({map:t,transparent:true,opacity:.8,depthWrite:false,fog:false,side:THREE.DoubleSide}));m.rotation.x=-Math.PI/2;m.position.y=this.SH+14;this.scene.add(m);return m})();
  this.world=new THREE.Group();this.scene.add(this.world);this.chunks={};this.dirty=new Set();
  this.torchLights=[];for(let i=0;i<8;i++){const l=new THREE.PointLight(0xffb060,0,14,1.4);this.scene.add(l);this.torchLights.push(l)}
  this.cks=new Map();this.cs=new Map();this.cmod=new Set();this.saved=new Set();this.loadedK=new Set();this.rdone=new Set();this._ox=0;this._oz=0;this._gm=false;this._lcx=NaN;this.villages=[];this.arenas=[];this.flying=false;this.seed=null;this.wid=+(localStorage.getItem("vxWorld")||0);
  this.mobs=[];this.animals=[];this.tnts=[];this.drops=[];this.golems=0;this.goal=0;this.mineT=0;this.mineAt=null;this.swing=0;this.menu=null;this.saveT=0;this.ovT=0;this.creative=false;
  this.inv={};this.bp={};this.hot=[0,0,0,0,0,0,0,0,0];this.sel=0;this.time=this.DAYLEN*.3;
  this.buildHud();try{document.body.classList.add("vxpix")}catch(e){}
  const ii=new Image();ii.onload=()=>{this.itemsImg=ii;this._ic={};this._ic3={};if(this.ready){this.drawHud();this.refreshHand()}};ii.src="items.png";
  const img=new Image();img.onload=()=>{const i2=new Image();i2.onload=()=>{this._t2=i2;const i3=new Image();i3.onload=()=>{this._t3=i3;this.start(img)};i3.onerror=()=>this.start(img);i3.src="terrain3.png"};i2.onerror=()=>this.start(img);i2.src="terrain2.png"};img.onerror=()=>this.start(null);img.src="terrain.png"},
 start(img){if(!this.a)return;
  const c=document.createElement("canvas");c.width=256;c.height=768;const x=c.getContext("2d");
  if(img)x.drawImage(img,0,0);if(this._t3)x.drawImage(this._t3,0,512);if(this._t2)x.drawImage(this._t2,0,256);if(!img){for(const id in this.B){const b=this.B[id];for(const t of b.t){x.fillStyle=["#7cbf5a","#888","#86603a"][t%3];x.fillRect(t%16*16,(t>>4)*16,16,16)}}}
  this.paintX(c);this.texDetail(c);this.atlasCanvas=c;{const o=document.createElement("canvas");o.width=256;o.height=768;o.getContext("2d").drawImage(c,0,0);this._atlasOrig=o}this.packApply(true);
  const tex=new THREE.CanvasTexture(c);tex.magFilter=THREE.NearestFilter;tex.minFilter=THREE.NearestFilter;tex.generateMipmaps=false;this.atlas=tex;
  this.matSolid=new THREE.MeshPhongMaterial({map:tex,vertexColors:true,alphaTest:.5,shininess:0,specular:0x000000});
  this._uN=this._uN||{value:1};this._uSe=this._uSe||{value:new THREE.Vector3()};this.matSolid.onBeforeCompile=sh=>{sh.uniforms.uNight=this._uN;sh.vertexShader="attribute float bl;\nvarying float vBl;\n"+sh.vertexShader.replace("#include <begin_vertex>","#include <begin_vertex>\nvBl=bl;");
   sh.uniforms.uSe=this._uSe;sh.fragmentShader="varying float vBl;\nuniform float uNight;\nuniform vec3 uSe;\n"+sh.fragmentShader.replace("#include <map_fragment>","#include <map_fragment>\n{float gd=diffuseColor.g-max(diffuseColor.r,diffuseColor.b);if(gd>.05){vec3 c=diffuseColor.rgb;float k=smoothstep(.05,.18,gd);vec3 au=vec3(c.g*1.18,c.g*.6,c.b*.35);vec3 wi=mix(c,vec3(dot(c,vec3(.3,.45,.25))*1.05+.18),.65);vec3 sp=c*vec3(.95,1.08,.9);c=mix(c,au,uSe.x*k);c=mix(c,wi,uSe.y*k);c=mix(c,sp,uSe.z*k);diffuseColor.rgb=c;}}").replace("#include <emissivemap_fragment>","#include <emissivemap_fragment>\ntotalEmissiveRadiance+=diffuseColor.rgb*vBl*vec3(1.0,.78,.5)*.9*uNight;")};
  this.matPlant=new THREE.MeshPhongMaterial({map:tex,vertexColors:true,alphaTest:.5,side:THREE.DoubleSide,shininess:0,specular:0x000000});
  /* grass, flowers and crops lean in the wind: only the top edge of each plane moves (the top of a tile in the atlas) */
  this._uT=this._uT||{value:0};this.matPlant.onBeforeCompile=sh=>{sh.uniforms.uT=this._uT;sh.uniforms.uSe=this._uSe;sh.fragmentShader="uniform vec3 uSe;\n"+sh.fragmentShader.replace("#include <map_fragment>","#include <map_fragment>\n{float gd=diffuseColor.g-max(diffuseColor.r,diffuseColor.b);if(gd>.05){vec3 c=diffuseColor.rgb;float k=smoothstep(.05,.18,gd);vec3 au=vec3(c.g*1.18,c.g*.6,c.b*.35);vec3 wi=mix(c,vec3(dot(c,vec3(.3,.45,.25))*1.05+.18),.65);vec3 sp=c*vec3(.95,1.08,.9);c=mix(c,au,uSe.x*k);c=mix(c,wi,uSe.y*k);c=mix(c,sp,uSe.z*k);diffuseColor.rgb=c;}}");sh.vertexShader="uniform float uT;\n"+sh.vertexShader.replace("#include <begin_vertex>","#include <begin_vertex>\nif(fract(uv.y*48.0)>.5){float wp=position.x*.73+position.z*.51;transformed.x+=sin(uT*1.9+wp)*.07+sin(uT*4.3+wp*2.1)*.02;transformed.z+=cos(uT*1.5+wp*1.3)*.05;}")};
  this.matWater=new THREE.MeshLambertMaterial({map:tex,vertexColors:true,transparent:true,opacity:.72,depthWrite:false,side:THREE.DoubleSide});
  /* the water's surface rolls in slow waves */
  this.matWater.onBeforeCompile=sh=>{sh.uniforms.uT=this._uT;sh.vertexShader="uniform float uT;\n"+sh.vertexShader.replace("#include <begin_vertex>","#include <begin_vertex>\nfloat fy=fract(position.y);if(fy>.8&&fy<.95){transformed.y+=sin(uT*1.6+position.x*.9+position.z*.6)*.035+sin(uT*2.7-position.z*1.3)*.02-.04;}")};
  this.matLava=new THREE.MeshBasicMaterial({map:tex,vertexColors:true});
  this.crack=[];for(let i=0;i<10;i++){const t=tex.clone();t.needsUpdate=true;t.repeat.set(1/16,1/48);const k=240+i;t.offset.set((k%16)/16,1-((k>>4)+1)/48);
   this.crack.push(new THREE.MeshBasicMaterial({map:t,transparent:true,alphaTest:.1,depthWrite:false,polygonOffset:true,polygonOffsetFactor:-2,opacity:.85}))}
  this.crackMesh=new THREE.Mesh(new THREE.BoxGeometry(1.006,1.006,1.006),this.crack[0]);this.crackMesh.visible=false;this.scene.add(this.crackMesh);
  this.outline=new THREE.LineSegments(new THREE.EdgesGeometry(new THREE.BoxGeometry(1.004,1.004,1.004)),new THREE.LineBasicMaterial({color:0x000000,transparent:true,opacity:.6}));this.outline.visible=false;this.scene.add(this.outline);
  this.hand=new THREE.Group();this.hand.position.set(.42,-.38,-.62);this.camera.add(this.hand);
  if(!this.load()){this.portal=null;if(this.dim==='n')this.genNether();else if(this.dim==='e')this.genEnd();else if(this.dim==='a')this.genAether();else if(this.dim==='t')this.genTwilight();else if(this.dim==='d')this.genDungeon();else this.gen();this.inv={};this.hot=[0,0,0,0,0,0,0,0,0];this.pl=null;this.furn=this.furn||[]}
  if(this.dim!=='o'&&!this.furn)this.furn=[];
  const C=this._carry;const showT=!C&&!this._skipT;this._skipT=false;if(C){this._carry=null;this.inv=C.inv;this.hot=C.hot;this.creative=C.cr;const q=this.portal||this.findSpawn();this.pl=Object.assign({},C.pl,{x:q.x+.5,y:q.y+1.62,z:q.z+.5,vy:0,fallY:q.y+1.62,sit:null,hurt:1})}
  if(this.dim==='o')this.seedInit();
  if(!this.pl){const p=this.findSpawn();this.pl={x:p.x,y:p.y,z:p.z,vy:0,yaw:0,pitch:-.1,hp:20,food:20,hurt:0,onGround:false,fallY:p.y,air:10}}this.pl.sit=null;this.pumpSync(2);
  if(!this.loadedOnce)this.village=this.village||null;if(this.dim==='o')this.spawnAnimals(14);if(this.village&&this.dim==='o'){this.spawnAnimals(5,this.village.x,this.village.z,12);if(this._pen)this.spawnAnimals(4,this._pen.x,this._pen.z,2)}if(this.dim==='o'){if(!this.villages.length&&this.village)this.villages.push(this.village);this.villages.forEach(v=>this.spawnVillagersAt(v))}this.makeLife();this.buildFurn();this.dimLook();this.shaderApply();this.ready=true;this.applyWorldOpts();this.refreshHand();this.drawHud();if(showT&&this.dim==='o')this.openPanel("title")},
 /* ---------- world ---------- */
 idx(x,y,z){return -1},
 /* ---------- an endless world, kept in 16x16 columns of chunks like the original ---------- */
 get(x,y,z){x=Math.floor(x)+this._ox;y=Math.floor(y);z=Math.floor(z)+this._oz;if(y<0)return 13;if(y>=this.SH)return 0;const cx=x>>4,cz=z>>4;let c;
  if(cx===this._lcx&&cz===this._lcz)c=this._lc;else{c=this.cks.get(cx*65536+cz);this._lcx=cx;this._lcz=cz;this._lc=c}return c?c[(x&15)|((z&15)<<4)|(y<<8)]:0},
 set(x,y,z,v){x=Math.floor(x)+this._ox;y=Math.floor(y);z=Math.floor(z)+this._oz;if(y<0||y>=this.SH)return;const cx=x>>4,cz=z>>4,k=cx*65536+cz,c=this.cks.get(k);
  /* a tree or a building reaching into a chunk that has not grown yet keeps its blocks for it (it was cut off at the chunk's edge) */
  if(!c){if(this._gm&&!this.saved.has(k)){const P=this.pend||(this.pend=new Map());let a=P.get(k);if(!a)P.set(k,a=[]);a.push((x&15)|((z&15)<<4)|(y<<8),v)}return}
  if(this._gm){if(this._gf&&!this._gf(cx,cz))return}else this.cmod.add(k);
  const lx=x&15,lz=z&15;c[lx|(lz<<4)|(y<<8)]=v;this.dirty.add(cx+","+cz);if(lx===0)this.dirty.add((cx-1)+","+cz);if(lx===15)this.dirty.add((cx+1)+","+cz);if(lz===0)this.dirty.add(cx+","+(cz-1));if(lz===15)this.dirty.add(cx+","+(cz+1))},
 cl(v){return v},
 solid(t){return t!==0&&!(this.B[t]&&(this.B[t].cross||this.B[t].liquid))},
 solidAt(x,y,z){return this.solid(this.get(x,y,z))},
 opaque(t){const b=this.B[t];return t!==0&&b&&!b.cross&&!b.liquid&&!b.cut&&!b.fence&&!b.slab&&!b.stair&&!b.lantern},
 top(x,z){for(let y=this.SH-1;y>=0;y--)if(this.solidAt(x,y,z))return y;return 0},
 gen(){this.furn=[];this.dungeons=[];this.village=null;this.villages=[];this.arenas=[];this.seedInit();this.pumpSync(0,32,32)},
 rng(s){s=s|0;return()=>{s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}},
 mkNoise(seed){const r=this.rng(seed),p=new Array(512);for(let i=0;i<256;i++)p[i]=i;for(let i=255;i>0;i--){const j=Math.floor(r()*(i+1)),t=p[i];p[i]=p[j];p[j]=t}for(let i=0;i<256;i++)p[256+i]=p[i];const o=Object.create(PerlinNoise);o.p=p;return(a,b)=>o.noise2D(a,b)},
 worlds(){let W=[];try{W=JSON.parse(localStorage.getItem("vxWorlds")||"[]")}catch(e){}if(!W.some(w=>w.id===0)&&!localStorage.getItem("vxW0gone"))W.unshift({id:0,name:"World 1",seed:null,t:Date.now()});return W},
 seedInit(){if(this.seed==null){const w=this.worlds().find(q=>q.id===this.wid);this.seed=w&&w.seed!=null?w.seed:(Math.random()*2147483647|0);
   const W=this.worlds();const me=W.find(q=>q.id===this.wid);if(me&&me.seed==null){me.seed=this.seed;me.gv=4;try{localStorage.setItem("vxWorlds",JSON.stringify(W))}catch(e){}}}
  if(!this.N||this._nseed!==this.seed){this.N=this.mkNoise(this.seed);this._nseed=this.seed}
  // worlds made from version 2 on stand 12 blocks higher: deeper stone and deeper caves under them (older worlds keep their ground, their saved chunks meet it)
  {const w=this.worlds().find(q=>q.id===this.wid);this.GD=w&&w.gv>=2?12:0;this.TV=!!(w&&w.gv>=3);this.B4=!!(w&&w.gv>=4);this.SEA=14+this.GD}},
 /* one column: its height and its biome (0 plains, 1 desert, 2 snowy tundra, 3 oak forest, 4 birch forest, 5 taiga, 6 badlands, 7 flowering azalea meadow) */
 colH(x,z){const N=this.N,GD=this.GD||0;let h;
  if(this.TV){/* worlds from version 3: wide flat plains and rolling hills side by side, a slow noise choosing which (no little bumps and dips everywhere) */
   const F=N(x*.0042+700,z*.0042-300),k0=Math.max(0,Math.min(1,(F+.05)*2.4)),k=k0*k0*(3-2*k0);
   h=15+GD+N(x*.02,z*.02)*(1.5+11*k)+N(x*.08+40,z*.08)*(.4+1.4*k);const m=N(x*.016+90,z*.016-30);if(m>.18)h+=(m-.18)*46*k}
  else{h=15+GD+N(x*.035,z*.035)*7+N(x*.11+40,z*.11)*2.5;const m=N(x*.018+90,z*.018-30);if(m>.15)h+=(m-.15)*46}h=Math.max(4,Math.min(this.SH-8,Math.round(h)));
  // the biomes are wide (a forest goes on for hundreds of blocks); 8 cherry grove, 9 old pine forest, 10 dark forest
  // worlds from version 4: every biome is about twice as wide (each covers well over 50 chunks), and a hot biome's peaks stay sand or badlands (no snow beside a desert)
  const B4=this.B4,ts=B4?.0032:.0065,ws=B4?.0038:.008,temp=N(x*ts+200,z*ts+200),wet=N(x*ws-300,z*ws+150);
  /* deserts are rarer: only the hottest and driest land (they came up far too often), badlands rarer still */
  /* a high peak turns snowy only where the climate is cool; in warm land it keeps the biome round it (a snowy peak with spruces beside a desert was wrong) */
  if(h>Math.min(27+GD,this.SH-10)&&temp<=.1)return[h,2];
  return[h,temp<-.22?2:temp<-.1?(wet>.08?9:5):temp>.5?6:temp>.37&&wet<.12?1:(temp>.04&&wet>-.05&&N(x*(B4?.0045:.009)+500,z*(B4?.0045:.009)-800)>.32)?8:wet>.36?10:wet>.24?3:wet<-.3?4:wet>.16&&temp>.1?7:0]},
 /* the ground of one chunk from the world's noise alone, so two chunks always meet: stone, the biome's top, water up to the sea, and the caves */
 terrain(cx,cz){const K=cx*65536+cz;if(this.cks.has(K))return;
  if(this.saved.has(K)){const c=this.ckLoad(K);if(c){this.cks.set(K,c);this.cs.set(K,2);this.loadedK.add(K);this._lcx=NaN;return}}
  const SH=this.SH,SEA=this.SEA,N=this.N,c=new Uint16Array(256*SH);this.cks.set(K,c);this.cs.set(K,1);this._lcx=NaN;
  for(let lz=0;lz<16;lz++)for(let lx=0;lx<16;lx++){const x=cx*16+lx,z=cz*16+lz,H=this.colH(x,z),h=H[0],b=H[1],beach=h<=SEA+1,o=lx|(lz<<4);
   for(let y=0;y<=h;y++){let t=3;if(y===0)t=13;else if(y===h)t=beach?(h<SEA-2?14:9):b===1?9:b===2?8:b===6?83:(b===5||b===9)&&N(x*.2,z*.2)>(b===9?-.35:0)?172:1;else if(y>h-4)t=b===6?(y>h-3?83:88+((y+x)&1)):(beach||b===1)?9:2;c[o|(y<<8)]=t}
   for(let y=h+1;y<=SEA;y++)c[o|(y<<8)]=(y===SEA&&b===2)?27:10;
   const ct=N(x*.02+1300,z*.02-900)>.62?h-1:h-6;for(let y=1;y<ct;y++){const a=N(x*.07+y*.05,z*.07-y*.03),bb=N(z*.07+33+y*.04,x*.07-y*.05);
    if(((Math.abs(a)<(y<h-14?.095:.075)&&Math.abs(bb)<.11)||(y<11+(this.GD||0)*1.3&&N(x*.05+y*.12,z*.05+500)>.42))&&!(beach&&y>h-4))c[o|(y<<8)]=y<4?37:0}}},
 /* then what grows on it, from the chunk's own seed: ores, trees (which may lean into the next chunk), flowers, the cave biomes */
 decorate(cx,cz){const K=cx*65536+cz;if(this.cs.get(K)!==1)return;this.cs.set(K,2);
  const x0=cx*16,z0=cz*16,N=this.N,R0=Math.random;Math.random=this.rng(this.seed^Math.imul(cx,73856093)^Math.imul(cz,19349663));this._gm=true;this._gf=(X,Z)=>!this.loadedK.has(X*65536+Z);
  try{
  const ore=(t,n,maxY,size)=>{for(let i=0;i<n;i++){if(n-i<1&&Math.random()>n-i)break;let x=x0+randi(0,15),y=randi(1,maxY),z=z0+randi(0,15);for(let k=0;k<size;k++){if(this.get(x,y,z)===3)this.set(x,y,z,t);x+=randi(-1,1);y+=randi(-1,1);z+=randi(-1,1)}}};
  ore(26,2.5,40,6);ore(81,1.25,30,10);ore(98,.9,12,10);ore(15,5.6,40,7);ore(16,3.75,30,5);ore(17,1.1,16,4);ore(18,.75,11,3);ore(176,.7,24,5);ore(175,.45,16,4);ore(174,.4,12,4);ore(179,.35,14,3);ore(177,.3,10,3);ore(178,.2,7,3);ore(180,.2,6,3);ore(188,.7,30,4);ore(189,.9,8,14);ore(14,1.9,30,8);ore(28,.6,14,6);ore(25,.25,5,3);
  // cave biomes: dripstone caves, crystal caves and the deep dark, each over its own stretch of the map
  for(let lx=0;lx<16;lx++)for(let lz=0;lz<16;lz++){const x=x0+lx,z=z0+lz,h=this.colH(x,z)[0],dr=N(x*.03+2100,z*.03-700),cr=N(x*.035-900,z*.035+400),dk=N(x*.04+3300,z*.04+1200);
   if(dr<.3&&cr<.38&&dk<.36)continue;
   for(let y=2;y<h-5;y++){const b=this.get(x,y,z);if(b!==3&&b!==2)continue;const up=this.get(x,y+1,z),dn=this.get(x,y-1,z);if(up&&dn)continue;
    if(dr>=.3){this.set(x,y,z,Math.random()<.6?95:98);if(!dn&&Math.random()<.22){const L=randi(1,3);for(let k=1;k<=L&&!this.get(x,y-k,z);k++)this.set(x,y-k,z,95)}else if(!up&&Math.random()<.14){const L=randi(1,2);for(let k=1;k<=L&&!this.get(x,y+k,z);k++)this.set(x,y+k,z,95)}}
    else if(cr>=.38){this.set(x,y,z,Math.random()<.7?97:96);if(!up&&Math.random()<.08)this.set(x,y+1,z,151)}
    else if(y<12){this.set(x,y,z,Math.random()<.55?94:98);if(!up&&Math.random()<.03)this.set(x,y+1,z,161)}}}
  // surface: trees of several kinds in every biome, bushes, fallen logs, huge mushrooms, then cactus, flowers, grass, pumpkins and wild crops
  const blob=(cx,cy,cz,rx,ry,rz,L)=>{for(let a=-rx;a<=rx;a++)for(let b=-ry;b<=ry;b++)for(let c=-rz;c<=rz;c++){const d=a*a/(rx*rx+.01)+b*b/(ry*ry+.01)+c*c/(rz*rz+.01);if(d>1||(d>.72&&Math.random()<.35))continue;if(!this.get(cx+a,cy+b,cz+c))this.set(cx+a,cy+b,cz+c,L)}};
  const trunk=(x,y,z,n,L)=>{for(let j=0;j<n;j++)this.set(x,y+j,z,L)};
  // like the original oak: two 5x5 layers round the top of the trunk (corners left out at random), a 3x3 layer, and a plus on the top
  const oak=(x,y,z,LOG,LEAF,th)=>{trunk(x,y,z,th,LOG);for(let ly=th-3;ly<=th;ly++){const R=ly<=th-2?2:1;for(let a=-R;a<=R;a++)for(let b=-R;b<=R;b++){const ax=Math.abs(a),az=Math.abs(b);
   if(ax===R&&az===R&&(ly===th||Math.random()<.5))continue;if(!this.get(x+a,y+ly,z+b))this.set(x+a,y+ly,z+b,LEAF)}}};
  // a big oak: a tall trunk, branches out to the sides with their own leaf clumps, and a round crown
  const bigOak=(x,y,z,LOG,LEAF)=>{const th=randi(7,10);trunk(x,y,z,th,LOG);const nb=randi(2,4);for(let k=0;k<nb;k++){const an=Math.random()*6.283,len=randi(2,4),by=randi(th-5,th-2),dx=Math.cos(an),dz=Math.sin(an);let ex=x,ey=y+by,ez=z;
    for(let q=1;q<=len;q++){ex=Math.round(x+dx*q);ez=Math.round(z+dz*q);ey=y+by+(q>>1);this.set(ex,ey,ez,LOG)}blob(ex,ey+1,ez,2,1,2,LEAF)}blob(x,y+th,z,3,2,3,LEAF)};
  const bush=(x,y,z,LOG,LEAF)=>{this.set(x,y,z,LOG);blob(x,y+1,z,randi(1,2),1,randi(1,2),LEAF)};
  // a spruce: square rings with cut corners that grow downwards in steps, a plus on the top and a single block above it
  const spruce=(x,y,z,LOG,LEAF,th)=>{trunk(x,y,z,th,LOG);for(let ly=2;ly<=th;ly++){const d=th-ly,rad=d===0?1:d%2===1?1:Math.min(3,1+(d>>1)),plus=d===0||rad===1&&d%4===1;
    for(let a=-rad;a<=rad;a++)for(let b=-rad;b<=rad;b++){const ax=Math.abs(a),az=Math.abs(b);if(plus&&ax+az>1)continue;if(rad>1&&ax===rad&&az===rad)continue;if(!this.get(x+a,y+ly,z+b))this.set(x+a,y+ly,z+b,LEAF)}}this.set(x,y+th,z,LEAF);this.set(x,y+th+1,z,LEAF)};
  // a pine: a tall bare trunk with a narrow cone of needles at the top; the old ones stand on four logs and go far higher
  const pine=(x,y,z,LOG,LEAF,mega)=>{const th=mega?randi(16,23):randi(10,15),w=mega?2:1;for(let a=0;a<w;a++)for(let b=0;b<w;b++)trunk(x+a,y,z+b,th,LOG);
   const c0=Math.floor(th*(mega?.5:.42)),mid=(w-1)/2;for(let ly=c0;ly<=th;ly++){const d=th-ly,rad=Math.max(0,Math.min(mega?4:2,1+Math.floor(d/3))-((ly&1)&&d>2?1:0));
    for(let a=-rad-1;a<=rad+w;a++)for(let b=-rad-1;b<=rad+w;b++){const ca=a-mid,cb=b-mid;if(ca*ca+cb*cb>rad*rad+.6)continue;if(!this.get(x+a,y+ly,z+b))this.set(x+a,y+ly,z+b,LEAF)}}
   for(let a=0;a<w;a++)for(let b=0;b<w;b++){this.set(x+a,y+th+1,z+b,LEAF)}if(mega)for(let a=-2;a<=3;a++)for(let b=-2;b<=3;b++)if(Math.random()<.5&&this.get(x+a,y-1,z+b)===1)this.set(x+a,y-1,z+b,172)};
  // a cherry tree: a trunk that bends to one side, a second branch the other way, and a wide pink crown with petals under it
  const cherry=(x,y,z)=>{const th=randi(4,6),dx=pick([-1,0,1]),dz=dx?0:pick([-1,1]);let cx=x,cz=z,top=y;for(let j=0;j<th;j++){if(j>=th-2){cx+=dx;cz+=dz}this.set(cx,y+j,cz,220);top=y+j}
   if(Math.random()<.65){const ox=-dx||1,oz=-dz;for(let j=1;j<=2;j++)this.set(x+ox*j,y+2+j,z+oz*j,220);blob(x+ox*2,y+5,z+oz*2,2,1,2,221)}
   blob(cx,top+1,cz,randi(3,4),2,randi(3,4),221);
   for(let k=0;k<8;k++){const a=randi(-3,3),b=randi(-3,3);if(this.get(cx+a,top+1,cz+b)===221&&!this.get(cx+a,top,cz+b))this.set(cx+a,top,cz+b,221)}
   for(let k=0;k<12;k++){const a=randi(-4,4),b=randi(-4,4),X=x+a,Z=z+b,g=this.colH(X,Z)[0];if(this.get(X,g,Z)===1&&!this.get(X,g+1,Z))this.set(X,g+1,Z,223)}};
  // a dark oak: four logs and a wide flat crown
  const darkOak=(x,y,z)=>{const th=randi(6,8);for(let a=0;a<2;a++)for(let b=0;b<2;b++)trunk(x+a,y,z+b,th,224);if(Math.random()<.5)this.set(x-1,y+th-2,z,224);blob(x,y+th,z,4,2,4,225);blob(x+1,y+th+1,z+1,3,1,3,225)};
  const fallen=(x,y,z,LOG)=>{const ax=Math.random()<.5,len=randi(3,5);for(let k=0;k<len;k++){const X=x+(ax?k:0),Z=z+(ax?0:k);if(this.get(X,y,Z)||!this.get(X,y-1,Z))break;this.set(X,y,Z,LOG);if(Math.random()<.25&&!this.get(X,y+1,Z))this.set(X,y+1,Z,31)}};
  const hugeMush=(x,y,z)=>{const th=randi(4,6),cap=Math.random()<.5?91:90;trunk(x,y,z,th,92);const R=cap===90?3:2;for(let a=-R;a<=R;a++)for(let b=-R;b<=R;b++){if(Math.abs(a)===R&&Math.abs(b)===R)continue;this.set(x+a,y+th,z+b,cap);if(cap===91&&(Math.abs(a)===R||Math.abs(b)===R))for(let k=1;k<=2;k++)this.set(x+a,y+th-k,z+b,cap)}};
  for(let lx=0;lx<16;lx++)for(let lz=0;lz<16;lz++){const x=x0+lx,z=z0+lz,[h,B0]=this.colH(x,z),t=this.get(x,h,z),y=h+1;if(this.get(x,y,z)===10&&this.get(x,y+1,z)===10){this.seaDeco(x,y,z,B0);continue}if(this.get(x,y,z))continue;if(this._houseR&&this._houseR.some(R=>x>=R[0]&&x<=R[2]&&z>=R[1]&&z<=R[3]))continue;
   const r=Math.random(),g=t===1||t===8||t===172;
   if(g){let done=true;
    if(B0===8){if(r<.028)cherry(x,y,z);else if(r<.04)bush(x,y,z,220,221);else if(r<.2&&t===1)this.set(x,y,z,223);else done=false}
    else if(B0===10){if(r<.07)darkOak(x,y,z);else if(r<.085)bigOak(x,y,z,4,5);else if(r<.091)hugeMush(x,y,z);else if(r<.096)fallen(x,y,z,224);else if(r<.12)this.set(x,y,z,r<.104?28:31);else done=false}
    else if(B0===9){if(r<.05)pine(x,y,z,51,171,Math.random()<.4);else if(r<.065)spruce(x,y,z,51,171,randi(6,9));else if(r<.07)fallen(x,y,z,51);else if(r<.075)bush(x,y,z,51,171);else done=false}
    else if(B0===5){if(r<.045)spruce(x,y,z,51,171,randi(6,9));else if(r<.065)pine(x,y,z,51,171,false);else if(r<.069)fallen(x,y,z,51);else done=false}
    else if(B0===2){if(r<.005)spruce(x,y,z,51,171,randi(5,8));else if(r<.007)pine(x,y,z,51,171,false);else done=false}
    else if(B0===3){if(r<.04)oak(x,y,z,4,5,randi(4,6));else if(r<.058)bigOak(x,y,z,4,5);else if(r<.066)oak(x,y,z,78,79,randi(5,7));else if(r<.074)bush(x,y,z,4,5);else if(r<.077)fallen(x,y,z,4);else done=false}
    else if(B0===4){if(r<.05)oak(x,y,z,78,79,randi(5,7));else if(r<.064)oak(x,y,z,78,79,randi(8,10));else if(r<.069)bigOak(x,y,z,4,5);else if(r<.072)fallen(x,y,z,78);else done=false}
    else if(B0===7){if(r<.03)oak(x,y,z,Math.random()<.6?195:4,pick([154,150,196,206,207,208,209,210,211]),randi(4,6));else done=false}
    else if(B0===0){// plains: groves where the grove noise says, single trees and bushes elsewhere
     const fo=N(x*.02+700,z*.02+700)>.18,d=fo?.05:.005;
     if(r<d){const q=Math.random();if(q<.16)bigOak(x,y,z,4,5);else if(q<.32)oak(x,y,z,78,79,randi(5,7));else oak(x,y,z,4,5,randi(4,6))}else if(r<d+.006)bush(x,y,z,4,5);else done=false}
    else done=false;
    if(done)continue}
   if(t===83&&r<.006){const th=randi(1,2);for(let j=0;j<th;j++)this.set(x,y+j,z,11)}
   else if(B0===7&&t===1&&r<.08)this.set(x,y,z,r<.03?29:r<.05?30:150)
   else if((B0===5||B0===9)&&r<.12)this.set(x,y,z,r<.1?31:r<.11?28:29)
   else if(t===9&&B0===1&&r<.012){const th=randi(1,3);for(let j=0;j<th;j++)this.set(x,y+j,z,11)}
   else if(t===1&&r<.09)this.set(x,y,z,31);else if(t===1&&r<.105)this.set(x,y,z,r<.0975?29:30);else if(t===1&&r<.107)this.set(x,y,z,r<.106?39:40)}
  for(let lx=0;lx<16;lx++)for(let lz=0;lz<16;lz++){const x=x0+lx,z=z0+lz,[hh,B0]=this.colH(x,z);if(B0!==7&&B0!==3)continue;if(N(x*.05+1700,z*.05)<.05)continue;
   for(let y=3;y<hh-3;y++){const t=this.get(x,y,z);if(t!==3&&t!==2)continue;
    if(!this.get(x,y+1,z)){this.set(x,y,z,99);const r=Math.random();if(r<.06)this.set(x,y+1,z,150);else if(r<.16)this.set(x,y+1,z,31)}
    else if(!this.get(x,y-1,z)){if(Math.random()<.5)this.set(x,y,z,99);if(Math.random()<.18){const L=randi(1,4);for(let k=1;k<=L&&!this.get(x,y-k,z);k++)this.set(x,y-k,z,152)}}}}
  for(let lx=0;lx<16;lx++)for(let lz=0;lz<16;lz++){const x=x0+lx,z=z0+lz;if(this.colH(x,z)[1]!==2)continue;const y=this.top(x,z),b=this.get(x,y,z);if(b===5||b===171||b===79)this.set(x,y,z,173)}
  this.modDeco&&this.modDeco(x0,z0);
  }finally{Math.random=R0;this._gm=false;this._gf=null}
  {const a=this.pend&&this.pend.get(K);if(a){this.pend.delete(K);const c=this.cks.get(K);for(let i=0;i<a.length;i+=2)c[a[i]]=a[i+1];this.dirty.add(cx+","+cz)}}},
 /* the buildings of a 64x64 region, once all its chunks have grown: few to a region and far apart, some regions only wild land */
 structRegion(rx,rz){const rk=rx+","+rz;if(this.rdone.has(rk))return;this.rdone.add(rk);const RS=this.RS,ox=rx*RS,oz=rz*RS,hm=new Int16Array(RS*RS),bio=new Int8Array(RS*RS);
  for(let x=0;x<RS;x++)for(let z=0;z<RS;z++){const c=this.colH(ox+x,oz+z);hm[x+z*RS]=c[0];bio[x+z*RS]=c[1]}
  const keep={village:this.village,dungeons:this.dungeons||[],lakes:this.lakes,mines:this.mines},R0=Math.random;Math.random=this.rng(this.seed^Math.imul(rx,92837111)^Math.imul(rz,689287499)^0x5bd1e995);
  this._ox=ox;this._oz=oz;this._gm=true;this._RS=RS;this._home=rx===0&&rz===0;this._arena=[];
  /* a building may reach over the region's edge into the next one (it was cut straight there); chunks the player changed and saved are left alone */const C4=RS/16;this._gf=(X,Z)=>!this.loadedK.has(X*65536+Z);
  this.village=null;this.dungeons=[];this.lakes=[];this.mines=[];
  try{this.genStructures(hm,bio)}catch(e){console.log("vx struct",e)}finally{Math.random=R0;this._ox=this._oz=0;this._gm=false;this._gf=null;this._RS=0;this._lcx=NaN}
  const own=f=>this.loadedK.has(Math.floor(f.x/16)*65536+Math.floor(f.z/16));
  this.furn=(this.furn||[]).filter(f=>f.rg!==rk||own(f));
  for(const f of this._nf||[]){f.x+=ox;f.z+=oz;f.rg=rk;if(!own(f)){this.furn.push(f);if(this.furnG){f.mesh=this.furnMesh(f);this.furnG.add(f.mesh)}}}this._nf=null;this.furnIdx();
  const nv=this.village;this.village=keep.village;if(nv){const v={x:nv.x+ox,y:nv.y,z:nv.z+oz};if(!this.villages.some(q=>q.x===v.x&&q.z===v.z)){this.villages.push(v);if(this.ready)this.spawnVillagersAt(v)}if(!this.village)this.village=v}
  this.dungeons=keep.dungeons.filter(d=>d.rg!==rk).concat(this.dungeons.map(d=>({x:d.x+ox,y:d.y,z:d.z+oz,spawned:false,rg:rk})));
  const _ad=new Set((this.arenas||[]).filter(d=>d.done).map(d=>d.x+","+d.z));this.arenas=(this.arenas||[]).filter(d=>d.rg!==rk).concat(this._arena.map(d=>({x:d.x+ox,y:d.y,z:d.z+oz,woke:false,done:_ad.has((d.x+ox)+","+(d.z+oz)),rg:rk})));
  this.lakes=keep.lakes;this.mines=keep.mines;
  if(this.ready&&this.dim==='o')this.spawnAnimals(randi(3,6),ox+RS/2,oz+RS/2,RS/2-4)},
 K(cx,cz){return cx*65536+cz},
 /* the Nether, the End, the Aether and the Twilight Forest go on without end: past the generated square the land repeats as its mirror image
    (so every edge meets seamlessly), without the portals and the dragon egg; far copies are let go again and grow back the same */
 mirrorChunk(cx,cz){const n=this.S>>4;if(cx>=0&&cz>=0&&cx<n&&cz<n)return false;const m=c=>{const r=((c%(2*n))+2*n)%(2*n);return r<n?[r,false]:[2*n-1-r,true]};
  const[sx,fx]=m(cx),[sz,fz]=m(cz),src=this.cks.get(sx*65536+sz);if(!src)return false;const out=new src.constructor(src.length),SH=this.SH,no=new Set([59,75,89,109,60,58]);
  for(let y=0;y<SH;y++)for(let z=0;z<16;z++)for(let x=0;x<16;x++){const v=src[(fx?15-x:x)|((fz?15-z:z)<<4)|(y<<8)];out[x|(z<<4)|(y<<8)]=no.has(v)?0:v}
  this.cks.set(cx*65536+cz,out);this.cs.set(cx*65536+cz,2);this._lcx=NaN;return true},
 /* one step towards a chunk that can be drawn: its region's buildings stand and it and its neighbours have grown; false while there is work left */
 prep(cx,cz){if(this.dim!=='o')return this.cks.has(cx*65536+cz)||this.mirrorChunk(cx,cz);
  const C4=this.RS/16,rx=Math.floor(cx/C4),rz=Math.floor(cz/C4);
  if(!this.rdone.has(rx+","+rz)){for(let a=0;a<C4;a++)for(let b=0;b<C4;b++){const X=rx*C4+a,Z=rz*C4+b;if(this.cs.get(X*65536+Z)!==2){this.prepDecor(X,Z);return false}}this.structRegion(rx,rz);return false}
  for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++){const X=cx+a,Z=cz+b;if(this.cs.get(X*65536+Z)!==2){this.prepDecor(X,Z);return false}}return true},
 prepDecor(X,Z){for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)if(!this.cks.has((X+a)*65536+Z+b)){this.terrain(X+a,Z+b);return}this.decorate(X,Z)},
 /* the chunks round the player, nearest first, inside a time budget; far ones are let go */
 pump(ms,px,pz){const t0=performance.now(),P=this.pl,pcx=Math.floor((px??P.x)/16),pcz=Math.floor((pz??P.z)/16),VR=this.VR;
  if(!this._ring){this._ring=[];for(let a=-VR;a<=VR;a++)for(let b=-VR;b<=VR;b++)this._ring.push([a,b,a*a+b*b]);this._ring.sort((p,q)=>p[2]-q[2])}
  for(const[a,b]of this._ring){const cx=pcx+a,cz=pcz+b,key=cx+","+cz;if(this.chunks[key])continue;
   while(!this.prep(cx,cz)){if(this.dim!=='o')break;if(performance.now()-t0>ms)return}
   if(this.dim!=='o'&&!this.cks.has(cx*65536+cz))continue;
   // one new mesh a frame at most: two in one frame was the stutter while walking into new land
   this.buildChunk(cx,cz);return}
  if((this._ul=(this._ul||0)+1)%30===0){for(const key in this.chunks){const[a,b]=key.split(",").map(Number);if(Math.max(Math.abs(a-pcx),Math.abs(b-pcz))>VR+2){for(const m of this.chunks[key]){this.world.remove(m);m.geometry.dispose()}delete this.chunks[key]}}
   // the ground far behind is let go too (it grows back the same from the seed); changed ground stays until it is saved
   if(this.dim==='o'&&this.cks.size>1400){const C4=this.RS/16,rg=new Map();
    // a whole region goes or none of it: dropping half of one made the near half build the region again, the next sweep dropped it again, and new land never finished loading
    for(const k of this.cks.keys()){const cx=Math.round(k/65536),cz=k-cx*65536,rk=Math.floor(cx/C4)+","+Math.floor(cz/C4);let r=rg.get(rk);if(!r)rg.set(rk,r={rx:Math.floor(cx/C4),rz:Math.floor(cz/C4),ks:[],keep:false});r.ks.push(k);if(this.cmod.has(k))r.keep=true}
    for(const[rk,r]of rg){if(r.keep)continue;const dx=Math.max(0,r.rx*C4-pcx,pcx-(r.rx*C4+C4-1)),dz=Math.max(0,r.rz*C4-pcz,pcz-(r.rz*C4+C4-1));if(Math.max(dx,dz)<VR+C4+4)continue;
     for(const k of r.ks){this.cks.delete(k);this.cs.delete(k);this.loadedK.delete(k)}this.rdone.delete(rk)}this._lcx=NaN}}
  // the far mirrored land of the other worlds is let go (untouched chunks only)
  if(this.dim!=='o'&&this._ul%30===0&&this.cks.size>900){const n=this.S>>4;for(const k of[...this.cks.keys()]){const cx=Math.round(k/65536),cz=k-cx*65536;if(cx>=0&&cz>=0&&cx<n&&cz<n)continue;
    if(this.cmod.has(k))continue;if(Math.max(Math.abs(cx-pcx),Math.abs(cz-pcz))>VR+4){this.cks.delete(k);this.cs.delete(k)}}this._lcx=NaN}
  // fallen out of the world (land not loaded in time): back on the ground above
  if(this.dim==='o'&&P&&P.y<-6){const y=this.top(Math.floor(P.x),Math.floor(P.z));P.y=Math.max(y,this.SEA)+2.7;P.vy=0}},
 pumpSync(r,px,pz){const P=this.pl,pcx=Math.floor((px??P.x)/16),pcz=Math.floor((pz??P.z)/16);
  for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){const cx=pcx+a,cz=pcz+b;let n=0;while(!this.prep(cx,cz)&&n++<4000){if(this.dim!=='o')break}if(this.pl&&this.cks.has(cx*65536+cz)&&!this.chunks[cx+","+cz])this.buildChunk(cx,cz)}},
 /* chunks kept between visits: run-length bytes, one key per chunk that the player changed */
 ckPack(c){const out=[];for(let i=0;i<c.length;){let j=i;while(j<c.length&&c[j]===c[i]&&j-i<255)j++;const v=c[i];if(v<255)out.push(j-i,v);else out.push(j-i,255,v>>8,v&255);i=j}let s="";const u=new Uint8Array(out);for(let i=0;i<u.length;i+=8192)s+=String.fromCharCode.apply(null,u.subarray(i,i+8192));return btoa(s)},
 ckLoad(K){try{const cx=Math.round(K/65536),cz=K-cx*65536,raw=localStorage.getItem(this.skey()+"|"+cx+","+cz);if(!raw)return null;const s=atob(raw),c=new Uint16Array(256*this.SH);let k=0;
  for(let i=0;i<s.length;i+=2){const n=s.charCodeAt(i);let v=s.charCodeAt(i+1);if(v===255){v=s.charCodeAt(i+2)*256+s.charCodeAt(i+3);i+=2}c.fill(v,k,k+n);k+=n}return k===c.length?c:null}catch(e){return null}},
 findSpawn(){const c=this.dim==='o'?32:this.S/2;for(let r=0;r<20;r++)for(let i=0;i<16;i++){const x=Math.floor(c+Math.cos(i)*r),z=Math.floor(c+Math.sin(i)*r),y=this.top(x,z);
   if(y>=this.SEA&&!this.B[this.get(x,y,z)].liquid)return{x:x+.5,y:y+1+1.62,z:z+.5}}return{x:c+.5,y:this.SH-2,z:c+.5}},
 /* ---------- meshing: faces only where a neighbour shows through, with corner shading ---------- */
 buildChunk(cx,cz){const key=cx+","+cz;const old=this.chunks[key];if(old){for(const m of old){this.world.remove(m);m.geometry.dispose()}}const CK=this.cks.get(cx*65536+cz);if(!CK){delete this.chunks[key];return}
  const C=this.CH,SH=this.SH,out={s:{p:[],n:[],u:[],c:[],i:[],b:[]},p:{p:[],n:[],u:[],c:[],i:[],b:[]},w:{p:[],n:[],u:[],c:[],i:[],b:[]},l:{p:[],n:[],u:[],c:[],i:[],b:[]}};
  // which ids hide what is behind them, as a table; a block inside this chunk is read straight from it (most of the meshing's time went to get())
  const OP=this._opq||(this._opq=(()=>{const a=new Uint8Array(2048);for(let i=1;i<2048;i++)a[i]=this.opaque(i)?1:0;return a})());
  const fast=!this._ox&&!this._oz,bx=cx*C,bz=cz*C;
  const gt=(x,y,z)=>{const lx=x-bx,lz=z-bz;return fast&&lx>=0&&lx<16&&lz>=0&&lz<16&&y>=0&&y<SH?CK[lx|(lz<<4)|(y<<8)]:this.get(x,y,z)};
  const occ=(x,y,z)=>OP[gt(x,y,z)];
  // a plant under or in water (water over it, or on two sides): the water around it does not draw its faces toward it, so no water cubes hang over seagrass
  const wet=(x,y,z)=>{if(this.B[gt(x,y+1,z)]?.liquid)return true;let n=0;for(const d of[[1,0],[-1,0],[0,1],[0,-1]])if(gt(x+d[0],y,z+d[1])===10)n++;return n>=2};
  let topY=0;for(let i=CK.length-1;i>=0;i--)if(CK[i]){topY=(i>>8)+1;break}
  const uvOf=(tile)=>{const u0=(tile%16)/16+.0005,v1=1-(tile>>4)/48-.0003,u1=u0+1/16-.001,v0=v1-1/48+.0004;return[u0,v0,u1,v1]};
  const quad=(o,vs,nrm,tile,shade,flipU)=>{const b=o.p.length/3;const [u0,v0,u1,v1]=uvOf(tile);
   const uv=flipU?[[u1,v0],[u0,v0],[u1,v1],[u0,v1]]:[[u0,v0],[u1,v0],[u0,v1],[u1,v1]];
   for(let k=0;k<4;k++){o.p.push(vs[k][0],vs[k][1],vs[k][2]);o.n.push(nrm[0],nrm[1],nrm[2]);o.u.push(uv[k][0],uv[k][1]);o.c.push(shade[k],shade[k],shade[k])}
   if(shade[0]+shade[3]<shade[1]+shade[2])o.i.push(b,b+1,b+3,b,b+3,b+2);else o.i.push(b,b+1,b+2,b+2,b+1,b+3)};
  const AO=[.42,.6,.8,1];
  const DIRS=[[0,1,0],[0,-1,0],[1,0,0],[-1,0,0],[0,0,1],[0,0,-1]];
  const FT=this._ftab||(this._ftab=DIRS.map(d=>{const ax=d[0]?0:d[1]?1:2,u=ax===0?2:0,v=ax===1?2:1,s=d[ax]>0?1:0,rh=ax===2?1:-1;
   // per corner: the vertex offset (0-2), the three neighbours whose blocks darken it (3-5, 6-8, 9,10,12) and whether it is a top corner (11)
   const c=[[0,0],[1,0],[0,1],[1,1]].map(([cu,cv])=>{const p=[0,0,0];p[ax]+=s;p[u]+=cu;p[v]+=cv;const q=[d[0],d[1],d[2]],q1=q.slice(),q2=q.slice(),q3=q.slice();q1[u]+=cu?1:-1;q2[v]+=cv?1:-1;q3[u]+=cu?1:-1;q3[v]+=cv?1:-1;
    return[p[0],p[1],p[2],q1[0],q1[1],q1[2],q2[0],q2[1],q2[2],q3[0],q3[1],cv,q3[2]]});
   return{ax,s,c,front:rh*(s?1:-1)>0,fl:ax!==1&&!s}}));
  /* ray tracing: from the air in front of each face, rays go up to the sky (straight and slanted); the share that gets out lights the face, so the inside of houses, overhangs and caves fall into shade */
  const SHD=!!this.optGet().shd,RT=SHD&&this.optGet().rt&&this.dim!=='n',OR=this._opr||(this._opr=(()=>{const a=new Uint8Array(2048);for(let i=1;i<2048;i++)a[i]=OP[i]||(this.B[i]&&(this.B[i].slab||this.B[i].stair))?1:0;return a})()),RD=[[0,1,0],[1,1,0],[-1,1,0],[0,1,1],[0,1,-1],[1,2,1],[-1,2,-1]],vc=new Map();
  const sky=(ax,ay,az)=>{const kk=(ax-bx+32)+(az-bz+32)*96+ay*9216;let v=vc.get(kk);if(v!==undefined)return v;let free=0;
   for(const r of RD){let px=ax,py=ay,pz=az,ok=1;for(let st=0;st<16;st++){px+=r[0];py+=r[1];pz+=r[2];if(py>=SH)break;if(OR[gt(px,py,pz)]){ok=0;break}}free+=ok}
   v=.3+.7*Math.pow(free/RD.length,.8);vc.set(kk,v);return v};
  /* block light: every block that gives light (torches, lamps, glowstone, lava...) lights the faces around it, out to 8 blocks, warm; it shines at night too (drawn as the faces' own glow) */
  const LS=[];if(SHD){const LB=this._lb||(this._lb=(()=>{const a=new Uint8Array(2048);for(let i=1;i<2048;i++){const b=this.B[i];a[i]=b&&b.light&&!b.portal?1:0}return a})());
   for(let y=0;y<Math.min(SH,topY+9);y++)for(let z=bz-8;z<bz+24;z++)for(let x=bx-8;x<bx+24;x++){const t=gt(x,y,z);if(t&&LB[t])LS.push(x+.5,y+.5,z+.5)}}
  const OG=this._og||(this._og=(()=>{const g=[];for(const k of [17,18,55,72,73,74,174,175,176,177,178,179,180])g[k]=.24;return g})()),blOf=(ax,ay,az)=>{let m=0;for(let i=0;i<LS.length;i+=3){const dx=LS[i]-ax-.5,dy=LS[i+1]-ay-.5,dz=LS[i+2]-az-.5,q=dx*dx+dy*dy+dz*dz;if(q<64){const v=1-Math.sqrt(q)/8;if(v>m)m=v}}return m*m};
  const FS=[1,.55,.8,.8,.68,.68],P0=[0,1,2,3],P1=[1,0,3,2],VB=this._vb||(this._vb=new Float64Array(12)),SB=this._sb||(this._sb=new Float64Array(4));
  for(let y=0;y<topY;y++)for(let lz=0;lz<C;lz++)for(let lx=0;lx<C;lx++){const x=cx*C+lx,z=cz*C+lz,ci=lx|(lz<<4)|(y<<8),t=CK[ci];if(!t)continue;const B=this.B[t];if(!B)continue;
   if(OP[t]&&lx>0&&lx<15&&lz>0&&lz<15&&y>0&&y<SH-1&&OP[CK[ci+1]]&&OP[CK[ci-1]]&&OP[CK[ci+16]]&&OP[CK[ci-16]]&&OP[CK[ci+256]]&&OP[CK[ci-256]])continue;
   if(B.portal){const tile=B.t[0],o=out.w,s=[1,1,1,1];quad(o,[[x,y,z+.5],[x+1,y,z+.5],[x,y+1,z+.5],[x+1,y+1,z+.5]],[0,0,1],tile,s);quad(o,[[x+1,y,z+.5],[x,y,z+.5],[x+1,y+1,z+.5],[x,y+1,z+.5]],[0,0,-1],tile,s);quad(o,[[x+.5,y,z+1],[x+.5,y,z],[x+.5,y+1,z+1],[x+.5,y+1,z]],[1,0,0],tile,s);quad(o,[[x+.5,y,z],[x+.5,y,z+1],[x+.5,y+1,z],[x+.5,y+1,z+1]],[-1,0,0],tile,s);continue}
   if(B.door){// a door is a thin panel, never the crossed planes of a plant: shut it stands in the middle of the wall, open it swings to the side; both halves read the same wall, so they always turn together
    const o=out.p,[U0,V0,U1,V1]=uvOf(B.t[0]),uw=U1-U0,vh=V1-V0,T=.1875,alongX=!!(OP[gt(x-1,y,z)]||OP[gt(x+1,y,z)])||!(OP[gt(x,y,z-1)]||OP[gt(x,y,z+1)])&&!!(OP[gt(x-1,y+(B.door==="lo"?1:-1),z)]||OP[gt(x+1,y+(B.door==="lo"?1:-1),z)]);
    let a0,a1,c0,c1;if(!B.open){if(alongX){a0=0;a1=1;c0=.5-T/2;c1=.5+T/2}else{a0=.5-T/2;a1=.5+T/2;c0=0;c1=1}}else{if(alongX){a0=0;a1=T;c0=0;c1=1}else{a0=0;a1=1;c0=0;c1=T}}
    const fc=(v,nr,f0,f1)=>{const b0=o.p.length/3,sh=nr[1]>0?1:nr[1]<0?.55:nr[0]?.8:.68;for(let k=0;k<4;k++){o.p.push(x+v[k][0],y+v[k][1],z+v[k][2]);o.n.push(nr[0],nr[1],nr[2]);o.c.push(sh,sh,sh)}
     o.u.push(U0+uw*f0,V0,U0+uw*f1,V0,U0+uw*f0,V1,U0+uw*f1,V1);o.i.push(b0,b0+1,b0+2,b0+2,b0+1,b0+3)};
    fc([[a0,0,c1],[a1,0,c1],[a0,1,c1],[a1,1,c1]],[0,0,1],a0,a1);fc([[a1,0,c0],[a0,0,c0],[a1,1,c0],[a0,1,c0]],[0,0,-1],1-a1,1-a0);
    fc([[a1,0,c1],[a1,0,c0],[a1,1,c1],[a1,1,c0]],[1,0,0],1-c1,1-c0);fc([[a0,0,c0],[a0,0,c1],[a0,1,c0],[a0,1,c1]],[-1,0,0],c0,c1);
    if(B.door==="hi")fc([[a0,1,c1],[a1,1,c1],[a0,1,c0],[a1,1,c0]],[0,1,0],a0,a1);else fc([[a0,0,c0],[a1,0,c0],[a0,0,c1],[a1,0,c1]],[0,-1,0],a0,a1);continue}
   if(B.rail){// a rail lies flat on the block under it; it runs along x when its neighbours are on the x sides
    const ax=(gt(x-1,y,z)===t||gt(x+1,y,z)===t||gt(x-1,y-1,z)===t||gt(x+1,y-1,z)===t||gt(x-1,y+1,z)===t||gt(x+1,y+1,z)===t)&&!(gt(x,y,z-1)===t||gt(x,y,z+1)===t),[U0,V0,U1,V1]=uvOf(B.t[0]),o=out.s,b0=o.p.length/3,h=y+.03,sh=RT?sky(x,y,z):1;
    o.p.push(x,h,z,x+1,h,z,x,h,z+1,x+1,h,z+1);o.n.push(0,1,0,0,1,0,0,1,0,0,1,0);if(ax)o.u.push(U0,V0,U0,V1,U1,V0,U1,V1);else o.u.push(U0,V1,U1,V1,U0,V0,U1,V0);for(let k=0;k<4;k++)o.c.push(sh,sh,sh);o.i.push(b0,b0+2,b0+1,b0+1,b0+2,b0+3);continue}
   if(B.cross&&t!==7&&wet(x,y,z)&&!this.B[gt(x,y+1,z)]?.liquid&&!OP[gt(x,y+1,z)]){// a plant standing in water at the surface: the water's top runs over it too (no hole in the sea)
    const [U0,V0,U1,V1]=uvOf(205),o=out.w,b0=o.p.length/3,h=y+.88;o.p.push(x,h,z,x,h,z+1,x+1,h,z,x+1,h,z+1);o.n.push(0,1,0,0,1,0,0,1,0,0,1,0);o.u.push(U0,V0,U0,V1,U1,V0,U1,V1);o.c.push(1,1,1,1,1,1,1,1,1,1,1,1);o.i.push(b0,b0+1,b0+2,b0+2,b0+1,b0+3)}
   if(B.cross){const tile=B.t[0],o=out.p,s=[1,1,1,1];
    if(t===7){// torch: a little 3D stick (2x10 pixels of its picture), standing on a block or leaning out from the wall it is fixed to
     const U=(tile%16)/16,V=1-(tile>>4)/48,pu=1/256,pv=1/768,u0=U+7*pu,u1=U+9*pu,vt=V-6*pv,vb=V-16*pv,vf=V-8*pv;
     let ox=0,oz=0;if(!OP[gt(x,y-1,z)])for(const d of[[1,0],[-1,0],[0,1],[0,-1]])if(OP[gt(x+d[0],y,z+d[1])]){ox=d[0];oz=d[1];break}
     const by=y+(ox||oz?.22:0),bx=x+.5+ox*.38,bz=z+.5+oz*.38,tx=bx-ox*.2,tz=bz-oz*.2,ty=by+.625,w=.0625;
     const P2=(cx0,cy,cz0,sx,sz)=>[cx0+sx*w,cy,cz0+sz*w];
     const qd=(vs,nr,uv)=>{const b0=o.p.length/3;for(let k=0;k<4;k++){o.p.push(vs[k][0],vs[k][1],vs[k][2]);o.n.push(nr[0],nr[1],nr[2]);o.u.push(uv[k][0],uv[k][1]);o.c.push(1,1,1)}o.i.push(b0,b0+1,b0+2,b0+2,b0+1,b0+3)};
     const side=[[u0,vb],[u1,vb],[u0,vt],[u1,vt]];
     for(const[sa,sb,nr]of[[[-1,-1],[1,-1],[0,0,-1]],[[1,1],[-1,1],[0,0,1]],[[1,-1],[1,1],[1,0,0]],[[-1,1],[-1,-1],[-1,0,0]]])
      qd([P2(bx,by,bz,sa[0],sa[1]),P2(bx,by,bz,sb[0],sb[1]),P2(tx,ty,tz,sa[0],sa[1]),P2(tx,ty,tz,sb[0],sb[1])],nr,side);
     qd([P2(tx,ty,tz,-1,1),P2(tx,ty,tz,1,1),P2(tx,ty,tz,-1,-1),P2(tx,ty,tz,1,-1)],[0,1,0],[[u0,vf],[u1,vf],[u0,vt],[u1,vt]]);continue}
    if(t>=1056&&t<=1063){/* coral and sea grass: a bush of planes turned a different way in every block, of different heights, a branch on top of the bigger corals */
     const hs=(Math.imul(x,73856093)^Math.imul(y,19349663)^Math.imul(z,83492791))>>>0,sg=t===1063,n=sg?2:3,ht=sg?.55+(hs>>>10)%5*.12:.75+(hs>>>13)%6*.1,R=sg?.42:.5,r0=(hs%628)/100,cx=x+.5+((hs>>>4)%7-3)*.035,cz=z+.5+((hs>>>7)%7-3)*.035;
     const pl=(px,pz,y0,h,rr,a)=>{const dx=Math.cos(a)*rr,dz=Math.sin(a)*rr;quad(o,[[px-dx,y0,pz-dz],[px+dx,y0,pz+dz],[px-dx,y0+h,pz-dz],[px+dx,y0+h,pz+dz]],[-Math.sin(a),0,Math.cos(a)],tile,s)};
     for(let k=0;k<n;k++)pl(cx,cz,y,ht,R,r0+k*Math.PI/n);
     if(!sg&&(hs>>>16)%3){const bx=cx+Math.cos(r0)*.18,bz=cz+Math.sin(r0)*.18;for(let k=0;k<2;k++)pl(bx,bz,y+ht*.55,ht*.7,R*.55,r0+.4+k*Math.PI/2)}continue}
    {const hs=(Math.imul(x,73856093)^Math.imul(y,19349663)^Math.imul(z,83492791))>>>0,pl=!B.grow&&!B.light&&!B.portal&&!B.rail,a=pl?(hs%628)/100:.785,hh=pl?.8+((hs>>>9)%5)*.07:.9,cx=x+.5+(pl?((hs>>>4)%7-3)*.04:0),cz=z+.5+(pl?((hs>>>7)%7-3)*.04:0),R=.5;for(let k=0;k<2;k++){const b=a+k*Math.PI/2,dx=Math.cos(b)*R,dz=Math.sin(b)*R;quad(o,[[cx-dx,y,cz-dz],[cx+dx,y,cz+dz],[cx-dx,y+hh,cz-dz],[cx+dx,y+hh,cz+dz]],[Math.sin(b),0,-Math.cos(b)],tile,s)}}continue}
   if(B.stair){const o=out.s,tl=B.t[0],[U0,V0,U1,V1]=uvOf(tl),uw=U1-U0,vh=V1-V0;
    // a stair: a bottom half block and a back half on top, the high side towards stair 1:+x 2:-x 3:+z 4:-z
    const bx2=(a0,a1,b0,b1,c0,c1)=>{const fs=[[[a0,b0,c1],[a1,b0,c1],[a0,b1,c1],[a1,b1,c1],[0,0,1],a0,a1,b0,b1],[[a1,b0,c0],[a0,b0,c0],[a1,b1,c0],[a0,b1,c0],[0,0,-1],a0,a1,b0,b1],[[a1,b0,c1],[a1,b0,c0],[a1,b1,c1],[a1,b1,c0],[1,0,0],c0,c1,b0,b1],[[a0,b0,c0],[a0,b0,c1],[a0,b1,c0],[a0,b1,c1],[-1,0,0],c0,c1,b0,b1],[[a0,b1,c1],[a1,b1,c1],[a0,b1,c0],[a1,b1,c0],[0,1,0],a0,a1,c0,c1],[[a0,b0,c0],[a1,b0,c0],[a0,b0,c1],[a1,b0,c1],[0,-1,0],a0,a1,c0,c1]];
     for(const f of fs){const nr=f[4];if(nr[1]<0&&OP[gt(x,y-1,z)])continue;const b0i=o.p.length/3,sh=(nr[1]>0?1:nr[1]<0?.55:nr[0]?.8:.68)*(RT?sky(x+nr[0],y+(nr[1]>0?1:0),z+nr[2]):1);
      for(let k=0;k<4;k++){o.p.push(x+f[k][0],y+f[k][1],z+f[k][2]);o.n.push(nr[0],nr[1],nr[2]);o.c.push(sh,sh,sh)}
      o.u.push(U0+uw*f[5],V0+vh*f[7],U0+uw*f[6],V0+vh*f[7],U0+uw*f[5],V0+vh*f[8],U0+uw*f[6],V0+vh*f[8]);o.i.push(b0i,b0i+1,b0i+2,b0i+2,b0i+1,b0i+3)}};
    bx2(0,1,0,.5,0,1);const d2=B.stair;if(d2===1)bx2(.5,1,.5,1,0,1);else if(d2===2)bx2(0,.5,.5,1,0,1);else if(d2===3)bx2(0,1,.5,1,.5,1);else bx2(0,1,.5,1,0,.5);continue}
   if(B.slab){const o=out.s,y0=B.slab===2?.5:0,y1=B.path?.9375:y0+.5,tT=B.t[0],tS=B.t[1]??B.t[0],tB=B.t[2]??B.t[0];
    // a half block: bottom (slab 1) or top half (slab 2); a side face is left out where a whole block stands against it
    const fc=(vs,nr,tile,vA,vB,sh)=>{const[U0,V0,U1,V1]=uvOf(tile),h=V1-V0,b0i=o.p.length/3,va=V0+h*vA,vb=V0+h*vB;const rs=RT?sky(x+nr[0],y+(nr[1]>0?1:nr[1]<0?-1:0),z+nr[2]):1;
     for(let k=0;k<4;k++){o.p.push(x+vs[k][0],y+vs[k][1],z+vs[k][2]);o.n.push(nr[0],nr[1],nr[2]);o.c.push(sh*rs,sh*rs,sh*rs)}o.u.push(U0,va,U1,va,U0,vb,U1,vb);o.i.push(b0i,b0i+1,b0i+2,b0i+2,b0i+1,b0i+3)};
    if(!(B.slab===2&&OP[gt(x,y+1,z)]))fc([[0,y1,1],[1,y1,1],[0,y1,0],[1,y1,0]],[0,1,0],tT,0,1,1);
    if(!(B.slab===1&&OP[gt(x,y-1,z)]))fc([[0,y0,0],[1,y0,0],[0,y0,1],[1,y0,1]],[0,-1,0],tB,0,1,.55);
    if(!OP[gt(x,y,z+1)])fc([[0,y0,1],[1,y0,1],[0,y1,1],[1,y1,1]],[0,0,1],tS,y0,y1,.68);
    if(!OP[gt(x,y,z-1)])fc([[1,y0,0],[0,y0,0],[1,y1,0],[0,y1,0]],[0,0,-1],tS,y0,y1,.68);
    if(!OP[gt(x+1,y,z)])fc([[1,y0,1],[1,y0,0],[1,y1,1],[1,y1,0]],[1,0,0],tS,y0,y1,.8);
    if(!OP[gt(x-1,y,z)])fc([[0,y0,0],[0,y0,1],[0,y1,0],[0,y1,1]],[-1,0,0],tS,y0,y1,.8);
    continue}
   if(B.lantern){/* a real lantern shape: a small glass box with a dark cap, hanging from a chain when something is above it, standing otherwise */const o=out.s,[U0,V0,U1,V1]=uvOf(B.t[1]),uw=U1-U0,vh=V1-V0;
    const box=(a0,a1,b0,b1,c0,c1)=>{const fs=[[[a0,b0,c1],[a1,b0,c1],[a0,b1,c1],[a1,b1,c1],[0,0,1]],[[a1,b0,c0],[a0,b0,c0],[a1,b1,c0],[a0,b1,c0],[0,0,-1]],[[a1,b0,c1],[a1,b0,c0],[a1,b1,c1],[a1,b1,c0],[1,0,0]],[[a0,b0,c0],[a0,b0,c1],[a0,b1,c0],[a0,b1,c1],[-1,0,0]],[[a0,b1,c1],[a1,b1,c1],[a0,b1,c0],[a1,b1,c0],[0,1,0]],[[a0,b0,c0],[a1,b0,c0],[a0,b0,c1],[a1,b0,c1],[0,-1,0]]];
     for(const f of fs){const b0i=o.p.length/3,sh=f[4][1]>0?1:f[4][1]<0?.55:f[4][0]?.85:.7;for(let k=0;k<4;k++){o.p.push(x+f[k][0],y+f[k][1],z+f[k][2]);o.n.push(f[4][0],f[4][1],f[4][2]);o.c.push(sh,sh,sh)}o.u.push(U0,V0,U1,V0,U0,V1,U1,V1);o.i.push(b0i,b0i+1,b0i+2,b0i+2,b0i+1,b0i+3)}};
    const up=gt(x,y+1,z),hang=up&&(OP[up]||this.B[up]?.fence),b0=hang?.28:0;box(.3,.7,b0,b0+.48,.3,.7);box(.26,.74,b0+.48,b0+.56,.26,.74);box(.4,.6,b0+.56,b0+.62,.4,.6);if(hang)box(.47,.53,b0+.62,1,.47,.53);continue}
   if(B.fence){const o=out.s,tile=B.t[0],[U0,V0,U1,V1]=uvOf(tile),uw=U1-U0,vh=V1-V0;
    // a box from a to b with the matching part of the planks picture on each face
    const box=(a0,a1,b0,b1,c0,c1)=>{const fs=[[[a0,b0,c1],[a1,b0,c1],[a0,b1,c1],[a1,b1,c1],[0,0,1],a1-a0,b1-b0],[[a1,b0,c0],[a0,b0,c0],[a1,b1,c0],[a0,b1,c0],[0,0,-1],a1-a0,b1-b0],[[a1,b0,c1],[a1,b0,c0],[a1,b1,c1],[a1,b1,c0],[1,0,0],c1-c0,b1-b0],[[a0,b0,c0],[a0,b0,c1],[a0,b1,c0],[a0,b1,c1],[-1,0,0],c1-c0,b1-b0],[[a0,b1,c1],[a1,b1,c1],[a0,b1,c0],[a1,b1,c0],[0,1,0],a1-a0,c1-c0],[[a0,b0,c0],[a1,b0,c0],[a0,b0,c1],[a1,b0,c1],[0,-1,0],a1-a0,c1-c0]];
     for(const f of fs){const b0i=o.p.length/3,sh=f[4][1]>0?1:f[4][1]<0?.55:f[4][0]?.8:.68;for(let k=0;k<4;k++){o.p.push(x+f[k][0],y+f[k][1],z+f[k][2]);o.n.push(f[4][0],f[4][1],f[4][2]);o.c.push(sh,sh,sh)}
      o.u.push(U0,V0,U0+uw*f[5],V0,U0,V0+vh*f[6],U0+uw*f[5],V0+vh*f[6]);o.i.push(b0i,b0i+1,b0i+2,b0i+2,b0i+1,b0i+3)}};
    box(.375,.625,0,1,.375,.625);
    const joins=n2=>{const b2=this.B[n2];return n2&&b2&&(OP[n2]||b2.fence)};
    for(const[dx,dz]of[[1,0],[0,1],[-1,0],[0,-1]])if(joins(gt(x+dx,y,z+dz)))for(const ry of[.38,.75]){if(dx)box(dx>0?.625:0,dx>0?1:.375,ry,ry+.18,.44,.56);else box(.44,.56,ry,ry+.18,dz>0?.625:0,dz>0?1:.375)}
    continue}
   const o=B.liquid?(t===37?out.l:out.w):B.light?out.l:out.s;
   const aboveLiq=B.liquid?!!this.B[gt(x,y+1,z)]?.liquid:false;
   for(let f=0;f<6;f++){const d=DIRS[f],nt=gt(x+d[0],y+d[1],z+d[2]);
    if(OP[nt])continue;if(nt===t&&(B.liquid||t===19||t===27||t===5&&false))continue;if(B.liquid&&nt&&!this.B[nt].cross&&!this.B[nt].liquid)continue;if(B.liquid&&nt&&this.B[nt].cross&&nt!==7&&wet(x+d[0],y+d[1],z+d[2]))continue;
    let tile=f===0?B.t[0]:f===1?(B.t[2]!=null?B.t[2]:B.t[0]):(B.t[1]!=null?B.t[1]:B.t[0]);if(B.front&&f===4)tile=B.front;
    // the face's four corners and their corner shading, from tables made once (no arrays made per face: the meshing's time went to them)
    const F=FT[f],fs=FS[f]*(B.light?1.3:RT&&!B.liquid?sky(x+d[0],y+d[1],z+d[2]):1);
    for(let k=0;k<4;k++){const c=F.c[k];VB[k*3]=x+c[0];VB[k*3+1]=y+c[1];VB[k*3+2]=z+c[2];
     if(B.liquid&&((F.ax!==1&&c[11]===1&&!aboveLiq)||(F.ax===1&&F.s)))VB[k*3+1]-=.12;
     const s1=OP[gt(x+c[3],y+c[4],z+c[5])],s2=OP[gt(x+c[6],y+c[7],z+c[8])],c3=OP[gt(x+c[9],y+c[10],z+c[12])];
     SB[k]=AO[(s1&&s2)?0:3-(s1+s2+c3)]*fs}
    const pm=F.front?P0:P1,fl=F.front?F.fl:!F.fl,bq=o.p.length/3;const og=OG[t];if((LS.length||og)&&o===out.s){while(o.b.length<bq)o.b.push(0);const e=B.light?0:Math.max(og||0,LS.length?blOf(x+d[0],y+d[1],z+d[2]):0);o.b.push(e,e,e,e)}
    const u0=(tile%16)/16+.0005,v1=1-(tile>>4)/48-.0003,u1=u0+1/16-.001,v0=v1-1/48+.0004;
    for(let j=0;j<4;j++){const k=pm[j];o.p.push(VB[k*3],VB[k*3+1],VB[k*3+2]);o.n.push(d[0],d[1],d[2]);
     const uu=(j&1)?(fl?u0:u1):(fl?u1:u0),vv=j<2?v0:v1;o.u.push(uu,vv);const sv=SB[k];o.c.push(sv,sv,sv)}
    if(SB[pm[0]]+SB[pm[3]]<SB[pm[1]]+SB[pm[2]])o.i.push(bq,bq+1,bq+3,bq,bq+3,bq+2);else o.i.push(bq,bq+1,bq+2,bq+2,bq+1,bq+3)}}
  const meshes=[];
  for(const [k,mat] of [["s",this.matSolid],["p",this.matPlant],["w",this.matWater],["l",this.matLava]]){const o=out[k];if(!o.i.length)continue;
   const g=new THREE.BufferGeometry();g.setAttribute("position",new THREE.Float32BufferAttribute(o.p,3));g.setAttribute("normal",new THREE.Float32BufferAttribute(o.n,3));
   g.setAttribute("uv",new THREE.Float32BufferAttribute(o.u,2));g.setAttribute("color",new THREE.Float32BufferAttribute(o.c,3));if(k==="s"){const nv=o.p.length/3;while(o.b.length<nv)o.b.push(0);g.setAttribute("bl",new THREE.Float32BufferAttribute(o.b,1))}g.setIndex(o.i);g.computeBoundingSphere();
   const m=new THREE.Mesh(g,mat);if(k==="w")m.renderOrder=2;if(k==="s"){m.castShadow=true;m.receiveShadow=true}else if(k==="p")m.receiveShadow=true;this.world.add(m);meshes.push(m)}
  this.chunks[key]=meshes},
 /* ---------- inventory ---------- */
 TRN:{"666":"Hastane yatağı","667":"Serum askısı","668":"İlaç dolabı","669":"Tekerlekli sandalye","670":"Röntgen panosu","671":"Doktor masası","672":"Muayene masası","673":"Kalp monitörü","674":"İlk yardım çantası","675":"Paravan","676":"Sargı bezi","677":"Hap","678":"Şırınga","649":"Buğday tohumu","650":"Buğday","651":"Tahta çapa","652":"Demir çapa","653":"Saban","654":"Havuç","655":"Patates","656":"Fırında patates","657":"Tırpan","658":"Fındıkkıran asker","659":"Kar küresi","660":"Yılbaşı çelengi","661":"Yıldız lamba","662":"Noel Baba","663":"Yılbaşı mumu","664":"Yılbaşı süsü","665":"Büyük yılbaşı ağacı","1195":"Tarla toprağı","1196":"Buğday","1197":"Buğday","1198":"Buğday","1199":"Buğday","1200":"Havuç","1201":"Havuç","1202":"Havuç","1203":"Patates","1204":"Patates","1205":"Patates","1206":"Domates","1207":"Domates","1208":"Domates","1000":"Beyaz beton","1001":"Turuncu beton","1002":"Eflatun beton","1003":"Açık mavi beton","1004":"Sarı beton","1005":"Açık yeşil beton","1006":"Pembe beton","1007":"Gri beton","1008":"Açık gri beton","1009":"Camgöbeği beton","1010":"Mor beton","1011":"Mavi beton","1012":"Kahverengi beton","1013":"Yeşil beton","1014":"Kırmızı beton","1015":"Siyah beton","1016":"Beyaz sırlı pişmiş toprak","1017":"Turuncu sırlı pişmiş toprak","1018":"Eflatun sırlı pişmiş toprak","1019":"Açık mavi sırlı pişmiş toprak","1020":"Sarı sırlı pişmiş toprak","1021":"Açık yeşil sırlı pişmiş toprak","1022":"Pembe sırlı pişmiş toprak","1023":"Gri sırlı pişmiş toprak","1024":"Açık gri sırlı pişmiş toprak","1025":"Camgöbeği sırlı pişmiş toprak","1026":"Mor sırlı pişmiş toprak","1027":"Mavi sırlı pişmiş toprak","1028":"Kahverengi sırlı pişmiş toprak","1029":"Yeşil sırlı pişmiş toprak","1030":"Kırmızı sırlı pişmiş toprak","1031":"Siyah sırlı pişmiş toprak","1032":"Beyaz vitray","1033":"Turuncu vitray","1034":"Eflatun vitray","1035":"Açık mavi vitray","1036":"Sarı vitray","1037":"Açık yeşil vitray","1038":"Pembe vitray","1039":"Gri vitray","1040":"Açık gri vitray","1041":"Camgöbeği vitray","1042":"Mor vitray","1043":"Mavi vitray","1044":"Kahverengi vitray","1045":"Yeşil vitray","1046":"Kırmızı vitray","1047":"Siyah vitray","1048":"Kırmızı ışıktaşı","1049":"Turuncu ışıktaşı","1050":"Sarı ışıktaşı","1051":"Açık yeşil ışıktaşı","1052":"Camgöbeği ışıktaşı","1053":"Mavi ışıktaşı","1054":"Mor ışıktaşı","1055":"Pembe ışıktaşı","1056":"Mavi mercan","1057":"Camgöbeği mercan","1058":"Yeşil mercan","1059":"Pembe mercan","1060":"Mor mercan","1061":"Kırmızı mercan","1062":"Sarı mercan","1063":"Deniz çimi","1064":"Deniz feneri ampulü","1065":"Oyma obsidyen","1066":"Rünlü taş","1067":"Oyma rünlü taş","1068":"Rünlü sütun","1069":"Kule sandığı","1070":"Gümüş blok","1071":"Gümüş tuğla","1072":"Çelik tuğla","1073":"Lazurit","1074":"Lazurit tuğla","1075":"Oyma lazurit","1076":"Cilalı mermer","1077":"Oyma mermer","1078":"Peridot","1079":"Peridot tuğla","1080":"Kuvars tuğla","1081":"Kerpiç","1082":"Kemik blok","1083":"Balçık blok","1084":"Şeker blok","1085":"Deri blok","1086":"Saman çatı","1087":"Tatami","1088":"Kasa","1089":"Kırmızı kasa","1090":"Mavi kasa","1091":"Yeşil kasa","1092":"Sarı kasa","1093":"Akçaağaç kütüğü","1094":"Akçaağaç yaprakları","1095":"Jakaranda kütüğü","1096":"Jakaranda yaprakları","1097":"Yosunlu meşe yaprakları","1098":"Gümüş fener","1099":"Gümüş avize","1100":"Gümüş şamdan","1101":"Oyma kafatası","1102":"Süngertaşı","1103":"Demir kiriş","1104":"Kuvars cam","1105":"Obsidyen cam","1106":"Bal bloğu","1107":"Arı kovanı","1108":"Elmalı turta","1109":"Çikolatalı pasta","1110":"Pizza","1111":"Karpuz","1112":"Böğürtlen çalısı","1113":"Dolap","1114":"Beyaz kâğıt duvar","1115":"Kırmızı kâğıt duvar","1116":"Mavi kâğıt duvar","1117":"Yeşil kâğıt duvar","1118":"Beyaz kasa","1119":"Turuncu kasa","1120":"Eflatun kasa","1121":"Açık mavi kasa","1122":"Açık yeşil kasa","1123":"Pembe kasa","1124":"Gri kasa","1125":"Açık gri kasa","1126":"Camgöbeği kasa","1127":"Mor kasa","1128":"Kahverengi kasa","1129":"Siyah kasa","1130":"Kaba toprak","1131":"Kükürt taşı","1132":"Kavrulmuş taş","1133":"Ruh arduvazı","1134":"Nether taşı tuğla","1135":"Lazurit moloz","1136":"Peridot moloz","1137":"Cilalı lazurit","1138":"Cilalı peridot","1139":"Arduvaz sütun","1140":"Çakmaktaşı blok","1141":"Kükürt blok","1142":"Ham bakır blok","1143":"Ham demir blok","1144":"Ham altın blok","1145":"Gri mantar blok","1146":"Kumaş blok","1147":"Pişmiş kil","1148":"Kil tuğla","1149":"Bakır kafes","1150":"Bakır boru","1151":"Kutu","1152":"Yosun","1153":"Camgöbeği çiçek","1154":"Açık gri çiçek","1155":"Açık yeşil çiçek","1156":"Eflatun çiçek","1157":"Gri mantar","1158":"Akçaağaç fidanı","1159":"Jakaranda fidanı","1160":"Gümüş vazo","1161":"Gümüş rüzgâr çanı","1162":"Ruh mumu","1163":"Çelik kapı","1164":"Çelik kapı","1165":"Çelik kapı","1166":"Çelik kapı","286":"Toprak yol","291":"Lamba direği","287":"Meşe kapı","288":"Meşe kapı","289":"Meşe kapı","290":"Meşe kapı","1209":"Tahta kürek","1210":"Demir kürek","1167":"Bakır kapı","1168":"Bakır kapı","1169":"Bakır kapı","1170":"Bakır kapı","1171":"Mermer kapı","1172":"Mermer kapı","1173":"Mermer kapı","1174":"Mermer kapı","1175":"Granit kapı","1176":"Granit kapı","1177":"Granit kapı","1178":"Granit kapı","1179":"Arduvaz kapı","1180":"Arduvaz kapı","1181":"Arduvaz kapı","1182":"Arduvaz kapı","1183":"Obsidyen cam kapı","1184":"Obsidyen cam kapı","1185":"Obsidyen cam kapı","1186":"Obsidyen cam kapı","1187":"Bazalt kapı","1188":"Bazalt kapı","1189":"Bazalt kapı","1190":"Bazalt kapı","1191":"Gümüş kapı","1192":"Gümüş kapı","1193":"Gümüş kapı","1194":"Gümüş kapı","600":"Buzdolabı","601":"Fırın","602":"Mikrodalga","603":"Kanepe","604":"Koltuk","605":"Sehpa","606":"Televizyon","607":"Ayaklı lamba","608":"Masa lambası","609":"Gardırop","610":"Mutfak tezgâhı","611":"Lavabo","612":"Küvet","613":"Klozet","614":"Çamaşır makinesi","615":"Sarkaçlı saat","616":"Saksı çiçeği","617":"Çalışma masası","618":"Ofis sandalyesi","619":"Şömine","620":"Yılbaşı ağacı","621":"Kırmızı hediye","622":"Yeşil hediye","623":"Mavi hediye","624":"Kardan adam","625":"Baston şeker","626":"Zencefilli kurabiye ev","627":"Ren geyiği","628":"Yılbaşı ışıkları","629":"Kızak","630":"Bal kabağı feneri","631":"Mezar taşı","632":"Cadı kazanı","633":"Korkuluk","634":"İskelet","635":"Örümcek ağı","636":"Mumlar","637":"Tabut","638":"Kırmızı paskalya yumurtası","639":"Mavi paskalya yumurtası","640":"Altın paskalya yumurtası","641":"Yumurta sepeti","642":"Tavşan heykeli","643":"Çikolata tavşan","644":"Atlas","645":"Bal şişesi","646":"Tatlı meyveler","647":"Şeker","648":"Zencefilli kurabiye","220": "Kiraz kütüğü", "221": "Kiraz yaprakları", "222": "Kiraz tahtası", "223": "Pembe taç yaprakları", "224": "Koyu meşe kütüğü", "225": "Koyu meşe yaprakları", "226": "Koyu meşe tahtası", "227": "Alacakaranlık çimeni", "228": "Tencere", "229": "Ocak", "240": "Pirinç balyası", "241": "Zengin toprak", "242": "Kanopi kütüğü", "243": "Kanopi yaprakları", "244": "Labirent taşı", "245": "Labirent tuğlası", "246": "Kule ağacı", "247": "Ateşböceği", "248": "Parlak mantar", "249": "Alacakaranlık geçidi", "250": "Alacakaranlık geçidi çerçevesi", "500": "Lahana", "501": "Domates", "502": "Soğan", "503": "Pirinç", "504": "Lahana yaprağı", "505": "Domates sosu", "506": "Hamur", "507": "Çiğ makarna", "508": "Pilav", "509": "Kıyma", "510": "Köfte", "511": "Balık dilimi", "512": "Pişmiş balık", "513": "Hamburger", "514": "Sebze çorbası", "515": "Et yahnisi", "516": "Köfteli makarna", "517": "Kızarmış pilav", "518": "Mantarlı pilav", "519": "Balık yahnisi", "520": "Ratatuy", "521": "Balkabağı çorbası", "522": "Elmalı turta dilimi", "523": "Meyve salatası", "524": "Karışık salata", "525": "Balık rulo", "526": "Kavun suyu", "527": "Elma şırası", "528": "Erişte çorbası", "529": "Sebzeli erişte", "530": "Lahana sarması", "531": "Şiş", "532": "Soğan çorbası", "533": "Mantı", "534": "Patatesli biftek", "535": "Izgara somon", "536": "Ballı jambon", "537": "Çoban böreği", "538": "Dolma kabak", "539": "Sıcak kakao", "540": "Işıltılı muhallebi"},
 nameOf(id){const e=(this.B[id]&&this.B[id].n)||this.I[id]||"?";return typeof tr==="function"&&this.TRN[id]?tr(e,this.TRN[id]):e},
 has(id){return(this.inv[id]||0)>0},
 give(id,n){n=n||1;this.inv[id]=(this.inv[id]||0)+n;if(!this.hot.includes(id)){const e=this.hot.indexOf(0);if(e>=0)this.hot[e]=id}this.drawHud()},
 take(id,n){if(this.creative&&this.B[id])return true;n=n||1;if((this.inv[id]||0)<n)return false;this.inv[id]-=n;if(this.inv[id]<=0){delete this.inv[id];const h=this.hot.indexOf(id);if(h>=0)this.hot[h]=0}this.drawHud();return true},
 held(){return this.hot[this.sel]||0},
 pickTier(){const h=this.held();return h>=110&&h<=113?h-109:h>=420&&h<=426?[5,5,6,7,7,5,4][h-420]:0},
 /* a sword held while crouching guards: it is raised across the chest and takes most of a blow */
 blocking(){const h=this.held();return !!this._cr&&(h>=120&&h<=123||h>=430&&h<=437)},
 swordDmg(){const h=this.held();return h>=120&&h<=123?[3,4,6,8][h-120]:h>=430&&h<=437?[9,10,12,13,14,10,9,18][h-430]:1},
 /* ---------- icons (block faces from the atlas, items drawn) ---------- */
 icon(id){this._ic=this._ic||{};if(this._ic[id])return this._ic[id];const c=document.createElement("canvas");c.width=c.height=32;const x=c.getContext("2d");x.imageSmoothingEnabled=false;
  const B=this.B[id];
  if(B&&this.atlasCanvas){const t=B.cross?B.t[0]:B.t[1]!=null?B.t[1]:B.t[0],tp=B.t[0];
   /* a door is shown as a door (its top half over its bottom half, flat), as the item looks in the original; the cube made it look broken */
   if(B.door&&B.pair){const hi=this.B[B.pair[1]]?.t?.[0]??t,lo=this.B[B.pair[0]]?.t?.[0]??t;x.drawImage(this.atlasCanvas,hi%16*16,(hi>>4)*16,16,16,8,0,16,16);x.drawImage(this.atlasCanvas,lo%16*16,(lo>>4)*16,16,16,8,16,16,16)}
   else if(B.cross)x.drawImage(this.atlasCanvas,t%16*16,(t>>4)*16,16,16,0,0,32,32);
   else{// a little isometric cube
    x.save();x.setTransform(1,.5,-1,.5,16,0);x.drawImage(this.atlasCanvas,tp%16*16,(tp>>4)*16,16,16,0,0,16,16);x.restore();
    x.save();x.setTransform(1,.5,0,1,0,8);x.drawImage(this.atlasCanvas,t%16*16,(t>>4)*16,16,16,0,0,16,16);x.fillStyle="rgba(0,0,0,.25)";x.fillRect(0,0,16,16);x.restore();
    x.save();x.setTransform(1,-.5,0,1,16,16);x.drawImage(this.atlasCanvas,t%16*16,(t>>4)*16,16,16,0,0,16,16);x.fillStyle="rgba(0,0,0,.42)";x.fillRect(0,0,16,16);x.restore()}}
  else if(this.DECO[this.FURN[id]]){const bs=this.DECO[this.FURN[id]].b.slice().sort((a,b)=>b[5]-a[5]);let top=1;for(const b of bs)top=Math.max(top,b[4]+b[1]);const k=30/Math.max(1.1,top);
   for(const b of bs){const c=b[6]==="W"?"#a0784a":typeof b[6]==="number"?"#8a8a8a":b[6];x.fillStyle=c;x.fillRect(16+(b[3]-b[0]/2)*k,31-(b[4]+b[1])*k,Math.max(1,b[0]*k),Math.max(1,b[1]*k))}}
  else if(id===1214){const P=(c,r)=>{x.fillStyle=c;x.fillRect(r[0]*2,r[1]*2,r[2]*2,r[3]*2)};P("#7a4a26",[3,4,10,10]);P("#9a6234",[4,5,8,4]);P("#5a3418",[3,9,10,1]);P("#5a3418",[6,2,4,3]);P("#d33",[6,10,2,3]);P("#ccc",[8,10,2,3])}
  else if(id===1210){const P=(c,r)=>{x.fillStyle=c;x.fillRect(r[0]*2,r[1]*2,r[2]*2,r[3]*2)};P("#5a5a5a",[2,5,12,7]);P("#8a8a8a",[3,6,10,5]);P("#3a3a3a",[3,6,10,1]);P("#222",[3,12,3,3]);P("#222",[10,12,3,3]);P("#bbb",[2,5,12,1])}
  else if(id>=676&&id<=678){const P=(c,r)=>{x.fillStyle=c;x.fillRect(r[0]*2,r[1]*2,r[2]*2,r[3]*2)};
   if(id===676){P("#f5f5f5",[3,5,10,6]);P("#e0e0e0",[3,7,10,1]);P("#e53935",[7,6,2,4])}
   else if(id===677){P("#fafafa",[5,2,6,3]);P("#43a047",[4,5,8,9]);P("#e53935",[4,9,8,1])}
   else{P("#b0bec5",[2,11,9,2]);P("#e3f2fd",[4,7,6,4]);P("#9e9e9e",[10,5,2,8]);P("#616161",[12,3,2,2]);P("#e53935",[5,8,3,2])}}
  else if(id===1209||id===1210){const P=(c,r)=>{x.fillStyle=c;x.fillRect(r[0]*2,r[1]*2,r[2]*2,r[3]*2)},c=id===1209?"#a0784a":"#d8d8d8",e=id===1209?"#7a5a34":"#9e9e9e";for(let i=0;i<8;i++)P("#6b4a24",[2+i,13-i,2,2]);P(c,[9,2,4,5]);P(c,[10,1,4,5]);P(e,[9,6,2,2]);P(e,[13,2,1,3])}
  else if(id>=649&&id<=657){const P=(c,r)=>{x.fillStyle=c;x.fillRect(r[0]*2,r[1]*2,r[2]*2,r[3]*2)},st=()=>{for(let i=0;i<10;i++)P("#6b4a24",[3+i,12-i,2,2])};
   if(id===649){for(const[a,b]of[[4,6],[8,4],[10,9],[6,10],[11,5],[5,12]])P("#7cb342",[a,b,2,2])}
   else if(id===650){P("#c9a23a",[7,6,2,9]);P("#e6c25a",[5,2,2,5]);P("#e6c25a",[9,2,2,5]);P("#d4ad42",[7,1,2,5]);P("#8d6e2a",[6,14,4,1])}
   else if(id===651||id===652){st();P(id===651?"#a0784a":"#d8d8d8",[9,2,5,2]);P(id===651?"#a0784a":"#d8d8d8",[12,4,2,1])}
   else if(id===653){P("#6b4a24",[1,3,9,2]);P("#6b4a24",[8,3,2,8]);P("#9e9e9e",[6,10,8,3]);P("#757575",[11,9,3,5])}
   else if(id===654){P("#ef6c00",[5,4,4,4]);P("#ef6c00",[7,8,3,3]);P("#ef6c00",[9,11,2,2]);P("#43a047",[3,1,3,4]);P("#66bb6a",[5,1,2,3])}
   else if(id===655||id===656){P(id===655?"#c8a165":"#a1662f",[4,5,9,7]);P(id===655?"#b08850":"#e0b060",[6,4,5,1]);P("#5d4037",[7,7,1,1]);P("#5d4037",[10,9,1,1])}
   else{st();P("#d8d8d8",[3,1,9,2]);P("#d8d8d8",[2,3,3,2]);P("#bdbdbd",[1,5,2,2])}}
  else if(id>=643&&id<=648){const P=(c,r)=>{x.fillStyle=c;x.fillRect(r[0]*2,r[1]*2,r[2]*2,r[3]*2)};
   if(id===643){P("#5d3a1a",[5,6,6,9]);P("#5d3a1a",[6,1,2,6]);P("#5d3a1a",[9,1,2,6]);P("#7b4a22",[6,8,4,4])}
   else if(id===644){P("#d7c49e",[2,3,12,10]);P("#4f8fd8",[3,4,4,4]);P("#5cae4a",[7,6,5,5]);P("#8a6a3a",[2,3,12,1])}
   else if(id===645){P("#cfe8ff",[5,2,6,3]);P("#f2a900",[4,5,8,9]);P("#ffd24d",[5,6,3,4])}
   else if(id===646){P("#2e7d32",[6,2,4,2]);P("#c62828",[3,5,4,4]);P("#d32f2f",[8,6,4,4]);P("#b71c1c",[5,9,4,4])}
   else if(id===647){P("#fafafa",[5,4,6,8]);P("#e53935",[5,5,6,2]);P("#e53935",[5,9,6,2]);P("#43a047",[3,7,2,2]);P("#43a047",[11,7,2,2])}
   else{P("#b5651d",[3,3,10,10]);P("#fafafa",[5,5,2,2]);P("#fafafa",[9,5,2,2]);P("#fafafa",[5,10,6,1])}}
  /* the classic textures: the mithril and nebular armour are drawn in the same old pixel style as iron and diamond (the item sheet's pictures were a modern purple) */
  else if(this.itemsImg&&this.ITEMT[id]!=null&&!(id>=450&&id<=457&&this.texMode()==="classic")){const k=this.ITEMT[id];x.drawImage(this.itemsImg,k%9*16,(k/9|0)*16,16,16,0,0,32,32)}
  else{const P=(col,pts)=>{x.fillStyle=col;for(const p of pts)x.fillRect(p[0]*2,p[1]*2,(p[2]||1)*2,(p[3]||1)*2)};
   const mat={0:"#a8824a",1:"#8f8f8f",2:"#e8e8e8",3:"#5fe8e0"};
   if(id===129){P("#8a6236",[[4,2,2,12],[4,8,9,2],[11,8,2,6],[4,2,8,2]]);P("#5c3f1f",[[4,10,9,1]])}
   else if(id===130){P("#9a6e3c",[[1,4,14,3]]);P("#6b4a24",[[2,7,2,7],[12,7,2,7],[1,7,14,1]])}
   else if(id>=110&&id<=113){const m=mat[id-110];for(let i=0;i<9;i++)P("#6b4a24",[[4+i,12-i]]);P(m,[[3,2,10,2],[2,3,2,2],[12,3,2,2],[1,5,2,2],[13,5,2,2]])}
   else if(id>=141&&id<=148||id>=450&&id<=457){const c=id>=454?["#c99cf5","#9a5fd6","#5e2f94"]:id>=450?["#cfe4f0","#8fb3c9","#56768a"]:id<145?["#d8d8d8","#a0a0a0","#6e6e6e"]:["#8ff5ec","#33c6be","#1d7d78"],k=(id-(id>=450?450:141))%4;
    if(k===0)P(c[0],[[3,3,10,2],[2,4,2,6],[12,4,2,6]]),P(c[1],[[4,5,8,1]]);
    else if(k===1)P(c[0],[[2,2,4,3],[10,2,4,3],[3,4,10,10]]),P(c[1],[[6,2,4,1],[7,6,2,6]]),P(c[2],[[3,13,10,1]]);
    else if(k===2)P(c[0],[[3,2,10,3],[3,5,4,9],[9,5,4,9]]),P(c[2],[[7,5,2,2]]);
    else P(c[0],[[2,8,4,5],[10,8,4,5],[1,12,5,2],[10,12,5,2]]),P(c[2],[[2,8,4,1],[10,8,4,1]])}
   else if(id>=120&&id<=123){const m=mat[id-120];for(let i=0;i<9;i++)P(m,[[5+i,10-i,2,2]]);P("#6b4a24",[[2,12,3,2],[3,13,2,2]]);P("#3b2a14",[[4,9,4,2],[6,11,2,1]])}
   else if(id===100){for(let i=0;i<10;i++)P("#7a5428",[[4+i,13-i]])}
   else if(id===101){P("#1d1d1d",[[4,5,8,7],[5,4,6,9]]);P("#444",[[6,6,2,2],[9,8,1,1]])}
   else if(id===102||id===103){const c=id===102?"#d8d8d8":"#f2cf38";P(c,[[3,7,10,5]]);P("rgba(255,255,255,.6)",[[4,8,8,1]]);P("rgba(0,0,0,.25)",[[3,11,10,1]])}
   else if(id===104){P("#5fe8e0",[[5,3,6,2],[3,5,10,3],[5,8,6,2],[7,10,2,2]]);P("#c8fffa",[[6,4,2,2]])}
   else if(id===105||id===106){P(id===105?"#e06a6a":"#a0582c",[[3,6,9,6],[4,5,7,8]]);P("#f3e9d9",[[11,8,3,2],[13,7,1,4]])}
   else if(id===107){P("#d22",[[4,5,8,8],[5,4,6,10]]);P("#5a3",[[8,2,2,3]])}
   else if(id===108){P("#3a8a2a",[[3,10,10,2]]);P("#e84a4a",[[4,5,8,5]]);P("#222",[[6,7,1,1],[9,7,1,1]])}}
  (this._icC=this._icC||{})[id]=c;return this._ic[id]=c.toDataURL()},
 /* the picture of an item in the inventory, hotbar and lists: furniture, figures and every item that is not a block are photographed from their 3D model at a corner angle on a see-through background (blocks keep their little cube); the flat picture stays for the hand and the dropped item */
 icon3(id){this._ic3=this._ic3||{};if(this._ic3[id])return this._ic3[id];const flat=this.icon(id);const Bk=this.B[id];if(Bk&&!this.FURN[id]&&(Bk.cross||Bk.door||!Bk.t||!this.atlas)||!window.THREE||!this.atlasCanvas)return flat;let src=null;try{src=this.icon3r(id)}catch(e){src=null}return this._ic3[id]=src||flat},
 icon3r(id){const S=96;if(!this._icR){const cv=document.createElement("canvas");cv.width=cv.height=S;const R=new THREE.WebGLRenderer({canvas:cv,alpha:true,antialias:true,preserveDrawingBuffer:true});R.setPixelRatio(1);R.setSize(S,S,false);R.setClearColor(0x000000,0);this._icR=R;
   const sc=this._icS=new THREE.Scene();sc.add(new THREE.AmbientLight(0xffffff,.62));const d=new THREE.DirectionalLight(0xffffff,.7);d.position.set(-3,6,-4);sc.add(d);const d2=new THREE.DirectionalLight(0xffffff,.25);d2.position.set(4,2,3);sc.add(d2);this._icCam=new THREE.OrthographicCamera(-1,1,1,-1,.01,100)}
  const R=this._icR,sc=this._icS,cam=this._icCam,ft=this.FURN[id];let o,dir;
  /* a block: a real cube of its own textures, top lit, the two sides in two shades (as the original's inventory shows them) */
  const Bc=!ft&&this.B[id];if(Bc&&Bc.t&&!Bc.cross){const t=Bc.t,fT=[t[1]??t[0],t[1]??t[0],t[0],t[2]??t[0],t[1]??t[0],t[1]??t[0]],sh=[.8,.8,1,.5,.62,.62],geo=new THREE.BoxGeometry(1,1,1),uv=geo.attributes.uv;
   for(let f=0;f<6;f++){const tt=fT[f],u0=(tt%16)/16,v1=1-(tt>>4)/48;for(let k=0;k<4;k++){const i=f*4+k;uv.setXY(i,u0+uv.getX(i)/16,v1-1/48+uv.getY(i)/48)}}
   const ms=sh.map(k=>new THREE.MeshBasicMaterial({map:this.atlas,color:new THREE.Color(k,k,k),alphaTest:.5,transparent:false}));o=new THREE.Group();o.add(new THREE.Mesh(geo,ms));dir=new THREE.Vector3(1,.82,1)}
  else if(ft){o=this.furnMesh({type:ft,x:-.5,y:0,z:-.5,r:0,col:"#c62828"});o.traverse(m=>{if(m.isMesh){m.castShadow=false;m.receiveShadow=false}});dir=new THREE.Vector3(-1,.82,-1.25)}
  else{const c=this._icC&&this._icC[id];if(!c)return null;const m=this.extrude(c,1);o=new THREE.Group();o.add(m);m.rotation.set(.12,-.55,0);dir=new THREE.Vector3(0,.12,1)}
  sc.add(o);o.updateMatrixWorld(true);const box=new THREE.Box3().setFromObject(o),ctr=box.getCenter(new THREE.Vector3());dir.normalize();
  cam.position.copy(ctr).addScaledVector(dir,20);cam.lookAt(ctr);cam.updateMatrixWorld(true);
  /* fit: the box's corners seen from the camera decide the frame, so tall and wide things both fill the square */
  const inv=cam.matrixWorldInverse,v=new THREE.Vector3();let mx=0;for(let i=0;i<8;i++){v.set(i&1?box.max.x:box.min.x,i&2?box.max.y:box.min.y,i&4?box.max.z:box.min.z).applyMatrix4(inv);mx=Math.max(mx,Math.abs(v.x),Math.abs(v.y))}mx=(mx||1)*1.06;
  cam.left=-mx;cam.right=mx;cam.top=mx;cam.bottom=-mx;cam.updateProjectionMatrix();R.render(sc,cam);const url=R.domElement.toDataURL();
  sc.remove(o);const keep=new Set(Object.values(this._dm||{}));o.traverse(m=>{if(m.geometry)m.geometry.dispose();if(m.material&&!keep.has(m.material))m.material.dispose()});return url},
 /* ---------- HUD ---------- */
 buildHud(){const h=document.createElement("div");h.id="vxHud";h.innerHTML=
  /* the pixel font of the game (Pixelify Sans, SIL Open Font License 1.1), as in the original's blocky letters; Turkish letters included */
  '<style>@font-face{font-family:VxPixel;src:url(data:font/woff2;base64,d09GMgABAAAAABTwABAAAAAAPmgAABSNAAEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAGoI0G5UgHIJMBmA/U1RBVC4AhAIRCAq+GLQDC4MuAAE2AiQDhlYEIAWERgeNMgwHG4k2VUaFjQMIWP63J4o6NSgNC/6/TuDGELEP7QkLLpkxRDEoqQlEOxklJoDJXbeihVbp3JyNojigCT0K/laa8fyvRO+bexZ/PSdXc13ao7/sHnj2CI19ksvD/689+33uDI8FQ3LRJGah4cmkiSUWieQN/2ZJPf37A27r39sGYiFGYWFgMrTBLMwo7MsI4yp+XFR4kf5le7dBNmL7I2YVVuGl7SX+3kNv387kAn5JiVuLt/z7FdzFtMvMT1KUiHUwPfD/8Afz3PcLB57xfOaTADHtm2hTyVLodA4XgJfpx5adlGHaWwABOnXHFhLn9ziAwtSYwI738ZjOqqS6vg67T2ZUxCm5KIUItP33/1uzsqn56Zfscu+yw1lw7NO5YxWh94zprqrkd/JT24MLyQAtADfNve6ZffcYHKBdAHanjiUJR6D2pDohNAnnT9jTTURMTnvg57U2c07ubz6SvHhrhSCeJ9aK2JCu+d1BOa0VQHcn/BUiENgAoiWCAGJAMmQgWQoQGxtSoQFp0YH06UM8fMiMGWRBCNlygJyIIRcukBsPyIs/FEQChYqCYsRDiZKhVOlQpmwoVy6UrwgqUQKVq4ZqNUDNWqA23ZCUFOozCE0xA5plDjTPPGiBRdASK6DV1kLrbYG22Qnttgfa5wA0YgRpzDjSJZeRrruOhAigAdAAYhgxZtwllyFQn7lwxOSpobHA3ra6thzYKECeRAKBQG5dX10O/5bpAO72ktEEagqxAF4aFOU+0ViYOJAcyK5zXZfCrBTUm7bCP9oYBij3gHIbKDeAchUoV+Zk1J0JLFiGFmqIkg0K+guC+D0PSF/n9wGkf9gPZiX+BOxeQRf52PK+pLe7MNTYWhi9x6J0gqKHBjwIQN/3fZwNiK7i2pcARM9StjPtxybF/NpBOlT6hx4vnUD/1frnbkv50DOB1KiVgMXSGpvr5Rvnp1HT5+hETo0GDfXo3wZjLYHq7BlvG3EqEL5vK4yYRe/slG5+JyqNqUEWAoWCwqimtUG5qlGFltqEEWV5QqDCBwvnGlMVyFFICHmwfrKJQZ1OZSOIeAgiS5xavCMwKYEcdCaYzoFGDWCl81dSMhEG+alPpGLic3R7mHaqegQLiAG+0AEDmCAH8sABNVAHHdAFIzAFC7AEGuzBCdzAC3whAIJBAuEQAbEscfcOybp0S/tyBxmQCblQBKVQBpVQB43QDt2fpBQTGA4MBHoDXYH2EBeaA4TZcQpatsBa2AWzoswvNKuvI7Cur0kUW1Cg/O5M0KDuRW5+QwipR6jl10JGEkgMWE7dGL10ght4LWbk0AOXkFlligDvXMSJAm4EY8UlkL8GvobXxx8lRRFjPG0Zl7g7CCgWkL7g7xm4gSyHgr0jI7LX4FzKHr4uDkShEir98z4YkSXhJsVkLxGWt29AbshicUQLvdiCXGOH8lpFemSgdrf2WeAInuJ8LyKj6xdyiRjtRnGJqXXK3hxf8InDiF/X/vt3vg6+cl6QqdwH8l8dGUEMSvSYsGCJZs+BDz8SEbKVaNKsRSupPv0GDJpuhkWWWWG1tTY5hmAOIUUMDIqUKKFo0EDi4iLp0UMxYUKFBQsslizJodHk2HNA8eCBxYcPeX78yJOQYIsQQU6mLDKyZWP8UMiUWFWx2hEjs01MC7qsVl2BlIgvmUTkJ1kcBy2wkKplqHOs0DlW68rWzqpsvY2YNs2qZrMtmI7phJM65fSMLARdWJKvPog8MYuCAigCm9jlgAAClGQt4hQi5RLAAlUgmdrKPgz9jpT3QAxaghaB1KuALMiCHMmVICq/UvkxdXSxeclY3vuuE1b680AyyTt2qYnWZ3knD58TETreYWFEGC1W6YujQ8SPtYygxOyBEAVwu4Ni7dqySjBZLsXdVpFTCmpAIMFVbUKAS1GySQjIQSC6rbJRJ1hdYW3AlXwEW2YNAgeS0zNciZCQz7V0RKVSHde3uI4p8x2s9CJmBIJroOQ0KwgE0gjhtzbCa65h7fxaAXt5KnnHDAyQHm0IOLG+f3zBzk8v5r0OdgIJ/0/1PxM4gdd+Pbng+wKguJjhC+AaIB7vCNAeCYvqoPHlQGvEwY2FtQhA6nKzQJwBjDKGCpMizV8+Fe+AgXgoKni8rXAybBIVFe0xq8mVT7Tx3T1IUiRL/62/TP8zj8dbyVvDWz85Ca5mBByYc7GjfyctHciC/cMnWP0v2sJ8Ajd7AyALAP///mX/+ffP2J/zf46Ab24AfH3twdID/Qe6gADQ05A5RkA0TRcAEE1BtAUASllImRiyyconr5CCInIKsJVQUkpdFRXl1FTSUE1VBW11tNTS0YCrnr5meprwdTDWxlArE+2M8HQy082ClJU+tAEC/YQGWRtiawp709mZZioHM4jN4WQWkdncLOBhEXcLeVnC13I+lvG2VLA1gqwWaJUoW4TbKNR6kTYLs0GETWJtl2i3JKn2SXdAmv1k5HIxj58VJNaKt1OMbeLskGwPhPlSAvgQEHeBXaDOf6B2DdQFyt4ACZFfcObROMSKxSV4VbFMCJxR7SijJToRXt9CoESQP8JvPYAV8L/KXI26HEI9BI+76GEBXq2Hk2606tIK6suUNc3H6t5tLjeHbHY5Pdtlk911DofzdKcPfX7o3WnOD6e7vu1DoWZ6hXuT3ut2ov8G8VjXH8L2kOa63ZfMzSVJar7aKps8YWnk+muusbJQx2TmQSn2o1gkkOvKk+HLCLko9cv/FKYtJ11LVcu+ltpwFBoGtbSiH5ObJLwC43wjShhlCWqMlNKsrXQYk7bFJEf2imqs3tHmWbCQ4lDJh640HxHUGE2DBBCDUDF1zbLjiSbo/snYlo2Pr6QsBM8ijGTX4r2QbARKp15K5Di412w8/4vvJYnnk+wCJKoXy/M1ElkRG+Pg/pTFMols6v2e4aUGMdnQJbvySu0S6lq+CcLxD9HwSCEkmcaqLLA9YHfcg7umlfkUxJZclUWcqOiWgrduAS2BxyUlC3HXiiQUhVAOjvHv0uoVP894UtMNBoFjzn2QKebqowbKL63Q2aGFaOG5N7aFxyXkZq8OKnHUnSrLMQ5dEuRSP4+zYSXr2N3Woyqt6DoRhVKmufsUapR9P/GaUq7CLD/LDWGTBTVz7pY/QoYSEuSbsu8MP3Ffe6VR207TSkLJJdZ4we5Yi+VZNqeum1z8whomjuION6/Z0KhtuRRZfDbvLub6xCJ+QrEf757lgqI1ahS2TU8zfgJwHvfrkR1w3vrSxgTiQyVjTHH0TPIFPWVLIVe0+OIXGrmihOnICJfxi3j7F3wE083e654o0nQSAdAiACVtKMMyuQmgG6AT484EWIZoGGQ8dMNAIjPCGEXdvMxRn8TyRWnOfpJTMrILBOLwzXLR9aUUhodu8H1tBQjE4X9N3FRL8OqZY3xM4O9gLMh45EaBRMukqs4B0ePaoUjhRVhptKiVvWmV5EBaGiX/IV0muNRdKaYNTiGXM02R4XuyBY7klOIypCQ3arF2s7hGAlC9OQBpQjDJClXUir61latNYwsu4f8e7rtwkGd3dw/4L/9iiBO3dHGuXjEuggO6xId/0YdNwWdwhEnbCwjdFFrV57rfFeLj0w279jmA5gZz8MVLCDscMAYIr4RlkpKiuKLFMlAxMhfMihqiYJ3wTqZRQeAGcZ+vWANp5Fmnb/JN8aGq0sCGsV5XJW/cBgy3Z8Xb5mwLhG5gW/PAE+uIckwORU61aYX7prCSFSA+VB4vi/McAnYjhHaeALwY7IpDKi6B50cNagCVbJpfQWkpNyalbrcT0g2vOLmUlQl3llQdceSkkplYTwLpFrsWNJaRQL5JLORWovj+Y52rZrXBNpSZsvfHRAmZXZIsp6thAUzsSo3HMNQ7lCMmEdRlrVLzcdYFpMvWCwA2+F9lqmrZPY/hhxjVJCfPp02Y8c6uO107WWQqFMmmHvuI3wRmbB6MKznlsB6K0BqCyIlSY4aqDkUsb+F20PC++14vf3jwovtBvzicHFW6Rnriwz/C7D+qxEi1OeugFEoTckXBYGLAro9ffohg0fRlj2zoicNmxFHadrnbmDmjFRKn+yIACg2GJswzeZKlViLXH0bG4wTF45IOEMm0TO+zJz3r85Bs4AWe8RL+g32ARdDg8elLOTc1l1t5NfPGXKFjZsP0LbGHk2eEGzPfrCrcv6urTtK37NzR2SWqLVPVULmlETE38y0wXOWryNgEL4eVU4fU2myPmiGHIdMh+6Ex023gdTCzmxWbrm2+32GZtufBpNCDfHs/U0hZb6pfJ7iyWZCnXWKkQTelKjdiNT3M3efiGzxZdkSTm5Y4zfoRfG1D01JaRCeKEvtEfc2tApETTaeKdhv1CoROQvqIaJewuIIGZpU3SxX2lbLni2FeVbSFfyiKtpW0E4RWH/Nkni0+RwCPSWLbyB899SvfWG2rR2KitSZCaKoAXFgVdKusTDjZOTCX4b4841sFblVwXsgXuhQstOZbA6uKbBkJTRVXEkt4Lkj/lGS/eK0Qiel2418nnS9KDbboLZGW6kgTFdCsM26/5PMndbe19tcgukKgrnGd9gBzL5iSe9msidcjME8Ac+J4RNjgsAS4OXuRe9504zltVCkaWO5KJnBA5ihnob2EngjDqMgpIDHIjLimmxgyC2LaVbNBwTuia0gAA9005oghBthK5I5yGHuZaH3N9QETipGXCOKmiYzmccs2JU0660W+EWSYeMT+WBG3scdtmovbIO7YjmRzzhjGVsG5OE72M+4aZHQ1usY9DUZPyU67ZgYoNGL0jAeQGGiPB1A8pJgxxBiiQs4EpknKvWjqyEv6VXSV6G0295xXuSPejRxzKZ5QTCUYYLaWADXxlLaMKZK0UciYdsFckHvZ4pHXYyXkjByPC05eEINUngvGc9ooFE88GyfvTaesZQKgG8IwyjtHcOgzQbzGLV6TQpLhCnrHG3tlLWtrLn+O6+5q9JNPNvZJXqVfekN1PejPgbEn2avncwRr12zRkhvc2Ktf0A+DyHCjRSwtUww6+hJ7wYFxzszqYuB5IrCz+NyN9TN/YJBxvlpsiG4Yueftz71mRuycBt3Uyr23H7g3qPaau4Ab4EF8XTHjOuM6iep1cz7hUusEEAxSWwWLEEAIIBikdhXQVTO29yq+t0fjXjnY6GcJas6DMUc9Pv1Jr9n2/f29X35892s3q8su75f+ut0JUILReWKKZNSq8RlnomAxqWHtxGks/GUVjbtnWqMh7KH1pBwTAgek4NN0VsqDS8C1nOxrAnUHYj4gWvJIXgqfB8GU38GF2Z35dq8M4hB6pJDx4fuTtemUnq9ZTMPsDymMrrUwVRGl5tS3dmrKxMN6SxF3XfXi96yRlKI/KCpPeCh6nhf50vfpcUwSlL9fgad5Or/p9DjV2OLPjRF7TGg22VivviDYjnlajHOkrcQaTM7JhfARuXB4635wKvW8fhY9eO1BMogD9dXNayAqXEEhTLzYf0C+cg24XqypKpQ9vYbd38SwpAD3PwwCAb49vvH6k5Lbh0WSLwDftKu2odvvVqw3+eCytpQX84EaAiDAXybryjul9Pfi80AvDvaDdFRuknCb9WIvwYWGpnGvu6VjTkNxbw1A771eekh+oVcV496QsOn3piTrZG9HH2sxuCwNb33kgzsv6aPBPRqQP7On7Pssb3aQW7xXQEHfTHMFx/aH+bXvS1lJLlapz/fcLevaP1Hn3c4AjPiCW0PIy8vzg2Z3O1wjrUmXm28b5B/AWmA0MAdoCKzmBLE2bB1rpeoRW15qh84QUEh2R+BDYhSmIYCKh0p97UypdGp9EGpcLeL6WUtge1NL8rCtlmJJWsvAVVzLZM5nCpsThXoEKACh96kS5ClSoFDtbI7pK9VwYW3Fb36OakUq1aohVKNIKaEK1QpYixAgVKQijfKUKpKvSYws5WrQouUpUKdUlmrx8lSrUaRCOR5bQjbwd3J411l4butPjatwEcL5c03iZcOGr/RVoTJxqhtayWPHxq+0xRMLlhfOR2h2r1ahWJ6ch4q3up55g0LXt3nn1QJFylPXySaUo0IZ6x3p+fKKjdI3OEV3WyDELx4y72Xn8/kQ6OxsEEgiBTOCAab+mESJMmAWLJSFl8yfLP7/Fdlg6XtKyEmZVaikShBqqfuZRpppoUObMLisQyfd9NL3iG0YxMswI3ZhnEl8M8OUY5hlngWnsPTEr6wSRBOFMOtssiUOu/NKbdG5jOv94fZ1+AP3n2ef+H3+8tWKbwL8LdAvFrgwKoIWl5ZXVkn8eGh9Q8jmlv+3d3b39g8OhR+JOD45PfNY1PnF5VUi+jqtWxnENZot8W1P/e51JWQ3eSGx1x8My0ry7d39D6k/f0n77fkfJF759x9hv3W6d/m2e0/p3n37Dxw8dPiUU087/YwzzzrbfQ/JUK4D2IL2siE0EFx7Eabg4GovmFAlIfv2k45uxGCwz7zpQhJKgUv0TknL2s1gE0lYlEkBXZTB+M0aFp7Ej8oWhZ5DU9y+uGQexenwRGn9qGyJdE2sXEFlM7VysnywqCxtpkO2wrlbQDUHzF0YlUfuUYmaLiRq4GQ2dlNrmJuoKe+y+aaluEkCtWFESa0pfXG2GZ6bQkuE6ty6efUYqBu0vrp6Va5m3G94iW9worduPhr16JvBpC2J+kYY+6pve7LfkOy/VakR9T3QhIaSM4ZvTA91G34bq3nL+yupcyA7bkBjmPkcJo/KTBJaJmHWiCJlMJhAJs2gSb0MGZCEDNBAg+xmjgyzxsqwmpC90WzNBrslZjsBfH3x08mEUU7MwEbsBANuZ3f+tiaz9AbPAsSzQkeDpDAKTWSKZGAIRjmF2cPK6jIbDFKTUYWUUWlKU6CSKrnL3KV2yV3mR/Ij+Zn6FLr0XOTFwRvEFP1fYIeBCcreXnqncP67sGP5v8AtviXmxJIEHwlmBwR5EErBvfX6ivtGP7Tw/o5sSm85IE/SVNn7tfuMMIlSPNW2hoZMh8AjpKwzNRmbGVPNd4n/5HuHTwUAAAA=) format("woff2");unicode-range:U+0100-02AF,U+0304,U+0308,U+0329,U+1E00-1E9F,U+1EF2-1EFF,U+2020,U+20A0-20AB,U+20AD-20C0,U+2113,U+2C60-2C7F,U+A720-A7FF}'+
  '@font-face{font-family:VxPixel;src:url(data:font/woff2;base64,d09GMgABAAAAAB4MABAAAAAAXZAAAB2qAAEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAGoEMG65EHIU6BmA/U1RBVC4AhGoRCArmXNB5C4NgAAE2AiQDhzIEIAWERgeGNgwHG7FPBdy54DyAXPAtAFGUaVYbRekknVHw/+VAGyNU6hC/TWMruyzG5QrNte7uNNpupRKWaV8SyZEFrzjzhehIP6tgxHBgRDALNKNgxc7JQ1GktlwGZW7z+0P3IAa4nL5nR2jsk9wjmrPZyyVEDAsUYg1iub0gDQehhr9AEvA7SgvJxUhKi5V6gIq/UxeoYy9ulBdTzE/tNyNp/e4k7c/EUJOL1jVxbfCSfJ8UqwKI/xpD9/1LWDhiF6MyMR5bVkS6UyGrNIJGEArhzEuXG+KdijgV79QPUR2XUjC3T9FUxzBNGciSpZVr+HwX9PBKF5/q8ic6ouPl5fLwcLlcDj8Ox+/VlQ4pYeuAvEGquWhJdtB/JugZvXe+6xbK4OuvTJkO1+GVgtQdlEVyNxOrLXfP4f2fqlk7XxAtOYsOOfRLp1rPRemmIuZj8D34hACCShSWG6KSA5cOuxnDIEOU6BSzdh0v5NjU7nzXdPeuqKor6vLg+Vqq1M/nyhpAh5g7SmdBTHe70p8/f+RNaSvJNk5puO+d60keHhMWQFpjwZ1gFFVRBaWcbnMAM5yiqu/uxlf+RunYYxZGrM1k0/w0X4IEkccDeh7X2Grw7jOoUhba/LsCQigFoATQRUkIMzKKF4+ArLYeAEJCSUGQEkG1GkoRCu99/QiIAqLSAGnSL1AmfEATAtNuSPYTn0rlGEBea9T4A5K8/IYRAKl01Yj1jVvrQHlos2c5KJEAYHaWAkAIgoO7Xcvh4x3LIOFwBw1CzBUbC/3UAILKg4mJqCFSCKoYGigz5EY4kc11Efrhp5EAEDGUH3kMygPkerMn87YUD2YdcB9IiFck0Ppu8FtxbkpuKm9LDeJbE4Dcdbo8CZpQf1HiwibOC4Zj1yU9WJtCiQTaVNZE3SpSRBJdusCR/zkyh/7UG/mZdBPf8qqgGPOYWLVWlfV+V3i5zlplXetLit3jzl7Xn6XQqSulVCvZjHDG1Oxvrd16f4ypB6RlL3Iw7+q5rpQD/dka/L8RCXv/KgFuh8Xc7UMgIweoXe86NagO3q/UEQLAANIBmABoAWggd5mxI012OrvGnRVB/AeCGDGiJUUMyoEEot9lUMK6NN1cmC1CQi5mwROBS151tBEkWcPcq66Ui4tEKu0ELnvUHPLKn0KJoQBaT6yR3Ysf7K1EXdk1Y9RoV7spZe9W9ouzCok3aSxWKY/UAW+1wwLST+N23J7JkdHfzxHFp70QhVTnqfMhodaOeG412+9mWbjaqWL1nQfqx9UimVOfkuDpbVZD2y6qBkf/W9nvfUDIl72s85J1vVD0zRYrUTdxzjF37ep3StOAKEuSRZA1V2wPzA5x8hLEykZSmgT+T0IKIFIycgpKGnG0dPQMjEzMMJqFlU2pMuWqVLNzcKpRq1EzFqeFj19AUEi3XmEDhmyyxVbbbLfPIeddMGLU0wgLIIiShISSlJyAghJJRUUgRgxSrFgCGhqkOHFi6OiI6enJGBiIGRmRTEwEMmQQyJRJLEsWkpmZAIUihmFyNJqKhYWMlZWMjY1QkcUiFCsmVKIEoVQZoXIV1CpVErrJrZAqVQh2dgQHBwUnJ6latRQaNFBoxiJwWki1aiW0VDvEzQ3h8YS8vAg+PkIBAVE6dCAEBUULCYm13Eoi3bpJhYUJDBigssUWAtttJ7fPfhKHHCJx3ohIo0ZJXDdG4mlPIz3veQIEDEHUpKQiyMhFUlASixMnipYWQUcnmp5eDAMDCRMTgpkZAcMEaLRYFhZSVlZSNjYapcrEKVdOq0qVeNWqIXZ2Cg4OJCenOWrUIjVqJNSsWQIWS4TTAvHxQfz8EgUEKAUFqYSECHXrJtSr1xxhYYQBAySGDIlwSbfSvMQ2i3AMYnEfO2SZLJN/XwaEHUACYJF8ndwjr8MY/k6oQyT907/3F/ySn4ri99u/+cdmtme2h7b6zRub4giH6Ofh2GAd5PZe4XQ5VtYIm4TWYkELj+vtT3vLtmU/t4asIZP1bw3LU5LOPcXCGP/eT6VHJpLMtK3wCpX5tTIRICxay+aYEmZTZtF585uTH1NhtkqWVLtm7Zmb+4tLxfR+FGPpkzIZI0dFLCYyMEfae0QstonivBTKKKeCSq3OaIXHlwcgRBfdt/tFGPmA1xaeP36qAZ1n3gTbXyVG2CVbRFTdtkMzYLU1U57Na6yldFjQ3LSt1+DK3sg0mAQvBWJUs9pBozZHylreCrx6gc/8/sXoMG94OGl1fJKWjC5thAAQQltS7SEOnFrr1mB6UtE4thZ/UQv4hgW8be5J070uvYOT8k3sVonztSJ66vfiPYopwh0DW9KsnnSmRTWNeZfWbT2ub5nMPT1HTFJcQwYl01HFUU3IB0dR/aj1x6LZflSyEyXjLg0Jjo8EvDD4eZ/0RTxbr9+HHz2KdpRUglaZPRyTOGDOSGOdSOA3hHTFzsBkXG4LhBBDGXrJyCQ1fqUDuoFUVUY0UBTwe3awlt83PTZevaz9FZXZMOvIwOks5qRpnbl27FwwsIdmFjxEQnjxmwho5m6lbnCuDGlKSLteG9uRQ7eSX3K2x5hiSre1hqGomXx3nmK1ysZHifp5dtcfBpWB4wCi7yIuerkCu0BLmTIqR3Gut1guIkKVsbL+/DkrClkS+7AcNMSprqE/bFh5zUS59kopuGsxa9Y9kFsh0zSX5nLpJw+n1ejPB+UibeG8VePx9QPKdQ2Zjw1Nj6/sCbbrvkz3M4c4zwVGGOU6Y+U+eTw5RCS4LQWZIlcViMVEBmaw0ZNMBsrGD9LEHGSANgxjrwKK2M48H6NCQIKhVM4YAAxQqgEENrif6rwYwBDMsaBfOkKWGsaRcUZujpQcFcMTJ92ebxEZto0pA6UaLhfBLMs6KWdHNoT6Wbtzvwm2lugYQUfZCCFzROiSfMjKqDrIV8PtFBk3PRblMJ80AD7kNUpHT4OXhm2LKN8PIjobwN6B1G55l9JjYlJnQ7vd4FK5AzJKQZg3gZlqftwYd+ZRwRyd4xkFSlRHY1b6WWgdOlrrk2BcbbL8eiNS7Xp7xalQ+54yLWcqqLSqgNm36/y687wKduWpfvEGjqL6pWN7MTSXwzl8Vp9wWswhRrnOWPfps8OWJG324WLDHBByeLZJ4AmHhWEMOhQdxZOlySTdm9V8esL3pR/Tpt6QCXyoI/HAfSme40g2bxYHFq/x9737OXDZt9/oDDx7voXve4eyMHu6KWHXIvdTSBULakXb26EVUNmkF/yRZl8FmEN+bxvkHOp0BcHcnDwVAEJaAksMEY5chQD1dy/JlvSlOoX+96OPNYlBEkM1W9vfllAqvXhR5NYjsNYhOKxGqLKWQBXWmvZIBwRVSCD13fcQutkC6bTUENKdBE7b1svcUUtQEtlT7rzJ7URrFw+9r6E2QRSpHUhl0E6Cv5vdc9uE0IBBXLHZVsjQnZNFdI/VEBE5NSinkOMIShbROw1D32ItNi0UZNF1CnEgBo2loGHCO40mXuefdMsnLgk6twq5/a9GqHazQskEAKKu6KmqfIiH/gCM3sfOqMQIMRtwxI0a+wyNduBrk5WS2wkBcbl2ANjVvjh6Lcffbs4dBl4AN5N/E8zvBR5hXIgV7Pt/ILiUuXMARwEAulkPADASQI5kAWL6ALTf5Ym9vh4EAEAQACCC0O2AKTGGUokhYC9EVgOAPEYk/vq0AhucNmoWCcpObT1V79UHDQlIgdgj44kxwag3moypxkLj6FyTKcoUOwswggUK4RichUuQqcmCQI8+NsYbtbkFQw64+U+eJSP4P/n/yP/V/03/N/PfGzMPAABmwjN9M/dmDDdOTj80zdP3ApIHwOEdH/sWAKCLHi4Rnc+g3++wwx50ynPe94iHXHTJSS/b77x9TjvgoDe97g1HPfyeiLKCapo7FtpT5eOuOuOad4368v0S+5erTLxH4p5bea7/F77saVe8ba8jnvGCZ73oMV943Ab3escTvvOUt9ztHl95z6OO+95dNrrPbjvscYwIgSQmFEFCLppapCiJ4s2RQGmuVEmSpUvxqjR5suXIVSBLh4WKzLfYAosUK3Orm9zsFg1q1KpTYYl2Sy3j1uY1List12mFPl6rZOBNmnLduAljENTZBwDwAwBAbwCaAaodENkABAWAPgIAgED0G4mMQK1Kah2NPpWEUOT09EJVYyZ25iPKuQpCVqi0pA9sXNxEFajDI01EWDNYplgEAEEC1SWZ5hNxki1Tjgyp0n5IgTLrIqYFZ6auQzJdyewgTnAojgewr70shw5DWNPXPT/ByfaclEed+BD5YhznU2gCV+R51HoiVqMntyCqSn5cWcb7TpyXzbguD+IRfastITejzYh7fsGHlnf5VEdC3egjwrvdFJ6omCJYtwVrH+FEHOx3+qp5OQm7/NaW33ZPpl6rx0eHzArQPtzbaMIJ3rnwyR9Rh10tOWqQAGcUZ0IrfQSOh6wzQDZ7oTKd9NWNrlSsvR3eP5iLmcJfPJaqZ0cTUzB08canzaH4TRAaZIPkCGsrip4LF0DPLzjKJhrmmjL+F7oeGwcaeaxqCrBwmKMwq13hVuziRMVKCbOCvO44EmFeIvH/g7YKgEVfCqTVrCdevTzNp9/jyzWMqI29d0DqO0w5C+zvBCCvlkkeRwk+8V0EqSij/BC0lfQRIrTRCB1y88Fmu+KosThRUHmH5vRtRzpepW9AmhF5TT6jTHulsdgECuAFIJjwFa+GjziBZrw0OOQg9hvFVmFLGUYlS4n5vYrMucfLyJpoWnwnKfhEWUYphGNdDXnLQOuA47bRQ259RxG/wkatkMVaIrLbPiMJ7aKeL1wbyAtbFJNO32ikF07saL2xlgQJUZoh2ZEa5oTyETlTLzzonh81zr71GNKMXJUB4+vI/LobBupszfkOemnrUrg63+jRN8zMJttFiMHdGdpNJ8AU9FcVdIy4Co55f7bFrN2VFtHW4kzLZXph0rCWc3VcQcBXLo+9MryRQHaM/YKrM7QWFbJFIkTV5MZrg/hAVLvDRxYddRf5aIMQJDqs1iUAhgx50Sg1q9mUZMt24K9KWr453tnQxnw/aTWUmgEP68gVpjfMrA29LnO+kG1NMuVM5rrOSJ758dKdPt8+1wvaReBsfcf0rO0mgAWqn3DkrCEv1N6XXHP9YscLITVN2sWSw52HbZ3hnD1AaJKARd6xyfg9vqzf4iugXFBrCLVdzX3Zpu1SxNWWDnRiWmYWNh1ZtiVdthcWChfyARa4z4VxU3PP0mtvUfc/j9frSCfM5zNv0Z7uOPzEqlF8/IBOk0rxI45LSECnSe101byQrUk/jIiSninCrBVKao4NXBkVSGPrK5J7HnOe6M13Tydi1bPA2D78rEw7v87RIJtUj7KhiGRjCc1r8nKjz2qezlOMMSLJXoLTVuTkyQlH81XEOA+ia5RwLb1lNdGG6uVhHFeG1AC8qn9SNE6L8+DJlVxreIJRdfsxNKZtZ7n1RKKJF3qKaRTdI36/9Nd9SE39rhc2kC7Ip2ep9LvJDbdylkunEXqkKr2Ipz/2/Lcq/K4m87aTlKkbvOM5kVZ9RSlU19O4pMDlpTU1SK4piT/G6X/zb+Y5ydplIZqZJ4A8ATzvgwmZuQAUwAgM/5qGMiJRmH6oQmNIldATqGI9aJ7KX4y/suPvjLQyTaxi37BU+4H5aKLfb0Xi/ZbZ4hRLX6iaS1fhHTWJ/6/u3cHx4M9X9IrGHYuH6ccqNoa8ak11ie2t6c1yEFe+jA78NGodeXLW3/fWqBNCH0lbyh9ZNIx+13hsn9XMm5fj/QDU9B0xYLUWYMeEF1sGyaHKAd3mFYp+p8TBBSYl7Jet+YCtWB64rX7IeZZT9xv2eSQm6TjPhzC/jCdv55Z83/4SnUTmKlJTyVCwS19EtvEkkw2ZIY39z/eWeIphz741xiSnvpWvOoleBnJU6YSSTQ/nEAHTLWXSCWnvRUxjQV8TEtky9lslx1YHFfqI2wpPbPAH+K4MRGrrtJywiJj2bR4A75Vc5E2yKVkv3yYHAEVgw0OSpiIcBvOMQxFioQfuRVOo8AgkR12mb1rSRfkq/hsDdUrXp9L2DfRbdxZfPZs5/I2Dp9z1UiAROmGS5LE85TCL6kyrXdSYr+YuIjE1Aw7Bra+pXHlsYFm41DVDQQ8IiAcxf2cfS15Mluapda5krj/8N6F9PZXozFUMe2VKkpn34vu6oljdH6LkcEtpaNuxv7roz/yduO3rBthkXudli6piViRsIIBfRlNrhwgrdexw2pWRvDBiHi3nLXKBQd8/zee2yNEPQlvq57XUTb3FXYM3NvUiCKLx0Z5f8v3Nt05xkJBfQH9a44KG3Cj2JSftku+zr0axtOH2STIu7ZHXPPr0ypqJd82M8AbtYH5unSgzuSWqiHoy606hugj1r32+S+StRbtdS0JBwrAMGzFADlqoo7WpfYeRFE5F+qqDjBwb+K+FLQGO66YOT00H+AGXzycm5ABJtixKlsZjQlkqyEjnFlOark71AKmoInZDsnSoPVXyYSkFsxdUrN9aFnWZnnmm7e2qp3vYr1t1UJbp2eMDQwr2835LzpJ/J4V3Y2o3hbdROTlUBrU1e6hbbyvK/ZcL/gdyl2tsd85WBIMNBx31DeFOpzet6iX0IVOV6ECzXZzsQF/OGdn494c4jmVbuEfud8wRkQ62hRWOnBPjLnhoZThgZGmecNW3eWmcoZdiVJxx7RFihzJzq8sOLpE5HmmxXhfLf98zsnOPjzjs9qNOe/M5u8N5xG53HPHkxqXQDIPpApo2LsnD9H6a3lU7SBcwND1MYw+md20ebGM6MIZ39OTs+5YO59EWphCHa3cwO2rCuJCx0Hcn4x5LssUbhCAx74nssqMOO2v5TuqsPfJXNsZebDpkCv4Tw77XkWdbQOPdOXpb9es7SM5bcr+XxjTGtM9+392Dgym3W4Q0h8qaXPpOyKaEIYEKFQqPxJimvTAEdIueFO/MOzKkk1mCOmjxah3fyQzWDtoj1g2CzqMLLC+O/3OOG0l2aidMtPNxzXPaXFuemUPjYXQweQlk2NGnsLD1uJDGyYIWxkK/+vdQ7ZBk592KTmbD51f4+FDdENi1L7+WEz/4wCh1j3NHcpXQdON9acG5t+BPif69hUAaDBEUbRyTvmYGm56rKSuFwebIPsl91c27wSfOv5PEELllrydQfvTwDK8X8RjYzm0+eixHFIkes9WP5x6aGBGNfaytZSzL8fsKzzrDMo57mOuV8l1u6mPcw3qG5TaJm5cD/ti2fdsCkwxlovIpzGDJB9NMPk7G7TjIjQzv5aPjnnErjnDLh3vYUfbh0ZFRuH/+YHMfw2rZX1ye87lM8zSfILvbfvTWk0XxVj8enWLHuIe5Ib/eCDvZ8jDojiaLJ7mRLcCW3oe5Dafg9QDHqTkXS9PbcbtZp4pzcGrnMJ7kYFWAGyvr1qhZB6uqYZMHb5TbmOVguIjj0rltqCpmgocP+HXZ/Qi22nHh92jsW7XwHs5sNeNZjhKe/MtMStjMJ3FhC3/sBZoU3iQ/+BI8E08FOJbr5bYp39U+GGkFB/6pLfxJjuO9eI7jV0NFgH/a28Gxgzw/obyD6fQkbwRnfNu7hWVxQoSIHX+k3QugQ8nQ1WI4NQlOPTgWHp6PMUV9S5kx/g57mcI8fztUXqohdUdq5prMtB1pGSuN87CzPE69S+F3tHaC6d/e5+0rS+lBr4NVx2PlcMDtQNl5CCg2P7j6khwiBwtnHgmqWS6O4zL5nNfzXg+/vgqZG9aviA86g27oasPUFYq6SuErGJ/JP3zocPbGyKgFUdELoiMTEtWZ3TNFJ+oiI/l/z1RXtlyemnKFQp50D7alG2iaoTGXwmG6kKYM+ZrUFryzYCduSdZkaFJ6z1fDDEOnaGDp1pTkvuSU/j/TIcrtcu8O4+/bG/dh042ukKvBZRYedNdnG9ph770Y393zPX9Gf6SY1pcfzSxIXRwID1z6jClgmOjfp8JfHs61qYYuLpnt3KjzYb2z3qaeSX4ye9I9yV4y8egknmBtNbL4xKjFwAvD269h3WwSy7Pmi4M2pzqpdE81cP/4/arwR8OFcff4I55HonviAgR7xXoXO8vLwxu2bpE8h+GNOGDjxlV9g/19bNGPRwcllI1DcC6/IXnND7g3uKE4Szu/mPG/z98O9N+x7I7+YP+dy+7s//e4+zY3XH7Cuw+n4ELvfjqFhk1PcfH8+kcSW2TPxH65xHb/hr1sjfoKBGXuc63X7Au3wJXPsYHtVcnmL2DL3RvwCx7f12dBFLyH7+SnCNoxkzAsM3cc1yzJphm3wq3j1vVyjPPzJ20ODT9GteO8rrdlVh5c43zXV2JMugskjM/g2xOPOyYccOs9Cucz1IYkTFGe/BaZzKcoiDLr5TowLP7gyk1sk9PIkin1kXxqsM/drPCbECsQgAg3hI1h+39kV/8Zt/X/wF39p3X3/9juvT+x1ZId+ZnbQaCC6/I4KCUCBAIEBD+On06B/jPy9vkAo8CKD4yWJMw2mcg15Zp6TAQklmvJteRaci2zGfBtsHQ76O4zY5+C4BA8SGT6LGHfjw2jPeXx7FLHeyqxS4BAgODodB1h53XPGw/3N/O8n89fpz/Ed5m+ErS4BdDTSl2ykduaaSUCSeWGckO5oUVDs3vZQS8dic5o2IhPvvDCC7SG+/cT/QuEX7bH3XzcOQBF/ddSCJzt+aQ0pkGaYHYnVmVq0qlA+EgaIZsqGzoIkN5pulzrYELFV4fbnJWN8EL3WLuhxxQNFCpTFnFF5wGpR07Vyq7wfS46EUPBcZkOumVnjh4sbDEfWHJ4SVdB3/DfRmLJUVR1QwAQ+ODR2dilqqJvIRB8CQA+mu2ywPe+GtDN/tgf0K0GgAgBAACBT7sNyUOl3v8v3g3k5t3+uh7krpsV1bfcxvGONPyb5u4E2XWoYrZ5qVmdNlrKrWrM8zTc0kAQOlyiN2I6QZxILXYKRX3lBxtEb2FshM5i4YKcvsdFcnSULNU0I9iTaptXa1HQFoeVsAdC8AD44CI8L27sHFV38GDPAD0NIXPbkRryzfRyMAQNxyxE1rv5sCpV4nKX6d8B91l9++jzCvW1zNKvpm5Z2PyVE7R60jLbGNAD+dr9/4rsV56KLTZKFVi9cZ7KfCo5qdykhCEEyzKhTAnwcGUgpNnbXAuA2b8AuIBXAKoS6MANiSABw5WjY+5/RGq9Mf/bqdIqkYIZAvADB5F05GIz0f96UhsIoAEJAIwlpncskuDvYwlK3x4rsMClY0mZNh0jlCCA2S+GY5Ss5KdCAHLASHpHjXh+Xj49dX468QrdCtHV3Vy6+BPdM2vsf32/IKxTFy+aXblbOfj14wX5eaxWq81y3Sg1eF69gtp0acDrktKdtVqjbJilqisUGPN5GJPcCZtqdr5/ytiMmN1m1SdKdFqRBF0OTRjlsLDODnSdA9+0ee04R22nAJ6rxIv1+my/QaS1T/c89vI/7rhXO8ylUwg9o6wHf/f9aOUeys84SF4hzI7LcfPP+wFAsmdDwNPaXeRyye1SpHJL85V0vGc853kZMmUxe8GLXvLylx788Nk8crziVV6vu8NlV+T6Tt4XJXx7b3iTz1sKFLIp8o35SgEd313AciHHlCnXqcLXKq1wxV/5Sf/f/FZv69FnVQTQqyrkt1bQ/fNPu9pa66xx3HpX1fpenXoNtmvUZMNDsPGLHn64b91nSYRIhCLgEY867IjoL65wvjjhayXS+jViJIHf/B7p5/n9j4KUSIXUBIkUSUVHbwTpJJMTHreVgkiUhYlKNLVrrismI9dqmQUWecKTxoybMOm8Cx7yMCGpJBLbbLHTDrsMWWqTB0UkxmbDiaX0gx9NMZrL4C5tTqF8MdJAzDjGcw4TmEgtddTTQCPnYg+UwG54Bz6Ed+E9mBYtbu/i+3iJHwc7XcG6mlsiepf7LTm5+QLPUo+QS0v9xQviq3Oy5+W2U3mSzuX8N/kr+eTfSM/pHdct8/j7WP4NBNUzlK9YigtyJqc7d/Fii+Zb7vmu77SI79ajKFlcl/hm+Zf2eOSPhkVb9qhknXbfXAtz03zJ30E0m/+jfKYkba7enqIofk7KWF9isaTHH3QTu/P2yclXjjD4X5y5ceeqKTS7+ZK7AQAA) format("woff2");unicode-range:U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD}'+
  '#vxHud,#vxHud *{font-family:VxPixel,monospace!important;font-weight:400!important;-webkit-font-smoothing:none;letter-spacing:.02em}'+
  '#vxHud{position:absolute;inset:0;pointer-events:none;z-index:42;font:600 12px system-ui;color:#fff}'+
  '#vxHud .x{position:absolute;left:50%;top:50%;width:18px;height:18px;margin:-9px;opacity:.85}#vxHud .x:before,#vxHud .x:after{content:"";position:absolute;background:#fff;mix-blend-mode:difference}#vxHud .x:before{left:8px;top:0;width:2px;height:18px}#vxHud .x:after{top:8px;left:0;height:2px;width:18px}'+
  '#vxBar{position:absolute;left:50%;transform:translateX(-50%);bottom:4px;pointer-events:auto;image-rendering:pixelated;background:url(gui/widgets.png) 0 0 no-repeat}#vxBar .s{position:absolute;top:0;height:100%;image-rendering:pixelated}#vxBar .s.on{background:url(gui/widgets.png) 0 -22px no-repeat}#vxBar img{position:absolute;image-rendering:pixelated}#vxBar .s b,#vxPanel .it b{position:absolute;right:2px;bottom:0;font-size:11px;text-shadow:1px 1px 0 #000}'+
  '#vxStats{position:absolute;left:50%;transform:translateX(-50%);display:block;pointer-events:none}#vxStats i{position:absolute;image-rendering:pixelated;background-image:url(gui/icons.png)}'+
  '#vxPanel .set{display:flex;flex-direction:column;gap:8px;min-width:250px;font-size:13px}#vxPanel .set label{display:flex;align-items:center;justify-content:space-between;gap:12px}#vxPanel .set input[type=range]{width:140px}#vxPanel .set button{padding:6px 12px;background:#8b8b8b;color:#fff;border:2px solid #373737;font-weight:700}#vxPanel .set button.on{background:#4a8a3a}'+
  '#vxGoal{display:none}'+
  '#vxPause{position:absolute;right:12px;top:calc(12px + var(--safe-top,0px));width:44px;height:44px;pointer-events:auto;background:rgba(0,0,0,.35);border:2px solid rgba(255,255,255,.55);display:flex;align-items:center;justify-content:center;gap:6px}#vxPause i{width:5px;height:18px;background:#fff}'+
  'body.vxpix .controls .act{border-radius:0!important;border:3px solid #111!important;box-shadow:inset -4px -4px 0 rgba(0,0,0,.35),inset 4px 4px 0 rgba(255,255,255,.35)!important;font:700 15px VxPixel,monospace!important;color:#fff!important;text-shadow:2px 2px 0 #000;image-rendering:pixelated;opacity:.92}'+'body.vxpix .controls .act.a{background:#c8323c!important}body.vxpix .controls .act.b{background:#2f6ac8!important}body.vxpix .controls .act.c{background:#2f8a3a!important}body.vxpix .controls .act.jump{background:#c8962f!important}'+'body.vxpix .controls .act:active,body.vxpix .controls .act.hot{box-shadow:inset 4px 4px 0 rgba(0,0,0,.4)!important;transform:translateY(2px)}'+'body.vxpix .joy{border-radius:0!important;border:3px solid rgba(255,255,255,.45)!important;background:rgba(0,0,0,.25)!important}body.vxpix .joy .knob{border-radius:0!important;background:#6a6a7a!important;border:3px solid #111!important;box-shadow:inset -4px -4px 0 rgba(0,0,0,.35),inset 4px 4px 0 rgba(255,255,255,.3)!important}'+'#vxIA,#vxIR{border-radius:0!important;border:3px solid #111!important;box-shadow:inset -4px -4px 0 rgba(0,0,0,.35),inset 4px 4px 0 rgba(255,255,255,.35)}#vxIA{background:#c8323c!important}#vxIR{background:#2f6ac8!important}'+'#vxIso,#vxPause{border:3px solid #111!important;background:#5a4a7a!important;box-shadow:inset -3px -3px 0 rgba(0,0,0,.35),inset 3px 3px 0 rgba(255,255,255,.3)}#vxPause{background:#4a4a5a!important}#vxIso.on{background:#c8962f!important}'+'#vxIso{position:absolute;right:64px;top:calc(12px + var(--safe-top,0px));width:44px;height:44px;pointer-events:auto;background:rgba(0,0,0,.35);border:2px solid rgba(255,255,255,.55);display:flex;align-items:center;justify-content:center;color:#fff}#vxIso.on{background:rgba(120,60,20,.6)}#vxIA,#vxIR{position:fixed;display:none;pointer-events:auto;border-radius:50%;background:rgba(255,255,255,.08);border:1.5px solid rgba(255,255,255,.25);opacity:.85;color:#fff;align-items:center;justify-content:center;z-index:41}#vxIA{right:128px;bottom:40px;width:56px;height:56px}#vxIR{right:128px;bottom:102px;width:52px;height:52px}body.padfloat #vxIA{right:16px;bottom:120px}body.padfloat #vxIR{right:16px;bottom:184px}body.vxon .act,body.vxon .act.a,body.vxon .act.b,body.vxon .act.c,body.vxon .act.jump{background:rgba(255,255,255,.08);border-color:rgba(255,255,255,.25);box-shadow:none}body.vxon .act:active{background:rgba(255,255,255,.3)}#vxIA:active,#vxIR:active{background:rgba(255,255,255,.3)}.vxiso #vxIA,.vxiso #vxIR,.vxiso #vxIB{display:flex}#vxIB{position:fixed;display:none;pointer-events:auto;right:16px;bottom:248px;width:52px;height:52px;align-items:center;justify-content:center;color:#fff;border:3px solid #111;background:#2f8a3a;box-shadow:inset -4px -4px 0 rgba(0,0,0,.35),inset 4px 4px 0 rgba(255,255,255,.35)}#vxIB:active{transform:translateY(2px)}'+
  '#vxMore{position:absolute;bottom:4px;pointer-events:auto;image-rendering:pixelated;background:url(gui/widgets.png) 0 0 no-repeat;display:flex;align-items:center;justify-content:center;gap:3px}#vxMore i{width:4px;height:4px;background:#fff;box-shadow:1px 1px 0 #3f3f3f}'+
  '#vxPanel .mm{display:flex;flex-direction:column;align-items:center;gap:10px;width:min(400px,90vw)}#vxPanel .mm h2{font:700 15px monospace;color:#fff;text-shadow:2px 2px 0 #3f3f3f;margin:0 0 10px}#vxPanel .mm .r{display:flex;gap:10px;width:100%}'+
  '#vxPanel .mb{flex:1;width:100%;height:40px;font:700 14px monospace;color:#e0e0e0;text-shadow:2px 2px 0 #3f3f3f;background:#6f6f6f;border:2px solid #000;box-shadow:inset 2px 2px 0 #aaa,inset -2px -2px 0 #555;image-rendering:pixelated}#vxPanel .mb:active{background:#7f86b8;box-shadow:inset 2px 2px 0 #bcc4ff,inset -2px -2px 0 #4a5288}'+
  '#vxPanel.menu{background:rgba(16,16,16,.72)}#vxPanel.ttl{background:radial-gradient(ellipse at center,rgba(0,0,0,0),rgba(0,0,0,.35));backdrop-filter:blur(2px);-webkit-backdrop-filter:blur(2px)}#vxHud.ttl>:not(#vxPanel):not(style){visibility:hidden}'+
  '#vxPanel .lg{position:relative;margin:0 0 6px;text-align:center;line-height:0}#vxPanel .lg img{width:min(560px,86vw);max-height:30vh;object-fit:contain;image-rendering:pixelated;filter:drop-shadow(0 4px 10px rgba(0,0,0,.35))}#vxPanel .lg i{position:absolute;right:2%;bottom:-6px;line-height:1;font:700 13px monospace;color:#ff5;-webkit-text-stroke:0;text-shadow:2px 2px 0 #3f3f00;transform:rotate(-18deg);animation:vxSp .5s ease-in-out infinite alternate;white-space:nowrap}@keyframes vxSp{to{transform:rotate(-18deg) scale(1.08)}}'+
  '#vxPanel .ver{position:absolute;left:8px;bottom:6px;font:600 11px monospace;color:#fff;text-shadow:1px 1px 0 #3f3f3f}#vxPanel .fl{display:flex;flex-direction:column;gap:3px;width:100%;color:#a0a0a0;font:600 12px monospace}#vxPanel .fl input{height:36px;background:#000;border:2px solid #a0a0a0;color:#fff;font:600 14px monospace;padding:0 8px;outline:none}#vxPanel .wl{display:flex;flex-direction:column;gap:6px;width:100%;max-height:46vh;overflow:auto}'+
  '#vxPanel .mb.full{width:100%;flex:none}'+
  '#vxPanel .adv{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:6px;min-width:260px}#vxPanel .adv div{display:flex;gap:8px;align-items:center;background:#8b8b8b;border:2px solid #373737;padding:6px;color:#fff;font-size:12px}#vxPanel .adv div.no{opacity:.45;filter:grayscale(1)}#vxPanel .adv img{width:28px;height:28px;image-rendering:pixelated}#vxPanel .adv small{display:block;font-weight:400;color:#eee}'+
  '#vxPanel .sts{display:grid;grid-template-columns:1fr auto;gap:4px 20px;min-width:240px;font:600 13px monospace}#vxPanel .sts b{text-align:right}'+
  '#vxAdv{position:absolute;right:12px;top:calc(66px + var(--safe-top,0px));align-items:flex-end;display:flex;flex-direction:column;gap:6px;pointer-events:none}#vxAdv .t{display:flex;gap:10px;align-items:center;background:#212121;border:2px solid #555;outline:2px solid #000;padding:8px 12px 8px 8px;min-width:200px;animation:vxIn .35s ease-out;transition:transform .5s,opacity .5s}#vxAdv .t.out{transform:translateX(120%);opacity:0}#vxAdv img{width:28px;height:28px;image-rendering:pixelated}#vxAdv b{display:block;color:#ffff55;font:700 12px monospace}#vxAdv span{color:#fff;font:600 12px monospace}@keyframes vxIn{from{transform:translateX(120%)}}'+
  '#vxTools{position:absolute;right:10px;top:calc(60px + var(--safe-top,0px));display:flex;gap:6px;pointer-events:auto}#vxTools button{width:40px;height:40px;border-radius:10px;background:rgba(0,0,0,.45);border:1px solid rgba(255,255,255,.25);color:#fff;display:flex;align-items:center;justify-content:center}'+
  '#vxName{position:absolute;left:50%;transform:translateX(-50%);bottom:104px;text-shadow:1px 1px 0 #000;transition:opacity .4s}'+
  '#vxPanel{position:absolute;inset:0;background:rgba(0,0,0,.6);display:none;align-items:center;justify-content:center;pointer-events:auto;z-index:60}#vxPanel.on{display:flex}'+
  '#vxPanel .w{background:#c6c6c6;color:#222;border:3px solid #fff;border-right-color:#555;border-bottom-color:#555;padding:10px;max-width:94vw;max-height:80vh;overflow:auto;border-radius:3px}'+
  '#vxPanel h3{margin:2px 0 8px;font-size:14px;display:flex;justify-content:space-between;align-items:center}#vxPanel .ctabs{display:flex;gap:3px;margin-bottom:4px}#vxPanel .ctabs button{width:44px;height:40px;background:#8b8b8b;border:2px solid #373737;border-bottom:none;padding:0;display:flex;align-items:center;justify-content:center}#vxPanel .ctabs button.on{background:#c6c6c6;height:44px;margin-top:-4px}#vxPanel .ctabs img{width:26px;height:26px;image-rendering:pixelated}#vxPanel .cq{width:100%;box-sizing:border-box;background:#000;color:#fff;border:2px solid #a0a0a0;padding:5px 6px;font:inherit;margin-bottom:6px}#vxPanel .cg9{grid-template-columns:repeat(9,38px)!important;max-height:42vh;overflow-y:auto;min-width:0}#vxPanel .cg9 .it{width:38px;height:38px}#vxPanel .cg9 .it img{width:28px;height:28px}#vxPanel .mci{display:flex;gap:8px;align-items:flex-start;margin-bottom:8px}#vxPanel .mca{display:grid;gap:3px}#vxPanel .mcs{width:72px;height:144px;background:#000;border:2px solid #373737;image-rendering:pixelated}#vxPanel .mcc{display:grid;grid-template-columns:auto auto auto;align-items:center;gap:6px;margin-left:auto}#vxPanel .mct{grid-column:1/4;font-size:13px;color:#404040}#vxPanel .mcso{width:max-content;margin-left:auto!important;margin:2px 0;padding:2px 8px;font-size:12px;color:#404040;background:#c6c6c6;border:2px solid;border-color:#fff #555 #555 #fff;cursor:pointer}#vxPanel .mcg.mcg3{grid-template-columns:repeat(3,44px)}.mcbk{margin-left:8px;cursor:pointer;opacity:.6;font-size:16px}.mcbk.on{opacity:1}.mcx{flex-wrap:wrap;gap:10px}.mcbook{flex:1;min-width:200px}.mcbo{flex-wrap:nowrap!important;align-items:flex-start}.mcbo .mcbook{order:-1;flex:0 1 300px;background:#c6c6c6;border:3px solid;border-color:#fff #555 #555 #fff;outline:2px solid #000;padding:6px;box-shadow:4px 4px 0 rgba(0,0,0,.25)}.mcbo .mcc{margin-left:0}.mcbg .it{background:#8b8b8b}.mcbg .it.no{opacity:1;background:#b04848;border-color:#5a1c1c #e08a8a #e08a8a #5a1c1c}.mcbg .it.no img{opacity:.75}.mcbg .it.pk{outline:2px solid #fff;box-shadow:0 0 0 4px #4ad04a}#vxPanel .it.gh{background:#a85c5c}#vxPanel .it.gh img{opacity:.38}.mcbook .bq{width:100%;box-sizing:border-box;margin-bottom:6px;padding:4px 6px;background:#000;color:#fff;border:2px solid #a0a0a0;font:inherit}.mcbg{max-height:160px;overflow:auto}.mcbg .it.no{opacity:.35}.mcbg .it.st{outline:1px dashed #c90}.mcg{display:grid;grid-template-columns:repeat(2,44px);gap:3px}#vxPanel .mcar{font-size:22px;color:#8b8b8b}#vxPanel .mcm,#vxPanel .mch{grid-template-columns:repeat(9,38px)!important;min-width:0}#vxPanel .mcm .it,#vxPanel .mch .it{width:38px;height:38px}#vxPanel .mcm .it img,#vxPanel .mch .it img{width:28px;height:28px}#vxPanel .mch{margin-top:8px}#vxPanel .g{display:grid;grid-template-columns:repeat(auto-fill,44px);gap:3px;min-width:260px}#vxPanel .ttab{align-self:center;font-size:14px;color:#404040}#vxPanel .mcm{max-height:172px;overflow-y:auto}'+
  '#vxPanel .w.land{max-height:96vh;--s:clamp(22px,calc((96vh - 96px)/5.4),38px);padding:8px}#vxPanel .w.port{--s:clamp(24px,calc((94vw - 52px)/9.4),38px)}#vxPanel .port .mcbo{flex-wrap:wrap!important}#vxPanel .port .mcbo .mcbook{order:5;flex:1 1 100%}#vxPanel .port .mcbg{max-height:130px;grid-template-columns:repeat(auto-fill,var(--s))}#vxPanel .port .cg9{grid-template-columns:repeat(9,var(--s))!important}#vxPanel .port .mcm{max-height:calc(var(--s)*4 + 15px)}#vxPanel .land .tabs{margin-bottom:4px}#vxPanel .land .mcl{display:flex;gap:12px;align-items:flex-start}#vxPanel .land .mci{margin-bottom:0}'+
  '#vxPanel .vs .it{width:var(--s);height:var(--s)}#vxPanel .vs .it img{width:calc(var(--s)*.72);height:calc(var(--s)*.72)}#vxPanel .vs .mcm,#vxPanel .vs .mch{grid-template-columns:repeat(9,var(--s))!important}#vxPanel .vs .mcm .it,#vxPanel .vs .mch .it{width:var(--s);height:var(--s)}#vxPanel .vs .mcm .it img,#vxPanel .vs .mch .it img{width:calc(var(--s)*.72);height:calc(var(--s)*.72)}'+
  '#vxPanel .land .mcm{max-height:calc(var(--s)*3 + 12px)}#vxPanel .land .mcs{width:calc(var(--s)*2);height:calc(var(--s)*4 + 9px)}#vxPanel .vs .mcg{grid-template-columns:repeat(2,var(--s))}#vxPanel .vs .mcg.mcg3{grid-template-columns:repeat(3,var(--s))}#vxPanel .land .mcbook{flex:0 1 210px;min-width:150px}#vxPanel .land .mcbg{max-height:calc(96vh - 150px)}#vxPanel .land .mcbg{min-width:0;grid-template-columns:repeat(auto-fill,var(--s))}'+
  '#vxPanel .land .cg9{grid-template-columns:repeat(9,var(--s))!important;max-height:max(70px,calc(96vh - 240px))}#vxPanel .vs .cg9 .it{width:var(--s);height:var(--s)}#vxPanel .land .ctabs button{height:32px}#vxPanel .land .ctabs button.on{height:36px}#vxPanel .land .cq{padding:3px 6px;margin-bottom:4px}#vxPanel .land .mch{margin-top:4px}'+
  '#vxPanel .it{width:44px;height:44px;background:#8b8b8b;border:2px solid #373737;border-right-color:#fff;border-bottom-color:#fff;position:relative;display:flex;align-items:center;justify-content:center;color:#fff}#vxPanel .it img{width:32px;height:32px;image-rendering:pixelated}#vxPanel .it.no{opacity:.35}#vxPanel .it.sel{outline:2px solid #ff0}'+
  '#vxPanel .tabs{display:flex;gap:4px;margin-bottom:8px}#vxPanel .tabs button,#vxPanel .row button{padding:6px 10px;background:#8b8b8b;color:#fff;border:2px solid #373737;font-weight:700}#vxPanel .tabs button.on{background:#555}#vxPanel .row{display:flex;gap:6px;margin-top:10px;flex-wrap:wrap}'+
  '#vxVig{position:absolute;inset:0;pointer-events:none;background:radial-gradient(ellipse at center,rgba(0,0,0,0) 58%,rgba(0,0,0,.38) 100%)}#vxPanel .rc{display:flex;align-items:center;gap:6px;margin-top:8px;font-size:12px}#vxPanel .rc img{width:22px;height:22px;image-rendering:pixelated}</style>'+
  '<div id="vxVig"></div><div class="x"></div><div id="vxGoal"></div><div id="vxName"></div><div id="vxStats"></div><div id="vxBar" data-nojoy="1"></div>'+
  '<div id="vxPause" data-nojoy="1"><i></i><i></i></div><div id="vxIA" data-nojoy="1"><svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M14.5 3.5l6 0 0 6-10 10-3-3z"/><path d="M5 14l5 5M4 20l2.5-2.5"/></svg></div><div id="vxIR" data-nojoy="1"><svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M20 12a8 8 0 1 1-3-6.2"/><path d="M17 2.5v4h-4"/></svg></div><div id="vxIB" data-nojoy="1"><svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="square"><path d="M6 3c7 2 7 16 0 18"/><path d="M6 3v18"/><path d="M4 12h16M17 9l3 3-3 3"/></svg></div><div id="vxIso" data-nojoy="1"><svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"><path d="M12 3l8 4.5v9L12 21l-8-4.5v-9z"/><path d="M4 7.5l8 4.5 8-4.5M12 12v9"/></svg></div><div id="vxMore" data-nojoy="1"><i></i><i></i><i></i></div><div id="vxAdv"></div><div id="vxTools" data-nojoy="1" style="display:none"><button data-p="inv"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/></svg></button>'+
  '<button data-p="set"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2"/></svg></button><button data-p="craft"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 4l6 6-3 3-6-6zM11 7l-8 8 3 3 8-8"/></svg></button></div><div id="vxPanel" data-nojoy="1"></div>';
  $("gameScreen").appendChild(h);document.body.classList.add("vxon");this.hud=h;this.vig=h.querySelector("#vxVig");this.applyFx();
  h.querySelector("#vxTools").addEventListener("click",e=>{const b=e.target.closest("button");if(b)this.openPanel(b.dataset.p)});
  h.classList.toggle("vxiso",this.viewMode()===3);for(const[id,fn]of[["#vxIA",()=>this.isoStrike()],["#vxIR",()=>this.isoRoll()],["#vxIB",()=>this.isoShoot()]]){const b=h.querySelector(id);b.addEventListener("pointerdown",e=>{e.stopPropagation();e.preventDefault();fn()})}{const el=h.querySelector("#vxIso");el.classList.toggle("on",this.viewMode()===3);el.addEventListener("pointerdown",e=>e.stopPropagation());el.addEventListener("click",e=>{e.stopPropagation();this.setView(this.viewMode()===3?0:3)})}for(const[id,k]of[["#vxPause","menu"],["#vxMore","inv"]]){const el=h.querySelector(id);el.addEventListener("pointerdown",e=>e.stopPropagation());el.addEventListener("click",e=>{e.stopPropagation();this.openPanel(k)})}
  h.querySelector("#vxBar").addEventListener("pointerdown",e=>{const s=e.target.closest(".s");if(s){e.stopPropagation();this.sel=+s.dataset.i;this.refreshHand();this.drawHud()}});
  h.querySelector("#vxPanel").addEventListener("pointerdown",e=>e.stopPropagation())},
 /* thirst droplets: their own 9x9 pixel drop (full, half, empty), never the breath bubble */
 dropIcons(){if(this._drops)return this._drops;const M=["....o....","...oBo...","...oBo...","..oBBBo..",".oBBWBBo.",".oBWBBBo.",".oBBBBdo.","..oBBdo..","...ooo..."];
  const mk=q=>{const c=document.createElement("canvas");c.width=c.height=9;const x=c.getContext("2d");for(let y=0;y<9;y++)for(let xx=0;xx<9;xx++){const ch=M[y][xx];if(ch===".")continue;
   const full=q===2||(q===1&&xx<5);x.fillStyle=ch==="o"?"#0b1a3a":!full?"#2a2f3a":ch==="W"?"#d8f2ff":ch==="d"?"#1d4fc4":"#3c8cff";x.fillRect(xx,y,1,1)}return c.toDataURL()};
  return this._drops=[mk(0),mk(1),mk(2)]},
 drawHud(){if(!this.hud)return;const bar=this.hud.querySelector("#vxBar"),k=Math.round(clamp(innerWidth/440,1.5,2.5)*2)/2,st=this.hud.querySelector("#vxStats");let s="";
  bar.style.width=182*k+"px";bar.style.height=22*k+"px";bar.style.backgroundSize=256*k+"px "+256*k+"px";
  for(let i=0;i<9;i++){const id=this.hot[i],on=i===this.sel;s+='<div class="s" data-i="'+i+'" style="left:'+(on?-1:3)*k+'px;width:'+20*k+'px;'+(on?'left:'+(i*20-1)*k+'px;top:'+-1*k+'px;width:'+24*k+'px;height:'+24*k+'px;background:url(gui/widgets.png) 0 '+-22*k+'px/'+256*k+'px '+256*k+'px no-repeat;':'left:'+(i*20+1)*k+'px;')+'">'+(id?'<img src="'+this.icon3(id)+'" style="left:'+(on?4:2)*k+'px;top:'+(on?4:3)*k+'px;width:'+16*k+'px;height:'+16*k+'px"><b>'+(this.creative&&this.B[id]?"":(this.inv[id]||0)>1?this.inv[id]:"")+'</b>':"")+'</div>'}
  bar.innerHTML=s;{const mo=this.hud.querySelector("#vxMore");mo.style.width=mo.style.height=22*k+"px";mo.style.left="calc(50% + "+(91*k+2)+"px)";mo.style.backgroundSize=256*k+"px "+256*k+"px";mo.style.backgroundPosition=-160*k+"px 0"}
  if(this.pl&&!this.creative){const hp=Math.max(0,Math.ceil(this.pl.hp)),fd=Math.max(0,Math.ceil(this.pl.food)),sp=(x,y,w,xx,yy)=>'<i style="left:'+xx*k+'px;top:'+yy*k+'px;width:'+w*k+'px;height:'+w*k+'px;background-size:'+256*k+'px '+256*k+'px;background-position:'+-x*k+'px '+-y*k+'px"></i>';let h="";
   const sh=this.pl.hp<=6?Math.round(Math.random()*k):0;
   const pz=this.eff&&this.eff.ps>0?36:0,wt=Math.max(0,Math.ceil(this.pl.water??20));
   for(let i=0;i<10;i++){h+=sp(16,0,9,i*8,0+(i%3===0?sh/k:0));if(hp>=i*2+2)h+=sp(52+pz,0,9,i*8,0);else if(hp>=i*2+1)h+=sp(61+pz,0,9,i*8,0);
    {const wx=182-9-i*8,dr=this.dropIcons(),q=wt>=i*2+2?2:wt>=i*2+1?1:0;h+='<i style="left:'+wx*k+'px;top:'+-10*k+'px;width:'+9*k+'px;height:'+9*k+'px;background:url('+dr[q]+') 0 0/100% 100% no-repeat;image-rendering:pixelated"></i>'}
    const fx=182-9-i*8;h+=sp(16,27,9,fx,0);if(fd>=i*2+2)h+=sp(52,27,9,fx,0);else if(fd>=i*2+1)h+=sp(61,27,9,fx,0)}
   const ap=this.armorPts();if(ap>0)for(let i=0;i<10;i++)h+=sp(ap>=i*2+2?34:ap>=i*2+1?25:16,9,9,i*8,-10);
   if(this.pl.air<10)for(let i=0;i<10;i++)h+=sp(i<Math.ceil(this.pl.air)?16:25,18,9,i*8,ap>0?-20:-10);
   if(this.eff){let ex=0;for(const[k2,c]of[["sp","💨"],["ps","🤢"],["rg","💗"]])if(this.eff[k2]>0){h+='<b style="position:absolute;left:'+(ex*14)*k+'px;top:'+-22*k+'px;font-size:'+9*k+'px">'+c+'</b>';ex++}}
   st.style.width=182*k+"px";st.style.height=10*k+"px";st.style.bottom=(4+22*k+3)+"px";st.innerHTML=h}else st.innerHTML="";
  const g=this.GOALS[this.goal];this.hud.querySelector("#vxGoal").textContent=g?("◆ "+g[0]+"  "+this.clock()):this.clock();
  const n=this.hud.querySelector("#vxName");n.textContent=this.held()?this.nameOf(this.held()):"";n.style.opacity=1;clearTimeout(this._nt);this._nt=setTimeout(()=>{n.style.opacity=0},1500)},
 openPanel(kind,at){this.menu=kind;this.menuAt=at||(this.pl?this.near():{});const p=this.hud.querySelector("#vxPanel");p.classList.add("on");this.renderPanel()},
 closePanel(){if(this._chf){const c=this._chf;this._chf=null;c.open=0;this.reFurn(c);this.sfx("wood",.4,.12)}this.cgBack();this.menu=null;const p=this.hud.querySelector("#vxPanel");p.classList.remove("on","ttl");this.hud.classList.remove("ttl");if(this.hand)this.hand.visible=true},
 near(){const r={};const px=Math.floor(this.pl.x),py=Math.floor(this.pl.y),pz=Math.floor(this.pl.z);for(let x=-3;x<=3;x++)for(let y=-3;y<=2;y++)for(let z=-3;z<=3;z++){const t=this.get(px+x,py+y,pz+z);if(t===22)r[22]=1;else if(t===228||t===229)r[t]=1;else if(t===192){r[22]=1;r[192]=1}else if(t&&this.B[t]&&this.B[t].craft)r[21]=1}return r},
 canCraft(r){if(r.at&&!this.menuAt[r.at]&&!this.creative)return false;for(const k in r.i){if(k==="fuel"){if(!this.has(101)&&!this.has(4)&&!this.has(6))return false}else if((this.inv[k]||0)<r.i[k])return false}return true},
 matOf(t){if([4,6,21,23,39,40].includes(t))return"wood";if([9,14,41].includes(t))return"sand";if([1,2,5,8,30,31,38,11].includes(t))return"grass";if(t===46)return"snow";if(t===19)return"glass";return"stone"},
 /* block sounds: filtered noise shaped like the material */
 sfx(mat,vol,dur){const AC=window.__AC;if(!AC||!this.optGet().snd)return;try{if(AC.state==="suspended")AC.resume();
  if(!this._nb){const n=AC.sampleRate,b=AC.createBuffer(1,n,n),d=b.getChannelData(0);for(let i=0;i<n;i++)d[i]=Math.random()*2-1;this._nb=b}
  const t=AC.currentTime,src=AC.createBufferSource(),f=AC.createBiquadFilter(),g=AC.createGain();src.buffer=this._nb;src.playbackRate.value=.8+Math.random()*.4;
  const M={stone:["bandpass",1500,4,.5],wood:["bandpass",520,3,.55],sand:["highpass",2600,.7,.25],grass:["lowpass",1100,.8,.4],snow:["lowpass",1800,.6,.3],glass:["highpass",3800,2,.35]}[mat]||["bandpass",1200,2,.4];
  f.type=M[0];f.frequency.value=M[1]*(.85+Math.random()*.3);f.Q.value=M[2];g.gain.setValueAtTime(M[3]*vol,t);g.gain.exponentialRampToValueAtTime(.001,t+dur);
  src.connect(f);f.connect(g);g.connect(AC.destination);src.start(t,Math.random()*.5);src.stop(t+dur+.02);
  if(mat==="wood"||mat==="stone"){const o=AC.createOscillator(),g2=AC.createGain();o.type="triangle";o.frequency.setValueAtTime(mat==="wood"?180:120,t);o.frequency.exponentialRampToValueAtTime(60,t+dur*.6);g2.gain.setValueAtTime(.12*vol,t);g2.gain.exponentialRampToValueAtTime(.001,t+dur*.6);o.connect(g2);g2.connect(AC.destination);o.start(t);o.stop(t+dur)}}catch(e){}},
 /* ambience: now and then a far-off, uneasy sound; deeper and stranger underground and at night */
 ambTick(dt){const o=this.optGet(),AC=window.__AC;if(!o.amb||!AC||this.menu)return;this._ambT=this._ambT==null?rand(15,30):this._ambT-dt;if(this._ambT>0)return;
  const P=this.pl,under=P.y<this.top(Math.floor(P.x),Math.floor(P.z))-3,night=Math.sin(this.time/this.DAYLEN*Math.PI*2)<0;this._ambT=under?rand(14,35):night?rand(25,55):rand(45,110);
  try{const t=AC.currentTime,out=AC.createGain(),dl=AC.createDelay(2),fb=AC.createGain();out.gain.value=.5;dl.delayTime.value=.37;fb.gain.value=under?.55:.35;out.connect(AC.destination);out.connect(dl);dl.connect(fb);fb.connect(dl);dl.connect(AC.destination);
   const kind=under?pick(["drone","knock","drone","whisper"]):night?pick(["chime","drone","knock"]):pick(["chime","wind"]);
   const osc=(type,f0,f1,a,d,v)=>{const x=AC.createOscillator(),g=AC.createGain();x.type=type;x.frequency.setValueAtTime(f0,t+a);x.frequency.linearRampToValueAtTime(f1,t+a+d);g.gain.setValueAtTime(.0001,t+a);g.gain.linearRampToValueAtTime(v,t+a+d*.4);g.gain.linearRampToValueAtTime(.0001,t+a+d);x.connect(g);g.connect(out);x.start(t+a);x.stop(t+a+d+.05)};
   const nz=(a,d,ft,ff,v)=>{if(!this._nb)this.sfx("stone",0,.01);const sr=AC.createBufferSource(),f=AC.createBiquadFilter(),g=AC.createGain();sr.buffer=this._nb;sr.loop=true;f.type=ft;f.frequency.value=ff;g.gain.setValueAtTime(.0001,t+a);g.gain.linearRampToValueAtTime(v,t+a+d*.5);g.gain.linearRampToValueAtTime(.0001,t+a+d);sr.connect(f);f.connect(g);g.connect(out);sr.start(t+a);sr.stop(t+a+d+.05)};
   if(kind==="drone"){const b=rand(42,62);osc("sine",b,b*.94,0,7,.16);osc("sine",b*1.5,b*1.41,.5,6.5,.06);osc("triangle",b*2.01,b*1.89,1,5,.03);nz(0,7,"lowpass",220,.05)}
   else if(kind==="knock"){for(let i=0;i<3;i++){const a=i*.45+Math.random()*.1;nz(a,.18,"lowpass",260,.35);osc("sine",90,50,a,.2,.12)}}
   else if(kind==="whisper"){nz(0,3,"bandpass",2400,.05);nz(.6,2.4,"bandpass",1700,.04)}
   else if(kind==="wind"){nz(0,6,"lowpass",500,.07)}
   else{const sc=[0,3,7,10,6,1],r=rand(300,420);for(let i=0;i<4;i++){const n=sc[(Math.random()*sc.length)|0];osc("triangle",r*Math.pow(2,n/12),r*Math.pow(2,n/12)*.995,i*.7,1.6,.045)}}}catch(e){}},
 optGet(){if(!this.opt){let o={};try{o=JSON.parse(localStorage.getItem("vxOpt")||"{}")}catch(e){}if(!o.av){o.arm=1;o.av=1}this.opt=Object.assign({fov:85,snd:1,amb:1,sens:1,shd:1,arm:1,btn:0,rt:1,lk:1,gh:1},o)}return this.opt},
 optSave(){try{localStorage.setItem("vxOpt",JSON.stringify(this.opt))}catch(e){}},
 optApply(){const o=this.optGet();if(this.camera){this.camera.fov=o.fov;this.camera.updateProjectionMatrix()}this.shaderApply()},
 /* "shaders": richer colour grading on the canvas and a soft vignette, tinted by the dimension (hot red in the Nether, violet in the End) */
 shaderApply(){const o=this.optGet(),c=this.renderer&&this.renderer.domElement;if(!c)return;const d=this.dim||"o";
  c.style.filter=o.shd?(d==="n"?"saturate(1.3) contrast(1.12) brightness(1.04)":d==="e"?"saturate(1.2) contrast(1.15)":d==="a"?"saturate(1.15) brightness(1.05)":d==="t"?"saturate(1.25) contrast(1.1) hue-rotate(-6deg)":"saturate(1.22) contrast(1.08)"):"";
  let v=document.getElementById("vxVig");if(!v){v=document.createElement("div");v.id="vxVig";v.style.cssText="position:absolute;inset:0;pointer-events:none;z-index:1";cv3d.appendChild(v)}
  v.style.background=o.shd?"radial-gradient(ellipse at center,transparent 55%,"+(d==="n"?"rgba(120,20,0,.45)":d==="e"?"rgba(40,0,60,.5)":"rgba(0,0,0,.38)")+" 100%)":"none"},
 /* the game menu, as in the original: back to the game, inventory, crafting, advancements, statistics, options, save and quit */
 renderMenu(p,T){const b=(k,t,c)=>'<button class="mb'+(c?" full":"")+'" data-m="'+k+'">'+t+'</button>';
  p.innerHTML='<div class="mm"><h2>'+T("Game Menu","Oyun Menüsü")+'</h2>'+b("x",T("Back to Game","Oyuna Dön"),1)+
   '<div class="r">'+b("inv",T("Inventory","Envanter"))+b("craft",T("Crafting","Üretim"))+'</div>'+
   '<div class="r">'+b("adv",T("Advancements","Başarımlar"))+b("stats",T("Statistics","İstatistikler"))+'</div>'+
   '<div class="r">'+b("set",T("Options...","Ayarlar..."))+b("cr",this.creative?T("Survival","Hayatta Kalma"):T("Creative","Yaratıcı"))+'</div>'+
   b("worlds",T("Worlds...","Dünyalar..."),1)+b("quit",T("Save and Quit to Title","Kaydet ve Çık"),1)+'</div>';
  p.onclick=e=>{const k=e.target.closest("[data-m]")?.dataset.m;if(!k)return;beep(600,600,.03,"square",.03);
   if(k==="x")this.closePanel();else if(k==="quit"){this.save();this.openPanel("title")}else if(k==="cr"){this.creative=!this.creative;this.drawHud();this.renderMenu(p,T)}
   else{this.menu=k;this.renderPanel()}}},
 renderAdv(p,T){const n=this.ADV.filter(a=>this.adv&&this.adv[a[0]]).length;
  p.innerHTML='<div class="w"><h3>'+T("Advancements","Başarımlar")+' · '+n+'/'+this.ADV.length+'<button data-m="menu">✕</button></h3><div class="adv">'+
   this.ADV.map(a=>{const on=this.adv&&this.adv[a[0]];return'<div class="'+(on?"":"no")+'"><img src="'+this.icon3(a[3])+'"><span>'+a[1]+'<small>'+a[2]+'</small></span></div>'}).join("")+'</div></div>';
  p.onclick=e=>{if(e.target.closest("[data-m]")){this.menu="menu";this.renderPanel()}}},
 renderStats(p,T){const st=this.st||{},f=v=>Math.round(v||0).toLocaleString(),tm=v=>{v=Math.round(v||0);const h=v/3600|0,m=(v%3600)/60|0;return(h?h+"h ":"")+m+"m"};
  const rows=[[T("Time played","Oynama süresi"),tm(st.time)],[T("Distance walked","Yürünen mesafe"),(st.walked>=1000?(st.walked/1000).toFixed(2)+" km":f(st.walked)+" m")],[T("Blocks mined","Kırılan blok"),f(st.mined)],
   [T("Blocks placed","Konan blok"),f(st.placed)],[T("Items crafted","Üretilen eşya"),f(st.crafted)],[T("Monsters killed","Yenilen canavar"),f(st.kills)],[T("Animals hunted","Avlanan hayvan"),f(st.hunted)],
   [T("Food eaten","Yenen yemek"),f(st.eaten)],[T("Drinks","İçecek"),f(st.drunk)],[T("Nights slept","Uyunan gece"),f(st.slept)],[T("Deaths","Ölüm"),f(st.deaths)],[T("Advancements","Başarımlar"),Object.keys(this.adv||{}).length+"/"+this.ADV.length]];
  p.innerHTML='<div class="w"><h3>'+T("Statistics","İstatistikler")+'<button data-m="menu">✕</button></h3><div class="sts">'+rows.map(r=>'<span>'+r[0]+'</span><b>'+r[1]+'</b>').join("")+'</div></div>';
  p.onclick=e=>{if(e.target.closest("[data-m]")){this.menu="menu";this.renderPanel()}}},
 renderSet(p,T){const o=this.optGet(),B=(k,on,a,b)=>'<label>'+a+'<button data-o="'+k+'" class="'+(on?"on":"")+'">'+(on?T("On","Açık"):T("Off","Kapalı"))+'</button></label>';
  p.innerHTML='<div class="w"><h3>'+T("Settings","Ayarlar")+'<button data-o="x">✕</button></h3><div class="set">'+
   '<label>'+T("Field of view","Görüş alanı")+' <b id="vxFovV">'+o.fov+'</b><input type="range" min="60" max="110" value="'+o.fov+'" data-r="fov"></label>'+'<label>'+T("Isometric distance","İzometrik uzaklık")+' <b id="vxIzV">'+(o.iz||10)+'</b><input type="range" min="5" max="24" value="'+(o.iz||10)+'" data-r="iz"></label>'+
   '<label>'+T("Look speed","Bakış hızı")+' <b id="vxSensV">'+o.sens.toFixed(1)+'</b><input type="range" min="0.4" max="2.5" step="0.1" value="'+o.sens+'" data-r="sens"></label>'+
   B("fx",this.fx,T("Shadows and light","Gölge ve ışık"))+B("shd",o.shd,T("Shaders","Shader"))+B("rt",o.rt,T("Ray tracing","Işın izleme"))+B("snd",o.snd,T("Sounds","Sesler"))+B("amb",o.amb,T("Ambience","Ortam sesleri"))+B("arm",o.arm,T("Arm with items","Eşyayla kol"))+B("btn",o.btn,T("Buttons","Tuşlar"))+B("lk",o.lk,T("Block info","Blok bilgisi"))+B("gh",o.gh,T("Placement preview","Yerleştirme önizlemesi"))+
   '<label>'+T("Camera","Kamera")+'<button data-o="view" class="on">'+[T("First person","Birinci şahıs"),T("Behind","Arkadan"),T("Front","Önden"),T("Isometric","İzometrik")][this.viewMode()]+'</button></label>'+'<label>'+T("Textures","Dokular")+'<button data-o="tex" class="on">'+({classic:T("Classic","Klasik"),modern:T("Modern","Modern"),pack:T("My pack","Paketim")}[this.texMode()])+'</button></label>'+
   '<label>'+T("Texture pack","Doku paketi")+'<button data-o="texpick">📦 .zip</button><input type="file" accept=".zip,application/zip" id="vxPackIn" style="display:none"></label>'+
   '<label>'+T("Player skin","Oyuncu görünümü")+'<span><button data-o="skinpick">🧍 .png</button>'+(localStorage.getItem("vxSkin")?'<button data-o="skinreset">↺</button>':'')+'</span><input type="file" accept="image/png" id="vxSkinIn" style="display:none"></label></div></div>';
  /* a player skin (the usual 64x64 or old 64x32 skin file): it dresses the body seen in the other views and the hand */
  {const si=p.querySelector("#vxSkinIn");if(si)si.onchange=()=>{const f=si.files&&si.files[0];if(!f)return;const r=new FileReader();r.onload=()=>{const im=new Image();im.onload=()=>{if(im.width!==64||(im.height!==64&&im.height!==32)){toast(T("A skin is 64×64","Görünüm 64×64 olmalı"));return}
   const c=document.createElement("canvas");c.width=64;c.height=64;const x=c.getContext("2d");x.drawImage(im,0,0);if(im.height===32){/* old skins: the left arm and leg are the right ones mirrored */x.save();x.scale(-1,1);x.drawImage(im,0,16,16,16,-32,48,16,16);x.drawImage(im,40,16,16,16,-48,48,16,16);x.restore()}
   try{localStorage.setItem("vxSkin",c.toDataURL())}catch(e){}this.skinApply();toast("✓");this.renderSet(p,T)};im.src=r.result};r.readAsDataURL(f)}}
  {const fi=p.querySelector("#vxPackIn");if(fi)fi.onchange=async()=>{const f=fi.files&&fi.files[0];if(!f)return;try{const n=await this.packLoad(f);toast("✓ "+n)}catch(er){toast(T("No block textures in this zip","Bu zip'te blok dokusu yok"))}this.renderSet(p,T)}}
  p.oninput=e=>{const r=e.target.dataset.r;if(!r)return;o[r]=+e.target.value;if(r==="fov"){p.querySelector("#vxFovV").textContent=o.fov;this.optApply()}else if(r==="iz")p.querySelector("#vxIzV").textContent=o.iz;else p.querySelector("#vxSensV").textContent=o.sens.toFixed(1);this.optSave()};
  p.onclick=e=>{const b=e.target.closest("[data-o]");if(!b)return;const k=b.dataset.o;if(k==="x"){this.closePanel();return}
   if(k==="texpick"){p.querySelector("#vxPackIn")?.click();return}
   if(k==="skinpick"){p.querySelector("#vxSkinIn")?.click();return}
   if(k==="skinreset"){localStorage.removeItem("vxSkin");this.skinApply();this.renderSet(p,T);return}
   if(k==="view"){this.setView((this.viewMode()+1)%4);this.renderSet(p,T);return}
   if(k==="tex"){const L=["modern","classic"].concat(localStorage.getItem("vxPackAtlas")?["pack"]:[]),m=this.texMode();localStorage.setItem("vxTexMode",L[(L.indexOf(m)+1)%L.length]);this.packApply();this.renderSet(p,T);return}
   if(k==="fx"){this.fx=!this.fx;localStorage.setItem("vxFx",this.fx?"1":"0");this.applyFx()}else{o[k]=o[k]?0:1;this.optSave();if(k==="shd")this.shaderApply();if(k==="arm")this.refreshHand();if(k==="btn")this.btnApply&&this.btnApply();if(k==="rt"||k==="shd")for(const kk of Object.keys(this.chunks)){const[a,b]=kk.split(",").map(Number);this.buildChunk(a,b)}}this.renderSet(p,T)}},
 /* a re-render (a setting switched, an item moved) keeps every list where it was scrolled; it jumped to the top before */
 /* a search box that keeps the keyboard's word suggestions: the list under it is drawn again on every letter, but the box itself stays the same element (drawing the whole panel again ended the keyboard's word each time, so no suggestions showed) */
 liveIn(el,sel,key){el.oninput=()=>{const p=this.hud.querySelector("#vxPanel");if(!p||!p.contains(el))return;this[key]=el.value;const tmp=document.createElement("div");tmp.className=p.className;this._rpTarget=tmp;try{this._renderPanel()}finally{this._rpTarget=null}
  const has=c=>c.nodeType===1&&(c.matches(sel)||c.querySelector(sel)),sync=(L,F)=>{if(L!==p)for(const a of[...F.attributes])if(L.getAttribute(a.name)!==a.value)L.setAttribute(a.name,a.value);const fk=[...F.childNodes],lk=[...L.childNodes],fi=fk.findIndex(has),li=lk.findIndex(has);if(fi<0||li<0){L.replaceChildren(...fk);return}
   const keep=lk[li];lk.forEach((c,i)=>{if(i!==li)c.remove()});keep.before(...fk.slice(0,fi));keep.after(...fk.slice(fi+1));if(!keep.matches(sel))sync(keep,fk[fi])};
  sync(p,tmp);p.onclick=tmp.onclick;if(document.activeElement!==el)el.focus()}},
 renderPanel(){const p=this.hud.querySelector("#vxPanel"),S=".w,.cg9,.mcm,.mcbg,.set",keep=p&&this._rpMenu===this.menu?[...p.querySelectorAll(S)].map(e=>e.scrollTop):null;this._rpMenu=this.menu;
  this._renderPanel();if(keep&&p)p.querySelectorAll(S).forEach((e,i)=>{if(keep[i])e.scrollTop=keep[i]})},
 _renderPanel(){const p=this._rpTarget||this.hud.querySelector("#vxPanel"),T=(e,t)=>typeof tr==="function"?tr(e,t):e;const TT=["title","worlds","nw"].includes(this.menu)&&this._inTitle;p.classList.toggle("menu",this.menu==="menu"&&!TT);p.classList.toggle("ttl",!!TT);this.hud.classList.toggle("ttl",!!TT);if(this.hand)this.hand.visible=!TT;p.onclick=null;p.oninput=null;
  if(this.menu==="title"){this._inTitle=true;this.hud.classList.add("ttl");p.classList.add("ttl");if(this.hand)this.hand.visible=false;this.renderTitle(p,T);return}if(this.menu==="nw"){if(!this._inTitle)p.classList.add("menu");this.renderNew(p,T);return}if(this.menu==="bp"){this.renderBp(p,T);return}if(this.menu==="store"){this.renderStore(p,T);return}if(this.menu==="trade"){this.renderTrade(p,T);return}if(this.menu==="emc"){this.renderEmc(p,T);return}if(this.menu==="way"){this.renderWay(p,T);return}if(this.menu==="menu"){this._inTitle=false;this.renderMenu(p,T);return}if(this.menu==="adv"){this.renderAdv(p,T);return}if(this.menu==="stats"){this.renderStats(p,T);return}if(this.menu==="set"){this.renderSet(p,T);return}if(this.menu==="worlds"){if(!this._inTitle)p.classList.add("menu");this.renderWorlds(p,T);return}const LAND=innerWidth>innerHeight;let h='<div class="w vs'+(LAND?' land':' port')+'"><div class="tabs"><b class="ttab">'+(this.menu==="craft"?T("Crafting","Üretim"):T("Inventory","Envanter"))+'</b><button data-t="x" style="margin-left:auto">✕</button></div>';
  if(this.menu==="inv"&&!this.creative){p.innerHTML=h+this.mcInv(T)+'</div>';this.mcInvClick(p,T);const bq=p.querySelector(".bq");if(bq)this.liveIn(bq,".bq","_bq");return}
  if(this.menu==="craft"){p.innerHTML=h+this.mcCraft(T)+'</div>';this.mcInvClick(p,T);const bq=p.querySelector(".bq");if(bq)this.liveIn(bq,".bq","_bq");return}
  if(this.menu==="inv"&&this.creative){const all=Object.keys(this.B).map(Number).filter(i=>i!==13&&i!==10&&i!==37&&!this.B[i].open&&this.B[i].door!=="hi"&&this.B[i].grow==null&&!this.B[i].extra&&!(this.modHide&&this.modHide[i])).concat(Object.keys(this.I).map(Number)),tab=this._ctab||"b",q=(this._cq||"").toLowerCase();
   const cat=i=>{if(i>=1300&&i<1450)return"m";const b=this.B[i];if(b)return b.cross||b.light||b.door||b.store||b.craft||b.portal?"d":"b";if(this.FURN[i])return"d";if(this.FOOD[i]||this.USE[i])return"f";if(this.ARM[i]||(i>=120&&i<=123)||(i>=430&&i<=438))return"c";return"t"};
   const ids=q?all.filter(i=>this.nameOf(i).toLowerCase().includes(q)):all.filter(i=>cat(i)===tab),TB=[["b",1],["d",604],["f",106],["t",110],["c",122],["m",1302],["s",644]];
   h+='<div class="ctabs">'+TB.map(([k,ic])=>'<button data-ct="'+k+'" class="'+(tab===k&&!q||k==="s"&&q?"on":"")+'"><img src="'+this.icon3(ic)+'"></button>').join("")+'</div><input class="cq" placeholder="'+T("Search items","Eşya ara")+'" value="'+(this._cq||"")+'">';
   h+='<div class="g cg9">'+ids.map(id=>'<div class="it'+(this.hot[this.sel]===id?" sel":"")+'" data-id="'+id+'" title="'+this.nameOf(id)+'"><img src="'+this.icon3(id)+'"></div>').join("")+'</div><div class="g mch">'+this.hot.map((id,i)=>'<div class="it'+(i===this.sel?" sel":"")+'" data-hs="'+i+'">'+(id?'<img src="'+this.icon3(id)+'">':'')+'</div>').join("")+'</div>';
   h+='<div class="row"><button data-t="creative">'+T("Survival","Hayatta kalma")+'</button><button data-t="new">'+T("New world","Yeni dünya")+'</button></div>'}
  else if(this.menu==="inv"){const ids=this.creative?Object.keys(this.B).map(Number).filter(i=>i!==13&&i!==10&&i!==37&&!this.B[i].open&&this.B[i].door!=="hi").concat(Object.keys(this.I).map(Number)):Object.keys(this.inv).map(Number);
   h+='<div class="g">'+ids.map(id=>'<div class="it'+(this.hot[this.sel]===id?" sel":"")+'" data-id="'+id+'" title="'+this.nameOf(id)+'"><img src="'+this.icon3(id)+'"><b>'+(this.creative?"":this.inv[id]>1?this.inv[id]:"")+'</b></div>').join("")+'</div>';
   h+='<div class="row"><button data-t="creative">'+(this.creative?T("Survival","Hayatta kalma"):T("Creative","Yaratıcı"))+'</button><button data-t="new">'+T("New world","Yeni dünya")+'</button>'+(this.bpSize()?'<button data-t="bp">'+T("Backpack","Sırt çantası")+'</button>':'')+'</div>'}
  else{h+='<div class="g">';for(let i=0;i<this.RECIPES.length;i++){const r=this.RECIPES[i];const ok=this.canCraft(r);h+='<div class="it'+(ok?"":" no")+'" data-r="'+i+'" title="'+this.nameOf(r.o)+'"><img src="'+this.icon3(r.o)+'"><b>'+(r.n>1?r.n:"")+'</b></div>'}h+='</div>';
   const r=this.RECIPES[this._ri||0];if(r){h+='<div class="rc"><b>'+this.nameOf(r.o)+'</b> ← '+Object.keys(r.i).map(k=>k==="fuel"?'<img src="'+this.icon3(101)+'">×1':'<img src="'+this.icon3(+k)+'">×'+r.i[k]).join(" ")+(r.at?' · <img src="'+this.icon3(r.at)+'">':"")+'</div>'}}
  p.innerHTML=h+'</div>';
  const cq=p.querySelector(".cq");if(cq){this.liveIn(cq,".cq","_cq")}
  p.onclick=e=>{const ct=e.target.closest("[data-ct]"),hs=e.target.closest("[data-hs]");if(ct){this._ctab=ct.dataset.ct==="s"?this._ctab:ct.dataset.ct;if(ct.dataset.ct!=="s")this._cq="";this.renderPanel();if(ct.dataset.ct==="s")p.querySelector(".cq")?.focus();return}if(hs){this.sel=+hs.dataset.hs;this.drawHud();this.refreshHand();this.renderPanel();return}
   const t=e.target.closest("[data-t]"),it=e.target.closest("[data-id]"),rc=e.target.closest("[data-r]");
   if(t){const v=t.dataset.t;if(v==="x")this.closePanel();else if(v==="creative"){this.creative=!this.creative;this.renderPanel();this.drawHud()}else if(v==="new"){this.menu="worlds";this.renderPanel()}else{this.menu=v;this.renderPanel()}return}
   if(it){const id=+it.dataset.id;if(this.creative&&!this.inv[id])this.inv[id]=this.B[id]?1:1;const e2=this.hot.indexOf(id);if(e2>=0)this.hot[e2]=this.hot[this.sel];this.hot[this.sel]=id;this.refreshHand();this.drawHud();this.renderPanel();return}
   if(rc){const i=+rc.dataset.r,r=this.RECIPES[i];this._ri=i;if(this.canCraft(r)){for(const k in r.i){if(k==="fuel"){this.take(this.has(101)?101:this.has(6)?6:4,1)}else this.take(+k,r.i[k])}this.give(r.o,r.n||1);this.stat("crafted");beep(500,800,.08,"square",.04);this.checkGoals()}this.renderPanel()}}},
 /* the survival inventory as in the original: armour, the player, a 2x2 crafting grid, 27 slots and the hotbar; a tap picks a stack up, the next tap puts it down */
 /* a placed block settles in with a short scale bounce over its own faces */
 popIn(x,y,z,id){const B=this.B[id];if(!B||B.cross||B.door||!B.t||!this.ftex)return;const t=B.t,M=k=>new THREE.MeshLambertMaterial({map:this.ftex(k),transparent:true,alphaTest:.3}),sd=M(t[1]??t[0]),mt=[sd,sd,M(t[0]),M(t[2]??t[0]),sd,sd];
  const o=new THREE.Mesh(this._popG||(this._popG=new THREE.BoxGeometry(1,1,1)),mt);o.position.set(x+.5,y+.5,z+.5);this.scene.add(o);(this._pops=this._pops||[]).push({o,t:0})},
 popTick(dt){const a=this._pops;if(!a||!a.length)return;for(let i=a.length-1;i>=0;i--){const q=a[i];q.t+=dt;const k=q.t/.16;if(k>=1){this.scene.remove(q.o);for(const m of new Set(q.o.material)){m.dispose()}a.splice(i,1);continue}q.o.scale.setScalar(1.002+.13*Math.sin(Math.PI*k)*(1-k*.4))}},
 mcInv(T){const P=this.pl,cg=this._cgCur=this._cg=this._cg||[null,null,null,null],ic=(id,n,a,k,sel)=>'<div class="it'+(sel?" sel":"")+'" data-'+a+'="'+k+'"'+(id?' title="'+this.nameOf(id)+'"':'')+'>'+(id?'<img src="'+this.icon3(id)+'"><b>'+(n>1?n:"")+'</b>':'')+'</div>';
  const arm=(P.arm||{}),hold=this._held,gh=this.ghostOf(cg);let h='<div class="mcl"><div class="mcL"><div class="mci'+(this._book?' mcbo':'')+'"><div class="mca">'+["h","c","l","b"].map(k=>ic(arm[k],1,"arm",k,false)).join("")+'</div><canvas class="mcs" width="72" height="144"></canvas>'+
   '<div class="mcc"><div class="mct">'+T("Crafting","Üretim")+'<span class="mcbk'+(this._book?" on":"")+'" data-book="1">📖</span></div><div class="mcg">'+cg.map((c,k)=>c||!gh[k]?ic(c&&c.id,c&&c.n,"cg",k,false):'<div class="it gh" data-cg="'+k+'"><img src="'+this.icon3(gh[k])+'"></div>').join("")+'</div><span class="mcar">➜</span>';
  const r=this.cgRecipe();h+=ic(r&&r.o,r&&(r.n||1),"res",0,false)+'</div>'+this.bookHtml(T,false)+'</div></div>';
  return h+'<div class="mcR">'+this.mcStore(T,ic,hold)+'</div></div>'},
 /* the faint pieces of a recipe picked in the book without enough items */
 ghostOf(cg){const gh=[];if(this._ghost&&this._book){let k=0;for(const id in this._ghost.i){if(id==='fuel')continue;for(let j=0;j<this._ghost.i[id]&&k<cg.length;j++)gh[k++]=+id}}return gh},
 /* the recipe book beside the grid (the inventory and the crafting table share it) */
 bookHtml(T,big){if(!this._book)return"";const q=(this._bq||"").toLowerCase(),list=this.RECIPES.map((x,i)=>[x,i]).filter(([x])=>!q||this.nameOf(x.o).toLowerCase().includes(q));
   const can=list.filter(([x])=>this.canCraft(x)),no=list.filter(([x])=>!this.canCraft(x));
   return'<div class="mcbook"><input class="bq" placeholder="'+T("Search recipes","Tarif ara")+'" value="'+(this._bq||"")+'"><div class="g mcbg">'+can.concat(no).slice(0,160).map(([x,i])=>'<div class="it'+(this.canCraft(x)?"":" no")+(this.gridOk(x,big)?"":" st")+(x===this._bookR?" pk":"")+'" data-rb="'+i+'" title="'+this.nameOf(x.o)+'"><img src="'+this.icon3(x.o)+'"><b>'+(x.n>1?x.n:"")+'</b></div>').join("")+'</div></div>'},
 /* the 27 slots and the hotbar under a crafting view */
 mcStore(T,ic,hold){let h="";
  const inHot=new Set(this.hot.filter(Boolean)),main=Object.keys(this.inv).map(Number).filter(k=>this.inv[k]>0&&!inHot.has(k)),sm=this._invSort||0;if(sm===1)main.sort((x,y)=>this.nameOf(x).localeCompare(this.nameOf(y)));else if(sm===2)main.sort((x,y)=>this.inv[y]-this.inv[x]);
  h+='<div class="mcso" data-srt="1" title="'+T("Sort","Sırala")+'">⇅ '+["#ID","A–Z","×N"][sm]+'</div><div class="g mcm">';for(let i=0;i<Math.max(27,Math.ceil(main.length/9)*9);i++){const id=main[i];h+=ic(id,id&&this.inv[id],"m",id||0,id&&hold===id)}
  h+='</div><div class="g mch">'+this.hot.map((id,i)=>ic(id&&this.inv[id]>0?id:0,id&&this.inv[id],"h",i,i===this.sel||(id&&hold===id))).join("")+'</div>';
  return h},
 cgRecipe(){const cg=this._cgCur||this._cg||[],tot={},big=cg.length===9;for(const c of cg)if(c)tot[c.id]=(tot[c.id]||0)+c.n;const ks=Object.keys(tot);if(!ks.length)return null;
  const fit=r=>(!r.at||(big&&r.at===21))&&!("fuel" in r.i)&&Object.keys(r.i).length===ks.length&&ks.every(k=>r.i[k]===tot[k]);
  // recipes with the same ingredients: the one picked in the recipe book wins, else the one picked last time
  if(this._bookR&&fit(this._bookR))return this._bookR;return this.RECIPES.find(fit)||null},
 cgBack(){for(const cg of[this._cg,this._cg9]){if(!cg)continue;for(let k=0;k<cg.length;k++)if(cg[k]){this.give(cg[k].id,cg[k].n);cg[k]=null}}this._held=null},
 /* a recipe a grid can make: no fuel, made by hand or at the crafting table */
 gridOk(r,big){return!("fuel" in r.i)&&(!r.at||(big&&r.at===21))},
 /* the recipe book puts a recipe's ingredients from the inventory into the grid (what is there goes back first), one per slot while they fit */
 bookFill(r){const cg=this._cgCur;if(!cg)return false;for(let k=0;k<cg.length;k++)if(cg[k]){this.give(cg[k].id,cg[k].n);cg[k]=null}
  for(const k in r.i)if((this.inv[k]||0)<r.i[k])return false;const units=[];for(const k in r.i)units.push([+k,r.i[k]]);
  const total=units.reduce((a,u)=>a+u[1],0);let slot=0;
  for(const[id,n]of units){if(total<=cg.length){for(let j=0;j<n;j++){this.take(id,1);cg[slot]=cg[slot]?{id,n:cg[slot].n+1}:{id,n:1};slot++}}else{this.take(id,n);cg[slot%cg.length]={id,n:(cg[slot%cg.length]&&cg[slot%cg.length].id===id?cg[slot%cg.length].n:0)+n};slot++}}
  return true},
 /* the crafting table's page as in the original: a 3x3 grid (2x2 away from a table), the result, the recipe book and the inventory below */
 mcCraft(T){const big=!!(this.menuAt&&this.menuAt[21])||this.creative,cg=this._cgCur=big?(this._cg9=this._cg9||Array(9).fill(null)):(this._cg=this._cg||[null,null,null,null]);
  const hold=this._held,ic=(id,n,a,k,sel)=>'<div class="it'+(sel?" sel":"")+'" data-'+a+'="'+k+'"'+(id?' title="'+this.nameOf(id)+'"':'')+'>'+(id?'<img src="'+this.icon3(id)+'"><b>'+(n>1?n:"")+'</b>':'')+'</div>';
  /* a recipe picked in the book without enough items shows its pieces faintly in the grid, as in the real game */const gh=this.ghostOf(cg);
  const r=this.cgRecipe();let h='<div class="mcl"><div class="mcL"><div class="mci mcx'+(this._book?' mcbo':'')+'"><div class="mcc"><div class="mct">'+(big?T("Crafting Table","Çalışma Masası"):T("Crafting","Üretim"))+'<span class="mcbk'+(this._book?" on":"")+'" data-book="1">📖</span></div><div class="mcg'+(big?" mcg3":"")+'">'+cg.map((c,k)=>c||!gh[k]?ic(c&&c.id,c&&c.n,"cg",k,false):'<div class="it gh" data-cg="'+k+'"><img src="'+this.icon3(gh[k])+'"></div>').join("")+'</div><span class="mcar">➜</span>'+ic(r&&r.o,r&&(r.n||1),"res",0,false)+'</div>';
  h+=this.bookHtml(T,big);
  h+='</div></div>';return h+'<div class="mcR">'+this.mcStore(T,ic,hold)+'</div></div>'},
 mcInvClick(p,T){const sk=p.querySelector(".mcs");if(sk)this.drawSkin(sk);
  p.onclick=e=>{const t=e.target.closest("[data-t]");if(t){const v=t.dataset.t;if(v==="x")this.closePanel();else{this.menu=v;this.renderPanel()}return}
   if(e.target.closest("[data-srt]")){this._invSort=((this._invSort||0)+1)%3;this.renderPanel();return}
   if(e.target.closest("[data-book]")){this._book=!this._book;this._ghost=null;this.renderPanel();return}
   if(e.target.closest(".bq"))return;
   const rb=e.target.closest("[data-rb]");if(rb){const r=this.RECIPES[+rb.dataset.rb],big=(this._cgCur||[]).length===9;
    if(this.gridOk(r,big)){this._bookR=r;this._ghost=this.bookFill(r)?null:r}else if(this.canCraft(r)){for(const k in r.i){if(k==="fuel"){this.take(this.has(101)?101:this.has(6)?6:4,1)}else this.take(+k,r.i[k])}this.give(r.o,r.n||1);this.stat("crafted");beep(500,800,.08,"square",.04);this.checkGoals()}
    this.refreshHand();this.drawHud();this.renderPanel();return}
   const el=e.target.closest("[data-m],[data-h],[data-cg],[data-res],[data-arm]");if(!el)return;const d=el.dataset,cg=this._cgCur||this._cg,P=this.pl;
   if(d.m!=null){const id=+d.m;this._held=id&&this._held!==id?id:null}
   else if(d.h!=null){const i=+d.h;if(this._held){const j=this.hot.indexOf(this._held);if(j>=0)this.hot[j]=this.hot[i];this.hot[i]=this._held;this._held=null}else{this.sel=i;this._held=this.hot[i]||null}}
   else if(d.cg!=null){const k=+d.cg,h=this._held;if(h&&this.inv[h]>0&&(!cg[k]||cg[k].id===h)){this.take(h,1);cg[k]=cg[k]?{id:h,n:cg[k].n+1}:{id:h,n:1};if(!this.inv[h])this._held=null}else if(cg[k]){this.give(cg[k].id,cg[k].n);cg[k]=null}}
   else if(d.res!=null){const r=this.cgRecipe();if(r){for(let k=0;k<cg.length;k++)cg[k]=null;// the grid holds exactly what the recipe needs, so all of it is used
     this.give(r.o,r.n||1);this.stat("crafted");beep(500,800,.08,"square",.04);this.checkGoals()}}
   else if(d.arm!=null){const k=d.arm,h=this._held;P.arm=P.arm||{};if(h&&this.ARM[h]&&this.ARM[h][0]===k){this.equip(h);this._held=null}else if(P.arm[k]){this.give(P.arm[k],1);delete P.arm[k]}}
   beep(500,500,.03,"square",.03);this.refreshHand();this.drawHud();this.renderPanel()}},
 /* the player drawn from the front from mobs/steve.png (the classic skin layout) */
 drawSkin(c){const go=im=>{const x=c.getContext("2d");x.imageSmoothingEnabled=false;x.fillStyle="#000";x.fillRect(0,0,72,144);const s=4,o=(sx,sy,w,hh,dx,dy)=>x.drawImage(im,sx,sy,w,hh,dx,dy,w*s,hh*s);
   o(8,8,8,8,20,4);o(20,20,8,12,20,36);o(44,20,4,12,4,36);o(44,20,4,12,52,36);o(4,20,4,12,20,84);o(4,20,4,12,36,84);const a=this.pl&&this.pl.arm||{},C=id=>{const b=id>=454?454:id>=450?450:id>=145?145:141;return this.ARMC[b]},pl=(id,rs)=>{const c=C(id);for(const[rx,ry,rw,rh]of rs){x.fillStyle=c[1];x.fillRect(rx,ry,rw,rh);x.fillStyle=c[0];x.fillRect(rx,ry,rw,3);x.fillStyle=c[2];x.fillRect(rx,ry+rh-3,rw,3);if(c[3]){x.fillStyle=c[3];x.fillRect(rx+rw/2-2,ry+rh/2-2,4,4)}}};if(a.h)pl(a.h,[[18,2,36,12],[18,14,4,10],[50,14,4,10]]);if(a.c)pl(a.c,[[18,36,36,50],[2,34,18,26],[52,34,18,26]]);if(a.l)pl(a.l,[[20,82,32,14],[20,96,14,30],[38,96,14,30]]);if(a.b)pl(a.b,[[18,124,18,10],[36,124,18,10]])};
  if(this._skin)go(this._skin);else{const im=new Image();im.onload=()=>{this._skin=im;go(im)};im.src="mobs/steve.png"}},
 checkGoals(){this.adv=this.adv||{};for(const a of this.ADV){if(this.adv[a[0]])continue;let ok=false;try{ok=a[4](this)}catch(e){}if(ok){this.adv[a[0]]=Date.now();this.advToast(a);}}},
 stat(k,n){this.st=this.st||{};this.st[k]=(this.st[k]||0)+(n??1);if(k!=="walked"&&k!=="time")this.checkGoals()},
 /* advancements: id, title, description, icon (block or item), done when */
 ADV:[["wood","Getting Wood","Punch a tree until a log pops out",4,s=>s.inv[4]>0||s.inv[51]>0||s.inv[78]>0],
  ["bench","Benchmarking","Craft a crafting table",21,s=>[21,164,165,166,167,168].some(i=>s.has(i))],
  ["pick","Time to Mine!","Make a wooden pickaxe",110,s=>s.has(110)],["stone","Stone Age","Mine stone with your new pickaxe",12,s=>s.inv[12]>0],
  ["upgrade","Getting an Upgrade","Make a better pickaxe",111,s=>s.has(111)],["furnace","Hot Topic","Build a furnace",22,s=>s.has(22)],
  ["torch","Light Up","Craft torches",7,s=>s.has(7)],["iron","Acquire Hardware","Smelt an iron ingot",102,s=>s.inv[102]>0],
  ["ironpick","Isn't It Iron Pick","Make an iron pickaxe",112,s=>s.has(112)],["diamond","Diamonds!","Find a diamond",104,s=>s.inv[104]>0],
  ["dsword","Sharp as Diamond","Craft a diamond sword",123,s=>s.has(123)],["suit","Suit Up","Wear a piece of armor",142,s=>s.pl&&s.pl.arm&&Object.values(s.pl.arm).some(Boolean)],
  ["cover","Cover Me with Diamonds","Wear a full diamond suit",146,s=>{const a=s.pl&&s.pl.arm;return!!a&&a.h===145&&a.c===146&&a.l===147&&a.b===148}],
  ["kill","Monster Hunter","Defeat a monster",123,s=>(s.st.kills||0)>0],["kill20","Monster Slayer","Defeat 20 monsters",123,s=>(s.st.kills||0)>=20],
  ["golem","Iron Giant","Defeat a golem",33,s=>s.golems>0],["hunt","Hunter","Hunt an animal",105,s=>(s.st.hunted||0)>0],
  ["cook","Cooked","Cook meat in the furnace",106,s=>s.inv[106]>0||(s.st.eaten||0)>3],["drink","Hydrated","Drink water",114,s=>(s.st.drunk||0)>0],
  ["build","Builder","Place 100 blocks",6,s=>(s.st.placed||0)>=100],["miner","Miner","Break 500 blocks",3,s=>(s.st.mined||0)>=500],
  ["walk","Wanderer","Walk 1 km",1,s=>(s.st.walked||0)>=1000],["deep","Deep Down","Reach the bottom of the world",13,s=>s.pl&&s.pl.y<4],
  ["sky","Sky High","Climb above the clouds",46,s=>s.pl&&s.pl.y>s.SH-4],["nether","We Need to Go Deeper","Enter the Nether",52,s=>s.dim==="n"],
  ["end","The End?","Enter the End",57,s=>s.dim==="e"],["aether","Into the Clouds","Enter the Aether",61,s=>s.dim==="a"],["twilight","Into the Woods","Enter the Twilight Forest",243,s=>s.dim==="t"],["chef","Chef","Cook a meal in the cooking pot",515,s=>[513,514,515,516,517,518,519,520,521,528,532,537].some(i=>s.has(i))],
  ["egg","The Next Generation","Hold the dragon egg",60,s=>s.inv[60]>0],["sleep","Sweet Dreams","Sleep in a bed",130,s=>(s.st.slept||0)>0],
  ["boat","All Aboard","Row a boat",129,s=>(s.st.rowed||0)>0],["village","Neighbours","Find a village",20,s=>!!s.village&&s.pl&&Math.hypot(s.pl.x-s.village.x,s.pl.z-s.village.z)<14],
  ["hero","He Is Here","See Herobrine",94,s=>(s.st.hero||0)>0],["die","Oops","Die for the first time",13,s=>(s.st.deaths||0)>0]],
 advToast(a){const T=(e,t)=>typeof tr==="function"?tr(e,t):e;let w=this.hud&&this.hud.querySelector("#vxAdv");if(!w)return;
  const d=document.createElement("div");d.className="t";d.innerHTML='<img src="'+this.icon3(a[3])+'"><div><b>'+T("Advancement Made!","Başarım kazanıldı!")+'</b><span></span></div>';d.querySelector("span").textContent=a[1];
  w.appendChild(d);beep(780,520,.18,"triangle",.05);setTimeout(()=>d.classList.add("out"),3600);setTimeout(()=>d.remove(),4200)},
 clock(){const f=(this.time/this.DAYLEN+.25)%1;const m=Math.floor(f*1440);return String(Math.floor(m/60)).padStart(2,"0")+":"+String(m%60).padStart(2,"0")+(this.wx&&this.wx.k>.1?(this.wx.snowy?" ❄":this.wx.s==="storm"?" ⛈":" 🌧"):"")},
 /* the button layout (Settings > Buttons): break, place and crouch buttons next to jump; off, a tap places and a hold breaks */
 btnApply(){const on=this.optGet().btn;["a","b","jump"].forEach(k=>{if(on)ACT_USED.add(k);else ACT_USED.delete(k)});try{actSync()}catch(e){}},
 /* ---------- first-person hand ---------- */
 refreshHand(){if(!this.hand)return;while(this.hand.children.length){const o=this.hand.children[0];this.hand.remove(o);if(o.geometry)o.geometry.dispose()}
  const id=this.held();if(!id){this.mpart(this.hand,"steve",64,64,4,12,4,40,16,2,-4.5+2.6,-2,0,1.3,.15,.2);this._hl=-1;this.handFlat();return}
  const B=this.B[id];if(B&&!B.cross){/* a door in the hand is a door: a tall thin slab of wood, not a cube */const g=B.door?new THREE.BoxGeometry(.15,.3,.035):new THREE.BoxGeometry(.26,.26,.26);const uv=g.attributes.uv;const fT=[B.t[1]??B.t[0],B.t[1]??B.t[0],B.t[0],B.t[2]??B.t[0],B.t[1]??B.t[0],B.t[1]??B.t[0]];
   for(let f=0;f<6;f++){const t=fT[f],u0=(t%16)/16,v1=1-(t>>4)/48;for(let k=0;k<4;k++){const i=f*4+k;uv.setXY(i,u0+uv.getX(i)/16,v1-1/48+uv.getY(i)/48)}}
   const m=new THREE.Mesh(g,new THREE.MeshLambertMaterial({map:this.atlas,alphaTest:.5}));m.rotation.set(.2,.7,0);this.hand.add(m)}
  else{const img=new Image(),me=this,want=id;img.onload=()=>{if(me.held()!==want||!me.hand)return;const m=me.extrude(img,.46);/* held as in the Items in Hands pack: the right arm comes up from the lower right and its fist grips the handle; the head is up at the left, its point ahead */
   const g=new THREE.Group();me.hand.add(g);m.rotation.set(0,0,Math.PI/2);m.scale.setScalar(1.25);
   if(me.optGet().arm){g.position.set(.04,.16,0);const arm=me.mpart(g,"steve",64,64,4,12,4,40,16,2,-4.5,-2,0,1.3,.15,.2);arm.updateMatrix();const t=new THREE.Group();t.position.copy(new THREE.Vector3(0,-.33,-.06).applyMatrix4(arm.matrix));t.rotation.set(-.25,.3,.1);m.position.set(-.2,.2,0);t.add(m);g.add(t)}
   else{/* no arm: the handle runs off the lower right corner of the screen and the head stands up ahead, its point forward (turned on the upright axis) */const t=new THREE.Group();t.rotation.order="YXZ";t.rotation.set(-.2,-1.35,0);t.position.set(.16,-.2,.05);m.position.set(-.23,.23,0);t.add(m);g.add(t)}
   me._hl=-1;me.handFlat()};img.src=this.icon(id)}
  this._hl=-1;this.handFlat()},
 /* the hand and what it holds are not lit by the scene's lights (a torch light a step away made them glow white and washed out at night): their light is set by handLightTick from where the player stands */
 handFlat(){if(!this.hand)return;this.hand.traverse(o=>{if(!o.isMesh||o.material.isMeshBasicMaterial)return;const m=o.material;o.material=new THREE.MeshBasicMaterial({map:m.map||null,vertexColors:!!m.vertexColors,alphaTest:m.alphaTest||.5,side:m.side,transparent:false});m.dispose();o.castShadow=false;o.receiveShadow=false;
  // faces shaded by which way they look, as the world's blocks are
  const g=o.geometry;if(!m.vertexColors&&g.attributes.normal&&!g.attributes.color){const n=g.attributes.normal,c=new Float32Array(n.count*3);for(let i=0;i<n.count;i++){const y=n.getY(i),x=n.getX(i),v=y>.5?1:y<-.5?.55:Math.abs(x)>.5?.8:.68;c[i*3]=c[i*3+1]=c[i*3+2]=v}g.setAttribute("color",new THREE.BufferAttribute(c,3));o.material.vertexColors=true}})},
 /* tiles that are one flat colour (wool, concrete, coloured blocks) get the grain of the old pixel textures: small clumps lighter and darker, a few stitches */
 paintX(c){const x=c.getContext("2d");let sd=7;const rn=()=>(sd=(sd*16807)%2147483647)/2147483647,px=(t,X,Y,col)=>{x.fillStyle=col;x.fillRect(t%16*16+X,(t>>4)*16+Y,1,1)};
  // the rail: two iron bars on wooden sleepers, see-through between them
  {const R=766,X0=R%16*16,Y0=(R>>4)*16;x.clearRect(X0,Y0,16,16);for(let j=1;j<16;j+=4){x.fillStyle="#6b4a2a";x.fillRect(X0+1,Y0+j,14,2);x.fillStyle="#57391f";x.fillRect(X0+1,Y0+j+1,14,1)}
   for(const c of[2,12]){x.fillStyle="#9a9a9a";x.fillRect(X0+c,Y0,2,16);x.fillStyle="#c8c8c8";x.fillRect(X0+c,Y0,1,16)}}
  // the dirt path: trodden brown earth with lighter and darker grains
  for(let i=0;i<256;i++){const r=rn();px(760,i&15,i>>4,r<.18?"#7a5c30":r<.42?"#8e6f3d":r<.8?"#9c7d48":r<.94?"#a98b55":"#b49a62")}
  // the cactus: its side and top fill to their edges (the see-through rim showed a gap between stacked cacti and at their corners)
  {const fillEdge=t=>{const X0=t%16*16,Y0=(t>>4)*16,im=x.getImageData(X0,Y0,16,16),d=im.data,P=(i,j)=>(j*16+i)*4,cp=(a,b)=>{for(let q=0;q<4;q++)d[a+q]=d[b+q]};
    for(let j=0;j<16;j++){if(d[P(0,j)+3]<100)cp(P(0,j),P(1,j));if(d[P(15,j)+3]<100)cp(P(15,j),P(14,j))}
    for(let i=0;i<16;i++){if(d[P(i,0)+3]<100)cp(P(i,0),P(i,1));if(d[P(i,15)+3]<100)cp(P(i,15),P(i,14))}x.putImageData(im,X0,Y0)};fillEdge(69);fillEdge(70);fillEdge(71)}
  // the street lantern on top of a lamp post (tile 764): warm glass in a black iron frame with a cross of bars
  for(let i=0;i<256;i++){const X=i&15,Y=i>>4,fr=X<2||X>13||Y<2||Y>13||X===7||X===8||Y===7||Y===8,r=rn();px(764,X,Y,fr?(r<.5?"#1c1c1c":"#262626"):r<.25?"#ffd36b":r<.6?"#ffc44a":r<.9?"#ffb733":"#fff0b0")}
  // plain one-colour tiles get a real surface, kept in their own colour: wool a woven knit, quartz smooth with a soft bevel, concrete a fine grain,
  // quartz bricks a brick bond, coloured glowstone a cracked glow
  {const avg=t=>{const d=x.getImageData(t%16*16,(t>>4)*16,16,16).data;let r=0,g=0,b=0,n=0;for(let k=0;k<d.length;k+=4)if(d[k+3]>200){r+=d[k];g+=d[k+1];b+=d[k+2];n++}return n?[r/n,g/n,b/n]:[200,200,200]};
   const sh=(c,f)=>"rgb("+c.map(v=>Math.max(0,Math.min(255,Math.round(v*f)))).join(",")+")";
   const wool=t=>{const c=avg(t);for(let Y=0;Y<16;Y++)for(let X=0;X<16;X++){const v=((X+(Y>>1))&3)===0?.86:((X-(Y>>1))&3)===2?1.08:1,r=.95+rn()*.1;px(t,X,Y,sh(c,v*r))}};
   const quartz=t=>{const c=avg(t);for(let Y=0;Y<16;Y++)for(let X=0;X<16;X++){const e=X===0||Y===0?1.06:X===15||Y===15?.88:1;px(t,X,Y,sh(c,e*(.98+rn()*.04)))}};
   const conc=t=>{const c=avg(t);for(let Y=0;Y<16;Y++)for(let X=0;X<16;X++){const r=rn();px(t,X,Y,sh(c,r<.08?.9:r>.94?1.07:.97+rn()*.05))}};
   const bricks=t=>{const c=avg(t);for(let Y=0;Y<16;Y++)for(let X=0;X<16;X++){const row=Y>>2,j=(Y&3)===3||((X+(row&1)*4)&7)===7;px(t,X,Y,sh(c,j?.82:.97+rn()*.06))}};
   const glow=t=>{const c=avg(t);for(let Y=0;Y<16;Y++)for(let X=0;X<16;X++){const r=rn();px(t,X,Y,sh(c,r<.15?.7:r<.3?1.25:.95+rn()*.12))}};
   [64,232,131,132].forEach(wool);[233,234,235].forEach(quartz);for(let t=512;t<=527;t++)conc(t);bricks(595);for(let t=560;t<=567;t++)glow(t)}
  // a lamp post: a black iron pole (tile 763)
  for(let i=0;i<256;i++){const X=i&15,r=rn();px(763,X,i>>4,X===7||X===8?(r<.5?"#2b2b2b":"#333"):r<.3?"#161616":"#1d1d1d")}
  // the oak door: vertical planks in a frame; the top half has two panes of glass
  const pl=["#a07a48","#946f3f","#ab8452","#8a6638"];for(const t of[761,762])for(let Y=0;Y<16;Y++)for(let X=0;X<16;X++){const fr=X<2||X>13||(t===761?Y>13:Y<2),pk=pl[(X>>2)%4];let c=fr?"#6b4e2a":(X&3)===0?"#7d5c33":pk;
   if(t===762&&Y>=3&&Y<=9&&((X>=3&&X<=6)||(X>=9&&X<=12)))c=null;if(t===761&&(Y===4||Y===10)&&!fr)c="#6b4e2a";if(t===761&&X===12&&(Y===1||Y===2))c="#3a3a3a";if(rn()<.08&&c&&!fr)c="#86633a";
   if(c)px(t,X,Y,c);else x.clearRect(t%16*16+X,(t>>4)*16+Y,1,1)}},
 texDetail(c){const x=c.getContext("2d"),W=c.width,H=c.height,im=x.getImageData(0,0,W,H),d=im.data;const liq=new Set();for(const k in this.B){const b=this.B[k];if(b&&(b.liquid||b.portal||b.glass||b.light))for(const t of b.t||[])liq.add(t)}
  const h=(i,j,s)=>{let n=(i*374761393+j*668265263+s*982451653)|0;n=(n^(n>>>13))*1274126177|0;return((n^(n>>>16))>>>0)/4294967296};
  for(let ty=0;ty<H/16;ty++)for(let tx=0;tx<W/16;tx++){const t=ty*16+tx;if(liq.has(t))continue;let n=0,sr=0,sg=0,sb=0,qq=0;
   for(let j=0;j<16;j++)for(let i=0;i<16;i++){const k=((ty*16+j)*W+tx*16+i)*4;if(d[k+3]<250){n=-1;break}const l=d[k]+d[k+1]+d[k+2];sr+=l;qq+=l*l;n++}
   if(n!==256)continue;const m=sr/256,sd=Math.sqrt(Math.max(0,qq/256-m*m));if(sd>9)continue;
   for(let j=0;j<16;j++)for(let i=0;i<16;i++){const k=((ty*16+j)*W+tx*16+i)*4,a=h(i>>1,j>>1,t),b=h(i,j,t+7);let f=1+(a-.5)*.16+(b-.5)*.1;if(b>.94)f*=.86;if(b<.04)f*=1.1;
    for(let q=0;q<3;q++)d[k+q]=Math.max(0,Math.min(255,d[k+q]*f))}}
  x.putImageData(im,0,0)},
 /* a picture made solid: every opaque pixel becomes a box one pixel thick (only the outer faces are kept) */
 extrude(img,size){const N=16,c=document.createElement("canvas");c.width=c.height=N;const x=c.getContext("2d");x.imageSmoothingEnabled=false;x.drawImage(img,0,0,N,N);const d=x.getImageData(0,0,N,N).data;
  const A=(i,j)=>i>=0&&j>=0&&i<N&&j<N&&d[(j*N+i)*4+3]>100,px=size/N,th=px*1.1,P=[],Nr=[],C=[],I=[];
  const q=(v,n,col)=>{const b=P.length/3;for(const p of v){P.push(...p);Nr.push(...n);C.push(...col)}I.push(b,b+1,b+2,b,b+2,b+3)};
  for(let j=0;j<N;j++)for(let i=0;i<N;i++){if(!A(i,j))continue;const k=(j*N+i)*4,col=[d[k]/255,d[k+1]/255,d[k+2]/255].map(v=>Math.pow(v,1.25));
   const x0=(i-N/2)*px,x1=x0+px,y1=(N/2-j)*px,y0=y1-px,z0=-th/2,z1=th/2,dk=col.map(v=>v*.7);
   q([[x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1]],[0,0,1],col);q([[x1,y0,z0],[x0,y0,z0],[x0,y1,z0],[x1,y1,z0]],[0,0,-1],col);
   if(!A(i-1,j))q([[x0,y0,z0],[x0,y0,z1],[x0,y1,z1],[x0,y1,z0]],[-1,0,0],dk);if(!A(i+1,j))q([[x1,y0,z1],[x1,y0,z0],[x1,y1,z0],[x1,y1,z1]],[1,0,0],dk);
   if(!A(i,j-1))q([[x0,y1,z1],[x1,y1,z1],[x1,y1,z0],[x0,y1,z0]],[0,1,0],dk);if(!A(i,j+1))q([[x0,y0,z0],[x1,y0,z0],[x1,y0,z1],[x0,y0,z1]],[0,-1,0],dk)}
  const g=new THREE.BufferGeometry();g.setAttribute("position",new THREE.Float32BufferAttribute(P,3));g.setAttribute("normal",new THREE.Float32BufferAttribute(Nr,3));g.setAttribute("color",new THREE.Float32BufferAttribute(C,3));g.setIndex(I);
  return new THREE.Mesh(g,new THREE.MeshLambertMaterial({vertexColors:true,side:THREE.DoubleSide}))},
 /* the held item takes the light of where the player stands: dark in caves and at night, warm by a torch */
 handLightTick(dt){if(!this.hand||!this.pl)return;const P=this.pl,x=Math.floor(P.x),z=Math.floor(P.z);let y0=Math.floor(P.y)+1,cover=0;
  for(let y=y0;y<this.SH;y++){const t=this.get(x,y,z);if(t&&!(this.B[t]&&(this.B[t].cross||this.B[t].liquid||this.B[t].cut))){cover=1;break}}
  const d=this.dim||"o",day=this._day??1;let L=d==="n"?.75:d==="e"?.6:d==="a"?1:d==="t"?.62:cover?.22:.3+.7*day;let warm=0;
  for(const l of this.torchLights||[])if(l.intensity>0){const q=Math.hypot(l.position.x-P.x,l.position.y-P.y,l.position.z-P.z);const k=Math.max(0,1-q/9);if(k>warm)warm=k}
  L=Math.min(1,Math.max(L,.8*warm));this._hl=!(this._hl>=0)?L:this._hl+(L-this._hl)*Math.min(1,(dt||.016)*6);const v=this._hl;
  this.hand.traverse(o=>{if(o.material&&o.material.color)o.material.color.setRGB(v,v*(1-.08*warm),v*(1-.2*warm))})},
 /* ---------- ray: first block or creature along the view ---------- */
 ray(maxD){const dir=new THREE.Vector3(0,0,-1).applyEuler(new THREE.Euler(this.pl.pitch,this.pl.yaw,0,"YXZ"));const o=new THREE.Vector3(this.pl.x,this.pl.y,this.pl.z);
  let best=null,bd=maxD;
  for(const list of[this.mobs,this.animals])for(const m of list){const p=m.mesh.position,c=new THREE.Vector3(p.x,p.y+m.h*.5,p.z),t=c.clone().sub(o).dot(dir);if(t<0||t>bd)continue;const d=o.clone().addScaledVector(dir,t).distanceTo(c);if(d<m.r){bd=t;best={ent:m,list}}}
  if(this.furn&&this.furn.length){const R=new THREE.Ray(o,dir),bx=new THREE.Box3(),hp=new THREE.Vector3();for(const f of this.furn){const H=f.type==='table'?.95:f.type==='bed'?.6:f.type==='boat'?.6:1.1;bx.min.set(f.x+.05,f.y,f.z+.05);bx.max.set(f.x+.95,f.y+H,f.z+.95);if(R.intersectBox(bx,hp)){const t=hp.distanceTo(o);if(t<bd){bd=t;best={furn:f,d:t}}}}}
  let x=Math.floor(o.x),y=Math.floor(o.y),z=Math.floor(o.z);const sx=Math.sign(dir.x),sy=Math.sign(dir.y),sz=Math.sign(dir.z);
  const tdx=Math.abs(1/dir.x),tdy=Math.abs(1/dir.y),tdz=Math.abs(1/dir.z);
  let tx=(sx>0?x+1-o.x:o.x-x)*tdx,ty=(sy>0?y+1-o.y:o.y-y)*tdy,tz=(sz>0?z+1-o.z:o.z-z)*tdz;let px=x,py=y,pz=z,t=0;
  while(t<=bd){const b=this.get(x,y,z);if(b&&!(this.B[b]&&this.B[b].liquid))return{x,y,z,t:b,prev:{x:px,y:py,z:pz},d:t};
   px=x;py=y;pz=z;if(tx<ty&&tx<tz){x+=sx;t=tx;tx+=tdx}else if(ty<tz){y+=sy;t=ty;ty+=tdy}else{z+=sz;t=tz;tz+=tdz}}
  return best},
 /* ---------- furniture: chairs to sit on, tables, beds to sleep through the night, boats to row ---------- */
 ftex(t){this._ftx=this._ftx||{};if(this._ftx[t])return this._ftx[t];const c=document.createElement("canvas");c.width=c.height=16;if(this.atlasCanvas)c.getContext("2d").drawImage(this.atlasCanvas,t%16*16,(t>>4)*16,16,16,0,0,16,16);const x=new THREE.CanvasTexture(c);x.magFilter=THREE.NearestFilter;x.minFilter=THREE.NearestFilter;x.generateMipmaps=false;return this._ftx[t]=x},
 WOOLD:new Set(["santa","snowman","giftred","giftblue","nutcracker","bunny","giftgreen","elf","reindeer"]),
 furnMesh(f){const g=new THREE.Group(),M=t=>new THREE.MeshLambertMaterial({map:this.ftex(t),alphaTest:this.B[171]&&t===this.B[171].t[0]?.4:0}),B=(w,h,d,x,y,z,t)=>{const m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),M(t));m.position.set(x,y,z);m.castShadow=true;m.receiveShadow=true;g.add(m);return m};
  const wd=f.wood&&this.B[f.wood]?this.B[f.wood].t[0]:4;
  if(f.type==="chair"){B(.8,.12,.8,0,.5,0,wd);for(const[a,b]of[[-.32,-.32],[.32,-.32],[-.32,.32],[.32,.32]])B(.12,.45,.12,a,.22,b,wd);B(.8,.6,.12,0,.86,.34,wd)}
  else if(f.type==="table"){B(1,.12,1,0,.88,0,wd);for(const[a,b]of[[-.38,-.38],[.38,-.38],[-.38,.38],[.38,.38]])B(.14,.82,.14,a,.41,b,wd)}
  else if(f.type==="bed"){B(.96,.32,1.96,0,.36,.5,232);B(.96,.08,.7,0,.56,-.1,64);B(1,.22,2,0,.11,.5,wd)}
  else if(f.type==="car"){/* a blocky car in the game's own style (the realistic CyberDrift model looked out of place): a little car: body in its colour, a cabin with windows, black wheels, lights at the front */const L=(c,e,tl)=>new THREE.MeshLambertMaterial({color:e?c:new THREE.Color(c).multiplyScalar(.9),map:e?null:this.ftex(tl??234),emissive:e?c:0,emissiveIntensity:e?.9:0}),Q=(w,h,d,x,y,z,m)=>{const q=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),m);q.position.set(x,y,z);q.castShadow=true;g.add(q)};
   const body=L(f.col||"#c62828"),glass=L("#cfe8ff",0,49),tyre=L("#555",0,132),dark=L("#aaa",0,22);Q(1.5,.45,2.6,0,.55,0,body);Q(1.3,.42,1.3,0,.98,.15,glass);Q(1.34,.08,1.34,0,1.21,.15,body);Q(1.52,.12,2.62,0,.36,0,dark);
   for(const[a,b]of[[-.72,-.85],[.72,-.85],[-.72,.85],[.72,.85]]){Q(.24,.5,.5,a,.25,b,tyre);Q(.26,.2,.2,a,.25,b,dark)}Q(.3,.14,.06,-.5,.6,-1.31,L("#fff6c0",1));Q(.3,.14,.06,.5,.6,-1.31,L("#fff6c0",1));Q(.3,.12,.06,-.5,.6,1.31,L("#ff3020",1));Q(.3,.12,.06,.5,.6,1.31,L("#ff3020",1))}
  else if(f.type==="cart"){/* an iron tub on four wheels, open at the top */const ir=22;B(.9,.08,1.2,0,.18,0,ir);B(.9,.42,.08,0,.43,.56,ir);B(.9,.42,.08,0,.43,-.56,ir);B(.08,.42,1.2,.41,.43,0,ir);B(.08,.42,1.2,-.41,.43,0,ir);for(const[a,b]of[[-.42,-.4],[.42,-.4],[-.42,.4],[.42,.4]])B(.08,.18,.18,a,.1,b,1)}
  else if(f.type==="boat"){B(1.4,.18,2.2,0,.1,0,wd);B(1.4,.45,.14,0,.35,1.04,wd);B(1.4,.45,.14,0,.35,-1.04,wd);B(.14,.45,2.2,.63,.35,0,wd);B(.14,.45,2.2,-.63,.35,0,wd);B(1.2,.08,.3,0,.32,.3,wd)}
  else if(f.type==="chest"){/* a wooden chest with iron bands and a lid hinged at the back: it swings open while the chest is in use */const LM=t=>new THREE.MeshLambertMaterial({map:this.ftex(t)}),bw=wd,ir=22;
   B(.86,.56,.78,0,.28,0,bw);B(.88,.07,.8,0,.08,0,ir);B(.88,.07,.8,0,.5,0,ir);
   const lid=new THREE.Group();lid.position.set(0,.56,.39);g.add(lid);const L=(w,h,d,x,y,z,t)=>{const m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),LM(t));m.position.set(x,y,z);m.castShadow=true;lid.add(m)};
   L(.86,.24,.78,0,.12,-.39,bw);L(.88,.06,.8,0,.03,-.39,ir);L(.12,.16,.04,0,-.02,-.8,ir);lid.rotation.x=f.open?1.15:0;g.userData.lid=lid}
  else if(this.DECO[f.type]){const dm=this._dm=this._dm||{};for(const b of this.DECO[f.type].b){const c=b[6]==="W"?wd:b[6],on=b[7];
    if(typeof c==="number"){B(b[0],b[1],b[2],b[3],b[4]+b[1]/2,b[5],c);continue}
    const lit=on===1||(typeof on==="string"&&f.on),col=typeof on==="string"&&f.on?on:c,wool=!lit&&this.WOOLD.has(f.type),k=col+(lit?"*":"")+(wool?"w":"");
    // every part has a block texture: cloth figures wool; white and grey (bathroom, kitchen) quartz; wood browns planks; other colours wool in their colour
    const mt=dm[k]||(dm[k]=(()=>{if(lit)return new THREE.MeshLambertMaterial({color:col,emissive:col,emissiveIntensity:.85});const C=new THREE.Color(col),hsl={};C.getHSL(hsl);
     let tile=64;if(!wool){if(hsl.s<.18)tile=hsl.l<.32?22:234;else if(hsl.h>.03&&hsl.h<.12&&hsl.l<.55)tile=4;else tile=234}
     if(tile===4){const k2=Math.min(1.2,hsl.l/.42);C.setRGB(k2,k2,k2)}else if(tile===22){C.multiplyScalar(1.6)}C.multiplyScalar(.86);
     return new THREE.MeshLambertMaterial({color:C,map:this.ftex(tile)})})());
    const m=new THREE.Mesh(new THREE.BoxGeometry(b[0],b[1],b[2]),mt);m.position.set(b[3],b[4]+b[1]/2,b[5]);m.castShadow=true;g.add(m)}
   // a decoration of one cell stays inside its cell (a wide tree or gift came out through the walls and into the things beside it)
   if(!this.DECO[f.type].two){let e=0;for(const b of this.DECO[f.type].b)e=Math.max(e,Math.abs(b[3])+b[0]/2,Math.abs(b[5])+b[2]/2);if(e>.49){const k=.49/e;g.scale.set(k,1,k)}}}
  g.position.set(f.x+.5,f.y,f.z+.5);g.rotation.y=f.type==="car"?(f.hd||0):(f.r||0)*Math.PI/2;return g},
 openMap(){const R=64,c=document.createElement("canvas");c.width=c.height=R*2;const x=c.getContext("2d"),px=Math.floor(this.pl.x),pz=Math.floor(this.pl.z),cc={},ac=this.atlasCanvas.getContext("2d");
  const col=t=>{if(cc[t])return cc[t];const b=this.B[t];if(!b)return"#000";const tl=b.t[0],d=ac.getImageData(tl%16*16,(tl>>4)*16,16,16).data;let r=0,g=0,bl=0,n=0;for(let i=0;i<d.length;i+=4)if(d[i+3]>100){r+=d[i];g+=d[i+1];bl+=d[i+2];n++}n=n||1;return cc[t]="rgb("+(r/n|0)+","+(g/n|0)+","+(bl/n|0)+")"};
  for(let i=0;i<R*2;i++)for(let j=0;j<R*2;j++){const X=px-R+i,Z=pz-R+j;let y=this.SH-1,t=0;while(y>0&&!(t=this.get(X,y,Z)))y--;x.fillStyle=t?col(t):"#000";x.fillRect(i,j,1,1)}
  x.fillStyle="#f33";x.fillRect(R-2,R-2,4,4);for(const v of this.villages||[]){x.fillStyle="#ff0";x.fillRect(v.x-px+R-2,v.z-pz+R-2,4,4)}
  const p=this.hud.querySelector("#vxPanel");this.menu="map";p.classList.add("on");p.innerHTML='<div class="w"><h3>🗺<button data-x="1">✕</button></h3><img src="'+c.toDataURL()+'" style="width:100%;image-rendering:pixelated"></div>';p.onclick=e=>{if(e.target.closest("[data-x]"))this.closePanel()}},
 reFurn(f){if(f.mesh&&this.furnG)this.furnG.remove(f.mesh);if(this.furnG){f.mesh=this.furnMesh(f);this.furnG.add(f.mesh)}},
 buildFurn(){if(this.furnG)this.scene.remove(this.furnG);this.furnG=new THREE.Group();this.scene.add(this.furnG);this.furn=this.furn||[];for(const f of this.furn){f.mesh=this.furnMesh(f);this.furnG.add(f.mesh)}this.furnIdx()},
 /* where furniture stands, and how high its top is: chairs and tables can be stood on, a bed fills two cells */
 furnIdx(){const m=new Map();for(const f of this.furn||[]){const DD=this.DECO[f.type],H=DD?DD.h:f.type==='table'?.94:f.type==='bed'?.58:f.type==='chair'?.56:0;if(!H)continue;m.set(f.x+","+f.y+","+f.z,H);if(f.type==='bed'||DD&&DD.two){const a=(f.r||0)*Math.PI/2;m.set((f.x+Math.round(Math.sin(a)))+","+f.y+","+(f.z+Math.round(Math.cos(a))),H)}}this._fi=m},
 addFurn(f){this.furn.push(f);if(this.furnG){f.mesh=this.furnMesh(f);this.furnG.add(f.mesh)}this.cmod.add(Math.floor(f.x/16)*65536+Math.floor(f.z/16));this.furnIdx()},
 rooster(){const n=[[620,820,.11],[820,1050,.11],[1050,1250,.13],[1250,700,.7]];let t=0;for(let r=0;r<2;r++){n.forEach(([a,b,d])=>{setTimeout(()=>{beep(a,b,d,"sawtooth",.05);beep(a*1.5,b*1.5,d,"square",.015)},t*1000);t+=d+.03});t+=1.6}},
 /* Textures: "classic" (the game's own) or "pack" (a texture pack zip the person picks on the phone; it stays on the phone, read here, never shipped) */
 packApply(first){const c=this.atlasCanvas,o=this._atlasOrig;if(!c||!o)return;const x=c.getContext("2d");x.clearRect(0,0,256,768);x.drawImage(o,0,0);
  const md=this.texMode();if(md!=="classic"){const d=md==="pack"?localStorage.getItem("vxPackAtlas"):"terrain_modern.png",l=md==="pack"?this.packTiles():VX_MODERN;if(d&&l.length){const im=new Image();im.onload=()=>{for(const t of l){x.clearRect(t%16*16,(t>>4)*16,16,16);x.drawImage(im,t%16*16,(t>>4)*16,16,16,t%16*16,(t>>4)*16,16,16)}this.texDetail(c);this.packDone()};im.src=d;return}}
  if(!first)this.packDone()},
 /* a pack read by an older version put pictures of the classic layout (cake, doors, wheat) on tiles the game uses for other blocks: those tiles are left out, the game's own art shows */
 packTiles(){let l=JSON.parse(localStorage.getItem("vxPackTiles")||"[]");if(localStorage.getItem("vxPackVer")!=="2"){const bad=new Set([25,81,82,83,84,85,86,87,88,89,90,91,92,93,94,95,96,97,98,99,100,101,103,104,113,114,116,117,119,120,121,122,128,129,130,132,144,145,177,178,193]);l=l.filter(t=>!bad.has(t));localStorage.setItem("vxPackTiles",JSON.stringify(l));localStorage.setItem("vxPackVer","2")}return l},
 texMode(){const m=localStorage.getItem("vxTexMode");return m==="classic"||m==="pack"&&localStorage.getItem("vxPackAtlas")?m:"modern"},
 packDone(){if(this.atlas)this.atlas.needsUpdate=true;this._ic={};this._ic3={};this._ftx={};if(this.ready){this.drawHud();this.refreshHand();if(this.buildFurn)this.buildFurn()}},
 async packLoad(file){const buf=new Uint8Array(await file.arrayBuffer()),dv=new DataView(buf.buffer),files={};
  // the zip's central directory: every block texture (textures/block/ or textures/blocks/) by its name
  let e=buf.length-22;while(e>0&&dv.getUint32(e,true)!==0x06054b50)e--;if(e<=0)throw new Error("zip");let n=dv.getUint16(e+10,true),q=dv.getUint32(e+16,true);
  for(let i=0;i<n;i++){const m=dv.getUint16(q+10,true),cs=dv.getUint32(q+20,true),fl=dv.getUint16(q+28,true),xl=dv.getUint16(q+30,true),cl=dv.getUint16(q+32,true),lo=dv.getUint32(q+42,true),name=new TextDecoder().decode(buf.subarray(q+46,q+46+fl));q+=46+fl+xl+cl;
   const mm=name.match(/textures\/blocks?\/([a-z0-9_]+)\.png$/);if(!mm)continue;const ld=lo+30+dv.getUint16(lo+26,true)+dv.getUint16(lo+28,true);files[mm[1]]={m,data:buf.subarray(ld,ld+cs)}}
  const read=async f=>{if(f.m===0)return new Blob([f.data]);return await new Response(new Blob([f.data]).stream().pipeThrough(new DecompressionStream("deflate-raw"))).blob()};
  const alias={grass_block_top:["grass_top"],short_grass:["grass","tallgrass"],oak_planks:["planks_oak"],oak_log:["log_oak"],oak_log_top:["log_oak_top"],oak_leaves:["leaves_oak"],stone_bricks:["stonebrick"],cobblestone:["cobblestone"],grass_block_side:["grass_side"],spruce_log:["log_spruce"],birch_log:["log_birch"],spruce_leaves:["leaves_spruce"]};
  const c=document.createElement("canvas");c.width=256;c.height=768;const x=c.getContext("2d");x.imageSmoothingEnabled=true;const done=[];
  for(const k in VX_PACK){const t=+k,nm=VX_PACK[k],f=files[nm]||(alias[nm]||[]).map(a=>files[a]).find(Boolean);if(!f)continue;
   try{const bm=await createImageBitmap(await read(f));const s=Math.min(bm.width,bm.height);x.clearRect(t%16*16,(t>>4)*16,16,16);x.drawImage(bm,0,0,s,s,t%16*16,(t>>4)*16,16,16);
    /* a grey leaf or grass picture (packs leave them grey for the game to colour by biome) is coloured too, even when this name has no colour of its own: grey trees otherwise */
    let tn=VX_TINT[nm];if(!tn&&/leaves|grass|fern|vine/.test(nm)){const D=x.getImageData(t%16*16,(t>>4)*16,16,16).data;let sat=0,n=0;for(let q=0;q<D.length;q+=4)if(D[q+3]>100){const mx=Math.max(D[q],D[q+1],D[q+2]),mn=Math.min(D[q],D[q+1],D[q+2]);sat+=mx?(mx-mn)/mx:0;n++}if(n&&sat/n<.12)tn="#59ae30"}if(tn){x.save();x.globalCompositeOperation="multiply";x.fillStyle=tn;x.fillRect(t%16*16,(t>>4)*16,16,16);x.globalCompositeOperation="destination-in";x.drawImage(bm,0,0,s,s,t%16*16,(t>>4)*16,16,16);x.restore()}
    done.push(t)}catch(er){}}
  if(!done.length)throw new Error("none");localStorage.setItem("vxPackAtlas",c.toDataURL());localStorage.setItem("vxPackTiles",JSON.stringify(done));localStorage.setItem("vxPackVer","2");localStorage.setItem("vxTexMode","pack");this.packApply();return done.length},
 delFurn(f){if(f.type==="chest"){if(f.loot){for(const id in f.loot)this.give(+id,f.loot[id]);delete f.loot}this.spill("f:"+f.x+","+f.y+","+f.z)}const i=this.furn.indexOf(f);if(i>=0)this.furn.splice(i,1);if(f.mesh&&this.furnG)this.furnG.remove(f.mesh);if(this.pl.sit===f)this.pl.sit=null;this.cmod.add(Math.floor(f.x/16)*65536+Math.floor(f.z/16));this.furnIdx()},
 useFurn(f){const P=this.pl,T=(e,t)=>typeof tr==="function"?tr(e,t):e;
  if(f.type==="chair"||f.type==="bench"||f.type==="sofa"||f.type==="boat"||f.type==="car"||f.type==="cart"){P.sit=f;P.vy=0;this.sfx("wood",.6,.12);if(f.type==="boat")this.stat("rowed")}
  else if(f.type==="bed"){const sy=Math.sin(this.time/this.DAYLEN*Math.PI*2);if(sy>.05){toast("🛏️ "+T("You can only sleep at night","Sadece gece uyuyabilirsin"));return}
   this.spawnPt={x:f.x+.5,y:f.y+1.7,z:f.z+.5};this.stat("slept");const v=this.vig;cv3d.style.transition="filter .8s";cv3d.style.filter="brightness(0)";setTimeout(()=>{this.time=this.DAYLEN*.02;this.stat("days");this.mobs.slice().forEach(m=>{if(m.kind!=="golem"){this.scene.remove(m.mesh);this.mobs.splice(this.mobs.indexOf(m),1)}});cv3d.style.filter="";toast("☀️ "+T("Good morning","Günaydın"))},1300)}
  else if(this.DECO[f.type])this.useDeco(f,T)},
 /* furniture that does something: sit, keep things, cook, craft, drink, switch on, tell the time, open a present */
 useDeco(f,T){const D=this.DECO[f.type],P=this.pl;
  if(D.heal&&P.hp<20){P.hp=Math.min(20,P.hp+(D.sit?8:6));beep(500,900,.15,"sine",.05);this.drawHud();if(!D.sit){this.delFurn(f);return}}
  if(D.sit){P.sit=f;P.vy=0;this.sfx("wood",.6,.12)}
  else if(D.store){const sk="f:"+f.x+","+f.y+","+f.z;if(f.loot){this.stores=this.stores||{};if(!this.stores[sk])this.stores[sk]=f.loot;delete f.loot}this.openStore(sk,D.store,T);
   if(f.type==="chest"){f.open=1;this.reFurn(f);this._chf=f;this.sfx("wood",.5,.2)}}
  else if(D.cook){if(D.toggle){f.on=true;this.reFurn(f);setTimeout(()=>{f.on=false;this.reFurn(f)},2500)}this.openPanel("craft",Object.assign(this.near(),{22:1}))}
  else if(D.craft)this.openPanel("craft",Object.assign(this.near(),{21:1}));
  else if(D.drink){P.water=Math.min(20,(P.water??20)+5);beep(300,180,.15,"sine",.05);this.drawHud()}
  else if(D.toggle){f.on=!f.on;this.reFurn(f);beep(f.on?600:300,f.on?900:200,.08,"square",.04)}
  else if(D.clock){const d=this.time/this.DAYLEN*24+6,h=Math.floor(d%24),m=Math.floor(d%1*60);toast("🕰 "+String(h).padStart(2,"0")+":"+String(m).padStart(2,"0"))}
  else if(D.gift){const l=pick([[104,2],[103,4],[102,6],[539,3],[647,4],[648,4],[34,1],[643,2]]);this.give(l[0],l[1]);toast("🎁 "+this.nameOf(l[0])+" ×"+l[1]);this.delFurn(f);beep(500,1000,.2,"triangle",.05)}},
 /* chests, crates, cupboards, fridges: their own slots, take all, and a quick stack that puts in what is already there (sorted by id) */
 openStore(k,n,T){this.stores=this.stores||{};this.stores[k]=this.stores[k]||{};this._sk=k;this._sn=n;this.menu="store";const p=this.hud.querySelector("#vxPanel");p.classList.add("on");this.renderStore(p,T||((e,t)=>typeof tr==="function"?tr(e,t):e))},
 renderStore(p,T){const S=this.stores[this._sk],n=this._sn,ks=Object.keys(S).map(Number).filter(k=>S[k]>0),cell=(id,c,a)=>'<div class="it" data-'+a+'="'+id+'" title="'+this.nameOf(id)+'"><img src="'+this.icon3(id)+'"><b>'+(c>1?c:"")+'</b></div>';
  let h='<div class="w"><h3>'+ks.length+'/'+n+' <button data-a="all">⇩</button> <button data-a="stack">⇧</button><button data-x="1">✕</button></h3><div class="g">';
  for(let i=0;i<n;i++)h+=ks[i]!=null?cell(ks[i],S[ks[i]],"o"):'<div class="it"></div>';
  h+='</div><h3 style="margin-top:8px">'+T("Inventory","Envanter")+'</h3><div class="g">'+Object.keys(this.inv).map(Number).filter(k=>this.inv[k]>0).map(k=>cell(k,this.inv[k],"i")).join("")+'</div></div>';
  p.innerHTML=h;const put=id=>{const c=this.inv[id];this.take(id,c);S[id]=(S[id]||0)+c;const hi=this.hot.indexOf(id);if(hi>=0&&!this.inv[id])this.hot[hi]=0};
  p.onclick=e=>{if(e.target.closest("[data-x]")){this.closePanel();return}const a=e.target.closest("[data-a]"),o=e.target.closest("[data-o]"),i=e.target.closest("[data-i]");
   if(a&&a.dataset.a==="all"){for(const k of ks){this.give(k,S[k]);delete S[k]}}
   else if(a){for(const k of Object.keys(this.inv).map(Number))if(S[k]&&this.inv[k]>0)put(k)}
   else if(o){const id=+o.dataset.o;this.give(id,S[id]);delete S[id]}
   else if(i){const id=+i.dataset.i;if(!S[id]&&ks.length>=n){toast("✕");return}put(id)}else return;
   beep(500,500,.03,"square",.03);this.refreshHand();this.drawHud();this.renderStore(p,T)}},
 /* villagers have a job each (kept with the villager), and a trade screen: what they want and what they give for it, paid in gold ingots; each offer runs out after a few trades and comes back later */
 JOBS:[
  {k:"farmer",en:"Farmer",tr:"Çiftçi",ic:109,t:[[[107,6],[103,1]],[[108,8],[103,1]],[[103,1],[109,4]],[[103,2],[119,1]]]},
  {k:"fisher",en:"Fisherman",tr:"Balıkçı",ic:127,t:[[[126,6],[103,1]],[[103,1],[127,4]],[[103,3],[128,1]]]},
  {k:"smith",en:"Blacksmith",tr:"Demirci",ic:122,t:[[[101,10],[103,1]],[[102,4],[103,1]],[[103,3],[122,1]],[[103,5],[112,1]],[[103,12],[104,1]]]},
  {k:"cleric",en:"Cleric",tr:"Rahip",ic:116,t:[[[124,4],[103,1]],[[103,2],[116,1]],[[103,2],[117,1]],[[103,4],[139,1]]]},
  {k:"butcher",en:"Butcher",tr:"Kasap",ic:106,t:[[[105,6],[103,1]],[[103,1],[106,4]],[[103,1],[7,8]]]},
  {k:"carpenter",en:"Carpenter",tr:"Marangoz",ic:129,t:[[[100,16],[103,1]],[[103,2],[129,1]],[[103,3],[130,1]],[[103,4],[131,1]]]},
  {k:"librarian",en:"Librarian",tr:"Kütüphaneci",ic:23,t:[[[100,24],[103,1]],[[103,3],[23,1]],[[103,1],[7,16]]]},
  {k:"shepherd",en:"Shepherd",tr:"Çoban",ic:47,t:[[[47,12],[103,1]],[[103,1],[47,4]],[[103,3],[131,1]]]},
  {k:"armorer",en:"Armorer",tr:"Zırhçı",ic:142,t:[[[101,8],[103,1]],[[103,6],[142,1]]]},
  {k:"mason",en:"Mason",tr:"Taşçı",ic:36,t:[[[12,20],[103,1]],[[103,1],[36,8]],[[103,1],[20,8]]]}],
 /* each job wears its own clothes over the villager: a straw hat, a fisher's cap, a smith's black apron, a cleric's purple robe, a butcher's white apron... */
 dressVillager(g,k){const C={farmer:[0xd8b04a,0x7a5a2a,1],fisher:[0x6b4a2b,0x2f6a8a,2],smith:[0x222222,0x222222,0],cleric:[0x6a2a8a,0x6a2a8a,0],butcher:[0xeeeeee,0xb03030,3],carpenter:[0x8a5a2a,0x5a3a1a,0],librarian:[0xa02020,0xe8e0c0,2],shepherd:[0xe8e8e8,0x8a6a4a,1],armorer:[0x555555,0x333333,4],mason:[0x8a8a8a,0x5a5a5a,0]}[k];if(!C)return;
  const M=c=>new THREE.MeshLambertMaterial({color:c}),B=(w,h,d,x,y,z,c)=>{const m=new THREE.Mesh(new THREE.BoxGeometry(w/16,h/16,d/16),M(c));m.position.set(x/16,y/16,z/16);g.add(m);return m};
  B(8.6,10,.6,0,15,3.35,C[0]);/* apron or robe front */if(k==="cleric")B(8.8,12.4,6.6,0,18,0,C[0]);
  if(C[2]===1){B(13,.8,13,0,34.4,0,C[0]);B(8.6,2.2,8.6,0,35.6,0,C[0]);B(8.8,.7,8.8,0,34.9,0,C[1])}/* straw hat with a band */
  else if(C[2]===2){B(8.8,1.6,8.8,0,34.8,0,C[1]);B(8.8,.6,4,0,34.2,5.6,C[1])}/* cap with a peak */
  else if(C[2]===3){B(8.8,2,8.8,0,35,0,0xffffff)}/* butcher's white cap */
  else if(C[2]===4){B(9,3,9,0,35,0,0x777777)}/* armorer's helmet */},
 jobOf(e){if(e.job==null){const p=e.mesh&&e.mesh.position;e.job=p?Math.abs(Math.floor(p.x)*73856093^Math.floor(p.z)*19349663)%this.JOBS.length:Math.floor(Math.random()*this.JOBS.length)}return this.JOBS[e.job]},
 renderTrade(p,T){const e=this._trader;if(!e){this.closePanel();return}const J=this.jobOf(e),now=Date.now();
  if(!e.uses||now-(e.restock||0)>180000){e.uses=J.t.map(()=>0);e.restock=now}
  const cell=(id,c)=>'<div class="it" title="'+this.nameOf(id)+'"><img src="'+this.icon3(id)+'"><b>'+(c>1?c:"")+'</b></div>';
  let h='<div class="w"><h3><img src="'+this.icon3(J.ic)+'" style="width:22px;height:22px;vertical-align:middle;image-rendering:pixelated"> '+T(J.en,J.tr)+' <button data-x="1">✕</button></h3>';
  J.t.forEach(([g,r],i)=>{const left=8-e.uses[i],ok=left>0&&(this.inv[g[0]]||0)>=g[1];
   h+='<div data-tr="'+i+'" style="display:flex;align-items:center;gap:10px;margin:6px 0;padding:4px 8px;border-radius:6px;background:rgba(0,0,0,.25);cursor:pointer;opacity:'+(ok?1:.45)+'">'+cell(g[0],g[1])+'<span style="font-size:20px">➜</span>'+cell(r[0],r[1])+'<span style="margin-left:auto;font-size:12px">'+(left>0?left+"×":T("Sold out","Tükendi"))+'</span></div>'});
  h+='<div style="margin-top:8px;font-size:13px"><img src="'+this.icon3(103)+'" style="width:18px;height:18px;vertical-align:middle;image-rendering:pixelated"> '+(this.inv[103]||0)+'</div></div>';
  p.innerHTML=h;
  p.onclick=ev=>{if(ev.target.closest("[data-x]")){this.closePanel();return}const r=ev.target.closest("[data-tr]");if(!r)return;const i=+r.dataset.tr,[g,o]=J.t[i];
   if(8-e.uses[i]<=0||!this.take(g[0],g[1])){beep(140,120,.06,"square",.03);return}
   this.give(o[0],o[1]);e.uses[i]++;this.stat&&this.stat("traded");toast("🤝 +"+o[1]+" "+this.nameOf(o[0]));beep(660,90,.06,"triangle",.05);this.refreshHand();this.drawHud();this.renderTrade(p,T)}},
 /* waystones: each one found is remembered; from any of them the player steps to another in the same world */
 renderWay(p,T){const S=this.stores||{},dm=this.dim||"o",P=this.pl,L=Object.keys(S).filter(k=>k.startsWith("ws:"+dm+":")).map(k=>{const[x,y,z]=k.split(":")[2].split(",").map(Number);return{k,x,y,z,n:S[k].n}}).filter(w=>this.get(w.x,w.y,w.z)===1213||!this.chunks[Math.floor(w.x/16)+","+Math.floor(w.z/16)]);
  let h='<div class="w"><h3><span><img src="'+this.icon3(1213)+'" style="width:22px;height:22px;vertical-align:middle;image-rendering:pixelated"> '+T("Waystones","Işınlanma taşları")+'</span><button data-x="1">✕</button></h3>';
  for(const w of L){const here=w.x+","+w.y+","+w.z===this._ws,d=Math.round(Math.hypot(w.x-P.x,w.z-P.z));h+='<div data-go="'+w.k+'" style="display:flex;align-items:center;gap:10px;margin:5px 0;padding:6px 10px;border-radius:6px;background:rgba(0,0,0,'+(here?.1:.25)+');cursor:pointer;opacity:'+(here?.5:1)+'"><b>#'+w.n+'</b><span>'+w.x+", "+w.y+", "+w.z+'</span><span style="margin-left:auto">'+(here?"📍":d+" m")+'</span></div>'}
  p.innerHTML=h+'</div>';
  p.onclick=ev=>{if(ev.target.closest("[data-x]")){this.closePanel();return}const g=ev.target.closest("[data-go]");if(!g)return;const[x,y,z]=g.dataset.go.split(":")[2].split(",").map(Number);if(x+","+y+","+z===this._ws)return;
   this.closePanel();P.x=x+1.5;P.z=z+.5;P.y=y+2.7;P.vy=0;P.fallY=P.y;beep(400,1200,.4,"sine",.06);this._shake=.3;this.stat("warped")}},
 /* the transmutation table: anything burnt turns into EMC and is learnt; anything learnt can be made again for its EMC */
 EMCV:{2:1,3:1,12:1,9:1,14:4,1:1,4:32,6:8,100:4,101:128,102:256,103:2048,104:8192,105:64,25:64,15:128,16:256,17:2048,18:8192,37:64,47:16},
 emcOf(id){if(this.EMCV[id]!=null)return this.EMCV[id];const B=this.B[id];if(B){if(B.h<0||B.portal||B.liquid)return 0;return Math.max(1,Math.round((B.h||1)*4))}return this.I&&this.I[id]?16:0},
 renderEmc(p,T){const st=this.st=this.st||{},K=st.emcK=st.emcK||{},E=Math.floor(st.emc||0),cell=(id,n,a,v)=>'<div class="it" data-'+a+'="'+id+'" title="'+this.nameOf(id)+' · '+v+'"><img src="'+this.icon3(id)+'"><b>'+(n>1?n:"")+'</b></div>';
  const mine=Object.keys(this.inv).map(Number).filter(k=>this.inv[k]>0&&this.emcOf(k)>0),know=Object.keys(K).map(Number).sort((a,b)=>this.emcOf(a)-this.emcOf(b));
  let h='<div class="w"><h3><span><img src="'+this.icon3(1211)+'" style="width:22px;height:22px;vertical-align:middle;image-rendering:pixelated"> EMC <b style="color:#ffd84a">'+E.toLocaleString()+'</b></span><button data-x="1">✕</button></h3>';
  h+='<div style="font-size:12px;margin:4px 0">🔥</div><div class="g" style="grid-template-columns:repeat(9,38px)">'+mine.map(k=>cell(k,this.inv[k],"burn",this.emcOf(k))).join("")+'</div>';
  h+='<div style="font-size:12px;margin:8px 0 4px">✨</div><div class="g" style="grid-template-columns:repeat(9,38px)">'+know.map(k=>{const v=this.emcOf(k);return '<div style="opacity:'+(E>=v?1:.35)+'">'+cell(k,1,"make",v)+'</div>'}).join("")+'</div></div>';
  p.innerHTML=h;
  p.onclick=ev=>{if(ev.target.closest("[data-x]")){this.closePanel();return}const b=ev.target.closest("[data-burn]"),m=ev.target.closest("[data-make]");
   if(b){const id=+b.dataset.burn,v=this.emcOf(id);if(this.take(id,1)){st.emc=(st.emc||0)+v;K[id]=1;beep(300,80,.15,"sawtooth",.04)}}
   else if(m){const id=+m.dataset.make,v=this.emcOf(id);if((st.emc||0)>=v){st.emc-=v;this.give(id,1);beep(700,1100,.1,"triangle",.05)}else beep(140,120,.06,"square",.03)}
   else return;this.refreshHand();this.drawHud();this.renderEmc(p,T)}},
 /* quarries dig a 7×7 shaft under themselves, one block every half second while they have fuel; what they dig waits inside */
 quarryTick(dt){const S=this.stores;if(!S)return;this._qt=(this._qt||0)+dt;if(this._qt<.5)return;this._qt=0;
  for(const key of Object.keys(S)){if(!key.startsWith("qs:"))continue;const q=S[key],[x,y,z]=key.slice(3).split(",").map(Number);if(this.get(x,y,z)!==1212){delete S[key];continue}if(q.f<=0)continue;
   for(let tries=0;tries<49*4;tries++){const L=Math.floor(q.n/49),i=q.n%49,X=x-3+i%7,Z=z-3+Math.floor(i/7),Y=y-1-L;if(Y<1){q.f=0;break}q.n++;
    const t=this.get(X,Y,Z);if(!t||t===13||t===1212||this.B[t]?.liquid||this.B[t]?.portal)continue;
    this.set(X,Y,Z,0);const B=this.B[t],d=B&&B.drop!=null?B.drop:t;if(d){const it=S["q:"+x+","+y+","+z]=S["q:"+x+","+y+","+z]||{};it[d]=(it[d]||0)+1}q.f--;
    if(Math.hypot(X-this.pl.x,Z-this.pl.z)<24&&Math.random()<.4)this.sfx(this.matOf(t),.5,.05);break}}},
 spill(k){const S=this.stores&&this.stores[k];if(!S)return;for(const id in S)if(S[id]>0)this.give(+id,S[id]);delete this.stores[k]},
 /* ---------- dimensions: Nether, End and Aether, each its own saved world; portals carry you and your things ---------- */
 travel(to){const T=(e,t)=>typeof tr==="function"?tr(e,t):e;if(this._trv)return;this._trv=true;
  this._carry={inv:this.inv,hot:this.hot,cr:this.creative,pl:Object.assign({},this.pl)};
  const from=this.dim||"o",target=from===to?"o":to;if(from==="o")this.portal={x:Math.floor(this.pl.x),y:Math.floor(this.pl.y-1.62),z:Math.floor(this.pl.z)};
  cv3d.style.transition="filter .6s";cv3d.style.filter="brightness(0) saturate(3)";beep(90,40,1.2,"sawtooth",.08);
  setTimeout(()=>{this.save();this.destroy(true);this.dim=target;try{localStorage.setItem("vxDim",target)}catch(e){}this.pl=null;this.init();this._trv=false;cv3d.style.filter="";
   toast(target==="n"?"🔥 Nether":target==="e"?"🌌 The End":target==="a"?"☁️ Aether":target==="t"?"🌲 "+T("Twilight Forest","Alacakaranlık Ormanı"):target==="d"?"⚔️ "+T("Dungeons","Zindanlar"):"🌍 "+T("Overworld","Dünya"))},650)},
 /* light a frame: flint and steel on obsidian makes a Nether portal, a water bottle on glowstone an Aether portal */
 lightFrame(x,y,z,frame,fill){for(const ax of[[1,0],[0,1]]){for(let ox=-3;ox<=0;ox++)for(let oy=-4;oy<=0;oy++){const bx=x+ax[0]*ox,bz=z+ax[1]*ox,by=y+oy;
    // a frame 4 wide, 5 tall with a 2x3 inside
    let ok=true;const inside=[];for(let i=0;i<4&&ok;i++)for(let j=0;j<5&&ok;j++){const X=bx+ax[0]*i,Z=bz+ax[1]*i,Y=by+j,edge=i===0||i===3||j===0||j===4,corner=(i===0||i===3)&&(j===0||j===4);
     const b=this.get(X,Y,Z);if(corner)continue;if(edge){if(b!==frame)ok=false}else{if(b&&!this.B[b]?.cross&&b!==fill)ok=false;inside.push([X,Y,Z])}}
    if(ok){inside.forEach(p=>this.set(p[0],p[1],p[2],fill));this.remeshAround(bx,bz);beep(200,600,.5,"sine",.06);return true}}}return false},
 remeshAround(x,z){const c=this.CH;for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++){const cx=Math.floor(x/c)+a,cz=Math.floor(z/c)+b;if(this.chunks[cx+","+cz])this.buildChunk(cx,cz)}},
 portalAt(x,y,z,t,w,h,ax){for(let i=0;i<w+2;i++)for(let j=0;j<h+2;j++){const X=x+(ax?0:i),Z=z+(ax?i:0),edge=i===0||i===w+1||j===0||j===h+1;this.set(X,y+j,Z,edge?(t===56?25:t===75?43:t===249?32:58):t)}},
 dimLook(){const d=this.dim||"o";this.scene.background=this._skyC;
  if(d==="n"){this.scene.fog=new THREE.Fog(0x3a0b06,6,38)}else if(d==="e"){this.scene.fog=new THREE.Fog(0x0b0812,14,60)}else if(d==="a"){this.scene.fog=new THREE.Fog(0xbfe2ff,30,80)}else if(d==="t"){this.scene.fog=new THREE.Fog(0x24382f,12,52)}},
 genBase(){const S=this.S;this.cks.clear();this.cs.clear();this.loadedK.clear();this.rdone.clear();this.pend=null;this._lcx=NaN;for(let a=0;a<6;a++)for(let b=0;b<6;b++){const k=a*65536+b;this.cks.set(k,new Uint16Array(256*this.SH));this.cs.set(k,2);this.cmod.add(k)}this.furn=[];this.dungeons=[];this.lakes=[];this.village=null;this.harbour=null;this.mines=[];PerlinNoise.init();return(a,b)=>PerlinNoise.noise2D(a,b)},
 /* the Nether: a closed cave of netherrack with lava seas, soul sand, glowstone hanging from the roof, quartz, and a fortress bridge */
 genNether(){const S=this.S,SH=this.SH,N=this.genBase(),L=12;
  for(let x=0;x<S;x++)for(let z=0;z<S;z++){const f=Math.round(10+N(x*.06,z*.06)*6+N(x*.15,z*.15)*2),c=Math.round(SH-6-N(x*.05+50,z*.05)*7-Math.max(0,N(x*.09+9,z*.09)*10));
   for(let y=0;y<SH;y++){let t=0;if(y===0||y===SH-1)t=13;else if(y<=f||y>=c)t=y<=f&&N(x*.1+200,z*.1)>.35?53:52;else if(y<=L)t=37;this.set(x,y,z,t)}
   if(N(x*.12+300,z*.12+300)>.45)for(let k=0;k<randi(1,4);k++)this.set(x,c-1-k,z,43)}
   /* biomes: crimson and warped forests with huge fungi, soul sand valleys with bone pillars, basalt deltas with magma; lava falls from the roof */
   const bio=(x,z)=>{const a=N(x*.025+700,z*.025+700),b=N(x*.025-400,z*.025+90);return a>.18?"c":a<-.18?"w":b>.1?"s":b<-.15?"b":"n"};
   const top=(x,z)=>{for(let y=SH-12;y>1;y--){const t=this.get(x,y,z);if((t===52||t===53||t===155||t===156)&&!this.get(x,y+1,z))return y}return -1};
   for(let x=0;x<S;x++)for(let z=0;z<S;z++){const y=top(x,z);if(y<=L)continue;const B=bio(x,z);
    if(B==="c"){this.set(x,y,z,155);if(Math.random()<.05)this.set(x,y+1,z,29)}
    else if(B==="w"){this.set(x,y,z,156);if(Math.random()<.05)this.set(x,y+1,z,31)}
    else if(B==="s"){this.set(x,y,z,53)}
    else if(B==="b"){this.set(x,y,z,Math.random()<.12?163:162);if(Math.random()<.05){const h=randi(1,4);for(let k=1;k<=h;k++)this.set(x,y+k,z,162)}}}
   const fungus=(x,z,y,st,wt)=>{const h=randi(5,8),r=randi(2,3);for(let k=1;k<=h;k++)this.set(x,y+k,z,st);
    for(let i=-r;i<=r;i++)for(let j=-r;j<=r;j++)for(let k=0;k<=1;k++){if(i*i+j*j>r*r+1||k===1&&i*i+j*j>(r-1)*(r-1)+1)continue;const X=x+i,Z=z+j,Y=y+h-k+1;if(!this.get(X,Y,Z))this.set(X,Y,Z,Math.random()<.08?161:wt)}
    for(let i=-r;i<=r;i++)for(let j=-r;j<=r;j++)if((Math.abs(i)===r||Math.abs(j)===r)&&Math.random()<.35){const X=x+i,Z=z+j;for(let k=0;k<randi(1,3);k++){const Y=y+h-k;if(!this.get(X,Y,Z))this.set(X,Y,Z,wt)}}};
   for(let n=0;n<90;n++){const x=randi(4,S-5),z=randi(4,S-5),y=top(x,z),B=bio(x,z);if(y<=L||y>SH-16)continue;
    if(B==="c")fungus(x,z,y,157,159);else if(B==="w")fungus(x,z,y,158,160);
    else if(B==="s"&&Math.random()<.4){const h=randi(4,8);for(let k=1;k<=h;k++)this.set(x,y+k,z,97);for(let k=0;k<3;k++)this.set(x+k-1,y+h,z,97)}}
   for(let n=0;n<10;n++){const x=randi(3,S-4),z=randi(3,S-4);let c=-1;for(let y=SH-2;y>L;y--)if(!this.get(x,y,z)){c=y;break}if(c<0)continue;this.set(x,c+1,z,37);for(let y=c;y>0&&!this.get(x,y,z);y--)this.set(x,y,z,37)}
  for(let i=0;i<70;i++){let x=randi(1,S-2),y=randi(8,SH-8),z=randi(1,S-2);for(let k=0;k<5;k++){if(this.get(x,y,z)===52)this.set(x,y,z,55);x+=randi(-1,1);y+=randi(-1,1);z+=randi(-1,1)}}
  // a nether-brick fortress bridge across the lava with a room at its middle
  const bz=randi(20,S-21),by=22;for(let x=4;x<S-4;x++){for(let q=-2;q<=2;q++){this.set(x,by,bz+q,54);for(let yy=by+1;yy<by+5;yy++)this.set(x,yy,bz+q,0)}this.set(x,by+1,bz-2,54);this.set(x,by+1,bz+2,54);if(x%8===0)for(let yy=1;yy<by;yy++){this.set(x,yy,bz-1,54);this.set(x,yy,bz+1,54)}}
  const mx=S>>1;for(let i=-4;i<=4;i++)for(let j=-4;j<=4;j++)for(let k=0;k<=5;k++){const e=Math.abs(i)===4||Math.abs(j)===4||k===5;this.set(mx+i,by+k,bz+j,e?54:k===0?54:0)}
  for(const q of[-4,4]){this.set(mx+q,by+1,bz,0);this.set(mx+q,by+2,bz,0)}this.set(mx,by+1,bz,60===0?0:43);this.set(mx-2,by+1,bz-2,34);this.set(mx+2,by+1,bz+2,35);
  // the way home: a lit portal on a netherrack shelf
  const px=randi(10,S-14),pz=randi(10,S-14);let py=10;for(let y=SH-10;y>12;y--)if(this.get(px,y,pz)===52&&!this.get(px,y+1,pz)){py=y+1;break}
  for(let i=-2;i<=5;i++)for(let j=-2;j<=3;j++){this.set(px+i,py-1,pz+j,52);for(let yy=py;yy<py+6;yy++)this.set(px+i,yy,pz+j,0)}
  this.portalAt(px,py,pz,56,2,3,false);this.portal={x:px+1,y:py,z:pz+1};this.hm=new Int16Array(S*S)},
 /* the End: a pale island of end stone over the void, obsidian pillars with glowing tops, the dragon egg, and the portal home */
 genEnd(){const S=this.S,N=this.genBase(),c=S/2;
  for(let x=0;x<S;x++)for(let z=0;z<S;z++){const d=Math.hypot(x-c,z-c)/(S*.42)+N(x*.08,z*.08)*.15;if(d>1)continue;const top=24+Math.round(N(x*.05,z*.05)*2),bot=Math.round(24-(1-d)*14);for(let y=bot;y<=top;y++)this.set(x,y,z,57)}
  for(let k=0;k<8;k++){const a=k/8*Math.PI*2,r=S*.27,x=Math.round(c+Math.cos(a)*r),z=Math.round(c+Math.sin(a)*r),h=randi(8,16),w=randi(1,2);for(let y=24;y<24+h;y++)for(let i=-w;i<=w;i++)for(let j=-w;j<=w;j++)if(i*i+j*j<=w*w+1)this.set(x+i,y,z+j,25);this.set(x,24+h,z,43)}
  for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++)this.set(c+i,25,c+j,13);this.set(c,26,c,13);this.set(c,27,c,13);this.set(c,28,c,60);
  this.portalAt(c+8,25,c,59,2,3,true);for(let i=0;i<4;i++)this.set(c+8,25,c+i,58);this.portal={x:c+6,y:this.top(c+6,c+1)+1,z:c+1};this.hm=new Int16Array(S*S)},
 /* the Aether: floating islands of aether grass and holystone with skyroot and golden oak, aerclouds, quicksoil and its own ores */
 genAether(){const S=this.S,N=this.genBase();
  const isl=[];for(let i=0;i<9;i++)isl.push({x:randi(10,S-11),z:randi(10,S-11),y:randi(18,34),r:randi(6,12)});isl[0]={x:S/2,z:S/2,y:26,r:13};
  for(const I of isl){for(let x=I.x-I.r-2;x<=I.x+I.r+2;x++)for(let z=I.z-I.r-2;z<=I.z+I.r+2;z++){const d=Math.hypot(x-I.x,z-I.z)/I.r+N(x*.15,z*.15)*.2;if(d>1||x<1||z<1||x>S-2||z>S-2)continue;
    const dep=Math.round((1-d)*I.r*.9)+1,top=I.y+Math.round(N(x*.1+5,z*.1)*1.5);for(let y=top-dep;y<=top;y++)this.set(x,y,z,y===top?(d>.85&&Math.random()<.5?71:61):y>top-3?62:(Math.random()<.04?72:Math.random()<.02?73:Math.random()<.006?74:63))
    if(d<.8&&Math.random()<.03&&!this.get(x,top+1,z)){const th=randi(4,6),gold=Math.random()<.2;for(let j=1;j<=th;j++)this.set(x,top+j,z,65);for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)for(let c2=th-1;c2<=th+1;c2++)if(Math.abs(a)+Math.abs(b)+(c2>th?1:0)<=3&&!this.get(x+a,top+c2,z+b))this.set(x+a,top+c2,z+b,gold?76:66)}}}
  for(let i=0;i<16;i++){const x=randi(4,S-10),z=randi(4,S-10),y=randi(12,40),t=Math.random()<.2?70:Math.random()<.25?69:68;for(let a=0;a<randi(4,8);a++)for(let b=0;b<randi(3,6);b++)if(!this.get(x+a,y,z+b))this.set(x+a,y,z+b,t)}
  const c=S/2;let ty=26;for(let y=40;y>10;y--)if(this.get(c+3,y,c)){ty=y+1;break}this.portalAt(c+3,ty,c,75,2,3,true);this.portal={x:c+1,y:this.top(c+1,c+1)+1,z:c+1};this.hm=new Int16Array(S*S)},
 /* the Twilight Forest: always dusk, rolling hills of twilight grass under a roof of canopy trees, fireflies and glowing mushrooms, a hedge maze of mazestone and a ruined tower */
 genTwilight(){const S=this.S,N=this.genBase(),c=S/2;
  const H=(x,z)=>18+Math.round(N(x*.035,z*.035)*4+N(x*.11+40,z*.11)*1.5);
  for(let x=0;x<S;x++)for(let z=0;z<S;z++){const h=H(x,z);this.set(x,0,z,13);for(let y=1;y<=h;y++)this.set(x,y,z,y===h?227:y>h-4?2:(Math.random()<.01?17:3))}
  // small dark lakes
  for(let k=0;k<3;k++){const lx=randi(12,S-12),lz=randi(12,S-12),r=randi(4,7);if(Math.hypot(lx-c,lz-c)<16)continue;for(let x=lx-r;x<=lx+r;x++)for(let z=lz-r;z<=lz+r;z++){const d=Math.hypot(x-lx,z-lz)/r;if(d>1)continue;const h=H(x,z),dep=Math.round((1-d)*3)+1;for(let y=h-dep+1;y<=h;y++)this.set(x,y,z,y>=h-dep+1&&y>h-1-dep?10:10);this.set(x,h-dep,z,2)}}
  // the hedge maze: corridors cut in mazestone, walls of maze bricks
  const mx=10,mz=S-30,cells=5,cw=4,gy=H(mx+10,mz+10);const vis={},walls=new Set();
  for(let x=0;x<=cells*cw;x++)for(let z=0;z<=cells*cw;z++){for(let y=gy-1;y<=gy+4;y++)this.set(mx+x,y,mz+z,y===gy-1?244:y===gy+4?0:245)}
  const carve=(i,j)=>{vis[i+","+j]=1;const ds=[[1,0],[-1,0],[0,1],[0,-1]].sort(()=>Math.random()-.5);
   for(let x=1;x<cw;x++)for(let z=1;z<cw;z++)for(let y=gy;y<=gy+3;y++)this.set(mx+i*cw+x,y,mz+j*cw+z,0);
   for(const[a,b]of ds){const ni=i+a,nj=j+b;if(ni<0||nj<0||ni>=cells||nj>=cells||vis[ni+","+nj])continue;
    for(let q=1;q<cw;q++)for(let y=gy;y<=gy+3;y++){const X=a?mx+(a>0?(i+1)*cw:i*cw):mx+i*cw+q,Z=b?mz+(b>0?(j+1)*cw:j*cw):mz+j*cw+q;this.set(X,y,Z,0)}carve(ni,nj)}};
  carve(0,0);for(let y=gy;y<=gy+3;y++)for(let q=1;q<cw;q++)this.set(mx,y,mz+q,0);
  {const X=mx+(cells-1)*cw+2,Z=mz+(cells-1)*cw+2;this.set(X,gy,Z,36);this.set(X,gy+1,Z,35);this.set(X+1,gy,Z,248);this.set(X-1,gy,Z,34)}
  // a ruined tower of towerwood
  {const tx=S-22,tz=14,g=H(tx,tz);for(let y=g;y<g+18;y++)for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++){const ring=Math.max(Math.abs(a),Math.abs(b))===3;if(!ring){if((y-g)%6===0)this.set(tx+a,y,tz+b,246);else if(this.get(tx+a,y,tz+b)!==246)this.set(tx+a,y,tz+b,0);continue}
    if(y>g+12&&Math.random()<.4)continue;this.set(tx+a,y,tz+b,(a===0&&b===-3&&y<g+3)?0:Math.random()<.15?226:246)}
   for(let y=g+1;y<g+18;y+=3)this.set(tx+2,y,tz+2,247)}
  // trees: canopy giants, dark oaks, huge mushrooms, and the forest floor
  const blob=(cx,cy,cz,rx,ry,rz,L)=>{for(let a=-rx;a<=rx;a++)for(let b=-ry;b<=ry;b++)for(let q=-rz;q<=rz;q++){const d=a*a/(rx*rx+.01)+b*b/(ry*ry+.01)+q*q/(rz*rz+.01);if(d>1||(d>.7&&Math.random()<.35))continue;if(!this.get(cx+a,cy+b,cz+q))this.set(cx+a,cy+b,cz+q,L)}};
  const free=(x,z)=>!(x>mx-3&&x<mx+cells*cw+3&&z>mz-3&&z<mz+cells*cw+3)&&!(x>S-27&&z<20)&&Math.hypot(x-c,z-c)>7;
  for(let x=3;x<S-3;x++)for(let z=3;z<S-3;z++){if(!free(x,z))continue;const h=H(x,z);if(this.get(x,h,z)!==227||this.get(x,h+1,z))continue;const r=Math.random();
   if(r<.012){const th=randi(14,20);for(let j=1;j<=th;j++)this.set(x,h+j,z,242);for(let k=0;k<3;k++){const an=Math.random()*6.28,L=randi(3,5),by=h+th-randi(2,6);let ex=x,ez=x;for(let q=1;q<=L;q++){ex=Math.round(x+Math.cos(an)*q);ez=Math.round(z+Math.sin(an)*q);this.set(ex,by+(q>>1),ez,242)}blob(ex,by+(L>>1)+1,ez,3,1,3,243)}
    blob(x,h+th+1,z,5,2,5,243);if(Math.random()<.6)this.set(x+1,h+randi(2,5),z,247)}
   else if(r<.026){const th=randi(5,7);for(let a=0;a<2;a++)for(let b=0;b<2;b++)for(let j=1;j<=th;j++)this.set(x+a,h+j,z+b,224);blob(x,h+th+1,z,4,2,4,225)}
   else if(r<.03){const th=randi(4,7),cap=Math.random()<.5?91:90;for(let j=1;j<=th;j++)this.set(x,h+j,z,92);for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)if(Math.abs(a)+Math.abs(b)<4)this.set(x+a,h+th+1,z+b,cap)}
   else if(r<.06)this.set(x,h+1,z,31);else if(r<.068)this.set(x,h+1,z,248);else if(r<.075)this.set(x,h+1,z,247);else if(r<.082)this.set(x,h+1,z,r<.078?39:40);else if(r<.09)this.set(x,h+1,z,r<.086?29:28)}
  // the way home: a mossy portal near the middle
  const ph=H(c+3,c);for(let x=c-4;x<=c+6;x++)for(let z=c-4;z<=c+6;z++){const h=H(x,z);for(let y=h+1;y<=ph+6;y++)if(this.get(x,y,z)!==10)this.set(x,y,z,0);for(let y=h;y<ph;y++)this.set(x,y+1,z,2);if(this.get(x,ph,z)!==10)this.set(x,ph,z,227)}
  this.portalAt(c+3,ph,c,249,2,3,true);this.portal={x:c+1,y:this.top(c+1,c+1)+1,z:c+1};this.hm=new Int16Array(S*S)},
 /* water you look at, for drinking and filling bottles */
 waterAhead(){const d=new THREE.Vector3(0,0,-1).applyEuler(new THREE.Euler(this.pl.pitch,this.pl.yaw,0,"YXZ"));for(let t=.3;t<4.5;t+=.2){const x=this.pl.x+d.x*t,y=this.pl.y+d.y*t,z=this.pl.z+d.z*t,b=this.get(x,y,z);if(b===10)return true;if(b&&!this.B[b]?.cross)return false}return false},
 consume(h){const U=this.USE[h],P=this.pl,T=(e,t)=>typeof tr==="function"?tr(e,t):e;if(!U)return false;
  if(!U.drink&&U.f&&P.food>=20&&!U.hp&&!U.rg)return false;if(!this.take(h,1))return false;
  this.stat(U.drink?"drunk":"eaten");
  if(U.f)P.food=Math.min(20,P.food+U.f);if(U.w)P.water=Math.min(20,(P.water??20)+U.w);if(U.hp)P.hp=Math.min(20,P.hp+U.hp);
  this.eff=this.eff||{};if(U.sp){this.eff.sp=U.sp;toast("💨 "+T("Swiftness","Hız"))}if(U.rg)this.eff.rg=U.rg;
  if(U.ps&&Math.random()<U.ps){this.eff.ps=U.pt||6;toast("🤢 "+T("Poisoned","Zehirlendin"))}
  if(U.back)this.give(U.back,1);
  if(U.drink){beep(300,180,.15,"sine",.05);setTimeout(()=>beep(260,160,.12,"sine",.04),160)}else beep(200,400,.12,"sine",.05);
  this.drawHud();return true},
 effTick(dt){const P=this.pl,E=this.eff=this.eff||{};
  if(!this.creative){P.water=P.water??20;P.water=Math.max(0,P.water-dt*((IN.joyX||IN.joyY)?.018:.01));if(P.water<=0){this._th=(this._th||0)+dt;if(this._th>4){this._th=0;this.pl.hurt=0;this.damage(1)}}}
  if(E.ps>0){E.ps-=dt;this._pt=(this._pt||0)+dt;if(this._pt>1.25){this._pt=0;if(P.hp>1){P.hp-=1;beep(140,90,.1,"sawtooth",.04);this.drawHud()}}}
  if(E.rg>0){E.rg-=dt;if(P.hp<20)P.hp=Math.min(20,P.hp+dt*.8)}
  if(E.sp>0)E.sp-=dt;
  this._hudT=(this._hudT||0)+dt;if(this._hudT>1){this._hudT=0;this.drawHud()}},
 /* ---------- creatures ---------- */
 box(w,h,d,col,x,y,z,parent){const m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),new THREE.MeshLambertMaterial({color:col}));m.position.set(x,y,z);parent.add(m);return m},
 /* pixel skins drawn here: a base colour with a little noise, optional patches */
 pix(hex,spot,spotP){this._px=this._px||{};const k=hex+"_"+spot+"_"+spotP;if(this._px[k])return this._px[k];const c=document.createElement("canvas");c.width=c.height=8;const x=c.getContext("2d");
  const C=new THREE.Color(hex);for(let i=0;i<8;i++)for(let j=0;j<8;j++){const v=.86+Math.random()*.2;let r=C.r*v,g=C.g*v,b=C.b*v;
   if(spot!=null&&Math.random()<(spotP||0)){const S=new THREE.Color(spot);r=S.r;g=S.g;b=S.b}x.fillStyle="rgb("+(r*255|0)+","+(g*255|0)+","+(b*255|0)+")";x.fillRect(i,j,1,1)}
  const t=new THREE.CanvasTexture(c);t.magFilter=THREE.NearestFilter;t.minFilter=THREE.NearestFilter;t.generateMipmaps=false;return this._px[k]=t},
 pbox(w,h,d,hex,x,y,z,g,spot,sp){const m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),new THREE.MeshLambertMaterial({map:this.pix(hex,spot,sp)}));m.position.set(x,y,z);g.add(m);return m},
 leg(g,w,h,hex,x,z,top){const p=new THREE.Group();p.position.set(x,top,z);g.add(p);const m=this.pbox(w,h,w,hex,0,-h/2,0,p);(g.userData.legs=g.userData.legs||[]).push(p);return p},
 eyes(g,y,z,sx){for(const s of[-1,1]){this.box(.06,.06,.02,0x111111,s*sx,y,z,g);this.box(.04,.06,.021,0xffffff,s*(sx+.04),y,z,g)}},

 /* ---------- creatures drawn from the texture pack's own skins (mobs/*.png), boxes laid out as the skins expect ---------- */
 skinApply(){const t=this._mt&&this._mt.steve;if(!t)return;const im=new Image();im.onload=()=>{t.image=im;t.needsUpdate=true};im.src=localStorage.getItem("vxSkin")||"mobs/steve.png"},
 mtex(n){this._mt=this._mt||{};if(this._mt[n])return this._mt[n];const im=new Image(),t=new THREE.Texture(im);im.onload=()=>{t.needsUpdate=true};im.src=(n==="steve"&&localStorage.getItem("vxSkin"))||"mobs/"+n+".png";t.magFilter=THREE.NearestFilter;t.minFilter=THREE.NearestFilter;t.generateMipmaps=false;return this._mt[n]=t},
 /* one skin box: size in pixels (w,h,d), its corner on the skin (u,v), the skin's size; faces take their rectangles as the skin lays them out */
 mpart(g,tex,tw,th,w,h,d,u,v,x,y,z,grow,rx,ry,rz,alpha){grow=grow||0;const geo=new THREE.BoxGeometry((w+grow)/16,(h+grow)/16,(d+grow)/16),uv=geo.attributes.uv;
  const R=[[u+d+w,v+d,d,h],[u,v+d,d,h],[u+d,v,w,d],[u+d+w,v,w,d],[u+d,v+d,w,h],[u+2*d+w,v+d,w,h]];
  for(let f=0;f<6;f++){const r=R[f];for(let k=0;k<4;k++)uv.setXY(f*4+k,(r[0]+(k%2)*r[2])/tw,1-(r[1]+(k>>1)*r[3])/th)}
  const m=new THREE.Mesh(geo,new THREE.MeshLambertMaterial({map:this.mtex(tex),transparent:!!alpha,alphaTest:alpha?.1:.5,side:alpha?THREE.DoubleSide:THREE.FrontSide}));
  m.position.set(x/16,y/16,z/16);m.rotation.set(rx||0,ry||0,rz||0);m.castShadow=true;m.receiveShadow=true;g.add(m);return m},
 /* a leg that swings: a pivot at its top (px), the box hanging under it */
 mleg(g,tex,tw,th,w,h,d,u,v,x,top,z,grow){const p=new THREE.Group();p.position.set(x/16,top/16,z/16);g.add(p);this.mpart(p,tex,tw,th,w,h,d,u,v,0,-h/2,0,grow);(g.userData.legs=g.userData.legs||[]).push(p);return p},
 /* dinosaurs: rex and raptors roam the plains, forests and deserts by day; the Tyrant guards the boss arena */
 DINO:{rex:{hp:40,h:3.2,r:1.3,spd:2.4,dmg:8,reach:2.6,sc:1},raptor:{hp:14,h:1.5,r:.6,spd:4.4,dmg:3,reach:1.4,sc:.55},tyrant:{hp:180,h:5,r:2,spd:2.1,dmg:12,reach:3.8,sc:1.6}},
 dinoModel(kind){const g=new THREE.Group(),b=new THREE.Group();g.add(b);b.scale.setScalar(this.DINO[kind].sc);
  const col=kind==="rex"?0x56733a:kind==="raptor"?0x9a6b3a:0x5a2424,sp=kind==="rex"?0x3a5228:kind==="raptor"?0x4a2a12:0x1a0808,bel=kind==="tyrant"?0x8a5a4a:0xc8b48a;
  this.pbox(1,1,1.8,col,0,1.9,0,b,sp,.3);this.pbox(.8,.5,1.4,bel,0,1.5,.1,b);
  this.pbox(.7,.62,1,col,0,1.95,-1.3,b,sp,.3);this.pbox(.46,.42,1,col,0,1.85,-2.2,b,sp,.3);this.pbox(.26,.26,.9,col,0,1.75,-3,b,sp,.3);
  this.pbox(.66,.8,.6,col,0,2.45,1,b,sp,.3);
  const hd=new THREE.Group();hd.position.set(0,2.85,1.3);b.add(hd);
  this.pbox(.8,.62,1.15,col,0,0,.45,hd,sp,.25);
  const jaw=new THREE.Group();jaw.position.set(0,-.28,0);hd.add(jaw);this.pbox(.7,.22,1,bel,0,-.1,.45,jaw);
  for(let i=0;i<4;i++)for(const s of[-1,1])this.box(.06,.12,.06,0xf4efe0,s*.3,-.36,.2+i*.22,hd);
  const ey=kind==="tyrant"?0xff2a10:0xf2d020;for(const s of[-1,1]){const e=this.box(.06,.12,.14,ey,s*.41,.12,.55,hd);if(kind==="tyrant"&&e.material.emissive)e.material.emissive.setHex(0x801000)}
  if(kind==="raptor")for(let i=0;i<5;i++)this.box(.08,.22,.2,0xc8452a,0,2.5+(i<2?.25:0),-.6+i*.35,b);
  if(kind==="tyrant")for(let i=0;i<7;i++)this.box(.14,.34+(i%2)*.18,.14,0xe8e0c8,0,2.55,-2+i*.55,b);
  for(const s of[-1,1]){const a=new THREE.Group();a.position.set(s*.42,1.8,.75);a.rotation.x=.6;b.add(a);this.pbox(.14,.42,.14,col,0,-.2,0,a)}
  for(const s of[-1,1]){const l=this.leg(b,.42,1.5,col,s*.38,-.1,1.6);this.pbox(.46,.16,.7,bel,0,-1.5,.18,l)}
  g.userData.legs=b.userData.legs;g.userData.jaw=jaw;g.userData.head=hd;return g},
 spawnDino(){const P=this.pl,a=rand(0,6.28),r=rand(20,30),x=Math.floor(this.cl(P.x+Math.cos(a)*r)),z=Math.floor(this.cl(P.z+Math.sin(a)*r));
  if(!this.cks.has((x>>4)*65536+(z>>4)))return;if((this.villages||[]).some(v=>Math.hypot(v.x-x,v.z-z)<34))return;
  let bio=0;try{bio=this.colH(x,z)[1]}catch(e){}if(![0,1,3,6].includes(bio))return;const y=this.top(x,z);const t=this.get(x,y,z);if(this.B[t]?.liquid||y<=this.SEA)return;
  const kind=bio===1||bio===6?"raptor":Math.random()<.45?"rex":"raptor";const n=kind==="raptor"?randi(2,3):1;
  for(let i=0;i<n;i++)this.spawnAt(x+i,this.top(x+i,z)+1,z,kind)},
 bossBar(m){let el=this.hud&&this.hud.querySelector("#vxBoss");if(!this.hud)return;
  if(!m){if(el)el.remove();return}
  if(!el){el=document.createElement("div");el.id="vxBoss";el.style.cssText="position:absolute;left:50%;top:14px;transform:translateX(-50%);width:min(70vw,420px);text-align:center;font:bold 13px monospace;color:#fff;text-shadow:1px 1px 0 #3f3f3f;pointer-events:none;z-index:5";
   el.innerHTML='<div>'+(m.bname||"Tyrant")+'</div><div style="margin-top:3px;height:8px;background:#3a0c14;border:1px solid #000"><i style="display:block;height:100%;background:linear-gradient(#ff5a8a,#b0103a);width:100%"></i></div>';this.hud.appendChild(el)}
  el.querySelector("i").style.width=Math.max(0,m.hp/m.max*100)+"%"},
 mobModel(kind){if(this.DINO[kind])return this.dinoModel(kind);const g=new THREE.Group(),Q=-Math.PI/2;
  if(kind==="pig"){const T="pig",P=(...a)=>this.mpart(g,T,64,32,...a);
   P(10,16,8,28,8,0,10,-2,0,Q);P(8,8,8,0,0,0,12,10);P(4,3,1,16,16,0,10.5,15.5);
   for(const[a,b]of[[-3,-7],[3,-7],[-3,5],[3,5]])this.mleg(g,T,64,32,4,6,4,0,16,a,6,b)}
  else if(kind==="cow"){const T="cow",P=(...a)=>this.mpart(g,T,64,32,...a);
   P(12,18,10,18,4,0,17,-1,0,Q);P(8,8,6,0,0,0,21,11);P(1,3,1,22,0,-4.5,25.5,10);P(1,3,1,22,0,4.5,25.5,10);
   for(const[a,b]of[[-4,-7],[4,-7],[-4,6],[4,6]])this.mleg(g,T,64,32,4,12,4,0,16,a,12,b)}
  else if(kind==="sheep"||kind==="goat"){const T="sheep",P=(...a)=>this.mpart(g,T,64,32,...a);
   P(8,16,6,28,8,0,15,-2,0,Q);P(6,6,8,0,0,0,19,10);
   for(const[a,b]of[[-3,-5],[3,-5],[-3,7],[3,7]])this.mleg(g,T,64,32,4,12,4,0,16,a,12,b);
   if(kind==="sheep"){const F=(w,h,d,u,v,x,y,z,gr,rx)=>this.mpart(g,"sheep_fur",64,32,w,h,d,u,v,x,y,z,gr,rx,0,0,true);F(8,16,6,28,8,0,15,-2,3.5,Q);F(6,6,6,0,0,0,19,9,1.2)}}
  else if(kind==="hen"){const T="chicken",P=(...a)=>this.mpart(g,T,64,32,...a);
   P(6,8,6,0,9,0,8,0,0,Q);P(4,6,3,0,0,0,13,4.5);P(4,2,2,14,0,0,13.5,7.5);P(2,2,2,14,4,0,11,6.5);P(1,4,6,24,13,-3.5,9,0);P(1,4,6,24,13,3.5,9,0);
   for(const[a,b]of[[-2,-1],[2,-1],[-2,1],[2,1]])this.mleg(g,T,64,32,3,5,3,26,0,a,5,b*.1)}
  else if(kind==="villager"){const T="villager",P=(...a)=>this.mpart(g,T,64,64,...a);
   P(8,12,6,16,20,0,18,0);P(8,18,6,0,38,0,15,0,1);P(8,10,8,0,0,0,29,0);P(2,4,2,24,0,0,27,5);P(8,4,4,40,38,0,20,4,2.6,-.75);
   this.mleg(g,T,64,64,4,12,4,0,22,-2,12,0);this.mleg(g,T,64,64,4,12,4,0,22,2,12,0);g.scale.setScalar(.9)}
  else if(kind==="wraith"){const T="zombie",P=(...a)=>this.mpart(g,T,64,64,...a);
   P(8,8,8,0,0,0,28,0);P(8,12,4,16,16,0,18,0);
   for(const[x,u,v]of[[-6,40,16],[6,32,48]]){const p=new THREE.Group();p.position.set(x/16,24/16,0);p.rotation.x=-Math.PI/2+.1;g.add(p);this.mpart(p,T,64,64,4,12,4,u,v,0,-6,0)}
   for(const[x,u,v]of[[-2,0,16],[2,16,48]]){const p=new THREE.Group();p.position.set(x/16,12/16,0);g.add(p);this.mpart(p,T,64,64,4,12,4,u,v,0,-6,0)}
   g.scale.setScalar(1.15)}
  else if(kind==="crawler"){const T="spider",P=(...a)=>this.mpart(g,T,64,32,...a);
   P(6,6,6,0,0,0,9,0);P(8,8,8,32,4,0,9,9);P(10,8,12,0,12,0,9,-11);
   for(let i=0;i<4;i++)for(const s of[-1,1]){const p=new THREE.Group(),sp=[.7,.25,-.25,-.7][i];p.position.set(s*4/16,9/16,(3-i*2)/16);p.rotation.set(0,s*sp,s*-.5);g.add(p);this.mpart(p,T,64,32,16,2,2,18,0,s*8,0,0)}
   g.scale.setScalar(.9)}
  else if(kind==="golem"){const T="iron_golem",P=(...a)=>this.mpart(g,T,128,128,...a);
   P(18,12,11,0,40,0,27,0);P(9,5,6,0,70,0,18.5,0);P(8,10,8,0,0,0,37,2);P(2,4,2,24,0,0,35,7);
   P(4,30,6,60,21,-11,18,0);P(4,30,6,60,58,11,18,0);P(6,16,5,37,0,-5,8,0);P(6,16,5,60,0,5,8,0)}
  else if(kind==="steve"||kind==="herobrine"){const T=kind,P=(...a)=>this.mpart(g,T,64,64,...a);
   P(8,8,8,0,0,0,28,0);P(8,12,4,16,16,0,18,0);P(8,12,4,16,32,0,18,0,.5);
   for(const[x,u,v]of[[-6,40,16],[6,32,48]]){const p=new THREE.Group();p.position.set(x/16,24/16,0);g.add(p);this.mpart(p,T,64,64,4,12,4,u,v,0,-6,0);(g.userData.legs=g.userData.legs||[]).push(p)}
   for(const[x,u,v]of[[-2,0,16],[2,16,48]])this.mleg(g,T,64,64,4,12,4,u,v,x,12,0)}
  return g},
 makeAnimal(kind){if(this.CRIT[kind])return this.critter(kind);if(kind==="boar")kind="pig";if(this.mobModel&&["pig","cow","sheep","goat","hen"].includes(kind))return this.mobModel(kind);const g=new THREE.Group();
  if(kind==="cow"){this.pbox(.62,.56,1.05,0xf2efe8,0,.86,0,g,0x2a2622,.38);this.pbox(.42,.4,.32,0xf2efe8,0,1.02,.66,g,0x2a2622,.3);this.pbox(.3,.16,.08,0xe8a8a0,0,.9,.83,g);this.eyes(g,1.08,.83,.1);
   this.box(.06,.14,.06,0xe8e0c8,-.2,1.26,.62,g);this.box(.06,.14,.06,0xe8e0c8,.2,1.26,.62,g);this.pbox(.16,.06,.18,0xe8a8a0,0,.56,-.2,g);
   for(const[a,b]of[[-.2,-.36],[.2,-.36],[-.2,.36],[.2,.36]])this.leg(g,.16,.58,0xf2efe8,a,b,.58)}
  else if(kind==="sheep"){this.pbox(.66,.6,1,0xf4f2ee,0,.82,0,g,0xdcd8d0,.5);this.pbox(.32,.34,.3,0xd8cfc4,0,.98,.6,g);this.pbox(.4,.18,.24,0xf4f2ee,0,1.17,.55,g);this.eyes(g,1.02,.76,.09);
   for(const[a,b]of[[-.2,-.32],[.2,-.32],[-.2,.32],[.2,.32]])this.leg(g,.14,.52,0xd8cfc4,a,b,.52)}
  else if(kind==="boar"){this.pbox(.6,.48,.92,0xe8a0a0,0,.52,0,g,0xd88a8a,.2);this.pbox(.42,.4,.36,0xe8a0a0,0,.6,.58,g);this.pbox(.22,.14,.08,0xf0b8b8,0,.54,.78,g);this.box(.04,.04,.01,0x7a3a3a,-.05,.54,.825,g);this.box(.04,.04,.01,0x7a3a3a,.05,.54,.825,g);this.eyes(g,.68,.765,.1);
   for(const[a,b]of[[-.18,-.3],[.18,-.3],[-.18,.3],[.18,.3]])this.leg(g,.15,.3,0xe8a0a0,a,b,.3)}
  else if(kind==="hen"){this.pbox(.34,.34,.44,0xf8f6f0,0,.4,0,g,0xe8e4d8,.3);this.pbox(.22,.28,.2,0xf8f6f0,0,.66,.2,g);this.box(.12,.07,.12,0xf0a020,0,.63,.34,g);this.box(.07,.12,.05,0xd02020,0,.54,.32,g);this.eyes(g,.71,.305,.06);
   for(const s of[-1,1])this.pbox(.04,.22,.3,0xf0ece4,s*.19,.42,0,g);this.leg(g,.05,.24,0xf0a020,-.08,0,.24);this.leg(g,.05,.24,0xf0a020,.08,0,.24)}
  else if(kind==="fox"){this.pbox(.36,.32,.72,0xd8742a,0,.46,0,g,0xb85a1a,.3);this.pbox(.3,.28,.28,0xd8742a,0,.6,.46,g);this.pbox(.14,.1,.14,0xf2ece0,0,.53,.64,g);this.box(.05,.04,.02,0x111111,0,.56,.715,g);this.eyes(g,.64,.605,.08);
   for(const s2 of[-1,1])this.pbox(.08,.12,.05,0xd8742a,s2*.09,.79,.42,g);this.pbox(.22,.26,.06,0xf2ece0,0,.42,.35,g);const tl=this.pbox(.16,.16,.42,0xd8742a,0,.5,-.52,g);tl.rotation.x=.4;this.pbox(.12,.12,.1,0xf2ece0,0,.42,-.74,g);
   for(const[a,b]of[[-.12,-.24],[.12,-.24],[-.12,.24],[.12,.24]])this.leg(g,.09,.3,0x3a2418,a,b,.3)}
  else if(kind==="deer"){this.pbox(.44,.46,.92,0x9a6a3e,0,1.02,0,g,0x7a5230,.2);this.pbox(.36,.3,.08,0xf0e6d6,0,1.02,-.47,g);this.pbox(.16,.42,.18,0x9a6a3e,0,1.34,.42,g);this.pbox(.24,.26,.36,0x9a6a3e,0,1.6,.56,g);this.box(.08,.06,.04,0x111111,0,1.56,.75,g);this.eyes(g,1.66,.74,.1);
   for(const s2 of[-1,1]){this.pbox(.06,.12,.04,0x9a6a3e,s2*.14,1.8,.5,g);this.box(.05,.34,.05,0xd8c8a8,s2*.1,1.94,.5,g);this.box(.05,.05,.24,0xd8c8a8,s2*.1,2.06,.58,g);this.box(.18,.05,.05,0xd8c8a8,s2*.18,1.98,.5,g)}
   for(const[a,b]of[[-.14,-.34],[.14,-.34],[-.14,.34],[.14,.34]])this.leg(g,.1,.8,0x7a5230,a,b,.8)}
  else if(kind==="rabbit"){this.pbox(.26,.24,.36,0xa88a6a,0,.22,0,g,0x8a6e52,.3);this.pbox(.22,.2,.2,0xa88a6a,0,.34,.2,g);this.eyes(g,.37,.305,.07);this.box(.05,.04,.02,0xe8a0a0,0,.32,.31,g);
   for(const s2 of[-1,1])this.pbox(.06,.2,.04,0xa88a6a,s2*.06,.52,.18,g);this.pbox(.1,.1,.08,0xf4f0ea,0,.26,-.21,g);
   for(const[a,b]of[[-.08,-.1],[.08,-.1],[-.08,.12],[.08,.12]])this.leg(g,.07,.12,0x8a6e52,a,b,.12)}
  else if(kind==="wolf"){this.pbox(.42,.4,.8,0xb8b4ae,0,.62,0,g,0x8a8680,.25);this.pbox(.5,.46,.3,0xc8c4be,0,.66,.3,g);this.pbox(.32,.3,.28,0xb8b4ae,0,.76,.56,g);this.pbox(.16,.12,.16,0x9a968e,0,.7,.76,g);this.box(.05,.04,.02,0x111111,0,.72,.845,g);this.eyes(g,.82,.705,.09);
   for(const s2 of[-1,1])this.pbox(.08,.1,.05,0xb8b4ae,s2*.1,.95,.52,g);const tl=this.pbox(.1,.1,.4,0xb8b4ae,0,.62,-.56,g);tl.rotation.x=.6;
   for(const[a,b]of[[-.13,-.28],[.13,-.28],[-.13,.28],[.13,.28]])this.leg(g,.1,.44,0x9a968e,a,b,.44)}
  else{this.pbox(.5,.5,.85,0xe6e1d6,0,.74,0,g,0xc8c0b0,.25);this.pbox(.32,.38,.36,0xd6d0c4,0,1,.5,g);this.pbox(.12,.18,.06,0xd6d0c4,0,.78,.66,g);this.eyes(g,1.06,.685,.09);this.box(.06,.24,.06,0x6a5a4a,-.1,1.28,.42,g);this.box(.06,.24,.06,0x6a5a4a,.1,1.28,.42,g);
   for(const[a,b]of[[-.18,-.3],[.18,-.3],[-.18,.3],[.18,.3]])this.leg(g,.12,.5,0xbcb6aa,a,b,.5)}
  return g},
 /* the statues in the inventory come alive: reindeer in the snow, a snow golem that throws snowballs at night creatures, Santa (rare in the cold, a gift once a day), nutcracker guards in every village,
    a scarecrow that hops among the fields, a white bunny and the skeleton archer of the night; each is built from its statue's own blocks at creature size, with legs and arms that move */
 CRIT:{reindeer:{d:"reindeer",s:1.25,hp:6,h:1.7,spd:1.6},snowgolem:{d:"snowman",s:1.3,hp:8,h:1.9,guard:"snow",friend:1},santa:{d:"santa",s:1.5,hp:40,h:1.9,friend:1},nutcracker:{d:"nutcracker",s:1.45,hp:20,h:1.95,guard:"melee",friend:1},
  scarecrow:{d:"scarecrow",s:1.2,hp:10,h:1.9,friend:1},bunny:{d:"bunny",s:.6,hp:2,h:.5,spd:1.6},skeleton:{d:"skeleton",s:1.4,hp:12,h:2}},
 critter(kind){const C=this.CRIT[kind],D=this.DECO[C.d],k=C.s,g=new THREE.Group(),legs=[],arms=[];if(!D)return this.makeAnimal("sheep");
  for(const b of D.b){const[w,h,d,x,y,z,c,lit]=b,col=typeof c==="string"&&c[0]==="#"?new THREE.Color(c).getHex():0x8b5a2b,W=w*k,H=h*k,Dz=d*k,X=x*k,Y=y*k,Z=-z*k;
   const leg=y===0&&w<.2&&h>=.25&&h<1,arm=!leg&&Math.abs(x)>=.2&&w<.15&&h>=.3&&y>.2;
   if(leg||arm){const p=new THREE.Group();p.position.set(X,Y+H,Z);g.add(p);this.box(W,H,Dz,col,0,-H/2,0,p);(leg?legs:arms).push(p)}
   else{const m=this.box(W,H,Dz,col,X,Y+H/2,Z,g);if(lit===1)m.material.emissive=new THREE.Color(col)}}
  g.userData.legs=legs;g.userData.arms=arms;g.userData.crit=kind;return g},
 addAnimal(kind,x,y,z,baby){const g=this.makeAnimal(kind),C=this.CRIT[kind];g.position.set(x,y,z);this.scene.add(g);
  const a={mesh:g,kind,hp:C?C.hp:kind==="hen"||kind==="rabbit"?2:kind==="cow"||kind==="deer"||kind==="wolf"?6:4,h:C?C.h:kind==="goat"||kind==="cow"?1.3:kind==="deer"?2:kind==="rabbit"?.5:.9,r:.75,dir:rand(0,6.28),t:0,vy:0,flee:0,
   spdK:C?C.spd||1:kind==="rabbit"||kind==="deer"||kind==="fox"?1.6:1,friend:C&&C.friend?1:0};
  if(baby){a.baby=240;g.scale.setScalar(.55)}this.animals.push(a);return a},
 /* as in the original: each animal follows a player who holds its food, eats it from the hand, and two that have eaten make a young one that grows up; a wolf fed meat may become yours */
 LIKE:{cow:[650],sheep:[650],goat:[650],pig:[654,655],boar:[654,655],hen:[649],rabbit:[654],bunny:[654],reindeer:[650,654],deer:[650,646],fox:[646],wolf:[105]},
 feed(e){const h=this.held(),L=this.LIKE[e.kind];if(!L||!L.includes(h))return false;const T=(a,b)=>typeof tr==="function"?tr(a,b):a;
  if(e.kind==="wolf"){if(e.tame)return false;this.take(h,1);if(Math.random()<.4){e.tame=1;e.friend=1;e.flee=0;this.heart(e.mesh.position,6);toast("🐺 "+T("The wolf is yours now","Kurt artık senin"))}else beep(300,200,.1,"triangle",.04);return true}
  if(e.baby){this.take(h,1);e.baby=Math.max(0,e.baby-48);this.heart(e.mesh.position,2);return true}
  if((e.love||0)>0||(e.bredT||0)>performance.now())return true;this.take(h,1);e.love=20;e.flee=0;this.heart(e.mesh.position,5);beep(880,1200,.12,"triangle",.04);return true},
 santaGift(e){const T=(a,b)=>typeof tr==="function"?tr(a,b):a;this.st=this.st||{};const day=this.st.days||0;e.flee=0;
  if(this.st.santaDay===day){if(!e._said||performance.now()-e._said>8000){e._said=performance.now();toast("🎅 "+T("Ho ho ho! See you tomorrow","Ho ho ho! Yarın görüşürüz"))}return}
  this.st.santaDay=day;this.give(621+randi(0,2),1);this.give(647,randi(3,6));if(Math.random()<.5)this.give(648,2);this.heart(e.mesh.position,6);toast("🎅 "+T("Santa gave you a gift","Noel Baba sana hediye verdi"));beep(1000,1500,.3,"triangle",.05)},
 heart(p,n){for(let k=0;k<(n||3);k++){const b=new THREE.Mesh(this._htG||(this._htG=new THREE.BoxGeometry(.14,.14,.05)),this._htM||(this._htM=new THREE.MeshBasicMaterial({color:0xff3b6b})));b.position.set(p.x+rand(-.4,.4),p.y+1.1+rand(0,.5),p.z+rand(-.4,.4));b.rotation.z=.785;this.scene.add(b);(this._hts=this._hts||[]).push({b,t:0})}},
 nearHostile(p,R){let b=null,bd=R;for(const m of this.mobs){if(m.boss||m.kind==="boxer"||m.kind==="hogman"&&!m.angry)continue;const q=m.mesh.position,d=Math.hypot(q.x-p.x,q.z-p.z);if(d<bd&&Math.abs(q.y-p.y)<5){bd=d;b=m}}return b},
 /* a blow from a guard or a snowball: the creature is pushed away from whoever struck it; what a guard kills drops nothing */
 hitBy(e,list,n,from){if(!e||e.hp<=0)return;e.hp-=n;e.hit=.25;e.angry=1;const p=e.mesh.position,dx=p.x-from.x,dz=p.z-from.z,d=Math.hypot(dx,dz)||1;if(!e.boss){e.kx=dx/d*5;e.kz=dz/d*5;e.vy=3.5}beep(240,140,.06,"square",.03);
  if(e.hp<=0){this.deathFx(e.mesh);const i=list.indexOf(e);if(i>=0)list.splice(i,1)}},
 /* thrown things fly in an arc: a snow golem's snowball at a night creature, a skeleton's arrow at the player */
 toss(x,y,z,o){let tx,ty,tz;if(o.player){const P=this.pl;tx=P.x;ty=P.y-.7;tz=P.z}else{const q=o.to.mesh.position;tx=q.x;ty=q.y+(o.to.h||1.5)*.55;tz=q.z}
  const dx=tx-x,dz=tz-z,dh=Math.hypot(dx,dz)||1,sp=o.spd||12,t=Math.max(.15,dh/sp),G=9,v=new THREE.Vector3(dx/t,(ty-y)/t+.5*G*t,dz/t);
  const b=new THREE.Mesh(o.arrow?(this._arG||(this._arG=new THREE.BoxGeometry(.05,.05,.6))):(this._sbG||(this._sbG=new THREE.BoxGeometry(.24,.24,.24))),o.arrow?(this._arM||(this._arM=new THREE.MeshLambertMaterial({color:0xd8cfb8}))):(this._sbM||(this._sbM=new THREE.MeshLambertMaterial({color:0xffffff}))));
  b.position.set(x,y,z);this.scene.add(b);(this._tos=this._tos||[]).push({b,v,t:0,o});beep(o.arrow?900:600,300,.08,"triangle",.03)},
 tossTick(dt){const H=this._hts;if(H&&H.length)for(let i=H.length-1;i>=0;i--){const h=H[i];h.t+=dt;h.b.position.y+=dt*.8;if(h.t>1.1){this.scene.remove(h.b);H.splice(i,1)}}
  const a=this._tos;if(!a||!a.length)return;const P=this.pl;for(let i=a.length-1;i>=0;i--){const f=a[i],p=f.b.position,o=f.o;f.t+=dt;f.v.y-=9*dt;p.addScaledVector(f.v,dt);
   if(o.arrow)f.b.lookAt(p.x+f.v.x,p.y+f.v.y,p.z+f.v.z);else{f.b.rotation.x+=dt*8;f.b.rotation.y+=dt*5}
   let end=f.t>4||this.solidAt(p.x,p.y,p.z),hit=null;
   if(o.player){if(Math.hypot(p.x-P.x,p.y-(P.y-.8),p.z-P.z)<.85){end=true;if(!this.creative){this.damage(o.dmg||2);if(o.fx)o.fx()}}}
   else for(const m of this.mobs){const q=m.mesh.position,R=(m.r||.7)+.15;if(Math.abs(p.x-q.x)<R&&Math.abs(p.z-q.z)<R&&p.y>q.y-.2&&p.y<q.y+(m.h||1.8)){hit=m;break}}
   if(hit){end=true;this.hitBy(hit,this.mobs,o.dmg||1,{x:p.x-f.v.x,z:p.z-f.v.z})}
   if(end){this.scene.remove(f.b);a.splice(i,1)}}},
 /* what each creature does besides wandering; null leaves it to the usual wander and flee */
 critAI(a,P,dt){const p=a.mesh.position,C=this.CRIT[a.kind];
  if(a.baby){a.baby=Math.max(0,a.baby-dt);a.mesh.scale.setScalar(.55+.45*(1-a.baby/240))}
  if(a.kind==="santa"){const dx=P.x-p.x,dz=P.z-p.z,d=Math.hypot(dx,dz)||1;if(d>90){this.scene.remove(a.mesh);this.animals.splice(this.animals.indexOf(a),1);return[0,0,0]}
   const st=this.st||{};if(d<3&&st.santaDay!==(st.days||0))this.santaGift(a);return d<8?[0,0,0,Math.atan2(dx,dz)]:null}
  if(C&&C.guard||a.tame){a.cd=(a.cd||0)-dt;const snow=C&&C.guard==="snow",tg=this.nearHostile(p,snow?14:10);
   if(tg){const q=tg.mesh.position,dx=q.x-p.x,dz=q.z-p.z,d=Math.hypot(dx,dz)||1,yaw=Math.atan2(dx,dz);
    if(snow){if(a.cd<=0){a.cd=1.3;a._throw=.35;this.toss(p.x,p.y+1.7,p.z,{to:tg,dmg:1})}return d<5?[-dx/d,-dz/d,1.4,yaw]:[0,0,0,yaw]}
    if(d<1.8){if(a.cd<=0){a.cd=a.tame?.8:1;a._throw=.3;this.hitBy(tg,this.mobs,a.tame?4:5,p)}return[0,0,0,yaw]}return[dx/d,dz/d,a.tame?3.6:2.6,yaw]}
   if(a.tame){const dx=P.x-p.x,dz=P.z-p.z,d=Math.hypot(dx,dz)||1;if(d>24){p.set(P.x+rand(-1,1),P.y-1.4,P.z+rand(-1,1));a.vy=0;return[0,0,0]}if(d>4)return[dx/d,dz/d,d>9?4:2.6];return[0,0,0,Math.atan2(dx,dz)]}
   if(a.home){const dx=a.home.x+.5-p.x,dz=a.home.z+.5-p.z,d=Math.hypot(dx,dz)||1;if(d>14)return[dx/d,dz/d,1.2]}return null}
  const L=this.LIKE[a.kind];if(L){
   if(a.love>0){a.love-=dt;if(Math.random()<dt*2)this.heart(p,1);let m=null,md=8;for(const b of this.animals)if(b!==a&&b.kind===a.kind&&b.love>0&&!b.baby){const d=b.mesh.position.distanceTo(p);if(d<md){md=d;m=b}}
    if(m){if(md<1.5){a.love=m.love=0;a.bredT=m.bredT=performance.now()+300000;this.addAnimal(a.kind,(p.x+m.mesh.position.x)/2,p.y+.2,(p.z+m.mesh.position.z)/2,true);this.heart(p,6);beep(700,1400,.2,"triangle",.04);return[0,0,0]}
     const q=m.mesh.position;return[(q.x-p.x)/md,(q.z-p.z)/md,1.3]}}
   if(a.flee<=0&&L.includes(this.held())){const dx=P.x-p.x,dz=P.z-p.z,d=Math.hypot(dx,dz)||1;if(d<9&&Math.abs(P.y-1.6-p.y)<3)return d>2.2?[dx/d,dz/d,1.25]:[0,0,0,Math.atan2(dx,dz)]}}
  return null},
 critAnim(a,mv,dt){const u=a.mesh.userData;if(!u.crit)return;a.wt=(a.wt||0)+dt*(mv?7:0);const sw=mv?Math.sin(a.wt)*.5:0;u.legs.forEach((l,i)=>l.rotation.x=i%2?sw:-sw);
  a._throw=Math.max(0,(a._throw||0)-dt);u.arms.forEach((l,i)=>l.rotation.x=a._throw>0?-1.6:(i%2?-sw:sw)*.6);if(!u.legs.length)a.mesh.rotation.z=mv?Math.sin(a.wt*.8)*.08:0},
 makeVillager(){return this.mobModel("villager")},
 makeVillagerOld(){const g=new THREE.Group(),robe=pick([0x7a5a3a,0x4a6a3a,0x6a3a5a,0x3a4a7a,0xe8e2d0]);
  this.leg(g,.18,.6,0x4a3a2a,-.11,0,.6);this.leg(g,.18,.6,0x4a3a2a,.11,0,.6);
  this.pbox(.5,.72,.3,robe,0,.96,0,g,0x000000,.05);this.pbox(.46,.46,.46,0xc99a72,0,1.56,0,g);this.pbox(.1,.2,.1,0xb88a62,0,1.48,.26,g);this.eyes(g,1.6,.235,.1);
  this.pbox(.48,.12,.48,pick([0x3a2a1a,0x6a4a2a,0x222222]),0,1.82,0,g);this.pbox(.55,.2,.2,robe,0,1.08,.2,g);return g},
 spawnAnimals(n,cx,cz,rad){const P=this.pl;for(let i=0;i<n;i++){let x,z;if(cx!=null){x=Math.floor(cx+randi(-rad,rad));z=Math.floor(cz+randi(-rad,rad))}else if(P){const a=rand(0,6.28),r=rand(18,40);x=Math.floor(P.x+Math.cos(a)*r);z=Math.floor(P.z+Math.sin(a)*r)}else{x=randi(3,60);z=randi(3,60)}x=Math.floor(this.cl(x));z=Math.floor(this.cl(z));if(!this.cks.has((x>>4)*65536+(z>>4)))continue;const y=this.top(x,z);
  if(this.get(x,y,z)!==1&&this.get(x,y,z)!==8)continue;
  // what lives here follows the ground: deer, foxes and rabbits in the woods, wolves and foxes in the cold, rabbits in the sand, farm animals on the plains
  const bi=cx==null&&this.colH&&this.N?this.colH(x+this._ox,z+this._oz)[1]:0;
  let kind=pick(bi===2||bi===5?["wolf","fox","reindeer","rabbit","sheep","reindeer","deer"]:bi===3||bi===4||bi===7?["deer","fox","rabbit","cow","sheep","boar","deer","bunny"]:bi===1||bi===6?["rabbit","rabbit","goat"]:["cow","sheep","boar","hen","goat","cow","sheep","rabbit","deer","bunny"]);
  if((bi===2||bi===5)&&Math.random()<.08)kind="snowgolem";if((bi===2||bi===5)&&Math.random()<.035&&!this.animals.some(a=>a.kind==="santa"))kind="santa";
  this.addAnimal(kind,x+.5,y+1,z+.5)}},
 makeLife(){this.birds=[];const bm=new THREE.MeshLambertMaterial({color:0x2a2a30});
  for(let f=0;f<2;f++){const cx=rand(10,this.S-10),cz=rand(10,this.S-10),cy=rand(34,42);for(let i=0;i<5;i++){const g=new THREE.Group();const b=new THREE.Mesh(new THREE.BoxGeometry(.18,.12,.4),bm);g.add(b);
   const wl=new THREE.Group(),wr=new THREE.Group();const w1=new THREE.Mesh(new THREE.BoxGeometry(.5,.03,.22),bm);w1.position.x=-.25;wl.add(w1);const w2=w1.clone();w2.position.x=.25;wr.add(w2);g.add(wl,wr);
   this.scene.add(g);this.birds.push({g,wl,wr,cx,cz,cy,r:rand(6,14),a:rand(0,6.28)+i*.25,sp:rand(.25,.4),ph:rand(0,6)})}}
  const fc=document.createElement("canvas");fc.width=fc.height=32;const fx=fc.getContext("2d");const gr=fx.createRadialGradient(16,16,0,16,16,16);gr.addColorStop(0,"rgba(230,255,140,1)");gr.addColorStop(1,"rgba(230,255,140,0)");fx.fillStyle=gr;fx.fillRect(0,0,32,32);
  const fm=new THREE.SpriteMaterial({map:new THREE.CanvasTexture(fc),blending:THREE.AdditiveBlending,depthWrite:false,transparent:true});
  this.flies=[];for(let i=0;i<24;i++){const s=new THREE.Sprite(fm);s.scale.set(.35,.35,1);s.visible=false;this.scene.add(s);this.flies.push({s,o:new THREE.Vector3(rand(-10,10),rand(.5,3),rand(-10,10)),ph:rand(0,6)})}},

 /* ---------- weather: clear, rain, storm (thunder and lightning), snow where it is cold; the pack's rain / snow skins fall around the player ---------- */
 etex(n,rep){this._et=this._et||{};const k=n+(rep||"");if(this._et[k])return this._et[k];const im=new Image(),t=new THREE.Texture(im);im.onload=()=>{t.needsUpdate=true};im.src="env/"+n+".png";t.magFilter=THREE.NearestFilter;t.minFilter=THREE.NearestFilter;t.generateMipmaps=false;if(rep)t.wrapS=t.wrapT=THREE.RepeatWrapping;return this._et[k]=t},
 mkPrecip(name,n,w,h){const g=new THREE.Group(),mats=[0,1,2].map(i=>new THREE.MeshBasicMaterial({map:this.etex(name,"r"+i),transparent:true,depthWrite:false,opacity:0,side:THREE.DoubleSide})),geo=new THREE.PlaneGeometry(w,h);
  for(let i=0;i<n;i++){const m=new THREE.Mesh(geo,mats[i%3]),a=rand(0,6.28),r=Math.sqrt(Math.random())*11;m.userData.o=[Math.cos(a)*r,Math.sin(a)*r,rand(0,6.28)];g.add(m)}
  g.userData.mats=mats;g.visible=false;this.scene.add(g);return g},
 bolt(P){const a=rand(0,6.28),r=rand(18,40),x=this.cl(P.x+Math.cos(a)*r),z=this.cl(P.z+Math.sin(a)*r),y=this.top(x|0,z|0)+1,pts=[];let px=x,pz=z;
  for(let yy=70;yy>y;yy-=5){pts.push(new THREE.Vector3(px,yy,pz));px+=rand(-1.6,1.6);pz+=rand(-1.6,1.6)}pts.push(new THREE.Vector3(x,y,z));
  const l=new THREE.Line(new THREE.BufferGeometry().setFromPoints(pts),new THREE.LineBasicMaterial({color:0xe8f0ff,fog:false}));this.scene.add(l);this.wx.flash=1;
  setTimeout(()=>{this.scene.remove(l);l.geometry.dispose()},170);const d=Math.hypot(x-P.x,z-P.z);setTimeout(()=>{beep(70,32,.9,"sawtooth",.2);beep(110,40,.5,"square",.07)},Math.min(1800,d*35))},
 weatherTick(dt,day,P){if(this.dim&&this.dim!=='o'){if(this.pRain){this.pRain.visible=this.pSnow.visible=false}return{k:0,flash:0}}const w=this.wx=this.wx||{s:"clear",t:rand(50,100),k:0,flash:0,nf:rand(6,12),snowy:false,roof:false,ck:0};
  w.t-=dt;if(w.t<=0){const r=Math.random();if(w.s==="clear"){w.s=r<.6?"rain":"clear";w.t=w.s==="rain"?rand(70,140):rand(90,200)}else if(w.s==="rain"){w.s=r<.3?"storm":"clear";w.t=w.s==="storm"?rand(40,80):rand(120,220)}else{w.s=r<.5?"rain":"clear";w.t=rand(60,120)}this.drawHud()}
  const tgt=w.s==="clear"?0:w.s==="rain"?.65:1;w.k+=clamp(tgt-w.k,-dt*.12,dt*.12);
  /* snowfall whitens the leaves round the player, a few tree tops at a time */if(w.snowy&&w.k>.3){w.sl=(w.sl||0)-dt;if(w.sl<=0){w.sl=.25;for(let i=0;i<6;i++){const X=Math.floor(P.x+rand(-28,28)),Z=Math.floor(P.z+rand(-28,28)),Y=this.top(X,Z),t=this.get(X,Y,Z);if(t===5||t===171||t===79)this.set(X,Y,Z,173)}}}
   w.ck-=dt;if(w.ck<=0){w.ck=1;const x=Math.floor(P.x),z=Math.floor(P.z),tp=this.top(x,z),b=this.get(x,tp,z);w.snowy=b===8||b===27||b===46;w.roof=tp>Math.floor(P.y)}
  w.flash=Math.max(0,w.flash-dt*3);if(w.s==="storm"&&w.k>.8){w.nf-=dt;if(w.nf<=0){w.nf=rand(5,13);this.bolt(P)}}
  if(!this.pRain){this.pRain=this.mkPrecip("rain",110,4,12);this.pSnow=this.mkPrecip("snow",90,4,10)}
  const T=performance.now()/1000;
  for(const[g,on,sp]of[[this.pRain,w.k>.02&&!w.snowy,2.4],[this.pSnow,w.k>.02&&w.snowy,.5]]){g.visible=on&&!w.roof;if(!g.visible)continue;
   g.userData.mats.forEach((m,i)=>{m.opacity=clamp(w.k*.9,0,.85);m.map.offset.y=(m.map.offset.y-dt*sp*(1+i*.17))%1});
   for(const q of g.children){const o=q.userData.o;q.position.set(P.x+o[0]+(sp<1?Math.sin(T*.6+o[2])*.5:0),P.y+1,P.z+o[1]);q.rotation.y=P.yaw}}
  if(this.sunMesh){this.sunMesh.material.opacity=1-w.k*.85;this.moonMesh.material.opacity=1-w.k*.7}
  if(w.snowy&&w.k>.35){w.sn=(w.sn||0)+dt;if(w.sn>.25){w.sn=0;const ch=new Set();for(let i=0;i<10;i++){const x=Math.floor(P.x+rand(-22,22)),z=Math.floor(P.z+rand(-22,22));if(this.dim!=='o'&&(x<1||z<1||x>=this.S-1||z>=this.S-1))continue;
    const y=this.top(x,z),b=this.get(x,y,z),nb=b===1||b===172?8:(b===5||b===79||b===171||b===154)?173:0;if(nb){this.set(x,y,z,nb);ch.add(Math.floor(x/this.CH)+","+Math.floor(z/this.CH))}}
   for(const k of ch){const[a,c]=k.split(",").map(Number);this.buildChunk(a,c)}}}
  return w},
 /* light effects ("shaders"): film-like tone mapping, sun shadows and a soft vignette; on by default, the sparkle button turns them off */
 applyFx(){const r=this.renderer;if(!r)return;r.shadowMap.enabled=this.fx;r.shadowMap.type=THREE.PCFShadowMap;r.shadowMap.autoUpdate=false;r.toneMapping=this.fx?THREE.ACESFilmicToneMapping:THREE.NoToneMapping;r.toneMappingExposure=1.05;
  this.sun.castShadow=this.fx;if(this.vig)this.vig.style.display=this.fx?"block":"none";if(this.world)this.world.traverse(o=>{if(o.material)o.material.needsUpdate=true})},
 lifeTick(dt,night){const T=performance.now()/1000,P=this.pl;
  for(const b of this.birds||[]){if(P&&Math.hypot(b.cx-P.x,b.cz-P.z)>70){b.cx=P.x+rand(-30,30);b.cz=P.z+rand(-30,30)}b.a+=b.sp*dt;const x=b.cx+Math.cos(b.a)*b.r,z=b.cz+Math.sin(b.a)*b.r;b.g.position.set(x,b.cy+Math.sin(T+b.ph)*.6,z);b.g.rotation.y=-b.a;const f=Math.sin(T*9+b.ph)*.7;b.wl.rotation.z=f;b.wr.rotation.z=-f;b.g.visible=!night}
  /* the night fireflies round the player are gone (lights blinking in the air at random); the Twilight Forest keeps its firefly blocks */
  for(const f of this.flies||[]){f.s.visible=false;continue;f.s.position.set(P.x+f.o.x+Math.sin(T*.7+f.ph)*1.5,Math.floor(P.y-1.6)+f.o.y+Math.sin(T*1.3+f.ph)*.4,P.z+f.o.z+Math.cos(T*.6+f.ph)*1.5);f.s.material.opacity=.5+.5*Math.sin(T*3+f.ph)}
  for(const a of this.animals){const L=a.mesh.userData.legs;if(!L)continue;a.wt=(a.wt||0)+dt*(a.dir!=null||a.flee>0?9:0);const sw=a.dir!=null||a.flee>0?Math.sin(a.wt)*.6:0;L.forEach((l,i)=>l.rotation.x=(i%2?sw:-sw)*((i>>1)%2?-1:1));
   if(a.villager){a.tradeT-=dt;const mp=a.mesh.position;
    // by day a villager with a job goes to its work spot and works there (leaning into the work), by night it keeps near the middle of the village
    if(a.work&&!night){const dx=a.work.x+.5-mp.x,dz=a.work.z+.5-mp.z,d=Math.hypot(dx,dz);if(d>1.4){a.dir=Math.atan2(dx,dz);a.mesh.rotation.x=0}else{a.dir=null;a.t=Math.max(a.t,.5);a.mesh.rotation.x=Math.max(0,Math.sin(T*(4+(a.job||0)%3)+(a.job||0)))*.18;if(Math.random()<dt*.05)a.work={x:a.home.x+randi(-9,9),z:a.home.z+randi(-9,9)}}}
    else{a.mesh.rotation.x=0;if(Math.hypot(mp.x-a.home.x,mp.z-a.home.z)>9)a.dir=Math.atan2(a.home.x-mp.x,a.home.z-mp.z)}}}},
 spawnVillagers(){if(this.village)this.spawnVillagersAt(this.village)},
 spawnVillagersAt(V){const n=randi(8,11);for(let i=0;i<n;i++){const baby=i>=n-3,x=V.x+randi(-12,12),z=V.z+randi(-12,12),y=this.top(x,z);const g=this.makeVillager(),job=baby?null:i%this.JOBS.length;if(!baby)this.dressVillager(g,this.JOBS[job].k);if(baby)g.scale.setScalar(.55);g.position.set(x+.5,y+1,z+.5);this.scene.add(g);
  /* every grown villager has a job and a work spot in the village it walks to by day and works at */
  this.animals.push({mesh:g,kind:"villager",villager:true,job,work:baby?null:{x:V.x+randi(-9,9),z:V.z+randi(-9,9)},baby,hp:999,h:baby?1.05:1.9,r:baby?.35:.6,dir:rand(0,6.28),t:0,vy:0,flee:0,home:{x:V.x,z:V.z},tradeT:0})}
  /* every village keeps two nutcracker guards and a scarecrow; in winter (and often) a snow golem too */
  const near=(k,r)=>{const x=V.x+randi(-r,r),z=V.z+randi(-r,r);this.addAnimal(k,x+.5,this.top(x,z)+1,z+.5).home={x:V.x,z:V.z}};near("nutcracker",8);near("nutcracker",8);near("scarecrow",14);if(this.season()===3||Math.random()<.3)near("snowgolem",6)},
 /* the sea floor: warm shallow water grows coral reefs (coral blocks of many colours with corals and sea grass on them), cold water kelp forests,
    and anywhere sea grass of every height, a lone coral, a sea lantern or the bones of something old */
 seaDeco(x,y,z,B0){let dp=0;while(dp<14&&this.get(x,y+dp,z)===10)dp++;const W=(this._ox||0)+x,Z=(this._oz||0)+z,hz=(a,b)=>((Math.imul(a,73856093)^Math.imul(b,19349663)^(this.seed|0))>>>0)/4294967296;
  const cold=B0===2||B0===5||B0===9,reef=!cold&&dp>=3&&dp<=12&&hz(W>>3,Z>>3)<.38,q=Math.random(),CO=[1056,1057,1058,1059,1060,1061,1062],CB=[1006,1002,1004,1003,1005,1009,1010,1014,1001];
  if(reef){if(q<.07){const c=pick(CB),h=randi(1,Math.max(1,Math.min(3,dp-2)));for(let k=0;k<h;k++)this.set(x,y+k,z,c);if(Math.random()<.7)this.set(x,y+h,z,pick(CO))}else if(q<.42){this.set(x,y,z,pick(CO));if(dp>=4&&Math.random()<.35)this.set(x,y+1,z,pick(CO))}else if(q<.55)this.set(x,y,z,1063);else if(q<.56)this.set(x,y,z,87);return}
  if(cold&&dp>=4&&hz((W>>2)+7,(Z>>2)+3)<.45){if(q<.3){const h=randi(2,Math.max(2,dp-2));for(let k=0;k<h;k++)this.set(x,y+k,z,1063)}return}
  if(q<.05){const h=dp>=5&&Math.random()<.4?randi(2,Math.min(5,dp-2)):1;for(let k=0;k<h;k++)this.set(x,y+k,z,1063)}else if(q<.065)this.set(x,y,z,pick(CO));else if(q<.067&&dp>=3)this.set(x,y-1,z,1082);else if(q<.068)this.set(x,y,z,87)},
 /* villages, a ruined tower and a desert well, written into the block grid */
 genStructures(hm,bio){this._vRoofs=this._vst=this._vRF=this._vBase=this._vPath=this._vWood=this._vGround=null;this._vStyle=this._vWin=this._vFloor=this._vLamp=null;const S=this._RS||this.S,H=(x,z)=>hm[x+z*S];const NF=this._nf=[];const F=(type,x,y,z,r,wood)=>NF.push({type,x:x+(this._vsx||0),y,z:z+(this._vsz||0),r:r||0,wood});
  const home=!!this._home,wild=!home&&Math.random()<.3;let bud=home?2:wild?0:(Math.random()<.55?1:0);const P=p=>{if(bud<=0)return false;const ok=Math.random()<Math.min(1,p*(home?1.2:1.6));if(ok)bud--;return ok};
  /* a pad meets the land round it in a slope four blocks wide (it left a sheer wall or a pit at its edge): each ring is a step nearer the land's own height;
     only natural ground and plants are cut or filled, never a wall, a path or a building put there before */
  this._blend=(x0,z0,x1,z1,y,gt,gu)=>{const NATG={1:1,2:1,3:1,8:1,9:1,83:1,172:1},natural=t=>!t||NATG[t]||this.B[t]?.cross||this.B[t]?.plant||this.B[t]?.liquid||/leaves/i.test(this.B[t]?.n||"");
   const nat=(x,z)=>{for(let yy=Math.min(this.SH-1,y+24);yy>0;yy--){const t=this.get(x,yy,z);if(t&&!this.B[t]?.liquid&&!this.B[t]?.cross&&!this.B[t]?.plant&&!/leaves/i.test(this.B[t]?.n||""))return NATG[t]?yy:-1}return y};
   for(let k=1;k<=4;k++)for(let x=x0-k;x<=x1+k;x++)for(let z=z0-k;z<=z1+k;z++){if(x>x0-k&&x<x1+k&&z>z0-k&&z<z1+k)continue;if(this.dim!=='o'&&(x<1||z<1||x>=S-1||z>=S-1))continue;
    const h0=nat(x,z);if(h0<0||Math.abs(h0-y)<=1)continue;const tg=Math.round(y+(h0-y)*k/5);
    if(h0>tg){let ok=true;for(let yy=tg+1;yy<=h0+1&&ok;yy++)if(!natural(this.get(x,yy,z)))ok=false;if(!ok)continue;for(let yy=tg+1;yy<=h0+1;yy++)this.set(x,yy,z,0);this.set(x,tg,z,gt)}
    else{for(let yy=h0+1;yy<tg;yy++)if(natural(this.get(x,yy,z)))this.set(x,yy,z,gu);if(natural(this.get(x,tg,z)))this.set(x,tg,z,gt)}}};
  const fill=(x0,y0,z0,x1,y1,z1,t)=>{for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)this.set(x,y,z,t)};
  const flat=(x0,z0,x1,z1,y)=>{/* the pad takes the ground most of the land under it has (sand where the desert is), not the village's guess */const cnt={};for(let x=x0;x<=x1;x+=2)for(let z=z0;z<=z1;z+=2){for(let yy=Math.min(this.SH-1,y+12);yy>0;yy--){const t=this.get(x,yy,z);if(t&&!this.B[t]?.liquid&&!this.B[t]?.cross&&!this.B[t]?.plant){if(t===1||t===8||t===9||t===83||t===172)cnt[t]=(cnt[t]||0)+1;break}}}
   let gt=this._vGround||1,bn=0;for(const k in cnt)if(cnt[k]>bn){bn=cnt[k];gt=+k}const gu=gt===9||gt===83?gt:2;this._padG=gt;
   for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){for(let yy=1;yy<y;yy++)if(!this.get(x,yy,z)||this.B[this.get(x,yy,z)]?.liquid)this.set(x,yy,z,gu);this.set(x,y,z,gt);for(let yy=y+1;yy<this.SH;yy++)this.set(x,yy,z,0);hm[x+z*S]=y}
   this._blend(x0,z0,x1,z1,y,gt,gu)};
  const STY={oak:[4,6,20,6,4],spruce:[51,50,50,51,50],stone:[36,12,36,12,6],brick:[4,20,20,6,4],sand:[41,41,42,41,6],cherry:[220,222,222,6,222],pumpkin:[224,1001,226,224,1001],dark:[224,226,226,50,226]};
  /* a house stands on ground: under it and a ring one block round it the gaps (air, water, plants) are filled with dirt down to solid land, the ring topped with grass */
  /* the ground the house stands on is the biome's own: sand in a desert, snow in the cold, grass elsewhere (no green patch under a desert village) */
  const found=(x0,z0,y,w,d)=>{const soft=t=>!t||this.B[t]?.liquid||this.B[t]?.cross||this.B[t]?.plant,NAT={1:1,2:1,8:1,9:1,83:1,3:1};
    const surf=(x,z)=>{for(let yy=y+3;yy>0&&y-yy<16;yy--){const t=this.get(x,yy,z);if(!soft(t))return NAT[t]?t:0}return 0};
    const g0=surf(x0+(w>>1),z0+(d>>1))||surf(x0-2,z0-2)||1;
    for(let x=x0-1;x<=x0+w;x++)for(let z=z0-1;z<=z0+d;z++){if(this.dim!=='o'&&(x<1||z<1||x>=S-1||z>=S-1))continue;
    const g=surf(x,z)||g0,top=g===3||g===2?(g0===3||g0===2?1:g0):g,under=top===9||top===83?top:2;
    const ring=x<x0||z<z0||x>=x0+w||z>=z0+d;for(let yy=y-1;yy>0&&y-yy<48;yy--){if(!soft(this.get(x,yy,z)))break;this.set(x,yy,z,under)}if(ring){if(soft(this.get(x,y,z))&&!this.get(x,y+1,z))this.set(x,y,z,top);else if(this.get(x,y-1,z)===under&&!this.get(x,y,z))this.set(x,y-1,z,top)}}};
  /* trees that grew where a house now stands are taken away (no leaves through its roof), and no tree grows there later */
  const clearTrees=(x0,z0,y,w,d)=>{const L=this._houseR=this._houseR||[];L.push([x0+(this._ox||0)-3,z0+(this._oz||0)-3,x0+w+(this._ox||0)+2,z0+d+(this._oz||0)+2]);if(L.length>600)L.shift();
    const tc=this._treeC=this._treeC||{},kind=t=>{if(tc[t]!==undefined)return tc[t];const n=(this.B[t]&&this.B[t].n)||"";return tc[t]=/plank|slab|stair|fence|door|sign/i.test(n)?0:/leaves|blossom/i.test(n)?2:/log\b|stem\b/i.test(n)?1:0};
    for(let x=x0-2;x<x0+w+2;x++)for(let z=z0-2;z<z0+d+2;z++){const inF=x>=x0&&x<x0+w&&z>=z0&&z<z0+d;for(let yy=y+1;yy<Math.min(this.SH,y+24);yy++){const t=this.get(x,yy,z);if(!t)continue;const k=kind(t);if(k===2||k===1&&inF)this.set(x,yy,z,0)}}};
  const house=(x0,z0,y,w,d,door,st,role)=>{if(this._vst)st=this._vst;const M=STY[st||"oak"];found(x0,z0,y,w,d);clearTrees(x0,z0,y,w,d);fill(x0,y,z0,x0+w-1,y,z0+d-1,this._vBase||12);if(this._vFloor)fill(x0+1,y,z0+1,x0+w-2,y,z0+d-2,this._vFloor);
   const two=w>=6&&d>=6&&!role&&Math.random()<.55,H=two?6:3,base=this._vBase||(st==="sand"?41:12),RF=this._vRoofs?pick(this._vRoofs):this._vRF||pick(this._roofs||[50,226,20]);
   for(let yy=y+1;yy<=y+H;yy++)for(let x=x0;x<x0+w;x++)for(let z=z0;z<z0+d;z++){const edge=x===x0||x===x0+w-1||z===z0||z===z0+d-1;if(!edge){this.set(x,yy,z,two&&yy===y+4?M[1]===M[0]?6:(st==="stone"?6:M[1]):0);continue}
    const corner=(x===x0||x===x0+w-1)&&(z===z0||z===z0+d-1),post=corner||((x-x0)%3===0&&(z===z0||z===z0+d-1))||((z-z0)%3===0&&(x===x0||x===x0+w-1)),win=(yy===y+2||yy===y+5)&&!post;
    this.set(x,yy,z,post?M[0]:yy===y+1?base:yy===y+4?M[0]:win?(this._vWin||19):M[1])}
   if(two){for(let k=1;k<=3;k++){this.set(x0+w-2,y+k,z0+1+k,272);this.set(x0+w-2,y+4,z0+1+k,0);for(let q=k+1;q<=3;q++)this.set(x0+w-2,y+q,z0+1+k,0)}
    F("bed",x0+1,y+5,z0+1,0,st==="spruce"?50:6);F(pick(["wardrobe","tablelamp","plant","desk"]),x0+w-2,y+5,z0+d-2,2)}
   this._hTop=y+H;this._hRF=RF;this._hM=M;
   const dx=x0+(w>>1),dz=door==="s"?z0+d-1:z0,od=door==="s"?1:-1;this.set(dx,y+1,dz,287);this.set(dx,y+2,dz,288);for(const q of[-1,1])if(!this.get(dx+q,y+3,dz+od))this.set(dx+q,y+3,dz+od,7);if(Math.random()<.7)F("flowerpot",dx+(Math.random()<.5?-2:2),y+1,dz+od,0);this.set(dx,y,dz+(door==="s"?1:-1),36);if(!this.get(dx,y+1,dz+(door==="s"?2:-2))&&this.get(dx,y,dz+(door==="s"?2:-2)))this.set(dx,y+1,dz+(door==="s"?2:-2),0);
   /* the roof: slabs, half a block higher each row in from the eaves (a gentle, smooth slope, not steps of whole blocks), the gable ends walled up; in snowy villages the slabs carry snow on top */
   {const T0=this._hTop+1,RF=this._hRF,alongX=w>=d,L=alongX?w:d,S2=alongX?d:w;
    const SL={6:252,4:252,80:252,50:254,51:254,226:256,224:256,222:258,220:258,41:262,42:262,84:264,20:266,12:268,36:268,32:268,47:254}[RF]||252,sb=this._snowy?260:SL;let K=0;
    for(let s2=-1;s2<=S2;s2++){const r=Math.min(s2+1,S2-s2),lv=r>>1,hf=r&1;if(lv>K)K=lv;
     for(let i=-1;i<=L;i++){const X=alongX?x0+i:x0+s2,Z=alongX?z0+s2:z0+i,wl=(s2===0||s2===S2-1)&&i>=0&&i<L;this.set(X,T0+lv,Z,RF===1086?1086:hf?(wl?RF:sb+1):sb);if(wl)for(let q=T0;q<T0+lv;q++)this.set(X,q,Z,M[1]);
      // the gable ends: wall up to the roof
      if((i===0||i===L-1)&&s2>=0&&s2<S2){for(let q=T0;q<T0+lv;q++)this.set(X,q,Z,M[1]);if(hf)this.set(X,T0+lv,Z,M[1])}}}
    if(role==="cook"||role==="smith"){const cx=x0+(alongX?1:w-1),cz=z0+(alongX?d-1:1);for(let q=y+1;q<=T0+K+1;q++)this.set(cx,q,cz,q>T0+K?7:12)}}
   // inside: a table with chairs, a bed against the back wall, and the work of whoever lives here
   const bz=door==="s"?z0+1:z0+d-2,fz=door==="s"?z0+d-2:z0+1,wd=this._vWood||(st==="spruce"?50:6);
   F("bed",x0+1,y+1,door==="s"?z0+1:z0+d-2,door==="s"?0:2,wd);
   if(w>=5){F("table",x0+w-2,y+1,bz,0,wd);F("chair",x0+w-3,y+1,bz,3,wd);if(d>=6)F("chair",x0+w-2,y+1,bz+(door==="s"?1:-1),door==="s"?0:2,wd)}
   this.set(x0+w-2,y+3,fz,7);
   if(role==="smith"){this.set(x0+1,y+1,fz,22);this.set(x0+2,y+1,fz,33);this.set(x0+w-2,y+1,fz,21);if(w>=6){F("chest",x0+3,y+1,fz,door==="s"?0:2,wd);NF[NF.length-1].loot=Math.random()<.5?{102:randi(2,5),101:randi(2,6)}:{102:2,122:1,101:3}}}
   else if(role==="library"){for(let x=x0+1;x<x0+w-1;x++){if(x===dx)continue;this.set(x,y+1,fz,23);this.set(x,y+2,fz,23)}if(w>=6&&d>=6){const rz=bz+(door==="s"?2:-2);F("desk",x0+2,y+1,rz,door==="s"?2:0,wd);F("officechair",x0+2,y+1,rz+(door==="s"?-1:1),door==="s"?2:0,wd);F("tablelamp",x0+3,y+1,rz,0)}}
   else if(role==="farmer"){this.set(x0+1,y+1,fz,45);this.set(x0+1,y+2,fz,45);this.set(x0+2,y+1,fz,39);F("chest",x0+3,y+1,fz,door==="s"?0:2,wd);NF[NF.length-1].loot={109:randi(1,3),107:randi(2,5)}}
   else if(role==="clinic"){F("hbed",x0+1,y+1,z0+1,0);F("medcab",x0+w-2,y+1,fz,door==="s"?0:2);F("iv",x0+2,y+1,z0+1,0);F("fak",x0+w-2,y+1,bz,0)}
   else if(role==="bar"){const cz=bz+(door==="s"?1:-1),sz=cz+(door==="s"?1:-1);for(let x=x0+2;x<=x0+w-3;x++)this.set(x,y+1,cz,253);this.set(x0+1,y+1,fz,1088);this.set(x0+1,y+2,fz,1088);this.set(x0+2,y+1,fz,1088);
    for(let x=x0+2;x<=Math.min(x0+3,x0+w-3);x++)F("chair",x,y+1,sz,door==="s"?0:2,wd);this.set(x0+2,y+3,cz,7)}
   else if(role==="tailor"){this.set(x0+1,y+1,fz,48);this.set(x0+2,y+1,fz,93);this.set(x0+1,y+2,fz,47);this.set(x0+w-2,y+1,fz,94);this.set(x0+w-3,y+1,fz,47)}
   else if(role==="shop"){this.set(x0+1,y+1,fz,1088);this.set(x0+1,y+2,fz,1088);this.set(x0+2,y+1,fz,1090);for(let x=x0+2;x<=x0+w-3;x++)this.set(x,y+1,bz+(door==="s"?1:-1),253)}
   else if(role==="cook"){this.set(x0+1,y+1,fz,229);this.set(x0+2,y+1,fz,228);this.set(x0+w-2,y+1,fz,240);this.set(x0+w-2,y+2,fz,240)}
   else if(role==="church"){/* the chapel: rows of pews facing an altar at the back, candles on it, a bell tower over the door */const az=bz,dir=door==="s"?-1:1;this.set(x0+(w>>1),y+1,az,34);this.set(x0+(w>>1)-1,y+1,az,36);this.set(x0+(w>>1)+1,y+1,az,36);F("candles",x0+(w>>1)-1,y+2,az,0);F("candles",x0+(w>>1)+1,y+2,az,0);
    for(let zz=az+dir*2;dir>0?zz<fz:zz>fz;zz+=dir*2)for(const xx of[x0+1,x0+2,x0+w-3,x0+w-2])if(xx!==dx&&xx>x0&&xx<x0+w-1)F("bench",xx,y+1,zz,door==="s"?0:2);
    const tx=dx,tz=dz;for(let q=this._hTop+1;q<=this._hTop+7;q++)for(const[a,b]of[[-1,0],[1,0]])this.set(tx+a,q,tz,36);this.set(tx,this._hTop+7,tz,36);this.set(tx,this._hTop+8,tz,7)}
   else{/* an ordinary home: each gets its own mix of rooms (two homes held only a table before): a sitting corner, a kitchen corner, a study or a cosy fireplace corner */
    const row=[];for(let x=x0+1;x<=x0+w-2;x++)if(x!==dx&&Math.abs(x-dx)>0)row.push(x);const rf=door==="s"?2:0,mz=z0+(d>>1);
    const kinds=[["sofa","coffee","plant"],["fridge","oven","counter","sink"],["desk","officechair","tablelamp"],["fireplace","armchair","clock"],["wardrobe","plant","floorlamp"],["tv","armchair","plant"]];
    const pickK=[...kinds].sort(()=>Math.random()-.5).slice(0,2),items=pickK[0].concat(pickK[1]);let i=0;for(const x of row){if(i>=items.length)break;F(items[i++],x,y+1,fz,rf)}
    if(i<items.length&&d>=6)F(items[i],x0+1,y+1,mz,1);if(Math.random()<.5)for(let x=x0+1;x<=x0+2;x++)this.set(x,y+1,mz+1<z0+d-1?mz+1:mz,0);
    if(pickK.some(k=>k[0]==="desk")){this.set(x0+w-2,y+1,mz,23);this.set(x0+w-2,y+2,mz,23)}
    if(Math.random()<.6)F(pick(["flowerpot","barrel","basket"]),x0+w-2,y+1,mz+(door==="s"?1:-1),0)}};
  /* a secret cellar under a house: two floor boards hide a stair down to a stone room with something worth finding */
  const cellar=(x0,z0,y,w,d)=>{if(w<6||d<5)return;const ry=y-5,zs=z0+(d>>1),xs=x0+w-2;
   for(let x=x0;x<x0+w;x++)for(let z=z0;z<z0+d;z++)for(let yy=ry;yy<=y-1;yy++){const edge=x===x0||x===x0+w-1||z===z0||z===z0+d-1||yy===ry||yy===y-1;this.set(x,yy,z,edge?(Math.random()<.3?32:36):0)}
   for(let k=0;k<4;k++){const X=xs-k;this.set(X,y-1-k,zs,k===3?36:36);this.set(X,y-k,zs,0);this.set(X,y+1-k,zs,0)}
   const fl=this.get(x0+1,y,z0+1)||12;this.set(xs,y,zs,fl);this.set(xs-1,y,zs,fl);
   const inner=[];for(let x=x0+1;x<x0+w-1;x++)for(let z=z0+1;z<z0+d-1;z++)if(z!==zs)inner.push([x,z]);
   const goods=[23,23,34,33,45,240,228,21,Math.random()<.35?35:34];for(let k=0;k<Math.min(5,inner.length);k++){const[i]=inner.splice(randi(0,inner.length-1),1);this.set(i[0],ry+1,i[1],pick(goods))}
   if(inner.length){const[i]=inner.splice(0,1);this.set(i[0],ry+1,i[1],7)}};
  /* a two-storey house: living room and kitchen below, a bedroom and a bathroom upstairs */
  const villa=(x0,z0,y)=>{const w=7,d=8,M=STY.oak;fill(x0,y,z0,x0+w-1,y,z0+d-1,12);
   for(let yy=y+1;yy<=y+8;yy++)for(let x=x0;x<x0+w;x++)for(let z=z0;z<z0+d;z++){const e=x===x0||x===x0+w-1||z===z0||z===z0+d-1,cn=(x===x0||x===x0+w-1)&&(z===z0||z===z0+d-1);if(yy===y+4){this.set(x,yy,z,e?M[0]:M[1]);continue}this.set(x,yy,z,!e?0:cn?M[0]:yy===y+1?12:(yy===y+2||yy===y+6)&&(x+z)%2===0?19:M[1])}
   fill(x0,y+9,z0,x0+w-1,y+9,z0+d-1,this._vRF||226);this.set(x0+3,y+1,z0,287);this.set(x0+3,y+2,z0,288);this.set(x0+2,y+3,z0-1,7);this.set(x0+4,y+3,z0-1,7);
   for(let k=1;k<=3;k++){this.set(x0+1,y+k,z0+1+k,6);this.set(x0+1,y+4,z0+1+k,0)}
   F("sofa",x0+5,y+1,z0+2,0);F("coffee",x0+4,y+1,z0+2,0);F("tv",x0+3,y+1,z0+3,2);F("armchair",x0+4,y+1,z0+4,2);F("plant",x0+5,y+1,z0+1,0);F("clock",x0+5,y+1,z0+4,3);
   F("fridge",x0+2,y+1,z0+6,2);F("oven",x0+3,y+1,z0+6,2);F("counter",x0+4,y+1,z0+6,2);F("sink",x0+5,y+1,z0+6,2);F("floorlamp",x0+5,y+1,z0+5,0);
   F("bed",x0+4,y+5,z0+1,0,6);F("wardrobe",x0+5,y+5,z0+3,3);F("tablelamp",x0+5,y+5,z0+1,0);F("desk",x0+3,y+5,z0+1,0);
   F("toilet",x0+2,y+5,z0+6,2);F("bathtub",x0+4,y+5,z0+5,0);F("sink",x0+5,y+5,z0+4,3);F("washer",x0+3,y+5,z0+6,2)};
  /* a market stall: four posts, a striped wool roof and goods on the counter */
  const stall=(x,z,y,g)=>{for(const[a,b]of[[0,0],[2,0],[0,2],[2,2]]){this.set(x+a,y+1,z+b,4);this.set(x+a,y+2,z+b,4)}for(let a=0;a<3;a++)for(let b=0;b<3;b++)this.set(x+a,y+3,z+b,a%2?47:48);
   this.set(x+1,y+1,z,6);this.set(x+1,y+2,z,g)};
  // pick the flattest plains spot for the village
  let best=null;for(let t=0;t<220;t++){const x=randi(22,S-23),z=randi(22,S-23),h=H(x,z),bb=bio[x+z*S];if(h<=this.SEA+1||h>27+(this.GD||0))continue;let v=0;
   for(let i=-15;i<=15;i+=3)for(let j=-15;j<=15;j+=3)v+=Math.abs(H(x+i,z+j)-h);if(!best||v<best.v)best={x,z,h,v}}
  {const rx=Math.round((this._ox||0)/S),rz=Math.round((this._oz||0)/S),sx=Math.floor(rx/3),sz=Math.floor(rz/3),hh=Math.abs(Math.imul(sx,73856093)^Math.imul(sz,19349663)^this.seed)%9;
   if(wild||!(home||((rx-sx*3)+(rz-sz*3)*3===hh&&Math.random()<.7)))best=null}if(best)bud--;
  if(best){const {x:vx,z:vz}=best;let vy=best.h;const VY=vy;{let vb=bio[vx+vz*S];/* a village mostly on desert (or badlands) is a desert village, with sandstone houses, even if its very middle is not */{const c={};let n=0;for(let i=-12;i<=12;i+=4)for(let j=-12;j<=12;j+=4){const q=bio[Math.max(0,Math.min(S-1,vx+i))+Math.max(0,Math.min(S-1,vz+j))*S];c[q]=(c[q]||0)+1;n++}if((c[1]||0)>n*.35)vb=1;else if((c[6]||0)>n*.35)vb=6}
    // [posts, walls, roof, foundation, road, furniture wood]: plains oak and cobblestone, birch with stone bricks, forest timber frame (white walls, dark oak beams),
    // cherry pink, dark forest dark oak on mossy stone, swamp spruce with mossy roofs, taiga spruce, snow spruce under snow-covered slab roofs, desert sandstone, badlands red sandstone
    const PAL={0:[4,6,50,12,286,6],4:[78,80,6,36,286,80],7:[224,1000,226,12,286,226],8:[220,222,222,36,286,222],10:[224,226,50,32,286,226],3:[224,50,226,32,286,50],5:[51,50,226,12,286,50],9:[51,50,226,32,286,50],2:[51,50,50,36,286,50],1:[42,41,41,41,41,6],6:[84,84,84,84,83,6]}[vb]||[4,6,50,12,286,6];
    STY.oak=[PAL[0],PAL[1],50,6,PAL[1]];this._roofs=[PAL[2]];this._snowy=vb===2||vb===5||vb===9;this._vst="oak";this._vRF=PAL[2];/* each house picks its own roof from the materials of the place (oak, spruce, dark oak, brick, stone; sandstones in a desert) */this._vRoofs=vb===1?[41,42,84,20]:vb===6?[84,41,20]:vb===8?[222,6,226]:[PAL[2],6,50,226,20,12];this._vBase=PAL[3];this._vPath=PAL[4];this._vWood=PAL[5];this._vBio=vb;this._vGround=vb===1?9:vb===6?83:vb===2?8:vb===10||vb===5||vb===9?172:1;
    /* each village takes a style of its own, so no two look alike: classic timber, a walled town, a farm hamlet under thatch, a modern town of concrete and coloured glass,
       an eastern village of paper walls and tatami; the newer blocks are what they are built of */
    {const r=Math.random(),VS=vb===8?(r<.6?"east":r<.8?"classic":"farm"):vb===1||vb===6?(r<.45?"classic":r<.75?"walled":"modern"):r<.26?"classic":r<.46?"walled":r<.64?"farm":r<.84?"modern":"east";this._vStyle=VS;
     if(VS==="modern"){const wc=pick([1000,1008,1003,1006,1004]);STY.oak=[1015,wc,50,6,wc];this._vRoofs=[12,36,20];this._vWin=pick([1035,1032,1041,1104]);this._vBase=1007;this._vFloor=1076;this._vLamp=pick([1050,1052,1053,1055])}
     else if(VS==="east"){STY.oak=[224,1114,50,6,1114];this._vRoofs=[226,224];this._vWin=pick([1115,1116,1117]);this._vBase=222;this._vFloor=1087;this._vLamp=1098}
     else if(VS==="farm"){STY.oak=[PAL[0],vb===1||vb===6?1081:PAL[1],50,6,PAL[1]];this._vRoofs=[1086];this._vFloor=6}
     else if(VS==="walled"&&vb!==1&&vb!==6)this._vWin=pick([19,1040])}}
   flat(vx-12,vz-12,vx+12,vz+12,vy);this.village={x:vx,z:vz,y:vy};
   const RD=(this._padG===9?41:this._padG===83?83:0)||this._vPath||286,RDm=()=>RD===286&&Math.random()<.18?172:RD;for(let i=-12;i<=12;i++){this.set(vx+i,vy,vz,RDm());this.set(vx,vy,vz+i,RDm())}
   /* the village is spread wide, as in the original: every building three times further from the well, over 10-15 chunks, on a pad at the height of the land where it stands,
      joined to the square by a path that follows the ground, with lamp posts along it */
   /* the buildings stand close round the square (half the old spread); a main street runs east-west through the square and each building has its own side street
      at a right angle to it (no slanting paths), lit by black lamp posts; in a desert the pads and the streets are sand and sandstone, never grass */
   const SPK=1.5,ox0=this._ox,oz0=this._oz,gH=(X,Z)=>Math.max(this.SEA+1,this.colH(X,Z)[0]),hasC=(X,Z)=>this.cks.has(((X+this._ox)>>4)*65536+((Z+this._oz)>>4));
   const hot=(X,Z)=>{const b=this.colH(X+this._ox,Z+this._oz)[1];return b===1?9:b===6?83:0};
   const pad=(x0,z0,x1,z1,y)=>{for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const g=hasC(x,z),hs=hot(x,z);for(let yy=y-1;yy>0&&y-yy<40;yy--){const t=this.get(x,yy,z),hole=!t||this.B[t]?.liquid||this.B[t]?.cut||this.B[t]?.cross;if(g&&!hole&&yy<y-6||!g&&yy<y-6)break;if(!g||hole)this.set(x,yy,z,hs||2)}this.set(x,y,z,hs||this._padG||this._vGround||1);for(let yy=y+1;yy<Math.min(this.SH,y+28);yy++)if(!g||this.get(x,yy,z))this.set(x,yy,z,0)}
    /* no pit and no cliff at the pad's edge: the land slopes to it */{const hs=hot((x0+x1)>>1,(z0+z1)>>1);this._blend(x0,z0,x1,z1,y,hs||this._padG||this._vGround||1,hs||2)}};
   /* a street lamp at the road side: a tall post, an arm over the road and the lantern hanging from it */const lamp=(X,Y,Z,dx,dz)=>{for(let k=1;k<=4;k++)this.set(X,Y+k,Z,291);if(dx||dz){const ax=X+(dx||0),az=Z+(dz||0);if(!this.get(ax,Y+4,az)&&!this.get(ax,Y+3,az)){this.set(ax,Y+4,az,291);this.set(ax,Y+3,az,this._vLamp||1215);return}}this.set(X,Y+5,Z,this._vLamp||1215)};
   let lp=0;
   const seg=(xa,za,xb,zb,wide)=>{// one straight stretch of street along x or along z (local coordinates)
    const alongX=za===zb,n=Math.abs(alongX?xb-xa:zb-za),dx=alongX?Math.sign(xb-xa):0,dz=alongX?0:Math.sign(zb-za);
    for(let k=0;k<=n;k++){const x=xa+dx*k,z=za+dz*k;if(Math.abs(x-vx)<=12&&Math.abs(z-vz)<=12)continue;
     const y=gH(x+ox0,z+oz0),ws=wide&&alongX?[[0,-1],[0,0],[0,1]]:[[0,0]];/* side streets are one block wide */
     for(const[a,b]of ws){const g=hasC(x+a,z+b),hs=hot(x+a,z+b);this.set(x+a,y,z+b,hs?41:(a||b)?RDm():RD);for(let q=y-3;q<y;q++)if(!g||!this.get(x+a,q,z+b))this.set(x+a,q,z+b,hs||2);for(let q=y+1;q<y+4;q++)if(!g||this.get(x+a,q,z+b))this.set(x+a,q,z+b,0)}
     const sx=alongX?0:1,sz=alongX?(wide?2:1):0;
     if(++lp%9===0){const lx=x+sx,lz=z+sz;this.set(lx,y,lz,hot(lx,lz)||this._padG||this._vGround||1);lamp(lx,y,lz,-Math.sign(sx),-Math.sign(sz))}
     /* street furniture: now and then, and only where it stands free (not pressed against a house wall), facing the street */
     else if(lp%17===5&&Math.random()<.6){const ex=x-(sx?1:0),ez=z-(sz?2:0);const free=[[0,0],[1,0],[-1,0],[0,1],[0,-1]].every(([a,b])=>!this.get(ex+a,y+1,ez+b)&&!this.get(ex+a,y+2,ez+b));if(free){this.set(ex,y,ez,hot(ex,ez)||this._padG||this._vGround||1);F(pick(["bench","bench","barrel","flowerpot"]),ex,y+1,ez,sx?1:0)}}
     else if(lp%37===11&&Math.random()<.4){/* a parked car now and then, fewer than before, facing the way the traffic goes on its side of the street */const cx2=x+(alongX?0:1),cz2=z+(alongX?1:0);F("car",cx2,y+1,cz2,0);const c=NF[NF.length-1];c.col=pick(["#c62828","#1565c0","#2e7d32","#f9a825","#6a1b9a","#eeeeee","#37474f"]);c.hd=alongX?-Math.PI/2:0}}};
   const path=(x1,z1)=>{seg(vx,vz,x1,vz,true);seg(x1,vz,x1,z1,false)};
   // every path is laid first and every building after, so no path cuts a hole through a wall built before it
   const JOBS=[],at=(ax,az,w,d,fn)=>JOBS.push([ax,az,w,d,fn]),runAt=()=>{for(const[ax,az,w,d]of JOBS){const sx=Math.round(ax*(SPK-1)),sz=Math.round(az*(SPK-1));path(vx+ax+sx+(w>>1),vz+az+sz+(az<0?d+2:-2))}
    for(const[ax,az,w,d,fn]of JOBS){const sx=Math.round(ax*(SPK-1)),sz=Math.round(az*(SPK-1)),gy=gH(ox0+vx+ax+sx+(w>>1),oz0+vz+az+sz+(d>>1));
     this._ox=ox0+sx;this._oz=oz0+sz;this._vsx=sx;this._vsz=sz;vy=gy;
     try{pad(vx+ax-2,vz+az-2,vx+ax+w+1,vz+az+d+1,gy);fn()}finally{this._ox=ox0;this._oz=oz0;this._vsx=this._vsz=0;vy=VY}}JOBS.length=0};
   fill(vx-1,vy-3,vz-1,vx+1,vy,vz+1,12);fill(vx,vy-2,vz,vx,vy,vz,10);for(const[a,b]of[[-1,-1],[1,-1],[-1,1],[1,1]]){this.set(vx+a,vy+1,vz+b,4);this.set(vx+a,vy+2,vz+b,4)}fill(vx-1,vy+3,vz-1,vx+1,vy+3,vz+1,6);
   // the work houses: a bar, the blacksmith, the library, a tailor, the farmer, a shop and the clinic
   // every village shuffles who works where and what each house is built from, so no two villages look alike
   const shuf=a=>{for(let i=a.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[a[i],a[j]]=[a[j],a[i]]}return a},MATS=["oak","spruce","stone","brick","cherry","dark"];
   const bigR=shuf(["bar","smith","library","tailor"]),smlR=shuf(["farmer","shop","clinic"]);
   const SLOT=[[-9,-9,6,6,"s",bigR[0]],[3,-9,6,6,"s",bigR[1]],[-9,4,6,6,"n",bigR[2]],[3,5,7,6,"n",bigR[3]],[-15,-3,5,5,"s",smlR[0]],[10,-3,5,6,"s",smlR[1]],[10,5,5,5,"n",smlR[2]]];
   for(const[a,b,w,d,dr,role]of SLOT){const m=pick(MATS);at(a,b,w,d,()=>{house(vx+a,vz+b,vy,w,d,dr,m,role);if(w>=6&&Math.random()<(role==="bar"?.7:.35))cellar(vx+a,vz+b,vy,w,d)})}
   F("table",vx+2,vy+1,vz+2,0);F("chair",vx+2,vy+1,vz+3,0);F("chair",vx+3,vy+1,vz+2,1);
   for(let x=vx-9;x<=vx-4;x++)for(let z=vz+1;z<=vz+2;z++){this.set(x,vy,z,2);this.set(x,vy+1,z,pick([39,40,31,38]))}
   for(const[a,b]of[[-2,-2],[2,2],[-2,2],[2,-2]]){this.set(vx+a*3,vy+1,vz+b,12);this.set(vx+a*3,vy+2,vz+b,7)}
   // the outer ring: a kitchen, market stalls, a bell tower, a big farm, a dark oak house, a cherry house and a watchtower
   const mo=new Date().getMonth(),dy=new Date().getDate(),xmas=mo===11||mo===0&&dy<8,hal=mo===9||mo===10&&dy<3,eas=mo===2&&dy>20||mo===3&&dy<26,chest=(X,Y,Z,id,loot)=>{F("chest",X,Y,Z,0,6);NF[NF.length-1].loot=loot};
   if(xmas||this._snowy)chest(vx+6,vy+1,vz-4,1088,{621:1,647:6,648:4,539:2,104:1,659:1,664:2});
   if(hal)chest(vx-6,vy+1,vz+4,1088,{630:2,647:8,635:2,636:1,103:3});
   if(eas){F("basket",vx-3,vy+1,vz-3,0);F("bunny",vx+3,vy+1,vz+3,0);F("eggred",vx-5,vy+1,vz+5,0);F("eggblue",vx+5,vy+1,vz-6,0);chest(vx-6,vy+1,vz-4,1088,{643:3,638:1,639:1,640:1})}
   if(xmas||this._snowy){F("xmastreebig",vx+4,vy+1,vz-4,0);F("giftred",vx+5,vy+1,vz-3,0);F("giftblue",vx+3,vy+1,vz-3,1);F("lights",vx-4,vy+1,vz-2,1);F("lights",vx+4,vy+1,vz+2,1);F("snowman",vx-4,vy+1,vz+3,0);F("santa",vx+2,vy+1,vz-5,0)}
   else if(hal||Math.random()<.35)at(15,15,6,6,()=>{const ox=vx+15,oz=vz+15;F("jack",ox-1,vy+1,oz+6,0);F("jack",ox+6,vy+1,oz+6,0);F("web",ox,vy+3,oz-1,0);F("cauldron",ox+3,vy+1,oz+7,0);F("grave",ox-2,vy+1,oz+3,1)});
   at(-21,-21,6,5,()=>house(vx-21,vz-21,vy,6,5,"s","cherry","cook"));
   at(-11,-20,17,3,()=>{stall(vx-11,vz-20,vy,39);stall(vx-6,vz-20,vy,40);stall(vx+3,vz-20,vy,240)});
   at(15,-21,5,5,()=>{const bx=vx+15,bz=vz-21;fill(bx,vy,bz,bx+4,vy,bz+4,36);for(let yy=vy+1;yy<=vy+10;yy++)for(let a=0;a<5;a++)for(let b=0;b<5;b++){const e=a===0||a===4||b===0||b===4;if(!e){this.set(bx+a,yy,bz+b,0);continue}
     const corner=(a===0||a===4)&&(b===0||b===4),open=yy>=vy+8&&!corner;this.set(bx+a,yy,bz+b,open?0:corner?12:(yy===vy+4&&(a===2||b===2))?19:36)}
    this.set(bx+2,vy+1,bz+4,287);this.set(bx+2,vy+2,bz+4,288);fill(bx,vy+11,bz,bx+4,vy+11,bz+4,36);this.set(bx+2,vy+12,bz+2,36);this.set(bx+2,vy+10,bz+2,34);this.set(bx+1,vy+7,bz+1,7);
    for(let k=0;k<8;k++){const p=[[1,1],[2,1],[3,1],[3,2],[3,3],[2,3],[1,3],[1,2]][k];this.set(bx+p[0],vy+1+k,bz+p[1],k%2?36:12)}});
   at(-21,16,13,6,()=>{const fx=vx-21,fz=vz+16;for(let x=fx;x<fx+13;x++)for(let z=fz;z<fz+6;z++){const edge=x===fx||x===fx+12||z===fz||z===fz+5;if(edge){this.set(x,vy,z,4);continue}
     if(x===fx+6){this.set(x,vy,z,10);continue}this.set(x,vy,z,1195);this.set(x,vy+1,z,[1199,1202,1205,1208][(x<fx+6?0:2)+(z%2)])}this.set(fx+6,vy+1,fz,7);this.set(fx+6,vy+1,fz+5,7)});
   at(3,15,7,6,()=>{house(vx+3,vz+15,vy,7,6,"n","dark");cellar(vx+3,vz+15,vy,7,6)});
   at(15,15,6,6,()=>house(vx+15,vz+15,vy,6,6,"n","oak"));
   // more homes, each one different inside, and a chapel with a bell tower at the south end
   at(30,22,6,6,()=>house(vx+30,vz+22,vy,6,6,"n",pick(["oak","spruce","brick","cherry"])));at(-32,26,6,6,()=>house(vx-32,vz+26,vy,6,6,"n",pick(["oak","spruce","stone"])));
   at(-4,38,7,11,()=>house(vx-4,vz+38,vy,7,11,"n","stone","church"));
   at(15,2,7,8,()=>villa(vx+15,vz+2,vy));
   at(-20,5,3,3,()=>{const tx=vx-20,tz=vz+5;for(let yy=vy;yy<=vy+7;yy++)for(let a=0;a<3;a++)for(let b=0;b<3;b++){const e=a!==1||b!==1;this.set(tx+a,yy,tz+b,e&&yy<vy+7?(a!==1&&b!==1?4:yy>vy+1&&yy<vy+6?0:6):6)}
    for(let a=-1;a<=3;a++)for(let b=-1;b<=3;b++)if(a<0||a>2||b<0||b>2){this.set(tx+a,vy+7,tz+b,6);if(a===-1||a===3||b===-1||b===3)this.set(tx+a,vy+8,tz+b,(a+b)%2?4:0)}this.set(tx+1,vy+8,tz+1,7)});
   const post=(X,Z)=>{if(!this.get(X,vy+1,Z)&&!this.get(X,vy+2,Z)&&!this.get(X,vy+3,Z)&&this.get(X,vy,Z)!==RD){this.set(X,vy+1,Z,291);this.set(X,vy+2,Z,291);this.set(X,vy+3,Z,this._vLamp||1215)}};
   for(let i=-12;i<=12;i+=6)if(Math.abs(i)>3)for(const s of[-1,1]){post(vx+i,vz+s*2);post(vx+s*2,vz+i)}
   // street life: benches, barrels, flower pots, mailboxes and crates scattered along the roads, different every time
   {const DEC=["bench","barrel","flowerpot","barrel","flowerpot","mailbox","bench","basket"],free=(X,Z)=>!this.get(X,vy+1,Z)&&!this.get(X,vy+2,Z)&&this.get(X,vy,Z)&&this.get(X,vy,Z)!==RD;
    for(let i=-14;i<=14;i++)if(Math.abs(i)>4&&Math.random()<.16)for(const s of[-1,1]){if(Math.random()<.5)continue;const along=Math.random()<.5,X=along?vx+i:vx+s*3,Z=along?vz+s*3:vz+i;if(free(X,Z))F(pick(DEC),X,vy+1,Z,along?(s>0?0:2):(s>0?1:3))}}
   // fields around the village (wheat, carrots, potatoes, tomatoes in rows with water in the middle), a farm with a fenced pen and a barn
   const field=(fx,fz,w,d,crop)=>{flat(fx-1,fz-1,fx+w,fz+d,vy);for(let x=fx-1;x<=fx+w;x++)for(let z=fz-1;z<=fz+d;z++){const edge=x===fx-1||x===fx+w||z===fz-1||z===fz+d;if(edge){this.set(x,vy,z,4);continue}
     if((z-fz)%4===2){this.set(x,vy,z,10);continue}this.set(x,vy,z,1195);this.set(x,vy+1,z,crop+(Math.random()<.7?3:Math.random()<.5?2:1))}
    this.set(fx-1,vy+1,fz-1,7);this.set(fx+w,vy+1,fz-1,7);this.set(fx-1,vy+1,fz+d,7);this.set(fx+w,vy+1,fz+d,7)};
   at(24,-12,9,7,()=>field(vx+24,vz-12,9,7,1196));at(24,-2,9,7,()=>field(vx+24,vz-2,9,7,1200));at(-8,-33,7,8,()=>field(vx-8,vz-33,7,8,1203));at(2,-33,7,8,()=>field(vx+2,vz-33,7,8,1206));
   at(24,8,15,11,()=>{const px=vx+24,pz=vz+8;flat(px-1,pz-1,px+14,pz+10,vy);this.set(px+7,vy+1,pz+7,30);
    // the barn: red-brown walls, a dark roof, hay inside
    for(let x=px+10;x<=px+14;x++)for(let z=pz;z<=pz+6;z++)for(let yy=vy+1;yy<=vy+4;yy++){const e=x===px+10||x===px+14||z===pz||z===pz+6;this.set(x,yy,z,yy===vy+4?(this._vRF||226):e?((x===px+10||x===px+14)&&(z===pz||z===pz+6)?STY.oak[0]:STY.oak[1]):0)}
    this.set(px+10,vy+1,pz+3,287);this.set(px+10,vy+2,pz+3,288);for(const[a,b]of[[12,1],[13,1],[13,2],[12,5],[13,5]])this.set(px+a,vy+1,pz+b,45);this.set(px+13,vy+2,pz+1,45);this.set(px+11,vy+3,pz+3,7);
    this._pen={x:px+4+this._vsx,z:pz+4+this._vsz}});
   // the style's own places: more fields, beehives and berry bushes for a farm hamlet, a glass office tower in a modern town, a shrine in an eastern village
   const VS=this._vStyle;
   if(VS==="farm"){at(-34,-8,9,7,()=>field(vx-34,vz-8,9,7,1196));at(-34,2,9,7,()=>field(vx-34,vz+2,9,7,1206));
    at(-6,24,9,4,()=>{for(let k=0;k<4;k++)this.set(vx-6+k*2,vy+1,vz+25,1107);for(let k=0;k<8;k++)this.set(vx-6+k,vy+1,vz+27,1112);this.set(vx-6,vy+1,vz+24,45);this.set(vx-5,vy+1,vz+24,45);this.set(vx-6,vy+2,vz+24,45)})}
   if(VS==="modern")at(-21,-9,6,6,()=>{const bx=vx-21,bz=vz-9,c=STY.oak[1],gl=this._vWin||1035;for(let yy=vy+1;yy<=vy+14;yy++)for(let a=0;a<6;a++)for(let b=0;b<6;b++){const e=a===0||a===5||b===0||b===5,cn=(a===0||a===5)&&(b===0||b===5),fl=(yy-vy)%4===0;
     if(!e){this.set(bx+a,yy,bz+b,fl?1076:0);continue}this.set(bx+a,yy,bz+b,cn||fl?c:gl)}fill(bx,vy+15,bz,bx+5,vy+15,bz+5,1007);this.set(bx+2,vy+1,bz+5,1163);this.set(bx+2,vy+2,bz+5,1164);this.set(bx+2,vy+16,bz+2,this._vLamp||1050);
     F("sofa",bx+1,vy+1,bz+1,0);F("desk",bx+4,vy+1,bz+1,0);F("officechair",bx+4,vy+1,bz+2,2);F("plant",bx+1,vy+1,bz+4,0)});
   if(VS==="east")at(-30,-4,6,5,()=>{const sx=vx-30,sz=vz-4;
     for(let x=sx;x<sx+6;x++)for(let z=sz;z<sz+5;z++){this.set(x,vy,z,222);const cn=(x===sx||x===sx+5)&&(z===sz||z===sz+4);for(let yy=vy+1;yy<=vy+3;yy++)this.set(x,yy,z,cn?1014:z===sz?1114:0)}
     for(let x=sx-1;x<=sx+6;x++)for(let z=sz-1;z<=sz+5;z++)this.set(x,vy+4,z,226);for(let x=sx;x<sx+6;x++)for(let z=sz;z<sz+5;z++)this.set(x,vy+5,z,256);
     this.set(sx+2,vy+1,sz+1,1100);this.set(sx+3,vy+1,sz+1,1160);for(const q of[sx-1,sx+6]){this.set(q,vy+1,sz+6,36);this.set(q,vy+2,sz+6,1098)}});
   if(this.modVillage)this.modVillage({at,house,fill,F,field,gy:()=>vy,vx,vz,STY,VS});
   runAt();
   // a red gate over the main street of an eastern village; a wall with towers and gates round a walled town
   if(VS==="east"){const tx=vx-16,ty=gH(tx+ox0,vz+oz0);for(const s of[-2,2])for(let k=1;k<=5;k++)this.set(tx,ty+k,vz+s,1014);for(let s=-3;s<=3;s++)this.set(tx,ty+5,vz+s,1014);for(let s=-4;s<=4;s++)this.set(tx,ty+6,vz+s,1015)}
   if(VS==="walled"){const R=56,WB=this._vBio===1||this._vBio===6?1081:pick([36,1071,1066]),lit=this._vLamp||1215;
    for(let i=-R;i<=R;i++)for(const[x,z,al]of[[vx+i,vz-R,1],[vx+i,vz+R,1],[vx-R,vz+i,0],[vx+R,vz+i,0]]){if(Math.abs(i)<=2)continue;
     const y=gH(x+ox0,z+oz0);if(y<=this.SEA)continue;const tw=(i+R)%28===0||Math.abs(i)===3,top=tw?7:4;for(let q=0;q<=top;q++)this.set(x,y+q,z,WB);if(!tw&&(i&1))this.set(x,y+top+1,z,WB);
     if(tw){for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){for(let q=1;q<=top;q++)this.set(x+a,y+q,z+b,WB);this.set(x+a,y+top+1,z+b,WB)}this.set(x,y+top+1,z,lit)}}}}
  // a ruined tower with something shiny on top (rare: towers stood in almost every region)
  if(!wild&&P(.07))for(let t=0;t<200;t++){const x=randi(6,S-7),z=randi(6,S-7),h=H(x,z);if(h<=this.SEA+1||(best&&Math.hypot(x-best.x,z-best.z)<20))continue;
   const top=h+9;for(let y=h;y<=top;y++)for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++){const edge=Math.abs(i)===2||Math.abs(j)===2;if(!edge){if(y>h)this.set(x+i,y,z+j,0);continue}
    if(y>top-2&&Math.random()<.45)continue;this.set(x+i,y,z+j,Math.random()<.35?32:36)}
   fill(x-1,h,z-1,x+1,h,z+1,36);for(let y=h+1;y<top;y++){const s=(y-h)%4;const p=[[-1,-1],[1,-1],[1,1],[-1,1]][s];this.set(x+p[0],y,z+p[1],36)}
   this.set(x,h+1,z+2,0);this.set(x,h+2,z+2,0);this.set(x,top-1,z,34);this.set(x+1,top-1,z,7);this.tower={x,z};break}
  // a desert well
  if(!wild&&P(.3))for(let t=0;t<120;t++){const x=randi(4,S-5),z=randi(4,S-5),h=H(x,z);if(bio[x+z*S]!==1)continue;fill(x-1,h,z-1,x+1,h+1,z+1,20);this.set(x,h+1,z,10);this.set(x,h,z,10);
   for(const[a,b]of[[-1,-1],[1,1],[-1,1],[1,-1]])this.set(x+a,h+2,z+b,20);fill(x-1,h+3,z-1,x+1,h+3,z+1,20);break}
  /* more places: a desert pyramid with a treasure chamber, an igloo, a windmill, a lighthouse and a farm */
  const used=[];if(best)used.push({x:best.x,z:best.z,r:90});if(this.tower)used.push({x:this.tower.x,z:this.tower.z,r:6});
  const spot=(b0,r,near)=>{let b=null;for(let t=0;t<500;t++){const x=randi(r+3,S-r-4),z=randi(r+3,S-r-4),h=H(x,z);if(h<=this.SEA+1||h>27)continue;
    if(used.some(u=>Math.hypot(u.x-x,u.z-z)<u.r+r-3))continue;if(b0!=null&&bio[x+z*S]!==b0)continue;
    if(near){let w=false;for(let i=-r-5;i<=r+5&&!w;i+=2)for(let j=-r-5;j<=r+5;j+=2){const xx=x+i,zz=z+j;if(xx>0&&zz>0&&xx<S&&zz<S&&H(xx,zz)<=this.SEA){w=true;break}}if(!w)continue}
    let v=0;for(let i=-r;i<=r;i+=3)for(let j=-r;j<=r;j+=3)v+=Math.abs(H(x+i,z+j)-h);if(!b||v<b.v)b={x,z,h,v}}
   if(b)used.push({x:b.x,z:b.z,r});return b};
  const lvl=(x0,z0,x1,z1,y,top,under)=>{for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){for(let yy=1;yy<y;yy++){const c=this.get(x,yy,z);if(!c||this.B[c]?.liquid)this.set(x,yy,z,yy>y-3?under:3)}this.set(x,y,z,top);for(let yy=y+1;yy<y+16&&yy<this.SH;yy++)this.set(x,yy,z,0);hm[x+z*S]=y}};
  // desert pyramid: stepped sandstone, a chamber with a lapis pedestal and gold, TNT under the floor
  const PY=!wild&&P(.18)?(spot(1,9)||(home?spot(null,9):null)):null;
  if(PY){const x=PY.x,z=PY.z,y=PY.h;lvl(x-9,z-9,x+9,z+9,y,9,9);
   for(let k=0;k<8;k++){const r=7-k;fill(x-r,y+1+k,z-r,x+r,y+1+k,z+r,41)}
   fill(x-3,y+1,z-3,x+3,y+4,z+3,0);
   for(let i=-3;i<=3;i++)for(let j=-3;j<=3;j++)this.set(x+i,y,z+j,(Math.abs(i)+Math.abs(j))%2?42:44);
   for(const[a,b]of[[-3,-3],[3,-3],[-3,3],[3,3]])fill(x+a,y+1,z+b,x+a,y+3,z+b,42);
   fill(x-1,y+1,z+3,x+1,y+3,z+7,0);for(let i=-1;i<=1;i++)this.set(x+i,y,z+5,42);
   this.set(x,y-1,z,24);this.set(x,y-2,z,24);this.set(x,y,z,44);this.set(x,y+1,z,34);
   for(const[a,b]of[[-2,-2],[2,-2],[-2,2],[2,2]])this.set(x+a,y+1,z+b,7);
   this.set(x,y+9,z,34);this.pyramid={x,z,y}}
  // igloo: a dome of snow blocks, planks inside, a table and a torch
  const IG=!wild&&P(.18)?(spot(2,5)||(home?spot(null,5):null)):null;
  if(IG){const x=IG.x,z=IG.z,y=IG.h;lvl(x-5,z-5,x+5,z+5,y,8,2);
   for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++)for(let c=0;c<=4;c++){const d=Math.sqrt(a*a+b*b+c*c);if(d<=4.4&&d>3.3)this.set(x+a,y+1+c,z+b,46)}
   fill(x-3,y,z-3,x+3,y,z+3,6);fill(x,y+1,z+3,x,y+2,z+5,0);for(let i=3;i<=5;i++)this.set(x,y,z+i,6);
   this.set(x-2,y+1,z-2,21);this.set(x+2,y+1,z-2,23);this.set(x-2,y+1,z+2,7);this.set(x+2,y+1,z+2,7);this.igloo={x,z,y}}
  // a runic ruin: a broken ring of runic pillars round an old floor, a tower chest in the middle
  const RU=!wild&&P(.1)?spot(null,5):null;
  if(RU){const x=RU.x,z=RU.z,y=RU.h;lvl(x-5,z-5,x+5,z+5,y,1066,3);
   for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++)if(Math.random()<.85)this.set(x+a,y,z+b,(a+b)%3===0?1067:1066);
   for(let k=0;k<8;k++){const an=k*Math.PI/4,px=x+Math.round(Math.cos(an)*4),pz=z+Math.round(Math.sin(an)*4),h=randi(1,5);for(let q=1;q<=h;q++)this.set(px,y+q,pz,1068);if(h>=4)this.set(px,y+h+1,pz,1067)}
   this.set(x,y+1,z,1069);this.stores=this.stores||{};this.stores[x+","+(y+1)+","+z]={104:1,35:1,1067:2,647:3};this.set(x+1,y+1,z,1100);this.set(x-1,y+1,z,1100)}
  // a marble temple: a stepped base, columns of carved marble, a quartz roof, silver lights inside and a chest
  const MT=!wild&&P(.08)?(spot(0,7)||spot(3,7)):null;
  if(MT){const x=MT.x,z=MT.z,y=MT.h;lvl(x-7,z-7,x+7,z+7,y,1,2);fill(x-6,y,z-6,x+6,y,z+6,1076);fill(x-5,y+1,z-5,x+5,y+1,z+5,1076);
   for(let a=-5;a<=5;a+=2)for(const b of[-5,5])for(let q=2;q<=6;q++){this.set(x+a,y+q,z+b,1077);this.set(x+b,y+q,z+a,1077)}
   fill(x-6,y+7,z-6,x+6,y+7,z+6,1080);fill(x-4,y+8,z-4,x+4,y+8,z+4,1080);fill(x-2,y+9,z-2,x+2,y+9,z+2,1080);
   this.set(x,y+6,z,1099);this.set(x-3,y+2,z-3,1100);this.set(x+3,y+2,z-3,1100);this.set(x,y+2,z-4,1160);this.set(x,y+2,z,1069);this.stores=this.stores||{};this.stores[x+","+(y+2)+","+z]={104:2,35:1,1076:6,1160:1}}
  // a desert hamlet of mud brick: three huts with flat roofs and crates, a sandstone well
  const MH=!wild&&P(.15)?spot(1,8):null;
  if(MH){const x0=MH.x,z0=MH.z,y=MH.h;lvl(x0-8,z0-8,x0+8,z0+8,y,9,9);
   for(const[ax,az]of[[-7,-7],[2,-6],[-4,2]]){const hx=x0+ax,hz=z0+az;for(let a=0;a<5;a++)for(let b=0;b<5;b++)for(let q=1;q<=4;q++){const e=a===0||a===4||b===0||b===4;this.set(hx+a,y+q,hz+b,q===4?1081:e?(q===2&&(a===2||b===2)?0:1081):0)}
    this.set(hx+2,y+1,hz+4,0);this.set(hx+2,y+2,hz+4,0);this.set(hx+1,y+1,hz+1,pick([1088,1089,1092]));this.set(hx+3,y+1,hz+1,1086)}
   fill(x0+3,y,z0+3,x0+5,y+1,z0+5,41);this.set(x0+4,y+1,z0+4,10);this.set(x0+4,y,z0+4,10)}
  // windmill: a brick-and-timber tower, a spruce roof and four sails of wool
  const WM=!wild&&P(.08)?(spot(0,5)||spot(null,5)):null;
  if(WM){const x=WM.x,z=WM.z,y=WM.h;lvl(x-4,z-4,x+4,z+4,y,1,2);
   for(let k=0;k<9;k++){const r=k<6?2:1;for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){const edge=Math.abs(a)===r||Math.abs(b)===r;this.set(x+a,y+1+k,z+b,edge?(k<3?36:Math.abs(a)===r&&Math.abs(b)===r?51:50):0)}}
   for(let k=0;k<3;k++){const r=2-k;fill(x-r,y+10+k,z-r,x+r,y+10+k,z+r,50)}
   fill(x,y+1,z+2,x,y+2,z+2,0);this.set(x,y+4,z+2,19);this.set(x-2,y+4,z,19);this.set(x+2,y+4,z,19);this.set(x,y+1,z,21);this.set(x+1,y+1,z-1,7);
   const hy=y+7,hz=z+2;this.set(x,hy,hz,51);
   for(let i=1;i<=5;i++){for(const[dx,dy]of[[i,0],[-i,0],[0,i],[0,-i]]){this.set(x+dx,hy+dy,hz,i%2?50:51);if(i>=2){const px=dx?0:1,py=dx?1:0;this.set(x+dx+px,hy+dy+py,hz,47);this.set(x+dx-px,hy+dy-py,hz,i%2?47:48)}}}
   this.mill={x,z,y}}
  // lighthouse on the shore: quartz with red bands and a glowstone lamp
  const LH=!wild&&P(.07)?spot(null,3,true):null;
  if(LH){const x=LH.x,z=LH.z,y=LH.h;lvl(x-3,z-3,x+3,z+3,y,12,3);
   for(let k=0;k<13;k++){const r=2;for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){const edge=Math.abs(a)===r||Math.abs(b)===r;
     if(!edge){this.set(x+a,y+1+k,z+b,k===11?43:0);continue}
     this.set(x+a,y+1+k,z+b,k>=10&&k<=12?19:(Math.floor(k/3)%2)?48:49)}}
   fill(x-2,y+14,z-2,x+2,y+14,z+2,49);this.set(x,y+15,z,7);fill(x,y+1,z+2,x,y+2,z+2,0);for(let k=0;k<10;k++){const a=[[1,0],[0,1],[-1,0],[0,-1]][k%4];this.set(x+a[0],y+1+k,z+a[1],k<10?49:0)}
   this.lighthouse={x,z,y}}
  // farm: a fenced plot with a water channel, crops, hay and a lantern post
  const FM=!wild&&P(.2)?(spot(0,5)||spot(null,5)):null;
  if(FM){const x=FM.x,z=FM.z,y=FM.h;lvl(x-5,z-4,x+5,z+4,y,1,2);
   for(let a=-4;a<=4;a++)for(let b=-3;b<=3;b++){const wall=Math.abs(a)===4||Math.abs(b)===3;if(wall){this.set(x+a,y,z+b,2);continue}
    if(b===0){this.set(x+a,y,z+b,10);continue}this.set(x+a,y,z+b,2);this.set(x+a,y+1,z+b,[39,40,31,38][(a+b+8)%4])}
   for(const[a,b]of[[-4,-3],[4,-3],[-4,3],[4,3]]){this.set(x+a,y+1,z+b,4);this.set(x+a,y+2,z+b,7)}
   this.set(x-5,y+1,z,45);this.set(x-5,y+2,z,45);this.set(x+5,y+1,z,45);this.farm={x,z,y}}
  /* lakes: flat spots turned into ponds with a sand rim */
  this.lakes=[];const nL=!wild&&Math.random()<.08?1:0;for(let n=0,t=0;n<nL&&t<500;t++){const rx=randi(3,6),rz=randi(3,6),x=randi(rx+4,S-rx-5),z=randi(rz+4,S-rz-5),w=H(x,z);
   if(w<=this.SEA+2||w>24||used.some(u=>Math.hypot(u.x-x,u.z-z)<u.r+Math.max(rx,rz)+3))continue;
   lvl(x-rx-2,z-rz-2,x+rx+2,z+rz+2,w,1,2);
   for(let i=-rx-1;i<=rx+1;i++)for(let j=-rz-1;j<=rz+1;j++){const d=(i*i)/(rx*rx)+(j*j)/(rz*rz),X=x+i,Z=z+j;
    if(d<=1){this.set(X,w,Z,10);this.set(X,w-1,Z,10);this.set(X,w-2,Z,9);hm[X+Z*S]=w-2}else if(d<=1.6)this.set(X,w,Z,9)}
   used.push({x,z,r:Math.max(rx,rz)+2});this.lakes.push({x,z,y:w});n++}
  /* ruined towers and stone circles */
  for(let n=0;n<(!wild&&P(.05)?1:0);n++){const T=spot(null,4);if(!T)break;const x=T.x,z=T.z,y=T.h;lvl(x-3,z-3,x+3,z+3,y,1,2);
   for(let yy=1;yy<=8;yy++)for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const e=Math.abs(a)===2||Math.abs(b)===2;if(!e)continue;if(Math.random()<yy/12)continue;this.set(x+a,y+yy,z+b,Math.random()<.35?32:36)}
   this.set(x,y+1,z,Math.random()<.5?34:7);this.set(x+2,y+1,z,0);this.set(x+2,y+2,z,0);this.ruin=this.ruin||[];this.ruin.push({x,z,y})}
  const C=!wild&&P(.1)?spot(null,6):null;if(C){const x=C.x,z=C.z,y=C.h;lvl(x-6,z-6,x+6,z+6,y,1,2);for(let k=0;k<8;k++){const a=k/8*Math.PI*2,X=Math.round(x+Math.cos(a)*5),Z=Math.round(z+Math.sin(a)*5);for(let yy=1;yy<=3+(k%2);yy++)this.set(X,y+yy,Z,k%3?32:36)}this.set(x,y+1,z,35);this.circle={x,z,y}}
  /* a harbour: a wooden pier out over the sea with a moored ship (hull, mast, sail, cabin) and a boat */
  {let hb=null;const findHb=()=>{for(let t=0;t<900&&!hb;t++){const x=randi(10,S-11),z=randi(10,S-11);if(H(x,z)<this.SEA+1||H(x,z)>this.SEA+7)continue;
    for(const[dx,dz]of[[1,0],[-1,0],[0,1],[0,-1]]){let ok=true;for(let k=3;k<=15&&ok;k++){const X=x+dx*k,Z=z+dz*k;if(X<2||Z<2||X>S-3||Z>S-3||H(X,Z)>this.SEA-1)ok=false;for(let q=-2;q<=2&&ok;q++){const X2=X+dz*q,Z2=Z+dx*q;if(X2<1||Z2<1||X2>S-2||Z2>S-2||H(X2,Z2)>this.SEA-1)ok=false}}
     if(ok&&!used.some(u=>Math.hypot(u.x-x,u.z-z)<u.r+6)){hb={x,z,dx,dz};break}}}
   };if(!wild&&P(.3))findHb();
   // no open sea on this map: a bay is cut in from the edge furthest from the village
   if(hb){const {x,z,dx,dz}=hb,y=this.SEA+1,sx=dz,sz=dx;
    for(let k=-1;k<=9;k++)for(let q=-1;q<=1;q++){const X=x+dx*k+sx*q,Z=z+dz*k+sz*q;this.set(X,y,Z,6);for(let yy=y+1;yy<y+5;yy++)if(this.get(X,yy,Z)&&!this.B[this.get(X,yy,Z)]?.liquid)this.set(X,yy,Z,0);if(Math.abs(q)===1&&k%3===0){for(let yy=y-4;yy<y;yy++)this.set(X,yy,Z,4);this.set(X,y+1,Z,4);if(k%6===0)this.set(X,y+2,Z,7)}}
    for(let k=0;k<3;k++)this.set(x+dx*k+sx*2,y+1,z+dz*k+sz*2,45);
    // the ship lies along the pier, two blocks off it
    const o={x:x+dx*10+sx*3,z:z+dz*10+sz*3},L=7;const at=(a,b)=>({X:o.x+dx*a+sx*b,Z:o.z+dz*a+sz*b});
    for(let a=-L;a<=L;a++){const wdt=a===-L||a===L?0:Math.abs(a)>=L-1?1:2;for(let b=-wdt;b<=wdt;b++){const{X,Z}=at(a,b);this.set(X,this.SEA,Z,51);const side=Math.abs(b)===wdt;if(side){this.set(X,this.SEA+1,Z,50);this.set(X,this.SEA+2,Z,50)}else{this.set(X,this.SEA+1,Z,50);this.set(X,this.SEA+2,Z,0)}}}
    for(let a=-L+1;a<=L-1;a++)for(let b=-1;b<=1;b++){const{X,Z}=at(a,b);this.set(X,this.SEA-1,Z,50)}
    {const{X,Z}=at(0,0);for(let yy=this.SEA+2;yy<this.SEA+11;yy++)this.set(X,yy,Z,51);for(let b=-2;b<=2;b++)for(let yy=this.SEA+4+Math.abs(b);yy<this.SEA+10;yy++){const q=at(1,b);this.set(q.X,yy,q.Z,47)}}
    {for(let a=-L+2;a<=-L+4;a++)for(let b=-1;b<=1;b++){const{X,Z}=at(a,b);for(let yy=this.SEA+2;yy<=this.SEA+3;yy++)this.set(X,yy,Z,(Math.abs(b)===1||a===-L+2)?50:0);this.set(X,this.SEA+4,Z,51)}const c=at(-L+3,0);F("table",c.X,this.SEA+2,c.Z,0,50);const c2=at(-L+4,0);this.set(c2.X,this.SEA+2,c2.Z,0);this.set(c2.X,this.SEA+3,c2.Z,0);const c3=at(-L+3,1);F("chair",c3.X,this.SEA+2,c3.Z,0,50)}
    const bt=at(2,-4);F("boat",bt.X,this.SEA+.85,bt.Z,0,6);
    used.push({x,z,r:8});used.push({x:o.x,z:o.z,r:9});this.harbour={x,z,y}}}
  /* a mineshaft: plank-floored tunnels with log frames and torches under the hills, with a way down from the surface */
  {for(let n=0,t=0;n<(P(.3)?1:0)&&t<400;t++){const x=randi(12,S-13),z=randi(12,S-13),h=H(x,z);if(h<this.SEA+6)continue;const y=randi(6,Math.min(14,h-8));if(used.some(u=>Math.hypot(u.x-x,u.z-z)<u.r+2))continue;
    const dig=(X,Z,dirx,dirz,len)=>{for(let k=0;k<len;k++){const a=X+dirx*k,b=Z+dirz*k;if(a<2||b<2||a>S-3||b>S-3)break;for(let q=-1;q<=1;q++)for(let yy=y+1;yy<=y+3;yy++)this.set(a+dirz*q,yy,b+dirx*q,0);for(let q=-1;q<=1;q++)this.set(a+dirz*q,y,b+dirx*q,Math.random()<.8?6:0);
      if(k%4===0){for(let q of[-1,1])for(let yy=y+1;yy<=y+2;yy++)this.set(a+dirz*q,yy,b+dirx*q,4);for(let q=-1;q<=1;q++)this.set(a+dirz*q,y+3,b+dirx*q,6);if(k%8===0)this.set(a,y+3,b,7)}}};
    dig(x-12,z,1,0,25);dig(x,z-12,0,1,25);dig(x-6,z+6,1,0,12);
    for(let yy=y+1;yy<=h+1;yy++){this.set(x+1,yy,z+1,0);this.set(x+2,yy,z+1,0);this.set(x+1,yy,z+2,0);this.set(x+2,yy,z+2,0);if((yy-y)%2===0)this.set(x+2,yy,z+2,6)}
    used.push({x,z,r:4});(this.mines=this.mines||[]).push({x,y,z});n++}}
  /* deep caverns with stalactites hanging from the roof and stalagmites rising from the floor, and a ravine cut down from the surface */
  for(let n=0;n<2;n++){const cx=randi(10,S-11),cz=randi(10,S-11),cy=randi(7,13),rx=randi(5,8),ry=randi(3,5),rz=randi(5,8);if(H(cx,cz)<cy+ry+4)continue;
   for(let i=-rx;i<=rx;i++)for(let j=-ry;j<=ry;j++)for(let k=-rz;k<=rz;k++){const d=i*i/(rx*rx)+j*j/(ry*ry)+k*k/(rz*rz)+Math.sin(i*.9+cx)*Math.cos(k*.8+cz)*.22;if(d<1&&cy+j>1){const X=cx+i,Y=cy+j,Z=cz+k;if(this.get(X,Y,Z)!==13)this.set(X,Y,Z,cy+j<3?37:0)}}
   for(let q=0;q<rx*rz/2;q++){const X=cx+randi(-rx+1,rx-1),Z=cz+randi(-rz+1,rz-1);let yy=cy+ry+1;while(yy>cy-ry&&this.get(X,yy,Z))yy--;
    if(!this.get(X,yy,Z)&&this.get(X,yy+1,Z)){const L2=randi(1,3);for(let l=0;l<L2;l++)if(!this.get(X,yy-l,Z))this.set(X,yy-l,Z,l===L2-1&&Math.random()<.12?43:Math.random()<.3?152:95)}
    let fy=cy-ry;while(fy>1&&!this.get(X,fy,Z))fy--;while(fy<cy+ry&&this.get(X,fy+1,Z))fy++;if(this.get(X,fy,Z)&&!this.get(X,fy+1,Z)&&Math.random()<.5){const L3=randi(1,2);for(let l=1;l<=L3;l++)this.set(X,fy+l,Z,95)}else if(this.get(X,fy,Z)&&Math.random()<.3)this.set(X,fy,Z,99)}
   if(Math.random()<.5){const X=cx+randi(-2,2),Z=cz+randi(-2,2);this.set(X,cy-ry+1,Z,10)}}
  /* amethyst geodes: a calcite shell around a hollow of glowing amethyst */
  for(let n=0;n<(Math.random()<.45?1:0);n++){const x=randi(8,S-9),z=randi(8,S-9),y=randi(5,12),r=randi(3,4);for(let i=-r-1;i<=r+1;i++)for(let j=-r-1;j<=r+1;j++)for(let k=-r-1;k<=r+1;k++){const d=Math.sqrt(i*i+j*j+k*k);if(d>r+1)continue;this.set(x+i,y+j,z+k,d>r?97:d>r-1?96:(d>r-1.6&&Math.random()<.3?151:0))}}
  if(P(.18)){const x0=randi(10,S-30),z0=randi(10,S-11),len=randi(16,26),a=rand(-.5,.5);for(let k=0;k<len;k++){const x=Math.round(x0+k),z=Math.round(z0+Math.sin(k*.25)*3+k*a);if(x<3||z<3||x>S-4||z>S-4)break;const w=1+Math.round(Math.sin(k/len*Math.PI)*2),h=H(x,z);
    if(used.some(u=>Math.hypot(u.x-x,u.z-z)<u.r))continue;for(let q=-w;q<=w;q++){const deep=Math.max(4,h-randi(14,18));for(let y=h;y>=deep;y--)if(this.get(x,y,z+q)!==13)this.set(x,y,z+q,y<=deep+1&&k%5===0?10:0);hm[x+(z+q)*S]=deep-1}}}
  /* the ways out: a ruined Nether portal still burning, an unlit glowstone shrine that a water bottle opens to the Aether, and a stronghold with the End portal deep below */
  {const R=P(home?.6:.05)?spot(null,4):null;if(R){const x=R.x,z=R.z,y=R.h;lvl(x-3,z-3,x+3,z+3,y,52,3);for(let i=-3;i<=3;i++)for(let j=-3;j<=3;j++)if(Math.random()<.35)this.set(x+i,y,z+j,Math.random()<.5?52:12);
    this.portalAt(x-1,y+1,z,56,2,3,false);if(Math.random()<.8)this.set(x+2,y+5,z,0);this.set(x-2,y+1,z+1,32);this.set(x+3,y+1,z-1,25);this.ruinedPortal={x,z,y}}}
  {const R=P(home?.6:.04)?spot(null,4):null;if(R){const x=R.x,z=R.z,y=R.h;lvl(x-3,z-3,x+3,z+3,y,49,3);for(const[a,b]of[[-3,-3],[3,-3],[-3,3],[3,3]])for(let k=1;k<=3;k++)this.set(x+a,y+k,z+b,49);
    for(let i=0;i<4;i++)for(let j=0;j<5;j++){if((i===0||i===3)&&(j===0||j===4))continue;const edge=i===0||i===3||j===0||j===4;this.set(x-1+i,y+1+j,z,edge?43:0)}this.shrine={x,z,y}}}
  {const R=P(home?.6:.03)?spot(null,5):null;if(R){const x=R.x,z=R.z,h=R.h,y=7;for(let i=-5;i<=5;i++)for(let j=-5;j<=5;j++)for(let k=0;k<=5;k++){const e=Math.abs(i)===5||Math.abs(j)===5||k===0||k===5;this.set(x+i,y+k,z+j,e?(Math.random()<.3?32:36):0)}
    for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++){const ring=Math.abs(i)===2||Math.abs(j)===2,corner=Math.abs(i)===2&&Math.abs(j)===2;if(corner)continue;this.set(x+i,y+1,z+j,ring?58:59)}
    for(const[a,b]of[[-4,-4],[4,4],[-4,4],[4,-4]])this.set(x+a,y+2,z+b,7);
    for(let yy=y+1,k=0;yy<=h+1;yy++,k++){const q=[[3,3],[3,4],[4,4],[4,3]][k%4];for(let a=3;a<=4;a++)for(let b=3;b<=4;b++)this.set(x+a,yy,z+b,0);this.set(x+q[0],yy,z+q[1],36)}
    for(let a=2;a<=5;a++)for(let b=2;b<=5;b++)if(a===2||a===5||b===2||b===5)this.set(x+a,h+1,z+b,36);this.stronghold={x,z,y};this.modStronghold&&this.modStronghold(x,y,z)}}
  /* dungeons: mossy rooms under the ground with torches, gold and a few guards; a sloped tunnel leads up to the surface */
  /* a boss arena: a ring of obsidian and stone-brick pillars round a gold heart; its keeper wakes when someone comes close */
  if(!wild&&P(.1)){const A=spot(null,7);if(A){const x=A.x,z=A.z,y=A.h;lvl(x-7,z-7,x+7,z+7,y,36,3);for(let k=0;k<12;k++){const a=k/12*Math.PI*2,X=Math.round(x+Math.cos(a)*6),Z=Math.round(z+Math.sin(a)*6);for(let yy=1;yy<=(k%3?3:6);yy++)this.set(X,y+yy,Z,k%3?36:25);if(k%3===0)this.set(X,y+7,Z,43)}for(let q=-1;q<=1;q++)for(let w=-1;w<=1;w++)this.set(x+q,y,z+w,q||w?32:34);(this._arena=this._arena||[]).push({x,y:y+1,z})}}
  this.dungeons=[];for(let n=0,t=0;n<(Math.random()<.5?1:0)+(home?1:0)&&t<600;t++){const x=randi(10,S-18),z=randi(10,S-18),h=H(x,z);if(h<=this.SEA+3||this.dungeons.some(d=>Math.hypot(d.x-x,d.z-z)<14))continue;const y0=randi(5,Math.max(5,Math.min(11,h-7)));if(h-y0<7)continue;
   const rw=randi(5,7),rd=randi(5,7);
   for(let i=-1;i<=rw;i++)for(let j=-1;j<=rd;j++)for(let k=-1;k<=4;k++){const wall=i<0||j<0||i>=rw||j>=rd||k<0||k>3;this.set(x+i,y0+k,z+j,wall?(Math.random()<.45?32:12):0)}
   for(const[a,b]of[[0,0],[rw-1,0],[0,rd-1],[rw-1,rd-1]])this.set(x+a,y0,z+b,7);
   this.set(x+(rw>>1),y0,z+(rd>>1),34);if(Math.random()<.5)this.set(x+(rw>>1)+1,y0,z+(rd>>1),23);if(Math.random()<.4)this.set(x+(rw>>1)-1,y0,z+(rd>>1),35);
   for(let i=0;i<24;i++){const tx=x+rw+i,ty=y0+i;if(tx>=S-1)break;for(let k=0;k<3;k++)this.set(tx,ty+k,z+(rd>>1),0);if(ty>=H(tx,z+(rd>>1)))break}
   used.push({x,z,r:8});this.dungeons.push({x:x+rw/2,y:y0+1,z:z+rd/2,spawned:false});n++}
 },
 spawnAt(x,y,z,kind){const g=new THREE.Group(),md=this.mobModel(kind);g.add(md);g.position.set(x+.5,y,z+.5);this.scene.add(g);const D=this.DINO[kind];
  const m=D?{mesh:g,kind,dino:1,hp:D.hp,max:D.hp,h:D.h,r:D.r,spd:D.spd,dmg:D.dmg,reach:D.reach,legs:md.userData.legs,jaw:md.userData.jaw,cd:1,vy:0,hit:0}:{mesh:g,kind,hp:kind==="golem"?24:kind==="crawler"?10:12,h:kind==="golem"?2.6:kind==="crawler"?.8:2.4,r:kind==="golem"?1:.8,spd:kind==="golem"?1.3:kind==="crawler"?3.2:2.2,cd:1,vy:0,hit:0};
  this.mobs.push(m);return m},
 /* Herobrine: rare, silent, a white-eyed Steve who stares from far away and is gone when you come close or look straight at him */
 heroTick(dt){const P=this.pl;this._heroT=this._heroT==null?rand(120,300):this._heroT;
  if(!this.hero){this._heroT-=dt;if(this._heroT>0||this.menu||this.creative&&false)return;
   const a=P.yaw+rand(-.7,.7),r=rand(16,22),x=Math.floor(this.cl(P.x-Math.sin(a)*r)),z=Math.floor(this.cl(P.z-Math.cos(a)*r)),y=this.top(x,z)+1;
   const g=new THREE.Group();g.add(this.mobModel("herobrine"));g.position.set(x+.5,y,z+.5);this.scene.add(g);this.hero={mesh:g,t:0,seen:0};return}
  const H=this.hero,p=H.mesh.position,dx=P.x-p.x,dz=P.z-p.z,d=Math.hypot(dx,dz);H.t+=dt;H.mesh.rotation.y=Math.atan2(dx,dz);
  const fx=-Math.sin(P.yaw),fz=-Math.cos(P.yaw),dot=((p.x-P.x)*fx+(p.z-P.z)*fz)/(d||1);if(dot>.96)H.seen+=dt;
  if(d<8||H.seen>1.4||H.t>25){if(H.seen>1.4||d<8)this.stat("hero");this.scene.remove(H.mesh);this.hero=null;this._heroT=rand(240,600)}},

 spawnMob(){const a=rand(0,6.28),r=rand(14,22);const x=Math.floor(this.cl(this.pl.x+Math.cos(a)*r)),z=Math.floor(this.cl(this.pl.z+Math.sin(a)*r));const y=this.top(x,z);
  const bi=this.dim==='o'&&this.colH&&this.N?this.colH(x+this._ox,z+this._oz)[1]:0,q=Math.random();
  const kind=this.dim!=='o'?(this.dim==='e'&&q<.35?"boxer":this.dim==='n'&&q<.22?"floater":this.dim==='n'&&q<.42?"hogman":q<.5?"golem":q<.7?"crawler":"wraith"):bi===1&&q<.5?"mummy":q<.13?"golem":q<.3?"crawler":q<.44?"spider":q<.53?"skeleton":q<.58?"slime":q<.7?"boomer":q<.78?"bear":"wraith",g=new THREE.Group();
  if(this.dim==='o'&&this.get(x,y+1,z)===10&&Math.random()<.5){const sk="shark",gs=new THREE.Group();gs.add(this.extraMob(sk));let wy=y+1;while(this.get(x,wy+1,z)===10)wy++;gs.position.set(x+.5,Math.max(y+1,wy-1),z+.5);this.scene.add(gs);const S=this.MOBX[sk];this.mobs.push({mesh:gs,kind:sk,hp:S.hp,h:S.h,r:S.r,spd:S.spd,dmg:S.dmg,legs:gs.children[0].userData.legs,cd:1,vy:0,hit:0});return}
  const X=this.MOBX[kind];g.add(X?this.extraMob(kind):this.mobModel(kind));
  g.position.set(x+.5,y+1,z+.5);this.scene.add(g);
  this.mobs.push(X?{mesh:g,kind,hp:X.hp,h:X.h,r:X.r,spd:X.spd,dmg:X.dmg,reach:X.reach,legs:g.children[0].userData.legs,cd:1,vy:0,hit:0}:{mesh:g,kind,hp:kind==="golem"?24:kind==="crawler"?10:12,h:kind==="golem"?2.6:kind==="crawler"?.8:2.4,r:kind==="golem"?1:.8,spd:kind==="golem"?1.3:kind==="crawler"?3.2:2.2,cd:1,vy:0,hit:0})},
 /* more night creatures: a bouncing slime, a long-legged spider that leaps, a mummy of the desert */
 MOBX:{shark:{hp:14,h:.8,r:1,spd:3.4,dmg:4},bear:{hp:22,h:1.4,r:.9,spd:2.8,dmg:6,reach:1.9},boxer:{hp:15,h:1,r:.6,spd:0,dmg:0},hogman:{hp:16,h:1.9,r:.6,spd:2.6,dmg:5},floater:{hp:10,h:1.6,r:1,spd:1.6,dmg:0},boomer:{hp:12,h:1.7,r:.6,spd:2.3,dmg:0},slime:{hp:8,h:.9,r:.7,spd:2.4,dmg:2},spider:{hp:10,h:.8,r:1,spd:3.6,dmg:3},mummy:{hp:14,h:2,r:.8,spd:1.8,dmg:4},skeleton:{hp:12,h:2,r:.7,spd:2.2,dmg:3}},
 extraMob(kind){if(kind==="skeleton")return this.critter("skeleton");const g=new THREE.Group();
  if(kind==="slime"){const o=new THREE.Mesh(new THREE.BoxGeometry(.9,.9,.9),new THREE.MeshLambertMaterial({color:0x6cc349,transparent:true,opacity:.7}));o.position.y=.45;g.add(o);this.pbox(.5,.5,.5,0x4fa233,0,.42,0,g);
   for(const s2 of[-1,1])this.box(.14,.14,.02,0x1f3a14,s2*.2,.6,.46,g);this.box(.1,.06,.02,0x1f3a14,0,.36,.46,g)}
  else if(kind==="shark"){/* a grey shark: long body, fin on the back, pale belly, tail */
   this.pbox(.7,.6,1.8,0x6f7f8c,0,.4,0,g,0x5d6c78,.25);this.pbox(.6,.18,1.6,0xdfe6ea,0,.14,0,g);this.pbox(.1,.5,.4,0x6f7f8c,0,.9,-.1,g);const t=new THREE.Group();t.position.set(0,.4,-.9);g.add(t);this.pbox(.1,.7,.4,0x6f7f8c,0,0,-.2,t);(g.userData.legs=[t]);
   for(const s2 of[-1,1]){this.box(.06,.06,.02,0x101010,s2*.3,.5,.9,g);const f=this.pbox(.5,.06,.3,0x6f7f8c,s2*.5,.2,.2,g);f.rotation.z=s2*-.3}}
  else if(kind==="bear"){/* a brown bear on all fours: big body, round ears, a lighter muzzle */
   this.pbox(.9,.8,1.4,0x6b4423,0,.95,0,g,0x5a381c,.3);this.pbox(.6,.55,.55,0x6b4423,0,1.1,.9,g,0x5a381c,.3);this.pbox(.3,.22,.2,0xb08860,0,1.0,1.2,g);this.box(.12,.08,.02,0x111111,0,1.08,1.305,g);
   for(const s2 of[-1,1]){this.box(.07,.07,.02,0x111111,s2*.15,1.22,1.18,g);this.pbox(.16,.16,.1,0x5a381c,s2*.22,1.42,.85,g)}
   for(const[a,b]of[[-.3,-.5],[.3,-.5],[-.3,.5],[.3,.5]]){const p=new THREE.Group();p.position.set(a,.6,b);g.add(p);this.pbox(.28,.6,.28,0x5a381c,0,-.3,0,p);(g.userData.legs=g.userData.legs||[]).push(p)}}
  else if(kind==="boxer"){/* a violet shell box of the End: it lifts its lid to peek out and fire a slow homing shard */
   this.pbox(1,.5,1,0x8a5aa0,0,.25,0,g,0x6a3e80,.35);const lid=new THREE.Group();lid.position.set(0,.5,-.5);g.add(lid);this.pbox(1,.5,1,0x9a68b2,0,.25,.5,lid,0x6a3e80,.35);
   this.pbox(.5,.5,.5,0xe8e08a,0,.5,0,g,0xd0c060,.2);for(const s2 of[-1,1])this.box(.08,.08,.02,0x203020,s2*.1,.55,.255,g);g.userData.lid=lid}
  else if(kind==="hogman"){/* a tusked hog-faced Nether dweller in gold trim; it leaves the player alone until struck */
   this.leg(g,.22,.75,0x5a3b24,-.12,0,.75);this.leg(g,.22,.75,0x5a3b24,.12,0,.75);this.pbox(.5,.7,.28,0xd98c80,0,1.1,0,g,0xb46a5e,.3);this.box(.52,.12,.3,0xe8b830,0,.8,0,g);
   this.pbox(.5,.46,.46,0xe39a8c,0,1.7,0,g,0xc07a6c,.25);this.pbox(.26,.18,.08,0xd27c6e,0,1.62,.27,g);for(const s2 of[-1,1]){this.box(.06,.06,.02,0x2a1010,s2*.06,1.62,.315,g);this.box(.07,.07,.02,0xf4f4f4,s2*.12,1.85,.235,g);this.box(.05,.12,.05,0xf2ead8,s2*.16,1.52,.26,g);
    const ar=this.pbox(.18,.66,.18,0xd98c80,s2*.34,1.12,0,g,0xb46a5e,.3);if(s2>0)this.box(.08,.5,.08,0xe8b830,.34,.8,.2,g)}}
  else if(kind==="floater"){/* a pale drifting cube of the Nether that spits fireballs from afar */
   this.pbox(1.4,1.4,1.4,0xeeeeee,0,1.4,0,g,0xcfcfcf,.3);for(const s2 of[-1,1])this.box(.24,.1,.02,0x333333,s2*.3,1.55,.71,g);this.box(.3,.18,.02,0x333333,0,1.2,.71,g);
   for(let i=0;i<9;i++){const p=new THREE.Group();p.position.set((i%3-1)*.42,.7,(Math.floor(i/3)-1)*.42);g.add(p);this.pbox(.12,.8+Math.random()*.5,.12,0xe6e6e6,0,-.45,0,p);(g.userData.legs=g.userData.legs||[]).push(p)}}
  else if(kind==="boomer"){/* a mossy green walker with no arms: it creeps up, hisses, swells and bursts */
   const parts=[];for(const[x,z]of[[-.13,-.13],[.13,-.13],[-.13,.13],[.13,.13]]){const p=new THREE.Group();p.position.set(x,.38,z);g.add(p);parts.push(this.pbox(.24,.38,.24,0x4caf3c,0,-.19,0,p,0x2f7a24,.4));(g.userData.legs=g.userData.legs||[]).push(p)}
   parts.push(this.pbox(.48,.82,.3,0x4caf3c,0,.79,0,g,0x2f7a24,.4),this.pbox(.5,.5,.5,0x52b842,0,1.45,0,g,0x2f7a24,.35));
   for(const s2 of[-1,1])this.box(.12,.12,.02,0x0a0a0a,s2*.11,1.52,.255,g);this.box(.1,.16,.02,0x0a0a0a,0,1.36,.255,g);this.box(.22,.06,.02,0x0a0a0a,0,1.3,.255,g);g.userData.flash=parts.map(m=>m.material)}
  else if(kind==="spider"){this.pbox(.7,.5,.8,0x2e2620,0,.5,-.25,g,0x1e1814,.3);this.pbox(.5,.42,.46,0x3a3028,0,.5,.36,g);for(const s2 of[-1,1]){this.box(.08,.08,.02,0xd01010,s2*.12,.58,.595,g);this.box(.06,.06,.02,0xd01010,s2*.2,.46,.595,g)}
   for(let i=0;i<4;i++)for(const s2 of[-1,1]){const p=new THREE.Group();p.position.set(s2*.3,.55,.3-i*.2);g.add(p);const m=this.pbox(.9,.08,.08,0x2e2620,s2*.42,-.12,0,p);m.rotation.z=s2*-.45;(g.userData.legs=g.userData.legs||[]).push(p)}}
  else{this.leg(g,.22,.8,0xd8ccae,-.12,0,.8);this.leg(g,.22,.8,0xd8ccae,.12,0,.8);this.pbox(.5,.7,.28,0xe2d6b8,0,1.15,0,g,0xb8aa88,.35);this.pbox(.46,.46,.46,0xe2d6b8,0,1.74,0,g,0xb8aa88,.35);
   for(const s2 of[-1,1]){this.box(.08,.06,.02,0x30ff60,s2*.1,1.78,.235,g);const a=this.pbox(.18,.66,.18,0xd8ccae,s2*.34,1.36,.24,g);a.rotation.x=-1.45}}
  return g},
 /* combat: hits in quick succession chain into a three-step combo, a slash, a backhand and a thrust; the thrust hits harder and sweeps the creatures beside the target */
 attack(e,list){const now=performance.now();this._cb=now-(this._cbT||0)<900?((this._cb||0)+1)%3:0;this._cbT=now;this._cbPose=this._cb;if(this.swing<.05)this.swing=1;
  const d=this.swordDmg()*(this._cb===2?1.5:1);const p=e.mesh&&e.mesh.position;this.hurtEnt(e,list,d);
  if(this._cb===2&&p){for(const L of[this.mobs,this.animals])for(const o of L.slice())if(o!==e&&!o.villager&&!o.friend&&o.mesh.position.distanceTo(p)<2.4)this.hurtEnt(o,L,d*.5);beep(500,180,.12,"sawtooth",.05)}},
 hurtEnt(e,list,n){if(e.villager){if(e.baby){beep(900,60,.05,"triangle",.04);return}this._trader=e;this.openPanel("trade");beep(660,90,.06,"triangle",.05);return}if(e.kind==="santa"){this.santaGift(e);return}if(list===this.animals&&this.feed(e))return;e.hp-=n;e.hit=.25;if(e.kind==="bear"||e.kind==="spider"||e.kind==="skeleton")e.angry=1;if(e.kind==="hogman"){for(const o of this.mobs)if(o.kind==="hogman"&&o.mesh.position.distanceTo(e.mesh.position)<14)o.angry=1}const p=e.mesh.position,dx=p.x-this.pl.x,dz=p.z-this.pl.z,d=Math.hypot(dx,dz)||1,kb=e.boss?.6:e.kind==="rex"?2:6;e.kx=dx/d*kb;e.kz=dz/d*kb;e.vy=e.boss?0:4;e.flee=4;
  beep(220,120,.08,"square",.05);
  if(e.hp<=0){this.deathFx(e.mesh);const i=list.indexOf(e);if(i>=0)list.splice(i,1);this.stat(list===this.animals?"hunted":"kills");
   if(list===this.animals){if(e.kind==="scarecrow")this.give(45,1);else if(!(this.CRIT[e.kind]&&this.CRIT[e.kind].friend))this.give(105,e.kind==="hen"||e.kind==="rabbit"||e.kind==="bunny"?1:e.kind==="deer"||e.kind==="reindeer"?3:2)}
   else if(e.dino){if(e.kind==="tyrant"){this.give(438,1);this.give(404,3);this.give(403,4);this.give(407,6);this.give(35,1);if(e.arena)e.arena.done=true;this.boss=null;this.bossBar(null);this.stat("boss");toast("👑 "+(typeof tr==="function"?tr("Tyrant defeated","Tiran yenildi"):"Tyrant defeated"));try{rewardCoins(50)}catch(x){}}else{this.give(440,e.kind==="rex"?3:1);if(e.kind==="rex"||Math.random()<.5)this.give(407,e.kind==="rex"?2:1);try{rewardCoins(e.kind==="rex"?8:3)}catch(x){}}}
   else{if(e.kind==="golem"){this.give(102,3);this.golems++}else if(e.kind==="wraith"){this.give(101,2);if(Math.random()<.15)this.give(104,1);if(Math.random()<.2)this.give(125,1)}else if(e.kind==="crawler"){this.give(124,1)}else if(e.kind==="skeleton"){if(Math.random()<.4)this.give(1082,1)}else if(!(this.modDrop&&this.modDrop(e)))this.give(105,1);try{rewardCoins(e.kind==="golem"?10:3)}catch(x){}}
   this.checkGoals()}},
 /* camera: first person, behind or in front of the player (F5 or Settings); the camera stops short of walls; the player's own body shows outside first person */
 /* switching views glides the camera from where it was to the new place over a moment (it jumped, and the isometric view snapped in from below the ground) */
 viewBlend(dt){const b=this._vb;if(!b)return;b.t+=(dt||.016)/.5;if(b.t>=1){this._vb=null;return}const c=this.camera,e=b.t*b.t*(3-2*b.t);c.position.lerpVectors(b.p,c.position.clone(),e);c.quaternion.copy(b.q.clone().slerp(c.quaternion.clone(),e))},
 /* the player's outline shows through walls and roofs in the isometric view whenever something stands between the camera and the player */
 meGhost(me,on){if(!this._ghM)this._ghM=new THREE.MeshBasicMaterial({color:0xcfeaff,transparent:true,opacity:.38,depthTest:false,depthWrite:false});this._ghM.visible=!!on;if(!on)return;me.traverse(o=>{if(o.isMesh&&!o.userData.isGh&&!o.userData.gh){const g=new THREE.Mesh(o.geometry,this._ghM);g.userData.isGh=1;g.renderOrder=999;g.frustumCulled=false;o.userData.gh=g;o.add(g)}})},
 /* worn armour sits on the body as an outer layer (helmet, chest and shoulders, leggings, boots), each set with its own plated look drawn here */
 ARMC:{141:["#e6e6e6","#a9a9a9","#6f6f6f"],145:["#9ff7ee","#3ccdc4","#1d7d78"],450:["#eef7ff","#a9c8db","#5f7f93"],454:["#d7a8ff","#9a4fe0","#4f1f86","#ff7cf5"]},
 armMat(id){const base=id>=454?454:id>=450?450:id>=145?145:141;this._amt=this._amt||{};if(this._amt[base])return this._amt[base];const c=this.ARMC[base],cv=document.createElement("canvas");cv.width=cv.height=16;const x=cv.getContext("2d");
  let sd=base*97;const rnd=()=>(sd=(sd*16807)%2147483647)/2147483647;for(let i=0;i<16;i++)for(let j=0;j<16;j++){const edge=i===0||j===0||i===15||j===15,hi=i===1||j===1,r=rnd();x.fillStyle=edge?c[2]:hi?c[0]:r<.18?c[0]:r>.85?c[2]:c[1];x.fillRect(i,j,1,1)}
  x.fillStyle=c[2];for(const k of[5,10])x.fillRect(2,k,12,1);if(c[3]){x.fillStyle=c[3];for(const[a,b2]of[[4,3],[11,3],[7,7],[4,12],[11,12]])x.fillRect(a,b2,1,1)}
  const t=new THREE.CanvasTexture(cv);t.magFilter=THREE.NearestFilter;t.minFilter=THREE.NearestFilter;t.generateMipmaps=false;const m=new THREE.MeshLambertMaterial({map:t});if(c[3])m.emissive=new THREE.Color(0x2a0a40);return this._amt[base]=m},
 meArmor(me){const a=this.pl&&this.pl.arm||{},key=["h","c","l","b"].map(k=>a[k]||0).join(",");if(me.userData.armKey===key)return;me.userData.armKey=key;for(const o of me.userData.armP||[]){if(o.parent)o.parent.remove(o)}const parts=me.userData.armP=[],U=me.userData;
  const box=(par,w,h,d,x,y,z,id)=>{const m=new THREE.Mesh(new THREE.BoxGeometry(w/16,h/16,d/16),this.armMat(id));m.position.set(x/16,y/16,z/16);m.castShadow=true;par.add(m);parts.push(m);return m};
  if(a.h&&U.head){box(U.head,9.2,9.2,9.2,0,4,0,a.h);box(U.head,9.6,1.4,2,0,8.2,-4.6,a.h)}
  if(a.c){box(me,9.2,12.6,5.2,0,18,0,a.c);if(U.arms)U.arms.forEach(p=>box(p,5.2,6.4,5.2,0,-2.6,0,a.c))}
  if(a.l){box(me,8.8,3.4,4.8,0,13.2,0,a.l);if(U.legs)U.legs.forEach(p=>box(p,4.8,8.6,4.8,0,-4.4,0,a.l))}
  if(a.b&&U.legs)U.legs.forEach(p=>box(p,5.2,4.4,5.4,0,-10,.15,a.b));
  /* the see-through outline is made again for the new pieces */me.traverse(o=>{if(o.userData&&o.userData.isGh&&o.parent&&!o.parent.parent)o.parent.remove(o)})},
 viewMode(){if(this._view==null)this._view=+(localStorage.getItem("vxView")||0)||0;return this._view},
 setView(v){const was=this._view;if(this.camera&&was!==v)this._vb={t:0,p:this.camera.position.clone(),q:this.camera.quaternion.clone()};this._view=v;localStorage.setItem("vxView",String(v));{const b=this.hud&&this.hud.querySelector("#vxIso");if(b)b.classList.toggle("on",v===3);if(this.hud)this.hud.classList.toggle("vxiso",v===3)}
  /* the isometric view is the fighting mode: the best sword on the hotbar goes into the hand (and the old item comes back on leaving) */
  if(v===3&&was!==3&&this.hot){let bi=-1,bs=-1;this.hot.forEach((id,i)=>{const n=id&&this.nameOf(id)||"";if(/sword/i.test(n)){const sc=(this.dmgOf?this.dmgOf(id):0)||id;if(sc>bs){bs=sc;bi=i}}});if(bi>=0&&bi!==this.sel){this._isoPrevSel=this.sel;this.sel=bi;this.refreshHand&&this.refreshHand();this.drawHud&&this.drawHud()}}
  else if(v!==3&&was===3&&this._isoPrevSel!=null){this.sel=this._isoPrevSel;this._isoPrevSel=null;this.refreshHand&&this.refreshHand();this.drawHud&&this.drawHud()}},
 viewCam(P,dt){if(this._carryMob){const m=this._carryMob.mesh,c=this.camera,f=new THREE.Vector3(0,-.55,-1.1).applyQuaternion(c.quaternion).add(c.position);m.position.copy(f);m.rotation.y=P.yaw+Math.PI;m.scale.setScalar((this._carryMob._sc||1)*.7)}if(IN.keys.has("f5")){if(!this._f5){this._f5=1;this.setView((this.viewMode()+1)%4)}}else this._f5=0;
  const v=this.viewMode(),me=this.meModel();if(!v){me.visible=false;this.meGhost(me,false);if(this.hand&&this._hidH){this.hand.visible=true;this._hidH=0}this.isoCut(null);this.viewBlend(dt);{const x=this.hud&&this.hud.querySelector(".x");if(x&&x.style.display)x.style.display=""}return}
  if(this.hand&&this.hand.visible){this.hand.visible=false;this._hidH=1}
  /* the body seen from outside: always in the scene and never culled (coming out of first person it could stay hidden) */if(me.parent!==this.scene)this.scene.add(me);if(!me._nc){me._nc=1;me.traverse(o=>{o.frustumCulled=false})}
  const c=this.camera,h=c.position.clone();if(v===3){/* isometric: a fixed corner view from high above, the player in the middle */const D=Math.max(5,Math.min(24,this._izL??this.optGet().iz??10)),sh=this._isoH=this._isoH&&this._isoH.distanceTo(h)<8?this._isoH.lerp(h,Math.min(1,dt*7)):h.clone();/* the camera glides after the player *//* a narrow lens from far away, so the view is nearly flat like a real isometric game (a wide lens close by bent every wall) */const K=2.4;this._isoDist=D*K*1.92;c.position.set(sh.x+D*K,sh.y+D*1.3*K,sh.z+D*K);c.lookAt(sh.x,sh.y-1,sh.z);this.isoCut(P);this.meGhost(me,this._isoHid)}else{this.meGhost(me,false);this.isoCut(null)}{const x=this.hud&&this.hud.querySelector(".x");if(x)x.style.display=v===3?"none":""}
  const fw=new THREE.Vector3(0,0,-1).applyEuler(c.rotation),dir=v===1?fw.clone().negate():fw.clone();let d=.3;while(v!==3&&d<4){const t=d+.2;if(this.solidAt(h.x+dir.x*t,h.y+dir.y*t,h.z+dir.z*t))break;d=t}
  if(v!==3)c.position.copy(h).addScaledVector(dir,d);if(v===2)c.rotation.set(-P.pitch,P.yaw+Math.PI,0);
  me.visible=true;me.position.set(P.x,P.y-1.62-(this._cr?.28:0),P.z);me.rotation.y=P.yaw+Math.PI;me.rotation.x=this._roll>0?-.85:0;const L=me.userData,mv=Math.hypot(P.x-(L.lx??P.x),P.z-(L.lz??P.z));L.lx=P.x;L.lz=P.z;L.ph=(L.ph||0)+mv*4.2;const sw=Math.min(1,mv/(dt||.016)/4)*.75*Math.sin(L.ph);
  if(L.legs){L.legs[0].rotation.x=sw;L.legs[1].rotation.x=-sw}this.meItem(me);/* a strike: the right arm comes up behind the head, then slashes down and across; the body turns into the blow */if(this._atkT!=null){this._atkT+=dt;if(this._atkT>.42)this._atkT=null}const at=this._atkT==null?-1:this._atkT/.42;if(L.arms){let ax=-sw,az=0,by=0;if(at>=0){if(at<.32){const k=at/.32;ax=-2.7*Math.sin(k*Math.PI/2);az=-.35*k;by=.35*k}else{const k=(at-.32)/.68,e=1-Math.pow(1-k,3);ax=-2.7+2.5*e;az=-.35+.75*e;by=.35-.75*e}}else if(this.swing>0&&v!==3)ax+=-this.swing*1.4;L.arms[0].rotation.x=ax;L.arms[0].rotation.z=az;L.arms[1].rotation.x=at>=0?.25:sw;me.rotation.y+=by;if(this.blocking&&this.blocking()&&at<0)L.arms[0].rotation.x=-1.1}if(L.head)L.head.rotation.x=v===3?0:-P.pitch*.6;this.meArmor(me);this.viewBlend(dt)},/* the item in the hand of the body seen from outside: a block is a small cube, a tool or food its flat picture with depth, held by the grip with the head ahead */meItem(me){const id=this.held()||0;if(this._meIt===id)return;this._meIt=id;const arm=me.userData.arms&&me.userData.arms[0];if(!arm)return;if(this._meItG){arm.remove(this._meItG);this._meItG.traverse(o=>{if(o.geometry)o.geometry.dispose()})}this._meItG=null;if(!id)return;const g=new THREE.Group();g.position.set(0,-11/16,1/16);arm.add(g);this._meItG=g;const B=this.B[id];if(B&&!B.cross&&B.t){const s=.3,geo=new THREE.BoxGeometry(s,s,s),uv=geo.attributes.uv,fT=[B.t[1]??B.t[0],B.t[1]??B.t[0],B.t[0],B.t[2]??B.t[0],B.t[1]??B.t[0],B.t[1]??B.t[0]];for(let f=0;f<6;f++){const t=fT[f],u0=(t%16)/16,v1=1-(t>>4)/48;for(let k=0;k<4;k++){const i=f*4+k;uv.setXY(i,u0+uv.getX(i)/16,v1-1/48+uv.getY(i)/48)}}const m=new THREE.Mesh(geo,new THREE.MeshLambertMaterial({map:this.atlas,alphaTest:.5}));m.position.set(0,-.08,.12);m.rotation.y=.5;g.add(m);return}const img=new Image(),want=id;img.onload=()=>{if(this._meIt!==want||this._meItG!==g)return;const m=this.extrude(img,.62);const t=new THREE.Group();t.rotation.order="YXZ";/* turned about the grip so a sword or tool points straight ahead out of the fist, as in the real game (it stood at a slant across the arm) */t.rotation.set(-.15,-Math.PI/2,-.62);m.position.set(.2,.2,0);t.add(m);g.add(t)};img.src=this.icon(id)},
 /* under a roof or in a cave the isometric view cuts away only what stands between the camera and the player: the blocks above the head on the camera's side. Tall buildings behind or beside the player stay whole (a cut of everything above the head took every tall building away) */
 isoCut(P){const R=this.renderer;if(!R)return;let roof=false;if(P){/* the cut comes only when something really hides the player: a sight line from the camera to the body (head and waist) runs into blocks. A hill or tree merely nearby no longer opens the ground up all at once */let hitN=0;const L=Math.hypot(1,1.3,1);for(const oy of[-.4,-1.3]){for(let t=1.2;t<30;t+=.5){if(this.solidAt(P.x+t/L,P.y+oy+t*1.3/L,P.z+t/L)){hitN++;break}}}this._isoHid=hitN>0;roof=hitN>=2||(hitN>=1&&this.solidAt(P.x,P.y+1.2,P.z))}
  const pl=this._cutPl=this._cutPl||new THREE.Plane(new THREE.Vector3(0,-1,0),1e9),pv=this._cutPv=this._cutPv||new THREE.Plane(new THREE.Vector3(-Math.SQRT1_2,0,-Math.SQRT1_2),0),ps=this._cutPs=this._cutPs||[pl,pv];
  /* the cut lives on the world's own materials (clipIntersection: a block goes only when it is both above the head and on the camera's side); mobs, items and the player are never cut */
  if(R.clippingPlanes.length)R.clippingPlanes=[];R.localClippingEnabled=true;for(const m of[this.matSolid,this.matPlant,this.matWater,this.matLava])if(m&&m.clippingPlanes!==ps){m.clippingPlanes=ps;m.clipIntersection=true;m.needsUpdate=true}
  if(!P){pl.constant=1e9;this._roofT=0;return}
  /* the side cut runs through the player, a step and a half behind them, so the column they stand in and the walls right next to them go too */
  pv.constant=(P.x+P.z-1.5)*Math.SQRT1_2;
  /* no popping: the cut slides down from above over a moment and goes back up slowly, and a roof has to be gone for a little while before the cut leaves (walking under a tree edge flickered) */
  const dt=Math.min(.05,(performance.now()-(this._cutT||performance.now()))/1000);this._cutT=performance.now();
  this._roofT=roof?.7:Math.max(0,(this._roofT||0)-dt);const want=this._roofT>0?Math.floor(P.y)+1.05:null;
  if(want==null){if(pl.constant>1e8)return;const top=P.y+26;pl.constant+=Math.min(top-pl.constant,dt*22);if(pl.constant>=top-.1)pl.constant=1e9;return}
  if(pl.constant>1e8)pl.constant=want+22;
  pl.constant+=(want-pl.constant)*Math.min(1,dt*5)},
 meModel(){if(this._me)return this._me;const g=new THREE.Group(),T="steve",P=(...a)=>this.mpart(g,T,64,64,...a);
  const hd=new THREE.Group();hd.position.set(0,24/16,0);g.add(hd);this.mpart(hd,T,64,64,8,8,8,0,0,0,4,0);g.userData.head=hd;P(8,12,4,16,16,0,18,0);
  g.userData.arms=[[-6,40,16],[6,32,48]].map(([x,u,v])=>{const p=new THREE.Group();p.position.set(x/16,24/16,0);g.add(p);this.mpart(p,T,64,64,4,12,4,u,v,0,-6,0);return p});
  this.mleg(g,T,64,64,4,12,4,0,16,-2,12,0);this.mleg(g,T,64,64,4,12,4,16,48,2,12,0);g.scale.setScalar(.9);g.visible=false;this.scene.add(g);return this._me=g},
 /* a slow shard that turns after the player; a hit hurts a little and lifts the player into the air for a few seconds */
 shard(x,y,z){const b=new THREE.Mesh(this._shG||(this._shG=new THREE.BoxGeometry(.25,.25,.25)),this._shM||(this._shM=new THREE.MeshBasicMaterial({color:0xf2f0d0})));b.position.set(x,y,z);this.scene.add(b);(this._shs=this._shs||[]).push({b,t:0,v:new THREE.Vector3()});beep(900,500,.2,"triangle",.05)},
 shardTick(dt){const P=this.pl;if(this._lev>0){this._lev-=dt;P.vy=Math.max(P.vy,2.4);P.fallY=P.y}const a=this._shs;if(!a||!a.length)return;for(let i=a.length-1;i>=0;i--){const f=a[i],p=f.b.position;f.t+=dt;
  const want=new THREE.Vector3(P.x-p.x,P.y-.7-p.y,P.z-p.z).normalize().multiplyScalar(4.5);f.v.lerp(want,Math.min(1,dt*2.2));p.addScaledVector(f.v,dt);f.b.rotation.x+=dt*5;f.b.rotation.z+=dt*3;
  const hitP=Math.hypot(p.x-P.x,p.y-(P.y-.8),p.z-P.z)<.8;if(hitP||this.solidAt(p.x,p.y,p.z)||f.t>9){this.scene.remove(f.b);a.splice(i,1);if(hitP){this.damage(2);this._lev=3;beep(500,1200,.4,"sine",.06)}}}},
 /* a fireball flies at where the player stands; it bursts on the player or the first solid block */
 fireball(x,y,z){const P=this.pl,v=new THREE.Vector3(P.x-x,P.y-.6-y,P.z-z).normalize().multiplyScalar(9),b=new THREE.Mesh(this._fbG||(this._fbG=new THREE.BoxGeometry(.4,.4,.4)),this._fbM||(this._fbM=new THREE.MeshBasicMaterial({color:0xff7a1a})));
  b.position.set(x,y,z);this.scene.add(b);(this._fbs=this._fbs||[]).push({b,v,t:0});beep(300,90,.3,"sawtooth",.06)},
 fireTick(dt){const a=this._fbs;if(!a||!a.length)return;const P=this.pl;for(let i=a.length-1;i>=0;i--){const f=a[i],p=f.b.position;f.t+=dt;p.addScaledVector(f.v,dt);f.b.rotation.x+=dt*6;f.b.rotation.y+=dt*4;
  const hitP=Math.hypot(p.x-P.x,p.y-(P.y-.8),p.z-P.z)<.9,hitB=this.solidAt(p.x,p.y,p.z);if(hitP||hitB||f.t>6){this.scene.remove(f.b);a.splice(i,1);if(hitP){this.damage(4);P.vy=4}if(hitP||hitB){this._shake=Math.max(this._shake||0,.4);beep(90,40,.3,"sawtooth",.1);if(hitB&&Math.random()<.5){const bx=Math.floor(p.x),by=Math.floor(p.y),bz=Math.floor(p.z),t=this.get(bx,by,bz);if(t&&t!==13&&t!==25)this.set(bx,by,bz,0)}}}}},
 /* seasons: five days each, spring, summer, autumn, winter; leaves and grass turn with them (a tint in the shaders, no re-meshing) */
 season(){return Math.floor(((this.st&&this.st.days)||0)/5)%4},
 seasonTick(dt){if(!this._uSe)return;const sn=this.dim==='o'?this.season():1,tg=[[0,0,1],[0,0,0],[1,0,0],[.25,1,0]][sn],v=this._uSe.value,k=Math.min(1,dt*.5);v.x+=(tg[0]-v.x)*k;v.y+=(tg[1]-v.y)*k;v.z+=(tg[2]-v.z)*k;
  if(this._sn!==sn){if(this._sn!=null&&this.dim==='o'){const T=(e,t)=>typeof tr==="function"?tr(e,t):e;toast(["🌸 "+T("Spring","İlkbahar"),"☀️ "+T("Summer","Yaz"),"🍂 "+T("Autumn","Sonbahar"),"❄️ "+T("Winter","Kış")][sn])}else v.set(tg[0],tg[1],tg[2]);this._sn=sn}},
 /* eating scatters a few crumbs from just below the view */
 crumbs(){const c=this.camera,f=new THREE.Vector3(0,-.18,-.45).applyQuaternion(c.quaternion).add(c.position),C=[0xc8843c,0xe0b070,0x8a4a20,0xd9a05b];
  for(let k=0;k<8;k++){const b=new THREE.Mesh(this._crG||(this._crG=new THREE.BoxGeometry(.035,.035,.035)),new THREE.MeshBasicMaterial({color:C[k%4]}));b.position.copy(f);b.userData={vx:(Math.random()-.5)*1.4,vy:Math.random()*1.2,vz:(Math.random()-.5)*1.4,t:0};this.scene.add(b);(this._crumbs=this._crumbs||[]).push(b)}},
 crumbTick(dt){const a=this._crumbs;if(!a||!a.length)return;for(let i=a.length-1;i>=0;i--){const b=a[i],u=b.userData;u.t+=dt;if(u.t>.7){this.scene.remove(b);b.material.dispose();a.splice(i,1);continue}u.vy-=9*dt;b.position.x+=u.vx*dt;b.position.y+=u.vy*dt;b.position.z+=u.vz*dt}},
 /* a beaten creature tips over sideways, then turns into a puff of smoke */
 deathFx(m){(this._dying=this._dying||[]).push({m,t:0,ry:m.rotation.y,sm:null})},
 dyingTick(dt){const a=this._dying;if(!a||!a.length)return;for(let i=a.length-1;i>=0;i--){const q=a[i];q.t+=dt;
  /* a ragdoll: the body is thrown away from the player, tumbles and its limbs flop, then it settles and puffs away */
  if(!q.v){const P=this.pl,p=q.m.position,dx=p.x-(P?P.x:p.x),dz=p.z-(P?P.z:p.z),d=Math.hypot(dx,dz)||1;q.v={x:dx/d*4.5,y:4.2,z:dz/d*4.5};q.sp=(Math.random()<.5?-1:1)*(5+Math.random()*4);q.lb=[];q.m.traverse(o=>{if(o!==q.m&&o.isGroup)q.lb.push([o,(Math.random()-.5)*2.4,(Math.random()-.5)*2.4])})}
  if(q.t<1.05){const p=q.m.position,g=Math.floor(p.y),gy=this.solidAt(Math.floor(p.x),g-1,Math.floor(p.z))?g:-1e9;q.v.y-=20*dt;p.x+=q.v.x*dt;p.z+=q.v.z*dt;p.y+=q.v.y*dt;if(this.solidAt(Math.floor(p.x),Math.floor(p.y-.05),Math.floor(p.z))){p.y=Math.floor(p.y)+1;q.v.y=Math.abs(q.v.y)>3?-q.v.y*.3:0;q.v.x*=.6;q.v.z*=.6;q.sp*=.6}
   q.m.rotation.z=Math.min(Math.PI/2,Math.abs(q.m.rotation.z)+Math.abs(q.sp)*dt*.6)*Math.sign(q.sp);q.m.rotation.y+=q.sp*dt*.4;const k=Math.min(1,q.t*3);for(const[o,ax,az]of q.lb){o.rotation.x=ax*k;o.rotation.z=az*k}continue}
  if(!q.sm){this.scene.remove(q.m);const g=new THREE.Group(),mt=this._smM||(this._smM=new THREE.MeshBasicMaterial({color:0xdddddd,transparent:true,opacity:.85,depthWrite:false})),geo=this._smG||(this._smG=new THREE.BoxGeometry(.22,.22,.22)),p=q.m.position;
   for(let k=0;k<9;k++){const b=new THREE.Mesh(geo,mt.clone());b.position.set(p.x+(Math.random()-.5)*.8,p.y+.3+Math.random()*.6,p.z+(Math.random()-.5)*.8);b.userData.v=.4+Math.random()*.6;g.add(b)}this.scene.add(g);q.sm=g}
  const k=(q.t-.45)/.7;if(k>=1){for(const b of q.sm.children)b.material.dispose();this.scene.remove(q.sm);a.splice(i,1);continue}
  for(const b of q.sm.children){b.position.y+=b.userData.v*dt;b.scale.setScalar(1+k*1.6);b.material.opacity=.85*(1-k)}}},
 /* ---------- player ---------- */
 collide(x,y,z){const r=.3,FI=this._fi;for(let bx=Math.floor(x-r);bx<=Math.floor(x+r);bx++)for(let bz=Math.floor(z-r);bz<=Math.floor(z+r);bz++)for(let by=Math.floor(y-1.62);by<=Math.floor(y+.15);by++){if(this.solidAt(bx,by,bz))return true;if(FI&&FI.size){const fh=FI.get(bx+","+by+","+bz);if(fh&&y-1.62<by+fh-.001)return true}}return false},
 /* armor: slot and points per piece; worn pieces take part of every hit */
 ARM:{450:["h",3],451:["c",8],452:["l",7],453:["b",3],454:["h",4],455:["c",9],456:["l",7],457:["b",4],141:["h",2],142:["c",6],143:["l",5],144:["b",2],145:["h",3],146:["c",8],147:["l",6],148:["b",3]},
 armorPts(){const a=this.pl&&this.pl.arm;if(!a)return 0;let s=0;for(const k in a)if(a[k])s+=this.ARM[a[k]][1];return s},
 equip(h){const A=this.ARM[h];if(!A)return false;const P=this.pl;P.arm=P.arm||{};const old=P.arm[A[0]];P.arm[A[0]]=h;this.take(h,1);if(old)this.give(old,1);
  beep(520,340,.12,"triangle",.05);toast("🛡️ "+this.nameOf(h));this.drawHud();return true},
 damage(n){if(this.creative||this.pl.hurt>0||this._inTitle||this._roll>0)return;if(this.blocking()){n*=.35;beep(900,600,.08,"square",.05)}n=n*[.5,.5,1,1.5][this.diff??2]*(1-Math.min(20,this.armorPts())*.04);this.pl.hp-=n;this.pl.hurt=.6;beep(180,60,.18,'sawtooth',.08);try{cv3d.style.boxShadow='inset 0 0 140px rgba(255,0,0,.55)';clearTimeout(this._ft);this._ft=setTimeout(()=>{cv3d.style.boxShadow=''},220)}catch(e){}if(this.pl.hp<=0)this.respawn();this.drawHud()},
 respawn(){this.stat("deaths");if(this.hardcore&&!this.creative){this.creative=true;this.flying=true;Object.assign(this.pl,{hp:20,hurt:2});toast("☠ "+(typeof tr==="function"?tr("Game over! Spectating","Oyun bitti! İzleyici"):"Game over"));this.drawHud();return}const p=this.spawnPt||this.findSpawn();this.eff={};this.pl.sit=null;Object.assign(this.pl,{x:p.x,y:p.y,z:p.z,vy:0,hp:20,water:20,food:Math.max(this.pl.food,12),hurt:2,fallY:p.y,air:10});toast(typeof tr==="function"?tr("You died","Öldün"):"You died");this.drawHud()},
 touchDown(e){this._td={t:performance.now(),moved:0,x:e&&e.clientX,y:e&&e.clientY}},
 touchUp(ok){const d=this._td;this._td=null;this._hold=false;if(ok&&d&&!d.held&&d.moved<14&&performance.now()-d.t<320&&!this.menu){if(this.viewMode()===3&&d.x!=null)this._isoTap=[d.x,d.y];else this._tap=true}},
 /* the isometric view is played like a dungeon crawler: a tap on the ground walks there, a tap on a creature walks up to it and strikes */
 isoPick(cx,cy){const r=this.renderer.domElement.getBoundingClientRect(),v=new THREE.Vector2((cx-r.left)/r.width*2-1,-(cy-r.top)/r.height*2+1),rc=new THREE.Raycaster();rc.setFromCamera(v,this.camera);
  const o=rc.ray.origin,dir=rc.ray.direction;let best=null,bd=80;
  for(const list of[this.mobs,this.animals])for(const m of list){const p=m.mesh.position,c=new THREE.Vector3(p.x,p.y+m.h*.5,p.z),t=c.clone().sub(o).dot(dir);if(t<0||t>bd)continue;if(o.clone().addScaledVector(dir,t).distanceTo(c)<Math.max(m.r,.7)){bd=t;best={ent:m,list}}}
  if(best)return best;for(let t=0;t<80;t+=.2){const q=o.clone().addScaledVector(dir,t),b=this.get(Math.floor(q.x),Math.floor(q.y),Math.floor(q.z));if(b&&!this.B[b]?.cross&&!this.B[b]?.liquid)return{x:Math.floor(q.x)+.5,z:Math.floor(q.z)+.5}}return null},
 isoMv(P,dt){if(this._isoTap){const g=this.isoPick(...this._isoTap);this._isoTap=null;if(g){this._isoGo=g;this._isoT=0}}
  if(this.viewMode()!==3){this._isoGo=null;return null}
  if(this._roll>0){/* a dodge roll: a quick dash the way the body faces, foes cannot hurt it meanwhile */this._roll-=dt;const fx=-Math.sin(P.yaw),fz=-Math.cos(P.yaw),k=10*dt,nx=P.x+fx*k,nz=P.z+fz*k,fy=P.y-1.2;if(!this.solidAt(nx,fy,P.z)&&!this.solidAt(nx,fy+.9,P.z))P.x=nx;if(!this.solidAt(P.x,fy,nz)&&!this.solidAt(P.x,fy+.9,nz))P.z=nz;return{x:0,y:0}}
  /* the stick moves on the screen, as in a top-down dungeon game: up goes up the screen whichever way the player faces */
  {const ax=AX(),ay=AY(),m=Math.hypot(ax,ay);if(m>.15){this._isoGo=null;const u=-ay,dx=(ax-u)*.7071,dz=(-u-ax)*.7071;this.isoTurn(P,Math.atan2(-dx,-dz),dt);this.isoStep(P);return{x:0,y:-Math.min(1,m)*Math.max(.25,1-Math.abs(this._isoDA||0))}}}
  const g=this._isoGo;if(!g)return null;
  this._isoT+=dt;if(this._isoT>8){this._isoGo=null;return null}
  if(g.ent&&(g.list.indexOf(g.ent)<0||g.ent.hp<=0)){this._isoGo=null;return null}
  const tx=g.ent?g.ent.mesh.position.x:g.x,tz=g.ent?g.ent.mesh.position.z:g.z,dx=tx-P.x,dz=tz-P.z,d=Math.hypot(dx,dz);this.isoTurn(P,Math.atan2(-dx,-dz),dt);
  if(g.ent&&d<2.3){this._isoCd=(this._isoCd||0)-dt;if(this._isoCd<=0){this._isoCd=.45;this.attack(g.ent,g.list);this.swing=1}return{x:0,y:0}}
  if(!g.ent&&d<.45){this._isoGo=null;return{x:0,y:0}}
  this.isoStep(P);return{x:0,y:-Math.min(1,d/1.2+.35)}},
 /* the strike button: the nearest foe within reach is faced and hit (a swing at the air if none) */
 /* the reach of a blow in the isometric view: a thin, half see-through white arc on the ground (a thick red one hid the fight) in front of the player, sweeping round and fading (as the dungeon games show it) */
 isoArc(P){const g=this._arcG||(this._arcG=new THREE.RingGeometry(3.3,3.75,36,1,-Math.PI*.42,Math.PI*.84));const m=new THREE.Mesh(g,new THREE.MeshBasicMaterial({color:0xffffff,transparent:true,opacity:.35,depthWrite:false,side:THREE.DoubleSide,fog:false}));
  m.rotation.x=-Math.PI/2;const o=new THREE.Group();o.add(m);o.position.set(P.x,P.y-1.55,P.z);o.rotation.y=P.yaw+Math.PI/2;m.renderOrder=5;this.scene.add(o);const t0=performance.now();
  const step=()=>{const k=(performance.now()-t0)/260;if(k>=1){this.scene.remove(o);m.material.dispose();return}m.material.opacity=.35*(1-k);o.scale.setScalar(.75+.3*k);o.rotation.y=P.yaw+Math.PI/2+(.5-k)*.6;requestAnimationFrame(step)};requestAnimationFrame(step)},
 /* the bow of the isometric view: it aims itself at the nearest foe in sight, the arrow flies there and hurts it (the player had no bow at all) */
 isoShoot(){const P=this.pl;if(!P||this.menu)return;const now=performance.now();if((this._isoBw||0)>now)return;this._isoBw=now+700;let best=null,bd=16;for(const m of this.mobs){if(!m||!m.mesh||m.villager||m.dead||m.friend)continue;const q=m.mesh.position,d=Math.hypot(q.x-P.x,q.z-P.z);if(d<bd&&Math.abs(q.y-(P.y-1.6))<5){bd=d;best=m}}
  const yaw=best?Math.atan2(-(best.mesh.position.x-P.x),-(best.mesh.position.z-P.z)):P.yaw;P.yaw=yaw;this._atkT=0;const a=new THREE.Mesh(this._arG||(this._arG=new THREE.BoxGeometry(.05,.05,.6)),this._arM||(this._arM=new THREE.MeshLambertMaterial({color:0xe6d8b8})));a.position.set(P.x,P.y-.4,P.z);a.rotation.y=yaw;this.scene.add(a);beep(520,900,.06,"triangle",.04);
  const dir=new THREE.Vector3(-Math.sin(yaw),0,-Math.cos(yaw));let t=0;const step=()=>{const dt=.016;t+=dt;if(best&&best.mesh&&!best.dead){const to=best.mesh.position.clone().add(new THREE.Vector3(0,.8,0)).sub(a.position);if(to.length()<.6){this.hurtEnt(best,this.mobs,5);this.scene.remove(a);return}dir.copy(to.normalize());a.lookAt(best.mesh.position.x,a.position.y,best.mesh.position.z)}
   a.position.addScaledVector(dir,dt*22);if(t>1.2||this.solidAt(a.position.x,a.position.y,a.position.z)){this.scene.remove(a);return}requestAnimationFrame(step)};requestAnimationFrame(step)},
 isoStrike(){const P=this.pl;if(!P||this.menu)return;if((this._isoSc||0)>performance.now())return;this._isoSc=performance.now()+330;this._atkT=0;this.isoArc(P);let best=null,bd=4.2;for(const list of[this.mobs,this.animals||[]])for(const m of list){if(!m||!m.mesh||m.villager||m.dead||m.friend)continue;const d=Math.hypot(m.mesh.position.x-P.x,m.mesh.position.z-P.z);if(d<bd&&Math.abs(m.mesh.position.y-(P.y-1.6))<2.5){bd=d;best=[m,list]}}
  this.swing=1;if(best){P.yaw=Math.atan2(-(best[0].mesh.position.x-P.x),-(best[0].mesh.position.z-P.z));/* the blow lands as the blade comes down */const tg=best;setTimeout(()=>{if(tg[1].indexOf(tg[0])>=0&&tg[0].hp>0)this.attack(tg[0],tg[1])},110)}else{/* nothing in reach: the strike aims itself at the nearest foe in sight and runs to it, hitting on arrival */let far=null,fd=12;for(const list of[this.mobs])for(const m of list){if(!m||!m.mesh||m.villager||m.dead||m.friend)continue;const d=Math.hypot(m.mesh.position.x-P.x,m.mesh.position.z-P.z);if(d<fd&&Math.abs(m.mesh.position.y-(P.y-1.6))<4){fd=d;far=[m,list]}}
   if(far){P.yaw=Math.atan2(-(far[0].mesh.position.x-P.x),-(far[0].mesh.position.z-P.z));this._isoGo={ent:far[0],list:far[1]};this._isoT=0;return}beep(260,180,.05,"sine",.03)}this._isoGo=null},
 /* the roll button: a short dodge with a moment of safety, then a short wait before the next */
 isoRoll(){if(!this.pl||this.menu||this._roll>0)return;if((this._rollCd||0)>performance.now())return;this._rollCd=performance.now()+900;this._roll=.38;this._isoGo=null;beep(180,90,.08,"triangle",.04)},
 /* the body turns smoothly toward where it goes (no snapping round), walking slower while it turns hard */
 isoTurn(P,to,dt){let d=to-P.yaw;d=Math.atan2(Math.sin(d),Math.cos(d));this._isoDA=Math.min(1,Math.abs(d)/2.2);P.yaw+=d*Math.min(1,dt*12)},
 /* walking into a block one high hops onto it, so the tapped or steered walk does not stall at every step */
 isoStep(P){if(!P.onGround)return;const fx=-Math.sin(P.yaw),fz=-Math.cos(P.yaw),x=P.x+fx*.7,z=P.z+fz*.7,fy=P.y-1.62;if(this.solidAt(x,fy+.5,z)&&!this.solidAt(x,fy+1.5,z)&&!this.solidAt(x,fy+2.5,z)){P.vy=7.8;P.onGround=false}},
 dragLook(dx,dy){if(this._td)this._td.moved+=Math.abs(dx)+Math.abs(dy);if(!this.pl||this.menu)return;if(this.viewMode()===3){/* in the isometric view an up or down drag brings the camera nearer or further */const o=this.optGet();o.iz=Math.max(5,Math.min(24,(o.iz||10)+dy*.04));clearTimeout(this._izS);this._izS=setTimeout(()=>this.optSave(),400);return}const k=.0055*this.optGet().sens;this.pl.yaw-=dx*k;this.pl.pitch=clamp(this.pl.pitch-dy*k,-1.5,1.5)},
 /* a mined block falls out as a small item that spins and bobs on the ground (as in the real game); walking near picks it up, it flies to the player first */
 /* the realistic car of CyberDrift, borrowed for the village cars (Voxel had none of its own, and a village with a car stopped the world from starting) */
 rcar(color){try{return typeof Drift3D!=="undefined"&&Drift3D.rcar?Drift3D.rcar.call(this,color):null}catch(e){return null}},
 dropAt(id,n,x,y,z){if(!this.scene||!window.THREE){this.give(id,n);return}
  this._dtex=this._dtex||{};let tex=this._dtex[id];
  if(!tex){const im=new Image();tex=new THREE.Texture(im);im.onload=()=>{tex.needsUpdate=true};im.src=this.icon(id);tex.magFilter=THREE.NearestFilter;tex.minFilter=THREE.NearestFilter;tex.generateMipmaps=false;this._dtex[id]=tex}
  const sp=new THREE.Sprite(new THREE.SpriteMaterial({map:tex,transparent:true,alphaTest:.15,depthWrite:false}));sp.scale.set(.36,.36,.36);sp.position.set(x+.5,y+.45,z+.5);this.scene.add(sp);
  const L=this.itemEnts=this.itemEnts||[];
  // the same item lying close joins the stack already there
  for(const e of L)if(e.id===id&&!e.fly&&Math.abs(e.s.position.x-x-.5)<1&&Math.abs(e.s.position.z-z-.5)<1&&Math.abs(e.s.position.y-y)<1.5){e.n+=n;this.scene.remove(sp);sp.material.dispose();return}
  L.push({id,n,s:sp,vx:(Math.random()-.5)*1.6,vy:3,vz:(Math.random()-.5)*1.6,t:0,ph:Math.random()*6})},
 dropsTick(dt){const L=this.itemEnts;if(!L||!L.length)return;const P=this.pl;if(!P)return;
  for(let i=L.length-1;i>=0;i--){const e=L[i],p=e.s.position;e.t+=dt;
   const dx=P.x-p.x,dz=P.z-p.z,dy=(P.y-1.1)-p.y,d2=dx*dx+dz*dz;
   if(e.fly||(e.t>.45&&(d2<2.4&&Math.abs(dy)<2.2||this.inv[1214]>0&&d2<64&&Math.abs(dy)<5))){/* the magnet backpack pulls drops in from eight blocks away */e.fly=true;p.x+=dx*Math.min(1,dt*12);p.y+=dy*Math.min(1,dt*12);p.z+=dz*Math.min(1,dt*12);
    if(d2<.12||e.t>60){this.give(e.id,e.n);this.sfx?this.sfx("pop",1.6,.08):beep(900,40,.05,"sine",.04);this.scene.remove(e.s);e.s.material.dispose();L.splice(i,1);this.drawHud()}continue}
   if(!e.rest){e.vy-=16*dt;const nx=p.x+e.vx*dt,nz=p.z+e.vz*dt,ny=p.y+e.vy*dt;
    if(!this.solidAt(Math.floor(nx),Math.floor(p.y),Math.floor(nz))){p.x=nx;p.z=nz}else{e.vx=0;e.vz=0}
    if(e.vy<0&&this.solidAt(Math.floor(p.x),Math.floor(ny-.2),Math.floor(p.z))){p.y=Math.floor(ny-.2)+1.2;e.vy=0;e.vx*=.3;e.vz*=.3;e.rest=true;e.base=p.y}else p.y=ny;
    if(p.y<-20){this.scene.remove(e.s);L.splice(i,1);continue}}
   else{p.y=e.base+Math.sin(e.t*2.6+e.ph)*.07;if(!this.solidAt(Math.floor(p.x),Math.floor(e.base-.3),Math.floor(p.z))){e.rest=false;e.vy=0}}
   e.s.material.rotation=Math.sin(e.t*1.7+e.ph)*.25;
   // items left lying for five minutes are gone, as in the real game
   if(e.t>300){this.scene.remove(e.s);e.s.material.dispose();L.splice(i,1)}}},
 /* Jade-style look box at the top middle: the block looked at (its name, how far the digging is, the tool it needs) or the animal / mob (its name and a health bar) */
 lookInfo(hit,dt){if(!this.hud)return;this._lkT=(this._lkT||0)-dt;if(this._lkT>0)return;this._lkT=.12;
  let el=this.hud.querySelector("#vxLook");if(!el){el=document.createElement("div");el.id="vxLook";el.style.cssText="position:absolute;left:50%;top:calc(10px + var(--safe-top,0px));transform:translateX(-50%);display:none;align-items:center;gap:8px;background:rgba(16,0,16,.82);border:2px solid #2a0f5a;outline:1px solid #000;padding:5px 10px 5px 6px;color:#fff;font-size:12px;text-shadow:1px 1px 0 #3f3f3f;pointer-events:none;min-width:120px";this.hud.appendChild(el)}
  if(!hit||this.menu||this._inTitle||!this.optGet().lk||this.viewMode()===3){el.style.display="none";return}
  let h="";
  if(hit.ent){const e=hit.ent;e._hp0=Math.max(e._hp0||0,e.hp);const f=Math.max(0,Math.min(1,e.hp/(e._hp0||1)));const nm=(e.villager&&e.job!=null&&this.JOBS[e.job]?(typeof tr==="function"?tr(this.JOBS[e.job].en,this.JOBS[e.job].tr):this.JOBS[e.job].en):e.baby&&e.villager?"Child":e.name||e.kind||"").toString();
   h='<div><div style="font-size:13px">'+(nm?nm[0].toUpperCase()+nm.slice(1):"?")+'</div><div style="margin-top:3px;width:110px;height:5px;background:#3a0a0a;border:1px solid #000"><div style="width:'+(f*100).toFixed(0)+'%;height:100%;background:'+(f>.5?'#4ad04a':f>.25?'#e0c040':'#e04040')+'"></div></div></div>'}
  else if(hit.furn){h='<div style="font-size:13px">'+hit.furn.type[0].toUpperCase()+hit.furn.type.slice(1)+'</div>'}
  else if(hit.t!=null){const B=this.B[hit.t]||{},key=hit.x+","+hit.y+","+hit.z,need=B.tier||0,ok=!need||this.pickTier()>=need;
   const pr=this.mineAt===key&&this._mf>0?Math.min(100,Math.round(this._mf*100)):0;
   h='<img src="'+this.icon3(hit.t)+'" style="width:28px;height:28px;image-rendering:pixelated"><div><div style="font-size:13px">'+this.nameOf(hit.t)+'</div>'+
    '<div style="color:'+(ok?'#9f9':'#f88')+';font-size:11px">'+(B.h<0?'∞':need?((ok?'✔ ':'✘ ')+(this.I&&this.I[109+need]?this.I[109+need]:'Pickaxe '+need)):'✔')+(pr?'  '+pr+'%':'')+'</div></div>'}
  if(!h){el.style.display="none";return}
  if(el._h!==h){el.innerHTML=h;el._h=h}el.style.display="flex"},
 dropsClear(){const L=this.itemEnts;if(L&&this.scene)for(const e of L){this.scene.remove(e.s);e.s.material.dispose()}this.itemEnts=[]},
 explode(x,y,z){beep(80,30,.5,"sawtooth",.15);{const P=this.pl,dd=Math.hypot(P.x-x,P.y-y,P.z-z);if(dd<24)this._shake=Math.max(this._shake||0,1-dd/24)}for(let i=-3;i<=3;i++)for(let j=-3;j<=3;j++)for(let k=-3;k<=3;k++){if(i*i+j*j+k*k>10)continue;const t=this.get(x+i,y+j,z+k);if(!t||t===13||t===25)continue;if(t===24){this.tnts.push({x:x+i,y:y+j,z:z+k,t:.4+Math.random()*.4})}this.set(x+i,y+j,z+k,0);if(Math.random()<.25&&this.B[t]&&!this.B[t].liquid)this.give(this.B[t].drop!=null?this.B[t].drop||t:t,1)}
  const d=Math.hypot(this.pl.x-x-.5,this.pl.y-1-y,this.pl.z-z-.5);if(d<6){this.pl.hurt=0;this.damage(Math.round((6-d)*3));this.pl.vy=7}
  for(const list of[this.mobs,this.animals])for(const m of list.slice()){const dd=m.mesh.position.distanceTo(new THREE.Vector3(x,y,z));if(dd<6)this.hurtEnt(m,list,Math.round((6-dd)*4))}},
 update(dt){if(!this.ready||this._dg)return;const P=this.pl;this.popTick(dt);this.dyingTick(dt);this.crumbTick(dt);this.fireTick(dt);this.tossTick(dt);this.shardTick(dt);this.quarryTick(dt);if(this._uT)this._uT.value+=dt;if(this._inTitle&&this.menu){P.yaw+=dt*.045;this.time=this.DAYLEN*.27;if(!this._tp){let b=null;for(let a=0;a<64;a++){const r=6+a%4*9,an=a*.7,x=Math.floor(P.x+Math.cos(an)*r),z=Math.floor(P.z+Math.sin(an)*r),y=this.top(x,z);if(y>0&&(!b||y>b.y))b={x,y,z}}this._tp=b||{x:P.x,y:P.y,z:P.z}}}else this._tp=null
  if(this._w!==innerWidth||this._h!==innerHeight){this._w=innerWidth;this._h=innerHeight;this.renderer.setSize(innerWidth,innerHeight);this.camera.aspect=innerWidth/innerHeight;this.camera.updateProjectionMatrix()}
  const inWater=this.B[this.get(P.x,P.y-1.2,P.z)]?.liquid,headWater=this.get(P.x,P.y,P.z)===10,inLava=this.get(P.x,P.y-1.2,P.z)===37;
  // move
  // an open inventory, chest or crafting panel holds the stick: the player stays put while the panel is used (the stick under it kept walking)
  if(this.menu&&!this._inTitle){IN.joyX=0;IN.joyY=0;if(typeof joyEnd==="function")joyEnd()}
  this.dropsTick(dt);
  if(P.sit&&P.sit.type==="cart"){/* a minecart runs along the rails: the stick pushes it forward or back, it turns where the track turns, climbs or drops one block, and stops at the track's end */
   const f=P.sit,R=1209,isR=(X,Y,Z)=>this.get(X,Y,Z)===R;f.fx=f.fx??f.x+.5;f.fz=f.fz??f.z+.5;f.fy=f.fy??f.y;f.sp=f.sp||0;
   if(f.dx==null){const ax=isR(f.x-1,f.y,f.z)||isR(f.x+1,f.y,f.z);const fw=[-Math.sin(P.yaw),-Math.cos(P.yaw)];if(ax){f.dx=fw[0]>=0?1:-1;f.dz=0}else{f.dx=0;f.dz=fw[1]>=0?1:-1}}
   const ay=AY(),fw=[-Math.sin(P.yaw),-Math.cos(P.yaw)],along=Math.sign(fw[0]*f.dx+fw[1]*f.dz)||1;f.sp+=((-ay)*along*9-f.sp)*Math.min(1,dt*(ay?1.4:.35));
   let step=f.sp*dt;if(step<0){f.dx=-f.dx;f.dz=-f.dz;f.sp=-f.sp;step=-step}
   const cx=Math.floor(f.fx),cz=Math.floor(f.fz),mx=cx+.5,mz=cz+.5,toC=(mx-f.fx)*f.dx+(mz-f.fz)*f.dz;
   if(toC>=0&&toC<=step){// at the middle of a block: choose where to go next
    f.fx=mx;f.fz=mz;step-=toC;const y=Math.round(f.fy);let nd=null;
    const tryD=(dx,dz)=>{for(const dy of[0,1,-1])if(isR(cx+dx,y+dy,cz+dz))return{dx,dz,dy};return null};
    nd=tryD(f.dx,f.dz)||tryD(f.dz,-f.dx)||tryD(-f.dz,f.dx);if(!nd){f.sp=0;step=0}else{f.dx=nd.dx;f.dz=nd.dz;f.ny=y+nd.dy}}
   f.fx+=f.dx*step;f.fz+=f.dz*step;if(f.ny!=null){f.fy+=(f.ny-f.fy)*Math.min(1,dt*8);if(Math.abs(f.ny-f.fy)<.02){f.fy=f.ny;f.ny=null}}
   f.x=Math.floor(f.fx);f.z=Math.floor(f.fz);if(!isR(f.x,Math.round(f.fy),f.z)&&!isR(f.x,Math.round(f.fy)-1,f.z)&&!isR(f.x,Math.round(f.fy)+1,f.z)){f.fx=f.x+.5;f.fz=f.z+.5;f.sp=0}
   if(f.sp>.5&&Math.random()<dt*8)beep(120+f.sp*10,80,.04,"square",.015);
   if(f.mesh){f.mesh.position.set(f.fx,f.fy,f.fz);f.mesh.rotation.y=f.dx?Math.PI/2:0}P.x=f.fx;P.z=f.fz;P.y=f.fy+1.45;P.vy=0;P.onGround=true;P.fallY=P.y;
   if(IN.act.c){P.sit=null;f.y=Math.round(f.fy);P.x=f.fx-f.dz*1.1;P.z=f.fz+f.dx*1.1;P.y=f.y+1.75;f.fx=f.fz=f.fy=undefined;f.dx=f.dz=null;f.sp=0;this.reFurn(f);this.cmod.add(Math.floor(f.x/16)*65536+Math.floor(f.z/16))}}
  else if(P.sit&&P.sit.type==="car"){const f=P.sit;f.fx=f.fx??f.x+.5;f.fz=f.fz??f.z+.5;f.fy=f.fy??f.y;f.sp=f.sp||0;f.hd=f.hd??P.yaw;
   // driving: forward and back on the stick, steering with the view; it climbs one block, rolls down slopes and stops at walls; crouch gets out
   const ay=AY(),ax=AX();if(this.viewMode()===3){/* the isometric view drives on the screen, as walking does there: the stick points the way to go and the car turns toward it (forward and steer on the stick felt the wrong way round from above); pulling straight back against the bonnet reverses */
    const m=Math.min(1,Math.hypot(ax,ay));let ts=0;if(m>.15){const u=-ay,dx=(ax-u)*.7071,dz=(-u-ax)*.7071;let a=Math.atan2(-dx,-dz)-f.hd;a=Math.atan2(Math.sin(a),Math.cos(a));if(Math.abs(a)>2.5)ts=-m*5;else{ts=m*11*Math.max(.25,Math.cos(a));f.hd+=Math.max(-1,Math.min(1,a*2))*dt*2.4*Math.min(1,Math.abs(f.sp)/2+.4)}}f.sp+=(ts-f.sp)*Math.min(1,dt*2.2)}
   else{f.sp+=((-ay)*11-f.sp)*Math.min(1,dt*2.2);f.hd+=(-ax*Math.sign(f.sp||1)*Math.min(1,Math.abs(f.sp)/3))*dt*1.8}P.yaw+=(f.hd-P.yaw)*Math.min(1,dt*3);
   const dx=-Math.sin(f.hd)*f.sp*dt,dz=-Math.cos(f.hd)*f.sp*dt,nx=f.fx+dx,nz=f.fz+dz,fy=Math.round(f.fy);
   if(!this.solidAt(nx,fy+.3,nz)&&!this.solidAt(nx,fy+1.3,nz)){f.fx=nx;f.fz=nz}else if(!this.solidAt(nx,fy+1.3,nz)&&!this.solidAt(nx,fy+2.3,nz)){f.fx=nx;f.fz=nz;f.fy=fy+1}else f.sp*=-.3;
   if(!this.solidAt(f.fx,Math.round(f.fy)-.5,f.fz)&&f.fy>1)f.fy-=Math.min(1,dt*12);
   if(Math.abs(f.sp)>.5&&Math.random()<dt*6)beep(70+Math.abs(f.sp)*6,60,.05,"sawtooth",.02);
   if(f.mesh){f.mesh.position.set(f.fx,f.fy,f.fz);f.mesh.rotation.y=f.hd}f.x=Math.floor(f.fx);f.z=Math.floor(f.fz);f.y=Math.round(f.fy);P.x=f.fx;P.z=f.fz;P.y=f.fy+1.75;P.vy=0;
   if(IN.act.c){P.sit=null;P.x=f.fx+Math.cos(f.hd)*1.3;P.z=f.fz-Math.sin(f.hd)*1.3;P.y=f.y+1.7;f.fx=f.fz=f.fy=undefined;f.sp=0;this.reFurn(f);this.cmod.add(Math.floor(f.x/16)*65536+Math.floor(f.z/16))}}
  else if(P.sit){const f=P.sit;if(f.type==="boat"){f.fx=f.fx??f.x+.5;f.fz=f.fz??f.z+.5;const mv={x:AX(),y:AY()},f0=[-Math.sin(P.yaw),-Math.cos(P.yaw)],r0=[Math.cos(P.yaw),-Math.sin(P.yaw)],k=4*dt,nx=f.fx+(-mv.y*f0[0]+mv.x*r0[0])*k,nz=f.fz+(-mv.y*f0[1]+mv.x*r0[1])*k;
    if(this.get(nx,f.y-.5,nz)===10&&!this.solidAt(nx,f.y+.3,nz)){f.fx=nx;f.fz=nz}else if(mv.x||mv.y){if(!this.solidAt(nx,f.y+1,nz)){P.sit=null;P.x=nx;P.z=nz;P.y=f.y+2.7}}
    if(f.mesh){f.mesh.position.set(f.fx,f.y+Math.sin(performance.now()/600)*.04,f.fz);f.mesh.rotation.y=P.yaw+Math.PI/2*0}f.x=Math.floor(f.fx);f.z=Math.floor(f.fz);if(P.sit){P.x=f.fx;P.z=f.fz;P.y=f.y+1.55}}
   else{P.x=f.x+.5;P.z=f.z+.5;P.y=f.y+.55+1.2;if(Math.hypot(AX(),AY())>.6||IN.act.c){P.sit=null;P.y=f.y+1.65}}
   P.vy=0;P.onGround=true;P.fallY=P.y}
  else if(!this.menu){const mv=this.isoMv(P,dt)||{x:AX(),y:AY()},bo=this.optGet().btn,cr=bo&&IN.actRaw.jump&&!this.flying;this._cr=cr;if(this._btnA!==bo){this._btnA=bo;this.btnApply()}this._spT=(mv.y<-.9&&!cr&&!inWater&&!this.flying&&(P.food==null||P.food>6))?(this._spT||0)+dt:0;const run=this._spT>.35;{const fv=this.viewMode()===3?15:this.optGet().fov+(run?9:0);if(Math.abs(this.camera.fov-fv)>.05){this.camera.fov+=(fv-this.camera.fov)*Math.min(1,dt*8);this.camera.updateProjectionMatrix()}}const sp=(this.flying?9:inWater?3:4.6)*(cr?.32:1)*(run?1.32:1)*(this.eff&&this.eff.sp>0?1.45:1)*dt,f=[-Math.sin(P.yaw),-Math.cos(P.yaw)],r=[Math.cos(P.yaw),-Math.sin(P.yaw)];
   const mx=(-mv.y*f[0]+mv.x*r[0])*sp,mz=(-mv.y*f[1]+mv.x*r[1])*sp;let blocked=false;
   /* crouching keeps the player on the edge of a block (no stepping off) */const edge=(X,Z)=>cr&&P.onGround&&!this.solidAt(X,P.y-1.75,Z);
   if(mx){if(!this.collide(P.x+mx,P.y,P.z)&&!edge(P.x+mx,P.z))P.x+=mx;else blocked=!cr}
   if(mz){if(!this.collide(P.x,P.y,P.z+mz)&&!edge(P.x,P.z+mz))P.z+=mz;else blocked=!cr}
   // walking into a one-block step hops up it
   if(blocked&&(P.onGround||inWater)&&!this.collide(P.x+mx*4,P.y+1.05,P.z+mz*4))P.vy=inWater?Math.max(P.vy,6.4):7.6;
   if(this.flying){P.vy=(IN.act.c?6.5:0)+(-mv.y)*Math.sin(P.pitch)*7}
   if((mx||mz)&&P.onGround){this.stepT=(this.stepT||0)-dt;if(this.stepT<=0){this.stepT=.38;this.sfx(this.matOf(this.get(P.x,P.y-1.7,P.z)),.22,.07)}}}
  const jumpHeld=IN.act.c;
  if(jumpHeld&&!this._jp0){const t=performance.now();if(this.creative&&t-(this._jpT||0)<320){this.flying=!this.flying;P.vy=0;this._jpT=0;toast(this.flying?"🕊️":"⬇️")}else this._jpT=t}this._jp0=jumpHeld;if(!this.creative)this.flying=false;
  if(this.flying){P.fallY=P.y}else if(inWater){P.vy=Math.max(P.vy-9*dt,-3);if(jumpHeld)P.vy=Math.max(P.vy,3.2)}else{if(jumpHeld&&P.onGround){P.vy=7.8;P.onGround=false}P.vy=Math.max(P.vy-25*dt,-40)}
  const ny=P.y+P.vy*dt;if(P.sit){}else if(!this.collide(P.x,ny,P.z)){P.y=ny;P.onGround=false}else{const sb=this.B[this.get(P.x,P.y-1.72,P.z)];if(P.vy<-5&&sb&&sb.bounce){P.vy=-P.vy*.8;P.fallY=P.y;beep(200,320,.08,"sine",.05)}else{if(P.vy<0){P.onGround=true;if(this.flying)this.flying=false;const fall=P.fallY-P.y;if(fall>3.6&&!inWater){this.damage(Math.floor(fall-3));this._shake=Math.max(this._shake||0,Math.min(.8,(fall-3)*.12))}const fy=Math.floor(ny-1.62),fh=this._fi&&this._fi.get(Math.floor(P.x)+","+fy+","+Math.floor(P.z));P.y=fh?fy+fh+1.62+0.0001:Math.floor(P.y-1.62)+1.62+0.0001;if(this.collide(P.x,P.y,P.z))P.y=ny-P.vy*dt}P.vy=0}}
  if(P.onGround||inWater)P.fallY=P.y;else P.fallY=Math.max(P.fallY,P.y);
  {const pb=this.B[this.get(P.x,P.y-1.2,P.z)];if(pb&&pb.portal){if(!this._trv&&this._outP)this.travel(pb.portal)}else this._outP=true}
  if(P.onGround&&this.get(P.x,P.y-1.7,P.z)===70)P.vy=15;
  if(P.y<-10){if(this.dim==='a'||this.dim==='e'){this.travel(this.dim)}else this.respawn()}
  if(inLava){this.damage(4);P.vy=Math.min(P.vy,1)}
  if(this.get(P.x+.35,P.y-1.2,P.z)===11||this.get(P.x-.35,P.y-1.2,P.z)===11||this.get(P.x,P.y-1.2,P.z+.35)===11||this.get(P.x,P.y-1.2,P.z-.35)===11)this.damage(1);
  if(headWater){P.air-=dt;if(P.air<=0){P.air=1;this.pl.hurt=0;this.damage(2)}}else P.air=Math.min(10,P.air+dt*4);
  // hotbar cycle
  {const d=this._td;if(d&&!d.held&&d.moved<14&&performance.now()-d.t>320){d.held=true}this._hold=!!(d&&d.held)}
  // aim
  const hit=this.menu?null:this.ray(5);
  this.lookInfo(hit,dt);
  if(hit&&hit.furn){this.outline.visible=true;this.outline.position.set(hit.furn.x+.5,hit.furn.y+.5,hit.furn.z+.5)}else if(hit&&hit.t!=null){this.outline.visible=true;this.outline.position.set(hit.x+.5,hit.y+.5,hit.z+.5)}else this.outline.visible=false;if(this.viewMode()===3)this.outline.visible=false;
  /* holding a block: a faint see-through copy shows where it will go (on by default; Settings can turn it off) */
  {const hb=this.held(),gb=this.B[hb],ok=gb&&!this.FURN[hb]&&hit&&hit.t!=null&&!hit.ent&&hit.prev&&this.viewMode()!==3&&this.optGet().gh!==0&&!this.menu;
   if(ok&&!this._gh){this._gh=new THREE.Mesh(new THREE.BoxGeometry(1.002,1.002,1.002),new THREE.MeshBasicMaterial({color:0xffffff,transparent:true,opacity:.28,depthWrite:false}));this._gh.renderOrder=4;this.scene.add(this._gh)}
   if(this._gh){this._gh.visible=!!ok;if(ok){const pv=hit.prev,hh=gb.cross?.8:gb.h===.5&&gb.slab?.5:1;this._gh.scale.set(1,hh,1);this._gh.position.set(pv.x+.5,pv.y+hh/2,pv.z+.5)}}}
  // A: hold to mine, tap a creature to hit it
  const bo2=this.optGet().btn,aHeld=(this._hold||(bo2&&IN.actRaw.a))&&!this.menu;{const bb=bo2&&IN.actRaw.b;if(bb&&!this._bb0&&!this.menu)this._tap=true;this._bb0=bb}
  /* the isometric view: A strikes the nearest creature (the aim from the screen centre points at the ground there, so A did nothing) */
  if(this.viewMode()===3&&aHeld){if(!this._isoA){this._isoA=1;this.isoStrike()}}else this._isoA=0;
  if(aHeld&&this.viewMode()!==3){this.swing+=dt*12;
   if(hit&&hit.ent){if(!this._aLatch){this._aLatch=true;this.attack(hit.ent,hit.list)}}
   else if(hit&&hit.furn){this._fm=(this._fm||0)+dt;if(this._fm>.7){this._fm=0;const f=hit.furn,id=+Object.keys(this.FURN).find(k=>this.FURN[k]===f.type)||(f.type==="chest"?1088:0);this.delFurn(f);if(!this.creative&&id)this.give(id,1);this.sfx("wood",1,.2)}}
   else if(hit&&hit.t!=null){const key=hit.x+","+hit.y+","+hit.z;if(this.mineAt!==key){this.mineAt=key;this.mineT=0}
    const B=this.B[hit.t],need=B.tier||0,tier=this.pickTier();let time=B.h<0?Infinity:B.h*(need&&tier<need?5:1)/(tier&&need?[1,2,4,6,8,10,13,16][tier]:1)*.75;time*=this.mineK?this.mineK(hit.t):1;if(this.creative)time=.12;if(!this.creative&&(B.h<0||need&&tier<need))this._failT=.3;
    this.mineT+=dt;this._mf=time>0&&time<Infinity?this.mineT/time:0;this._digT=(this._digT||0)-dt;if(this._digT<=0&&time>.06){this._digT=.24;this.sfx(this.matOf(hit.t),.45,.09)}const st=Math.min(9,Math.floor(this.mineT/time*10));this.crackMesh.visible=time>.06;this.crackMesh.material=this.crack[st];this.crackMesh.position.set(hit.x+.5,hit.y+.5,hit.z+.5);
    if(this.mineT>=time){this.crackMesh.visible=false;this.mineAt=null;this.stat("mined");this.set(hit.x,hit.y,hit.z,0);this.modMined&&this.modMined(hit,B);if(B.door){const oy=B.door==="lo"?1:-1;if(this.B[this.get(hit.x,hit.y+oy,hit.z)]?.door)this.set(hit.x,hit.y+oy,hit.z,0)}if(B.store)this.spill(hit.x+","+hit.y+","+hit.z);if(B.way&&this.stores)delete this.stores["ws:"+(this.dim||"o")+":"+hit.x+","+hit.y+","+hit.z];if(B.quarry){const k=hit.x+","+hit.y+","+hit.z;this.spill("q:"+k);if(this.stores)delete this.stores["qs:"+k]}
     if(hit.t===24){this.tnts.push({x:hit.x,y:hit.y,z:hit.z,t:3})}
     else if(!this.creative&&!(need&&tier<need)){let d=B.drop!=null?B.drop:hit.t;if(hit.t===5&&Math.random()<.06)d=Math.random()<.5?107:38;if(hit.t===31){const q=Math.random();if(q<.1)d=38;else if(q<.2)d=pick([500,501,502,503]);else if(q<.32)d=649}if(d)this.dropAt(d,1,hit.x,hit.y,hit.z);if(B.extra)this.dropAt(B.extra[0],B.extra[1],hit.x,hit.y,hit.z)}
     this.sfx(this.matOf(hit.t),1,.22);this.checkGoals()}}
   else{this.mineAt=null;this.crackMesh.visible=false}}
  else{this._aLatch=false;this._fm=0;this.mineAt=null;this.crackMesh.visible=false;this.swing=Math.max(0,this.swing-dt*8)}
  // B: use / place / eat
  if(this._tap&&!this.menu){this._tap=false;const h=this.held();
   if(this._carryMob&&hit&&hit.prev){/* carrying a creature: it is set down where the player taps */const a=this._carryMob,pv=hit.prev;this._carryMob=null;a.mesh.scale.setScalar(a._sc||1);a.mesh.position.set(pv.x+.5,pv.y,pv.z+.5);a.vy=0;this.animals.push(a);this.sfx("grass",.8,.12)}
   else if(!this._carryMob&&this._cr&&!h&&hit&&hit.ent&&hit.list===this.animals&&!hit.ent.villager&&(hit.ent.h||1)<1.6){/* crouching with an empty hand picks a small creature up */const a=hit.ent;this.animals.splice(this.animals.indexOf(a),1);this._carryMob=a;a._sc=a.mesh.scale.x;this.sfx("grass",1.2,.1)}
   else if(hit&&hit.ent)this.attack(hit.ent,hit.list);
   else if(hit&&hit.furn)this.useFurn(hit.furn);
   else if(this.modUse&&this.modUse(h,hit)){}
   else if(h===134&&hit&&hit.t===25&&this.lightFrame(hit.prev.x,hit.prev.y,hit.prev.z,25,56)){}
   else if(h===104&&hit&&hit.t===32&&this.lightFrame(hit.prev.x,hit.prev.y,hit.prev.z,32,249)){this.take(104,1)}
   else if(h===114&&hit&&hit.t===43&&this.lightFrame(hit.prev.x,hit.prev.y,hit.prev.z,43,75)){this.take(114,1);this.give(115,1)}
   else if((h===115||!h||(!this.B[h]&&!this.USE[h]&&!this.FURN[h]))&&this.waterAhead()&&(!hit||hit.t==null||hit.d>1.5)){if(h===115){if(this.take(115,1)){this.give(114,1);beep(500,300,.12,"sine",.04)}}else{P.water=Math.min(20,(P.water??20)+3);beep(300,180,.15,"sine",.05);this.drawHud()}}
   else if(h>=470&&h<=473){this.openPanel("bp");beep(300,200,.08,"triangle",.04)}
   else if((h===1209||h===1210)&&hit&&[1,2,8,172,227].includes(hit.t)&&(!this.get(hit.x,hit.y+1,hit.z)||this.B[this.get(hit.x,hit.y+1,hit.z)]?.cross&&!this.B[this.get(hit.x,hit.y+1,hit.z)]?.door)){if(this.get(hit.x,hit.y+1,hit.z))this.set(hit.x,hit.y+1,hit.z,0);this.set(hit.x,hit.y,hit.z,286);this.remeshAround(hit.x,hit.z);this.swing=1;this.sfx("grass",.8,.12)}
   else if((h===651||h===652||h===653)&&hit&&[1,2,8,172,227,286].includes(hit.t)&&!this.get(hit.x,hit.y+1,hit.z)){const r=h===653?1:0;for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){const X=hit.x+a,Z=hit.z+b;if([1,2,8,172,227,286].includes(this.get(X,hit.y,Z))&&!this.B[this.get(X,hit.y+1,Z)]?.grow&&(!this.get(X,hit.y+1,Z)||this.B[this.get(X,hit.y+1,Z)]?.cross)){this.set(X,hit.y+1,Z,0);this.set(X,hit.y,Z,1195)}}this.swing=1;beep(160,90,.12,"sawtooth",.05)}
   else if(this.SEED[h]&&hit&&hit.t===1195&&!this.get(hit.x,hit.y+1,hit.z)){if(this.take(h,1)){this.set(hit.x,hit.y+1,hit.z,this.SEED[h]);(this.crops=this.crops||[]).push([hit.x,hit.y+1,hit.z]);this.swing=1;beep(400,500,.05,"sine",.04)}}
   else if(h===657&&hit&&this.B[hit.t]?.extra){for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++){const X=hit.x+a,Z=hit.z+b,t=this.get(X,hit.y,Z),Bc=this.B[t];if(Bc&&Bc.extra){this.set(X,hit.y,Z,0);this.give(Bc.drop,1);this.give(Bc.extra[0],Bc.extra[1])}}this.swing=1}
   else if(this.ARM[h]&&this.equip(h)){}
   else if(this.USE[h]&&(this.USE[h].drink||this.USE[h].hp||this.USE[h].rg||P.food<20)&&this.consume(h)){}
   else if(this.FURN[h]==="cart"&&hit&&hit.t!=null){const rx=hit.t===1209?hit:this.get(hit.prev.x,hit.prev.y-1,hit.prev.z)===1209?{x:hit.prev.x,y:hit.prev.y-1,z:hit.prev.z}:null;if(rx&&!(this.furn||[]).some(f=>f.x===rx.x&&f.y===rx.y&&f.z===rx.z)){if(this.take(h,1)){this.addFurn({type:"cart",x:rx.x,y:rx.y,z:rx.z,r:0});this.sfx("stone",.8,.12)}}else toast("🛤️")}
   else if(this.FURN[h]&&hit&&hit.t!=null){const pv=hit.prev,ex=this.get(pv.x,pv.y,pv.z),tp=this.FURN[h];
    const r0=((Math.round(-P.yaw/(Math.PI/2))%4)+4)%4,bx2=pv.x+Math.round(Math.sin(r0*Math.PI/2)),bz2=pv.z+Math.round(Math.cos(r0*Math.PI/2)),free=(X,Y,Z)=>{const e=this.get(X,Y,Z);return(!e||this.B[e]?.cross)&&!(this._fi&&this._fi.has(X+","+Y+","+Z))};
    if(tp==="boat"?(hit.t===10||ex===10||this.get(pv.x,pv.y-1,pv.z)===10):(free(pv.x,pv.y,pv.z)&&(tp!=="bed"&&!this.DECO[tp]?.two||free(bx2,pv.y,bz2)&&this.solidAt(bx2,pv.y-1,bz2)))){if(this.take(h,1)){const r=r0;let y=pv.y;if(tp==="boat"){y=this.SEA+.85}this.addFurn({type:tp,x:pv.x,y,z:pv.z,r:tp==="boat"?0:r});this.sfx("wood",.8,.12)}}}
   else if(hit&&this.B[hit.t]?.quarry){/* coal in hand feeds the quarry, an empty hand takes what it dug */const k=hit.x+","+hit.y+","+hit.z,S=this.stores=this.stores||{},q=S["qs:"+k]=S["qs:"+k]||{f:0,n:0};
    if(h===101&&this.take(101,1)){q.f+=16;toast("⛏️ ⛽ "+q.f);beep(200,300,.1,"square",.04)}else{const it=S["q:"+k]||{};let n=0;for(const id in it)if(it[id]>0){this.give(+id,it[id]);n+=it[id]}delete S["q:"+k];toast("⛏️ +"+n+" · ⛽ "+q.f);this.drawHud()}}
   else if(hit&&this.B[hit.t]?.way){this._ws=hit.x+","+hit.y+","+hit.z;const S=this.stores=this.stores||{},k="ws:"+(this.dim||"o")+":"+this._ws;if(!S[k]){S[k]={n:Object.keys(S).filter(q=>q.startsWith("ws:")).length+1};toast("🗿 #"+S[k].n)}this.openPanel("way")}
   else if(hit&&this.B[hit.t]?.emc)this.openPanel("emc");
   else if(hit&&this.B[hit.t]?.craft)this.openPanel("craft",Object.assign(this.near(),{21:1}));
   else if(hit&&this.B[hit.t]?.door){const Bd=this.B[hit.t],pr=Bd.pair,lo=Bd.door==="lo"?hit.y:hit.y-1,op=!Bd.open;this.set(hit.x,lo,hit.z,op?pr[2]:pr[0]);this.set(hit.x,lo+1,hit.z,op?pr[3]:pr[1]);this.remeshAround(hit.x,hit.z);this.sfx("wood",.8,.15)}
   else if(hit&&this.B[hit.t]?.store)this.openStore(hit.x+","+hit.y+","+hit.z,this.B[hit.t].store);
   else if(hit&&this.B[hit.t]?.bites&&P.food<20){const k=hit.x+","+hit.y+","+hit.z;this._bt=this._bt||{};this._bt[k]=(this._bt[k]||0)+1;P.food=Math.min(20,P.food+3);beep(200,400,.12,"sine",.05);if(this._bt[k]>=this.B[hit.t].bites){this.set(hit.x,hit.y,hit.z,0);delete this._bt[k]}this.drawHud()}
   else if(hit&&this.B[hit.t]?.hive&&h===114){this.take(114,1);this.give(645,1);beep(400,600,.1,"sine",.04)}
   else if(hit&&this.B[hit.t]?.berry){const k="b"+hit.x+","+hit.y+","+hit.z,t=performance.now();this._bt=this._bt||{};if(t-(this._bt[k]||0)>60000){this._bt[k]=t;this.give(646,2);beep(500,700,.06,"sine",.04)}}
   else if(h===644)this.openMap();
   else if(hit&&(hit.t===228||hit.t===229))this.openPanel("craft",Object.assign(this.near(),{[hit.t]:1}));
   else if(hit&&(hit.t===22||hit.t===192))this.openPanel("craft",Object.assign(this.near(),{22:1},hit.t===192?{192:1}:{}));
   else if(hit&&hit.t===24){this.set(hit.x,hit.y,hit.z,0);this.tnts.push({x:hit.x,y:hit.y,z:hit.z,t:3})}
   else if(this.FOOD[h]&&P.food<20){if(this.take(h,1)){P.food=Math.min(20,P.food+this.FOOD[h]/4);P.hp=Math.min(20,P.hp+1);beep(200,400,.12,'sine',.05);this.crumbs();this.swing=1;this.drawHud()}}
   else if(h&&this.B[h]&&hit&&hit.t!=null&&(this.inv[h]||this.creative)){const pv=hit.prev,ex=this.get(pv.x,pv.y,pv.z);
    if(!ex||this.B[ex]?.liquid||this.B[ex]?.cross&&ex!==7){const inP=Math.abs(pv.x+.5-P.x)<.8&&Math.abs(pv.z+.5-P.z)<.8&&pv.y+1>P.y-1.62&&pv.y<P.y+.2;
     const okC=!this.B[h].cross||this.solidAt(pv.x,pv.y-1,pv.z);
     if((!inP||this.B[h].cross)&&okC&&(!this.B[h].door||!this.get(pv.x,pv.y+1,pv.z))&&this.take(h,1)){this.set(pv.x,pv.y,pv.z,h);this.popIn(pv.x,pv.y,pv.z,h);if(this.B[h].door)this.set(pv.x,pv.y+1,pv.z,this.B[h].pair[1]);this.stat("placed");this.swing=1;this.sfx(this.matOf(h),.8,.12);this.checkGoals()}}}}
  this.heroTick(dt);this.ambTick(dt);this.effTick(dt);
  if(this.dungeons&&!this.creative)for(const D of this.dungeons)if(!D.spawned&&Math.hypot(P.x-D.x,P.z-D.z)<13&&Math.abs(P.y-D.y)<8){D.spawned=true;for(let i=0;i<3;i++)this.spawnAt(Math.floor(D.x)+(i-1),D.y,Math.floor(D.z)+(i%2),i===2?"crawler":"wraith")}
  // TNT
  for(const t of this.tnts.slice()){t.t-=dt;if(t.t<=0){this.tnts.splice(this.tnts.indexOf(t),1);this.explode(t.x,t.y,t.z)}}
  // time of day
  if(this.time+dt>=this.DAYLEN)this.stat("days");this.time=(this.time+dt)%this.DAYLEN;this.seasonTick(dt);{const P0=this.pl;if(this._lp){const d=Math.hypot(P0.x-this._lp[0],P0.z-this._lp[1]);if(d<3)this.stat("walked",d)}this._lp=[P0.x,P0.z];this.stat("time",dt)}const sa=this.time/this.DAYLEN*Math.PI*2,sy=Math.sin(sa),day=clamp(sy*2+.3,0,1);this._day=day;if(this._psy!=null&&this._psy<-.02&&sy>=-.02&&(this.dim||'o')==='o'){const P1=this.pl,near=(this.villages||[]).some(v=>Math.hypot(v.x-P1.x,v.z-P1.z)<90);if(near)this.rooster()}this._psy=sy;this.handLightTick(dt);
  this.sun.position.set(Math.cos(sa)*50+P.x,sy*50,P.z+15);this.sun.target.position.set(P.x,0,P.z);this.sun.target.updateMatrixWorld();
  this.sunMesh.position.set(P.x+Math.cos(sa)*120,sy*120,P.z);this.sunMesh.lookAt(P.x,P.y,P.z);this.moonMesh.position.set(P.x-Math.cos(sa)*120,-sy*120,P.z);this.moonMesh.lookAt(P.x,P.y,P.z);
  const W=this.weatherTick(dt,day,P),wk=W.k;
  if(this._uN)this._uN.value=this.optGet().shd?.12+.88*(1-day):0;this.sun.intensity=.6*day*(1-.55*wk);this.amb.intensity=(.27+.13*day)*(1-.15*wk)+W.flash*.9;this.hemi.intensity=.13+.09*day;
  /* moonlight: the night is blue-grey and the land can still be made out; the clouds darken with the sky instead of glowing white */
  this.amb.color.setRGB(1-.3*(1-day),1-.2*(1-day),1);if(this.clouds&&this.clouds.material){const cm=this.clouds.material;cm.color.setScalar(.12+.88*day);cm.opacity=.8*(.3+.7*day)}this.stars.material.opacity=(1-day)*(1-wk)*.7;this.stars.position.set(P.x,0,P.z);
  this._skyC.copy(this._skyN).lerp(this._skyD,day);{const ss=Math.max(0,1-Math.abs(day-.5)*3.2);if(ss>0)this._skyC.lerp(this._dusk||(this._dusk=new THREE.Color(0xf07a45)),ss*.6)}
  if(wk>0)this._skyC.lerp(this._skyG.copy(this._skyGr).multiplyScalar(.3+.7*day),wk*.8);
  if(W.flash>0)this._skyC.lerp(this._white,clamp(W.flash*3,0,.85));
  if(headWater){this.scene.fog.near=1;this.scene.fog.far=16;this.scene.fog.color.set(0x1f6f8b)}else{const dk=(this.dim||'o')==='o'?Math.max(0,Math.min(1,(25-P.y)/20)):0;this.scene.fog.near=(26-16*wk)*(1-.6*dk);this.scene.fog.far=(64-30*wk)*(1-.55*dk);if(this.viewMode()===3&&this._isoDist){this.scene.fog.near+=this._isoDist;this.scene.fog.far+=this._isoDist}this.scene.fog.color.copy(this._skyC);if(dk>0)this.scene.fog.color.lerp(this._caveC||(this._caveC=new THREE.Color(0x050608)),dk)}
  if(this.dim==='n'){this._skyC.set(0x3a0b06);this.scene.fog.color.set(0x3a0b06);this.scene.fog.near=6;this.scene.fog.far=38;this.sun.intensity=0;this.amb.intensity=.6;this.hemi.intensity=.25;this.stars.material.opacity=0;this.sunMesh.visible=this.moonMesh.visible=false;this.clouds.visible=false}
  else if(this.dim==='e'){this._skyC.set(0x0b0812);this.scene.fog.color.set(0x0b0812);this.scene.fog.near=20;this.scene.fog.far=70;this.sun.intensity=.15;this.amb.intensity=.5;this.stars.material.opacity=1;this.sunMesh.visible=this.moonMesh.visible=false;this.clouds.visible=false}
  else if(this.dim==='a'){this._skyC.set(0x9fd4ff);this.scene.fog.color.set(0xbfe2ff);this.scene.fog.near=30;this.scene.fog.far=90;this.sun.intensity=.7;this.amb.intensity=.55;this.stars.material.opacity=0;this.clouds.visible=true}
  else if(this.dim==='t'){this._skyC.set(0x2f4660);this.scene.fog.color.set(0x24382f);this.scene.fog.near=12;this.scene.fog.far=52;this.sun.intensity=.25;this.amb.intensity=.55;this.stars.material.opacity=.7;this.sunMesh.visible=this.moonMesh.visible=false;this.clouds.visible=false}
  else{this.sunMesh.visible=this.moonMesh.visible=true;this.clouds.visible=true}
  if(this.fx&&this.renderer.shadowMap.enabled){this._shT=(this._shT||0)+1;this.renderer.shadowMap.needsUpdate=this._shT%2===0}
  if(sy>-.05&&sy<.18){const k=1-Math.abs(sy-.06)/.12;this._skyC.lerp(new THREE.Color(0xff9a5a),clamp(k,0,1)*.35)}
  this.clouds.position.x=(this.clouds.position.x+dt*.6)%100;
  // torch lights nearest the player
  if(!this._tl||(this._tlT=(this._tlT||0)+dt)>.5){this._tlT=0;const ts=[];const px=Math.floor(P.x),py=Math.floor(P.y),pz=Math.floor(P.z);
   for(let x=-10;x<=10;x++)for(let y=-6;y<=6;y++)for(let z=-10;z<=10;z++){const t=this.get(px+x,py+y,pz+z);if(t&&this.B[t]&&this.B[t].light&&!this.B[t].portal)ts.push([px+x,py+y,pz+z,x*x+y*y+z*z,t])}
   for(const f of this.furn||[]){const DD=this.DECO[f.type];if(DD&&DD._lit===undefined)DD._lit=DD.b.some(b=>b[7]===1);if(!DD||!(DD.light||DD._lit))continue;const dx=f.x-px,dy=f.y-py,dz=f.z-pz,q=dx*dx+dy*dy+dz*dz;if(q<150)ts.push([f.x,f.y,f.z,q,7])}ts.sort((a,b)=>a[3]-b[3]);this._tl=1;this.torchLights.forEach((l,i)=>{const t=ts[i];if(t){l.position.set(t[0]+.5,t[1]+.7,t[2]+.5);l.intensity=this.optGet().shd?(t[4]===37?1.3:1.8)*1.25*(.2+.8*(1-(this._day??1))):0;l.color.set(t[4]===37||t[4]===163?0xff6020:t[4]===43||t[4]===161?0xffe49a:t[4]===87?0xbff4ff:0xffb060)}else l.intensity=0})}
  {const dk=.2+.8*(1-(this._day??1));this.torchLights.forEach(l=>{if(l.intensity>0&&this.optGet().shd)l.intensity=clamp(l.intensity+(Math.random()-.5)*.08,1.2*dk,1.7*dk)})}
  // crops grow: about half a minute a stage
  if((this._cgT=(this._cgT||0)+dt)>2){this._cgT=0;const L=this.crops||[];for(let i=L.length-1;i>=0;i--){const c=L[i],t=this.get(c[0],c[1],c[2]),Bc=this.B[t];if(!Bc||Bc.grow==null&&!Bc.extra){if(this.cks.has(Math.floor(c[0]/16)*65536+Math.floor(c[2]/16)))L.splice(i,1);continue}if(Bc.grow!=null&&Math.random()<.07)this.set(c[0],c[1],c[2],Bc.grow);else if(Bc.extra)L.splice(i,1)}}
  // hunger and healing
  if(!this.creative){P.food=Math.max(0,P.food-dt*((IN.joyX||IN.joyY)?.022:.012));if(P.food>=18&&P.hp<20){P.hp=Math.min(20,P.hp+dt*.5)}if(P.food<=0){this._st=(this._st||0)+dt;if(this._st>3){this._st=0;this.pl.hurt=0;this.damage(1)}}}
  if(P.hurt>0)P.hurt-=dt;
  // creatures
  const night=day<.35;this.mobT=(this.mobT||0)+dt;if(this.mobT>6){this.mobT=0;const dm=this.dim||'o';/* the foes of the night (and of the Nether and the End): counted without the dinosaurs, arenas and raids, so those never use up the room for them */{const foes=this.mobs.filter(m=>!m.dino&&!m.arena&&!m.boss&&!m.raid).length;if((night&&dm==='o'||dm==='n'||dm==='e'&&Math.random()<.3)&&foes<8&&!this.creative&&this.diff!==0){this.spawnMob();if(night&&foes<4&&Math.random()<.5)this.spawnMob()}}/* a village that has lost its people (a world loaded again, villagers killed or wandered off) fills up again, and its farm animals with it */if(dm==='o'&&this.villages)for(const V of this.villages){if(Math.hypot(V.x-P.x,V.z-P.z)>48)continue;const now=performance.now();if((V._refill||0)>now)continue;V._refill=now+90000;const vil=this.animals.filter(a=>a.villager&&a.mesh&&Math.hypot(a.mesh.position.x-V.x,a.mesh.position.z-V.z)<40).length;if(vil<3&&this.spawnVillagersAt)this.spawnVillagersAt(V);const farm=this.animals.filter(a=>!a.villager&&!a.friend&&a.mesh&&Math.hypot(a.mesh.position.x-V.x,a.mesh.position.z-V.z)<36).length;if(farm<4)this.spawnAnimals(4,V.x,V.z,16)}/* the isometric view brings no foes of its own: creatures come as in the normal view (night, the Nether, the End) */if(dm==='o'&&this.animals.filter(a=>!a.villager&&!a.friend).length<10)this.spawnAnimals(3);if(dm==='o'&&!night&&!this.creative&&this.mobs.filter(m=>m.dino).length<3&&this.dinoOn!==false&&this.diff!==0&&Math.random()<.18)this.spawnDino()}
  if(!this.boss&&!this.creative&&this.arenas)for(const A of this.arenas)if(!A.done&&Math.hypot(P.x-A.x-.5,P.z-A.z-.5)<10&&Math.abs(P.y-1.6-A.y)<6){A.woke=true;const m=this.spawnAt(A.x,A.y,A.z,"tyrant");m.boss=1;m.arena=A;this.boss=m;toast("👑 "+(typeof tr==="function"?tr("The Tyrant wakes","Tiran uyandı"):"The Tyrant wakes"));beep(70,40,.9,"sawtooth",.18);break}
  if(this.boss){const b=this.boss;if(!this.mobs.includes(b)||Math.hypot(P.x-b.mesh.position.x,P.z-b.mesh.position.z)>48){if(this.mobs.includes(b)&&b.hp>0){this.scene.remove(b.mesh);this.mobs.splice(this.mobs.indexOf(b),1)}this.boss=null;this.bossBar(null)}else this.bossBar(b)}
  const walk=(e,vx,vz,spd)=>{const p=e.mesh.position,nx=p.x+vx*spd*dt,nz=p.z+vz*spd*dt,fy=Math.floor(p.y);
   const blocked=(x,z)=>this.solidAt(x,fy,z)||this.solidAt(x,fy+1,z)||this.B[this.get(x,fy,z)]?.liquid&&e.kind!=="wraith";
   if(!blocked(nx,p.z))p.x=this.cl(nx);else if(e.ground&&!this.solidAt(nx,fy+1,p.z)&&!this.solidAt(nx,fy+2,p.z))e.vy=6.5;
   if(!blocked(p.x,nz))p.z=this.cl(nz);else if(e.ground&&!this.solidAt(p.x,fy+1,nz)&&!this.solidAt(p.x,fy+2,nz))e.vy=6.5;
   if(vx||vz)e.mesh.rotation.y=Math.atan2(vx,vz)};
  const fallE=e=>{const p=e.mesh.position;if(e.kx){p.x=this.cl(p.x+e.kx*dt);p.z=this.cl(p.z+e.kz*dt);e.kx*=.85;e.kz*=.85;if(Math.abs(e.kx)<.1)e.kx=e.kz=0}
   e.vy-=22*dt;let ny=p.y+e.vy*dt;e.ground=false;if(this.solidAt(p.x,ny,p.z)){ny=Math.floor(ny)+1;e.vy=0;e.ground=true}p.y=ny;if(p.y<-5)p.y=this.top(p.x,p.z)+1;
   if(e.hit>0){e.hit-=dt;e.mesh.traverse(o=>{if(o.material)o.material.emissive&&o.material.emissive.setRGB(e.hit>0?.6:0,0,0)})}};
  this.lifeTick(dt,night||(this.wx&&this.wx.k>.3));
  for(const a of this.animals.slice()){a.t-=dt;a.flee-=dt;if(a.villager||a.friend)a.flee=0;if(a.t<=0){a.t=rand(2,5);a.dir=Math.random()<.3?null:rand(0,6.28)}
   let vx=0,vz=0,sp=1.1;const o=a.villager?null:this.critAI(a,P,dt);
   if(o){vx=o[0];vz=o[1];sp=o[2]}else if(a.flee>0){const dx=a.mesh.position.x-P.x,dz=a.mesh.position.z-P.z,d=Math.hypot(dx,dz)||1;vx=dx/d;vz=dz/d;sp=3.4*(a.spdK||1)}else if(a.dir!=null){vx=Math.sin(a.dir);vz=Math.cos(a.dir);if(a.kind==="scarecrow"||a.kind==="nutcracker")sp=.8}
   walk(a,vx,vz,sp);if(o&&o[3]!=null)a.mesh.rotation.y=o[3];if((a.kind==="rabbit"||a.kind==="bunny"||a.kind==="scarecrow")&&a.ground&&(vx||vz))a.vy=a.kind==="scarecrow"?3:4.2;this.critAnim(a,!!(vx||vz),dt);fallE(a)}
  for(const m of this.mobs.slice()){const p=m.mesh.position,dx=P.x-p.x,dz=P.z-p.z,d=Math.hypot(dx,dz)||1;if(d>72&&!m.boss&&!m.arena){this.scene.remove(m.mesh);this.mobs.splice(this.mobs.indexOf(m),1);continue}if(this.modMob&&this.modMob(m,P,dx,dz,d,dt,night,walk,fallE))continue;const calm=m.kind==="spider"&&!night&&!m.angry;
   if(!night&&m.kind==="wraith"){m.hp-=dt*2;m.hit=.05;if(m.hp<=0){this.scene.remove(m.mesh);this.mobs.splice(this.mobs.indexOf(m),1);continue}}
   if((m.kind==="hogman"||m.kind==="bear"||calm)&&!m.angry&&!(m.kind==="bear"&&d<3)){m.wd=(m.wd??Math.random()*6.28)+(Math.random()<dt*.4?(Math.random()-.5)*2:0);walk(m,Math.sin(m.wd),Math.cos(m.wd),.9)}else if(d<24&&!this.creative&&m.kind!=="floater")walk(m,dx/d,dz/d,m.spd*(m.kind==="crawler"&&d<5&&m.ground?1.4:1));
   if(m.kind==="crawler"&&d<4&&m.ground&&Math.random()<dt*1.2)m.vy=6;
   if(m.kind==="slime"&&m.ground&&d<24&&Math.random()<dt*2.2){m.vy=6;m.mesh.scale.set(1.15,.8,1.15)}else if(m.kind==="slime")m.mesh.scale.lerp(new THREE.Vector3(1,1,1),.15);
   if(m.kind==="spider"&&!calm&&d<5&&m.ground&&Math.random()<dt*1.4)m.vy=7;
   if(this.MOBX[m.kind]&&m.legs){m.wt=(m.wt||0)+dt*m.spd*3;const sw=Math.sin(m.wt)*.4;m.legs.forEach((l,i)=>{if(m.kind==="spider")l.rotation.y=i%2?sw:-sw;else l.rotation.x=i%2?sw:-sw})}
   if(m.kind==="skeleton"){/* a skeleton keeps its distance, steps sideways and shoots arrows; daylight burns it */
    if(!night&&this.dim==='o'){m.hp-=dt*1.2;m.hit=.05;if(m.hp<=0){this.deathFx(m.mesh);this.mobs.splice(this.mobs.indexOf(m),1);continue}}
    if(d<26&&!this.creative){const s=d<6?-1:d>11?1:0,side=m.sd||(m.sd=Math.random()<.5?1:-1);if(s)walk(m,dx/d*s,dz/d*s,m.spd);else walk(m,-dz/d*side*.6,dx/d*side*.6,m.spd*.6);if(Math.random()<dt*.3)m.sd=-side;m.mesh.rotation.y=Math.atan2(dx,dz)}
    const ar=m.mesh.children[0].userData.arms;if(ar)ar.forEach(l=>l.rotation.x=d<18?-1.5:0);
    m.cd-=dt;if(d<17&&m.cd<=0&&!this.creative){m.cd=1.8+Math.random();this.toss(p.x,p.y+1.6,p.z,{player:1,dmg:m.dmg,arrow:1,spd:18})}fallE(m);continue}
   if(m.dino){m.wt=(m.wt||0)+dt*m.spd*2.2;const sw=Math.sin(m.wt)*.55;if(m.legs)m.legs.forEach((l,i)=>l.rotation.x=i%2?sw:-sw);if(m.jaw)m.jaw.rotation.x=d<m.reach+2?.35+Math.sin(m.wt*2)*.2:.05;if(m.kind==="raptor"&&d<6&&m.ground&&Math.random()<dt*1.5)m.vy=7}
   if(m.kind==="shark"){/* swims only in water: circles, then darts at a player who is in the water */
    m.wt=(m.wt||0)+dt;const inW=(X,Y,Z)=>this.get(X,Y,Z)===10,pw=inW(P.x,P.y-1.2,P.z)||inW(P.x,P.y-.4,P.z);let vx,vz,vy=0;
    if(pw&&d<18){vx=dx/d;vz=dz/d;vy=Math.sign((P.y-1)-p.y)*.6}else{m.wd=(m.wd??Math.random()*6.28)+dt*.5;vx=Math.sin(m.wd);vz=Math.cos(m.wd)}
    const sp=m.spd*(pw&&d<18?1:.45)*dt,nx=p.x+vx*sp,nz=p.z+vz*sp,ny=p.y+vy*sp;if(inW(nx,ny+.3,nz)){p.x=nx;p.z=nz;if(inW(nx,ny+.6,nz))p.y=ny}else m.wd=(m.wd||0)+Math.PI*.6;if(!inW(p.x,p.y+.3,p.z))p.y-=dt*2;
    m.mesh.rotation.y=Math.atan2(vx,vz);if(m.legs)m.legs[0].rotation.y=Math.sin(m.wt*6)*.4;
    m.cd-=dt;if(pw&&d<1.6&&Math.abs(p.y-(P.y-1.2))<1.5&&m.cd<=0){m.cd=1.2;this.damage(m.dmg);beep(120,60,.2,"sawtooth",.08)}continue}
   if(m.kind==="boxer"){/* never moves; opens, fires, closes */
    m.wt=(m.wt||0)+dt;const lid=m.mesh.children[0].userData.lid,open=d<20&&(m.wt%4)<1.6;if(lid)lid.rotation.x+=((open?-.9:0)-lid.rotation.x)*Math.min(1,dt*6);m.mesh.rotation.y=Math.atan2(dx,dz);
    m.cd-=dt;if(open&&m.cd<=0&&!this.creative){m.cd=4;this.shard(p.x,p.y+.7,p.z)}fallE(m);continue}
   if(m.kind==="floater"){/* hovers above the ground some way off, turns to face and fires every few seconds */
    const gy=this.top(Math.floor(p.x),Math.floor(p.z))+4.5+Math.sin((m.wt=(m.wt||0)+dt)*1.3)*.4,ty=Math.max(gy,P.y+2);p.y+=(ty-p.y)*Math.min(1,dt*1.5);
    if(d>9&&d<30){const nx=p.x+dx/d*m.spd*dt,nz=p.z+dz/d*m.spd*dt;if(!this.solidAt(nx,p.y+.7,nz)){p.x=nx;p.z=nz}}else if(d<7){p.x-=dx/d*m.spd*dt;p.z-=dz/d*m.spd*dt}
    m.mesh.rotation.y=Math.atan2(dx,dz);if(m.legs)m.legs.forEach((l,i)=>l.rotation.x=Math.sin(m.wt*2+i)*.25);
    m.cd-=dt;if(m.cd<=0&&d<28&&!this.creative){m.cd=3+Math.random()*1.5;this.fireball(p.x,p.y+1.3,p.z)}continue}
   if(m.kind==="boomer"){const near=d<2.8&&Math.abs(p.y-(P.y-1.6))<2.5&&!this.creative;m.fuse=Math.max(0,(m.fuse||0)+(near?dt:-dt*1.5));if(near&&!m.hiss){m.hiss=1;beep(1400,300,.6,"sawtooth",.04)}if(!near)m.hiss=0;
    const f=m.fuse/1.5,fl=f>0&&Math.sin(m.fuse*(10+f*20))>0?.7*f+.25:0;for(const mt of m.mesh.children[0].userData.flash||[]){mt.emissive&&mt.emissive.setScalar(fl)}m.mesh.scale.setScalar(1+f*.18);
    if(m.fuse>=1.5){this.scene.remove(m.mesh);this.mobs.splice(this.mobs.indexOf(m),1);this.explode(Math.floor(p.x),Math.floor(p.y+.5),Math.floor(p.z));this.stat("boom");continue}}
   fallE(m);m.cd-=dt;if(m.kind!=="boomer"&&!calm&&!(m.kind==="hogman"&&!m.angry)&&!(m.kind==="bear"&&!m.angry&&d>=3)&&d<(m.reach||(m.kind==="golem"?1.8:1.3))&&Math.abs(p.y-(P.y-1.6))<(m.dino?3:2)&&m.cd<=0){m.cd=m.kind==="raptor"?.8:1.1;this.damage(m.dmg||(m.kind==="golem"?6:m.kind==="crawler"?3:4));if(m.dino&&m.kind!=="raptor")beep(90,50,.35,"sawtooth",.12);const k=m.kind==="golem"?10:5;P.vy=5;this._kx=dx/d*k;this._kz=dz/d*k}}
  if(this._kx){const nx=P.x+this._kx*dt,nz=P.z+this._kz*dt;if(!this.collide(nx,P.y,P.z))P.x=nx;if(!this.collide(P.x,P.y,nz))P.z=nz;this._kx*=.85;this._kz*=.85;if(Math.abs(this._kx)+Math.abs(this._kz)<.2)this._kx=this._kz=0}
  // rebuild what changed
  let n=0;for(const k of this.dirty){if(n>=1)break;this.dirty.delete(k);if(!this.chunks[k])continue;n++;const[a,b]=k.split(",").map(Number);this.buildChunk(a,b)}if(!n)this.pump(5)
  // camera + hand bob
  const bob=(IN.joyX||IN.joyY)&&P.onGround?Math.sin(performance.now()/110)*.04:0;
  // the title's panorama looks out over the land from above the player (from the player's own eyes it was the inside of a block, flat brown)
  if(this._inTitle&&this.menu&&this._tp){this.camera.position.set(this._tp.x+.5,this._tp.y+(this.camera.aspect<1?9:3.2),this._tp.z+.5);this.camera.rotation.set(this.camera.aspect<1?-.42:-.12,P.yaw+(this._tpa=(this._tpa||0)+dt*.03),0)}else{{const sk=this._shake>0?(this._shake=Math.max(0,this._shake-dt*1.6)):0;this.camera.position.set(P.x+(Math.random()-.5)*sk*.35,P.y+bob-(this._cr?.28:0)+(Math.random()-.5)*sk*.3,P.z+(Math.random()-.5)*sk*.35)};this.camera.rotation.set(P.pitch,P.yaw,0);this.viewCam(P,dt)}
  const sw=Math.sin(Math.min(1,this.swing)*Math.PI),sw2=Math.sin(Math.sqrt(Math.min(1,this.swing))*Math.PI);this._bobT=(this._bobT||0)+dt*((IN.joyX||IN.joyY)?7:0);
  /* the hand keeps to the lower right of any screen shape: upright screens are narrow, so it comes nearer and inward (it was off the edge there) */const cam=this.camera,hz=cam.aspect<1?.5:.62,hw=hz*Math.tan(cam.fov*Math.PI/360)*cam.aspect,hx=Math.min(.31,hw*.45),hy=-Math.min(.3,hz*Math.tan(cam.fov*Math.PI/360)*.5);
  this.hand.scale.setScalar(cam.aspect<1?.72:1);/* hitting what the tool cannot break, the hand jars back and shakes */this._failT=Math.max(0,(this._failT||0)-dt);const fj=this._failT>0?Math.sin(performance.now()*.09)*.025*this._failT/.3:0;this.hand.position.set(hx-sw2*.16+Math.sin(this._bobT)*.015+fj,hy+bob*.5-sw*.1+Math.abs(Math.cos(this._bobT))*.012-Math.abs(fj)*.6,-hz-sw*.06+Math.abs(fj)*2);{const cb=this._cbPose||0;if(this.blocking()&&sw<.05){this.hand.rotation.set(.15,.9,1.1);this.hand.position.x-=.14;this.hand.position.y+=.06}else if(cb===1)this.hand.rotation.set(-sw*.5,-sw2*.6,-sw*.7);else if(cb===2){this.hand.rotation.set(-sw*.25,sw2*.1,0);this.hand.position.z-=sw*.22}else this.hand.rotation.set(-sw*.9,sw2*.45,sw*.35)}
  this.ovT-=dt;if(this.ovT<=0){this.ovT=1;this.drawHud();this.checkGoals();$("hudText").textContent=this.creative?"Creative":""}
  this.saveT+=dt;if(this.saveT>20){this.saveT=0;this.save()}
  this.renderer.render(this.scene,this.camera)},
 /* ---------- save ---------- */
 save(){if(!this.ready||this._noSave)return;try{const key=this.skey();let full=false;
  for(const k of this.cmod){const c=this.cks.get(k);if(!c)continue;const cx=Math.round(k/65536),cz=k-cx*65536;try{localStorage.setItem(key+"|"+cx+","+cz,this.ckPack(c));this.saved.add(k);this.loadedK.add(k)}catch(e){full=true}}
  if(!full)this.cmod.clear();else if(!this._fullT){this._fullT=1;toast("⚠️ "+(typeof tr==="function"?tr("Storage is full: older changes may be lost","Depolama dolu: eski değişiklikler kaybolabilir"):"Storage is full"))}
  const fu=(this.furn||[]).map(f=>({type:f.type,x:f.x,y:f.y,z:f.z,r:f.r||0,wood:f.wood,rg:f.rg,col:f.col,hd:f.hd}));const pl=Object.assign({},this.pl,{sit:null});
  localStorage.setItem(key,JSON.stringify({v:5,seed:this.seed,saved:[...this.saved].map(k=>{const cx=Math.round(k/65536);return cx+","+(k-cx*65536)}),rdone:this.dim==='o'?[]:["0,0"],portal:this.portal||null,inv:this.inv,hot:this.hot,pl,time:this.time,goal:this.goal,adv:this.adv||{},st:this.st||{},cr:this.creative,bp:this.bp||{},stores:this.stores||{},crops:this.crops||[],golems:this.golems,village:this.village||null,villages:this.villages||[],arenas:this.arenas||[],furn:fu,dun:this.dungeons||[],S:this.S,SH:this.SH,fly:this.flying}));
  const W=this.worlds(),me=W.find(w=>w.id===this.wid);if(me){me.t=Date.now();if(me.seed==null)me.seed=this.seed;localStorage.setItem("vxWorlds",JSON.stringify(W))}}catch(e){}},
 skey(){const d=this.dim||"o",b=this.wid?"voxel5w"+this.wid:"voxel4";return d==="o"?b:b+"_"+d},
 load(){this.dropsClear();try{const d=JSON.parse(localStorage.getItem(this.skey())||"null");if(d)this.portal=d.portal||null;if(!d||d.SH!==this.SH)return false;
  this.cks.clear();this.cs.clear();this.saved.clear();this.loadedK.clear();this.rdone.clear();this.pend=null;this.cmod.clear();this._lcx=NaN;
  if(d.v===5){this.seed=d.seed;for(const s of d.saved||[]){const[a,b]=s.split(",").map(Number);this.saved.add(a*65536+b)}
   if(this.dim!=='o'){for(const k of this.saved){const c=this.ckLoad(k);if(c){this.cks.set(k,c);this.cs.set(k,2);this.loadedK.add(k)}}if(!this.cks.size)return false}}
  else{// a world from before the endless one: its 96x96 blocks become the first 36 chunks
   if(d.S!==this.S||!d.w)return false;const s=atob(d.w),S=this.S,v=new Uint8Array(S*S*this.SH);let k=0;for(let i=0;i<s.length;i+=2){const n=s.charCodeAt(i),q=s.charCodeAt(i+1);v.fill(q,k,k+n);k+=n}if(k!==v.length)return false;
   for(let cx=0;cx<6;cx++)for(let cz=0;cz<6;cz++){const c=new Uint16Array(256*this.SH);for(let y=0;y<this.SH;y++)for(let lz=0;lz<16;lz++)for(let lx=0;lx<16;lx++)c[lx|(lz<<4)|(y<<8)]=v[(cx*16+lx)+(cz*16+lz)*S+y*S*S];const K=cx*65536+cz;this.cks.set(K,c);this.cs.set(K,2);this.loadedK.add(K);this.cmod.add(K)}}
  this.village=d.village||null;this.villages=d.villages||(d.village?[d.village]:[]);this.arenas=d.arenas||[];this.flying=!!d.fly;
  this.inv=d.inv||{};this.hot=d.hot||[0,0,0,0,0,0,0,0,0];this.pl=d.pl;this.pl.hurt=1;this.pl.sit=null;this.time=d.time||0;this.goal=d.goal||0;this.adv=d.adv||{};this.st=d.st||{};this.creative=!!d.cr;this.golems=d.golems||0;this.bp=d.bp||{};this.stores=d.stores||{};this.crops=d.crops||[];this.furn=(d.furn||[]).filter(f=>f&&f.type);this.dungeons=d.dun||[];
  if(this.dim==='o'){this.seedInit();for(const f of this.furn)if(f.rg&&!this.saved.has(Math.floor(f.x/16)*65536+Math.floor(f.z/16))&&!this.loadedK.has(Math.floor(f.x/16)*65536+Math.floor(f.z/16)))f._drop=1;this.furn=this.furn.filter(f=>!f._drop)}
  return true}catch(e){return false}},
 /* worlds: each with its own seed and saves; the first is the one from before */
 newWorld(o){o=o||{};const W=this.worlds(),id=Math.max(0,...W.map(w=>w.id))+1,T=(e,t)=>typeof tr==="function"?tr(e,t):e;
  let seed=Math.random()*2147483647|0;const sv=(o.seed||"").trim();if(sv){if(/^-?\d+$/.test(sv))seed=Math.abs(parseInt(sv,10))%2147483647;else{let h=0;for(const ch of sv)h=(h*31+ch.charCodeAt(0))|0;seed=Math.abs(h)%2147483647}}
  W.push({id,name:(o.name||"").trim()||T("New World","Yeni Dünya")+" "+(id+1),seed,gv:4,t:Date.now(),mode:o.mode||"s",diff:o.diff??2,dino:o.dino??1,bonus:o.bonus?1:0,fresh:1});try{localStorage.setItem("vxWorlds",JSON.stringify(W))}catch(e){}this.openWorld(id)},
 /* world options: game mode, difficulty, dinosaurs, bonus chest; applied when a world opens */
 wopt(){const w=this.worlds().find(q=>q.id===this.wid)||{};return{mode:w.mode||"s",diff:w.diff??2,dino:w.dino??1,bonus:w.bonus,fresh:w.fresh}},
 applyWorldOpts(){const o=this.wopt();this.diff=o.diff;this.dinoOn=!!o.dino;this.hardcore=o.mode==="h";
  if(o.fresh&&this.dim==='o'){const W=this.worlds(),me=W.find(q=>q.id===this.wid);if(me){delete me.fresh;try{localStorage.setItem("vxWorlds",JSON.stringify(W))}catch(e){}}
   this.creative=o.mode==="c";if(o.bonus&&this.pl){this.give(4,8);this.give(1,1);this.give(105,4);this.give(110,1);this.give(7,4)}}},
 /* backpacks (Better With Backpacks, GPL): a bag of 9, 18, 27 or 36 kinds of things that keeps them off the hotbar; the best bag carried counts */
 bpSize(){for(const[i,n]of[[473,36],[472,27],[471,18],[470,9]])if(this.creative||(this.inv[i]||0)>0)return this.creative?36:n;return 0},
 renderBp(p,T){const n=this.bpSize();this.bp=this.bp||{};const ks=Object.keys(this.bp).map(Number).filter(k=>this.bp[k]>0),cell=(id,c,a)=>'<div class="it" data-'+a+'="'+id+'" title="'+this.nameOf(id)+'"><img src="'+this.icon3(id)+'"><b>'+(c>1?c:"")+'</b></div>';
  let h='<div class="w"><h3>'+T("Backpack","Sırt çantası")+' · '+ks.length+'/'+n+'<button data-x="1">✕</button></h3><div class="g">';
  for(let i=0;i<n;i++)h+=ks[i]!=null?cell(ks[i],this.bp[ks[i]],"o"):'<div class="it"></div>';
  h+='</div><h3 style="margin-top:8px">'+T("Inventory","Envanter")+'</h3><div class="g">'+Object.keys(this.inv).map(Number).filter(k=>this.inv[k]>0&&!(k>=470&&k<=473)).map(k=>cell(k,this.inv[k],"i")).join("")+'</div></div>';
  p.innerHTML=h;
  p.onclick=e=>{if(e.target.closest("[data-x]")){this.closePanel();return}const o=e.target.closest("[data-o]"),i=e.target.closest("[data-i]");
   if(o){const id=+o.dataset.o;this.give(id,this.bp[id]);delete this.bp[id]}
   else if(i){const id=+i.dataset.i;if(!this.bp[id]&&ks.length>=n){toast(T("Backpack is full","Çanta dolu"));return}const c=this.inv[id];this.take(id,c);this.bp[id]=(this.bp[id]||0)+c;const hi=this.hot.indexOf(id);if(hi>=0&&!this.inv[id])this.hot[hi]=0}
   else return;beep(500,500,.03,"square",.03);this.refreshHand();this.drawHud();this.renderBp(p,T)}},
 /* the title's logo as on the cover: VOXEL CRAFT in cobblestone blocks (the atlas's own tile), a black edge and a dark block shadow; two lines when held upright */
 logoImg(){const up=innerHeight>innerWidth,key=up?"u":"w";this._logo=this._logo||{};if(this._logo[key]&&this._logoA===!!this.atlasCanvas)return this._logo[key];this._logoA=!!this.atlasCanvas;
  const G={V:"XX..XXXX..XXXX..XXXX..XX.XXXX..XXXX...XX..",O:".XXXX.XX..XXXX..XXXX..XXXX..XXXX..XX.XXXX.",X:"XX..XXXX..XX.XXXX...XX...XXXX.XX..XXXX..XX",E:"XXXXXXXX....XX....XXXXX.XX....XX....XXXXXX",L:"XX....XX....XX....XX....XX....XX....XXXXXX",C:".XXXXXXX....XX....XX....XX....XX.....XXXXX",R:"XXXXX.XX..XXXX..XXXXXXX.XX.XX.XX..XXXX..XX",A:".XXXX.XX..XXXX..XXXXXXXXXX..XXXX..XXXX..XX",F:"XXXXXXXX....XX....XXXXX.XX....XX....XX....",T:"XXXXXXXXXXXX..XX....XX....XX....XX....XX.."};
  const lines=up?["VOXEL","CRAFT"]:["VOXEL CRAFT"],c=up?12:9,pad=3,cols=Math.max(...lines.map(l=>l.length*7-1)),rows=lines.length*8-1,W=(cols+pad*2)*c,H=(rows+pad*2)*c;
  const m=document.createElement("canvas");m.width=W;m.height=H;const mx=m.getContext("2d");mx.fillStyle="#fff";
  lines.forEach((l,li)=>{const lw=l.length*7-1,ox=pad+((cols-lw)>>1),oy=pad+li*8;[...l].forEach((ch,i)=>{const g=G[ch];if(!g)return;for(let k=0;k<42;k++)if(g[k]==="X")mx.fillRect((ox+i*7+k%6)*c,(oy+(k/6|0))*c,c,c)})});
  // the stone: the atlas's cobblestone tile (16), one tile over two blocks; drawn grey noise when the atlas is not there yet
  const t=document.createElement("canvas");t.width=t.height=c*2;const tx=t.getContext("2d");tx.imageSmoothingEnabled=false;
  if(this.atlasCanvas)tx.drawImage(this.atlasCanvas,0,16,16,16,0,0,c*2,c*2);else{for(let y=0;y<16;y++)for(let x=0;x<16;x++){const v=95+((x*7+y*13)%5)*18;tx.fillStyle="rgb("+v+","+v+","+v+")";tx.fillRect(x*c/8,y*c/8,c/8,c/8)}}
  const st=document.createElement("canvas");st.width=W;st.height=H;const sx=st.getContext("2d");sx.fillStyle=sx.createPattern(t,"repeat");sx.fillRect(0,0,W,H);sx.globalCompositeOperation="destination-in";sx.drawImage(m,0,0);
  sx.globalCompositeOperation="source-atop";sx.fillStyle="rgba(30,30,30,.22)";sx.fillRect(0,0,W,H);sx.fillStyle="rgba(255,255,255,.10)";sx.fillRect(0,0,W,H*.45);
  const o=document.createElement("canvas");o.width=W;o.height=H;const ox=o.getContext("2d");
  const tint=(col)=>{const q=document.createElement("canvas");q.width=W;q.height=H;const qx=q.getContext("2d");qx.drawImage(m,0,0);qx.globalCompositeOperation="source-in";qx.fillStyle=col;qx.fillRect(0,0,W,H);return q};
  const dark=tint("#2a2a2a"),black=tint("#000");
  for(let k=c*.9;k>=1;k-=1)ox.drawImage(dark,k,k);
  const e=3;for(const[dx,dy]of[[-e,0],[e,0],[0,-e],[0,e],[-e,-e],[e,e],[-e,e],[e,-e]])ox.drawImage(black,dx,dy);
  ox.drawImage(st,0,0);
  const u=o.toDataURL();[m,t,st,o,dark,black].forEach(q=>{q.width=q.height=0});return this._logo[key]=u},
 renderTitle(p,T){const b=(k,t,c)=>'<button class="mb'+(c?" full":"")+'" data-m="'+k+'">'+t+'</button>';
  const sp=[T("Now with dinosaurs!","Artık dinozorlarla!"),T("Infinite!","Sonsuz!"),T("Pixels!","Pikseller!"),T("Made in Pulse!","Pulse'ta yapıldı!"),T("Backpacks!","Sırt çantaları!"),"100% blocks!"];this._spl=this._spl||sp[(Math.random()*sp.length)|0];
  const me=this.worlds().find(q=>q.id===this.wid);
  p.innerHTML='<div class="mm"><div class="lg"><img alt="VoxelCraft" src="'+this.logoImg()+'"><i>'+this._spl+'</i></div><div style="height:22px"></div>'+
   b("play",T("Play","Oyna")+(me?' <small style="opacity:.7">· '+me.name+'</small>':""),1)+b("worlds",T("Singleplayer","Tek Oyunculu"),1)+b("dg","⚔ "+T("Dungeons","Zindanlar"),1)+
   '<div class="r">'+b("set",T("Options...","Ayarlar..."))+b("qt",T("Quit Game","Oyundan Çık"))+'</div></div><div class="ver">VoxelCraft 2.3.6</div>';
  p.onclick=e=>{const k=e.target.closest("[data-m]")?.dataset.m;if(!k)return;beep(600,600,.03,"square",.03);
   if(k==="play"){this._inTitle=false;this.closePanel()}else if(k==="dg"){try{VxDg.open(this)}catch(x){toast&&toast("⚠ "+x.message)}}else if(k==="qt"){this.save();this._inTitle=false;this.closePanel();try{goHub()}catch(x){}}else{this.menu=k;this.renderPanel()}}},
 renderNew(p,T){const o=this._nw=this._nw||{name:"",seed:"",mode:"s",diff:2,dino:1,bonus:0};const b=(k,t)=>'<button class="mb" data-m="'+k+'">'+t+'</button>';
  const MD={s:T("Survival","Hayatta Kalma"),c:T("Creative","Yaratıcı"),h:T("Hardcore","Zorlu")},DF=[T("Peaceful","Barışçıl"),T("Easy","Kolay"),T("Normal","Normal"),T("Hard","Zor")],on=v=>v?T("ON","AÇIK"):T("OFF","KAPALI"),esc=v=>String(v).replace(/[&<>"]/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"})[c]);
  p.innerHTML='<div class="mm"><h2>'+T("Create New World","Yeni Dünya Oluştur")+'</h2>'+
   '<label class="fl">'+T("World Name","Dünya Adı")+'<input data-f="name" maxlength="32" value="'+esc(o.name)+'" placeholder="'+T("New World","Yeni Dünya")+'"></label>'+
   '<label class="fl">'+T("Seed","Tohum")+'<input data-f="seed" maxlength="32" value="'+esc(o.seed)+'" placeholder="'+T("Random","Rastgele")+'"></label>'+
   '<div class="r">'+b("mode",T("Game Mode","Oyun Modu")+": "+MD[o.mode])+b("diff",T("Difficulty","Zorluk")+": "+(o.mode==="h"?DF[3]:DF[o.diff]))+'</div>'+
   '<div class="r">'+b("dino",T("Dinosaurs","Dinozorlar")+": "+on(o.dino))+b("bonus",T("Bonus Chest","Bonus Sandık")+": "+on(o.bonus))+'</div>'+
   '<div class="r">'+b("make",T("Create New World","Yeni Dünya Oluştur"))+b("back",T("Cancel","İptal"))+'</div></div>';
  p.oninput=e=>{const f=e.target.dataset&&e.target.dataset.f;if(f)o[f]=e.target.value};
  p.onclick=e=>{const k=e.target.closest("[data-m]")?.dataset.m;if(!k)return;beep(600,600,.03,"square",.03);
   if(k==="mode")o.mode={s:"c",c:"h",h:"s"}[o.mode];else if(k==="diff"){if(o.mode!=="h")o.diff=(o.diff+1)%4}else if(k==="dino")o.dino=o.dino?0:1;else if(k==="bonus")o.bonus=o.bonus?0:1;
   else if(k==="make"){if(o.mode==="h")o.diff=3;this.newWorld(o);return}else if(k==="back"){this.menu="worlds";this.renderPanel();return}this.renderNew(p,T)}},
 openWorld(id){this._skipT=true;this._inTitle=false;this.save();try{localStorage.setItem("vxWorld",String(id));localStorage.setItem("vxDim","o")}catch(e){}this.closePanel();this.destroy(true);this._noSave=0;this.wid=id;this.dim="o";this.pl=null;this.seed=null;this.N=null;this.init()},
 delWorld(id){const cur=id===this.wid;if(cur)this._noSave=1;const W=this.worlds().filter(w=>w.id!==id),b=id?"voxel5w"+id:"voxel4";try{for(let i=localStorage.length-1;i>=0;i--){const k=localStorage.key(i);if(k===b||k.startsWith(b+"|")||k.startsWith(b+"_"))localStorage.removeItem(k)}if(id===0)localStorage.setItem("vxW0gone","1");localStorage.setItem("vxWorlds",JSON.stringify(W))}catch(e){}if(cur){const R=W.sort((a,c)=>(c.t||0)-(a.t||0));if(R.length)this.openWorld(R[0].id);else this.newWorld({});return true}},
 renderWorlds(p,T){const W=this.worlds().sort((a,b)=>(b.t||0)-(a.t||0)),dt=t=>t?new Date(t).toLocaleDateString():"";
  p.innerHTML='<div class="mm"><h2>'+T("Select World","Dünya Seç")+'</h2><div class="wl">'+W.map(w=>'<div class="r"><button class="mb" data-w="'+w.id+'" style="flex:3;text-align:left;padding:0 12px">'+(w.id===this.wid?"▶ ":"")+w.name+' <small style="opacity:.7">'+dt(w.t)+(w.mode==="c"?" · "+T("Creative","Yaratıcı"):w.mode==="h"?" · "+T("Hardcore","Zorlu"):"")+'</small></button>'+'<button class="mb" data-del="'+w.id+'" style="flex:0 0 48px">✕</button>'+'</div>').join("")+'</div>'+
   '<div class="r">'+'<button class="mb" data-m="newworld">'+T("Create New World","Yeni Dünya Oluştur")+'</button><button class="mb" data-m="menu">'+T("Back","Geri")+'</button></div></div>';
  p.onclick=e=>{const w=e.target.closest("[data-w]"),dl=e.target.closest("[data-del]"),m=e.target.closest("[data-m]");beep(600,600,.03,"square",.03);
   if(dl){const id=+dl.dataset.del;if(this._delA===id){this._delA=null;if(this.delWorld(id))return}else{this._delA=id;dl.textContent="?";return}this.renderWorlds(p,T);return}
   if(w){const id=+w.dataset.w;if(id!==this.wid)this.openWorld(id);else{this._inTitle=false;this.closePanel()}return}
   if(m){if(m.dataset.m==="newworld"){this._nw=null;this.menu="nw";this.renderPanel()}else{this.menu=this._inTitle?"title":"menu";this.renderPanel()}}}},
 destroy(keep){if(this.ready)this.save();this.a=false;this.ready=false;{const v=document.getElementById("vxVig");if(v)v.remove()}
  try{cv3d.style.boxShadow="";if(this.renderer){this.renderer.dispose();if(this.renderer.forceContextLoss)this.renderer.forceContextLoss()}}catch(e){}
  if(!keep){this.pl=null}cv3d.innerHTML="";if(this.hud){this.hud.remove();this.hud=null}document.body.classList.remove("vxon");this.menu=null;$("modOverlay").classList.add("hidden");$("modOverlay").innerHTML=""}
};

var VX_MODERN=[0,1,2,3,4,5,6,7,8,9,10,11,12,13,15,16,17,18,19,20,21,22,23,24,28,29,32,33,34,35,36,37,39,43,44,45,46,48,49,50,51,52,54,55,56,59,60,61,62,64,65,66,67,68,72,73,74,75,76,77,78,79,80,102,105,118,136,137,146,160,161,162,176,192,194,208,209,210,224,225,344,345,346,347,348,349,350,351,352,512,513,514,515,516,517,518,519,520,521,522,523,524,525,526,527,528,529,530,531,532,533,534,535,536,537,538,539,540,541,542,543,544,545,546,547,548,549,550,551,552,553,554,555,556,557,558,559,595,596,599,681,682,683,718],VX_PACK={0:"grass_block_top",1:"stone",2:"dirt",3:"grass_block_side",4:"oak_planks",5:"smooth_stone_slab_side",6:"smooth_stone",7:"bricks",8:"tnt_side",9:"tnt_top",10:"tnt_bottom",11:"cobweb",12:"poppy",13:"dandelion",15:"oak_sapling",16:"cobblestone",17:"bedrock",18:"sand",19:"gravel",20:"oak_log",21:"oak_log_top",22:"iron_block",23:"gold_block",24:"diamond_block",25:"lapis_block",28:"red_mushroom",29:"brown_mushroom",32:"gold_ore",33:"iron_ore",34:"coal_ore",35:"bookshelf",36:"mossy_cobblestone",37:"obsidian",39:"short_grass",43:"crafting_table_top",44:"furnace_front",45:"furnace_side",46:"dispenser_front",48:"sponge",49:"glass",50:"diamond_ore",51:"redstone_ore",52:"oak_leaves",54:"stone_bricks",55:"dead_bush",56:"fern",59:"crafting_table_side",60:"crafting_table_front",61:"furnace_front_on",62:"furnace_top",64:"white_wool",65:"spawner",66:"snow",67:"ice",68:"grass_block_snow",69:"cactus_top",70:"cactus_side",71:"cactus_bottom",72:"clay",73:"sugar_cane",74:"note_block",75:"jukebox_top",76:"lily_pad",77:"mycelium_side",78:"mycelium_top",79:"birch_sapling",80:"torch",81:"netherrack",82:"soul_sand",83:"nether_bricks",84:"nether_quartz_ore",85:"nether_portal",86:"end_stone",87:"end_portal_frame_top",88:"end_portal_frame_side",90:"dragon_egg",102:"pumpkin_top",105:"glowstone",112:"birch_log",113:"birch_log_top",114:"birch_leaves",115:"birch_planks",116:"granite",117:"mycelium_top",118:"pumpkin_side",119:"mycelium_side",120:"red_sand",121:"red_sandstone_top",122:"red_sandstone",123:"packed_ice",124:"prismarine",125:"sea_lantern",126:"terracotta",127:"orange_terracotta",128:"brown_mushroom_block",129:"red_mushroom_block",130:"mushroom_stem",131:"blue_wool",132:"black_wool",135:"amethyst_block",136:"melon_side",137:"melon_top",138:"calcite",139:"tuff",140:"moss_block",141:"copper_ore",144:"cave_vines",145:"copper_block",146:"lime_wool",160:"lapis_ore",161:"brown_wool",162:"yellow_wool",176:"sandstone_top",192:"sandstone",194:"magenta_wool",208:"sandstone_bottom",209:"cyan_wool",210:"orange_wool",224:"nether_bricks",225:"light_gray_wool",344:"cherry_log",345:"cherry_log_top",346:"cherry_leaves",347:"cherry_planks",348:"pink_petals",349:"dark_oak_log",350:"dark_oak_log_top",351:"dark_oak_leaves",352:"dark_oak_planks",353:"tw_grass_top",354:"tw_grass_side",355:"canopy_log",356:"canopy_log_top",357:"canopy_leaves",358:"maze_stone",359:"maze_bricks",360:"towerwood",361:"firefly",362:"mushgloom",363:"tw_portal",364:"tw_portal_frame",365:"fd_cooking_pot_top",366:"fd_stove_top",367:"fd_stove_side",368:"fd_cutting_board",369:"fd_wild_cabbages",370:"fd_wild_tomatoes",371:"fd_wild_onions",372:"fd_wild_rice_top",373:"fd_wild_carrots",374:"fd_wild_potatoes",375:"fd_wild_beetroots",376:"fd_cabbage_crate_side",377:"fd_cabbage_crate_top",378:"fd_tomato_crate_side",379:"fd_tomato_crate_top",380:"fd_onion_crate_side",381:"fd_onion_crate_top",382:"fd_carrot_crate_side",383:"fd_carrot_crate_top",384:"fd_potato_crate_side",385:"fd_potato_crate_top",386:"fd_crate_bottom",387:"fd_rice_bale_top",388:"fd_rice_bale_side",389:"fd_rich_soil",390:"fd_stove_front",391:"fd_pot_side",512:"white_concrete",513:"orange_concrete",514:"magenta_concrete",515:"light_blue_concrete",516:"yellow_concrete",517:"lime_concrete",518:"pink_concrete",519:"gray_concrete",520:"light_gray_concrete",521:"cyan_concrete",522:"purple_concrete",523:"blue_concrete",524:"brown_concrete",525:"green_concrete",526:"red_concrete",527:"black_concrete",528:"white_glazed_terracotta",529:"orange_glazed_terracotta",530:"magenta_glazed_terracotta",531:"light_blue_glazed_terracotta",532:"yellow_glazed_terracotta",533:"lime_glazed_terracotta",534:"pink_glazed_terracotta",535:"gray_glazed_terracotta",536:"light_gray_glazed_terracotta",537:"cyan_glazed_terracotta",538:"purple_glazed_terracotta",539:"blue_glazed_terracotta",540:"brown_glazed_terracotta",541:"green_glazed_terracotta",542:"red_glazed_terracotta",543:"black_glazed_terracotta",544:"white_stained_glass",545:"orange_stained_glass",546:"magenta_stained_glass",547:"light_blue_stained_glass",548:"yellow_stained_glass",549:"lime_stained_glass",550:"pink_stained_glass",551:"gray_stained_glass",552:"light_gray_stained_glass",553:"cyan_stained_glass",554:"purple_stained_glass",555:"blue_stained_glass",556:"brown_stained_glass",557:"green_stained_glass",558:"red_stained_glass",559:"black_stained_glass",560:"red_glowstone",561:"orange_glowstone",562:"yellow_glowstone",563:"lime_glowstone",564:"cyan_glowstone",565:"blue_glowstone",566:"purple_glowstone",567:"pink_glowstone",568:"blue_coral",569:"cyan_coral",570:"green_coral",571:"pink_coral",572:"purple_coral",573:"red_coral",574:"yellow_coral",575:"sea_grass",576:"light_bulb",577:"carved_obsidian",578:"runic_stone",579:"chiseled_runic_stone",580:"runic_pillar",581:"tower_chest",582:"tower_chest",584:"silver_block",585:"silver_bricks",586:"steel_bricks",587:"lazurite",588:"lazurite_bricks",589:"carved_lazurite",590:"polished_marble",591:"polished_marble",592:"carved_marble",593:"peridot",594:"peridot_bricks",595:"quartz_bricks",596:"mud_bricks",597:"bone_block",598:"bone_block",599:"slime_block",600:"sugar_block",601:"leather_block",602:"thatch",603:"thatch",604:"tatami",605:"crate",606:"red_crate",607:"blue_crate",608:"green_crate",609:"yellow_crate",610:"maple_log",611:"maple_log",612:"maple_leaves",613:"jacaranda_log",614:"jacaranda_log",615:"jacaranda_leaves",616:"mossy_oak_leaves",617:"silver_lantern",618:"silver_chandelier",619:"silver_candelabra",621:"carved_skull",622:"carved_skull",623:"carved_skull",624:"pumice",625:"iron_girder",626:"quartz_glass",627:"obsidian_glass",628:"honey_block",629:"beehive",630:"beehive",632:"apple_pie",633:"apple_pie",634:"apple_pie",635:"chocolate_cake",636:"chocolate_cake",637:"chocolate_cake",638:"pizza",639:"pizza",640:"pizza",641:"watermelon",642:"watermelon",643:"watermelon",644:"berry_bush",645:"cupboard",646:"cupboard",647:"cupboard",648:"white_paper_wall",649:"red_paper_wall",650:"blue_paper_wall",651:"green_paper_wall",652:"white_crate",653:"orange_crate",654:"magenta_crate",655:"light_blue_crate",656:"lime_crate",657:"pink_crate",658:"gray_crate",659:"light_gray_crate",660:"cyan_crate",661:"purple_crate",662:"brown_crate",663:"black_crate",664:"rough_dirt",665:"brimstone",666:"scorched_stone",667:"scorched_stone",668:"scorched_stone",669:"soul_slate",670:"netherrack_bricks",671:"cobbled_lazurite",672:"cobbled_peridot",673:"polished_lazurite",674:"polished_lazurite",675:"polished_peridot",676:"polished_peridot",677:"slate_pillar",678:"slate_pillar",679:"flint_block",680:"sulphur_block",681:"raw_copper_block",682:"raw_iron_block",683:"raw_gold_block",684:"gray_mushroom_block",685:"cloth_block",686:"baked_clay",687:"clay_bricks",688:"copper_mesh",689:"copper_pipe",690:"box",691:"moss",692:"cyan_flower",693:"light_gray_flower",694:"lime_flower",695:"magenta_flower",696:"gray_mushroom",697:"maple_sapling",698:"jacaranda_sapling",699:"silver_vase",700:"silver_wind_chimes",701:"soulwax_candle",702:"steel_door",703:"steel_door",704:"copper_door",705:"copper_door",706:"marble_door",707:"marble_door",708:"granite_door",709:"granite_door",710:"slate_door",711:"slate_door",712:"obsidian_glass_door",713:"obsidian_glass_door",714:"basalt_door",715:"basalt_door",716:"silver_door",717:"silver_door",718:"farmland",719:"wheat",720:"wheat",721:"wheat",722:"wheat",723:"carrots",724:"carrots",725:"carrots",726:"potatoes",727:"potatoes",728:"potatoes",729:"tomatoes",730:"tomatoes",731:"tomatoes"},VX_TINT={"grass_block_top":"#7cbd6b","short_grass":"#7cbd6b","fern":"#7cbd6b","oak_leaves":"#59ae30","spruce_leaves":"#619961","birch_leaves":"#80a755","jungle_leaves":"#59ae30","dark_oak_leaves":"#59ae30","acacia_leaves":"#59ae30","lily_pad":"#208030","vine":"#59ae30"};

/* ============ VOXELCRAFT MODS: machines (rotation and energy), magic, storage cells, the smeltery, redstone, fishing, enchanting, the Ender Dragon, Dungeons and many more creatures ============
   Art: the Tinkers' Construct style tiles and ingots come from Tinkers' Construct (MIT licence, (c) SlimeKnights; see CREDITS.txt).
   Create, IndustrialCraft 2, Thaumcraft and Applied Energistics 2 do not allow their art to be reused here, so every other sprite was drawn new for this game. */
(function(V){
const T=(e,t)=>typeof tr==="function"?tr(e,t):e,NOW=()=>performance.now();
const KEY=(x,y,z)=>x+","+y+","+z,N6=[[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]],N4=[[1,0],[-1,0],[0,1],[0,-1]];

/* ---------- blocks ---------- */
Object.assign(V.B,{
 1300:{n:"Andesite casing",t:[393],h:2,tier:1},1301:{n:"Shaft",t:[412],h:1},1302:{n:"Cogwheel",t:[392],h:1},1303:{n:"Water wheel",t:[393,394,393],h:1.5},
 1304:{n:"Hand crank",t:[395,393,393],h:1},1305:{n:"Millstone",t:[396,397,397],h:2,tier:1},1306:{n:"Encased fan",t:[398,393,393],h:2},
 1307:{n:"Mechanical belt",t:[399,403,403],h:1},1308:{n:"Mechanical belt",t:[400,403,403],h:1,drop:1307},1309:{n:"Mechanical belt",t:[401,403,403],h:1,drop:1307},1310:{n:"Mechanical belt",t:[402,403,403],h:1,drop:1307},
 1311:{n:"Generator",t:[405],front:404,h:3,tier:1},1312:{n:"Solar panel",t:[406,405,405],h:3,tier:1},1313:{n:"BatBox",t:[407],h:2},1314:{n:"Macerator",t:[405],front:408,h:3,tier:1},
 1315:{n:"Electric furnace",t:[405],front:409,h:3,tier:1},1316:{n:"Copper cable",t:[411],h:.5},
 1320:{n:"Vis crystal",t:[413],h:1,cross:1,light:1,drop:1404},1321:{n:"Greatwood log",t:[415,414,415],h:2},1322:{n:"Greatwood planks",t:[416],h:2},
 1323:{n:"Silverwood log",t:[418,417,418],h:2},1324:{n:"Silverwood leaves",t:[419],h:.2,cut:1,drop:0},1325:{n:"Arcane stone",t:[420],h:2,tier:1},1326:{n:"Arcane bricks",t:[421],h:2,tier:1},
 1327:{n:"Arcane workbench",t:[422,423,423],h:2.5},1328:{n:"Crucible",t:[425,424,424],h:3,tier:1},1329:{n:"Thaumium block",t:[426],h:4,tier:2},
 1330:{n:"ME controller",t:[427],h:3,tier:1,light:1},1331:{n:"ME drive",t:[430],front:428,h:3,tier:1},1332:{n:"ME terminal",t:[430],front:429,h:3,tier:1},1333:{n:"ME cable",t:[431],h:.5},
 1334:{n:"Certus quartz ore",t:[432],h:3,tier:2,drop:1420},1335:{n:"Sky stone",t:[430],h:4,tier:2},
 1340:{n:"Seared bricks",t:[464],h:3,tier:1},1341:{n:"Smeltery controller",t:[466,464,464],front:465,h:3,tier:1},1343:{n:"Cobalt ore",t:[467],h:4,tier:4},1344:{n:"Ardite ore",t:[468],h:4,tier:4},
 1345:{n:"Cobalt block",t:[469],h:4,tier:2},1346:{n:"Ardite block",t:[470],h:4,tier:2},1347:{n:"Manyullyn block",t:[471],h:5,tier:3},1348:{n:"Crafting station",t:[473,474,474],h:2.5,craft:1},
 1350:{n:"Campfire",t:[433],h:1,cross:1,light:1},1351:{n:"Enchanting table",t:[434,435,436],h:5,tier:1},1352:{n:"Redstone dust",t:[437],h:0,cross:1,rail:1},
 1353:{n:"Redstone ore",t:[51],h:3,tier:2,drop:1352},1355:{n:"Redstone lamp",t:[441],h:.5},1356:{n:"Redstone lamp",t:[442],h:.5,light:1,drop:1355},
 1357:{n:"Piston",t:[444,443,445],h:1.5},1358:{n:"Piston head",t:[444],h:.5,drop:0},1360:{n:"Lever",t:[438],h:.3,cross:1},1361:{n:"Lever",t:[439],h:.3,cross:1,drop:1360},
 1362:{n:"Redstone torch",t:[440],h:0,cross:1,light:1},1363:{n:"Redstone block",t:[446],h:3,tier:1},1364:{n:"Pressure plate",t:[447],h:.5,cross:1,rail:1},
 1365:{n:"Lavender",t:[449],h:0,cross:1},1366:{n:"Hydrangea",t:[450],h:0,cross:1},1367:{n:"Poppies",t:[451],h:0,cross:1},1368:{n:"Red tulip",t:[452],h:0,cross:1},
 1369:{n:"Orange tulip",t:[453],h:0,cross:1},1370:{n:"White tulip",t:[454],h:0,cross:1},1371:{n:"Pink tulip",t:[455],h:0,cross:1},1372:{n:"Cornflower",t:[456],h:0,cross:1},
 1373:{n:"Allium",t:[457],h:0,cross:1},1374:{n:"Lily of the valley",t:[458],h:0,cross:1},1375:{n:"Sunflower",t:[459],h:0,cross:1},1376:{n:"Peony",t:[460],h:0,cross:1},
 1377:{n:"Dry tall grass",t:[461],h:0,cross:1,drop:0},1378:{n:"Fern",t:[463],h:0,cross:1,drop:0},1379:{n:"Flowering bush",t:[462],h:.2,cut:1},
 1380:{n:"Dungeon floor",t:[476],h:2,tier:1},1381:{n:"Dungeon wall",t:[477],h:2.5,tier:1},1382:{n:"Dungeon gate",t:[89],h:-1,cross:1,portal:"d",light:1}
});
const HIDE={1308:1,1309:1,1310:1,1356:1,1358:1,1361:1};
/* ---------- items ---------- */
Object.assign(V.I,{1400:"Thaumometer",1401:"Fire wand",1402:"Frost wand",1403:"Eye of ender",1404:"Vis shard",1405:"Thaumonomicon",1406:"Cobalt ingot",1407:"Ardite ingot",1408:"Manyullyn ingot",
 1409:"Thaumium ingot",1410:"Iron hammer",1411:"Cobalt hammer",1412:"Manyullyn hammer",1413:"Lumber axe",1414:"Excavator",1415:"Broadsword",1416:"Cleaver",1417:"1k storage cell",1418:"4k storage cell",
 1419:"16k storage cell",1420:"Certus quartz",1421:"Fluix crystal",1422:"Iron dust",1423:"Gold dust",1427:"Iron plate",1428:"Andesite alloy",1430:"Fishing rod",1431:"Raw salmon",1432:"Pufferfish",
 1433:"Tropical fish",1434:"Cooked salmon",1435:"Sea pearl",1437:"Dragon scale",1438:"Dragon sword",1439:"Emerald",1440:"Bone",1441:"Lightning rod",1442:"Totem of regeneration",1443:"Death cap mushroom"});
Object.assign(V.ITEMT,{1400:126,1401:127,1402:128,1403:129,1404:130,1405:131,1406:132,1407:133,1408:134,1409:135,1410:136,1411:137,1412:138,1413:139,1414:140,1415:141,1416:142,1417:143,1418:144,
 1419:145,1420:146,1421:147,1422:148,1423:149,1427:150,1428:151,1430:152,1431:153,1432:154,1433:155,1434:156,1435:157,1437:158,1438:159,1439:160,1440:161,1441:162,1442:163,1443:164});
Object.assign(V.TRN,{1300:"Andezit kasa",1301:"Mil",1302:"Dişli",1303:"Su çarkı",1304:"El krankı",1305:"Değirmen taşı",1306:"Kapalı fan",1307:"Mekanik bant",1308:"Mekanik bant",1309:"Mekanik bant",1310:"Mekanik bant",
 1311:"Jeneratör",1312:"Güneş paneli",1313:"Pil kutusu",1314:"Öğütücü",1315:"Elektrikli fırın",1316:"Bakır kablo",1320:"Vis kristali",1321:"Büyükağaç kütüğü",1322:"Büyükağaç tahtası",1323:"Gümüşağaç kütüğü",
 1324:"Gümüşağaç yaprağı",1325:"Gizemli taş",1326:"Gizemli tuğla",1327:"Gizemli tezgâh",1328:"Pota",1329:"Taumiyum blok",1330:"ME denetleyici",1331:"ME sürücü",1332:"ME terminal",1333:"ME kablo",
 1334:"Sertus kuvars cevheri",1335:"Gök taşı",1340:"Pişmiş tuğla",1341:"Eritme fırını denetleyici",1343:"Kobalt cevheri",1344:"Ardit cevheri",1345:"Kobalt blok",1346:"Ardit blok",1347:"Manyullin blok",
 1348:"Üretim istasyonu",1350:"Kamp ateşi",1351:"Büyü masası",1352:"Kızıltaş tozu",1353:"Kızıltaş cevheri",1355:"Kızıltaş lambası",1356:"Kızıltaş lambası",1357:"Piston",1358:"Piston başı",1360:"Şalter",
 1361:"Şalter",1362:"Kızıltaş meşalesi",1363:"Kızıltaş blok",1364:"Basınç plakası",1365:"Lavanta",1366:"Ortanca",1367:"Gelincikler",1368:"Kırmızı lale",1369:"Turuncu lale",1370:"Beyaz lale",1371:"Pembe lale",
 1372:"Peygamber çiçeği",1373:"Süs soğanı",1374:"İnci çiçeği",1375:"Ayçiçeği",1376:"Şakayık",1377:"Kuru uzun ot",1378:"Eğrelti otu",1379:"Çiçekli çalı",1380:"Zindan zemini",1381:"Zindan duvarı",1382:"Zindan kapısı",
 1400:"Taumometre",1401:"Ateş asası",1402:"Buz asası",1403:"Ender gözü",1404:"Vis parçası",1405:"Taumonomikon",1406:"Kobalt külçe",1407:"Ardit külçe",1408:"Manyullin külçe",1409:"Taumiyum külçe",1410:"Demir çekiç",
 1411:"Kobalt çekiç",1412:"Manyullin çekiç",1413:"Oduncu baltası",1414:"Kazıcı",1415:"Geniş kılıç",1416:"Satır",1417:"1k depolama hücresi",1418:"4k depolama hücresi",1419:"16k depolama hücresi",1420:"Sertus kuvars",
 1421:"Fluix kristali",1422:"Demir tozu",1423:"Altın tozu",1427:"Demir levha",1428:"Andezit alaşımı",1430:"Olta",1431:"Çiğ somon",1432:"Balon balığı",1433:"Tropik balık",1434:"Pişmiş somon",1435:"Deniz incisi",
 1437:"Ejderha pulu",1438:"Ejderha kılıcı",1439:"Zümrüt",1440:"Kemik",1441:"Yıldırım çubuğu",1442:"Yenilenme tılsımı",1443:"Ölüm mantarı"});
Object.assign(V.USE,{1431:{f:2,ps:.2,pt:3},1432:{f:1,ps:1,pt:8},1433:{f:1},1434:{f:7}});
Object.assign(V.FOOD,{1431:8,1432:4,1433:4,1434:28});
/* ---------- recipes (21 crafting table, 22 furnace, 1327 arcane workbench, 1341 smeltery) ---------- */
V.RECIPES.push(
 {o:1428,n:2,i:{12:2,102:1},at:21},{o:1300,n:2,i:{6:4,1428:1},at:21},{o:1301,n:4,i:{1428:1},at:21},{o:1302,n:2,i:{1301:1,6:1},at:21},{o:1303,i:{1302:1,6:4},at:21},{o:1304,i:{1302:1,6:2},at:21},
 {o:1305,i:{1302:1,1300:1,3:3},at:21},{o:1306,i:{1300:1,1301:1,102:2},at:21},{o:1307,n:4,i:{1301:1,47:3},at:21},
 {o:1427,i:{102:1},at:21},{o:1316,n:6,i:{1427:1,47:1},at:21},{o:1311,i:{1427:3,22:1},at:21},{o:1312,i:{19:3,1427:2,1311:1},at:21},{o:1313,i:{1427:2,6:4,1352:3},at:21},
 {o:1314,i:{1427:4,104:1,12:3},at:21},{o:1315,i:{1427:4,22:1,1352:2},at:21},
 {o:1322,n:4,i:{1321:1}},{o:6,n:4,i:{1323:1}},{o:1327,i:{21:1,1404:2},at:21},{o:1325,n:4,i:{3:4,1404:1},at:1327},{o:1326,n:4,i:{1325:4},at:1327},{o:1328,i:{102:7},at:21},
 {o:1400,i:{103:2,19:1,1404:2},at:1327},{o:1401,i:{1321:1,103:2,1404:4},at:1327},{o:1402,i:{1323:1,103:2,1404:4},at:1327},{o:1405,i:{6:3,1404:1},at:1327},{o:1329,i:{1409:9},at:21},{o:1409,n:9,i:{1329:1}},
 {o:1421,n:2,i:{1420:2,1352:1},at:21},{o:1330,i:{1421:2,1427:4},at:21},{o:1331,i:{1427:4,1421:2,1333:1},at:21},{o:1332,i:{19:1,1421:1,1427:2},at:21},{o:1333,n:8,i:{1421:1,47:2},at:21},{o:1335,n:4,i:{3:4,25:1},at:21},
 {o:1417,i:{1420:3,1352:2,1427:1},at:21},{o:1418,i:{1417:3,1421:2},at:21},{o:1419,i:{1418:3,1421:4},at:21},
 {o:1340,n:2,i:{12:1,14:1,fuel:1},at:22},{o:1341,i:{1340:8,22:1},at:21},{o:1348,i:{21:1,4:1}},{o:1406,i:{1343:1,fuel:1},at:1341},{o:1407,i:{1344:1,fuel:1},at:1341},{o:1408,i:{1406:1,1407:1,fuel:1},at:1341},
 {o:1345,i:{1406:9},at:21},{o:1346,i:{1407:9},at:21},{o:1347,i:{1408:9},at:21},{o:1406,n:9,i:{1345:1}},{o:1407,n:9,i:{1346:1}},{o:1408,n:9,i:{1347:1}},
 {o:1410,i:{102:6,100:2},at:21},{o:1411,i:{1406:6,100:2},at:21},{o:1412,i:{1408:6,100:2},at:21},{o:1413,i:{102:4,1406:1,100:2},at:21},{o:1414,i:{102:3,1406:1,100:2},at:21},
 {o:1415,i:{1406:2,1407:1,100:1},at:21},{o:1416,i:{1408:3,100:2},at:21},
 {o:1350,i:{100:3,4:3,101:1}},{o:1351,i:{25:4,104:2,23:1},at:21},{o:1355,i:{1352:4,43:1},at:21},{o:1357,i:{6:3,12:4,102:1,1352:1},at:21},{o:1360,i:{100:1,12:1}},{o:1362,i:{100:1,1352:1}},
 {o:1363,i:{1352:9},at:21},{o:1352,n:9,i:{1363:1}},{o:1364,i:{3:2}},{o:1430,i:{100:3,47:1}},{o:1403,i:{139:1,140:1}},{o:1438,i:{1437:4,104:2,100:1},at:21},
 {o:1441,i:{1439:5,102:1},at:21},{o:1442,i:{1439:5,103:2},at:21},{o:1443,i:{1439:3,1404:1},at:21},
 {o:1434,i:{1431:1,fuel:1},at:22},{o:102,i:{1422:1,fuel:1},at:22},{o:103,i:{1423:1,fuel:1},at:22},{o:1380,n:4,i:{36:4},at:21},{o:1381,n:4,i:{12:2,36:2},at:21});

/* ---------- groups ---------- */
const KIN={1300:1,1301:1,1302:1,1303:1,1304:1,1305:1,1306:1,1307:1,1308:1,1309:1,1310:1},ELEC={1311:1,1312:1,1313:1,1314:1,1315:1,1316:1},ME={1330:1,1331:1,1332:1,1333:1};
const SCAN=Object.assign({1350:1,1352:1,1355:1,1356:1,1357:1,1360:1,1361:1,1362:1,1363:1,1364:1},KIN,ELEC);
const BELT={1307:[0,-1],1308:[1,0],1309:[0,1],1310:[-1,0]},CELL={1417:64,1418:256,1419:1024};
const GRIND={16:[1422,2],17:[1423,2],12:[14,1],14:[9,1],3:[12,1],1334:[1420,2],1353:[1352,5],4:[6,6]};
const CRUC={102:[1409,1,3],12:[3,1,1],3:[25,1,4],101:[104,1,24],2:[1,1,1],9:[19,1,1],106:[1404,1,6],47:[1404,1,8]};
const TOOLD={1410:6,1411:7,1412:9,1413:5,1414:3,1415:9,1416:11,1438:16},TOOLT={1410:3,1411:4,1412:5,1413:3,1414:3};
const ENCH={s:["Sharpness","Keskinlik"],e:["Efficiency","Verimlilik"],f:["Fortune","Servet"]};

/* ---------- creatures ---------- */
const MS={
 stray:{hp:12,h:2,r:.6,spd:2,dmg:2,rng:"arrow",burn:1},bogged:{hp:10,h:2,r:.6,spd:2,dmg:2,rng:"arrow",burn:1},wither_sk:{hp:24,h:2.5,r:.7,spd:2.6,dmg:6,wither:1},
 husk:{hp:14,h:2,r:.6,spd:2.1,dmg:3},drowned:{hp:14,h:2,r:.6,spd:2,dmg:3},witch:{hp:16,h:2.3,r:.6,spd:1.8,dmg:0,rng:"potion"},
 pillager:{hp:14,h:2,r:.6,spd:2.2,dmg:3,rng:"bolt"},vindicator:{hp:18,h:2,r:.6,spd:2.9,dmg:6},evoker:{hp:16,h:2,r:.6,spd:1.9,dmg:0,rng:"fangs"},
 enderman:{hp:30,h:2.9,r:.6,spd:3.4,dmg:6,neutral:1},blaze:{hp:16,h:1.8,r:.7,spd:2,dmg:0,rng:"fire",fly:1},phantom:{hp:12,h:.6,r:1.2,spd:5,dmg:4,fly:1},
 silverfish:{hp:6,h:.4,r:.5,spd:3.4,dmg:1},ravager:{hp:60,h:2.2,r:1.4,spd:2.4,dmg:10,reach:2.4},
 trike:{hp:30,h:2.2,r:1.4,spd:2,dmg:7,neutral:1,reach:2.4},stego:{hp:34,h:2.6,r:1.5,spd:1.7,dmg:7,neutral:1,reach:2.4},brachio:{hp:60,h:5,r:2,spd:1.4,dmg:9,neutral:1,reach:3},
 ankylo:{hp:36,h:1.6,r:1.3,spd:1.6,dmg:8,neutral:1,reach:2.2},ptero:{hp:12,h:1,r:1.4,spd:5,dmg:3,fly:1,neutral:1},
 drake:{hp:90,h:2,r:2.2,spd:6,dmg:7,fly:1,boss:1},dragon:{hp:240,h:3,r:3.8,spd:9,dmg:10,fly:1,boss:1},crystal:{hp:1,h:1.6,r:.9,spd:0},ghast:{hp:20,h:4,r:2,spd:1.6,dmg:0,rng:"fire",fly:1},piglin:{hp:16,h:2,r:.6,spd:2.6,dmg:4,neutral:1}};
const MN={stray:["Stray","Buz iskeleti"],bogged:["Bogged","Bataklık iskeleti"],wither_sk:["Wither skeleton","Wither iskeleti"],husk:["Husk","Kuru zombi"],drowned:["Drowned","Boğulmuş"],
 witch:["Witch","Cadı"],pillager:["Pillager","Yağmacı"],vindicator:["Vindicator","İntikamcı"],evoker:["Evoker","Çağırıcı"],enderman:["Enderman","Enderman"],blaze:["Blaze","Alaz"],
 phantom:["Phantom","Hayalet"],silverfish:["Silverfish","Gümüşbalığı"],ravager:["Ravager","Yıkıcı"],trike:["Triceratops","Triseratops"],stego:["Stegosaurus","Stegozor"],
 brachio:["Brachiosaurus","Brakiyozor"],ankylo:["Ankylosaurus","Ankilozor"],ptero:["Pteranodon","Pteranodon"],drake:["Fire Drake","Ateş Ejderi"],dragon:["Ender Dragon","Ender Ejderhası"],crystal:["End crystal","End kristali"],ghast:["Ghast","Hayalet bulut"],piglin:["Piglin","Piglin"]};
const mname=k=>MN[k]?T(MN[k][0],MN[k][1]):k;

/* ---------- saved state for this world ---------- */
V.mg=function(){const k="vxModG"+(this.wid||"");if(!this._mg||this._mgk!==k){this._mgk=k;let g=null;try{g=JSON.parse(localStorage.getItem(k)||"null")}catch(e){g=null}
  this._mg=Object.assign({ench:{},me:{},sh:[],dBest:0,st:{},mini:1,dragonDead:0},g||{})}return this._mg};
V.mgSave=function(){if(!this._mg)return;try{localStorage.setItem(this._mgk,JSON.stringify(this._mg))}catch(e){}};
V.mst=function(x,y,z){const G=this.mg(),k=(this.dim||"o")+":"+KEY(x,y,z);return G.st[k]||(G.st[k]={})};
V.mstDel=function(x,y,z){const G=this.mg();delete G.st[(this.dim||"o")+":"+KEY(x,y,z)]};

/* ---------- wrapped engine methods ---------- */
const W=(name,fn)=>{const o=V[name];V[name]=function(...a){return fn.call(this,o,a)}};
W("set",function(o,a){const v=a[3];if(v===1307&&this.ready&&!this._gm&&this.pl){const fx=-Math.sin(this.pl.yaw),fz=-Math.cos(this.pl.yaw);a[3]=Math.abs(fx)>Math.abs(fz)?(fx>0?1308:1310):(fz>0?1309:1307)}return o.apply(this,a)});
W("near",function(o,a){const r=o.apply(this,a);const px=Math.floor(this.pl.x),py=Math.floor(this.pl.y),pz=Math.floor(this.pl.z);
  for(let x=-3;x<=3;x++)for(let y=-3;y<=2;y++)for(let z=-3;z<=3;z++){const t=this.get(px+x,py+y,pz+z);if(t===1327||t===1341)r[t]=1;if(t===1341){r[22]=1}}return r});
W("pickTier",function(o,a){const h=this.held();return TOOLT[h]||o.apply(this,a)});
W("swordDmg",function(o,a){const h=this.held();let d=TOOLD[h]!=null?TOOLD[h]:o.apply(this,a);const e=this.mg().ench[h];if(e&&e.s)d+=e.s*1.5;if((this._strT||0)>NOW())d*=1.6;return d});
W("nameOf",function(o,a){let n=o.apply(this,a);const e=this._mg&&this._mg.ench[a[0]];if(e){const L=["","I","II","III"];for(const k in e)if(e[k])n+=" · "+T(ENCH[k][0],ENCH[k][1])+" "+L[e[k]]}return n});
W("start",function(o,a){const r=o.apply(this,a);try{if(this.ready)this.modStart()}catch(e){console.warn("mods start",e)}return r});
W("update",function(o,a){const r=o.apply(this,a);try{if(this.ready&&this.pl&&!this._inTitle)this.modTick(a[0])}catch(e){if(!this._mErr){this._mErr=1;console.warn("mods tick",e)}}return r});
W("save",function(o,a){const r=o.apply(this,a);this.mgSave();return r});
W("dimLook",function(o,a){const r=o.apply(this,a);if(this.dim==='d')this.scene.fog=new THREE.Fog(0x2a2438,26,70);return r});
W("spawnMob",function(o,a){if(Math.random()<.5&&this.modSpawn())return;return o.apply(this,a)});
W("spawnDino",function(o,a){if(Math.random()<.55&&this.modHerd())return;return o.apply(this,a)});
W("respawn",function(o,a){const r=o.apply(this,a);if(this.dim==='d'&&this._wave)this.waveFail();return r});
W("renderMenu",function(o,a){const r=o.apply(this,a),p=a[0],m=p.querySelector(".mm");
  if(m&&!m.querySelector('[data-m="mods"]')){const w=p.querySelector('[data-m="worlds"]'),b=document.createElement("button");b.className="mb full";b.dataset.m="mods";b.textContent="🧪 Mods · "+T("Dungeons","Zindanlar");if(w)m.insertBefore(b,w);else m.appendChild(b)}return r});
W("_renderPanel",function(o,a){if(this.menu==="mods"||this.menu==="modme"||this.menu==="modench"||this.menu==="modguide"){const p=this.hud.querySelector("#vxPanel");p.classList.remove("ttl","menu");this.hud.classList.remove("ttl");p.onclick=null;p.oninput=null;this.modPanel(p);return}return o.apply(this,a)});

/* ---------- start ---------- */
V.modStart=function(){const G=this.mg();this._spin=new Map();this._mp=[];this._ep=[];this._fangs=[];this._bob=null;this._mBoss=null;this._scanT=0;this._L={};this._kin=new Set();this._epw=new Set();this._rsDoor=this._rsDoor||new Set();this._pist=new Set();
  this._miniT=0;this._wave=null;{const w=this.hud&&this.hud.querySelector("#vxWave");if(w)w.remove()}this.dungeonBtns(false);
  const d=this.dim||"o";
  if(d==="d"){if(localStorage.getItem("vxDPrevView")==null){localStorage.setItem("vxDPrevView",String(this.viewMode()));localStorage.setItem("vxDPrevCr",this.creative?"1":"0")}
   this.creative=false;this.flying=false;this.setView(3);this._wave={n:0,st:"rest",t:7,list:[]};
   if(!this.hot.some(id=>id&&/sword|cleaver|hammer/i.test(this.I[id]||""))){this.give(1415,1);this.give(106,8);this.give(1441,1);this.give(1442,1)}
   this.dungeonBtns(true);toast("⚔️ "+T("Dungeons: hold out against the waves","Zindanlar: dalgalara dayan"));this.drawHud()}
  else if(localStorage.getItem("vxDPrevView")!=null){const v=+localStorage.getItem("vxDPrevView")||0,c=localStorage.getItem("vxDPrevCr")==="1";localStorage.removeItem("vxDPrevView");localStorage.removeItem("vxDPrevCr");this.setView(v);this.creative=c;this.drawHud()}
  if(d==="e"&&!G.dragonDead)this.endFight()};

/* ---------- the Dungeons world: a walled arena of dungeon stone with pillars, cover, gardens and a gate home ---------- */
V.genDungeon=function(){const S=this.S,N=this.genBase(),c=S/2,Y=16;
  for(let x=0;x<S;x++)for(let z=0;z<S;z++){const d=Math.hypot(x-c,z-c);for(let y=1;y<Y;y++)this.set(x,y,z,3);this.set(x,0,z,13);
   const n=N(x*.09,z*.09);if(d<40){this.set(x,Y,z,n>.35?1:n<-.45?32:1380);if(n>.42&&Math.random()<.35)this.set(x,Y+1,z,1365+(Math.abs(Math.floor(n*97))%12))}
   else{const hw=d<44?6:3;for(let y=Y;y<=Y+hw;y++)this.set(x,y,z,Math.random()<.18?32:1381);if(d<44&&(Math.floor(Math.atan2(z-c,x-c)*12)&1))this.set(x,Y+hw+1,z,1381)}}
  for(let k=0;k<8;k++){const a=k/8*Math.PI*2,px=Math.round(c+Math.cos(a)*25),pz=Math.round(c+Math.sin(a)*25);for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++)for(let y=Y+1;y<=Y+5;y++)this.set(px+i,y,pz+j,(i||j)&&y===Y+1?36:1381);this.set(px,Y+6,pz,1215)}
  for(let k=0;k<16;k++){const a=Math.random()*6.28,r=9+Math.random()*24,x=Math.round(c+Math.cos(a)*r),z=Math.round(c+Math.sin(a)*r),L=randi(3,5),ax=Math.random()<.5,h=randi(1,2);
   for(let i=0;i<L;i++)for(let y=Y+1;y<=Y+h;y++)this.set(x+(ax?i:0),y,z+(ax?0:i),Math.random()<.3?32:1381)}
  for(let k=0;k<6;k++){const a=Math.random()*6.28,r=14+Math.random()*20,x=Math.round(c+Math.cos(a)*r),z=Math.round(c+Math.sin(a)*r);
   for(let y=Y+1;y<=Y+4;y++)this.set(x,y,z,4);for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++)for(let y=Y+4;y<=Y+6;y++)if(i*i+j*j+(y-Y-5)*(y-Y-5)<6&&!this.get(x+i,y,z+j))this.set(x+i,y,z+j,y===Y+4&&!i&&!j?4:5)}
  for(let i=-3;i<=3;i++)for(let j=-3;j<=3;j++)this.set(c+i,Y,c+j,(Math.abs(i)===3||Math.abs(j)===3)?36:1380);
  for(const[a,b]of[[-3,-3],[3,-3],[-3,3],[3,3]]){this.set(c+a,Y+1,c+b,36);this.set(c+a,Y+2,c+b,1215)}
  /* the gate home: stepping in takes the player back */
  for(let i=-2;i<=2;i++)for(let y=Y+1;y<=Y+5;y++){const e=Math.abs(i)===2||y===Y+5;this.set(c+i,y,c-8,e?1381:1382)}
  this.portal={x:c,y:Y+1,z:c+2};this.hm=new Int16Array(S*S)};

/* ---------- the End: crystals on the pillars and the dragon ---------- */
V.endFight=function(){if(this.mobs.some(m=>m.kind==="dragon"))return;const S=this.S,c=S/2;let n=0;
  for(let x=2;x<S-2;x++)for(let z=2;z<S-2;z++){const d=Math.hypot(x-c,z-c);if(d<16||d>36)continue;const y=this.top(x,z);if(this.get(x,y,z)===43&&n<10){this.mspawn("crystal",x,y+1,z);n++}}
  const m=this.mspawn("dragon",c,36,c);m.cx=c;m.cz=c;m.alt=34;m.gy=26;m.R=20;toast("🐉 "+T("The Ender Dragon is here","Ender Ejderhası burada"))};

/* ---------- making a creature ---------- */
V.mspawn=function(kind,x,y,z,o){const S=MS[kind],g=new THREE.Group(),md=this.mModel(kind);g.add(md);g.position.set(x+.5,y,z+.5);this.scene.add(g);
  const m={mesh:g,kind,mod:1,hp:S.hp,max:S.hp,h:S.h,r:S.r,spd:S.spd,dmg:S.dmg,reach:S.reach,legs:md.userData.legs||[],arms:md.userData.arms||[],wings:md.userData.wings,spinG:md.userData.spin,jaw:md.userData.jaw,cd:1+Math.random(),vy:0,hit:0,side:Math.random()<.5?1:-1,wd:Math.random()*6.28,ang:Math.random()*6.28,st:"circle",tt:0};
  if(o&&o.elite){m.elite=1;m.hp=m.max=S.hp*2;m.dk=1.5;g.scale.setScalar(1.25);this.mGlow(m,1)}
  if(S.boss){m.boss=1;m.bname=mname(kind)}if(kind==="crystal")m.arena=1;
  this.mobs.push(m);return m};
V.mGlow=function(m,on){m.mesh.traverse(q=>{if(q.material&&q.material.emissive)q.material.emissive.setRGB(on?.28:0,on?.2:0,0)});m._gl=on};

/* ---------- models: boxes, legs and arms that swing ---------- */
const PB=(g,w,h,d,c,x,y,z,sp,spc)=>V.pbox(w,h,d,c,x,y,z,g,sp,spc),BX=(g,w,h,d,c,x,y,z)=>V.box(w,h,d,c,x,y,z,g);
const arm=(g,w,h,c,x,y,z,c2)=>{const p=new THREE.Group();p.position.set(x,y,z);g.add(p);PB(p,w,h,w,c,0,-h/2,0);if(c2)PB(p,w+.02,.18,w+.02,c2,0,-h+.09,0);(g.userData.arms=g.userData.arms||[]).push(p);return p};
const hum=(g,o)=>{const L=o.leg||.75,lw=o.thin?.13:.24,bh=o.bh||.75,bw=o.bw||.5,hy=L+bh;
  for(const s of[-1,1])V.leg(g,lw,L,o.pants,s*(o.thin?.1:.13),0,L);
  if(o.robe)PB(g,bw+.08,L*.8,.36,o.robe,0,L*.6,0);
  PB(g,bw,bh,o.thin?.2:.28,o.shirt,0,L+bh/2,0,o.spot,o.sp);
  const hd=PB(g,.48,.48,.48,o.skin,0,hy+.26,0,o.hspot,o.hsp);g.userData.head=hd;
  for(const s of[-1,1])BX(g,.09,o.eh||.06,.02,o.eye,s*.11,hy+.28,.245);
  if(o.nose)BX(g,.1,.16,.08,o.nose,0,hy+.18,.27);
  if(o.hat)o.hat(g,hy+.52);
  for(const s of[-1,1])arm(g,o.thin?.12:.2,o.al||.72,o.sleeve||o.shirt,s*(bw/2+(o.thin?.08:.11)),hy-.05,0,o.hand);
  return hy};
V.mModel=function(kind){const g=new THREE.Group();
  if(kind==="stray"||kind==="bogged"||kind==="wither_sk"){const c=kind==="stray"?0xd6e2e6:kind==="bogged"?0xa9b98a:0x2a2a2c,d=kind==="stray"?0x9fb4bc:kind==="bogged"?0x6e7f4e:0x161618;
   hum(g,{thin:1,pants:c,shirt:d,skin:c,eye:kind==="wither_sk"?0x9a1010:0x111111,eh:.08,leg:.8,bh:.7,bw:.42,al:.74,hspot:d,hsp:.2,spot:c,sp:.5});
   if(kind==="stray")PB(g,.5,.3,.3,0x6e8790,0,1.32,0,0x9fb4bc,.4);if(kind==="bogged")for(const s of[-1,1])PB(g,.12,.12,.12,0xb0482a,s*.18,2.05,.1);
   if(kind==="wither_sk"){g.scale.setScalar(1.18);const a=g.userData.arms[1];PB(a,.06,.8,.06,0x7a7a80,0,-.85,.25).rotation.x=1.2}
   else{const a=g.userData.arms[0];PB(a,.06,.7,.06,0x6a4a2a,0,-.7,.2)}}
  else if(kind==="husk"||kind==="drowned"){const sk=kind==="husk"?0xa8946a:0x5d8c87,sh=kind==="husk"?0x7a6648:0x3f6f8a,pa=kind==="husk"?0x5a4a34:0x2e4a5a;
   hum(g,{pants:pa,shirt:sh,skin:sk,eye:kind==="drowned"?0x6fe8ff:0x2a1a10,hspot:kind==="husk"?0x8a7650:0x3e6e66,hsp:.3,spot:pa,sp:.25});
   for(const a of g.userData.arms)a.rotation.x=-1.4;if(kind==="drowned"){const a=g.userData.arms[0];PB(a,.05,1.1,.05,0x55c8c0,0,-.7,.3).rotation.x=1.4}}
  else if(kind==="witch"){hum(g,{pants:0x3a2350,shirt:0x4a2a66,robe:0x3a2350,skin:0xb08a6a,eye:0x40ff40,nose:0x9a7050,hat:(G,y)=>{PB(G,.66,.06,.66,0x1d1d1d,0,y,0);PB(G,.4,.3,.4,0x1d1d1d,0,y+.17,0);PB(G,.24,.3,.24,0x1d1d1d,0,y+.45,0);PB(G,.12,.16,.12,0x1d1d1d,.05,y+.66,0);BX(G,.42,.06,.42,0x6a2a8a,0,y+.05,0)}})}
  else if(kind==="pillager"||kind==="vindicator"||kind==="evoker"){const sh=kind==="pillager"?0x5a5f66:kind==="vindicator"?0x3a3f48:0x1f1f24;
   hum(g,{pants:0x2a2e36,shirt:sh,skin:0x9a9a96,eye:0x2a6a3a,nose:0x8a8a86,robe:kind==="evoker"?0x24242a:null,hand:kind==="evoker"?0xc8b040:null});
   if(kind==="vindicator"){const a=g.userData.arms[0];PB(a,.06,.6,.06,0x6a4a2a,0,-.7,.2);PB(a,.08,.3,.3,0xb8bcc4,0,-.95,.35)}
   if(kind==="pillager"){const a=g.userData.arms[0];PB(a,.5,.08,.08,0x6a4a2a,0,-.7,.25);PB(a,.06,.06,.5,0x4a3a2a,0,-.7,.3)}
   if(kind==="evoker")BX(g,.5,.08,.3,0xc8b040,0,1.45,.15)}
  else if(kind==="enderman"){hum(g,{pants:0x141418,shirt:0x141418,skin:0x18181c,eye:0xd84cff,eh:.05,leg:1.45,bh:.75,bw:.46,al:1.4,thin:1});
   for(const s of[-1,1])g.children.forEach(q=>{});g.traverse(q=>{if(q.material&&q.material.color&&q.material.color.getHex()===0xd84cff&&q.material.emissive)q.material.emissive.setHex(0x8a20b0)})}
  else if(kind==="blaze"){const sp=new THREE.Group();g.add(sp);g.userData.spin=sp;PB(g,.42,.42,.42,0xe8b030,0,1.5,0,0xfff060,.3);for(const s of[-1,1])BX(g,.1,.06,.02,0x3a1a00,s*.1,1.52,.215);
   PB(g,.16,.7,.16,0xc87010,0,1,0);for(let k=0;k<8;k++){const a=k/8*Math.PI*2,r=k%2?.55:.42;const b=PB(sp,.12,.5,.12,0xf0c040,Math.cos(a)*r,k%2?.8:1.25,Math.sin(a)*r,0xffe080,.3)}}
  else if(kind==="ghast"){PB(g,3.2,3.2,3.2,0xf2f2f2,0,2.2,0,0xffffff,.15);for(const s of[-1,1])BX(g,.5,.9,.04,0x2a2a2a,s*.8,2.3,1.62);BX(g,.9,.18,.04,0x2a2a2a,0,1.5,1.62);
   for(let a=0;a<9;a++)PB(g,.3,1.1+(a%3)*.3,.3,0xe6e6e6,-1.2+(a%3)*1.2,.6,-1.2+Math.floor(a/3)*1.2)}
  else if(kind==="piglin"){const hy=hum(g,{pants:0x5a3a22,shirt:0xc8a030,skin:0xe0a090,eye:0x2a1a10,eh:.07,nose:0xc87868,sleeve:0xe0a090,hand:0xe0a090,hat:(gg,y)=>{for(const s of[-1,1]){BX(gg,.14,.22,.06,0xe0a090,s*.3,y-.2,0);BX(gg,.06,.1,.06,0xfff0c0,s*.14,y-.36,.26)}}})}
  else if(kind==="phantom"){PB(g,.5,.2,1.1,0x3f4f7a,0,0,0,0x5a6e9a,.3);PB(g,.42,.18,.32,0x3f4f7a,0,.02,.62);for(const s of[-1,1])BX(g,.1,.05,.02,0x7aff5a,s*.12,.06,.785);
   const W2=[];for(const s of[-1,1]){const w=new THREE.Group();w.position.set(s*.25,.05,0);g.add(w);PB(w,1,.05,.8,0x34446a,s*.5,0,0,0x6a7ea8,.25);W2.push(w)}g.userData.wings=W2;PB(g,.24,.1,.5,0x34446a,0,0,-.75)}
  else if(kind==="silverfish"){for(let i=0;i<4;i++)PB(g,.36-i*.06,.24-i*.03,.22,0x8d8f96,0,.13,.3-i*.22,0x6d6f76,.4);for(const s of[-1,1])BX(g,.05,.05,.02,0x111111,s*.08,.18,.42);(g.userData.legs=[])}
  else if(kind==="ravager"){PB(g,1.3,1.2,2.2,0x5a5550,0,1.6,0,0x48443f,.3);const hd=PB(g,.9,.9,1,0x4a4640,0,1.9,1.4);for(const s of[-1,1]){const h=PB(g,.14,.6,.14,0xd8ccaa,s*.4,2.5,1.4);h.rotation.z=-s*.4}
   for(const s of[-1,1])BX(g,.12,.08,.02,0x111111,s*.2,2.05,1.905);for(const[a,b]of[[-.45,-.7],[.45,-.7],[-.45,.7],[.45,.7]])V.leg(g,.4,1,0x4a4640,a,b,1)}
  else if(kind==="trike"||kind==="stego"||kind==="ankylo"||kind==="brachio"){const col={trike:0x6f7a3a,stego:0x5d7a52,ankylo:0x7a6a4a,brachio:0x8a8f6a}[kind],bel={trike:0xa8a870,stego:0x9ab08a,ankylo:0xb0a07a,brachio:0xc0c4a0}[kind];
   const big=kind==="brachio",L=big?1.8:.9,bw=big?1.4:1.2,bl=big?2.6:2.2,by=L+(big?.7:.55);
   PB(g,bw,big?1.4:1.1,bl,col,0,by,0,bel,.25);for(const[a,b]of[[-1,-1],[1,-1],[-1,1],[1,1]])V.leg(g,big?.42:.34,L,col,a*bw*.32,b*bl*.33,L);
   const tl=PB(g,.4,.4,big?2.6:1.6,col,0,by,-(bl/2+(big?1.1:.7)));tl.rotation.x=-.15;
   if(big){const nk=PB(g,.45,2.8,.5,col,0,by+1.6,bl/2+.2);nk.rotation.x=.35;const hd=PB(g,.55,.45,.8,col,0,by+2.9,bl/2+.9);for(const s of[-1,1])BX(g,.06,.06,.02,0x111111,s*.2,by+2.95,bl/2+1.31);g.userData.head=hd}
   else{const hd=PB(g,.8,.7,.9,col,0,by+.1,bl/2+.4);g.userData.head=hd;for(const s of[-1,1])BX(g,.06,.08,.02,0x111111,s*.3,by+.2,bl/2+.86);
    if(kind==="trike"){PB(g,1.5,1.1,.14,bel,0,by+.55,bl/2+.05,0xc87a3a,.2);for(const s of[-1,1]){const h=PB(g,.1,.1,.8,0xefe8d0,s*.25,by+.5,bl/2+.9);h.rotation.x=-.3}const h=PB(g,.1,.1,.4,0xefe8d0,0,by+.05,bl/2+.95);h.rotation.x=-.4}
    if(kind==="stego")for(let i=0;i<6;i++){const p=PB(g,.08,.5+(i%3)*.15,.42,0xb05a2a,0,by+.75+(i%3)*.08,-.9+i*.36);}
    if(kind==="ankylo"){for(let i=0;i<10;i++)BX(g,.18,.12,.18,0x5a4a32,(i%2?.35:-.35),by+.6,-.9+i*.2);PB(g,.6,.4,.5,0x5a4a32,0,by,-(bl/2+1.5))}}}
  else if(kind==="ptero"){PB(g,.4,.35,.9,0x8a6a4a,0,0,0);PB(g,.3,.3,.5,0x8a6a4a,0,.1,.6);const cr=PB(g,.08,.4,.5,0xa83a2a,0,.32,.3);cr.rotation.x=-.8;PB(g,.12,.1,.6,0xd8b070,0,.05,1.05);
   for(const s of[-1,1])BX(g,.06,.06,.02,0x111111,s*.12,.16,.855);const W2=[];for(const s of[-1,1]){const w=new THREE.Group();w.position.set(s*.2,.1,.05);g.add(w);PB(w,1.6,.04,.7,0x7a5a3a,s*.8,0,0,0xa08060,.3);W2.push(w)}g.userData.wings=W2}
  else if(kind==="dragon"||kind==="drake"){const col=kind==="dragon"?0x1c1a22:0x8a2412,sp=kind==="dragon"?0x2e2a36:0xb8481e,ey=kind==="dragon"?0xd84cff:0xffd020,b=new THREE.Group();g.add(b);if(kind==="drake")b.scale.setScalar(.5);
   PB(b,2.2,1.6,5,col,0,2.2,0,sp,.3);for(let i=0;i<5;i++)BX(b,.3,.5,.4,0x3a3640,0,3.2,-1.8+i*.9);
   const nk=[];for(let i=0;i<4;i++){const q=PB(b,.9-i*.05,.9-i*.05,1,col,0,2.6+i*.35,3+i*.9,sp,.2);nk.push(q)}
   const hd=new THREE.Group();hd.position.set(0,3.9,6.8);b.add(hd);PB(hd,1.3,1,2,col,0,0,.4,sp,.2);for(const s of[-1,1]){const e=BX(hd,.1,.14,.3,ey,s*.66,.2,.7);if(e.material.emissive)e.material.emissive.setHex(ey);const h=PB(hd,.18,.6,.18,0x3a3640,s*.4,.7,-.3);h.rotation.x=-.5}
   const jaw=new THREE.Group();jaw.position.set(0,-.45,-.4);hd.add(jaw);PB(jaw,1.1,.3,1.9,col,0,-.1,.9);g.userData.jaw=jaw;
   let tz=-2.5;for(let i=0;i<7;i++){const s=1-i*.11;PB(b,1.1*s,1.1*s,1.1,col,0,2.2-i*.08,tz-.55,sp,.2);BX(b,.2,.4*s,.3,0x3a3640,0,2.2+.7*s,tz-.55);tz-=1.1}
   const W2=[];for(const s of[-1,1]){const w=new THREE.Group();w.position.set(s*1.1,2.9,.6);b.add(w);PB(w,5,.25,.3,col,s*2.5,0,1);PB(w,5,.08,3.4,kind==="dragon"?0x2c2834:0x6a1a0c,s*2.6,-.05,-.6,sp,.2);W2.push(w)}g.userData.wings=W2;
   for(const[a,c2]of[[-.8,1.5],[.8,1.5],[-.8,-1.5],[.8,-1.5]])V.leg(b,.45,1.2,col,a,c2,1.5);g.userData.legs=b.userData.legs}
  else if(kind==="crystal"){const sp=new THREE.Group();g.add(sp);g.userData.spin=sp;PB(g,1,.3,1,0x3a3a3a,0,.15,0);const k=new THREE.Mesh(new THREE.BoxGeometry(.6,.6,.6),new THREE.MeshLambertMaterial({color:0xff7ad8,emissive:0x8a2a6a,transparent:true,opacity:.85}));k.position.y=1.1;sp.add(k);
   const cg=new THREE.Mesh(new THREE.BoxGeometry(.9,.9,.9),new THREE.MeshBasicMaterial({color:0xe8e0ff,wireframe:true}));cg.position.y=1.1;sp.add(cg);g.userData.crys=k}
  return g};

/* ---------- where creatures come from ---------- */
V.modSpawn=function(){const d=this.dim||"o",P=this.pl,a=rand(0,6.28),r=rand(14,22),x=Math.floor(this.cl(P.x+Math.cos(a)*r)),z=Math.floor(this.cl(P.z+Math.sin(a)*r)),y=this.top(x,z);let k=null;
  if(d==="n")k=pick(["blaze","blaze","wither_sk","piglin","piglin","ghast"]);else if(d==="e")k=Math.random()<.7?"enderman":null;
  else if(d==="o"){let bi=0;try{bi=this.colH(x+this._ox,z+this._oz)[1]}catch(e){}const q=Math.random(),wet=this.get(x,y,z)===10;
   if(wet)k="drowned";else if(bi===1||bi===6)k=q<.6?"husk":"bogged";else if(bi===2||bi===5)k=q<.6?"stray":"enderman";else if(bi===7||bi===10)k=q<.45?"bogged":q<.7?"witch":"enderman";
   else k=q<.18?"enderman":q<.32?"witch":q<.44?"pillager":q<.52?"vindicator":q<.6?"phantom":q<.63?"evoker":q<.65?"ravager":q<.82?"stray":"husk"}
  if(!k)return false;if(k==="phantom"||k==="blaze"||k==="ghast"){this.mspawn(k,x,y+(k==="phantom"?14:k==="ghast"?9:3),z);return true}
  if(k==="pillager"&&Math.random()<.5)this.mspawn("vindicator",x+1,this.top(x+1,z)+1,z);this.mspawn(k,x,y+1,z);return true};
V.modHerd=function(){const P=this.pl,a=rand(0,6.28),r=rand(20,30),x=Math.floor(this.cl(P.x+Math.cos(a)*r)),z=Math.floor(this.cl(P.z+Math.sin(a)*r));
  if(!this.cks.has((x>>4)*65536+(z>>4)))return false;let bi=0;try{bi=this.colH(x,z)[1]}catch(e){}if(![0,3,4,7,8].includes(bi))return false;const y=this.top(x,z);if(this.B[this.get(x,y,z)]?.liquid||y<=this.SEA)return false;
  const k=pick(["trike","stego","ankylo","brachio","ptero","trike","stego"]),n=k==="brachio"?1:k==="ptero"?randi(1,2):randi(1,3);
  for(let i=0;i<n;i++)this.mspawn(k,x+i*2,k==="ptero"?y+12:this.top(x+i*2,z)+1,z);return true};

/* ---------- what they do ---------- */
V.modMob=function(m,P,dx,dz,d,dt,night,walk,fallE){if(!m.mod)return false;const S=MS[m.kind],p=m.mesh.position,cr=this.creative,fy=P.y-1.62;m.cd-=dt;m.tt+=dt;if(m.slow>0)m.slow-=dt;
  if(m.burn>0){m.burn-=dt;m._bt=(m._bt||0)+dt;if(m._bt>.6){m._bt=0;this.mHurt(m,1.5)}if(Math.random()<dt*8)this.puff(p.x,p.y+m.h*.6,p.z,0xff7a1a)}
  if(!this.mobs.includes(m))return true;
  if(S.burn&&!night&&this.dim==="o"&&this.top(p.x,p.z)<=p.y){m.hp-=dt;m.hit=.05;if(Math.random()<dt*6)this.puff(p.x,p.y+1.6,p.z,0xff9a2a);if(m.hp<=0){this.deathFx(m.mesh);this.mobs.splice(this.mobs.indexOf(m),1);return true}}
  if(m.kind==="crystal"){if(m.spinG)m.spinG.rotation.y+=dt*1.6;if(m.spinG)m.spinG.position.y=Math.sin(m.tt*2)*.15;this.crystalBeam(m);return true}
  if(m.kind==="dragon"||m.kind==="drake"){this.dragonAI(m,P,dt,d);return true}
  const hostile=!S.neutral||m.angry||this.dim==="d",sk=m.slow>0?.45:1;
  if(S.fly){this.flyAI(m,P,dt,d,hostile);return true}
  if(m.kind==="enderman"){if(!m.angry&&!cr&&d<24){const fx=-Math.sin(P.yaw),fz=-Math.cos(P.yaw),dot=(-dx*fx-dz*fz)/d;if(dot>.97){m.angry=1;beep(120,60,.4,"sawtooth",.06)}}
   if(m._lh!=null&&m.hp<m._lh&&m.hp>0&&Math.random()<.6)this.eTele(m,p.x,p.z,8);else if(m.angry&&d>14&&m.cd<=0&&Math.random()<dt*.6)this.eTele(m,P.x,P.z,4);m._lh=m.hp}
  if(m.kind==="witch"&&m.hp<m.max*.5&&(m._heal||0)<NOW()){m._heal=NOW()+9000;m.hp=Math.min(m.max,m.hp+6);this.puff(p.x,p.y+2,p.z,0xff5ad8)}
  let vx=0,vz=0,sp=S.spd*sk;
  if(hostile&&d<30&&!cr){if(S.rng){const want=S.rng==="fangs"?9:S.rng==="potion"?6:8,s=d<want-2?-1:d>want+2?1:0;if(m.tt>2){m.tt=0;if(Math.random()<.5)m.side=-m.side}
     vx=dx/d*s-dz/d*m.side*.7;vz=dz/d*s+dx/d*m.side*.7;sp*=.85;if(m.cd<=0&&d<22){m.cd=S.rng==="fangs"?3.6:S.rng==="potion"?2.8:S.rng==="bolt"?2.2:1.9;this.mShoot(m,P);m.swing=.4}}
   else{vx=dx/d;vz=dz/d;if(m.kind==="ravager"&&d<9&&d>3&&m.cd<=0&&Math.random()<dt*.8){m.cd=1.2;m.vy=4;sp*=2.2}}}
  else{if(Math.random()<dt*.4)m.wd+=(Math.random()-.5)*2;if(m.tt>6){m.tt=0;m.idle=Math.random()<.45}if(!m.idle){vx=Math.sin(m.wd);vz=Math.cos(m.wd);sp=Math.min(sp,.9)}}
  walk(m,vx,vz,sp);if(hostile&&S.rng&&d<30&&!cr)m.mesh.rotation.y=Math.atan2(dx,dz);
  if(hostile&&!S.rng&&!cr&&d<(S.reach||1.4)&&Math.abs(fy-p.y)<2&&m.cd<=0){m.cd=m.kind==="silverfish"?.7:1.1;m.swing=.35;this.damage(S.dmg*(m.dk||1));
   if(S.wither){this.eff=this.eff||{};this.eff.ps=Math.max(this.eff.ps||0,3)}if(m.kind==="ravager"||m.kind==="brachio"){P.vy=7;this._kx=dx/d*8;this._kz=dz/d*8}}
  fallE(m);if(m.elite&&!(m.hit>0)&&!m._gl)this.mGlow(m,1);else if(m.hit>0)m._gl=0;
  this.mAnim(m,dt,vx||vz?sp:0);return true};
V.eTele=function(m,cx,cz,R){const p=m.mesh.position;this.puff(p.x,p.y+1.4,p.z,0xc040ff,8);for(let k=0;k<8;k++){const x=Math.floor(this.cl(cx+rand(-R,R))),z=Math.floor(this.cl(cz+rand(-R,R))),y=this.top(x,z);
   if(y>0&&!this.B[this.get(x,y,z)]?.liquid){p.set(x+.5,y+1,z+.5);m.vy=0;beep(300,120,.15,"sine",.05);this.puff(p.x,p.y+1.4,p.z,0xc040ff,8);m.cd=Math.max(m.cd,.6);return}}};
V.mAnim=function(m,dt,sp){m.wt=(m.wt||0)+dt*(sp?sp*2.6:0);const s=Math.sin(m.wt)*.6*(sp?1:0);(m.legs||[]).forEach((l,i)=>l.rotation.x=i%2?s:-s);
  const S=MS[m.kind],A=m.arms||[];if(m.swing>0)m.swing-=dt;
  A.forEach((a,i)=>{if(m.kind==="husk"||m.kind==="drowned")a.rotation.x=-1.4+(m.swing>0?Math.sin(m.swing*12)*.4:0);else if(S.rng&&m.swing>0)a.rotation.x=-1.5;else if(m.swing>0&&i===0)a.rotation.x=-2+m.swing*3;else a.rotation.x=i%2?-s*.8:s*.8});
  if(m.kind==="evoker"&&m.swing>0)A.forEach(a=>a.rotation.z=(a.position.x>0?1:-1)*1.2);else if(m.kind==="evoker")A.forEach(a=>a.rotation.z=0)};
/* flyers: the blaze hovers and throws fire, the phantom and the pteranodon circle high and swoop */
V.flyAI=function(m,P,dt,d,hostile){const p=m.mesh.position,S=MS[m.kind],fy=P.y-1.62,dx=P.x-p.x,dz=P.z-p.z;
  if(m.kx){p.x+=m.kx*dt;p.z+=m.kz*dt;m.kx*=.85;m.kz*=.85;if(Math.abs(m.kx)<.1)m.kx=m.kz=0}
  if(m.hit>0){m.hit-=dt;m.mesh.traverse(o=>{if(o.material&&o.material.emissive)o.material.emissive.setRGB(m.hit>0?.6:0,0,0)})}
  if(m.wings)m.wings.forEach((w,i)=>w.rotation.z=(i?-1:1)*Math.sin(m.tt*9)*.55);
  const gy=this.top(p.x,p.z)+1;
  if(m.kind==="blaze"){if(m.spinG)m.spinG.rotation.y+=dt*3;let ty=Math.max(gy+2.2,fy+1.5)+Math.sin(m.tt*2)*.4;p.y+=(ty-p.y)*Math.min(1,dt*1.5);
   if(hostile&&d<28&&!this.creative){const s=d<6?-1:d>11?1:0;p.x+=dx/d*s*S.spd*dt;p.z+=dz/d*s*S.spd*dt;m.mesh.rotation.y=Math.atan2(dx,dz);
    if(m.cd<=0&&d<24){m.cd=2.4;m.burst=3}if(m.burst>0&&(m._bt2=(m._bt2||0)-dt)<=0){m._bt2=.3;m.burst--;this.efire(p.x,p.y+1.5,p.z,P.x,fy+1,P.z,3,11,0xff8a20)}}
   if(Math.random()<dt*4)this.puff(p.x,p.y+.6,p.z,0xffa020);return}
  if(m.kind==="ghast"){let ty=Math.max(gy+7,fy+5)+Math.sin(m.tt*.8)*.8;p.y+=(ty-p.y)*Math.min(1,dt);
   if(hostile&&d<48&&!this.creative){const s=d<14?-1:d>26?1:0;p.x+=dx/d*s*S.spd*dt;p.z+=dz/d*s*S.spd*dt;m.mesh.rotation.y=Math.atan2(dx,dz);
    if(m.cd<=0&&d<42){m.cd=4;beep(260,520,.5,"sawtooth",.05);this.efire(p.x,p.y+2.2,p.z,P.x,fy+1,P.z,7,8,0xffffff,.9)}}return}
  if(!hostile||this.creative){m.ang+=dt*.4;const tx=p.x+Math.sin(m.ang)*3,tz=p.z+Math.cos(m.ang)*3;this.flyTo(m,tx,Math.max(gy+8,p.y),tz,S.spd*.5,dt);return}
  if(m.st==="swoop"){this.flyTo(m,P.x,fy+.6,P.z,S.spd*1.5,dt);if(d<1.6&&Math.abs(fy+.6-p.y)<1.6){this.damage(S.dmg*(m.dk||1));m.st="up";m.tt=0;beep(500,200,.1,"square",.04)}if(m.tt>4){m.st="up";m.tt=0}}
  else if(m.st==="up"){this.flyTo(m,p.x+dx*.1,fy+9,p.z+dz*.1,S.spd,dt);if(m.tt>1.6){m.st="circle";m.tt=0}}
  else{m.ang+=dt*.7;this.flyTo(m,P.x+Math.cos(m.ang)*7,Math.max(gy+5,fy+8),P.z+Math.sin(m.ang)*7,S.spd,dt);if(m.tt>rand(3.5,6)&&d<30){m.st="swoop";m.tt=0;beep(700,300,.2,"sawtooth",.04)}}};
V.flyTo=function(m,tx,ty,tz,spd,dt){const p=m.mesh.position,vx=tx-p.x,vy=ty-p.y,vz=tz-p.z,l=Math.hypot(vx,vy,vz)||1,k=Math.min(l,spd*dt);p.x+=vx/l*k;p.y+=vy/l*k;p.z+=vz/l*k;
  if(Math.abs(vx)+Math.abs(vz)>.05)m.mesh.rotation.y=Math.atan2(vx,vz);m.mesh.rotation.x=-Math.max(-.6,Math.min(.6,vy/l))*.8};
/* the dragon (and the smaller fire drake): circles, breathes fire, swoops at the player, and lands to rest when its crystals are gone */
V.dragonAI=function(m,P,dt,d){const p=m.mesh.position,fy=P.y-1.62,S=MS[m.kind],big=m.kind==="dragon";
  if(m.cx==null){m.cx=p.x;m.cz=p.z;m.alt=p.y+8;m.gy=this.top(p.x,p.z)+1;m.R=big?18:10}
  if(m.kx){m.kx*=.8;m.kz*=.8}
  if(m.hit>0){m.hit-=dt;m.mesh.traverse(o=>{if(o.material&&o.material.emissive&&!o.userData.keep)o.material.emissive.setRGB(m.hit>0?.5:0,0,0)})}
  if(m.wings)m.wings.forEach((w,i)=>w.rotation.z=(i?-1:1)*Math.sin(m.tt*3.2+(m.st==="perch"?0:0))*(m.st==="perch"?.15:.6));
  if(m.jaw)m.jaw.rotation.x=m.fire>0?.5:.05;if(m.fire>0)m.fire-=dt;
  const cr=this.mobs.filter(q=>q.kind==="crystal");if(big&&cr.length&&m.hp<m.max){m.hp=Math.min(m.max,m.hp+dt*2.2*cr.length/4)}
  const sp=S.spd*(m.slow>0?.5:1);if(m.slow>0)m.slow-=dt;
  if(m.st==="circle"){m.ang+=dt*(big?.32:.55);this.flyTo(m,m.cx+Math.cos(m.ang)*m.R,m.alt+Math.sin(m.tt*.7)*2,m.cz+Math.sin(m.ang)*m.R,sp,dt);
   if((m._fb=(m._fb||0)-dt)<=0&&d<46&&!this.creative){m._fb=big?3.2:2.4;m.fire=.6;const hd=new THREE.Vector3(0,3.9,7.6).multiplyScalar(big?1:.5).applyEuler(m.mesh.rotation).add(p);this.efire(hd.x,hd.y,hd.z,P.x,fy+.8,P.z,big?6:4,big?13:12,big?0xc040ff:0xff6a10,big?.7:.5)}
   if(m.tt>(big?11:8)&&d<40&&!this.creative){m.tt=0;if(big&&!cr.length&&Math.random()<.5)m.st="perch";else m.st="swoop";toast(big?"🐉":"🔥")}}
  else if(m.st==="swoop"){this.flyTo(m,P.x,fy+(big?-.5:.2),P.z,sp*1.5,dt);if(d<(big?4:2.6)&&Math.abs(fy-p.y)<(big?4:2.5)){if(!this.creative){this.damage(S.dmg);P.vy=8;const dd=Math.hypot(P.x-p.x,P.z-p.z)||1;this._kx=(P.x-p.x)/dd*10;this._kz=(P.z-p.z)/dd*10}m.st="up";m.tt=0}if(m.tt>5){m.st="up";m.tt=0}}
  else if(m.st==="up"){this.flyTo(m,m.cx+Math.cos(m.ang)*m.R,m.alt,m.cz+Math.sin(m.ang)*m.R,sp,dt);if(m.tt>3){m.st="circle";m.tt=0}}
  else if(m.st==="perch"){this.flyTo(m,m.cx,m.gy+(big?.2:0),m.cz+3,sp*.8,dt);if(Math.hypot(p.x-m.cx,p.z-m.cz-3)<1.5){m.mesh.rotation.x=0;m.mesh.rotation.y=Math.atan2(P.x-p.x,P.z-p.z);
    if((m._br=(m._br||0)-dt)<=0){m._br=1;m.fire=.6;if(d<9&&!this.creative)this.damage(2);for(let k=0;k<6;k++)this.puff(p.x+rand(-3,3),p.y+1,p.z+rand(-3,3),0xc040ff)}}if(m.tt>9){m.st="up";m.tt=0}}
  if(d<90){if(this._mBoss!==m){this.bossBar(null);this._mBoss=m}this.bossBar(m)}};
V.crystalBeam=function(m){const dr=this.mobs.find(q=>q.kind==="dragon");const p=m.mesh.position;
  if(!dr){if(m.beam){this.scene.remove(m.beam);m.beam=null}return}const q=dr.mesh.position;
  if(!m.beam){m.beam=new THREE.Line(new THREE.BufferGeometry().setFromPoints([new THREE.Vector3(),new THREE.Vector3()]),new THREE.LineBasicMaterial({color:0xff8ae8,fog:false}));this.scene.add(m.beam)}
  const a=m.beam.geometry.attributes.position;a.setXYZ(0,p.x,p.y+1.2,p.z);a.setXYZ(1,q.x,q.y+2.5,q.z);a.needsUpdate=true;m.beam.visible=Math.hypot(p.x-q.x,p.z-q.z)<60};
/* the hurt that keeps drops: a wand bolt, a burn or the lightning */
V.mHurt=function(m,n){const L=this.mobs.includes(m)?this.mobs:this.animals.includes(m)?this.animals:null;if(!L||m.villager||m.friend)return;
  const P=this.pl,kx=m.kx,kz=m.kz,px=P.x,pz=P.z;this.hurtEnt(m,L,n);if(m.boss){m.kx=0;m.kz=0}};

/* ---------- projectiles: enemy fire that does not break blocks, player wand bolts, evoker fangs ---------- */
V.efire=function(x,y,z,tx,ty,tz,dmg,spd,col,sz){const v=new THREE.Vector3(tx-x,ty-y,tz-z).normalize().multiplyScalar(spd),s=sz||.35,b=new THREE.Mesh(new THREE.BoxGeometry(s,s,s),new THREE.MeshBasicMaterial({color:col}));
  b.position.set(x,y,z);this.scene.add(b);this._ep.push({b,v,t:0,dmg,col});beep(260,90,.2,"sawtooth",.05)};
V.mShoot=function(m,P){const p=m.mesh.position,S=MS[m.kind],k=S.rng,dk=m.dk||1;
  if(k==="arrow")this.toss(p.x,p.y+1.5,p.z,{player:1,arrow:1,dmg:3*dk,spd:16,fx:m.kind==="bogged"?()=>{this.eff=this.eff||{};this.eff.ps=Math.max(this.eff.ps||0,4)}:m.kind==="stray"?()=>{this._slowT=NOW()+3000}:null});
  else if(k==="bolt")this.toss(p.x,p.y+1.5,p.z,{player:1,arrow:1,dmg:4*dk,spd:22});
  else if(k==="potion")this.toss(p.x,p.y+1.8,p.z,{player:1,dmg:2*dk,spd:10,fx:()=>{this.eff=this.eff||{};this.eff.ps=Math.max(this.eff.ps||0,5);toast("🧪")}});
  else if(k==="fire")this.efire(p.x,p.y+1.5,p.z,P.x,P.y-.8,P.z,3*dk,11,0xff8a20);
  else if(k==="fangs"){const fy=P.y-1.62,dx=P.x-p.x,dz=P.z-p.z,d=Math.hypot(dx,dz)||1;for(let i=1;i<=7;i++){const x=p.x+dx/d*i*1.3,z=p.z+dz/d*i*1.3,y=this.top(x,z)+1;
     const b=new THREE.Mesh(new THREE.BoxGeometry(.5,.9,.5),new THREE.MeshLambertMaterial({color:0x8a8a80}));b.position.set(x,y-1,z);this.scene.add(b);this._fangs.push({b,t:-i*.08,y,dmg:5*dk,hit:0})}beep(200,90,.3,"square",.05)}};
V.mpShoot=function(kind){const P=this.pl;let tg=null,bd=18;for(const m of this.mobs){if(m.friend)continue;const q=m.mesh.position,d=Math.hypot(q.x-P.x,q.z-P.z);if(d<bd){bd=d;tg=m}}
  let v;if(tg&&(this.viewMode()===3||!this._aimFree)){const q=tg.mesh.position;v=new THREE.Vector3(q.x-P.x,q.y+tg.h*.5-(P.y-.4),q.z-P.z).normalize()}else v=new THREE.Vector3(0,0,-1).applyEuler(new THREE.Euler(P.pitch,P.yaw,0,"YXZ"));
  const col=kind==="fire"?0xff7a1a:kind==="frost"?0x9ae8ff:0xfff27a,b=new THREE.Mesh(new THREE.BoxGeometry(.3,.3,.3),new THREE.MeshBasicMaterial({color:col}));b.position.set(P.x,P.y-.4,P.z);this.scene.add(b);
  this._mp.push({b,v:v.multiplyScalar(20),t:0,kind,col});this.swing=1;beep(kind==="fire"?400:900,kind==="fire"?200:1400,.15,"triangle",.05)};
V.projTick=function(dt){const P=this.pl,fy=P.y-1.62;
  for(let i=this._ep.length-1;i>=0;i--){const f=this._ep[i],p=f.b.position;f.t+=dt;p.addScaledVector(f.v,dt);f.b.rotation.x+=dt*6;if(Math.random()<dt*20)this.puff(p.x,p.y,p.z,f.col,1,.4);
   const hp=Math.hypot(p.x-P.x,p.y-(P.y-.8),p.z-P.z)<1,hb=this.solidAt(p.x,p.y,p.z);if(hp||hb||f.t>6){this.scene.remove(f.b);f.b.geometry.dispose();this._ep.splice(i,1);if(hp&&!this.creative){this.damage(f.dmg);P.vy=Math.max(P.vy,3)}this.puff(p.x,p.y,p.z,f.col,6)}}
  for(let i=this._mp.length-1;i>=0;i--){const f=this._mp[i],p=f.b.position;f.t+=dt;p.addScaledVector(f.v,dt);if(Math.random()<dt*30)this.puff(p.x,p.y,p.z,f.col,1,.3);let hit=null;
   for(const m of this.mobs){const q=m.mesh.position,R=(m.r||.7)+.3;if(Math.abs(p.x-q.x)<R&&Math.abs(p.z-q.z)<R&&p.y>q.y-.3&&p.y<q.y+(m.h||1.8)+.3){hit=m;break}}
   if(hit||f.t>2||this.solidAt(p.x,p.y,p.z)){this.scene.remove(f.b);f.b.geometry.dispose();this._mp.splice(i,1);this.puff(p.x,p.y,p.z,f.col,6);
    if(hit){if(f.kind==="fire")hit.burn=4;if(f.kind==="frost")hit.slow=5;this.mHurt(hit,f.kind==="fire"?6:5)}}}
  for(let i=this._fangs.length-1;i>=0;i--){const f=this._fangs[i];f.t+=dt;const b=f.b;if(f.t>0&&f.t<.5)b.position.y=f.y-1+Math.min(1,f.t*6)*.95;
   if(f.t>.12&&!f.hit&&Math.hypot(b.position.x-P.x,b.position.z-P.z)<.9&&Math.abs(fy-f.y)<1.5){f.hit=1;this.damage(f.dmg)}if(f.t>.9){this.scene.remove(b);b.geometry.dispose();this._fangs.splice(i,1)}}};
/* small puffs of colour: smoke, sparks, fire */
V.puff=function(x,y,z,col,n,s){for(let k=0;k<(n||1);k++){const b=new THREE.Mesh(this._pfG||(this._pfG=new THREE.BoxGeometry(.12,.12,.12)),new THREE.MeshBasicMaterial({color:col,transparent:true,opacity:.9}));
   b.position.set(x+rand(-.2,.2),y+rand(-.2,.2),z+rand(-.2,.2));if(s)b.scale.setScalar(s/.12*.5);b.userData={vx:rand(-.6,.6),vy:rand(.4,1.4),vz:rand(-.6,.6),t:0};this.scene.add(b);(this._pf=this._pf||[]).push(b)}
  if(this._pf.length>220){const o=this._pf.shift();this.scene.remove(o);o.material.dispose()}};
V.puffTick=function(dt){const a=this._pf;if(!a)return;for(let i=a.length-1;i>=0;i--){const b=a[i],u=b.userData;u.t+=dt;if(u.t>.9){this.scene.remove(b);b.material.dispose();a.splice(i,1);continue}
  b.position.x+=u.vx*dt;b.position.y+=u.vy*dt;b.position.z+=u.vz*dt;b.material.opacity=.9*(1-u.t/.9)}};

/* ---------- loot ---------- */
V.modDrop=function(e){if(!e.mod)return false;const k=e.kind,G=(id,n)=>this.give(id,n||1),r=Math.random;
  if(k==="stray"||k==="bogged"){G(1440,randi(1,2))}else if(k==="wither_sk"){G(101,1);G(1440,2)}else if(k==="husk"||k==="drowned"){G(105,1);if(k==="drowned"&&r()<.1)G(1435)}
  else if(k==="witch"){G(1352,randi(1,3));if(r()<.5)G(1404)}else if(k==="pillager"||k==="vindicator"){G(1439)}else if(k==="evoker"){G(1439,2);if(r()<.3)G(1442)}
  else if(k==="enderman"){if(r()<.6)G(139)}else if(k==="blaze"){G(140)}else if(k==="ghast"){G(1440,3)}else if(k==="piglin"){G(103,randi(1,2));if(r()<.4)G(105,1)}else if(k==="phantom"||k==="ptero"){G(1440)}else if(k==="ravager"){G(1439,3);G(105,4)}
  else if(k==="trike"||k==="stego"||k==="ankylo"||k==="brachio"){G(105,k==="brachio"?6:3);G(407,1)}
  else if(k==="drake"){G(1437,2);G(1439,5);G(104,1);this.bossBar(null);this._mBoss=null;toast("🔥 "+T("Fire Drake defeated","Ateş Ejderi yenildi"))}
  else if(k==="dragon"){G(1437,8);G(1438,1);G(60,1);this.bossBar(null);this._mBoss=null;if(this.dim==="e"){this.mg().dragonDead=1;this.mgSave()}this.stat("boss");
   toast("🐉 "+T("The Ender Dragon is defeated!","Ender Ejderhası yenildi!"));try{rewardCoins(100)}catch(x){}for(const c of this.mobs.filter(q=>q.kind==="crystal")){this.deathFx(c.mesh);this.mobs.splice(this.mobs.indexOf(c),1);if(c.beam)this.scene.remove(c.beam)}}
  else if(k==="crystal"){const p=e.mesh.position;if(e.beam){this.scene.remove(e.beam);e.beam=null}this.puff(p.x,p.y+1,p.z,0xff7ad8,14);beep(80,30,.4,"sawtooth",.12);const P=this.pl;if(Math.hypot(P.x-p.x,P.y-1.6-p.y,P.z-p.z)<3)this.damage(4)}
  if(this.dim==="d"&&k!=="crystal"&&r()<(e.elite?1:.35))G(1439,e.elite?2:1);if(e.boss&&k!=="dragon"){try{rewardCoins(27)}catch(x){}}return true};

/* ---------- Dungeons: waves of foes, elites, a fire drake every fifth wave and a dragon every tenth ---------- */
const POOL=[["husk","stray","silverfish","bogged"],["pillager","vindicator","husk"],["witch","raptor","enderman","drowned"],["blaze","wither_sk","phantom"],["evoker","ravager"]];
V.waveTick=function(dt){const W=this._wave;if(!W)return;let el=this.hud.querySelector("#vxWave");
  if(!el){el=document.createElement("div");el.id="vxWave";el.style.cssText="position:absolute;left:50%;top:calc(40px + var(--safe-top,0px));transform:translateX(-50%);font:bold 14px monospace;color:#ffe9a8;text-shadow:1px 1px 0 #3f2a00,0 0 6px #000;pointer-events:none;z-index:5;white-space:nowrap";this.hud.appendChild(el)}
  W.list=W.list.filter(m=>this.mobs.includes(m));
  if(W.st==="rest"){W.t-=dt;el.textContent="⚔️ "+T("Wave","Dalga")+" "+(W.n+1)+" · "+Math.ceil(W.t)+"s";if(W.t<=0)this.waveStart()}
  else{el.textContent="⚔️ "+T("Wave","Dalga")+" "+W.n+" · "+W.list.length+" "+T("left","kaldı")+(W.n>(this.mg().dBest||0)?"":"  ·  "+T("best","en iyi")+" "+this.mg().dBest);
   for(const m of W.list){const p=m.mesh.position;if(Math.hypot(p.x-48,p.z-48)>46||p.y<5){p.set(48+rand(-6,6),this.top(48,48)+1,48+rand(-6,6))}}
   if(!W.list.length)this.waveClear()}};
V.waveStart=function(){const W=this._wave,n=++W.n,c=this.S/2;W.st="fight";W.list=[];const pool=[];for(let i=0;i<Math.min(POOL.length,1+Math.floor((n-1)/2));i++)pool.push(...POOL[i]);
  const cnt=Math.min(18,2+n*2),boss=n%5===0;
  for(let i=0;i<cnt;i++){const a=rand(0,6.28),r=rand(24,34),x=Math.floor(c+Math.cos(a)*r),z=Math.floor(c+Math.sin(a)*r),k=pick(pool),y=this.top(x,z)+1;let m;
   if(k==="raptor"){m=this.spawnAt(x,y,z,"raptor");m.angry=1}else m=this.mspawn(k,x,(MS[k].fly?y+(k==="phantom"?9:3):y),z,{elite:n>=4&&Math.random()<.15});m.arena=1;m.angry=1;W.list.push(m)}
  if(boss){if(n%10===0){const m=this.mspawn("dragon",c,this.top(c,c)+14,c);m.cx=c;m.cz=c;m.alt=this.top(c,c)+12;m.gy=this.top(c,c)+1;m.R=16;m.arena=1;W.list.push(m);toast("🐉 "+T("A dragon descends!","Bir ejderha iniyor!"))}
   else for(let i=0;i<Math.min(2,n/5);i++){const m=this.mspawn("drake",c+(i?6:-6),this.top(c,c)+10,c);m.arena=1;m.cx=c;m.cz=c;m.alt=this.top(c,c)+9;m.gy=this.top(c,c)+1;m.R=11;W.list.push(m)}
   if(n%10!==0)toast("🔥 "+T("A fire drake attacks!","Bir ateş ejderi saldırıyor!"))}
  beep(180,90,.5,"square",.08);toast("⚔️ "+T("Wave","Dalga")+" "+n)};
V.waveClear=function(){const W=this._wave,n=W.n,G=this.mg(),P=this.pl;W.st="rest";W.t=9;if(n>(G.dBest||0)){G.dBest=n;this.mgSave()}
  P.hp=20;P.food=20;this.give(1439,1+Math.floor(n/2));if(n%3===0)this.give(pick([1441,1442,1443,1401,1402]),1);if(n%5===0){this.give(1437,2);this.give(104,1)}
  try{rewardCoins(5+n*2)}catch(x){}beep(660,990,.3,"triangle",.06);toast("🏆 "+T("Wave "+n+" cleared","Dalga "+n+" temizlendi"));this.drawHud()};
V.waveFail=function(){const W=this._wave;for(const m of this.mobs.slice())if(m.arena&&m.kind!=="crystal"){this.scene.remove(m.mesh);this.mobs.splice(this.mobs.indexOf(m),1)}
  this.bossBar(null);this._mBoss=null;toast("☠ "+T("You fell on wave "+W.n+". Best: "+(this.mg().dBest||0),"Dalga "+W.n+"'de düştün. En iyi: "+(this.mg().dBest||0)));this._wave={n:0,st:"rest",t:8,list:[]}};
/* side buttons for the artifacts in the isometric view (a tap there walks, so these act instead) */
V.dungeonBtns=function(on){if(!this.hud)return;let el=this.hud.querySelector("#vxArt");if(!on){if(el)el.remove();return}
  if(!el){el=document.createElement("div");el.id="vxArt";el.style.cssText="position:absolute;left:8px;top:50%;transform:translateY(-50%);display:flex;flex-direction:column;gap:8px;pointer-events:auto;z-index:6";this.hud.appendChild(el)}
  const L=[[1441,"⚡"],[1442,"💚"],[1443,"🍄"],[1401,"🔥"],[1402,"❄️"]];el.innerHTML=L.map(([id,ic])=>'<button data-a="'+id+'" style="width:46px;height:46px;border-radius:10px;border:2px solid #000;background:rgba(40,30,20,.75);color:#fff;font-size:22px;opacity:'+(this.has(id)?1:.35)+'">'+ic+'</button>').join("");
  el.onpointerdown=e=>{e.stopPropagation();const b=e.target.closest("[data-a]");if(b){this.modItem(+b.dataset.a,null);this.dungeonBtns(true)}}};

/* ---------- held items and blocks that do something when used ---------- */
V.modUse=function(h,hit){const t=hit&&hit.t,P=this.pl;
  if(t!=null&&!hit.ent){const x=hit.x,y=hit.y,z=hit.z;
   if(t===1360||t===1361){this.set(x,y,z,t===1360?1361:1360);this.remeshAround(x,z);beep(t===1360?700:500,300,.05,"square",.04);this._scanT=0;return true}
   if(t===1304){const s=this.mst(x,y,z);s.crank=NOW()+8000;this.swing=1;beep(300,500,.15,"triangle",.04);toast("⚙️ "+T("Cranked: turning for 8 s","Çevrildi: 8 sn döner"));this._scanT=0;return true}
   if(t===1332){this.menu="modme";this._meAt=[x,y,z];this.openPanel("modme");return true}
   if(t===1351){this.openPanel("modench");return true}
   if(t===1331&&CELL[h]){const s=this.mst(x,y,z);s.cells=s.cells||[];if(s.cells.length>=4){toast(T("This drive is full","Sürücü dolu"));return true}this.take(h,1);s.cells.push(h);toast("💾 "+this.nameOf(h)+" → "+T("drive","sürücü")+" ("+s.cells.length+"/4)");return true}
   if(t===1311&&(h===101||h===4||h===6)){const s=this.mst(x,y,z);this.take(h,1);s.burn=(s.burn||0)+(h===101?40:15);toast("⚡ "+T("Generator fuelled","Jeneratör yakıt aldı")+" · "+Math.round(s.burn)+"s");this._scanT=0;return true}
   if(t===1311){const s=this.mst(x,y,z);toast("⚡ "+T("Generator","Jeneratör")+": "+(s.burn>0?Math.round(s.burn)+"s":T("needs coal or wood","kömür ya da odun ister")));return true}
   if(t===1313){const s=this.mst(x,y,z);toast("🔋 "+Math.round(s.ch||0)+" / 1000");return true}
   if(t===1328){const s=this.mst(x,y,z);if(h===1404){this.take(h,1);s.vis=(s.vis||0)+4;this.puff(x+.5,y+1.1,z+.5,0xb070ff,6);toast("🜁 "+T("Vis","Vis")+": "+s.vis);return true}
    const R=CRUC[h];if(R){if((s.vis||0)<R[2]){toast("🜁 "+T("Not enough vis","Yetersiz vis")+" ("+(s.vis||0)+"/"+R[2]+")");return true}this.take(h,1);s.vis-=R[2];this.give(R[0],R[1]);this.puff(x+.5,y+1.1,z+.5,0xb070ff,10);beep(500,1200,.3,"sine",.05);toast("✨ "+this.nameOf(R[0]));return true}
    toast("🜁 "+T("Crucible","Pota")+" · vis "+(s.vis||0)+" · "+T("add vis shards, then iron, coal, cobble…","vis parçası ekle, sonra demir, kömür, taş…"));return true}
   if(t===1305||t===1314){const pw=t===1305?this._kin.has(KEY(x,y,z)):this._epw.has(KEY(x,y,z)),G2=GRIND[h];if(!G2){toast((t===1305?"⚙️ ":"⚡ ")+T("Grinds ores, cobble, gravel and logs","Cevher, taş, çakıl ve kütük öğütür"));return true}
    if(!pw){toast(t===1305?"⚙️ "+T("Needs rotation (water wheel or crank)","Dönüş gerekir (su çarkı ya da krank)"):"⚡ "+T("Needs power (generator, solar, BatBox)","Enerji gerekir (jeneratör, güneş, pil)"));return true}
    this.take(h,1);this.give(G2[0],G2[1]);this.puff(x+.5,y+1.1,z+.5,0xbbbbbb,6);beep(200,120,.2,"sawtooth",.04);if(t===1314)this.useEnergy(x,y,z);return true}
   if(t===1315){const pw=this._epw.has(KEY(x,y,z)),r=this.RECIPES.find(q=>q.at===22&&q.i[h]&&Object.keys(q.i).filter(k=>k!=="fuel").length===1);if(!r){toast("⚡ "+T("Electric furnace: smelts instantly","Elektrikli fırın: anında pişirir"));return true}
    if(!pw){toast("⚡ "+T("Needs power","Enerji gerekir"));return true}this.take(h,r.i[h]);this.give(r.o,r.n||1);this.puff(x+.5,y+1.1,z+.5,0xff9a3a,6);beep(500,800,.15,"sine",.04);this.useEnergy(x,y,z);return true}
   if(t===1350&&({105:106,126:127,1431:1434})[h]){const o=({105:106,126:127,1431:1434})[h];this.take(h,1);this.give(o,1);this.puff(x+.5,y+1,z+.5,0xff9a3a,6);beep(400,700,.2,"sine",.04);toast("🔥 "+this.nameOf(o));return true}}
  return this.modItem(h,hit)};
V.modItem=function(h,hit){const P=this.pl,G=this.mg();
  if(h===1401||h===1402){if((this._wandT||0)>NOW())return true;this._wandT=NOW()+500;this.mpShoot(h===1401?"fire":"frost");return true}
  if(h===1405){this.openPanel("modguide");return true}
  if(h===1400){let n=0,best=null,bd=99;const px=Math.floor(P.x),pz=Math.floor(P.z),py=Math.floor(P.y);for(let x=-12;x<=12;x++)for(let z=-12;z<=12;z++)for(let y=-10;y<=6;y++){const t=this.get(px+x,py+y,pz+z);if(t===1320||t===1334||t===1343||t===1344||t===1353){n++;const d=Math.hypot(x,y,z);if(d<bd){bd=d;best=t}}}
   toast("🔍 "+T("Aura","Aura")+": "+(n?n+" "+T("magic spots nearby, nearest: ","büyülü nokta yakında, en yakın: ")+this.nameOf(best)+" ("+Math.round(bd)+"m)":T("quiet here","burası sakin")));this.swing=1;return true}
  if(h===1403){if(this.dim!=="o"){toast(T("The eye only works in the Overworld","Göz yalnızca Dünya'da çalışır"));return true}let s=null,bd=1e9;for(const q of G.sh){const d=Math.hypot(q.x-P.x,q.z-P.z);if(d<bd){bd=d;s=q}}
   if(!s){toast("👁 "+T("No stronghold found yet: explore further","Henüz kale bulunmadı: daha uzağa git"));return true}const dx=s.x-P.x,dz=s.z-P.z,d=Math.hypot(dx,dz)||1;
   const b=new THREE.Mesh(new THREE.BoxGeometry(.3,.3,.3),new THREE.MeshLambertMaterial({color:0x3aa860,emissive:0x0a4020}));b.position.set(P.x,P.y-.2,P.z);this.scene.add(b);(this._eyes=this._eyes||[]).push({b,vx:dx/d*6,vz:dz/d*6,t:0});
   if(!this.creative&&Math.random()<.2)this.take(1403,1);toast("👁 "+T("Stronghold","Kale")+": "+Math.round(d)+"m "+["N","NE","E","SE","S","SW","W","NW"][(Math.round(Math.atan2(dx,-dz)/(Math.PI/4))+8)%8]);return true}
  if(h===1430)return this.fishUse();
  if(h===1441){if((this._art1||0)>NOW()){toast("⚡ "+Math.ceil((this._art1-NOW())/1000)+"s");return true}const L=this.mobs.filter(m=>!m.friend&&m.mesh.position.distanceTo(new THREE.Vector3(P.x,P.y-1.6,P.z))<15).sort((a,b)=>a.mesh.position.distanceTo(P)-b.mesh.position.distanceTo(P)).slice(0,4);
   this._art1=NOW()+8000;for(const m of L){const q=m.mesh.position;this.zap(q.x,q.y,q.z);this.mHurt(m,10)}if(!L.length)toast(T("No foes in reach","Yakında düşman yok"));beep(70,32,.6,"sawtooth",.15);return true}
  if(h===1442){if((this._art2||0)>NOW()){toast("💚 "+Math.ceil((this._art2-NOW())/1000)+"s");return true}this._art2=NOW()+16000;this.eff=this.eff||{};this.eff.rg=8;P.hp=Math.min(20,P.hp+4);for(let k=0;k<10;k++)this.puff(P.x+rand(-1,1),P.y-1,P.z+rand(-1,1),0x50ff70);beep(500,900,.3,"sine",.05);this.drawHud();return true}
  if(h===1443){if((this._art3||0)>NOW()){toast("🍄 "+Math.ceil((this._art3-NOW())/1000)+"s");return true}this._art3=NOW()+20000;this._strT=NOW()+10000;this.eff=this.eff||{};this.eff.sp=10;toast("🍄 "+T("Strength and speed for 10 s","10 sn güç ve hız"));beep(300,700,.3,"square",.05);return true}
  return false};
V.zap=function(x,y,z){const pts=[];let px=x,pz=z;for(let yy=y+14;yy>y;yy-=2){pts.push(new THREE.Vector3(px,yy,pz));px+=rand(-.6,.6);pz+=rand(-.6,.6)}pts.push(new THREE.Vector3(x,y+.5,z));
  const l=new THREE.Line(new THREE.BufferGeometry().setFromPoints(pts),new THREE.LineBasicMaterial({color:0xe8f0ff,fog:false}));this.scene.add(l);setTimeout(()=>{this.scene.remove(l);l.geometry.dispose()},180);this.puff(x,y+.5,z,0xe8f0ff,6)};
V.useEnergy=function(x,y,z){const net=this._enet&&this._enet.get(KEY(x,y,z));if(!net||net.gen>0)return;for(const b of net.bats){const s=this.mst(b[0],b[1],b[2]);s.ch=Math.max(0,(s.ch||0)-25)}};

/* ---------- fishing: cast into water, wait for the bob, tap again to pull ---------- */
V.fishUse=function(){const P=this.pl,B=this._bob;
  if(B){this.scene.remove(B.m);this.scene.remove(B.l);this._bob=null;if(B.bite>0){const q=Math.random(),c=q<.45?126:q<.65?1431:q<.73?1432:q<.81?1433:q<.87?1435:q<.93?1440:q<.96?139:pick([1404,103,1439]);
    this.give(c,1);this.stat("fished");beep(700,1100,.15,"triangle",.05);toast("🎣 "+this.nameOf(c))}else beep(300,200,.08,"sine",.03);this.swing=1;return true}
  const dir=new THREE.Vector3(0,0,-1).applyEuler(new THREE.Euler(Math.min(P.pitch,-.25),P.yaw,0,"YXZ"));let wx=null;
  for(let s=1;s<14;s+=.5){const x=P.x+dir.x*s,y=P.y+dir.y*s,z=P.z+dir.z*s,t=this.get(x,y,z);if(t===10){wx=[x,y,z];break}if(t&&this.solid(t))break}
  if(!wx&&this.viewMode()===3){for(let r=1;r<7&&!wx;r++)for(let a=0;a<12;a++){const x=P.x+Math.cos(a/2)*r,z=P.z+Math.sin(a/2)*r;for(let y=Math.floor(P.y);y>P.y-5;y--)if(this.get(x,y,z)===10){wx=[x,y,z];break}if(wx)break}}
  if(!wx){toast("🎣 "+T("Aim at water","Suya nişan al"));return true}let y=Math.floor(wx[1]);while(this.get(wx[0],y+1,wx[2])===10)y++;
  const m=new THREE.Mesh(new THREE.BoxGeometry(.18,.18,.18),new THREE.MeshLambertMaterial({color:0xe03030}));m.position.set(wx[0],y+1.02,wx[2]);this.scene.add(m);
  const l=new THREE.Line(new THREE.BufferGeometry().setFromPoints([new THREE.Vector3(),new THREE.Vector3()]),new THREE.LineBasicMaterial({color:0xeeeeee}));this.scene.add(l);
  this._bob={m,l,y:y+1.02,t:rand(2.5,7),bite:0};this.swing=1;beep(500,300,.1,"sine",.03);return true};
V.fishTick=function(dt){const B=this._bob;if(!B)return;const P=this.pl,p=B.m.position;
  if(Math.hypot(p.x-P.x,p.z-P.z)>18||this.held()!==1430){this.scene.remove(B.m);this.scene.remove(B.l);this._bob=null;return}
  const a=B.l.geometry.attributes.position;a.setXYZ(0,P.x,P.y-.5,P.z);a.setXYZ(1,p.x,p.y,p.z);a.needsUpdate=true;
  if(B.bite>0){B.bite-=dt;p.y=B.y-.12;if(B.bite<=0){B.t=rand(3,7);p.y=B.y}}else{B.t-=dt;p.y=B.y+Math.sin(NOW()/300)*.03;if(B.t<=0){B.bite=1.3;beep(900,600,.1,"square",.04);this.puff(p.x,p.y+.1,p.z,0xcfe8ff,5)}}};

/* ---------- mining: hammers break 3x3, the excavator digs soft ground, the lumber axe fells whole trees, fortune gives more ---------- */
V.mineK=function(t){const h=this.held(),b=this.B[t];let k=1;if(!b)return 1;
  if(h===1414&&b.h<=.8)k=.45;else if(h===1413&&/log/i.test(b.n))k=.5;else if(TOOLT[h]&&h<=1412)k=1.25;const e=this.mg().ench[h];if(e&&e.e)k/=1+.6*e.e;return k};
V.modMined=function(hit,B){const h=this.held(),t=hit.t,cr=this.creative,tier=this.pickTier(),ok=!(B.tier&&tier<B.tier),x=hit.x,y=hit.y,z=hit.z;
  if(t===1331){const s=this.mst(x,y,z);for(const c of s.cells||[])this.dropAt(c,1,x,y,z);this.mstDel(x,y,z)}
  if(t===1311||t===1313||t===1328||t===1304)this.mstDel(x,y,z);
  if(!cr&&ok){if(t===1353)this.dropAt(1352,randi(2,4),x,y,z);const e=this.mg().ench[h];if(e&&e.f&&B.tier&&/ore/i.test(B.n)){const d=B.drop!=null?B.drop:t;const n=randi(0,e.f);if(d&&n)this.dropAt(d,n,x,y,z)}}
  if(this._mmBusy)return;this._mmBusy=1;try{
   const brk=(X,Y,Z,f)=>{const q=this.get(X,Y,Z),b=this.B[q];if(!q||q===13||!b||b.h<0||b.liquid||b.door||b.store||b.portal||!f(b,q))return;if(b.tier&&tier<b.tier)return;this.set(X,Y,Z,0);if(!cr){const d=b.drop!=null?b.drop:q;if(d)this.dropAt(d,1,X,Y,Z)}};
   if((h>=1410&&h<=1412)||h===1414){const P=this.pl,f=h===1414?(b=>b.h<=.8):(b=>b.h<=4);let ax;if(Math.abs(P.pitch)>.7)ax="y";else{const fx=Math.abs(Math.sin(P.yaw)),fz=Math.abs(Math.cos(P.yaw));ax=fx>fz?"x":"z"}
    if(h===1414&&B.h>.8)return;if(h!==1414&&B.h>4)return;
    for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++){if(!a&&!b)continue;if(ax==="y")brk(x+a,y,z+b,f);else if(ax==="x")brk(x,y+a,z+b,f);else brk(x+a,y+b,z,f)}this.remeshAround(x,z)}
   if(h===1413&&/log/i.test(B.n)){const Q=[[x,y,z]],seen=new Set([KEY(x,y,z)]);let n=0;while(Q.length&&n<96){const[cx,cy,cz]=Q.shift();
     for(let a=-1;a<=1;a++)for(let b=0;b<=1;b++)for(let c=-1;c<=1;c++){const X=cx+a,Y=cy+b,Z=cz+c,k=KEY(X,Y,Z);if(seen.has(k))continue;seen.add(k);if(this.get(X,Y,Z)===t){brk(X,Y,Z,()=>true);Q.push([X,Y,Z]);n++}}}
    if(n){beep(120,60,.3,"square",.05);this.remeshAround(x,z)}}}finally{this._mmBusy=0}};

/* ---------- machines, power and redstone: what is near the player is looked at a few times a second ---------- */
V.modScan=function(){const P=this.pl,px=Math.floor(P.x),py=Math.floor(P.y-1.62),pz=Math.floor(P.z),R=11,L={};
  for(let x=px-R;x<=px+R;x++)for(let z=pz-R;z<=pz+R;z++)for(let y=Math.max(1,py-7);y<=Math.min(this.SH-1,py+8);y++){const t=this.get(x,y,z);if(t>=1300&&t<1370&&SCAN[t])(L[t]=L[t]||[]).push([x,y,z])}
  this._L=L;const g=(x,y,z)=>this.get(x,y,z),now=NOW();
  /* rotation: water wheels next to water and cranked handles turn everything joined to them */
  const kin=new Set();const srcs=[...(L[1303]||[]).filter(([x,y,z])=>N6.some(d=>g(x+d[0],y+d[1],z+d[2])===10)),...(L[1304]||[]).filter(([x,y,z])=>(this.mst(x,y,z).crank||0)>now)];
  for(const s of srcs){const Q=[s];kin.add(KEY(...s));let n=0;while(Q.length&&n<500){const[x,y,z]=Q.shift();n++;for(const d of N6){const X=x+d[0],Y=y+d[1],Z=z+d[2],k=KEY(X,Y,Z);if(kin.has(k)||!KIN[g(X,Y,Z)])continue;kin.add(k);Q.push([X,Y,Z])}}}
  this._kin=kin;
  /* energy: generators burning, solar panels in daylight under open sky, and BatBoxes that store what is left over */
  const ep=new Set(),seen=new Set(),enet=new Map(),all=[];for(const id of[1311,1312,1313,1314,1315,1316])for(const q of L[id]||[])all.push(q);
  for(const s of all){const k0=KEY(...s);if(seen.has(k0))continue;const comp=[],Q=[s];seen.add(k0);while(Q.length){const c=Q.shift();comp.push(c);for(const d of N6){const X=c[0]+d[0],Y=c[1]+d[1],Z=c[2]+d[2],k=KEY(X,Y,Z);if(seen.has(k)||!ELEC[g(X,Y,Z)])continue;seen.add(k);Q.push([X,Y,Z])}}
   let gen=0;const bats=[],mach=[];for(const c of comp){const t=g(...c);if(t===1311){const st=this.mst(...c);if(st.burn>0)gen+=10}else if(t===1312){if(this.dim==="o"&&(this._day??1)>.35&&this.top(c[0],c[2])===c[1])gen+=4}else if(t===1313)bats.push(c);else if(t===1314||t===1315)mach.push(c)}
   const ch=bats.reduce((a,b)=>a+(this.mst(...b).ch||0),0),net={gen,bats};for(const c of mach){if(gen>0||ch>5){ep.add(KEY(...c))}enet.set(KEY(...c),net)}}
  this._epw=ep;this._enet=enet};
V.machTick=function(dt){const L=this._L||{},now=NOW(),P=this.pl;
  for(const q of L[1311]||[]){const s=this.mst(...q);if(s.burn>0){s.burn=Math.max(0,s.burn-dt);if(Math.random()<dt*3)this.puff(q[0]+.5,q[1]+1.1,q[2]+.5,0x555555)}}
  for(const b of L[1313]||[]){const net=this._enet,s=this.mst(...b);let gen=0;/* charge from any burning generator or lit panel joined to it */
   const sc=this._bgen&&this._bgen.get(KEY(...b));if(sc)s.ch=Math.min(1000,(s.ch||0)+sc*dt*2)}
  for(const q of L[1350]||[])if(Math.random()<dt*5)this.puff(q[0]+.5+rand(-.2,.2),q[1]+.8,q[2]+.5+rand(-.2,.2),Math.random()<.3?0xff9a2a:0x777777);
  /* the fan lifts whoever stands in the air above it; belts carry whoever stands on them */
  const fx=Math.floor(P.x),fz=Math.floor(P.z),fy=P.y-1.62;
  for(const q of L[1306]||[])if(this._kin.has(KEY(...q))){if(Math.random()<dt*6)this.puff(q[0]+.5+rand(-.3,.3),q[1]+1.2,q[2]+.5+rand(-.3,.3),0xdfefff,1,.2);
   if(fx===q[0]&&fz===q[2]&&fy>=q[1]+.9&&fy<q[1]+9){P.vy=Math.max(P.vy,6.5);P.fallY=P.y}
   for(const m of this.mobs.concat(this.animals)){const p=m.mesh.position;if(Math.floor(p.x)===q[0]&&Math.floor(p.z)===q[2]&&p.y>=q[1]+.9&&p.y<q[1]+9)m.vy=Math.max(m.vy||0,6.5)}}
  const bt=this.get(P.x,fy-.2,P.z);if(BELT[bt]&&P.onGround!==false){const fb=Math.floor(fy-.2);if(this._kin.has(KEY(fx,fb,fz))){const d=BELT[bt],nx=P.x+d[0]*dt*2.4,nz=P.z+d[1]*dt*2.4;
    if(!this.solidAt(nx,fy+.1,nz)&&!this.solidAt(nx,fy+1.1,nz)){P.x=nx;P.z=nz}}}
  for(const m of this.mobs.concat(this.animals)){const p=m.mesh.position,t=this.get(p.x,p.y-.2,p.z);if(BELT[t]&&this._kin.has(KEY(Math.floor(p.x),Math.floor(p.y-.2),Math.floor(p.z)))){const d=BELT[t],nx=p.x+d[0]*dt*2.4,nz=p.z+d[1]*dt*2.4;if(!this.solidAt(nx,p.y+.1,nz)){p.x=nx;p.z=nz}}}
  this.spinTick(dt)};
/* spinning parts get a turning cross on top so the rotation shows */
V.spinTick=function(dt){const M=this._spin,live=new Set(),P=this.pl;
  for(const k of this._kin){const[x,y,z]=k.split(",").map(Number),t=this.get(x,y,z);if(!(t===1302||t===1303||t===1304||t===1305||t===1306||t===1301))continue;if(Math.abs(x-P.x)>16||Math.abs(z-P.z)>16)continue;live.add(k);
   let g=M.get(k);if(!g){g=new THREE.Group();const c=t===1306?0xdfe8f0:t===1303?0x7a5a32:0xb8a070;for(let i=0;i<(t===1303?4:2);i++){const b=new THREE.Mesh(new THREE.BoxGeometry(t===1303?1.15:.95,.06,.14),new THREE.MeshLambertMaterial({color:c}));b.rotation.y=i*Math.PI/(t===1303?4:2);g.add(b)}
    g.position.set(x+.5,y+1.035,z+.5);this.scene.add(g);M.set(k,g)}g.rotation.y+=dt*(t===1306?9:t===1303?1.6:3)}
  for(const[k,g]of M)if(!live.has(k)){this.scene.remove(g);g.traverse(o=>{if(o.geometry)o.geometry.dispose()});M.delete(k)}};
/* BatBoxes: which sources feed each one (worked out with the scan) */
V.batScan=function(){const L=this._L||{},m=new Map(),g=(x,y,z)=>this.get(x,y,z);for(const b of L[1313]||[]){const Q=[b],seen=new Set([KEY(...b)]);let gen=0,n=0;
  while(Q.length&&n<300){const c=Q.shift();n++;const t=g(...c);if(t===1311&&(this.mst(...c).burn>0))gen+=10;if(t===1312&&this.dim==="o"&&(this._day??1)>.35&&this.top(c[0],c[2])===c[1])gen+=4;
   for(const d of N6){const X=c[0]+d[0],Y=c[1]+d[1],Z=c[2]+d[2],k=KEY(X,Y,Z);if(seen.has(k)||!ELEC[g(X,Y,Z)])continue;seen.add(k);Q.push([X,Y,Z])}}m.set(KEY(...b),gen)}this._bgen=m};
/* redstone: levers, torches, blocks and pressed plates power dust; lamps light, pistons push and doors open beside it */
V.redTick=function(){const L=this._L||{},g=(x,y,z)=>this.get(x,y,z),P=this.pl,pw=new Set();const srcs=[...(L[1361]||[]),...(L[1362]||[]),...(L[1363]||[])];
  for(const q of L[1364]||[]){const[x,y,z]=q;let on=Math.floor(P.x)===x&&Math.floor(P.z)===z&&Math.abs(P.y-1.62-y)<.6;if(!on)for(const m of this.mobs.concat(this.animals)){const p=m.mesh.position;if(Math.floor(p.x)===x&&Math.floor(p.z)===z&&Math.abs(p.y-y)<.6){on=true;break}}
   const s=this.mst(x,y,z),was=!!s.on;s.on=on?1:0;if(on!==was)beep(on?600:400,300,.04,"square",.03);if(on)srcs.push(q)}
  for(const s of srcs)pw.add(KEY(...s));const Q=[];for(const s of srcs)for(const d of N6){const X=s[0]+d[0],Y=s[1]+d[1],Z=s[2]+d[2];if(g(X,Y,Z)===1352){const k=KEY(X,Y,Z);if(!pw.has(k)){pw.add(k);Q.push([X,Y,Z,15])}}}
  while(Q.length){const[x,y,z,n]=Q.shift();if(n<=1)continue;for(const[a,b]of N4)for(const dy of[0,1,-1]){const X=x+a,Y=y+dy,Z=z+b;if(g(X,Y,Z)!==1352)continue;const k=KEY(X,Y,Z);if(pw.has(k))continue;pw.add(k);Q.push([X,Y,Z,n-1])}}
  const powered=(x,y,z)=>N6.some(d=>pw.has(KEY(x+d[0],y+d[1],z+d[2])));
  for(const q of(L[1355]||[]).concat(L[1356]||[])){const on=powered(...q),t=g(...q);if(on&&t===1355){this.set(...q,1356);this.remeshAround(q[0],q[2])}else if(!on&&t===1356){this.set(...q,1355);this.remeshAround(q[0],q[2])}}
  for(const q of L[1357]||[]){const[x,y,z]=q,on=powered(x,y,z),up=g(x,y+1,z),k=KEY(x,y,z);
   if(on&&up!==1358){const b=this.B[up];if(!up||(b&&b.h>=0&&!b.liquid&&!g(x,y+2,z))){if(up)this.set(x,y+2,z,up);this.set(x,y+1,z,1358);this.remeshAround(x,z);beep(220,160,.1,"square",.04);this._pist.add(k)}}
   else if(!on&&up===1358){this.set(x,y+1,z,0);this.remeshAround(x,z);beep(180,140,.1,"square",.04);this._pist.delete(k)}}
  /* doors beside a powered spot open, and close again when the power goes */
  const want=new Set();for(const k of pw){const[x,y,z]=k.split(",").map(Number);for(const d of N6){const X=x+d[0],Y=y+d[1],Z=z+d[2],t=g(X,Y,Z),b=this.B[t];if(b&&b.door&&b.pair){const ly=b.door==="hi"?Y-1:Y;want.add(KEY(X,ly,Z))}}}
  for(const k of want){const[x,y,z]=k.split(",").map(Number),t=g(x,y,z),b=this.B[t];if(b&&b.pair&&t===b.pair[0]){this.set(x,y,z,b.pair[2]);this.set(x,y+1,z,b.pair[3]);this._rsDoor.add(k);this.remeshAround(x,z);beep(500,300,.08,"triangle",.04)}}
  for(const k of[...this._rsDoor])if(!want.has(k)){const[x,y,z]=k.split(",").map(Number),t=g(x,y,z),b=this.B[t];if(b&&b.pair&&t===b.pair[2]){this.set(x,y,z,b.pair[0]);this.set(x,y+1,z,b.pair[1]);this.remeshAround(x,z)}this._rsDoor.delete(k)}
  for(const k of pw)if(Math.random()<.06){const[x,y,z]=k.split(",").map(Number);if(g(x,y,z)===1352)this.puff(x+.5,y+.2,z+.5,0xff2a1a,1,.15)}};

/* ---------- the minimap: the ground round the player, creatures as dots ---------- */
V.miniTick=function(dt){const G=this.mg();let c=this.hud.querySelector("#vxMini");if(!G.mini){if(c)c.remove();return}
  this._miniT-=dt;if(this._miniT>0&&c)return;this._miniT=.8;
  if(!c){c=document.createElement("canvas");c.id="vxMini";c.width=c.height=96;c.style.cssText="position:absolute;left:10px;top:calc(62px + var(--safe-top,0px));width:92px;height:92px;border:2px solid #000;border-radius:6px;image-rendering:pixelated;opacity:.88;pointer-events:none;z-index:4;background:#000";this.hud.appendChild(c)}
  const x=c.getContext("2d"),P=this.pl,px=Math.floor(P.x),pz=Math.floor(P.z),R=24,cc=this._mcc||(this._mcc={}),ac=this.atlasCanvas&&this.atlasCanvas.getContext("2d");
  const col=t=>{if(cc[t])return cc[t];const b=this.B[t];if(!b||!ac)return"#000";const tl=b.t[0],d=ac.getImageData(tl%16*16,(tl>>4)*16,16,16).data;let r=0,g2=0,bl=0,n=0;for(let i=0;i<d.length;i+=4)if(d[i+3]>100){r+=d[i];g2+=d[i+1];bl+=d[i+2];n++}n=n||1;
   if(t===1||t===5)return cc[t]="rgb(90,150,60)";return cc[t]="rgb("+(r/n|0)+","+(g2/n|0)+","+(bl/n|0)+")"};
  const y0=Math.min(this.SH-1,Math.floor(P.y)+(this.dim==="n"?2:24));
  for(let i=0;i<R*2;i++)for(let j=0;j<R*2;j++){const X=px-R+i,Z=pz-R+j;let y=y0,t=0;while(y>0&&!(t=this.get(X,y,Z)))y--;x.fillStyle=t?col(t):"#000";x.fillRect(i*2,j*2,2,2)}
  x.fillStyle="#ff3030";for(const m of this.mobs){const q=m.mesh.position,i=q.x-px+R,j=q.z-pz+R;if(i>=0&&j>=0&&i<R*2&&j<R*2)x.fillRect(i*2-2,j*2-2,4,4)}
  x.fillStyle="#fff";for(const a of this.animals){const q=a.mesh.position,i=q.x-px+R,j=q.z-pz+R;if(i>=0&&j>=0&&i<R*2&&j<R*2)x.fillRect(i*2-1,j*2-1,3,3)}
  x.fillStyle="#ffe040";for(const v of this.villages||[]){const i=v.x-px+R,j=v.z-pz+R;if(i>=0&&j>=0&&i<R*2&&j<R*2)x.fillRect(i*2-3,j*2-3,6,6)}
  x.save();x.translate(R*2,R*2);x.rotate(-P.yaw+Math.PI);x.fillStyle="#fff";x.strokeStyle="#000";x.beginPath();x.moveTo(0,-7);x.lineTo(5,5);x.lineTo(0,2);x.lineTo(-5,5);x.closePath();x.fill();x.stroke();x.restore()};

/* ---------- the main tick ---------- */
V.modTick=function(dt){dt=Math.min(dt,.1);const P=this.pl;this.puffTick(dt);this.projTick(dt);this.fishTick(dt);
  if(this._eyes)for(let i=this._eyes.length-1;i>=0;i--){const e=this._eyes[i];e.t+=dt;e.b.position.x+=e.vx*dt;e.b.position.z+=e.vz*dt;e.b.position.y+=(e.t<.8?3:-4)*dt;e.b.rotation.y+=dt*5;if(Math.random()<dt*20)this.puff(e.b.position.x,e.b.position.y,e.b.position.z,0x9a4aff,1,.2);if(e.t>1.6){this.scene.remove(e.b);this._eyes.splice(i,1)}}
  if(this._kx){const nx=P.x+this._kx*dt,nz=P.z+this._kz*dt;if(!this.solidAt(nx,P.y-1,nz)&&!this.solidAt(nx,P.y-.2,nz)){P.x=nx;P.z=nz}this._kx*=.85;this._kz*=.85;if(Math.abs(this._kx)<.2)this._kx=this._kz=0}
  if((this._slowT||0)>NOW()&&!P.vy){/* a stray's frost arrow: the player drags */}
  this._scanT-=dt;if(this._scanT<=0){this._scanT=.25;this.modScan();this.batScan();this.redTick()}
  this.machTick(dt);
  if(this.hud){this.miniTick(dt);if(this.dim==="d"){if(!this.menu)this.waveTick(dt);this.time=this.DAYLEN*.2}}
  /* silverfish creep out round a stronghold */
  if(this.dim==="o"&&!this.creative){this._sfT=(this._sfT||0)+dt;if(this._sfT>5){this._sfT=0;const G=this.mg();for(const s of G.sh)if(Math.hypot(s.x-P.x,s.z-P.z)<22&&P.y<s.y+10){if(this.mobs.filter(m=>m.kind==="silverfish").length<4){const x=Math.floor(P.x+rand(-5,5)),z=Math.floor(P.z+rand(-5,5));let y=Math.floor(P.y-1.6);if(!this.solidAt(x,y,z)&&this.solidAt(x,y-1,z))this.mspawn("silverfish",x,y,z)}break}}}
  if(this._mBoss&&!this.mobs.includes(this._mBoss)){this.bossBar(null);this._mBoss=null}};

/* ---------- world decoration: new ores, vis crystals, flowers by biome, great trees ---------- */
const FLW={0:[1367,1368,1369,1370,1371,1372,1375],3:[1374,1373,1378,1367],4:[1374,1370,1372],5:[1378,1378,1374],7:[1366,1366,1379,1365],8:[1376,1371,1373,1365],9:[1378,1377],10:[1378,1373],1:[1377],6:[1377],2:[]};
V.modDeco=function(x0,z0){const ore=(t,n,maxY,size)=>{for(let i=0;i<n;i++){if(n-i<1&&Math.random()>n-i)break;let x=x0+randi(0,15),y=randi(1,maxY),z=z0+randi(0,15);for(let k=0;k<size;k++){if(this.get(x,y,z)===3)this.set(x,y,z,t);x+=randi(-1,1);y+=randi(-1,1);z+=randi(-1,1)}}};
  ore(1353,2,16,6);ore(1334,1.1,30,4);ore(1343,.45,10,3);ore(1344,.45,10,3);
  if(Math.random()<.45)for(let k=0;k<6;k++){const x=x0+randi(1,14),z=z0+randi(1,14);for(let y=4;y<26;y++)if(this.get(x,y,z)===0&&this.get(x,y-1,z)===3){this.set(x,y,z,1320);break}}
  let bi=0;try{bi=this.colH(x0+8,z0+8)[1]}catch(e){}const F=FLW[bi]||FLW[0];
  if(F.length)for(let c=0;c<(bi===7||bi===8?3:2);c++){if(Math.random()<.35)continue;const f=pick(F),cx=x0+randi(3,12),cz=z0+randi(3,12);for(let k=0;k<randi(3,7);k++){const x=cx+randi(-2,2),z=cz+randi(-2,2),y=this.top(x,z);if(this.get(x,y,z)===1&&!this.get(x,y+1,z))this.set(x,y+1,z,f)}}
  if((bi===3||bi===10)&&Math.random()<.05){const x=x0+randi(5,10),z=z0+randi(5,10),y=this.top(x,z);if(this.get(x,y,z)===1){const H=randi(10,13);for(let k=1;k<=H;k++)for(const[a,b]of[[0,0],[1,0],[0,1],[1,1]])this.set(x+a,y+k,z+b,1321);
    for(let i=-4;i<=5;i++)for(let j=-4;j<=5;j++)for(let k=H-3;k<=H+3;k++){const d=Math.hypot(i-.5,j-.5,(k-H)*1.4);if(d<4.6&&!this.get(x+i,y+k,z+j)&&Math.random()<.9)this.set(x+i,y+k,z+j,5)}}}
  if([0,4,8].includes(bi)&&Math.random()<.025){const x=x0+randi(5,10),z=z0+randi(5,10),y=this.top(x,z);if(this.get(x,y,z)===1){const H=randi(6,8);for(let k=1;k<=H;k++)this.set(x,y+k,z,1323);
    for(let i=-3;i<=3;i++)for(let j=-3;j<=3;j++)for(let k=H-2;k<=H+2;k++){if(Math.hypot(i,j,(k-H)*1.3)<3.3&&!this.get(x+i,y+k,z+j))this.set(x+i,y+k,z+j,1324)}this.set(x+2,y+1,z,1320)}}};

/* ---------- the stronghold grows corridors, a library, a fountain room and cells ---------- */
V.modStronghold=function(x,y,z){const G=this.mg(),wx=x+(this._ox||0),wz=z+(this._oz||0);if(!G.sh.some(s=>Math.abs(s.x-wx)<4&&Math.abs(s.z-wz)<4))G.sh.push({x:wx,y,z:wz});
  const W=()=>Math.random()<.3?32:36;
  const hall=(dx,dz)=>{for(let k=5;k<=15;k++)for(let w=-2;w<=2;w++)for(let h=0;h<=4;h++){const X=x+dx*k+(dz?w:0),Z=z+dz*k+(dx?w:0),e=Math.abs(w)===2||h===0||h===4;this.set(X,y+h,Z,e?W():0)}
   for(const k of[8,13])this.set(x+dx*k+(dz?1:0),y+3,z+dz*k+(dx?1:0),7)};
  const room=(cx,cz,fn)=>{for(let i=-4;i<=4;i++)for(let j=-4;j<=4;j++)for(let h=0;h<=6;h++){const e=Math.abs(i)===4||Math.abs(j)===4||h===0||h===6;this.set(cx+i,y+h,cz+j,e?W():0)}fn(cx,cz)};
  hall(1,0);room(x+20,z,(cx,cz)=>{for(let i=-3;i<=3;i++)for(let j=-3;j<=3;j++)for(let h=1;h<=4;h++)if((Math.abs(i)===3||Math.abs(j)===3)&&!(Math.abs(j)<=1&&i===-3))this.set(cx+i,y+h,cz+j,23);this.set(cx,y+1,cz,1351);this.set(cx,y+5,cz,43);for(let h=1;h<=3;h++)for(let j=-1;j<=1;j++)this.set(cx-4,y+h,cz+j,0)});
  hall(-1,0);room(x-20,z,(cx,cz)=>{for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++){this.set(cx+i,y+1,cz+j,Math.abs(i)===2||Math.abs(j)===2?36:10)}this.set(cx,y+1,cz,36);this.set(cx,y+2,cz,36);this.set(cx,y+3,cz,1215);for(let h=1;h<=3;h++)for(let j=-1;j<=1;j++)this.set(cx+4,y+h,cz+j,0);for(const[a,b]of[[-3,-3],[3,3]])this.set(cx+a,y+1,cz+b,1366)});
  hall(0,1);room(x,z+20,(cx,cz)=>{for(const a of[-3,0,3]){for(let h=1;h<=3;h++)for(let j=1;j<=3;j++)this.set(cx+a+(a?Math.sign(a)*0:1),y+h,cz+j,0);for(let h=1;h<=3;h++)this.set(cx+a,y+h,cz+1,251)}this.set(cx,y+5,cz,7);for(let h=1;h<=3;h++)for(let i=-1;i<=1;i++)this.set(cx+i,y+h,cz-4,0)});
  /* the walls of the corridors open into the main room */
  for(const[dx,dz]of[[1,0],[-1,0],[0,1]])for(let w=-1;w<=1;w++)for(let h=1;h<=3;h++)this.set(x+dx*5+(dz?w:0),y+h,z+dz*5+(dx?w:0),0)};

/* ---------- villages: a watchtower, a house with a balcony, a windmill, a fountain square, a flower garden and a market ---------- */
V.modVillage=function(o){const{at,house,fill,F,vx,vz}=o,gy=o.gy,R=Math.random,FL=[1365,1366,1367,1368,1369,1370,1371,1372,1373,1374,1376];
  const flowers=(x0,z0,w,d,y)=>{for(let i=0;i<w;i++)for(let j=0;j<d;j++){this.set(x0+i,y,z0+j,2);this.set(x0+i,y+1,z0+j,FL[(i*3+j*5+((x0*7)&15))%FL.length])}};
  if(R()<.8)at(-33,-22,5,5,()=>{const y=gy(),x0=vx-33,z0=vz-22;for(let h=1;h<=10;h++)for(let i=0;i<5;i++)for(let j=0;j<5;j++){const cn=(i===0||i===4)&&(j===0||j===4);if(cn)continue;const e=i===0||i===4||j===0||j===4;
     this.set(x0+i,y+h,z0+j,e?((h===3||h===7)&&(i===2||j===2)?19:(h%4===0?12:36)):(h===5?6:0))}
    for(let i=-1;i<=5;i++)for(let j=-1;j<=5;j++){const e=i===-1||i===5||j===-1||j===5;if(e&&(i+j)%2===0)this.set(x0+i,y+11,z0+j,36);if(i>=0&&i<=4&&j>=0&&j<=4)this.set(x0+i,y+10,z0+j,36)}
    this.set(x0+2,y+1,z0+4,287);this.set(x0+2,y+2,z0+4,288);this.set(x0+2,y+12,z0+2,1215);this.set(x0+1,y+11,z0+1,48);for(let h=1;h<=4;h++)this.set(x0+3,y+h,z0+1,0);for(let h=1;h<=4;h++)this.set(x0+3,y+h+4,z0+1,0);
    for(let k=1;k<=4;k++)this.set(x0+1,y+k,z0+3-((k-1)%3),270);this.set(x0+1,y+5,z0+1,0);this.set(x0+1,y+5,z0+2,0);flowers(x0-1,z0+5,2,1,y)});
  if(R()<.85)at(26,-28,7,6,()=>{const y=gy(),x0=vx+26,z0=vz-28;house(x0,z0,y,7,6,"s","spruce");const top=this._hTop||y+3;
    for(let i=1;i<=5;i++){this.set(x0+i,top-2,z0+6,252);this.set(x0+i,top-1,z0+7,251)}this.set(x0+1,top-1,z0+6,251);this.set(x0+5,top-1,z0+6,251);this.set(x0+1,top,z0+7,0);
    for(const i of[1,5])F("flowerpot",x0+i,y+1,z0+7,0);flowers(x0,z0+7,1,1,y);flowers(x0+6,z0+7,1,1,y)});
  if(R()<.75)at(-33,14,5,5,()=>{const y=gy(),x0=vx-33,z0=vz+14;for(let h=1;h<=7;h++)for(let i=0;i<5;i++)for(let j=0;j<5;j++){const cn=(i===0||i===4)&&(j===0||j===4),e=i===0||i===4||j===0||j===4;if(cn&&h>2)continue;
     this.set(x0+i,y+h,z0+j,e?(h<=2?12:(h===4&&(i===2||j===2)?19:6)):0)}for(let i=0;i<5;i++)for(let j=0;j<5;j++)if(!((i===0||i===4)&&(j===0||j===4)))this.set(x0+i,y+8,z0+j,226);this.set(x0+2,y+9,z0+2,226);
    this.set(x0+2,y+1,z0+4,287);this.set(x0+2,y+2,z0+4,288);const hx=x0+2,hy=y+6,hz=z0-1;this.set(hx,hy,hz,4);
    for(let k=1;k<=4;k++){this.set(hx+k,hy,hz,k===4?6:47);this.set(hx-k,hy,hz,k===4?6:47);this.set(hx,hy+k,hz,k===4?6:47);if(hy-k>y)this.set(hx,hy-k,hz,47)}F("barrel",x0+5,y+1,z0+1,0);this.set(x0+5,y+1,z0+3,45)});
  if(R()<.85)at(6,26,7,7,()=>{const y=gy(),x0=vx+6,z0=vz+26;fill(x0,y,z0,x0+6,y,z0+6,36);for(let i=1;i<=5;i++)for(let j=1;j<=5;j++){const e=i===1||i===5||j===1||j===5;if(e)this.set(x0+i,y+1,z0+j,36);else this.set(x0+i,y,z0+j,10)}
    this.set(x0+3,y,z0+3,36);this.set(x0+3,y+1,z0+3,36);this.set(x0+3,y+2,z0+3,36);this.set(x0+3,y+3,z0+3,1215);for(const[a,b]of[[0,0],[6,0],[0,6],[6,6]])this.set(x0+a,y+1,z0+b,FL[(a+b)%FL.length]);
    F("bench",x0+3,y+1,z0-1,0);F("bench",x0+3,y+1,z0+7,0)});
  if(R()<.7)at(-20,28,9,6,()=>{const y=gy(),x0=vx-20,z0=vz+28;for(let i=0;i<9;i++)for(let j=0;j<6;j++){const e=i===0||i===8||j===0||j===5;if(e){if(!(j===0&&i===4))this.set(x0+i,y+1,z0+j,1379)}else{this.set(x0+i,y,z0+j,(j===2||j===3)&&i%2?286:2);if(!((j===2||j===3)&&i%2))this.set(x0+i,y+1,z0+j,FL[(i+j*2)%FL.length])}}
    this.set(x0+4,y+1,z0+2,0);this.set(x0+4,y+1,z0+3,0);F("bench",x0+4,y+1,z0+3,0)});
  if(R()<.75)at(16,27,9,4,()=>{const y=gy(),x0=vx+16,z0=vz+27;const stall=(sx,wool,ware)=>{for(const[a,b]of[[0,0],[2,0],[0,2],[2,2]])for(let h=1;h<=2;h++)this.set(sx+a,y+h,z0+b,251);for(let a=0;a<3;a++)for(let b=0;b<3;b++)this.set(sx+a,y+3,z0+b,(a+b)%2?47:wool);this.set(sx+1,y+1,z0,ware);F("barrel",sx+1,y+1,z0+2,0)};
    stall(x0,48,39);stall(x0+3,93,40);stall(x0+6,1003||48,45)})};

/* ---------- the plants: each tuft is turned and sized a little differently (see the mesher) ---------- */

/* ---------- panels: Mods (kit, Dungeons, the End, minimap, creatures, guide), ME terminal, enchanting ---------- */
const BTN=(k,t,on)=>'<button data-k="'+k+'" style="margin:3px;padding:7px 10px;border:2px solid #000;border-radius:6px;background:'+(on?"#3e6b2e":"#2e2e34")+';color:#fff;font:600 12px monospace;cursor:pointer">'+t+'</button>';
const KITB=[1300,1301,1302,1303,1304,1305,1306,1307,1311,1312,1313,1314,1315,1316,1320,1321,1322,1323,1324,1325,1326,1327,1328,1329,1330,1331,1332,1333,1334,1335,1340,1341,1343,1344,1345,1346,1347,1348,
 1350,1351,1352,1353,1355,1357,1360,1362,1363,1364,1365,1366,1367,1368,1369,1370,1371,1372,1373,1374,1375,1376,1377,1378,1379,1380,1381,1382];
const KITI=[1400,1401,1402,1403,1404,1405,1406,1407,1408,1409,1410,1411,1412,1413,1414,1415,1416,1417,1418,1419,1420,1421,1422,1423,1427,1428,1430,1431,1432,1433,1434,1435,1437,1438,1439,1440,1441,1442,1443];
V.modPanel=function(p){const G=this.mg(),d=this.dim||"o";let h;
  if(this.menu==="modme"){const a=this._meAt,net=a?this.meNet(...a):null;
   h='<div class="w" style="max-height:82vh;overflow:auto"><h3>💾 ME '+T("Terminal","Terminal")+'<button data-k="close">✕</button></h3>';
   if(!net||!net.ctrl)h+='<p>'+T("No ME controller joined to this terminal. Join them with ME cable.","Bu terminale bağlı ME denetleyici yok. ME kablosuyla bağla.")+'</p>';
   else{const used=Object.values(G.me).reduce((a,b)=>a+b,0);h+='<p>'+T("Storage","Depo")+': '+used+' / '+net.cap+' · '+net.drives+' '+T("drives","sürücü")+'</p>'+BTN("medep",T("Store held stack","Eldekini depola"))+BTN("medepall",T("Store all but the hotbar","Hızlı çubuk dışındakileri depola"))+
    '<div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(64px,1fr));gap:6px;margin-top:8px">'+Object.keys(G.me).filter(k=>G.me[k]>0).map(k=>'<button data-k="metake" data-id="'+k+'" title="'+this.nameOf(+k)+'" style="position:relative;background:#8b8b8b;border:2px solid;border-color:#373737 #fff #fff #373737;padding:4px"><img src="'+this.icon3(+k)+'" style="width:36px;height:36px;image-rendering:pixelated"><b style="position:absolute;right:3px;bottom:1px;color:#fff;text-shadow:1px 1px 0 #000">'+G.me[k]+'</b></button>').join("")+'</div>'}
   h+='</div>'}
  else if(this.menu==="modench"){const id=this.held(),e=G.ench[id]||{},can=TOOLD[id]!=null||TOOLT[id]||(id>=110&&id<=123)||(id>=420&&id<=438);
   h='<div class="w"><h3>✦ '+T("Enchanting","Büyüleme")+'<button data-k="close">✕</button></h3>'+(id?'<p><img src="'+this.icon3(id)+'" style="width:32px;vertical-align:middle"> '+this.nameOf(id)+'</p>':'');
   if(!can)h+='<p>'+T("Hold a sword, pickaxe or tool to enchant it.","Büyülemek için elinde kılıç, kazma ya da alet tut.")+'</p>';
   else{h+='<p style="font-size:12px;opacity:.8">'+T("Each level costs lapis blocks (free in creative).","Her seviye lapis blok ister (yaratıcıda bedava).")+'</p>';for(const k of["s","e","f"]){const lv=e[k]||0;if(lv>=3){h+='<div>'+T(ENCH[k][0],ENCH[k][1])+' III ✓</div>';continue}h+=BTN("ench_"+k,T(ENCH[k][0],ENCH[k][1])+" "+["I","II","III"][lv]+" · "+(lv+1)+" "+T("lapis","lapis"))}}
   h+='</div>'}
  else if(this.menu==="modguide"){h='<div class="w" style="max-height:82vh;overflow:auto;font-size:13px;line-height:1.45"><h3>📖 '+T("Mods guide","Mod rehberi")+'<button data-k="back">✕</button></h3>'+[
    ["⚙️ Create",T("A water wheel beside water or a hand crank (tap it) turns shafts, cogs and casings joined to it. Turning millstones grind ores, encased fans lift you, belts carry you.","Suyun yanındaki su çarkı ya da el krankı (dokun) bağlı mil, dişli ve kasaları döndürür. Dönen değirmen taşı cevher öğütür, fan seni kaldırır, bant taşır.")],
    ["⚡ IndustrialCraft",T("Generators burn coal or wood, solar panels work under open sky by day, BatBoxes store the rest. Cables join them to the macerator (2 dusts per ore) and the electric furnace (instant smelting).","Jeneratör kömür ya da odun yakar, güneş paneli gündüz açık gökte çalışır, pil kutusu fazlasını saklar. Kablolar onları öğütücüye (cevher başına 2 toz) ve elektrikli fırına (anında pişirme) bağlar.")],
    ["🜁 Thaumcraft",T("Break vis crystals in caves for vis shards. The arcane workbench makes wands and the thaumometer. Feed the crucible vis shards, then iron for thaumium, coal for diamonds.","Mağaralardaki vis kristallerini kırıp vis parçası topla. Gizemli tezgâh asa ve taumometre yapar. Potaya vis parçası, sonra demir (taumiyum) ya da kömür (elmas) at.")],
    ["🔥 Tinkers' Construct",T("Cobalt and ardite lie deep (diamond pickaxe). Melt them in the smeltery controller (seared bricks), alloy manyullyn, and forge hammers (3x3), the excavator, the lumber axe and the broadsword.","Kobalt ve ardit derindedir (elmas kazma). Eritme fırını denetleyicisinde erit, manyullin yap; çekiç (3x3), kazıcı, oduncu baltası ve geniş kılıç dök.")],
    ["💾 Applied Energistics",T("Certus quartz ore gives crystals. A controller, drives with storage cells and a terminal joined by ME cable make one shared store.","Sertus kuvars cevheri kristal verir. Denetleyici, hücre takılı sürücüler ve terminal ME kablosuyla bağlanınca ortak bir depo olur.")],
    ["🔴 "+T("Redstone","Kızıltaş"),T("Levers, redstone torches, blocks and pressure plates power dust. Powered dust lights lamps, pushes pistons and opens doors.","Şalter, kızıltaş meşalesi, blok ve basınç plakası tozu besler. Beslenen toz lambayı yakar, pistonu iter, kapıyı açar.")],
    ["🐉 "+T("The End","End"),T("The dragon heals from the crystals on the pillars. Break them, then strike when it swoops or lands. Eyes of ender point to a stronghold.","Ejderha sütunlardaki kristallerden iyileşir. Önce onları kır, sonra dalışta ya da indiğinde vur. Ender gözü kaleyi gösterir.")],
    ["⚔️ Dungeons",T("An isometric arena with waves of foes, elites, a fire drake every 5th wave and a dragon every 10th. Emeralds buy gear in the Mods menu. Walk into the gate to go home.","Dalga dalga düşman, seçkinler, her 5. dalgada ateş ejderi ve her 10. dalgada ejderha olan izometrik arena. Zümrütle Mods menüsünden teçhizat al. Eve dönmek için kapıdan geç.")],
    ["🎣 "+T("Also","Ayrıca"),T("Campfires cook raw food, the enchanting table adds sharpness, efficiency and fortune, the fishing rod catches fish and treasure, and the minimap sits top left.","Kamp ateşi çiğ yemeği pişirir, büyü masası keskinlik, verimlilik ve servet ekler, olta balık ve hazine tutar, mini harita sol üsttedir.")]
   ].map(([a,b])=>'<p><b>'+a+'</b><br>'+b+'</p>').join("")+'<p style="font-size:11px;opacity:.7">'+T("Tinkers' Construct style art: Tinkers' Construct, MIT licence, SlimeKnights. Everything else was drawn for this game.","Tinkers' Construct tarzı çizimler: Tinkers' Construct, MIT lisansı, SlimeKnights. Geri kalan her şey bu oyun için çizildi.")+'</p></div>'}
  else{const kinds=Object.keys(MS).filter(k=>k!=="crystal");
   h='<div class="w" style="max-height:84vh;overflow:auto"><h3>🧪 Mods<button data-k="back">✕</button></h3>'+
    '<p style="font-size:12px;opacity:.8">'+T("Everything new, ready to try.","Yeni her şey, denemeye hazır.")+'</p>'+
    BTN("kit","🎒 "+T("Get the mod kit","Mod kitini al"))+BTN("guide","📖 "+T("Guide","Rehber"))+BTN("mini","🗺 "+T("Minimap","Mini harita")+(G.mini?" ✓":""),G.mini)+
    '<h4 style="margin:10px 0 4px">⚔️ Dungeons · '+T("best wave","en iyi dalga")+' '+(G.dBest||0)+'</h4>'+(d==="d"?BTN("leave","🏠 "+T("Leave Dungeons","Zindanlardan çık")):d==="o"?BTN("enter","⚔️ "+T("Enter Dungeons","Zindanlara gir")):'<p style="font-size:12px">'+T("Go back to the Overworld to enter Dungeons.","Zindanlara girmek için Dünya'ya dön.")+'</p>')+
    (d==="o"?BTN("end","🐉 "+T("Go to the End (dragon)","End'e git (ejderha)")):"")+(d==="e"&&G.dragonDead?BTN("redragon","🐉 "+T("Summon the dragon again","Ejderhayı yeniden çağır")):"")+
    '<h4 style="margin:10px 0 4px">💎 '+T("Emerald shop","Zümrüt dükkânı")+' · '+(this.inv[1439]||0)+'</h4>'+[[106,8,3],[1415,1,6],[1416,1,10],[1441,1,8],[1442,1,8],[1443,1,8],[1401,1,9],[1438,1,20]].map(([id,n,c])=>BTN("buy_"+id+"_"+n+"_"+c,this.nameOf(id)+(n>1?" ×"+n:"")+" · "+c+"💎")).join("")+
    '<h4 style="margin:10px 0 4px">👾 '+T("Creatures (tap to call one)","Yaratıklar (çağırmak için dokun)")+'</h4>'+kinds.map(k=>BTN("spawn_"+k,mname(k))).join("")+'</div>'}
  p.innerHTML=h;p.classList.add("on");
  p.onclick=e=>{const b=e.target.closest("[data-k]");if(!b)return;const k=b.dataset.k;beep(600,600,.03,"square",.03);
   if(k==="close"){this.closePanel();return}if(k==="back"){this.menu="menu";this.renderPanel();return}
   if(k==="kit"){for(const id of KITB)this.give(id,id>=1365&&id<=1379?8:16);for(const id of KITI)this.give(id,/ingot|dust|crystal|shard|quartz|alloy|plate|emerald|scale|pearl|bone/i.test(this.I[id])?16:1);this.give(101,32);this.give(44,9);toast("🎒 "+T("Mod kit added to your inventory","Mod kiti envanterine eklendi"));this.drawHud();return}
   if(k==="guide"){this.menu="modguide";this.renderPanel();return}
   if(k==="mini"){G.mini=G.mini?0:1;this.mgSave();this._miniT=0;this.renderPanel();return}
   if(k==="enter"){this.closePanel();this.travel("d");return}if(k==="leave"){this.closePanel();this.travel("d");return}if(k==="end"){this.closePanel();this.travel("e");return}
   if(k==="redragon"){G.dragonDead=0;this.mgSave();this.closePanel();this.endFight();return}
   if(k.startsWith("buy_")){const[,id,n,c]=k.split("_").map(Number);if((this.inv[1439]||0)<c){toast("💎 "+T("Not enough emeralds","Yetersiz zümrüt"));return}this.inv[1439]-=c;if(this.inv[1439]<=0){delete this.inv[1439];const i=this.hot.indexOf(1439);if(i>=0)this.hot[i]=0}this.give(id,n);beep(700,1000,.15,"triangle",.05);this.renderPanel();return}
   if(k.startsWith("spawn_")){const kind=k.slice(6),P=this.pl,a=P.yaw,x=Math.floor(P.x-Math.sin(a)*5),z=Math.floor(P.z-Math.cos(a)*5),y=this.top(x,z)+1;const m=this.mspawn(kind,x,MS[kind].fly?y+(kind==="dragon"?10:kind==="drake"?6:3):y,z);
    if(kind==="dragon"||kind==="drake"){m.cx=x;m.cz=z;m.gy=y;m.alt=y+(kind==="dragon"?12:8);m.R=kind==="dragon"?16:9}this.closePanel();return}
   if(k==="medep"||k==="medepall"){const net=this._meAt&&this.meNet(...this._meAt);if(!net||!net.ctrl)return;const used=Object.values(G.me).reduce((a,b)=>a+b,0);let free=net.cap-used;
    const ids=k==="medep"?[this.held()].filter(Boolean):Object.keys(this.inv).map(Number).filter(i=>!this.hot.includes(i));for(const id of ids){const n=Math.min(free,this.inv[id]||0);if(n<=0)continue;this.inv[id]-=n;if(this.inv[id]<=0){delete this.inv[id];const i=this.hot.indexOf(id);if(i>=0)this.hot[i]=0}G.me[id]=(G.me[id]||0)+n;free-=n}
    if(free<=0)toast("💾 "+T("Storage full: add cells to the drives","Depo dolu: sürücülere hücre ekle"));this.drawHud();this.renderPanel();return}
   if(k==="metake"){const id=+b.dataset.id,n=Math.min(64,G.me[id]||0);if(n>0){G.me[id]-=n;if(G.me[id]<=0)delete G.me[id];this.give(id,n)}this.renderPanel();return}
   if(k.startsWith("ench_")){const t=k.slice(5),id=this.held(),e=G.ench[id]=G.ench[id]||{},lv=(e[t]||0)+1;if(!this.creative){if((this.inv[44]||0)<lv){toast("✦ "+T("Needs "+lv+" lapis blocks","Gerekli lapis blok: "+lv));return}this.inv[44]-=lv;if(this.inv[44]<=0){delete this.inv[44];const i=this.hot.indexOf(44);if(i>=0)this.hot[i]=0}}
    e[t]=lv;this.mgSave();beep(800,1400,.3,"sine",.05);toast("✦ "+this.nameOf(id));this.drawHud();this.renderPanel();return}}};
V.meNet=function(x,y,z){const g=(a,b,c)=>this.get(a,b,c),Q=[[x,y,z]],seen=new Set([KEY(x,y,z)]);let ctrl=0,cap=0,drives=0,n=0;
  while(Q.length&&n<600){const c=Q.shift();n++;const t=g(...c);if(t===1330)ctrl=1;if(t===1331){drives++;for(const id of this.mst(...c).cells||[])cap+=CELL[id]||0}
   for(const d of N6){const X=c[0]+d[0],Y=c[1]+d[1],Z=c[2]+d[2],k=KEY(X,Y,Z);if(seen.has(k)||!ME[g(X,Y,Z)])continue;seen.add(k);Q.push([X,Y,Z])}}return{ctrl,cap,drives}};
V.modHide=HIDE;
})(Voxel);

/* ================= VoxelCraft Dungeons: an isometric action mode of its own =================
   A run through stages of rooms at different heights, joined by stairs and ramps. Made for the phone first:
   a stick on the left, coloured pixel buttons on the right (keys and mouse work too). Everything here is drawn
   in code for VoxelCraft: names, models, pictures. */
const VxDg=(()=>{
const TT=(e,t)=>typeof tr==="function"?tr(e,t):e;
const R=Math.random,rr=(a,b)=>a+R()*(b-a),ri=(a,b)=>Math.floor(rr(a,b+1)),pk=a=>a[(R()*a.length)|0],cl=(v,a,b)=>Math.max(a,Math.min(b,v));
/* ---- gear: kind m(elee) r(anged) a(rmour) f (artifact) p(otion) ---- */
const G={
 sword:{k:"m",n:["Iron Sword","Demir Kılıç"],c:"#d8dde6",dmg:6,reach:2.2,cd:.45,arc:110,max:2,d:["A steady blade.","Dengeli bir kılıç."]},
 cutlass:{k:"m",n:["Corsair Cutlass","Korsan Palası"],c:"#e8c35a",dmg:4.5,reach:2,cd:.28,arc:100,max:2,d:["Quick, light cuts.","Hızlı, hafif kesikler."]},
 scythe:{k:"m",n:["Soul Scythe","Ruh Tırpanı"],c:"#7af5e4",dmg:7,reach:2.9,cd:.7,arc:210,max:99,soul:1,d:["Wide sweep. Kills fill Soul Energy; when full it bursts around you.","Geniş savuruş. Öldürmeler Ruh Enerjisi doldurur; dolunca etrafında patlar."]},
 axe:{k:"m",n:["Echo Axe","Yankı Baltası"],c:"#b07cff",dmg:13,reach:2.4,cd:1,arc:110,max:3,spin:3,d:["Slow and heavy. Every 3rd swing spins all around and throws foes back.","Yavaş ve ağır. Her 3. vuruş etrafında döner, düşmanları savurur."]},
 gaunt:{k:"m",n:["Storm Gauntlets","Fırtına Eldivenleri"],c:"#59c8ff",dmg:2.5,reach:1.7,cd:.17,arc:90,max:1,chain:5,d:["Very fast punches. Every 5th hit sends lightning to 2 more foes.","Çok hızlı yumruklar. Her 5. vuruş 2 düşmana yıldırım sıçratır."]},
 bow:{k:"r",n:["Short Bow","Kısa Yay"],c:"#c98a4a",dmg:6,cd:.6,shots:1,d:["One arrow at a time.","Tek tek ok atar."]},
 xbow:{k:"r",n:["Frost Crossbow","Buz Arbaleti"],c:"#a8e8ff",dmg:5,cd:1.1,shots:3,frost:1,d:["Three bolts in a fan. Hit foes move and attack 40% slower for 3 s.","Yelpaze gibi 3 ok. Vurulanlar 3 sn %40 yavaşlar."]},
 tunic:{k:"a",n:["Leather Tunic","Deri Yelek"],c:"#9a6a3c",c2:"#6b4626",dr:.1,d:["10% less damage.","%10 daha az hasar."]},
 guard:{k:"a",n:["Redstone Guard","Kızıltaş Zırhı"],c:"#a9adb6",c2:"#ff2d3a",dr:.35,thorns:.3,spd:-.1,glow:1,d:["+35% damage reduction, hurts attackers back, -10% speed.","+%35 hasar azaltma, saldırana hasar yansıtır, -%10 hız."]},
 walker:{k:"a",n:["Shadow Walker Robe","Gölge Gezgini Cübbesi"],c:"#4a2470",c2:"#a35cff",dr:.05,spd:.25,roll:.4,hood:1,d:["+25% speed, roll ready 40% sooner.","+%25 hız, yuvarlanma %40 daha erken hazır."]},
 weaver:{k:"a",n:["Soul Weaver Armor","Ruh Dokuyucu Zırhı"],c:"#e9e2cf",c2:"#2fe0c8",dr:.15,soulx:.5,artcd:.25,d:["+50% Soul Energy, artifacts ready 25% sooner.","+%50 Ruh Enerjisi, eserler %25 daha erken hazır."]},
 hunter:{k:"a",n:["Hunter Vest","Avcı Yeleği"],c:"#7a5a32",c2:"#3d8a3a",dr:.12,rng:.3,ammo:20,d:["+30% ranged damage, +20 arrows.","+%30 menzilli hasar, +20 ok."]},
 cloak:{k:"f",n:["Shadow Cloak","Gölge Pelerini"],c:"#8a5cff",cd:18,d:["4 s unseen. The first blow out of it deals 3x.","4 sn görünmezlik. Ardından ilk vuruş 3 kat."]},
 totem:{k:"f",n:["Healing Totem","Şifa Totemi"],c:"#5cff7a",cd:22,d:["A green circle that heals you for 10 s.","10 sn iyileştiren yeşil bir halka."]},
 orb:{k:"f",n:["Gravity Orb","Çekim Küresi"],c:"#c45cff",cd:15,d:["Pulls nearby foes to one spot for 2 s.","Yakındaki düşmanları 2 sn tek noktaya çeker."]},
 boots:{k:"f",n:["Swift Boots","Hızlı Çizmeler"],c:"#ffd23a",cd:12,d:["Run 60% faster for 4 s.","4 sn %60 daha hızlı koş."]},
 potion:{k:"p",n:["Health Potion","Can İksiri"],c:"#ff4d7a",d:["Heals half your health.","Canının yarısını doldurur."]}};
/* ---- foes ---- */
const F={
 walker:{n:"Rotwalker",hp:18,spd:2.2,dmg:5,reach:1.3,cd:1.1,c:"#5f8a4a",c2:"#3b5a6e",h:1.8},
 skitter:{n:"Skitter",hp:10,spd:4.2,dmg:3,reach:1.2,cd:.8,c:"#3a2f2a",c2:"#d0262c",h:.7,wide:1},
 gloop:{n:"Gloop",hp:16,spd:1.8,dmg:4,reach:1.2,cd:1,c:"#6fd04a",c2:"#2f7a22",h:1,blob:1,split:1},
 archer:{n:"Bonestring",hp:12,spd:2.4,dmg:4,reach:8,cd:1.8,c:"#e6e2d4",c2:"#8a8578",h:1.8,ranged:1},
 imp:{n:"Cinder Imp",hp:14,spd:3,dmg:6,reach:7,cd:2.2,c:"#ff6a2a",c2:"#ffd23a",h:1.2,ranged:1,fire:1},
 brute:{n:"Stone Brute",hp:60,spd:1.6,dmg:12,reach:1.8,cd:1.8,c:"#8a8f96",c2:"#4a4e55",h:2.6,big:1},
 wisp:{n:"Frost Wisp",hp:12,spd:3.4,dmg:4,reach:6,cd:2,c:"#bff2ff",c2:"#59c8ff",h:1,ranged:1,float:1,frostshot:1}};
const ST=[
 {n:["Mossy Halls","Yosunlu Salonlar"],fl:["#5d6b52","#4f5d46","#6b7a5c"],wl:"#5a5e57",acc:"#6fd04a",fog:0x0f1a12,foes:["walker","skitter","gloop"],boss:"brute"},
 {n:["Frost Crypt","Buz Mahzeni"],fl:["#9fb6c8","#8aa3b8","#b7cad8"],wl:"#6c7f92",acc:"#9fe8ff",fog:0x0d1826,foes:["walker","archer","wisp"],boss:"brute"},
 {n:["Ember Depths","Kor Derinlikleri"],fl:["#5a3a32","#4a2e28","#6e463a"],wl:"#3a2a28",acc:"#ff7a2a",fog:0x1e0a06,foes:["imp","skitter","walker"],boss:"brute",lava:1},
 {n:["Sky Ruins","Gök Harabeleri"],fl:["#c9c2a8","#b8b096","#d6cfb4"],wl:"#9a947e",acc:"#c45cff",fog:0x1a1430,foes:["archer","gloop","imp","wisp"],boss:"brute"}];
let S=null; // the running game
const save=()=>{try{localStorage.setItem("vxDg",JSON.stringify({own:S.own,eq:S.eq,em:S.em,best:S.best}))}catch(e){}};
const load=()=>{let o={};try{o=JSON.parse(localStorage.getItem("vxDg")||"{}")}catch(e){}return o};
/* ---- little pixel pictures for the gear (drawn on a 16x16 grid) ---- */
const icon=(id,sz)=>{const c=document.createElement("canvas");c.width=c.height=16;const x=c.getContext("2d"),g=G[id],P=(col,rs)=>{x.fillStyle=col;for(const r of rs)x.fillRect(...r)};const k=g.k,a=g.c,b=g.c2||"#3a2a1a",dk="#2a1e14";
 if(id==="sword"||id==="cutlass"){for(let i=0;i<9;i++)P(a,[[5+i,10-i,2,2]]);P("#fff",[[12,2,1,1]]);P(dk,[[3,11,5,2],[4,12,2,3]]);P("#e8c35a",[[2,10,1,4]])}
 else if(id==="scythe"){P(dk,[[4,3,2,12]]);P(a,[[5,2,9,2],[11,4,3,2],[12,6,2,2]]);P("#fff",[[6,2,3,1]])}
 else if(id==="axe"){P(dk,[[7,3,2,12]]);P(a,[[3,2,4,6],[9,2,4,6],[2,3,1,4],[13,3,1,4]]);P("#e6d0ff",[[4,3,1,4],[11,3,1,4]])}
 else if(id==="gaunt"){P(a,[[3,5,10,8]]);P("#2a6fa8",[[3,11,10,2],[4,5,2,3],[7,5,2,3],[10,5,2,3]]);P("#fff7a0",[[12,1,1,3],[11,3,2,1],[13,2,1,2]])}
 else if(id==="bow"){P(a,[[4,2,2,2],[3,4,2,8],[4,12,2,2]]);P("#eee",[[6,3,1,10]]);P("#ddd",[[6,8,7,1]]);P("#aaa",[[13,7,1,3]])}
 else if(id==="xbow"){P("#7a5a32",[[7,3,2,11]]);P(a,[[2,5,12,2],[2,7,2,1],[12,7,2,1]]);P("#fff",[[8,1,1,3]])}
 else if(k==="a"){P(a,[[3,2,10,12],[1,2,3,5],[12,2,3,5]]);P(b,[[6,4,4,2],[5,8,6,1]]);P("rgba(0,0,0,.35)",[[3,13,10,1]]);if(g.hood)P(a,[[4,0,8,3]])}
 else if(id==="cloak"){P(a,[[4,2,8,12],[3,6,10,8]]);P("#2a1640",[[6,3,4,4]]);P("#fff",[[7,5,1,1],[9,5,1,1]])}
 else if(id==="totem"){P("#7a5a32",[[6,2,4,12]]);P(a,[[5,3,6,2],[5,8,6,2]]);P("#fff",[[7,5,1,1],[9,5,1,1]])}
 else if(id==="orb"){P(a,[[4,4,8,8],[3,5,10,6],[5,3,6,10]]);P("#f2d0ff",[[5,5,2,2]])}
 else if(id==="boots"){P(a,[[4,4,3,8],[9,4,3,8],[3,10,5,3],[9,10,5,3]]);P("#fff",[[2,6,2,1],[1,8,2,1]])}
 else if(k==="p"){P("#ddd",[[7,1,2,2]]);P("#bbb",[[6,3,4,2]]);P(a,[[4,5,8,9],[5,4,6,11]]);P("#fff",[[5,6,1,3]])}
 c.style.width=c.style.height=(sz||32)+"px";c.style.imageRendering="pixelated";return c};
/* ---- a soft pixel texture to colour blocks with ---- */
let TEX=null;const tex=()=>{if(TEX)return TEX;const c=document.createElement("canvas");c.width=c.height=16;const x=c.getContext("2d");for(let i=0;i<16;i++)for(let j=0;j<16;j++){const v=200+((R()*55)|0)-(i===0||j===0?40:0)+(i===15||j===15?-25:0);x.fillStyle="rgb("+v+","+v+","+v+")";x.fillRect(i,j,1,1)}TEX=new THREE.CanvasTexture(c);TEX.magFilter=TEX.minFilter=THREE.NearestFilter;TEX.generateMipmaps=false;return TEX};
const lam=(col,o)=>new THREE.MeshLambertMaterial(Object.assign({color:col},o||{}));
const bx=(g,w,h,d,col,x,y,z,o)=>{const m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),typeof col==="object"?col:lam(col,o));m.position.set(x,y,z);g.add(m);return m};
/* ---- the level: a grid of floor heights (-9 = wall or nothing) ---- */
function genLevel(st){const N=72,H=new Int8Array(N*N).fill(-9),at=(x,z)=>x>=0&&z>=0&&x<N&&z<N?H[z*N+x]:-9,set=(x,z,v)=>{if(x>0&&z>0&&x<N-1&&z<N-1)H[z*N+x]=v};
 const rooms=[];let cx=8,cz=8;const nR=6+st%3;
 for(let i=0;i<nR;i++){const w=ri(7,12),d=ri(7,12),h=i===0?0:cl(rooms[i-1].h+ri(-1,2),0,4);let x0,z0,tries=0;
  do{const dir=pk([[1,0],[0,1],[1,1]]);x0=cl(cx+dir[0]*ri(10,16)-(w>>1),2,N-w-2);z0=cl(cz+dir[1]*ri(10,16)-(d>>1),2,N-d-2);tries++}while(i>0&&tries<30&&rooms.some(r=>x0<r.x+r.w+3&&x0+w+3>r.x&&z0<r.z+r.d+3&&z0+d+3>r.z));
  if(i===0){x0=4;z0=4}const r={x:x0,z:z0,w,d,h};rooms.push(r);cx=x0+(w>>1);cz=z0+(d>>1);
  for(let x=x0;x<x0+w;x++)for(let z=z0;z<z0+d;z++)set(x,z,h);
  /* a raised platform or a sunken pit inside some rooms, with steps */if(i>0&&w>8&&d>8&&R()<.6){const px=x0+2+ri(0,w-7),pz=z0+2+ri(0,d-7),ph=h+(R()<.5?1:-1);if(ph>=0)for(let x=px;x<px+3;x++)for(let z=pz;z<pz+3;z++)set(x,z,ph)}
  if(i>0){const a=rooms[i-1],ax=a.x+(a.w>>1),az=a.z+(a.d>>1),bxx=cx,bzz=cz,path=[];let x=ax,z=az;while(x!==bxx){path.push([x,z]);x+=Math.sign(bxx-x)}while(z!==bzz){path.push([x,z]);z+=Math.sign(bzz-z)}path.push([x,z]);
   path.forEach(([px,pz],k)=>{const hh=Math.round(a.h+(r.h-a.h)*k/Math.max(1,path.length-1));for(let ox=-1;ox<=1;ox++)for(let oz=-1;oz<=1;oz++){const inA=px+ox>=a.x&&px+ox<a.x+a.w&&pz+oz>=a.z&&pz+oz<a.z+a.d,inB=px+ox>=r.x&&px+ox<r.x+r.w&&pz+oz>=r.z&&pz+oz<r.z+r.d;if(!inA&&!inB)set(px+ox,pz+oz,hh)}})}}
 /* smooth any step taller than one block */for(let k=0;k<4;k++)for(let x=1;x<N-1;x++)for(let z=1;z<N-1;z++){const h=at(x,z);if(h<0)continue;for(const[dx,dz]of[[1,0],[0,1],[-1,0],[0,-1]]){const n=at(x+dx,z+dz);if(n>=0&&n-h>1)set(x+dx,z+dz,h+1)}}
 return{N,H,at,rooms}}
function buildWorld(){const st=ST[S.stage%ST.length],L=S.L=genLevel(S.stage),sc=S.scene=new THREE.Scene();sc.background=new THREE.Color(st.fog);sc.fog=new THREE.Fog(st.fog,60,110);
 sc.add(new THREE.HemisphereLight(0xdfe8ff,0x302820,.75));const sun=new THREE.DirectionalLight(0xfff2dd,.75);sun.position.set(20,40,8);sc.add(sun);
 const cols={fl:st.fl.map(c=>new THREE.Color(c)),wl:new THREE.Color(st.wl),acc:new THREE.Color(st.acc)},boxes=[];
 const {N,at}=L;for(let x=0;x<N;x++)for(let z=0;z<N;z++){const h=at(x,z);
  if(h>=0){const lo=Math.min(h,...[[1,0],[0,1],[-1,0],[0,-1]].map(([a,b])=>{const n=at(x+a,z+b);return n<0?h:n}))-1;for(let y=Math.max(-1,lo);y<=h;y++)boxes.push([x,y,z,y===h?pk(cols.fl):cols.wl.clone().multiplyScalar(.8)])}
  else{let nb=-9,camSide=false;for(const[a,b]of[[1,0],[0,1],[-1,0],[0,-1],[1,1],[-1,-1],[1,-1],[-1,1]]){const n=at(x+a,z+b);if(n>nb)nb=n;if(n>=0&&(a<0||b<0)&&!(a>0||b>0))camSide=true}
   if(nb<0)continue;/* walls on the camera's side stay one block high so nothing hides the fight */const top=nb+(camSide?1:3);for(let y=nb;y<=top;y++)boxes.push([x,y,z,y===top&&!camSide?cols.wl.clone().multiplyScalar(1.15):cols.wl.clone()])}}
 const im=new THREE.InstancedMesh(new THREE.BoxGeometry(1,1,1),lam(0xffffff,{map:tex()}),boxes.length),M=new THREE.Matrix4();boxes.forEach((b,i)=>{M.makeTranslation(b[0]+.5,b[1]+.5,b[2]+.5);im.setMatrixAt(i,M);im.setColorAt(i,b[3])});sc.add(im);
 if(st.lava){const lv=new THREE.Mesh(new THREE.PlaneGeometry(400,400),new THREE.MeshBasicMaterial({color:0xff5a1a}));lv.rotation.x=-Math.PI/2;lv.position.y=-2.2;sc.add(lv)}
 /* torches along the rooms, chests with lids, the exit gate */S.lights=[];L.rooms.forEach((r,i)=>{for(const[x,z]of[[r.x,r.z],[r.x+r.w-1,r.z+r.d-1]]){const t=new THREE.Group();bx(t,.15,.6,.15,"#6b4626",0,.3,0);bx(t,.22,.22,.22,new THREE.MeshBasicMaterial({color:st.acc}),0,.7,0);t.position.set(x+.5,r.h+1,z+.5);sc.add(t)}
  if(i<3){const pl=new THREE.PointLight(cols.acc,1.2,14,1.5);pl.position.set(r.x+r.w/2,r.h+3,r.z+r.d/2);sc.add(pl)}
  if(i>0&&i<L.rooms.length-1&&R()<.75)S.chests.push(chest(r.x+1+ri(0,r.w-3)+.5,r.h+1,r.z+1+ri(0,r.d-3)+.5))});
 const last=L.rooms[L.rooms.length-1],gate=new THREE.Group();bx(gate,.4,3,.4,st.wl,-1.2,1.5,0);bx(gate,.4,3,.4,st.wl,1.2,1.5,0);bx(gate,2.8,.4,.4,st.wl,0,3.1,0);const pm=new THREE.MeshBasicMaterial({color:st.acc,transparent:true,opacity:.0});S.portal=bx(gate,2,2.6,.15,pm,0,1.4,0);gate.position.set(last.x+last.w/2,last.h+1,last.z+1.2);sc.add(gate);S.gate={x:gate.position.x,z:gate.position.z,y:last.h+1};
 /* foes room by room, a boss in the last one */L.rooms.forEach((r,i)=>{if(i===0)return;const n=i===L.rooms.length-1?2:ri(2,4)+Math.min(3,S.stage);for(let k=0;k<n;k++)spawn(pk(st.foes),r.x+1+R()*(r.w-2),r.z+1+R()*(r.d-2),r.h+1);if(i===L.rooms.length-1)S.boss=spawn(st.boss,last.x+last.w/2,last.z+last.d/2,last.h+1,1)});
 S.player=playerModel();sc.add(S.player.g);const r0=L.rooms[0];S.p={x:r0.x+3,z:r0.z+3,y:r0.h+1,vy:0,yaw:0};
 S.cam=new THREE.OrthographicCamera(-1,1,1,-1,.1,300);resize()}
function chest(x,y,z){const g=new THREE.Group();const wd=lam("#8a5a2a"),ir=lam("#3a3a42"),gd=lam("#ffd23a");bx(g,.9,.5,.65,wd,0,.25,0);bx(g,.92,.08,.67,ir,0,.42,0);const lid=new THREE.Group();lid.position.set(0,.5,-.32);bx(lid,.9,.25,.65,wd,0,.12,.32);bx(lid,.92,.06,.67,ir,0,.02,.32);bx(lid,.14,.16,.06,gd,0,.04,.66);g.add(lid);g.position.set(x,y,z);S.scene.add(g);return{g,lid,x,z,y,open:0,t:0}}
/* ---- models: the player wears the armour's colours; weapons are blocky shapes in the hand ---- */
function playerModel(){const g=new THREE.Group(),U={};const skin=lam("#c99a72"),hair=lam("#4a2e1a");const hd=new THREE.Group();hd.position.y=1.5;g.add(hd);bx(hd,.5,.5,.5,skin,0,.25,0);bx(hd,.52,.16,.52,hair,0,.44,0);bx(hd,.08,.08,.02,"#1a1a2a",-.11,.26,.26);bx(hd,.08,.08,.02,"#1a1a2a",.11,.26,.26);
 U.body=bx(g,.5,.62,.28,"#4a7ac8",0,1.13,0);U.arms=[-.34,.34].map(x=>{const p=new THREE.Group();p.position.set(x,1.42,0);g.add(p);bx(p,.18,.6,.2,"#4a7ac8",0,-.28,0);bx(p,.17,.14,.19,skin,0,-.55,0);return p});
 U.legs=[-.12,.12].map(x=>{const p=new THREE.Group();p.position.set(x,.82,0);g.add(p);bx(p,.22,.62,.24,"#3a3a5a",0,-.31,0);bx(p,.23,.14,.27,"#2a1e14",0,-.56,.02);return p});
 U.hd=hd;U.hold=new THREE.Group();U.hold.position.set(0,-.6,.08);U.arms[1].add(U.hold);U.wear=[];return{g,U}}
function dress(){const P=S.player,U=P.U,a=G[S.eq.a];U.wear.forEach(m=>m.parent&&m.parent.remove(m));U.wear=[];const m1=lam(a.c,{map:tex()}),m2=a.glow?new THREE.MeshBasicMaterial({color:a.c2}):lam(a.c2);const W=(p,...q)=>U.wear.push(bx(p,...q));
 W(P.g,.56,.68,.34,m1,0,1.13,0);W(P.g,.2,.08,.36,m2,0,1.2,.01);U.arms.forEach(p=>W(p,.22,.34,.24,m1,0,-.14,0));U.legs.forEach(p=>W(p,.26,.34,.28,m1,0,-.18,0));
 if(a.hood)W(U.hd,.58,.58,.58,m1,0,.3,-.03);else W(U.hd,.56,.18,.56,m1,0,.47,0);if(a.glow){W(P.g,.1,.1,.06,m2,-.15,1.3,.18);W(P.g,.1,.1,.06,m2,.15,1.3,.18)}if(a.k==="a"&&S.eq.a==="hunter")W(P.g,.16,.5,.12,lam("#6b4626"),.15,1.25,-.22);
 U.hold.children.slice().forEach(c=>U.hold.remove(c));const w=S.eq.m,gm=G[w],c=lam(gm.c),dk=lam("#3a2a1a"),h=U.hold;
 if(w==="sword"||w==="cutlass"){bx(h,.08,.08,.3,dk,0,0,.05);bx(h,.26,.06,.06,lam("#e8c35a"),0,0,.22);bx(h,.08,.06,.85,c,0,0,.66)}
 else if(w==="scythe"){bx(h,.06,.06,1.5,dk,0,0,.4);bx(h,.08,.55,.08,c,0,.27,1.12);bx(h,.08,.08,.25,c,0,.52,1)}
 else if(w==="axe"){bx(h,.07,.07,1.1,dk,0,0,.35);bx(h,.1,.5,.35,c,0,0,.85)}
 else if(w==="gaunt"){U.arms.forEach(p=>{const q=bx(p,.24,.22,.25,c,0,-.55,0);U.wear.push(q)})}}
function foeModel(k,boss){const f=F[k],g=new THREE.Group(),a=lam(f.c),b=lam(f.c2),s=boss?1.6:1;const U={};
 if(f.blob){U.body=bx(g,.9,.8,.9,lam(f.c,{transparent:true,opacity:.85}),0,.4,0);bx(g,.4,.35,.4,b,0,.35,0);bx(g,.1,.1,.02,"#111",-.2,.55,.46);bx(g,.1,.1,.02,"#111",.2,.55,.46)}
 else if(f.wide){U.body=bx(g,.8,.4,.9,a,0,.45,0);bx(g,.5,.4,.4,a,0,.5,.55);bx(g,.08,.08,.02,b,-.12,.58,.76);bx(g,.08,.08,.02,b,.12,.58,.76);U.legs=[];for(let i=0;i<4;i++)for(const sd of[-1,1]){const l=bx(g,.7,.08,.08,a,sd*.6,.35,.3-i*.22);l.rotation.z=sd*.35;U.legs.push(l)}}
 else if(f.float){U.body=bx(g,.6,.6,.6,new THREE.MeshBasicMaterial({color:f.c,transparent:true,opacity:.8}),0,1.2,0);bx(g,.3,.3,.3,new THREE.MeshBasicMaterial({color:f.c2}),0,1.2,.2)}
 else{const H=f.h,bw=f.big?.9:.48;U.body=bx(g,bw,H*.36,bw*.55,a,0,H*.6,0);const hd=bx(g,f.big?.6:.44,f.big?.5:.44,f.big?.55:.44,f.big?b:a,0,H*.86,f.big?.12:0);bx(hd,.08,.06,.02,f.fire?"#fff":k==="walker"?"#111":"#2a0000",-.1,.02,.23);bx(hd,.08,.06,.02,f.fire?"#fff":k==="walker"?"#111":"#2a0000",.1,.02,.23);
  U.arms=[-1,1].map(sd=>{const p=new THREE.Group();p.position.set(sd*(bw/2+.1),H*.75,0);g.add(p);bx(p,f.big?.3:.14,H*.36,f.big?.3:.16,f.big?a:b,0,-H*.17,0);if(k==="walker")p.rotation.x=-1.3;return p});
  U.legs=[-1,1].map(sd=>{const p=new THREE.Group();p.position.set(sd*bw*.25,H*.42,0);g.add(p);bx(p,f.big?.32:.18,H*.42,f.big?.32:.2,b,0,-H*.21,0);return p});
  if(k==="archer"){const bw2=new THREE.Group();bw2.position.set(0,-H*.32,.1);U.arms[1].add(bw2);bx(bw2,.05,.7,.05,"#8a6236",0,0,.05)}if(f.fire)bx(g,.5,.15,.5,new THREE.MeshBasicMaterial({color:"#ffd23a"}),0,H+.1,0)}
 g.scale.setScalar(s);return{g,U}}
function spawn(k,x,z,y,boss){const f=F[k],m=foeModel(k,boss);m.g.position.set(x,y,z);S.scene.add(m.g);const hp=f.hp*(1+S.stage*.35)*(boss?6:1);const e={k,f,m,x,z,y,hp,max:hp,cd:rr(.5,1.5),slow:0,boss:!!boss,kx:0,kz:0,ph:R()*6,hit:0};S.foes.push(e);return e}
/* ---- stats from what is worn ---- */
const stat=()=>{const a=G[S.eq.a];return{dr:a.dr||0,thorns:a.thorns||0,spd:1+(a.spd||0),roll:1-(a.roll||0),soul:1+(a.soulx||0),art:1-(a.artcd||0),rng:1+(a.rng||0),ammo:40+(a.ammo||0)}};
/* ---- the run ---- */
function newRun(keepStage){const o=load(),own=o.own||["sword","bow","tunic","potion","scythe","axe","gaunt","xbow","guard","walker","weaver","hunter","cloak","totem","orb"];
 S.own=own;S.eq=o.eq||{m:"sword",r:"bow",a:"tunic",f:["cloak","totem","orb"]};S.em=o.em||0;S.best=o.best||0;if(!keepStage)S.stage=0;S.foes=[];S.shots=[];S.fx=[];S.chests=[];S.drops=[];S.boss=null;S.cool={atk:0,rng:0,roll:0,pot:0,f:[0,0,0]};S.combo=0;S.soul=0;S.inv=0;S.crit=0;S.speedT=0;S.rollT=0;S.totems=[];S.orbs=[];
 if(S.scene)S.scene.traverse(o=>{if(o.geometry)o.geometry.dispose()});buildWorld();dress();const st=stat();S.hp=S.max=40;S.ammo=st.ammo;S.pots=3;banner(TT("Stage ","Bölüm ")+(S.stage+1)+": "+TT(...ST[S.stage%ST.length].n))}
function banner(t){const b=S.ui.querySelector(".bn");b.textContent=t;b.style.opacity=1;clearTimeout(S._bn);S._bn=setTimeout(()=>b.style.opacity=0,2200)}
function hurtFoe(e,n,src){if(e.hp<=0)return;if(S.crit){n*=3;S.crit=0;S.inv=0;fxRing(e.x,e.y+.1,e.z,1.6,0xff3af5,.35)}e.hp-=n;e.hit=.15;if(src){const d=Math.hypot(e.x-src.x,e.z-src.z)||1;const kb=(src.kb||1.2)/(e.boss?3:1);e.kx+=(e.x-src.x)/d*kb*4;e.kz+=(e.z-src.z)/d*kb*4}
 if(e.hp<=0){S.scene.remove(e.m.g);S.kills=(S.kills||0)+1;if(G[S.eq.m].soul||src&&src.soul){S.soul=Math.min(100,S.soul+20*stat().soul);if(S.soul>=100){S.soul=0;soulBurst()}}
  dropAt(e.x,e.y,e.z,e.boss?12:ri(1,3));if(e.f.split&&!e.small)for(let i=0;i<2;i++){const s=spawn("gloop",e.x+rr(-.6,.6),e.z+rr(-.6,.6),e.y);s.hp=s.max=6;s.small=1;s.m.g.scale.setScalar(.55)}
  if(e===S.boss){S.boss=null;banner(TT("The gate is open!","Kapı açıldı!"))}}}
function dropAt(x,y,z,n){for(let i=0;i<n;i++){const m=bx(S.scene,.18,.26,.18,new THREE.MeshBasicMaterial({color:R()<.12?"#ff4d7a":"#3aff7a"}),x+rr(-.6,.6),y+.3,z+rr(-.6,.6));S.drops.push({m,pot:m.material.color.r>.9})}}
function soulBurst(){const p=S.p;fxRing(p.x,p.y+.1,p.z,5,0x7af5e4,.6);for(const e of S.foes)if(Math.hypot(e.x-p.x,e.z-p.z)<5)hurtFoe(e,25,{x:p.x,z:p.z,kb:2});beep(300,80,.5,"sawtooth",.06)}
function fxRing(x,y,z,r,col,life,arc,yaw){const g=new THREE.RingGeometry(r*.86,r,40,1,arc?yaw-arc/2:0,arc||Math.PI*2),m=new THREE.Mesh(g,new THREE.MeshBasicMaterial({color:col,transparent:true,opacity:.45,side:THREE.DoubleSide,depthWrite:false}));m.rotation.x=-Math.PI/2;m.position.set(x,y,z);S.scene.add(m);S.fx.push({m,t:0,life,grow:!arc})}
function bolt(a,b){const g=new THREE.BufferGeometry(),pts=[];for(let i=0;i<=6;i++){const t=i/6;pts.push(a.x+(b.x-a.x)*t+(i%6?rr(-.25,.25):0),a.y+1+(b.y-a.y)*t+(i%6?rr(-.25,.25):0),a.z+(b.z-a.z)*t+(i%6?rr(-.25,.25):0))}g.setAttribute("position",new THREE.Float32BufferAttribute(pts,3));const l=new THREE.Line(g,new THREE.LineBasicMaterial({color:0xbfe8ff,transparent:true}));S.scene.add(l);S.fx.push({m:l,t:0,life:.25})}
/* aim: the nearest foe in front, else the nearest in reach, and the player turns to it */
function aim(reach,arc){const p=S.p;let best=null,bd=1e9;for(const e of S.foes){if(e.hp<=0)continue;const dx=e.x-p.x,dz=e.z-p.z,d=Math.hypot(dx,dz);if(d>reach)continue;let da=Math.abs(((Math.atan2(dx,dz)-p.yaw)+Math.PI*3)%(Math.PI*2)-Math.PI);const sc=d+(da>arc/2?3:0);if(sc<bd){bd=sc;best=e}}if(best)p.yaw=Math.atan2(best.x-p.x,best.z-p.z);return best}
function attack(){if(S.cool.atk>0||S.rollT>0)return;const w=G[S.eq.m],p=S.p;S.cool.atk=w.cd;S.atkT=0;S.combo++;const t=aim(w.reach*1.6,w.arc*Math.PI/180);
 const spin=w.spin&&S.combo%w.spin===0,arc=spin?Math.PI*2:w.arc*Math.PI/180,reach=spin?3.2:w.reach;
 /* a thin white see-through trail shows the swing */fxRing(p.x,p.y+.15,p.z,reach,0xffffff,.22,spin?0:arc,p.yaw);
 const hits=S.foes.filter(e=>{if(e.hp<=0)return false;const dx=e.x-p.x,dz=e.z-p.z,d=Math.hypot(dx,dz);if(d>reach+(e.boss?.8:0))return false;const da=Math.abs(((Math.atan2(dx,dz)-p.yaw)+Math.PI*3)%(Math.PI*2)-Math.PI);return da<=arc/2+.15}).sort((a,b)=>Math.hypot(a.x-p.x,a.z-p.z)-Math.hypot(b.x-p.x,b.z-p.z)).slice(0,spin?99:w.max);
 hits.forEach(e=>hurtFoe(e,w.dmg*(spin?1.2:1),{x:p.x,z:p.z,kb:spin?4:w.spin?1.8:.8,soul:w.soul}));if(hits.length)beep(spin?140:w.chain?700:420,80,.08,"square",.05);else beep(900,600,.04,"triangle",.02);
 if(w.chain&&hits.length){S.hitN=(S.hitN||0)+1;if(S.hitN%w.chain===0){let from=hits[0];const done=new Set([from]);for(let j=0;j<2;j++){let nx=null,nd=5;for(const e of S.foes)if(e.hp>0&&!done.has(e)){const d=Math.hypot(e.x-from.x,e.z-from.z);if(d<nd){nd=d;nx=e}}if(!nx)break;bolt(from,nx);hurtFoe(nx,6,null);done.add(nx);from=nx}beep(1200,200,.2,"sawtooth",.05)}}}
function shoot(){if(S.cool.rng>0||S.rollT>0)return;if(S.ammo<=0){banner(TT("No arrows","Ok yok"));return}const w=G[S.eq.r],p=S.p;S.cool.rng=w.cd;S.ammo--;aim(14,Math.PI*.7);
 for(let i=0;i<w.shots;i++){const a=p.yaw+(i-(w.shots-1)/2)*.21,m=bx(S.scene,.06,.06,.6,w.frost?new THREE.MeshBasicMaterial({color:0xa8e8ff}):lam("#e6d8b8"),p.x,p.y+1.1,p.z);m.rotation.y=a;S.shots.push({m,vx:Math.sin(a)*18,vz:Math.cos(a)*18,t:0,mine:1,dmg:w.dmg*stat().rng,frost:w.frost})}beep(500,900,.06,"triangle",.04)}
function artifact(i){const id=S.eq.f[i];if(!id||S.cool.f[i]>0)return;const p=S.p,g=G[id];S.cool.f[i]=g.cd*stat().art;
 if(id==="cloak"){S.inv=4;S.crit=1;banner(TT("Unseen","Görünmez"))}
 else if(id==="totem"){const t=new THREE.Group();bx(t,.3,1.2,.3,"#7a5a32",0,.6,0);bx(t,.42,.2,.42,new THREE.MeshBasicMaterial({color:0x5cff7a}),0,1.1,0);t.position.set(p.x,p.y,p.z);S.scene.add(t);const ring=new THREE.Mesh(new THREE.RingGeometry(3.2,3.5,40),new THREE.MeshBasicMaterial({color:0x5cff7a,transparent:true,opacity:.5,side:THREE.DoubleSide}));ring.rotation.x=-Math.PI/2;ring.position.set(p.x,p.y+.06,p.z);S.scene.add(ring);S.totems.push({t,ring,x:p.x,z:p.z,life:10})}
 else if(id==="orb"){const e=aim(9,Math.PI*2),x=e?e.x:p.x+Math.sin(p.yaw)*4,z=e?e.z:p.z+Math.cos(p.yaw)*4;const m=new THREE.Mesh(new THREE.SphereGeometry(.45,12,10),new THREE.MeshBasicMaterial({color:0xc45cff,transparent:true,opacity:.85}));m.position.set(x,p.y+1,z);S.scene.add(m);S.orbs.push({m,x,z,life:2})}
 else if(id==="boots"){S.speedT=4}beep(700,1100,.2,"sine",.05)}
function drink(){if(S.cool.pot>0||S.pots<=0||S.hp>=S.max)return;S.pots--;S.cool.pot=10;S.hp=Math.min(S.max,S.hp+S.max/2);fxRing(S.p.x,S.p.y+.1,S.p.z,1.2,0xff4d7a,.5);beep(600,900,.2,"sine",.05)}
function roll(){if(S.cool.roll>0)return;S.cool.roll=1.3*stat().roll;S.rollT=.35;beep(250,150,.08,"triangle",.04)}
function hurtMe(n,src){if(S.rollT>0||S.dead)return;const st=stat();n*=1-st.dr;S.hp-=n;S.flash=.25;if(st.thorns&&src&&src.hp>0)hurtFoe(src,n*st.thorns/(1-st.dr),null);beep(160,60,.15,"sawtooth",.06);if(S.hp<=0){S.dead=1;S.hp=0;banner(TT("You fell. Tap to try again","Düştün. Tekrar dene"));setTimeout(()=>{S.dead=0;S.stage=0;newRun()},2400)}}
/* ---- ground ---- */
const ground=(x,z)=>{const h=S.L.at(Math.floor(x),Math.floor(z));return h<0?null:h+1};
const free=(x,z,y)=>{for(const[a,b]of[[.25,.25],[-.25,.25],[.25,-.25],[-.25,-.25]]){const g=ground(x+a,z+b);if(g==null||g>y+1.05)return false}return true};
function step(dt){const p=S.p,st=stat(),K=S.keys;let mx=S.stick.x,mz=S.stick.y;if(K.has("a")||K.has("arrowleft"))mx-=1;if(K.has("d")||K.has("arrowright"))mx+=1;if(K.has("w")||K.has("arrowup"))mz-=1;if(K.has("s")||K.has("arrowdown"))mz+=1;
 /* the stick is read on the screen: up goes up the screen (toward the far corner) */const ml=Math.hypot(mx,mz);let wx=0,wz=0;if(ml>.12){const n=Math.min(1,ml);wx=(mx-mz)/ml*Math.SQRT1_2*n;wz=(mz+mx)/ml*Math.SQRT1_2*n;p.yaw=Math.atan2(wx,wz)}
 let sp=5*st.spd*(S.speedT>0?1.6:1);if(S.rollT>0){S.rollT-=dt;sp=15;if(ml<.12){wx=Math.sin(p.yaw);wz=Math.cos(p.yaw)}}
 const nx=p.x+wx*sp*dt,nz=p.z+wz*sp*dt;if(free(nx,p.z,p.y))p.x=nx;if(free(p.x,nz,p.y))p.z=nz;const g=ground(p.x,p.z)??p.y;p.y+=(g-p.y)*Math.min(1,dt*14);
 for(const k in S.cool){if(k==="f")S.cool.f=S.cool.f.map(v=>Math.max(0,v-dt));else S.cool[k]=Math.max(0,S.cool[k]-dt)}if(S.inv>0){S.inv-=dt;if(S.inv<=0)S.crit=0}if(S.speedT>0)S.speedT-=dt;if(S.flash>0)S.flash-=dt;
 if(S.hold.atk)attack();if(S.hold.rng)shoot();
 /* the body: walk swing, a strike, a roll, faded while unseen */const U=S.player.U,g2=S.player.g;g2.position.set(p.x,p.y,p.z);g2.rotation.y=p.yaw;S.ph=(S.ph||0)+(ml>.12?dt*sp*2.2:0);const sw=ml>.12?Math.sin(S.ph)*.7:0;U.legs[0].rotation.x=sw;U.legs[1].rotation.x=-sw;U.arms[0].rotation.x=-sw;
 if(S.atkT!=null){S.atkT+=dt;const k=Math.min(1,S.atkT/.25);U.arms[1].rotation.x=-1.6+Math.sin(k*Math.PI)*-.6;U.arms[1].rotation.z=-.9+k*1.6;if(S.atkT>.25)S.atkT=null}else{U.arms[1].rotation.x=sw*.6-.25;U.arms[1].rotation.z=0}
 g2.rotation.x=S.rollT>0?(1-S.rollT/.35)*Math.PI*2:0;g2.traverse(o=>{if(o.material&&o.material.opacity!==undefined){o.material.transparent=S.inv>0;o.material.opacity=S.inv>0?.3:1}});
 /* foes */for(const e of S.foes){if(e.hp<=0)continue;const f=e.f,dx=p.x-e.x,dz=p.z-e.z,d=Math.hypot(dx,dz),sl=e.slow>0?.6:1;e.slow-=dt;e.cd-=dt*sl;if(e.hit>0)e.hit-=dt;
  let ox=0,oz=0;const see=S.inv<=0&&d<14&&Math.abs(p.y-e.y)<4;if(see){if(f.ranged&&d<f.reach*.6){ox=-dx/d;oz=-dz/d}else if(d>(f.ranged?f.reach*.85:f.reach*.8)){ox=dx/d;oz=dz/d}e.yaw=Math.atan2(dx,dz)}
  for(const o of S.orbs){const od=Math.hypot(o.x-e.x,o.z-e.z);if(od<6&&od>.4){ox=(o.x-e.x)/od*2.2;oz=(o.z-e.z)/od*2.2}}
  const v=f.spd*sl,ex=e.x+(ox*v+e.kx)*dt,ez=e.z+(oz*v+e.kz)*dt;e.kx*=Math.pow(.02,dt);e.kz*=Math.pow(.02,dt);const eg=ground(ex,ez);if(eg!=null&&eg<=e.y+1.05){e.x=ex;e.z=ez;e.y+=(eg-e.y)*Math.min(1,dt*10)}
  if(see&&e.cd<=0&&d<=f.reach+(e.boss?.8:0)){e.cd=f.cd*(e.boss?.8:1);if(f.ranged){const a=Math.atan2(dx,dz),m=f.fire?new THREE.Mesh(new THREE.SphereGeometry(.2,8,6),new THREE.MeshBasicMaterial({color:0xff7a2a})):bx(S.scene,.05,.05,.5,f.frostshot?new THREE.MeshBasicMaterial({color:0xbff2ff}):lam("#ddd"),0,0,0);if(f.fire)S.scene.add(m);m.position.set(e.x,e.y+1,e.z);m.rotation.y=a;const sp2=f.fire?8:12;S.shots.push({m,vx:Math.sin(a)*sp2,vz:Math.cos(a)*sp2,t:0,dmg:f.dmg*(1+S.stage*.2),src:e})}else{hurtMe(f.dmg*(1+S.stage*.2)*(e.boss?1.5:1),e);e.lunge=.2}}
  const m=e.m.g;m.position.set(e.x,e.y+(f.float?Math.sin(e.ph+=dt*3)*.2:0),e.z);m.rotation.y=e.yaw||0;const U2=e.m.U;if(U2.legs&&U2.legs.length===2){const s2=Math.sin((e.ph+=dt*6*v/3))*.6;U2.legs[0].rotation.x=s2;U2.legs[1].rotation.x=-s2}if(f.blob)U2.body.scale.y=1+Math.sin(e.ph+=dt*5)*.12;
  m.traverse(o=>{if(o.isMesh&&o.material.emissive)o.material.emissive.setHex(e.hit>0?0x662222:e.slow>0?0x113355:0)})}
 S.foes=S.foes.filter(e=>e.hp>0);
 /* shots */for(let i=S.shots.length-1;i>=0;i--){const s=S.shots[i];s.t+=dt;s.m.position.x+=s.vx*dt;s.m.position.z+=s.vz*dt;const q=s.m.position;let gone=s.t>1.6||ground(q.x,q.z)==null||ground(q.x,q.z)>q.y+.2;
  if(s.mine){for(const e of S.foes)if(e.hp>0&&Math.hypot(e.x-q.x,e.z-q.z)<(e.boss?1.2:.6)){hurtFoe(e,s.dmg,{x:q.x-s.vx*.05,z:q.z-s.vz*.05,kb:.5});if(s.frost)e.slow=3;gone=true;break}}
  else if(Math.hypot(p.x-q.x,p.z-q.z)<.5&&Math.abs(p.y+1-q.y)<1.2){hurtMe(s.dmg,null);gone=true}if(gone){S.scene.remove(s.m);S.shots.splice(i,1)}}
 /* effects */for(let i=S.fx.length-1;i>=0;i--){const x=S.fx[i];x.t+=dt;const k=x.t/x.life;x.m.material.opacity=.45*(1-k);if(x.grow)x.m.scale.setScalar(.4+k*.8);if(k>=1){S.scene.remove(x.m);x.m.geometry.dispose();x.m.material.dispose();S.fx.splice(i,1)}}
 for(let i=S.totems.length-1;i>=0;i--){const t=S.totems[i];t.life-=dt;t.ring.material.opacity=.3+.2*Math.sin(t.life*6);if(Math.hypot(p.x-t.x,p.z-t.z)<3.5)S.hp=Math.min(S.max,S.hp+2*dt);if(t.life<=0){S.scene.remove(t.t);S.scene.remove(t.ring);S.totems.splice(i,1)}}
 for(let i=S.orbs.length-1;i>=0;i--){const o=S.orbs[i];o.life-=dt;o.m.scale.setScalar(1+Math.sin(o.life*20)*.15);if(o.life<=0){S.scene.remove(o.m);S.orbs.splice(i,1)}}
 /* pick-ups, chests, the gate */for(let i=S.drops.length-1;i>=0;i--){const d=S.drops[i],q=d.m.position;q.y+=Math.sin(performance.now()/200+i)*.004;d.m.rotation.y+=dt*3;if(Math.hypot(q.x-p.x,q.z-p.z)<1.2){if(d.pot)S.pots=Math.min(5,S.pots+1);else S.em++;S.scene.remove(d.m);S.drops.splice(i,1);beep(1300,1600,.05,"sine",.03)}}
 for(const c of S.chests){if(!c.open&&Math.hypot(c.x-p.x,c.z-p.z)<1.4){c.open=1;loot(c)}if(c.open&&c.t<1){c.t=Math.min(1,c.t+dt*3);c.lid.rotation.x=-c.t*1.9}}
 if(!S.boss){S.portal.material.opacity=.55+.2*Math.sin(performance.now()/180);if(Math.hypot(S.gate.x-p.x,S.gate.z-p.z)<1.4){S.stage++;S.best=Math.max(S.best,S.stage);save();newRun(true)}}
 /* camera: a true isometric view from the corner, following the player */S.cam.position.set(p.x+20,p.y+24,p.z+20);S.cam.lookAt(p.x,p.y+.5,p.z)}
function loot(c){const extra=["cutlass","boots"].filter(x=>!S.own.includes(x));if(extra.length&&R()<.5){const id=pk(extra);S.own.push(id);banner("✦ "+TT(...G[id].n));save()}else{S.ammo=Math.min(stat().ammo,S.ammo+10);dropAt(c.x,c.y,c.z+.8,ri(3,6));banner(TT("+10 arrows","+10 ok"))}beep(500,900,.25,"square",.04)}
/* ---- screen: canvas, the pixel buttons, the bars ---- */
function resize(){if(!S||!S.cam)return;const w=innerWidth,h=innerHeight,z=S.zoom||(w<h?9:7);S.renderer.setSize(w,h,false);S.cam.left=-z*w/h;S.cam.right=z*w/h;S.cam.top=z;S.cam.bottom=-z;S.cam.updateProjectionMatrix()}
const CSS=`#vxDg{position:fixed;inset:0;z-index:2147483000;background:#000;font:bold 13px monospace;color:#fff;user-select:none;-webkit-user-select:none;touch-action:none;overflow:hidden}
#vxDg canvas.v{position:absolute;inset:0;width:100%;height:100%}
#vxDg .pb{position:absolute;display:flex;align-items:center;justify-content:center;image-rendering:pixelated;border:3px solid #111;box-shadow:inset -4px -4px 0 rgba(0,0,0,.35),inset 4px 4px 0 rgba(255,255,255,.35);color:#fff;text-shadow:2px 2px 0 #000;font:bold 12px monospace;pointer-events:auto}
#vxDg .pb:active,#vxDg .pb.on{box-shadow:inset 4px 4px 0 rgba(0,0,0,.4);transform:translateY(2px)}
#vxDg .pb canvas{width:30px;height:30px}#vxDg .pb i{position:absolute;inset:0;background:rgba(0,0,0,.6);transform-origin:bottom;font-style:normal}
#vxDg .bars{position:absolute;left:50%;bottom:10px;transform:translateX(-50%);display:flex;gap:8px;align-items:flex-end;pointer-events:none}
#vxDg .bar{width:120px;height:14px;border:3px solid #111;background:#2a1a1a;position:relative}#vxDg .bar b{position:absolute;left:0;top:0;bottom:0;background:#e2283a}#vxDg .bar.s b{background:#2fe0c8}#vxDg .bar u{position:absolute;inset:0;text-align:center;font-size:10px;line-height:8px;text-decoration:none}
#vxDg .top{position:absolute;left:10px;top:10px;display:flex;gap:10px;align-items:center;text-shadow:2px 2px 0 #000}
#vxDg .bn{position:absolute;left:0;right:0;top:22%;text-align:center;font-size:22px;text-shadow:3px 3px 0 #000;transition:opacity .5s;opacity:0;pointer-events:none}
#vxDg .stk{position:absolute;left:24px;bottom:24px;width:130px;height:130px;border:3px solid rgba(255,255,255,.35);background:rgba(0,0,0,.25);image-rendering:pixelated}#vxDg .stk b{position:absolute;width:52px;height:52px;left:39px;top:39px;background:#6a6a7a;border:3px solid #111;box-shadow:inset -4px -4px 0 rgba(0,0,0,.35),inset 4px 4px 0 rgba(255,255,255,.3)}
#vxDg .inv{position:absolute;inset:0;background:rgba(10,8,14,.92);display:none;padding:14px;box-sizing:border-box;overflow:auto}
#vxDg .inv .wrap{display:flex;gap:14px;flex-wrap:wrap;justify-content:center}#vxDg .pnl{background:#2b2634;border:3px solid #111;box-shadow:inset 3px 3px 0 #4a4258,inset -3px -3px 0 #18141f;padding:10px}
#vxDg .grid{display:grid;grid-template-columns:repeat(5,52px);gap:6px}#vxDg .sl{width:52px;height:52px;background:#3e3850;border:3px solid #111;box-shadow:inset 3px 3px 0 #18141f;display:flex;align-items:center;justify-content:center;position:relative}
#vxDg .sl.eq{background:#5a4a1e;border-color:#ffd23a}#vxDg .sl.sel{outline:3px solid #fff}#vxDg .sl small{position:absolute;right:2px;bottom:0;font-size:9px}
#vxDg .det{width:230px}#vxDg .det h3{margin:0 0 6px;font-size:15px}#vxDg .det p{font-weight:normal;line-height:1.35}#vxDg .eqs{display:grid;grid-template-columns:repeat(3,52px);gap:6px;margin-top:8px}
#vxDg .mb{display:inline-block;margin:4px 4px 0 0;padding:8px 10px;background:#3a7a3a;border:3px solid #111;box-shadow:inset -3px -3px 0 rgba(0,0,0,.35),inset 3px 3px 0 rgba(255,255,255,.3);color:#fff;font:bold 12px monospace}`;
const btn=(cls,col,x,y,sz,label,ic)=>`<div class="pb ${cls}" style="background:${col};${x<0?"right:"+(-x):"left:"+x}px;bottom:${y}px;width:${sz}px;height:${sz}px">${label||""}<i style="transform:scaleY(0)"></i></div>`;
function ui(){const d=document.createElement("div");d.id="vxDg";const st=document.createElement("style");st.textContent=CSS;d.appendChild(st);const cv=document.createElement("canvas");cv.className="v";d.appendChild(cv);
 const h=document.createElement("div");h.innerHTML=`<div class="top"><div class="pb" data-b="x" style="position:static;background:#7a2a2a;width:40px;height:40px">✕</div><div class="pb" data-b="inv" style="position:static;background:#7a5a2a;width:40px;height:40px"></div><span class="st"></span></div>
<div class="bn"></div><div class="stk"><b></b></div>
${btn("atk","#c8323c",-20,40,84)}${btn("rng","#2f8a3a",-116,28,60)}${btn("rol","#2f6ac8",-28,136,60)}${btn("pot","#c83a7a",-110,104,46)}
${btn("f0","#6a3ab8",-180,20,48)}${btn("f1","#2a9a6a",-180,76,48)}${btn("f2","#9a3ab8",-180,132,48)}
<div class="bars"><div class="bar s"><b></b><u></u></div><div class="bar h"><b></b><u></u></div></div><div class="inv"></div>`;
 while(h.firstChild)d.appendChild(h.firstChild);document.body.appendChild(d);return{d,cv}}
function setIcons(){const q=s=>S.ui.querySelector(s),put=(el,id)=>{if(!el)return;el.querySelectorAll("canvas").forEach(c=>c.remove());if(id)el.insertBefore(icon(id,30),el.firstChild)};put(q(".atk"),S.eq.m);put(q(".rng"),S.eq.r);put(q(".pot"),"potion");S.eq.f.forEach((id,i)=>put(q(".f"+i),id));put(q('[data-b="inv"]'),"tunic");q(".rol").firstChild&&q(".rol").firstChild.nodeType===3||q(".rol").insertAdjacentText("afterbegin","⟳")}
function hud(){const q=s=>S.ui.querySelector(s),cd=(el,v,max)=>{const i=el.querySelector("i");i.style.transform="scaleY("+(max?cl(v/max,0,1):0)+")"};
 q(".bar.h b").style.width=(S.hp/S.max*100)+"%";q(".bar.h u").textContent=Math.ceil(S.hp)+"/"+S.max;q(".bar.s b").style.width=S.soul+"%";q(".bar.s u").textContent=TT("SOUL","RUH");
 cd(q(".atk"),S.cool.atk,G[S.eq.m].cd);cd(q(".rng"),S.cool.rng,G[S.eq.r].cd);cd(q(".rol"),S.cool.roll,1.3*stat().roll);cd(q(".pot"),S.cool.pot,10);S.eq.f.forEach((id,i)=>{if(id)cd(q(".f"+i),S.cool.f[i],G[id].cd*stat().art)});
 q(".st").textContent="◆"+S.em+"  ➶"+S.ammo+"  ♥"+S.pots+"  "+TT("Stage","Bölüm")+" "+(S.stage+1)+(S.boss?"  ☠":"");S.ui.style.boxShadow=S.flash>0?"inset 0 0 120px rgba(255,0,0,.6)":""}
/* the gear screen: the figure on the left, the gear grid in the middle, the picked item on the right */
function invOpen(){const v=S.ui.querySelector(".inv");S.paused=1;v.style.display="block";const sel=S.sel||S.eq.m,g=G[sel],eqd=id=>S.eq.m===id||S.eq.r===id||S.eq.a===id||S.eq.f.includes(id);
 v.innerHTML='<div class="wrap"><div class="pnl"><h3 style="margin:0 0 6px">'+TT("Hero","Kahraman")+'</h3><canvas class="fig" width="96" height="160" style="width:144px;height:240px;image-rendering:pixelated"></canvas><div class="eqs"></div><p>'+TT("Damage cut","Hasar azaltma")+" "+Math.round(stat().dr*100)+"%<br>"+TT("Speed","Hız")+" "+Math.round(stat().spd*100)+'%</p></div><div class="pnl"><div class="grid"></div></div><div class="pnl det"><h3></h3><p class="ds"></p><p class="sx"></p><div class="acts"></div><div style="margin-top:12px"><span class="mb" data-a="close" style="background:#5a5a6a">'+TT("Back","Geri")+'</span></div></div></div>';
 const grid=v.querySelector(".grid");S.own.forEach(id=>{const s=document.createElement("div");s.className="sl"+(eqd(id)?" eq":"")+(id===sel?" sel":"");s.style.borderColor=eqd(id)?"":G[id].c;s.appendChild(icon(id,34));s.dataset.id=id;grid.appendChild(s)});
 const eqs=v.querySelector(".eqs");[S.eq.m,S.eq.r,S.eq.a,...S.eq.f].forEach(id=>{const s=document.createElement("div");s.className="sl eq";if(id)s.appendChild(icon(id,34));eqs.appendChild(s)});
 v.querySelector("h3:not(:first-child)")||0;const det=v.querySelector(".det");det.querySelector("h3").textContent=TT(...g.n);det.querySelector(".ds").textContent=TT(...g.d);
 det.querySelector(".sx").textContent=g.k==="m"?TT("Damage ","Hasar ")+g.dmg+" · "+TT("Speed ","Hız ")+(1/g.cd).toFixed(1)+"/s":g.k==="r"?TT("Damage ","Hasar ")+g.dmg+" ×"+g.shots:g.k==="a"?TT("Damage cut ","Hasar azaltma ")+Math.round(g.dr*100)+"%":g.k==="f"?TT("Cooldown ","Bekleme ")+g.cd+"s":"";
 const acts=det.querySelector(".acts");if(g.k==="m"||g.k==="r"||g.k==="a")acts.innerHTML=eqd(sel)?'<span class="mb" style="background:#5a4a1e">✓ '+TT("Equipped","Kuşanıldı")+'</span>':'<span class="mb" data-a="eq">'+TT("Equip","Kuşan")+'</span>';else if(g.k==="f")acts.innerHTML=[0,1,2].map(i=>'<span class="mb" data-a="f'+i+'" style="background:'+(S.eq.f[i]===sel?"#5a4a1e":"#3a5a8a")+'">'+TT("Slot ","Yuva ")+(i+1)+'</span>').join("");
 drawFig(v.querySelector(".fig"));v.onclick=e=>{const s=e.target.closest(".sl[data-id]");if(s){S.sel=s.dataset.id;invOpen();return}const a=e.target.closest("[data-a]")?.dataset.a;if(!a)return;
  if(a==="close"){v.style.display="none";S.paused=0;return}if(a==="eq"){S.eq[g.k]=sel;dress();setIcons()}else if(a[0]==="f"){const i=+a[1],j=S.eq.f.indexOf(sel);if(j>=0)S.eq.f[j]=S.eq.f[i];S.eq.f[i]=sel;setIcons()}save();invOpen()}}
function drawFig(c){const x=c.getContext("2d"),a=G[S.eq.a],P=(col,r)=>{x.fillStyle=col;x.fillRect(...r)};x.clearRect(0,0,96,160);P("#c99a72",[32,6,32,30]);P("#4a2e1a",[32,6,32,8]);P("#1a1a2a",[38,20,6,5]);P("#1a1a2a",[52,20,6,5]);
 P(a.c,[28,38,40,48]);P(a.c,[12,38,16,44]);P(a.c,[68,38,16,44]);P(a.c2,[40,46,16,8]);P("#c99a72",[12,82,16,8]);P("#c99a72",[68,82,16,8]);P(a.c,[30,86,17,46]);P(a.c,[49,86,17,46]);P("#2a1e14",[30,132,17,12]);P("#2a1e14",[49,132,17,12]);
 if(a.hood)P(a.c,[28,2,40,14]);else P(a.c,[30,2,36,8]);if(a.glow){P(a.c2,[34,56,6,6]);P(a.c2,[56,56,6,6])}x.fillStyle="rgba(0,0,0,.25)";x.fillRect(28,78,40,8);
 const w=G[S.eq.m];x.fillStyle=w.c;x.fillRect(84,40,6,60);x.fillStyle="#3a2a1a";x.fillRect(84,96,6,14)}
/* ---- input: stick, buttons, keys ---- */
function bindInput(){const d=S.ui,stk=d.querySelector(".stk"),knob=stk.querySelector("b");S.stick={x:0,y:0};S.keys=new Set();S.hold={};let sid=null;
 const sm=(t)=>{const r=stk.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2;let dx=(t.clientX-cx)/(r.width/2),dy=(t.clientY-cy)/(r.height/2);const l=Math.hypot(dx,dy);if(l>1){dx/=l;dy/=l}S.stick.x=dx;S.stick.y=dy;knob.style.transform="translate("+dx*40+"px,"+dy*40+"px)"};
 d.addEventListener("touchstart",e=>{for(const t of e.changedTouches){const el=document.elementFromPoint(t.clientX,t.clientY);if(el&&el.closest(".inv"))return;const b=el&&el.closest(".pb");if(b){press(b,1,t.identifier);continue}if(t.clientX<innerWidth*.5&&sid==null){sid=t.identifier;const r=stk.getBoundingClientRect();if(!(t.clientX>=r.left&&t.clientX<=r.right&&t.clientY>=r.top&&t.clientY<=r.bottom)){stk.style.left=(t.clientX-65)+"px";stk.style.top=(t.clientY-65)+"px";stk.style.bottom="auto"}sm(t)}}e.preventDefault()},{passive:false});
 d.addEventListener("touchmove",e=>{for(const t of e.changedTouches)if(t.identifier===sid)sm(t);if(!e.target.closest(".inv"))e.preventDefault()},{passive:false});
 const end=e=>{for(const t of e.changedTouches){if(t.identifier===sid){sid=null;S.stick.x=S.stick.y=0;knob.style.transform="";stk.style.left="24px";stk.style.top="";stk.style.bottom="24px"}for(const k in S.tid)if(S.tid[k]===t.identifier){S.hold[k]=0;d.querySelector("."+k)?.classList.remove("on");delete S.tid[k]}}};d.addEventListener("touchend",end);d.addEventListener("touchcancel",end);
 S.tid={};const press=(b,down,id)=>{const k=[...b.classList].find(c=>["atk","rng","rol","pot","f0","f1","f2"].includes(c));const bb=b.dataset.b;if(bb==="x"){close();return}if(bb==="inv"){invOpen();return}if(!k)return;
  if(k==="atk"||k==="rng"){S.hold[k]=down;S.tid[k]=id;b.classList.toggle("on",!!down);if(down)(k==="atk"?attack:shoot)()}else if(down){if(k==="rol")roll();else if(k==="pot")drink();else artifact(+k[1])}};
 d.addEventListener("mousedown",e=>{if(e.target.closest(".inv"))return;const b=e.target.closest(".pb");if(b){press(b,1,"m");return}if(e.button===0){S.hold.atk=1;attack()}else if(e.button===2){S.hold.rng=1;shoot()}});d.addEventListener("mouseup",()=>{S.hold.atk=S.hold.rng=0;d.querySelectorAll(".pb.on").forEach(b=>b.classList.remove("on"))});d.addEventListener("contextmenu",e=>e.preventDefault());
 d.addEventListener("wheel",e=>{S.zoom=cl((S.zoom||8)+Math.sign(e.deltaY),5,14);resize()});
 S.kd=e=>{const k=e.key.toLowerCase();if(e.target&&e.target.tagName==="INPUT")return;S.keys.add(k);if(k===" "){roll();e.preventDefault()}else if(k==="1"||k==="2"||k==="3")artifact(+k-1);else if(k==="e")drink();else if(k==="i"||k==="tab"){e.preventDefault();const v=d.querySelector(".inv");if(v.style.display==="block"){v.style.display="none";S.paused=0}else invOpen()}else if(k==="escape")close()};S.ku=e=>S.keys.delete(e.key.toLowerCase());addEventListener("keydown",S.kd,true);addEventListener("keyup",S.ku,true);S.rs=()=>resize();addEventListener("resize",S.rs)}
function close(){if(!S)return;S.on=0;removeEventListener("keydown",S.kd,true);removeEventListener("keyup",S.ku,true);removeEventListener("resize",S.rs);save();try{S.renderer.dispose()}catch(e){}S.ui.remove();const V=S.V;S=null;if(V){V._dg=0;V.menu="title";V.renderPanel&&V.renderPanel()}}
function open(V){if(S)return;const u=ui();S={V,ui:u.d,on:1};S.renderer=new THREE.WebGLRenderer({canvas:u.cv,antialias:false});S.renderer.setPixelRatio(Math.min(2,devicePixelRatio||1));if(V)V._dg=1;bindInput();newRun();setIcons();let last=performance.now();
 const loop=t=>{if(!S||!S.on)return;const dt=Math.min(.05,(t-last)/1000);last=t;if(!S.paused&&!S.dead)step(dt);hud();S.renderer.render(S.scene,S.cam);requestAnimationFrame(loop)};requestAnimationFrame(loop)}
return{open,close}})();
