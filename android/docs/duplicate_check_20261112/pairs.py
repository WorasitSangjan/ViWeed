import json, numpy as np, collections
L=[json.loads(l) for l in open('scan_20261014_231522_tracking.jsonl')]
F={f['frame']:f for f in L}
tracks=collections.defaultdict(list)
for f in L:
    for d in f['detections']: tracks[d['id']].append((f['frame'],d))
# per-frame camera shift (frame-1 -> frame) from ids detected/predicted in both
def positions(f):
    p={m['id']:(m['x'],m['y']) for m in F[f]['motion']}
    p.update({d['id']:(d['x'],d['y']) for d in F[f]['detections']})
    return p
shift={}
for f in sorted(F)[1:]:
    a,b=positions(f-1),positions(f); c=set(a)&set(b)
    shift[f]=np.median([np.subtract(b[i],a[i]) for i in c],axis=0) if c else None
fill=np.median([s for s in shift.values() if s is not None],axis=0)
for f in shift:
    if shift[f] is None: shift[f]=fill
def predict(aid,f):
    m={x['id']:x for x in F[f]['motion']}
    if aid in m: return np.array([m[aid]['x'],m[aid]['y']]),'tracker'
    last=[(fr,d) for fr,d in tracks[aid] if fr<f][-1]
    p=np.array([last[1]['x'],last[1]['y']],float)
    for g in range(last[0]+1,f+1): p=p+shift[g]
    return p,'extrapolated'
area=json.load(open('/Users/ws/Desktop/Paper_Weed/mobile/android_app/docs/area_selection_replay_20261017.json'))
oldA={t['trackId']:t['oldAreaM2'] for t in area['tracks']}
pairs=[]
for bid,obs in tracks.items():
    f0,b=obs[0]
    bc=np.array([b['x'],b['y']]); scale=max(min(b['width'],b['height']),60)
    best=None
    for aid,aobs in tracks.items():
        if aid==bid or aobs[0][0]>=f0: continue
        lastf=max(fr for fr,_ in aobs if fr<f0) if any(fr<f0 for fr,_ in aobs) else None
        if lastf is None or f0-lastf>5: continue
        if any(fr==f0 for fr,_ in aobs):  # both detected in same frame: compare boxes directly
            ad=[d for fr,d in aobs if fr==f0][0]; p=np.array([ad['x'],ad['y']]); how='same frame'
        else:
            p,how=predict(aid,f0)
        dist=np.linalg.norm(bc-p)/scale
        if best is None or dist<best[0]: best=(dist,aid,how,f0-lastf)
    if best and best[0]<0.8:
        aid=best[1]; a_last=[d for fr,d in tracks[aid] if fr<f0][-1]
        size_ratio=(b['width']*b['height'])/(a_last['width']*a_last['height'])
        pairs.append(dict(earlier=aid,later=bid,frame=f0,gap=best[3],dist=round(best[0],2),how=best[2],
            same_class=a_last['class']==b['class'],size_ratio=round(size_ratio,2),
            area_earlier=oldA.get(aid),area_later=oldA.get(bid)))
pairs.sort(key=lambda p:p['dist'])
json.dump(pairs,open('pairs.json','w'),indent=1)
print('candidate pairs',len(pairs))
for p in pairs: print(p)
tot=sum(oldA.values()); print('saved total',round(tot,4))
later_area=sum((p['area_later'] or 0) for p in pairs)
print('area of later IDs in pairs',round(later_area,4), f'({later_area/tot*100:.0f}% of total)')
