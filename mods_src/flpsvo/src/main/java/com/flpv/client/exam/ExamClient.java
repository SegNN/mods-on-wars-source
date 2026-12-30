package com.flpv.client.exam;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.exam.FLPVExamConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ExamClient {
   public static final String APP = "exam";
   public static final int KIND_WEAPON = 1;
   public static final int KIND_DRIVE = 2;
   public static final int KIND_AIR = 3;
   public static final int KIND_OBSTACLE = 4;
   static volatile boolean active;
   static volatile int kind;
   static volatile String task = "";
   static volatile String label1 = "";
   static volatile String label2 = "";
   static volatile int p1;
   static volatile int n1;
   static volatile int p2;
   static volatile int n2;
   static volatile int secondsLeft;
   static volatile int warn = -1;
   static volatile int distNext = -1;
   static volatile long stateAt;
   static volatile long startedAt;
   static volatile int phase = 1;
   static volatile int limit;
   static volatile int landMask = -1;
   static volatile int landSeconds = 2;
   static volatile int outs;
   static volatile int flips;
   static volatile float landSpeed = 1.5F;
   static volatile boolean flipped;
   static volatile boolean endPassed;
   static volatile String endText = "";
   static volatile long endAt;
   static volatile int endKind;
   static volatile int endDone;
   static volatile int endTotal;
   static volatile int endSpent;
   static volatile int endLimit;
   static volatile int endPause;
   static volatile int endMoney = -1;
   static volatile int endOuts;
   static volatile int endFlips;
   static final long END_MS = 9000L;

   private ExamClient() {
   }

   public static String sideCaption(int var0) {
      FLPVTeam var1 = FLPVTeam.byId(var0);
      return FLPVExamConfig.sideName(var1.isPlayable() ? var1.configName() : null);
   }

   public static boolean active() {
      return active || endAt != 0L && System.currentTimeMillis() - endAt < 9000L;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      try {
         switch (var0) {
            case 1:
               FLPVLicenserScreen.receive(var1);
               break;
            case 2:
               FLPVLicenserScreen.result(var1.readBoolean(), var1.readUtf(200));
               break;
            case 3:
               readState(var1);
               break;
            case 4:
               ExamMarkers.receiveRoute(var1);
               break;
            case 5:
               endPassed = var1.readBoolean();
               endKind = var1.readByte();
               endText = var1.readUtf(200);
               boolean var2 = var1.isReadable();
               endDone = var2 ? var1.readVarInt() : 0;
               endTotal = var2 ? var1.readVarInt() : 0;
               endSpent = var2 ? var1.readVarInt() : 0;
               endLimit = var2 ? var1.readVarInt() : 0;
               endPause = var2 ? var1.readVarInt() : 0;
               endMoney = var2 ? var1.readByte() : -1;
               endOuts = var2 ? var1.readVarInt() : 0;
               endFlips = var2 ? var1.readVarInt() : 0;
               endAt = System.currentTimeMillis();
               active = false;
               ExamHud.ended();
               break;
            case 6:
               ExamMarkers.receivePreview(var1);
         }
      } catch (Throwable var3) {
         FLPV.LOGGER.debug("Exam packet {} failed: {}", var0, var3.toString());
      }
   }

   private static void readState(FriendlyByteBuf var0) {
      boolean var1 = var0.readBoolean();
      if (!var1) {
         active = false;
      } else {
         byte var2 = var0.readByte();
         task = var0.readUtf(120);
         label1 = var0.readUtf(40);
         p1 = var0.readVarInt();
         n1 = var0.readVarInt();
         label2 = var0.readUtf(40);
         p2 = var0.readVarInt();
         n2 = var0.readVarInt();
         secondsLeft = var0.readVarInt();
         warn = var0.readVarInt();
         distNext = var0.readVarInt();
         boolean var3 = var0.isReadable();
         phase = var3 ? var0.readByte() : 1;
         limit = var3 ? var0.readVarInt() : 0;
         landMask = var3 ? var0.readByte() : -1;
         landSpeed = var3 ? var0.readFloat() : 1.5F;
         landSeconds = var3 ? var0.readVarInt() : 2;
         flipped = var3 && var0.readBoolean();
         outs = var3 ? var0.readVarInt() : 0;
         flips = var3 ? var0.readVarInt() : 0;
         if (!active || var2 != kind) {
            startedAt = System.currentTimeMillis();
            endAt = 0L;
            ExamHud.began();
         }

         kind = var2;
         stateAt = System.currentTimeMillis();
         active = true;
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      active = false;
      endAt = 0L;
      ExamMarkers.clear();
      ExamHud.ended();
   }
}
