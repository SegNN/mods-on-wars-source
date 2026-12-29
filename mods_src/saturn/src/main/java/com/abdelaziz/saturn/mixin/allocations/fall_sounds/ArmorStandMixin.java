package com.abdelaziz.saturn.mixin.allocations.fall_sounds;

import com.abdelaziz.saturn.common.util.constants.FallSoundConstants;
import net.minecraft.world.entity.LivingEntity.Fallsounds;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin({ArmorStand.class})
public class ArmorStandMixin {
   @Overwrite
   public Fallsounds getFallSounds() {
      return FallSoundConstants.ARMOR_STAND;
   }
}
