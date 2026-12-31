// All dimensions are in texels on the standard 64 x 64 player atlas.
const clamp=(v,a,b)=>Math.max(a,Math.min(v,b));
function boxes(slim){
  const arm=slim?3:4;
  return [
    // width, height, depth, center, base UV, outer UV, inflation, pose
    [8,8,8, 0,28,0, 0,0,32,0,.5,0],
    [8,12,4, 0,18,0, 16,16,16,32,.25,0],
    [arm,12,4, -4-arm/2-.55,18,0, 40,16,40,32,.25,-.09],
    [arm,12,4, 4+arm/2+.55,18,0, 32,48,48,48,.25,.09],
    [4,12,4, -2.12,6,.24, 0,16,0,32,.25,-.015],
    [4,12,4, 2.12,6,-.24, 16,48,0,48,.25,.015]
  ];
}
// BoxGeometry face order +X, -X, +Y, -Y, +Z, -Z.
function faces(u,v,w,h,d){
  return [[u+d+w,v+d,d,h],[u,v+d,d,h],[u+d,v,w,d],[u+d+w,v+d,w,-d],
          [u+d,v+d,w,h],[u+2*d+w,v+d,w,h]];
}
function geometry(slim,add){
  for(const [w,h,d,x,y,z,u,v,a,b,inflate,tilt] of boxes(slim)){
    for(const outer of [false,true]){
      const pad=outer?2*inflate:0;
      add([w+pad,h+pad,d+pad],[x,y-16,z],tilt,faces(outer?a:u,outer?b:v,w,h,d),outer);
    }
  }
}

function webglViewer(T,holder,canvas,context){
  const renderer=new T.WebGLRenderer({canvas,context,alpha:true,antialias:true});
  renderer.setPixelRatio(Math.min(2,window.devicePixelRatio||1));
  const scene=new T.Scene(),player=new T.Group();
  const camera=new T.PerspectiveCamera(30,1,1,180);
  const light=new T.DirectionalLight(0xfff6e8,1.56);
  light.position.set(-4,8,6);
  const edge=new T.DirectionalLight(0xffcc98,1);
  edge.position.set(6,4,-5);
  scene.add(player,new T.HemisphereLight(0xffffff,0xd3cdd5,1.95),light,edge);
  const texture=new T.CanvasTexture(document.createElement("canvas"));
  texture.colorSpace=T.SRGBColorSpace;
  texture.magFilter=texture.minFilter=T.NearestFilter;
  texture.generateMipmaps=false;
  const solid=new T.MeshLambertMaterial({map:texture});
  const outer=new T.MeshLambertMaterial({map:texture,alphaTest:.02,transparent:true});
  let yaw=0,pitch=0;
  function paint(){
    player.rotation.set(pitch,yaw,0,"XYZ");
    renderer.render(scene,camera);
  }
  function resize(){
    const width=holder.clientWidth,height=holder.clientHeight;
    if(!width||!height)return;
    renderer.setSize(width,height,false);
    camera.aspect=width/height;
    camera.position.z=Math.max(77,51/camera.aspect);
    camera.updateProjectionMatrix();paint();
  }
  const observer=new ResizeObserver(resize);
  observer.observe(holder);resize();
  return {
    set(src,slim){
      for(const m of player.children)m.geometry.dispose();
      player.clear();
      texture.image=src;texture.needsUpdate=true;
      geometry(slim,(size,position,tilt,rects,layer)=>{
        const box=new T.BoxGeometry(...size),uv=box.attributes.uv;
        rects.forEach(([left,top,width,height],i)=>{
          for(let j=0;j<4;j++)uv.setXY(i*4+j,(left+(j%2)*width)/64,1-(top+(j>>1)*height)/64);
        });
        const mesh=new T.Mesh(box,layer?outer:solid);
        mesh.position.set(...position);mesh.rotation.z=tilt;
        player.add(mesh);
      });
      paint();
    },
    rotate(y,p){yaw=y;pitch=p;paint()}
  };
}

