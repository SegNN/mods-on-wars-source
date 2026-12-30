package com.flpv.keys;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.ZoneType;
import com.flpv.hangar.FLPVGarageZones;
import com.flpv.hangar.FLPVHangarIv;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.hangar.FLPVHangarVehicles;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVPosts;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.ugon.FLPVUgonka;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import mcinterface1201.BuilderEntityExisting;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packets.instances.PacketEntityKeyChange;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVVehicleKeys {
   public static final ResourceLocation KEY_ITEM = new ResourceLocation("mts", "mts.key");
   public static final String TAG_KEY = "keyUUID";
   public static final String TAG_VEHICLE = "flpvVehicle";
   public static final String TAG_NAME = "flpvVehicleName";
   public static final String SRC_PERSONAL = "personal";
   public static final String SRC_FACTION = "faction";
   public static final String SRC_FACTORY = "factory";
   public static final String SRC_RIDER = "rider";
   public static final String SRC_ADMIN = "admin";
   private static FLPVVehicleKeys.FileState state;
   private static final Map<UUID, FLPVVehicleKeys.Rec> RECS = new ConcurrentHashMap<>();
   private static final Set<UUID> LOCKED = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Long> LAST_USE = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();
   private static final Map<UUID, int[]> BLINKS = new ConcurrentHashMap<>();
   public static boolean testIgnoreOp;
   private static long gameTicks;
   private static final Map<UUID, Long> PICK_LOCKOUT = new ConcurrentHashMap<>();
   private static final ZoneType[] PICK_BANNED_ZONES = new ZoneType[]{
      ZoneType.BASE, ZoneType.CHECKPOINT, ZoneType.SPAWN, ZoneType.DELIVERY_VEHICLE, ZoneType.DELIVERY_AIR, ZoneType.RANGE, ZoneType.TRAINING
   };

   private FLPVVehicleKeys() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("vehicle_keys.json");
   }

   private static synchronized FLPVVehicleKeys.FileState st() {
      if (state == null) {
         FLPVVehicleKeys.FileState var0 = FLPVJson.read(file(), FLPVVehicleKeys.FileState.class);
         if (var0 == null) {
            var0 = new FLPVVehicleKeys.FileState();
         }

         if (var0.config == null) {
            var0.config = new FLPVVehicleKeys.Config();
         }

         if (var0.config.version < 2) {
            var0.config.version = 2;
            var0.config.minRankLevel = 0;
         }

         if (var0.config.version < 3) {
            var0.config.version = 3;
            var0.config.lockpickOpensKeyLock = true;
         }

         if (var0.vehicles == null) {
            var0.vehicles = new ArrayList<>();
         }

         RECS.clear();
         LOCKED.clear();

         for (FLPVVehicleKeys.Rec var2 : var0.vehicles) {
            UUID var3 = var2 == null ? null : FLPVUgonka.uuid(var2.id);
            if (var3 != null) {
               fix(var2);
               RECS.put(var3, var2);
               if (var2.locked) {
                  LOCKED.add(var3);
               }
            }
         }

         state = var0;
      }

      return state;
   }

   private static void fix(FLPVVehicleKeys.Rec var0) {
      if (var0.side == null) {
         var0.side = "";
      }

      if (var0.owner == null) {
         var0.owner = "";
      }

      if (var0.ownerName == null) {
         var0.ownerName = "";
      }

      if (var0.source == null) {
         var0.source = "";
      }

      if (var0.hangarId == null) {
         var0.hangarId = "";
      }

      if (var0.model == null) {
         var0.model = "";
      }

      if (var0.name == null) {
         var0.name = "";
      }

      if (var0.key == null) {
         var0.key = "";
      }
   }

   static synchronized void save() {
      FLPVVehicleKeys.FileState var0 = st();
      var0.vehicles = new ArrayList<>(RECS.values());
      FLPVJson.write(file(), var0, true);
   }

   public static FLPVVehicleKeys.Config config() {
      return st().config;
   }

   public static synchronized void resetForTests() {
      state = new FLPVVehicleKeys.FileState();
      RECS.clear();
      LOCKED.clear();
      LAST_USE.clear();
      TOLD.clear();
      BLINKS.clear();
      PICK_LOCKOUT.clear();
      testIgnoreOp = false;
      save();
   }

   public static void clearUseCooldownForTests() {
      LAST_USE.clear();
      TOLD.clear();
   }

   public static FLPVVehicleKeys.Rec record(UUID var0) {
      st();
      return var0 == null ? null : RECS.get(var0);
   }

   public static FLPVVehicleKeys.Rec recordOf(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         FLPVVehicleKeys.Rec var1 = record(var0.getUUID());
         if (var1 != null) {
            return var1;
         } else {
            Entry var2 = FLPVHangarStore.personalByEntity(var0.getUUID().toString());
            if (var2 == null) {
               return null;
            } else {
               UUID var3 = FLPVUgonka.uuid((String)var2.getKey());
               if (var3 == null) {
                  return null;
               } else {
                  var1 = new FLPVVehicleKeys.Rec();
                  var1.id = var0.getUUID().toString();
                  var1.owner = var3.toString();
                  var1.side = FLPVTeams.teamOf(var3).isPlayable() ? FLPVTeams.teamOf(var3).configName() : "";
                  var1.source = "personal";
                  var1.hangarId = ((FLPVHangarStore.Vehicle)var2.getValue()).id;
                  var1.name = ((FLPVHangarStore.Vehicle)var2.getValue()).name;
                  var1.model = ((FLPVHangarStore.Vehicle)var2.getValue()).sub;
                  var1.since = System.currentTimeMillis();
                  RECS.put(var0.getUUID(), var1);
                  save();
                  return var1;
               }
            }
         }
      }
   }

   public static void calledOut(Entity var0, ServerPlayer var1, FLPVTeam var2, String var3, String var4, String var5) {
      if (var0 != null) {
         try {
            st();
            FLPVVehicleKeys.Rec var6 = new FLPVVehicleKeys.Rec();
            var6.id = var0.getUUID().toString();
            var6.side = var2 != null && var2.isPlayable()
               ? var2.configName()
               : (var1 != null && FLPVTeams.teamOf(var1).isPlayable() ? FLPVTeams.teamOf(var1).configName() : "");
            var6.owner = var1 == null ? "" : var1.getUUID().toString();
            var6.ownerName = var1 == null ? "" : var1.getGameProfile().getName();
            var6.source = var3 == null ? "" : var3;
            var6.hangarId = var5 == null ? "" : var5;
            var6.model = modelOf(var0);
            var6.name = var4 != null && !var4.isBlank() ? var4 : nameOf(var0, var6.model);
            var6.since = System.currentTimeMillis();
            RECS.put(var0.getUUID(), var6);
            save();
         } catch (Throwable var7) {
            FLPV.LOGGER.warn("Keys: cannot record a called vehicle: {}", var7.toString());
         }
      }
   }

   public static void claim(Entity var0, ServerPlayer var1) {
      if (var0 != null && var1 != null) {
         st();
         if (!RECS.containsKey(var0.getUUID()) && !FLPVUgonka.isUgonkaCar(var0.getUUID())) {
            FLPVTeam var2 = FLPVTeams.teamOf(var1);
            if (var2.isPlayable()) {
               if (FLPVHangarStore.personalByEntity(var0.getUUID().toString()) != null) {
                  recordOf(var0);
               } else {
                  FLPVVehicleKeys.Rec var3 = new FLPVVehicleKeys.Rec();
                  var3.id = var0.getUUID().toString();
                  var3.side = var2.configName();
                  var3.source = "rider";
                  var3.model = modelOf(var0);
                  var3.name = nameOf(var0, var3.model);
                  var3.since = System.currentTimeMillis();
                  RECS.put(var0.getUUID(), var3);
                  save();
               }
            }
         }
      }
   }

   public static void storedInHangar(Entity var0) {
      if (var0 != null) {
         forget(var0.getUUID());
      }
   }

   public static synchronized void forget(UUID var0) {
      if (var0 != null) {
         st();
         boolean var1 = RECS.remove(var0) != null;
         var1 |= LOCKED.remove(var0);
         BLINKS.remove(var0);
         if (var1) {
            save();
         }
      }
   }

   public static boolean isKey(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return KEY_ITEM.equals(var1);
      } else {
         return false;
      }
   }

   public static ItemStack newKey() {
      Item var0 = (Item)ForgeRegistries.ITEMS.getValue(KEY_ITEM);
      return var0 != null && var0 != Items.AIR ? new ItemStack(var0) : null;
   }

   public static UUID keyIdOf(ItemStack var0) {
      CompoundTag var1 = var0 == null ? null : var0.getTag();
      return var1 == null ? null : FLPVUgonka.uuid(var1.getString("keyUUID"));
   }

   public static UUID vehicleOfKey(ItemStack var0) {
      CompoundTag var1 = var0 == null ? null : var0.getTag();
      return var1 == null ? null : FLPVUgonka.uuid(var1.getString("flpvVehicle"));
   }

   public static void blank(ItemStack var0) {
      CompoundTag var1 = var0.getTag();
      if (var1 != null) {
         var1.remove("keyUUID");
         var1.remove("flpvVehicle");
         var1.remove("flpvVehicleName");
         var0.resetHoverName();
         if (var1.isEmpty()) {
            var0.setTag(null);
         }
      }
   }

   private static void write(ItemStack var0, UUID var1, UUID var2, String var3) {
      CompoundTag var4 = var0.getOrCreateTag();
      var4.putString("keyUUID", var1.toString());
      var4.putString("flpvVehicle", var2.toString());
      var4.putString("flpvVehicleName", var3);
      var0.setHoverName(Component.literal("§eКлюч: " + var3 + " §7· " + shortId(var1)).withStyle(var0x -> var0x.withItalic(false)));
   }

   public static String shortId(UUID var0) {
      return var0 == null ? "" : var0.toString().substring(0, 4).toUpperCase(Locale.ROOT);
   }

   public static Entity vehicleOf(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Entity var1 = IvfFleet.vehicleOf(var0);
            if (var1 != null) {
               return var1;
            }
         } catch (Throwable var3) {
         }

         try {
            if (FLPVHangarIv.vehicleOf(var0) != null) {
               return var0;
            }

            Entity var4 = var0.getRootVehicle();
            if (var4 != null && var4 != var0 && FLPVHangarIv.vehicleOf(var4) != null) {
               return var4;
            }
         } catch (Throwable var2) {
         }

         return null;
      }
   }

   private static EntityVehicleF_Physics iv(Entity var0) {
      try {
         return FLPVHangarIv.vehicleOf(var0);
      } catch (Throwable var2) {
         return null;
      }
   }

   static String modelOf(Entity var0) {
      String var1 = IvfFleet.modelId(var0);
      if (var1 != null && !var1.isBlank()) {
         return var1;
      } else {
         EntityVehicleF_Physics var2 = iv(var0);

         try {
            return var2 != null && var2.definition != null ? ((JSONVehicle)var2.definition).packID + ":" + ((JSONVehicle)var2.definition).systemName : "";
         } catch (Throwable var4) {
            return "";
         }
      }
   }

   static String nameOf(Entity var0, String var1) {
      IvfFleetList.Model var2 = IvfFleetList.get(var1);
      if (var2 != null) {
         return clip(var2.name());
      } else {
         EntityVehicleF_Physics var3 = iv(var0);
         if (var3 != null) {
            try {
               return clip(((JSONVehicle)var3.definition).general.name);
            } catch (Throwable var5) {
            }
         }

         String var4 = IvfFleet.name(var1);
         return clip(var4 != null && !var4.isBlank() ? var4 : "техника");
      }
   }

   private static String clip(String var0) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > 40 ? var0.substring(0, 40) : var0;
      }
   }

   public static String boundKey(Entity var0) {
      EntityVehicleF_Physics var1 = iv(var0);
      if (var1 != null) {
         try {
            return var1.keyUUID == null ? "" : var1.keyUUID.toString();
         } catch (Throwable var3) {
         }
      }

      FLPVVehicleKeys.Rec var2 = record(var0.getUUID());
      return var2 == null ? "" : var2.key;
   }

   public static boolean isLocked(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         EntityVehicleF_Physics var1 = iv(var0);
         if (var1 != null) {
            try {
               return var1.lockedVar.isActive;
            } catch (Throwable var3) {
               return false;
            }
         } else {
            st();
            return LOCKED.contains(var0.getUUID());
         }
      }
   }

   public static Entity lockedVehicleOf(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         st();
         if (LOCKED.isEmpty()) {
            return null;
         } else if (LOCKED.contains(var0.getUUID())) {
            return var0;
         } else {
            Entity var1 = var0.getRootVehicle();
            if (var1 != null && var1 != var0 && LOCKED.contains(var1.getUUID())) {
               return var1;
            } else {
               Entity var2 = IvfFleet.vehicleOf(var0);
               return var2 != null && LOCKED.contains(var2.getUUID()) ? var2 : null;
            }
         }
      }
   }

   public static List<UUID> lockedIds() {
      st();
      return new ArrayList<>(LOCKED);
   }

   private static String pickBanAt(Entity var0) {
      if (FLPVSpawnZone.inZone(var0)) {
         return "зона спавна";
      } else {
         String var1 = var0.level().dimension().location().toString();
         double var2 = var0.getX();
         double var4 = var0.getY();
         double var6 = var0.getZ();
         List var8 = FLPVAreas.allAt(var1, var2, var4, var6);
         if (!var8.isEmpty()) {
            FLPVAreas.Kind var14 = ((FLPVAreas.Area)var8.get(0)).kind();
            return var14 == FLPVAreas.Kind.BASE ? "территория базы" : (var14 == FLPVAreas.Kind.CHECKPOINT ? "территория КПП" : "закрытая зона");
         } else {
            for (FLPVGarageZones.Zone var10 : FLPVGarageZones.all()) {
               if (var10.dim.equals(var1) && var10.contains(var2, var4, var6)) {
                  return "ангар";
               }
            }

            for (ZoneType var12 : PICK_BANNED_ZONES) {
               if (FLPVZones.isEntityInZoneType(var0, var12)) {
                  return "зона «" + var12.label() + "»";
               }
            }

            return null;
         }
      }
   }

   public static String enemyPickRefusal(ServerPlayer var0, Entity var1) {
      if (var0 == null || var1 == null || var1.isRemoved()) {
         return "Машины нет.";
      } else if (!config().enabled || !config().lockpickOpensKeyLock || !isLocked(var1)) {
         return "Эта машина не заперта.";
      } else if (IvfFleet.isDestroyed(var1) || IvfFleet.isWreck(var1)) {
         return "Машина разбита.";
      } else if (IvfFleet.isExhibit(var1)) {
         return "Это выставочный образец.";
      } else if (var1.getPassengers().isEmpty() && !IvfFleet.hasOccupants(var1)) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            return "Отмычкой вскрывают технику врага, а вы ни на чьей стороне.";
         } else {
            FLPVVehicleKeys.Rec var3 = recordOf(var1);
            FLPVTeam var4 = var3 == null ? FLPVTeam.NONE : var3.team();
            if (!var4.isPlayable()) {
               return "Чья эта машина, неизвестно: отмычкой её не вскрыть.";
            } else if (var4 == var2) {
               return "Это машина вашей стороны: её открывает только ключ.";
            } else {
               String var5 = pickBanAt(var1);
               if (var5 == null) {
                  var5 = pickBanAt(var0);
               }

               if (var5 != null) {
                  return "Здесь замок не вскрыть: " + var5 + ".";
               } else {
                  Long var6 = PICK_LOCKOUT.get(var1.getUUID());
                  long var7 = System.currentTimeMillis();
                  return var6 != null && var7 < var6
                     ? "Замок этой машины только что вскрывали: подождите " + Math.max(1L, (var6 - var7 + 999L) / 1000L) + " с."
                     : null;
               }
            }
         }
      } else {
         return "В машине кто-то есть: замок не вскрыть.";
      }
   }

   public static void pickedByEnemy(ServerPlayer var0, Entity var1) {
      FLPVVehicleKeys.Rec var2 = recordOf(var1);
      setLocked(var1, false, null);
      int var3 = Math.max(0, FLPVUgonka.config().alarmTicks);
      if (var3 > 0) {
         blink(var1, var3);
      }

      PICK_LOCKOUT.put(var1.getUUID(), System.currentTimeMillis() + Math.max(0, config().enemyPickVehicleLockSeconds) * 1000L);
      String var4 = var2 != null && !var2.name.isBlank() ? var2.name : nameOf(var1, modelOf(var1));
      String var5 = (int)var1.getX() + " " + (int)var1.getZ();
      FLPVTeam var6 = var2 == null ? FLPVTeam.NONE : var2.team();
      UUID var7 = var2 == null ? null : var2.ownerId();
      MinecraftServer var8 = var0.getServer();
      if (var8 != null) {
         for (ServerPlayer var10 : var8.getPlayerList().getPlayers()) {
            if (var10 != var0) {
               if (var10.getUUID().equals(var7)) {
                  var10.sendSystemMessage(Component.literal("§c[Ключ] Вашу машину «" + var4 + "» вскрыли отмычкой! §7Она у " + var5 + " (x z), замок открыт."));
               } else if (var6.isPlayable() && FLPVTeams.teamOf(var10) == var6) {
                  var10.sendSystemMessage(Component.literal("§6[Угонка] §cВраг вскрыл замок машины «" + var4 + "» у " + var5 + " (x z)."));
               }
            }
         }
      }

      var0.sendSystemMessage(Component.literal("§a[Угонка] Замок вскрыт! §eСработала сигнализация, хозяин и его сторона предупреждены: уезжайте."));
      FLPVActionLog.log(
         var0.getGameProfile().getName(),
         "Угонка",
         "вскрыл замок машины игрока",
         var4 + " (" + var6.label() + (var2 != null && !var2.ownerName.isBlank() ? ", хозяин " + var2.ownerName : "") + ") у " + var5
      );
   }

   private static boolean op(ServerPlayer var0) {
      return var0 != null && !testIgnoreOp && var0.hasPermissions(2);
   }

   public static String rankRefusal(ServerPlayer var0) {
      if (var0 == null || op(var0)) {
         return null;
      } else if (FLPVPosts.highPost(var0.getUUID())) {
         return null;
      } else {
         int var1 = Math.max(0, config().minRankLevel);
         return FLPVLevels.getRankLevel(var0.getUUID()) >= var1
            ? null
            : "Ключом от техники пользуются со звания «" + FLPVRanks.Rank.byLevel(var1).getDisplayName() + "»; лидеры и командиры — сразу.";
      }
   }

   public static String bindRefusal(ServerPlayer var0, Entity var1) {
      if (var0 == null || var1 == null || var1.isRemoved()) {
         return "Машины нет.";
      } else if (IvfFleet.isDestroyed(var1) || IvfFleet.isWreck(var1)) {
         return "Машина разбита.";
      } else if (!boundKey(var1).isEmpty()) {
         return "У этой машины уже есть ключ. Новый привязывают, когда машину завезут в ангар.";
      } else if (op(var0)) {
         return null;
      } else if (FLPVUgonka.isUgonkaCar(var1.getUUID())) {
         return "Угнанную машину к ключу не привязать.";
      } else {
         FLPVVehicleKeys.Rec var2 = recordOf(var1);
         UUID var3 = var2 == null ? null : var2.ownerId();
         if (var3 == null) {
            return "У этой машины нет хозяина: ключ к ней не привязать.";
         } else if (var3.equals(var0.getUUID())) {
            return null;
         } else {
            return !"personal".equals(var2.source)
                  && var2.team().isPlayable()
                  && FLPVTeams.teamOf(var0) == var2.team()
                  && FLPVPosts.highPost(var0.getUUID(), var2.team())
               ? null
               : "Это чужая машина: ключ к ней привязывает только хозяин" + (var2.ownerName.isBlank() ? "." : " (" + var2.ownerName + ").");
         }
      }
   }

   public static FLPVVehicleKeys.Result useKey(ServerPlayer var0, InteractionHand var1, Entity var2) {
      ItemStack var3 = var0.getItemInHand(var1);
      if (!isKey(var3)) {
         return FLPVVehicleKeys.Result.NOT_KEY;
      } else if (!config().enabled) {
         return FLPVVehicleKeys.Result.IGNORED;
      } else {
         String var4 = rankRefusal(var0);
         if (var4 != null) {
            long var15 = var0.serverLevel().getGameTime();
            Long var16 = LAST_USE.get(var0.getUUID());
            if (var16 == null || var15 - var16 < 0L || var15 - var16 >= 6L) {
               tell(var0, "§c[Ключ] " + var4);
            }

            LAST_USE.put(var0.getUUID(), var15);
            return FLPVVehicleKeys.Result.REFUSED;
         } else {
            long var5 = var0.serverLevel().getGameTime();
            Long var7 = LAST_USE.get(var0.getUUID());
            if (var7 != null && var5 - var7 >= 0L && var5 - var7 < 6L) {
               return FLPVVehicleKeys.Result.IGNORED;
            } else {
               LAST_USE.put(var0.getUUID(), var5);
               Entity var8 = var2 == null ? null : vehicleOf(var2);
               UUID var9 = keyIdOf(var3);
               if (var9 == null) {
                  if (var8 == null) {
                     if (var2 == null) {
                        tell(var0, "§7[Ключ] Ключ пустой: нажмите ПКМ по своей машине, чтобы привязать его.");
                     }

                     return FLPVVehicleKeys.Result.NO_VEHICLE;
                  } else {
                     return bind(var0, var1, var3, var8);
                  }
               } else {
                  UUID var10 = vehicleOfKey(var3);
                  if (var8 == null) {
                     Entity var11 = vehicleOf(var0.getVehicle());
                     if (var11 != null) {
                        var8 = var11;
                     } else if (var10 != null) {
                        Entity var12 = var0.serverLevel().getEntity(var10);
                        if (var12 == null) {
                           var12 = IvfFleet.find(var0.serverLevel(), var10);
                        }

                        double var13 = Math.max(0.0, config().remoteRange);
                        if (var12 != null && !var12.isRemoved() && var12.distanceToSqr(var0) <= var13 * var13) {
                           var8 = var12;
                        } else if (var12 == null && var10 != null && record(var10) == null) {
                           blank(var3);
                           tell(var0, "§e[Ключ] Машины этого ключа больше нет (её завезли в ангар или уничтожили): ключ снова пустой.");
                           return FLPVVehicleKeys.Result.STALE;
                        }
                     }

                     if (var8 == null) {
                        tell(var0, "§7[Ключ] Машина ключа далеко (дальше " + (int)config().remoteRange + " бл.).");
                        return FLPVVehicleKeys.Result.NO_VEHICLE;
                     }
                  }

                  String var17 = boundKey(var8);
                  if (var10 == null || var10.equals(var8.getUUID())) {
                     if (!var9.toString().equals(var17)) {
                        if (var10 != null && var10.equals(var8.getUUID())) {
                           blank(var3);
                           tell(var0, "§e[Ключ] Ключ больше не подходит (машину завозили в ангар): он снова пустой.");
                           return FLPVVehicleKeys.Result.STALE;
                        } else {
                           tell(var0, "§c[Ключ] Ключ не подходит к этой машине.");
                           return FLPVVehicleKeys.Result.OTHER_VEHICLE;
                        }
                     } else {
                        boolean var19 = !isLocked(var8);
                        setLocked(var8, var19, var0);
                        return var19 ? FLPVVehicleKeys.Result.LOCKED : FLPVVehicleKeys.Result.UNLOCKED;
                     }
                  } else if (record(var10) == null) {
                     blank(var3);
                     tell(var0, "§e[Ключ] Машины этого ключа больше нет: ключ снова пустой. Нажмите ещё раз, чтобы привязать его к этой машине.");
                     return FLPVVehicleKeys.Result.STALE;
                  } else {
                     String var18 = var3.getTag() == null ? "" : var3.getTag().getString("flpvVehicleName");
                     tell(var0, "§c[Ключ] Это ключ от другой машины" + (var18.isBlank() ? "." : ": " + var18 + "."));
                     return FLPVVehicleKeys.Result.OTHER_VEHICLE;
                  }
               }
            }
         }
      }
   }

   public static boolean ivKeyClick(ServerPlayer var0, EntityVehicleF_Physics var1, boolean var2) {
      if (config().enabled && isKey(var0.getMainHandItem())) {
         BuilderEntityExisting var3 = FLPVHangarIv.builderOf(var0.serverLevel(), var1, var1.position.x, var1.position.y, var1.position.z);
         if (var3 == null) {
            return false;
         } else {
            UUID var4 = keyIdOf(var0.getMainHandItem());
            if (var4 != null && var2 && !isLocked(var3) && var4.equals(var1.keyUUID)) {
               return false;
            } else {
               useKey(var0, InteractionHand.MAIN_HAND, var3);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static FLPVVehicleKeys.Result bind(ServerPlayer var0, InteractionHand var1, ItemStack var2, Entity var3) {
      String var4 = bindRefusal(var0, var3);
      if (var4 != null) {
         tell(var0, "§c[Ключ] " + var4);
         return FLPVVehicleKeys.Result.REFUSED;
      } else {
         FLPVVehicleKeys.Rec var5 = recordOf(var3);
         if (var5 == null) {
            calledOut(var3, var0, FLPVTeams.teamOf(var0), "admin", null, "");
            var5 = record(var3.getUUID());
         }

         UUID var6 = UUID.randomUUID();
         String var7 = var5 != null && !var5.name.isBlank() ? var5.name : nameOf(var3, modelOf(var3));
         ItemStack var8 = var2;
         if (var2.getCount() > 1) {
            var8 = var2.copy();
            var8.setCount(1);
            var2.shrink(1);
         }

         write(var8, var6, var3.getUUID(), var7);
         if (var8 != var2 && !var0.getInventory().add(var8)) {
            var0.drop(var8, false);
         }

         if (var5 != null) {
            var5.key = var6.toString();
            save();
         }

         EntityVehicleF_Physics var9 = iv(var3);
         if (var9 != null) {
            try {
               var9.keyUUID = var6;
               InterfaceManager.packetInterface.sendToAllClients(new PacketEntityKeyChange(var9, var6));
            } catch (Throwable var11) {
               FLPV.LOGGER.warn("Keys: cannot set the key of an IV vehicle: {}", var11.toString());
            }
         }

         ServerLevel var10 = var0.serverLevel();
         var10.playSound(null, var3.getX(), var3.getY() + 1.0, var3.getZ(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.2F);
         var10.playSound(null, var3.getX(), var3.getY() + 1.0, var3.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.6F, 1.8F);
         var0.sendSystemMessage(
            Component.literal("§a[Ключ] Ключ привязан к машине «" + var7 + "». §7ПКМ по машине (или в воздухе рядом с ней) — запереть / открыть.")
         );
         FLPVActionLog.log(var0.getGameProfile().getName(), "Ключ", "привязал ключ", var7 + " " + shortId(var6));
         return FLPVVehicleKeys.Result.BOUND;
      }
   }

   public static void setLocked(Entity var0, boolean var1, ServerPlayer var2) {
      st();
      EntityVehicleF_Physics var3 = iv(var0);
      if (var3 != null) {
         try {
            if (var3.lockedVar.isActive != var1) {
               var3.toggleLock();
            }
         } catch (Throwable var6) {
            FLPV.LOGGER.warn("Keys: cannot lock an IV vehicle: {}", var6.toString());
         }
      } else {
         FLPVVehicleKeys.Rec var4 = record(var0.getUUID());
         if (var1) {
            LOCKED.add(var0.getUUID());
         } else {
            LOCKED.remove(var0.getUUID());
         }

         if (var4 == null) {
            var4 = new FLPVVehicleKeys.Rec();
            var4.id = var0.getUUID().toString();
            var4.model = modelOf(var0);
            var4.name = nameOf(var0, var4.model);
            var4.since = System.currentTimeMillis();
            RECS.put(var0.getUUID(), var4);
         }

         var4.locked = var1;
         save();
      }

      if (var0.level() instanceof ServerLevel var7) {
         var7.playSound(
            null, var0.getX(), var0.getY() + 1.0, var0.getZ(), var1 ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 0.7F, 1.6F
         );
      }

      blink(var0, var1 ? config().lockBlinkTicks : config().unlockBlinkTicks);
      if (var2 != null) {
         var2.displayClientMessage(Component.literal(var1 ? "§e\ud83d\udd12 Машина заперта" : "§a\ud83d\udd13 Машина открыта"), true);
      }
   }

   public static void blink(Entity var0, int var1) {
      if (var0 != null && var1 > 0) {
         if (!IvfFleet.alarm(var0, var1)) {
            EntityVehicleF_Physics var2 = iv(var0);
            byte var3 = 0;
            if (var2 != null) {
               try {
                  var2.getOrCreateVariable("left_turn_signal").setActive(true, true);
                  var2.getOrCreateVariable("right_turn_signal").setActive(true, true);
                  var3 = 1;
               } catch (Throwable var5) {
               }
            }

            BLINKS.put(var0.getUUID(), new int[]{var1, var3});
         }
      }
   }

   public static boolean blinking(UUID var0) {
      return var0 != null && BLINKS.containsKey(var0);
   }

   private static void tickBlinks(MinecraftServer var0) {
      if (!BLINKS.isEmpty()) {
         Iterator var1 = BLINKS.entrySet().iterator();

         while (var1.hasNext()) {
            Entry var2 = (Entry)var1.next();
            int[] var3 = (int[])var2.getValue();
            int var4 = --var3[0];
            Entity var5 = null;

            for (ServerLevel var7 : var0.getAllLevels()) {
               var5 = var7.getEntity((UUID)var2.getKey());
               if (var5 != null) {
                  break;
               }
            }

            if (var4 <= 0 || var5 == null) {
               var1.remove();
               if (var3[1] == 1 && var5 != null) {
                  EntityVehicleF_Physics var10 = iv(var5);

                  try {
                     if (var10 != null) {
                        var10.getOrCreateVariable("left_turn_signal").setActive(false, true);
                        var10.getOrCreateVariable("right_turn_signal").setActive(false, true);
                     }
                  } catch (Throwable var8) {
                  }
               }
            } else if (var4 % 10 == 0 && var5.level() instanceof ServerLevel var9) {
               var9.playSound(
                  null, var5.getX(), var5.getY() + 1.0, var5.getZ(), (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.get(), SoundSource.NEUTRAL, 1.5F, 1.6F
               );
            }
         }
      }
   }

   private static void tellLocked(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = TOLD.get(var0.getUUID());
      if (var3 == null || var1 - var3 > 1500L) {
         TOLD.put(var0.getUUID(), var1);
         var0.displayClientMessage(Component.literal("§c\ud83d\udd12 Машина заперта."), true);
      }
   }

   private static void tell(ServerPlayer var0, String var1) {
      var0.displayClientMessage(Component.literal(var1), true);
   }

   private static boolean inside(ServerPlayer var0, Entity var1) {
      Entity var2 = var0.getVehicle();
      return var2 != null && (var2 == var1 || var2.getRootVehicle() == var1 || vehicleOf(var2) == var1);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteract(EntityInteract var0) {
      click(var0, var0.getTarget());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractAt(EntityInteractSpecific var0) {
      click(var0, var0.getTarget());
   }

   public static void click(PlayerInteractEvent var0, Entity var1) {
      try {
         if (var0.getLevel().isClientSide() || !(var0.getEntity() instanceof ServerPlayer var2 && var1 != null)) {
            return;
         }

         boolean var6 = var0.getHand() == InteractionHand.MAIN_HAND && isKey(var2.getMainHandItem());
         st();
         if (!var6 && LOCKED.isEmpty()) {
            return;
         }

         Entity var4 = vehicleOf(var1);
         if (var4 == null) {
            return;
         }

         if (FLPVUgonka.isLocked(var4.getUUID())) {
            return;
         }

         if (var6) {
            var0.setCanceled(true);
            var0.setCancellationResult(InteractionResult.CONSUME);
            useKey(var2, InteractionHand.MAIN_HAND, var4);
            return;
         }

         if (!LOCKED.contains(var4.getUUID()) || inside(var2, var4)) {
            return;
         }

         var0.setCanceled(true);
         var0.setCancellationResult(InteractionResult.CONSUME);
         if (config().lockpickOpensKeyLock && FLPVUgonka.lockpickHand(var2) != null) {
            if (!FLPVUgonka.pickActive(var2.getUUID())) {
               FLPVUgonka.startPick(var2, var4);
            }

            return;
         }

         tellLocked(var2);
      } catch (Throwable var5) {
         FLPV.LOGGER.debug("Keys: click failed: {}", var5.toString());
      }
   }

   @SubscribeEvent
   public static void onUseItem(RightClickItem var0) {
      try {
         if (var0.getLevel().isClientSide() || !(var0.getEntity() instanceof ServerPlayer var1 && var0.getHand() == InteractionHand.MAIN_HAND)) {
            return;
         }

         if (!isKey(var1.getMainHandItem())) {
            return;
         }

         FLPVVehicleKeys.Result var4 = useKey(var1, InteractionHand.MAIN_HAND, null);
         if (var4 != FLPVVehicleKeys.Result.NOT_KEY) {
            var0.setCanceled(true);
            var0.setCancellationResult(InteractionResult.CONSUME);
         }
      } catch (Throwable var3) {
         FLPV.LOGGER.debug("Keys: use failed: {}", var3.toString());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onMount(EntityMountEvent var0) {
      try {
         if (!var0.isMounting() || var0.getLevel().isClientSide() || var0.getEntityBeingMounted() == null) {
            return;
         }

         Entity var1 = lockedVehicleOf(var0.getEntityBeingMounted());
         if (var1 == null) {
            return;
         }

         Entity var2 = var0.getEntityMounting();
         if (var2 instanceof ConvoyBotEntity) {
            return;
         }

         if (var2 != null && var2.getVehicle() != null && (var2.getVehicle() == var1 || var2.getRootVehicle() == var1)) {
            return;
         }

         var0.setCanceled(true);
         if (var2 instanceof ServerPlayer var3 && config().lockpickOpensKeyLock && FLPVUgonka.lockpickHand(var3) != null) {
            if (!FLPVUgonka.pickActive(var3.getUUID())) {
               FLPVUgonka.startPick(var3, var1);
            }

            return;
         }

         if (var2 instanceof ServerPlayer var5) {
            tellLocked(var5);
         }
      } catch (Throwable var4) {
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onMountClaim(EntityMountEvent var0) {
      try {
         if (!(!var0.isCanceled() && var0.isMounting() && !var0.getLevel().isClientSide() && var0.getEntityMounting() instanceof ServerPlayer var1)) {
            return;
         }

         Entity var4 = IvfFleet.vehicleOf(var0.getEntityBeingMounted());
         if (var4 == null || !var4.getPassengers().isEmpty()) {
            return;
         }

         claim(var4, var1);
      } catch (Throwable var3) {
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent var0) {
      try {
         if (var0.getLevel().isClientSide()) {
            return;
         }

         Entity var1 = var0.getEntity();
         if (var1 == null || RECS.isEmpty() || !RECS.containsKey(var1.getUUID())) {
            return;
         }

         RemovalReason var2 = var1.getRemovalReason();
         if (var2 == null || !var2.shouldDestroy()) {
            return;
         }

         forget(var1.getUUID());
      } catch (Throwable var3) {
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         gameTicks++;

         try {
            tickBlinks(var0.getServer());
            if (gameTicks % 5L == 0L) {
               FLPVTrophies.tick(var0.getServer(), System.currentTimeMillis());
            }
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("Keys tick failed: {}", var2.toString());
         }
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      synchronized (FLPVVehicleKeys.class) {
         state = null;
         st();
      }

      BLINKS.clear();
      LAST_USE.clear();
      FLPVTrophies.clear();
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      LAST_USE.remove(var0.getEntity().getUUID());
      TOLD.remove(var0.getEntity().getUUID());
      FLPVTrophies.logout(var0.getEntity().getUUID());
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("keys")
                           .then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource()))))
                        .then(Commands.literal("unbind").executes(var0x -> unbind((CommandSourceStack)var0x.getSource()))))
                     .then(Commands.literal("unlock").executes(var0x -> unlock((CommandSourceStack)var0x.getSource())))
               )
         );
   }

   private static Entity adminTarget(CommandSourceStack var0) {
      ServerPlayer var1 = var0.getPlayer();
      if (var1 == null) {
         return null;
      } else {
         Entity var2 = vehicleOf(var1.getVehicle());
         if (var2 != null) {
            return var2;
         } else {
            FLPVHangarVehicles.Live var3 = FLPVHangarVehicles.nearest(var1.serverLevel(), var1.position(), 8.0);
            return var3 == null ? null : var3.entity();
         }
      }
   }

   private static int info(CommandSourceStack var0) {
      Entity var1 = adminTarget(var0);
      if (var1 == null) {
         var0.sendFailure(Component.literal("§c[Ключ] Сядьте в машину или встаньте рядом (8 блоков)."));
         return 0;
      } else {
         FLPVVehicleKeys.Rec var2 = recordOf(var1);
         String var3 = modelOf(var1);
         FLPVTrophies.Kind var4 = FLPVTrophies.classOf(var1);
         String var5 = "§6[Ключ] §f"
            + nameOf(var1, var3)
            + " §7("
            + var3
            + ")\n§7Сторона: §f"
            + (var2 != null && !var2.side.isBlank() ? var2.team().label() : "—")
            + "§7, хозяин: §f"
            + (var2 != null && !var2.owner.isBlank() ? (var2.ownerName.isBlank() ? var2.owner : var2.ownerName) : "нет")
            + "§7, откуда: §f"
            + (var2 != null && !var2.source.isBlank() ? var2.source : "—")
            + "\n§7Ключ: §f"
            + (boundKey(var1).isEmpty() ? "нет" : shortId(FLPVUgonka.uuid(boundKey(var1))))
            + "§7, заперта: §f"
            + (isLocked(var1) ? "да" : "нет")
            + "\n§7Класс трофея: §f"
            + var4.label
            + " §7("
            + FLPVTrophies.rewardOf(var4)
            + " $)";
         var0.sendSuccess(() -> Component.literal(var5), false);
         return 1;
      }
   }

   private static int unbind(CommandSourceStack var0) {
      Entity var1 = adminTarget(var0);
      if (var1 == null) {
         var0.sendFailure(Component.literal("§c[Ключ] Сядьте в машину или встаньте рядом (8 блоков)."));
         return 0;
      } else {
         dropBinding(var1);
         if (isLocked(var1)) {
            setLocked(var1, false, null);
         }

         var0.sendSuccess(() -> Component.literal("§a[Ключ] Ключ отвязан, машина открыта: её ключи снова пустые, хозяин может привязать новый."), true);
         return 1;
      }
   }

   private static int unlock(CommandSourceStack var0) {
      Entity var1 = adminTarget(var0);
      if (var1 == null) {
         var0.sendFailure(Component.literal("§c[Ключ] Сядьте в машину или встаньте рядом (8 блоков)."));
         return 0;
      } else {
         setLocked(var1, false, null);
         var0.sendSuccess(() -> Component.literal("§a[Ключ] Машина открыта."), true);
         return 1;
      }
   }

   public static void dropBinding(Entity var0) {
      FLPVVehicleKeys.Rec var1 = record(var0.getUUID());
      if (var1 != null) {
         var1.key = "";
         save();
      }

      EntityVehicleF_Physics var2 = iv(var0);
      if (var2 != null) {
         try {
            var2.keyUUID = null;
         } catch (Throwable var4) {
         }
      }
   }

   public static final class Config {
      public int version = 3;
      public boolean enabled = true;
      public double remoteRange = 24.0;
      public int unlockBlinkTicks = 20;
      public int lockBlinkTicks = 10;
      public boolean lockpickOpensKeyLock = true;
      public int enemyPickCooldownSeconds = 60;
      public int enemyPickVehicleLockSeconds = 120;
      public int minRankLevel = 0;
   }

   private static final class FileState {
      FLPVVehicleKeys.Config config = new FLPVVehicleKeys.Config();
      List<FLPVVehicleKeys.Rec> vehicles = new ArrayList<>();
   }

   public static final class Rec {
      public String id = "";
      public String side = "";
      public String owner = "";
      public String ownerName = "";
      public String source = "";
      public String hangarId = "";
      public String model = "";
      public String name = "";
      public String key = "";
      public boolean locked;
      public long since;

      public FLPVTeam team() {
         return FLPVTeam.parse(this.side);
      }

      public UUID ownerId() {
         return FLPVUgonka.uuid(this.owner);
      }
   }

   public static enum Result {
      BOUND,
      LOCKED,
      UNLOCKED,
      REFUSED,
      STALE,
      OTHER_VEHICLE,
      NO_VEHICLE,
      NOT_KEY,
      IGNORED;
   }
}
