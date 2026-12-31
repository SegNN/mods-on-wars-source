"""Test the default badge with real pointer movement, including a winter round trip."""
from pathlib import Path
from playwright.sync_api import sync_playwright

out = Path(__file__).parent
errors = []
with sync_playwright() as pw:
    with pw.chromium.launch(args=['--enable-unsafe-swiftshader']) as browser:
        p = browser.new_page(viewport=dict(width=1280,height=820), reduced_motion='no-preference')
        p.set_default_timeout(6000)
        p.on('pageerror',lambda e: errors.append(str(e)))
        p.on('console',lambda m:errors.append(m.text) if m.type=='error' else None)
        p.clock.set_fixed_time('2026-07-14T09:00:00Z')
        p.goto('http://127.0.0.1:4880/')
        button=p.locator('.season')
        badge=p.locator('.emblem')
        canvas=badge.locator('.particle-mark.ready')
        def count():
            return canvas.evaluate("""c=>{
                const ctx=c.getContext('2d'), unit=c.width/32
                const sample=(x,y,w,h)=>{
                    const data=ctx.getImageData(x*unit,y*unit,w*unit,h*unit).data
                    let n=0
                    for(let i=3;i<data.length;i+=4) n+=data[i]/255
                    return Math.round(n)
                }
                return [sample(15,16,2,2),sample(0,0,32,8)]
            }""")
        for cycle in range(2):
            canvas.wait_for()
            p.wait_for_timeout(1450)
            assert button.get_attribute('aria-pressed')=='false'
            assert p.locator('.holiday-mark,.w-snow').count()==0
            assert canvas.count()==1
            base,edge=count()
            assert base>0 and edge==0,(base,edge)
            rect=badge.bounding_box()
            x=rect['x']+rect['width']/2
            y=rect['y']+rect['height']/2
            p.mouse.move(x,y)
            p.wait_for_timeout(190)
            middle,edge=count()
            assert middle<base*.3 and edge>0,(base,middle,edge)
            if not cycle:p.screenshot(path=out/'emblem-hover.png')
            p.wait_for_timeout(1000)
            assert count()[0]<base*.3
            p.mouse.move(60,140)
            p.wait_for_timeout(1250)
            restored,edge=count()
            assert abs(restored-base)<base*.05 and edge==0,(restored,base,edge)
            print('Hover, repulsion and return OK',cycle,base,middle,restored,flush=True)
            if not cycle:
                button.click()
                badge.locator('.holiday-mark.ready').wait_for()
                button.click()
        p.mouse.click(x,y)
        p.wait_for_timeout(190)
        assert count()[1]>0
        p.mouse.move(50,150)
        p.wait_for_timeout(1400)
        assert count()[1]==0
        p.screenshot(path=out/'emblem-restored.png')
        print('Click OK',flush=True)
        assert not errors,errors

