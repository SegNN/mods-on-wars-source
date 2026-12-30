package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.item.GeigerCounterItem;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.radiation.GeigerFormat;
import com.flpv.inbound.registry.ModSounds;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;

public final class Geiger {
   private static final double CPS_PER_USV = 2.5;
   private static final double MAX_CPS = 400.0;
   private static final RandomSource RANDOM = RandomSource.create();

   private Geiger() {
   }

   private static boolean holding(LocalPlayer var0) {
      return var0.getMainHandItem().getItem() instanceof GeigerCounterItem || var0.getOffhandItem().getItem() instanceof GeigerCounterItem;
   }

   static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      LocalPlayer var1 = var0.player;
      if (var1 != null && holding(var1)) {
         S2C.Radiation var2 = ClientNuclear.radiationState();
         double var3 = GeigerFormat.microSievertsPerHour(var2 == null ? 0.0 : var2.rate());
         double var5 = Math.min(400.0, var3 * 2.5) / 20.0;
         int var7 = poisson(var5);

         for (int var8 = 0; var8 < Math.min(3, var7); var8++) {
            var0.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)ModSounds.GEIGER_CLICK.get(), 0.9F + RANDOM.nextFloat() * 0.2F, 0.5F));
         }
      }
   }

   private static int poisson(double var0) {
      if (var0 <= 0.0) {
         return 0;
      } else {
         double var2 = Math.exp(-var0);
         double var4 = 1.0;
         int var6 = 0;

         do {
            var6++;
            var4 *= RANDOM.nextDouble();
         } while (var4 > var2 && var6 < 50);

         return var6 - 1;
      }
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      Minecraft var2 = Minecraft.getInstance();
      LocalPlayer var3 = var2.player;
      if (var3 != null && !var2.options.hideGui && holding(var3)) {
         S2C.Radiation var4 = ClientNuclear.radiationState();
         double var5 = var4 == null ? 0.0 : var4.rate();
         double var7 = GeigerFormat.microSievertsPerHour(var5);
         ChatFormatting var9 = var7 < 1.0
            ? ChatFormatting.GREEN
            : (var7 < 100.0 ? ChatFormatting.YELLOW : (var7 < 10000.0 ? ChatFormatting.GOLD : ChatFormatting.RED));
         MutableComponent var10 = Component.translatable("inbound.geiger.rate", new Object[]{GeigerFormat.rate(var5)}).withStyle(var9);
         MutableComponent var11 = Component.translatable(
               "inbound.geiger.dose", new Object[]{String.format(Locale.ROOT, "%.2f", var4 == null ? 0.0F : var4.doseGy())}
            )
            .withStyle(ChatFormatting.GRAY);
         Font var12 = var2.font;
         int var13 = var0.guiWidth() / 2 + 98;
         int var14 = var0.guiHeight() - 30;
         var0.drawString(var12, var10, var13, var14, -1);
         var0.drawString(var12, var11, var13, var14 + 10, -1);
      }
   }
}
