package com.flpv.mixin;

import com.flpv.data.StructureCollisionWorld;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Player.class})
public abstract class StructureEdgeMixin {
   @Inject(
      method = {"m_5763_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flpv$floorOfStructure(Vec3 var1, MoverType var2, CallbackInfoReturnable<Vec3> var3) {
      Player var4 = (Player)(Object)this;
      if (var1.y <= 0.0
         && var4.isShiftKeyDown()
         && !StructureCollisionWorld.movementShapes(
               var4.level(), var4.getBoundingBox().move(var1.x, 0.0, var1.z).expandTowards(0.0, -var4.getStepHeight(), 0.0)
            )
            .isEmpty()) {
         var3.setReturnValue(var1);
      }
   }
}
