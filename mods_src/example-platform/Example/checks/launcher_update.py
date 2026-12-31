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
 p.locator('#identity').wait_for()
 assert p.evaluate("""() => ['contextmenu','mousedown','mouseup','pointerdown','pointerup','auxclick'].every(type=>!document.querySelector('#identity').dispatchEvent(new MouseEvent(type,{bubbles:true,cancelable:true,button:2})))""")
 assert p.evaluate("""() => !window.dispatchEvent(new KeyboardEvent('keydown',{key:'F12',cancelable:true}))""")
 p.evaluate('window.receive({user:"ExampleQA",busy:false})')
 p.locator('.l-tabs').get_by_text('Настройки').click()
 assert p.locator('.set-nav button').count()==3
 p.locator('.set-nav').get_by_text('Файлы').click()
 p.get_by_text('Открыть папку игры',exact=False).click()
 assert p.evaluate("window.sent.op")=="gamefolder"
 p.wait_for_timeout(450)
 p.screenshot(path=Path(__file__).with_name('launcher-files.png'))
 p.get_by_text('Проверить целостность сборки').click()
 assert p.evaluate("window.sent.op")=="verify"
 for text in ['Скачивание сборки','Обновление сборки','Восстановление сборки']:
  p.evaluate("t=>window.receive({transfer:t,bytes:0,total:100})",text)
  p.evaluate("window.receive({bytes:50,total:100,speed:5})")
  p.get_by_text(text,exact=True).first.wait_for()
 p.evaluate("window.receive({outdated:true})")
 p.locator('.update-warning').wait_for()
 assert not p.locator('.h-play,.signin,.set-nav').count()
 p.screenshot(path=Path(__file__).with_name('launcher-update.png'))
 p.get_by_text('сайта',exact=True).click()
 assert p.evaluate("window.sent.op")=="site"
 p.evaluate("window.receive({user:'ExampleQA',busy:false})")
 assert not p.locator('.h-play,.signin,.set-nav').count()
 print('Right click, keyboard, Files, download states, update lock and website OK')
