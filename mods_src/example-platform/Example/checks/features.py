from playwright.sync_api import sync_playwright
from pathlib import Path
import os,secrets,sqlite3
root=Path(__file__).resolve().parent
data=Path(os.environ['LOCALAPPDATA'])/'ExampleAdmin'
base='http://127.0.0.1:4970'
db=sqlite3.connect(data/'testing.sqlite')
errors=[]
with sync_playwright() as pw:
 b=pw.chromium.launch(args=['--enable-unsafe-swiftshader'])
 def page(w=1280):
  p=b.new_page(viewport=dict(width=w,height=820),has_touch=True)
  p.set_default_timeout(4500)
  p.on('pageerror',lambda e: errors.append(str(e)))
  p.on('console',lambda m:errors.append(m.text) if m.type=='error' else None)
  return p
 p=page()
 def go(path,sel='footer'):
  p.goto(base+path)
  p.wait_for_selector(sel,state='attached')
 def click(s):p.locator(s).first.click()
 def submit(**kw):
  for k,v in kw.items():p.fill('[name='+k+']',v)
  click('.fields button[type=submit]')
 go('/account')
 assert p.url.endswith('/login')
 go('/register')
 name='qa'+secrets.token_hex(4);pw1=secrets.token_hex(10)
 submit(name=name,email=name+'@example.invalid',password=pw1)
 p.wait_for_selector('.metrics')
 p.screenshot(path=root/'profile.png')
 go('/account/purchases')
 assert 'Покупок пока нет' in p.inner_text('.area')
 go('/account/coupons')
 assert 'Купонов пока нет' in p.inner_text('.area')
 go('/account/support')
 click('.fields button[type=submit]')
 assert p.locator('input:invalid').count()
 p.set_input_files('input[type=file]',root/'profile.png')
 submit(title='Тест формы',body='Проверка вложения')
 p.wait_for_selector('.ticket')
 click('.ticket')
 assert p.locator('dialog a').count()
 p.fill('dialog textarea','Дополнение');click('dialog form button')
 p.wait_for_selector('dialog',state='detached')
 admin=page()
 admin.goto('http://127.0.0.1:4971')
 admin.fill('#code',(data/'admin-code.txt').read_text().strip());admin.click('#login button')
 admin.get_by_text('Поддержка',exact=True).click()
 admin.fill('[placeholder="Ник игрока"]',name)
 admin.fill('[placeholder="Количество FP"]','500')
 admin.get_by_text('Начислить',exact=True).click()
 admin.wait_for_selector('output:has-text("пополнен")')
 admin.locator('textarea').first.fill('Ответ поддержки')
 admin.get_by_text('Ответить',exact=True).first.click()
 admin.wait_for_selector('p:has-text("Есть ответ")')
 go('/account/support')
 click('.ticket')
 assert 'Ответ поддержки' in p.inner_text('dialog')
 click('dialog .s-link:last-child')
 p.wait_for_selector('.ticket:has-text("Закрыто")')
 go('/shop');click('.buyRow button');click('dialog .f-btn')
 p.wait_for_selector('.ticket')
 go('/account/coupons');click('.ticket button');p.wait_for_selector('.ticket:has-text("Использован")')
 go('/account/settings')
 submit(email='new'+name+'@example.invalid',current=pw1)
 p.wait_for_selector('.columns .s-link')
 p.wait_for_timeout(350)
 click('.columns .s-link')
 p.wait_for_selector('dialog')
 uid=db.execute('SELECT id FROM players WHERE name=?',(name,)).fetchone()[0]
 pin=(data/f'testing-mail-{uid}.txt').read_text().splitlines()[1]
 p.fill('[name=pin]',pin);click('dialog button.f-btn')
 p.wait_for_selector('h3:has-text("подтверждена")')
 p.locator('[name=current]').last.fill(pw1)
 p.fill('[name=password]',pw1+'2')
 p.locator('form button').last.click();p.wait_for_timeout(500)
 go('/head');click('.pixelGrid button');click('.faceEditor button:has-text("В профиль")')
 p.wait_for_selector('.metrics');click('.exit');p.wait_for_selector('.landingHero')
 go('/login');submit(name=name,password=pw1+'2')
 p.wait_for_selector('.metrics')
 print('account flows OK',flush=True)
 for path in ['news','stats','rules','media','faq','start','status','agreement','privacy','shop','head']:
  go('/'+path,'.content h1')
 go('/','.l-stage canvas')
 assert p.evaluate("!!document.querySelector('.l-stage canvas').getContext('webgl2')")
 p.keyboard.press('2');p.wait_for_timeout(1600)
 canvas=p.locator('.l-stage canvas');box=canvas.bounding_box()
 assert 0<box['y']<230,box
 p.mouse.move(640,box['y']+100);p.mouse.down();p.mouse.move(780,box['y']+140,steps=8);p.mouse.up()
 p.wait_for_timeout(800);p.screenshot(path=root/'garage-final.png')
 for k in [1,2,3,4,0]:
  p.locator('.f-vtabs button').nth(k).click()
  p.wait_for_timeout(930)
  assert p.locator('.f-vtabs button').nth(k).get_attribute('aria-pressed')=='true'
 for k in range(6):p.locator('.packOptions button').nth(k).click()
 click('#faq summary')
 p.mouse.move(1,1);p.keyboard.press('6');p.wait_for_timeout(1700)
 a=p.locator('.f-social a[data-on] b')
 label=a.inner_text()
 p.wait_for_timeout(3400)
 assert a.inner_text()!=label
 p.locator('.f-social a').nth(1).hover()
 assert a.inner_text()=='Discord'
 p.wait_for_timeout(1100);p.screenshot(path=root/'social-final.png')
 print('desktop OK',flush=True)
 for width in [320,390,768,1280,1920]+[v+i for v in [600,700,900,1080,1100,1180] for i in [-1,0,1]]:
  p.set_viewport_size(dict(width=width,height=820))
  diff=p.evaluate('document.documentElement.scrollWidth-innerWidth')
  assert diff==0,(width,diff)
 p.set_viewport_size(dict(width=390,height=844))
 p.keyboard.press('2');p.wait_for_timeout(1700)
 cd=p.context.new_cdp_session(p)
 y=canvas.bounding_box()['y']+95
 for x in [80,110,160,190,230]:
  cd.send('Input.dispatchTouchEvent',dict(type='touchStart' if x==80 else 'touchMove',touchPoints=[dict(x=x,y=y)]))
 cd.send('Input.dispatchTouchEvent',dict(type='touchEnd',touchPoints=[]))
 p.wait_for_timeout(300);p.screenshot(path=root/'touch.png')
 for t in ['','/support','/settings','/purchases','/coupons']:
  go('/account'+t,'.area')
  p.wait_for_timeout(150)
  assert p.evaluate('document.documentElement.scrollWidth<=innerWidth'),t
  if t=='/support':p.screenshot(path=root/'support-mobile.png')
 print(errors,flush=True)
 assert not errors
 b.close()

