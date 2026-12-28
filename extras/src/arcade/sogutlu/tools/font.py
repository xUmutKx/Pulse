# Draws the game's own pixel font (Sogut) from the bitmaps below and writes sogut.woff2
import sys,os
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
G={}
def g(ch,s,desc=0): G[ch]=(s.split('/'),desc)
# rows top to bottom; the last row sits on the baseline, "desc" rows go under it
g('A','.XXX./X...X/X...X/XXXXX/X...X/X...X/X...X');g('B','XXXX./X...X/X...X/XXXX./X...X/X...X/XXXX.')
g('C','.XXX./X...X/X..../X..../X..../X...X/.XXX.');g('D','XXXX./X...X/X...X/X...X/X...X/X...X/XXXX.')
g('E','XXXX/X.../X.../XXX./X.../X.../XXXX');g('F','XXXX/X.../X.../XXX./X.../X.../X...')
g('G','.XXX./X...X/X..../X.XXX/X...X/X...X/.XXX.');g('H','X...X/X...X/X...X/XXXXX/X...X/X...X/X...X')
g('I','X/X/X/X/X/X/X');g('J','..XX/...X/...X/...X/...X/X..X/.XX.');g('K','X..X/X..X/X.X./XX../X.X./X..X/X..X')
g('L','X.../X.../X.../X.../X.../X.../XXXX');g('M','X...X/XX.XX/X.X.X/X.X.X/X...X/X...X/X...X')
g('N','X...X/XX..X/XX..X/X.X.X/X..XX/X..XX/X...X');g('O','.XXX./X...X/X...X/X...X/X...X/X...X/.XXX.')
g('P','XXXX./X...X/X...X/XXXX./X..../X..../X....');g('Q','.XXX./X...X/X...X/X...X/X.X.X/X..X./.XX.X')
g('R','XXXX./X...X/X...X/XXXX./X.X../X..X./X...X');g('S','.XXX./X...X/X..../.XXX./....X/X...X/.XXX.')
g('T','XXXXX/..X../..X../..X../..X../..X../..X..');g('U','X...X/X...X/X...X/X...X/X...X/X...X/.XXX.')
g('V','X...X/X...X/X...X/X...X/.X.X./.X.X./..X..');g('W','X...X/X...X/X...X/X.X.X/X.X.X/XX.XX/X...X')
g('X','X...X/X...X/.X.X./..X../.X.X./X...X/X...X');g('Y','X...X/X...X/.X.X./..X../..X../..X../..X..')
g('Z','XXXXX/....X/...X./..X../.X.../X..../XXXXX')
g('a','.XXX/X..X/X..X/X..X/.XXX');g('b','X.../X.../XXX./X..X/X..X/X..X/XXX.');g('c','.XX/X../X../X../.XX')
g('d','...X/...X/.XXX/X..X/X..X/X..X/.XXX');g('e','.XX./X..X/XXXX/X.../.XXX');g('f','.XX/X../XXX/X../X../X../X..')
g('g','.XXX/X..X/X..X/X..X/.XXX/...X/.XX.',2);g('h','X.../X.../XXX./X..X/X..X/X..X/X..X')
g('ı','X/X/X/X/X');g('i','X/./X/X/X/X/X');g('j','.X/../.X/.X/.X/.X/.X/.X/X.',2);g('k','X.../X.../X..X/X.X./XX../X.X./X..X')
g('l','X./X./X./X./X./X./.X');g('m','XXXX./X.X.X/X.X.X/X.X.X/X.X.X');g('n','XXX./X..X/X..X/X..X/X..X')
g('o','.XX./X..X/X..X/X..X/.XX.');g('p','XXX./X..X/X..X/X..X/XXX./X.../X...',2);g('q','.XXX/X..X/X..X/X..X/.XXX/...X/...X',2)
g('r','X.X/XX./X../X../X..');g('s','.XXX/X.../.XX./...X/XXX.');g('t','.X./.X./XXX/.X./.X./.X./..X')
g('u','X..X/X..X/X..X/X..X/.XXX');g('v','X...X/X...X/.X.X./.X.X./..X..');g('w','X...X/X...X/X.X.X/X.X.X/.X.X.')
g('x','X..X/X..X/.XX./X..X/X..X');g('y','X..X/X..X/X..X/X..X/.XXX/...X/.XX.',2);g('z','XXXX/..X./.X../X.../XXXX')
for c,s in zip('0123456789',['.XX./X..X/X..X/X..X/X..X/X..X/.XX.','.X/XX/.X/.X/.X/.X/.X','.XX./X..X/...X/..X./.X../X.../XXXX','XXX./...X/...X/.XX./...X/...X/XXX.',
 '..X./.XX./X.X./X.X./XXXX/..X./..X.','XXXX/X.../XXX./...X/...X/X..X/.XX.','.XX./X.../X.../XXX./X..X/X..X/.XX.','XXXX/...X/..X./..X./.X../.X../.X..','.XX./X..X/X..X/.XX./X..X/X..X/.XX.','.XX./X..X/X..X/.XXX/...X/...X/.XX.']): g(c,s)
