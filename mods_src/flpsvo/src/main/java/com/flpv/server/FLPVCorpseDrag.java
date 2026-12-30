package com.flpv.server;

import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVCorpseDrag {
   private static final UUID SLOW = UUID.fromString("6f4b9c62-2d0e-4b8b-9a31-79c1d0f7e179");
   private static final Map<UUID, Integer> DRAGS = new HashMap<>();

   private FLPVCorpseDrag() {
   }

   public static void toggle(ServerPlayer var0, Entity var1) {
      Integer var2 = DRAGS.get(var0.getUUID());
      if (var2 != null) {
         stop(var0);
      } else if (!DRAGS.containsValue(var1.getId()) && !var0.isPassenger() && !(var0.distanceToSqr(var1) > 30.0)) {
         if (var1 instanceof CorpseEntity var3 && !var3.isPosed()) {
            if (var1.tickCount < 60) {
               var0.displayClientMessage(Component.literal("§7Тело ещё падает, секунду"), true);
               return;
            }

            var3.markPosedFlat();
         }

         var1.setMaxUpStep(1.1F);
         DRAGS.put(var0.getUUID(), var1.getId());
         AttributeInstance var4 = var0.getAttribute(Attributes.MOVEMENT_SPEED);
         if (var4 != null && var4.getModifier(SLOW) == null) {
            var4.addTransientModifier(new AttributeModifier(SLOW, "flpv corpse drag", -0.4, Operation.MULTIPLY_TOTAL));
         }

         var0.displayClientMessage(Component.literal("§7Тащите тело · §fShift+ПКМ§7 — отпустить"), true);
      }
   }

   public static boolean dragging(ServerPlayer var0) {
      return DRAGS.containsKey(var0.getUUID());
   }

   private static void stop(ServerPlayer var0) {
      DRAGS.remove(var0.getUUID());
      AttributeInstance var1 = var0.getAttribute(Attributes.MOVEMENT_SPEED);
      if (var1 != null) {
         var1.removeModifier(SLOW);
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !DRAGS.isEmpty()) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null) {
            Iterator var2 = DRAGS.entrySet().iterator();

            while (var2.hasNext()) {
               Entry var3 = (Entry)var2.next();
               ServerPlayer var4 = var1.getPlayerList().getPlayer((UUID)var3.getKey());
               Entity var5 = var4 == null ? null : var4.level().getEntity((Integer)var3.getValue());
               if (var4 != null
                  && var5 != null
                  && var5.isAlive()
                  && var4.isAlive()
                  && !var4.isPassenger()
                  && !var4.isSpectator()
                  && !(var4.distanceToSqr(var5) > 36.0)
                  && !(var4.fallDistance > 3.0F)) {
                  Vec3 var11 = Vec3.directionFromRotation(0.0F, var4.getYRot()).scale(-1.3);
                  Vec3 var7 = new Vec3(var4.getX() + var11.x, var4.getY(), var4.getZ() + var11.z);
                  Vec3 var8 = var5.position();
                  Vec3 var9 = var7.subtract(var8);
                  if (var9.horizontalDistanceSqr() > 0.0025) {
                     Vec3 var10 = new Vec3(var9.x * 0.5, Math.min(0.5, var9.y), var9.z * 0.5);
                     var5.move(MoverType.SELF, var10);
                     var5.setYRot(var4.getYRot() + 180.0F);
                     var5.hurtMarked = true;
                  }
               } else {
                  var2.remove();
                  if (var4 != null) {
                     AttributeInstance var6 = var4.getAttribute(Attributes.MOVEMENT_SPEED);
                     if (var6 != null) {
                        var6.removeModifier(SLOW);
                     }
                  }
               }
            }
         }
      }
   }
}
