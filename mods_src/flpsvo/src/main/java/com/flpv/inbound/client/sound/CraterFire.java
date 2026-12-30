package com.flpv.inbound.client.sound;

import com.flpv.inbound.client.fx.FuelBurn;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.util.Air;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

final class CraterFire {
   private final FuelBurn burn;
   private final ClientLevel world;
   private int age;
   float open = Float.NaN;
   long rayAt = Long.MIN_VALUE;
   int turn;
   boolean heard;
   private float volume;
   double azimuth;
   private double distance;

   CraterFire(FuelBurn var1, ClientLevel var2, int var3) {
      this.burn = var1;
      this.world = var2;
      this.age = var3;
   }

   static double heat(FuelBurn var0, double var1, double var3) {
      return var0.law().watts() * var0.share(var1 - var3 / 343.0);
   }

   static float volume(Sources.Source var0, double var1, Vec3 var3, Vec3 var4, Propagation.Weather var5) {
      Sources.Source var6 = var0.power(Sources.flame(var1, var0.spectrum()));
      double var7 = Sources.gain(var6, var3, var4, var5);
      return var7 > 0.0 ? Loudness.volume(var7, var6.fileLufs()) : 0.0F;
   }

   boolean tick(Minecraft var1) {
      return var1.level != this.world ? false : this.hear(var1.gameRenderer.getMainCamera().getPosition(), Air.weather(this.world));
   }

   boolean hear(Vec3 var1, Propagation.Weather var2) {
      Vec3 var3 = this.burn.centre();
      this.distance = var3.distanceTo(var1);
      double var4 = this.age++ / 20.0;
      double var6 = var4 - this.distance / 343.0;
      double var8 = heat(this.burn, var4, this.distance);
      if (!(var6 >= this.burn.law().seconds()) && (!(var6 > 0.0) || !(var8 <= 0.0)) && !(var4 > this.burn.law().seconds() + 60.0)) {
         this.volume = !(var8 <= 0.0) && !(this.distance > 20580.0) ? volume(Sources.BLAST_FIRE, var8, var3, var1, var2) : 0.0F;
         this.heard = this.volume > 0.0F;
         this.azimuth = Math.atan2(var3.z - var1.z, var3.x - var1.x);
         return true;
      } else {
         return false;
      }
   }

   void mix(Quarters var1, SoundFilters.Path var2, float var3) {
      if (this.heard) {
         var1.add(this.azimuth, this.volume, SoundFilters.blockedGain(var3), var2.air(this.distance) * SoundFilters.blockedHighs(var3));
      }
   }

   boolean rayed() {
      return !Float.isNaN(this.open);
   }

   Vec3 burnCentre() {
      return this.burn.centre();
   }

   double wattsNow(Vec3 var1) {
      double var2 = this.burn.centre().distanceTo(var1);
      return heat(this.burn, (this.age - 1) / 20.0, var2);
   }

   void ray(Vec3 var1, SoundFilters.Path var2, long var3) {
      this.open = var2.open(var1, this.burn.centre().add(0.0, 1.5, 0.0));
      this.rayAt = var3;
   }
}
