package ivf.forge.fire;

import ivf.forge.IvfServerConfig;
import java.util.Collection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class OilFireBurn {
   public static final int INTERVAL = 10;
   public static final double TOP_BASE = 2.5;
   public static final double BOTTOM = 0.5;

   private OilFireBurn() {
   }

   public static boolean enabled() {
      String p = System.getProperty("ivf.oilFireIgnite");
      return p != null ? !p.equalsIgnoreCase("false") : IvfServerConfig.oilFireIgnites();
   }

   public static double radius(OilFires.Fire f) {
      return f.weak()
         ? IvfServerConfig.get(IvfServerConfig.OIL_FIRE_WEAK_RADIUS)
         : IvfServerConfig.get(IvfServerConfig.OIL_FIRE_RADIUS_BASE) + IvfServerConfig.get(IvfServerConfig.OIL_FIRE_RADIUS_PER_POWER) * f.power();
   }

   public static boolean canCatchFire(LivingEntity e) {
      return e.isAlive() && !e.isOnFire() && !e.fireImmune() && !e.isInvulnerable() && !e.isInWaterOrBubble() && !e.hasEffect(MobEffects.FIRE_RESISTANCE)
         ? !(e instanceof Player p && (p.isCreative() || p.isSpectator()))
         : false;
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level && level.getGameTime() % 10L == 0L) {
         Collection<OilFires.Fire> fires = OilFires.firesNow(level);
         if (fires != null && enabled()) {
            long now = level.getGameTime();
            int seconds = IvfServerConfig.oilFireBurnSeconds();

            for (OilFires.Fire f : fires) {
               if (f.until() == -1L || f.until() > now) {
                  double r = radius(f);
                  AABB box = new AABB(f.x() - r, f.y() - 0.5, f.z() - r, f.x() + r, f.y() + 2.5 + f.power(), f.z() + r);

                  for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                     double dx = e.getX() - f.x();
                     double dz = e.getZ() - f.z();
                     if (dx * dx + dz * dz <= r * r && canCatchFire(e)) {
                        e.setSecondsOnFire(seconds);
                     }
                  }
               }
            }
         }
      }
   }
}
