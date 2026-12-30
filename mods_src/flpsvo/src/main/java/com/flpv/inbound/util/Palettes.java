package com.flpv.inbound.util;

import java.util.function.Predicate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;

public final class Palettes {
   private Palettes() {
   }

   public static boolean contains(PalettedContainer<BlockState> var0, Predicate<BlockState> var1) {
      if (!var0.maybeHas(var1)) {
         return false;
      } else {
         boolean[] var2 = new boolean[]{false};
         var0.count((var2x, var3) -> var2[0] |= var3 > 0 && var1.test(var2x));
         return var2[0];
      }
   }
}
