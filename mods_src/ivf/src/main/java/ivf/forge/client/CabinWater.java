package ivf.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.CrewAir;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.WaterColumns;
import ivf.forge.vehicle.WinterGround;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent.OverlayType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class CabinWater {
   private static final double OVER = 0.12;
   private static final double EYE = 0.1;
   private static WaterColumns columns;
   private static Level of;
   private static final Map<Entity, double[]> PLANS = new WeakHashMap<>();

   private CabinWater() {
   }

   static void draw(Entity entity, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, Vec3 camera, MultiBufferSource buffers) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null
         && mc.player.getVehicle() == entity
         && mc.options.getCameraType().isFirstPerson()
         && !IrisCompat.shadowPass()
         && CrewAir.sealed(mc.player)) {
         Vec3[] hubs;
         String body;
         if (entity instanceof HumveeEntity h) {
            hubs = h.wheelHubs();
            body = h.rig().car().chassis().id();
         } else {
            if (!(entity instanceof Bmp2Entity b)) {
               return;
            }

            hubs = b.wheelHubs();
            body = b.rig().hull().id();
         }

         BodyState hull = frame.snapshot().bodies().get(body);
         if (hull != null && hubs.length != 0) {
            if (columns == null || of != entity.level()) {
               of = entity.level();
               columns = new WaterColumns(of);
            }

            double surface = columns.surface(camera.x(), camera.z(), hull.position().y() - 0.5);
            if (Double.isFinite(surface)) {
               double y = Math.min(surface + 0.12, camera.y() - 0.1);
               if (!(y < surface + 0.01)) {
                  double[] plan = PLANS.computeIfAbsent(entity, e -> plan(e, hubs));
                  VertexConsumer out = buffers.getBuffer(RenderType.waterMask());
                  Matrix4f pose = stack.last().pose();
                  double[] x = new double[]{plan[0], plan[1], plan[1], plan[0]};
                  double[] z = new double[]{plan[2], plan[2], plan[3], plan[3]};

                  for (int turn = 0; turn < 2; turn++) {
                     for (int i = 0; i < 4; i++) {
                        int k = turn == 0 ? i : 3 - i;
                        Vec3 at = hull.worldPoint(new Vec3(x[k], hubs[0].y(), z[k]));
                        out.vertex(pose, (float)(at.x() - anchor.x()), (float)(y - anchor.y()), (float)(at.z() - anchor.z())).endVertex();
                     }
                  }
               }
            }
         }
      }
   }

   private static double[] plan(Entity entity, Vec3[] hubs) {
      try {
         WinterGround.Footprint f = WinterGround.footprint(entity);
         if (f != null) {
            return f.plan();
         }
      } catch (RuntimeException var12) {
      }

      double side = 0.0;
      double back = Double.POSITIVE_INFINITY;
      double front = Double.NEGATIVE_INFINITY;

      for (Vec3 hub : hubs) {
         side = Math.max(side, Math.abs(hub.x()));
         back = Math.min(back, hub.z());
         front = Math.max(front, hub.z());
      }

      return new double[]{-side - 0.1, side + 0.1, back - 0.5, front + 0.5};
   }

   @SubscribeEvent
   public static void eyes(RenderBlockScreenEffectEvent event) {
      if (event.getOverlayType() == OverlayType.WATER && event.getPlayer().isPassenger() && CrewAir.sealed(event.getPlayer())) {
         event.setCanceled(true);
      }
   }
}
