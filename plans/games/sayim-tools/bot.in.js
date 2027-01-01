ON.say=(s,b)=>log(s);ON.bell=d=>log('BELL '+(d[2]?d[2][0]:d));ON.over=()=>log('OUT!');ON.page=(k,o)=>{log('page '+k+' '+(o.n||o.why||''));PG=[k,o]};
var PG=null,V=process.argv[2]!=='q';function log(s){if(V)console.log('d'+G.day+' '+String(G.min/60|0).padStart(2,0)+':'+String(G.min%60|0).padStart(2,0)+' sus'+(G.sus|0)+' ['+G.p.x.toFixed(1)+','+G.p.y.toFixed(1)+'] '+s)}
fresh();const run=(f,max=400)=>{let n=0;while(!f()&&n<max*30){step(1/30,0,0);if(G.out)return;n++}return f()};
const goto=(x,y)=>{go(x,y);run(()=>!path.length&&!act,60)};
// walk the day by the bell: everywhere reachable
for(const d of DAY.slice(0,-1)){run(()=>G.min>=d[0]+2);const r=ROOMS[d[3]||'yard'];goto((r[0]+r[2])/2|0,(r[1]+r[3])/2+.5|0);log('in '+d[2][0]+' '+inRoom(d[3]||'yard',G.p.x,G.p.y));
 if(d[1]==='work'){for(let i=0;i<4;i++){goto(27,16);goto(31.5,15.5);goto(37.5,19.5)}log('bricks '+G.bricks+' cash '+G.cash);goto(39.5,15.5);if(PG&&PG[0]==='desk')log(JSON.stringify(PG[1].list))}
 if(d[1]==='meal'){goto(8,15.5);log('en '+G.en)}}
run(()=>G.min>=1250);goto(15.5,12.5);run(()=>G.min>=1300);goto(15.5,7.5);run(()=>G.min>=1325);log('cell? '+inRoom('cell',G.p.x,G.p.y));
G.inv=['digger','snips','dummy','digger','patch'];goto(14.5,7.5);log('dummy '+G.dummy);
run(()=>G.min>40&&G.min<100);
const col=16;goto(col+.5,8.5);
const C=()=>{};let tries=0;
goto(15.5,6.5);G.p.dir=2;G.p.x=15.5;G.p.y=6.35;let r=reach();log('reach '+(r&&r.n)+' '+JSON.stringify(WALLW()));
while(!gone(15,5)&&tries++<3000&&!G.out){const near_=G.guards.some(g=>sees(g,G.p.x,G.p.y)||near(g,G.p.x,G.p.y)<6&&Math.abs(g.x-15.5)<4);if(near_&&act)act=null;if(!near_&&!act){r=reach();if(r&&r.k==='dig')start(r)}step(1/10,0,0)}
log('dug '+gone(15,5)+' wear '+JSON.stringify(G.wear));
goto(15.5,4.5);log('strip');tries=0;
goto(15.5,3.3);G.p.dir=2;while(!gone(15,2)&&tries++<4000&&!G.out){const bm=beams.some(b=>Math.hypot(b.x-G.p.x,b.y-G.p.y)<2.6)||G.guards.some(g=>sees(g,G.p.x,G.p.y));if(bm){if(act)act=null;if(G.p.y<4.9)goto(15.5,5.5)}else{if(G.p.y>4)goto(15.5,3.3);G.p.dir=2;if(!act){r=reach();if(r&&r.k==='dig')start(r)}}step(1/15,0,0)}
log('fence '+gone(15,2)+' '+G.caught);goto(15.5,1);log('end out='+G.out+' caught='+G.caught);
