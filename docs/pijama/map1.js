'use strict';
/* The first place: the roofs, on a windy morning. [y] is the yard of phys.js; [B] gathers what is seen, and is left out by the tests.
   One pass lays both, so that nothing is seen that is not solid and nothing solid stays unseen. The way leads along -Z. */
function MAP1(y,B){
  const M={name:['The Roofs','Damlar'],cps:[[0,0,.9,0],[0,-.9,-8.8,0],[0,1.5,-19.6,0],[2.2,1.5,-27.4,0],[0,-1,-46.6,0],[0,2.5,-58.2,0],[0,0,-78.6,0]],low:-17,sheets:[],props:[],ropes:[],socks:[],hints:[],end:[-3.2,3.2,-85.4],birds:[]},
    S=(m,x,Y,z,w,h,d,o={})=>{if(!o.ghost)y.wall(x,Y,z,w,h,d,o);if(B)B.box(m,x,Y,z,w,h,d,o)},G=(m,x,Y,z,w,h,d,o={})=>{if(B)B.box(m,x,Y,z,w,h,d,o)},C0={cream:'#fff1dc',rose:'#f0b498',sage:'#cfd8b8',sky:'#c4d6da',ochre:'#f2c37c'};
  const DEEP=25;
  /** A house we can stand on: its body, a paved top, a lip all round, windows on the sides that can be seen. */
  const house=(x,top,z,w,d,c,tile,o={})=>{y.wall(x,top-DEEP/2,z,w,DEEP,d);if(!B)return;B.box('plaster',x,top-.3-DEEP/2,z,w,DEEP-.6,d,{c,s:3.4,skip:'td'});G('plaster',x,top-.16,z,w+.28,.3,d+.28,{c:'#fff4e2',s:3,top:tile,ts:tile==='karo'?1.5:2.6,tc:o.tc});G('plaster',x,top-.42,z,w+.12,.24,d+.12,{c:'#e4cdb2',s:3,skip:'t'});
    const win=(u,v,f)=>{const a=f*Math.PI/2;B.window(x+(f===1?w/2:f===3?-w/2:u),v,z+(f===0?d/2:f===2?-d/2:u),f,{c:o.sh||'#4f7a72',lit:(Math.round(u*3+v*5)%7)===0})};
    for(let v=top-2.2,k=0;k<4;k++,v-=3.3){for(let u=-w/2+1.7;u<=w/2-1.5;u+=2.9){win(u,v,0);win(u,v,2)}for(let u=-d/2+1.8;u<=d/2-1.6;u+=2.9){win(u,v,1);win(u,v,3)}}};
  const rim=(x,Y,z,w,d,c='#fff1dc',h=.5)=>{S('plaster',x,Y+h/2,z,w,h,d,{c,s:3});G('plain',x,Y+h+.035,z,w+.1,.07,d+.1,{c:'#b9674a'})};
  const pipe=(a,b,r,c)=>{if(!B)return;const d=[b[0]-a[0],b[1]-a[1],b[2]-a[2]],l=Math.hypot(...d);B.post('plain',(a[0]+b[0])/2,(a[1]+b[1])/2,(a[2]+b[2])/2,r,r,l,{c,n:7,rx:Math.acos(d[1]/l),ry:Math.atan2(d[0],d[2])})};
  const chimney=(x,Y,z,w=.8,h=1.5)=>{S('brick',x,Y+h/2,z,w,h,w,{s:1.3});G('plaster',x,Y+h+.06,z,w+.16,.12,w+.16,{c:'#e9d8c0'});if(B)for(const k of[-.17,.17])B.post('clay',x+k*w,Y+h+.3,z,.1,.08,.4,{n:10})};
  const tank=(x,Y,z)=>{y.post(x,Y+.95,z,.62,1.1);for(const[a,b]of[[-.42,-.42],[.42,-.42],[-.42,.42],[.42,.42]]){if(B)B.post('metal',x+a,Y+.2,z+b,.035,.035,.42,{n:6})}S('metal',x,Y+.2,z,1.1,.36,1.1,{ghost:true,skip:'fblr'});y.wall(x,Y+.2,z,1,.4,1);if(B){B.post('metal',x,Y+.95,z,.62,.62,1.1,{n:22,c:'#dfe6e4',s:1.6});B.post('metal',x,Y+1.58,z,.64,.16,.18,{n:22,c:'#dfe6e4'});for(const v of[.5,.95,1.4])B.post('metal',x,Y+v,z,.645,.645,.05,{n:22,c:'#aeb8b6',open:true})}};
  const dish=(x,Y,z,a)=>{if(!B)return;pipe([x,Y,z],[x,Y+.9,z],.03,'#8a8f8e');B.post('plain',x+Math.sin(a)*.1,Y+1,z+Math.cos(a)*.1,.02,.42,.14,{c:'#e9e6de',n:18,ry:a,rx:1.1});pipe([x,Y+.95,z],[x+Math.sin(a)*.5,Y+1.35,z+Math.cos(a)*.5],.014,'#777')};
  const aerial=(x,Y,z,h=2.4)=>{pipe([x,Y,z],[x,Y+h,z],.022,'#6b6660');for(let i=0;i<5;i++)pipe([x-.5+i*.06,Y+h-.1-i*.14,z],[x+.5-i*.06,Y+h-.1-i*.14,z],.011,'#6b6660');pipe([x,Y+h-.02,z-.01],[x,Y+h-.75,z],.014,'#6b6660')};
  const pots=(x,Y,z,n,dx,dz)=>{for(let i=0;i<n;i++)plant(x+dx*i,Y,z+dz*i,.8+.35*((i*7)%3)/2)};
  const plant=(x,Y,z,s=1)=>{if(!B)return;B.post('clay',x,Y+.13*s,z,.1*s,.15*s,.26*s,{n:12,s:.6});for(let i=0;i<9;i++){const a=i*2.4,r=.13*s*(.5+(i%3)*.35),h=Y+(.34+(i%4)*.07)*s;B.box('plain',x+Math.cos(a)*r,h,z+Math.sin(a)*r,.13*s,.02,.1*s,{ry:a,rx:.5,rz:.3,c:['#5f8a4c','#74a05a','#4c7640'][i%3]});if(i%2)B.box('plain',x+Math.cos(a+1)*r,h+.08*s,z+Math.sin(a+1)*r,.075*s,.06*s,.075*s,{ry:a,c:['#d9452f','#e86a4a','#f2a0a0'][i%3]})}};
  /** A washing line: two posts, a rope with a belly, sheets with their pegs. */
  const line=(x0,z0,x1,z1,Y,h,l,solid=true)=>{for(const[x,z]of[[x0,z0],[x1,z1]]){if(solid)y.post(x,Y+h/2,z,.06,h);if(B){B.post('wood',x,Y+h/2+.05,z,.055,.045,h+.1,{n:8,s:1});B.box('wood',x,Y+h-.06,z,.09,.09,.5,{ry:Math.atan2(x1-x0,z1-z0)+Math.PI/2,s:1})}}M.ropes.push([x0,Y+h-.02,z0,x1,Y+h-.02,z1,.05]);const L=Math.hypot(x1-x0,z1-z0),ux=(x1-x0)/L,uz=(z1-z0)/L;for(const[u,w,H,m]of l){const x=x0+ux*u,z=z0+uz*u;M.sheets.push([x,Y+h-.05,z,w,H,{mat:m,ry:Math.atan2(-uz,ux)}]);if(B)for(const k of[-.46,0,.46])B.box('plain',x+ux*w*k,Y+h-.02,z+uz*w*k,.03,.13,.045,{ry:Math.atan2(-uz,ux),c:'#d9a25e'})}};
  const sock=(x,Y,z)=>M.socks.push([x,Y,z]);

  // ---- 1. the drying floor, where it all begins
  house(0,0,.6,13,12.8,C0.cream,'karo');rim(-6.3,0,.6,.35,12.8);rim(6.3,0,.6,.35,12.8);rim(0,0,6.85,12.9,.35);rim(-4.15,0,-5.65,4.2,.35);rim(4.15,0,-5.65,4.2,.35);
  // the stair head, with a roof of real tiles; the tank beside it is the way up
  S('plaster',-4.5,1.3,4.6,3,2.6,3.2,{c:C0.rose,s:3,ao:.25});G('wood',-3,1,4.5,.08,2,.95,{s:1,c:'#7fa59a',turn:0});G('plaster',-2.99,2.04,4.5,.12,.12,1.2,{c:'#fff4e2'});G('metal',-2.93,1,4.15,.06,.1,.05,{c:'#d9b25a'});y.wall(-4.5,2.72,4.6,3.5,.24,3.7);if(B){B.slope([-2.7,2.62,6.5],[-2.7,2.62,2.7],[-4.5,3.12,2.7],[-4.5,3.12,6.5]);B.slope([-6.3,2.62,2.7],[-6.3,2.62,6.5],[-4.5,3.12,6.5],[-4.5,3.12,2.7]);for(const z of[2.8,6.4])for(let i=0;i<6;i++){const k=(i+.5)/6;for(const s of[-1,1])B.box('plaster',-4.5+s*(1.72*(1-k)),2.62+.25*k,z,.32,.5*k,.1,{c:C0.rose})}B.post('plain',-4.5,3.16,4.6,.11,.11,3.9,{rx:Math.PI/2,c:'#a9583a',n:8})}
  y.wall(-4.5,2.95,4.6,1.5,.3,3.6);sock(-4.5,3.5,4.6);tank(-4.9,0,1.7);S('wood',-3.75,.35,1.9,.9,.7,.9,{s:1});dish(5.4,.5,6.3,.6);aerial(5.9,.5,4.9);
  line(-1.6,5.8,5.4,5.8,0,2.35,[[1.35,1.9,1.55,'sheet1'],[3.75,1.9,1.7,'sheet0'],[5.95,1.3,1.1,'sheet3']]);pots(5.7,0,-4.2,5,0,1);pots(-5.7,0,-4.4,3,0,.9);
  M.props.push(['basket',2.6,.25,1.1,.75,.42,.55,4,{ry:.4}],['ball',-1.9,.2,-1.9,.36,.36,.36,1.5,{}]);
  // ---- 2. a little lower, over the lane: a crate, and a wall that is too high to jump
  house(0,-.9,-12.6,11,10.8,C0.sky,'screed',{sh:'#8a5a4a'});rim(-5.35,-.9,-10,.3,5.4,'#e9f0ee');rim(5.35,-.9,-12.6,.3,10.8,'#e9f0ee');chimney(-4.2,-.9,-16.4,1,2);chimney(4.6,-.9,-8.6,.7,1.2);if(B){B.box('metal',3.6,-.55,-14.6,1.7,.7,2.4,{c:'#8c9a97',s:1});B.box('glass',3.6,-.16,-14.6,1.5,.08,2.2,{c:'#a8c8cc'})}y.wall(3.6,-.5,-14.6,1.7,.8,2.4);
  M.props.push(['crate',1.7,-.35,-11.2,1,1,1,15,{ry:.3}],['pot',-2.6,-.6,-13.4,.5,.55,.5,7,{}]);
  // the ledge below, to the left: who looks over the edge finds it
  S('plaster',-6.9,-2.55,-14.2,2.8,.3,2.2,{c:'#fff1dc',s:3,top:'karo',ts:1.5});for(const z of[-15.1,-13.3])G('plaster',-6.2,-2.95,z,1.3,.5,.2,{c:'#e4cdb2'});rim(-8.2,-2.4,-14.2,.18,2.2,'#fff1dc',.4);plant(-7.9,-2.4,-13.5,1);S('wood',-5.95,-2.05,-14.9,.7,.7,.7,{s:1});sock(-7.3,-1.95,-14.5);
  // ---- 3. the wash-house: a wall from side to side, and a shutter worked by a plate
  house(0,1.5,-25.2,12,14.4,C0.ochre,'karo',{tc:'#fff4e0',sh:'#56707f'});G('wood',0,1.47,-17.93,12.3,.16,.18,{s:1,turn:1,c:'#d9b48a'});rim(-5.85,1.5,-25.2,.3,14.4);rim(5.85,1.5,-25.2,.3,14.4);
  for(const[x,w]of[[-2.45,7.1],[4.65,2.7]])S('plaster',x,3.45,-25.6,w,3.9,.5,{c:C0.rose,s:3,ao:.2});S('plaster',2.2,5.05,-25.6,2.3,.7,.5,{c:C0.rose,s:3});G('plaster',0,5.46,-25.6,12.3,.14,.8,{c:'#fff4e2'});if(B)B.slope([-6.2,5.5,-25.05],[6.2,5.5,-25.05],[6.2,5.95,-25.75],[-6.2,5.95,-25.75]);for(const x of[.98,3.42])G('metal',x,3.1,-25.32,.16,3.3,.12,{c:'#7d8a88'});G('metal',2.2,4.62,-25.28,2.7,.42,.36,{c:'#8f9c99'});if(B){B.window(-4.2,3.5,-25.34,0,{c:'#4f7a72',lit:true});B.window(-1.6,3.5,-25.34,0,{c:'#4f7a72'})}
  M.gate=y.shutter(2.2,2.95,-25.6,2.24,2.9,.14,2.6);M.plate=y.plate(-3,1.5,-22.4,1.5,11,(on,h)=>M.gate.go(on,h));if(B){G('metal',-3,1.515,-22.4,1.8,.04,1.8,{c:'#5b6664'});pipe([-3,1.53,-23.3],[-3,1.53,-25.3],.025,'#c0563f');pipe([-3,1.53,-25.3],[.9,1.53,-25.3],.025,'#c0563f');pipe([.9,1.53,-25.3],[.9,4.6,-25.3],.025,'#c0563f')}
  tank(-4.7,1.5,-19.6);M.props.push(['can',4.2,1.9,-20.6,.58,.74,.34,16,{ry:.5}],['stool',1.1,1.8,-21.6,.5,.5,.5,5,{ry:.5}]);pots(5.3,1.5,-24.6,4,0,1);
  // behind it: the pigeon loft, and the long line over the street
  S('wood',-4.3,2.5,-28.6,2,2,1.6,{s:1.2,c:'#cfe0dc'});S('wood',-4.3,3.56,-28.6,2.3,.12,1.9,{s:1.2,c:'#d9b79a'});if(B)for(let i=0;i<3;i++)for(let j=0;j<2;j++)B.box('plain',-4.9+i*.6,2.2+j*.7,-27.79,.3,.34,.03,{c:'#2b2622'});S('wood',-2.9,1.95,-28.6,.8,.9,.8,{s:1});sock(-4.3,4.1,-28.6);chimney(4.6,1.5,-29.4,.9,1.7);aerial(-5.3,1.5,-31.6,3);
  const a=[0,3.55,-31.1],b=[0,1.05,-45.2];M.wire=y.line(a,b);for(const[x,Y,z,h]of[[0,1.5,-30.1,2.75],[0,-1,-46.9,2.15]])for(const s of[-1,1]){y.post(x+s*1.25,Y+h/2,z,.08,h);if(B)B.post('wood',x+s*1.25,Y+h/2,z,.08,.07,h,{n:9,s:1})}G('wood',0,4.2,-30.1,2.9,.14,.14,{s:1,turn:1});G('wood',0,1.12,-46.9,2.9,.14,.14,{s:1,turn:1});
  // ---- 4. the far roof, still being put up
  house(0,-1,-49.4,12,12.6,C0.sage,'screed',{sh:'#b0563c'});rim(-5.85,-1,-49.4,.3,12.6);rim(5.85,-1,-49.4,.3,12.6);chimney(-4.6,-1,-45,.9,1.6);line(-4.6,-50.6,4.6,-50.6,-1,2.5,[[1.5,2.3,2.1,'sheet2'],[4.5,2.7,2.2,'sheet0'],[7.6,2.3,2.1,'sheet3']]);pots(5.3,-1,-46,3,0,1.1);
  M.props.push(['crate',-3.6,-.5,-51.9,.9,.9,.9,14,{ry:.2}],['pot',3.9,-.7,-52.1,.5,.55,.5,7,{}]);
  // ---- 5. the washing lift: a plate that wants a weight, and a crane that hauls whoever stands in the basket
  M.lift=y.shutter(2.4,-.98,-54.7,2.4,.24,2.4,3.4,2);M.plate2=y.plate(-2.4,-1,-53.4,1.5,11,(on,h)=>M.lift.go(on,h));
  if(B){G('metal',-2.4,-.985,-53.4,1.8,.04,1.8,{c:'#5b6664'});pipe([-1.5,-.96,-53.4],[4.3,-.96,-53.4],.025,'#c0563f');pipe([4.3,-1,-54.7],[4.3,6.6,-54.7],.09,'#c9a24a');pipe([4.3,6.6,-54.7],[2.2,6.6,-54.7],.07,'#c9a24a');pipe([4.3,4.9,-54.7],[3.1,6.6,-54.7],.04,'#c9a24a')}y.post(4.3,2.8,-54.7,.09,7.6);
  house(0,2.5,-61,12,10,C0.rose,'karo',{sh:'#4f7a72'});rim(-5.85,2.5,-61,.3,10);rim(5.85,2.5,-61,.3,10);chimney(-4.4,2.5,-58.5,.9,1.5);aerial(4.9,2.5,-64.8,2.6);pots(-5.3,2.5,-59.6,4,0,-1);tank(4.5,2.5,-61.5);
  M.wire2=y.line([0,4.55,-64.7],[0,2.05,-77.4]);for(const[x,Y,z,h]of[[0,2.5,-63.7,2.75],[0,0,-79.1,2.15]])for(const s of[-1,1]){y.post(x+s*1.25,Y+h/2,z,.08,h);if(B)B.post('wood',x+s*1.25,Y+h/2,z,.08,.07,h,{n:9,s:1})}G('wood',0,5.2,-63.7,2.9,.14,.14,{s:1,turn:1});G('wood',0,2.12,-79.1,2.9,.14,.14,{s:1,turn:1});
  // ---- 6. the last roof, still being put up
  house(0,0,-81.5,12,12.4,C0.sky,'screed',{sh:'#b0563c'});rim(-5.85,0,-81.5,.3,12.4);rim(5.85,0,-81.5,.3,12.4);chimney(-4.6,0,-77,.9,1.6);line(-4.6,-82.6,4.6,-82.6,0,2.5,[[1.5,2.3,2.1,'sheet2'],[4.5,2.7,2.2,'sheet0'],[7.6,2.3,2.1,'sheet3']]);pots(5.3,0,-78,3,0,1.1);
  for(const z of[-85.2,-87.4])for(const x of[-5,-1.7,1.7,5]){pipe([x,0,z],[x,6.2,z],.045,'#c9a24a');y.post(x,3,z,.06,6)}for(const Y of[2.15,4.3])for(const z of[-85.2,-87.4])pipe([-5.4,Y,z],[5.4,Y,z],.035,'#c9a24a');for(const Y of[2.2,4.35])S('wood',0,Y,-86.3,10.6,.1,2,{s:1.4,turn:1});if(B)for(const[x0,x1]of[[-5,-1.7],[5,1.7]])pipe([x0,0,-85.2],[x1,4.3,-85.2],.03,'#c9a24a');
  S('brick',0,1.2,-87.5,12,2.4,.3,{s:1.5});G('brick',-3.6,3,-87.5,4.8,1.4,.3,{s:1.5});M.props.push(['crate',-3.6,.5,-84,.9,.9,.9,14,{ry:.2}],['pot',3.9,.3,-84.4,.5,.55,.5,7,{}]);
  // what stands in front of what is not there yet
  if(B)for(const[x,Y,z,w,h,ry]of[[-2.99,2.3,5.6,.9,.34,1.5708],[4.9,2.4,-25.34,.9,.5,0],[-5.1,4.7,-25.34,1,.36,0],[1.2,1.1,-17.99,.9,.4,0]])for(let i=0;i<5;i++)B.box('brick',x+(ry?0:(i%2-.5)*.12*i/3),Y-h/2+i*h/5,z+(ry?(i%2-.5)*.12*i/3:0),w*(1-Math.abs(i-2)*.16),h/5,.03,{ry,s:1.3});
  M.board=[0,2.98,-85.06];

  M.hints=[['move',()=>true],['look',()=>true],['jump',f=>f.z<-2.2&&f.z>-6.5],['climb',f=>f.z<-13.5&&f.y<1.2&&f.z>-18.5],['plate',f=>f.z<-20&&f.z>-25],['wire',f=>f.z<-28.2&&f.z>-31.8],['lift',f=>f.z<-48&&f.z>-56&&f.y<1],['wire2',f=>f.z<-59&&f.z>-66&&f.y>2.5]];
  return M}

