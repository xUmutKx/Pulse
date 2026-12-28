'use strict';
/* Söğütlü: the five places above ground, the mine floors below. */
function mapNew(w,h,seed){return{w,h,seed,ter:new Uint8Array(w*h),lev:new Uint8Array(w*h),objs:[],exits:[],spots:{},
 fill(x,y,a,b,v,k='ter'){for(let j=Math.max(0,y);j<Math.min(this.h,y+b);j++)for(let i=Math.max(0,x);i<Math.min(this.w,x+a);i++)this[k][j*this.w+i]=v;return this},
 put(n,x,y,o){const q=Object.assign({n,x,y,v:0},o||{});this.objs.push(q);return q},
 exit(x,y,a,b,to,tx,ty){this.exits.push({x,y,w:a,h:b,to,tx,ty})}}}
/* a building: its ground footprint and its door follow from the picture */
const HOUSE_W={h_ahirk:4,h_gul:5,h_home:6,h_home2:7,h_bakkal:7,h_kahve:7,h_firin:6,h_demir:7,h_marangoz:6,h_oda:9,h_okul:7,h_doktor:6,h_terzi:6,h_saat:5,h_nine:5,h_posta:5,h_balik:5,h_vet:6,h_coban:4,h_maden:5,h_ozan:5,h_ahir:7,h_kumes:5,h_mill:8,greenhouse:7,clocktower:2};
function addHouse(M,n,x,y,act,o){const w=HOUSE_W[n];return M.put(n,x,y,Object.assign({s:[w,3],act},o||{}))}
function trees(M,list,kind){for(const[x,y]of list)M.put(kind||['mese','mese','cam','kavak'][(x*7+y)%4],x,y,{s:[1,1],v:(x+y)%3})}
function deco(M,n,list,o){for(const[x,y,v]of list)M.put(n,x,y,Object.assign({v:v||0},o||{}))}
function border(M,gaps){const g=(x,y)=>gaps.some(q=>x>=q[0]&&x<q[0]+q[2]&&y>=q[1]&&y<q[1]+q[3]);
 for(let x=1;x<M.w;x+=2){if(!g(x,0))M.put(x%4===1?'cam':'mese',x,1,{s:[2,1],v:x%3});if(!g(x,M.h-1))M.put(x%4===1?'mese':'cam',x,M.h-1,{s:[2,1],v:(x+1)%3})}
 for(let y=3;y<M.h-1;y+=2){if(!g(0,y))M.put(y%4===1?'cam':'mese',0,y,{s:[1,2],v:y%3});if(!g(M.w-1,y))M.put(y%4===1?'mese':'cam',M.w-1,y,{s:[1,2],v:y%3})}}
function creek(M,x,y0,y1,wet){M.fill(x,y0,3,y1-y0,wet?T_.WATER:T_.BED)}

