package com.flpv.client.face;

import com.flpv.client.BlastFx;
import com.flpv.client.FLPVClientData;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.face.DrinkTimeline;
import com.flpv.face.HeartRace;
import com.flpv.item.EnergyDrinkItem;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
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
public final class DrinkClient {
   public static final float GRIP = 2.7F;
   private static final ArmPose POSE = create();
   private static final Map<Integer, Long> START = new HashMap<>();
   private static final Map<Integer, DrinkAct> ACTS = new HashMap<>();
   private static long ticks;
   private static long frameAt;
   private static LivingEntity rendering;
   private static final ResourceLocation VIGNETTE = new ResourceLocation("textures/misc/vignette.png");

   private DrinkClient() {
   }

   private static ArmPose create() {
      try {
         return ArmPose.create("FLPV_DRINK", false, DrinkClient::raise);
      } catch (IllegalStateException var1) {
         return ArmPose.ITEM;
      }
   }

   static void init() {
   }

   public static void begin(Player var0, EnergyDrinkItem var1) {
      if (Smoking.isMine(var0.getId()) && !START.containsKey(var0.getId())) {
         if (!FLPVKpzClient.isCuffed(var0.getUUID()) && !FLPVClientData.isKnocked(var0.getUUID())) {
            start(var0.getId(), var1.kind);
         }
      }
   }

   private static void start(int var0, EnergyDrinkItem.Kind var1) {
      START.put(var0, ticks);
      ACTS.computeIfAbsent(var0, var1x -> new DrinkAct(var1x, var1)).kind = var1;
   }

   static void receive(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      byte var2 = var0.readByte();
      if (var2 > 0 && var2 <= EnergyDrinkItem.Kind.values().length) {
         if (!START.containsKey(var1)) {
            start(var1, EnergyDrinkItem.Kind.values()[var2 - 1]);
         }
      } else {
         START.remove(var1);
      }
   }

