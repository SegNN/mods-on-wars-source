package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.KitEffects;
import ivf.forge.vehicle.NetStats;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class WheelOffClientBenchmark {
   public static final boolean ENABLED = Boolean.getBoolean("ivf.wheelOffBenchmark");
   private static final String[] SCENES = System.getProperty("ivf.wheelOffScenes", "intact,wheels_off,wheels_off_drive,stripped,gun_off").split(",");
   private static final boolean KITS = !Boolean.getBoolean("ivf.wheelOffBare");
   private static final int SCENE_TICKS = Integer.getInteger("ivf.wheelOffSceneTicks", 300);
   private static final int WARM_TICKS = 40;
   private static final List<String> FRAMES = new ArrayList<>(List.of("scene,frame_ms,time_ns"));
   private static final List<String> SERVER = new ArrayList<>(List.of("scene,tick,server_ms,time_ns"));
   private static final List<String> SUMMARY = new ArrayList<>();
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static volatile boolean ready;
   private static volatile boolean measuring;
   private static volatile boolean completed;
   private static volatile boolean seated;
   private static volatile String failure;
   private static volatile int scene = -1;
   private static volatile int age;
   private static volatile int warm;
   private static volatile HumveeEntity vehicle;
   private static ServerPlayer driver;
   private static UUID player;
   private static double ground;
   private static long lastFrame;
   private static long serverStart;
   private static long gcCount;
   private static long gcMillis;
   private static long shotsBefore;
   private static int clientTicks;
   private static int readyTicks;
   private static int staleTicks;
   private static long lastStep = -1L;

   private WheelOffClientBenchmark() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.wheelOffReport"));
   }

   @SubscribeEvent
   public static void client(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         clientTicks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (failure != null) {
               throw new IllegalStateException(failure);
            }

            if (ready && (mc.getConnection() == null || mc.level == null)) {
               throw new IllegalStateException(
                  "Disconnected: " + (mc.screen == null ? "no screen" : mc.screen.getTitle().getString() + " / " + describe(mc.screen))
               );
            }

            if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(8);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.enableVsync().set(false);
               mc.options.framerateLimit().set(260);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.bobView().set(false);
               mc.options.guiScale().set(2);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF wheel-off benchmark", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-wheeloff-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               opened = true;
            } else if (opened && action == null && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel world = server.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -3; z <= 6; z++) {
                        world.getChunk(x, z);
                     }
                  }

                  ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 22);
                  world.setDayTime(6000L);
                  ready = true;
               }, server);
            }

            if (seated) {
               mc.options.keyAttack.setDown(measuring);
               if (mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h) {
                  WeaponClient.RELOAD.setDown(h.weaponSnapshot().ammo() == 0);
               }

               if (mc.player != null) {
                  mc.player.setYRot(mc.player.getVehicle() != null ? mc.player.getVehicle().getYRot() : 0.0F);
                  mc.player.setXRot(-20.0F);
               }
            }

            if (measuring && mc.player != null && mc.player.getVehicle() instanceof HumveeEntity ridden && ridden.telemetry != null) {
               long step = ridden.telemetry.step();
               if (step != lastStep) {
                  lastStep = step;
                  staleTicks = 0;
               } else if (++staleTicks > 60) {
                  throw new IllegalStateException("The client stopped taking the vehicle's states at step " + step + " in scene " + SCENES[scene]);
               }
            }

            if (completed) {
               finish(mc, failure == null ? "PASS: " + SCENES.length + " scenes of " + SCENE_TICKS + " ticks" : "FAIL: " + failure);
            }

            if (ready) {
               readyTicks++;
            }

            if (readyTicks > SCENES.length * (SCENE_TICKS + 40 + 80) * 2 + 1200 || clientTicks > 72000) {
               throw new IllegalStateException("Wheel-off benchmark timeout scene=" + scene);
            }
         } catch (Exception var5) {
            finish(mc, "FAIL: " + var5);
         }
      }
   }

   private static String describe(Screen screen) {
      StringBuilder text = new StringBuilder();

      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget widget) {
            text.append(widget.getMessage().getString()).append(" | ");
         }
      }

      if (screen instanceof DisconnectedScreen) {
         text.append(screen.getNarrationMessage().getString());
      }

      return text.toString();
   }

   public static void presented() {
      if (ENABLED && !finished) {
         long now = System.nanoTime();
         if (measuring && lastFrame != 0L) {
            FRAMES.add(String.format(Locale.ROOT, "%d,%.4f,%d", scene, (now - lastFrame) / 1000000.0, now));
            if (now - lastFrame > 40000000L) {
               System.out
                  .println(
                     "IVF WHEELOFF long frame "
                        + String.format(Locale.ROOT, "%.1f", (now - lastFrame) / 1000000.0)
                        + " ms scene="
                        + SCENES[scene]
                        + " age="
                        + age
                  );
            }
         }

         lastFrame = now;
      }
   }

   @SubscribeEvent
   public static void server(ServerTickEvent event) {
      if (ENABLED && ready && !completed && failure == null) {
         IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
         if (server != null) {
            try {
               ServerLevel level = server.overworld();
               if (event.phase == Phase.START) {
                  if (scene < 0) {
                     if (++warm < 60) {
                        return;
                     }

                     setup(level, 0);
                  }

                  if (!measuring && ++warm >= 40) {
                     measuring = true;
                     age = 0;
                     gcMark();
                     shotsBefore = vehicle.weaponSystem().snapshot().shots();
                     System.out.println("IVF WHEELOFF measure scene=" + SCENES[scene]);
                  }

                  if (driver != null && vehicle != null && !vehicle.isRemoved()) {
                     vehicle.control(
                        driver,
                        new VehicleNetwork.Controls(
                           vehicle.getId(), level.getGameTime(), 1.0F, 0.0F, age / 40 % 2 == 0 ? 0.5F : -0.5F, false, false, false, false, false
                        )
                     );
                  }

                  serverStart = System.nanoTime();
               } else if (measuring) {
                  SERVER.add(String.format(Locale.ROOT, "%d,%d,%.4f,%d", scene, age, (System.nanoTime() - serverStart) / 1000000.0, System.nanoTime()));
                  if (age % 100 == 0 && vehicle != null) {
                     ServerPlayer p = level.getServer().getPlayerList().getPlayer(player);
                     HumveeWeaponSystem.Snapshot w = vehicle.weaponSystem().snapshot();
                     System.out
                        .println(
                           "IVF WHEELOFF probe "
                              + SCENES[scene]
                              + " age="
                              + age
                              + " seat="
                              + (p == null ? "-" : vehicle.seat(p))
                              + " riding="
                              + (p != null && p.getVehicle() == vehicle)
                              + " operator="
                              + vehicle.combatOperator()
                              + " shots="
                              + w.shots()
                              + " ammo="
                              + w.ammo()
                              + " reload="
                              + w.reloadTicks()
                              + " cooldown="
                              + w.cooldownTicks()
                              + " heat="
                              + w.heat()
                              + " yaw="
                              + w.yaw()
                              + " elev="
                              + w.elevation()
                              + " root="
                              + VehicleWorld.get(level).root(vehicle).rotation()
                        );
                  }

                  if (++age >= SCENE_TICKS) {
                     measuring = false;
                     summarize(Minecraft.getInstance(), level);
                     if (scene == SCENES.length - 1) {
                        completed = true;
                     } else {
                        setup(level, scene + 1);
                     }
                  }
               }
            } catch (Exception var5) {
               failure = var5.toString();
               var5.printStackTrace();
               completed = true;
            }
         }
      }
   }

   private static void setup(ServerLevel level, int next) {
      scene = next;
      warm = 0;
      age = 0;
      String name = SCENES[scene];
      if (vehicle == null || vehicle.isRemoved()) {
         double x = 0.5;
         double z = 22.5;
         double y = ground + 0.6;
         vehicle = HumveeEntity.spawn(level, x, y, z, 0.0F, HumveeVariant.M1167_M2, HumveeLivery.SAND);
         if (vehicle == null) {
            throw new IllegalStateException("Cannot spawn the Humvee");
         }

         if (KITS) {
            vehicle.setKits(VehicleKit.forFamily(vehicle.kitKey()));
         }

         ServerPlayer p = level.getServer().getPlayerList().getPlayer(player);
         if (p == null || !vehicle.mount(p, vehicle.variant().gunnerSeat())) {
            throw new IllegalStateException("The player cannot take the gun");
         }

         seated = true;
      }

      if (name.equals("wheels_off") || name.equals("stripped")) {
         knockOff(level, name.equals("stripped"), false);
      }

      if (name.equals("gun_off")) {
         knockOff(level, true, true);
      }

      HumveeWeaponSystem system = vehicle.weaponSystem();
      HumveeWeaponSystem.Saved saved = system.save();
      EnumMap<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Magazine> cool = new EnumMap<>(HumveeWeaponSystem.Weapon.class);
      saved.magazines().forEach((w, m) -> cool.put(w, new HumveeWeaponSystem.Magazine(m.ammo(), m.reserve(), m.reloadTicks(), m.cooldown(), 0.0F, false)));
      system.restore(new HumveeWeaponSystem.Saved(saved.selected(), cool, saved.yaw(), saved.elevation(), saved.shots()));
      if (name.equals("wheels_off_drive") && driver == null) {
         driver = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("wheeloff-driver".getBytes(StandardCharsets.UTF_8)), "WheelOff"));
         driver.setPos(vehicle.getX(), vehicle.getY() + 2.0, vehicle.getZ());
         if (!vehicle.mount(driver, 0)) {
            throw new IllegalStateException("Cannot mount the driver");
         }

         vehicle.rig().engine().start();
      }

      System.out
         .println(
            "IVF WHEELOFF scene "
               + name
               + ": kit mass "
               + KitEffects.massOn(vehicle)
               + " kg, broken "
               + Integer.toBinaryString(vehicle.damageState().brokenMask())
               + ", debris bodies "
               + vehicle.rig().debrisBodies().size()
               + ", "
               + nbt(vehicle)
         );
   }

   private static void knockOff(ServerLevel level, boolean everything, boolean gun) {
      PhysicsWorld world = VehicleWorld.get(level).physics();
      DamageSource source = level.damageSources().generic();
      HumveeEntity h = vehicle;
      BodyState root = world.state(h.rig().car().chassis());

      for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
         if (!h.damageState().broken(part) && (part.wheel() || everything && part.detachable())) {
            Vec3 point;
            if (part.wheel()) {
               WheeledVehicle.Wheel wheel = h.rig().car().wheels().stream().filter(w -> w.definition().id().equals(part.id)).findFirst().orElse(null);
               if (wheel == null) {
                  continue;
               }

               point = world.state(wheel.body()).centerOfMass();
            } else if (part.panel()) {
               HumveeRig.Door door = h.rig().doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElse(null);
               if (door == null) {
                  continue;
               }

               point = world.state(door.body()).position();
            } else {
               point = root.worldPoint(h.variant().weaponMount());
            }

            Vec3 direction = point.subtract(root.position());
            if (direction.lengthSquared() < 1.0E-9) {
               direction = Vec3.Y;
            }

            direction = direction.normalized();
            if (gun || part != HumveeDamage.Part.GUN && part != HumveeDamage.Part.TURRET) {
               h.damagePart(part, part.failureJoules + 10.0, source, new BallisticDamage.Separation(point, direction, direction, 600.0));
            }
         }
      }
   }

   private static String weapon() {
      HumveeWeaponSystem.Snapshot w = vehicle.weaponSystem().snapshot();
      return w.ammo() + "+" + w.reserve() + (w.overheated() ? " overheated" : "") + String.format(Locale.ROOT, " heat %.2f", w.heat());
   }

   private static String nbt(HumveeEntity h) {
      try {
         CompoundTag saved = new CompoundTag();
         h.saveWithoutId(saved);
         ByteArrayOutputStream out = new ByteArrayOutputStream();
         NbtIo.write(saved, new DataOutputStream(out));
         return "saved NBT "
            + out.size()
            + " bytes, debris "
            + (saved.contains("IvfDebris") ? saved.getCompound("IvfDebris").getAllKeys().size() : 0)
            + " bodies";
      } catch (IOException var3) {
         return "saved NBT ?";
      }
   }

   private static void gcMark() {
      long count = 0L;
      long millis = 0L;

      for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
         count += Math.max(0L, gc.getCollectionCount());
         millis += Math.max(0L, gc.getCollectionTime());
      }

      gcCount = count;
      gcMillis = millis;
   }

   private static void summarize(Minecraft mc, ServerLevel level) {
      long count = 0L;
      long millis = 0L;

      for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
         count += Math.max(0L, gc.getCollectionCount());
         millis += Math.max(0L, gc.getCollectionTime());
      }

      String name = SCENES[scene];
      String key = scene + ",";
      double[] frames = values(FRAMES, key, 1);
      double[] server = values(SERVER, key, 2);
      StringBuilder net = new StringBuilder();

      for (NetStats.Line line : NetStats.report()) {
         net.append(String.format(Locale.ROOT, " %s %.0f B/s (largest %d)", line.channel(), line.bytesPerSecond(), line.largestPacket()));
      }

      SUMMARY.add(
         String.format(
            Locale.ROOT,
            "%s: frames %d, fps %.0f, frame ms p50 %.2f p95 %.2f p99 %.2f max %.1f, over 50 ms %d, over 100 ms %d | server ms p50 %.2f p99 %.2f max %.1f | rounds fired %d (ammo %s) | gc %d (%d ms) | particles %s | %s | broken %s debris %d |%s",
            name,
            frames.length,
            frames.length == 0 ? 0.0 : 1000 * frames.length / Arrays.stream(frames).sum(),
            pct(frames, 0.5),
            pct(frames, 0.95),
            pct(frames, 0.99),
            pct(frames, 1.0),
            over(frames, 50.0),
            over(frames, 100.0),
            pct(server, 0.5),
            pct(server, 0.99),
            pct(server, 1.0),
            vehicle.weaponSystem().snapshot().shots() - shotsBefore,
            weapon(),
            count - gcCount,
            millis - gcMillis,
            mc.particleEngine.countParticles(),
            vehicle != null && !vehicle.isRemoved() ? nbt(vehicle) : "vehicle gone",
            vehicle == null ? "-" : Integer.toBinaryString(vehicle.damageState().brokenMask()),
            vehicle == null ? 0 : vehicle.rig().debrisBodies().size(),
            net
         )
      );
      System.out.println("IVF WHEELOFF " + SUMMARY.get(SUMMARY.size() - 1));
   }

   private static double[] values(List<String> rows, String key, int column) {
      return rows.stream().filter(r -> r.startsWith(key)).mapToDouble(r -> Double.parseDouble(r.split(",")[column])).sorted().toArray();
   }

   private static double pct(double[] sorted, double p) {
      return sorted.length == 0 ? 0.0 : sorted[Math.min(sorted.length - 1, (int)Math.floor(p * (sorted.length - 1)))];
   }

   private static long over(double[] values, double ms) {
      return Arrays.stream(values).filter(v -> v > ms).count();
   }

   private static void finish(Minecraft mc, String result) {
      if (!finished) {
         finished = true;
         mc.options.keyAttack.setDown(false);

         try {
            Files.createDirectories(output());
            Files.write(output().resolve("frames.csv"), FRAMES);
            Files.write(output().resolve("server-ticks.csv"), SERVER);
            Files.write(output().resolve("summary.txt"), SUMMARY);
            Files.writeString(output().resolve("result.txt"), result + "\n");
            System.out.println("IVF WHEELOFF " + result);
         } catch (Exception var3) {
            throw new IllegalStateException(var3);
         }

         mc.stop();
      }
   }
}
