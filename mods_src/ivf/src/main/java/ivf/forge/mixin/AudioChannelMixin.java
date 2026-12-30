package ivf.forge.mixin;

import com.mojang.blaze3d.audio.Channel;
import ivf.forge.client.audio.AcousticChannel;
import ivf.forge.client.audio.AcousticScene;
import ivf.forge.client.audio.AcousticSource;
import ivf.forge.client.audio.EfxReverb;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Channel.class})
public abstract class AudioChannelMixin implements AcousticChannel {
   @Shadow
   @Final
   private int source;
   @Unique
   private AcousticSource ivf$audio;
   @Unique
   private int ivf$filter;
   @Unique
   private int ivf$send;
   @Unique
   private boolean ivf$sending;

   @Override
   public void ivf$acoustics(AcousticSource sound) {
      this.ivf$audio = sound;
      this.ivf$update();
   }

   @Override
   public int ivf$source() {
      return this.source;
   }

   @Override
   public int ivf$filter() {
      return this.ivf$filter;
   }

   @Override
   public void ivf$refresh() {
      this.ivf$update();
   }

   @Inject(
      method = {"setVolume"},
      at = {@At("TAIL")}
   )
   private void ivf$volume(float value, CallbackInfo ci) {
      this.ivf$update();
   }

   @Unique
   private void ivf$update() {
      AcousticSource audio = this.ivf$audio;
      boolean deafened = audio == null || audio.deafened();
      float gain = deafened ? AcousticScene.gain() : 1.0F;
      float high = (audio != null ? audio.highFrequencyGain() : 1.0F) * (deafened ? AcousticScene.high() : 1.0F);
      if (audio != null || this.ivf$filter != 0 || !(gain > 0.999F) || !(high > 0.999F)) {
         if (this.ivf$filter == 0) {
            long context = ALC10.alcGetCurrentContext();
            if (context == 0L) {
               return;
            }

            if (!ALC.getCapabilities().ALC_EXT_EFX) {
               return;
            }

            this.ivf$filter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(this.ivf$filter, 32769, 1);
         }

         EXTEfx.alFilterf(this.ivf$filter, 1, Math.max(0.0F, Math.min(1.0F, gain)));
         EXTEfx.alFilterf(this.ivf$filter, 2, Math.max(0.0F, Math.min(1.0F, high)));
         AL10.alSourcei(this.source, 131077, this.ivf$filter);
         if (audio != null) {
            float send = audio.reverbSend();
            int slot = send > 0.001F ? EfxReverb.slot() : 0;
            if (slot != 0) {
               if (this.ivf$send == 0) {
                  this.ivf$send = EXTEfx.alGenFilters();
                  EXTEfx.alFilteri(this.ivf$send, 32769, 1);
               }

               EXTEfx.alFilterf(this.ivf$send, 1, Math.max(0.0F, Math.min(1.0F, send * gain)));
               EXTEfx.alFilterf(this.ivf$send, 2, Math.max(0.0F, Math.min(1.0F, high * 0.8F)));
               AL11.alSource3i(this.source, 131078, slot, 0, this.ivf$send);
               this.ivf$sending = true;
            } else if (this.ivf$sending) {
               AL11.alSource3i(this.source, 131078, 0, 0, 0);
               this.ivf$sending = false;
            }
         }
      }
   }

   @Inject(
      method = {"destroy"},
      at = {@At("HEAD")}
   )
   private void ivf$release(CallbackInfo ci) {
      this.ivf$audio = null;
      if (this.ivf$sending) {
         AL11.alSource3i(this.source, 131078, 0, 0, 0);
         this.ivf$sending = false;
      }

      if (this.ivf$send != 0) {
         EXTEfx.alDeleteFilters(this.ivf$send);
         this.ivf$send = 0;
      }

      if (this.ivf$filter != 0) {
         AL10.alSourcei(this.source, 131077, 0);
         EXTEfx.alDeleteFilters(this.ivf$filter);
         this.ivf$filter = 0;
      }
   }
}
