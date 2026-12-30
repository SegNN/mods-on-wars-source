package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.Rpg26RocketEntity;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   bus = Bus.FORGE
)
public final class DroneExplosionLimiter {
   private static final String TAG_NO_BLOCK_DAMAGE = "fullfud_no_block_damage";
   private static final String TAG_NO_ENTITY_DAMAGE = "fullfud_no_entity_damage";
   private static final Set<Explosion> TERRAIN_ONLY = Collections.newSetFromMap(new WeakHashMap<>());

   private DroneExplosionLimiter() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onExplosionCustomEntityDamage(Detonate event) {
      if (event != null && event.getExplosion() != null) {
         if (TERRAIN_ONLY.remove(event.getExplosion())) {
            event.getAffectedEntities().clear();
         } else {
            Entity exploder = event.getExplosion().getExploder();
            if (exploder != null) {
               if (exploder instanceof Rpg26RocketEntity) {
                  event.getAffectedEntities().removeIf(IvfVehicleCompat::takesRocket);
               }

               if (exploder.getPersistentData().getBoolean("fullfud_no_entity_damage")) {
                  event.getAffectedEntities().clear();
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onExplosionDetonate(Detonate event) {
      if (event != null && event.getExplosion() != null) {
         Entity exploder = event.getExplosion().getExploder();
         if (exploder != null) {
            if (exploder.getPersistentData().getBoolean("fullfud_no_block_damage")) {
               event.getAffectedBlocks().clear();
            }
         }
      }
   }

   public static void markTerrainOnly(Explosion explosion) {
      TERRAIN_ONLY.add(explosion);
   }

   public static void markNoBlockDamage(Entity entity) {
      if (entity != null) {
         entity.getPersistentData().putBoolean("fullfud_no_block_damage", true);
      }
   }

   public static void markNoEntityDamage(Entity entity) {
      if (entity != null) {
         entity.getPersistentData().putBoolean("fullfud_no_entity_damage", true);
      }
   }
}
