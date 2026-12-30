package ivf.forge.vehicle;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class HeBlockBlast {
   private static boolean blocksOnly;
   public static int quietExplosions;
   public static int loudExplosions;
   private static int quietDepth;

   private HeBlockBlast() {
   }

   static float blockPower(double calibreMm) {
      if (calibreMm >= 115.0) {
         return 4.5F;
      } else if (calibreMm >= 90.0) {
         return 3.5F;
      } else if (calibreMm >= 50.0) {
         return 1.6F;
      } else if (calibreMm >= 35.0) {
         return 1.3F;
      } else {
         return calibreMm >= 20.0 ? 0.9F : 0.0F;
      }
   }

   static void blast(ServerLevel level, DamageSource source, double x, double y, double z, float power) {
      if (!(power <= 0.0F) && loadedAround(level, x, z, 2.0F * power)) {
         blocksOnly = true;

         try {
            quiet(level, source.getEntity(), source, x, y, z, power, ExplosionInteraction.TNT);
         } finally {
            blocksOnly = false;
         }
      }
   }

   public static Explosion quiet(
      ServerLevel level, Entity exploder, DamageSource source, double x, double y, double z, float power, ExplosionInteraction interaction
   ) {
      quietDepth++;

      Explosion var17;
      try {
         Explosion explosion = level.explode(exploder, source, null, x, y, z, power, false, interaction, false);

         for (Player player : explosion.getHitPlayers().keySet()) {
            player.hurtMarked = true;
         }

         var17 = explosion;
      } finally {
         quietDepth--;
      }

      return var17;
   }

   private static boolean loadedAround(ServerLevel level, double x, double z, double reach) {
      int x0 = (int)Math.floor(x - reach) >> 4;
      int x1 = (int)Math.floor(x + reach) >> 4;
      int z0 = (int)Math.floor(z - reach) >> 4;
      int z1 = (int)Math.floor(z + reach) >> 4;

      for (int cx = x0; cx <= x1; cx++) {
         for (int cz = z0; cz <= z1; cz++) {
            if (level.getChunkSource().getChunkNow(cx, cz) == null) {
               return false;
            }
         }
      }

      return true;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void detonate(Detonate event) {
      if (blocksOnly && !event.getLevel().isClientSide()) {
         event.getAffectedEntities().clear();
      }

      if (!event.getLevel().isClientSide() && event.getExplosion().getDamageSource() instanceof WeaponDamage.Source) {
         if (quietDepth > 0) {
            quietExplosions++;
         } else {
            loudExplosions++;
         }
      }
   }
}
