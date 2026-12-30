package com.flpv.inbound.nuclear.world;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

public final class ChunkSendGate {
   private ChunkSendGate() {
   }

   @Nullable
   public static LongArrayList withhold(ServerLevel var0, LongSet var1) {
      if (var1.isEmpty()) {
         return null;
      } else {
         NuclearWorld var2 = NuclearWorld.get(var0);
         if (!var2.mayWithhold()) {
            return null;
         } else {
            LongArrayList var3 = null;
            LongIterator var4 = var1.iterator();

            while (var4.hasNext()) {
               long var5 = var4.nextLong();
               if (var2.withholds(var0, var5)) {
                  var4.remove();
                  if (var3 == null) {
                     var3 = new LongArrayList();
                  }

                  var3.add(var5);
               }
            }

            return var3;
         }
      }
   }

   public interface Gated {
   }
}