/** The town all round, too far to touch: blocks with windows, roofs, a clock tower, and hills behind. */
function TOWN(B){const r=Paint.R;Paint.seed(41);const tint=['#fff0da','#f3c3a2','#dbe0c6','#cfdcdd','#f4cf95','#e9b39a','#fbe9d0'];
  const hip=(x,y,z,w,d,h,real)=>{const e=.35,W=w/2+e,D=d/2+e,long=w>d,r0=long?w/2-d/2:0,r1=long?0:d/2-w/2,A=[x-W,y,z+D],E=[x+W,y,z+D],F=[x+W,y,z-D],H=[x-W,y,z-D],P=[x-r0,y+h,z+r1],Q=[x+r0,y+h,z-r1],c=B.col('#ffffff');const uv=(a,b)=>[[0,0],[a/2.4,0],[a/2.4*.8,b/2.4],[a/2.4*.2,b/2.4]];
      if(long){B.face('tiles',A,E,Q,P,uv(w,d/2),c);B.face('tiles',F,H,P,Q,uv(w,d/2),c);B.face('tiles',E,F,Q,Q,uv(d,d/2),c);B.face('tiles',H,A,P,P,uv(d,d/2),c)}else{B.face('tiles',E,F,Q,P,uv(d,w/2),c);B.face('tiles',H,A,P,Q,uv(d,w/2),c);B.face('tiles',A,E,P,P,uv(w,w/2),c);B.face('tiles',F,H,Q,Q,uv(w,w/2),c)}};
  for(let gz=7;gz>-14;gz--)for(let gx=-9;gx<=9;gx++){const x=gx*12.4+r(-1.6,1.6),z=gz*12+r(-1.6,1.6),w=r(7.5,10.5),d=r(7.5,10.5),far=Math.max(Math.abs(x)-10,z-12,-64-z);if(Math.abs(x)-w/2<8.6&&z-d/2<11&&z+d/2>-92)continue;if(Math.hypot(x,z+25)>108)continue;const top=far<16?r(-7.5,-2.2):r(-6,3.5),c=tint[Paint.rnd()*tint.length|0],h=22;B.box('facade',x,top-h/2,z,w,h,d,{c,s:6,skip:'td',ou:Math.round(x)*3});if(Paint.rnd()<.66)hip(x,top,z,w,d,r(1.5,2.6));else{B.box('plaster',x,top+.1,z,w+.3,.4,d+.3,{c:'#fff1de',top:'screed'});if(Paint.rnd()<.6)B.post('metal',x+r(-2,2),top+.95,z+r(-2,2),.6,.6,1.2,{n:10,c:'#dfe6e4'});B.box('plaster',x+r(-2,2),top+1.3,z+r(-2,2),2.4,2.2,2.4,{c})}if(Paint.rnd()<.7)B.box('brick',x+w*.28,top+1.4,z+d*.2,.7,2.2,.7,{s:1.3})}
  // the clock tower that the whole town goes by
  B.box('plaster',-27,-3,-62,6,38,6,{c:'#f4d7b0',s:5,skip:'d'});B.box('plaster',-27,16.3,-62,7,.7,7,{c:'#fff4e2'});hip(-27,16.6,-62,6.6,6.6,5.6);for(const[a,b,ry]of[[0,3.06,0],[3.06,0,Math.PI/2]]){B.post('plain',-27+a,12.6,-62+b,1.9,1.9,.12,{rx:Math.PI/2,ry,n:28,c:'#fff8e8'});for(const[q,l]of[[.9,1.2],[2.5,1.6]])B.box('plain',-27+a*1.03+(ry?0:Math.sin(q)*l/2),12.6+Math.cos(q)*l/2,-62+b*1.03+(ry?-Math.sin(q)*l/2:0),.14,l,.08,{ry,rz:-q,c:'#3a2a22'})}
  for(let i=0;i<22;i++){const a=i/22*6.283,R0=150+r(-8,8),x=Math.cos(a)*R0,z=-25+Math.sin(a)*R0,h=r(14,34);B.post('plain',x,-20+h/2,z,r(44,60),r(16,26),h*.8,{n:15,c:['#8f8f7a','#9a8f7c','#858c7e'][i%3]})}}
