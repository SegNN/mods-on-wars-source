package com.flpv.inbound.client.fx;

import com.flpv.inbound.warhead.GroundMaterial;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class FxParticles {
   private FxParticles() {
   }

   static ParticleOptions block(GroundMaterial var0) {
      return new BlockParticleOption(ParticleTypes.BLOCK, var0.particleBlock());
   }

   static ParticleOptions fallingDust(GroundMaterial var0) {
      return new BlockParticleOption(ParticleTypes.FALLING_DUST, var0.particleBlock());
   }

   static ParticleOptions dust(GroundMaterial var0, float var1) {
      return new DustParticleOptions(new Vector3f(var0.r, var0.g, var0.b), var1);
   }

   static Vec3 ground(Level var0, Vec3 var1, double var2, double var4) {
      double var6 = Math.toRadians(var2);
      double var8 = var1.x - Math.sin(var6) * var4;
      double var10 = var1.z + Math.cos(var6) * var4;
      int var12 = var0.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(var8), (int)Math.floor(var10));
      return new Vec3(var8, var12, var10);
   }
}
