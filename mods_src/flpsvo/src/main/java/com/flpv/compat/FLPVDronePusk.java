package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.industry.FLPVDroneBlast;
import com.flpv.industry.FLPVSafeClip;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVDeathCause;
import com.flpv.siren.SirenAlarm;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVDronePusk {
   static final int RAY = 3000;
   static final double START_DIST = 3500.0;
   static final double REAL_RADIUS = 192.0;
   static final double ORBIT_RADIUS = 90.0;
   static final double HOLD_RADIUS = 150.0;
   static final int HOLD_SECONDS = 120;
   static final int MAX_LAUNCHES = 8;
   private static final String P = "§6[Пуск] §f";
   private static final List<FLPVDronePusk.Launch> LAUNCHES = new ArrayList<>();
   private static final Map<Class<?>, Optional<Method>> STATIC_DETONATE = new ConcurrentHashMap<>();
   private static final Map<Class<?>, FLPVDronePusk.Api> APIS = new ConcurrentHashMap<>();

   private FLPVDronePusk() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void register(RegisterCommandsEvent var0) {
      if (ModList.get().isLoaded("fullfud")) {
         LiteralArgumentBuilder var1 = Commands.literal("pusk");

         for (FLPVDronePusk.Kind var5 : FLPVDronePusk.Kind.values()) {
            var1.then(Commands.literal(var5.id).executes(var1x -> launch((CommandSourceStack)var1x.getSource(), var5)));
         }

         var0.getDispatcher()
            .register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("shadedwar").requires(var0x -> var0x.hasPermission(2))).then(var1));
      }
   }

   static int launch(CommandSourceStack var0, FLPVDronePusk.Kind var1) {
      ServerPlayer var2 = var0.getPlayer();
      if (var2 == null) {
         var0.sendFailure(Component.literal("§6[Пуск] §fтолько игрок: цель берётся по взгляду"));
         return 0;
      } else {
         ServerLevel var3 = var2.serverLevel();
         if (!ForgeRegistries.ENTITY_TYPES.containsKey(new ResourceLocation(var1.entity))) {
            var0.sendFailure(Component.literal("§6[Пуск] §fв Shaded War нет " + var1.entity));
            return 0;
         } else {
            synchronized (LAUNCHES) {
               if (LAUNCHES.size() >= 8) {
                  var0.sendFailure(Component.literal("§6[Пуск] §fуже летят " + LAUNCHES.size() + " объектов, дождитесь попадания"));
                  return 0;
               }
            }

            Vec3 var26 = var2.getEyePosition();
            Vec3 var5 = var2.getLookAngle();
            double var6 = loadedReach(var3, var26, var5);
            BlockHitResult var8 = var6 < 1.0
               ? null
               : FLPVSafeClip.clip(var3, new ClipContext(var26, var26.add(var5.scale(var6)), Block.COLLIDER, Fluid.ANY, var2));
            if (var8 != null && var8.getType() == Type.BLOCK) {
               Vec3 var9 = var8.getLocation().add(Vec3.atLowerCornerOf(var8.getDirection().getNormal()).scale(0.3));
               FLPVDronePusk.Launch var10 = new FLPVDronePusk.Launch(var1, var3, var2, var9);
               double var11 = var2.getX() - var9.x;
               double var13 = var2.getZ() - var9.z;
               double var15 = var11 * var11 + var13 * var13 < 1.0 ? Math.atan2(-var5.z, -var5.x) : Math.atan2(var13, var11);
               double var17 = var15 + Math.toRadians(ThreadLocalRandom.current().nextDouble(-30.0, 30.0));
               var10.alt = Math.min(var9.y + var1.altitude, var3.getMaxBuildHeight() - 8.0);
               var10.x = var9.x + Math.cos(var17) * 3500.0;
               var10.z = var9.z + Math.sin(var17) * 3500.0;
               var10.y = var10.alt;
               var10.orbitSign = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
               double var19 = var1.orbitMax > 0 ? var1.orbit(90.0) : 250.0;
               var10.entryX = var9.x + Math.cos(var17) * var19;
               var10.entryZ = var9.z + Math.sin(var17) * var19;
               var10.orbitLeft = var1.orbitMax > 0 ? Math.toRadians(ThreadLocalRandom.current().nextInt(var1.orbitMin, var1.orbitMax + 1)) : 0.0;
               var10.heading = Math.atan2(var9.z - var10.z, var9.x - var10.x);
               var10.speed = var1.speed * 0.85;
               synchronized (LAUNCHES) {
                  LAUNCHES.add(var10);
               }

               SirenAlarm.addVirtual(var10);
               String var27 = FLPVDroneSight.clock(secondsLeft(var10));
               double var22 = Math.sqrt(var2.distanceToSqr(var9));
               var0.sendSuccess(
                  () -> Component.literal(
                     "§6[Пуск] §f"
                        + var1.label
                        + " запущен, долетит через "
                        + var27
                        + (var10.orbitLeft > 0.0 ? " (с облётом цели)" : "")
                        + ". Цель "
                        + fmt(var9)
                        + ", до цели от вас "
                        + (int)var22
                        + " бл., старт в 3500 бл. от цели"
                  ),
                  true
               );
               FLPVDroneSight.timer(var2.server, List.of(var10));
               FLPVActionLog.log(
                  var10.operatorName,
                  "Shaded War",
                  "админ: пуск " + var1.id,
                  "цель " + Mth.floor(var9.x) + " " + Mth.floor(var9.y) + " " + Mth.floor(var9.z)
               );
               return 1;
            } else {
               var0.sendFailure(
                  Component.literal(
                     "§6[Пуск] §fцель не найдена: по взгляду нет блока в загруженных чанках (луч дошёл до "
                        + (int)var6
                        + " блоков). Наведитесь на землю или постройку ближе"
                  )
               );
               return 0;
            }
         }
      }
   }

   static int secondsLeft(FLPVDronePusk.Launch var0) {
      if (var0.phase == FLPVDronePusk.Phase.HOLD) {
         return -1;
      } else {
         double var1 = var0.kind.dive - var0.diveTicks;
         if (var0.phase == FLPVDronePusk.Phase.DIVE) {
            double var3 = var0.held ? 1.0 : Math.min(1.0, var0.diveTicks / (var0.kind.dive * 0.5));
            var1 = Mth.lerp(var3, var1, var0.kind.bend * var0.position().distanceTo(var0.target) / var0.speed);
         } else {
            double var8 = var0.kind.orbit(90.0);
            double var5 = Math.max(0.0, var0.orbitLeft) * var8;
            if (var0.phase == FLPVDronePusk.Phase.CRUISE) {
               var5 += Math.max(0.0, Math.hypot(var0.target.x - var0.x, var0.target.z - var0.z) - (var0.kind.orbitMax > 0 ? var8 : 250.0));
            }

            var1 += var5 / var0.kind.speed;
         }

         return Math.max(1, (int)Math.ceil(var1 / 20.0));
      }
   }

   static double loadedReach(ServerLevel var0, Vec3 var1, Vec3 var2) {
      int var3 = Integer.MIN_VALUE;
      int var4 = Integer.MIN_VALUE;

      for (double var5 = 0.0; var5 <= 3000.0; var5 += 8.0) {
         double var7 = var1.x + var2.x * var5;
         double var9 = var1.y + var2.y * var5;
         double var11 = var1.z + var2.z * var5;
         if (var9 < var0.getMinBuildHeight() || var9 > var0.getMaxBuildHeight()) {
            return Math.max(0.0, var5 - 8.0);
         }

         int var13 = Mth.floor(var7) >> 4;
         int var14 = Mth.floor(var11) >> 4;
         if (var13 != var3 || var14 != var4) {
            var3 = var13;
            var4 = var14;
            if (var0.getChunkSource().getChunkNow(var13, var14) == null) {
               return Math.max(0.0, var5 - 8.0);
            }
         }
      }

      return 3000.0;
   }

   private static String fmt(Vec3 var0) {
      return Mth.floor(var0.x) + " " + Mth.floor(var0.y) + " " + Mth.floor(var0.z);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == net.minecraftforge.event.TickEvent.Phase.END) {
         ArrayList<FLPVDronePusk.Launch> var1;
         synchronized (LAUNCHES) {
            if (LAUNCHES.isEmpty()) {
               return;
            }

            var1 = new ArrayList<>(LAUNCHES);
         }

         MinecraftServer var8 = var0.getServer();

         for (FLPVDronePusk.Launch var4 : var1) {
            try {
               step(var8, var4);
            } catch (RuntimeException var6) {
               FLPV.LOGGER.warn("FrontPole: /shadedwar pusk failed: {}", var6.toString());
               finish(var8, var4, "сбой полёта: " + var6.getClass().getSimpleName(), true);
            }
         }

         if (var8.getTickCount() % 20 == 0) {
            FLPVDroneSight.timer(var8, var1);
         }
      }
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent var0) {
      synchronized (LAUNCHES) {
         for (FLPVDronePusk.Launch var3 : LAUNCHES) {
            SirenAlarm.removeVirtual(var3);
         }

         LAUNCHES.clear();
      }
   }

   private static void step(MinecraftServer var0, FLPVDronePusk.Launch var1) {
      if (!var1.done) {
         if (var1.real != null && var1.real.isRemoved()) {
            var1.real = null;
            finish(var0, var1, var1.kind.label + " уничтожен до цели (сбит или врезался) у " + fmt(new Vec3(var1.x, var1.y, var1.z)), false);
         } else {
            Vec3 var2 = var1.target;
            FLPVDronePusk.Kind var3 = var1.kind;
            double var4 = var2.x - var1.x;
            double var6 = var2.z - var1.z;
            double var8 = Math.sqrt(var4 * var4 + var6 * var6);
            double var10;
            double var12;
            switch (var1.phase) {
               case CRUISE:
                  var10 = var1.entryX;
                  var12 = var1.entryZ;
                  double var46 = var3.orbitMax > 0 ? var3.orbit(90.0) : 250.0;
                  if (var8 <= var46 + var1.speed) {
                     if (var1.orbitLeft > 0.0) {
                        var1.phase = FLPVDronePusk.Phase.ORBIT;
                        var1.orbitRadius = var3.orbit(90.0);
                        var1.orbitAngle = Math.atan2(var1.z - var2.z, var1.x - var2.x);
                     } else {
                        var1.phase = FLPVDronePusk.Phase.DIVE;
                     }
                  }
                  break;
               case ORBIT:
               case HOLD:
                  double var14 = Math.atan2(var1.z - var2.z, var1.x - var2.x);
                  double var16 = Math.toRadians(28.0) * var1.orbitSign;
                  var10 = var2.x + Math.cos(var14 + var16) * var1.orbitRadius;
                  var12 = var2.z + Math.sin(var14 + var16) * var1.orbitRadius;
                  double var18 = wrap(var14 - var1.orbitAngle);
                  var1.orbitAngle = var14;
                  if (var1.phase == FLPVDronePusk.Phase.ORBIT) {
                     var1.orbitLeft = var1.orbitLeft - Math.abs(var18);
                     if (var1.orbitLeft <= 0.0) {
                        var1.phase = FLPVDronePusk.Phase.DIVE;
                     }
                  } else if (var1.real == null && ++var1.holdTicks % 20 == 0 && var1.holdTicks >= 2400) {
                     finish(var0, var1, "отменён: у цели " + fmt(var2) + " 120 с нет загруженных чанков (рядом нет игроков)", false);
                     return;
                  }

                  if (var1.phase == FLPVDronePusk.Phase.HOLD && ticking(var1.level, var1.x, var1.y, var1.z)) {
                     var1.phase = FLPVDronePusk.Phase.DIVE;
                  }
                  break;
               default:
                  var10 = var2.x;
                  var12 = var2.z;
            }

            boolean var47 = var1.phase == FLPVDronePusk.Phase.DIVE;
            if (var47) {
               var1.diveTicks++;
            }

            double var15 = var1.position().distanceTo(var2);
            double var17 = Math.atan2(var12 - var1.z, var10 - var1.x);
            double var19 = var1.speed / var3.turnRadius * (var47 && var15 < 80.0 ? 2.5 : 1.0);
            var1.turn = Mth.clamp(wrap(var17 - var1.heading), -var19, var19);
            var1.heading = wrap(var1.heading + var1.turn);
            double var21 = var3.speed * (var47 ? 1.2 : 1.0);
            var1.speed = var1.speed + Mth.clamp(var21 - var1.speed, -0.04, 0.04);
            double var23;
            if (var47) {
               var23 = Math.atan2(var2.y - var1.y, Math.max(var8, 0.5));
            } else {
               double var25 = var1.x + Math.cos(var1.heading) * var1.speed * 25.0;
               double var27 = var1.z + Math.sin(var1.heading) * var1.speed * 25.0;
               if (solid(var1.level, var25, var1.alt, var27) || solid(var1.level, var25, var1.alt - 6.0, var27)) {
                  var1.alt = Math.min(var1.alt + 1.0, var1.level.getMaxBuildHeight() - 8.0);
               }

               var23 = Mth.clamp((var1.alt - var1.y) * 0.02, -0.25, 0.25);
            }

            double var48 = var47 ? (var15 < 60.0 ? 0.09 : 0.045) : 0.02;
            var1.gamma = var1.gamma + Mth.clamp(var23 - var1.gamma, -var48, var48);
            if (var47 && var15 < 50.0) {
               var1.heading = wrap(var1.heading + wrap(var17 - var1.heading) * 0.35);
               var1.gamma = var1.gamma + (var23 - var1.gamma) * 0.35;
            }

            double var49 = var1.speed * Math.cos(var1.gamma);
            double var29 = var1.speed * Math.sin(var1.gamma);
            double var31 = var1.x + Math.cos(var1.heading) * var49;
            double var33 = var1.y + var29;
            double var35 = var1.z + Math.sin(var1.heading) * var49;
            Vec3 var37 = new Vec3(var31 - var1.x, var33 - var1.y, var35 - var1.z);
            if (!var47 || !(var15 <= var1.speed + 0.5) && (!(var15 < 10.0) || !(var15 > var1.lastDist))) {
               if (var47) {
                  var1.lastDist = var15;
               }

               double var50 = var31 - var1.x;
               double var51 = var33 - var1.y;
               double var42 = var35 - var1.z;
               double var44 = Math.hypot(var31 - var2.x, var35 - var2.z);
               if (var1.real == null) {
                  if (alive(var1.level, var31, var33, var35)) {
                     var1.x = var31;
                     var1.y = var33;
                     var1.z = var35;
                     spawnReal(var0, var1, var50, var51, var42);
                     return;
                  }

                  if (var1.phase == FLPVDronePusk.Phase.DIVE && var44 <= var1.speed * 2.0 && var44 <= 192.0 && !ticking(var1.level, var31, var33, var35)) {
                     hold(var1);
                     return;
                  }
               } else if (!alive(var1.level, var31, var33, var35)) {
                  discard(var1.real);
                  var1.real = null;
                  var1.pictures = 0;
               }

               var1.x = var31;
               var1.y = var33;
               var1.z = var35;
               if (var1.real != null) {
                  fly(var1, var50, var51, var42);
               } else {
                  attitude(var1, var50, var51, var42);
               }

               FLPVDroneSight.show(var1, var50, var51, var42);
            } else if (var1.real == null && !ticking(var1.level, var2.x, var2.y, var2.z)) {
               hold(var1);
            } else {
               Vec3 var38 = var37.lengthSqr() > 1.0E-6 ? var37.normalize() : new Vec3(0.0, -1.0, 0.0);
               Vec3 var39 = var2.subtract(var38.scale(0.75));
               var1.x = var39.x;
               var1.y = var39.y;
               var1.z = var39.z;
               if (var1.real == null) {
                  spawnReal(var0, var1, var37.x, var37.y, var37.z);
               }

               if (var1.real != null) {
                  var1.real.setPos(var39.x, var39.y, var39.z);
                  Entity var40 = var1.real;
                  boolean var41 = detonate(var40, var38.scale(var1.speed), var39);
                  if (!FLPVDroneBlast.blasted(var40)) {
                     FLPV.LOGGER
                        .warn(
                           "FrontPole: /shadedwar pusk: the hook of Shaded War did not fire for {} (detonate called: {}); FLPV makes the blast of the blocks itself",
                           var40.getClass().getSimpleName(),
                           var41
                        );
                     FLPVDroneBlast.onDroneBlast(var1.level, var40, var39);
                  }

                  finish(var0, var1, var3.label + " поразил цель " + fmt(var2) + ". " + FLPVDroneBlast.report(var1.level), false);
               } else {
                  finish(var0, var1, "отменён: не удалось создать " + var3.entity + " у цели", true);
               }
            }
         }
      }
   }

   private static void discard(Entity var0) {
      try {
         Method var1 = api(var0.getClass()).suppressItemDrop;
         if (var1 != null) {
            var1.invoke(var0);
         }
      } catch (RuntimeException | ReflectiveOperationException var2) {
      }

      var0.discard();
   }

   private static double wrap(double var0) {
      while (var0 > Math.PI) {
         var0 -= Math.PI * 2;
      }

      while (var0 < -Math.PI) {
         var0 += Math.PI * 2;
      }

      return var0;
   }

   private static void hold(FLPVDronePusk.Launch var0) {
      var0.phase = FLPVDronePusk.Phase.HOLD;
      var0.orbitRadius = var0.kind.orbit(150.0);
      var0.orbitAngle = Math.atan2(var0.z - var0.target.z, var0.x - var0.target.x);
      var0.alt = Math.max(var0.alt, var0.target.y + var0.kind.altitude);
      if (!var0.held) {
         var0.held = true;
         var0.holdTicks = 0;
         ServerPlayer var1 = var0.level.getServer().getPlayerList().getPlayer(var0.operator);
         if (var1 != null) {
            var1.sendSystemMessage(Component.literal("§6[Пуск] §f" + var0.kind.label + ": у цели нет загруженных чанков, кружит до 120 с"));
         }
      }
   }

   private static boolean ticking(ServerLevel var0, double var1, double var3, double var5) {
      int var7 = Mth.floor(var1) >> 4;
      int var8 = Mth.floor(var5) >> 4;
      return var0.getChunkSource().getChunkNow(var7, var8) != null && var0.areEntitiesLoaded(ChunkPos.asLong(var7, var8));
   }

   private static boolean alive(ServerLevel var0, double var1, double var3, double var5) {
      return ticking(var0, var1, var3, var5) && var0.isPositionEntityTicking(BlockPos.containing(var1, var3, var5));
   }

   private static boolean solid(ServerLevel var0, double var1, double var3, double var5) {
      LevelChunk var7 = var0.getChunkSource().getChunkNow(Mth.floor(var1) >> 4, Mth.floor(var5) >> 4);
      if (var7 == null) {
         return false;
      } else {
         BlockPos var8 = BlockPos.containing(var1, var3, var5);
         BlockState var9 = var7.getBlockState(var8);
         return !var9.isAir() && !var9.getCollisionShape(var0, var8).isEmpty();
      }
   }

   private static void finish(MinecraftServer var0, FLPVDronePusk.Launch var1, String var2, boolean var3) {
      var1.done = true;
      if (var1.real != null && !var1.real.isRemoved() && var3) {
         discard(var1.real);
      }

      var1.real = null;
      FLPVDroneSight.gone(var1);
      boolean var4;
      synchronized (LAUNCHES) {
         LAUNCHES.remove(var1);
         var4 = LAUNCHES.stream().anyMatch(var1x -> var1x.operator.equals(var1.operator));
      }

      SirenAlarm.removeVirtual(var1);
      ServerPlayer var8 = var0 == null ? null : var0.getPlayerList().getPlayer(var1.operator);
      if (var8 != null) {
         var8.sendSystemMessage(Component.literal((var3 ? "§c[Пуск] " : "§6[Пуск] §f") + var2));
      }

      if (var8 != null && !var4) {
         var8.displayClientMessage(Component.empty(), true);
      }

      FLPV.LOGGER.info("FrontPole: /shadedwar pusk {} by {}: {}", new Object[]{var1.kind.id, var1.operatorName, var2});
   }

   private static void spawnReal(MinecraftServer var0, FLPVDronePusk.Launch var1, double var2, double var4, double var6) {
      EntityType var8 = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(var1.kind.entity));
      Entity var9 = var8 == null ? null : var8.create(var1.level);
      if (var9 != null) {
         var9.setUUID(var1.id);
         FLPVDeathCause.called(var9, var1.kind.id);
         attitude(var1, var2, var4, var6);
         var9.moveTo(var1.x, var1.y, var1.z, var1.kind.missile ? var1.yaw - 180.0F : var1.yaw, var1.pitch);
         FLPVDronePusk.Api var10 = api(var9.getClass());
         ServerPlayer var11 = var0.getPlayerList().getPlayer(var1.operator);
         if (var1.level.addFreshEntity(var9)) {
            try {
               if (var11 != null && var10.assignOwner != null) {
                  var10.assignOwner.invoke(var9, var11);
               }
            } catch (RuntimeException | ReflectiveOperationException var14) {
            }

            try {
               if (var10.setTestHover != null) {
                  var10.setTestHover.invoke(var9, true);
               }
            } catch (RuntimeException | ReflectiveOperationException var13) {
            }

            var1.real = var9;
            fly(var1, var2, var4, var6);
         }
      }
   }

   private static void attitude(FLPVDronePusk.Launch var0, double var1, double var3, double var5) {
      double var7 = Math.sqrt(var1 * var1 + var5 * var5);
      if (var7 > 1.0E-4) {
         var0.yaw = (float)Math.toDegrees(Math.atan2(-var1, var5));
      }

      var0.pitch = (float)(-Math.toDegrees(Math.atan2(var3, Math.max(var7, 1.0E-4))));
      double var9 = Math.max(1.0E-4, var0.speed / var0.kind.turnRadius);
      float var11 = (float)Mth.clamp(-var0.turn / var9 * 35.0, -35.0, 35.0);
      var0.roll = var0.roll + (var11 - var0.roll) * 0.15F;
   }

   private static void fly(FLPVDronePusk.Launch var0, double var1, double var3, double var5) {
      Entity var7 = var0.real;
      attitude(var0, var1, var3, var5);
      FLPVDronePusk.Api var8 = api(var7.getClass());
      float var9 = var0.kind.missile ? var0.yaw - 180.0F : var0.yaw;
      float var10 = var0.pitch;
      if (var0.kind.missile && var8.modelBasePitch != null) {
         try {
            var10 += ((Number)var8.modelBasePitch.invoke(var7)).floatValue();
         } catch (RuntimeException | ReflectiveOperationException var12) {
         }
      }

      var7.setPos(var0.x, var0.y, var0.z);
      var7.setDeltaMovement(var1, var3, var5);
      var7.hasImpulse = true;
      var7.setYRot(var9);
      var7.setXRot(var10);
      set(var8.testHoverPos, var7, new Vec3(var0.x, var0.y, var0.z));
      setNumber(var8.bodyYaw, var7, var9);
      setNumber(var8.bodyPitch, var7, var10);
      setNumber(var8.bodyRoll, var7, var0.roll);
   }

   private static boolean detonate(Entity var0, Vec3 var1, Vec3 var2) {
      FLPVDronePusk.Api var3 = api(var0.getClass());
      boolean var4 = false;

      try {
         if (var3.setTestHover != null) {
            var3.setTestHover.invoke(var0, false);
         }

         if (var3.detonate2 != null) {
            var3.detonate2.invoke(var0, var2, var1);
            var4 = true;
         } else if (var3.detonate1 != null) {
            var3.detonate1.invoke(var0, var2);
            var4 = true;
         } else {
            Method var5 = staticDetonate(var0);
            if (var5 != null) {
               var5.invoke(null, var0, var2);
               var4 = true;
            }
         }
      } catch (RuntimeException | ReflectiveOperationException var6) {
         FLPV.LOGGER.warn("FrontPole: /shadedwar pusk: detonate of {} failed: {}", var0.getClass().getSimpleName(), var6.toString());
      }

      if (!var0.isRemoved()) {
         var0.discard();
      }

      return var4;
   }

   private static Method staticDetonate(Entity var0) {
      return STATIC_DETONATE.computeIfAbsent(
            var0.getClass(),
            var0x -> {
               try {
                  Class var1 = Class.forName("com.fullfud.fullfud.common.entity.ShahedDamage", false, var0x.getClassLoader());

                  for (Method var5 : var1.getDeclaredMethods()) {
                     Class[] var6 = var5.getParameterTypes();
                     if ("detonate".equals(var5.getName())
                        && Modifier.isStatic(var5.getModifiers())
                        && var6.length == 2
                        && var6[0].isAssignableFrom((Class<?>)var0x)
                        && var6[1] == Vec3.class) {
                        var5.setAccessible(true);
                        return Optional.of(var5);
                     }
                  }
               } catch (LinkageError | RuntimeException | ReflectiveOperationException var7) {
               }

               return Optional.empty();
            }
         )
         .orElse(null);
   }

   private static FLPVDronePusk.Api api(Class<?> var0) {
      return APIS.computeIfAbsent(
         var0,
         var0x -> new FLPVDronePusk.Api(
            method((Class<?>)var0x, "setTestHover", boolean.class),
            method((Class<?>)var0x, "assignOwner", ServerPlayer.class),
            method((Class<?>)var0x, "detonate", Vec3.class),
            method((Class<?>)var0x, "detonate", Vec3.class, Vec3.class),
            method((Class<?>)var0x, "getModelBasePitch"),
            method((Class<?>)var0x, "suppressItemDrop"),
            field((Class<?>)var0x, "testHoverPos"),
            field((Class<?>)var0x, "bodyYaw"),
            field((Class<?>)var0x, "bodyPitch"),
            field((Class<?>)var0x, "bodyRoll")
         )
      );
   }

   private static Method method(Class<?> var0, String var1, Class<?>... var2) {
      for (Class var3 = var0; var3 != null && var3 != Entity.class; var3 = var3.getSuperclass()) {
         try {
            Method var4 = var3.getDeclaredMethod(var1, var2);
            var4.setAccessible(true);
            return var4;
         } catch (RuntimeException | ReflectiveOperationException var5) {
         }
      }

      return null;
   }

   private static Field field(Class<?> var0, String var1) {
      for (Class var2 = var0; var2 != null && var2 != Entity.class; var2 = var2.getSuperclass()) {
         try {
            Field var3 = var2.getDeclaredField(var1);
            var3.setAccessible(true);
            return var3;
         } catch (RuntimeException | ReflectiveOperationException var4) {
         }
      }

      return null;
   }

   private static void set(Field var0, Object var1, Object var2) {
      try {
         if (var0 != null) {
            var0.set(var1, var2);
         }
      } catch (RuntimeException | ReflectiveOperationException var4) {
      }
   }

   private static void setNumber(Field var0, Object var1, float var2) {
      try {
         if (var0 == null) {
            return;
         }

         if (var0.getType() == double.class) {
            var0.setDouble(var1, var2);
         } else if (var0.getType() == float.class) {
            var0.setFloat(var1, var2);
         }
      } catch (RuntimeException | ReflectiveOperationException var4) {
      }
   }

   private record Api(
      Method setTestHover,
      Method assignOwner,
      Method detonate1,
      Method detonate2,
      Method modelBasePitch,
      Method suppressItemDrop,
      Field testHoverPos,
      Field bodyYaw,
      Field bodyPitch,
      Field bodyRoll
   ) {
   }

   static enum Kind {
      SHAHED("shahed", "Шахед-136", "fullfud:shahed_136", 2.6, 70.0, 180, 360, false, 70.0, 51, 1.1),
      SHAHED238("shahed238", "Шахед-238", "fullfud:shahed_238", 5.5, 80.0, 90, 180, false, 170.0, 104, 1.65),
      GERAN("geran", "Герань-5", "fullfud:geran5", 5.0, 80.0, 90, 180, true, 160.0, 104, 1.55),
      FLAMINGO("flamingo", "Фламинго", "fullfud:fp5flamingo", 6.5, 90.0, 0, 0, true, 260.0, 38, 1.0);

      final String id;
      final String label;
      final String entity;
      final double speed;
      final double altitude;
      final double turnRadius;
      final double bend;
      final int orbitMin;
      final int orbitMax;
      final int dive;
      final boolean missile;

      private Kind(String var3, String var4, String var5, double var6, double var8, int var10, int var11, boolean var12, double var13, int var15, double var16) {
         this.id = var3;
         this.label = var4;
         this.entity = var5;
         this.speed = var6;
         this.altitude = var8;
         this.orbitMin = var10;
         this.orbitMax = var11;
         this.missile = var12;
         this.turnRadius = var13;
         this.dive = var15;
         this.bend = var16;
      }

      double orbit(double var1) {
         return Math.max(var1, this.turnRadius * 1.3);
      }
   }

   static final class Launch implements SirenAlarm.VirtualDrone {
      final UUID id = UUID.randomUUID();
      final FLPVDronePusk.Kind kind;
      final ServerLevel level;
      final UUID operator;
      final String operatorName;
      final FLPVTeam side;
      final Vec3 target;
      double x;
      double y;
      double z;
      double alt;
      FLPVDronePusk.Phase phase = FLPVDronePusk.Phase.CRUISE;
      double entryX;
      double entryZ;
      double orbitAngle;
      double orbitLeft;
      double orbitRadius;
      int orbitSign;
      int holdTicks;
      int diveTicks;
      int pictures;
      boolean held;
      Entity real;
      boolean done;
      float yaw;
      float pitch;
      float roll;
      double heading;
      double speed;
      double gamma;
      double turn;
      double lastDist = Double.MAX_VALUE;

      Launch(FLPVDronePusk.Kind var1, ServerLevel var2, ServerPlayer var3, Vec3 var4) {
         this.kind = var1;
         this.level = var2;
         this.operator = var3.getUUID();
         this.operatorName = var3.getGameProfile().getName();
         this.side = SirenAlarm.sideOf(var3.getUUID());
         this.target = var4;
      }

      @Override
      public ServerLevel level() {
         return this.level;
      }

      @Override
      public double x() {
         return this.x;
      }

      @Override
      public double z() {
         return this.z;
      }

      @Override
      public FLPVTeam side() {
         return this.side == FLPVTeam.NONE ? null : this.side;
      }

      @Override
      public boolean airborne() {
         return !this.done && this.real == null;
      }

      Vec3 position() {
         return new Vec3(this.x, this.y, this.z);
      }
   }

   private static enum Phase {
      CRUISE,
      ORBIT,
      HOLD,
      DIVE;
   }
}
