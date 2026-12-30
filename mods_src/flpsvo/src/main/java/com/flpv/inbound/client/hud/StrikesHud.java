package com.flpv.inbound.client.hud;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.Keys;
import com.flpv.inbound.client.cam.ProjectileCamera;
import com.flpv.inbound.client.render.ScreenProjection;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.entity.FlightPhase;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class StrikesHud {
   private static final int MAX_LINES = 6;
   static final int MIN_FRAME = 7;
   static final int LABEL_GAP = 3;
   static final int LABEL_LINE = 9;

   private StrikesHud() {
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      if (!ClientFlights.all().isEmpty()) {
         Minecraft var2 = Minecraft.getInstance();
         if (!var2.options.hideGui && var2.level != null && var2.player != null && (Boolean)InboundConfig.CLIENT.hud.get()) {
            List var3 = ClientFlights.all().stream().filter(var0x -> !var0x.nuclear()).toList();
            if (!var3.isEmpty() && (!ProjectileCamera.isActive() || ProjectileCamera.hasNuclearFeed())) {
               float var4 = var1.getGameTimeDeltaPartialTick(false);
               markers(var0, var2.font, var3, var4);
               Font var5 = var2.font;
               int var6 = var0.guiWidth() - 6;
               int var7 = 6;
               MutableComponent var8 = Component.translatable("inbound.hud.in_flight", new Object[]{var3.size()})
                  .withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
               var0.drawString(var5, var8, var6 - var5.width(var8), var7, -1);
               var7 += 11;

               for (int var9 = 0; var9 < Math.min(6, var3.size()); var9++) {
                  Component var10 = line((ClientFlights.Tracked)var3.get(var9), var4);
                  var0.drawString(var5, var10, var6 - var5.width(var10), var7, -1);
                  var7 += 10;
               }

               if (var3.size() > 6) {
                  MutableComponent var12 = Component.translatable("inbound.hud.more", new Object[]{var3.size() - 6}).withStyle(ChatFormatting.GRAY);
                  var0.drawString(var5, var12, var6 - var5.width(var12), var7, -1);
                  var7 += 10;
               }

               MutableComponent var13 = Component.translatable("inbound.hud.camera_hint", new Object[]{Keys.CAMERA.getTranslatedKeyMessage()})
                  .withStyle(ChatFormatting.DARK_GRAY);
               var0.drawString(var5, var13, var6 - var5.width(var13), var7 + 2, -1);
            }
         }
      }
   }

   static Component line(ClientFlights.Tracked var0, float var1) {
      MutableComponent var2 = Component.translatable("inbound.hud.flight", new Object[]{var0.displayName(), var0.number});
      if (var0.nuclear()) {
         var2 = Component.literal("☢ ").withStyle(ChatFormatting.YELLOW).append(var2);
      }

      Component var3 = var0.phase().displayName();

      return Component.translatable("inbound.hud.flight_line", new Object[]{var2, var3, clock(var0.etaSeconds(var1))}).withStyle(switch (var0.phase()) {
         case READY, IGNITION, BOOST -> ChatFormatting.GOLD;
         case TERMINAL, POP_UP -> ChatFormatting.RED;
         default -> ChatFormatting.YELLOW;
      });
   }

   public static String clock(double var0) {
      int var2 = (int)Math.ceil(var0);
      return String.format(Locale.ROOT, "%d:%02d", var2 / 60, var2 % 60);
   }

   private static void markers(GuiGraphics var0, Font var1, List<ClientFlights.Tracked> var2, float var3) {
      int var4 = var0.guiWidth();
      int var5 = var0.guiHeight();

      for (ClientFlights.Tracked var7 : var2) {
         if (var7.phase() != FlightPhase.READY) {
            Vec3 var8 = var7.position(var3);
            float[] var9 = ScreenProjection.rect(var8, 0.5 * var7.bodySize());
            if (var9 == null) {
               var9 = point(ScreenProjection.project(var8));
            }

            if (var9 != null) {
               float[] var10 = frame(var9, var4, var5);
               if (onScreen(var10, var4, var5)) {
                  int var11 = var7.phase() == FlightPhase.TERMINAL ? -49104 : -16320;
                  HudDraw.corners(var0, Math.round(var10[0]), Math.round(var10[1]), Math.round(var10[2]), Math.round(var10[3]), var11);
                  String var12 = Component.translatable("inbound.hud.number", new Object[]{var7.number}).getString();
                  var0.drawString(var1, var12, Math.round(0.5F * (var10[0] + var10[2])) - var1.width(var12) / 2, labelAbove(var10), var11);
               }
            }
         }
      }
   }

   static float[] frame(float[] var0, int var1, int var2) {
      float var3 = var0[0] * var1;
      float var4 = var0[1] * var2;
      float var5 = var0[2] * var1;
      float var6 = var0[3] * var2;
      float var7 = 0.5F * (var3 + var5);
      float var8 = 0.5F * (var4 + var6);
      float var9 = 3.5F;
      return new float[]{Math.min(var3, var7 - var9), Math.min(var4, var8 - var9), Math.max(var5, var7 + var9), Math.max(var6, var8 + var9)};
   }

   static int labelAbove(float[] var0) {
      return (int)Math.floor(var0[1]) - 3 - 9;
   }

   static int labelBelow(float[] var0) {
      return (int)Math.ceil(var0[3]) + 3;
   }

   @Nullable
   private static float[] point(@Nullable float[] var0) {
      return var0 == null ? null : new float[]{var0[0], var0[1], var0[0], var0[1]};
   }

   private static boolean onScreen(float[] var0, int var1, int var2) {
      return var0[2] > 0.0F && var0[0] < var1 && var0[3] > 0.0F && var0[1] < var2;
   }

   @Nullable
   static float[] edge(float[] var0, float var1, float var2) {
      float var3 = 0.5F * (var0[0] + var0[2]);
      float var4 = 0.5F * (var0[1] + var0[3]);
      float var5 = var1 - var3;
      float var6 = var2 - var4;
      float var7 = Math.min(
         var5 == 0.0F ? Float.MAX_VALUE : 0.5F * (var0[2] - var0[0]) / Math.abs(var5),
         var6 == 0.0F ? Float.MAX_VALUE : 0.5F * (var0[3] - var0[1]) / Math.abs(var6)
      );
      return var7 >= 1.0F ? null : new float[]{var3 + var5 * var7, var4 + var6 * var7};
   }

   static AABB targetBox(ClientFlights.Tracked var0, float var1) {
      Entity var2 = var0.targetEntity();
      return var2 != null ? var2.getBoundingBox().move(var2.getPosition(var1).subtract(var2.position())) : AABB.ofSize(var0.target(), 1.0, 1.0, 1.0);
   }

   static int labelY(List<int[]> var0, int var1, int var2, int var3) {
      for (int var4 = 0; var4 < 32; var4++) {
         boolean var5 = true;

         for (int[] var7 : var0) {
            if (var1 < var7[0] + var7[2] + 4 && var7[0] < var1 + var2 + 4 && Math.abs(var3 - var7[1]) < 10) {
               var5 = false;
               break;
            }
         }

         if (var5) {
            return var3;
         }

         var3 += 10;
      }

      return var3;
   }

   static String numbers(List<Integer> var0) {
      ArrayList<Integer> var1 = new ArrayList<>(var0);
      Collections.sort(var1);
      StringBuilder var2 = new StringBuilder();
      int var4 = 0;

      while (var4 < var1.size()) {
         int var3 = var4;

         while (var3 + 1 < var1.size() && var1.get(var3 + 1) == var1.get(var3) + 1) {
            var3++;
         }

         if (var4 > 0) {
            var2.append(", ");
         }

         var2.append(var1.get(var4));
         if (var3 > var4) {
            var2.append(var3 == var4 + 1 ? ", " : "–").append(var1.get(var3));
         }

         var4 = var3 + 1;
      }

      return var2.toString();
   }

   private static final class TargetMark {
      final Vec3 pos;
      final AABB box;
      final boolean lost;
      @Nullable
      final Component label;
      final List<Integer> numbers = new ArrayList<>();
      @Nullable
      float[] frame;

      TargetMark(Vec3 var1, AABB var2, boolean var3, @Nullable Component var4) {
         this.pos = var1;
         this.box = var2;
         this.lost = var3;
         this.label = var4;
      }
   }
}
