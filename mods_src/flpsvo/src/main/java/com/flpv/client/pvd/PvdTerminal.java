package com.flpv.client.pvd;

import com.flpv.client.FLPVBuildMode;
import com.flpv.client.FLPVClientData;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.CockpitHud;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.data.FLPVStructures;
import com.flpv.data.PvdModel;
import com.flpv.explosives.client.MinePlantClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class PvdTerminal {
   private static final double REACH = 4.0;
   private static FLPVClientData.PlacedStructure target;
   private static int percent;
   private static String what = "";
   private static long toldAt;

   private PvdTerminal() {
   }

   static void served(int var0, String var1) {
      percent = var0;
      what = var1;
      toldAt = System.currentTimeMillis();
   }

   @SubscribeEvent
   public static void onTerminalTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         target = null;
         if (var1.player != null
            && var1.level != null
            && var1.screen == null
            && var1.player.isAlive()
            && !var1.player.isSpectator()
            && !var1.player.isPassenger()
            && !PvdPlacing.active()
            && !FLPVBuildMode.active
            && !FLPVClientData.isKnocked(var1.player.getUUID())) {
            Vec3 var2 = var1.player.getEyePosition();
            Vec3 var3 = var1.player.getViewVector(1.0F);
            double var4 = 0.8;

            for (FLPVClientData.PlacedStructure var7 : FLPVClientData.placedStructures()) {
               if (var7.structureOrdinal() == FLPVStructures.PVD_CORE.ordinal()
                  && var7.complete()
                  && !(Math.abs(var7.x() - var2.x) > 10.0)
                  && !(Math.abs(var7.z() - var2.z) > 10.0)) {
                  for (double[] var11 : PvdModel.of("core").marks("terminal")) {
                     double var12 = Math.toRadians(var7.rotation());
                     double var14 = Math.cos(var12);
                     double var16 = Math.sin(var12);
                     Vec3 var18 = new Vec3(var7.x() + var11[0] * var14 + var11[2] * var16, var7.y() + var11[1], var7.z() - var11[0] * var16 + var11[2] * var14)
                        .subtract(var2);
                     double var19 = var18.length();
                     double var21 = var19 < 0.001 ? 1.0 : var18.dot(var3) / var19;
                     if (!(var19 > 4.0) && !(var21 < var4)) {
                        var4 = var21;
                        target = var7;
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onTerminalUse(InteractionKeyMappingTriggered var0) {
      if (target != null && var0.isUseItem()) {
         var0.setCanceled(true);
         var0.setSwingHand(false);
         long var1 = target.id();
         target = null;
         AppsClient.send("pvd", 1, var2 -> var2.writeLong(var1));
      }
   }

   @SubscribeEvent
   public static void onTerminalHud(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && !var1.options.hideGui && var1.screen == null && !FLPVTab.open()) {
         GuiGraphics var2 = var0.getGuiGraphics();
         long var3 = System.currentTimeMillis() - toldAt;
         if (percent > 0 && var3 < 2500L) {
            float var12 = Math.min(1.0F, percent / 100.0F + (float)var3 / 5000.0F);
            MinePlantClient.strip(var2, what, var12, 5.0F * (1.0F - var12), 1.0F);
         } else if (target != null) {
            BattleHud.push(var2);

            try {
               String var5 = "База ПВД";
               int var6 = CockpitHud.capWidth("ПКМ") + 6 + BattleHud.smallWidth(var5);
               int var7 = BattleHud.width() / 2 - var6 / 2;
               int var8 = BattleHud.height() / 2 + 22;
               CockpitHud.keycap(var2, "ПКМ", var7, var8, 1.0F);
               BattleHud.small(var2, var5, var7 + CockpitHud.capWidth("ПКМ") + 6, var8 + 3, -1, true);
            } finally {
               BattleHud.pop(var2);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTerminalLogout(LoggingOut var0) {
      target = null;
      percent = 0;
      PvdPlacing.stop();
      PvdClient.clear();
   }
}
