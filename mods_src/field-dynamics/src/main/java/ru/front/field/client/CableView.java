package ru.front.field.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.front.field.FieldDynamics;
import ru.front.field.FieldNetwork.Line;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class CableView {
    private record Cable(int lead,long ends){}
    private static final HashMap<Integer,Cable> LINES=new HashMap<>();
    public static void accept(Line l){
        var level=Minecraft.getInstance().level;
        if(l.lead()<0||level==null)LINES.remove(l.tow());
        else LINES.put(l.tow(),new Cable(l.lead(),level.getGameTime()+22));
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){LINES.clear();}
    private static Vec3 at(Entity e,float pt){
        return e.getPosition(pt).add(0,Math.max(.38,Math.min(1.05,e.getBbHeight()*.42)),0);
    }
    private static void point(VertexConsumer out,PoseStack.Pose pose,Vec3 p,Vec3 dir){
        out.vertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z).color(110,98,72,255)
            .normal(pose.normal(),(float)dir.x,(float)dir.y,(float)dir.z).endVertex();
    }
    @SubscribeEvent public static void draw(RenderLevelStageEvent e){
        if(LINES.isEmpty()||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        var mc=Minecraft.getInstance();var l=mc.level;if(l==null)return;
        LINES.values().removeIf(x->x.ends<l.getGameTime());
        var buffer=mc.renderBuffers().bufferSource();var type=RenderType.lines();var out=buffer.getBuffer(type);
        var pose=e.getPoseStack().last();Vec3 eye=e.getCamera().getPosition();
        LINES.forEach((id,line)->{
            Entity a=l.getEntity(id),b=l.getEntity(line.lead);if(a==null||b==null)return;
            Vec3 from=at(a,e.getPartialTick()).subtract(eye),to=at(b,e.getPartialTick()).subtract(eye);
            if(from.distanceToSqr(to)>400)return;
            Vec3 prev=from;
            for(int i=1;i<=16;i++){
                double t=i/16d;
                Vec3 end=from.lerp(to,t).add(0,-.7*t*(1-t),0),dir=end.subtract(prev).normalize();
                point(out,pose,prev,dir);point(out,pose,end,dir);prev=end;
            }
        });
        buffer.endBatch(type);
    }
}
