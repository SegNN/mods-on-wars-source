package ivf.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RebMountClient {
   private static final Map<Integer, HumveeEntity> MOUNTED = new HashMap<>();
   private static Entity wrapped;

   private RebMountClient() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         MOUNTED.clear();
         wrapped = null;
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null) {
            for (Entity entity : level.entitiesForRendering()) {
               if (entity instanceof HumveeEntity vehicle && !vehicle.isRemoved()) {
                  int id = vehicle.rebEntityId();
                  if (id >= 0) {
                     Entity emitter = level.getEntity(id);
                     if (emitter != null) {
                        MOUNTED.put(id, vehicle);
                        BodyState root = VehicleWorld.get(level).rootIfPresent(vehicle);
                        if (root != null) {
                           Vec3 point = root.worldPoint(vehicle.rebLocal());
                           emitter.setPos(point.x(), point.y(), point.z());
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void before(Entity entity, double x, double y, double z, float partial, PoseStack stack) {
      if (!MOUNTED.isEmpty()) {
         HumveeEntity vehicle = MOUNTED.get(entity.getId());
         if (vehicle != null && !vehicle.isRemoved() && vehicle.poseBuffer.ready()) {
            BodyState root = VehicleWorld.get(vehicle.level()).rendered(vehicle, partial).snapshot().bodies().get(vehicle.rig().car().chassis().id());
            if (root != null) {
               Vec3 point = root.worldPoint(vehicle.rebLocal());
               net.minecraft.world.phys.Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
               stack.pushPose();
               wrapped = entity;
               stack.translate(point.x() - camera.x - x, point.y() - camera.y - y, point.z() - camera.z - z);
               Quat turn = root.rotation();
               stack.mulPose(new Quaternionf((float)turn.x(), (float)turn.y(), (float)turn.z(), (float)turn.w()));
            }
         }
      }
   }

   public static void after(Entity entity, PoseStack stack) {
      if (wrapped == entity) {
         wrapped = null;
         stack.popPose();
      }
   }
}
