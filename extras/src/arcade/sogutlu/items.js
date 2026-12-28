'use strict';
/* Item pictures 18x18, plants in the field, animals and the creatures of the mine */
const GR=R('#2a5a34','#3f7f3a','#5fa544','#8cc85a','#bce07e');
const IC={
 root(p,c){p.line(9,7,5,2,GR[1],2).line(9,7,9,1,GR[2],2).line(10,7,14,2,GR[1],2);p.set(4,1,GR[3]).set(9,0,GR[3]).set(14,1,GR[3]);p.poly([[4,7],[14,7],[13,12],[9.5,17],[5,12]],c[2]);p.ball(9,9,5,4,c);p.poly([[6,12],[12,12],[9.5,17]],c[1]).hl(6,10,3,c[4]).hl(8,13,3,c[0])},
 potato(p,c){p.ball(9,10,7,5,c,{n:.1});p.set(6,9,c[0]).set(11,8,c[0]).set(9,12,c[0]).set(13,11,c[0])},
 leek(p,c){p.line(5,16,12,3,c[3],3).line(6,16,13,3,c[2]);p.line(12,5,9,0,GR[1],2).line(13,5,15,0,GR[2],2).line(12,6,16,4,GR[1],2);p.set(4,16,c[4]).set(5,17,'#d8c8a0')},
 bulb(p,c){p.ball(9,11,5.5,5,c);p.poly([[7,7],[11,7],[9.6,1],[8.6,1]],c[3]);p.vl(9,7,8,c[1]).vl(6,9,5,c[2]).vl(12,9,5,c[1]);p.hl(7,16,4,'#b8a078')},
 leafy(p,c){for(const q of[[5,9,3.6,5,1],[13,9,3.6,5,0],[9,6,4,5,2],[7,12,3.6,4,2],[11,12,3.6,4,1]]){p.ball(q[0],q[1],q[2],q[3],c,{hi:.7+q[4]*.15,n:.2,s:q[0]});p.line(q[0],q[1]+3,q[0],q[1]-3,c[4])}},
 cabbage(p,c){p.ball(9,9,7,7,c);for(const a of[-1.9,-1,-.2,3.4,2.4])p.line(9,14,9+Math.cos(a)*6,9+Math.sin(a)*6,c[4]);p.line(3,8,6,13,c[1]).line(15,8,12,13,c[1])},
 cauli(p,c){p.ball(9,11,7.5,6,GR,{hi:.8});for(const q of[[6,7],[12,7],[9,5],[9,9]])p.ball(q[0],q[1],3.4,3,c,{n:.2,s:q[0]})},
 flower(p,c){p.vl(9,8,9,GR[1]).line(9,15,5,10,GR[2],2).line(10,16,13,11,GR[1],2);p.poly([[5,2],[7,4],[9,1],[11,4],[13,2],[13,7],[11,10],[7,10],[5,7]],c[2]);p.vl(6,4,4,c[4]).vl(9,3,5,c[3]).vl(12,4,4,c[1])},
 daisy(p,c){p.vl(9,9,8,GR[1]).line(9,15,5,12,GR[2],2);for(let i=0;i<8;i++){const a=i*.785;p.ell(9+Math.cos(a)*4,6+Math.sin(a)*4,1.8,1.8,c[i<4?2:i<6?4:3])}p.ell(9,6,2,2,'#f0b82a').set(8,5,'#fff0a0')},
 drop(p,c){p.line(5,17,8,6,GR[1]).line(8,6,12,5,GR[2]).line(12,17,13,9,GR[1],2);p.poly([[10,6],[15,6],[16,11],[12.5,9.5],[9,11]],c[3]).vl(12,6,4,c[4]).set(11,10,GR[2]).set(14,10,GR[2]);p.poly([[4,8],[7,8],[7.6,12],[3.4,12]],c[2])},
 saffron(p,c){p.vl(9,10,7,'#d8e8c0');for(const q of[[4,4,2],[14,4,1],[9,2,3],[6,6,3],[12,6,2]])p.line(9,11,q[0],q[1],c[q[2]],3);p.line(9,9,7,2,'#e0401a').line(9,9,11,2,'#e0401a').set(9,4,'#f0a02a')},
 pod(p,c){for(const o of[0,5]){p.poly([[2+o,5+o*.6],[4+o,4+o*.6],[12+o*.6,11+o*.4],[12+o*.4,14],[8+o,13]],c[2]);for(let i=0;i<4;i++)p.set(4+o+i*2,6+o*.6+i*1.8,c[4]).set(5+o+i*2,7+o*.6+i*1.8,c[1])}p.line(2,5,1,2,GR[1])},
 straw(p,c){p.poly([[3,6],[15,6],[13,12],[9,17],[5,12]],c[2]);p.ball(8,9,5,5,c);p.poly([[6,12],[12,12],[9,17]],c[1]);for(const q of[[6,8],[10,8],[13,8],[8,11],[11,12],[9,14]])p.set(q[0],q[1],'#ffe08a');p.poly([[3,6],[6,2],[9,4],[12,2],[15,6],[9,7]],GR[2]).vl(9,1,3,GR[1])},
 artichoke(p,c){p.vl(9,13,4,GR[1]).vl(8,13,4,GR[2]);p.ball(9,8,6.4,7,c);for(let j=0;j<4;j++)for(let i=0;i<4-(j%2);i++){const x=4+i*3.4+(j%2)*1.7,y=4+j*3;p.set(x,y,c[4]).set(x+1,y+1,c[1]).set(x-1,y+1,c[1])}p.hl(8,1,3,'#9a6ab0')},
 grain(p,c){for(const q of[[5,1],[9,0],[13,1]]){p.line(9,17,q[0],q[1]+5,c[1]);for(let i=0;i<4;i++){p.set(q[0]-1,q[1]+1+i*2,c[4]).set(q[0]+1,q[1]+2+i*2,c[2]).set(q[0],q[1]+i*2,c[3])}}p.hl(7,12,5,'#a83a34')},
 grainbag(p,c){p.ball(9,11,7,5.5,R('#7a5a3a','#a07a4a','#c89c62','#e4c08a','#f6e0b4'));p.ell(9,6,5.5,2.6,c[1]);const r=rng(3);for(let i=0;i<12;i++){const x=5+r()*8,y=4+r()*3;p.set(x,y,c[3]).set(x+1,y,c[2])}},
 round(p,c){p.ball(9,10,6.6,6.2,c);p.hl(7,4,5,GR[1]).set(6,5,GR[2]).set(12,5,GR[2]).vl(9,1,4,GR[1]).set(6,8,c[4]).rect(5,8,2,2,c[4])},
 cherry(p,c){p.line(5,10,10,1,GR[1]).line(13,11,10,1,GR[1]);p.poly([[10,1],[16,2],[13,5]],GR[2]);p.ball(5,13,3.6,3.6,c);p.ball(13,13,3.6,3.6,c);p.set(4,11,'#ffffff').set(12,11,'#ffffff')},
 olive(p,c){p.line(2,3,15,8,'#7a5a3a');for(const q of[[4,1],[8,3],[12,4]])p.poly([[q[0],q[1]+2],[q[0]+4,q[1]-1],[q[0]+3,q[1]+2]],GR[2]);p.ball(6,11,3,4,c);p.ball(12,13,3,4,c)},
 nut(p,c){p.ball(6,11,5,4.6,c,{ln:.3});p.ball(12,8,4.6,4.4,c,{ln:.3,s:4});p.vl(6,8,6,c[0]).vl(12,5,6,c[0]).hl(4,14,5,c[4])},
 pepper(p,c){p.poly([[5,4],[12,4],[12,9],[8,17],[7,17],[5,10]],c[2]);p.vl(6,5,7,c[4]).vl(7,5,9,c[3]).vl(11,5,5,c[1]);p.hl(5,3,7,GR[1]).line(8,3,11,0,GR[2],2)},
 aubergine(p,c){p.ball(8,12,5,5.4,c);p.poly([[8,8],[11,3],[14,5],[12,12]],c[2]);p.poly([[9,4],[15,1],[16,5],[13,7]],GR[1]).set(15,1,GR[3]).line(5,10,6,13,c[4])},
 long(p,c){for(let i=0;i<14;i++){const x=3+i*.85,y=14-i*.85;p.ball(x,y,2.8,2.8,c)}p.line(4,12,13,3,c[4]).line(6,15,14,7,c[1]);p.rect(14,1,2,3,GR[1])},
 corn(p,c){for(let y=1;y<14;y++){const w=y<3?2:3;for(let x=-w;x<w;x++)p.set(9+x,y,c[(x+y*3)%4===0?1:x<0?3:2])}p.poly([[4,7],[7,9],[8,17],[5,15]],GR[2]).poly([[14,7],[11,9],[10,17],[13,15]],GR[1]).poly([[7,12],[11,12],[9,17]],GR[3])},
 watermelon(p,c){p.ball(9,9,8,7,c);for(let i=0;i<5;i++)for(let y=3;y<16;y++){const x=9+(i-2)*3.4*Math.cos((y-9)/8)+((y>>1)&1);if(p.get(x,y))p.set(x,y,'#1f5a34')}p.set(5,5,c[4]).set(6,4,c[4])},
 melon(p,c){p.ball(9,10,7.4,6.6,c);for(let y=4;y<17;y++)for(let x=2;x<17;x++)if(p.get(x,y)&&((x+y)%4===0||(x-y+20)%5===0))p.set(x,y,mix(p.get(x,y),'#fff4d0',.4));p.line(9,4,11,1,GR[1],2)},
 pumpkin(p,c){p.ball(9,11,8,6,c);p.ball(5,11,3,5.4,c,{hi:.9});p.ball(13,11,3,5.4,c,{hi:.7});p.ball(9,11,3.4,5.8,c);p.rect(8,2,3,4,GR[1]).hl(8,2,3,GR[3])},
 bunch(p,c){p.line(9,5,9,1,'#7a5a3a').poly([[9,3],[15,1],[14,6]],GR[2]);for(const q of[[5,6],[9,6],[13,6],[7,9],[11,9],[9,12],[6,11.5],[9,15]])p.ball(q[0],q[1],2.4,2.3,c)},
 sun(p,c){p.vl(9,11,6,GR[1]).line(9,16,14,12,GR[2],2);for(let i=0;i<14;i++){const a=i*.449;p.line(9,7,9+Math.cos(a)*6.4,7+Math.sin(a)*6.4,c[i%2?2:3],2)}p.ball(9.5,7,3.4,3.4,R('#3a2018','#5a3424','#7a4a2c','#9a6438','#b88048'))},
 okra(p,c){for(const o of[0,6]){p.poly([[3+o,15],[4+o,6],[6+o,3],[8+o,6],[6+o,16]],c[2]);p.vl(5+o,5,9,c[4]).vl(7+o,6,6,c[1]);p.hl(4+o,3,4,GR[1])}},
 cotton(p,c){p.line(9,17,9,11,'#7a5a3a').poly([[4,12],[14,12],[9,16]],'#8a6a44');p.ball(6,8,4,4,c,{n:.2});p.ball(12,8,4,4,c,{n:.2,s:4});p.ball(9,6,4.4,4.4,c,{n:.2,s:7})},
 sprouts(p,c){for(const q of[[5,12],[12,13],[9,6]]){p.ball(q[0],q[1],4,4,c);p.line(q[0]-2,q[1]+2,q[0],q[1]-2,c[4]).line(q[0]+2,q[1]+2,q[0],q[1]-2,c[1])}},
 leaf(p,c){for(const q of[[9,17,3,3],[9,17,9,1],[9,17,15,4]]){const mx=(q[0]+q[2])/2,my=(q[1]+q[3])/2;p.ball(q[2]*.7+mx*.3,q[3]*.7+my*.3+1,3,4,c,{n:.3,s:q[2]});p.line(q[0],q[1],q[2],q[3]+2,c[4])}},
 herb(p,c){for(let k=0;k<4;k++){const x=3+k*4;p.line(9,16,x,3,GR[1]);for(let i=0;i<4;i++)p.rect(lerp(x,9,i*.17)-1,3+i*2.4,2,1,c[2+i%3])}p.hl(6,13,6,'#c8a060')},
 mush(p,c){p.rect(7,9,4,7,'#f0e4c8').vl(10,9,7,'#c8b490').vl(7,9,7,'#fff8e6');p.ball(9,7,7,5,c);p.hl(3,10,12,c[0]);p.set(6,5,c[4]).set(11,6,c[4])},
 berries(p,c){for(const q of[[5,7],[10,6],[13,10],[7,12],[11,14]])p.ball(q[0],q[1],2.8,2.7,c);p.poly([[8,4],[14,1],[13,5]],GR[2]).poly([[7,4],[2,2],[4,6]],GR[1])},
 shell(p,c){p.ball(9,10,7,6,c);for(let i=0;i<5;i++)p.line(9,16,3+i*3,6,c[i<2?4:1])},
 wood(p){for(const q of[[2,9],[4,5]]){p.rect(q[0],q[1],11,5,WOOD[2]).hl(q[0],q[1],11,WOOD[4]).hl(q[0],q[1]+4,11,WOOD[1]);p.ell(q[0]+11,q[1]+2,2,2.4,WOOD[4]).set(q[0]+11,q[1]+2,WOOD[2])}},
 stone(p,c){rockShape(p,9,10,7,5.6,c,4)},
 fibre(p,c){for(let i=0;i<9;i++)p.line(9,16,2+i*1.8,3+Math.abs(i-4)*.8,c[1+i%4]);p.hl(6,11,6,'#c8a060').hl(6,12,6,'#8a6a40')},
 hay(p){p.ball(9,10,7.4,6,THATCH,{ln:.6});p.vl(6,5,11,'#8a4a2a').vl(12,5,11,'#8a4a2a')},
 drop1(p,c){p.poly([[9,1],[14,9],[13,14],[9,16],[5,14],[4,9]],c[2]);p.ball(9,11,5,5,c);p.poly([[9,1],[12,7],[6,7]],c[3]);p.rect(6,9,2,3,c[4])},
 ore(p,c){rockShape(p,9,11,7,5.4,STONE,3);for(const q of[[5,9],[10,7],[12,12],[7,13]])p.rect(q[0],q[1],3,2,c[2]).set(q[0],q[1],c[4]).set(q[0]+2,q[1]+1,c[0])},
 bar(p,c){p.poly([[2,12],[5,6],[16,6],[14,12]],c[3]).poly([[2,12],[14,12],[14,15],[2,15]],c[2]).poly([[14,12],[16,6],[16,9],[14,15]],c[1]).line(5,7,12,7,c[4])},
 gem(p,c){p.poly([[5,3],[13,3],[16,8],[9,16],[2,8]],c[2]).poly([[5,3],[9,3],[6,8],[2,8]],c[4]).poly([[9,3],[13,3],[16,8],[12,8]],c[2]).poly([[6,8],[12,8],[9,16]],c[3]).poly([[12,8],[16,8],[9,16]],c[1]).hl(3,8,12,c[1]).set(6,5,'#ffffff')},
 egg(p,c){p.ball(9,10,5.5,6.8,c);p.set(7,6,'#ffffff')},
 milk(p,c){p.poly([[6,5],[12,5],[14,8],[14,16],[4,16],[4,8]],'#c8dce8').rect(5,9,8,7,c[3]).vl(5,8,8,'#ffffff');p.rect(6,1,6,4,'#c8483e').hl(6,1,6,'#e88a70').rect(6,10,4,3,'#7ab0d0')},
 wool(p,c){for(const q of[[5,9],[10,7],[13,11],[7,13],[10,11]])p.ball(q[0],q[1],3.8,3.6,c,{n:.2,s:q[0]})},
 feather(p,c){p.line(3,16,14,2,'#b8a888');for(let i=0;i<8;i++){const x=6+i*1.1,y=12-i*1.4;p.line(x,y,x-3,y-3,c[3]).line(x,y,x+3,y,c[2]).line(x,y+1,x+2,y+2,c[4])}},
 jar(p,c){p.rect(4,5,10,11,'#a8c8d0').rect(5,7,8,8,c[2]).vl(5,7,8,c[4]).vl(6,7,8,c[3]).vl(12,7,8,c[1]).hl(5,7,8,c[3]);p.rect(3,2,12,3,'#d8a060').hl(3,2,12,'#f0c888').hl(3,4,12,'#a87040');p.rect(7,9,4,4,'#f5ead2')},
 dried(p,c){p.hl(1,3,16,'#c8a060');for(let i=0;i<4;i++){const x=2+i*4;p.vl(x+1,4,2,'#c8a060');p.ball(x+1.4,9+(i%2)*2,2.4,3.6,c,{ln:.5})}},
 cheese(p,c){p.poly([[1,10],[12,4],[17,9],[17,14],[1,14]],c[2]).poly([[1,10],[12,4],[17,9]],c[4]).hl(1,14,16,c[1]);p.ell(6,12,1.4,1.2,c[1]).ell(12,12,1.8,1.4,c[1]).set(11,7,c[2])},
 butter(p,c){p.rect(1,13,16,2,'#c8dce8').hl(1,15,16,'#8aa0b0');p.poly([[4,8],[7,5],[16,5],[14,8]],c[4]).rect(4,8,10,5,c[2]).poly([[14,8],[16,5],[16,10],[14,13]],c[1]).hl(4,8,10,c[3])},
 bottle(p,c){p.rect(7,1,4,3,'#a87850').rect(7,4,4,3,mix(c[3],'#c8dce8',.4));p.poly([[7,6],[11,6],[14,9],[14,17],[4,17],[4,9]],c[2]).vl(5,9,7,c[4]).vl(12,9,7,c[1]).rect(6,10,6,4,'#f5ead2')},
 cloth(p,c){p.rect(2,5,14,10,c[2]).hl(2,5,14,c[4]).hl(2,9,14,c[1]).hl(2,10,14,c[3]).hl(2,14,14,c[0]);for(let x=3;x<16;x+=3)p.set(x,7,'#f2d060').set(x+1,12,'#f2d060')},
 sack(p,c){p.ball(9,11,6.6,6,R('#8a6a44','#b08c5c','#d3b480','#ead3a6','#fbecca'));p.ell(9,5,4,2,c[3]).hl(6,6,6,'#8a4a34');p.rect(6,10,6,4,c[3]).rect(7,11,4,2,c[1])},
 tin(p,c){p.rect(4,4,10,12,c[2]).vl(4,4,12,c[4]).vl(13,4,12,c[1]).rect(3,2,12,3,c[3]).hl(3,4,12,c[1]).rect(6,8,6,5,'#f5ead2').rect(8,9,2,3,c[1])},
 bowl(p,c,d){p.ell(9,8,8,3.6,'#f4ead6').ell(9,8,6.6,2.6,c[2]).ell(8,7.4,4,1.4,c[4]);p.poly([[1,9],[17,9],[13,16],[5,16]],'#7a9ab0').hl(2,10,14,'#a8c4d0').rect(6,15,6,1,'#4f6a80');p.rect(7,6,4,2,d[2]).set(7,6,d[3])},
 bowlw(p,c){IC.bowl(p,c,c)},
 soup(p,c,d){p.ell(9,7,8,3.8,'#f4ead6').ell(9,7,6.6,2.7,c[2]);p.poly([[1,8],[17,8],[13,16],[5,16]],'#c8584a').hl(2,9,14,'#e88a70').hl(4,12,10,'#f5ead2').rect(6,15,6,1,'#8a3430');p.set(6,7,d[3]).set(7,6,d[2]).rect(10,7,2,1,d[2]).set(12,6,d[3]).hl(5,6,3,c[4])},
 plate(p,c,d){p.ell(9,11,8.4,4.6,'#b8c4cc').ell(9,10,8.4,4.6,'#f8f4ea').ell(9,10,6,3,'#dcd8cc');p.ball(7,8,4,3.4,c);p.ball(12,9,2.8,2.4,d);p.ball(9,10,2.6,1.8,c)},
 pan(p,c,d){p.ell(8,10,7.4,5.4,IRON[1]).ell(8,9,7.4,5.2,IRON[2]).ell(8,9.4,6,4,c[2]);p.line(14,7,17,3,WOOD[2],2);p.ell(6,8.6,2,1.5,d[3]).ell(10,10.6,1.8,1.3,d[2]).set(8,7,c[4]).set(11,8,c[4]).set(5,11,c[0])},
 pot(p,c,d){p.rect(3,8,12,8,'#8a4a34').vl(3,8,8,'#c87850').hl(4,15,10,'#5a2f26').rect(1,9,2,3,'#8a4a34').rect(15,9,2,3,'#8a4a34');p.ell(9,8,6.4,2.8,'#5a2f26').ell(9,7.6,5.2,2,c[2]);p.set(6,7,d[3]).rect(9,7,2,1,d[2]).set(12,8,c[4])},
 salad(p,c,d){p.ell(9,8,7,4,d[1]);for(let i=0;i<14;i++)p.rect(4+h2(i,3)*9,4+h2(i,4)*5,2,2,[c[2],c[3],d[2],d[3]][i%4]);p.poly([[1,9],[17,9],[13,16],[5,16]],'#f0e4c8').hl(2,10,14,'#fff8e6').hl(4,12,10,'#5a8aa0').rect(6,15,6,1,'#b8a888')},
 pide(p,c,d){p.poly([[0,9],[5,5],[13,5],[17,9],[13,13],[5,13]],c[2]).poly([[3,9],[6,7],[12,7],[14,9],[12,11],[6,11]],d[2]).line(1,9,5,6,c[4]).line(5,12,13,12,c[1]);p.set(7,8,'#c8482a').set(10,9,'#5a9a40').set(12,9,'#c8482a')},
 wrap(p,c,d){for(let i=0;i<3;i++)p.poly([[2+i,6+i*3],[14+i,4+i*3],[16,8+i*3],[3+i,10+i*3]],c[3-i]);for(const q of[[5,7],[9,7],[12,10],[7,11]])p.rect(q[0],q[1],2,1,d[2])},
 ring(p,c,d){p.ell(9,9,7.6,7,c[1]).ell(8.6,8.6,7,6.4,c[2]).ell(9,9,2.6,2.2,0);for(let y=6;y<13;y++)for(let x=5;x<14;x++)if(Math.hypot((x-9)/2.8,(y-9)/2.4)<1)p.d[y*p.w+x]=0;for(let i=0;i<16;i++){const a=i*.4;p.set(9+Math.cos(a)*5,8.6+Math.sin(a)*4.6,d[i%2?3:2])}},
 pie(p,c,d){p.ell(9,11,8,4.6,'#a0785a').ell(9,9,8,4.8,c[1]).ell(9,8.6,7,4,c[2]);p.line(3,8,13,11,d[3],1).line(5,5,15,9,d[3],1).line(13,6,5,11,d[3],1);p.set(6,7,c[4]).set(9,6,c[4]).hl(2,13,14,'#7a5a44')},
 bun(p,c,d){p.ball(6,10,5,4,c);p.ball(12,11,4.8,4,c);p.set(5,8,d[4]).set(7,9,d[4]).set(11,9,d[4]).set(13,10,d[4])},
 bread(p,c){p.ball(9,10,8,5.4,c,{});for(let i=0;i<3;i++)p.line(5+i*4,6,7+i*4,12,c[4]).line(6+i*4,6,8+i*4,12,c[1])},
 sand(p,c,d){p.poly([[1,11],[3,6],[13,4],[17,8],[15,10]],c[3]).poly([[1,11],[15,9],[16,11],[2,13]],d[2]).poly([[2,13],[16,11],[14,15],[4,16]],c[2]);p.line(3,12,14,11,GR[2]).line(4,12,12,11,GR[3])},
 dolma(p,c,d){p.ball(5,11,4,5,c);p.ball(12,11,4,5,c);p.ell(5,6.5,3,1.6,d[2]).ell(12,6.5,3,1.6,d[2]);p.set(4,6,'#c8482a').set(12,7,'#c8482a');p.hl(1,16,16,'#f4ead6')},
 rolls(p,c){p.ell(9,13,8.4,3.4,'#f4ead6');for(const q of[[3,9],[8,10],[13,9],[5,6],[10,6]])p.ball(q[0]+1,q[1],3.2,2,c,{ln:.2})},
 boat(p,c,d){for(const y of[5,11]){p.ell(9,y+1,8,3.2,c[1]).ell(9,y,8,3,c[2]).ell(9,y,5.6,1.8,d[2]);p.set(6,y,GR[3]).set(10,y-1,d[4]).set(12,y,GR[2]).line(2,y-1,4,y-2,c[4])}},
 fritter(p,c,d){p.ell(9,13,8.4,3.4,'#f4ead6');for(const q of[[5,11],[12,11],[8.5,7]]){p.ball(q[0],q[1],4,2.8,c,{ln:.4});p.set(q[0],q[1],d[2]).set(q[0]-2,q[1],d[3])}},
 balls(p,c,d){p.ell(9,14,8.4,3,'#f4ead6');for(const q of[[4,11],[9,12],[14,11],[6.5,8],[11.5,8],[9,4.6]])p.ball(q[0],q[1],2.7,2.5,c);p.set(6,7,d[3]).set(11,7,d[3]).set(9,4,d[3])},
 glass(p,c){p.poly([[5,2],[13,2],[11.6,9],[13,16],[5,16],[6.4,9]],'#c8dce8').poly([[6,5],[12,5],[11,9],[12,15],[6,15],[7,9]],c[2]).line(6,5,7,9,c[4]).line(11,10,12,14,c[1]).hl(6,5,6,c[3]);p.ell(9,17,6,1.2,'#f4ead6')},
 cup(p,c,d){p.ell(9,15,8,2.4,'#b8c4cc').ell(9,14,8,2.2,'#f8f4ea');p.rect(4,6,9,7,d[3]).vl(4,6,7,'#ffffff').vl(12,6,7,d[1]).ell(8.5,6,4.4,1.6,d[4]).ell(8.5,6,3.4,1,c[2]);p.vl(14,7,4,d[2]).set(13,7,d[2]).set(13,11,d[2]).hl(4,10,9,'#c8483e')},
 cubes(p,c){p.ell(9,14,8.4,3,'#f4ead6');for(const q of[[2,9],[9,9],[5,4]])p.rect(q[0],q[1],6,5,c[2]).hl(q[0],q[1],6,c[4]).vl(q[0]+5,q[1],5,c[1])},
 baklava(p,c,d){p.ell(9,13,8.4,3.6,'#f4ead6');for(const q of[[5,10],[13,10],[9,6]]){p.poly([[q[0]-4,q[1]],[q[0],q[1]-3],[q[0]+4,q[1]],[q[0],q[1]+3]],c[3]);p.poly([[q[0]-4,q[1]],[q[0],q[1]+3],[q[0]+4,q[1]],[q[0]+4,q[1]+2],[q[0],q[1]+5],[q[0]-4,q[1]+2]],c[1]);p.rect(q[0]-1,q[1]-1,2,1,d[2])}},
 cake(p,c,d){p.poly([[1,8],[10,4],[17,8],[8,12]],c[3]).poly([[1,8],[8,12],[8,16],[1,12]],c[2]).poly([[8,12],[17,8],[17,12],[8,16]],c[1]);p.set(8,7,'#ffffff').set(11,8,'#a86a2a').line(2,10,8,13,d[4])},
 skewer(p,c,d){for(const o of[0,6]){p.line(1+o,16,12+o*.8,2,'#c8b490');for(let i=0;i<4;i++)p.ball(3.4+o+i*2.4,13-i*3,2.2,2,i%2?d:c)}},
 rice(p,c,d){p.ell(9,12,8.4,4.4,'#f8f4ea').ball(9,9,6,5,c,{ln:.8});for(let i=0;i<7;i++)p.set(5+h2(i,8)*8,6+h2(i,9)*6,d[2+i%2])},
 fish(p,c){p.ell(8,9,6.6,4,c[2]);for(let y=5;y<14;y++)for(let x=1;x<16;x++)if(p.get(x,y))p.set(x,y,y<7?c[1]:y<9?((x+y)%3?c[2]:c[3]):y<11?c[3]:c[4]);p.poly([[13,9],[17,4],[17,14]],c[1]).poly([[7,5],[11,2],[12,6]],c[1]).poly([[8,13],[11,16],[11,12]],c[1]);p.rect(3,7,2,2,'#ffffff').set(3,8,'#1c1226').line(6,6,6,11,c[0])},
 boot(p,c){p.rect(5,2,6,9,c[2]).rect(5,10,11,5,c[2]).hl(4,15,12,c[0]).vl(5,2,12,c[3]).hl(5,3,6,c[1]).rect(7,6,2,1,'#e8d8b0')},
 paper(p,c){p.poly([[3,2],[14,3],[15,15],[4,16]],c[3]);for(let i=0;i<5;i++)p.hl(6,5+i*2,7,c[0])},
 seeds(p,c){p.rect(3,2,12,14,'#e8d4a4').rect(3,2,12,3,'#c8a060').hl(3,4,12,'#8a6a40').vl(3,5,11,'#f8ecc8').vl(14,5,11,'#c0a878');p.ball(9,10,3.6,3.6,c);p.set(9,6,GR[2]).set(10,5,GR[3])},
 sapling(p){p.vl(9,8,7,WOOD[2]).vl(10,8,7,WOOD[1]);p.ball(9,6,5,4.6,GR,{n:.2});p.ell(9,15,4,2,'#6a4634').ell(9,14.6,3,1,'#8a6040')},
 bomb(p,c){p.ball(8,11,6,5.6,c);p.rect(7,3,4,3,IRON[2]);p.line(9,3,14,1,'#c8a060').set(15,1,'#ffd860').set(15,0,'#e8702a')},
 rope(p){for(const x of[5,12])p.vl(x,1,16,'#c8a060').vl(x+1,1,16,'#8a6a40');for(let i=0;i<5;i++)p.rect(6,2+i*3.3,6,1,WOOD[3])},
 worm(p,c){p.line(3,12,7,8,c[2],2).line(7,8,11,12,c[2],2).line(11,12,15,7,c[2],2).set(15,7,c[4]).set(7,8,c[4]).set(4,11,c[3]);p.set(16,7,'#1c1226')},
 ringi(p,c){p.ell(9,11,6,5.6,c[2]);for(let y=7;y<16;y++)for(let x=4;x<15;x++)if(Math.hypot((x-9)/4,(y-11)/3.6)<1)p.d[y*p.w+x]=0;p.line(4,9,6,7,c[4]);p.poly([[6,5],[9,1],[12,5],[9,7]],'#e03a4e').set(8,3,'#ffc0c8');p.line(12,8,15,5,GR[2]).line(13,9,16,8,GR[3])},
 wing(p,c){p.poly([[1,4],[9,6],[17,3],[15,11],[12,9],[9,14],[6,9],[3,12]],c[2]).line(1,4,9,7,c[4]).line(9,7,17,3,c[1])},
 letter(p,c){p.rect(2,4,14,10,'#f5ead2').line(2,4,9,10,'#b8a078').line(15,4,9,10,'#b8a078').rect(8,8,3,3,'#c8483e')},
 capa(p,c){p.line(3,16,12,4,WOOD[2],2).line(3,15,12,3,WOOD[4]);p.poly([[9,1],[16,5],[17,9],[13,8]],c[2]).line(10,2,16,6,c[4])},
 kova(p,c){p.rect(4,7,8,8,c[2]).vl(4,7,8,c[4]).vl(11,7,8,c[1]).hl(4,7,8,c[3]).line(12,12,16,6,c[2],2).rect(15,4,3,2,c[3]);p.line(4,7,7,2,c[1]).line(7,2,11,3,c[1]).line(11,3,11,7,c[1]);p.set(17,7,'#7ac8e0').set(16,9,'#7ac8e0')},
 balta(p,c){p.line(3,16,13,3,WOOD[2],2).line(3,15,13,2,WOOD[4]);p.poly([[8,2],[13,1],[15,7],[12,10],[10,8],[10,5]],c[2]).line(12,10,15,6,c[4]).line(9,3,13,2,c[3])},
 kazma(p,c){p.line(4,16,11,5,WOOD[2],2).line(4,15,11,4,WOOD[4]);p.line(3,5,8,2,c[2],2).line(8,2,14,4,c[2],2).line(14,4,17,10,c[2],2).line(3,4,8,1,c[4]).line(9,1,14,3,c[4])},
 olta(p){p.line(2,16,14,1,WOOD[2]).line(2,17,14,2,WOOD[4]).line(14,1,16,12,'#e8f0f4');p.ell(5,13,2,2,IRON[3]).set(16,13,'#c8483e').set(16,14,'#ffffff')},
 kilic(p,c){p.line(2,16,6,11,WOOD[2],3);p.poly([[5,10],[12,2],[16,1],[17,5],[13,6],[8,13]],c[2]).line(6,10,13,2,c[4]).line(8,12,13,6,c[1])},
 orak(p,c){IC.kilic(p,c)},
 hand(p){const c=SKIN.a;p.rect(5,8,8,7,c[3]);for(let i=0;i<4;i++)p.rect(5+i*2,3+(i===0||i===3?1:0),2,6,c[i%2?2:3]);p.line(13,10,15,6,c[2],2).hl(6,15,6,c[1]).rect(6,15,6,2,'#c8483e')},
 talk(p){p.ell(9,7,8,5.6,'#fbf4e6').poly([[5,11],[10,12],[4,17]],'#fbf4e6');for(let i=0;i<3;i++)p.rect(5+i*3,6,2,2,'#6a4a3a')},
 gift(p){p.rect(2,7,14,9,'#c8483e').vl(2,7,9,'#e88a70').hl(2,7,14,'#e88a70').rect(8,7,3,9,'#f2d060').hl(2,11,14,'#a83a34');p.ell(6,4,3,2,'#f2d060').ell(12,4,3,2,'#e0b040').rect(8,4,3,3,'#f2d060')},
 door(p){p.rect(4,1,10,16,WOOD[2]).vl(4,1,16,WOOD[4]).vl(8,1,16,WOOD[1]).vl(11,1,16,WOOD[1]).rect(12,8,1,2,'#f2d060')},
 eye(p){p.poly([[1,9],[6,4],[12,4],[17,9],[12,14],[6,14]],'#fbf4e6').ell(9,9,3.4,3.6,'#4f8a9a').ell(9,9,1.5,1.6,'#1c1226').set(8,7,'#ffffff')},
 bedi(p){p.rect(1,8,16,6,'#c8483e').hl(1,8,16,'#e88a70').rect(1,5,6,4,'#ffffff').rect(0,3,2,13,WOOD[2]).rect(16,8,2,8,WOOD[2]).hl(1,13,16,WOOD[1])},
 coin(p){p.ell(9,9,7,7,'#b8782a').ell(8.6,8.6,6.4,6.4,'#f0bc3a').ell(9,9,4.6,4.6,'#d8982e').line(9,6,9,12,'#fbe08a').line(7,9,11,7,'#fbe08a').hl(4,4,4,'#fff0b0')},
 heart(p,c){p.ell(5.6,6.5,4,4,c[2]).ell(12.4,6.5,4,4,c[2]).poly([[1.6,8],[16.4,8],[9,16]],c[2]);p.rect(4,4,3,2,c[4]).line(12,14,16,8,c[1])},
 star(p,c){p.poly([[9,1],[11.4,6.4],[17,7],[13,11],[14,17],[9,14],[4,17],[5,11],[1,7],[6.6,6.4]],c[2]).line(9,2,7,7,c[4]).line(7,7,2,7.4,c[4])},
 obj(p,c,d,i){const o=OB[i[1]](1,i[1]==='fence'||i[1]==='stonefence'?10:i[2]||0),s=o.p;let x0=s.w,y0=s.h,x1=0,y1=0;for(let y=0;y<s.h;y++)for(let x=0;x<s.w;x++){const q=s.get(x,y);if(q&&q!==SH){x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y)}}const w=x1-x0+1,h=y1-y0+1,k=Math.max(w,h)/18;for(let y=0;y<18;y++)for(let x=0;x<18;x++){const sx=x0+(x-9+w/k/2)*k+k/2,sy=y0+(y-9+h/k/2)*k+k/2;if(sx<x0||sy<y0||sx>x1+1||sy>y1+1)continue;const q=s.get(sx,sy);if(q&&q!==SH)p.set(x,y,q)}},
 p_tas(p){for(let y=2;y<16;y++)for(let x=2;x<16;x++)p.set(x,y,stone(x,y,MAT.cob,7,6,3))},p_tahta(p){for(let y=2;y<16;y++)for(let x=2;x<16;x++)p.set(x,y,WOOD[y%4===3?0:y%4===0?4:2+((x+y)%7===0?1:0)])}
};
const ICC={};
function iconPix(id){const i=item(id).i;return iconSpec(i)}
function iconSpec(i){const p=P(20,20),q=P(18,18);const nm_=i[0]==='obj'&&(i[1]==='p_tas'||i[1]==='p_tahta')?i[1]:i[0];const c=ramp5(typeof i[1]==='string'&&i[1][0]==='#'?i[1]:'#c8a060'),d=ramp5(typeof i[2]==='string'?i[2]:'#f0e0c0');IC[nm_](q,c,d,i);p.put(q,1,1);if(i[0]!=='obj'||nm_!=='obj')p.outline(.72);return p}
function icon(id){return ICC[id]||(ICC[id]=iconPix(id).cv())}
const tooli=(k,lv)=>{const id='T'+k+lv;return ICC[id]||(ICC[id]=(()=>{const p=P(20,20),q=P(18,18);IC[k](q,[IRON,R('#6a3a2a','#a4603a','#d8925a','#f2c090','#ffe4c8'),R('#4a5468','#7a869a','#b0bccc','#dce4ec','#ffffff'),R('#7a5420','#b8862c','#e8bc48','#fbe08a','#fff6cc')][lv]);p.put(q,1,1);p.outline(.72);return p.cv()})())};
const uii=(k,c)=>{const id='U'+k+(c||'');return ICC[id]||(ICC[id]=iconSpec([k,c||'#e0405a']).cv())};
/* ---------- plants in the field: 20 x 36, foot at y 32. st 0 seeds 1 sprout 2 young 3 big 4 ripe ---------- */
const CPC={};
function plant(id,st,wet){const k=id+st;if(CPC[k])return CPC[k];const q=CROPS[id],c=ramp5(q.col),p=P(20,38),f=q.form,g=id==='pancar'?R('#4a2a3a','#5a4a3a','#4f8a44','#7ab050','#a8d070'):id==='karalahana'?R('#1f4a3a','#2f6a4a','#458a5a','#6aa870','#98c890'):GR,G=33,x=10;
 const lf=(x0,y0,x1,y1,i)=>{p.line(x0,y0,x1,y1,g[i],2);p.set(x1,y1,g[Math.min(4,i+1)])};
 if(st===0){for(const s of[[6,29],[11,31],[13,28],[8,32]])p.rect(s[0],s[1],2,1,'#e8d8a8').set(s[0],s[1]+1,'#8a6a44')}
 else if(st===1){lf(10,G,8,G-4,2);lf(10,G,13,G-4,3);p.vl(10,G-3,3,g[1])}
 else{const b=st-1;// 1..3
 switch(f){
 case'root':for(let i=0;i<4+b;i++){const a=-2.7+i*(2.3/(3+b)),l=4+b*2.4;lf(10,G-1,10+Math.cos(a)*l*.8,G-2+Math.sin(a)*l,1+i%3)}if(st===4)p.ball(10,G-1,4,2.8,c);break;
 case'blade':for(let i=0;i<3+b;i++){const l=6+b*4-(i%2)*2,dx=(i-(2+b)/2)*1.6;p.line(10+dx*.4,G,10+dx*1.7,G-l,g[1+i%3],2)}if(st===4)p.rect(8,G-3,4,4,c[3]).vl(8,G-3,4,c[4]);break;
 case'head':{const r=2+b*1.7;p.ball(10,G-r*.6,r+1.6,r,g,{n:.25,s:3});if(st===4){p.ball(10,G-r*.9,r-.6,r*.8,c,{n:.12});for(const a of[-2.3,-1.57,-.8])p.line(10,G-2,10+Math.cos(a)*r*.7,G-3+Math.sin(a)*r,c[4])}break}
 case'flower':p.vl(10,G-3-b*3,3+b*3,g[1]);lf(10,G-1,6,G-3-b*2,2);lf(10,G-1,14,G-3-b*2,3);if(st===3)p.ball(10,G-12,2,3,g);if(st===4){const y=G-14;if(id==='lale'){p.poly([[6,y-4],[8,y-2],[10,y-5],[12,y-2],[14,y-4],[14,y+1],[12,y+3],[8,y+3],[6,y+1]],c[2]).vl(7,y-2,4,c[4]).vl(13,y-2,4,c[1])}else if(id==='kardelen'){for(const o of[5,14])p.line(10,G-2,o,G-10,g[2]);for(const[a,b2]of[[5,G-11],[10,G-14],[14,G-10]])p.poly([[a-2,b2],[a+2,b2],[a+3,b2+4],[a,b2+3],[a-3,b2+4]],c[3]).set(a,b2+3,g[3])}else{for(let i=0;i<9;i++){const a=i*.7;p.line(10,y,10+Math.cos(a)*4.6,y+Math.sin(a)*4,c[2+i%3],2)}p.ell(10,y,1.8,1.6,id==='safran'?'#e8501a':'#8a4a1a')}}break;
 case'trellis':p.vl(4,G-10-b*4,11+b*4,WOOD[2]).vl(15,G-10-b*4,11+b*4,WOOD[1]).hl(3,G-9-b*4,14,WOOD[3]).hl(4,G-8,12,WOOD[2]);for(let i=0;i<b*7;i++){const xx=4+h2(i,3)*11,yy=G-1-h2(i,4)*(9+b*4);p.ell(xx,yy,2.2,1.8,g[1+i%3])}if(st===4)for(const s of[[5,G-8],[12,G-12],[9,G-17],[14,G-6]]){if(id==='uzum'){p.ell(s[0]+.5,s[1],2.2,2,c[2]).set(s[0],s[1]-1,c[4]).rect(s[0],s[1]+2,2,1,c[1])}else p.vl(s[0],s[1]-2,5,c[2]).vl(s[0]+1,s[1]-1,4,c[4])}break;
 case'bushlow':p.ball(10,G-3,3+b*1.6,2+b*1.1,g,{n:.3});if(st===3)for(const s of[[6,G-5],[11,G-6]])p.rect(s[0],s[1],2,2,'#ffffff');if(st===4)for(const s of[[4,G-3],[10,G-1],[14,G-4],[8,G-7]])p.rect(s[0],s[1],3,3,c[2]).set(s[0],s[1],c[4]).set(s[0]+1,s[1]+3,c[1]).hl(s[0],s[1]-1,3,g[3]);break;
 case'stalkhead':p.vl(10,G-6-b*4,6+b*4,g[1]).vl(9,G-6-b*4,6+b*4,g[2]);for(let i=0;i<b*3;i++){const y=G-1-i*2.2,s=i%2?1:-1;lf(10,y,10+s*(6-i*.3),y-3,1+i%3)}if(st===4){if(id==='enginar'){p.ball(10,G-19,4.4,4.6,c);for(const s of[[8,G-21],[12,G-21],[10,G-19],[8,G-17],[12,G-17]])p.set(s[0],s[1],c[4])}else for(let i=0;i<5;i++)for(const s of[-1,1])p.ball(10+s*2.6,G-4-i*3,2,1.9,c)}break;
 case'grain':for(let i=0;i<6;i++){const xx=4+i*2.4,l=5+b*4+(i%2)*2,cc=st===4?c:g;p.line(xx,G,xx+(i-3)*.4,G-l,cc[1+i%2]);if(st>=3){const y=G-l;for(let j=0;j<4;j++)p.set(xx+(i-3)*.4+(j%2?1:0),y-3+j*1.5,cc[3+(j%2)])}}break;
 case'stake':p.vl(10,G-8-b*5,9+b*5,WOOD[3]).vl(11,G-8-b*5,9+b*5,WOOD[1]);for(let i=0;i<b*6;i++){const y=G-1-h2(i,5)*(6+b*5);p.ell(10+(h2(i,6)-.5)*9,y,2.4,2,g[1+i%3])}if(st===4)for(const s of[[6,G-6],[13,G-9],[7,G-14],[12,G-18]])p.ball(s[0],s[1],2.4,2.3,c);break;
 case'bush':p.vl(10,G-3,3,WOOD[2]);p.ball(10,G-5-b*1.6,3+b*1.5,3+b*2,g,{n:.3,s:id.length});if(st===4)for(const s of[[5,G-7],[11,G-5],[13,G-12],[8,G-13],[10,G-9]]){if(['mercimek','nohut'].includes(id))p.rect(s[0],s[1],2,2,c[2]).set(s[0],s[1],c[4]);else if(id==='pamuk')p.ball(s[0],s[1],2.3,2.2,c);else p.rect(s[0],s[1],2,id==='patlican'?5:4,c[2]).set(s[0],s[1]+1,c[4]).hl(s[0],s[1]-1,2,g[3]).set(s[0]+1,s[1]+(id==='patlican'?5:4),c[1])}break;
 case'vine':p.line(3,G-2,16,G-4,g[1]);for(let i=0;i<3+b*2;i++){const xx=3+i*(13/(3+b*2));p.ell(xx,G-3-(i%2)*3-b*.6,2.6+b*.3,2+b*.3,g[1+i%3])}if(st===3)p.rect(9,G-8,3,3,'#f2c83a').set(10,G-7,'#e8902a');if(st===4){const s=id==='kabak'?[10,G-3,6,2.8]:[10,G-6,7.4,6];p.ball(s[0],s[1],s[2],s[3],c);if(id==='karpuz')for(let i=-2;i<3;i++)for(let y=-6;y<6;y++){const xx=10+i*3.1*Math.cos(y/7.5);if(p.get(xx,G-6+y))p.set(xx,G-6+y,'#1f5a34')}if(id==='balkabagi'){p.vl(6,G-10,8,c[1]).vl(10,G-12,11,c[1]).vl(14,G-10,8,c[0]).rect(9,G-14,2,3,g[1])}lf(3,G-2,1,G-6,2);lf(16,G-2,18,G-6,1)}break;
 case'corn':p.vl(10,G-6-b*6,6+b*6,g[1]).vl(9,G-6-b*6,6+b*6,g[2]);for(let i=0;i<b*3;i++){const y=G-2-i*3,s=i%2?1:-1;p.line(10,y,10+s*5,y-4,g[2],1).line(10+s*5,y-4,10+s*8,y-1,g[3],1)}if(st>=3)for(const o of[-2,0,2])p.line(10,G-6-b*6,10+o,G-11-b*6,'#d8b050');if(st===4)for(const s of[[12,G-12],[6,G-16]])p.rect(s[0],s[1],3,6,c[2]).vl(s[0],s[1],6,c[4]).vl(s[0]+2,s[1]+2,4,g[2]);break;
 case'sun':p.vl(10,G-5-b*6,5+b*6,g[1]).vl(9,G-5-b*6,5+b*6,g[2]);for(let i=0;i<b*2;i++){const s=i%2?1:-1;p.ell(10+s*4,G-4-i*3.4,3.2,1.7,g[2+i%2])}if(st===3)p.ball(10,G-23,3,3,g);if(st===4){const y=G-25;for(let i=0;i<14;i++){const a=i*.45;p.line(10,y,10+Math.cos(a)*6.4,y+Math.sin(a)*6.4,c[i%2?2:3],2)}p.ball(10.5,y,3.6,3.6,R('#3a2018','#5a3424','#7a4a2c','#9a6438','#b88048'))}break}}
 p.outline(.62);return CPC[k]=p.cv()}
