package com.flpv.client.kpk;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

final class TabletSounds {
   static final SoundEvent CLICK = SoundEvent.createVariableRangeEvent(new ResourceLocation("kpk", "click"));
   private static final SoundEvent CLOTH = SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "cloth4"));
   private static final SoundEvent BUTTON = SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "radial_click"));

   private TabletSounds() {
   }

   static void take() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(CLOTH, 1.05F, 0.45F));
      Minecraft.getInstance().getSoundManager().playDelayed(SimpleSoundInstance.forUI(BUTTON, 1.25F, 0.3F), Math.round(6.8F));
   }

   static void away() {
      Minecraft.getInstance().getSoundManager().playDelayed(SimpleSoundInstance.forUI(CLOTH, 0.85F, 0.4F), 3);
   }

   static void other(Entity var0, boolean var1) {
      var0.level().playLocalSound(var0.getX(), var0.getY() + 1.0, var0.getZ(), CLOTH, SoundSource.PLAYERS, 0.22F, var1 ? 1.05F : 0.85F, false);
   }

   static void playClick() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(CLICK, 1.0F, 0.35F));
   }
}
