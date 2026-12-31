import json,mimetypes
from pathlib import Path
from playwright.sync_api import sync_playwright
base=Path(__file__).resolve().parents[1]/'launcher'
def serve(r):
 path=r.request.url.split('local.test/')[1].split('?')[0] or 'index.html'
 f=(base/'src/ui'/path)
 if not f.exists():f=base/'assets'/path
 if not f.is_file():return r.abort()
 r.fulfill(body=f.read_bytes(),content_type='application/javascript' if path.endswith('.js') else mimetypes.guess_type(path)[0] or 'application/octet-stream')
with sync_playwright() as pw:
 b=pw.chromium.launch()
 p=b.new_page(viewport=dict(width=1100,height=740))
 p.set_default_timeout(5000)
 p.route("http://local.test/**",serve)
 p.on('pageerror',lambda e: print(e))
 p.add_init_script('window.ipc={postMessage:s=>{window.sent=JSON.parse(s)}}')
 p.goto('http://local.test/')
 p.wait_for_timeout(400)
 s=json.loads((base/'server.json').read_text(encoding="utf-8-sig"))
 s.update(url='https://31-77-120-180.sslip.io/api/build',hash='a'*64)
 p.evaluate('s=>window.receive({config:s,ready:false,busy:false})',s)
 p.evaluate('window.receive({user:"ExampleQA",busy:false})')
 p.locator('.h-play:enabled').click()
 p.evaluate('window.receive({phase:"Проверка целостности сборки",checked:1,count:9271})')
 for width,height in [(1920,1030),(1100,740),(1536,824),(940,620),(2560,1440),(3440,1440)]:
  p.set_viewport_size(dict(width=width,height=height))
  p.wait_for_timeout(1450)
  rects=p.evaluate("""() => Object.fromEntries(['.app','.app-field canvas','.h-stage','h1','.h-run','.h-run-foot','.l-bar'].map(s=>{
    const r=document.querySelector(s)?.getBoundingClientRect()
    return [s,r&&[r.x,r.y,r.width,r.height].map(Math.round)]
  }))""")
  assert abs(rects['.app'][3]-height)<=1, rects
  for selector in ('.h-stage','h1','.h-run','.h-run-foot','.l-bar'):
   x,y,w,h=rects[selector]
   assert x>=-1 and y>=-1 and x+w<=width+2 and y+h<=height+2, (width,selector,rects)
  assert abs(rects['.h-stage'][0]+rects['.h-stage'][2]/2-width/2)<=2
  print(width,rects,flush=True)
  if width==1920:
   p.screenshot(path=Path(__file__).with_name('launcher-max.png'))
 b.close()
