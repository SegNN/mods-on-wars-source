package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.vehicledmg.model.BlastSoundPlan;
import com.flpv.vehicledmg.model.VehicleClass;
import com.flpv.vehicledmg.model.VehicleDamageConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

public final class VehicleBlastSound {
   private static final List<VehicleBlastSound.Pending> QUEUE = new ArrayList<>();
   private static final List<VehicleBlastSound.Played> RECENT = new ArrayList<>();
   private static final Map<String, Holder<SoundEvent>> EVENTS = new HashMap<>();
   private static final Random RANDOM = new Random();
   public static volatile Function<ServerLevel, List<VehicleBlastSound.Listener>> listenerSource;
   public static volatile int played;

   private VehicleBlastSound() {
   }

   public static boolean play(ServerLevel var0, double var1, double var3, double var5, double var7, boolean var9) {
      VehicleDamageConfig.Sound var10 = VehicleDamageSettings.get().sound;
      if (!var10.enabled) {
         return false;
      } else if (!claim(var0, var1, var3, var5, var10)) {
         return false;
      } else {
         Function var12 = listenerSource;
         List<VehicleBlastSound.Listener> var11;
         if (var12 != null) {
            var11 = (List<VehicleBlastSound.Listener>)var12.apply(var0);
         } else {
            var11 = new ArrayList<>();

            for (ServerPlayer var14 : var0.players()) {
               var11.add(new VehicleBlastSound.PlayerListener(var14));
            }
         }

         deliver(var0, var1, var3, var5, var7, var9, var11, var10);
         played++;
         return true;
      }
   }

   public static void preview(ServerPlayer var0, double var1, double var3) {
      VehicleDamageConfig.Sound var5 = VehicleDamageSettings.get().sound;
      double var6 = Math.toRadians(var0.getYRot());
      double var8 = var0.getX() - Math.sin(var6) * var1;
      double var10 = var0.getZ() + Math.cos(var6) * var1;
      ArrayList var12 = new ArrayList();
      var12.add(new VehicleBlastSound.PlayerListener(var0));
      deliver((ServerLevel)var0.level(), var8, var0.getY(), var10, var3, false, var12, var5);
   }

   private static void deliver(
      ServerLevel var0,
      double var1,
      double var3,
      double var5,
      double var7,
      boolean var9,
      List<VehicleBlastSound.Listener> var10,
      VehicleDamageConfig.Sound var11
   ) {
      long var12 = var0.getGameTime();

      for (VehicleBlastSound.Listener var15 : var10) {
         double var16 = var15.x() - var1;
         double var18 = var15.y() - var3;
         double var20 = var15.z() - var5;
         double var22 = Math.sqrt(var16 * var16 + var18 * var18 + var20 * var20);
         List<BlastSoundPlan.Layer> var24;
         synchronized (RANDOM) {
            var24 = BlastSoundPlan.plan(var11, var22, var7, var15.muffle(), RANDOM.nextDouble(), RANDOM.nextDouble());
         }

         for (BlastSoundPlan.Layer var26 : var24) {
            if (!var9 || !"crack".equals(var26.name)) {
               if (var26.delayTicks <= 0) {
                  hear(var15, var26, var1, var3, var5);
               } else {
                  synchronized (QUEUE) {
                     QUEUE.add(new VehicleBlastSound.Pending(var15, var26, var1, var3, var5, var0, var12 + var26.delayTicks));
                  }
               }
            }
         }
      }
   }

   private static void hear(VehicleBlastSound.Listener var0, BlastSoundPlan.Layer var1, double var2, double var4, double var6) {
      try {
         var0.hear(var1, var2, var4, var6);
      } catch (Throwable var9) {
         FLPV.LOGGER.debug("[VehicleDamage] sound layer failed: {}", var9.toString());
      }
   }

   public static void tick(MinecraftServer var0) {
      synchronized (QUEUE) {
         if (!QUEUE.isEmpty()) {
            Iterator var2 = QUEUE.iterator();

            while (var2.hasNext()) {
               VehicleBlastSound.Pending var3 = (VehicleBlastSound.Pending)var2.next();
               if (var3.level.getGameTime() >= var3.due) {
                  var2.remove();
                  hear(var3.listener, var3.layer, var3.x, var3.y, var3.z);
               }
            }
         }
      }
   }

   public static int queued() {
      synchronized (QUEUE) {
         return QUEUE.size();
      }
   }

   public static void clear() {
      synchronized (QUEUE) {
         QUEUE.clear();
      }

      synchronized (RECENT) {
         RECENT.clear();
      }
   }

