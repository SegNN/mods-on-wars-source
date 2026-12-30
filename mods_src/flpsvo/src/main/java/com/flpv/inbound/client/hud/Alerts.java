package com.flpv.inbound.client.hud;

import com.flpv.inbound.client.sound.Sources;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.strike.WeaponType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Alerts {
   private static final int SIREN_MEMORY = 530;
   private static final int BANNER_TICKS = 100;
   private static long ticks;
   private static long lastSiren = -530L;
   private static int bannerLeft;
   private static Component banner = Component.empty();
   private static int salvoFired;
   private static int salvoTotal;
   private static int salvoWeapon;
   private static int salvoLeft;

   private Alerts() {
   }

   public static void siren(S2C.Siren var0) {
      boolean var1 = var0.kind() == 1;
      banner = Component.translatable(var1 ? "inbound.alert.missile" : "inbound.alert.air_raid")
         .withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
      bannerLeft = 100;
      if (ticks - lastSiren >= 530L) {
         lastSiren = ticks;
         Vec3 var2 = var0.pos();
         Vec3 var3 = var1 ? var2.add(125.0, 15.0, -65.0) : var2.add(115.0, 15.0, 80.0);
         Vec3 var4 = var1 ? var2.add(-95.0, 15.0, 115.0) : var2.add(-130.0, 15.0, -70.0);
         Sources.play((SoundEvent)ModSounds.SIREN.get(), var3, Sources.SIREN, 1.0F);
         Sources.play((SoundEvent)ModSounds.SIREN.get(), var4, Sources.SIREN, 0.97F);
      }
   }

   public static void salvo(S2C.SalvoStatus var0) {
      salvoWeapon = var0.weapon();
      salvoFired = var0.fired();
      salvoTotal = var0.total();
      salvoLeft = var0.fired() >= var0.total() ? 60 : 400;
   }

   public static void tick() {
      ticks++;
      if (bannerLeft > 0) {
         bannerLeft--;
      }

      if (salvoLeft > 0) {
         salvoLeft--;
      }
   }

   public static void reset() {
      salvoLeft = 0;
      bannerLeft = 0;
      lastSiren = ticks - 530L;
   }

   public static void salvoCancelled() {
      salvoLeft = 0;
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (!var2.options.hideGui) {
         Font var3 = var2.font;
         int var4 = var0.guiWidth() / 2;
         int var5 = var0.guiHeight() - 72;
         if (bannerLeft > 0) {
            float var6 = (float)ticks + var1.getGameTimeDeltaPartialTick(false);
            float var7 = 0.55F + 0.45F * Mth.sin(var6 * 0.45F);
            int var8 = (int)(255.0F * Math.min(1.0F, bannerLeft / 20.0F) * var7);
            if (var8 > 8) {
               var0.pose().pushPose();
               var0.pose().translate(var4, var5, 0.0F);
               var0.pose().scale(1.5F, 1.5F, 1.0F);
               var0.drawString(var3, banner, -var3.width(banner) / 2, 0, var8 << 24 | 16724016);
               var0.pose().popPose();
            }

            var5 -= 16;
         }

         if (salvoLeft > 0 && salvoTotal > 0) {
            MutableComponent var9 = salvoFired >= salvoTotal
               ? Component.translatable("inbound.salvo.done").withStyle(ChatFormatting.GRAY)
               : Component.translatable("inbound.hud.salvo", new Object[]{weaponName(), salvoFired, salvoTotal}).withStyle(ChatFormatting.YELLOW);
            var0.drawString(var3, var9, var4 - var3.width(var9) / 2, var5, -1);
         }
      }
   }

   private static Component weaponName() {
      WeaponType[] var0 = WeaponType.values();
      return (Component)(salvoWeapon >= 0 && salvoWeapon < var0.length ? var0[salvoWeapon].displayName() : Component.empty());
   }
}
