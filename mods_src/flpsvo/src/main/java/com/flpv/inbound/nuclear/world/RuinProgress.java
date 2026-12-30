package com.flpv.inbound.nuclear.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class RuinProgress extends SavedData {
   private final Map<Integer, RuinProgress.Pass> passes = new HashMap<>();

   static RuinProgress get(ServerLevel var0) {
      return (RuinProgress)var0.getDataStorage().computeIfAbsent(RuinProgress::load, RuinProgress::new, "inbound_ruin_settle");
   }

   RuinProgress.Pass pass(int var1) {
      return this.passes.computeIfAbsent(var1, var0 -> new RuinProgress.Pass());
   }

   static RuinProgress load(CompoundTag var0) {
      RuinProgress var1 = new RuinProgress();

      for (String var3 : var0.getAllKeys()) {
         if (var0.contains(var3, 10)) {
            CompoundTag var4 = var0.getCompound(var3);
            RuinProgress.Pass var5 = var1.pass(Integer.parseInt(var3));
            var5.cursor = var4.getBoolean("radial") ? Math.max(0L, var4.getLong("cursor")) : 0L;
            var5.complete = var4.getBoolean("radial") && var4.getBoolean("complete");
            var5.pending.addAll(new LongOpenHashSet(var4.getLongArray("pending")));
         }
      }

      return var1;
   }

   public CompoundTag save(CompoundTag var1) {
      this.passes.forEach((var1x, var2) -> {
         CompoundTag var3 = new CompoundTag();
         var3.putLong("cursor", var2.cursor);
         var3.putBoolean("radial", true);
         var3.putBoolean("complete", var2.complete);
         var3.putLongArray("pending", var2.pending.toLongArray());
         var1.put(Integer.toString(var1x), var3);
      });
      return var1;
   }

   static final class Pass {
      long cursor;
      boolean complete;
      final LongOpenHashSet pending = new LongOpenHashSet();
   }
}
