package com.flpv.inbound.client.hud;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.cam.ProjectileCamera;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.strike.WeaponType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class RadarScope {
   static final int STALE = 40;
   private static final int RADIUS = 34;
   private static final int MARGIN = 8;
   private static final int GREEN = -12128134;
   private static final int DIM = 1615261818;
   private static final int HOSTILE = -49104;
   private static final int ENGAGED = -24544;
   private static final float SWEEP = 40.0F;
   @Nullable
   private static S2C.RadarScope scope;
   private static long received;
   private static long ticks;

   private RadarScope() {
   }

   public static void received(S2C.RadarScope var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         Vec3 var2 = var1.player.position();
         if (scope == null || ticks - received >= 40L || !(var0.radar().distanceToSqr(var2) > scope.radar().distanceToSqr(var2) + 1.0)) {
            scope = var0;
            received = ticks;
         }
      }
   }

   public static void tick() {
      ticks++;
      if (scope != null && ticks - received > 40L) {
         scope = null;
      }
   }

   public static void reset() {
      scope = null;
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      Minecraft var2 = Minecraft.getInstance();
      S2C.RadarScope var3 = scope;
      if (var3 != null && !var2.options.hideGui && var2.level != null && (Boolean)InboundConfig.CLIENT.hud.get() && !ProjectileCamera.isActive()) {
         float var4 = var1.getGameTimeDeltaPartialTick(false);
         byte var5 = 42;
         byte var6 = 42;
         HudDraw.disc(var0, var5, var6, 34.0F, -1610212850);
         HudDraw.line(var0, var5 - 34, var6, var5 + 34, var6, 1, 1615261818);
         HudDraw.line(var0, var5, var6 - 34, var5, var6 + 34, 1, 1615261818);
         float var7 = 34.0F / Math.max(1, var3.range());
         HudDraw.ring(var0, var5, var6, var3.engageRange() * var7, 1, 1615261818);
         HudDraw.ring(var0, var5, var6, 34.0F, 1, -12128134);
         float var8 = ((float)ticks + var4) / 40.0F * (float) (Math.PI * 2);
         HudDraw.line(var0, var5, var6, var5 + Mth.sin(var8) * 34.0F, var6 - Mth.cos(var8) * 34.0F, 1, -1337528198);
         Font var9 = var2.font;
         MutableComponent var10 = Component.translatable("inbound.hud.north");
         var0.drawString(var9, var10, var5 - var9.width(var10) / 2, var6 - 34 + 2, 1615261818, false);
         int var11 = 0;

         for (S2C.Blip var13 : var3.blips()) {
            float var14 = var5 + var13.dx() * var7;
            float var15 = var6 + var13.dz() * var7;
            if (var13.is(1)) {
               var11++;
            }

            int var16 = !var13.is(1) ? -12128134 : (var13.is(4) ? -24544 : -49104);
            float var17 = var13.yaw() * (float) (Math.PI / 180.0);
            HudDraw.line(var0, var14, var15, var14 + Mth.sin(var17) * 4.0F, var15 - Mth.cos(var17) * 4.0F, 1, var16 & -2130706433);
            HudDraw.disc(var0, var14, var15, size(var13.weapon()) * (var13.is(2) ? 1.35F : 1.0F), var16);
         }

         MutableComponent var18 = Component.translatable(
               "inbound.sam.scope", new Object[]{String.valueOf(var3.ready()), String.valueOf(var3.stock()), String.valueOf(var11)}
            )
            .withStyle(var11 > 0 ? ChatFormatting.RED : ChatFormatting.GREEN);
         var0.drawString(var9, var18, 8, var6 + 34 + 4, -1);
      }
   }

   static float size(int var0) {
      WeaponType[] var1 = WeaponType.values();
      return var0 >= 0 && var0 < var1.length ? Mth.clamp((float)(1.1 + 0.25 * var1[var0].spec().airframe().noseLength()), 1.4F, 3.2F) : 1.6F;
   }
}
