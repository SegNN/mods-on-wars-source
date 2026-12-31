from pathlib import Path
import tempfile,subprocess,os,shutil,zipfile
from playwright.sync_api import sync_playwright
base='http://127.0.0.1:4986'
with tempfile.TemporaryDirectory() as d:
 p=Path(d)
 shutil.copytree(Path(__file__).resolve().parents[1]/'backend',p/'backend',ignore=shutil.ignore_patterns('node_modules'))
 (p/'launcher').mkdir()
 env=dict(os.environ,LOCALAPPDATA=d,EXAMPLE_PORT='4986')
 subprocess.check_call(['node','backend/keys.mjs','--init'],env=env,cwd=d)
 with zipfile.ZipFile(p/'pack.zip','w') as archive:
  archive.writestr('manifest.json','{}')
 (p/'blobs').mkdir()
 import hashlib
 chunks=[b'abc',b'',b'new file'*10000]
 ids=[hashlib.sha256(c).hexdigest() for c in chunks]
 for h,c in zip(ids,chunks): (p/'blobs'/h).write_bytes(c)
 batch=base+'/api/files/'+','.join(ids)
 (p/'Example.exe').write_bytes(b'test launcher')
 server=subprocess.Popen(['node','backend/server.mjs'],env=env,cwd=d)
 try:
  with sync_playwright() as pw:
   b=pw.chromium.launch()
   page=b.new_page()
   page.on('pageerror',lambda e: print(e))
   r=page.request
   assert r.get(base+'/api/admin').status==403
   headers={'Origin':base}
   assert r.post(base+'/api/account/register',data=dict(name='ExampleQA',email='adminqa@example.invalid',password='Example12345'),headers=headers).ok

   import json,time
   state=p/'ExampleAdmin/forge.json'
   assert not r.get(base+'/api/status').json()['available']
   state.write_text(json.dumps(dict(online=7,capacity=32,checked=time.time()*1000,available=True)))
   assert r.get(base+'/api/status').json()['max']==32
   assert r.get(base+'/api/site').json()['online']==7
   page.goto(base+'/status')
   page.wait_for_selector('meter[value="7"]',timeout=4000)
   state.write_text(json.dumps(dict(online=7,capacity=32,checked=1,available=True)))
   assert not r.get(base+'/api/status').json()['available']
   for download_path in ['/Example.exe','/ExampleLaucnher.exe']:
    exe=r.get(base+download_path)
    assert exe.headers['content-type']=='application/octet-stream'
    assert 'filename="ExampleLaucnher.exe"' in exe.headers['content-disposition']
    assert exe.body()==b'test launcher'
   version=base+'/api/launcher-version'
   sha=r.get(version).json()['sha256']
   assert sha==hashlib.sha256(b'test launcher').hexdigest()
   assert r.get(base+'/api/build').status==426
   headers['X-Example-Launcher']=sha
   assert r.get(base+'/api/build',headers=headers).status==401
   (p/'ExampleAdmin/github.json').write_text(json.dumps(dict(index="a"*64,key="b"*64,release="c"*64)))
   endpoint=base+'/api/account/launcher-login'
   login=dict(name='adminqa@example.invalid',password='Example12345',remember=True)
   assert r.post(endpoint,data=dict(login,password='invalidpass'),headers=headers).status==401
   assert r.post(endpoint,data=login,headers=dict(headers,Origin='https://example.invalid')).status==403
   device=r.post(endpoint,data=login,headers=headers).json()
   assert device['name']=='ExampleQA'
   ticket=json.loads(device['ticket']['payload'])
   assert ticket['kind']=='example-download' and ticket['name']==device['name']
   assert ticket['expires']<=time.time()*1000+86400000+2000
   assert 'token' not in ticket
   assert abs(device['expires']-time.time()*1000-14*86400000)<5000
   auth={'Authorization':'Bearer '+device['token']}
   assert r.get(batch,headers=auth).status==426
   auth['X-Example-Launcher']=sha
   assert r.get(batch,headers=headers).status==401
   (p/'Example.exe').write_bytes(b'next launcher')
   assert r.get(version).json()['sha256']!=sha
   assert r.get(batch,headers=auth).status==426
   assert r.get(base+'/api/device',headers=auth).status==426
   assert r.post(endpoint,data=login,headers=headers).status==426
   (p/'Example.exe').write_bytes(b'test launcher')
   assert r.get(batch,headers=auth).body()==b''.join(chunks)
   assert r.get(base+'/api/files/bad',headers=auth).status==400
   download=r.get(base+'/api/build',headers=auth)
   assert download.status==200,download.status
   assert download.headers['content-type']=='application/zip'
   assert download.body()==(p/'pack.zip').read_bytes()
   assert r.get(base+'/api/device',headers=auth).ok
   response=r.get(batch,headers=dict(auth,Range='bytes=2-'))
   assert response.status==206 and response.body()==b''.join(chunks)[2:]
   assert r.get(batch,headers=dict(auth,Range='bytes=4-')).status==416
   assert r.post(base+'/api/account/password',data=dict(current=login['password'],password='updated3456789'),headers=headers).ok
   assert r.get(base+'/api/build',headers=auth).status==401
   assert r.get(base+'/api/device',headers=auth).status==401
   device=r.post(endpoint,data=dict(name='ExampleQA',password='updated3456789',remember=False),headers=headers).json()
   assert abs(device['expires']-time.time()*1000-12*3600000)<5000
   auth={'Authorization':'Bearer '+device['token']}
   auth['X-Example-Launcher']=sha
   assert r.post(base+'/api/account/logout',data={},headers=headers).ok
   assert r.get(base+'/api/device',headers=auth).ok
   assert r.post(base+'/api/device/logout',headers=auth).ok
   assert r.get(batch,headers=auth).status==401
   print('Public EXE, authenticated ZIP and logout OK')
 finally:
  server.terminate()
  server.wait()
