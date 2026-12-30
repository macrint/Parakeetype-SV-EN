import hashlib,zipfile,sys
from pathlib import Path
src=Path('Parakeetype-SV-EN.apk')
k=Path('app/src/main/kotlin/org/schabi/parakeetype/settings/model/ModelRegistry.kt').read_text()
with zipfile.ZipFile(src) as z:
 assert len(z.namelist()) == len(set(z.namelist()))
 for line in Path('model-checksums.txt').read_text().splitlines():
  sha,name = line.split()
  assert sha in k
  path='assets/dictation/'+name
  assert z.getinfo(path).compress_type==0
  with z.open(path) as f:
   assert hashlib.file_digest(f,'sha256').hexdigest()==sha
  print('Verified',name,z.getinfo(path).file_size)
 print(src.stat().st_size)
 print([x for x in z.namelist() if x.startswith('assets/licenses')])
