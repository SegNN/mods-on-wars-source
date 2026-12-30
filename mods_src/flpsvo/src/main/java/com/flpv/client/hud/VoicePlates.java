package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.WalkieTalkieUtil;
import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVKeyMappings;
import com.flpv.client.FLPVRadioClient;
import com.flpv.client.ui.MineText;
import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import com.flpv.compat.voicechat.RadioMode;
import com.flpv.network.LeaderInfo;
import com.mojang.blaze3d.platform.Window;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class VoicePlates {
   private static final int ROW = 11;
   private static final int PITCH = 13;
   private static final int MOST = 4;
   private static final int MOST_W = 170;
   private static final int NAME_X = 25;
   private static final int COMMON = -2307672;
   private static final int OFFICERS = -868795;
   private static final int COMMANDERS = -1151161;
   private static final int WALKIE = -6442300;
   private static final Object ME = new Object();
   private static final List<VoicePlates.Line> LINES = new ArrayList<>();
   private static final List<VoicePlates.Test> TESTS = new CopyOnWriteArrayList<>();
   private static final int[] BOX = new int[4];
   private static long last;
   private static long asked;
   private static boolean owned;
   private static float width;
   private static float foot;
   private static float more;
   private static int moreN;
   private static String moreText = "";
   private static Field dashFrame;
   private static final Method[] DASH = new Method[4];
   private static boolean dashLooked;
   private static final float[] DASH_BOX = new float[2];

   private VoicePlates() {
   }

   public static void test(String var0, int var1) {
      if (var0 == null) {
         TESTS.clear();
      } else {
         TESTS.add(new VoicePlates.Test(var0, var1));
      }
   }

   public static int[] box() {
      return (int[])BOX.clone();
   }

   public static String stateForTests() {
      StringBuilder var0 = new StringBuilder();

      for (VoicePlates.Line var2 : LINES) {
         if (var2.up > 0.5F) {
            var0.append(var2.name).append('|').append(var2.channel).append("; ");
         }
      }

      return more > 0.5F ? var0 + "+" + moreN : var0.toString().trim();
   }

   private static VoicePlates.Line line(Object var0) {
      for (int var1 = 0; var1 < LINES.size(); var1++) {
         if (LINES.get(var1).key.equals(var0)) {
            return LINES.get(var1);
         }
      }

      return null;
   }

   private static void speaks(Object var0, String var1, String var2, int var3) {
      VoicePlates.Line var4 = line(var0);
      if (var4 == null) {
         var4 = new VoicePlates.Line(var0);
         LINES.add(var0 == ME ? 0 : LINES.size(), var4);
      }

      var4.seen = true;
      var4.tone = var3;
      if (!var1.equals(var4.name) || !var2.equals(var4.channel)) {
         var4.name = var1;
         var4.channel = var2;
         var4.unit = 0;
      }
   }

   private static void ask(Minecraft var0, boolean var1, boolean var2) {
      for (int var3 = 0; var3 < LINES.size(); var3++) {
         LINES.get(var3).seen = false;
      }

      if (var2) {
         RadioMode var10 = var1 ? RadioMode.COMMANDER : FLPVKeyMappings.squadRadioMode;
         speaks(ME, "Вы в эфире", label(var10), tone(var10));
      }

      UUID var11 = var0.player.getUUID();

      for (UUID var5 : FLPVVoicechatPlugin.getActiveRemoteTalkers()) {
         if (!var5.equals(var11) && !(FLPVVoicechatPlugin.getTalkingAlpha(var5) <= 0.05F)) {
            String var6 = name(var0, var5);
            if (var6 != null) {
               RadioMode var7 = FLPVVoicechatPlugin.getRemoteRadioMode(var5);
               speaks(var5, var6, label(var7), tone(var7));
            }
         }
      }

      List<UUID> var12 = FLPVVoicechatPlugin.heardStaticWithin(450L);
      String var13 = var12.isEmpty() ? null : frequency(var0);

      for (UUID var17 : var12) {
         if (!var17.equals(var11)) {
            VoicePlates.Line var8 = line(var17);
            if (var8 == null || !var8.seen) {
               String var9 = name(var0, var17);
               if (var9 != null) {
                  speaks(var17, var9, var13 == null ? "Рация" : "Рация " + var13, -6442300);
               }
            }
         }
      }

      for (VoicePlates.Test var18 : TESTS) {
         RadioMode var19 = var18.channel == 1 ? RadioMode.COMMANDER : (var18.channel == 3 ? RadioMode.OFFICER : RadioMode.SQUAD);
         if (var18.channel < 0) {
            speaks(ME, "Вы в эфире", "Отряд", -2307672);
         } else {
            speaks(
               var18.name,
               var18.name,
               var18.channel == 2 ? "Рация 446.25" : (var19 == RadioMode.SQUAD ? "Отряд" : label(var19)),
               var18.channel == 2 ? -6442300 : tone(var19)
            );
         }
      }

      for (int var16 = 0; var16 < LINES.size(); var16++) {
         LINES.get(var16).on = LINES.get(var16).seen;
      }
   }

   private static String label(RadioMode var0) {
      return var0 == RadioMode.COMMANDER ? "Командиры" : (var0 == RadioMode.OFFICER ? "Офицеры" : BattleHud.sentence(FLPVRadioClient.plateLabel(var0)));
   }

   private static int tone(RadioMode var0) {
      return var0 == RadioMode.COMMANDER ? -1151161 : (var0 == RadioMode.OFFICER ? -868795 : -2307672);
   }

   private static String name(Minecraft var0, UUID var1) {
      if (var0.level != null) {
         for (Player var3 : var0.level.players()) {
            if (var3.getUUID().equals(var1)) {
               return var3.getGameProfile().getName();
            }
         }
      }

      for (LeaderInfo var6 : FLPVClientData.teammates()) {
         if (var1.equals(var6.uuid())) {
            return var6.name();
         }
      }

      ClientPacketListener var5 = var0.getConnection();
      PlayerInfo var7 = var5 == null ? null : var5.getPlayerInfo(var1);
      return var7 == null ? null : var7.getProfile().getName();
   }

   private static String frequency(Minecraft var0) {
      try {
         for (ItemStack var2 : WalkieTalkieUtil.getWalkieTalkies(var0.player)) {
            double var3 = var2.hasTag() ? var2.getTag().getDouble("walkietalkie.frequency") : 0.0;
            if (var3 > 0.0) {
               return String.format(Locale.ROOT, "%.2f", var3);
            }
         }
      } catch (Throwable var5) {
      }

      return null;
   }

   private static float[] dash(Minecraft var0, int var1) {
      Entity var2 = var0.player.getVehicle();
      if (var2 != null && var2.getClass().getName().startsWith("ivf.")) {
         if (!dashLooked) {
            dashLooked = true;

            try {
               Field var3 = Class.forName("ivf.forge.client.DriverDashboard").getDeclaredField("lastFrame");
               var3.setAccessible(true);
               String[] var4 = new String[]{"x", "y", "scale", "message"};

               for (int var5 = 0; var5 < var4.length; var5++) {
                  (DASH[var5] = var3.getType().getDeclaredMethod(var4[var5])).setAccessible(true);
               }

               dashFrame = var3;
            } catch (RuntimeException | LinkageError | ReflectiveOperationException var9) {
               FLPV.LOGGER.debug("Radio lines: no driver's plate of IVF: {}", var9.toString());
            }
         }

         if (dashFrame == null) {
            return null;
         } else {
            try {
               Object var10 = dashFrame.get(null);
               if (var10 == null) {
                  return null;
               } else {
                  int var11 = (Integer)DASH[0].invoke(var10);
                  int var12 = (Integer)DASH[1].invoke(var10);
                  int var6 = (Integer)DASH[2].invoke(var10);
                  int var7 = var0.getWindow().getHeight();
                  if (!((String)DASH[3].invoke(var10)).isEmpty()) {
                     var12 -= 20 * var6;
                  }

                  if (var11 <= var0.getWindow().getWidth() / 3 && var12 >= var7 / 2) {
                     DASH_BOX[0] = (float)(var11 + 160 * var6) / var1;
                     DASH_BOX[1] = (float)(var7 - var12) / var1;
                     return DASH_BOX;
                  } else {
                     return null;
                  }
               }
            } catch (RuntimeException | ReflectiveOperationException var8) {
               dashFrame = null;
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static String onDashForTests() {
      Minecraft var0 = Minecraft.getInstance();
      float[] var1 = var0.player == null ? null : dash(var0, BattleHud.unit());
      if (var1 == null) {
         return "";
      } else {
         boolean var2 = BOX[0] >= var1[0] || BattleHud.height() - BOX[3] >= var1[1];
         return var2 ? "" : Arrays.toString(BOX) + " on the plate to " + var1[0] + ", " + var1[1] + " high, of " + BattleHud.height();
      }
   }

   public static void render(Minecraft var0, GuiGraphics var1) {
      BOX[0] = BOX[1] = BOX[2] = BOX[3] = 0;
      if (var0.player != null && !var0.options.hideGui) {
         long var2 = Util.getMillis();
         float var4 = Math.min(0.1F, (float)(var2 - last) / 1000.0F);
         last = var2;
         boolean var5 = FLPVKeyMappings.isCommanderRadioPressed();
         boolean var6 = var5 || FLPVKeyMappings.isSquadRadioPressed();
         if (var6 != owned || var2 - asked >= 100L) {
            owned = var6;
            asked = var2;
            ask(var0, var5, var6);
         }

         if (LINES.isEmpty()) {
            more = 0.0F;
         } else {
            Window var7 = var0.getWindow();
            int var8 = BattleHud.unit();
            int var9 = BattleHud.width();
            int var10 = BattleHud.height();
            float var11 = (float)var7.getGuiScale() / var8;
            int var12 = (var9 - 198) / 2;
            int var13 = 134;
            float[] var14 = dash(var0, var8);
            if (var14 != null && var14[1] > 40.0F) {
               var13 = Math.max(var13, (int)Math.ceil(var14[0]) + 4);
            }

            int var15 = var12 - 14 - var13;
            boolean var16 = var15 >= 140;
            int var17 = var16 ? var13 : 8;
            int var18 = more > 0.0F ? BattleHud.smallWidth(moreText) + 10 : 0;
            int var19 = Math.min(170, (var16 ? var15 : var12 - 12 - 8) - var18);
            float var20 = var16 ? 8.0F : 46.0F;
            float var21 = var10 * 0.6F;
            if (var14 != null && var17 < var14[0]) {
               var20 = Math.max(var20, var14[1] + 2.0F);
            }

            if (var17 < 244.0F * var11) {
               var21 = Math.min(var21, 99.0F * var11);
               if (FLPVMessengerFeedHud.lastTopFb > 0) {
                  if (var16) {
                     var21 = Math.min(var21, (float)(var7.getHeight() - FLPVMessengerFeedHud.lastBottomFb) / var8 - 1.0F);
                  } else {
                     var20 = Math.max(var20, (float)(var7.getHeight() - FLPVMessengerFeedHud.lastTopFb) / var8 + 2.0F);
                  }
               }
            }

            if (FLPVVehicleHintsHud.heldFoot > 0 && var17 + var19 > FLPVVehicleHintsHud.heldX) {
               var21 = Math.min(var21, FLPVVehicleHintsHud.heldFoot - 2.0F);
            }

            int var22 = Mth.clamp((int)((var21 - var20 + 13.0F - 11.0F) / 13.0F), 1, 4);
            int var23 = 0;
            int var24 = 0;
            float var25 = 0.0F;
            float var26 = 122.0F;

            for (int var27 = LINES.size() - 1; var27 >= 0; var27--) {
               if (!LINES.get(var27).on && LINES.get(var27).up <= 0.0F) {
                  LINES.remove(var27);
               }
            }

            for (int var38 = 0; var38 < LINES.size(); var38++) {
               VoicePlates.Line var28 = LINES.get(var38);
               var25 = Math.max(var25, var28.up);
               boolean var29 = var28.on && var23 < var22;
               if (var29) {
                  var23++;
               } else if (var28.on) {
                  var24++;
               }

               var28.up = Mth.clamp(var28.up + (var29 ? var4 / 0.16F : -var4 / 0.28F), 0.0F, 1.0F);
               if (!(var28.up <= 0.0F)) {
                  measure(var28, var8, var19);
                  var26 = Math.max(var26, (float)(25 + var28.nameW + 6 + var28.channelW + 5));
               }
            }

            if (var24 > 0 && var24 != moreN) {
               moreN = var24;
               moreText = "ещё " + var24;
            }

            more = Mth.clamp(more + (var24 > 0 ? var4 / 0.16F : -var4 / 0.28F), 0.0F, 1.0F);
            var26 = Math.min(var26, (float)var19);
            width = var25 <= 0.0F ? var26 : width + (var26 - width) * Math.min(1.0F, var4 * 14.0F);
            foot = var25 <= 0.0F ? var20 : foot + (var20 - foot) * Math.min(1.0F, var4 * 12.0F);
            BattleHud.push(var1);

            try {
               int var39 = Math.round(width);
               float var40 = 0.0F;
               float var41 = var10 - foot;

               for (int var30 = 0; var30 < LINES.size(); var30++) {
                  VoicePlates.Line var31 = LINES.get(var30);
                  if (!(var31.up <= 0.0F)) {
                     float var32 = ease((var31.up - 0.35F) / 0.65F);
                     float var33 = var10 - foot - 11.0F - var40 * 13.0F;
                     if (var32 > 0.02F) {
                        var41 = Math.min(var41, var33);
                        draw(var1, var31, snap(var17 - (1.0F - var32) * 6.0F, var8), snap(var33, var8), var39, var8, var32, var2);
                     }

                     var40 += ease(var31.up / 0.65F);
                  }
               }

               BOX[0] = var17;
               BOX[1] = (int)Math.floor(var41);
               BOX[2] = var17 + var39;
               BOX[3] = Math.round(var10 - foot);
               if (more > 0.02F && var40 > 0.0F) {
                  int var42 = BattleHud.smallWidth(moreText) + 8;
                  var1.pose().pushPose();
                  var1.pose().translate(var17 + var39 + 2, snap(var10 - foot - 11.0F - Math.max(0.0F, var40 - 1.0F) * 13.0F, var8), 0.0F);
                  plate(var1, var42, BattleHud.fade(620756991, more), more);
                  BattleHud.small(var1, moreText, 4.0F, snap((11.0F - MineText.caps(7.0F, var8)) / 2.0F, var8), BattleHud.fade(-3094857, more), true);
                  var1.pose().popPose();
                  BOX[2] = BOX[2] + 2 + var42;
               }
            } finally {
               BattleHud.pop(var1);
            }
         }
      }
   }

   private static float size(int var0, int var1) {
      return var0 < 3 && var1 >= 140 ? 10.0F : 7.0F;
   }

   private static void measure(VoicePlates.Line var0, int var1, int var2) {
      if (var0.unit != var1 || var0.room != var2) {
         var0.unit = var1;
         var0.room = var2;
         var0.size = size(var1, var2);
         var0.channelW = BattleHud.smallWidth(var0.channel);
         if (var2 - 25 - var0.channelW - 11 < 40) {
            var0.channelW = 0;
         }

         var0.shown = MineText.fit(var0.name, var0.size, var1, var2 - 25 - var0.channelW - 11);
         var0.nameW = Math.round(MineText.width(var0.shown, var0.size, var1));
      }
   }

   private static void plate(GuiGraphics var0, int var1, int var2, float var3) {
      int var4 = BattleHud.fade(-1274082037, var3);
      var0.fill(1, 0, var1 - 1, 1, var4);
      var0.fill(0, 1, var1, 10, var4);
      var0.fill(1, 10, var1 - 1, 11, var4);
      var0.fill(1, 0, var1 - 1, 1, var2);
      var0.fill(1, 10, var1 - 1, 11, var2);
      var0.fill(0, 1, 1, 10, var2);
      var0.fill(var1 - 1, 1, var1, 10, var2);
   }

   private static void draw(GuiGraphics var0, VoicePlates.Line var1, float var2, float var3, int var4, int var5, float var6, long var7) {
      var0.pose().pushPose();
      var0.pose().translate(var2, var3, 0.0F);

      try {
         int var9 = BattleHud.fade(var1.tone, var6);
         if (var1.key == ME) {
            plate(var0, var4, BattleHud.fade(var1.tone & 16777215 | 2013265920, var6), var6);
            var0.fill(0, 0, 2, 11, var9);
            var0.fill(2, 1, 12, 10, BattleHud.fade(var1.tone & 16777215 | 637534208, var6));
         } else {
            plate(var0, var4, BattleHud.fade(620756991, var6), var6);
         }

         var0.fill(9, 2, 10, 4, var9);
         var0.fill(5, 4, 10, 9, var9);
         int var10 = BattleHud.fade(-770765557, var6);
         var0.fill(6, 5, 9, 6, var10);
         var0.fill(6, 7, 7, 8, var10);
         var0.fill(8, 7, 9, 8, var10);

         for (int var11 = 0; var11 < 3; var11++) {
            int var12 = 2 + Math.round((0.5F + 0.5F * Mth.sin((float)var7 / (95.0F + 17.0F * var11) + var11 * 2.1F + var1.phase)) * 5.0F);
            var0.fill(13 + var11 * 3, 9 - var12, 15 + var11 * 3, 9, var9);
         }

         float var16 = snap((11.0F - MineText.caps(var1.size, var5)) / 2.0F, var5);
         MineText.draw(var0, var1.shown, 25.0F, var16, var1.size, var5, BattleHud.fade(-1, var6), true);
         if (var1.channelW > 0) {
            MineText.draw(
               var0, var1.channel, var4 - 5 - var1.channelW, var16 + MineText.caps(var1.size, var5) - MineText.caps(7.0F, var5), 7.0F, var5, var9, true
            );
         }
      } finally {
         var0.pose().popPose();
      }
   }

   private static float ease(float var0) {
      float var1 = Mth.clamp(var0, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   private static float snap(float var0, int var1) {
      return (float)Math.round(var0 * var1) / var1;
   }

   private static final class Line {
      final Object key;
      String name = "";
      String channel = "";
      String shown = "";
      int tone;
      int unit;
      int room;
      int nameW;
      int channelW;
      float size;
      boolean on;
      boolean seen;
      float up;
      final float phase;

      Line(Object var1) {
         this.key = var1;
         this.phase = (var1.hashCode() & 63) * 0.4F;
      }
   }

   private record Test(String name, int channel) {
   }
}
