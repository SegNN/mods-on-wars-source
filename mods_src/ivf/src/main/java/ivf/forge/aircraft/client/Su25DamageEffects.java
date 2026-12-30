package ivf.forge.aircraft.client;

import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.particle.WreckSmokeDefinitions;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25DamageEffects {
   private static final Vec3[] NACELLES = new Vec3[]{new Vec3(1.05, 1.3, -1.5), new Vec3(-1.05, 1.3, -1.5)};
   private static final double FAR = 700.0;
   private static final Map<UUID, Vec3[]> LAST = new HashMap<>();
   private static long ticks;

   private Su25DamageEffects() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            LAST.clear();
         } else if (!mc.isPaused()) {
            ticks++;
            HashSet<UUID> alive = new HashSet<>();
            net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof Su25Entity e && !e.isRemoved()) {
                  int flags = e.damageFlags();
                  if ((flags & 62914560) != 0 && !e.wreckStage().fire() && e.wreckStage() != Su25Wreck.Stage.SMOULDERING) {
                     BodyState root = e.assembly().binding().renderFrame(0.0).snapshot().bodies().get(e.assembly().fuselage().id());
                     if (root != null) {
                        double dx = root.position().x() - camera.x;
                        double dy = root.position().y() - camera.y;
                        double dz = root.position().z() - camera.z;
                        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (!(distance > 700.0)) {
                           int n = Su25WreckEffects.thinning(distance);
                           int phase = (int)(ticks + e.getId());
                           int burning = flags >> 22 & 3;
                           int smoking = flags >> 24 & 3;
                           if (burning != 0) {
                              alive.add(e.getUUID());
                              Su25WreckEffects.enginesBurning(LAST, e.getUUID(), root, burning, n, phase);
                           }

                           for (int i = 0; i < 2; i++) {
                              if ((smoking & 1 << i) != 0 && phase % (4 * n) == 0) {
                                 VehicleParticleClient.wreckSmoke(root.worldPoint(NACELLES[i]), WreckSmokeDefinitions.Puff.SMOULDER_1, 1);
                              }
                           }
                        }
                     }
                  }
               }
            }

            LAST.keySet().retainAll(alive);
         }
      }
   }
}
