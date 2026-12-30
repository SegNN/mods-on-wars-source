package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.exam.FLPVExamRecruit;
import com.flpv.exam.FLPVExams;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.housing.FLPVHousing;
import com.flpv.housing.FLPVHousingConfig;
import com.flpv.kit.KitBasics;
import com.flpv.kit.KitShop;
import com.flpv.kit.KitSlot;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.moderation.FLPVAfk;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.IGun;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVRecruitPath {
   public static final String APP = "path";
   public static final int S_STATE = 1;
   public static final int S_STEP_DONE = 2;
   public static final int S_FINISHED = 3;
   public static final int P_NONE = 0;
   public static final int P_COUNT = 1;
   public static final int P_TIME = 2;
   static final int REWARDS_VERSION = 1;
   public static final FLPVRecruitPath.Step[] WALK = new FLPVRecruitPath.Step[]{
      FLPVRecruitPath.Step.WARDROBE,
      FLPVRecruitPath.Step.STORE,
      FLPVRecruitPath.Step.KIT,
      FLPVRecruitPath.Step.HELPER,
      FLPVRecruitPath.Step.PASSPORT,
      FLPVRecruitPath.Step.WEAPON,
      FLPVRecruitPath.Step.LIC_WEAPON,
      FLPVRecruitPath.Step.RENT,
      FLPVRecruitPath.Step.FACTORY,
      FLPVRecruitPath.Step.MINE,
      FLPVRecruitPath.Step.EARN,
      FLPVRecruitPath.Step.LIC_DRIVE,
      FLPVRecruitPath.Step.AMMO,
      FLPVRecruitPath.Step.SQUAD,
      FLPVRecruitPath.Step.HOUSING
   };
   private static FLPVRecruitPath.FileState state;
   private static boolean dirty;
   private static int ticks;
   private static final Set<UUID> SENT = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Long> LAST_HIT = new ConcurrentHashMap<>();
   private static final Map<UUID, UUID> LAST_BULLET = new ConcurrentHashMap<>();
   private static final double LINE_OF_FIRE = 128.0;
   private static final long NO_RANGE_WARN_MS = 300000L;
   private static long lastNoRangeWarn;
   public static int noRangeWarnsForTests;
   private static final Set<UUID> IN_PMC = new HashSet<>();
   private static final Map<UUID, FLPVPoi.Target> PLACE = new ConcurrentHashMap<>();
   public static final int STARTER_ROUNDS = 16;

   public static int position(FLPVRecruitPath.Step var0) {
      for (int var1 = 0; var1 < WALK.length; var1++) {
         if (WALK[var1] == var0) {
            return var1;
         }
      }

      return var0.ordinal();
   }

   private FLPVRecruitPath() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("recruit_path.json");
   }

   private static synchronized FLPVRecruitPath.FileState state() {
      if (state == null) {
         FLPVRecruitPath.FileState var0 = FLPVJson.read(file(), FLPVRecruitPath.FileState.class);
         boolean var1 = var0 == null || var0.config == null;
         if (var0 == null) {
            var0 = new FLPVRecruitPath.FileState();
         }

         if (var1) {
            var0.config = new FLPVRecruitPath.Config();
         }

         if (!var1 && var0.config.version < 1) {
            if (var0.config.stepDollars != null) {
               for (int var2 = 0; var2 < var0.config.stepDollars.length; var2++) {
                  var0.config.stepDollars[var2] = (int)Math.min(100000L, var0.config.stepDollars[var2] * 2L);
               }
            }

            var0.config.finalDollars = (int)Math.min(100000L, var0.config.finalDollars * 2L);
         }

         var0.config.version = 1;
         if (var0.config.stepDollars == null) {
            var0.config.stepDollars = (new FLPVRecruitPath.Config()).stepDollars;
         } else if (var0.config.stepDollars.length != FLPVRecruitPath.Step.values().length) {
            int[] var4 = (new FLPVRecruitPath.Config()).stepDollars;
            int[] var3 = Arrays.copyOf(var4, FLPVRecruitPath.Step.values().length);
            System.arraycopy(var0.config.stepDollars, 0, var3, 0, Math.min(var0.config.stepDollars.length, var3.length));
            var0.config.stepDollars = var3;
         }

         var0.config.factoryQuestFactor = Double.isNaN(var0.config.factoryQuestFactor) ? 1.0 : Math.max(1.0, Math.min(2.0, var0.config.factoryQuestFactor));
         if (var0.players == null) {
            var0.players = new HashMap<>();
         }

         state = var0;
         FLPVJson.write(file(), var0, true);
      }

      return state;
   }

   private static synchronized void save() {
      if (state != null) {
         FLPVJson.write(file(), state, true);
      }

      dirty = false;
   }

   public static synchronized FLPVRecruitPath.Config config() {
      return state().config;
   }

   private static long wipeStart() {
      try {
         FLPVWipe.Snapshot var0 = FLPVWipe.snapshot();
         return var0 == null ? 0L : var0.startMs();
      } catch (Throwable var1) {
         return 0L;
      }
   }

   private static synchronized FLPVRecruitPath.Entry entry(UUID var0) {
      FLPVRecruitPath.Entry var1 = state().players.get(var0.toString());
      if (var1 != null && var1.wipe != 0L && wipeStart() != 0L && var1.wipe != wipeStart()) {
         state().players.remove(var0.toString());
         dirty = true;
         return null;
      } else {
         return var1;
      }
   }

   public static synchronized FLPVRecruitPath.Step current(UUID var0) {
      if (FLPVPmcFaction.isMember(var0)) {
         return null;
      } else {
         FLPVRecruitPath.Entry var1 = entry(var0);
         if (var1 != null && !var1.done && var1.step < FLPVRecruitPath.Step.values().length) {
            if (var1.step == FLPVRecruitPath.Step.RANGE.ordinal()) {
               var1.step = FLPVRecruitPath.Step.LIC_WEAPON.ordinal();
               var1.progress = 0;
               dirty = true;
            }

            if (var1.step == FLPVRecruitPath.Step.KPP.ordinal()) {
               var1.step = FLPVRecruitPath.Step.SQUAD.ordinal();
               var1.progress = 0;
               var1.stepAt = System.currentTimeMillis();
               dirty = true;
            }

            return FLPVRecruitPath.Step.values()[var1.step];
         } else {
            return null;
         }
      }
   }

   public static int need(FLPVRecruitPath.Step var0) {
      FLPVRecruitPath.Config var1 = config();

      return switch (var0) {
         case RANGE -> Math.max(1, var1.rangeHits);
         case FACTORY -> Math.max(1, var1.factoryShifts);
         case KPP -> Math.max(1, var1.kppSeconds);
         case MINE -> Math.max(1, var1.mineOres);
         case EARN -> Math.max(1, var1.earnDollars);
         case KIT -> KitBasics.SLOTS.size();
         case PASSPORT -> 2;
         default -> 1;
      };
   }

   private static int progressKind(FLPVRecruitPath.Step var0) {
      return switch (var0) {
         case RANGE, FACTORY, MINE, EARN, KIT, PASSPORT -> 1;
         case KPP -> 2;
         default -> 0;
      };
   }

   private static int npcRole(FLPVRecruitPath.Step var0) {
      return switch (var0) {
         case HELPER, WEAPON, RENT -> 5;
         case AMMO -> 6;
         case LIC_WEAPON, LIC_DRIVE -> 11;
         case HOUSING -> 12;
         default -> 0;
      };
   }

   private static FLPVPoi.Kind markOf(FLPVRecruitPath.Step var0) {
      return switch (var0) {
         case RANGE -> FLPVPoi.Kind.TRAINING;
         case FACTORY, EARN -> FLPVPoi.Kind.FACTORY;
         case KPP -> FLPVPoi.Kind.CHECKPOINT;
         case MINE -> FLPVPoi.Kind.MINE;
         case KIT, WARDROBE -> FLPVPoi.Kind.WARDROBE;
         default -> null;
         case HELPER, WEAPON, RENT -> FLPVPoi.Kind.HELPER;
         case AMMO -> FLPVPoi.Kind.PLANT;
         case LIC_WEAPON, LIC_DRIVE -> FLPVPoi.Kind.LICENSER;
         case HOUSING -> FLPVPoi.Kind.HOUSING;
      };
   }

   public static FLPVArsenal.Gun pistolOf(FLPVTeam var0) {
      for (FLPVArsenal.Gun var2 : FLPVArsenal.side(var0.configName())) {
         if (var2.tier() == 0 && "pistol".equals(var2.cls())) {
            return var2;
         }
      }

      for (FLPVArsenal.Gun var4 : FLPVArsenal.side(var0.configName())) {
         if ("pistol".equals(var4.cls())) {
            return var4;
         }
      }

      return null;
   }

   private static String ammoName(String var0) {
      for (String[] var4 : FLPVArsenal.AMMO) {
         if (var4[0].equals(var0)) {
            return var4[1];
         }
      }

      return var0;
   }

   private static boolean licReady(ServerPlayer var0, FLPVRecruitPath.Step var1) {
      return FLPVExams.ready(var1 == FLPVRecruitPath.Step.LIC_WEAPON ? FLPVExams.Kind.WEAPON : FLPVExams.Kind.DRIVE, FLPVTeams.teamOf(var0));
   }

   private static String hintOf(ServerPlayer var0, FLPVRecruitPath.Step var1) {
      if ((var1 == FLPVRecruitPath.Step.LIC_WEAPON || var1 == FLPVRecruitPath.Step.LIC_DRIVE) && !licReady(var0, var1)) {
         return "экзамен ещё не настроен — обратитесь к оператору (он засчитает задание и выдаст лицензию).";
      } else {
         if (var1 == FLPVRecruitPath.Step.AMMO) {
            FLPVArsenal.Gun var2 = pistolOf(FLPVTeams.teamOf(var0));
            if (var2 != null) {
               return "Купи у заводчанина (жёлтый «!») «" + ammoName(var2.ammo()) + "» к пистолету " + var2.name() + ": в его окне они подсвечены жёлтым.";
            }
         }

         if (var1 == FLPVRecruitPath.Step.PASSPORT) {
            int var7 = docsOf(var0.getUUID());
            if (var7 == 1) {
               return "Паспорт просмотрен. Теперь клавиша Y → «ОТЧЁТНАЯ КНИГА»: в ней задания для повышения.";
            }

            if (var7 == 2) {
               return "Отчётная книга просмотрена. Теперь клавиша Y → «ПАСПОРТ».";
            }
         }

         if (var1 == FLPVRecruitPath.Step.MINE) {
            boolean var9;
            synchronized (FLPVRecruitPath.class) {
               FLPVRecruitPath.Entry var4 = entry(var0.getUUID());
               var9 = var4 != null && var4.pickNew;
            }

            return hasPickaxe(var0)
               ? (var9 ? "Тебе выдана кирка, она в инвентаре. " : "Кирка у тебя уже есть. ") + var1.hint
               : "Кирки у тебя нет: купи её у шахтёра (метка). "
                  + var1.hint.substring(var1.hint.indexOf("возьми"), var1.hint.indexOf("возьми") + 1).toUpperCase(Locale.ROOT)
                  + var1.hint.substring(var1.hint.indexOf("возьми") + 1);
         } else if (var1 == FLPVRecruitPath.Step.HOUSING) {
            int var8 = FLPVHousingConfig.get().newcomerHours;
            return var1.hint.replace("«Бесплатно, 8 часов»", var8 > 0 ? "«Бесплатно» (" + var8 + " ч)" : "«1 день» (" + FLPVHousingConfig.dayPrice() + " $)");
         } else {
            return var1.hint;
         }
      }
   }

   private static void send(ServerPlayer var0) {
      FLPVRecruitPath.Entry var1;
      FLPVRecruitPath.Step var2;
      synchronized (FLPVRecruitPath.class) {
         var1 = entry(var0.getUUID());
         var2 = current(var0.getUUID());
      }

      String var5 = "";
      if (var2 == FLPVRecruitPath.Step.AMMO) {
         FLPVArsenal.Gun var6 = pistolOf(FLPVTeams.teamOf(var0));
         if (var6 != null) {
            var5 = var6.ammo();
         }
      }

      String var10 = var5;
      String var7 = var2 == null ? "" : hintOf(var0, var2);
      FLPVPoi.Target var8 = placeOf(var0, var2, true);
      if (var8 == null) {
         PLACE.remove(var0.getUUID());
      } else {
         PLACE.put(var0.getUUID(), var8);
      }

      FLPVApps.send(var0, "path", 1, var6x -> {
         var6x.writeBoolean(var2 != null);
         if (var2 != null) {
            var6x.writeVarInt(position(var2) + 1);
            var6x.writeVarInt(WALK.length);
            var6x.writeUtf(var2.title, 60);
            var6x.writeUtf(var7, 300);
            var6x.writeVarInt(Math.min(var1.progress, need(var2)));
            var6x.writeVarInt(need(var2));
            var6x.writeByte(progressKind(var2));
            var6x.writeVarInt(npcRole(var2));
            var6x.writeUtf(var10, 60);
            var6x.writeUtf(var2 == FLPVRecruitPath.Step.PASSPORT ? (docsOf(var0.getUUID()) == 1 ? "docs2" : "docs1") : guideOf(var2), 20);
            var6x.writeBoolean(var8 != null);
            if (var8 != null) {
               var6x.writeUtf(var8.label().length() > 40 ? var8.label().substring(0, 40) : var8.label(), 40);
               var6x.writeDouble(var8.x());
               var6x.writeDouble(var8.y());
               var6x.writeDouble(var8.z());
            }
         }
      });
   }

   private static String guideOf(FLPVRecruitPath.Step var0) {
      return var0 == FLPVRecruitPath.Step.WARDROBE
         ? "look"
         : (
            var0 == FLPVRecruitPath.Step.STORE
               ? "store"
               : (
                  var0 == FLPVRecruitPath.Step.KIT
                     ? "kit"
                     : (var0 == FLPVRecruitPath.Step.LIC_WEAPON ? "licweapon" : (var0 == FLPVRecruitPath.Step.LIC_DRIVE ? "licdrive" : ""))
               )
         );
   }

   public static String shopRefusal(ServerPlayer var0, KitSlot var1) {
      return var1 != KitSlot.VEST && current(var0.getUUID()) == FLPVRecruitPath.Step.STORE
         ? "Сначала задание: купите бронежилет (ВОЕНТОРГ → БРОНЯ). Остальное откроется сразу после."
         : null;
   }

   public static void onKitBought(ServerPlayer var0) {
      if (current(var0.getUUID()) == FLPVRecruitPath.Step.STORE && KitBasics.hasVest(var0)) {
         complete(var0, FLPVRecruitPath.Step.STORE);
      }
   }

   private static void issueBasics(ServerPlayer var0) {
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.Entry var2 = entry(var0.getUUID());
         if (var2 == null || var2.basics) {
            return;
         }

         var2.basics = true;
         dirty = true;
      }

      save();
      KitBasics.issue(var0, false);
      var0.sendSystemMessage(Component.literal("§a[Путь новобранца] §fБазовая форма твоей стороны уже в шкафчике: шлем, куртка, штаны, перчатки, ботинки."));
   }

   private static void vestMoney(ServerPlayer var0) {
      int var1 = KitBasics.vestPrice(var0);
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.Entry var3 = entry(var0.getUUID());
         if (var3 == null || var3.vestMoney || var3.step != FLPVRecruitPath.Step.STORE.ordinal() || var1 <= 0) {
            return;
         }

         var3.vestMoney = true;
         dirty = true;
      }

      save();
      if (!credit(var0, var1, "Путь новобранца: деньги на бронежилет")) {
         synchronized (FLPVRecruitPath.class) {
            FLPVRecruitPath.Entry var9 = entry(var0.getUUID());
            if (var9 != null) {
               var9.vestMoney = false;
            }

            dirty = true;
         }
      } else {
         FLPVActionLog.log(var0.getGameProfile().getName(), "Путь новобранца", "деньги на бронежилет", "+" + var1 + " $");
         var0.sendSystemMessage(Component.literal("§6[Путь новобранца] §fНа бронежилет выдано §a+" + var1 + " $§f."));
         KitShop.sendState(var0);
      }
   }

   private static FLPVPoi.Target placeOf(ServerPlayer var0, FLPVRecruitPath.Step var1, boolean var2) {
      FLPVPoi.Kind var3 = var1 == null ? null : markOf(var1);
      if (var3 == null) {
         return null;
      } else {
         FLPVPoi.Target var4 = FLPVPoi.nearest(var0, var3);
         if (var4 == null && var2 && var3 == FLPVPoi.Kind.WARDROBE) {
            FLPVPoi.findDressing(var0);
            var4 = FLPVPoi.nearest(var0, var3);
         }

         return var4 == null && var3 == FLPVPoi.Kind.PLANT ? FLPVPoi.nearest(var0, FLPVPoi.Kind.FACTORY) : var4;
      }
   }

   private static boolean placeChanged(ServerPlayer var0, FLPVRecruitPath.Step var1) {
      FLPVPoi.Target var2 = placeOf(var0, var1, false);
      FLPVPoi.Target var3 = PLACE.get(var0.getUUID());
      return var2 != null && var3 != null
         ? !var2.label().equals(var3.label())
            || Math.abs(var2.x() - var3.x()) > 1.0
            || Math.abs(var2.z() - var3.z()) > 1.0
            || Math.abs(var2.y() - var3.y()) > 1.0
         : var2 != var3;
   }

   private static void mark(ServerPlayer var0, FLPVRecruitPath.Step var1) {
      FLPVPoi.Target var2 = placeOf(var0, var1, true);
      if (var2 != null) {
         FLPVApps.send(var0, "nav", 1, var2x -> {
            var2x.writeUtf(("ЗАДАНИЕ: " + var1.title).toUpperCase(Locale.ROOT), 40);
            var2x.writeDouble(var2.x());
            var2x.writeDouble(var2.z());
            var2x.writeInt(1800);
         });
      }
   }

   public static synchronized boolean veteran(UUID var0) {
      if (state().firstSeen == null) {
         return false;
      } else {
         Long var1 = state().firstSeen.get(var0.toString());
         return var1 != null && var1 == 0L;
      }
   }

   public static synchronized boolean isNewcomer(UUID var0) {
      if (state().firstSeen == null) {
         state().firstSeen = new HashMap<>();
      }

      Long var1 = state().firstSeen.get(var0.toString());
      return var1 != null && var1 > 0L && System.currentTimeMillis() - var1 < Math.max(1, config().newcomerDays) * 86400000L;
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.FileState var2 = state();
         if (var2.firstSeen == null) {
            var2.firstSeen = new HashMap<>();
         }

         if (!var2.seeded) {
            int var3 = 0;

            try (Stream<Path> var4 = Files.list(var0.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR))) {
               for (Path var6 : (Iterable<Path>)var4::iterator) {
                  String var7 = var6.getFileName().toString();
                  if (var7.endsWith(".dat")) {
                     try {
                        UUID var8 = UUID.fromString(var7.substring(0, var7.length() - 4));
                        if (var2.firstSeen.putIfAbsent(var8.toString(), 0L) == null) {
                           var3++;
                        }
                     } catch (IllegalArgumentException var11) {
                     }
                  }
               }
            } catch (Exception var13) {
               FLPV.LOGGER.warn("[FLPV] recruit path: the known players were not read: {}", var13.toString());
            }

            var2.seeded = true;
            dirty = true;
            save();
            FLPV.LOGGER.info("[FLPV] recruit path: {} known players marked as veterans, the path is only for newcomers from now on", var3);
         }
      }
   }

   @SubscribeEvent
   public static void onStartedRestart(ServerStartedEvent var0) {
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.FileState var2 = state();
         if (var2.restart < 1) {
            var2.restart = 1;
            int var3 = 0;
            if (var2.firstSeen == null) {
               var2.firstSeen = new HashMap<>();
            }

            for (Map.Entry var5 : new ArrayList<>(var2.firstSeen.entrySet())) {
               UUID var6;
               try {
                  var6 = UUID.fromString((String)var5.getKey());
               } catch (IllegalArgumentException var9) {
                  continue;
               }

               if (isNewcomer(var6) && FLPVLevels.getRankLevel(var6) == 0) {
                  var2.players.remove(var5.getKey());
                  FLPVPromotion.clear(var6);
                  var3++;
               }
            }

            dirty = true;
            save();
            FLPV.LOGGER.info("[FLPV] recruit path: restarted for {} newcomers (path + report book)", var3);
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.FileState var2 = state();
         if (var2.firstSeen == null) {
            var2.firstSeen = new HashMap<>();
         }

         if (var2.firstSeen.putIfAbsent(var0.getEntity().getUUID().toString(), var2.seeded ? System.currentTimeMillis() : 0L) == null) {
            dirty = true;
         }
      }
   }

   static synchronized boolean startIfNew(ServerPlayer var0) {
      if (!config().enabled) {
         return false;
      } else if (!isNewcomer(var0.getUUID()) || FLPVPmcFaction.isMember(var0.getUUID())) {
         return false;
      } else if (entry(var0.getUUID()) != null) {
         return false;
      } else if (!FLPVTeams.teamOf(var0).isPlayable() || FLPVLevels.getRankLevel(var0.getUUID()) > 0) {
         return false;
      } else if (FLPVOnboarding.isPending(var0.getUUID())) {
         return false;
      } else {
         FLPVRecruitPath.Entry var1 = new FLPVRecruitPath.Entry();
         var1.wipe = wipeStart();
         var1.step = WALK[0].ordinal();
         var1.lookFirst = true;
         var1.startedAt = System.currentTimeMillis();
         state().players.put(var0.getUUID().toString(), var1);
         dirty = true;
         return true;
      }
   }

   private static void givePickaxe(ServerPlayer var0) {
      boolean var1;
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.Entry var3 = entry(var0.getUUID());
         var1 = var3 != null && !var3.pickGiven;
         if (var1) {
            var3.pickGiven = true;
            dirty = true;
         }
      }

      if (var1) {
         save();
         if (!hasPickaxe(var0)) {
            Item var9 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("flpv", "pickaxe"));
            if (var9 != null && var9 != Items.AIR) {
               ItemStack var10 = new ItemStack(var9);
               if (!var0.getInventory().add(var10)) {
                  var0.drop(var10, false);
               }

               synchronized (FLPVRecruitPath.class) {
                  FLPVRecruitPath.Entry var5 = entry(var0.getUUID());
                  if (var5 != null) {
                     var5.pickNew = true;
                  }

                  dirty = true;
               }
            }
         }
      }
   }

   private static boolean hasPickaxe(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();

      for (int var2 = 0; var2 < var1.getContainerSize(); var2++) {
         ItemStack var3 = var1.getItem(var2);
         if (!var3.isEmpty() && (var3.getItem() instanceof PickaxeItem || var3.is(ItemTags.PICKAXES))) {
            return true;
         }
      }

      return false;
   }

   public static void onMined(ServerPlayer var0) {
      if (current(var0.getUUID()) == FLPVRecruitPath.Step.MINE) {
         addProgress(var0, FLPVRecruitPath.Step.MINE, 1);
      }
   }

   public static void onLookSaved(ServerPlayer var0) {
      if (current(var0.getUUID()) == FLPVRecruitPath.Step.WARDROBE) {
         complete(var0, FLPVRecruitPath.Step.WARDROBE);
      }
   }

   private static void beginStep(ServerPlayer var0, FLPVRecruitPath.Step var1) {
      if (var1 == FLPVRecruitPath.Step.MINE) {
         givePickaxe(var0);
      }

      if (var1 == FLPVRecruitPath.Step.PASSPORT) {
         synchronized (FLPVRecruitPath.class) {
            FLPVRecruitPath.Entry var3 = entry(var0.getUUID());
            if (var3 != null) {
               var3.docs = var3.progress = 0;
            }
         }
      }

      var0.sendSystemMessage(
         Component.literal(
            "§6[Путь новобранца] §eЗадание "
               + (position(var1) + 1)
               + "/"
               + WALK.length
               + ": §f"
               + var1.title
               + "§7 — "
               + hintOf(var0, var1).replace(" (клавиша {kpk})", "")
         )
      );
      if (var1 == FLPVRecruitPath.Step.LIC_WEAPON || var1 == FLPVRecruitPath.Step.LIC_DRIVE) {
         FLPVLicenses.License var6 = var1 == FLPVRecruitPath.Step.LIC_WEAPON ? FLPVLicenses.License.WEAPON : FLPVLicenses.License.GROUND;
         if (FLPVLicenses.has(var0.getUUID(), var6)) {
            complete(var0, var1);
            return;
         }

         if (!licReady(var0, var1)) {
            var0.sendSystemMessage(Component.literal("§c[Путь новобранца] Экзамен у лицензиара ещё не настроен — обратитесь к оператору."));
         } else {
            examMoney(var0, var1);
         }
      }

      if (var1 == FLPVRecruitPath.Step.WARDROBE) {
         issueBasics(var0);
      }

      if (var1 == FLPVRecruitPath.Step.STORE) {
         if (KitBasics.hasVest(var0) || KitBasics.vestPrice(var0) <= 0) {
            complete(var0, var1);
            return;
         }

         vestMoney(var0);
      }

      if (var1 == FLPVRecruitPath.Step.KIT) {
         KitBasics.issue(var0, true);
      }

      if (var1 != FLPVRecruitPath.Step.HOUSING || FLPVHousing.ofOwner(var0.getUUID()) == null && FLPVHousing.rentOpenFor(var0)) {
         send(var0);
         mark(var0, var1);
         if (var1 == FLPVRecruitPath.Step.RANGE) {
            if (!hasRangeZone(FLPVTeams.teamOf(var0))) {
               skipRange(var0);
            } else if (FLPVPoi.nearest(var0, FLPVPoi.Kind.TRAINING) == null) {
               var0.sendSystemMessage(Component.literal("§7[Путь новобранца] Метки полигона нет: он в другом мире или сделан для другой стороны. Спроси оператора."));
            }
         }
      } else {
         if (FLPVHousing.ofOwner(var0.getUUID()) == null) {
            var0.sendSystemMessage(Component.literal("§7[Путь новобранца] Жилых зон для твоей стороны нет или аренда закрыта: задание пропущено."));
         }

         complete(var0, var1);
      }
   }

   private static void skipRange(ServerPlayer var0) {
      var0.sendSystemMessage(Component.literal("§7[Путь новобранца] Полигона на карте нет (ни зоны «Полигон», ни «Тира»): задание пропущено. Оператору сообщили."));
      warnNoRange(var0);
      complete(var0, FLPVRecruitPath.Step.RANGE);
   }

   private static void warnNoRange(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      synchronized (FLPVRecruitPath.class) {
         if (lastNoRangeWarn != 0L && var1 - lastNoRangeWarn < 300000L) {
            return;
         }

         lastNoRangeWarn = var1;
         noRangeWarnsForTests++;
      }

      String var8 = "У новобранца "
         + var0.getGameProfile().getName()
         + " нет зоны полигона: встаньте на полигон и введите /fp trainingzone create 15 (или /fp range create 15 для тира оружейника)";
      FLPV.LOGGER.warn("[FLPV] recruit path: {}", var8);
      MinecraftServer var4 = var0.getServer();
      if (var4 != null) {
         for (ServerPlayer var6 : var4.getPlayerList().getPlayers()) {
            if (var6.hasPermissions(2)) {
               var6.sendSystemMessage(Component.literal("§c[Путь новобранца] " + var8));
            }
         }
      }
   }

   public static synchronized void resetNoRangeWarnForTests() {
      lastNoRangeWarn = 0L;
      noRangeWarnsForTests = 0;
   }

   static boolean rangeZoneFor(Zone var0, FLPVTeam var1) {
      return var0.type != ZoneType.TRAINING && var0.type != ZoneType.RANGE
         ? false
         : var0.side == null || var0.side.isEmpty() || !var1.isPlayable() || var0.side.equals(var1.configName());
   }

   public static boolean hasRangeZone(FLPVTeam var0) {
      for (Zone var2 : FLPVZones.all()) {
         if (rangeZoneFor(var2, var0)) {
            return true;
         }
      }

      return false;
   }

   static Zone rangeZoneAt(FLPVTeam var0, String var1, double var2, double var4, double var6, int var8, int var9) {
      for (Zone var11 : FLPVZones.all()) {
         if (rangeZoneFor(var11, var0)
            && (var11.dimension == null || var11.dimension.equals(var1))
            && var2 >= var11.minX
            && var2 <= var11.maxX
            && var6 >= var11.minZ
            && var6 <= var11.maxZ
            && var4 >= var11.minY - var8
            && var4 <= var11.maxY + var9) {
            return var11;
         }
      }

      return null;
   }

   public static void rangeZonesChanged(MinecraftServer var0) {
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            try {
               if (current(var2.getUUID()) == FLPVRecruitPath.Step.RANGE) {
                  if (hasRangeZone(FLPVTeams.teamOf(var2))) {
                     send(var2);
                     mark(var2, FLPVRecruitPath.Step.RANGE);
                  } else {
                     skipRange(var2);
                  }
               }
            } catch (Throwable var4) {
               FLPV.LOGGER.debug("Recruit path: range mark failed for {}", var2.getGameProfile().getName(), var4);
            }
         }
      }
   }

   public static void complete(ServerPlayer var0, FLPVRecruitPath.Step var1) {
      String var2;
      FLPVRecruitPath.Step var3;
      boolean var4;
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.Entry var6 = entry(var0.getUUID());
         if (var6 == null || var6.done || var6.step != var1.ordinal() || current(var0.getUUID()) != var1) {
            return;
         }

         var2 = reward(var0, var1, var6);
         int var7 = position(var1) + 1;
         var3 = var7 < WALK.length ? WALK[var7] : null;
         if (var1 == FLPVRecruitPath.Step.WARDROBE && !var6.lookFirst) {
            var3 = FLPVRecruitPath.Step.HOUSING;
         }

         var4 = var3 == null;
         var6.step = var4 ? FLPVRecruitPath.Step.values().length : var3.ordinal();
         var6.progress = 0;
         var6.stepAt = System.currentTimeMillis();
         if (var4) {
            var6.done = true;
         }

         dirty = true;
      }

      save();
      FLPVActionLog.log(var0.getGameProfile().getName(), "Путь новобранца", "задание " + (position(var1) + 1) + ": " + var1.title, var2);
      var0.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.6F, 1.4F);
      FLPVApps.send(var0, "path", 2, var2x -> {
         var2x.writeUtf(var1.title, 60);
         var2x.writeUtf(var2, 120);
      });
      var0.sendSystemMessage(Component.literal("§a[Путь новобранца] Выполнено: §f" + var1.title + (var2.isEmpty() ? "" : " §a(" + var2 + ")")));
      if (var4) {
         finish(var0);
      } else {
         beginStep(var0, var3);
      }
   }

   private static String reward(ServerPlayer var0, FLPVRecruitPath.Step var1, FLPVRecruitPath.Entry var2) {
      StringBuilder var3 = new StringBuilder();
      int var4 = config().stepDollars[var1.ordinal()];
      int var5 = 0;
      int var6 = position(var1) + 1;
      if (FLPVHousingConfig.get().newcomerHours <= 0
         && var6 < WALK.length
         && WALK[var6] == FLPVRecruitPath.Step.HOUSING
         && FLPVHousing.ofOwner(var0.getUUID()) == null
         && FLPVHousing.rentOpenFor(var0)) {
         var5 = Math.max(0, FLPVHousingConfig.dayPrice());
      }

      var4 += var5;
      if (var1 == FLPVRecruitPath.Step.LIC_WEAPON || var1 == FLPVRecruitPath.Step.LIC_DRIVE) {
         FLPVLicenses.License var7 = var1 == FLPVRecruitPath.Step.LIC_WEAPON ? FLPVLicenses.License.WEAPON : FLPVLicenses.License.GROUND;
         if (!FLPVLicenses.has(var0.getUUID(), var7)) {
            FLPVLicenses.grant(var0.getUUID(), var7, "Путь новобранца (оператор)");
            var3.append(var7.label.toLowerCase(Locale.ROOT));
         }
      }

      if (var1 == FLPVRecruitPath.Step.RANGE) {
         if (!FLPVLicenses.has(var0.getUUID(), FLPVLicenses.License.WEAPON) && FLPVExams.ready(FLPVExams.Kind.WEAPON, FLPVTeams.teamOf(var0))) {
            var4 += 50;
         } else if (!FLPVLicenses.has(var0.getUUID(), FLPVLicenses.License.WEAPON)) {
            FLPVLicenses.grant(var0.getUUID(), FLPVLicenses.License.WEAPON, "Путь новобранца");
            var3.append("лицензия на оружие");
         } else if (!var2.gunGiven) {
            var4 += 50;
         }
      }

      if (var4 > 0 && credit(var0, var4)) {
         var3.append(var3.length() > 0 ? ", " : "").append("+").append(var4).append(" $");
         if (var5 > 0) {
            var3.append(" (").append(var5).append(" $ на аренду жилья)");
         }
      }

      return var3.toString();
   }

   private static boolean credit(ServerPlayer var0, long var1) {
      return credit(var0, var1, "Путь новобранца");
   }

   public static boolean credit(ServerPlayer var0, long var1, String var3) {
      String var4 = var0.getGameProfile().getName();
      if (FLPVUserDataManager.isProfileSyncPending(var4)) {
         return false;
      } else {
         FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var0.getUUID(), var4);
         if (var5 == null) {
            return false;
         } else {
            FLPVBank.note(var4, var3);
            var5.dollars = (int)Math.min(2147483647L, var5.dollars + var1);
            if (!FLPVUserDataManager.saveUserDataChecked(var4, var5)) {
               var5.dollars = (int)Math.max(0L, var5.dollars - var1);
               return false;
            } else {
               FLPVUserDataManager.triggerSync(var0);

               try {
                  FLPVBackendClient.syncUserDataAsync(var4, var5);
               } catch (Throwable var7) {
                  FLPV.LOGGER.warn("Recruit path: backend sync failed: {}", var7.toString());
               }

               return true;
            }
         }
      }
   }

   private static void finish(ServerPlayer var0) {
      int var1 = config().finalDollars;
      boolean var2 = var1 > 0 && credit(var0, var1);
      String var3 = var2 ? "+" + var1 + " $" : "";
      FLPVApps.send(var0, "path", 3, var1x -> var1x.writeUtf(var3, 120));
      send(var0);
      var0.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.0F);
      if (var0.connection != null) {
         var0.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
         var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6ПУТЬ НОВОБРАНЦА ПРОЙДЕН")));
         var0.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§f" + (var2 ? var3 + " · " : "") + "дальше отчётная книга")));
      }

      var0.sendSystemMessage(
         Component.literal(
            "§6[Путь новобранца] §aВсе задания выполнены"
               + (var2 ? " (" + var3 + ")" : "")
               + ". §fДальше отчётная книга: закрой её задания, и звание Рядового придёт само."
         )
      );
      FLPVActionLog.log(var0.getGameProfile().getName(), "Путь новобранца", "пройден", var3);
      giveStarterKit(var0);
   }

   static void giveStarterKit(ServerPlayer var0) {
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.FileState var2 = state();
         if (var2.kits == null) {
            var2.kits = new HashSet<>();
         }

         if (!var2.kits.add(var0.getUUID().toString())) {
            return;
         }

         dirty = true;
      }

      save();
      FLPVTeam var13 = FLPVTeams.teamOf(var0);
      ArrayList<ItemStack> var14 = new ArrayList<>();

      try {
         for (KitSlot var6 : new KitSlot[]{KitSlot.VEST, KitSlot.HEADGEAR}) {
            var14.add(KitBasics.piece(var6, var13, null));
         }

         for (String var24 : new String[]{"plate"}) {
            FLPVFractureArmor.Item var7 = null;

            for (FLPVFractureArmor.Item var9 : FLPVFractureArmor.ITEMS) {
               if (var24.equals(var9.kind())
                  && var9.post().isEmpty()
                  && ("any".equals(var9.side()) || var9.side().equals(var13.configName()))
                  && BuiltInRegistries.ITEM.containsKey(new ResourceLocation(var9.itemId()))
                  && (var7 == null || var9.price() < var7.price())) {
                  var7 = var9;
               }
            }

            if (var7 != null) {
               var14.add(new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(new ResourceLocation(var7.itemId()))));
            }
         }

         FLPVArsenal.Gun var16 = null;
         FLPVArsenal.Gun var19 = null;

         for (String var29 : new String[]{"rifle", "carbine", "smg", "shotgun"}) {
            for (FLPVArsenal.Gun var10 : FLPVArsenal.side(var13.configName())) {
               if (var10.tier() == 2 && var29.equals(var10.cls())) {
                  if (var19 == null) {
                     var19 = var10;
                  }

                  if (var16 == null && FLPVWeaponResearchGate.refusal(var0, FLPVFactoryCatalog.buildStack(FLPVArsenal.factoryEntry(var10), 1)) == null) {
                     var16 = var10;
                  }
               }
            }
         }

         if (var16 == null) {
            var16 = var19;
         }

         addGun(var14, var16, 2);
         addGun(var14, pistolOf(var13), 1);
         Item var23 = (Item)BuiltInRegistries.ITEM.get(new ResourceLocation("flpv", "bandage"));
         if (var23 != Items.AIR) {
            ItemStack var26 = new ItemStack(var23, 8);
            if (var26.getMaxStackSize() >= 8) {
               var14.add(var26);
            } else {
               for (int var28 = 0; var28 < 8; var28++) {
                  var14.add(new ItemStack(var23));
               }
            }
         }
      } catch (Throwable var11) {
         FLPV.LOGGER.warn("Recruit path: the starter kit of {} failed", var0.getGameProfile().getName(), var11);
      }

      for (ItemStack var20 : var14) {
         if (!var20.isEmpty() && !var0.getInventory().add(var20) && !var20.isEmpty()) {
            var0.drop(var20, false);
         }
      }

      var0.inventoryMenu.broadcastChanges();
      var0.sendSystemMessage(Component.literal("§6[Путь новобранца] §fСтартовый комплект выдан: броня, плита, оружие, пистолет, бинты. Удачи в бою!"));
      FLPVActionLog.log(var0.getGameProfile().getName(), "Путь новобранца", "стартовый комплект", var14.size() + " предм.");
   }

   static void addGun(List<ItemStack> var0, FLPVArsenal.Gun var1, int var2) {
      if (var1 != null) {
         ItemStack var3 = FLPVFactoryCatalog.buildStack(FLPVArsenal.factoryEntry(var1), 1);
         if (!var3.isEmpty()) {
            var0.add(var3);
            if (var2 > 0 && var1.ammo() != null && !var1.ammo().isBlank()) {
               FLPVFactoryCatalog.Entry var4 = FLPVArsenal.ammoEntry(var1.ammo(), ammoName(var1.ammo()));
               var4.count = Math.max(1, var1.mag()) * var2;
               ItemStack var5 = FLPVFactoryCatalog.buildStack(var4, 1);
               if (!var5.isEmpty()) {
                  var0.add(var5);
               }
            }
         }
      }
   }

   private static void earnTick(ServerPlayer var0) {
      long var1;
      int var3;
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.Entry var5 = entry(var0.getUUID());
         if (var5 == null || var5.done || var5.step != FLPVRecruitPath.Step.EARN.ordinal()) {
            return;
         }

         if (var5.stepAt <= 0L) {
            var5.stepAt = System.currentTimeMillis();
            dirty = true;
         }

         var1 = var5.stepAt;
         var3 = var5.progress;
      }

      long var8 = FLPVExamRecruit.earnedSince(var0.getGameProfile().getName(), var1);
      int var6 = (int)Math.min((long)need(FLPVRecruitPath.Step.EARN), var8);
      if (var6 > var3) {
         addProgress(var0, FLPVRecruitPath.Step.EARN, var6 - var3);
      }
   }

   private static void addProgress(ServerPlayer var0, FLPVRecruitPath.Step var1, int var2) {
      boolean var3;
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.Entry var5 = entry(var0.getUUID());
         if (var5 == null || var5.done || var5.step != var1.ordinal() || current(var0.getUUID()) != var1) {
            return;
         }

         var5.progress = Math.min(need(var1), var5.progress + var2);
         var3 = var5.progress >= need(var1);
         dirty = true;
      }

      if (var3) {
         complete(var0, var1);
      } else {
         send(var0);
      }
   }

   public static boolean onHelper(ServerPlayer var0) {
      FLPVRecruitPath.Step var1 = current(var0.getUUID());
      if (var1 == FLPVRecruitPath.Step.HELPER) {
         complete(var0, FLPVRecruitPath.Step.HELPER);
         return false;
      } else if (var1 != FLPVRecruitPath.Step.WEAPON) {
         return false;
      } else {
         FLPVArsenal.Gun var2 = pistolOf(FLPVTeams.teamOf(var0));
         boolean var3;
         synchronized (FLPVRecruitPath.class) {
            FLPVRecruitPath.Entry var5 = entry(var0.getUUID());
            var3 = var5 != null && !var5.gunGiven;
            if (var3) {
               var5.gunGiven = true;
               dirty = true;
            }
         }

         if (var3) {
            save();
         }

         if (var3 && var2 != null) {
            if (!FLPVLicenses.has(var0.getUUID(), FLPVLicenses.License.WEAPON) && !FLPVExams.ready(FLPVExams.Kind.WEAPON, FLPVTeams.teamOf(var0))) {
               FLPVLicenses.grant(var0.getUUID(), FLPVLicenses.License.WEAPON, "Путь новобранца");
            }

            ItemStack var11 = FLPVFactoryCatalog.buildStack(FLPVArsenal.factoryEntry(var2), 1);
            int var12 = 0;

            try {
               IGun var6 = IGun.getIGunOrNull(var11);
               if (var6 != null) {
                  var12 = var6.getCurrentAmmoCount(var11);
               }
            } catch (Throwable var9) {
            }

            if (!var11.isEmpty() && !var0.getInventory().add(var11)) {
               var0.drop(var11, false);
            }

            int var13 = Math.max(0, 16 - var12);
            if (var13 > 0 && var2.ammo() != null && !var2.ammo().isBlank()) {
               FLPVFactoryCatalog.Entry var7 = FLPVArsenal.ammoEntry(var2.ammo(), ammoName(var2.ammo()));
               var7.count = var13;
               ItemStack var8 = FLPVFactoryCatalog.buildStack(var7, 1);
               if (!var8.isEmpty() && !var0.getInventory().add(var8)) {
                  var0.drop(var8, false);
               }
            }

            var0.sendSystemMessage(
               Component.literal(
                  "§a[Помощник] §fДержи, боец: §e"
                     + var2.name()
                     + "§f, магазин заряжен"
                     + (var13 > 0 ? " и ещё §e" + var13 + "§f патронов в запас" : "")
                     + ". Береги патроны — следующие купишь на заводе."
               )
            );
         }

         complete(var0, FLPVRecruitPath.Step.WEAPON);
         return true;
      }
   }

   private static synchronized int docsOf(UUID var0) {
      FLPVRecruitPath.Entry var1 = entry(var0);
      return var1 == null ? 0 : var1.docs;
   }

   public static void onOwnDocument(ServerPlayer var0, int var1) {
      if (var0 != null && current(var0.getUUID()) == FLPVRecruitPath.Step.PASSPORT) {
         boolean var2;
         synchronized (FLPVRecruitPath.class) {
            FLPVRecruitPath.Entry var4 = entry(var0.getUUID());
            if (var4 == null || (var4.docs & var1) != 0) {
               return;
            }

            var4.docs |= var1;
            var4.progress = Integer.bitCount(var4.docs);
            var2 = var4.docs == 3;
            dirty = true;
         }

         if (var2) {
            complete(var0, FLPVRecruitPath.Step.PASSPORT);
         } else {
            send(var0);
         }
      }
   }

   public static double factoryQuestFactor(ServerPlayer var0) {
      FLPVRecruitPath.Step var1 = current(var0.getUUID());
      return var1 != FLPVRecruitPath.Step.FACTORY && var1 != FLPVRecruitPath.Step.EARN ? 1.0 : config().factoryQuestFactor;
   }

   public static void onFactoryShift(ServerPlayer var0) {
      if (current(var0.getUUID()) == FLPVRecruitPath.Step.RENT) {
         complete(var0, FLPVRecruitPath.Step.RENT);
      }

      if (current(var0.getUUID()) == FLPVRecruitPath.Step.FACTORY) {
         addProgress(var0, FLPVRecruitPath.Step.FACTORY, 1);
      }
   }

   public static void onLicenser(ServerPlayer var0) {
      FLPVRecruitPath.Step var1 = current(var0.getUUID());
      if ((var1 == FLPVRecruitPath.Step.LIC_WEAPON || var1 == FLPVRecruitPath.Step.LIC_DRIVE) && licReady(var0, var1)) {
         examMoney(var0, var1);
      }
   }

   private static void examMoney(ServerPlayer var0, FLPVRecruitPath.Step var1) {
      FLPVExams.Kind var2 = var1 == FLPVRecruitPath.Step.LIC_WEAPON ? FLPVExams.Kind.WEAPON : FLPVExams.Kind.DRIVE;
      if (!FLPVLicenses.has(var0.getUUID(), var1 == FLPVRecruitPath.Step.LIC_WEAPON ? FLPVLicenses.License.WEAPON : FLPVLicenses.License.GROUND)) {
         int var3 = FLPVExams.price(var2);
         int var4 = var1 == FLPVRecruitPath.Step.LIC_WEAPON ? 1 : 2;
         if (var3 > 0) {
            synchronized (FLPVRecruitPath.class) {
               FLPVRecruitPath.Entry var6 = entry(var0.getUUID());
               if (var6 == null || var6.done || var6.step != var1.ordinal() || (var6.examMoney & var4) != 0) {
                  return;
               }

               var6.examMoney |= var4;
               dirty = true;
            }

            save();
            if (!credit(var0, var3, "Путь новобранца: деньги на экзамен")) {
               synchronized (FLPVRecruitPath.class) {
                  FLPVRecruitPath.Entry var12 = entry(var0.getUUID());
                  if (var12 != null) {
                     var12.examMoney &= ~var4;
                  }

                  dirty = true;
               }
            } else {
               FLPVActionLog.log(var0.getGameProfile().getName(), "Путь новобранца", "деньги на экзамен: " + var1.title, "+" + var3 + " $");
               var0.sendSystemMessage(
                  Component.literal(
                     "§6[Путь новобранца] §fНа экзамен выдано §a+"
                        + var3
                        + " $§f: подойди к лицензиару и оплати «"
                        + (var1 == FLPVRecruitPath.Step.LIC_WEAPON ? "Оружие" : "Вождение")
                        + "»."
                  )
               );
            }
         }
      }
   }

   public static void onRented(ServerPlayer var0) {
      if (current(var0.getUUID()) == FLPVRecruitPath.Step.RENT) {
         complete(var0, FLPVRecruitPath.Step.RENT);
      }
   }

   public static void onFactoryOrder(ServerPlayer var0, List<String[]> var1) {
      if (current(var0.getUUID()) == FLPVRecruitPath.Step.AMMO) {
         FLPVArsenal.Gun var2 = pistolOf(FLPVTeams.teamOf(var0));
         if (var2 != null) {
            for (String[] var4 : var1) {
               boolean var5 = var4[0].equals("ammo:" + var2.ammo()) || "AMMO".equals(var4[1]) && var4[2] != null && var4[2].contains(var2.ammo());
               if (var5) {
                  complete(var0, FLPVRecruitPath.Step.AMMO);
                  return;
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onAmmoHitBlock(AmmoHitBlockEvent var0) {
      try {
         if (!(!var0.getLevel().isClientSide() && var0.getAmmo().getOwner() instanceof ServerPlayer var1)) {
            return;
         }

         if (current(var1.getUUID()) != FLPVRecruitPath.Step.RANGE) {
            return;
         }

         if (!FLPVRangeGun.isTarget(var0.getState())) {
            return;
         }

         countTargetHit(var1, var0.getLevel().dimension().location().toString(), var0.getHitResult().getBlockPos(), var0.getAmmo().getUUID());
      } catch (Throwable var3) {
         FLPV.LOGGER.debug("Recruit path: target hit failed", var3);
      }
   }

   static boolean countTargetHit(ServerPlayer var0, String var1, BlockPos var2, UUID var3) {
      if (current(var0.getUUID()) != FLPVRecruitPath.Step.RANGE) {
         return false;
      } else {
         FLPVTeam var4 = FLPVTeams.teamOf(var0);
         double var5 = var2.getX() + 0.5;
         double var7 = var2.getY() + 0.5;
         double var9 = var2.getZ() + 0.5;
         boolean var11 = rangeZoneAt(var4, var1, var5, var7, var9, 3, 8) != null;
         if (!var11
            && var1.equals(var0.level().dimension().location().toString())
            && rangeZoneAt(var4, var1, var0.getX(), var0.getY(), var0.getZ(), 0, 0) != null
            && var0.distanceToSqr(var5, var7, var9) <= 16384.0) {
            var11 = true;
         }

         if (!var11) {
            return false;
         } else if (var3 != null && var3.equals(LAST_BULLET.get(var0.getUUID()))) {
            return false;
         } else {
            long var12 = System.currentTimeMillis();
            Long var14 = LAST_HIT.get(var0.getUUID());
            if (var14 != null && var12 - var14 < 250L) {
               return false;
            } else {
               LAST_HIT.put(var0.getUUID(), var12);
               if (var3 != null) {
                  LAST_BULLET.put(var0.getUUID(), var3);
               }

               addProgress(var0, FLPVRecruitPath.Step.RANGE, 1);
               var0.displayClientMessage(Component.literal("§e§lПОПАДАНИЕ"), true);
               return true;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null) {
            for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
               try {
                  tickPlayer(var3);
               } catch (Throwable var5) {
                  FLPV.LOGGER.debug("Recruit path tick failed for {}", var3.getGameProfile().getName(), var5);
               }
            }

            if (dirty && ticks % 200 == 0) {
               save();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      if (dirty) {
         save();
      }
   }

   private static void tickPlayer(ServerPlayer var0) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         if (startIfNew(var0)) {
            var0.sendSystemMessage(
               Component.literal(
                  "§6[Путь новобранца] §fДобро пожаловать в строй! Задания — слева сверху, метки — на карте и миникарте. Дорога к заводам на карте уже открыта. За каждое — награда."
               )
            );
            beginStep(var0, WALK[0]);
            SENT.add(var0.getUUID());
            FLPVNav.roads(var0);
         } else {
            tickSteps(var0);
         }
      }
   }

   private static void tickSteps(ServerPlayer var0) {
      boolean var1 = false;
      synchronized (FLPVRecruitPath.class) {
         FLPVRecruitPath.Entry var3 = entry(var0.getUUID());
         if (var3 != null && !var3.done && !isNewcomer(var0.getUUID())) {
            state().players.remove(var0.getUUID().toString());
            dirty = true;
            var1 = true;
         }
      }

      if (var1) {
         send(var0);
      } else {
         boolean var13 = FLPVPmcFaction.isMember(var0.getUUID());
         if (var13 ? IN_PMC.add(var0.getUUID()) : IN_PMC.remove(var0.getUUID())) {
            SENT.remove(var0.getUUID());
         }

         FLPVRecruitPath.Step var14 = current(var0.getUUID());
         if (var14 == FLPVRecruitPath.Step.RANGE && !hasRangeZone(FLPVTeams.teamOf(var0))) {
            skipRange(var0);
         } else {
            if (var14 != null && ticks % 3000 < 20 && SENT.contains(var0.getUUID())) {
               mark(var0, var14);
            }

            if (SENT.add(var0.getUUID())) {
               send(var0);
               if (var14 != null) {
                  mark(var0, var14);
               }

               if (var14 != null || isNewcomer(var0.getUUID())) {
                  FLPVNav.roads(var0);
               }
            }

            if (var14 != null && ticks % 100 < 20 && placeChanged(var0, var14)) {
               send(var0);
            }

            if (var14 == FLPVRecruitPath.Step.WARDROBE || var14 == FLPVRecruitPath.Step.KIT) {
               if (ticks % 200 < 20 && FLPVPoi.nearest(var0, FLPVPoi.Kind.WARDROBE) == null) {
                  mark(var0, var14);
               }

               if (var14 == FLPVRecruitPath.Step.KIT) {
                  int var16 = KitBasics.wornCount(var0);
                  boolean var17 = false;
                  synchronized (FLPVRecruitPath.class) {
                     FLPVRecruitPath.Entry var7 = entry(var0.getUUID());
                     if (var7 != null && var7.step == var14.ordinal() && var7.progress != var16) {
                        var7.progress = var16;
                        dirty = true;
                        var17 = true;
                     }
                  }

                  if (var16 >= need(var14)) {
                     complete(var0, var14);
                  } else if (var17) {
                     send(var0);
                  }
               }
            } else if (var14 == FLPVRecruitPath.Step.STORE) {
               vestMoney(var0);
               if (KitBasics.hasVest(var0)) {
                  complete(var0, var14);
               }
            } else if (var14 == FLPVRecruitPath.Step.WEAPON) {
               boolean var4;
               synchronized (FLPVRecruitPath.class) {
                  FLPVRecruitPath.Entry var6 = entry(var0.getUUID());
                  var4 = var6 != null && var6.gunGiven;
               }

               if (var4) {
                  complete(var0, var14);
               }
            } else if (var14 == FLPVRecruitPath.Step.RENT) {
               if (FLPVRental.minutesLeftOf(var0) > 0L) {
                  complete(var0, var14);
               }
            } else if (var14 == FLPVRecruitPath.Step.KPP) {
               boolean var15 = FLPVPromotion.inTimerZone(var0, ZoneType.CHECKPOINT) || FLPVAreas.inOwnCheckpoint(var0);
               if (var15 && !FLPVAfk.isAfk(var0.getUUID()) && !var0.isSpectator()) {
                  addProgress(var0, FLPVRecruitPath.Step.KPP, 1);
               }
            } else if (var14 == FLPVRecruitPath.Step.SQUAD) {
               if (FLPVSquads.getSquadSize(var0.getUUID()) >= 1 || FLPVUnits.getUnit(var0.getUUID()) != FLPVRanks.Subdivision.NONE) {
                  complete(var0, FLPVRecruitPath.Step.SQUAD);
               }
            } else if (var14 == FLPVRecruitPath.Step.EARN) {
               earnTick(var0);
            } else if (var14 == FLPVRecruitPath.Step.LIC_WEAPON || var14 == FLPVRecruitPath.Step.LIC_DRIVE) {
               if (FLPVLicenses.has(var0.getUUID(), var14 == FLPVRecruitPath.Step.LIC_WEAPON ? FLPVLicenses.License.WEAPON : FLPVLicenses.License.GROUND)) {
                  complete(var0, var14);
               }
            } else if (var14 == FLPVRecruitPath.Step.HOUSING && (FLPVHousing.ofOwner(var0.getUUID()) != null || !FLPVHousing.rentOpenFor(var0))) {
               complete(var0, var14);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      SENT.remove(var0.getEntity().getUUID());
      IN_PMC.remove(var0.getEntity().getUUID());
      PLACE.remove(var0.getEntity().getUUID());
      LAST_HIT.remove(var0.getEntity().getUUID());
      LAST_BULLET.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      register(var0.getDispatcher());
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("recruitpath").requires(var0x -> var0x.hasPermission(2)))
            .then(
               ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument(
                                 "player", EntityArgument.player()
                              )
                              .executes(
                                 var0x -> {
                                    ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                    FLPVRecruitPath.Step var2 = current(var1.getUUID());
                                    FLPVRecruitPath.Entry var3 = entry(var1.getUUID());
                                    String var4 = var3 == null
                                       ? "пути нет"
                                       : (
                                          var3.done
                                             ? "пройден"
                                             : "задание " + (var2.ordinal() + 1) + " «" + var2.title + "», прогресс " + var3.progress + "/" + need(var2)
                                       );
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(() -> Component.literal("§e[Путь новобранца] " + var1.getGameProfile().getName() + ": " + var4), false);
                                    return 1;
                                 }
                              ))
                           .then(
                              Commands.literal("reset")
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                       resetPlayer(var1.getUUID());
                                       SENT.remove(var1.getUUID());
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
                                                "§a[Путь новобранца] Сброшен для " + var1.getGameProfile().getName() + " (начнётся заново, если он новобранец)."
                                             ),
                                             true
                                          );
                                       return 1;
                                    }
                                 )
                           ))
                        .then(
                           Commands.literal("start")
                              .executes(
                                 var0x -> {
                                    ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                    synchronized (FLPVRecruitPath.class) {
                                       state().firstSeen.put(var1.getUUID().toString(), System.currentTimeMillis());
                                    }

                                    resetPlayer(var1.getUUID());
                                    SENT.remove(var1.getUUID());
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal(
                                             "§a[Путь новобранца] "
                                                + var1.getGameProfile().getName()
                                                + " считается новичком: путь начнётся, если у него есть сторона и звание «Новобранец»."
                                          ),
                                          true
                                       );
                                    return 1;
                                 }
                              )
                        ))
                     .then(
                        Commands.literal("skip")
                           .executes(
                              var0x -> {
                                 ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                 FLPVRecruitPath.Step var2 = current(var1.getUUID());
                                 if (var2 != null) {
                                    complete(var1, var2);
                                 }

                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(() -> Component.literal("§a[Путь новобранца] Задание засчитано: " + var1.getGameProfile().getName()), true);
                                 return 1;
                              }
                           )
                     ))
                  .then(
                     Commands.literal("step")
                        .then(
                           Commands.argument("n", IntegerArgumentType.integer(1, FLPVRecruitPath.Step.values().length))
                              .executes(
                                 var0x -> {
                                    ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                    int var2 = IntegerArgumentType.getInteger(var0x, "n");
                                    setStepForTests(var1, WALK[Math.min(var2, WALK.length) - 1].ordinal());
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(() -> Component.literal("§a[Путь новобранца] " + var1.getGameProfile().getName() + ": задание " + var2), true);
                                    return 1;
                                 }
                              )
                        )
                  )
            )
      );
   }

   public static synchronized void newcomerAgain(UUID var0) {
      if (state().firstSeen == null) {
         state().firstSeen = new HashMap<>();
      }

      state().firstSeen.put(var0.toString(), System.currentTimeMillis());
      state().players.remove(var0.toString());
      if (state().kits != null) {
         state().kits.remove(var0.toString());
      }

      SENT.remove(var0);
      dirty = true;
   }

   public static synchronized void resetPlayer(UUID var0) {
      state().players.remove(var0.toString());
      dirty = true;
   }

   public static void setStepForTests(ServerPlayer var0, int var1) {
      synchronized (FLPVRecruitPath.class) {
         if (state().firstSeen == null) {
            state().firstSeen = new HashMap<>();
         }

         state().firstSeen.put(var0.getUUID().toString(), System.currentTimeMillis());
         FLPVRecruitPath.Entry var3 = entry(var0.getUUID());
         if (var3 == null) {
            var3 = new FLPVRecruitPath.Entry();
            var3.wipe = wipeStart();
            var3.lookFirst = true;
            var3.startedAt = System.currentTimeMillis();
            state().players.put(var0.getUUID().toString(), var3);
         }

         var3.step = Math.max(0, Math.min(FLPVRecruitPath.Step.values().length, var1));
         if (var1 == WALK[0].ordinal()) {
            var3.lookFirst = true;
         }

         var3.progress = 0;
         var3.stepAt = System.currentTimeMillis();
         var3.done = var3.step >= FLPVRecruitPath.Step.values().length;
         dirty = true;
      }

      SENT.add(var0.getUUID());
      FLPVRecruitPath.Step var6 = current(var0.getUUID());
      if (var6 != null) {
         beginStep(var0, var6);
         FLPVNav.roads(var0);
      } else {
         send(var0);
      }
   }

   public static synchronized int[] stateForTests(UUID var0) {
      FLPVRecruitPath.Entry var1 = entry(var0);
      return var1 == null ? null : new int[]{var1.step, var1.progress, var1.done ? 1 : 0, var1.gunGiven ? 1 : 0};
   }

   public static synchronized void forgetForTests(UUID var0) {
      state().players.remove(var0.toString());
      SENT.remove(var0);
      LAST_HIT.remove(var0);
      LAST_BULLET.remove(var0);
      if (state().kits != null) {
         state().kits.remove(var0.toString());
      }
   }

   public static synchronized boolean kitGivenForTests(UUID var0) {
      return state().kits != null && state().kits.contains(var0.toString());
   }

   public static void giveStarterKitForTests(ServerPlayer var0) {
      giveStarterKit(var0);
   }

   public static void clearHitMemoryForTests(UUID var0) {
      LAST_HIT.remove(var0);
      LAST_BULLET.remove(var0);
   }

   public static boolean targetHitForTests(ServerPlayer var0, String var1, BlockPos var2, UUID var3) {
      return countTargetHit(var0, var1, var2, var3);
   }

   public static void hitForTests(ServerPlayer var0) {
      if (current(var0.getUUID()) == FLPVRecruitPath.Step.RANGE) {
         addProgress(var0, FLPVRecruitPath.Step.RANGE, 1);
      }
   }

   public static void tickForTests(ServerPlayer var0) {
      tickSteps(var0);
   }

   public static final class Config {
      public boolean enabled = true;
      public int version;
      public int[] stepDollars = new int[]{50, 50, 0, 0, 50, 50, 50, 50, 100, 50, 50, 50, 50, 0, 50, 0, 50};
      public int earnDollars = 500;
      public double factoryQuestFactor = 1.5;
      public int finalDollars = 200;
      public int rangeHits = 10;
      public int factoryShifts = 10;
      public int kppSeconds = 900;
      public int mineOres = 3;
      public int newcomerDays = 7;
   }

   static final class Entry {
      int step;
      int progress;
      long wipe;
      long startedAt;
      boolean done;
      boolean gunGiven;
      boolean pickGiven;
      boolean pickNew;
      long stepAt;
      boolean lookFirst;
      boolean basics;
      boolean vestMoney;
      int docs;
      int examMoney;
   }

   private static final class FileState {
      FLPVRecruitPath.Config config = new FLPVRecruitPath.Config();
      Map<String, FLPVRecruitPath.Entry> players = new HashMap<>();
      Map<String, Long> firstSeen = new HashMap<>();
      boolean seeded;
      int restart;
      Set<String> kits = new HashSet<>();
   }

   public static enum Step {
      HELPER("Знакомство", "Иди по метке к помощнику (жёлтый «!») и нажми на него ПКМ."),
      PASSPORT(
         "Свои документы", "Посмотри свои документы: клавиша Y → «ПАСПОРТ», потом ещё раз Y → «ОТЧЁТНАЯ КНИГА». На других бойцов в этот момент не смотри."
      ),
      WEAPON("Табельное оружие", "Вернись к помощнику (жёлтый «!») и нажми ПКМ: он выдаст пистолет твоей стороны."),
      RANGE("Полигон", "Иди на полигон (метка) и попади в мишени. Здесь стрелять можно без лицензии."),
      FACTORY("Норма на заводе", "Иди по метке к станку завода и отработай смены: ПКМ по станку и собери оружие."),
      AMMO("Патроны", "Купи у заводчанина (жёлтый «!») патроны к пистолету: в его окне они подсвечены жёлтым."),
      KPP("Пост на КПП", "Иди на КПП (метка) и отстой пост. В АФК время не идёт."),
      SQUAD("Подразделение", "Открой планшет (клавиша {kpk}), зайди в приложение «ПОДРАЗДЕЛЕНИЯ» и выбери нужное подразделение."),
      MINE("Шахта", "Иди по метке к шахтёру, возьми кирку в руку и нажми ПКМ по жиле руды: сыграй в добычу. Руда тяжёлая: не набирай много."),
      WARDROBE("Гардероб", "Иди по метке к шкафчику (графитовый, двухдверный), нажми ПКМ, настрой внешность и нажми «СОХРАНИТЬ»."),
      EARN("Первые деньги", "Заработай 500 $ работой: завод, шахта, станки, доставки, дальнобой. Переводы и обмен не считаются."),
      LIC_WEAPON(
         "Лицензия на оружие",
         "Подойди к лицензиару (жёлтый «!»), выбери «Оружие», оплати (деньги на экзамен выданы) и сдай экзамен: поразить мишени из двух стволов."
      ),
      LIC_DRIVE(
         "Лицензия на вождение",
         "Подойди к лицензиару (жёлтый «!»), выбери «Вождение», оплати (деньги на экзамен выданы) и проедь маршрут экзамена до красной зоны."
      ),
      RENT(
         "Транспорт",
         "Подойди к помощнику (жёлтый «!»), спроси «Как арендовать машину?» и выбери УАЗ или Буханку на 1 час: права не нужны, первые 8 часов игры бесплатно. На ней езжай на завод и в шахту."
      ),
      HOUSING(
         "Своё жильё",
         "Подойди к управляющему жилыми зонами (жёлтый «!»), выбери зелёный участок на карте, срок «Бесплатно, 8 часов» и нажми «Арендовать» два раза."
      ),
      STORE("Военторг", "Деньги на бронежилет выданы. Планшет (клавиша {kpk}) → «МАРКЕТ» → «ВОЕНТОРГ» → «БРОНЯ»: жми на подсвеченное и купи бронежилет."),
      KIT(
         "Снаряжение",
         "Вернись к шкафчику (ПКМ) → «СНАРЯЖЕНИЕ» и надень всё: шлем, куртку, бронежилет, перчатки, штаны, ботинки. Подсказки покажут, куда нажать."
      );

      public final String title;
      public final String hint;

      private Step(String var3, String var4) {
         this.title = var3;
         this.hint = var4;
      }
   }
}
