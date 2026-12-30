package com.flpv.client.drone;

import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.CockpitHud;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.compat.MavicGrenade;
import com.flpv.explosives.Explosives;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ScreenEvent.KeyPressed.Pre;
import net.minecraftforge.client.event.ScreenEvent.Render.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class MavicGrenadeClient {
   private static final double SEEN = 64.0;
   private static final float SIZE = 0.8F;
   private static final Map<Integer, ItemStack> HANGS = new HashMap<>();
   private static long letGoAt;

   private MavicGrenadeClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readVarInt();
         ItemStack var3 = var1.readItem();
         if (var3.isEmpty()) {
            HANGS.remove(var2);
         } else {
            HANGS.put(var2, var3);
         }
      }
   }

   @SubscribeEvent
   public static void onLeave(LoggingOut var0) {
      HANGS.clear();
   }

   private static Entity flown(Screen var0) {
      Entity var1 = Minecraft.getInstance().getCameraEntity();
      return MavicGrenade.isMavic(var1) && var0 != null && var0.getClass().getSimpleName().equals("CameraDroneScreen") ? var1 : null;
   }

   @SubscribeEvent
   public static void onKey(Pre var0) {
      if (var0.getKeyCode() == 66) {
         Entity var1 = flown(var0.getScreen());
         if (var1 != null) {
            var0.setCanceled(true);
            if (HANGS.containsKey(var1.getId()) && System.currentTimeMillis() - letGoAt >= 400L) {
               letGoAt = System.currentTimeMillis();
               AppsClient.send("mavic", 1, var1x -> var1x.writeUUID(var1.getUUID()));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onScreen(Post var0) {
      if (!HANGS.isEmpty() || System.currentTimeMillis() - letGoAt <= 1500L) {
         Entity var1 = flown(var0.getScreen());
         if (var1 != null) {
            ItemStack var2 = HANGS.get(var1.getId());
            if (var2 != null || System.currentTimeMillis() - letGoAt <= 1500L) {
               GuiGraphics var3 = var0.getGuiGraphics();
               BattleHud.push(var3);

               try {
                  String var4 = var2 == null
                     ? Component.translatable("flpv.mavic.gone").getString()
                     : Component.translatable("flpv.mavic.drop", new Object[]{var2.getHoverName()}).getString();
                  int var5 = var2 == null ? 0 : CockpitHud.capWidth("B") + 6;
                  int var6 = var5 + BattleHud.smallWidth(var4) + 16;
                  int var7 = (BattleHud.width() - var6) / 2;
                  byte var8 = 40;
                  CockpitHud.plate(var3, var7, var8, var6, 20, 1.0F, var2 == null ? -46532 : -2307672);
                  if (var2 != null) {
                     CockpitHud.keycap(var3, "B", var7 + 8, var8 + 4, 1.0F);
                  }

                  BattleHud.small(var3, var4, var7 + 8 + var5, var8 + 7, -1, true);
               } finally {
                  BattleHud.pop(var3);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onWorld(RenderLevelStageEvent var0) {
      if (!HANGS.isEmpty() && var0.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null) {
            Vec3 var2 = var0.getCamera().getPosition();
            BufferSource var3 = var1.renderBuffers().bufferSource();
            PoseStack var4 = var0.getPoseStack();
            float var5 = var0.getPartialTick();
            boolean var6 = false;

            for (Entry var8 : HANGS.entrySet()) {
               Entity var9 = var1.level.getEntity((Integer)var8.getKey());
               if (var9 != null && var9 != var1.getCameraEntity()) {
                  Vec3 var10 = var9.getPosition(var5);
                  if (!(var10.distanceToSqr(var2) > 4096.0)) {
                     var4.pushPose();
                     var4.translate(var10.x - var2.x, var10.y - var2.y, var10.z - var2.z);
                     var4.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(var5, var9.yRotO, var9.getYRot())));
                     float var11 = !((ItemStack)var8.getValue()).is((Item)Explosives.F_1.get())
                           && !((ItemStack)var8.getValue()).is((Item)Explosives.RGD_5.get())
                        ? 0.37F
                        : 0.58F;
                     if (var1.level.getBlockState(BlockPos.containing(var10.x, var10.y - 0.15, var10.z)).isAir()) {
                        var4.translate(0.0F, 0.05F - 0.8F * var11, 0.0F);
                     } else {
                        var4.translate(0.0F, 0.1F, -0.34F - 0.8F * var11);
                        var4.mulPose(Axis.XP.rotationDegrees(90.0F));
                     }

                     var4.scale(0.8F, 0.8F, 0.8F);
                     var1.getItemRenderer()
                        .renderStatic(
                           (ItemStack)var8.getValue(),
                           ItemDisplayContext.GROUND,
                           LevelRenderer.getLightColor(var1.level, BlockPos.containing(var10.x, var10.y + 0.2, var10.z)),
                           OverlayTexture.NO_OVERLAY,
                           var4,
                           var3,
                           var1.level,
                           var9.getId()
                        );
                     var4.popPose();
                     var6 = true;
                  }
               }
            }

            if (var6) {
               var3.endBatch();
            }
         }
      }
   }
}
