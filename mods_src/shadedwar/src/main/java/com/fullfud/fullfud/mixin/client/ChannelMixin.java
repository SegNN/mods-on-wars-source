package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.sound.ConcussionEffect;
import com.fullfud.fullfud.client.sound.DuckableChannel;
import com.fullfud.fullfud.client.sound.OpenALFilters;
import com.mojang.blaze3d.audio.Channel;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Channel.class})
public abstract class ChannelMixin implements DuckableChannel {
   @Shadow
   @Final
   private int source;
   @Unique
   private float fullfud$requestedVolume = 1.0F;
   @Unique
   private boolean fullfud$duckExempt;
   @Unique
   private float fullfud$appliedHF = 1.0F;

   @Inject(
      method = {"destroy"},
      at = {@At("HEAD")}
   )
   private void fullfud$onChannelDestroy(CallbackInfo ci) {
      if (this.source > 0) {
         OpenALFilters.removeFromSource(this.source);
      }
   }

   @Inject(
      method = {"stop"},
      at = {@At("HEAD")}
   )
   private void fullfud$onChannelStop(CallbackInfo ci) {
      if (this.source > 0) {
         OpenALFilters.removeFromSource(this.source);
      }
   }

   @ModifyVariable(
      method = {"setVolume"},
      at = @At("HEAD"),
      argsOnly = true
   )
   private float fullfud$duckVolume(float volume) {
      this.fullfud$requestedVolume = volume;
      if (!this.fullfud$duckExempt && Math.abs(OpenALFilters.worldHF() - this.fullfud$appliedHF) > 0.01F) {
         this.fullfud$refreshMuffle();
      }

      return this.fullfud$duckExempt ? volume : volume * ConcussionEffect.worldGain();
   }

   @Unique
   private void fullfud$refreshMuffle() {
      if (this.source > 0) {
         OpenALFilters.refreshConcussion(this.source, this.fullfud$duckExempt);
         this.fullfud$appliedHF = this.fullfud$duckExempt ? 1.0F : OpenALFilters.worldHF();
      }
   }

   @Override
   public void fullfud$setDuckExempt(boolean exempt) {
      this.fullfud$duckExempt = exempt;
      this.fullfud$reapplyVolume();
   }

   @Override
   public void fullfud$reapplyVolume() {
      this.fullfud$refreshMuffle();
      if (this.source > 0) {
         AL10.alSourcef(
            this.source, 4106, this.fullfud$duckExempt ? this.fullfud$requestedVolume : this.fullfud$requestedVolume * ConcussionEffect.worldGain()
         );
      }
   }
}
