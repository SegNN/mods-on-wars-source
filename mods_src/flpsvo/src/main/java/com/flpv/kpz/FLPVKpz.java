package com.flpv.kpz;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFines;
import com.flpv.faction.FLPVBlanks;
import com.flpv.faction.FLPVDossier;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.hangar.FLPVHangar;
import com.flpv.item.FLPVItems;
import com.flpv.item.HandcuffKeyItem;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVLoginShield;
import com.flpv.server.FLPVPosts;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVIdentityLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.moderation.FLPVModeration;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Start;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVKpz {
   public static final String APP = "kpz";
   public static final int S_CUFFED = 1;
   public static final int S_MINE = 2;
   public static final int S_NOTICE = 3;
   public static final int S_ESCORT = 4;
   public static final int S_CUFFING = 7;
   public static final int C_ACTIVE = 1;
   public static final int C_JAIL = 2;
   public static final int C_CUFF_DOWNED = 3;
   private static final Map<UUID, FLPVKpz.Awaited> AWAITED = new HashMap<>();
   private static FLPVKpz.Config config = new FLPVKpz.Config();
   private static boolean loaded;
   private static final Map<UUID, FLPVKpz.Prisoner> PRISONERS = new HashMap<>();
   private static final Set<UUID> CUFFED = new HashSet<>();
   private static final Map<UUID, UUID> ESCORT = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> ACTIVE = new ConcurrentHashMap<>();
   private static int tickCounter;
   private static long testNow = -1L;
   private static final Map<UUID, FLPVTeam> CUFF_SIDE = new ConcurrentHashMap<>();
   public static final int ADMIN_MAX_MINUTES = 10080;

   private FLPVKpz() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("kpz.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("kpz_prisoners.json");
   }

   private static Path stashFile(UUID var0) {
      return FLPVJson.dir().resolve("kpz_stash").resolve(var0 + ".dat");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVKpz.Config var0 = FLPVJson.read(configFile(), FLPVKpz.Config.class);
         if (var0 != null) {
            config = var0;
            if (config.red == null) {
               config.red = new FLPVKpz.Side();
            }

            if (config.blue == null) {
               config.blue = new FLPVKpz.Side();
            }

            if (config.pmc == null) {
               config.pmc = new FLPVKpz.Side();
            }
         } else {
            FLPVJson.write(configFile(), config, true);
         }

         FLPVKpz.State var1 = FLPVJson.read(stateFile(), FLPVKpz.State.class);
         if (var1 != null) {
            if (var1.prisoners != null) {
               for (FLPVKpz.Prisoner var3 : var1.prisoners) {
                  try {
                     PRISONERS.put(UUID.fromString(var3.uuid), var3);
                  } catch (IllegalArgumentException var7) {
                  }
               }
            }

            if (var1.awaited != null) {
               for (FLPVKpz.Awaited var10 : var1.awaited) {
                  try {
                     AWAITED.put(UUID.fromString(var10.uuid), var10);
                  } catch (IllegalArgumentException var6) {
                  }
               }
            }

            if (var1.cuffed != null) {
               for (String var11 : var1.cuffed) {
                  try {
                     CUFFED.add(UUID.fromString(var11));
                  } catch (IllegalArgumentException var5) {
                  }
               }
            }
         }
      }
   }

   private static synchronized void saveState() {
      FLPVKpz.State var0 = new FLPVKpz.State();
      var0.prisoners.addAll(PRISONERS.values());

      for (UUID var2 : CUFFED) {
         var0.cuffed.add(var2.toString());
      }

      var0.awaited.addAll(AWAITED.values());
      FLPVJson.write(stateFile(), var0, false);
   }

   private static void saveConfig() {
      FLPVJson.write(configFile(), config, true);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      config = new FLPVKpz.Config();
      PRISONERS.clear();
      CUFFED.clear();
      AWAITED.clear();
      ACTIVE.clear();
      testNow = -1L;
   }

   public static synchronized FLPVKpz.Config config() {
      ensureLoaded();
      return config;
   }

   public static synchronized FLPVKpz.Side side(FLPVTeam var0) {
      ensureLoaded();
      return var0 == FLPVTeam.BLUE ? config.blue : config.red;
   }

   private static synchronized FLPVKpz.Side zoneOf(FLPVKpz.Prisoner var0) {
      ensureLoaded();
      return "pmc".equals(var0.zone) ? config.pmc : side(FLPVTeam.parse(var0.team));
   }

   public static void setNowForTests(long var0) {
      testNow = var0;
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   public static synchronized boolean isCuffed(UUID var0) {
      ensureLoaded();
      return CUFFED.contains(var0);
   }

   public static synchronized boolean isJailed(UUID var0) {
      ensureLoaded();
      return PRISONERS.containsKey(var0);
   }

   public static synchronized FLPVKpz.Prisoner prisoner(UUID var0) {
      ensureLoaded();
      return PRISONERS.get(var0);
   }

   public static synchronized List<FLPVKpz.Prisoner> prisoners() {
      ensureLoaded();
      return new ArrayList<>(PRISONERS.values());
   }

   public static boolean canArrest(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return true;
      } else if (FLPVPmcFaction.isMember(var0.getUUID())) {
         return true;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         if (!var1.isPlayable()) {
            return false;
         } else if (FLPVOrgs.ssoMember(var0.getUUID())) {
            return true;
         } else {
            return FLPVUnits.getUnit(var0.getUUID()) == FLPVRanks.Subdivision.VP
               ? true
               : FLPVUnits.isCommander(var0.getUUID()) || FLPVFactionApp.isLeader(var0) || FLPVPosts.highPost(var0.getUUID());
         }
      }
   }

   public static boolean canJail(ServerPlayer var0) {
      return FLPVFines.isMilitaryPolice(var0);
   }

   private static boolean mayHandle(ServerPlayer var0, ServerPlayer var1) {
      return canArrest(var0) || FLPVOrgs.pmcLeaderOver(var0, var1.getUUID());
   }

   public static String cuff(ServerPlayer var0, ServerPlayer var1) {
      ensureLoaded();
      String var2 = refusal(var0, var1);
      if (var2 != null) {
         return var2;
      } else {
         synchronized (FLPVKpz.class) {
            if (!CUFFED.add(var1.getUUID())) {
               return "Игрок уже в наручниках.";
            }

            saveState();
         }

         CUFF_SIDE.put(var1.getUUID(), FLPVTeams.teamOf(var0));
         FLPVKpzVehicles.release(var1);
         syncCuffed(var0.server);
         FLPVTeam var6 = FLPVTeams.teamOf(var0);
         FLPVFactionLog.record(var6, FLPVFactionLog.Kind.CUFF, var0.getGameProfile().getName(), var1.getGameProfile().getName(), "надел наручники");
         var1.sendSystemMessage(Component.literal("§7[КПЗ] §cНа вас надели наручники: руки за спиной, действовать ими нельзя."));
         FLPVCuffDowned.cuffed(var1);
         if (FLPVFriendlyFire.hostile(var0.getUUID(), var1.getUUID())) {
            FLPVJobUnits.taskWith(var0, var1, FLPVJobUnits.Job.CAPTIVE, 1440);
         }

         swapHandcuffsForKey(var0, var1);
         return null;
      }
   }

   static String refusal(ServerPlayer var0, ServerPlayer var1) {
      if (!mayHandle(var0, var1)) {
         return "Надевать наручники могут военная полиция, ССО и командиры.";
      } else if (var0 == var1) {
         return "Нельзя надеть наручники на себя.";
      } else {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         if (!var0.hasPermissions(2)
            && var2 != null
            && var2.isPmc()
            && var1.getUUID().toString().equals(var2.leader)
            && !var0.getUUID().toString().equals(var2.leader)) {
            return "Нельзя надеть наручники на командира своей ЧВК.";
         } else if (var1.isSpectator() || !var1.isAlive()) {
            return "Цель недоступна.";
         } else if (FLPVLoginShield.active(var1.getUUID())) {
            return "Игрок только что зашёл на сервер, подождите несколько секунд.";
         } else if (FLPVLoginShield.active(var0.getUUID())) {
            return "Первые 10 секунд после входа этого делать нельзя.";
         } else if (var0.distanceToSqr(var1) > config.reachBlocks * config.reachBlocks) {
            return "Игрок слишком далеко.";
         } else if (calmNeutral(var1) || calmNeutral(var0)) {
            return "В нейтральной зоне надевать наручники нельзя (можно, только когда она касается активного квадрата захвата).";
         } else {
            return !var0.hasPermissions(2) && !holdsHandcuffs(var0) ? "Нужны наручники в руке." : null;
         }
      }
   }

   private static boolean calmNeutral(ServerPlayer var0) {
      return FLPVSpawnZone.neutralAt(var0.level(), var0.getX(), var0.getY(), var0.getZ()) && !FLPVSpawnZone.hot(var0);
   }

   private static boolean holdsHandcuffs(ServerPlayer var0) {
      for (InteractionHand var4 : InteractionHand.values()) {
         if (var0.getItemInHand(var4).getItem() == FLPVItems.HANDCUFFS.get()) {
            return true;
         }
      }

      return false;
   }

   private static void swapHandcuffsForKey(ServerPlayer var0, ServerPlayer var1) {
      for (InteractionHand var5 : InteractionHand.values()) {
         if (var0.getItemInHand(var5).getItem() == FLPVItems.HANDCUFFS.get()) {
            var0.setItemInHand(var5, HandcuffKeyItem.keyFor(var1.getUUID(), var1.getGameProfile().getName()));
            return;
         }
      }
   }

   private static void swapKeyForHandcuffs(ServerPlayer var0, UUID var1) {
      for (InteractionHand var5 : InteractionHand.values()) {
         ItemStack var6 = var0.getItemInHand(var5);
         if (var6.getItem() == FLPVItems.HANDCUFF_KEY.get() && var1.equals(HandcuffKeyItem.victimOf(var6))) {
            var0.setItemInHand(var5, new ItemStack((ItemLike)FLPVItems.HANDCUFFS.get()));
            return;
         }
      }

      NonNullList var7 = var0.getInventory().items;

      for (int var8 = 0; var8 < var7.size(); var8++) {
         ItemStack var9 = (ItemStack)var7.get(var8);
         if (var9.getItem() == FLPVItems.HANDCUFF_KEY.get() && var1.equals(HandcuffKeyItem.victimOf(var9))) {
            var7.set(var8, new ItemStack((ItemLike)FLPVItems.HANDCUFFS.get()));
            return;
         }
      }
   }

   public static FLPVTeam cuffSide(UUID var0) {
      return var0 == null ? null : CUFF_SIDE.get(var0);
   }

   public static void setCuffSideForTests(UUID var0, FLPVTeam var1) {
      if (var1 == null) {
         CUFF_SIDE.remove(var0);
      } else {
         CUFF_SIDE.put(var0, var1);
      }
   }

   public static String uncuff(ServerPlayer var0, ServerPlayer var1) {
      ensureLoaded();
      if (!mayHandle(var0, var1)) {
         return "Снимать наручники могут военная полиция, ССО и командиры.";
      } else if (var0.distanceToSqr(var1) > config.reachBlocks * config.reachBlocks) {
         return "Игрок слишком далеко.";
      } else {
         FLPVTeam var2 = CUFF_SIDE.get(var1.getUUID());
         if (!var0.hasPermissions(2) && var2 != null && FLPVTeams.teamOf(var0) != var2 && !holdsKeyOf(var0, var1.getUUID())) {
            return "Наручники надела другая сторона: нужен ключ от них.";
         } else {
            CUFF_SIDE.remove(var1.getUUID());
            synchronized (FLPVKpz.class) {
               if (!CUFFED.remove(var1.getUUID())) {
                  return "На игроке нет наручников.";
               }

               saveState();
            }

            ESCORT.remove(var1.getUUID());
            syncCuffed(var0.server);
            FLPVTeam var6 = FLPVTeams.teamOf(var0);
            FLPVFactionLog.record(var6, FLPVFactionLog.Kind.CUFF, var0.getGameProfile().getName(), var1.getGameProfile().getName(), "снял наручники");
            var1.sendSystemMessage(Component.literal("§7[КПЗ] §aНаручники сняты."));
            swapKeyForHandcuffs(var0, var1.getUUID());
            return null;
         }
      }
   }

   private static boolean holdsKeyOf(ServerPlayer var0, UUID var1) {
      for (ItemStack var3 : var0.getInventory().items) {
         if (var3.getItem() == FLPVItems.HANDCUFF_KEY.get() && var1.equals(HandcuffKeyItem.victimOf(var3))) {
            return true;
         }
      }

      return false;
   }

   public static void setCuffed(MinecraftServer var0, UUID var1, boolean var2) {
      ensureLoaded();
      synchronized (FLPVKpz.class) {
         if (var2) {
            CUFFED.add(var1);
         } else {
            CUFFED.remove(var1);
         }

         saveState();
      }

      if (var0 != null) {
         syncCuffed(var0);
      }
   }

   private static String sanitize(String var0) {
      String var1 = var0 == null ? "" : var0.replaceAll("[§&\\p{Cntrl}]", "").trim();
      if (var1.length() > 80) {
         var1 = var1.substring(0, 80);
      }

      return var1.isBlank() ? "Без указания причины" : var1;
   }

   private static void stash(ServerPlayer var0) throws IOException {
      CompoundTag var1 = new CompoundTag();
      ListTag var2 = new ListTag();
      var0.getInventory().save(var2);
      var1.put("inv", var2);
      Path var3 = stashFile(var0.getUUID());
      Files.createDirectories(var3.getParent());
      Path var4 = var3.resolveSibling(var3.getFileName() + ".tmp");
      NbtIo.writeCompressed(var1, var4.toFile());
      Files.move(var4, var3, StandardCopyOption.REPLACE_EXISTING);
   }

   private static void unstash(ServerPlayer var0) {
      Path var1 = stashFile(var0.getUUID());
      if (Files.isRegularFile(var1)) {
         try {
            CompoundTag var2 = NbtIo.readCompressed(var1.toFile());
            ArrayList<ItemStack> var3 = new ArrayList<>();

            for (ItemStack var5 : var0.getInventory().items) {
               if (!var5.isEmpty()) {
                  var3.add(var5.copy());
               }
            }

            for (ItemStack var10 : var0.getInventory().armor) {
               if (!var10.isEmpty()) {
                  var3.add(var10.copy());
               }
            }

            for (ItemStack var11 : var0.getInventory().offhand) {
               if (!var11.isEmpty()) {
                  var3.add(var11.copy());
               }
            }

            var0.getInventory().clearContent();
            var0.getInventory().load(var2.getList("inv", 10));

            for (ItemStack var12 : var3) {
               if (!var0.getInventory().add(var12)) {
                  var0.drop(var12, false);
               }
            }

            Files.deleteIfExists(var1);
            var0.inventoryMenu.broadcastChanges();
         } catch (IOException var6) {
            FLPV.LOGGER.error("KPZ: cannot return the things of {}", var0.getGameProfile().getName(), var6);
         }
      }
   }

   private static FLPVTeam jailSide(ServerPlayer var0, ServerPlayer var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2.isPlayable()) {
         return var2;
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var1);
         return var3.isPlayable() ? var3 : FLPVTeam.RED;
      }
   }

   private static void teleportTo(ServerPlayer var0, FLPVKpz.Spot var1) {
      ServerLevel var2 = FLPVHangar.levelOf(var0.server, var1.dim);
      if (var2 != null) {
         var0.stopRiding();
         var0.teleportTo(var2, var1.x, var1.y, var1.z, var1.yaw, 0.0F);
      }
   }

   public static boolean isEscorted(UUID var0) {
      return ESCORT.containsKey(var0);
   }

   public static String escort(ServerPlayer var0, ServerPlayer var1) {
      ensureLoaded();
      if (!mayHandle(var0, var1)) {
         return "Вести арестованного могут военная полиция, ССО и командиры.";
      } else if (var0 == var1) {
         return "Себя вести нельзя.";
      } else if (ESCORT.containsKey(var1.getUUID())) {
         if (!var0.hasPermissions(2) && !var0.getUUID().equals(ESCORT.get(var1.getUUID()))) {
            return "Арестованного ведёт другой.";
         } else {
            stopEscort(var1.getUUID(), true);
            return null;
         }
      } else if (!isCuffed(var1.getUUID())) {
         return "Сначала наденьте на игрока наручники.";
      } else if (!var1.isSpectator() && var1.isAlive()) {
         if (var0.distanceToSqr(var1) > config.reachBlocks * config.reachBlocks) {
            return "Игрок слишком далеко.";
         } else {
            ESCORT.put(var1.getUUID(), var0.getUUID());
            FLPVKpzVehicles.release(var1);
            sendEscort(var1, var0.getId());
            var1.sendSystemMessage(Component.literal("§7[КПЗ] §cВас ведёт под конвоем §f" + var0.getGameProfile().getName() + "§c."));
            var0.sendSystemMessage(Component.literal("§7[КПЗ] §fВы ведёте §e" + var1.getGameProfile().getName() + "§f. Ещё раз «Конвой» - отпустить."));
            FLPVFactionLog.record(FLPVTeams.teamOf(var0), FLPVFactionLog.Kind.CUFF, var0.getGameProfile().getName(), var1.getGameProfile().getName(), "повёл под конвоем");
            return null;
         }
      } else {
         return "Цель недоступна.";
      }
   }

   public static void stopEscort(UUID var0, boolean var1) {
      UUID var2 = ESCORT.remove(var0);
      if (var2 != null) {
         MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
         if (var3 != null) {
            ServerPlayer var4 = var3.getPlayerList().getPlayer(var0);
            if (var4 != null) {
               sendEscort(var4, -1);
            }

            if (var1) {
               ServerPlayer var5 = var3.getPlayerList().getPlayer(var2);
               if (var4 != null) {
                  var4.sendSystemMessage(Component.literal("§7[КПЗ] §fКонвой снят: вы стоите на месте."));
               }

               if (var5 != null) {
                  var5.sendSystemMessage(Component.literal("§7[КПЗ] §fВы отпустили " + (var4 == null ? "арестованного" : var4.getGameProfile().getName()) + "."));
               }
            }
         }
      }
   }

   static void sendEscort(ServerPlayer var0, int var1) {
      FLPVApps.send(var0, "kpz", 4, var1x -> var1x.writeVarInt(var1));
   }

   public static void tickBound(MinecraftServer var0) {
      if (!CUFFED.isEmpty() || !ESCORT.isEmpty()) {
         ArrayList<UUID> var1;
         synchronized (FLPVKpz.class) {
            var1 = new ArrayList<>(CUFFED);
         }

         boolean var21 = tickCounter % 10 == 0;
         if (tickCounter % 20 == 0) {
            FLPVCuffHold.keep(var1);
         }

         for (UUID var4 : var1) {
            ServerPlayer var5 = var0.getPlayerList().getPlayer(var4);
            if (var5 != null && !PRISONERS.containsKey(var4)) {
               if (var21 && !FLPVCuffLadder.climbing(var5)) {
                  var5.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 60, false, false, false));
               }

               if (var5.isSprinting()) {
                  var5.setSprinting(false);
               }

               FLPVCuffHold.tick(var5, ESCORT.containsKey(var4), tickCounter % 20 == 0);
            }
         }

         for (Entry var23 : new ArrayList<>(ESCORT.entrySet())) {
            ServerPlayer var24 = var0.getPlayerList().getPlayer((UUID)var23.getKey());
            ServerPlayer var6 = var0.getPlayerList().getPlayer((UUID)var23.getValue());
            if (var24 == null
               || var6 == null
               || !var24.isAlive()
               || !var6.isAlive()
               || !isCuffed((UUID)var23.getKey())
               || isJailed((UUID)var23.getKey())
               || var24.level() != var6.level()) {
               ESCORT.remove(var23.getKey());
               if (var24 != null) {
                  sendEscort(var24, -1);
               }
            } else if (!var24.isPassenger()) {
               Vec3 var7 = var6.getLookAngle();
               double var8 = Math.hypot(var7.x, var7.z);
               double var10 = var8 < 0.001 ? 0.0 : var7.x / var8;
               double var12 = var8 < 0.001 ? 1.0 : var7.z / var8;
               double var14 = var6.getX() + var10 * 1.7;
               double var16 = var6.getZ() + var12 * 1.7;
               double var18 = Math.hypot(var6.getX() - var24.getX(), var6.getZ() - var24.getZ());
               if (var18 > 14.0) {
                  var24.teleportTo((ServerLevel)var6.level(), var14, var6.getY(), var16, var24.getYRot(), var24.getXRot());
               } else if (!FLPVCuffLadder.escortClimb(var24, var6) && tickCounter % 40 == 0) {
                  sendEscort(var24, var6.getId());
               }
            }
         }
      }
   }

   public static String jail(ServerPlayer var0, ServerPlayer var1, int var2, String var3) {
      FLPVBlanks.Blank var4 = new FLPVBlanks.Blank();
      var4.reason = FLPVBlanks.clean(var3, 80).isEmpty() ? "Без указания причины" : var3;
      return jail(var0, var1, var2, var4);
   }

   public static String jail(ServerPlayer var0, ServerPlayer var1, int var2, FLPVBlanks.Blank var3) {
      ensureLoaded();
      boolean var4 = !canJail(var0) && FLPVOrgs.pmcLeaderOver(var0, var1.getUUID());
      if (!canJail(var0) && !var4) {
         return "Сажать в КПЗ может только военная полиция (ВП).";
      } else if (var0 == var1) {
         return "Себя в КПЗ посадить нельзя.";
      } else if (var1.isSpectator() || !var1.isAlive()) {
         return "Цель недоступна.";
      } else if (!isCuffed(var1.getUUID())) {
         return "Сначала наденьте на игрока наручники.";
      } else if (isJailed(var1.getUUID())) {
         return "Игрок уже в КПЗ.";
      } else if (var0.distanceToSqr(var1) > config.reachBlocks * config.reachBlocks) {
         return "Игрок слишком далеко.";
      } else if (var2 >= 1 && var2 <= config.maxMinutes) {
         FLPVTeam var5 = jailSide(var0, var1);
         FLPVKpz.Side var6 = var4 ? config.pmc : side(var5);
         if (var4 && !var6.cell.isSet()) {
            return "КПЗ ЧВК ещё не настроена: оператор ставит камеру командой /fp kpz set pmc.";
         } else if (!var6.cell.isSet()) {
            return "КПЗ стороны «" + var5.label() + "» ещё не настроена (/fp kpz set).";
         } else {
            String var7 = FLPVBlanks.clean(var3 == null ? "" : var3.reason, 120);
            if (var7.isEmpty()) {
               return "Заполните причину задержания в бланке.";
            } else {
               String var8 = FLPVBlanks.clean(var3.article, 60);
               String var9 = var8.isEmpty() ? var7 : var7 + " (" + var8 + ")";
               String var10 = var9.length() > 100 ? var9.substring(0, 100) : var9;
               String var11 = var1.getGameProfile().getName();
               String var12 = var0.getGameProfile().getName();
               FLPVBlanks.Blank var13 = new FLPVBlanks.Blank();
               var13.kind = 0;
               var13.subject = var11;
               String var14 = FLPVBlanks.clean(var3.subjectWritten, 40);
               var13.subjectWritten = var14.isEmpty() ? var11 : var14;
               var13.officer = var12;
               String var15 = FLPVBlanks.clean(var3.officerWritten, 40);
               var13.officerWritten = var15.isEmpty() ? var12 : var15;
               var13.reason = var7;
               var13.article = var8;
               var13.notes = FLPVBlanks.clean(var3.notes, 200);
               var13.minutes = var2;
               return imprison(var0.server, var12, var1, var2, var5, var6, var13, var10, var4 ? "pmc" : "");
            }
         }
      } else {
         return "Срок: от 1 до " + config.maxMinutes + " минут.";
      }
   }

   private static String imprison(
      MinecraftServer var0, String var1, ServerPlayer var2, int var3, FLPVTeam var4, FLPVKpz.Side var5, FLPVBlanks.Blank var6, String var7, String var8
   ) {
      try {
         stash(var2);
      } catch (IOException var13) {
         FLPV.LOGGER.error("KPZ: cannot keep the things of {}", var2.getGameProfile().getName(), var13);
         return "Не удалось сохранить вещи арестованного: арест отменён.";
      }

      FLPVKpz.Prisoner var9 = new FLPVKpz.Prisoner();
      var9.uuid = var2.getUUID().toString();
      var9.name = var2.getGameProfile().getName();
      var9.team = var4.configName();
      var9.secondsTotal = var3 * 60L;
      var9.secondsLeft = var9.secondsTotal;
      var9.reason = var7;
      var9.by = var1;
      var9.since = now();
      var9.zone = var8;
      FLPVGunKeep.beforeWipe(var2);
      FLPVIdentityLog.inventory(var2, "КПЗ: изъято при посадке");
      var2.getInventory().clearContent();
      var2.inventoryMenu.broadcastChanges();
      ESCORT.remove(var2.getUUID());
      synchronized (FLPVKpz.class) {
         CUFFED.remove(var2.getUUID());
         PRISONERS.put(var2.getUUID(), var9);
         saveState();
      }

      ACTIVE.put(var2.getUUID(), now());
      teleportTo(var2, var5.cell);
      syncCuffed(var0);
      sendMine(var2, var9);
      FLPVApps.send(var2, "kpz", 3, var3x -> {
         var3x.writeUtf("ВЫ ЗАКЛЮЧЕНЫ В КПЗ", 60);
         var3x.writeInt(var3);
         var3x.writeUtf(var7, 100);
         var3x.writeUtf(var9.by, 32);
      });
      var2.sendSystemMessage(Component.literal("§c[КПЗ] Вы были заключены на §e" + var3 + " мин. §cпо причине: §f" + var7 + " §7(" + var9.by + ")"));
      FLPVBlanks.Blank var14 = FLPVBlanks.record(var4, var6);
      FLPVServiceRecord.add(var2.getUUID(), "Арест, " + var3 + " мин.: " + var7, var9.by);
      FLPVFactionLog.record(var4, FLPVFactionLog.Kind.JAIL, var9.by, var9.name, (var14 == null ? "" : "бланк №" + var14.id + ": ") + var3 + " мин.: " + var7);
      FLPVActionLog.log(var9.by, var9.name, "посадил в КПЗ", FLPVFines.describe(var6));
      return null;
   }

   public static String adminJail(MinecraftServer var0, String var1, ServerPlayer var2, int var3, String var4) {
      ensureLoaded();
      if (var2 == null || var2.isSpectator() || !var2.isAlive()) {
         return "Игрок недоступен (наблюдатель или мёртв).";
      } else if (isJailed(var2.getUUID())) {
         return "Игрок уже в КПЗ (освободить: /unjail " + var2.getGameProfile().getName() + ").";
      } else if (var3 >= 1 && var3 <= 10080) {
         FLPVTeam var5 = FLPVTeams.teamOf(var2);
         if (!var5.isPlayable()) {
            return "Игрок не состоит в стороне: КПЗ определить нельзя.";
         } else {
            FLPVKpz.Side var6 = side(var5);
            if (!var6.cell.isSet()) {
               return "КПЗ стороны «" + var5.label() + "» ещё не настроена (/fp kpz set " + var5.configName() + ").";
            } else {
               String var7 = FLPVBlanks.clean(var4, 120);
               if (var7.isEmpty()) {
                  return "Укажите причину.";
               } else {
                  String var8 = var7.length() > 100 ? var7.substring(0, 100) : var7;
                  String var9 = var2.getGameProfile().getName();
                  FLPVBlanks.Blank var10 = new FLPVBlanks.Blank();
                  var10.kind = 0;
                  var10.subject = var9;
                  var10.subjectWritten = var9;
                  var10.officer = var1;
                  var10.officerWritten = "Администрация";
                  var10.reason = var7;
                  var10.article = "";
                  var10.notes = "/jail администратора";
                  var10.minutes = var3;
                  synchronized (FLPVKpz.class) {
                     CUFFED.remove(var2.getUUID());
                  }

                  return imprison(var0, var1, var2, var3, var5, var6, var10, var8, "");
               }
            }
         }
      } else {
         return "Срок: от 1 минуты до 7 суток.";
      }
   }

   public static String jailOffline(MinecraftServer var0, String var1, GameProfile var2, int var3, String var4) {
      ensureLoaded();
      ServerPlayer var5 = var0.getPlayerList().getPlayer(var2.getId());
      if (var5 != null) {
         String var11 = adminJail(var0, var1, var5, var3, var4);
         if (var11 == null) {
            forgetAwaited(var2.getId());
            announce(var0, var1, var2.getName(), var3, var4);
         }

         return var11;
      } else {
         FLPVKpz.Prisoner var6 = prisoner(var2.getId());
         if (var6 != null && var6.freed.isEmpty()) {
            return "Игрок уже в КПЗ (освободить: /unjail " + var2.getName() + ").";
         } else if (var3 < 1 || var3 > 10080) {
            return "Срок: от 1 минуты до 7 суток.";
         } else if (FLPVBlanks.clean(var4, 120).isEmpty()) {
            return "Укажите причину.";
         } else {
            FLPVKpz.Awaited var7 = new FLPVKpz.Awaited();
            var7.uuid = var2.getId().toString();
            var7.name = var2.getName();
            var7.minutes = var3;
            var7.reason = var4;
            var7.by = var1;
            var7.since = now();
            synchronized (FLPVKpz.class) {
               AWAITED.put(var2.getId(), var7);
               saveState();
            }

            FLPVActionLog.log(var1, var7.name, "КПЗ при входе", termText(var3) + ": " + var4);
            return null;
         }
      }
   }

   public static synchronized boolean awaited(UUID var0) {
      ensureLoaded();
      return AWAITED.containsKey(var0);
   }

   public static boolean forgetAwaited(UUID var0) {
      ensureLoaded();
      synchronized (FLPVKpz.class) {
         if (AWAITED.remove(var0) == null) {
            return false;
         } else {
            saveState();
            return true;
         }
      }
   }

   private static void seizeAwaited(MinecraftServer var0) {
      ArrayList<FLPVKpz.Awaited> var1;
      synchronized (FLPVKpz.class) {
         if (AWAITED.isEmpty()) {
            return;
         }

         var1 = new ArrayList<>(AWAITED.values());
      }

      for (FLPVKpz.Awaited var3 : var1) {
         UUID var4 = UUID.fromString(var3.uuid);
         ServerPlayer var5 = var0.getPlayerList().getPlayer(var4);
         if (var5 == null) {
            var3.told = null;
         }

         if (var5 != null && var5.tickCount >= 200 && var5.isAlive() && FLPVAuthStorage.isAuthenticated(var4)) {
            String var6 = adminJail(var0, var3.by, var5, var3.minutes, var3.reason);
            if (var6 != null) {
               if (!var6.equals(var3.told)) {
                  FLPVModeration.toAdmins(
                     var0, "§c[КПЗ] §e" + var3.name + "§f зашёл, но посадить его сейчас нельзя: " + var6 + " §7Срок ждёт, отменить: /unjail " + var3.name
                  );
               }

               var3.told = var6;
            } else {
               forgetAwaited(var4);
               announce(var0, var3.by, var3.name, var3.minutes, var3.reason);
            }
         }
      }
   }

   private static void announce(MinecraftServer var0, String var1, String var2, int var3, String var4) {
      var0.getPlayerList()
         .broadcastSystemMessage(
            Component.literal(
               "§c[КПЗ] §fАдминистратор §e"
                  + var1
                  + " §fпосадил §e"
                  + var2
                  + " §fв КПЗ на §e"
                  + termText(var3)
                  + " §fПричина: §7"
                  + FLPVBlanks.clean(var4, 120)
            ),
            false
         );
   }

   public static int parseTerm(String var0) {
      if (var0 == null) {
         return -1;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         if (var1.isEmpty()) {
            return -1;
         } else {
            short var2 = 1;
            char var3 = var1.charAt(var1.length() - 1);
            if (!Character.isDigit(var3)) {
               var2 = switch (var3) {
                  case 'd', 'д' -> 1440;
                  case 'h', 'ч' -> 60;
                  case 'm', 'м' -> 1;
                  default -> -1;
               };
               if (var2 < 0) {
                  return -1;
               }

               var1 = var1.substring(0, var1.length() - 1);
            }

            try {
               long var4 = Long.parseLong(var1) * var2;
               return var4 > 0L && var4 <= 2147483647L ? (int)var4 : -1;
            } catch (NumberFormatException var6) {
               return -1;
            }
         }
      }
   }

   private static String termText(int var0) {
      if (var0 % 1440 == 0) {
         return var0 / 1440 + " сут.";
      } else {
         return var0 % 60 == 0 ? var0 / 60 + " ч." : var0 + " мин.";
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("jail").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.argument("player", EntityArgument.player())
                     .then(
                        Commands.argument("time", StringArgumentType.word())
                           .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(var0x -> {
                              CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
                              ServerPlayer var2 = EntityArgument.getPlayer(var0x, "player");
                              int var3 = parseTerm(StringArgumentType.getString(var0x, "time"));
                              if (var3 < 0) {
                                 var1.sendFailure(Component.literal("Время: число минут или 30m / 2h / 1d (30м / 2ч / 1д)."));
                                 return 0;
                              } else {
                                 String var4 = StringArgumentType.getString(var0x, "reason");
                                 String var5 = var1.getTextName();
                                 String var6 = adminJail(var1.getServer(), var5, var2, var3, var4);
                                 if (var6 != null) {
                                    var1.sendFailure(Component.literal("§c[КПЗ] " + var6));
                                    return 0;
                                 } else {
                                    String var7 = var2.getGameProfile().getName();
                                    announce(var1.getServer(), var5, var7, var3, var4);
                                    return 1;
                                 }
                              }
                           }))
                     )
               )
         );
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("jailoff").requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> offUsage((CommandSourceStack)var0x.getSource())))
               .then(
                  ((RequiredArgumentBuilder)Commands.argument("player", StringArgumentType.word())
                        .suggests(FLPVModeration.OFFLINE)
                        .executes(var0x -> offUsage((CommandSourceStack)var0x.getSource())))
                     .then(
                        Commands.argument("time_and_reason", StringArgumentType.greedyString())
                           .executes(
                              var0x -> {
                                 CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
                                 String var2 = StringArgumentType.getString(var0x, "time_and_reason").trim();
                                 int var3 = var2.indexOf(32);
                                 int var4 = parseTerm(var3 < 0 ? var2 : var2.substring(0, var3));
                                 String var5 = var3 < 0 ? "" : var2.substring(var3 + 1).trim();
                                 if (var4 >= 0 && !var5.isEmpty()) {
                                    GameProfile var6 = FLPVModeration.known(var1, StringArgumentType.getString(var0x, "player"));
                                    if (var6 == null) {
                                       return 0;
                                    } else {
                                       String var7 = jailOffline(var1.getServer(), var1.getTextName(), var6, var4, var5);
                                       if (var7 != null) {
                                          var1.sendFailure(Component.literal("§c[КПЗ] " + var7));
                                          return 0;
                                       } else {
                                          var1.sendSuccess(
                                             () -> Component.literal(
                                                "§c[КПЗ] §e"
                                                   + var6.getName()
                                                   + (
                                                      awaited(var6.getId())
                                                         ? " §fсядет в КПЗ на §e"
                                                            + termText(var4)
                                                            + " §fпри входе на сервер. Отменить: /unjail "
                                                            + var6.getName()
                                                         : " §fпосажен в КПЗ на §e" + termText(var4)
                                                   )
                                             ),
                                             false
                                          );
                                          return 1;
                                       }
                                    }
                                 } else {
                                    return offUsage(var1);
                                 }
                              }
                           )
                     )
               )
         );
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("unjailoff").requires(var0x -> var0x.hasPermission(2)))
               .then(Commands.argument("player", StringArgumentType.word()).suggests((var0x, var1) -> {
                  synchronized (FLPVKpz.class) {
                     return SharedSuggestionProvider.suggest(AWAITED.values().stream().map(var0xx -> var0xx.name).toList(), var1);
                  }
               }).executes(var0x -> {
                  CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
                  GameProfile var2 = FLPVModeration.known(var1, StringArgumentType.getString(var0x, "player"));
                  if (var2 == null) {
                     return 0;
                  } else if (!forgetAwaited(var2.getId())) {
                     var1.sendFailure(Component.literal("§c[КПЗ] У игрока " + var2.getName() + " нет срока, который ждёт входа."));
                     return 0;
                  } else {
                     FLPVActionLog.log(var1.getTextName(), var2.getName(), "отменил КПЗ при входе", "/unjailoff");
                     var1.sendSuccess(() -> Component.literal("§a[КПЗ] Срок для " + var2.getName() + " отменён."), false);
                     return 1;
                  }
               }))
         );
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("unjail").requires(var0x -> var0x.hasPermission(2)))
               .then(Commands.argument("player", EntityArgument.player()).suggests((var0x, var1) -> {
                  ArrayList var2 = new ArrayList();
                  synchronized (FLPVKpz.class) {
                     for (FLPVKpz.Prisoner var5 : PRISONERS.values()) {
                        var2.add(var5.name);
                     }

                     for (FLPVKpz.Awaited var9 : AWAITED.values()) {
                        var2.add(var9.name);
                     }
                  }

                  return SharedSuggestionProvider.suggest(var2, var1);
               }).executes(FLPVKpz::unjail))
         );
   }

   private static int offUsage(CommandSourceStack var0) {
      var0.sendFailure(Component.literal("Использование: /jailoff <ник> <время> <причина>. Время: 30 / 30m / 2h / 1d."));
      return 0;
   }

   private static int unjail(CommandContext<CommandSourceStack> var0) {
      CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
      String var2 = var1.getTextName();
      String var3 = "Освобождён администратором " + var2 + ".";
      String var4 = "";

      for (ParsedCommandNode var6 : var0.getNodes()) {
         if (var6.getNode().getName().equals("player")) {
            var4 = var6.getRange().get(var0.getInput());
         }
      }

      ServerPlayer var14 = null;

      try {
         var14 = EntityArgument.getPlayer(var0, "player");
      } catch (CommandSyntaxException var12) {
      }

      FLPVKpz.Prisoner var15 = null;
      FLPVKpz.Awaited var7 = null;
      synchronized (FLPVKpz.class) {
         for (FLPVKpz.Prisoner var10 : PRISONERS.values()) {
            if (var14 != null ? var10.uuid.equals(var14.getStringUUID()) : var10.name.equalsIgnoreCase(var4)) {
               var15 = var10;
            }
         }

         for (FLPVKpz.Awaited var19 : AWAITED.values()) {
            if (var14 != null ? var19.uuid.equals(var14.getStringUUID()) : var19.name.equalsIgnoreCase(var4)) {
               var7 = var19;
            }
         }

         if (var7 != null) {
            AWAITED.remove(UUID.fromString(var7.uuid));
         }

         if (var15 != null && var14 == null) {
            var15.freed = var3;
         }

         if (var15 != null || var7 != null) {
            saveState();
         }
      }

      if (var15 == null && var7 == null) {
         var1.sendFailure(Component.literal("§c[КПЗ] Игрок не в КПЗ, и срок его не ждёт."));
         return 0;
      } else {
         if (var15 != null && var14 != null) {
            release(var1.getServer(), var14.getUUID(), var3);
         }

         String var16 = var15 != null ? var15.name : var7.name;
         String var18 = (var15 == null ? "" : (var14 != null ? " освобождён." : " не в сети: выйдет из КПЗ, когда зайдёт."))
            + (var7 == null ? "" : " Срок, который ждал входа (" + termText(var7.minutes) + " от " + var7.by + "), отменён.");
         FLPVActionLog.log(var2, var16, var15 != null ? "выпустил из КПЗ" : "отменил КПЗ при входе", "/unjail");
         var1.sendSuccess(() -> Component.literal("§a[КПЗ] " + var16 + var18), true);
         return 1;
      }
   }

   public static boolean release(MinecraftServer var0, UUID var1, String var2) {
      ensureLoaded();
      FLPVKpz.Prisoner var3;
      synchronized (FLPVKpz.class) {
         var3 = PRISONERS.remove(var1);
         if (var3 == null) {
            return false;
         }

         CUFFED.remove(var1);
         saveState();
      }

      ACTIVE.remove(var1);

      try {
         FLPVUserDataManager.UserData var9 = FLPVUserDataManager.getUserData(var1, var3.name);
         if (var9 != null) {
            var9.kpzSeconds = var9.kpzSeconds + Math.max(0L, Math.min(var3.secondsTotal, var3.secondsTotal - var3.secondsLeft));
            var9.kpzCount++;
            FLPVUserDataManager.saveUserData(var1, var9);
         }
      } catch (Throwable var7) {
         FLPV.LOGGER.warn("KPZ: cannot count the time served of {}: {}", var3.name, var7.toString());
      }

      FLPVDossier.served(var0, var1, var3.name, var3.secondsTotal - var3.secondsLeft, var3.secondsTotal);
      ServerPlayer var10 = var0.getPlayerList().getPlayer(var1);
      FLPVTeam var5 = FLPVTeam.parse(var3.team);
      if (var10 != null) {
         unstash(var10);
         FLPVKpz.Side var6 = zoneOf(var3);
         if (var6.exit.isSet()) {
            teleportTo(var10, var6.exit);
         }

         FLPVApps.send(var10, "kpz", 2, var0x -> var0x.writeBoolean(false));
         FLPVApps.send(var10, "kpz", 3, var1x -> {
            var1x.writeUtf("ВЫ СНОВА НА СВОБОДЕ!", 60);
            var1x.writeInt(0);
            var1x.writeUtf(var2, 100);
            var1x.writeUtf("", 32);
         });
         var10.sendSystemMessage(Component.literal("§a[КПЗ] Вы снова на свободе! " + var2));
      }

      FLPVFactionLog.record(var5, FLPVFactionLog.Kind.RELEASE, "КПЗ", var3.name, var2);
      syncCuffed(var0);
      return true;
   }

   private static void sendMine(ServerPlayer var0, FLPVKpz.Prisoner var1) {
      FLPVApps.send(var0, "kpz", 2, var1x -> {
         var1x.writeBoolean(true);
         var1x.writeInt((int)Math.min(2147483647L, var1.secondsLeft));
         var1x.writeInt((int)Math.min(2147483647L, var1.secondsTotal));
         var1x.writeUtf(var1.reason, 100);
         var1x.writeUtf(var1.by, 32);
         var1x.writeUtf("pmc".equals(var1.zone) ? "ЧВК" : FLPVTeam.parse(var1.team).label(), 40);
      });
   }

   public static void syncCuffed(MinecraftServer var0) {
      ArrayList var1;
      synchronized (FLPVKpz.class) {
         var1 = new ArrayList<>(CUFFED);
      }

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         sendCuffedTo(var3, var1);
      }
   }

   private static void sendCuffedTo(ServerPlayer var0, List<UUID> var1) {
      FLPVApps.send(var0, "kpz", 1, var1x -> {
         var1x.writeVarInt(var1.size());

         for (UUID var3 : var1) {
            var1x.writeUUID(var3);
         }
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      ensureLoaded();
      switch (var1) {
         case 1:
            if (isJailed(var0.getUUID())) {
               ACTIVE.put(var0.getUUID(), now());
            }
            break;
         case 2:
            int var3 = var2.readInt();
            int var4 = var2.readInt();
            String var5 = var2.readUtf(120);
            if (!(var0.level().getEntity(var3) instanceof ServerPlayer var7)) {
               var0.sendSystemMessage(Component.literal("§c[КПЗ] Цель не найдена."));
               return;
            }

            String var8 = jail(var0, var7, var4, var5);
            if (var8 != null) {
               var0.sendSystemMessage(Component.literal("§c[КПЗ] " + var8));
            } else {
               var0.sendSystemMessage(Component.literal("§a[КПЗ] " + var7.getGameProfile().getName() + " заключён на " + var4 + " мин."));
            }
            break;
         case 3:
            FLPVCuffDowned.hold(var0, var2.readVarInt(), var2.readBoolean());
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         tickCounter++;

         try {
            FLPVCuffDowned.tick(var0.getServer());
            tickBound(var0.getServer());
         } catch (Throwable var3) {
            FLPV.LOGGER.error("KPZ bound tick failed", var3);
         }

         if (tickCounter % 20 == 0) {
            try {
               tickSecond(var0.getServer());
            } catch (Throwable var2) {
               FLPV.LOGGER.error("KPZ tick failed", var2);
            }
         }
      }
   }

   public static void tickSecond(MinecraftServer var0) {
      ensureLoaded();
      seizeAwaited(var0);
      if (!PRISONERS.isEmpty()) {
         long var1 = now();
         List<FLPVKpz.Prisoner> var3 = prisoners();
         boolean var4 = false;

         for (FLPVKpz.Prisoner var6 : var3) {
            UUID var7 = UUID.fromString(var6.uuid);
            ServerPlayer var8 = var0.getPlayerList().getPlayer(var7);
            if (var8 != null) {
               if (!var6.freed.isEmpty() && var8.tickCount >= 60 && var8.isAlive()) {
                  release(var0, var7, var6.freed);
               } else {
                  Long var9 = ACTIVE.get(var7);
                  if (var9 != null && var1 - var9 <= 3500L) {
                     var6.secondsLeft = Math.max(0L, var6.secondsLeft - 1L);
                     var4 = true;
                  }

                  if (var6.secondsLeft <= 0L) {
                     release(var0, var7, "Срок вышел: вы освобождены.");
                  } else {
                     FLPVKpz.Side var10 = zoneOf(var6);
                     if (var10.cell.isSet()) {
                        boolean var11 = !var8.level().dimension().location().toString().equals(var10.cell.dim)
                           || Math.hypot(var8.getX() - var10.cell.x, var8.getZ() - var10.cell.z) > var10.radius
                           || Math.abs(var8.getY() - var10.cell.y) > 12.0;
                        if (var11) {
                           teleportTo(var8, var10.cell);
                        }
                     }

                     if (var8.tickCount % 100 < 20) {
                        sendMine(var8, var6);
                     }
                  }
               }
            }
         }

         if (var4 && tickCounter % 600 == 0) {
            saveState();
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         ensureLoaded();
         FLPVKpz.Prisoner var3;
         ArrayList var7;
         synchronized (FLPVKpz.class) {
            var7 = new ArrayList<>(CUFFED);
            var3 = PRISONERS.get(var1.getUUID());
         }

         sendCuffedTo(var1, var7);
         if (var3 != null) {
            ACTIVE.put(var1.getUUID(), now());
            sendMine(var1, var3);
            FLPVKpz.Side var8 = zoneOf(var3);
            if (var8.cell.isSet()) {
               teleportTo(var1, var8.cell);
            }
         }

         syncCuffed(var1.server);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         freeOnDeath(var1, "смерть");
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent var0) {
      if (!var0.isEndConquered() && var0.getEntity() instanceof ServerPlayer var1) {
         freeOnDeath(var1, "респавн");
      }
   }

   public static boolean freeOnDeath(ServerPlayer var0, String var1) {
      UUID var2 = var0.getUUID();
      boolean var3;
      synchronized (FLPVKpz.class) {
         var3 = CUFFED.remove(var2);
         if (var3) {
            saveState();
         }
      }

      CUFF_SIDE.remove(var2);
      if (ESCORT.containsKey(var2)) {
         stopEscort(var2, false);
      }

      if (!var3) {
         return false;
      } else {
         FLPV.LOGGER.info("[KPZ] cuffs off {} ({})", var0.getGameProfile().getName(), var1);
         if (var0.server != null) {
            syncCuffed(var0.server);
         }

         return true;
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      FLPVCuffDowned.forget(var1);
      ACTIVE.remove(var1);
      ESCORT.remove(var1);
      ESCORT.values().removeIf(var1::equals);
   }

   private static boolean bound(Player var0) {
      return var0 instanceof ServerPlayer && (isCuffed(var0.getUUID()) || isJailed(var0.getUUID()));
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteract(PlayerInteractEvent var0) {
      if (bound(var0.getEntity())) {
         if (var0.isCancelable()) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(AttackEntityEvent var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onUse(Start var0) {
      if (var0.getEntity() instanceof Player var1 && bound(var1)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onBreak(BreakEvent var0) {
      if (bound(var0.getPlayer())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPlace(EntityPlaceEvent var0) {
      if (var0.getEntity() instanceof Player var1 && bound(var1)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPickup(EntityItemPickupEvent var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onToss(ItemTossEvent var0) {
      if (bound(var0.getPlayer())) {
         var0.setCanceled(true);
         var0.getPlayer().getInventory().add(var0.getEntity().getItem());
      }
   }

   public static boolean handsTied(Player var0) {
      return bound(var0);
   }

   private static FLPVTeam sideOf(String var0) {
      FLPVTeam var1 = FLPVTeam.parse(var0);
      return var1.isPlayable() ? var1 : null;
   }

   private static FLPVKpz.Side zoneArg(String var0) {
      if ("pmc".equalsIgnoreCase(var0)) {
         return config.pmc;
      } else {
         FLPVTeam var1 = sideOf(var0);
         return var1 == null ? null : side(var1);
      }
   }

   private static String zoneLabel(String var0) {
      if ("pmc".equalsIgnoreCase(var0)) {
         return "ЧВК";
      } else {
         FLPVTeam var1 = sideOf(var0);
         return var1 == null ? "?" : var1.label();
      }
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal(var1));
      return 0;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "kpz"
                                 )
                                 .then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource()))))
                              .then(
                                 Commands.literal("set")
                                    .then(
                                       sideArg()
                                          .executes(var0x -> setSpot((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), false))
                                    )
                              ))
                           .then(
                              Commands.literal("exit")
                                 .then(
                                    sideArg()
                                       .executes(var0x -> setSpot((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), true))
                                 )
                           ))
                        .then(
                           Commands.literal("radius")
                              .then(
                                 sideArg()
                                    .then(
                                       Commands.argument("blocks", DoubleArgumentType.doubleArg(3.0, 200.0))
                                          .executes(
                                             var0x -> radius(
                                                (CommandSourceStack)var0x.getSource(),
                                                StringArgumentType.getString(var0x, "side"),
                                                DoubleArgumentType.getDouble(var0x, "blocks")
                                             )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("tp")
                           .then(sideArg().executes(var0x -> tp((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"))))
                     ))
                  .then(
                     Commands.literal("cuff")
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .executes(var0x -> cuffCmd((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), true))
                        )
                  ))
               .then(
                  Commands.literal("uncuff")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .executes(var0x -> cuffCmd((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), false))
                     )
               ))
            .then(
               Commands.literal("release")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(var0x -> releaseCmd((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                  )
            )
      );
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> sideArg() {
      return Commands.argument("side", StringArgumentType.word())
         .suggests((var0, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "pmc"}, var1));
   }

   private static FLPVKpz.Spot here(ServerPlayer var0) {
      FLPVKpz.Spot var1 = new FLPVKpz.Spot();
      var1.dim = var0.level().dimension().location().toString();
      var1.x = var0.getX();
      var1.y = var0.getY();
      var1.z = var0.getZ();
      var1.yaw = var0.getYRot();
      return var1;
   }

   private static int setSpot(CommandSourceStack var0, String var1, boolean var2) {
      ensureLoaded();
      FLPVKpz.Side var3 = zoneArg(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red, blue или pmc (КПЗ ЧВК)");
      } else {
         ServerPlayer var4 = var0.getPlayer();
         if (var4 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте на нужное место");
         } else {
            if (var2) {
               var3.exit = here(var4);
            } else {
               var3.cell = here(var4);
            }

            saveConfig();
            String var5 = zoneLabel(var1);
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(
                     Locale.ROOT, "§a[КПЗ] %s «%s»: %.1f %.1f %.1f", var2 ? "Точка выхода" : "Камера", var5, var4.getX(), var4.getY(), var4.getZ()
                  )
               ),
               true
            );
            return 1;
         }
      }
   }

   private static int radius(CommandSourceStack var0, String var1, double var2) {
      ensureLoaded();
      FLPVKpz.Side var4 = zoneArg(var1);
      if (var4 == null) {
         return fail(var0, "Сторона: red, blue или pmc (КПЗ ЧВК)");
      } else {
         var4.radius = var2;
         saveConfig();
         String var5 = zoneLabel(var1);
         var0.sendSuccess(() -> Component.literal("§a[КПЗ] Радиус камеры «" + var5 + "»: " + var2 + " блоков."), true);
         return 1;
      }
   }

   private static int tp(CommandSourceStack var0, String var1) {
      ensureLoaded();
      FLPVKpz.Side var2 = zoneArg(var1);
      ServerPlayer var3 = var0.getPlayer();
      if (var2 == null || var3 == null) {
         return fail(var0, "Сторона: red, blue или pmc (команду вызывает игрок)");
      } else if (!var2.cell.isSet()) {
         return fail(var0, "Камера этой стороны не задана.");
      } else {
         teleportTo(var3, var2.cell);
         return 1;
      }
   }

   private static int info(CommandSourceStack var0) {
      ensureLoaded();

      for (FLPVTeam var4 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         FLPVKpz.Side var5 = side(var4);
         var0.sendSuccess(
            () -> Component.literal(
               String.format(
                  Locale.ROOT,
                  "§e%s§f: камера %s, выход %s, радиус %.0f",
                  var4.label(),
                  var5.cell.isSet() ? String.format(Locale.ROOT, "%.0f %.0f %.0f", var5.cell.x, var5.cell.y, var5.cell.z) : "не задана",
                  var5.exit.isSet() ? String.format(Locale.ROOT, "%.0f %.0f %.0f", var5.exit.x, var5.exit.y, var5.exit.z) : "не задан",
                  var5.radius
               )
            ),
            false
         );
      }

      FLPVKpz.Side var8 = config.pmc;
      var0.sendSuccess(
         () -> Component.literal(
            String.format(
               Locale.ROOT,
               "§eЧВК§f: камера %s, выход %s, радиус %.0f",
               var8.cell.isSet() ? String.format(Locale.ROOT, "%.0f %.0f %.0f", var8.cell.x, var8.cell.y, var8.cell.z) : "не задана (/fp kpz set pmc)",
               var8.exit.isSet() ? String.format(Locale.ROOT, "%.0f %.0f %.0f", var8.exit.x, var8.exit.y, var8.exit.z) : "не задан",
               var8.radius
            )
         ),
         false
      );
      List<FLPVKpz.Prisoner> var9 = prisoners();
      var0.sendSuccess(() -> Component.literal("§7Сейчас в КПЗ: " + var9.size() + ", максимальный срок " + config.maxMinutes + " мин."), false);

      for (FLPVKpz.Prisoner var12 : var9) {
         var0.sendSuccess(
            () -> Component.literal(
               "§7 - "
                  + var12.name
                  + ": осталось "
                  + var12.secondsLeft / 60L
                  + " мин. ("
                  + var12.reason
                  + ")"
                  + (var12.freed.isEmpty() ? "" : " §aвыйдет, когда зайдёт")
            ),
            false
         );
      }

      ArrayList<FLPVKpz.Awaited> var11;
      synchronized (FLPVKpz.class) {
         var11 = new ArrayList<>(AWAITED.values());
      }

      for (FLPVKpz.Awaited var15 : var11) {
         var0.sendSuccess(
            () -> Component.literal("§7 - ждёт входа " + var15.name + ": " + termText(var15.minutes) + " (" + var15.reason + ", " + var15.by + ")"), false
         );
      }

      return 1;
   }

   private static int cuffCmd(CommandSourceStack var0, ServerPlayer var1, boolean var2) {
      setCuffed(var0.getServer(), var1.getUUID(), var2);
      var0.sendSuccess(() -> Component.literal("§a[КПЗ] " + var1.getGameProfile().getName() + (var2 ? " в наручниках." : " освобождён от наручников.")), true);
      return 1;
   }

   private static int releaseCmd(CommandSourceStack var0, ServerPlayer var1) {
      boolean var2 = release(var0.getServer(), var1.getUUID(), "Администратор освободил вас из КПЗ.");
      if (!var2) {
         return fail(var0, var1.getGameProfile().getName() + " не в КПЗ.");
      } else {
         var0.sendSuccess(() -> Component.literal("§a[КПЗ] " + var1.getGameProfile().getName() + " освобождён."), true);
         return 1;
      }
   }

   public static final class Awaited {
      public String uuid = "";
      public String name = "";
      public int minutes;
      public String reason = "";
      public String by = "";
      public long since;
      private transient String told;
   }

   public static final class Config {
      public FLPVKpz.Side red = new FLPVKpz.Side();
      public FLPVKpz.Side blue = new FLPVKpz.Side();
      public FLPVKpz.Side pmc = new FLPVKpz.Side();
      public int maxMinutes = 120;
      public double reachBlocks = 5.0;
   }

   public static final class Prisoner {
      public String uuid = "";
      public String name = "";
      public String team = "";
      public long secondsLeft;
      public long secondsTotal;
      public String reason = "";
      public String by = "";
      public long since;
      public String zone = "";
      public String freed = "";
   }

   public static final class Side {
      public FLPVKpz.Spot cell = new FLPVKpz.Spot();
      public FLPVKpz.Spot exit = new FLPVKpz.Spot();
      public double radius = 14.0;
   }

   public static final class Spot {
      public String dim = "";
      public double x;
      public double y;
      public double z;
      public float yaw;

      public boolean isSet() {
         return this.dim != null && !this.dim.isEmpty();
      }
   }

   private static final class State {
      List<FLPVKpz.Prisoner> prisoners = new ArrayList<>();
      List<String> cuffed = new ArrayList<>();
      List<FLPVKpz.Awaited> awaited = new ArrayList<>();
   }
}
