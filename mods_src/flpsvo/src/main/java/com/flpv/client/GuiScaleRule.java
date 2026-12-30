package com.flpv.client;

import com.flpv.FLPV;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GuiScaleRule {
   public static final int MIN = 1;
   public static final int MAX = 4;
   public static final int DEFAULT = 3;
   private static Field value;
   private static boolean first = true;
   private static int tick;

   private GuiScaleRule() {
   }

   public static int chosen(Minecraft var0) {
      int var1 = (Integer)var0.options.guiScale().get();
      return var1 <= 0 ? 3 : Math.min(var1, 4);
   }

   public static int fits(Minecraft var0) {
      return Mth.clamp(var0.getWindow().calculateScale(0, var0.isEnforceUnicode()), 1, 4);
   }

   public static void set(Minecraft var0, int var1) {
      int var2 = Mth.clamp(var1, 1, 4);
      OptionInstance var3 = var0.options.guiScale();
      if ((Integer)var3.get() != var2) {
         var3.set(var2);
      }

      if ((Integer)var3.get() != var2) {
         try {
            if (value == null) {
               value = ObfuscationReflectionHelper.findField(OptionInstance.class, "f_231481_");
            }

            value.set(var3, var2);
         } catch (Exception var5) {
            FLPV.LOGGER.warn("[FLPV] GUI scale {} kept as {}: {}", new Object[]{var2, var3.get(), var5.toString()});
         }
      }

      var0.options.save();
      var0.tell(var0::resizeDisplay);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && ++tick % 20 == 0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.getOverlay() == null) {
            if (first) {
               first = false;
               if (firstTime()) {
                  if ((Integer)var1.options.guiScale().get() != 3) {
                     set(var1, 3);
                  }

                  return;
               }
            }

            int var2 = (Integer)var1.options.guiScale().get();
            if (var2 < 1 || var2 > 4) {
               set(var1, chosen(var1));
            }
         }
      }
   }

   private static boolean firstTime() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("gui_scale_default_v2.done");
         if (Files.exists(var0)) {
            return false;
         } else {
            Files.createDirectories(var0.getParent());
            Files.writeString(var0, "round 218: GUI scale 3 was set once; delete this file to set it again");
            return true;
         }
      } catch (Exception var1) {
         FLPV.LOGGER.warn("[FLPV] default GUI scale: {}", var1.toString());
         return false;
      }
   }
}
