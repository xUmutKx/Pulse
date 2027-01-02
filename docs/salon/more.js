/* The new games, on the wall over the desk: a case for each game that has no box elsewhere in the room, its own cover on it, above the computer that also lists them. The list is the library's
   (library.js, Lib.list), so a game added to the site hangs here by itself; in the app it has to be in OWN there. A case is a box of the room like the others: taken in the hand, carried to the table, opened. */
const Rack=(()=>{const X=Hall.HW-.07,WIDE=2.5,Y0=2.24,TOP=3.24,MOST=49/* as many covers as one sheet holds */;let list=[],mesh=null,body=null,wait=0,BX=.3,BY=.21;
  const has=id=>GAMES.some(g=>g[0]===id)||/^(voxel|salon|lostpath|blade|calradia|nebula|drift3d|spellmerge|horde|bastion|dungeon|fighter|stress|tetris|lastspoon\d)$/.test(id.replace(/^mega\//,''));
  let cases=[];
  /** Which games hang here: our own ones without a box in the room. */
  async function load(){let L;try{L=(await Lib.list())[0].filter(q=>!Lib.APP||Lib.OWN[q.id])}catch(e){L=Object.keys(Lib.OWN).map(id=>({id,n:t(Lib.OWN[id][0],Lib.OWN[id][1]),d:t(Lib.OWN[id][4]||'',Lib.OWN[id][5]||''),c:parseInt(Lib.OWN[id][3].slice(1),16),pic:coverOf(id)}))}
    list=L.filter(q=>!has(q.id)).slice(0,MOST).map(q=>({...q,slot:-1,show:0,far:99,wait:0}));make()}
  /** One shelf over the desk's own two, kept as a player keeps it: thin cases in console colours standing with their names down their backs, two turned to show the cover, two piles of discs
     with the names along their edges, and a thing or two between them. */
  const CAPS=[0x1f5fd0,0x2a9a4a,0x6a6f7a]/* by where on the shelf: blue at the left, green in the middle, the computer's grey at the right */;
  function make(){
    const RI=.27;BX=.32;BY=.23;body=T.slab(BX,BY,.04,.006,0xffffff,PLAIN,.002).done();
    const m=new Mesh(),n=(c,x,y,z,w,h,d,k=OAK)=>B(m,c,x,y,z,w,h,d,k),wood=0x5e371d,e=0x3a2415,th=.019,y=Y0,n_=Math.max(0,list.length-7)/* seven go under the desk */;
    // what stands where, from the reader's left: a run of spines, a cover, a pile, a thing
    const pile=Math.min(9,n_/5|0),rest=Math.max(0,n_-2*pile-2),r1=Math.ceil(rest/3),r2=Math.ceil((rest-r1)/2),plan=[['s',r1],['f',1],['g','bot'],['p',pile],['p',pile],['s',r2],['g','clock'],['f',1],['s',rest-r1-r2],['g','globe']];
    const wide={s:k=>k*(th+.0015)+(k>4?.05:0),f:k=>k*(BX+.02),p:()=>BY+.02,g:()=>.13},used=plan.reduce((a,[t_,k])=>a+wide[t_](k),0),gap=Math.max(.004,(WIDE-used)/(plan.length-1));
    cases=[];let z=-WIDE/2,at=0;
    const put1=(q)=>{const it=list[at++];if(!it)return;const gi=GAMES.length,o=Lib.OWN[it.id],d=it.d||'',no=cases.length,cap=CAPS[Math.max(0,Math.min(2,(q.z+WIDE/2)/WIDE*3|0))];GAMES.push([it.id,it.t?it.t[0]:o?o[0]:it.n,it.t?it.t[1]:o?o[1]:it.n,it.t?it.e[0]:o?o[4]:d,it.t?it.e[1]:o?o[5]:d,'1',it.c]);
      const b={k:0,hot:0,kind:'case',it,l:[gi],g:GAMES[gi],gi,c:it.c,cap,no,h:th,th,hk:1,spine:true,x:X-.09,ry:0,rz:0,t:'f',dir:-1,side:1,i:box.length,...q};box.push(b);cases.push(b)};
    for(const[kind,k]of plan){const w=wide[kind](k);
      if(kind==='s')for(let i=0;i<k;i++){const hk=.86/* one height for all */,lean=k>4&&i===k-1?.26:0/* its foot stands out, its top rests on the run */;put1({w:th,h:BY*hk,hk,y:y+BY*hk/2*Math.cos(lean)+.012+th/2*Math.sin(lean),z:z+i*(th+.0015)+th/2+(lean?BY*hk/2*Math.sin(lean):0),rx:PI/2-lean})}
      else if(kind==='f')put1({spine:false,w:BX,h:BY,th:.022,x:X-.07,y:y+BY/2+.012,z:z+w/2,ry:-PI/2,rx:PI/2});
      else if(kind==='p')for(let i=0;i<k;i++)put1({w:BY,h:th,y:y+.012+th/2+i*(th+.001),z:z+w/2+[0,.006,-.005,.003][i%4],rx:0});
      else{m.push().move(X-.11,y+.012,z+w/2).ry(-PI/2);gadget(m,k,0,0,0);m.pop()}
      z+=w+gap}
    // on the lowest of the three shelves over the desk, where the bundles of books were: seven more, backs to the room
    for(const[x0,count]of[[-1.112+.36,3],[-.36+.6,2],[.392+.37,2]])for(let i=0;i<count;i++){{const hk=.86,lean=i===count-1?.26:0,h=BY*hk;put1({w:th,h,hk,dk:.74/* not deeper than the shelf */,x:CON.x-.02,y:CON.y+.812+h/2*Math.cos(lean)+th/2*Math.sin(lean),z:CON.z+x0+i*(th+.004)+(lean?h/2*Math.sin(lean)+.004:0),rx:PI/2-lean,cap:CAPS[(i+count)%3]})}}
    n(wood,X-.085,y,0,.3,.022,WIDE+.08);n(e,X-.237,y,0,.008,.028,WIDE+.08,WOOD);n(0x28b4e8,X-.2,y-.018,0,.004,.004,WIDE-.1,GLOW);
    for(const s of[-1,1])n(wood,X-.07,y+RI/2,s*(WIDE/2+.06),.3,RI+.03,.04);
    if(mesh)G3.meshes=G3.meshes.filter(q=>q!==mesh);mesh=m.done();Rack.H=Y0+RI}
  /** The other side of the room, by the door: a long low cupboard with what one keeps on it, where the case of new games stood. */
  const FRAMES=[[-.9,1.6,.7,.49],[0,1.76,.84,.588],[.9,1.6,.7,.49]],HORROR=['sisalti','acikisik','sahte'].map(id=>({id,c:0x2a2430,slot:-1,show:0,far:0,wait:0}));
  /** The lantern on the cupboard under the finger: down the passage of the horror games. */
  function tap(d){const a=-3.72+1.1-eye.x,b=.97-eyeY(),c=Hall.HD-.27-eye.z,u=a*d[0]+b*d[1]+c*d[2];if(u<=0||u>4.5||Math.hypot(a-d[0]*u,b-d[1]*u,c-d[2]*u)>.2)return false;put();if(!gate)walk({x:GX()+2.3,z:GZ},Math.PI/2,.02,()=>{gate=.001;Kit.hiss(1.5,180,.18,60,'lowpass');Kit.tone(55,1.6,'sawtooth',.04,40)});return true}
  /** The door that comes out of the wall beside the cupboard: its frame, then the leaf swings into the room and one is through. */
  const GX=()=>-Hall.HW+.22,GZ=2.9/* the side wall, in the corner to the right of the cupboard */;let gate=0,hole=null,leaf=null;
  function opening(st,dt){if(!gate)return;const was=gate;gate+=dt;if(!hole){let m=new Mesh();const b=(c,x,y,z,w,h,d,k)=>B(m,c,x,y,z,w,h,d,k);b(0x050302,0,1.04,0,.9,2.08,.012,GLOW);b(0xb02010,0,.02,-.012,.86,.02,.006,GLOW);for(const q of[-1,1])b(0x55504a,q*.52,1.08,-.02,.14,2.16,.08,STONE);b(0x55504a,0,2.23,-.02,1.18,.14,.08,STONE);hole=m.done();
      m=new Mesh();for(let i=0;i<5;i++)b([0x2a1d15,0x32231a,0x241912,0x2e2017,0x281b13][i],.09+i*.18,1.04,0,.174,2.06,.04,WOOD);for(const y of[.4,1.6])b(0x3a3a3c,.4,y,-.025,.74,.07,.012,METAL);b(0x8a7a50,.76,1.02,-.04,.05,.05,.05,METAL);leaf=m.done()}
    const q=clamp((gate-.35)/1.1,0,1),a=q*q*(3-2*q);st.push().move(GX(),0,GZ).ry(-Math.PI/2).size(1,clamp(gate/.35,.02,1),1);G3.draw(hole);st.pop();if(gate>.3){st.push().move(GX(),0,GZ).ry(-Math.PI/2).move(.45,0,-.06).ry(-a*1.9).move(-.9,0,0);G3.draw(leaf);st.pop()}
    if(was<1.75&&gate>=1.75)Fear.enter();if(gate>3.2)gate=0}
  let side=null;function dresser(){const m=new Mesh(),b=(c,x,y,z,w,h,d,k=OAK)=>B(m,c,x,y,z,w,h,d,k),c=0x5e371d,X0=-3.72,Z=Hall.HD-.25;b(c,X0,.42,Z,2.6,.72,.42);b(0x74452a,X0,.8,Z,2.72,.05,.48,WOOD);for(let i=0;i<4;i++){b(0x74452a,X0+(i-1.5)*.64,.42,Z-.216,.58,.58,.016);B(m,0xd8a850,X0+(i-1.5)*.64,.46,Z-.235,.1,.014,.014,METAL)}for(const s of[-1,1])for(const q of[-1,1])b(0x3a2415,X0+s*1.2,.03,Z+q*.16,.07,.07,.07,WOOD);
    ['globe','radio','clock','cam','cube'].forEach((k,i)=>{m.push().move(X0-1.1+i*.44,.825,Z-.02);gadget(m,k,0,0,0);m.pop()});
    // three framed covers of the horror games over it; the lantern at its end opens their passage
    for(const[x,y,w,h]of FRAMES)b(0x3a2415,X0+x,y,Hall.HD-.04,w+.09,h+.09,.04,WOOD);side=m.done()}
  const look=()=>G3.f&&G3.f[0]>.1&&!outside()&&eye.x>-2;
  /** The wall's words, and now and then a few covers more. */
  function draw(st,dt){if(!side)dresser();G3.put(side,0,0,0);opening(st,dt);Fear.stand(st,-3.72+1.1,.825+.43,Hall.HD-.27,G3.now||0);
    if(eye.x<0&&eye.z>0&&!outside()){for(const p of HORROR)if(!p.pic)p.pic=coverOf(p.id);Lib.claim('b',HORROR);HORROR.forEach((p,i)=>{if(p.slot<0)return;const[x,y,w,h]=FRAMES[i];st.push().move(-3.72+x,y,Hall.HD-.066).ry(PI).rx(PI/2);Lib.face('b',st.m,p.slot,w,h,1.6/* over 1: lit, with no yellow rim */,0);st.pop()})}
    if(!mesh)return;G3.put(mesh,0,0,0);if(!look())return;if((wait-=dt)<0){wait=.12;Lib.claim('m',list)}}
  /** One case where the room has it now ([m] its pose); near the eye a finer picture. */
  function one(b,lit){const s=G3.st,it=b.it,sy=b.th/.04;
    // the name down its back
    if(!b.named)b.named=Lib.name(b.no,t(b.g[1],b.g[2]),b.c,b.cap,CAPS.indexOf(b.cap),b.it.pic);if(b.named&&b.u<.5){s.push().move(-BX*(b.dk||1)/2-.0015,0,0).rz(PI/2).ry(PI/2);Lib.face('n',s.m,b.no,BY*b.hk-.012,b.th-.006,lit,0);s.pop()}s.push().size(b.dk||1,sy,b.hk||1);G3.draw(body,Lib.dim(b.cap,b.spine?.85:.9));s.pop();let w=it,k='m';if(mine===b||b.carry){if(!b.fine)b.fine={...it,slot:-1,wait:0,far:0};Lib.claim('b',[b.fine]);if(b.fine.slot>=0){w=b.fine;k='b'}}else if(b.fine&&b.fine.slot<0)b.fine=null;if(w.slot>=0){s.push().size(b.dk||1,sy,b.hk||1);Lib.face(k,s.m,w.slot,BX-.006,BY-.006,lit,.0212);s.pop()}
}
  /** The picture that stands up out of the open case. */
  const pop=(b,m,w,h,lit)=>{const f=b.fine&&b.fine.slot>=0?b.fine:null;if(f||b.it.slot>=0)Lib.face(f?'b':'m',m,(f||b.it).slot,w,h,lit,0)};
  function go(){put();walk({x:X-2.3,z:0},-PI/2,.3);Kit.tone(700,.05,'sine',.05)}
  return{load,draw,one,pop,go,tap,X,H:3,get cases(){return cases}}})();