   static float seconds(int var0, float var1) {
      Long var2 = START.get(var0);
      return var2 == null ? -1.0F : Math.max(0.0F, ((float)(ticks - var2) + var1) / 20.0F);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void clicked(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem() && var0.getHand() == InteractionHand.MAIN_HAND) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.screen == null && var1.gameMode != null && holds(var1.player)) {
            if (busy(var1.player.getId())) {
               var0.setCanceled(true);
               var0.setSwingHand(false);
            } else if (var1.player.isPassenger()) {
               var0.setCanceled(true);
               var0.setSwingHand(false);
               var1.gameMode.useItem(var1.player, InteractionHand.MAIN_HAND);
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !Minecraft.getInstance().isPaused()) {
         ticks++;
         if (!START.isEmpty()) {
            Minecraft var1 = Minecraft.getInstance();
            START.entrySet()
               .removeIf(
                  var1x -> {
                     long var2 = ticks - var1x.getValue();
                     return var2 < DrinkTimeline.TICKS
                           && var1.level != null
                           && var1.level.getEntity(var1x.getKey()) instanceof Player var4
                           && var4.isAlive()
                        ? var4 == var1.player && var2 < DrinkTimeline.DONE_AT - 2 && !holds(var4)
                        : true;
                  }
               );
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      START.clear();
      ACTS.clear();
      rendering = null;
   }

   private static boolean holds(LivingEntity var0) {
      return var0.getMainHandItem().getItem() instanceof EnergyDrinkItem;
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         long var1 = System.nanoTime();
         float var3 = frameAt == 0L ? 0.0F : Math.min(0.1F, (float)(var1 - frameAt) / 1.0E9F);
         frameAt = var1;
         Minecraft var4 = Minecraft.getInstance();
         if (var4.level != null && var4.player != null && !var4.isPaused()) {
            boolean var5 = var4.player.getMainHandItem().getItem() instanceof EnergyDrinkItem;
            if (var5) {
               of(var4.player);
            }

            if (!ACTS.isEmpty()) {
               for (DrinkAct var7 : ACTS.values()) {
                  var7.frame(var3, var0.renderTickTime);
               }

               ACTS.values().removeIf(var2 -> var4.level.getEntity(var2.id) == null || var2.over() && (!var5 || var2.id != var4.player.getId()));
            }
         }
      }
   }

   @SubscribeEvent
   public static void pulse(Pre var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      float var2 = var1 != null && !var1.isSpectator() && HeartRace.on(var1) ? 0.1F + 0.3F * BlastFx.beat() : 0.0F;
      if (!(var2 <= 0.0F)) {
         GuiGraphics var3 = var0.getGuiGraphics();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ONE, DestFactor.ZERO);
         var3.setColor(var2 * 0.25F, var2, var2, 1.0F);
         var3.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, var3.guiWidth(), var3.guiHeight(), var3.guiWidth(), var3.guiHeight());
         RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ONE, DestFactor.ZERO);
         var3.setColor(var2 * 0.85F, var2 * 0.06F, var2 * 0.05F, 1.0F);
         var3.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, var3.guiWidth(), var3.guiHeight(), var3.guiWidth(), var3.guiHeight());
         var3.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
      }
   }

   private static DrinkAct of(Player var0) {
      EnergyDrinkItem.Kind var1 = var0.getMainHandItem().getItem() instanceof EnergyDrinkItem var2 ? var2.kind : null;
      DrinkAct var4 = ACTS.computeIfAbsent(var0.getId(), var1x -> new DrinkAct(var1x, var1 == null ? EnergyDrinkItem.Kind.GREEN : var1));
      if (var1 != null && !var4.busy()) {
         var4.kind = var1;
      }

      return var4;
   }

   static boolean busy(int var0) {
      return !START.isEmpty() && START.containsKey(var0);
   }

   static float raise(int var0) {
      DrinkAct var1 = ACTS.isEmpty() ? null : ACTS.get(var0);
      return var1 == null ? 0.0F : var1.raise();
   }

   static void renderFirstPerson(RenderHandEvent var0, LocalPlayer var1) {
      boolean var2 = busy(var1.getId());
      if ((holds(var1) || var2) && (!var0.isCanceled() || var2 && var1.getMainHandItem().isEmpty() && var1.getVehicle() == null)) {
         of(var1).first(var0, var1);
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void head(ComputeCameraAngles var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      DrinkAct var2 = !ACTS.isEmpty() && var1 != null ? ACTS.get(var1.getId()) : null;
      if (var2 != null && Smoking.ownView(var2.id)) {
         var0.setPitch(var0.getPitch() + var2.nod());
      }
   }

   @SubscribeEvent
   public static void drawingPlayer(net.minecraftforge.client.event.RenderPlayerEvent.Pre var0) {
      rendering = var0.getEntity();
   }

   @SubscribeEvent
   public static void drawnPlayer(Post var0) {
      rendering = null;
   }

   static void third(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, float var4) {
      if (leads(var3.getId())) {
         ACTS.get(var3.getId()).third(var0, var1, var2, var3, var4);
      }
   }

   static boolean leads(int var0) {
      DrinkAct var1 = ACTS.isEmpty() ? null : ACTS.get(var0);
      Minecraft var2 = Minecraft.getInstance();
      return var1 != null && var2.level != null && var2.level.getEntity(var0) instanceof Player var3 && var1.leads(var3) && !BodyScenes.on(var3);
   }

   static double[] lead(Player var0, float var1) {
      return leads(var0.getId()) ? ACTS.get(var0.getId()).lead(var0, var1) : null;
   }

   public static void item(PoseStack var0, MultiBufferSource var1, int var2, int var3, EnergyDrinkItem.Kind var4, boolean var5) {
      DrinkAct var6 = var5 && rendering != null && !ACTS.isEmpty() ? ACTS.get(rendering.getId()) : null;
      if (var6 != null && var6.busy()) {
         if (!leads(var6.id)) {
            var6.item(var0, var1, var2, var3);
         }
      } else if (var6 == null || !leads(var6.id)) {
         CanModel.draw(var0, var1, var2, var3, var4, 0.0F, false, 0.0F);
      }
   }

   public static ArmPose armPose(LivingEntity var0, InteractionHand var1) {
      return var1 == InteractionHand.MAIN_HAND && busy(var0.getId()) && !leads(var0.getId()) ? POSE : null;
   }

   private static void raise(HumanoidModel<?> var0, LivingEntity var1, HumanoidArm var2) {
      float var3 = raise(var1.getId());
      float var4 = var2 == HumanoidArm.RIGHT ? 1.0F : -1.0F;
      ModelPart var5 = var2 == HumanoidArm.RIGHT ? var0.rightArm : var0.leftArm;
      float var6 = Mth.clamp(LighterClient.wrapRad(var0.head.yRot), -1.25F, 1.25F);
      float var7 = Mth.clamp(LighterClient.wrapRad(var0.head.xRot), -1.25F, 1.25F);
      var5.xRot = LighterClient.turn(var5.xRot, -1.55F + var7 * 0.5F, var3);
      var5.yRot = LighterClient.turn(var5.yRot, var6 - var4 * 0.45F, var3);
      var5.zRot = LighterClient.turn(var5.zRot, var4 * 0.3F, var3);
   }

   public static String testState(int var0) {
      DrinkAct var1 = ACTS.get(var0);
      return var1 == null ? "none" : var1.kind.id + " " + var1.state();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class DrinkSetup {
      @SubscribeEvent
      public static void setup(FMLClientSetupEvent var0) {
         var0.enqueueWork(DrinkClient::init);
      }
   }
}
