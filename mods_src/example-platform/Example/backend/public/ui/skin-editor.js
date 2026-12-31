import {makeViewer} from "./skin-view.js";

export function atlas(pixels,face){
  const c=document.createElement("canvas");
  c.width=c.height=64;
  const g=c.getContext("2d");
  if(pixels){
    const rgba=Uint8ClampedArray.from(atob(pixels),ch=>ch.charCodeAt(0));
    // Match the server's opaque base layer.
    for(const [x,y,w,h] of [[0,0,32,16],[0,16,64,16],[16,48,32,16]])
      for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)rgba[(j*64+i)*4+3]=255;
    g.putImageData(new ImageData(rgba,64,64),0,0);
  }else{
    // Local preview of the account portrait when no skin has been uploaded.
    const fill=(color,...rect)=>{g.fillStyle=color;g.fillRect(...rect)};
    fill("#422e23",0,0,32,16);
    for(const x of [0,16])fill("#bd835c",x,13,8,3);
    g.drawImage(face,8,8);
    fill("#333e50",0,16,16,16);fill("#333e50",16,48,16,16);
    fill("#202029",0,29,16,3);fill("#202029",16,61,16,3);
    fill("#dadde1",0,31,16,1);fill("#dadde1",16,63,16,1);
    fill("#303137",16,16,24,16);
    fill("#202127",23,20,2,12);fill("#82818a",23,20,1,12);
    fill("#fa7809",22,20,4,2);fill("#ffc395",23,20,2,1);
    fill("#fa7809",25,23,2,2);
    for(const [u,v] of [[40,16],[32,48]]){
      fill("#37383f",u,v,16,16);fill("#fa7809",u,v+6,16,2);
      fill("#1c1c24",u,v+12,16,2);fill("#edb68b",u,v+14,16,2);
    }
  }
  return c;
}
export function side(texture,x,y){
  const c=document.createElement("canvas");c.width=c.height=8;
  const g=c.getContext("2d");
  for(const u of [x,x+32])g.drawImage(texture,u,y,8,8,0,0,8,8);
  return c;
}

export async function editor(area,initial,face,commit){
  const node=(tag,cls,text)=>{
    const item=document.createElement(tag);item.className=cls;
    if(text)item.textContent=text;
    return item;
  };
  const panel=node("section","pane skin-editor");panel.id="skin";
  const stage=node("div","skin-stage"), viewport=node("div","skin-preview");
  const arrows=node("div","skin-turn"), fields=node("div","skin-fields");
  const label=node("label","skin-upload");
  const file=node("input","skin-file");file.type="file";file.accept="image/png";
  file.setAttribute("aria-label","Скин PNG");
  const title=node("strong","","Выбрать PNG");
  const mark=node("span","skin-arrow","↑");
  mark.setAttribute("aria-hidden","true");
  label.append(file,mark,title,node("small","","64 × 64 пикселя · до 1 МБ"));
  const model=node("select","skin-model");
  model.setAttribute("aria-label","Модель персонажа");
  model.add(new Option("Обычные руки","default"));
  model.add(new Option("Узкие руки","slim"));
  const row=node("label","skin-choice","Модель персонажа");
  row.append(model);
  const buttons=node("div","skin-buttons");
  const save=node("button","f-btn","Сохранить скин");
  const reset=node("button","skin-clear","Сбросить скин");
  const status=node("p","skin-message");status.setAttribute("role","status");
  const say=(text,error=false)=>{status.textContent=text;status.classList.toggle("bad",error);};
  buttons.append(save,reset);
  stage.append(viewport,arrows);
  fields.append(node("h3","","Скин Minecraft"),label,row,buttons,status);
  panel.append(stage,fields);
  const render=await makeViewer(viewport,arrows);
  let saved=initial,draft=initial?.pixels,busy=false;
  model.value=initial?.model||"default";
  function enabled(){
    file.disabled=model.disabled=busy;
    save.disabled=busy||!draft||(saved?.pixels===draft&&saved?.model===model.value);
    reset.disabled=busy;reset.hidden=!saved;
  }
  function draw(){
    render(atlas(draft,face),model.value);enabled();
  }
  function sync(value){
    saved=value;draft=value?.pixels;model.value=value?.model||"default";
    file.value="";title.textContent=value?"Заменить PNG":"Выбрать PNG";
    say(value?"Скин виден всем игрокам.":"Сейчас показан пример с вашим аватаром.");
    draw();
  }
  model.onchange=()=>{draw();if(draft)say(save.disabled?"Скин виден всем игрокам.":"Проверьте модель и сохраните скин.")};
  async function load(f){
    if(!f||busy)return;
    busy=true;enabled();
    try{
      if(f.size>1048576||f.type!=="image/png")throw Error();
      const raw=new Uint8Array(await f.slice(0,24).arrayBuffer());
      const header=new DataView(raw.buffer);
      if(header.getUint32(0)!==0x89504e47||header.getUint32(4)!==0x0d0a1a0a||
         header.getUint32(16)!==64||header.getUint32(20)!==64)throw Error();
      const image=await createImageBitmap(f);
      try{
        if(image.width!==64||image.height!==64)throw Error();
        const c=node("canvas","");c.width=c.height=64;
        const ctx=c.getContext("2d");ctx.drawImage(image,0,0);
        draft=btoa(String.fromCharCode(...ctx.getImageData(0,0,64,64).data));
      }finally{image.close()}
      title.textContent=f.name;draw();
      say("Проверьте модель и сохраните скин.");
    }catch{say("Выберите PNG 64 × 64 пикселя до 1 МБ.",true)}
    finally{file.value="";busy=false;enabled()}
  }
  file.onchange=()=>load(file.files[0]);
  label.ondragover=e=>{e.preventDefault();label.classList.add("over")};
  label.ondragleave=()=>label.classList.remove("over");
  label.ondrop=e=>{e.preventDefault();label.classList.remove("over");load(e.dataTransfer.files[0])};
  async function write(remove){
    if(busy)return;
    busy=true;enabled();say("Сохраняем…");
    try{
      const data=remove?null:{pixels:draft,model:model.value};
      await commit(data);sync(data);
      say(remove?"Скин сброшен":"Скин сохранён. Лаунчер обновит голову автоматически.");
    }catch(e){say(e.message||"Не удалось сохранить скин.",true)}
    finally{busy=false;enabled()}
  }
  save.onclick=()=>write(false);reset.onclick=()=>write(true);
  area.prepend(panel);sync(initial);
  if(location.hash==="#skin")panel.scrollIntoView({block:"center"});
  return value=>{if(!busy&&save.disabled)sync(value)};
}