"""Read-only package and branching validation. Python 3; Pillow optional for image checks. --core-only skips actual binaries."""
from pathlib import Path
from collections import Counter,deque
import json,hashlib,sys
CORE_ONLY="--core-only" in sys.argv
R=Path(__file__).resolve().parents[1]
def j(n):return json.loads((R/'content'/n).read_text())
for p in (R/'content').rglob('*.json'):json.loads(p.read_text())
actors={x['id'] for x in j('characters.json')}
l=j('sprite_lookup.json');s=j('scene_direction.json');g=j('backgrounds.json');a=j('assets.json')
bg={b['id'] for b in g};paths={x['path'] for x in a}
assert len(paths)==len(a)
if not CORE_ONLY:
 assert paths=={str(p.relative_to(R)) for p in (R/'assets/sprites').rglob('*') if p.is_file() and p.suffix.lower() in ('.png','.webp')}
bundle=j('asset_bundle.json'); indexed={x['path']:x for x in bundle['files']}
assert len(indexed)==len(bundle['files'])
assert paths<=set(indexed)
for f in bundle['files']:
 if CORE_ONLY:continue
 p=R/f['path'];assert p.is_file() and p.stat().st_size==f['bytes'],p
 assert hashlib.sha256(p.read_bytes()).hexdigest()==f['sha256'],p
try:from PIL import Image
except ImportError:Image=None
for x in a:
 p=R/x['path'];assert indexed[x['path']]['sha256']==x['sha256'],p
 if CORE_ONLY:continue
 assert hashlib.sha256(p.read_bytes()).hexdigest()==x['sha256'],p
 if Image:
  with Image.open(p) as im:
   assert list(im.size)==x['size'],p
   alpha=im.convert('RGBA').getchannel('A')
   assert list(alpha.getbbox())==x['alpha_bbox'],p
   assert hashlib.sha256(alpha.tobytes()).hexdigest()==x['alpha_sha256'],p
assert set(l['characters'])==actors==set(s['character_profiles'])
exact=fallback=missing=0
for k,v in l['characters'].items():
 assert set(v['states'])==set(l['emotions'])
 for e,z in v['states'].items():
  if k=='terminal':assert z['path'] is None;missing+=1;continue
  assert z['path'] in paths and z['path'].startswith('assets/sprites/'+k+'/')
  assert Path(z['path']).stem==z['actual_emotion']
  if z['exact']:assert e==z['actual_emotion'];exact+=1
  else:fallback+=1
assert exact==len(paths)
for x in g:
 assert x['path'] in indexed
 if CORE_ONLY:continue
 assert (R/x['path']).is_file()
 if Image:
  with Image.open(R/x['path']) as im:assert list(im.size)==x['size']
c=j('campaign.json');b=j('bonus_missions.json');x=j('expansion_missions.json')
ids=[m['id'] for m in c['missions']]+[m['alternate']['id'] for m in c['missions']]+[h['boss']['id'] for h in c['chapters']]+[m['id'] for m in b+x]
idx=j('dialogue_index.json')['missions']
assert len(ids)==len(set(ids))==len(idx)==153
assert set(ids)=={m['id'] for m in idx}==set(s['missions'])
cover=set(); totals=Counter(); lengths={}
for ix in idx:
 d=json.loads((R/ix['path']).read_text());id=d['id'];ns=d['nodes'];entry=d['entry']
 assert id==ix['id'] and entry in ns
 assert set(d['character_ids'])<=actors
 assert d['scene']==s['missions'][id]
 assert set(d['scene']['cast'])==set(d['character_ids'])
 cover.update(d['character_ids'])
 facts={f['id'] for f in d['hidden_facts']+d['visible_facts']}
 assert len(facts)==len(d['hidden_facts'])+len(d['visible_facts'])
 assert set(d['unlock_conditions']['all_of'])<=set(ids)
 seen_c=set(); ending_nodes=set(); edges={}
 for node_id,n in ns.items():
  assert n['character'] in d['character_ids'],(id,node_id)
  assert n['emotion'] in l['emotions']
  assert n['direction']['background'] in bg and n['direction']['asset_ref']=={'character':n['character'],'emotion':n['emotion']}
  assert isinstance(n['line'],str) and n['line'].strip()
  assert set(n.get('evidence',[]))<=facts
  if 'ending' in n:
   assert not n['choices'] and 'report' in n
   ending_nodes.add(node_id)
  assert n['choices'] or n.get('auto_next_by_score') or 'ending' in n
  edges[node_id]=[]
  for c in n['choices']:
   assert c['id'] not in seen_c,(id,c['id'])
   seen_c.add(c['id']);assert c['text'].strip()
   assert c['next'] in ns and set(c['revealed_fact_ids'])<=facts
   assert isinstance(c['points'],int) and 0<=c['points']<=2
   assert set(c['criterion_delta'])<=set(d['scoring']['weights'])
   edges[node_id].append(c['next'])
  for cond in n.get('auto_next_by_score',[]):
   assert cond['next'] in ns;edges[node_id].append(cond['next'])
 assert len(ending_nodes)>=3
 # Acyclic graph and node coverage (static).
 visited=set();visiting=set()
 def dfs(k):
  assert k not in visiting,(id,'cycle',k)
  if k in visited:return
  visiting.add(k)
  for z in edges[k]:dfs(z)
  visiting.remove(k);visited.add(k)
 dfs(entry)
 assert visited==set(ns),(id,set(ns)-visited)
 # Exhaustive state traversal merging identical (node, score, count).
 todo=deque([(entry,0,0)]);seen=set();ends=set();end_counts=set()
 maxp=d['scoring']['max_points']
 while todo:
  k,pt,turn=todo.popleft()
  if (k,pt,turn) in seen:continue
  seen.add((k,pt,turn));n=ns[k]
  assert pt<=maxp and turn<=d['max_decisions'],(id,k,pt,turn)
  if 'ending'in n:ends.add(k);end_counts.add(turn);continue
  if 'auto_next_by_score'in n:
   nxt=next(x['next'] for x in n['auto_next_by_score'] if pt/maxp>=x['min_ratio'])
   todo.append((nxt,pt,turn));continue
  for c in n['choices']:todo.append((c['next'],pt+c['points'],turn+int(c['decision'])))
 assert ends==ending_nodes,(id,ends,ending_nodes)
 if d['type']=='boss':assert end_counts=={d['boss_phase_count']}
 lengths[id]=(min(end_counts),max(end_counts))
 totals.update(missions=1,nodes=len(ns),choices=len(seen_c),ends=len(ends),score_states=len(seen))
 assert ix['node_count']==len(ns) and ix['ending_count']==len(ends)
assert cover==actors
assert {k:set(v['missions']) for k,v in j('character_mission_index.json').items()}=={a:{ix['id'] for ix in idx if a in ix['character_ids']} for a in actors}
print('CORE-ONLY: binary validation skipped' if CORE_ONLY else 'FULL: visual files/hash verified')
print('PASS: asset metadata',len(paths),'exact',exact,'fallback',fallback,'terminal states without art',missing,'characters',len(actors),'backgrounds',len(bg),'Pillow',bool(Image))
print('PASS: dialogue',dict(totals))
print('Decision ranges: normal',min(v[0] for k,v in lengths.items() if not k.startswith('B')),max(v[1] for k,v in lengths.items() if not k.startswith('B')),'boss',[(k,v[0]) for k,v in lengths.items() if k.startswith('B')])
print('Android and visuals NOT tested.')
