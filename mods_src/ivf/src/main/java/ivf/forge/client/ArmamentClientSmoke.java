package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import ivf.forge.client.audio.SourceTowAudio;
import ivf.forge.client.particle.ParticleBatchAcceptance;
import ivf.forge.client.particle.SourceParticleReferenceProbe;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRecoil;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ArmamentClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.armamentSmoke")
      && !Boolean.getBoolean("ivf.ricochetVideo")
      && !Boolean.getBoolean("ivf.recoilVideo");
   private static final boolean RECOIL = Boolean.getBoolean("ivf.recoilSmoke") || Boolean.getBoolean("ivf.ballisticsSmoke");
   private static final boolean SOURCE_PARTICLES = Boolean.getBoolean("ivf.sourceParticleSmoke");
   private static final boolean SOURCE_ONLY = Boolean.getBoolean("ivf.sourceParticleOnly");
   private static final boolean BALLISTICS = Boolean.getBoolean("ivf.ballisticsSmoke");
   private static final HumveeVariant[] RECOIL_VARIANTS = new HumveeVariant[]{
      HumveeVariant.M1167_M2, HumveeVariant.M1167_DSHK, HumveeVariant.M1167_MK19, HumveeVariant.M1167_CROWS, HumveeVariant.M1036_TOW
   };
   private static final List<String> RECOIL_ROWS = new ArrayList<>(
      List.of("profile,seconds,camera_back_m,camera_angle_deg,model_travel_m,position_error_m,direction_error_deg")
   );
   private static final Map<HumveeVariant, UUID> RECOIL_FIXTURES = new EnumMap<>(HumveeVariant.class);
   private static int recoilIndex;
   private static int recoilFrames;
   private static double maximumRecoilBack;
   private static double maximumRecoilAngle;
   private static long tearBaseline;
   private static long debrisBaseline;
   private static long fastenerBaseline;
   private static long recoilShots;
   private static final Set<String> CAPTURED = new HashSet<>();
   private static List<UUID> lineup = List.of();
   private static UUID gunnerId;
   private static CompletableFuture<Void> action;
   private static int ticks;
   private static int stage;
   private static int stageTick;
   private static int ground;
   private static boolean finished;
   private static boolean standingVerified;
   private static boolean cameraVerified;
   private static boolean driverPrepared;
   private static boolean shakeDisabledVerified;
   private static boolean paintsVerified;
   private static int magazine;
   private static double initialDriveZ;
   private static double maximumLegAngle;
   private static long particleShots;
   private static long particleDust;

   private ArmamentClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.armamentSmokeReport"));
   }

   private static HumveeEntity vehicle(UUID id) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && id != null) {
         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof HumveeEntity h && h.getUUID().equals(id)) {
               return h;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static HumveeEntity gunner() {
      return vehicle(gunnerId);
   }

   private static void next(int value) {
      stage = value;
      stageTick = ticks;
   }

   private static void key(int code) {
      KeyMapping.click(Type.KEYSYM.getOrCreate(code));
   }

   private static boolean selector(Minecraft mc) {
      return mc.screen != null && mc.screen.getClass().getName().equals("ivf.forge.client.WeaponClient$Selector");
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(PerformanceMetrics.ENABLED ? 260 : 60);
               mc.options.guiScale().set(2);
               mc.options.particles().set(ParticleStatus.ALL);
               if (PerformanceMetrics.ENABLED) {
                  mc.options.enableVsync().set(false);
               }

               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF isolated armament smoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-armament-smoke-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1114L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.level != null && mc.hasSingleplayerServer()) {
               UUID player = mc.player.getUUID();
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(
                  () -> {
                     ServerLevel world = server.overworld();

                     for (int x = -2; x <= 2; x++) {
                        for (int z = -2; z <= 5; z++) {
                           world.getChunk(x, z);
                        }
                     }

                     ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 10);
                     world.setDayTime(6000L);
                     ServerPlayer p = server.getPlayerList().getPlayer(player);
                     if (p == null) {
                        throw new IllegalStateException("Missing test player");
                     } else {
                        p.teleportTo(world, 0.0, ground + 10, -14.0, 0.0F, 21.0F);
                        p.getAbilities().flying = true;
                        p.onUpdateAbilities();
                        ArrayList<UUID> ids = new ArrayList<>();

                        for (HumveeVariant variant : HumveeVariant.values()) {
                           if (!variant.custom()) {
                              int i = ids.size();
                              double x = (i % 6 - 2.5) * 5.5;
                              double z = 10 + i / 6 * 10;
                              HumveeEntity h = HumveeEntity.spawn(
                                 world, x, ground + 0.35, z, 0.0F, variant, variant.paints().get(i % variant.paints().size()).slot()
                              );
                              if (h == null) {
                                 throw new IllegalStateException("Cannot spawn " + variant);
                              }

                              ids.add(h.getUUID());
                              if (variant == HumveeVariant.M1114_M2) {
                                 gunnerId = h.getUUID();
                              }
                           }
                        }

                        lineup = List.copyOf(ids);

                        for (int xx = -15; xx <= -1; xx++) {
                           for (int y = ground; y <= ground + 7; y++) {
                              world.setBlockAndUpdate(new BlockPos(xx, y, 43), Blocks.STONE.defaultBlockState());
                           }
                        }
                     }
                  },
                  server
               );
               next(2);
            } else if (stage == 2
               && action.isDone()
               && lineup.size() == 12
               && lineup.stream().allMatch(id -> vehicle(id) != null && vehicle(id).poseBuffer.ready())
               && ticks - stageTick > 100
               && CAPTURED.contains("variant-lineup")) {
               verifyCatalog();
               UUID player = mc.player.getUUID();
               IntegratedServer server = mc.getSingleplayerServer();
               if (PerformanceMetrics.ENABLED) {
                  ParticleBatchAcceptance.verify();
                  VehicleBatchAcceptance.verify(lineup.stream().map(ArmamentClientSmoke::vehicle).toList());
               }

               GunnerControlAcceptance.verifyHands(mc, false);
               if (SOURCE_ONLY) {
                  next(21);
                  return;
               }

               action = CompletableFuture.runAsync(() -> {
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  HumveeEntity h = (HumveeEntity)server.overworld().getEntity(gunnerId);
                  if (!h.mount(p, h.variant().gunnerSeat())) {
                     throw new IllegalStateException("Cannot mount real gunner seat");
                  } else {
                     p.setYRot(h.getYRot());
                     p.setXRot(0.0F);
                  }
               }, server);
               next(3);
            } else if (stage == 3 && action.isDone() && gunner() != null && mc.player.getVehicle() == gunner() && gunner().isGunner(mc.player)) {
               if (!GunnerControlAcceptance.tick(mc, gunner())) {
                  return;
               }

               mc.setScreen(null);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.player.setXRot(0.0F);
               next(4);
            } else if (stage == 4 && ticks - stageTick > 20 && cameraVerified && CAPTURED.contains("gunner-camera")) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               next(5);
            } else if (stage == 5 && ticks - stageTick > 25 && standingVerified && CAPTURED.contains("gunner-standing")) {
               key(90);
               next(6);
            } else if (stage == 6 && selector(mc) && CAPTURED.contains("weapon-selector") && ticks - stageTick > 8) {
               mc.screen.keyPressed(49, 0, 0);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               magazine = gunner().weaponSnapshot().ammo();
               particleShots = VehicleParticleClient.diagnostics().shots();
               mc.options.keyAttack.setDown(true);
               next(7);
            } else if (stage == 7 && ticks - stageTick > 45) {
               mc.options.keyAttack.setDown(false);
               HumveeEntity h = gunner();
               VehicleParticleClient.Diagnostics particles = VehicleParticleClient.diagnostics();
               if (h.weaponSnapshot().ammo() >= magazine
                  || h.weaponSnapshot().shots() == 0L
                  || particles.shots() <= particleShots
                  || particles.impacts() == 0L
                  || particles.emitted().get("flash") == 0L
                  || particles.emitted().get("muzzle") < particles.shots() * 9L
                  || particles.emitted().get("casing") != 0L
                  || particles.emitted().get("tracer") != 0L) {
                  throw new IllegalStateException("Server firing, ammunition or client effects failed: " + h.weaponSnapshot() + " " + particles);
               }

               key(90);
               next(8);
            } else if (stage == 8 && selector(mc) && ticks - stageTick > 8) {
               mc.screen.keyPressed(50, 0, 0);
               next(9);
            } else if (stage == 9 && mc.screen == null && gunner().weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE && ticks - stageTick > 10) {
               mc.options.keyAttack.setDown(true);
               next(10);
            } else if (stage == 10 && ticks - stageTick > 8) {
               mc.options.keyAttack.setDown(false);
               next(11);
            } else if (stage == 11 && ticks - stageTick > 80 && VehicleParticleClient.diagnostics().smoke() > 0L) {
               if (!CAPTURED.contains("smoke-bank")) {
                  return;
               }

               UUID player = mc.player.getUUID();
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(() -> {
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  HumveeEntity h = (HumveeEntity)server.overworld().getEntity(gunnerId);
                  p.stopRiding();
                  if (!h.mount(p, 0)) {
                     throw new IllegalStateException("Cannot transfer operator to driver");
                  } else {
                     for (int x = -15; x <= -1; x++) {
                        for (int y = ground; y <= ground + 7; y++) {
                           server.overworld().setBlockAndUpdate(new BlockPos(x, y, 43), Blocks.AIR.defaultBlockState());
                        }
                     }

                     for (int x = -15; x <= -1; x++) {
                        for (int z = 18; z <= 75; z++) {
                           server.overworld().setBlockAndUpdate(new BlockPos(x, ground - 1, z), Blocks.DIRT.defaultBlockState());
                        }
                     }
                  }
               }, server);
               next(12);
            } else if (stage == 12 && action.isDone() && mc.player.getVehicle() == gunner() && gunner().seat(mc.player) == 0 && ticks - stageTick > 20) {
               if (!driverPrepared) {
                  driverPrepared = true;
                  initialDriveZ = gunner().getZ();
                  particleDust = VehicleParticleClient.diagnostics().emitted().get("dust");
                  if (gunner().telemetry.parking()) {
                     key(32);
                  }

                  mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                  mc.options.keyUp.setDown(true);
                  next(13);
               }
            } else {
               label367:
               if (stage == 13 && ticks - stageTick > 120) {
                  mc.options.keyUp.setDown(false);
                  HumveeEntity h = gunner();
                  VehicleParticleClient.Diagnostics particles = VehicleParticleClient.diagnostics();
                  if (!(h.getZ() - initialDriveZ < 2.0)
                     && !(Math.abs(h.telemetry.speed()) < 2.0F)
                     && particles.emitted().get("dust") > particleDust
                     && particles.emitted().get("exhaust") + particles.emitted().get("start") != 0L) {
                     if (CAPTURED.contains("driving-dust") && CAPTURED.contains("weapon-hud")) {
                        if (RECOIL) {
                           next(14);
                        } else {
                           next(21);
                        }
                        break label367;
                     }

                     throw new IllegalStateException("Missing rendered evidence");
                  }

                  throw new IllegalStateException("Actual dirt drive/exhaust/dust failed: displacement=" + (h.getZ() - initialDriveZ) + " " + particles);
               } else if (stage == 14) {
                  HumveeVariant variant = RECOIL_VARIANTS[recoilIndex];
                  UUID player = mc.player.getUUID();
                  IntegratedServer server = mc.getSingleplayerServer();
                  action = CompletableFuture.runAsync(() -> {
                     ServerLevel world = server.overworld();

                     for (int x = -1; x <= 4; x++) {
                        for (int z = 11; z <= 16; z++) {
                           world.getChunk(x, z);
                        }
                     }

                     for (int x = -5; x <= 40; x++) {
                        for (int y = ground; y <= ground + 7; y++) {
                           world.setBlockAndUpdate(new BlockPos(x, y, 240), Blocks.STONE.defaultBlockState());
                        }
                     }

                     HumveeEntity h = HumveeEntity.spawn(world, recoilIndex * 8, ground + 0.35, 200.0, 0.0F, variant, HumveeLivery.GREEN);
                     if (h == null) {
                        throw new IllegalStateException("Cannot spawn isolated recoil fixture " + variant);
                     } else {
                        gunnerId = h.getUUID();
                        RECOIL_FIXTURES.put(variant, gunnerId);
                        ServerPlayer p = server.getPlayerList().getPlayer(player);
                        p.stopRiding();
                        if (!h.mount(p, h.variant().gunnerSeat())) {
                           throw new IllegalStateException("Cannot mount recoil test " + variant);
                        } else {
                           p.setYRot(h.getYRot());
                           p.setXRot(0.0F);
                        }
                     }
                  }, server);
                  next(15);
               } else if (stage == 15 && action.isDone() && mc.player.getVehicle() == gunner() && gunner().isGunner(mc.player) && ticks - stageTick > 40) {
                  mc.setScreen(null);
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  mc.player.setXRot(0.0F);
                  GunnerControlAcceptance.verifyLimits(mc, gunner());
                  maximumRecoilAngle = 0.0;
                  maximumRecoilBack = 0.0;
                  recoilFrames = 0;
                  recoilShots = WeaponRecoilClient.confirmedShots();
                  mc.options.keyAttack.setDown(true);
                  next(16);
               } else if (stage == 16 && ticks - stageTick > 25) {
                  mc.options.keyAttack.setDown(false);
                  if (recoilFrames < 5 || maximumRecoilBack < 0.001 || maximumRecoilAngle < 0.025 || WeaponRecoilClient.confirmedShots() <= recoilShots) {
                     throw new IllegalStateException(
                        "No actual camera recoil for "
                           + RECOIL_VARIANTS[recoilIndex]
                           + ": frames="
                           + recoilFrames
                           + " back="
                           + maximumRecoilBack
                           + " angle="
                           + maximumRecoilAngle
                     );
                  }

                  next(17);
               } else if (stage == 17 && ticks - stageTick > 30) {
                  HumveeRecoil.Pose recoil = WeaponRecoilClient.sample(gunner());
                  if (Math.abs(recoil.pitch()) > 1.0E-6 || Math.abs(recoil.back()) > 1.0E-6 || Math.abs(gunner().weaponSnapshot().elevation()) > 0.001) {
                     throw new IllegalStateException("Recoil did not settle or changed server aim: " + recoil + " " + gunner().weaponSnapshot());
                  }

                  if (++recoilIndex < RECOIL_VARIANTS.length) {
                     next(14);
                  } else {
                     next(18);
                  }
               } else if (stage == 18) {
                  IntegratedServer server = mc.getSingleplayerServer();
                  UUID remoteId = RECOIL_FIXTURES.get(HumveeVariant.M1167_M2);
                  if (vehicle(remoteId) == null) {
                     throw new IllegalStateException("Isolation fixture is not tracked by this client");
                  }

                  recoilShots = WeaponRecoilClient.confirmedShots();
                  action = CompletableFuture.runAsync(
                     () -> {
                        HumveeEntity h = (HumveeEntity)server.overworld().getEntity(remoteId);
                        BodyState rootx = VehicleWorld.get(h.level()).root(h);
                        MountedWeapons.effects
                           .accept(
                              h,
                              new MountedWeapons.Effect(
                                 h.getUUID(), HumveeWeaponSystem.Weapon.M2.ordinal(), rootx.position(), Vec3.Z, Vec3.ZERO, null, false, false
                              )
                           );
                     },
                     server
                  );
                  next(19);
               } else if (stage == 19 && action.isDone() && ticks - stageTick > 8) {
                  if (WeaponRecoilClient.confirmedShots() <= recoilShots) {
                     throw new IllegalStateException("Tracked nearby vehicle shot packet was not received");
                  }

                  if (!WeaponRecoilClient.camera(gunner(), false).equals(HumveeRecoil.Pose.ZERO)) {
                     throw new IllegalStateException("Nearby vehicle recoil reached the wrong camera");
                  }

                  IvfClientConfig.WEAPON_SHAKE.set(0.0);
                  IntegratedServer server = mc.getSingleplayerServer();
                  action = CompletableFuture.runAsync(
                     () -> {
                        HumveeEntity h = (HumveeEntity)server.overworld().getEntity(gunnerId);
                        BodyState rootx = VehicleWorld.get(h.level()).root(h);
                        MountedWeapons.effects
                           .accept(
                              h,
                              new MountedWeapons.Effect(
                                 h.getUUID(), HumveeWeaponSystem.Weapon.TOW.ordinal(), rootx.position(), Vec3.Z, Vec3.ZERO, null, false, true
                              )
                           );
                     },
                     server
                  );
                  next(20);
               } else if (stage == 20 && action.isDone() && ticks - stageTick > 8) {
                  IvfClientConfig.WEAPON_SHAKE.set(1.0);
                  if (!shakeDisabledVerified) {
                     throw new IllegalStateException("Disabled recoil did not render");
                  }

                  next(21);
               } else if (stage == 21 && ticks - stageTick > 30) {
                  if (Boolean.getBoolean("ivf.liveryVisualSmoke") && !paintsVerified) {
                     HumveePaintAcceptance.start(ground);
                     next(31);
                  } else if (!SOURCE_PARTICLES) {
                     finishPass(mc);
                  } else {
                     UUID player = mc.player.getUUID();
                     IntegratedServer server = mc.getSingleplayerServer();
                     action = CompletableFuture.runAsync(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayer(player);
                        p.stopRiding();
                        p.teleportTo(server.overworld(), 0.0, ground + 9, 140.0, 0.0F, 20.0F);
                        p.getAbilities().flying = true;
                        p.onUpdateAbilities();

                        for (int x = -14; x <= 14; x++) {
                           for (int z = 150; z <= 180; z++) {
                              server.overworld().setBlockAndUpdate(new BlockPos(x, ground - 1, z), Blocks.DIRT.defaultBlockState());
                           }
                        }
                     }, server);
                     next(22);
                  }
               } else if (stage == 22 && action.isDone() && ticks - stageTick > 30) {
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  SourceParticleReferenceProbe.start(ground);
                  next(23);
               } else if (stage == 23 && SourceParticleReferenceProbe.tick()) {
                  if (!Boolean.getBoolean("ivf.towVisualSmoke") && !Boolean.getBoolean("ivf.smokeVisualSmoke")) {
                     finishPass(mc);
                  } else {
                     IntegratedServer server = mc.getSingleplayerServer();
                     UUID player = mc.player.getUUID();
                     action = CompletableFuture.runAsync(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayer(player);
                        p.stopRiding();
                        p.teleportTo(server.overworld(), 0.0, ground + 3, 194.0, 0.0F, 0.0F);
                        p.getAbilities().flying = true;
                        p.onUpdateAbilities();
                        server.overworld().setDayTime(6000L);

                        for (int x = -2; x <= 2; x++) {
                           for (int z = 190; z <= 215; z++) {
                              server.overworld().getChunk(x, z >> 4);
                           }
                        }
                     }, server);
                     next(29);
                  }
               } else if (stage == 29 && action.isDone() && ticks - stageTick > 30) {
                  action.join();
                  if (Boolean.getBoolean("ivf.smokeVisualSmoke")) {
                     SmokeVisualAcceptance.start();
                     next(32);
                  } else {
                     TowVisualAcceptance.start();
                     next(30);
                  }
               } else if (stage == 30 && TowVisualAcceptance.tick()) {
                  finishPass(mc);
               } else if (stage == 31 && HumveePaintAcceptance.tick()) {
                  paintsVerified = true;
                  next(21);
               } else if (stage == 32 && SmokeVisualAcceptance.tick()) {
                  if (Boolean.getBoolean("ivf.towVisualSmoke")) {
                     TowVisualAcceptance.start();
                     next(30);
                  } else {
                     finishPass(mc);
                  }
               }
            }

            if (stage == 24 && mc.player.getVehicle() != null) {
               if ((ticks - stageTick) % 20 == 0) {
                  IntegratedServer server = mc.getSingleplayerServer();
                  UUID player = mc.player.getUUID();
                  server.execute(() -> server.getPlayerList().getPlayer(player).stopRiding());
               }
            } else if (stage == 24) {
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               gunnerId = lineup.get(HumveeVariant.M1167_M2.ordinal());
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  p.stopRiding();
                  HumveeEntity h = (HumveeEntity)server.overworld().getEntity(gunnerId);
                  p.teleportTo(server.overworld(), h.getX() - 4.0, ground + 2.5, h.getZ() + 5.0, -141.3F, 25.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
               }, server);
               next(25);
            } else if (stage == 25 && action.isDone() && ticks - stageTick > 25 && CAPTURED.contains("damage-before")) {
               Map<String, Long> counts = VehicleParticleClient.diagnostics().emitted();
               tearBaseline = counts.get("detachment");
               debrisBaseline = counts.get("debris");
               fastenerBaseline = counts.get("fastener");
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(
                  () -> {
                     HumveeEntity h = (HumveeEntity)server.overworld().getEntity(gunnerId);
                     DamageSource source = server.overworld().damageSources().generic();
                     PhysicsWorld world = VehicleWorld.get(h.level()).physics();
                     BodyState rootx = world.state(h.rig().car().chassis());
                     Vec3 direction = rootx.rotation().rotate(new Vec3(-1.0, 0.4, 0.35));

                     for (HumveeDamage.Part part : List.of(HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.HATCH2, HumveeDamage.Part.TURRET)) {
                        Vec3 point = part.wheel()
                           ? world.state(h.rig().car().wheels().stream().filter(w -> w.definition().id().equals(part.id)).findFirst().orElseThrow().body())
                              .centerOfMass()
                           : (
                              part.panel()
                                 ? world.state(h.rig().doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElseThrow().body())
                                    .position()
                                 : rootx.worldPoint(h.variant().weaponMount())
                           );
                        h.damagePart(part, 10000.0, source, new BallisticDamage.Separation(point, direction, direction.normalized(), 5000.0));
                     }

                     StringBuilder velocities = new StringBuilder("part,speed_m_s,spin_rad_s\n");

                     for (BodyHandle bodyx : h.rig().debrisBodies()) {
                        BodyState state = world.state(bodyx);
                        if (state.linearVelocity().length() < 3.0 || state.linearVelocity().length() > 15.0) {
                           throw new IllegalStateException("Missing bounded separation kick: " + bodyx);
                        }

                        velocities.append(bodyx.id())
                           .append(',')
                           .append(state.linearVelocity().length())
                           .append(',')
                           .append(state.angularVelocity().length())
                           .append('\n');
                     }

                     try {
                        Files.writeString(output().resolve("debris-velocities.csv"), velocities);
                     } catch (IOException var10x) {
                        throw new UncheckedIOException(var10x);
                     }

                     if (h.hullHealth() != 400.0F || h.mainWeaponOperational()) {
                        throw new IllegalStateException("Local failure changed hull reserve or left gun operational");
                     }
                  },
                  server
               );
               next(26);
            } else {
               label461:
               if (stage == 26 && action.isDone() && ticks - stageTick > 40 && CAPTURED.contains("damage-after")) {
                  action.join();
                  HumveeEntity h = gunner();
                  if (h.rig().debrisBodies().size() == 4 && !h.mainWeaponOperational() && h.hullHealth() == 400.0F) {
                     Map<String, Long> particles = VehicleParticleClient.diagnostics().emitted();
                     if (particles.get("detachment") - tearBaseline == 4L
                        && particles.get("debris") - debrisBaseline >= 60L
                        && particles.get("fastener") - fastenerBaseline == 5L
                        && CAPTURED.contains("damage-tear")) {
                        RenderAssembly.Frame frame = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime());
                        BodyState root = frame.snapshot().bodies().get(h.rig().car().chassis().id());
                        WheeledVehicle.Wheel wheel = h.rig()
                           .car()
                           .wheels()
                           .stream()
                           .filter(w -> w.definition().id().equals("left-front"))
                           .findFirst()
                           .orElseThrow();
                        if (frame.snapshot().bodies().get(wheel.body().id()).position().subtract(root.worldPoint(wheel.definition().hub())).length() < 0.5) {
                           throw new IllegalStateException("Loose wheel still follows its suspension");
                        }

                        for (HumveeDamage.Part part : List.of(HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET)) {
                           BodyHandle body = h.rig().detachedWeapon(part);
                           if (HumveeClient.assembly(h).bindings().stream().noneMatch(b -> b.body().equals(body))) {
                              throw new IllegalStateException("Detached weapon mesh not rendered");
                           }
                        }

                        Files.writeString(
                           output().resolve("damage-client.txt"),
                           "PASS: four native loose parts; directional energy/mass separation kick; one burst per part; QMP sparks and IV fragments/smoke, OCP wheel fasteners; original meshes bound to authoritative bodies; hull=400; mounted firing disabled; damage packet topology accepted.\n"
                              + particles
                              + "\n"
                        );
                        IntegratedServer server = mc.getSingleplayerServer();
                        UUID player = mc.player.getUUID();
                        action = CompletableFuture.runAsync(() -> {
                           ServerPlayer p = server.getPlayerList().getPlayer(player);
                           p.teleportTo(server.overworld(), 0.0, ground + 3, 185.0, 0.0F, 7.0F);
                           p.getAbilities().flying = true;
                           p.onUpdateAbilities();
                           server.overworld().setDayTime(18000L);
                        }, server);
                        next(27);
                        break label461;
                     }

                     throw new IllegalStateException("Missing source detachment burst: " + particles);
                  }

                  throw new IllegalStateException("Client damage topology differs from server");
               } else if (stage == 27 && action.isDone() && ticks - stageTick > 30) {
                  ProjectileReferenceProbe.start(ground);
                  next(28);
               } else if (stage == 28 && ProjectileReferenceProbe.tick()) {
                  finishPass(mc);
               }
            }

            if (ticks > 4200 || stage > 1 && ticks - stageTick > (stage == 31 ? 1600 : (stage != 30 && stage != 32 ? 400 : 1000))) {
               throw new IllegalStateException("Armament smoke timeout at stage " + stage + " " + VehicleParticleClient.diagnostics());
            }
         } catch (Exception var10) {
            finish("FAIL: " + var10 + " stage=" + stage, mc);
         }
      }
   }

   private static void finishPass(Minecraft mc) {
      if (BALLISTICS && stage < 24) {
         next(24);
      } else if (SOURCE_ONLY) {
         finish("PASS: isolated original-particle renderer fixtures. " + VehicleParticleClient.diagnostics(), mc);
      } else {
         finish(
            "PASS: real Forge client, 12 variants / 6 original liveries, physical gunner mount and camera, standing-player mixin, lower-right HUD, Z selector keyboard choice, authoritative M2 ammo/firing/impact packets, original QMP/OCP/IV muzzle effects, smoke bank and driving dirt/exhaust. "
               + (RECOIL ? "Confirmed M2/DSHK/Mk19/CROWS/TOW camera and model recoil, settled server aim, nearby-vehicle isolation. " : "")
               + (SOURCE_PARTICLES ? "Original material/skid/water/blast/3D-particle fixtures rendered. " : "")
               + (paintsVerified ? "12 variants x 6 paints with muzzle alignment (humvee-paints-effects.txt). " : "")
               + "maximumLegAngle="
               + maximumLegAngle
               + " "
               + VehicleParticleClient.diagnostics(),
            mc
         );
      }
   }

   private static void verifyCatalog() throws IOException {
      Minecraft mc = Minecraft.getInstance();
      HashSet<HumveeVariant> variants = new HashSet<>();
      HashSet<HumveeLivery> paints = new HashSet<>();
      ArrayList<String> rows = new ArrayList<>(List.of("variant,livery,body_texture,bindings,x,y,z"));

      for (UUID id : lineup) {
         HumveeEntity h = vehicle(id);
         List<RenderAssembly.Binding> bindings = HumveeClient.assembly(h).bindings();
         variants.add(h.variant());
         paints.add(h.livery());
         if (bindings.stream().filter(b -> b.model().meshes().get(b.mesh()).name().equals("tire")).count() != 4L) {
            throw new IllegalStateException("Four tyres absent for " + h.variant());
         }

         RenderAssembly.Binding body = bindings.stream().filter(b -> b.model().meshes().get(b.mesh()).name().equals("body")).findFirst().orElseThrow();
         if (!body.material().texture().equals(h.variant().texture(h.livery()))) {
            throw new IllegalStateException("Paint/material mismatch " + h.variant());
         }

         if (h.variant().armed()) {
            ObjModel weapon = ForgeModelResources.get().model("ivf:objmodels/qmp/weapons/" + h.variant().armamentModel() + ".obj");
            if (bindings.stream().noneMatch(b -> b.model() == weapon)) {
               throw new IllegalStateException("Weapon model absent " + h.variant());
            }
         }

         rows.add(
            String.format(
               Locale.ROOT,
               "%s,%s,%s,%d,%.3f,%.3f,%.3f",
               h.variant().id(),
               h.livery().id(),
               body.material().texture(),
               bindings.size(),
               h.getX(),
               h.getY(),
               h.getZ()
            )
         );
      }

      if (variants.size() == 12 && paints.size() == 7 && ForgeModelResources.get().uploads() != 0L) {
         for (VehiclePaints.Paint livery : VehiclePaints.of("humvee")) {
            try (InputStream resource = mc.getResourceManager().getResourceOrThrow(new ResourceLocation(livery.texture())).open()) {
               if (resource.read() < 0) {
                  throw new IllegalStateException("Empty livery PNG " + livery.id());
               }
            }
         }

         Files.createDirectories(output());
         Files.write(output().resolve("variant-catalog.csv"), rows);
      } else {
         throw new IllegalStateException("Incomplete live variant/livery render catalog");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void playerRendered(Post event) {
      if (ENABLED && !finished && stage == 5 && event.getEntity() == Minecraft.getInstance().player && gunner() != null) {
         try {
            PlayerModel<AbstractClientPlayer> model = (PlayerModel<AbstractClientPlayer>)event.getRenderer().getModel();
            if (model.riding) {
               throw new IllegalStateException("GunnerPoseMixin did not suppress vanilla sitting");
            }

            double angle = Math.max(Math.abs(model.leftLeg.xRot), Math.abs(model.rightLeg.xRot));
            maximumLegAngle = Math.max(maximumLegAngle, angle);
            if (angle > 0.8) {
               throw new IllegalStateException("Standing gunner retained seated leg pose: " + angle);
            }

            standingVerified = true;
         } catch (Exception var4) {
            finish("FAIL: " + var4, Minecraft.getInstance());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void rendered(net.minecraftforge.client.event.RenderGuiEvent.Post event) {
      if (ENABLED && !finished) {
         PerformanceMetrics.frame(stage);
      }

      if (ENABLED && !finished) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (stage == 23) {
               event.getGuiGraphics().flush();
               SourceParticleReferenceProbe.render();
            }

            if (stage == 28) {
               event.getGuiGraphics().flush();
               ProjectileReferenceProbe.render(event.getGuiGraphics());
            }

            if (stage == 30) {
               event.getGuiGraphics().flush();
               TowVisualAcceptance.render();
            }

            if (stage == 31) {
               event.getGuiGraphics().flush();
               HumveePaintAcceptance.render();
            }

            if (stage == 32) {
               event.getGuiGraphics().flush();
               SmokeVisualAcceptance.render();
            }

            if (BALLISTICS && stage == 25 && ticks - stageTick > 20) {
               capture("damage-before", event.getGuiGraphics(), false);
            }

            if (BALLISTICS && stage == 26 && ticks - stageTick > 2 && VehicleParticleClient.diagnostics().emitted().get("detachment") - tearBaseline == 4L) {
               capture("damage-tear", event.getGuiGraphics(), false);
            }

            if (BALLISTICS && stage == 26 && ticks - stageTick > 35 && gunner().rig().debrisBodies().size() == 4) {
               capture("damage-after", event.getGuiGraphics(), false);
            }

            if (stage == 2 && lineup.size() == 12 && ticks - stageTick > 90) {
               capture("variant-lineup", event.getGuiGraphics(), false);
            }

            if (stage == 4 && ticks - stageTick > 15 && gunner() != null && gunner().poseBuffer.ready()) {
               HumveeEntity h = gunner();
               BodyState root = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime()).snapshot().bodies().get(h.rig().car().chassis().id());
               GunLaying.Lay look = lookAngles(h, root, event.getPartialTick());
               Vec3 anchor = root.worldPoint(h.weaponSystem().sightPosition(h.variant().weaponMount(), (float)look.yaw, (float)look.elevation));
               net.minecraft.world.phys.Vec3 actual = mc.gameRenderer.getMainCamera().getPosition();
               if (anchor.subtract(new Vec3(actual.x, actual.y, actual.z)).length() > 0.005) {
                  throw new IllegalStateException("Gunner camera is outside the physical seat frame");
               }

               cameraVerified = true;
               capture("gunner-camera", event.getGuiGraphics(), true);
            }

            if (stage == 5 && standingVerified && ticks - stageTick > 15) {
               capture("gunner-standing", event.getGuiGraphics(), true);
            }

            if (stage == 7 && ticks - stageTick > 20) {
               capture("weapon-hud", event.getGuiGraphics(), true);
            }

            if (RECOIL && stage == 16) {
               HumveeEntity h = gunner();
               Camera camera = mc.gameRenderer.getMainCamera();
               BodyState root = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime()).snapshot().bodies().get(h.rig().car().chassis().id());
               HumveeTurretAim.Angles weapon = WeaponAimClient.sample(h);
               HumveeRecoil.Pose recoil = WeaponRecoilClient.camera(h, false);
               Quat view = root.rotation().multiply(HumveeWeaponSystem.aimRotation(weapon.yaw(), weapon.elevation()));
               GunLaying.Lay lookAngles = lookAngles(h, root, event.getPartialTick());
               Quat lookView = VehicleAim.view(
                  VehicleAim.lookYaw(mc.player, event.getPartialTick()), VehicleAim.lookPitch(mc.player, event.getPartialTick())
               );
               Vec3 anchor = root.worldPoint(h.weaponSystem().sightPosition(h.variant().weaponMount(), (float)lookAngles.yaw, (float)lookAngles.elevation));
               Vec3 actual = new Vec3(camera.getPosition().x, camera.getPosition().y, camera.getPosition().z);
               Vector3f look = camera.getLookVector();
               Vec3 actualDirection = new Vec3(look.x(), look.y(), look.z());
               Vec3 expected = anchor.add(view.rotate(recoil.translation()));
               double positionError = actual.subtract(expected).length();
               double directionError = angle(actualDirection, view.multiply(recoil.rotation()).multiply(view.conjugate()).multiply(lookView).rotate(Vec3.Z));
               double back = actual.subtract(anchor).length();
               double degrees = angle(actualDirection, lookView.rotate(Vec3.Z));
               if (positionError > 0.005 || directionError > 0.02) {
                  throw new IllegalStateException("Actual recoil camera differs from sampled mount: " + positionError + " m, " + directionError + " deg");
               }

               maximumRecoilBack = Math.max(maximumRecoilBack, back);
               maximumRecoilAngle = Math.max(maximumRecoilAngle, degrees);
               recoilFrames++;
               String weaponName = h.variant().defaultWeapon();

               String mesh = switch (weaponName) {
                  case "m2" -> "m2";
                  case "dshk" -> "dshk_k";
                  case "mk19" -> "mk19";
                  case "crows" -> "m2turr";
                  case "tow" -> "tubus";
                  default -> throw new IllegalStateException("Recoil mesh");
               };
               RenderAssembly.Binding binding = HumveeClient.assembly(h)
                  .bindings()
                  .stream()
                  .filter(b -> b.animation() != null && b.model().meshes().get(b.mesh()).name().equals(mesh))
                  .findFirst()
                  .orElseThrow();
               RenderAssembly.Frame frame = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime());
               RenderAssembly.LocalPose pose = binding.animation().sample(frame);
               Vec3 pivot = h.weaponSystem().spec(h.weaponSystem().installed()).pivot();
               Vec3 rest = h.variant().weaponMount().add(Quat.axisAngle(Vec3.Y, Math.toRadians(weapon.yaw())).rotate(pivot));
               double modelTravel = pose.offset().add(pose.rotation().rotate(pivot)).subtract(rest).dot(pose.rotation().rotate(Vec3.Z).multiply(-1.0));
               if (Math.abs(modelTravel - recoil.gunTravel()) > 1.0E-5) {
                  throw new IllegalStateException("Visible gun did not recoil with shot packets");
               }

               Quat expectedGun = HumveeWeaponSystem.aimRotation(weapon.yaw(), weapon.elevation())
                  .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(-recoil.gunPitch())));
               if (angle(pose.rotation().rotate(Vec3.Z), expectedGun.rotate(Vec3.Z)) > 1.0E-4) {
                  throw new IllegalStateException("Weapon rotation inherits the head response instead of the mechanical impulse");
               }

               RECOIL_ROWS.add(
                  String.format(
                     Locale.ROOT,
                     "%s,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f",
                     h.variant().defaultWeapon(),
                     WeaponRecoilClient.time(),
                     back,
                     degrees,
                     modelTravel,
                     positionError,
                     directionError
                  )
               );
               if (back > 0.002) {
                  capture("recoil-" + h.variant().defaultWeapon(), event.getGuiGraphics(), true);
               }
            }

            if (RECOIL && stage == 20 && Math.abs(WeaponRecoilClient.sample(gunner()).back()) > 0.001) {
               HumveeEntity hx = gunner();
               BodyState rootx = VehicleWorld.get(mc.level).rendered(hx, mc.getFrameTime()).snapshot().bodies().get(hx.rig().car().chassis().id());
               GunLaying.Lay lookx = lookAngles(hx, rootx, event.getPartialTick());
               Vec3 anchorx = rootx.worldPoint(hx.weaponSystem().sightPosition(hx.variant().weaponMount(), (float)lookx.yaw, (float)lookx.elevation));
               net.minecraft.world.phys.Vec3 actualx = mc.gameRenderer.getMainCamera().getPosition();
               if (anchorx.subtract(new Vec3(actualx.x, actualx.y, actualx.z)).length() > 0.005) {
                  throw new IllegalStateException("weaponShake=0 still moves the actual camera");
               }

               shakeDisabledVerified = true;
            }

            if (stage == 11 && ticks - stageTick > 60 && VehicleParticleClient.diagnostics().smoke() > 0L) {
               capture("smoke-bank", event.getGuiGraphics(), true);
            }

            if (stage == 13 && ticks - stageTick > 95) {
               capture("driving-dust", event.getGuiGraphics(), false);
            }
         } catch (Exception var32) {
            finish("FAIL: " + var32 + " stage=" + stage, mc);
         }
      }
   }

   private static GunLaying.Lay lookAngles(HumveeEntity h, BodyState root, float partial) {
      Minecraft mc = Minecraft.getInstance();
      HumveeWeaponSystem.Spec spec = h.weaponSystem().spec(h.weaponSystem().installed());
      GunLaying.Lay lay = VehicleAim.local(
         root.rotation(), VehicleAim.lookYaw(mc.player, partial), VehicleAim.lookPitch(mc.player, partial), new GunLaying.Lay()
      );
      return lay.set(lay.yaw, Math.max((double)spec.minElevation(), Math.min((double)spec.maxElevation(), lay.elevation)));
   }

   private static double angle(Vec3 a, Vec3 b) {
      return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, a.normalized().dot(b.normalized())))));
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void screenRendered(net.minecraftforge.client.event.ScreenEvent.Render.Post event) {
      if (ENABLED && !finished && stage == 6 && selector(Minecraft.getInstance())) {
         try {
            capture("weapon-selector", event.getGuiGraphics(), true);
         } catch (Exception var2) {
            finish("FAIL: " + var2, Minecraft.getInstance());
         }
      }
   }

   private static void capture(String name, GuiGraphics graphics, boolean requireTray) throws IOException {
      if (!CAPTURED.contains(name)) {
         graphics.flush();
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

         try {
            if (requireTray) {
               Window window = Minecraft.getInstance().getWindow();
               int guiWidth = window.getGuiScaledWidth();
               int guiHeight = window.getGuiScaledHeight();
               int cells = WeaponClient.listedChoices(gunner());
               int outline = guiWidth - 150 - 6 - 1;
               int upper = guiHeight - 6 - 30 - (cells - 1) * 34 - 1;
               int lower = guiHeight - 6 + 1;
               int left = outline * image.getWidth() / guiWidth;
               int right = Math.max(left + 1, (outline + 1) * image.getWidth() / guiWidth);
               int top = upper * image.getHeight() / guiHeight;
               int bottom = lower * image.getHeight() / guiHeight;
               int white = 0;

               for (int y = top; y < bottom; y++) {
                  for (int x = left; x < right; x++) {
                     int pixel = image.getPixelRGBA(x, y);
                     int red = pixel & 0xFF;
                     int green = pixel >> 8 & 0xFF;
                     int blue = pixel >> 16 & 0xFF;
                     if (red > 235 && green > 235 && blue > 235) {
                        white++;
                     }
                  }
               }

               if (cells == 0 || white < 20) {
                  throw new IllegalStateException(
                     "Weapon cells did not render their outline: "
                        + name
                        + " white="
                        + white
                        + " cells="
                        + cells
                        + " operating="
                        + WeaponClient.operating(gunner())
                        + " seat="
                        + gunner().seat(Minecraft.getInstance().player)
                        + " screen="
                        + Minecraft.getInstance().screen
                  );
               }
            }

            image.writeToFile(output().resolve(name + ".png"));
         } catch (Throwable var23) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var22) {
                  var23.addSuppressed(var22);
               }
            }

            throw var23;
         }

         if (image != null) {
            image.close();
         }

         CAPTURED.add(name);
      }
   }

   private static void finish(String result, Minecraft mc) {
      finished = true;
      mc.options.keyUp.setDown(false);
      mc.options.keyAttack.setDown(false);

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         PerformanceMetrics.finish();
         Files.writeString(output().resolve("particle-metrics.txt"), VehicleParticleClient.diagnostics() + "\n");
         Files.writeString(output().resolve("qmp-tow-audio-events.txt"), SourceTowAudio.diagnostics() + "\n");
         if (RECOIL) {
            Files.write(output().resolve("recoil-frames.csv"), RECOIL_ROWS);
         }

         if (mc.level != null) {
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

            try {
               image.writeToFile(output().resolve("final-state.png"));
            } catch (Throwable var6) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (image != null) {
               image.close();
            }
         }
      } catch (IOException var7) {
         throw new UncheckedIOException(var7);
      }

      System.out.println("IVF ARMAMENT CLIENT SMOKE " + result);
      mc.stop();
   }
}
