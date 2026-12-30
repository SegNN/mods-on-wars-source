package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.ui.FLPVUi;
import com.flpv.server.combat.FLPVPvpMode;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVPvpModeHud {
   private static final ResourceLocation TEN = new ResourceLocation("flpv", "minecraft_ten_two");
   private static final int PANEL = -1274082037;
   private static final int BORDER = 1090472508;
   private static final int RED = -46532;
   private static final int TIME = -855310;
   private static final float TEXT_SCALE = 0.75F;

   private FLPVPvpModeHud() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 0) {
         FLPVPvpMode.acceptOnClient(var1.readVarInt());
      }
   }

   public static String clock(long var0) {
      long var2 = (Math.max(0L, var0) + 999L) / 1000L;
      return var2 / 60L + ":" + (var2 % 60L < 10L ? "0" : "") + var2 % 60L;
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      long var1 = FLPVPvpMode.clientRemainingMs();
      if (var1 > 0L) {
         Minecraft var3 = Minecraft.getInstance();
         if (var3.player != null && var3.level != null && !var3.options.hideGui && !var3.player.isSpectator() && !var3.player.isCreative()) {
            if (var3.screen == null) {
               try {
                  draw(var0.getGuiGraphics(), var3, var1);
               } catch (Throwable var5) {
                  FLPV.LOGGER.debug("PvP label: {}", var5.toString());
               }
            }
         }
      }
   }

   private static void draw(GuiGraphics var0, Minecraft var1, long var2) {
      int var4 = var1.getWindow().getGuiScaledWidth();
      int var5 = var1.getWindow().getGuiScaledHeight();
      int var6 = var4 < 520 ? 112 : 122;
      byte var7 = 34;
      double var8 = var1.getWindow().getGuiScale();
      float var10 = (var8 >= 4.0 ? 0.7692308F : 1.0F) * FLPVUtils.getGuiScaleCompensation();
      int var11 = var10 == 1.0F ? 10 : Math.round(10.0F / var10);
      int var12 = var10 == 1.0F ? Math.max(6, var5 - var7 - 10) : Math.max(6, Math.round((var5 - 10) / var10 - var7));
      MutableComponent var13 = Component.literal("PVP РЕЖИМ").withStyle(Style.EMPTY.withFont(TEN));
      MutableComponent var14 = Component.literal(clock(var2)).withStyle(Style.EMPTY.withFont(TEN));
      int var15 = var1.font.width(var13);
      int var16 = var1.font.width(var14);
      float var17 = (var15 + 4 + var16) * 0.75F;
      int var18 = Math.round(var17) + 10;
      byte var19 = 13;
      int var20 = var11 + var6 + 4;
      boolean var22 = var2 < 5000L && System.currentTimeMillis() / 250L % 2L == 0L;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      PoseStack var23 = var0.pose();
      var23.pushPose();
      if (var10 != 1.0F) {
         var23.scale(var10, var10, 1.0F);
      }

      FLPVUi.drawRoundedRect(var0, var20, var12, var18, var19, -1274082037);
      FLPVUi.drawRoundedOutline(var0, var20, var12, var18, var19, 1090472508);
      var0.fill(var20 + 3, var12, var20 + var18 - 3, var12 + 1, -855684548);
      var23.pushPose();
      var23.translate(var20 + 5, var12 + (var19 - 9.0F * 0.75F) / 2.0F + 0.5F, 0.0F);
      var23.scale(0.75F, 0.75F, 1.0F);
      var0.drawString(var1.font, var13, 0, 0, var22 ? -2130752964 : -46532, false);
      var0.drawString(var1.font, var14, var15 + 4, 0, -855310, false);
      var23.popPose();
      var23.popPose();
      RenderSystem.disableBlend();
   }
}
