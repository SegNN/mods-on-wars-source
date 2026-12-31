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
   import base64
   page.set_default_timeout(4500)
   page.goto(base+'/account')
   raw=page.evaluate("""()=>{let c=document.createElement('canvas');c.width=c.height=64;let x=c.getContext('2d');x.fillStyle='#ff7000';x.fillRect(0,0,64,64);return c.toDataURL().split(',')[1]}""")
   page.locator('input[accept="image/png"]').first.set_input_files(dict(name='skin.png',mimeType='image/png',buffer=base64.b64decode(raw)))
   page.get_by_label('Модель персонажа').select_option('slim')
   page.get_by_text('Сохранить скин',exact=True).click()
   page.get_by_text('Скин сохранён.',exact=False).wait_for()
   url=base+'/api/skins/'+name
   resp=r.get(url)
   assert resp.status==200 and resp.body()==bytes([255,112,0,255])*4096 and resp.headers['x-skin-model']=='slim'
   assert r.get(url,headers={'If-None-Match':resp.headers['etag']}).status==304
   assert post('account/skin',{'model':'default','pixels':'bad'},origin).status==400
   page.reload()
   page.get_by_text('Сбросить скин',exact=True).click()
   page.get_by_text('Скин сброшен').wait_for()
   assert r.get(url).status==404
   assert not errors,errors
   print("Skin upload and reset OK")
 finally:
  server.terminate()
  server.wait()
