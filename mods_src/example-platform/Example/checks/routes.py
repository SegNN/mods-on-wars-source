from pathlib import Path
from playwright.sync_api import sync_playwright
base='http://127.0.0.1:4880'
out=Path(__file__).parent
problems=[]
with sync_playwright() as pw:
 b=pw.chromium.launch()
 p=b.new_page(viewport=dict(width=1280,height=820),reduced_motion='reduce')
 p.on('pageerror',lambda err: problems.append(str(err)))
 p.on('console',lambda m:problems.append(m.text[:120]) if m.type=='error' else None)
 p.set_default_timeout(7000)
 for path in ('start','news','media','shop','head','status','stats','privacy','agreement','rules','faq','register','login'):
  p.goto(base+'/'+path)
  p.wait_for_selector('.l-foot',state='attached')
  p.evaluate('document.fonts.ready')
  if path in ('news','start','shop'):p.screenshot(path=out/(path+'-page.png'))
  for width in [320,390,700,780,1080,1280]:
   p.set_viewport_size(dict(width=width,height=820))
   diff=p.evaluate('document.documentElement.scrollWidth-innerWidth')
   if diff:problems.append((path,width,diff))
  if path=='start':assert p.locator('.steps article').count()
  if path=='shop':
   p.locator('input[type=range]').focus()
   p.keyboard.press('End')
   assert '3' in p.inner_text('.f-coins-now b')
 print('Route checks',problems)
 assert not problems
