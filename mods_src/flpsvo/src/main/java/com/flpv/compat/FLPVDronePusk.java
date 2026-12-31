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
import net.minecraft.world.level.levelgen.Heightmap;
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
               var10.height = Math.max(0.0, Math.min(var1.altitude, var3.getMaxBuildHeight() - 8.0 - var9.y));
               var10.animation = new PuskAnimation(START_DIST, var1.speed, var10.height);
               var10.dx = Math.cos(var17);
               var10.dz = Math.sin(var17);
               var10.x = var9.x + var10.dx * START_DIST;
               var10.z = var9.z + var10.dz * START_DIST;
               var10.y = var9.y + var10.height;
               var10.clearance = new PuskClearance(var10.animation.ticks);
               scanClearance(var10);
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

   static int secondsLeft(Launch launch) {
      return launch.holdTicks > 0 ? -1 : Math.max(1, (launch.animation.ticks - launch.frame + 19) / 20);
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

   private static void step(MinecraftServer server, Launch launch) {
      if (launch.done) return;
      if (launch.real != null && launch.real.isRemoved()) {
         launch.real = null;
         finish(server, launch, launch.kind.label + " уничтожен до цели (сбит или врезался) у " + fmt(launch.position()), false);
         return;
      }

      Vec3 target = launch.target;
      ServerLevel level = launch.level;
      PuskAnimation animation = launch.animation;
      int next = launch.frame + 1;
      boolean last = next == animation.ticks;
      if (last && !ticking(level, target.x, target.y, target.z)) {
         // Don't turn back or spawn an entity to keep an unloaded chunk active.
         if (launch.holdTicks++ == 0) {
            if (launch.real != null) {
               discard(launch.real);
               launch.real = null;
            }
            FLPVDroneSight.gone(launch);
            ServerPlayer player = server.getPlayerList().getPlayer(launch.operator);
            if (player != null) player.sendSystemMessage(Component.literal(P + launch.kind.label + ": ожидание загрузки чанка до 120 с"));
         }
         if (launch.holdTicks >= HOLD_SECONDS * 20) {
            finish(server, launch, "отменён: у цели " + fmt(target) + " 120 с нет загруженных чанков", false);
         }
         return;
      }

      if (launch.frame % 20 == 0) scanClearance(launch);

      launch.frame = next;
      double remaining = animation.remaining(next);
      double height = animation.height(next, launch.height, 0.0) + launch.clearance.at(next);
      Vec3 frame = target.add(launch.dx * remaining, height, launch.dz * remaining);
      Vec3 motion = frame.subtract(launch.position());
      BlockHitResult hit = sweptBlockHit(launch, frame);
      if (hit != null) {
         Vec3 contact = hit.getLocation();
         impact(server, launch, contact, motion,
            launch.kind.label + ": столкновение с блоками у " + fmt(contact));
         return;
      }
      if (last) {
         impact(server, launch, target, motion, launch.kind.label + " поразил цель " + fmt(target));
         return;
      }

      launch.x = frame.x;
      launch.y = frame.y;
      launch.z = frame.z;
      boolean loaded = alive(level, frame.x, frame.y, frame.z);
      if (launch.real != null && !loaded) {
         discard(launch.real);
         launch.real = null;
         launch.pictures = 0;
      }
      if (launch.real == null && loaded) {
         spawnReal(server, launch, motion.x, motion.y, motion.z);
      } else if (launch.real != null) {
         fly(launch, motion.x, motion.y, motion.z);
      } else {
         attitude(launch, motion.x, motion.y, motion.z);
      }
      FLPVDroneSight.show(launch, motion.x, motion.y, motion.z);
   }

   private static void scanClearance(Launch launch) {
      // Heightmaps are read only from loaded chunks. Never generate terrain for
      // an off-screen animation. New blocks are also checked by sweptBlockHit.
      PuskAnimation preview = new PuskAnimation(START_DIST, launch.kind.speed, launch.height);
      int first = launch.frame;
      for (int tick=first+30; tick<preview.ticks; tick++) {
         double remaining = preview.remaining(tick);
         if (remaining < 20.0) continue;
         double x=launch.target.x+launch.dx*remaining;
         double z=launch.target.z+launch.dz*remaining;
         double roof=Double.NEGATIVE_INFINITY;
         for (int dx : new int[]{-2,0,2}) for (int dz : new int[]{-2,0,2}) {
            int bx=Mth.floor(x+dx), bz=Mth.floor(z+dz);
            LevelChunk chunk=launch.level.getChunkSource().getChunkNow(bx>>4,bz>>4);
            if(chunk!=null) roof=Math.max(roof,chunk.getHeight(Heightmap.Types.MOTION_BLOCKING,bx&15,bz&15)+1.0);
         }
         double base=launch.target.y+preview.height(tick,launch.height,0.0);
         double extra=Math.min(launch.level.getMaxBuildHeight()-4.0,roof+8.0)-base;
         launch.clearance.cover(tick,extra,first);
      }
   }

   private static BlockHitResult sweptBlockHit(Launch launch, Vec3 end) {
      Vec3 start=launch.position();
      BlockHitResult closest=null;
      double distance=Double.POSITIVE_INFINITY;
      // Rays include the width and height of the visible model, and cover the
      // full tick segment even when it travels more than one block per tick.
      for (double side : new double[]{-1.5,0,1.5}) for(double up : new double[]{-0.65,0,0.65}) {
         Vec3 offset=new Vec3(-launch.dz*side,up,launch.dx*side);
         BlockHitResult hit=FLPVSafeClip.clip(launch.level,
            new ClipContext(start.add(offset),end.add(offset),Block.COLLIDER,Fluid.NONE,launch.real != null ? launch.real : launch.collisionProbe));
         if(hit.getType()==Type.BLOCK) {
            double d=start.add(offset).distanceToSqr(hit.getLocation());
            if(d<distance) {distance=d;closest=hit;}
         }
      }
      return closest;
   }

   private static void impact(MinecraftServer server, Launch launch, Vec3 contact, Vec3 motion, String message) {
      launch.x=contact.x;launch.y=contact.y;launch.z=contact.z;
      if(launch.real==null) spawnReal(server,launch,motion.x,motion.y,motion.z);
      if(launch.real==null) {
         finish(server,launch,"отменён: не удалось создать "+launch.kind.entity+" у "+fmt(contact),true);
         return;
      }
      Entity entity=launch.real;
      entity.setPos(contact.x,contact.y,contact.z);
      detonate(entity,motion,contact);
      if(!FLPVDroneBlast.blasted(entity)) FLPVDroneBlast.onDroneBlast(launch.level,entity,contact);
      finish(server,launch,message+". "+FLPVDroneBlast.report(launch.level),false);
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
         var9.addTag("flpv_pusk");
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
      var0.roll = 0.0F;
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
      SHAHED("shahed", "Шахед-136", "fullfud:shahed_136", 2.6, 70.0, false),
      SHAHED238("shahed238", "Шахед-238", "fullfud:shahed_238", 5.5, 80.0, false),
      GERAN("geran", "Герань-5", "fullfud:geran5", 5.0, 80.0, true),
      FLAMINGO("flamingo", "Фламинго", "fullfud:fp5flamingo", 6.5, 90.0, true);

      final String id, label, entity;
      final double speed, altitude;
      final boolean missile;

      Kind(String id, String label, String entity, double speed, double altitude, boolean missile) {
         this.id = id;
         this.label = label;
         this.entity = entity;
         this.speed = speed;
         this.altitude = altitude;
         this.missile = missile;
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
      PuskAnimation animation;
      PuskClearance clearance;
      final Entity collisionProbe;
      double dx, dz, height, extra;
      int frame, holdTicks, pictures;
      Entity real;
      boolean done;
      float yaw;
      float pitch;
      float roll;

      Launch(FLPVDronePusk.Kind var1, ServerLevel var2, ServerPlayer var3, Vec3 var4) {
         this.kind = var1;
         this.level = var2;
         this.collisionProbe = new net.minecraft.world.entity.Marker(EntityType.MARKER, var2);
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
}
