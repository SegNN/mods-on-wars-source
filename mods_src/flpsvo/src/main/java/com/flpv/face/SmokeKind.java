package com.flpv.face;

import java.util.Arrays;
import java.util.List;

public enum SmokeKind {
   CIGARETTE("cigarette", 2400),
   JOINT("joint", 2400),
   CIGAR("cigar", 4800),
   PIPE("pipe", 1.32F, 6.6F, 0.72F, 0.0F, -1.35F),
   WOOD("pipe_wood", 1.31F, 6.2F, 0.79F, 0.0F, -1.5F),
   CLAY("pipe_clay", 1.39F, 8.13F, 0.52F, 14.0F, -1.17F),
   COB("pipe_cob", 1.23F, 6.4F, 0.75F, 0.0F, -1.5F),
   MEERSCHAUM("pipe_meerschaum", 1.01F, 6.99F, 0.72F, 4.0F, -1.8F),
   BRIAR("pipe_briar", 0.94F, 6.2F, 0.68F, 0.0F, -1.35F),
   CHERRY("pipe_cherry", 0.93F, 6.85F, 0.72F, 5.0F, -1.99F),
   CALABASH("pipe_calabash", 0.79F, 6.6F, 0.77F, 0.0F, -3.19F),
   CHURCHWARDEN("pipe_churchwarden", 0.6F, 10.62F, 0.59F, 6.0F, -1.55F),
   BENT("pipe_bent", 0.11F, 6.4F, 0.74F, 0.0F, -2.6F),
   VAPE("vape", 1200);

   private static final SmokeKind[] ALL = values();
   public static final List<SmokeKind> PIPES = Arrays.stream(ALL).filter(var0 -> var0.pipe).toList();
   public final String id;
   public final int burn;
   public final boolean pipe;
   public final float bowlY;
   public final float bowlZ;
   public final float bowlR;
   public final float bowlTilt;
   public final float bottom;

   private SmokeKind(String var3, int var4) {
      this(var3, var4, false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   private SmokeKind(String var3, float var4, float var5, float var6, float var7, float var8) {
      this(var3, 3600, true, var4, var5, var6, var7, var8);
   }

   private SmokeKind(String var3, int var4, boolean var5, float var6, float var7, float var8, float var9, float var10) {
      this.id = var3;
      this.burn = var4;
      this.pipe = var5;
      this.bowlY = var6;
      this.bowlZ = var7;
      this.bowlR = var8;
      this.bowlTilt = var9;
      this.bottom = var10;
   }

   public static SmokeKind of(int var0) {
      return var0 >= 0 && var0 < ALL.length ? ALL[var0] : CIGARETTE;
   }

   public boolean vape() {
      return this == VAPE;
   }

   public boolean always() {
      return this == CIGARETTE || this == JOINT;
   }
}
