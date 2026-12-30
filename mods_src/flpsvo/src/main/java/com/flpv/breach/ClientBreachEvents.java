package com.flpv.breach;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "flpv",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class ClientBreachEvents {
   private ClientBreachEvents() {
   }

   @SubscribeEvent
   public static void playSound(PlaySoundEvent var0) {
      if (ClientSuppressedGunshotSilencer.shouldMute(var0.getOriginalSound())) {
         var0.setSound(null);
      }
   }

   @SubscribeEvent
   public static void renderLevel(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES) {
         ClientEffectRenderSafety.logStartupOnce();
         ClientBloodHitFxHandler.render(var0.getPoseStack(), var0.getCamera());
      }
   }

   @SubscribeEvent
   public static void renderGui(Post var0) {
      ClientSuppressionEffectsHandler.render(var0.getGuiGraphics());
   }

   @SubscribeEvent
   public static void clientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         ClientScreenDustHandler.tick();
         ClientCameraShakeHandler.tick();
         ClientBloodHitFxHandler.tick();
         ClientSuppressionEffectsHandler.tick();
      }
   }

   @SubscribeEvent
   public static void cameraAngles(ComputeCameraAngles var0) {
      ClientCameraShakeHandler.ShakeOffset var1 = ClientCameraShakeHandler.offset((float)var0.getPartialTick());
      if (var1.roll() != 0.0F || var1.pitch() != 0.0F) {
         var0.setRoll(var0.getRoll() + var1.roll());
         var0.setPitch(var0.getPitch() + var1.pitch());
      }
   }

   @SubscribeEvent
   public static void explosionDetonate(Detonate var0) {
      if (var0.getLevel().isClientSide()) {
         ClientCameraShakeHandler.explosion(var0.getExplosion().getPosition());
         ClientSuppressionEffectsHandler.triggerExplosion(var0.getExplosion().getPosition());
      }
   }

   @SubscribeEvent
   public static void onClientDisconnect(LoggingOut var0) {
      ClientBloodHitFxHandler.clear();
      ClientScreenDustHandler.clear();
      ClientCameraShakeHandler.clear();
      ClientSuppressionEffectsHandler.clear();
   }
}
