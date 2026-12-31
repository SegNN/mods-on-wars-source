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
 pixels=json.loads(Path(__file__).with_name('avatar-test.json').read_text())
 p.evaluate('window.receive({user:"JoonYong",busy:false})')
 p.evaluate('a=>window.receive({avatar:a,avatarOwner:"JoonYong"})',pixels)
 p.locator('.l-me canvas').wait_for()
 assert p.locator('.l-me canvas').evaluate('c=>Array.from(c.getContext("2d").getImageData(0,0,8,8).data)')==pixels
 p.wait_for_timeout(900)
 p.locator('.l-me').screenshot(path=Path(__file__).with_name('launcher-avatar.png'))
 p.locator('.l-me').click()
 p.locator('.player-profile canvas').wait_for()
 p.evaluate('window.receive({user:"OtherPlayer",busy:false})')
 p.evaluate('a=>window.receive({avatar:a,avatarOwner:"JoonYong"})',pixels)
 assert not p.locator('.l-me canvas').count()
 p.evaluate('a=>window.receive({avatar:a,avatarOwner:"OtherPlayer"})',pixels)
 p.locator('.l-me canvas').wait_for()
 p.evaluate('window.receive({avatar:null,avatarOwner:"OtherPlayer"})')
 p.locator('.l-me img').wait_for()
 print('Launcher current head, profile, account switch and removal OK')
