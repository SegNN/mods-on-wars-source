package com.flpv.mixin;

import com.flpv.server.perf.ChunkLoop;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ChunkMap.class},
   priority = 500
)
public abstract class ChunkMapMoveMixin {
   @Inject(
      method = {"move", "m_140184_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$seldom(ServerPlayer var1, CallbackInfo var2) {
      boolean var3 = ChunkLoop.walking;
      ChunkLoop.walking = false;
      if (var1 instanceof ChunkLoop.Walker var4 && !var4.flpv$looksAgain() && var3) {
         SectionPos var5 = var1.getLastSectionPos();
         if (var5.x() == SectionPos.blockToSectionCoord(var1.getBlockX())
            && var5.y() == SectionPos.blockToSectionCoord(var1.getBlockY())
            && var5.z() == SectionPos.blockToSectionCoord(var1.getBlockZ())) {
            var2.cancel();
         }
      }
   }
}
