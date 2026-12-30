package com.flpv.face;

import com.flpv.item.FLPVItems;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class Tobacco {
   private static final int HASTE = 800;
   private static final int RENEW = 300;
   private static final int SICK = 120;
   private static final float MUCH = 600.0F;
   private static final float FADES = 0.2F;
   private static final int REAL = 10;
   private static final Map<UUID, Tobacco.Dose> DOSES = new ConcurrentHashMap<>();
   private static final Set<UUID> EMPTY = ConcurrentHashMap.newKeySet();

   private Tobacco() {
   }

   static boolean load(ServerPlayer var0, SmokeKind var1) {
      EMPTY.remove(var0.getUUID());
      if (var1.pipe && !var0.getAbilities().instabuild) {
         for (ItemStack var3 : var0.getInventory().items) {
            if (var3.is((Item)FLPVItems.TOBACCO_LEAF.get())) {
               var3.shrink(1);
               return true;
            }
         }

         EMPTY.add(var0.getUUID());
         return false;
      } else {
         return true;
      }
   }

   static void drawn(ServerPlayer var0, SmokeKind var1, int var2) {
      if (var2 >= 10 && var1 != SmokeKind.JOINT && (!var1.pipe || !EMPTY.contains(var0.getUUID()))) {
         long var3 = var0.serverLevel().getGameTime();
         Tobacco.Dose var5 = DOSES.get(var0.getUUID());
         float var6 = var2 * (var1 == SmokeKind.CIGAR ? 1.4F : (var1.vape() ? 1.2F : 1.0F))
            + (var5 == null ? 0.0F : Math.max(0.0F, var5.much - (float)Math.max(0L, var3 - var5.at) * 0.2F));
         if (var6 > 600.0F) {
            DOSES.remove(var0.getUUID());
            var0.removeEffect(MobEffects.DIG_SPEED);
            var0.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false, true));
            var0.displayClientMessage(Component.literal("Перекурил: голова кругом"), true);
         } else {
            DOSES.put(var0.getUUID(), new Tobacco.Dose(var6, var3));
            MobEffectInstance var7 = var0.getEffect(MobEffects.DIG_SPEED);
            if (var7 == null || var7.getAmplifier() == 0 && var7.getDuration() < 300) {
               var0.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 800, 0, true, false, true));
            }
         }
      }
   }

   static void forget(UUID var0) {
      DOSES.remove(var0);
      EMPTY.remove(var0);
   }

   private record Dose(float much, long at) {
   }
}
