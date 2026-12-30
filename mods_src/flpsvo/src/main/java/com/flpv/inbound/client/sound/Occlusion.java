package com.flpv.inbound.client.sound;

import net.minecraft.world.phys.Vec3;

final class Occlusion {
   static final float SMOOTH = 0.2F;
   private float open = 1.0F;
   private long tick = -1L;

   float open(double var1, Vec3 var3, Vec3 var4) {
      long var5 = (long)var1;
      if (var5 != this.tick) {
         this.tick = var5;
         this.open = this.open + (SoundFilters.open(var3, var4) - this.open) * 0.2F;
      }

      return this.open;
   }
}
