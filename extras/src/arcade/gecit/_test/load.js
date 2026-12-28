// loads the parts without a page into one scope
const fs=require('fs'),path=require('path'),vm=require('vm');
module.exports=(files,lang='en')=>{const st={},ctx={navigator:{language:lang},localStorage:{getItem:k=>k in st?st[k]:null,setItem:(k,v)=>{st[k]=String(v)}},console,btoa:s=>Buffer.from(s,'binary').toString('base64'),atob:s=>Buffer.from(s,'base64').toString('binary'),unescape,escape,performance:{now:()=>Date.now()}};ctx.globalThis=ctx;vm.createContext(ctx);
 const src=files.map(f=>fs.readFileSync(path.join(__dirname,'..',f),'utf8')).join('\n;');
 vm.runInContext(src,ctx);return{st,run:s=>vm.runInContext(s,ctx),ctx}};
