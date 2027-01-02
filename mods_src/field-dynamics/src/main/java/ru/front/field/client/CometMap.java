package ru.front.field.client;

import com.flpv.client.FLPVClientData;
import com.flpv.client.kpk.TabletMapWindow;
import com.flpv.data.MapMarker;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import ru.front.field.CometRig;

/** Embeds the original map renderer, shared plans, markers and ally positions in the vehicle console. */
public final class CometMap {
    private final TabletMapWindow map=new TabletMapWindow(()->Minecraft.getInstance().setScreen(null));
    private final Map<String,Field> fields=new HashMap<>();
    private final List<Method> painters=new ArrayList<>();
    private final Constructor<?> graphics;
    private boolean centered,failed;
    private long stamp;
    private int x,y,w,h;
    private boolean dragging;
    public CometMap(){
        try{
            var type=Class.forName("com.flpv.client.kpk.MapGfx");
            graphics=type.getDeclaredConstructor(Matrix4f.class);graphics.setAccessible(true);
            for(String name:List.of("drawMap","drawFog","drawZones","drawGrid","drawUnexplored","drawRoute","drawBases","drawZoneIcons","drawPmcZones","drawHousing","drawMarkers","drawPlan","drawWeedRoute","drawSupplies","drawUgonki","drawConvoys","drawCapturePoints","drawPlayers")){
                var method=TabletMapWindow.class.getDeclaredMethod(name,type);method.setAccessible(true);painters.add(method);
            }
        }catch(ReflectiveOperationException e){throw new IllegalStateException("KPK map API mismatch",e);}
    }
    public static void open(CometRig rig){Minecraft.getInstance().setScreen(new CometConsole(rig));}
    private Field field(String name)throws ReflectiveOperationException{
        var f=fields.get(name);if(f==null){f=TabletMapWindow.class.getDeclaredField(name);f.setAccessible(true);fields.put(name,f);}return f;
    }
    private void set(String name,Object value)throws ReflectiveOperationException{field(name).set(map,value);}
    private double value(String name)throws ReflectiveOperationException{return ((Number)field(name).get(map)).doubleValue();}
    public boolean ready(){try{return !failed&&Boolean.TRUE.equals(field("viewReady").get(map));}catch(ReflectiveOperationException e){return false;}}
    public boolean inside(double mx,double my){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
    public double scale(){try{return value("scale");}catch(ReflectiveOperationException e){return 1;}}
    public double worldX(double mx){try{return value("centerX")+(mx-x-w/2d-value("snapX"))/scale();}catch(ReflectiveOperationException e){return Double.NaN;}}
    public double worldZ(double my){try{return value("centerZ")+(my-y-h/2d-value("snapY"))/scale();}catch(ReflectiveOperationException e){return Double.NaN;}}
    public double screenX(double wx){try{return x+w/2d+(wx-value("centerX"))*scale()+value("snapX");}catch(ReflectiveOperationException e){return x;}}
    public double screenY(double wz){try{return y+h/2d+(wz-value("centerZ"))*scale()+value("snapY");}catch(ReflectiveOperationException e){return y;}}
    public MapMarker nearest(double wx,double wz){return FLPVClientData.markers().stream().filter(m->Math.hypot(m.x()-wx,m.z()-wz)*scale()<12).min(Comparator.comparingDouble(m->Math.hypot(m.x()-wx,m.z()-wz))).orElse(null);}
    public void render(GuiGraphics g,int x,int y,int w,int h,int mx,int my){
        this.x=x;this.y=y;this.w=w;this.h=h;
        var mc=Minecraft.getInstance();long now=System.nanoTime();float dt=stamp==0?.016f:(float)Math.min(.1,(now-stamp)*1e-9);stamp=now;
        if(failed){g.drawCenteredString(mc.font,"Ошибка карты · журнал клиента",x+w/2,y+h/2,0xffffa080);return;}
        g.flush();g.enableScissor(x,y,x+w,y+h);
        try{
            set("width",(float)w);set("height",(float)h);set("densityX",1f);set("densityY",1f);
            set("unit",Math.max(.35f,Math.min(w/990f,h/510f)));set("module",1f);
            map.render(g,mx-x,my-y,dt);
            if(ready()){
                if(!centered){set("scale",Math.max(.35,w/640d));set("targetScale",Math.max(.35,w/640d));centered=true;}
                var matrix=new Matrix4f(g.pose().last().pose()).translate(x,y,0);
                set("matrix",matrix);var gfx=graphics.newInstance(matrix);
                com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,1);
                for(var painter:painters)painter.invoke(map,gfx);
            }else g.drawCenteredString(mc.font,"Загрузка карты…",x+w/2,y+h/2,0xffd0d5be);
        }catch(ReflectiveOperationException|RuntimeException e){failed=true;org.slf4j.LoggerFactory.getLogger(CometMap.class).error("Vehicle KPK rendering",e);}
        finally{com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();g.disableScissor();}
    }
    public boolean press(double mx,double my,int button){if(button==1&&inside(mx,my)&&ready()){dragging=true;return true;}return false;}
    public boolean drag(double mx,double my,int button,double dx,double dy){
        if(!dragging||button!=1)return false;
        try{set("centerX",value("centerX")-dx/scale());set("centerZ",value("centerZ")-dy/scale());}catch(ReflectiveOperationException e){failed=true;}
        return true;
    }
    public boolean release(int button){if(button==1&&dragging){dragging=false;return true;}return false;}
    public boolean scroll(double mx,double my,double delta){return inside(mx,my)&&map.mouseScrolled(mx-x,my-y,delta);}
    public void center(CometRig rig){try{set("centerX",rig.getX());set("centerZ",rig.getZ());}catch(ReflectiveOperationException e){failed=true;}}
}
