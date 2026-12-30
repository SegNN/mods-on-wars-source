package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.ui.FLPVUi;
import com.flpv.client.ui.MineText;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class CockpitHud {
   static final int ON_SAND = -15068147;
   static final int SAND_LIP = -5927834;
   static final int CAP = 11;
   static final int AMBER = -998837;
   private static final Set<String> BRIEF = Set.of(
      "coach.ivf.auto_climb", "coach.ivf.auto_run", "coach.ivf.taxi_aim", "coach.ivf.taxi_keys", "coach.ivf.flaps_takeoff", "coach.ivf.autostarting"
   );
   private static final int BRIEF_TICKS = 140;
   private static Method hintNow;
   private static Method weaponsNow;
   private static Field drawnElsewhere;
   private static Field readOffPanel;
   private static boolean looked;
   private static float rest = 1.0F;
   private static float restO = 1.0F;
   private static float dials = 1.0F;
   private static float dialsO = 1.0F;
   private static float block = 1.0F;
   private static float blockO = 1.0F;
   private static List<CockpitHud.Piece> hint = List.of();
   private static List<CockpitHud.Piece> nextHint = List.of();
   private static String hintKey = "";
   private static String nextKey = "";
   private static int hintTicks;
   private static float hintUp;
   private static float hintUpO;
   private static Object[] weapons;
   private static float weaponsUp;
   private static float weaponsUpO;
   private static final int ROW = 14;

   private CockpitHud() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         restO = rest;
         dialsO = dials;
         blockO = block;
         hintUpO = hintUp;
         weaponsUpO = weaponsUp;
         if (var1.player == null || var1.level == null) {
            blockO = 1.0F;
            block = 1.0F;
            dialsO = 1.0F;
            dials = 1.0F;
            restO = 1.0F;
            rest = 1.0F;
            weaponsUpO = 0.0F;
            weaponsUp = 0.0F;
            hintUpO = 0.0F;
            hintUp = 0.0F;
            hint = nextHint = List.of();
            nextKey = "";
            hintKey = "";
            weapons = null;
         } else if (!var1.isPaused()) {
            String var2 = FLPVVehicleHintsHud.seat();
            boolean var3 = clean();
            rest = toward(rest, (!var3 || !working(var2)) && !FLPVVehicleHintsHud.shown() ? 1.0F : 0.0F, 0.14F);
            dials = toward(dials, var3 && inCockpit(var1, var2) ? 0.0F : 1.0F, 0.14F);
            offPanel(var3);
            block = toward(block, task() == 2 ? 1.0F : 0.0F, 0.14F);
            tickHint(ask(hintNow()) instanceof Component var4 ? var4 : null);
            Object[] var7 = ask(weaponsNow) instanceof Object[] var8 && var8.length >= 9 ? var8 : null;
            if (var7 != null) {
               weapons = var7;
            }

            weaponsUp = toward(weaponsUp, var7 != null ? 1.0F : 0.0F, 0.2F);
         }
      }
   }

   private static void offPanel(boolean var0) {
      if (readOffPanel != null) {
         try {
            readOffPanel.setBoolean(null, var0);
         } catch (IllegalAccessException var2) {
            readOffPanel = null;
         }
      }
   }

   private static boolean clean() {
      return FLPVHudPrefs.cleanCockpit() && !Minecraft.getInstance().options.keyPlayerList.isDown();
   }

   private static float toward(float var0, float var1, float var2) {
      return var0 < var1 ? Math.min(var1, var0 + var2) : Math.max(var1, var0 - var2);
   }

   private static boolean working(String var0) {
      return !var0.isEmpty() && !var0.endsWith(":passenger");
   }

   static boolean flies(String var0) {
      return var0.startsWith("ivf_heli") || var0.startsWith("ivf_plane") || var0.startsWith("mts_air");
   }

   private static boolean inCockpit(Minecraft var0, String var1) {
      return var1.startsWith("ivf_") && (flies(var1) && working(var1) || var1.endsWith(":driver")) && var0.options.getCameraType().isFirstPerson();
   }

   public static float rest(float var0) {
      return ease(Mth.lerp(var0, restO, rest));
   }

   public static float strip(float var0) {
      return ease(Mth.lerp(var0, dialsO, dials));
   }

   public static float block(float var0) {
      return ease(Mth.lerp(var0, blockO, block));
   }

   public static int task() {
      String var0 = FLPVVehicleHintsHud.seat();
      return clean() && working(var0) ? (flies(var0) ? 0 : 1) : 2;
   }

   static float ease(float var0) {
      return var0 <= 0.0F ? 0.0F : (var0 >= 1.0F ? 1.0F : var0 * var0 * (3.0F - 2.0F * var0));
   }

   public static boolean dismount(Component var0) {
      return var0.getContents() instanceof TranslatableContents var1 && var1.getKey().equals("mount.onboard");
   }

   private static Method hintNow() {
      if (!looked) {
         looked = true;

         try {
            Class var0 = Class.forName("ivf.forge.aircraft.frame.client.FlightCoach");
            Method var1 = var0.getMethod("hintNow");
            Method var2 = var0.getMethod("weaponsNow");
            drawnElsewhere = var0.getField("drawnElsewhere");
            drawnElsewhere.setBoolean(null, true);
            hintNow = var1;

            try {
               readOffPanel = var0.getField("readOffPanel");
            } catch (NoSuchFieldException var4) {
               readOffPanel = null;
            }

            weaponsNow = var2;
         } catch (Throwable var5) {
            weaponsNow = null;
            hintNow = null;
         }
      }

      return hintNow;
   }

   private static Object ask(Method var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            return var0.invoke(null);
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("IVF's coach did not answer, it draws its hints itself: {}", var4.toString());
            weaponsNow = null;
            hintNow = null;

            try {
               drawnElsewhere.setBoolean(null, false);
            } catch (Throwable var3) {
            }

            return null;
         }
      }
   }

   private static void tickHint(Component var0) {
      String var1 = var0 == null ? "" : (var0.getContents() instanceof TranslatableContents var2 ? var2.getKey() : var0.getString());
      if (!var1.equals(nextKey)) {
         nextKey = var1;
         hintTicks = 0;
      } else {
         hintTicks++;
      }

      nextHint = var0 == null ? List.of() : pieces(var0);
      if (hintKey.equals(nextKey)) {
         hint = nextHint.isEmpty() ? hint : nextHint;
      }

      boolean var4 = !nextKey.isEmpty() && (!BRIEF.contains(nextKey) || hintTicks <= 140);
      if (!hintKey.equals(nextKey)) {
         hintUp = toward(hintUp, 0.0F, 0.34F);
         if (hintUp <= 0.0F) {
            hintKey = nextKey;
            hint = nextHint;
            hintUpO = 0.0F;
         }
      } else {
         hintUp = toward(hintUp, var4 ? 1.0F : 0.0F, 0.2F);
      }
   }

   private static List<CockpitHud.Piece> pieces(Component var0) {
      ArrayList var1 = new ArrayList();
      if (!(var0.getContents() instanceof TranslatableContents var2)) {
         add(var1, var0.getString(), false);
         return var1;
      } else {
         String[] var10 = Language.getInstance().getOrDefault(var2.getKey(), var2.getKey()).split("%(?:\\d+\\$)?s", -1);
         Object[] var4 = var2.getArgs();
         StringBuilder var5 = new StringBuilder(var10[0]);

         for (int var6 = 1; var6 < var10.length; var6++) {
            Object var7 = var6 <= var4.length ? var4[var6 - 1] : "";
            if (!(var7 instanceof Component var8)) {
               var5.append(var7).append(var10[var6]);
            } else {
               add(var1, var5.toString().strip(), false);
               var5.setLength(0);
               if (var8.getSiblings().isEmpty()) {
                  add(var1, cap(var8), true);
               } else {
                  for (byte var9 = 0; var9 < var8.getSiblings().size(); var9 += 2) {
                     add(var1, cap((Component)var8.getSiblings().get(var9)), true);
                  }
               }

               var5.append(var10[var6].startsWith(":") ? var10[var6].substring(1) : var10[var6]);
            }
         }

         add(var1, var5.toString().replace("%%", "%").strip(), false);
         return var1;
      }
   }

   private static void add(List<CockpitHud.Piece> var0, String var1, boolean var2) {
      if (!var1.isEmpty()) {
         var0.add(new CockpitHud.Piece(var1, var2, var2 ? capWidth(var1) : BattleHud.smallWidth(var1)));
      }
   }

   private static String cap(Component var0) {
      if (var0.getContents() instanceof TranslatableContents var1 && (var1.getKey().startsWith("key.keyboard.") || var1.getKey().startsWith("key.mouse."))) {
         try {
            Key var5 = InputConstants.getKey(var1.getKey());
            return FLPVVehicleHintsHud.label(var5.getType(), var5.getValue());
         } catch (IllegalArgumentException var3) {
         }
      }

      String var4 = var0.getString().toUpperCase(Locale.ROOT);
      return var4.length() > 10 ? var4.substring(0, 10) : var4;
   }

   public static void render(Minecraft var0, GuiGraphics var1, float var2, int var3) {
      MapEdgeHud.render(var0, var1, var2);
      SilenceHud.render(var0, var1);
      HiddenHud.render(var0, var1);
      float var4 = ease(Mth.lerp(var2, hintUpO, hintUp));
      float var5 = ease(Mth.lerp(var2, weaponsUpO, weaponsUp));
      if (!var0.options.hideGui && (!(var4 <= 0.02F) || !(var5 <= 0.02F))) {
         BattleHud.push(var1);

         try {
            if (var4 > 0.02F && !hint.isEmpty()) {
               drawHint(var1, var4, BattleHud.compassY(var3) - (var0.player.isPassenger() ? 27 : 60));
            }

            if (var5 > 0.02F && weapons != null) {
               drawWeapons(var1, var5);
            }
         } finally {
            BattleHud.pop(var1);
         }
      }
   }

   private static void drawHint(GuiGraphics var0, float var1, int var2) {
      int var3 = 14;

      for (int var4 = 0; var4 < hint.size(); var4++) {
         var3 += hint.get(var4).width() + (var4 == 0 ? 0 : gap(var4));
      }

      int var9 = (BattleHud.width() - var3) / 2;
      var2 += Math.round((1.0F - var1) * 5.0F);
      plate(var0, var9, var2, var3, 17, var1, -2307672);
      int var5 = var9 + 7;

      for (int var6 = 0; var6 < hint.size(); var6++) {
         CockpitHud.Piece var7 = hint.get(var6);
         if (var6 > 0) {
            var5 += gap(var6);
         }

         if (var7.key()) {
            keycap(var0, var7.text(), var5, var2 + 3, var1);
         } else {
            BattleHud.small(var0, var7.text(), var5, var2 + 6, BattleHud.fade(-1, var1), true);
         }

         var5 += var7.width();
      }
   }

   private static int gap(int var0) {
      return hint.get(var0).key() && hint.get(var0 - 1).key() ? 2 : 5;
   }

   private static void drawWeapons(GuiGraphics var0, float var1) {
      String var2 = weapons[0] instanceof String var3 ? var3 : null;
      int var20 = num(1);
      int var21 = num(2);
      int var5 = num(3);
      int var6 = num(4);
      boolean var7 = Boolean.TRUE.equals(weapons[7]);
      boolean var8 = Boolean.TRUE.equals(weapons[8]);
      String var9 = !var8 && weapons[6] instanceof Component var10 ? var10.getString() : null;
      String var22 = var2 != null ? var2 : (var5 >= 0 ? (var21 > 0 && rows().length == 0 ? "Подвеска не выбрана" : "Пушка") : "Ловушки");
      int var23 = var2 != null ? var20 : (var5 >= 0 ? var5 : var6);
      String var12 = var2 != null && weapons[5] instanceof Component var13 ? var13.getString() : "";
      String var24 = var9 != null ? var9 : (var2 != null && var5 >= 0 ? "Пушка " + var5 + "   " : "") + (var2 == null && var5 < 0 ? "" : "Ловушки " + var6);
      String var25 = String.valueOf(var23);
      int var15 = BattleHud.width(var25);
      int var16 = Math.max(
         122, Math.max(BattleHud.smallWidth(var22) + (var12.isEmpty() ? 0 : BattleHud.smallWidth(var12) + 6), BattleHud.smallWidth(var24)) + var15 + 30
      );
      int var17 = BattleHud.width() - 8 - var16 + Math.round((1.0F - var1) * 14.0F);
      int var18 = BattleHud.height() - 8 - 34;
      plate(var0, var17, var18, var16, 34, var1, var7 ? -46532 : -2307672);
      BattleHud.small(var0, var22, var17 + 9, var18 + 10, BattleHud.fade(-1, var1), true);
      if (!var12.isEmpty()) {
         BattleHud.small(var0, var12, var17 + 9 + BattleHud.smallWidth(var22) + 6, var18 + 10, BattleHud.fade(-3094857, var1), true);
      }

      BattleHud.small(
         var0,
         var7 && var9 == null ? "Цель захвачена" : var24,
         var17 + 9,
         var18 + 21,
         BattleHud.fade(var9 != null ? -998837 : (var7 ? -46532 : -3094857), var1),
         true
      );
      int var19 = var17 + var16 - 10 - var15;
      var0.fill(var19 - 9, var18 + 8, var19 - 8, var18 + 34 - 7, BattleHud.fade(956301311, var1));
      BattleHud.text(var0, var25, var19, var18 + 14, BattleHud.fade(var23 > 0 ? -1 : -46532, var1), true);
      drawRows(var0, var17, var18 - 4, var16, var1);
   }

   private static void drawRows(GuiGraphics var0, int var1, int var2, int var3, float var4) {
      Object[][] var5 = rows();
      if (var5.length != 0) {
         int var6 = var5.length * 14 + 7;
         int var7 = var2 - var6;
         plate(var0, var1, var7, var3, var6, var4, 620756991);

         for (int var8 = 0; var8 < var5.length; var8++) {
            Object[] var9 = var5[var8];
            int var10 = var7 + 4 + var8 * 14;
            int var11 = var9[1] instanceof Number var12 ? var12.intValue() : 0;
            boolean var15 = Boolean.TRUE.equals(var9[2]);
            if (var15) {
               var0.fill(var1 + 3, var10, var1 + var3 - 3, var10 + 14 - 1, BattleHud.fade(956301311, var4));
            }

            String var16 = String.valueOf(var9[3]);
            String var14 = String.valueOf(var11);
            keycap(var0, var16, var1 + 6, var10 + 1, var4);
            BattleHud.small(
               var0, String.valueOf(var9[0]), var1 + 6 + Math.max(capWidth(var16), 11) + 5, var10 + 4, BattleHud.fade(var15 ? -1 : -3094857, var4), true
            );
            BattleHud.small(
               var0, var14, var1 + var3 - 9 - BattleHud.smallWidth(var14), var10 + 4, BattleHud.fade(var11 == 0 ? -46532 : (var15 ? -1 : -3094857), var4), true
            );
         }
      }
   }

   private static Object[][] rows() {
      return weapons != null && weapons.length > 9 && weapons[9] instanceof Object[][] var0 ? var0 : new Object[0][];
   }

   private static int num(int var0) {
      return weapons[var0] instanceof Number var1 ? var1.intValue() : 0;
   }

   static int cornerTaken(float var0) {
      int var1 = rows().length;
      return Math.round(ease(Mth.lerp(var0, weaponsUpO, weaponsUp)) * (39 + (var1 > 0 ? var1 * 14 + 11 : 0)));
   }

   public static void plate(GuiGraphics var0, int var1, int var2, int var3, int var4, float var5, int var6) {
      FLPVUi.drawRoundedRect(var0, var1, var2, var3, var4, BattleHud.fade(-1274082037, var5));
      FLPVUi.drawRoundedOutline(var0, var1, var2, var3, var4, BattleHud.fade(620756991, var5));
      var0.fill(var1 + 6, var2, var1 + var3 - 6, var2 + 1, BattleHud.fade(var6, var5));
   }

   static boolean arrow(String var0) {
      return var0.length() == 1 && var0.charAt(0) >= 8592 && var0.charAt(0) <= 8595;
   }

   public static int capWidth(String var0) {
      return arrow(var0) ? 11 : Math.max(11, BattleHud.smallWidth(var0) + 7);
   }

   public static void keycap(GuiGraphics var0, String var1, int var2, int var3, float var4) {
      int var5 = capWidth(var1);
      int var6 = BattleHud.fade(-15068147, var4);
      FLPVUi.drawRoundedRect(var0, var2, var3, var5, 11, BattleHud.fade(-5927834, var4));
      FLPVUi.drawRoundedRect(var0, var2, var3, var5, 9, BattleHud.fade(-2307672, var4));
      if (!arrow(var1)) {
         float var10 = MineText.caps(7.0F, BattleHud.unit());
         BattleHud.small(var0, var1, var2 + (var5 - MineText.width(var1, 7.0F, BattleHud.unit())) / 2.0F, var3 + (9.0F - var10) / 2.0F, var6, false);
      } else {
         int var7 = var2 + var5 / 2;
         int var8 = var3 + 4;

         for (int var9 = 0; var9 < 3; var9++) {
            switch (var1.charAt(0)) {
               case '←':
                  var0.fill(var7 - 1 + var9, var8 - var9, var7 + var9, var8 + var9 + 1, var6);
                  break;
               case '↑':
                  var0.fill(var7 - var9, var8 - 1 + var9, var7 + var9 + 1, var8 + var9, var6);
                  break;
               case '→':
               default:
                  var0.fill(var7 + 1 - var9, var8 - var9, var7 + 2 - var9, var8 + var9 + 1, var6);
                  break;
               case '↓':
                  var0.fill(var7 - var9, var8 + 1 - var9, var7 + var9 + 1, var8 + 2 - var9, var6);
            }
         }
      }
   }

   private record Piece(String text, boolean key, int width) {
   }
}
