package com.flpv.convoy;

import com.flpv.FLPV;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVTeams;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.combat.FLPVVehicleTeamFire;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class ConvoyProtection {
   public static final long HIT_MEMORY_TICKS = 100L;
   private static final Map<UUID, ConvoyProtection.Hit> HITS = new HashMap<>();
   private static final long TELL_MS = 2000L;
   private static final long LOG_MS = 10000L;
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();
   private static long lastLog;
   private static long lastAudit;

   private ConvoyProtection() {
   }

   public static FLPVTeam teamOf(ConvoySide var0) {
      return var0 == ConvoySide.USA ? FLPVTeam.BLUE : FLPVTeam.RED;
   }

   private static ConvoySide sideOf(FLPVTeam var0) {
      return var0 == FLPVTeam.BLUE ? ConvoySide.USA : (var0 == FLPVTeam.RED ? ConvoySide.ISIL : null);
   }

   private static ConvoySide allyOf(UUID var0) {
      ConvoySide var1 = sideOf(FLPVTeams.scoreSide(var0));
      if (var1 == null) {
         var1 = sideOf(FLPVFriendlyFire.contractSide(var0));
      }

      if (var1 == null) {
         return null;
      } else {
         MinecraftServer var2 = ServerLifecycleHooks.getCurrentServer();
         ServerPlayer var3 = var2 == null ? null : var2.getPlayerList().getPlayer(var0);
         return var3 != null && var3.hasPermissions(2) ? null : var1;
      }
   }

   private static ConvoySide victimSide(Entity var0) {
      if (var0 != null && !ConvoyRuntime.isEmpty()) {
         ConvoySide var1 = ConvoyRuntime.sideOfVehicle(var0);
         if (var1 != null) {
            return var1;
         } else {
            return var0 instanceof LivingEntity && ConvoyLinks.isBot(var0) ? ConvoyLinks.botSide(var0) : null;
         }
      } else {
         return null;
      }
   }

   private static ConvoySide attackerSide(DamageSource var0) {
      if (var0 == null) {
         return null;
      } else {
         UUID var1 = FLPVVehicleTeamFire.attackerId(var0);
         if (var1 != null) {
            return allyOf(var1);
         } else {
            Entity var2 = var0.getEntity();
            return var2 != null && ConvoyLinks.isBot(var2) ? ConvoyLinks.botSide(var2) : null;
         }
      }
   }

   public static boolean refuses(Entity var0, DamageSource var1) {
      ConvoySide var2 = victimSide(var0);
      return var2 != null && var2 == attackerSide(var1);
   }

   public static boolean refusesVehicle(Entity var0, DamageSource var1) {
      if (var0 != null && !ConvoyRuntime.isEmpty()) {
         ConvoySide var2 = ConvoyRuntime.sideOfVehicle(var0);
         boolean var3 = var2 != null && var2 == attackerSide(var1);
         if (var3) {
            refused(var0, FLPVVehicleTeamFire.attackerId(var1), var2, "vehicle");
         } else if (var2 != null) {
            noteHit(var0, var1);
         }

         return var3;
      } else {
         return false;
      }
   }

   private static void noteHit(Entity var0, DamageSource var1) {
      if (var1 != null && !var0.level().isClientSide) {
         UUID var2 = FLPVVehicleTeamFire.attackerId(var1);
         Entity var3 = var1.getEntity();
         if (var2 == null && var3 instanceof LivingEntity var4 && var4 != var0 && !var0.hasPassenger(var4)) {
            var2 = var4.getUUID();
         }

         if (var2 != null) {
            if (var3 instanceof ServerPlayer var7) {
               ConvoyBotEntity.provoke(var7);
            }

            long var8 = var0.level().getGameTime();
            if (HITS.size() > 128) {
               HITS.values().removeIf(var2x -> var8 - var2x.at > 100L || var2x.at > var8);
            }

            ConvoyProtection.Hit var6 = HITS.computeIfAbsent(var0.getUUID(), var0x -> new ConvoyProtection.Hit());
            var6.attacker = var2;
            var6.at = var8;
         }
      }
   }

   public static UUID lastAttacker(UUID var0, long var1) {
      ConvoyProtection.Hit var3 = var0 == null ? null : HITS.get(var0);
      return var3 != null && var1 - var3.at <= 100L && var1 >= var3.at ? var3.attacker : null;
   }

   private static void refused(Entity var0, UUID var1, ConvoySide var2, String var3) {
      try {
         long var4 = System.currentTimeMillis();
         MinecraftServer var6 = var0.level().getServer();
         ServerPlayer var7 = var1 != null && var6 != null ? var6.getPlayerList().getPlayer(var1) : null;
         if (var4 - lastLog >= 10000L) {
            lastLog = var4;
            FLPV.LOGGER
               .info(
                  "[FLPV] convoy damage refused ({}): {} of the {} convoy, attacker {} (side {})",
                  new Object[]{
                     var3, var0.getType().getDescriptionId(), var2, var7 != null ? var7.getGameProfile().getName() : var1, var1 == null ? "-" : FLPVTeams.teamOf(var1)
                  }
               );
         }

         if (var7 == null) {
            return;
         }

         tell(var7, "Это союзный конвой " + (var2 == ConvoySide.USA ? "НАТО" : "РФ") + ": урон по нему не проходит.");
      } catch (Throwable var8) {
      }
   }

   private static void tell(ServerPlayer var0, String var1) {
      long var2 = System.currentTimeMillis();
      Long var4 = TOLD.get(var0.getUUID());
      if (var4 == null || var2 - var4 >= 2000L) {
         TOLD.put(var0.getUUID(), var2);
         var0.displayClientMessage(Component.literal("§e[Конвой] " + var1), true);
      }
   }

   private static void audit(Entity var0, DamageSource var1, String var2) {
      try {
         if (var0 == null || var0.level().isClientSide || !ConvoyLinks.isBot(var0) || refuses(var0, var1)) {
            return;
         }

         if (var1 != null && var1.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
         }

         long var3 = System.currentTimeMillis();
         if (var3 - lastAudit < 10000L) {
            return;
         }

         lastAudit = var3;
         Entity var5 = var1 == null ? null : var1.getEntity();
         FLPV.LOGGER
            .info(
               "[FLPV] damage to a convoy bot ({}) cancelled by another handler: source {}, attacker {}, bot at {} {} {}",
               new Object[]{
                  var2,
                  var1 == null ? "-" : var1.getMsgId(),
                  var5 == null ? "-" : var5.getName().getString(),
                  (int)var0.getX(),
                  (int)var0.getY(),
                  (int)var0.getZ()
               }
            );
      } catch (Throwable var6) {
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent var0) {
      if (!var0.getEntity().level().isClientSide && refuses(var0.getEntity(), var0.getSource())) {
         var0.setCanceled(true);
         refused(var0.getEntity(), FLPVVehicleTeamFire.attackerId(var0.getSource()), ConvoyLinks.botSide(var0.getEntity()), "attack");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onHurt(LivingHurtEvent var0) {
      if (!var0.getEntity().level().isClientSide && refuses(var0.getEntity(), var0.getSource())) {
         var0.setCanceled(true);
         refused(var0.getEntity(), FLPVVehicleTeamFire.attackerId(var0.getSource()), ConvoyLinks.botSide(var0.getEntity()), "hurt");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void auditAttack(LivingAttackEvent var0) {
      if (var0.isCanceled()) {
         audit(var0.getEntity(), var0.getSource(), "attack");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void auditHurt(LivingHurtEvent var0) {
      if (var0.isCanceled()) {
         audit(var0.getEntity(), var0.getSource(), "hurt");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void auditGun(Pre var0) {
      Entity var1 = var0.getHurtEntity();
      if (var0.isCanceled() && var1 != null && !var1.level().isClientSide && ConvoyLinks.isBot(var1)) {
         LivingEntity var2 = var0.getAttacker();
         ConvoySide var3 = var2 instanceof ServerPlayer var4
            ? allyOf(var4.getUUID())
            : (var2 != null && ConvoyLinks.isBot(var2) ? ConvoyLinks.botSide(var2) : null);
         if (var3 == null || var3 != ConvoyLinks.botSide(var1)) {
            if (var2 instanceof ServerPlayer var6 && IvfFleet.isIvfVehicle(var1.getVehicle())) {
               tell(var6, "Экипаж за бронёй, пуля не берёт: нужен крупный калибр, гранатомёт или выстрел по колёсам.");
            }

            long var7 = System.currentTimeMillis();
            if (var7 - lastAudit >= 10000L) {
               lastAudit = var7;
               FLPV.LOGGER
                  .info(
                     "[FLPV] TACZ hit on a convoy bot cancelled by another handler: attacker {}, bot at {} {} {}",
                     new Object[]{var2 == null ? "-" : var2.getName().getString(), (int)var1.getX(), (int)var1.getY(), (int)var1.getZ()}
                  );
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onGun(Pre var0) {
      Entity var1 = var0.getHurtEntity();
      if (var1 != null && !var1.level().isClientSide) {
         ConvoySide var2 = victimSide(var1);
         if (var2 != null) {
            LivingEntity var3 = var0.getAttacker();
            ConvoySide var4 = null;
            if (var3 instanceof ServerPlayer var5) {
               var4 = allyOf(var5.getUUID());
            } else if (var3 != null && ConvoyLinks.isBot(var3)) {
               var4 = ConvoyLinks.botSide(var3);
            }

            if (var2 == var4) {
               var0.setCanceled(true);
               if (var3 != null) {
                  refused(var1, var3.getUUID(), var2, "gun");
               }
            } else {
               if (var3 instanceof ServerPlayer var6 && ConvoyLinks.isBot(var1)) {
                  ConvoyBotEntity.provoke(var6);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onMount(EntityMountEvent var0) {
      if (var0.isMounting() && !ConvoyRuntime.isEmpty()) {
         if (var0.getEntityMounting() instanceof ServerPlayer var1 && !var1.hasPermissions(2)) {
            if (ConvoyRuntime.sideOfVehicle(var0.getEntityBeingMounted()) != null) {
               var0.setCanceled(true);
               var1.displayClientMessage(Component.literal("§cЭто техника конвоя: сесть в неё нельзя."), true);
            }
         }
      }
   }

   private static final class Hit {
      UUID attacker;
      long at;
   }
}
