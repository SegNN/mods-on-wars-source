from pathlib import Path
import tempfile,subprocess,os,shutil,json,secrets,sqlite3,uuid,time
from playwright.sync_api import sync_playwright
base='http://127.0.0.1:4987'
with tempfile.TemporaryDirectory() as d:
 p=Path(d)
 shutil.copytree(Path(__file__).resolve().parents[1]/'backend',p/'backend',ignore=shutil.ignore_patterns('node_modules'))
 state=p/'ExampleAdmin'
 state.mkdir()
 key=secrets.token_hex(32)
 (state/'game-secret.txt').write_text(key)
 (p/'launcher').mkdir()
 subprocess.check_call(['node','backend/keys.mjs','--init'],env=dict(os.environ,LOCALAPPDATA=d),cwd=d)
 server=subprocess.Popen(['node','backend/server.mjs'],env=dict(os.environ,LOCALAPPDATA=d,EXAMPLE_PORT='4987'),cwd=d)
 try:
  with sync_playwright() as pw:
   browser=pw.chromium.launch()
   page=browser.new_page()
   errors=[]
   page.on('pageerror',lambda e: errors.append(str(e)))
   r=page.request
   origin={'Origin':base}
   headers={'X-Game-Server-Secret':key}
   name='WalletQA'
   profile=base+'/api/game/user/'+name
   def coins():
    return r.get(profile,headers=headers).json()['user']['coins']
   def post(path,b,h=headers):
    return r.post(base+'/api/'+path,data=b,headers=h)
   def op(delta):
    return dict(nickname=name,opId=str(uuid.uuid4()),coins=delta,dollars=0,reason='test')
   assert post('account/register',dict(name=name,email='wallet@example.invalid',password='Example12345'),origin).ok
   assert r.get(profile).status==403
   path='game/wallet/op'
   grant=op(1000)
   assert post(path,grant,origin).status==403
   assert post(path,grant).ok and post(path,grant).json()['duplicate']
   assert post(path,dict(grant,coins=5)).status==409
   assert coins()==1000 and post(path,op(-1100)).status==409
   assert post(path,op(-100)).ok and coins()==900
   assert post('game/user/sync',dict(nickname=name,coins=1500)).status==409
   assert post('game/user/sync',dict(nickname=name,kills=4,deaths=1)).ok
   assert post('staff/credit',dict(name=name,amount=10),origin).status==403
   db=sqlite3.connect(state/'accounts.sqlite')
   db.execute("update players set is_admin=1 where name=?",(name,))
   db.commit()
   db.close()
   page.goto(base+'/admin')
   page.get_by_text('Поддержка',exact=True).first.click(timeout=4500)
   page.get_by_placeholder("Ник игрока").fill(name,timeout=3500)
   page.get_by_placeholder("Количество FP").fill('50')
   page.get_by_text('Начислить',exact=True).click()
   page.get_by_text(name+' · 950 FP',exact=True).wait_for(timeout=4000)
   assert coins()==950
   page.goto(base+'/account')
   page.locator('.cab .balance',has_text='950 FP').wait_for(timeout=3500)
   assert post(path,op(50)).ok
   page.locator('.cab .balance',has_text='1000 FP').wait_for(timeout=8000)
   assert post('account/buy',dict(title='GOLD'),origin).ok and coins()==780
   credit=dict(name=name,amount=20,opId=str(uuid.uuid4()))
   assert post('staff/credit',credit,origin).ok
   assert post('staff/credit',credit,origin).json()['duplicate']
   assert coins()==800
   assert post('game/user/sync',dict(nickname=name,coins=900),headers).status==409
   assert coins()==800
   assert not errors,errors
   print('Wallet integration OK')
 finally:
  server.terminate()
  server.wait()
