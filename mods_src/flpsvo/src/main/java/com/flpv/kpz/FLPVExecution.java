package com.flpv.kpz;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.knock.FLPVKnockState;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.RespawnCooldownSyncPacket;
import com.flpv.server.FLPVLoginShield;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.server.combat.FLPVCombatDamagePipeline;
import com.flpv.server.combat.FLPVDeathCause;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVExecution {
   public static final int S_EXECUTION = 6;
   public static final double START_REACH = 3.0;
   public static final double BEHIND_HALF_ANGLE_DEG = 60.0;
   private static final double BEHIND_COS = -Math.cos(Math.toRadians(60.0));
   public static final double HOLD_DISTANCE = 0.5;
   public static final double BREAK_DISTANCE = 1.5;
   private static final double HOLD_SLACK = 0.15;
   private static final double SEE_RADIUS = 64.0;
   private static final Map<UUID, FLPVExecution.Run> BY_EXECUTIONER = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVExecution.Run> BY_VICTIM = new ConcurrentHashMap<>();
   private static final String[] KNIFE_WORDS = new String[]{
      "knife", "dagger", "karambit", "machete", "bayonet", "kukri", "нож", "кинжал", "мачете", "штык", "керамбит"
   };
   private static final String[] BLUNT_WORDS = new String[]{"bat", "baseball", "stick", "club", "baton", "hammer", "crowbar", "shovel", "axe", "pipe"};
   private static final Map<UUID, UUID> EXECUTING = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> DARK_SINCE = new ConcurrentHashMap<>();
   private static final int DARK_AFTER = 7;
   private static final float[] TURNS = new float[]{0.0F, 45.0F, -45.0F, 90.0F, -90.0F, 135.0F, -135.0F, 180.0F};
   public static int forcedVariant = -1;
   public static final double TAKE_SHARE = 0.4;
   public static final long VICTIM_PENALTY_COOLDOWN_MS = 600000L;
   public static final long COOLDOWN_MS = 30000L;
   private static final Map<UUID, Long> COOLDOWN_UNTIL = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> PENALIZED_AT = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_CLICK = new ConcurrentHashMap<>();

   private FLPVExecution() {
   }

   public static boolean isKnife(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         String var2 = var1 == null ? "" : var1.toString().toLowerCase(Locale.ROOT);
         CompoundTag var3 = var0.getTag();
         if ("lrtactical:melee".equals(var2)) {
            String var4 = var3 == null ? "" : var3.getString("MeleeWeaponId").toLowerCase(Locale.ROOT);
            return var4.isEmpty() || !has(var4, BLUNT_WORDS);
         } else if (var3 != null && var3.contains("GunId") && has(var3.getString("GunId").toLowerCase(Locale.ROOT), KNIFE_WORDS)) {
            return true;
         } else {
            return has(var2, KNIFE_WORDS) ? true : has(var0.getHoverName().getString().toLowerCase(Locale.ROOT), KNIFE_WORDS);
         }
      } else {
         return false;
      }
   }

   private static boolean has(String var0, String[] var1) {
      for (String var5 : var1) {
         if (var0.contains(var5)) {
            return true;
         }
      }

      return false;
   }

   public static boolean behind(Entity var0, Entity var1) {
      return behindCos(var0, var1) <= BEHIND_COS;
   }

   private static double behindCos(Entity var0, Entity var1) {
      return behindCos(var0, var1, var1.getYRot());
   }

   private static double behindCos(Entity var0, Entity var1, float var2) {
      double var3 = var0.getX() - var1.getX();
      double var5 = var0.getZ() - var1.getZ();
      double var7 = Math.sqrt(var3 * var3 + var5 * var5);
      if (var7 < 0.001) {
         return -1.0;
      } else {
         double var9 = Math.toRadians(var2);
         double var11 = -Math.sin(var9);
         double var13 = Math.cos(var9);
         return (var11 * var3 + var13 * var5) / var7;
      }
   }

   private static double flatDistance(Entity var0, Entity var1) {
      double var2 = var0.getX() - var1.getX();
      double var4 = var0.getZ() - var1.getZ();
      return Math.sqrt(var2 * var2 + var4 * var4);
   }

   private static boolean protectedPlace(ServerPlayer var0) {
      return FLPVSpawnZone.inZone(var0) || FLPVKpzSafeZone.inZone(var0) || FLPVServerEvents.isSpawnProtected(var0.getUUID());
   }

   public static String check(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == null || var1 == null || var0 == var1) {
         return "Цель не найдена.";
      } else if (!var0.isAlive() || var0.isSpectator() || FLPVKnockState.isKnocked(var0.getUUID())) {
         return "Сейчас вы не можете этого сделать.";
      } else if (FLPVKpz.isCuffed(var0.getUUID())) {
         return "Вы в наручниках.";
      } else if (FLPVLoginShield.active(var0.getUUID())) {
         return "Первые 10 секунд после входа этого делать нельзя.";
      } else if (var1.isAlive() && !var1.isSpectator() && !var1.isCreative()) {
         if (!var0.hasPermissions(2) && !FLPVFriendlyFire.hostile(var0.getUUID(), var1.getUUID())) {
            return "Казнить можно только игрока вражеской стороны.";
         } else if (!FLPVKpz.isCuffed(var1.getUUID())) {
            return "Сначала наденьте на него наручники.";
         } else if (FLPVKpz.isJailed(var1.getUUID())) {
            return "Он сидит в КПЗ.";
         } else if (FLPVPrisoners.protectedNow(var1.getUUID())) {
            return "Он пленный: пока на нём наручники, его нельзя убить.";
         } else if (!var0.isPassenger() && !var1.isPassenger()) {
            if (var0.level() != var1.level() || flatDistance(var0, var1) > 3.0 || Math.abs(var0.getY() - var1.getY()) > 1.0) {
               return "Подойдите к нему вплотную.";
            } else if (!isKnife(var0.getMainHandItem())) {
               return "Возьмите нож в правую руку.";
            } else if (protectedPlace(var1)) {
               return "Здесь убивать нельзя.";
            } else {
               Long var2 = COOLDOWN_UNTIL.get(var0.getUUID());
               if (var2 != null && System.currentTimeMillis() < var2 && !var0.hasPermissions(2)) {
                  return "Следующая казнь через " + ((var2 - System.currentTimeMillis()) / 1000L + 1L) + " с.";
               } else if (BY_EXECUTIONER.containsKey(var0.getUUID()) || BY_VICTIM.containsKey(var0.getUUID())) {
                  return "Вы уже заняты.";
               } else {
                  return !BY_VICTIM.containsKey(var1.getUUID()) && !BY_EXECUTIONER.containsKey(var1.getUUID()) ? null : "Его уже казнят.";
               }
            }
         } else {
            return "Не в технике.";
         }
      } else {
         return "Цель недоступна.";
      }
   }

   public static boolean executing(UUID var0) {
      return var0 != null && EXECUTING.containsKey(var0);
   }

   public static boolean executing(UUID var0, UUID var1) {
      return var0 != null && var1 != null && var1.equals(EXECUTING.get(var0));
   }

   public static long darkFor(UUID var0) {
      Long var1 = var0 == null ? null : DARK_SINCE.get(var0);
      return var1 == null ? 0L : Math.max(0L, System.currentTimeMillis() - var1);
   }

   private static void darken(FLPVExecution.Run var0, ServerPlayer var1, ServerPlayer var2) {
      long var3 = System.currentTimeMillis();
      DARK_SINCE.put(var0.victim, var3);
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var2),
            new RespawnCooldownSyncPacket(FLPVServerEvents.deathCooldownSeconds(var0.victim, var3, false) * 1000L, FLPVDeathCause.execution(var2, var1), true)
         );
   }

   public static boolean active(UUID var0) {
      return var0 != null && (BY_EXECUTIONER.containsKey(var0) || BY_VICTIM.containsKey(var0));
   }

   public static String start(ServerPlayer var0, ServerPlayer var1) {
      String var2 = check(var0, var1);
      if (var2 != null) {
         return var2;
      } else {
         float var3 = var1.getYRot();

         for (float var7 : TURNS) {
            if (room(var0, var1, var3 + var7, 0.0, 0.5)) {
               var3 += var7;
               break;
            }
         }

         int var10 = forcedVariant >= 0 ? forcedVariant : var0.getRandom().nextInt(3);
         if (var10 == 2 && forcedVariant < 0 && (!room(var0, var1, var3, 0.0, 1.0) || !room(var0, var1, var3, -0.65, 1.05))) {
            var10 = 1;
         }

         FLPVExecution.Run var11 = new FLPVExecution.Run(var0, var1, var3, var10);
         BY_EXECUTIONER.put(var11.executioner, var11);
         BY_VICTIM.put(var11.victim, var11);
         FLPVKpz.stopEscort(var1.getUUID(), false);
         double var12 = Math.toRadians(var3);
         Vec3 var8 = new Vec3(var1.getX() + Math.sin(var12) * 0.5, var1.getY(), var1.getZ() - Math.cos(var12) * 0.5);
         Vec3 var9 = var8.subtract(var0.position());
         if (var0.level().noCollision(var0, var0.getBoundingBox().move(var9))) {
            var0.connection.teleport(var8.x, var8.y, var8.z, var3, 20.0F);
         }

         if (!behind(var0, var1)) {
            var11.fromBehind = false;
            var11.breakDistance = 3.5;
         }

         var1.setDeltaMovement(Vec3.ZERO);
         send(var0.server, var11, true, false);
         var0.displayClientMessage(Component.literal("§4КАЗНЬ §7· держите нож и не отходите"), true);
         var1.displayClientMessage(Component.literal("§4" + var0.getGameProfile().getName() + " казнит вас"), true);
         return null;
      }
   }

   private static Vec3 spot(Vec3 var0, float var1, double var2, double var4) {
      double var6 = Math.toRadians(var1);
      return new Vec3(
         var0.x + Math.cos(var6) * var2 + Math.sin(var6) * var4, var0.y, var0.z + Math.sin(var6) * var2 - Math.cos(var6) * var4
      );
   }

   private static boolean room(ServerPlayer var0, ServerPlayer var1, float var2, double var3, double var5) {
      AABB var7 = var0.getBoundingBox().move(spot(var1.position(), var2, var3, var5).subtract(var0.position()));
      return var0.level().noCollision(var0, var7) && !var0.level().noCollision(var0, var7.move(0.0, -0.6, 0.0));
   }

   private static void cancel(MinecraftServer var0, FLPVExecution.Run var1, String var2) {
      if (forget(var1)) {
         send(var0, var1, false, false);
         if (var2 != null && var0 != null) {
            ServerPlayer var3 = var0.getPlayerList().getPlayer(var1.executioner);
            ServerPlayer var4 = var0.getPlayerList().getPlayer(var1.victim);
            if (var3 != null) {
               var3.displayClientMessage(Component.literal("§cКазнь прервана: " + var2), true);
            }

            if (var4 != null) {
               var4.displayClientMessage(Component.literal("§eКазнь прервана: " + var2), true);
            }
         }
      }
   }

   private static boolean forget(FLPVExecution.Run var0) {
      boolean var1 = BY_EXECUTIONER.remove(var0.executioner, var0);
      BY_VICTIM.remove(var0.victim, var0);
      return var1;
   }

   private static void finish(MinecraftServer var0, FLPVExecution.Run var1, ServerPlayer var2, ServerPlayer var3) {
      forget(var1);
      String var4 = var2.getMainHandItem().getHoverName().getString();
      send(var0, var1, false, true);
      double[] var5 = ExecutionScript.place(var1.variant, ExecutionScript.ticks(var1.variant) / 20.0);
      Vec3 var6 = spot(var1.anchor, var1.yaw, var5[0] * 0.05859375, var5[1] * 0.05859375);
      if (var1.ticks >= ExecutionScript.ticks(var1.variant)
         && var2.position().distanceToSqr(var6) > 0.09
         && var2.level().noCollision(var2, var2.getBoundingBox().move(var6.subtract(var2.position())))) {
         var2.connection.teleport(var6.x, var6.y, var6.z, var1.yaw + (float)Math.toDegrees(var5[2]), 40.0F);
      }

      DamageSource var7 = var3.damageSources().playerAttack(var2);
      var3.setLastHurtByPlayer(var2);
      var3.getCombatTracker().recordDamage(var7, Math.max(1.0F, var3.getHealth()));
      FLPVDeathCause.note(var3, var2.getUUID(), var7);
      FLPVKnockState.markFinalDeath(var3.getUUID());
      EXECUTING.put(var3.getUUID(), var2.getUUID());

      try {
         FLPVCombatDamagePipeline.killPlayerCleanly(var3, var7);
      } finally {
         EXECUTING.remove(var3.getUUID());
         DARK_SINCE.remove(var3.getUUID());
      }

      if (var3.isAlive()) {
         FLPVKnockState.clearFinalDeath(var3.getUUID());
         var2.displayClientMessage(Component.literal("§cКазнь не удалась."), true);
      } else {
         FLPVKpz.setCuffed(var0, var3.getUUID(), false);
         COOLDOWN_UNTIL.put(var2.getUUID(), System.currentTimeMillis() + 30000L);
         String var8 = var2.getGameProfile().getName();
         String var9 = var3.getGameProfile().getName();
         FLPVExecution.Penalty var10 = penalize(var2, var3);
         FLPVDeathCause.fined(var3, var10);
         String var11 = var10.dollars() > 0L ? " (" + var10.dollars() + " $)" : "";
         FLPVActionLog.log(FLPVLogTypes.Type.EXECUTION, var8, var9, "казнил ножом (" + var4 + ")" + var11, var10.dollars(), "$");
         FLPVFactionLog.record(FLPVTeams.teamOf(var2), FLPVFactionLog.Kind.EXECUTION, var8, var9, "казнил ножом" + var11);
         var2.sendSystemMessage(
            Component.literal(
               "§7[Казнь] §fВы казнили §e"
                  + var9
                  + "§f."
                  + (var10.dollars() > 0L ? " §fЗабрано §a" + var10.dollars() + " $§f." : "")
                  + (var10.cooled() ? " §7(его уже казнили недавно: без денег)" : "")
            )
         );
         var3.sendSystemMessage(
            Component.literal("§4[Казнь] §fВас казнил §c" + var8 + "§f." + (var10.dollars() > 0L ? " §fОн забрал §c" + var10.dollars() + " $§f." : ""))
         );
      }
   }

   public static FLPVExecution.Penalty penalize(ServerPlayer var0, ServerPlayer var1) {
      long var2 = System.currentTimeMillis();
      Long var4 = PENALIZED_AT.get(var1.getUUID());
      if (var4 != null && var2 - var4 < 600000L) {
         return new FLPVExecution.Penalty(0L, false, "", true);
      } else {
         PENALIZED_AT.put(var1.getUUID(), var2);
         String var5 = var0.getGameProfile().getName();
         String var6 = var1.getGameProfile().getName();
         long var7 = 0L;
         synchronized (FLPVUserDataManager.class) {
            FLPVUserDataManager.UserData var10 = FLPVUserDataManager.getUserData(var1.getUUID(), var6);
            FLPVUserDataManager.UserData var11 = FLPVUserDataManager.getUserData(var0.getUUID(), var5);
            if (var10 != null && var11 != null && var10.dollars > 0) {
               var7 = Math.min((long)Math.floor(var10.dollars * 0.4), 2147483647L - Math.max(0, var11.dollars));
               if (var7 > 0L) {
                  FLPVBank.note(var6, "Казнь: забрал " + var5);
                  var10.dollars -= (int)var7;
                  FLPVUserDataManager.saveUserData(var1.getUUID(), var10);
                  FLPVBank.note(var5, "Казнь " + var6);
                  var11.dollars += (int)var7;
                  FLPVUserDataManager.saveUserData(var0.getUUID(), var11);
               }
            }
         }

         if (var7 > 0L) {
            FLPVUserDataManager.triggerSync(var1);
            FLPVUserDataManager.triggerSync(var0);
         }

         return new FLPVExecution.Penalty(var7, false, "", false);
      }
   }

   @SubscribeEvent
   public static void onEntityInteract(EntityInteract var0) {
      if (var0.getHand() == InteractionHand.MAIN_HAND && var0.getEntity() instanceof ServerPlayer var1 && var0.getTarget() instanceof ServerPlayer var2) {
         if (FLPVKpz.isCuffed(var2.getUUID()) && isKnife(var1.getMainHandItem())) {
            if (var1.hasPermissions(2) || FLPVFriendlyFire.hostile(var1.getUUID(), var2.getUUID())) {
               var0.setCanceled(true);
               var0.setCancellationResult(InteractionResult.SUCCESS);
               if (!active(var1.getUUID())) {
                  long var8 = System.currentTimeMillis();
                  Long var5 = LAST_CLICK.put(var1.getUUID(), var8);
                  if (var5 == null || var8 - var5 >= 1000L) {
                     String var6 = start(var1, var2);
                     if (var6 != null) {
                        var1.displayClientMessage(Component.literal("§c[Казнь] " + var6), true);
                     }
                  }
               }
            }
         }
      }
   }

   private static void send(MinecraftServer var0, FLPVExecution.Run var1, boolean var2, boolean var3) {
      if (var0 != null) {
         ServerPlayer var4 = var0.getPlayerList().getPlayer(var1.victim);
         ServerPlayer var5 = var0.getPlayerList().getPlayer(var1.executioner);
         ServerPlayer var6 = var4 != null ? var4 : var5;
         if (var6 != null) {
            for (ServerPlayer var8 : var0.getPlayerList().getPlayers()) {
               boolean var9 = var8 == var4 || var8 == var5;
               if (var9 || var8.level() == var6.level() && !(var8.distanceToSqr(var6) > 4096.0)) {
                  FLPVApps.send(var8, "kpz", 6, var3x -> {
                     var3x.writeVarInt(var1.executionerId);
                     var3x.writeVarInt(var1.victimId);
                     var3x.writeBoolean(var2);
                     if (var2) {
                        var3x.writeFloat(var1.yaw);
                        var3x.writeVarInt(ExecutionScript.ticks(var1.variant));
                        var3x.writeVarInt(var1.ticks);
                        var3x.writeByte(var1.variant);
                        var3x.writeDouble(var1.anchor.x);
                        var3x.writeDouble(var1.anchor.y);
                        var3x.writeDouble(var1.anchor.z);
                     } else {
                        var3x.writeBoolean(var3);
                     }
                  });
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !BY_EXECUTIONER.isEmpty()) {
         tick(var0.getServer());
      }
   }

   public static void tick(MinecraftServer var0) {
      if (var0 != null) {
         for (FLPVExecution.Run var2 : new ArrayList<>(BY_EXECUTIONER.values())) {
            ServerPlayer var3 = var0.getPlayerList().getPlayer(var2.executioner);
            ServerPlayer var4 = var0.getPlayerList().getPlayer(var2.victim);
            String var5 = interruption(var3, var4, var2);
            if (var5 != null) {
               if (dying(var2, var4) && var3 != null) {
                  finish(var0, var2, var3, var4);
               } else {
                  cancel(var0, var2, var5);
               }
            } else {
               if (var4.position().distanceToSqr(var2.anchor) > 0.0225) {
                  var4.connection.teleport(var2.anchor.x, var2.anchor.y, var2.anchor.z, var4.getYRot(), var4.getXRot());
               }

               var4.setDeltaMovement(Vec3.ZERO);
               var2.lastHealth = var3.getHealth();
               if (++var2.ticks == ExecutionScript.lethal(var2.variant) + 7) {
                  darken(var2, var3, var4);
               }

               if (var2.ticks >= ExecutionScript.ticks(var2.variant)) {
                  finish(var0, var2, var3, var4);
               }
            }
         }
      }
   }

   private static boolean dying(FLPVExecution.Run var0, ServerPlayer var1) {
      return var0.ticks >= ExecutionScript.lethal(var0.variant) && var1 != null && var1.isAlive() && !var1.isSpectator();
   }

   private static String interruption(ServerPlayer var0, ServerPlayer var1, FLPVExecution.Run var2) {
      if (var0 == null || var0.isRemoved() || !var0.isAlive() || var0.isSpectator()) {
         return "палач выбыл";
      } else if (var1 == null || var1.isRemoved() || !var1.isAlive() || var1.isSpectator()) {
         return "цель выбыла";
      } else if (FLPVKnockState.isKnocked(var0.getUUID())) {
         return "палача сбили с ног";
      } else if (var0.getHealth() < var2.lastHealth - 0.01F) {
         return "палача ранили";
      } else if (FLPVKpz.isCuffed(var0.getUUID())) {
         return "палач в наручниках";
      } else if (!FLPVKpz.isCuffed(var1.getUUID())) {
         return "с него сняли наручники";
      } else if (FLPVKpz.isJailed(var1.getUUID())) {
         return "его посадили в КПЗ";
      } else if (FLPVPrisoners.protectedNow(var1.getUUID())) {
         return "его взяли в плен";
      } else if (!isKnife(var0.getMainHandItem())) {
         return "нож убран";
      } else if (var0.level() == var1.level() && !var0.isPassenger() && !var1.isPassenger()) {
         if (flatDistance(var0, var1) > var2.breakDistance || Math.abs(var0.getY() - var1.getY()) > 1.2) {
            return "палач отошёл";
         } else {
            return var2.fromBehind && behindCos(var0, var1, var2.yaw) > -0.2 && flatDistance(var0, var1) > 0.3 ? "палач отошёл" : null;
         }
      } else {
         return "палач отошёл";
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      LAST_CLICK.remove(var1);
      FLPVExecution.Run var2 = BY_EXECUTIONER.get(var1);
      if (var2 == null) {
         var2 = BY_VICTIM.get(var1);
      }

      if (var2 != null) {
         MinecraftServer var3 = var0.getEntity().getServer();
         ServerPlayer var4 = var3 == null ? null : var3.getPlayerList().getPlayer(var2.executioner);
         ServerPlayer var5 = var3 == null ? null : var3.getPlayerList().getPlayer(var2.victim);
         if (var4 != null && dying(var2, var5)) {
            finish(var3, var2, var4, var5);
         } else {
            cancel(var3, var2, "игрок вышел");
         }
      }
   }

   public static int ticksOf(UUID var0) {
      FLPVExecution.Run var1 = var0 == null ? null : BY_VICTIM.get(var0);
      return var1 == null ? -1 : var1.ticks;
   }

   public static int variantOf(UUID var0) {
      FLPVExecution.Run var1 = var0 == null ? null : BY_VICTIM.get(var0);
      return var1 == null ? -1 : var1.variant;
   }

   public static void resetForTests() {
      BY_EXECUTIONER.clear();
      BY_VICTIM.clear();
      DARK_SINCE.clear();
      COOLDOWN_UNTIL.clear();
      PENALIZED_AT.clear();
      LAST_CLICK.clear();
   }

   public record Penalty(long dollars, boolean rankLost, String rankAfter, boolean cooled) {
   }

   static final class Run {
      final UUID executioner;
      final UUID victim;
      final int executionerId;
      final int victimId;
      final float yaw;
      final Vec3 anchor;
      boolean fromBehind = true;
      double breakDistance = 1.5;
      int ticks;
      float lastHealth;
      final int variant;

      Run(ServerPlayer var1, ServerPlayer var2, float var3, int var4) {
         this.variant = var4;
         this.executioner = var1.getUUID();
         this.victim = var2.getUUID();
         this.executionerId = var1.getId();
         this.victimId = var2.getId();
         this.yaw = var3;
         this.anchor = var2.position();
         this.lastHealth = var1.getHealth();
      }
   }
}
