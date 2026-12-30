package com.flpv.exam;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.gunsmith.FLPVGunsmithConfig;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.ivf.IvfFleet;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVLicenceGates;
import com.flpv.server.FLPVLicenses;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVPvpMode;
import com.flpv.server.combat.PvPManager;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.util.AttachmentDataUtils;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent.ImpactResult;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVExams {
   public static final String APP = "exam";
   public static final int C_START = 1;
   public static final int C_OPEN = 2;
   public static final int C_EXIT = 3;
   public static final int S_OPEN = 1;
   public static final int S_RESULT = 2;
   public static final int S_STATE = 3;
   public static final int S_ROUTE = 4;
   public static final int S_END = 5;
   public static final int S_PREVIEW = 6;
   public static final int ST_FREE = 0;
   public static final int ST_HAVE = 1;
   public static final int ST_BUSY = 2;
   public static final int ST_NOT_SET = 3;
   public static final int ST_PAUSE = 4;
   public static final int ST_RUNNING = 5;
   public static final int ST_NO = 6;
   public static final String VEH_TAG = "flpv_exam_vehicle";
   public static final String GUN_IDX = "FlpvExamIdx";
   private static final String BULLET_IDX = "flpv_exam_idx";
   private static final double SHOT_REACH = 160.0;
   private static final Map<UUID, FLPVExams.Session> SESSIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> COOLDOWN = new ConcurrentHashMap<>();
   private static final Map<FLPVExams.Kind, Long> LAST_START = new ConcurrentHashMap<>();
   private static final Set<UUID> VEHICLES = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> TELEPORTING = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> PREVIEW = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Integer> READY = new ConcurrentHashMap<>();
   private static final ArrayDeque<Entity> STALE = new ArrayDeque<>();
   private static int ticks;
   public static boolean testNoVehicle;
   private static final int FLIP_TICKS = 50;
   private static final int LEAN_TICKS = 80;

   private FLPVExams() {
   }

   public static boolean inExam(UUID var0) {
      FLPVExams.Session var1 = var0 == null ? null : SESSIONS.get(var0);
      return var1 != null && var1.kind != FLPVExams.Kind.OBSTACLE;
   }

   public static FLPVExams.Kind examOf(UUID var0) {
      FLPVExams.Session var1 = var0 == null ? null : SESSIONS.get(var0);
      return var1 == null ? null : var1.kind;
   }

   public static int running(FLPVExams.Kind var0) {
      int var1 = 0;

      for (FLPVExams.Session var3 : SESSIONS.values()) {
         if (var3.kind == var0) {
            var1++;
         }
      }

      return var1;
   }

   public static boolean ready(FLPVExams.Kind var0) {
      return ready(var0, null) || ready(var0, FLPVTeam.RED) || ready(var0, FLPVTeam.BLUE);
   }

   public static boolean ready(FLPVExams.Kind var0, FLPVTeam var1) {
      FLPVExamConfig.Data var2 = FLPVExamConfig.get();
      if (!var2.enabled) {
         return false;
      } else {
         String var3 = sideKey(var1);

         return switch (var0) {
            case WEAPON -> FLPVExamConfig.spot(var2, "weapon", var3) != null;
            case DRIVE -> FLPVExamConfig.spot(var2, "drive", var3) != null && !FLPVExamConfig.route(var2, "drive", var3).isEmpty();
            case AIR -> FLPVExamConfig.spot(var2, "air", var3) != null && FLPVExamConfig.route(var2, "air", var3).size() >= 2;
            case OBSTACLE -> FLPVExamConfig.route(var2, "obstacle", var3).size() >= 2;
         };
      }
   }

   static String sideKey(FLPVTeam var0) {
      return var0 != null && var0.isPlayable() ? var0.configName() : null;
   }

   static String captionOf(FLPVExams.Kind var0, FLPVTeam var1) {
      String var2 = sideKey(var1);
      return "ЭКЗАМЕН · " + FLPVExamConfig.sideName(FLPVExamConfig.ownPlaces(FLPVExamConfig.get(), var0.word, var2) ? var2 : null);
   }

   public static boolean isExamVehicle(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         Entity var1 = IvfFleet.vehicleOf(var0);
         if (var1 == null) {
            var1 = var0;
         }

         return VEHICLES.contains(var1.getUUID()) || var1.getPersistentData().getBoolean("flpv_exam_vehicle");
      }
   }

   public static boolean examSeat(ServerPlayer var0, Entity var1) {
      FLPVExams.Session var2 = var0 == null ? null : SESSIONS.get(var0.getUUID());
      if (var2 != null && var2.vehicle != null && var1 != null) {
         Entity var3 = IvfFleet.vehicleOf(var1);
         if (var3 == null) {
            var3 = var1;
         }

         return var2.vehicle.equals(var3.getUUID()) || var1.getUUID().equals(var2.vehicle);
      } else {
         return false;
      }
   }

   public static boolean examGunAllowed(ServerPlayer var0, ItemStack var1) {
      FLPVExams.Session var2 = var0 == null ? null : SESSIONS.get(var0.getUUID());
      return var2 != null && var2.kind == FLPVExams.Kind.WEAPON && !var2.ending && FLPVRangeGun.ownedBy(var1, var0.getUUID());
   }

   public static boolean mayShootExamGun(ServerPlayer var0, ItemStack var1) {
      return examGunAllowed(var0, var1) && var0.getVehicle() == null && var0.isAlive() && !var0.isSpectator();
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var0.isAlive() && !var0.isSpectator() && FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         FLPVRecruitPath.onLicenser(var0);
         sendOpen(var0, var1, "");
      }
   }

   public static int price(FLPVExams.Kind var0) {
      return priceOf(var0);
   }

   private static int priceOf(FLPVExams.Kind var0) {
      FLPVExamConfig.Data var1 = FLPVExamConfig.get();

      return switch (var0) {
         case WEAPON -> var1.priceWeapon;
         case DRIVE -> var1.priceDrive;
         case AIR -> var1.priceAir;
         case OBSTACLE -> 0;
      };
   }

   private static int slotsOf(FLPVExams.Kind var0) {
      FLPVExamConfig.Data var1 = FLPVExamConfig.get();

      return switch (var0) {
         case WEAPON -> var1.slotsWeapon;
         case DRIVE -> var1.slotsDrive;
         case AIR -> var1.slotsAir;
         case OBSTACLE -> 64;
      };
   }

   static long startGapLeft(FLPVExams.Kind var0) {
      if (var0 != FLPVExams.Kind.DRIVE && var0 != FLPVExams.Kind.AIR) {
         return 0L;
      } else {
         Long var1 = LAST_START.get(var0);
         long var2 = var1 == null ? 0L : var1 + FLPVExamConfig.get().startGapSeconds * 1000L - System.currentTimeMillis();
         return var2 <= 0L ? 0L : (var2 + 999L) / 1000L;
      }
   }

   private static long pauseLeft(UUID var0) {
      Long var1 = COOLDOWN.get(var0);
      long var2 = var1 == null ? 0L : var1 - System.currentTimeMillis();
      return var2 <= 0L ? 0L : (var2 + 999L) / 1000L;
   }

   private static void sendOpen(ServerPlayer var0, FLPVDummyEntity var1, String var2) {
      FLPVExams.Kind[] var3 = new FLPVExams.Kind[]{FLPVExams.Kind.WEAPON, FLPVExams.Kind.DRIVE, FLPVExams.Kind.AIR};
      int[] var4 = new int[3];
      String[] var5 = new String[3];

      for (int var6 = 0; var6 < 3; var6++) {
         FLPVExams.Kind var7 = var3[var6];
         String var8 = refusal(var0, var1, var7, false);
         int var9;
         if (FLPVLicenses.has(var0.getUUID(), var7.licence)) {
            var9 = 1;
         } else if (SESSIONS.containsKey(var0.getUUID())) {
            var9 = 5;
         } else if (!ready(var7, FLPVTeams.teamOf(var0))) {
            var9 = 3;
         } else if (running(var7) >= slotsOf(var7) || startGapLeft(var7) > 0L) {
            var9 = 2;
         } else if (pauseLeft(var0.getUUID()) > 0L) {
            var9 = 4;
         } else {
            var9 = var8 == null ? 0 : 6;
         }

         var4[var6] = var9;
         var5[var6] = var8 == null ? "" : var8;
      }

      FLPVUserDataManager.UserData var10 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var11 = var10 == null ? 0 : var10.dollars;
      FLPVApps.send(var0, "exam", 1, var7x -> {
         var7x.writeInt(var1.getId());
         var7x.writeVarInt(var3.length);

         for (int var8x = 0; var8x < var3.length; var8x++) {
            var7x.writeByte(var3[var8x].id);
            var7x.writeVarInt(priceOf(var3[var8x]));
            var7x.writeByte(var4[var8x]);
            var7x.writeUtf(var5[var8x], 160);
            var7x.writeVarInt(slotsOf(var3[var8x]) - running(var3[var8x]));
         }

         var7x.writeUtf(var2 == null ? "" : var2, 200);
         var7x.writeVarInt(var11);
         var7x.writeVarInt(FLPVExamConfig.get().hitsPerGun);
         writeBriefing(var7x, FLPVTeams.teamOf(var0), var3);
      });
   }

   private static void writeBriefing(FriendlyByteBuf var0, FLPVTeam var1, FLPVExams.Kind[] var2) {
      FLPVExamConfig.Data var3 = FLPVExamConfig.get();

      for (FLPVExams.Kind var7 : var2) {
         String var8 = sideKey(var1);
         String var9 = var7 == FLPVExams.Kind.WEAPON ? "weapon" : (var7 == FLPVExams.Kind.DRIVE ? "drive" : "air");
         String var10 = var7 == FLPVExams.Kind.WEAPON ? null : vehicleOf(var7, var1);
         String[] var11 = var7 == FLPVExams.Kind.WEAPON ? gunsFor(var1) : null;
         var0.writeVarInt(var7 == FLPVExams.Kind.WEAPON ? var3.weaponMinutes : (var7 == FLPVExams.Kind.DRIVE ? var3.driveMinutes : var3.airMinutes));
         var0.writeVarInt((int)Math.round(radiusOf(var7)));
         var0.writeUtf(var11 != null ? gunName(var11[0]) : (var10 == null ? "" : clip(IvfFleet.name(var10))), 40);
         var0.writeUtf(var11 != null ? gunName(var11[1]) : "", 40);
         FLPVExamConfig.Point var12 = var7 == FLPVExams.Kind.WEAPON ? null : FLPVExamConfig.spot(var3, var9, var8);
         List<FLPVExamConfig.Point> var13 = var12 == null ? List.of() : FLPVExamConfig.route(var3, var9, var8);
         var0.writeVarInt(var13.size());

         for (FLPVExamConfig.Point var15 : var13) {
            var0.writeShort((int)Math.max(-32000L, Math.min(32000L, Math.round(var15.x - var12.x))));
            var0.writeShort((int)Math.max(-32000L, Math.min(32000L, Math.round(var15.y - var12.y))));
            var0.writeShort((int)Math.max(-32000L, Math.min(32000L, Math.round(var15.z - var12.z))));
         }
      }

      var0.writeVarInt(var3.warnSeconds);
      var0.writeVarInt(var3.failCooldownSeconds);
      var0.writeFloat((float)var3.landSpeed);
      var0.writeVarInt(var3.landSeconds);
   }

   private static String clip(String var0) {
      return var0 == null ? "" : (var0.length() > 40 ? var0.substring(0, 40) : var0);
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "exam", 2, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2 == null ? "" : var2, 200);
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (FLPVPacketLimiter.allow(var0, "exam", 4.0, 8.0)) {
         if (var1 == 3) {
            exit(var0);
         } else {
            int var3 = var2.readInt();
            if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var4 && var4.npcRole() == 11 && var4.isAlive()) {
               switch (var1) {
                  case 1:
                     FLPVExams.Kind var7 = FLPVExams.Kind.byId(var2.readByte());
                     if (var7 == null || var7 == FLPVExams.Kind.OBSTACLE) {
                        return;
                     }

                     String var6 = start(var0, var4, var7);
                     result(var0, var6 == null, var6 == null ? "Экзамен начат. Удачи!" : var6);
                     if (var6 != null) {
                        sendOpen(var0, var4, var6);
                     }
                     break;
                  case 2:
                     sendOpen(var0, var4, "");
               }
            }
         }
      }
   }

   public static String refusal(ServerPlayer var0, FLPVDummyEntity var1, FLPVExams.Kind var2, boolean var3) {
      FLPVExamConfig.Data var4 = FLPVExamConfig.get();
      if (!var4.enabled) {
         return "Экзамены выключены.";
      } else if (var2.licence != null && FLPVLicenses.has(var0.getUUID(), var2.licence)) {
         return "У вас уже есть эта лицензия.";
      } else if (!SESSIONS.containsKey(var0.getUUID()) && !FLPVExamStash.has(var0.getUUID())) {
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         if (!var5.isPlayable()) {
            return "Сначала вступите в сторону.";
         } else {
            if (var1 != null) {
               FLPVTeam var6 = FLPVTeam.byId(var1.getFactionId());
               if (var6.isPlayable() && var6 != var5) {
                  return "Это лицензиар другой стороны.";
               }

               if (!var1.isAlive() || var1.npcRole() != 11 || var0.level() != var1.level() || var0.distanceToSqr(var1) > var4.npcDistance * var4.npcDistance) {
                  return "Подойдите ближе к лицензиару.";
               }
            }

            if (!ready(var2, var5)) {
               return "Экзамен ещё не настроен оператором.";
            } else {
               long var13 = pauseLeft(var0.getUUID());
               if (var13 > 0L) {
                  return "После проваленного экзамена подождите ещё " + var13 + " с.";
               } else if (running(var2) >= slotsOf(var2)) {
                  return "Все места на экзамене заняты: подождите, пока кто-нибудь закончит.";
               } else {
                  long var8 = startGapLeft(var2);
                  if (var8 > 0L) {
                     return "Предыдущий экзаменуемый только что стартовал: подождите " + var8 + " с.";
                  } else if (!var0.isAlive() || var0.isSpectator()) {
                     return "Вы недоступны.";
                  } else if (var0.getVehicle() != null) {
                     return "Сначала выйдите из техники.";
                  } else if (FLPVKnockState.isKnocked(var0.getUUID())) {
                     return "Вы ранены.";
                  } else if (FLPVKpz.handsTied(var0) || FLPVKpz.isJailed(var0.getUUID()) || FLPVKpz.isEscorted(var0.getUUID())) {
                     return "Задержанные экзамен не сдают.";
                  } else if (FLPVPvpMode.active(var0)) {
                     return "Во время PvP battle экзамен не сдают.";
                  } else if (PvPManager.isInCombat(var0.getUUID())) {
                     return "Вы в бою: подождите минуту.";
                  } else {
                     if ((var2 == FLPVExams.Kind.DRIVE || var2 == FLPVExams.Kind.AIR) && !testNoVehicle) {
                        String var10 = vehicleOf(var2, var5);
                        if (var10 == null || !IvfFleet.available() || !IvfFleet.hasModel(var10)) {
                           return "Техника экзамена недоступна (IVF).";
                        }
                     }

                     if (var2 == FLPVExams.Kind.WEAPON && gunsFor(var5) == null) {
                        return "Для вашей стороны нет оружия экзамена.";
                     } else {
                        if (var3) {
                           int var14 = priceOf(var2);
                           String var11 = var0.getGameProfile().getName();
                           if (var14 > 0) {
                              if (FLPVUserDataManager.isProfileSyncPending(var11)) {
                                 return "Профиль ещё загружается: попробуйте через минуту.";
                              }

                              FLPVUserDataManager.UserData var12 = FLPVUserDataManager.getUserData(var0.getUUID(), var11);
                              if (var12 == null || var12.dollars < var14) {
                                 return "Не хватает денег: экзамен стоит " + var14 + " $.";
                              }
                           }
                        }

                        return null;
                     }
                  }
               }
            }
         }
      } else {
         return "Вы уже сдаёте экзамен.";
      }
   }

   private static String vehicleOf(FLPVExams.Kind var0, FLPVTeam var1) {
      FLPVExamConfig.Data var2 = FLPVExamConfig.get();
      Map var3 = var0 == FLPVExams.Kind.AIR ? var2.airVehicle : var2.driveVehicle;
      String var4 = (String)var3.get(var1.configName());
      return var4 != null && !var4.isBlank() ? var4.trim() : null;
   }

   static String[] gunsFor(FLPVTeam var0) {
      List var1 = FLPVExamConfig.get().weaponGuns.get(var0.configName());
      String var2 = null;
      String var3 = null;
      if (var1 != null && var1.size() >= 2) {
         var2 = (String)var1.get(0);
         var3 = (String)var1.get(1);
      } else {
         FLPVArsenal.Gun var4 = FLPVRecruitPath.pistolOf(var0);
         if (var4 != null) {
            var2 = var4.gunId();
         }

         for (String var8 : new String[]{"rifle", "carbine", "smg"}) {
            for (FLPVArsenal.Gun var10 : FLPVArsenal.side(var0.configName())) {
               if (var8.equals(var10.cls()) && var3 == null) {
                  var3 = var10.gunId();
               }
            }

            if (var3 != null) {
               break;
            }
         }
      }

      if (var2 != null && var3 != null) {
         ResourceLocation var11 = ResourceLocation.tryParse(var2);
         ResourceLocation var12 = ResourceLocation.tryParse(var3);
         return var11 != null && var12 != null && !TimelessAPI.getCommonGunIndex(var11).isEmpty() && !TimelessAPI.getCommonGunIndex(var12).isEmpty()
            ? new String[]{var2, var3}
            : null;
      } else {
         return null;
      }
   }

   private static String gunName(String var0) {
      String var1 = var0;

      for (FLPVArsenal.Gun var3 : FLPVArsenal.GUNS) {
         if (var3.gunId().equals(var0)) {
            var1 = var3.name();
            break;
         }
      }

      return var1.length() > 40 ? var1.substring(0, 40) : var1;
   }

   public static String start(ServerPlayer var0, FLPVDummyEntity var1, FLPVExams.Kind var2) {
      String var3 = refusal(var0, var1, var2, true);
      if (var3 != null) {
         return var3;
      } else {
         FLPVExamConfig.Data var4 = FLPVExamConfig.get();
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         MinecraftServer var6 = var0.getServer();

         FLPVExamConfig.Point var7 = switch (var2) {
            case WEAPON, DRIVE, AIR -> FLPVExamConfig.spot(var4, var2.word, sideKey(var5));
            default -> null;
         };
         ServerLevel var8 = var6 != null && var7 != null ? FLPVExamStash.levelOf(var6, var7.dim) : null;
         if (var8 == null) {
            return "Мир места экзамена не найден.";
         } else {
            String[] var9 = var2 == FLPVExams.Kind.WEAPON ? gunsFor(var5) : null;
            int var10 = 0;

            boolean var11;
            do {
               var11 = false;

               for (FLPVExams.Session var13 : SESSIONS.values()) {
                  if (var13.kind == var2 && var13.slot == var10) {
                     var11 = true;
                  }
               }

               if (var11) {
                  var10++;
               }
            } while (var11);

            ArrayList var16 = new ArrayList();
            if (var2 == FLPVExams.Kind.DRIVE || var2 == FLPVExams.Kind.AIR) {
               for (FLPVExamConfig.Point var14 : FLPVExamConfig.route(var4, var2.word, sideKey(var5))) {
                  var16.add(var14.copy());
               }
            }

            int var18 = var2 == FLPVExams.Kind.WEAPON ? var4.weaponMinutes : (var2 == FLPVExams.Kind.DRIVE ? var4.driveMinutes : var4.airMinutes);
            int var19 = priceOf(var2);
            if (!FLPVExamStash.take(var0, var2.word)) {
               return "Не удалось сдать вещи на хранение: экзамен не начат.";
            } else if (!charge(var0, var5, var19, var2)) {
               FLPVExamStash.giveBack(var0, false);
               return "Не удалось списать деньги: экзамен не начат.";
            } else {
               FLPVExams.Session var15 = new FLPVExams.Session(var0, var2, var10, var19, var16, var18);
               var15.start = slotPoint(var7, var10, var2 == FLPVExams.Kind.WEAPON ? 1.5 : var4.slotSpacing);
               SESSIONS.put(var0.getUUID(), var15);
               if ((var2 == FLPVExams.Kind.DRIVE || var2 == FLPVExams.Kind.AIR) && !testNoVehicle) {
                  LAST_START.put(var2, System.currentTimeMillis());
               }

               var0.sendSystemMessage(Component.literal("§6[Лицензиар] §fВас телепортирует на место сдачи экзамена."));
               teleport(var0, var8, var15.start.x, var15.start.y, var15.start.z, var15.start.yaw, 0.0F);
               if (var2 == FLPVExams.Kind.WEAPON) {
                  var15.gunIds[0] = var9[0];
                  var15.gunIds[1] = var9[1];
                  var15.gunNames[0] = gunName(var9[0]);
                  var15.gunNames[1] = gunName(var9[1]);
                  giveGuns(var0, var15);
                  FLPVLicenceGates.syncState(var0, false);
                  var0.sendSystemMessage(
                     Component.literal(
                        "§6[Экзамен] §fПоразите §e"
                           + var4.hitsPerGun
                           + "§f мишеней из §e"
                           + var15.gunNames[0]
                           + "§f и §e"
                           + var4.hitsPerGun
                           + "§f из §e"
                           + var15.gunNames[1]
                           + "§f. Не уходите с места экзамена."
                     )
                  );
               } else {
                  var15.phase = testNoVehicle ? FLPVExams.Phase.RUN : FLPVExams.Phase.PREPARE;
                  var0.sendSystemMessage(
                     Component.literal(
                        "§6[Экзамен] §f"
                           + (
                              var2 == FLPVExams.Kind.DRIVE
                                 ? "Проезжайте ворота по порядку до финиша. Не покидайте зону экзамена."
                                 : "Пролетите кольца по порядку и сядьте на площадку. Клавиши подскажет карточка справа."
                           )
                     )
                  );
               }

               sendRoute(var0, var15);
               sendState(var0, var15);
               FLPVActionLog.log(var15.name, "Лицензиар", "начал экзамен", var2.label + ", " + var19 + " $");
               return null;
            }
         }
      }
   }

   private static FLPVExamConfig.Point slotPoint(FLPVExamConfig.Point var0, int var1, double var2) {
      FLPVExamConfig.Point var4 = var0.copy();
      if (var1 <= 0) {
         return var4;
      } else {
         double var5 = Math.toRadians(var0.yaw);
         int var7 = (var1 + 1) / 2 * (var1 % 2 == 1 ? 1 : -1);
         var4.x = var4.x + -Math.cos(var5) * var2 * var7;
         var4.z = var4.z + -Math.sin(var5) * var2 * var7;
         return var4;
      }
   }

   private static boolean charge(ServerPlayer var0, FLPVTeam var1, int var2, FLPVExams.Kind var3) {
      if (var2 <= 0) {
         return true;
      } else {
         String var4 = var0.getGameProfile().getName();
         FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var0.getUUID(), var4);
         if (var5 != null && var5.dollars >= var2) {
            FLPVBank.note(var4, "Экзамен: " + var3.label);
            var5.dollars -= var2;
            FLPVUserDataManager.saveUserData(var0.getUUID(), var5);
            FLPVUserDataManager.triggerSync(var0);
            if (var1.isPlayable()) {
               FLPVTreasury.addDollars(var1, var2);
               FLPVTreasuryLog.record(var1, 0, FLPVTreasuryLog.Kind.INCOME, var4, var2, 0, "экзамен: " + var3.label.toLowerCase(Locale.ROOT));
               if (var0.getServer() != null) {
                  FLPVTreasury.syncTeam(var0.getServer(), var1);
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static void refund(ServerPlayer var0, FLPVExams.Session var1) {
      if (var1.price > 0) {
         FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var1.id, var1.name);
         if (var2 != null) {
            FLPVBank.note(var1.name, "Возврат за экзамен");
            var2.dollars = (int)Math.min(2147483647L, (long)var2.dollars + var1.price);
            FLPVUserDataManager.saveUserData(var1.id, var2);
            if (var0 != null) {
               FLPVUserDataManager.triggerSync(var0);
            }

            if (var1.team.isPlayable()) {
               FLPVTreasury.takeDollars(var1.team, var1.price);
               FLPVTreasuryLog.record(var1.team, 0, FLPVTreasuryLog.Kind.SPEND, var1.name, var1.price, 0, "возврат за экзамен");
            }
         }
      }
   }

   private static void giveGuns(ServerPlayer var0, FLPVExams.Session var1) {
      Inventory var2 = var0.getInventory();
      boolean var3 = false;

      for (int var4 = 0; var4 < 2; var4++) {
         if (!hasGun(var0, var4)) {
            ItemStack var5 = buildGun(var0, var1.gunIds[var4], var4);
            if (!var5.isEmpty()) {
               var3 = true;
               if (var2.getItem(var4).isEmpty()) {
                  var2.setItem(var4, var5);
               } else if (!var2.add(var5)) {
                  FLPV.LOGGER.warn("[Exam] no room for the exam gun of {}", var1.name);
               }
            }
         }
      }

      if (var3) {
         var2.selected = 0;
         if (var0.connection != null) {
            var0.connection.send(new ClientboundSetCarriedItemPacket(0));
         }

         var0.inventoryMenu.broadcastChanges();
      }
   }

   private static boolean hasGun(ServerPlayer var0, int var1) {
      Inventory var2 = var0.getInventory();

      for (int var3 = 0; var3 < var2.getContainerSize(); var3++) {
         ItemStack var4 = var2.getItem(var3);
         if (FLPVRangeGun.isExam(var4) && FLPVRangeGun.ownedBy(var4, var0.getUUID()) && var4.getTag().getInt("FlpvExamIdx") == var1) {
            return true;
         }
      }

      return false;
   }

   static ItemStack buildGun(ServerPlayer var0, String var1, int var2) {
      try {
         ResourceLocation var3 = ResourceLocation.tryParse(var1);
         CommonGunIndex var4 = var3 == null ? null : (CommonGunIndex)TimelessAPI.getCommonGunIndex(var3).orElse(null);
         if (var4 == null) {
            return ItemStack.EMPTY;
         } else {
            List var5 = var4.getGunData().getFireModeSet();
            FireMode var6 = var5 != null && !var5.isEmpty() ? (var5.contains(FireMode.SEMI) ? FireMode.SEMI : (FireMode)var5.get(0)) : FireMode.SEMI;
            ItemStack var7 = GunItemBuilder.create().setId(var3).setCount(1).setFireMode(var6).setAmmoInBarrel(true).setAmmoCount(0).forceBuild();
            IGun var8 = IGun.getIGunOrNull(var7);
            if (var8 == null) {
               return ItemStack.EMPTY;
            } else {
               var8.setAttachmentLock(var7, true);
               var8.setCurrentAmmoCount(var7, Math.max(1, AttachmentDataUtils.getAmmoCountWithAttachment(var7, var4.getGunData())));
               var8.setMaxDummyAmmoAmount(var7, Integer.MAX_VALUE);
               var8.setDummyAmmoAmount(var7, FLPVGunsmithConfig.get().dummyAmmo);
               CompoundTag var9 = var7.getOrCreateTag();
               var9.putBoolean("FlpvRangeGun", true);
               var9.putBoolean("FlpvExamGun", true);
               var9.putUUID("FlpvRangeOwner", var0.getUUID());
               var9.putInt("FlpvExamIdx", var2);
               var7.setHoverName(Component.literal("§eЭкзамен: " + gunName(var1)));
               return var7;
            }
         }
      } catch (Throwable var10) {
         FLPV.LOGGER.warn("[Exam] the exam gun {} could not be built: {}", var1, var10.toString());
         return ItemStack.EMPTY;
      }
   }

   private static void refill(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();
      int var2 = FLPVGunsmithConfig.get().dummyAmmo;

      for (int var3 = 0; var3 < var1.getContainerSize(); var3++) {
         ItemStack var4 = var1.getItem(var3);
         if (FLPVRangeGun.isExam(var4)) {
            IGun var5 = IGun.getIGunOrNull(var4);
            if (var5 != null && var5.getDummyAmmoAmount(var4) < var2 / 3) {
               var5.setDummyAmmoAmount(var4, var2);
            }
         }
      }
   }

   private static void keepHandsClean(ServerPlayer var0, FLPVExams.Session var1) {
      Inventory var2 = var0.getInventory();
      boolean var3 = false;
      ArrayList var4 = new ArrayList();

      for (int var5 = 0; var5 < var2.getContainerSize(); var5++) {
         ItemStack var6 = var2.getItem(var5);
         if (!var6.isEmpty() && (var1.kind != FLPVExams.Kind.WEAPON || !FLPVRangeGun.isExam(var6) || !FLPVRangeGun.ownedBy(var6, var0.getUUID()))) {
            if (!FLPVRangeGun.is(var6)) {
               var4.add(var6.copy());
            }

            var2.setItem(var5, ItemStack.EMPTY);
            var3 = true;
         }
      }

      ArrayList<ItemStack> var8 = new ArrayList<>();
      FLPVExamStash.forEachCurio(var0, (var1x, var2x, var3x, var4x, var5x) -> {
         var8.add(var4x.copy());
         var5x.setStackInSlot(var2x, ItemStack.EMPTY);
      });

      for (ItemStack var7 : var8) {
         if (!FLPVRangeGun.is(var7)) {
            var4.add(var7);
         }

         var3 = true;
      }

      FLPVExamStash.addExtras(var0.getUUID(), var4);
      if (var3) {
         var0.inventoryMenu.broadcastChanges();
      }
   }

   private static void clearSnow(ServerLevel var0, double var1, double var3, double var5) {
      BlockPos var7 = BlockPos.containing(var1, var3, var5);

      for (BlockPos var9 : BlockPos.betweenClosed(var7.offset(-4, -1, -4), var7.offset(4, 3, 4))) {
         if (var0.getChunkSource().getChunkNow(var9.getX() >> 4, var9.getZ() >> 4) != null) {
            BlockState var10 = var0.getBlockState(var9);
            if (var10.is(Blocks.SNOW) || var10.is(Blocks.POWDER_SNOW)) {
               var0.setBlock(var9, Blocks.AIR.defaultBlockState(), 3);
            }
         }
      }
   }

   private static boolean spawnVehicle(ServerPlayer var0, FLPVExams.Session var1) {
      return spawnVehicle(var0, var1, var1.start.x, var1.start.y, var1.start.z, var1.start.yaw);
   }

   private static boolean spawnVehicle(ServerPlayer var0, FLPVExams.Session var1, double var2, double var4, double var6, float var8) {
      ServerLevel var9 = var0.serverLevel();
      String var10 = vehicleOf(var1.kind, var1.team);
      if (var10 == null) {
         return false;
      } else {
         Entity var11 = null;
         clearSnow(var9, var2, var4, var6);

         for (int var12 = 0; var12 < 6 && var11 == null; var12++) {
            var11 = IvfFleet.spawn(var9, var10, null, null, var2, var4 + var12, var6, var8, null);
         }

         if (var11 == null) {
            return false;
         } else {
            var11.getPersistentData().putBoolean("flpv_exam_vehicle", true);
            var11.getPersistentData().putString("flpv_exam_owner", var1.id.toString());
            VEHICLES.add(var11.getUUID());
            var1.vehicle = var11.getUUID();
            var1.vehicleDim = var9.dimension().location().toString();
            disarm(var11);
            if (!IvfFleet.seatDriver(var11, var0)) {
               remove(var11, null);
               var1.vehicle = null;
               return false;
            } else {
               return true;
            }
         }
      }
   }

   public static void disarm(Entity var0) {
      try {
         Method var8 = var0.getClass().getMethod("weapons");
         Object var9 = var8.invoke(var0);
         var9.getClass().getMethod("shownRounds", int.class).invoke(var9, 0);
         Method var3 = var0.getClass().getMethod("unhang", int.class);

         for (int var4 = 0; var4 < 6; var4++) {
            var3.invoke(var0, var4);
         }

         return;
      } catch (NoSuchMethodException var6) {
      } catch (Throwable var7) {
         FLPV.LOGGER.debug("[Exam] disarm by the API failed: {}", var7.toString());
      }

      try {
         CompoundTag var1 = var0.saveWithoutId(new CompoundTag());
         if (!var1.contains("Weapons", 10)) {
            return;
         }

         CompoundTag var2 = var1.getCompound("Weapons");
         if (var2.getInt("Gun") <= 0) {
            return;
         }

         var2.putInt("Gun", 0);
         var1.put("Weapons", var2);
         var0.load(var1);
      } catch (Throwable var5) {
         FLPV.LOGGER.debug("[Exam] disarm failed: {}", var5.toString());
      }
   }

   private static boolean leaning(Entity var0) {
      Vec3 var1 = IvfFleet.worldPoint(var0, 0.0, 0.0, 0.0);
      Vec3 var2 = IvfFleet.worldPoint(var0, 0.0, 1.0, 0.0);
      return var1 != null && var2 != null && var2.y - var1.y < 0.82;
   }

   private static boolean rightUp(ServerPlayer var0, FLPVExams.Session var1, Entity var2) {
      double var3 = var2.getX();
      double var5 = Math.floor(var2.getBoundingBox().minY) + 0.5;
      double var7 = var2.getZ();
      float var9 = IvfFleet.headingYaw(var2);
      if (!Float.isFinite(var9)) {
         var9 = var2.getYRot();
      }

      remove(var2, var1);
      var1.vehicle = null;
      boolean var10 = spawnVehicle(var0, var1, var3, var5, var7, var9) || spawnVehicle(var0, var1);
      var1.ending = false;
      var1.haveLast = false;
      var1.flipTicks = 0;
      if (!var10) {
         fail(var0, var1, "технику не удалось поставить на колёса.", true);
         return false;
      } else {
         var0.displayClientMessage(Component.literal("§eТехника поставлена на колёса, продолжайте экзамен."), true);
         return true;
      }
   }

   private static Entity vehicleEntity(ServerPlayer var0, FLPVExams.Session var1) {
      if (var1.vehicle == null) {
         return null;
      } else {
         Entity var2 = var0.getRootVehicle();
         return var2 != null && var2 != var0 && var1.vehicle.equals(var2.getUUID()) ? var2 : var0.serverLevel().getEntity(var1.vehicle);
      }
   }

   private static Entity vehicleInItsWorld(FLPVExams.Session var0) {
      if (var0.vehicle != null && var0.vehicleDim != null) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         ServerLevel var2 = var1 == null ? null : FLPVExamStash.levelOf(var1, var0.vehicleDim);
         return var2 == null ? null : var2.getEntity(var0.vehicle);
      } else {
         return null;
      }
   }

   private static void remove(Entity var0, FLPVExams.Session var1) {
      if (var0 != null) {
         if (var1 != null) {
            var1.ending = true;
         }

         try {
            IvfFleet.remove(var0);
         } catch (Throwable var3) {
            var0.discard();
         }

         if (!var0.isRemoved()) {
            var0.discard();
         }

         VEHICLES.remove(var0.getUUID());
      }
   }

   static void teleport(ServerPlayer var0, ServerLevel var1, double var2, double var4, double var6, float var8, float var9) {
      TELEPORTING.add(var0.getUUID());

      try {
         var0.teleportTo(var1, var2, var4, var6, var8, var9);
      } finally {
         TELEPORTING.remove(var0.getUUID());
      }
   }

   private static void pass(ServerPlayer var0, FLPVExams.Session var1) {
      String var2;
      if (var1.kind == FLPVExams.Kind.OBSTACLE) {
         FLPVPromotion.addObstacleCompletion(var0);
         var2 = "Полоса препятствий пройдена — задание засчитано!";
      } else {
         FLPVLicenses.grant(var1.id, var1.kind.licence, "Лицензиар (экзамен)");
         var2 = "Экзамен сдан — ваша лицензия у вас!";
      }

      finish(var0, var1, true, var2, false);
      var0.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.0F);
      var0.sendSystemMessage(Component.literal("§a[Экзамен] " + var2));
      FLPVActionLog.log(var1.name, "Лицензиар", "сдал экзамен", var1.kind.label);
   }

   static void fail(ServerPlayer var0, FLPVExams.Session var1, String var2, boolean var3) {
      if (!var1.ending) {
         if (!var3) {
            COOLDOWN.put(
               var1.id, System.currentTimeMillis() + (var1.kind == FLPVExams.Kind.OBSTACLE ? 5000L : FLPVExamConfig.get().failCooldownSeconds * 1000L)
            );
         }

         if (var3) {
            refund(var0, var1);
         }

         var1.refunded = var3 && var1.price > 0;
         String var4 = (var1.kind == FLPVExams.Kind.OBSTACLE ? "Полоса не пройдена: " : "Экзамен провален: ")
            + var2
            + (var3 && var1.price > 0 ? " Деньги возвращены." : "");
         finish(var0, var1, false, var4, var2.startsWith("смерть"));
         if (var0 != null) {
            var0.sendSystemMessage(Component.literal("§c[Экзамен] " + var4));
            var0.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.MASTER, 0.8F, 1.0F);
         }

         FLPVActionLog.log(var1.name, "Лицензиар", "экзамен провален", var1.kind.label + ": " + var2 + (var3 ? " (возврат)" : ""));
      }
   }

   private static void finish(ServerPlayer var0, FLPVExams.Session var1, boolean var2, String var3, boolean var4) {
      var1.ending = true;
      SESSIONS.remove(var1.id);
      Entity var5 = var0 != null ? vehicleEntity(var0, var1) : null;
      if (var5 == null) {
         var5 = vehicleInItsWorld(var1);
      }

      if (var5 != null) {
         remove(var5, var1);
      } else if (var1.vehicle != null) {
         VEHICLES.remove(var1.vehicle);
      }

      if (var1.kind == FLPVExams.Kind.OBSTACLE) {
         if (var0 != null) {
            sendEnd(var0, var1, var2, var3);
         }
      } else {
         if (var0 != null) {
            FLPVRangeGun.stripAll(var0);
            boolean var6 = FLPVKnockState.isKnocked(var0.getUUID());
            boolean var7 = var0.isAlive() && !var0.isSpectator() && !var4 && !var6 && var0.connection != null;
            boolean var8 = FLPVExamStash.get(var1.id) != null && var0.level().dimension().location().toString().equals(FLPVExamStash.get(var1.id).dim);
            if (!var7 || !var8 && var0.hasDisconnected()) {
               FLPVExamStash.markEnded(var1.id, !var4 && !var6);
            } else {
               FLPVExamStash.giveBack(var0, true);
            }

            if (var1.kind == FLPVExams.Kind.WEAPON) {
               FLPVLicenceGates.syncState(var0, false);
            }

            sendEnd(var0, var1, var2, var3);
         } else {
            FLPVExamStash.markEnded(var1.id, true);
         }
      }
   }

   private static void sendEnd(ServerPlayer var0, FLPVExams.Session var1, boolean var2, String var3) {
      FLPVApps.send(var0, "exam", 5, var3x -> {
         var3x.writeBoolean(var2);
         var3x.writeByte(var1.kind.id);
         var3x.writeUtf(var3, 200);
         int var4 = FLPVExamConfig.get().hitsPerGun;
         boolean var5 = var1.kind == FLPVExams.Kind.WEAPON;
         var3x.writeVarInt(var5 ? Math.min(var4, var1.hits[0]) + Math.min(var4, var1.hits[1]) : Math.min(var1.route.size(), var1.next));
         var3x.writeVarInt(var5 ? var4 * 2 : var1.route.size());
         var3x.writeVarInt((int)Math.max(0L, (System.currentTimeMillis() - var1.startedAt) / 1000L));
         var3x.writeVarInt((int)Math.max(0L, (var1.deadline - var1.startedAt) / 1000L));
         var3x.writeVarInt(var2 ? 0 : (int)Math.max(0L, (COOLDOWN.getOrDefault(var1.id, 0L) - System.currentTimeMillis() + 999L) / 1000L));
         var3x.writeByte(var1.refunded ? 2 : (var1.price > 0 ? 1 : 0));
         var3x.writeVarInt(var1.outs);
         var3x.writeVarInt(var1.flips);
      });
      FLPVApps.send(var0, "exam", 4, var0x -> {
         var0x.writeByte(0);
         var0x.writeVarInt(0);
         var0x.writeVarInt(0);
      });
      FLPVApps.send(var0, "exam", 3, var0x -> var0x.writeBoolean(false));
   }

   private static void sendRoute(ServerPlayer var0, FLPVExams.Session var1) {
      List<FLPVExamConfig.Point> var2 = var1.route;
      FLPVApps.send(
         var0,
         "exam",
         4,
         var2x -> {
            var2x.writeByte(var1.kind.id);
            var2x.writeVarInt(var2.size());

            for (FLPVExamConfig.Point var4 : var2) {
               var2x.writeDouble(var4.x);
               var2x.writeDouble(var4.y);
               var2x.writeDouble(var4.z);
            }

            var2x.writeVarInt(var1.next);
            FLPVExamConfig.Data var5 = FLPVExamConfig.get();
            var2x.writeFloat(
               (float)(var1.kind == FLPVExams.Kind.AIR ? var5.airRing : (var1.kind == FLPVExams.Kind.OBSTACLE ? var5.obstacleMarker : var5.driveMarker))
            );
            var2x.writeFloat(
               (float)(var1.kind == FLPVExams.Kind.AIR ? var5.landRadius : (var1.kind == FLPVExams.Kind.OBSTACLE ? var5.obstacleFinal : var5.finalRadius))
            );
            var2x.writeBoolean(false);
            var2x.writeUtf(captionOf(var1.kind, var1.team), 60);
            var2x.writeFloat((float)radiusOf(var1.kind));
            var2x.writeDouble(var1.start == null ? ((FLPVExamConfig.Point)var2.get(0)).x : var1.start.x);
            var2x.writeDouble(var1.start == null ? ((FLPVExamConfig.Point)var2.get(0)).z : var1.start.z);
         }
      );
   }

   private static void sendState(ServerPlayer var0, FLPVExams.Session var1) {
      FLPVExamConfig.Data var2 = FLPVExamConfig.get();
      long var3 = Math.max(0L, (var1.deadline - System.currentTimeMillis()) / 1000L);
      int var5 = var1.outTicks > 0 ? Math.max(0, var2.warnSeconds - var1.outTicks / 20) : -1;

      String var6 = switch (var1.kind) {
         case WEAPON -> "Поразите мишени из каждого оружия";
         case DRIVE -> var1.phase == FLPVExams.Phase.PREPARE ? "Машина подаётся…" : "Проезжайте ворота по порядку до финиша";
         case AIR -> var1.phase == FLPVExams.Phase.PREPARE
            ? "Вертолёт подаётся…"
            : (var1.next >= var1.route.size() - 1 ? "Сядьте на площадку" : "Пролетите кольца по порядку, затем посадка");
         case OBSTACLE -> "Бегите по меткам до финиша";
      };
      int var7 = var1.route.size();
      FLPVApps.send(var0, "exam", 3, var7x -> {
         var7x.writeBoolean(true);
         var7x.writeByte(var1.kind.id);
         var7x.writeUtf(var6, 120);
         if (var1.kind == FLPVExams.Kind.WEAPON) {
            var7x.writeUtf(var1.gunNames[0], 40);
            var7x.writeVarInt(Math.min(var2.hitsPerGun, var1.hits[0]));
            var7x.writeVarInt(var2.hitsPerGun);
            var7x.writeUtf(var1.gunNames[1], 40);
            var7x.writeVarInt(Math.min(var2.hitsPerGun, var1.hits[1]));
            var7x.writeVarInt(var2.hitsPerGun);
         } else {
            var7x.writeUtf(var1.kind == FLPVExams.Kind.AIR ? "Кольца и посадка" : (var1.kind == FLPVExams.Kind.DRIVE ? "Ворота" : "Метки"), 40);
            var7x.writeVarInt(Math.min(var7, var1.next));
            var7x.writeVarInt(var7);
            var7x.writeUtf("", 40);
            var7x.writeVarInt(0);
            var7x.writeVarInt(0);
         }

         var7x.writeVarInt((int)var3);
         var7x.writeVarInt(var5);
         var7x.writeVarInt(var1.distNext);
         var7x.writeByte(var1.phase == FLPVExams.Phase.PREPARE ? 0 : 1);
         var7x.writeVarInt((int)Math.max(1L, (var1.deadline - var1.startedAt) / 1000L));
         var7x.writeByte(var1.landMask);
         var7x.writeFloat((float)var2.landSpeed);
         var7x.writeVarInt(var2.landSeconds);
         var7x.writeBoolean(var1.flipTicks > 20);
         var7x.writeVarInt(var1.outs);
         var7x.writeVarInt(var1.flips);
      });
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == net.minecraftforge.event.TickEvent.Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            ticks++;

            Entity var2;
            while ((var2 = STALE.poll()) != null) {
               try {
                  if (!var2.isRemoved()) {
                     IvfFleet.remove(var2);
                  }

                  if (!var2.isRemoved()) {
                     var2.discard();
                  }
               } catch (Throwable var8) {
               }
            }

            if (!SESSIONS.isEmpty() || ticks % 20 == 0) {
               for (FLPVExams.Session var3 : new ArrayList<>(SESSIONS.values())) {
                  ServerPlayer var4 = var1.getPlayerList().getPlayer(var3.id);

                  try {
                     if (var4 == null) {
                        fail(null, var3, "выход с сервера.", false);
                     } else {
                        tickSession(var4, var3);
                     }
                  } catch (Throwable var7) {
                     FLPV.LOGGER.warn("[Exam] the tick of {} failed", var3.name, var7);
                  }
               }

               if (ticks % 20 == 0) {
                  for (ServerPlayer var11 : var1.getPlayerList().getPlayers()) {
                     try {
                        tickIdle(var11);
                     } catch (Throwable var6) {
                        FLPV.LOGGER.debug("[Exam] idle tick failed for {}", var11.getGameProfile().getName(), var6);
                     }
                  }

                  COOLDOWN.values().removeIf(var0x -> var0x < System.currentTimeMillis());
               }
            }
         }
      }
   }

   private static void tickIdle(ServerPlayer var0) {
      if (!SESSIONS.containsKey(var0.getUUID())) {
         FLPVExamStash.Rec var1 = FLPVExamStash.get(var0.getUUID());
         if (var1 == null) {
            obstacleIdle(var0);
         } else {
            if (var1.ended
               && var0.isAlive()
               && !var0.isSpectator()
               && !FLPVKnockState.isKnocked(var0.getUUID())
               && FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
               if (READY.merge(var0.getUUID(), 1, Integer::sum) >= 3) {
                  READY.remove(var0.getUUID());
                  FLPVExamStash.giveBack(var0, true);
               }
            } else {
               READY.remove(var0.getUUID());
            }
         }
      }
   }

   private static void tickSession(ServerPlayer var0, FLPVExams.Session var1) {
      FLPVExamConfig.Data var2 = FLPVExamConfig.get();
      boolean var3 = (ticks + var1.id.hashCode()) % 20 == 0;
      if (!var0.isAlive() || var0.getHealth() <= 0.0F) {
         fail(var0, var1, "смерть.", false);
      } else if (var0.isSpectator()) {
         fail(var0, var1, "смерть.", false);
      } else if (System.currentTimeMillis() > var1.deadline) {
         fail(var0, var1, "время вышло.", false);
      } else if (var1.kind == FLPVExams.Kind.OBSTACLE
         || !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVKpz.handsTied(var0) && !FLPVKpz.isJailed(var0.getUUID())) {
         if (var1.phase == FLPVExams.Phase.PREPARE) {
            var1.prepareTicks++;
            BlockPos var18 = BlockPos.containing(var1.start.x, var1.start.y, var1.start.z);
            if (var0.serverLevel().isPositionEntityTicking(var18) && var1.prepareTicks >= 10) {
               if (spawnVehicle(var0, var1)) {
                  var1.phase = FLPVExams.Phase.RUN;
                  sendRoute(var0, var1);
                  sendState(var0, var1);
               } else if (var1.prepareTicks > 60) {
                  fail(var0, var1, "техника не смогла появиться (место занято).", true);
               }
            } else if (var1.prepareTicks > 300) {
               fail(var0, var1, "место экзамена не загрузилось.", true);
            }
         } else {
            Entity var4 = var0;
            if (var1.kind != FLPVExams.Kind.DRIVE && var1.kind != FLPVExams.Kind.AIR) {
               if (var1.kind == FLPVExams.Kind.OBSTACLE && (var0.getVehicle() != null || var0.getAbilities().flying || var0.isFallFlying())) {
                  fail(var0, var1, "полосу проходят только бегом.", false);
                  return;
               }
            } else if (!testNoVehicle) {
               Entity var5 = vehicleEntity(var0, var1);
               if (var5 == null || var5.isRemoved() || IvfFleet.isDestroyed(var5)) {
                  fail(var0, var1, var1.kind == FLPVExams.Kind.AIR ? "крушение." : "машина разбита.", false);
                  return;
               }

               if (var0.getRootVehicle() != var5) {
                  fail(var0, var1, "вы покинули технику.", false);
                  return;
               }

               var4 = var5;
               boolean var6 = IvfFleet.isOverturned(var5) && IvfFleet.speed(var5) < 2.0;
               if (var6 || IvfFleet.speed(var5) < 0.6 && leaning(var5)) {
                  if (++var1.flipTicks >= (var6 ? 50 : 80)) {
                     var1.flips++;
                     rightUp(var0, var1, var5);
                     return;
                  }
               } else {
                  var1.flipTicks = 0;
               }

               if (var1.kind == FLPVExams.Kind.AIR && ticks % 200 == 0) {
                  disarm(var5);
               }
            }

            double var19 = var4.getX();
            double var7 = var4.getY();
            double var9 = var4.getZ();
            if (!var1.haveLast) {
               var1.lastX = var19;
               var1.lastY = var7;
               var1.lastZ = var9;
               var1.haveLast = true;
            }

            double var11 = Math.sqrt(sq(var19 - var1.lastX) + sq(var7 - var1.lastY) + sq(var9 - var1.lastZ));
            if (var11 > 60.0) {
               fail(var0, var1, "телепорт с места экзамена.", false);
            } else {
               var1.speed = var1.speed * 0.8 + var11 * 20.0 * 0.2;
               if (var1.kind != FLPVExams.Kind.WEAPON && var1.next < var1.route.size()) {
                  boolean var13 = var1.next == var1.route.size() - 1;
                  FLPVExamConfig.Point var14 = var1.route.get(var1.next);
                  boolean var15;
                  if (var1.kind == FLPVExams.Kind.AIR && var13) {
                     int var22 = (Math.sqrt(sq(var19 - var14.x) + sq(var9 - var14.z)) <= var2.landRadius ? 1 : 0)
                        | (Math.abs(var7 - var14.y) <= 4.0 ? 2 : 0)
                        | (var1.speed <= var2.landSpeed ? 4 : 0);
                     var1.landTicks = var22 == 7 ? var1.landTicks + 1 : 0;
                     var15 = var1.landTicks >= Math.max(1, var2.landSeconds * 20);
                     if (!var15 && var22 != var1.landMask && ticks % 5 == 0) {
                        var1.landMask = var22;
                        sendState(var0, var1);
                     }
                  } else if (var1.kind == FLPVExams.Kind.AIR) {
                     var15 = segDist3(var1.lastX, var1.lastY, var1.lastZ, var19, var7, var9, var14.x, var14.y, var14.z) <= var2.airRing;
                  } else {
                     double var16 = var13
                        ? (var1.kind == FLPVExams.Kind.OBSTACLE ? var2.obstacleFinal : var2.finalRadius)
                        : (var1.kind == FLPVExams.Kind.OBSTACLE ? var2.obstacleMarker : var2.driveMarker);
                     var15 = segDist2(var1.lastX, var1.lastZ, var19, var9, var14.x, var14.z) <= var16 && Math.abs(var7 - var14.y) <= 5.0;
                  }

                  if (var15) {
                     var1.next++;
                     if (var1.next >= var1.route.size()) {
                        pass(var0, var1);
                        return;
                     }

                     var0.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 0.7F, 1.3F);
                     sendRoute(var0, var1);
                     sendState(var0, var1);
                  }
               }

               var1.lastX = var19;
               var1.lastY = var7;
               var1.lastZ = var9;
               if ((ticks + var1.id.hashCode()) % 10 == 0) {
                  double var20 = radiusOf(var1.kind);
                  double var21 = areaDistance(var1, var19, var9);
                  if (var21 > var20 * var2.hardFactor) {
                     fail(var0, var1, "вы покинули зону экзамена.", false);
                     return;
                  }

                  if (var21 > var20) {
                     if (var1.outTicks == 0) {
                        var1.outs++;
                        var0.sendSystemMessage(Component.literal("§c[Экзамен] Вернитесь в зону экзамена! Через " + var2.warnSeconds + " с экзамен будет провален."));
                     }

                     var1.outTicks += 10;
                     if (var1.outTicks >= var2.warnSeconds * 20) {
                        fail(var0, var1, "вы покинули зону экзамена.", false);
                        return;
                     }

                     sendState(var0, var1);
                  } else if (var1.outTicks > 0) {
                     var1.outTicks = 0;
                     sendState(var0, var1);
                  }
               }

               if (var3) {
                  if (var1.kind == FLPVExams.Kind.WEAPON) {
                     giveGuns(var0, var1);
                     refill(var0);
                  }

                  if (var1.kind != FLPVExams.Kind.OBSTACLE) {
                     keepHandsClean(var0, var1);
                  }

                  var1.distNext = var1.kind != FLPVExams.Kind.WEAPON && var1.next < var1.route.size()
                     ? (int)Math.round(
                        Math.sqrt(sq(var19 - var1.route.get(var1.next).x) + sq(var7 - var1.route.get(var1.next).y) + sq(var9 - var1.route.get(var1.next).z))
                     )
                     : -1;
                  sendState(var0, var1);
               }
            }
         }
      } else {
         fail(var0, var1, "вас задержали или ранили.", false);
      }
   }

   private static double radiusOf(FLPVExams.Kind var0) {
      FLPVExamConfig.Data var1 = FLPVExamConfig.get();

      return switch (var0) {
         case WEAPON -> var1.weaponRadius;
         case DRIVE -> var1.driveRadius;
         case AIR -> var1.airRadius;
         case OBSTACLE -> var1.obstacleRadius;
      };
   }

   static double areaDistance(FLPVExams.Session var0, double var1, double var3) {
      if (var0.kind == FLPVExams.Kind.WEAPON) {
         return Math.sqrt(sq(var1 - var0.start.x) + sq(var3 - var0.start.z));
      } else {
         double var5 = Double.MAX_VALUE;
         double var7 = var0.start != null ? var0.start.x : var0.route.get(0).x;
         double var9 = var0.start != null ? var0.start.z : var0.route.get(0).z;
         if (var0.route.size() == 1) {
            return Math.min(Math.sqrt(sq(var1 - var7) + sq(var3 - var9)), Math.sqrt(sq(var1 - var0.route.get(0).x) + sq(var3 - var0.route.get(0).z)));
         } else {
            for (FLPVExamConfig.Point var12 : var0.route) {
               var5 = Math.min(var5, segDist2(var7, var9, var12.x, var12.z, var1, var3));
               var7 = var12.x;
               var9 = var12.z;
            }

            return var5;
         }
      }
   }

   private static double sq(double var0) {
      return var0 * var0;
   }

   static double segDist2(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = var4 - var0;
      double var14 = var6 - var2;
      double var16 = var12 * var12 + var14 * var14;
      double var18 = var16 < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, ((var8 - var0) * var12 + (var10 - var2) * var14) / var16));
      return Math.sqrt(sq(var0 + var12 * var18 - var8) + sq(var2 + var14 * var18 - var10));
   }

   static double segDist3(double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16) {
      double var18 = var6 - var0;
      double var20 = var8 - var2;
      double var22 = var10 - var4;
      double var24 = var18 * var18 + var20 * var20 + var22 * var22;
      double var26 = var24 < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, ((var12 - var0) * var18 + (var14 - var2) * var20 + (var16 - var4) * var22) / var24));
      return Math.sqrt(sq(var0 + var18 * var26 - var12) + sq(var2 + var20 * var26 - var14) + sq(var4 + var22 * var26 - var16));
   }

   static boolean needsObstacle(ServerPlayer var0) {
      int var1 = FLPVLevels.getRankLevel(var0.getUUID());
      FLPVPromotion.TaskDef var2 = FLPVPromotion.findTask(var1, "r" + var1 + "_obstacle");
      return var2 != null && !FLPVPromotion.isTaskComplete(var0.getUUID(), var2, var1);
   }

   private static void obstacleIdle(ServerPlayer var0) {
      if (ready(FLPVExams.Kind.OBSTACLE, FLPVTeams.teamOf(var0)) && !var0.isSpectator() && var0.isAlive()) {
         FLPVExamConfig.Data var1 = FLPVExamConfig.get();
         FLPVExamConfig.Point var2 = FLPVExamConfig.route(var1, "obstacle", sideKey(FLPVTeams.teamOf(var0))).get(0);
         if (!var0.level().dimension().location().toString().equals(var2.dim)) {
            clearPreview(var0);
         } else {
            double var3 = sq(var0.getX() - var2.x) + sq(var0.getZ() - var2.z);
            if (!(var3 > 4096.0) && needsObstacle(var0)) {
               if (PREVIEW.add(var0.getUUID())) {
                  FLPVApps.send(var0, "exam", 6, var2x -> {
                     var2x.writeBoolean(true);
                     var2x.writeDouble(var2.x);
                     var2x.writeDouble(var2.y);
                     var2x.writeDouble(var2.z);
                     var2x.writeFloat((float)var1.obstacleMarker);
                  });
               }

               if (var3 <= var1.obstacleMarker * var1.obstacleMarker
                  && Math.abs(var0.getY() - var2.y) <= 3.0
                  && var0.getVehicle() == null
                  && !var0.getAbilities().flying
                  && pauseLeft(var0.getUUID()) == 0L) {
                  startObstacle(var0);
               }
            } else {
               clearPreview(var0);
            }
         }
      } else {
         clearPreview(var0);
      }
   }

   private static void clearPreview(ServerPlayer var0) {
      if (PREVIEW.remove(var0.getUUID())) {
         FLPVApps.send(var0, "exam", 6, var0x -> var0x.writeBoolean(false));
      }
   }

   public static boolean startObstacle(ServerPlayer var0) {
      if (!SESSIONS.containsKey(var0.getUUID()) && ready(FLPVExams.Kind.OBSTACLE, FLPVTeams.teamOf(var0))) {
         FLPVExamConfig.Data var1 = FLPVExamConfig.get();
         ArrayList var2 = new ArrayList();

         for (FLPVExamConfig.Point var4 : FLPVExamConfig.route(var1, "obstacle", sideKey(FLPVTeams.teamOf(var0)))) {
            var2.add(var4.copy());
         }

         FLPVExams.Session var5 = new FLPVExams.Session(var0, FLPVExams.Kind.OBSTACLE, 0, 0, var2, var1.obstacleMinutes);
         var5.start = ((FLPVExamConfig.Point)var2.get(0)).copy();
         var5.next = 1;
         SESSIONS.put(var0.getUUID(), var5);
         clearPreview(var0);
         var0.sendSystemMessage(Component.literal("§6[Полоса препятствий] §fСтарт! Бегите по меткам до финиша за " + var1.obstacleMinutes + " мин."));
         sendRoute(var0, var5);
         sendState(var0, var5);
         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onJoin(EntityJoinLevelEvent var0) {
      Entity var1 = var0.getEntity();
      if (!var1.level().isClientSide) {
         if (var1 instanceof EntityKineticBullet var2) {
            if (var2.getOwner() instanceof ServerPlayer var3 && SESSIONS.containsKey(var3.getUUID())) {
               ItemStack var5 = var3.getMainHandItem();
               if (FLPVRangeGun.isExam(var5)) {
                  var2.getPersistentData().putInt("flpv_exam_idx", var5.getTag().getInt("FlpvExamIdx") + 1);
               }
            }
         } else {
            if (var1.getPersistentData().getBoolean("flpv_exam_vehicle") && !VEHICLES.contains(var1.getUUID())) {
               STALE.add(var1);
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

         FLPVExams.Session var6 = SESSIONS.get(var1.getUUID());
         if (var6 == null || var6.kind != FLPVExams.Kind.WEAPON || var6.ending) {
            return;
         }

         if (!FLPVRangeGun.isTarget(var0.getState())) {
            return;
         }

         int var3 = var0.getAmmo().getPersistentData().getInt("flpv_exam_idx") - 1;
         if (var3 < 0 || var3 > 1) {
            return;
         }

         BlockPos var4 = var0.getHitResult().getBlockPos();
         if (var1.distanceToSqr(var4.getX() + 0.5, var4.getY() + 0.5, var4.getZ() + 0.5) > 25600.0) {
            return;
         }

         countHit(var1, var6, var3, var0.getAmmo().getUUID());
      } catch (Throwable var5) {
         FLPV.LOGGER.debug("[Exam] target hit failed", var5);
      }
   }

   static boolean countHit(ServerPlayer var0, FLPVExams.Session var1, int var2, UUID var3) {
      if (var3 != null && var3.equals(var1.lastBullet)) {
         return false;
      } else {
         long var4 = System.currentTimeMillis();
         if (var4 - var1.lastHitMs < 250L) {
            return false;
         } else {
            var1.lastHitMs = var4;
            var1.lastBullet = var3;
            int var6 = FLPVExamConfig.get().hitsPerGun;
            if (var1.hits[var2] >= var6) {
               return false;
            } else {
               var1.hits[var2]++;
               var0.displayClientMessage(Component.literal("§e§lПОПАДАНИЕ §f" + var1.gunNames[var2] + ": " + var1.hits[var2] + "/" + var6), true);
               if (var1.hits[0] >= var6 && var1.hits[1] >= var6) {
                  pass(var0, var1);
               } else {
                  sendState(var0, var1);
               }

               return true;
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onMount(EntityMountEvent var0) {
      try {
         if (var0.getLevel().isClientSide()) {
            return;
         }

         Entity var1 = var0.getEntityMounting();
         Entity var2 = var0.getEntityBeingMounted();
         FLPVExams.Session var3 = var1 instanceof ServerPlayer var4 ? SESSIONS.get(var4.getUUID()) : null;
         if (!var0.isMounting()) {
            if (var0.isDismounting()
               && var3 != null
               && !var3.ending
               && var3.vehicle != null
               && var2 != null
               && !var2.isRemoved()
               && examSeat((ServerPlayer)var1, var2)
               && var1.isAlive()) {
               var0.setCanceled(true);
               if (var1 instanceof ServerPlayer var6) {
                  var6.displayClientMessage(Component.literal("§cИдёт экзамен. Чтобы выйти, держите Shift 10 секунд."), true);
               }
            }
         } else {
            if (var2 != null && isExamVehicle(var2) && (var3 == null || !examSeat((ServerPlayer)var1, var2))) {
               var0.setCanceled(true);
               return;
            }

            if (var3 != null && var3.kind != FLPVExams.Kind.OBSTACLE && (var2 == null || !examSeat((ServerPlayer)var1, var2))) {
               var0.setCanceled(true);
            }
         }
      } catch (Throwable var5) {
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.level().isClientSide) {
         FLPVExams.Session var6 = SESSIONS.get(var1.getUUID());
         if (var6 != null && var6.kind != FLPVExams.Kind.OBSTACLE && !var6.ending) {
            var0.setCanceled(true);
            Entity var3 = var0.getSource().getEntity();
            boolean var4 = (var3 == null || var6.vehicle != null && var6.vehicle.equals(var3.getUUID()))
               && !var0.getSource().is(DamageTypeTags.IS_EXPLOSION);
            if ((var6.kind == FLPVExams.Kind.DRIVE || var6.kind == FLPVExams.Kind.AIR) && var6.phase == FLPVExams.Phase.RUN && var4 && var0.getAmount() >= 6.0F
               )
             {
               var1.server.tell(new TickTask(var1.server.getTickCount(), () -> {
                  FLPVExams.Session var2 = SESSIONS.get(var1.getUUID());
                  if (var2 == var6) {
                     fail(var1, var6, var6.kind == FLPVExams.Kind.AIR ? "крушение." : "авария.", false);
                  }
               }));
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.level().isClientSide && !var0.isCanceled()) {
         FLPVExams.Session var3 = SESSIONS.get(var1.getUUID());
         if (var3 != null) {
            fail(var1, var3, "смерть.", false);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPickup(EntityItemPickupEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && inExam(var1.getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onGunHit(Pre var0) {
      Entity var1 = var0.getHurtEntity();
      if (var1 != null && !var1.level().isClientSide) {
         if (var1 instanceof ServerPlayer var2) {
            FLPVExams.Session var3 = SESSIONS.get(var2.getUUID());
            if (var3 != null && var3.kind != FLPVExams.Kind.OBSTACLE && !var3.ending) {
               var0.setCanceled(true);
            }
         } else {
            if (!VEHICLES.isEmpty() && isExamVehicle(var1)) {
               var0.setCanceled(true);
            }
         }
      }
   }

   private static boolean examVehicleRefused(Player var0, Entity var1) {
      return !VEHICLES.isEmpty() && var1 != null && isExamVehicle(var1) ? !(var0 instanceof ServerPlayer var2 && examSeat(var2, var1)) : false;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract var0) {
      if (!var0.getLevel().isClientSide()) {
         if (var0.getEntity() instanceof ServerPlayer var1 && inExam(var1.getUUID()) && !examSeat(var1, var0.getTarget())) {
            var0.setCanceled(true);
         } else if (examVehicleRefused(var0.getEntity(), var0.getTarget())) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteractSpecific(EntityInteractSpecific var0) {
      if (!var0.getLevel().isClientSide()) {
         if (var0.getEntity() instanceof ServerPlayer var1 && inExam(var1.getUUID()) && !examSeat(var1, var0.getTarget())) {
            var0.setCanceled(true);
         } else if (examVehicleRefused(var0.getEntity(), var0.getTarget())) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttackEntity(AttackEntityEvent var0) {
      if (!var0.getEntity().level().isClientSide()) {
         if (var0.getEntity() instanceof ServerPlayer var1 && inExam(var1.getUUID())) {
            var0.setCanceled(true);
         } else if (!VEHICLES.isEmpty() && var0.getTarget() != null && isExamVehicle(var0.getTarget())) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDetonate(Detonate var0) {
      if (!VEHICLES.isEmpty() && !var0.getLevel().isClientSide()) {
         var0.getAffectedEntities().removeIf(FLPVExams::isExamVehicle);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onProjectile(ProjectileImpactEvent var0) {
      if (!VEHICLES.isEmpty() && !var0.getProjectile().level().isClientSide()) {
         if (var0.getRayTraceResult() instanceof EntityHitResult var1 && isExamVehicle(var1.getEntity())) {
            var0.setImpactResult(ImpactResult.SKIP_ENTITY);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickBlock(RightClickBlock var0) {
      if (!var0.getLevel().isClientSide()) {
         if (var0.getEntity() instanceof ServerPlayer var1 && inExam(var1.getUUID())) {
            var0.setUseBlock(Result.DENY);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onTeleport(EntityTeleportEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && SESSIONS.containsKey(var1.getUUID()) && !TELEPORTING.contains(var1.getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !TELEPORTING.contains(var1.getUUID())) {
         FLPVExams.Session var3 = SESSIONS.get(var1.getUUID());
         if (var3 != null) {
            fail(var1, var3, "вы сменили мир.", false);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         PREVIEW.remove(var1.getUUID());
         READY.remove(var1.getUUID());
         FLPVExams.Session var3 = SESSIONS.get(var1.getUUID());
         if (var3 != null) {
            fail(var1, var3, "выход с сервера.", false);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         try {
            FLPVExamStash.onLogin(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.error("[Exam] the stash of {} could not be given back at the login", var1.getGameProfile().getName(), var3);
         }
      }
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      MinecraftServer var1 = var0.getServer();

      for (FLPVExams.Session var3 : new ArrayList<>(SESSIONS.values())) {
         ServerPlayer var4 = var1 == null ? null : var1.getPlayerList().getPlayer(var3.id);

         try {
            fail(var4, var3, "перезапуск сервера.", var3.kind != FLPVExams.Kind.OBSTACLE);
         } catch (Throwable var6) {
            FLPV.LOGGER.warn("[Exam] stop of the exam of {} failed", var3.name, var6);
         }
      }
   }

   public static List<String> describe() {
      ArrayList var0 = new ArrayList();

      for (FLPVExams.Session var2 : SESSIONS.values()) {
         var0.add(
            var2.name
               + ": "
               + var2.kind.label
               + (var2.kind == FLPVExams.Kind.WEAPON ? " " + var2.hits[0] + "+" + var2.hits[1] : " метка " + var2.next + "/" + var2.route.size())
               + ", осталось "
               + Math.max(0L, (var2.deadline - System.currentTimeMillis()) / 1000L)
               + " с"
               + (var2.phase == FLPVExams.Phase.PREPARE ? " (подача техники)" : "")
         );
      }

      return var0;
   }

   public static boolean exit(ServerPlayer var0) {
      FLPVExams.Session var1 = var0 == null ? null : SESSIONS.get(var0.getUUID());
      if (var1 != null && !var1.ending) {
         fail(var0, var1, "вы вышли с экзамена.", false);
         return true;
      } else {
         return false;
      }
   }

   public static boolean stop(ServerPlayer var0, boolean var1) {
      FLPVExams.Session var2 = SESSIONS.get(var0.getUUID());
      if (var2 == null) {
         return false;
      } else {
         fail(var0, var2, "остановлен оператором.", var1);
         COOLDOWN.remove(var0.getUUID());
         return true;
      }
   }

   public static void resetForTests() {
      SESSIONS.clear();
      COOLDOWN.clear();
      LAST_START.clear();
      VEHICLES.clear();
      PREVIEW.clear();
      STALE.clear();
      READY.clear();
   }

   public static int[] stateForTests(UUID var0) {
      FLPVExams.Session var1 = SESSIONS.get(var0);
      return var1 == null ? null : new int[]{var1.kind.id, var1.next, var1.hits[0], var1.hits[1], var1.outTicks};
   }

   public static boolean hitForTests(ServerPlayer var0, int var1) {
      FLPVExams.Session var2 = SESSIONS.get(var0.getUUID());
      if (var2 != null && var2.kind == FLPVExams.Kind.WEAPON) {
         var2.lastHitMs = 0L;
         return countHit(var0, var2, var1, UUID.randomUUID());
      } else {
         return false;
      }
   }

   public static void tickForTests(ServerPlayer var0) {
      ticks++;
      FLPVExams.Session var1 = SESSIONS.get(var0.getUUID());
      if (var1 != null) {
         tickSession(var0, var1);
      }
   }

   public static void idleForTests(ServerPlayer var0) {
      tickIdle(var0);
   }

   public static void pauseResetForTests(UUID var0) {
      COOLDOWN.remove(var0);
   }

   public static enum Kind {
      WEAPON(1, "weapon", "Оружие", FLPVLicenses.License.WEAPON),
      DRIVE(2, "drive", "Вождение", FLPVLicenses.License.GROUND),
      AIR(3, "air", "Авиация (ВВС)", FLPVLicenses.License.AIR),
      OBSTACLE(4, "obstacle", "Полоса препятствий", null);

      public final int id;
      public final String word;
      public final String label;
      public final FLPVLicenses.License licence;

      private Kind(int var3, String var4, String var5, FLPVLicenses.License var6) {
         this.id = var3;
         this.word = var4;
         this.label = var5;
         this.licence = var6;
      }

      public static FLPVExams.Kind byId(int var0) {
         for (FLPVExams.Kind var4 : values()) {
            if (var4.id == var0) {
               return var4;
            }
         }

         return null;
      }

      public static FLPVExams.Kind byWord(String var0) {
         if (var0 == null) {
            return null;
         } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);

            for (FLPVExams.Kind var5 : values()) {
               if (var5.word.equals(var1)) {
                  return var5;
               }
            }
            return switch (var1) {
               case "gun", "оружие" -> WEAPON;
               case "ground", "car", "вождение" -> DRIVE;
               case "heli", "вввс", "ввс", "авиация" -> AIR;
               case "course", "полоса" -> OBSTACLE;
               default -> null;
            };
         }
      }
   }

   private static enum Phase {
      PREPARE,
      RUN;
   }

   static final class Session {
      final UUID id;
      final String name;
      final FLPVExams.Kind kind;
      final int slot;
      final long startedAt;
      final long deadline;
      final int price;
      final FLPVTeam team;
      final List<FLPVExamConfig.Point> route;
      FLPVExams.Phase phase = FLPVExams.Phase.RUN;
      int next;
      final int[] hits = new int[2];
      final String[] gunIds = new String[2];
      final String[] gunNames = new String[]{"", ""};
      long lastHitMs;
      UUID lastBullet;
      UUID vehicle;
      String vehicleDim;
      int prepareTicks;
      int outTicks;
      int flipTicks;
      int landTicks;
      int landMask;
      int outs;
      int flips;
      boolean refunded;
      boolean ending;
      boolean haveLast;
      double lastX;
      double lastY;
      double lastZ;
      double speed;
      int distNext = -1;
      FLPVExamConfig.Point start;

      Session(ServerPlayer var1, FLPVExams.Kind var2, int var3, int var4, List<FLPVExamConfig.Point> var5, long var6) {
         this.id = var1.getUUID();
         this.name = var1.getGameProfile().getName();
         this.kind = var2;
         this.slot = var3;
         this.price = var4;
         this.team = FLPVTeams.teamOf(var1);
         this.route = var5;
         this.startedAt = System.currentTimeMillis();
         this.deadline = this.startedAt + var6 * 60000L;
      }
   }
}
