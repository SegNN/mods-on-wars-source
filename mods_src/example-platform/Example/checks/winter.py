from pathlib import Path
from playwright.sync_api import sync_playwright
base="http://127.0.0.1:4880/"
out=Path(__file__).parent
errors=[]
with sync_playwright() as pw:
    with pw.chromium.launch(args=['--enable-unsafe-swiftshader']) as browser:
        for w,h in [(1440,880),(390,844),(320,720),(768,920)]:
            p=browser.new_page(viewport=dict(width=w,height=h),has_touch=True,reduced_motion='no-preference' if w==1440 else 'reduce')
            p.set_default_timeout(7000)
            p.on("pageerror",lambda e: errors.append(str(e)))
            p.on("console",lambda m: errors.append(m.text[:300]) if m.type=="error" else None)
            p.clock.set_fixed_time('2026-12-30T12:00:00Z')
            p.goto(base)
            switch=p.locator('.season')
            switch.wait_for()
            assert switch.get_attribute('aria-pressed')=='true'
            p.wait_for_selector('.holiday-mark')
            p.evaluate('document.fonts.ready')
            p.wait_for_timeout(1450 if w==1440 else 350)
            p.screenshot(path=out/f'winter-{w}.png')
            frame=lambda sel:p.locator(sel).evaluate('n=>n.toDataURL()')
            badge=frame('.holiday-mark')
            snow=frame('.w-snow')
            p.wait_for_timeout(3400 if w==1440 else 180)
            print(w,'width',p.evaluate('document.documentElement.scrollWidth'),'snow caps',p.locator('.w-frost').count(),'errors',errors,flush=True)
            assert p.evaluate('document.documentElement.scrollWidth<=innerWidth')
            assert (badge!=frame('.holiday-mark'))==(w==1440)
            assert (snow!=frame('.w-snow'))==(w==1440)
            if w==1440:
                p.screenshot(path=out/'winter-tree.png')
                bounds=p.locator('.emblem').bounding_box()
                coverage='''c=>{const x=c.getContext('2d'), w=c.width,h=c.height;
                    const side=x.getImageData(0,0,w,Math.floor(h*.235)).data;
                    return side.some(v=>v>0)}'''
                logo=p.locator('.holiday-mark')
                assert not logo.evaluate(coverage)
                p.mouse.click(bounds['x']+bounds['width']/2,bounds['y']+bounds['height']/2)
                for _ in range(12):
                    p.wait_for_timeout(30)
                    if logo.evaluate(coverage): break
                else: raise AssertionError('No particles scattered')
                p.screenshot(path=out/'winter-scatter.png')
                p.mouse.move(30,150)
                p.wait_for_timeout(1450)
                assert not logo.evaluate(coverage)

            p.keyboard.press('2')
            p.wait_for_timeout(1650 if w==1440 else 360)
            p.screenshot(path=out/f'winter-garage-{w}.png')
            p.keyboard.press('1')
            p.wait_for_timeout(1580 if w==1440 else 140)
            switch.click()
            assert p.locator('.w-snow,.w-frost,.letter-cap,.holiday-mark').count()==0
            p.reload()
            switch.wait_for()
            assert switch.get_attribute('aria-pressed')=='false'
            switch.click()
            p.goto(base+'shop')
            p.wait_for_selector('.w-snow')
            assert switch.get_attribute('aria-pressed')=='true'
            p.close()
    assert not errors,errors

