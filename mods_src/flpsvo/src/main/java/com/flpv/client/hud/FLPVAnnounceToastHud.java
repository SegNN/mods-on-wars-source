package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVFrameUi;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVAnnounceToastHud {
   public static final long SHOW_MS = 7000L;
   private static final long IN_MS = 260L;
   private static final long OUT_MS = 320L;
   private static final int MAX_VISIBLE = 3;
   private static final int MAX_WAITING = 8;
   private static final float W = 236.0F;
   private static final String[] ICON_BELL = new String[]{
      "....#....", "..#####..", ".#######.", ".#######.", ".#######.", ".#######.", "#########", ".........", "...###..."
   };
   private static final List<FLPVAnnounceToastHud.Live> VISIBLE = new ArrayList<>();
   private static final List<FLPVAnnounceToastHud.Toast> WAITING = new ArrayList<>();
   public static int pushed;

   private FLPVAnnounceToastHud() {
   }

   public static synchronized void push(FLPVAnnounceToastHud.Toast var0) {
      if (var0 != null) {
         pushed++;
         if (VISIBLE.size() < 3) {
            FLPVAnnounceToastHud.Live var1 = new FLPVAnnounceToastHud.Live(var0);
            var1.start = System.currentTimeMillis();
            VISIBLE.add(var1);
         } else if (WAITING.size() < 8) {
            WAITING.add(var0);
         }
      }
   }

   public static synchronized int visibleCount() {
      return VISIBLE.size();
   }

   public static synchronized int waitingCount() {
      return WAITING.size();
   }

   public static synchronized void clear() {
      VISIBLE.clear();
      WAITING.clear();
   }

   private static synchronized List<FLPVAnnounceToastHud.Live> tick(long var0) {
      VISIBLE.removeIf(var2x -> var0 - var2x.start >= 7000L);

      while (VISIBLE.size() < 3 && !WAITING.isEmpty()) {
         FLPVAnnounceToastHud.Live var2 = new FLPVAnnounceToastHud.Live(WAITING.remove(0));
         var2.start = var0;
         VISIBLE.add(var2);
      }

      return new ArrayList<>(VISIBLE);
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen == null || var1.screen instanceof ChatScreen) {
         renderAll(var0.getGuiGraphics());
      }
   }

   @SubscribeEvent
   public static void onRenderScreen(net.minecraftforge.client.event.ScreenEvent.Render.Post var0) {
      if (var0.getScreen().getClass().getName().startsWith("com.flpv.client.kpk.")) {
         renderAll(var0.getGuiGraphics());
      }
   }

   private static void renderAll(GuiGraphics var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && !var1.options.hideGui) {
         long var2 = System.currentTimeMillis();
         List var4 = tick(var2);
         if (!var4.isEmpty()) {
            try {
               Window var5 = var1.getWindow();
               float var6 = Math.max(2.0F, (float)Math.round(var5.getHeight() / 440.0F));
               float var7 = 6.0F;

               for (FLPVAnnounceToastHud.Live var9 : (List<FLPVAnnounceToastHud.Live>)var4) {
                  float var10 = height(var9.t, var6);
                  if (var9.y < 0.0F) {
                     var9.y = var7;
                  }

                  var9.y = var9.y + (var7 - var9.y) * 0.25F;
                  draw(var0, var9, var2, var6, var9.y, var10);
                  var7 += var10 + 4.0F;
               }
            } catch (Throwable var11) {
               FLPV.LOGGER.error("Announcement banner render failed", var11);
               clear();
            }
         }
      }
   }

   private static FLPVFont textFont(float var0) {
      return FLPVFont.getCase(Math.round(7.1428F * var0));
   }

   private static List<String> lines(FLPVAnnounceToastHud.Toast var0, float var1) {
      FLPVFont var2 = textFont(var1);
      List<String> var3 = var2.wrap(var0.text().replace('\n', ' ').trim(), 220.0F * var1);
      if (var3.size() > 3) {
         var3 = new ArrayList<>(var3.subList(0, 3));
         String var4 = var3.get(2);

         while (!var4.isEmpty() && var2.getWidth(var4 + "...") > 220.0F * var1) {
            var4 = var4.substring(0, var4.length() - 1);
         }

         var3.set(2, var4 + "...");
      }

      return var3;
   }

   private static float height(FLPVAnnounceToastHud.Toast var0, float var1) {
      return 31.0F + lines(var0, var1).size() * 9.0F + 7.0F;
   }

   private static void draw(GuiGraphics var0, FLPVAnnounceToastHud.Live var1, long var2, float var4, float var5, float var6) {
      FLPVAnnounceToastHud.Toast var7 = var1.t;
      long var8 = var2 - var1.start;
      float var10 = Mth.clamp((float)var8 / 260.0F, 0.0F, 1.0F);
      float var11 = Mth.clamp((float)(7000L - var8) / 320.0F, 0.0F, 1.0F);
      float var12 = 1.0F - (1.0F - var10) * (1.0F - var10) * (1.0F - var10);
      float var13 = var11 * var11;
      float var14 = 1.0F - var12 + (1.0F - var13);
      float var15 = Math.min(var10 * 1.5F, var11);
      if (!(var15 <= 0.01F)) {
         int var16 = Math.round((6.0F - var14 * 246.0F) * var4);
         int var17 = Math.round(var5 * var4);
         FLPVPixelCanvas var18 = FLPVPixelCanvas.anchored(var0, var16, var17, Math.round(236.0F), Math.round(var6), var4);
         var18.alpha = Mth.clamp(var15, 0.0F, 1.0F);
         var18.begin();
         FLPVFrameUi.raise(var18);

         try {
            int var19 = var7.side() == FLPVTeam.RED.id() ? -1096636 : (var7.side() == FLPVTeam.BLUE.id() ? -12743681 : -4280424);
            FLPVMilUi.plate(var18, 0.0F, 0.0F, 236.0F, var6, 2, FLPVMilUi.TONE_PANEL);
            FLPVMilUi.plate(var18, 0.0F, 0.0F, 236.0F, 15.0F, 2, FLPVMilUi.toneOf(-1687492));
            float var20 = var8 < 1200L ? (float)Math.sin(var8 / 45.0) * (1.0F - (float)var8 / 1200.0F) * 1.2F : 0.0F;
            FLPVMilUi.icon(var18, ICON_BELL, 6.0F + Math.round(var20), 3.0F, -1);
            var18.text("ВАЖНОЕ ОПОВЕЩЕНИЕ", 19.0F, 0.0F, 15.0F, 6.0F, -1);
            String var21 = var7.where() == null ? "" : var7.where().toUpperCase(Locale.ROOT);
            if (!var21.isEmpty()) {
               var18.text(var21, 0.0F, 0.0F, 230.0F, 15.0F, FLPVPixelCanvas.Align.RIGHT, 5.0F, -10544);
            }

            float var22 = 18.0F;
            float var23 = 7.0F;
            if (var7.rank() >= 0) {
               var18.texture(FLPVPlayerCardHud.insignia(var7.rank()), 6.0F, var22, 11.0F, 11.0F, -1, false);
               var23 = 20.0F;
            } else {
               var18.rect(6.0F, var22 + 1.0F, 2.0F, 9.0F, var19);
               var23 = 11.0F;
            }

            FLPVFont var24 = textFont(var4);
            String var25 = var7.sender() != null && !var7.sender().isEmpty() ? var7.sender() : "?";
            int var26 = Mth.clamp(Math.round(var18.alpha * 255.0F), 0, 255);
            float var27 = var18.originX + var23 * var4;
            float var28 = var18.originY + (var22 + 3.0F) * var4 - var24.getTopBearing();
            var24.draw(var18.pose(), var25, var27 + 1.0F, var28 + 1.0F, Math.round(var26 * 0.6F) << 24, true);
            var24.draw(var18.pose(), var25, var27, var28, var26 << 24 | FLPVMilUi.kpkAccent(var19) & 16777215, true);
            float var29 = var23 + var24.getWidth(var25) / var4 + 5.0F;
            StringBuilder var30 = new StringBuilder();
            if (var7.rank() >= 0) {
               var30.append(FLPVRanks.Rank.byLevel(var7.rank()).getDisplayName().toUpperCase(Locale.ROOT));
            }

            FLPVRanks.Subdivision var31 = FLPVRanks.Subdivision.byId(var7.unit());
            if (var31 != FLPVRanks.Subdivision.NONE) {
               if (var30.length() > 0) {
                  var30.append(" · ");
               }

               var30.append(var7.commander() ? "КМД." + var31.getTag() : var31.getTag());
            }

            if (var30.length() > 0 && var29 < 216.0F) {
               String var32 = var30.toString();
               FLPVFont var33 = var18.font(5.0F);

               while (var32.length() > 1 && var29 + var33.getWidth(var32) / var4 > 230.0F) {
                  var32 = var32.substring(0, var32.length() - 1);
               }

               var18.text(var32, var29, var22, 11.0F, 5.0F, var7.commander() ? -2307672 : -7634833);
            }

            var18.hLine(6.0F, var22 + 13.0F, 224.0F, -14146272);
            float var42 = var22 + 16.0F;
            FLPVFont var43 = textFont(var4);

            for (String var35 : lines(var7, var4)) {
               float var36 = var18.originX + 8.0F * var4;
               float var37 = var18.originY + var42 * var4 + (9.0F * var4 - var43.getCapHeight()) / 2.0F - var43.getTopBearing();
               var43.draw(var18.pose(), var35, var36, var37, var26 << 24 | 13682359, true);
               var42 += 9.0F;
            }

            float var44 = Mth.clamp(1.0F - (float)var8 / 7000.0F, 0.0F, 1.0F);
            var18.rect(2.0F, var6 - 3.0F, 232.0F * var44, 1.0F, FLPVPixelCanvas.withAlpha(-1687492, 0.9F));
         } finally {
            var18.end();
         }
      }
   }

   private static final class Live {
      final FLPVAnnounceToastHud.Toast t;
      long start;
      float y = -1.0F;

      Live(FLPVAnnounceToastHud.Toast var1) {
         this.t = var1;
      }
   }

   public record Toast(String where, String sender, int rank, int unit, boolean commander, int side, String text) {
   }
}
