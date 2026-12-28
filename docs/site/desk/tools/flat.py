"""The flat pictures of the Windows 10 look, from the sheet of Windows 11: every shaded part of a picture becomes one even colour."""
import sys,numpy as np
from PIL import Image
from scipy import ndimage as N
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components
im=Image.open(sys.argv[1]).convert('RGBA');C=96;K=C*3;o=Image.new('RGBA',im.size,(0,0,0,0))
for y in range(0,im.height,C):
    for x in range(0,im.width,C):
        c=im.crop((x,y,x+C,y+C)).resize((K,K),Image.BICUBIC);a=np.array(c);al=a[...,3]
        if al.max()<9:continue
        p=N.median_filter(a[...,:3],size=(3,3,1)).astype(int);p[al<100]=-99;ix=np.arange(K*K).reshape(K,K);E=[]
        for A,B,i,j in ((p[1:],p[:-1],ix[1:],ix[:-1]),(p[:,1:],p[:,:-1],ix[:,1:],ix[:,:-1])):
            m=np.abs(A-B).max(-1)<5;E.append((i[m],j[m]))
        i=np.concatenate([e[0] for e in E]);j=np.concatenate([e[1] for e in E])
        lab=connected_components(coo_matrix((np.ones(len(i)),(i,j)),(K*K,K*K)))[1].reshape(K,K)
        n=np.bincount(lab.ravel());big=(n[lab]>120)&(al>=100)
        if not big.any():o.paste(im.crop((x,y,x+C,y+C)),(x,y));continue
        g=N.distance_transform_edt(~big,return_distances=False,return_indices=True);lab=lab[g[0],g[1]]
        s=np.stack([np.bincount(lab[big],p[...,k][big],minlength=len(n)) for k in range(3)],-1);w=np.bincount(lab[big],minlength=len(n));mean=s/np.maximum(w,1)[:,None]
        r=np.dstack([mean[lab],al]).clip(0,255).astype('uint8');o.paste(Image.fromarray(r).resize((C,C),Image.LANCZOS),(x,y))
o.save(sys.argv[2],quality=92,method=6)
