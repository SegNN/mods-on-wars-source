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

 assert p.locator('.boot-spinner').is_visible()
 assert 'Запускаем лаунчер' in p.locator('[role=status]').inner_text()
 before=p.locator('.boot-spinner').evaluate('(e)=>getComputedStyle(e).transform')
 p.wait_for_timeout(150)
 after=p.locator('.boot-spinner').evaluate('(e)=>getComputedStyle(e).transform')
 assert before!=after
 p.screenshot(path=Path(__file__).with_name('launcher-loading.png'))
 p.evaluate('window.receive({config:{name:"Example",version:"1.20.1",loader:"Forge"},busy:false})')
 p.locator('.signin').wait_for()
 assert p.locator('.boot-spinner').count()==0
 print('Loading animation and transition to sign-in OK')
 b.close()
