"""Собирает три патча и мод Field Dynamics из результата ForgeGradle reobfJar. Python 3.11+."""
import argparse,hashlib,zipfile,sys,datetime as dt,shutil,json
from pathlib import Path
ROOT=Path(__file__).resolve().parent
PARTS={
 'ivf-0.1.0.jar':(('ivf/','assets/ivf/','data/ivf/','osx/'),'cdd6d02a3f03c0cb26d2fdc7eeed45cead43e1e11b643e6aa3d9e444edfd56f9'),
 'flpsvo-1.0.2.jar':(('com/flpv/','com/fpsvo/client/menu/','assets/flpv/','data/flpv/'),'34567ae955222371eae2a57b1bd3af65f3029c08b46e84fc646883996be22443'),
 'shadedwar-3.0.0-FP.737+forge-1.20.1.jar':(('com/fullfud/','assets/fullfud/','data/fullfud/'),'18040efebd29b7807e4df6fd1460f6e5ea256ed9fd40d11d98eec05b1da062e6')}
MOD='field-dynamics-1.0.0.jar'
def backup(p):
 if not p.exists():return
 d=p.with_name(p.name+dt.datetime.now().strftime('.bak-%Y-%m-%d'))
 if d.exists():d=p.with_name(p.name+dt.datetime.now().strftime('.bak-%Y-%m-%d-%H%M%S%f'))
 shutil.copyfile(p,d)
def put(z,n,b):
 i=zipfile.ZipInfo(n,(2026,1,1,0,0,0));i.compress_type=zipfile.ZIP_DEFLATED
 z.writestr(i,b,compresslevel=5)
def digest(p):
 return hashlib.sha256(p.read_bytes()).hexdigest()
def build(src,dst,bench=False):
 if src.resolve()==dst.resolve():raise ValueError('Укажи отдельный выходной каталог')
 for name,(_,expected) in PARTS.items():
  jar=src/name
  if not jar.is_file() or digest(jar)!=expected:raise ValueError('Нужна исходная версия '+name+' с SHA-256 '+expected)
 dst.mkdir(parents=True,exist_ok=True)
 report={}
 with zipfile.ZipFile(ROOT/'build/libs'/MOD) as delta:
  deltaNames={n for n in delta.namelist() if not n.endswith('/') and '.bak-' not in n}
  if bench!=any(n.startswith('probe/') for n in deltaNames):raise ValueError('Не совпадает режим сборки Gradle')
  if not bench:
   fixtures=[n for n in deltaNames if n.startswith('probe/') or 'seatprobe' in n or 'Trial' in n.rsplit('/',1)[-1].split('$')[0]]
   if fixtures or b'seatprobe' in delta.read('META-INF/MANIFEST.MF'):raise ValueError('В мод попали тесты '+str(fixtures))
   for n in deltaNames:
    if n.endswith('.class') and b'probe/Smoke' in delta.read(n):raise ValueError(n)
  core=delta.read('ru/front/field/FieldDynamics.class')
  if b'm_5265_' not in core and b'minecraftforge' not in core:raise ValueError('Нет FieldDynamics')
  if b'getMainHandItem' in delta.read('ru/front/field/client/GunFeel.class'):raise ValueError('Сначала выполни reobfJar')
  for name,(prefix,expected) in PARTS.items():
   changes={n for n in deltaNames if n.startswith(prefix)}
   deltaNames-=changes
   target=dst/name
   backup(target)
   with zipfile.ZipFile(src/name) as base, zipfile.ZipFile(target,'w') as result:
    for old in base.infolist():
     n=old.filename
     if n in changes:continue
     result.writestr(old,base.read(old),compresslevel=3)
    for n in sorted(changes):put(result,n,delta.read(n))
   report[name]=sorted(changes)
  target=dst/MOD;backup(target)
  with zipfile.ZipFile(target,'w') as core:
   for n in sorted(deltaNames):
    if n.startswith('probe/') and not bench:raise ValueError(n)
    put(core,n,delta.read(n))
  report[MOD]=sorted(deltaNames)
 for name,changed in report.items():
  p=dst/name
  with zipfile.ZipFile(p) as z:
   bad=z.testzip()
   if bad or len(z.namelist())!=len(set(z.namelist())):raise ValueError((p,bad))
  print(name,len(changed),digest(p))
 return report
def verify_release(files, folder, manifest=ROOT / 'release.sha256'):
 lines = manifest.read_text(encoding='utf-8').splitlines()
 expected = {}
 for line in lines:
  checksum, sep, name = line.partition('  ')
  if not sep or not name or name in expected or len(checksum) != 64 or any(c not in '0123456789abcdef' for c in checksum):
   raise SystemExit('Некорректная запись в release.sha256: ' + line)
  expected[name] = checksum
 if set(expected) != set(files):
  raise SystemExit('Список файлов отличается от выпуска: ' + ', '.join(sorted(set(files) ^ set(expected))))
 mismatches = [name for name in sorted(files) if digest(folder / name) != expected[name]]
 if mismatches:
  raise SystemExit('SHA-256 отличается от выпуска для ' + ', '.join(mismatches) + '. Проверьте версии JDK, Python, зависимости и изменения кода.')
 print('Совпадают все четыре SHA-256 из release.sha256')
if __name__=='__main__':
 p=argparse.ArgumentParser()
 p.add_argument('--base',type=Path, default=ROOT/'compilemods')
 p.add_argument('--out',type=Path, default=ROOT/'dist/mods')
 p.add_argument('--bench',action='store_true')
 p.add_argument('--verify-release',action='store_true',help='Сравнить результат с четырьмя JAR в выпуске')
 a=p.parse_args()
 if a.bench and a.verify_release:p.error('--bench и --verify-release требуют разных JAR')
 files=build(a.base,a.out,a.bench)
 log=a.out.parent/'changes.json'
 backup(log);log.write_text(json.dumps(files,indent=2,ensure_ascii=False),encoding='utf-8')
 if a.verify_release:
  verify_release(files, a.out)
