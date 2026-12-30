package com.flpv.inbound.compat;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.ServerTickEvent;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

public final class FlashbackReplay {
   private static boolean looked;
   @Nullable
   private static volatile Class<?> serverClass;
   @Nullable
   private static Method place;
   @Nullable
   private static Method rendering;
   @Nullable
   private static Method viewers;
   @Nullable
   private static Field fastForwarding;
   @Nullable
   private static Field exportJob;

   private FlashbackReplay() {
   }

   public static boolean isReplay(@Nullable MinecraftServer var0) {
      if (var0 == null) {
         return false;
      } else {
         if (!looked) {
            find();
         }

         Class var1 = serverClass;
         return var1 != null && var1.isInstance(var0);
      }
   }

   public static void onServerTick(ServerTickEvent.Post var0) {
      MinecraftServer var1 = var0.getServer();
      if (isReplay(var1)) {
         try {
            boolean var2 = exportJob.get(null) != null ? fastForwarding.getBoolean(var1) : !(Boolean)rendering.invoke(var1);
            S2C.ReplayTick var3 = new S2C.ReplayTick(((Number)place.invoke(var1)).intValue(), var2);

            for (Object var5 : (Collection)viewers.invoke(var1)) {
               if (var5 instanceof ServerPlayer var6) {
                  InboundNetwork.sendToPlayer(var6, var3);
               }
            }
         } catch (ReflectiveOperationException | RuntimeException var7) {
            off(var7);
         }
      }
   }

   public static boolean exporting() {
      if (!looked) {
         find();
      }

      Field var0 = exportJob;
      if (serverClass != null && var0 != null) {
         try {
            return var0.get(null) != null;
         } catch (ReflectiveOperationException | RuntimeException var2) {
            return false;
         }
      } else {
         return false;
      }
   }

   private static synchronized void find() {
      if (!looked) {
         try {
            if (!ModList.get().isLoaded("flashback")) {
               return;
            }

            Class var0 = Class.forName("com.moulberry.flashback.playback.ReplayServer", false, FlashbackReplay.class.getClassLoader());
            place = var0.getMethod("getReplayTick");
            rendering = var0.getMethod("doClientRendering");
            viewers = var0.getMethod("getReplayViewers");
            fastForwarding = var0.getField("fastForwarding");
            exportJob = Class.forName("com.moulberry.flashback.Flashback", false, FlashbackReplay.class.getClassLoader()).getField("EXPORT_JOB");
            serverClass = var0;
            return;
         } catch (ReflectiveOperationException | LinkageError var4) {
            off(var4);
         } finally {
            looked = true;
         }
      }
   }

   private static void off(Throwable var0) {
      if (serverClass != null || !looked) {
         serverClass = null;
         Inbound.LOG
            .warn("Flashback: cannot read replay server members ({}) — the mod will not detect replay seeking, replay events play as live", var0.toString());
      }
   }
}
