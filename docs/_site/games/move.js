/* The page's movement: the start-up (a heartbeat drawn in red that opens into the page), the dust in the light, and a cover that opens into its game. */
(function(){
var H=document.documentElement,quiet=matchMedia('(prefers-reduced-motion:reduce)').matches,D=function(){return Math.min(devicePixelRatio||1,2)};
function dot(r){var c=document.createElement('canvas');c.width=c.height=64;var x=c.getContext('2d'),g=x.createRadialGradient(32,32,0,32,32,32);g.addColorStop(0,r+'1)');g.addColorStop(.25,r+'.5)');g.addColorStop(1,r+'0)');x.fillStyle=g;x.fillRect(0,0,64,64);return c}
var W=dot('rgba(255,236,230,'),R=dot('rgba(255,50,50,');
/* ---- start-up */
var B=document.getElementById('boot');if(B){try{sessionStorage.setItem('pulse-boot','1')}catch(e){}
 var c=B.firstChild,x=c.getContext('2d'),t0=performance.now(),over=false,P=[],w,h,k;for(var i=0;i<130;i++)P.push({a:Math.random()*6.283,d:.1+Math.random(),v:.25+Math.random(),s:1+Math.random()*3.4,q:Math.random(),r:Math.random()<.45});
 var beat=function(u){var a=[[.36,0],[.4,.1],[.43,-.08],[.47,.0],[.5,-1],[.54,.62],[.58,0],[.63,-.16],[.69,0]];if(u<=a[0][0]||u>=a[8][0])return 0;for(var i=0;i<8;i++)if(u<a[i+1][0]){var f=(u-a[i][0])/(a[i+1][0]-a[i][0]);return a[i][1]+(a[i+1][1]-a[i][1])*f}return 0};
 var end=function(){if(over)return;over=true;H.className='';B.className='off';setTimeout(function(){B.remove()},700)};B.onclick=end;addEventListener('keydown',end,{once:true});
 var run=function(now){if(!B.isConnected)return;var t=(now-t0)/1000;k=D();if(c.width!==innerWidth*k|0)c.width=innerWidth*k|0;if(c.height!==innerHeight*k|0)c.height=innerHeight*k|0;w=c.width;h=c.height;
  x.globalCompositeOperation='source-over';x.fillStyle='#000';x.fillRect(0,0,w,h);x.globalCompositeOperation='lighter';
  var m=Math.min(w,h),o=Math.max(0,t-1.35),burst=o>0?1-Math.pow(1-Math.min(1,o/1.1),3):0,glow=Math.min(1,t/.9)*(1-Math.max(0,o-.45));
  x.globalAlpha=Math.max(0,.34*glow+.26*Math.max(0,1-Math.abs(o-.12)*5)*(o>0?1:0));var z=m*(1.1+burst*2.4);x.drawImage(R,w/2-z/2,h/2-z/2,z,z);
  P.forEach(function(p){var d=m*(.07+p.d*.5*(.5+.5*Math.min(1,t/1.4))+burst*p.v*1.5),a=p.a+t*.16*p.v,s=p.s*k*(3+burst*4);x.globalAlpha=Math.max(0,Math.min(1,t*1.4-p.q)*(1-Math.max(0,o-.2)*1.3)*(.35+.65*p.q));x.drawImage(p.r?R:W,w/2+Math.cos(a)*d*1.5-s,h/2+Math.sin(a)*d*.8-s,s*2,s*2)});
  /* the line runs in, then flies apart to both sides */
  var L=Math.min(w*.82,760*k),A=Math.min(m*.2,120*k),q=Math.min(1,Math.max(0,(t-.3)/1)),e=q*q*(3-2*q);
  [[14,.12],[6,.3],[2.4,1]].forEach(function(b){x.globalAlpha=b[1]*Math.max(0,1-o*2.2);x.lineWidth=b[0]*k;x.lineJoin=x.lineCap='round';x.strokeStyle=b[0]<3?'#ffd9d5':'#ff2b33';x.beginPath();for(var i=0;i<=160;i++){var u=i/160;if(u>e)break;var s=1+burst*2.2,X=w/2+(u-.5)*L*s,Y=h/2+beat(u)*A*(1+burst*.8);i?x.lineTo(X,Y):x.moveTo(X,Y)}x.stroke()});
  if(e>0&&e<1){var X=w/2+(e-.5)*L,Y=h/2+beat(e)*A,s=30*k;x.globalAlpha=1;x.drawImage(W,X-s,Y-s,s*2,s*2)}
  if(t>1.75)end();requestAnimationFrame(run)};requestAnimationFrame(run)}
/* ---- dust in the light behind the chosen game */
var C=document.getElementById('dust');if(C&&!quiet){var y=C.getContext('2d'),M=[],last=0;for(var j=0;j<26;j++)M.push({x:Math.random(),y:Math.random(),s:1+Math.random()*2.6,v:.004+Math.random()*.012,f:Math.random()*6.3,r:Math.random()<.4});
 var fall=function(n){requestAnimationFrame(fall);if(n-last<33||document.hidden||scrollY>innerHeight)return;var dt=Math.min(.1,(n-last)/1000);last=n;var k=D(),b=C.clientWidth*k|0,g=C.clientHeight*k|0;if(C.width!==b)C.width=b;if(C.height!==g)C.height=g;y.clearRect(0,0,b,g);y.globalCompositeOperation='lighter';
  M.forEach(function(p){p.y-=p.v*dt*3;p.x+=Math.sin(n/2600+p.f)*.0004;if(p.y<-.03){p.y=1.03;p.x=Math.random()}var s=p.s*k*3;y.globalAlpha=.16+.3*(.5+.5*Math.sin(n/900+p.f));y.drawImage(p.r?R:W,p.x*b-s,p.y*g-s,s*2,s*2)})};requestAnimationFrame(fall)}
/* ---- the cover opens into the game */
function openTo(a,el){var r=el.getBoundingClientRect(),i=el.querySelector('img'),O=document.createElement('div'),d=document.createElement('div');O.id='open';d.style.cssText='left:'+r.left+'px;top:'+r.top+'px;width:'+r.width+'px;height:'+r.height+'px;background-color:'+(getComputedStyle(el).backgroundColor||'#000');if(i&&i.currentSrc)d.style.backgroundImage='url("'+i.currentSrc+'")';O.appendChild(d);O.appendChild(document.createElement('i'));document.body.appendChild(O);d.offsetWidth;d.style.left=d.style.top='0';d.style.width='100%';d.style.height='100%';d.style.borderRadius='0';setTimeout(function(){location.href=a},900)}
addEventListener('click',function(e){var a=e.target.closest&&e.target.closest('a');if(!a||quiet||e.defaultPrevented||e.ctrlKey||e.metaKey||e.shiftKey||e.button||document.getElementById('open'))return;var el=a.querySelector('.cv');if(a.id==='play')el=document.querySelector('.swiper-slide.on .cv');if(!el)return;var r=el.getBoundingClientRect();e.preventDefault();openTo(a.href,el)});
addEventListener('pageshow',function(){var o=document.getElementById('open');if(o)o.remove()});
})();
