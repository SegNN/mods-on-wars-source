package com.flpv.client.hud;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVUi;
import com.flpv.client.ui.MineText;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVChatBubbles {
   static final double RANGE = 32.0;
   private static final long TYPING_MS = 20000L;
   private static final int LINE = 118;
   private static final int MAX_LINES = 3;
   private static final Map<Integer, FLPVChatBubbles.Bubble> TYPING = new ConcurrentHashMap<>();
   private static final Map<Integer, FLPVChatBubbles.Bubble> SAID = new ConcurrentHashMap<>();
   private static boolean sentTyping;
   private static long sentAt;

   private FLPVChatBubbles() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      int var2 = var1.readVarInt();
      if (var0 == 1) {
         if (var1.readBoolean()) {
            typing(var2);
         } else {
            TYPING.remove(var2);
         }
      } else if (var0 == 2) {
         String var3 = var1.readUtf(96);
         say(var2, var3, Math.min(10000L, 4500L + var3.length() * 120L));
      }
   }

   private static void typing(int var0) {
      long var1 = System.currentTimeMillis();
      FLPVChatBubbles.Bubble var3 = TYPING.get(var0);
      TYPING.put(var0, new FLPVChatBubbles.Bubble("", var3 == null ? var1 : var3.at, var1 + 20000L));
   }

   private static void say(int var0, String var1, long var2) {
      long var4 = System.currentTimeMillis();
      TYPING.remove(var0);
      if (!var1.isBlank()) {
         SAID.put(var0, new FLPVChatBubbles.Bubble(var1, var4, var4 + var2));
      }
   }

   static FLPVChatBubbles.Bubble of(int var0, long var1) {
      if (TYPING.isEmpty() && SAID.isEmpty()) {
         return null;
      } else {
         FLPVChatBubbles.Bubble var3 = TYPING.get(var0);
         if (var3 != null && var1 < var3.until) {
            return var3;
         } else {
            if (var3 != null) {
               TYPING.remove(var0);
            }

            var3 = SAID.get(var0);
            if (var3 != null && var1 >= var3.until) {
               SAID.remove(var0);
               return null;
            } else {
               return var3;
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.getConnection() != null) {
            boolean var2 = var1.screen instanceof ChatScreen;
            long var3 = System.currentTimeMillis();
            if (var2 != sentTyping || var2 && var3 - sentAt > 8000L) {
               sentTyping = var2;
               sentAt = var3;
               AppsClient.send("bub", 1, var1x -> var1x.writeBoolean(var2));
            }
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      TYPING.clear();
      SAID.clear();
      sentTyping = false;
   }

   static void draw(GuiGraphics var0, FLPVChatBubbles.Bubble var1, float var2, float var3, float var4, long var5) {
      var4 *= Mth.clamp((float)(var5 - var1.at) / 140.0F, 0.0F, 1.0F) * Mth.clamp((float)(var1.until - var5) / 700.0F, 0.0F, 1.0F);
      if (!(var4 <= 0.03F)) {
         int var7 = BattleHud.unit();
         float var8 = HeadMarks.size(var7);
         float var9 = MineText.caps(var8, var7) + 3.0F;
         if (!var1.typing() && var1.unit != var7) {
            cut(var1, var8, var7);
         }

         int var10 = var1.typing() ? 1 : var1.lines.size();
         int var11 = var1.typing() ? 19 : Mth.ceil(var1.wide) + 10;
         int var12 = var1.typing() ? 9 : Math.round(var10 * var9) + 5;
         int var13 = Math.round(var2) - var11 / 2;
         int var14 = Math.round(var3) - var12 - 3;
         int var15 = BattleHud.fade(-1274082037, var4);
         FLPVUi.drawRoundedRect(var0, var13, var14, var11, var12, var15);
         FLPVUi.drawRoundedOutline(var0, var13, var14, var11, var12, BattleHud.fade(620756991, var4));
         int var16 = var13 + var11 / 2;
         var0.fill(var16 - 2, var14 + var12, var16 + 3, var14 + var12 + 1, var15);
         var0.fill(var16 - 1, var14 + var12 + 1, var16 + 2, var14 + var12 + 2, var15);
         var0.fill(var16, var14 + var12 + 2, var16 + 1, var14 + var12 + 3, var15);
         if (var1.typing()) {
            int var20 = (int)(var5 / 260L % 3L);

            for (int var21 = 0; var21 < 3; var21++) {
               var0.fill(
                  var13 + 4 + var21 * 4, var14 + 3, var13 + 7 + var21 * 4, var14 + 6, BattleHud.fade(-2307672, var4 * (var21 == var20 ? 1.0F : 0.4F))
               );
            }
         } else {
            for (int var17 = 0; var17 < var10; var17++) {
               String var18 = var1.lines.get(var17);
               MineText.draw(
                  var0, var18, var13 + (var11 - MineText.width(var18, var8, var7)) / 2.0F, var14 + 4 + var17 * var9, var8, var7, BattleHud.fade(-1, var4), true
               );
            }
         }
      }
   }

   private static void cut(FLPVChatBubbles.Bubble var0, float var1, int var2) {
      ArrayList var3 = new ArrayList();
      String var4 = "";

      for (String var8 : var0.text.split(" ")) {
         if (!var4.isEmpty() && MineText.width(var4 + " " + var8, var1, var2) > 118.0F) {
            var3.add(var4);
            var4 = "";
         }

         while (var8.length() > 1 && MineText.width(var8, var1, var2) > 118.0F) {
            int var9 = var8.length();

            while (var9 > 1 && MineText.width(var8.substring(0, var9), var1, var2) > 118.0F) {
               var9--;
            }

            var3.add(var8.substring(0, var9));
            var8 = var8.substring(var9);
         }

         var4 = var4.isEmpty() ? var8 : var4 + " " + var8;
      }

      if (!var4.isEmpty()) {
         var3.add(var4);
      }

      if (var3.size() > 3) {
         var3 = new ArrayList(var3.subList(0, 3));
         var3.set(2, MineText.fit((String)var3.get(2) + " " + var0.text, var1, var2, 118.0F));
      }

      var0.lines = var3;
      var0.wide = 0.0F;

      for (String var11 : (List<String>)var3) {
         var0.wide = Math.max(var0.wide, MineText.width(var11, var1, var2));
      }

      var0.unit = var2;
   }

   public static void showForTests(Entity var0, String var1, boolean var2) {
      if (var2) {
         typing(var0.getId());
      } else {
         say(var0.getId(), var1, 30000L);
      }
   }

   static final class Bubble {
      private final String text;
      private final long at;
      private final long until;
      private List<String> lines = List.of();
      private int unit;
      private float wide;

      private Bubble(String var1, long var2, long var4) {
         this.text = var1;
         this.at = var2;
         this.until = var4;
      }

      boolean typing() {
         return this.text.isEmpty();
      }
   }
}