   private static boolean claim(ServerLevel var0, double var1, double var3, double var5, VehicleDamageConfig.Sound var7) {
      long var8 = var0.getGameTime();
      ResourceKey var10 = var0.dimension();
      synchronized (RECENT) {
         Iterator var12 = RECENT.iterator();

         while (var12.hasNext()) {
            VehicleBlastSound.Played var13 = (VehicleBlastSound.Played)var12.next();
            if (var8 < var13.tick || var8 - var13.tick > Math.max(1, var7.sameEventTicks) * 4L) {
               var12.remove();
            } else if (var13.dim.equals(var10) && var8 - var13.tick <= Math.max(1, var7.sameEventTicks)) {
               double var14 = var13.x - var1;
               double var16 = var13.y - var3;
               double var18 = var13.z - var5;
               if (var14 * var14 + var16 * var16 + var18 * var18 <= var7.sameEventBlocks * var7.sameEventBlocks) {
                  return false;
               }
            }
         }

         RECENT.add(new VehicleBlastSound.Played(var10, var1, var3, var5, var8));
         return true;
      }
   }

   private static Holder<SoundEvent> holderOf(String var0) {
      synchronized (EVENTS) {
         Holder var2 = EVENTS.get(var0);
         if (var2 == null) {
            try {
               var2 = (Holder)BuiltInRegistries.SOUND_EVENT
                  .getHolder(ResourceKey.create(Registries.SOUND_EVENT, new ResourceLocation("minecraft", var0)))
                  .orElse(null);
            } catch (Throwable var5) {
               var2 = null;
            }

            EVENTS.put(var0, var2);
         }

         return var2;
      }
   }

   static double muffleOf(ServerPlayer var0) {
      try {
         if (var0.getVehicle() != null && VehicleBlastPolicy.ivLoaded()) {
            AEntityB_Existing var1 = WrapperEntity.getWrapperFor(var0).getEntityRiding();
            EntityVehicleF_Physics var2 = null;
            if (var1 instanceof APart var3) {
               var2 = var3.vehicleOn != null
                  ? var3.vehicleOn
                  : (var3.masterEntity instanceof EntityVehicleF_Physics ? (EntityVehicleF_Physics)var3.masterEntity : null);
            } else if (var1 instanceof EntityVehicleF_Physics) {
               var2 = (EntityVehicleF_Physics)var1;
            }

            if (var2 != null && !var2.outOfHealth) {
               VehicleClass var5 = VehicleProfiles.classOf(var2);
               return BlastSoundPlan.cabFactor(var5, VehicleDamageSettings.get().sound.closedCabFactor);
            } else {
               return 1.0;
            }
         } else {
            return 1.0;
         }
      } catch (Throwable var4) {
         return 1.0;
      }
   }

   public interface Listener {
      double x();

      double y();

      double z();

      double muffle();

      void hear(BlastSoundPlan.Layer var1, double var2, double var4, double var6);
   }

   private static final class Pending {
      final VehicleBlastSound.Listener listener;
      final BlastSoundPlan.Layer layer;
      final double x;
      final double y;
      final double z;
      final ServerLevel level;
      final long due;

      Pending(VehicleBlastSound.Listener var1, BlastSoundPlan.Layer var2, double var3, double var5, double var7, ServerLevel var9, long var10) {
         this.listener = var1;
         this.layer = var2;
         this.x = var3;
         this.y = var5;
         this.z = var7;
         this.level = var9;
         this.due = var10;
      }
   }

   private static final class Played {
      final ResourceKey<Level> dim;
      final double x;
      final double y;
      final double z;
      final long tick;

      Played(ResourceKey<Level> var1, double var2, double var4, double var6, long var8) {
         this.dim = var1;
         this.x = var2;
         this.y = var4;
         this.z = var6;
         this.tick = var8;
      }
   }

   static final class PlayerListener implements VehicleBlastSound.Listener {
      private final ServerPlayer player;

      PlayerListener(ServerPlayer var1) {
         this.player = var1;
      }

      @Override
      public double x() {
         return this.player.getX();
      }

      @Override
      public double y() {
         return this.player.getY();
      }

      @Override
      public double z() {
         return this.player.getZ();
      }

      @Override
      public double muffle() {
         return VehicleBlastSound.muffleOf(this.player);
      }

      @Override
      public void hear(BlastSoundPlan.Layer var1, double var2, double var4, double var6) {
         if (!this.player.hasDisconnected() && this.player.connection != null) {
            Holder var8 = VehicleBlastSound.holderOf(var1.event);
            if (var8 != null) {
               long var9 = this.player.level().getRandom().nextLong();
               this.player.connection.send(new ClientboundSoundPacket(var8, SoundSource.BLOCKS, var2, var4, var6, var1.volume, var1.pitch, var9));
            }
         }
      }
   }
}
