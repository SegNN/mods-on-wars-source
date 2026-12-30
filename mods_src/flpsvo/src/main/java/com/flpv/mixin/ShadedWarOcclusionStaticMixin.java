package com.flpv.mixin;

import com.flpv.industry.FLPVSafeClip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.common.entity.ShahedBroadcast", "com.fullfud.fullfud.common.entity.FpvDroneAudio"},
   remap = false
)
public abstract class ShadedWarOcclusionStaticMixin {
   @Redirect(
      method = {"isOccluded"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerLevel;m_45547_(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;",
         remap = false
      ),
      require = 0,
      remap = false
   )
   private static BlockHitResult flpv$loadedOnly(ServerLevel var0, ClipContext var1) {
      return FLPVSafeClip.clip(var0, var1);
   }
}
