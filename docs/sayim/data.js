/* Headcount: what there is. The camp, its day, its things and its people. Nothing here draws. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,tt=a=>TR?a[1]:a[0];
const W=46,H=32,OUT=0,GRASS=1,STONE=2,TILE=3,PLANK=4,BRICK=10,FENCE=11;
/** id: [English, Turkish], bad = the guards take it, c = what it costs, p = how often it lies in a desk */
const ITEMS={
  spoon:{n:['Spoon','Kaşık'],c:3,p:5},pillow:{n:['Pillow','Yastık'],c:8,p:2},sheet:{n:['Bed sheet','Çarşaf'],c:8,p:2},card:{n:['Cardboard','Karton'],c:4,p:5},
  tape:{n:['Tape','Bant'],c:9,p:3,bad:1},file:{n:['Metal file','Eğe'],c:16,p:2,bad:1},hinge:{n:['Old hinge','Eski menteşe'],c:10,p:3},wire:{n:['Wire','Tel'],c:9,p:4},
  soap:{n:['Soap','Sabun'],c:4,p:4},tea:{n:['Twist of tea','Bir tutam çay'],c:5,p:4},
  digger:{n:['Sharpened spoon','Bilenmiş kaşık'],bad:1,use:1},snips:{n:['Hinge snips','Menteşe makası'],bad:1,use:1},dummy:{n:['Bed dummy','Yatak kuklası'],bad:1,use:1},patch:{n:['Painted brick card','Tuğla boyalı karton'],bad:1,use:1}};
const RECIPES=[['digger',['spoon','file'],['Goes through brick.','Tuğlayı deler.']],['snips',['file','hinge','wire'],['Goes through the fence.','Teli keser.']],['dummy',['pillow','pillow','sheet'],['Lies in your bed and is counted for you.','Yatağında yatar, senin yerine sayılır.']],['patch',['card','tape'],['Hides a hole from the morning search.','Deliği sabah aramasından saklar.']]];
/** from minute, kind, name, room */
const DAY=[[420,'count',['Morning count','Sabah sayımı'],'hall'],[480,'meal',['Breakfast','Kahvaltı'],'mess'],[540,'work',['Work','İş'],'shop'],[720,'count',['Midday count','Öğle sayımı'],'hall'],[765,'meal',['Lunch','Öğle yemeği'],'mess'],[825,'yard',['Yard','Avlu'],'yard'],[915,'free',['Free time','Serbest zaman'],''],[1020,'meal',['Dinner','Akşam yemeği'],'mess'],[1080,'wash',['Washing','Yıkanma'],'wash'],[1140,'free',['Free time','Serbest zaman'],''],[1260,'count',['Evening count','Akşam sayımı'],'hall'],[1320,'night',['Lights out','Işıklar söndü'],'cell']];
const NIGHT=[30,210],GRACE=30;
const ROOMS={cell:[14,6,16,8,['your cell','hücren']],hall:[6,10,28,13,['the hall','salon']],mess:[6,15,17,20,['the mess','yemekhane']],wash:[19,15,23,20,['the wash room','yıkanma yeri']],shop:[25,15,39,20,['the brick shop','tuğla atölyesi']],yard:[6,22,40,28,['the south yard','güney avlusu']],staff:[30,6,39,11,['the guards\' room','gardiyan odası']]};
const inRoom=(k,x,y)=>{const r=ROOMS[k];return r&&x>=r[0]&&x<r[2]+1&&y>=r[1]&&y<r[3]+1};
const CELLX=[6,10,14,18,22,26],MINE=2;
/** The camp is laid out here: ground and walls in M, doors in DOORS, things in THINGS. */
const M=new Uint8Array(W*H),at=(x,y)=>x<0||y<0||x>=W||y>=H?OUT:M[(y|0)*W+(x|0)],DOORS=[],THINGS=[];
{const put=(x,y,v)=>M[y*W+x]=v,fill=(a,b,c,d,v)=>{for(let y=b;y<=d;y++)for(let x=a;x<=c;x++)put(x,y,v)},ring=(a,b,c,d,v)=>{for(let x=a;x<=c;x++){put(x,b,v);put(x,d,v)}for(let y=b;y<=d;y++){put(a,y,v);put(c,y,v)}},
  door=(x,y,k,side)=>{put(x,y,STONE);DOORS.push({x,y,k,side:!!side})},th=(k,x,y,o)=>THINGS.push({k,x,y,w:1,h:1,solid:1,...o});
  fill(3,3,42,28,GRASS);ring(2,2,43,29,FENCE);
  fill(6,6,28,8,STONE);fill(6,10,28,13,STONE);fill(30,6,39,11,PLANK);fill(30,13,39,13,STONE);fill(6,15,17,20,STONE);fill(19,15,23,20,TILE);fill(25,15,39,20,PLANK);
  ring(5,5,29,9,BRICK);ring(5,9,29,14,BRICK);ring(29,5,40,12,BRICK);ring(29,12,40,14,BRICK);ring(5,14,18,21,BRICK);ring(18,14,24,21,BRICK);ring(24,14,40,21,BRICK);
  for(const x of[9,13,17,21,25])for(let y=6;y<9;y++)put(x,y,BRICK);
  CELLX.forEach((x,i)=>{door(x+1,9,'cell');DOORS[DOORS.length-1].cell=i;th('bed',x,6,{h:2,cell:i});th('desk',x+2,6,{cell:i});th('pot',x+2,8,{solid:0})});
  door(11,14,'plain');door(12,14,'plain');door(21,14,'plain');door(27,14,'plain');door(29,13,'yard',1);door(40,13,'yard',1);door(29,11,'staff',1);door(11,21,'yard');door(12,21,'yard');
  th('counter',7,15,{w:3});th('tray',10,15);for(const y of[17,19])for(const x of[7,13])th('table',x,y,{w:4});
  for(const x of[19,20,22,23])th('shower',x,15,{solid:0});th('linen',23,20);th('basin',19,20);
  th('clay',26,16,{w:2});th('press',31,15,{w:2,h:1});th('press',34,15,{w:2,h:1});th('pallet',37,19,{w:2});th('tools',39,15);th('boxes',25,20,{w:2});
  th('gdesk',34,7,{w:2});th('locker',30,6);th('locker',31,6);th('gbench',36,10,{w:3});
  th('weights',10,24);th('weights',13,24);th('bench',18,26,{w:2});th('bench',24,23,{w:2});th('tree',33,25);th('tree',4,18);th('goal',28,26,{solid:0});
  for(const[x,y]of[[3,3],[42,3],[3,28],[42,28]])th('tower',x,y);
  for(const[x,y]of[[16,23],[31,23],[22,28],[41,9],[4,11]])th('lamp',x,y);}
