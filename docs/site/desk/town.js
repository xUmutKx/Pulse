/* The town in the Maps window: an island that is nowhere. Streets, blocks, parks, trams and places all come out of this file, from one seed, so it is the same for everybody. Nothing is asked from a map server. */
(function(){
'use strict';
var seed=20;function rnd(){seed=(seed*1103515245+12345)&0x7fffffff;return seed/0x7fffffff}
var NX=13,NY=9,W=2600,H=1700,CX=W/2,CY=H/2,N=[],E=[],B=[],GREEN=[],id=function(i,j){return j*NX+i};
/* how far the coast is from the middle, by direction: two bays and a cape */
function coast(a){return 1+.075*Math.sin(a*3+.6)+.05*Math.sin(a*5+2)-.16*Math.exp(-Math.pow(Math.atan2(Math.sin(a-1.25),Math.cos(a-1.25))/.24,2))+.13*Math.exp(-Math.pow(Math.atan2(Math.sin(a+2.6),Math.cos(a+2.6))/.17,2))}
function shore(k){var p=[],i,a;for(i=0;i<140;i++){a=i/140*Math.PI*2;p.push([CX+Math.cos(a)*1130*coast(a)*k,CY+Math.sin(a)*690*coast(a)*k])}return p}
function inside(x,y,k){var dx=(x-CX)/1130,dy=(y-CY)/690;return Math.hypot(dx,dy)<coast(Math.atan2(dy,dx))*k}
/* the river, from the hill in the north to the bay */
var RIVER=[];for(var t=0;t<=30;t++){var q=t/30;RIVER.push([1130+q*430+Math.sin(q*7)*90,330+q*1210])}
function nearRiver(x,y,d){return RIVER.some(function(p,i){var n=RIVER[i+1];if(!n)return false;var vx=n[0]-p[0],vy=n[1]-p[1],u=Math.max(0,Math.min(1,((x-p[0])*vx+(y-p[1])*vy)/(vx*vx+vy*vy)));return Math.hypot(x-p[0]-u*vx,y-p[1]-u*vy)<d})}
var i,j;for(j=0;j<NY;j++)for(i=0;i<NX;i++){var x=210+i*182+(j%2)*26+(rnd()-.5)*66+Math.sin(j*.9)*46,y=190+j*166+(rnd()-.5)*46+Math.sin(i*.62)*52;N.push({x:x,y:y,on:inside(x,y,.9),e:[]})}
/* streets: every third one is wide; some small ones are left out, so that not every block is a square */
function link(a,b,k,s){if(!N[a].on||!N[b].on)return;var d=Math.hypot(N[a].x-N[b].x,N[a].y-N[b].y),e={a:a,b:b,k:k,s:s,d:d};E.push(e);N[a].e.push([b,d*(k?.8:1),e]);N[b].e.push([a,d*(k?.8:1),e])}
for(j=0;j<NY;j++)for(i=0;i<NX;i++){if(i<NX-1&&(j%3===1||rnd()>.1))link(id(i,j),id(i+1,j),j%3===1?1:0,j);if(j<NY-1&&(i%4===2||rnd()>.1))link(id(i,j),id(i,j+1),i%4===2?1:0,NY+i)}
/* blocks: houses along the four sides, a park here and there */
var PARK={};[[5,3],[6,3],[2,5],[9,2],[10,5],[7,6]].forEach(function(p){PARK[p]=1});
function mixq(q,u,v){var a=q[0],b=q[1],c=q[2],d=q[3];return[(a.x*(1-u)+b.x*u)*(1-v)+(d.x*(1-u)+c.x*u)*v,(a.y*(1-u)+b.y*u)*(1-v)+(d.y*(1-u)+c.y*u)*v]}
for(j=0;j<NY-1;j++)for(i=0;i<NX-1;i++){var Q=[N[id(i,j)],N[id(i+1,j)],N[id(i+1,j+1)],N[id(i,j+1)]];if(!Q.every(function(n){return n.on}))continue;
 if(PARK[[i,j]]){GREEN.push([[.07,.08],[.93,.08],[.93,.92],[.07,.92]].map(function(p){return mixq(Q,p[0],p[1])}));continue}
 var cu=2+(rnd()*3|0),cv=2+(rnd()*2|0),u,v;for(v=0;v<cv;v++)for(u=0;u<cu;u++){if(rnd()<.09)continue;var gu=.028,gv=.034,u0=.1+u*.8/cu+gu*rnd(),v0=.12+v*.76/cv+gv*rnd(),u1=.1+(u+1)*.8/cu-gu,v1=.12+(v+1)*.76/cv-gv,m=mixq(Q,(u0+u1)/2,(v0+v1)/2);if(nearRiver(m[0],m[1],62))continue;var pts=[[u0,v0],[u1,v0],[u1,v1],[u0,v1]];if(rnd()<.22)pts=[[u0,v0],[u1,v0],[u1,v0+(v1-v0)*.5],[u0+(u1-u0)*.5,v0+(v1-v0)*.5],[u0+(u1-u0)*.5,v1],[u0,v1]];B.push({p:pts.map(function(p){return mixq(Q,p[0],p[1])}),h:5+rnd()*rnd()*26})}}
/* the shortest way along the streets */
function way(a,b){var D={},P={},O=[a],done={};D[a]=0;while(O.length){O.sort(function(x,y){return D[x]-D[y]});var c=O.shift();if(c===b)break;if(done[c])continue;done[c]=1;N[c].e.forEach(function(e){var d=D[c]+e[1];if(D[e[0]]===undefined||d<D[e[0]]){D[e[0]]=d;P[e[0]]=c;O.push(e[0])}})}if(D[b]===undefined)return null;var r=[b];while(r[0]!==a)r.unshift(P[r[0]]);return r}
function near(x,y){var r=-1,m=1e9;N.forEach(function(n,i){if(n.on&&n.e.length){var d=Math.hypot(n.x-x,n.y-y);if(d<m){m=d;r=i}}});return r}
/* trams */
function line(c,n,stops){var path=[],at=[],k;stops=stops.map(function(i){return N[i].on&&N[i].e.length?i:near(N[i].x,N[i].y)});for(k=0;k<stops.length-1;k++){var s=way(stops[k],stops[k+1])||[];path=path.concat(k?s.slice(1):s)}var len=[0];for(k=1;k<path.length;k++)len.push(len[k-1]+Math.hypot(N[path[k]].x-N[path[k-1]].x,N[path[k]].y-N[path[k-1]].y));path.forEach(function(p,k){if(k%2===0||k===path.length-1)at.push([p,len[k]])});return{c:c,n:n,path:path,len:len,total:len[len.length-1],stops:at}}
var LINES=[line('#d8452e','T1',[id(1,4),id(6,4),id(11,4)]),line('#1f7ae0','T2',[id(6,1),id(6,4),id(8,7)]),line('#1c9a5b','T3',[id(2,2),id(4,6),id(9,6)])];
/* where a tram is: it goes to the end and comes back, 60 units a second of the town's own clock */
function tram(l,k,t){var L2=l.total*2,s=((t*34+k*L2/3)%L2+L2)%L2,back=s>l.total;if(back)s=L2-s;return{s:s,back:back,p:spot(l,s)}}
function spot(l,s){for(var k=1;k<l.len.length;k++)if(s<=l.len[k]||k===l.len.length-1){var u=(s-l.len[k-1])/(l.len[k]-l.len[k-1]||1),a=N[l.path[k-1]],b=N[l.path[k]];return[a.x+(b.x-a.x)*u,a.y+(b.y-a.y)*u,Math.atan2(b.y-a.y,b.x-a.x)]}}
/* seconds until the next tram gets to a stop */
function wait(l,at,t){var best=1e9,L2=l.total*2;for(var k=0;k<3;k++){var s=((t*34+k*L2/3)%L2+L2)%L2;[at,L2-at].forEach(function(g){var d=((g-s)%L2+L2)%L2;if(d<best)best=d})}return best/34}
var PL=[['gar','Central station','Merkez gar','flag',6,4,'Trams T1 and T2','T1 ve T2 tramvayı','#3a6fd8'],['fener','Lighthouse','Deniz feneri','light',11,4,'Sea view','Deniz manzarası','#e0772c'],['cars','Old market','Eski çarşı','package',4,4,'Fruit, tea, tools','Meyve, çay, nalbur','#c2417a'],['kit','Library','Kütüphane','book',7,2,'Open until nine','Dokuza kadar açık','#7a52c7'],['park','Plane tree park','Çınar parkı','heart',6,3,'Park','Park','#2e9a4e'],['liman','Harbour','Liman','globe',8,7,'Boats at the hour','Vapur saat başı','#1b8aa8'],['muz','Museum of clocks','Saat müzesi','clock',3,2,'All of them tick','Hepsi çalışıyor','#a86a1e'],['firin','Corner bakery','Köşe fırını','star',5,5,'Warm bread','Sıcak ekmek','#d08a16'],['sin','Summer cinema','Yazlık sinema','video',9,5,'Two films a night','Gecede iki film','#b03a3a'],['tepe','Kite hill','Uçurtma tepesi','up',9,1,'The wind is good here','Burada rüzgâr iyi','#2e9a4e'],['hav','Swimming pool','Yüzme havuzu','bolt',2,6,'25 metres','25 metre','#1b8aa8'],['saz','Music school','Müzik okulu','music',8,3,'Listen at the window','Pencereden dinle','#7a52c7']].map(function(p){var n=near(N[id(p[4],p[5])].x,N[id(p[4],p[5])].y);return{id:p[0],n:[p[1],p[2]],g:p[3],at:n,x:N[n].x+34,y:N[n].y-34,k:[p[6],p[7]],c:p[8]}});
var ST=['Shore St|Kıyı Sokağı','Linden Ave|Ihlamur Caddesi','Swallow St|Kırlangıç Sokağı','Copper St|Bakırcılar Sokağı','Lantern Ave|Fener Caddesi','Thyme St|Kekik Sokağı','Rope St|Halatçılar Sokağı','Harbour Ave|Liman Caddesi','South St|Güney Sokağı','West St|Batı Sokağı','Fig St|İncir Sokağı','Station Ave|Gar Caddesi','Poplar St|Kavak Sokağı','Walnut St|Ceviz Sokağı','Baker St|Fırıncı Sokağı','River Ave|Nehir Caddesi','Clock St|Saatçi Sokağı','Sail St|Yelken Sokağı','Quince St|Ayva Sokağı','Hill Ave|Tepe Caddesi','Pebble St|Çakıl Sokağı','Cape St|Burun Sokağı'].map(function(s){return s.split('|')});
/* the harbour and the lighthouse stand at the water */
[['liman',0,1],['fener',1,0]].forEach(function(q){var p=PL.filter(function(x){return x.id===q[0]})[0],n=N[p.at];p.x=n.x;p.y=n.y;while(inside(p.x+q[1]*8,p.y+q[2]*8,.985)){p.x+=q[1]*8;p.y+=q[2]*8}});
window.TOWN={W:W,H:H,N:N,E:E,B:B,GREEN:GREEN,RIVER:RIVER,LINES:LINES,PL:PL,ST:ST,shore:shore,way:way,near:near,tram:tram,wait:wait,inside:inside};
})();
