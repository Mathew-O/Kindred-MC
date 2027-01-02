import re
S='/tmp/claude-0/s/972100221791/scratchpad/'
for f,x,z,a,b in (('cave968.log',-1245209,14671480,'19:19:15','19:19:26'),('ci961-158656962087.log',1255163,-9566900,'14:27:20','14:27:33')):
    print(f); seen=set()
    for l in open(S+f,errors='replace'):
        m=re.search(r'\[(\d\d:\d\d:\d\d)\].*Fixture placement: (\S+?): plot (-?\d+), (-?\d+), (-?\d+) to',l)
        if m and a<=m[1] and abs(int(m[3])-x)<40 and abs(int(m[5])-z)<40: print(' ',m[1],m[2],int(m[3])-x,int(m[5])-z)
        m=re.search(r'\[(\d\d:\d\d:\d\d)\].*?at \(?(-?\d+)\.?\d*, (-?\d+)\.?\d*, (-?\d+)',l)
        if m and a<=m[1]<=b and abs(int(m[2])-x)<34 and abs(int(m[4])-z)<34 and 'Caver' not in l:
            k=re.sub(r'[-\d.]+','#',l[60:150])
            if k not in seen: seen.add(k); print('   ',m[1],l.strip()[60:230])
