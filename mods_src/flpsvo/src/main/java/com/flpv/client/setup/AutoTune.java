package com.flpv.client.setup;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class AutoTune {
   private static final GraphicsSetup.Preset[] ORDER = new GraphicsSetup.Preset[]{
      GraphicsSetup.Preset.HIGH, GraphicsSetup.Preset.NORMAL, GraphicsSetup.Preset.LOW
   };
   private static int index = -1;
   private static int ticks;
   private static long frames;
   private static int samples;
   private static GraphicsSetup.State last;

   private AutoTune() {
   }

   public static void start() {
      index = 0;
      ticks = 0;
      frames = 0L;
      samples = 0;
      try_(ORDER[0]);
   }

   private static void try_(GraphicsSetup.Preset var0) {
      GraphicsSetup.State var1 = GraphicsSetup.preset(var0);
      var1.auto = true;
      GraphicsSetup.apply(var1, last);
      last = var1;
   }

   static void tick() {
      if (index >= 0) {
         Minecraft var0 = Minecraft.getInstance();
         ticks++;
         if (ticks > 40) {
            frames = frames + var0.getFps();
            samples++;
         }

         if (ticks % 20 == 0 && var0.player != null) {
            var0.player.displayClientMessage(Component.literal("§7Автонастройка графики: проверяю «" + ORDER[index].title + "»…"), true);
         }

         if (ticks >= 140) {
            double var1 = samples == 0 ? 0.0 : (double)frames / samples;
            if (!(var1 >= 55.0) && index != ORDER.length - 1) {
               index++;
               ticks = 0;
               frames = 0L;
               samples = 0;
               try_(ORDER[index]);
            } else {
               GraphicsSetup.Preset var3 = var1 >= 55.0 ? ORDER[index] : GraphicsSetup.Preset.POTATO;
               if (var3 == GraphicsSetup.Preset.POTATO) {
                  try_(var3);
               }

               if (var0.player != null) {
                  var0.player.displayClientMessage(Component.literal("§aГрафика настроена: «" + var3.title + "» (" + Math.round(var1) + " кадров)"), true);
               }

               index = -1;
            }
         }
      }
   }
}
