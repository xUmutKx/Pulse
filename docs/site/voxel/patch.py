"""VoxelCraft for the website: its textures and item pictures come ready made from baked/ (bake.mjs draws them once), because browsers that guard against fingerprinting (Brave, Firefox with resistFingerprinting) hand back an empty canvas when a page reads one: black blocks, holes in the ground, empty slots."""
SHIM = r'''/* the ready made pictures (docs/site/voxel/patch.py) */
var VXB={d:/*BAKE*/null,ok(){if(this._ok==null){try{const c=document.createElement("canvas");c.width=c.height=4;const x=c.getContext("2d");x.fillStyle="#123456";x.fillRect(0,0,4,4);const a=x.getImageData(0,0,4,4).data;this._ok=[0,5,15].every(i=>a[i*4]===18&&a[i*4+1]===52&&a[i*4+2]===86&&a[i*4+3]===255)}catch(e){this._ok=false}}return this._ok},
 url(id,three){const h=this._h=this._h||{a:new Set(this.d.flat),b:new Set(this.d.three)};return three&&h.b.has(+id)?"voxel/baked/"+id+".webp":h.a.has(+id)?"voxel/baked/"+id+".png":null},
 avg(t){const a=this.d.avg[t];return a?[a[0],a[1],a[2],255]:[0,0,0,0]},
 pix(img){const m=/baked\/(\d+)\.png/.exec(img.src||""),q=m&&this.d.pix[m[1]];if(!q)return null;const o=new Uint8ClampedArray(1024);for(let i=0;i<256;i++){const j=q[1].charCodeAt(i)-36;if(j<0)continue;const n=parseInt(q[0].substr(j*6,6),16);o[i*4]=n>>16;o[i*4+1]=n>>8&255;o[i*4+2]=n&255;o[i*4+3]=255}return o}};
'''
P = [
 # the atlas: classic and modern, both with their detail already in them
 ('img.src="terrain.png"}', 'img.src="voxel/baked/atlas_classic.png"}'),
 ('i2.src="terrain2.png"', 'i2.src="voxel/baked/atlas_modern.png"'),
 ('if(img)x.drawImage(img,0,0);if(this._t3)x.drawImage(this._t3,0,512);if(this._t2)x.drawImage(this._t2,0,256);', 'if(img)x.drawImage(img,0,0);'),
 ('this.paintX(c);this.texDetail(c);this.atlasCanvas=c;', 'this.atlasCanvas=c;'),
 ('const md=this.texMode();if(md!=="classic"){const d=', 'const md=this.texMode();if(md==="modern"&&this._t2){x.clearRect(0,0,256,768);x.drawImage(this._t2,0,0);if(!first)this.packDone();return}if(md!=="classic"){const d='),
 (' texDetail(c){', ' texDetail(c){if(!VXB.ok())return;'),
 ('ac.getImageData(tl%16*16,(tl>>4)*16,16,16).data;let r=0,g=0', 'VXB.avg(tl);let r=0,g=0'),
 ('ac.getImageData(tl%16*16,(tl>>4)*16,16,16).data;let r=0,g2=0', 'VXB.avg(tl);let r=0,g2=0'),
 # item pictures
 (' icon(id){this._ic=this._ic||{};if(this._ic[id])return this._ic[id];', ' icon(id){this._ic=this._ic||{};if(this._ic[id])return this._ic[id];{const u=VXB.url(id);if(u)return this._ic[id]=u}'),
 ('icon3(id){this._ic3=this._ic3||{};if(this._ic3[id])return this._ic3[id];', 'icon3(id){this._ic3=this._ic3||{};if(this._ic3[id])return this._ic3[id];{const u=VXB.url(id,1);if(u)return this._ic3[id]=u}'),
 ('dropIcons(){', 'dropIcons(){return [0,1,2].map(i=>"voxel/baked/drop"+i+".png");'),
 (' logoImg(){', ' logoImg(){return"voxel/baked/logo-"+(innerHeight>innerWidth?"u":"w")+".png";'),
 ('x.drawImage(img,0,0,N,N);const d=x.getImageData(0,0,N,N).data;', 'x.drawImage(img,0,0,N,N);const d=VXB.pix(img)||x.getImageData(0,0,N,N).data;'),
 # the map is shown as the canvas it is
 ('<img src="\'+c.toDataURL()+\'" style="width:100%;image-rendering:pixelated"></div>\';', '<span class="vxmap"></span></div>\';c.style.cssText="width:100%;display:block;image-rendering:pixelated";p.querySelector(".vxmap").appendChild(c);'),
 ('localStorage.setItem("vxSkin",c.toDataURL())', 'localStorage.setItem("vxSkin",im.height===64?r.result:c.toDataURL())'),
 ('async packLoad(file){', 'async packLoad(file){if(!VXB.ok())throw new Error(tr("this browser blocks reading pictures","bu tarayıcı resim okumayı engelliyor"));'),
]
def patch(code, bake, warn):
    for a, b in P:
        if code.count(a) != 1: warn(f'VoxelCraft: {a[:60]!r} is there {code.count(a)} times, docs/site/voxel/patch.py wants looking at')
        code = code.replace(a, b)
    return SHIM.replace('/*BAKE*/null', bake) + code
