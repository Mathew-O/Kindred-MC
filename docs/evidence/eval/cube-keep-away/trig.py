import pickle,math,json
M=pickle.load(open('meet2.pkl','rb'))
W=[('c20','101','Echo',239235),('c20','505','Sol',135271),('c20','606','Sol',131766),('c21','20261030','Kindred',221089),('c21','20261030','Echo',221233),('c21','303','Echo',122280),('c21','404','Sol',48098),('c21','404','Kindred',219646),('c21','404','Echo',92262)]
OUT={}
for b,s,p,T in W:
    m=next(m for m in M if (m['b'],m['s'],m['p'])==(b,s,p) and m['death'] and m['death'][0]==T)
    if m['act']: t0=m['act'][0]
    else: t0=next(x[0] for x in m['g'] if x[0]>T-1110 and 3.5<x[1]<=8)
    if s=='404' and p=='Echo': t0=T-93
    pos=[q for q in m['P'] if q[0]<=t0+15][-1]; nx=[q for q in m['P'] if q[0]>t0][:1]
    OUT[b,s,p,T]=(t0,pos[1:4],[(q[0],q[1:4]) for q in m['P']])
    print(b,s,p,T,'t0',t0-T,'pos',pos[0]-t0,pos[1:5],'next',nx and (nx[0][0]-t0,nx[0][1:4]),'trail pts',len(m['P']))
pickle.dump(OUT,open('trig.pkl','wb'))