/** hat, hair, beard, skin: how each of them is cut. line = the first thing they say. */
const FOLK=[
  {n:['Tailor Nuri','Terzi Nuri'],cell:0,hair:1,face:2,skin:0,sell:['tape','sheet','pillow'],line:['Anything can be sewn. Even a sleeper.','Her şey dikilir. Uyuyan adam bile.'],wish:'tea'},
  {n:['Two-Tooth','Çiftdiş'],cell:1,hair:0,face:1,skin:1,sell:['hinge','spoon','wire'],line:['They look at the beds, not at the faces.','Yataklara bakarlar, yüzlere değil.'],wish:'soap'},
  {n:['Old Salih','Salih Dede'],cell:3,hair:2,face:3,skin:0,sell:['tea','card','soap'],line:['Thirty years. I was counted thirty-three thousand times.','Otuz yıl. Otuz üç bin kere sayıldım.'],wish:'pillow'},
  {n:['Ferit the Clerk','Kâtip Ferit'],cell:4,hair:3,face:4,skin:0,sell:['card','tape','wire'],line:['The north wall is one brick thick. I saw the bill.','Kuzey duvarı tek tuğla. Faturasını gördüm.'],wish:'card'},
  {n:['Anvil Cemal','Örs Cemal'],cell:5,hair:4,face:0,skin:1,sell:['file','hinge','wire'],line:['A file and a spoon. That is all a wall fears.','Bir eğe, bir kaşık. Duvar bundan korkar.'],wish:'spoon'}];
/** Where a guard walks by day and by night. */
const BEAT=[
  {d:[[7,11],[27,11],[27,13],[7,13]],n:[[7,11],[27,12],[17,11]]},
  {d:[[12,16],[16,20],[12,20],[12,12],[21,12],[21,18],[21,12]],n:[[27,13],[14,13],[7,12]]},
  {d:[[28,18],[38,17],[33,20],[27,13]],n:[[33,9],[38,8]]},
  {d:[[41,13],[41,27],[21,27],[4,27],[4,20],[21,23],[41,22]],n:[[4,4],[41,4],[41,27],[4,27]]},
  {d:[[41,14],[41,4],[21,4],[4,4],[4,14],[4,4],[21,4],[41,4]],n:[[36,9],[31,10]]}];
/** The lights of the towers at night: points they go through, and how far along they start. */
const LAMPS=[{a:[3,3],p:[[6,3.5],[20,4],[26,3.4],[14,4],[4,8],[3.6,14]],s:0},{a:[42,3],p:[[40,4],[30,3.5],[24,4],[41.5,8],[41.5,18]],s:2.5},{a:[42,28],p:[[38,26],[28,23],[20,26],[36,23],[41.5,20]],s:1},{a:[3,28],p:[[6,25],[18,23],[12,27],[4,22],[4,16]],s:3}];
