package com.flpv.client.hud;

import com.flpv.client.decor.DecorAim;
import com.flpv.decor.DecorPlace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class DecorHintsHud {
   private static final int ROW = 14;
   private static final int PAD = 9;
   private static final String[][] CAPS = new String[][]{{"ПКМ"}, {"ALT", "колесо"}, {"R"}, {"CTRL", "колесо"}, {"SHIFT"}};
   private static final String[] KEYS = new String[]{"put", "turn", "turn15", "lift", "grid"};
   private static float up;
   private static float upO;
   private static String title = "";

   private DecorHintsHud() {
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         upO = up;
         up = Mth.clamp(up + (DecorAim.kind() != null ? 0.2F : -0.2F), 0.0F, 1.0F);
         if (DecorAim.kind() != null) {
            title = DecorAim.kind().getName().getString();
         }
      }
   }

   public static float shown(float var0) {
      return CockpitHud.ease(Mth.lerp(var0, upO, up));
   }

   @SubscribeEvent
   public static void onHud(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      float var2 = shown(var0.getPartialTick());
      if (!(var2 <= 0.02F) && var1.player != null && var1.screen == null && !var1.options.hideGui && !FLPVTab.open()) {
         GuiGraphics var3 = var0.getGuiGraphics();
         BattleHud.push(var3);

         try {
            draw(var3, var2, DecorAim.plan());
         } finally {
            BattleHud.pop(var3);
         }
      }
   }

   private static void draw(GuiGraphics var0, float var1, DecorPlace.Plan var2) {
      String var3 = var2 != null && var2.why() != null ? Component.translatable(var2.why(), new Object[]{var2.arg()}).getString() : null;
      int var4 = 0;
      int var5 = 0;
      String[] var6 = new String[KEYS.length];

      for (int var7 = 0; var7 < KEYS.length; var7++) {
         int var8 = -2;

         for (String var12 : CAPS[var7]) {
            var8 += CockpitHud.capWidth(var12) + 2;
         }

         var4 = Math.max(var4, var8);
         var6[var7] = Component.translatable("flpv.decor.key." + KEYS[var7]).getString();
         var5 = Math.max(var5, BattleHud.smallWidth(var6[var7]));
      }

      int var18 = Math.max(Math.max(BattleHud.smallWidth(title), var4 + 7 + var5), var3 == null ? 0 : BattleHud.smallWidth(var3)) + 18;
      int var19 = 22 + KEYS.length * 14 + (var3 == null ? 0 : 14);
      int var20 = BattleHud.width() - 8 - var18 + Math.round((1.0F - var1) * 14.0F);
      int var21 = BattleHud.height() - 8 - var19;
      CockpitHud.plate(var0, var20, var21, var18, var19, var1, var3 == null ? -2307672 : -46532);
      BattleHud.small(var0, title, var20 + 9, var21 + 7, BattleHud.fade(-2307672, var1), true);

      for (int var22 = 0; var22 < KEYS.length; var22++) {
         int var23 = var20 + 9;
         int var13 = var21 + 17 + var22 * 14;

         for (String var17 : CAPS[var22]) {
            CockpitHud.keycap(var0, var17, var23, var13, var1);
            var23 += CockpitHud.capWidth(var17) + 2;
         }

         BattleHud.small(var0, var6[var22], var20 + 9 + var4 + 7, var13 + 3, BattleHud.fade(-1, var1), true);
      }

      if (var3 != null) {
         BattleHud.small(var0, var3, var20 + 9, var21 + 20 + KEYS.length * 14, BattleHud.fade(-46532, var1), true);
      }
   }
}
