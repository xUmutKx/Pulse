'use strict';
/* Ground of a map: soft terrain edges, banks, cliffs and stairs painted pixel by pixel for each season */
const T_={GRASS:0,PATH:1,WATER:2,SAND:3,COB:4,BED:5,PLANK:6,DEEP:7,ROCK:8,FLOOR:9,VOID:10,WALL:11,STAIR:12,RUBBLE:13};
const PAL=[
 {g:R('#3d7340','#558f42','#72a848','#90c053','#b9da70'),fl:R('#fff4f4','#f6a8c0','#f7d85e','#b9a2ee'),w:R('#28557f','#34719b','#4790b2','#77bcc9','#bfe8dc'),tree:R('#2b5a3c','#3d7a40','#5a9a45','#82b850','#b4d866'),amb:'#ffffff'},
 {g:R('#2f6440','#437f3e','#5b973f','#79ae48','#a3c75a'),fl:R('#f4e06a','#ffffff','#e8705a','#f2a65a'),w:R('#245a86','#2f78a4','#4299b8','#73c4c9','#c6eedd'),tree:R('#1f4a38','#2d673b','#428540','#649f45','#98bf55'),amb:'#fff8e8'},
 {g:R('#6c6233','#87793a','#a29244','#b9a853','#d3c26c'),fl:R('#c8512e','#e08a35','#8a4a2a','#e8b84a'),w:R('#2c4f70','#3a6a86','#50889a','#80adae','#c4d8c4'),tree:R('#6e2a28','#9c3f2a','#c9622d','#e08c3a','#f2bd58'),amb:'#fff0dc'},
 {g:R('#93a9cd','#b3c6e1','#d0def0','#e6eff9','#ffffff'),fl:R('#8a7a66','#b3c6e1','#a39078','#ffffff'),w:R('#2d4a70','#41668c','#5f8aac','#9cc0d6','#e4f2f8'),tree:R('#4a3f4c','#6a5a60','#8d7c7a','#b0a09a','#e4ecf6'),amb:'#eef4ff'}];
const MAT={path:R('#7d5938','#9b7346','#b58c56','#c9a46a','#dcbd86'),sand:R('#b08a5a','#cda871','#e0c288','#eed6a2','#f8e8c2'),
 cob:R('#5a5058','#7b7074','#979088','#b2aa9c','#cfc7b4'),bed:R('#5d4a40','#7e6650','#9a7f60','#b39a76','#cbb692'),
 rock:R('#33293c','#4d3f4c','#6d5a5c','#8f7a70','#b39e88'),earth:R('#4a3230','#694634','#8a6040','#a87c50'),
 plank:R('#4e342c','#74492f','#96643c','#b5814c','#cf9f63')};
const vor=(x,y,sx,sy,s)=>{const cx=Math.floor(x/sx),cy=Math.floor(y/sy);let a=1e9,b=1e9,id=0,ax=0,ay=0;for(let j=-1;j<2;j++)for(let i=-1;i<2;i++){const u=cx+i,v=cy+j,px=(u+.15+.7*h2(u,v,s))*sx,py=(v+.15+.7*h2(u,v,s+7))*sy,dx=(x-px)/sx,dy=(y-py)/sy,d=dx*dx+dy*dy;if(d<a){b=a;a=d;id=h2(u,v,s+3);ax=dx;ay=dy}else if(d<b)b=d}
 return[Math.sqrt(b)-Math.sqrt(a),id,ax,ay]};
