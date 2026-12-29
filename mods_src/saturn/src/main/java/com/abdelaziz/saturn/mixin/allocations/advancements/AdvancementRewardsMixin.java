package com.abdelaziz.saturn.mixin.allocations.advancements;

import com.abdelaziz.saturn.common.util.constants.AdvancementConstants;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.commands.CommandFunction.CacheableFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AdvancementRewards.class})
public class AdvancementRewardsMixin {
   @Shadow
   @Final
   @Mutable
   public static AdvancementRewards EMPTY;

   @Inject(
      method = {"<clinit>"},
      at = {@At("TAIL")}
   )
   private static void cacheResourceLocation(CallbackInfo ci) {
      EMPTY = new AdvancementRewards(
         0, AdvancementConstants.CACHED_RESOURCE_LOCATION, AdvancementConstants.CACHED_RESOURCE_LOCATION, CacheableFunction.NONE
      );
   }
}
