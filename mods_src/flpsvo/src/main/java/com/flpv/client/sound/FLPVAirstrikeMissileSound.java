package com.flpv.client.sound;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.FLPVClientData;
import com.flpv.data.AirstrikeTrack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class FLPVAirstrikeMissileSound extends AbstractTickableSoundInstance {
   private static final double HEAR_RANGE = 500.0;
   private static final double FULL_RANGE = 60.0;
   private static final float MAX_VOLUME = 2.0F;
   private final int trackId;
   private Vec3 lastPos;
   private boolean playedDivingClose = false;
   private boolean playedFlybyWhoosh = false;

   public FLPVAirstrikeMissileSound(int var1, Vec3 var2) {
      super((SoundEvent)FLPVSoundEvents.AIRSTRIKE_MISSILE_ROAR.get(), SoundSource.PLAYERS, RandomSource.create());
      this.trackId = var1;
      this.lastPos = var2;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.01F;
      this.pitch = 1.0F;
      this.attenuation = Attenuation.NONE;
      this.relative = false;
      if (var2 != null) {
         this.x = var2.x;
         this.y = var2.y;
         this.z = var2.z;
      }

      Minecraft var3 = Minecraft.getInstance();
      if (var3.player != null && var2 != null) {
         Vec3 var4 = var3.player.position();
         double var5 = var4.x - var2.x;
         double var7 = (var4.y - var2.y) * 0.4;
         double var9 = var4.z - var2.z;
         double var11 = Math.sqrt(var5 * var5 + var7 * var7 + var9 * var9);
         if (var11 <= 500.0) {
            float var13 = (float)Mth.clamp(1.0 - (var11 - 60.0) / 440.0, 0.0, 1.0);
            this.volume = (float)Math.pow(var13, 1.4) * 2.0F;
         } else {
            this.volume = 0.0F;
         }
      }
   }

   public void tick() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.player.isAlive() && var1.level != null) {
         AirstrikeTrack var2 = null;

         for (AirstrikeTrack var4 : FLPVClientData.airstrikes()) {
            if (var4.id() == this.trackId) {
               var2 = var4;
               break;
            }
         }

         if (var2 != null && !var2.isImpacted()) {
            float var26 = (float)var2.trajectory().progress(var2.elapsedTicks());
            if (!(var26 >= 1.0F) && !(var2.secondsLeft() <= 0.05F)) {
               Vec3 var27 = var2.trajectory().positionAt(var26);
               this.x = var27.x;
               this.y = var27.y;
               this.z = var27.z;
               Vec3 var5 = var1.player.position();
               double var6 = var5.x - var27.x;
               double var8 = (var5.y - var27.y) * 0.4;
               double var10 = var5.z - var27.z;
               double var12 = Math.sqrt(var6 * var6 + var8 * var8 + var10 * var10);
               if (var12 > 500.0) {
                  this.volume = 0.0F;
               } else {
                  float var14 = (float)Mth.clamp(1.0 - (var12 - 60.0) / 440.0, 0.0, 1.0);
                  float var15 = (float)Math.pow(var14, 1.4) * 2.0F;
                  this.volume = var15;
                  if (this.lastPos != null) {
                     double var16 = Math.sqrt(var5.distanceToSqr(this.lastPos));
                     double var18 = Math.sqrt(var5.distanceToSqr(var27));
                     double var20 = var16 - var18;
                     float var22 = (float)Mth.clamp(var20 * 0.035, -0.2, 0.25);
                     this.pitch = 0.98F + var22;
                  }

                  this.lastPos = var27;
                  double var28 = Math.sqrt(var5.distanceToSqr(var2.target()));
                  double var29 = Math.sqrt(var5.distanceToSqr(var27));
                  if (!this.playedDivingClose && var2.secondsLeft() <= 3.5F && (var28 <= 350.0 || var29 <= 300.0)) {
                     this.playedDivingClose = true;
                     double var30 = Math.min(var27.y, var5.y + 16.0);
                     double var31 = (var27.x + var5.x) * 0.5;
                     double var24 = (var27.z + var5.z) * 0.5;
                     var1.level
                        .playLocalSound(var31, var30, var24, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_INCOMING_CLOSE.get(), SoundSource.PLAYERS, 8.0F, 1.0F, false);
                  }

                  if (!this.playedFlybyWhoosh && var29 < 120.0) {
                     this.playedFlybyWhoosh = true;
                     var1.level
                        .playLocalSound(
                           var27.x,
                           Math.min(var27.y, var5.y + 12.0),
                           var27.z,
                           (SoundEvent)FLPVSoundEvents.AIRSTRIKE_FLYBY.get(),
                           SoundSource.PLAYERS,
                           6.0F,
                           1.0F,
                           false
                        );
                  }
               }
            } else {
               this.stop();
            }
         } else {
            this.stop();
         }
      } else {
         this.stop();
      }
   }
}
