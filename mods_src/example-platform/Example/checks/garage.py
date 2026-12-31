"""Visual smoke tests for the five interactive vehicles, controls and preview fallback."""
from pathlib import Path
from playwright.sync_api import sync_playwright,expect
root=Path(__file__).resolve().parent
url='http://127.0.0.1:4880/#garage'
errors=[]

def load(width,mode='reduce',fallback=False):
    p=browser.new_page(viewport=dict(width=width,height=820),has_touch=True,reduced_motion=mode)
    p.set_default_timeout(10000)
    p.on('pageerror',lambda e: errors.append(str(e)))
    p.on('console',lambda m:errors.append(m.text) if m.type=='error' else None)
    if fallback:
        p.add_init_script("""const context=HTMLCanvasElement.prototype.getContext
        HTMLCanvasElement.prototype.getContext=function(t,...args){
            return t==='webgl2'?null:context.call(this,t,...args)
        }""")
    p.add_init_script("localStorage.setItem('winter','false')")
    p.goto(url)
    p.wait_for_selector('.l-stage img' if fallback else '.l-stage canvas')
    p.evaluate('document.fonts.ready')
    p.wait_for_timeout(450)
    return p

def select(p,index):
    btn=p.locator('.f-vtabs button').nth(index)
    btn.click()
    expect(btn).to_have_attribute('aria-pressed','true')
    p.wait_for_function('document.querySelector(".l-stage img").naturalWidth===640')
    p.wait_for_timeout(280)

with sync_playwright() as pw:
    browser=pw.chromium.launch(args=['--enable-unsafe-swiftshader'])
    for w in [1280,390]:
        p=load(w)
        c=p.locator('.l-stage canvas')
        assert c.evaluate("c=>!!c.getContext('webgl2')")
        session=p.context.new_cdp_session(p)
        for i in [0,1,2,3,4]:
            select(p,i)
            box=c.bounding_box()
            assert box['y']<310 and box['y']+box['height']>100,box
            assert p.evaluate("document.documentElement.scrollWidth<=innerWidth")
            x=box['x']+box['width']*.52
            y=box['y']+box['height']*.51
            before=c.screenshot()
            if w==390:
                for kind,dx in [('touchStart',0),('touchMove',35),('touchMove',77),('touchEnd',None)]:
                    pts=[] if dx is None else [dict(x=x+dx,y=y)]
                    session.send('Input.dispatchTouchEvent',dict(type=kind,touchPoints=pts))
            else:
                p.mouse.move(x,y)
                p.mouse.down()
                p.mouse.move(x+184,y+44,steps=6)
                p.mouse.up()
            p.wait_for_timeout(160)
            after=c.screenshot()
            assert before!=after,(w,i,'unchanged canvas')
            assert c.evaluate("c=>c.getContext('webgl2').getError()===0")
            if w==1280 and i==2:
                p.locator('.season').evaluate('el=>el.click()')
                p.wait_for_timeout(250)
                winter=c.screenshot(path=root/'garage-winter.png')
                assert winter!=after
                p.locator('.season').evaluate('el=>el.click()')
                p.wait_for_timeout(250)
                assert c.screenshot()==after
        print(w,'all 5 vehicles, drag, WebGL OK',flush=True)
        p.close()
    p=load(1280,'no-preference')
    select(p,2)
    p.wait_for_timeout(1100)
    c=p.locator('.l-stage canvas')
    a=c.screenshot()
    p.wait_for_timeout(180)
    assert a!=c.screenshot()
    p.screenshot(path=root/'garage-final.png')
    p.close()
    p=load(768,fallback=True)
    for i in range(5):
        select(p,i)
        expect(p.locator('.l-stage img')).to_be_visible()
    p.close()
    print('Animation, winter and preview fallback OK',flush=True)
    assert not errors,errors
    print('No JS or console errors')

