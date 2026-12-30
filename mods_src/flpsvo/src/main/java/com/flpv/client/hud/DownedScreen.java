package com.flpv.client.hud;

import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.ui.MineText;
import com.mojang.blaze3d.systems.RenderSystem;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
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
public final class DownedScreen {
   public static final int HOLD = 200;
   private static final int BLOOD = -2082256;
   private static final int DARK = -1879048192;
   private static int held;
   private static float fade;

   private DownedScreen() {
   }

   public static boolean down() {
      return ClientDownedState.localDownedEntityId() >= 0;
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         boolean var2 = var1.player != null && ClientDownedState.localDownedEntityId() >= 0;
         fade = var2 ? Math.min(1.0F, fade + 0.08F) : 0.0F;
         held = var2 && var1.screen == null && var1.options.keyAttack.isDown() && !FLPVKpzClient.isCuffed(var1.player.getUUID())
            ? Math.min(200, held + 1)
            : 0;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (!(fade <= 0.0F) && var1.player != null && !var1.options.hideGui) {
         Entry var2 = ClientDownedState.get(ClientDownedState.localDownedEntityId());
         if (var2 != null) {
            float var3 = (1.0F - ClientDownedState.localDownedProgress()) * var2.durationTicks();
            int var4 = Math.max(0, (int)Math.ceil(var3 / 20.0F));
            boolean var5 = ClientDownedState.reviveProgress() > 0.001F;
            boolean var6 = FLPVKpzClient.isCuffed(var1.player.getUUID());
            GuiGraphics var7 = var0.getGuiGraphics();
            BattleHud.push(var7);
            var7.pose().translate(0.0F, 0.0F, 400.0F);
            RenderSystem.disableDepthTest();

            try {
               int var8 = BattleHud.width() / 2;
               int var9 = BattleHud.height() / 2 - 92;
               short var10 = 210;
               float var11 = var4 > 10 ? 0.0F : 0.5F + 0.5F * (float)Math.sin(System.currentTimeMillis() * 0.01);
               middle(var7, "ВЫ СМЕРТЕЛЬНО РАНЕНЫ", var8, var9, 20.0F, -2082256);
               middle(var7, var4 + " с", var8, var9 + 25, 40.0F, mix(-1, -2082256, var11));
               middle(var7, var2.timerPaused() ? "кровь остановлена" : "до истечения крови", var8, var9 + 61, 10.0F, -1);
               int var12 = var9 + 76;
               var7.fill(var8 - var10 / 2 - 1, var12 - 1, var8 + var10 / 2 + 1, var12 + 5, alpha(-1879048192));
               var7.fill(
                  var8 - var10 / 2,
                  var12,
                  var8 - var10 / 2 + Math.round(var10 * Math.min(1.0F, var3 / Math.max(1.0F, (float)var2.durationTicks()))),
                  var12 + 4,
                  alpha(-2082256)
               );
               int var13 = BattleHud.height() / 2 + (var5 ? 76 : 0);
               if (var6) {
                  middle(var7, "Вы в наручниках: добить себя нельзя", var8, var13, 10.0F, -1);
               } else {
                  float var14 = held <= 0 ? 0.0F : Math.min(1.0F, (held + var0.getPartialTick()) / 200.0F);
                  middle(
                     var7,
                     held <= 0 ? "Держите ЛКМ 10 с, чтобы умереть" : "Не отпускайте: " + Math.max(1, (int)Math.ceil((200 - held) / 20.0F)) + " с",
                     var8,
                     var13,
                     10.0F,
                     -1
                  );
                  if (held > 0) {
                     var7.fill(var8 - 61, var13 + 12, var8 + 61, var13 + 17, alpha(-1879048192));
                     var7.fill(var8 - 60, var13 + 13, var8 - 60 + Math.round(120.0F * var14), var13 + 16, alpha(-1));
                  }
               }
            } finally {
               RenderSystem.enableDepthTest();
               BattleHud.pop(var7);
            }
         }
      }
   }

   private static void middle(GuiGraphics var0, String var1, int var2, float var3, float var4, int var5) {
      float var6 = BattleHud.unit();
      MineText.draw(var0, var1, var2 - MineText.width(var1, var4, var6) / 2.0F, var3, var4, var6, alpha(var5), true);
   }

   private static int alpha(int var0) {
      return BattleHud.fade(var0, fade);
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = -16777216;

      for (byte var4 = 0; var4 <= 16; var4 += 8) {
         var3 |= Math.round((var0 >> var4 & 0xFF) + ((var1 >> var4 & 0xFF) - (var0 >> var4 & 0xFF)) * var2) << var4;
      }

      return var3;
   }
}
