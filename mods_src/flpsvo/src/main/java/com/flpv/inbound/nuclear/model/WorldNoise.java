package com.flpv.inbound.nuclear.model;

import com.flpv.inbound.util.noise.FastNoiseLite;

public final class WorldNoise {
   static final double STD = 0.333;
   static final double PATCH_M = 90.0;
   static final double MIN_PATCH_BLOCKS = 12.0;
   private static final double WARP_M = 30.0;
   private static final double WARP_WAVE_M = 150.0;
   private final FastNoiseLite noise = new FastNoiseLite();
   private final FastNoiseLite warp = new FastNoiseLite();
   private final double metresPerBlock;

   public WorldNoise(long var1, double var3) {
      this.metresPerBlock = Math.min(1.0 / var3, 7.5);
      int var5 = (int)(var1 ^ var1 >>> 32);
      this.noise.SetSeed(var5);
      this.noise.SetNoiseType(FastNoiseLite.NoiseType.OpenSimplex2);
      this.noise.SetFrequency(0.011111111F);
      this.noise.SetFractalType(FastNoiseLite.FractalType.FBm);
      this.noise.SetFractalOctaves(4);
      this.noise.SetFractalLacunarity(2.0F);
      this.noise.SetFractalGain(0.5F);
      this.warp.SetSeed(var5 * 31 + 7);
      this.warp.SetDomainWarpType(FastNoiseLite.DomainWarpType.OpenSimplex2);
      this.warp.SetDomainWarpAmp(30.0F);
      this.warp.SetFrequency(0.006666667F);
   }

   public double at(double var1, double var3, int var5) {
      FastNoiseLite.Vector2 var6 = new FastNoiseLite.Vector2(var1 * this.metresPerBlock + var5 * 7919.0, var3 * this.metresPerBlock - var5 * 6271.0);
      this.warp.DomainWarp(var6);
      return this.noise.GetNoise(var6.x, var6.y) / 0.333;
   }

   public double at(double var1, double var3, double var5, int var7) {
      FastNoiseLite.Vector3 var8 = new FastNoiseLite.Vector3(
         var1 * this.metresPerBlock + var7 * 7919.0, var3 * this.metresPerBlock + var7 * 3301.0, var5 * this.metresPerBlock - var7 * 6271.0
      );
      this.warp.DomainWarp(var8);
      return this.noise.GetNoise(var8.x, var8.y, var8.z) / 0.333;
   }
}
