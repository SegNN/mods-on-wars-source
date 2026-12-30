package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.client.rope.TowRopeRenderer;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TowRopes;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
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
public final class TowRopeClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.towSmoke");
   private static final String HUMVEE = "humvee:m1167";
   private static final String BMP2 = "bmp2:bmp2";
   private static int stage;
   private static int ticks;
   private static int since;
   private static int ground;
   private static boolean done;
   private static String pending;
   private static final UUID[] ids = new UUID[6];
   private static CompletableFuture<Void> action;
   private static final List<String> notes = new ArrayList<>();

   private TowRopeClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.towReport"));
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
      System.out.println("IVF TOW stage=" + s);
   }

   private static Entity client(UUID id) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && id != null) {
         for (Entity e : level.entitiesForRendering()) {
            if (e.getUUID().equals(id)) {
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
      System.out.println("IVF TOW " + line);
   }

   private static void watch(UUID lead, UUID towed, double distance) {
      Minecraft mc = Minecraft.getInstance();
      Entity a = client(lead);
      Entity b = client(towed);
      if (a != null && b != null && mc.player != null) {
         double mx = (a.getX() + b.getX()) * 0.5;
         double my = (a.getY() + b.getY()) * 0.5 + 0.8;
         double mz = (a.getZ() + b.getZ()) * 0.5;
         double x = mx + distance;
         double y = my + distance * 0.32 + 0.6;
         double z = mz - distance * 0.25;
         double dx = mx - x;
         double dy = my - (y + 1.62);
         double dz = mz - z;
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
         mc.player.moveTo(x, y, z, yaw, pitch);
         mc.player.setDeltaMovement(Vec3.ZERO);
      }
   }

   private static void spawnBot(MinecraftServer s, int vehicle, int bot) {
      ServerLevel level = s.overworld();
      Entity v = level.getEntity(ids[vehicle]);
      Husk husk = (Husk)EntityType.HUSK.create(level);
      husk.moveTo(v.getX(), v.getY(), v.getZ(), 0.0F, 0.0F);
      husk.setNoAi(true);
      husk.setPersistenceRequired();
      level.addFreshEntity(husk);
      IvfFleetApi.setFuel(v, 1.0);
      if (!IvfFleetApi.seatBot(v, husk, 0)) {
         throw new IllegalStateException("No bot at the wheel of " + IvfFleetApi.modelId(v));
      } else {
         ids[bot] = husk.getUUID();
      }
   }

   private static void drive(double throttle, double brake) {
      server(s -> {
         for (int i : new int[]{0, 2}) {
            Entity v = s.overworld().getEntity(ids[i]);
            if (v != null) {
               IvfFleetApi.driveBot(v, throttle, 0.0, brake, false);
            }
         }
      });
   }

   private static void measure(String when) {
      server(
         s -> {
            ServerLevel level = s.overworld();

            for (int i : new int[]{0, 2}) {
               Entity lead = level.getEntity(ids[i]);
               Entity towed = level.getEntity(ids[i + 1]);
               note(
                  String.format(
                     Locale.ROOT,
                     "%s %s: rope live %s, hooks %.2f m apart, lead %.2f m/s, towed %.2f m/s, towed at z %.1f",
                     when,
                     IvfFleetApi.modelId(lead),
                     TowRopes.live(lead),
                     TowRopes.span(lead),
                     IvfFleetApi.speed(lead),
                     IvfFleetApi.speed(towed),
                     towed.getZ()
                  )
               );
               VehicleWorld vw = VehicleWorld.get(level);
               note(
                  String.format(
                     Locale.ROOT,
                     "  server tick %d, paused %s, lead at %.2f %.2f %.2f riders %s, lead asleep %s, towed asleep %s",
                     level.getGameTime(),
                     Minecraft.getInstance().isPaused(),
                     lead.getX(),
                     lead.getY(),
                     lead.getZ(),
                     lead.getPassengers(),
                     lead instanceof HumveeEntity h && vw.dormantForTests(h),
                     towed instanceof HumveeEntity h2 && vw.dormantForTests(h2)
                  )
               );
            }
         }
      );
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

            if (ticks > 9000 || stage > 0 && ticks - since > 1500) {
               throw new IllegalStateException("Tow smoke timeout, stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(8);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.hideGui = true;
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF tow rope acceptance", GameType.CREATIVE, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-tow-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(5454L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();
                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "gamerule doWeatherCycle false");
                  ServerPlayer p = player(s);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  p.teleportTo(level, 12.0, ground + 6, 0.0, 0.0F, 30.0F);

                  for (int x = -2; x <= 3; x++) {
                     for (int z = -2; z <= 8; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  double gap = 3.2;
                  double hl = IvfFleetApi.size("humvee:m1167")[2] / 2.0;
                  double bl = IvfFleetApi.size("bmp2:bmp2")[2] / 2.0;
                  Entity a = IvfFleetApi.spawn(level, "humvee:m1167", null, null, 0.5, ground, 30.5, 0.0F, null);
                  Entity at = IvfFleetApi.spawn(level, "humvee:m1167", null, null, 0.5, ground, 30.5 - hl - gap - hl, 0.0F, null);
                  Entity b = IvfFleetApi.spawn(level, "bmp2:bmp2", null, null, 24.5, ground, 30.5, 0.0F, null);
                  Entity bt = IvfFleetApi.spawn(level, "humvee:m1167", null, null, 24.5, ground, 30.5 - bl - gap - hl, 0.0F, null);
                  if (a != null && at != null && b != null && bt != null) {
                     ids[0] = a.getUUID();
                     ids[1] = at.getUUID();
                     ids[2] = b.getUUID();
                     ids[3] = bt.getUUID();
                  } else {
                     throw new IllegalStateException("No room for the vehicles: " + a + " " + at + " " + b + " " + bt);
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - since > 40) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int i : new int[]{0, 2}) {
                     Entity lead = level.getEntity(ids[i]);
                     Entity towed = level.getEntity(ids[i + 1]);
                     String no = TowRopes.link(lead, TowRopes.sideToward(lead, towed), towed, TowRopes.sideToward(towed, lead));
                     if (no != null) {
                        throw new IllegalStateException("The rope did not go on " + IvfFleetApi.modelId(lead) + ": " + no);
                     }
                  }
               });
               next(3);
            } else if (stage == 3 && action.isDone()) {
               watch(ids[0], ids[1], 8.5);
               if (ticks - since > 60) {
                  if (TowRopeRenderer.count() != 2) {
                     throw new IllegalStateException("The client knows " + TowRopeRenderer.count() + " ropes, not 2");
                  }

                  for (int i = 0; i < 4; i++) {
                     if (!TowRopes.roped(client(ids[i]))) {
                        throw new IllegalStateException("The client does not know vehicle " + i + " is on a rope");
                     }
                  }

                  note("client: 2 ropes known, all four vehicles roped (no client prediction for them)");
                  measure("parked");
                  pending = "tow-humvee-slack";
                  next(4);
               }
            } else if (stage == 4 && pending == null && action.isDone()) {
               server(s -> {
                  spawnBot(s, 0, 4);
                  spawnBot(s, 2, 5);
               });
               next(5);
            } else if (stage == 5 && action.isDone()) {
               int t = ticks - since;
               if (t % 5 == 0) {
                  drive(0.45, 0.0);
               }

               if (t <= 75) {
                  watch(ids[0], ids[1], 9.0);
               } else {
                  watch(ids[2], ids[3], 10.5);
               }

               if (t == 70) {
                  measure("pulling");
                  pending = "tow-humvee-pull";
               }

               if (t == 120) {
                  pending = "tow-bmp2-pull";
                  measure("pulling later");
                  next(6);
               }
            } else if (stage == 6 && pending == null) {
               int tx = ticks - since;
               if (tx % 5 == 0) {
                  drive(0.0, 1.0);
               }

               watch(ids[2], ids[3], 10.5);
               if (tx >= 70) {
                  measure("braked");
                  server(s -> {
                     ServerPlayer p = player(s);
                     p.teleportTo(s.overworld(), 700.0, ground + 20, 0.0, 0.0F, 0.0F);
                  });
                  next(7);
               }
            } else if (stage == 7 && action.isDone() && ticks - since > 100) {
               note("far away: the client keeps " + TowRopeRenderer.count() + " ropes");
               if (TowRopeRenderer.count() != 0) {
                  throw new IllegalStateException("Out of sight the client still has " + TowRopeRenderer.count() + " ropes");
               }

               server(s -> {
                  ServerLevel level = s.overworld();
                  Entity a = level.getEntity(ids[0]);
                  ServerPlayer p = player(s);
                  p.teleportTo(level, a.getX() + 9.0, a.getY() + 4.0, a.getZ() - 4.0, 0.0F, 0.0F);
               });
               next(8);
            } else if (stage == 8 && action.isDone()) {
               watch(ids[0], ids[1], 8.5);
               if (ticks - since > 80) {
                  note("back: the client was told of " + TowRopeRenderer.count() + " ropes again");
                  if (TowRopeRenderer.count() != 2) {
                     throw new IllegalStateException("Back in sight the client has " + TowRopeRenderer.count() + " ropes, not 2");
                  }

                  pending = "tow-rejoin";
                  next(9);
               }
            } else if (stage == 9 && pending == null) {
               CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
               boolean listed = ((CreativeModeTab)VehicleRegistry.TAB.get()).getDisplayItems().stream().anyMatch(VehicleRegistry::isTowRope);
               note("IVF creative tab lists the rope: " + listed);
               if (!listed) {
                  throw new IllegalStateException("The rope is not in the IVF creative tab");
               }

               server(s -> {
                  ServerPlayer p = player(s);
                  p.getInventory().selected = 0;
                  p.getInventory().setItem(0, new ItemStack((ItemLike)VehicleRegistry.TOW_ROPE.get(), 3));
               });
               mc.options.hideGui = false;
               next(10);
            } else if (stage == 10 && action.isDone()) {
               watch(ids[0], ids[1], 6.0);
               if (ticks - since > 30) {
                  pending = "tow-item";
                  next(11);
               }
            } else if (stage == 11 && pending == null) {
               server(s -> {
                  for (int ix : new int[]{0, 2}) {
                     TowRopes.unlink(s.overworld().getEntity(ids[ix]));
                  }
               });
               next(12);
            } else if (stage == 12 && action.isDone()) {
               watch(ids[2], ids[3], 7.0);
               if (ticks - since > 30) {
                  note("marks: " + TowRopeRenderer.marked());
                  if (TowRopeRenderer.marked() < 1) {
                     throw new IllegalStateException("No hook place is marked");
                  }

                  pending = "tow-marks";
                  next(13);
               }
            } else if (stage == 13 && pending == null) {
               if (ticks - since == 12) {
                  server(s -> TowRopes.use(player(s), s.overworld().getEntity(ids[3]), true));
               }

               watch(ids[2], ids[3], 3.0);
               if (ticks - since > 30) {
                  if (TowRopes.clientFirst() == null) {
                     throw new IllegalStateException("The client was not told of the first hook");
                  }

                  pending = "tow-marks-first";
                  next(14);
               }
            } else if (stage == 14 && pending == null) {
               finish("PASS", mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " stage=" + stage, mc);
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

            note("shot: " + pending);
            pending = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF TOW " + result);
      mc.stop();
   }
}
