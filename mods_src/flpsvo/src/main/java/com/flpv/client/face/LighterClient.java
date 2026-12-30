package com.flpv.client.face;

import com.flpv.client.gunpose.BodyScenes;
import com.flpv.face.LighterTimeline;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class LighterClient {
   private static final ArmPose POSE = create();
   private static long ticks;
   private static final Map<Integer, Long> START = new ConcurrentHashMap<>();
   private static LivingEntity rendering;
   private static float forced = -1.0F;
   private static long predicted = -1L;
   private static final Map<Integer, LighterAct> ACTS = new HashMap<>();
   private static long frameAt;

   private LighterClient() {
   }

   private static ArmPose create() {
      try {
         return ArmPose.create("FLPV_LIGHTER", false, (var0, var1x, var2) -> raise(var0, var1x, var2));
      } catch (IllegalStateException var1) {
         return ArmPose.ITEM;
      }
   }

   static void init() {
   }

   public static void start(int var0, boolean var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var1 && var2.level != null) {
         Long var3 = START.get(var0);
         if (var3 != null && ticks - var3 < 56L) {
            return;
         }

         START.put(var0, ticks);
      } else {
         START.remove(var0);
      }
   }

   @SubscribeEvent
   public static void clicked(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem() && var0.getHand() == InteractionHand.MAIN_HAND) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null && var1.screen == null && var1.player.getMainHandItem().is((Item)FLPVItems.LIGHTER.get())) {
            if (!(progress(var1.player.getId(), 0.0F) >= 0.0F)) {
               if ((FLPVFaceClient.flags(var1.player.getId()) & 2) == 0) {
                  START.put(var1.player.getId(), ticks);
                  predicted = -1L;
                  if (var1.player.isPassenger() && var1.gameMode != null) {
                     var0.setCanceled(true);
                     var0.setSwingHand(false);
                     var1.gameMode.useItem(var1.player, InteractionHand.MAIN_HAND);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void predictLight(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (!var1.isPaused()) {
            ticks++;
         }

         if (var1.player != null && var1.level != null) {
            Long var2 = START.get(var1.player.getId());
            if (var2 != null && predicted != var2) {
               if (ticks - var2 >= 27L) {
                  predicted = var2;
                  int var3 = FLPVFaceClient.flags(var1.player.getId());
                  if ((var3 & 1) != 0 && (var3 & 2) == 0) {
                     FLPVFaceClient.testSet(var1.player.getId(), var3 | 2);
                  }
               }
            }
         }
      }
   }

   public static void testForce(float var0) {
      forced = var0;
   }

   public static float progress(int var0, float var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (forced >= 0.0F && var2.player != null && var0 == var2.player.getId()) {
         return forced;
      } else {
         Long var3 = START.get(var0);
         if (var3 != null && var2.level != null) {
            float var4 = ((float)ticks + var1 - (float)var3.longValue()) / 56.0F;
            if (var4 > 1.0F) {
               START.remove(var0);
               return -1.0F;
            } else {
               return Math.max(0.0F, var4);
            }
         } else {
            return -1.0F;
         }
      }
   }

   @SubscribeEvent
   public static void drawingPlayer(Pre var0) {
      rendering = var0.getEntity();
   }

   @SubscribeEvent
   public static void drawnPlayer(Post var0) {
      rendering = null;
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      START.clear();
      rendering = null;
   }

   public static ArmPose armPose(LivingEntity var0, InteractionHand var1) {
      if (var1 != InteractionHand.MAIN_HAND) {
         return null;
      } else {
         float var2 = progress(var0.getId(), Minecraft.getInstance().getFrameTime());
         return !(var2 < 0.0F) && !leads(var0.getId()) ? POSE : null;
      }
   }

   private static void raise(HumanoidModel<?> var0, LivingEntity var1, HumanoidArm var2) {
      float var3 = LighterTimeline.lift(progress(var1.getId(), Minecraft.getInstance().getFrameTime()));
      ModelPart var4 = var2 == HumanoidArm.RIGHT ? var0.rightArm : var0.leftArm;
      float var5 = var2 == HumanoidArm.RIGHT ? 1.0F : -1.0F;
      float var6 = Mth.clamp(wrapRad(var0.head.yRot), -1.25F, 1.25F);
      float var7 = Mth.clamp(wrapRad(var0.head.xRot), -1.25F, 1.25F);
      var4.xRot = turn(var4.xRot, -1.3F + var7 * 0.5F, var3);
      var4.yRot = turn(var4.yRot, var6 - var5 * 0.35F, var3);
      var4.zRot = turn(var4.zRot, var5 * 0.3F, var3);
   }

   static float wrapRad(float var0) {
      return !Float.isFinite(var0) ? 0.0F : Mth.wrapDegrees(var0 * (180.0F / (float)Math.PI)) * (float) (Math.PI / 180.0);
   }

   static float turn(float var0, float var1, float var2) {
      float var3 = wrapRad(var0);
      return var3 + wrapRad(var1 - var3) * Mth.clamp(var2, 0.0F, 1.0F);
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         long var1 = System.nanoTime();
         float var3 = frameAt == 0L ? 0.0F : Math.min(0.1F, (float)(var1 - frameAt) / 1.0E9F);
         frameAt = var1;
         Minecraft var4 = Minecraft.getInstance();
         if (var4.level == null || var4.player == null) {
            ACTS.clear();
         } else if (!var4.isPaused()) {
            boolean var5 = holds(var4.player) || forced >= 0.0F;
            if (var5) {
               ACTS.computeIfAbsent(var4.player.getId(), LighterAct::new);
            }

            for (Integer var7 : START.keySet()) {
               ACTS.computeIfAbsent(var7, LighterAct::new);
            }

            if (!ACTS.isEmpty()) {
               for (LighterAct var9 : ACTS.values()) {
                  var9.frame(var3, var0.renderTickTime);
               }

               ACTS.values().removeIf(var2 -> var4.level.getEntity(var2.id) == null || var2.over() && (!var5 || var2.id != var4.player.getId()));
            }
         }
      }
   }

   private static boolean holds(LivingEntity var0) {
      return var0.getMainHandItem().is((Item)FLPVItems.LIGHTER.get());
   }

   public static void renderFirstPerson(RenderHandEvent var0, LocalPlayer var1) {
      ACTS.computeIfAbsent(var1.getId(), LighterAct::new).first(var0, var1);
      var0.setCanceled(true);
   }

   static void third(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, float var4) {
      LighterAct var5 = ACTS.isEmpty() ? null : ACTS.get(var3.getId());
      if (var5 != null && leads(var3.getId())) {
         var5.third(var0, var1, var2, var3, var4);
      }
   }

   static boolean leads(int var0) {
      LighterAct var1 = ACTS.isEmpty() ? null : ACTS.get(var0);
      return var1 != null
         && Minecraft.getInstance().level != null
         && Minecraft.getInstance().level.getEntity(var0) instanceof Player var2
         && holds(var2)
         && var1.leads(var2)
         && !BodyScenes.on(var2);
   }

   static double[] lead(Player var0, float var1) {
      return leads(var0.getId()) ? ACTS.get(var0.getId()).lead(var0, var1) : null;
   }

   public static void item(PoseStack var0, MultiBufferSource var1, int var2, int var3, boolean var4) {
      LighterAct var5 = var4 && rendering != null ? ACTS.get(rendering.getId()) : null;
      if (var5 == null) {
         LighterModel.draw(var0, var1, var2, var3, 0.0F, 0.0F);
      } else if (!leads(var5.id)) {
         var5.item(var0, var1, var2, var3);
      }
   }

   static float raise() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      LighterAct var1 = !ACTS.isEmpty() && var0 != null ? ACTS.get(var0.getId()) : null;
      return var1 == null ? 0.0F : var1.raise();
   }

   public static boolean anyLight() {
      return !ACTS.isEmpty() || Smoking.any();
   }

   public static int lit(Entity var0, int var1) {
      if (!(var0 instanceof Player)) {
         return var1;
      } else {
         LighterAct var2 = ACTS.isEmpty() ? null : ACTS.get(var0.getId());
         int var3 = Math.round(Math.max(var2 == null ? 0.0F : 214.0F * var2.shine(), 60.0F * Smoking.glow(var0.getId())));
         int var4 = var1 & 65535;
         return var3 <= var4 ? var1 : var1 & -65536 | var3;
      }
   }

   public static String testState(int var0) {
      LighterAct var1 = ACTS.get(var0);
      return var1 == null ? "none" : var1.state();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      @SubscribeEvent
      public static void setup(FMLClientSetupEvent var0) {
         var0.enqueueWork(LighterClient::init);
      }
   }
}
