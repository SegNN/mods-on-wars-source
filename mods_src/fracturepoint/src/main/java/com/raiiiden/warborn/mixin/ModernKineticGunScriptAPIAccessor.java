package com.raiiiden.warborn.mixin;

import com.tacz.guns.item.ModernKineticGunScriptAPI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {ModernKineticGunScriptAPI.class},
   remap = false
)
public interface ModernKineticGunScriptAPIAccessor {
   @Accessor(
      value = "shooter",
      remap = false
   )
   LivingEntity warborn$getShooter();

   @Accessor(
      value = "itemStack",
      remap = false
   )
   ItemStack warborn$getItemStack();
}
