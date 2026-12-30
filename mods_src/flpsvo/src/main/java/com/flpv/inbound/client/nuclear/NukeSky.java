package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.far.Sight;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.MushroomModel;
import com.flpv.inbound.nuclear.model.ThermalModel;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;

public final class NukeSky {
   private static float rain;
   private static boolean rainTarget;
   private static final double[] CENTRE = new double[3];

   private NukeSky() {
   }

   public static float blackRain() {
      return rain;
   }

   public static boolean inBlackRain() {
      return rainTarget;
   }

   static void tick(ClientLevel var0) {
      Vec3 var1 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      boolean var2 = false;
      if (Detonation.underOpenSky(var0, var1)) {
         for (ClientNuclear.Active var4 : ClientNuclear.detonations()) {
            if (var4.d.blackRain(var1.x, var1.z, var0.getGameTime() - var4.d.gameTime())) {
               var2 = true;
               break;
            }
         }
      }

      rainTarget = var2;
      rain = Mth.clamp(rain + (var2 ? 0.02F : -0.03F), 0.0F, 1.0F);
   }

   static void reset() {
      rain = 0.0F;
      rainTarget = false;
   }

   static float amber(ClientNuclear.Active var0, Vec3 var1, float var2) {
      MushroomModel.Shape var3 = MushroomField.shape(var0, var2);
      if (var3 == null) {
         return 0.0F;
      } else {
         Detonation var4 = var0.d;
         MushroomField.centre(var0, var3, CENTRE);
         double var5 = var4.metres(
            Math.sqrt(Mth.square(CENTRE[0] - var1.x) + Mth.square(CENTRE[1] - var1.y) + Mth.square(CENTRE[2] - var1.z))
         );
         ClientLevel var7 = Minecraft.getInstance().level;
         float var8 = var7 == null ? 1.0F : FarView.ambient(var7, var2);
         double var9 = ThermalModel.transmittance(var5, var4.visibility());
         double var11 = Sight.adapted(MushroomModel.light(var3, var4.yieldKt(), var4.surface(), var5), var8) * var9;
         return (float)(var11 / (1.0 + var11));
      }
   }

   public static void fogColor(ComputeFogColor var0) {
      if (!ClientNuclear.isEmpty() || !(rain <= 0.0F)) {
         float var1 = (float)var0.getPartialTick();
         float var2 = var0.getRed();
         float var3 = var0.getGreen();
         float var4 = var0.getBlue();
         Vec3 var5 = var0.getCamera().getPosition();
         float var6 = 0.0F;
         float var7 = 0.0F;

         for (ClientNuclear.Active var9 : ClientNuclear.detonations()) {
            Detonation var10 = var9.d;
            var7 = Math.max(var7, amber(var9, var5, var1));
            double var11 = var5.distanceTo(var10.burst());
            double var13 = 1.0 - var11 / (var10.radiusMax() * 2.0);
            if (!(var13 <= 0.0)) {
               double var15 = (var9.ticks(var1) - var10.arrivalTicks(var11)) / (20.0 * var10.scale());
               if (!(var15 < 0.5)) {
                  var6 = Math.max(var6, (float)(0.45 * var13 * Math.exp(-var15 / 45.0) * CloudPuffs.smooth(0.5, 4.0, var15)));
               }
            }
         }

         var2 = Mth.lerp(var7 * 0.5F, var2, 1.0F);
         var3 = Mth.lerp(var7 * 0.5F, var3, 0.6F);
         var4 = Mth.lerp(var7 * 0.5F, var4, 0.3F);
         var2 = Mth.lerp(var6, var2, 0.62F);
         var3 = Mth.lerp(var6, var3, 0.38F);
         var4 = Mth.lerp(var6, var4, 0.2F);
         var2 = Mth.lerp(rain * 0.75F, var2, 0.2F);
         var3 = Mth.lerp(rain * 0.75F, var3, 0.19F);
         var4 = Mth.lerp(rain * 0.75F, var4, 0.17F);
         float var29 = NukeFlash.whiteness(var1);
         var2 = Mth.lerp(var29, var2, 1.0F);
         var3 = Mth.lerp(var29, var3, 0.97F);
         var4 = Mth.lerp(var29, var4, 0.9F);
         var0.setRed(var2);
         var0.setGreen(var3);
         var0.setBlue(var4);
      }
   }

   public static void fog(RenderFog var0) {
      if (!(rain <= 0.0F)) {
         float var1 = Mth.lerp(rain, var0.getFarPlaneDistance(), Math.min(var0.getFarPlaneDistance(), 48.0F));
         var0.setFarPlaneDistance(var1);
         var0.setNearPlaneDistance(Math.min(var0.getNearPlaneDistance(), var1 * 0.1F));
         var0.setFogShape(FogShape.SPHERE);
         var0.setCanceled(true);
      }
   }
}
