package com.flpv.inbound.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Nbt {
   private Nbt() {
   }

   public static void putVec(CompoundTag var0, String var1, Vec3 var2) {
      var0.putDouble(key(var1, "x"), var2.x);
      var0.putDouble(key(var1, "y"), var2.y);
      var0.putDouble(key(var1, "z"), var2.z);
   }

   @Nullable
   public static Vec3 getVec(CompoundTag var0, String var1) {
      return !var0.contains(key(var1, "x")) ? null : new Vec3(var0.getDouble(key(var1, "x")), var0.getDouble(key(var1, "y")), var0.getDouble(key(var1, "z")));
   }

   private static String key(String var0, String var1) {
      return var0.isEmpty() ? var1 : var0 + "_" + var1;
   }
}
