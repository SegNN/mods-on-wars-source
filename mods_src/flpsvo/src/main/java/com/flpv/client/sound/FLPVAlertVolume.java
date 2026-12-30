package com.flpv.client.sound;

import com.flpv.client.hud.FLPVHudPrefs;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVAlertVolume {
   private static final Set<String> NOTICES = Set.of(
      "block.note_block.bell",
      "block.note_block.pling",
      "ui.toast.challenge_complete",
      "entity.player.levelup",
      "entity.experience_orb.pickup",
      "entity.villager.no",
      "item.armor.equip_iron"
   );

   private FLPVAlertVolume() {
   }

   @SubscribeEvent
   public static void onPlaySound(PlaySoundEvent var0) {
      SoundInstance var1 = var0.getSound();
      if (var1 != null && var1.getClass() == SimpleSoundInstance.class && !var1.isLooping()) {
         ResourceLocation var2 = var1.getLocation();
         boolean var3 = "flpv".equals(var2.getNamespace()) && var2.getPath().startsWith("walkietalkie_");
         boolean var4 = var1.getSource() == SoundSource.MASTER && "minecraft".equals(var2.getNamespace()) && NOTICES.contains(var2.getPath());
         if (var3 || var4) {
            float var5 = FLPVHudPrefs.alertVolume();
            if (!(var5 >= 0.999F)) {
               if (var1.getSound() == null) {
                  var1.resolve(Minecraft.getInstance().getSoundManager());
                  if (var1.getSound() == null) {
                     return;
                  }
               }

               var0.setSound(
                  new SimpleSoundInstance(
                     var2,
                     var1.getSource(),
                     var1.getVolume() * var5,
                     var1.getPitch(),
                     RandomSource.create(),
                     false,
                     var1.getDelay(),
                     var1.getAttenuation(),
                     var1.getX(),
                     var1.getY(),
                     var1.getZ(),
                     var1.isRelative()
                  )
               );
            }
         }
      }
   }
}
