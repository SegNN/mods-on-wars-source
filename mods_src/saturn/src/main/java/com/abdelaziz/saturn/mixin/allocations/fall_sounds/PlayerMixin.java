package com.abdelaziz.saturn.mixin.allocations.fall_sounds;

import com.abdelaziz.saturn.common.util.constants.FallSoundConstants;
import net.minecraft.world.entity.LivingEntity.Fallsounds;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin({Player.class})
public class PlayerMixin {
   @Overwrite
   public Fallsounds getFallSounds() {
      return FallSoundConstants.PLAYER;
   }
}
