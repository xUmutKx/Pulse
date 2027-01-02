/* Load Bearing: the kit the maps are built with. Boxes, walls with windows, stairs, roofs, whole houses with rooms and what stands in them. Everything is put down by rules, nothing is a picture of a real place. */
'use strict';
const GL=12;                                          // the ground's top
/* furniture: size [w,h,d], then boxes [x,y,z,X,Y,Z,stuff]; the front looks to +z. A stuff of '1' '2' is filled in by the one who places it. */
const FUR={
 table:[[14,7,9],[[0,6,0,14,7,9,'1'],[0,0,0,1,6,1,'1'],[13,0,0,14,6,1,'1'],[0,0,8,1,6,9,'1'],[13,0,8,14,6,9,'1']],['wood']],
 round:[[9,7,9],[[1,6,1,8,7,8,'1'],[0,6,3,9,7,6,'1'],[3,6,0,6,7,9,'1'],[4,0,4,5,6,5,'2'],[3,0,3,6,1,6,'2']],['woodlight','steeldark']],
 chair:[[4,8,4],[[0,3,0,4,4,4,'1'],[0,4,0,4,8,1,'1'],[0,0,0,1,3,1,'1'],[3,0,0,4,3,1,'1'],[0,0,3,1,3,4,'1'],[3,0,3,4,3,4,'1']],['wood']],
 stool:[[3,5,3],[[0,4,0,3,5,3,'1'],[1,0,1,2,4,2,'2']],['plasred','steeldark']],
 sofa:[[18,7,7],[[0,1,0,18,3,7,'1'],[0,3,0,18,7,2,'1'],[0,3,2,2,5,7,'1'],[16,3,2,18,5,7,'1'],[0,0,0,1,1,1,'wooddark'],[17,0,0,18,1,1,'wooddark'],[0,0,6,1,1,7,'wooddark'],[17,0,6,18,1,7,'wooddark']],['cloth']],
 armchair:[[8,7,7],[[0,1,0,8,3,7,'1'],[0,3,0,8,7,2,'1'],[0,3,2,2,5,7,'1'],[6,3,2,8,5,7,'1'],[0,0,0,1,1,1,'wooddark'],[7,0,6,8,1,7,'wooddark'],[7,0,0,8,1,1,'wooddark'],[0,0,6,1,1,7,'wooddark']],['cloth']],
 bed:[[12,6,17],[[0,1,0,12,2,17,'wooddark'],[0,2,1,12,4,17,'clothcream'],[0,4,6,12,5,17,'1'],[1,4,1,5,5,4,'clothcream'],[7,4,1,11,5,4,'clothcream'],[0,0,0,12,6,1,'wooddark'],[0,0,16,1,1,17,'wooddark'],[11,0,16,12,1,17,'wooddark']],['clothblue']],
 shelf:[[12,16,3],[[0,0,0,12,16,1,'1'],[0,0,0,1,16,3,'1'],[11,0,0,12,16,3,'1'],[1,0,1,11,1,3,'1'],[1,5,1,11,6,3,'1'],[1,10,1,11,11,3,'1'],[1,15,1,11,16,3,'1'],[1,1,1,9,4,2,'books'],[2,6,1,11,9,2,'books'],[1,11,1,7,14,2,'books']],['wooddark']],
 rack:[[20,17,5],[[0,0,0,1,17,1,'steeldark'],[19,0,0,20,17,1,'steeldark'],[0,0,4,1,17,5,'steeldark'],[19,0,4,20,17,5,'steeldark'],[0,2,0,20,3,5,'sheet'],[0,8,0,20,9,5,'sheet'],[0,14,0,20,15,5,'sheet'],[2,3,1,7,7,4,'1'],[9,3,1,13,6,4,'2'],[3,9,1,9,13,4,'2'],[12,9,1,18,12,4,'1'],[5,15,1,10,17,4,'1']],['ply','plasblue']],
 desk:[[14,7,7],[[0,6,0,14,7,7,'1'],[0,0,0,1,6,7,'1'],[9,0,0,14,6,7,'1'],[1,2,0,9,6,1,'1'],[4,8,1,10,12,2,'screen'],[6,7,1,8,8,3,'plasblack'],[4,7,4,10,8,6,'plasblack']],['woodlight']],
 cabinet:[[7,11,5],[[0,0,0,7,11,5,'1'],[3,3,5,4,4,5,'steel']],['sheet']],
 wardrobe:[[12,17,5],[[0,0,0,12,17,1,'1'],[0,0,0,1,17,5,'1'],[11,0,0,12,17,5,'1'],[0,0,0,12,1,5,'1'],[0,16,0,12,17,5,'1'],[1,1,4,6,16,5,'1'],[6,1,4,11,16,5,'2'],[2,6,1,10,14,3,'clothgrey']],['wood','woodlight']],
 fridge:[[6,15,6],[[0,0,0,6,15,6,'paintwhite'],[1,1,1,5,14,5,'0'],[5,8,6,6,12,6,'steel']],[]],
 stove:[[6,8,6],[[0,0,0,6,8,6,'1'],[1,2,5,5,6,6,'glassdark'],[1,8,1,3,8,3,'steeldark']],['paintwhite']],
 counter:[[16,8,6],[[0,0,0,16,7,5,'1'],[0,7,0,16,8,6,'2'],[1,1,1,15,6,4,'0']],['woodwhite','marble']],
 sink:[[8,8,6],[[0,0,0,8,7,5,'1'],[0,7,0,8,8,6,'tilewhite'],[2,7,1,6,8,5,'steel'],[4,8,0,5,10,1,'chrome']],['woodwhite']],
 wc:[[4,8,6],[[1,0,1,3,3,5,'tilewhite'],[0,3,1,4,4,6,'tilewhite'],[0,4,0,4,8,2,'tilewhite']],[]],
 bath:[[14,5,7],[[0,0,0,14,5,7,'tilewhite'],[1,1,1,13,5,6,'0']],[]],
 basin:[[6,8,4],[[0,6,0,6,8,4,'tilewhite'],[2,0,1,4,6,3,'tilewhite'],[1,7,1,5,8,3,'0'],[1,10,0,5,15,0,'glass']],[]],
 tv:[[12,11,3],[[0,0,0,12,3,3,'wooddark'],[1,4,1,11,10,2,'screen'],[5,3,1,7,4,2,'plasblack']],[]],
 plant:[[5,12,5],[[1,0,1,4,3,4,'tileterra'],[2,3,2,3,6,3,'bark'],[0,6,1,5,9,4,'leaf'],[1,6,0,4,11,5,'leaf']],[]],
 crate:[[8,8,8],[[0,0,0,8,8,8,'1'],[1,1,1,7,7,7,'0']],['wood']],
 carton:[[6,5,5],[[0,0,0,6,5,5,'1'],[1,1,1,5,4,4,'0']],['ply']],
 pallet:[[10,2,8],[[0,1,0,10,2,8,'1'],[0,0,0,2,1,8,'1'],[4,0,0,6,1,8,'1'],[8,0,0,10,1,8,'1']],['wood']],
 barrel:[[5,8,5],[[1,0,0,4,8,5,'1'],[0,0,1,5,8,4,'1']],['sheetblue']],
 fuel:[[5,8,5],[[1,0,0,4,8,5,'fuel'],[0,0,1,5,8,4,'fuel']],[]],
 gas:[[4,9,4],[[0,1,0,4,7,4,'gas'],[1,0,1,3,1,3,'steel'],[1,7,1,3,8,3,'steel']],[]],
 boom:[[6,5,5],[[0,0,0,6,5,5,'boom']],[]],
 safe:[[7,8,7],[[0,0,0,7,8,7,'safe']],[]],
 server:[[6,16,7],[[0,0,0,6,16,7,'server']],[]],
 piano:[[13,10,6],[[0,0,0,13,10,3,'paintblack'],[0,4,3,13,6,6,'paintblack'],[1,6,3,12,6,6,'plwhite'],[0,0,5,1,4,6,'paintblack'],[12,0,5,13,4,6,'paintblack']],[]],
 vending:[[7,15,6],[[0,0,0,7,15,6,'1'],[1,5,5,6,13,6,'lampwhite'],[1,2,5,4,3,6,'plasblack']],['paintred']],
 bench:[[14,6,5],[[0,2,1,14,3,5,'wood'],[0,4,0,14,6,1,'wood'],[1,0,1,2,4,2,'steeldark'],[12,0,1,13,4,2,'steeldark'],[1,0,4,2,2,5,'steeldark'],[12,0,4,13,2,5,'steeldark']],[]],
 bin:[[4,7,4],[[0,0,0,4,7,4,'1'],[1,1,1,3,7,3,'0']],['plasgreen']],
 skip:[[18,9,9],[[0,0,0,18,1,9,'1'],[0,1,0,18,9,1,'1'],[0,1,8,18,9,9,'1'],[0,1,0,1,9,9,'1'],[17,1,0,18,9,9,'1']],['sheetgreen']],
 cone:[[3,5,3],[[0,0,0,3,1,3,'plasorange'],[1,1,1,2,5,2,'plasorange'],[1,3,1,2,4,2,'plwhite']],[]],
 tyre:[[6,2,6],[[1,0,0,5,2,6,'rubber'],[0,0,1,6,2,5,'rubber'],[2,0,2,4,2,4,'0']],[]],
 bike:[[3,8,13],[[1,0,0,2,5,4,'rubber'],[1,0,9,2,5,13,'rubber'],[1,4,3,2,5,11,'paintred'],[1,5,3,2,6,5,'plasblack'],[0,7,9,3,8,10,'steel'],[1,5,9,2,8,10,'steel']],[]],
 pew:[[24,7,5],[[0,2,1,24,3,5,'1'],[0,3,0,24,7,1,'1'],[0,0,0,1,5,5,'1'],[23,0,0,24,5,5,'1']],['wooddark']],
 bunk:[[9,14,17],[[0,0,0,1,14,1,'steeldark'],[8,0,0,9,14,1,'steeldark'],[0,0,16,1,14,17,'steeldark'],[8,0,16,9,14,17,'steeldark'],[0,3,0,9,5,17,'clothgrey'],[0,10,0,9,12,17,'clothgrey']],[]],
 till:[[6,4,5],[[0,0,0,6,2,5,'plasblack'],[1,2,1,5,4,2,'screen']],[]],
 statue:[[7,20,7],[[0,0,0,7,4,7,'marble'],[2,4,2,5,11,5,'marble'],[1,11,2,6,16,5,'marble'],[2,16,2,5,20,5,'marble']],[]],
 vase:[[3,6,3],[[0,1,0,3,4,3,'tileblue'],[1,0,1,2,6,2,'tileblue']],[]],
 globe:[[3,5,3],[[0,2,0,3,5,3,'plasblue'],[1,0,1,2,2,2,'gold']],[]],
 trophy:[[3,6,3],[[1,0,1,2,3,2,'gold'],[0,3,0,3,6,3,'gold']],[]],
 cash:[[4,3,3],[[0,0,0,4,3,3,'plasgreen'],[1,0,0,2,3,3,'paper']],[]],
 core:[[4,7,4],[[0,0,0,4,7,4,'badconc'],[0,3,0,4,4,4,'target']],[]],
 ledger:[[5,2,6],[[0,0,0,5,2,6,'books'],[0,2,0,5,2,6,'target']],[]],
 caseT:[[8,5,3],[[0,0,0,8,4,3,'target'],[3,4,1,5,5,2,'steel']],[]],
 drum:[[6,9,6],[[1,0,0,5,9,6,'sheetyel'],[0,0,1,6,9,5,'sheetyel'],[1,3,0,5,5,6,'plasblack'],[0,3,1,6,5,5,'plasblack']],[]]};
