package com.flpv.mixin;

import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityC_Renderable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {AEntityC_Renderable.class},
   remap = false
)
public class MTSRenderableHitboxMixin {
   private static final double REDUCED_DEBUG_HITBOX_RANGE_SQ = 64.0;

   @Redirect(
      method = {"render"},
      at = @At(
         value = "INVOKE",
         target = "Lminecrafttransportsimulator/entities/components/AEntityC_Renderable;renderBoundingBoxes(Lminecrafttransportsimulator/baseclasses/TransformationMatrix;)V"
      )
   )
   private void renderNearbyReducedDebugHitboxes(AEntityC_Renderable var1, TransformationMatrix var2) {
      if (this.shouldRenderHitboxes(var1)) {
         var1.renderBoundingBoxes(var2);
      }
   }

   private boolean shouldRenderHitboxes(AEntityC_Renderable var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2 != null && var2.getEntityRenderDispatcher() != null && var2.getEntityRenderDispatcher().shouldRenderHitBoxes()) {
         LocalPlayer var3 = var2.player;
         if (var3 == null) {
            return false;
         } else {
            BoundingBox var4 = var1.boundingBox;
            if (var4 != null && var4.globalCenter != null) {
               double var5 = Math.max(Math.abs(var3.getX() - var4.globalCenter.x) - var4.widthRadius, 0.0);
               double var7 = Math.max(Math.abs(var3.getY() - var4.globalCenter.y) - var4.heightRadius, 0.0);
               double var9 = Math.max(Math.abs(var3.getZ() - var4.globalCenter.z) - var4.depthRadius, 0.0);
               return var5 * var5 + var7 * var7 + var9 * var9 <= 64.0;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }
}
