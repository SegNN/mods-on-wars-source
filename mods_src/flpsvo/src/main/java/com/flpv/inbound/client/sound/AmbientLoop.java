package com.flpv.inbound.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class AmbientLoop extends AbstractTickableSoundInstance implements SoundFilters.Muffled {
   private static final float SLEW = 0.05F;
   private static final int ORPHAN = 10;
   private float slew;
   private float target;
   private float highs = 1.0F;
   private float open = 1.0F;
   private int quiet;
   private boolean ending;

   public AmbientLoop(SoundEvent var1, SoundSource var2, float var3, long var4) {
      this(var1, var2, var3, var4, 0.05F);
   }

   public AmbientLoop(SoundEvent var1, SoundSource var2, float var3, long var4, float var6) {
      super(var1, var2, RandomSource.create(var4));
      this.slew = var6;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.001F;
      this.pitch = var3;
      this.relative = false;
      this.attenuation = Attenuation.NONE;
   }

   public void set(Vec3 var1, Vec3 var2, float var3, double var4) {
      this.set(var1, var2, var3, var4, 1.0F);
   }

   public void set(Vec3 var1, Vec3 var2, float var3, double var4, float var6) {
      Vec3 var7 = var2.subtract(var1);
      Vec3 var8 = var7.lengthSqr() < 9.0 ? var2 : var1.add(var7.normalize().scale(3.0));
      this.x = var8.x;
      this.y = var8.y;
      this.z = var8.z;
      this.target = Math.max(0.0F, Math.min(1.0F, var3));
      this.highs = SoundFilters.air(var4);
      this.open = var6;
      this.quiet = 0;
   }

   public void set(Vec3 var1, Vec3 var2, float var3, float var4, float var5) {
      this.set(var1, var2, var3, 0.0);
      this.highs = var4;
      this.pitch = var5;
   }

   public void prime() {
      this.volume = this.target;
   }

   public void end() {
      this.ending = true;
      this.target = 0.0F;
      this.slew = Math.min(this.slew, 0.05F);
   }

   public boolean playing() {
      return !this.isStopped() && Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.containsKey(this);
   }

   public void tick() {
      if (++this.quiet > 10) {
         this.end();
      }

      this.volume = this.volume + Math.max(-this.slew, Math.min(this.slew, this.target - this.volume));
      if (this.ending && this.volume <= 0.002F) {
         this.stop();
      } else {
         SoundFilters.update(this, this.lowpassGain(), this.lowpassHighs());
      }
   }

   public boolean canStartSilent() {
      return true;
   }

   @Override
   public float lowpassGain() {
      return SoundFilters.blockedGain(this.open);
   }

   @Override
   public float lowpassHighs() {
      return this.highs * SoundFilters.blockedHighs(this.open);
   }
}