/** A grid {v,sx,sy,sz,n} of a piece of furniture; stuff: what '1' and '2' are. rot 0..3 quarter turns. */
function model(name,stuff=[],rot=0){const[[w,h,d],b,def]=typeof name==='string'?FUR[name]:name,s=rot&1?[d,h,w]:[w,h,d],v=new Uint8Array(s[0]*s[1]*s[2]);for(const q of b)stamp(q,w,d,rot,(x,y,z,m)=>{if(x>=0&&y>=0&&z>=0&&x<s[0]&&y<s[1]&&z<s[2])v[x+z*s[0]+y*s[0]*s[2]]=m},stuff,def);let n=0;for(const m of v)if(m)n++;return{v,sx:s[0],sy:s[1],sz:s[2],n,x:0,y:0,z:0}}
function stamp([x0,y0,z0,x1,y1,z1,m],w,d,rot,put,stuff,def){if(y1===y0)y1++;if(z1===z0)z1++;const M=m==='0'?0:m==='1'?MAT[stuff[0]||def[0]]:m==='2'?MAT[stuff[1]||def[1]||def[0]]:MAT[m];for(let y=y0;y<y1;y++)for(let z=z0;z<z1;z++)for(let x=x0;x<x1;x++){const[a,b]=rot===0?[x,z]:rot===1?[z,w-1-x]:rot===2?[w-1-x,d-1-z]:[d-1-z,x];put(a,y,b,M)}}
class Build{
  constructor(W,H,D,seed=1){this.w=new World(W,H,D);this.W=W;this.H=H;this.D=D;this.r=RNG(seed);this.things=[];this.cars=[];this.spots={};this.w.rim=GL;this.marks=[];this.bots=[];this.signs=[]}
  box(x,y,z,X,Y,Z,m){const{W,H,D}=this,w=this.w,M=m===0?0:typeof m==='string'?MAT[m]:m;if(M===undefined)throw Error('no stuff '+m);x=Math.max(0,x|0);y=Math.max(0,y|0);z=Math.max(0,z|0);X=Math.min(W,X|0);Y=Math.min(H,Y|0);Z=Math.min(D,Z|0);if(X<=x)return this;for(let b=y;b<Y;b++)for(let c=z;c<Z;c++){const r=c*W+b*w.WD;w.v.fill(M,r+x,r+X)}return this}
  set(x,y,z,m){x|=0;y|=0;z|=0;if(x<0||y<0||z<0||x>=this.W||y>=this.H||z>=this.D)return this;this.w.v[this.w.i(x,y,z)]=typeof m==='string'?MAT[m]:m;return this}
  get(x,y,z){return this.w.get(x|0,y|0,z|0)}
  /** Only where nothing is yet. */
  soft(x,y,z,m){if(!this.get(x,y,z))this.set(x,y,z,m);return this}
  ground(m='grass',under='dirt',h=GL){this.box(0,0,0,this.W,2,this.D,'bedrock').box(0,2,0,this.W,h-1,this.D,under).box(0,h-1,0,this.W,h,this.D,m);return this}
  path(x,z,X,Z,m){return this.box(x,GL-1,z,X,GL,Z,m)}
  /** A street along x or z with pavement and a broken line. */
  road(x,z,X,Z,o={}){const k=o.side??10,a=X-x>Z-z;this.path(x,z,X,Z,o.m||'asphalt');if(k){if(a){this.box(x,GL-1,z-k,X,GL+1,z,'paving');this.box(x,GL-1,Z,X,GL+1,Z+k,'paving')}else{this.box(x-k,GL-1,z,x,GL+1,Z,'paving');this.box(X,GL-1,z,X+k,GL+1,Z,'paving')}}const c=a?z+Z>>1:x+X>>1;if(o.line!==0)for(let i=a?x:z;i<(a?X:Z);i+=22)a?this.path(i,c,Math.min(X,i+12),c+1,'roadline'):this.path(c,i,c+1,Math.min(Z,i+12),'roadline');return this}
  /** Open the pavement where a street crosses. */
  crossing(x,z,X,Z){this.box(x,GL,z,X,GL+1,Z,0);return this.path(x,z,X,Z,'asphalt')}
  hollow(x,y,z,X,Y,Z,m,t=2){this.box(x,y,z,X,Y,Z,m);return this.box(x+t,y+t,z+t,X-t,Y-t,Z-t,0)}
  cyl(x,y,z,r,h,m,t=0,ax='y'){const M=m?MAT[m]:0,R=r*r,I=t?(r-t)*(r-t):-1;for(let a=-Math.ceil(r);a<=r;a++)for(let b=-Math.ceil(r);b<=r;b++){const d=(a+.5)**2+(b+.5)**2;if(d>R||d<I)continue;for(let k=0;k<h;k++)ax==='y'?this.set(x+a,y+k,z+b,M):ax==='x'?this.set(x+k,y+a,z+b,M):this.set(x+a,y+b,z+k,M)}return this}
  ball(x,y,z,r,m,sq=1,hole=0){const M=MAT[m];for(let b=-Math.ceil(r);b<=r;b++)for(let c=-Math.ceil(r);c<=r;c++)for(let a=-Math.ceil(r);a<=r;a++){const d=a*a+b*b*sq+c*c;if(d<=r*r&&d>=hole*hole)this.set(x+a,y+b,z+c,M)}return this}
  line(a,b,m,t=1){const n=Math.ceil(Math.max(Math.abs(b[0]-a[0]),Math.abs(b[1]-a[1]),Math.abs(b[2]-a[2])))*1.2+1,M=MAT[m];for(let i=0;i<=n;i++){const k=i/n,x=Math.round(lerp(a[0],b[0],k)),y=Math.round(lerp(a[1],b[1],k)),z=Math.round(lerp(a[2],b[2],k));for(let u=0;u<t;u++)for(let v=0;v<t;v++)for(let w=0;w<t;w++)this.set(x+u,y+v,z+w,M)}return this}
  /** Steps going up along a side: dir 0 +x, 1 +z, 2 -x, 3 -z. Filled one below, so that they hang together. */
  stairs(x,y,z,dir,n,w,m='concrete',o={}){const M=typeof m==='string'?MAT[m]:m;for(let i=0;i<n;i++)for(let k=0;k<w;k++){const a=dir===0?[x+i,z+k]:dir===1?[x+k,z+i]:dir===2?[x-i,z+k]:[x+k,z-i];for(let h=o.full?-i:-1;h<1;h++)if(y+i+h>=y)this.set(a[0],y+i+h,a[1],M);if(o.clear!==0)for(let h=1;h<17;h++)this.set(a[0],y+i+h,a[1],0)}if(o.rail){for(let i=0;i<n;i++)for(const k of o.rail===2?[0,w-1]:[w-1]){const a=dir===0?[x+i,z+k]:dir===1?[x+k,z+i]:dir===2?[x-i,z+k]:[x+k,z-i];if(i%4===0)for(let h=1;h<8;h++)this.set(a[0],y+i+h,a[1],'steeldark');this.set(a[0],y+i+8,a[1],'steeldark')}}return this}
  /** Furniture that stands in the world. rot: which way its front looks: 0 +z, 1 +x, 2 -z, 3 -x. */
  put(n,x,y,z,rot=0,...stuff){const f=FUR[n],r=[0,1,2,3][rot&3];for(const q of f[1])stamp(q,f[0][0],f[0][2],r===1?3:r===3?1:r,(a,b,c,m)=>{if(m||q[6]==='0')this.set(x+a,y+b,z+c,m)},stuff,f[2]);return this}
  size(n,rot=0){const s=FUR[n][0];return rot&1?[s[2],s[1],s[0]]:s}
  /** A thing that can be moved. */
  thing(n,x,y,z,o={}){this.things.push({n,x,y,z,yaw:o.yaw||0,stuff:o.stuff||[],tag:o.tag||null,o});return this}
  lamp(x,y,z,c='lampwarm',r=12,o={}){if(o.body!==0){this.set(x,y,z,c);if(o.wide){this.set(x+1,y,z,c);this.set(x,y,z+1,c);this.set(x+1,y,z+1,c)}}const k=ML[MAT[c]].c[0],q=o.k||1;this.w.lamps.push({x,y:y-(o.up?-1:1),z,c:[k[0]*q,k[1]*q,k[2]*q],r,m:0,sx:x,sy:y,sz:z,sm:MAT[c]});return this}
  /* plants */
  tree(x,z,o={}){const r=this.r,k=o.kind||'round',y=o.y??GL,h=o.h||r.i(20,32),leaf=o.leaf||r.p(['leaf','leaf','leafdark']),bark=o.bark||'bark';if(k==='pine'){this.box(x-1,y,z-1,x+1,y+h,z+1,bark);for(let i=0;i<4;i++){const R=(11-i*2.4)*(h/28),Y=y+h*.25+i*h*.2;for(let b=0;b<h*.26;b++){const q=R*(1-b/(h*.27));for(let a=-Math.ceil(q);a<=q;a++)for(let c=-Math.ceil(q);c<=q;c++)if(a*a+c*c<=q*q&&h3(x+a,Y+b|0,z+c)<.86)this.soft(x+a,Y+b,z+c,o.snow&&b>h*.1&&h3(a,b,c)<.45?'snow':leaf)}}}
    else if(k==='palm'){let X=x;for(let i=0;i<h;i++){X=x+Math.round(Math.sin(i/h*1.2)*4);this.box(X-1,y+i,z-1,X+1,y+i+1,z+1,'woodgrey')}for(let a=0;a<8;a++){const q=a/8*TAU;for(let i=0;i<13;i++){const Y=y+h+2-Math.pow(i/5.2,2)+Math.min(3,i*.6);for(let e=-1;e<=1;e++)this.soft(X+Math.cos(q)*i-Math.sin(q)*e,Y,z+Math.sin(q)*i+Math.cos(q)*e,leaf)}}}
    else if(k==='bare'){this.box(x-1,y,z-1,x+1,y+h*.6,z+1,bark);for(let i=0;i<9;i++){const a=r()*TAU,Y=y+h*(.3+i*.05),l=r.r(6,12);this.line([x,Y,z],[x+Math.cos(a)*l,Y+l*.8,z+Math.sin(a)*l],bark)}}
    else{this.box(x-1,y,z-1,x+1,y+h*.55,z+1,bark);if(h>24)this.box(x-2,y,z-1,x+2,y+4,z+1,bark);const n=r.i(3,5);for(let i=0;i<n;i++){const a=r()*TAU,d=i?h*.17:0,R=h*r.r(.2,.28),cx=x+Math.cos(a)*d,cy=y+h*.62+r.r(-2,4),cz=z+Math.sin(a)*d;for(let b=-R|0;b<=R;b++)for(let c=-R|0;c<=R;c++)for(let e=-R|0;e<=R;e++)if(e*e+b*b*1.35+c*c<=R*R*(.8+.35*h3(cx+e|0,cy+b|0,cz+c|0)))this.soft(cx+e,cy+b,cz+c,leaf)}}return this}
  bush(x,z,r=4,m='leaf',y=GL){for(let b=0;b<r*1.2;b++)for(let c=-r;c<=r;c++)for(let a=-r;a<=r;a++)if(a*a+b*b*1.3+c*c<=r*r*(.7+.5*h3(x+a,b,z+c)))this.soft(x+a,y+b,z+c,m);return this}
  hedge(x,z,X,Z,h=9,m='leafdark'){for(let a=x;a<X;a++)for(let c=z;c<Z;c++)for(let b=0;b<h+(h3(a,1,c)>.7?1:0);b++)this.soft(a,GL+b,c,m);return this}
  fence(x,z,X,Z,o={}){const a=X-x>=Z-z,h=o.h||9,m=o.m||'woodwhite',L=a?X-x:Z-z;for(let i=0;i<=L;i++){const p=a?[x+i,z]:[x,z+i],y=o.y??GL;if(o.kind==='mesh'){if(i%16===0||i===L)for(let b=0;b<h;b++)this.set(p[0],y+b,p[1],'steeldark');else for(let b=0;b<h-1;b++)this.set(p[0],y+b,p[1],'mesh')}else if(o.kind==='wall')for(let b=0;b<h;b++){this.set(p[0],y+b,p[1],m);a?this.set(p[0],y+b,p[1]+1,m):this.set(p[0]+1,y+b,p[1],m)}else{if(i%3!==2)for(let b=0;b<h;b++)this.set(p[0],y+b,p[1],m);this.set(p[0],y+3,p[1],m);this.set(p[0],y+h-3,p[1],m)}}return this}
  post(x,z,o={}){const h=o.h||34,y=o.y??GL,d=o.dir??0,[dx,dz]=[[1,0],[0,1],[-1,0],[0,-1]][d];this.box(x,y,z,x+1,y+h,z+1,o.m||'steeldark');for(let i=0;i<7;i++)this.set(x+dx*i,y+h,z+dz*i,o.m||'steeldark');this.box(x+dx*5-(dx?0:1),y+h-1,z+dz*5-(dz?0:1),x+dx*5+2,y+h,z+dz*5+2,o.c||'lampwarm');this.w.lamps.push({x:x+dx*5,y:y+h-3,z:z+dz*5,c:(o.c?ML[MAT[o.c]].c[0]:[255,205,130]).map(v=>v*(o.k||.9)),r:o.r||16,sx:x+dx*5,sy:y+h-1,sz:z+dz*5,sm:MAT[o.c||'lampwarm'],night:!o.always});return this}
  /* walls with holes */
  win(x,y,z,X,Y,Z,m='glass',frame){/* a pane one thick in the middle of a wall */this.box(x,y,z,X,Y,Z,0);const a=X-x<Z-z;if(a)this.box(x+((X-x)>>1),y,z,x+((X-x)>>1)+1,Y,Z,m);else this.box(x,y,z+((Z-z)>>1),X,Y,z+((Z-z)>>1)+1,m);if(frame){if(a){const c=x+((X-x)>>1);this.box(c,y,z,c+1,y+1,Z,frame).box(c,Y-1,z,c+1,Y,Z,frame).box(c,y,z,c+1,Y,z+1,frame).box(c,y,Z-1,c+1,Y,Z,frame).box(c,y,(z+Z)>>1,c+1,Y,((z+Z)>>1)+1,frame)}else{const c=z+((Z-z)>>1);this.box(x,y,c,X,y+1,c+1,frame).box(x,Y-1,c,X,Y,c+1,frame).box(x,y,c,x+1,Y,c+1,frame).box(X-1,y,c,X,Y,c+1,frame).box((x+X)>>1,y,c,((x+X)>>1)+1,Y,c+1,frame)}}return this}
  gable(x,y,z,X,Z,m='roofred',o={}){const a=o.along?o.along==='x':X-x>=Z-z,e=o.over??3,half=Math.ceil(((a?Z-z:X-x)/2+e)),sl=o.slope||.75;for(let i=0;i<half;i++){const Y=y+Math.floor((i)*sl)-Math.floor(e*sl);const p=(u,v)=>{if(a)this.box(x-e,Y,u,X+e,Y+2,v,m);else this.box(u,Y,z-e,v,Y+2,Z+e,m)};const lo=(a?z:x)-e+i,hi=(a?Z:X)+e-i;if(lo>hi-1)break;p(lo,lo+1);p(hi-1,hi);if(i>=e&&o.wall){/* the gable end */if(a){this.box(x,y-1,lo,x+2,Y,lo+1,o.wall).box(X-2,y-1,lo,X,Y,lo+1,o.wall).box(x,y-1,hi-1,x+2,Y,hi,o.wall).box(X-2,y-1,hi-1,X,Y,hi,o.wall)}else{this.box(lo,y-1,z,lo+1,Y,z+2,o.wall).box(lo,y-1,Z-2,lo+1,Y,Z,o.wall).box(hi-1,y-1,z,hi,Y,z+2,o.wall).box(hi-1,y-1,Z-2,hi,Y,Z,o.wall)}}}return this}
  /** A house: shell, windows, rooms cut out of it, stairs, doors, furniture, roof. Gives {x,z,X,Z,y,top,rooms,fl}. */
  house(x,z,W,D,o={}){const r=this.r,n=o.floors||1,fh=o.fh||24,y0=o.y??GL,wall=o.wall||'brick',inner=o.inner||'plaster',flo=o.floor||'wood',t=o.t||2,X=x+W,Z=z+D,S=o.stairs!==0&&n>1,out={x,z,X,Z,y:y0,rooms:[],fl:[]};this.box(x,y0-1,z,X,y0,Z,o.base||'concrete');
    const sw=S?{x:o.sx??x+t+1,z:o.sz??z+t+1,w:16,d:fh+6}:null;
    for(let f=0;f<n;f++){const y=y0+f*fh,w=f===0&&o.wall0?o.wall0:wall;out.fl.push(y);this.box(x,y,z,X,y+fh,Z,w);this.box(x+t,y,z+t,X-t,y+fh-2,Z-t,0);if(inner!=='0')this.lining(x+t,y,z+t,X-t,y+fh-2,Z-t,inner,w);this.box(x+t,y+fh-2,z+t,X-t,y+fh-1,Z-t,o.ceil||'plwhite');this.box(x+t,y+fh-1,z+t,X-t,y+fh,Z-t,f===n-1?(o.top||'concdark'):flo);if(f===0)this.box(x+t,y-1,z+t,X-t,y,Z-t,o.floor0||flo);
      if(o.cols)for(let a=x+t+o.cols;a<X-t-4;a+=o.cols)for(let c=z+t+o.cols;c<Z-t-4;c+=o.cols)this.box(a,y,c,a+3,y+fh-2,c+3,o.colm||'concrete')}
    // rooms
    for(let f=0;f<n;f++){const y=y0+f*fh,h=fh-2,min=o.room||34,rooms=[];const cut=(a,c,A,C,d)=>{const w=A-a,q=C-c,big=Math.max(w,q);if(d>5||big<min*1.55||o.open&&(o.open===true||o.open.includes(f))){rooms.push([a,c,A,C]);return}const v=w>=q,L=v?w:q;let p=Math.round(L*r.r(.38,.62)),ok=true;const at=(v?a:c)+p;if(sw&&(v?at>sw.x-3&&at<sw.x+sw.w+3&&c<sw.z+sw.d+3&&C>sw.z:at>sw.z-3&&at<sw.z+sw.d+4&&a<sw.x+sw.w+3&&A>sw.x)){const q2=v?sw.x+sw.w+2:sw.z+sw.d+3;if(q2-(v?a:c)<14||(v?A:C)-q2<16){rooms.push([a,c,A,C]);return}p=q2-(v?a:c)}
          const e=(v?a:c)+p,pw=o.part||'plaster';if(v)this.box(e,y,c,e+1,y+h,C,pw);else this.box(a,y,e,A,y+h,e+1,pw);const lo=v?c:a,hi=v?C:A,dr=Math.round(lo+(hi-lo)*r.r(.2,.8)-4),dd=clamp(dr,lo+3,hi-10);if(v)this.doors.push([e,y,dd,'z',o.door]);else this.doors.push([dd,y,e,'x',o.door]);if(v){cut(a,c,e,C,d+1);cut(e+1,c,A,C,d+1)}else{cut(a,c,A,e,d+1);cut(a,e+1,A,C,d+1)}};
      this.doors=[];if(o.rooms===0)rooms.push([x+t,z+t,X-t,Z-t]);else cut(x+t,z+t,X-t,Z-t,0);for(const[a,b,c,k]of this.doors){if(k==='z')this.box(a,b,c,a+1,b+17,c+8,0);else this.box(a,b,c,a+8,b+17,c+1,0)}out.rooms.push(rooms.map(q=>({a:q[0],c:q[1],A:q[2],C:q[3],y,f})))}
    // windows
    if(o.win!==0){const w=o.winw||10,wh=o.winh||11,sill=o.sill??7,gap=o.gap||8,g=o.glass||'glass',fr=o.frame===undefined?'woodwhite':o.frame;for(let f=0;f<n;f++){if(o.blind&&o.blind.includes(f))continue;const y=y0+f*fh+sill;for(const s of[0,1,2,3]){if(o.sides&&!o.sides.includes(s))continue;const L=s<2?W:D,c=Math.max(1,Math.floor((L-gap)/(w+gap))),p=(L-c*w)/(c+1);for(let i=0;i<c;i++){const a=Math.round(p+i*(w+p)),q=a+w;if(s===0)this.win(x+a,y,z,x+q,y+wh,z+t,g,fr);if(s===1)this.win(x+a,y,Z-t,x+q,y+wh,Z,g,fr);if(s===2)this.win(x,y,z+a,x+t,y+wh,z+q,g,fr);if(s===3)this.win(X-t,y,z+a,X,y+wh,z+q,g,fr);if(o.sills)s===0?this.box(x+a-1,y-1,z-1,x+q+1,y,z,o.sills):s===1?this.box(x+a-1,y-1,Z,x+q+1,y,Z+1,o.sills):s===2?this.box(x-1,y-1,z+a-1,x,y,z+q+1,o.sills):this.box(X,y-1,z+a-1,X+1,y,z+q+1,o.sills)}}}}
    // stairs: two flights side by side, one up and one back
    if(S){const{x:a,z:c}=sw;for(let f=0;f<n-1+(o.roofway?1:0);f++){const y=y0+f*fh,l=f&1;this.box(a,y+fh-2,c,a+sw.w,y+fh,c+sw.d-4,0);if(l)this.stairs(a+8,y,c+fh+1,3,fh,7,o.stair||'concrete');else this.stairs(a,y,c+2,1,fh,7,o.stair||'concrete');/* what is left of the hole beside the next flight is floor again */if(l)this.box(a,y+fh-2,c,a+8,y+fh,c+sw.d-4,'concrete');else this.box(a+8,y+fh-2,c,a+sw.w,y+fh,c+sw.d-4,'concrete')}out.sw=sw}
    // ways in
    for(const[s,p,w=8,h=17]of o.doors||[[1,.5]]){const L=s<2?W:D,a=Math.round(L*p-w/2);if(s===0)this.box(x+a,y0,z-1,x+a+w,y0+h,z+t,0);if(s===1)this.box(x+a,y0,Z-t,x+a+w,y0+h,Z+1,0);if(s===2)this.box(x-1,y0,z+a,x+t,y0+h,z+a+w,0);if(s===3)this.box(X-t,y0,z+a,X+1,y0+h,z+a+w,0);if(o.leaf!==0)this.doorLeaf(s,s===0?x+a:s===1?x+a:s===2?x:X-1,y0,s===0?z:s===1?Z-1:z+a,w,h,o.leaf||'wooddark')}
    out.top=y0+n*fh;if(o.roof==='gable')this.gable(x,out.top,z,X,Z,o.roofm||'roofred',{wall,slope:o.slope});else if(o.roof!=='none'){this.box(x,out.top,z,X,out.top+(o.para||4),z+1,wall).box(x,out.top,Z-1,X,out.top+(o.para||4),Z,wall).box(x,out.top,z,x+1,out.top+(o.para||4),Z,wall).box(X-1,out.top,z,X,out.top+(o.para||4),Z,wall)}
    if(o.furn!==0)for(const l of out.rooms)for(const q of l)this.furnish(q,o.use||'home',sw,o);return out}
  lining(x,y,z,X,Y,Z,m,w){/* the inner face of the walls in its own colour */const M=MAT[m];for(let b=y;b<Y;b++){for(let a=x;a<X;a++){if(this.get(a,b,z-1))this.set(a,b,z-1,M);if(this.get(a,b,Z))this.set(a,b,Z,M)}for(let c=z;c<Z;c++){if(this.get(x-1,b,c))this.set(x-1,b,c,M);if(this.get(X,b,c))this.set(X,b,c,M)}}}
  /** A door that swings: a thing pinned at two points. */
  doorLeaf(s,x,y,z,w,h,m){this.things.push({door:1,s,x,y,z,w,h:h-1,m})}
  furnish(q,use,sw,o={}){const r=this.r,w=q.A-q.a,d=q.C-q.c,y=q.y;if(w<9||d<9)return;const hit=(x,z,X,Z)=>{if(x<q.a||z<q.c||X>q.A||Z>q.C)return true;if(sw&&X>sw.x-2&&x<sw.x+sw.w+8&&Z>sw.z-8&&z<sw.z+sw.d+8)return true;for(let a=x;a<X;a++)for(let c=z;c<Z;c++)if(this.get(a,y,c)||this.get(a,y+5,c))return true;/* doors stay free */const e=4;for(let a=x-e;a<X+e;a+=2)for(const c of[q.c-1,q.C])if(a>=q.a&&a<q.A&&(c===q.C?Z+e>c:z-e<c)&&!this.get(a,y+3,c)&&!this.get(a,y+12,c))return true;for(let c=z-e;c<Z+e;c+=2)for(const a of[q.a-1,q.A])if(c>=q.c&&c<q.C&&(a===q.A?X+e>a:x-e<a)&&!this.get(a,y+3,c)&&!this.get(a,y+12,c))return true;return false};
    /* against a wall, looking into the room */const wall=(n,...s)=>{for(let i=0;i<9;i++){const k=r.i(0,3),[a,,c]=this.size(n,k);let X,Z;if(k===0){X=r.i(q.a,q.A-a);Z=q.c}else if(k===2){X=r.i(q.a,q.A-a);Z=q.C-c}else if(k===1){X=q.a;Z=r.i(q.c,q.C-c)}else{X=q.A-a;Z=r.i(q.c,q.C-c)}if(!hit(X,Z,X+a,Z+c)){this.put(n,X,y,Z,k,...s);return[X,Z,k,a,c]}}return null},mid=(n,k=r.i(0,3),...s)=>{const[a,,c]=this.size(n,k);for(let i=0;i<6;i++){const X=r.i(q.a+4,Math.max(q.a+4,q.A-a-4)),Z=r.i(q.c+4,Math.max(q.c+4,q.C-c-4));if(!hit(X-1,Z-1,X+a+1,Z+c+1)){this.put(n,X,y,Z,k,...s);return[X,Z,k,a,c]}}return null};
    const cx=(q.a+q.A)>>1,cz=(q.c+q.C)>>1,top=this.ceilAt(cx,y,cz);if(top&&o.lamps!==0&&!(sw&&cx>sw.x-2&&cx<sw.x+sw.w+1&&cz>sw.z-2&&cz<sw.z+sw.d+1))this.lamp(cx,top-1,cz,use==='office'||use==='lab'?'lampwhite':'lampwarm',Math.min(15,7+(Math.max(w,d)>>3)),{wide:true,k:o.lampk||.62});
    const A=w*d,c1=r.p(['cloth','clothblue','clothgreen','clothgrey']),wd=r.p(['wood','wooddark','woodlight']);const rug=(m)=>{const a=Math.min(11,w/3|0),b=Math.min(8,d/3|0);for(let x=cx-a;x<cx+a;x++)for(let z=cz-b;z<cz+b;z++)if(!this.get(x,y,z)&&this.get(x,y-1,z))this.set(x,y-1,z,m)};
    if(use==='home'){const k=A<420?r.p(['bath','store']):r.p(['live','live','bed','bed','kitchen','study']);if(k==='bath'){this.box(q.a,y-1,q.c,q.A,y,q.C,'tilewhite');wall('bath');wall('wc');wall('basin')}else if(k==='store'){wall('rack');wall('carton');mid('carton')}else if(k==='live'){rug(r.p(['carpet','carpetgrey']));const s=wall('sofa',c1);wall('tv');wall('armchair',c1);mid('table',r.i(0,3),wd);wall('shelf',wd);wall('plant');if(A>1300)wall('piano')}else if(k==='bed'){rug('carpetgrey');wall('bed',c1);wall('wardrobe');wall('desk',wd);wall('plant')}else if(k==='kitchen'){this.box(q.a,y-1,q.c,q.A,y,q.C,'tilecheck');wall('counter');wall('sink');wall('stove');wall('fridge');const p=mid('table',0,wd);if(p)for(const[a,c,e]of[[2,-5,0],[9,-5,0],[2,10,2],[9,10,2]])if(!hit(p[0]+a,p[1]+c,p[0]+a+4,p[1]+c+4))this.put('chair',p[0]+a,y,p[1]+c,e,wd)}else{wall('desk',wd);wall('shelf',wd);wall('shelf',wd);wall('globe');wall('armchair',c1)}}
    else if(use==='office'){const n=clamp(A/330|0,1,12);if(r.c(.8))this.box(q.a,y-1,q.c,q.A,y,q.C,'carpetgrey');for(let i=0;i<n;i++){const p=mid('desk',r.i(0,3),r.p(['woodlight','woodgrey']));if(p){const[dx,dz]=[[5,8],[8,5],[5,-5],[-5,5]][p[2]];if(!hit(p[0]+dx,p[1]+dz,p[0]+dx+4,p[1]+dz+4))this.put('chair',p[0]+dx,y,p[1]+dz,(p[2]+2)&3,'plasblack')}}wall('cabinet');wall('cabinet');wall('shelf',wd);wall('plant');if(r.c(.3))wall('vending','paintblue')}
    else if(use==='store'){const n=clamp(A/260|0,1,14);for(let i=0;i<n;i++)(i&1?wall:mid)('rack',i&1?r.p(['ply','plasred']):r.i(0,1));for(let i=0;i<n/2;i++)mid(r.p(['crate','carton','pallet','barrel']))}
    else if(use==='shop'){const n=clamp(A/380|0,1,10);for(let i=0;i<n;i++)mid('rack',r.i(0,3),r.p(['plasred','plasyellow','plasgreen','books']),r.p(['plasblue','plasorange','cloth']));const p=wall('counter','woodlight','woodwhite');if(p)this.put('till',p[0]+1,y+8,p[1]+1,p[2]);wall('vending');wall('fridge')}
    else if(use==='cell'){wall('bunk');wall('wc');wall('basin')}
    else if(use==='ward'){for(let i=0;i<clamp(A/400|0,1,8);i++)wall('bed','clothcream');wall('cabinet','sheetwhite');wall('basin')}
    else if(use==='lab'){this.box(q.a,y-1,q.c,q.A,y,q.C,'tilewhite');for(let i=0;i<clamp(A/500|0,1,8);i++)wall(r.p(['server','counter','cabinet']));mid('counter',0,'sheetwhite','steel');mid('desk')}
    else if(use==='work'){for(let i=0;i<clamp(A/420|0,1,10);i++)(i&1?wall:mid)(r.p(['crate','rack','barrel','pallet','table','cabinet']));wall('fuel')}
    else if(use==='dine'){const n=clamp(A/300|0,1,16);for(let i=0;i<n;i++){const p=mid('round',0);if(p)for(const[a,c,e]of[[2,-5,0],[3,10,2],[-5,3,1],[10,3,3]])if(!hit(p[0]+a,p[1]+c,p[0]+a+4,p[1]+c+4))this.put('chair',p[0]+a,y,p[1]+c,e,wd)}wall('counter');wall('plant')}}
  ceilAt(x,y,z){for(let b=y+8;b<y+60;b++)if(this.get(x,b,z))return b;return 0}
  /** Words on a wall in 5x7 letters. dir: 0 looks +z, 1 +x, 2 -z, 3 -x; k: size. */
  text(s,x,y,z,dir,m,k=1){let c=0;for(const ch of s.toUpperCase()){const g=GLY[ch];if(!g){c+=ch===' '?3:0;continue}for(let j=0;j<7;j++)for(let i=0;i<5;i++)if(g[j]>>(4-i)&1)for(let a=0;a<k;a++)for(let b=0;b<k;b++){const u=(c+i)*k+a,Y=y+(6-j)*k+b;dir===0?this.set(x+u,Y,z,m):dir===2?this.set(x-u,Y,z,m):dir===1?this.set(x,Y,z-u,m):this.set(x,Y,z+u,m)}c+=6}return c*k}
  /** A glowing sign with light of its own. */
  sign(s,x,y,z,dir,m,k=1,back='plasblack'){let w=0;for(const ch of s)w+=ch===' '?3:6;w=w*k+1;const q=dir===0?[x-1,z-1,x+w,z]:dir===2?[x-w+1,z+1,x+2,z+2]:dir===1?[x-1,z-w+1,x,z+2]:[x+1,z-1,x+2,z+w];if(back)this.box(q[0],y-1,q[1],q[2],y+7*k+1,q[3],back);this.text(s,x,y,z,dir,m,k);const c=ML[MAT[m]].c[0],[dx,dz]=[[0,1],[1,0],[0,-1],[-1,0]][dir],mx=dir===0?x+w/2:dir===2?x-w/2:x+dx*4,mz=dir===1?z-w/2:dir===3?z+w/2:z+dz*4;if(GLOW[MAT[m]])this.w.lamps.push({x:mx|0,y:y+3*k,z:mz|0,c:c.map(v=>v*.55),r:11,sx:x,sy:y+6*k,sz:z,sm:0});return this}
  /** Green edges: a belt of trees and bushes just inside the site's rim, so the end of the world is a wood, not a cut; and some more green on open grass. */
  green(){const r=this.r,W=this.W,D=this.D,ok=new Set(['grass','dirt','gravel','snow','leaf'].map(n=>MAT[n]).filter(Boolean)),snow=MAT.snow;
    const clear=(x,z,R,h)=>{if(x<2||z<2||x>W-3||z>D-3)return false;const t=this.get(x,GL-1,z);if(!ok.has(t))return false;for(let y=GL;y<GL+h;y+=3)for(let a=-R;a<=R;a+=2)for(let c=-R;c<=R;c+=2){const q=this.get(x+a,y,z+c);if(q&&q!==MAT.leaf&&q!==MAT.leafdark)return false}return true};
    const keep=[...(this.spots.start?[this.spots.start]:[]),...this.cars.map(c=>[c[1],0,c[3]]),...this.things.map(q=>Array.isArray(q)?[q[1],0,q[3]]:[q.x||0,0,q.z||0])];const plant=(x,z,big)=>{for(const k of keep)if(Math.hypot(k[0]-x,k[2]-z)<(big?16:9))return 0;const t=this.get(x,GL-1,z);if(big&&clear(x,z,6,30)){const k=t===snow?'pine':r()<.35?'pine':'round';this.tree(x,z,{kind:k,snow:t===snow,h:r.i(20,34)});return 1}if(clear(x,z,3,8)){this.bush(x,z,r.i(3,5),r()<.5?'leaf':'leafdark');return 1}return 0};
    let n=0;for(let i=4;i<Math.max(W,D)-4;i+=r.i(8,13))for(const d of[r.i(4,9),r.i(14,20)]){if(i<W-4){n+=plant(i,d,1);n+=plant(i,D-1-d,1)}if(i<D-4){n+=plant(d,i,1);n+=plant(W-1-d,i,1)}}
    for(let i=0;i<Math.round(W*D/900);i++)n+=plant(r.i(20,W-20),r.i(20,D-20),r()<.4);
    /* where there is a wood there are animals: a few deer and hares, away from where you start */if(n>150&&!this.noAnimals){const s=this.spots.start||[W/2,0,D/2];let k=0;for(let i=0;i<300&&k<(n>300?6:4);i++){const x=r()<.5?r.i(12,26):r.i(W-27,W-13),z=r.i(20,D-20),[X,Z]=r()<.5?[x,z]:[z*W/D|0,r()<.5?r.i(12,26):r.i(D-27,D-13)];if(Math.hypot(X-s[0],Z-s[2])<90||!clear(X,Z,5,16))continue;this.bots.push([k%2?'hare':'deer',X,GL+1,Z,r()*6,{always:true,calm:true}]);k++}}return n}
  done(){const w=this.w;w.count();for(const L of w.lamps){if(L.sm&&w.get(L.sx,L.sy,L.sz)===L.sm)L.m=L.sm;L.at=[L.sx,L.sy,L.sz]}return w}
}
const GLY=(()=>{const o={};
  const put=(c,h)=>{const r=[];for(let i=0;i<7;i++)r.push(parseInt(h.substr(i*2,2),16));o[c]=r};const L={A:'0E11111F111111',B:'1E11111E11111E',C:'0E11101010110E',D:'1E11111111111E',E:'1F10101E10101F',F:'1F10101E101010',G:'0E11101711110F',H:'1111111F111111',I:'0E04040404040E',J:'0702020202120C',K:'11121418141211',L:'1010101010101F',M:'111B1515111111',N:'11191513111111',O:'0E11111111110E',P:'1E11111E101010',Q:'0E11111115120D',R:'1E11111E141211',S:'0F10100E01011E',T:'1F040404040404',U:'1111111111110E',V:'11111111110A04',W:'11111115151B11',X:'11110A040A1111',Y:'11110A04040404',Z:'1F01020408101F','0':'0E11131519110E','1':'040C040404040E','2':'0E11010204081F','3':'1F02040201110E','4':'02060A121F0202','5':'1F101E0101110E','6':'0608101E11110E','7':'1F010204080808','8':'0E11110E11110E','9':'0E11110F01020C','-':'0000001F000000','.':'00000000000C0C','!':'04040404040004','+':'0004041F040400','&':'0C12140815120D'};for(const k in L)put(k,L[k]);return o})();
if(typeof module!=='undefined')module.exports=0;
