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
   import base64
   path=os.environ.get("EXAMPLE_TEST_SKIN")
   if path:
    rgba=Path(path).read_bytes()
   else:
    rgba=bytearray(bytes([28,70,88,255])*4096)
    for y in range(8,16):
     for x in range(8,16):
      i=(y*64+x)*4
      rgba[i:i+4]=bytes([240,90,30,255])
      rgba[i+128:i+132]=bytes([0,5,45,128 if x<12 else 0])
   assert post('account/skin',{'model':'slim','pixels':base64.b64encode(rgba).decode()},origin).ok
   page.goto(base+'/account')
   page.locator('.skin-turn button').first.wait_for(timeout=15000)
   assert page.locator('.skin-cube canvas').count()==4
   assert page.get_by_label('Модель персонажа').input_value()=='slim'
   read="""node=>Array.from(node.getContext("2d").getImageData(0,0,8,8).data)"""
   head=page.locator('.skin-cube canvas').first.evaluate(read)
   assert head==page.locator('.userLink canvas').evaluate(read)
   for y in range(8):
    for x in range(8):
     i=((y+8)*64+x+8)*4
     alpha=rgba[i+131]
     for k in range(3):
      expected=(rgba[i+k]*(255-alpha)+rgba[i+128+k]*alpha+127)//255
      assert abs(expected-head[(y*8+x)*4+k])<=1
   Path(__file__).with_name('avatar-test.json').write_text(json.dumps(head))
   stage=page.locator('.skin-preview')
   before=stage.screenshot()
   box=stage.bounding_box()
   page.mouse.move(box['x']+60,box['y']+100)
   page.mouse.down()
   page.mouse.move(box['x']+238,box['y']+145,steps=12)
   page.mouse.up()
   assert before!=stage.screenshot()
   page.get_by_label('Сбросить ракурс').click()
   page.get_by_label('Модель персонажа').select_option('default')
   assert page.get_by_text('Сохранить скин',exact=True).is_enabled()
   page.get_by_label('Модель персонажа').select_option('slim')
   for width in [1280,390,320]:
    page.set_viewport_size(dict(width=width,height=920))
    page.evaluate('window.scrollTo(0,0)')
    page.wait_for_timeout(450)
    assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'),width
    if width>320:
     page.screenshot(path=str(Path(__file__).with_name(f'profile-skin-{width}.png')))
     page.locator('.skin-editor').screenshot(path=str(Path(__file__).with_name(f'skin-card-{width}.png')))
   page.get_by_text('Сбросить скин',exact=True).click()
   page.get_by_text('Скин сброшен').wait_for()
   assert page.locator('.skin-cube').count()==0
   assert page.locator('.userLink canvas').evaluate(read)!=head
   assert not errors,errors
   print("Layered head, rotation, models, layout, reset OK")
 finally:
  server.terminate()
  server.wait()
