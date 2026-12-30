package ivf.forge.aircraft.ah1z.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.ah1z.Ah1zTss;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zNetwork;
import ivf.forge.aircraft.ah1z.Ah1zWeaponNetwork;
import ivf.forge.aircraft.frame.MtsAircraftHits;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.ProjectileClient;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Ah1zWeaponsSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.ah1zWeaponsSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int ground;
   private static boolean done;
   private static UUID aircraft;
   private static CompletableFuture<Void> action;
   private static final List<String> LOG = new ArrayList<>();
   private static long thermalBefore;
   private static long shotsBefore;
   private static Ah1zWeaponsSmoke.CrewUpdate secondCrew;
   private static long gunnerSequence;
   private static float oldLevel;
   private static float oldSpan;
   private static UUID carId;
   private static double idleHeat;

   private Ah1zWeaponsSmoke() {
   }

   private static Path output() {
      Path root = Path.of(System.getProperty("ivf.trackedReport")).resolve("ah1z-weapons-tss");
      String tag = System.getProperty("ivf.ah1zWeaponsTag", "");
      return tag.isBlank() ? root : root.resolve(tag.replaceAll("[^a-zA-Z0-9_-]", "_"));
   }

   private static void note(String message) {
      LOG.add(message);
      System.out.println("IVF AH1Z TSS " + message);
   }

   private static void check(boolean ok, String message) {
      if (!ok) {
         throw new IllegalStateException(message);
      } else {
         note(message);
      }
   }

   private static void next() {
      stage++;
      since = ticks;
   }

   private static void press(KeyMapping key) {
      if (key.getKey().getType() == Type.MOUSE) {
         check(Ah1zTssClient.takeButton(key.getKey().getValue(), 1), "route sight mouse " + key.getName());
         Ah1zTssClient.takeButton(key.getKey().getValue(), 0);
      } else {
         check(Ah1zTssClient.takeKey(key.getKey().getValue(), 0, 1), "route sight key " + key.getName());
         Ah1zTssClient.takeKey(key.getKey().getValue(), 0, 0);
      }
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static <T> T read(Function<Ah1zEntity, T> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      return (T)s.submit(() -> job.apply((Ah1zEntity)s.overworld().getEntity(aircraft))).join();
   }

   private static Ah1zEntity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Ah1zEntity a && a.getUUID().equals(aircraft)) {
               return a;
            }
         }

         return null;
      }
   }

   private static void capture(String name) {
      try {
         Files.createDirectories(output());
         NativeImage picture = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

         try {
            picture.writeToFile(output().resolve(name + ".png"));
         } catch (Throwable var5) {
            if (picture != null) {
               try {
                  picture.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (picture != null) {
            picture.close();
         }
      } catch (IOException var6) {
         throw new RuntimeException(var6);
      }

      note("picture " + name);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         int time = ticks - since;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 5000) {
               throw new IllegalStateException("TSS smoke timeout at " + stage);
            }

            switch (stage) {
               case 0:
                  if (mc.getOverlay() == null && IvfClientEvents.shader() != null) {
                     mc.options.renderDistance().set(8);
                     mc.options.simulationDistance().set(6);
                     mc.options.pauseOnLostFocus = false;
                     mc.options.framerateLimit().set(60);
                     mc.options.enableVsync().set(false);
                     mc.options.guiScale().set(2);
                     mc.options.hideGui = false;
                     mc.getTutorial().setStep(TutorialSteps.NONE);
                     Ah1zTssClient.IMAGE.setKey(Type.KEYSYM.getOrCreate(73));
                     KeyMapping.resetMapping();
                     GameRules rules = new GameRules();
                     ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                     ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                     LevelSettings settings = new LevelSettings(
                        "AH-1Z weapons TSS", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT
                     );
                     mc.createWorldOpenFlows()
                        .createFreshLevel(
                           "ivf-ah1z-tss-" + System.currentTimeMillis(),
                           settings,
                           new WorldOptions(675L, false, false),
                           r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                        );
                     next();
                  }
                  break;
               case 1:
                  if (mc.player != null && mc.hasSingleplayerServer()) {
                     UUID player = mc.player.getUUID();
                     server(
                        s -> {
                           ServerLevel l = s.overworld();

                           for (int x = -2; x <= 2; x++) {
                              for (int z = -2; z <= 10; z++) {
                                 l.getChunk(x, z);
                              }
                           }

                           ground = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                           l.setDayTime(6000L);

                           for (int x = -5; x <= -3; x++) {
                              for (int y = 0; y < 4; y++) {
                                 l.setBlockAndUpdate(new BlockPos(x, ground + y, 30), Blocks.STONE_BRICKS.defaultBlockState());
                              }
                           }

                           for (int x = 11; x <= 13; x++) {
                              for (int y = 0; y < 5; y++) {
                                 l.setBlockAndUpdate(new BlockPos(x, ground + y, 140), Blocks.STONE.defaultBlockState());
                              }
                           }

                           for (int x = -14; x <= -6; x++) {
                              for (int z = 26; z <= 42; z++) {
                                 l.setBlockAndUpdate(new BlockPos(x, ground - 1, z), Blocks.WATER.defaultBlockState());
                              }
                           }

                           for (int x = 6; x <= 16; x++) {
                              for (int z = 25; z <= 39; z++) {
                                 l.setBlockAndUpdate(new BlockPos(x, ground - 1, z), Blocks.SAND.defaultBlockState());
                              }
                           }

                           for (int x = -20; x <= -14; x++) {
                              for (int z = 44; z <= 60; z++) {
                                 l.setBlockAndUpdate(new BlockPos(x, ground - 1, z), Blocks.STONE.defaultBlockState());
                              }
                           }

                           for (int y = 0; y < 5; y++) {
                              l.setBlockAndUpdate(new BlockPos(-12, ground + y, 52), Blocks.OAK_LOG.defaultBlockState());
                           }

                           for (int x = -14; x <= -10; x++) {
                              for (int z = 50; z <= 54; z++) {
                                 for (int y = 4; y <= 5; y++) {
                                    l.setBlockAndUpdate(new BlockPos(x, ground + y, z), (BlockState)Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                                 }
                              }
                           }

                           for (Vec3 point : List.of(new Vec3(0.0, ground, 70.0), new Vec3(-4.0, ground, 40.0), new Vec3(6.0, ground, 65.0))) {
                              Husk actor = (Husk)EntityType.HUSK.create(l);
                              if (actor == null) {
                                 throw new IllegalStateException("target actor");
                              }

                              actor.setNoAi(true);
                              actor.setInvulnerable(true);
                              actor.setPos(point.x(), point.y(), point.z());
                              l.addFreshEntity(actor);
                           }

                           HumveeVariant variant = HumveeVariant.M1167;
                           HumveeEntity car = HumveeEntity.spawn(l, 12.0, ground + variant.rootGround() + 0.1, 80.0, 0.0F, variant, HumveeLivery.GREEN);
                           if (car == null) {
                              throw new IllegalStateException("thermal vehicle target");
                           } else {
                              carId = car.getUUID();
                              Ah1zEntity a = Ah1zEntity.spawn(l, 0.0, ground, 0.0, 0.0F);
                              if (a == null) {
                                 throw new IllegalStateException("AH-1Z spawn");
                              } else {
                                 aircraft = a.getUUID();
                                 a.hang(1, Loadout.Slot.full(Ah1zStores.HELLFIRE_X4));
                                 a.hang(4, Loadout.Slot.full(Ah1zStores.HELLFIRE_X4));
                                 a.hang(0, Loadout.Slot.full(Ah1zStores.AIM9));
                                 a.hang(5, Loadout.Slot.full(Ah1zStores.AIM9));
                                 ServerPlayer p = s.getPlayerList().getPlayer(player);
                                 if (!a.mount(p, 1)) {
                                    throw new IllegalStateException("front gunner mount");
                                 } else {
                                    if (ModList.get().isLoaded("mts")) {
                                       BodyState root = a.assembly().owner().physics().state(a.assembly().fuselage());
                                       Vec3 wing = Ah1zPoints.PYLONS.get(1);

                                       try {
                                          check(
                                             MtsAircraftHits.verifyQuery(
                                                a, root.worldPoint(wing.add(new Vec3(0.0, 2.0, 0.0))), root.worldPoint(wing.add(new Vec3(0.0, -2.0, 0.0)))
                                             ),
                                             "installed MTS projectile query includes exact IVF wing hitboxes"
                                          );
                                       } catch (ReflectiveOperationException var10x) {
                                          throw new IllegalStateException(var10x);
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     );
                     next();
                  }
                  break;
               case 2:
                  if (action.isDone() && time > 100 && live() != null && Ah1zTssClient.state(live()) != null) {
                     if (mc.screen != null) {
                        note("dismiss startup screen " + mc.screen.getClass().getName());
                        mc.setScreen(null);
                        since = ticks - 80;
                        return;
                     }

                     if (System.getProperty("ivf.ah1zWeaponsTag", "").equals("photon")) {
                        check(IrisCompat.shaderPackInUse(), "Photon shader pack is active");
                     }

                     check(Ah1zTssClient.viewing(), "front gunner enters TSS automatically");
                     check(Ah1zThermal.passes() > 10L, "thermal GPU pass runs");
                     check(Ah1zThermal.hotEntities() >= 2, "thermal renders visible scene actors");
                     capture("01-white-hot");
                     Ah1zThermal.capture(output().resolve("01-heat-mask.png"));
                     press(Ah1zTssClient.IMAGE);
                     next();
                     check(Ah1zThermal.heatAt(new Vec3(0.0, ground + 1, 70.0), 3) > 20, "visible actor has actual hot geometry");
                     check(Ah1zThermal.heatAt(new Vec3(-4.0, ground + 1, 40.0), 3) == 0, "stone wall fully occludes the actor heat mask");
                     check(Ah1zThermal.heatAt(new Vec3(12.0, ground + 1.5, 80.0), 8) > 20, "native vehicle geometry is present in the thermal mask");
                     check(Ah1zThermal.heatRange() > 30, "thermal mask retains graded surface heat rather than flat silhouettes");
                     double sand = Ah1zThermal.pictureMean(new Vec3(10.0, ground + 0.01, 34.0), 2);
                     double water = Ah1zThermal.pictureMean(new Vec3(-10.0, ground - 0.05, 34.0), 2);
                     check(sand > water + 12.0, "thermal terrain distinguishes dry sand from water: " + sand + " / " + water);
                     idleHeat = Ah1zThermal.heatMean(new Vec3(12.0, ground + 1.5, 80.0), 24);
                     server(s -> ((HumveeEntity)s.overworld().getEntity(carId)).rig().engine().start());
                  }
                  break;
               case 3:
                  if (time >= 20 && action.isDone()) {
                     check(Ah1zTssClient.image() == Ah1zTss.Image.BLACK_HOT, "image key selects BHOT");
                     double warm = Ah1zThermal.heatMean(new Vec3(12.0, ground + 1.5, 80.0), 24);
                     check(warm > idleHeat + 5.0, "running engine raises actual GPU surface heat: " + idleHeat + " -> " + warm);
                     capture("02-black-hot");
                     server(s -> ((HumveeEntity)s.overworld().getEntity(carId)).rig().engine().stop());
                     press(Ah1zTssClient.IMAGE);
                     next();
                  }
                  break;
               case 4:
                  if (time == 20) {
                     check(Ah1zTssClient.image() == Ah1zTss.Image.TV, "image key selects daylight TV");
                     capture("03-day-tv");
                     thermalBefore = Ah1zThermal.passes();
                     next();
                  }
                  break;
               case 5:
                  if (time == 15) {
                     check(Ah1zThermal.passes() == thermalBefore, "TV does not run the thermal pass");
                     Ah1zTssClient.zoomBy(2);
                     next();
                  }
                  break;
               case 6:
                  if (time == 15) {
                     check(Ah1zTssClient.fov() == 4.0, "four-field optical zoom");
                     capture("04-narrow-tv");
                     Ah1zTssClient.zoomBy(-3);
                     press(Ah1zTssClient.WEAPON);
                     press(Ah1zTssClient.WEAPON);
                     press(Ah1zTssClient.ARM);
                     next();
                  }
                  break;
               case 7:
                  if (time == 12) {
                     check(Ah1zTssClient.state(live()).weapon() == 0, "weapon key selects M197");
                     Ah1zTssClient.FIRE.setDown(true);
                     next();
                  }
                  break;
               case 8:
                  if (time == 30) {
                     Ah1zTssClient.FIRE.setDown(false);
                     Ah1zWeaponNetwork.State state = Ah1zTssClient.state(live());
                     note(
                        "trigger diagnostics: screen="
                           + (mc.screen == null ? "null" : mc.screen.getClass().getName())
                           + " arm="
                           + state.armed()
                           + " refusal="
                           + state.refusal()
                           + " owner="
                           + state.owner()
                     );
                     check(read(e -> e.weapons().gunFired()) >= 10, "ordinary network trigger fires real M197 rounds");
                     capture("05-gun");
                     press(Ah1zTssClient.WEAPON);
                     next();
                  }
                  break;
               case 9:
                  if (time == 10) {
                     BodyState root = live().assembly().binding().renderFrame(1.0).snapshot().bodies().get(live().assembly().fuselage().id());
                     Ah1zTssClient.aim(new Vec3(12.0, ground + 2, 140.0).subtract(root.worldPoint(Ah1zTss.SENSOR)));
                     press(Ah1zTssClient.TRACK);
                     press(Ah1zTssClient.LASER);
                     next();
                  }
                  break;
               case 10:
                  if (time == 20) {
                     Ah1zWeaponNetwork.State state = Ah1zTssClient.state(live());
                     check(state.tracked() && state.laser() && state.visible(), "server returns visible tracked laser designation");
                     Ah1zTssClient.RELEASE.setDown(true);
                     next();
                  }
                  break;
               case 11:
                  if (time == 4) {
                     Ah1zTssClient.RELEASE.setDown(false);
                     next();
                  }
                  break;
               case 12:
                  if (time == 8) {
                     check(read(e -> e.weapons().lastLaunch()) >= 0L, "Hellfire released through the ordinary weapon packet");
                     check(read(e -> e.loadout().slot(1).rounds()) == 3, "one missile leaves the launcher");
                     capture("06-hellfire-lasing");
                     next();
                  }
                  break;
               case 13:
                  if (time == 35) {
                     check(ProjectileClient.diagnostics().getOrDefault("rendered_hellfire", 0L) > 0L, "QMP Hellfire flight mesh rendered");
                     press(Ah1zTssClient.VIEW);
                     next();
                  }
                  break;
               case 14:
                  if (time == 15) {
                     check(!Ah1zTssClient.viewing(), "V returns to cockpit while gunner stays aboard");
                     check(mc.player.getVehicle() == live(), "returning to cockpit does not dismount");
                     check(read(e -> e.weapons().designation() != null), "return to cockpit preserves continuing laser designation");
                     capture("07-cockpit-return");
                     press(Ah1zTssClient.VIEW);
                     next();
                  }
                  break;
               case 15:
                  if (time == 15) {
                     check(Ah1zTssClient.viewing(), "V restores TSS");
                     press(Ah1zTssClient.WEAPON);
                     press(Ah1zTssClient.WEAPON);
                     next();
                  }
                  break;
               case 16:
                  if (time == 10) {
                     shotsBefore = read(e -> e.weapons().gunFired()).intValue();
                     mc.setScreen(new PauseScreen(true) {
                        public boolean isPauseScreen() {
                           return false;
                        }
                     });
                     Ah1zTssClient.FIRE.setDown(true);
                     next();
                  }
                  break;
               case 17:
                  if (time == 20) {
                     check(read(e -> e.weapons().gunFired()).intValue() == shotsBefore, "multiplayer-style Escape menu cannot fire the weapon");
                     Ah1zTssClient.FIRE.setDown(false);
                     mc.setScreen(null);
                     next();
                  }
                  break;
               case 18:
                  if (time == 10) {
                     press(Ah1zTssClient.CAGE);
                     Ah1zTssClient.image(Ah1zTss.Image.WHITE_HOT);
                     server(s -> {
                        ServerLevel level = s.overworld();
                        level.setDayTime(18000L);
                        Husk actor = (Husk)EntityType.HUSK.create(level);
                        if (actor == null) {
                           throw new IllegalStateException("night actor");
                        } else {
                           actor.setNoAi(true);
                           actor.setInvulnerable(true);
                           actor.setPos(0.0, ground, 70.0);
                           level.addFreshEntity(actor);
                        }
                     });
                     next();
                  }
                  break;
               case 19:
                  if (action.isDone() && time > 30) {
                     check(!Ah1zTssClient.state(live()).tracked() && !Ah1zTssClient.state(live()).laser(), "cage releases track and laser");
                     check(Ah1zThermal.heatAt(new Vec3(0.0, ground + 1, 70.0), 3) > 20, "unlit night actor retains its thermal silhouette");
                     capture("08-night-white-hot");
                     oldLevel = Ah1zTssClient.thermalLevel();
                     oldSpan = Ah1zTssClient.thermalSpan();
                     press(Ah1zTssClient.LEVEL);
                     press(Ah1zTssClient.GAIN);
                     next();
                  }
                  break;
               case 20:
                  if (time == 15) {
                     check(oldLevel != Ah1zTssClient.thermalLevel() && oldSpan != Ah1zTssClient.thermalSpan(), "thermal tuning keys adjust level and span");
                     capture("09-night-tuned");
                     UUID player = mc.player.getUUID();
                     server(
                        s -> {
                           Ah1zEntity e = (Ah1zEntity)s.overworld().getEntity(aircraft);
                           ServerPlayer p = s.getPlayerList().getPlayer(player);
                           p.stopRiding();
                           if (!e.mount(p, 0)) {
                              throw new IllegalStateException("move to pilot");
                           } else {
                              GameProfile profile = new GameProfile(UUID.randomUUID(), "TssGunner");
                              FakePlayer gunner = FakePlayerFactory.get(s.overworld(), profile);
                              if (!e.mount(gunner, 1)) {
                                 throw new IllegalStateException("second gunner");
                              } else {
                                 secondCrew = new Ah1zWeaponsSmoke.CrewUpdate(
                                    gunner.getId(), profile, e.assembly().packet(List.of()), new ClientboundSetPassengersPacket(e)
                                 );
                              }
                           }
                        }
                     );
                     next();
                  }
                  break;
               case 21:
                  if (action.isDone() && time > 10) {
                     RemotePlayer remote = new RemotePlayer(mc.level, secondCrew.profile());
                     remote.setId(secondCrew.id());
                     mc.level.addPlayer(secondCrew.id(), remote);
                     Ah1zNetwork.clientReceiver.accept(secondCrew.state());
                     mc.getConnection().handleSetEntityPassengersPacket(secondCrew.passengers());
                     check(live().crewStation(mc.player) == 0, "pilot retains rear seat with a separate front gunner");
                     press(Ah1zTssClient.VIEW);
                     next();
                  }
                  break;
               case 22:
                  read(
                     e -> {
                        BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
                        double[] angles = Ah1zTss.worldAngles(root.rotation().rotate(Ah1zTss.axis(30.0, -5.0)));
                        e.weapons()
                           .input(
                              (ServerPlayer)e.crewMember(1),
                              new Ah1zWeaponNetwork.Input(e.getId(), gunnerSequence++, (float)angles[0], (float)angles[1], 1, true, false, false, true, true)
                           );
                        return true;
                     }
                  );
                  if (time == 10) {
                     press(Ah1zTssClient.WEAPON);
                     press(Ah1zTssClient.LASER);
                  }

                  if (time == 25) {
                     Ah1zWeaponNetwork.State status = Ah1zTssClient.state(live());
                     check(Ah1zTssClient.viewing() && secondCrew.profile().getId().equals(status.owner()), "pilot sees the gunner-owned TSS repeater");
                     check(
                        status.weapon() == 1 && status.laser() && Math.abs(status.azimuth() - 30.0F) < 1.0F,
                        "pilot buttons cannot change the gunner's weapon or designation"
                     );
                     capture("10-pilot-repeater");
                     server(s -> {
                        Ah1zEntity e = (Ah1zEntity)s.overworld().getEntity(aircraft);
                        e.damage().model().set(Ah1zDamageModel.System.SENSOR, 35.0);
                        e.damage().apply();
                     });
                     next();
                  }
                  break;
               case 23:
                  if (action.isDone() && time > 15) {
                     check(Ah1zTssClient.sensorFailed(), "combat sensor failure reaches the client");
                     capture("11-sensor-failure");
                     UUID player = mc.player.getUUID();
                     server(s -> {
                        s.getPlayerList().getPlayer(player).stopRiding();
                        Ah1zEntity e = (Ah1zEntity)s.overworld().getEntity(aircraft);
                        if (e.crewMember(1) != null) {
                           e.crewMember(1).discard();
                        }
                     });
                     next();
                  }
                  break;
               case 24:
                  if (action.isDone() && time > 20) {
                     check(!Ah1zTssClient.viewing(), "dismount clears sensor camera");
                     finish(
                        "PASS: graded WHOT/BHOT/TV, wall occlusion, night and level/span, camera/zoom, weapons, retained laser, crew repeater authority, sensor failure, Escape and dismount",
                        mc
                     );
                  }
            }
         } catch (Throwable var7) {
            var7.printStackTrace();
            finish("FAIL stage " + stage + ": " + var7, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      Ah1zTssClient.FIRE.setDown(false);
      Ah1zTssClient.RELEASE.setDown(false);
      note(result);

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure");
         }

         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (IOException var3) {
         throw new RuntimeException(var3);
      }

      mc.stop();
   }

   private record CrewUpdate(int id, GameProfile profile, Ah1zNetwork.State state, ClientboundSetPassengersPacket passengers) {
   }
}