// A second 3D renderer for browsers without GPU acceleration.
function cssViewer(holder){
  const rig=document.createElement("div");
  rig.className="skin-rig";holder.append(rig);
  const scale=()=>rig.style.fontSize=Math.min(holder.clientHeight/40,holder.clientWidth/26)+"px";
  new ResizeObserver(scale).observe(holder);scale();
  return {
    set(src,slim){
      rig.replaceChildren();
      geometry(slim,([w,h,d],[x,y,z],tilt,rects)=>{
        const group=document.createElement("div");
        group.style.transform="translate3d("+x+"em,"+(-y)+"em,"+z+"em) rotateZ("+(-tilt)+"rad)";
        rig.append(group);
        const sizes=[[d,h,w],[d,h,w],[w,d,h],[w,d,h],[w,h,d],[w,h,d]];
        const angles=["rotateY(90deg)","rotateY(-90deg)","rotateX(90deg)","rotateX(-90deg)","","rotateY(180deg)"];
        rects.forEach(([u,v,sw,sh],i)=>{
          const c=document.createElement("canvas"),[a,b,depth]=sizes[i];
          c.width=sw;c.height=Math.abs(sh);
          const ctx=c.getContext("2d");
          if(sh<0){ctx.translate(0,-sh);ctx.scale(1,-1);}
          ctx.drawImage(src,u,Math.min(v,v+sh),sw,Math.abs(sh),0,0,sw,Math.abs(sh));
          Object.assign(c.style,{width:a+"em",height:b+"em",left:-a/2+"em",top:-b/2+"em",
            filter:"brightness("+[.83,.77,1.1,.64,1,.92][i]+")",
            transform:angles[i]+" translateZ("+depth/2+"em)"});
          group.append(c);
        });
      });
    },
    rotate(y,p){rig.style.transform="rotateX("+(-p)+"rad) rotateY("+y+"rad)"}
  };
}

export async function makeViewer(holder,controls){
  const canvas=document.createElement("canvas");
  let renderer;
  try{
    const context=canvas.getContext("webgl2",{alpha:true,antialias:true});
    if(context){
      const T=await import("./three.module.min.js");
      renderer=webglViewer(T,holder,canvas,context);
      holder.append(canvas);
    }
  }catch(e){console.warn("3D",e.message)}
  renderer??=cssViewer(holder);
  let yaw=-.42,pitch=.12,drag=null;
  const paint=()=>renderer.rotate(yaw,pitch);
  const turn=angle=>{yaw+=angle;paint()};
  const reset=()=>{yaw=-.42;pitch=.12;paint()};
  holder.tabIndex=0;
  holder.setAttribute("aria-label","Поворот персонажа мышью, пальцем или клавишами со стрелками");
  holder.onpointerdown=e=>{
    if(e.button!==0||drag)return;
    holder.setPointerCapture(e.pointerId);
    drag={id:e.pointerId,x:e.clientX,y:e.clientY,yaw,pitch};
  };
  holder.onpointermove=e=>{
    if(drag?.id!==e.pointerId)return;
    yaw=drag.yaw+(e.clientX-drag.x)*.017;
    pitch=clamp(drag.pitch+(e.clientY-drag.y)*.009,-.65,.65);
    paint();
  };
  holder.onlostpointercapture=holder.onpointercancel=holder.onpointerup=e=>{
    if(drag?.id===e.pointerId)drag=null;
  };
  const handlers={ArrowLeft:()=>turn(-Math.PI/8),ArrowRight:()=>turn(Math.PI/8),
    ArrowUp:()=>{pitch=clamp(pitch-.1,-.65,.65);paint()},
    ArrowDown:()=>{pitch=clamp(pitch+.1,-.65,.65);paint()},Home:reset};
  holder.onkeydown=e=>{if(handlers[e.key]){e.preventDefault();handlers[e.key]();}};
  for(const [label,symbol,fn] of [["Повернуть влево","↶",()=>turn(-Math.PI/4)],["Сбросить ракурс","⟲",reset],["Повернуть вправо","↷",()=>turn(Math.PI/4)]]){
    const button=document.createElement("button");
    button.type="button";button.title=label;button.setAttribute("aria-label",label);
    button.textContent=symbol;button.onclick=fn;controls.append(button);
  }
  reset();
  return (texture,model)=>renderer.set(texture,model==="slim");
}