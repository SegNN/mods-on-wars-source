"""Regenerate the selector images from the 3D models. Start Example on port 4880 first."""
from base64 import b64decode
from pathlib import Path
from playwright.sync_api import sync_playwright
import argparse

parser=argparse.ArgumentParser()
parser.add_argument('--url',default='http://127.0.0.1:4880')
parser.add_argument('--inspect',action='store_true',help='render alternative angles to checks')
args=parser.parse_args()
root=Path(__file__).resolve().parent
ui=root.parent/'backend/public/ui'
with sync_playwright() as pw:
    with pw.chromium.launch(args=['--enable-unsafe-swiftshader']) as browser:
        page=browser.new_page()
        errors=[]
        page.on('console',lambda msg:errors.append(msg.text) if msg.type=='error' else None)
        page.on('pageerror',lambda e: errors.append(str(e)))
        page.route('**/preview',lambda r:r.fulfill(status=200,content_type='text/html',body='<html><body></body></html>'))
        page.goto(args.url.rstrip('/')+'/preview')
        images=page.evaluate("""async inspect=>{
            const T=await import('/ui/three.module.min.js')
            const {model,poses}=await import('/ui/vehicles.js')
            const {lightStudio}=await import('/ui/garage.js')
            const renderer=new T.WebGLRenderer({alpha:true,antialias:true,preserveDrawingBuffer:true})
            const scene=new T.Scene(), camera=new T.OrthographicCamera(-1,1,1,-1,.1,80)
            lightStudio(scene,renderer)
            const results=[]
            for(const [id,pose] of poses.entries()){
                const m=model(id)
                scene.add(m)
                const views=inspect?[[-1.42,.09],[-3.14,.085],[.72,.47],[2.65,1.3]]:[pose]
                for(const [yaw,pitch] of views){
                    m.rotation.y=yaw
                    m.updateMatrixWorld(true)
                    camera.position.set(0,18*Math.sin(pitch),18*Math.cos(pitch))
                    camera.lookAt(0,0,0)
                    camera.updateMatrixWorld()
                    const bounds=new T.Box3()
                    m.traverse(n=>{
                        if(!n.isMesh)return
                        const tr=new T.Matrix4().multiplyMatrices(camera.matrixWorldInverse,n.matrixWorld)
                        bounds.union(new T.Box3().setFromBufferAttribute(n.geometry.attributes.position.clone().applyMatrix4(tr)))
                    })
                    const {min,max}=bounds,pad=.095
                    Object.assign(camera,{left:min.x-pad,right:max.x+pad,top:max.y+pad,bottom:min.y-pad})
                    camera.updateProjectionMatrix()
                    const width=inspect?350:640
                    renderer.setSize(width,Math.ceil(width*(camera.top-camera.bottom)/(camera.right-camera.left)))
                    renderer.render(scene,camera)
                    results.push(renderer.domElement.toDataURL('image/webp',.97).split(',')[1])
                }
                scene.remove(m)
                m.traverse(n=>n.geometry?.dispose())
            }
            renderer.dispose()
            return results
        }""",args.inspect)
        assert not errors,errors
        assert all(len(image)>3000 for image in images), "Empty render"
        for i,encoded in enumerate(images):
            if args.inspect:
                dest=root/f'angle-{i//4}-{i%4}.webp'
            else:
                key=['t72','btr80','mi8','ah1z','su25'][i]
                dest=ui/f'veh-{key}.webp'
            data=b64decode(encoded,validate=True)
            assert data[8:12]==b'WEBP'
            dest.write_bytes(data)
            print(dest.name,len(data))

