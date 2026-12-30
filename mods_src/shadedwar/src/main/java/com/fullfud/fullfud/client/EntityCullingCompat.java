package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.ModLog;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class EntityCullingCompat {
   private static boolean done;

   private EntityCullingCompat() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (!done && event.phase == Phase.END) {
         if (!ModList.get().isLoaded("entityculling")) {
            done = true;
         } else {
            try {
               Class<?> base = Class.forName("dev.tr7zw.entityculling.EntityCullingModBase");
               Object instance = base.getField("instance").get(null);
               if (instance == null) {
                  return;
               }

               done = true;
               Function<Entity, Boolean> alwaysVisible = entity -> entity instanceof Fp5FlamingoEntity || entity instanceof ShahedDroneEntity;
               base.getMethod("addDynamicEntityWhitelist", Function.class).invoke(instance, alwaysVisible);
               addTypes(base.getField("tickCullWhitelists").get(instance));
               addTypes(base.getField("entityWhitelist").get(instance));
               ModLog.info("Missiles and drones whitelisted in Entity Culling");
            } catch (RuntimeException | LinkageError | ReflectiveOperationException var4) {
               done = true;
               ModLog.warn("Could not whitelist missiles in Entity Culling: {}", var4.toString());
            }
         }
      }
   }

   private static void addTypes(Object set) {
      if (set instanceof Set) {
         ((Set)set)
            .addAll(
               List.of(
                  FullfudRegistries.FP5_FLAMINGO_ENTITY.get(),
                  FullfudRegistries.GERAN_5_ENTITY.get(),
                  FullfudRegistries.SHAHED_ENTITY.get(),
                  FullfudRegistries.SHAHED_238_ENTITY.get()
               )
            );
      }
   }
}
