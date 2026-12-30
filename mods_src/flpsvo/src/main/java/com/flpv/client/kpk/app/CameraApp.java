package com.flpv.client.kpk.app;

import com.flpv.client.atmo.FLPVAtmosphere;
import com.flpv.client.kpk.KpkCameraFeed;
import com.flpv.weed.client.WeedCameraClient;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public final class CameraApp extends StyledApp {
   private static final int FRAME = -1;
   private static final int FOUND = -6561443;
   private static final int REC = -1096636;
   private long shotAt;
   private double seen = -1.0;

   public CameraApp(Runnable var1) {
      super(var1);
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPYGLASS_USE, 1.2F));
   }

   @Override
   protected void update(float var1) {
      KpkCameraFeed.want();
      this.seen = WeedCameraClient.inFrame();
   }

   private void shoot() {
      long var1 = System.currentTimeMillis();
      if (var1 - this.shotAt >= 900L) {
         this.shotAt = var1;
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.6F));
         AppsClient.send("weed", 33);
      }
   }

   private void dust() {
      float var1 = FLPVAtmosphere.stormStrength();
      if (!(var1 < 0.03F)) {
         this.fill(0.0F, 0.0F, this.W, this.H, Math.min(255, Math.round(170.0F * var1)) << 24 | 13217410);
         long var2 = System.currentTimeMillis();
         int var4 = (int)(70.0F * var1);

         for (int var5 = 0; var5 < var4; var5++) {
            long var6 = var5 * -7046029254386353131L;
            var6 ^= var6 >>> 29;
            float var8 = ((float)(var6 & 65535L) / 65535.0F * this.W + (float)var2 * (0.35F + (float)(var6 >>> 16 & 7L) * 0.06F)) % this.W;
            float var9 = ((float)(var6 >>> 24 & 65535L) / 65535.0F * this.H + (float)var2 * 0.04F * (float)((var6 >>> 40 & 3L) - 1L)) % this.H;
            if (var9 < 0.0F) {
               var9 += this.H;
            }

            float var10 = (float)(18L + (var6 >>> 44 & 31L));
            this.fill(var8, var9, var8 + var10, var9 + 3.0F, (int)(60.0F * var1) << 24 | 7911144);
         }
      }
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -16777216);
      int var1 = KpkCameraFeed.texture();
      if (var1 != 0) {
         float var2 = KpkCameraFeed.aspect();
         float var3 = this.W / this.H;
         float var4 = 0.0F;
         float var5 = 1.0F;
         float var6 = 0.0F;
         float var7 = 1.0F;
         if (var2 > var3) {
            float var8 = (1.0F - var3 / var2) / 2.0F;
            var4 = var8;
            var5 = 1.0F - var8;
         } else {
            float var19 = (1.0F - var2 / var3) / 2.0F;
            var6 = var19;
            var7 = 1.0F - var19;
         }

         this.texIdUv(var1, 0.0F, 0.0F, this.W, this.H, var4, var6, var5, var7, -1);
         this.dust();
      }

      int var13 = this.seen >= 0.0 ? -6561443 : -1;
      float var14 = 34.0F;
      float var15 = 70.0F;
      float var16 = 5.0F;
      this.corner(var14, var14, var15, var16, 1, 1, var13);
      this.corner(this.W - var14, var14, var15, var16, -1, 1, var13);
      this.corner(var14, this.H - var14, var15, var16, 1, -1, var13);
      this.corner(this.W - var14, this.H - var14, var15, var16, -1, -1, var13);
      float var17 = this.seen >= 0.0 ? 34.0F : 44.0F;
      float var18 = this.W / 2.0F;
      float var20 = this.H / 2.0F;
      this.corner(var18 - var17, var20 - var17, 14.0F, 3.0F, 1, 1, var13);
      this.corner(var18 + var17, var20 - var17, 14.0F, 3.0F, -1, 1, var13);
      this.corner(var18 - var17, var20 + var17, 14.0F, 3.0F, 1, -1, var13);
      this.corner(var18 + var17, var20 + var17, 14.0F, 3.0F, -1, -1, var13);
      this.circle(var18, var20, 3.0F, var13);
      if (System.currentTimeMillis() / 500L % 2L == 0L) {
         this.circle(var14 + 22.0F, var14 + 30.0F, 9.0F, -1096636);
      }

      this.textMid("REC", var14 + 40.0F, var14 + 30.0F, 20.0F, -1, 0);
      if (this.seen >= 0.0) {
         this.textMid(String.format(Locale.ROOT, "%.1f М", this.seen), this.W - var14 - 20.0F, var14 + 30.0F, 20.0F, -6561443, 2);
      }

      float var9 = this.H - var14 - 52.0F;
      this.circle(var18, var9, 34.0F, 1711276032);
      this.ring(var18, var9, 34.0F, 5.0F, -1);
      this.circle(var18, var9, System.currentTimeMillis() - this.shotAt < 160L ? 22.0F : 26.0F, var13);
      this.click(0.0F, 0.0F, this.W, this.H, this::shoot);
      long var10 = System.currentTimeMillis() - this.shotAt;
      if (var10 < 260L) {
         int var12 = Math.max(0, Math.min(255, Math.round(230.0F * (1.0F - (float)var10 / 260.0F))));
         this.fill(0.0F, 0.0F, this.W, this.H, var12 << 24 | 16777215);
      }
   }

   private void corner(float var1, float var2, float var3, float var4, int var5, int var6, int var7) {
      this.fill(var5 > 0 ? var1 : var1 - var3, var6 > 0 ? var2 : var2 - var4, var5 > 0 ? var1 + var3 : var1, var6 > 0 ? var2 + var4 : var2, var7);
      this.fill(var5 > 0 ? var1 : var1 - var4, var6 > 0 ? var2 : var2 - var3, var5 > 0 ? var1 + var4 : var1, var6 > 0 ? var2 + var3 : var2, var7);
   }
}
