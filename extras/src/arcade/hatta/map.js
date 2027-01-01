/* Stay on the Line: the city. Streets, houses, water and the real hospitals, police and fire stations come from the same map data Pulse Maps reads (OpenStreetMap, OpenMapTiles tiles of OpenFreeMap),
   always from its deepest level, 14. A city is fetched once and kept; Helsinki's middle lies in the game (helsinki.js) and needs no connection.
   raw {box:[x0,y0,x1,y1], roads:[{c,f,n,p}], names:[{n,c,p}], rail:[p], build:[{h,r:[ring..]}], green:[[ring..]], water:[[ring..]], shore:[p], st:[{k,n,x,y}]}, all in metres, y down.
   c: 0 motorway 1 primary 2 secondary 3 tertiary 4 street 5 service 6 pedestrian 7 path; f: 1 one way, 2 tunnel, 4 bridge. */
const City=(()=>{
  const LIST=[
    {id:'kadikoy',t:['Istanbul','İstanbul'],s:['Kadıköy','Kadıköy'],lon:29.0285,lat:40.9875},
    {id:'beyoglu',t:['Istanbul','İstanbul'],s:['Beyoğlu','Beyoğlu'],lon:28.9795,lat:41.0345},
    {id:'kizilay',t:['Ankara','Ankara'],s:['Kızılay','Kızılay'],lon:32.8541,lat:39.9208},
    {id:'konak',t:['Izmir','İzmir'],s:['Konak','Konak'],lon:27.1395,lat:38.4215},
    {id:'helsinki',t:['Helsinki','Helsinki'],s:['Centre','Merkez'],own:1}];
  const SOURCE='https://tiles.openfreemap.org/planet',Z=14,STORE='hatta-map-1';
  /* ---- the tile's own writing (Mapbox vector tile) ---- */
  function read(buf,want){const b=new Uint8Array(buf),td=new TextDecoder();let i=0;const out={};
    const vi=()=>{let r=0,s=1,c;do{c=b[i++];r+=(c&127)*s;s*=128}while(c>127);return r},skip=w=>{if(w===0)vi();else if(w===1)i+=8;else if(w===2){const n=vi();i+=n}else i+=4};
    const value=end=>{let v=null;while(i<end){const k=vi(),f=k>>3;if(f===1){const n=vi();v=td.decode(b.subarray(i,i+n));i+=n}else if(f===2){v=new DataView(b.buffer,b.byteOffset+i,4).getFloat32(0,true);i+=4}else if(f===3){v=new DataView(b.buffer,b.byteOffset+i,8).getFloat64(0,true);i+=8}else if(f===6){const u=vi();v=u%2?-(u+1)/2:u/2}else if(f===4||f===5)v=vi();else if(f===7)v=!!vi();else skip(k&7)}return v};
    while(i<b.length){const k=vi();if(k>>3!==3){skip(k&7);continue}const end=vi()+i,at=i;let name='';while(i<end){const q=vi();if(q>>3===1){const n=vi();name=td.decode(b.subarray(i,i+n));i+=n;break}skip(q&7)}
      if(!want[name]){i=end;continue}i=at;const keys=[],vals=[],fs=[];let ext=4096;
      while(i<end){const q=vi(),f=q>>3;if(f===2){const n=vi();fs.push([i,i+n]);i+=n}else if(f===3){const n=vi();keys.push(td.decode(b.subarray(i,i+n)));i+=n}else if(f===4){const n=vi();vals.push(value(i+n))}else if(f===5)ext=vi();else skip(q&7)}
      const L=out[name]=[];for(const[a,z]of fs){i=a;let type=0,g=null;const tg={};while(i<z){const q=vi(),f=q>>3;if(f===2){const e=vi()+i;while(i<e){const kk=vi(),vv=vi();tg[keys[kk]]=vals[vv]}}else if(f===3)type=vi();else if(f===4){const e=vi()+i;g=[];let x=0,y=0,cur=null;while(i<e){const c=vi(),n=c>>3;if((c&7)===7)continue;for(let j=0;j<n;j++){const dx=vi(),dy=vi();x+=dx%2?-(dx+1)/2:dx/2;y+=dy%2?-(dy+1)/2:dy/2;if((c&7)===1)g.push(cur=[x,y]);else cur.push(x,y)}}}else skip(q&7)}
        if(g)L.push({type,tg,g,ext})}i=end}return out}
  const CLS={motorway:0,trunk:0,primary:1,secondary:2,tertiary:3,minor:4,busway:4,service:5,track:7,path:7},WANT={transportation:1,transportation_name:1,building:1,water:1,landcover:1,landuse:1,park:1,poi:1};
  /** A line cut at the tile's own edge, so that two tiles meet and do not overlap. */
  function cut(p,e){const o=[];let c=null;for(let i=2;i<p.length;i+=2){let x0=p[i-2],y0=p[i-1],x1=p[i],y1=p[i+1],a=0,b=1;const dx=x1-x0,dy=y1-y0;let ok=1;for(const[q,r]of[[-dx,x0],[dx,e-x0],[-dy,y0],[dy,e-y0]]){if(q===0){if(r<0)ok=0}else{const t=r/q;if(q<0){if(t>a)a=t}else if(t<b)b=t}}if(!ok||a>b){c=null;continue}const ax=x0+a*dx,ay=y0+a*dy,bx=x0+b*dx,by=y0+b*dy;if(!c||a>0)o.push(c=[ax,ay]);c.push(bx,by);if(b<1)c=null}return o.filter(l=>l.length>3)}
  function join(raw,L,ox,oy,M){const put=(p,e)=>{const o=new Array(p.length);for(let i=0;i<p.length;i+=2){o[i]=ox+p[i]/e*M;o[i+1]=oy+p[i+1]/e*M}return o},fl=t=>(t.oneway===1?1:0)|(t.brunnel==='tunnel'?2:t.brunnel==='bridge'?4:0);
    for(const f of L.transportation||[]){const c=f.tg.class;if(f.type!==2||/construction/.test(c))continue;if(c==='rail'||c==='transit'){if(f.tg.brunnel!=='tunnel')for(const g of f.g)for(const q of cut(g,f.ext))raw.rail.push(put(q,f.ext));continue}
      let k=CLS[c];if(k===undefined)continue;if(k===7&&f.tg.subclass==='pedestrian')k=6;if(k===7&&f.tg.brunnel==='tunnel')continue;for(const g of f.g)for(const q of cut(g,f.ext))raw.roads.push({c:k,f:fl(f.tg),p:put(q,f.ext)})}
    for(const f of L.transportation_name||[]){const k=CLS[f.tg.class],n=f.tg.name;if(f.type===2&&n&&k<7)for(const g of f.g)for(const q of cut(g,f.ext))raw.names.push({n,c:k,p:put(q,f.ext)})}
    const rings=(l,o,h)=>{for(const f of l||[])if(f.type===3)o.push(h?{h:f.tg.render_height||6,r:f.g.map(g=>put(g,f.ext))}:f.g.map(g=>put(g,f.ext)))};
    rings((L.building||[]).filter(f=>!f.tg.hide_3d),raw.build,1);const wet=(L.water||[]).filter(f=>f.type===3&&f.tg.brunnel!=='tunnel');rings(wet,raw.water);/* the shore itself, without the edges the tile was cut at */for(const f of wet)for(const g of f.g)for(const q of cut([...g,g[0],g[1]],f.ext))raw.shore.push(put(q,f.ext));rings((L.landcover||[]).filter(f=>/grass|wood/.test(f.tg.class)),raw.green);rings((L.landuse||[]).filter(f=>/cemetery|pitch|park/.test(f.tg.class)),raw.green);rings(L.park,raw.green);
    for(const f of L.poi||[]){if(f.type!==1)continue;const c=f.tg.class,s=f.tg.subclass,k=c==='hospital'||s==='hospital'?'m':c==='police'||s==='police'?'p':c==='fire_station'||s==='fire_station'?'f':'';if(k)for(const g of f.g){const[x,y]=put(g,f.ext);if(g[0]>=0&&g[1]>=0&&g[0]<f.ext&&g[1]<f.ext)raw.st.push({k,n:f.tg.name||'',x,y})}}}
  const empty=()=>({box:[0,0,0,0],roads:[],names:[],rail:[],build:[],green:[],water:[],shore:[],st:[]});
  /* ---- a city from the net, nine tiles round its middle ---- */
  async function keep(){try{return await caches.open(STORE)}catch(e){return null}}
  async function get(u,box){if(box){const r=await box.match(u);if(r)return r.arrayBuffer()}const r=await fetch(u,{credentials:'omit',referrerPolicy:'no-referrer'});if(!r.ok)throw Error(r.status);const b=await r.arrayBuffer();if(box)try{await box.put(u,new Response(b.slice(0)))}catch(e){}return b}
  async function plain(b){const u=new Uint8Array(b);if(u[0]===31&&u[1]===139&&window.DecompressionStream)return new Response(new Blob([b]).stream().pipeThrough(new DecompressionStream('gzip'))).arrayBuffer();return b}
  async function load(id,step){const c=LIST.find(q=>q.id===id);if(c.own)return build(own(HELSINKI),c);
    const box=await keep(),n=2**Z,fx=(c.lon+180)/360*n,la=c.lat*Math.PI/180,fy=(1-Math.asinh(Math.tan(la))/Math.PI)/2*n,M=40075016.686*Math.cos(la)/n,X=Math.floor(fx),Y=Math.floor(fy),key='https://hatta.local/'+id;let tpl='';
    if(box){const r=await box.match(key);if(r)tpl=await r.text()}
    if(!tpl){const j=await(await fetch(SOURCE,{credentials:'omit',referrerPolicy:'no-referrer'})).json();tpl=j.tiles[0]}
    if(!/^https:\/\/tiles\.openfreemap\.org\//.test(tpl))throw Error('address');
    const raw=empty();let got=0;const jobs=[];for(let dy=-1;dy<2;dy++)for(let dx=-1;dx<2;dx++)jobs.push([dx,dy]);
    const all=await Promise.all(jobs.map(async([dx,dy])=>{const b=await get(tpl.replace('{z}',Z).replace('{x}',X+dx).replace('{y}',Y+dy),box);step&&step(++got/9);return b}));
    for(let i=0;i<9;i++){const[dx,dy]=jobs[i],b=await plain(all[i]);if(b.byteLength)join(raw,read(b,WANT),(X+dx-fx)*M,(Y+dy-fy)*M,M)}
    raw.box=[(X-1-fx)*M,(Y-1-fy)*M,(X+2-fx)*M,(Y+2-fy)*M];if(raw.roads.length<50)throw Error('empty');
    if(box)try{await box.put(key,new Response(tpl))}catch(e){}
    return build(raw,c)}
  /** Which cities are on the phone already. */
  async function kept(){const b=await keep(),o={helsinki:1};if(b)for(const c of LIST)if(!c.own&&await b.match('https://hatta.local/'+c.id))o[c.id]=1;return o}
  /** The city that lies in the game: small numbers, each point told from the one before. */
  function own(d){const q=d.q,un=a=>{const o=[a[0]/q,a[1]/q];let x=a[0],y=a[1];for(let i=2;i<a.length;i+=2){x+=a[i];y+=a[i+1];o.push(x/q,y/q)}return o},r=empty();r.box=d.box.map(v=>v/q);
    for(const[c,f,n,p]of d.roads){const l={c,f,p:un(p)};r.roads.push(l);if(n>=0)r.names.push({n:d.names[n],c,p:l.p})}r.rail=d.rail.map(un);r.build=d.build.map(([h,...g])=>({h,r:g.map(un)}));r.green=d.green.map(g=>g.map(un));r.water=d.water.map(g=>g.map(un));for(const g of r.water)for(const p of g)r.shore.push([...p,p[0],p[1]]);return r}

  /* ---- streets that can be driven ---- */
  const SP=[1.3,1.15,1.05,1,.84,.55,.34];
  function graph(raw){const S=[],C=36,grid=new Map(),key=(a,b)=>a*65536+b;
    raw.roads.forEach((r,ri)=>{if(r.c>6)return;for(let i=2;i<r.p.length;i+=2){const a=r.p[i-2],b=r.p[i-1],c=r.p[i],d=r.p[i+1];if(Math.abs(a-c)+Math.abs(b-d)<.05)continue;const s={r:ri,a,b,c,d,t:[],e:(i===2?1:0)|(i===r.p.length-2?2:0)},n=S.push(s)-1;for(let x=Math.floor((Math.min(a,c)-1.3)/C);x<=Math.floor((Math.max(a,c)+1.3)/C);x++)for(let y=Math.floor((Math.min(b,d)-1.3)/C);y<=Math.floor((Math.max(b,d)+1.3)/C);y++){const k=key(x+32768,y+32768);let g=grid.get(k);if(!g)grid.set(k,g=[]);g.push(n)}}});
    /* where streets cross, and where one ends on another, both are cut */
    const done=new Set();for(const g of grid.values())for(let i=0;i<g.length;i++)for(let j=i+1;j<g.length;j++){const A=S[g[i]],B=S[g[j]];if(A.r===B.r&&Math.abs(g[i]-g[j])<2)continue;const id=g[i]*1e6+g[j];if(done.has(id))continue;done.add(id);
      for(const[P,Q]of[[A,B],[B,A]])for(const[e,x,y]of[[1,P.a,P.b],[2,P.c,P.d]])if(P.e&e){const dx=Q.c-Q.a,dy=Q.d-Q.b,l=dx*dx+dy*dy,t=((x-Q.a)*dx+(y-Q.b)*dy)/l;if(t>0&&t<1&&Math.hypot(Q.a+t*dx-x,Q.b+t*dy-y)<1.25)Q.t.push(t)}
      if((raw.roads[A.r].f&6)!==(raw.roads[B.r].f&6))continue;const rx=A.c-A.a,ry=A.d-A.b,sx=B.c-B.a,sy=B.d-B.b,D=rx*sy-ry*sx;if(Math.abs(D)<1e-9)continue;const t=((B.a-A.a)*sy-(B.b-A.b)*sx)/D,u=((B.a-A.a)*ry-(B.b-A.b)*rx)/D;if(t>=0&&t<=1&&u>=0&&u<=1){A.t.push(t);B.t.push(u)}}
    const X=[],Y=[],at=new Map(),node=(x,y)=>{const a=Math.round(x/1.3),b=Math.round(y/1.3);for(let i=-1;i<2;i++)for(let j=-1;j<2;j++){const n=at.get(key(a+i+32768,b+j+32768));if(n!==undefined&&Math.hypot(X[n]-x,Y[n]-y)<1.3)return n}X.push(x);Y.push(y);at.set(key(a+32768,b+32768),X.length-1);return X.length-1};
    const E=[];for(const s of S){const r=raw.roads[s.r];s.t.sort((a,b)=>a-b);let p=node(s.a,s.b);for(const t of[...s.t,1]){const q=t===1?node(s.c,s.d):node(s.a+t*(s.c-s.a),s.b+t*(s.d-s.b));if(q!==p){const w=Math.hypot(X[p]-X[q],Y[p]-Y[q])/SP[r.c];if(!(r.f&2))open[p]=open[q]=1;E.push([p,q,w,r.c],[q,p,r.f&1?w*2.6:w,r.c]);p=q}}}
    const n=X.length,open=new Uint8Array(n),H=new Int32Array(n+1);for(const e of E)H[e[0]+1]++;for(let i=0;i<n;i++)H[i+1]+=H[i];const to=new Int32Array(E.length),w=new Float32Array(E.length),cl=new Uint8Array(E.length),fill=H.slice();for(const e of E){const k=fill[e[0]]++;to[k]=e[1];w[k]=e[2];cl[k]=e[3]}
    /* only the largest piece that hangs together is the city */
    const comp=new Int32Array(n).fill(-1);let best=-1,size=0,k=0;for(let i=0;i<n;i++)if(comp[i]<0){const q=[i];comp[i]=k;for(let j=0;j<q.length;j++)for(let e=H[q[j]];e<H[q[j]+1];e++)if(comp[to[e]]<0){comp[to[e]]=k;q.push(to[e])}if(q.length>size){size=q.length;best=k}k++}
    const nb=new Map();const G={X,Y,H,to,w,cl,n,size,open,ok:i=>comp[i]===best};const NC=60;for(let i=0;i<n;i++)if(comp[i]===best){const kk=key(Math.floor(X[i]/NC)+32768,Math.floor(Y[i]/NC)+32768);let g=nb.get(kk);if(!g)nb.set(kk,g=[]);g.push(i)}
    /** The street corner nearest to a place; [c] the smallest street that will do. */
    G.near=(x,y,c=6)=>{let b=-1,d=1e9;const a=Math.floor(x/NC)+32768,z=Math.floor(y/NC)+32768;for(let r=0;r<40;r++){for(let i=-r;i<=r;i++)for(let j=-r;j<=r;j++)if(Math.max(Math.abs(i),Math.abs(j))===r)for(const q of nb.get(key(a+i,z+j))||[]){const e=Math.hypot(X[q]-x,Y[q]-y);if(e<d){let ok=c>5;if(!ok)for(let t=H[q];t<H[q+1];t++)if(cl[t]<=c)ok=true;if(ok){d=e;b=q}}}if(b>=0&&d<r*NC)break}return b};
    /* the quickest way: A* on a heap */
    const cost=new Float32Array(n),from=new Int32Array(n),mark=new Int32Array(n),hp=[],hv=[];let run=0;
    const push=(i,v)=>{let k=hp.length;hp.push(i);hv.push(v);while(k){const p=k-1>>1;if(hv[p]<=v)break;hp[k]=hp[p];hv[k]=hv[p];k=p}hp[k]=i;hv[k]=v},pop=()=>{const r=hp[0],i=hp.pop(),v=hv.pop(),n=hp.length;if(n){let k=0;for(;;){let c=2*k+1;if(c>=n)break;if(c+1<n&&hv[c+1]<hv[c])c++;if(hv[c]>=v)break;hp[k]=hp[c];hv[k]=hv[c];k=c}hp[k]=i;hv[k]=v}return r};
    G.way=(a,b)=>{if(a===b)return[a];run+=2;hp.length=hv.length=0;const h=i=>Math.hypot(X[i]-X[b],Y[i]-Y[b])/1.3;cost[a]=0;mark[a]=run;from[a]=-1;push(a,h(a));while(hp.length){const i=pop();if(i===b)break;if(mark[i]===run+1)continue;mark[i]=run+1;for(let e=H[i];e<H[i+1];e++){const j=to[e];if(mark[j]===run+1)continue;const c=cost[i]+w[e];if(mark[j]!==run||c<cost[j]){cost[j]=c;mark[j]=run;from[j]=i;push(j,c+h(j))}}}if(mark[b]<run)return null;const o=[];for(let i=b;i>=0;i=from[i])o.push(i);return o.reverse()};
    G.pace=(a,b)=>{let m=1e9;for(let e=H[a];e<H[a+1];e++)if(to[e]===b)m=Math.min(m,w[e]);return m};
    return G}

  /* ---- what is drawn, laid in squares so that only what is in sight is drawn ---- */
  function build(raw,c){const g=graph(raw),B=raw.box,Q=Math.max(260,(B[2]-B[0])/14),cells=new Map(),cell=(x,y)=>{const k=Math.floor((x-B[0])/Q)+','+Math.floor((y-B[1])/Q);let q=cells.get(k);if(!q)cells.set(k,q={x0:1e9,y0:1e9,x1:-1e9,y1:-1e9,low:null,tall:null,road:[],tun:null,rail:null});return q};
    const line=(P,p)=>{P.moveTo(p[0],p[1]);for(let i=2;i<p.length;i+=2)P.lineTo(p[i],p[i+1])},ring=(P,p)=>{line(P,p);P.closePath()},grow=(q,p)=>{for(let i=0;i<p.length;i+=2){q.x0=Math.min(q.x0,p[i]);q.x1=Math.max(q.x1,p[i]);q.y0=Math.min(q.y0,p[i+1]);q.y1=Math.max(q.y1,p[i+1])}};
    for(const b of raw.build){const r=b.r[0];if(r.length<6)continue;const q=cell(r[0],r[1]),k=b.h>21?'tall':'low';grow(q,r);const P=q[k]||(q[k]=new Path2D());for(const a of b.r)ring(P,a)}
    for(const r of raw.roads){const i=(r.p.length>>2)*2,q=cell(r.p[i],r.p[i+1]);grow(q,r.p);if(r.f&2){line(q.tun||(q.tun=new Path2D()),r.p);continue}line(q.road[r.c]||(q.road[r.c]=new Path2D()),r.p)}
    for(const p of raw.rail){const i=(p.length>>2)*2,q=cell(p[i],p[i+1]);grow(q,p);line(q.rail||(q.rail=new Path2D()),p)}
    const shore=new Path2D();for(const p of raw.shore)line(shore,p);const area=l=>{const P=new Path2D();for(const a of l)for(const r of a)if(r.length>5)ring(P,r);return P};
    /* names: one or a few for each street, on its straightest piece */
    const by=new Map();for(const s of raw.names){let l=by.get(s.n);if(!l)by.set(s.n,l=[]);let best=null,run=0,st=0;const p=s.p;for(let i=2;i<p.length;i+=2){const a=Math.atan2(p[i+1]-p[i-1],p[i]-p[i-2]);if(i>2&&Math.abs(Math.sin(a-Math.atan2(p[st+3]-p[st+1],p[st+2]-p[st])))>.22)st=i-2;run=Math.hypot(p[i]-p[st],p[i+1]-p[st+1]);if(!best||run>best.l)best={l:run,x:(p[i]+p[st])/2,y:(p[i+1]+p[st+1])/2,a:Math.atan2(p[i+1]-p[st+1],p[i]-p[st]),c:s.c,n:s.n}}if(best)l.push(best)}
    const labels=[];for(const l of by.values()){l.sort((a,b)=>b.l-a.l);const o=[];for(const a of l)if(o.length<3&&o.every(q=>Math.hypot(q.x-a.x,q.y-a.y)>420))o.push(a);labels.push(...o)}for(const a of labels){if(Math.cos(a.a)<0)a.a+=Math.PI}labels.sort((a,b)=>a.c-b.c||b.l-a.l);
    const In=(x,y,m=60)=>x>B[0]+m&&x<B[2]-m&&y>B[1]+m&&y<B[3]-m;
    /* places to call from: points along named streets that can be reached */
    const places=[];for(const s of raw.names){if(s.c>5)continue;const p=s.p,i=(p.length>>2)*2;if(!In(p[i],p[i+1],(B[2]-B[0])*.07))continue;const k=g.near(p[i],p[i+1]);if(k>=0&&g.open[k]&&Math.hypot(g.X[k]-p[i],g.Y[k]-p[i+1])<25)places.push({n:s.n,k,x:g.X[k],y:g.Y[k]})}
    return{id:c.id,c,raw,g,box:B,cells:[...cells.values()],green:area(raw.green),water:area(raw.water),shore,/* tiles overlap a little at their edges, and there a hole runs the other way round */rule:c.own?'evenodd':'nonzero',labels,places,In,own:!!c.own,w:B[2]-B[0],h:B[3]-B[1],stations:stations(raw,g,B,In)}}
  /** The real hospitals, police and fire stations; where the map knows none, a post of the game's own on a good street. */
  function stations(raw,g,B,In){const o=[],cx=(B[0]+B[2])/2,cy=(B[1]+B[3])/2,W=B[2]-B[0],H=B[3]-B[1],D=Math.hypot(W,H);
    const own={m:[['North ambulance post','Kuzey ambulans istasyonu',.3,.2],['South ambulance post','Güney ambulans istasyonu',.62,.78],['Hospital','Hastane',.66,.44]],p:[['Police station','Polis merkezi',.34,.6],['Police post','Polis noktası',.7,.26]],f:[['Fire station','İtfaiye istasyonu',.5,.52]]},need={m:3,p:2,f:1};
    for(const k of['m','p','f']){let l=raw.st.filter(s=>s.k===k&&In(s.x,s.y,120)).sort((a,b)=>(b.n?1:0)-(a.n?1:0)||Math.hypot(a.x-cx,a.y-cy)-Math.hypot(b.x-cx,b.y-cy)),p=[];
      for(const s of l)if(p.length<need[k]+1&&p.every(q=>Math.hypot(q.x-s.x,q.y-s.y)>D*.1)){const n=g.near(s.x,s.y,5);if(n>=0&&Math.hypot(g.X[n]-s.x,g.Y[n]-s.y)<260)p.push({k,n:[s.n,s.n],x:s.x,y:s.y,node:n,real:!!s.n,hosp:k==='m'})}
      for(const[e,t,u,v]of own[k]){if(p.length>=need[k])break;const n=g.near(B[0]+u*W,B[1]+v*H,4);if(n>=0)p.push({k,n:[e,t],x:g.X[n],y:g.Y[n],node:n,hosp:e==='Hospital'})}
      for(const s of p)if(!s.n[0])s.n=k==='m'?['Hospital','Hastane']:k==='p'?['Police station','Polis merkezi']:['Fire station','İtfaiye'];o.push(...p)}
    return o}
  return{LIST,load,kept,read,join,build,empty,own}})();
if(typeof module!=='undefined')module.exports=City;
