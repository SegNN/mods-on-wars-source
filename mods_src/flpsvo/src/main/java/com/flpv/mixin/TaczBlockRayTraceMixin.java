package com.flpv.mixin;

import com.flpv.data.StructureCollisionWorld;
import com.tacz.guns.util.block.BlockRayTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {BlockRayTrace.class},
   remap = false
)
public abstract class TaczBlockRayTraceMixin {
   @Inject(
      method = {"rayTraceBlocks"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void flpv$rayTraceStructures(Level var0, ClipContext var1, CallbackInfoReturnable<BlockHitResult> var2) {
      BlockHitResult var3 = (BlockHitResult)var2.getReturnValue();
      StructureCollisionWorld.StructureHit var4 = StructureCollisionWorld.raycastProjectile(var0, var1.getFrom(), var1.getTo());
      if (var4 != null) {
         double var5 = var1.getFrom().distanceToSqr(var4.location());
         double var7 = var3 != null && var3.getType() != Type.MISS ? var1.getFrom().distanceToSqr(var3.getLocation()) : Double.POSITIVE_INFINITY;
         if (var5 < var7) {
            var2.setReturnValue(new BlockHitResult(var4.location(), var4.direction(), BlockPos.containing(var4.location()), false));
         }
      }
   }
}
