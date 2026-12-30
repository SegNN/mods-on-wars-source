package com.flpv.compat.parcool;

import com.alrex.parcool.ParCool;
import com.alrex.parcool.api.ParCoolAttributes;
import com.alrex.parcool.api.ParCoolMobEffects;
import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.api.action.ActionEntry;
import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.api.action.StaminaConsumption.Type;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ParCoolActions;
import com.alrex.parcool.common.action.impl.HangOn;
import com.alrex.parcool.common.network.ActionStatePacket;
import com.alrex.parcool.common.network.ActionStateSetPacket;
import com.alrex.parcool.common.network.MultiComposablePacket;
import com.alrex.parcool.common.network.ActionStatePacket.Entry;
import com.alrex.parcool.common.stamina.ReadonlyStamina;
import com.flpv.FLPV;
import com.flpv.couple.FLPVCarry;
import com.flpv.face.HeartRace;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.network.FLPVNetwork;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVParCoolGuard {
   static final Set<String> ALLOWED = Set.of("hang_on", "climb_up", "hang_down", "vault", "fast_run");
   static final double HANG_MAX_ABOVE_GROUND = 1.6;
   static final double CORRECTION_SHARE = 0.1;
   static final double SPRINT_PER_TICK = 0.0013;
   static final int RECOVER_COOLDOWN = 30;
   private static final Map<UUID, FLPVParCoolGuard.Model> MODELS = new ConcurrentHashMap<>();
   private static Field msgList;

   private FLPVParCoolGuard() {
   }

   public static FLPVParCoolGuard.Model model(Player var0) {
      FLPVParCoolGuard.Model var1 = MODELS.computeIfAbsent(var0.getUUID(), var0x -> new FLPVParCoolGuard.Model());
      double var2 = attribute(var0, true, 2000.0);
      var1.max = var2;
      if (var1.value < 0.0 || var1.value > var2) {
         var1.value = var2;
      }

      return var1;
   }

   public static void resetForTests(UUID var0) {
      MODELS.remove(var0);
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      MODELS.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent var0) {
      MODELS.remove(var0.getEntity().getUUID());
   }

   private static double attribute(Player var0, boolean var1, double var2) {
      try {
         AttributeInstance var4 = var0.getAttribute((Attribute)(var1 ? ParCoolAttributes.MAX_STAMINA : ParCoolAttributes.STAMINA_RECOVERY).get());
         return var4 != null ? var4.getValue() : var2;
      } catch (Throwable var5) {
         return var2;
      }
   }

   static boolean exempt(Player var0) {
      if (!var0.isCreative() && !var0.isSpectator()) {
         try {
            return var0.hasEffect((MobEffect)ParCoolMobEffects.INEXHAUSTIBLE.get());
         } catch (Throwable var2) {
            return false;
         }
      } else {
         return true;
      }
   }

   public static String refuseStart(ServerPlayer var0, Parkourability var1, ActionEntry<?> var2) {
      if (var0.hasPermissions(2) && var0.isCreative()) {
         return null;
      } else if (!var0.isAlive() || var0.isSpectator()) {
         return "dead";
      } else if (!FLPVKpz.isCuffed(var0.getUUID())
         && !FLPVKpz.isJailed(var0.getUUID())
         && !FLPVKnockState.isKnocked(var0.getUUID())
         && !FLPVCarry.busy(var0.getUUID())) {
         String var3 = var2.id().getPath();
         if (!ALLOWED.contains(var3)) {
            return "not allowed: " + var3;
         } else {
            try {
               if (!(Boolean)ParCool.getConfig().server().get(var2).permit().get() || !var1.learned(var2)) {
                  return "not permitted: " + var3;
               }
            } catch (Throwable var7) {
            }

            if (!exempt(var0)) {
               double var4 = var1.getCost(var2, Type.START);
               FLPVParCoolGuard.Model var6 = model(var0);
               if (var4 > 0.0 && (var6.exhausted || var6.value < var4)) {
                  return "stamina " + (int)var6.value + " < " + (int)var4;
               }
            }

            if (var2 == ParCoolActions.HANG_ON && FLPVClingBlacklist.isForbiddenCling(var0, var0.getLookAngle())) {
               return "blacklisted block";
            } else if (var2 == ParCoolActions.HANG_ON && !nearGround(var0, 1.6)) {
               return "mid-air";
            } else {
               return var2 == ParCoolActions.CLIMB_UP && !nearGround(var0, 2.2) ? "mid-air" : null;
            }
         }
      } else {
         return "bound";
      }
   }

   public static boolean nearGround(Player var0, double var1) {
      AABB var3 = var0.getBoundingBox().deflate(0.05, 0.0, 0.05);
      return !var0.level().noCollision(var0, new AABB(var3.minX, var3.minY - var1, var3.minZ, var3.maxX, var3.minY, var3.maxZ));
   }

   private static Collection<ActionStatePacket> subPackets(ActionStateSetPacket var0) throws ReflectiveOperationException {
      if (msgList == null) {
         Field var1 = MultiComposablePacket.class.getDeclaredField("msgList");
         var1.setAccessible(true);
         msgList = var1;
      }

      return (Collection<ActionStatePacket>)msgList.get(var0);
   }

   public static void filterIncoming(ActionStateSetPacket var0, Player var1) {
      if (var1 instanceof ServerPlayer var2 && !var1.level().isClientSide) {
         Parkourability var3 = Parkourability.get(var2);
         if (var3 != null) {
            try {
               for (ActionStatePacket var5 : subPackets(var0)) {
                  List<ActionStatePacket.Entry> var6 = var5.entries();
                  var6.removeIf(
                     var2x -> {
                        if (var2x != null && var2x.entry() != null && var2x.type() == com.alrex.parcool.common.network.ActionStatePacket.Type.START) {
                           String var3x = refuseStart(var2, var3, var2x.entry());
                           if (var3x == null) {
                              if (!exempt(var2)) {
                                 model(var2).consume(var3.getCost(var2x.entry(), Type.START));
                              }

                              return false;
                           } else {
                              FLPV.LOGGER
                                 .debug("[FLPV] ParCool start of {} refused for {}: {}", new Object[]{var2x.entry().id(), var2.getGameProfile().getName(), var3x});
                              if ("blacklisted block".equals(var3x)) {
                                 FLPVClingBlacklist.tell(var2);
                              }

                              forceFinish(var2, var2x.entry());
                              return true;
                           }
                        } else {
                           return false;
                        }
                     }
                  );
               }
            } catch (ReflectiveOperationException | UnsupportedOperationException var7) {
               FLPV.LOGGER.warn("[FLPV] ParCool action packet of {} could not be checked: {}", var2.getGameProfile().getName(), var7.toString());
            }
         }
      }
   }

   public static void forceFinish(ServerPlayer var0, ActionEntry<?> var1) {
      try {
         Parkourability var2 = Parkourability.get(var0);
         if (var2 != null && var2.get(var1) instanceof ContinuableAction var3 && var3.isDoing()) {
            var3.finish();
         }

         ActionStateSetPacket var6 = ActionStateSetPacket.fromServer(var0.getUUID());
         var6.add(
            new ActionStatePacket(
               var1.id().getNamespace(), new ArrayList<>(List.of(new Entry(com.alrex.parcool.common.network.ActionStatePacket.Type.FINISH, var1, new byte[0])))
            )
         );
         ParCool.getConnection().send(PacketDistributor.PLAYER.with(() -> var0), var6);
         ParCool.getActionProcessor().getActionSyncDepot().requestSync(var6);
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("[FLPV] could not stop the ParCool action {} of {}", new Object[]{var1.id(), var0.getGameProfile().getName(), var5});
      }
   }

   public static ReadonlyStamina clampReport(ServerPlayer var0, ReadonlyStamina var1) {
      if (var1 != null && !exempt(var0)) {
         FLPVParCoolGuard.Model var2 = model(var0);
         double var3 = Math.min(var1.value(), var2.value);
         if (var1.value() < var2.value) {
            var2.value = var1.value();
            if (var1.isExhausted()) {
               var2.exhausted = true;
            }
         } else if (var1.value() > var2.value + 0.1 * var2.max) {
            long var5 = var0.level().getGameTime();
            if (var5 - var2.correctedAt >= 20L) {
               var2.correctedAt = var5;
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), FLPVParCoolS2CPacket.stamina(var2.value, var2.exhausted));
            }
         }

         boolean var7 = var1.isExhausted() || var2.exhausted;
         return new ReadonlyStamina(var3, var2.max, var7, var7);
      } else {
         return var1;
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         tickPlayer(var1);
      }
   }

   public static void tickPlayer(ServerPlayer var0) {
      Parkourability var1;
      try {
         var1 = Parkourability.get(var0);
      } catch (Throwable var14) {
         return;
      }

      if (var1 != null) {
         FLPVParCoolGuard.Model var2 = model(var0);
         boolean var3 = exempt(var0);
         boolean var4 = !var0.isAlive()
            || var0.isSpectator()
            || FLPVKpz.isCuffed(var0.getUUID())
            || FLPVKpz.isJailed(var0.getUUID())
            || FLPVKnockState.isKnocked(var0.getUUID())
            || FLPVCarry.busy(var0.getUUID());

         for (Action var6 : var1.getActions()) {
            if (var6 instanceof ContinuableAction var7 && var7.isDoing()) {
               ActionEntry var8 = var6.getEntry();
               double var9 = var1.getCost(var8, Type.WORKING);
               boolean var11 = var4 || !ALLOWED.contains(var8.id().getPath());
               if (!var11 && !var3 && var9 > 0.0) {
                  if (!var2.exhausted && !(var2.value < var9)) {
                     var2.consume(var9);
                  } else {
                     var11 = true;
                  }
               }

               if (!var11 && var6 instanceof HangOn var12) {
                  Vec3 var13 = var12.getWallVec(1.0F);
                  if (var13 != null && FLPVClingBlacklist.isForbiddenCling(var0, var13)) {
                     var11 = true;
                     FLPVClingBlacklist.tell(var0);
                  }
               }

               if (var11) {
                  forceFinish(var0, var8);
               }
            }
         }

         if (var3) {
            var2.value = var2.max;
            var2.exhausted = false;
         } else {
            if (var0.isSprinting()) {
               var2.consume(0.0013 * HeartRace.full(var0, var2.max));
            }

            double var15 = attribute(var0, false, 10.0);
            var2.recover(var0.onGround() ? var15 : var15 * 0.4);
         }
      }
   }

   public static final class Model {
      public double value = -1.0;
      public double max = 2000.0;
      public boolean exhausted;
      int cooldown;
      long correctedAt = Long.MIN_VALUE;

      void consume(double var1) {
         if (!(var1 <= 0.0) && !this.exhausted) {
            this.value -= var1;
            if (this.value <= 0.0) {
               this.value = 0.0;
               this.exhausted = true;
            }

            this.cooldown = 30;
         }
      }

      void recover(double var1) {
         if (this.cooldown > 0) {
            this.cooldown--;
         } else {
            this.value = Math.min(this.max, this.value + var1);
            if (this.value >= this.max) {
               this.exhausted = false;
            }
         }
      }
   }
}