g('.','X');g(',','.X/.X/X.',2);g(':','X/././X');g(';','.X/../../.X/X.',1);g('!','X/X/X/X/X/./X');g('?','XXX./...X/...X/.XX./.X../..../.X..')
g("'",'X/X/././././.');g('’','.X/.X/X./../../../..');g('‘','.X/X./X./../../../..');g('"','X.X/X.X/.../.../.../.../...');g('“','.X.X/X.X./X.X./..../..../..../....');g('”','.X.X/.X.X/X.X./..../..../..../....')
g('-','XXX/.../...');g('–','XXXX/..../....');g('(','.X/X./X./X./X./X./.X');g(')','X./.X/.X/.X/.X/.X/X.');g('/','...X/...X/..X./..X./.X../.X../X...')
g('+','..X../..X../XXXXX/..X../..X../.....');g('%','XX..X/XX.X./...X./..X../.X.../.X.XX/X..XX');g('&','.XX../X..X./X..X./.XX../X..XX/X..X./.XX.X');g('=','XXXX/..../XXXX/....')
g('×','X...X/.X.X./..X../.X.X./X...X');g('…','X.X.X');g('*','X.X/.X./X.X/.../...');g('#','.X.X./XXXXX/.X.X./.X.X./XXXXX/.X.X.');g('°','.X./X.X/.X./.../.../.../...')
g('→','..X../...X./XXXXX/...X./..X..');g('♥','.X.X./XXXXX/XXXXX/.XXX./..X..');g('★','..X../..X../XXXXX/.XXX./XX.XX');g('·','X/././.')
g('<','..X/.X./X../.X./..X');g('>','X../.X./..X/.X./X..')
g('—','XXXXXX/....../......');g('●','.XX./XXXX/XXXX/.XX./....');g('✓','.....X/....X./X..X../.XX.../..X...');g('✕','X...X/.X.X./..X../.X.X./X...X');g('▼','XXXXX/.XXX./..X../.....');g('_','XXXX',1)
g('₺','.X.../.XXX./XX.../.XXX./XX..X/.X..X/..XX.');g('[','XX/X./X./X./X./X./XX');g(']','XX/.X/.X/.X/.X/.X/XX')
for c,q in zip('⚀⚁⚂⚃⚄⚅',[[(3,3)],[(1,1),(5,5)],[(1,1),(3,3),(5,5)],[(1,1),(5,1),(1,5),(5,5)],[(1,1),(5,1),(3,3),(1,5),(5,5)],[(1,1),(5,1),(1,3),(5,3),(1,5),(5,5)]]):
    r=[['X']*7 for _ in range(7)]
    for i in range(1,6):
        for j in range(1,6): r[j][i]='.'
    for i,j in q: r[j][i]='X'
    g(c,'/'.join(''.join(x) for x in r))
acc={'dd':'X.X','cc':'X..X/.XX.','d1':'X','cx':'.X./X.X'}
def add(ch,base,a,gap=1):
    r,d=G[base];w=max(map(len,r));m=acc[a].split('/');aw=len(m[0]);W=max(w,aw)
    if a=='dd' and w>=5: m=['.X.X.'];aw=5
    if a=='dd' and w==4: m=['X..X'];aw=4
    if a=='cc' and w>=5: m=['X...X','.XXX.'];aw=5
    o=(W-aw)//2
    top=[('.'*o+x).ljust(W,'.') for x in m]+['.'*W]*gap
    G[ch]=(top+[x.ljust(W,'.') for x in r],d)
def ced(ch,base):
    r,d=G[base];w=max(map(len,r));c=(w-1)//2
    G[ch]=([x.ljust(w,'.') for x in r]+[('.'*(c+1)+'X').ljust(w,'.')[:w],('.'*c+'X').ljust(w,'.')],2)
for u,b in(('Ö','O'),('Ü','U')):add(u,b,'dd')
for u,b in(('ö','o'),('ü','u')):add(u,b,'dd')
add('Ğ','G','cc');add('ğ','g','cc');add('İ','I','d1');add('â','a','cx');add('î','ı','cx');add('û','u','cx');add('Â','A','cx');add('é','e','d1')
for u,b in(('Ç','C'),('Ş','S'),('ç','c'),('ş','s')):ced(u,b)
U=100
names=['.notdef','space'];cmap={32:'space',160:'space'};gl={};met={}
def draw(rows,desc):
    p=TTGlyphPen(None);h=len(rows)
    for y,r in enumerate(rows):
        yy=(h-1-y-desc)*U;x=0
        while x<len(r):
            if r[x]=='X':
                x2=x
                while x2<len(r) and r[x2]=='X':x2+=1
                p.moveTo((x*U,yy));p.lineTo((x*U,yy+U));p.lineTo((x2*U,yy+U));p.lineTo((x2*U,yy));p.closePath();x=x2
            else:x+=1
    return p.glyph()
gl['.notdef']=draw(['XXX','X.X','X.X','XXX'],0);met['.notdef']=(400,0);gl['space']=draw(['.'],0);met['space']=(300,0)
for ch,(r,d) in G.items():
    n='u%04X'%ord(ch);names.append(n);cmap[ord(ch)]=n;w=max(map(len,r));gl[n]=draw(r,d);met[n]=((w+1)*U,0)
fb=FontBuilder(1000,isTTF=True);fb.setupGlyphOrder(names);fb.setupCharacterMap(cmap);fb.setupGlyf(gl)
fb.setupHorizontalMetrics({k:(met[k][0],fb.font['glyf'][k].xMin if fb.font['glyf'][k].numberOfContours else 0) for k in names})
fb.setupHorizontalHeader(ascent=1000,descent=-300);fb.setupNameTable({'familyName':'Sogut','styleName':'Regular'})
fb.setupOS2(sTypoAscender=1000,sTypoDescender=-300,usWinAscent=1000,usWinDescent=300);fb.setupPost()
fb.font.flavor='woff2';o=os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),'sogut.woff2');fb.save(o);print(len(names),os.path.getsize(o))
