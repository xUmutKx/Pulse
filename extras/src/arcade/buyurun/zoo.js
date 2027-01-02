'use strict';
/* The zoo is a garden under the sky: wire or glass instead of walls, grass round about, and beasts that play. */
/* who lives where: kind, how many, how big, how quick, glass instead of wire, whether they have a ball */
const ZOO={z_lion:['lion',3,1,.34,0,1],z_giraffe:['giraffe',3,1,.24,0,0],z_monkey:['monkey',6,.9,.8,1,1],z_pengu:['penguin',7,.9,.55,1,0],z_elephant:['elebody',3,1,.2,0,1],z_zebra:['zebra',4,1,.4,0,1],z_panda:['panda',3,1,.3,1,1],z_flam:['flam',7,.95,.16,0,0]};
const LEGS={lion:[-.19,.15,.25,.09,0xd9a24a,1],giraffe:[-.17,.13,.52,.085,0xf0c050,2.2],elebody:[-.2,.14,.36,.14,0x9a9ca4,1.6],zebra:[-.17,.12,.38,.085,0xf6f3ea,1.6]};
/* The visitors' side is the row by the door; behind the rail the yard belongs to the beasts. */
for(const k in ZOO){const q=ROOMS[k],h=q.heart.put[0][0];q.heart={x:1,z:99,rows:['S.V'],w:3,d:1,put:[[h,1.2,96.2,0]]};q.sit=q.lie=null;q.min=[5,5];q.zoo=1;q.rest_=q.rest_.filter(p=>p[0]!=='bin'&&p[0]!=='plant')}
const yardOf=r=>{const[w,d]=sizeOf(r),[x,z]=midOf(r),s=r.r&3;return s===0?[x,z-.5,w,d-1]:s===2?[x,z+.5,w,d-1]:s===1?[x-.5,z,w-1,d]:[x+.5,z,w-1,d]};
{const u=lay;lay=()=>{u();wildc.fill(0);if(!S)return;for(const r of S.rooms)if(ZOO[r.k]){const q=planR(r);for(let j=0;j<q.d-1;j++)for(let i=0;i<q.w;i++)wildc[spot(r,i,j)]=1}fields.clear()}}
const onMuse=()=>kindNow()==='muse',GARDEN=[];
{const u=wallsOf;wallsOf=(r,tint)=>{const z=ZOO[r.k];if(!z)return u(r,tint);const[w,d]=sizeOf(r),x0=r.x-W/2,z0=r.z-ZO-.5,o=r.out>=0?[cx(r.out),cz(r.out)]:null,m=z[4]?M.zglass:M.zfence;
  const put=(x,y,a)=>{if(!o||Math.hypot(x-o[0],y-o[1])>.75)G3.put(m,x,0,y,a,1,tint||0xffffff)};
  for(let i=0;i<w;i++){put(x0+i+.5,z0,0);put(x0+i+.5,z0+d,PI)}for(let j=0;j<d;j++){put(x0,z0+j+.5,PI/2);put(x0+w,z0+j+.5,-PI/2)}}}
{const u=plan;plan=()=>{u();GARDEN.length=0;if(!onMuse())return;const zoos=S.rooms.filter(r=>ZOO[r.k]&&(r.f||0)===flr);
  for(let c=flr*FL;c<(flr+1)*FL;c++){if(own[c]!==0)continue;const i=c%W,j=(c/W|0)%H;if(!zoos.some(r=>{const[w,d]=sizeOf(r);return i>=r.x-2&&i<r.x+w+2&&j>=r.z-2&&j<r.z+d+2}))continue;tk[c]='fGrass';tcol[c]=0x2c6420}}}