const stone=(x,y,rp,sx,sy,s,edge=.13)=>{const v=vor(x,y,sx,sy,s);if(v[0]<edge)return rp[0];let l=2+(v[1]>.7?1:v[1]<.25?-1:0);const q=-v[2]*.6-v[3];if(q>.28)l++;if(q<-.3)l--;return rp[clamp(l,1,4)]};
function paintGround(M,sea,o={}){
 const W=M.w*16,H=M.h*16,pal=PAL[sea],G=pal.g,TT=new Uint8Array(W*H),LV=new Uint8Array(W*H),im=new ImageData(W,H),D=new Uint32Array(im.data.buffer),sd=M.seed||1,FACE=o.face||26;
 const ct=(x,y)=>M.ter[clamp(y,0,M.h-1)*M.w+clamp(x,0,M.w-1)],cl=(x,y)=>M.lev[clamp(y,0,M.h-1)*M.w+clamp(x,0,M.w-1)];
 const soft=c=>c<6||c===7||c===8||c===13;
 for(let y=0;y<H;y++){const fy=y/16-.5,yi=Math.floor(fy),v=fy-yi,cy=y>>4;for(let x=0;x<W;x++){const cx=x>>4,own=ct(cx,cy),i=y*W+x,fx=x/16-.5,xi=Math.floor(fx),u=fx-xi;
   const la=cl(xi,yi),lb=cl(xi+1,yi),lc=cl(xi,yi+1),ld=cl(xi+1,yi+1);
   if(la===lb&&lb===lc&&lc===ld)LV[i]=la;else{const n=(vn(x/6,y/6,sd+50)-.5)*.34;let lv=0;for(let h=1;h<4;h++){const f=(la>=h?(1-u)*(1-v):0)+(lb>=h?u*(1-v):0)+(lc>=h?(1-u)*v:0)+(ld>=h?u*v:0);if(f+n>.5)lv=h}LV[i]=lv}
   if(!soft(own)){TT[i]=own;continue}
   const a=ct(xi,yi),b=ct(xi+1,yi),c=ct(xi,yi+1),d=ct(xi+1,yi+1);
   if(a===b&&b===c&&c===d){TT[i]=a;continue}
   let best=-9,bt=own;const w=[(1-u)*(1-v),u*(1-v),(1-u)*v,u*v],k=[a,b,c,d];for(let q=0;q<4;q++){let kk=k[q];if(!soft(kk))kk=own;let s=0;for(let r=0;r<4;r++)if((soft(k[r])?k[r]:own)===kk)s+=w[r];s+=(vn(x/5,y/5,sd+kk*9)-.5)*.42+(h2(x>>1,y>>1,sd+kk)-.5)*.1;if(s>best){best=s;bt=kk}}TT[i]=bt}}
 const T=(x,y)=>TT[clamp(y,0,H-1)*W+clamp(x,0,W-1)],LL=(x,y)=>LV[clamp(y,0,H-1)*W+clamp(x,0,W-1)];
 const isW=t=>t===2||t===5;const shore=[];
 const grass=(x,y,deep)=>{const X=x*.83+y*.55,Y=y*.83-x*.55;let n=vn(X/46,Y/34,sd)*.5+vn(X/17,Y/13,sd+1)*.3+vn(x/5,y/4,sd+6)*.2+(BAY[(y&3)*4+(x&3)]-.5)*.16;let k=n<.31?1:n>.71?3:2;if(deep)k=Math.max(0,k-1);
   const gx=x>>3,gy=y>>3,r=h2(gx,gy,sd+2);if(r<.4){const ox=x-(gx<<3)-((r*97)%5|0),oy=y-(gy<<3)-((r*61)%4|0);if(oy>=0&&oy<3&&ox>=0&&ox<4){if((oy===0&&(ox===0||ox===3))||(oy===1&&(ox===0||ox===3||ox===1)))return G[Math.min(4,k+1)];if(oy===2&&ox>0)return G[Math.max(0,k-1)]}}
   else if(r<.62){const q=r*1000|0,ox=x-(gx<<3)-q%7,oy=y-(gy<<3)-q%5;if(ox===0&&oy>=0&&oy<2)return G[Math.max(0,k-1)];if(ox===1&&oy===1)return G[Math.min(4,k+1)]}else if(r>.955&&!deep){const ox=x-(gx<<3)-2,oy=y-(gy<<3)-2;const F=pal.fl[(r*1000|0)%4];if(ox>=0&&ox<3&&oy>=0&&oy<3){if(ox===1&&oy===1)return sea===0||sea===1?C('#f7d85e'):F;if(ox===1||oy===1)return F;if(oy===2&&ox===2)return G[1]}}
   if(sea===3&&r>.93&&r<.955){const ox=x-(gx<<3),oy=y-(gy<<3);if((ox===2||ox===4)&&oy<4)return C('#a39078')}
   return G[k]};
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){const i=y*W+x,t0=TT[i],lv=LV[i];let c=0;
   // cliff face
   let fd=0;if(t0!==12){for(let d=1;d<=FACE;d+=1)if(LL(x,y-d)>lv){fd=d;break}}
   if(fd){const top=FACE-fd,rp=M.rock||MAT.rock;const jag=vn(x/3,1,sd+4)*4;
     if(FACE-fd<0)c=rp[1];
     const dep=fd; // distance under the edge
     if(dep<=2+jag*.8)c=dep<=1?G[sea===3?4:3]:G[dep>1+jag*.5?0:1];
     else{c=stone(x,y,rp,9,8,sd+60,.12);const kk=dep/FACE;if(kk>.72)c=dk(c,.3);else if(kk>.5)c=dk(c,.12);if(dep<6+jag)c=dk(c,.35);if(sea===3&&h2(x>>2,y>>1,sd)>.93)c=C('#e6effa');if(sea<3&&top<5&&vn(x/4,y/4,sd+8)>.62)c=G[h2(x,y)>.5?1:0]}
     D[i]=c;continue}
   if(LL(x,y+1)<lv||LL(x,y+2)<lv&&h2(x,1,sd)>.4){D[i]=G[4];continue}
   if(LL(x-1,y)<lv||LL(x+1,y)<lv){D[i]=G[1];continue}
   if(LL(x,y-1)<lv){D[i]=G[0];continue}
   switch(t0){
   case 0:c=grass(x,y);break;case 7:c=grass(x,y,1);break;
   case 1:case 13:{const rp=MAT.path;let n=vn(x/14,y/9,sd+11)*.7+vn(x/4,y/4,sd+12)*.3+(BAY[(y&3)*4+(x&3)]-.5)*.12;let k=n<.35?1:n>.62?3:2;const gx=x/6|0,gy=y/5|0,r=h2(gx,gy,sd+13);const ox=x-gx*6,oy=y-gy*5;if(r<.07){if(oy===1&&ox>0&&ox<4)k=4;else if(oy===2&&ox>0&&ox<4)k=1;else if(oy===3&&ox>1&&ox<4)k=0}
     c=rp[k];if(sea===3){c=mix(c,'#dfe8f4',n>.5?.75:.5)}
     if(!isW(T(x,y-1))&&T(x,y-1)!==t0&&T(x,y-1)!==4)c=dk(c,.4);else if(T(x,y-2)!==t0&&T(x,y-2)!==4)c=dk(c,.18);else if(T(x,y+1)!==t0&&T(x,y+1)!==4)c=lt(c,.2);break}
   case 3:{const rp=MAT.sand;let n=vn(x/16,y/7,sd+21)+(BAY[(y&3)*4+(x&3)]-.5)*.14;let k=n<.32?1:n>.68?3:2;if(h2(x,y,sd+22)>.985)k=k===3?1:4;if(Math.abs(((y+vn(x/9,2,sd)*9)%11)-3)<.6&&n>.5)k=1;c=rp[k];if(sea===3)c=mix(c,'#e6effa',.6);let near=0;for(let q=1;q<6;q++)if(T(x,y+q)===2||T(x+q,y)===2||T(x-q,y)===2){near=q;break}if(near&&near<5)c=mix(c,'#8d6a4c',near<3?.42:.22);break}
   case 4:{c=stone(x,y,MAT.cob,9,7,sd+31);if(sea===3&&vn(x/7,y/7,sd+3)>.45)c=mix(c,'#eaf1fa',.72);else if(sea<3&&c===MAT.cob[0]&&vn(x/9,y/9,sd+5)>.55)c=G[1];break}
   case 8:{c=stone(x,y,M.rock||MAT.rock,13,11,sd+41,.07);break}
   case 2:case 5:{let k=0;for(let q=1;q<=9;q++)if(!isW(T(x,y-q))){k=q;break}
     if(k&&k<=6&&T(x,y-k)!==6){const E=MAT.earth;c=k<=1?dk(G[0],.2):k===6?C('#1f3a58'):E[k<3?0:k<5?(h2(x>>1,y,sd)>.6?2:1):(h2(x>>1,y>>1,sd)>.5?1:0)];if(sea===3&&k<=2)c=G[1];if(t0===5&&k===6)c=E[0];break}
     if(t0===2){const wp=pal.w;let e=0;for(let q=1;q<=10&&!e;q++)if(!isW(T(x-q,y))||!isW(T(x+q,y))||!isW(T(x,y+q))||(k&&k<=6+q))e=q;const n=vn(x/19,y/8,sd+71)*.9+vn(x/6,y/3,sd+72)*.35+(BAY[(y&3)*4+(x&3)]-.5)*.2;let z=e&&e<=1?4:e&&e<=4?3:e&&e<8?2:n>.82?2:n<.42?0:1;if(e===2||e===3)z=n>.6?3:2;c=wp[z];if(sea===3&&e&&e<9+n*8)c=mix(c,e<3?'#ffffff':'#cfe2f0',e<3?.7:.55);if(T(x,y-1)===6||T(x,y-2)===6||T(x,y-3)===6)c=dk(wp[0],.35);else if(e===1)shore.push(x|(y<<12))}
     else{const rp=MAT.bed;const v=vor(x,y,12,10,sd+81);let n=vn(x/20,y/14,sd+82);let z=v[0]<.09?0:v[0]<.16?1:n>.6?3:2;if(h2(x>>1,y>>1,sd+5)>.975)z=4;c=rp[z];if(k)c=dk(c,k<10?.3:0);if(sea===3)c=mix(c,'#dfe8f4',.55)}
     break}
   case 6:{const rp=MAT.plank;const v=M.plankV&&M.plankV(x>>4,y>>4),a=v?x:y,b=v?y:x;const row=a>>3,m=a&7,sh=(row*13)%32;let k=m===0?4:m===7?0:m===6?1:2+(h2(row,(b+sh)>>5,sd)>.5?1:0);if(((b+sh)&31)===0&&m<7)k=0;if(((b+sh)&31)===2&&m===3)k=0;if(k>1&&vn(b/7,a,sd+3)>.72)k--;c=rp[k];if(sea===3&&vn(x/8,y/6,sd+4)>.56)c=mix(c,'#eaf1fa',.7);break}
   case 12:{const m=y&3;const ex=(x&15);c=MAT.cob[m===0?4:m===3?0:2+(h2(x>>2,y>>2,sd)>.6?1:0)];if(M.ter[(y>>4)*M.w+(x>>4)-1]!==12&&ex<2||M.ter[(y>>4)*M.w+(x>>4)+1]!==12&&ex>13)c=MAT.cob[1];if(sea===3&&m===0)c=C('#ffffff');break}
   case 10:c=C('#0d0a14');break;
   default:c=G[2]}
   // shade at the foot of a cliff
   if(t0!==10){let s=0;for(let d=FACE+1;d<=FACE+5;d++)if(LL(x,y-d)>lv){s=1;break}if(!s)for(let q=1;q<4;q++)if(LL(x-q,y)>lv){s=1;break}if(s)c=dk(c,.32)}
   D[i]=c}
 const cv=mkc(W,H);cv.getContext('2d').putImageData(im,0,0);return{cv,shore,TT,W,H}}
