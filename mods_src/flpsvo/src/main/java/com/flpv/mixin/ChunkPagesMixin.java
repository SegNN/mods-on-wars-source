package com.flpv.mixin;

import com.flpv.server.perf.ChunkPages;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({ChunkMap.class})
public abstract class ChunkPagesMixin {
   @Redirect(
      method = {"<init>"},
      at = @At(
         value = "NEW",
         target = "it/unimi/dsi/fastutil/longs/Long2ObjectLinkedOpenHashMap",
         ordinal = 0,
         remap = false
      ),
      remap = false,
      require = 0
   )
   private Long2ObjectLinkedOpenHashMap<?> flpv$pages() {
      return ChunkPages.make();
   }
}
