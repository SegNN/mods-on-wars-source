package com.flpv.client.hud;

import com.flpv.client.gui.economy.FLPVLockpickScreen;
import com.flpv.client.gui.economy.LockpickApp;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.item.FLPVItems;
import com.flpv.ugon.FLPVLockpickGame;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.RegistryObject;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVUgonkaClient {
   public static final double REACH = 3.0;
   private static final Map<Integer, Float> LOCKED = new HashMap<>();
   private static volatile List<FLPVUgonkaClient.Mark> marks = List.of();
   private static volatile long marksAt;

   private FLPVUgonkaClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            int var16 = var1.readVarInt();
            HashMap var19 = new HashMap();

            for (int var22 = 0; var22 < var16 && var22 < 256; var22++) {
               var19.put(var1.readInt(), var1.readFloat());
            }

            synchronized (LOCKED) {
               LOCKED.clear();
               LOCKED.putAll(var19);
               break;
            }
         case 2:
            int var15 = var1.readVarInt();
            ArrayList var18 = new ArrayList();

            for (int var21 = 0; var21 < var15 && var21 < 256; var21++) {
               var18.add(new FLPVUgonkaClient.Mark(var1.readVarInt(), var1.readFloat(), var1.readFloat(), var1.readByte()));
            }

            marks = List.copyOf(var18);
            marksAt = System.currentTimeMillis();
            break;
         case 3:
            int var14 = var1.readVarInt();
            int var17 = var1.readInt();
            float var20 = var1.readFloat();
            double var24 = var1.readDouble();
            FLPVLockpickGame.Params var25 = new FLPVLockpickGame.Params(
               var1.readVarInt(),
               var1.readVarInt(),
               var1.readVarInt(),
               var1.readFloat(),
               var1.readFloat(),
               var1.readFloat(),
               var1.readFloat(),
               var1.readVarInt(),
               var1.readVarInt()
            );
            String var26 = var1.readUtf(60);
            FLPVLockpickScreen.open(new LockpickApp.Start(var14, var17, var25, var26, var20, var24));
            break;
         case 4:
            int var2 = var1.readVarInt();
            byte var3 = var1.readByte();
            int var4 = var1.readVarInt();
            int var5 = var1.readVarInt();
            int var6 = var1.readVarInt();
            int var7 = var1.readVarInt();
            float var8 = var1.readFloat();
            double var9 = var1.readDouble();
            if (Minecraft.getInstance().screen instanceof FLPVLockpickScreen var11) {
               var11.game().serverState(var2, var3, var4, var5, var6, var7, var8, var9);
            }
      }
   }

   public static List<FLPVUgonkaClient.Mark> marks() {
      return System.currentTimeMillis() - marksAt > 3000L ? List.of() : marks;
   }

   public static void forgetLockedForTests() {
      synchronized (LOCKED) {
         LOCKED.clear();
      }
   }

   public static boolean isLocked(int var0) {
      synchronized (LOCKED) {
         return LOCKED.containsKey(var0);
      }
   }

   public static boolean holdsLockpick(Minecraft var0) {
      if (var0.player == null) {
         return false;
      } else {
         RegistryObject var1 = FLPVItems.LOCKPICK;
         return !var1.isPresent() ? false : var0.player.getMainHandItem().is((Item)var1.get()) || var0.player.getOffhandItem().is((Item)var1.get());
      }
   }

   public static Entity lockTarget(Minecraft var0, float var1) {
      return target(var0, var1, true);
   }

   public static Entity target(Minecraft var0, float var1, boolean var2) {
      if (var0.player != null && var0.level != null && (!var2 || holdsLockpick(var0))) {
         HashMap var3;
         synchronized (LOCKED) {
            if (LOCKED.isEmpty()) {
               return null;
            }

            var3 = new HashMap<>(LOCKED);
         }

         Vec3 var25 = var0.player.getEyePosition(var1);
         Vec3 var5 = var0.player.getViewVector(var1);
         Entity var6 = null;
         double var7 = Double.MAX_VALUE;

         for (Entry<Integer, Float> var10 : ((Map<Integer, Float>)var3).entrySet()) {
            Entity var11 = var0.level.getEntity((Integer)var10.getKey());
            if (var11 != null && var11.isAlive()) {
               double var12 = Math.max(1.0, (double)((Float)var10.getValue()).floatValue());
               double var14 = var0.player.getX() - var11.getX();
               double var16 = var0.player.getZ() - var11.getZ();
               if (!(Math.abs(var0.player.getY() - var11.getY()) > 4.0) && !(Math.sqrt(var14 * var14 + var16 * var16) > var12 + 3.0)) {
                  Vec3 var18 = var11.position().add(0.0, Math.max(0.6, var11.getBbHeight() / 2.0), 0.0);
                  Vec3 var19 = var18.subtract(var25);
                  double var20 = var19.dot(var5);
                  if (!(var20 <= 0.0)) {
                     double var22 = var19.subtract(var5.scale(var20)).length();
                     if (var22 <= var12 * 0.95 + 0.5 && var20 < var7) {
                        var7 = var20;
                        var6 = var11;
                     }
                  }
               }
            }
         }

         return var6;
      } else {
         return null;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onUse(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.screen == null) {
            Entity var2 = lockTarget(var1, var1.getFrameTime());
            if (var2 != null) {
               var0.setCanceled(true);
               var0.setSwingHand(false);
               int var3 = var2.getId();
               AppsClient.send("ugon", 1, var1x -> var1x.writeInt(var3));
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onRenderHand(RenderHandEvent var0) {
      if (!var0.isCanceled()) {
         RegistryObject var1 = FLPVItems.LOCKPICK;
         ItemStack var2 = var0.getItemStack();
         if (var1.isPresent() && var2.is((Item)var1.get())) {
            Minecraft var3 = Minecraft.getInstance();
            LocalPlayer var4 = var3.player;
            if (var4 != null && !var4.isInvisible() && !var4.isScoping()) {
               if (var3.getEntityRenderDispatcher().getRenderer(var4) instanceof PlayerRenderer var5) {
                  HumanoidArm var19 = var0.getHand() == InteractionHand.MAIN_HAND ? var4.getMainArm() : var4.getMainArm().getOpposite();
                  boolean var7 = var19 == HumanoidArm.RIGHT;
                  var0.setCanceled(true);
                  PoseStack var8 = var0.getPoseStack();
                  MultiBufferSource var9 = var0.getMultiBufferSource();
                  int var10 = var0.getPackedLight();
                  var8.pushPose();
                  float var11 = var7 ? 1.0F : -1.0F;
                  float var12 = var0.getSwingProgress();
                  float var13 = Mth.sqrt(var12);
                  float var14 = -0.3F * Mth.sin(var13 * (float) Math.PI);
                  float var15 = 0.4F * Mth.sin(var13 * (float) (Math.PI * 2));
                  float var16 = -0.4F * Mth.sin(var12 * (float) Math.PI);
                  var8.translate(var11 * (var14 + 0.64000005F), var15 - 0.6F + var0.getEquipProgress() * -0.6F, var16 - 0.71999997F);
                  var8.mulPose(Axis.YP.rotationDegrees(var11 * 45.0F));
                  float var17 = Mth.sin(var12 * var12 * (float) Math.PI);
                  float var18 = Mth.sin(var13 * (float) Math.PI);
                  var8.mulPose(Axis.YP.rotationDegrees(var11 * var18 * 70.0F));
                  var8.mulPose(Axis.ZP.rotationDegrees(var11 * var17 * -20.0F));
                  var8.translate(var11 * -1.0F, 3.6F, 3.5F);
                  var8.mulPose(Axis.ZP.rotationDegrees(var11 * 120.0F));
                  var8.mulPose(Axis.XP.rotationDegrees(200.0F));
                  var8.mulPose(Axis.YP.rotationDegrees(var11 * -135.0F));
                  var8.translate(var11 * 5.6F, 0.0F, 0.0F);
                  if (var7) {
                     var5.renderRightHand(var8, var9, var10, var4);
                  } else {
                     var5.renderLeftHand(var8, var9, var10, var4);
                  }

                  ((PlayerModel)var5.getModel()).translateToHand(var19, var8);
                  var8.mulPose(Axis.XP.rotationDegrees(-90.0F));
                  var8.mulPose(Axis.YP.rotationDegrees(180.0F));
                  var8.translate(var11 / 16.0F, 0.125F, -0.625F);
                  var3.getEntityRenderDispatcher()
                     .getItemInHandRenderer()
                     .renderItem(
                        var4, var2, var7 ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, !var7, var8, var9, var10
                     );
                  var8.popPose();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      synchronized (LOCKED) {
         LOCKED.clear();
      }

      marks = List.of();
   }

   public record Mark(int id, float x, float z, int kind) {
   }
}
