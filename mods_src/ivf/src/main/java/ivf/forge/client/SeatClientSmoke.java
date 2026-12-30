package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.SeatApproaches;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Boarding;
import ivf.physics.tracks.TrackedSpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
import net.minecraft.sounds.SoundSource;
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

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class SeatClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.seatSmoke");
   private static final ArrayDeque<SeatClientSmoke.Step> STEPS = new ArrayDeque<>();
   private static int wait;
   private static int ticks;
   private static int ground;
   private static boolean started;
   private static boolean done;
   private static boolean hideRider;
   private static CompletableFuture<Void> action;
   private static String pending;
   private static NativeImage withRider;
   private static UUID current;
   private static final List<String> notes = new ArrayList<>();
   private static final List<String> failures = new ArrayList<>();
   private static final String[][] CLICKS = new String[][]{
      {"humvee:m1167", "0", "1", "2", "3"},
      {"humvee:m1167_m2", "4"},
      {"humvee:m1114", "0", "2"},
      {"m939:m939", "0", "1", "3", "21"},
      {"toyota:toyota", "0", "2"},
      {"tigr:gaz_tiger_m", "0", "1", "7", "4"},
      {"maxxpro:maxxpro_m2", "0", "3"},
      {"pitbike:pitbike", "0", "1"},
      {"scout:scout", "0"},
      {"merc230:merc230", "0", "1"},
      {"fordmustang69:fordmustang69", "0"},
      {"quad:quad", "0"},
      {"brdm2:brdm2", "0", "2"},
      {"ural4320:ural4320", "0", "1", "3", "21"},
      {"kamaz4350:kamaz4350", "0", "1", "3", "23"},
      {"bm21:bm21", "0", "1", "2"},
      {"himars:himars", "0", "1", "2"},
      {"scorpion:scorpion_ags", "0", "1", "2", "5", "8"},
      {"btr80:btr80up", "0", "2", "4"},
      {"bmp2:bmp2", "0", "1", "4"},
      {"t72:t72a", "0", "1", "2"},
      {"bradley:m2a3", "1", "3"},
      {"abrams:m1a2", "0", "3"}
   };
   private static final String[][] VIEWS = new String[][]{
      {"humvee:m1167", "0"},
      {"humvee:m1167", "2"},
      {"humvee:m1167_m2", "4"},
      {"humvee:m1114", "0"},
      {"m939:m939", "0"},
      {"m939:m939", "3"},
      {"m939:m939", "21"},
      {"toyota:toyota", "0"},
      {"toyota:toyota", "2"},
      {"tigr:gaz_tiger_m", "0"},
      {"tigr:gaz_tiger_m", "7"},
      {"maxxpro:maxxpro_m2", "0"},
      {"maxxpro:maxxpro_m2", "3"},
      {"maxxpro:maxxpro_m2", "6"},
      {"pitbike:pitbike", "0"},
      {"pitbike:pitbike", "1"},
      {"scout:scout", "0"},
      {"merc230:merc230", "0"},
      {"merc230:merc230", "2"},
      {"fordmustang69:fordmustang69", "0"},
      {"quad:quad", "0"},
      {"brdm2:brdm2", "0"},
      {"brdm2:brdm2", "0", "h"},
      {"brdm2:brdm2", "2"},
      {"ural4320:ural4320", "0"},
      {"ural4320:ural4320", "3"},
      {"kamaz4350:kamaz4350", "0"},
      {"bm21:bm21", "0"},
      {"bm21:bm21", "1"},
      {"himars:himars", "0"},
      {"himars:himars", "2"},
      {"kamaz4350:kamaz4350", "1"},
      {"scorpion:scorpion_ags", "0"},
      {"scorpion:scorpion_ags", "2"},
      {"scorpion:scorpion_kord", "1"},
      {"kamaz4350:kamaz4350", "3"},
      {"btr80:btr80up", "0"},
      {"btr80:btr80up", "0", "h"},
      {"btr80:btr80up", "2"},
      {"bmp2:bmp2", "0"},
      {"bmp2:bmp2", "0", "h"},
      {"bmp2:bmp2", "4", "h"},
      {"t72:t72a", "2", "h"},
      {"bradley:m2a3", "3", "h"},
      {"abrams:m1a2", "1", "h"}
   };
   private static String shotName;
   private static boolean shotWith;

   private SeatClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.seatSmokeReport", System.getProperty("user.dir") + "/seat-smoke"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static Entity vehicle(Minecraft mc) {
      if (mc.level != null && current != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(current)) {
               return e;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static void note(String line) {
      notes.add(line);
      System.out.println("IVF SEAT " + line);
   }

   private static void script() {
      STEPS.add(
         mc -> {
            mc.options.renderDistance().set(5);
            mc.options.simulationDistance().set(5);
            mc.options.pauseOnLostFocus = false;
            mc.options.framerateLimit().set(60);
            mc.options.enableVsync().set(false);
            mc.getTutorial().setStep(TutorialSteps.NONE);
            mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            mc.options.save();
            GameRules rules = new GameRules();
            ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
            ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
            ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
            LevelSettings settings = new LevelSettings(
               "IVF seat smoke", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
            );
            mc.createWorldOpenFlows()
               .createFreshLevel(
                  "ivf-seat-smoke-" + System.currentTimeMillis(),
                  settings,
                  new WorldOptions(1167L, false, false),
                  r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
               );
            return 20;
         }
      );
      STEPS.add(mc -> {
         if (mc.player != null && mc.hasSingleplayerServer() && mc.level != null) {
            server(s -> {
               ServerLevel level = s.overworld();

               for (int x = -3; x <= 3; x++) {
                  for (int z = -3; z <= 4; z++) {
                     level.getChunk(x, z);
                  }
               }

               ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
               level.setDayTime(6000L);
               ServerPlayer p = player(s);
               p.getAbilities().mayfly = true;
               p.getAbilities().flying = true;
               p.onUpdateAbilities();
               p.teleportTo(level, -6.0, ground + 1, 8.0, 0.0F, 0.0F);
            });
            return 40;
         } else {
            return -1;
         }
      });
      String only = System.getProperty("ivf.seatOnly", "");

      for (String[] row : CLICKS) {
         String model = row[0];
         if (model.startsWith(only)) {
            STEPS.add(mc -> {
               spawn(model);
               return 80;
            });

            for (int i = 1; i < row.length; i++) {
               int seat = Integer.parseInt(row[i]);
               STEPS.add(mc -> {
                  clickSeat(model, seat, 0);
                  return 0;
               });
            }

            STEPS.add(mc -> {
               discard();
               return 10;
            });
         }
      }

      for (String time : new String[]{"day", "night"}) {
         STEPS.add(mc -> {
            server(s -> s.overworld().setDayTime(time.equals("day") ? 6000L : 18000L));
            return 5;
         });
         String[] last = new String[]{null};

         for (String[] rowx : VIEWS) {
            String model = rowx[0];
            int seat = Integer.parseInt(rowx[1]);
            boolean hatch = rowx.length > 2;
            if (model.startsWith(only)) {
               STEPS.add(mc -> {
                  if (!model.equals(last[0])) {
                     discard();
                     spawn(model);
                     last[0] = model;
                     return 80;
                  } else {
                     return 0;
                  }
               });
               STEPS.add(mc -> {
                  seatFor(model, seat, hatch);
                  return 50;
               });

               for (int view = 0; view < 3; view++) {
                  int v = view;
                  STEPS.add(mc -> {
                     look(mc, v);
                     return 12;
                  });
                  STEPS.add(mc -> {
                     capture(mc, time + "-" + model.replace(':', '_') + "-s" + seat + (hatch ? "-hatch" : "") + "-v" + v, true);
                     return 3;
                  });
                  STEPS.add(mc -> {
                     hideRider = true;
                     return 6;
                  });
                  STEPS.add(mc -> {
                     capture(mc, null, false);
                     return 3;
                  });
                  STEPS.add(mc -> {
                     hideRider = false;
                     return 2;
                  });
               }

               STEPS.add(mc -> {
                  server(s -> player(s).stopRiding());
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  return 10;
               });
            }
         }

         STEPS.add(mc -> {
            discard();
            last[0] = null;
            return 10;
         });
      }
   }

   private static void spawn(String model) {
      server(
         s -> {
            ServerLevel level = s.overworld();

            for (Entity e : level.getEntitiesOfClass(
               Entity.class, new AABB(-30.0, ground - 5, -20.0, 30.0, ground + 20, 40.0), ex -> ex instanceof HumveeEntity || ex instanceof Bmp2Entity
            )) {
               e.getPassengers().forEach(Entity::stopRiding);
               e.discard();
            }

            Entity e = IvfFleetApi.spawn(level, model, null, null, 0.0, ground, 8.0, 0.0F, null);
            if (e == null) {
               throw new IllegalStateException("spawn " + model);
            } else {
               current = e.getUUID();
               ServerPlayer p = player(s);
               p.stopRiding();
               p.teleportTo(level, -7.0, ground + 1, 8.0, 0.0F, 0.0F);
            }
         }
      );
   }

   private static void discard() {
      if (current != null) {
         UUID id = current;
         current = null;
         server(s -> {
            ServerPlayer p = player(s);
            p.stopRiding();
            Entity e = s.overworld().getEntity(id);
            if (e != null) {
               e.getPassengers().forEach(Entity::stopRiding);
               e.discard();
            }
         });
      }
   }

   private static List<double[]> ways(ServerLevel level, Entity e, int seat) {
      ArrayList<double[]> out = new ArrayList<>();
      if (e instanceof HumveeEntity h) {
         VehicleWorld manager = VehicleWorld.get(level);
         BodyState root = manager.root(h);
         double groundY = root.rotation().conjugate().rotate(new Vec3(0.0, ground - root.position().y(), 0.0)).y();

         for (SeatApproaches.Approach a : SeatApproaches.of(h.variant(), SeatApproaches.hullBounds(manager.ensure(h).picker()), groundY, seat)) {
            for (Vec3 eye : a.eyes()) {
               Vec3 w = root.worldPoint(eye);
               Vec3 t = root.worldPoint(a.target());
               out.add(new double[]{w.x(), w.y(), w.z(), t.x(), t.y(), t.z()});
            }
         }
      } else if (e instanceof Bmp2Entity b) {
         TrackedSpec spec = b.spec();

         for (int entry : spec.seat(seat).entries()) {
            for (Bmp2Boarding.Portal portal : Bmp2Boarding.portals(spec)) {
               if (portal.hatch() == entry) {
                  BodyState parent = b.assembly().owner().physics().state(spec.hatches().get(entry).turret() ? b.rig().turret() : b.rig().hull());
                  if (portal.rear()) {
                     BodyState hull = b.hullPose();
                     double groundY = hull.rotation().conjugate().rotate(new Vec3(0.0, ground - hull.position().y(), 0.0)).y();
                     Vec3 w = parent.worldPoint(new Vec3(portal.center().x(), groundY + 1.62, portal.center().z() - 1.1));
                     Vec3 t = parent.worldPoint(portal.center().add(new Vec3(0.0, 0.0, 0.4)));
                     out.add(new double[]{w.x(), w.y(), w.z(), t.x(), t.y(), t.z()});
                  } else {
                     double side = portal.center().x() >= 0.0 ? 1.0 : -1.0;

                     for (Vec3 off : new Vec3[]{
                        new Vec3(side * 0.8, 0.0, 0.0),
                        new Vec3(-side * 0.8, 0.0, 0.0),
                        new Vec3(0.0, 0.0, 0.8),
                        new Vec3(0.0, 0.0, -0.8),
                        new Vec3(0.45, 0.0, 1.4),
                        new Vec3(-0.45, 0.0, 1.4)
                     }) {
                        Vec3 w = parent.worldPoint(portal.center().add(off).add(new Vec3(0.0, 1.6700000000000002, 0.0)));
                        Vec3 t = parent.worldPoint(portal.center().add(new Vec3(0.0, -0.4, 0.0)));
                        out.add(new double[]{w.x(), w.y(), w.z(), t.x(), t.y(), t.z()});
                     }
                  }
               }
            }
         }
      }

      return out;
   }

   private static void clickSeat(String model, int seat, int way) {
      double[][] chosen = new double[1][];
      STEPS.addFirst(
         mc -> {
            Entity sv = vehicle(mc);
            if (!(sv instanceof HumveeEntity) && !(sv instanceof Bmp2Entity)) {
               throw new IllegalStateException("no vehicle " + model);
            } else {
               IntegratedServer s = mc.getSingleplayerServer();
               UUID id = current;
               action = CompletableFuture.<List<double[]>>supplyAsync(() -> {
                  Entity e = s.overworld().getEntity(id);
                  return ways(s.overworld(), e, seat);
               }, s).thenAccept(all -> {
                  if (way >= all.size()) {
                     chosen[0] = null;
                  } else {
                     chosen[0] = all.get(way);
                  }
               });
               STEPS.addFirst(
                  m2 -> {
                     if (chosen[0] == null) {
                        failure(model + " seat " + seat + ": no way left that takes it");
                        return 0;
                     } else {
                        double[] c = chosen[0];
                        server(s2 -> {
                           ServerPlayer p = player(s2);
                           p.stopRiding();
                           p.getAbilities().flying = true;
                           p.onUpdateAbilities();
                           p.teleportTo(s2.overworld(), c[0], c[1] - p.getEyeHeight(), c[2], p.getYRot(), p.getXRot());
                        });
                        List<String> trace = new ArrayList<>();
                        SeatClientSmoke.Step[] attempt = new SeatClientSmoke.Step[1];
                        int[] tries = new int[]{0};
                        SeatClientSmoke.Step settle = m3 -> {
                           aim(m3, c);
                           return 4;
                        };
                        attempt[0] = m3 -> {
                           aim(m3, c);
                           m3.gameRenderer.pick(1.0F);
                           VehiclePicking.Selection sel = VehiclePicking.selected();
                           VehiclePicking.TrackedSelection tsel = VehiclePicking.trackedSelected();
                           String what = sel != null
                              ? (
                                 sel.hit().kind() == HumveePicker.Kind.PANEL
                                    ? "P:" + sel.hit().part()
                                    : (sel.hit().kind() == HumveePicker.Kind.SEAT ? "S" + sel.hit().seat() : sel.hit().kind().name().substring(0, 1))
                              )
                              : (
                                 tsel != null
                                    ? (tsel.hit().seat() >= 0 ? "E" + tsel.hit().seat() : (tsel.hit().hatch() >= 0 ? "H" + tsel.hit().hatch() : "B"))
                                    : (m3.hitResult == null ? "?" : m3.hitResult.getType().name().substring(0, 1))
                              );
                           trace.add(what);
                           shot(model.replace(':', '_') + "-click-s" + seat + "-w" + way + "-a" + tries[0]);
                           KeyMapping.click(m3.options.keyUse.getKey());
                           STEPS.addFirst(
                              m4 -> {
                                 boolean seated = m4.player.getVehicle() != null && m4.player.getVehicle().getUUID().equals(current);
                                 int got = !seated
                                    ? -1
                                    : (
                                       m4.player.getVehicle() instanceof HumveeEntity h
                                          ? h.seat(m4.player)
                                          : ((Bmp2Entity)m4.player.getVehicle()).seat(m4.player)
                                    );
                                 if (seated) {
                                    note(
                                       String.format(
                                          Locale.ROOT,
                                          "CLICK %-28s seat %2d way %d %s => %d %s",
                                          model,
                                          seat,
                                          way,
                                          String.join(">", trace),
                                          got,
                                          got == seat ? "OK" : "NEAREST"
                                       )
                                    );
                                    server(s3 -> player(s3).stopRiding());
                                    return 10;
                                 } else if (++tries[0] < 3 && (what.startsWith("P:") || what.startsWith("H"))) {
                                    STEPS.addFirst(attempt[0]);
                                    STEPS.addFirst(settle);
                                    return what.startsWith("H") ? 55 : 35;
                                 } else {
                                    note(String.format(Locale.ROOT, "CLICK %-28s seat %2d way %d %s => no seat", model, seat, way, String.join(">", trace)));
                                    STEPS.addFirst(m5 -> {
                                       clickSeat(model, seat, way + 1);
                                       return 0;
                                    });
                                    server(s3 -> {
                                       Entity e = s3.overworld().getEntity(current);
                                       if (e instanceof HumveeEntity hx) {
                                          for (HumveeRig.Door d : hx.rig().doors()) {
                                             if (hx.rig().open(d.spec().mesh())) {
                                                hx.rig().setDoor(d.spec().mesh(), false);
                                             }
                                          }
                                       }

                                       if (e instanceof Bmp2Entity b) {
                                          for (int i = 0; i < b.spec().hatches().size(); i++) {
                                             if (b.crew().open(i)) {
                                                b.crew().toggle(i);
                                             }
                                          }
                                       }
                                    });
                                    return 40;
                                 }
                              }
                           );
                           return 12;
                        };
                        STEPS.addFirst(attempt[0]);
                        STEPS.addFirst(settle);
                        return 15;
                     }
                  }
               );
               return 1;
            }
         }
      );
   }

   private static void failure(String text) {
      failures.add(text);
      note("FAIL " + text);
   }

   private static void aim(Minecraft mc, double[] c) {
      net.minecraft.world.phys.Vec3 eye = mc.player.getEyePosition();
      double dx = c[3] - eye.x;
      double dy = c[4] - eye.y;
      double dz = c[5] - eye.z;
      mc.player.setYRot((float)Math.toDegrees(Math.atan2(-dx, dz)));
      mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
      mc.player.yRotO = mc.player.getYRot();
      mc.player.xRotO = mc.player.getXRot();
   }

   private static void seatFor(String model, int seat, boolean hatch) {
      server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         Entity e = s.overworld().getEntity(current);
         boolean ok = e instanceof HumveeEntity h ? h.mount(p, seat) : e instanceof Bmp2Entity b && b.mount(p, seat);
         if (!ok) {
            throw new IllegalStateException("mount " + model + " seat " + seat);
         } else {
            if (e instanceof Bmp2Entity bx) {
               int i = bx.spec().seat(seat).hatch();
               if (bx.crew().open(i) != hatch) {
                  bx.crew().toggle(i);
               }
            }

            if (e instanceof HumveeEntity hx && hatch) {
               String panel = hx.variant().seatPanel(seat);
               if (panel != null) {
                  hx.rig().setDoor(panel, true);
               }
            }
         }
      });
   }

   private static void look(Minecraft mc, int view) {
      mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      Entity v = mc.player.getVehicle();
      if (v != null) {
         float yaw = v.getYRot() + (view == 0 ? -90 : (view == 1 ? -30 : 90));
         mc.player.setYRot(yaw);
         mc.player.setXRot(view == 1 ? -30.0F : -8.0F);
         mc.player.yRotO = yaw;
         mc.player.xRotO = mc.player.getXRot();
      }
   }

   private static void capture(Minecraft mc, String name, boolean with) {
      mc.options.hideGui = true;
      pending = with ? name : "(without)";
      shotName = with ? name : shotName;
      shotWith = with;
   }

   private static void shot(String name) {
      pending = "click:" + name;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hide(Pre<?, ?> event) {
      if (ENABLED && hideRider && event.getEntity() == Minecraft.getInstance().player) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && pending != null && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         try {
            Files.createDirectories(output().resolve("shots"));
            if (pending.startsWith("click:")) {
               NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

               try {
                  image.writeToFile(output().resolve("shots").resolve(pending.substring(6) + ".png"));
               } catch (Throwable var14) {
                  if (image != null) {
                     try {
                        image.close();
                     } catch (Throwable var12) {
                        var14.addSuppressed(var12);
                     }
                  }

                  throw var14;
               }

               if (image != null) {
                  image.close();
               }
            } else if (shotWith) {
               if (withRider != null) {
                  withRider.close();
               }

               withRider = Screenshot.takeScreenshot(mc.getMainRenderTarget());
               withRider.writeToFile(output().resolve("shots").resolve(shotName + ".png"));
            } else {
               NativeImage without = Screenshot.takeScreenshot(mc.getMainRenderTarget());

               try {
                  int differ = 0;
                  int w = Math.min(without.getWidth(), withRider.getWidth());
                  int hgt = Math.min(without.getHeight(), withRider.getHeight());

                  for (int y = 0; y < hgt; y++) {
                     for (int x = 0; x < w; x++) {
                        int a = withRider.getPixelRGBA(x, y);
                        int b = without.getPixelRGBA(x, y);
                        int d = Math.abs((a & 0xFF) - (b & 0xFF)) + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)) + Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF));
                        if (d > 30) {
                           differ++;
                        }
                     }
                  }

                  note(String.format(Locale.ROOT, "VIEW %-40s rider pixels %6d (%.2f%% of the frame)", shotName, differ, 100.0 * differ / (w * hgt)));
               } catch (Throwable var13) {
                  if (without != null) {
                     try {
                        without.close();
                     } catch (Throwable var11) {
                        var13.addSuppressed(var11);
                     }
                  }

                  throw var13;
               }

               if (without != null) {
                  without.close();
               }

               mc.options.hideGui = false;
            }
         } catch (Exception var15) {
            failure("shot " + pending + ": " + var15);
         }

         pending = null;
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
            if (!started) {
               if (mc.getOverlay() != null || IvfClientEvents.shader() == null) {
                  return;
               }

               started = true;
               script();
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (action != null && !action.isDone()) {
               return;
            }

            if (pending != null) {
               return;
            }

            if (wait > 0) {
               wait--;
               return;
            }

            SeatClientSmoke.Step step = STEPS.poll();
            if (step == null) {
               finish(mc);
               return;
            }

            wait = step.run(mc);
            if (wait < 0) {
               STEPS.addFirst(step);
               wait = 5;
            }

            if (ticks > 48000) {
               throw new IllegalStateException("seat smoke timeout");
            }
         } catch (Throwable var3) {
            var3.printStackTrace();
            failure("exception: " + var3);
            finish(mc);
         }
      }
   }

   private static void finish(Minecraft mc) {
      if (!done) {
         done = true;

         try {
            Files.createDirectories(output());
            Files.write(output().resolve("notes.txt"), notes);
            Files.writeString(
               output().resolve("result.txt"), (failures.isEmpty() ? "PASS" : "FAIL " + failures.size()) + "\n" + String.join("\n", failures) + "\n"
            );
         } catch (Exception var2) {
            var2.printStackTrace();
         }

         System.out.println("IVF SEAT SMOKE " + (failures.isEmpty() ? "PASS" : "FAIL " + failures));
         mc.stop();
      }
   }

   private interface Step {
      int run(Minecraft var1) throws Exception;
   }
}
