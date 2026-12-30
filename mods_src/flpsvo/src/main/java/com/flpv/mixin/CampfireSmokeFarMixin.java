package com.flpv.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {CampfireBlockEntity.class},
   remap = false
)
public abstract class CampfireSmokeFarMixin {
   @Inject(
      method = {"particleTick", "m_155318_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$near(Level var0, BlockPos var1, BlockState var2, CampfireBlockEntity var3, CallbackInfo var4) {
      Minecraft var5 = Minecraft.getInstance();
      Vec3 var6 = var5.gameRenderer.getMainCamera().getPosition();
      double var7 = var1.getX() + 0.5 - var6.x;
      double var9 = var1.getY() + 0.5 - var6.y;
      double var11 = var1.getZ() + 0.5 - var6.z;
      double var13 = Math.min(64.0, var5.options.getEffectiveRenderDistance() * 16.0 - 24.0);
      double var15 = var7 * var7 + var9 * var9 + var11 * var11;
      if (var15 > var13 * var13 || var15 > 1024.0 && (var0.getGameTime() + var1.getX() + var1.getZ() & 1L) != 0L) {
         var4.cancel();
      }
   }
}
