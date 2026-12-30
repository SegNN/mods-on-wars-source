package com.flpv.mixin;

import com.tacz.guns.util.EntityUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(
   value = {EntityUtil.class},
   remap = false
)
public class TaczHitSearchMixin {
   @ModifyConstant(
      method = {"findEntityOnPath", "findEntitiesOnPath"},
      constant = {@Constant(
         doubleValue = 1.0
      )},
      require = 0
   )
   private static double flpv$wideSearch(double var0) {
      return 4.0;
   }
}
