package com.flpv.mixin;

import com.flpv.bulletholes.BulletHoleDecals;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.particle.BulletHoleParticle"},
   remap = false,
   priority = 500
)
public abstract class TaczBulletHoleMixin extends TextureSheetParticle {
   private TaczBulletHoleMixin(ClientLevel var1, double var2, double var4, double var6) {
      super(var1, var2, var4, var6);
   }

   @Inject(
      method = {"<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDLnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)V"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$decal120(
      ClientLevel var1,
      double var2,
      double var4,
      double var6,
      Direction var8,
      BlockPos var9,
      String var10,
      String var11,
      String var12,
      boolean var13,
      CallbackInfo var14
   ) {
      this.flpv$decal(var1, var2, var4, var6, var8, var9, var10, var11, var12, var14);
   }

   @Inject(
      method = {"<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDLnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$decal(
      ClientLevel var1, double var2, double var4, double var6, Direction var8, BlockPos var9, String var10, String var11, String var12, CallbackInfo var13
   ) {
      try {
         if (BulletHoleDecals.takeOver(var2, var4, var6, var8, var11, var9)) {
            this.remove();
         }
      } catch (Throwable var15) {
      }
   }

   @Inject(
      method = {"m_5744_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noSquare(VertexConsumer var1, Camera var2, float var3, CallbackInfo var4) {
      if (BulletHoleDecals.isEnabled()) {
         var4.cancel();
      }
   }
}
