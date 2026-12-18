"""Attach the verified separate ASSETS ZIP to extracted CORE. Never modify existing different assets."""
from pathlib import Path,PurePosixPath
from zipfile import ZipFile
from tempfile import TemporaryDirectory
import hashlib,json,sys,shutil
R=Path(__file__).resolve().parents[1]
if len(sys.argv)!=2:raise SystemExit('Usage: python tools/attach_assets.py PATH_TO_ASSETS.zip')
B=json.loads((R/'content/asset_bundle.json').read_text())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def valid(rel):
 p=PurePosixPath(rel)
 return not p.is_absolute() and '..' not in p.parts and (p.parts[0]=='assets' or p.parts[:2]==('docs','asset_catalog'))
with ZipFile(sys.argv[1]) as z:
 manifest='CHUTZPAH/content/asset_bundle.json'
 assert json.loads(z.read(manifest))==B,'Bundle mismatch; use matching CORE and ASSETS versions'
 members=z.namelist()
 assert len(members)==len(set(members)),'Duplicate entries'
 # Stage verified files before modifying project. Never extract unspecified archive entries.
 with TemporaryDirectory() as tmp:
  cache=Path(tmp)
  for item in B['files']:
   rel=item['path'];assert valid(rel),rel
   name='CHUTZPAH/'+rel;assert name in members,name
   info=z.getinfo(name);assert info.file_size==item['bytes'],name
   target=R/rel;assert target.resolve().is_relative_to(R.resolve()),target
   if target.exists():
    assert target.is_file() and sha(target)==item['sha256'],f'Existing file differs: {rel}. Stop; preserve newer assets.'
   data=z.read(name);assert hashlib.sha256(data).hexdigest()==item['sha256'],rel
   staged=cache/rel;staged.parent.mkdir(parents=True,exist_ok=True);staged.write_bytes(data)
  for item in B['files']:
   rel=item['path'];dst=R/rel
   if not dst.exists():
    dst.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(cache/rel,dst)
print('PASS: attached',B['bundle_id'],len(B['files']),'verified files')
