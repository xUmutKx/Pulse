// node _test/rest.js : water on lava, a neighbour moves in, a raid, fishing, wiring. Ground, walls and what is carried are put there by the test; the rest goes by the game's own hands and beats.
const L=require('./load.js')(["core","data","gen","foes","world","hero","fight","town"],"genWorld,T,TL,W,IT,enter,newHero,beat,give,count,setTile,setWall,startRaid,hitFoe,roomAt,scanSeats,WL,FX,FO,IN,S,DAY,LIQ,useAt,G:()=>G,H:()=>H");
const g=L.genWorld({size:0,seed:'rest'});let r;while(!(r=g.next()).done);const w=r.value;w.id='r';w.diff=1;L.enter(w,L.newHero('t',{},'normal'));
const{T,IN,S}=L,H=L.H(),h=w.h;L.FX.dead=why=>console.log('  died',why,Math.round(H.x/S),Math.round(H.y/S),H.hp,new Error().stack.split('\n').slice(2,5).join(' '));let bad=0;const ok=(c,s)=>{console.log(c?'ok  ':'BAD ',s);if(!c)bad++};
const X=Math.round(H.x/S),Y=w.surf[X]-20;w.time=100;
// a flat stage in the air
for(let x=X-30;x<X+30;x++)for(let y=Y-12;y<Y+8;y++){const j=x*h+y;w.tile[j]=y>=Y?T.stone:0;w.meta[j]=0;w.wall[j]=0;w.liq[j]=0;w.wire[j]=0}
const stand=x=>{H.x=x*S;H.y=Y*S-H.h-.01;H.vx=H.vy=0;H.fallY=H.y;H.hp=H.st.maxhp};
const beats=(n,f)=>{while(n-->0){f&&f();L.beat()}};
const hold=(k,n)=>{H.inv.fill(null);L.give(k,n||1,0,true);H.sel=H.inv.findIndex(s=>s&&s.k===k)};
const click=(x,y)=>{IN.ax=x*S+8;IN.ay=y*S+8;IN.use=0;beats(30);IN.use=1;beats(1);IN.use=0;beats(30)};
w.npc.length=0;H.god=1;
// water on lava
stand(X);const lx=X+4;w.tile[lx*h+Y]=0;w.liq[lx*h+Y]=L.LIQ(2,63);hold('waterbucket');click(lx,Y-1);beats(120);
ok(w.tile[lx*h+Y]===T.obsidian,'water poured on lava makes obsidian');ok(L.count('bucket')===1,'the bucket comes back empty');
// a room, and someone to live in it
const a=X-22,b=a+12,wallId=Object.values(L.IT).find(i=>i.kind==='wall'&&!L.WL[i.wall].nat).wall;for(let x=a;x<=b;x++){L.setTile(x,Y-7,T.stone);for(let y=Y-6;y<Y;y++){if(x===a||x===b)L.setTile(x,y,T.stone);else L.setWall(x,y,wallId)}}
for(let y=Y-3;y<Y;y++)L.setTile(b,y,0);
const put=(k,x,y)=>{stand(x+3);hold(k);click(x,y);return L.count(k)===0};
ok(put('door_pine',b,Y-3)&&put('table_pine',a+2,Y-2)&&put('chair_pine',a+6,Y-2)&&put('torch',a+8,Y-4),'door, table, chair and torch are set by hand');
const R=L.roomAt(a+6,Y-2);ok(R.ok,'the room is taken as a home'+(R.ok?'':': wants '+R.miss));
stand(X+10);w.flags.herb=1;w.time=100;beats(1000);ok(w.npc.length===1&&!!w.npc[0].home,'a townsperson moves in: '+w.npc.map(n=>n.k)+' (the herb wish was set by the test)');
// a raid
H.inv.fill(null);w.time=100;w.flags.raidwon=0;L.startRaid();const all=w.raid.all,rx=w.spawn[0]+40;const ground=()=>{stand(X);H.x=rx*S;H.y=w.surf[rx]*S-H.h-1;H.fallY=H.y};let seen=0,t=0;const kinds=new Set();
while(w.raid&&t<60*600){t++;ground();for(const f of L.FO)if(!f.gone&&/^raid/.test(f.k)){kinds.add(f.k);if(t%20===0){seen++;L.hitFoe(f,60,1,0,0,'melee')}}L.beat()}
ok(!w.raid&&w.flags.raidwon===1,'a raid of '+all+' comes ('+[...kinds]+') and is driven off in '+(t/60|0)+' s (struck by the test, hero unhurt)');L.FO.length=0;w.time=100;
// fishing
const px=X+14;for(let x=px;x<px+14;x++)for(let y=Y;y<Y+6;y++){L.setTile(x,y,0);w.liq[x*h+y]=L.LIQ(1,63)}
stand(px-2);hold('reedrod');L.give('worm',5,0,true);let got=0,casts=0,n0=H.stat.fish;for(;casts<5;casts++){stand(px-2);H.face=1;IN.ax=(px+7)*S;IN.ay=(Y-2)*S;IN.use=0;beats(40);IN.use=1;beats(1);IN.use=0;for(let q=0;q<900&&H.fish&&!H.fish.bite;q++)L.beat();if(H.fish&&H.fish.bite){got++;IN.use=1;beats(1);IN.use=0}beats(30)}
ok(got===casts&&H.stat.fish-n0===casts,'fishing: '+got+' bites in '+casts+' casts, landed '+(H.stat.fish-n0)+': '+H.inv.filter(s=>s&&!['reedrod','worm'].includes(s.k)).map(s=>s.k+':'+s.n).join(' '));
// wiring: a lever, a run of wire, a signal lamp, a shifting block and a door
stand(X);for(let x=X-4;x<=X+6;x++)for(let y=Y-8;y<Y;y++)L.setTile(x,y,0);
ok((()=>{const p=(k,x,y)=>{stand(x-3);hold(k);click(x,y);return L.count(k)===0};return p('lever',X+1,Y-1)&&p('wlamp',X+4,Y-1)})(),'lever and signal lamp are set by hand');
L.setTile(X+6,Y-1,T.gate);stand(X);hold('wire',20);for(let x=X+1;x<=X+6;x++){IN.ax=x*S+8;IN.ay=(Y-1)*S+8;IN.use=1;beats(6);IN.use=0;beats(2);if(x>X+3)stand(X+3)}
const wired=[1,2,3,4,5,6].filter(i=>w.wire[(X+i)*h+Y-1]).length;ok(wired===6,'wire laid cell by cell: '+wired+'/6');
const on=x=>w.meta[x*h+Y-1]&128;const was=[on(X+4),on(X+6)];stand(X);L.useAt(X+1,Y-1);beats(10);ok(on(X+4)!==was[0]&&on(X+6)!==was[1],'pulling the lever turns the lamp and moves the block');L.useAt(X+1,Y-1);beats(10);ok(on(X+4)===was[0]&&on(X+6)===was[1],'pulling it again puts both back');ok(w.flags.wired===1,'the wiring goal is met');
console.log('dead',H.dead,bad?bad+' BAD':'all ok');process.exitCode=bad?1:0;
