"""Append the exact model assets to an unsigned Android release before zipalign/signing."""
from pathlib import Path
import sys, hashlib, subprocess, shutil, zipfile

BASE = Path(__file__).resolve().parent
SV = 'https://huggingface.co/KlangAI/pianissimo-sv-onnx/resolve/63730c6021234f26b9bbae9a07a04fec39e7a52e/'
EN = 'https://github.com/theScrabi/Parakeetype/releases/download/v0.6.0/parakeetype_models.zip'
def fetch(url, target):
    subprocess.run(['curl','-fLsS','--retry','3','-o',str(target)+'.download',url], check=True)
    Path(str(target)+'.download').replace(target)

def main():
    directory = Path(sys.argv[1]).resolve() if len(sys.argv)>1 else BASE/'pack'
    (directory/'sv').mkdir(parents=True,exist_ok=True)
    inputs = []
    for line in (BASE/'model-checksums.txt').read_text().splitlines():
        digest, filename = line.split()
        path = directory/filename
        if not path.exists():
            if filename.startswith('sv/'):
                fetch(SV+path.name, path)
            else:
                archive = directory/'ultra.zip'
                if not archive.exists():
                    fetch(EN, archive)
                with zipfile.ZipFile(archive) as z, z.open(filename) as src, path.open('wb') as dest:
                    shutil.copyfileobj(src,dest,1024*1024)
        with path.open('rb') as f:
            if hashlib.file_digest(f,'sha256').hexdigest() != digest:
                raise ValueError(f'Checksum failed for {path}')
        inputs.append((path, 'assets/dictation/'+filename))
    if '--fetch-only' in sys.argv: return
    inputs += [(path, 'assets/licenses/'+path.name) for path in (BASE/'devtools/licenses').glob('*.txt')
               if 'lithuanian' not in path.name]
    inputs += [(BASE/'LICENSE','assets/licenses/Parakeetype-GPL-3.txt')]
    out = BASE/'bundled-unsigned.apk'
    shutil.copyfile(BASE/'app/build/outputs/apk/release/app-release-unsigned.apk',out)
    with zipfile.ZipFile(out, 'a', allowZip64=False) as z:
        for path, name in inputs:
            i=zipfile.ZipInfo(name,(2026,12,29,0,0,0))
            i.file_size=path.stat().st_size
            with z.open(i,'w') as dst, path.open('rb') as src: shutil.copyfileobj(src,dst,1024*1024)
    print(out)
if __name__=='__main__': main()
