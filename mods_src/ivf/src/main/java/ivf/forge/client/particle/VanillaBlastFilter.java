package ivf.forge.client.particle;

import ivf.forge.ForgeAssemblyBinding;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class VanillaBlastFilter {
   static final double RADIUS = 16.0;
   private static final int WAIT = 2;
   private static final int MOST = 6;
   private static final float SMALL = 2.0F;
   private static final float LARGE = 4.0F;
   private static final List<VanillaBlastFilter.Pending> PENDING = new ArrayList<>();
   private static double toldX;
   private static double toldY;
   private static double toldZ;
   private static float told;
   private static ClientLevel level;

   private VanillaBlastFilter() {
   }

   @SubscribeEvent
   public static void providers(RegisterParticleProvidersEvent event) {
      event.registerSpriteSet(ParticleTypes.EXPLOSION, set -> (type, level, x, y, z, dx, dy, dz) -> {
         add(level, x, y, z, 2.0F);
         return null;
      });
      event.registerSpecial(ParticleTypes.EXPLOSION_EMITTER, (type, level, x, y, z, dx, dy, dz) -> {
         add(level, x, y, z, 4.0F);
         return null;
      });
   }

   public static void power(double x, double y, double z, float power) {
      toldX = x;
      toldY = y;
      toldZ = z;
      told = power;
   }

   private static void add(ClientLevel from, double x, double y, double z, float power) {
      if (level != from) {
         level = from;
         PENDING.clear();
      }

      if (told > 0.0F && Math.abs(toldX - x) + Math.abs(toldY - y) + Math.abs(toldZ - z) < 0.01) {
         power = told;
      }

      told = 0.0F;

      for (VanillaBlastFilter.Pending p : PENDING) {
         if ((p.x - x) * (p.x - x) + (p.y - y) * (p.y - y) + (p.z - z) * (p.z - z) < 9.0) {
            p.power = Math.max(p.power, power);
            return;
         }
      }

      if (PENDING.size() < 64) {
         PENDING.add(new VanillaBlastFilter.Pending(x, y, z, power));
      }
   }

   static void tick(ClientLevel now) {
      if (!PENDING.isEmpty()) {
         if (level != now) {
            PENDING.clear();
         } else {
            int drawn = 0;
            Iterator<VanillaBlastFilter.Pending> it = PENDING.iterator();

            while (it.hasNext()) {
               VanillaBlastFilter.Pending p = it.next();
               if (--p.wait <= 0) {
                  if (drawn >= 6) {
                     break;
                  }

                  it.remove();
                  if (!BlastClient.drawn(now, p.x, p.y, p.z) && !near(now, p.x, p.y, p.z)) {
                     BlastClient.api(p.x, p.y, p.z, charge(p.power), "he", false);
                     drawn++;
                  }
               }
            }
         }
      }
   }

   static double charge(float power) {
      return Math.max(0.01, 0.02 * power * power * power);
   }

   static boolean near(ClientLevel level, double x, double y, double z) {
      AABB box = new AABB(x - 16.0, y - 16.0, z - 16.0, x + 16.0, y + 16.0, z + 16.0);
      return !level.getEntities((Entity)null, box, e -> e instanceof ForgeAssemblyBinding.CullingTarget).isEmpty();
   }

   private static final class Pending {
      final double x;
      final double y;
      final double z;
      float power;
      int wait = 2;

      Pending(double x, double y, double z, float power) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.power = power;
      }
   }
}
