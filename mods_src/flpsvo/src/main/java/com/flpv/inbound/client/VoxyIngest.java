package com.flpv.inbound.client;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.replay.Replay;
import com.flpv.inbound.compat.HandleFailures;
import com.flpv.inbound.compat.LodSections;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

public final class VoxyIngest {
   @Nullable
   private static MethodHandle worldOf;
   @Nullable
   private static MethodHandle rawIngest;
   @Nullable
   private static MethodHandle instanceOf;
   @Nullable
   private static MethodHandle ingestService;
   @Nullable
   private static MethodHandle taskCount;
   private static final Set<Long> OURS = ConcurrentHashMap.newKeySet();
   private static final Set<Long> STALE = ConcurrentHashMap.newKeySet();
   private static volatile boolean broken;
   @Nullable
   private static volatile ClientLevel ingested;

   private VoxyIngest() {
   }

   static void init() {
      if (ModList.get().isLoaded("voxy")) {
         try {
            Lookup var0 = MethodHandles.lookup();
            ClassLoader var1 = VoxyIngest.class.getClassLoader();
            Class var2 = Class.forName("me.cortex.voxy.commonImpl.WorldIdentifier", false, var1);
            Class var3 = Class.forName("me.cortex.voxy.common.world.service.VoxelIngestService", false, var1);
            worldOf = var0.findStatic(var2, "of", MethodType.methodType(var2, Level.class)).asType(MethodType.methodType(Object.class, Level.class));
            rawIngest = var0.findStatic(
                  var3,
                  "rawIngest",
                  MethodType.methodType(boolean.class, var2, LevelChunkSection.class, int.class, int.class, int.class, DataLayer.class, DataLayer.class)
               )
               .asType(
                  MethodType.methodType(boolean.class, Object.class, LevelChunkSection.class, int.class, int.class, int.class, DataLayer.class, DataLayer.class)
               );
            Class var4 = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false, var1);
            Class var5 = Class.forName("me.cortex.voxy.commonImpl.VoxyInstance", false, var1);
            instanceOf = var0.findStatic(var4, "getInstance", MethodType.methodType(var5)).asType(MethodType.methodType(Object.class));
            ingestService = var0.findVirtual(var5, "getIngestService", MethodType.methodType(var3)).asType(MethodType.methodType(Object.class, Object.class));
            taskCount = var0.findVirtual(var3, "getTaskCount", MethodType.methodType(int.class)).asType(MethodType.methodType(int.class, Object.class));
            Inbound.LOG.info("Voxy: changed chunks the client has not loaded go into its LODs (VoxelIngestService.rawIngest)");
         } catch (RuntimeException | ReflectiveOperationException | LinkageError var6) {
            worldOf = null;
            rawIngest = null;
            Inbound.LOG
               .warn(
                  "Voxy: its classes differ from Voxy 0.2.16 the mod calls ({}) — strike damage far away shows in Voxy only when you get there",
                  var6.toString()
               );
         }
      }
   }

   public static boolean available() {
      return rawIngest != null && !broken;
   }

   static boolean backlogged() {
      if (!available()) {
         return false;
      } else {
         try {
            Object var0 = (Object)instanceOf.invoke();
            if (var0 == null) {
               return false;
            } else {
               Object var1 = (Object)ingestService.invoke((Object)var0);
               return var1 != null && (int)taskCount.invoke((Object)var1) > 0;
            }
         } catch (LinkageError | Exception var2) {
            broken = true;
            Inbound.LOG.warn("Voxy: cannot measure ingest backlog; stopping Inbound LOD delivery ({})", var2.toString());
            return false;
         } catch (Throwable var3) {
            throw HandleFailures.propagate(var3);
         }
      }
   }

   static void login() {
      OURS.clear();
      STALE.clear();
      if (available()) {
         InboundNetwork.sendToServer(new C2S.LodMods(true));
      }
   }

   static void accept(S2C.VoxyChunk var0) {
      MethodHandle var1 = worldOf;
      MethodHandle var2 = rawIngest;
      ClientLevel var3 = Minecraft.getInstance().level;
      if (var1 != null && var2 != null && !broken && var3 != null && !Replay.active() && var3.dimension().location().equals(var0.dimension())) {
         if (ingested != var3) {
            ingested = var3;
            OURS.clear();
            STALE.clear();
         }

         try {
            Object var4 = (Object)var1.invoke((ClientLevel)var3);
            if (var4 == null) {
               return;
            }

            for (LodSections.Section var6 : LodSections.read(var0.sections(), var3.registryAccess().registryOrThrow(Registries.BIOME))) {
               boolean var7 = (boolean)var2.invoke(
                  (Object)var4,
                  (LevelChunkSection)var6.blocks(),
                  (int)var0.x(),
                  (int)var6.y(),
                  (int)var0.z(),
                  (DataLayer)var6.blockLight(),
                  (DataLayer)var6.skyLight()
               );
               if (!var7) {
                  return;
               }
            }

            long var11 = ChunkPos.asLong(var0.x(), var0.z());
            OURS.add(var11);
            STALE.remove(var11);
         } catch (LinkageError var8) {
            broken = true;
            Inbound.LOG.warn("Voxy: rawIngest no longer matches ({}) — strike damage far away shows in Voxy only when you get there", var8.toString());
         } catch (Exception var9) {
            Inbound.LOG.warn("Voxy: changed chunk {} {} not put into its LODs", new Object[]{var0.x(), var0.z(), var9});
         } catch (Throwable var10) {
            throw HandleFailures.propagate(var10);
         }
      }
   }

   static void overwritten(ClientLevel var0, int var1, int var2) {
      if (var0 == ingested) {
         long var3 = ChunkPos.asLong(var1, var2);
         if (OURS.remove(var3)) {
            STALE.add(var3);
         }
      }
   }

   static void tick() {
      if (!STALE.isEmpty() && Minecraft.getInstance().getConnection() != null) {
         LongArrayList var0 = new LongArrayList();

         for (Long var2 : STALE) {
            if (var0.size() >= 12) {
               break;
            }

            var0.add(var2);
         }

         for (int var3 = 0; var3 < var0.size(); var3++) {
            STALE.remove(var0.getLong(var3));
         }

         InboundNetwork.sendToServer(new C2S.VoxyStale(var0.toLongArray()));
      }
   }
}
