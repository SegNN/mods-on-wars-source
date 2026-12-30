package com.flpv.look;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class LookScale {
   public static final float MAX_STANDING_BOX = 1.95F;
   private static final float PLAIN_STANDING_BOX = 1.8F;
   private static final Map<UUID, LookScale.Entry> SERVER = new ConcurrentHashMap<>();
   private static final Map<UUID, LookScale.Entry> CLIENT = new ConcurrentHashMap<>();

   private LookScale() {
   }

   public static float boxFactor(float var0) {
      return Math.max(1.0F, Math.min(var0, 1.0833334F));
   }

   public static void set(boolean var0, UUID var1, float var2) {
      if (var1 != null) {
         Map var3 = var0 ? CLIENT : SERVER;
         if (Math.abs(var2 - 1.0F) < 1.0E-4F) {
            var3.remove(var1);
         } else {
            var3.put(var1, new LookScale.Entry(var2));
         }
      }
   }

   public static void clear(boolean var0) {
      (var0 ? CLIENT : SERVER).clear();
   }

   private static LookScale.Entry entry(Player var0) {
      if (var0 != null && var0.getVehicle() == null) {
         Level var1 = var0.level();
         if (var1 == null) {
            return null;
         } else {
            Map var2 = var1.isClientSide ? CLIENT : SERVER;
            return var2.isEmpty() ? null : (LookScale.Entry)var2.get(var0.getUUID());
         }
      } else {
         return null;
      }
   }

   public static float of(Player var0) {
      LookScale.Entry var1 = entry(var0);
      return var1 == null ? 1.0F : var1.scale;
   }

   public static EntityDimensions dimensions(Player var0, Pose var1, EntityDimensions var2) {
      if (var2 != null && var1 != Pose.SLEEPING && var1 != Pose.DYING) {
         LookScale.Entry var3 = entry(var0);
         if (var3 != null && var3.box != 1.0F) {
            int var4 = var1.ordinal();
            if (var3.in[var4] != var2) {
               var3.in[var4] = var2;
               var3.out[var4] = var2.scale(1.0F, var3.box);
            }

            return var3.out[var4];
         } else {
            return var2;
         }
      } else {
         return var2;
      }
   }

   private static final class Entry {
      final float scale;
      final float box;
      final EntityDimensions[] in = new EntityDimensions[Pose.values().length];
      final EntityDimensions[] out = new EntityDimensions[Pose.values().length];

      Entry(float var1) {
         this.scale = var1;
         this.box = LookScale.boxFactor(var1);
      }
   }
}
