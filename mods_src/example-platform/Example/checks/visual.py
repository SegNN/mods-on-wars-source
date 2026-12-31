from pathlib import Path
from playwright.sync_api import sync_playwright
out=Path(__file__).parent
with sync_playwright() as pw:
 b=pw.chromium.launch(args=['--enable-unsafe-swiftshader'])
 for width in [1280,390]:
  p=b.new_page(viewport=dict(width=width,height=820),has_touch=True,reduced_motion='reduce')
  p.set_default_timeout(6000)
  p.on('pageerror',lambda e: print(e))
  p.on('console',lambda m:print(m.text[:220]) if m.type=='error' else None)
  p.goto('http://127.0.0.1:4880/')
  p.wait_for_selector('.l-stage canvas')
  p.evaluate('document.fonts.ready')
  for i,key in enumerate(['top','garage','modes','shop','leaders','talk']):
   p.keyboard.press(str(i+1))
   p.wait_for_timeout(240)
   p.screenshot(path=out/f'{key}-{width}.png')
   if key=='garage' and width==1280:
    for j in [1,2,3,4,0]:
     p.locator('.f-vtabs button').nth(j).click()
     p.wait_for_timeout(180)
     p.locator('.l-stage').screenshot(path=out/f'model-{j}.png')
  p.close()
