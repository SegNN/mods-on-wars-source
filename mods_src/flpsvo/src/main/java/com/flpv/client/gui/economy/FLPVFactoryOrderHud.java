package com.flpv.client.gui.economy;

import com.flpv.FLPV;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.kpk.WorldMarks;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.network.FLPVFactoryOrdersSyncS2CPacket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVFactoryOrderHud {
   public static final double OWN = 18.0;
   public static final double MELT = 4.0;
   private static final double OTHER = 11.0;
   private static final float COME_MS = 260.0F;
   private static final float GO_MS = 320.0F;
   private static final int AMBER = -670639;
   private static final int GREEN = -8468384;
   private static final Map<Integer, FLPVFactoryOrderHud.Plate> PLATES = new HashMap<>();

   private FLPVFactoryOrderHud() {
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      FLPVEconomyClient.clearOrders();
      PLATES.clear();
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      List var1 = FLPVEconomyClient.orders();
      if (!var1.isEmpty() || !PLATES.isEmpty()) {
         Minecraft var2 = Minecraft.getInstance();
         if (var2.player != null && var2.level != null) {
            long var3 = System.currentTimeMillis();

            for (int var5 = 0; var5 < var1.size(); var5++) {
               FLPVFactoryOrdersSyncS2CPacket.View var6 = (FLPVFactoryOrdersSyncS2CPacket.View)var1.get(var5);
               if (var6.kind() < 2) {
                  FLPVFactoryOrderHud.Plate var7 = PLATES.computeIfAbsent(var6.id(), var0x -> new FLPVFactoryOrderHud.Plate());
                  if (var7.v == null) {
                     var7.from = var3;
                  }

                  var7.v = var6;
                  var7.seen = var3;
               }
            }

            Iterator var9 = PLATES.values().iterator();

            while (var9.hasNext()) {
               if ((float)(var3 - ((FLPVFactoryOrderHud.Plate)var9.next()).seen) > 320.0F) {
                  var9.remove();
               }
            }

            if (!PLATES.isEmpty() && !WorldMarks.hidden(var2)) {
               try {
                  draw(var0.getGuiGraphics(), var2, var3, var0.getPartialTick());
               } catch (Throwable var8) {
                  FLPV.LOGGER.error("The plates of the orders failed", var8);
                  PLATES.clear();
               }
            }
         }
      }
   }

   private static void draw(GuiGraphics var0, Minecraft var1, long var2, float var4) {
      Vec3 var5 = var1.player.getPosition(var4);
      ArrayList var6 = new ArrayList(PLATES.size());

      for (FLPVFactoryOrderHud.Plate var8 : PLATES.values()) {
         var8.away = Math.sqrt(var5.distanceToSqr(var8.v.x(), var8.v.y(), var8.v.z()));
         if (var8.away < (FLPVEconomyClient.mine(var8.v) ? 18.0 : 11.0)) {
            var6.add(var8);
         }
      }

      if (!var6.isEmpty()) {
         ((List<FLPVFactoryOrderHud.Plate>)var6).sort(Comparator.comparingDouble(var0x -> FLPVEconomyClient.mine(var0x.v) ? 100.0 - var0x.away : -var0x.away));
         BattleHud.push(var0);

         try {
            for (FLPVFactoryOrderHud.Plate var13 : (List<FLPVFactoryOrderHud.Plate>)var6) {
               plate(var0, var13, var2);
            }
         } finally {
            BattleHud.pop(var0);
         }
      }
   }

   private static void plate(GuiGraphics var0, FLPVFactoryOrderHud.Plate var1, long var2) {
      FLPVFactoryOrdersSyncS2CPacket.View var4 = var1.v;
      boolean var5 = FLPVEconomyClient.mine(var4);
      boolean var6 = var2 - var1.seen > 0L;
      int var7 = BattleHud.width();
      int var8 = BattleHud.height();
      Vec3 var9 = FLPVWorldProjection.project(new Vec3(var4.x(), var4.y() + (var4.kind() == 0 ? 2.2 : 1.35), var4.z()), var7, var8);
      if (var9 != null && !(var9.x < -60.0) && !(var9.x > var7 + 60) && !(var9.y < -20.0) && !(var9.y > var8 + 60)) {
         float var10 = Mth.clamp((float)(var2 - var1.from) / 260.0F, 0.0F, 1.0F);
         float var11 = var6 ? 1.0F - (float)(var2 - var1.seen) / 320.0F : 1.0F;
         float var12 = var10 * var11 * (float)Math.min(1.0, ((var5 ? 18.0 : 11.0) - var1.away) / 4.0);
         if (!(var12 <= 0.02F)) {
            long var13 = FLPVEconomyClient.remainingMs(var4);
            boolean var15 = var13 <= 0L || var6;
            String var16 = var4.note() == null ? "" : var4.note();
            boolean var17 = var15 && !var6 && !var16.isEmpty();
            int var18 = var17 ? -670639 : (var15 ? -8468384 : (var5 ? -670639 : -2307672));
            String var19 = var15 ? "Готово" : (var5 ? "Собирается " : "") + FLPVEconomyClient.clock(var13);
            String var20 = var17 ? BattleHud.sentence(var16) : (var5 ? cut(BattleHud.sentence(var4.title())) : "Заказ " + var4.owner());
            float var21 = !var15 && var4.totalMs() > 0 ? Mth.clamp(1.0F - (float)var13 / var4.totalMs(), 0.0F, 1.0F) : 1.0F;
            float var22 = Mth.clamp((float)(var2 - var1.drawn) / 1000.0F, 0.0F, 0.1F);
            var1.line = var1.line < 0.0F ? var21 : var1.line + (var21 - var1.line) * (1.0F - (float)Math.exp(-9.0F * var22));
            var1.drawn = var2;
            int var23 = var5 ? BattleHud.width(var19) : BattleHud.smallWidth(var19);
            int var24 = 24 + Math.max(var23, BattleHud.smallWidth(var20)) + 8;
            int var25 = var5 ? 29 : 24;
            int var26 = Math.round((float)var9.x) - var24 / 2;
            int var27 = Math.round((float)var9.y - var25 - 6.0F - (1.0F - var10) * (1.0F - var10) * 12.0F + (1.0F - var11) * -6.0F);
            BattleHud.plate(var0, var26, var27, var24, var25, BattleHud.fade(var5 ? var18 : -385875969, var12), BattleHud.fade(620756991, var12), var12);
            var0.fill(var26 + var24 / 2, var27 + var25, var26 + var24 / 2 + 1, var27 + var25 + 5, BattleHud.fade(var18, var12 * 0.8F));
            WorldMarks.sign(
               var0, var4.kind() == 0, var4.title(), var26 + 13, var27 + (var5 ? 12.5F : 10.5F), BattleHud.fade(!var5 && !var15 ? -1 : var18, var12)
            );
            if (var5) {
               BattleHud.text(var0, var19, var26 + 24, var27 + 6, BattleHud.fade(var15 ? var18 : -1, var12), true);
            } else {
               BattleHud.small(var0, var19, var26 + 24, var27 + 5, BattleHud.fade(var15 ? var18 : -1, var12), true);
            }

            BattleHud.small(var0, var20, var26 + 24, var27 + (var5 ? 17 : 13), BattleHud.fade(var17 ? -670639 : -3094857, var12), true);
            int var28 = var27 + var25 - 4;
            int var29 = var24 - 12;
            var0.fill(var26 + 6, var28, var26 + 6 + var29, var28 + 1, BattleHud.fade(956301311, var12));
            float var30 = BattleHud.unit();
            var0.pose().pushPose();
            var0.pose().scale(1.0F / var30, 1.0F, 1.0F);
            var0.fill(Math.round((var26 + 6) * var30), var28, Math.round((var26 + 6 + var29 * var1.line) * var30), var28 + 1, BattleHud.fade(var18, var12));
            var0.pose().popPose();
         }
      }
   }

   private static String cut(String var0) {
      return var0.length() > 30 ? var0.substring(0, 29).trim() + ".." : var0;
   }

   private static final class Plate {
      FLPVFactoryOrdersSyncS2CPacket.View v;
      long from;
      long seen;
      long drawn;
      float line = -1.0F;
      double away;
   }
}
