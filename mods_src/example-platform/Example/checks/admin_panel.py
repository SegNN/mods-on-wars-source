from pathlib import Path
import tempfile,subprocess,os,shutil,sqlite3,time
from playwright.sync_api import sync_playwright
base='http://127.0.0.1:4986'
with tempfile.TemporaryDirectory() as d:
 p=Path(d)
 shutil.copytree(Path(__file__).resolve().parents[1]/'backend',p/'backend',ignore=shutil.ignore_patterns('node_modules'))
 shutil.copytree(Path(__file__).resolve().parents[1]/'launcher/assets/fonts',p/'launcher/assets/fonts')
 env=dict(os.environ,LOCALAPPDATA=d,EXAMPLE_PORT='4986')
 subprocess.check_call(['node','backend/keys.mjs','--init'],env=env,cwd=d)
 server=subprocess.Popen(['node','backend/server.mjs'],env=env,cwd=d)
 try:
  with sync_playwright() as pw:
   b=pw.chromium.launch()
   page=b.new_page()
   page.on('pageerror',lambda e: print(e))
   r=page.request
   assert r.get(base+'/api/admin').status==403
   headers={'Origin':base}
   assert r.post(base+'/api/account/register',data=dict(name='ExampleQA',email='adminqa@example.invalid',password='Example12345'),headers=headers).ok
   for url in ('/admin','/admin.js','/api/admin','/api/staff/support'):
    assert r.get(base+url).status==403
   db=sqlite3.connect(p/'ExampleAdmin/accounts.sqlite')
   db.execute("UPDATE players SET is_admin=1 WHERE name='ExampleQA'")
   db.commit()
   page.goto(base+'/account')
   page.get_by_text('Панель администратора',exact=True).click(timeout=5000)
   page.wait_for_selector('#editor',timeout=4000)
   page.set_default_timeout(4000)
   errors=[]
   page.on('pageerror',lambda e: errors.append(str(e)))
   page.on('response',lambda r: errors.append(r.url) if r.status>=400 else None)
   out=Path(__file__).parent
   def tab(name):
    if page.locator('#sections').is_visible():page.locator('#sections').click()
    page.locator('[data-tab='+name+']').click()
    page.wait_for_selector('[data-group='+name+']')
   for w in [1400,390,320,768,1024]:
    page.set_viewport_size(dict(width=w,height=920))
    for key in ['project','server','build','news','pages','media','faq','socials','stats','support']:
     tab(key)
     if key=='support':page.wait_for_selector('.chips button')
     page.evaluate('document.fonts.ready')
     assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'),(w,key)
     if w in [390,1400] and key in ['project','support','news']:
      page.screenshot(path=out/('admin-'+key+'-'+str(w)+'.png'))
   tab("project")
   page.fill('[data-key=name]','TestName')
   assert page.locator('.scene h3').inner_text()=='TestName'
   tab('news')
   page.get_by_text('Добавить новость',exact=True).click()
   page.locator('[data-key=title]').first.fill('Тестовая новость')
   page.locator('[data-key=content]').first.fill('Проверка редактора')
   tab('socials')
   page.locator('#content input').first.fill('https://example.org')
   page.locator('#save').click()
   page.wait_for_selector('output:has-text("Изменения сохранены")')
   obj=r.get(base+'/api/admin').json()
   assert obj['name']=='TestName' and obj['news'][0]['title']=='Тестовая новость' and obj['socials'][0]=='https://example.org'
   tab('support')
   page.fill('[placeholder="Ник игрока"]','ExampleQA')
   page.fill('[placeholder="Количество FP"]','50')
   page.get_by_text('Начислить',exact=True).click()
   page.wait_for_selector('output:has-text("пополнен")')
   assert r.get(base+'/api/account/profile').json()['coins']==50
   page.locator('textarea').first.fill('Ответ поддержки')
   page.get_by_text('Ответить',exact=True).first.click()
   page.wait_for_selector('.reply:has-text("Ответ поддержки")')
   page.on("dialog",lambda d:d.accept())
   page.get_by_text("Закрыть обращение",exact=True).first.click()
   page.wait_for_selector('article:has-text("Закрыто"):has-text("Ответ поддержки")')
   assert not errors,errors
   local=b.new_page()
   local.goto("http://127.0.0.1:4987")
   local.fill('#code',(p/'ExampleAdmin/admin-code.txt').read_text().strip())
   local.click('#login button')
   local.wait_for_selector('#editor')
   print('50 layout checks and admin save, support, credit and local mode OK')
   assert r.get(base+'/api/staff/support').ok
   project=r.get(base+'/api/admin').json()
   resp=r.put(base+'/api/admin',headers=headers,data=project)
   assert resp.ok,resp.text()
   db.execute("UPDATE players SET is_admin=0 WHERE name='ExampleQA'")
   db.commit()
   db.close()
   assert r.get(base+'/api/admin').status==403
   print('Guest, player, admin, save, support, revocation OK')
 finally:
  if "db" in locals():db.close()
  server.terminate()
  server.wait()
