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
 p.set_viewport_size(dict(width=1920,height=1030))
 p.locator('.signin .enter').click()
 assert 'Введи ник' in p.locator('[role=alert]').inner_text()
 p.wait_for_timeout(1700)
 p.screenshot(path=Path(__file__).with_name('launcher-signin.png'))
 p.set_viewport_size(dict(width=1100,height=740))
 p.wait_for_timeout(1700)
 p.screenshot(path=Path(__file__).with_name('launcher-small.png'))
 p.locator('#identity').fill('ExampleQA')
 p.locator('#secret').fill('Example12345')
 p.locator('.peek').click()
 assert p.locator('#secret').get_attribute('type')=='text'
 p.locator('.signin button[type=submit]').click()
 assert p.evaluate('window.sent.op')=='login'
 assert p.evaluate('window.sent.data.remember')
 assert not p.locator('#secret').input_value()
 p.evaluate('window.receive({user:"ExampleQA",busy:false})')
 p.locator('.device-overlay').wait_for(state='detached')
 p.wait_for_timeout(550)
 p.locator('.h-play:enabled').click()
 assert p.evaluate("window.sent.op")=="run"
 print('Login and run commands OK')

 p.evaluate('''() => {
   Object.defineProperty(navigator,'clipboard',{value:{writeText:async t=>{window.copied=t}},configurable:true});
   window.receive({phase:'Загрузка сборки'});
   window.receive({operation:'run',error:'Сбой загрузки. Сервер не ответил за 60 секунд.'});
   window.receive({busy:false});
   window.receive({status:'Операция завершена'});
 }''')
 n=p.locator('.failure-notice')
 n.wait_for()
 p.wait_for_timeout(1200)
 assert n.is_visible() and 'Загрузка сборки' in n.inner_text()
 p.screenshot(path=Path(__file__).with_name('error-notice.png'))
 n.locator('.failure-copy').click()
 assert "Сбой загрузки" in p.evaluate("window.copied")
 assert 'Загрузка сборки' in p.evaluate('window.copied')
 p.evaluate('''() => {
    window.receive({phase:'Запуск Minecraft'});
    window.receive({operation:'run',error:'Error: C:\\\\Users\\\\PrivateName\\\\test token=12345678'});
    window.receive({busy:false});
    Object.defineProperty(navigator,'clipboard',{value:undefined});
    document.execCommand=()=>false;
 }''')
 p.set_viewport_size(dict(width=940,height=620))
 n.locator('.failure-copy').click()
 report=n.locator('textarea.manual').input_value()
 assert 'PrivateName' not in report and '12345678' not in report and 'Запуск Minecraft' in report
 n.locator('.failure-close').click()
 n.wait_for(state='detached')
 print('Notice persistence, clipboard, redaction, manual copy and close OK')
