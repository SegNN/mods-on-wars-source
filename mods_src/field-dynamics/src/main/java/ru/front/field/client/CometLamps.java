package ru.front.field.client;

import ivf.forge.client.light.LightScene;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import ru.front.field.CometRig;

/** Submit to the same IVF light budget, beam projector, shadows and volumetric cone renderer. */
public final class CometLamps {
    private static final List<Vec3> ORIGINS=List.of(new Vec3(-1.267,1.269,4.145),new Vec3(1.267,1.269,4.145));
    private static final Map<CometRig,Fade> FADES=new WeakHashMap<>();
    private static final class Fade {float value;long nanos;}
    public static long submitted;
    public static void collect(RenderLevelStageEvent event){
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        long now=System.nanoTime();
        var camera=event.getCamera().getPosition();
        for(var entity:mc.level.entitiesForRendering()){
            if(!(entity instanceof CometRig rig)||rig.chassis==null||rig.isRemoved()||rig.distanceToSqr(camera)>40000)continue;
            var fade=FADES.computeIfAbsent(rig,e->new Fade());
            double dt=Math.min(.25,Math.max(0,(now-fade.nanos)*1e-9));fade.nanos=now;
            fade.value=(float)Math.max(0,Math.min(1,fade.value+(rig.lights()?9:-4)*dt));
            if(fade.value<.003)continue;
            var root=rig.chassis.rendered(rig.chassis.car.chassis().id(),event.getPartialTick());
            submitted++;
            LightScene.external(rig,root,ORIGINS,rig.highBeam(),fade.value,camera.x,camera.y,camera.z,event);
        }
    }
}