/* ---------- animals, side view facing right ---------- */
const ANC={};
function beast(k,f,baby,v=0){const id=k+f+(baby?'b':'')+v;if(ANC[id])return ANC[id];let p;const leg=(x,y,h,c,o)=>p.rect(x+o,y,2,h,c),s=f===1?1:f===3?-1:0;
 if(k==='tavuk'||k==='ordek'||k==='kaz'){p=P(24,26);const w=k==='tavuk'?(v%2?R('#6a3a24','#9a5a30','#c88044','#e8a868','#f8d0a0'):R('#a89888','#d0c4b4','#f0e8da','#fbf6ec','#ffffff')):k==='kaz'?R('#8a94a4','#c0c8d2','#e8ecf0','#ffffff','#ffffff'):R('#5a4a3a','#8a7054','#b89a74','#d8c09a','#f0e0c4');const g=22,big=k==='kaz'?1.2:1;
  p.vl(10-s*2,g-4,4,'#d8902a').vl(13+s*2,g-4,4,'#d8902a').hl(10-s*2,g,3,'#d8902a').hl(13+s*2,g,3,'#d8902a');const by=g-8;p.ball(11,by,6*big,4.6*big,w);p.poly([[6,by-1],[2,by-6],[5,by+3]],w[1]);p.ell(10,by+.6,3.6,2.4,w[2]).hl(8,by+2,5,w[1]);
  const nk=k==='kaz'?7:k==='ordek'?3:2,hx=15,hy=by-3-nk;p.rect(hx-1,hy+1,3,nk+3,w[2]);p.ball(hx+.6,hy,2.8,2.7,k==='ordek'?R('#1f4a3a','#2f6a4a','#3f8a5a','#6ab07a','#a0d8a8'):w);p.rect(hx+3,hy,k==='tavuk'?2:3,2,'#f0a02a').set(hx+1,hy-1,'#1c1226');if(k==='tavuk')p.rect(hx-1,hy-4,3,2,'#d8303a').set(hx+2,hy-3,'#d8303a').rect(hx+2,hy+2,2,2,'#d8303a');
  if(f===4){p=P(24,26);p.ball(11,by+1,6*big,4.8*big,w);p.ball(14,by-3,2.8,2.6,k==='ordek'?R('#1f4a3a','#2f6a4a','#3f8a5a','#6ab07a','#a0d8a8'):w);p.hl(14,by-3,2,'#1c1226').rect(17,by-2,2,2,'#f0a02a');if(k==='tavuk')p.rect(13,by-7,3,2,'#d8303a')}
  p.outline(.68);under(p,11,g,6,1.6)}
 else if(k==='kedi'||k==='kopek'){p=P(26,22);const w=k==='kedi'?R('#7a3a1c','#b8622a','#e08a3a','#f4b060','#fcd8a0'):R('#4a3024','#7a5236','#b07c4c','#d8a870','#f0d4a4'),g=18;for(const[x,o]of[[6,s],[9,-s],[15,-s],[18,s]])p.rect(x+o,g-5,2,5,w[1+(o>0?1:0)]);p.ball(12,g-7,7.4,3.6,w);p.ball(19,g-10,4,3.8,w);if(k==='kedi'){p.poly([[16,g-13],[17,g-17],[19,g-14]],w[2]).poly([[20,g-14],[22,g-17],[23,g-12]],w[2]);p.line(5,g-8,2,g-14,w[2],2);for(let i=0;i<4;i++)p.vl(8+i*3,g-10,3,w[1])}else{p.rect(15,g-13,3,6,w[1]);p.line(5,g-9,2,g-12+s,w[3],2);p.rect(21,g-10,4,3,w[3]).set(24,g-10,'#1c1226')}p.set(20,g-11,'#1c1226').set(23,g-9,k==='kedi'?'#e86a7a':'#1c1226');p.outline(.68);under(p,12,g,9,1.6)}
 else{p=P(44,38);const g=33,K=k==='inek'?R('#8a7a74','#c4b4a6','#ece2d4','#faf4ea','#ffffff'):k==='koyun'?R('#a89a88','#d4c8b4','#f0e8d8','#fbf6ea','#ffffff'):R('#6a4a34','#94704e','#c49a6c','#e2c094','#f6e0bc');const D=k==='koyun'?R('#2a2028','#3f3238','#5a4a4e','#7a686a','#9a888a'):K,z=k==='inek'?1:.84;const h=k==='inek'?9:8;for(const[x,o]of[[9,s],[13,-s],[25,-s],[29,s]])p.rect(x+o*2,g-h,3,h,D[o>=0?2:1]).rect(x+o*2,g-2,3,2,'#3a2a2a');
  const by=g-h-5;if(k==='koyun')for(const q of[[10,0],[15,-3],[21,-3.4],[27,-2],[29,2],[23,3],[16,3],[11,3],[19,0]])p.ball(q[0]+1,by+q[1],5.4,4.8,K,{n:.2,s:q[0]});else{p.ball(20,by,13*z,7*z,K);p.rect(9+(1-z)*14,by-2,22*z,5,0);for(let y=-6*z;y<6*z;y++)for(let x=-11*z;x<12*z;x++)p.set(20+x,by+y,K[y<-3?4:y<1?3:y<4?2:1]);if(k==='inek')p.each((x,y,c)=>y<g-h+1&&vn(x/6.5,y/5.5,9+v)>.6&&K.includes(c)?R('#2e2228','#3f3036','#544248','#6a565a','#80706e')[clamp(K.indexOf(c),0,4)]:undefined)}
  if(k==='inek'){p.ell(26,g-h+1,3,2,'#f0a8a0');p.line(8,by-4,6,by+7,K[1]);p.rect(5,by+7,2,3,'#3f3036')}if(k==='keci')p.line(9,by-4,6,by-8,K[2],2);
  const eat=f===5,hx=33,hy=eat?g-6:by-6*z;p.poly([[28,by-5],[34,hy-1],[35,hy+4],[29,by+4]],D[2]);p.ball(hx+2,hy,4.4*z,3.8*z,D);p.rect(hx+3,hy,5*z,4*z,k==='inek'?'#f0b8a8':D[3]).set(hx+7*z,hy+1,'#5a3a3a');p.set(hx+2,hy-1,'#1c1226').set(hx+2,hy-2,'#ffffff');p.poly([[hx-3,hy-2],[hx-6,hy],[hx-1,hy+1]],D[1]);
  if(k==='inek')p.line(hx,hy-4,hx-1,hy-7,'#f0e4c8',2).line(hx+4,hy-4,hx+5,hy-7,'#d8c8a8');if(k==='keci'){p.line(hx,hy-3,hx-4,hy-9,'#8a7a64',2);p.rect(hx+4,hy+4,2,4,K[4])}p.outline(.68);under(p,20,g,14,2.6)}
 if(baby){const q=P(p.w,p.h),z=.66;for(let y=0;y<p.h;y++)for(let x=0;x<p.w;x++){const c=p.get(x/z-p.w*(1/z-1)/2,y/z-p.h*(1/z-1)+3);if(c)q.set(x,y,c)}p=q}
 return ANC[id]=p.cv()}
