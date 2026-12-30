package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Boarding;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.world.WorldSnapshot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Bmp2CockpitSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.cockpitSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID tank;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();

   private Bmp2CockpitSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("cockpit");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Bmp2Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Bmp2Entity b && b.getUUID().equals(tank)) {
               return b;
            }
         }

         return null;
      }
   }

   private static void look(ServerPlayer player, Vec3 position, Vec3 target) {
      Vec3 d = target.subtract(position.add(new Vec3(0.0, player.getEyeHeight(), 0.0)));
      player.teleportTo(
         player.serverLevel(),
         position.x(),
         position.y(),
         position.z(),
         (float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))),
         (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))))
      );
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve(name + ".png"));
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
      } catch (IOException var7) {
         throw new RuntimeException(var7);
      }
   }

   private static void at(Minecraft mc, Vec3 from, Vec3 to) {
      UUID uuid = mc.player.getUUID();
      server(s -> {
         Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
         BodyState root = e.assembly().owner().physics().state(e.rig().hull());
         Vec3 p = root.worldPoint(from);
         look(s.getPlayerList().getPlayer(uuid), new Vec3(p.x(), p.y() - 1.62, p.z()), root.worldPoint(to));
      });
   }

   private static void toggleAll(Minecraft mc) {
      server(s -> {
         Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);

         for (int i = 0; i < 10; i++) {
            e.crew().toggle(i);
         }
      });
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         at(mc, new Vec3(0.0, 7.0, 1.5), new Vec3(0.0, 2.2, 1.5));
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> capture("01-top-closed", mc));
      SCRIPT.add(mc -> {
         toggleAll(mc);
         wait = ticks + 110;
      });
      SCRIPT.add(mc -> capture("02-top-open", mc));
      SCRIPT.add(mc -> {
         at(mc, new Vec3(6.0, 3.2, 0.3), new Vec3(0.0, 1.6, 0.3));
         wait = ticks + 25;
      });
      SCRIPT.add(mc -> capture("03-side-open", mc));
      SCRIPT.add(mc -> {
         at(mc, new Vec3(0.0, 3.5, -7.0), new Vec3(0.0, 1.6, -3.0));
         wait = ticks + 25;
      });
      SCRIPT.add(mc -> capture("04-rear-open", mc));
      SCRIPT.add(mc -> {
         at(mc, new Vec3(3.2, 3.4, 6.0), new Vec3(0.0, 2.0, 2.2));
         wait = ticks + 25;
      });
      SCRIPT.add(mc -> capture("05-front-open", mc));
      SCRIPT.add(mc -> {
         toggleAll(mc);
         wait = ticks + 110;
      });

      for (int seat : new int[]{0, 1, 2, 3, 4}) {
         SCRIPT.add(mc -> {
            UUID uuid = mc.player.getUUID();
            server(s -> {
               Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
               if (!e.mount(s.getPlayerList().getPlayer(uuid), seat)) {
                  throw new IllegalStateException("mount " + seat);
               }
            });
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wait = ticks + 45;
         });
         SCRIPT.add(mc -> capture("fp" + seat + "-closed", mc));
         SCRIPT.add(mc -> {
            KeyMapping.click(Bmp2Client.hatchKey().getKey());
            wait = ticks + 120;
         });
         SCRIPT.add(mc -> capture("fp" + seat + "-open", mc));
         SCRIPT.add(mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.setYRot(mc.player.getVehicle().getYRot() + 75.0F);
            mc.player.setXRot(12.0F);
            wait = ticks + 25;
         });
         SCRIPT.add(mc -> capture("tp" + seat + "-open", mc));
         SCRIPT.add(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            KeyMapping.click(Bmp2Client.hatchKey().getKey());
            wait = ticks + 110;
         });
         SCRIPT.add(mc -> {
            UUID uuid = mc.player.getUUID();
            server(s -> s.getPlayerList().getPlayer(uuid).stopRiding());
            wait = ticks + 20;
         });
      }

      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         at(mc, new Vec3(0.94, 3.7, 2.6), new Vec3(0.94, 2.25, 2.6));
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Bmp2Entity) {
            InteractionResult r = mc.gameMode.interactAt(mc.player, hit.getEntity(), hit, InteractionHand.MAIN_HAND);
            if (!r.consumesAction()) {
               mc.gameMode.interact(mc.player, hit.getEntity(), InteractionHand.MAIN_HAND);
            }

            wait = ticks + 25;
         } else {
            throw new IllegalStateException("outside lid not picked: " + mc.hitResult);
         }
      });
      SCRIPT.add(mc -> {
         server(s -> {
            Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
            if (!e.crew().open(0)) {
               throw new IllegalStateException("plain use-click on the driver lid did not open it");
            } else {
               Bmp2Rig.Hatch panel = e.rig().hatches().get(0);
               BodyState pose = e.assembly().owner().physics().state(panel.body());
               Vec3 point = pose.worldPoint(Bmp2Boarding.PORTALS.get(0).center().subtract(panel.spec().pivot()));
               Vec3 from = point.add(new Vec3(0.0, 1.5, 0.0));
               look(s.getPlayerList().getPlayer(mc.player.getUUID()), new Vec3(from.x(), from.y() - 1.62, from.z()), point);
            }
         });
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Bmp2Entity) {
            mc.gameMode.interactAt(mc.player, hit.getEntity(), hit, InteractionHand.MAIN_HAND);
            wait = ticks + 35;
         } else {
            throw new IllegalStateException("open exterior lid not picked");
         }
      });
      SCRIPT.add(mc -> {
         server(s -> {
            Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
            if (e.crew().open(0) || !e.assembly().owner().physics().welded(e.rig().hatches().get(0).body())) {
               throw new IllegalStateException("plain use-click did not close and latch the exterior lid");
            }
         });
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
            if (!e.mount(s.getPlayerList().getPlayer(uuid), 0)) {
               throw new IllegalStateException("mount 0");
            }
         });
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 45;
      });
      SCRIPT.add(mc -> {
         mc.player.setXRot(-28.0F);
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         capture("inside-lid-aim", mc);
         if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Bmp2Entity) {
            InteractionResult r = mc.gameMode.interactAt(mc.player, hit.getEntity(), hit, InteractionHand.MAIN_HAND);
            if (!r.consumesAction()) {
               mc.gameMode.interact(mc.player, hit.getEntity(), InteractionHand.MAIN_HAND);
            }

            wait = ticks + 25;
         } else {
            throw new IllegalStateException("inside lid not picked: " + mc.hitResult);
         }
      });
      SCRIPT.add(mc -> {
         server(s -> {
            Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
            if (!e.crew().open(0)) {
               throw new IllegalStateException("click from inside did not open the lid");
            }
         });
         wait = ticks + 110;
      });
      SCRIPT.add(mc -> {
         capture("inside-lid-open", mc);
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         mc.player.setYRot(mc.player.getVehicle().getYRot() + 75.0F);
         mc.player.setXRot(12.0F);
         wait = ticks + 25;
      });
      SCRIPT.add(mc -> {
         capture("inside-lid-open-tp", mc);
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         Bmp2Entity e = live();
         Bmp2Rig.Hatch panel = e.rig().hatches().get(0);
         WorldSnapshot frame = e.assembly().binding().renderFrame(1.0).snapshot();
         Vec3 point = frame.bodies().get(panel.body().id()).worldPoint(Bmp2Boarding.PORTALS.get(0).center().subtract(panel.spec().pivot()));
         net.minecraft.world.phys.Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
         Vec3 d = point.subtract(new Vec3(eye.x, eye.y, eye.z));
         mc.player.setYRot((float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))));
         mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z())))));
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> {
         capture("inside-open-lid-aim", mc);
         if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Bmp2Entity) {
            mc.gameMode.interactAt(mc.player, hit.getEntity(), hit, InteractionHand.MAIN_HAND);
            wait = ticks + 110;
         } else {
            throw new IllegalStateException("inside open lid not picked");
         }
      });
      SCRIPT.add(mc -> {
         server(s -> {
            Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
            if (e.crew().open(0) || e.crew().lift(0, 1.0) != 0.0 || !e.assembly().owner().physics().welded(e.rig().hatches().get(0).body())) {
               throw new IllegalStateException("inside click did not lower driver and latch lid");
            }
         });
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> finish("PASS: cockpit views", mc));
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

            if (ticks > 6000) {
               throw new IllegalStateException("Cockpit smoke timeout stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF BMP-2 cockpit", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-cockpit-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Bmp2Entity vehicle = Bmp2Entity.spawn(level, 0.0, y + 0.05, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("BMP-2 spawn failed");
                  } else {
                     tank = vehicle.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 60 && live() != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Consumer<Minecraft> step = SCRIPT.get(index++);
               step.accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF COCKPIT " + result);
      mc.stop();
   }
}
