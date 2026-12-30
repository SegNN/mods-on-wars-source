package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RiderSeatSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.riderSmoke");
   private static final double HUMVEE_SPEED = 18.0;
   private static final double BMP2_SPEED = 9.0;
   private static final double TOLERANCE = 0.03;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int ground;
   private static boolean done;
   private static boolean measuring;
   private static String pending;
   private static UUID humvee;
   private static UUID tank;
   private static CompletableFuture<Void> action;
   private static final List<String> notes = new ArrayList<>();
   private static int samples;
   private static double originError;
   private static double boxError;
   private static double topSpeed;
   private static Vec3 lastSeat;
   private static long lastNanos;
   private static double speed;

   private RiderSeatSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.riderReport"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void next(int s) {
      stage = s;
      since = ticks;
      System.out.println("IVF RIDER stage=" + s);
   }

   private static Vec3 seat(Entity rider, double partial) {
      if (rider.getVehicle() instanceof HumveeEntity h) {
         return HumveeClient.Events.riderOrigin(h, rider, partial);
      } else {
         return rider.getVehicle() instanceof Bmp2Entity b ? Bmp2Client.riderOrigin(b, rider, partial) : null;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void rider(Pre<?, ?> event) {
      Minecraft mc = Minecraft.getInstance();
      if (ENABLED && !done && event.getEntity() == mc.player) {
         Vec3 seat = seat(mc.player, event.getPartialTick());
         if (seat != null) {
            long now = System.nanoTime();
            if (lastSeat != null && now - lastNanos >= 50000000L) {
               speed = seat.subtract(lastSeat).length() / ((now - lastNanos) / 1.0E9);
               lastSeat = seat;
               lastNanos = now;
            } else if (lastSeat == null) {
               lastSeat = seat;
               lastNanos = now;
            }

            topSpeed = Math.max(topSpeed, speed);
            if (measuring && !(speed < (mc.player.getVehicle() instanceof Bmp2Entity ? 9.0 : 18.0) * 0.8)) {
               Matrix4f pose = event.getPoseStack().last().pose();
               Matrix3f rotation = pose.get3x3(new Matrix3f());
               Vector3f offset = pose.getTranslation(new Vector3f());
               rotation.transpose().transform(offset);
               net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
               Vec3 origin = new Vec3(camera.x + offset.x(), camera.y + offset.y(), camera.z + offset.z());
               AABB box = mc.player.getBoundingBox();
               originError = Math.max(originError, origin.subtract(seat).length());
               boxError = Math.max(
                  boxError, new Vec3((box.minX + box.maxX) / 2.0, box.minY, (box.minZ + box.maxZ) / 2.0).subtract(seat).length()
               );
               samples++;
            }
         }
      }
   }

   private static void reset() {
      samples = 0;
      speed = 0.0;
      topSpeed = 0.0;
      boxError = 0.0;
      originError = 0.0;
      lastSeat = null;
   }

   private static void verify(String vehicle) {
      notes.add(
         String.format(
            Locale.ROOT,
            "%s: %d frames at speed (top %.1f m/s), rider origin within %.4f m and box within %.4f m of the drawn seat",
            vehicle,
            samples,
            topSpeed,
            originError,
            boxError
         )
      );
      if (samples < 60) {
         throw new IllegalStateException(vehicle + ": only " + samples + " frames at speed (top " + topSpeed + " m/s)");
      } else if (originError > 0.03 || boxError > 0.03) {
         throw new IllegalStateException(vehicle + ": rider trails the drawn seat, origin " + originError + " m, box " + boxError + " m");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if ((stage == 5 || stage == 12) && (ticks - since) % 100 == 0) {
               System.out
                  .println(
                     String.format(
                        Locale.ROOT,
                        "IVF RIDER progress stage=%d speed=%.2f top=%.2f samples=%d origin=%.4f box=%.4f",
                        stage,
                        speed,
                        topSpeed,
                        samples,
                        originError,
                        boxError
                     )
                  );
            }

            if (ticks > 6000 || stage > 0 && ticks - since > 1200) {
               throw new IllegalStateException("Rider smoke timeout, stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.entityShadows().set(true);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF rider acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-rider-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(2207L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.4, 8.0, 0.0F, HumveeVariant.M1167_M2, HumveeLivery.GREEN);
                  if (h == null) {
                     throw new IllegalStateException("Humvee spawn");
                  } else {
                     humvee = h.getUUID();
                     player(s).teleportTo(level, 0.0, ground, 2.0, 0.0F, 0.0F);
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - since > 60) {
               server(s -> {
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
                  if (!h.mount(player(s), 0)) {
                     throw new IllegalStateException("mount Humvee driver");
                  }
               });
               next(3);
            } else if (stage == 3 && action.isDone() && ticks - since > 20 && mc.player.getVehicle() instanceof HumveeEntity h) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               next(4);
            } else if (stage == 4 && ticks - since > 40) {
               mc.options.keyUp.setDown(true);
               reset();
               measuring = true;
               next(5);
            } else if (stage == 5 && topSpeed >= 18.0 && samples >= 120) {
               mc.player.setYRot(mc.player.getVehicle().getYRot() + 90.0F);
               mc.player.setXRot(20.0F);
               next(6);
            } else if (stage == 6 && ticks - since > 10) {
               pending = "humvee-speed-side";
               next(7);
            } else if (stage == 7 && pending == null) {
               mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
               next(8);
            } else if (stage == 8 && ticks - since > 3) {
               pending = "humvee-speed-hitboxes";
               next(9);
            } else if (stage == 9 && pending == null) {
               mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
               measuring = false;
               mc.options.keyUp.setDown(false);
               verify("Humvee");
               if (RiderSeats.hiddenShadows == 0) {
                  throw new IllegalStateException("The rider's shadow pass was never reached");
               }

               notes.add("Humvee: " + RiderSeats.hiddenShadows + " rider shadows not drawn");
               server(s -> {
                  ServerPlayer p = player(s);
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
                  p.stopRiding();
                  BodyState root = VehicleWorld.get(s.overworld()).root(h);
                  Vec3 at = root.worldPoint(new Vec3(24.0, 0.0, 30.0));
                  Vec3 f = root.rotation().rotate(Vec3.Z);

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 2; z++) {
                        s.overworld().getChunk(((int)Math.floor(at.x()) >> 4) + x, ((int)Math.floor(at.z()) >> 4) + z);
                     }
                  }

                  int y = s.overworld().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x()), (int)Math.floor(at.z()));
                  Bmp2Entity bx = Bmp2Entity.spawn(s.overworld(), at.x(), y + 0.05, at.z(), (float)(-Math.toDegrees(Math.atan2(f.x(), f.z()))));
                  if (bx == null) {
                     throw new IllegalStateException("BMP-2 spawn");
                  } else {
                     tank = bx.getUUID();
                  }
               });
               next(10);
            } else if (stage == 10 && action.isDone() && ticks - since > 60) {
               server(s -> {
                  Bmp2Entity bx = (Bmp2Entity)s.overworld().getEntity(tank);
                  if (!bx.mount(player(s), 0)) {
                     throw new IllegalStateException("mount BMP-2 driver");
                  }
               });
               next(11);
            } else if (stage == 11 && action.isDone() && ticks - since > 40 && mc.player.getVehicle() instanceof Bmp2Entity b) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               mc.player.setYRot(b.getYRot());
               mc.player.setXRot(10.0F);
               int hidden = RiderSeats.hiddenShadows;
               RiderSeats.hiddenShadows = 0;
               reset();
               measuring = true;
               mc.options.keyUp.setDown(true);
               notes.add("BMP-2 boarded (" + hidden + " Humvee shadows before)");
               next(12);
            } else if (stage == 12 && topSpeed >= 9.0 && samples >= 120) {
               mc.player.setYRot(mc.player.getVehicle().getYRot() + 90.0F);
               mc.player.setXRot(20.0F);
               next(13);
            } else if (stage == 13 && ticks - since > 10) {
               pending = "bmp2-speed-side";
               next(14);
            } else if (stage == 14 && pending == null) {
               mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
               next(15);
            } else if (stage == 15 && ticks - since > 3) {
               pending = "bmp2-speed-hitboxes";
               next(16);
            } else if (stage == 16 && pending == null) {
               mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
               measuring = false;
               mc.options.keyUp.setDown(false);
               verify("BMP-2");
               if (RiderSeats.hiddenShadows == 0) {
                  throw new IllegalStateException("The BMP-2 rider's shadow pass was never reached");
               }

               notes.add("BMP-2: " + RiderSeats.hiddenShadows + " rider shadows not drawn");
               finish("PASS", mc);
            }
         } catch (Throwable var6) {
            var6.printStackTrace();
            finish("FAIL: " + var6 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && pending != null && event.phase == Phase.END) {
         try {
            Files.createDirectories(output());
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(output().resolve(pending + ".png"));
            } catch (Throwable var5) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (image != null) {
               image.close();
            }

            notes.add("shot: " + pending);
            pending = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyUp.setDown(false);
      mc.getEntityRenderDispatcher().setRenderHitBoxes(false);

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF RIDER " + result);
      notes.forEach(n -> System.out.println("IVF RIDER " + n));
      mc.stop();
   }
}
