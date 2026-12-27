"""Extract a lightweight road display and a local place search index from OSM."""
import json, sys, datetime, osmium, math
src,out=sys.argv[1:]
B=(3.25,50.20,4.70,50.72)
def inside(lon,lat): return B[0]<=lon<=B[2] and B[1]<=lat<=B[3]
def coord(loc):return [round(loc.lon,5),round(loc.lat,5)]
class Handler(osmium.SimpleHandler):
    def __init__(self):
        super().__init__();self.roads=[];self.places=[];self.street_keys=set()
    def node(self,n):
        if not n.location.valid():return
        t=n.tags;p=t.get('place');name=t.get('name')
        if p in ('city','town','village','hamlet','suburb') and name and inside(n.location.lon,n.location.lat):
            self.places.append([name,*coord(n.location),p])
    def way(self,w):
        t=w.tags;h=t.get('highway')
        if h not in ('motorway','trunk','primary','secondary','tertiary','motorway_link','trunk_link','primary_link','secondary_link','tertiary_link','residential','unclassified','living_street','service'):return
        a=[coord(n.location) for n in w.nodes if n.location.valid()]
        if len(a)<2 or not any(inside(*p) for p in a): return
        rank=0 if h in ('motorway','trunk') else 1 if h in ('primary','secondary') else 2 if h.startswith(('tertiary','motorway','trunk','primary','secondary')) else 3
        # Lightweight overview: minor roads appear when zoomed in; route stays full resolution.
        if rank<=2 or h in ('residential','unclassified'):
            flat=[v for p in a for v in p]
            self.roads.append([rank,flat])
        name=t.get('name')
        if name and rank>=1:
            mid=a[len(a)//2]
            if inside(*mid):
                key=(name.casefold(),round(mid[0],2),round(mid[1],2))
                if key not in self.street_keys:
                    self.street_keys.add(key);self.places.append([name,*mid,'street'])
handler=Handler();handler.apply_file(src,locations=True,idx='flex_mem')
handler.places.sort(key=lambda p:(p[3]=='street',p[0].casefold()))
data={'name':'Belçika • Mons–Charleroi pilot bölgesi','bounds':B,'date':datetime.date.today().isoformat(),'source':'© OpenStreetMap contributors · ODbL 1.0','roads':handler.roads,'places':handler.places}
with open(out,'w',encoding='utf8') as f:json.dump(data,f,ensure_ascii=False,separators=(',',':'))
assert len(handler.roads)>1000 and len(handler.places)>100
print('roads:',len(handler.roads),'search:',len(handler.places))
