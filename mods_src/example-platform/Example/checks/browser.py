import os,json,pathlib
from playwright.sync_api import sync_playwright
base=pathlib.Path('Example')
with sync_playwright() as pw:
 b=pw.chromium.launch(headless=True)
 p=b.new_page(viewport={"width":1440,"height":1000})
 errors=[]
 p.on('pageerror',lambda e: errors.append(str(e)))
 p.goto('http://127.0.0.1:4870')
 p.wait_for_selector('.landingHero')
 p.screenshot(path='Example/checks/site.png',full_page=True)
 for route in ['news','stats','rules','media','faq','start','status','agreement','privacy','shop','head']:
  p.goto('http://127.0.0.1:4870/'+route)
  p.wait_for_selector('.content h1')
 p.goto('http://127.0.0.1:4871')
 code=(pathlib.Path(os.environ['LOCALAPPDATA'])/'ExampleAdmin/admin-code.txt').read_text()
 p.fill('#code',code)
 p.click('#login button')
 p.wait_for_selector('#editor:not([hidden])')
 assert p.locator('[data-key=name]').input_value()
 assert p.locator('#editor > button.f-btn').is_visible()
 p.wait_for_timeout(500)
 p.screenshot(path='Example/checks/admin.png',full_page=True)
 assert not errors,errors
 r=p.request.get('http://127.0.0.1:4871/api/admin')
 assert r.status==401
 r=p.request.get('http://127.0.0.1:4870/api/launcher')
 assert r.status==200 and len(r.json()['signature'])==128
 print('Public pages, admin form, unauthorized request and signed catalog OK')

