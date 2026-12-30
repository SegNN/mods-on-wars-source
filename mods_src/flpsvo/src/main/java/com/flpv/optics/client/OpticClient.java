package com.flpv.optics.client;

import com.flpv.optics.OpticItem;
import com.flpv.optics.OpticKind;
import java.util.EnumMap;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class OpticClient {
   private static final float RAISE_SECONDS = 0.26F;
   private static final float LOWER_SECONDS = 0.14F;
   private static final float READOUT_SECONDS = 9.0F;
   private static final float ROLL_SECONDS = 0.45F;
   private static final float PULSE_SECONDS = 0.4F;
   private static final Set<ResourceLocation> HIDDEN = Set.of(
      VanillaGuiOverlay.HOTBAR.id(),
      VanillaGuiOverlay.PLAYER_HEALTH.id(),
      VanillaGuiOverlay.ARMOR_LEVEL.id(),
      VanillaGuiOverlay.FOOD_LEVEL.id(),
      VanillaGuiOverlay.AIR_LEVEL.id(),
      VanillaGuiOverlay.MOUNT_HEALTH.id(),
      VanillaGuiOverlay.JUMP_BAR.id(),
      VanillaGuiOverlay.EXPERIENCE_BAR.id(),
      VanillaGuiOverlay.ITEM_NAME.id()
   );
   private static OpticKind kind;
   private static boolean looking;
   private static boolean attackWasDown;
   private static float raise;
   private static int stage;
   private static final EnumMap<OpticKind, Integer> LEFT_AT = new EnumMap<>(OpticKind.class);
   private static double lnZoom;
   private static double lnZoomSpeed;
   private static float focus;
   private static double fov = 70.0;
   private static long lastNanos;
   private static double clock;
   private static double meters = -1.0;
   private static double measuredAt = -1.0E9;
   private static double savedSensitivity = Double.NaN;
   static Float forcedRaise;

   private OpticClient() {
   }

   public static OpticKind kind() {
      return kind;
   }

   public static float raise() {
      return raise;
   }

   public static float raiseEased() {
      return smooth(raise);
   }

   private static float smooth(float var0) {
      float var1 = Mth.clamp(var0, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   public static float zoom() {
      return (float)Math.exp(lnZoom);
   }

   public static double seconds() {
      return clock;
   }

   static void reset() {
      kind = null;
      looking = false;
      raise = 0.0F;
      lnZoom = 0.0;
      lnZoomSpeed = 0.0;
      focus = 0.0F;
      meters = -1.0;
      measuredAt = -1.0E9;
      restoreSensitivity();
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         Minecraft var1 = Minecraft.getInstance();
         long var2 = System.nanoTime();
         float var4 = lastNanos == 0L ? 0.0F : Math.min(0.1F, (float)(var2 - lastNanos) / 1.0E9F);
         lastNanos = var2;
         clock += var4;
         LocalPlayer var5 = var1.player;
         boolean var6 = var5 != null
            && var1.level != null
            && var1.screen == null
            && var1.options.getCameraType() == CameraType.FIRST_PERSON
            && var5.isUsingItem()
            && var5.getUseItem().getItem() instanceof OpticItem;
         if (var6) {
            OpticKind var7 = ((OpticItem)var5.getUseItem().getItem()).kind();
            if (kind != var7) {
               kind = var7;
               stage = LEFT_AT.getOrDefault(kind, kind.defaultStage());
               meters = -1.0;
               measuredAt = -1.0E9;
            }
         }

         looking = var6;
         raise = Mth.clamp(raise + (var6 ? var4 / 0.26F : -var4 / 0.14F), 0.0F, 1.0F);
         if (forcedRaise != null && var6) {
            raise = forcedRaise;
         }

         if (raise <= 0.0F && !var6) {
            kind = null;
            lnZoom = 0.0;
            lnZoomSpeed = 0.0;
            focus = 0.0F;
         }

         double var12 = var6 && raise > 0.55F && kind != null ? Math.log(kind.zoom(stage)) : 0.0;
         double var9 = lnZoom;
         lnZoom = lnZoom + (var12 - lnZoom) * (1.0 - Math.exp(-var4 * 8.0F));
         lnZoomSpeed = var4 > 0.0F ? Math.abs(lnZoom - var9) / var4 : 0.0;
         focus = focus + ((float)Mth.clamp(lnZoomSpeed * 0.45, 0.0, 1.0) - focus) * (float)(1.0 - Math.exp(-var4 * 14.0F));
         steerSensitivity(var1, var6 && raise > 0.05F);
         boolean var11 = var1.options.keyAttack.isDown();
         if (var6 && kind == OpticKind.RANGEFINDER && raise > 0.7F && var11 && !attackWasDown) {
            measure(var1);
         }

         attackWasDown = var11;
      }
   }

   private static void steerSensitivity(Minecraft var0, boolean var1) {
      OptionInstance var2 = var0.options.sensitivity();
      if (var1 && zoom() > 1.02F) {
         if (Double.isNaN(savedSensitivity)) {
            savedSensitivity = (Double)var2.get();
         }

         double var3 = savedSensitivity * 0.6 + 0.2;
         double var5 = var3 * Math.pow(zoom(), -0.2833333333333333);
         var2.set(Mth.clamp((var5 - 0.2) / 0.6, 0.0, 1.0));
      } else {
         restoreSensitivity();
      }
   }

   private static void restoreSensitivity() {
      if (!Double.isNaN(savedSensitivity)) {
         Minecraft.getInstance().options.sensitivity().set(savedSensitivity);
         savedSensitivity = Double.NaN;
      }
   }

   private static void measure(Minecraft var0) {
      Camera var1 = var0.gameRenderer.getMainCamera();
      Vec3 var2 = var1.getPosition();
      meters = Rangefinder.measure(var0, var2, Rangefinder.direction(var1, fov));
      measuredAt = clock;
      var0.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), meters < 0.0 ? 0.7F : 1.7F, 0.6F));
   }

   static String readout() {
      double var0 = clock - measuredAt;
      return var0 > 9.0 ? null : Rangefinder.format(meters, (float)(var0 / 0.45F));
   }

   static double measuredMeters() {
      return meters;
   }

   static void stepStage(int var0) {
      if (kind != null) {
         stage = Mth.clamp(stage + var0, 0, kind.stages() - 1);
         LEFT_AT.put(kind, stage);
      }
   }

   static void showReading(double var0) {
      meters = var0;
      measuredAt = clock - 0.45F - 0.01;
   }

   private static float pulse() {
      return (float)Mth.clamp(1.0 - (clock - measuredAt) / 0.4F, 0.0, 1.0);
   }

   @SubscribeEvent
   public static void fieldOfView(ComputeFov var0) {
      if (var0.usedConfiguredFov()) {
         double var1 = Math.exp(lnZoom);
         if (var1 > 1.0005) {
            var0.setFOV(Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(var0.getFOV()) / 2.0) / var1)));
         }

         fov = var0.getFOV();
      }
   }

   @SubscribeEvent
   public static void shake(ComputeCameraAngles var0) {
      float var1 = smooth((raise - 0.6F) / 0.4F);
      if (!(var1 <= 0.0F) && kind != null) {
         Minecraft var2 = Minecraft.getInstance();
         double var3 = var2.player != null && var2.player.isCrouching() ? 0.3 : 1.0;
         double var5 = fov / 1080.0 * 10.0 * var3 * var1 * (kind == OpticKind.RANGEFINDER ? 0.8 : 1.0);
         double var7 = clock;
         double var9 = Math.sin(var7 * 1.7) * 0.55 + Math.sin(var7 * 3.1 + 1.1) * 0.28 + Math.sin(var7 * 0.53) * 0.45;
         double var11 = Math.sin(var7 * 1.3 + 2.0) * 0.45 + Math.sin(var7 * 2.6) * 0.28 + Math.sin(var7 * 0.41 + 0.7) * 0.45 + Math.sin(var7 * 1.05) * 0.35;
         var0.setYaw((float)(var0.getYaw() + var9 * var5));
         var0.setPitch((float)(var0.getPitch() + var11 * var5));
         var0.setRoll((float)(var0.getRoll() + Math.sin(var7 * 0.9 + 0.3) * var5 * 0.25));
      }
   }

   @SubscribeEvent
   public static void lens(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL && kind != null) {
         float var1 = smooth((raise - 0.3F) / 0.7F);
         if (!(var1 <= 0.0F)) {
            Minecraft var2 = Minecraft.getInstance();
            OpticReticle.Aperture var3 = kind == OpticKind.RANGEFINDER ? OpticReticle.RANGEFINDER_APERTURE : OpticReticle.BINOCULARS_APERTURE;
            float var4 = var2.getMainRenderTarget().width;
            float var5 = var2.getMainRenderTarget().height;
            float var6 = var5 / 1080.0F;
            float var7 = (var4 / 2.0F + (var3.centerX() - 960.0F) * var6) / var4;
            float var8 = 1.0F - var3.centerY() * var6 / var5;
            float var9 = var3.radius() / 1080.0F;
            OpticPost.Look var10 = kind == OpticKind.RANGEFINDER
               ? new OpticPost.Look(var1, 0.006F, 0.5F, 0.15F, 0.3F, 0.035F, 0.0F, 0.95F, 1.12F, 0.93F, 1.04F, 1.0F, var7, var8, var9)
               : new OpticPost.Look(var1, 0.01F, 0.35F, 0.35F, 0.38F, 0.02F, 0.0F, 1.12F, 1.08F, 0.97F, 1.0F, 1.04F, var7, var8, var9);
            OpticPost.apply(var2, var0.getPartialTick(), clock, var10);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void overlay(Pre var0) {
      if (kind != null) {
         float var1 = smooth((raise - 0.35F) / 0.65F);
         if (var1 > 0.0F) {
            float var2 = 1.0F + 0.55F * (1.0F - var1) * (1.0F - var1);
            String var3 = kind == OpticKind.RANGEFINDER ? readout() : null;
            OpticOverlay.draw(var0.getGuiGraphics(), kind, var1, var2, fov, var3, kind == OpticKind.RANGEFINDER ? pulse() : 0.0F);
         }

         if (raise > 0.12F) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void hud(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre var0) {
      if (kind != null) {
         ResourceLocation var1 = var0.getOverlay().id();
         if (raise > 0.3F && var1.equals(VanillaGuiOverlay.CROSSHAIR.id())) {
            var0.setCanceled(true);
         }

         if (raise > 0.9F && HIDDEN.contains(var1)) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent var0) {
      if (kind != null && raise >= 0.45F) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void wheel(MouseScrollingEvent var0) {
      if (looking && kind != null && !(raise < 0.5F)) {
         var0.setCanceled(true);
         if (kind.stages() > 1 && var0.getScrollDelta() != 0.0) {
            int var1 = Mth.clamp(stage + (var0.getScrollDelta() > 0.0 ? 1 : -1), 0, kind.stages() - 1);
            if (var1 != stage) {
               stage = var1;
               LEFT_AT.put(kind, stage);
               Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPYGLASS_USE, 1.5F + 0.1F * stage, 0.35F));
            }
         }
      }
   }

   @SubscribeEvent
   public static void screenOpening(Opening var0) {
      restoreSensitivity();
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      reset();
      OpticPost.release();
   }

   @SubscribeEvent
   public static void shuttingDown(GameShuttingDownEvent var0) {
      restoreSensitivity();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void setup(FMLClientSetupEvent var0) {
         var0.enqueueWork(OpticPoses::init);
      }

      @SubscribeEvent
      public static void reload(RegisterClientReloadListenersEvent var0) {
         var0.registerReloadListener((ResourceManagerReloadListener)var0x -> OpticPost.release());
      }
   }
}
