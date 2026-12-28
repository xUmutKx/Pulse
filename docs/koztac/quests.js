'use strict';
/* The Ember Crown: side roads. A maker of boards from a seed, the boards of the side roads, and what is asked for on them. */
if(typeof module!=='undefined'&&typeof Rules==='undefined'){global.Rules=require('./rules.js')}
const Gen=(()=>{
  const rng=s=>()=>{s=(s+0x6D2B79F5)|0;let x=Math.imul(s^s>>>15,1|s);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296};
  /** What a kind of ground is dressed with: [solid, low, wet, extra]. */
  const DRESS={inn:['#t','t','','B'],mill:['T','Gt',',','B'],marsh:['T','',',~',''],road:['TR','Gt','','B'],ruin:['PR','G','','s'],fort:['P','G','','Bs'],night:['T','',',',''],web:['TR','','',''],fungus:['TR','',',~',''],forest:['TTR','',',','s'],crypt:['P','G','O','s'],sunk:['P','',',~',''],library:['#','tG','',''],arena:['P','G','','sB'],snow:['TR','','O',''],icelake:['R','',',~',''],kitchen:['R','t','','B'],icehall:['P','G',',',''],street:['#P','G','','B'],prison:['#P','G','','s'],forge:['P','G','L','B'],palace:['P','tG','',''],ash:['R','G','L',''],nest:['R','','L',''],wall:['P','G','','B'],crater:['R','','L','']};
  /** A board out of a seed. o: {w,h,look,seed,foes:{letter:[kind,count]},goal,tier,chest,wave,…}: the party stands on the left, the others wait on the right. */
  function make(o){const w=o.w||13,h=o.h||9,look=o.look||'ruin',D=DRESS[look]||DRESS.ruin;for(let T=0;T<60;T++){const r=rng((o.seed||1)*977+T*131),c=Array.from({length:h},()=>Array(w).fill('.')),edge=/T/.test(D[0])?'T':/snow|ash|nest|crater|icelake/.test(look)?'R':'#',open=/road|marsh|night|forest|mill|snow|icelake|ash|web|fungus|nest/.test(look);
      for(let x=0;x<w;x++)for(let y=0;y<h;y++)if(!x||!y||x===w-1||y===h-1)c[y][x]=open&&r()<.45?'.':edge;
      const put=(x,y,k)=>{if(x>0&&y>0&&x<w-1&&y<h-1&&(x>2||y===0)&&c[y][x]==='.')c[y][x]=k},mid=()=>[3+(r()*(w-6)|0),1+(r()*(h-2)|0)];
      const sym=r()<.45,n=2+(r()*3|0);for(let i=0;i<n;i++){const[x,y]=mid(),k=D[0][r()*D[0].length|0];put(x,y,k);if(sym){put(x,h-1-y,k)}else if(k==='#'){put(x,y+1,k);r()<.5&&put(x,y+2,k)}}
      if(D[1])for(let i=0;i<1+(r()*3|0);i++){const[x,y]=mid(),k=D[1][r()*D[1].length|0];put(x,y,k);if(k==='G')put(x,y+1,k)}
      if(D[2]){const[x,y]=mid(),k=D[2];for(let j=-1;j<2;j++)for(let i=-1;i<2;i++)if(r()<.72)put(x+i,y+j,k.length>1?(i||j?k[0]:k[1]):k);if(r()<.5){const[a,b]=mid();for(let i=0;i<3;i++)put(a+i,b,k[0])}}
      if(r()<.55){const x=w-4-(r()*3|0),y=r()<.5?1:h-4;for(let j=0;j<3;j++)for(let i=0;i<3;i++)if(r()<.85)put(x+i,y+j,'^')}
      if(D[3])for(let i=0;i<1+(r()*2|0);i++){const[x,y]=mid();put(x,y,D[3][r()*D[3].length|0])}
      for(let i=0;i<(o.chest??1);i++){const[x,y]=mid();put(x,y,'C')}
      const at=(k,x0,x1)=>{for(let i=0;i<80;i++){const x=x0+(r()*(x1-x0+1)|0),y=1+(r()*(h-2)|0);if('.^'.includes(c[y][x])){const z=Rules.F[(o.foes[k]||[])[0]]?.z||1;let ok=1;for(let a=0;a<z;a++)for(let b=0;b<z;b++)if(!c[y+b]||!'.^'.includes(c[y+b][x+a]))ok=0;if(ok){c[y][x]=k;return 1}}}return 0};
      const sp=[[1,h>>1],[1,(h>>1)-1],[1,(h>>1)+1],[2,h>>1]];sp.forEach(([x,y],i)=>c[y][x]=String(i+1));let good=1;if(o.duel)[[w-2,h>>1],[w-2,(h>>1)-1],[w-2,(h>>1)+1],[w-3,h>>1]].forEach(([x,y],i)=>c[y][x]=String(i+5));
      const u={};for(const k in o.foes||{}){u[k]=o.foes[k][0];for(let i=0;i<o.foes[k][1];i++)if(!at(k,o.near?5:w>>1,w-2))good=0}
      if(o.key){let k=0;for(let i=0;i<60&&!k;i++){const x=(w>>1)+(r()*(w/2-2)|0),y=1+(r()*(h-2)|0);if('.^'.includes(c[y][x])&&x<w-2){c[y][x]='K';k=1}}if(!k)continue}
      for(let i=0;i<3;i++){const y=[1,h-2,h>>1][i];if(c[y][w-1]!=='X')c[y][w-1]='E'}if(o.goal==='hold'||o.goal==='guard')for(const x of[w>>1,(w>>1)+3])for(const y of[0,h-1])c[y][x]='E';
      if(o.goal==='reach'||o.goal==='steal')for(const y of[(h>>1)-1,h>>1,(h>>1)+1])for(const x of[w-2,w-1]){if('.^E'.includes(c[y][x]))c[y][x]='X'}if(o.goal==='steal')for(const y of[1,h-2])if(c[y][1]==='.')c[y][1]='X';
      // everyone must be able to reach everyone
      const seen=new Set(),q=[[1,h>>1]];while(q.length){const[x,y]=q.pop(),k=y*w+x;if(seen.has(k)||x<0||y<0||x>=w||y>=h||'#TPRtGBCO~L'.includes(c[y][x]))continue;seen.add(k);q.push([x+1,y],[x-1,y],[x,y+1],[x,y-1])}
      for(let y=0;y<h;y++)for(let x=0;x<w;x++)if(/[a-zX5-8]/.test(c[y][x])&&!'tls'.includes(c[y][x])&&!seen.has(y*w+x))good=0;if(!good||seen.size<w*h*.42)continue;
      const{w:_,h:__,seed:___,foes:____,...rest}=o;return{goal:'kill',tier:0,loot:[],...rest,look,m:c.map(l=>l.join('')),u}}return null}
  return{make,rng,DRESS}})();
