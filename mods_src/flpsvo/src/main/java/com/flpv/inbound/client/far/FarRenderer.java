package com.flpv.inbound.client.far;

import com.flpv.inbound.client.fx.FireSmoke;
import com.flpv.inbound.client.fx.layer.FxLayer;
import com.flpv.inbound.client.fx.layer.FxLights;
import com.flpv.inbound.client.fx.layer.FxQuads;
import com.flpv.inbound.client.fx.layer.HeatPass;
import com.flpv.inbound.client.fx.layer.SourceProbes;
import com.flpv.inbound.client.nuclear.NukeRenderer;
import com.flpv.inbound.client.render.FarDraw;
import com.flpv.inbound.client.render.PlumeRenderer;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

public final class FarRenderer {
   private static final FarSprites SPRITES = new FarSprites();
   private static final int[] LAST_FRAME = new int[6];
   private static boolean smokePlanner;

   private FarRenderer() {
   }

   public static void tick() {
      FarBlasts.tick();
      FarFlightView.tick();
   }

   public static void collect(FarView var0, FxQuads var1, FxLights var2, SourceProbes var3) {
      if (!smokePlanner) {
         smokePlanner = true;
         if (!Boolean.getBoolean("inbound.smoke.inline")) {
            SmokePuffs.planner(SmokePuffs.worker());
         }
      }

      SPRITES.begin(var0, var1, var3);
      FarFlightView.budget();
      SmokePuffs.collect(var0, SPRITES);
      if (!FarBlasts.isEmpty() || !FarFlightView.isEmpty()) {
         FarBlasts.collect(var0, SPRITES, var2);
         FarFlightView.collect(var0, SPRITES, var2);
      }

      SmokePuffs.flush();
      FireSmoke.far(var0, SPRITES);
      PlumeRenderer.collect(var0, SPRITES);
      NukeRenderer.fireballs(var0, SPRITES, var2);
      SPRITES.counts(LAST_FRAME);
   }

   public static int renderModels() {
      SPRITES.models.render();
      return SPRITES.models.texture();
   }

   public static void warmup() {
      SPRITES.models.warmup();
   }

   public static FarView view(RenderLevelStageEvent var0, Minecraft var1, ClientLevel var2) {
      Camera var3 = var0.getCamera();
      float var4 = var0.getPartialTick();
      double var5 = 2.0F / (var0.getProjectionMatrix().m11() * Math.max(1, var1.getWindow().getHeight()));
      double var7 = Math.atan(0.5 * var5 * Math.hypot(var1.getWindow().getWidth(), var1.getWindow().getHeight()));
      float var9 = FarView.ambient(var2, var4);
      double var10 = FarView.exposure(var2, var4);
      Vec3 var12 = FarDraw.eye(var0);
      double var13 = Sight.range(var2.getRainLevel(var4), var2.getThunderLevel(var4));
      Vector3f[] var15 = SmokePuffs.cameraBasis();
      var15[0].set(var3.getLookVector());
      var15[1].set(var3.getLeftVector());
      var15[2].set(var3.getUpVector());
      return new FarView(
         var12,
         var15[0],
         var15[1],
         var15[2],
         var4,
         FarView.depthFar(),
         var5,
         var7,
         var9,
         var10,
         FarView.sky(var1.gameRenderer.lightTexture(), var2, var4, new Vector3f()),
         var13,
         var1.options.getEffectiveRenderDistance() * 16.0,
         var2.effects().getCloudHeight(),
         var2.getRainLevel(var4),
         Sight.Air.at(var12.y - 63.0, var13)
      );
   }

   public static String describe() {
      return FarBlasts.isEmpty() && FarFlightView.isEmpty()
         ? ""
         : "blasts: "
            + FarBlasts.describe()
            + "; projectiles: "
            + FarFlightView.describe()
            + "; frame: puffs "
            + LAST_FRAME[0]
            + ", points "
            + LAST_FRAME[1]
            + ", lights "
            + LAST_FRAME[2]
            + ", ribbons "
            + LAST_FRAME[3]
            + ", models "
            + LAST_FRAME[4]
            + ", veils "
            + LAST_FRAME[5]
            + "; layer: "
            + FxLayer.describeTiming();
   }

   public static void heat(HeatPass.Frame var0, double var1) {
      FarFlightView.heat(var0, var1);
   }

   public static double flamesAtEye() {
      return FarFlightView.flamesAtEye();
   }

   public static void reset() {
      HeatPass.forget();
      FarBlasts.reset();
      FarFlightView.reset();
      PlumeRenderer.reset();
      SmokePuffs.reset();
      Arrays.fill(LAST_FRAME, 0);
   }

   public static String describeSmoke() {
      return String.format(
         Locale.ROOT,
         "fill %.2f screens (budget %.0f, one club per gaussian %.2f, before merging %.2f), cluster share %.2f, merge level %d, veil gaussians %d, clusters %d, plan %.2f ms off-thread",
         SmokePuffs.lastFill(),
         16.0,
         SmokePuffs.lastFloor(),
         SmokePuffs.lastRaw(),
         SmokePuffs.lastShare(),
         SmokePuffs.lastLevel(),
         SmokePuffs.lastVeils(),
         SmokePuffs.lastItems(),
         SmokePuffs.lastPlanMillis()
      );
   }
}
