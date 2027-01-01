/* Those who play, on their feet: each walks round the table, bends over the cue with one hand on the cloth and the other on its thick end, and stands by with the cue upright while the other has the turn. u and v are the measures of the table. */
const Player=(()=>{const K=.9,LEG=8.3,N=2.25;let M=null,men=[];
  const X=()=>Rules.L+1.55+N,Z=()=>Rules.W+1.55+N;
  /** A way round the table in one number, and back. */
  const len=()=>4*(X()+Z()),to=s=>{const a=X(),b=Z(),n=len();s=((s%n)+n)%n;if(s<2*a)return[s-a,b];s-=2*a;if(s<2*b)return[a,b-s];s-=2*b;if(s<2*a)return[a-s,-b];return[-a,s-2*a-b]},from=(u,v)=>{const a=X(),b=Z(),x=clamp(u,-a,a),y=clamp(v,-b,b),d=[b-y,a-x,y+b,x+a],i=d.indexOf(Math.min(...d));return i===0?x+a:i===1?2*a+b-y:i===2?2*a+2*b+a-x:4*a+2*b+y+b};
  function build(m){M=m;const U=(l,c=0xffffff,q=PLAIN)=>Hands.loft(new Mesh().ink(c,q),l.map(([y,a,b=a])=>({c:[0,y,0],u:[1,0,0],v:[0,0,1],a,b})),14).done();M.thigh=U([[-.08,.3],[-.02,.84],[.08,.96],[.4,.86],[.8,.68],[1,.62],[1.05,.3]]);M.shin=U([[-.05,.3],[0,.62],[.2,.64],[.6,.54],[.9,.6],[1,.62],[1,.1]]);M.knee=new Mesh().ink(0xffffff).ball(.63,.63,.63,12,8).done();M.hips=new Mesh().ink(0xffffff).ball(1.5,1.05,1.08,16,10).done();M.belt=new Mesh().ink(0x2a1a12,GLOSS).post(1.53,1.53,.3,20).done();
    M.shoe=new Mesh().ink(0xffffff,GLOSS).push().move(0,.3,-.45).ball(.56,.4,1.15,12,8).pop().ink(0xe8e2d4).push().move(0,.08,-.45).box(1,.16,2.2,.4).pop().done()}
  const set=l=>{men=l.map((p,i)=>({w:T.body(p,i),p,s:i?len()*.62:len()*.12,lean:0,a:0,q:null,t:i*3}))};
  const put=(st,g,c)=>G3.draw(g,c);
  /** One of them. o: {cue:[u,v] the white ball, d: where the cue points, b: how far it is drawn back, near: seen through their own eyes} or nothing, when they stand by. */
  function one(st,m,o,dt,aside){let goal;if(o)goal=from(o.cue[0]-o.d[0]*7.4,o.cue[1]-o.d[1]*7.4);else goal=aside;const n=len(),gap=((goal-m.s)%n+n*1.5)%n-n/2,far=Math.abs(gap);const v=o?34:15;if(far>.02){m.s+=Math.sign(gap)*Math.min(far,Math.max(.6,Math.min(1,far/4))*v*dt);T.calm=0}const walk=far>1.2?1:0;m.go=ease(m.go||0,walk,10,dt);m.t+=dt*(walk?9:1.2);
    const P=to(m.s),want=o&&far<5?1:0;m.lean=ease(m.lean,want,o?11:6,dt);if(Math.abs(m.lean-want)>.01)T.calm=0;const k=m.lean;
    // which way they look: along the cue, or across the table, or the way they walk
    let dx,dz;if(o){const c=[o.cue[0]-o.d[0]*3-P[0],o.cue[1]-o.d[1]*3-P[1]],l=Math.hypot(...c)||1;dx=c[0]/l*.55+o.d[0]*.45;dz=c[1]/l*.55+o.d[1]*.45}else{const e=to(m.s+Math.sign(gap)),l=Math.hypot(...P);dx=walk?e[0]-P[0]:-P[0]/l;dz=walk?e[1]-P[1]:-P[1]/l}const face=Math.atan2(-dx,-dz);m.a=m.a+turn(face-m.a)*(1-Math.exp(-9*dt));const a=m.a,ca=Math.cos(a),sa=Math.sin(a),fx=-sa,fz=-ca;
    // everything from here on in their own size: the floor is at -F
    const F=(14.95-RISE)/K,L=(x,y,z)=>[P[0]/K+x*ca+z*sa,y,P[1]/K-x*sa+z*ca],hipY=-F+LEG-.15+k*.35,lean=.05+k*.78,S=(x,y,z)=>{const c=Math.cos(-lean),s=Math.sin(-lean),Y=y*c-z*s,Q=y*s+z*c;return L(x,hipY+Y,Q)},sway=Math.sin(m.t)*m.go;st.push().size(K);const w=m.w,p=m.p,top=p.top,pant=flatc(p.pants||0x2c3444),own=o&&o.near;
    if(!own){for(const i of[-1,1]){const A=L(i*.72,hipY,.1),step=i*sway*1.5,B=L(i*(.95+k*.5),-F+.55+Math.max(0,-i*Math.cos(m.t))*m.go*.8,(i<0?-1:1)*k*1.3-step+.2),kn=[(A[0]+B[0])/2+fx*(.35+m.go*.5),(A[1]+B[1])/2,(A[2]+B[2])/2+fz*(.35+m.go*.5)];Hands.along(st,A,kn);put(st,M.thigh,pant);st.pop();Hands.along(st,kn,B);put(st,M.shin,pant);st.pop();st.push().move(...kn);put(st,M.knee,pant);st.pop();st.push().move(B[0],B[1]-.55,B[2]).ry(a);put(st,M.shoe,flatc(p.shoes||0x3a2a22));st.pop()}
      st.push().move(...L(0,hipY,0)).ry(a).rx(-lean*.4);put(st,M.hips,pant);st.pop();st.push().move(...L(0,hipY,0)).ry(a).rx(-lean).move(0,.55,0);put(st,M.belt);st.pop();
      st.push().move(...L(0,hipY,0)).ry(a).rx(-lean).move(0,6.9,0);G3.draw(w.b);st.pop();
      // the head stays level and looks along the cue
      const H=S(0,7.75,-.1-k*.25);let hy=a,hx=-.1;if(o){const e=[o.cue[0]/K+o.d[0]*4-H[0],-H[1],o.cue[1]/K+o.d[1]*4-H[2]];hy=Math.atan2(-e[0],-e[2]);hx=Math.atan2(e[1],Math.hypot(e[0],e[2]))*.75}else if(T.playing&&pos[0]&&!walk){const e=[pos[0].x/K-H[0],-H[1],pos[0].y/K-H[2]];hy=Math.atan2(-e[0],-e[2]);hx=Math.atan2(e[1],Math.hypot(e[0],e[2]))*.6}m.hy=m.hy==null?hy:m.hy+turn(hy-m.hy)*(1-Math.exp(-8*dt));m.hx=ease(m.hx||0,hx,8,dt);st.push().move(...H).ry(a+clamp(turn(m.hy-a),-1.1,1.1)).rx(m.hx);G3.draw(w.h);st.pop()}
    // the arms
    const SL=S(-1.78,5.9,0),SR=S(1.78,5.9,0),skin=p.skin,cuff=p.collar||0xf0ece2,al=Math.atan2(-(o?o.d[0]:fx),-(o?o.d[1]:fz));let WL,WR,hl,hr,pl,pr;
    if(o&&k>.02){const on=(s,y,x)=>[(o.cue[0]-o.d[0]*s-o.d[1]*x)/K,y/K,(o.cue[1]-o.d[1]*s+o.d[0]*x)/K],sb=.33+(o.b+11.2)*.085;WL=on(4.15,.34,-.12);WR=on(11.2+o.b,sb+.95,.42);hl={ry:al-.12,rx:.1,rz:.12,pose:'bridge',side:-1,s:1};hr={ry:al,rx:-1.35,rz:.1,pose:'grip',side:1,s:1};pl=[-.5*ca,-.35,.5*sa];pr=[-o.d[0]*.9+ca*.35,.95,-o.d[1]*.9-sa*.35]}
    const rl=L(-2.15+sway*.1,hipY-.1,-.35-sway*1.2),rr=L(2.35,hipY+2.6,-2.3),mixv=(a,b,t)=>a.map((v,i)=>v+(b[i]-v)*t);if(!WL||k<.999){const u=k*k*(3-2*k);hl=u>.5&&hl?hl:{ry:a,rx:-1.25,pose:'rest',side:-1,s:1};hr=u>.5&&hr?hr:{ry:a-.2,rx:.1,rz:1.35,pose:'grip',side:1,s:1};WL=WL?mixv(rl,WL,u):rl;WR=WR?mixv(rr,WR,u):rr;pl=pl||[-ca*.6-fx*.4,-.4,sa*.6-fz*.4];pr=pr||[ca*.6-fx*.5,-.7,-sa*.6-fz*.5]}
    Hands.arm(st,M,SL,WL,pl,hl,skin,top,cuff);Hands.arm(st,M,SR,WR,pr,hr,skin,top,cuff);
    // the cue, upright beside them, its thick end on the floor
    if(!o||k<.4){const c=L(2.1,0,-3.55);st.push().move(c[0],-F+14.1/K,c[2]).rz(PI/2).size(1/K);G3.draw(M.cue);st.pop()}st.pop();return k}
  return{K,build,set,one,len,from,to,get men(){return men}}})();
