"""One-time migration on the Example host. Run with Forge stopped after deploying the wallet API."""
import json, os, pwd, shutil, sqlite3, subprocess, time
from pathlib import Path
forge=Path('/opt/minecraft/ExampleForge')
state=Path('/opt/example/state')
backup=Path('/opt/example/pre-wallet')
cfg=forge/'config/flpv'
toml=forge/'Borodovsk/serverconfig/flpv-server.toml'
conf=cfg/'wallet.json'
queue=cfg/'wallet_outbox.json'
uid=pwd.getpwnam('minecraft')
def save(p,raw,mode=0o640):
    tmp=p.with_name(p.name+'.fp-next')
    with tmp.open('x') as out:
        os.fchmod(out.fileno(),mode)
        os.fchown(out.fileno(),uid.pw_uid,uid.pw_gid)
        out.write(raw)
        out.flush()
        os.fsync(out.fileno())
    tmp.replace(p)

assert subprocess.run(['systemctl','show','example-forge','-p','ActiveState','--value'],capture_output=True,text=True,check=True).stdout.strip()=='inactive'
secret=(state/'game-secret.txt').read_text().strip()
assert len(secret)==64 and all(c in '0123456789abcdef' for c in secret)
settings=json.loads(conf.read_bytes())
q=json.loads(queue.read_bytes())
assert not settings['enabled'] and not any(q[k] for k in ('ops','base','rejected'))
text=toml.read_text()
assert 'profile_api_base = ""' in text and 'profile_api_enabled = true' in text
assert not (cfg/'server_secret.txt').exists()
backup.mkdir(mode=0o700,exist_ok=True)
for p in (toml,conf,queue): shutil.copy2(p,backup/p.name)
shutil.copytree(forge/'player_inventories',backup/'player_inventories')
db=sqlite3.connect(state/'accounts.sqlite',timeout=10)
with sqlite3.connect(backup/'accounts.sqlite') as out: db.backup(out)
with db:
    db.execute('BEGIN IMMEDIATE')
    for f in (forge/'player_inventories').glob('*.json'):
        d=json.loads(f.read_bytes())
        amount=d.get('coins',0)
        assert isinstance(amount,int) and amount>=0 and d.get('lastKnownRemoteCoins',-1)==-1
        user=db.execute('SELECT id,name,coins FROM players WHERE name=?',(f.stem,)).fetchone()
        if user is None:
            assert amount==0
            continue
        key,name,old=user
        assert old+amount<=2147483647
        db.execute('INSERT INTO fp_operations VALUES(?,?,?,?,?,?)',('migration-'+str(key),key,amount,'initial Forge FP',old+amount,int(time.time()*1000)))
        db.execute('UPDATE players SET coins=coins+? WHERE id=?',(amount,key))
        q['base'][name.lower()]=[amount,d.get('dollars',0)]
        print(name,old,amount,old+amount)
db.close()
save(cfg/'server_secret.txt',secret+'\n',0o600)
save(queue,json.dumps(q))
save(conf,json.dumps(dict(settings,enabled=True,dollars=False,coalesceSeconds=1),indent=2))
save(toml,text.replace('profile_api_base = ""','profile_api_base = "https://31-77-120-180.sslip.io"'))