/** The boards of the side roads. nm: what one is called here; hp: how much more of them there is. */
const SIDE=(()=>{const g=Gen.make;return{
  // ---- the first village
  cellar:{look:'inn',tier:0,goal:'kill',m:['###########','#1...t.C..#','#2.B...a..#','#3..tt..a.#','#4......a.#','#..a.B..r.#','###########'],u:{a:'rat',r:'bigrat'},hp:{r:.6},nm:{r:['Grandmother Rat','Fare Nine']},loot:['thimble']},
  debt:{look:'road',tier:0,goal:'kill',m:['TT....TT....T','T..t.....a..T','1...G.......E','2...G..b.c...','3............','4..B...tt.a.T','T.....C....TT'],u:{a:'thug',b:'slinger',c:'thug'},hp:{c:1.8},nm:{c:['Collector Rıfat','Tahsildar Rıfat']},loot:['coinh']},
  // ---- the root market
  wolftrap:{look:'forest',tier:1,goal:'kill',m:['TTT....TTTTT','T....s...a.T','1.......T...','2...T..b....','3......s..a.','4..s......T.','T....C..b..T','TTT....TTTTT'],u:{a:'hunter',b:'boar'},loot:['redtooth']},
  vigil:{look:'ruin',tier:1,goal:'hold',n:5,m:['##....E....##','#...P...P...#','............E','..1.2.......E','..3.4........','#...P...P...E','##.C..E....##'],u:{},wave:[[1,'cultist',1],[1,'skel',3],[2,'skarch',2],[3,'skel',3],[4,'cultist',1]],loot:['saintl']},
  honey:{look:'forest',tier:1,goal:'guard',n:5,n2:1,m:['TTT..E..TTTT','T........C.T','...1.x..T...','E..2......TE','...3.4......','T....,,....T','TTT..E..TTTT'],u:{x:'villager'},hp:{x:2.4},wave:[[1,'boar',1],[2,'wolf',3],[3,'boar',1],[4,'wolf',2]],loot:['clover']},
  // ---- the salt quay
  graves:{look:'crypt',tier:2,goal:'kill',m:['#############','#1..R...a.R.#','#2.....G....#','#3..R..G.k..#','#4.....G....#','#...R...a.R.#','#.C....b....#','#############'],u:{a:'skel',b:'knight',k:'cultist'},hp:{a:2.6},wave:[[3,'ghost',1]],loot:['shroud']},
  ringfight:{look:'arena',tier:2,goal:'boss',m:['  #########  ',' #.........# ','#...s...s...#','#1..........#','#2....S.....#','#3..........#','#4..s...s...#',' #.........# ','  #########  '],u:{S:'double'},hp:{S:2.2},boss:'S',nm:{S:['Seher','Seher']},looks:{S:'seher'},loot:[]},
  smugglers:{look:'sunk',tier:2,goal:'steal',m:['#############','#1..,,..P.K.#','#2...,......#','#3..P...d...#','#4....,.....#','#XX..,,.P.d.#','#XX...m...C.#','#############'],u:{d:'drowned',m:'mimic'},wave:[[3,'drowned',1]],loot:['hook1','eyeq']},
  // ---- the last hearth
  rescue3:{look:'snow',tier:3,goal:'guard',n:6,n2:1,m:['RR...E....RR','R.........TR','..1..xx.....','E.2..xx....E','..3.......^^','..4.....C.^^','RR...E....RR'],u:{x:'sledge'},wave:[[1,'icewolf',2],[2,'icewolf',1],[3,'yeti',1],[5,'icewolf',2]],loot:['bird']},
  icecave:{look:'icehall',tier:3,goal:'break',k:[1,1,3],m:['#############','#1...,,...e.#','#2..P..P....#','#3.....w..#.#','#4..P..P..e.#','#..e..,,..w.#','#############'],u:{e:'egg',w:'wraith'},nm:{e:['Frost heart','Kırağı yüreği']},wave:[[3,'wraith',1]],loot:['frostc']},
  // ---- the city of brass
  scrap:{look:'forge',tier:4,goal:'guard',n:5,n2:1,m:['#############','#1..R...LL..#','#2......LL.E#','#3.x..R.....#','#4.........E#','#...R..B..C.#','#############'],u:{x:'prisoner'},hp:{x:1.8},looks:{x:'ors'},nm:{x:['The thing in the scrap','Hurdadaki şey']},wave:[[1,'guard',2],[2,'mage',1],[3,'crossbow',2],[4,'guard',1]],loot:['bellm']},
  gormback:{look:'street',tier:4,goal:'kill',m:['#############','#1...#..a...#','#2.......b..#','#3..PP......#','#4......r...#','#..B.#..a.b.#','#....#C.....#','#############'],u:{a:'guard',b:'crossbow',r:'elite'},nm:{r:['Captain Sırma','Yüzbaşı Sırma']},loot:['barwig']},
  rooftops:{look:'street',tier:4,goal:'reach',m:['OOOOOOOOOOOOOO','1..OO....O..XX','2...==.a.==.XX','3...==...==b.X','4..OO..h.O...X','OOOOO....OOOOO'],u:{a:'guard',b:'crossbow',h:'hound'},wave:[[2,'imp',2]],loot:['kingsd']},
  // ---- ash
  hatch:{look:'nest',tier:5,goal:'kill',m:['RRR....RRRR','1....^^...R','2.....d....','3..R.......','4.....w..w.','RR..C...RRR'],u:{d:'drake',w:'whelp'},loot:['dragonh']},
  // ---- what each of them carries: their own roads
  q_defne:g({seed:11,look:'fort',tier:2,goal:'boss',foes:{b:['knight',1],a:['guard',2]},boss:'b',hp:{b:3,a:.7},nm:{b:['Captain Kılınç','Yüzbaşı Kılınç']},loot:['oathp']}),
  q_kuzgun:g({seed:23,look:'street',tier:2,goal:'steal',foes:{a:['thug',4],h:['hound',1],b:['skarch',2]},hp:{a:3,b:3,h:.8},key:1,loot:['twinf'],wave:[[4,'thug',2]]}),
  q_lale:g({seed:37,look:'library',tier:3,goal:'boss',foes:{b:['mage',1],i:['imp',3]},boss:'b',hp:{b:3.4,i:.8},nm:{b:['Headmistress Güzin','Başöğretmen Güzin']},loot:['embersilk']}),
  q_selvi:g({seed:41,look:'fungus',tier:3,goal:'hold',n:6,foes:{},wave:[[1,'shroom',3],[2,'boar',2],[3,'spider',2],[4,'shroom',3],[5,'alpha',1]],hpw:1.5,loot:['briar','tear']}),
  q_boran:g({seed:53,look:'snow',tier:3,goal:'boss',foes:{b:['yeti',1],a:['icewolf',3]},boss:'b',hp:{b:1.7},nm:{b:['Old Ninetoes','Dokuz Parmak']},loot:['hornh','winterm']}),
  q_mirna:g({seed:61,look:'road',tier:4,goal:'kill',foes:{a:['raidbow',3],b:['hunter',3]},hp:{b:2.2,a:1.2},nm:{b:['The Regent\'s ear','Naibin kulağı']},loot:['last']}),
  q_tekin:g({seed:71,look:'inn',tier:2,goal:'hold',n:5,foes:{},wave:[[1,'thug',4],[2,'slinger',3],[3,'ogre',1],[4,'thug',3]],hpw:2.4,loot:['nightin']}),
  q_nefise:g({seed:83,look:'crypt',tier:3,goal:'boss',foes:{b:['wraith',1],a:['cultist',2],k:['knight',2]},boss:'b',hp:{b:3.4},nm:{b:['What was left of İdris','İdris\'ten kalan']},loot:['hearthb']}),
  q_mahir:g({seed:97,look:'crypt',tier:3,goal:'boss',foes:{b:['ghost',1],a:['skel',5]},boss:'b',hp:{b:5.5,a:3},nm:{b:['Mother','Anne']},loot:['graveiron','skullh']}),
  q_civata:g({seed:101,look:'forge',tier:4,goal:'boss',foes:{b:['golem',1],a:['imp',2]},boss:'b',hp:{b:1.8},nm:{b:['Prototype Four','Dördüncü Deneme']},loot:['hourg']}),
  q_seher:g({seed:113,look:'arena',tier:4,goal:'boss',foes:{b:['double',1],a:['double',2]},boss:'b',hp:{b:3.6,a:.7},nm:{b:['The Teacher','Hoca']},loot:['moth','stormh']}),
  q_duman:g({seed:127,look:'night',tier:3,goal:'boss',foes:{b:['alpha',1],a:['wolf',4]},boss:'b',hp:{b:5,a:2.6},nm:{b:['The Grey Mother','Boz Ana']},loot:['wasp']}),
  q_gorm:g({seed:131,look:'road',tier:4,goal:'boss',foes:{b:['ogre',1],a:['raider',3]},boss:'b',hp:{b:5.5},nm:{b:['Uncle Hamdi','Hamdi Dayı']},loot:['tinc']}),
  q_ors:g({seed:149,look:'forge',tier:5,goal:'boss',foes:{b:['mage',1],g:['golem',2]},boss:'b',hp:{b:4,g:.8},nm:{b:['The maker','Yapan']},loot:['comet1']}),
  q_yelda:g({seed:151,look:'icehall',tier:5,goal:'kill',foes:{a:['wraith',9]},hp:{a:.62},nm:{a:['One of the nine','Dokuzdan biri']},loot:['embert']})}})();