const MAPS={
farm(S){const M=mapNew(42,32,11),F=S.flags;M.fill(0,0,42,4,1,'lev');
 creek(M,31,0,32,F.water);M.fill(31,15,3,3,T_.PLANK);
 M.fill(33,15,9,3,T_.PATH);M.fill(8,11,2,6,T_.PATH);M.fill(0,15,31,3,T_.PATH);M.fill(34,11,6,4,T_.COB);
 border(M,[[41,14,1,6],[0,14,1,6],[30,0,5,1],[30,31,5,1]]);const pj=S.proj||{},bl=S.build;if(bl.havuz)M.fill(35,26,5,3,T_.WATER);
 if(!pj.orman)for(const y of[15,17,19])M.put(y===17?'bigstump':'log',1,y,{s:[2,2],act:'kutuk'});
 addHouse(M,S.house>1?'h_home2':'h_home',8,10,'home');
 addHouse(M,'h_mill',37,10,'mill',{v:F.mill?1:0});
 M.put('wheel',34,9,{v:F.wheel?(F.water?1:8):8,s:[1,2],spin:F.wheel&&F.water});
 M.put('valve',32,5,{act:'valve',s:[3,2],v:F.sluice?1:0});
 M.put('bin',12,10,{act:'bin',s:[2,1]});M.put('mailbox',5,11,{act:'mail',s:[1,1]});M.put('well',14,13,{s:[2,1],act:'well'});
 if(S.build.kumes){addHouse(M,'h_kumes',18,9,'barn:kumes');M.put('feeder',22,10,{act:'feed:kumes',s:[2,1]});M.put('nest',22,12,{act:'collect:kumes',s:[1,1]})}else M.put('sign',18,9,{act:'site:kumes',s:[1,1]});
 if(S.build.ahir){addHouse(M,'h_ahir',27,9,'barn:ahir');M.put('feeder',24,13,{act:'feed:ahir',s:[2,1]});M.put('nest',27,13,{act:'collect:ahir',s:[1,1]})}else M.put('sign',27,9,{act:'site:ahir',s:[1,1]});
 M.put('greenhouse',5,27,{s:[7,3],act:'greenhouse',v:S.build.sera?1:0});
 if(bl.silo)M.put('silo',36,21,{s:[2,1],act:'silo'});else M.put('sign',36,21,{act:'site:silo',s:[1,1]});
 if(bl.esek)addHouse(M,'h_ahirk',39,23,'esekev');else M.put('sign',39,23,{act:'site:esek',s:[1,1]});
 M.put('sign',34,27,{act:bl.havuz?'havuz':'site:havuz',s:[1,1]});if(S.pets&&S.pets.length)M.put('mama',11,12,{act:'mama',s:[1,1],v:S.petfed?1:0});if(pj.vagon)M.put('vagon',36,18,{act:'vagon',s:[2,1]});
 M.exit(41,14,1,6,'village',1,17);M.exit(0,14,1,6,'orman',44,17);
 M.spots={start:[8,12],door:[8,12]};M.field=[2,13,28,27];return M},
village(S){const M=mapNew(46,34,23),F=S.flags;
 M.fill(0,16,46,3,T_.COB);M.fill(21,0,3,34,T_.COB);M.fill(14,13,18,10,T_.COB);
 border(M,[[0,14,1,6],[20,0,5,1],[20,33,5,1]]);M.fill(43,16,3,3,T_.GRASS);
 addHouse(M,'h_oda',18,11,'oda');addHouse(M,'h_bakkal',9,13,'shop:bakkal');addHouse(M,'h_kahve',29,11,'shop:kahve');addHouse(M,'h_firin',37,13,'shop:firin');
 addHouse(M,'h_demir',9,24,'shop:demir');addHouse(M,'h_marangoz',37,23,'shop:marangoz');addHouse(M,'h_okul',9,31,'house:nilufer');addHouse(M,'h_doktor',17,30,'shop:doktor');
 addHouse(M,'h_terzi',28,30,'house:perihan');addHouse(M,'h_saat',34,31,'house:nizam');addHouse(M,'h_nine',41,31,'house:sidika');addHouse(M,'h_posta',41,7,'house:sukru');
 addHouse(M,'h_vet',5,6,'house:defne');addHouse(M,'h_ozan',14,5,'house:ozan');
 M.put('clocktower',26,14,{s:[2,2],act:'clock'});
 M.put('cesme',18,19,{s:[3,2],act:'fountain',v:F.sluice?1:0});
 M.put('sogut',30,23,{s:[2,1],act:'willow'});M.put('oven',40,17,{s:[3,2]});M.put('board',15,15,{act:'board',s:[2,1]});
 M.put('stall',27,23,{v:1,s:[3,2],act:'shop:salih',sunday:1});
 deco(M,'lamp',[[14,15],[31,15],[14,23],[31,20],[7,16],[39,19]],{s:[1,1],lamp:1});
 deco(M,'bench',[[17,22],[25,22,1]],{s:[2,1],nosunday:S.proj&&S.proj.pazar?1:0});deco(M,'flowers',[[12,14],[13,14,1],[32,13,2],[6,9,3],[40,10,1]]);deco(M,'barrel',[[12,24],[33,12]],{s:[1,1]});deco(M,'cratefruit',[[13,13],[5,13,1]],{s:[1,1]});deco(M,'laundry',[[37,28]],{s:[4,1]});
 trees(M,[[3,11],[24,6],[31,6],[35,7],[3,29],[24,31],[43,12],[43,23],[3,22],[13,27]]);
 villagePlus(M,S);
 M.exit(0,14,1,6,'farm',40,17);M.exit(20,0,5,1,'hills',18,28);M.exit(20,33,5,1,'lake',18,2);
 M.spots={square:[[20,21],[24,16],[16,17],[28,18],[22,22],[19,15],[25,20],[17,20]]};return M},
hills(S){const M=mapNew(38,31,37),F=S.flags;M.fill(0,0,38,8,1,'lev');M.fill(0,0,10,13,1,'lev');M.fill(0,0,4,13,2,'lev');M.fill(7,12,2,1,T_.STAIR);M.fill(7,12,2,1,0,'lev');
 M.fill(27,10,8,7,T_.WATER);M.fill(25,17,11,1,T_.SAND);M.fill(17,8,4,23,T_.PATH);
 creek(M,23,8,31,F.water);M.fill(23,24,3,2,T_.PLANK);
 border(M,[[16,30,6,1],[22,30,5,1]]);
 M.put('minegate',18,8,{s:[5,2],act:'mine'});
 addHouse(M,'h_maden',12,14,'house:bekir');addHouse(M,'h_coban',31,24,'shop:coban');
 deco(M,'fence',[[27,27],[28,27],[29,27],[30,27],[31,27],[32,27],[33,27]],{v:10,s:[1,1]});
 deco(M,'bigrock',[[3,20],[14,9],[35,9]],{s:[2,1]});
 trees(M,[[3,16],[5,23],[3,27],[9,26],[12,21],[13,27],[6,18],[35,20],[34,28],[2,11],[5,8],[31,6],[35,5],[27,5]]);
 M.exit(16,30,6,1,'village',22,2);
 if(S.proj&&S.proj.vagon)M.put('vagon',21.5,11,{act:'vagon',s:[2,1]});
 M.spots={veli:[29,26],bekir:[13,17]};M.field=[2,14,36,29];return M},
lake(S){const M=mapNew(38,30,41);
 M.fill(0,15,38,15,T_.WATER);M.fill(0,13,38,2,T_.SAND);M.fill(17,0,3,14,T_.PATH);M.fill(8,14,2,8,T_.PLANK);M.fill(6,20,6,2,T_.PLANK);M.fill(28,15,10,5,T_.SAND);
 border(M,[[15,0,7,1],[0,13,1,17],[37,13,1,17],...Array.from({length:38},(_,i)=>[i,29,1,1])]);
 addHouse(M,'h_balik',27,10,'house:tuna');
 M.put('boat',14,19,{s:[3,1]});M.put('net',31,13,{s:[2,1]});
 deco(M,'reed',[[2,15],[3,15,1],[23,15],[24,15,1],[34,21],[13,15]]);deco(M,'lily',[[18,22],[24,25,1],[31,24],[4,25,1]]);
 trees(M,[[3,8],[6,4],[11,9],[23,6],[33,5],[34,11],[9,3],[30,3]]);trees(M,[[35,17],[2,11]],'sogut');
 M.put('oltayer',11,20,{act:'kayik',s:[1,1]});if(S.day===14&&S.season===1)festMap(M,1);
 M.exit(15,0,7,1,'village',22,31);
 M.spots={tuna:[9,19]};M.field=[2,3,36,12];return M},
sera(S){const M=mapNew(16,13,53);M.fill(0,0,16,13,T_.VOID);M.fill(1,2,14,10,T_.PLANK);M.fill(2,3,12,7,T_.GRASS);
 M.put('ladderup',8,12,{act:'leave',s:[1,1]});deco(M,'pot',[[1,3],[14,3,1],[1,10,2],[14,10,3]],{s:[1,1]});M.field=[2,3,13,9];M.spots={start:[8,11]};return M}
};

