const __vite__mapDeps=(i,m=__vite__mapDeps,d=(m.f||(m.f=["./auroraArcs-DZ3LLJWF.js","./three-itekKIU3.js","./audio-BFAaQ1_u.js","./simulation-XdBXyxDv.js","./effects-CWepERd2.js","./aurora-W_0eE6eJ.js","./trackside--QUtk39W.js"])))=>i.map(i=>d[i]);
import{_ as xo}from"./preload-helper-Ct5FWWRu.js";import{T as C,r as be,m as yn,O as t1,o as D,c as Rt,s as U,q as j0,t as n1,i as Bn,b as bn,G as o1,a as s1,X as Oo,d as a1,e as i1}from"./simulation-XdBXyxDv.js";import{t as _t,l as Ln,f as mn,h as r1}from"./audio-BFAaQ1_u.js";import{e as c1,B as xe,w as ve,x as Je,y as ft,z as tt,A as Fe,C as l1,D as F0,o as jn,E as Ho,F as f1,c as h1,G as u1,H as F,I as yo,J as V0,K as p1,L as cn,d as lt,M as Xt,N as pe,O as ge,P as fe,Q as Ut,R as ue,S as d1,T as X0,U as v1,V as $o,p as o0,W as We,X as Yo,Y as Xo,Z as Ce,_ as ln,$ as Z0,a0 as ye,a1 as ze,a2 as _n,a3 as Zo,a4 as J0,a5 as Me,a6 as Jo,a7 as g1,a8 as vt,a9 as m1,aa as m0,ab as x1,ac as on,ad as Ko,ae as y1,af as Qo,ag as es,ah as ts,ai as b1,aj as w1,ak as M1,al as K0,am as k1,an as Q0,ao as ns,ap as s0,aq as S0,ar as Fn,as as A1,at as S1,au as z1,av as bo,aw as q1,ax as P1,ay as os,s as z0,az as T1,aA as D1,i as R1,aB as C1,aC as I1,aD as wo,aE as L1,aF as W0,a as j1,aG as F1,aH as V1,aI as W1,aJ as U1,aK as N1,aL as E1,q as G1,u as B1,aM as ss,aN as _1,v as O1,aO as H1,aP as q0,t as $1,aQ as Y1,aR as as,aS as X1,aT as Z1}from"./effects-CWepERd2.js";import{b as x0,a as eo,s as is}from"./world-C2Nkp-6f.js";import{Y as to,M as pt,y as J1,V as Le,U as B,d as no,Z as rs,_ as oo,L as so,$ as K1,a as Ie,i as Q1,F as ea,t as $n,S as wt,K as Qn,a0 as ta,W as P0,P as Mo,X as na,j as ao,p as a0,a1 as oa,B as ko,q as sa,c as Ao,a2 as aa}from"./three-itekKIU3.js";import{p as O,b as cs,o as io,a as ls,s as ia,c as ra,l as i0,d as fs,w as xn,e as ca,A as la,f as fa,g as ha,h as ua,i as pa,j as da,r as va,m as ga,k as ma}from"./trackside--QUtk39W.js";const Sn=[["极夜电装","NIGHT TECH","#2cfcff"],["雾港大楼","FOG PORT","#ff276c"],["Neon Merkez","CENTRAL","#ff429a"],["拉面食堂","RAMEN","#ff7332"],["中环车坊","GARAGE","#5ebcff"],["夜行专线","EXPRESS","#ff429e"],["中环书店","BOOKS","#28ebef"],["空中庭园","SKY GARDEN","#ffcd57"]],xa=[["KAIRO","海路物流","#12e3ff"],["// APEX","极 限 动 力","#a459ff"],["MIRAI","未 来 産 業","#fa2467"],["R-07","HAYATE","#d5ff24"],["NIGHTRUSH","STREET SERIES","#dcff0b"],["LUCID","都市放送","#0ce6cd"],["ZERO","SECTOR 00","#ff4139"],["ECHO","99.6 FM","#ec2fa3"],["BAYLINE","赤 霞 湾","#ffab44"],["VOLT","ENERGY","#08f5ff"],["SKYWAY","空港快速","#b999ff"],["NEON","C E N T R A L","#ff287e"],["PIT  07","車 庫 入 口","#99e5ff"],["出口  ↑","EXIT  /  02","#10dfae"],["雾港环线","CENTRAL LOOP","#6888ff"],["NOVA","ELECTRIC","#ff702b"]];function ya(){return x0(2048,2048,e=>{e.fillStyle="#090c18",e.fillRect(0,0,2048,2048),e.textAlign="center",e.textBaseline="middle",Sn.forEach(([t,a,n],o)=>{e.save(),e.translate(o*256,0),e.fillStyle=n+"35",e.fillRect(8,8,240,1008),e.beginPath(),e.strokeStyle=n,e.lineWidth=6,e.shadowBlur=15,e.shadowColor=n,e.strokeRect(10,10,236,1004),o===2&&(e.shadowBlur=34,e.strokeStyle="#ffb2d8",e.lineWidth=3.5,e.strokeRect(17,17,222,990)),e.font='900 162px "Noto Sans SC","Microsoft YaHei",sans-serif',e.fillStyle=o===2?"#ff8ac2":n;for(let l=0;l<4;l++){const i=o===2?174+224*l:160+208*l;e.fillText(t[l],128,i),e.strokeStyle="#ffffff8f",e.lineWidth=1.7,e.strokeText(t[l],128,i)}o!==2&&(e.fillStyle="#fff",e.font='900 39px "Barlow Condensed",Impact',e.fillText(a,128,943,210),e.fillStyle=n,e.fillRect(36,49,186,9),e.fillRect(36,878,186,5)),e.restore()}),xa.forEach(([t,a,n],o)=>{e.save(),e.translate(o%4*512,1024+Math.floor(o/4)*256);const l=[0,3,6,9,11,13].includes(o),i=l?n:"#080b18",r=l?"#0b0d1a":n;e.fillStyle=i,e.fillRect(2,2,508,252),e.fillStyle=r,e.fillRect(22,22,468,6),e.shadowColor=n,e.shadowBlur=l?0:20,e.font='italic 900 138px "Exo 2", "Noto Sans SC", "Microsoft YaHei",sans-serif',e.fillText(t,248,106,460),e.font='900 40px "Barlow Condensed", "Noto Sans SC", "Microsoft YaHei",sans-serif',l||(e.fillStyle="#f6f5fa"),e.fillText(a,252,204,324),e.fillStyle=r;for(let s=0;s<4;s++)e.fillRect(20+s*10,183,6,37),e.fillRect(486-s*10,183,6,37);e.restore()})})}function ro(e){const t=e<8?e/8:(e-8)%4/4,a=e<8?.5:.375-Math.floor((e-8)/4)*.125;return[t+.0018,a+.0018,t+(e<8?.125:.25)-.0018,a+(e<8?.5:.125)-.0018]}function Vn(e){const t=typeof e=="number"?e-1:{start:11,ridge:12,valley:13,climb:14,descent:15}[e],a=t%4/4,n=(3-Math.floor(t/4))/16;return[a+.003,n+.0015,a+.247,n+.061]}const Wn=1024,Un=1280;function Nt(e,t,a,n){t+=896;const o=[(e+1.5)/Wn,1-(t+n-1.5)/Un,(e+a-1.5)/Wn,1-(t+1.5)/Un];return{x:e,y:t,w:a,h:n,uv:o}}const hs=Array.from({length:16},(e,t)=>Nt(t*28,0,28,40)),us=Array.from({length:4},(e,t)=>Nt(t*112,40,112,96)),ps=Nt(0,136,224,88),e0=Nt(224,136,80,88),U0=Nt(304,136,80,88),ds=Nt(384,136,64,88),vs=[Nt(448,0,128,224),Nt(576,0,128,224)],gs=Array.from({length:3},(e,t)=>Nt(704+106*t,0,106,224)),ut={covers:hs.map(e=>e.uv),stock:us.map(e=>e.uv),plants:vs.map(e=>e.uv),staff:gs.map(e=>e.uv),oak:ps.uv,hours:e0.uv,menu:U0.uv,notices:ds.uv},t0='"Noto Sans SC","Microsoft YaHei",sans-serif',Cn=["#d5bc8d","#ad4b30","#394e54","#272128","#755c45","#cec6ad","#7b3431","#355558"];function ne(e,t,a,n,o,l){e.fillStyle=t,e.fillRect(a,n,o,l)}function at(e,t,a,n,o,l,i=0){e.fillStyle=t,e.beginPath(),e.ellipse(a,n,o,l,i,0,C),e.fill()}function ba(e,t,a){const n=Cn[t%Cn.length],o=t%8===0||t%8===5?"#302421":"#ebd4a6";if(ne(e,n,0,0,28,40),ne(e,"#150c095e",2,0,2,40),ne(e,"#f9e8c494",4,0,1,40),t%3===0){at(e,t<8?"#d37b45":"#d5bc8d",17,17,6,6);for(let l=0;l<11;l++){const i=4+a()*12;ne(e,"#18141b",6+l*2,31-i,2.3,i)}}else if(t%3===1){ne(e,"#f6d9b5",7,12,17,15);for(let l=0;l<9;l++)at(e,Cn[Math.floor(a()*8)],9+12*a(),16+8*a(),1+a()*4,1+a()*2,a()*C)}else e.fillStyle=o,e.font="bold 15px "+t0,e.fillText(["行","极","光","川","月","风","夜","山"][t%8],8,22);for(const l of[6,8,32,35])ne(e,o,7,l,5+a()*12,1.3)}function wa(e,t,a){if(t===0){ne(e,"#352421",12,82,92,12),ne(e,"#1e1715",63,66,10,17),ne(e,"#141317",36,32,63,41),ne(e,"#53413a",37,32,62,2),ne(e,"#302527",48,53,38,17);for(let n=0;n<6;n++)ne(e,"#705950",52+n*4,55,2,6);e.strokeStyle="#1a1614",e.lineWidth=2,e.beginPath(),e.moveTo(73,65),e.bezierCurveTo(74,96,22,88,24,63),e.stroke(),ne(e,"#20191b",8,64,24,18),ne(e,"#d8b68b",11,56,13,12);return}if(t===1){for(const n of[4,52])for(let o=92;o>(n===4?53:26);o-=6+a()*5){const l=n+a()*6,i=37+a()*8;ne(e,Cn[Math.floor(a()*8)],l,o-11,i,12),ne(e,a()<.6?"#c4ac89":"#6f5747",l+1,o-9,i-3,8),ne(e,"#2c131e68",l+2,o-5,i*.7,1)}return}if(t===2){for(let n=6;n<100;n+=7+a()*7){const o=45+a()*30,l=6+a()*6;ne(e,Cn[Math.floor(a()*8)],n,92-o,l,o),ne(e,"#f4e2b6",n+1,98-o,l-2,3),ne(e,"#0e0c0d68",n+1,79,l-2,6)}ne(e,"#754527",1,66,110,28);for(const n of[66,78,90])ne(e,"#271916",2,n,110,2);ne(e,"#d59d65",3,67,106,2);return}ne(e,"#483225",11,89,41,6),e.strokeStyle="#392b24",e.lineWidth=5,e.beginPath(),e.moveTo(28,90),e.lineTo(18,38),e.lineTo(56,15),e.lineTo(65,23),e.stroke(),at(e,"#6d4639",66,29,21,14,-.25),at(e,"#ffe3a1",68,34,18,6,-.25),at(e,"#ccb687",90,78,9,10),at(e,"#443629",90,78,6,7),ne(e,"#dabd8d",64,64,24,28),ne(e,"#977055",84,65,5,26),at(e,"#5e4234",76,65,12,2)}function Ma(e,t,a){for(let o=0;o<19;o++){const l=23+82*a(),i=27+a()*(t?105:82)+27*Math.abs((l-64)/41);e.strokeStyle=t?"#27311f":"#392418",e.lineWidth=1+a()*3,e.beginPath(),e.moveTo(62,174),e.quadraticCurveTo(l,123,l,i),e.stroke();for(let r=0;r<9;r++){const s=r%2?1:-1,c=12+a()*(t?12:17),f=3.1+a()*(t?4:6),u=(r/8-.73)*c+a()*11,p=a()>.48+r/21;e.save(),e.translate(l+(64-l)*r*.016,i+r*4.3),e.scale(s,1),e.beginPath(),e.moveTo(0,0),e.bezierCurveTo(4,-f*1.4,c-5,u-f,c,u),e.quadraticCurveTo(c*.53,u/2+f,0,0),e.fillStyle=p?"#697432":o%2?"#1c2717":"#34421d",e.fill(),e.beginPath(),e.moveTo(0,0),e.quadraticCurveTo(c*.53,u/2-f*.77,c,u),e.strokeStyle=p?"#b99c4b":"#556035",e.lineWidth=p?1.19:.69,e.stroke(),e.restore()}}const n=e.createLinearGradient(27,0,100,0);n.addColorStop(0,"#271d17"),n.addColorStop(.32,t?"#84593d":"#a9906d"),n.addColorStop(.87,"#3f281e"),e.fillStyle=n,e.beginPath(),e.moveTo(29,166),e.lineTo(98,166),e.lineTo(89,221),e.lineTo(37,221),e.fill(),e.fillRect(27,165,73,9),ne(e,"#312216",30,173,66,3),ne(e,"#b68c5b",32,166,33,1)}function ms(e,t,a=["#302529","#362f2c","#21212a"][t]){const n=t===2?46:54,o=t===1?.23:-.1;e.fillStyle="#1b191a",e.beginPath(),e.moveTo(34,110),e.lineTo(72,110),e.lineTo(74,214),e.lineTo(61,214),e.lineTo(53,138),e.lineTo(48,214),e.lineTo(30,214),e.fill(),at(e,"#91583b",n+5,25,12,16,o),ne(e,"#67432f",n-9,29,17,19),at(e,"#1b1413",n,20,15,16,o),at(e,"#1d1815",n-6,28,9,12,o),t===2&&at(e,"#1a1615",n-9,43,12,26,.12),e.fillStyle=a,e.beginPath(),e.moveTo(33,45),e.quadraticCurveTo(57,31,70,50),e.lineTo(75,128),e.lineTo(24,127),e.closePath(),e.fill(),at(e,"#b0784b",49,41,11,1.4,-.23),at(e,"#120f13",53,45,13,2.4,-.18),ne(e,"#9b735440",62,49,2,72),e.lineCap="round";const l=t===0?76:85,i=t===0?48:t===1?71:103;e.strokeStyle="#84503a",e.lineWidth=10,e.beginPath(),e.moveTo(53,l),e.lineTo(85,i),e.stroke(),e.strokeStyle="#1b1819",e.lineWidth=15,e.beginPath(),e.moveTo(43,54),e.lineTo(46,l),e.lineTo(75,i+(l-i)*.28),e.stroke(),t===0&&ne(e,"#1a1517",80,37,5,15),t===1&&ne(e,"#c2a282",75,61,22,12),at(e,"#946444",n-6,8,6,1.5,-.4)}function ka(e){const t=be(3906),a=(n,o)=>{e.save(),e.translate(n.x,n.y),e.beginPath(),e.rect(0,0,n.w,n.h),e.clip(),o(),e.restore()};hs.forEach((n,o)=>a(n,()=>ba(e,o,t))),us.forEach((n,o)=>a(n,()=>wa(e,o,t))),vs.forEach((n,o)=>a(n,()=>Ma(e,o,t))),gs.forEach((n,o)=>a(n,()=>ms(e,o))),a(ps,()=>{ne(e,"#523120",0,0,224,88);for(let o=0;o<224;o++)ne(e,t()<.43?"#c38b4933":"#110b0a38",o,0,1,88*t()),o%21===0&&ne(e,"#170f0b",o,0,2,88);const n=e.createLinearGradient(0,0,0,88);n.addColorStop(0,"#0a0401cc"),n.addColorStop(.12,"#edb97819"),n.addColorStop(1,"#140c08cc"),e.fillStyle=n,e.fillRect(0,0,224,88)});for(const n of[e0,U0,ds])a(n,()=>{const o=n===U0,l=o?"#f8d9af":"#402423";if(ne(e,o?"#573523":"#352926",0,0,n.w,n.h),ne(e,o?"#252225":"#ddd0ac",4,4,n.w-8,n.h-8),e.fillStyle=l,e.textAlign="center",e.font="bold 13px "+t0,e.fillText(n===e0?"营业时间":o?"今日推荐":"公告",n.w/2,23),ne(e,l,11,27,n.w-22,1),n===e0)e.font="11px "+t0,e.fillText("08:00 - 02:00",n.w/2,44),e.font="bold 15px "+t0,e.fillText("营业中",n.w/2,70);else for(let i=36;i<77;i+=8)ne(e,l,11,i,15+t()*(n.w-53),1.7),ne(e,l,n.w-20,i,9,1.7)})}function xs(e,t=!1){const a=e%2*512,n=t?96:128,o=Math.floor(e/2)*n+(t?512:0);return[(a+3)/Wn,1-(o+n-3)/Un,(a+509)/Wn,1-(o+3)/Un]}function E(e,t,a,n,o,l){e.fillStyle=t,e.fillRect(a,n,o,l)}function yt(e,t,a,n,o,l,i=0){e.beginPath(),e.ellipse(a,n,o,l,i,0,2*Math.PI),e.fillStyle=t,e.fill()}function wn(e,t,a,n,o){const l=e.createRadialGradient(a,n,0,a,n,o);l.addColorStop(0,t),l.addColorStop(1,t+"00"),e.fillStyle=l,e.fillRect(a-o,n-o,o*2,o*2)}const Xe="#111425",sn="#fff5de",T0='"Noto Sans SC","Microsoft YaHei",sans-serif',un='"Barlow Condensed","Arial Narrow",sans-serif';function pn(e,t,a,n){for(let o=-3;o<=3;o++){const l=.4*o,i=14+2*(o%3);yt(e,n,t+i*Math.sin(l),a-13-i*Math.cos(l),3,i+2,l)}E(e,"#252236",t-9,a-14,18,14),E(e,"#393446",t-10,a-15,20,3)}function Aa(e,t){const[a,n,o]=Sn[t],l=t===4,i=l?Xe:o;if(E(e,l?o:t===3?"#471223":Xe,0,0,512,96),e.textAlign="center",e.textBaseline="middle",e.fillStyle=i,t===6||t===2){const r=t===6?"#f7cb96":"#ff87bc";e.fillStyle=r,e.font="bold 56px "+T0;for(let s=0;s<4;s++)e.fillText(a[s],49+s*68,49);e.font="bold 36px "+un,e.fillText(n.split("").join(" "),397,49,174);for(const s of[16,78])E(e,r,311,s,174,1);E(e,r,291,17,2,62)}else if(t===3||t===7){e.font="900 63px "+T0,e.fillText(a,177,48,262),e.font="bold 34px "+un,e.fillStyle=sn,e.fillText(n,398,50,152);for(const r of[20,326,484])E(e,i,r,28,4,40)}else if(t===1){e.font="48px Georgia,serif",e.fillStyle="#ffe6bb",e.fillText("F O G   P O R T",256,39),e.font="bold 19px "+un,e.fillText("H O T E L    •    雾 港",256,75);for(const r of[20,376])E(e,"#ffe6bb",r,73,116,1)}else{e.font='italic 900 68px "Exo 2",'+un,e.fillText(n,193,46,265),e.font="bold 27px "+T0,e.fillText(a,416,50,125),e.transform(1,0,-.32,1,16,0);for(let r=0;r<3;r++)E(e,i,21+10*r,26,6,44)}}function Sa(e,t,a,n,o){if(t===1)if(n===2)yt(e,"#593842",a+42,59,11,12),yt(e,"#fbd8a6",a+42,59,9,10),E(e,Xe,a+41,49,2,11),E(e,Xe,a+41,58,7,2);else if(n===3)E(e,Xe,a+13,44,55,34),E(e,"#7a5744",a+15,46,51,30),e.fillStyle="#f6ca96",e.font="bold 12px "+un,e.fillText("FOG PORT",a+20,65,42),pn(e,a+63,92,"#283628");else{E(e,"#462b36",a+11,30,66,66);for(const r of[14,44])E(e,"#8f665e",a+r,33,29,62);E(e,"#ffd687",a+37,22,12,5);for(const r of[35,52])E(e,"#c7a88a",a+r,48,2,44);n%2===0&&pn(e,a+14,96,"#2e4529")}else if(t===7||n%3===0)for(let r=0;r<8;r++)E(e,"#4c3036",a+6+r*10,11,4,93);else{E(e,"#341826",a+12,28,63,53);for(let r=0;r<2;r++){const s=50+r*24;for(let c=0;c<8;c++){const f=6+o()*12,u=a+16+c*7;E(e,o()<.66?"#bd7850":"#cbb887",u,s-f,5,f),E(e,"#cba373",u+1,s-f-3,3,3),E(e,"#fff1cf",u,s-f+3,5,2)}E(e,"#fba466",a+12,s,63,2)}}const l=23+n%2*9,i=t===3?"#ec3a28":"#ffbd6e";E(e,Xe,a+39,0,2,l),E(e,Xe,a+34,l-6,12,5),wn(e,i,a+40,l+9,30),yt(e,i,a+40,l+6,10,11),wn(e,"#fff7bf",a+40,l+7,10),E(e,"#633541",a+35,l+16,10,3),t===7?(pn(e,a+19,92,"#284c45"),pn(e,a+57,92,"#213937")):t===3&&n%2===0&&(yt(e,sn,a+31,88,11,6),E(e,"#a92e1c",a+20,85,22,2))}function za(e,t){for(let a=0;a<3;a++){const n=36+a*24;for(let o=0;o<3;o++){const l=t+17+o*24;yt(e,Xe,l,n,10,11),yt(e,"#aab4ca",l,n,7,8);for(let i=0;i<5;i++){const r=i*Math.PI*2/5;yt(e,"#313749",l+4*Math.sin(r),n-4*Math.cos(r),1.35,2.35,r)}}E(e,"#1c2640",t+2,n+10,82,4)}}function qa(e,t,a,n,o,l){if(E(e,Xe,a+8,24,66,46),E(e,o+"4f",a+11,27,60,40),t===0)for(let i=0;i<13;i++){const r=6+l()*27;E(e,i%4?o:sn,a+16+i*4,46-r/2,2,r)}else{e.font="bold 12px "+un,e.fillStyle=sn,e.fillText("0"+(n+1)+"  →",a+14,39),E(e,o,a+14,42,51,2);for(let i=0;i<3;i++)E(e,sn,a+14,48+i*6,18+l()*31,2)}E(e,Xe,a+24,75,34,18),E(e,"#667699",a+26,77,30,13)}function Pa(e,t,a,n,o){E(e,Xe,t+6,29,76,2);for(let l=0;l<4;l++){const i=t+7+l*17,r=[n,sn,"#344367","#8a4b59"][(a+l)%4];E(e,Xe,i+9,29,2,7);const s=59+20*o();e.fillStyle=r,e.beginPath(),e.moveTo(i+9,34),e.lineTo(i+19,38),e.lineTo(i+23,s-9),e.lineTo(i+19,s-7),e.lineTo(i+16,46),e.lineTo(i+18,s),e.lineTo(i+2,s),e.lineTo(i+5,45),e.lineTo(i,s-9),e.lineTo(i-3,s-11),e.lineTo(i,38),e.closePath(),e.fill(),E(e,"#160d374e",i+4,39,3,33),E(e,"#ffffff63",i+10,38,1,s-41)}}function Ta(e,t){const a=["#e9c28e","#b73725","#aed4ce","#865145","#f1d8b5",sn,"#ec9663","#d7733c","#554a46"];E(e,"#462b20",0,0,512,128);for(let o=0;o<10;o++){const l=6+o*50;E(e,"#8a573b",l,14,50,114),E(e,"#3c1d14",l+3,19,45,97);for(let i=0;i<7;i++){const r=32+i*14;for(let s=l+4;s<l+44;){const c=1+t()**2*3,f=6+t()*6;E(e,a[Math.floor(t()*a.length)],s,r-f,c,f),E(e,"#f8ebc4a8",s,r-f+2,c,1),c>2&&E(e,"#43212c94",s,r-4,c,1),s+=c+.4}E(e,"#ecb77e",l+1,r,47,1.6),E(e,"#391709c5",l+2,r+1.6,46,2.1)}if(wn(e,"#ffd183",l+25,17,38),E(e,"#fff2c4",l+10,16,30,1.7),E(e,"#180a0a4f",l+1,17,1.6,109),o===3||o===8)for(let i=0;i<3;i++)pn(e,l+13+i*12,119+i*4,i%2?"#526133":"#243620")}const n=e.createLinearGradient(0,0,0,128);n.addColorStop(0,"#3b2113"),n.addColorStop(.24,"#fbb46917"),n.addColorStop(.68,"#fc9a5a1a"),n.addColorStop(1,"#36170eb9"),e.fillStyle=n,e.fillRect(0,0,512,128)}function Da(e,t,a){if(t===6)return Ta(e,a);const[,,n]=Sn[t],o=t===1||t===2||t===3||t===7,l=o?"#ffbf7c":"#b6eaff";E(e,o?"#734743":"#364071",0,0,512,128);for(let i=0;i<6;i++){const r=6+84*i;wn(e,l,r+42,16,84),E(e,o?"#4c2934":"#16203a",r,8,3,100),t===2?Pa(e,r,i,"#db926e",a):o?Sa(e,t,r,i,a):t===4?za(e,r):qa(e,t,r,i,n,a)}E(e,Xe,0,0,512,9),E(e,o?"#442732":Xe,0,92,512,36),E(e,l,0,92,512,3);for(let i=0;i<9;i++){const r=i*57;o||E(e,"#f2faff",r+7,9,43,4),E(e,"#0709209f",r+4,97,3,31),(t===3||t===7)&&(E(e,Xe,r+7,105,29,7),E(e,Xe,r+19,110,5,18))}}function Ra(e,t,a){E(e,"#626262",0,0,128,128),wn(e,"#ffffff",25+a()*77,21,113),E(e,"#3a3a3a",0,0,128,7);for(const o of[7,74])E(e,"#616161",o,11,47,9),E(e,"#ffffff",o+1,12,45,6),E(e,"#e4e4e4",o+5,22,37,2);if(E(e,"#656565",0,26,128,2),t%3===0)for(let o=0;o<8;o++)E(e,"#00000036",o*17,28,3,100);else t%3===1?(E(e,"#444444",15,32,44,37),E(e,"#9f9f9f",18,35,38,31)):(E(e,"#737373",78,29,34,98),E(e,"#a8a8a8",83,32,24,46));const n=6+a()*61;if(t<3){if(E(e,"#1c1c1c",n,68,42,26),E(e,"#3a3a3a",n+17,92,8,8),E(e,"#575757",n+2,69,38,1),t!==1){const o=n<43?n+47:n-12;yt(e,"#353535",o,65,7,9),yt(e,"#272727",o,91,14,19),E(e,"#282828",o-9,95,34,4)}}else t<6?pn(e,n+17,99,"#393939"):(E(e,"#464646",n+7,52,6,47),yt(e,"#474747",n+10,49,24,9),wn(e,"#ffffff",n+10,63,35));if(t===3||t===6){E(e,"#8a8a8a",96,66,24,30);for(let o=0;o<6;o++)E(e,"#424242",98+o*4,68,2,26)}E(e,"#272727",0,99,128,6),E(e,"#393939",0,105,128,23);for(const o of[14,95])E(e,"#151515",o,104,4,24)}function Ca(e,t){return x0(Wn,Un,a=>{const n=be(7836),o=be(5986),l=(i,r,s,c,f)=>{a.save(),a.translate(i,r),a.beginPath(),a.rect(0,0,s,c),a.clip(),f(),a.restore()};for(let i=0;i<Sn.length;i++){const r=i%2*512,s=Math.floor(i/2);l(r,s*128,512,128,()=>{if(!t)return Da(a,i,n);const c=1774/2,f=887/4;a.imageSmoothingQuality="high",a.drawImage(t,i%2*c+3,s*f+3,c-6,f-6,0,0,512,128)}),l(r,512+s*96,512,96,()=>Aa(a,i)),l(i*128,1120,128,160,()=>{a.scale(1,1.25),e?a.drawImage(e,i*128,0,128,128,0,0,128,128):Ra(a,i,o)})}ka(a)})}const Ia=new to,Kt=3*256;function La(e,t){const a=e.index.array;if(a.length<=Kt)return new pt(e,t);const n=new pt(e,[t]);e.addGroup(0,a.length);const o=e.groups[0],{position:l,surface:i}=e.attributes,r=new Le,s=[];for(let c=0;c<a.length;c+=Kt){const f=new J1,u=Math.min(c+Kt,a.length);for(let p=c;p<u;p++){const h=a[p],d=i.getW(h);if(d>=32&&d<37){f.makeEmpty();break}f.expandByPoint(r.fromBufferAttribute(l,h))}s.push(f.isEmpty()?null:f.expandByScalar(4))}return n.intersectsFrustum=c=>{if(!c.intersectsObject(n))return!1;if(!n.matrixWorld.equals(Ia)||e.hasAttribute("aRibbon"))return o.start=0,o.count=a.length,!0;const{start:f,count:u}=e.drawRange;let p=Math.floor(f/Kt),h=Math.ceil(Math.min(f+u,a.length)/Kt)-1;for(;p<=h&&s[p]&&!c.intersectsBox(s[p]);)p++;if(p>h)return!1;for(;h>p&&s[h]&&!c.intersectsBox(s[h]);)h--;return o.start=p*Kt,o.count=Math.min(a.length,(h+1)*Kt)-o.start,!0},n}function So(e,t,a,n,o){const l=e.half+5;let i=0,r=-Math.PI,s=Math.PI;for(let c=a+o*9;(n-c)*o>0;c+=o*5){const f=e.nodes[c],u=f.x-t.x,p=f.z-t.z,h=Math.hypot(u,p);if(h<=l)continue;const d=Math.atan2(u,p);r===-Math.PI&&(i=d);const m=Math.asin(l/h),v=t1(i,d);if(r=Math.max(r,v-m),s=Math.min(s,v+m),r>s)return!0}return!1}function ja(e,t,a){const n=Math.round(yn(a,e.length)/e.step);for(const o of e.course.tunnels){const l=Math.round(o[0]*e.count),i=Math.round(o[1]*e.count);if(!(n-l<30||i-n<30))return So(e,t,n,l,-1)&&So(e,t,n,i,1)}return!1}const ys=`// The lens, its reflection and the light on the gutter share the same
// colours and spacing. Station and pixel width are both measured in metres.
vec3 barrierTint(float right) {
  vec3 a=uPrimary,b=uSecondary;
  if(uTheme==1.) {a=vec3(1.,.489,.118); b=vec3(.254,.89,1.);}
  if(uTheme==2.) {a=vec3(1.,.255,.135); b=vec3(.276,1.,.731);}
  if(uTheme==3.) {a=vec3(1.,.785,.535); b=vec3(.561,1.,.819);}
  if(uTheme==4.) {a=vec3(.293,.989,.76); b=vec3(1.,.529,.165);}
  return mix(a,b,right);
}

float barrierStation(float s) {
  // The road signs and mounting bolts sit at panel seams. Put the small
  // inset markers in the centre of a panel and the mountain ones on posts.
  float pitch=uTheme==3.?9.6:4.8;
  float offset=uTheme==4.?0.:2.4;
  return abs(mod(s-offset+pitch*.5,pitch)-pitch*.5);
}

float barrierLength() {
  return uTheme==0.?2.19:uTheme==2.?1.92:uTheme==1.?.31:uTheme==3.?.28:.16;
}
`,Fa=`// Trackside surfaces share the city batches. All distances passed to these
// functions are in metres, independent of the number of curve samples.
uniform sampler2D uCurb;
uniform sampler2D uStores;
uniform sampler2D uClouds;
uniform sampler2D uWeathering;
uniform samplerCube uGlassCity;

// R = pores and formwork, G = scuffed steel, B = oxidation. Two scales
// keep fine pitting legible under the larger runoff stains. Distant mips
// return neutral grey, preserving the colour of the underlying structure.
vec3 agedConcrete(vec3 color,vec2 metres,float amount) {
  vec3 surface=texture2D(uWeathering,metres/4.).rgb-.5;
  vec3 pores=texture2D(uWeathering,metres*vec2(.587,.443)+.234).rgb-.5;
  float grain=1.13*surface.r+.52*pores.r+.34*surface.g;
  float rain=smoothstep(.019,.31,surface.b+.31*pores.g);
  vec3 dirt=vec3(.198,.249,.282)*rain;
  return color*max(vec3(.202),vec3(1.)+amount*(grain-dirt));
}

vec3 agedMetal(vec3 color,vec2 metres,float amount) {
  vec3 patina=texture2D(uWeathering,metres*.25).rgb-.5;
  vec3 scratch=texture2D(uWeathering,metres.yx*.671+.113).rgb-.5;
  float strip=patina.g*.97+scratch.g*.32;
  float rust=smoothstep(.069,.366,patina.b+.44*scratch.b);
  vec3 paint=color*max(.227,1.+amount*strip);
  vec3 oxide=vec3(.919,.374,.132)*(.073+.85*dot(color,vec3(.35,.56,.09))+.26*scratch.r);
  return mix(paint,oxide,rust*.68*amount);
}
float stripAA(float d,float halfSize,float pixel) {
  return min(sat(.5+(halfSize-abs(d))/pixel),2.*halfSize/pixel);
}

float headlightSpill(vec3 p) {
  vec2 q=p.xz-uHeadlights.xy;
  float forward=dot(q,uHeadlights.zw);
  float side=abs(dot(q,vec2(uHeadlights.w,-uHeadlights.z)));
  float rise=dot(uPlane.xyz,p)-uPlane.w;
  float beam=smoothstep(.2,5.,forward)*(1.-smoothstep(10.,37.,forward));
  beam*=1.-smoothstep(.6,2.25+max(0.,forward)*.043,rise);
  return (1.-uBlackout)*beam*exp(-sq(max(0.,side-.81)/(1.4+.25*max(0.,forward))));
}

vec3 guardrail(vec3 base,vec3 world,vec3 n,vec2 uv,float dist,vec3 tint,bool metal) {
  vec2 px=max(fwidth(uv),vec2(.003));
  vec3 coarse=texture2D(uNoise,uv*vec2(.059,.137)).rgb;
  vec3 fine=texture2D(uNoise,uv*.44).rgb;
  vec3 runoff=texture2D(uNoise,uv*vec2(.193,.028)).rgb;
  float near=1.-smoothstep(27.,86.,dist);
  float day=float(uTheme==1. || uTheme==3.)*(1.-uTunnel);
  float incident=day*sunVisibility(world);
  float joint=abs(mod(uv.x+2.4,4.8)-2.4);
  float gap=stripAA(joint,.014,px.x);
  float bevel=stripAA(joint-.025,.01,px.x);
  float sun=incident*sat(dot(n,uSceneSun));
  float light=.309+.137*n.y+.248*day+.162*sun;
  vec3 c=base*(vec3(.91,.943,1.)*light+sun*vec3(.273,.118,.043));
  float streaks=smoothstep(.47,.758,runoff.g+.29*(coarse.r-.5));
  float mottling=1.+.54*(coarse.r-.5)+.41*(fine.g-.5)+.47*(fine.b-.5);
  c*=mottling*(1.-.44*streaks);
  c*=.51+.49*smoothstep(.026,.412,uv.y);
  c*=1.-.67*gap+.21*bevel;
  c*=1.-.42*exp(-abs(uv.y-.833)*21.);
  c+=vec3(.094,.072,.06)*stripAA(uv.y-.819,.008,px.y);
  // Cast-in bolt pockets sit back from the expansion seam. Dark runoff
  // continues below them rather than repeating uniform dirt on every panel.
  vec2 bolt=vec2(joint-.182,uv.y-.414);
  float aa=max(px.x,px.y);
  float recess=stripAA(length(bolt),.039,aa);
  float streak=exp(-sq((bolt.x+.04*(fine.r-.5))/.058))*smoothstep(.0,.28,uv.y)*step(uv.y,.398);
  c*=1.-.78*recess-.29*streak*coarse.r*(1.-smoothstep(10.,40.,dist));
  c+=.088*stripAA(length(bolt),.019,aa);
  float fixture=barrierStation(uv.x);
  float size=barrierLength();
  float height=uTheme==3.?.57:.662;
  float housing=stripAA(uv.y-height,.109,px.y)*stripAA(fixture,size+.069,px.x);
  float lens=stripAA(uv.y-height,.039,px.y)*stripAA(fixture,size,px.x);
  float flare=exp(-abs(uv.y-height)*10.-max(.0,fixture-size)*3.2);
  float groove=stripAA(uv.y-.19,.013,px.y);
  c*=1.-.413*groove-.28*stripAA(uv.y-.091,.017,px.y);
  if(metal) {
    float corrugation=.5+.5*cos(21.1*(uv.y-.479));
    float wash=exp(-sq((barrierStation(uv.x))*.79)-sq((uv.y-.817)*2.9));
    vec3 ray=reflect(normalize(world-cameraPosition),n)*uCityFrame;
    vec3 environment=textureLod(uGlassCity,ray,3.25).rgb;
    float shine=.52+.68*corrugation+.45*max(.0,n.y);
    c=agedMetal(c,uv,.77*near)*shine+environment*(.12+.36*corrugation)*near;
    float fastener=stripAA(length(vec2(joint-.075,uv.y-.63)),.047,aa);
    c+=vec3(.23,.23,.24)*fastener;
    // Snow caught in the trough and rolled upper edge of the steel.
    float frost=smoothstep(.52,.78,coarse.r+.37*fine.g+.19*fine.b-.27);
    float ridge=stripAA(uv.y-.535,.031,px.y)+stripAA(uv.y-.81,.038,px.y);
    c=mix(c,vec3(.27,.345,.419)*(.73+.58*fine.g),sat(ridge*frost*.92));
    lens=0.;
    flare=wash;
  } else {
    c=agedConcrete(c,uv,near*.91);
    float rim=stripAA(uv.y-height,.079,px.y)*stripAA(fixture,size+.042,px.x);
    c=mix(c,c*.47,housing);
    c*=1.-.69*rim;
    c+=vec3(.14,.147,.154)*stripAA(uv.y-height-.081,.009,px.y)*housing;
    if(uTheme==0.) {
      vec3 ray=reflect(normalize(world-cameraPosition),n)*uCityFrame;
      c+=textureLod(uGlassCity,ray,1.9).rgb*near*(.11+.29*runoff.g);
    }
  }
  if(uDanger>.5) {
    float beacon=abs(mod(uv.x+4.8,9.6)-4.8);
    vec3 reflected=vec3(.184,.076,.017)*exp(-sq(beacon/1.31)-sq((uv.y-.88)/.51));
    float beam=auroraBeam(world);
    c=c*vec3(.14,.17,.25)*passAmbient+reflected+vec3(.49,.63,.78)*beam*(.74+.38*fine.r);
  } else {
    c+=tint*(.126*flare+lens*(1.46+.41*day));
    c+=vec3(.45,.48,.51)*lens*stripAA(uv.y-height,.018,px.y);
    c+=vec3(.41,.59,.77)*headlightSpill(world)*(.47+.23*fine.r);
  }
  return c;
}

vec3 parapet(vec3 base,vec3 world,vec3 n,vec2 uv) {
  vec2 px=max(fwidth(uv),vec2(.001));
  float seam=abs(mod(uv.x+2.4,4.8)-2.4);
  float panel=stripAA(seam,.019,px.x);
  float lip=stripAA(seam-.041,.011,px.x);
  vec3 varied=texture2D(uNoise,uv*vec2(.054,.117)).rgb;
  vec3 weather=texture2D(uNoise,uv*vec2(.352,.052)).rgb;
  float run=smoothstep(.45,.79,weather.r+.35*(varied.r-.45));
  float weep=stripAA(length(vec2(seam-.39,uv.y-.183)),.059,max(px.x,px.y));
  float day=float(uTheme==1. || uTheme==3.);
  float sun=day*sat(dot(n,uSceneSun))*sunVisibility(world);
  float mixLight=.38+.21*day+.39*sun;
  vec3 concrete=base*mixLight*(.67+.33*weather.g+.36*varied.g);
  concrete*=.71+.29*smoothstep(.036,.32,uv.y);
  concrete*=1.-.43*run-.37*panel+.19*lip;
  concrete*=1.-.76*weep-.26*stripAA(uv.y-.774,.012,px.y);
  return agedConcrete(concrete,uv,.8)+vec3(.14,.088,.056)*sun;
}

vec3 paving(vec3 base,vec3 world,vec3 normal,vec2 uv) {
  vec2 px=max(fwidth(uv),vec2(.003));
  vec2 tile=uv*vec2(1.21,1.91);
  tile.x+=.5*mod(floor(tile.y),2.);
  vec2 p=abs(fract(tile+.5)-.5);
  float seed=hash21(floor(tile));
  float seam=max(stripAA(p.x,.013,px.x*1.21),stripAA(p.y,.018,px.y*1.91));
  vec3 noise=texture2D(uNoise,uv*.113).rgb;
  vec3 grain=texture2D(uNoise,uv*.585).rgb;
  vec3 c=agedConcrete(base,uv,.82)*(.185+.255*noise.r+.19*grain.g+.123*seed);
  // Raised tactile strip with drainage breaks between individual tiles.
  float strip=stripAA(uv.x-1.74,.205,px.x);
  float gap=stripAA(mod(uv.y+.21,.42)-.21,.009,px.y);
  vec2 dots=mod(uv+vec2(.045,.035),.07)-.035;
  float bump=stripAA(length(dots),.021,length(px));
  float glint=stripAA(length(dots+vec2(.008,.009)),.01,length(px));
  vec3 ochre=vec3(.626,.398,.134)*(.63+.32*grain.g+.19*bump+.24*glint);
  c=mix(c,ochre,strip);
  vec3 eye=normalize(world-cameraPosition);
  vec3 ray=reflect(eye,normal)*uCityFrame;
  ray.xz+=(grain.rb-.5)*.13;
  ray.y+=.035*(seed-.5)+.131*(grain.g-.5);
  float pool=smoothstep(.29,.63,noise.r+.26*(grain.r-.5));
  vec3 city=textureLod(uGlassCity,ray,1.3+1.57*(1.-pool)).rgb;
  c+=city*(.187+.43*pool+.41*sq(1.-sat(dot(-eye,normal))))*(1.-.58*strip);
  float window=exp(-sq((uv.x-4.82)*.294));
  float band=exp(-sq((mod(uv.y,5.63)-2.815)*.746));
  c+=vec3(.598,.321,.143)*window*(.071+.59*band)*(.352+.69*noise.r+.38*grain.b);
  c*=1.-mix(.74*seam,.53*gap,strip);
  return c*(.43+.57*smoothstep(.91,2.1,uv.x));
}

vec3 tunnelLining(float type,vec3 base,vec3 world,vec2 uv) {
  vec2 px=max(fwidth(uv),vec2(.003));
  float joint=abs(mod(uv.x+6.,12.)-6.);
  vec3 stains=texture2D(uNoise,uv*vec2(.051,.026)).rgb;
  vec3 fine=texture2D(uNoise,uv*vec2(.27,.19)).rgb;
  vec3 tint=uTheme==0.?uSecondary:uPrimary;
  vec3 c=agedConcrete(base,uv,.67)*(.77+.31*stains.r+.16*fine.b);
  float foot=0.;
  if(type==18.) {
    float y=uv.y;
    vec2 tile=vec2(1.2,.48);
    if(y>5.45) tile=vec2(2.4,1.56);
    vec2 d=abs(mod(uv+tile*.5,tile)-tile*.5);
    float seam=max(stripAA(d.x,.009,px.x),stripAA(d.y,.007,px.y));
    float spot=exp(-sq((joint-5.6)*.233)-sq((y-4.42)*.38));
    float strip=stripAA(y-2.77,.115,px.y);
    float copper=stripAA(y-3.16,.037,px.y);
    float apron=1.-smoothstep(1.29,1.34,y);
    c*=vec3(.51,.57,.73)*(.62+.46*spot)*(1.-.47*seam)*(1.-.42*apron);
    c+=tint*(.31*exp(-sq(joint*.56))+.12*exp(-abs(y-2.71)*1.5));
    c=mix(c,vec3(.065,.082,.129),strip);
    c+=tint*(stripAA(y-2.77,.047,px.y)*1.05+.58*copper);
    c+=vec3(.052,.114,.145)*exp(-sq((y-4.68)*2.42));
    c*=1.-.46*smoothstep(5.26,5.48,y)*(1.-smoothstep(5.62,6.48,y));
    foot=headlightSpill(world);
  } else {
    vec2 d=abs(mod(uv+vec2(1.5,.755),vec2(3.,1.51))-vec2(1.5,.755));
    float seam=max(stripAA(d.x,.039,px.x),stripAA(d.y,.028,px.y));
    float wash=exp(-sq((abs(uv.y)-4.18)*.36)-sq(joint*.61));
    c*=vec3(.26,.31,.43)*(.66+.57*stains.r)*(1.-.54*seam);
    c+=tint*wash*.23;
    c+=vec3(.057,.073,.094)*smoothstep(4.74,8.26,abs(uv.y));
  }
  c*=.67+.33*smoothstep(.06,.83,joint);
  if(uDanger>.5) {
    float beam=auroraBeam(world);
    c=c*vec3(.11,.13,.18)*passAmbient+vec3(.41,.52,.63)*beam;
  } else c+=vec3(.38,.49,.63)*foot;
  return c;
}

float exitStroke(vec2 p,vec2 a,vec2 b) {
  vec2 v=b-a;
  return length(p-a-v*sat(dot(p-a,v)/dot(v,v)))-.049;
}

vec3 exitPanel(vec2 uv) {
  vec2 p=vec2(uv.x*2.8,uv.y);
  float border=max(abs(uv.x-.5)*2.8-1.33,abs(p.y-.5)-.44);
  vec2 halfArrow=vec2(p.x,abs(p.y-.5));
  float arrow=min(max(halfArrow.y-.057,abs(p.x-2.17)-.36),
                  exitStroke(halfArrow,vec2(2.55,0.),vec2(2.29,.26)));
  float door=max(abs(p.x-1.49)-.139,abs(p.y-.5)-.328);
  float body=exitStroke(p,vec2(.69,.429),vec2(.841,.644))-.032;
  float arms=min(exitStroke(p,vec2(.42,.48),vec2(.61,.655)),
                 exitStroke(p,vec2(.59,.655),vec2(.84,.655)));
  arms=min(arms,exitStroke(p,vec2(.84,.655),vec2(1.125,.49)));
  float legs=min(exitStroke(p,vec2(.69,.43),vec2(.94,.345)),
                 exitStroke(p,vec2(.94,.345),vec2(1.06,.192)));
  legs=min(legs,exitStroke(p,vec2(.69,.43),vec2(.5,.216)));
  legs=min(legs,exitStroke(p,vec2(.5,.216),vec2(.292,.216)));
  float runner=min(length(p-vec2(.947,.781))-.089,min(body,min(arms,legs)));
  float d=min(min(door,runner),min(arrow,-border));
  float aa=max(.01,fwidth(d)*.68);
  return mix(vec3(1.,1.24,1.07),vec3(.018,.49,.224),smoothstep(-aa,aa,d));
}

// The pass markers are a single face per post. Resolve the stamped surround,
// screws and prismatic inserts only when their footprint is large enough.
vec3 snowMarker(vec3 tint,vec3 world,vec2 uv,float dist) {
  vec2 p=(uv-.5)*vec2(.36,.153);
  vec2 aa=max(vec2(.0002),fwidth(p));
  float near=1.-smoothstep(3.5,19.,dist);
  vec3 glow=tint*vec3(1.91,1.63,1.39);
  vec2 edge=abs(p)-vec2(.127,.038);
  float d=max(edge.x,edge.y);
  float px=max(aa.x,aa.y);
  float lens=1.-smoothstep(-px,px,d);
  vec2 cell=p*vec2(88.,107.);
  cell.x+=.5*mod(floor(cell.y),2.);
  vec2 facet=abs(fract(cell)-.5);
  float spark=1.-smoothstep(.17,.49,facet.x+facet.y*.65);
  spark*=1.-smoothstep(.002,.009,px);
  float bolt=length(vec2(abs(p.x)-.157,p.y));
  float screw=stripAA(bolt,.01,px);
  vec3 metal=vec3(.088,.093,.105)+.166*stripAA(d-.013,.003,px)+screw*(.28-.19*stripAA(p.y,.0016,px));
  float shine=.701+.353*spark+.365*auroraBeam(world);
  vec3 panel=mix(metal,tint*shine+vec3(.16)*spark,lens);
  return mix(glow,panel,near);
}

vec3 trackSurface(float type,vec3 base,vec3 world,vec3 normal,vec2 uv,float dist) {
  vec3 c=base;
  if(type==14.) c=paving(base,world,normal,uv);
  else if(type==39.) c=parapet(base,world,normal,uv);
  else if(type==70.) c=snowMarker(base,world,uv,dist);
  else if(type==16. || type==17. || type==37. || type==38.)
    c=guardrail(base,world,normal,uv,dist,barrierTint(float(type==17. || type==38.)),type>=37.);
  else if(type==18. || type==19.) c=tunnelLining(type,base,world,uv);
  else if(type==22.) c=exitPanel(uv);
  else if(type==23.) {
    vec4 leaf=texture2D(uCurb,uv);
    if(leaf.a<.39) discard;
    float sky=smoothstep(2.2,6.1,world.y);
    vec3 neon=mix(uPrimary,uSecondary,.5+.5*sin(world.x*.176+world.z*.124));
    c=base*(.23+.92*leaf.r)*(.67+.46*sky);
    c+=neon*(.026+.18*sky)*leaf.r*leaf.r;
  } else if(type==24.) c=base*texture2D(uCurb,uv).rgb;
  else if(type==25.) {
    // Ridges on the far side of Ember Bay. The gullies twist down the
    // slopes, leaving a narrow warm edge on the shoulders facing the sun.
    vec2 slope=world.xz+vec2(.17,1.52)*world.y;
    vec2 rock=texture2D(uNoise,slope*.0064).rg;
    vec2 channels=texture2D(uNoise,world.xz*.016+rock*.17+world.y*vec2(.008,-.006)).rg;
    float valley=smoothstep(.32,.637,rock.r+.46*(channels.g-.5));
    float face=sat(1.14*dot(normal,uSceneSun)+1.43*(rock.g-.52)+1.27*(channels.r-.54));
    float light=face*(.48+.52*valley);
    c=base*(.39+.52*channels.r+.42*valley)+vec3(.47,.248,.124)*light;
    c+=vec3(.089,.062,.085)*(1.-smoothstep(-6.,33.,world.y));
  } else if(type==26.) {
    vec2 p=world.xz*.012+world.y*vec2(-.016,.021);
    vec2 stratum=texture2D(uNoise,p).rg;
    vec2 fault=texture2D(uNoise,p*2.27+.25*stratum).rg;
    vec2 brush=texture2D(uNoise,world.xz*.094+.13*fault).rg;
    float face=sat(dot(normal,uSceneSun)+1.52*(stratum.r-.5)+.86*(fault.r-.5));
    float dry=smoothstep(-11.,-7.,world.y+1.6*stratum.y+2.1*(brush.r-.5));
    c=base*(.19+.83*fault.r+.36*dry)+vec3(.41,.21,.116)*face;
    float scrub=smoothstep(.24,.75,dot(normal,-uGravity)+brush.g-.52)*smoothstep(-2.,6.,world.y+11.*stratum.r);
    vec3 thicket=mix(vec3(.039,.077,.079),vec3(.147,.164,.094),smoothstep(.31,.67,brush.r));
    c=mix(c,thicket*(.08+1.61*fault.x)+vec3(.166,.114,.061)*face,scrub);
  } else if(type==27.) {
    vec2 px=max(fwidth(uv),vec2(.002));
    vec2 grit=texture2D(uNoise,uv*.088).rg;
    float edge=stripAA(uv.x-33.7,.088,px.x)+stripAA(uv.x-37.5,.088,px.x);
    float joint=stripAA(mod(uv.y,3.6)-1.8,.027,px.y);
    float wet=smoothstep(.43,.67,grit.r+.16*(grit.g-.5));
    vec3 reflected=textureLod(uGlassCity,reflect(normalize(world-cameraPosition),vec3(0.,1.,0.)),3.9).rgb;
    c=base*(.46+.31*grit.g-.33*joint)+reflected*wet*.37+vec3(.51,.312,.101)*edge;
  } else if(type==21.) {
    // Fine mesh below the top rail fades away as soon as the individual
    // wires are too thin to resolve, avoiding a flickering horizon.
    vec2 p=vec2(uv.x+uv.y,uv.x-uv.y)*4.2;
    float wire=min(abs(fract(p.x)-.5),abs(fract(p.y)-.5));
    float resolvable=1.-smoothstep(.14,.52,max(fwidth(p.x),fwidth(p.y)));
    if(wire>=.047*resolvable) discard;
    c=base*(.42+.14*sunVisibility(world));
  }
  return c;
}
`,Va=`// The port uses one draw per quay. The U range identifies the exposed face
// of each freight box, so even a shipload of short corrugations costs a quad
// per wall. Filter them away as the crane recedes in the rear-view mirror.
vec3 freightSkin(vec3 paint,vec2 uv,float sun,float grain) {
  bool door=uv.x>3.5;
  vec2 p=vec2(uv.x-(door?4.:2.),uv.y);
  vec2 px=max(fwidth(p),vec2(.0001));
  vec2 edge=min(p,1.-p);
  float band=stripAA(edge.y,.054,px.y);
  float upright=stripAA(edge.x,door?.054:.012,px.x);
  float rim=max(band,upright);
  float phase=p.x*(door?8.:35.);
  float coverage=1.-smoothstep(.24,.67,px.x*(door?8.:35.));
  float flute=sin(phase*2.*PI)*coverage*(1.-rim);
  vec3 c=paint*(.94+.16*rim+flute*(.22+.36*sun));
  c*=.68+.32*smoothstep(.0,.17,p.y);
  c*=1.-.38*stripAA(edge.y-.061,.012,px.y);
  float socket=stripAA(edge.y-.043,.021,px.y)*stripAA(edge.x-(door?.038:.009),door?.022:.006,px.x);
  c*=1.-.81*socket;
  if(door) {
    float handle=abs(abs(p.x-.5)-.25);
    float rod=stripAA(handle-.137,.013,px.x);
    c*=1.-.61*stripAA(p.x-.5,.023,px.x);
    c=mix(c,vec3(.42,.395,.35),rod);
  }
  vec2 mark=abs(p-vec2(.088,.767));
  float label=stripAA(mark.x,.04,px.x)*stripAA(mark.y,.091,px.y);
  float stencil=stripAA(mod(p.y,.041)-.021,.009,px.y);
  return mix(c,vec3(.81,.773,.71),label*(.36+.27*stencil+.36*grain));
}

// Local coordinates keep seams, flaking paint and the tidal stain attached
// to their original geometry when Dream Race rolls the whole bay.
vec3 harbourSurface(vec3 base,vec3 local,vec3 world,vec3 n,vec2 uv,float dist) {
  float up=dot(n,-uGravity);
  vec2 face=abs(up)>.993?local.xz:vec2(local.x+.79*local.z,local.y+.31*local.z);
  vec3 grain=texture2D(uNoise,face*.117).rgb;
  vec3 grit=texture2D(uNoise,face*.79).rgb;
  vec2 run=texture2D(uNoise,vec2(face.x*.23,local.y*.024)).rg;
  float direct=sat(dot(n,uSceneSun))*sunVisibility(world);
  float steel=float((uv.x>6.5 && uv.x<9.5) || (uv.x>11.5 && uv.x<13.5));
  float wear=.52*grain.x+.23*grain.y+.25*run.x;
  vec3 c=base;
  if(uv.x>15.5) {
    // Stagger the plate joints down the hull. Use the keel datum for
    // draft marks and the actual sea plane for the fouled boot stripe.
    vec2 hull=vec2((uv.x-16.)*115.,local.y+11.);
    vec2 aa=max(fwidth(hull),vec2(.002));
    float course=floor(hull.y/2.18);
    float weld=stripAA(mod(hull.y+1.09,2.18)-1.09,.028,aa.y);
    float seam=stripAA(mod(hull.x+course*3.44,8.9)-4.45,.019,aa.x);
    float draft=stripAA(abs(hull.x-57.)-54.5,.19,aa.x);
    float scale=stripAA(mod(hull.y,.32)-.16,.055,aa.y);
    float saltLine=1.-smoothstep(.1,2.37,hull.y+.75*(grain.y-.5));
    float trail=smoothstep(.57,.69,run.x+.34*(grit.r-.5));
    c=agedMetal(c,vec2(hull.x,hull.y*.77),.72);
    c*=1.08+.25*(grain.r-.5)-.32*max(seam,weld)-.36*saltLine;
    c=mix(c,vec3(.39,.144,.063),.47*trail);
    c+=vec3(.64,.615,.554)*draft*scale*(1.-smoothstep(4.,5.,hull.y));
    c+=vec3(.35,.29,.235)*stripAA(hull.y-2.34,.078,aa.y);
  } else if(uv.x<1.5 || uv.x>13.5) {
    // Cold joints between lifts and small form-tie sockets. The tide mark
    // follows the actual water plane (seaLevel = -11 m), not the road grade.
    vec2 seam=vec2(face.x,local.y);
    vec2 px=max(fwidth(seam),vec2(.003));
    vec2 joint=abs(mod(seam+vec2(.86,1.36),vec2(1.72,2.72))-vec2(.86,1.36));
    float groove=max(stripAA(joint.x,.017,px.x),stripAA(joint.y,.028,px.y));
    float tie=stripAA(length(joint-vec2(.18,.19)),.035,max(px.x,px.y));
    float stain=smoothstep(.39,.676,run.x+.16*(grain.y-.5));
    c*=1.-(.36*groove+.57*tie+.21*stain)*(1.-abs(up));
    c*=.46+.54*smoothstep(-11.,-8.8,local.y+2.53*(run.y-.44));
    c=agedConcrete(c,face,.72)*(.79+.23*grain.g+.17*grit.b);
    if(uv.x>13.5) {
      // A slotted service drain and an expansion joint between anchorages.
      vec2 p=vec2((uv.x-14.)*6.,uv.y*2.94);
      vec2 aa=max(fwidth(p),vec2(.0001));
      float drain=stripAA(p.y-.45,.207,aa.y);
      float slots=stripAA(mod(p.x,.074)-.037,.021,aa.x);
      float ribs=stripAA(mod(p.y,.091)-.045,.008,aa.y);
      float joint=stripAA(min(p.x,6.-p.x),.013,aa.x);
      c*=1.-.69*joint;
      c=mix(c,vec3(.17,.154,.165)*(.84-.68*slots+.64*ribs),drain);
      c+=vec3(.214,.154,.113)*stripAA(abs(p.y-.45)-.204,.014,aa.y);
    }
  } else if(uv.x<5.5) {
    c=freightSkin(agedMetal(c,face,.52),uv,direct,grain.y);
  } else if(uv.x<9.5) {
    float orange=smoothstep(.35,.72,base.r-base.b);
    float salt=max(.81*orange,float(uv.x>6.5 && uv.x<7.5));
    c=agedMetal(c,face,.29+.56*salt);
    float chips=.22*(grain.g-.5)+.19*(grit.g-.5)+.18*(grit.b-.5);
    float rust=smoothstep(.606-.069*salt,.74-.12*salt,wear+.24*(run.y-.5)+chips);
    c=mix(c,vec3(.22,.087,.04),rust*(.46+.32*salt));
    c+=vec3(.39,.24,.136)*smoothstep(.06,.16,chips)*salt;
    if(steel>.5) c*=.63+.33*grit.r+.38*grit.b;
    if(orange>.0) {
      // Rust blooms under the welds and runs vertically across the paint.
      // Vary the pits independently from the wide streaks on the columns.
      vec2 fleck=texture2D(uNoise,face*.49).rg;
      vec2 runoff=texture2D(uNoise,vec2(face.x*.91,local.y*.057)).rg;
      float flake=smoothstep(.594,.743,runoff.r+.46*(fleck.g-.5));
      float drip=smoothstep(.44,.64,run.x+.26*(fleck.r-.5));
      float stainMask=smoothstep(.45,.67,runoff.g+.13*(grain.g-.5));
      c*=1.-(.45*flake+.34*drip*stainMask)*orange;
      c+=vec3(.297,.166,.065)*orange*smoothstep(.61,.82,fleck.r)*rust;
    }
    // Spiral lay of the individual wires. Fade before a strand becomes
    // narrower than a pixel and the whole fan starts shimmering.
    if(uv.x>7.5) {
      float strand=(uv.x-.63*uv.y)*14.;
      float visible=1.-smoothstep(.16,.58,fwidth(strand));
      float wire=(uv.x-.94*uv.y)*87.;
      float braid=sin(2.*PI*wire)*(1.-smoothstep(.18,.59,fwidth(wire)));
      float furrow=sq(.5+.5*sin(2.*PI*strand));
      c*=1.+visible*(.16-1.05*furrow+.24*braid);
    }
  } else if(uv.x<11.5) {
    // Basalt is darkest just above the water. An irregular capillary
    // fringe makes neighbouring stones read as a single breakwater.
    float dry=smoothstep(-11.,-8.7,local.y+.74*(grain.x+run.y-.89));
    c=agedConcrete(c,face,.55)*(.38+.67*dry+.43*(grain.y-.5));
    c+=vec3(.079,.065,.054)*smoothstep(.55,.7,wear);
  } else {
    vec2 p=(abs(uv-vec2(12.5,.5))-vec2(.375,.404))*vec2(.928,1.114);
    float d=length(p);
    float aa=max(.0001,fwidth(d));
    float nut=max(abs(p.x),dot(abs(p),vec2(.5,.866)));
    c=agedMetal(c,face,.82);
    c*=1.-.84*stripAA(d,.087,aa)+.36*stripAA(d-.081,.006,aa);
    c+=vec3(.19,.181,.163)*stripAA(nut,.057,aa);
    c+=vec3(.44,.39,.34)*stripAA(nut-.053,.005,aa);
    c*=1.-.52*stripAA(d,.033,aa);
  }
  float textureFade=1.-smoothstep(74.,221.,dist);
  c*=1.+(.13+textureFade)*1.12*(wear-.52);
  float west=dot(n,cross(uSceneSun,-uGravity));
  vec3 ambient=vec3(.475,.486,.571)*(.96+.32*up+.17*west);
  vec3 key=vec3(.89,.565,.322)*direct;
  vec3 view=normalize(cameraPosition-world);
  float rim=1.-sat(dot(view,n));
  float spec=pow(sat(dot(reflect(-view,n),uSceneSun)),mix(24.,68.,steel));
  float amber=smoothstep(-.2,.39,dot(n,uSceneSun));
  return c*(ambient+key)+vec3(1.,.73,.49)*spec*direct*(.065+.54*steel)
         +(vec3(.104,.113,.155)*steel+vec3(.191,.093,.027)*amber+vec3(.041,.039,.047))*rim*rim;
}
`,Wa=`// Latitude/longitude and sun heading match the cloud dome. A rougher pane
// sees the same sky with a broader footprint. The probe contains the
// towers opposite the glass and is unbound during its own capture.
vec3 glassDaylight(vec3 r,float lod) {
  vec2 sun=normalize(uSun.xz);
  float heading=atan(r.z*sun.x-r.x*sun.y,dot(r.xz,sun)+.000001)/(2.*PI);
  float latitude=asin(clamp(r.y,0.,1.))*(2./PI);
  vec2 pitch=latitude*mix(vec2(.0705,.135)/max(.02,asin(uSun.y)),vec2(1.),smoothstep(.1,1.,latitude));
  vec3 high=textureLod(uClouds,vec2(.6011+heading,pitch.x),lod).rgb;
  float low=textureLod(uClouds,vec2(.7009+heading,pitch.y),lod).g;
  float cloud=smoothstep(.33,.76,mix(high.r,low,.64));
  vec3 dome=mix(vec3(.36,.372,.53),vec3(.971,.798,.821),cloud);
  dome+=(high.b-.5)*vec3(.19,-.09,-.33);
  return mix(horizonLight(r),dome,smoothstep(.012,.083,r.y));
}

// Figures and the handrail are set behind the structural glass, so a
// passing camera sees the columns slide over the occupants of the bridge.
float galleryFigures(vec2 p,vec2 px) {
  float slot=floor(p.x*.25);
  float seed=hash21(vec2(slot,6.1));
  float x=4.*(fract(p.x*.25)-.5)+1.47*(seed-.5);
  float y=p.y*(.94+.14*seed);
  float head=stripAA(length(vec2(x*.3,y-.286)),.022,px.y);
  float coat=stripAA(x-.02,.11,px.x)*stripAA(y-.204,.065,px.y);
  float legs=stripAA(abs(x)-.062,.032,px.x)*stripAA(y-.083,.067,px.y);
  return step(.42,seed)*max(head,max(coat,legs));
}

// One panel per UV cell with continuous floor numbers around corners.
// The upper range of V is the cladding family defined in skyline.ts.
vec3 skywayGlass(vec3 base,vec3 n,vec2 uv,vec3 eye,float direct,bool gallery) {
  vec2 px=max(fwidth(uv),vec2(.00035));
  vec2 cell=floor(uv),q=fract(uv);
  vec2 edge=min(q,1.-q);
  float panel=hash21(cell);
  float office=hash21(floor(uv*vec2(.25,1.)));
  float floorTint=hash21(vec2(0.,cell.y));
  float style=floor(uv.y/256.);
  float masonry=float(style==1.);
  float fine=1.-smoothstep(.22,.83,max(px.x,px.y));

  // The rolled city and its probe share a horizon. Each insulated glass
  // unit reflects a slightly different piece of the warm dawn sky.
  vec3 up=-uGravity,side=cross(up,n);
  // Sealed units bow slightly under pressure and lean independently. The
  // changes are most visible where a reflected edge crosses a vertical joint.
  vec2 tilt=vec2(office-.5,panel-.5)*vec2(.013,.026);
  tilt+=(q-.5)*(.012+.014*panel);
  vec3 mirror=normalize(n+(side*tilt.x+up*tilt.y)*fine);
  vec3 r=reflect(-eye,mirror)*uCityFrame;
  float facing=sat(dot(eye,n));
  float rim=sq(1.-facing);
  float roughness=1.-fine+.67*masonry+.39*panel;
  vec3 city=textureLod(uGlassCity,r,.39+1.38*roughness).rgb;
  vec3 sky=glassDaylight(r,1.38+1.82*roughness);
  float peach=pow(sat(dot(normalize(r.xz+vec2(.0001)),normalize(uSun.xz))),7.);
  vec3 window=base*(.087+.128*panel)+city*(.285+.23*rim)+sky*(.104+.27*rim);
  if(style==2.) window*=vec3(.73,1.,.93);
  if(style==3.) window*=vec3(1.08,.96,.88);
  if(style==4.) window+=.18*(city-.31);
  window*=1.-.45*masonry;
  window*=vec3(.78,.857,1.)*(.82+.16*floorTint+.23*panel);
  window+=vec3(1.,.45,.25)*(.056*direct+peach*exp(-abs(r.y-uSun.y)*3.1)*(.066+.49*direct));
  window+=direct*vec3(1.16,.655,.264)*pow(sat(dot(r,uSun)),197.);

  // Project a continuous ceiling and work surface across adjacent windows.
  // A view from street level reveals the soffit instead of the floor.
  vec2 slope=-vec2(dot(eye,side),dot(eye,up))/max(.065,facing);
  vec2 ray=slope*vec2(2.05,.88);
  float depth=min(1.,abs(step(.0,ray.y)-q.y)/max(.001,abs(ray.y)));
  vec2 back=vec2(uv.x,q.y)+ray*depth;
  float ceiling=step(.999,back.y);
  float tube=stripAA(abs(fract(depth*2.)-.5),.093,max(px.y,.014));
  tube*=smoothstep(.031,.12,abs(fract(back.x*.53)-.5));
  float desk=stripAA(back.y-.306,.022,px.y);
  float divider=stripAA(fract(back.x*.5)-.5,.022,px.x);
  float ledge=stripAA(q.y-.258,.012,px.y);
  float drop=.11+.89*hash21(vec2(floor(uv.x*.5),cell.y)+15.7);
  float blind=smoothstep(drop-.016,drop+.016,q.y)*step(.49,panel);
  float slats=.51+.49*cos(163.3628*q.y)*(1.-smoothstep(.014,.041,px.y));
  float lit=step(.816-.04*masonry,office+.144*(floorTint-.5)+.118*(panel-.5));
  vec3 warm=mix(vec3(.86,.794,.705),vec3(1.,.64,.273),smoothstep(.12,.68,floorTint));
  vec2 span=vec2(.0625,.125);
  vec2 cellUV=vec2(fract(back.x*.5),back.y);
  float room=hash21(vec2(floor(back.x*.5),cell.y)+vec2(11.2,3.4));
  vec2 tile=(clamp(cellUV,.028,.972)+vec2(floor(8.*room),0.))*.125;
  float furniture=textureGrad(uStores,tile,dFdx(uv)*span,dFdy(uv)*span).r;
  float interior=mix(furniture,.23+.93*tube,ceiling)-.087*desk-.24*divider;
  interior=mix(interior,.18+.16*slats,blind);
  if(gallery) {
    vec3 beyond=-eye*uCityFrame;
    vec3 through=mix(textureLod(uGlassCity,beyond,1.6).rgb,horizonLight(beyond),.44);
    vec2 hall=vec2(uv.x,q.y)+slope*vec2(1.5,.43);
    float rear=stripAA(fract(hall.x)-.5,.033,px.x);
    float rail=stripAA(fract(uv.x*1.6)-.5,.028,px.x*1.6)*step(q.y,.259);
    float passer=galleryFigures(hall,px)*float(cell.y==0.);
    window=window*.58+through*(.47-.17*rear);
    window+=vec3(1.,.73,.429)*(.041+.28*interior+.61*tube*ceiling-.23*ledge-.19*rail);
    window*=1.-.77*passer;
  } else {
    float power=(.54+.39*panel)*(1.-.48*rim);
    window*=1.-.28*lit;
    window+=warm*(.021+.039*panel+lit*power)*interior;
    window+=vec3(.056,.052,.057)*blind*(.46+slats);
  }
  vec3 frame=base*(.34+.43*direct)+vec3(.033,.041,.064);
  float jamb=stripAA(edge.x,.027,px.x);
  float cap=stripAA(edge.y,.014,px.y);
  float sill=stripAA(q.y-.069,.051,px.y);
  float lip=stripAA(q.x-.034,.008,px.x);
  window=mix(window,frame*.55,max(cap,jamb)*.96);
  window=mix(window,frame,sill*(gallery?.37:.68));
  window+=vec3(.19,.128,.091)*lip*(.49+direct);
  if(style==1.) {
    float pier=stripAA(mod(uv.x+2.,4.)-2.,.22,px.x);
    float lintel=stripAA(q.y-.119,.122,px.y);
    float drip=stripAA(q.y-.237,.021,px.y);
    vec3 cladding=base*vec3(.58,.58,.64)*(.84+.17*panel+.14*direct);
    window=mix(window,cladding*(1.-.6*drip),masonry*max(pier,lintel));
  } else if(style==2. || style==5.) {
    // Recessed ribbons of glass beneath projecting metal sunshades.
    float width=style==2.?.075:.126;
    float spandrel=stripAA(q.y-width,width,px.y);
    float underside=stripAA(q.y-.943,.057,px.y);
    float edgeLight=stripAA(q.y-2.*width,.017,px.y);
    window*=1.-.55*underside;
    window=mix(window,frame*.89+.073*sky,spandrel);
    window+=vec3(.138,.137,.16)*edgeLight*(.95+direct);
  } else if(style==3. || style==4.) {
    float spacing=style==3.?2.:3.;
    float div=mod(uv.x+.5*spacing,spacing)-.5*spacing;
    float rib=stripAA(div,.082,px.x);
    float glint=stripAA(div-.059,.019,px.x);
    window=mix(window,frame*.66,rib);
    window+=vec3(.259,.219,.173)*glint*(.77+direct);
  }
  return mix(.38*base+.13*city+.14*sky+.081*warm,window,fine);
}

// Negative heights are in metres below the viaduct's edge.
vec3 skywayConcrete(vec3 tint,vec2 uv,float direct) {
  vec2 px=max(fwidth(uv),vec2(.001));
  vec2 joint=abs(mod(uv+vec2(1.2,1.85),vec2(2.4,3.7))-vec2(1.2,1.85));
  float groove=max(stripAA(joint.x,.013,px.x),stripAA(joint.y,.023,px.y));
  float tie=stripAA(length(joint-vec2(.215,.28)),.052,max(px.x,px.y));
  float stains=texture2D(uNoise,uv*vec2(.43,.015)).r;
  vec2 grit=texture2D(uNoise,uv*vec2(.104,.037)).rg;
  float lip=1.-smoothstep(2.65,4.17,-uv.y);
  float runoff=smoothstep(.49,.73,stains+.13*(grit.r-.5));
  vec3 cement=tint*vec3(.62,.62,.71)*(.55+.31*grit.r+.22*grit.g+.25*stains-.39*groove-.38*tie);
  cement*=1.-lip*.27-runoff*.19;
  return agedConcrete(cement,uv,.76)+vec3(.23,.13,.077)*direct;
}

// Ring side plates, internal light trays and outer skins use the same
// angular stations. The seams line up on the radiused returns as well.
vec3 skywaySteel(vec3 tint,vec3 n,vec2 uv,vec3 eye,float direct) {
  vec2 px=max(fwidth(uv),vec2(.001));
  vec2 iron=texture2D(uNoise,uv*vec2(.104,.037)).rg;
  float v=uv.y;
  float joint=abs(fract(uv.x+.5)-.5);
  float seam=stripAA(joint,.011,px.x);
  float lane=v>=4.?v-4.:v>=2.?v-2.:v;
  float edge=min(lane,1.-lane);
  float flange=stripAA(edge,.035,px.y);
  float bolt=stripAA(length(vec2(joint-.03,(edge-.09)*.38)),.013,max(px.x,px.y*.38));
  vec3 r=reflect(-eye,n)*uCityFrame;
  vec3 probe=textureLod(uGlassCity,r,3.2).rgb;
  float glint=pow(sat(dot(r,uSun)),41.);
  vec3 steel=vec3(.24,.241,.302)*(.77+.34*iron.r+.21*iron.g)+.23*probe;
  steel=agedMetal(steel,uv*vec2(2.82,v>=2.?1.73:.94),.48);
  steel+=vec3(.26,.153,.087)*direct*(1.+2.44*glint);
  float dirt=stripAA(joint,.043,px.x)*smoothstep(.39,.7,iron.r);
  steel*=max(.12,1.-.58*seam-.51*bolt-.32*flange-.26*dirt);
  float slot=v>=2.?joint-.5:lane-.213;
  float aa=v>=2.?px.x:px.y;
  float width=v>=2.?.055:.125;
  float limit=v>=4.?0.:v>=2.?smoothstep(.062,.12,edge):1.-stripAA(joint,.018,px.x);
  float gasket=stripAA(slot,width+.038,aa);
  float glass=stripAA(slot,width,aa);
  float aperture=v>=2.?1.:.42+.58*smoothstep(.21,.85,dot(eye,n));
  vec3 emission=tint*(1.02+.18*iron.g)*aperture;
  steel*=1.-.58*gasket*limit;
  return steel+emission*limit*(.86*glass+.28*exp(-abs(slot)*8.));
}

// One pivot plate per truss joint. The fasteners disappear before the
// diagonal beam becomes a pixel wide at a distance.
vec3 skywayJoint(vec3 tint,vec2 uv,float direct) {
  vec2 off=uv-vec2(.5,6.5);
  float px=max(.003,length(fwidth(off)));
  float radius=length(off);
  float rim=stripAA(radius-.44,.026,px);
  float head=length(abs(off)-.193);
  float bolt=stripAA(head,.099,px);
  float bevel=stripAA(head-.071,.012,px);
  return tint*(.64-.56*rim-.51*bolt+.91*bevel+.15*(1.-off.y)+.32*direct);
}

// The tiny traffic below the course is projected onto its own road surface
// in metres. Weather time also freezes when reduced motion is selected.
vec3 lowerTraffic(vec3 base,vec2 uv) {
  vec2 px=max(fwidth(uv),vec2(.017));
  vec3 color=base*.74;
  float along=uv.x,across=uv.y+8.,phase=0.;
  if(uv.y<-720.) {
    vec2 p=uv+vec2(0.,2048.);
    vec2 road=mod(p+36.,72.)-36.;
    bool horizontal=abs(road.y)<abs(road.x);
    along=horizontal?p.x:p.y;
    across=horizontal?road.y:road.x;
    phase=48.*hash21(vec2(round((horizontal?p.y:p.x)/72.),horizontal?1.:.0));
    if(!horizontal) px=px.yx;
    float margin=stripAA(across,7.9,px.y);
    float lot=hash21(floor(p/72.));
    float grove=texture2D(uNoise,p*.027).r;
    float sidewalk=stripAA(abs(across)-9.,1.1,px.y);
    vec3 garden=vec3(.087,.146,.123)*(.47+grove*1.03+.18*lot);
    color=mix(garden+.141*sidewalk,color,margin);
    float crossing=stripAA(max(abs(road.x),abs(road.y))-9.48,1.29,px.x);
    float stripes=stripAA(fract(across)-.5,.27,px.y);
    color+=.34*crossing*stripes*margin;
    across*=.52;
    px.y*=.52;
  }
  float verge=stripAA(abs(across)-3.55,.16,px.y);
  float lane=stripAA(across,.117,px.y)*stripAA(mod(along,8.)-4.,2.,px.x);
  color+=vec3(.22,.207,.176)*(lane+verge);
  float traffic=along-sign(across)*uWeatherTime*9.5+sign(across)*13.+phase;
  float d=mod(traffic+24.,48.)-24.,side=abs(across)-1.87;
  float body=stripAA(d,2.31,px.x)*stripAA(side,.93,px.y);
  float roof=stripAA(d,1.09,px.x)*stripAA(side,.72,px.y);
  float lamps=stripAA(abs(d)-2.04,.16,px.x)*stripAA(abs(side)-.53,.26,px.y);
  color*=1.-.63*body+.53*roof;
  color+=mix(vec3(1.67,.32,.134),vec3(1.86,1.4,.86),step(.0,across*d))*lamps;
  float street=stripAA(mod(along+sign(across)*6.,24.)-12.,.42,px.x)*stripAA(abs(across)-3.85,.28,px.y);
  return color+vec3(1.37,.74,.39)*street;
}

vec3 skyway(float type,vec3 base,vec3 world,vec3 n,vec2 uv,vec3 eye) {
  float direct=sat(dot(uSceneSun,n))*sunVisibility(world);
  vec3 color=base;
  if(type==46.) {
    if(uv.y<0.) color=skywayConcrete(base,uv,direct);
    else if(uv.y>5.5) color=skywayJoint(base,uv,direct);
    else color=skywaySteel(base,n,uv,eye,direct);
  } else if(uv.y<0.) color=lowerTraffic(base,uv);
  else {
    color=skywayGlass(base,n,uv,eye,direct,type==45.);
    // A second bank lies between the elevated road and the blocks beyond.
    // Its height varies across the city. In Dream Race both the bank and
    // the reflection move with the district rather than with the driver.
    vec3 p=(world-uCityShift)*uCityFrame;
    float d=length(world-cameraPosition);
    if(p.y<108. && d>57.) {
      vec2 uvw=p.xz*.00119+uWeatherTime*vec2(.00018,.00013);
      float bank=textureLod(uNoise,uvw,1.).r;
      float billow=textureLod(uNoise,uvw*5.4+.031+p.yy*vec2(.0031,-.002),1.).r;
      float mist=smoothstep(.322,.578,bank+.46*(billow-.5));
      float altitude=35.+72.*(bank-.46)+27.*(billow-.51);
      float cover=exp(-sq((p.y-altitude)*.041))*(1.-smoothstep(69.,108.,p.y));
      float scattering=mist*cover*smoothstep(57.,225.,d);
      vec3 haze=mix(vec3(.683,.668,.782),horizonLight(-eye*uCityFrame),.39);
      color=mix(color,haze,.67*scattering);
    }
  }
  return color;
}
`,Ua=`// The shelter belongs to the opaque street batch. Leave the clear areas of
// each pane open and draw only the rain, sealant and reflected light ribbons.
// UVs are metres on the glass, so the drops follow the curved roof as well.
vec3 rainScreen(vec3 base,vec3 world,vec3 normal,vec2 uv,float dist) {
  vec3 view=normalize(cameraPosition-world);
  vec3 ray=reflect(-view,normal)*uCityFrame;
  float rim=1.-sat(dot(normal,view));
  vec3 lit=textureLod(uGlassCity,ray,1.7).rgb;
  vec2 rain=texture2D(uNoise,uv*vec2(.39,.063)).rg;
  vec2 p=uv*vec2(33.,28.)+rain*1.8;
  vec2 cell=floor(p);
  float seed=hash21(cell);
  vec2 q=fract(p)-.5+.68*vec2(seed-.5,hash21(cell+9.)-.5);
  q.y*=.58+.24*seed;
  float px=max(fwidth(p.x),fwidth(p.y));
  float aa=min(.45,px*.53);
  float beads=(1.-smoothstep(.022-aa,.091+.11*seed+aa,length(q)))*step(.74-.33*rain.x,seed)*(1.-smoothstep(.28,.87,px));
  float edge=1.-smoothstep(.012,.034,uv.y);
  float streak=smoothstep(.58,.79,rain.g+.21*(rain.r-.5));
  float shine=max(max(lit.r,lit.g),lit.b)*(.29+.74*rim*rim);
  // A frosted band marks the upright panes above the seat back.
  float gap=abs(uv.y-1.07);
  float band=(1.-smoothstep(.023,.03,gap))*(1.-step(.22,abs(dot(normal,uGravity))));
  band*=step(.21,fract(uv.x*6.6))*(1.-smoothstep(.45,1.7,px));
  float opacity=.66*beads*(1.-smoothstep(4.,18.,dist))+.37*streak+shine+edge;
  if(max(opacity,band)<.27) discard;
  float glint=smoothstep(-.071,.084,dot(q,vec2(-.57,.86)));
  vec3 glass=base*(.25+.26*rain.r)+lit*(.41+.61*rim)+vec3(.47,.58,.68)*beads*(.083+.65*glint);
  return mix(glass,vec3(.29,.44,.51),band*.79);
}
`,Na=`// The shop window is part of the opaque city batch. Follow the eye ray
// beyond the display cases and find the back, side, floor or ceiling of
// the shallow room, all behind the same rain-marked sheet of glass.
vec3 shopWindow(vec3 tint,vec3 world,vec3 n,vec2 uv,float dist) {
  vec3 view=(cameraPosition-world)/max(.001,dist);
  float facing=sat(dot(view,n));
  vec3 reflection=textureLod(uGlassCity,reflect(-view,n)*uCityFrame,1.13).rgb;
  vec3 room;
  if(uv.y<.3) {
    // Cutouts live in the band between the offices and the shop signs.
    vec4 prop=texture2D(uStores,uv);
    if(prop.a<.43) discard;
    room=prop.rgb;
  } else {
    float width=clamp(floor(uv.x),12.,27.);
    vec2 cell=vec2(fract(uv.x),uv.y)*vec2(2.,10.);
    vec2 front=fract(cell);
    vec2 ray=-vec2(dot(view,cross(-uGravity,n)),dot(view,-uGravity))/max(.105,facing);
    vec2 slope=ray*vec2(1.94/width,.47);
    vec2 ends=abs(step(vec2(0.),slope)-front)/max(abs(slope),vec2(.001));
    float depth=min(1.,min(ends.x,ends.y));
    vec2 hit=front+slope*depth;
    bool side=ends.x<ends.y;
    bool floorHit=slope.y<0.;
    vec2 texel=hit;
    if(depth<1.) {
      // Use the cabinets along the return as well, turned through 90°.
      if(side) texel.x+=sign(-slope.x)*.126*(1.-depth);
      else texel.y+=sign(-slope.y)*.52*(1.-depth);
    }
    // Broad shopfronts return the shelves at each end. Leave the centre
    // aisle intact, and add a transom over the 3.1 m high rear wall.
    float span=clamp(width/13.4,1.,1.83);
    vec2 panel=vec2(.5+(texel.x-.5)*span,texel.y*1.322);
    vec2 address=1.-abs(1.-abs(panel));
    vec2 tile=(floor(cell)+clamp(address,vec2(.008,.027),vec2(.992,.973)))*vec2(.5,.1);
    room=textureGrad(uStores,tile,dFdx(uv)*1.07,dFdy(uv)*1.07).rgb;
    vec2 grain=texture2D(uNoise,hit*vec2(3.62,.81)).rg;
    if(depth<1. && !side) {
      vec2 grid=abs(fract(vec2(hit.x*12.,depth*2.7))-.5);
      float seam=1.-smoothstep(.465,.495,max(grid.x,grid.y));
      if(floorHit) room=(vec3(.113,.078,.053)+room*.26)*(.72+.21*seam+.35*grain.r);
      else {
        float lamp=1.-smoothstep(.067,.153,length(grid));
        room=vec3(.127,.079,.046)*(.81+.4*grain.g+.42*seam);
        room+=vec3(1.,.734,.47)*(lamp+1.4*exp(-dot(grid,grid)*26.));
      }
    } else {
      float light=.81+.17*grain.r+.11*grain.g-.11*cos(hit.x*43.);
      light*=1.-.36*smoothstep(.45,.5,abs(panel.x-.5));
      float edge=min(address.x,1.-address.x);
      room*=light*(.48+.52*depth)*(.18+.82*smoothstep(.003,.015,edge));
      if(panel.y>1.) {
        float ribs=sin((panel.y-1.)*91.);
        float strip=1.-smoothstep(.003,.013,abs(panel.y-1.018));
        room=room*.115+vec3(.083,.057,.041)*(.47+.15*ribs+.43*grain.g);
        room+=vec3(.67,.39,.17)*strip*light;
      }
    }
  }
  float rim=sq(1.-facing);
  vec3 wall=world*uCityFrame;
  vec2 pane=vec2(dot(wall.xz,(n*uCityFrame).zx*vec2(1.,-1.)),wall.y);
  vec2 rain=texture2D(uNoise,pane*vec2(.53,.061)).rg;
  float moisture=smoothstep(.54,.774,rain.y+.32*(rain.x-.5));
  vec3 shine=reflection*(.26+.66*rim+.27*moisture);
  shine+=vec3(.057,.073,.081)*moisture*(1.-smoothstep(18.,71.,dist));
  return (room*tint*(.989-.42*rim)+shine)*mix(1.,.58,uStudio);
}
`,Ea=`// The service galleries use the same 12 m bay and 72 m escape interval as
// the physical ribs and doors. The left wall starts half an interval later.
vec3 refineryLining(float type,vec3 base,vec3 world,vec3 n,vec2 uv) {
  vec2 px=max(fwidth(uv),vec2(.002));
  float joint=abs(mod(uv.x+6.,12.)-6.);
  vec3 dirt=texture2D(uNoise,uv*vec2(.22,.047)).rgb;
  vec2 grit=texture2D(uNoise,uv*vec2(.45,.29)).gb;
  float age=smoothstep(.44,.73,dirt.r+.31*(grit.x-.5));
  vec3 red=vec3(1.,.126,.069);
  vec3 c=base;
  if(type==19.) {
    // Dark concrete soffit above the lamp trays. Small shadows at the
    // edges of the beam seats leave the middle almost black between bays.
    vec2 d=abs(mod(uv+vec2(1.5,.72),vec2(3.,1.44))-vec2(1.5,.72));
    float seam=max(stripAA(d.x,.027,px.x),stripAA(d.y,.023,px.y));
    float glow=exp(-sq((abs(uv.y)-4.18)*.44)-sq(joint*.96));
    float white=exp(-sq((abs(uv.y)-7.8)*.61)-sq((joint-5.8)*.29));
    c=base*vec3(.269,.258,.232)*(.61+.57*dirt.r-.41*age);
    c+=red*glow*.21+vec3(.161,.156,.145)*white;
    c*=1.-.61*seam-.24*stripAA(joint,.46,px.x);
    c=agedConcrete(c,uv,.84);
  } else {
    float y=uv.y;
    bool haunch=y>5.45;
    vec2 tile=haunch?vec2(2.,1.59):vec2(.46,.46);
    vec2 d=abs(mod(uv+tile*.5,tile)-tile*.5);
    float seam=max(stripAA(d.x,.008,px.x),stripAA(d.y,.006,px.y));
    float drain=texture2D(uNoise,uv*vec2(.59,.019)+.012*grit).r;
    float stain=age*(.64+.52*smoothstep(.39,.67,dirt.g));
    float soot=smoothstep(.59,.74,drain+.22*(dirt.g-.5)+.17*(grit.y-.5));
    float ceramic=hash21(floor(uv/tile))-.5;
    float ceiling=smoothstep(5.25,6.39,y);
    float downlight=exp(-sq((joint-5.8)*.24)-sq((y-4.12)*.44));
    float toe=smoothstep(.71,1.69,y);
    float door=mod(uv.x-4.8+36.,72.)-36.;
    float panel=stripAA(door,1.27,px.x)*(1.-smoothstep(3.1,3.5,y));
    c=base*vec3(.519,.525,.501)*(.61+.39*downlight+.144*ceramic-.33*ceiling);
    c+=red*(.31*exp(-1.43*joint)+.08*exp(-.49*joint));
    c+=vec3(.022,.185,.142)*exp(-abs(y-4.71)*3.4);
    c+=vec3(.019,.218,.097)*exp(-sq(door*1.21)-sq((y-3.49)*1.61));
    c+=red*.72*exp(-sq((door+1.96)*2.22)-sq((y-2.96)*2.));
    c*=mix(1.,.65,stain)*(.48+.52*toe)*(1.-.51*seam-.41*panel);
    c*=1.-.59*soot*(.29+.71*exp(-sq((y-3.38)*.85)));
    // Oil runs down from the fire reel, breaker hinges and pipe hangers.
    vec2 wear=texture2D(uWeathering,uv*vec2(.573,.067)).gb;
    float oil=smoothstep(.56,.73,wear.y+.43*(grit.x-.5)+.21*(wear.x-.5));
    float reel=exp(-sq((door+1.96)*1.47));
    float gasket=exp(-sq((abs(door)-1.05)*8.3));
    float drip=max(reel*exp(-sq((y-1.15)*1.26)),gasket*exp(-sq((y-2.)*.57)));
    drip+=.58*exp(-sq((y-3.46)*2.9))+.72*exp(-sq((y-.81)*2.8));
    c*=1.-min(.91,(.17+.77*oil)*drip+.52*exp(-joint*4.6));
    c=agedConcrete(c,uv,.59);
    vec3 r=reflect(normalize(world-cameraPosition),n)*uCityFrame;
    float glaze=exp(-sq((r.y-.035+.022*ceramic)*6.));
    c+=textureLod(uGlassCity,r,3.58).rgb*(.071+.217*glaze)*(1.-seam);
    c+=vec3(.136,.142,.139)*downlight*stripAA(d.y-.016,.009,px.y);
    // Fine horizontal conduits and their steel straps. Continue the grime
    // down the wall below the trunking, with no red strip through the door.
    float conduit=y-3.94;
    float carrier=stripAA(conduit,.165,px.y);
    float cable=mod(conduit+.056,.112)-.056;
    float clamps=stripAA(mod(uv.x+1.2,2.4)-1.2,.063,px.x);
    float shine=stripAA(cable-.013,.012,px.y);
    vec3 jacket=vec3(.047,.042,.039)+vec3(.118,.115,.103)*(shine+.52*clamps);
    c*=1.-.4*exp(-sq((conduit+.12)*4.1))-.44*exp(-sq((y-6.5)*3.));
    c=mix(c,jacket,carrier*max(stripAA(cable,.046,px.y),clamps));
    c+=vec3(.38,.45,.49)*headlightSpill(world);
  }
  return c*(.68+.37*grit.x+.27*grit.y);
}

// The safety cage sits in front of the recessed blades. Keep the wires at
// their actual size and remove them as soon as the screen cannot resolve them.
vec3 intakeGuard(vec2 uv) {
  float r=length(uv);
  float px=max(.001,fwidth(r));
  float ring=stripAA(fract(r*10.+.5)-.5,.064,px*10.);
  float a=atan(uv.y,uv.x+.00001)*5./PI;
  float spoke=stripAA((fract(a+.5)-.5)*max(.18,r),.015,px*1.6);
  if(r>1. || max(ring,spoke)<.27) discard;
  return vec3(.57,.533,.481)*(.41+.27*uv.y+.34*spoke+.23*ring);
}

vec3 galleryGrating(vec2 uv) {
  vec2 pitch=uv*vec2(9.,24.);
  vec2 px=max(fwidth(pitch),vec2(.001));
  vec2 end=abs(fract(pitch+.5)-.5);
  float bar=max(stripAA(end.x,.109,px.x),stripAA(end.y,.128,px.y));
  float full=smoothstep(.5,1.36,max(px.x,px.y));
  if(bar+.41*full<.31) discard;
  return vec3(.194,.172,.146)*(.33+.67*bar);
}

// Rolled steel is mapped as angle, axial distance. This keeps the narrow
// highlights on a bend continuous with the horizontal and vertical lengths.
vec3 processTube(vec3 c,vec3 base,vec3 reflected,vec2 uv,vec3 grain,float rim) {
  vec2 st=vec2(uv.x*3.,uv.y);
  vec2 px=max(fwidth(st),vec2(.001));
  float painted=smoothstep(.07,.22,max(base.r,base.b)-min(base.b,base.g));
  float pitch=mix(1.97,5.5,painted);
  float join=abs(mod(st.y+.5*pitch,pitch)-.5*pitch);
  float weld=stripAA(join,.021,px.y);
  float lip=stripAA(join-.034,.009,px.y);
  float scratches=texture2D(uNoise,st*vec2(.17,1.42)).g;
  float wear=texture2D(uNoise,st*vec2(.28,.19)).r;
  float chips=smoothstep(.53,.74,wear+.53*(scratches-.5)+.27*(grain.b-.5));
  float polish=(1.-.78*chips)*(.68+.57*scratches);
  float streak=exp(-sq((reflected.y-.17)*8.));
  float warm=exp(-sq((reflected.y+.13)*13.));
  vec3 bare=vec3(.318,.347,.378)*(.65+.41*grain.g);
  vec3 coat=mix(c,bare,painted*chips*.92);
  coat+=vec3(.38,.433,.492)*streak*polish+vec3(.319,.221,.129)*warm*polish;
  coat*=.75+.32*grain.r+.23*rim-.68*weld+.53*lip;
  float rust=smoothstep(.56,.71,wear+.46*(grain.g-.5)+.29*(grain.b-.5)+.13*exp(-join*7.));
  if(uv.x>3.5) {
    float seam=stripAA(uv.y-.5,.053,max(fwidth(uv.y),.001));
    float rimLight=stripAA(abs(uv.y-.5)-.421,.031,max(fwidth(uv.y),.001));
    coat*=1.-.89*seam+.41*rimLight;
  } else if(uv.x>1.5) {
    // A turned flange uses the same chart on fan lips and main joints.
    float angle=uv.x*16.;
    vec2 bolt=vec2((fract(angle+.5)-.5)*2.24,uv.y-.5);
    float aa=max(px.y,px.x*11.94);
    float washer=stripAA(length(bolt),.251,aa);
    float nut=stripAA(length(bolt+vec2(.018,.034)),.171,aa);
    float glint=stripAA(length(bolt+vec2(.064,.101)),.068,aa);
    coat=c*(1.38-.96*washer+.51*nut+.73*stripAA(.88-uv.y,.069,px.y));
    coat+=vec3(.38,.345,.296)*glint+.037;
  }
  return mix(coat,vec3(.23,.112,.057)*(.66+.91*grain.b),rust*.89);
}

// Each piece of equipment has one coordinate rectangle: wired glass,
// galvanized panel and enamel reel cabinet. All edges are in the same UVs
// as the actual hinges, push bar and hose fitted to that piece.
vec3 servicePanel(vec3 c,vec2 uv,vec3 grain,vec3 reflection) {
  // At a silhouette a multisample can be just outside its triangle. Decode
  // at the gap between panels so it cannot wrap to the next hardware edge.
  float offset=uv.x<1.5?0.:uv.x<3.5?2.:4.;
  vec2 p=clamp(uv-vec2(offset,0.),0.,1.);
  vec2 d=.5-abs(p-.5);
  vec2 px=max(fwidth(uv),vec2(.001));
  if(uv.x<1.5) {
    vec2 q=vec2(p.x*5.+p.y*10.,p.x*5.-p.y*10.);
    vec2 grid=abs(fract(q+.5)-.5);
    vec2 aa=max(fwidth(q),vec2(.001));
    float wire=max(stripAA(grid.x,.037,aa.x),stripAA(grid.y,.037,aa.y));
    float lamp=stripAA(p.x-.22,.19,px.x)*stripAA(p.y-.79,.046,px.y);
    c=vec3(.142,.092,.046)+vec3(.24,.123,.03)*exp(-sq((p.y-.8)*4.));
    c+=vec3(.87,.574,.231)*lamp+reflection*.138;
    c=mix(c,vec3(.256,.256,.251)*(.43+.73*grain.g),wire*.91);
    c*=smoothstep(.0,.053,min(d.x,d.y));
  } else if(uv.x>5.5) {
    // The hose winding is continuous through the seam of the tapered reel.
    float spiral=9.*uv.y-uv.x;
    float width=max(.001,fwidth(spiral));
    float gap=abs(fract(spiral+.5)-.5);
    float wrap=stripAA(gap,.077,width);
    float roll=sin(2.*PI*(spiral-.13))*(1.-smoothstep(.23,.64,width));
    float light=.82+.31*sin(2.*PI*uv.x);
    c=vec3(.432,.363,.274)*light*(.94-.78*wrap+.27*roll);
    c*=.54+.63*smoothstep(-.09,.69,uv.y);
  } else {
    bool enamel=uv.x>3.5;
    vec2 scale=enamel?vec2(1.32,1.37):vec2(1.9,2.81);
    float mm=max(.001,max(scale.x*px.x,scale.y*px.y));
    vec2 edge=d*scale;
    float border=min(edge.x,edge.y);
    float gasket=stripAA(border-.032,.008,mm);
    float bevel=stripAA(border-.047,.005,mm);
    vec2 fastener=edge-.087;
    float nut=stripAA(length(fastener),.021,mm);
    float head=stripAA(length(fastener+vec2(.005,.006)),.012,mm);
    float rust=smoothstep(.43,.74,grain.r+.67*(grain.g-.5)+.31*(grain.b-.5));
    c*=.69+.34*smoothstep(.0,.12,border)-.77*gasket+.58*bevel-.67*nut;
    c+=vec3(.373,.338,.297)*head;
    c=mix(c,vec3(.226,.109,.044),rust*.76*exp(-border*7.));
    if(enamel) {
      vec2 inset=abs(p-vec2(.477,.506))-vec2(.355,.357);
      float reveal=max(inset.x,inset.y);
      float seal=stripAA(reveal,.011,mm);
      float recess=1.-smoothstep(.0,mm,reveal);
      c*=1.-.67*seal;
      c=mix(c,vec3(.089,.035,.029)*(.59+.41*grain.g),recess);
    } else {
      c+=vec3(.024,.146,.09)*exp(-sq((1.-p.y)*7.4));
      float bottom=1.-smoothstep(.0,.24,p.y);
      c*=1.-.63*bottom*(.4+rust);
    }
  }
  return c;
}

// One bay between two vertical steel columns. Light from an occupied
// workshop passes through the transom and falls on the gallery below.
// Integrate the narrow strip lights over the pixel footprint at a distance.
vec3 workshopBay(vec2 uv) {
  vec2 px=max(vec2(.001),fwidth(uv));
  vec2 id=floor(uv);
  vec2 p=fract(uv);
  float order=hash21(id);
  float live=smoothstep(.24,.49,order);
  vec3 tint=mix(vec3(1.,.546,.216),vec3(.68,.833,1.),step(.83,hash21(id+37.)));
  float d=abs(p.x-.5);
  float panel=stripAA(d,.382,px.x)*stripAA(p.y-.587,.138,px.y);
  float bar=stripAA(fract(uv.x*6.+.5)-.5,.057,px.x*6.);
  float pillar=stripAA(.5-d,.037,px.x);
  float deck=stripAA(.5-abs(p.y-.5),.073,px.y);
  float lamp=stripAA(d,.136,px.x)*stripAA(p.y-.818,.047,px.y);
  float spill=exp(-sq(d*4.)-sq((p.y-.797)*3.65));
  float blind=.24+.61*hash21(vec2(floor(uv.x*6.),id.y));
  vec3 wall=vec3(.097,.107,.123)*(.82+.31*order-.39*deck-.26*pillar);
  wall+=vec3(.19,.146,.086)*stripAA(p.y-.241,.014,px.y);
  wall=mix(wall,vec3(.027,.039,.053)+tint*live*blind*(.51+.44*order),panel*(1.-bar));
  wall+=tint*live*(2.18*lamp+.421*spill);
  return wall;
}

vec3 plantMetal(float type,vec3 base,vec3 world,vec3 local,vec3 n,vec2 uv,float dist) {
  vec3 view=(cameraPosition-world)/max(.001,dist);
  vec3 r=reflect(-view,n)*uCityFrame;
  vec2 st=vec2(local.x+.713*local.z,local.y-.21*local.x+.19*local.z);
  vec3 grain=texture2D(uNoise,st*.196).rgb;
  float streak=texture2D(uNoise,vec2(st.x*.28,local.y*.022)).r;
  float oxide=smoothstep(.584,.754,streak+.34*(grain.g-.5)+.16*(grain.b-.5));
  float rim=sq(1.-sat(dot(n,view)));
  vec3 probe=textureLod(uGlassCity,r,3.04+.78*grain.g).rgb;
  float key=.5+.5*dot(n,normalize(vec3(-.56,.72,-.41)));
  vec3 c=base*(vec3(.135,.159,.198)+vec3(.27,.264,.258)*key*key);
  c+=probe*(.26+.21*rim)+vec3(.068,.078,.087)*rim;
  // Cool sky streak and a much narrower warm reflection from the work lamps.
  c+=vec3(.23,.257,.314)*pow(sat(dot(r,normalize(vec3(.57,.78,.25)))),16.);
  c+=vec3(.38,.272,.18)*pow(sat(dot(r,normalize(vec3(-.86,.21,-.43)))),34.);
  if(type==68.) {
    c=processTube(c,base,r,uv,grain,rim);
  } else if(type==69.) {
    c=servicePanel(c,uv,grain,probe);
  } else if(type==64. && local.y < -8.76 && n.y>.95) {
    // Only the service yards are wet. Shallow patches, expansion joints
    // and loading-bay markings break up the reflected industrial skyline.
    vec2 site=local.xz;
    vec2 px=max(fwidth(site),vec2(.01));
    vec2 cuts=abs(mod(site+3.,6.)-3.);
    float joint=max(stripAA(cuts.x,.048,px.x),stripAA(cuts.y,.048,px.y));
    vec2 grid=abs(mod(site+36.,72.)-36.);
    float edge=stripAA(min(grid.x,grid.y)-5.,.108,max(px.x,px.y));
    float pool=smoothstep(.39,.68,texture2D(uNoise,site*.028).r+.31*(grain.g-.5));
    vec2 q=grid-vec2(5.,26.);
    vec2 direction=r.xz/max(.01,length(r.xz));
    float along=dot(direction,q);
    float crossfall=dot(direction.yx*vec2(-1.,1.),q)+1.96*(grain.g-.5);
    float wash=exp(-dot(q,q)*.021)*(.57+.6*pool);
    float shine=exp(-sq(along*.077)-sq(crossfall*.78))*pool;
    c=base*(.22+.09*grain.g-.13*joint)+probe*pool*.44;
    c+=vec3(.225,.157,.079)*edge+vec3(.465,.228,.091)*(wash+.82*shine);
  } else if(type==64. && uv.x < -64.) {
    // Tube angle and distance along the overhead main. The polished
    // shoulders catch the lamps in two thin bands, interrupted at welds.
    float h=cos(uv.x*2.*PI);
    float u=abs(mod(uv.y+1.1,2.2)-1.1);
    float weld=stripAA(u,.038,max(fwidth(uv.y),.001));
    float glint=exp(-sq((h+.03)*17.));
    float shoulder=exp(-sq((h+.61)*6.));
    c*=.38+.26*max(0.,h);
    c+=vec3(.353,.396,.401)*glint+vec3(.363,.239,.126)*shoulder;
    c*=1.-.79*weld;
  } else if(type==64. && uv.x < -32.) {
    float z=uv.x+36.;
    float panel=exp(-sq(z*3.3)-sq((uv.y-2.78)*.77));
    float hardware=exp(-sq((z+1.14)*2.05)-sq((uv.y-2.82)*1.56));
    float spill=exp(-sq(z*1.93)-sq((uv.y-2.78)*.51));
    c=agedConcrete(c,uv,.76)*(1.-.52*panel-.72*hardware);
    c+=vec3(.49,.067,.039)*(spill+.42*exp(-sq((z-1.65)*2.36)));
    c*=.57+.43*smoothstep(.29,1.6,uv.y);
  } else if(type==64. && uv.x < -1.5) {
    float phase=uv.x*4.;
    float flutes=(1.-smoothstep(.21,.59,fwidth(phase)))*sin(phase*2.*PI);
    float y=uv.y-4.29;
    float x=uv.x+18.;
    float flood=exp(-sq(x*.51)-sq(y*.32))*smoothstep(-.38,.71,-y);
    c=(c+vec3(.57,.292,.11)*flood)*(.92+.28*flutes);
  } else if(type==65. && uv.y<0.) {
    // Radial roof plates weather most around their lap seams and vents.
    vec2 px=max(fwidth(uv),vec2(.001));
    vec2 d=abs(mod(uv+vec2(1.5,.8),vec2(3.,1.6))-vec2(1.5,.8));
    float joint=max(stripAA(d.x,.019,px.x),stripAA(d.y,.026,px.y));
    float damp=texture2D(uNoise,local.xz*.146).r;
    float crust=smoothstep(.53,.735,damp+.45*(grain.g-.5)+.14*joint);
    c=mix(c,vec3(.216,.101,.047),.86*crust);
    float lamp=exp(-sq((mod(uv.x,12.)-6.)*.53)-sq((uv.y+1.)*.46));
    c+=vec3(.83,.451,.127)*lamp;
    c*=1.-.76*joint;
  } else if(type==65.) {
    // Four evenly spaced luminaires on each gallery, just below its deck.
    // The shell UVs are cylindrical, measured downward from the roof seam.
    vec2 px=max(fwidth(uv),vec2(.002));
    vec2 d=abs(mod(uv+vec2(1.5,1.32),vec2(3.,2.64))-vec2(1.5,1.32));
    float weld=max(stripAA(d.x,.018,px.x),stripAA(d.y,.025,px.y));
    float edge=stripAA(d.y-.043,.012,px.y);
    float x=mod(uv.x+6.,12.)-6.;
    float y=mod(uv.y-3.2+7.,14.)-7.;
    float spread=1.1+.31*max(0.,y);
    float deck=local.y+2.77+y;
    float pool=exp(-sq(x/spread)-sq(y*.245))*smoothstep(-.8,.67,y);
    c+=vec3(.68,.368,.137)*(pool+exp(-x*x-y*y)*.52)*smoothstep(.72,.78,deck);
    float run=smoothstep(.525,.692,streak+.28*(grain.g-.5))*exp(-d.y*.97);
    c*=1.-.53*weld+.34*edge-.42*exp(-abs(y+3.2)*1.46);
    c*=1.-.42*run-.24*smoothstep(.58,.733,grain.r+.33*(streak-.5));
    c+=vec3(.154,.153,.145)*pow(abs(dot(r.xz,vec2(.833,.553))),28.)*(1.-.52*oxide);
  } else if(type==66.) {
    // Opposite faces share a signed plate coordinate. Bolt rows, lips
    // and the short wash from the inset lamp line up on both approaches.
    vec2 p=abs(uv);
    vec2 px=max(fwidth(uv),vec2(.002));
    float splice=smoothstep(.766,.774,p.y);
    float flange=stripAA(1.-p.x,.138,px.x);
    float joint=stripAA(p.y-.77,.013,px.y);
    float seam=stripAA(p.x-.82,.035,px.x);
    vec2 bolt=vec2(abs(p.x-.41)-.211,abs(p.y-.883)-.052)*vec2(.69,5.4);
    float aa=max(px.x*.69,px.y*5.4);
    float washer=stripAA(length(bolt),.082,aa);
    float stud=stripAA(length(bolt+vec2(.013,.021)),.042,aa);
    float lamp=exp(-sq((1.-uv.x)*.83)-sq(p.y*2.66));
    vec3 tint=base.r>base.g?vec3(1.,.128,.058):vec3(.146,1.,.537);
    float chip=smoothstep(.61,.77,grain.g+(grain.r-.5)*.51+.13*flange);
    c+=tint*(.29*lamp+.016);
    c*=.89+.41*flange-.57*seam-.59*joint+.12*splice-.72*washer;
    c=mix(c,vec3(.083,.056,.037),.84*chip);
    c+=vec3(.23,.24,.25)*stud;
  }
  vec3 localN=abs(n*uCityFrame);
  vec2 sheet=localN.y>.74?local.xz:(localN.x>localN.z?local.zy:local.xy);
  if(type==68.) sheet=vec2(4.*uv.x,uv.y);
  if(type==65. && uv.y>=0.) sheet=uv;
  c=agedMetal(c,sheet,type==68.?.63:type==69.?.52:.72);
  c=mix(c,vec3(.151,.073,.039),oxide*.62);
  return c*(.481+.55*grain.r+.32*grain.g+.132*grain.b);
}

vec3 refinerySurface(float type,vec3 base,vec3 world,vec3 local,vec3 n,vec2 uv,float dist) {
  vec3 c=base;
  if(type==18. || type==19.) c=refineryLining(type,base,world,n,uv);
  else if(type==64. && uv.y>64.) c=workshopBay(uv-vec2(0.,128.));
  else if(type==67.) {
    if(uv.x>1.5) c=galleryGrating(uv);
    else c=intakeGuard(uv);
  }
  else c=plantMetal(type,base,world,local,n,uv,dist);
  return c;
}
`,Ga=`// The centre square of the pass atlas shares two measured relief maps
// with the baked lighting field. A 16 texel periodic border keeps the
// gradients on the same tile at both ends of the repeat.
vec2 alpineRelief(vec2 q) {
  vec2 dx=dFdx(q),dy=dFdy(q);
  vec2 scale=vec2(.96875,-.484375);
  vec2 coord=vec2(.015625,.7421875)+fract(q)*scale;
  float area=max(dot(dx,dx),dot(dy,dy));
  float lod=min(1.,.025*inversesqrt(max(area,1.e-8)));
  vec2 detail=textureGrad(uCurb,coord,dx*scale*lod,dy*scale*lod).ba;
  return (detail-.5)*(1.-smoothstep(.00038,.006,area));
}

// The terrain, tunnel caps and loose talus use the same world-space grain.
// The stratification follows the granite instead of the triangulation of a
// particular quality setting. Snow collects in gullies and on shallow faces.
vec3 alpineRock(float type,vec3 base,vec3 p,vec3 n,vec2 uv,float dist) {
  bool ground=type==28.;
  bool bank=!ground && uv.y>1.5 && uv.y<3.5;
  if((ground||bank) && n.y<0.) n=-n;
  vec3 w=n*n;
  vec3 q=p*vec3(.0062,.0091,.0062);
  vec2 mass=w.x*texture2D(uNoise,q.zy).rg+w.y*texture2D(uNoise,q.xz).rg
           +w.z*texture2D(uNoise,q.xy).rg-.5;
  vec2 bed=p.xz+p.y*vec2(.66,-.85);
  vec2 chips=texture2D(uNoise,bed*.029+.27*mass).rg-.5;
  vec2 fines=alpineRelief(bed*.092+.041*chips);
  vec2 seam=vec2(p.x-p.z,p.y+.16*p.x+.07*p.z);
  vec2 fault=texture2D(uNoise,seam*vec2(.014,.048)+.23*mass).rg-.5;
  vec2 strata=alpineRelief(seam*vec2(.021,-.033)+.097*mass);
  float relief=mass.x+.49*chips.x+.21*chips.y+.34*fines.x;
  float grit=fault.x+.28*fault.y+.44*strata.x;
  float eroded=smoothstep(.11,.23,abs(grit));
  float moon=dot(n,uSceneSun);
  float sun=sat(.22*n.y+.85*moon+.44*relief+.28*grit);
  float ledge=n.y+relief*.83+grit*.55+fines.y*.24;
  float drift=smoothstep(.55,.73,ledge+(bank?.16:ground?0.:-.095));
  float fracture=1.-smoothstep(.06,.25,abs(fault.x+.4*mass.x));
  vec3 rock=base*(.27+.32*sun+.46*relief+.22*grit);
  rock*=.89-.26*fracture+.21*eroded+.54*strata.x;
  vec3 ice=mix(vec3(.174,.231,.341),vec3(.595,.681,.788),sun);
  ice*=1.+.41*relief+.13*grit+.28*fines.y;
  if(!ground) {
    // Oblique bedding planes split the dark granite. Ice is caught in
    // exposed joints as well as on the shoulders of each broken slab.
    vec2 split=alpineRelief(seam*vec2(.130,-.172)+mass*.043);
    float lip=split.r+.46*strata.r+.3*grit;
    float line=1.-smoothstep(.015,.094,abs(lip));
    float crack=1.-smoothstep(-.33,-.13,lip+.15*chips.x);
    float detail=1.-smoothstep(117.,198.,dist);
    rock=base*(.49+.31*sun+.61*relief+.41*grit);
    rock*=max(.19,1.+detail*(.99*split.r+.16*line-.37*crack));
    float perch=smoothstep(.26,.61,n.y+.49*relief+.45*lip);
    drift=max(drift,perch*(.69+.31*eroded));
    drift=max(drift,.34*line*sat(.47+n.y));
  }
  if(ground) {
    // Broken snowfields lie above the tree line. Scoured ribs run down
    // each face and expose rock where the wall is too steep to hold snow.
    float height=smoothstep(73.,266.,p.y+mass.y*56.);
    vec2 run=vec2(p.x*.81-p.z*.62,p.y+.27*p.z);
    vec2 ribs=texture2D(uNoise,run*vec2(.008,.0036)+.29*mass+.059*fault).rg-.5;
    float flute=ribs.r+.42*ribs.g+.54*fault.y+.31*chips.g;
    float cliff=ledge+.51*flute+.13*height;
    float shelf=smoothstep(.48,.613,cliff);
    float field=smoothstep(.26,.435,cliff);
    drift=mix(drift,max(shelf,field*(.54+.19*eroded)),height);
    rock*=1.+height*(.8*flute-.24);
    ice*=mix(vec3(1.),vec3(.846,.923,1.084)*(1.08+.62*flute+.29*strata.r),height);
    // Soft moonlit powder on gentler slopes. A top projection avoids the
    // shearing of the steep rock texture at the foot of the mountains.
    float powder=smoothstep(.62,.91,n.y)*(1.-smoothstep(140.,389.,p.y));
    vec2 dust=alpineRelief(p.xz*.071+mass*.064);
    float bounce=.51+.56*max(0.,moon)+.42*dust.y+.17*mass.r;
    ice=mix(ice,vec3(.463,.553,.717)*bounce,powder);
    drift=mix(drift,1.,powder);
  }
  vec3 color=mix(rock,ice,drift);
  if(ground) {
    // The coarse relief samples carry a horizon shadow and an unbroken
    // tree line. This keeps the distant forest dense between spruce cards.
    float stand=uv.y*(1.-smoothstep(165.,231.,p.y+76.*mass.y));
    float forest=smoothstep(.42,.66,.41+.87*mass.x+.49*chips.y+.37*grit);
    color=mix(color,vec3(.038,.067,.097)*(1.+1.3*grit),stand*forest);
    vec2 tile=clamp((p.xz+vec2(1200.,1920.))/3200.,vec2(.006),vec2(.994));
    vec2 light=textureLod(uCurb,vec2(tile.x,.75-.5*tile.y),0.).rg;
    color*=uv.x*light.r;
    if(uDanger<.5) color+=vec3(.53,.234,.059)*(1.-light.g);
  }
  return color;
}

vec3 roofSnow(vec3 base,vec3 p,vec3 n,vec2 uv) {
  float moon=sat(dot(n,uSceneSun)+.21*n.y);
  vec2 crust=alpineRelief(p.xz*.218);
  float drift=texture2D(uNoise,p.xz*.046+p.y*.006).r-.5;
  float edge=smoothstep(0.,.13,uv.x+.056*drift);
  float light=(.46+.41*moon+.19*crust.y+.25*drift)*(.79+.21*edge);
  return base*vec3(.86,.91,1.)*light;
}

vec3 ploughedSnow(vec3 p,vec3 n,vec2 uv) {
  float edge=mod(uv.y,4.);
  // One repeat spans 16 track samples of 2.4 m. Stay in the plough's
  // local frame so clumps keep their scale around every hairpin.
  vec2 face=vec2(uv.x*38.4,edge*.324);
  float cap=step(3.1,edge);
  vec3 crust=texture2D(uNoise,.065*face).rgb-.5;
  vec2 clumps=alpineRelief(.351*face+.048*crust.xy);
  vec2 salt=alpineRelief(.871*face.yx+.073*crust.yx);
  vec3 grains=texture2D(uNoise,face*.677).rgb-.5;
  float chip=.26*crust.r+.43*crust.g+.81*clumps.g+.56*salt.g;
  // Loose crystals catch the light on the crown. At the base, grit,
  // road spray and deep blue occlusion break up the ploughed edge.
  float ridge=edge+.76*chip+.21*grains.g;
  float dirty=1.-smoothstep(.07,.69,ridge);
  float fissure=smoothstep(.084,.23,-chip+.18*grains.g);
  float ice=smoothstep(.22,.42,salt.r+.46*grains.b+.39*chip);
  float curl=mix(smoothstep(.39,1.39,ridge),smoothstep(3.13,3.56,edge+.36*chip),cap);
  float lamp=exp(-sq(5.22*(fract(uv.x+.5)-.5)));
  float marker=exp(-sq(5.5*(fract(uv.x*8.+.5)-.5)));
  float light=max(.18,.337+.121*abs(n.y)+.126*curl+.442*chip+.079*ice+.26*grains.g);
  light*=1.-.33*fissure-.11*dirty;
  vec3 c=mix(vec3(.437,.556,.701),vec3(.66,.791,.948),curl);
  c=mix(c,vec3(.34,.348,.372),dirty)*light;
  if(uDanger<.5) {
    vec3 reflector=uv.y<4.?vec3(.035,.213,.148):vec3(.281,.14,.022);
    c+=light*(lamp*vec3(.36,.188,.063)+marker*reflector);
    c+=vec3(.49,.55,.67)*auroraBeam(p)*light;
  }
  return c;
}

// The weatherboards, ashlar foundations and observation drum use different
// courses. Metre-space joints and frost are stable on every wall orientation.
vec3 alpineWall(vec3 base,vec3 p,vec3 n,vec2 uv) {
  vec2 q=vec2(dot(p.xz,vec2(n.z,-n.x)),p.y);
  float moon=sat(dot(n,uSceneSun));
  vec2 grain=texture2D(uNoise,q*vec2(.07,.29)).rg-.5;
  vec2 run=texture2D(uNoise,q*vec2(.29,.012)).rg-.5;
  vec2 px=max(fwidth(q),vec2(.003));
  float cut=0.;
  float variation=0.;
  if(uv.y>=32.) {
    vec2 sheet=vec2(uv.x,uv.y*.25);
    vec2 edge=abs(fract(sheet+.5)-.5);
    vec2 width=max(fwidth(sheet),vec2(.0001));
    cut=.43*stripAA(edge.x,.014,width.x)+.24*stripAA(edge.y,.008,width.y);
    float bolt=stripAA(edge.x-.056,.018,width.x)*stripAA(mod(uv.y+.22,.44)-.22,.032,width.y*4.);
    cut+=.67*bolt;
    variation=.78*run.x+.32*run.y+.18*grain.y;
  } else if(base.r>base.b) {
    float plank=mod(q.y,.26);
    cut=.57*stripAA(plank-.033,.021,px.y)-.26*stripAA(plank-.07,.013,px.y);
    float timber=hash21(vec2(floor(q.y/.26),floor((q.x+2.*floor(q.y/.26))/6.4)))-.5;
    variation=grain.x+.58*grain.y+.29*run.y+.43*timber;
  } else {
    vec2 cell=vec2(q.x+.51*floor(2.*q.y),q.y);
    vec2 joint=abs(mod(cell+vec2(.53,.25),vec2(1.06,.5))-vec2(.53,.25));
    cut=.51*max(stripAA(joint.x,.019,px.x),stripAA(joint.y,.019,px.y));
    variation=.88*grain.x+.45*grain.y+.68*run.y;
  }
  vec3 c=base*vec3(.71,.76,.91)*(.44+.4*moon)*(1.-cut+.76*variation);
  if(base.r<=base.b) c=agedConcrete(c,q,.71);
  if(uv.y>=32.) {
    c=agedMetal(c,q,.43);
    float spread=abs(uv.x-9.59)-.71;
    float pool=exp(-sq(spread*1.7)-sq((uv.y-49.91)*.78));
    float spill=exp(-sq((uv.x-9.59)*.54)-sq((uv.y-49.)*.33));
    if(uDanger<.5) c+=vec3(.91,.448,.114)*(.88*pool+.26*spill);
  } else if(uv.y>=20.) {
    float halo=exp(-sq(length(vec2(uv.x,uv.y-25.))-2.66));
    float cornice=smoothstep(27.46,28.65,uv.y);
    c*=1.-.26*cornice;
    if(uDanger<.5) c+=vec3(.41,.245,.088)*(.74*halo+.46*cornice);
  } else if(uv.y>=12.) {
    float y=mod(uv.y,4.);
    float x=uv.x-clamp(floor(uv.x/3.1+.5),-1.,1.)*3.1;
    float recess=exp(-sq(max(0.,abs(x)-.87)/.31)-sq(max(0.,abs(y-1.57)-.91)/.31));
    float warmth=exp(-sq(x*.77)-sq((y-1.73)*.81));
    c*=.5+.5*smoothstep(.27,.94,y)*smoothstep(.03,.63,3.35-y);
    if(uDanger<.5) {
      c+=vec3(.29,.14,.035)*warmth;
      if(uv.y>=16.) c+=vec3(.69,.354,.083)*exp(-sq(uv.x-1.46)-sq(.78*(y-2.12)));
    }
    c*=1.-.46*recess;
  }
  return c;
}

// Segmented aluminium reflector. The UV cell edges coincide with the radial
// ribs and annular frames of the parabola rather than a screen-space grid.
vec3 dishPanels(vec3 base,vec3 p,vec3 n,vec2 uv) {
  vec2 px=max(fwidth(uv),vec2(.0001));
  vec2 edge=abs(fract(uv+.5)-.5);
  float seam=max(stripAA(edge.x,.014,px.x),stripAA(edge.y,.016,px.y));
  float lip=max(stripAA(edge.x-.023,.007,px.x),stripAA(edge.y-.026,.009,px.y));
  float grain=texture2D(uNoise,(p.xz+p.y)*.11).g;
  float panel=hash21(floor(uv));
  float face=sat(dot(n,uSceneSun));
  vec3 color=base*(.34+.29*face+.083*panel+.13*grain)*(1.-.57*seam+.23*lip);
  color=agedMetal(color,p.xz+p.y*vec2(.76,-.68),.18);
  return color*(.53+.47*smoothstep(-.26,.33,n.y));
}

// Keep the lamps behind this glazing on their existing electrical feeds.
// Empty panes reveal that backing, framed by hardwood, curtains and frost.
vec3 casement(vec3 base,vec2 uv) {
  vec2 q=fract(uv);
  vec2 px=max(fwidth(uv),vec2(.0001));
  vec2 edge=min(q,1.-q);
  vec3 c=base;
  if(uv.y>=10.) {
    float gap=1.-smoothstep(.14,.8,px.x);
    if(edge.x<.069*gap) discard;
    float slat=hash21(floor(uv))-.5;
    float dust=smoothstep(.938,1.,q.y+.041*slat);
    c=mix(base*(.39+.23*slat),vec3(.36,.41,.53),dust);
  } else if(uv.y>=8.) {
    float louvre=stripAA(mod(q.y,.125)-.061,.016,px.y);
    float brace=stripAA(abs(q.y-.5)-.33,.051,px.y);
    float rail=stripAA(edge.x,.07,px.x);
    c=base*(.37+.21*max(rail,brace)-.17*louvre);
  } else if(uv.y>=5.) {
    // Carved balusters taper between the two rails. Collapse their gaps
    // when several planks would project onto the same pixel.
    float cut=smoothstep(.01,.28,q.y)*smoothstep(.01,.31,1.-q.y);
    float spindle=.11+.14*sq(sin(q.y*5.));
    if(px.x<.8 && edge.x<cut*spindle) discard;
    float frost=texture2D(uNoise,uv*.38).g;
    c=base*(.29+.42*frost)*(1.-.28*cut);
  } else {
    float frame=max(stripAA(edge.x,.062,px.x),stripAA(edge.y,.069,px.y));
    float sash=stripAA(q.x-.5,.033,px.x);
    float rail=stripAA(q.y-.68,.024,px.y);
    float seed=hash21(floor(uv));
    float fold=sin(q.x*62.+seed);
    float curtain=step(edge.x,.13+.036*fold+.054*seed);
    float frost=texture2D(uNoise,uv*.157).g;
    float ice=step(edge.y+.23*frost,.23);
    c=base*(.49+.37*frost);
    if(max(max(frame,sash),rail)<.41) {
      if(max(ice,curtain)<.5) discard;
      c=vec3(.407,.213,.092)*(.63+.23*fold)+.25*ice;
    }
  }
  return c;
}

vec3 alpineSurface(float type,vec3 base,vec3 world,vec3 normal,vec2 uv,float dist) {
  vec3 c=base;
  if(type==29.) {
    vec3 eye=(cameraPosition-world)/max(.001,dist);
    if(uv.y<.25) {
      float cover=texture2D(uCurb,uv).a*smoothstep(.053,.393,eye.y);
      if(cover<.34) discard;
      float light=texture2D(uCurb,uv-vec2(0.,.125)).a;
      vec3 tint=mix(vec3(.46,.978,1.11),vec3(.886,1.,1.133),smoothstep(.094,.289,light));
      c=base*tint*light;
    } else {
      vec4 fir=texture2D(uCurb,uv);
      float facing=abs(dot(normal,eye));
      if(fir.a*smoothstep(.06,.36,facing)<.35) discard;
      c=base*fir.rgb*(.71+.39*smoothstep(.75,.95,uv.y));
    }
  } else if(type==30. && uv.y>5.5) c=roofSnow(base,world,normal,uv);
  else if(type==40.) c=ploughedSnow(world,normal,uv);
  else if(type==41.) c=alpineWall(base,world,normal,uv);
  else if(type==42.) c=dishPanels(base,world,normal,uv);
  else if(type==43.) c=casement(base,uv);
  else c=alpineRock(type,base,world,normal,uv,dist);
  return c;
}
`,Ba=`varying vec3 vWorld;
varying vec3 vLocal;
varying vec3 vNormal;
varying vec4 vData;
varying vec2 vUV;
uniform sampler2D uSigns;
uniform sampler2D uAds;
uniform float uDreamRoof;
uniform sampler2D uVoltage;

// The warm battery lamps and green exit signs have an independent supply.
// Everything else either shares the local breaker or needs a car to light it.
vec3 failedGrid(float type,vec3 color,vec3 n,vec3 eye) {
  if(type==20. || type==22.) return color;
  if(type==9.) return color*.58;
  if(type==5.) return color*vec3(.87,.62,.24);
  if(type==2.) {
    if(vUV.y>-.5) return color*(.052*passAmbient);
    int key=int(vUV.x+.5);
    float power=texelFetch(uVoltage,ivec2(key/4,0),0)[key%4];
    // The overhead tubes feed a whole bay. Keep their brightness below a
    // bare lamp's so a brief reconnection cannot flash the whole tunnel.
    float energy=key%4==0?.83:key%4==3?.73:.33;
    return color*(.014*passAmbient+energy*power);
  }
  float beam=auroraBeam(vWorld);
  float incidence=.35+.65*abs(dot(n,eye));
  if(type==24.) return color*(.44+.56*beam);
  if(type==4. || type==3.) return color*(.036*passAmbient+.41*beam);
  if((type>=16. && type<=19.) || type==37. || type==38.) return color;
  vec3 ambient=vec3(.115,.139,.177)*passAmbient;
  if(type==28. || type==30.) ambient*=.72;
  return color*(ambient+vec3(.84,.94,1.08)*beam*incidence);
}
// A staggered, soft scan across the four existing billboard designs. Do
// not animate the track signs, storefronts or directional graphics this way.
vec3 billboard() {
  float tile=floor(4.*vUV.x);
  float stepTime=uTheme==0. && uStudio<.5 ? uTime*.21+tile*.177 : 0.;
  vec2 uv=vec2(fract(vUV.x+.25*floor(stepTime)),vUV.y);
  vec3 current=texture2D(uAds,uv).rgb;
  float phase=fract(stepTime);
  if (phase>.72) {
    vec3 nextAd=texture2D(uAds,vec2(fract(uv.x+.25),uv.y)).rgb;
    float scan=1.18*smoothstep(.72,1.,phase)-.09;
    float mask=.89*vUV.y+.11*fract(4.*vUV.x)-scan;
    current=mix(nextAd,current,smoothstep(-.065,.065,mask))+.18*(1.-smoothstep(.0,.022,abs(mask)));
  }
  return current;
}
// Frosted highlights share the paint's city probe. World unbinds the probe
// during its own capture, leaving just sky and street light in the glass.
vec3 glass(vec3 view,vec3 n,float day,float sun) {
  vec3 r=reflect(-view,n)*uCityFrame;
  float rim=1.-sat(dot(view,n));
  vec3 sky=mix(horizonLight(r),uSky,smoothstep(.025,.71,r.y));
  vec3 street=mix(uPrimary,uSecondary,smoothstep(-.56,.56,r.x+r.z));
  vec3 reflected=sky*(.055+.16*day+.18*rim*rim);
  reflected+=textureLod(uGlassCity,r,1.41).rgb*(.23+.36*rim*rim);
  reflected+=street*(1.-day)*(.023+.092*rim*rim)*exp(-abs(r.y)*8.);
  reflected+=vec3(1.,.73,.48)*day*sun*pow(sat(dot(r,uSun)),87.);
  return reflected;
}

vec3 tower(vec3 base,vec3 view,vec3 n,float home,float day,float sun) {
  vec2 id=floor(vUV), local=fract(vUV)-.5;
  vec2 district=floor(base.rg*192.);
  float seed=hash21(id+district);
  float suite=hash21(floor(vUV*vec2(.25,1.))+district);
  float floorLevel=hash21(district+vec2(11.,id.y));
  float roll=hash21(id+vec2(21.4,10.7));
  vec2 halfPane=mix(vec2(.471,.391),vec2(.361,.302),home);
  vec2 aa=max(fwidth(vUV),vec2(.003));
  vec2 edge=abs(local)-halfPane;
  vec2 cover=1.-smoothstep(-.55*aa,.55*aa,edge);
  float detail=1.-smoothstep(.21,.83,max(aa.x,aa.y));
  vec3 grain=texture2D(uNoise,vUV*vec2(.14,.26)).rgb;
  vec3 frame=base*(.409+.09*suite+.15*home+.46*day*sun+.23*grain.r+.21*grain.g);
  frame*=mix(vec3(.82,.905,.926),vec3(1.,.931,.923),day);
  frame*=1.-.29*smoothstep(.42,.5,abs(local.y))*detail;
  float jamb=max(edge.x,edge.y);
  float px=edge.x>edge.y?aa.x:aa.y;
  float inset=(1.-smoothstep(.014-px*.5,.04+px*.5,abs(jamb)))*min(1.,.058/px);
  float lip=(1.-smoothstep(-px*.5,.017+px*.5,abs(jamb-.026)))*min(1.,.021/px);
  frame*=1.+(.54*lip-.75*inset)*detail;

  // Project the eye ray into a shallow room behind each pane. The first
  // wall hit limits the projection, keeping neighbouring atlas cells apart.
  vec2 entry=local/(2.*halfPane)+.5;
  vec2 ray=-vec2(dot(view,cross(-uGravity,n)),dot(view,-uGravity))*vec2(.53,.39)/max(.065,dot(view,n));
  vec2 wall=abs(step(vec2(0.),ray)-entry)/max(vec2(.001),abs(ray));
  float depth=min(1.,min(wall.x,wall.y));
  vec2 back=clamp(entry+depth*ray,.026,.974);
  vec2 tile=(back+vec2(floor(8.*seed),0.))*.125;
  // Explicit derivatives skip the discontinuity between atlas tiles.
  float room=textureGrad(uStores,tile,dFdx(vUV)*.15,dFdy(vUV)*.15).r;
  float shade=.46+.54*depth;
  float blind=smoothstep(.31+roll,.33+roll,entry.y);
  float slats=cos(entry.y*112.)*(1.-smoothstep(.009,.035,aa.y));
  // The nearest ceiling grid slides with the eye. Suites sharing a
  // corridor switch on in groups, while blinds vary per window.
  float ceiling=step(.968,back.y);
  float pendant=stripAA(fract(depth*1.78)-.5,.076,max(.017,aa.y));
  pendant*=1.-stripAA(back.x-.5,.126,aa.x);
  room=mix(room*shade,.361+.92*pendant,ceiling);
  room=mix(room,.263+.11*slats,blind*.89);
  float lit=step(.626+.107*day,mix(suite,seed,.23+.37*home)+.28*(floorLevel-.5));
  vec3 tungsten=mix(vec3(1.,.647,.343),vec3(1.,.864,.689),roll);
  vec3 tint=mix(vec3(.609,.825,1.),tungsten,step(.245-.12*home,floorLevel));
  float edgeLight=stripAA(local.y+halfPane.y+.028,.012,aa.y)*detail;
  frame+=tint*(.018+.176*lit)*edgeLight;
  vec3 pane=base*vec3(.17,.237,.233)*(.52+.46*roll);
  pane+=glass(view,n,day,sun)*(.5+.65*seed);
  pane+=tint*room*(.033+lit*(.66+.49*roll))*(1.-.44*day);
  if(uTheme==0. && uStudio<.5) {
    vec3 rain=texture2D(uNoise,vUV*vec2(1.04,.075)).rgb;
    float streak=smoothstep(.57,.812,rain.g+.24*(rain.r-.5));
    pane+=vec3(.065,.083,.101)*streak*detail;
    pane+=vec3(.033,.044,.048)*sat((grain.r-.4)*3.)*detail;
  }
  pane*=1.-.24*inset*detail;
  float mullion=min(.034/aa.x,1.-smoothstep(.017-.5*aa.x,.017+.5*aa.x,abs(local.x)));
  pane*=1.-mullion*detail*.76;
  vec3 facade=mix(frame,pane,cover.x*cover.y);
  vec3 farColor=base*.56+.091*tint*(1.-day*.4)+uHorizon*day*.19;
  return mix(farColor,facade,detail)*mix(1.,.78,uStudio);
}

void main() {
  if(uReflection>.5 && dot(vWorld,uPlane.xyz)<uPlane.w-.28)discard;
  vec3 eye=cameraPosition-vWorld;
  float dist=length(eye);
  vec3 n=normalize(vNormal);
  if(dot(n,eye)<0.) n=-n;
  float type=floor(vData.a+.5);
  // Skylight bays use the real tunnel UVs. Its ribs, fans, light fittings
  // and central gate stay in front of the inverted district outside.
  if(uDreamRoof>.5 && (type==18. || type==19.)) {
    float bay=abs(mod(vUV.x+6.,12.)-6.);
    bool roof=type==19. && abs(vUV.y)<7.85;
    bool pane=type==18. && (vUV.y>5.35 || (vUV.y>1.57 && vUV.y<4.48));
    if((roof || pane) && bay>(roof?.33:.8)) discard;
  }
  vec3 c=vData.rgb;
  float sun=sat(dot(uSceneSun,n));
  float brightDay=float(uTheme==1. || uTheme==3.);
#if CITY_DISTRICT == 0
  if(type==55.) c=rainScreen(c,vWorld,n,vUV,dist);
  else if(type==56.) c=shopWindow(c,vWorld,n,vUV,dist);
#elif CITY_DISTRICT == 1
  if(type==31.) c=harbourSurface(c,vLocal,vWorld,n,vUV,dist);
#elif CITY_DISTRICT == 2
  if(type==18. || type==19. || (type>=64. && type<=69.))
    c=refinerySurface(type,c,vWorld,vLocal,n,vUV,dist);
#elif CITY_DISTRICT == 3
  if(type>=44. && type<=46.) c=skyway(type,c,vWorld,n,vUV,eye/max(.001,dist));
#elif CITY_DISTRICT == 4
  if((type>=28. && type<=30.) || (type>=40. && type<=43.))
    c=alpineSurface(type,c,vWorld,n,vUV,dist);
#endif
  else if(type==14. || type>=16.) {
    vec3 point=type==25. || type==26.?vLocal:vWorld;
    c=trackSurface(type,c,point,n,vUV,dist);
  }else if(type==1. || type==7.) {
    if(brightDay>.5) sun*=sunVisibility(vWorld);
    c=tower(c,eye/max(.001,dist),n,float(type==7.),brightDay,sun);
  }else if(type==12. || type==13.) {
    vec3 tex=texture2D(uStores,vUV).rgb;
    if(type==12.) {
      vec3 view=eye/max(dist,.001);
      float facing=sat(dot(view,n));
      c=tex*c*(.521+.515*facing)+glass(view,n,brightDay,sun);
      if(uTheme==0. && uStudio<.5) {
        vec2 glassUV=vec2(vLocal.x+vLocal.z,vLocal.y);
        vec2 streak=texture2D(uNoise,glassUV*vec2(.473,.057)).rg;
        float moisture=smoothstep(.513,.747,streak.y+.31*(streak.x-.5));
        c+=vec3(.115,.139,.145)*moisture;
        c*=vec3(1.093,1.025,.93);
      }
    }else c=tex*c;
    c*=mix(1.,type==12.?.58:.82,uStudio);
  }else if(type==2. || type==9.) {
    if(type==9.) c*=.61+.39*smoothstep(.16,.73,sin(uTime*3.2+.015*vWorld.x));
  }else if(type==3. || type==4.) {
    vec3 tex=type==3.?billboard():texture2D(uSigns,vUV).rgb;
    float pixel=1.-.074*(1.-cos(vUV.y*1263.))*(1.-smoothstep(.0007,.0025,fwidth(vUV.y)));
    float scan=.91+.085*sin(vUV.y*7.+uTime*.8);
    c=tex*c*scan*pixel;
  }else if(type==5.) {
    // Reflective paint on individual steel boards. The point is always
    // ahead of the tail, even when the outside of the bend changes side.
    vec2 q=vec2(fract(vUV.x),vUV.y);
    vec2 aa=max(fwidth(vUV),vec2(.001));
    vec2 edge=min(q,1.-q);
    float border=max(stripAA(edge.x,.019,aa.x),stripAA(edge.y,.018,aa.y));
    float stripe=stripAA(q.x-.25-.759*abs(q.y-.5),.148,aa.x+aa.y*.76);
    vec2 grain=texture2D(uNoise,vUV*.476+vLocal.xz*.049).rg;
    float wear=1.-smoothstep(.66,.882,grain.r+.14*grain.g);
    float retro=.68+.14*brightDay+.23*sat(dot(n,eye/max(dist,.001)))+.34*headlightSpill(vWorld);
    float stud=stripAA(length(edge-.079),.025,max(aa.x,aa.y));
    vec3 plate=mix(vec3(.048,.054,.062),c*retro,stripe*(.72+.28*wear));
    plate*=.77+.37*grain.g+.09*grain.r;
    float close=1.-smoothstep(18.,55.,dist);
    float prism=sin(341.*vUV.x)*cos(347.*vUV.y)*(1.-smoothstep(.004,.009,max(aa.x,aa.y)));
    float head=stripAA(length(edge-.079),.011,max(aa.x,aa.y));
    c=mix(plate*(1.+.163*prism),vec3(.47,.435,.37),max(border,stud))*(1.-.66*head);
    c=agedMetal(c,vUV+vLocal.xz*.126,close*.45);
  }else if(type==11.) {
    // Three rotor blades on each of the aerial camera's four motors.
    vec2 q=vUV*2.-1.;
    if(dot(q,q)>1. || cos(atan(q.y,q.x)*3.+uTime*35.)<.43) discard;
  }else {
    vec3 p=uGravity.y>-.99999?vLocal:vWorld;
    vec2 st=abs(n.y)>.75?p.xz*.25:vec2(abs(n.x)>abs(n.z)?p.z:p.x,p.y)*.25;
    vec3 noise=texture2D(uNoise,st*.34).rgb;
    float light=sat(dot(n,normalize(vec3(-.38,.79,-.51))));
    if(brightDay>.5) {
      sun*=sunVisibility(vWorld);
      light=mix(light,sun,.77);
    }
    float key=sat(.32+light*.5+n.y*.2);
    c*=mix(vec3(.613,.673,.719),vec3(.8,.776,.839),brightDay)*(key*.68+.45);
    c*=.75+.38*noise.r+.12*noise.b;
    c+=vec3(.009,.014,.025)*noise.g;
    c+=vec3(.12,.065,.042)*brightDay*sun;
    if(dist<114. && uStudio<.5) {
      float fine=1.-smoothstep(39.,114.,dist);
      vec3 stains=texture2D(uNoise,st*vec2(1.24,.122)).rgb;
      float dirt=smoothstep(.417,.754,stains.r+.52*(stains.g-.43));
      vec3 micro=texture2D(uNoise,st*2.61).rgb;
      c*=1.+fine*(.371*(micro.b-.5)+.42*(stains.g-.5)-.216*dirt);
      if(type==15. || type==6. || type==8.) c=agedMetal(c,st*4.,(type==15.?.49:.79)*fine);
      else if(type==0.) c=agedConcrete(c,st*4.,.63*fine);
      if(uTheme==0.) {
        vec3 view=eye/max(.001,dist);
        float grazing=sq(1.-sat(dot(n,view)));
        vec3 r=reflect(-view,n)*uCityFrame;
        vec3 shine=textureLod(uGlassCity,r,2.8).rgb;
        c+=shine*(.076+.24*grazing)*(.3+.82*dirt)*fine;
      }
      c+=vec3(.16,.171,.18)*headlightSpill(vWorld)*fine;
    }
    if(type==6.) {
      float gate=p.y*6.;
      float slat=.58+.42*smoothstep(.05,.27,fract(gate));
      c*=mix(slat,.92,smoothstep(.12,.54,fwidth(gate)));
    }
    if(type==15.) {
      c+=glass(eye/max(dist,.001),n,brightDay,sun)*.53;
    }
    if(type==8.) {
      float stripes=step(.5,fract((vUV.x+vUV.y*.41)*1.89));
      c=mix(vec3(.059,.078,.103),c*1.86,stripes);
    }
    if(type==10.) {
      float illumination=.22+.18*cos(6.28318*(fract(vUV.x)-.5));
      c+=mix(uPrimary,uSecondary,vUV.y)*illumination*.59;
    }
  }
  if(uDanger>.5) c=failedGrid(type,c,n,eye/max(dist,.001));
  gl_FragColor=vec4(fogged(c,vWorld),1.);
}
`,_a=[[Ua,Na],[Va],[Ea],[Wa],[Ga]].map((e,t)=>[ys,Fa,...e,"#define CITY_DISTRICT "+t,Ba].join(`
`)),nt=2435905,ie=3553355,Oe=1053472,he=(e,t=1.4)=>[e,2,t];function ct(e,t,a,n,o,l,i){const r=Math.cos(n),s=Math.sin(n);return[e+o*r-i*s,t+l,a+o*s+i*r]}function ot(e,t,a,n,o,l,i,r,s=[0,0,1,1]){const c=(f,u)=>ct(t,a,n,i,f*o*.5,u*l*.5,0);e.quad(c(-1,-1),c(1,-1),c(1,1),c(-1,1),r,s)}function Mt(e,t,a,n,o,l,i,r,s=1.12,c=!0){const f=Array.isArray(r),u=!f&&r<0,p=u?-r-1:0,h=f?r:u?[p*.25+.002,.005,(p+1)*.25-.002,.995]:ro(r);c&&(e.box(...ct(t,a,n,i,0,0,f?-.24:-.17),o+.31,l+.31,.27,Oe,i),e.box(...ct(t,a,n,i,0,l*.5+.13,-.13),o+.32,.079,.37,ie,i)),ot(e,t,a,n,o,l,i,[16777215,f?24:u?3:4,s],h)}function rn(e,t,a,n,o,l,i,r,s,c,f=1){const u=be(c),p=(T,R,I)=>ct(t,a,n,r,T,R,I),h=u()<.36,d=(h?2.87:1.78)+u()*.86,m=Math.max(1,Math.round(l/((h?2.91:3.28)+u()*.7))),v=l/m,x=Math.floor(u()*433),y=Math.floor(u()*297),b=f===1&&!h&&o>18&&l>72&&u()<.54?.16:0,g=(T,R,I,L)=>{const j=I/2,N=L/2,Y=b*Math.min(I,L),K=Y?[[-j+Y,N],[j-Y,N],[j,N-Y],[j,-N+Y],[j-Y,-N],[-j+Y,-N],[-j,-N+Y],[-j,N-Y]]:[[-j,N],[j,N],[j,-N],[-j,-N]],G=K.map(([_,Ve])=>p(_,R*v,Ve));for(let _=0;_<K.length;_++){const Ve=(_+1)%K.length,[H,$]=K[_],[X,re]=K[Ve],ke=Math.max(1,Math.round(Math.hypot(X-H,re-$)/d)),Pe=x+_*31;e.quad(p(H,T*v,$),p(X,T*v,re),G[Ve],G[_],[s,h?7:1],[Pe,y+T,Pe+ke,y+R])}for(let _=1;_<G.length-1;_+=2)e.quad(G[0],G[_],G[_+1],G[_+2],nt)},M=f>0&&l>52&&u()>.46,w=M?Math.ceil(m*(.69+.15*u())):m;if(g(0,w,o,i),f===0)return;const k=M?o*(.66+u()*.2):o,A=M?i*(.7+u()*.2):i;M&&(g(w,m,k,A),b||e.box(...p(0,w*v,0),o+.28,.46,i+.28,ie,r));const S=[3788543,16728674,3276777,8676863,16748095,16078780][Math.floor(u()*6)];if(!h&&u()>.28){const T=(M?w:Math.floor(m*.5))*v,R=k-2*b*Math.min(k,A);for(const I of[-1,1])ot(e,...p(I*(R*.5-.18),(T+l)/2,A/2+.07),.17,l-T,r,he(S,.89));ot(e,...p(0,l-.34,A/2+.08),R,.23,r,he(S,.94))}const z=Math.min(k*.23,7.6);if(u()>.19&&(e.box(...p(k*.08,l+z/2,0),k*.54,z,A*.58,[2765123,6],r),u()>.38)){const T=u()*18+5,R=l+z+T;e.box(...p(k*.18,R-T/2,0),.29,T,.29,ie,r),e.box(...p(k*.18,R,0),.47,.76,.47,[16720962,9,2],r)}if(f<2)return;e.box(...p(0,l,0),k+.28,.39,A+.28,ie,r);const q=w*v;for(const T of[-1,1])e.box(...p(T*(o/2-.19),q/2,i/2),.5,q,.44,nt,r),!h&&o>15&&e.box(...p(T*(o/2),q/2,-i*.25),.29,q,1.57,Oe,r);const P=h?2:4+Math.floor(u()*3);for(let T=P;T<w;T+=P){const R=T*v;if(e.box(...p(0,R,0),o+.46,.33,i+.46,nt,r),h&&R>11){const I=(L,j)=>p(L,R+j,i/2+.25);e.quad(I(-o/2,0),I(o/2,0),I(o/2,.8),I(-o/2,.8),[4543856,6])}else u()>.49&&ot(e,...p(0,R,i/2+.26),o-.7,.115,r,he(S,.94))}}class Dc{constructor(t,a){this.world=t,this.source=a,this.signs=a?.signs??ya(),this.stores=a?.stores??Ca(t.textures.offices.image,t.textures.shops.image),this.compact=!!a}compact=!1;surfaces=new Map;meshes=[];clock=new B(0);signs;stores;get material(){const{world:t}=this,a=this.surfaces.get(t.theme);if(a)return a;const n=eo(t,_a[t.theme],{uTime:this.clock,uAds:new B(t.textures.ads),uClouds:new B(t.textures.clouds),uWeathering:new B(t.textures.weathering),uSigns:new B(this.signs),uStores:new B(this.stores)});return n.defines.CITY=1,this.surfaces.set(t.theme,n),n}prepare(t,a){return t.compileAsync(c1(this.material),a)}batch(t){if(!t.count)return;const a=La(t.geometry(this.compact),this.material);return this.meshes.push(a),this.world.city.add(a),a}skyline(t,a,n,o,l,i=225){const r=be(l);for(let s=0;s<10;s++){const c=new xe;for(let f=0;f<i/10;f++){const u=C*(s+r())/10,p=n+r()*291,h=t+Math.sin(u)*p,d=a-Math.cos(u)*p,m=27+r()**1.68*208,v=13+r()*49,x=[2172490,2368313,2697291,1586001,3420493][f%5];if(rn(c,h,o,d,v,m,v*1.1,u,x,f*763+s,1),r()>.84){const y=Math.min(v*.55,m*.21),b=ct(h,o+m*.47,d,u,0,0,v*.55+.39);Mt(c,...b,y,y*2,u,-1-Math.floor(r()*4),1.11,!1)}}this.batch(c)}}clear(t=0){this.clock.value=0;for(const a of this.meshes.splice(t))a.removeFromParent(),a.geometry.dispose()}dispose(){this.clear();for(const t of this.surfaces.values())t.dispose();this.surfaces.clear(),!this.source&&(this.signs.dispose(),this.stores.dispose())}}const r0=96,bs=[{lap:.245,offset:-73,gate:94},{lap:.44,offset:-73,gate:13},{lap:.718,offset:-73,gate:47},{lap:.056,offset:-97,gate:74}],ws=bs.map(({gate:e})=>e),De=-11,Ms=-5.8,an=5.5,Be=[12102561,31],W=3684418,He=[16759128,2,1.62],Mn=[16724503,9,2.1];function Ct(e,t=e.y){const a={...e,y:t};return(n,o,l=0)=>O(a,n,o,l)}function N0(e,t){const a=C*(t%r0)/r0,n=Math.sin(a),o=-Math.cos(a);let l=0;for(const r of e.nodes)l=Math.max(l,n*(r.x-e.mapX)+o*(r.z-e.mapZ));const i=l+236+34*(1+Math.sin(a*7));return{x:n,z:o,radius:i}}function Oa(e,t){const a=N0(e,t),n=N0(e,t+1);return[e.mapX+(a.x*a.radius+n.x*n.radius)*.5,Ms,e.mapZ+(a.z*a.radius+n.z*n.radius)*.5]}const c0=[3692662,10368804,13596984,11183514,3433830,6435642,9778465,2965586],_e=[16427020,31,1.48],Pt=2.64;function co(e,t,a,n,o,l,i=!1){const r=Ct(t,De),s=(p,h,d)=>r(a+1.265*p,n+Pt*h,o+6.11*d),c=[l,31];for(const p of[-1,1])i?e.grid(140,1,(h,d)=>s(p*(.978+.022*Math.sin(C*35*h)),d,2*h-1),c,[2,0,3,1]):e.quad(s(p,0,-1),s(p,0,1),s(p,1,1),s(p,1,-1),c,[2,0,3,1]),e.quad(s(-1,0,p),s(1,0,p),s(1,1,p),s(-1,1,p),c,[4,0,5,1]);if(e.quad(s(-1,1,-1),s(1,1,-1),s(1,1,1),s(-1,1,1),l),!i)return;e.quad(s(-1,0,-1),s(1,0,-1),s(1,0,1),s(-1,0,1),W);const f=e.count,u=(p,h,d,m,v,x,y)=>e.box(...r(a+p,n+h,o+d),m,v,x,y,t.yaw);for(const p of[-1,1]){for(const h of[.07,Pt-.07])u(p*1.239,h,0,.092,.16,12.26,c);for(const h of[-1,1]){u(p*1.216,Pt/2,h*6.05,.15,Pt,.16,c);for(const d of[.086,Pt-.087])u(p*1.211,d,h*6.044,.19,.178,.199,[8401181,31]),u(p*1.309,d,h*6.044,.008,.063,.117,1576462)}for(const h of[-.981,-.286,.286,.981]){u(h,Pt/2,p*6.143,.053,Pt-.16,.055,12035994);for(const d of[.21,1.56,2.42])u(h,d,p*6.149,.116,.092,.086,W);u(h-Math.sign(h)*.14,.77,p*6.183,.36,.035,.053,12955554)}}e.setUVFrom(f,6,0,31)}function Ha(e,t,a,n){const o=Ct(t,De),l=a===0?-37:0,i=(h,d,m)=>o(22+h,d,l+m),r=(h,d,m,v,x,y,b)=>e.box(...i(h,d,m),v,x,y,b,t.yaw),s=[[1845826,3748151,2569541,2107701][a],31],c=a===0?16.6:11,f=[[-55,8.4,0],[-42,10.6,0],[32,10.6,0],[43,9.5,.6],[53,5.8,1.63],[60,.38,2.64]];for(let h=1;h<f.length;h++){const[d,m,v]=f[h-1],[x,y,b]=f[h];for(const g of[-1,1]){const M=(S,z)=>i(g*S*m,z,d),w=(S,z)=>i(g*S*y,z,x),k=16+(d+55)/115,A=16+(x+55)/115;if(e.quad(M(.82,-1.4),w(.82,-1.4),w(.89,2.2),M(.89,2.2),[8861217,31],[k,-1.4,A,2.2]),e.quad(M(.89,2.2),w(.89,2.2),w(1,c+b),M(1,c+v),s,[k,2.2,A,c]),e.quad(M(1,c+v),w(1,c+b),w(0,c+b),M(0,c+v),W),e.quad(M(1,c+v),w(1,c+b),w(1,c+b+1.37),M(1,c+v+1.37),s,[k,c,A,c+1.37]),e.beam(M(1,c+v),w(1,c+b),.13,.19,5198419),e.beam(M(1,c+v+1.37),w(1,c+b+1.37),.17,.21,13145425),d>=32){const S=(z,q)=>i(g*(m+(y-m)*z),c+v+(b-v)*z+q,d+(x-d)*z);for(const z of[1.8,2.28])e.quad(S(0,z),S(1,z),S(1,z+.072),S(0,z+.072),W);for(let z=0;z<4;z++){const q=z/4;e.quad(S(q,1.38),S(q+.008,1.38),S(q+.008,2.35),S(q,2.35),W)}}}}const u=e.count;for(const[h,d,m]of[f[0],f.at(-1)])r(0,(c+m+.37)*.5,h,d*2,c+m+2.37,.19,s);const p=[15328726,31,1.22];r(0,c+5.51,-43,14.62,11.04,14.27,p),r(0,c+11.15,-40.3,19.86,.54,8.8,p),r(0,c+12.22,-40.3,18.88,1.73,8.1,1254967),r(0,c+13.18,-40.3,19.39,.33,8.66,p),r(0,c+12.3,-48.7,5.26,4.39,3.78,[12274468,31]),r(0,c+14.62,-48.7,5.36,1.16,3.84,W),e.setUVFrom(u,6,0,31);for(const h of[-1,1]){const d=h*7.36,m=(g,M,w)=>i(h*(4.97+g-.78*w),c+M,54+w);e.tube(m(-.42,-1.58,0),m(.25,-1.58,0),.99,6836551,9,.87),e.tube(m(.25,-1.58,0),m(.27,-1.58,0),.68,2038557,9),e.beam(m(.29,-1.6,0),m(.44,-3.33,.22),.37,.44,4341566),e.beam(m(.44,-3.33,-.66),m(.44,-3.33,1.09),.41,.43,4604736);for(const g of[-1,1])e.beam(m(.44,-3.33,.22+g*.77),m(.65,-2.53,.22+g*1.02),.35,.42,4538432);for(const g of[37,46,51]){const M=g===37?9.93:g===46?8.31:6.48,w=c+(g===37?.32:g===46?.92:1.45);r(h*M,w+1.72,g,.16,.8,.17,W),r(h*M,w+2.15,g,.32,.28,.43,He)}for(let g=0;g<3;g++){const M=c+2.81+g*2.9;r(d,M,-43,.16,.82,11.43,2436410),r(d,M-.92,-43,1.11,.18,13.63,12695205),r(d+h*.51,M,-43,.075,.079,13.63,W);for(let w=0;w<5;w++){const k=d+h*.11,A=-48.35+2.38*w;e.quad(i(k,M-.46,A),i(k,M-.46,A+.91),i(k,M+.46,A+.91),i(k,M+.46,A),13024688),(w+g)%3===0&&e.quad(i(k,M-.21,A+1.01),i(k,M-.21,A+2.13),i(k,M+.22,A+2.13),i(k,M+.22,A+1.01),[16758621,2,.83])}}for(let g=0;g<5;g++)r(h*9.48,c+12.3,-44.2+1.94*g,.14,1.84,.13,13287342);for(let g=0;g<10;g++){const M=-9.27+2.06*g,w=-40.3+h*4.1;e.quad(i(M,c+11.4,w),i(M+.14,c+11.4,w),i(M+.14,c+13.2,w),i(M,c+13.2,w),13550772)}r(h*9.35,c+13.49,-36.25,.37,.4,.39,[h===1?16732723:4784052,2,1.62]),r(h*9.66,c+11.3,-37,.42,.31,1.27,He),r(h*3.63,c+13.52,-36.24,.32,.26,.34,He),r(h*1.56,c+15.64,-48.7,1.27,1.09,1.67,W),r(h*8.41,c+4.37,-44,1.8,1.58,6.43,14968613),r(h*8.41,c+5.17,-44,1.73,.44,5.11,14801347);const v=14.8*Math.round((l+h*59)/14.8),x=h===1?3.1:2.15,y=h===1?-8.64:-9.93;r(y,c+x-1.21,h*45,.49,2.67,.57,W),e.beam(i(-12.11,an+.71,v-l),i(y,c+x,h*45),.14,.14,W);const b=(g,M)=>i(h*10.54,c+g,M);for(const g of[1.78,2.16])e.quad(b(g,-33),b(g,32),b(g+.075,32),b(g+.075,-33),W);for(let g=-32;g<32;g+=2.93)e.quad(b(1.31,g),b(1.31,g+.068),b(2.19,g+.068),b(2.19,g),W);for(let g=-3;g<=2;g++)r(h*10.54,c+1.65,g*11,.15,.86,.16,W),r(h*10.54,c+2.15,g*11,.31,.24,.42,He);for(const g of[13.76,14.16])r(h*9.23,c+g,-40.3,.09,.074,8.21,W);for(let g=0;g<3;g++)r(h*9.23,c+13.71,-44.31+g*4,.11,.96,.11,W)}for(let h=0;h<3;h++){const d=c+2.84+h*2.9;r(0,d-.91,-35.78,14.62,.13,.51,12695205);for(let m=-3;m<=3;m++){const v=m*1.93;e.quad(i(v-.59,d-.39,-35.81),i(v+.59,d-.39,-35.81),i(v+.59,d+.39,-35.81),i(v-.59,d+.39,-35.81),(m+h)%4===0?[16758629,2,.81]:2434612)}}r(0,c+17.29,-40,.31,7.98,.31,15655625);for(let h=0;h<3;h++)r(0,c+14.92+h*2.1,-40,6.88-h*1.68,.19,.22,W),r(2.35-h*.68,c+15.61+h*2.1,-40,.1,1.39,.11,W);r(.71,c+16.65,-39.53,2.33,.36,.42,13747639),r(-2.8,c+14.67,-41.62,.23,2.69,.24,W),e.tube(i(-2.8,c+15.03,-41.62),i(-2.8,c+16.31,-41.62),.84,14933457,8,.5),r(0,c+21.28,-40,.47,.43,.39,He),r(0,c+1.63,51,1.46,1.61,1.57,W),r(0,c+5.83,51,.17,8.21,.18,W),r(0,c+10.18,51,.38,.47,.37,He);for(let h=-3;h<=3;h++)for(let d=0;d<5;d++){const m=a===0?Math.min(4-d,1+Math.floor(n()*2)+(h<2?1:0)):1+Math.floor(n()*4);for(let v=0;v<m;v++)co(e,t,22+h*2.65,c+v*Pt,l-26.5+d*12.64,c0[Math.floor(n()*c0.length)])}}function $a(e,t,a,n,o,l,i){const r=Ct(t,De+n),s=(p,h,d)=>r(a+p,h,o+d),c=(p,h,d,m,v,x,y)=>e.box(...s(p,h,d),m,v,x,y,t.yaw),f=2368293,u=11969937;c(0,.43,0,1.52,.48,10.51,_e),c(0,.91,0,1.84,.59,2.63,_e);for(const p of[-1,1]){c(.91*p,.34,0,.32,.48,11.69,_e),c(0,.36,p*5.87,2.28,.61,.57,_e),c(0,.68,p*4.58,2.25,.64,.8,_e),c(0,.87,p*3.98,1.84,.32,.41,W),c(0,.93,p*3.75,1.31,.17,.078,He);for(const h of[-1,1]){const d=4.58*p;for(const x of[-1,1])e.beam(s(h*.85,1.21,d+x*.32),s(h*1.33,l,d+x*.61),.066,.066,W);c(h*1.147,.34,p*5.91,.49,.61,.59,_e),c(h*1.147,.059,p*5.91,.41,.12,.49,W);const m=(x,y)=>s(h*(1.147+x),y,p*6.212);if(e.quad(m(-.21,.13),m(.21,.13),m(.21,.58),m(-.21,.58),[15377173,8]),!i)continue;const v=(x,y)=>s(1.41*h,x,p*y);e.quad(v(.07,5.6),v(.07,6.21),v(.62,6.21),v(.92,5.6),_e),e.tube(s(1.38*h,.46,p*5.94),s(h*1.45,.46,p*5.94),.164,W,8),e.tube(s(1.45*h,.46,p*5.94),s(h*1.48,.46,p*5.94),.088,u,6);for(const x of[-1,1]){const y=(b,g)=>s(h*(.855+x*.11),b,p*g);e.quad(y(.97,4.09),y(.97,5.15),y(1.61,4.83),y(1.61,4.33),_e)}}if(i){c(0,.69,p*5.91,2.8,.11,.74,_e),c(0,.915,p*4.61,2.43,.17,1.16,_e),e.tube(s(-1.064,1.24,p*4.58),s(1.064,1.24,p*4.58),.324,W,8),e.tube(s(-1.14,1.24,p*4.58),s(1.14,1.24,p*4.58),.171,u,6);for(const h of[-.077,.077])for(const d of[-1,1])e.grid(7,5,(m,v)=>{const x=Math.sin(Math.PI*m);return s(p*(.799+x*.49+h+.041*Math.cos(C*v)),.88+.38*x+.041*Math.sin(C*v),d*(1.18+m*3.11))},f);for(const h of[.111,.624])c(.91*p,h,0,.41,.096,11.61,_e);for(const h of[-3.03,-1.22,1.22,3.03])c(1.09*p,.36,h,.13,.69,.16,W);c(p*1.1,.37,0,.043,.29,2.21,[15641362,8])}}}function Ya(e,t,a,n,o){const l=Ct(t,De+an),i=1.1,r=(h,d,m)=>l(h,d*i,a+m),s=(h,d,m,v,x,y,b)=>e.box(...r(h,d,m),v,x*i,y,b,t.yaw),c=e.count,f=a===0,u=f?21.52:24.07;for(const h of[-1,1]){const d=h*3.43;s(h*8,1.12,0,2.26,1.81,12.64,W),s(h*8,2.16,0,2.52,.53,11.73,n),s(h*8,1.22,6.34,2.11,1.41,.12,[15643195,8]);for(const g of[-1,1]){const M=g*8;s(M,6.38,d,1.57,8.16,1.84,n),e.beam(r(M,10.22,d),r(0,28.42,d),1.62,1.81,n),s(M,10.11,d,1.92,.74,2.09,n);const w=(k,A)=>r(M*(1-k)+A,10.24+18.18*k,d+h*.826);for(const k of[-.78,.78])e.quad(w(0,k),w(0,k+.112),w(1,k+.112),w(1,k),6632737);for(const k of[.28,.59,.81])e.quad(w(k,-.83),w(k,.84),w(k+.009,.84),w(k+.009,-.83),6370861)}s(0,10.12,d,15.17,1.04,1.21,n),s(0,37.32,d,1.59,17.75,1.42,n),s(6,29.12,d,60,2.32,1.48,n),s(6,27.97,d,60,.27,1.67,6565665),s(6,30.41,d,60,.25,1.92,n),s(36,29.53,d,1.49,3.8,1.8,n),s(36.17,27.72,d,3.16,.25,3.31,W),s(36.82,29.56,d,.17,3.33,.29,W),s(36.19,31.4,d,.97,.21,1.29,W),s(36.19,31.68,d,.28,.39,.29,Mn),e.tube(r(36,30.27,d+h*.85),r(36,30.27,d+h*1.12),.53,W,8),e.tube(r(36,30.27,d+h*1.12),r(36,30.27,d+h*1.26),.29,n,6),s(37.71,28.8,d,.09,.1,3.38,W);for(const g of[-1,1]){s(37.71,28.29,d+1.61*g,.11,1.12,.114,W);const M=(w,k)=>r(w,k,d+1.61*g);for(const w of[28.24,28.77])e.quad(M(34.58,w),M(37.69,w),M(37.69,w+.085),M(34.58,w+.085),W);for(const w of[34.58,36.04])e.quad(M(w,27.72),M(w+.083,27.72),M(w+.083,28.81),M(w,28.81),W)}s(36.56,28.06,d+1.42*h,1.94,.44,.12,[16427292,8]),e.beam(r(-20.7,30.57,d),r(0,46,d),.24,.24,W),e.beam(r(0,46,d),r(34,30.53,d),.22,.23,W),e.beam(r(0,46,d),r(19,30.53,d),.19,.19,W),s(34.97,27.69,d,1.29,.45,1.17,W),s(34.97,27.38,d,1.06,.21,.99,[16758087,2,2.51]);const m=(g,M)=>r(g,M,d+h*.88);for(const g of[30.97,31.52])e.quad(m(-24,g),m(36,g),m(36,g+.083),m(-24,g+.083),W);for(let g=-24;g<=36;g+=3)e.quad(m(g,30.48),m(g+.091,30.48),m(g+.091,31.56),m(g,31.56),W);const v=(g,M)=>r(g,M,d+h*.762);for(let g=-23;g<36;g+=4.66)e.quad(v(g,28),v(g+.11,28),v(g+.11,30.33),v(g,30.33),7026728);const x=(g,M)=>r(g,M,d+h*.79);for(const g of[-.41,.41])e.quad(x(g,30.38),x(g+.093,30.38),x(g+.093,46.66),x(g,46.66),W);for(let g=30.67;g<46.55;g+=.42)e.quad(x(-.37,g),x(.47,g),x(.47,g+.084),x(-.37,g+.084),W);s(0,37.06,d+h*.86,2.57,.21,2.09,W);const y=(g,M)=>r(g,M,d+h*1.85);for(const g of[37.6,38.09])e.quad(y(-1.23,g),y(1.23,g),y(1.23,g+.081),y(-1.23,g+.081),W);for(const g of[-1.21,.24,1.18])e.quad(y(g,37.09),y(g+.074,37.09),y(g+.074,38.17),y(g,38.17),W);for(const g of[-1,1])e.beam(r(g*1.16,37,d+h*1.73),r(g*.71,35.82,d+h*.49),.13,.16,n);const b=(g,M)=>r(g,M,h*3.91);for(let g=0;g<5;g++){const M=-22.36+g*1.59;e.quad(b(M,31.57),b(M+1.22,31.57),b(M+1.22,32.34),b(M,32.34),g===3?[16755289,2,.79]:1647924)}for(let g=-1;g<=1;g++){const M=g*13+10;s(M,27.87,d+h*.69,1.3,.32,.69,W),s(M,27.66,d+h*.69,1.01,.14,.47,He)}for(let g=0;g<8;g++){const M=(o+22)/8;e.grid(5,1,(w,k)=>r(-22+M*(g+w),27.9-(1.7+.14*(g%3))*Math.sin(w*Math.PI)-.085*k,d),W)}}s(0,46.02,0,1.99,1.22,8.66,n),s(0,46.74,0,2.83,.21,9.86,W),s(0,47.14,0,.37,.56,.36,Mn);for(const h of[-1,1]){s(h*1.31,47.72,0,.094,.094,9.56,W);for(let d=-2;d<=2;d++)s(h*1.31,47.27,d*2.37,.096,1.06,.097,W)}for(const h of[-8,8]){s(h,10.11,0,1.84,1.09,7.11,n),s(h,10.88,0,3.1,.27,9.32,W),s(h,11.54,0,2.17,1.3,3.8,n),s(h,12.43,0,1.04,.21,1.11,He);const d=(m,v)=>r(h+Math.sign(h)*1.47,m,v);for(const m of[11.44,11.94])e.quad(d(m,-4.59),d(m,4.59),d(m+.072,4.59),d(m+.072,-4.59),W);for(let m=-2;m<=2;m++){const v=m*2.27;e.quad(d(10.93,v),d(10.93,v+.091),d(12,v+.091),d(12,v),W)}}for(let h=0;h<6;h++){const d=2.46+h*4.21,m=-9.66+Math.max(0,h-2)*1.82,v=m+(h>=2?1.82:0),x=h%2?-2.91:2.91,y=(b,g,M=0)=>r(m+(v-m)*b+M,d+4.21*b+g,x*(1-2*b));e.beam(y(0,0),y(1,0),1.12,.28,W),e.beam(y(0,1.19,-.51),y(1,1.19,-.51),.093,.09,n),s(m,d,x,1.79,.28,1.19,n);for(let b=0;b<4;b++){const g=(M,w)=>y(b*.25+w,M,-.51);e.quad(g(0,0),g(0,.014),g(1.22,.014),g(1.22,0),W)}if(f)for(let b=0;b<17;b++){const g=(M,w)=>y((b+M)/17,.31-M*4.21/17,w);e.quad(g(0,-.53),g(1,-.53),g(1,.53),g(0,.53),8943977)}}s(-2.38,27.73,2.91,1.76,.37,1.36,n),s(-18.5,31.73,0,9.1,2.4,7.76,6247248),s(-18.5,33.12,0,9.39,.41,7.97,W),s(-13.84,31.69,0,.38,1.24,6.82,3421245),s(o,27.74,0,3.94,1.23,11.32,_e),s(o+2.25,26.64,0,1.67,2.61,2.75,[2308166,15]),s(o+2.25,25.31,0,1.96,.34,3.05,_e),s(o+3.1,26.63,0,.09,2.59,.13,_e),s(o+3.11,26.11,0,.072,.18,2.76,_e),s(o+2.19,25.09,0,.57,.13,1.04,He);for(const h of[-1,1])s(o+2.97,26.61,h*1.33,.19,2.61,.19,_e),s(o+2.08,26.11,h*1.39,1.76,.21,.11,_e),s(o+2.76,25.43,h*1.42,1.03,.47,.13,[16558606,8]),s(o,27.39,h*5.67,2.68,.71,.084,W),s(o,27.39,h*5.78,1.61,.23,.095,He);const p=an+(u-.4)*i;$a(e,t,o,p,a,(27.8-u)*i,f),e.setUVFrom(c,6,0,31),f&&co(e,t,o,p-Pt,a,11419693,!0)}function Xa(e,t,a){const n=Ct(t,De+an),o=(r,s,c,f,u,p,h)=>e.box(...n(r,s,c),f,u,p,h,t.yaw),l=[[15165224,14643257,12141853,15558946][a],31,1.17],i=be(3407+97*a);o(-9,-3.52,0,38,7.04,194,[7694436,31]),o(9.54,-.26,0,1.25,.57,194,Be);for(const r of[-1,1]){o(r*8,.13,0,.54,.26,190,W),o(r*8+.51,.012,0,.095,.043,190,15048014);const s=c=>n(12,c-an,r*106);e.tube(s(-.84),s(1.13),1.42,W,8,1.1),e.tube(s(1.13),s(4.13),.65,r===1?14698559:2333827,8,.39,!1),e.box(...s(4.49),.76,.76,.76,[r===1?16730437:5439457,9,2.3]),o(-11.31,9.34,r*74,.33,18.68,.33,W),o(-11.31,18.72,r*74,.97,.49,4.18,W);for(let c=-1;c<=1;c++)o(-10.8,18.46,r*74+c*1.31,.29,.51,.91,He)}for(let r=-6;r<=6;r++){const s=r*14.8;o(10.33,-2.49,s,.78,4.71,1.53,2171690),o(9.82,-.18,s,1.1,.51,2.19,[15447596,8]),o(9.83,.53,s,.56,.93,.76,W),o(9.83,1.06,s,.95,.29,1.29,W),r%2===0&&o(9.83,1.23,s,.32,.17,.59,He)}for(let r=-6;r<=6;r++)for(let s=0;s<2;s++){if(!r||a===0&&r>0&&s===1)continue;const c=1+Math.floor(i()*(a===0&&r>0?2:4));for(let f=0;f<c;f++)co(e,t,-18+s*3.2,an+f*Pt,r*13.73,c0[Math.floor(i()*c0.length)])}for(const r of a===1?[0,49]:[-44,0,44])Ya(e,t,r,l,r===0?22:-16-i()*4);Ha(e,t,a,i)}function Za(e,t){return e.index===1&&cs.some(([a,n,o])=>Math.abs(e.delta(t,a+(n-1)*o*.5))<=n*o*.5+19)}function Ja(e,t,a){const n=Ct(t),o=n(0,.81),l=ve(a,o),i=Math.hypot(...l),r=Je(l),s=Je(ft(r,[0,1,0])),c=ft(s,r),f=(h,d,m,v,x,y=!1)=>e.grid(6,1,(b,g)=>{const M=tt(o,Fe(r,h+(d-h)*g)),w=m+(v-m)*g;return tt(M,tt(Fe(s,w*Math.cos(C*b)),Fe(c,w*Math.sin(C*b))))},[x,31],y?[8,h,9,d]:[7,h,7,d]);f(0,1.19,.34,.204,6906984),f(.79,.95,.268,.269,12826542),f(1.19,1.206,.204,.089,6182225),f(1.17,i,.091,.089,14077124,!0),f(i-.74,i+.04,.145,.211,W),e.box(t.x,t.y+.22,t.z,1.02,.61,1.26,Be,t.yaw);const u=e.count,p=[6511966,31];for(const h of[-1,1])e.quad(n(h*.32,.56,-.39),n(h*.32,.56,.39),n(h*.32,.996,.124),n(h*.32,.996,-.124),p),e.quad(n(-.32,.56,h*.39),n(.32,.56,h*.39),n(.32,.996,h*.124),n(-.32,.996,h*.124),p),e.quad(n(h*.464,.51,-.557),n(h*.464,.51,.557),n(h*.464,.596,.557),n(h*.464,.596,-.557),p),e.quad(n(-.464,.51,h*.557),n(.464,.51,h*.557),n(.464,.596,h*.557),n(-.464,.596,h*.557),p);e.tube(n(-.371,.81),n(.371,.81),.107,[3420212,31],6),e.setUVFrom(u,7,0),e.quad(n(-.464,.596,-.557),n(.464,.596,-.557),n(.464,.596,.557),n(-.464,.596,.557),p,[12,0,13,1])}function Ka(e,t,a,n,o){const l=t.at(a),i=Ct(l),r=t.half+2.95,s=(y,b,g,M,w,k,A)=>e.box(...i(y,b,g),M,w,k,A,l.yaw),c=(y,b,g,M)=>[i(y-g,b,M-.21),i(y-g+.21,b,M),i(y+g-.21,b,M),i(y+g,b,M-.21),i(y+g,b,-M+.21),i(y+g-.21,b,-M),i(y-g+.21,b,-M),i(y-g,b,-M+.21)],f=(y,b)=>{for(let g=0;g<y.length;g++){const M=(g+1)%y.length;e.quad(y[g],y[M],b[M],b[g],Be)}},u=De-l.y;s(0,u+.41,0,19.6,3.24,8.14,Be),s(0,u+2.12,0,19.96,.35,8.47,Be);const p=c(0,-6.4,8.84,3.46);f(c(0,u+2.15,9.18,3.63),p),f(p,c(0,-2.3,r+2.02,3.46)),s(0,-1.83,0,r*2+4.36,1.12,7.27,Be),s(0,-1.29,0,r*2+4.4,.16,7.36,W);const h=5.14,d=.92,m=y=>r+(d-r)*y,v=15.4,x=m((v-h)/(o-h));s(0,v,0,x*2,1.42,2.44,Be),s(0,o-.64,0,3.97,1.39,3.14,Be),s(0,o+.15,0,4.52,.28,3.51,W);for(const y of[-1,1]){const b=r*y;s(y*9.56,u+2.54,0,.41,.59,.43,Mn);const g=c(b,h,1.63,2.18);f(c(b,-1.37,1.71,2.25),g),f(g,c(d*y,o,1.054,1.57)),s(b,-.8,0,3.98,1.08,5.3,Be),s(b,4.02,0,3.48,.19,4.66,W),s(b,4.56,0,3.82,1.04,4.87,Be),s(y*1.69,o+.49,0,.29,.48,.43,Mn),e.beam(i(y*(x-3.1),v-.51),i(y*(x+.29),v-2.57),2.23,.62,Be);for(const M of[-1,1]){const w=-M;s(b-y*1.31,h+.03,w*2.29,.37,.22,.24,He);let k=Ct(t.at(a,b));const A=n>90?9:7;for(let S=1;S<=A;S++){const z=M*n*.5*S/A,q=t.at(a+z,b),P=Ct(q),T=(I,L,j,N,Y)=>e.quad(k(y*I,L),P(y*I,L),P(y*j,N),k(y*j,N),Y);if(e.quad(k(-1.89*y,-.014),P(-1.89*y,-.014),P(1.05*y,-.014),k(1.05*y,-.014),Be,[14,0,15,1]),T(1.05,-.014,1.05,-1.02,Be),T(1.05,-1.02,-1.89,-1.02,W),k=P,S===A)continue;const R=.41+.555*S/(A-1);Ja(e,q,i(y*m(R),h+(o-h)*R,w*(2.16-.61*R)))}}}}function Qa(e,t,a,n,o,l,i){const r=Math.cos(o),s=Math.sin(o),c=(h,d,m)=>[t+r*h-s*m,n+d,a+s*h+r*m],f=e.count;e.tube([t,De-1,a],[t,De+5,a],2.07,[14918706,31],9,1.81,!1),e.tube([t,De-.36,a],[t,De+.94,a],2.14,[4405300,31],9,2.1,!1),e.grid(14,1,(h,d)=>{const m=1.58-.94*d;return c(m*Math.cos(C*h),(De+5-n)*(1-d),m*Math.sin(C*h))},[16314089,31,1.12]),e.tube([t,De+4.66,a],[t,De+5.28,a],2.46,W,9);for(const h of[-.54,.54])e.beam(c(h,De-n,2.07),c(h,De-n+5.88,2.07),.105,.1,W),e.box(...c(h,De-n+5.89,2.07),.2,.17,.17,He,o);e.box(...c(0,0,-.72),2.49,2.31,5.22,[15655636,31],o),e.box(...c(0,0,-3.38),2.37,.74,.18,W,o),e.box(...c(0,1.43,-2.2),.5,.56,.54,Mn,o),e.tube(c(0,0,1.76),c(0,0,3.17),1.49,[15261130,31],10,1.32,!1),e.tube(c(0,0,3.17),c(0,0,4.09),1.32,[16772321,31],10,.38),e.setUVFrom(f,6,0,31);const u=32+i*C/60,p=n*.56;for(let h=0;h<3;h++){const d=l+h*C/3,m=(v,x)=>{const y=(v-.5)*(.31+2.13*Math.min(x*4.5,(1-x)*1.28))-x*x;return[p*x*Math.cos(d)+y*Math.sin(d),p*x*Math.sin(d)-y*Math.cos(d)]};for(const[v,x,y,b,g,M]of[[.02,.976,0,.31,6,12564921],[.02,.976,.31,1,6,16774108],[.976,1,0,1,1,11621689]])e.grid(1,g,(w,k)=>c(...m(y+(b-y)*w,v+(x-v)*k),2.77),[M,u],(w,k,A)=>[...m(y+(b-y)*k,v+(x-v)*A)])}}function ei(e){const t=be(7934);for(const{x:a,z:n,dx:o,dz:l,n:i,base:r,tower:s}of[{x:116,z:-81,dx:1,dz:-98,n:5,base:41,tower:[68,-423,33]},{x:-124,z:152,dx:6,dz:93,n:4,base:50,tower:[88,356,27]},{x:715,z:-322,dx:87,dz:-18,n:4,base:35,tower:[830,-176,32]},{x:924,z:66,dx:-96,dz:18,n:4,base:46},{x:108,z:110,dx:82,dz:-20,n:4,base:39},{x:407,z:464,dx:86,dz:0,n:4,base:42}]){const c=new xe;s&&ti(c,s[0],s[1],s[2]);const f=r+t()*2;for(let p=0;p<i;p++)Qa(c,a+o*p,n+l*p,f,.56+t()*.08,t()*C,7.5+t()*2.2);const u=e.batch(c)?.geometry.boundingSphere;u&&(u.radius+=16)}}function ti(e,t,a,n){const o=v=>[t,v+De,a],l=(v,x,y)=>[t+y*Math.cos(v),x+De,a+y*Math.sin(v)],i=(v,x,y,b,g=y)=>e.grid(24,1,(M,w)=>l(M*C,v+x*w,y+(g-y)*w),b),r=(v,x,y)=>{for(const b of[.53,1.05])i(v+b,.086,x,8287338);for(let b=0;b<y;b++){const g=C*b/y,M=.052/x;e.quad(l(g-M,v,x),l(g+M,v,x),l(g+M,v+1.14,x),l(g-M,v+1.14,x),W)}},s=be(281*t+51*a),c=e.count;e.tube(o(-1.4),o(3.2),15.76,[3418918,31],22,11.94,!1);for(let v=0;v<76;v++){const x=v>=49,y=x?C*(v-49+s()*.68)/27:C*v/49,b=x?16.3+s()*2.05:(v%2===0?14.91:12.77)+s()*.7,g=x?.26+s()**2*1.39:(15.6-b)*.69+s()*1.55+1.19,M=[[7427399,8349271,5984328,5916734][v%4],31],w=l(y,g,b-.58),k=[],A=[];for(let S=0;S<5;S++){const z=y+C*(S+.32*s())/5,q=x?.66+s()*1.41:1.51+.89*s(),P=[q*Math.cos(z),0,q*Math.sin(z)];k.push(tt(l(y,-.91,b+.43),P)),A.push(tt(l(y,g-(x?.17+s()*.42:.38+.98*s()),b-.34),Fe(P,.56+.31*s())))}for(let S=0;S<5;S++){const z=(S+1)%5;e.quad(k[S],k[z],A[z],A[S],M),e.tri(A[S],A[z],w,M)}}e.setUVFrom(c,10,0,31),e.tube(o(2.22),o(3.81),12.36,Be,24),r(3.76,11.98,28),e.tube(o(3.77),o(6.89),7.24,Be,24),r(6.86,6.89,18);const f=(v,x)=>l(.47+v,x,7.34);for(const v of[-.057,.057])e.beam(f(v,3.7),f(v,7.91),.072,.072,W);for(let v=0;v<11;v++)e.beam(f(-.057,3.96+.29*v),f(.057,3.96+.29*v),.052,.051,W);const u=e.count,p=[12527639,31],h=[16049102,31],d=v=>4.87-1.83*v,m=(n-6.82)/5;for(let v=0;v<5;v++)i(6.82+m*v,m,d(v/5),v%2?h:p,d((v+1)/5));e.setUVFrom(u,6,0,31);for(let v=0;v<3;v++){const x=C*v/3+.92,y=x-Math.PI*.5,b=(g,M,w,k,A,S)=>e.box(...l(x,g,M),w,k,A,S,y);b(5.09,7.25,1.56,2.65,.43,12233624),b(5.02,7.49,1.21,2.46,.11,3617336),b(6.29,7.59,1.29,.086,.19,He);for(const g of[.31,.69,.89]){const M=6.82+(n-6.82)*g,w=d(g);b(M,w,1.14,1.77,.29,12758158),b(M,w+.17,.84,1.48,.11,2170661),b(M,w+.23,.075,1.48,.049,W),b(M-.85,w+.17,1.27,.182,.34,7890515)}}e.tube(o(n-.24),o(n+.39),3.22,W,20,3.95),r(n+.36,3.79,14),e.tube(o(n+.38),o(n+1.36),2.22,6890778,16),e.tube(o(n+1.35),o(n+3.96),.97,[16756803,2,1.3],14),e.tube(o(n+2.17),o(n+3.12),1.12,[16769686,2,2.85],14);for(const v of[1.34,2.64,3.92])i(n+v,.09,2.11,5850168);for(let v=0;v<10;v++){const x=C*v/10;e.beam(l(x,n+1.34,2.11),l(x,n+4.19,2.11),.11,.123,W)}e.tube(o(n+3.96),o(n+4.21),2.53,W,16),e.tube(o(n+4.19),o(n+5.01),2.44,5059628,16,1.76,!1),e.tube(o(n+5.01),o(n+5.51),1.76,5059628,16,.48,!1);for(const v of[.83,3.97])e.beam(l(v,n+.36,3.67),l(v,n+3.79,3.67),.075,.08,W),e.beam(l(v,n+3.79,3.67),l(v,n+5.34,3.67),.036,.04,12301996);e.tube(o(n+5.49),o(n+5.92),.53,W,9),e.box(...o(n+6.96),.12,2.31,.12,W),e.box(...o(n+8.06),.21,.32,.23,Mn)}function ni(e,t,a){const n=Ct(t,De+an)(-25,0),o=a[0]-n[0],l=a[2]-n[2],i=Math.hypot(o,l),r=(c,f,u)=>[n[0]+(c*o+f*l)/i,n[1]+c*(a[1]-n[1])/i+u,n[2]+(c*l-f*o)/i];e.beam(r(0,0,-.47),r(i+4,0,-.47),8.06,.89,6839658);for(const c of[-1,1])e.beam(r(3,c*3.84,.27),r(i,c*3.84,.27),.35,.66,Be);const s=Math.ceil(i/32);for(let c=1;c<s;c++){const f=c*i/s;e.beam(r(f,0,-6.3),r(f,0,-1.18),2.07,1.84,W),e.beam(r(f,-3.78,-1.17),r(f,3.78,-1.17),2.49,.62,Be),e.box(...r(f,c%2?3.84:-3.84,.76),.32,.35,.32,He)}for(let c=6;c<i-9;c+=11){const f=(u,p)=>r(c+p,u,.014);e.quad(f(-.09,0),f(-.09,5),f(.09,5),f(.09,0),15126428)}}function oi(e,t,a){for(const[o,l,i]of cs){const r=new xe;for(let c=0;c<l;c++)Ka(r,t,o+c*i,i,c===1?46:40);const s=e.batch(r);a?.(s)}ei(e);const n=new xe;for(const[o,{lap:l,offset:i,gate:r}]of bs.entries()){const s=new xe,c=t.at(l*t.length,i);Xa(s,c,o),ni(n,c,Oa(t,r)),e.batch(s)}e.batch(n)}const E0=1024,G0=512;function hn(e,t,a,n){return[(e+2)/E0,1-(t+n-2)/G0,(e+a-2)/E0,1-(t+2)/G0]}const St={leaves:[0,256,512].map(e=>hn(e,0,256,256)),timetable:hn(768,0,256,256),girder:hn(0,256,512,256),carriage:[256,384].map(e=>hn(512,e,256,128)),flash:hn(768,256,128,256),books:hn(896,256,128,256)};function si(e,t){const a=e.createLinearGradient(0,0,0,256);for(const[o,l]of[[0,"#174452"],[.08,"#37626c"],[.49,"#3d4f5d"],[.9,"#21303a"],[1,"#0a131a"]])a.addColorStop(o,l);e.fillStyle=a,e.fillRect(0,0,512,256);for(let o=0;o<610;o++){const l=t()*512,i=1+t()**3*16;e.fillStyle=t()<.78?"#01050914":"#bbded40c",e.fillRect(l,0,i,9+t()**2*243)}for(let o=0;o<2500;o++)e.fillStyle=o%3?"#080a0d38":"#a0cde438",e.fillRect(t()*512,t()*256,t()*2.2,t()*2.2);e.fillStyle="#161e24",e.fillRect(0,12,512,5),e.fillRect(0,239,512,5);const n=(o,l)=>{e.fillStyle="#5b241785",e.fillRect(o-2,l,5,3+96*t()**3),e.fillStyle="#12171c",e.beginPath(),e.arc(o,l,3,0,C),e.fill(),e.fillStyle="#91aab5",e.fillRect(o-1.5,l-2.4,3,1.5)};for(let o=0;o<21;o++)for(const l of[24,231])n(16+o*24,l);for(const o of[15,497])for(let l=47;l<230;l+=23)n(o,l)}function zo(e,t){const a=e.createLinearGradient(0,0,0,128);a.addColorStop(0,"#6a4832"),a.addColorStop(.32,"#ffdc9b"),a.addColorStop(1,"#98614a"),e.fillStyle=a,e.fillRect(0,0,256,128),e.fillStyle="#fff9dc",e.fillRect(0,13,256,8),e.fillRect(0,31,256,3);for(const i of[0,132]){e.fillStyle="#312c2b",e.fillRect(i,52,112,69);const r=e.createLinearGradient(0,56,0,117);r.addColorStop(0,"#73615c"),r.addColorStop(.53,"#344051"),r.addColorStop(1,"#63554d"),e.fillStyle=r,e.fillRect(i+4,56,104,61),e.fillStyle=i?"#d4788e":"#52b4ba",e.fillRect(i+4,83,104,1.7);for(let s=0;s<7;s++)e.fillStyle=s%3?"#ffdb90":"#bfc4dc",e.fillRect(i+4+(s*67+i)%88,71+(s*41+i)%30,6.2,2.5)}const n=["#563336","#302b34","#945940","#604839","#343d48"];let o=!1;for(let i=0;i<6;i++){if(i>0&&t()<.25)continue;const r=t()<.63&&!o;o=r;const s=.72+t()*.16;e.save(),e.translate(13+i*44+12*t(),(r?34:69)+t()*14),e.scale(t()<.54?-s:s,s),e.rotate((t()-.5)*.33),e.translate(-53,0),ms(e,Math.floor(t()*3),n[Math.floor(t()*n.length)]),e.restore()}e.strokeStyle="#493836",e.lineWidth=1.8;for(let i=14;i<252;i+=27)e.beginPath(),e.moveTo(i,25),e.lineTo(i,44),e.arc(i,49,5,-Math.PI/2,1.5*Math.PI),e.stroke();e.fillStyle="#3e3535",e.fillRect(0,23,256,3),e.fillRect(131,0,3,128),e.fillStyle="#fff8d2a0",e.fillRect(134,0,1.6,128);const l=e.createLinearGradient(0,0,256,63);for(const[i,r]of[[0,"#13283989"],[.17,"#90423412"],[.58,"#ffd39539"],[.76,"#86c3ff24"],[1,"#0e172f6b"]])l.addColorStop(i,r);e.fillStyle=l,e.fillRect(0,0,256,128);for(let i=0;i<103;i++)e.fillStyle=i%3?"#fffce513":"#1612161f",e.fillRect(t()*256,t()*51,1+t(),3+101*t()**3)}function ai(e,t){const a=e.createRadialGradient(62,120,5,68,128,140);a.addColorStop(0,"#007890"),a.addColorStop(1,"#021119"),e.fillStyle=a,e.fillRect(0,0,128,256);for(let n=0;n<880;n++){const o=256*t(),l=41+(n%2?1:-1)*(42+t()*29)+(256-o)*.18+7*Math.sin(o/21);e.fillStyle=n%3?"#00b4d3ae":"#a2fbffbe",e.beginPath(),e.ellipse(l,o,.3+t(),.5+t()**3*5,.18,0,C),e.fill()}e.fillStyle="#28f7ff",e.beginPath(),e.moveTo(94,15),e.lineTo(20,146),e.lineTo(64,127),e.lineTo(35,242),e.lineTo(111,89),e.lineTo(68,107),e.closePath(),e.shadowColor="#19c6ff",e.shadowBlur=12,e.fill()}function ii(e){const t=be(923),a=(n,o,l,i,r)=>{e.save(),e.translate(n,o),e.beginPath(),e.rect(0,0,l,i),e.clip(),r(e,t),e.restore()};a(0,256,512,256,si),a(512,256,256,128,zo),a(512,384,256,128,zo),a(768,256,128,256,ai),a(896,256,128,256,n=>{n.fillStyle="#c61763",n.fillRect(0,0,128,256),n.strokeStyle="#ff719d",n.lineWidth=3,n.strokeRect(9,9,110,238),n.textAlign="center",n.textBaseline="middle",n.font='bold 84px "Noto Sans SC","Microsoft YaHei",sans-serif',n.fillStyle="#fff3ed",n.fillText("书",64,77),n.fillText("店",64,180)})}const $e=-54,oe=[6842487,15],je=3750216,kn=[16404538,9,1.74],l0=[{tint:4609911,bay:1.42},{tint:9999002,bay:1.68},{tint:3164243,bay:1.87},{tint:7954264,bay:1.39},{tint:3225674,bay:1.28},{tint:6648197,bay:1.56}],ks=(e,t)=>e*256+t*13%149+1,ri={7:{3:27},8:{3:29},9:{3:61,4:49,7:27},10:{5:34},11:{5:60,6:56},12:{3:79,13:39}};function ci(e,t){const a=be(47953),n=[];for(let o=0;o<96;o++){const l=o%2?1:-1,i=e.at(o*e.length/96,l*(36+a()*28));if(o===12&&(i.z-=9.8),!t(e,i.x,i.z,22)||n.some(f=>(f.x-i.x)**2+(f.z-i.z)**2<1225))continue;const r=i.y+11+a()**1.3*116,s=13+a()*6,c=o===10?-2.461:i.yaw+l*1.24;n.push({...i,id:o,yaw:c,rx:Math.cos(c),rz:Math.sin(c),y:r+(o===12?21:o===11?6:0),width:s*(o===10?1.25:1.07)})}return n}function li(e,t,a){const{width:n,id:o,y:l}=t,i=o===10?0:o===11?5:o===12?2:(o*17+Math.floor(o/9))%l0.length,{tint:r,bay:s}=l0[i],c=n/2,f=o===10?c*1.35:o%7===1?c*1.23:c,u=o===10?c*.81:c,p=c*a,h=Math.ceil(a*5),d=[];for(let w=0;w<4;w++){const k=(.5-w)*Math.PI*.5,A=Math.sign(Math.cos(k))*(f-p),S=Math.sign(Math.sin(k))*(u-p);for(let z=0;z<=h;z++){const q=(1-w-z/h)*Math.PI*.5;d.push(O(t,A+p*Math.cos(q),0,S+p*Math.sin(q)))}}const m=ks(i,o),v=Math.round((l-$e)/3.62),x=v>21&&o%5<2&&o%7!==4&&o%13!==7&&o>12&&a<.8?Math.round(v*(o%2?.46:.73)):0,y=$e+(l-$e)*x/v,b=w=>[w[0],y,w[2]],g=(w,k)=>[t.x+(w[0]-t.x)*1.19,k,t.z+(w[2]-t.z)*1.19];let M=o*7;for(let w=0;w<d.length;w++){const k=d[w],A=d[(w+1)%d.length],S=Math.max(1,Math.round(Math.hypot(k[0]-A[0],k[2]-A[2])/s));if(e.quad(b(k),b(A),A,k,[r,44],[M,m+x,M+S,m+v]),x){const z=g(k,y),q=g(A,y);e.quad(g(k,$e),g(A,$e),q,z,[r,44],[M,m,M+S,m+x]),e.quad(z,q,b(A),b(k),oe),e.quad(z,q,g(A,y+.71),g(k,y+.71),7829895)}if(S>=7&&i!==2&&i!==5){const z=(A[0]-k[0])/S,q=(A[2]-k[2])/S;for(let P=2;P<S;P+=4){const T=k[0]+z*P,R=k[2]+q*P,I=[T-q*.15,l,R+z*.15],L=[T,l,R];e.quad(b(L),b(I),I,L,je);const j=[I[0]+z*.087,l,I[2]+q*.087];e.quad(b(I),b(j),j,I,oe)}}M+=S}for(let w=1;w+2<d.length;w+=2)e.quad(d[0],d[w],d[w+1],d[w+2],oe)}function As(e,t){const a="broadcast"in t,{x:n,y:o,z:l,width:i,id:r}=t,s=Math.max(14.2,i*(r===10?.86:.8)),c=(d,m,v)=>[n+v*Math.cos(d),o+m,l+v*Math.sin(d)],f=(d,m,v,x,y)=>e.grid(36,1,(b,g)=>c(b*C,d+(v-d)*g,m+(x-m)*g),y),u=i*.38;f(-.19,u,2.12,s,je),f(2.12,s,2.68,s,oe),f(2.68,s,2.68,s-.82,oe),f(2.68,s-.24,2.85,s-.24,je),f(3.74,s-.19,3.81,s-.19,oe);for(let d=0;d<36;d++){const m=d*C/36,v=(d+1)*C/36;e.quad(c(v,2.68,s-.82),c(m,2.68,s-.82),c(m,7.48,s-.43),c(v,7.48,s-.43),[5593962,45],[2*d,r,2*d+2,r+1]),d%2===0&&(e.quad(c(m,2.68,s-.82),c(m,2.68,s-.24),c(m,7.49,s+.03),c(m,7.49,s-.43),oe),e.quad(c(m,2.82,s-.21),c(m+.009,2.82,s-.21),c(m+.009,7.51,s+.04),c(m,7.51,s+.04),je),e.quad(c(m,-1.92,u),c(m,1.79,s-.44),c(m,2.23,s-.44),c(m,.9,u),oe),e.quad(c(m,1.69,s-1.25),c(m+.047,1.69,s-1.25),c(m+.047,1.8,s-.84),c(m,1.8,s-.84),[16768937,2,1.06]))}f(7.46,s-.43,7.51,s+.22,je),f(7.51,s+.22,7.73,s+.22,[11269861,2,1.06]),f(7.73,s+.22,8.38,s,oe),f(8.38,s,10.21,5.1,9867665);const p=(d,m)=>{const v=s-(s-5.1)*(d-8.38)/1.83;f(d-.02,v,d+.14,v,m)};if(p(8.66,je),p(9.34,oe),!a&&r%2===1){const d=s+.39-i*.44,m=o-$e+12.5,v=12.5-m/2;e.box(...O(t,s+.39-d/2,v),d,m,1.81,oe,t.yaw);for(const x of[-1,1]){const y=(b,g)=>O(t,s-b,12.05+g,x*.93);e.quad(y(0,-m),y(d-.59,-m),y(d-.59,0),y(0,0),[2699587,44],[0,15,4,15+Math.round(m/3.62)])}e.box(...O(t,s+.46,v),.17,m,.78,je,t.yaw),e.box(...O(t,s+.57,v),.11,m,.41,[11665379,2,1.12],t.yaw),e.box(...O(t,s,12.71),.49,.49,.48,kn,t.yaw)}const h=d=>[n,o+d,l];e.tube(h(9.96),h(11.22),5.28,je,12),e.tube(h(11.21),h(22.81),.48,oe,8,.16,!1);for(let d=0;d<3;d++)e.beam(c(C*d/3,11,2.2),h(17.8),.24,.25,je);for(const d of[13,15,17])e.tube(h(d),h(d+.24),1.52-.15*(d-13),oe,8,1.52-.15*(d-13),!1);if(a){e.tube(h(18.9),h(28),1.16,oe,10,.61),e.tube(h(28),h(37),.45,je,8,.24,!1);for(const d of[19.2,21.8,25.4])e.tube(h(d),h(d+.53),1.67,[12568781,15],12)}e.box(...h(a?37.35:23.16),.53,.71,.53,kn)}function fi(e,t){const{x:a,y:n,z:o}=t,l=(i,r)=>{const s=3.5+3.7*(1-r)**2+r**12;return[a+s*Math.cos(i*C),$e+(n-$e)*r,o+s*Math.sin(i*C)]};e.grid(24,12,l,[12434629,46],[0,$e-n-1,29,-1]);for(let i=0;i<12;i++){const r=(s,c)=>[a+c*Math.cos(i*C/12),n+s,o+c*Math.sin(i*C/12)];e.beam(r(-19,3.47),r(1.5,11.8),.61,.84,oe);for(let s=0;s<4;s++)e.beam(l(i/12,s/4),l(i/12,(s+1)/4),.58,.49,i%3?oe:je)}e.box(a,$e+8.5,o,24,17,24,[8816014,6]),e.box(a,$e+17.1,o,24.8,.54,24.8,oe),As(e,t)}function Ss(e,t,a,n,o,l){const i=be(l*391);for(const r of[-1,1]){const s=r*(n-.82);e.box(...t(0,.43,s),a*1.91,.89,1.6,9868186,o),e.box(...t(0,.93,s),a*1.93,.14,1.69,oe,o),e.box(...t(r*(a-.47),.39,0),.29,.89,n*2,oe,o);for(let c=1.5-a;c<a-1;c+=1.38+i()*1.09){const f=1.2+i()*.68,u=1.12+i()*1.19,p=[i()>.42?4281394:2375217,23,.65+i()*.42];for(const h of[-1,1]){const d=(m,v)=>t(c+f*m,u+f*v,s+.84*m*h+.38*v);e.quad(d(-1,-1),d(1,-1),d(1,1),d(-1,1),p,St.leaves[Math.floor(i()*3)])}}}}function hi(e,t){const{id:a,yaw:n,width:o}=t,l=a===10||a%13===11,i=l&&a!==10&&a!==11?.88:a%4===0?.43:.08;if(li(e,t,i),l)As(e,t);else{const r=(f,u,p=0)=>O(t,f,u,p),s=o*.59,c=2.7+a%5*1.15;if(e.box(...r(0,c/2),s,c,s,[6316661,6],n),e.box(...r(0,c),s+.46,.31,s+.46,oe,n),t.y<54&&a%3>0){const f=o*(i>.4?.44:.48);Ss(e,r,f,f,n,a);for(const u of[-1.47,1.47])e.box(...r(u,c+.8),2.39,1.35,2.1,[8882326,6],n),e.tube(r(u,c+1.47),r(u,c+1.71),.74,je,8)}if(a%3>0&&a!==12){const f=c+7.6;e.box(...r(1.2,(c+f)/2,2.33),.19,f-c,.18,oe,n),e.box(...r(1.2,f,2.33),.39,.58,.39,kn)}else for(const f of[-1,1]){const u=f*o*.34,p=o*.496;e.box(...r(u,-6.5,p),.82,34,1.12,oe,n),e.box(...r(u,-6.5,p+.59),.22,34,.09,[10878957,2,.96],n),e.box(...r(u,10.8,p),.42,.59,.4,kn,n)}}}function ui(e,t,a){const n=Math.hypot(a.x-t.x,a.z-t.z);if(n<37||n>132)return;const o=Math.min(t.y,a.y);if(o<73)return;const l=Math.min(o-11,56+t.id%5*3.5),i=Math.atan2(a.z-t.z,a.x-t.x),r={...t,x:(a.x+t.x)*.5,z:(a.z+t.z)*.5,y:l,rx:Math.cos(i),rz:Math.sin(i)},s=(u,p,h)=>O(r,u,p,h),c=2*Math.ceil(n/13),f=n/c;e.box(...s(0,0,0),n,.94,5.78,je,i),e.box(...s(0,6.84,0),n,.54,5.75,oe,i);for(const u of[-1,1]){const p=(m,v)=>s(m*u,v,u*2.59),h=-n/2;e.quad(p(h,.44),p(-h,.44),p(-h,6.64),p(h,6.64),[7109518,45],[0,0,4*c,1]),e.box(...s(0,6.66,u*2.87),n,.119,.15,[14546931,2,.96],i),e.box(...s(0,.43,u*2.86),n,.32,.22,oe,i),e.box(...s(0,1.88,u*2.66),n,.088,.15,oe,i),e.box(...s(0,-.53,u*1.33),n,.28,.27,oe,i);const d=(m,v)=>s(h+f*m,m%2?.51:6.55,u*v);for(let m=0;m<c;m++){e.beam(d(m,2.76),d(m+1,2.76),.36,.52,je),e.beam(d(m,2.96),d(m+1,2.96),.12,.41,[10066597,15]),e.box(...d(m,3.01),.76,.67,.21,oe,i);const v=(y,b)=>s(h+f*m+y,(m%2?.51:6.55)+b,u*3.13);e.quad(v(-.37,-.33),v(.37,-.33),v(.37,.33),v(-.37,.33),[8816017,46],[0,6,1,7]);const x=h+(m+.5)*f;e.box(...s(x,-.5,u*2.11),f*.29,.086,.26,[16768947,2,1.06],i)}}}function pi(e,t,a,n,o){let l=[];for(let i=0;i<n;i++){const r=t.at(a+i*o),s=14.36+.39*Math.cos(C*i/Math.max(1,n-1)),c=[i%2?14847217:7926745,46],f=(h,d,m)=>{const v=Math.cos(h)*(s+d),x=Math.sin(h)*(s+d);return O(r,.989*v-.148*m,1.25+x,.148*v+.989*m)},u=(h,d,m,v,x,y=0)=>e.grid(72,1,(b,g)=>f(b*C,h+(m-h)*g,d+(v-d)*g),x,[0,y,32,y+1]);u(.57,-.83,.57,.83,c,4),u(-.57,-.81,-.57,.81,c,2);for(const h of[-1,1]){u(-.47,h*.92,.48,h*.92,c),u(.48,h*.92,.57,h*.83,oe),u(-.57,h*.81,-.47,h*.92,je);const d=h===1?0:Math.PI,m=(v,x,y=0)=>O(r,h*(t.half+v),x,h*1.84+y);e.beam(m(-.87,-1.26),f(d-h*.174,0,0),1.42,1.12,oe),e.beam(m(-.94,-1.19),f(d-h*.41,0,0),.82,.47,je),e.box(...m(1.53,-.8),.48,1.67,2.03,oe,r.yaw);for(const v of[-1,1]){e.box(...m(1.56,-.86,v*1.06),.67,1.52,.17,9671060,r.yaw),e.tri(m(1.75,-.31,v*.82),m(2.83,-1.16,v*.49),m(1.75,-1.02,v*.82),oe);for(const x of[-.44,-1.25]){const y=b=>m(1.56,x,v*b);e.tube(y(1.13),y(1.29),.149,[4408657,15],6)}}}const p=[Math.PI*.32,Math.PI*.68].map(h=>{const d=f(h,.13,0);return e.beam(f(h,.13,-1.21),f(h,.13,1.21),.78,.82,oe),e.quad(f(h-.014,-.08,1.22),f(h+.014,-.08,1.22),f(h+.014,.31,1.22),f(h-.014,.31,1.22),je),d});for(const h of[.16*Math.PI,.5*Math.PI,.84*Math.PI])e.oriented(f(h,.16,1.02),ve(f(h+.021,.16,1),f(h-.021,.16,1)),ve(f(h,.45,1),f(h,-.13,1)),ve(f(h,.16,1.17),f(h,.16,.87)),oe),e.quad(f(h-.015,-.014,1.18),f(h+.015,-.014,1.18),f(h+.015,.36,1.18),f(h-.015,.36,1.18),je),e.quad(f(h-.011,.07,1.2),f(h+.011,.07,1.2),f(h+.011,.27,1.2),f(h-.011,.27,1.2),[16772555,2,1.17]);if(i)for(const h of[0,1])e.beam(l[h],p[h],.14,.15,je);l=p}}function di(e,t,a){const o=10.666666666666666,l=r=>r*t.length/432,i=(r,s,c)=>{const f=t.at(l(r),-16+s);return[f.x,-28+f.y*.21+c,f.z]};for(let r=a*36;r<(a+1)*36;r++){const s=(f,u=0)=>i(r,f,u),c=(f,u=0)=>i(r+1,f,u);e.quad(s(-4),c(-4),c(4),s(4),[4276301,44],[r*o,-12,(r+1)*o,-4]);for(const f of[-1,1]){const u=f*4;e.quad(s(u,-1.17),c(u,-1.17),c(u,.81),s(u,.81),8815499),e.quad(s(u,.81),c(u,.81),c(u-.32*f,.81),s(u-.32*f,.81),oe)}if(r%4===0){const[f,u,p]=s(0),h=t.at(l(r)).yaw;e.box(f,(u+$e-1)/2,p,2.34,u-$e-1,2.2,8881299,h),e.box(f,u-1.45,p,7.31,1.34,2.53,7895170,h)}}}function vi(e,t,a,n,o,l){const i=$e+a*3.47,r=l&&i>0&&i<55,s=r?1:(n+Math.floor(n/4))%l0.length,{tint:c,bay:f}=l0[s],u=ks(s,n),p=[c,44],h=(M,w,{x:k,z:A,w:S,d:z})=>{const q=$e+M*3.47,P=$e+w*3.47,T=(R,I,L)=>[k+R,I,A+L];for(const R of[-1,1]){const I=S*R,L=z*R,j=n*R;e.quad(T(-I,q,L),T(I,q,L),T(I,P,L),T(-I,P,L),p,[j,u+M,j+Math.round(2*S/f),u+w]),e.quad(T(I,q,L),T(I,q,-L),T(I,P,-L),T(I,P,L),p,[j+77,u+M,j+77+Math.round(2*z/f),u+w])}e.quad(T(-S,P,-z),T(S,P,-z),T(S,P,z),T(-S,P,z),7500670)},d=a>20&&n%5<3?Math.floor(a*(.52+n%7*.06)):0,m={...t};if(d&&(h(0,d,t),m.x+=t.w*(n%3-1)*.14,m.z+=t.d*(n%7/3-1)*.13,m.w*=n%2?.79:.63,m.d*=n%3?.83:.69),h(d,a,m),o)return;const{x:v,z:x,w:y,d:b}=m,g=a>41;if(g){for(const M of[-1,1]){const w=(k,A,S)=>[v+M*k,i+S,x+M*A];e.quad(w(-y,b,0),w(y,b,0),w(y,b,1.16),w(-y,b,1.16),oe),e.quad(w(y,b,0),w(y,-b,0),w(y,-b,1.16),w(y,b,1.16),oe)}if(n%3===0){const M=y*.67;e.box(v+M,i+4,x,.36,8,.35,oe),e.box(v+M,i+8.2,x,.48,.46,.48,kn),e.box(v+M,i+5.1,x,.91,.19,.98,je)}}if(r&&Ss(e,(M,w,k)=>[v+M,i+w,x+k],y,b,0,n),n%4!==0||g){const M=1.87+n%6*.54;e.box(v,i+M/2,x,y*1.12,M,b*1.29,[6910073,6]),(r||n%3===1)&&(e.box(v,i+M,x,y*1.17,.29,b*1.34,oe),e.box(v-1,i+M+1.1,x,y*.58,2.1,b*.51,[9671323,6]))}(n%7===0||r&&n%2===1)&&(e.box(v,i+6,x,.29,12,.29,oe),e.box(v,i+12.25,x,.54,.57,.54,kn))}function*gi(e,t,a){const n=be(685),o=be(1189),l=1080,i=(s,c)=>[e.mapX+s,$e,e.mapZ+c],r=new xe;r.quad(i(-l,-l),i(l,-l),i(l,l),i(-l,l),[4539216,44],[-l,-l-2048,l,l-2048]),yield r;for(let s=-15;s<15;s+=3){const c=new xe;for(let f=s;f<s+3;f++)for(let u=-15;u<15;u++){const p=Math.max(Math.abs(u+.5),Math.abs(f+.5))>12;if(p&&o()<.27)continue;const h=p?o:n;let d=e.mapX+72*(u+.5)+8*(h()-.5),m=e.mapZ+72*(f+.5)+8*(h()-.5),v=9+13*h(),x=9+12*h();u===-9&&f===-3?(d-=8,m+=6,v=13,x=13.5):u===-9&&f===-4?(d-=10,m+=11,v=14,x=9.5):u===-12&&f===-3&&(m-=10);const y=Math.hypot(v,x);if(!a(e,d,m,y+13)||t.some(S=>(S.x-d)**2+(S.z-m)**2<(y+18)**2))continue;const b=Math.floor(h()*451)+1,g=Math.max(Math.abs(d-e.mapX),Math.abs(m-e.mapZ)),M=9+Math.floor(h()**1.15*47)+(p?25:g>690?13:0),w=u===3&&f===-5?29:u===-8&&f===2?60:u===3&&f===4?63:0;if(w){fi(c,{x:d,y:w,z:m,id:b,width:12,broadcast:!0});continue}const k=ri[-u]?.[-f]??M,A=!p&&k>15&&k<32&&!a(e,d,m,91);vi(c,{x:d,z:m,w:v,d:x},k,b,p,A)}yield c}}function zs(){const e=be(2331);return x0(E0,G0,t=>{ii(t);for(let n=0;n<3;n++){t.save(),t.translate(128+n*256,128);for(let o=0;o<43;o++){const l=e()*C,i=88*Math.sqrt(e())*(.88+.12*Math.cos((n+2)*l)),r=i*Math.cos(l),s=(.85+n*.07)*i*Math.sin(l);t.strokeStyle="#141923",t.lineWidth=1.6,t.beginPath(),t.moveTo(r*.24,24+s*.17),t.quadraticCurveTo(r*.51,13+s*.6,r,s),t.stroke();for(let c=0;c<31;c++){const f=e()*C,u=26*Math.sqrt(e()),p=r+u*Math.cos(f),h=s+u*Math.sin(f),d=Math.floor(21+e()**3*177-.52*h);t.fillStyle="rgb("+d+","+d+","+d+")",t.beginPath(),t.ellipse(p,h,2.8+e()*4.1,1.1+e()*1.2,f+e()*.89,0,C),t.fill()}}t.restore()}t.translate(768,0),t.fillStyle="#132340",t.fillRect(0,0,256,256),t.fillStyle="#36ecda",t.fillRect(0,0,256,54),t.fillStyle="#081525",t.font='bold 35px "Exo 2", Arial',t.fillText("N07",13,40),t.font='bold 22px "Microsoft Yahei",sans-serif',t.fillText("中环夜行线",104,36,138);const a=["雾港","中环","极夜大厦","空中庭园"];for(let n=0;n<a.length;n++){const o=82+46*n;t.fillStyle="#36ecda",n<3&&t.fillRect(24,o,4,46),t.beginPath(),t.arc(26,o,8,0,C),t.fill(),t.fillStyle="#d9faff",t.fillText(a[n],51,o+8),t.fillText("0"+(n+1),201,o+8)}})}const it=[5067881,15],Qe=1645613;function qo(e,t,a,n,o=!1){const l=o||n()>.54?.39:.05;e.box(...t(0,l/2),2.23,l,1.27,it,a),e.quad(t(-1,l+.015,.56),t(1,l+.015,.56),t(1,l+.015,-.56),t(-1,l+.015,-.56),1578523);const i=o?1.25:.88+n()*.43,r=o?5.26:3.26*i,s=(n()-.5)*.31;e.tube(t(0,l),t(s,r),.138*i,3221032,7,.076,!1);const c=[3167532,5862196,2380872,4352041][Math.floor(n()*4)];if(l>.1)for(const u of[-1,1]){const p=(h,d)=>t(.48*u+h,l+d,.21+h*u*.48);e.quad(p(-.73,-.13),p(.73,-.13),p(.73,.6),p(-.73,.6),[7508804,23],St.leaves[u+1])}const f=n()*C;for(let u=0;u<6;u++){const p=f+u*2.4,h=s+Math.cos(p)*(1.54-u*.21)*i,d=Math.sin(p)*(.84-u*.141)*i,m=r+(.47+u*(o?.76:.41)+n()*.46)*i;e.tube(t(s,r-.47+n()*.41),t(h,m,d),.067,3154472,4,.024,!1);for(let v=0;v<3;v++){const x=p+v*C/3,y=(1.42+n()*.43)*i,b=y*(.73+n()*.28),g=(n()-.5)*1.48,M=(k,A)=>t(h+Math.cos(x)*y*k-Math.sin(x)*g*A,m+b*A,d+Math.sin(x)*y*k+Math.cos(x)*g*A),w=Math.floor(n()*3);e.quad(M(-1,-1),M(1,-1),M(1,1),M(-1,1),[v===1&&d<-.17?5463602:c,23,.61+n()*.59+.038*u],St.leaves[w])}}}function mi(e,t,a){const n=[1528193,15],o=[5268864,55],l=[12182783,2,1.73],i=(s,c,f,u,p,h,d)=>e.box(...t(s,c,f),u,p,h,d,a),r=(s,c,f=0)=>t(s,2.58+1.68*c*(1-c)+f,c*2.18-1.09);e.grid(1,10,(s,c)=>r((s-.5)*6.21,c),o,[0,0,6.21,2.42]);for(const s of[-2.93,-.96,1.01,2.98]){i(s,1.33,-.83,.102,2.66,.102,n),e.beam(t(s,2.09,-.83),r(s,.52,-.05),.084,.086,n),e.grid(1,8,(c,f)=>r(s+(c-.5)*.125,f,.024),n);for(const c of[-1,1])e.grid(1,8,(f,u)=>r(s+c*.0625,u,.024-.113*f),n)}e.quad(t(-2.9,.2,-.83),t(2.9,.2,-.83),t(2.9,2.58,-.83),t(-2.9,2.58,-.83),o,[0,0,5.8,2.38]);for(const s of[.2,2.54])i(0,s,-.83,5.91,.088,.121,n);for(const s of[-1,1]){const c=s<0?-2.93:2.98;i(0,2.56,1.09*s,6.33,.136,.09,n),i(c,1.36,.63,.115,2.72,.115,n);for(const v of[-.83,.63])i(c,.117,v,.179,.234,.186,it);i(c,.2,-.1,.088,.083,1.47,n),e.quad(t(c,.2,-.83),t(c,.2,.63),t(c,2.56,.63),t(c,2.56,-.83),o,[0,0,1.46,2.36]),i(-.86+1.42*s,.24,-.34,.123,.48,.43,it);const f=-.86+1.42*s;i(f,.412,-.423,.098,.057,.74,it),e.beam(t(f,.419,-.666),t(f,1.084,-.806),.097,.082,it),e.beam(t(f,.443,-.14),t(f,.73,-.229),.051,.052,it),i(f,.726,-.477,.077,.05,.55,it),i(c,2.355,-.08,.13,.36,1.47,n);const[u,p,h,d]=St.timetable,m=(v,x)=>t(c+s*.076,x,-.08+s*v);e.quad(m(.72,2.19),m(-.72,2.19),m(-.72,2.52),m(.72,2.52),[16777215,24,1.09],[u,d-(d-p)*.2,h,d])}i(0,2.85,.43,6.06,.115,.142,n);for(const s of[-1.96,0,1.96])i(s,2.77,.43,1.58,.057,.11,l);for(const s of[-.49,-.31,-.13])i(-.86,.483,s,3.45,.093,.156,8999492);for(const s of[.84,1.01])i(-.86,s,-.711,3.45,.144,.088,8868423);i(2.08,1.35,-.661,1.37,2.29,.14,Qe),e.quad(t(1.44,.296,-.569),t(2.72,.296,-.569),t(2.72,2.404,-.569),t(1.44,2.404,-.569),[16777215,24,1.13],St.timetable)}function xi(e,t,a,n){const o=t.at(a),l=o.yaw+n*Math.PI/2,i=(v,x,y=0)=>O(o,n*(t.half+6.07-y),.16+x,v*n),r=(v,x,y,b,g,M,w)=>e.box(...i(v,x,y),b,g,M,w,l),s=[12371400,15],c=[2508388,15],f=[1583412,15],[u,p,h,d]=St.timetable;e.quad(i(-7,.01,1.72),i(7,.01,1.72),i(7,.01,-1.72),i(-7,.01,-1.72),2238260),e.quad(i(-4.99,.021,1.33),i(4.92,.021,1.33),i(4.92,.021,-1.33),i(-4.99,.021,-1.33),921880),r(0,.72,0,9.74,.87,2.37,c),r(0,1.23,0,9.81,.44,2.38,s),r(.066,2.04,0,9.6,1.31,2.35,Qe),r(.056,2.82,0,9.61,.27,2.37,s),r(1.61,3.09,0,3.57,.37,1.79,[6648447,6]),r(-2.67,3.01,0,1.42,.11,1.48,it),r(-4.87,.47,0,.34,.26,2.35,it),r(4.89,.51,0,.23,.31,2.35,it),r(4.891,.237,.83,.116,.094,.128,Qe),r(4.927,.98,0,.03,.162,.54,14196546);for(let v=0;v<6;v++)r(4.894,1.015+v*.034,-.69,.071,.021,.53,Qe);const m=(v,x,y=0)=>i(-5.01+.142*(x-1.07)-y,x,v);e.quad(m(-1.04,1.07),m(1.04,1.07),m(1.04,2.91),m(-1.04,2.91),Qe),e.quad(m(-.993,1.23,.014),m(.993,1.23,.014),m(.993,2.38,.014),m(-.993,2.38,.014),f),r(-4.92,.89,0,.18,.38,2.08,c),r(-4.966,.83,0,.12,.189,.7,[1514017,6]),r(-5.054,.531,0,.031,.141,.45,15187799);for(const v of[-1,1]){r(0,.063,v*1.72,14.2,.12,.16,it),r(0,1.11,v*1.2,9.77,.102,.034,10626105),r(0,2.74,v*1.19,9.49,.093,.047,c),e.quad(m(v*1.04,1.07),i(-4.72,1.07,v*1.18),i(-4.72,2.91,v*1.18),m(v*1.04,2.91),Qe);const x=(b,g)=>m(v*.49+b,g,.032);e.beam(x(-.39,1.17),x(.09,1.35),.035,.031,Qe),e.beam(x(-.29,1.34),x(.36,1.39),.042,.03,Qe),e.beam(i(-4.64,2.55,v*1.12),i(-5.04,2.41,v*1.42),.076,.064,Qe),r(-5.05,2.24,v*1.42,.158,.397,.19,it);for(let b=0;b<5;b++){const g=(b-2)*1.81,M=(w,k)=>i(g+w,k,v*1.19);if(v===1&&(b===0||b===3)){r(g,1.51,1.21,1.33,2.31,.092,Qe);for(const w of[-1,1])r(g+w*.32,1.67,1.27,.56,1.72,.041,[2308419,15]),r(g+w*.12,1.29,1.314,.051,.43,.06,it);r(g,.391,1.27,1.31,.053,.12,s),r(g,.346,1.273,1.11,.037,.088,[16310193,2,.79])}else{const[w,k,A,S]=St.carriage[b%2],z=(A-w)*.12;e.quad(M(-.83,1.51),M(.83,1.51),M(.83,2.53),M(-.83,2.53),[11650515,24,.73],b>2?[A-z,k,w,S]:[w+z,k,A,S]),e.quad(M(-.83,2.33),M(.83,2.33),M(.83,2.361),M(-.83,2.361),Qe)}}const y=(b,g)=>v<0?m(-b,g,.036):i(4.912,g,b);v>0&&(e.quad(y(1.04,1.29),y(-1.04,1.29),y(-1.04,2.41),y(1.04,2.41),f),r(4.884,.977,0,.07,.392,1.17,[1712426,6])),e.quad(y(.77,2.48),y(-.77,2.48),y(-.77,2.79),y(.77,2.79),[15724513,24,.94],[u,d-(d-p)*.2,h,d]),r(-4.97,.83,v*.88,.137,.29,.45,Qe),r(-5.042,.861,v*.819,.056,.123,.247,[16770492,2,1.43]),r(-5.041,.798,v*1.028,.048,.15,.082,[16746011,2,1.1]),r(4.896,.96,v*.984,.078,.54,.193,[15736356,2,1.19]),r(4.942,1.056,v*.984,.035,.065,.179,[15700004,2,.91]),r(4.942,.854,v*.984,.035,.073,.179,[10920615,15]);for(const b of[-1,1]){const g=b<0?-2.29:3.09,M=(w,k,A)=>i(g+k*Math.cos(w),.46+k*Math.sin(w),v*A);e.grid(9,1,(w,k)=>M(Math.PI*w,.44+.104*k,1.218),Qe),e.grid(18,1,(w,k)=>M(C*w,.44,1.041+.209*k),1118746),e.grid(18,1,(w,k)=>M(C*w,.44-.197*k,1.25+.021*k),1053210),e.grid(18,1,(w,k)=>M(C*w,.243-.051*k,1.271+.019*k),s),e.grid(18,1,(w,k)=>M(C*w,.192-.105*k,1.29-.027*k),[5726062,15]);for(let w=0;w<9;w++){const k=w*C/9;e.tri(M(k,0,1.313),M(k,.088,1.263),M(k+C/9,.088,1.263),it);const A=(S,z)=>M(k+S,z,1.292);e.quad(A(-.16,.151),A(.16,.151),A(.166,.186),A(-.166,.186),724757)}r(g,1.23,v*1.2,.151,.059,.066,[16748052,2,.96])}}}function Po(e,t,a,n){const o=e.count,l=1.55+n()*.28,i=[[8675911,2641268,7943233,5330280][Math.floor(n()*4)],34],r=[n()<.5?14256745:11826781,34];for(const g of[-1,1])e.beam(t(a+.079*g,.79),t(a+.12*g,.065),.13,.14,[Qe,34]),e.box(...t(a+.12*g,.075,.041),.139,.126,.255,[Qe,34]),e.beam(t(a+.17*g,l*.8),t(a+.27*g,l*.61),.139,.144,i),e.beam(t(a+.27*g,l*.61),t(a+.17*g,l*(g===1?.76:.45),g===1?.21:.14),.12,.117,i);const s=n(),c=s>.55,f=[c?3614246:1972249,34],u=(g,M,w,k=0)=>A=>t(a+M*Math.cos(A*C),g*l,k+w*Math.sin(A*C)),p=u(.575,.191,.132),h=u(.777,.229,.149),d=u(.832,.106,.097),m=u(.939,.108,.116,.023),v=u(.997,.088,.103,.006),x=(g,M,w)=>e.grid(8,1,(k,A)=>{const S=g(k),z=M(k);return[D(S[0],z[0],A),D(S[1],z[1],A),D(S[2],z[2],A)]},w);x(u(c?.344:.42,.235,.165),p,i),x(p,h,i),x(h,d,i),x(d,u(.858,.065,.077,.018),r),x(u(.857,.066,.091,.056),m,r),x(m,v,f),x(v,u(1.018,.012,.012),f);const y=[9778236,2110026,2704204,2697273,4084583][Math.floor(s*5)],b=(g,M,w)=>t(a+.169+M*Math.cos(g),l+w+(s-.5)*M*.43*Math.sin(g),.179+M*Math.sin(g));e.tube(b(0,0,-.425),b(0,0,.52),.016,[13225437,34],5,.011,!1);for(let g=0;g<9;g++){const M=g*C/9,w=(g+1)*C/9,k=[y,34,g%2?.93:1.16];e.tri(b(0,0,.491),b(M,.426,.37),b(w,.426,.37),k);const A=b((M+w)/2,.665,.224);e.tri(b(M,.426,.37),b(M,.709,.164),A,k),e.tri(b(M,.426,.37),A,b(w,.426,.37),k),e.tri(b(w,.426,.37),A,b(w,.709,.164),k)}e.setUVFrom(o,n()*C,t(0,0)[1])}const To=[[61,-1,"tree"],[79,1,"tree"],[97,-1,"tree"],[99,1,"shelter"],[137,1,"tree"],[148,-1,"shelter"],[149,1,"crowd"],[164,-1,"tree"],[173,1,"tree"],[1132,1,"tree"],[1145,1,"crowd"],[1156,-1,"station"],[1159,1,"tree"],[1163,-1,"tree"],[1184,-1,"tree"],[1185,1,"crowd"],[1193,1,"shelter"],[1199,1,"tree"],[1202,-1,"tree"],[1210,1,"tree"],[1226,1,"tree"],[1242,1,"tree"],[1259,1,"tree"],[1951,-1,"crowd"],[1959,-1,"tree"],[1965,-1,"crowd"],[1959,1,"shelter"],[1972,1,"tree"]];function qs(e,t,a,n){const o=t.step*a,l=To.find(([p,h])=>h===n&&a===Math.round(p/t.step));if(!l&&(a%8!==(n>0?5:3)||a>t.count-6||To.some(([p,h])=>n===h&&Math.abs(o-p)<13)||io.some(p=>Math.abs(t.delta(o,t.length*p))<11))||t.inTunnel(o-9)||t.inTunnel(o+9)||Math.abs(t.delta(o,Math.round(3*o/t.length)*t.length/3))<8)return;const i=t.nodes[a],r=be(127+361*a),s=(p,h,d=0)=>O(i,n*(t.half+2.91-d),.16+h,p*n),c=i.yaw+n*Math.PI/2,f=r();let u=l?.[2];if(!u)if(f<.54)u="tree";else{if(ls(t,o,n))return;if(f<.61&&Math.abs(i.curvature)<.006)u="shelter";else if(f<.75)u="crowd";else return}u==="tree"?qo(e,s,c,r):u==="crowd"?(Po(e,s,0,r),r()<.66&&Po(e,s,-1.61,r)):(mi(e,s,c),u==="station"&&qo(e,(p,h,d=0)=>s(p+1.67,h,d-1.97),c,r,!0))}const de=256;function yi(e,t){const a=Float32Array.from({length:de/2},(o,l)=>Math.cos(l*C/de)),n=Float32Array.from({length:de/2},(o,l)=>Math.sin(l*C/de));for(const o of[1,de])for(let l=0;l<de;l++){const i=l*(de/o);for(let r=1,s=0;r<de;r++){let c=de>>1;for(;s&c;)s^=c,c>>=1;if(s|=c,r>=s)continue;const f=i+r*o,u=i+s*o,p=e[f],h=t[f];e[f]=e[u],t[f]=t[u],e[u]=p,t[u]=h}for(let r=1;r<de;r*=2){const s=de/(r*2);for(let c=0;c<de;c+=2*r)for(let f=0;f<r;f++){const u=i+(c+f)*o,p=u+r*o,h=a[f*s],d=n[f*s],m=e[p]*h-t[p]*d,v=e[p]*d+t[p]*h;e[p]=e[u]-m,t[p]=t[u]-v,e[u]+=m,t[u]+=v}}}}function bi(){const e=be(42319),t=de*de,a=new Float32Array(t),n=new Float32Array(t),o=h=>(h<de/2?h:h-de)*C/32;for(let h=0;h<de;h++)for(let d=0;d<de;d++){const m=o(d),v=o(h),x=m*m+v*v;if(!x)continue;const y=.17+.83*v*v/x,g=Math.exp(-.5/(x*2.1**2)-.5*x*.057**2)*y/x*Math.sqrt(-2*Math.log(1-e())),M=e()*C;a[h*de+d]=g*Math.cos(M),n[h*de+d]=g*Math.sin(M)}yi(a,n);const l=new Float32Array(t*4);let i=0,r=0,s=0;for(let h=0;h<de;h++)for(let d=0;d<de;d++){const m=h*de+d,v=a[h*de+(d+de-1)%de],x=a[h*de+(d+1)%de],y=a[(m+t-de)%t],b=a[(m+de)%t],g=v-x,M=y-b,w=a[m],k=4*w-v-x-y-b;l[4*m]=g,l[4*m+1]=M,l[4*m+2]=w,l[4*m+3]=k,i+=g*g+M*M,r+=w*w,s+=k*k}const c=h=>.145*Math.sqrt(t/h),f=[c(i),c(i),c(r),c(s)],u=new Uint8Array(4*t);for(let h=0;h<u.length;h++)u[h]=Math.round(255*Rt(.5+l[h]*f[h%4]));const p=new no(u,de,de);return p.wrapS=p.wrapT=rs,p.minFilter=oo,p.magFilter=so,p.anisotropy=4,p.generateMipmaps=!0,p.needsUpdate=!0,p}function wi(e,t){const a=new B(t?bi():null);e.uniforms.uSwell=a,t&&e.addEventListener("dispose",()=>{a.value?.dispose(),a.value=null})}function Mi(e,t,a,n,o=2048){const l=new Uint8Array(o*o),i=o*.5-a,r=o*.5-n,s=8,c=(u,p,h,d)=>{const m=Math.max(0,Math.floor(Math.min(u,h)-s)),v=Math.max(0,Math.floor(Math.min(p,d)-s)),x=Math.min(o,Math.ceil(Math.max(u,h)+s)),y=Math.min(o,Math.ceil(Math.max(p,d)+s)),b=h-u,g=d-p,M=1/Math.max(1e-8,b*b+g*g);for(let w=v;w<y;w++)for(let k=m;k<x;k++){const A=k+.5-u,S=w+.5-p,z=Rt((A*b+S*g)*M),q=Math.sqrt((A-z*b)**2+(S-z*g)**2),P=w*o+k;q<s&&(l[P]=Math.max(l[P],Math.round(255*(1-q/s))))}};for(const u of e){const p=u.geometry,h=p.index;if(!h||!u.visible||p.hasAttribute("aRibbon"))continue;const d=p.getAttribute("position"),m=(v,x,y)=>{const b=t-d.getY(v),g=b/(d.getY(x)-d.getY(v)),M=b/(d.getY(y)-d.getY(v)),w=d.getX(v),k=d.getZ(v);c(i+w+(d.getX(x)-w)*g,r+k+(d.getZ(x)-k)*g,i+w+(d.getX(y)-w)*M,r+k+(d.getZ(y)-k)*M)};for(let v=0;v<h.count;v+=3){const x=h.getX(v),y=h.getX(v+1),b=h.getX(v+2),g=d.getY(x)<t,M=d.getY(y)<t,w=d.getY(b)<t;g===M&&g===w||(g===M?m(b,x,y):g===w?m(y,b,x):m(x,y,b))}}const f=new no(l,o,o,K1);return f.magFilter=so,f.minFilter=oo,f.generateMipmaps=!0,f.needsUpdate=!0,{texture:f,bounds:new Ie(i,r,1/o,s)}}const ki=`varying vec3 vWorld;
varying vec3 vLocal;
uniform sampler2D uSea;
uniform mat4 uSeaVP;
uniform float uSeaActive;
uniform sampler2D uFoam;
uniform sampler2D uSwell;
uniform vec4 uFoamBounds;

// A low layer of morning cloud seen through the gaps between viaducts.
vec3 undercast(vec2 q,vec3 ray) {
  vec2 drift=uWeatherTime*vec2(.00038,.00016);
  vec2 p=q*.0018+drift;
  float bank=texture2D(uNoise,p).r;
  float detail=texture2D(uNoise,p*3.72+drift).r;
  float edge=texture2D(uNoise,p+uSun.xz*.014).r;
  float bright=smoothstep(.34,.63,bank+.35*(detail-.5)+.4*(bank-edge));
  return mix(vec3(.41,.394,.654),mix(horizonLight(ray),vec3(.94,.76,.825),.62),bright);
}

float swellWave(float phase) {
  return sin(phase)*(1.-smoothstep(1.,3.1,fwidth(phase)));
}

vec3 bayWater(vec2 q,vec3 ray) {
  float t=uWeatherTime;
  float distanceToEye=length(vWorld-cameraPosition);
  float farWater=smoothstep(85.,410.,distanceToEye);
  // Each band propagates in its own direction, with faster phase speeds
  // for the long waves. Bend the short ripples over the larger crests.
  mat2 wind=mat2(.91,-.415,.415,.91);
  mat2 turn=mat2(.82,.572,-.572,.82);
  mat2 eddy=mat2(.589,-.808,.808,.589);
  vec2 p=wind*q;
  vec2 gust=texture2D(uNoise,p*.0039+vec2(.0008,.0023)*t).rg-.5;
  vec4 swell=texture2D(uSwell,p/58.7+vec2(.004,.054)*t+.17*gust).rgba-.5;
  vec4 chop=texture2D(uSwell,turn*(p/21.3)+vec2(-.012,.089)*t+.13*gust+.226).rgba-.5;
  vec2 local=p+vec2(.46,.68)*swell.z+vec2(.137,-.193)*chop.z;
  vec4 ripple=texture2D(uSwell,local/7.64+vec2(.007,.152)*t+.581,-.3).rgba-.5;
  vec4 fine=texture2D(uSwell,eddy*(local/2.91)+vec2(.023,.205)*t,-.25).rgba-.5;
  float exposure=sat(.59+1.81*gust.x+.64*swell.z);
  vec2 slope=.438*swell.xy+.364*(chop.xy*turn);
  slope+=(.247*ripple.xy+.208*(fine.xy*eddy))*(.78+.47*exposure);
  vec2 gradient=(slope*wind)*(1.+.57*swell.z+.37*chop.z);
  vec3 n=normalize(vec3(gradient.x,1.,gradient.y));
  vec3 r=reflect(ray,n);
  vec3 sky=mix(horizonLight(r),uSky,smoothstep(.02,.75,r.y));
  float facing=sat(-dot(ray,n));
  float fresnel=.081+.715*pow(1.-facing,4.45);
  float upwell=sat(.38+.87*swell.z+.59*chop.z+.42*ripple.w+.49*gust.x);
  vec3 sea=mix(vec3(.028,.064,.107),vec3(.131,.237,.302),upwell);
  if(uSeaActive>.5) {
    // Distort along and across the visible horizon in the harbour's own
    // frame. Fade at the reflection edge so a rolling deck never sees a
    // stretched copy of the last texel in the mirror.
    vec4 project=uSeaVP*vec4(vWorld,1.);
    vec2 uv=project.xy/project.w*.5+.5;
    vec2 d=vec2(dot(gradient,vec2(ray.z,-ray.x)),dot(gradient,ray.xz));
    vec2 st=uv+d*vec2(.099,.258)*(1.-.67*farWater);
    vec2 border=min(st,1.-st);
    float mask=smoothstep(.0,.038,min(border.x,border.y));
    vec2 tap=vec2(.22,1.28)/vec2(textureSize(uSea,0));
    vec3 reflection=texture2D(uSea,st).rgb*.62;
    reflection+=texture2D(uSea,st+tap).rgb*.19;
    reflection+=texture2D(uSea,st-tap).rgb*.19;
    sky=mix(sky,reflection,mask*(1.-.25*farWater));
  }
  vec3 displaced=vec3(gradient.x*3.42,.91*swell.z+.35*chop.z,gradient.y*3.42);
  float shadow=sunVisibility(vWorld+uCityFrame*displaced);
  vec3 color=mix(sea,sky*vec3(.72,.78,.84),fresnel)*(.88+.12*shadow);
  // A narrow copper path is broken into individual flashes by normals
  // facing halfway between sun and eye. Widen it for subpixel wavelets.
  vec3 bisector=normalize(uSun-ray);
  float spec=sat(dot(n,bisector));
  float highlight=pow(spec,mix(1124.,218.,farWater));
  float path=pow(spec,84.);
  float broad=pow(sat(dot(r,uSun)),45.);
  color+=vec3(1.,.523,.227)*(.162*broad+.47*path+1.75*highlight)*(.12+.88*shadow);
  float ridge=.32*swell.w+.39*chop.w+.61*ripple.w+.41*fine.w+.18*swell.z+.11*chop.z;
  float crest=smoothstep(.096,.354,ridge+.088*ripple.z)*(.54+.65*exposure);
  color+=vec3(.191,.211,.229)*crest*(.61+.39*shadow);
  color+=vec3(.665,.365,.188)*crest*broad*shadow;
  // Break the line of foam around each hull, pier and rock with the same
  // two wave fronts. Leave a darker band of sheltered water behind it.
  vec2 uv=(q+uFoamBounds.xy)*uFoamBounds.z;
  vec2 rim=min(uv,1.-uv);
  float line=texture2D(uFoam,uv).r*smoothstep(.0,.01,min(rim.x,rim.y));
  float coast=(1.-line)*uFoamBounds.w;
  float surf=coast-3.01*chop.z-2.32*ripple.z+1.31*gust.x-3.13*ridge;
  float roll=swellWave(surf*2.28+t*2.2+3.18*swell.z);
  float foam=1.-smoothstep(.29,2.31,surf+.76*roll);
  foam+=.56*(1.-smoothstep(1.77,6.22,surf))*smoothstep(.21,.96,roll+chop.x+fine.y);
  foam*=smoothstep(0.,.26,line);
  color*=1.-.33*line*line;
  color+=vec3(.025,.082,.088)*line;
  color=mix(color,vec3(.817,.799,.764),sat(foam)*sat(.54+.25*shadow+1.37*ripple.w+1.21*chop.y+1.3*fine.z));
  return color;
}

void main(){
  // The foam atlas and the wind directions live in harbour coordinates.
  vec3 ray=normalize(vWorld-cameraPosition)*uCityFrame;
  vec3 color=uTheme==1.?bayWater(vLocal.xz,ray):undercast(vLocal.xz,ray);
  color=fogged(color,vWorld);
  // Match the sky dome at the far clipping plane in high replay shots.
  if(uTheme==1. && uGravity.y<-.999) {
    vec3 horizon=mix(horizonLight(ray),uSky*.44,smoothstep(.0,.38,-ray.y));
    color=mix(color,horizon,smoothstep(1050.,1530.,length(vWorld-cameraPosition)));
  }
  gl_FragColor=vec4(color,1.);
}
`;class Do extends xe{fittings=[];detail(t){this.fittings.push(t)}finish(t,a){const n=this.indexCount;for(const l of this.fittings)l();const o=t.batch(this);return o&&n<this.indexCount&&a?.push({mesh:o,farCount:n}),o}}function Ro(e,t,a=!1){for(const n of e){const o=n.mesh.geometry,l=!t||o.boundingSphere.distanceToPoint(t)<(a?178:327);o.setDrawRange(0,l?1/0:n.farCount)}}const J=-8.8,ee=[6845050,64],le=[3949131,64],rt=[11583174,64],zn=[11357753,64],lo=[5799066,64],Re=[15378999,64,1.76],gt=[16756060,2,1.97],fo=[13823743,2,1.77],y0=[16717836,9,2.4];function It(e,t,a,n,o=Math.round((n-t[1])/4.8)){const l=Math.max(1,Math.round(Math.hypot(t[0]-a[0],t[2]-a[2])/6)),i=16+Math.abs(Math.round(t[0])%41),r=128+Math.round(t[2])%53;e.quad(t,a,[a[0],n,a[2]],[t[0],n,t[2]],le,[i,r,i+l,r+o])}function Ai(e,t,a,n,o,l){const i=t.yaw+a*Math.PI*.5,r=(p,h,d=0)=>O(t,-a*d,h,a*p),s=5.4+n,c=n*.825;e.box(...r(0,(J+s)/2),2.12*n,s-J,2*c,le,i),e.box(...r(0,s),2.23*n,.44,1.76*n,ee,i);const f=Math.floor(o*3);for(const p of[-1,1]){const h=(w,k,A)=>r(w,k,p*(c+A)),d=p*(1.06*n+.036);It(e,r(d,J,-c),r(d,J,c),s),e.quad(h(-n,J,.01),h(n,J,.01),h(n,s,.01),h(-n,s,.01),[8483432,64],[-18-n,J,-18+n,s]);const m=(w,k)=>h(w*n,s+k,.046);e.quad(m(-1,-3.33),m(1,-3.33),m(1,-.92),m(-1,-.92),[5464170,1],[0,f,9,f+1]);for(let w=-2;w<=2;w++){const k=n*w*.508;e.box(...h(k,(J+s)*.5,.147),.24,s-J,.33,ee,i)}const v=n*.5*p,x=s+o*(p<0?1.22:.91),y=w=>r(v,w),b=w=>n*(.136+.125*(x-w)/(x-s)),g=b(x)+.22,M=Math.min(3.45,(x-s)*.13);for(let w=0;w<=5;w++){const k=w===5?s:x-(w+1)*M,A=x-w*M;e.grid(16,1,(S,z)=>{const q=k+(A-k)*z;return r(v+Math.cos(C*S)*b(q),q,Math.sin(C*S)*b(q))},[w%2===0?12466221:12764095,64])}e.tube(y(x-.44),y(x),g,le,12);for(const w of[-1,1]){const k=r(v+w*g*.8,x+.18);e.box(...k,.31,.38,.31,y0,i),l.beacons.push(k)}l.vents.push(y(x)),e.box(...r(v,s+1.2),.78*n,2.4,.78*n,ee,i),e.detail(()=>{const w=k=>r(v,k,b(k)+.24);e.tube(w(s+2.3),w(x-5*M),.118,le,6,.118,!1);for(let k=s+4;k<x-5*M;k+=6)e.tube(y(k),y(k+.156),b(k)+.09,le,12,b(k)+.09,!1);for(const k of[s+.78,s+1.42])e.quad(h(-n,k,.24),h(n,k,.24),h(n,k+.081,.24),h(-n,k+.081,.24),Re);for(let k=-4;k<=4;k++){const A=n*k/4;e.quad(h(A-.05,s,.24),h(A+.05,s,.24),h(A+.05,s+1.45,.24),h(A-.05,s+1.45,.24),Re)}}),e.box(...h(-v,s+1.15,.26),.105,1.91,.105,ee,i),e.box(...h(-v,s+2.12,.31),.74,.23,.35,fo,i),e.box(...h(0,4.29,.56),1.76,.24,.55,gt,i),l.lamps.push(h(0,4.29,.84))}const u=J+.42;e.box(...r(0,(4.02+u)/2,c+.19),n*.72,4.02-u,.52,le,i),e.box(...r(0,(3.78+u)/2,c+.51),n*.62,3.78-u,.17,[6509407,6],i),e.box(...r(-.62*n,3.02,c+.41),1.94,2.52,.68,rt,i),e.box(...r(-.62*n,3.02,c+.78),1.54,.93,.11,[2369332,6],i)}function Si(e,t,a,n,o){const l=(i,r,s=0)=>t(a*(2.72-1.93*i),o-14*(1-i)+s,n+r);e.detail(()=>{for(let r=0;r<66;r++){const s=r/66,c=(r+1)/66,f=l(s,-.07,14/66),u=l(s,.98,14/66);e.quad(l(s,-.07),l(s,.98),u,f,le),e.quad(f,u,l(c,.98),l(c,-.07),ee)}}),e.grid(24,1,(i,r)=>l(i,1,r*.37-.12),le);for(const i of[.79,1.38])e.grid(24,1,(r,s)=>l(r,1,i+s*.082),Re);for(let i=0;i<=12;i++){const r=i/12;e.quad(l(r,1),l(r+.004,1),l(r+.004,1,1.44),l(r,1,1.44),Re),i%2===0&&e.beam(l(r,1),l(r,-1.16,-1.92),.17,.18,ee)}}function Co(e,t,a,n,o,l,i,r=!1){const s=l?n:n*.57,c=l?o*.45:o,f=l?24:16,u=t.yaw+a*Math.PI*.5,p=(y,b,g=0)=>O(t,-a*g,b,a*y),h=(y,b,g)=>p(Math.sin(y)*g,b,Math.cos(y)*g),d=(y,b,g,M,w=b)=>e.grid(f,1,(k,A)=>h(k*C,y+A*g,b+(w-b)*A),M);e.grid(f,1,(y,b)=>h(y*C,c+(J-c)*b,s),[l?12630191:11451074,65],[0,0,48,c-J]);const m=s*.23,v=l?-1:-13;e.grid(f,1,(y,b)=>h(y*C,c+b*1.4,s+b*(m-s)),[11249308,65],[0,v,48,v-(s-m)]),e.tube(p(0,c+1.37),p(0,c+2.41),m,ee,10),e.box(...p(0,c+2.65),.47,.62,.47,y0),i.beacons.push(p(0,c+2.7));const x=s+1.09;if(l)for(let y=0;y<4;y++){const b=(y+.5)*C/4,g=(M,w)=>h(b+M/x,c+w,x);e.quad(g(-.32,.91),g(.32,.91),g(.32,1.26),g(-.32,1.26),gt),i.lamps.push(g(0,1.09))}r&&s>=8.7&&c>15.2&&Si(e,h,a,x,c-.43);for(let y=c-.43;y>.77;y-=14){d(y-.21,x,.26,le),d(y,s,0,ee,x),d(y+1.3,x,.095,Re),e.detail(()=>{d(y+.72,x,.076,Re);for(let b=0;b<f;b++){const g=b*C/f,M=.051/x;e.quad(h(g-M,y,x),h(g+M,y,x),h(g+M,y+1.38,x),h(g-M,y+1.38,x),Re)}});for(let b=0;b<4;b++){const g=b*C/4,M=y-2.77,w=(k,A,S)=>h(g+k/s,M+A,s+S);i.lamps.push(w(0,.019,.49)),e.quad(w(-.45,.17,.47),w(.45,.17,.47),w(.45,-.09,.47),w(-.45,-.09,.47),gt),e.quad(w(-.48,.18,.5),w(.48,.18,.5),w(.48,.18,-.2),w(-.48,.18,-.2),le),e.quad(w(-.071,2.53,.91),w(.071,2.53,.91),w(.071,1.31,-.16),w(-.071,1.31,-.16),ee)}if(!l||r&&y===c-.43){const b=(g,M=0)=>h(-.47,y+g,x+M);e.box(...b(1.19),.108,2.39,.101,ee,u),e.beam(b(2.37),b(2.56,.39),.1,.1,ee),e.box(...b(2.56,.49),.48,.21,.41,fo,u)}}for(const y of[-1,1]){const b=y*s*.58,g=c*(y<0?.68:.82),M=s+1.54,w=y===1?lo:zn,k=.84,A=(S,z,q=0,P=0)=>{const T=k+.36*Math.sin(C*S);return p(b+.36*Math.cos(C*S),g-k+T*Math.sin(z)+q,M-k+T*Math.cos(z)+P)};e.grid(8,1,(S,z)=>A(S,0,z*(J-g+k)),w),e.grid(8,r?4:2,(S,z)=>A(S,Math.PI*z*.5),w),e.grid(8,1,(S,z)=>A(S,Math.PI*.5,0,z*(s*.69-M+k)),w),e.detail(()=>{for(let S=g-1;S>0;S-=8)e.tube(p(b,S,M),p(b,S+.19,M),.44,ee,8,.44,!1)})}r&&e.detail(()=>{for(let b=0;b<6;b++){const g=C*(b+.21)/6,M=w=>h(g,c+w,s*.71);e.tube(M(.3),M(.98),.327,ee,8,.327,!1),e.tube(M(.93),M(1.08),.454,le,8)}const y=(b,g,M=0)=>{const w=s+1.36+M;return p(.918*b+.397*w,g,.918*w-.397*b)};for(const b of[-1,1])e.box(...y(.42*b,(J+c+1)/2),.085,c+1-J,.09,Re,u);for(let b=J;b<c+1;b+=.37)e.quad(y(-.42,b),y(.42,b),y(.42,b+.06),y(-.42,b+.06),Re);for(let b=J+3;b<c+1;b+=2.61){const g=(M,w)=>y(.49*Math.cos(M),w,.77*Math.sin(M));e.grid(8,1,(M,w)=>g(M*Math.PI,b+.067*w),Re);for(const M of[-1,1])e.beam(y(M*.42,b),y(M*.42,b,-1.59),.11,.089,ee)}for(const b of[-.34,0,.34])e.box(...y(b,(J+c+3)/2,b===0?.77:.56),.059,c-J-3,.062,Re,u)})}function zi(e,t,a,n,o){const l=o.x-n.x,i=o.z-n.z;if(Math.hypot(l,i)>86)return;for(let f=1;f<10;f++)if(!a(t,n.x+l*f/10,n.z+i*f/10,10))return;const s=(f,u)=>[n.x+l*f,u,n.z+i*f],c=Math.atan2(l,-i);e.beam(s(0,3),s(1,3),1.62,.49,ee),e.tube(s(0,3.84),s(1,3.84),.61,zn,8,.61,!1),e.tube(s(0,5.04),s(1,5.04),.39,lo,8,.39,!1);for(const f of[.25,.5,.75])e.beam(s(f,J),s(f,3),.49,.47,ee),e.box(...s(f,4.39),1.57,2.54,.31,le,c),e.box(...s(f,5.73),.97,.23,.57,gt,c),e.beam(s(f,.27),s(f+.059,2.82),.2,.24,ee)}function Ps(e,t,a,n){const o=a+.164;e.grid(16,1,(l,i)=>t(l,o,(i-.5)*.248),n,[4,0,5,1]);for(const l of[-1,1])e.grid(16,1,(i,r)=>t(i,o-.18*r,l*(.124+.028*r)),[9930360,68],[2,0,3,1])}function qi(e,t,a,n,o,l,i){const r=i*2.47,s=Math.PI*r/2,c=n-r,f=i>.4,u=f?12:8,p=(d,m,v)=>O(t,a+d,m,o*v);e.grid(u,f?5:3,(d,m)=>{const v=d*C,x=m*Math.PI*.5,y=r+i*Math.sin(v);return p(i*Math.cos(v),c+y*Math.cos(x),y*Math.sin(x))},l,[0,0,1,s]);const h=(d,m,v)=>p(m*Math.cos(d*C),v,r+m*Math.sin(d*C));e.grid(u,1,(d,m)=>h(d,i,c+(J-c)*m),l,[0,s,1,s+c-J]),f&&e.detail(()=>Ps(e,(d,m,v)=>h(d,m,c-.306+v),i,l))}const Io=[13062969,68,1.19],Pi=[5602714,68,1.14],Ti=[10857133,68];function Di(e,t,a,n,o,l){const i=n*(t.half+7.31),r=(c,f,u)=>O(t.at(c),i+n*f,u),s=o>4||l>=8;for(let c=0;c<=l;c++){const f=a+c*11,u=t.at(f),p=t.at(f+11),h=(v,x,y=0)=>O(u,i+n*v,x,y),d=o-.62,m=(v,x,y,b)=>{const g=i+n*v,M=y>.4;c<l&&e.grid(M?12:8,1,(w,k)=>{const A=g+y*Math.cos(w*C),S=x+y*Math.sin(w*C),z=O(u,A,S),q=O(p,A,S);return[z[0]+(q[0]-z[0])*k,z[1]+(q[1]-z[1])*k,z[2]+(q[2]-z[2])*k]},b,[0,0,1,11]),(!c||c===l)&&qi(e,u,g,x,c?-1:1,b,y),M&&e.detail(()=>{c%3===0||c===l?Ps(e,(w,k,A)=>O(u,g+k*Math.cos(w*C),x+k*Math.sin(w*C),A),y,b):e.tube(h(v,x,-.077),h(v,x,.077),.491,le,12,.491,!1)})};for(const v of[-1,1])e.box(...h(1.37*v,(J+d)/2),.28,d-J,.32,ee,u.yaw),e.beam(h(1.37*v,d-1.67),h(.08*v,d),.18,.21,ee);if(e.box(...h(.66,d+.53),.78,1.04,.34,le,u.yaw),m(-.66,o,.46,Pi),m(.66,o+1.04,.46,Io),s&&(m(-1.967,d-1.01,.291,Io),m(.244,d-2.02,.334,Ti),e.box(...h(-2.37,d-.78),.118,1.46,.163,ee,u.yaw),e.box(...h(-1.84,d-1.39),1.15,.173,.21,ee,u.yaw),e.box(...h(0,d-2.45),3.02,.232,.38,le,u.yaw)),e.box(...h(-.35,d),4.47,.33,.38,ee,u.yaw),e.box(...h(-2.36,d+.57),.086,1.26,.091,Re,u.yaw),c%2===1&&(e.box(...h(-2.36,d+1.57),.092,1.08,.095,ee,u.yaw),e.box(...h(-2.36,d+2.21),.44,.21,.71,gt,u.yaw)),c!==l){for(const v of[-2.42,-1.36])e.beam(h(v,d-.11),r(f+11,v,d-.11),.148,.248,le);e.quad(h(-2.42,d),h(-1.36,d),r(f+11,-1.36,d),r(f+11,-2.42,d),[6838594,67],[2,0,3,11]),e.beam(h(-1.37,d-3.24),r(f+11,-1.37,d-.21),.18,.18,ee);for(const v of[d+.57,d+1.16])e.quad(h(-2.36,v),r(f+11,-2.36,v),r(f+11,-2.36,v+.077),h(-2.36,v+.077),Re);e.quad(r(f+5.5,-2.36,d),r(f+5.5,-2.36,d+1.22),r(f+5.58,-2.36,d+1.22),r(f+5.58,-2.36,d),Re)}}}function Lo(e,t,a,n,o,l,i,r){const s=l-n,c=i-o,f=Math.hypot(s,c),u=(m,v,x)=>O(t,a*(n+s*v-c*m/f),o+c*v+s*m/f,x),p=(m,v,x,y,b,g,M)=>e.beam(u(m,x,v),u(m,y,v),b,g,M),h=[r?7047293:9591888,66],d=[r?5439378:16724501,2,1.72];for(const m of[-1,1]){const v=m*.46;e.quad(u(-.67,-.04,v),u(.67,-.04,v),u(.67,1.04,v),u(-.67,1.04,v),h,[-1,-1,1,1]),p(.62*m,0,-.022,1.022,1.22,.126,ee)}p(.715,0,.409,.591,.93,.139,le),p(.832,0,.418,.582,.84,.135,d)}function Ri(e,t,a,n,o){const l=t.at(a),i=n%2===0,r=t.half+2.85,s=t.half-.46,c=(f,u,p=0)=>O(l,f,u,p);e.box(...c(0,14.11),.64,1.39,1.26,ee,l.yaw),e.grid(18,1,(f,u)=>c((2*u-1)*s,11.09+.438*Math.cos(f*C),.438*Math.sin(f*C)),rt,[-76,-s,-75,s]);for(const f of[-1,1]){const u=(p,h,d=0)=>c(p*f,h,d);e.box(...u(r,(J+.82)/2),1.93,.82-J,2.12,ee,l.yaw),e.box(...u(r,.81),2.11,.24,2.21,rt,l.yaw),Lo(e,l,f,r,.73,s,11.98,i),Lo(e,l,f,s,11.98,0,14.24,i),e.beam(u(s+.56,9.34),u(s-2.71,12.55),.82,.38,ee),e.beam(u(s+.49,9.37,.47),u(s-2.74,12.52,.47),.19,.136,rt),e.beam(u(3.98,11.11),u(.38,13.82),.43,.27,ee);for(const p of[-.69,.69])e.quad(u(r-.756,.96,p),u(r+.623,.96,p),u(r+.241,2.31,p),u(r-1.16,2.31,p),[15967792,8]);for(const p of[2.24,6.6])e.tube(u(p-.12,11.09),u(p+.12,11.09),.535,le,12,.535,!1),e.box(...u(p,11.95,-.36),.16,1.72,.17,ee,l.yaw);if(n>0){const p=t.at(a-o),h=d=>O(p,f*d,12.08);e.tube(u(4.63,12.08),h(4.63),.344,f<0?lo:zn,10),e.tube(u(5.61,12.08),h(5.61),.21,ee,8)}if(e.box(...u(5.09,11.65),1.75,.22,.47,ee,l.yaw),n===0&&f<0){const p=r-.79;e.box(...u(p,3.43,.77),1.03,1.38,.41,le,l.yaw),e.box(...u(p,3.43,.99),.94,1.27,.078,rt,l.yaw),e.box(...u(p-.21,3.2,1.05),.37,.28,.051,[15047481,8],l.yaw),e.box(...u(p+.35,3.41,1.06),.057,.33,.06,le,l.yaw),e.tube(u(p+.29,2.91,.83),u(p+.82,.89,.83),.081,ee,8,.081,!1)}}}function Ci(e,t,a){const n=t.at(a),o=(i,r,s=0)=>O(n,i,r,s),l=t.half+3.62;for(const i of[-1,1]){const r=(c,f)=>o(c,f,i*1.23);e.box(...r(0,9.79),2*l+1,.28,.39,le,n.yaw),e.box(...r(0,11.07),2*l+1,.26,.34,ee,n.yaw);for(let c=0;c<20;c++){const f=l*(c/10-1),u=c%2===0;e.beam(r(f,u?9.8:11.1),r(f+l/10,u?11.1:9.8),.167,.169,ee)}for(const c of[12.28,12.94])e.box(...r(0,c),l*2+.16,.081,.082,Re,n.yaw);for(let c=-4;c<=4;c++)e.box(...r(c*l/4,12),.087,1.91,.079,Re,n.yaw);const s=i*l;e.box(...o(s,(J+10)/2),.83,10-J,2.12,ee,n.yaw),e.beam(o(s,6.4),o(s-i*2.93,9.92),1.09,.47,le),e.tube(o(-l,11.65,.51*i),o(l,11.65,.51*i),.418,i<0?zn:rt,10);for(let c=-3;c<=3;c+=2){const f=c*3.17;e.tube(o(f-.12,11.65,.51*i),o(f+.12,11.65,.51*i),.504,le,10,.504,!1),e.box(...r(f,9.6),1.07,.127,.37,fo,n.yaw)}}}function Ii(e,t,a,n){const o=t.yaw+a*Math.PI*.5,l=(c,f,u)=>O(t,-a*u,f,a*c),i=(c,f,u,p,h,d,m)=>e.box(...l(c,f,u),p,h,d,m,o),r=7.2;i(0,(r+J)/2,0,16,r-J,6.4,le),i(0,r,0,16.4,.34,6.84,ee),It(e,l(-8,J,-3.24),l(8,J,-3.24),r),e.quad(l(-8,J,3.23),l(8,J,3.23),l(8,r,3.23),l(-8,r,3.23),[10656133,64],[-26,J,-10,r]);for(const c of[-1,1]){It(e,l(8.04*c,J,-3.2),l(8.04*c,J,3.2),r),i(7.84*c,(r+J)/2,3.28,.24,r-J,.23,ee),i(6.34*c,3.42,3.38,1.96,1.37,.36,le),i(6.34*c,3.42,3.57,1.64,1.17,.049,[9541533,6]),i(6.34*c,1.98,3.4,.073,1.74,.074,rt),i(5.72*c,r+.57,.2,2.59,1.12,1.83,ee),i(5.72*c,r+1.16,.2,2.72,.13,1.93,rt);for(let f=0;f<3;f++){const u=6.81*c+c*.27*f;i(u,5.11,3.44,.119,5.17,.124,f===0?zn:ee)}i(2.28*c,2.61,3.4,1.53,2.96,.27,le),i(2.28*c,3.2,3.57,.57,.88,.092,[16760435,2,.61]),i(2.28*c,2.28,3.57,1.22,.083,.118,rt);for(const f of[1.86,2.45])i(5.54*c,f,4.94,5.07,.088,.081,Re);for(let f=0;f<=3;f++)i((3.06+1.62*f)*c,1.81,4.94,.076,1.35,.076,Re)}i(0,4.39,3.49,1.68,.18,.66,le),i(0,4.29,3.63,1.41,.117,.46,gt),n.lamps.push(l(0,4.29,3.89)),i(0,5.86,3.31,12.98,1.48,.13,le);const s=Math.floor(t.x+t.z);e.quad(l(-6.38,5.21,3.39),l(6.38,5.21,3.39),l(6.38,6.51,3.39),l(-6.38,6.51,3.39),[9798770,1],[0,s,12,s+1]),i(0,1.1,4.15,16,.24,1.95,ee);for(let c=-3;c<=3;c++)e.beam(l(c*2.35,-.4,3.01),l(c*2.35,1.02,4.99),.15,.18,le)}function Li(e,t,a,n){const o=t.yaw+a*Math.PI*.5,l=(f,u,p=0)=>O(t,-a*p,u,a*f),i=(f,u,p,h,d,m,v)=>e.box(...l(f,u,p),h,d,m,v,o),r=Math.floor(t.x+t.z),s=13.8+Math.abs(r%5);It(e,l(-13,0,2.26),l(13,0,2.26),s,3),It(e,l(-13,J,2.26),l(13,J,2.26),0,2);for(const f of[-1,1]){It(e,l(f*13,0,2.26),l(f*13,0,-6.1),s,3);const u=f*(f>0?8.3:4.76),p=s+(f>0?9:19)+Math.abs(Math.floor(t.x*f)%13),h=f>0?2.97:2.12,d=(m,v,x)=>l(u+x*Math.sin(C*m),v,-2.91+x*Math.cos(C*m));e.grid(12,1,(m,v)=>d(m,p+(J-p)*v,h),[11973806,65],[0,0,48,p-J]),e.grid(12,1,(m,v)=>d(m,p+1.7*v,h*(1-.91*v)),rt),i(u,p+1.88,-2.91,.392,.5,.392,y0),n.beacons.push(l(u,p+1.88,-2.91));for(let m=p-.43;m>s;m-=14){e.grid(12,1,(v,x)=>d(v,m-.38+.38*x,h+.84),le);for(const v of[.61,1.21])e.grid(12,1,(x,y)=>d(x,m+v+.097*y,h+.83),Re);for(let v=0;v<8;v++){const x=(y,b)=>d(v/8+y,m+b,h+.84);e.quad(x(0,0),x(.006,0),x(.006,1.26),x(0,1.26),Re)}i(u,m-2.77,h-2.5,1.17,.254,.435,gt),n.lamps.push(l(u,m-2.77,h-2.28))}for(const m of[-1,1]){const v=(y,b)=>l(u+m*h*.71,y,b),x=p-(m>0?4.41:7.39);e.tube(v(0,1.78),v(x,1.78),.287,ee,6,.287,!1),e.tube(v(x,1.78),v(x,-2.8),.287,rt,6)}for(const m of[-13,-4.3,4.3,13])i(m,(s+J)/2,6.1*f,.36,s-J,.41,ee)}for(let f=0;f<4;f++){const u=s*f/3;i(0,u,0,27,.44,12.7,le);for(const p of[.77,1.43])i(0,u+p,6.28,26.4,.096,.087,Re);for(let p=-4;p<=4;p++){const h=p*3.23;e.quad(l(h,u,6.29),l(h+.09,u,6.29),l(h+.09,u+1.46,6.29),l(h,u+1.46,6.29),Re)}for(const p of[-1,1]){if(i(p*9.7,u-.37,6.38,1.27,.21,.32,gt),n.lamps.push(l(p*9.7,u-.37,6.56)),!f)continue;e.beam(l(p*13,u,6.02),l(p*4.3,u-s/3,6.02),.19,.25,ee);const h=u-1.64+p*.466;e.tube(l(-13,h,5.38),l(13,h,5.38),.32,p>0?rt:zn,6)}}const c=(f,u,p)=>l(f-3.31,s+2.24+u,3.37+p);e.grid(12,1,(f,u)=>c(10*u-5,1.61*Math.sin(f*C),1.61*Math.cos(f*C)),[12303806,68],[0,0,1,10]);for(const f of[-1,1])e.grid(12,3,(u,p)=>{const h=1.61*Math.cos(1.52*p);return c(f*(5+1.41*Math.sin(1.52*p)),h*Math.sin(C*u),h*Math.cos(C*u))},rt),i(-3.31+f*3.4,s+.63,3.37,.58,1.19,1.92,ee),i(-3.31+f*4.43,s+4.25,3.37,.84,.86,.8,le)}function Ts(e,t,a,n){const o=a.x-t.x,l=a.z-t.z,i=Math.hypot(o,l),r=Math.min(t.roof,a.roof)-2.35,s=(f,u,p=0)=>[t.x+o*f-l*p/i,u,t.z+l*f+o*p/i];e.tube(s(0,r),s(1,r),.71,rt,6,.71,!1),e.beam(s(0,r-1.08),s(1,r-1.08),2.85,.65,le);const c=Math.max(3,Math.round(i/21));for(let f=1;f<c;f++){const u=f/c,p=.41/i;e.quad(s(u-p,J),s(u+p,J),s(u+p,r-1),s(u-p,r-1),ee),e.quad(s(u,J,-.81),s(u,J,.81),s(u,r-1,.81),s(u,r-1,-.81),le);const h=f%2?1.18:-1.18;e.quad(s(u,r-.82,h-.12),s(u,r-.82,h+.12),s(u,r+1.45,h+.12),s(u,r+1.45,h-.12),ee),e.quad(s(u,r+1.38,h-.71),s(u,r+1.38,h+.71),s(u,r+1.87,h+.71),s(u,r+1.87,h-.71),gt),n.lamps.push(s(u,r+1.61,h))}}function ji(e,t,a,n,o){const l=be(793),i=[];for(let r=0;r<6;r++){const s=new xe,c=[];for(let f=0;f<54;f++){const u=t.mapX+(f%18-8.5)*78+(l()-.5)*37,p=t.mapZ+(Math.floor(f/18)+r*3-8.5)*72+(l()-.5)*37;if(!a(t,u,p,76)||n.some(y=>(y.x-u)**2+(y.z-p)**2<1444))continue;const h=4+l()*11,d=17+l()*19,m=(y,b,g=J)=>[u+y*d*.5,g,p+10.5*b];s.quad(m(-1,1,h),m(1,1,h),m(1,-1,h),m(-1,-1,h),le);const v={x:u,z:p,roof:h};if(c[f]=v,i.push(v),!a(t,u,p,164)){const y=c[f-18]??(f%18?c[f-1]:void 0);y&&a(t,(u+y.x)/2,(p+y.z)/2,51)&&Ts(s,v,y,o)}const x=l()>.37;for(const y of[-1,1])if(It(s,m(-1,y),m(1,y),h),It(s,m(y,-1),m(y,1),h),x||y===1){const b=h+6+l()**2*(x?33:19),g=x?Math.min(d*.212,2.23+l()*3.39):8.13,M=u+(x?y*d*.25:0),w=(A,S,z)=>[M+z*Math.cos(A),S,p+z*Math.sin(A)];s.grid(8,1,(A,S)=>w(C*A,b+(h-b)*S,g),[7763573,65],[0,0,48,b-h]),s.grid(8,1,(A,S)=>w(C*A,b-.53+S*.24,g+.14),Re);for(const A of[0,Math.PI/2,Math.PI,1.5*Math.PI]){const S=(z,q)=>w(A+z/g,b-3.2+q,g+.15);s.quad(S(-.61,0),S(.61,0),S(.61,.39),S(-.61,.39),gt)}const k=l()>.6?y0:gt;for(let A=0;A<8;A++){const S=C*A/8;s.tri(w(S,b,g),w(S+C/8,b,g),w(0,b+.61,0),ee)}for(const A of[0,Math.PI/2])s.quad(w(A,b+.51,-.33),w(A,b+.51,.33),w(A,b+1.21,.33),w(A,b+1.21,-.33),k)}}e.batch(s)}return i}function Fi(e,t,a,n){const{x:o,z:l,roof:i}=t,r=(f,u,p=J)=>[o+f,p,l+u];for(const f of[-1,1]){It(e,r(-13,f*7),r(13,f*7),i),It(e,r(f*13,-7),r(f*13,7),i),e.tube(r(-10,f*3.2,i+1.97),r(10,f*3.2,i+1.97),1.54,ee,8);for(const u of[-7,7]){e.box(...r(u,f*3.2,i+.48),1.1,.96,2.96,le),e.box(...r(u,f*6.6,i+.98),.19,2.23,.19,ee);const p=r(u,f*6.6,i+2.27);e.box(...p,.97,.41,.59,gt),n.lamps.push(p)}}e.box(o,i,l,26.8,.42,14.8,ee);const s=f=>(f.x-o)**2+(f.z-l)**2,c=a.reduce((f,u)=>s(f)<s(u)?f:u);s(c)<85**2&&Ts(e,t,c,n),a.push(t)}function Vi(e,t,a,n,o){const l={vents:[],lamps:[],beacons:[]},i=be(1612),r=new xe;r.quad([-1500,J,1500],[1500,J,1500],[1500,J,-1500],[-1500,J,-1500],[5265509,64]),e.batch(r);const s=[],c=[],f=Array.from({length:12},()=>new Do),u=x=>f[Math.floor(x/t.length*f.length)],p=(x,y,b=6)=>a(t,x.x,x.z,y+9)&&s.every(g=>(x.x-g.x)**2+(x.z-g.z)**2>(y+g.r+b)**2);for(const[x,y]of f.entries())for(let b=0;b<11;b++){const g=x*11+b,M=g/132*t.length;if(t.inTunnel(M)&&t.inTunnel(M-48)&&t.inTunnel(M+48))continue;const w=g%2===0?-1:1,k=t.at(M,w*(32+i()*29)),A=5.21+i()*5.12;if(!p(k,A))continue;s.push({x:k.x,z:k.z,r:A});const S=(g+x)%4,z=22+i()*33;S===1?Ai(y,k,w,A,z,l):Co(y,k,w,A,z,S===0,l);const q=c[g%2];q&&zi(y,t,a,k,q),c[g%2]=k}for(const[x,y,b,g,M=!0]of[[31,-31,9,41],[603,32,9,38],[701,-34,9.6,35],[721,30,8.4,29],[737,-44,5.4,19,!1],[846,-30,8,43],[1262,-31,8,31],[1460,31,8,46],[1567,-31.2,9.1,44],[1592,33,10,42],[2111,30,8,35],[2221,32,9,41],[2401,-31,8,33],[2783,-31,8,38],[2972,31,9,46],[3118,-31,8,42]]){const w=t.at(x,y);p(w,b,3.7)&&(s.push({x:w.x,z:w.z,r:b}),Co(u(x),w,Math.sign(y),b,g,M,l,M))}for(const[x,y]of[[2,-1],[631,-1],[699,1],[733,-1],[773,-1],[862,1],[1331,-1],[1497,1],[1531,-1],[2165,-1],[2292,1],[2376,1],[2763,1],[2905,1],[2986,-1],[3151,-1]]){const b=t.at(x,y*25.4);!a(t,b.x,b.z,10.7)||s.some(g=>(b.x-g.x)**2+(b.z-g.z)**2<(g.r+11.7)**2)||Ii(u(x),b,y,l)}const h=[];for(const[x,y]of[[643,1],[730,1],[770,-1],[803,1],[879,-1],[1375,1],[1451,-1],[1512,-1],[1556,1],[2110,-1],[2209,1],[2317,-1],[2764,1],[3018,-1],[3110,1]])for(const b of[58,76,94,112]){const g=t.at(x,y*b);if(p(g,17,4)){s.push({x:g.x,z:g.z,r:17}),h.push(g),Li(u(x),g,y,l);break}}const d=ji(e,t,a,h,l);for(const[x,y,b]of[[-5,-312,6],[47,-298,9],[54,-246,5],[148,-299,7],[207,-305,11],[262,-289,6],[15,-570,12],[56,-565,8],[119,-494,12],[205,-477,10],[273,-477,7]])!a(t,x,y,43)||d.some(g=>(x-g.x)**2+(y-g.z)**2<33**2)||s.every(g=>(x-g.x)**2+(y-g.z)**2>(g.r+16)**2)&&Fi(u(x+740),{x,z:y,roof:b},d,l);const m=n?Array.from({length:6},()=>new Do):f,v=x=>m[Math.floor(x/t.length*m.length)];for(const x of[817.5,1548.5,2377.5])Ci(v(x),t,x);for(const[x,y,b,g]of[[584,1,3.2,7],[676,-1,5.28,8],[772,-1,3.3,7],[1284,1,4.6,7],[1461,-1,3.7,10],[1511,1,3.3,6],[2108,-1,3.5,7],[2271,1,5.1,7],[2785,-1,4.2,7],[2964,1,3.5,7],[3111,-1,3.7,7]])Di(v(x),t,x,y,b,g);for(const[x,y,b]of ia){const g=v(x);for(let M=0;M<y;M++)Ri(g,t,x+b*M,M,b)}for(const x of f)x.finish(e,n?void 0:o);if(n)for(const x of m)x.count&&n(x.finish(e));return l}function Wi(e,t){const a=new xe,n=t.index===1?De:-58;if(t.index===1){const i=Mi(e.meshes,n,t.mapX,t.mapZ);e.world.water.uFoam.value=i.texture,e.world.water.uFoamBounds.value.copy(i.bounds)}const o=(i,r)=>[t.mapX+i,n,t.mapZ+r];a.quad(o(-2500,2500),o(2500,2500),o(2500,-2500),o(-2500,-2500),16777215);const l=a.mesh(eo(e.world,ki,e.world.water));return wi(l.material,t.index===1),e.world.road.add(l),l}function Ui(e,t,a,n){e.world.uniforms.uCurb.value??=zs();const o=ci(t,a),l=new Map(o.map(i=>[i.id,i]));for(let i=0;i<12;i++){const r=new xe;di(r,t,i);for(let s=i*8;s<(i+1)*8;s++){const c=l.get(s);if(!c)continue;if(hi(r,c),(s%7===4||s%13===7)&&s!==11){const u=c.width*.65,p=Math.min(c.y-u-7,t.at(s*t.length/96).y+(s===67?12:18)),h=O(c,0,p-c.y,c.width*.5+.38);Mt(r,...h,u,u*2,c.yaw,s%4===1?-4:-1,.84)}const f=s===18||s===52||s===66;if(f||s%3===0){const u=l.get(f?s+1:s-2);u&&ui(r,c,u)}}e.batch(r)}for(const i of gi(t,o,a))e.batch(i);for(const[i,r,s]of ra){const c=new xe;pi(c,t,i,r,s);const f=e.batch(c);n?.(f)}}function Ni(e,t){const a=e+.35*t,n=31+15*Math.sin(a*5)+10*Math.cos(a*9),o=7*Math.sin(a*21)+4*Math.cos(a*37)+3.3*Math.sin(a*77)+1.9*Math.cos(a*171),l=Math.sin(301*a)+.61*Math.sin(423*a);return n+o+l+t*21}function Ds(e){const t=C*(e+.5)/r0;return Math.sin(t*4+.7)+Math.sin(t*9)*.38}function Yn(e){return Ds(e)<-.61&&!ws.some(t=>t===e)}function Ei(e,t){const a=be(1194),n=r0,o=Array.from({length:n},(r,s)=>N0(t,s)),l=Ms,i=(r,s,c)=>{const f=o[r%n];return[t.mapX+f.x*(f.radius+s),c,t.mapZ+f.z*(f.radius+s)]};for(let r=0;r<n;r+=12){const s=new xe;for(let c=r;c<r+12;c++){const f=(c+1)%n,u=C*(c+.5)/n,p=i(c,0,l),h=i(f,0,l),d=Math.atan2(h[2]-p[2],h[0]-p[0]),m=Math.hypot(h[2]-p[2],h[0]-p[0]),v=(g,M)=>[(p[0]+h[0])*.5+g*Math.sin(u),l+M,(p[2]+h[2])*.5-g*Math.cos(u)];if(Yn(c)){const g=Yn((c+n-1)%n),M=Yn(f);s.grid(15,13,(w,k)=>{const A=(g?1:U(0,.8,w))*(M?1:U(0,.8,1-w)),S=C*(c+w)/n,z=Math.min(1,13*k),q=Math.max(0,(13*k-1)/12),P=S+.029*q+.004*Math.sin(17*q+31*S),T=Math.sin(S*47)+.52*Math.sin(S*151)+.33*Math.cos(S*291),R=23+8*Math.sin(S*24)+5*T,L=-5*(1-z)+218*q**1.5-A*R*(1-q),j=2.6*Math.cos(P*184)+1.44*Math.sin(P*397-15*q),N=(21+13*Math.cos(13*S)+5*T+j)*Math.sin(Math.PI*q),Y=D(-12,l,z)+A*(N+1.7*T*z*(1-q)),K=i(c,L,Y),G=i(f,L,Y);return[D(K[0],G[0],w),Y,D(K[2],G[2],w)]},[3486535,26])}else s.quad(i(c,-5,-12),i(f,-5,-12),h,p,4209230),s.quad(p,h,i(f,218,l),i(c,218,l),5260889);for(let g=0;g<2;g++)s.grid(11,4,(M,w)=>{const k=C*(c+M)/n,A=o[c].radius*(1-M)+o[f].radius*M,S=k+(1-w)*(.034+.016*Math.sin(41*k+g)),z=Ni(S,g),q=Math.sin(73*S)+.47*Math.sin(157*S),P=A+(g?282:188)+w*(107+19*Math.sin(17*k+g)+12*q),T=Math.max(6,z)*w+(8+6*q)*Math.sin(Math.PI*w);return[t.mapX+Math.sin(k)*P,l+T,t.mapZ-Math.cos(k)*P]},[g?4798800:2106158,25]);const x=Ds(c),y=ws.some(g=>g===c);if(Yn(c))continue;const b=y?(m-13)/2:m;for(const g of y?[-1,1]:[0]){const M=g*(m-b)*.5,w=v(1.7,.58);w[0]+=Math.cos(d)*M,w[2]+=Math.sin(d)*M,s.box(...w,b,1.25,2.8,9666710,d);for(let k=-1;k<=1;k++){const A=k*b*.37;s.box(w[0]+A*Math.cos(d),w[1]+.93,w[2]+A*Math.sin(d),.61,.63,.67,he(16759404,1.68))}}for(let g=0;g<3;g++){if(a()<.17||y&&g===0)continue;const M=C*(Math.min(o[c].radius,o[f].radius)+g*60)/n,w=Math.min(M-4,(11+12*a())*(g===0?1.43:1)),k=U(.51,1.2,x),A=g===0?4+a()*8:9+(7+26*k)*(.48+.52*a())*g,S=v([36,114,176][g]+a()*4,-.1);if(!g){const z=be(3947+117*c);s.box(S[0],S[1]+A*.5,S[2],w,A,w*.87,[5325130,3618892,6313042][c%3],u),s.box(S[0],S[1]+A,S[2],w+.86,.62,w*.9,2697264,u);const q=(T,R)=>[S[0]+Math.cos(u)*T-Math.sin(u)*(w*.435+.11),S[1]+R,S[2]+Math.sin(u)*T+Math.cos(u)*(w*.435+.11)],P=Math.floor(w/4.11);for(let T=0;T<P;T++){const R=w*((T+.5)/P-.5),I=z()>.66?he(16758634,.64+.65*z()):1581102;s.quad(q(R-1.38,A-2.12),q(R+1.38,A-2.12),q(R+1.38,A-1.37),q(R-1.38,A-1.37),I)}if(A>6.2){const T=w*(z()-.5)*.57;s.quad(q(T-1.89,0),q(T+1.89,0),q(T+1.89,3.18),q(T-1.89,3.18),3221560),s.box(...q(T,3.44),1.24,.29,.61,he(16760439,1.42),u)}z()>.59&&(s.box(S[0],S[1]+A+1.31,S[2],2.43,2.44,3.83,4670284,u),s.box(S[0],S[1]+A+3.43,S[2],.83,2.52,.84,2565164,u));continue}rn(s,...S,w,A,w*.86,u,[6637146,4735067,3160151][g],37*c+g,g===2?1:0)}}e.batch(s)}}const Gi=[.044,.425,.736],Ge=[5463400,15],Te=1712426,dn=[9673628,15],Ft=20,B0=Ft+8,Xn=[-12.43,0,12.43];function Rs(e,t){return e.index===0&&Gi.some(a=>Math.abs(e.delta(t,a*e.length))<.01)}function Bi(e,t,a,n){const o=t.at(a),l=o.yaw+(n?.19:-.139),i=n?11.18:10.66,r={...o,rx:Math.cos(l),rz:Math.sin(l)},s=(u,p,h=0)=>O(r,u,p+i,h),c=(u,p,h,d,m,v,x)=>e.box(...s(u,p,h),d,m,v,x,l),f=n?2.96:2.56;c(0,-.29,0,72,.58,2*f,2436146);for(const u of[-1,1]){const p=u*B0,h=u*(t.half+4.17),d=u*f;c(h,-(i+2.75)/2,0,2.27,i-2.75,3.46,6645868),c(h,-2.27,0,3.26,.91,2*f+.23,5789788),c(h,-i+.53,0,2.62,.78,3.79,4211530);for(const x of[-1,1])e.beam(s(h,-4.04,x*1.06),s(h,-2.48,x*(f-.31)),1.96,.85,5264474),c(h,-1.69,x*(f-.21),2.15,.27,.66,Te),c(h+x,-i/2-1.1,1.764,.097,i-2.74,.111,Ge);c(p,5.39,0,16,.57,f*2.21,2370357);for(const x of[-1,1]){c(p,2.55,x*f,16,5.1,.38,2106928);const y=(g,M)=>s(p+g,M,x*(f+.25)),b=Math.round(a)+u*x;e.quad(y(-7.89,.84),y(7.89,.84),y(7.89,4.91),y(-7.89,4.91),[2569283,1],[b,1,b+8,2]),c(p,.79,x*(f+.24),15.9,.19,.28,Ge),c(p,.38,x*(f+.21),15.9,.33,.06,[5464175,6]),c(p,5.05,x*(f+.26),15.9,.07,.14,[16764817,2,.74]),c(u*Ft,2.51,x*f,.28,5.13,.57,Ge)}c(u*(Ft+1.3),2.55,0,.08,5.13,f*2,593172),c(0,.11,u*.84,42,.22,.12,Te),c(0,.22,u*.84,42,.04,.17,dn),c(0,-1.04,d-u*.15,72,1.12,.21,Te),c(0,-1.59,d-u*.15,72,.12,.55,Ge),c(0,-.06,d,72,.22,.38,Ge),c(0,1.12,d,40,.075,.08,Ge),c(0,.69,d,40,.048,.05,Ge);for(const x of[-1.27,-1.39]){const y=d+.137*u;e.tube(s(-Ft,x,y),s(Ft,x,y),.046,Te,6,.046,!1)}for(let x=-6;x<6;x++){const y=x*Ft/6,b=(x+1)*Ft/6,g=(M,w)=>s(M,w,d+.015*u);e.quad(g(y,-1.56),g(b,-1.56),g(b,-.1),g(y,-.1),[16777215,24,1.14],St.girder),c(y,.56,d,.094,1.15,.088,Ge),c(y,-.85,d+.048*u,.093,1.49,.14,3159099),c(y,-1.33,d+.146*u,.074,.294,.117,Ge),c((y+b)/2,-.19,d+.14*u,b-y-.14,.086,.14,[1963007,2,1.32])}const m=u*11.32;c(m,3.64,-f+.26,.13,7.28,.17,dn),e.beam(s(m,7.05,-f+.27),s(m,6.08,.51),.095,.091,Ge),e.beam(s(m,5.59,-f+.27),s(m,5.31,.29),.081,.086,Ge),c(m,5.65,0,.093,1.17,.097,Te);const v=x=>s(x*m,5.62+.61*x*x);for(let x=0;x<4;x++)e.beam(v(x/4),v((x+1)/4),.046,.043,Ge),x>0&&e.beam(v(x/4),s(x*m/4,5.03),.028,.028,Te);e.beam(v(1),s(u*Ft,5.81),.05,.05,Ge),e.beam(s(m,7.21,-f+.27),s(u*Ft,6.91,-f+.27),.043,.044,Te)}c(0,5.03,0,40,.043,.041,Te),c(0,7.21,-f+.27,22.64,.04,.04,Te);for(let u=-6;u<=6;u++){const p=u*2.86;c(p,-1.02,0,.13,.93,2*f-.31,Te),c(p,-1.52,0,.27,.11,2*f-.31,Ge),u%3===0&&(c(p,-1.69,.81,2.16,.22,.68,Te),c(p,-1.82,.81,1.84,.08,.52,[16772306,2,1.87]))}return{origin:s(0,0),yaw:l}}function _i(e,t,a,n){const o=Math.sign(t),l=(s,c,f)=>[t+s,c,f],i=(s,c,f,u,p,h,d)=>e.box(...l(s,c,f),u,p,h,d),r=[16716629,2,.68];i(0,.78,0,10.88,.53,2.34,Te),i(-.13*o,2.44,0,11.97-.26*Math.abs(o),2.84,2.87,dn),i(0,3.92,0,11.61,.19,2.25,Ge);for(const s of[-1,1]){const c=(u,p,h,d,m,v,x)=>{const y=(g,M)=>l(u+g*d,p+m*M,h*s);let b;if(x!==void 0){const[g,M,w,k]=St.carriage[x],A=(w-g)*Math.min(a===1?.83:1,d/(m*2)),S=u<0?g:w-A;b=a===2==s<0?[S,M,S+A,k]:[S+A,M,S,k]}e.quad(y(-.5,-.5),y(.5,-.5),y(.5,.5),y(-.5,.5),v,b)},f=(u,p,h)=>l(u,p,s*h);e.quad(f(-5.81,3.81,1.45),f(5.81,3.81,1.45),f(5.73,4.03,1.07),f(-5.73,4.03,1.07),11713988),c(0,1.29,1.45,11.61,.34,[7238519,6]),c(0,3.73,1.45,11.61,.081,Ge),c(0,3.58,1.45,11.61,.047,11977411);for(const u of[-1,1]){const p=u*3.41;c(p,2.39,1.45,1.52,2.66,Te),c(p,2.39,1.46,1.41,2.57,[9608105,15]),c(p,2.74,1.47,.97,1.09,Te),c(p,2.74,1.48,.89,.93,[16765612,24,.88],a%2),c(p,2.41,1.49,.131,2.53,Te);for(const h of[1.34,5.01]){const d=h<2?2.43:1.31;u===o&&h>2?(c(u*5.12,2.78,1.45,1.37,1.47,725270),c(u*5.17,2.77,1.46,1.14,1.25,[2109500,15]),c(u*5.49,2.74,1.47,.067,1.24,Te)):(c(u*h,2.7,1.45,d,1.21,Te),c(u*h,2.7,1.46,d-.13,1.07,[16772570,24,1.16],(a+ +(u>0))%2),d>2&&c(u*h,2.7,1.47,.045,1.1,Te))}for(const h of[3.18,4.86]){const d=(m,v,x)=>l(u*h+Math.cos(m)*v,.62+Math.sin(m)*v,s*x);e.grid(8,1,(m,v)=>d(m*Math.PI*2,.38,.71+v*.48),Te);for(let m=0;m<8;m++){const v=m*Math.PI/4;e.tri(d(0,0,1.19),d(v,.38,1.19),d(v+Math.PI/4,.38,1.19),2436409),e.tri(d(0,0,1.25),d(v,.174,1.195),d(v+Math.PI/4,.174,1.195),dn)}}i(u*4.01,.72,1.21*s,2.31,.21,.12,5330266)}c(0,1.82,1.51,11.65,.183,r),i(3.27*s,4.17,0,2.84,.31,1.48,[5725806,6])}if(o<1&&i(6.2,2.36,0,.49,2.73,2.55,[2105898,6]),o){const s=(c,f,u)=>l(o*c,f,u);i(o*5.91,1.55,0,.41,1.02,2.62,dn),i(o*6.12,1.82,0,.049,.18,2.66,r),i(o*5.98,3.57,0,.074,.113,.81,[16755799,2,1.42]),e.quad(s(6.11,2.04,1.27),s(6.11,2.04,-1.27),s(5.92,3.66,-1.27),s(5.92,3.66,1.27),Te),e.quad(s(5.92,3.66,1.27),s(5.92,3.66,-1.27),s(5.73,4.03,-1.07),s(5.73,4.03,1.07),8950166);for(const c of[-1,1]){const f=(p,h,d)=>s(p,h,d*c);e.quad(f(6.14,2.17,.04),f(6.14,2.17,1.18),f(5.98,3.39,1.18),f(5.98,3.39,.04),[1582381,15]),e.quad(f(5.71,2.04,1.43),f(6.11,2.04,1.27),f(5.92,3.66,1.27),f(5.71,3.82,1.43),Te),e.tri(f(5.71,3.82,1.43),f(5.92,3.66,1.27),f(5.73,4.03,1.07),8950166),e.quad(f(5.71,1.04,1.43),f(6.11,1.04,1.3),f(6.11,2.04,1.3),f(5.71,2.04,1.43),dn);const u=o===n?[16764548,2,2.8]:[16720942,2,1.6];i(o*6.15,1.59,c*1.06,.077,.19,.42,u),e.quad(f(5.72,1.46,1.47),f(6.16,1.46,1.3),f(6.16,1.69,1.3),f(5.72,1.69,1.47),u)}}else{for(const s of[-1,1]){const c=l(-.62,4.6,s*.46);e.beam(l(.52,4.03,s*.46),c,.08,.08,Te),e.beam(c,l(.39,4.95,s*.46),.064,.065,Te)}i(.39,4.97,0,.13,.083,1.63,Ge)}}function Oi(e,t){const a=new xe,n=[];for(const[r,s]of Xn.entries())n.push(a.indexCount),_i(a,s,r,t);n.push(a.indexCount);const o=e<200?3.2:0,l={x:0,start:0,count:0};return{batch:a,pose:r=>{const s=t*(yn(r+o+4,8)-4)*11;let c=0,f=Xn.length;for(;c<f&&s+Xn[c]<-B0;)c++;for(;f>c&&s+Xn[f-1]>B0;)f--;return l.x=s,l.start=n[c],l.count=n[f]-n[c],l}}}class Hi{constructor(t,a,n){if(this.city=t,this.track=a,this.attach=n,a.index===1)for(const[o,l]of[[38,1],[150,-1],[245,1],[a.length*.542,1],[a.length*.923,-1]])this.stand(o,l);if(a.index===3)for(const[o,l]of[.014,.06,.145,.246,.486,.754,.872].entries())this.drone(a.length*l,o%2?1:-1)}actors=[];actor(t,a,n,o){const l=this.city.batch(t);return l.visible=!1,this.actors.push({at:a,mesh:l,pose:n,range:o}),l}hide(){for(const t of this.actors)t.mesh.visible=!1}update(t,a,n){const o=n?132:255;for(const l of this.actors)l.mesh.visible=Math.abs(this.track.delta(t,l.at))<(l.range??o),l.mesh.visible&&l.pose(l.mesh,a,n)}train(t,a,n,o){const{batch:l,pose:i}=Oi(t,o),r=Math.cos(n),s=Math.sin(n),c=this.actor(l,t,(f,u)=>{const{x:p,start:h,count:d}=i(u);f.visible=d>0,f.geometry.setDrawRange(h,d),f.position.set(a[0]+r*p,a[1],a[2]+s*p)});return c.rotation.y=-n,c}stand(t,a){const n=be(Math.round(t)*17),o=[14109e3,15514953,3584986,7234252,15000559,13921601,4934231,5275772],l=new xe,i=a===1?4813703:11098186,r=this.track;for(let h=-2;h<=2;h++){const d=t+h*5.04,m=r.at(d),v=(g,M,w=0)=>{const k=r.at(d+w,a*(r.half+g));return[k.x,k.y+M,k.z]},x=(g,M,w=2.52)=>[v(g,M,-w),v(g,M,w)];l.beam(...x(4.1,.36),5.4,.63,nt),l.beam(...x(4.36,1.02),1.52,.8,ie),l.beam(...x(5.91,1.4),1.58,1.46,nt),l.beam(v(6.47,.15),v(6.47,4.88),.17,.18,ie),l.beam(v(6.47,4.85),v(3.3,5.24),.13,.13,ie),l.beam(v(6.47,3.77),v(5.11,5.02),.095,.101,ie),l.beam(...x(6.47,3.15),.078,.077,ie),l.quad(...x(3.19,5.24),v(6.91,4.8,2.52),v(6.91,4.8,-2.52),h%2?i:14537143),l.beam(...x(3.19,5.16),.14,.22,i),l.beam(...x(3.19,5.02),.098,.051,he(16766362,1.3)),l.beam(...x(3.45,2.22),.083,.074,ie),l.beam(...x(3.45,2.31),.046,.036,he(8060927,1.22)),l.beam(v(3.47,.62),v(3.47,2.31),.13,.15,nt);const y=h===0?16:Math.abs(h)===1?12:17,b=4.74*(1-a*(r.half+3.3)*m.curvature);Mt(l,...v(3.28,1.52),b,1.1,m.yaw+a*Math.PI*.5,y,.91),h%2===0&&(l.beam(v(4.45,De-1-m.y),v(4.45,.07),.83,1.01,ie),l.beam(v(4.45,-2.04),v(1.61,.06),.31,.34,ie),l.beam(v(4.45,-2.04),v(6.48,.06),.31,.34,ie),l.beam(v(4.45,De-m.y),v(4.45,De+1.07-m.y),1.28,1.52,14255939))}const s=this.city.batch(l);this.attach?.(s);const c=new xe;let f=0;for(let h=0;h<2;h++){h&&(f=c.count);for(let d=-11;d<=11;d++){const m=c.count,v=r.half+4.36+1.55*h,x=r.at(t+d+.27*h+n()*.13,a*v),y=x.yaw+a*(1.02+n()*.77),b=1.42+h*.71,g=(S,z,q=0)=>ct(x.x,x.y+b,x.z,y,S,z,q),M=1.5+n()*.32,w=o[Math.floor(n()*o.length)],k=[12088666,15580566,10249545,13734009][Math.floor(n()*4)],A=[2104615,7752006,5848116,3352370][Math.floor(n()*4)];c.tube(g(0,M*.46),g(0,M*.81),.171,[w,34],6,.23),n()<.4&&c.tube(g(0,M*.66),g(0,M*.71),.218,[15658735,34],6,.221,!1),c.tube(g(0,M*.81),g(0,M*.97),.109,[k,34],7,.143,!1),c.tube(g(0,M*.94,-.024),g(0,M+.024,-.024),.16,[A,34],7,.091),n()<.27&&c.box(...g(0,M*.905,.121),.211,.043,.04,[Oe,34],y),n()<.29&&c.box(...g(0,M-.046,.1),.28,.046,.28,[w,34],y);for(const S of[-1,1]){const z=n()>.47,q=S*(.12+n()*.24),P=M+(z?.015+n()*.2:-.55),T=g(q,P,.32),R=g(S*.317,M-(z?.12:.58),.121);c.beam(g(S*.159,M*.766),R,.146,.129,[w,34]),c.beam(R,T,.105,.102,[k,34]),z&&n()<.57&&c.beam(T,g(q+S*(n()-.5)*.51,P+.41,.37),.065,.065,[n()<.5?4848383:16764742,36,1.77]),c.beam(g(S*.102,M*.5),g(S*.148,-.028),.151,.162,[Oe,34])}c.setUVFrom(m,n()*C,x.y+b)}}const u=this.actor(c,t,(h,d,m)=>h.geometry.setDrawRange(0,m?p:1/0),535);this.attach?.(u);const p=u.geometry.getIndex().array.indexOf(f)}drone(t,a){const n=new xe;n.box(0,0,0,.86,.37,1.11,15198965),n.box(0,.15,0,.91,.19,.88,Oe),n.box(0,.258,0,.57,.036,.71,he(4063222)),n.tube([0,-.19,0],[0,-.47,0],.21,ie,8,.32),n.tube([0,-.47,-.21],[0,-.47,.36],.288,Oe,12),n.ring([0,-.47,.37],.235,.185,he(4713215,1.68),16),n.ring([0,-.47,.38],.145,.11,4346489,16),n.box(0,.031,.563,.69,.087,.055,he(6941439,1.86)),n.box(.045,-.408,.392,.052,.046,.01,he(10601196,.91));for(const i of[-1,1]){n.beam([i*.22,0,-.14],[i*.57,-.77,-.11],.085,.085,ie),n.box(i*.57,-.75,0,.083,.086,.97,Oe);for(const r of[-1,1]){const s=i*1.075,c=r*.79;n.beam([i*.27,.012,r*.25],[s,.25,c],.143,.18,13686750),n.tube([s,.15,c],[s,.42,c],.136,nt,8),n.tube([s,.11,c],[s,.22,c],.149,he(r===1?16724314:2686929,2.1),8);const f=.586;n.quad([s-f,.44,c-f],[s+f,.44,c-f],[s+f,.44,c+f],[s-f,.44,c+f],[Oe,11])}}const o=new Le;this.actor(n,t,(i,r)=>{const s=r*.93+t*.07,c=Math.sin(s),f=t+17*c,u=this.track.at(f),p=a*(this.track.half+4.8);i.position.set(u.rx*p,10.3+.45*Math.sin(s*2),u.rz*p),i.rotation.set(.25,-u.yaw-a*.48,.087*c,"YXZ");const h=l1(this.track,this.city.world.uniforms.uDreamRoad.value,f);h&&(F0(o,u),i.position.applyAxisAngle(o,-h),i.rotateOnWorldAxis(o,-h)),i.position.x+=u.x,i.position.y+=u.y,i.position.z+=u.z}).scale.setScalar(.72)}}function $i(e,t,a,n,o,l,i){const r=be(i),s=n!==0&&n!==4&&n!==5,c=(m,v,x,y,b,g,M=1,w=0)=>{const k=(A,S)=>t(m+y*A*.5,S,x+w*A);e.quad(k(-1,v),k(1,v),k(1,v+b),k(-1,v+b),[s?16772042:13819889,56,M],g)},f=(m,v)=>{const x=ut.plants[Math.floor(r()*2)];c(m,.11,.79,v*.58,v,x,1.04,-.153),c(m-.04,.11,.9,v*.37,v*.87,x,.89,.184)},u=m=>{const v=1.53+r()*.34;c(m,.1,.53,v*.486,v,ut.staff[Math.floor(r()*3)],.98)},p=(m,v,x)=>{c(m,.11,1.162,v,x-.11,ut.oak,.93);for(const b of[-1,1]){const g=(M,w)=>t(m+b*v/2,M,w);e.quad(g(.11,.61),g(.11,1.16),g(x,1.16),g(x,.61),4991769)}const y=(b,g)=>t(m+b*v*.5,x,g);e.quad(y(-1,.61),y(1,.61),y(1,1.18),y(-1,1.18),[10972489,15]),ot(e,...t(m,x,1.184),v+.061,.059,a,he(12354897,.68))},h=(m,v,x)=>{const y=Math.max(1,Math.floor(v/(.28+r()*.09))),b=v/y,g=Math.floor(r()*ut.covers.length);for(let M=0;M<y;M++){const w=m+(M+.5-y/2)*b,k=x+.28+r()*.116,A=Math.min(b*.44,(k-x)*.331),S=.104+r()*.094,z=(q,P)=>t(w+q*A,x+(k-x)*P,1.105-S*P);e.quad(z(-1,0),z(1,0),z(1,1),z(-1,1),[16770247,56,.96+r()*.31],ut.covers[(g+M*3)%ut.covers.length])}},d=m=>{const v=2.71+r()*.74,x=v+.208;ot(e,...t(m,(x+4.18)*.5,.94),.023,4.18-x,a,Oe),e.tube(t(m,x,.94),t(m,v+.036,.94),.051,[9265986,15],8,.229,!1),e.tube(t(m,v+.036,.94),t(m,v-.056,.94),.224,he(16768679,1.73),7,.106,!1)};return(m,v)=>{const x=(m+i)%5,y=v+(r()-.5)*o*.22;if(m===l){const b=r()<.5?-1:1;c(v+o*.27*b,1.65,1.457,.302,.34,ut.hours,1.03),(n===6||n===5||n===3)&&c(v+o*.28*b,1.32,1.467,.201,.268,ut.notices,.83);return}if((x===2||n===5&&x===0)&&u(y),n===6){if(x!==4&&d(y+r()*.27),x===1){f(y,1.71+r()*.59);return}const b=o*(.58+r()*.21),g=.89+r()*.206;p(y,b,g);const M=x===2?.66:.45,w=x===0?3:x===2?0:x===3?2:1,k=x%2?1:-1,A=y+k*(b/2-M*.56);c(A,g+.012,.97,M,M*.84,ut.stock[w],1.21,.065),h(y-k*M*.56,b-M*1.28,g+.018)}else n===3||n===7?(x%2&&f(y,1.34+r()*.71),x===0&&(p(y,o*.61,.96),c(y+.41,.961,.89,.49,.42,ut.stock[3],1.03))):n===1||n===2?((x===1||x===4)&&f(y,1.65+r()*.64),x===0&&d(y)):(n===0||n===5)&&(x===3&&f(y,1.91),x===2&&(p(y,o*.62,.94),c(y-.17,.95,.86,.68,.59,ut.stock[0],.86)))}}function Cs(e,t,a,n,o,l){const i=Math.cos(n),r=Math.sin(n),s=(e.half+2)**2,c=(e.half+o+l+6)**2;for(const f of e.nodes){const u=f.x-t,p=f.z-a;if(u*u+p*p>c)continue;const h=Math.max(0,Math.abs(i*u+r*p)-o*.5-.32),d=-r*u+i*p,m=Math.max(0,-d-l*.5,d-l*.5-3.4);if(h*h+m*m<s)return!1}return!0}function Yi(e,t,a,n){const o=Math.floor(n/14);if(o>=Math.round(e.count/14))return;const l=be(3709+n*6517),i=e.at(t),r=12+l()*11,s=io.some(b=>Math.abs(e.delta(t,e.length*b))<23),c=(o*3+(a>0?4:0))%8,f=Math.abs(i.curvature)<.005||s&&i.curvature*a<0,u=c===5&&r<18&&f&&!e.inTunnel(t),p=s?9.94:6.55+l()*2.88,h=u?12.13:p,d=e.half+r*.5+h,m=14*e.step*(1-Math.max(0,i.curvature*a)*(d+r/2)),v=Math.min(15+l()*12,m-3.6);if(v<12)return;const x=O(i,a*d,-4),y=i.yaw+a*Math.PI*.5;if(Cs(e,x[0],x[2],y,v,r))return{center:x,yaw:y,width:v,depth:r,height:l()*74+24,seed:Math.floor(l()*45326),business:c,depot:u,ad:-1-(o+(a>0?2:0))%4,elevated:s}}function Xi(e,t,a,n){const o=t+7*e.step;if(e.inTunnel(o))return;const l=e.at(o),i=be(317+n),r=7+i()*4,s=e.half+39+r*.5,c=O(l,a*s,-.47),f=l.yaw+a*Math.PI*.5,u=a*(s+r/2),p=d=>{const m=e.at(o+d*7*e.step,u);return d*((m.x-c[0])*l.rz-(m.z-c[2])*l.rx)},h=2*Math.min(p(-1),p(1),17)-3;if(!(h<7||!Cs(e,c[0],c[2],f,h,r)))return{center:c,yaw:f,width:h,depth:r,height:10.5+3.45*Math.floor(i()*6)}}const Zi=[6845835,15],Wt=[3620436,15];function Is(e,t){const a=xs(e),n=Math.round(t);return a[0]+=n,a[2]+=n,a}function Ji(e,t,a,n,o,l,i=937+o*31){const r=jn(Sn[o][2]),s=o===6,c=s||o===1||o===2||o===3||o===7,f=c?16762240:12644351,u=(g,M,w,k,A,S,z)=>e.box(...t(g,M,w),k,A,S,z,a),p=(g,M,w,k,A,S)=>ot(e,...t(g,M,w),k,A,a,S),h=n/2,d=Math.max(3,Math.round(n/3.43)),m=(n-.8)/d,v=g=>(g-d/2)*m,x=Math.min(d-1,Math.floor(d*l)),y=v(x+.5),b=$i(e,t,a,o,m,x,i);u(0,.02,.77,n+.12,.16,2.13,ie),u(0,4.69,.69,n,1.03,1.73,1317149),ot(e,...t(0,2.14,.39),n-.42,4.11,a,[c?16774632:13820658,56,s?1.31:c?1.17:1.13],Is(o,n));for(const g of[-1,1])u(g*(h-.2),2.1,.73,.42,4.21,1.62,c?4930611:nt),p(g*(h-.2),2.85,1.56,.064,1.95,he(f,.89));for(let g=1;g<d;g++)u(v(g),2.14,1.37,.128,4.15,.23,Wt);for(let g=0;g<d;g++){const M=v(g+.5);if(o===4&&g%2===0&&g!==x){p(M,2.14,1.36,m,4.11,[5660794,6]),p(M,1.55,1.39,m,.22,[15710537,8]);continue}b(g,M),g!==x&&(p(M,3.12,1.47,m,.091,Wt),p(M,.24,1.47,m,.27,nt),p(M,2.22,1.46,.061,3.99,1909041),!s&&c&&(i+g)%2&&p(M,3.89,.89,m*.42,.057,he(f,1.33)))}u(y,2.86,1.39,m,.26,.27,Wt),p(y,2.9,1.54,m*.68,.051,he(f,1.35)),u(y,1.41,1.4,.093,2.66,.13,Wt);for(const g of[-1,1])u(y+g*.21,1.34,1.56,.051,.72,.093,Zi),p(y+g*m*.25,1.51,1.44,m*.42,.058,he(f,.59));ot(e,...t(0,4.68,1.59),5.07,.95,a,[16777215,13,1.09],xs(o,!0));for(const g of[-1,1]){const M=(n-5.07)/2-.56,w=g*(2.77+M/2);p(w,4.69,1.59,M,.91,[2435888,6])}if(u(0,5.22,1.11,n+.23,.21,2.38,Wt),p(0,5.22,2.32,n,.084,he(r,1.19)),o===3||o===7){const g=o===3?11220288:2647637;for(let w=0;w<d;w++){const k=v(w),A=v(w+1);e.quad(t(k,3.49,2.57),t(A,3.49,2.57),t(A,4.14,1.47),t(k,4.14,1.47),g),p((k+A)/2,3.39,2.57,m-.035,.23,g)}const M=(w,k,A)=>t(y-m*.69+w,k,A);for(const w of[-1,1])e.beam(M(.296*w,.09,2.69),M(.296*w,1.19,2.39),.048,.054,7488042),e.beam(M(.296*w,.09,2.02),M(.296*w,1.19,2.39),.048,.054,7488042);e.quad(M(-.31,.28,2.65),M(.31,.28,2.65),M(.31,1.19,2.41),M(-.31,1.19,2.41),[16772045,13,.92],ut.menu)}else u(y,4.04,1.94,m+.44,.15,1.13,Wt),p(y,4.04,2.52,m+.31,.057,he(f,1.17))}function Ki(e,t,a,n,o,l){const i=l/4,r=6.34,s=t(n,r+l/2,1.92);for(const f of[r-.18,r+l+.18])e.beam(t(n,f,-1.67),t(n,f,2+i/2),.23,.21,ie);Mt(e,...s,i,l,a,o,1.16);const c=ct(...s,a,0,0,-.34);ot(e,...c,i,l,a+Math.PI,[16777215,4],ro(o))}function Qi(e,t,a,n){for(const l of[8.26,10.35])e.beam(t(n,l,-1.67),t(n,l,2.41),.091,.123,ie);const o=t(n,9.3,2.53);e.box(...o,1.44,2.78,.236,Oe,a);for(const l of[-1,1]){const i=ct(...o,a,0,0,.129*l);ot(e,...i,1.31,2.61,a+(l<0?Math.PI:0),[16777215,24,1.21],St.books)}}function jo(e,t,a,n,o,l){const i=Math.min(6.93,n*.53),r=a*.5,s=(d,m,v,x,y,b,g)=>{const M=(w,k)=>t(l*(r+d),w,m-l*k);e.quad(M(v,-y/2),M(v,y/2),M(x,y/2),M(x,-y/2),b,g)};s(.236,-n*.5+.69,-.27,5.33,n+1.55,nt);const[c,f,u,p]=Is(o,i/.36),h=1.42-i/2;s(.25,h,.17,4.15,i,[16773595,56,1.08],[c,f,c+(u-c)*.36,p]),s(.27,h,3,3.1,i,Oe),s(.28,h,4.99,5.11,i+.13,he(jn(Sn[o][2]),.84));for(let d=0;d<=4;d++)s(.29,1.42-d*i/4,.17,4.2,.119,Wt)}function er(e,t,a,n,o,l,i){const r=Math.min(n,o)*.16,s=n*.5,c=o*.5,f=5.34,u=Math.round((l-f)/3.49),p=(y,b,g)=>t(y,b,g-c),h=(y,b,g,M,w,k,A)=>e.box(...p(y,b,g),M,w,k,A,a);h(0,2.37,0,n,5.94,o,1778473);const d=[];for(const[y,b,g]of[[1,1,1],[1,-1,0],[-1,-1,-1],[-1,1,-2]])for(let M=0;M<=2;M++){const w=(g-M*.5)*Math.PI/2;d.push([y*(s-r)+r*Math.cos(w),b*(c-r)+r*Math.sin(w)])}const m=p(0,l,0);let v=i%415;const x=i%293;for(const[y,[b,g]]of d.entries()){const[M,w]=d[(y+1)%d.length],k=Math.hypot(M-b,w-g),A=Math.max(1,Math.round(k/1.89)),S=(z,q,P=0)=>p(b+(M-b)*z-(w-g)*P/k,q,g+(w-g)*z+(M-b)*P/k);e.quad(S(0,f),S(1,f),S(1,l),S(0,l),[1320499,1],[v,x,v+A,x+u]),e.tri(m,S(0,l),S(1,l),1909805),e.quad(S(0,l),S(1,l),S(1,l+.74),S(0,l+.74),Wt);for(let z=0;z<A;z+=2){const q=z/A;e.quad(S(q,f),S(q,f,.148),S(q,l,.148),S(q,l),Wt)}v+=A}h(0,l+1.4,0,n*.53,2.8,o*.34,[3620938,6]);for(const y of[-1,1]){const b=s*.24*y;h(b,l+.63,c*.58,2.6,1.26,1.53,[5858156,6]);for(const g of[-.61,.61]){const M=(w,k=.54)=>p(b+g+Math.cos(w)*k,l+1.28,c*.58+Math.sin(w)*k);for(let w=0;w<8;w++)e.tri(M(0,0),M(w*Math.PI/4),M((w+1)*Math.PI/4),Oe)}h(s*y*.68,l+.88,0,.29,.32,.31,[16725806,9,2])}}function Ls(e,t,a,n,o){const l=Yi(t,a,n,o);if(!l)return;const{center:i,yaw:r,width:s,depth:c,height:f,seed:u,business:p,ad:h}=l,d=Xi(t,a,n,u);if(d){const{center:k,width:A,height:S,depth:z,yaw:q}=d;rn(e,...k,A,S,z,q,3289161,u+75,0);const P=(T,R,I)=>ct(...k,q,T,R,z/2+I);ot(e,...P(0,2.18,.11),A,4.36,q,ie),ot(e,...P(0,2.01,.17),5.33,3.94,q,[4539478,6]),ot(e,...P(0,3.99,.23),5.56,.18,q,he(o%3?8970239:16757620,1.21));for(const T of[-1,1])ot(e,...P(T*2.78,1.7,.18),.21,3.39,q,[16757575,8]);e.box(...P(0,4.38,.75),A,.23,1.68,nt,q)}const m=be(u),v=[1648435,1843761,1186855,2435379,1451565],x=v[Math.floor(m()*v.length)],y=(k,A,S)=>ct(...i,r,k,A+4.16,S+c*.5);if(!t.inTunnel(a)&&(p===1||p===2||p===6||l.elevated)?er(e,y,r,s,c,f-4.16,u):rn(e,...i,s,f,c,r,x,u,2),t.inTunnel(a)||(l.depot&&xi(e,t,a,n),Ji(e,y,r,s,p,.21+m()*.58,u),jo(e,y,s,c,p,n),(l.elevated||p===6||p===2)&&jo(e,y,s,c,p,-n),l.elevated))return;const b=r-n*Math.PI*.5,g=a>36&&a<95,M=t.delta(.425*t.length,a),w=M>0&&M<119;if(p===6&&!g?Qi(e,y,b,-n*(s/2-1.09)):(g&&p===2||w&&p===0||p!==6&&m()>.52)&&Ki(e,y,b,n*(s/2-.98),p,w?5.48:6.02+m()*3.67),!w){if(g&&p===2){for(const k of[6.61,21.53])e.beam(y(.55,k,-.1),y(.55,k,1.51),.46,.36,ie);Mt(e,...y(.55,14.21,1.78),8.26,16.52,r-n*.29,St.flash,1.14)}else if(g&&p===6||p!==6&&m()>.69){const k=!g&&m()<.31,A=Math.min((f-13)*.42,(k?c:s)*.59,10.4),S=(q,P)=>k?y(n*(s/2+P),q,-c/2):y(-n*s*.087,q,P),z=6.88+A;for(const q of[-1,1]){const P=z+q*(A-.44);e.beam(S(P,-.05),S(P,.57),.48,.39,ie)}Mt(e,...S(z,.79),A,A*2,k?b:r,h,.86)}}}const vn={offset:4.18,height:8.163},js=6.19;function Fs(e,t){const a=Math.round(3*t/e.length)*e.length/3;return Math.abs(t-a)<=1.56}function Vs(e,t,a,n=1/0){return!a&&t<0&&Math.abs(n)<2.5?!1:a?e%_t===0:e%Ln===(t>0?0:Ln/2)}function tr(e,t=1/0){const a=[[],[]];for(let n=0;n<e.count;n++){const o=n*e.step,l=e.inTunnel(o+e.step*.5);for(const i of[-1,1]){if(!Vs(n,i,l,o-t))continue;const r=l?vn.offset:e.half-i0,s=l?vn.height:Fs(e,o)?js:fs[e.index].height-.027,[c,f,u]=O(e.nodes[n],i*r,s);a[i<0?0:1].push({s:o,x:c,y:f,z:u,sign:l?-1:1,key:mn(n,i,l),power:1})}}return a}function Ws(e,t){let a=0,n=e.length;for(;a<n;){const o=a+n>>>1;e[o].s<=t?a=o+1:n=o}return a}function nr(e,t,a,n){for(let o=0;o<2;o++){const l=e[o],i=Ws(l,a),r=l[i-1]??l[l.length-1],s=l[i]??l[0],c=U(r.s-(i===0?t:0),s.s+(i===l.length?t:0),a);n[o*2].set(r.x,r.y,r.z,r.sign*(1-c)*r.power),n[o*2+1].set(s.x,s.y,s.z,s.sign*c*s.power)}}function Fo(e,t){const{length:a}=e,n=a>5e3?a/8:460,o=[0],l=[{s:0,source:0,cover:0}],i=f=>o.push(f)-1;let r=0,s=0;const c=f=>{const u=t?0:Math.max(0,Math.ceil((f-r)/n)-+(r===0)-+(f===a));let p=0;for(let h=0;h<u;h++){const d=r+(f-r)*(h+.5)/u;p=i(d),h===0&&r!==0&&l.push({s:r,source:p,cover:0}),l.push({s:d,source:p,cover:0})}!u&&r!==0&&l.push({s:r,source:0,cover:0}),f!==a&&l.push({s:f,source:p,cover:0})};for(const[f,u]of e.course.tunnels){c(f*a-14);const p=t&&s?s:i((f+u)*a*.5);s||=p,l.push({s:f*a+22,source:p,cover:1},{s:u*a-22,source:p,cover:1}),r=u*a+17}return c(a),l.push({s:a,source:0,cover:0}),{sources:o,stops:l}}class or{constructor(t,a,n=1/0){this.track=t,this.low=a,this.sign=n,this.lamps=tr(t,n),this.layout=Fo(t,a)}lamps;layout;setQuality(t){this.low!==t&&(this.low=t,this.layout=Fo(this.track,t))}mouth(t,a){const n=this.track,o=yn(t,n.length);let l=114;a.set(0,0,0,0);for(const i of n.course.tunnels)for(let r=0;r<2;r++){const s=i[r]*n.length,c=Math.abs(o-s);if(c>=l)continue;const f=n.node(s),u=r?f.rz:-f.rz,p=r?-f.rx:f.rx;a.set(u,p,-u*f.x-p*f.z,1-U(61,114,c)),l=c}}sample(t,a,n){const{length:o}=this.track,l=yn(t,o);nr(this.lamps,o,l,a);const{stops:i}=this.layout,r=Ws(i,l),s=i[r-1],c=i[r],f=U(s.s,c.s,l);return n.set(s.source,c.source,s.source===c.source?0:f,s.cover+(c.cover-s.cover)*f)}}const Vo=`attribute vec3 origin;
attribute vec4 params;
uniform float uWeatherTime;
uniform vec3 uLampColor;
uniform float uTheme;
uniform float uDanger;
uniform sampler2D uVoltage;
uniform vec3 uPrimary;
uniform vec3 uSecondary;
#ifdef DREAM_RIBBON
uniform mat3 uCityFrame;
uniform vec3 uCityShift;
#endif
varying vec2 vOffset;
varying vec4 vTint;
varying vec2 vSteam;
void main(){
  vOffset=position.xy;
  vec3 location=origin;
  vec2 extent;
  vec3 source=origin;
#ifdef DREAM_RIBBON
  if(params.x==0. || params.x>1.) source=uCityFrame*origin+uCityShift;
  else {
    source=twistRibbon(origin);
    location=source;
  }
#endif
  float distanceToEye=distance(cameraPosition,source);
  if(params.x==0.){
    float age=fract(params.y+uWeatherTime*params.z);
    float fold=age*age;
    float scale=.77+params.w*.57;
    // Buoyancy dominates at the lip. Farther up the crosswind spreads
    // the plume and carries it towards the leeward side of the chimneys.
    location+=vec3(27.*fold,age*(15.+scale*3.),-37.*fold);
    location.xz+=vec2(sin(params.w*13.+age*5.),cos(params.w*8.+age*4.))*age*2.94;
#ifdef DREAM_RIBBON
    location=uCityFrame*location+uCityShift;
#endif
    extent=vec2(1.18,1.)*(2.1+15.6*age)*scale;
    vec3 tint=mix(vec3(.814,.467,.357),vec3(.54,.626,.721),smoothstep(.0,.22,age));
    float density=smoothstep(.0,.064,age)*(1.-smoothstep(.34,1.,age));
    vTint=vec4(tint,.52*density*(1.-smoothstep(81.,314.,distanceToEye)));
    vSteam=vec2(age,params.w);
  } else if(params.x>1.) {
    bool beacon=params.x==3.;
    location=source;
    float fade=(1.-smoothstep(103.,296.,distanceToEye))*smoothstep(2.2,9.,distanceToEye);
    float radius=(beacon?1.23:1.94)+min(165.,distanceToEye)*.023;
    extent=vec2(1.,.89)*radius;
    vec3 hue=beacon?vec3(1.,.083,.035):vec3(1.,.531,.196);
    vTint=vec4(hue,fade*(beacon?.74:.37));
    vSteam=vec2(-1.);
  } else {
    bool tube=params.x<0.;
    vec3 color=tube?(uTheme==0.?uSecondary:uPrimary):uLampColor;
    float power=tube?.143:uTheme==0.?.44:uTheme==2.?.32:.137;
    float falloff=(1.-smoothstep(28.,176.,distanceToEye))*smoothstep(.6,4.2,distanceToEye);
    extent=vec2(tube?3.59:3.27,tube?1.67:3.25);
    if(uDanger>.5) {
      int key=int(params.y);
      float voltage=texelFetch(uVoltage,ivec2(key/4,0),0)[key%4];
      color=tube?vec3(.58,.8,1.):vec3(.49,.75,1.37);
      power=(tube?.22:.43)*voltage;
      falloff*=1.-smoothstep(43.,137.,distanceToEye);
    }
    vTint=vec4(color,power*falloff);
    vSteam=vec2(-1.);
  }
  vec4 eye=viewMatrix*vec4(location,1.);
  eye.xy+=position.xy*extent;
  if(params.x!=0.) eye.z+=params.x>1.?.36:.139;
  gl_Position=vTint.a>.001 ? projectionMatrix*eye : vec4(2.,2.,2.,1.);
}
`,sr=`uniform sampler2D uNoise;
varying vec2 vOffset;
varying vec4 vTint;
varying vec2 vSteam;
void main(){
  float radius=length(vOffset);
  if(radius>=1.) discard;
  float alpha=vTint.a;
  if(vSteam.x>=0.){
    vec2 uv=vOffset*.182+vSteam*vec2(.076,.86);
    vec2 fold=texture2D(uNoise,uv).rg-.5;
    float grain=texture2D(uNoise,uv*2.4+fold*.096).r;
    float body=length(vOffset+fold*.62);
    float cloud=(1.-smoothstep(.07,.96,body))*(.48+1.14*grain+fold.x);
    alpha*=cloud*(1.-smoothstep(.64,1.,radius));
    gl_FragColor=vec4(vTint.rgb*alpha,alpha);
  } else {
    float halo=.54*exp(-radius*radius*9.)+.74*exp(-radius*12.);
    halo+=.65*exp(-abs(vOffset.y)*26.)*(1.-smoothstep(.03,.64,abs(vOffset.x)));
    gl_FragColor=vec4(vTint.rgb*(alpha*halo),0.);
  }
}
`;function ar(e,t,a,n){const o=[],l=[];for(const c of t.lamps)for(const f of c)o.push(f.x,f.y-.07,f.z),l.push(f.sign,f.key,0,0);const i=be(841);for(const c of a?.vents??[]){const f=.073+i()*.044,u=i();for(let p=0;p<9;p++)o.push(...c),l.push(0,u+p/9,f,i())}for(const c of a?.lamps??[])o.push(...c),l.push(2,0,0,0);for(const c of a?.beacons??[])o.push(...c),l.push(3,0,0,0);const r=new Q1;if(r.setAttribute("position",new ea([-1,-1,0,1,-1,0,1,1,0,-1,1,0],3)),r.setIndex([0,1,2,0,2,3]),r.setAttribute("origin",new $n(new Float32Array(o),3)),r.setAttribute("params",new $n(new Float32Array(l),4)),r.instanceCount=o.length/3,n){const c=new $n(new Float32Array(4*r.instanceCount),4),f=new $n(new Float32Array(4*r.instanceCount),4);let u=0;for(const p of t.lamps)for(const{x:h,z:d,s:m}of p){const v=t.track.node(m),x=(h-v.x)*v.rx+(d-v.z)*v.rz;c.setXYZW(u,v.rx,v.rz,m,x),f.setXYZW(u,j0(2,m,n),j0(3,m,n),v.y,Math.sin(v.pitch)),u++}r.setAttribute("aRibbon",c),r.setAttribute("aTurns",f)}const s=new pt(r,new wt({uniforms:e.uniforms,defines:n?{DREAM_RIBBON:1}:{},vertexShader:n?Ho+`
`+Vo:Vo,fragmentShader:sr,transparent:!0,depthWrite:!1,premultipliedAlpha:!0}));return s.frustumCulled=!1,e.fx.add(s),s}const kt=[5857912,15],mt=1119524,ir=[12906239,2,1.69],f0=[3997607,20,1.69],st=[12239558,64],xt=[6379088,64],Ue=[3946806,64],_0=[16720916,2,1.54],rr=[16775134,2,1.51];function cr(e,t){for(const n of[-1,1]){const o=n*.91;e.box(...O(t,0,8.63,o),5.54,.154,.24,xt,t.yaw),e.box(...O(t,0,8.51,o),.47,.226,.39,st,t.yaw);const l=i=>O(t,n*.094,8.502,i);e.tube(l(-1.08),l(1.08),.053,Ue,6,.053,!1);for(const i of[-2.35,-.93,.93,2.35])e.tube(O(t,i,7.98,o),O(t,i,8.57,o),.043,st,6,.043,!1),e.box(...O(t,i,7.97,o),.18,.16,.18,st,t.yaw),e.box(...O(t,i,8.52,o),.152,.098,.151,Ue,t.yaw)}for(const n of[-1.64,1.64]){const o=(r,s,c)=>O(t,n+s,7.51+c,r),l=(r,s,c)=>o(r,s*Math.cos(c),s*Math.sin(c)),i=(r,s,c,f,u)=>e.grid(24,1,(p,h)=>l(r+(s-r)*h,c+(f-c)*h,p*C),u,[0,r,1,s]);i(-1.36,1.36,.816,.816,[13224388,68]);for(const r of[-1,1]){i(r*.82,r*1.02,.836,.836,xt),i(r*.86,r*.98,.839,.839,st),i(r*1.34,r*1.58,.839,.868,[12040637,68]),e.grid(24,1,(c,f)=>l(r*(1.58+.04*f),.868-.127*f,c*C),[12566455,68],[2,0,3,1]),i(r*1.62,r*1.04,.741,.741,Ue),i(r*1.04,r*1.04,.743,.14,592396),e.box(...o(r*.91,0,.64),1.56,.17,.25,xt,t.yaw),e.tube(o(1.02*r,0,0),o(1.64*r,0,0),.172,st,12);for(let c=0;c<5;c++){const f=C*c/5+(n>0?.55:0);e.quad(l(r*1.49,.158,f),l(r*1.32,.158,f+.77),l(r*1.25,.734,f+.93),l(r*1.48,.734,f+.37),[13882572,64,1.27])}for(let c=0;c<6;c++){const f=c*C/6;e.quad(l(r*1.649,.114,f-.136),l(r*1.649,.146,f-.136),l(r*1.649,.146,f+.136),l(r*1.649,.114,f+.136),Ue)}const s=(c,f)=>o(1.572*r,c*.746,f*.746);e.quad(s(-1,-1),s(1,-1),s(1,1),s(-1,1),[16777215,67],[-1,-1,1,1])}}}function lr(e,t,a){const o=(l,i=0,r=0)=>O(t,a+r,7.82+i,l);e.tube(o(-2.42),o(2.42),.57,kt,12,.57,!1);for(const l of[-1,1]){e.tube(o(l*2.08),o(l*2.34),.614,1909042,12,.614,!1),e.tube(o(l*1.91),o(l*2.09),.579,[16756795,2,.84],12,.579,!1),e.tube(o(l*2.11),o(l*2.26),.568,mt,12),e.tube(o(l*2.29),o(l*2.43),.146,6714507,8),e.box(...o(l*1.47,.65),.43,.52,.27,kt,t.yaw);for(let i=0;i<8;i++){const r=(c,f)=>o(2.33*l,f*Math.sin(c),f*Math.cos(c)),s=C*i/8;e.quad(r(s,.119),r(s+.21,.119),r(s+.53,.55),r(s+.43,.55),4540761)}}}function fr(e,t,a,n,o){const l=(f,u,p)=>O(t,a*(n-p),u,f),i=(f,u,p,h,d,m,v=.08)=>e.box(...l(f,u,p),v,d,h,m,t.yaw);if(i(0,1.63,.08,2.23,2.99,o?Ue:mt),i(0,3.42,.132,1.31,.53,1066292),i(0,3.72,.219,1.46,.068,f0),e.quad(l(-.59,3.22,.184),l(.59,3.22,.184),l(.59,3.64,.184),l(-.59,3.64,.184),[16777215,22]),!o){i(0,1.56,.15,1.9,2.81,[3494997,15]),i(0,1.53,.207,1.76,.086,kt),i(0,2.28,.207,1.16,.72,mt),i(0,2.28,.25,1.076,.62,4817797),i(1.76,1.97,.135,.82,1.35,11150374),i(1.76,2.08,.202,.62,.83,4331555),i(1.76,2.72,.156,.78,.09,[16729379,2,1.68]),i(1.42,1.79,.235,.069,.25,kt);return}const r=(f,u,p,h,d,m,v)=>{const x=(y,b)=>l(f+p*y,u+h*b,d);e.quad(x(-.5,-.5),x(.5,-.5),x(.5,.5),x(-.5,.5),[m,69],[v,0,v+1,1])},s=(f,u,p,h,d,m)=>e.tube(l(f,u,h),l(f,p,h),d,m,6,d,!1);i(0,1.56,.15,1.9,2.81,Ue),r(0,1.56,1.9,2.81,.193,11253174,2),i(0,2.25,.224,.502,.856,st),r(0,2.25,.431,.787,.267,5647896,0),i(-.57,2.839,.246,.494,.11,Ue),i(-.38,2.922,.315,.532,.047,st),i(0,1.516,.31,1.62,.073,st);for(const f of[-1,1]){i(.794*f,1.518,.262,.093,.202,xt,.145),s(1.215*f,.14,3.94,.078,.047,Ue);for(const u of[1.08,2.49,3.55])i(1.215*f,u,.097,.134,.045,st)}for(const f of[.45,1.72,2.67])s(-.969,f-.099,f+.099,.193,.048,st);s(-1.577,1.69,3.94,.089,.034,kt),i(-1.577,2.12,.167,.419,.664,xt,.204),i(-1.577,2.257,.282,.284,.172,mt,.04),i(-1.491,1.941,.289,.069,.067,f0,.043),i(-1.647,1.941,.287,.068,.068,Ue,.041);const c=[12264475,64,1.38];i(1.984,1.956,.169,1.32,1.37,c,.282),r(1.984,1.956,1.32,1.37,.313,14888483,4);for(const f of[1.47,1.963,2.47])i(2.615,f,.341,.064,.14,st);i(1.446,1.935,.339,.062,.193,st),e.grid(28,1,(f,u)=>{const p=C*f,h=.037+.327*u;return l(2.04+h*Math.cos(p),1.891+h*Math.sin(p),.362+.05*u)},[14863539,69],[6,0,7,1]),s(1.581,1.49,2.219,.371,.058,st),e.tube(l(1.559,2.219,.371),l(1.882,2.219,.371),.067,c,7);for(const f of[1.63,2.078])s(1.581,f,f+.046,.371,.079,xt);e.grid(12,1,(f,u)=>l(1.592+(.065+.02*u)*Math.cos(f*C),2.217+(.065+.02*u)*Math.sin(f*C),.465),c),s(1.957,3.07,3.94,.109,.04,Ue),s(1.957,2.822,3.055,.214,.1,[16738099,2,2.4]),i(1.957,3.079,.153,.254,.103,Ue,.34);for(const f of[2.838,2.954,3.022])s(1.957,f,f+.013,.214,.113,xt);for(const f of[-1,1])i(1.957+.067*f,2.93,.312,.013,.229,xt,.016)}function Wo(e,t,a,n){for(const o of[-1,1]){const l=(r,s,c=.48)=>O(t,o*(a-c),s,n*r),i=(r,s,c,f,u,p,h)=>e.box(...l(r,s,c),f,u,p,h,t.yaw);i(-1.14,2.82,.44,.31,1.04,.82,Ue),i(-1.14,2.82,.617,.079,.97,.74,[9206632,64]),i(-1.32,2.56,.67,.056,.21,.27,[15182897,8]),i(-.86,2.83,.682,.063,.22,.053,kt);for(const r of[-2.37,-3.82])i(r,3.94,.31,.54,.56,.089,xt);for(const r of[-1,0,1]){const s=.31+.112*r,c=-1.45,f=3.63,u=(p,h,d=0,m=0)=>{const v=s+.045*Math.cos(C*p);return l(c+d+v*Math.sin(h),f+m+v*Math.cos(h),.51+.045*Math.sin(C*p))};e.grid(6,1,(p,h)=>l(-3.81-.62*h,f+s+.045*Math.cos(C*p),.51+.045*Math.sin(C*p)-.61*h),Ue),e.grid(6,1,(p,h)=>u(p,0,-2.36*h),Ue),e.grid(6,3,(p,h)=>u(p,Math.PI*.5*h),Ue),e.grid(6,1,(p,h)=>u(p,Math.PI*.5,0,-.34*h),Ue),e.tube(l(c+s,2.35),l(c+s,.14),.045,Ue,6,.045,!1)}}}function Uo(e,t,a,n,o){const l=t.nodes[a%t.count],i=t.half+1.53,r=(d,m,v)=>O(l,d*n,m,v*n),s=(d,m,v,x,y,b,g)=>e.box(...r(d,m,v),x,y,b,g,l.yaw),c=t.index===2,f=c?[8879216,64]:[6910338,15],u=[o,2,1.44];s(0,9.44,0,(i+1.41)*2,1.72,3.37,f),s(0,10.39,0,(i+1.65)*2,.24,3.69,mt),s(0,8.56,1.68,(i-3.16)*2,.14,.22,u),s(0,9.33,1.74,7.11,1.57,.27,mt);const p=t.index===2?14:t.index===3?18:19,h=t.course.id==="aurora";e.quad(r(-3.45,8.66,1.91),r(3.45,8.66,1.91),r(3.45,10,1.91),r(-3.45,10,1.91),[16777215,h?24:4,1.11],h?Vn(a<t.count/2?"ridge":"valley"):ro(p));for(const d of[-1,1]){s(d*(i+.49),4.27,0,1.64,8.91,3.35,f),s(d*(i+.43),3.46,1.74,.62,6.91,.22,mt),s(d*(i+.43),3.41,1.87,.22,6.8,.11,u),s(d*(i+.39),.84,1.83,1.91,1.85,1.17,kt),e.beam(r(d*(i+.45),5.42,0),r(d*(i-3.28),9.19,0),3.28,1.14,f);for(const m of[1.64,-1.64])e.tri(r(d*i,5.59,m),r(d*i,8.77,m),r(d*(i-3.04),8.77,m),f);if(e.beam(r(d*(i-.32),5.42,1.69),r(d*(i-3.38),8.57,1.69),.19,.165,u),s(d*(i-.32),3.04,1.69,.152,4.82,.19,u),c){s(d*(i+.4),1.53,1.945,1.58,.95,.16,[15182897,8]);const m=(v,x)=>r(d*(i-.391),x,v);e.quad(m(-1.665,0),m(1.665,0),m(1.665,5.42),m(-1.665,5.42),[10392194,64],[-37.665,0,-34.335,5.42]),s(d*(i-.417),2.78,0,.091,2.62,.23,_0);for(const v of[-1.03,1.03])e.beam(r(d*(i-.56),5.32,v),r(d*(i-3.56),8.32,v),.55,.14,Ue),e.beam(r(d*(i-1.21),5.87,v),r(d*(i-2.99),7.65,v),.27,.095,_0)}for(let m=0;m<5;m++){const v=d*(4.66+m*1.37);e.beam(r(v,9.08,1.702),r(v+.57*d,9.97,1.702),.129,.42,2698041)}for(const m of[.225,.652]){const v=t.half*m*d;s(v,8.11,.96,.18,1.44,.17,kt),s(v,7.26,.96,1.61,1.25,.38,mt),s(v,7.26,.745,1.42,1.09,.053,kt);for(const x of[7.04,7.22,7.4])s(v,x,.698,.98,.057,.076,mt);s(v,6.83,.698,.69,.091,.064,[16761716,2,1.33]),s(v,7.24,1.17,.113,.73,.042,f0);for(const x of[-1,1])e.beam(r(v,6.88,1.17),r(v+x*.36,7.24,1.17),.061,.137,f0)}}}function hr(e,t,a,n,o,l=!1){const i=t.nodes[a],r=t.nodes[(a+1)%t.count],s=t.half+1.53,c=t.index===2,f=c?xt:kt,u=a%_t,p=t.index===0?o:n,h=12*a/_t,d=(x,y,b,g,M,w=!1)=>{const k=c&&!w&&x<0?h+36:h;e.quad(O(i,x,y),O(r,x,y),O(r,b,g),O(i,b,g),M,[k,w?x:y,k+12/_t,w?b:g])};if(!t.inTunnel((a-.5)*t.step)){const x=e.count;Uo(e,t,a,1,p),l&&xn(e,x,mn(a+_t-1,1,!0))}if(!t.inTunnel((a+1.5)*t.step)){const x=e.count;Uo(e,t,a+1,-1,p),l&&xn(e,x,mn(a,-1,!0))}const m=c?_0:[p,2,1.29],v=c?12961476:t.index===3?11249343:8749726;d(-s+3.29,8.76,s-3.29,8.76,[6448504,19],!0);for(const x of[-1,1]){d(x*(s-.87),.15,x*s,.15,5329514),d(x*s,-.29,x*s,5.46,[v,18]),d(x*s,5.46,x*(s-1.14),7.06,[v,18]),d(x*(s-1.14),7.06,x*(s-3.29),8.76,[7567237,18]),d(x*(s-.092),4.86,x*(s-.092),5.17,c?Ue:kt);const y=e.count;d(x*(s-.05),4.68,x*(s-.05),4.745,[o,2,c?1.03:1.18]),d(x*(s-3.42),8.58,x*(s-3.99),8.58,mt),(c?u===2:u!==0)&&d(x*(s-3.57),8.548,x*(s-3.84),8.548,c?rr:ir);for(const b of[1.66,3.35])d(x*b,8.63,x*(b+.32),8.63,f);if(u===0){const b=(g,M,w=0)=>O(i,x*g,M,w);e.box(...b(s-.16,2.74),.52,5.55,.48,f,i.yaw),e.box(...b(s-.44,3.08),.091,4.81,.157,m,i.yaw),e.beam(b(s-.2,5.32),b(s-1.38,6.99),.479,.37,f),e.beam(b(s-1.38,6.99),b(s-3.36,8.48),.48,.37,f),e.beam(b(s-.445,5.42),b(s-1.56,6.83),.17,.14,m),e.beam(b(s-1.56,6.83),b(s-3.49,8.31),.17,.14,m),e.box(...b((s-3.27)*.5,8.47),s-3.27,.274,.53,f,i.yaw),e.box(...b(vn.offset,vn.height+.093),4.81,.146,.337,mt,i.yaw),e.box(...b(vn.offset,vn.height),4.56,.054,.21,m,i.yaw)}l&&xn(e,y,mn(a,x,!0))}}function ur(e,t,a,n=!1){const o=t.nodes[a],l=t.index===2;l&&!t.inTunnel((a-.5)*t.step)&&Wo(e,o,t.half+1.53,1),l&&!t.inTunnel((a+1.5)*t.step)&&Wo(e,t.nodes[(a+1)%t.count],t.half+1.53,-1);for(const i of[-1,1]){if(l){const s=t.nodes[(a+1)%t.count],c=t.half+1.53,f=(p,h)=>O(p,i*(c-.89-.199*Math.sin((h+.25)*Math.PI)),6.59+.199*Math.cos((h+.25)*Math.PI));e.grid(5,1,(p,h)=>{const d=f(o,p),m=f(s,p);return[d[0]+(m[0]-d[0])*h,d[1]+(m[1]-d[1])*h,d[2]+(m[2]-d[2])*h]},st);const u=(p,h,d)=>O(o,i*(c-p),h,d);e.quad(u(.12,4.61,-.066),u(.12,4.61,.066),u(.12,5.26,.066),u(.12,5.26,-.066),xt)}if(a%(_t*6)!==(i===1?2:17))continue;const r=e.count;fr(e,o,i,t.half+1.53,l),n&&xn(e,r,mn(a,i,!0))}if(a%(_t*8)===12){const i=Math.abs(t.delta(a*t.step,Math.round(3*a/t.count)*t.length/3))<9;if(!i&&l)cr(e,o);else if(!i)for(const r of[-1,1]){const s=e.count;lr(e,o,r*2.72),n&&xn(e,s,mn(a,r,!0))}}}function pr(e,t,a,n,o){const l=(r,s,c,f,u,p,h)=>e.box(...ct(t.x,a,t.z,t.yaw,r,s,c),f,u,p,h,t.yaw),i=n/2+.1;l(0,0,0,n+.34,.38,n+.34,[3619669,15]);for(const r of[-1,1]){l(0,.21,r*i,n+.36,.19,.16,o),l(r*i,.21,0,.16,.19,n+.04,o);const s=r*n*.15;l(-.17*n,.82,s,n*.33,1.32,n*.23,[2106940,6]);for(let c=-2;c<=2;c++)l((-.17+c*.062)*n,1.52,s,.18,.1,n*.21,5792895)}l(n*.27,.5,0,.7,.65,n*.74,2436162),l(n*.27,1,n*.34,.34,.45,.34,[16720962,9,2])}class dr{constructor(t,a){this.city=t,this.track=a,this.layout=n1(a),this.sign=a.pads[this.layout.signPad].s;const{uniforms:n,vertexShader:o,fragmentShader:l,side:i}=t.material;this.ribbon=new wt({uniforms:n,vertexShader:o,fragmentShader:l,side:i,defines:{CITY:1,DREAM_RIBBON:1}}),this.bindRibbon=f1(a)}layout;sign;ground;water;supports;blocks=[];skyline=new Qn;tangent=new Le;ribbon;bindRibbon;suspended;trackside=t=>{t&&(this.bindRibbon(t.geometry),t.material=this.ribbon)};spansGap(t){return this.layout.gaps.some(a=>t+this.track.step>=a.start-2&&t<=a.end+2)}removableDeck(t){this.supports=t,this.trackside(t)}backdrop(t,a){this.water=a,this.skyline.add(...t.filter(n=>n.material!==this.ribbon)),this.city.world.city.add(this.skyline)}bindRoad(){const t=this.city.world,a=n=>{!(n instanceof pt)||!(n.material instanceof wt)||n===this.water||n.material===this.ribbon||n.material===this.city.material||n.material.vertexShader===this.ribbon.vertexShader&&(this.bindRibbon(n.geometry),n.material.defines.DREAM_RIBBON=1,n.material.needsUpdate=!0)};t.road.traverse(a),t.city.traverse(a)}street(t,a,n,o){const l=new xe;Ls(l,this.track,t,a,n);for(let r=o;r<Math.min(o+14,this.track.count);r++)this.track.inTunnel((r+.5)*this.track.step)||(ca(l,this.track,r,a),qs(l,this.track,r,a));const i=this.city.batch(l);i&&(i.geometry.computeBoundingBox(),this.block(t,i,i.geometry.boundingBox.max.y))}crossing(t,a,n){const o=new Qn;o.add(this.city.batch(a)),n&&o.add(n),this.city.world.city.add(o),this.block(t,o,0)}block(t,a,n){const o=this.track.at(t);this.blocks.push({at:t,mesh:a,height:n,bridge:a instanceof Qn,centre:new Le(o.x,o.y,o.z),axis:F0(new Le,o)})}buildSkyline(){const t=this.city.meshes.length;this.city.skyline(0,0,243,-24,11309,160),this.skyline.add(...this.city.meshes.slice(t)),this.city.world.city.add(this.skyline);const a=be(6271),n=new xe;for(let o=this.layout.ceiling.end+20;o<this.layout.descent.start+100;o+=39){const l=this.track.at(o,33*a()-16.5),i=42+a()*76,r=18+a()*19,s=14+a()*13,c=he(a()<.5?3203071:11238143,1.4);rn(n,l.x,-i-r,l.z,s,i,s,l.yaw,2438757,Math.floor(a()*60001),0),pr(n,l,-r,s,c);for(const f of[-1,1]){const u=this.track.at(o,f*(33+a()*13)),p=14+a()*9,h=2+a()*8;rn(n,u.x,-i-h,u.z,p,i,p,u.yaw,2173264,Math.floor(a()*60001),1)}}this.suspended=this.city.batch(n),this.suspended&&(this.suspended.scale.y=-1,this.suspended.visible=!1)}pose(t,a,n,o,l,i=!1){const r=this.track,s=r.at(a),c=h1(t,a,n,this.layout),f=this.city.world,u=f.uniforms;if(u1(u.uCityFrame.value,u.uGravity.value,s,c),u.uSceneSun.value.copy(u.uSun.value).applyMatrix3(u.uCityFrame.value),u.uDreamRoad.value.set(n?0:t,a,j0(t,a,this.layout),r.length),u.uDreamRoof.value=+(t===3&&!n),this.supports&&(this.supports.visible=t!==3),this.skyline.quaternion.setFromAxisAngle(F0(this.tangent,s),c),r.index!==0){const v=!i&&(t===3||t===2&&!n);f.setBackdrop(v?this.skyline:void 0,this.water),this.skyline.visible=!l;const x=(r.index===3?26:38)*U(0,1,1-Math.cos(c)),y=u.uCityShift.value;y.set(-s.x,-s.y-x,-s.z).applyMatrix3(u.uCityFrame.value),y.x+=s.x,y.y+=s.y,y.z+=s.z,this.skyline.position.copy(y);return}this.ground&&(this.ground.visible=!l&&t<2);const p=!!u.uDreamRoof.value&&a>this.layout.ceiling.start-40&&a<this.layout.descent.end+140;this.suspended&&(this.suspended.visible=p);const h=Math.sin(c),d=Math.max(0,-Math.cos(c)),m=h*h;this.skyline.visible=!l&&!(o&&p&&r.inTunnel(a)),this.skyline.position.set((r.mapX-s.x)*.16,-78*m-242*d,(r.mapZ-s.z)*.16).applyQuaternion(this.skyline.quaternion),this.skyline.position.x+=s.x,this.skyline.position.z+=s.z;for(const v of this.blocks){const{mesh:x,centre:y,axis:b,at:g,height:M}=v;if(x.visible=i||!l&&Math.abs(r.delta(a,g))<(o?285:465),!x.visible)continue;x.quaternion.setFromAxisAngle(b,c);const w=v.bridge?-16*m:(31+.12*M)*m+(M+17)*d;x.position.copy(y).negate(),x.position.y-=w,x.position.applyQuaternion(x.quaternion).add(y)}}dispose(){this.city.world.setBackdrop();for(const t of this.blocks)t.bridge&&t.mesh.removeFromParent();this.skyline.removeFromParent(),this.ribbon.dispose()}}const vr=[625,1120,756,940,1150],gr=[[],[16,8,9,17],[14,10,17,12],[18,9,13,23],[17,13,9,12]];function Us(e,t,a,n,o){const l=t.yaw+n*.67,i=O(t,n*(a.half+3.24),0),r=(s,c,f)=>ct(...i,l,s,c,f);e.box(...O(t,n*(a.half+2.11),-.38),3.13,.52,1.64,ie,t.yaw),e.box(...r(0,1.83,-.36),.43,4.48,.44,ie,l),e.box(...r(0,3.69,-.41),4.14,.19,.21,nt,l);for(const s of[-1,1])e.beam(r(0,2.42,-.38),r(1.83*s,3.67,-.38),.16,.17,ie);Mt(e,...r(0,4.13,0),4.96,2.48,l,o,1.04)}const Ns=[[360,"start",-1],[1e3,1,-1],[2e3,2,-1],[2510,"climb",-1],[3e3,3,1],[3210,"descent",1],[5e3,5,-1],[6e3,6,-1],[6190,"climb",-1],[7e3,7,1],[7320,"climb",1],[7900,"descent",1],[8850,"descent",1],[9e3,9,1],[1e4,10,-1],[11e3,11,1]];function mr(e,t){for(const[a,n,o]of Ns){const l=t.at(a);if(t.inTunnel(a)){const i=O(l,t.half-.32,4.48),r=l.yaw+.42;for(const s of[-.55,.55])e.beam(ct(...i,r,-1.28,s,-.28),O(l,t.half+1.32,4.48+s),.12,.12,ie);Mt(e,...i,3.36,1.68,r,Vn(n))}else Us(e,l,t,o,Vn(n))}}function D0(e,t,a,n,o,l){const i=t.at(a),r=t.half,s=7.08,c=(u,p,h,d,m,v,x)=>e.box(...O(i,u,p,h),d,m,v,x,i.yaw),f=n===0;for(const u of[-1,1]){const p=(r+.59)*u;c(p,s*.5,0,.266,s,.92,ie),c(p,.69,0,1.04,1.53,1.38,nt),c(p,1.514,0,.97,.128,1.26,ie);for(const h of[-1,1]){c(p,s*.5,h*.479,.777,s,.079,ie),c(p,3.86,h*.551,.356,4.17,.088,Oe);for(let d=0;d<6;d++)c(p,2.18+d*.661,h*.61,.159,.568,.051,he(o,h>0?1.46:.83));for(const d of[-.328,.328])c(p+d,1.608,h*.359,.111,.118,.111,ie)}e.beam(O(i,p,4.48),O(i,p-u*3.34,s),.537,.418,nt),e.beam(O(i,p,4.18,.356),O(i,p-u*3.67,s,.356),.155,.13,he(o,1.37)),c((r-2.28)*u,s,0,5.22,1.44,.772,Oe);for(let h=0;h<9;h++)e.beam(O(i,(r-1.4-h*.49)*u,s+.53,.44),O(i,(r-1.9-h*.49)*u,s-.57,.44),.108,.179,he(o,1.11))}c(0,s,0,r*2.21,1.365,.677,nt),c(0,s+.776,0,r*2.22,.213,1.036,ie),c(0,s+.777,.52,r*2.15,.068,.057,he(15466495,1.54)),c(0,s-.718,0,r*2.165,.114,.921,ie),c(0,s-.73,.467,r*2.125,.052,.061,he(o,1.84)),c(0,s+.26,-.51,r*2.05,.27,.29,ie),c(0,s-.26,-.505,r*2.05,.088,.212,Oe),Mt(e,...O(i,0,s,-.74),6.61,1.32,i.yaw+Math.PI,12,1.01);for(const u of[-1,1]){c(u*(r-i0),s-.807,0,2.29,.128,.79,Oe);const p=e.count;c(u*(r-i0),js,0,2.07,.054,.37,he(13365247,1.39)),l&&xn(e,p,f?0:r1(t,a));for(let h=0;h<4;h++)c(u*(4.11+h*1.15),s,-.69,.096,1.32,.11,ie)}if(f){const u=t.course.id==="aurora"?Vn("start"):12;Mt(e,...O(i,0,s,.59),8.31,1.88,i.yaw,u,1.13);for(const p of[-1,1])for(let h=0;h<6;h++)for(let d=0;d<3;d++)c(p*(4.44+h*.46),s-.43+.43*d,.575,.46,.43,.094,(h+d)%2?he(13099007,1):Oe)}else{const u=t.course.id==="aurora"?Vn(n*4):n===1?[19,16,14,18][t.index]:13;Mt(e,...O(i,0,s,.547),6.71,1.498,i.yaw,u,1.12)}}function xr(e,t,a,n,o=!1){if(t.index===0&&Rs(t,a))return Bi(e,t,a,o);const l=t.at(a),i=t.half,r=10+(o?1.3:0),s=l.yaw+(o?.28:-.139),c=(d,m,v=0)=>ct(l.x,l.y,l.z,s,d,m,v),f=o?5:2.35,u=i*5.4,p=t.index===2?-8.9:-.37,h=[5330795,15];e.box(...c(0,r),u,1.2,f*2,3290954,s);for(const d of[-1,1]){const m=d*f,v=d*(i+4.24);e.box(...c(0,r+.78,m),u,.45,.327,h,s),e.box(...c(0,r+.49,d*(f+.187)),u,.112,.081,he(n,1.46),s),e.box(...c(0,r-.73,d*(f-.25)),u,.419,.32,ie,s),e.box(...c(0,r-.93,d*(f-.25)),u,.078,.59,h,s),e.box(...c(0,r-.73,d*(f-.47)),u,.113,.185,he(13103615,1.29),s),e.box(...c(v,(r+p)*.5),1.87,r-p,3.12,4671841,s),e.box(...c(v,1.28),1.98,.68,3.26,[16757325,8],s),e.box(...c(v,r-1.17),2.27,.54,f*2-.14,h,s);for(const y of[-1,1])e.beam(c(v,r-3.94,y*.97),c(v+y*3.4,r-.74,y*(f-.6)),.62,.57,ie),e.box(...c(v+.66*y,r*.49,1.614),.18,r-.86,.17,h,s);const x=u/22;for(let y=0;y<22;y++){const b=(y-11)*x;e.beam(c(b,r+(y%2?2.32:.96),m),c(b+x,r+(y%2?.96:2.32),m),.142,.148,h),y%4===0&&e.box(...c(b,r+1.61,m),.17,1.44,.206,ie,s)}if(e.box(...c(0,r+2.35,m),u,.128,.19,h,s),t.index===2){const y=(b,g)=>c(b,g,d*1.13);e.tube(y(-u/2,r+1.64),y(u/2,r+1.64),.71,9130827,10,.71,!1),e.tube(y(d*u/2,r+1.64),y(d*u/2,p),.71,9130827,10);for(let b=0;b<u/2;b+=5)e.tube(y(b*d-.15,r+1.64),y(b*d+.15,r+1.64),.812,ie,10,.812,!1)}}for(let d=-4;d<=4;d++)e.box(...c(d*3.31,r-.73),.24,.255,f*2-.81,h,s),d%2===0&&e.box(...c(d*3.31,r-.887),.173,.077,f*1.34,he(14019327,1.19),s);return{origin:c(0,r+.6),yaw:s}}function O0(e,t,a,n){const o=(n+e.half+1.5)**2;for(let l=0;l<e.count;l+=4){const i=e.nodes[l];if((t-i.x)**2+(a-i.z)**2<o)return!1}return!0}function yr(e,t,a){if(t.index===1)return Ei(e,t);if(t.index!==0)return;const n=new xe,o=(s,c)=>[t.mapX+s*1620,-.37,t.mapZ+c*1620];n.quad(o(-1,1),o(1,1),o(1,-1),o(-1,-1),2697537);const l=e.batch(n);if(a)return a.ground=l,a.buildSkyline();const i=be(85),r=-22;for(let s=-880;s<=880;s+=240){const c=new xe;for(let f=-880;f<=880;f+=80)for(let u=0;u<3;u++){const p=t.mapX+f+i()*32,h=t.mapZ+s+u*80+i()*32,d=20+i()*35;if(!O0(t,p,h,50+d*.82))continue;const m=28+i()**1.72*177;rn(c,p,r,h,d,m,d,Math.PI*i()*.5,[2303296,2565960,1781828][u],Math.floor(i()*99111),1)}e.batch(c)}}class Rc{constructor(t,a,n=!1,o=!1){this.city=t,this.track=a,o&&(this.dream=new dr(t,a)),this.lighting=new or(a,n,this.dream?.sign),this.street=new Hi(t,a,this.dream?.trackside)}water;rebuildPass;moveLifts;haze;grid;arcs;lighting;sections=[];plantDetail=[];exterior=[];enclosed=!1;structures=[];street;dream;async build(t){const a=this.city,n=this.track,o=n.index,l=!!a.world.uniforms.uDanger.value;if(l){const{AuroraArcs:v}=await xo(async()=>{const{AuroraArcs:x}=await import("./auroraArcs-DZ3LLJWF.js");return{AuroraArcs:x}},__vite__mapDeps([0,1,2,3,4]),import.meta.url);this.grid=new la(this.lighting),a.world.uniforms.uVoltage.value=this.grid.texture,this.arcs=new v(a.world,this.lighting)}const i=be(1709+n.index),r=jn(n.course.accent),s=jn(n.course.secondary);o===0&&(a.world.uniforms.uCurb.value=zs());const c=new xe;D0(c,n,0,0,r,l),D0(c,n,n.length/3,1,r,l),D0(c,n,n.length*2/3,2,s,l),n.course.id==="aurora"&&mr(c,n);for(const v of n.pads)fa(c,n,v.s);const f=a.batch(c);this.dream?.trackside(f);const u=this.dream&&o!==0?new xe:void 0;for(let v=0;v<n.count;v+=50){const x=new xe;for(let g=v;g<Math.min(n.count,v+50);g++){const M=n.step*g,w=n.inTunnel(M+n.step*.5);for(const k of[-1,1])ha(x,n,g,k,w,!this.dream,l),!w&&Vs(g,k,w,M-this.lighting.sign)&&!Fs(n,M)&&ua(x,n.nodes[g],n,k,l?g:void 0);if(w&&hr(x,n,g,r,s,l),o!==0&&g%38===0&&g>0&&!w&&g<n.count-8){const k=g%76===0?1:-1,A=k===1?0:Ln/2,S=g%Ln===A||o===1&&Za(n,M),z=this.dream&&Math.abs(M-this.dream.sign)<6;if((o!==4||g%3===0&&!Ns.some(([P])=>Math.abs(M-P)<55))&&!S&&!z&&!ls(n,M,k)){const P=gr[o];Us(x,n.nodes[g],n,k,P[g/38%P.length])}}if(o===0&&g%14===0)for(const k of[-1,1]){const A=M+(k>0?8:0),S=g+(k>0?1:0);this.dream?this.dream.street(A,k,S,g):Ls(x,n,A,k,S)}o!==0&&pa(x,n,g,this.dream?.spansGap(M)?u:x)}const y=x.indexCount;for(let g=v;g<Math.min(n.count,v+50);g++)if(n.inTunnel((g+.5)*n.step))ur(x,n,g,l);else if(o===0&&!this.dream)for(const M of[-1,1])qs(x,n,g,M);const b=a.batch(x);this.dream?.trackside(b),b&&this.sections.push({mesh:b,farCount:y}),v%200===0&&await t(.08+.57*v/n.count)}u&&this.dream?.removableDeck(a.batch(u));const p=a.meshes.length,h=new xe;if(o===0||o===2)for(const v of io){const x=n.length*v;if(n.inTunnel(x))continue;const y=this.dream?new xe:h,b=xr(y,n,x,i()<.5?r:s,i()>.5);let g;o===0&&Rs(n,x)&&(g=this.street.train(x,b.origin,b.yaw,v===.425?-1:1)),this.dream&&o===2?this.dream.trackside(a.batch(y)):this.dream?.crossing(x,y,g)}a.batch(h),await t(.7);const d=this.dream?.trackside;o===1&&oi(a,n,d);const m=o===2?Vi(a,n,O0,d,this.plantDetail):void 0;if(this.haze=ar(a.world,this.lighting,m,this.dream?.layout),o===3&&Ui(a,n,O0,d),await t(.82),(o===1||o===3)&&(this.structures=a.meshes.filter(v=>v.visible)),n.course.id==="aurora"){const{buildAurora:v,prepareAurora:x}=await xo(async()=>{const{buildAurora:y,prepareAurora:b}=await import("./aurora-W_0eE6eJ.js");return{buildAurora:y,prepareAurora:b}},__vite__mapDeps([5,1,3,6,2,4]),import.meta.url);await x(a),this.rebuildPass=y=>{a.clear(p),this.moveLifts=v(a,n,y),this.exterior=a.meshes.slice(p)},this.rebuildPass(this.lighting.low)}else yr(a,n,this.dream),this.exterior=a.meshes.slice(p).filter(v=>v.visible);(o===1||o===3)&&(this.water=Wi(a,n),this.water.renderOrder=2),this.dream&&o!==0&&this.dream.backdrop(this.exterior,this.water),await t(.96)}capture(t,a){const n=this.city.world;a!==this.lighting.low&&this.rebuildPass?.(a),this.lighting.setQuality(a),this.enclosed=!1;for(const o of this.exterior)o.visible=!0;Ro(this.plantDetail),this.dream?.pose(0,0,!1,a,!1,!0);for(const{mesh:o}of this.sections)o.visible=!0,o.geometry.setDrawRange(0,1/0);this.water&&(this.water.visible=!0),this.street.hide(),this.moveLifts?.(0),this.city.clock.value=n.uniforms.uWeatherTime.value=0,n.uniforms.uHeadlights.value.set(0,0,0,0),n.uniforms.uMouth.value.set(0,0,0,0),this.grid?.update(0,0,!0),n.sunlight.bake(t,this.track,n.uniforms.uSun.value,this.structures,a),n.captureCity(t,this.lighting)}updatePower(){const{uTime:t,uPowerSeed:a,uReduced:n}=this.city.world.uniforms;this.grid?.update(t.value,a.value,!!n.value)}update(t,a,n,o=0,l=0,i=!1){const r=!(o===3&&!i)&&ja(this.track,t,a);if(r!==this.enclosed){this.enclosed=r;for(const c of this.exterior)c.visible=!r;this.water&&(this.water.visible=!r)}const s=r||this.grid?362:vr[this.track.index];!r&&this.plantDetail.length&&Ro(this.plantDetail,t,n),this.dream?.pose(o,l,i,n,r),this.street.update(a,this.city.clock.value,n),this.moveLifts?.(this.grid?0:this.city.clock.value),this.arcs?.update(t,n,i);for(const c of this.sections){const f=c.mesh.geometry,u=f.boundingSphere.distanceToPoint(t);c.mesh.visible=u<s,f.setDrawRange(0,u<(n?124:235)?1/0:c.farCount)}}dispose(){this.dream?.dispose(),this.arcs?.dispose(),this.grid?.dispose(),this.city.world.uniforms.uVoltage.value=null,this.haze&&(this.haze.removeFromParent(),this.haze.geometry.dispose(),this.haze.material.dispose());const t=this.city.world.uniforms.uCurb;t.value?.dispose(),t.value=null,this.water&&(this.water.removeFromParent(),this.water.geometry.dispose(),Array.isArray(this.water.material)||this.water.material.dispose())}}function R0(e,t=[0,0,0],a=128){const{position:n,normal:o,surface:l}=e.attributes,i=e.index.array,r=new ta(n.count,1,!0);r.array.fill(255),e.setAttribute("contact",r);const s=7,c=s+3;e.computeBoundingBox();const{min:f,max:u}=e.boundingBox,p=b=>Math.ceil(b*a)+c*2,h=p(u.x-f.x),d=h*p(u.y-f.y),m=new Uint32Array(Math.ceil(d*p(u.z-f.z)/32)),v=(b,g,M)=>Math.floor(b)+c+(Math.floor(g)+c)*h+(Math.floor(M)+c)*d,x=b=>(b<yo||b>=yo+64)&&(b<V0||b>=V0+64)&&b<p1;for(let b=0;b<i.length;b+=3){const g=i[b],M=i[b+1],w=i[b+2],k=l.getW(g),A=k%32;if(!x(k)||A>=4&&A<=14||A===27)continue;const S=(n.getX(g)-f.x)*a,z=(n.getY(g)-f.y)*a,q=(n.getZ(g)-f.z)*a,P=(n.getX(M)-n.getX(g))*a,T=(n.getY(M)-n.getY(g))*a,R=(n.getZ(M)-n.getZ(g))*a,I=(n.getX(w)-n.getX(g))*a,L=(n.getY(w)-n.getY(g))*a,j=(n.getZ(w)-n.getZ(g))*a,N=Math.max(1,Math.ceil(1.4*Math.max(Math.abs(P),Math.abs(T),Math.abs(R)))),Y=Math.max(1,Math.ceil(1.4*Math.max(Math.abs(I),Math.abs(L),Math.abs(j))));for(let K=0;K<=Y;K++){const G=K/Y,_=Math.ceil(N*(1-G));for(let Ve=0;Ve<=_;Ve++){const H=_?Ve*(1-G)/_:0,$=v(S+H*P+G*I,z+H*T+G*L,q+H*R+G*j);m[$>>>5]|=1<<($&31)}}}const y=[];for(let b=-1;b<=1;b++)for(let g=-1;g<=1;g++)for(let M=-1;M<=1;M++)b+g*h+M*d>0&&y.push({x:b,y:g,z:M,stride:b+g*h+M*d,scale:1/Math.hypot(b,g,M)});for(let b=0;b<n.count;b++){const g=l.getW(b),M=g%32;if(!x(g)||M>2&&M!==15&&M!==24&&M!==F.rubber&&M!==F.suede)continue;const w=n.getX(b),k=n.getY(b),A=n.getZ(b),S=o.getX(b),z=o.getY(b),q=o.getZ(b),P=(w-t[0])*S+(k-t[1])*z+(A-t[2])*q>0?-1:1,T=v((w-f.x)*a+S*P,(k-f.y)*a+z*P,(A-f.z)*a+q*P);let R=0,I=0;for(const j of y){const N=P*(S*j.x+z*j.y+q*j.z);if(!N)continue;const Y=Math.abs(N)*j.scale,K=N<0?-j.stride:j.stride;I+=Y;let G=T;for(let _=1;_<=s;_++)if(G+=K,m[G>>>5]&1<<(G&31)){R+=Y*(1-_/(s+1));break}}const L=1-.86*R/(I||1);r.setX(b,L),l.setXYZ(b,l.getX(b)*L,l.getY(b)*L,l.getZ(b)*L)}}const Ne=Ut,Tt=[592656,Ne+F.cavity],nn=[1513760,Ne+F.rubber],No=[856084,Ne+F.glass],An=[13093068,Ne+1],h0=[7368299,Ne+1],Es=[15789282,Ne+3,.72];function bt(e,t,a,n,o,l,i,r){e.grid(1,1,(s,c)=>t(a+(s-.5)*l,n+(c-.5)*i,o),r)}function br(e,t,a,n){const o=(i,r,s,c)=>bt(e,t,i,r,3e-4,s,c,n),l=(i,r,s,c,f)=>e.grid(12,1,(u,p)=>{const h=c+f*u;return t(i+Math.cos(h)*(s+.0016*p),r+Math.sin(h)*(s+.0016*p),3e-4)},n);if(a===0||a===1)o(0,-.0016,.011,.0068),l(a?-.004:0,.0013,.0035,0,Math.PI);else if(a===2){l(0,0,.003,0,C);for(let i=0;i<8;i++){const r=i*C/8;o(.007*Math.cos(r),.007*Math.sin(r),.0022,.0022)}}else if(a===3)l(0,0,.006,-2.3,3.9),o(.0033,.0051,.0056,.002),o(.005,.0035,.002,.004);else{o(0,.005,.015,.0016),o(0,-.005,.015,.0016);for(const i of[-1,1])o(i*.0067,0,.0016,.009);a===4&&o(0,0,.012,.0014)}}function C0(e,t,a,n,o,l,i,r){const s=i===3,c=i===7,f=s?.012:.007,u=(h,d,m)=>t(a+h,n+d,m+.12*d);if(ge(e,u,o,l,.003,0,[[6e-4,f-.0013,nn],[.002,f,[4934736,Ne+1]]],[2434346,Ne+F.rubber]),c){bt(e,u,0,.007,f+3e-4,.031,.009,Tt),e.grid(1,4,(h,d)=>u(.024*(h-.5),.004+d*.006,f+.001+.002*Math.sin(d*Math.PI)),An);return}s&&bt(e,u,0,l*.31,f+2e-4,.013,.0038,[pe[3],Ne+3,.84]);const p=i===4&&r%3===1?[16748585,Ne+3]:Es;br(e,(h,d,m)=>u(h,d-(s?.0035:0),m+f),r,p)}function wr(e,t,a,n){if(a===3){for(const i of[-1,1]){const r=i>0?4:3,s=.061*i;for(let c=0;c<r;c++){const f=.04*(c-(r-1)*.5);bt(e,t,f,s,5e-4,.034,.039,Tt),C0(e,t,f,s,.028,.034,a,(c+(i>0?3:0))%6)}}return}const o=a===6,l=a===7;for(const i of[-1,1]){const r=i*.091,s=o||l?2:3,c=o||l?.051:.038;ge(e,(u,p,h)=>t(r+u,p,h),.064,s*c+.006,.008,-.002,[[.0015,.0022,o?An:n],[.0036,.001,h0]],Tt);for(let u=0;u<s;u++)C0(e,t,r,(u-(s-1)*.5)*c,.052,c-.003,a,(i>0?0:3)+u)}o&&(bt(e,t,0,-.054,4e-4,.046,.039,An),C0(e,t,0,-.054,.041,.035,a,4))}function Mr(e,t,a,n){const o=(m,v,x)=>t(m,v+(a===6?.012:0),x),l=pe[a],i=[l,Ne+3,.89],r=(m,v,x)=>o(Math.sin(m*C)*v,Math.cos(m*C)*v,x);let s=.041,c=2e-4;const f=(m,v,x)=>{e.grid(36,1,(y,b)=>r(y,D(s,m,b),D(c,v,b)),x),s=m,c=v};f(.039,.003,Tt),f(.036,.005,nn),f(.034,.0055,a===4||a===7?i:h0),f(.032,.008,No);const u=a===1||a===4,p=a===7?.021:.026;if(e.grid(u?72:96,u?3:8,(m,v)=>{const x=u?Math.sin(C*m*36+.73):Math.sin(C*m*24+.74)*Math.sin(C*v*2+.74);return r(m,.032+x*.00125*Math.sin(Math.PI*v),D(c,p,v))},u?n:An),c=p,f(.0305,c+.0017,An),f(.027,c+6e-4,h0),f(.025,c-8e-4,a===7?nn:[l,Ne+3,.54]),f(1e-4,c+5e-4,No),a===7)return;const h=a===6||a===1?Es:i,d=c+6e-4;bt(e,o,-.006,0,d,.0027,.023,h);for(const m of[0,.0102])bt(e,o,-.0015,m,d,.009,.0026,h);e.grid(12,1,(m,v)=>{const x=(m-.5)*Math.PI,y=.0038+.0026*v;return o(.003+Math.cos(x)*y,.0051+Math.sin(x)*y,d)},h)}function u0(e,t,a,n){for(let o=0;o<a;o++){const l=(o+.11)/a,i=(o+.79)/a;e.quad(t(l,-6e-4),t(l,5e-4),t(i,6e-4),t(i,-5e-4),n)}}function kr(e,t,a,n,o,l){const i=[.09,.115,.075,.096,.102,.083,.078,.061][t],r=(c,f,u=0)=>{const p=Math.sin(.5*Math.PI*Math.min(1,f*5));return[a-Math.cos(c*Math.PI)*(.102+.012*p),n+i*Math.sin(Math.PI*c)**.38*Math.sqrt(p)+u,-.375+.505*f]};e.grid(18,15,r,o);for(let c=0;c<18;c++)e.tri([a,n,.13],r(c/18,1),r((c+1)/18,1),o);const s=1/9+.029;u0(e,(c,f)=>r(D(s,1-s,c),.132-.035*Math.sqrt(Math.sin(Math.PI*c))+f/.505,.001),38,l);for(const c of[0,1]){const f=c?-1:1,u=c+f/9;e.grid(15,2,(p,h)=>r(u+f*h*.012,p,.001+.0014*Math.sin(h*Math.PI)),o),u0(e,(p,h)=>r(c+f*(s+4.5*h),.132+.848*p,.001),71,l)}}function Ar(e){const t=[e[0]];for(let a=1;a<e.length-1;a++){const n=e[a],o=r=>{const s=Math.min(.3,.017/Math.hypot(n[0]-r[0],n[1]-r[1]));return n.map((c,f)=>D(c,r[f],s))},l=o(e[a-1]),i=o(e[a+1]);t.push(l,n.map((r,s)=>.5*r+.25*(l[s]+i[s])),i)}return t.push(e[e.length-1]),t}function Sr(e,t,a,n){const o=[-.798,-.778,-.818,-.81,-.823,-.765,-.802,-.747][t],l=(cn-lt[t].eye[1])/Xt(t),i=[[2239031,4400170,3875871,1976878,6042663,3155775,10768949,2434604][t],Ne+(t===3||t===7?F.suede:15)],r=[[9163491,16730418,15051361,6678728,15251592,14530294,16768175,15596578][t],Ne+15],s=[t===2||t===4||t===6?11904919:10464183,Ne+1],c=t===2?[11895106,Ne+1]:t===5?i:s,f=[[9016223,7960184,10128252,6843760,10719874,9013398,7628639,7501694][t],Ne+1],u=t===3||t===7?.081:t===5?.066:.054,p=.169,h=o+.024+u,d=-.697-.421*(h+.603),m=Math.hypot(u,p),v=u/m,x=p/m,y=(T,R,I)=>[n+T,h-u*.5+R*v+I*x,d+p*.5-R*x+I*v],b=y(0,m/2,-.008),g=y(0,-m/2,-.008),M=Ar([[-.405,-.794,.201],[-.53,-.773,.198],[-.563,-.739,.193],[-.58,-.72,.19],[-.621,-.698,.185],[b[1],b[2],.181],[g[1],g[2],.166],[o,-.449,.157],[o,-.404,.146],[o,-.302,.132],[o,.146,.128]]),w=M.length-1,k=M.map(([T,R,I],L)=>{const j=M[Math.max(L-1,0)],N=M[Math.min(L+1,w)],Y=N[0]-j[0],K=N[1]-j[1],G=Math.hypot(Y,K);return{y:T,z:R,half:I,ny:K/G,nz:-Y/G}}),A=(T,R,I,L)=>{const j=Math.min(w-1,Math.floor(T*w)),N=k[j],Y=k[j+1],K=T*w-j;return[n+R*(D(N.half,Y.half,K)-I),D(N.y,Y.y,K)+L*D(N.ny,Y.ny,K),D(N.z,Y.z,K)+L*D(N.nz,Y.nz,K)]};e.grid(w,3,(T,R)=>A(T,R*2-1,0,0),i),e.grid(1,1,(T,R)=>[n+(T-.5)*.264,D(o,l,R),.146],i);for(const T of[-1,1]){const R=(I,L)=>A(I,T,L*.013,.001+.0026*Math.sin(L*Math.PI));e.grid(w,4,R,c),e.grid(w,1,(I,L)=>A(I,T,.013+L*.002,.001),Tt),e.grid(w,2,(I,L)=>A(I,T,-.004*L,.001-.008*L*L),i),e.grid(w,1,(I,L)=>{const j=A(I,T,-.004,-.007);return[j[0],D(j[1],l,L),j[2]]},i),(t===1||t===3||t===7)&&e.grid(w,1,(I,L)=>A(I,T,.003+.0025*L,.004),[pe[t],Ne+15]);for(let I=1;I<w;I++){const L=M[I],j=M[I+1];if(L[0]>-.555)continue;const N=Math.round(Math.hypot(j[0]-L[0],j[1]-L[1])/.0064);u0(e,(Y,K)=>A((I+Y)/w,T,.018+K,8e-4),N,r),(t===1||t===4||t===6||t===7)&&L[0]<-.63&&j[1]<0&&u0(e,(Y,K)=>{const[G,_,Ve]=A((I+Y)/w,T,-.0047,-.007);return[G,_-.008+K,Ve]},N,r)}}const S=-.571-(h+.008),z=(T,R,I)=>{const L=-.571+R-S*.5;return[n+T,L,-.695-.421*(L+.603)+I]};if(ge(e,z,.327,S,.012,-.037,[[.004,-.003,a],[.007,0,nn],[.009,-.0025,Tt]],a),bt(e,z,0,.009,1e-4,.15,.018,Tt),e.grid(4,4,(T,R)=>z(.143*(T-.5),.017-.008*R,.001+.003*Math.sin(Math.PI*R)),s),ge(e,y,.285,m,.013,-.021,[[.003,-.007,i],[.005,.001,nn],[.007,.002,s],[.009,0,h0]],f),t===2||t===3||t===7)for(const T of[-1,1])for(const R of[-1,1]){const I=.121*T,L=(m*.5-.018)*R;e.grid(8,1,(j,N)=>y(I+Math.cos(j*C)*(.004-N*.0039),L+Math.sin(j*C)*(.004-N*.0039),7e-4),An),bt(e,y,I,L,9e-4,.005,.0014,Tt)}Mr(e,y,t,s),wr(e,y,t,s);const q=(T,R,I)=>[n+T,o+I,-.406-R],P=t===3||t===7;if(ge(e,q,.232,.065,.012,-.002,[[.002,.003,nn],[.004,.001,Tt]],P?[fe,Ne+24]:i),P)for(let T=-2;T<=2;T++)e.grid(1,3,(R,I)=>q(.197*(R-.5),T*.011+.006*(I-.5),.001+.002*Math.sin(I*Math.PI)),nn);else bt(e,q,0,.012,.0018,.108,.008,Tt),bt(e,q,0,.009,.002,.107,.002,s);kr(e,t,n,o,i,r)}const zr=-.326,On=[{y:zr,left:-.08,right:.082,segments:27},{y:-.303,left:-.08,right:.082,segments:27},{y:-.321,left:-.096,right:.096,segments:23,drop:.004},{y:-.316,left:-.08,right:.082,segments:18,drop:.006},{y:-.324,left:-.097,right:.097,segments:17,drop:.004},{y:-.307,left:-.078,right:.078,segments:8,drop:.02},{y:-.319,left:-.108,right:.108,segments:29,drop:.014},{y:-.306,left:-.08,right:.08,segments:28,drop:.024}],ho=[329484,F.cluster],uo=[1317413,F.glass],Nn=[2106160,F.rubber];function po(e,t,a,n){const o=(l,i,r)=>t(a*i*Math.cos(C*l),a*i*Math.sin(C*l),a*r);e.grid(10,1,(l,i)=>o(l,1-i*.21,i*.36),[11976130,n+1]),e.grid(10,1,(l,i)=>o(l,.79-i*.78,.36),[6579051,n+1]),e.grid(6,1,(l,i)=>o(l,.42-i*.41,.39),[fe,n+F.cavity])}function qr(e,t,a,n){const[o,l]=t===1?[.436,.176]:t===5?[.36,.145]:[.416,.148],i=[t===5?9471920:t===1?9673645:7567490,1],r=(c,f,u,p=0)=>{const h=c<4?1:-1,d=c<4?c:7-c;return[h*([.445,.5,.419,.359][d]*o-f),a+[.5,.374,-.38,-.5][d]*l-(d<2?f:-f),n+u+(d===0?p:0)]},s=t===7?.018:.009;for(let c=0;c<8;c++){const f=(h,d,m=0)=>[r(c,h,d,m),r((c+1)%8,h,d,m)];let u=f(0,-.046);const p=(h,d,m,v=0)=>{const x=f(h,d,v);e.quad(u[0],u[1],x[1],x[0],m),u=x};p(.001,-.006,Ce,s),p(.003,-.001,Nn,s),p(.0045,.0015,i,s),p(.006,.0015,[5330279,1],s),p(.008,5e-4,i,s*.72),p(.011,.001,Nn),p(.014,0,uo),e.tri([0,a,n],u[0],u[1],ho)}}function Pr(e,t,a,n){const[o,l,i]=t===4?[.338,.179,.071]:t===3?[.377,.174,.016]:[.428,.185,.029],r=[t===4?13020561:t===3?7834760:9741495,1];ge(e,(s,c,f)=>[s,a+c,n+f],o,l,i,-.047,[[.002,-.013,t===4?[3875869,15]:Ce],[.006,-.003,Nn],[.009,.001,r],[.011,.001,r],[.013,.0025,uo],[.016,0,Nn]],ho)}function H0(e,t,a,n,o,l){const i=a?36:52,r=t===4,s=[t===2?12693408:r?12103849:14931139,1],c=(d,m,v)=>[a+m*Math.cos(C*d),n+m*Math.sin(C*d),o+v];let f=l+(r?.004:.008),u=r?-.001:-.043;const p=(d,m,v)=>{e.grid(i,1,(x,y)=>c(x,D(f,d,y),D(u,m,y)),v),f=d,u=m};r||p(l+.006,-.006,[t===6?5647907:3154208,15]),p(l+.003,.001,Nn),p(l+.001,.0028,s),p(l-.001,.003,[7695978,1]),p(l-.0022,.0022,s),p(l-.003,6e-4,uo),p(l-.0038,0,r?We(16745268,.96):[5391422,1]);const h=[a,n,o];for(let d=0;d<i;d++)e.tri(h,c(d/i,f,0),c((d+1)/i,f,0),ho)}function b0(e,t,a,n,o,l,i,r,s=.0016){const c=Math.sin(o),f=Math.cos(o),u=(p,h)=>[t+c*p+f*h*s*.5,a+f*p-c*h*s*.5,n];e.quad(u(l,-1),u(l,1),u(i,1),u(i,-1),r)}function Tr(e,t,a,n){const{left:o,right:l,drop:i=0}=On[t],r=t===6;for(const f of[o,l])H0(e,t,f,a-i,n-.004,.05);if(H0(e,t,0,a,n,r?.08:.063),!r)return;for(let f=-12;f<=12;f++){const u=f%3===0;b0(e,0,a,n+.002,f*.118,u?.069:.072,.075,We(f>8?16732210:16772037,u?1:.83),u?.002:.0012)}const s=e.count,c=(f,u,p)=>e.quad([-f,a+.053,n+u],[f,a+.053,n+u],[f*.32,a+.076,n+u],[-f*.32,a+.076,n+u],p);c(.0036,.0034,[5444885,27]),c(.0022,.0042,[16726299,27,1.2]),e.setUVFrom(s,0,a)}function Dr(e,t,a,n){if(t===6||t===2)return Tr(e,t,a,n);if(t===1||t===5||t===7?qr(e,t,a,n):Pr(e,t,a,n),t===7)for(const o of[-1,1]){for(let l=0;l<3;l++){const i=o*(.122+l*.009);e.beam([i,a-.022,n+.002],[i+o*.014,a+.021,n+.002],.0015,.004,We(l===0?pe[7]:16726050,.94-l*.2))}e.beam([o*.055,a-.045,n+.001],[o*.05,a+.019,n+.001],.0014,.0015,[7832468,1])}else if(t===3)for(const o of[-1,1]){for(const l of[-1,1])po(e,(i,r,s)=>[o*.178+i,a+l*.06+r,n+.002+s],.0046,0);for(let l=0;l<3;l++)ue(e,o*.144,a+.024-.021*l,n+.002,.011,.012,We(pe[t],.96-.21*l))}else if(t===4){const{left:o,right:l,drop:i=0}=On[t],r=a-i;for(const s of[o,l]){H0(e,t,s,r,n+8e-4,.048);for(let c=-7;c<=7;c++)b0(e,s,r,n+.002,c*.153,c%3?.04:.037,.043,We(16765095,c%3?.56:.94))}}else if(t===5)for(const o of[-1,1])e.beam([o*.052,a+.013,n+.002],[o*.052,a-.042,n+.002],.002,.002,We(pe[t],.66));else if(t===1)for(const o of[-1,1])for(let l=0;l<3;l++){const i=o*(.155+.012*l);e.quad([i,a+.049,n+.001],[i+o*.006,a+.049,n+.001],[i-o*.009,a-.003,n+.001],[i-o*.015,a-.003,n+.001],We(pe[t],.9-.21*l))}else for(const o of[-1,1])e.beam([o*.187,a+.06,n+.002],[o*.157,a-.054,n+.002],.007,.007,We(pe[t],.76)),e.beam([o*.171,a+.06,n+.002],[o*.141,a-.054,n+.002],.003,.003,We(pe[t],.63))}function Rr(e,t,a,n){const o=On[t].segments;for(let l=0;l<o;l++){const i=(l+.5)/o;let r=pe[t];t===7&&(r=i<.46?16731678:16759325),t===3&&i>.63&&(r=15400790),t===2&&(r=16751923);const s=[i>.81&&t!==5?16725796:t===0&&i>.7?16756812:r,13,t===0||t===2?1:1.1];if(t===5){for(const f of[-1,1])ue(e,f*(.109-.056*i),a+.021+.007*i,n,.0054,.007,s,[i,0,i,1]);continue}const c=(f,u)=>{const p=2*i-1+f*(t===2?.61:.8)/o;if(t===6){const h=.061+.006*u;return[Math.sin(p*1.416)*h,a+Math.cos(p*1.416)*h,n]}if(t===7)return[.128*p+.003*u,a+.028+u*(.006+.002*i),n];if(t===3)return[.095*p,a+.036+.01*u-.005*p*p,n];if(t===4)return[.065*p,a+.044-.007*p*p+u*.009,n];if(t===2){const h=.049-(l%4===3?.0027:0)+u*(l%4===3?.0097:.007);return[Math.sin(p*1.025)*h,a+Math.cos(p*1.025)*h,n]}return t===1?[.072*p+.0034*u,a+.033+u*.009,n]:[.086*p+.0022*u,a+.04-.011*p*p+u*(.007+i*.003),n]};e.quad(c(-1,0),c(1,0),c(1,1),c(-1,1),s,[i,0,i,1])}}function Cr(e,t){const a=t===2?16750635:pe[t],n=-.817,{y:o,left:l,right:i,drop:r=0}=On[t];Dr(e,t,o,n),Rr(e,t,o,n+.003);const s=o-r,c=t===2?a:t===6?16771792:16054268,f=t===2||t===6?c:15133424,u=t===6?9303269:7926527,p=(v,x,y,b,g)=>ue(e,x,y,n+.004,b,.014,[g,4],[v*.25+.023,.544,(v+1)*.25-.023,.706]),h=(v,x,y,b,g)=>ue(e,x,y,n+.005,b*(v<9?.8:.76),b*1.26,[g,v,1.04],[.12,.11,.88,.89]),d=o+(t===2?-.002:.001);for(let v=0;v<3;v++)h(5+v,(v-1)*.032,d,.039,c);h(8,l,s+.003,.033,a),ue(e,i-.02,s+.006,n+.005,.011,.022*1.26,[u,9,1.04],[.25,.11,.75,.89]),h(10,i-.006,s+.006,.022,u),h(11,i+.011,s+.006,.022,u),p(0,l,s-.026,.051,f),p(1,0,o-(t===2?.035:t===5?.033:.034),t===5?.055:.064,f),p(2,i+(t===5?.004:0),s-.027,.051,u);const m=s+(t===5||t===7?.001:.004);ue(e,i+.027,m,n+.005,.0136,.019,[u,12],[.843,.544,.907,.706]);for(let v=0;v<20;v++){const x=(v+.5)/20;ue(e,i+(x-.5)*.052,s-.014,n+.004,.0026,.0034,[u,14,1.04],[x,0,x,1])}}function Ir(e,t){const a=Xo,n=Yo(t),o=pe[t],l=t===2||t===4||t===6,i=[l?11773073:t===3?6846332:t===1?6574679:9081503,a+1],r=[1119260,a+F.glass],s=[1381923,a+F.rubber],c=[527377,a+F.cavity],f=[.016,.011,.024,.012,.019,.01,.025,.01][t];ge(e,n,.39,.184,f,-.035,[[.001,-.006,s],[.003,-.001,i],[.0045,.0015,i],[.006,.001,[l?6772809:4805219,a+1]],[.007,-.001,s],[.009,.002,r],[.013,.0025,r],[.015,-.001,c]],c),ge(e,n,.341,.153,.003,-8e-4,[[.0014,.001,r],[.002,3e-4,[3224380,a+1]]]),e.grid(3,1,(p,h)=>n((p-.5)*.333,(h-.5)*.148,0),[o,a+20]);const u=(p,h,d,m,v,x=.004)=>e.grid(1,1,(y,b)=>n(p+(y-.5)*d,h+(b-.5)*m,x),v);for(const p of[-1,1]){const h=t===6&&p<0?-.181:p*.178;if(t===6){const d=(m,v,x)=>n(h+v*Math.sin(C*m),v*Math.cos(C*m),x);e.grid(20,1,(m,v)=>d(m,.0077-v*.001,.001+v*.0065),[8550249,a+1]),e.grid(20,1,(m,v)=>d(m,.0067-v*.0015,.0075+v*9e-4),i),e.grid(20,1,(m,v)=>d(m,.0052-v*.0051,.0084-v*8e-4),r),u(h,.0028,.0013,.0035,[16768673,a+3],.0086);for(let m=-1;m<=1;m++)u(.177*p,-.038+.01*m,.008,.0016,i,.003)}else if(t===3||t===2){for(const d of[-1,1])po(e,(m,v,x)=>n(h+m,d*.063+v,.0028+x),.0051,a);if(t===3)for(let d=-2;d<=2;d++)u(h,d*.018,.012,.013,s),u(h,d*.018,.009,.009,[d?5857639:o,a+(d?1:3)],.0044),u(h,d*.018+.004,.009,.001,i,.0047)}else if(t===5){u(h,0,.012,.147,s,.003);for(let d=0;d<8;d++){const m=(d+.5)/8;u(h,.144*(m-.5)+.007,.009,.001,i,.0044),e.grid(1,1,(v,x)=>n(h+.009*(v-.5),.144*(m-.5)+.014*(x-.5),.004),[p<0?16733761:6160327,a+(p<0?21:22),1.04],[m,0,m,1])}}else for(let d=-1;d<=1;d++){const m=d*.027,v=t===0?.006:.0048;t===0?ge(e,(x,y,b)=>n(h+x,m+y,b),.013,.023,.004,-.002,[[6e-4,.0045,s],[.0016,v,[7964057,a+1]]],[2699067,a+F.rubber]):(u(h,m,.012,.022,c,.003),e.grid(1,3,(x,y)=>n(h+.0105*(x-.5),m+.02*(y-.5),v-.0011*(y*2-1)**2),s)),u(h,m,.0056,.0016,[d?10793146:o,a+3,.68],v+5e-4),d>0&&u(h,m,.0016,.0056,i,v+6e-4)}}}function Gs(e,t,a,n,o,l){e.ring([t,a,n],o,o*.77,l,18,"z",C*.345,C*.81),ue(e,t,a+o*.67,n,.24*o,o*1.07,l)}function Bs(e,t,a,n,o){for(let l=0;l<4;l++)e.grid(1,5,(i,r)=>{const s=l*.25*C+r*1.13,c=.0011+r*.0055+i*(.0013+.0025*Math.sin(r*Math.PI));return[t+Math.cos(s)*c,a+Math.sin(s)*c,n]},o)}function _s(e,t,a,n,o,l){const i=Ut,r=t===5||t===7,s=!l,c=[t===6?14731693:t===2?12562849:12172998,i+1],f=[r?8946832:6842220,i+1],u=[1579554,i+F.rubber],p=r?.021:.017,h=(w,k,A)=>[a+k*Math.sin(C*w),n+k*Math.cos(C*w),o+A];let d=.029,m=-.002;const v=(w,k,A)=>{e.grid(32,1,(S,z)=>h(S,D(d,w,z),D(m,k,z)),A),d=w,m=k};v(.027,.002,[fe,i+F.cavity]),v(.0255,.004,f),v(.024,.0045,u);const x=r||t===6?[9867923,i+1]:[6710899,i+1],y=[r?6841969:4342603,i+1];for(let w=0;w<32;w++){const k=(z,q,P)=>h((w+z)/32,q,P),A=k(.5,.0246,.006),S=k(.5,.0246,p-.003);for(const z of[0,1])e.quad(k(z,.024,.0045),k(z,.024,p-.002),S,A,z===0?x:y);e.tri(k(0,.024,.0045),A,k(1,.024,.0045),u),e.tri(k(0,.024,p-.002),S,k(1,.024,p-.002),f)}m=p-.002,v(.023,p,c),v(.0225,p+4e-4,f),v(.021,p,s?[11480355,i+1]:u);const b=[r?l<0?16757806:2881512:l<0?16730406:6677503,i+3,.96];if(s){v(.0187,p,[16725792,i+3]),v(.015,p+.0018,[12592417,i+F.glass]),v(1e-4,p+.0023,[9376788,i+F.glass]),Gs(e,a,n,o+p+.0027,.0108,[16773091,i+3,1.08]);return}v(1e-4,p-.001,[1645088,i+F.rubber]);const g=[15066334,i+3,.94],M=o+p+4e-4;if(e.ring([a,n,M],.0197,r?.0167:.0178,b,24,"z",-C*(r?.211:.132),C*(r?.922:.764)),r)if(t===5){for(const w of[.0095,.0063])e.ring([a,n-.004,M],w,w-.0018,b,8,"z",C*.125,C*.25);ue(e,a,n-.0025,M,.0024,.005,b)}else l>0?Bs(e,a,n,M,g):(e.ring([a,n-.004,M],.0036,1e-4,g,12),ue(e,a,n+.003,M,.0027,.011,g));else ue(e,a,n+.013,M,.0023,.0056,g),t===6&&l<0&&e.ring([a,n,M+2e-4],.0197,.0178,[8828415,i+3,.79],12,"z",C*.25,C*.382);for(let w=-4;w<=4;w++){const k=w*C/12;t===5?e.ring([a+Math.sin(k)*.031,n+Math.cos(k)*.031,o+.0024],.0015,6e-4,g,6):b0(e,a,n,o+.0024,k,.03,w%2?.032:.033,r?g:f,.002)}}function Lr(e,t,a,n){const o=Ut,l=[6842732,o+1],i=[13685455,o+1],r=[1250586,o+F.rubber];for(let s=0;s<5;s++){const c=t+(s-2)*.056,f=s===0?16728617:2417849;for(const v of[-1,1]){const x=(b,g,M)=>[c+v*.019+b,a+g,n+.007-g*.105+M],y=(b,g,M)=>x((b-.5)*.009,(g-.5)*.057,M);e.quad(y(0,0,0),y(1,0,0),y(1,1,0),y(0,1,0),l);for(const b of[0,1]){const g=1.32*b-.16;e.quad(y(g,0,-.003),y(b,0,0),y(b,1,0),y(g,1,-.003),i),e.quad(y(g,0,-.01),y(g,1,-.01),y(g,1,-.003),y(g,0,-.003),l);const M=x(0,(b-.5)*.046,4e-4);e.ring(M,.0024,.00135,i,6),ue(e,M[0],M[1],M[2]+1e-4,.0023,.0023,r)}}const u=[f,o+F.glass];e.box(c,a+.027,n+.004,.029,.0046,.006,[f,o+3,.9]);const p=[c,a+.004,n+.001],h=s<2?-.36:.31,d=v=>[c,p[1]+v*Math.sin(h),p[2]+v*Math.cos(h)];e.ring(p,.012,.007,l,8),e.tube(p,d(.005),.009,i,10,.007,!1),e.ring(d(.005),.0072,.003,r,10),e.tube(d(.004),d(.014),.0033,i,8,.0039,!1);const m=(v,x,y)=>{const b=d(x),g=y*Math.sin(C*v);return[c+y*Math.cos(v*C),b[1]+g*Math.cos(h),b[2]-g*Math.sin(h)]};e.grid(10,1,(v,x)=>m(v,.013+x*.002,.0038+x*.0015),u),e.grid(10,1,(v,x)=>m(v,.015+x*.02,.0053),u),e.grid(10,2,(v,x)=>m(v,.035+x*.0023,.0053-.0052*x**3),u)}}function jr(e,t,a,n){const o=Ut,l=-.513;if(ge(e,(i,r,s)=>[a+i,l+r,n+s],.315,.074,.007,-.003,[[.002,.002,[fe,o+F.cavity]],[.004,.005,[4737359,o+1]],[.005,.006,[1974312,o+F.rubber]]],[1645346,o+F.rubber]),t===3)Lr(e,a,l,n+.006);else for(const i of[-1,0,1])_s(e,t,a+i*.092,l+.003,n+.006,i)}function Fr(e,t,a,n){const o=Ut,l=-.513,i=[526604,o+F.cavity],r=[t===6||t===2?8551283:6645875,o+1];for(const s of[-1,1])_s(e,t,a+s*.127,l+.004,n,s);ge(e,(s,c,f)=>[a+s,l+c,n+f],.186,.05,.008,-.001,[[.002,.003,r],[.004,.004,[3355453,o+F.rubber]],[.005,.002,i]],i);for(let s=0;s<5;s++){const c=a+(s-2)*.035,f=(h,d,m)=>[c+h,l+d,n+m+.11*d];ge(e,f,.0335,.037,.003,.001,[[.001,.006,[1184794,o+F.rubber]],[.002,.0073,[3684674,o+1]]],[t===6||t===2?2697e3:2435119,o+F.rubber]),e.grid(1,1,(h,d)=>f(.028*(h-.5),.014+d*.0018,.0076+6e-4*d),r);const u=[s===0?pe[t]:15001579,o+3,.9],p=n+.009;if(s===0||s===2&&(t===0||t===2))Gs(e,c,l,p,.0072,u);else if(s===1||s===3)ue(e,c,l,p,.013,.002,u),s===3&&ue(e,c,l,p,.002,.013,u);else if(t===1&&s===2){e.ring([c,l-.012,p],.0184,.0167,u,12,"z",C*.16,C*.18);for(const h of[-1,1])e.quad([c+h*.01,l+.003,p],[c+h*.008,l+.003,p],[c+h*.004,l-.005,p],[c+h*.006,l-.005,p],u);for(let h=-1;h<=1;h++)ue(e,c+h*.003,l-.003,p,.0015,.007,u)}else if(t===4&&s===2){e.ring([c,l,p],.0072,.0058,u,18);for(let h=0;h<4;h++)b0(e,c,l,p,C*h/4,.0045,.0088,u)}else if(t===0||t===1||s===2)Bs(e,c,l,p,u);else for(let h=-1;h<=1;h++)e.grid(1,6,(d,m)=>[c+h*.005+d*.0018+.001*Math.sin(C*m),l-.006+.012*m,p],u)}}function Vr(e,t){const a=Ut,n=t===2||t===6,o=t===1||t===5||t===7,l=[[2829624,3942705,4599338,2438456,5059365,3156292,8598818,3027003][t],a+(n||t===4?15:t===1?F.suede:2)],i=Xt(t),r=-lt[t].eye[0]/i;Sr(e,t,l,r);const s=Yo(t),c=D(r,.397,.72),f=-.721,u=-.476,p=[fe,a+F.cavity],h=o?.014:n?.03:.023,d=(.373-2*h)*(1+.39*.089),m=(k,A)=>{const S=s((k-.5)*.367,-.09,-.003);return[D(S[0],c+(k-.5)*d,A),D(S[1],u+.089,A),D(S[2],f-.025,A)]},v=[n||t===4?11968389:t===3?6713972:10001832,a+1];e.grid(5,1,m,[1513760,a+F.rubber]);for(const k of[0,1])e.grid(3,3,(A,S)=>{const z=m(k,A);return[D(z[0],c+(2*k-1)*.163,S*S),z[1]-.085*S,z[2]-.071*S]},l);const x=(k,A,S)=>[c+k*(1+.39*A),u+A,f+S];ge(e,x,.373,.178,h,-.025,[[.002,-.012,l],[.005,-.004,v],[.007,-.002,[n||t===4?8351587:7436160,a+1]],[.009,-.001,l],[.011,.001,[3225670,a+1]],[.013,-.001,p]],[n||t===4?3090214:2303018,a+(t===5?2:F.rubber)]);const y=n||t===5,b=y?.059:.044,g=y?b:.12,M=u+.041;for(const k of[-1,1])d1(e,t,g,b,(A,S,z)=>[c+k*.086+A,M+S,f+z]);e.grid(1,1,(k,A)=>x((k-.5)*.314,.003*A,.001),p),t===3||t===5||t===7?jr(e,t,c,f):Fr(e,t,c,f),ge(e,(k,A,S)=>[c+k,M+A,f+S],.031,.041,.005,-.004,[[.0015,.003,p],[.0025,.0065,[4342858,a+1]],[.004,.008,[2369068,a+F.rubber]]],[1645347,a+F.rubber]);const w=[c,M-.002,f+.0083];e.ring(w,.0122,.0086,[16724509,a+3],3,"z",C/4),e.ring(w,.0065,.0043,[15017492,a+3,.82],3,"z",C/4)}function Wr(e,t,a,n,o){const l=t===2||t===4||t===6,i=t===5||t===7,r=[.032,.035,.029,.036,.031,.034,.027,.034][t],s=[.132,.15,.116,.124,.113,.138,.113,.149][t],c=[.141,.141,.148,.143,.152,.135,.152,.138][t],f=o-(l?.066:.06),u=[l?14731435:t===5?13024733:12962768,1],p=[l?8944492:t===1?9141107:7369852,1],h=(g,M,w,k=0)=>{const A=2*M-1,S=U(.55,1,M),z=t===1?.011*U(.665,.75,M):0,q=(l?.001:.0025)*A**2+.004*A**10,P=(g-.5)*(r-2*(k+q))+z*(1-g);return[a*(c+P-S*(t===1?.018:.006)),n+.011+A*(.5*s-k)+S*(.5-g)*(t===1?.011:.004),f+w+P*.19-(.004+.002*g)*A*A]};let d=0,m=-.023;const v=(g,M,w)=>{for(const k of[0,1])e.grid(12,1,(A,S)=>h(k,A,D(m,M,S),D(d,g,S)),w),e.grid(1,1,(A,S)=>h(A,k,D(m,M,S),D(d,g,S)),w);d=g,m=M};e.grid(1,12,(g,M)=>h(g,M,m),[fe,F.rubber]),v(6e-4,-.008,[1644833,F.rubber]),v(.0013,-.003,p),v(.003,-.001,u),v(.0044,0,l||t===1?p:[3553859,1]);const x=i?Ce:t===3?[3159607,1]:p;e.grid(1,12,(g,M)=>h(g,M,0,d),x);const y=(g,M,w,k)=>e.grid(1,1,(A,S)=>h(.5+(A-.5)*M,g+(S-.5)*w/s,7e-4,d),k);if(t!==1&&t!==7){const g=We(t===6?16773594:t===0?12251135:pe[t],.93);y(.665,.66,.0023,g),a>0&&y(.665,.105,.012,g),(t===3||t===5||t===4)&&y(.861,.68,.002,g)}if(t!==1&&t!==0)for(let g=0;g<4;g++){const M=.135+.042*g;y(M,.7,.002,[987416,F.cavity]),y(M-.014,.7,.0011,p)}const b=h(.5,.43,-.014);e.beam([a*.043,n-.047,f-.017],b,.015,.022,$o),e.tube(b,[b[0],b[1],b[2]-.014],.012,[2302763,1],10,.009)}function Ur(e,t){const a=X0(t),n=Xt(t),o=a.y/n,l=a.z/n,i=a.tilt,r=u=>[0,o+Math.sin(i)*u,l-Math.cos(i)*u],s=.065;v1(e,0,o-.097,l-.115,.261,.169,.031,1579299),e.tube([0,o-.099,l-.123],r(s),.079,fe,32,.055),e.tube(r(s+.006),r(0),.045,$o,24);for(let u=0;u<4;u++){const p=.056+u*.0055;e.ring([0,o-.011-.014*u,l-.041-.014*u],p,p-.005,2566710,28)}const c=-.848,f=l-.12;e.box(0,o-.116,(c+f)*.5,.153,.075,f-c,1448227);for(const u of[-1,1])Wr(e,t,u,o,l)}function Nr(e,t,a,n){const o=Ut,l=lt[t].eye[0],i=[[1119264,1643802,2299672,1318693,2628377,1643813,2758676,1382173][t],o+24],r=[[2700875,4530985,4665386,2184520,6633252,4468837,8404004,7808033][t],o+15];for(const c of[1,-1]){const f=[[-.274,-.19],[.127,-.19],[.147,-.214],[.147,-.851],[.125,-.883]];c===1?f.push([-.143,-.883],[-.162,-.859],[-.162,n+.146],[-.178,n+.182],[-.271,n+.196],[-.287,n+.224]):f.push([-.255,-.883],[-.287,-.859]),f.push([-.287,-.214]);const u=(p,h,d)=>{const[m,v]=f[p%f.length];return[c*(l-.04+(m+.04)*h)-l,a+d,-.478+(v+.478)*h]};for(let p=0;p<f.length;p++){const h=p+1;e.quad(u(p,1,0),u(h,1,0),u(h,.99,.006),u(p,.99,.006),[fe,o]),e.quad(u(p,.99,.006),u(h,.99,.006),u(h,.976,.005),u(p,.976,.005),r),e.tri(u(0,0,.005),u(p,.976,.005),u(h,.976,.005),i)}}const s=n+.271;e.box(-.011,a+.006,s,.267,.005,.178,[fe,o+24]);for(let c=-4;c<=4;c++)e.grid(2,3,(f,u)=>[-.011+(f-.5)*.246,a+.0086+.0018*Math.sin(u*Math.PI),s+.017*c+.009*u-.023*Math.abs(f-.5)],[2171693,o+24])}function Er(e,t,a,n,o,l,i){const r=[1579552,l+F.rubber],s=[9278364,9013904,9931905,7830656,10326153,11973823,10787213,7960953][t],c=t===1||t===3||t===7?.009:.015;ge(e,a,n+.008,o+.008,c,-.016,[[.001,-.004,r],[.002,-.0025,[5987681,l+1]],[.004,0,[12895170,l+1]]],[s,l+1]);const f=(o-(t===5?.025:.042))/(i-1);for(let u=0;u<i;u++){const p=(u-(i-1)*.5)*f;e.grid(5,3,(h,d)=>{const m=1.44*Math.abs(2*h-1),v=Math.PI*(d-.5);return a(Math.sign(h-.5)*(n*.5-.013+.0044*Math.sin(m)),p+.0045*Math.cos(m)*Math.sin(v),.0034*Math.cos(m)*Math.cos(v))},r)}if(t!==5)for(const u of[-1,1])po(e,(p,h,d)=>a(p,h+u*(o*.5-.008),d),.0038,l)}function Gr(e,t){const{eye:a}=lt[t],{frontAxle:n,roof:o}=o0[t],l=Math.max(-.922,n+.51-a[2],o[0]+.086-a[2]),i=-.485*Xt(t),r=cn-a[1];Nr(e,t,r,l),e.box(0,i,l,.238,.055,.064,[fe,Ut]);for(const s of[-1,0,1]){const c=s<0,f=s>0,u=e.count,p=c?Ut:V0+32*s,h=c?.58:f?.36:.28,d=Math.cos(h),m=Math.sin(h),v=c?.09:f?.061:.108,x=c?.182:f?.128:.082,y=c?-.233:f?.064:-.083,b=r+(c?(.5*x+.004)*d+.016*m:f?.106:.127),g=l+(c?.104:f?.08:.097),M=(w,k,A)=>[y+w,b+k*d+A*m,g-k*m+A*d];if(c)for(const w of[-1,1]){const k=M(w*v*.5,-x*.5,-.014),A=M(w*v*.5,x*.5,-.014);e.quad(k,A,[A[0],r,A[2]],[k[0],r,k[2]],[fe,p])}else{const w=M(0,0,-.047),k=[y,i,l+.017];e.tube([y-.015,i,k[2]],[y+.015,i,k[2]],.019,[6119526,p+1],10),e.beam(k,w,.018,.022,[2829877,p+1]),e.beam([y,i,l+.028],M(0,0,-.036),.011,.003,[4802897,p+1]),e.tube(w,M(0,0,-.01),.014,[fe,p+F.rubber],10,.019)}Er(e,t,M,v,x,p,c?9:f?6:4),c||e.setUVFrom(u,i,l+.017)}}function Br(e,t){const a=e.count;Cr(e,t),Ir(e,t),Vr(e,t),Ur(e,t),e.scaleFrom(a,Xt(t)),Gr(e,t)}const me=[1579554,Me+F.rubber],Dt=(e,t,a)=>[D(e[0],t[0],a),D(e[1],t[1],a),D(e[2],t[2],a)];function _r(e,t){const a=ln(t),n=_n(a),{eye:o}=lt[t],l=a.p.roof[2],i=o[2]+.14,r=o[2]+.45,{start:s,edge:c}=n.rear,f=n.rear.end-.032,u=[Zo[t],Me+F.suede],p=[[2370880,3220269,4796458,2240820,5650476,3156545][t],ze+(t===1||t===5?2:t===2||t===4?15:F.suede)],h=x=>ve(x,o),d=(x,y,b,g)=>e.grid(x,y,(M,w)=>h(b(M,w)),g),m=x=>U(f,f-.183,x);return{batch:e,model:t,body:a,glass:n,start:i,front:r,back:l,header:s,end:f,edge:c,lining:u,panel:p,at:h,grid:d,fade:m,deck:(x,y,b=0)=>n.base(x,y,.007+.014*m(x)+b)}}function Or(e){const{model:t,glass:a,start:n,back:o,header:l,edge:i,grid:r,lining:s,end:c,fade:f,deck:u}=e,p=v=>i*(2*v-1),h=(v,x)=>t===2?.027-.015*U(o-.154,o,v):Jo(t,v,x),d=(v,x)=>a.pane(v,x,-h(v,x)),{columns:m}=a.rear;r(m,8,(v,x)=>d(D(n,o,x),p(v)),s),r(m,3,(v,x)=>a.pane(D(o,l,x),p(v),D(-h(o,p(v)),-.005,x)),me),r(m,2,(v,x)=>Dt(a.pane(c,p(v),-.005),u(c,p(v)),x),me);for(const v of[-1,1]){const{split:x,post:y,closing:b,end:g,low:M,high:w,frame:k}=J0(e.body,a,v),A=(R,I)=>{const L=a.pane(R,v*D(i,1,I)),j=U(o,l,R),N=Math.sin(Math.PI*I)*f(R)*j,Y=.017*I**4*U(g-.09,g+.1,R);return L[0]-=v*(N*(t===1||t===5?.026:.012)+Y),L[1]-=D(h(o,D(i,1,I)),.005+.022*f(R)*I,j)+.011*N,L};r(8,8,(R,I)=>d(D(n,o,R),v*D(i,1,I)),s);const S=(R,I,L,j)=>{for(const[N,Y,K]of[[o,l,2],[l,c,20]])r(K,L,(G,_)=>A(D(N,Y,G),D(R,I,_)),j)};S(0,.086,1,me),S(.086,.154,1,[t===2||t===4?11971231:5857395,Me+1]),S(.154,.186,1,[fe,Me+F.cavity]),S(.186,1,7,e.panel);const z=R=>u(R,v*.93),q=R=>R<o?d(R,v):A(R,1),P=(R,I)=>k(R,I,-.008);for(const[R,I,L]of[[n,x,8],[x,y,3],[y,b,10]]){const j=N=>D(R,I,N);r(L,2,(N,Y)=>Dt(q(j(N)),P(j(N),1),Y),s),r(L,1,(N,Y)=>P(j(N),D(w,1,Y)),me),r(L,1,(N,Y)=>P(j(N),M*Y),me),r(L,3,(N,Y)=>Dt(P(j(N),0),z(j(N)),Y),e.panel)}r(6,7,(R,I)=>k(D(x,y,R),I,-.008-.023*Math.sin(Math.PI*R)),s);const T=(R,I)=>Dt(z(R),q(R),I);r(6,3,(R,I)=>Dt(P(b,R),T(b,R),I),s),r(16,6,(R,I)=>T(D(b,c,R),I),e.panel),r(24,4,(R,I)=>{const L=D(y,c,R),j=q(L),N=Math.PI*I*.5,Y=.008*(.6+.4*f(L));return j[0]-=v*Y*(1-Math.sin(N)),j[1]-=Y*(1-Math.cos(N)),j},[t===2||t===4?3942434:1645862,Me+15]),r(8,2,(R,I)=>Dt(A(c,R),u(c,v*D(i,.93,R)),I),me),r(14,3,(R,I)=>{const L=z(D(n,e.front+.06,R));return L[1]-=.338*I,L[0]-=v*.038*I,L},e.panel)}}function Hr(e){const{deck:t,front:a,end:n,grid:o,model:l,panel:i}=e,r=l===2,s=(c,f,u=0)=>{const p=.744*(2*c-1),h=U(.75,.6,Math.abs(p));return t(a+.172*f+.036*p*p,p,u+.018*Math.sin(Math.PI*f)*h)};o(32,12,(c,f)=>s(c,f),i),o(32,4,(c,f)=>s(c,.787+.116*f,.0012+.0016*Math.sin(Math.PI*f)),me),o(32,3,(c,f)=>s(c,.82+.052*f,.0034+.0015*Math.sin(Math.PI*f)),[l===0?2438994:r?8475960:9589298,ze+15]);for(let c=0;c<143;c++)o(1,1,(f,u)=>s(.032+.00655*c+.0038*f,.742+.011*u,.0015),[pe[l],ze+15]);if(r){const c=(u,p,h)=>{const d=2*u-1,m=1-.128*(2*p-1)**8;return t(a+.194+.323*p,.199*d*m,h+.011*(1-d**6)*Math.sin(Math.PI*p))};o(16,8,(u,p)=>c(u,p,.002),me);const f=e.at([0,0,0]);e.batch.grid(16,8,(u,p)=>e.at(c(.026+.948*u,.028+.944*p,.0035)),[5650221,F.quilt],u=>[u[0]-f[0],u[2]-f[2]]);for(const u of[0,1])o(12,2,(p,h)=>c(.013+p*.974,.016+.961*u+.009*h,.0039),[9529154,15]),o(10,2,(p,h)=>c(.013+u*.961+.009*h,.016+.968*p,.0039),[9529154,15])}else if(l===4)for(let c=0;c<6;c++)o(12,4,(f,u)=>{const p=Math.sin(Math.PI*u);return t(a+.214+.045*(c+u),.192*(2*f-1),.002+.009*p*(1-(2*f-1)**6))},[5714726,ze+15]);else{const c=(f,u,p)=>{const h=.013*Math.max(0,1-5*Math.min(u,1-u))**2;return t(a+.423+.056*u,(.091-h)*(2*f-1),p)};o(8,8,(f,u)=>c(f,u,.002),[fe,F.cavity]);for(const f of[0,1])o(4,4,(u,p)=>c(f*.948+.052*u,p,.002+.003*Math.sin(Math.PI*u)),[4475223,1]);o(6,4,(f,u)=>c(.055+.89*f,.096+.337*u,.003+.009*Math.sin(Math.PI*u)),[5791345,1]),o(4,2,(f,u)=>c(.16+.68*f,.526+.319*u,.003),[1316896,ze])}for(const c of[-1,1]){const f=(u,p,h)=>t(n-.195+.049*p,c*(.126+.332*u),h);o(10,3,(u,p)=>f(u,p,.002),[fe,F.cavity]);for(const u of[0,1])o(10,2,(p,h)=>f(p,u*.93+.07*h,.002+.0019*Math.sin(Math.PI*h)),[4474710,1]);for(let u=0;u<4;u++)o(10,1,(p,h)=>f(.018+.964*p,.117+.224*u+h*.085,.0036),r?[6709339,1]:[4672864,ze])}}function Os(e,t,a,n){const o=cn-lt[t].eye[1]+.047,l=(r,s,c=0)=>{const f=a(r),u=2*r-1,p=Math.min(s/.019,1)*Math.PI/2;return f[0]+=u*.019*U(.13,.39,s),f[1]-=s,f[2]+=.014*u**4*U(0,.041,s)-.009*Math.sin(p)-c,f},i=(r,s)=>l(r,(a(r)[1]-o)*s*s);e.grid(12,10,i,n);for(const r of[0,1])e.grid(3,7,(s,c)=>{const f=i(r,c);return f[0]+=(2*r-1)*.061*s,f[2]+=.095*s*s,f},me),e.grid(1,9,(s,c)=>l(.061+.862*r+.017*s,.026+.375*c,.0016),me);if(!Bn(t)){const r=(s,c,f)=>l(.5+.402*(s-.5)*(1-.1*(2*c-1)**6),.052+.023*c,f);e.grid(6,4,(s,c)=>r(s,c,.002),[fe,F.cavity]),e.grid(6,3,(s,c)=>r(.038+.924*s,.077+.43*c,.003+.002*Math.sin(Math.PI*c)),[t===2?9532500:5526883,1]),e.grid(12,1,(s,c)=>l(.078+.844*s,.114+.002*c,.0016),me)}return l}function $r(e){const{deck:t,front:a,end:n,grid:o,model:l,panel:i}=e,r=[[2107193,2367271,3548450,1647398,4073761,2499120][l],ze+(l===1||l===5?2:l===0||l===3?F.suede:15)];o(32,20,(c,f)=>t(D(a,n,f),.93*(2*c-1)),r),o(32,5,(c,f)=>t(D(a-.092,a,f),.93*(2*c-1),-.011),[1579557,ze+15]);const s=(c,f,u=0)=>{const p=.111+.026*U(.56,1,f);return t(D(e.start,a,f),(2*c-1)*p,-.011+u+.007*Math.sin(Math.PI*c))};o(12,8,(c,f)=>s(c,f),i),Os(e.batch,l,c=>e.at(s(c,0)),i);for(const c of[.065,.913])o(1,8,(f,u)=>s(c+.022*f,u,.001),me),o(1,8,(f,u)=>s(c+.007+.008*f,u,.0014),[pe[l],ze+15]);o(32,4,(c,f)=>{const u=t(a,.93*(2*c-1));return u[1]-=.237*f,u[2]-=.022*Math.sin(Math.PI*f),u},i);for(const c of[-1,1])o(16,5,(f,u)=>t(D(a,n,f),c*(.736+.19*u),.014*Math.sin(u*Math.PI)*e.fade(D(a,n,f))),i),o(12,1,(f,u)=>t(D(a,n-.187,f),c*(.747+.005*u),.005),[pe[l],ze+15])}function Yr(e){const{model:t,deck:a,grid:n}=e,o=t===2||t===4,l=t===4?1.144:o?1.012:.995;for(const i of[-1,1]){const r=i*(t===4?.394:o?.416:.437),[s,c,f]=a(l,r),p=((S,z,q)=>(z[1]-S[1])/(z[q]-S[q]))(a(l-.07,r),a(l+.07,r),2),h=t===4?.134:o?.127:.099,d=t===4?.077:o?.087:.099,m=1.05*h*r/s,v=a(l,r-m),x=a(l,r+m),y=(x[1]-v[1]-p*(x[2]-v[2]))/(x[0]-v[0]),b=Math.max(0,v[1]-c+(s-v[0])*y+(f-v[2])*p),g=(S,z,q)=>[s+h*S,c+b+p*d*z+y*h*S+q,f+d*z],M=(S,z,q)=>g(Math.cos(C*S)*z,Math.sin(C*S)*z,q),w=(S,z,q,P,T)=>n(36,1,(R,I)=>M(R,D(S,z,I),D(q,P,I)),T),k=[t===2?11635290:t===4?9341572:4805481,1];w(1.072,1.044,-b-.005,.004,me),w(1.044,1,.004,.007,[3027773,1]),w(1,.978,.007,.011,ye),w(.978,.916,.011,.013,k),w(.916,.896,.013,.011,ye),w(.896,.843,.011,.006,me),w(.843,.001,.006,.012,[1513765,ze+24]);const A=t===4?6:o?8:11;for(let S=-A;S<=A;S++){const z=.777*S/A;n(6,2,(q,P)=>{const T=z+(P-.5)*.415/A,R=(2*q-1)*Math.sqrt(.835**2-T*T);return g(R,T,.0078+.005*(1-T*T-R*R)+.0017*Math.sin(Math.PI*P))},o?[t===2?7363912:4606033,1]:[3554380,ze])}if(o)for(const S of[-.31,.31])n(3,4,(z,q)=>g(S+.028*(z-.5),(q-.5)*1.62,.014+.002*Math.sin(Math.PI*z)),ye);else{w(.259,.233,.012,.017,me),w(.233,.209,.017,.019,ye),w(.209,.001,.019,.022,[2435384,2]);for(const S of[.125,.375,.625,.875]){const z=M(S,.936,.012);e.batch.tube(e.at(z),e.at([z[0],z[1]+.001,z[2]]),.0022,me,6)}}}}function Xr(e){const{deck:t,front:a,grid:n}=e,o=(s,c,f=0)=>{const u=.905*(2*s-1);return t(a+.089*c,u,f+(.029+.016*u*u)*Math.sin(Math.PI*c)**.72)};n(32,10,(s,c)=>o(s,c),Ce),n(32,2,(s,c)=>o(s,.127+.055*c,.001),ye),n(32,2,(s,c)=>o(s,.202+.021*c,.001),[pe[e.model],ze+15]),n(32,3,(s,c)=>o(s,.415+.227*c,.001),me);const l=e.model===5,i=(s,c,f)=>{const u=.026*(2*c-1)**12;return t(a+.134+.399*c,(s*2-1)*(.601-.092*c-u),f)};n(20,12,(s,c)=>i(s,c,.002),me),n(20,12,(s,c)=>i(.009+.982*s,.019+.961*c,.006),[l?2631218:2696745,2]);for(const s of[0,1])n(18,3,(c,f)=>i(.018+.964*c,.024+.932*s+.02*f,.0065+.002*Math.sin(Math.PI*f)),[6316394,1]),n(12,3,(c,f)=>i(.011+.969*s+.009*f,.044+.91*c,.0065+.002*Math.sin(Math.PI*f)),[6316394,1]);const r=(s,c,f)=>i(.5+(s-.5)*(l?.038+.036*c:.026+.046*(1-c)),.057+.889*c,.0072+f+.012*Math.sin(Math.PI*s)*Math.sin(Math.PI*c));n(8,8,(s,c)=>r(.091+s*.818,c,0),Ce);for(const s of[0,1])n(2,8,(c,f)=>r(s*.909+c*.091,f,0),[5724257,1]);n(2,8,(s,c)=>r(.446+.108*s,c,7e-4),[pe[e.model],15]);for(const s of[-1,1]){const c=(u,p,h)=>i(.5+s*(.064+.365*u),.115+.771*p,h);n(8,6,(u,p)=>c(u,p,.007),[fe,F.cavity]);for(const u of[0,1])n(8,3,(p,h)=>c(.972*u+.028*h,p,.007+.007*Math.sin(Math.PI*h)),[4145481,1]),n(8,2,(p,h)=>c(p,.979*u+.021*h,.007+.004*Math.sin(Math.PI*h)),[2369073,F.rubber]);const f=l?6:9;for(let u=0;u<f;u++){const p=(h,d,m)=>c(.034+.932*h,l?.026+.14*u+.134*h+.106*d:.042+.105*u+.074*d,.019-.011*d+.002*Math.sin(Math.PI*d)+m);n(7,3,(h,d)=>p(h,d,0),[l?4474204:5326151,1]),n(7,1,(h,d)=>p(h,0,-.012*d),me),n(7,2,(h,d)=>p(h,.095*d,5e-4+.001*Math.sin(Math.PI*d)),ye);for(const h of[0,1])n(3,1,(d,m)=>p(h,d,(-.012+.011*d)*m),me)}for(const u of[.083,.501,.917]){const p=i(.5+s*.462,u,.006),h=d=>e.at([p[0],p[1]+d,p[2]]);e.batch.tube(h(-5e-4),h(.002),.009,me,10,.008),e.batch.tube(h(.002),h(.004),.0067,ye,8,.0059),e.batch.tube(h(.004),h(.0045),.003,me,6)}}}function Zr(e){const{batch:t,deck:a,at:n}=e,o=(f,u,p,h,d)=>{const m=Je(ve(u,f)),v=Je(ft(m,Math.abs(m[1])<.98?[0,1,0]:[0,0,1])),x=ft(m,v);t.grid(18,1,(y,b)=>{const g=Dt(f,u,b),M=D(p,h,b),w=M*Math.cos(C*y),k=M*Math.sin(C*y);for(let A=0;A<3;A++)g[A]+=w*v[A]+k*x[A];return g},d)},l=(f,u,p)=>{const h=m=>n(a(f,u,m)),d=h(p+.015);o(h(-.018),h(.008),.079,.073,me),o(h(.008),h(.016),.073,.067,[3554624,1]),o(h(.016),h(.017),.067,.05,Ce),o(h(.017),d,.05,.036,[3693399,1]),o(d,h(p+.018),.036,.013,[5662048,1]),t.tube(h(p+.017),h(p+.023),.015,ye,6),t.tube(h(p+.023),h(p+.024),.007,me,6);for(let m=0;m<4;m++){const v=x=>{const y=h(x),b=C*(m+.5)/4;return y[0]+=.0585*Math.cos(b),y[2]+=.0585*Math.sin(b),y};t.tube(v(.016),v(.022),.0058,ye,6,.0048)}return h(p)},i=l(1.405,0,.041),r=l(.789,-.674,.082),s=l(.789,.674,.082);for(const[f,u]of[[r,s],[r,i],[s,i]]){const p=(h,d,m,v,x=m)=>o(Dt(f,u,h),Dt(f,u,d),m,x,v);p(0,1,.017,[2990468,1]);for(const h of[.096,.846])p(h,h+.01,.017,ye,.021),p(h+.01,h+.048,.021,Ce),p(h+.048,h+.058,.021,ye,.017),p(h+.016,h+.021,.0215,[7307899,1]),p(h+.036,h+.041,.0215,[7307899,1])}const c=(f,u,p)=>a(e.front+.05+.105*u,(f*2-1)*.732,p+.01*Math.sin(Math.PI*u));e.grid(28,6,(f,u)=>c(f,u,.001),[2370353,F.suede]),e.grid(28,2,(f,u)=>c(f,.71+.051*u,.002),[3753796,15]),e.grid(28,2,(f,u)=>c(f,.72+.011*u,.0026),[5413767,15])}function Jr(e,t,a){for(const l of[-.53,-.17,.17,.53]){const i=t.top(.686,l/(1.125*t.width(.686)),.035)[1],r=(s,c,f,u,p,h)=>e.grid(20,3,(d,m)=>{const v=D(f,u,m)+p*Math.sin(Math.PI*m);return ve([l+v*Math.cos(C*d),i+D(s,c,m),.686+v*Math.sin(C*d)],a)},h);r(.015,.023,.036,.03,.001,[5658211,1]),r(.023,.035,.03,.025,.0024,me),r(.035,.038,.025,.0233,.0014,ye)}const o=(l,i,r)=>{const s=2*l-1,c=D(.751,.948-.092*s**4,i),f=.006*Math.sin(i*Math.PI)+.003*Math.sin(Math.PI*s)**2;return ve(t.top(c,.59*s,.039+f+r),a)};e.grid(40,8,(l,i)=>o(l,i,0),[2630441,15]);for(const l of[0,1])e.grid(40,2,(i,r)=>o(i,l,-.012*r),me),e.grid(10,2,(i,r)=>o(l,i,-.012*r),me),e.grid(40,3,(i,r)=>o(i,.974*l+.026*r,.001+.0015*Math.sin(r*Math.PI)),[5320740,15]);for(let l=0;l<136;l++){const i=(l+.2)/136;e.quad(o(i,.921,7e-4),o(i+.0047,.921,7e-4),o(i+.0047,.929,7e-4),o(i,.929,7e-4),[14135168,F.suede])}}function Kr(e,t,a){const n=(o,l,i)=>{const r=.096-.016*l-.017*(2*l-1)**8,s=.466+.438*l;return ve(t.top(s,(o*2-1)*r,.019+.013*Math.sin(Math.PI*l)+i),a)};e.grid(10,16,(o,l)=>n(o,l,0),[1776932,F.rubber]);for(const o of[0,1]){e.grid(16,2,(l,i)=>n(o,l,-.018*i),me),e.grid(10,2,(l,i)=>n(l,o,-.007*i),me),e.grid(16,3,(l,i)=>n(.902*o+.098*i,l,.004*Math.sin(Math.PI*i)),[5527396,1]),e.grid(16,1,(l,i)=>n(.108+.767*o+.017*i,l,8e-4),[11256876,15]);for(const l of[.074,.926]){const i=r=>n(.188+.624*o,l,r);e.tube(i(-.001),i(.002),.0065,ye,8,.0054),e.tube(i(.002),i(.0025),.0029,me,6)}}e.grid(8,12,(o,l)=>n(.179+.642*o,.139+l*.722,.002),[fe,F.cavity]);for(let o=0;o<8;o++){const l=(i,r,s)=>n(.189+i*.622,.161+o*.085+.056*r,.008-.005*r+s+.0018*Math.sin(Math.PI*r));e.grid(6,3,(i,r)=>l(i,r,0),Ce),e.grid(6,1,(i,r)=>l(i,0,-.006*r),[4080464,1])}}function Qr(e,t){const a=ln(t),{back:n,edge:o}=Z0(a),{eye:l}=lt[t],i=t===6,r=i?[7812386,15]:Ce,s=i?[15778185,15]:[14745352,15],c=(v,x,y)=>{const b=a.top(n,o(n)*(2*v-1));return ve([b[0],b[1]-x,b[2]-y],l)};e.grid(32,6,(v,x)=>c(v,x*.36,.016+.013*Math.sin(Math.PI*x)),r),e.grid(32,8,(v,x)=>c(v,.009-.014*Math.sin(Math.PI*x),.022*x-.002),r),e.grid(32,1,(v,x)=>c(v,.021+.004*x,.021),s),e.grid(32,1,(v,x)=>c(v,.032+.007*x,.023),ye);const f=v=>{const x=c(.5,.031,0);return x[0]+=.109*(2*v-1),x[1]-=.016*(2*v-1)**6,x[2]=.176+.011*(2*v-1)**4,x},u=(v,x,y=0)=>{const b=Dt(f(v),c(.385+.23*v,.025,.013),x);return b[1]+=y+.008*Math.sin(Math.PI*x),b};e.grid(12,6,(v,x)=>u(v,x),r);for(const v of[0,1])e.grid(6,3,(x,y)=>u(v,x,-.118*y),me),e.grid(6,1,(x,y)=>u(.081+.824*v+.014*y,x,.002),s);const p=Os(e,t,f,r),[h,d,m]=p(.5,.104,.006);if(i){Jr(e,a,l),e.tube([h,d,m+.011],[h,d,m],.057,[1513765,ze+24],28),e.ring([h,d,m-.002],.058,.054,ye,32);for(let v=-5;v<=5;v++){const x=.008*v;e.box(h,d+x,m-.002,2*Math.sqrt(.05**2-x**2),.003,.003,ye)}}else{Kr(e,a,l),e.box(h,d,m,.179,.091,.013,[fe,ze+F.cavity]);for(let v=-5;v<=5;v++){const x=h+v*.014;e.beam([x-.01,d-.037,m-.009],[x+.01,d+.037,m-.009],.008,.005,[5198434,1])}}}function e2(e,t){if(Bn(t))return Qr(e,t);const a=_r(e,t);Or(a),$r(a),t===1||t===5?Xr(a):t===3?Zr(a):(Hr(a),Yr(a))}const w0=[{side:2174276,pad:2700878,welt:2839418,thread:9298413,back:1383206,neck:.68,ribs:3},{side:2695722,pad:5513771,welt:13708835,thread:15092019,back:2368553,neck:.701,ribs:0},{side:4599335,pad:5256492,welt:7817530,thread:15314784,back:3153953,neck:.716,ribs:0},{side:2043955,pad:1780012,welt:1253668,thread:7530428,back:1186850,neck:.748,ribs:2},{side:5714215,pad:7027501,welt:12343335,thread:16763536,back:4072993,neck:.74,ribs:5},{side:3352896,pad:3747403,welt:9720765,thread:13941496,back:1906983,neck:.742,ribs:3},{side:8535592,pad:9455662,welt:16177065,thread:16109738,back:7812386,neck:.696,ribs:5},{side:2303278,pad:2434861,welt:14745352,thread:16073772,back:1513762,neck:.699,ribs:3}];function t2(e){return e===4?3283732:e<6?w0[e].thread:0}const Tn=15,$0=24,p0=[1250332,F.cavity],In=10,Hs=10,$s=e=>t=>[t[0]-e,t[1]+t[2]*.32],d0=e=>e*(1.38-.38*e);function n2(e,t,a,n,o,l,i,r){const s=t===5,c=o(0,a)[0],f=$s(c),u=s?18:9;for(const d of[-1,1])for(const m of[o,l])e.grid(m===o?2:1,In,(v,x)=>m(d*(.9+v*.1),D(a,n,d0(x))),m===o?i:r,f);const p=[s?9932425:10725036,1],h=(d,m,v)=>{for(const x of[0,1])e.grid(u,d,(y,b)=>m(y,x,b),v,f),e.grid(In,d,(y,b)=>m(x,y,b),v,f)};for(const d of s?[1]:[-1,1]){const m=(v,x,y,b,g)=>{const M=2*v-1,w=2*x-1,k=M*(1-.087*w**6),A=w*(1-.135*M**6),S=(s?.018*k*k:.024*k)+A*((t===7?.05:.072)-.016*y),z=(t===7?.566:.59)+S,q=s?k*(.71-.038*A-.078*y):.438+.037*A+k*((t===3?.231:.307)+.056*A-.059*y),P=(g?l:o)(d*D(.9*(s?M:v),q,b),D(D(a,n,d0(x)),z,b));return P[2]+=(g?.002:-.004)*Math.sin(Math.PI*y),P};for(const v of[!1,!0])h(3,(x,y,b)=>m(x,y,0,b,v),v?r:i),h(1,(x,y,b)=>m(x,y,b*.17,1,v),p0),h(3,(x,y,b)=>m(x,y,.17+.83*b,1,v),v?r:p);h(1,(v,x,y)=>{const b=m(v,x,1,1,!1),g=m(v,x,1,1,!0);return[D(b[0],g[0],y),D(b[1],g[1],y),D(b[2],g[2],y)]},p0)}}function gn(e,t,a,n,o,l){let i=0,r;const s=t.map(f=>{const u=a(n,f),p=Je(ve(a(n+.001,f),a(n-.001,f)));return r&&(i+=Math.hypot(...ve(u,r))),r=u,{p:u,across:p,length:i}});let c=1;for(let f=.004;f<i-.008;f+=.0056){for(;c+1<s.length&&s[c].length<f+.0019;)c++;const u=s[c-1],p=s[c],h=ve(p.p,u.p),d=Je(ft(h,p.across)),m=[l,F.suede],v=(x,y)=>{const b=(f+.00385*y-u.length)/(p.length-u.length),g=(x-.5+(y-.5)*.28)*85e-5,M=o*(41e-5+37e-5*Math.sin(Math.PI*y)),w=[0,0,0];for(let k=0;k<3;k++)w[k]=u.p[k]+h[k]*b+g*D(u.across[k],p.across[k],b)+d[k]*M;return w};u.p[1]>-.164?e.grid(1,2,v,m):e.quad(v(0,0),v(1,0),v(1,1),v(0,1),m)}}function o2(e,t,a,n,o,l,i,r,s){const c=w0[t],f=[3,3,4,1,5,4,7,3][t],u=Hs,p=f===1?8:4,h=Array.from({length:u+1},(b,g)=>g/u),d=b=>.126+.017*U(.03,.72,b)-.008*b**6,m=(b,g)=>{const M=Math.abs(Math.sin(Math.PI*f*(b+1)*.5)),w=Math.sin(Math.PI*g),k=D(.009,.036,g)-.032*g**12+.014*b*b,A=(t===1?.005:.012)*M*(.36+.64*w),S=.084-.509*g+b*b*(.038*g-.022);return[a+d(g)*b,o+k+A,S]},v=(b,g)=>{const M=g*(.48+.52*g);return[D(b[0],a,.027*M),D(b[1],n+.079,M),b[2]-.011*Math.sin(Math.PI*g)]},x=(b,g,M)=>{for(const w of[0,1])e.grid(b,w||b===8?3:1,(k,A)=>v(g(k,w),A),M)},y=t===2?[c.pad,vt+$0]:i;for(let b=0;b<f;b++){const g=(M,w)=>m(2*(b+M)/f-1,w);e.grid(p,u,g,y,M=>[M[0]-a,M[2]]),x(p,g,r)}for(const b of[-1,1]){const g=(M,w)=>{const k=m(b,w),A=(l(b)?.205:.223)-.018*w**6,S=Math.sin(Math.PI*.846*M),z=(t===6?.06:t===7||t===3?.097:.084)*(.54+.55*Math.sin(Math.PI*w));return k[0]=D(k[0],a+b*A,M),k[1]+=S*z,k[2]+=.016*M**3*w**2,k};e.grid(8,u,g,r),x(8,g,r),e.grid(u,3,(M,w)=>v(g(1,M),w),s),e.grid(2,u,(M,w)=>{const k=g(.598+.054*M,w);return k[1]+=8e-4+.00145*Math.sin(Math.PI*M),k},[c.welt,Tn]),gn(e,h,g,.5,-b,c.thread),(t===2||t===4)&&gn(e,h,g,.75,-b,c.thread),e.box(a+b*.141,n+.049,-.095,.038,.098,.493,fe)}return m}function s2(e,t,a,n){const o=w0[t],{neck:l,ribs:i}=o,r=[2,0,2,2,5,3,5,3][t],s=t===1||t===5||t===7,c=t===3||t===5||t===7,f=t===1||t===2,u=[o.back,s?2:Tn],p=[o.side,t===3||t===7?F.suede:Tn],h=[p[0],vt+p[1]],d=[o.pad,f?F.quilt:vt+(t===3?F.suede:t===6?Tn:$0)],m=ve(a.crown,n),v=cn-n[1],x=v+(s?.133:.183),y=a.x-n[0],b=t===6,g=V=>b&&a.x*V>0,M=(V,Z,Q=0)=>{const te=ve(a.point(V,Z,Q),n),Ae=te[0]-y,se=g(Ae)?.884:.977;te[0]=y+Ae*D(se,1,U(.18,.48,Z));const ae=U(.71,0,Z)*(b?.066:.052),Ee=U(0,.54,Z)*(1-U(.54,.815,Z)),qt=Math.sin(Math.PI*Math.min(1,Z/.47))**2,Ye=Math.abs(Math.cos(2*Math.PI*V));return te[2]+=ae*(1-.54*Math.max(0,Math.sin(2*Math.PI*V)))+Ee*(.021+.011*Ye)+.009*qt,te},w=V=>{const Z=U(.49,.774,V),Q=U(.895,1,V),te=t===5?.026*Math.sin(Math.PI*Z):0,Ae=D(s?.108:.114,s?.128:.135,U(.06,.48,V));return D(Ae,b?.158:s?.176:.163,Z)-te-.017*Q},k=V=>(.00195+.00285*U(.52,.8,V))*(t===2?.74:1),A=V=>w(V)-k(V),S=c?.433:l,z=i?i*Math.max(4,Math.ceil((c?10:17)/i)):18,q=r?Math.max(4,Math.ceil(8/r))*r:8,P=r>=3?q/2:q,T=13,R=V=>D(l,1,V*(1.39-.39*V)),I=V=>S*(i?V:V*(1.49-.49*V)),L=I((z-4)/z),j=Array.from({length:P},(V,Z)=>Z/P-1);for(let V=0;V<=z;V++)j.push(I(V/z));if(c)for(let V=1;V<=In;V++)j.push(D(S,l,d0(V/In)));for(let V=1;V<=T;V++)j.push(R(V/T));const N=V=>Math.abs(Math.sin(Math.PI*V)),Y=V=>D(s?.052:b?.041:.043,0,U(.43,.727,V)),K=(V,Z)=>{const Q=M(.75+A(Z)*V*(1.26-.26*V*V),Z),te=Math.abs(V),Ae=f&&Z>L?N((Z-L)/(l-L)):N(i*Z/S),se=1-U(.94,1,Z),ae=1-U(.72,.916,te),Ee=Z<l?.004+(b||f?.009:.015)*(Z<S?Ae:0):.0048,qt=U(0,.033,Math.abs(Z-l)),Ye=Y(Z)*U(.875,1,te);return Q[2]-=se*(.001+Ye+Ee*ae*qt+.0013*Math.sin(Math.PI*te)-.006*(1-qt)*ae),Q},G=(V,Z)=>M(.25-A(Z)*V,Z),_=(V,Z,Q)=>{const te=w(Q)+k(Q),Ae=M(.75+V*D(te,.25,Z),Q),se=Math.sin(Math.PI*Z),ae=D(s?.079:b?.054:.065,.007,U(.465,.752,Q)),Ee=.79+.16*U(0,.39,Q);return Ae[2]-=(ae*se*Ee+(.001+Y(Q))*(1-Z))*(1-U(.94,1,Q)),Ae},Ve=(V,Z,Q)=>{const te=1-U(.94,1,Q),Ae=M(.75+V*(w(Q)+k(Q)*(2*Z-1)),Q,te*.0023*Math.sin(Math.PI*Z));return Ae[2]-=te*(.001+Y(Q)),Ae},H=b?.111:.097,$=(M(.75,0)[1]-x+.012)*(.114/.412),X=Array.from({length:P+1},(V,Z)=>{const Q=Z/P,te=Math.sin(Math.PI*Q);return{taper:.054*Q*Q+.052*te*Math.sin(2*Math.PI*Q),depth:H*Q+($-H)*te/Math.PI}}),re=(V,Z,Q)=>{const te=V(Z,0),Ae=V===K?1-U(.72,.9,Math.abs(Z)):0,se=(b?.012:.017)*N(r*Q)*Ae,ae=Math.min(P-1,Math.floor(Q*P)),Ee=Q*P-ae,Ye=g(te[0]-y)?D(Math.max(0,X[ae].taper),Math.max(0,X[ae+1].taper),Ee):D(X[ae].taper,X[ae+1].taper,Ee),Pn=te[2]-D(X[ae].depth,X[ae+1].depth,Ee)-se;return[D(te[0],y,Ye),D(te[1],x-.012,Q),Pn]},ke=(V,Z,Q,te=!1)=>{const Ae=Z===K&&t<6,se=Ae?[p[0],m1+p[1]]:Z===K?h:Q,ae=we=>te?2*we-1:we,Ee=Q===h?(we,Se)=>[Se*(.034+.109*U(.103,.209,m[1]-we[1])),we[1]+we[2]*.32]:$s(y),qt=(we,Se,Zt,fn)=>{const go=fn?P:Se;if(Z!==K)return e.grid(V,go,we,Q,Ee);const k0=(Jt,jt,A0)=>e.grid(18,jt-Jt,(Qs,e1)=>we(.05+.9*Qs,D(Jt,jt,e1)/Se),A0,Ee),mo=[o.pad,vt+$0];if(f&&!fn)k0(0,Se-4,Q),k0(Se-4,Se,t===2?mo:h);else{const Jt=Se/Math.max(1,Zt);for(let jt=0;jt<Se;jt+=Jt)k0(jt,jt+Jt,t===2?mo:Q)}for(const Jt of[0,.95])e.grid(2,go,(jt,A0)=>we(Jt+jt*.05,A0),p)};qt((we,Se)=>re(Z,ae(we),Se),q,r,!0),qt((we,Se)=>Z(ae(we),I(Se)),z,i,!1),c&&!te&&e.grid(V,In,(we,Se)=>Z(we,D(S,l,d0(Se))),Q,Ee);const Ye=Z===K?V+2:V,Pn=we=>{if(Z!==K)return ae(we);const Se=(we-.5)*2.2;return(Se+Rt(Se,-.9,.9))*.5};e.grid(Ye,T,(we,Se)=>Z(Pn(we),R(Se)),se,Ae?(we,Se,Zt)=>[.5-Pn(Se)/.395,(R(Zt)-.809)/.071]:Ee);const M0=(we,Se)=>{const Zt=Z(Pn(we),1),fn=1-Se*(.27+.62*Se);return[D(m[0],Zt[0],fn),D(m[1],Zt[1],fn**7),D(m[2],Zt[2],fn)]};e.grid(Ye,4,M0,p);for(let we=0;we<Ye;we++)e.tri(M0(we/Ye,1),M0((we+1)/Ye,1),m,p)};ke(20,K,d,!0),ke(c?20:10,G,u,!0),c&&n2(e,t,S,l,K,G,d,u);for(const V of[-1,1]){ke(3,(se,ae)=>M(.25-V*D(A(ae),.25,se),ae),u),ke(8,(se,ae)=>_(V,se,ae),h),ke(t===2?4:3,(se,ae)=>Ve(V,se,ae),[o.welt,Tn]);const Z=(se,ae)=>_(V,se,ae),Q=(se,ae)=>ae<0?re(Z,se,-ae):Z(se,ae),te=(se,ae)=>ae<0?re(K,V*se,-ae):K(V*se,ae);e.grid(8,1,(se,ae)=>{const Ee=Q(se,0),qt=Je(ft(ve(Q(se,.001),Q(se,-.001)),ve(Q(se+.001,0),Q(se-.001,0))));for(let Ye=0;Ye<3;Ye++)Ee[Ye]+=qt[Ye]*V*31e-5;return Ee[1]+=.0013*(ae-.5),Ee},[o.back,F.rubber]),gn(e,j,Q,.125,V,o.thread),(t===2||t===4||t===7)&&gn(e,j,Q,.25,V,o.thread);const Ae=j.length-T-1;gn(e,j.slice(0,Ae+1),Q,.625,V,o.thread),!b&&t!==7&&gn(e,j.slice(Ae),te,.9,V,o.thread)}const Pe=o2(e,t,y,v,x,g,d,p,u);if(t===3)for(const V of[-1,1]){const Z=[7589037,F.webbing],Q=te=>V*(.006+.012*te);e.grid(2,q,(te,Ae)=>{const se=re(K,Q(te)/.24,Ae);return se[2]-=.001,se},Z,te=>[te[0]-y,te[1]]),e.grid(2,z,(te,Ae)=>{const se=K(Q(te)/.24,S*Ae);return se[2]-=.0015,se},Z,te=>[te[0]-y,te[1]]),e.grid(2,Hs,(te,Ae)=>{const se=Pe(Q(te)/.137,Ae);return se[1]+=.001,se},Z,te=>[te[0]-y,te[2]])}}function Eo(e,t,a,n,o,l){const i=a*.35-o[0],r=cn-o[1],s=[[1909552,8398108,3154979,1340513,4662554,7357338,4531486,12002842][t],F.webbing],c=(y,b,g,M)=>{const w=(k,A)=>{const S=Je([D(g[0],M[0],A),D(g[1],M[1],A),D(g[2],M[2],A)]),z=.047*(k-.5);return[D(y[0],b[0],A)+z*S[0],D(y[1],b[1],A)+z*S[1],D(y[2],b[2],A)+z*S[2]]};e.grid(3,6,(k,A)=>w(.046+k*.908,A),s,[0,0,.0427,Math.hypot(...ve(b,y))]);for(const k of[0,.954])e.grid(1,6,(A,S)=>w(k+A*.046,S),fe)},f=[n[0]-a*.018,n[1]-.016,n[2]];e.box(...n,.018,.054,.039,fe);const u=y=>[n[0]-a*y,n[1],n[2]];e.tube(u(.009),u(.017),.015,[3158330,F.rubber],12,.012),e.tube(u(.017),u(.021),.008,ye,8,.006),e.tube(u(.021),u(.022),.003,p0,6);const p=y=>[f[0],f[1],f[2]+.029*y];e.tube(p(-1),p(1),.0042,ye,8);for(const y of[-1,1])e.beam(u(.016),p(y),.006,.005,ye);const h=[i+a*(t===6?.223:.253),r+.078,.033],d=[i-a*.228,r+(t===1||t===5||t===7?.256:.306),-.09];e.box(...h,.018,.037,.061,fe),e.beam([i-a*.184,r+.098,.02],d,.017,.031,fe);const m=y=>Math.sign(y)*Math.abs(y)**.48,v=(y,b,g)=>[d[0]+.014*g*m(Math.cos(Math.PI*2*y)),d[1]+b,d[2]+.027*g*m(Math.sin(Math.PI*2*y))];e.grid(16,2,(y,b)=>v(y,-.029+.054*b,.91+.09*b+.045*Math.sin(Math.PI*b)),[2631730,F.rubber]),e.grid(16,1,(y,b)=>v(y,.025+.002*b,1-.107*b),[3618623,15]),e.grid(16,1,(y,b)=>v(y,.027,.893-.882*b),[2565680,F.rubber]),e.box(d[0],d[1]+.027,d[2]-.012,.019,.0045,.016,13903391),e.box(d[0],d[1]+.027,d[2]+.008,.0044,9e-4,.018,p0),e.box(d[0],d[1]+.027,d[2]-.002,.019,.001,.001,ye);const x=[0,0,1];if(l){const y=[i-.152,-.14,-.008],b=[i-.057,-.239,-.128],g=[i,d[1]-.012,-.177],M=[-.91,-.18,.34],w=[-.767,-.642,0],k=[0,-1,0];c(f,y,x,M),c(y,b,M,w),c(b,d,w,k),c(d,g,k,k),c(g,h,k,x)}else{c(f,h,x,x);const y=[D(f[0],h[0],.37),D(f[1],h[1],.37),D(f[2],h[2],.37)];e.box(...y,.009,.019,.056,fe),e.box(y[0]-a*.015,y[1]-.009,y[2],.029,.004,.023,ye)}}function a2(e,t,a,n,o){const l=cn-o[1]+.001,i=n?n.back-o[2]-.029:.426,r=[w0[t].back,F.suede,.62],s=u=>{const p=o[2]+u;return n?n.rim(p):a.base(a.station(p),1)},c=(u,p)=>{const h=D(-.2,i,p);return[(s(h)[0]-.048)*(2*u-1)-o[0],l+.054*U(.21,i,h),h]},f=(u,p)=>{const h=c(u,1),d=s(i)[1]-o[1]-(n?.16:.054);return h[1]=D(h[1],d,p),h[2]+=.021*Math.sin(Math.PI*p)*(1-(2*u-1)**4),h};e.grid(6,8,c,r),e.grid(6,4,f,r);for(const u of[0,1])e.grid(8,4,(p,h)=>{const d=c(u,p),m=s(d[2])[1]-o[1]-D(.06,n?.16:.054,U(.7,1,p));return d[1]=D(d[1],m,h),d},r)}function i2(e,t,a=!0){const n=ln(t),o=_n(n),{eye:l}=lt[t],i=Bn(t)?Z0(n):null;a2(e,t,o,i,l);for(const r of[-1,1]){if(s2(e,t,g1(n,o,r),l),i){const[f,u,p]=i.rim(i.back);Eo(e,t,r,ve([r*(f-.037),u-.028,p-.041],l),l,a&&r<0);continue}const{frame:s,split:c}=J0(n,o,r);Eo(e,t,r,ve(s(c+.018,.61,-.034),l),l,a&&r<0)}}const ht=ze,Et=[fe,ht+F.cavity],dt=[1645344,ht+F.rubber],tn=[3356222,ht],qn=[12566982,ht+1],Yt=[8027522,ht+1],Qt=[12964058,ht+3,.79],Ot=(e,t,a)=>(n,o,l)=>e(t+n,a+o,l);function r2(e,t){const a=(n,o,l)=>t(o*Math.cos(C*n),o*Math.sin(C*n),l);e.grid(12,1,(n,o)=>a(n,.0047-7e-4*o,.017+6e-4*o),qn),e.grid(12,1,(n,o)=>a(n,.004-6e-4*o,.0176-5e-4*o),Et),e.grid(12,1,(n,o)=>a(n,.0034-.00339*o,.0171+6e-4*o),Yt),e.grid(6,1,(n,o)=>a(n,.0017-.00169*o,.0178),Et)}function c2(e,t,a){const n=t===5,o=[n?16752447:16005683,ht+15],l=[n?16745247:16721192,F.webbing],i=n?.014:.0155,r=(s,c,f=0)=>{const u=Math.sin(s*Math.PI);return a(.065-.13*s+.016*u*(2*s-1),D(-.002,.008,s)-(n?.01:.008)*u+c*i,.011+.032*u+.001*(1-c*c)+f)};for(const s of[0,-.0018])e.grid(18,3,(c,f)=>r(c,2*f-1,s),l,(c,f,u)=>[2*u*i,.155*f+.0036*Math.sin(f*C)]);for(const s of[-1,1])e.grid(18,1,(c,f)=>r(c,s,-.0018*f),o);if(n){const s=Ot(a,.077,-.002);ge(e,s,.026,.04,.004,.002,[[.002,.012,dt]],[3154994,ht+15]),e.grid(1,1,(c,f)=>s(.011*c,-7e-4+.0014*f,.0125),o)}else ge(e,Ot(a,-.068,.007),.014,.037,.004,.003,[[.002,.012,dt],[.003,.009,Et]],Et);for(const s of n?[-1,1]:[1]){const c=Ot(a,s*.066,s===1?-.002:.008);ge(e,c,n?.017:.022,n?.036:.041,.0035,.002,[[6e-4,.0148,dt],[.0012,.016,Yt],[.002,.017,qn]]),e.grid(1,1,(f,u)=>c((f-.5)*(n?.013:.018),(u-.5)*(n?.032:.037),.017),[9408917,vt+1],f=>[f[1],f[2]]);for(const f of n?[0]:[-.011,.011])r2(e,Ot(c,0,f))}}function l2(e,t,a){const n=t===1,o=t===4,l=[t===6?12890519:t===2?11182999:10921642,vt+1],i=(s,c,f)=>{const u=1-U(.053,.296,s),p=t===0||t===3?U(.743,.87,s):0,h=n?.013+.004*u:D(o?.001:-.003,.02,u)+.018*p,d=(n?-.012:-.018)+.013*u+.002*s,m=.0024*(2*c-1)**4*(1-2*s),v=D(-.063,n?.047:.065,s)-(n?.001:.006)*c*s+m,x=D(d,h,c),y=.013+(n?.015:.014)*U(0,.41,s)-.002*s**8;return a(v,x,y+f)},r=(s,c,f,u,p)=>e.grid(20,1,(h,d)=>i(h,D(s,c,d),D(f,u,d)),p,h=>[h[2],h[1]]);r(0,0,-.009,-.002,dt),r(0,.108,-.002,0,Yt),r(.108,.851,0,7e-4,l),r(.851,1,7e-4,-8e-4,qn),r(1,1,-8e-4,-.009,Yt),r(1,0,-.009,-.009,dt);for(const s of[0,1]){const c=[[0,-.002],[.108,0],[.851,7e-4],[1,-8e-4]];for(let f=1;f<c.length;f++){const[u,p]=c[f-1],[h,d]=c[f];e.grid(1,1,(m,v)=>i(s,D(u,h,m),D(D(p,d,m),-.009,v)),Yt)}}if(o)e.grid(1,1,(s,c)=>i(.088+.007*s,.11+.725*c,.001),dt);else if(n){const s=Ot(a,.065,0);ge(e,s,.021,.047,.003,.003,[[.0016,.013,dt]],tn),e.grid(1,1,(c,f)=>s((c-.5)*.017,.008+.0021*f,.0134),[16728106,ht+3,.67])}}function f2(e,t,a){const n=(o,l)=>{const i=Math.floor(o/5),r=(i+o%5/4)*C*.25,s=i===0||i===3?.071:-.071,c=i<2?.0165:-.0165,f=.0153-.0012*l;return t(s+f*Math.cos(r),c+f*Math.sin(r),.01285+8e-4*l)};for(let o=0;o<20;o++){const l=(o+1)%20,i=n(o,0),r=n(l,0),s=n(o,1),c=n(l,1),f=Math.max(1,Math.round(Math.hypot(...ve(r,i))/.007)),u=(p,h,d)=>[D(p[0],h[0],d),D(p[1],h[1],d),D(p[2],h[2],d)];for(let p=0;p<f;p++){const h=(p+.16)/f,d=(p+.84)/f;e.quad(u(i,r,h),u(i,r,d),u(s,c,d),u(s,c,h),a)}}}function h2({batch:e,model:t,composite:a},n){const o=t===5||t===7,{cover:l,knee:i,stitch:r}=m0(t),s=t===1?[4793132,ht+F.suede]:t===7?i:l,c=t===3||t===6?Yt:dt,f=(p,h,d)=>{const m=t===4?.031*U(.061,.087,p)*(.5-h/.071):0;return n(p-(o?.085:a?.49:.34)*h+m,h,d)},u=o?[1579040,ht+F.suede]:[1447706,ht+F.rubber];ge(e,f,o?.196:.18,.071,t===4?.019:t===6?.017:.012,-.007,[[.001,.005,Et],[.003,.012,s],[.006,.014,t===3||t===6?qn:s],[.0075,.013,c],[.009,.009,dt],[.011,.005,Et]],u),o?c2(e,t,n):l2(e,t,f),t===4&&f2(e,f,r)}function u2(e,t){const a=(n,o,l)=>t(Math.cos(C*n)*o,Math.sin(C*n)*o,l);e.grid(20,1,(n,o)=>a(n,.017-.002*o,.004+.002*o),Et),e.grid(32,1,(n,o)=>a(n,.0145+Math.cos(16*C*n)*45e-5,.005+.005*o),Yt),e.grid(20,1,(n,o)=>a(n,.0148-.001*o,.01+.001*o),qn),e.grid(20,1,(n,o)=>a(n,.0138-.01379*o,.011),tn);for(const n of[0,.25,.5,.75])e.tri(a(n-.045,.007,.0114),a(n,.011,.0114),a(n+.045,.007,.0114),Qt)}function p2({model:e,batch:t},a,n){const o=e===1;ge(t,n,a?o?.122:.144:.052,.053,.009,-.004,[[.0013,.002,dt],[.0026,.003,o?qn:Yt],[.0042,.004,tn]],dt);const i=a?o?3:2:1;for(let r=0;r<i;r++)for(const s of a&&!o?[-.0106,.0106]:[0]){const c=(r-(i-1)*.5)*.035+(a&&!o?.013:0),f=Ot(n,c,s),u=s?.0185:.032;ge(t,f,.031,u,.0034,.003,[[.001,.005,Et],[.002,.007,tn]]);const p=(h,d,m=0)=>f(h,d,.007+.003*(1-(h/.0135)**2)+m);t.grid(4,1,(h,d)=>p(.027*(h-.5),(u-.004)*(d-.5)),tn);for(const h of[-1,1])t.grid(4,1,(d,m)=>{const v=.027*(d-.5),x=h*(u-.004)*.5;return p(v,x,-.003*m*(1-(v/.0135)**2)-.001*m)},dt);for(const h of[-1,1])t.grid(1,1,(d,m)=>p(h*(.004+8e-4*d)*(1-m*.22),(m-.5)*.007,6e-4),Qt),t.grid(1,1,(d,m)=>p((d-.5)*(h<0?.0094:.0074),h*(.0029+8e-4*m),6e-4),Qt);t.grid(1,1,(h,d)=>p((h-.5)*.0064,.0033*h-.002+8e-4*d,6e-4),Qt),t.grid(1,1,(h,d)=>p((h-.5)*.009,-.0053+8e-4*d,6e-4),Qt)}if(a&&!o){u2(t,Ot(n,-.043,0));const r=Ot(n,.056,0);ge(t,r,.014,.033,.003,.003,[[.001,.006,Et],[.002,.008,tn]],tn),t.grid(1,1,(s,c)=>r((s-.5)*.0055,.0042+c*.0037,.0083),Qt),t.grid(8,1,(s,c)=>{const f=s*Math.PI,u=.0013+7e-4*c;return r(Math.cos(f)*u,.0078+Math.sin(f)*u,.0083)},Qt),t.grid(1,1,(s,c)=>r((s-.5)*.0055,-.009+c*.0012,.0083),[9563377,ht+3,.64])}}const En=[16777215,ze+25],ce=[1579554,Me+F.rubber],Ze=[fe,Me+F.cavity],Y0=e=>[Zo[e],Me+F.suede],et=(e,t,a)=>[D(e[0],t[0],a),D(e[1],t[1],a),D(e[2],t[2],a)];function d2(e,t){const a=ln(t),n=_n(a),[,o,l]=a.p.roof,{eye:i}=lt[t],r=g=>ve(g,i),s=(g,M,w,k)=>e.grid(g,M,(A,S)=>r(w(A,S)),k),{start:c,end:f}=n.front,u=Math.min(l,i[2]+.14),p=Bn(t)?Z0(a):null,h=new Map,d=g=>{let M=h.get(g);return M||(M=n.base(g,1),p&&(M=p.rim(M[2])),h.set(g,M)),M},{station:m}=n,v=m(i[2]+.19);return{batch:e,model:t,body:a,glass:n,at:r,grid:s,eye:i,start:c,top:f,header:o,end:u,doorEnd:v,sill:d,station:m,tub:p,classic:t===2||t===4||t===6,composite:t===1||t===5||t===7,track:t===3||t===5||t===7}}function v2({model:e,grid:t,glass:a,top:n,header:o,end:l,at:i,batch:r}){const s=v=>a.front.edge*(2*v-1),c=(v,x)=>{const y=e===1||e===5?.01*(1-U(.14,.39,Math.abs(x)))*(1-U(o,o+.11,v)):0;return-Jo(e,v,x)+y};t(32,2,(v,x)=>a.pane(D(n,n+.011,x),s(v),-.004-.007*x),ce);const f=(v,x)=>a.pane(D(n+.011,o,x),s(v),D(-.011,c(o,s(v)),x));t(32,1,(v,x)=>f(v,.24*x),[6580343,Me+1]),t(32,1,(v,x)=>f(v,.24+.17*x),Ze),t(32,2,(v,x)=>f(v,.41+.59*x),Y0(e)),t(32,10,(v,x)=>{const y=D(o,l,x),b=s(v);return a.pane(y,b,c(y,b))},Y0(e));const u=e===2||e===4,p=o+(u?.015:.062),h=u?.118:.147;for(const v of[-1,1]){const x=(g,M,w=0)=>{const k=.027*Math.max(0,1-6*Math.min(M,1-M))**2;return a.pane(p+h*M,v*D(.128+k,.87-k,g),w-.039)},y=[[3422021,3156274,5257788,2702905,4863281,3025729][e],Me+F.suede];t(10,6,(g,M)=>x(.011+.978*g,.027+.946*M,-.004),y);for(const g of[0,1]){const M=1-2*g,w=(A,S,z)=>D(A,.5,z*(1-S)),k=A=>-.004+.017*A*(.21+.79*A);t(10,3,(A,S)=>x(w(A,S,.022),g+M*.027*(1-S),k(S)),ce),t(6,3,(A,S)=>x(g+M*.011*(1-S),w(A,S,.054),k(S)),ce)}const b=(g,M,w)=>{const k=.015*(2*M-1)**4;return x(.203+(.582-2*k)*g+k,.165+.638*M,-.004-w)};t(8,5,(g,M)=>b(g,M,6e-4),Ze),t(8,5,(g,M)=>b(.012+.976*g,.034+.932*M,.0018),y),t(4,2,(g,M)=>b(.439+.122*g,.068+.072*M,.0027),ce),t(6,1,(g,M)=>b(.455+.09*g,.081+.021*M,.003),[8422028,Me+1]);for(const g of[.077,.87]){const M=(w,k,A)=>x(g+.053*w,.176*k-.069,-.009*Math.sin(k*Math.PI)+A);t(3,6,(w,k)=>M(w,k,0),ce),t(2,4,(w,k)=>M(.13+.74*w,.19+.55*k,-.0011),[7634057,Me+1]);for(const w of[0,1])t(5,1,(k,A)=>M(w,k,.01*A),Ze)}}const d=(v,x,y)=>{const b=p+.052+x,g=v/.64;return i(a.pane(b,g,c(b,g)-y))},m=[2434866,Me];ge(r,d,.139,.088,.018,-.005,[[.002,.004,Ze],[.006,.011,m],[.009,.012,ce]],m);for(const v of[-1,1]){const x=(y,b,g)=>d(y+.036*v,b,g);ge(r,x,.043,.039,.007,.009,[[.002,.014,ce],[.003,.015,[9079185,Me+1]],[.005,.014,Ze]],[11708570,Me+F.glass]);for(let y=-3;y<=3;y++)r.grid(1,1,(b,g)=>x(.004*y+b*.0013,(g-.5)*.027,.0147),[8684426,Me])}for(const v of[-.012,.012])r.grid(2,2,(x,y)=>d((x-.5)*.019,v+(y-.5)*.02,.014+.002*y),ce)}function en({glass:e,tub:t,top:a,header:n},o,l,i=0){if(!t)return e.pane(o,l,i);const r=Rt((Math.abs(l)-e.front.edge)/(1-e.front.edge)),s=U(a-.04,n,o)*r**3,c=e.pane(o-.021*s,l,i-.003*s);return c[0]-=Math.sign(l)*.008*s,c}function g2({at:e,batch:t,grid:a,eye:n,model:o},l,i,r){const s=m0(o).satin,c=i(r,.528),f=ve(i(r+.023,.528),i(r-.023,.528)),u=ve(i(r,.73),i(r,.326)),p=Fe(Je(ft(f,u)),-l),h=Je(ve(on(-l,n),c)),d=Je(et(p,h,.64)),m=Fe(Je(ft(d,f)),-l),v=Fe(ft(m,d),-l),x=tt(c,Fe(p,.011)),y=o===1||o===2?.0195:.018,b=(w,k,A)=>tt(tt(x,Fe(d,A)),tt(Fe(m,y*w),Fe(v,y*k))),g=(w,k,A)=>b(k*Math.cos(C*w),k*Math.sin(C*w),A);a(24,1,(w,k)=>et(i(r+Math.sin(C*w)*.025,.528+Math.cos(C*w)*.222,-.002),g(w,1,.002),k),ce),a(24,3,(w,k)=>g(w,1-.082*k,.002+.001*Math.sin(k*Math.PI)),s),a(24,1,(w,k)=>g(w,.918-.066*k,.002-k*.001),Ze);const M=w=>.852-.851*w;t.grid(24,4,(w,k)=>e(g(w,M(k),.001+.0028*k*(2-k))),[o===0?7501442:6644323,F.grille],(w,k,A)=>[y*M(A)*Math.cos(C*k),y*M(A)*Math.sin(C*k)])}function Ys(e,t,a,n){const{grid:o,at:l,batch:i,start:r,top:s,header:c,end:f,glass:u,model:p,tub:h,classic:d,composite:m,track:v}=e,{edge:x}=u.front,y=h?.022:.027,b=[p===6?10388068:d?8546134:5133152,Me+1],g=[[2305084,2169888,4468521,2239532,5650219,3024699,7881260,1908516][p],Me+(d?15:F.suede)],M=(S,z,q=0)=>{const P=h?.005+.017*U(s,c,S):.004+.007*Rt((S-s)/.011)+.016*Rt((S-s-.011)/.015),T=Math.sin(z*Math.PI),R=(h?.82:1)*(1-U(s,c,S)),I=en(e,S,t*D(x,1,z));return I[0]-=t*R*(.005*T+.62*q),I[1]-=D(P,y,z)+R*(.004*T+.78*q),I[2]+=R*(.004*T+.47*q),I},w=(S,z,q=0)=>{const P=(z-.244)/.57,T=(m?.005:.008)*Math.sin(P*Math.PI);return M(S,z,.004+T+q)},k=(S,z,q,P,T)=>{for(const[R,I,L]of a)o(L,q,(j,N)=>T(D(R,I,j),D(S,z,N)),P);h||o(10,q,(R,I)=>u.pane(D(c,f,R),t*D(x,1,D(S,z,I)),-y),Y0(p));for(let R=0;R<q;R++)i.tri(n,l(T(r,D(S,z,R/q))),l(T(r,D(S,z,(R+1)/q))),ce)},A=(S,z,q,P,T,R=0)=>k(S,z,R?2:1,T,(I,L)=>{const j=(L-S)/(z-S);return M(I,L,D(q,P,j)+R*Math.sin(j*Math.PI))});if(A(0,.112,0,.0015,ce,.0025),A(.112,.155,.0015,3e-4,Ze),A(.155,.209,3e-4,.004,b,42e-5),A(.209,.244,.004,.004,Ze),k(.244,.814,6,g,w),A(.814,.864,.004,5e-4,Ze),A(.864,1,5e-4,0,h&&d?b:ce,.0038),v)for(const S of[.32,.72]){const z=D(r,s,S),q=w(z,.54),P=Je(ve(w(z+.008,.54),w(z-.008,.54))),T=Fe(Je(ft(P,ve(w(z,.62),w(z,.46)))),-t),R=ft(T,P),I=(L,j,N)=>tt(tt(q,Fe(T,N)),Fe(tt(Fe(P,Math.sin(C*L)),Fe(R,Math.cos(C*L))),.007*j));o(16,1,(L,j)=>I(L,1-.22*j,-.002+.0038*j),ce),o(16,2,(L,j)=>I(L,.78-.47*j,.0018+3e-4*j),[7566722,Me+1]),o(16,1,(L,j)=>I(L,.31-.309*j,.0021),b),o(6,1,(L,j)=>I(L,.35-.349*j,.0024),Ze)}else g2(e,t,w,D(r,s,p===1?.48:d?.264:.326));if(p!==5&&p!==7){const S=m0(p).stitch,z=p===3?.295:.747,q=[S[0],Me+15,p===1?.37:d?.84:.63];for(let P=r+.025;P<s-.018;P+=.0078)o(1,1,(T,R)=>w(P+T*.0053,z+R*.017,9e-4),q)}return M}function m2(e,t){const{grid:a,glass:n,start:o,header:l,end:i,sill:r,body:s,composite:c}=e,{start:f,opening:u,split:p,frame:h,low:d,high:m}=J0(s,n,t),{edge:v,border:x}=n.front;for(const[z,q,P]of[[s.p.roof[0],o,2],[o,e.top,16],[e.top,l,2]])a(P,1,(T,R)=>n.pane(D(z,q,T),t*(v+x*R)),ce),a(P,1,(T,R)=>n.pane(D(z,q,T),t*v,-.004*R),ce);const y=[[o,f,6],[f,u,1],[u,e.top,19],[e.top,e.top+.011,2],[e.top+.011,l,2]],b=e.at(on(t,r(o))),g=Ys(e,t,y,b),M=(z,q)=>h(z,q,-.005),w=(z,q)=>{const P=z<l?g(z,1):n.pane(z,t,-.027);return et(P,M(z,1),q)},k=[...y,[l,i,10],[i,Math.min(e.doorEnd,p),4]];for(const[z,q,P]of k)a(P,1,(T,R)=>w(D(z,q,T),R),[2237232,Me+F.suede]),a(P,1,(T,R)=>M(D(z,q,T),D(m,1,R)),ce),a(P,1,(T,R)=>M(D(z,q,T),d*R),ce),a(P,1,(T,R)=>{const I=D(z,q,T);return et(M(I,0),on(t,r(I)),R)},ce),a(P,6,(T,R)=>on(t,n.shoulder(D(z,q,T),R)),En);const A=z=>D(d,m,z);a(6,5,(z,q)=>M(D(o,f,z),A(q)),[c?2695984:1645865,Me+(c?2:0)]),a(1,5,(z,q)=>M(D(f,u,z),A(q)),ce),a(1,5,(z,q)=>h(u,A(q),-.005*z),ce);for(const[z,q]of[[d,d-.003],[m,m+.003]])a(24,1,(P,T)=>{const R=D(z,q,T*Math.min(1,24*P));return h(D(u,p,P),R,-.005*T)},ce);e.batch.tri(b,e.at(g(o,1)),e.at(M(o,1)),ce);const S=[0,A(0),A(.2),A(.4),A(.6),A(.8),A(1),1];for(let z=1;z<S.length;z++)e.batch.tri(b,e.at(M(o,S[z-1])),e.at(M(o,S[z])),ce);Xs(e,t,k)}function x2(e,t){const{body:a,glass:n,top:o,start:l,header:i,doorEnd:r,batch:s,at:c,grid:f,sill:u,model:p}=e,{edge:h,columns:d,border:m}=n.front,v=p===6?[12629156,Me+1]:[3158330,Me+2],x=p===6?[5254695,Me+15]:[1842727,Me+2],y=w=>h*(2*w-1),b=(w,k)=>n.pane(D(o,i,k),y(w),-.005-.017*U(0,1,k));f(d,1,(w,k)=>n.pane(o,y(w),-.005*k),ce),f(d,1,(w,k)=>b(w,k*.25),ce),f(d,3,(w,k)=>b(w,.25+.75*k),x);const g=(w,k,A=0)=>{const S=en(e,i,w,-.022+.026*k);return S[2]+=(.005*Math.sin(Math.PI*k)+A)*U(1,h,Math.abs(w)),S},M=(w,k)=>{f(w,1,(A,S)=>g(k(A),S*.132),ce),f(w,1,(A,S)=>g(k(A),.132+S*.077),[8290694,Me+1]),f(w,3,(A,S)=>g(k(A),.209+S*.624),x),f(w,1,(A,S)=>g(k(A),.833+S*.167),v)};M(d,y),f(d,2,(w,k)=>n.pane(D(i,o,k),y(w),.004*(1-k)),v);for(const w of[-1,1]){const k=c(on(w,u(l))),A=[[l,o,16],[o,i,4]],S=Ys(e,w,A,k);for(const[P,T,R]of A)f(R,2,(I,L)=>en(e,D(P,T,I),w,-.022+.026*L),v);f(16,1,(P,T)=>n.pane(D(l,o,P),w*h,-.005*T),ce),f(16,1,(P,T)=>en(e,D(l,o,P),w*(h+m*T),.004*T),ce),f(16,4,(P,T)=>en(e,D(l,o,P),w*D(h+m,1,T),.004),v),f(4,1,(P,T)=>en(e,D(o,i,P),w*(h+m*T),.004*D(T,1,P)),v),f(4,4,(P,T)=>en(e,D(o,i,P),w*D(h+m,1,T),.004),v),M(10,P=>w*D(h,1,P));const z=(P,T,R)=>g(w*(.602+.081*P+.004*(2*T-1)**4*(1-2*P)),.262+.502*T,R);f(6,4,(P,T)=>z(P,T,.001),Ze),f(6,3,(P,T)=>z(.061+.761*P,.195+.601*T,.001+.003*Math.sin(Math.PI*P)),[10066588,Me+1]);const q=(P,T)=>{const R=u(D(l,r,P))[2];return on(w,a.top(R,D(t.edge(R),1,T)))};f(32,6,q,En),f(8,6,(P,T)=>{const R=D(a.p.roof[0]-.041,u(l)[2],P);return on(w,a.top(R,D(t.edge(R)-.14*(1-P),1,T),-.004*(1-P)))},En),s.tri(k,c(S(l,1)),c(q(0,.131)),ce),f(32,2,(P,T)=>{const R=q(P,D(.064*U(.057,.128,P),.131,T));return R[1]+=.002+Math.sin(Math.PI*T)*.002,R},ce);{const P=(T,R)=>{const I=p===6?.054:.063,L=q((I+.039-.042*T*T)/(r-l),(p===6?.149:.088)*T);L[1]-=.002;const j=et(L,S(l+I,T,.002+.013*Math.sin(T*Math.PI)),R);return j[1]+=(p===6?.005:.002)*Math.sin(R*Math.PI),j};f(10,3,(T,R)=>P(T,R*.82),ce),f(10,1,(T,R)=>P(T,.82+.18*R),v);for(const T of[0,1])f(4,1,(R,I)=>et(P(T,R),S(l,T),.999*I),ce)}Xs(e,w,[[l,r,32]])}}function y2(e){const{batch:t,body:a,at:n,grid:o,model:l,glass:i,classic:r}=e,s=(q,P,T)=>{t.grid(40,4,(R,I)=>n(P(R,1e-4+.9999*I)),[16777215,q],(R,I,L)=>{const[j,N]=T(I);return[.5+.5*j*L,.5+.5*N*L]})},c=r?11972776:8554905;for(const q of[-1,1]){const P=es,T=Ko(a,q),R=l===6?[11183771,P+1]:[1645603,P+2],I=[1250331,P+F.rubber],L=l===6?[14469033,P+F.glass]:En;o(16,8,T.arm,l===2?En:R),o(24,2,(G,_)=>T.pad(G,.23*_),I),o(24,1,(G,_)=>T.pad(G,.23+.049*_),[c,P+1]),o(24,4,(G,_)=>T.pad(G,.279+.721*_),R);const j=(G,_,Ve)=>{const H=.172+.104*_;return et(T.arm(G,H),T.arm(G+.5,H),-Ve)};o(16,1,(G,_)=>j(G,0,.091*_),I),o(16,2,(G,_)=>j(G,.64*_,.091+.013*Math.sin(_*Math.PI)),I),o(16,1,(G,_)=>j(G,.64+.12*_,.091+.012*_),[c,P+1]),o(16,2,(G,_)=>j(G,.76+.24*_,.103*(1-_*_)),I);for(const G of[0,.5])o(20,7,(_,Ve)=>T.bowl(G+_*.5,Ve),l===6||G===0&&l!==1&&l!==5?L:R);const N=[l===6?14603712:l===2?8816266:4475222,P+1],Y=(G,_)=>et(T.surround(G,_),T.section(G,.957),.58*_),K=(G,_)=>et(Y(G,1),T.glass(G,1),_);o(40,3,(G,_)=>Y(G,.79*_),l===6?L:[1974570,P+F.glass]),o(40,1,(G,_)=>Y(G,.79+.21*_),N),o(40,1,(G,_)=>K(G,.71*_),I),o(40,1,(G,_)=>K(G,.71+_*.29),[fe,P+F.cavity]),s(P+(q<0?18:23),(G,_)=>T.glass(q<0?.5-G:G,_),T.outline)}const{t:f,q:u,anchor:p,stem:h,mount:d}=y1(i,l),m=Qo,v=[r?10853778:7238785,m+1],x=[1645348,m+(l===5||l===7?2:0)];t.tube(n(h),n(p),.007,x,12,.009,!1),t.tube(n(et(h,p,.52)),n(p),.0086,[fe,m+F.rubber],12,.013),t.tube(n(et(h,p,.46)),n(et(h,p,.52)),.0086,v,12,.0086,!1);const y=Je(ve(p,h)),b=Je(ft(y,[0,0,1])),g=ft(b,y);o(16,6,(q,P)=>{const T=.003+.013*P,R=tt(Fe(b,Math.sin(q*C)),Fe(g,Math.cos(q*C)));return tt(tt(h,Fe(y,T)),Fe(R,.008+.004*Math.sin(P*Math.PI)))},x);const M=(q,P,T)=>i.pane(f+.018*P*Math.cos(q*C),u+.033*P*Math.sin(q*C),-T);o(20,1,(q,P)=>M(q,1-.126*P,.001+.002*P),[fe,m+F.rubber]),o(20,1,(q,P)=>M(q,.874-.064*P,.003+.002*P),v),o(20,3,(q,P)=>M(q,.81-.809*P,.014-.009*(1-P)**4),x);const w=[.27,.27,.44,.18,.35,.21,.68,.14][l],k=q=>Math.abs(q)<1e-8?0:Math.sign(q)*Math.abs(q)**w,A=q=>[k(Math.cos(q*C)),k(Math.sin(q*C))],S=(q,P,T,R=1)=>{const[I,L]=A(q),j=(.108*.881+P)*R*I,N=(.028*.881+.81*P)*R*L;return d.point(j,N,d.surface(j,N)+T)};o(40,1,(q,P)=>S(q,.003,-.029,1-.999*P),[fe,m]),o(40,4,(q,P)=>S(q,.003+.004*Math.sin(P*Math.PI*.56),-.029+.028*P),x),o(40,1,(q,P)=>S(q,D(.003+.004*Math.sin(Math.PI*.56),.0054,P),-.001+.0025*P),v),o(40,2,(q,P)=>S(q,.0054-.0027*P,.0015+6e-4*P*(1-P)),[1645347,m+F.rubber]),o(40,1,(q,P)=>S(q,.0027-.0016*P,.0015-8e-4*P),[fe,m+F.cavity]),o(40,1,(q,P)=>S(q,.0011*(1-P),7e-4*(1-P)),[4344153,m+F.glass]),s(m+19,(q,P)=>S(q,0,0,P),A);const z=(q,P,T)=>d.point((.016-.003*P**3)*(2*q-1),-.029-.007*P,T);o(10,4,(q,P)=>z(q,P,.011+.002*Math.sin(P*Math.PI)),x),o(10,1,(q,P)=>z(q,1,.011-.009*P),[fe,m]);for(const q of[0,1])o(4,1,(P,T)=>z(q,P,D(.011+.002*Math.sin(P*Math.PI),.002,T)),v);o(6,1,(q,P)=>z(.292+q*.416,.31+.454*P,.0133),[fe,m+F.cavity]),o(5,1,(q,P)=>z(.377+q*.246,.418+.232*P,.0137),[pe[l],m+3,.63]);for(const q of[.128,.235,.765,.872])o(1,3,(P,T)=>z(q+(P-.5)*.046,.236+.613*T,.0132),[4606546,m])}function Dn(e,t,a,n){const{batch:o,at:l}=e;for(let i=0;i<t;i++){const r=i/t,s=(i+.68)/t;o.quad(l(a(r,0)),l(a(s,0)),l(a(s,1)),l(a(r,1)),n)}}function b2(e,t,a){const{model:n,sill:o,eye:l,at:i,batch:r,classic:s,composite:c}=e,f=a[a.length-1][1],u=ze,{top:p,strip:h}=ts(e),d=b1(n,e.glass,p).cowl(t<0?0:1,1),{satin:m,cover:v,inset:x,stitch:y,piping:b,knee:g}=m0(n),M=n===1||n===2?[x[0],F.quilt]:x,w=[s?3351328:1842726,u+F.rubber],k=H=>{const[,$,X]=o(H),re=1-U(.025,c?.21:.15,Math.abs(X-d[2]));return D($+.015,d[1]+.0075,re)},A=H=>{const[,$,X]=o(H),re=U(h[2]+.003,h[2]+(c?.212:.17),X),ke=$-.044-.01*U(h[2]+.18,l[2],X);return k(H)-D(h[1],ke,re)},S=(H,$,X=0)=>{const[re,,ke]=o(H);return[t*(re-.081-X),k(H)-$,ke]},z=[a[0][0]];for(const[H,$,X]of a)for(let re=0;re<X;re++){const ke=D(H,$,(re+1)/X),Pe=z[z.length-1],V=o(Pe)[2];V>h[2]-.06&&V<h[2]+.22&&o(ke)[2]-V>.018&&z.push(D(Pe,ke,.5)),z.push(ke)}const q=z.length-1,P=H=>{const $=Math.min(q-1,Math.floor(H*q));return D(z[$],z[$+1],H*q-$)},T=(H,$,X)=>{const re=typeof X!="number"&&X[1]===u+1,ke=re||typeof X!="number"&&X[1]===F.quilt;r.grid(q,H,(Pe,V)=>i($(P(Pe),V)),re?[X[0],vt+1]:X,ke?Pe=>[Pe[2],Pe[1]]:void 0)},R=(H,$)=>{const[X,re,ke]=o(H),Pe=$*Math.PI*.5,V=D(re,k(H),U(0,.433,$))-.02*(1-Math.cos(Pe));return[t*(X-.081*Math.sin(Pe)),V,ke]},I=(H,$,X,re)=>T(3,(ke,Pe)=>{const V=R(ke,D(H,$,Pe));return V[1]+=X*Math.sin(Pe*Math.PI),V},re);I(0,.083,.005,ce),I(.083,.129,.0014,[s?5459011:3356484,u+F.glass]),T(7,(H,$)=>R(H,.129+.871*$),v),T(1,(H,$)=>S(H,.02+.004*$,-.003*$),Ze),T(3,(H,$)=>S(H,D(.024,A(H)-.01,$),-.003+.005*$+.0018*Math.sin($*Math.PI)),M);const L=(H,$,X,re,ke)=>T(1,(Pe,V)=>S(Pe,A(Pe)+D(H,$,V),D(X,re,V)),ke);L(-.01,-.006,.002,.004,m),L(-.006,-.003,.004,.0025,[s?9797998:6318454,u+1]),L(-.003,-.0015,.0025,.001,Ze),L(-.0015,.0015,.001,.001,b),L(.0015,.008,.001,-.004,Ze);const j=e.station(l[2]-(n===7?.504:n===5?.493:.48)),N=H=>n===7?.154+.048*U(j-.179,j+.026,H)*U(f-.018,f-.37,H):n===5?.172:.203+.022*U(j,f,H),Y=n===2?M:n===5?x:n===7||n===3?v:g,K=(H,$,X=0)=>{const re=A(H)+.008;return S(H,D(re,Math.max(re+.023,N(H)),$),-.004+.005*Math.sin($*Math.PI)+X)};if(T(5,K,Y),n===6){const H=($,X,re)=>{const ke=D(j-.068,f-.132,$)+.024*X,Pe=Math.max(A(ke)+.015,.072)+.041*(1-$)**15+.098*U(.638,1,$),V=U(0,.031,$)*U(1,.934,$);return S(ke,D(Pe,.211,X),D(-.005,re,V))};e.grid(32,1,($,X)=>H($,.016*X,-.003+.004*X),[4203804,u+15]),e.grid(32,2,($,X)=>H($,.016+.049*X,.001+.003*Math.sin(X*Math.PI*.5)),v),e.grid(32,5,($,X)=>H($,.065+.935*X,.004+.002*Math.sin(X*Math.PI)),v)}T(1,(H,$)=>{const X=K(H,1);return X[1]=D(X[1],cn-.019,$),X},w);const G=e.station(p[2])+.008,_=Math.ceil((o(f)[2]-o(G)[2])/.007),Ve=(H,$)=>{const X=R(D(G,f,H),$);return X[0]-=t*95e-5,X[1]+=.001,X};if(Dn(e,_,(H,$)=>Ve(H,.726+.023*$),y),n===1&&Dn(e,_,(H,$)=>Ve(H,.836+.022*$),y),n===3||n===7){const H=n===7?[13384496,u+15]:y;if(Dn(e,_,($,X)=>{const re=D(G,f,$);return S(re,A(re)+(n===7?-.015:.013)+.0013*X,n===7?.004:-.0016)},H),n===7)for(const $ of[.89,.933])Dn(e,_,(X,re)=>K(D(G,f,X),$+.011*re,.0014),H)}return{card:S,handle:j,end:f,satin:m,leather:v,liner:w,inset:x,stitch:y}}function Xs(e,t,a){const n=b2(e,t,a),{card:o,handle:l}=n,i=e.model===6?.006:.001,r=o(l,.123,i),s=e.model===7||e.model===5?.163:.178,c=o(e.station(r[2]+s),.123,i);h2(e,(f,u,p)=>{const h=et(r,c,.5+f/s);return h[0]-=t*p,h[1]+=u,e.at(h)}),e.model===5?w2(e,n):e.model!==7&&(M2(e,t,n),k2(e,n))}function w2(e,{card:t,end:a,handle:n,leather:o,satin:l}){const{grid:i,at:r,batch:s}=e,c=ze,f=e.station(ts(e).strip[2]);for(let u=0;u<3;u++)i(20,6,(h,d)=>{const m=.016*(2*d-1)**4,v=D(f+.018*u+m,a-m,h),x=U(0,.215,h)*U(1,.89,h);return t(v,.172+.041*(u+d),-.006+x*(.005+.014*Math.sin(d*Math.PI)))},o);for(const u of[n-.065,n+.352]){const p=(h,d,m)=>r(t(u+.006*d*Math.sin(C*h),.106+.005*d*Math.cos(C*h),m));s.grid(12,1,(h,d)=>p(h,1-.22*d,.001+.002*d),[fe,c]),s.grid(12,1,(h,d)=>p(h,.78-.779*d,.003),l),s.grid(6,1,(h,d)=>p(h,.34-.339*d,.0034),Ze)}}function M2(e,t,{handle:a,end:n,card:o,leather:l,inset:i,liner:r,stitch:s}){const{model:c,grid:f,at:u}=e,p=c===1,h=c===6,d=p?[4662572,ze+F.suede]:l,m=(M,w,k=0)=>{const A=D(a-.033,n,M),z=(h?D(.027,.018,U(.1,.37,M)):.076)*U(0,.105,M)*U(1,.83,M),q=o(A,.181+.032*M,-.006+(.018+z)*w);return q[1]+=k-.012*w**6,q},v=(M,w)=>{const k=D(a-.033,n,M),A=o(k,.271+.027*M,-.006),S=et(m(M,1),A,w*w);return S[1]-=.021*Math.sin(w*Math.PI),S};f(28,6,(M,w)=>m(M,w),d),f(28,5,v,c===0?i:d);for(const M of[0,1])f(6,1,(w,k)=>et(m(M,w),v(M,1),k*.999),r);const x=c===0||c===3||c===4?[.824,.952]:[h?.789:.869];for(const M of x)Dn(e,84,(w,k)=>m(.044+.881*w,M+(h?.031:.014)*k,.0013),s);if(h)return;const y=t<0,b=y?p?.216:.232:.182,g=m(.4,0)[2]-m(.1,0)[2];p2(e,y,(M,w,k)=>u(m(b+.3*M/g,.437+w/.094,k)))}function k2(e,{handle:t,end:a,card:n,leather:o,satin:l,liner:i}){const{grid:r,batch:s,at:c,eye:f,composite:u}=e,p=ze;((x,y,b)=>{const g=(w,k,A)=>n(x+w*b,y+k*b,A),M=(w,k,A)=>g(k*Math.cos(C*w),k*Math.sin(C*w),A);r(28,2,(w,k)=>M(w,1.078-.096*k,-.006+.02*Math.sin(k*Math.PI*.5)),ce),r(28,2,(w,k)=>M(w,.982-.07*k,.014+.002*Math.sin(k*Math.PI)),l),r(28,1,(w,k)=>M(w,.912-.024*k,.014-.002*k),ce),r(28,1,(w,k)=>M(w,.888-.049*k,.012-.002*k),[3685703,p+1]),s.grid(28,4,(w,k)=>c(M(w,.839-.838*k,.01+.005*k*(2-k))),[5395546,F.grille],w=>[w[2],w[1]])})(e.station(f[2]-.464),.401,.076);const d=a-(e.model===6?.14:.045),m=e.model===6?.029:u?.062:.078,v=(x,y,b)=>{const g=D(t+.11,d,x)+.027*y*(1-2*x),M=m*U(0,.128,x)*U(1,.892,x),w=D(.402+.033*(2*x-1)**4,.554,y);return n(g,w,-.007+M*(1-y**4)+b)};r(16,3,(x,y)=>v(x,y,-.007),Ze),r(16,2,(x,y)=>v(x,-.014*Math.sin(y*Math.PI),-.007+.007*y),ce),r(16,4,(x,y)=>v(x,y,0),o),r(16,1,(x,y)=>v(x,.072+.026*y,.001),i)}function A2(e,t){const a=d2(e,t);if(a.tub)x2(a,a.tub);else{v2(a);for(const n of[-1,1])m2(a,n)}y2(a),x1(a)}function I0(e,t){const{x:a,y:n,z:o,w:l,h:i}=t,r=t===Q0.camera,s=Math.sign(a)*.055,c=(d,m,v)=>[a+d,n+m,o+v+d*s-m*Math.abs(s)],f=r?.0095:.012,u=z1(e,c,l+f*2,i+f*2,f+.0035,32),p=[2435122,1],h=r?.027:.04;if(u.lid(.009,-h,Ce),u.band(.009,-h,.002,-h+.007,Ce),u.band(.002,-h+.007,.001,-.011,Ce),u.band(.001,-.011,.001,-.008,s0),u.band(.001,-.008,0,-.007,bo),u.band(0,-.007,0,.001,p),u.band(0,.001,.0016,.0032,bo),u.band(.0016,.0032,.0024,.0034,p),u.band(.0024,.0034,f-.0018,.0034,[1250844,0]),u.band(f-.0018,.0034,f-.001,.0026,p),u.band(f-.001,.0026,f,-.001,Fn),!r)for(const d of[-1,1])for(const m of[-1,1])K0(e,c(d*(l*.5+.004),m*(i*.5+.004),.0034),[-s,Math.abs(s),1],.0044);return c}function S2(e){k1(e);const t=Xt(8),{speed:a,camera:n,route:o,track:l}=Q0,{y:i,z:r}=a,s=16733380,c=3337215;I0(e,a),ue(e,0,i,r,a.w,a.h,[592915,F.cluster]);const f=(p,h,d,m,v)=>ue(e,h,d,r+8e-4,m*.76,m*1.342,[v,p,1.16],[.12,.11,.88,.89]),u=(p,h,d,m,v)=>ue(e,h,d,r+8e-4,m,.0135,[v,4],[p*.25,.544,(p+1)*.25,.706]);for(let p=0;p<3;p++)f(5+p,(p-1)*.032*t,i,.034,15726591),f(9+p,.0732+(p-1)*.017*t,i+.007,.0175,c);f(8,-.08,i+.005,.026,s),ue(e,.101,i+.004,r+8e-4,.011,.017,[c,12],[.843,.544,.907,.706]),u(0,-.08,i-.022,.04,14937338),u(1,0,i-.032,.05,14937338),u(2,.08,i-.025,.047,c);for(let p=0;p<24;p++){const h=(p+.5)/24;ue(e,(p-11.5)*.0085,i+.036,r+8e-4,.0067,.008,[h>.8?16725334:s,13,1.14],[h,0,h,1])}for(let p=0;p<10;p++){const h=(p+.5)/10;ue(e,.079+(p-4.5)*.0053,i-.01,r+8e-4,.0049,.0035,[c,14,1.15],[h,0,h,1])}for(const p of[o,l]){const{x:h,w:d,h:m}=p,v=h<0?0:.5,x=I0(e,p);e.grid(1,1,(y,b)=>x(d*(y-.5),m*(b-.5),0),[c,Xo+20],[v,0,v+.5,1])}I0(e,n),ue(e,n.x,n.y,n.z,n.w,n.h,[16777215,Qo+26]);for(const p of[-1,1]){const h=p*.051;ue(e,h,i-.004,r+8e-4,.001,.055,We(3490390));for(let d=0;d<3;d++)ue(e,h,i+.012-.013*d,r+.0011,.0013,.004,We(d===0?s:c,.58))}}function z2(e){const{eye:t}=lt[8],a=(n,o,l)=>{const i=ve(A1(n,o),t);return i[2]+=l,i};e.grid(10,40,(n,o)=>{const l=a(1,o,.002*Math.sin(n*C));return l[1]+=.0022*Math.cos(n*C),l},[9021883,ze+F.glass]),e.grid(1,40,(n,o)=>a(.993+.004*n,o,.0023),[12903921,ze+3,.75]);for(const n of[0,1]){const o=1-2*n;e.grid(16,2,(l,i)=>a(l,n+o*i*.013,.002),[2238520,ze+2]),e.grid(16,2,(l,i)=>a(l,n+o*(.001+.004*i),.003),[8761793,ze+1]);for(let l=0;l<3;l++)K0(e,a(.516+.116*l,n+o*.008,.004),[0,0,1],.0052)}}function q2(e){const t=ns(e,[16777215,25],[[-.536,0,-.608,.144,.083],[-.315,0,-.564,.225,.115],[-.076,0,-.574,.24,.129]],.34,20);e.grid(10,6,(o,l)=>t(-.473+.377*o,(l-.5)*.49,.003),Ce);const a=S1(e,t(-.327,0,.003),[0,1,0],24),n=[12032893,1];a.band(.0205,-.002,.0205,.001,Fn),a.band(.0205,.001,.018,.0025,n),a.band(.018,.0025,.0168,.0016,s0),a.band(.0168,.0016,.016,.0025,n),a.lid(.016,.0025,n),e.box(...a.center(.0025),.0047,6e-4,.017,s0)}function P2(e,t){t||q2(e);const a=[2633019,vt+2],n=ns(e,t?Fn:Ce,[[-.553,0,-.477,.059,.044],[-.492,0,-.471,.073,.066],[-.399,0,-.465,.092,.063],[-.338,0,-.51,.081,.038]],.32,24);t&&e.grid(20,28,(o,l)=>n(-.55+.21*l,(2*o-1)*.811,.002),a,[0,0,.178,.244]);for(const o of[-1,1]){const l=t?.003:.001;e.grid(10,1,(i,r)=>n(-.548+.192*i,o*(.79+.04*r),l),s0),K0(e,n(-.46,o*.47,l),[o*.42,1,.22],.005)}}function T2(e){const{eye:t}=lt[8],a=S0([-.034,.121,.1],[.205,.15,.123],[.397,.174,.11],[.531,.183,0],[.638,.151,-.32]),n=S0([-.034,.824,-.05],[.205,.815,-.02],[.37,.814,0],[.531,.846,.42],[.638,.901,.51]),o=S0([-.034,.054,.024],[.205,.06,.026],[.397,.071,.08],[.531,.083,.07],[.638,.058,-.26]),l=[3618106,vt+15],i=(s,c,f=0)=>{const u=Math.sin(s),p=Math.cos(s),h=Math.acos(p),d=.049+c*.048+.024*Math.min(h,1.18)**2,m=c>0&&c<10?Math.sin(Math.PI*c)**2:0,v=U(.72,1.1,h)*U(1.57,1.12,h)*U(.025,.091,d)*U(.612,.545,d),x=f+.009*m*U(.85,.6,h)+.009*v;return ve([u*(a(d)*(1+.414*p*p)+x),n(d)+p*(o(d)*(1+.414*u*u)+x),d],t)};e.grid(28,112,(s,c)=>i((2*s-1)*1.18,-2+14*c),l,[0,0,.435,.672]),e.grid(12,112,(s,c)=>i(1.18+(C-2.36)*s,-2+14*c),l,[0,0,.59,.672]);for(const s of[-2,12]){const c=.049+s*.048,f=ve([0,n(c),c],t),u=p=>i(p<=28?(p/14-1)*1.18:1.18+(C-2.36)*(p-28)/12,s);for(let p=0;p<40;p++)e.tri(f,u(p),u(p+1),Fn)}const r=(s,c,f,u)=>i(s*(.804+.076*f)*(1-.14*c**14),5.02+c*(5.1+.177*f)*(1-.076*s**10),u);for(const s of[-1,1])for(const c of[!1,!0]){const f=(p,h,d)=>c?r(2*h-1,s,p,d):r(s,2*h-1,p,d),u=c?30:62;e.grid(4,u,(p,h)=>f(p,h,4e-4+.0021*Math.sin(Math.PI*p)),Fn);for(let p=0;p<u;p++)e.grid(1,1,(h,d)=>f(.43+.128*h,(p+.54*d)/u,.003),[11510939,15])}}function D2(e){const{eye:t}=lt[8],a=(n,o,l=0)=>{const i=2*n-1,r=Math.sin(Math.PI*3*o)**2*U(.88,.686,Math.abs(i)),s=l+.008*r;return ve([.146*i,.896+.047*o-.022*i*i+s,.454+.113*o+.014*i*i-.6*s],t)};e.grid(24,24,(n,o)=>a(n,o),[4078399,15]);for(const n of[0,1])e.grid(1,24,(o,l)=>a(n,l,-.025*o),[2631217,15]);for(const n of[.066,.914]){e.grid(3,14,(o,l)=>a(n+.02*o,l,.001+.0011*Math.sin(Math.PI*o)),[1381916,15]);for(let o=0;o<15;o++)e.grid(1,1,(l,i)=>a(n+.008+.004*l,(o+.53*i)/15,.0025),[11839383,15])}}function R2(e,t,a,n=!1){z2(e),S2(e),w1(e),P2(e,n);const o=M1(a,!0,n);return n?T2(t):D2(t),o}const C2=[{crown:[2632242,15],grip:[2764086,24],thread:4381691,angle:.636,thickness:0},{crown:[2695718,F.suede],grip:[3615020,24],thread:16730413,angle:.658,thickness:0},{crown:[4335909,15],grip:[4335909,15],thread:14722389,angle:.597,thickness:0},{crown:[2172714,F.suede],grip:[2172714,F.suede],thread:5364907,angle:.673,thickness:.001},{crown:[5451299,15],grip:[6042665,15],thread:16293976,angle:.524,thickness:.0021},{crown:[2367284,15],grip:[4469590,24],thread:14004223,angle:.809,thickness:0},{crown:[10044200,15],grip:[7614748,24],thread:16768939,angle:.476,thickness:-5e-4},{crown:[2631985,2],grip:[2697521,24],thread:15203112,angle:.721,thickness:0}],Vt=C/4,Go=[920595,F.rubber];function I2(e,t,{point:a,scale:n}){const{crown:o,grip:l,thread:i,angle:r,thickness:s}=C2[t],c=t!==2&&t!==4&&t!==6,f=t===5?.005:t===7?.006:0,u=(w,k,A=0)=>{const S=a(w,k,s+A);return f&&(S[1]+=f*U(.56,.91,Math.sin(w))),S},p=288,h=w=>w*C/p-r,d=[0];let m=u(h(0),2.163);for(let w=1;w<=p;w++){const k=u(h(w),2.163);d.push(d[w-1]+Math.hypot(k[0]-m[0],k[1]-m[1],k[2]-m[2])),m=k}const v=w=>{const k=2*w-1;return Math.PI*k*(.46+.54*k*k)},x=(w,k,[A,S])=>{const z=Math.ceil((k-w)*24);e.grid(z,24,(q,P)=>{const T=v(P),R=72e-5*Math.exp(-T*T/.009);return u(D(w,k,q),2.163+T,-R)},[A,vt+S],(q,P,T)=>{const R=D(w,k,P),I=(R+r)*p/C,L=Math.min(Math.floor(I),p-1);return[D(d[L],d[L+1],I-L)*n,v(T)*u(R,Vt)[2]*n]})},y=(w,k,A,S)=>{e.grid(6,20,(z,q)=>{const P=U(0,.19,Math.min(z,1-z));return u(w+(z-.5)*k,q*C,D(-4e-4,S,P))},A)};for(const w of[0,Math.PI]){x(w-r,w+r,l),x(w+r,w+Math.PI-r,o);for(const k of[-1,1]){const A=w+k*r;t!==2&&y(A,.025,Go,82e-5),t===1&&y(A+k*.022,.014,[12793892,15,1.25],93e-5),t===5&&y(A+k*.019,.012,[10658229,1],93e-5)}}const b=Math.round(d[p]/(c?.0082:.0088)),g=[.072,.248,.054,.12,.068,.39,.064,.44][t];let M=1;for(let w=0;w<b;w++){const k=d[p]*(w+.5)/b;for(;d[M]<k;)M++;const A=d[M]-d[M-1],S=h(M-1+(k-d[M-1])/A);if(c&&t!==7&&Math.abs(S-3*Vt)<.145||Math.abs(S-Vt)<g||t!==2&&Math.abs(Math.abs(Math.cos(S))-Math.cos(r))<.017)continue;const z=(c?.0046:.0057)*C/(p*A),q=P=>e.grid(2,1,(T,R)=>{const I=2.163+(c?.243:.056)*(T-.5)*P+(R-.5)*.083;return u(S+(T-.5)*z,I,35e-5+(P>0?6e-4:26e-5)*Math.sin(Math.PI*T))},[i,15,c?1.26:1.46]);q(1),c&&q(-1)}if(t===1||t===5||t===7){const w=t===1?.215:t===5?.336:.406;for(const k of[-1,1])y(Vt+k*w,t===7?.032:.054,[t===7?14890274:pe[t],15,1.34],.0014);L2(e,u,t),t===7&&y(Vt,.105,[15203352,15,1.56],.00135)}else{const w=t===2?.049:t===6?.082:t===3?.092:.085;y(Vt,w,[t===6?16115396:t===3?16056100:t===4?16741923:16767513,15,t===6?1.18:1.38],.0013);for(const A of[-1,1])y(Vt+A*(w*.5+.006),.014,Go,9e-4),t===3&&y(Vt+A*.081,.034,[pe[t],15,1.47],.00125)}}function L2(e,t,a){const n=(i,r,s,c,f,u=0)=>e.grid(Math.ceil(r*28),4,(p,h)=>t(Vt+i+r*(p-.5),1.56+s*(h-.5),c),f,[u,0,u,1]),o=(i,r,s,c)=>{n(i,r,.61,.00175,[461074,F.cavity]),n(i,r-.006,.49,.00212,[s,13,1.32],c)},l=(i,r)=>{n(i,r,1.19,84e-5,[4276810,1]),n(i,r-.01,1.04,.00126,[1052695,F.glass])};if(a===1){l(0,.374);for(let i=0;i<7;i++)o(.047*(3-i),.044,i<5?16759342:16726305,(i+.5)/7);return}a===5&&l(0,.612);for(const i of[-1,1])if(a===7){l(.222*i,.325);for(let r=0;r<5;r++)o(i*(.343-.06*r),.055,r<2?16763686:16726311,.63+.074*r)}else{const r=[1892090,4192182,12578624,16768548,16750373,16726050];for(let s=0;s<6;s++)o(i*(.266-.048*s),.044,r[s],(s+.5)/6)}}const vo=[14013392,1],v0=[14933975,1],j2=[14994087,1],Rn=[987158,F.cavity],At=[4737620,1];function Zn(e,t,a,n,o,l,i,r,s,c,f=0){const u=t===4,p=r===s?24:40,h=(y,b,g)=>{const M=Math.cos(C*y),w=Math.sin(C*y),k=u?Math.sign(M)*Math.pow(Math.abs(M),.5):M,A=u?Math.sign(w)*Math.pow(Math.abs(w),.64):w;return a(i+(r+b)*k,(s+b)*A*(1-f*k),g)},d=y=>{const b=Math.cos(C*y),g=Math.sin(C*y),M=Math.max(Math.abs(b),Math.abs(g)),w=D(o,l,.5+.5*b/M);return a(w,n(w)*g/M,0)},m=a(1,0,0),v=a(0,1,0),x=Xt(t);if(e.grid(p,3,(y,b)=>{const g=d(y),M=h(y,.0018,0);return[D(g[0],M[0],b),D(g[1],M[1],b),D(g[2],M[2],b)]},[c,vt+1],([y,b])=>[(m[0]*y+m[1]*b)*x,(v[0]*y+v[1]*b)*x*1.65]),u)for(let y=0;y<p;y++)e.tri(a(i,0,-.006),h(y/p,0,-.006),h((y+1)/p,0,-.006),Rn);if(e.grid(p,1,(y,b)=>h(y,.0018-b*9e-4,65e-5*b),v0),e.grid(p,1,(y,b)=>h(y,9e-4*(1-b),65e-5-.002*b),At),t===6?(e.grid(p,2,(y,b)=>h(y,-.0027*b,-.00135-.001*b*b),[2104349,F.rubber]),e.grid(p,1,(y,b)=>h(y,-.0027,-.00235-.014*b),Rn)):e.grid(p,1,(y,b)=>h(y,0,D(-.00135,u?-.006:-.012,b)),Rn),!!u){e.grid(1,1,(y,b)=>a(i+.084*(y-.5),(b-.5)*.005,-.0047),[pe[4],15,1.4]);for(const y of[-1,1]){const b=i+y*.042,g=(M,w,k)=>a(b+w*Math.cos(C*M),w*Math.sin(C*M),k);e.grid(20,1,(M,w)=>g(M,.0123,D(-.006,.001,w)),At),e.grid(20,1,(M,w)=>g(M,.0123-.0018*w,.001+.001*w),v0),e.grid(20,1,(M,w)=>g(M,.0105-.002*w,.002-.001*w),At),e.grid(20,1,(M,w)=>g(M,D(.0085,1e-4,w),.001),Rn),e.grid(6,1,(M,w)=>g(M,.005-w*.0013,.0014+6e-4*w),[4473675,1])}}}function Bo(e,t,a,n){const o=t===2,l=t===6,i=l?j2:vo,r=.028,s=a-.005,c=o?.114:l?.188:.203,f=Math.cos(c),u=Math.sin(c),p=(v,x,y)=>{const b=.021-.084*v+y;return n?[n*(v*f+x*u),-v*u+x*f,b]:[x,-v,b]},h=n?l?.026:o?.0284:.031:l?.027:.048,d=n?l?.018:o?.0187:.021:l?.016:.018,m=v=>D(h,d,(v-r)/(s-r));for(const v of[-1,1]){const x=(y,b,g,M,w)=>e.grid(1,1,(k,A)=>{const S=D(r,s,k);return p(S,v*(m(S)+D(y,g,A)),D(b,M,A))},w);x(0,0,.002,5e-4,i),x(.002,5e-4,.0038,-.0015,v0),x(.0038,-.0015,.0046,-.004,At),x(.0046,-.004,.0014,-.012,At)}if(l)Zn(e,t,p,m,r,s,.114,.044,.0106,i[0],.17);else if(!n)Zn(e,t,p,m,r,s,.121,.037,.0074,i[0],.37);else if(o){const v=[r,.102,.13,s];for(let x=0;x<3;x++){const y=.0109-65e-5*x;Zn(e,t,p,m,v[x],v[x+1],.088+.028*x,y,y,i[0])}}else Zn(e,t,p,m,r,s,.111,.055,.0127,i[0])}function F2(e,t,a){const n=t===4,o=[.044,.066,0,.031,.052,.066,0,.081][t],l=[.044,.041,0,.033,.041,.045,0,.031][t],i=[.012,.016,0,.018,.014,.016,0,.014][t],r=n?[vo[0],vt+1]:t===3?[3620163,15]:Ce,s=t===0||t===3||n?v0:[pe[t],15,1.38];for(const c of[-1,1]){const f=(p,h,d)=>{const m=Math.sin(p*Math.PI),v=D(l,o,p)-(t===0?.009:.002)*m,x=n?a+.013:a+.002;return[c*(v+(i+.002*(1-m))*h),D(-.031,x,p),.016-p*.011+d]},u=(p,h,d,m,v)=>e.grid(8,1,(x,y)=>f(x,D(p,d,y),D(h,m,y)),v,(x,y,b)=>[y*.127,b*.042]);u(-1,0,1,0,r);for(const p of[-1,1])u(p,0,p*1.15,-.0014,p>0&&t!==7||n?s:At),u(p*1.15,-.0014,p*1.23,-.0035,At),u(p*1.23,-.0035,p*1.23,-.017,At);(t===1||t===5)&&u(.8,3e-4,1,3e-4,s),t===7&&u(-.53,3e-4,-.07,3e-4,s)}}function V2(e,t){const a=t===5?-.078:-.081,n=[.078,.097,.055,.062,.089,.12][t],o=(i,r,s)=>[i,a+r,s],l=t===4?vo:t===0?At:Ce;t!==2&&t!==3&&ge(e,o,n,t===5?.038:.027,.007,-.005,[[.002,.014,At],[.004,.016,l]],l),ge(e,o,.055,.025,.006,.01,[[.001,.018,t===2||t===4?ye:At],[.002,.0186,Rn]],We(329484)),ue(e,0,a,.019,.041,.0205,[pe[t],4,1.12],[.04,.28,.24,.47])}function W2(e,t,a,n){if(t===2||t===4||t===6)for(const o of[-1,1])Bo(e,t,a,o);t===2||t===6?Bo(e,t,a,0):F2(e,t,n),t<6&&V2(e,t)}const zt=[724505,F.cavity],Lt=[2698550,F.rubber],qe=[4408912,1],Gt=[13488595,1],U2=[725018,F.glass],Gn=We(15529215,.94);function Hn(e,t,a,n,o,l,i,r){const s=(c,f,u)=>[t+f*Math.cos(C*c),a+f*Math.sin(C*c),u];for(const[c,f,u]of i)e.grid(n,1,(p,h)=>s(p,D(o,c,h),D(l,f,h)),u),o=c,l=f;if(r)for(let c=0;c<n;c++)e.tri([t,a,l],s(c/n,o,l),s((c+1)/n,o,l),r)}function g0(e,t,a,n,o){Hn(e,t,a,12,o,n-.001,[[o*.9,n+9e-4,zt],[o*.73,n+.0016,Gt],[o*.51,n+.0016,qe]],zt),e.ring([t,a,n+.0018],o*.54,o*.4,ye,6)}function n0(e,t,a,n,o,l=!1){const i=l?.0163:.0133;Hn(e,t,a,20,i,.019,[[i,.025,zt],[i*.91,.028,Gt],[i*.79,.028,l?We(n,.92):qe],[i*.77,.027,zt],[i*.74,.031,l?qe:[n,1]],[i*.62,.032,l?Lt:[n,15,1.28]]],l?Lt:[n,15,1.33]),ue(e,t,a,.0324,.0115,.0019,Gn),o&&ue(e,t,a,.0326,.0019,.0115,Gn)}function N2(e,t,a){const n=t*.111,o=[t<0?14565673:4373187,1];Hn(e,n,a,24,.019,.017,[[.019,.022,qe],[.018,.024,ye],[.017,.036,o],[.015,.038,Gt],[.0135,.038,qe],[.0125,.037,zt]],Lt);for(let l=0;l<24;l++)e.grid(1,1,(i,r)=>{const s=(l+.23*i)*C/24,c=.0182-8e-4*r;return[n+c*Math.cos(s),a+c*Math.sin(s),.025+.01*r]},[t<0?7872536:2185569,1]);for(let l=-4;l<=4;l++){const i=.476*l,r=(f,u,p)=>[n+Math.sin(i)*f+Math.cos(i)*u,a+Math.cos(i)*f-Math.sin(i)*u,p],s=l?.025:.027,c=l?78e-5:.00123;e.quad(r(.022,-c,.021),r(.022,c,.021),r(s,c,.021),r(s,-c,.021),l?Gn:o)}ue(e,n,a+.008,.0376,.0021,.0094,Gn)}function E2(e,t,a,n){n0(e,a*.087,n+.002,t===1?pe[1]:11528447,a>0,!0);for(let o=0;o<3;o++){const l=(s,c,f)=>[a*(.124+s),n+(1-o)*.0115+c-s*.078,f-s*.08];ge(e,l,.032,.0109,.0031,.018,[[6e-4,.0245,qe],[.0015,.0255,ye]],Lt);const i=1-(o+.5)/3,r=[a<0?16730158:pe[t],a<0?21:22,1.2];e.grid(1,1,(s,c)=>l(-.011+.011*s,(c-.5)*.0028,.0259),r,[i,0,i,1]);for(let s=0;s<3;s++)e.grid(1,1,(c,f)=>l(.004+.0028*s+.0014*c,(f-.5)*.0043,.0263),s===1?Gn:ye)}}function G2(e,t,a,n){const o=a<0?16725031:pe[t];t===3?(n0(e,a*.096,n-.008,2895927,!1),n0(e,a*.127,n-.008,a<0?15147545:701834,!0)):t===5?N2(e,a,n):n0(e,a*.133,n-.002,a<0?15608347:14862104,a>0);for(let l=0;l<5;l++){const i=(l+.5)/5,r=a*(t===3?.089+.011*l:t===5?.141:.077+.007*l),s=n+(t===3?.015:t===5?.009*(l-2):-.002),c=t===3?.0087:.0045,f=t===7?.009+i*.011:.0057;ue(e,r,s,.021,c+.002,f+.002,zt),ue(e,r,s,.0216,c,f,[o,a<0?21:22,1.24],[i,0,i,1]),ue(e,r,s+f*.5,.0219,c,85e-5,ye)}}function B2(e,t,a,n){const o=[-.014,-.016,0,-.0155,0,-.0285,0,-.0345][t],l=t===3?.031:.027,i=t===0?Gt:t===1?qe:Ce,r=t===0?Gt:t===7?qe:[pe[t],15,1.37],s=(p,h,d)=>{const m=Math.sin(Math.PI*p);return[a*D(.037,n-.005,p),o+.012-.024*p+(l+.002*m-.003*p)*h,d+.003*m-.005*p]},c=(p,h,d,m,v)=>e.grid(10,1,(x,y)=>s(x,D(p,d,y),D(h,m,y)),v);c(.73,-.011,1.1,.01,qe),c(1.1,.01,1,.015,t===7?Ce:ye),c(1,.015,.89,.017,i),c(.89,.017,.8,.015,qe),c(.8,.015,-.84,.015,t===3?Lt:Ce),c(-.84,.015,-1,.016,r),c(-1,.016,-1.1,.012,t===0?ye:qe),c(-1.1,.012,-1.1,-.011,qe),ge(e,(p,h,d)=>[a*(.11+p),o+h-.075*p,d],.087,t===3||t===5?.055:.043,.009,.009,[[.001,.017,zt],[.0025,.02,qe],[.004,.019,zt]],t===7||t===5?Ce:Lt),t===0||t===1?E2(e,t,a,o):G2(e,t,a,o)}function Zs(e,t,a){const n=t===0||t===4?Gt:We(pe[t],t===6?1:.77);Hn(e,0,0,48,a+.005,.043,[[a+.005,.048,zt],[a+.0033,.051,qe],[a+.0017,.052,n],[a,.051,qe]]),e.grid(12,12,(o,l)=>{const i=2*o-1,r=2*l-1,s=i*Math.sqrt(1-.5*r*r),c=r*Math.sqrt(1-.5*i*i);return[a*s,a*c,.0545-.0035*(s*s+c*c)]},[1053725,F.badge],([o,l])=>[o/a,l/a])}function _2(e,t){const a=t===2,n=t===6,o=n?.052:a?.057:.061,l=n?[14665892,1]:Gt,i=[t===0?2632503:t===4?5122591:3810336,15];Hn(e,0,0,56,o,-.018,[[o,.015,Lt],[o+5e-4,.023,qe],[o-.002,.028,l],[o-.0045,.031,t===0?qe:l],[o-.005,.032,zt],[o-.006,.037,i],[o-.009,.042,i],[o-.012,.044,i],[.034,.044,i]],zt);for(let r=0;r<6;r++){const s=C*(r+(n?0:.5))/6,c=o-(n?.0116:.0128);g0(e,Math.cos(s)*c,Math.sin(s)*c,.044,t===4?.0029:.0038)}Zs(e,t,n?.031:a?.0338:.035)}function O2(e,t){const a=t===3;ge(e,(o,l,i)=>{const r=U(-.02,.029,i);return[o*D(.76,1,r),l*D(.84,1,r),i]},.132,a?.115:.111,a?.019:.026,-.02,[[0,.019,Lt],[.0015,.028,qe],[.004,.035,a?ye:qe],[.007,.042,ye],[.009,.044,qe]],[a?3750977:3156524,15]);for(const o of[-1,1]){a||g0(e,0,.043*o,.044,.0039);for(const l of[-1,1])g0(e,o*(a?.044:.04),l*(a?.037:.029),.044,a?.0058:.0047)}Zs(e,t,a?.035:.033)}function H2(e,t){const a=t===5,n=a?-.001:-.005,o=(l,i,r)=>[l,n+i,r];ge(e,(l,i,r)=>[l*D(.76,1,U(-.015,.042,r)),i-.001,r],.136,.097,a?.02:.024,-.015,[[0,.022,Ce],[.002,.031,a?qe:Lt],[.005,.037,a?Gt:Ce],[.007,.042,qe]],a?Ce:Lt),ge(e,o,.114,.066,.011,.041,[[.001,.046,qe],[.003,.049,a?Gt:qe],[.0044,.0475,U2]],We(329484)),ue(e,0,n,.048,.068,.034,[pe[t],4],[.354,.023,.646,.227]);for(const l of[-1,1])if(a){ue(e,.044*l,n,.048,.0036,.035,We(l<0?16755266:3669989));for(const i of[-1,1])g0(e,l*.056,n+.03*i,.043,.0041)}else for(let i=0;i<2;i++){const r=.038+.008*i;e.grid(1,1,(s,c)=>[l*(r+.004*s+.005*c),n-.015+.025*c,.049],We(i?16725536:pe[t]))}}function $2(e,t){const a=e.count,n=q1(t),{scale:o,radius:l,bottom:i}=n;if(I2(e,t,n),W2(e,t,l,i),t!==2&&t!==4&&t!==6)for(const r of[-1,1])B2(e,t,r,l);t===5||t===7?H2(e,t):t===1||t===3?O2(e,t):_2(e,t),e.scaleFrom(a,o)}function Y2(e,t,a){const n=new xe,o=new xe,l=new xe,i=bn(e);let r=1/0;i?r=R2(n,o,l,t):(A2(n,e),P1(n,a??os(e,_n(ln(e))),lt[e].eye),Br(n,e),e2(o,e),i2(o,e,!t),$2(l,e));const s=n.geometry(),c=o.geometry(),f=l.geometry();R0(s),R0(c,[i?0:z0.x,z0.y[e],z0.z]);const u=X0(e),p=Math.cos(u.tilt),h=Math.sin(u.tilt);R0(f,[0,-u.y*p-u.z*h,u.y*h-u.z*p],256);const d=[],{surface:m}=s.attributes;for(let v=0;v<m.count;v++)m.getW(v)===es+23&&d.push(v);return{dash:s,rear:c,wheel:f,bareBars:r,rightGlass:d}}const Ke=256;let X2;function Z2(){const e=be(367403),t=new Uint8Array(Ke*Ke*4),a=new Float32Array(Ke*Ke),n=(i,r)=>(i&Ke-1)+(r&Ke-1)*Ke,o=64,l=Float32Array.from({length:o*o*2},e);for(let i=0;i<Ke;i++)for(let r=0;r<Ke;r++){const s=r*o/Ke+(e()-.5)*.12,c=i*o/Ke+(e()-.5)*.12;let f=10,u=10;for(let d=Math.floor(c)-1;d<=Math.floor(c)+1;d++)for(let m=Math.floor(s)-1;m<=Math.floor(s)+1;m++){const v=2*((m&o-1)+(d&o-1)*o),x=s-m-l[v],y=c-d-l[v+1],b=x*x+y*y;u=Math.min(u,Math.max(f,b)),f=Math.min(f,b)}const p=n(r,i),h=U(0,.32,Math.sqrt(u)-Math.sqrt(f));a[p]=.21+.55*h-f*.18+.32*(e()-.5),t[p*4+2]=Math.round(255*Rt(a[p])),t[p*4+3]=Math.round(255*e())}for(let i=0;i<Ke;i++)for(let r=0;r<Ke;r++){const s=n(r,i)*4,c=a[n(r-1,i)]-a[n(r+1,i)],f=a[n(r,i-1)]-a[n(r,i+1)];t[s]=Math.round(255*Rt(.5+.67*c)),t[s+1]=Math.round(255*Rt(.5+.67*f))}return t}function J2(){return X2??=Z2()}function K2(){const e=new no(J2(),Ke,Ke);return e.magFilter=so,e.minFilter=oo,e.wrapS=e.wrapT=rs,e.generateMipmaps=!0,e.anisotropy=2,e.needsUpdate=!0,e}function Q2(e,t,a){const{position:n,surface:o}=e.attributes,{planes:l}=new na().setFromProjectionMatrix(a),i=new Le,r=new Uint8Array(n.count);for(let f=0;f<n.count;f++){i.fromBufferAttribute(n,f).sub(t);const u=o.getW(f)===23?.1:.02;for(let p=0;p<l.length;p++)l[p].distanceToPoint(i)<-u&&(r[f]|=1<<p)}const s=e.index.array,c=[];for(let f=0;f<s.length;f+=3){const u=s[f],p=s[f+1],h=s[f+2];r[u]&r[p]&r[h]||c.push(u,p,h)}return R1(e,c)}function ec(e,t){const a=bn(e)?null:ln(e);return[0,-1,1].map(n=>{const o=T1(e,n),l=!n&&bn(e),i=new Le(...l?D1:o.position),r=new Ie(...o.offset,o.curvature),s=new Le(...o.normal);a&&n&&(i.fromArray(Ko(a,n).glass(0,0)),r.y+=i.y-o.position[1]);const c=n?new Mo(27,2,.065,360):new Mo(e===2||e===4||e===6?25.5:21,l?3:2.4,.06,360);a&&n?c.lookAt(new Le(r.x,r.y,r.z).normalize().reflect(s)):c.lookAt(...o.axis),c.updateMatrixWorld();const f=c.projectionMatrix.clone().multiply(c.matrixWorldInverse),u=c.quaternion.clone(),p=t&&Q2(t,i,f);return{position:i,center:r,normal:s,project:f,camera:c,rotation:u,tail:l,body:p}})}function tc(e){for(const{body:t}of e)if(t){for(const a in t.attributes)t.deleteAttribute(a);t.dispose()}}function Cc(e,t){for(const{center:a,normal:n,camera:o,rotation:l,project:i,tail:r}of e){if(r)continue;const s=new Le(a.x-t[0],a.y-t[1],a.z-t[2]);o.position.set(0,0,0),o.lookAt(s.normalize().reflect(n)),o.updateMatrixWorld(),l.copy(o.quaternion),i.multiplyMatrices(o.projectionMatrix,o.matrixWorldInverse)}}function nc(e,t){const{camera:a,position:n,rotation:o}=e,l=t.frame.matrixWorld;return a.position.copy(n).applyMatrix4(l),a.quaternion.setFromRotationMatrix(l).multiply(o),a}class Ic{left=new P0(2,1);rear=new P0(3,1);right=new P0(2,1);next=0;views=0;remaining=0;fresh=!0;stopped=!0;reset(){this.fresh=!0}draw(t,a,n,o,l,i,r,s){const c=l==="low",f=c?60:l==="ultra"?256:l==="high"?168:96,u=Math.round(s[0].camera.aspect*1.5*f);(f!==this.left.height||u!==this.rear.width)&&(this.left.setSize(2*f,f),this.rear.setSize(u,Math.round(1.5*f)),this.reset());const p=r?3:2;(p>this.views||i===0&&!this.stopped)&&this.reset(),this.stopped=i===0,this.views=p,r&&f!==this.right.height&&this.right.setSize(2*f,f);const h=c?30:l==="ultra"?90:60;this.remaining+=h*i;const d=this.fresh?p:Math.min(p,Math.floor(this.remaining+1e-7));if(!d)return;this.remaining=this.fresh?0:Math.max(0,this.remaining-Math.floor(this.remaining+1e-7)),this.fresh=!1;const m=t.getRenderTarget(),v=n.reflected.value,x=a.fx.visible,y=o.root.visible,b=o.body.geometry;a.fx.visible=!1,o.root.visible=!0,n.reflected.value=0;try{for(let g=0;g<d;g++){const M=this.next%p;this.next=(M+1)%p;const w=s[M],k=nc(w,o);o.body.geometry=w.body??b,t.setRenderTarget(M===0?this.rear:M===1?this.left:this.right),a.render(t,k)}}finally{o.body.geometry=b,a.fx.visible=x,o.root.visible=y,n.reflected.value=v,t.setRenderTarget(m)}}dispose(){this.left.dispose(),this.right.dispose(),this.rear.dispose()}}const oc=`attribute vec4 surface;
uniform vec3 uSeat;
varying vec2 vUV;
varying vec3 vPoint;
varying vec3 vNormal;

void main(){
  vUV=uv;
  vPoint=position-uSeat;
  vNormal=normal;
  // The shared exterior glass batch also contains the lamp covers.
  if(surface.w!=16. && surface.w!=17.) gl_Position=vec4(2.,2.,2.,1.);
  else gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);
}
`,sc=`uniform vec3 uEye;
uniform vec4 uGlass;
uniform vec3 uPrimary;
uniform vec3 uSecondary;
uniform float uRain;
uniform float uTravel;
uniform vec2 uRainAxis;
varying vec2 vUV;
varying vec3 vPoint;
varying vec3 vNormal;

// Water clings to the side glass outside the sweep of the front blades.
// The pattern is measured along the car, independent of the camera pose.
vec2 droplets(vec2 p,bool mist){
  // Fine beads adhere to the side window while larger ones slide down
  // it. Use different spacing so that the two populations don't line up.
  vec2 q=mist?vec2(63.,74.)*p:vec2(18.,20.)*p;
  bool tilted=dot(uRainAxis,uRainAxis)>.001;
  if(!mist){
    q.x-=uTravel*(tilted?.009:.023);
    if(!tilted) q.y+=uTravel*.0013;
  }
  vec3 v=fract(floor(q).xyx*vec3(.1031,.11369,.13787));
  v+=dot(v,v.yzx+19.19);
  vec3 seed=fract((v.xxy+v.yzz)*v.zyx);
  vec2 d=fract(q)-.15-.70*seed.xy;
  float life=1.;
  if(tilted && !mist) {
    // Stagger the beads. Rotating a travelled distance of several kilometres
    // here would make the window flicker as the car turns onto a wall.
    float phase=fract(seed.z*17.+uTravel*(.008+.006*seed.x));
    life=smoothstep(.0,.15,phase)*(1.-smoothstep(.74,1.,phase));
    vec2 slide=vec2(.14+.53*abs(uRainAxis.x),.58*uRainAxis.y);
    d=fract(q)-.32-.36*seed.xy-slide*(phase-.5);
  }
  if(!mist){
    d.x*=.78-.35*abs(uRainAxis.x);
    d.y*=1.-.34*max(0.,uRainAxis.y);
  }
  float radius=mist?.029+.053*seed.z:.023+.046*seed.z;
  float aa=clamp(.57*length(fwidth(q)),.006,.095);
  float wet=uRain*life*(mist?.69:smoothstep(.24,.4,seed.z));
  float mask=1.-smoothstep(radius-aa,radius+aa,length(d));
  vec2 lens=d/radius;
  float glint=1.-smoothstep(.09,.47+.45*aa/radius,length(lens-vec2(-.28,.47)));
  float caustic=smoothstep(.18,.84,-lens.y+.12*lens.x);
  return vec2(wet*mask,.049+glint*1.58+caustic*.94+(mist?.15:0.));
}

void main(){
  vec3 n=normalize(vNormal),ray=normalize(vPoint-uEye);
  float grazing=1.-abs(dot(n,ray));
  vec3 tint=vec3(.095,.16,.20);
  float opacity=.016+.10*pow(grazing,4.);
  if(abs(n.x)>.65){
    opacity+=.036;
    if(uRain>.001){
      vec2 bead=droplets(vPoint.zy,false);
      vec2 spray=droplets(vPoint.zy,true);
      if(spray.x>bead.x) bead=spray;
      vec3 light=mix(uPrimary,uSecondary,smoothstep(-.16,.16,vPoint.y));
      vec3 sheen=mix(vec3(.83,.92,1.),light,.17);
      float wet=bead.x*.72;
      tint=mix(tint,sheen*bead.y,wet/(opacity+wet));
      opacity+=wet;
    }
  }else{
    // The dark ceramic frit fades into a band of 4 mm dots at the seal.
    vec2 extent=uGlass.yx;
    vec2 d=min(vUV,1.-vUV)*extent;
    float border=1.-smoothstep(.004,.024,min(d.x,d.y));
    vec2 cell=250.*vUV*extent;
    float filterWidth=max(fwidth(cell.x),fwidth(cell.y));
    float dots=1.-smoothstep(.15,.36,length(fract(cell)-.5));
    float frit=border*mix(dots,.22,smoothstep(.20,.68,filterWidth));
    tint*=1.-.85*frit;
    opacity+=.46*frit+.064*smoothstep(.856,1.,vUV.x);
    // A faint reflection where the ray hits the top of the scuttle.
    vec3 r=reflect(ray,n);
    float t=(-.265-vPoint.y)/min(r.y,-.001);
    vec3 hit=vPoint+t*r;
    float dash=smoothstep(.0,.095,t)*(1.-smoothstep(.24,.50,t))
      *smoothstep(-1.48,-1.22,hit.z)*(1.-smoothstep(-.82,-.61,hit.z));
    tint+=dash*mix(uPrimary,uSecondary,smoothstep(-.25,.49,hit.x))*.23;
    opacity+=dash*.044;
  }
  gl_FragColor=vec4(tint,opacity);
}
`,ac=`// x is measured across the car, y up the curved windscreen from its lower
// edge. zw give the blade offset and inner reach from the spindle, in metres.
uniform vec4 uGlass;
uniform vec4 uSpindles[2];
uniform sampler2D uPane;
uniform vec3 uWipe;
vec4 onGlass(vec2 xy) {
  vec2 uv=xy/uGlass.xy+vec2(.5,0.);
  vec2 size=vec2(textureSize(uPane,0));
  return texture2D(uPane,(uv*(size-1.)+.5)/size);
}

float bladeAngle(float angle, bool passenger) {
  return passenger ? angle*.78 : angle;
}
`,ic=`// All parts are in metres relative to the same driver. Only articulated
// controls and the gauge glyphs move within this frame.
attribute vec4 surface;
attribute float contact;
uniform float uDigitScale;
uniform float uModel;
uniform vec4 uDash;
uniform float uDraft;
uniform vec2 uPedals;
uniform vec3 uEye;
uniform vec4 uMirrorCenter[3];
uniform vec3 uMirrorNormal[3];
uniform mat4 uMirrorProject[3];
varying vec3 vMirror;
varying vec3 vEye;
varying vec3 vLocal;
varying vec3 vNormal;
varying vec4 vData;
varying vec2 vUV;
varying vec2 vFinish;

void main(){
  float group=floor(surface.w/32.);
  float kind=surface.w-group*32.;
  vec3 p=position;
  vec3 n=normal;
  vData=vec4(surface.rgb,kind);
  vFinish=vec2(contact,group);
  vUV=uv;
  vLocal=position;
  if(kind==18. || kind==19. || kind==23.) {
    int index=kind==19.?0:kind==18.?1:2;
    vec4 center=uMirrorCenter[index];
    vec3 axis=uMirrorNormal[index];
    vec3 delta=p-center.xyz;
    vec3 tangent=delta-axis*dot(delta,axis);
    vec3 ray=reflect(p-uEye,normalize(axis+center.w*tangent));
    vMirror=(uMirrorProject[index]*vec4(ray,0.)).xyw;
  }
  // Centre the speed, gear and nitro readouts as the digit count changes.
  if(kind>=5. && kind<=12.) {
    float value=kind<8. ? uDash.x : uDash.z;
    float divisor=kind==5.||kind==9. ? 100. : kind==6.||kind==10. ? 10. : 1.;
    if(kind!=8.) {
      float missing=value<10. ? 2. : value<100. ? 1. : 0.;
      p.x-=missing*(kind<8. ? .016 : .0085)*uDigitScale;
      if(divisor>1. && value<divisor) p.x=0.;
    }
    if(kind!=12.) {
      float digit=kind==8. ? (uDash.y<0.?10.:uDash.y) : mod(floor(value/divisor),10.);
      vUV.x=(digit+uv.x)/12.;
      vUV.y=.75+.25*uv.y;
    }
    vLocal=p;
  }
  if((kind>=9. && kind<=12.) || kind==14.)
    vData.rgb=mix(vData.rgb,vec3(1.05,1.5,.12),uDraft);
  if(kind==13.) vData.rgb*=(uv.x>uDash.w?.115:1.)*(.79+.29*uv.y);
  if(kind==14. && uv.x>uDash.z*.01) vData.rgb*=.13;
  // The SP's mechanical needle has a fixed pivot in the tachometer face.
  if(kind==27.) {
    vec2 pivot=uv*uDigitScale;
    float a=(.5-clamp(uDash.w,0.,1.))*2.832;
    float c=cos(a),s=sin(a);
    p.xy=pivot+mat2(c,s,-s,c)*(p.xy-pivot);
    vData.a=3.;
  }
  if(kind==21. || kind==22.) {
    bool idle=uv.x>(kind==21.?uPedals.x:uPedals.y);
    if(idle) vData.rgb=uModel==8.?vec3(.72,.70,.67):vec3(.26,.30,.39);
    vData.a=idle && uModel==8.?1.:3.;
  }
  if(group==15.) {
    // The H1's paired brake levers move about the pins on the handlebar.
    float side=sign(p.x);
    vec2 pin=vec2(side*uv.x,uv.y);
    float angle=side*.095*uPedals.x;
    float c=cos(angle),s=sin(angle);
    mat2 pull=mat2(c,s,-s,c);
    p.xz=pin+pull*(p.xz-pin);
    n.xz=pull*n.xz;
  }
  if(group==9. || group==10.) {
    float pressure=group==9.?uPedals.x:uPedals.y;
    float c=cos(.10*pressure),s=sin(.10*pressure);
    mat2 hinge=mat2(c,s,-s,c);
    p.yz=uv+hinge*(p.yz-uv);
    n.yz=hinge*n.yz;
  }
  if((group==6. || group==7.) && uWipe.x>0.) {
    bool passenger=group==7.;
    vec2 pivot=uSpindles[passenger?1:0].xy;
    float angle=bladeAngle(uWipe.x,passenger);
    float c=cos(angle),s=sin(angle);
    vec2 swept=pivot+mat2(c,-s,s,c)*(uv-pivot);
    p+=onGlass(swept).xyz-onGlass(uv).xyz;
  }
  vNormal=normalMatrix*n;
  vEye=(modelViewMatrix*vec4(p,1.)).xyz;
  gl_Position=projectionMatrix*vec4(vEye,1.);
}
`,rc=`// Shared by the dash, moving controls and shoulder view. Normals and light
// directions are in view space. All patterns stay in the part's local space.
uniform float uModel;
uniform float uTheme;
uniform float uStudio;
uniform float uTunnel;
uniform float uDanger;
uniform vec4 uWash;
uniform vec3 uPrimary;
uniform vec3 uSecondary;
uniform vec3 uHorizon;
uniform vec3 uSceneSun;
uniform highp sampler2DShadow uSunDepth;
uniform mat4 uSunVP;
uniform vec2 uSunTexel;
uniform vec3 uGravity;
uniform vec3 uPaint;
uniform vec3 uLampColor;
uniform mat3 uViewToCabin;
uniform vec3 uEye;
uniform mat3 uCityFrame;
uniform samplerCube uCity;
uniform samplerCube uCityNext;
uniform float uCityMix;
uniform float uCabinLow;
uniform vec4 uCabinLights[4];
uniform vec4 uSill;
uniform vec4 uHeader;
uniform vec3 uThread;
uniform sampler2D uNoise;
uniform sampler2D uGrain;
uniform sampler2D uGlyphs;
varying vec3 vEye;
varying vec3 vLocal;
varying vec3 vNormal;
varying vec2 vUV;
varying vec2 vFinish;

// The paired tows of a 2x2 carbon twill catch light in opposite directions.
// Fade to the mean fibre coverage before individual tows become sub-pixel.
float twill(vec2 p,vec3 n) {
  vec2 q=vec2(p.x+.61*p.y,p.y-.61*p.x)*241.;
  float detail=1.-smoothstep(.22,.61,max(fwidth(q.x),fwidth(q.y)));
  vec2 cell=fract(q)-.5;
  float warp=step(2.,mod(floor(q.x)+floor(q.y),4.));
  float roll=mix(cell.x,cell.y,warp);
  float thread=1.-3.7*roll*roll;
  float sheen=mix(.63+.31*n.x,1.18-.28*n.x,warp);
  return 1.+detail*(thread*sheen-.61)*.72;
}

// The crossed seams are sewn in panel space. Differentiate the height
// across the actual surface so the padding rolls into the stitches on
// doors, a tilted seat back and a curved glovebox without separate meshes.
float quilt(vec2 uv,inout vec3 n) {
  vec2 p=uv/vec2(.044,.060);
  vec2 cell=vec2(p.x+p.y,p.x-p.y);
  vec2 distanceToSeam=abs(fract(cell+.5)-.5);
  float d=min(distanceToSeam.x,distanceToSeam.y);
  float across=max(fwidth(cell.x),fwidth(cell.y));
  float fade=1.-smoothstep(.13,.52,across);
  float height=.00175*smoothstep(.0,.245,d)+.002*distanceToSeam.x*distanceToSeam.y;
  vec3 dx=dFdx(vEye),dy=dFdy(vEye);
  vec3 u=cross(dy,n),v=cross(n,dx);
  float area=dot(dx,u);
  vec3 tilt=(u*dFdx(height)+v*dFdy(height))*sign(area)/max(1.e-10,abs(area));
  n=normalize(n-fade*clamp(tilt,vec3(-.4),vec3(.4)));
  float press=1.-smoothstep(.012,.132,d);
  float f=max(.005,across*.5);
  float seam=1.-smoothstep(.011-f,.011+f,d);
  float run=8.*(distanceToSeam.x<distanceToSeam.y?cell.y:cell.x);
  float thread=mix(1.-smoothstep(.29,.38,abs(fract(run)-.5)),.66,smoothstep(.027,.095,across));
  return 1.+fade*(.045-.39*press+.34*thread*seam);
}

float webbing(vec2 uv) {
  vec2 loom=uv*vec2(576.,704.);
  float fade=1.-smoothstep(.27,.76,max(fwidth(loom.x),fwidth(loom.y)));
  return 1.+fade*(.20*cos(6.283*loom.x)+.13*cos(6.283*loom.y+3.142*floor(loom.x)));
}

// Staggered holes in the stamped speaker covers. Beyond the scale at
// which individual holes resolve, use the open area of the whole sheet.
float speakerMesh(vec2 p) {
  vec2 q=p*vec2(314.,362.);
  float px=clamp(max(fwidth(q.x),fwidth(q.y)),.01,1.);
  float r=length(fract(q+vec2(.5*floor(q.y),0.))-.5);
  float hole=1.-smoothstep(.354-.38*px,.354+.38*px,r);
  return 1.-mix(.93*hole,.37,smoothstep(.35,.78,px));
}

// A rolled lip on the sunlit side of each perforation. Average both the
// hole and the lip over a pixel so they do not crawl as the wheel rotates.
vec2 punches(vec2 coord) {
  vec2 q=coord*vec2(242.,267.);
  float px=max(fwidth(q.x),fwidth(q.y));
  vec2 cell=fract(q+vec2(.5*floor(q.y),0.))-.5;
  float r=length(cell);
  float aa=clamp(.45*px,.024,.26);
  float core=1.-smoothstep(.157-aa,.157+aa,r);
  float lip=(1.-smoothstep(.035,.078+aa,abs(r-.193)))*cell.y;
  return mix(vec2(core,lip),vec2(.078,0.),smoothstep(.32,.74,px));
}

// Reflections are constrained to the windscreen, side windows and rear
// glass. p and ray are relative to the nominal driver, even on a
// shoulder check. Rougher finishes see a softer version of each opening.
float glazing(vec3 p,vec3 ray,float rough) {
  if(uModel==8.) return 1.;
  float softness=.023+.21*rough;
  vec2 signXZ=step(vec2(0.),ray.xz);
  vec2 limits=mix(vec2(uSill.x,uHeader.x),vec2(uSill.y,uHeader.w),signXZ);
  vec2 distance=(limits-p.xz)*(2.*signXZ-1.)/max(abs(ray.xz),vec2(.001));
  float t=clamp(min(distance.x,distance.y),0.,3.);
  float open=smoothstep(-softness,softness,p.y+t*ray.y-uSill.z);
  if(uModel>=6. || ray.y<=.0) return open;
  // Project the headliner onto the trim along this ray. The brow casts
  // its own soft shadow, well behind the foot of the raked windscreen.
  vec2 hit=p.xz+ray.xz*max(0.,uSill.w-p.y)/max(.001,ray.y);
  vec2 delta=min(hit-vec2(uSill.x+.164,uHeader.y),vec2(uSill.y-.164,uHeader.z)-hit);
  return open*(1.-smoothstep(-softness,softness,min(delta.x,delta.y)));
}

// Bridge structures and city canopies already cast into this depth map
// for the bonnet. Only admit the direct component through illuminated panes.
float sunlightAtPane(vec3 ray,vec3 p) {
  float open=glazing(p,ray,.29);
  if(uSunTexel.x==0. || uGravity.y>-.81) return open;
  vec3 world=cameraPosition+vEye*mat3(viewMatrix);
  vec3 uv=(uSunVP*vec4(world,1.)).xyz*.5+.5;
  uv.z-=.000071;
  vec2 offset=.68*uSunTexel;
  return open*.5*(texture(uSunDepth,uv+vec3(offset,0.))+texture(uSunDepth,uv-vec3(offset,0.)));
}

vec3 reflections(vec3 ray,float rough) {
  vec3 world=ray*mat3(viewMatrix)*uCityFrame;
  // The starting probe is 256 px, local captures are 64 or 96 px.
  float lod=log2(float(textureSize(uCity,0).x))-5.8+4.8*rough;
  vec3 rgb=textureLod(uCity,world,lod).rgb;
  if(uCityMix>0.){
    lod=log2(float(textureSize(uCityNext,0).x))-5.8+4.8*rough;
    rgb=mix(rgb,textureLod(uCityNext,world,lod).rgb,uCityMix);
  }
  return min(rgb,vec3(1.7));
}

vec3 trim(float kind,vec3 paint) {
  vec3 eye=normalize(-vEye), n=normalize(vNormal+vec3(0.,0.,1.e-7));
  if(dot(n,eye)<0.) n=-n;
  float day=float(uTheme==1. || uTheme==3.)*(1.-uTunnel);
  vec3 p=uViewToCabin*vEye+uEye;
  float side=smoothstep(.10,.58,abs(p.x));
  float height=smoothstep(-.87,-.21,p.y);
  float exposure=(.84+.158*day-.19*uTunnel+.032*uWash.w)*(.45+.55*height);
  if(uStudio>.5) exposure=(uModel==8.?.87:1.074)*(.68+.32*height);
  if(uDanger>.5) exposure*=.52;
  if(kind==28.) return paint*vec3(.34,.355,.38)*exposure;

  float group=floor(vFinish.y+.5);
  bool wrapped=group==14. || group==11. || group==12.;
  vec2 coord=wrapped?vUV:vLocal.xy+vLocal.z*vec2(-.83,.74);
  if(group==13.) coord=vec2(vLocal.x,vLocal.y+.32*vLocal.z);
  bool metal=kind==1.;
  vec4 detail=vec4(0.);
  // The dashboard and door rolls turn through all three axes. A single
  // planar projection would stretch the hide along their curved returns.
  if(!wrapped && !metal && group!=13. && (kind==15. || kind==24. || kind==30.)){
    vec3 d=cross(dFdx(vLocal),dFdy(vLocal));
    vec3 w=abs(d)/max(1.e-14,max(abs(d.x),max(abs(d.y),abs(d.z))));
    w*=w;
    w*=w;
    w/=max(.001,w.x+w.y+w.z);
    coord=w.x>w.y && w.x>w.z?vLocal.zy:w.y>w.z?vLocal.xz:vLocal.xy;
    if(uCabinLow<.5){
      detail=w.x*texture2D(uGrain,vLocal.zy/.176,-.28)
            +w.y*texture2D(uGrain,vLocal.xz/.176,-.28)
            +w.z*texture2D(uGrain,vLocal.xy/.176,-.28)-.5;
    } else detail=texture2D(uGrain,coord/.176,-.28)-.5;
  } else if(kind!=25. && kind!=31.) detail=texture2D(uGrain,coord/.176,-.28)-.5;
  float rough=.60, specular=.094, bump=.12;
  float grain=.17*detail.a+.11*detail.b;
  float facing=max(0.,dot(n,eye));
  float edge=1.-facing;
  bool chrome=group==3. && uModel==6. && (metal || kind==31.);
  if(kind==25.){
    // The door sill and outboard mirror shells are exposed bodywork.
    paint=uPaint*.75;
    rough=.19;
    specular=.38;
    grain=0.;
    bump=0.;
  } else if(metal){
    // The brush direction is explicit on long pulls and spokes. Cast
    // hardware has short, finer tool marks with no long projected stripes.
    vec2 tool=wrapped?vec2(.126,3.31):vec2(.46,2.42);
    float brush=texture2D(uNoise,coord*tool,-.25).b-.5;
    rough=.255+.044*brush;
    specular=.84+.071*brush;
    grain=(wrapped?.21:.11)*brush+.06*detail.a;
    bump=.022;
    paint*=wrapped?.79:.73;
    if(group==12.){
      float screen=speakerMesh(coord);
      paint*=screen;
      specular*=screen*.51;
    }
  } else if(kind==2.){
    paint*=twill(coord,n);
    rough=.32;
    specular=.17;
    bump=.024;
  } else if(kind==15. || kind==24.){
    // Pebbled hide and perforated grips. The grip's developed coordinates
    // follow the wheel arc, not a flat projection through its cross-section.
    if(group==11.) paint*=quilt(coord,n);
    rough=.478+.14*detail.a;
    specular=.181+.066*detail.b;
    bump=.287;
    grain=detail.b*.31+detail.a*.15;
    if(kind==24.){
      vec2 hole=punches(coord);
      paint*=1.-.83*hole.x+hole.y*.77;
      specular*=1.-hole.x;
    }
  } else if(kind==29.){
    specular=.056;
    rough=.68;
    paint*=.69;
    bump=.09;
  } else if(kind==30.){
    // Soft suede scatters at grazing angles, webbing has a ribbed selvage.
    specular=.071;
    rough=.81;
    bump=.14;
    grain=.44*detail.a+.14*detail.b;
    paint*=.85+.41*edge;
    if(group==12.) paint*=webbing(coord);
  } else if(kind==31.){
    specular=.42;
    rough=.12;
    bump=0.;
    grain=0.;
  }

  // The thread sits directly in the restraint's curved upholstery. Sample
  // only the letter cell, keeping the whole cabin in the opaque depth pass.
  if(group==13.){
    vec2 uv=vec2(.5,.56445)+(clamp(vUV,0.,1.)-.5)*vec2(.172,.104);
    float stitch=texture2D(uGlyphs,uv,-.37).a;
    float edge=max(abs(vUV.x-.5),abs(vUV.y-.5));
    stitch*=1.-smoothstep(.48,.50,edge);
    paint=mix(paint,uThread*(1.33+.32*detail.a)*vFinish.x,stitch);
    specular=mix(specular,.082,stitch);
  }
  n=normalize(n+bump*vec3(detail.rg,detail.a*.64));
  vec3 r=reflect(-eye,n);
  vec3 ray=uViewToCabin*r;
  vec3 axis=uViewToCabin*n;
  float top=clamp(.51+.49*axis.y,0.,1.);
  float sky=glazing(p,ray,rough);
  vec3 key=mix(vec3(.88,.93,1.),vec3(1.,.938,.865),day);
  if(uStudio>.5) key=vec3(.985,.989,1.);
  vec3 rim=mix(uPrimary,uSecondary,smoothstep(-.56,.94,p.x));
  vec3 sun=mat3(viewMatrix)*uSceneSun;
  float incident=day>0.?day*sunlightAtPane(uViewToCabin*sun,p):0.;
  float sunlight=incident*max(0.,dot(n,sun));
  float power=mix(161.,7.,sqrt(rough));
  float driver=clamp(.9-.65*p.x,.22,1.);
  float window=max(0.,dot(axis,vec3(-.781,.591,.198)))*driver;
  float overhead=uModel>=6.?1.:smoothstep(.0,.48,uHeader.y-p.z);
  float spill=mix(.72,1.,max(overhead,window));
  vec3 diffuse=key*(.215+.655*top+.079*side+.25*window)*spill+uHorizon*sunlight*.21;
  // Soft shadow beneath the hooded instruments and over the pedal box.
  // Exposed mirror arms have an unobstructed view of the sky.
  if(uModel!=8. && group!=3.) {
    float brow=smoothstep(.24,.51,-p.y)*smoothstep(.51,.75,-p.z);
    diffuse*=1.-.24*brow;
  }
  // A broad lobe from the windscreen and edge reflections from the side
  // windows trace the machined rolls. Painted recesses receive no clear coat.
  float front=pow(max(0.,dot(ray,vec3(-.117,.647,-.753))),power*.26);
  float shoulder=pow(max(0.,dot(abs(ray),vec3(.882,.424,.206))),power*.62);
  float ribbon=smoothstep(.08,.22,ray.y)*(1.-smoothstep(.24,.56,ray.y));
  float fresnel=edge*edge;
  float sideLobe=pow(max(0.,dot(ray,vec3(-.807,.552,-.209))),.104*power)*driver;
  vec3 spec=key*(.72*front+.59*shoulder+.17*ribbon+.048*top*top+.41*sideLobe);
  if(kind==15. || kind==24. || kind==30.){
    // The long driver's window is a broad light source, strongest on the
    // near bolster and left shoulder of the rim. Retain the broken grain.
    float rail=smoothstep(.18,.88,-ray.x)*smoothstep(-.51,.22,ray.y)
      *(1.-smoothstep(.29,.88,ray.y));
    float glaze=front+.75*sideLobe+1.07*rail;
    spec+=key*driver*glaze*(.41+.52*fresnel)*(1.04+1.13*detail.b);
    spec*=mix(.77,1.,sky);
  }
  spec+=rim*fresnel*.17+incident*uHorizon*pow(max(0.,dot(sun,r)),power*1.85);
  spec+=key*sky*(.12+.51*fresnel);
  if(uCabinLow<.5 || metal || kind==25. || kind==31.){
    vec3 env=reflections(r,chrome?.117:rough);
    spec+=env*(.08+.52*sky+.11*fresnel);
    diffuse+=env*.102*sky;
    if(chrome){
      // The open SP's polished mirror stem sees dark road beneath the
      // horizon and a narrow glint along its rolled shoulder.
      float upper=smoothstep(-.15,.37,ray.y);
      float streak=1.-smoothstep(.006,.064,abs(ray.y-.46-.23*ray.x));
      paint*=metal?.356:.68;
      specular=metal?.79:.49;
      spec=.46*spec+key*(.021+.066*upper+.54*streak)+env*(.06+.65*upper);
    }
  }
  if(uCabinLow<.5){
    // The four closest poles or tunnel tubes are weighted on the CPU once
    // per frame. Their glints track the vehicle and fade as it passes.
    vec3 tube=mix(uTheme==0.?uSecondary:uPrimary,vec3(.82,.91,1.),.5);
    for(int i=0;i<4;i++){
      vec4 src=uCabinLights[i];
      vec3 tint=src.w<0.?tube:uLampColor*(1.-.75*day);
      float strength=abs(src.w)*max(0.,dot(n,src.xyz));
      float glint=pow(max(0.,dot(r,src.xyz)),power);
      diffuse+=tint*(strength*.069);
      spec+=tint*(strength*glint*.94);
    }
  }
  if(metal) spec*=mix(vec3(1.),paint/max(.01,max(paint.r,max(paint.g,paint.b))),.59);
  // Diffuse the strongest reflections of the showroom softbox on the
  // rolled leather. Preserve the hide colour through each raised rib.
  if(uStudio>.5 && (kind==15. || kind==24.)) {
    float shine=specular*max(spec.r,max(spec.g,spec.b));
    specular/=1.+max(0.,shine-.094)*3.2;
  }
  // A matt dash pad suppresses bright sky reflections on the windscreen.
  if((group==1. || group==5.) && (kind==15. || kind==30.)) {
    specular*=.84-.29*day;
    diffuse*=1.-day*.115;
  }
  float cover=vFinish.x;
  vec3 color=paint*diffuse*(1.+grain)+spec*specular*cover;
  color+=rim*(.003+.007*top+.008*fresnel+.006*uWash.w)*(1.-.59*uTunnel)*cover;
  color+=uWash.rgb*(.007+.048*fresnel+.028*top)*(.24+.76*side);
  color*=exposure;
  // Roll off near-white daylight on nickel and chrome without clipping
  // the coloured bands reflected in the mirror arms or polished spokes.
  if(metal || kind==31. || kind==25.) {
    float peak=max(color.r,max(color.g,color.b));
    float excess=max(0.,peak-.57);
    color*=1.-(excess/(excess+.46))*(excess/max(.57,peak));
  }
  return color;
}
`,cc=`uniform vec3 uCabinAccent;
uniform vec4 uCluster;
uniform vec4 uDash;
uniform float uDigitScale;
uniform float uRain;
uniform vec4 uNav;
uniform vec2 uRivals[5];
uniform vec2 uGhost;
uniform sampler2D uLeft;
uniform sampler2D uRear;
uniform sampler2D uRight;
varying vec4 vData;
varying vec3 vMirror;

// Small beads remain on the exterior mirror even where the side window
// is clear. Keep the reflected lane readable through the centre of each.
vec3 wetMirror(vec3 color){
  vec2 q=vUV*vec2(22.,11.);
  vec3 seed=textureLod(uGrain,(floor(q)+.5)/256.,0.).rga;
  vec2 d=fract(q)-.16-.68*seed.xy;
  float r=.041+.081*seed.z;
  float px=clamp(.49*length(fwidth(q)),.012,.19);
  float lens=1.-smoothstep(r-px,r+px,length(d));
  float sparkle=1.-smoothstep(.02,.064+px,length(d+vec2(.022,.051)));
  vec3 film=.41*color+vec3(.79,.89,1.)*(.083+1.04*sparkle);
  return mix(color,film,.76*uRain*lens);
}

vec3 navigation() {
  vec3 color=texture2D(uGlyphs,vec2(vUV.x,vUV.y*.5),-.44).rgb;
  vec2 px=max(fwidth(vUV),vec2(.0005));
  float progress=.53125+.395833*uNav.z;
  float bar=1.-smoothstep(.014-px.y*.5,.014+px.y*.5,abs(vUV.y-.206));
  float fill=smoothstep(.53125-px.x,.53125,vUV.x)*(1.-smoothstep(progress,progress+px.x,vUV.x));
  float cursor=1.-smoothstep(.004,.004+px.x,abs(vUV.x-progress));
  color=mix(color,vData.rgb,bar*fill);
  color=mix(color,vec3(.93,.98,1.),cursor*(1.-smoothstep(.021,.021+px.y,abs(vUV.y-.206))));
  if(vUV.x<.5) {
    float nearest=1.;
    for(int i=0;i<5;i++)
      nearest=min(nearest,length((vUV-uRivals[i])*vec2(2.25,1.)));
    color=mix(color,vec3(.05,.025,.07),1.-smoothstep(.035,.042,nearest));
    color=mix(color,vec3(1.1,.29,.17),1.-smoothstep(.022,.030,nearest));
    float ghost=length((vUV-uGhost)*vec2(2.25,1.));
    color=mix(color,vec3(.04,.1,.18),1.-smoothstep(.037,.045,ghost));
    color=mix(color,vec3(.14,1.12,1.27),1.-smoothstep(.025,.032,ghost));
  }
  vec2 q=(vUV-uNav.xy)*vec2(2.25,1.);
  float s=sin(uNav.w), c=cos(uNav.w);
  vec2 arrow=mat2(c,s,-s,c)*q;
  float mark=max(max(.95*abs(arrow.x)+.54*arrow.y-.031,-arrow.y-.034),-.017-.5*abs(arrow.x)-arrow.y);
  color=mix(color,vec3(.02,.04,.12),1.-smoothstep(.004,.014,mark));
  color=mix(color,vec3(1.06),1.-smoothstep(-.006,.005,mark));
  // A quiet falloff under the mask of the LCD. Keep the moving route
  // and progress graphics on the same side of the glass as the lettering.
  vec2 panel=uModel==8.?vec2(fract(vUV.x*2.),vUV.y):vUV;
  vec2 border=min(panel,1.-panel)*vec2(uModel==8.?1.125:2.25,1.);
  float mask=smoothstep(.002,.047,min(border.x,border.y));
  float angle=normalize(vEye).x;
  float glow=smoothstep(.54,1.17,vUV.y-.22*vUV.x+.21*angle);
  vec3 film=vec3(.027,.034,.042)+uWash.rgb*.023;
  return color*(.64+.41*mask)+film*glow*mask;
}

// The readouts are separate quads on one continuous LCD. Use the actual
// position after digit centring so the plate stays fixed at 9/10/100.
vec3 gaugeFace() {
  vec2 p=(vLocal.xy/(uModel==8.?1.:uDigitScale)-vec2(0.,uCluster.x))*1000.;
  vec2 pixel=max(fwidth(p),vec2(.18));
  float x=abs(p.x);
  float rake=p.y-.18*p.x+normalize(vEye).x*42.;
  float reflection=smoothstep(9.,64.,rake);
  vec3 coat=(vec3(.027,.034,.042)+.012*uWash.rgb)*reflection;
  vec3 black=vec3(.012,.017,.025);
  vec3 result=black;
  if(uModel==2. || uModel==4. || uModel==6.){
    // The annular reflection on each recessed drum fades under its lip.
    float radius=uModel==6.?80.:63.;
    vec2 sideCentre=vec2(p.x<0.?uCluster.y:uCluster.z,-uCluster.w)*1000.;
    vec2 q=p-sideCentre;
    if(uModel!=4. && length(p)<radius) q=p;
    else radius=uModel==4.?49.:50.;
    float r=length(q)/radius;
    float ring=smoothstep(.79,.92,r)*(1.-smoothstep(.92,1.,r));
    float gradient=smoothstep(-.8,1.,(q.y-.3*q.x)/radius);
    result=black*vec3(1.,.79,.55)+vec3(.038,.023,.018)*gradient
      +ring*vec3(.065,.045,.032)+coat*(1.-.55*gradient);
  } else if(uModel!=0.){
    // Smoked glass above the four racing LCDs and the rider's speed display.
    float bottom=smoothstep(-50.,33.,p.y);
    float rim=smoothstep(41.,62.,abs(p.y))+.4*smoothstep(87.,154.,x);
    vec3 lcd=black+uCabinAccent*(.008+.022*bottom+.021*rim);
    result=lcd+coat;
  } else {
    float side=x+.12*p.y;
    float edge=1.-smoothstep(114.,150.,x);
    float arc=p.y+11.*p.x*p.x/(86.*86.);
    float fade=1.-smoothstep(83.,92.,x);
    vec3 ice=vec3(.16,.72,.96);
    vec3 bar=mix(ice,vec3(1.,.18,.098),smoothstep(46.,65.,p.x));
    vec3 ink=black+vec3(.002,.032,.046)*smoothstep(-32.,49.,p.y);
    // Recessed side pockets and a hairline chamfer next to the speedometer.
    float pocket=smoothstep(52.,56.,side)*(1.-smoothstep(37.,43.,abs(p.y)));
    ink+=ice*(.027+.048*smoothstep(92.,118.,x))*pocket;
    float cut=1.-smoothstep(.35,.73+pixel.x,abs(side-52.));
    float divider=1.-smoothstep(32.,38.,abs(p.y));
    ink+=ice*cut*divider*.36;
    ink+=ice*.3*(1.-smoothstep(.34,.62+pixel.y,abs(p.y+37.)))*smoothstep(53.,58.,x);
    // A finely divided inner rail follows the increasing shift lights.
    float scale=1.-smoothstep(.54,.78+pixel.y,abs(arc-35.5));
    float ticks=1.-smoothstep(.44,.48+pixel.x,abs(mod(p.x+9.5,19.)-9.5));
    ticks*=1.-smoothstep(1.6,2.4+pixel.y,abs(arc-33.));
    float lit=1.-smoothstep(-1.,5.,p.x-172.*(uDash.w-.5));
    ink+=bar*fade*(scale*.22+ticks*.51+exp(-.13*abs(arc-42.))*(.04+.12*lit));
    result=mix(black,ink+coat,edge);
  }
  return result;
}

void main(){
  float kind=floor(vData.a+.5);
  vec3 color=vData.rgb;
  if(kind==18. || kind==19. || kind==23.){
    vec2 uv=.5+.5*vMirror.xy/vMirror.z;
    color=kind==18.?texture2D(uLeft,uv).rgb:
          kind==19.?texture2D(uRear,uv).rgb:texture2D(uRight,uv).rgb;
    vec2 edge=vUV-.5;
    color=max(vec3(.0),color*vec3(1.047,1.078,1.097)-.021);
    color*=1.-.31*dot(edge,edge);
    color+=vec3(.029,.034,.045)*smoothstep(.836,1.,vUV.y);
    if(kind!=19. && uRain>.01 && uCabinLow<.5) color=wetMirror(color);
  } else if(kind==26.){
    // A tail camera looks along +Z. Flip it horizontally so a car on
    // the rider's left appears on the same side as in the wing mirror.
    vec2 uv=vec2(1.-vUV.x,vUV.y);
    color=texture2D(uRear,uv).rgb*vec3(.994,1.031,1.056)+vec3(.003,.005,.008);
  } else if(kind==20.){
    color=navigation();
  } else if(kind==16.){
    color=gaugeFace();
  } else if(kind>=4. && kind<=12.){
    float alpha=texture2D(uGlyphs,vec2(vUV.x,.5+.5*vUV.y),-.31).a;
    vec3 backing=vec3(5.,7.,12.)/255.;
    // Type 4 also includes the wheel's badge and button legends.
    if(kind>4. || (vUV.y>.5 && vUV.y<.72)) backing=gaugeFace();
    color=mix(backing,color,alpha);
  } else if(kind<3. || kind>14.) color=trim(kind==17.?31.:kind,color);
  if(kind==17.){
    // Reuse the wheel logo in the atlas, inset into the convex glass.
    vec2 badge=vec2(.5,.56445)+vUV*vec2(uModel==8.?.104:.122,.099);
    badge.y=clamp(badge.y,.511,.616);
    float mask=1.-smoothstep(.44,.55,abs(vUV.y));
    float mark=texture2D(uGlyphs,badge,-.34).a*mask;
    float bevel=texture2D(uGlyphs,badge+vec2(0.,.003)).a*mask;
    float sheen=.5+.5*normalize(vNormal).y;
    color*=.35+.37*smoothstep(.65,.96,length(vUV));
    vec3 inlay=uModel==0. || uModel==8.?vec3(.93,.97,1.):
               uModel==6.?vec3(1.,.885,.702):uCabinAccent;
    color+=inlay*mark*(.82+.31*sheen)+.23*max(0.,mark-bevel);
  }
  // The post-processing pass reads the opaque cabin silhouette from alpha.
  gl_FragColor=vec4(color,0.);
}
`,Js={vertexShader:ac+ic,fragmentShader:rc+`
`+cc,side:ao},Ks={vertexShader:oc,fragmentShader:sc,transparent:!0,side:ao,forceSinglePass:!0,depthWrite:!1};function Lc(){return[new wt(Js),new wt(Ks)]}const Ht=288,$t=258,Bt=2.25;function lc(e,t,a){const n=s1[e];return x0(1152,1024,o=>{o.fillStyle="#fff",o.textAlign="center",o.textBaseline="middle",o.save(),o.font='700 117px "Barlow Condensed", sans-serif',o.scale(1.16,1);const l=a?"0123456789PD":"0123456789RD";for(const[d,m]of[...l].entries())o.fillText(m,(48+d*96)/1.16,64,57);o.restore(),o.font='700 83px "Barlow Condensed", sans-serif';for(const[d,m]of["GEAR","KM/H","NITRO","%"].entries())o.fillText(m,d*288+144,192,218);o.font='700 109px "Barlow Condensed", sans-serif',o.fillText(n.number,161,320,194),o.save(),o.translate(576,446),bn(e)?o.font='italic 700 96px "Exo 2", sans-serif':o.transform(1.11,0,-.16,1,0,0),o.fillText(n.code,0,0,162),o.restore();const i=["#30dfff","#ff6747","#ffb247","#40f9bf","#ff8341","#c396ff","#5be9e3","#e0ff08","#ec68ef"][e];o.translate(0,512);const r=o.createLinearGradient(650,0,756,512);r.addColorStop(0,"#0b1018"),r.addColorStop(.42,"#070c13"),r.addColorStop(1,"#030508"),o.fillStyle=r,o.fillRect(0,0,1152,512),o.save();const s=bn(e),c=new Path2D(s?"M0 0 H576 V512 H0 Z":"M0 0 H566 L528 512 H0 Z"),f=o.createRadialGradient(Ht,$t,30,Ht,$t,360);f.addColorStop(0,e===0?"#05202a":s?"#121126":"#141c27"),f.addColorStop(1,"#050912"),o.fillStyle=f,o.fill(c),o.strokeStyle=i+"55",o.lineWidth=3,o.stroke(c),o.clip(c),o.translate(Ht,$t);const u=100*t.mapScale*Bt;o.strokeStyle=e===0||e===6?"#72b3cd0a":"#95b5d43c",o.lineWidth=2.2,o.beginPath();for(let d=-Math.ceil(300/u);d<=300/u;d++){const m=d*u;o.moveTo(m,-270),o.lineTo(m,270),o.moveTo(-300,m),o.lineTo(300,m)}if(o.stroke(),o.restore(),o.textAlign="left",o.fillStyle=i,o.font='italic 700 46px "Exo 2", sans-serif',o.fillText(n.make+"   /   "+n.code,612,93,365),e===0||e>=6)o.textAlign="right",o.fillText("#"+n.number,1075,93,91),o.textAlign="left";else for(let d=0;d<3;d++){o.fillStyle=i+["53","99","ff"][d];const m=1010+d*26;o.fill(new Path2D(`M${m} 112 l12 -40 h16 l-12 40 Z`))}o.fillStyle="#f2f6ff",o.font='700 97px "Barlow Condensed", sans-serif',o.fillText(t.course.en,608,211,481),o.fillStyle="#d6dfed",o.font='700 55px "Barlow Condensed", sans-serif',o.fillText((t.length/1e3).toFixed(2)+" KM    /    "+n.drive,612,310,462),o.fillStyle="#303946",o.fillRect(612,399,456,15),o.fillStyle="#677f94";for(let d=0;d<=8;d++)o.fillRect(612+57*d,421,4,d%2?6:13);o.translate(Ht-100*Bt,$t-100*Bt),o.scale(Bt,Bt);const p=new Path2D(t.path);o.lineJoin="round",o.strokeStyle="#020408",o.lineWidth=10,o.stroke(p),o.strokeStyle=i,o.shadowColor=i+"65",o.shadowBlur=e===0||s?11:6,o.lineWidth=e===0||s?6.3:5.5,o.stroke(p),o.shadowBlur=0,o.strokeStyle="#f1fcff91",o.lineWidth=1.7,o.stroke(p);for(const d of t.pads){const m=t.map(t.at(d.s));o.fillStyle="#091626",o.fillRect(m.x-4,m.y-4,8,8),o.fillStyle=i,o.fillRect(m.x-2.5,m.y-2.5,5,5)}const h=t.map(t.nodes[0]);for(let d=0;d<8;d++){const m=d%4,v=Math.floor(d/4);o.fillStyle=(m+v)%2?"#081222":"#f7fcff",o.fillRect(h.x+(m-2)*5,h.y+(v-1)*5,5,5)}})}class jc{constructor(t,a,n,o,l){this.world=t;const{model:i}=a,{eye:r}=lt[i];this.mirrors=o?.mirrors??ec(i,n?a.body.geometry:void 0),this.bike=bn(i);const s=this.bike?null:_n(ln(i)),c=s&&os(i,s),f=c??C1(),u=n&&s&&!Bn(i)?I1(s):null;this.frontGlass=o?.frontGlass??(n?{size:f.glass,pane:wo(f,r)}:null),this.backGlass=o?o.backGlass:u&&{size:u.glass,pane:wo(u,r)},t.lens.spindles=f.spindles,this.bonnet=new pt(L1(i,!n),a.material);const p=n??o1(0);this.atlas=lc(i,p,!n),this.grain=o?.grain??K2();const h=On[i],d=new Ie,m=new Ie;if(s){const{front:x,rear:y,pane:b}=s,[g,M]=s.base(s.station(r[2]),1),[,w,k]=b(x.end,x.edge);d.set(-g-r[0],g-r[0],M-r[1],w-r[1]),m.set(b(x.start,0)[2]-r[2],k-r[2],b(y.start,y.edge)[2]-r[2],b(y.end,0)[2]-r[2])}if(this.material=new wt({...Js,uniforms:{...t.uniforms,uLeft:new B(null),uRear:new B(null),uRight:new B(null),uEye:new B(new Le),uViewToCabin:new B(new oa),uCabinLights:new B(Array.from({length:4},()=>new Ie)),uSill:new B(d),uHeader:new B(m),uThread:new B(new Le(...W0(t2(i),i===4?1:.71))),uGrain:new B(this.grain),uCity:new B(a.material.uniforms.uCity.value),uCityNext:new B(a.material.uniforms.uCityNext.value),uCityMix:new B(0),uCabinLow:new B(0),uMirrorCenter:new B(this.mirrors.map(x=>x.center)),uMirrorNormal:new B(this.mirrors.map(x=>x.normal)),uMirrorProject:new B(this.mirrors.map(x=>x.project)),uGlyphs:new B(this.atlas),uPaint:new B(a.material.uniforms.uPaint.value),uRain:new B(0),uDigitScale:new B(Xt(i)),uWipe:new B(n?t.lens.wipers:new Le),uPane:new B(this.frontGlass?.pane??null),uGlass:new B(f.glass),uSpindles:new B(f.spindles),uWash:new B(new Ie),uCabinAccent:new B(new Le(...W0(pe[i]))),uModel:new B(i),uCluster:new B(this.bike?new Ie(Q0.speed.y,-.08,.08,0):new Ie(h.y,h.left,h.right,h.drop??0)),uDraft:new B(0),uPedals:new B(new a0),uNav:new B(new Ie),uRivals:new B(new Float32Array(10).fill(-1)),uGhost:new B(new a0(-1,-1)),uDash:new B(new Ie)}}),!n){const x=p.map(p.nodes[0]);this.material.uniforms.uNav.value.set((Ht+(x.x-100)*Bt)/1152,1-($t+(x.y-100)*Bt)/512,0,p.nodes[0].yaw),this.material.uniforms.uDash.value.set(0,10,100,0)}this.glazing=new pt(j1(i).glass,new wt({...Ks,uniforms:{uEye:this.material.uniforms.uEye,uSeat:new B(new Le(...r)),uGlass:this.material.uniforms.uGlass,uPrimary:t.uniforms.uPrimary,uSecondary:t.uniforms.uSecondary,uRain:this.material.uniforms.uRain,uTravel:new B(0),uRainAxis:new B(t.lens.rainAxis)}})),this.ownsResources=!o,this.ownsGeometry=!o&&!l,this.geometry=o?.geometry??l??Y2(i,!n,c),this.dash=new pt(this.geometry.dash,this.material),this.rear=new pt(this.geometry.rear,this.material),this.wheel=new pt(this.geometry.wheel,this.material);const v=X0(i);this.dash.position.set(...r),this.rear.position.set(...r);for(const x of[this.dash,this.rear,this.bonnet,this.glazing])x.updateMatrix(),x.matrixAutoUpdate=!1;this.wheel.position.set(r[0],r[1]+v.y,r[2]+v.z),this.wheel.rotation.x=v.tilt,this.root.matrixAutoUpdate=!1,this.root.visible=!1,this.root.renderOrder=-2,this.root.add(this.dash,this.wheel,this.bonnet,this.glazing,this.rear),t.fx.add(this.root)}mirrors;frontGlass;backGlass;bike;inverse=new to;root=new Qn;bonnet;glazing;material;dash;rear;wheel;geometry;ownsResources;ownsGeometry;grain;atlas;point=new Le;get rightVisible(){const t=this.dash.geometry.attributes.position;for(const a of this.geometry.rightGlass)if(this.point.fromBufferAttribute(t,a).applyMatrix4(this.world.lens.glassToClip).x<=1)return!0;return!1}setMirrors(t,a,n){this.material.uniforms.uLeft.value=t,this.material.uniforms.uRear.value=a,this.material.uniforms.uRight.value=n}prepare(t){t.initTexture(this.atlas),t.initTexture(this.grain),this.frontGlass&&t.initTexture(this.frontGlass.pane),this.backGlass&&t.initTexture(this.backGlass.pane)}align(t,a){this.root.matrix.copy(t.frame.matrixWorld),this.bonnet.material=t.material,this.root.updateMatrixWorld(!0),a.updateMatrixWorld(),this.inverse.copy(this.dash.matrixWorld).invert().multiply(a.matrixWorld);const n=this.material.uniforms;n.uEye.value.setFromMatrixPosition(this.inverse),n.uViewToCabin.value.setFromMatrix4(this.inverse),n.uPaint.value=t.material.uniforms.uPaint.value,this.world.lens.glassToClip.multiplyMatrices(a.projectionMatrix,a.matrixWorldInverse).multiply(this.dash.matrixWorld)}park(t,a,n,o,l){t.setDriverView(!0,n||this.bike),t.root.visible=!1,this.root.visible=!0,this.bike&&this.wheel.geometry.setDrawRange(0,l?this.geometry.bareBars:1/0),this.dash.visible=this.wheel.visible=!n||!this.bike,this.bonnet.visible=this.glazing.visible=!0,this.rear.visible=!0,this.material.uniforms.uCabinLow.value=Number(o),this.align(t,a)}update(t,a,n,o,l,i){if(n.setDriverView(t,i),this.root.visible=t,!t)return;const r=i?this.backGlass:this.frontGlass;this.world.lens.pane=r?.pane??null,r&&(this.world.lens.glass=r.size),this.dash.visible=this.bonnet.visible=this.wheel.visible=this.glazing.visible=!i,this.rear.visible=i;const s=a.player,c=a.track,f=this.material.uniforms;this.bike?this.wheel.rotation.y=-.1*s.steering:this.wheel.rotation.z=-.57*s.steering,this.align(n,o);const u=n.material.uniforms;f.uCity.value=u.uCity.value,f.uCityNext.value=u.uCityNext.value,f.uCityMix.value=u.uLocalLight.value.z,f.uCabinLow.value=Number(this.world.lighting?.low??!1);const p=u.uFixtures.value;for(let g=0;g<p.length;g++){const M=p[g],w=f.uCabinLights.value[g];this.point.set(M.x,M.y,M.z).applyMatrix4(o.matrixWorldInverse);const k=this.point.lengthSq();this.point.normalize(),w.set(this.point.x,this.point.y,this.point.z,l?0:M.w*126/(44+k))}const h=n.boost.barrier.y,{r:d,g:m,b:v}=n.boostTint;if(f.uWash.value.set(d*h,m*h,v*h,l?0:Math.cos(n.boost.travel*.127)*.4+h),i)return;f.uDash.value.set(s.kmh,this.bike&&s.gear>=0?11:s.gear,Math.round(s.nitro),s.rpm),f.uDraft.value=+(a.draft>0),f.uPedals.value.set(s.brake,s.throttle);const x=c.mapScale*Bt;f.uNav.value.set((Ht+(s.x-c.mapX)*x)/1152,1-($t+(s.z-c.mapZ)*x)/512,yn(s.s,c.length)/c.length,s.heading);const y=f.uRivals.value;let b=0;for(const g of a.active)g===s||g.track!==c||g.eliminatedAt||g.online?.dnf||a.dream&&!a.online&&(g.finish||g.rescueRemaining)||(y[b++]=(Ht+(g.x-c.mapX)*x)/1152,y[b++]=1-($t+(g.z-c.mapZ)*x)/512);y.fill(-1,b),a.ghost&&a.ghostActive?f.uGhost.value.set((Ht+(a.ghost.x-c.mapX)*x)/1152,1-($t+(a.ghost.z-c.mapZ)*x)/512):f.uGhost.value.set(-1,-1)}weather(t,a){this.world.lens.pane||(this.world.lens.drops=0);const{wipers:n,drops:o,travel:l}=this.world.lens;this.glazing.material.uniforms.uRain.value=o,this.glazing.material.uniforms.uTravel.value=l,F1(n,t,o,a||this.rear.visible||this.bike)}dispose(){this.frontGlass&&(this.world.lens.pane=null),this.atlas.dispose(),this.material.dispose(),this.glazing.material.dispose(),this.root.removeFromParent(),this.ownsResources&&(tc(this.mirrors),this.frontGlass?.pane.dispose(),this.backGlass?.pane.dispose(),this.grain.dispose()),this.ownsGeometry&&(this.dash.geometry.dispose(),this.rear.geometry.dispose(),this.wheel.geometry.dispose())}}const Jn=5800,fc=`attribute float atEnd;
  uniform float uTime;
  uniform vec3 uVelocity;
  uniform mat3 uCityFrame;
  uniform vec4 uHeadlights;
  uniform float uRain;
  varying vec3 vRain;
  void main(){
    vec3 area=vec3(53.,17.,53.);
    vec3 motion=vec3(-1.8,-14.-position.y*.252,1.);
    // Rotate each drop around the local road, not around the map origin.
    // This keeps the rain coherent through a bend and in all three mirrors.
    vec3 anchor=vec3(uHeadlights.x,0.,uHeadlights.y);
    vec3 eye=(cameraPosition-anchor)*uCityFrame+anchor;
    vec3 p=mod(position+motion*uTime-eye+area*.5,area)-area*.5;
    float strength=fract(position.x*.617+position.z*.271);
    float k=1.-smoothstep(17.,26.,length(p.xz));
    p=uCityFrame*p+(uCityFrame*motion-uVelocity)*atEnd*(.01+.016*strength);
    // Headlamp backscatter is confined to the cone ahead of the car.
    // Drops next to the lens would otherwise read as long opaque scratches.
    vec2 q=cameraPosition.xz+p.xz-uHeadlights.xy;
    float ahead=dot(q,uHeadlights.zw);
    float crossRoad=abs(dot(q,vec2(-uHeadlights.w,uHeadlights.z)));
    float lit=smoothstep(1.,4.,ahead)*(1.-smoothstep(14.,26.,ahead));
    lit*=1.-smoothstep(1.,2.7+max(0.,ahead)*.12,crossRoad);
    float exposure=mix(.12,.36,strength)*k*mix(.97,.24,atEnd)*uRain;
    exposure*=smoothstep(.74,3.62,length(p));
    vRain=mix(vec3(.674,.793,.914),vec3(1.08,1.19,1.24),lit)*exposure;
    gl_Position=projectionMatrix*viewMatrix*vec4(cameraPosition+p,1.);
  }`,hc=`varying vec3 vRain;
  uniform float uCockpit;
  void main(){
    float inside=uCockpit*smoothstep(1./2.1,1./1.7,gl_FragCoord.w);
    gl_FragColor=vec4(vRain*(1.-inside),0.);
  }`,uc=`
  uniform float uHeight;
  uniform vec3 uVelocity;
  uniform float uReduced;
  uniform vec3 uJetTint[6];
  attribute vec4 tint;
  attribute vec4 shape;
  attribute vec3 velocity;
  varying vec4 vTint;
  varying float vShape;
  varying float vAge;
  varying vec3 vStreak;
  varying vec3 vFloor;
  void main() {
    vec4 eye=modelViewMatrix*vec4(position,1.);
    vTint=tint;
    vShape=shape.y;
    vAge=shape.z*(1.-uReduced);
    float size=shape.x;
    vStreak=vec3(1.,0.,1.);
    vFloor=vec3(0.,0.,1.);
    if(shape.y>=2.){
      // Fresh spray catches the outer flame. A little of the hot core
      // stays cool-white even on red cars. Older mist returns to ambient.
      vec3 light=vec3(.19,-.028,-.029)*max(0.,-shape.w);
      if(shape.w>.5){
        vec3 dye=uJetTint[int(shape.w)-1];
        light=.57*dye+vec3(.11,.21,.31)-.49*tint.rgb;
      }
      vTint.rgb+=light*(1.-smoothstep(.0,.56,shape.z));
      vTint.a*=smoothstep(.76,2.15,-eye.z)*(1.-smoothstep(72.,114.,-eye.z));
    }
    if (shape.y>=2. && shape.y<2.5 && eye.z<-.05 && uReduced<.5) {
      // Project the motion relative to the camera through the lens. Each
      // spark or splash forms one continuous streak, even on a slow frame.
      vec3 rel=mat3(viewMatrix)*(velocity-uVelocity);
      vec2 travel=rel.xy-rel.z*eye.xy/eye.z;
      float distance=length(travel);
      if(distance>.1){
        size+=min(9.*size,distance*(shape.y>2.1?.009:.0045));
        vStreak=vec3(travel/distance,size/shape.x);
      }
    }else if(shape.y>2.5){
      // Vapour uses the velocity slot for the normal at the tyre. Project
      // the fan onto the bank even with a tilted or inverted camera.
      vec2 up=(mat3(viewMatrix)*velocity).xy;
      float tilt=length(up);
      bool water=shape.y>=4. && shape.y<5.;
      float squash=water?1.68:shape.y>=5.?.46:.085;
      if(tilt>.001) vStreak=vec3(up.y,-up.x,0.)/tilt;
      vStreak.z=1.+tilt*squash*(1.-.73*shape.z);
      if(water){
        // Let a trailing sheet recede into the vanishing point in chase
        // view. Straight-on sprites would read as isolated horizontal puffs.
        vec3 path=mat3(viewMatrix)*uVelocity;
        vec2 along=path.xy-path.z*eye.xy/min(-.08,eye.z);
        float projected=length(along);
        if(projected>.1){
          along/=projected;
          float alignment=dot(vStreak.xy,along);
          float weight=.64*smoothstep(.1,3.,projected)*smoothstep(.0,.25,abs(alignment));
          vStreak.xy=normalize(mix(vStreak.xy,along*sign(alignment),weight));
        }
        vTint.a*=1.-.38*smoothstep(.17,.76,shape.z);
        // The point has a single depth. Fade its lower edge into the
        // road before the depth test cuts a hard line through the spray.
        float lift=clamp(dot(uBeamPlane.xyz,position)-uBeamPlane.w,.059,.46);
        vFloor=vec3(up*size*.5,lift);
        // Only the spray ahead can scatter the player's own headlamps.
        // Evaluate once per puff, following the same beam as the road.
        vTint.rgb+=vec3(.083,.093,.11)*auroraBeam(position);
      }
    }
    float pixels=size*uHeight*projectionMatrix[1][1]*.5/max(.04,-eye.z);
    if(shape.y>=2. && shape.y<2.5){
      // Resolve sub-pixel drops as dimmer, one-pixel-wide streaks.
      vTint.a*=min(1.,pixels/vStreak.z);
      vStreak.z=min(vStreak.z,max(1.,pixels*.89));
      if(shape.y>2.2) vTint.gb*=vec2(1.-.8*shape.z,1.-shape.z);
    }
    gl_PointSize=vTint.a<.001?1.:clamp(pixels,1.,600.);
    gl_Position=projectionMatrix*eye;
    // A flare has a single depth across its whole disc. A small bias keeps
    // the painted surround from slicing through it at oblique angles.
    if(shape.y==1. && eye.z<-.2){
      vec4 bias=projectionMatrix*(eye+vec4(0.,0.,.095,0.));
      gl_Position.z=bias.z*gl_Position.w/bias.w;
    }
  }`,pc=`
  uniform sampler2D uNoise;
  varying vec4 vTint;
  varying float vShape;
  varying float vAge;
  varying vec3 vStreak;
  varying vec3 vFloor;
  void main(){
    vec2 q=2.*gl_PointCoord-1.;
    float r=length(q);
    float k=1.-smoothstep(0.,1.,r);
    if (vShape<.5) k=exp(-r*r*4.)*(1.-smoothstep(.72,1.,r));
    else if(vShape<1.5) {
      k=pow(max(0.,1.-r),3.)+.34*exp(-abs(q.y)*79.)*max(0.,1.-abs(q.x));
    } else if(vShape<2.5) {
      q.y=-q.y;
      float along=dot(q,vStreak.xy);
      float across=dot(q,vec2(-vStreak.y,vStreak.x));
      float end=max(0.,abs(along)-1.+1./vStreak.z);
      float taper=1.+(.42-.42*along)*smoothstep(1.,3.,vStreak.z);
      float width=length(vec2(across*taper,end))*vStreak.z;
      float core=1.-smoothstep(.0,.41,width);
      k=(.81*(1.-smoothstep(.08,1.,width))+.37*core)*(.65+.35*along);
    }
    else {
      q.y=-q.y;
      vec2 p=vec2(dot(q,vStreak.xy),dot(q,vec2(-vStreak.y,vStreak.x))*vStreak.z);
      float seed=fract(vShape);
      vec2 uv=p*vec2(.23,.18)+vec2(seed,.63*seed)+vec2(.14*(seed-.5),-.089)*vAge;
      vec2 curl=texture2D(uNoise,uv).rg-.5;
      vec2 detail=texture2D(uNoise,uv*2.27+curl*.13+vAge*.037).rg-.5;
      float cloud=length(p+curl*.92+detail*.45);
      k=(1.-smoothstep(.078,1.,cloud))*(1.-smoothstep(.66,1.,r));
      k*=smoothstep(-.93,-.14,p.y)*(.91+.17*p.y+.77*detail.x+.32*curl.y);
      k*=smoothstep(.002,.127+.143*vAge,vFloor.z+dot(vFloor.xy,q));
    }
    // Premultiplied colour keeps vapour translucent, lamps and fire additive.
    float alpha=k*vTint.a;
    gl_FragColor=vec4(vTint.rgb*alpha,vShape>2.5 ? alpha : 0.);
  }`,Kn=1536,_o=()=>Array.from({length:4},()=>new Le),dc=Oo.map(e=>W0(jn(e.hex),1.23)),vc=[.22,.64,1.9],gc=[1.5,.019,.041],L0=[.46,.74,1.1],mc=[1,.33,.61],xc=[1,.24,.49],yc=[[-6.03,6.04,13.4,0],[10.44,5.21,13.2,1],[-12.59,8.17,10.72,0],[13.86,6.04,-11.3,1],[-2.08,7.61,-18.3,0]].map(([e,t,a,n])=>{const o=new Le(e*.738+a*.674,t,e*.674-a*.738);return{lamp:o,pool:new Le(o.x,t-1,o.z),pink:n}});class Fc{constructor(t){this.world=t,this.airflow=new V1(t),this.wake=new W1(t),this.exhaust=new U1(t),this.trails=new N1(t),this.particles=new E1(t.uniforms.uNoise.value,Kn);const a=new ko;this.stream=G1(a,Kn,{position:3,tint:4,shape:4,velocity:3}),this.points=new sa(a,new wt({vertexShader:B1+uc,fragmentShader:pc,transparent:!0,premultipliedAlpha:!0,depthWrite:!1,uniforms:{uHeight:new B(768),uNoise:t.uniforms.uNoise,uVelocity:this.motion,uJetTint:new B(this.jetTints),uReduced:t.uniforms.uReduced,uHeadlights:t.uniforms.uHeadlights,uBeamMount:t.uniforms.uBeamMount,uBeamPlane:t.uniforms.uBeamPlane}}));const n=new ko,o=be(7117),l=new Float32Array(Jn*6),i=new Float32Array(Jn*2);for(let r=0;r<Jn;r++){const s=r*6;l[s]=l[s+3]=o()*53,l[s+1]=l[s+4]=o()*17,l[s+2]=l[s+5]=o()*53,i[r*2+1]=1}n.setAttribute("position",new Ao(l,3)),n.setAttribute("atEnd",new Ao(i,1)),this.rain=new aa(n,new wt({transparent:!0,depthWrite:!1,premultipliedAlpha:!0,vertexShader:fc,fragmentShader:hc,uniforms:{uVelocity:this.motion,uTime:t.uniforms.uTime,uRain:new B(1),uCityFrame:t.uniforms.uCityFrame,uHeadlights:t.uniforms.uHeadlights,uCockpit:new B(0)}})),this.skids=new pt(this.marks.geometry,new wt({transparent:!0,side:ao,depthWrite:!1,uniforms:{uTime:t.uniforms.uTime,uNoise:t.uniforms.uNoise,uDreamRoad:t.uniforms.uDreamRoad},forceSinglePass:!0,vertexShader:Ho+`
        attribute float birth;attribute vec3 tread;uniform float uTime;
        varying float vAlpha;varying vec4 vRubber;
        void main(){
          vAlpha=tread.y*(1.-smoothstep(1.6,6.5,uTime-birth));
          vRubber=vec4(position.xz,tread.xz);
          vec3 p=position;
          #ifdef DREAM_RIBBON
          p=twistRibbon(p);
          #endif
          gl_Position=projectionMatrix*viewMatrix*vec4(p,1.);
        }`,fragmentShader:`varying float vAlpha;varying vec4 vRubber;uniform sampler2D uNoise;
        void main(){
          float w=abs(vRubber.z);
          // Asphalt grain stays in world space. The two ribs, fine rubber
          // streaks and slanted shoulder cuts follow the contact path.
          float grain=texture2D(uNoise,vRubber.xy*.74).a;
          vec2 streaks=texture2D(uNoise,vRubber.zw*vec2(.12,.037)).rg-.5;
          float edge=1.-smoothstep(.65,1.,w+.17*streaks.r);
          float groove=1.-smoothstep(.021,.115,abs(w-.37));
          float pitch=vRubber.w*6.1-.58*w;
          float cuts=1.-smoothstep(.028,.141,abs(fract(pitch)-.5));
          cuts*=smoothstep(.45,.67,w)*(1.-smoothstep(.19,.54,fwidth(pitch)));
          float tread=1.-.46*groove*(1.-smoothstep(.09,.32,fwidth(w)))-.39*cuts;
          float wear=clamp(.68+.33*grain+.55*streaks.g+.51*streaks.r,.33,1.);
          gl_FragColor=vec4(.011,.012,.024,vAlpha*edge*tread*wear);
        }`}));for(const r of[this.points,this.rain,this.skids])r.frustumCulled=!1,t.fx.add(r);this.points.renderOrder=5,this.skids.renderOrder=3,this.rain.renderOrder=6,this.reset()}stream;motion=new B(new Le);jetTints=Array.from({length:6},()=>ss[0]);points;airflow;wake;exhaust;trails;particles;rain;skids;marks=new _1;previous=Array.from({length:6},()=>({points:_o(),time:-1,hit:-1,strength:0,metres:0}));next=_o();temp=new Le;count=0;hitFrame=0;setRibbon(t){if(!this.marks.setRibbon(t))return;const{material:a}=this.skids;t?a.defines.DREAM_RIBBON=1:delete a.defines.DREAM_RIBBON,a.needsUpdate=!0}reset(){this.hitFrame=0,this.world.lens.travel=this.world.lens.drops=this.world.lens.mist=0,this.world.lens.riftGlow=0,this.world.lens.exposure=1,this.particles.reset(),this.wake.reset(),this.exhaust.reset(),this.trails.reset(),this.count=0,this.marks.reset();for(const t of this.previous)t.time=-1,t.hit=-1}mounted(t,a,n,o){return this.temp.set(a,n,o).applyMatrix4(t.frame.matrixWorld)}point(t,a,n,o,l=0,i=0,r=0){if(this.count>=Kn||o<.001)return;const{position:s,tint:c,shape:f}=this.stream,u=this.count++*s.data.stride,p=s.array;t.toArray(p,u+s.offset);const h=u+c.offset;p[h]=n[0],p[h+1]=n[1],p[h+2]=n[2],p[h+3]=o;const d=u+f.offset;p[d]=a,p[d+1]=l,p[d+2]=i,p[d+3]=r}skidMarks(t,a,n,o){const l=this.previous[a],i=n-l.time;if(l.time>=0&&i>=0&&i<(a===0?1/45:1/21))return;const{rearAxle:r,trackHalf:s,tireHalfWidth:c}=o0[t.model],f=this.next;for(let p=0;p<4;p++){const h=s+(p%2?1:-1)*(c-.016);f[p].set((p<2?-1:1)*h,.023,r).applyMatrix4(t.footprint)}let u=0;if(l.time>=0&&i>0&&i<.15){const p=f[0].distanceTo(l.points[0]);if(p<.18)return;p<Math.min(10,126*i+.6)&&(u=l.metres+p,this.marks.append(l,f,n,o,u))}this.next=l.points,l.points=f,l.time=o?n:-1,l.metres=u,l.strength=u?o:0}impact(t){this.hitFrame=Rt(this.hitFrame+t)}update(t,a,n,o,l,i,r=!1,s=!1){this.count=0;const c=this.world.uniforms.uTime.value,f=a?.player,u=this.world.theme===0,p=a?O1(a.track,a.player.s,r):{cover:0,exposure:1};this.world.uniforms.uTunnel.value=p.cover,this.airflow.update(a?.result?null:a);const h=this.world.lens;h.exposure=p.exposure,h.cockpit=s;const d=a?.rift&&H1(a.rift,a.player.riftStage,a.player.s),m=d?.rain??Number(u);h.drops=o&&a?m*(1-p.cover)*(r?.42:1):0,h.travel=r||!a?0:(d?.travel??a.player.s)+a.elapsed*3.4,h.riftGlow=r?0:d?.glow??0;const v=a?.draftTarget?a.rivals.find(b=>b.id===a.draftTarget):void 0,x=a&&!a.result&&v&&q0(a.track,v.s)?a.wake:0;h.mist=h.drops?a1(h.mist,x*h.drops,x?7:5,l):0,this.rain.visible=o&&!r&&u&&p.cover<.98&&m>.001,f?$1(this.motion.value,f,t[0].root.quaternion):this.motion.value.setScalar(0),this.rain.visible&&(this.rain.geometry.setDrawRange(0,Math.floor(Jn*i)*2),this.rain.material.uniforms.uCockpit.value=Number(s),this.rain.material.uniforms.uRain.value=(1-this.world.uniforms.uTunnel.value)*m*(f?.speed?.82:.72)),this.points.material.uniforms.uHeight.value=n,this.exhaust.begin(a?.elapsed??0,r,i<1);for(let b=0;b<t.length;b++){const g=t[b],M=this.previous[b];if(this.jetTints[b]=g.boostTint,!g.root.visible&&b!==0){M.time=-1,M.hit=-1;continue}g.frame.updateWorldMatrix(!0,!1);const w=a?.all[b];if(w&&f){const q=Y1(a,w)<(i<1?58:110),P=w.drift*U(.065,.24,Math.abs(w.slip)),T=U(.68,.99,w.brake)*U(10,32,w.speed),R=Math.max(P,T*.72),I=q&&!a?.result&&!w.finish&&!w.eliminatedAt&&!w.online?.dnf&&!w.rescueRemaining,L=I&&w.speed>10;if(l>0){if((L||I&&o&&w.speed>4&&q0(w.track,w.s))&&this.particles.emit(g,w,b,l,i,o,r,R,!!a?.storm),L&&!g.hovering&&(R>.12||M.time>=0)&&w.immunity===0){const Y=a?.storm?i1(yn(w.s,w.track.length),w.offset):0,K=q0(w.track,w.s)?.64:1-.84*Y,G=U(.12,.295,R)*(.26+.71*R);this.skidMarks(g,b,c,G*K*g.visibility)}else M.time=-1;const j=M.hit>=0&&w.collision>M.hit+.05?w.collision:0,N=b===0?Math.max(j,this.hitFrame):j;I&&N&&w.impactSide&&this.particles.sparks(g,w,N,i*(r?.32:1)),b===0&&(this.hitFrame=0)}M.hit=w.collision}if(!g.root.visible||w?.rescueRemaining)continue;const{front:k,rear:A,outlets:S}=as[g.model];w&&!a?.result&&!w.eliminatedAt&&!w.finish&&!w.online?.dnf&&this.exhaust.emit(g,w,g.boost.power,g.boost.ignition);const z=w?.throttle??0;for(let q=-1;q<=1;q+=2){if(g.hovering){const P=g.paintJob.glow,T=P?dc[P]:vc,R=(.33+.22*z+.21*g.boost.power)*g.visibility;if(P){const{frontAxle:I,rearAxle:L}=o0[g.model];this.point(this.mounted(g,q*.31,.21,I),.53,T,R*.69),this.point(this.mounted(g,q*.39,.21,L),.64,T,R*.85)}for(const[I,L,j]of S)this.point(this.mounted(g,q*I,L,j+.034),.47+.15*z,T,R*(1-.87*g.boost.power))}this.point(this.mounted(g,q*A[0],A[1],A[2]),g.hovering?.74:1.13,gc,(.2+(w?.brake||0)*.31)*g.visibility,1),this.point(this.mounted(g,q*k[0],k[1],k[2]),g.hovering?.94:1.29,L0,.32*g.visibility,1)}}this.marks.draw(c),this.exhaust.end(),this.wake.update(t,a,r,i<1),this.trails.update(t,a,l,r,i<1),this.particles.advance(l,this.world.uniforms.uGravity.value,o,r);const{velocity:y}=this.stream;for(let b=0;b<this.particles.count&&this.count<Kn;b++){const g=this.particles.at(b),M=g.age/g.life,w=g.kind>2.5;(w?g.up:g.v).toArray(y.array,this.count*y.data.stride+y.offset);const A=w?U(0,.008,M)*(1-M)*(1-.25*M):1-M;this.point(g.p,g.radius+g.expand*g.age,g.tint,g.alpha*A,g.kind,M,g.light)}if(!a)for(const{lamp:b,pool:g,pink:M}of yc)this.point(b,5.7,M?mc:L0,.41,1),this.point(g,6.8,M?xc:L0,.11,0);this.points.geometry.setDrawRange(0,this.count),this.stream.upload(this.count)}dispose(){this.airflow.dispose(),this.wake.dispose(),this.exhaust.dispose(),this.trails.dispose();for(const t of[this.points,this.skids,this.rain])t.removeFromParent(),t.geometry.dispose(),t.material.dispose()}}const bc=`varying vec3 vWorld;
varying vec3 vNormal;
varying vec4 vData;
varying vec2 vUV;
uniform sampler2D uMirror;
uniform sampler2D uWetLights;
uniform sampler2D uAsphalt;
uniform samplerCube uCity;
uniform mat4 uMirrorVP;
uniform float uWidth;
uniform float uLength;
uniform float uReflected;
uniform float uRoadRain;
uniform vec4 uPole;
// Pole spacing, tunnel bay length, lamp offset from centre, bridge span (m).
uniform vec4 uStreetLayout;
uniform float uMarkerSpacing;
uniform vec4 uCars[6];
uniform vec4 uGlow[6];
uniform vec4 uLeftJet[6],uRightJet[6]; // posed nozzle XYZ and lateral slope
uniform vec4 uBody[6]; // visibility, sweep, pressure at the nose and tail
uniform vec4 uWind[6]; // half length and span, crossflow slope, signed jet power
uniform vec3 uBoostTint[6];
uniform vec4 uAxles[6];
uniform vec4 uLamps[6];
uniform vec4 uShadows[6];
uniform vec2 uPads[PAD_COUNT];
uniform int uCount;
#ifdef POWER_FAILURE
uniform sampler2D uVoltage;
#endif

float line(float value,float center,float halfW) {
  float aa=clamp(fwidth(value)*.61,.001,.4);
  return 1.-smoothstep(halfW-aa,halfW+aa,abs(value-center));
}
float hotspot(vec2 p,vec2 radius) {
  vec2 q=p/radius;
  return exp(-dot(q,q));
}
// Resolve the two wet light trails along the viewer's azimuth. The
// projected streaks stay under their respective lamps in a side shot.
float lampImages(vec2 p,vec2 lamps,vec2 dir,float grazing,float height){
  vec2 offset=p-vec2(0.,lamps.y);
  vec2 along=dot(offset,dir)+vec2(-1.,1.)*lamps.x*dir.x;
  vec2 across=dot(offset,vec2(dir.y,-dir.x))+vec2(-1.,1.)*lamps.x*dir.y;
  vec2 beam=across/(.132+.011*grazing);
  vec2 span=(along-height*grazing)/(.648+.637*grazing);
  vec2 shaft=exp(-beam*beam-span*span)*smoothstep(vec2(-.5),vec2(.71),along);
  return shaft.x+shaft.y;
}
vec2 jetFootprint(vec2 p,vec4 outlet){
  vec2 d=p-outlet.xz;
  d.x-=max(0.,d.y)*outlet.w;
  return d;
}
vec2 jetLight(vec2 p,vec4 outlet,float reach){
  vec2 d=jetFootprint(p,outlet);
  return vec2(hotspot(d-vec2(0.,.49*reach),vec2(.38+.31*outlet.y,.43+reach)),
              hotspot(d-vec2(0.,.28*reach),vec2(.13+.23*outlet.y,.34+.31*reach)));
}
// Sample a strip using the unwrapped pixel footprint in metres. Even a
// stripe narrower than a pixel contributes only its actual coverage.
float stripe(float d,float radius,float pixel){
  return min(sat(.5+(radius-abs(d))/pixel),2.*radius/pixel);
}
float repeatAt(float d,float period){
  return mod(d+.5*period,period)-.5*period;
}
float dash(float d,float period,float radius,float pixel){
  float band=stripe(repeatAt(d,period),radius,pixel);
  return mix(band,2.*radius/period,smoothstep(.25,.85,pixel/period));
}
float gridPaint(vec2 px){
  float x=vUV.x;
  float s=vUV.y;
  float start=min(s,uLength-s);
  float paint=0.;
  if(start<3.){
    float row=dash(s>.5*uLength?s-uLength+.31:s+.31,1.24,.31,px.y);
    float column=dash(x,1.24,.31,px.x);
    paint=stripe(start,.62,px.y)*mix(column,1.-column,row)+stripe(start-.775,.041,px.y);
  }else if(s>=5. && s<=38.){
    // The five rival boxes match Race's 6.3 m stagger. The player starts
    // on the finish stripe, with no phantom box to the left.
    float first=x<0.?15.3:9.;
    float slot=clamp(floor((s-first)/12.6+.5),0.,x<0.?1.:2.);
    float y=s-first-slot*12.6;
    float dx=abs(abs(x)-3.15);
    float front=stripe(y-2.55,.069,px.y)*stripe(dx,1.59,px.x);
    float sides=stripe(dx-1.52,.069,px.x)*stripe(y-1.76,.84,px.y);
    float rear=stripe(y+2.46,.048,px.y)*stripe(dx,.73,px.x);
    paint=max(front,sides)+rear;
  }
  return paint;
}

// Keep both staggered rows continuous where the last, partial span wraps.
float poleDistance(float s,float first){
  float spacing=uStreetLayout.x;
  float last=first+spacing*floor((uLength-first-.01)/spacing);
  float nearest=clamp(s-repeatAt(s-first,spacing),first,last);
  return min(abs(s-nearest),uLength-max(last-s,s-first));
}
#ifdef POWER_FAILURE
// Resolve the physical pole, including the short last span of this closed
// lap. The two staggered rows share R while G/B carry the two tunnel banks.
float poweredPole(float s,float first){
  float spacing=uStreetLayout.x;
  float last=first+spacing*floor((uLength-first-.01)/spacing);
  float nearest=clamp(s-repeatAt(s-first,spacing),first,last);
  if(uLength+s-last<abs(s-nearest)) nearest=last;
  if(uLength+first-s<abs(s-nearest)) nearest=first;
  return texelFetch(uVoltage,ivec2(int(nearest*2./spacing+.5),0),0).r;
}
#endif
vec3 streetLight(float cover,float daylight){
  float x=vUV.x,s=vUV.y;
  float left=poleDistance(s,uStreetLayout.x*.5);
  float right=poleDistance(s,0.);
  vec2 size=uPole.a*vec2(.85,1.04);
#ifdef POWER_FAILURE
  float pool=hotspot(vec2(x+uStreetLayout.z,left),size)*poweredPole(s,uStreetLayout.x*.5);
  pool+=hotspot(vec2(x-uStreetLayout.z,right),size)*poweredPole(s,0.);
  if(cover<=.0) return uPole.rgb*.19*pool;
  float bay=repeatAt(s,uStreetLayout.y);
  vec2 voltage=texelFetch(uVoltage,ivec2(int((s-bay)/uStreetLayout.y+.5),0),0).gb;
  float tubes=hotspot(vec2(x+4.18,bay),vec2(4.8,3.75))*voltage.x;
  tubes+=hotspot(vec2(x-4.18,bay),vec2(4.8,3.75))*voltage.y;
  return mix(uPole.rgb*.19*pool,vec3(.079,.135,.167)*tubes,cover);
#else
  float pools=hotspot(vec2(x+uStreetLayout.z,left),size)+hotspot(vec2(x-uStreetLayout.z,right),size);
  vec3 exterior=uPole.rgb*pools*mix(.128,.05,daylight);
  if(cover==0.) return exterior;
  float bay=repeatAt(s,uStreetLayout.y);
  float lamps=hotspot(vec2(abs(x)-4.18,bay),vec2(4.8,3.75));
  float strips=exp(-sq((uWidth-abs(x)-2.)*.26));
  vec3 tint=uTheme==2.?vec3(1.,.24,.092):uSecondary;
  vec3 interior=vec3(.134,.132,.126)*lamps+vec3(.045,.052,.055)*strips;
  interior+=tint*exp(-sq(bay*.44))*(.031+.047*sq(x/uWidth));
  return mix(exterior,interior,cover);
#endif
}

// Trace a coarse cone to the two staggered rows of luminaires. The dry
// specular lobe is wide down the road but narrow across it. At grazing
// angles more than one pole falls inside the same lobe.
vec3 roadHighlights(vec3 eye,vec3 normal,float cover,float daylight,vec2 slope) {
  vec2 right=vec2(cos(vData.a),sin(vData.a));
  vec2 ray=vec2(dot(-eye.xz,right),dot(-eye.xz,vec2(right.y,-right.x)));
  float rise=max(.072,dot(eye,normal)+.081*slope.y);
  float projection=mix(uPole.a,6.23,cover)/rise;
  vec2 p=vUV+(ray+.128*slope)*projection;
  float spacing=mix(uStreetLayout.x,uStreetLayout.y,cover);
  float crossfall=abs(p.x)-mix(uStreetLayout.z,4.18,cover);
  float along=poleDistance(mod(p.y,uLength),step(p.x,0.)*uStreetLayout.x*.5);
  along=mix(along,abs(repeatAt(p.y,uStreetLayout.y)),cover);
  vec2 radius=vec2(.58+.038*projection,1.91+.29*projection);
  float lobe=hotspot(vec2(crossfall,along),radius);
  vec3 tint=mix(uPole.rgb,vec3(.91,.931,.983),cover);
  float power=uTheme==4.?.207:uTheme==0.?.18:.141;
  return tint*lobe*(power-.066*daylight)*min(1.,spacing/radius.y);
}

// Steel service covers and expansion strips interrupt the aggregate,
// the markings and the mirror image at exactly the same locations.
float serviceCover(vec2 p,vec2 px,inout vec3 albedo,inout float tar) {
  float pixel=length(px);
  float r=length(p);
  float rim=stripe(r-.42,.028,pixel);
  float disc=stripe(r,.395,pixel);
  vec2 rotated=mat2(.8,.6,-.6,.8)*p;
  float knurl=dash(rotated.x,.061,.012,pixel)*dash(rotated.y,.083,.027,pixel);
  float groove=stripe(r-.333,.009,pixel)+stripe(r-.181,.012,pixel);
  float lift=stripe(length(abs(p)-vec2(.298,.09)),.024,pixel);
  albedo=mix(albedo,vec3(.155,.159,.164)*(.78+.53*knurl+.47*groove),disc);
  albedo+=vec3(.14,.142,.141)*(rim+stripe(r-.376,.009,pixel));
  tar*=1.-.86*sat(stripe(r-.398,.016,pixel)+stripe(r-.45,.011,pixel)+lift);
  return sat(disc+rim);
}

float expansionPlate(vec2 p,vec2 px,inout vec3 albedo,inout float tar) {
  float plate=stripe(p.y,.197,px.y);
  float tooth=.071-abs(repeatAt(p.x,.338))*.854;
  float seam=stripe(p.y-tooth,.023,px.y+.854*px.x);
  float edge=stripe(abs(p.y)-.183,.012,px.y);
  float r=length(vec2(repeatAt(p.x,.338),abs(p.y)-.129));
  float bolt=stripe(r-.024,.006,length(px));
  albedo=mix(albedo,vec3(.226,.207,.193)+vec3(.231,.213,.187)*(bolt+stripe(p.y-tooth-.031,.006,px.y+px.x)),plate);
  tar*=1.-sat(.89*seam+.59*edge+.61*stripe(r,.017,length(px)));
  return plate;
}

// A swept box has two more sides perpendicular to the sun's ground ray.
// Separate lower body and roof silhouettes preserve the foreshortening of
// a low sports car without drawing six more models into a depth target.
float sweptBox(vec2 p,vec2 halfSize,vec2 ray,vec2 across,float height,float span){
  vec2 d=p-ray*height;
  vec2 edges=abs(d)-halfSize-abs(ray)*span;
  float bevel=abs(dot(across,d))-dot(abs(across),halfSize);
  return max(max(edges.x,edges.y),bevel);
}
float carShadow(vec2 p,vec4 shape,float dist,bool hovering){
  float invLen=1./max(.01,dot(shape.xy,shape.xy));
  vec2 axis=vec2(-shape.y,shape.x)*sqrt(invLen);
  float taper=smoothstep(.64,shape.w,dot(p,shape.xy)*invLen);
  vec2 base=vec2(hovering?.51:.94,shape.z-.14);
  vec2 roofSize=mix(base,hovering?vec2(.255,.47):vec2(.71,1.07),taper);
  float body=sweptBox(p,base,shape.xy,axis,hovering?.625:.44,hovering?.28:.32);
  float roof=sweptBox(p-vec2(0.,.16*taper),roofSize,shape.xy,axis,(shape.w+.72)*.5,(shape.w-.72)*.5);
  float penumbra=.124+.071*taper+min(.36,dist*.004);
  return 1.-smoothstep(-penumbra,penumbra,min(body,roof));
}

void main(){
  vec3 eye=normalize(cameraPosition-vWorld);
  float dist=length(cameraPosition-vWorld);
  vec3 normal=normalize(vNormal);
  vec2 q=vWorld.xz;
  vec2 px=max(fwidth(vUV),vec2(.0001));
  vec4 a=texture2D(uNoise,q*.03125);
  vec4 b=texture2D(uNoise,q*.256);
  vec4 c=texture2D(uNoise,q*1.35);
  bool studio=uStudio>.5;
  // Fit a whole number of long asphalt sections around each closed lap.
  float blocks=max(1.,floor(uLength/78.+.5));
  vec4 g=texture2D(uNoise,studio?q*6.4:vUV*vec2(.24,blocks/max(uLength,1.)));
  // Six-metre patches with a second, road-aligned layer for the much
  // longer streaks left by tyres. Close both UV periods around the lap.
  float sections=max(1.,floor(uLength/6.35+.5));
  vec2 aggregateUV=vUV*vec2(.1575,sections/max(1.,uLength));
  vec3 stone=texture2D(uAsphalt,aggregateUV).rgb-.5;
  vec3 scuff=texture2D(uAsphalt,vUV*vec2(.233,blocks/max(1.,uLength))+.429).rgb-.5;
  vec2 facets=stone.rb+.42*scuff.rb;
  float grain=(b.b-.5)*.64+(b.g-.5)*.57+(c.g-.5)*.63+(c.a-.5)*.42;
  if(studio) grain=(c.b-.5)*.49+(c.g-.49)*.55+(g.a-.5)*.39+(b.a-.5)*.075;
  // Keep the two puddle layers in sync with tireWater() and wheel spray.
  float patches=sat((a.r-.4)*1.3+(b.r-.39)*.8+(b.g-.43)*.21+.13);
  float pool=smoothstep(.25,.625,patches+grain*.064);
  float cover=studio?0.:vData.g;
  float daylight=float(uTheme==1. || uTheme==3.)*(1.-cover);
  float wet=vData.r*(.43+.52*pool);
  float fresnel=pow(1.-sat(dot(eye,normal)),3.);
  float x=vUV.x,s=vUV.y,ax=abs(x);
#ifdef DREAM_ROAD
  float lap=uDreamDeck.x;
  float glazing=lap>2.5?vPanel.y:lap>1.5?vPanel.x:0.;
  vec2 signPad=uPads[uDreamPads.x].xy;
  float signDist=s-signPad.x;
  // The sign reflects in the run-up; the gap itself is empty geometry.
  float polish=smoothstep(-144.,-70.,signDist)*(1.-smoothstep(-12.,22.,signDist));
  polish*=lap>2.5?.93:lap>.5?.51:0.;
  if(lap>1.5 && lap<2.5)
    polish+=.71*smoothstep(-10.,20.,s-uDreamCeiling.x)*smoothstep(-10.,20.,uDreamCeiling.y-s);
  wet=mix(wet,1.,max(polish,.69*glazing));
#endif
  float edge=uWidth-ax;
  vec3 albedo=vec3(.099,.106,.122);
  float tar=1.;
  float equipment=0.;
  float wear=smoothstep(.28,.59,b.r+c.g*.31+grain*.56);
  float paint=0.;
  vec3 paintColor=vec3(.66,.7,.81);
  vec3 radiation=vec3(0.);
  if(studio){
    // The showroom's polished concrete has square joints and parking lines.
    vec2 seams=abs(fract((q+vec2(.19,1.07))*.16667)-.5)*6.;
    float joint=min(seams.x,seams.y);
    float cut=line(joint,.0,.014)*.75+line(joint,.026,.008)*.25;
    tar=1.-cut*(1.-smoothstep(10.,32.,dist));
    float strip=line(x,-3.71,.078)+line(x,-4.12,.032)+line(x,4.14,.087)+line(s,-3.58,.067)*step(ax,3.72);
    if(abs(x-4.86)<.62) strip+=step(.65,fract((x+s)*.81));
    paint=strip*.51;
    paintColor=vec3(.94,.73,.26);
    paint+=line(x,2.98,.049)*step(abs(s+1.81),5.41)*.8;
    albedo=vec3(.071,.078,.138)*.64;
    wet=.93*mix(.69,1.,pool);
  }else{
    vec3 dry=uTheme==1.?vec3(.236,.215,.218):vec3(.235,.229,.258);
    albedo=mix(albedo,dry,daylight);
    if(uTheme==2.) albedo=vec3(.143,.139,.141);
    if(uTheme==4.) {
      // Wind carries powder up to the shoulder line on the high passes.
      // The racing surface and both tunnel interiors stay dry.
      float high=smoothstep(65.,158.,vWorld.y+19.*(a.r-.5))*(1.-cover);
#ifdef POWER_FAILURE
      high=max(high,.66*(1.-cover));
#endif
      float snow=high*(1.-smoothstep(.03,.36,edge-.75*(b.r-.35)-.24*grain));
      albedo=mix(vec3(.094,.104,.123),vec3(.45,.62,.76),snow);
      albedo+=high*vec3(.015,.018,.024);
    }
    float laneWidth=(uWidth-.94)*.5;
    float lane=min(ax,abs(ax-laneWidth));
    float bend=vData.b;
    float side=x<0.?-1.:1.;
    float detail=1.-smoothstep(16.,56.,dist);

    // Broad tracks in each traffic lane and a narrower, sweeping pair
    // where cars repeatedly brake and clip the inside of a bend.
    float tread=abs(abs(ax-laneWidth)-.5*laneWidth)-.89;
    float tracks=exp(-sq(tread*2.43))*(.79+.43*g.g);
    float path=abs(x-bend*(uWidth-3.8)+.43*(g.r-.5))-.86;
    float rubber=exp(-sq(path*2.95))*smoothstep(.21,.84,abs(bend));
    albedo*=1.-(.146+.19*(g.g-.5))*tracks-(.352+.18*(b.g-.5))*rubber;
    // Finer pairs of rubber streaks from off-line overtakes on a bend.
    float arc=x+bend*(uWidth-4.75)+.29*(g.r-.5);
    float slide=exp(-sq((abs(arc)-.88)*8.9))*smoothstep(.19,.79,abs(bend));
    albedo*=1.-slide*.36;
    wet*=1.-.13*tracks-.24*rubber;
    float flecks=smoothstep(.22,.78,b.g+grain*.68);
    wear=(.69+.31*wear)*(.71+.29*flecks)*smoothstep(-.267,-.058,stone.g+.18*facets.x);
    paintColor=mix(vec3(.706,.722,.73),vec3(.887,.876,.848),daylight);
    float chipped=.043*facets.x+.015*facets.y;
    float shoulder=stripe(edge-.96+chipped,.092,px.x)+.51*stripe(edge-.694+chipped,.029,px.x);
    float roadDashes=stripe(lane+chipped,.083,px.x)*dash(s-5.,10.,1.88,px.y)*smoothstep(1.35,1.73,min(s,uLength-s));
    paint=shoulder+roadDashes*.95+.95*gridPaint(px);
    float apex=smoothstep(.39,.69,side*bend)*stripe(edge-1.39,.296,px.x);
    float block=dash(s,3.4,.85,px.y);
    paintColor=mix(paintColor,mix(vec3(.78,.19,.13),vec3(.91,.88,.79),block),apex);
    paint+=apex*.94;
    float studs=stripe(lane,.071,px.x)*dash(s-2.26,10.,.066,px.y)*detail;
    radiation+=vec3(.71,.572,.434)*studs;

    // Weathered resurfacing runs with the road. Expansion joints only
    // cross it at bridge piers, never as a world-aligned tiling grid.
    float seam=ax-laneWidth*.93+(a.r-.5)*.33+(a.g-.5)*.113;
    float seal=stripe(seam,.022,px.x+.009)*smoothstep(.25,.59,g.r);
    tar-=.48*seal*detail;
    if(detail>0. && min(s,uLength-s)>3.){
      float joint=repeatAt(s,uStreetLayout.w);
      if((uTheme==1. || uTheme==3.) && abs(joint)<.61) {
        equipment=expansionPlate(vec2(x,joint),px,albedo,tar);
      } else if(uTheme==0. || uTheme==2.) {
        vec2 lid=vec2(edge-3.4,repeatAt(s-7.15+side*11.21,47.7));
        if(dot(lid,lid)<.49) equipment=serviceCover(lid,px,albedo,tar);
        // Transverse slot drain just outside the roof, independent of
        // the player's tunnel transition and of the current camera.
        if(cover>.14 && cover<.36){
          float offset=(cover-.25)*26.;
          float plate=stripe(offset,.229,px.y);
          float slots=dash(x,.096,.023,px.x)*stripe(offset,.156,px.y);
          albedo=mix(albedo,vec3(.22,.223,.231),plate);
          tar*=1.-.93*slots;
          equipment=max(equipment,plate);
        }
      }
      equipment*=detail;
      paint*=1.-equipment;
    }

    // Shallow longitudinal gutter, recessed steel drain and slotted grate.
    if(uTheme==4. && edge<1.27 && cover<.99 && detail>0.){
      // Broken bits of snow and damp grit scattered ahead of the bank.
      // Limit them to the verge and taper them away beneath the portals.
      vec3 chips=texture2D(uNoise,vUV*.119).rgb;
      float pile=.54+.34*(b.g-.45)+.18*(a.r-.5)+.18*stone.g;
      float lip=edge-pile;
      float lumps=chips.r+.66*chips.g+.37*grain-.49;
      float scatter=smoothstep(.35,.55,lumps-lip*1.63)*(1.-smoothstep(.2,.61,lip));
      float mask=scatter*detail*(1.-cover);
      vec3 powder=vec3(.51,.587,.671)*(.81+.53*stone.g+.39*chips.b+.51*grain);
      albedo=mix(albedo,powder,mask);
      paint*=1.-mask;
      tar*=1.-.48*(1.-mask)*detail*(1.-smoothstep(.0,.33,abs(lip)))*(1.-cover);
    }else if(edge<.85 && detail>0.){
      float gutter=stripe(edge-.319,.283,px.x)*detail;
      albedo=mix(albedo,vec3(.167,.161,.187),gutter*.67);
      tar-=.37*stripe(edge-.604,.015,px.x)*detail;
      float dz=repeatAt(s+side*4.7,18.);
      float frame=stripe(edge-.328,.233,px.x)*stripe(dz,.72,px.y)*detail;
      float slots=dash(dz,.104,.033,px.y)*stripe(abs(edge-.328)-.11,.076,px.x)*stripe(dz,.674,px.y);
      albedo=mix(albedo,vec3(.25,.267,.29)*(1.-.91*slots),frame);
      tar-=frame*.83*slots;
      equipment=max(equipment,frame);
    }
    tar=max(.065,tar);
#ifdef POWER_FAILURE
    paint+=studs;
    float markerDist=abs(repeatAt(s,2.*uMarkerSpacing));
    float marker=hotspot(vec2(edge-.27,markerDist),vec2(1.36,1.47));
    radiation=vec3(.181,.078,.018)*marker;
#else
    float neon=exp(-max(.0,edge)*.92)*(.65+.61*a.r);
    vec3 rail=barrierTint(step(.0,x));
    float station=max(0.,barrierStation(s)-barrierLength());
    radiation+=rail*neon*exp(-sq(station*1.46))*(.198-.087*daylight);
    float marker=hotspot(vec2(edge-.54,station),vec2(.96,.56));
    radiation+=vec3(.075,.056,.034)*marker*(1.-.64*daylight)*detail;
    radiation+=roadHighlights(eye,normal,cover,daylight,facets)*(.87+.78*stone.g+.39*scuff.g);
#endif
    tar*=.68+.32*smoothstep(.0,.29,edge);
    radiation+=streetLight(cover,daylight);
    // Pads are ordered along the lap. Even on long routes only one can
    // overlap this fragment, and no subsequent pad can appear behind it.
    for(int i=0;i<PAD_COUNT;i++){
      vec2 p=vUV-uPads[i].yx;
      if(p.y < -9.) break;
      if(abs(p.y)<9. && abs(p.x)<4.8) {
#ifdef DREAM_ROAD
        if(lap>2.5 && (i==uDreamPads.x || (i==uDreamPads.y && x>uDreamGaps[1].z))) continue;
#endif
        vec2 edgeDist=vec2(2.9,5.6)-abs(p);
        float plate=stripe(p.x,2.9,px.x)*stripe(p.y,5.6,px.y);
        paint*=1.-plate;
        radiation*=1.-plate;
        tar=max(tar,plate);
        equipment=max(equipment,plate);
        // Aluminium edges, expansion gaps and a recessed pair of LED
        // strips in each non-slip tread. Integrate sub-pixel perforations.
        float rim=max(stripe(edgeDist.x-.17,.17,px.x),stripe(edgeDist.y-.079,.079,px.y));
        float gap=max(dash(p.x,1.28,.017,px.x),dash(p.y,1.6,.021,px.y));
        float drill=length(vec2(edgeDist.x-.088,repeatAt(p.y,.8)));
        float nut=stripe(drill,.039,length(px))-.77*stripe(drill,.018,length(px));
        float grid=dash(p.y,.104,.014,px.y)*dash(p.x,.071,.02,px.x);
        vec3 alloy=mix(vec3(.082,.103,.125),vec3(.277,.329,.356),rim);
        alloy=alloy*(1.-.64*gap-.28*grid)+.35*nut+.106*facets.y;
        albedo=mix(albedo,alloy,plate);
        float tip=repeatAt(p.y+abs(p.x)*.47,2.4);
        float arrow=stripe(tip,.299,px.y+.47*px.x)-.72*stripe(tip-.116,.051,px.y+.47*px.x);
        arrow*=stripe(p.y,5.41,px.y)*stripe(p.x,2.41,px.x)*(1.-.62*gap-.46*grid);
        float fringe=stripe(edgeDist.x-.241,.044,px.x)*stripe(p.y,5.43,px.y);
        float tick=dash(p.y,.8,.189,px.y)*stripe(edgeDist.x-.418,.058,px.x)*plate;
        float pulse=.906+.215*sin(p.y*1.6-uWeatherTime*9.);
        radiation+=vec3(.094,.857,1.03)*(pulse*arrow+fringe+tick*.66+hotspot(p,vec2(2.85,5.8))*.104);
        radiation+=vec3(.29,.61,.704)*exp(-abs(tip)*5.)*stripe(p.x,2.4,px.x)*plate*.24;
#ifdef POWER_FAILURE
        radiation*=.49;
#endif
        break;
      }
    }
  }
  float markings=sat(paint)*(.31+.68*wear)*tar;
  vec3 diffuse=mix(albedo,paintColor*.91,markings);
  if(studio) {
    diffuse*=tar*(.84+grain*.48+.43*(b.r-.27)+.51*(a.r-.5));
  } else {
    float longWear=.078*(g.r-.5)+.125*(g.g-.5)+.716*scuff.g;
    float grit=1.04*stone.g+.21*facets.x+.122*(b.g-.5);
    // Keep macro mottling quiet. It's the grazingly lit aggregate and
    // rubber deposits that resolve up close, even after mip filtering.
    float pavement=1.+.19*grain+.103*(a.r-.5)+.094*(b.r-.5);
    pavement+=mix(longWear+grit,.52*grit,sat(.53*markings+equipment));
    diffuse*=tar*max(.19,pavement);
  }
  diffuse*=mix(1.,.64,wet*pool);
  float rough=studio?(.16+.7*(1.-pool))*(.5+.5*(1.-eye.y)):.91-.76*wet;
  vec2 slopes=(a.gb-.5)*.019+(b.ga-.5)*.027+(c.ga-.5)*.017;
  vec2 streak=(texture2D(uNoise,vec2(q.x*.135+q.y*.053,q.y*2.3)).ba-.5)*.042;
  vec2 ripple=(slopes+streak*.55)*vec2(.63,1.75)*(.5+rough*1.72);
  if(!studio){
    // Pooled water resolves a steadier image than pebbled, damp asphalt.
    ripple=vec2(.57,1.69)*((a.gr-.5)*.008+(b.ag-.5)*.024+streak*.39)*(.43+rough*1.66);
    ripple+=facets*vec2(.037,.189)*(.66+.87*rough);
    if(uRoadRain>.001 && dist<14. && pool>.01 && wet>0.){
      vec2 cell=q*1.73;
      float seed=hash21(floor(cell));
      float age=fract(seed+uWeatherTime*(.92+.76*seed));
      vec2 p=fract(cell)-.5+(vec2(seed,fract(seed*13.4))-.5)*.39;
      float ring=length(p)-age*.278;
      float wave=exp(-sq(ring/.032))*(1.-age)*uRoadRain*vData.r*pool*(1.-smoothstep(7.,14.,dist));
      ripple+=p*(wave*.119);
      radiation+=vec3(.069,.086,.119)*wave;
    }
  }
#ifdef DREAM_ROAD
  ripple*=1.-.73*polish;
#endif
  vec3 reflection=vec3(.0);
  vec4 mirror=uMirrorVP*vec4(vWorld,1.);
  if(uReflected>.0 && mirror.w>.0) {
    vec2 uv=mirror.xy/mirror.w*.5+.5;
    vec2 st=clamp(uv+ripple,vec2(.002),vec2(.998));
    // Keep adjacent filter taps within about two mirror texels. A fixed
    // UV spread splits a single LED rail into several lines at high DPI.
    vec2 size=vec2(textureSize(uMirror,0));
    vec2 offset=studio?vec2(.001,.003+rough*.014):vec2(.23,1.)*(1.22+.79*rough)/size;
    vec3 weights=studio?vec3(.48,.27,.25):vec3(.39,.305,.305);
    reflection=texture2D(uMirror,st).rgb*weights.x;
    reflection+=texture2D(uMirror,st+offset).rgb*weights.y;
    reflection+=texture2D(uMirror,st-offset).rgb*weights.z;
    if(!studio && uTheme==0. && vData.r>.01){
      // Ripple the broad reflection independently of the concentrated
      // core. Lower frequencies carry most of a long reflection.
      vec3 streak=texture2D(uWetLights,uv+ripple*vec2(.76,.45)).rgb;
      float spread=(4.63+2.13*pool)*vData.r;
      reflection=reflection*(.829+.151*pool)+streak*spread/(1.+.82*max(streak.r,max(streak.g,streak.b)));
    } else if(!studio && size.y>420.){
      reflection*=.78;
      reflection+=texture2D(uMirror,st+2.*offset).rgb*.11;
      reflection+=texture2D(uMirror,st-2.*offset).rgb*.11;
    }
    reflection*=smoothstep(.0,.06,min(uv.x,1.-uv.x))*smoothstep(.0,.12,min(uv.y,1.-uv.y));
  } else {
    reflection=mix(mix(uSky,uHorizon,fresnel),vec3(.18,.13,.19),cover);
    if(wet>.0 && !studio) {
      // Intersect a rippled ray with the guardrail and lamps in road
      // coordinates for low quality and nonrecursive rear mirrors.
      vec2 right=vec2(cos(vData.a),sin(vData.a));
      vec2 ray=vec2(dot(-eye.xz,right)+ripple.x,dot(-eye.xz,vec2(right.y,-right.x)));
      float rise=max(.02,eye.y+ripple.y*.82);
      float h=(uWidth+.26-sign(ray.x)*x)*rise/max(.01,abs(ray.x));
      float rail=1.-smoothstep(.022,.37+rough*.23,abs(h-.656));
      vec2 lamp=vUV+ray*(uPole.a/rise);
      float along=poleDistance(mod(lamp.y,uLength),step(lamp.x,0.)*uStreetLayout.x*.5);
      float glow=hotspot(vec2(abs(lamp.x)-uStreetLayout.z,along),vec2(1.68,3.5));
      float atRail=s+ray.y*h/rise;
      float led=1.-smoothstep(.0,.49,max(.0,barrierStation(atRail)-barrierLength()));
      vec3 strip=barrierTint(step(.0,ray.x))*led;
      // Reproject the car's existing cubemap onto a pair of storefronts
      // running parallel to the road. Fade each block before it repeats.
      float wall=uWidth+5.8;
      float k=(wall-sign(ray.x)*x)/max(.1,abs(ray.x+3.2*ripple.x));
      float block=uLength/blocks;
      float alongWall=repeatAt(s+ray.y*k+12.*sign(ray.x),block);
      float fade=smoothstep(.13,.39,abs(ray.x))*(1.-smoothstep(.37,.5,abs(alongWall)/block));
      vec3 sampleRay=vec3(wall*sign(ray.x),rise*k-1.,-alongWall);
#ifdef DREAM_ROAD
      sampleRay=transpose(uCityFrame)*sampleRay;
#endif
      vec3 probe=textureLod(uCity,sampleRay,1.82+rough*2.45).rgb;
      reflection=mix(reflection,min(probe,vec3(.68)),.78*fade);
      reflection+=(strip*.79*rail+uPole.rgb*glow)*(.38+.69*pool);
#ifdef DREAM_ROAD
      if(lap>.5 && abs(signDist)<105.) {
        float reach=1.-smoothstep(65.,105.,abs(signDist));
        reflection+=dreamMirror(vWorld,reflect(-eye,normal),ripple)*reach*(lap>2.5?.46:.74);
      }
#endif
    }
  }
#ifdef POWER_FAILURE
  vec3 iceReflection=reflection;
  reflection*=uReflected>.0?.31:.31*passAmbient;
  float headlights=0.;
#endif
  if(studio) reflection*=mix(.25,.81,wet)*(.72+.26*fresnel)*(.78+grain*.61);
  else {
    // Small, bright sources glisten even where dark reflected buildings
    // break up. Preserve the larger mirror panels of the dream circuit.
    float strength=(.049+.088*fresnel+.041*cover+wet*(.51+.28*fresnel));
    float scatter=max(.18,.95+grain*.34+stone.g*1.11+scuff.g*.57);
    reflection*=strength*scatter*(1.-.81*equipment)*(1.-.44*daylight);
    if(uTheme==0.) reflection+=max(vec3(0.),reflection-.285)*wet*.47;
  }
#ifdef DREAM_ROAD
  // On banked approaches the eye can be below an uphill section. The
  // reflection only depends on the eye's height above that local surface.
  vec3 glassEye=vec3(eye.x,dot(eye,normal),eye.z);
  if(glazing>.001 && dist<66.) {
    float mixGlass=glazing*(1.-smoothstep(26.,66.,dist))*(1.-equipment);
    reflection=mix(reflection,facadeGlass(reflection,vUV,px,glassEye,vData.a,uWidth),mixGlass);
  }
  float echo=s-uDreamGaps[0].x+16.;
  if(lap>2.5 && abs(echo)<11.)
    reflection+=fracturedEcho(vec2(x-signPad.y,echo),ripple,px);
  if(lap>1.5 && lap<2.5 && s>uDreamCeiling.x && s<uDreamCeiling.y)
    reflection=submergedLights(reflection,vUV,glassEye,vData.a,uStreetLayout.y,uWidth);
#endif
  float occlusion=1.;
  float tyreShade=1.;
  float direct=daylight>0.?sunVisibility(vWorld):0.;
#ifdef DREAM_ROAD
  direct*=smoothstep(.0,.08,dot(normal,uSceneSun));
#endif
  for(int i=0;i<6;i++) {
    if(i>=uCount) break;
    vec4 car=uCars[i];vec2 delta=q-car.xy;
    float visible=uBody[i].x;
#ifdef POWER_FAILURE
    if(dot(delta,delta)>(i==0?6500.:1850.) || visible<=.0)continue;
#else
    if(dot(delta,delta)>970. || visible<=.0)continue;
#endif
    vec2 t=vec2(dot(delta,car.zw),dot(delta,vec2(-car.w,car.z)));
    vec4 axle=uAxles[i];
    bool hovering=axle.y==0.;
    if(daylight>0.) direct*=1.-visible*carShadow(t,uShadows[i],dist,hovering);
    vec2 local=vec2(abs(t.x),t.y);
    float dz=min(abs(local.y-axle.z),abs(local.y-axle.w));
    float dx=abs(local.x-axle.x);
    if(hovering) {
      // Broad penumbra in the air gap. The bright pools under the thrusters
      // replace the four black tyre contacts, even on an inverted road.
      float shade=hotspot(max(abs(t)-vec2(.19,1.06),vec2(0.)),vec2(.58,.8));
      occlusion*=1.-.68*shade*visible;
      float lift=hotspot(vec2(dx,dz),vec2(.44,.58));
      float wash=hotspot(vec2(dx,dz),vec2(.85,1.13));
      radiation+=uGlow[i].rgb*(.64*lift+.26*wash)*visible*(1.-.34*daylight);
    }else{
      vec2 shadow=max(abs(t)-vec2(.83,1.908),vec2(0.));
      float shade=hotspot(shadow,vec2(.62,.86));
      occlusion*=1.-shade*.95*visible;
      float under=hotspot(max(abs(t)-vec2(.74,1.86),vec2(.0)),vec2(.76,.79));
      radiation+=uGlow[i].rgb*under*(.27+.46*sat(abs(t.x)))*visible*(1.-.61*daylight);
      float well=hotspot(vec2(dx,dz),vec2(.24,.42));
      float contact=hotspot(vec2(max(0.,dx-axle.y*.7),dz),vec2(.088,.159));
      occlusion*=1.-.98*well*visible;
      tyreShade*=1.-(.33*well+.62*contact)*visible;
    }
    vec4 lamps=uLamps[i];
    vec2 rear=local-lamps.zw;
    float tail=hotspot(rear-vec2(0.,.18),vec2(.49,.81));
    tail+=hotspot(rear-vec2(.05,1.32),vec2(.36,2.17))*.17;
    float tailPower=hovering?.16+.51*uGlow[i].a:.45+.72*uGlow[i].a;
    float spill=studio?1.:(.42-.19*daylight+.36*wet);
    float gloss=wet;
#ifndef POWER_FAILURE
    if(uTheme==4.) gloss=.52*(1.-cover);
    if(uTheme==1. || uTheme==3.) gloss=.27*daylight;
#endif
    if(gloss>.02 && !studio){
      // Project both lamps onto the water using the camera's azimuth.
      // The roughness stretches the image towards the viewer, including
      // when a photo is taken from the side of a drifting car.
      vec2 view=vec2(dot(eye.xz,car.zw),dot(eye.xz,vec2(-car.w,car.z)));
      vec2 dir=view/max(.016,length(view));
      float grazing=length(view)/max(.109,dot(eye,normal));
      vec2 image=t+vec2(5.2,3.8)*ripple;
      float beam=lampImages(image,lamps.zw,dir,grazing,.68);
      float sheen=gloss*max(.11,1.13+1.29*pool+2.91*stone.g);
      tail+=beam*sheen*smoothstep(-.18,.61,dir.y);
      if(dir.y<.0 && wet>.03) {
        float front=lampImages(image,lamps.xy,dir,grazing,.55);
        radiation+=vec3(.536,.719,.93)*front*sheen*smoothstep(.0,.69,-dir.y)*visible;
      }
    }
    radiation+=vec3(1.,.024,.056)*tail*tailPower*visible*spill;
    vec4 wind=uWind[i];
    if(uBody[i].z+uBody[i].w>.005 && abs(local.y)<5. && local.x<3.5){
      // Follow the low side rails and the advancing front, keeping the
      // centre of the floor clear for the driver's underglow colour.
      float back=smoothstep(wind.x-.2,wind.x+2.8,local.y);
      float lane=wind.y+.18+.47*back;
      float sweep=local.y-uBody[i].y+.21;
      float pulse=exp(-sq(sweep*1.8))*(1.-smoothstep(1.29,3.6,uBody[i].y));
      float center=windOffset(t.y,wind.xy,wind.z);
      vec2 rail=vec2(abs(t.x-center)-lane,local.y-.86);
      float tint=hotspot(rail,vec2(.41+.24*back,2.14));
      vec3 beam=uBoostTint[i];
      float pressure=mix(uBody[i].z,uBody[i].w,smoothstep(-2.85,4.75,local.y));
      radiation+=beam*(.147+.3*pulse)*tint*pressure*visible*(1.-.38*daylight);
    }
    if(wind.w!=0. && local.y>0. && local.y<10. && local.x<5.){
      // FX are excluded from the planar mirror. Project the glowing gas
      // onto the ground from its actual mounting height, then break that
      // narrow reflection up with the same puddles as the rest of the road.
      float power=abs(wind.w);
      bool shift=wind.w<0.;
      float reach=shift?.32:.34+.92*power;
      vec4 port=uLeftJet[i], starboard=uRightJet[i];
      vec2 poolLight=max(jetLight(t,port,reach),jetLight(t,starboard,reach));
      vec3 light=shift?vec3(1.32,.29,.042):mix(vec3(.052,.29,.89),uBoostTint[i],.69);
      vec3 hot=shift?vec3(1.34,.58,.14):mix(vec3(.19,.87,1.29),uBoostTint[i],.46);
      vec3 spill=light*poolLight.x*(.32-.12*daylight)+hot*poolLight.y*.22;
      if(wet>.01){
        vec2 toEye=vec2(dot(eye.xz,car.zw),dot(eye.xz,vec2(-car.w,car.z)))/max(.18,dot(eye,normal));
        vec2 image=t+ripple*vec2(5.,7.);
        vec2 radius=vec2(.084+.11*rough,.23+.61*reach);
        vec2 peak=vec2(0.,.53*reach);
        float echo=max(hotspot(jetFootprint(image-toEye*port.y,port)-peak,radius),
                       hotspot(jetFootprint(image-toEye*starboard.y,starboard)-peak,radius));
        spill+=hot*echo*wet*(.24+.43*pool+.28*grain);
      }
      radiation+=spill*power*visible*(1.-.26*wet);
    }
    float z=-local.y;
    float range=z+lamps.y;
#ifdef POWER_FAILURE
    float beam=auroraCone(local.x,range,lamps.x)*visible;
    if(i>0) beam*=.52*(1.-smoothstep(17.,39.,range));
    headlights+=beam*(1.-min(.87,.68*headlights));
#else
    float beam=hotspot(vec2(local.x-lamps.x,range-2.76),vec2(.94+max(.0,z)*.22,6.2));
    if(!studio){
      float farLobe=hotspot(vec2(local.x-lamps.x,range-9.),vec2(1.46+max(0.,range)*.17,8.61));
      beam=(.64*beam+.46*farLobe)*(1.-daylight*.818);
    }
    float light=beam*smoothstep(-.4,1.22,range);
    vec3 kelvin=studio?vec3(.575,.768,1.):uTheme==2.?vec3(1.,.833,.663):vec3(.753,.864,1.);
    radiation+=kelvin*light*((studio?.38:.269)+.43*markings+.33*grain)*visible;
#endif
  }
#ifdef POWER_FAILURE
  diffuse*=vec3(.112,.147,.197)*passAmbient+vec3(1.37,1.39,1.41)*headlights;
  radiation+=vec3(.097,.138,.174)*headlights*(.9+.48*grain);
#endif
  if(daylight>0.){
    vec3 sunTint=uTheme==1.?vec3(1.,.69,.42):vec3(1.,.83,.94);
    vec3 facet=normalize(normal+vec3(facets.x,0.,facets.y)*.26);
    float glint=pow(sat(dot(reflect(-eye,facet),uSceneSun)),68.);
    float skyLight=sat(dot(normal,uSceneSun)*3.51);
    vec3 indirect=vec3(.615,.681,.79);
    diffuse*=mix(vec3(1.),indirect+sunTint*(.35+.24*skyLight)*direct,daylight);
    diffuse+=sunTint*(glint*.207*daylight*direct)*(.93+grain+.72*(b.g-.5)+1.28*stone.g+scuff.g);
  }
  vec3 color=diffuse*(.54+.46*occlusion)+reflection*occlusion*(1.-.61*markings);
  color+=radiation*(.85+grain*.73+(studio?.0:stone.g+.32*scuff.g))*tar;
#ifdef DREAM_ROAD
  if(lap>2.5) {
    vec3 guide=dreamGuide(vUV,px,dist,signPad.y);
    color=color*(1.-.69*sat(guide.g+guide.r))+guide*(.92+grain*.21);
  }
#endif
#ifdef POWER_FAILURE
  color=auroraIce(color,vWorld,vUV,headlights,iceReflection);
#endif
  color*=.31+.69*occlusion;
  color*=tyreShade;
  if(studio){
    float glitter=pow(sat((c.a+g.a)*.5+.18*(b.b-.5)),10.);
    color+=vec3(.095,.113,.21)*glitter*(1.-smoothstep(3.,25.,dist));
  }
  gl_FragColor=vec4(fogged(color,vWorld),1.);
}
`,wc=`uniform vec3 uIcePatch;

// Fissures between sheets of refrozen meltwater. Measure the difference
// between the two closest cells, then soften subpixel lines in the distance.
float iceFissures(vec2 q) {
  vec2 cell=floor(q);
  vec2 nearest=vec2(8.);
  for(int j=-1;j<=1;j++) for(int i=-1;i<=1;i++) {
    vec2 tile=vec2(float(i),float(j));
    float seed=hash21(cell+tile);
    vec2 delta=tile+.18+.64*vec2(seed,fract(seed*13.37))-fract(q);
    float gap=dot(delta,delta);
    nearest=vec2(min(nearest.x,gap),min(nearest.y,max(nearest.x,gap)));
  }
  float aa=max(.006,min(.26,length(fwidth(q))));
  return (1.-smoothstep(.0,.013+aa,nearest.y-nearest.x))*.024/(.024+aa);
}

vec3 auroraIce(vec3 color,vec3 world,vec2 uv,float headlights,vec3 reflection) {
  float margin=min(uv.y-uIcePatch.x,uIcePatch.y-uv.y);
  if(margin<=0.) return color;
  // Match iceAt() including the taper at each end and the dry passing lane.
  float k=smoothstep(.0,15.,margin);
  if(uIcePatch.z!=0.) k*=smoothstep(-2.,1.,uv.x*uIcePatch.z);
  if(k<=.0) return color;
  vec4 grain=texture2D(uNoise,world.xz*.087);
  vec2 streak=texture2D(uNoise,uv*vec2(.46,.047)).rg;
  float edge=4.*k*(1.-k);
  float cover=clamp(k+edge*(grain.r-.5)*.57,.0,1.);
  float frost=smoothstep(.37,.68,grain.r+.23*(streak.r-.5)+edge*.12);
  float light=min(1.,headlights);
  float cracks=iceFissures(world.xz*.29+(grain.rg-.5)*vec2(.18,.047));
  float glint=smoothstep(.64,.94,.61*grain.b+.39*streak.g);
  vec3 eye=normalize(cameraPosition-world);
  float grazing=pow(1.-abs(eye.y),3.);
  vec3 ice=color*vec3(.54,.74,.84);
  ice+=vec3(.039,.113,.161)*(.36+.37*frost+1.19*light);
  ice+=vec3(.43,.72,1.)*(.31+light)*(.38*cracks+.24*glint+.09*streak.g);
  ice+=reflection*vec3(.39,.57,.73)*(.52+.39*grazing)*(1.-.61*frost);
  return mix(color,ice,cover);
}
`,Mc=Oo.map(e=>is(e.hex));class Vc{constructor(t,a,n){this.world=t,this.track=a,this.deck=n;const o=fs[a?.index??0];this.planarReflection=!a||a.index===0||!!n||!!t.uniforms.uDanger.value;const l=is(o.color),i=a?.step??1,r=t.uniforms.uDanger.value?wc:n?.dreamSurface??"";if(this.mat=eo(t,r+X1+ys+`
`+bc,{uCars:new B(this.cars),uGlow:new B(this.glow),uLeftJet:new B(this.leftJet),uRightJet:new B(this.rightJet),uBody:new B(this.body),uWind:new B(this.wind),uBoostTint:new B(this.tint),uAxles:new B(this.axles),uLamps:new B(this.lamps),uShadows:new B(this.shadows),uPole:new B(new Ie(l.r,l.g,l.b,o.height)),uStreetLayout:new B(new Ie(Ln*i,_t*i,(a?.half??10)-i0,da*i)),uMarkerSpacing:new B(2*i),uAsphalt:new B(t.textures.asphalt),uRoadRain:new B(0),uCity:t.carLights.uCity,uMirror:this.mirror,uWetLights:this.wetLights,uMirrorVP:this.matrix,uReflected:this.reflected,uWidth:new B(a?.half||10),uLength:new B(a?.length||0),uCount:new B(0),uPads:new B(a?.pads.map(s=>new a0(s.s,s.offset))??[new a0(-100,0)])}),this.mat.defines.PAD_COUNT=this.mat.uniforms.uPads.value.length,t.uniforms.uDanger.value&&(this.mat.defines.POWER_FAILURE=1),a)this.mesh=new pt(va(a,void 0,n?.dreamColumns),this.mat),a.course.id==="night"&&(this.mesh.onBeforeRender=()=>{this.mat.uniforms.uRoadRain.value=this.world.uniforms.uReduced.value?0:this.world.lens.drops});else{const s=new xe;s.quad([-300,0,300],[300,0,300],[300,0,-300],[-300,0,-300],16777215,[-300,-300,300,300]),this.mesh=s.mesh(this.mat)}if(this.mesh.renderOrder=1,this.mesh.frustumCulled=!1,t.road.add(this.mesh),!n){const s=new wt({vertexShader:this.mat.vertexShader,fragmentShader:"void main() { gl_FragColor = vec4(0.); }",side:this.mat.side,colorWrite:!1,polygonOffset:!0,polygonOffsetFactor:1,polygonOffsetUnits:1});this.depth=new pt(this.mesh.geometry,s),this.depth.renderOrder=-1,this.depth.frustumCulled=!1,t.road.add(this.depth)}}cars=Array.from({length:6},()=>new Ie);glow=Array.from({length:6},()=>new Ie);leftJet=Array.from({length:6},()=>new Ie);rightJet=Array.from({length:6},()=>new Ie);body=Array.from({length:6},()=>new Ie);wind=Array.from({length:6},()=>new Ie);tint=Array.from({length:6},()=>ss[0]);axles=Array.from({length:6},()=>new Ie);lamps=Array.from({length:6},()=>new Ie);shadows=Array.from({length:6},()=>new Ie);mirror=new B(null);wetLights=new B(null);matrix=new B(new to);reflected=new B(1);planarReflection;mat;mesh;depth;dream;preparing;prepareDream(){return!this.track||!this.deck?Promise.resolve():this.preparing??=this.deck.buildDeck(this.world,this.track,this.mat,this.mesh).then(t=>{this.dream=t,this.setDream(1,0,!1,!1,0)})}setDream(t,a,n,o,l){this.dream?.pose(t,a,n,o,l)}cameraCeiling(t,a){return this.track&&this.deck?this.deck.dreamCameraCeiling(this.track,t,a):18}update(t,a=!0){const n=Math.min(6,t.length);let o=0;const l=this.world.uniforms.uSceneSun.value;for(let i=0;i<n;i++){const r=t[i],s=r.root,f=(!i&&a||s.visible)&&!r.material.uniforms.uBlackout.value?r.visibility:0;if(i&&f<=0)continue;const u=o++,p=-s.rotation.y,h=o0[r.model],{front:d,rear:m}=as[r.model],v=u===0?this.world.uniforms.uBeamMount.value:void 0;if(this.axles[u].set(h.trackHalf,h.tireHalfWidth,h.frontAxle,h.rearAxle),ga(this.lamps[u],d,m,v),this.cars[u].set(s.position.x,s.position.z,Math.cos(p),Math.sin(p)),this.world.theme===1||this.world.theme===3){const{z:M,w}=this.cars[u];ma(this.shadows[u],l,M,w,s.rotation.x,h.length,h.height)}const x=Mc[r.paintJob.glow];this.glow[u].set(x.r,x.g,x.b,r.material.uniforms.uBrake.value);const{front:y,barrier:b}=r.boost,g=Z1(r.boost.airspeed);this.body[u].set(f,y,b.x*g,b.z*g),this.wind[u]=r.wind,this.tint[u]=r.boostTint,this.leftJet[u]=r.leftJet,this.rightJet[u]=r.rightJet}this.mat.uniforms.uCount.value=o}renderSurface(t,a){t.render(this.mesh,a)}dispose(){this.depth?.removeFromParent(),this.depth?.material.dispose(),this.mesh.removeFromParent(),this.mesh.geometry.dispose(),this.dream?.dispose(),this.mat.dispose()}}export{jc as C,Fc as E,Ic as R,Cc as a,Mt as b,Lc as c,Ji as d,nt as e,ie as f,Oe as g,Dc as h,J2 as i,Vc as j,Rc as k,nc as l,he as n,ct as o,ot as p,De as s,rn as t,ac as w};
