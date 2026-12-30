package com.fullfud.fullfud.mixin.client;

import com.mojang.blaze3d.audio.Library;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin({Library.class})
public abstract class AudioLibraryStreamingMixin {
   @ModifyConstant(
      method = {"init"},
      constant = {@Constant(
         intValue = 8,
         ordinal = 0
      )}
   )
   private int fullfud$moreStreamingChannels(int vanilla) {
      return 32;
   }
}