/* what the village built together, and what it hangs up on feast days */
function villagePlus(M,S){const pj=S.proj||{},fest=S.day===14&&S.season!==1;
 if(pj.meydan){deco(M,'garland',[[17,12],[29,15,1]],{s:0});deco(M,'fener',[[16,15],[28,15,1],[20,22,2],[29,21,3]],{s:[1,1],lamp:1});deco(M,'pot',[[15,17],[30,17,1],[20,15,2],[24,15,3]],{s:[1,1]})}
 if(pj.park){M.put('salincak',42.5,27,{s:[2,1],act:'salincak'});M.put('heykel',38,26,{s:[1,1]});deco(M,'flowers',[[39,27],[40,28,1],[37,27,2]]);M.put('direk',23,13,{s:[1,1]})}
 if(pj.vagon)M.put('vagon',4,20,{act:'vagon',s:[2,1]});
 if(pj.pazar&&!fest){M.put('stall',17,23,{v:2,s:[3,2],act:'tezgah',sunday:1});M.put('stall',15,20,{v:3,s:[3,2],act:'pazar:cicek',sunday:1});M.put('stall',29,20,{v:0,s:[3,2],act:'pazar:tatli',sunday:1})}
 if(fest)festMap(M,S.season)}
function festMap(M,s){const F_=(n,x,y,sz,act,v)=>M.put(n,x,y,{s:sz,act:act&&'fest:'+act,v:v||0});
 if(s===1){deco(M,'garland',[[9,13],[24,13,1]],{s:0});F_('fire',22,14,[1,1],'sofra1');F_('sofra',26.5,14,[4,1],'sofra1',2);F_('oltayer',10,14,[1,1],'yaris');F_('stall',31,14,[3,2],'stand',1);deco(M,'fener',[[13,14],[20,13,1],[29,13,3],[5,14,2]],{s:[1,1],lamp:1});F_('fener',7,14,[1,1],'fener',1);F_('stool',24,13,[1,1],'halay');return}
 deco(M,'garland',[[17,12],[29,15,1],[22,21,2]],{s:0});
 if(s===0){F_('fire',24,20,[1,1],'ates');F_('direk',20,15,[1,1],'kurdele');F_('stall',15,21,[3,2],'stand',2);F_('sofra',28.5,20,[4,1],'sofra0',0);deco(M,'pot',[[16,15],[22,15,1],[30,16,2]],{s:[1,1]})}
 if(s===2){F_('sofra',28.5,20,[4,1],'sergi',3);F_('sack',24,20,[1,1],'cuval');F_('cratefruit',20,22,[1,1],'yakala');F_('stall',15,21,[3,2],'stand',3);deco(M,'hay',[[16,15],[22,15],[30,16]],{s:[1,1]})}
 if(s===3){F_('fire',24,20,[1,1],'masal');F_('kardan',20,15,[1,1],'kartopu');F_('stall',15,21,[3,2],'stand',0);F_('sofra',28.5,20,[4,1],'cekilis',4);deco(M,'cam',[[16,15],[30,17]],{s:[1,1]});deco(M,'fener',[[22,15],[27,18,1]],{s:[1,1],lamp:1})}}

