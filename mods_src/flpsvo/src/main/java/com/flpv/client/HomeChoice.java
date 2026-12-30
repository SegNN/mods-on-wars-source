package com.flpv.client;

import com.flpv.client.kpk.app.AppsClient;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class HomeChoice {
   private static final float TOP = 968.0F;
   private static final float HIGH = 58.0F;
   private static final float WIDE = 290.0F;
   private static final float GAP = 20.0F;
   private static boolean offered;
   private static boolean freed;
   private static int chosen;
   private static final boolean[] MAY = new boolean[]{true, false, false};
   private static String tent = "";
   private static final String[] NAMES = new String[]{"flpv.death.barracks", "flpv.death.home", "flpv.death.tent"};
   private static String refusal = "";
   private static long refusedAt;

   private HomeChoice() {
   }

   static void reset() {
      offered = false;
      chosen = 0;
      refusal = "";
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         offered = true;
         chosen = 0;
         MAY[1] = !var1.isReadable() || var1.readBoolean();
         tent = var1.isReadable() ? var1.readUtf(80) : "";
         MAY[2] = !tent.isEmpty();
      } else if (var0 == 2) {
         chosen = Mth.clamp(var1.readByte(), 0, 2);
         refusal = var1.readUtf(100);
         refusedAt = Util.getMillis();
      }
   }

   static boolean home() {
      return offered && chosen == 1;
   }

   static String where() {
      return offered && chosen != 0 ? (chosen == 1 ? "_home" : "_tent") : "";
   }

   public static boolean shown() {
      return offered && DeathVeil.waiting();
   }

   private static void choose(int var0) {
      if (chosen != var0) {
         chosen = var0;
         refusal = "";
         AppsClient.send("hspawn", 1, var1 -> var1.writeByte(var0));
         WakeUp.heart(0.45F, 1.3F);
      }
   }

   @SubscribeEvent
   public static void onChoiceTick(ClientTickEvent var0) {
      if (var0.phase == Phase.START) {
         Minecraft var1 = Minecraft.getInstance();
         if (shown() && var1.player != null) {
            if (var1.screen == null) {
               if (var1.mouseHandler.isMouseGrabbed()) {
                  var1.mouseHandler.releaseMouse();
               }

               freed = true;

               for (int var2 = 0; var2 < 3; var2++) {
                  while (var1.options.keyHotbarSlots[var2].consumeClick()) {
                     if (at(var2) >= 0) {
                        choose(at(var2));
                     }
                  }
               }
            }
         } else {
            if (freed) {
               freed = false;
               if (var1.screen == null && var1.player != null) {
                  var1.mouseHandler.grabMouse();
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onChoiceClick(Pre var0) {
      if (shown() && Minecraft.getInstance().screen == null) {
         var0.setCanceled(true);
         if (var0.getAction() == 1 && var0.getButton() == 0) {
            int var1 = over();
            if (var1 >= 0) {
               choose(var1);
            }
         }
      }
   }

   private static int at(int var0) {
      for (int var1 = 0; var1 < 3; var1++) {
         if (MAY[var1] && var0-- == 0) {
            return var1;
         }
      }

      return -1;
   }

   private static int buttons() {
      return (MAY[1] ? 2 : 1) + (MAY[2] ? 1 : 0);
   }

   private static float middle(int var0) {
      return (var0 - (buttons() - 1) / 2.0F) * 310.0F;
   }

   private static int over() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.screen == null && !var0.mouseHandler.isMouseGrabbed()) {
         float var1 = 1080.0F / Math.max(1, var0.getWindow().getScreenHeight());
         float var2 = (float)var0.mouseHandler.xpos() * var1 - var0.getWindow().getScreenWidth() * var1 / 2.0F;
         float var3 = (float)var0.mouseHandler.ypos() * var1;
         if (var3 >= 968.0F && var3 <= 1026.0F) {
            for (int var4 = 0; var4 < buttons(); var4++) {
               if (Math.abs(var2 - middle(var4)) <= 145.0F) {
                  return at(var4);
               }
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   static void draw(GuiGraphics var0, float var1, float var2) {
      if (offered && !(var2 < 0.03F)) {
         int var3 = shown() ? over() : -1;

         for (int var4 = 0; var4 < buttons(); var4++) {
            float var5 = var1 / 2.0F + middle(var4);
            int var6 = at(var4);
            int var7 = Math.round(var5 - 145.0F);
            int var8 = Math.round(var5 + 145.0F);
            int var9 = Math.round(968.0F);
            int var10 = Math.round(1026.0F);
            boolean var11 = chosen == var6;
            var0.fill(var7, var9, var8, var10, DeathVeil.fade(var11 ? 870107560 : (var3 == var6 ? 536013531 : 234023643), var2));
            int var12 = DeathVeil.fade(var11 ? -2307672 : (var3 == var6 ? -857381 : -2138209678), var2);
            int var13 = var11 ? 3 : 2;
            var0.fill(var7, var9, var8, var9 + var13, var12);
            var0.fill(var7, var10 - var13, var8, var10, var12);
            var0.fill(var7, var9 + var13, var7 + var13, var10 - var13, var12);
            var0.fill(var8 - var13, var9 + var13, var8, var10 - var13, var12);
            DeathVeil.text(var0, 20.0F, String.valueOf(var4 + 1), var7 + 26.0F, 997.0F, -7503246, var2);
            DeathVeil.text(var0, 30.0F, I18n.get(NAMES[var6], new Object[0]), var5, 997.0F, var11 ? -857381 : -7503246, var2);
         }

         float var14 = (float)(Util.getMillis() - refusedAt) / 1000.0F;
         if (!refusal.isEmpty() && var14 < 6.0F) {
            DeathVeil.text(var0, 22.0F, refusal, var1 / 2.0F, 1050.0F, -3652305, var2 * Mth.clamp((6.0F - var14) / 0.6F, 0.0F, 1.0F));
         }
      }
   }
}
