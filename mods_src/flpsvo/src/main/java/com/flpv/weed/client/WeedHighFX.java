package com.flpv.weed.client;

import com.flpv.client.face.FLPVFaceClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class WeedHighFX {
   private static final float RISE_TICKS = 300.0F;
   private static final float FALL_TICKS = 1800.0F;
   private static final int STRIPS = 24;
   private static float level;
   private static float prevLevel;
   private static int age;

   private WeedHighFX() {
   }

   private static float level(float var0) {
      return Mth.lerp(var0, prevLevel, level);
   }

   private static float eased(float var0) {
      float var1 = level(var0);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         prevLevel = level;
         if (var1.player != null && var1.player.isAlive()) {
            int var2 = FLPVFaceClient.flags(var1.player.getId());
            boolean var3 = (var2 & 2) != 0 && (var2 & 4) != 0;
            level = var3 ? Math.min(1.0F, level + 0.0033333334F) : Math.max(0.0F, level - 5.5555557E-4F);
            if (level > 0.0F) {
               age++;
            } else {
               age = 0;
            }
         } else {
            prevLevel = 0.0F;
            level = 0.0F;
         }
      }
   }

   @SubscribeEvent
   public static void onCamera(ComputeCameraAngles var0) {
      float var1 = eased((float)var0.getPartialTick());
      if (!(var1 <= 0.0F)) {
         float var2 = (age + (float)var0.getPartialTick()) / 20.0F;
         var0.setRoll(var0.getRoll() + var1 * (2.6F * Mth.sin(var2 * 0.55F) + 0.8F * Mth.sin(var2 * 1.3F)));
         var0.setYaw(var0.getYaw() + var1 * 1.1F * Mth.sin(var2 * 0.37F));
         var0.setPitch(var0.getPitch() + var1 * 0.7F * Mth.sin(var2 * 0.47F + 1.0F));
      }
   }

   @SubscribeEvent
   public static void onFov(ComputeFovModifierEvent var0) {
      float var1 = eased(Minecraft.getInstance().getFrameTime());
      if (!(var1 <= 0.0F)) {
         float var2 = age / 20.0F;
         var0.setNewFovModifier(var0.getNewFovModifier() * (1.0F + var1 * 0.045F * Mth.sin(var2 * 0.8F)));
      }
   }

   @SubscribeEvent
   public static void onRender(Pre var0) {
      float var1 = eased(var0.getPartialTick());
      if (!(var1 <= 0.01F)) {
         GuiGraphics var2 = var0.getGuiGraphics();
         int var3 = var2.guiWidth();
         int var4 = var2.guiHeight();
         float var5 = (age + var0.getPartialTick()) / 20.0F;
         float var6 = 0.5F + 0.5F * Mth.sin(var5 * 0.25F);
         int var7 = Math.round(Mth.lerp(var6, 110.0F, 170.0F));
         int var8 = Math.round(Mth.lerp(var6, 220.0F, 90.0F));
         int var9 = Math.round(Mth.lerp(var6, 90.0F, 230.0F));
         int var10 = var7 << 16 | var8 << 8 | var9;
         float var11 = 0.85F + 0.15F * Mth.sin(var5 * 1.1F);
         int var12 = Math.max(20, Math.min(var3, var4) / 5);

         for (int var13 = 0; var13 < 24; var13++) {
            float var14 = 1.0F - var13 / 24.0F;
            int var15 = Math.round(95.0F * var1 * var11 * var14 * var14);
            if (var15 > 0) {
               int var16 = var15 << 24 | var10;
               int var17 = var13 * var12 / 24;
               int var18 = (var13 + 1) * var12 / 24;
               var2.fill(var17, var17, var3 - var17, var18, var16);
               var2.fill(var17, var4 - var18, var3 - var17, var4 - var17, var16);
               var2.fill(var17, var18, var18, var4 - var18, var16);
               var2.fill(var3 - var18, var18, var3 - var17, var4 - var18, var16);
            }
         }
      }
   }
}
