package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WelderService;
import ivf.forge.vehicle.Welding;
import ivf.forge.vehicle.WinterGround;
import ivf.humvee.EngineIntake;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class HydrolockGameTests {
   private static final Logger LOG = LoggerFactory.getLogger(HydrolockGameTests.class);
   private static final int POOL_HALF = 4;
   private static final int POOL_FROM = 4;
   private static final int POOL_TO = 21;
   private static final int WALL = 5;
   private static final int ICE_FROM = 10;
   private static final int ICE_TO = 34;

   private HydrolockGameTests() {
   }

   private static void pool(ServerLevel level, BlockPos p, int depth) {
      for (int x = -4; x <= 4; x++) {
         for (int z = 4; z <= 21; z++) {
            for (int y = 0; y < 6; y++) {
               level.setBlockAndUpdate(p.offset(x, y, z), y < depth ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
         }
      }
   }

   private static void walls(ServerLevel level, BlockPos p) {
      for (int y = 0; y < 7; y++) {
         for (int x = -5; x <= 5; x++) {
            level.setBlockAndUpdate(p.offset(x, y, 3), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(p.offset(x, y, 22), Blocks.STONE.defaultBlockState());
         }

         for (int z = 3; z <= 22; z++) {
            level.setBlockAndUpdate(p.offset(-5, y, z), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(p.offset(5, y, z), Blocks.STONE.defaultBlockState());
         }
      }
   }

   private static String f(String format, Object... args) {
      return String.format(Locale.ROOT, format, args);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 2400,
      batch = "ivf-hydrolock"
   )
   public static void waterOverTheIntakeHydrolocksTheEngineUntilItIsWelded(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 30, 0, false, 16);
      VehicleTestTerrain.whenReady(h, () -> {
         ServerLevel level = h.getLevel();
         walls(level, p);
         List<HumveeVariant> variants = List.of(HumveeVariant.URAL4320, HumveeVariant.M1167, HumveeVariant.M939);
         ArrayList<String> failures = new ArrayList<>();
         step(h, level, p, variants, 0, failures);
      });
   }

   private static void step(GameTestHelper h, ServerLevel level, BlockPos p, List<HumveeVariant> variants, int index, List<String> failures) {
      if (index >= variants.size()) {
         pool(level, p, 0);
         VehicleTestTerrain.release();
         if (!failures.isEmpty()) {
            h.fail(String.join("; ", failures));
         } else {
            h.succeed();
         }
      } else {
         HumveeVariant variant = variants.get(index);
         int ford = (int)Math.floor(EngineIntake.height(variant));
         int deep = (int)Math.ceil(EngineIntake.height(variant)) + 1;
         pool(level, p, 0);
         HumveeEntity v = HumveeEntity.spawn(
            level, p.getX() + 0.5, p.getY() + variant.rootGround() + 0.1, p.getZ() + 12.5, 0.0F, variant, HumveeLivery.GREEN
         );
         if (v == null) {
            failures.add(variant.id() + ": no spawn");
            h.runAfterDelay(5L, () -> step(h, level, p, variants, index + 1, failures));
         } else {
            Runnable next = () -> {
               if (!v.isRemoved()) {
                  v.discard();
               }

               h.runAfterDelay(5L, () -> step(h, level, p, variants, index + 1, failures));
            };
            h.runAfterDelay(
               60L,
               () -> guard(
                  failures,
                  next,
                  variant,
                  () -> {
                     v.rig().engine().start();
                     pool(level, p, ford);
                     h.runAfterDelay(
                        60L,
                        () -> guard(
                           failures,
                           next,
                           variant,
                           () -> {
                              check(
                                 v.rig().engine().running() && !v.hydrolocked(),
                                 f(
                                    "%s: a %d-block ford (intake depth %.2f m) must not stop the engine (running %b, hydrolocked %b)",
                                    variant.id(),
                                    ford,
                                    v.intakeDepth(),
                                    v.rig().engine().running(),
                                    v.hydrolocked()
                                 )
                              );
                              pool(level, p, deep);
                              double[] seen = new double[]{0.0, 0.0};
                              untilLocked(
                                 h,
                                 v,
                                 400,
                                 seen,
                                 () -> guard(
                                    failures,
                                    next,
                                    variant,
                                    () -> {
                                       double depth = v.intakeDepth();
                                       check(
                                          v.hydrolocked(),
                                          f("%s: water %.2f m over the intake must hydrolock the running engine within 20 s", variant.id(), depth)
                                       );
                                       check(seen[1] >= 10.0, f("%s: it drowns over some ticks, not at once (%d ticks)", variant.id(), (int)seen[1]));
                                       check(v.flooded() > 0.0, variant.id() + ": water comes into the hull too");
                                       check(!v.rig().engine().running(), variant.id() + ": the hydrolocked engine stops");
                                       check(v.damageState().broken(HumveeDamage.Part.ENGINE), variant.id() + ": the hydrolocked engine part has failed");
                                       check((v.fx() & 16) != 0, variant.id() + ": the clients are told (FX_HYDROLOCK)");
                                       CompoundTag saved = new CompoundTag();
                                       v.saveWithoutId(saved);
                                       check(saved.getBoolean("IvfHydrolock"), variant.id() + ": the hydrolock is saved with the vehicle");
                                       pool(level, p, 0);
                                       v.rig().engine().start();
                                       h.runAfterDelay(
                                          30L,
                                          () -> guard(
                                             failures,
                                             next,
                                             variant,
                                             () -> {
                                                check(!v.rig().engine().running(), variant.id() + ": a hydrolocked engine does not start again");
                                                check(v.hydrolocked(), variant.id() + ": draining the water does not mend the engine");
                                                FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "IVFHydrolock"));
                                                player.getAbilities().instabuild = false;
                                                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
                                                Vec3 anchor = HumveeInspectionLayout.anchor(variant, HumveeDamage.Part.ENGINE);
                                                Vec3 engine = anchor != null ? anchor : variant.enginePoint();
                                                BodyState root = VehicleWorld.get(level).root(v);
                                                Welding.Target first = null;

                                                for (double up = 2.4; up >= 1.2 && (first == null || first.part() != HumveeDamage.Part.ENGINE); up -= 0.3) {
                                                   aim(player, root.worldPoint(engine.add(new Vec3(0.0, up, 1.2))), root.worldPoint(engine));
                                                   first = WelderService.tick(player, level);
                                                }

                                                check(
                                                   first != null && first.part() == HumveeDamage.Part.ENGINE,
                                                   variant.id()
                                                      + ": the welder finds the engine: "
                                                      + (first == null ? "nothing" : first.zone() + "/" + first.part())
                                                );
                                                check(
                                                   "engine_hydrolock".equals(first.zone()), variant.id() + ": the welder shows the hydrolock: " + first.zone()
                                                );

                                                for (int i = 0; i < 600 && v.damageState().broken(HumveeDamage.Part.ENGINE); i++) {
                                                   WelderService.pulse(player, true);
                                                   WelderService.tick(player, level);
                                                }

                                                WelderService.pulse(player, false);
                                                check(!v.damageState().broken(HumveeDamage.Part.ENGINE), variant.id() + ": the engine is welded whole");
                                                h.runAfterDelay(
                                                   5L,
                                                   () -> guard(
                                                      failures,
                                                      next,
                                                      variant,
                                                      () -> {
                                                         check(!v.hydrolocked(), variant.id() + ": a welded engine is free of the hydrolock");
                                                         v.rig().engine().start();
                                                         h.runAfterDelay(
                                                            40L,
                                                            () -> guard(
                                                               failures,
                                                               next,
                                                               variant,
                                                               () -> {
                                                                  check(v.rig().engine().running(), variant.id() + ": the welded engine starts and runs");
                                                                  LOG.info(
                                                                     f(
                                                                        "HYDROLOCK %s: intake %.2f m, ford of %d blocks passed, %d blocks hydrolocked it, welded, runs",
                                                                        variant.id(),
                                                                        EngineIntake.height(variant),
                                                                        ford,
                                                                        deep
                                                                     )
                                                                  );
                                                                  next.run();
                                                               }
                                                            )
                                                         );
                                                      }
                                                   )
                                                );
                                             }
                                          )
                                       );
                                    }
                                 )
                              );
                           }
                        )
                     );
                  }
               )
            );
         }
      }
   }

   private static void untilLocked(GameTestHelper h, HumveeEntity v, int ticks, double[] seen, Runnable then) {
      if (!v.hydrolocked() && ticks > 0 && !v.isRemoved()) {
         seen[0] = Math.max(seen[0], v.engineWater());
         seen[1] += 5.0;
         h.runAfterDelay(5L, () -> untilLocked(h, v, ticks - 5, seen, then));
      } else {
         then.run();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1600,
      batch = "ivf-hydrolock-float"
   )
   public static void anAmphibianFloatsAndItsEngineRunsAfloat(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 30, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            walls(level, p);
            pool(level, p, 0);
            HumveeVariant variant = HumveeVariant.BTR80UP;
            HumveeEntity v = HumveeEntity.spawn(
               level, p.getX() + 0.5, p.getY() + variant.rootGround() + 0.1, p.getZ() + 12.5, 0.0F, variant, HumveeLivery.GREEN
            );
            if (v == null) {
               VehicleTestTerrain.release();
               h.fail("no spawn");
            } else {
               h.runAfterDelay(
                  60L,
                  () -> {
                     double rest = VehicleWorld.get(level).root(v).position().y();
                     pool(level, p, 5);
                     h.runAfterDelay(
                        300L,
                        () -> {
                           BodyState root = VehicleWorld.get(level).root(v);
                           double lift = root.position().y() - rest;
                           double up = root.rotation().rotate(Vec3.Y).y();

                           try {
                              check(lift > 0.6, f("the BTR floats up off the bottom: %.2f m", lift));
                              check(up > 0.9, f("upright: up %.2f", up));
                              check(v.flooded() < 0.05, f("its sealed hull stays dry: %.2f", v.flooded()));
                           } catch (GameTestAssertException var12) {
                              pool(level, p, 0);
                              v.discard();
                              VehicleTestTerrain.release();
                              h.fail(var12.getMessage());
                              return;
                           }

                           v.rig().engine().start();
                           h.runAfterDelay(
                              100L,
                              () -> {
                                 boolean ok = v.rig().engine().running() && !v.hydrolocked();
                                 LOG.info(
                                    f(
                                       "HYDROLOCK btr80up afloat: lift %.2f m, up %.2f, flooded %.3f, engine running %b, intake depth %.2f",
                                       lift,
                                       up,
                                       v.flooded(),
                                       v.rig().engine().running(),
                                       v.intakeDepth()
                                    )
                                 );
                                 pool(level, p, 0);
                                 v.discard();
                                 VehicleTestTerrain.release();
                                 if (ok) {
                                    h.succeed();
                                 } else {
                                    h.fail(
                                       f(
                                          "the engine started afloat runs (running %b, hydrolocked %b, intake depth %.2f)",
                                          v.rig().engine().running(),
                                          v.hydrolocked(),
                                          v.intakeDepth()
                                       )
                                    );
                                 }
                              }
                           );
                        }
                     );
                  }
               );
            }
         }
      );
   }

   private static void aim(ServerPlayer p, Vec3 eye, Vec3 target) {
      Vec3 d = target.subtract(eye).normalized();
      p.setPos(eye.x(), eye.y() - p.getEyeHeight(), eye.z());
      p.setYRot((float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))));
      p.setXRot((float)(-Math.toDegrees(Math.asin(d.y()))));
      p.yHeadRot = p.getYRot();
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new GameTestAssertException(what);
      }
   }

   private static void guard(List<String> failures, Runnable next, HumveeVariant variant, Runnable stage) {
      try {
         stage.run();
      } catch (GameTestAssertException var5) {
         failures.add(var5.getMessage());
         LOG.error("HYDROLOCK " + variant.id() + ": " + var5.getMessage());
         next.run();
      } catch (RuntimeException var6) {
         failures.add(variant.id() + ": " + var6);
         LOG.error("HYDROLOCK " + variant.id(), var6);
         next.run();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-winter-ice"
   )
   public static void aHeavyVehicleBreaksTheIceAndALightOneStaysOnIt(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            ArrayList<String> failures = new ArrayList<>();

            try {
               IvfSettings.get(level.getServer()).setWinterGround(true);
               WinterGround.peakPerTick = 0;

               for (int x = -6; x <= 6; x++) {
                  for (int z = -16; z <= 35; z++) {
                     for (int y = 0; y <= 2; y++) {
                        if (z < 10 || Math.abs(x) == 6 || z == 35) {
                           level.setBlock(p.offset(x, y, z), Blocks.STONE.defaultBlockState(), 2);
                        }
                     }
                  }
               }

               for (int x = -6; x <= 6; x++) {
                  for (int yx = 3; yx <= 4; yx++) {
                     level.setBlock(p.offset(x, yx, 35), Blocks.STONE.defaultBlockState(), 2);
                  }
               }

               icePool(level, p);
               int ice = count(level, p, Blocks.ICE);
               int packed = count(level, p, Blocks.PACKED_ICE);
               double[] tank = iceRun(h, level, p, "t72:t72a", 2.0, true);
               int iceAfter = count(level, p, Blocks.ICE);
               int packedAfter = count(level, p, Blocks.PACKED_ICE);
               LOG.info(
                  f(
                     "ICE t72a driven on: dropped %.2f m (lowest %.2f), ice %d -> %d, packed ice %d -> %d, water under it %b, peak %d blocks/tick",
                     tank[0],
                     tank[1],
                     ice,
                     iceAfter,
                     packed,
                     packedAfter,
                     tank[2] > 0.0,
                     WinterGround.peakPerTick
                  )
               );
               if (tank[1] < 1.5) {
                  failures.add(f("the T-72 driven onto the ice goes down: %.2f m", tank[1]));
               }

               if (ice - iceAfter < 10) {
                  failures.add("the ice under the T-72 breaks: " + ice + " -> " + iceAfter);
               }

               if (tank[2] <= 0.0) {
                  failures.add("water where the T-72 broke through");
               }

               if (packedAfter != packed) {
                  failures.add("packed ice stays: " + packed + " -> " + packedAfter);
               }

               icePool(level, p);
               double[] still = iceRun(h, level, p, "t72:t72a", 22.0, false);
               LOG.info(
                  f(
                     "ICE t72a standing: dropped %.2f m, ice %d -> %d, packed ice %d",
                     still[0],
                     ice,
                     count(level, p, Blocks.ICE),
                     count(level, p, Blocks.PACKED_ICE)
                  )
               );
               if (still[0] < 2.2) {
                  failures.add(f("the T-72 standing on the ice sinks to the bottom: %.2f m of 3", still[0]));
               }

               if (count(level, p, Blocks.PACKED_ICE) != packed) {
                  failures.add("packed ice stays under the standing T-72");
               }

               icePool(level, p);
               double[] car = iceRun(h, level, p, "humvee:m1167", 2.0, true);
               int iceCar = count(level, p, Blocks.ICE);
               LOG.info(f("ICE m1167: dropped %.2f m (lowest %.2f), ice %d -> %d", car[0], car[1], ice, iceCar));
               if (car[1] < 0.5) {
                  failures.add(f("the Humvee goes through the ice: lowest %.2f m", car[1]));
               }

               if (ice - iceCar < 6) {
                  failures.add("the ice under the Humvee breaks: " + ice + " -> " + iceCar);
               }

               icePool(level, p);
               double[] quad = iceRun(h, level, p, "quad:quad", 2.0, true);
               int iceQuad = count(level, p, Blocks.ICE);
               LOG.info(f("ICE quad: dropped %.2f m (lowest %.2f), ice %d -> %d", quad[0], quad[1], ice, iceQuad));
               if (quad[0] > 0.3 || quad[1] > 0.3) {
                  failures.add(f("the quad stays on the ice: dropped %.2f m (lowest %.2f)", quad[0], quad[1]));
               }

               if (iceQuad != ice) {
                  failures.add("the quad breaks no ice: " + ice + " -> " + iceQuad);
               }

               if (WinterGround.peakPerTick > 128) {
                  failures.add("a tick changed " + WinterGround.peakPerTick + " blocks");
               }
            } catch (RuntimeException var17) {
               failures.add(var17.toString());
               LOG.error("ICE", var17);
            } finally {
               VehicleTestTerrain.release();
            }

            if (failures.isEmpty()) {
               h.succeed();
            } else {
               h.fail(String.join("; ", failures));
            }
         }
      );
   }

   private static void icePool(ServerLevel level, BlockPos p) {
      for (int x = -5; x <= 5; x++) {
         for (int z = 10; z <= 34; z++) {
            for (int y = 0; y < 2; y++) {
               level.setBlock(p.offset(x, y, z), Blocks.WATER.defaultBlockState(), 2);
            }

            level.setBlock(p.offset(x, 2, z), (Math.abs(x) == 3 ? Blocks.PACKED_ICE : Blocks.ICE).defaultBlockState(), 2);

            for (int y = 3; y <= 5; y++) {
               level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }

   private static int count(ServerLevel level, BlockPos p, Block block) {
      int n = 0;

      for (int x = -5; x <= 5; x++) {
         for (int z = 10; z <= 34; z++) {
            if (level.getBlockState(p.offset(x, 2, z)).is(block)) {
               n++;
            }
         }
      }

      return n;
   }

   private static double[] iceRun(GameTestHelper h, ServerLevel level, BlockPos p, String id, double z, boolean drive) {
      Entity e = IvfFleetApi.spawn(level, id, null, null, p.getX() + 0.5, p.getY() + 3, p.getZ() + z, 0.0F, null);
      if (e == null) {
         throw new GameTestAssertException(id + ": no room to spawn");
      } else {
         FakePlayer driver = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-ice-" + id).getBytes()), "ivf-ice"));
         VehicleWorld manager = VehicleWorld.get(level);

         double[] var41;
         try {
            long[] seq = new long[]{1L};
            WinterGround.Footprint foot;
            Supplier<BodyState> hull;
            Supplier<BodyState> barrel;
            double mass;
            IntConsumer send;
            if (e instanceof Bmp2Entity b) {
               b.fuelTank().set(b.fuelTank().capacity());
               check(b.mount(driver, 0), id + ": the driver gets in");
               foot = WinterGround.footprint(e);
               hull = b::hullPose;
               barrel = () -> manager.physics().state(b.rig().barrel());
               mass = b.spec().mass();
               send = mode -> b.control(
                  driver, new TrackedNetwork.Controls(b.getId(), (long)(seq[0]++), mode, 0.0F, mode == 0, false, false, 0.0F, 0.0F, false)
               );
            } else {
               HumveeEntity v = (HumveeEntity)e;
               v.fuelTank().set(v.fuelTank().capacity());
               check(v.mount(driver, 0), id + ": the driver gets in");
               foot = WinterGround.footprint(e);
               hull = () -> manager.root(v);
               barrel = () -> null;
               mass = v.variant().curbMass();
               send = mode -> v.control(
                  driver, new VehicleNetwork.Controls(v.getId(), (long)(seq[0]++), mode, mode == 0 ? 1.0F : 0.0F, 0.0F, mode == 0, false, false)
               );
            }

            for (int i = 0; i < 60; i++) {
               send.accept(0);
               manager.tick();
            }

            float health0 = e instanceof Bmp2Entity b ? b.hullHealth() : ((HumveeEntity)e).hullHealth();
            double y0 = hull.get().position().y();
            double lowest = 0.0;

            for (int i = 0; i < 800; i++) {
               send.accept(drive && i < 400 ? 1 : 0);
               manager.tick();
               if (i == 199 && !drive && e instanceof Bmp2Entity bx) {
                  LOG.info(f("ICE %s standing 10 s: asleep %b", id, manager.physics().sleeping(bx.rig().hull())));
               }

               if (i >= (drive ? 0 : 200) && WinterGround.due(e, 1000 + i)) {
                  WinterGround.tick(e, foot, hull.get(), barrel.get(), mass, 1000 + i);
               }

               Vec3 pos = hull.get().position();
               lowest = Math.max(lowest, y0 - pos.y());
               if (i % 40 == 0) {
                  LOG.info(
                     f(
                        "ICE %s step %d: hull %.2f %.2f %.2f (from y %.2f), v %.2f",
                        id,
                        i,
                        pos.x() - p.getX(),
                        pos.y() - p.getY(),
                        pos.z() - p.getZ(),
                        y0 - p.getY(),
                        hull.get().linearVelocity().length()
                     )
                  );
               }

               if (i >= (drive ? 400 : 600) && hull.get().linearVelocity().length() < 0.05) {
                  break;
               }

               if (drive && pos.z() > p.getZ() + 16 && i < 400) {
                  i = 399;
               }
            }

            Vec3 end = hull.get().position();
            boolean water = level.getFluidState(BlockPos.containing(end.x(), p.getY() + 2.5, end.z())).is(FluidTags.WATER);
            float health = e instanceof Bmp2Entity bx ? bx.hullHealth() : ((HumveeEntity)e).hullHealth();
            StringBuilder row = new StringBuilder();

            for (int rz = 8; rz <= 22; rz++) {
               row.append(rz).append(":");

               for (int x = -4; x <= 4; x++) {
                  BlockState st = level.getBlockState(p.offset(x, 2, rz));
                  row.append(
                     (char)(st.is(Blocks.ICE)
                        ? 'I'
                        : (st.is(Blocks.PACKED_ICE) ? 'P' : (st.is(Blocks.WATER) ? '~' : (st.is(Blocks.STONE) ? '#' : '?'))))
                  );
               }

               row.append(' ');
            }

            Vec3 rot = hull.get().rotation().rotate(Vec3.Z);
            LOG.info(f("ICE %s rows y2 x-4..4: %s; nose %.2f %.2f %.2f", id, row, rot.x(), rot.y(), rot.z()));
            LOG.info(f("ICE %s: %s, hull health %.0f -> %.0f", id, foot, health0, health));
            var41 = new double[]{y0 - end.y(), lowest, water ? 1.0 : 0.0, health0 - health};
         } finally {
            driver.stopRiding();
            e.discard();
         }

         return var41;
      }
   }
}
