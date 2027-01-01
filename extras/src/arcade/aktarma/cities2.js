'use strict';
/* Interchange: the cities after Istanbul. The shores are drawn by hand, loosely after the real ones; each city has ONE rule of its own.
   rule: gulf (no bridge over the water, boats early), hill (slow slopes, cable car), snow, bike (bicycles first, with bridges of their own), grid (no slanted streets), rush (twice as many people in the middle of the week).
   need: [the city before, how many must have arrived there]. gift: what is new in which week. own: what one starts with. */
{/** A strip of water along a line, as wide as said. */
const band=(l,w)=>{const a=[],b=[];l.forEach((p,i)=>{const q=l[Math.max(0,i-1)],r=l[Math.min(l.length-1,i+1)],d=Math.hypot(r[0]-q[0],r[1]-q[1])||1,nx=-(r[1]-q[1])/d*w/2,ny=(r[0]-q[0])/d*w/2;a.push([p[0]+nx,p[1]+ny]);b.unshift([p[0]-nx,p[1]-ny])});return a.concat(b)},
 pond=(x,y,a,b)=>[...Array(8)].map((_,i)=>[x+Math.cos(i*.785)*a,y+Math.sin(i*.785)*b]),W=28,H=18,to=[.2,.2,27.8,17.4];
Object.assign(CITY,{
izm:{n:['Izmir','İzmir'],nm:'IZMIR',w:W,h:H,to,from:[14.2,9.6,22.4,15.8],need:['ist',100],rule:'gulf',
  r:['No bridge fits over this gulf. Boats come in the second week, two lines of them.','Bu körfeze köprü sığmaz. Vapurlar ikinci haftada iki hatla gelir.'],
  water:[[[-6,2],[-2,3.4],[2,5],[5,5.9],[8.5,5.6],[12,6],[15,5.5],[18.2,6],[20.4,7.2],[20,8.8],[17.6,9.3],[14.6,9.5],[12.3,10.6],[9.8,11.4],[6.8,10.9],[3.6,11.5],[0,11],[-6,12]]],
  isle:[],wood:[[[-6,-6],[30,-6],[34,1],[25,1.6],[19,.7],[12,1.5],[6,.8],[0,1.3],[-6,0]],[[-6,15.5],[1,15],[6,16.2],[10,15.9],[13,17.5],[13,24],[-6,24]],[[24.6,4.5],[27,5],[30,8],[26.4,8.3],[24.4,6.5]]],
  names:[['Karşıyaka',10.5,3.6],['Çiğli',3.6,3],['Bayraklı',18.8,3.9],['Alsancak',15.8,10.9],['Konak',13.2,13.2],['Bornova',24.2,10.4],['Buca',20.4,14.6],['Balçova',4.6,13.4]],seas:[['Gulf of Izmir','İzmir Körfezi',8.6,8.4,0]],
  own:{road:24},gift:{2:{fline:2,pier:5,boat:3},3:{bline:1,halt:4,bus:2},4:{station:4,line:2,train:2,cross:1},5:{tline:1,tstop:5,tcar:2},6:{bike:18},7:{mline:1,mstop:3,mcar:2},8:{rline:1,rstop:3,rcar:1}}},
ank:{n:['Ankara','Ankara'],nm:'ANKARA',w:W,h:H,to,from:[9.8,6.2,18,12.4],need:['izm',100],rule:'hill',
  r:['Cars crawl on the slopes. The metro goes under them, the cable car over them.','Arabalar yokuşta sürünür. Metro altından, teleferik üstünden geçer.'],
  water:[],isle:[],hill:[[[17.3,2],[20.5,1.2],[22.8,2.9],[22.3,6],[19.9,7.6],[17.9,5.8]],[[18.8,10.2],[21.6,9.4],[24.6,10.9],[24.2,14.2],[20.9,14.9],[18.9,13]],[[4.2,9.4],[7,8.9],[9,10.7],[8.5,13.7],[5.4,14.8],[3.6,12.4]],[[6.3,1.8],[9.6,1.5],[10.5,3.4],[8.5,5.2],[5.8,4.3]],[[11.9,13.7],[14.8,13.2],[16.9,14.9],[15.6,17],[12.4,16.7]]],
  wood:[[[-6,-6],[3,-6],[2.5,1],[1.3,4.6],[-6,5]],[[.3,14.5],[2.5,15.7],[4.8,18.5],[3,24],[-6,24],[-6,15]],[[26,-6],[34,-6],[34,5],[27,4.6]],[[11.5,8.7],[12.9,8.5],[13.1,9.8],[11.9,10.2]]],
  names:[['Kızılay',13.4,11.2],['Ulus',14.4,7],['Çankaya',17.2,13.1],['Keçiören',13.2,3],['Mamak',24.8,8.4],['Yenimahalle',6,7.2],['Etimesgut',2.6,10.4],['Batıkent',3.6,6]],seas:[],
  own:{road:26},gift:{2:{station:4,line:2,train:2},3:{cline:1,cstop:3,cabin:3},4:{bline:1,halt:4,bus:2},5:{way:1,light:2},6:{mline:1,mstop:3,mcar:2},7:{rline:1,rstop:3,rcar:1},8:{bike:18},9:{tline:1,tstop:5,tcar:2}}},
erz:{n:['Erzurum','Erzurum'],nm:'ERZURUM',w:W,h:H,to,from:[9.8,5.2,18,11.4],need:['ank',100],rule:'snow',
  r:['Snow falls in the middle of every week: streets go at half speed, rails do not mind.','Her hafta ortası kar yağar: sokaklar yarı hızda, raylar etkilenmez.'],
  water:[band([[-6,2.6],[0,2.2],[5,3],[9,2.1],[14,2.5],[19,1.7],[24,2.6],[34,2]],1.15)],isle:[],
  wood:[[[-6,15.3],[2,15.5],[6,14.4],[10,15.4],[14,14.3],[19,15.3],[24,14.5],[34,15.6],[34,24],[-6,24]],[[23.4,5],[25.6,4.7],[26.3,6.6],[24.3,7.4]],[[2.4,9.4],[4.2,9],[4.7,10.6],[3,11.2]]],
  names:[['Yakutiye',14,6.6],['Palandöken',14.6,12.5],['Aziziye',5.2,6.8],['Dadaşkent',6.4,12.1],['Ilıca',2.2,4.9],['Köşk',21.6,9.8],['Kazım Karabekir',20.8,5]],seas:[['Karasu','Karasu',17.2,2.1,-.09]],
  own:{road:26},gift:{2:{tline:1,tstop:5,tcar:2,cross:1},3:{station:4,line:2,train:2},4:{bline:1,halt:4,bus:2},5:{way:1,light:2,cross:1},6:{cline:1,cstop:3,cabin:3},7:{rline:1,rstop:3,rcar:1},8:{mline:1,mstop:3,mcar:2}}},
ams:{n:['Amsterdam','Amsterdam'],nm:'AMSTERDAM',w:W,h:H,to,from:[8.6,5.6,19,11.4],need:['erz',100],rule:'bike',
  r:['Bicycles from the first day, with light bridges of their own. Motorways are not wanted here.','Bisiklet ilk günden var, köprüsü de kendinden. Otoyol istenmez.'],
  water:[[[-6,-6],[34,-6],[34,3.4],[28,2.9],[23,3.8],[18,3.1],[13,3.7],[8,3],[3,3.7],[-6,3.2]],band([[9.2,4.7],[8.8,7.8],[10.2,10.6],[13.6,12],[17,10.9],[18.7,8],[18.4,4.8]],1.25),band([[4.5,4.8],[4,9],[6,13.2],[10.5,15.7],[16,15.6],[21,13.4],[23.3,9.2],[23,5]],1.25)],isle:[],
  wood:[[[.6,12.4],[2.9,12.2],[4.2,14.4],[3.2,16.6],[1,16]],[[24.6,11.5],[26.6,11.2],[27.2,13.8],[25,14.4]],[[7,-6],[7,.6],[13,1.2],[18,.4],[20,-6]]].slice(0,2),
  names:[['Centrum',13.8,7.5],['Jordaan',6.3,8],['De Pijp',13.6,13.9],['Oost',20.9,8],['West',1.9,7.9],['Zuid',9,17],['Watergraafsmeer',24.6,16.3]],seas:[['The IJ','IJ',13.7,1.5,0]],
  own:{road:20,bike:30,cross:1},gift:{2:{tline:1,tstop:5,tcar:2,cross:1},3:{station:4,line:2,train:2,cross:2},4:{fline:1,pier:4,boat:2},5:{bike:22,light:2},6:{bline:1,halt:4,bus:2},7:{rline:1,rstop:3,rcar:1,cross:1},8:{mline:1,mstop:3,mcar:2}}},
nyc:{n:['New York','New York'],nm:'NEW YORK',w:W,h:H,to,from:[9.6,5.2,16.8,12],need:['ams',100],rule:'grid',
  r:['Streets run straight, never slanted. Traffic lights from the first day, and the metro early.','Sokaklar düz gider, çapraz olmaz. Trafik ışıkları ilk günden, metro erkenden.'],
  water:[[[6.2,-6],[6.9,0],[6.6,4],[6.1,8],[6.3,12],[4.6,14.6],[4.9,17],[3,24],[21,24],[18,18.6],[17.2,16],[18.5,13.2],[19.6,9.8],[19.2,6],[21.4,3.8],[24.5,3.2],[28,2.2],[34,2.5],[34,.3],[27.5,.2],[22.5,1.3],[19.1,2.3],[17.6,4],[17.5,7],[17.7,9.6],[16.4,12.4],[14,14.6],[11.3,14.7],[9,12.6],[8.6,8],[8.9,4],[9.1,0],[8.4,-6]]],
  isle:[[7.7,16.4,.42,.3],[10.3,16.9,.55,.36]],wood:[[[12,2.3],[14.2,2.3],[14.2,6.4],[12,6.4]],[[22.6,13.4],[25,13.1],[25.5,15.6],[23,16]],[[-6,-6],[1.8,-6],[1.4,2.2],[-6,3]]],
  names:[['Manhattan',13,8.7],['Harlem',13.6,1.2],['Queens',23.4,7.4],['Brooklyn',21.5,12.3],['New Jersey',3.2,7.8],['Hoboken',3.9,11.4],['The Bronx',23,-.4]].slice(0,6),seas:[['Hudson','Hudson',7.7,5.2,-1.55],['East River','East River',18.5,8,1.5]],
  own:{road:26,light:3},gift:{2:{station:5,line:2,train:3,cross:2},3:{bline:1,halt:4,bus:2},4:{light:4,cross:1},5:{fline:1,pier:4,boat:2},6:{way:1,bike:18},7:{rline:1,rstop:3,rcar:1},8:{mline:1,mstop:3,mcar:2},9:{cline:1,cstop:3,cabin:3}}},
tok:{n:['Tokyo','Tokyo'],nm:'TOKYO',w:W,h:H,to,from:[8.4,5.2,16.6,11.4],need:['nyc',100],rule:'rush',
  r:['A rush hour in the middle of every week: three times as many people at once. Trains are longer.','Her hafta ortası iş çıkışı: bir anda üç kat insan. Trenler daha uzun.'],
  water:[[[34,11.4],[27,11.8],[23.6,11.1],[21,11.9],[18.9,11],[18.4,8.2],[19.4,5.4],[18.6,2.6],[19.6,-6],[21,-6],[20.1,2.4],[20.9,5.4],[19.9,8],[20.4,9.9],[17.9,12],[17.2,14],[15.3,15.3],[14.5,17.6],[14,24],[34,24]]].map(l=>[[34,12],[27.5,11.7],[24,11.2],[21.4,11.4],[19.9,10],[20,8],[21,5.4],[20.2,2.4],[21,-6],[19.6,-6],[18.7,2.6],[19.5,5.4],[18.5,8.1],[18.5,10.7],[17.3,12.6],[16.7,14.6],[15,15.6],[14.3,18],[14,24],[34,24]]),
  isle:[[20.3,14,.8,.45],[22.5,13.3,.6,.4]],wood:[pond(13.9,8.3,1.2,1.1),[[4.6,9.4],[6.6,9.2],[6.9,11],[4.9,11.3]],[[-6,-6],[2,-6],[1.5,4],[.4,9],[-6,10]]],
  names:[['Shinjuku',7.7,7.4],['Shibuya',8.3,13],['Ueno',15.6,4.6],['Ginza',15.4,11.7],['Ikebukuro',9.6,3.1],['Asakusa',23.4,5.2],['Shinagawa',11.6,16],['Koto',23.6,9.1]],seas:[['Tokyo Bay','Tokyo Körfezi',22.6,15.9,0]],
  own:{road:24,line:1,station:3,train:1},gift:{2:{station:4,line:1,train:2,cross:2},3:{rline:1,rstop:3,rcar:1},4:{bline:1,halt:4,bus:2},5:{bike:18,light:2},6:{tline:1,tstop:5,tcar:2},7:{way:1,cross:1},8:{fline:1,pier:4,boat:2},9:{mline:1,mstop:3,mcar:2}}}});
for(const k in CITY){CITY[k].show=CITY[k].show||CITY.ist.show;CITY[k].hill=CITY[k].hill||[]}}
Object.assign(ABC,{Z:['M0 0H2L0 4H2',2],D:['M0 0V4H1.200L2 3.2V.8L1.200 0Z',2],W:['M0 0V4L1.200 2.8L2.4 4V0',2.4],Y:['M0 0V1L1 2L2 1V0M1 2V4',2],O:['M.8 0H1.200L2 .8V3.2L1.200 4H.8L0 3.2V.8Z',2],' ':['M0 0',.3]});Object.assign(STOPS,{Z:[[2,0],[0,4]],Y:[[1,4]],W:[[0,0]]});
