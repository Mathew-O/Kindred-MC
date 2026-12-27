import csv
K=['herds','plan','pearl','cube','magma','stair','fall','water']
def sel(D,f):
    o=[]
    for r in csv.DictReader(open(f'{D}/{f}.csv')):
        if r['nether']: continue
        m=[k for k in K if r[k]]
        mob='slain' in r['death'] or 'shot' in r['death'] or 'blown' in r['death']
        if not m or (mob and set(m)<= {'plan','water'}): o.append((r,m))
    return o
