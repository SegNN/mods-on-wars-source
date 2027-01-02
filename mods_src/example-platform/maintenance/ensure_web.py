"""Watch Example only. Does not change routes, ports or other containers."""
from pathlib import Path
import subprocess,json,time,sys
WEB='example-web';EDGE='bestmine-ticket-caddy-1';HOST='31-77-120-180.sslip.io'
BASE=Path('/opt/example/maintenance');BASE.mkdir(exist_ok=True,mode=0o700)
META='/data/caddy/certificates/acme-v02.api.letsencrypt.org-directory/'+HOST+'/'+HOST+'.json'
def run(args,**kw):return subprocess.run(args,timeout=kw.pop('timeout',20),stdout=subprocess.PIPE,stderr=subprocess.PIPE,**kw)
def valid(raw):
 try:return HOST in json.loads(raw).get('sans',[])
 except (ValueError,TypeError,AttributeError):return False
r=run(['docker','inspect','--format','{{.State.Running}}',WEB])
if r.returncode:raise SystemExit('Example container not found')
if r.stdout.strip()!=b'true':
 r=run(['docker','start',WEB]);assert not r.returncode,'Cannot start Example'
node=b"const h=require('node:http');const q=h.get({host:'127.0.0.1',port:4870,path:'/api/status',headers:{Host:process.env.EXAMPLE_HOST}},r=>{r.resume();r.on('end',()=>process.exit(r.statusCode===200?0:1));});q.setTimeout(5000,()=>{q.destroy();process.exit(1)});q.on('error',()=>process.exit(1));"
health=run(['docker','exec','-i',WEB,'node'],input=node)
failure=BASE/'web-failures.txt'
count=0
if health.returncode:
 try:count=int(failure.read_text())
 except (OSError,ValueError):pass
 count+=1
 if count>=3:
  r=run(['docker','restart','--time','15',WEB],timeout=40);assert not r.returncode,'Example restart failed'
  count=0
failure.write_text(str(count))
raw=run(['docker','exec',EDGE,'cat',META])
backup=BASE/'example-certificate-metadata.json'
if not raw.returncode and valid(raw.stdout):
 if not backup.exists() or backup.read_bytes()!=raw.stdout:backup.write_bytes(raw.stdout);backup.chmod(0o600)
elif not raw.returncode and backup.exists() and valid(backup.read_bytes()):
 # Recover only this host's public metadata. Never read or replace a private key.
 (BASE/'example-certificate-metadata.bad').write_bytes(raw.stdout)
 script='cp -p '+META+' '+META+'.example-next && cat > '+META+'.example-next && mv '+META+'.example-next '+META
 r=run(['docker','exec','-i',EDGE,'sh','-c',script],input=backup.read_bytes());assert not r.returncode,'Metadata recovery failed'
 r=run(['docker','exec',EDGE,'caddy','reload','--config','/etc/caddy/Caddyfile','--adapter','caddyfile','--force']);assert not r.returncode,'Graceful reload failed'
 print('Recovered Example HTTPS metadata')
r=run(['curl','--resolve',HOST+':443:127.0.0.1','--connect-timeout','4','--max-time','8','-fsS','https://'+HOST+'/api/status'])
if health.returncode or r.returncode:raise SystemExit('Example health check incomplete; retrying on timer')
print('Example HTTP and HTTPS healthy')
