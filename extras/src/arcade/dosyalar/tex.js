/* Cold Files: every surface is made here when the page opens: paper, wood, cork, card, leather, cloth and film grain,
   and the patterns and the shaky ink line the drawings share. */
(function(){
'use strict';
let seed=7;const rnd=()=>(seed=(seed*16807)%2147483647)/2147483647,any=(a,b)=>a+rnd()*(b-a);
function tile(n,paint){const c=document.createElement('canvas');c.width=c.height=n;const x=c.getContext('2d');
  // each mark is drawn nine times round, so the tile joins itself without a seam
  const wrap=f=>{for(const dx of[-n,0,n])for(const dy of[-n,0,n]){x.save();x.translate(dx,dy);f(x);x.restore()}};paint(x,wrap,n);return c.toDataURL('image/png')}
function speck(x,n,count,colors,r0,r1){for(let i=0;i<count;i++){x.fillStyle=colors[i%colors.length];x.fillRect(rnd()*n,rnd()*n,any(r0,r1),any(r0,r1))}}
function blot(x,wrap,n,count,color,r0,r1){for(let i=0;i<count;i++){const a=rnd()*n,b=rnd()*n,r=any(r0,r1);wrap(q=>{const g=q.createRadialGradient(a,b,0,a,b,r);g.addColorStop(0,color);g.addColorStop(1,color.replace(/[\d.]+\)$/,'0)'));q.fillStyle=g;q.beginPath();q.arc(a,b,r,0,7);q.fill()})}}
function fibre(x,wrap,n,count,colors,len,w){x.lineCap='round';for(let i=0;i<count;i++){const a=rnd()*n,b=rnd()*n,t=rnd()*6.3,l=any(len*.3,len),m=any(-l/3,l/3),col=colors[i%colors.length];wrap(q=>{q.strokeStyle=col;q.lineWidth=w;q.beginPath();q.moveTo(a,b);q.quadraticCurveTo(a+Math.cos(t)*l/2+m,b+Math.sin(t)*l/2-m,a+Math.cos(t)*l,b+Math.sin(t)*l);q.stroke()})}}
const paper=(base,dark)=>tile(256,(x,w,n)=>{x.fillStyle=base;x.fillRect(0,0,n,n);blot(x,w,n,26,`rgba(${dark},.09)`,12,60);blot(x,w,n,14,'rgba(255,255,250,.22)',10,46);fibre(x,w,n,420,[`rgba(${dark},.16)`,'rgba(255,255,255,.35)',`rgba(${dark},.09)`],11,.7);speck(x,n,1500,[`rgba(${dark},.13)`,'rgba(255,255,255,.3)'],.5,1.4)});
const T={
 paper:paper('#efe6d0','120,92,52'),news:paper('#ddd5c1','80,74,60'),white:paper('#f6f1e4','110,100,80'),yellow:paper('#efdc8e','140,104,30'),green:paper('#c9ddb9','60,100,60'),kraft:paper('#c9a165','92,58,20'),
 wood:tile(384,(x,w,n)=>{x.fillStyle='#4f321e';x.fillRect(0,0,n,n);for(let p=0;p<4;p++){const y=p*96;x.fillStyle=['#553521','#4a2f1c','#5a3a23','#48301d'][p];x.fillRect(0,y,n,96);for(let i=0;i<34;i++){const yy=y+any(3,93),a=any(.06,.24),k=any(1,7),f=any(1,3)|0,ph=rnd()*6;x.strokeStyle=i%3?`rgba(20,8,2,${a})`:`rgba(190,132,80,${a*.7})`;x.lineWidth=any(.6,2.2);x.beginPath();for(let q=0;q<=n;q+=12)x.lineTo(q,yy+Math.sin(q/n*6.283*f+ph)*k);x.stroke()}x.fillStyle='rgba(12,5,0,.55)';x.fillRect(0,y,n,2.5);x.fillStyle='rgba(255,215,170,.12)';x.fillRect(0,y+2.5,n,1.5)}for(let i=0;i<5;i++){const a=rnd()*n,b=(rnd()*4|0)*96+any(20,76);w(q=>{for(let r=9;r>1;r-=2){q.strokeStyle=`rgba(20,8,2,${.5-r/30})`;q.lineWidth=1.2;q.beginPath();q.ellipse(a,b,r*1.9,r*.8,0,0,7);q.stroke()}})}speck(x,n,2600,['rgba(0,0,0,.18)','rgba(255,210,160,.08)'],.5,2)}),
 cork:tile(256,(x,w,n)=>{x.fillStyle='#a87b4c';x.fillRect(0,0,n,n);blot(x,w,n,30,'rgba(70,40,14,.14)',10,50);for(let i=0;i<2400;i++){const a=rnd()*n,b=rnd()*n,r=any(.6,3.6),c=['#7a5130','#c79a66','#8f633c','#d9b384','#5f3d22','#b98a58'][i%6];x.fillStyle=c;x.globalAlpha=any(.35,.85);x.beginPath();x.ellipse(a,b,r,r*any(.4,.9),rnd()*3,0,7);x.fill()}x.globalAlpha=1}),
 leather:tile(220,(x,w,n)=>{x.fillStyle='#221c18';x.fillRect(0,0,n,n);for(let i=0;i<900;i++){const a=rnd()*n,b=rnd()*n,r=any(2,6);w(q=>{q.strokeStyle='rgba(0,0,0,.5)';q.lineWidth=1.1;q.beginPath();q.arc(a,b,r,any(0,3),any(3.5,6.2));q.stroke();q.strokeStyle='rgba(255,230,200,.055)';q.beginPath();q.arc(a+1,b+1,r,any(0,3),any(3.5,6.2));q.stroke()})}blot(x,w,n,16,'rgba(120,70,40,.10)',20,60)}),
 felt:tile(256,(x,w,n)=>{x.fillStyle='#1e2a2c';x.fillRect(0,0,n,n);fibre(x,w,n,1500,['rgba(150,190,180,.09)','rgba(0,0,0,.22)','rgba(90,130,120,.12)'],9,.8);speck(x,n,900,['rgba(255,255,255,.05)','rgba(0,0,0,.25)'],.6,1.6)}),
 grain:tile(160,(x,w,n)=>{speck(x,n,3800,['rgba(0,0,0,.22)','rgba(255,255,255,.20)','rgba(60,40,20,.18)'],.6,1.5);x.strokeStyle='rgba(255,255,255,.18)';x.lineWidth=.6;for(let i=0;i<4;i++){const a=rnd()*n;x.beginPath();x.moveTo(a,any(0,40));x.lineTo(a+any(-3,3),any(80,160));x.stroke()}}),
 tape:tile(96,(x,w,n)=>{x.fillStyle='rgba(226,208,150,.72)';x.fillRect(0,0,n,n);fibre(x,w,n,160,['rgba(255,255,240,.4)','rgba(150,120,60,.22)'],16,.7)})};
// a hand never draws a straight line: frames are built from shaky strokes
const shaky=(x0,y0,x1,y1,j)=>{let d=`M${x0} ${y0}`;for(let i=1;i<=6;i++)d+=`L${(x0+(x1-x0)*i/6+any(-j,j)).toFixed(1)} ${(y0+(y1-y0)*i/6+any(-j,j)).toFixed(1)}`;return d};
const frame=(ink,w=1.8)=>{const box=o=>shaky(o,o,96-o,o,.9)+shaky(96-o,o,96-o,96-o,.9)+shaky(96-o,96-o,o,96-o,.9)+shaky(o,96-o,o,o,.9);return'url("data:image/svg+xml,'+encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="0 0 96 96" fill="none" stroke="${ink}" stroke-linecap="round"><path stroke-width="${w}" d="${box(3)}"/><path stroke-width="${w*.55}" opacity=".7" d="${box(6.5)}"/></svg>`)+'")'};
const r=document.documentElement.style;
for(const[k,v]of Object.entries(T))r.setProperty('--t-'+k,`url(${v})`);
r.setProperty('--ink-frame',frame('#2a2016'));r.setProperty('--gold-frame',frame('#d9a94a',2));r.setProperty('--red-frame',frame('#f2c9a0',1.6));r.setProperty('--pale-frame',frame('#e8dcc0',1.6));
const hatch=(id,c,a,gap)=>`<pattern id="${id}" width="${gap}" height="${gap}" patternUnits="userSpaceOnUse" patternTransform="rotate(${a})"><path d="M0 0V${gap}" stroke="${c}" stroke-width="1.2"/></pattern>`;
let stipple='';for(let i=0;i<70;i++)stipple+=`<circle cx="${(rnd()*40).toFixed(1)}" cy="${(rnd()*40).toFixed(1)}" r="${any(.3,1).toFixed(1)}" fill="${i%2?'#000':'#fff'}" opacity=".16"/>`;
const defs=document.createElement('div');defs.innerHTML=`<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs>
<filter id="wob" x="-8%" y="-8%" width="116%" height="116%"><feTurbulence type="fractalNoise" baseFrequency=".06" numOctaves="2" seed="4" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="2.600" xChannelSelector="R" yChannelSelector="G"/></filter>
<filter id="wob2" x="-4%" y="-4%" width="108%" height="108%"><feTurbulence type="fractalNoise" baseFrequency=".09" numOctaves="2" seed="9" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="2.200" xChannelSelector="R" yChannelSelector="G"/></filter>
${hatch('hatch','#1c130c',45,5)}${hatch('hatch2','#1c130c',-30,3.5)}${hatch('hatchw','#fff6e0',45,6)}
<pattern id="stip" width="40" height="40" patternUnits="userSpaceOnUse">${stipple}</pattern>
<pattern id="stripe" width="22" height="22" patternUnits="userSpaceOnUse"><rect x="0" width="7" height="22" fill="#fff" opacity=".07"/><path d="M11 6q3 3 0 6q-3-3 0-6" fill="#000" opacity=".12"/></pattern>
<pattern id="brick" width="36" height="18" patternUnits="userSpaceOnUse"><path d="M0 0h36M0 9h36M8 0v9M26 9v9" stroke="#000" stroke-width="1" opacity=".22" fill="none"/></pattern>
<pattern id="plank" width="120" height="14" patternUnits="userSpaceOnUse"><path d="M0 0h120M70 0v14" stroke="#000" stroke-width="1.100" opacity=".28"/><path d="M4 5q30-3 52 1t60-1M10 10q20 2 44-1" stroke="#000" stroke-width=".6" opacity=".2" fill="none"/></pattern>
<linearGradient id="fall" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#000" stop-opacity=".34"/><stop offset=".45" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".3"/></linearGradient>
<radialGradient id="lit" cx=".4" cy=".3" r=".65"><stop offset="0" stop-color="#ffe8b0" stop-opacity=".22"/><stop offset="1" stop-color="#ffe8b0" stop-opacity="0"/></radialGradient>
<radialGradient id="v" r=".75"><stop offset=".55" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#120c06" stop-opacity=".62"/></radialGradient></defs></svg>`;
document.body.prepend(defs);
})();
