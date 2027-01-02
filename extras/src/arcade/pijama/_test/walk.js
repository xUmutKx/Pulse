'use strict';
/* The far end of the roofs, walked by a script: load the lift plate, ride up, slide the second line, reach the end. node _test/walk.js */
const fs=require('fs'),vm=require('vm'),path=require('path'),D=path.join(__dirname,'..'),c=vm.createContext({console,performance,self:{},window:{}});
for(const f of['lib','phys','map1'])vm.runInContext(fs.readFileSync(D+'/'+f+'.js','utf8'),c,{filename:f});
const{Yard,Figure,MAP1,STEP}=vm.runInContext('({Yard,Figure,MAP1,STEP})',c);
const y=new Yard(),M=MAP1(y);for(const[k,x,Y,z,w,h,d,m,o]of M.props)y.thing(k,x,Y,z,w,h,d,m,{...o,round:k==='pot'||k==='ball'});
const F=new Figure(y,2.4,-1,-51.8);const I={x:0,z:0,yaw:0,pitch:0,l:0,r:0,limp:0,jump:false};
const run=(sec,fn)=>{for(let i=0;i<sec/STEP;i++){if(fn&&fn())return true;y.step(STEP,F,I,M.low)}return false};
const p=F.hips.position,at=s=>console.log(s,'x',p.x.toFixed(1),'y',p.y.toFixed(1),'z',p.z.toFixed(1),'lift',M.lift.k.toFixed(2));
const need=(ok,s)=>{at((ok?'ok  ':'FAIL ')+s);if(!ok)process.exit(1)};
/** Walks towards a point until there. */
const to=(x,z,sec=8)=>{const r=run(sec,()=>{const dx=x-p.x,dz=z-p.z,d=Math.hypot(dx,dz);if(d<.35)return true;I.x=dx/d;I.z=dz/d;return false});I.x=I.z=0;return r};
run(1);need(to(2.4,-54.7),'into the basket');run(1);
const crate=y.things.find(b=>b.kind==='crate'&&b.position.z<-50&&b.position.z>-53);crate.position.set(-2.4,-.3,-53.4);crate.velocity.setZero();crate.quaternion.set(0,0,0,1);crate.wakeUp();
run(7);need(M.lift.k>.99&&p.y>3,'the crate holds the plate and the basket is up');need(to(2.4,-58.5),'off onto the upper roof');need(to(0,-63.9,10),'to the second line');
I.pitch=.7;I.l=I.r=1;run(.4);I.jump=true;run(.6);const w=M.wire2;console.log('    held',!!F.hold(w.body),'handle',w.body.position.y.toFixed(1));I.z=-.6;let mu=0,low=99,hd=0;run(9,()=>{mu=Math.max(mu,w.u);low=Math.min(low,p.y);if(F.hold(w.body))hd++;return w.u>.97});console.log('    rode to',mu.toFixed(2),'lowest hips',low.toFixed(1),'held for',(hd*STEP).toFixed(1),'s');if(mu<.9){console.log('FAIL the line');process.exit(1)}I.z=0;run(.5);I.l=I.r=0;run(2);need(p.z<-75.4&&p.y<2,'slid over to the last roof');
need(to(0,-84,12),'up to the scaffolding');
