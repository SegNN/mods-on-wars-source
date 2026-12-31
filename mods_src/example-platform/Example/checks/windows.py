"""Visual review of the public views and account on the isolated Example test service."""
from playwright.sync_api import sync_playwright
from pathlib import Path
import base64, secrets
base="http://127.0.0.1:4970"
out=Path(__file__).parent
problems=[]
with sync_playwright() as pw:
    with pw.chromium.launch(args=['--enable-unsafe-swiftshader']) as b:
        p=b.new_page(viewport=dict(width=1280,height=880),reduced_motion="reduce")
        p.add_init_script("localStorage.setItem('winter','false')")
        p.set_default_timeout(6500)
        p.on("pageerror",lambda e:problems.append(str(e)))
        p.on("console",lambda m:problems.append(m.text[:180]) if m.type=="error" else None)
        cards=[]
        paths=['login','register','start','shop','news','status','stats','media','head','faq','rules','agreement','privacy','account','account/settings','account/purchases','account/coupons','account/support']
        for i,path in enumerate(paths):
            if path=="account":
                name="view"+secrets.token_hex(4)
                r=p.request.post(base+'/api/account/register',data=dict(name=name,email=name+'@example.invalid',password=secrets.token_hex(10)),headers={'Origin':base})
                assert r.ok,r.status
            p.goto(base+'/'+path)
            p.wait_for_selector('.l-foot',state='attached')
            p.evaluate('document.fonts.ready')
            p.wait_for_timeout(110)
            def capture():
                raw=p.screenshot(type="jpeg",quality=81)
                cards.append((path,base64.b64encode(raw).decode()))
            capture()
            if i<2 or path=='account':p.screenshot(path=out/(path+'-desktop.png'))
            p.set_viewport_size(dict(width=390,height=844))
            p.wait_for_timeout(60)
            capture()
            if i<2 or path=='account':p.screenshot(path=out/(path+'-mobile.png'))
            for w in [320,390,700,780,1080,1280]:
                p.set_viewport_size(dict(width=w,height=880))
                if p.evaluate('document.documentElement.scrollWidth>innerWidth'):problems.append((path,w))
        for mode in [0,1]:
            q=b.new_page(viewport=dict(width=1260,height=800))
            rows=''.join(f'<div>{path}<img src="data:image/jpeg;base64,{img}"></div>' for path,img in cards[mode::2])
            q.set_content('<style>body{display:grid;grid-template-columns:repeat('+str(6 if mode else 3)+',1fr);gap:4px;background:#28282a;color:white;font:14px sans-serif}img{width:100%;display:block}</style>'+rows)
            q.screenshot(path=out/('windows-mobile.png' if mode else 'windows.png'),full_page=True)
        print(problems)
        assert not problems,problems
