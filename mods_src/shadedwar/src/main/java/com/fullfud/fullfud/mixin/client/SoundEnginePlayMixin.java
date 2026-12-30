package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.sound.BlastSoundInstance;
import com.fullfud.fullfud.client.sound.ConcussionRingSoundInstance;
import com.fullfud.fullfud.client.sound.DuckableChannel;
import com.fullfud.fullfud.client.sound.StereoSpatializer;
import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SoundEngine.class})
public abstract class SoundEnginePlayMixin {
   @Shadow
   @Final
   private Map<SoundInstance, ChannelHandle> instanceToChannel;

   @Inject(
      method = {"calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fullfud$loudBlast(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
      if (sound instanceof BlastSoundInstance blast && blast.getVolume() > 1.0F) {
         cir.setReturnValue(blast.loudVolume());
      }
   }

   @Inject(
      method = {"play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V"},
      at = {@At("RETURN")}
   )
   private void fullfud$configureChannel(SoundInstance sound, CallbackInfo ci) {
      ChannelHandle handle = this.instanceToChannel.get(sound);
      if (handle != null) {
         if (sound instanceof BlastSoundInstance blast) {
            handle.execute(channel -> blast.configureSource(((ChannelAccessor)channel).fullfud$getSource()));
            if (blast.concussive()) {
               handle.execute(channel -> ((DuckableChannel)channel).fullfud$setDuckExempt(true));
            }
         } else if (sound instanceof ConcussionRingSoundInstance) {
            handle.execute(channel -> ((DuckableChannel)channel).fullfud$setDuckExempt(true));
         } else if (StereoSpatializer.wants(sound)) {
            handle.execute(channel -> StereoSpatializer.spatialize(((ChannelAccessor)channel).fullfud$getSource()));
         }
      }
   }
}