/** What the side roads are called. */
const SIDEN={cellar:['The Cellar','Kiler'],debt:['Bad Debts','Kötü Borç'],wolftrap:['Iron Teeth','Demir Diş'],vigil:['The Vigil','Nöbet'],honey:['Honey','Bal'],graves:['A Disagreement','Anlaşmazlık'],ringfight:['The Chalk Circle','Tebeşir Çember'],smugglers:["Nobody's Crate",'Sahipsiz Sandık'],rescue3:['Six Rounds','Altı Tur'],icecave:['What Beats in the Ice','Buzda Atan'],scrap:['In Front','Ön'],gormback:['A Very Bad Back','Çok Kötü Bir Bel'],rooftops:['Over the Roofs','Damların Üstünden'],hatch:['Three Warm Things','Üç Sıcak Şey'],q_defne:['The Granary','Ambar'],q_kuzgun:['The Book of Names','Ad Defteri'],q_lale:['Six Jars','Altı Kavanoz'],q_selvi:['The First Tree','İlk Ağaç'],q_boran:['Ninetoes','Dokuz Parmak'],q_mirna:['In My Hand','Benim Elyazım'],q_tekin:['The Green Door','Yeşil Kapı'],q_nefise:['Nine Years Down','Dokuz Yıl Aşağıda'],q_mahir:['About the Vase','Vazo Meselesi'],q_civata:['Bedtime','Uyku Vakti'],q_seher:['One in Forty','Kırkta Bir'],q_duman:['The Grey Mother','Boz Ana'],q_gorm:['Uncle Hamdi','Hamdi Dayı'],q_ors:['Ink on His Hands','Mürekkepli Eller'],q_yelda:['Nine Names','Dokuz Ad']};
Object.assign(typeof BOARDS!=='undefined'?BOARDS:{},SIDE);
if(typeof module!=='undefined')module.exports={Gen,SIDE};
