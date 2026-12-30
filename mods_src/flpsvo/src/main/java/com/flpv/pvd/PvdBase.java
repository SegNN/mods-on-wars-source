package com.flpv.pvd;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVStructures;
import com.flpv.data.PvdModel;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.haul.FLPVTrucker;
import com.flpv.ivf.IvfFleet;
import com.flpv.network.FLPVAreaNoticeS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.org.FLPVOrgs;
import com.flpv.pbr.FLPVPbr;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class PvdBase {
   public static final String APP = "pvd";
   public static final int C_OPEN = 1;
   public static final int C_PLACE = 2;
   public static final int S_WINDOW = 1;
   public static final int S_STATES = 2;
   public static final int S_CONTACTS = 3;
   public static final int S_SERVE = 4;
   public static final int CAPACITY = 80;
   public static final int TRUCK = 20;
   public static final int CORE_PRICE = 500;
   public static final int BUILD_SECONDS = 300;
   private static final int UPKEEP_SECONDS = 900;
   private static final int UPKEEP_FIGHTERS = 5;
   private static final int SERVE_SECONDS = 5;
   private static final double SERVE_REACH = 9.0;
   private static final double UNLOAD_RADIUS = 7.0;
   public static final int VEHICLE = 20;
   private static final double HINT_HEIGHT = 40.0;
   private static final double HINT_LEAVE = 10.0;
   private static final long HINT_PAUSE_MS = 60000L;
   private static boolean dirty;
   private static int ticks;
   private static int failedAt;
   private static final Map<UUID, byte[]> TOLD = new HashMap<>();
   private static final Map<UUID, Integer> IN_ZONE = new HashMap<>();
   private static final Map<UUID, Long> HINTED = new HashMap<>();
   private static final Map<UUID, PvdBase.Stop> STOPS = new HashMap<>();

   private PvdBase() {
   }

   static void changed() {
      dirty = true;
   }

   static FLPVPvdPosts.Post post(String var0, int var1, PvdBase.Kind var2) {
      synchronized (FLPVPvdPosts.class) {
         for (FLPVPvdPosts.Post var5 : FLPVPvdPosts.config().posts) {
            if (var5.point == var1 && var5.side.equals(var0) && var5.kind.equals(var2.id)) {
               return var5;
            }
         }

         return null;
      }
   }

   static List<FLPVPvdPosts.Post> posts() {
      synchronized (FLPVPvdPosts.class) {
         return new ArrayList<>(FLPVPvdPosts.config().posts);
      }
   }

   private static FLPVBuild.PlacedStructureState body(FLPVPvdPosts.Post var0) {
      return var0 == null ? null : FLPVBuild.findPlacedById(var0.structureId);
   }

   private static boolean built(FLPVPvdPosts.Post var0) {
      FLPVBuild.PlacedStructureState var1 = body(var0);
      return var1 != null && var1.complete();
   }

   static FLPVPvdPosts.Post coreOf(FLPVPvdPosts.Post var0) {
      FLPVPvdPosts.Post var1 = var0 == null ? null : post(var0.side, var0.point, PvdBase.Kind.CORE);
      return built(var1) ? var1 : null;
   }

   static boolean works(FLPVPvdPosts.Post var0) {
      FLPVPvdPosts.Post var1 = coreOf(var0);
      return var1 != null && var1.supply > 0 && built(var0);
   }

   private static List<FLPVBuild.PlacedStructureState> oldTents() {
      ArrayList var0 = new ArrayList();
      synchronized (FLPVBuild.PLACED) {
         for (FLPVBuild.PlacedStructureState var3 : FLPVBuild.PLACED) {
            if (var3.structure == FLPVStructures.MAIN_TENT_STRUCTURE && var3.complete() && !var3.temporary) {
               var0.add(var3);
            }
         }

         return var0;
      }
   }

   private static FLPVPbr.Point pointAt(FLPVBuild.PlacedStructureState var0) {
      FLPVPbr.Point var1 = null;
      double var2 = FLPVPvdPosts.config().range * FLPVPvdPosts.config().range;

      for (FLPVPbr.Point var5 : FLPVPbr.all()) {
         double var6 = (var5.x - var0.x) * (var5.x - var0.x) + (var5.z - var0.z) * (var5.z - var0.z);
         if (!(var6 > var2)) {
            var2 = var6;
            var1 = var5;
         }
      }

      return var1;
   }

   private static boolean oldTentAt(FLPVPbr.Point var0) {
      for (FLPVBuild.PlacedStructureState var2 : oldTents()) {
         FLPVPbr.Point var3 = pointAt(var2);
         if (var3 != null && var3.id == var0.id) {
            return true;
         }
      }

      return false;
   }

   private static boolean supplied(FLPVPbr.Point var0) {
      FLPVPvdPosts.Post var1 = post(var0.side, var0.id, PvdBase.Kind.CORE);
      return var1 != null && var1.supply > 0 && built(var1);
   }

   private static int stock(FLPVPvdPosts.Post var0, PvdCargo var1) {
      return var1 == PvdCargo.AMMO ? var0.ammo : var0.supply;
   }

   private static void take(FLPVPvdPosts.Post var0, PvdCargo var1, int var2) {
      if (var1 == PvdCargo.AMMO) {
         var0.ammo = Math.max(0, var0.ammo - var2);
      } else {
         var0.supply = Math.max(0, var0.supply - var2);
      }

      dirty = true;
   }

   public static FLPVTrucker.DropZone zone(String var0) {
      if (var0 != null && var0.startsWith("ПВД ")) {
         for (FLPVPvdPosts.Post var2 : posts()) {
            if (PvdBase.Kind.CORE.id.equals(var2.kind) && var0.equals(zoneId(var2))) {
               return zone(var2);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static String zoneId(FLPVPvdPosts.Post var0) {
      String var1 = "ПВД " + var0.pointName;
      return var1.length() > 40 ? var1.substring(0, 40) : var1;
   }

   private static FLPVTrucker.DropZone zone(FLPVPvdPosts.Post var0) {
      FLPVBuild.PlacedStructureState var1 = body(var0);
      if (var1 != null && var1.complete()) {
         double[][] var2 = PvdModel.of(var1.structure.mesh()).marks("unload");
         Vec3 var3 = var2.length == 0 ? new Vec3(var1.x, var1.y, var1.z) : world(var1, var2[0]);
         FLPVTrucker.DropZone var4 = new FLPVTrucker.DropZone();
         var4.id = zoneId(var0);
         var4.x = var3.x;
         var4.z = var3.z;
         var4.r = 7.0;
         var4.floorY = (int)Math.floor(var1.y + 0.05);
         var4.side = var0.side;
         return var4;
      } else {
         return null;
      }
   }

   static Vec3 world(FLPVBuild.PlacedStructureState var0, double[] var1) {
      double var2 = Math.toRadians(var0.rotation);
      double var4 = Math.cos(var2);
      double var6 = Math.sin(var2);
      return new Vec3(var0.x + var1[0] * var4 + var1[2] * var6, var0.y + var1[1], var0.z - var1[0] * var6 + var1[2] * var4);
   }

   private static int[] load(FLPVPvdPosts.Post var0) {
      int[] var1 = new int[]{CrateYard.stock(var0.side, PvdCargo.SUPPLY), CrateYard.stock(var0.side, PvdCargo.AMMO)};
      int[] var2 = FLPVTrucker.onTheWay(zoneId(var0));
      int[] var3 = new int[2];
      int[] var4 = new int[]{var0.supply + var2[0], var0.ammo + var2[1]};

      for (int var5 = 0; var5 < 20; var5++) {
         int var6 = var4[0] <= var4[1] ? 0 : 1;
         if (var3[var6] >= var1[var6] || var4[var6] >= 80) {
            var6 = 1 - var6;
         }

         if (var3[var6] >= var1[var6] || var4[var6] >= 80) {
            break;
         }

         var3[var6]++;
         var4[var6]++;
      }

      return var3;
   }

   public static List<FLPVTrucker.Offer> offers(String var0, String var1, double var2, double var4) {
      ArrayList var6 = new ArrayList();
      if (var0.isEmpty()) {
         return var6;
      } else {
         List<FLPVPvdPosts.Post> var7 = posts();
         var7.removeIf(var1x -> !PvdBase.Kind.CORE.id.equals(var1x.kind) || !var1x.side.equals(var0));
         var7.sort(Comparator.comparingInt(var0x -> var0x.supply + var0x.ammo));

         for (FLPVPvdPosts.Post var9 : var7) {
            FLPVTrucker.DropZone var10 = zone(var9);
            if (var10 != null && var10.dim.equals(var1)) {
               int[] var11 = load(var9);
               if (var11[0] + var11[1] != 0) {
                  int var12 = (int)Math.round(Math.hypot(var10.x - var2, var10.z - var4));
                  int var13 = var12 < 500 ? 0 : (int)Math.round(FLPVTrucker.rewardFor(var12) * (0.4 + 0.6 * (var11[0] + var11[1]) / 20.0) / 10.0) * 10;
                  var6.add(new FLPVTrucker.Offer(var10.id, var12, var13, var11[0], var11[1]));
               }
            }
         }

         return var6;
      }
   }

   public static void deliver(MinecraftServer var0, String var1, List<UUID> var2, List<UUID> var3, String var4) {
      for (FLPVPvdPosts.Post var6 : posts()) {
         if (PvdBase.Kind.CORE.id.equals(var6.kind) && var1.equals(zoneId(var6))) {
            var6.supply = var6.supply + var2.size();
            var6.ammo = var6.ammo + var3.size();
            changed();
            FLPVPvdPosts.saveNow();
            CrateYard.arrived(var0, var2, PvdCargo.SUPPLY, var6.pointName);
            CrateYard.arrived(var0, var3, PvdCargo.AMMO, var6.pointName);
            say(
               var0,
               var6,
               "§a[ПВД «" + var6.pointName + "»] §fФура привезла: снабжение +" + var2.size() + ", боеприпасы +" + var3.size() + ". Привёз " + var4 + "."
            );
            FLPVActionLog.log(var4, "ПВД", "привёз ящики", "«" + var6.pointName + "»: снабжение " + var2.size() + ", боеприпасы " + var3.size());
            return;
         }
      }
   }

   private static void say(MinecraftServer var0, FLPVPvdPosts.Post var1, String var2) {
      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         if (PvdOwner.of(var4).equals(var1.side)) {
            var4.sendSystemMessage(Component.literal(var2));
         }
      }
   }

   static boolean mayPlan(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return true;
      } else {
         FLPVOrgs.Org var1 = PvdOwner.org(PvdOwner.of(var0));
         return var1 != null
            ? var1.commands(var0.getStringUUID()) || FLPVOrgs.isUnitCommander(var1, var0.getStringUUID())
            : FLPVFactionApp.isLeader(var0) || FLPVUnits.commandedUnit(var0.getUUID(), FLPVTeams.teamOf(var0)) != FLPVRanks.Subdivision.NONE;
      }
   }

   public static String boxes(int var0) {
      return var0
         + (var0 % 10 == 1 && var0 % 100 != 11 ? " ящик" : (var0 % 10 < 2 || var0 % 10 > 4 || var0 % 100 >= 12 && var0 % 100 <= 14 ? " ящиков" : " ящика"))
         + " снабжения";
   }

   private static PvdBase.Kind kindOf(FLPVPvdPosts.Post var0) {
      return var0 == null ? null : PvdBase.Kind.of(var0.kind);
   }

   static void open(ServerPlayer var0, FLPVPbr.Point var1) {
      FLPVPvdPosts.Post var2 = post(var1.side, var1.id, PvdBase.Kind.CORE);
      FLPVBuild.PlacedStructureState var3 = body(var2);
      FLPVApps.send(
         var0,
         "pvd",
         1,
         var4 -> {
            var4.writeVarInt(var1.id);
            var4.writeUtf(var1.name == null ? "" : var1.name, 80);
            var4.writeDouble(var1.x);
            var4.writeDouble(var1.z);
            var4.writeFloat((float)FLPVPvdPosts.config().range);
            var4.writeBoolean(mayPlan(var0));
            var4.writeByte(var3 == null ? 0 : (var3.complete() ? 2 : 1));
            var4.writeByte(var3 == null ? 0 : Math.round(var3.constructionProgress * 100.0F));
            var4.writeVarInt(var2 == null ? 0 : var2.supply);
            var4.writeVarInt(var2 == null ? 0 : var2.ammo);
            var4.writeVarInt(80);
            var4.writeVarInt(500);
            var4.writeVarInt((int)Math.min(2147483647L, PvdOwner.dollars(var1.side)));
            var4.writeVarInt(CrateYard.stock(var1.side, PvdCargo.SUPPLY));
            var4.writeVarInt(CrateYard.stock(var1.side, PvdCargo.AMMO));
            int[] var5 = var2 == null ? new int[2] : FLPVTrucker.onTheWay(zoneId(var2));
            var4.writeVarInt(var5[0]);
            var4.writeVarInt(var5[1]);
            var4.writeVarInt(PvdBase.Kind.values().length - 1);

            for (PvdBase.Kind var9 : PvdBase.Kind.values()) {
               if (var9 != PvdBase.Kind.CORE) {
                  FLPVPvdPosts.Post var10 = post(var1.side, var1.id, var9);
                  FLPVBuild.PlacedStructureState var11 = body(var10);
                  var4.writeByte(var9.ordinal());
                  if (var9 == PvdBase.Kind.TENT && var10 == null && oldTentAt(var1)) {
                     var4.writeByte(supplied(var1) ? 2 : 3);
                     var4.writeByte(100);
                     var4.writeVarInt(0);
                  } else {
                     var4.writeByte(
                        var11 == null ? 0 : (!var11.complete() ? 1 : (var3 != null && !works(var10) && (var3.complete() || var2.supply != 0) ? 3 : 2))
                     );
                     var4.writeByte(var11 == null ? 0 : Math.round(var11.constructionProgress * 100.0F));
                     var4.writeVarInt(var10 == null ? 0 : var10.materials);
                  }
               }
            }
         }
      );
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         FLPVPvdPosts.Post var3 = FLPVPvdPosts.postOf(var2.readLong());
         FLPVBuild.PlacedStructureState var4 = body(var3);
         if (var4 == null || !var4.complete() || var0.distanceToSqr(var4.x, var4.y, var4.z) > 144.0) {
            return;
         }

         if (!PvdOwner.of(var0).equals(var3.side)) {
            fail(var0, "Это база другой стороны.");
            return;
         }

         if (kindOf(var3) == PvdBase.Kind.AMMO && coreOf(var3) == null) {
            FLPVPvdPosts.load(var0, var4);
            return;
         }

         FLPVPbr.Point var5 = point(var3);
         if (var5 != null) {
            open(var0, var5);
         }
      } else if (var1 == 2) {
         byte var11 = var2.readByte();
         double var12 = var2.readDouble();
         double var6 = var2.readDouble();
         double var8 = var2.readDouble();
         int var10 = var2.readByte() & 3;
         if (var11 >= 0 && var11 < PvdBase.Kind.values().length) {
            place(var0, PvdBase.Kind.values()[var11], var12, var6, var8, var10);
         }
      }
   }

   private static FLPVPbr.Point point(FLPVPvdPosts.Post var0) {
      for (FLPVPbr.Point var2 : FLPVPbr.pointsOf(var0.side)) {
         if (var2.id == var0.point) {
            return var2;
         }
      }

      return null;
   }

   private static int fail(ServerPlayer var0, String var1) {
      var0.sendSystemMessage(Component.literal("§c[ПВД] " + var1));
      return 0;
   }

   static int place(ServerPlayer var0, PvdBase.Kind var1, double var2, double var4, double var6, int var8) {
      FLPVPvdPosts.prune();
      if (var0.isAlive() && !var0.isSpectator() && !var0.isPassenger() && !(var0.distanceToSqr(var2, var4, var6) > 576.0)) {
         FLPVPbr.Point var9 = FLPVPvdPosts.nearPoint(var0);
         if (var9 == null) {
            return fail(var0, "Рядом нет точки ПВД вашей стороны (" + (int)FLPVPvdPosts.config().range + " блоков).");
         } else {
            double var10 = var2 - var9.x;
            double var12 = var6 - var9.z;
            double var14 = FLPVPvdPosts.config().range;
            if (var10 * var10 + var12 * var12 > var14 * var14) {
               return fail(var0, "Слишком далеко от точки ПВД (не дальше " + (int)var14 + " блоков).");
            } else if (post(var9.side, var9.id, var1) != null) {
               return fail(var0, "На этой базе уже есть: " + var1.structure.title() + ".");
            } else if (var1 == PvdBase.Kind.TENT && oldTentAt(var9)) {
               return fail(var0, "Палатка здесь уже стоит: в неё возвращаются, пока в ядре есть снабжение.");
            } else {
               FLPVPvdPosts.Post var16 = post(var9.side, var9.id, PvdBase.Kind.CORE);
               if (!mayPlan(var0)) {
                  return fail(
                     var0,
                     PvdOwner.org(var9.side) != null
                        ? "Схемы построек берут командир ЧВК, его заместители и командиры подразделений. Строят лопатой все бойцы ЧВК."
                        : "Схемы построек берут генерал, командиры подразделений и их заместители. Строят лопатой ШБ, РБ, ВП, ЛБ и командиры."
                  );
               } else {
                  if (var1 == PvdBase.Kind.CORE) {
                     if (PvdOwner.dollars(var9.side) < 500L) {
                        return fail(var0, "В казне " + (PvdOwner.org(var9.side) != null ? "ЧВК" : "стороны") + " нет 500 $.");
                     }
                  } else {
                     if (!built(var16)) {
                        return fail(var0, "Сначала постройте ядро ПВД.");
                     }

                     if (var16.supply < var1.price) {
                        return fail(var0, "В ядре мало снабжения: нужно " + var1.price + ", есть " + var16.supply + ".");
                     }
                  }

                  FLPVBuild.PlacedStructureState var17 = FLPVBuild.placeSite(var0, var1.structure, var2, var4, var6, var8 * 90.0F);
                  if (var17 == null) {
                     return fail(var0, "Место занято: выберите ровную свободную площадку.");
                  } else {
                     if (var1 == PvdBase.Kind.CORE) {
                        PvdOwner.pay(var0.server, var9.side, 500, var0.getGameProfile().getName(), "ядро ПВД «" + var9.name + "»");
                     } else {
                        take(var16, PvdCargo.SUPPLY, var1.price);
                     }

                     FLPVPvdPosts.Post var18 = new FLPVPvdPosts.Post();
                     var18.structureId = var17.id;
                     var18.kind = var1.id;
                     var18.side = var9.side;
                     var18.point = var9.id;
                     var18.pointName = var9.name;
                     var18.owner = var0.getUUID().toString();
                     synchronized (FLPVPvdPosts.class) {
                        FLPVPvdPosts.config().posts.add(var18);
                     }

                     FLPVPvdPosts.saveNow();
                     var0.sendSystemMessage(
                        Component.literal(
                           "§a[ПВД] §fПлощадка «"
                              + var1.structure.title()
                              + "» готова, "
                              + (var1 == PvdBase.Kind.CORE ? "из казны взято 500 $" : "из ядра взято " + boxes(var1.price))
                              + ". Держите рядом ПКМ сапёрной лопатой: один строит 5 мин, вместе быстрее."
                        )
                     );
                     FLPVActionLog.log(var0.getGameProfile().getName(), "ПВД", "стройплощадка", var1.structure.title() + " у «" + var9.name + "»");
                     return 1;
                  }
               }
            }
         }
      } else {
         return fail(var0, "Подойди ближе к месту.");
      }
   }

   static int placeLooking(ServerPlayer var0, PvdBase.Kind var1) {
      Vec3 var2 = var0.getEyePosition();
      BlockHitResult var3 = var0.level().clip(new ClipContext(var2, var2.add(var0.getViewVector(1.0F).scale(12.0)), Block.COLLIDER, Fluid.NONE, var0));
      return var3.getType() != Type.BLOCK
         ? fail(var0, "Смотрите на землю, где встанет постройка (до 12 блоков).")
         : place(
            var0,
            var1,
            var3.getBlockPos().getX() + 0.5,
            PvdGround.floor(var0.level(), var3.getBlockPos()),
            var3.getBlockPos().getZ() + 0.5,
            Math.floorMod(-Math.round(var0.getYRot() / 90.0F), 4)
         );
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         try {
            hint(var0.getServer());
            second(var0.getServer(), ticks / 20);
         } catch (Throwable var2) {
            if (failedAt == 0 || ticks - failedAt > 1200) {
               FLPV.LOGGER.error("The forward bases failed", var2);
            }

            failedAt = ticks;
         }
      }
   }

   private static void hint(MinecraftServer var0) {
      List var1 = FLPVPbr.all();
      if (!var1.isEmpty()) {
         double var2 = FLPVPvdPosts.config().range;
         long var4 = System.currentTimeMillis();

         for (ServerPlayer var7 : var0.getPlayerList().getPlayers()) {
            UUID var8 = var7.getUUID();
            Integer var9 = IN_ZONE.get(var8);
            FLPVPbr.Point var10 = null;
            if (var7.isAlive() && !var7.isSpectator()) {
               String var11 = PvdOwner.of(var7);

               for (FLPVPbr.Point var13 : (List<FLPVPbr.Point>)var1) {
                  if (var13.side.equals(var11)) {
                     double var14 = var13.x - var7.getX();
                     double var16 = var13.z - var7.getZ();
                     double var18 = var9 != null && var9 == var13.id ? var2 + 10.0 : var2;
                     if (!(var14 * var14 + var16 * var16 > var18 * var18)
                        && !(Math.abs(var13.y - var7.getY()) > 40.0)
                        && var7.level().dimension().location().toString().equals(var13.dim)) {
                        var10 = var13;
                        break;
                     }
                  }
               }
            }

            if (var10 == null) {
               if (var9 != null) {
                  IN_ZONE.remove(var8);
               }
            } else if (var9 == null || var9 != var10.id) {
               IN_ZONE.put(var8, var10.id);
               Long var20 = HINTED.get(var8);
               if ((var20 == null || var4 - var20 >= 60000L) && mayPlan(var7)) {
                  HINTED.put(var8, var4);
                  FLPVNetwork.CHANNEL
                     .send(PacketDistributor.PLAYER.with(() -> var7), new FLPVAreaNoticeS2CPacket(1, 0, -1, 0, 0, "ПОСТАВИТЬ ПОСТРОЙКУ ПВД: /pvd"));
                  var7.sendSystemMessage(
                     Component.literal("§6[ПВД «" + var10.name + "»] §fНужна постройка? Схемы здесь: ")
                        .append(
                           Component.literal("§e§n/pvd")
                              .withStyle(
                                 var0x -> var0x.withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/pvd"))
                                    .withHoverEvent(
                                       new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Открыть схемы базы"))
                                    )
                              )
                        )
                  );
               }
            }
         }
      }
   }

   private static void second(MinecraftServer var0, int var1) {
      List<FLPVPvdPosts.Post> var2 = posts();
      if (!var2.isEmpty() || !TOLD.isEmpty()) {
         if (var1 % 5 == 0) {
            FLPVPvdPosts.prune();
            var2 = posts();

            for (FLPVPvdPosts.Post var4 : var2) {
               refill(var4);
            }
         }

         HashMap<String, Integer> var6 = new HashMap<>();

         for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
            var6.merge(PvdOwner.of(var5), 1, Integer::sum);
         }

         for (FLPVPvdPosts.Post var9 : var2) {
            if (PvdBase.Kind.CORE.id.equals(var9.kind) && var9.supply > 0 && built(var9) && var6.getOrDefault(var9.side, 0) >= 5 && ++var9.upkeep >= 900) {
               var9.upkeep = 0;
               take(var9, PvdCargo.SUPPLY, 1);
               if (var9.supply == 10) {
                  say(var0, var9, "§e[ПВД «" + var9.pointName + "»] §fСнабжения осталось 10 ящиков. Нужна фура.");
               } else if (var9.supply == 0) {
                  say(var0, var9, "§c[ПВД «" + var9.pointName + "»] §fСнабжение кончилось: постройки не работают, пока не придёт фура.");
               }
            }
         }

         serve(var0, var2);
         tell(var0, var2);
         if (dirty && var1 % 10 == 0) {
            dirty = false;
            FLPVPvdPosts.saveNow();
         }
      }
   }

   private static void refill(FLPVPvdPosts.Post var0) {
      PvdBase.Kind var1 = PvdBase.Kind.of(var0.kind);
      if (var1 != null && var1.store != 0 && var0.materials + var1.crate <= var1.store) {
         FLPVPvdPosts.Post var2 = coreOf(var0);
         if (var2 != null && built(var0) && stock(var2, var1.cargo) > 0) {
            take(var2, var1.cargo, 1);
            var0.materials = var0.materials + var1.crate;
         }
      }
   }

   private static void serve(MinecraftServer var0, List<FLPVPvdPosts.Post> var1) {
      long var2 = System.currentTimeMillis();

      for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
         Entity var6 = var5.isPassenger() ? IvfFleet.ridden(var5) : null;
         if (var6 != null && (var6.getFirstPassenger() == var5 || var6.getControllingPassenger() == var5)) {
            FLPVPvdPosts.Post var7 = null;
            String var8 = PvdOwner.of(var5);
            double var9 = Double.MAX_VALUE;

            for (FLPVPvdPosts.Post var12 : var1) {
               if (var12.kind.equals(PvdBase.Kind.AMMO.id) || var12.kind.equals(PvdBase.Kind.FUEL.id)) {
                  FLPVBuild.PlacedStructureState var13 = body(var12);
                  if (var13 != null && var13.complete() && var6.level() == var0.overworld() && var8.equals(var12.side)) {
                     double var14 = Math.hypot(var6.getX() - var13.x, var6.getZ() - var13.z);
                     if (var14 < var9 && var14 <= 9.0 + var6.getBbWidth() / 2.0 && Math.abs(var6.getY() - var13.y) < 4.0) {
                        var9 = var14;
                        var7 = var12;
                     }
                  }
               }
            }

            PvdBase.Stop var16 = STOPS.get(var6.getUUID());
            if (var7 == null) {
               if (var16 != null) {
                  STOPS.remove(var6.getUUID());
                  progress(var5, 0, "");
               }
            } else {
               if (var16 == null) {
                  STOPS.put(var6.getUUID(), var16 = new PvdBase.Stop());
               }

               var16.seen = var2;
               boolean var17 = var6.position().distanceToSqr(var16.at) < 0.09;
               var16.at = var6.position();
               if (!var16.served) {
                  if (!var17) {
                     if (var16.seconds > 0) {
                        progress(var5, 0, "");
                     }

                     var16.seconds = 0;
                  } else {
                     boolean var18 = var7.kind.equals(PvdBase.Kind.FUEL.id);
                     if (var7.materials < 20) {
                        var16.served = true;
                        fail(var5, var18 ? "На заправке пусто: в ядре нет ящиков снабжения." : "Пункт боепитания пуст: в ядре нет ящиков боеприпасов.");
                     } else if (++var16.seconds < 5) {
                        progress(var5, var16.seconds * 100 / 5, var18 ? "Заправка" : "Пополнение боезапаса");
                     } else {
                        var16.served = true;
                        progress(var5, 0, "");
                        if (!IvfFleet.isDestroyed(var6)) {
                           if (var18) {
                              IvfFleet.setFuel(var6, 1.0);
                           } else {
                              IvfFleet.resupply(var6);
                           }

                           var7.materials -= 20;
                           changed();
                           var5.playNotifySound(SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.9F, 0.8F);
                           var5.sendSystemMessage(Component.literal(var18 ? "§a[ПВД] §fБаки полные." : "§a[ПВД] §fБоезапас и топливо пополнены."));
                        }
                     }
                  }
               }
            }
         }
      }

      STOPS.values().removeIf(var2x -> var2 - var2x.seen > 10000L);
   }

   private static void progress(ServerPlayer var0, int var1, String var2) {
      FLPVApps.send(var0, "pvd", 4, var2x -> {
         var2x.writeByte(var1);
         var2x.writeUtf(var2, 40);
      });
   }

   private static void tell(MinecraftServer var0, List<FLPVPvdPosts.Post> var1) {
      FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.buffer());

      byte[] var3;
      try {
         int var4 = 0;

         for (FLPVPvdPosts.Post var6 : var1) {
            if (built(var6)) {
               var4++;
            }
         }

         var2.writeVarInt(var4);

         for (FLPVPvdPosts.Post var15 : var1) {
            if (built(var15)) {
               PvdBase.Kind var7 = PvdBase.Kind.of(var15.kind);
               var2.writeLong(var15.structureId);
               var2.writeByte(!works(var15) && (var7 != PvdBase.Kind.CORE || var15.supply <= 0) ? 0 : 1);
               if (var7 == PvdBase.Kind.CORE) {
                  FLPVPvdPosts.Post var8 = post(var15.side, var15.point, PvdBase.Kind.FUEL);
                  var2.writeByte(part(var15.supply, 80));
                  var2.writeByte(part(var15.ammo, 80));
                  var2.writeByte(var8 == null ? 0 : part(var8.materials, PvdBase.Kind.FUEL.store));
               } else {
                  var2.writeByte(var7 != null && var7.store != 0 ? part(var15.materials, var7.store) : 0);
                  var2.writeByte(var15.materials > 127 ? 127 : var15.materials);
                  var2.writeByte(0);
               }

               float[] var16 = PvdSky.aim(var15.structureId);
               var2.writeShort(Math.round(var16[0]));
               var2.writeByte(Math.round(var16[1]));
            }
         }

         var3 = new byte[var2.readableBytes()];
         var2.readBytes(var3);
      } finally {
         var2.release();
      }

      for (ServerPlayer var14 : var0.getPlayerList().getPlayers()) {
         if (!Arrays.equals(var3, TOLD.get(var14.getUUID()))) {
            TOLD.put(var14.getUUID(), var3);
            FLPVApps.send(var14, "pvd", 2, var1x -> var1x.writeBytes(var3));
         }
      }
   }

   static void tellNow(MinecraftServer var0) {
      tell(var0, posts());
   }

   private static int part(int var0, int var1) {
      return Math.min(100, (var0 * 100 + var1 - 1) / var1);
   }

   public static FLPVBuild.PlacedStructureState tentFor(ServerPlayer var0, double var1, double var3) {
      FLPVBuild.PlacedStructureState var5 = null;
      double var6 = Double.MAX_VALUE;
      String var8 = PvdOwner.of(var0);

      for (FLPVPvdPosts.Post var10 : posts()) {
         if (PvdBase.Kind.TENT.id.equals(var10.kind) && var10.side.equals(var8) && works(var10)) {
            FLPVBuild.PlacedStructureState var11 = body(var10);
            double var12 = (var11.x - var1) * (var11.x - var1) + (var11.z - var3) * (var11.z - var3);
            if (var12 < var6) {
               var6 = var12;
               var5 = var11;
            }
         }
      }

      for (FLPVBuild.PlacedStructureState var15 : oldTents()) {
         double var16 = (var15.x - var1) * (var15.x - var1) + (var15.z - var3) * (var15.z - var3);
         if (!(var16 >= var6)) {
            FLPVPbr.Point var13 = pointAt(var15);
            if (var13 != null && var13.side.equals(var8) && supplied(var13)) {
               var6 = var16;
               var5 = var15;
            }
         }
      }

      return var5;
   }

   public static String nameOf(FLPVBuild.PlacedStructureState var0) {
      FLPVPvdPosts.Post var1 = var0 == null ? null : FLPVPvdPosts.postOf(var0.id);
      if (var1 != null) {
         return var1.pointName;
      } else {
         FLPVPbr.Point var2 = var0 != null && var0.structure == FLPVStructures.MAIN_TENT_STRUCTURE ? pointAt(var0) : null;
         return var2 != null && var2.name != null ? var2.name : "";
      }
   }

   public static double[] insideTent(ServerLevel var0, FLPVBuild.PlacedStructureState var1) {
      ArrayList<double[]> var2 = new ArrayList<>(Arrays.asList(PvdModel.of(var1.structure.mesh()).marks("spawn")));
      Collections.shuffle(var2);

      for (double var3 = 0.05; var3 < 1.2; var3 += 0.25) {
         for (double[] var6 : var2) {
            Vec3 var7 = world(var1, var6).add(0.0, var3, 0.0);
            if (var0.noCollision(new AABB(var7.x - 0.3, var7.y, var7.z - 0.3, var7.x + 0.3, var7.y + 1.8, var7.z + 0.3))
               )
             {
               return new double[]{var7.x, var7.y, var7.z};
            }
         }
      }

      Vec3 var8 = var2.isEmpty() ? new Vec3(var1.x, var1.y, var1.z) : world(var1, (double[])var2.get(0));
      return new double[]{var8.x, var8.y + 0.05, var8.z};
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      TOLD.remove(var0.getEntity().getUUID());
      IN_ZONE.remove(var0.getEntity().getUUID());
      HINTED.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      if (dirty) {
         FLPVPvdPosts.saveNow();
      }

      dirty = false;
      TOLD.clear();
      STOPS.clear();
      IN_ZONE.clear();
      HINTED.clear();
   }

   static LiteralArgumentBuilder<CommandSourceStack> stockCommand() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("stock").requires(var0 -> var0.hasPermission(2)))
         .then(
            Commands.argument("supply", IntegerArgumentType.integer(0, 80))
               .then(Commands.argument("ammo", IntegerArgumentType.integer(0, 80)).executes(var0 -> {
                  ServerPlayer var1 = ((CommandSourceStack)var0.getSource()).getPlayerOrException();
                  FLPVPvdPosts.Post var2 = null;

                  for (FLPVPvdPosts.Post var4 : posts()) {
                     FLPVBuild.PlacedStructureState var5 = PvdBase.Kind.CORE.id.equals(var4.kind) ? body(var4) : null;
                     if (var5 != null && var1.distanceToSqr(var5.x, var5.y, var5.z) < 1600.0) {
                        var2 = var4;
                     }
                  }

                  if (var2 == null) {
                     return fail(var1, "Рядом (40 блоков) нет ядра ПВД.");
                  } else {
                     var2.supply = IntegerArgumentType.getInteger(var0, "supply");
                     var2.ammo = IntegerArgumentType.getInteger(var0, "ammo");
                     FLPVPvdPosts.saveNow();
                     var1.sendSystemMessage(
                        Component.literal("§a[ПВД] В ядре «" + var2.pointName + "»: снабжение " + var2.supply + ", боеприпасы " + var2.ammo + ".")
                     );
                     return 1;
                  }
               }))
         );
   }

   public static enum Kind {
      CORE("core", FLPVStructures.PVD_CORE, 0, 0, null, 0),
      TENT("tent", FLPVStructures.PVD_TENT, 2, 0, null, 0),
      AMMO("ammo", FLPVStructures.AMMO, 3, 100, PvdCargo.AMMO, 20),
      FUEL("fuel", FLPVStructures.PVD_FUEL, 6, 120, PvdCargo.SUPPLY, 40),
      RADIO("radio", FLPVStructures.RADIO, 3, 0, null, 0),
      RADAR("radar", FLPVStructures.PVD_RADAR, 4, 0, null, 0),
      AA("aa", FLPVStructures.PVD_AA, 8, 8, PvdCargo.AMMO, 4);

      public final String id;
      public final FLPVStructures structure;
      public final int price;
      public final int store;
      public final int crate;
      public final PvdCargo cargo;

      private Kind(String var3, FLPVStructures var4, int var5, int var6, PvdCargo var7, int var8) {
         this.id = var3;
         this.structure = var4;
         this.price = var5;
         this.store = var6;
         this.cargo = var7;
         this.crate = var8;
      }

      public static PvdBase.Kind of(String var0) {
         for (PvdBase.Kind var4 : values()) {
            if (var4.id.equals(var0)) {
               return var4;
            }
         }

         return null;
      }

      public static PvdBase.Kind of(FLPVStructures var0) {
         for (PvdBase.Kind var4 : values()) {
            if (var4.structure == var0) {
               return var4;
            }
         }

         return null;
      }
   }

   private static final class Stop {
      Vec3 at = Vec3.ZERO;
      int seconds;
      boolean served;
      long seen;
   }
}
