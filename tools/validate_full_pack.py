"""Read-only full asset & schema consistency validation (not Android/runtime testing)."""
from pathlib import Path
import hashlib,json,collections
R=Path(__file__).resolve().parents[1]
def j(p):return json.loads((R/p).read_text())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
summary=j('content/full_pack_summary.json')
reg=j('content/full_character_registry.json')['characters']
assert len(reg)==summary['actors_total']
paths=set(); count=collections.Counter(); missing=0;complete=0
for id, v in reg.items():
 assert id==v['id']
 frames=v['exact_frames']; needed=set(v['requested_emotions'])
 assert len(needed)==12
 assert set(frames)<=needed
 assert needed-set(frames)==set(v['missing'])
 missing+=len(v['missing']);complete+=not v['missing'];count[v['group']]+=len(frames)
 for k,m in frames.items():
  path=m['path'];assert path not in paths;paths.add(path)
  p=R/path;assert p.is_file() and sha(p)==m['sha256'],path
 for e,f in v['fallback'].items():
  assert e not in frames and e in needed and (R/f['path']).is_file()
assert len(paths)==summary['actual_emotion_frames']
assert missing==summary['missing_frames'] and complete==summary['actual_complete_12_state_sets']
assert dict(count)=={'classic':181,'city':210,'social':372}
assert sum(bool(c['exact_frames']) for c in reg.values())==77
# Recoveries actual, lossless cropped, indexed as specific distinct slots.
recovered=j('content/recovered_emotions.json')['frames']
assert len(recovered)==108
for f in recovered:assert reg[f['actor_id']]['exact_frames'][f['emotion']]['path']==f['path']
# Base backgrounds
bg=j('content/backgrounds.json')
assert len(bg)==10
for b in bg:assert (R/b['path']).is_file()
# UI, fonts, social refs
ui=j('design/ui_pack/manifest.json')
assert len(ui['assets'])==172
for u in ui['assets']:assert (R/u['path']).is_file()
fonts=j('design/ui_pack/font_manifest.json')['fonts']
assert len(fonts)==10
for f in fonts:assert (R/f['ttf']).is_file() and (R/f['woff2']).is_file()
for name,p in j('content/social/11_ui_asset_bindings.json')['bindings'].items():assert (R/p).is_file(),p
for c in j('content/social/01_cast_registry.json')['cast']:
 for e,p in c['assets'].items():assert (R/'assets/characters/social'/p).is_file()
# Mission index and new graph integrity
mi=j('content/full_mission_index.json')['entries']
assert len(mi)==229 and len({x['id'] for x in mi})==229
assert sum(x['status']=='scripted_static_validated' for x in mi)==166
for m in mi:
 if m.get('graph_path'):assert (R/m['graph_path']).is_file()
graphs=j('content/social/04_dialogue_graphs.json')['graphs']
assert len(graphs)==13
nl=0
for g in graphs:
 cs=set(g['cast']);assert cs<=set(reg)
 ns=g['nodes'];nl+=len(ns);seen=set();queue=[g['entry']]
 while queue:
  k=queue.pop()
  if k in seen:continue
  seen.add(k);n=ns[k]
  if 'next' in n:queue.append(n['next'])
  for ch in n.get('choices',[]):queue.append(ch['next'])
  for b in n.get('beats',[]):
   assert b['speaker'] is None or b['speaker'] in cs
   for a,s in b['actor_updates'].items():assert a in cs and s['emotion'] in reg[a]['exact_frames']
 assert seen==set(ns)
assert nl==130
print('PASS: 763 actual hashed frame files; 78 characters; 61 twelve-state sets; 173 missing accurately declared')
print('PASS: 229 entries; 166 scripted, 63 concepts; 13 social graphs/130 nodes; all reached')
print('PASS: 172 UI assets, 10 TTF/WOFF2 families, 10 original backgrounds, all referenced paths present')
print('NOT RUN: Android build/runtime, visual approval of every frame and placeholder, new location art generation')