// tilled soil: 16 shapes by neighbours (n e s w), dry or wet
const soilCache={};
function soilTile(m,wet,sea,v){const k=m|(wet?16:0)|(sea<<5)|(v<<8);if(soilCache[k])return soilCache[k];const p=P(16,16),B=wet?R('#33201f','#472d28','#5a3a30','#6e4a3a'):R('#53352a','#74492f','#93623c','#b07f50');const n=m&1,e=m&2,s=m&4,w=m&8;
 for(let y=0;y<16;y++)for(let x=0;x<16;x++){const j=h2(x,y>>1,v)*1.2;if((!n&&y<1.4+j)||(!s&&y>14.2-j)||(!w&&x<1+j)||(!e&&x>14.6-j))continue;if((!n&&!w&&x+y<5)||(!n&&!e&&15-x+y<5)||(!s&&!w&&x+15-y<4)||(!s&&!e&&30-x-y<4))continue;
  const r=(y+((vn(x/6,v,3)*3)|0))%5;let c=B[r===0?3:r===1?2:r===4?0:1+(h2(x,y,v)>.8?1:0)];if(sea===3)c=mix(c,'#dfe8f4',r===0?.35:.1);p.set(x,y,c)}
 p.outline(.5);return soilCache[k]=p.cv()}
