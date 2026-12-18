from pathlib import Path
import json
from collections import Counter
root = Path(__file__).resolve().parents[1]
files = [p for p in root.rglob('*') if p.is_file() and not any(x in {'.git', '.gradle', 'build', '__pycache__'} for x in p.relative_to(root).parts)]
print(json.dumps({'files': len(files), 'bytes': sum(p.stat().st_size for p in files), 'by_folder': dict(Counter(p.relative_to(root).parts[0] for p in files)), 'source_summary': json.loads((root/'content/full_pack_summary.json').read_text(encoding='utf-8'))}, ensure_ascii=False, indent=2))
