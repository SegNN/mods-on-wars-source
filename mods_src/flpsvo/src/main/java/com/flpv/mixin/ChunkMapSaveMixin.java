package com.flpv.mixin;

import com.flpv.server.AutosaveSpread;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ChunkMap.class})
public abstract class ChunkMapSaveMixin {
   @Unique
   private AutosaveSpread flpv$autosave;

   @Inject(
      method = {"saveAllChunks", "m_140318_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$spread(boolean var1, CallbackInfo var2) {
      if (var1) {
         this.flpv$autosave = null;
      } else if (AutosaveSpread.isAutosave()) {
         if (this.flpv$autosave == null) {
            this.flpv$autosave = new AutosaveSpread((ChunkMap)(Object)this);
         }

         var2.cancel();
      }
   }

   @Inject(
      method = {"processUnloads", "m_140353_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$saveSome(CallbackInfo var1) {
      if (this.flpv$autosave != null && this.flpv$autosave.tick((ChunkMap)(Object)this)) {
         this.flpv$autosave = null;
      }
   }
}
