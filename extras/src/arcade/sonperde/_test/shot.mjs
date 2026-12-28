/* node shot.mjs <url path> <out.png> [w h]  : one picture of a test page */
import{createRequire}from'module';const require=createRequire('/tmp/chr/');const{chromium}=require('playwright-core');
const[,,u,o,w=1500,h=1150]=process.argv;const b=await chromium.launch({executablePath:'/tmp/chromium',args:['--no-sandbox','--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist','--headless=shell']});
const p=await b.newPage({viewport:{width:+w,height:+h},locale:'tr-TR'});p.on('console',m=>console.log(m.text()));p.on('pageerror',e=>console.log('ERR',e.message,(e.stack||'').split('\n')[1]));await p.goto('http://localhost:8765/'+u);await p.waitForTimeout(700);await p.screenshot({path:o});console.log(await p.title());await b.close();
