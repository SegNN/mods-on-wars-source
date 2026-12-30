package com.flpv.server;

import com.flpv.FLPV;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.tacz.guns.entity.EntityKineticBullet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCorpseSweep {
   public static final long LIFE_MS = 600000L;
   private static final String FELL = "flpvFellAt";
   private static final int EVERY = 200;
   private static final Set<CorpseEntity> BODIES = new LinkedHashSet<>();

   private FLPVCorpseSweep() {
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && var0.getEntity() instanceof CorpseEntity var1) {
         CompoundTag var3 = var1.getPersistentData();
         if (!var3.contains("flpvFellAt")) {
            var3.putLong("flpvFellAt", System.currentTimeMillis());
         }

         BODIES.add(var1);
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (var0.getServer().getTickCount() % 200 == 77) {
            sweep(var0.getServer(), System.currentTimeMillis());
         }
      }
   }

   public static int sweep(MinecraftServer var0, long var1) {
      int var3 = 0;
      Iterator var4 = BODIES.iterator();

      while (var4.hasNext()) {
         CorpseEntity var5 = (CorpseEntity)var4.next();
         if (var5.isRemoved()) {
            var4.remove();
         } else if (var1 - var5.getPersistentData().getLong("flpvFellAt") >= 600000L) {
            var4.remove();

            try {
               if (var5 instanceof FLPVCorpseSweep.Body var6) {
                  var6.flpv$forget();
               }
            } catch (Throwable var9) {
               FLPV.LOGGER.warn("The record of a body stays: {}", var9.toString());
            }

            var5.discard();
            var3++;
         }
      }

      ArrayList<Entity> var10 = null;

      for (ServerLevel var13 : var0.getAllLevels()) {
         for (Entity var8 : var13.getAllEntities()) {
            if (var8 instanceof EntityKineticBullet && !var13.isPositionEntityTicking(var8.blockPosition())) {
               if (var10 == null) {
                  var10 = new ArrayList<>();
               }

               var10.add(var8);
            }
         }
      }

      if (var10 != null) {
         for (Entity var14 : var10) {
            var14.discard();
         }
      }

      return var3;
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent var0) {
      BODIES.clear();
   }

   public interface Body {
      void flpv$forget();
   }
}
