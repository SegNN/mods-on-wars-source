package com.flpv.client.view;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVDragTakeover;
import com.flpv.client.SafeLayer;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.couple.RingLayer;
import com.flpv.client.face.MedClient;
import com.flpv.client.face.Smoking;
import com.flpv.client.look.SideBand;
import com.flpv.client.patch.DrawnPatchLayer;
import com.flpv.client.patch.FLPVPatchLayer;
import com.flpv.kit.client.KitAttachmentLayer;
import com.flpv.ragdoll.client.RagdollCamera;
import com.tacz.guns.api.item.IGun;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FpBody {
   private static boolean drawing;
   private static Field layersField;
   private static List<RenderLayer<?, ?>> changed;
   private static List<RenderLayer<?, ?>> original;
   private static boolean drawn;
   private static boolean world;
   private static Vec3 behind = Vec3.ZERO;

   private FpBody() {
   }

   public static boolean drawing() {
      return drawing;
   }

   public static boolean ownEyes(Entity var0) {
      if (drawing) {
         return true;
      } else {
         Minecraft var1 = Minecraft.getInstance();
         if (!world || var0 == null || var0 != var1.player || var1.getCameraEntity() != var0 || !var1.options.getCameraType().isFirstPerson()) {
            return false;
         } else if (FLPVShaderPack.shadows()) {
            return false;
         } else {
            Camera var2 = var1.gameRenderer.getMainCamera();
            return !var2.isDetached() && var2.getPosition().distanceToSqr(var0.getEyePosition(var1.getFrameTime())) < 0.81;
         }
      }
   }

   @SubscribeEvent
   public static void gui(Pre var0) {
      world = false;
   }

   @SubscribeEvent
   public static void screen(net.minecraftforge.client.event.ScreenEvent.Render.Pre var0) {
      world = false;
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      world = false;
   }

   public static boolean armless() {
      return drawing && !ownArms(Minecraft.getInstance().player);
   }

   public static boolean armHidden(boolean var0) {
      return drawing && (armless() || Smoking.ownHand(Minecraft.getInstance().player, var0));
   }

   public static Vec3 behind() {
      return behind;
   }

   private static boolean applies(Minecraft var0, RenderLevelStageEvent var1) {
      LocalPlayer var2 = var0.player;
      if (var2 != null && !DrawFaults.rests("the own body") && var0.options.getCameraType().isFirstPerson() && !var1.getCamera().isDetached() && var0.getCameraEntity() == var2) {
         boolean var3 = CarryClient.carried(var2);
         if (!var2.isSpectator()
            && var2.isAlive()
            && (!var2.isPassenger() || var3)
            && !var2.isSleeping()
            && !var2.isFallFlying()
            && !var2.isAutoSpinAttack()
            && !var2.isInvisible()
            && !var2.isScoping()) {
            Pose var4 = var2.getPose();
            if (var4 != Pose.STANDING && var4 != Pose.CROUCHING) {
               return false;
            } else if (FLPVClientData.isKnocked(var2.getUUID()) || RagdollCamera.ridden() != null) {
               return false;
            } else if (MedClient.hidesBody(var2)) {
               return false;
            } else {
               Vec3 var5 = var3 ? CarryClient.eye(var2, var1.getPartialTick()) : null;
               return var1.getCamera().getPosition().distanceToSqr(var5 != null ? var5 : var2.getEyePosition(var1.getPartialTick())) < 0.81 && FpView.body();
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onStage(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_SKY) {
         drawn = false;
         world = true;
      }

      if (var0.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft var1 = Minecraft.getInstance();
         if (applies(var1, var0)) {
            LocalPlayer var2 = var1.player;
            float var3 = var0.getPartialTick();
            float var4 = var2.yBodyRot;
            float var5 = var2.yBodyRotO;
            EntityRenderDispatcher var6 = var1.getEntityRenderDispatcher();
            BufferSource var7 = var1.renderBuffers().bufferSource();

            try {
               drawing = true;
               float var8 = var2.getViewYRot(var3);
               float var9 = IGun.getIGunOrNull(var2.getMainHandItem()) == null && !CarryClient.faces(var2)
                  ? Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(var3, var5, var4) - var8), -35.0F, 35.0F)
                  : 0.0F;
               var2.yBodyRot = var2.yBodyRotO = var8 + var9;
               double var10 = CarryClient.carried(var2) ? 0.0 : (var2.isCrouching() ? 0.36 : 0.3);
               double var12 = Math.toRadians(var8 + var9);
               behind = new Vec3(Math.sin(var12) * var10, 0.0, -Math.cos(var12) * var10);
               Vec3 var14 = var0.getCamera().getPosition();
               double var15 = Mth.lerp(var3, var2.xOld, var2.getX()) - var14.x + Math.sin(var12) * var10;
               double var17 = Mth.lerp(var3, var2.yOld, var2.getY()) - var14.y;
               double var19 = Mth.lerp(var3, var2.zOld, var2.getZ()) - var14.z - Math.cos(var12) * var10;
               var6.setRenderShadow(false);
               var6.render(var2, var15, var17, var19, var8, var3, var0.getPoseStack(), var7, var6.getPackedLightCoords(var2, var3));
               var7.endBatch();
               drawn = true;
            } catch (Throwable var24) {
               DrawFaults.failed("the own body", var24);
            } finally {
               drawing = false;
               var2.yBodyRot = var4;
               var2.yBodyRotO = var5;
               restoreLayers();
               var6.setRenderShadow((Boolean)var1.options.entityShadows().get());
            }
         }
      }
   }

   private static boolean ownArms(LocalPlayer var0) {
      return emptyHands(var0) && !FLPVDragTakeover.pulling();
   }

   private static boolean emptyHands(LocalPlayer var0) {
      return var0 != null && var0.getMainHandItem().isEmpty() && var0.getOffhandItem().isEmpty();
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (drawn && emptyHands(var1.player)) {
         var0.setCanceled(true);
      }
   }

   private static void restoreLayers() {
      if (changed != null) {
         changed.clear();
         changed.addAll(original);
         original = null;
         changed = null;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void pre(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> var0) {
      if (drawing && var0.getEntity() == Minecraft.getInstance().player) {
         if (var0.getRenderer().getModel() instanceof PlayerModel var1) {
            var1.head.visible = var1.hat.visible = false;
            boolean var6 = ownArms(Minecraft.getInstance().player);
            var1.rightArm.visible = var1.rightSleeve.visible = var6 && !armHidden(true);
            var1.leftArm.visible = var1.leftSleeve.visible = var6 && !armHidden(false);
            if (changed == null) {
               List var3;
               try {
                  if (layersField == null) {
                     layersField = ObfuscationReflectionHelper.findField(LivingEntityRenderer.class, "f_115291_");
                  }

                  var3 = (List)layersField.get(var0.getRenderer());
               } catch (IllegalAccessException var5) {
                  return;
               }

               original = new ArrayList<>(var3);
               changed = var3;
               changed.removeIf(var0x -> !bodyLayer(SafeLayer.inner((RenderLayer<?, ?>)var0x)));
            }
         }
      }
   }

   private static boolean bodyLayer(Object var0) {
      return var0 instanceof HumanoidArmorLayer
         || var0 instanceof KitAttachmentLayer
         || var0 instanceof FLPVPatchLayer
         || var0 instanceof DrawnPatchLayer
         || var0 instanceof RingLayer
         || var0 instanceof SideBand;
   }
}
