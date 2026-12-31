from playwright.sync_api import sync_playwright
from pathlib import Path
import os,secrets,sqlite3
data=Path(os.environ['LOCALAPPDATA'])/'ExampleAdmin'
base='http://127.0.0.1:4970'
with sync_playwright() as pw:
 b=pw.chromium.launch()
 c=b.new_context(has_touch=True,viewport=dict(width=390,height=844),reduced_motion='reduce')
 p=c.new_page()
 p.add_init_script("localStorage.setItem('winter','false')")
 p.set_default_timeout(4500)
 def post(a,status=200,**body):
  r=c.request.post(base+'/api/account/'+a,data=body,headers={'Origin':base})
  assert r.status==status,(a,r.status)
  return r.json()
 name='demo'+secrets.token_hex(4)
 mail=name+'@example.invalid'
 secret=secrets.token_hex(9)
 post('register',400,name=name,email='invalid',password=secret)
 post('register',name=name,email=mail,password=secret)
 post('register',409,name=name,email=mail,password=secret)
 post('buy',400,title='Проходка')
 post('support',400,body=' ',title='Тема',category='Вопрос')
 post('verify',400,pin='123')
 pin=(data/post('send')['file']).read_text().splitlines()[1]
 post('verify',pin=pin)
 post('logout')
 post('recover',email=mail)
 uid=sqlite3.connect(data/'testing.sqlite').execute('SELECT id FROM players WHERE name=?',(name,)).fetchone()[0]
 pin=(data/f'testing-mail-reset-{uid}.txt').read_text().splitlines()[1]
 post('reset',email=mail,pin=pin,password=secret+'b')
 post('login',name=name,password=secret+'b')
 p.goto(base+'/')
 p.wait_for_selector('.l-stage canvas')
 p.click('.season')
 assert p.locator('body.snowy').count()
 p.click('.season')
 for i in [2,3,4,5,6,1]:
  p.locator('.l-hot button').nth(i-1).tap()
  p.wait_for_timeout(150)
  assert p.locator('.l-hot button').nth(i-1).get_attribute('aria-current')=='true',i
 p.goto(base+'/shop')
 p.wait_for_selector('.packInfo a')
 p.click('.packInfo a')
 p.wait_for_selector('input[name=title]')
 assert '550' in p.input_value('input[name=title]')
 print('Validation, recovery, mobile navigation, seasonal switch, pack selection passed')

