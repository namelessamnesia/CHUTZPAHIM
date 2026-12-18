# LEGACY — архив старого процесса; не запускается и не используется при сборке.
raise SystemExit("Sprites already prepared. Use tools/validate_package.py; do not recrop.")

from pathlib import Path
from PIL import Image
import json, shutil
ROOT=Path(__file__).resolve().parents[1]
EMOTIONS=['neutral','happy','laughing','smug','confident','suspicious','sad','defeated','angry','furious','shocked','confused']
NAMES=['glass_mixed','friendly','charmer','mask','joker','skeptic','paradox','trickster']
manifest=[]
for name in NAMES:
 p=ROOT/'assets/sheets'/f'{name}.png'; im=Image.open(p).convert('RGBA'); w,h=im.size
 for i,emotion in enumerate(EMOTIONS):
  x,y=i%4,i//4; crop=im.crop((round(x*w/4),round(y*h/3),round((x+1)*w/4),round((y+1)*h/3)))
  actor=name
  if name=='glass_mixed': actor='analyst' if i in [0,2,5,6,8,10] else 'opportunist'
  # Preserve scale and alignment from original sheet; no per-expression resizing.
  canvas=Image.new('RGBA',(448,448)); canvas.paste(crop,((448-crop.width)//2,(448-crop.height)//2))
  dest=ROOT/'assets/sprites'/actor/f'{emotion}.png'; dest.parent.mkdir(exist_ok=True); canvas.save(dest,optimize=True)
  manifest.append(dict(character=actor,emotion=emotion,path=str(dest.relative_to(ROOT)),sheet=name,cell=[y,x],size=[448,448],status='draft_crop'))
(ROOT/'content'/'assets.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),encoding='utf-8')
