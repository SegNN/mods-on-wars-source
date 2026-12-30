package com.flpv.inbound.compat;

import java.lang.reflect.Method;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

public final class RagdollCombat {
   private static final String API = "com.raiiiden.ragdollified.api.RagdollifiedApi";
   private static Method spawn;
   private static boolean lookedUp;

   private RagdollCombat() {
   }

   public static boolean available() {
      return ModList.get().isLoaded("ragdollified");
   }

   public static void shock(ServerLevel var0, LivingEntity var1, Vec3 var2) {
      if (available() && !var1.isSpectator() && !var1.isDeadOrDying()) {
         if (var1 instanceof Player var3 && var3.isCreative()) {
            return;
         }

         var1.setDeltaMovement(var1.getDeltaMovement().add(var2));
         var1.hurtMarked = true;

         try {
            if (!lookedUp) {
               lookedUp = true;
               spawn = Class.forName("com.raiiiden.ragdollified.api.RagdollifiedApi").getMethod("spawn", LivingEntity.class);
            }

            if (spawn != null) {
               spawn.invoke(null, var1);
            }
         } catch (ReflectiveOperationException | LinkageError var4) {
         }
      }
   }
}
