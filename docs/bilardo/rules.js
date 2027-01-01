/* Pool: the table, how balls roll on it, and the rules of eight-ball and nine-ball. u runs along the table, v across it, one unit is about 13 cm.
   Only + - * / and square roots are used while balls run, and every step has the same length on every phone: a shot told to the other side ends with the same table there. */
const Rules=(()=>{const L=10,W=5,R=.29,FEEL=77,SLIDE=.2*FEEL,ROLL=.0135*FEEL,MAX=56,HEAD=-L/2,FOOT=L/2,D2=4*R*R;
  // the holes, and the cushions with their slanted ends
  const CN=.93,SN=.72,HOLES=[[-L-.2,-W-.2],[0,-W-.42],[L+.2,-W-.2],[-L-.2,W+.2],[0,W+.42],[L+.2,W+.2]].map(([x,y],i)=>({x,y,r:i%3===1?.6:.67})),EDGE=[];
  {const add=(...p)=>{for(let i=1;i<p.length;i++)EDGE.push([p[i-1][0],p[i-1][1],p[i][0],p[i][1]])};
    for(const s of[-1,1]){for(const q of[-1,1])add([q*(SN-.14),s*(W+.5)],[q*SN,s*W],[q*(L-CN),s*W],[q*(L-CN+.42),s*(W+.5)]);add([s*(L+.5),-(W-CN+.42)],[s*L,-(W-CN)],[s*L,W-CN],[s*(L+.5),W-CN+.42])}}
  const root=Math.sqrt,ball=p=>({x:p[0],y:p[1],a:0,b:0,p:0,q:0,s:0});
  /** Lets the balls [l] (null where there is none) run until all lie still. Tells every picture (60 a second) to [see] when asked. What happened: {first, rail, pots:[[ball, hole, picture]], ev:[[picture, kind, how hard]]}. */
  function run(l,see){const o={first:-1,rail:0,pots:[],ev:[],n:0,rails:new Set()},B=[];l.forEach((b,i)=>{if(b){b.i=i;B.push(b)}});const quick=!see;
    for(let f=0;f<1500;f++){let m=0;for(const b of B)m=Math.max(m,b.a*b.a+b.b*b.b,b.p*b.p+b.q*b.q);if(m<.0016)break;if(see)see(l,f);o.n=f+1;const n=Math.max(2,Math.ceil(root(m)/(60*(quick?.11:.11)))),t=1/60/n;
      for(let k=0;k<n;k++){for(const b of B){let x=b.a-b.p,y=b.b-b.q,u=root(x*x+y*y);const g=SLIDE*t;if(u>g*3.5){x=x/u*g;y=y/u*g;b.a-=x;b.b-=y;b.p+=2.5*x;b.q+=2.5*y}else{/* it rolls: both go together from here on */const a=b.a-x*2/7,c=b.b-y*2/7,v=root(a*a+c*c),w=v>ROLL*t?1-ROLL*t/v:0;b.a=b.p=a*w;b.b=b.q=c*w}
            b.s*=1-.9*t;b.x+=b.a*t;b.y+=b.b*t}
        for(let i=0;i<B.length;i++){const a=B[i];for(let j=i+1;j<B.length;j++){const c=B[j],x=c.x-a.x,y=c.y-a.y,q=x*x+y*y;if(q>=D2||q===0)continue;const d=root(q),X=x/d,Y=y/d,h=(2*R-d)/2;a.x-=X*h;a.y-=Y*h;c.x+=X*h;c.y+=Y*h;const v=(a.a-c.a)*X+(a.b-c.b)*Y;if(v<=0)continue;const J=v*.97;/* a little of the slip between the two goes over as well */const w=(a.a-c.a)*-Y+(a.b-c.b)*X+(a.s+c.s)*.5,T=Math.max(-.05*J,Math.min(.05*J,w/7));
              a.a-=J*X-T*Y;a.b-=J*Y+T*X;c.a+=J*X-T*Y;c.b+=J*Y+T*X;if(o.first<0&&(a.i===0||c.i===0))o.first=a.i+c.i;if(v>.4)o.ev.push([f,'hit',v])}}
        for(let i=B.length-1;i>=0;i--){const b=B[i];if(b.x<L-1.1&&b.x>1.3-L&&b.y<W-R&&b.y>R-W)continue;let fell=-1;for(let h=0;h<6;h++){const H=HOLES[h],x=b.x-H.x,y=b.y-H.y;if(x*x+y*y<H.r*H.r)fell=h}if(fell<0&&(b.x>L+.9||b.x<-L-.9||b.y>W+.9||b.y<-W-.9))fell=(b.y>0?3:0)+(b.x<-L/2?0:b.x>L/2?2:1);
          if(fell>=0){o.pots.push([b.i,fell,f]);o.ev.push([f,'pot',root(b.a*b.a+b.b*b.b)]);l[b.i]=null;B.splice(i,1);continue}
          for(const e of EDGE){const x=e[2]-e[0],y=e[3]-e[1],z=Math.max(0,Math.min(1,((b.x-e[0])*x+(b.y-e[1])*y)/(x*x+y*y))),u=b.x-e[0]-x*z,w=b.y-e[1]-y*z,q=u*u+w*w;if(q>=R*R||q===0)continue;const d=root(q),X=u/d,Y=w/d;b.x+=X*(R-d);b.y+=Y*(R-d);const v=b.a*X+b.b*Y;if(v>=0)continue;
            /* back with a little less, the side spin bites along the rail, and most of the roll into it is lost */
            const c=-b.a*Y+b.b*X,g=c-b.s,T=Math.max(.16*v*1.8,Math.min(-.16*v*1.8,-g*2/7));b.a-=1.78*v*X-T*-Y;b.b-=1.78*v*Y-T*X;b.s-=T*2.5*.7;const r=b.p*X+b.q*Y;b.p-=1.3*r*X;b.q-=1.3*r*Y;if(o.first>=0&&z>0&&z<1)o.rail=1;if(z>0&&z<1)o.rails.add(b.i);if(v<-.6)o.ev.push([f,'rail',-v])}}}}
    if(see)see(l,o.n);return o}
  /** Sets the cue ball going: [d] where to (length 1), [f] 0..1 how hard, [s] where it is struck: across -1..1, up -1..1. */
  function strike(b,d,f,s){const v=1.5+(MAX-1.5)*f*f;b.a=d[0]*v;b.b=d[1]*v;const k=(s[1]||0)*1.6+.25;b.p=d[0]*v*k;b.q=d[1]*v*k;b.s=-(s[0]||0)*v*.62}
  const rack=(kind,r)=>{const on=Array(16).fill(null);on[0]=[HEAD,0];const g=2*R+.004,dx=g*.8661,put=(i,a,b)=>on[i]=[FOOT+a*dx+(r()-.5)*.002,(b-a/2)*g+(r()-.5)*.002],mix=l=>{for(let i=l.length-1;i>0;i--){const j=r()*(i+1)|0;[l[i],l[j]]=[l[j],l[i]]}return l};
    if(kind===9){put(1,0,0);put(9,2,1);const l=mix([2,3,4,5,6,7,8]);for(const[a,b]of[[1,0],[1,1],[2,0],[2,2],[3,0],[3,1],[4,0]])put(l.pop(),a===4?4:a,a===4?2:a===3?b+1:b);return on}
    const A=mix([1,2,3,4,5,6,7]),Z=mix([9,10,11,12,13,14,15]),one=r()<.5;put(8,2,1);put((one?A:Z).pop(),4,0);put((one?Z:A).pop(),4,4);const l=mix([...A,...Z]);for(let a=0;a<5;a++)for(let b=0;b<=a;b++)if(!(a===2&&b===1)&&!(a===4&&(b===0||b===4)))put(l.pop(),a,b);return on};
  const make=(kind,two,r=Math.random,first=0)=>({kind,two:!!two,turn:first,on:rack(kind,r),grp:-1,hand:2,brk:1,phase:'play',win:-1,shots:0,foul:''});
  /** The group of player [j]: 0 the full ones, 1 the striped ones, -1 while nobody has one. */
  const group=(S,j)=>S.grp<0?-1:j?1-S.grp:S.grp,kindOf=i=>i===8?2:i>8?1:0,left=(S,j)=>{const g=group(S,j);let n=0;for(let i=1;i<16;i++)if(i!==8&&S.on[i]&&(g<0||kindOf(i)===g))n++;return n};
  /** Which balls player [j] may touch first. */
  function aims(S,j){const o=[];if(S.kind===9){for(let i=1;i<10;i++)if(S.on[i])return[i];return o}const g=group(S,j);for(let i=1;i<16;i++)if(S.on[i]&&i!==8&&(g<0||kindOf(i)===g))o.push(i);return o.length?o:[8]}
  const free=(S,x,y,no=0)=>x>=R-L&&x<=L-R&&y>=R-W&&y<=W-R&&(S.hand!==2||x<=HEAD)&&S.on.every((p,i)=>!p||i===no||(p[0]-x)**2+(p[1]-y)**2>=D2*1.0001);
  /** A place for a ball that comes back: the foot spot, or behind it. */
  function spot(S,i,x0=FOOT){S.on[i]=null;const h=S.hand;S.hand=0;for(let k=0;k<160;k++)for(const s of[1,-1]){const x=x0+s*k*.06;if(free(S,x,0,i)){S.on[i]=[x,0];S.hand=h;return}}S.on[i]=[0,0];S.hand=h}
  const ok=n=>typeof n==='number'&&isFinite(n);
  /** Player [j] strikes: v = {p: where the cue ball is put (with the ball in hand), d: [x, y], f: 0..1, s: [side, height]}. Changes the game; gives back what the balls did. */
  function shoot(S,j,v,see){if(S.phase!=='play'||S.turn!==j)throw Error('turn');if(!v||!Array.isArray(v.d)||!Array.isArray(v.s)||![v.d[0],v.d[1],v.f,v.s[0],v.s[1]].every(ok)||v.f<0||v.f>1||v.s[0]**2+v.s[1]**2>1.01)throw Error('kind');const n=root(v.d[0]*v.d[0]+v.d[1]*v.d[1]);if(!(n>.5&&n<2))throw Error('kind');
    if(S.hand&&v.p){if(!Array.isArray(v.p)||!v.p.every(ok)||!free(S,v.p[0],v.p[1]))throw Error('place');S.on[0]=[v.p[0],v.p[1]]}if(!S.on[0])throw Error('place');const can=aims(S,j),l=S.on.map(p=>p&&ball(p)),brk=S.brk;strike(l[0],[v.d[0]/n,v.d[1]/n],v.f,v.s);const o=run(l,see);S.on=l.map(b=>b&&[b.x,b.y]);S.shots++;S.brk=0;S.hand=0;
    const pot=o.pots.map(p=>p[0]),sunk=pot.includes(0),good=pot.filter(i=>i);let foul=sunk?'sunk':o.first<0?'miss':!can.includes(o.first)&&!(brk&&S.kind===8)?'wrong':!good.length&&!o.rail&&!brk?'rail':'';if(brk&&!foul&&!good.length&&o.rails.size<4)foul='rail';let go=false;
    if(S.kind===9){if(pot.includes(9)){if(foul)spot(S,9);else return end(S,j,o,foul)}go=!foul&&good.length>0}
    else{if(pot.includes(8)){if(brk)spot(S,8);else return end(S,!foul&&can.length===1&&can[0]===8?j:1-j,o,foul)}
      const own=good.filter(i=>i!==8);if(S.grp<0){go=!foul&&own.length>0;if(!brk&&go){const g=kindOf(own[0]);S.grp=j?1-g:g;o.got=g}}else go=!foul&&own.some(i=>kindOf(i)===group(S,j))}
    if(foul){S.hand=brk&&S.kind===8&&sunk?2:1;if(!S.on[0])home(S)}if(!go)S.turn=1-j;S.foul=foul;o.foul=foul;o.go=go;return o}
  /** Somewhere free for the cue ball to wait until it is placed. */
  const home=S=>{for(let k=0;k<400;k++){const y=(k%19-9)*.48,x=HEAD-((k/19|0)*.5);if(free(S,x,y)){S.on[0]=[x,y];return}}S.on[0]=[HEAD,0]};
  function end(S,w,o,foul){S.phase='end';S.win=w;S.foul=foul;if(!S.on[0])home(S);o.foul=foul;o.end=1;return o}

  // ---------------------------------------------------------------- the house plays
  /** Is the way from a to b free for a ball, but for those in [no]? */
  const clear=(on,x,y,X,Y,no)=>{const a=X-x,b=Y-y,q=a*a+b*b;for(let i=0;i<16;i++){const p=on[i];if(!p||no.includes(i))continue;const t=Math.max(0,Math.min(1,((p[0]-x)*a+(p[1]-y)*b)/q)),u=p[0]-x-a*t,w=p[1]-y-b*t;if(u*u+w*w<D2*.995)return false}return true};
  const GATE=HOLES.map((h,i)=>i%3===1?[0,h.y>0?W+.12:-W-.12]:[h.x>0?L-.16:.16-L,h.y>0?W-.16:.16-W]);
  /** The straight pots from [c]: each ball that may be hit, each hole it can go to, and how easy that is. */
  function pots(on,c,can){const o=[];for(const i of can){const b=on[i];if(!b)continue;for(let h=0;h<6;h++){const g=GATE[h],x=g[0]-b[0],y=g[1]-b[1],d=root(x*x+y*y)||.01,X=x/d,Y=y/d;if(h%3===1&&Math.abs(Y)<.5)continue;const gx=b[0]-X*2*R,gy=b[1]-Y*2*R,cx=gx-c[0],cy=gy-c[1],e=root(cx*cx+cy*cy);if(e<.02)continue;const cut=(cx*X+cy*Y)/e;if(cut<.2||Math.abs(gx)>L-R*.9||Math.abs(gy)>W-R*.9)continue;if(!clear(on,b[0],b[1],g[0],g[1],[0,i])||!clear(on,c[0],c[1],gx,gy,[0,i]))continue;
      o.push({i,h,d:[cx/e,cy/e],e,l:d,cut,ease:cut*cut*(h%3===1?Math.abs(Y):1)/(1+(e*.5+d*.9)/9)})}}return o.sort((a,b)=>b.ease-a.ease)}
  const MISS=[.021,.0075,.0028],copy=S=>({...S,on:S.on.map(p=>p&&p.slice())});
  /** What a table is worth to player [j] right after the strike that made it. */
  function worth(S,j,o){if(S.phase==='end')return S.win===j?1000:-1000;const me=S.turn===j,c=S.on[0],can=aims(S,S.turn);let v=(left(S,1-j)-left(S,j))*6;if(o.foul)return v-70;if(S.hand)return v-60;const l=pots(S.on,c,can),e=l.length?l[0].ease+(l[1]?l[1].ease*.3:0):0;return v+(me?34+e*30:-e*42)}
  /** A strike for the one whose turn it is. [lv] 0..2. */
  function choose(S,lv=1,r=Math.random){const j=S.turn,bell=()=>(r()+r()+r()+r()-2),slip=q=>{const a=bell()*MISS[lv]*1.35,x=q.d[0]-q.d[1]*a,y=q.d[1]+q.d[0]*a,n=root(x*x+y*y);return{...q,d:[x/n,y/n],f:Math.max(.05,Math.min(1,q.f*(1+bell()*[.09,.05,.03][lv])))}};
    if(S.brk){const y=(r()-.5)*1.6,x=HEAD,a=FOOT-x,n=root(a*a+y*y);return slip({p:[x,y],d:[a/n,-y/n],f:[.8,.95,1][lv],s:[0,.05]})}
    const can=aims(S,j),l=[];let at=[S.on[0]];
    if(S.hand){at=[];for(const i of can){const b=S.on[i];for(let h=0;h<6;h++){const g=GATE[h],x=g[0]-b[0],y=g[1]-b[1],d=root(x*x+y*y)||.01;for(const far of[1.6,3]){const p=[b[0]-x/d*(2*R+far),b[1]-y/d*(2*R+far)];if(free(S,p[0],p[1]))at.push(p)}}}at=at.map(p=>({p,e:(pots(S.on,p,can)[0]||{ease:0}).ease})).sort((a,b)=>b.e-a.e).slice(0,lv?5:2).map(q=>q.p);if(!at.length)at=[S.on[0]]}
    for(const c of at)for(const q of pots(S.on,c,can).slice(0,S.hand?2:lv?5:3)){const base=Math.sqrt((q.l/q.cut+q.e*.55+2.5)/88);for(const[k,s]of lv===0?[[1.25,[0,0]]]:lv===1?[[1.05,[0,0]],[1.4,[0,.3]]]:[[1,[0,0]],[1.2,[0,-.55]],[1.3,[0,.6]],[1.6,[0,0]],[1.25,[.5,0]],[1.25,[-.5,0]]])l.push({...(S.hand?{p:c}:{}),d:q.d,f:Math.min(1,base*k),s,bonus:q.ease*9})}
    const test=q=>{const C=copy(S);let o;try{o=shoot(C,j,q)}catch(e){return-1e4}return worth(C,j,o)+(q.bonus||0)};let best=null;const look=q=>{const v=test(q);if(!best||v>best.v)best={q,v}};l.forEach(look);
    if(!best||best.v<0){const c=at[0],N=lv===0?26:lv===1?60:110,turn0=r()*6.283;for(let k=0;k<N;k++){const a=turn0+k/N*6.283;look({...(S.hand?{p:c}:{}),d:[Math.cos(a),Math.sin(a)],f:.28+.4*r(),s:[0,0]})}if(best.v<-50)for(let k=0;k<N;k++){const a=r()*6.283;look({...(S.hand?{p:c}:{}),d:[Math.cos(a),Math.sin(a)],f:.3+.5*r(),s:[0,0]});if(best.v>-40)break}}
    const {bonus,...q}=best.q;void bonus;const z=slip(q);if(z.p&&!free(S,...z.p))delete z.p;return z}
  /** What the aim shows: where the cue ball meets something first, and where that ball goes. */
  function sight(S,c,d){let t=1e9,hit=-1;for(let i=1;i<16;i++){const p=S.on[i];if(!p)continue;const x=p[0]-c[0],y=p[1]-c[1],k=x*d[0]+y*d[1],q=x*x+y*y-k*k;if(k<=0||q>=D2)continue;const z=k-root(D2-q);if(z<t){t=z;hit=i}}
    const wall=(a,b,l)=>b>0?(l-R-a)/b:b<0?(R-l-a)/b:1e9,w=Math.min(wall(c[0],d[0],L),wall(c[1],d[1],W));if(w<t){t=Math.max(0,w);hit=-1}const g=[c[0]+d[0]*t,c[1]+d[1]*t];if(hit<0)return{g,hit};const p=S.on[hit],x=p[0]-g[0],y=p[1]-g[1],n=root(x*x+y*y),o=[x/n,y/n],k=d[0]*o[0]+d[1]*o[1];return{g,hit,o,k,c:[d[0]-o[0]*k,d[1]-o[1]*k]}}
  return{L,W,R,CN,SN,HOLES,EDGE,HEAD,FOOT,make,rack,run,strike,ball,shoot,choose,aims,group,kindOf,left,free,pots,sight,spot}})();
