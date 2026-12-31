from playwright.sync_api import sync_playwright
from pathlib import Path
with sync_playwright() as pw:
 b=pw.chromium.launch()
 p=b.new_page()
 p.set_default_timeout(12000)
 p.on('pageerror',lambda e: print(str(e)[:150]))
 p.goto('https://31-77-120-180.sslip.io/',wait_until='domcontentloaded')
 for w,h in [(1280,800),(375,720)]:
  p.set_viewport_size(dict(width=w,height=h))
  trigger=p.locator('a[aria-haspopup=dialog][href="/ExampleLaucnher.exe"]:visible')
  trigger.first.wait_for()
  print('buttons',trigger.count())
  for i in range(trigger.count()):
   trigger.nth(i).click()
   d=p.locator('dialog.download-picker[open]')
   d.wait_for()
   assert d.locator('a.download-os').get_attribute('href')=='/ExampleLaucnher.exe'
   d.locator('button.download-os').click()
   d.locator('a[href="/ExampleLaucnher-x86_64.zip"]').wait_for()
   for arch in ['aarch64','x86_64']:
    for ext in ['zip','dmg']:
     assert d.locator(f'a[href="/ExampleLaucnher-{arch}.{ext}"]').is_visible()
   assert d.evaluate('e=>e.scrollWidth<=e.clientWidth+1')
   d.screenshot(path=Path(__file__).with_name('download-'+str(w)+'.png'))
   p.keyboard.press('Escape')
   d.wait_for(state='detached')
  assert trigger.count()>0
 print('OK')
