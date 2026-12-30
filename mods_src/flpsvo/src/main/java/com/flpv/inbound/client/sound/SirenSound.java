package com.flpv.inbound.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class SirenSound extends AbstractTickableSoundInstance implements SoundFilters.Muffled {
   static final float SPIN_UP = 0.05F;
   static final float SPIN_DOWN = 0.035F;
   private final Vec3 at;
   private final float tone;
   private final Occlusion occlusion = new Occlusion();
   private float speed;
   private boolean on = true;
   private float filterGain = 1.0F;
   private float filterHighs = 1.0F;

   public SirenSound(SoundEvent var1, Vec3 var2, float var3) {
      super(var1, SoundSource.AMBIENT, RandomSource.create());
      this.at = var2;
      this.tone = var3;
      this.looping = true;
      this.delay = 0;
      this.attenuation = Attenuation.NONE;
      this.relative = false;
      this.x = var2.x;
      this.y = var2.y;
      this.z = var2.z;
      this.volume = 0.0F;
      this.pitch = 0.5F * var3;
   }

   public void off() {
      this.on = false;
   }

   public void kill() {
      this.stop();
   }

   public boolean canStartSilent() {
      return true;
   }

   @Override
   public float lowpassGain() {
      return this.filterGain;
   }

   @Override
   public float lowpassHighs() {
      return this.filterHighs;
   }

   public boolean playing() {
      return Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.containsKey(this);
   }

   public void tick() {
      if (!this.isStopped()) {
         this.speed = this.on ? this.speed + (1.0F - this.speed) * 0.05F : this.speed * 0.965F;
         float var1 = this.speed * this.speed;
         if (!this.on && var1 <= 0.005F) {
            this.stop();
         } else {
            Vec3 var2 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double var3 = var2.distanceTo(this.at);
            this.volume = var1 <= 0.0F ? 0.0F : Sources.volume(Sources.NUKE_ALARM.power(Sources.NUKE_ALARM.lwA() + 10.0 * Math.log10(var1)), this.at);
            this.pitch = this.tone * (0.5F + 0.5F * this.speed);
            if (this.volume > 0.005F) {
               float var5 = this.occlusion.open(ClientSounds.now(), var2, this.at);
               this.filterGain = SoundFilters.blockedGain(var5);
               this.filterHighs = SoundFilters.air(var3) * SoundFilters.blockedHighs(var5);
               SoundFilters.update(this, this.filterGain, this.filterHighs);
            }
         }
      }
   }
}
