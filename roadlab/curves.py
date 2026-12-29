"""Collect firearm settings from installed directories and archives without writing to the pack."""
from pathlib import Path
import sys,re,json,zipfile,collections
pack=Path(sys.argv[1])/'tacz'
def content():
    for path in pack.rglob('*.json'):
        if path.parent.name=='guns' and path.name.endswith('_data.json'):yield path.as_posix(),path.read_bytes()
    for path in pack.glob('*.zip'):
        with zipfile.ZipFile(path) as z:
            for name in z.namelist():
                if '/data/guns/' in name and name.endswith('_data.json'):yield name,z.read(name)
out=[]
for name,body in content():
    text=body.decode('utf-8-sig')
    text=re.sub(r'/\*.*?\*/','',text,flags=re.S)
    text=re.sub(r'//[^\n]*','',text)
    text=re.sub(r',\s*([}\]])',r'\1',text)
    try: data=json.loads(text)
    except ValueError:
        print('unparsed',name)
        continue
    rec=data.get('recoil') or {}
    if not rec.get('pitch'):continue
    out.append(dict(id=Path(name).stem[:-5],primary='/tacz_default_gun/' in name,ammo=data.get('ammo','').split(':')[-1],
                 rpm=data.get('rpm',300),pitch=rec.get('pitch'),yaw=rec.get('yaw')))
file=Path('run/curves.json')
file.parent.mkdir(exist_ok=True)
if file.exists():
    import shutil,datetime
    bk=file.with_name(file.name+'.bak-'+datetime.date.today().isoformat())
    if not bk.exists():shutil.copy2(file,bk)
file.write_text(json.dumps(out),encoding='utf-8')
print('profiles',len(out))
