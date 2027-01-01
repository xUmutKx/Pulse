const {createCanvas}=require('/home/claude/t/node_modules/@napi-rs/canvas');const fs=require('fs');
global.document={createElement:k=>createCanvas(10,10)};Object.defineProperty(global,'navigator',{value:{language:process.env.L||'en-GB'},configurable:true});
const vm=require('vm');global.require=require;global.load=l=>l.forEach(f=>vm.runInThisContext(fs.readFileSync(f[0]==='/'?f:'/home/claude/pulse/extras/src/arcade/sayim/'+f,'utf8'),{filename:f}));
global.out=(c,f,jpg)=>fs.writeFileSync(f,c.toBuffer(jpg?'image/jpeg':'image/png',jpg?82:undefined));global.createCanvas=createCanvas;
