const M=require('../sim.js');const{Sim,SPOTS,DOORS,FIX,GW,solid,field}=M;
const f=field(24*GW+32);for(const s of SPOTS)if(solid[s[3]*GW+s[2]]||f[s[3]*GW+s[2]]<0)console.log('blocked spot',s);for(const d of DOORS)if(solid[d[2]*GW+d[1]]||f[d[2]*GW+d[1]]<0)console.log('blocked door',d);for(const k in FIX)if(solid[FIX[k].y*GW+FIX[k].x])console.log('fix',k);
let un=0;for(let i=0;i<solid.length;i++)if(!solid[i]&&f[i]<0)un++;console.log('unreachable',un);
for(const level of[0,1,2]){const N=+process.argv[2]||150,R={},st={t:0,meets:0,right:0,wrong:0,skip:0,kills:0,sure:0};for(let g=0;g<N;g++){const s=new Sim({me:-1,level,seed:g*7919+level});let n=0;while(!s.over&&n++<60000){s.tick(1/20);if(s.meet){st.meets++;while(s.speak());const m=s.vote(-1);m.out<0?st.skip++:s.p[m.out].fake?st.right++:st.wrong++;s.close()}}
 const k=s.over?s.over.w+':'+s.over.why:'none';R[k]=(R[k]||0)+1;st.t+=s.t/N;st.kills+=s.ev.filter(e=>e.k==='break').length/N}
 console.log(level,R,JSON.stringify(st))}
