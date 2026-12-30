package com.flpv.inbound.client.fx;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.far.FarTerrain;
import com.flpv.inbound.client.far.Sightline;
import com.flpv.inbound.client.nuclear.Deafness;
import com.flpv.inbound.client.sound.BlastSounds;
import com.flpv.inbound.client.sound.Outdoor;
import com.flpv.inbound.client.sound.SoundFilters;
import com.flpv.inbound.nuclear.model.BodySway;
import com.flpv.inbound.nuclear.model.HearingModel;
import com.flpv.inbound.nuclear.model.ShockAtBody;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BlastHit {
   private static String last = "-";

   private BlastHit() {
   }

   public static String describe() {
      return last;
   }

   static void hit(BlastSource var0, Vec3 var1, GroundMaterial var2, long var3, LocalPlayer var5, Vec3 var6, double var7) {
      double var9 = Math.max(0.5, var6.distanceTo(var1));
      ShockAtBody var11 = ShockAtBody.chemical(var0.chargeKg(), var0.surface(), var9);
      double var12 = var11.pressurePa();
      double var14 = var11.positiveSeconds();
      double var16 = HearingModel.exposure(var12, var14);
      if ((Boolean)InboundConfig.CLIENT.nukeTinnitus.get()) {
         hurtEars(var1, var2, var6, var9, var12, var14, var3);
      }

      double var18 = CameraShake.tremor(var12, var11.impulsePaSeconds(), var7, var3);
      double var20 = 0.0;
      double var22 = 0.0;
      float var24 = 0.0F;
      BodySway.Motion var25 = null;
      if (!CameraShake.carried(var5)) {
         var24 = SoundFilters.openRays(var6, Math.atan2(var1.z - var6.z, var1.x - var6.x));
         var25 = CameraShake.sway(var12, var11.dynamicPressurePa(), var24, var14, var14, var7, var6.subtract(var1), var5.getYRot(), true);
         var20 = Math.toDegrees(BodySway.peak(var25.body(), 0));
         var22 = Math.toDegrees(BodySway.peak(var25.neck(), 0));
      }

      double var26 = feel(
         (Boolean)InboundConfig.CLIENT.blastEffects.get(),
         var11,
         HearingModel.shift(var16),
         var25,
         var7,
         () -> NearLitter.front(var0, var1, var6, var11.arrivalSeconds(), var3)
      );
      last = String.format(
         Locale.ROOT,
         "body d %.0f p %.0f Pa phase %.1f ms LAE %.1f dB shift %.1f dB open %.2f lean %.2f deg neck %.2f deg tremor %.2f dose %.3f",
         var9,
         var12,
         1000.0 * var14,
         var16,
         HearingModel.shift(var16),
         var24,
         var20,
         var22,
         var18,
         var26
      );
   }

   static double feel(boolean var0, ShockAtBody var1, double var2, @Nullable BodySway.Motion var4, double var5, Runnable var7) {
      if (!var0) {
         return 0.0;
      } else {
         var7.run();
         return Concussion.front(var1, var2, var4, var5);
      }
   }

   private static void hurtEars(Vec3 var0, GroundMaterial var1, Vec3 var2, double var3, double var5, double var7, long var9) {
      ClientLevel var11 = Minecraft.getInstance().level;
      double var12 = 0.0;
      double var14 = 1.0;
      if (var11 != null) {
         double var16 = Sightline.trace(FarTerrain.of(var11), var0.x, var0.y + 1.0, var0.z, var2.x, var2.y, var2.z)
            .pathDifference();
         Outdoor.Path var18 = BlastSounds.path(var3, var16, 1.0, var1.porosity);
         if (var18 != null) {
            var12 = Outdoor.pressureLoss(var18);
            var14 = Outdoor.pressureHighs(var18);
         }
      }

      Deafness.blast(HearingModel.exposure(var5, var7) - var12 + 20.0 * Math.log10(Math.max(0.001, var14)), var5 / 1000.0 * Math.pow(10.0, -var12 / 20.0), var9);
   }
}