function beasts(){if(!S)return;const g=G3.st;for(const[x,z]of GARDEN)G3.put(M.zbush,x,0,z,x*3,.6);
  for(const r of S.rooms){const q=ZOO[r.k];if(!q||(r.f||0)!==flr||r.mk>0)continue;const[kind,n,s,sp,,ball]=q,[mx,mz,w,d]=yardOf(r),rx=Math.max(.4,w/2-.9),rz=Math.max(.4,d/2-1),L=LEGS[kind];
    /* the ball rolls its own way; whoever plays runs after it */
    const at=v=>[mx+Math.sin(v*1.3)*rx*.8,mz+Math.sin(v*2.1+r.id)*rz*.8];
    if(ball){const[bx,bz]=at(tm*sp*1.6);g.push().move(bx,Math.abs(Math.sin(tm*5))*.08,bz).ry(tm*2).rz(tm*4%TAU*0);G3.draw(M.zball,0xffffff);g.pop()}
    for(let i=0;i<n;i++){const plays=ball&&i<2,dir=i%2?-1:1,k=.5+.5*((i*7)%4)/3,ph=tm*sp*13+i*2,rest=!plays&&Math.sin(tm*.33+i*2.1+r.id)>.7;let X,Z,X1,Z1;
      if(plays){const v=tm*sp*1.6-.45-i*.3;[X,Z]=at(v);[X1,Z1]=at(v+.05)}else{const u=(rest?Math.floor(tm*.05)*2:tm*sp*.55*dir)+i*TAU/n+r.id;X=mx+Math.cos(u)*rx*k;Z=mz+Math.sin(u)*rz*k;X1=mx+Math.cos(u+.05*dir)*rx*k;Z1=mz+Math.sin(u+.05*dir)*rz*k}
      const ry=Math.atan2(-(Z1-Z),X1-X),size=s*(i>=n-1&&n>2?.65:1),trick=Math.sin(tm*.5+i*3.7+r.id*2)>.86;
      let hop=0;if(kind==='monkey'&&!rest)hop=Math.abs(Math.sin(ph*.6))*.2;else if(plays&&kind!=='elebody')hop=Math.abs(Math.sin(ph*.5))*.1;
      g.push().move(X,hop,Z).ry(ry).size(size);
      if(trick&&kind==='monkey')g.move(0,.25,0).rz(-tm*7%TAU).move(0,-.25,0);                  // a somersault
      if(trick&&kind==='panda')g.move(0,.25,0).rx(tm*4%TAU).move(0,-.25,0);                    // rolling over and over
      if(kind==='penguin'){if(trick)g.move(0,.12,0).rz(-1.35);else if(!rest)g.rx(Math.sin(ph)*.2)}   // sliding on its belly, or waddling
      if(kind==='lion'&&rest)g.move(0,-.15,0);                                                  // lying down
      if(kind==='giraffe'&&rest)g.rz(-.22+Math.sin(tm*2+i)*.05);
      if(kind==='flam')g.rx(Math.sin(tm*1.5+i)*.05);
      if(L){const[back,front,y,zz,col,h]=L;for(let a=0;a<2;a++)for(const side of[-1,1]){g.push().move(a?front:back,y,side*zz).rz(rest?(kind==='lion'?1.35:0):Math.sin(ph*.6+(a+(side>0?1:0))*PI)*.45).size(1,h,1);G3.draw(M.zleg,col);g.pop()}}
      G3.draw(M[kind],0xffffff);
      if(kind==='elebody'){const up=trick?1.9:Math.sin(tm*1.7+i)*.35;g.push().move(.52,.62,0).rz(up);G3.draw(M.trunk_,0xffffff);g.pop()}
      g.pop();
      if(trick&&kind==='elebody'){const fx=X+Math.cos(ry)*.75*size,fz=Z-Math.sin(ry)*.75*size;for(let j=0;j<6;j++){const f=(tm*1.4+j/6)%1;G3.put(M.dot,fx+Math.cos(ry)*f*.4,.8*size+Math.sin(f*PI)*.5-f*.6,fz-Math.sin(ry)*f*.4,0,.9,0x60c0f0,.4)}}
      if(rest&&kind==='lion'&&i===2)for(let j=0;j<2;j++){const f=(tm*.4+j/2)%1;G3.put(M.dot,X+.3,.6+f*.5,Z,0,.5+f,0xd8e8ff)}}}}
{const u=folks;folks=()=>{u();beasts()}}
