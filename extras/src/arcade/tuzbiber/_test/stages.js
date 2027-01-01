// arranged moments; each gets the sim and gives the camera
const S={};
const P=`const f=(k,s='raw')=>sim.food(k,s),pl=(...l)=>({k:'plate',on:l,id:sim.uid++}),set=(x,z,i)=>{const q=sim.st.find(q=>q.x===x&&q.tr<0&&q.z===z);q.item=i;return q},car=(n,i)=>{sim.st.find(q=>q.tr===n).item=i},ck=(i,x,z,a,h)=>{const c=sim.cooks[i];Object.assign(c,{x,z,a,fx:Math.sin(a),fz:Math.cos(a),hold:h||null,work:null,go:null,vx:0,vz:0,dash:0,step:0,spray:false});return c};sim.st.forEach(q=>{q.fire=0;q.p=0;q.soot=0;if(q.item&&q.item.on){q.item.on=[];q.item.heat=0}else if(q.item&&q.item.k!=='ext')q.item=null});sim.floor=[];sim.air=[];
const pot=()=>set(10,0,{k:'pot',on:[f('tomato','cut'),f('tomato','cut'),f('onion','cut')],heat:9,id:1}),pan=(x,h)=>set(x,0,{k:'pan',on:[f('fish','cut')],heat:h,id:2});`;
S.cover=P+`sim.car.at=0;sim.car.lean=0;pot();pan(8,6);pan(9,3);car(0,f('onion','cut'));car(1,pl(f('tomato','cut')));car(3,f('cuke','cut'));set(3,0,f('fish','cut'));set(4,0,f('tomato'));
const a=ck(0,4.15,4.0,.45,pl(f('tomato','cut'),f('cuke','cut')));a.vx=1.6;a.vz=1.5;a.step=.25;const b=ck(1,7.95,3.5,-.35,pl(f('bread'),f('fish','fried'),f('onion','cut')));b.vx=-1.4;b.vz=1.6;b.step=.62;
return{x:.4,y:13.6,z:15.2,pitch:-.74,yaw:0,fov:.56}`;
S.p1=P+`sim.car.at=2;sim.car.lean=0;pot();pan(8,6);pan(9,3);car(0,f('bread'));car(1,f('tomato','cut'));car(2,pl(f('tomato','cut')));set(3,0,f('onion'));
const a=ck(0,4.3,2.3,1.35);a.hop=.09;const t=f('fish');sim.air.push({item:t,x:5.9,z:2.1,y:1.75,t:.1,T:1,to:{x:9,z:1},x0:4,z0:2,d:4});const b=ck(1,8.3,2.5,-1.0);b.hop=.05;b.vx=-1;
return{x:1.2,y:9.6,z:9.6,pitch:-.64,yaw:.04,fov:.62}`;
S.p3=P+`sim.car.at=0;sim.car.lean=0;const q=pan(9,0);q.item.on=[];q.item.burnt=true;q.fire=1;const w=set(8,0,{k:'pan',on:[],heat:0,burnt:true,id:3});w.fire=.8;pot();car(1,pl(f('bread')));car(2,f('onion','cut'));
const b=ck(1,8.7,2.9,Math.PI-.12,{k:'ext',id:9});b.spray=true;const a=ck(0,7.2,3.3,.5,f('bread'));a.dash=.1;a.vx=3;a.vz=3.4;a.step=.3;
return{x:5.0,y:9.2,z:9.8,pitch:-.64,yaw:.12,fov:.6}`;
S.p4=P+`sim.car.at=1.1;sim.car.lean=1;sim.car.v=1;pot();pan(8,8);car(0,f('tomato','cut'));car(1,f('cuke','cut'));car(2,f('fish','cut'));car(3,pl(f('bread'),f('onion','cut')));sim.floor.push({item:f('tomato'),x:4.6,z:5.2},{item:f('onion'),x:8.4,z:4.6},{item:f('cuke'),x:3.1,z:4.2});
const a=ck(0,4.9,2.6,.9);a.vx=2.4;a.vz=2;a.step=.3;const b=ck(1,7.5,4.4,-.9,pl(f('soup','done')));b.vx=-1;b.vz=2;b.step=.6;
return{x:-3.5,y:18,z:17,pitch:-.72,yaw:-.22,fov:.6}`;
module.exports=S;