/* ---------- creatures of the mine ---------- */
const MOBS={camur:{n:['Mudkin','Çamurcuk'],hp:22,at:5,sp:22,drop:'camur',ai:'hop'},yarasa:{n:['Bat','Yarasa'],hp:18,at:6,sp:46,drop:'zar',ai:'fly'},bocek:{n:['Stone beetle','Taş böceği'],hp:42,at:8,sp:26,drop:'kabuk',ai:'charge'},mantar:{n:['Puffcap','Püfmantar'],hp:55,at:9,sp:20,drop:'spor',ai:'spit'},akrep:{n:['Glass scorpion','Cam akrep'],hp:80,at:12,sp:34,drop:'kuvars',ai:'charge'},cin:{n:['Ember imp','Kor cini'],hp:95,at:14,sp:40,drop:'kor',ai:'spit'},bekci:{n:['The Plug','Tıkaç'],hp:900,at:18,sp:20,drop:'sutasi',ai:'boss'}};
const MBC={};
function mob(k,f,hit){const id=k+f+(hit?'h':'');if(MBC[id])return MBC[id];let p;
 if(k==='camur'){p=P(24,22);const q=f===1?1.5:f===2?-2:0;p.ball(12,14+q/2,8+q*.6,6-q,R('#3a2a24','#5a4030','#7f5c40','#a87e56','#d0a878'),{n:.08,s:3});p.set(9,13,'#fff').rect(8,12+q/2,2,3,'#fdf6e0').rect(14,12+q/2,2,3,'#fdf6e0').set(9,13+q/2,'#1c1226').set(14,13+q/2,'#1c1226');p.line(12,9+q,13,4+q,GR[2]).ell(15,4+q,2.4,1.4,GR[3]);p.outline(.6);under(p,12,19,7,1.8)}
 if(k==='yarasa'){p=P(30,24);const c=R('#2a2036','#433354','#64507c','#8a74a4','#b8a4cc'),u=[-5,0,5,0][f%4];p.poly([[14,11],[8,8+u],[1,7+u],[4,11+u],[5,15+u*.6],[9,13],[13,15]],c[1]).poly([[16,11],[22,8+u],[29,7+u],[26,11+u],[25,15+u*.6],[21,13],[17,15]],c[1]);p.line(14,11,2,7+u,c[3]).line(16,11,28,7+u,c[2]);p.ball(15,12,4,4.4,c);p.poly([[11,9],[11,4],[14,8]],c[2]).poly([[16,8],[19,4],[19,9]],c[2]);p.set(13,11,'#f8d84a').set(17,11,'#f8d84a').set(14,14,'#fff').set(16,14,'#fff');p.outline(.55)}
 if(k==='bocek'){p=P(30,22);const c=R('#22343a','#35525a','#50787e','#7aa4a4','#b0d0c8'),s=f%2;for(let i=0;i<3;i++)p.line(9+i*5,14,8+i*5+(i%2?s:-s)*2,19,'#2a2030',1);p.ball(14,11,10,6.6,c,{ln:.2});p.vl(14,5,11,c[0]).line(6,9,11,6,c[4]);p.ball(24,13,3.6,3.2,R('#2a2030','#3f3040','#5a4654','#7a6470','#9a8490'));p.set(25,12,'#f8a83a').line(26,10,28,6,'#3f3040').line(27,14,29,16,'#c8b89a');p.outline(.6);under(p,15,19,11,1.8)}
 if(k==='mantar'){p=P(26,28);const q=f===1?1:0;p.rect(8,15+q,10,9-q,'#e8d8c0').vl(8,15+q,9-q,'#fbf0dc').vl(17,15+q,9-q,'#b8a48c').rect(8,23,4,2,'#8a7460').rect(14,23,4,2,'#8a7460');p.rect(10,17+q,2,3,'#1c1226').rect(14,17+q,2,3,'#1c1226').hl(11,21,4,'#8a4a4a');p.ball(13,10+q,11,8,R('#1f4a4a','#2f7a70','#48ac94','#80dcb4','#c8fbdc'));for(const s of[[7,8],[14,5],[19,10],[12,12]])p.ell(s[0],s[1]+q,1.8,1.5,'#e8fff0');p.rect(3,16+q,20,1,'#1f4a4a');p.outline(.55);under(p,13,25,8,1.8)}
 if(k==='akrep'){p=P(34,28);const c=ramp5('#8a6ad8'),s=f%2;for(let i=0;i<4;i++)p.line(10+i*4,18,8+i*4+(i%2?s:-s)*2,24,c[1]);p.ball(15,17,8,4.4,c);for(let i=0;i<5;i++)p.vl(9+i*3,14,6,c[i%2?4:1]);p.line(8,16,4,11,c[2],3).line(4,11,6,5,c[3],3).line(6,5,12,3,c[3],2);p.poly([[12,1],[17,4],[12,6]],'#ffe08a');p.ball(23,17,3.6,3.2,c);p.set(24,16,'#fff');for(const y of[12,21]){p.line(24,17,29,y,c[2],2);p.poly([[28,y-3],[33,y-2],[30,y],[33,y+2],[28,y+3]],c[3])}p.outline(.6);under(p,17,24,12,1.8)}
 if(k==='cin'){p=P(24,30);const q=f%2;p.poly([[5,20],[6,11],[8,14],[10,4-q],[13,11],[16,2+q],[18,13],[20,10],[19,21],[12,26]],'#d8502a').poly([[7,20],[9,14],[12,9+q],[15,14],[17,20],[12,24]],'#f8a03a').poly([[9,20],[12,14],[15,20],[12,23]],'#fff0a8');p.rect(8,16,3,2,'#1c1226').rect(14,16,3,2,'#1c1226').hl(10,20,5,'#7a1c1c');p.outline(.4)}
 if(k==='bekci'){p=P(80,84);const q=f%2,s=STONE;for(const x of[22,46])for(let y=60;y<79;y++)for(let i=0;i<13;i++)p.set(x+i,y,stone(x+i,y,s,7,6,3));for(let y=16;y<64;y++)for(let x=8;x<72;x++){const a=(x-40)/30,b=(y-40-q)/25;if(a*a*a*a+b*b*b*b<1)p.set(x,y,stone(x,y-q,s,11,9,5,.1))}
  for(const o of[-1,1]){const ax=40+o*33;for(let y=28;y<62;y++)for(let i=-6;i<6;i++)p.set(ax+i,y+q*(o>0?2:-1),stone(ax+i,y,s,8,7,6))}for(let i=0;i<140;i++){const x=14+h2(i,1)*52,y=16+q+h2(i,2)*h2(i,3)*20;if(p.get(x,y))p.rect(x,y,2,1,GR[1+i%3])}
  p.rect(24,34+q,12,7,'#12202c').rect(45,34+q,12,7,'#12202c').rect(28,36+q,5,4,'#6ae0f0').rect(48,36+q,5,4,'#6ae0f0').set(29,36+q,'#fff').set(49,36+q,'#fff');p.rect(28,50+q,25,6,'#12202c');for(let i=0;i<5;i++)p.rect(30+i*5,50+q,3,3,s[4]);p.ell(40,27+q,5,4,'#2f5a7a').ell(40,27+q,3,2.4,'#6ac8e8');p.vl(34,56+q,9,'#77bcc9').vl(46,56+q,6,'#77bcc9');p.outline(.55);under(p,40,79,30,4)}
 if(hit)p.each((x,y,c)=>c===SH?undefined:mix(c,'#ffffff',.7));return MBC[id]=p.cv()}
