#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
cd "$WORK"
python - <<'PYCONFIG'
import json, os
from valhalla.config import get_config
os.makedirs('tiles',exist_ok=True)
from pathlib import Path
placeholder=Path('valhalla_tiles.tar')
placeholder.touch()
d=get_config(tile_dir=os.path.abspath('tiles'),tile_extract=str(placeholder.resolve()))
placeholder.unlink()
d['mjolnir']['concurrency']=2
for k in ('tile_url','traffic_extract','transit_dir','admin','timezone'):
    d['mjolnir'].pop(k,None)
json.dump(d,open('config.json','w'))
PYCONFIG
# Pilot rectangle for western Wallonia; no personal locations are used.
# Download a public regional extract just once, then clip to the pilot area.
if [ ! -s "$ROOT/pilot-source.osm.pbf" ]; then
  curl --fail --location --retry 3 --silent --show-error https://download.geofabrik.de/europe/belgium-latest.osm.pbf -o belgium.osm.pbf
  osmium extract -b 3.25,50.20,4.70,50.72 -s complete_ways belgium.osm.pbf -o "$ROOT/pilot-source.osm.pbf" --overwrite
  rm belgium.osm.pbf
fi
cp "$ROOT/pilot-source.osm.pbf" pilot.osm.pbf
python -m valhalla valhalla_build_tiles -c config.json pilot.osm.pbf
curl --fail --location --retry 3 --silent --show-error https://raw.githubusercontent.com/valhalla/valhalla/3.9.3/scripts/valhalla_build_extract -o build_extract.py
python build_extract.py -c config.json
test -s valhalla_tiles.tar
# Validate actual routes and Turkish maneuver generation before packaging.
python - <<'PY'
import json
from valhalla import Actor
a=Actor('config.json')
for mode in ('auto','truck'):
    q={'locations':[{'lat':50.4542,'lon':3.9523},{'lat':50.4114,'lon':4.4446}],'costing':mode,'language':'tr-TR','units':'kilometers'}
    if mode=='truck': q['costing_options']={'truck':{'height':4,'width':2.55,'length':16.5,'weight':40,'axle_load':8,'axle_count':5,'hazmat':False}}
    r=a.route(q)
    if isinstance(r,str): r=json.loads(r)
    assert r['trip']['status']==0 and r['trip']['summary']['length']>10 and r['trip']['legs'][0]['shape']
    print(mode, r['trip']['summary'])
PY
ASSETS="$ROOT/app/src/main/assets"
mkdir -p "$ASSETS/pilot"
python "$ROOT/tools/pack_map.py" pilot.osm.pbf "$ASSETS/pilot/map.json"
cp valhalla_tiles.tar "$ASSETS/pilot/valhalla_tiles.tar"
cp config.json "$ASSETS/pilot/config.json"
mkdir -p "$ROOT/osm-source"
cp pilot.osm.pbf "$ROOT/osm-source/"
cp "$ASSETS/pilot/map.json" "$ROOT/osm-source/"
cp valhalla_tiles.tar "$ROOT/osm-source/"
printf '%s\n' 'OpenStreetMap contributors — ODbL 1.0, https://www.openstreetmap.org/copyright' 'Source: Geofabrik Belgium extract; pilot bounds 3.25,50.20,4.70,50.72. Build: tools/build_pilot.sh and tools/pack_map.py.' > "$ROOT/osm-source/LICENSE.txt"
ls -lh "$ASSETS/pilot"
