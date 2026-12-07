/* ---------- EV PLANLARI: her evin kendi planı, iki katı ---------- */
/* NS houses, each with a ground floor (z around 0) and an upper floor (z around -120); every floor is a 17 x 17 grid of 3 m cells made from its own seed:
   rooms of different sizes joined by corridors, so no two houses share a plan, and the stairs and the memory sit somewhere else in each */
const NS=8,FZ=[0,-120];
const mrng=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let t=M.imul(s^s>>>15,1|s);t=t+M.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296};
function genFloor(seed,f){const r=mrng(seed),ri=(a,b)=>a+(r()*(b-a+1)|0),G=[],RID=[];for(let j=0;j<17;j++){G.push(Array(17).fill('#'));RID.push(Array(17).fill(-1))}
 const rooms=[],free=(i0,j0,i1,j1)=>{for(let j=j0-1;j<=j1+1;j++)for(let i=i0-1;i<=i1+1;i++)if(j<1||i<1||j>15||i>15||G[j][i]!='#')return false;return true},
  room=(i0,j0,i1,j1)=>{const id=rooms.length;for(let j=j0;j<=j1;j++)for(let i=i0;i<=i1;i++){G[j][i]='.';RID[j][i]=id}const a=(i1-i0+1)*(j1-j0+1);rooms.push({i0,j0,i1,j1,id,h:f?2.7+r()*.6:a>=9?4.2+r()*3.2:3+r()*.7,cx:(i0+i1)/2,cz:(j0+j1)/2});return id};
 if(f==0){for(let j=13;j<=15;j++)G[j][8]='.';const w=ri(1,2),h=ri(1,2);room(8-w,12-h,8+w,12)}
 const want=f?ri(6,8):ri(5,7);for(let t=0;t<400&&rooms.length<want;t++){const w=ri(1,f?3:4),h=ri(1,f?2:3),i0=ri(1,15-w),j0=ri(1,(f?15:11)-h);if(free(i0,j0,i0+w,j0+h))room(i0,j0,i0+w,j0+h)}
 const dig=(a,b)=>{let i=M.round(a.cx),j=M.round(a.cz);const ti=M.round(b.cx),tj=M.round(b.cz),hf=r()<.5,st=()=>{if(G[j][i]=='#'){G[j][i]='.'}};
  if(hf){while(i!=ti){i+=M.sign(ti-i);st()}while(j!=tj){j+=M.sign(tj-j);st()}}else{while(j!=tj){j+=M.sign(tj-j);st()}while(i!=ti){i+=M.sign(ti-i);st()}}};
 for(let k=1;k<rooms.length;k++){let b=0,bd=1e9;for(let q=0;q<k;q++){const d=hy(rooms[q].cx-rooms[k].cx,rooms[q].cz-rooms[k].cz);if(d<bd){bd=d;b=q}}dig(rooms[k],rooms[b])}
 if(rooms.length>3)dig(rooms[rooms.length-1],rooms[ri(0,rooms.length-2)]);
 const bfs=(si,sj)=>{const D=[];for(let j=0;j<17;j++)D.push(Array(17).fill(-1));const q=[[si,sj]];D[sj][si]=0;while(q.length){const[i,j]=q.shift();for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const x=i+a,y=j+b;if(G[y]&&G[y][x]=='.'&&D[y][x]<0){D[y][x]=D[j][i]+1;q.push([x,y])}}}return D};
 /* a cell of a room against a wall, with the direction of that wall: the stairs stand there */
 const wallCell=(rm,avoid)=>{const l=[];for(let j=rm.j0;j<=rm.j1;j++)for(let i=rm.i0;i<=rm.i1;i++)for(const[a,b]of[[0,-1],[1,0],[-1,0]])if(G[j+b][i+a]=='#'&&!(avoid&&avoid[0]==i&&avoid[1]==j))l.push([i,j,a,b]);return l.length?l[ri(0,l.length-1)]:[M.round(rm.cx),M.round(rm.cz),0,-1]};
 const far=(D,skip)=>{let best=null,bd=-1;for(const rm of rooms){if(skip&&skip(rm))continue;const d=D[M.round(rm.cz)][M.round(rm.cx)];if(d>bd){bd=d;best=rm}}return best||rooms[0]};
 const L={G,RID,rooms,f};
 if(f==0){const D=bfs(8,15),rm=far(D,q=>q.id==0);L.up=wallCell(rm);L.upRoom=rm.id;L.peek=far(D,q=>q.id==rm.id);}
 else{const rm=rooms[ri(0,rooms.length-1)];L.dn=wallCell(rm);L.dnRoom=rm.id;const D=bfs(L.dn[0],L.dn[1]);const s=far(D,q=>q.id==rm.id);L.shard=[M.round(s.cx),M.round(s.cz)];L.shardRoom=s.id;L.peek=rooms[(s.id+1+ri(0,rooms.length-2))%rooms.length]}
 return L}
const LAY=[];for(let k=0;k<NS;k++)LAY.push([genFloor(9173+k*7919,0),genFloor(4421+k*6007,1)]);
const floorAt=z=>z<-60?1:0,cellOf=(x,z)=>{const f=floorAt(z),zz=z-FZ[f];return[M.floor((x-icx(x)+25.5)/3),M.floor((zz+25.5)/3),f]};
const slotOf=x=>M.max(0,M.min(NS-1,M.round((x-4500)/200)));
function inDop(x,z){const f=floorAt(z),r=LAY[slotOf(x)][f].G[M.floor((z-FZ[f]+25.5)/3)];return !!r&&r[M.floor((x-icx(x)+25.5)/3)]=='.'}
let MEM=new Set();try{MEM=new Set(JSON.parse(localStorage.getItem('yitik_m')||'[]'))}catch(e){}
