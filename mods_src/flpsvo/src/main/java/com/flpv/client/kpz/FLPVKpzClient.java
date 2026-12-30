package com.flpv.client.kpz;

import com.flpv.FLPV;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.kpz.FLPVCuffHands;
import com.flpv.kpz.FLPVEscortFollow;
import com.mojang.blaze3d.platform.Window;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVKpzClient {
   private static final Set<UUID> CUFFED = ConcurrentHashMap.newKeySet();
   private static volatile boolean jailed;
   private static volatile int left;
   private static volatile int total;
   private static volatile String reason = "";
   private static volatile String by = "";
   private static volatile String side = "";
   private static double secondsLeft;
   private static long lastTick;
   private static long noticeAt;
   private static volatile String noticeTitle = "";
   private static volatile int noticeMinutes;
   private static volatile String noticeReason = "";
   private static volatile String noticeBy = "";
   private static int beat;
   private static boolean wasActive = true;
   private static volatile int escortOfficer = -1;
   private static final Set<UUID> PRISONERS = ConcurrentHashMap.newKeySet();
   private static int ladderAt = -1000;

   private FLPVKpzClient() {
   }

   public static boolean isPrisoner(UUID var0) {
      return var0 != null && PRISONERS.contains(var0);
   }

   public static boolean isCuffed(UUID var0) {
      return CUFFED.contains(var0);
   }

   public static boolean jailed() {
      return jailed;
   }

   public static int secondsLeft() {
      return (int)Math.max(0.0, Math.ceil(secondsLeft));
   }

   public static String reason() {
      return reason;
   }

   public static boolean active() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.isWindowActive() && !(var0.screen instanceof PauseScreen) && !var0.isPaused();
   }

   public static void clear() {
      CUFFED.clear();
      jailed = false;
      noticeAt = 0L;
      escortOfficer = -1;
   }

   public static boolean selfCuffed() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player != null && CUFFED.contains(var0.player.getUUID());
   }

   public static int escortOfficer() {
      return escortOfficer;
   }

   public static void setEscortForTests(int var0) {
      escortOfficer = var0;
   }

   public static void showNoticeForTests(String var0, int var1, String var2, String var3) {
      noticeTitle = var0;
      noticeMinutes = var1;
      noticeReason = var2;
      noticeBy = var3;
      noticeAt = System.currentTimeMillis();
   }

   public static void setCuffedForTests(UUID var0, boolean var1) {
      if (var1) {
         CUFFED.add(var0);
      } else {
         CUFFED.remove(var0);
      }
   }

   public static void setForTests(boolean var0, int var1, String var2) {
      jailed = var0;
      left = var1;
      total = Math.max(var1, 1);
      secondsLeft = var1;
      reason = var2;
      by = "тест";
      side = "";
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            int var5 = Math.min(var1.readVarInt(), 2000);
            CUFFED.clear();

            for (int var7 = 0; var7 < var5; var7++) {
               CUFFED.add(var1.readUUID());
            }

            Minecraft var8 = Minecraft.getInstance();
            if (selfCuffed() && var8.screen instanceof TabletScreen) {
               var8.setScreen(null);
            }

            if (!selfCuffed()) {
               escortOfficer = -1;
            }
            break;
         case 2:
            boolean var4 = var1.readBoolean();
            if (var4) {
               left = var1.readInt();
               total = var1.readInt();
               reason = var1.readUtf(100);
               by = var1.readUtf(32);
               side = var1.readUtf(40);
               if (jailed && !(Math.abs(secondsLeft - left) > 4.0)) {
                  secondsLeft = Math.min(secondsLeft, (double)left);
               } else {
                  secondsLeft = left;
               }

               if (!jailed) {
                  jailed = true;
                  lastTick = System.currentTimeMillis();
                  Minecraft var6 = Minecraft.getInstance();
                  if (var6.screen instanceof TabletScreen) {
                     var6.setScreen(null);
                  }
               }
            } else {
               jailed = false;
               left = 0;
               secondsLeft = 0.0;
            }
            break;
         case 3:
            noticeTitle = var1.readUtf(60);
            noticeMinutes = var1.readInt();
            noticeReason = var1.readUtf(100);
            noticeBy = var1.readUtf(32);
            noticeAt = System.currentTimeMillis();
            break;
         case 4:
            escortOfficer = var1.readVarInt();
            break;
         case 5:
            int var2 = Math.min(var1.readVarInt(), 2000);
            PRISONERS.clear();

            for (int var3 = 0; var3 < var2; var3++) {
               PRISONERS.add(var1.readUUID());
            }
            break;
         case 6:
            FLPVExecutionClient.receive(var1);
            break;
         case 7:
            CuffDownedClient.receive(var1);
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (jailed && var1.player != null) {
            long var2 = System.currentTimeMillis();
            boolean var4 = active();
            if (var4 && var2 > lastTick) {
               secondsLeft = Math.max(0.0, secondsLeft - (var2 - lastTick) / 1000.0);
            }

            lastTick = var2;
            wasActive = var4;
            if (var4 && ++beat % 20 == 0) {
               AppsClient.send("kpz", 1);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onCuffedTick(ClientTickEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && CUFFED.contains(var1.player.getUUID())) {
         Inventory var2 = var1.player.getInventory();
         if (FLPVCuffHands.isGun(var2.getSelected())) {
            int var3 = -1;

            for (int var4 = 0; var4 < 9 && var3 < 0; var4++) {
               if (((ItemStack)var2.items.get(var4)).isEmpty()) {
                  var3 = var4;
               }
            }

            for (int var5 = 0; var5 < 9 && var3 < 0; var5++) {
               if (!FLPVCuffHands.isGun((ItemStack)var2.items.get(var5))) {
                  var3 = var5;
               }
            }

            if (var3 >= 0) {
               var2.selected = var3;
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onCuffedInput(MovementInputUpdateEvent var0) {
      Player var1 = var0.getEntity();
      if (!jailed && CUFFED.contains(var1.getUUID()) && !var1.isSpectator() && !var1.getAbilities().flying) {
         if (var1.onClimbable()) {
            ladderAt = var1.tickCount;
         }

         if (var1.tickCount < ladderAt || var1.tickCount - ladderAt > 12) {
            Input var2 = var0.getInput();
            var2.up = var2.down = var2.left = var2.right = false;
            var2.forwardImpulse = 0.0F;
            var2.leftImpulse = 0.0F;
            if (!var1.isInWater()) {
               var2.jumping = false;
            }

            var1.setSprinting(false);
         }
      }
   }

   @SubscribeEvent
   public static void onScroll(MouseScrollingEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen == null && var1.player != null && CUFFED.contains(var1.player.getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      clear();
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.START && var0.player.level().isClientSide) {
         Minecraft var1 = Minecraft.getInstance();
         if (var0.player == var1.player && escortOfficer >= 0 && var1.level != null) {
            LocalPlayer var2 = var1.player;
            if (!CUFFED.contains(var2.getUUID()) || jailed) {
               escortOfficer = -1;
            } else if (!var2.isPassenger() && !var2.onClimbable() && var2.isAlive()) {
               if (var1.level.getEntity(escortOfficer) instanceof Player var3) {
                  double[] var9 = FLPVEscortFollow.step(
                     var2.getX(), var2.getZ(), var3.getX(), var3.getZ(), var3.getX() - var3.xo, var3.getZ() - var3.zo
                  );
                  Vec3 var5 = var2.getDeltaMovement();
                  boolean var6 = var9[0] != 0.0 || var9[1] != 0.0;
                  double var7 = var5.y;
                  if (var6 && var2.onGround() && var2.horizontalCollision) {
                     var7 = 0.42;
                  }

                  var2.setDeltaMovement(var9[0], var7, var9[1]);
               }
            }
         }
      }
   }

   private static void shadow(
      FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, FLPVPixelCanvas.Align var6, float var7, int var8
   ) {
      float var9 = var0.alpha;
      var0.alpha = var9 * 0.85F;
      var0.text(var1, var2 + 0.9F, var3 + 0.9F, var4, var5, var6, var7, -16777216);
      var0.alpha = var9;
      var0.text(var1, var2, var3, var4, var5, var6, var7, var8);
   }

   private static String clock(int var0) {
      int var1 = var0 / 3600;
      int var2 = var0 % 3600 / 60;
      int var3 = var0 % 60;
      return var1 > 0 ? String.format("%d:%02d:%02d", var1, var2, var3) : String.format("%02d:%02d", var2, var3);
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && !var1.options.hideGui) {
         boolean var2 = noticeAt != 0L && System.currentTimeMillis() - noticeAt < 7000L;
         if (jailed || var2) {
            try {
               draw(var0, var1, var2);
            } catch (Throwable var4) {
               FLPV.LOGGER.error("KPZ HUD failed", var4);
               noticeAt = 0L;
            }
         }
      }
   }

   private static void draw(Post var0, Minecraft var1, boolean var2) {
      Window var3 = var1.getWindow();
      float var4 = Math.max(2.0F, (float)Math.round(var3.getHeight() / 440.0F));
      int var5 = Math.max(1, Math.round(var3.getWidth() / var4));
      int var6 = Math.max(1, Math.round(var3.getHeight() / var4));
      FLPVPixelCanvas var7 = FLPVPixelCanvas.anchored(var0.getGuiGraphics(), 0, 0, var5, var6, var4);
      var7.begin();

      try {
         if (jailed) {
            String var8 = clock(secondsLeft());
            float var9 = 8.0F;
            float var10 = Math.max(70.0F, var6 * 0.3F);
            shadow(var7, "КПЗ", var9, var10, 208.0F, 13.0F, FLPVPixelCanvas.Align.LEFT, 10.0F, -42419);
            shadow(var7, var8, var9, var10 + 13.0F, 208.0F, 34.0F, FLPVPixelCanvas.Align.LEFT, 30.0F, -1);
            if (!wasActive) {
               shadow(var7, "ПАУЗА - ВРЕМЯ НЕ ИДЁТ", var9, var10 + 49.0F, 208.0F, 13.0F, FLPVPixelCanvas.Align.LEFT, 9.0F, -11029505);
            } else {
               shadow(var7, "ДО ВЫХОДА", var9, var10 + 49.0F, 208.0F, 13.0F, FLPVPixelCanvas.Align.LEFT, 9.0F, -2305342);
            }
         }

         if (var2) {
            float var16 = Math.min(1.0F, (float)(7000L - (System.currentTimeMillis() - noticeAt)) / 1000.0F);
            var7.alpha = var16;
            float var17 = var5 - 20;
            float var18 = 10.0F;
            float var11 = var6 * 0.15F;
            boolean var12 = noticeMinutes <= 0 && noticeBy.isEmpty();
            shadow(var7, noticeTitle, var18, var11, var17, 30.0F, FLPVPixelCanvas.Align.CENTER, 22.0F, var12 ? -10885750 : -42419);
            if (var12) {
               shadow(var7, noticeReason, var18, var11 + 36.0F, var17, 18.0F, FLPVPixelCanvas.Align.CENTER, 12.0F, -1);
            } else {
               shadow(var7, "СРОК: " + noticeMinutes + " МИН.", var18, var11 + 36.0F, var17, 20.0F, FLPVPixelCanvas.Align.CENTER, 14.0F, -1);
               shadow(var7, "ПРИЧИНА: " + noticeReason, var18, var11 + 60.0F, var17, 18.0F, FLPVPixelCanvas.Align.CENTER, 12.0F, -1);
               shadow(var7, "ОФИЦЕР: " + noticeBy, var18, var11 + 82.0F, var17, 16.0F, FLPVPixelCanvas.Align.CENTER, 10.5F, -2305342);
            }
         }
      } finally {
         var7.end();
      }
   }
}
