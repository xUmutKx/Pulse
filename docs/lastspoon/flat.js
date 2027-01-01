/* Last Spoon, drawn flat: three arrows painted on the cloth show which way it goes round. */
{const F=Flat;
F.P.ring={y:-.2,live(x,c){for(let q=0;q<3;q++){const a=q*TAU/3,b=a+TAU/3-.62;x.beginPath();x.arc(0,0,4.17,a,b);x.lineWidth=.56;x.lineCap='round';x.strokeStyle='rgba(33,18,11,.8)';x.stroke();x.lineWidth=.38;x.strokeStyle=F.css(c);x.stroke();x.save();x.rotate(b);F.po(x,[[3.5,-.02],[4.84,-.02],[4.2,.86]]);F.fs(x,F.css(c),.1);x.restore()}}}}
