/* Hane: small things everything else leans on. Lengths are metres, y is up, angles are radians; a thing that faces +z has angle 0. */
'use strict';
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,$=id=>document.getElementById(id);
const PI=Math.PI,clamp=(v,a=0,b=1)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,smooth=(a,b,v)=>{v=clamp((v-a)/(b-a));return v*v*(3-2*v)},turnTo=(a,b,k)=>{let d=(b-a)%(2*PI);if(d>PI)d-=2*PI;if(d<-PI)d+=2*PI;return a+d*k};
const dice=s=>()=>{s=s+0x6D2B79F5|0;let q=Math.imul(s^s>>>15,1|s);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296};
const hex=h=>h.length<5?hex('#'+h[1]+h[1]+h[2]+h[2]+h[3]+h[3]):[parseInt(h.slice(1,3),16)/255,parseInt(h.slice(3,5),16)/255,parseInt(h.slice(5,7),16)/255];
const M4={
  id:()=>new Float32Array([1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]),
  mul(a,b,o=new Float32Array(16)){for(let c=0;c<4;c++){const x=b[c*4],y=b[c*4+1],z=b[c*4+2],w=b[c*4+3];for(let r=0;r<4;r++)o[c*4+r]=a[r]*x+a[4+r]*y+a[8+r]*z+a[12+r]*w}return o},
  /** place, then turn about y, x, z, then size */
  trs(x,y,z,ry=0,rx=0,rz=0,s=1,o=new Float32Array(16)){const a=Math.cos(ry),b=Math.sin(ry),c=Math.cos(rx),d=Math.sin(rx),e=Math.cos(rz),f=Math.sin(rz);
    o[0]=(a*e+b*d*f)*s;o[1]=c*f*s;o[2]=(a*d*f-b*e)*s;o[3]=0;o[4]=(b*d*e-a*f)*s;o[5]=c*e*s;o[6]=(b*f+a*d*e)*s;o[7]=0;o[8]=b*c*s;o[9]=-d*s;o[10]=a*c*s;o[11]=0;o[12]=x;o[13]=y;o[14]=z;o[15]=1;return o},
  persp(f,a,n,r){const q=1/Math.tan(f/2),o=new Float32Array(16);o[0]=q/a;o[5]=q;o[10]=(r+n)/(n-r);o[11]=-1;o[14]=2*r*n/(n-r);return o},
  ortho(w,h,n,r){const o=new Float32Array(16);o[0]=1/w;o[5]=1/h;o[10]=-2/(r-n);o[14]=-(r+n)/(r-n);o[15]=1;return o},
  look(e,c){let fx=c[0]-e[0],fy=c[1]-e[1],fz=c[2]-e[2],l=Math.hypot(fx,fy,fz);fx/=l;fy/=l;fz/=l;let sx=-fz,sz=fx;l=Math.hypot(sx,sz)||1;sx/=l;sz/=l;const ux=-sz*fy,uy=sz*fx-sx*fz,uz=sx*fy;
    return new Float32Array([sx,ux,-fx,0,0,uy,-fy,0,sz,uz,-fz,0,-(sx*e[0]+sz*e[2]),-(ux*e[0]+uy*e[1]+uz*e[2]),fx*e[0]+fy*e[1]+fz*e[2],1])},
  inv(m){const a=m,o=new Float32Array(16),b=[];const d=(i,j)=>a[i]*a[j+1]-a[i+1]*a[j];/* by rows of 2x2 minors */
    const b00=a[0]*a[5]-a[1]*a[4],b01=a[0]*a[6]-a[2]*a[4],b02=a[0]*a[7]-a[3]*a[4],b03=a[1]*a[6]-a[2]*a[5],b04=a[1]*a[7]-a[3]*a[5],b05=a[2]*a[7]-a[3]*a[6],b06=a[8]*a[13]-a[9]*a[12],b07=a[8]*a[14]-a[10]*a[12],b08=a[8]*a[15]-a[11]*a[12],b09=a[9]*a[14]-a[10]*a[13],b10=a[9]*a[15]-a[11]*a[13],b11=a[10]*a[15]-a[11]*a[14];
    const k=1/(b00*b11-b01*b10+b02*b09+b03*b08-b04*b07+b05*b06);
    o[0]=(a[5]*b11-a[6]*b10+a[7]*b09)*k;o[1]=(a[2]*b10-a[1]*b11-a[3]*b09)*k;o[2]=(a[13]*b05-a[14]*b04+a[15]*b03)*k;o[3]=(a[10]*b04-a[9]*b05-a[11]*b03)*k;
    o[4]=(a[6]*b08-a[4]*b11-a[7]*b07)*k;o[5]=(a[0]*b11-a[2]*b08+a[3]*b07)*k;o[6]=(a[14]*b02-a[12]*b05-a[15]*b01)*k;o[7]=(a[8]*b05-a[10]*b02+a[11]*b01)*k;
    o[8]=(a[4]*b10-a[5]*b08+a[7]*b06)*k;o[9]=(a[1]*b08-a[0]*b10-a[3]*b06)*k;o[10]=(a[12]*b04-a[13]*b02+a[15]*b00)*k;o[11]=(a[9]*b02-a[8]*b04-a[11]*b00)*k;
    o[12]=(a[5]*b07-a[4]*b09-a[6]*b06)*k;o[13]=(a[0]*b09-a[1]*b07+a[2]*b06)*k;o[14]=(a[13]*b01-a[12]*b03-a[14]*b00)*k;o[15]=(a[8]*b03-a[9]*b01+a[10]*b00)*k;return o},
  pt(m,x,y,z){const w=m[3]*x+m[7]*y+m[11]*z+m[15];return[(m[0]*x+m[4]*y+m[8]*z+m[12])/w,(m[1]*x+m[5]*y+m[9]*z+m[13])/w,(m[2]*x+m[6]*y+m[10]*z+m[14])/w,w]}
};
const KEY='hane',Store={get(k,d){try{const v=JSON.parse(localStorage.getItem(k));return v??d}catch(e){return d}},put(k,v){try{localStorage.setItem(k,JSON.stringify(v))}catch(e){}}};
