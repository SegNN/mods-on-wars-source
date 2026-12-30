package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.airframe.Su25Part;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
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
public final class WelderClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.welderSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static UUID car;
   private static UUID jet;
   private static boolean done;
   private static boolean wingBack;
   private static Vec3 wing;
   private static CompletableFuture<Void> action;

   private WelderClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.welderReport"));
   }

   private static void next(int s) {
      stage = s;
      since = ticks;
      System.out.println("IVF WELDER stage=" + s);
   }

   private static void server(Consumer<MinecraftServer> operation) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> operation.accept(s), s);
   }

   private static void look(ServerPlayer p, Vec3 eye, Vec3 target) {
      Vec3 d = target.subtract(eye);
      p.teleportTo(
         p.serverLevel(),
         eye.x(),
         eye.y() - p.getEyeHeight(),
         eye.z(),
         (float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))),
         (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))))
      );
      p.getAbilities().flying = true;
      p.onUpdateAbilities();
   }

   private static boolean ready() {
      return action != null && action.isDone();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent e) {
      if (ENABLED && !done && e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 6000 || stage > 1 && ticks - since > 900) {
               throw new IllegalStateException("Timeout " + stage);
            }

            mc.getToasts().clear();
            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.languageCode = "ru_ru";
               mc.getLanguageManager().setSelected("ru_ru");
               mc.reloadResourcePacks();
               next(1);
            } else if (stage == 1 && mc.getOverlay() == null && ticks - since > 5) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF welder acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-welder-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1114L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(2);
            } else if (stage == 2 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -4; x <= 4; x++) {
                     for (int z = -3; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity v = HumveeEntity.spawn(level, 0.0, ground + 0.036283750000000003 + 0.04, 8.0, 0.0F, HumveeVariant.M1114_M2, HumveeLivery.SAND);
                  car = v.getUUID();
                  v.damagePart(HumveeDamage.Part.LEFT_FRONT, 10000.0, level.damageSources().generic());
                  v.applyWeaponDamage(120.0F, level.damageSources().generic());
                  ServerPlayer p = s.getPlayerList().getPlayer(id);
                  p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
               });
               next(3);
            } else if (stage == 3 && ready() && ticks - since > 40) {
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerPlayer p = s.getPlayerList().getPlayer(id);
                  HumveeEntity v = (HumveeEntity)s.overworld().getEntity(car);
                  BodyState root = VehicleWorld.get(v.level()).root(v);
                  Vec3 hub = HumveeInspectionLayout.anchor(v.variant(), HumveeDamage.Part.LEFT_FRONT);
                  double side = hub.x() >= 0.0 ? 1.0 : -1.0;
                  look(p, root.worldPoint(hub.add(new Vec3(side * 2.6, 1.15, -0.3))), root.worldPoint(hub));
               });
               next(4);
            } else if (stage == 4 && ready() && ticks - since > 40) {
               capture("1-aim-wheel-gone", mc);
               mc.options.keyUse.setDown(true);
               next(5);
            } else if (stage == 5 && ticks - since > 50) {
               capture("2-welding-wheel", mc);
               next(6);
            } else if (stage == 6 && ticks - since > 110) {
               mc.options.keyUse.setDown(false);
               UUID id = mc.player.getUUID();
               server(s -> {
                  HumveeEntity v = (HumveeEntity)s.overworld().getEntity(car);
                  if (v.damageState().broken(HumveeDamage.Part.LEFT_FRONT)) {
                     throw new IllegalStateException("the wheel was not welded back through the real use key");
                  }
               });
               next(7);
            } else if (stage == 7 && ready() && ticks - since > 20) {
               capture("3-wheel-back", mc);
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               mc.options.keyUse.setDown(true);
               next(8);
            } else if (stage == 8 && ticks - since > 30) {
               capture("4-third-person-welding-hull", mc);
               mc.options.keyUse.setDown(false);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerLevel level = s.overworld();
                  int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 30, 20);
                  Su25Entity a = Su25Entity.spawn(level, 30.5, ground, 20.5, 0.0F);
                  jet = a.getUUID();
               });
               next(9);
            } else if (stage == 9 && ready() && ticks - since > 60) {
               UUID id = mc.player.getUUID();
               server(
                  s -> {
                     ServerLevel level = s.overworld();
                     Su25Entity a = (Su25Entity)level.getEntity(jet);
                     Map<String, BodyState> poses = VehicleWorld.get(level).physics().snapshot().bodies();
                     BodyState root = poses.get(a.assembly().binding().root().id());

                     for (double x = 2.2; x <= 4.5 && wing == null; x += 0.2) {
                        for (double z = -2.0; z <= 1.0 && wing == null; z += 0.25) {
                           AircraftHitboxes.Hit hit = AircraftHitboxes.cast(
                              a, poses, 1.0, root.worldPoint(new Vec3(x, 6.0, z)), root.worldPoint(new Vec3(x, -1.0, z)), r -> true
                           );
                           if (hit != null && hit.region().id().equals("wing_left")) {
                              wing = root.rotation().conjugate().rotate(hit.point().subtract(root.position()));
                           }
                        }
                     }

                     if (wing == null) {
                        throw new IllegalStateException("no point on the Su-25's left wing");
                     } else {
                        a.damage().strike("wing_left", 160.0, level.damageSources().generic());
                        ServerPlayer p = s.getPlayerList().getPlayer(id);
                        look(p, root.worldPoint(wing.add(new Vec3(1.2, 2.6, -2.2))), root.worldPoint(wing));
                     }
                  }
               );
               next(10);
            } else if (stage == 10 && ready() && ticks - since > 60) {
               capture("5-su25-wing-torn-off", mc);
               mc.options.keyUse.setDown(true);
               next(11);
            } else if (stage == 11 && ticks - since > 160) {
               capture("6-su25-welding-wing", mc);
               next(12);
            } else if (stage == 12 && ready() && ticks % 20 == 0) {
               if (wingBack) {
                  mc.options.keyUse.setDown(false);
                  next(13);
               } else {
                  UUID id = mc.player.getUUID();
                  server(
                     s -> {
                        List<Su25Entity> found = s.overworld()
                           .getEntitiesOfClass(Su25Entity.class, new AABB(30.0, 0.0, 20.0, 30.0, 0.0, 20.0).inflate(40.0, 400.0, 40.0), x -> !x.isRemoved());
                        if (found.size() != 1) {
                           throw new IllegalStateException("Su-25s after the weld: " + found.size());
                        } else {
                           Su25Entity a = found.get(0);
                           wingBack = !a.damage().model().tornOff(Su25Part.WING_LEFT);
                           if (!wingBack) {
                              BodyState root = VehicleWorld.get(a.level()).physics().state(a.assembly().binding().root());
                              look(s.getPlayerList().getPlayer(id), root.worldPoint(wing).add(new Vec3(1.2, 2.6, -2.2)), root.worldPoint(wing));
                           }
                        }
                     }
                  );
               }
            } else if (stage == 13 && ready() && ticks - since > 60) {
               capture("7-su25-wing-back", mc);
               finish("PASS: wheel welded back through the real key, HUD in Russian, third person, Su-25 wing welded back on", mc);
            }
         } catch (Throwable var4) {
            finish("FAIL: " + var4 + " stage=" + stage, mc);
         }
      }
   }

   private static void capture(String name, Minecraft mc) throws IOException {
      Path path = output().resolve(name + ".png");
      Files.createDirectories(path.getParent());
      NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      try {
         image.writeToFile(path);
      } catch (Throwable var7) {
         if (image != null) {
            try {
               image.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (image != null) {
         image.close();
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyUse.setDown(false);

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF WELDER " + result);
      mc.stop();
   }
}
