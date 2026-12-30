package com.fullfud.fullfud.core;

import com.fullfud.fullfud.core.config.FullfudServerConfig;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   bus = Bus.FORGE
)
public final class ExplosionControl {
   private ExplosionControl() {
   }

   public static boolean isExplosionBlockDamageDisabled(Level level) {
      return FullfudServerConfig.SERVER.disableExplosionBlockDamage.get()
         ? true
         : level != null && level.getGameRules().getBoolean(FullfudGameRules.DISABLE_EXPLOSION_BLOCK_DAMAGE);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onExplosionDetonate(Detonate event) {
      if (event != null && event.getExplosion() != null && event.getLevel() != null) {
         if (!event.getLevel().isClientSide()) {
            if (isExplosionBlockDamageDisabled(event.getLevel())) {
               event.getAffectedBlocks().clear();
            }
         }
      }
   }
}
