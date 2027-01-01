/* The bookcase of new games, on the long wall beside the door: a case for each game that has no box elsewhere in the room, its own cover on it. The list is the library's (library.js, Lib.list), so a game
   added to the site stands here by itself; in the app it has to be in OWN there. A case is a box of the room like the others: taken in the hand, carried to the table, opened. */
const Rack=(()=>{const X=-3.72,W=3.24,COLS=8,MOST=49/* as many covers as one sheet holds */,BX=.35,BY=.245,IN=W-.12;let list=[],cases=[],mesh=null,body=null,wait=0;
  const has=id=>GAMES.some(g=>g[0]===id)||/^(voxel|salon|lostpath|blade|calradia|nebula|drift3d|spellmerge|horde|bastion|dungeon|fighter|stress|tetris|lastspoon\d)$/.test(id.replace(/^mega\//,''));
  /** Which games stand here: our own ones without a box in the room. */
  async function load(){let L;try{L=(await Lib.list())[0].filter(q=>!Lib.APP||Lib.OWN[q.id])}catch(e){L=Object.keys(Lib.OWN).map(id=>({id,n:t(Lib.OWN[id][0],Lib.OWN[id][1]),d:t(Lib.OWN[id][4]||'',Lib.OWN[id][5]||''),c:parseInt(Lib.OWN[id][3].slice(1),16),pic:coverOf(id)}))}
    list=L.filter(q=>!has(q.id)).slice(0,MOST).map(q=>({...q,slot:-1,show:0,far:99,wait:0}));make()}
  function make(){const rows=Math.max(6,Math.ceil(list.length/COLS)),RI=rows>6?.34:.385,Y0=.4,pit=IN/COLS,H=Y0+rows*RI+.05,at=[];for(let r=0;r<rows;r++)for(let c=0;c<COLS;c++)at.push([r,c]);
    // full boards first, from the height of the eye up and down; what is left over holds other things
    const ord=Array.from({length:rows},(_,r)=>r).sort((a,b)=>Math.abs(Y0+a*RI-1.35)-Math.abs(Y0+b*RI-1.35));const Y=r=>Y0+r*RI,U=c=>(c-(COLS-1)/2)*pit;
    body=T.slab(BX,BY,.05,.012,0xffffff,PLAIN,.004).done();cases=list.map((it,k)=>{const r=ord[k/COLS|0],c=k%COLS,gi=GAMES.length,o=Lib.OWN[it.id],d=it.d||'';GAMES.push([it.id,it.t?it.t[0]:o?o[0]:it.n,it.t?it.t[1]:o?o[1]:it.n,it.t?it.e[0]:o?o[4]:d,it.t?it.e[1]:o?o[5]:d,'1',it.c]);
      const b={k:0,hot:0,kind:'case',it,l:[gi],g:GAMES[gi],gi,c:it.c,w:BX,h:BY,x:X-U(c),y:Y(r)+BY/2+.002,z:HD-.2,ry:PI,rx:PI/2,rz:0,t:'f',dir:-1,i:box.length};box.push(b);return b});
    const m=new Mesh(),n=(c,u,y,z,w,h,d,k=OAK)=>B(m,c,u,y,z,w,h,d,k),c=0x5e371d,e=0x3a2415;m.push().move(X,0,HD).ry(PI);n(0x1c1514,0,H/2,.02,W,H,.03,HIDE);for(const s of[-1,1]){n(c,s*W/2,H/2,.17,.06,H,.34);n(0x8a5cff,s*(W/2-.034),H/2+.15,.325,.005,H-.4,.006,GLOW)}for(let r=0;r<=rows;r++){n(c,0,Y(r)-.012,.17,W-.05,.024,.32);n(e,0,Y(r)-.012,.334,W-.05,.03,.006,WOOD);if(r<rows)n(0x28b4e8,0,Y(r+1)-.027,.31,W-.14,.004,.006,GLOW)}
    n(c,0,.19,.16,W-.05,.34,.3);for(let i=0;i<4;i++){n(0x74452a,(i-1.5)*W/4,.2,.322,W/4-.05,.28,.016);B(m,0xb9bcc4,(i-1.5)*W/4,.2,.338,.16,.012,.012,METAL)}n(c,0,H+.02,.18,W+.1,.05,.4);n(0x120e26,0,H+.2,.345,1.44,.25,.03,GLOSS);
    const left=[];for(let k=list.length;k<rows*COLS;k++)left.push([ord[k/COLS|0],k%COLS]);left.forEach(([r,q],i)=>{const k=['bot','cube','cam','clock','radio','globe2'][i%6];m.push().move(U(q),Y(r),.17).size(k==='clock'||k==='globe2'?.85:.75);gadget(m,k,0,0,0);m.pop()});m.pop();if(mesh)G3.meshes=G3.meshes.filter(q=>q!==mesh);mesh=m.done();Rack.H=H}
  const look=()=>G3.f&&G3.f[2]>.1&&!outside()&&eye.z>-4;
  /** The bookcase, its words, and now and then a few covers more. */
  function draw(st,dt){if(!mesh)return;G3.put(mesh,0,0,0);if(!look())return;st.push().move(X,Rack.H+.2,HD-.368).ry(PI).rx(PI/2);Lib.letter(st.m,t('New games','Yeni oyunlar'),0x28e0ff,1.28,.24,2.5);st.pop();if((wait-=dt)<0){wait=.12;Lib.claim('m',list)}}
  /** One case where the room has it now ([m] its pose); near the eye a finer picture. */
  function one(b,lit){const s=G3.st,it=b.it;G3.draw(body,Lib.dim(b.c,.55));let w=it,k='m';if(mine===b||b.carry){if(!b.fine)b.fine={...it,slot:-1,wait:0,far:0};Lib.claim('b',[b.fine]);if(b.fine.slot>=0){w=b.fine;k='b'}}else if(b.fine&&b.fine.slot<0)b.fine=null;if(w.slot>=0)Lib.face(k,s.m,w.slot,BX-.008,BY-.008,lit,.0262)}
  /** The picture that stands up out of the open case. */
  const pop=(b,m,w,h,lit)=>{const f=b.fine&&b.fine.slot>=0?b.fine:null;if(f||b.it.slot>=0)Lib.face(f?'b':'m',m,(f||b.it).slot,w,h,lit,0)};
  function go(){put();walk({x:X,z:HD-2.5},PI,0);Kit.tone(700,.05,'sine',.05)}
  return{load,draw,one,pop,go,X,H:2.7,get cases(){return cases}}})();
