/* The new games, on the wall over the desk: a case for each game that has no box elsewhere in the room, its own cover on it, above the computer that also lists them. The list is the library's
   (library.js, Lib.list), so a game added to the site hangs here by itself; in the app it has to be in OWN there. A case is a box of the room like the others: taken in the hand, carried to the table, opened. */
const Rack=(()=>{const X=Hall.HW-.07,WIDE=2.5,Y0=2.08,TOP=3.24,MOST=49/* as many covers as one sheet holds */;let list=[],mesh=null,body=null,wait=0,BX=.3,BY=.21;
  const has=id=>GAMES.some(g=>g[0]===id)||/^(voxel|salon|lostpath|blade|calradia|nebula|drift3d|spellmerge|horde|bastion|dungeon|fighter|stress|tetris|lastspoon\d)$/.test(id.replace(/^mega\//,''));
  let cases=[];
  /** Which games hang here: our own ones without a box in the room. */
  async function load(){let L;try{L=(await Lib.list())[0].filter(q=>!Lib.APP||Lib.OWN[q.id])}catch(e){L=Object.keys(Lib.OWN).map(id=>({id,n:t(Lib.OWN[id][0],Lib.OWN[id][1]),d:t(Lib.OWN[id][4]||'',Lib.OWN[id][5]||''),c:parseInt(Lib.OWN[id][3].slice(1),16),pic:coverOf(id)}))}
    list=L.filter(q=>!has(q.id)).slice(0,MOST).map(q=>({...q,slot:-1,show:0,far:99,wait:0}));make()}
  /** Three shelves of cases standing side by side with their backs to the room, two of each shelf turned to show their cover, a thing or two at the end. */
  function make(){
    const n_=list.length,rows=n_>66?4:3,per=Math.max(1,Math.ceil(n_/rows)),RI=.31;BX=.28;BY=.2;
    body=T.slab(BX,BY,.04,.01,0xffffff,PLAIN,.003).done();
    const m=new Mesh(),n=(c,x,y,z,w,h,d,k=OAK)=>B(m,c,x,y,z,w,h,d,k),wood=0x5e371d,e=0x3a2415;
    cases=[];for(let r=0;r<rows;r++){const y=Y0+(rows-1-r)*RI,row=list.slice(r*per,(r+1)*per),face=k=>k===0||k===(row.length>>1),nf=row.filter((q,k)=>face(k)).length,
        th=Math.max(.045,Math.min(.085,(WIDE-nf*(BX+.03)-row.length*.004)/Math.max(1,row.length-nf))),wide=k=>face(k)?BX+.03:th+.004,used=row.reduce((a,q,k)=>a+wide(k),0);
      // the reader's left is -Z when one faces this wall
      let z=-WIDE/2;row.forEach((it,k)=>{const gi=GAMES.length,o=Lib.OWN[it.id],d=it.d||'',f=face(k),hk=f?1:[1,.93,.97,.9][(k*7+r)%4];GAMES.push([it.id,it.t?it.t[0]:o?o[0]:it.n,it.t?it.t[1]:o?o[1]:it.n,it.t?it.e[0]:o?o[4]:d,it.t?it.e[1]:o?o[5]:d,'1',it.c]);
        const b={k:0,hot:0,kind:'case',it,l:[gi],g:GAMES[gi],gi,c:it.c,w:f?BX:th,h:BY*hk,hk,th,spine:!f,x:f?X-.07:X-.09,y:y+BY*hk/2+.012,z:z+wide(k)/2,ry:f?-PI/2:0,rx:PI/2,rz:0,t:'f',dir:-1,side:1,i:box.length};z+=wide(k);box.push(b);cases.push(b)});
      n(wood,X-.085,y,0,.27,.022,WIDE+.08);n(e,X-.222,y,0,.008,.028,WIDE+.08,WOOD);n(0x28b4e8,X-.18,y-.018,0,.004,.004,WIDE-.1,GLOW);
      if(WIDE-used>.2){m.push().move(X-.1,y+.012,WIDE/2-.12).ry(-PI/2);gadget(m,['globe','clock','cube','radio'][r%4],0,0,0);m.pop()}}
    for(const s of[-1,1])n(wood,X-.07,Y0+rows*RI/2,s*(WIDE/2+.06),.28,rows*RI+.05,.04);n(wood,X-.085,Y0+rows*RI,0,.27,.022,WIDE+.08);
    if(mesh)G3.meshes=G3.meshes.filter(q=>q!==mesh);mesh=m.done();Rack.H=Y0+rows*RI}
  /** The other side of the room, by the door: a long low cupboard with what one keeps on it, where the case of new games stood. */
  let side=null;function dresser(){const m=new Mesh(),b=(c,x,y,z,w,h,d,k=OAK)=>B(m,c,x,y,z,w,h,d,k),c=0x5e371d,X0=-3.72,Z=Hall.HD-.25;b(c,X0,.42,Z,2.6,.72,.42);b(0x74452a,X0,.8,Z,2.72,.05,.48,WOOD);for(let i=0;i<4;i++){b(0x74452a,X0+(i-1.5)*.64,.42,Z-.216,.58,.58,.016);B(m,0xd8a850,X0+(i-1.5)*.64,.46,Z-.235,.1,.014,.014,METAL)}for(const s of[-1,1])for(const q of[-1,1])b(0x3a2415,X0+s*1.2,.03,Z+q*.16,.07,.07,.07,WOOD);
    ['globe','radio','clock','cam','cube','lamp'].forEach((k,i)=>{m.push().move(X0-1.1+i*.44,.825,Z-.02);gadget(m,k,0,0,0);m.pop()});
    // three framed pictures over it
    [[-.86,1.62,.52,.66,0x2a6a8a,0xe8c87a],[0,1.78,.8,.56,0x7a3a5a,0xf0b090],[.86,1.62,.52,.66,0x3a6a3a,0xd8e0a0]].forEach(([x,y,w,h,g,s])=>{b(0x3a2415,X0+x,y,Hall.HD-.04,w+.09,h+.09,.04,WOOD);b(g,X0+x,y,Hall.HD-.07,w,h,.02,PLAIN);C(m,s,X0+x+w*.18,y+h*.16,Hall.HD-.085,w*.09,w*.09,.008,GLOSS,18);b(0x201c24,X0+x,y-h*.28,Hall.HD-.082,w,h*.42,.006,PLAIN)});side=m.done()}
  const look=()=>G3.f&&G3.f[0]>.1&&!outside()&&eye.x>-2;
  /** The wall's words, and now and then a few covers more. */
  function draw(st,dt){if(!side)dresser();G3.put(side,0,0,0);if(!mesh)return;G3.put(mesh,0,0,0);if(!look())return;if((wait-=dt)<0){wait=.12;Lib.claim('m',list)}}
  /** One case where the room has it now ([m] its pose); near the eye a finer picture. */
  function one(b,lit){const s=G3.st,it=b.it,sy=b.spine?b.th/.04:1;s.push().size(1,sy,b.hk||1);G3.draw(body,Lib.dim(b.c,b.spine?.8:.55));s.pop();let w=it,k='m';if(mine===b||b.carry){if(!b.fine)b.fine={...it,slot:-1,wait:0,far:0};Lib.claim('b',[b.fine]);if(b.fine.slot>=0){w=b.fine;k='b'}}else if(b.fine&&b.fine.slot<0)b.fine=null;if(w.slot>=0){s.push().size(1,sy,b.hk||1);Lib.face(k,s.m,w.slot,BX-.006,BY-.006,lit,.0212);s.pop()}
    // on the back of a standing case: a slip of its own cover, and a paper band where the name goes
    if(b.spine&&w.slot>=0&&!b.u){s.push().move(-BX/2-.0015,0,-BY*b.hk*.2).rz(PI/2);Lib.face(k,s.m,w.slot,b.th-.008,BY*b.hk*.5,lit,0);s.pop()}}
  /** The picture that stands up out of the open case. */
  const pop=(b,m,w,h,lit)=>{const f=b.fine&&b.fine.slot>=0?b.fine:null;if(f||b.it.slot>=0)Lib.face(f?'b':'m',m,(f||b.it).slot,w,h,lit,0)};
  function go(){put();walk({x:X-2.3,z:0},-PI/2,.3);Kit.tone(700,.05,'sine',.05)}
  return{load,draw,one,pop,go,X,H:3,get cases(){return cases}}})();