/* a floor of the mine: a rough cavern, ore by depth, creatures, and somewhere a way down */
function mineMap(floor,seed){const w=22,h=18,M=mapNew(w,h,seed),r=rng(seed),boss=floor%20===0&&floor>=60,deep=Math.max(0,floor-60);M.fill(0,0,w,h,T_.VOID);M.fill(0,0,w,h,1,'lev');
 const open=(x,y,a,b)=>{M.fill(x,y,a,b,T_.ROCK);M.fill(x,y,a,b,0,'lev')};
 if(boss)open(3,3,16,12);else{open(8,6,6,6);let x=10,y=8;for(let i=0;i<34;i++){const a=2+(r()*4|0),b=2+(r()*3|0);x=clamp(x+(r()*7|0)-3,1,w-1-a);y=clamp(y+(r()*7|0)-3,2,h-1-b);open(x,y,a,b)}}
 const free=[];for(let y=2;y<h-1;y++)for(let x=1;x<w-1;x++)if(M.ter[y*w+x]===T_.ROCK)free.push([x,y]);
 const take=()=>free.length?free.splice(r()*free.length|0,1)[0]:[10,8];
 let start=free.reduce((a,b)=>b[1]>a[1]?b:a,free[0]);free.splice(free.indexOf(start),1);M.spots={start};
 const tier=floor>60?(floor/10|0)%3:floor>40?2:floor>20?1:0;M.tier=tier;
 M.put('ladderup',start[0],start[1],{act:'leave'});
 M.nodes=[];M.mons=[];
 if(boss){const hp=420+deep*12;M.mons.push({k:5,x:11*16,y:7*16,hp,max:hp,dmg:18+deep*.3,sp:17+deep*.15});return M}
 if(floor%10===0&&free.length){const[x,y]=take();M.put('hazine',x,y,{act:'loot',s:[1,1]})}
 for(let i=0,n=2+(r()*4|0);i<n&&free.length>12;i++){const[x,y]=take();M.nodes.push({x,y,b:10,hp:1,k:0,ob:r()<.6?'barrel':'crate'})}
 if(floor%7===3)for(let i=0;i<5&&free.length>12;i++){const[x,y]=take();(M.wild=M.wild||[]).push({x,y,id:r()<.6?'spor':r()<.5?'kanlica':'kismantari'})}
 const n=18+(r()*10|0),kinds=tier===0?[1,1,1,8,7]:tier===1?[2,2,2,8,5,4,7]:[3,3,2,6,5,8,9];
 for(let i=0;i<n&&free.length>8;i++){const[x,y]=take(),b=r()<.42?kinds[r()*kinds.length|0]:0;M.nodes.push({x,y,b,hp:tier+2+(b?1:0),k:tier})}
 if(floor>36&&r()<.08+deep*.002){const[x,y]=take();M.nodes.push({x,y,b:-1,hp:6,k:tier})}
 const mk_=tier===0?[0,0,1,floor>12?6:0]:tier===1?[1,2,3,6,8]:[2,3,4,4,7,8],m=2+(r()*3|0)+tier+(deep?1:0);
 for(let i=0;i<m&&free.length>2;i++){const[x,y]=take();if(Math.hypot(x-start[0],y-start[1])<4)continue;const k=mk_[r()*mk_.length|0],hp=[16,26,20,34,46,0,30,38,52][k]+floor*.7+deep*.8;M.mons.push({k,x:x*16+8,y:y*16+8,hp,max:hp,dmg:[5,7,7,10,13,0,9,12,11][k]+deep*.12,sp:[16,20,38,14,26,0,22,24,15][k]})}
 return M}
