package com.flpv.explosives.client;

import com.flpv.client.axe.TwoHands;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.ui.MineText;
import com.flpv.explosives.MinePlanting;
import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.explosives.item.BaseMineItem;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class MinePlantClient {
   private static final float[][] HANDS = new float[][]{
      {0.0F, 0.36F, -0.55F, 0.35F, -0.36F, -0.55F, 0.35F},
      {0.08F, 0.31F, 0.05F, 0.03F, -0.31F, 0.05F, 0.03F},
      {0.42F, 0.31F, 0.05F, 0.03F, -0.31F, 0.05F, 0.03F},
      {0.46F, 0.46F, 0.12F, -0.16F, -0.4F, 0.14F, 0.12F},
      {0.5F, 0.4F, 0.02F, 0.2F, -0.46F, 0.12F, -0.16F},
      {0.54F, 0.46F, 0.12F, -0.12F, -0.4F, 0.02F, 0.2F},
      {0.58F, 0.38F, 0.02F, 0.18F, -0.34F, 0.08F, 0.04F},
      {0.63F, 0.05F, 0.3F, 0.03F, -0.31F, 0.08F, 0.04F},
      {0.86F, 0.05F, 0.29F, 0.03F, -0.31F, 0.08F, 0.04F},
      {0.89F, 0.03F, 0.42F, 0.02F, -0.31F, 0.08F, 0.04F},
      {0.905F, 0.03F, 0.25F, 0.02F, -0.31F, 0.08F, 0.04F},
      {0.94F, 0.05F, 0.29F, 0.05F, -0.33F, 0.1F, 0.06F},
      {1.0F, 0.4F, -0.1F, 0.6F, -0.42F, -0.1F, 0.6F}
   };
   private static final Vector3f CARRIED = new Vector3f(0.0F, -0.46F, -0.86F);
   private static final float CARRIED_SIZE = 0.72F;
   private static final float CHEST_UP = 0.92F;
   private static final float CHEST_AHEAD = 0.42F;
   private static final Map<Player, MinePlantClient.Plant> PLANTS = new WeakHashMap<>();
   private static double worldFov = 70.0;
   private static double handFov = 70.0;
   private static float bar;
   private static boolean knelt;

   private MinePlantClient() {
   }

   private static boolean works(Player var0) {
      return var0.isUsingItem() && var0.getUseItem().getItem() instanceof BaseMineItem var1 && var1.plantTicks() > 0;
   }

   public static boolean posing(Player var0) {
      return !PLANTS.isEmpty() && PLANTS.containsKey(var0);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            for (Player var3 : var1.level.players()) {
               if (works(var3)) {
                  MinePlantClient.Plant var4 = PLANTS.get(var3);
                  if (var4 == null || var4.over) {
                     BaseMineItem var5 = (BaseMineItem)var3.getUseItem().getItem();
                     Vec3 var6 = MinePlanting.spot(var1.level, var3, var5.width(), var5.height());
                     Vec3 var7 = Vec3.directionFromRotation(0.0F, var3.getYRot());
                     PLANTS.put(
                        var3,
                        new MinePlantClient.Plant(
                           var5, var6 != null ? var6 : var3.position().add(var7.x * 0.75, 0.0, var7.z * 0.75), var3.getYRot()
                        )
                     );
                  }
               }
            }

            Iterator var8 = PLANTS.entrySet().iterator();

            while (var8.hasNext()) {
               Entry var9 = (Entry)var8.next();
               Player var10 = (Player)var9.getKey();
               MinePlantClient.Plant var11 = (MinePlantClient.Plant)var9.getValue();
               var11.over = var11.over || var10.isRemoved() || !works(var10);
               if (!var11.over) {
                  var11.used = var10.getTicksUsingItem();
               }

               var11.weightO = var11.weight;
               var11.weight = Mth.clamp(var11.weight + (var11.over ? -0.16F : 0.16F), 0.0F, 1.0F);
               if (var11.over && var11.weightO <= 0.0F) {
                  var8.remove();
               }
            }

            own(var1.player, var1);
         } else {
            PLANTS.clear();
            knelt = false;
         }
      }
   }

   private static void own(LocalPlayer var0, Minecraft var1) {
      MinePlantClient.Plant var2 = PLANTS.get(var0);
      boolean var3 = var2 != null && !var2.over;
      bar = Mth.clamp(bar + (var3 ? 0.2F : -0.2F), 0.0F, 1.0F);
      if (var3 != knelt) {
         MinePlanting.kneel(var0, var3);
      }

      knelt = var3;
      if (var3) {
         if (var2.used <= 14) {
            Vec3 var4 = var2.spot.add(0.0, 0.1, 0.0).subtract(var0.getEyePosition());
            var0.setXRot(
               var0.getXRot() + 0.2F * ((float)(-Math.toDegrees(Math.atan2(var4.y, Math.hypot(var4.x, var4.z)))) - var0.getXRot())
            );
            var0.setYRot(var0.getYRot() + 0.2F * Mth.wrapDegrees(var2.yaw - var0.getYRot()));
         }

         if (var2.used > var2.all * 0.42F + 16.0F && !lies(var1, var2)) {
            var0.stopUsingItem();
         }
      }
   }

   private static boolean lies(Minecraft var0, MinePlantClient.Plant var1) {
      return !var0.level.getEntitiesOfClass(BaseMineEntity.class, new AABB(var1.spot, var1.spot).inflate(0.4), var0x -> !var0x.isArmed()).isEmpty();
   }

   private static float lowered(float var0) {
      float var1 = Mth.clamp((var0 - 0.1F) / 0.32F, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   private static Vector3f hand(float var0, boolean var1) {
      int var2 = 1;

      while (var2 < HANDS.length - 1 && HANDS[var2][0] < var0) {
         var2++;
      }

      float[] var3 = HANDS[var2 - 1];
      float[] var4 = HANDS[var2];
      float var5 = Mth.clamp((var0 - var3[0]) / (var4[0] - var3[0]), 0.0F, 1.0F);
      var5 = var5 * var5 * (3.0F - 2.0F * var5);
      int var6 = var1 ? 1 : 4;
      Vector3f var7 = new Vector3f(
         Mth.lerp(var5, var3[var6], var4[var6]), Mth.lerp(var5, var3[var6 + 1], var4[var6 + 1]), Mth.lerp(var5, var3[var6 + 2], var4[var6 + 2])
      );
      float var8 = turning(var0);
      if (var1 && var8 > 0.0F) {
         var7.add(0.035F * Mth.sin(var8 * 18.85F), 0.012F * Mth.sin(var8 * 37.7F), 0.035F * Mth.cos(var8 * 18.85F));
      }

      return var7;
   }

   private static float turning(float var0) {
      return Mth.clamp((var0 - 0.64F) / 0.21F, 0.0F, 1.0F);
   }

   private static float wrist(float var0) {
      float var1 = turning(var0);
      if (!(var1 <= 0.0F) && !(var1 >= 1.0F)) {
         float var2 = var1 * 3.0F % 1.0F;
         return 0.75F
            * (var2 < 0.7F ? Mth.cos(var2 / 0.7F * (float) Math.PI) : -Mth.cos((var2 - 0.7F) / 0.3F * (float) Math.PI))
            * Math.min(1.0F, Math.min(var1, 1.0F - var1) * 12.0F);
      } else {
         return 0.0F;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov var0) {
      if (var0.usedConfiguredFov()) {
         worldFov = var0.getFOV();
      } else {
         handFov = var0.getFOV();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hands(RenderHandEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      LocalPlayer var2 = var1.player;
      MinePlantClient.Plant var3 = var2 == null ? null : PLANTS.get(var2);
      if (var3 != null && !var3.over) {
         var0.setCanceled(true);
         if (var0.getHand() == InteractionHand.MAIN_HAND) {
            float var4 = var0.getPartialTick();
            float var5 = var3.share(var4);
            float var6 = lowered(var5);
            Camera var7 = var1.gameRenderer.getMainCamera();
            Quaternionf var8 = new Quaternionf(var7.rotation()).rotateY((float) Math.PI).conjugate();
            Vec3 var9 = var3.spot.subtract(var7.getPosition());
            Vector3f var10 = var8.transform(new Vector3f((float)var9.x, (float)var9.y, (float)var9.z));
            float var11 = (float)(Math.tan(Math.toRadians(worldFov) * 0.5) / Math.tan(Math.toRadians(handFov) * 0.5));
            float var12 = Math.max(0.35F, -var10.z);
            float var13 = Math.min(1.0F, 0.95F / var12);
            var10.set(Mth.clamp(var10.x / var11 * var13, -0.9F, 0.9F), Mth.clamp(var10.y / var11 * var13, -0.95F, 0.8F), -var12 * var13);
            Quaternionf var14 = new Quaternionf()
               .rotationX(0.55F)
               .slerp(var8.mul(new Quaternionf().rotationY((180.0F - var3.yaw) * (float) (Math.PI / 180.0)), new Quaternionf()), var6);
            Vector3f var15 = new Vector3f(CARRIED).add(0.0F, -0.45F * (1.0F - ease(var5 / 0.08F)), 0.0F).lerp(var10, var6);
            var15.y = var15.y + 0.1F * Mth.sin(var6 * (float) Math.PI);
            float var16 = Mth.lerp(var6, 0.72F, var13 / var11);
            PoseStack var17 = var0.getPoseStack();
            MultiBufferSource var18 = var0.getMultiBufferSource();
            int var19 = var0.getPackedLight();
            if (var5 < 0.42F || var5 < 0.66999996F && !lies(var1, var3)) {
               var17.pushPose();
               var17.translate(var15.x, var15.y, var15.z);
               var17.mulPose(var14);
               var17.scale(var16, var16, var16);
               mine(var3, var2, var17, var18, var19);
               var17.popPose();
            }

            for (int var20 = 0; var20 < 2; var20++) {
               boolean var21 = var20 == 0;
               Vector3f var22 = hand(var5, var21).mul(var16).add(var21 ? 0.07F : -0.07F, 0.05F, 0.02F);
               Matrix4f var23 = TwoHands.arm(var14.transform(var22).add(var15), var21);
               if (var21) {
                  var23.rotateY(wrist(var5));
               }

               TwoHands.drawArm(var17, var18, var19, var2, var23, var21);
            }
         }
      }
   }

   private static float ease(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static void mine(MinePlantClient.Plant var0, Player var1, PoseStack var2, MultiBufferSource var3, int var4) {
      ItemStack var5 = new ItemStack(var0.item);
      Minecraft.getInstance().getItemRenderer().renderStatic(var5, ItemDisplayContext.NONE, var4, OverlayTexture.NO_OVERLAY, var2, var3, var1.level(), 0);
   }

   private static Vector3f carried(MinePlantClient.Plant var0, Player var1, float var2, float var3) {
      Vec3 var4 = var0.spot.subtract(var1.getPosition(var3));
      float var5 = var0.yaw * (float) (Math.PI / 180.0);
      float var6 = Mth.sin(var5);
      float var7 = Mth.cos(var5);
      Vector3f var8 = new Vector3f(
         (float)(-var4.x * var7 - var4.z * var6), (float)var4.y, (float)(-var4.x * var6 + var4.z * var7)
      );
      float var9 = lowered(var2);
      return new Vector3f(0.0F, 0.92F, 0.42F).lerp(var8, var9);
   }

   @SubscribeEvent
   public static void carriedInWorld(Post<?, ?> var0) {
      if (!PLANTS.isEmpty() && var0.getEntity() instanceof Player var1) {
         MinePlantClient.Plant var8 = PLANTS.get(var1);
         if (var8 != null && !var8.over) {
            if (var1 != Minecraft.getInstance().player || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
               float var3 = var0.getPartialTick();
               float var4 = var8.share(var3);
               if (!(var4 >= 0.42F) || !(var4 > 0.66999996F) && !lies(Minecraft.getInstance(), var8)) {
                  Vector3f var5 = carried(var8, var1, var4, var3);
                  PoseStack var6 = var0.getPoseStack();
                  var6.pushPose();
                  Vec3 var7 = var1.isCrouching() ? new Vec3(0.0, 0.125, 0.0) : Vec3.ZERO;
                  var6.translate(0.0, var7.y, 0.0);
                  var6.mulPose(new Quaternionf().rotationY((180.0F - var8.yaw) * (float) (Math.PI / 180.0)));
                  var6.translate(var5.x, var5.y, -var5.z);
                  mine(var8, var1, var6, var0.getMultiBufferSource(), var0.getPackedLight());
                  var6.popPose();
               }
            }
         }
      }
   }

   public static void pose(LivingEntity var0, PlayerModel<?> var1) {
      if (!PLANTS.isEmpty() && var0 instanceof Player var2) {
         MinePlantClient.Plant var3 = PLANTS.get(var2);
         if (var3 != null && !var2.isPassenger()) {
            float var4 = Minecraft.getInstance().getFrameTime();
            float var5 = var3.shown(var4);
            float var6 = var3.share(var4);
            if (!(var5 <= 0.001F)) {
               float var7 = 0.35F + 0.65F * lowered(var6);
               float var8 = Mth.lerp(var7, 0.45F, 1.18F) + 0.03F * Mth.sin(var6 * 40.0F) * turning(var6);
               Vector3f var9 = carried(var3, var2, var6, var4);
               Vector3f var10 = hand(var6, true);
               Vector3f var11 = hand(var6, false);
               over(
                  var2,
                  var1,
                  var4,
                  var5,
                  var7,
                  var8,
                  new Vector3f(var9.x + var10.x, var9.y + var10.y + 0.08F, var9.z - var10.z),
                  new Vector3f(var9.x + var11.x, var9.y + var11.y + 0.08F, var9.z - var11.z),
                  var3.yaw
               );
            }
         }
      }
   }

   public static void over(Player var0, PlayerModel<?> var1, float var2, float var3, float var4, float var5, Vector3f var6, Vector3f var7, float var8) {
      float var9 = Mth.lerp(var4, 12.2F, 14.0F);
      float var10 = 5.0F;
      float var11 = var9 - 12.0F * Mth.cos(var5);
      float var12 = var10 - 12.0F * Mth.sin(var5);
      part(var1.body, var3, var1.body.x, var11, var12, var5, 0.0F, 0.0F);
      var1.head.y = Mth.lerp(var3, var1.head.y, var11 + 0.4F);
      var1.head.z = Mth.lerp(var3, var1.head.z, var12);
      var1.head.xRot = Mth.lerp(var3, var1.head.xRot, Math.min(var1.head.xRot, 0.75F));
      part(var1.rightLeg, var3, var1.rightLeg.x, var9 + 0.2F, var10 - 0.6F, Mth.lerp(var4, 0.35F, 0.88F), 0.0F, 0.0F);
      part(var1.leftLeg, var3, var1.leftLeg.x, var9 + 0.2F, var10 - 0.6F, Mth.lerp(var4, -0.35F, -0.88F), 0.0F, 0.0F);
      float var13 = var11 + 2.0F * Mth.cos(var5);
      float var14 = var12 + 2.0F * Mth.sin(var5);
      float var15 = var0.isCrouching() ? 0.125F : 0.0F;
      float var16 = Mth.wrapDegrees(Mth.rotLerp(var2, var0.yBodyRotO, var0.yBodyRot) - var8) * (float) (Math.PI / 180.0);
      float var17 = Mth.sin(var16);
      float var18 = Mth.cos(var16);

      for (int var19 = 0; var19 < 2; var19++) {
         boolean var20 = var19 == 0;
         ModelPart var21 = var20 ? var1.rightArm : var1.leftArm;
         Vector3f var22 = var20 ? var6 : var7;
         float var23 = var22.x;
         float var24 = var22.z;
         float var25 = var22.y;
         float var26 = var23 * var18 - var24 * var17;
         float var27 = var23 * var17 + var24 * var18;
         Vector3f var28 = new Vector3f(-var26, 1.501F - (var25 + var15) / 0.9375F, -var27 / 0.9375F);
         var28.set(var28.x / 0.9375F * 16.0F, var28.y * 16.0F, var28.z * 16.0F).sub(var21.x, var13, var14);
         float var29 = var28.length();
         var28.div(Math.max(0.01F, var29));
         float var30 = Mth.clamp(var29 - 11.0F, 0.0F, 2.5F);
         part(
            var21,
            var3,
            var21.x + var28.x * var30,
            var13 + var28.y * var30,
            var14 + var28.z * var30,
            -((float)Math.acos(Mth.clamp(var28.y, -1.0F, 1.0F))),
            (float)Mth.atan2(-var28.x, -var28.z),
            0.0F
         );
      }

      var1.hat.copyFrom(var1.head);
      var1.jacket.copyFrom(var1.body);
      var1.rightSleeve.copyFrom(var1.rightArm);
      var1.leftSleeve.copyFrom(var1.leftArm);
      var1.rightPants.copyFrom(var1.rightLeg);
      var1.leftPants.copyFrom(var1.leftLeg);
   }

   private static void part(ModelPart var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      var0.x = Mth.lerp(var1, var0.x, var2);
      var0.y = Mth.lerp(var1, var0.y, var3);
      var0.z = Mth.lerp(var1, var0.z, var4);
      var0.xRot = Mth.lerp(var1, var0.xRot, var5);
      var0.yRot = Mth.lerp(var1, var0.yRot, var6);
      var0.zRot = Mth.lerp(var1, var0.zRot, var7);
   }

   @SubscribeEvent
   public static void gui(net.minecraftforge.client.event.RenderGuiEvent.Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      MinePlantClient.Plant var2 = var1.player == null ? null : PLANTS.get(var1.player);
      if (!(bar <= 0.0F) && var2 != null && !var1.options.hideGui) {
         float var3 = var0.getPartialTick();
         float var4 = var2.share(var3);
         String var5 = Component.translatable(
               var4 < 0.42F ? "hud.explosives.mine_down" : (var4 < 0.62F ? "hud.explosives.mine_clear" : "hud.explosives.mine_fuse")
            )
            .getString();
         strip(var0.getGuiGraphics(), var5, var4, Math.max(0.0F, (1.0F - var4) * var2.all / 20.0F), bar);
      }
   }

   public static void strip(GuiGraphics var0, String var1, float var2, float var3, float var4) {
      BattleHud.push(var0);
      RenderSystem.disableDepthTest();

      try {
         int var5 = BattleHud.width() / 2;
         int var6 = BattleHud.height() / 2 + 44;
         int var7 = 61;
         float var8 = BattleHud.unit();
         String var9 = String.format(Locale.ROOT, "%.1f", var3);
         var7 = Math.max(var7, Math.round((MineText.width(var1, 10.0F, var8) + MineText.width(var9, 10.0F, var8)) / 2.0F) + 6);
         MineText.draw(var0, var1, var5 - var7, var6, 10.0F, var8, BattleHud.fade(-1, var4), true);
         MineText.draw(var0, var9, var5 + var7 - MineText.width(var9, 10.0F, var8), var6, 10.0F, var8, BattleHud.fade(-2307672, var4), true);
         var0.fill(var5 - var7, var6 + 13, var5 + var7, var6 + 18, BattleHud.fade(-1879048192, var4));
         var0.fill(var5 - var7 + 1, var6 + 14, var5 - var7 + 1 + Math.round((2 * var7 - 2) * var2), var6 + 17, BattleHud.fade(-1, var4));
      } finally {
         RenderSystem.enableDepthTest();
         BattleHud.pop(var0);
      }
   }

   private static final class Plant {
      final BaseMineItem item;
      final Vec3 spot;
      final float yaw;
      int all;
      int used;
      float weight;
      float weightO;
      boolean over;

      Plant(BaseMineItem var1, Vec3 var2, float var3) {
         this.item = var1;
         this.spot = var2;
         this.yaw = var3;
         this.all = Math.max(1, var1.plantTicks());
      }

      float share(float var1) {
         return Mth.clamp((this.used + (this.over ? 0.0F : var1)) / this.all, 0.0F, 1.0F);
      }

      float shown(float var1) {
         float var2 = Mth.lerp(var1, this.weightO, this.weight);
         return var2 * var2 * (3.0F - 2.0F * var2);
      }
   }
}
