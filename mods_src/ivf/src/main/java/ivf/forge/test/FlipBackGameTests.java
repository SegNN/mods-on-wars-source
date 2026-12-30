package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.FlipBackNetwork;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleFlipJobs;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleRighting;
import ivf.humvee.bike.BikeDynamics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class FlipBackGameTests {
   private static final String BATCH = "ivf-flipback-u";
   private static final Quat ROLL = Quat.axisAngle(Vec3.Z, Math.PI);
   private static final String NL = System.lineSeparator();
   private static final long[] SEQ = new long[]{5000L};

   private FlipBackGameTests() {
   }

   private static FlipBackGameTests.Fixture fixture(GameTestHelper h, HumveeVariant variant, boolean overturned, double distance) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));
      ServerLevel level = h.getLevel();

      for (int x = -7; x <= 7; x++) {
         for (int z = -7; z <= 7; z++) {
            for (int y = 9; y >= -1; y--) {
               boolean shell = y == 9 || y == -1 || Math.abs(x) == 7 || Math.abs(z) == 7;
               level.setBlockAndUpdate(p.offset(x, y, z), (shell ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
         }
      }

      double height = overturned ? (variant.custom() ? variant.bodyMax().y() + 0.2 : 2.0) : 0.13628375;
      HumveeEntity vehicle = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + height, p.getZ() + 0.5, 0.0F, variant, HumveeLivery.GREEN, overturned ? ROLL : null
      );
      h.assertTrue(vehicle != null, "The vehicle must spawn on a clear floor");
      FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "IVFFlip" + Integer.toHexString(new Random().nextInt())));
      player.setPos(p.getX() + 0.5 + distance, p.getY(), p.getZ() + 0.5);
      return new FlipBackGameTests.Fixture(vehicle, player, p);
   }

   private static void after(GameTestHelper h, FlipBackGameTests.Fixture f, int delay, Runnable step) {
      h.runAfterDelay(delay, () -> {
         try {
            step.run();
         } catch (Error | RuntimeException var3x) {
            tidy(f);
            throw var3x;
         }
      });
   }

   private static void ensure(boolean ok, Supplier<String> message) {
      if (!ok) {
         throw new GameTestAssertException(message.get());
      }
   }

   private static void settle(GameTestHelper h, FlipBackGameTests.Fixture f, int waited, Runnable then) {
      BodyState s = VehicleWorld.get(h.getLevel()).root(f.vehicle());
      if (waited >= 40 && s.linearVelocity().length() < 0.05 && s.angularVelocity().length() < 0.05) {
         clearArena(f);
         after(h, f, 6, then);
      } else if (waited > 260) {
         throw new GameTestAssertException("The vehicle never came to rest: " + s.linearVelocity() + " " + s.angularVelocity());
      } else {
         after(h, f, 5, () -> settle(h, f, waited + 5, then));
      }
   }

   private static String why(HumveeEntity v) {
      return why(v, null);
   }

   private static String why(FlipBackGameTests.Fixture f) {
      return why(f.vehicle(), f.player()) + " blocks above the floor: " + solids(f) + "; solid points in the physics world: " + ghosts(f);
   }

   private static int clearArena(FlipBackGameTests.Fixture f) {
      Level level = f.vehicle().level();
      int removed = 0;

      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            for (int y = 0; y <= 8; y++) {
               BlockPos pos = f.origin().offset(x, y, z);
               if (!level.getBlockState(pos).isAir()) {
                  level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                  removed++;
               }
            }
         }
      }

      return removed;
   }

   private static String solids(FlipBackGameTests.Fixture f) {
      Level level = f.vehicle().level();
      int n = 0;
      int x0 = 99;
      int x1 = -99;
      int y0 = 99;
      int y1 = -99;
      int z0 = 99;
      int z1 = -99;

      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            for (int y = 0; y <= 8; y++) {
               if (!level.getBlockState(f.origin().offset(x, y, z)).isAir()) {
                  n++;
                  x0 = Math.min(x0, x);
                  x1 = Math.max(x1, x);
                  y0 = Math.min(y0, y);
                  y1 = Math.max(y1, y);
                  z0 = Math.min(z0, z);
                  z1 = Math.max(z1, z);
               }
            }
         }
      }

      return n == 0 ? "none" : n + " in x " + x0 + ".." + x1 + " y " + y0 + ".." + y1 + " z " + z0 + ".." + z1;
   }

   private static String ghosts(FlipBackGameTests.Fixture f) {
      PhysicsWorld physics = VehicleWorld.get(f.vehicle().level()).physics();
      int n = 0;
      String first = "";

      try (PhysicsWorld.GroundProbe probe = physics.groundProbe()) {
         for (double dx = -6.0; dx <= 6.0; dx += 0.5) {
            for (double dz = -6.0; dz <= 6.0; dz += 0.5) {
               for (double dy = 0.25; dy <= 3.0; dy += 0.5) {
                  Vec3 point = new Vec3(f.origin().getX() + 0.5 + dx, f.origin().getY() + dy, f.origin().getZ() + 0.5 + dz);
                  if (probe.insideTerrain(point) && n++ == 0) {
                     first = String.format(" first at %.1f %.1f %.1f (floor top y=%d)", point.x(), point.y(), point.z(), f.origin().getY());
                  }
               }
            }
         }
      }

      return n == 0 ? "none" : n + first;
   }

   private static String why(HumveeEntity v, ServerPlayer p) {
      VehicleWorld manager = VehicleWorld.find(v.level());
      HumveeRig rig = v.rig();
      return "[last end: "
         + (p == null ? "?" : VehicleFlipJobs.lastEnd(p))
         + " held="
         + (manager != null && manager.held(v))
         + " refusal="
         + rig.righting().refusal()
         + " "
         + rig.righting().describe()
         + " frozen="
         + VehicleWorld.get(v.level()).physics().frozen(rig.car().chassis())
         + " tilt="
         + String.format("%.1f", tilt(v))
         + " box="
         + v.getBoundingBox()
         + "]";
   }

   private static double tilt(HumveeEntity v) {
      return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, VehicleWorld.get(v.level()).root(v).rotation().rotate(Vec3.Y).y()))));
   }

   private static void beat(GameTestHelper h, ServerPlayer p, HumveeEntity v, boolean[] beating) {
      if (beating[0] && !v.isRemoved()) {
         VehicleFlipJobs.hold(p, v.getId());
         h.runAfterDelay(4L, () -> beat(h, p, v, beating));
      }
   }

   private static void finish(GameTestHelper h, FlipBackGameTests.Fixture f, Runnable check) {
      try {
         check.run();
         h.succeed();
      } finally {
         tidy(f);
      }
   }

   private static void tidy(FlipBackGameTests.Fixture f) {
      VehicleFlipJobs.release(f.player());
      if (!f.vehicle().isRemoved()) {
         f.vehicle().discard();
      }

      Level level = f.vehicle().level();

      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            level.setBlockAndUpdate(f.origin().offset(x, -1, z), Blocks.AIR.defaultBlockState());
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 480,
      batch = "ivf-flipback-u"
   )
   public static void holdingTenSecondsPutsAnOverturnedHumveeBackOnItsWheels(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, true, 4.0);

      try {
         settle(
            h,
            f,
            0,
            () -> {
               PhysicsWorld physics = VehicleWorld.get(h.getLevel()).physics();
               HumveeEntity v = f.vehicle();
               HumveeRig rig = v.rig();
               h.assertTrue(v.isOverturned() && tilt(v) > 150.0, "The vehicle lies on its roof: " + tilt(v));
               List<String> ids = rig.bodies().stream().map(b -> b.id()).toList();
               int physical = rig.physicalBodies().size();
               boolean[] beating = new boolean[]{true};
               beat(h, f.player(), v, beating);
               after(h, f, 100, () -> {
                  int held = VehicleFlipJobs.heldTicks(f.player());
                  ensure(held >= 97 && held <= 103, () -> "About half of the ten seconds counted: " + held + " " + why(f));
                  h.assertTrue(rig.righting().progress() > 0.45 && rig.righting().progress() < 0.55, "The turn is half way: " + rig.righting().progress());
                  h.assertTrue(tilt(v) > 20.0 && tilt(v) < 160.0, "and the vehicle stands between roof and wheels: " + tilt(v));
                  h.assertTrue(physics.frozen(rig.car().chassis()), "held kinematic while it is carried");
                  h.assertTrue(v.getPassengers().isEmpty() && rig.righting().phase() == VehicleRighting.Phase.RIGHTING, "turning");
               });
               after(
                  h,
                  f,
                  240,
                  () -> {
                     beating[0] = false;
                     finish(
                        h,
                        f,
                        () -> {
                           ensure(!VehicleFlipJobs.active(f.player()), () -> "The job ended " + why(f));
                           ensure(rig.righting().phase() == VehicleRighting.Phase.IDLE, () -> "The controller is idle again " + why(f));
                           ensure(tilt(v) < 10.0 && !v.isOverturned(), () -> "The vehicle stands on its wheels: " + tilt(v) + " " + why(f));
                           h.assertTrue(!physics.frozen(rig.car().chassis()), "and is a free physical body again");
                           h.assertTrue(
                              rig.bodies().stream().map(b -> b.id()).toList().equals(ids)
                                 && rig.physicalBodies().size() == physical
                                 && ids.stream().allMatch(physics::containsBody),
                              "this vehicle has the same bodies as before: " + physical + " free of " + ids.size()
                           );
                           h.assertTrue(Math.abs(rig.speed()) < 0.5, "and at rest: " + rig.speed());
                        }
                     );
                  }
               );
            }
         );
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 480,
      batch = "ivf-flipback-u"
   )
   public static void anOverturnedM939StandsUpToo(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M939, true, 5.0);

      try {
         settle(h, f, 0, () -> {
            HumveeEntity v = f.vehicle();
            HumveeRig rig = v.rig();
            boolean[] beating = new boolean[]{true};
            h.assertTrue(v.isOverturned(), "The truck lies on its roof: " + tilt(v));
            beat(h, f.player(), v, beating);
            after(h, f, 235, () -> {
               beating[0] = false;
               finish(h, f, () -> ensure(!VehicleFlipJobs.active(f.player()) && tilt(v) < 10.0, () -> "The truck stands on its wheels: " + why(f)));
            });
         });
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 420,
      batch = "ivf-flipback-u"
   )
   public static void lettingGoHalfwayLowersTheVehicleBackWhereItLay(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, true, 4.0);

      try {
         settle(
            h,
            f,
            0,
            () -> {
               HumveeEntity v = f.vehicle();
               HumveeRig rig = v.rig();
               BodyState start = VehicleWorld.get(h.getLevel()).root(v);
               boolean[] beating = new boolean[]{true};
               beat(h, f.player(), v, beating);
               after(h, f, 100, () -> {
                  beating[0] = false;
                  VehicleFlipJobs.release(f.player());
                  h.assertTrue(!VehicleFlipJobs.active(f.player()), "Letting go ends the job at once");
                  ensure(rig.righting().phase() == VehicleRighting.Phase.RETREATING, () -> "and the controller lowers the vehicle back: " + why(f));
               });
               after(
                  h,
                  f,
                  210,
                  () -> finish(
                     h,
                     f,
                     () -> {
                        BodyState now = VehicleWorld.get(h.getLevel()).root(v);
                        h.assertTrue(rig.righting().phase() == VehicleRighting.Phase.IDLE, "The lowering is over: " + rig.righting().phase());
                        h.assertTrue(
                           now.position().subtract(start.position()).length() < 0.05,
                           "back where it lay: " + now.position().subtract(start.position()).length() + " m"
                        );
                        h.assertTrue(
                           v.isOverturned() && Math.abs(tilt(v) - Math.toDegrees(Math.acos(start.rotation().rotate(Vec3.Y).y()))) < 2.0,
                           "and as it lay: " + tilt(v)
                        );
                        h.assertTrue(!VehicleWorld.get(h.getLevel()).physics().frozen(rig.car().chassis()), "free again");
                     }
                  )
               );
            }
         );
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 420,
      batch = "ivf-flipback-u"
   )
   public static void noHeartbeatForFourteenTicksEndsTheJob(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, true, 4.0);

      try {
         settle(h, f, 0, () -> {
            HumveeEntity v = f.vehicle();
            boolean[] beating = new boolean[]{true};
            beat(h, f.player(), v, beating);
            after(h, f, 40, () -> {
               ensure(VehicleFlipJobs.active(f.player()), () -> "Still held " + why(f));
               beating[0] = false;
            });
            after(h, f, 50, () -> ensure(VehicleFlipJobs.active(f.player()), () -> "A short gap is forgiven " + why(v)));
            after(h, f, 62, () -> finish(h, f, () -> h.assertTrue(!VehicleFlipJobs.active(f.player()), "No heartbeat for more than 14 ticks ends it")));
         });
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 420,
      batch = "ivf-flipback-u"
   )
   public static void tooFarIsRefusedAndWalkingAwayEndsTheJob(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, true, 12.0);

      try {
         settle(
            h,
            f,
            0,
            () -> {
               HumveeEntity v = f.vehicle();
               HumveeRig rig = v.rig();
               BlockPos base = f.origin();
               VehicleFlipJobs.hold(f.player(), v.getId());
               h.assertTrue(
                  !VehicleFlipJobs.active(f.player()) && rig.righting().phase() == VehicleRighting.Phase.IDLE, "Twelve metres away: refused, nothing touched"
               );
               f.player().setPos(base.getX() + 0.5 + 4.0, base.getY(), base.getZ() + 0.5);
               boolean[] beating = new boolean[]{true};
               beat(h, f.player(), v, beating);
               after(h, f, 30, () -> {
                  ensure(VehicleFlipJobs.active(f.player()), () -> "Four metres away: accepted " + why(f));
                  f.player().setPos(base.getX() + 0.5 + 14.0, base.getY(), base.getZ() + 0.5);
               });
               after(h, f, 40, () -> finish(h, f, () -> {
                  beating[0] = false;
                  h.assertTrue(!VehicleFlipJobs.active(f.player()), "Walking away ends the job");
                  h.assertTrue(rig.righting().phase() != VehicleRighting.Phase.RIGHTING, "and the vehicle is being lowered back: " + rig.righting().phase());
               }));
            }
         );
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-flipback-u"
   )
   public static void anOccupiedVehicleIsRefusedAndABoardingAttemptOnAnOverturnedOneFails(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, true, 4.0);

      try {
         settle(
            h,
            f,
            0,
            () -> {
               HumveeEntity v = f.vehicle();
               HumveeRig rig = v.rig();
               Player visitor = h.makeMockPlayer();
               InteractionResult result = v.interact(visitor, InteractionHand.MAIN_HAND);
               h.assertTrue(
                  result == InteractionResult.CONSUME && visitor.getVehicle() == null && v.getPassengers().isEmpty(),
                  "Boarding an overturned vehicle is refused: " + result
               );
               InteractionResult result2 = v.interactAt(visitor, new net.minecraft.world.phys.Vec3(0.0, 1.0, 0.0), InteractionHand.MAIN_HAND);
               h.assertTrue(result2 == InteractionResult.CONSUME && visitor.getVehicle() == null, "also from a precise click: " + result2);
               h.assertTrue(v.mount(visitor, 1), "The API still seats a passenger");
               VehicleFlipJobs.hold(f.player(), v.getId());
               h.assertTrue(!VehicleFlipJobs.active(f.player()) && rig.righting().phase() == VehicleRighting.Phase.IDLE, "An occupied vehicle is refused");
               finish(h, f, () -> {});
            }
         );
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 420,
      batch = "ivf-flipback-u"
   )
   public static void aPassengerArrivingDuringTheTurnStopsItAndTheVehicleIsLoweredBack(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, true, 4.0);

      try {
         settle(
            h,
            f,
            0,
            () -> {
               HumveeEntity v = f.vehicle();
               HumveeRig rig = v.rig();
               boolean[] beating = new boolean[]{true};
               beat(h, f.player(), v, beating);
               after(h, f, 60, () -> {
                  ensure(VehicleFlipJobs.active(f.player()), () -> "Under way " + why(f));
                  h.assertTrue(v.mount(h.makeMockPlayer(), 1), "Somebody climbs in");
               });
               after(
                  h,
                  f,
                  70,
                  () -> {
                     h.assertTrue(!VehicleFlipJobs.active(f.player()), "The job ended");
                     h.assertTrue(
                        rig.righting().phase() == VehicleRighting.Phase.RETREATING || rig.righting().phase() == VehicleRighting.Phase.IDLE,
                        "and the vehicle goes back: " + rig.righting().phase()
                     );
                  }
               );
               after(
                  h,
                  f,
                  200,
                  () -> {
                     beating[0] = false;
                     finish(
                        h,
                        f,
                        () -> h.assertTrue(
                           rig.righting().phase() == VehicleRighting.Phase.IDLE && !VehicleWorld.get(h.getLevel()).physics().frozen(rig.car().chassis()),
                           "Back down and free"
                        )
                     );
                  }
               );
            }
         );
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-flipback-u"
   )
   public static void aVehicleOnItsWheelsIsRefused(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, false, 4.0);

      try {
         settle(
            h,
            f,
            0,
            () -> {
               VehicleFlipJobs.hold(f.player(), f.vehicle().getId());
               ensure(
                  !f.vehicle().isOverturned() && !VehicleFlipJobs.active(f.player()) && f.vehicle().rig().righting().phase() == VehicleRighting.Phase.IDLE,
                  () -> "Nothing to turn " + why(f.vehicle())
               );
               finish(h, f, () -> {});
            }
         );
      } catch (Error | RuntimeException var3) {
         tidy(f);
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-flipback-u"
   )
   public static void aVehicleRemovedDuringTheTurnEndsTheJobCleanly(GameTestHelper h) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.M1167, true, 4.0);
      HumveeEntity keeper = HumveeEntity.spawn(
         h.getLevel(), f.origin().getX() + 0.5 + 4.5, f.origin().getY() + 0.036283750000000003 + 0.1, f.origin().getZ() + 0.5 - 2.0, 0.0F
      );

      try {
         h.assertTrue(keeper != null, "keeper");
         settle(
            h,
            f,
            0,
            () -> {
               HumveeEntity v = f.vehicle();
               boolean[] beating = new boolean[]{true};
               beat(h, f.player(), v, beating);
               after(h, f, 60, () -> {
                  ensure(VehicleFlipJobs.active(f.player()), () -> "Under way " + why(f));
                  v.discard();
               });
               after(
                  h,
                  f,
                  66,
                  () -> {
                     beating[0] = false;
                     h.assertTrue(!VehicleFlipJobs.active(f.player()), "The job ended when the vehicle went");
                     h.assertTrue(
                        VehicleWorld.find(h.getLevel()) != null
                           && VehicleWorld.find(h.getLevel()).contains(keeper)
                           && !VehicleWorld.find(h.getLevel()).contains(v),
                        "and the physics world holds only the other vehicle"
                     );
                  }
               );
               after(h, f, 100, () -> {
                  try {
                     h.succeed();
                  } finally {
                     keeper.discard();
                     tidy(f);
                  }
               });
            }
         );
      } catch (Error | RuntimeException var4) {
         if (keeper != null) {
            keeper.discard();
         }

         tidy(f);
         throw var4;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-flipback-u"
   )
   public static void theFlipMessagesRoundTripAndRejectNonsense(GameTestHelper h) {
      FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
      FlipBackNetwork.encodeHold(new FlipBackNetwork.Hold(1234567, true), buffer);
      FlipBackNetwork.Hold hold = FlipBackNetwork.decodeHold(buffer);
      h.assertTrue(hold.entity() == 1234567 && hold.release(), "Hold");

      for (int state = 0; state <= 3; state++) {
         FlipBackNetwork.State out = new FlipBackNetwork.State(77, state, 1000 - state, 10 - state);
         FlipBackNetwork.encodeState(out, buffer);
         h.assertTrue(FlipBackNetwork.decodeState(buffer).equals(out), "State " + state);
      }

      for (int[] bad : new int[][]{{4, 0, 0}, {0, 1001, 0}, {0, -1, 0}, {0, 0, 11}, {-1, 0, 0}}) {
         boolean rejected = false;

         try {
            new FlipBackNetwork.State(1, bad[0], bad[1], bad[2]);
         } catch (IllegalArgumentException var9) {
            rejected = true;
         }

         h.assertTrue(rejected, "Rejected: " + Arrays.toString(bad));
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 700,
      batch = "ivf-flipback-u"
   )
   public static void aPitBikeStoodUpFromItsSideKeepsItsRiderWhenHeSitsDown(GameTestHelper h) {
      flipAndSit(h, 0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 700,
      batch = "ivf-flipback-u"
   )
   public static void aPitBikeStoodUpFromItsSideKeepsItsRiderWhenHeSitsDownTwoSecondsLater(GameTestHelper h) {
      flipAndSit(h, 40);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 700,
      batch = "ivf-flipback-u"
   )
   public static void aPitBikeStoodUpFromItsSideKeepsItsRiderWhenHeSitsDownHalfASecondLater(GameTestHelper h) {
      flipAndSit(h, 10);
   }

   private static void flipAndSit(GameTestHelper h, int delay) {
      FlipBackGameTests.Fixture f = fixture(h, HumveeVariant.PITBIKE, false, 1.2);
      f.vehicle().discard();
      BlockPos p = f.origin();
      ServerLevel level = h.getLevel();
      HumveeEntity bike = HumveeEntity.spawn(
         level,
         p.getX() + 0.5,
         p.getY() + 0.9,
         p.getZ() + 0.5,
         0.0F,
         HumveeVariant.PITBIKE,
         HumveeLivery.GREEN,
         Quat.axisAngle(Vec3.Z, Math.PI / 2)
      );
      h.assertTrue(bike != null, "The pit bike must spawn on a clear floor");
      FlipBackGameTests.Fixture g = new FlipBackGameTests.Fixture(bike, f.player(), p);

      try {
         settle(h, g, 0, () -> {
            BikeDynamics bd = bike.rig().bike();
            ensure(bd.fallen() && tilt(bike) > 60.0, () -> "The bike lies on its side: tilt " + tilt(bike) + " " + bd.describe());
            boolean[] beating = new boolean[]{true};
            beat(h, g.player(), bike, beating);
            after(h, g, 4, () -> ensure(VehicleFlipJobs.active(g.player()), () -> "The hold started a job " + why(g)));
            waitForJob(h, g, beating, 0, () -> sit(h, g, 0, delay, new StringBuilder()));
         });
      } catch (Error | RuntimeException var8) {
         tidy(g);
         throw var8;
      }
   }

   private static void waitForJob(GameTestHelper h, FlipBackGameTests.Fixture f, boolean[] beating, int waited, Runnable then) {
      if (waited > 10 && !VehicleFlipJobs.active(f.player())) {
         beating[0] = false;
         then.run();
      } else if (waited > 200) {
         throw new GameTestAssertException("The flip job never ended " + why(f));
      } else {
         after(h, f, 1, () -> waitForJob(h, f, beating, waited + 1, then));
      }
   }

   private static void sit(GameTestHelper h, FlipBackGameTests.Fixture f, int tick, int delay, StringBuilder log) {
      HumveeEntity bike = f.vehicle();
      BikeDynamics bd = bike.rig().bike();
      ServerPlayer rider = f.player();
      if (bike.getPassengers().isEmpty()) {
         if (tick > 400) {
            throw new GameTestAssertException("The bike never took a rider after the flip " + bd.describe() + " tilt " + tilt(bike));
         } else if (tick >= delay && bd.acceptsRider() && !bike.isOverturned() && bike.mount(rider, 0)) {
            log.append("sat after ").append(tick).append(" ticks: ").append(bd.describe()).append(NL);
            sitWatch(h, f, 0, log, 0.0);
         } else {
            if (tick % 10 == 0) {
               log.append("waiting t")
                  .append(tick)
                  .append(' ')
                  .append(bd.describe())
                  .append(" sleeping ")
                  .append(VehicleWorld.get(f.vehicle().level()).physics().sleeping(f.vehicle().rig().car().chassis()))
                  .append(NL);
            }

            after(h, f, 1, () -> sit(h, f, tick + 1, delay, log));
         }
      }
   }

   private static void sitWatch(GameTestHelper h, FlipBackGameTests.Fixture f, int tick, StringBuilder log, double worst) {
      HumveeEntity bike = f.vehicle();
      BikeDynamics bd = bike.rig().bike();
      bike.control(f.player(), new VehicleNetwork.Controls(bike.getId(), ++SEQ[0], 0.0F, 0.0F, 0.0F, false, false, false));
      double w = Math.max(worst, Math.abs(Math.toDegrees(bd.lean())));
      if (tick % 10 == 0) {
         log.append("t")
            .append(tick)
            .append(" lean ")
            .append(String.format("%.1f", Math.toDegrees(bd.lean())))
            .append(" mode ")
            .append(bd.mode())
            .append(" fallen ")
            .append(bd.fallen())
            .append(" riders ")
            .append(bike.getPassengers().size())
            .append(NL);
      }

      if (bike.getPassengers().isEmpty() || bd.fallen() || w > 25.0) {
         String report = log + "tick " + tick + " " + bd.describe() + " tilt " + tilt(bike);
         tidy(f);
         throw new GameTestAssertException("The bike went down under its rider after the flip (worst lean " + w + "): " + NL + report);
      } else if (tick >= 100) {
         LoggerFactory.getLogger(FlipBackGameTests.class).info("pit bike flip and sit: {}{}", NL, log);
         finish(h, f, () -> {});
      } else {
         after(h, f, 1, () -> sitWatch(h, f, tick + 1, log, w));
      }
   }

   private record Fixture(HumveeEntity vehicle, ServerPlayer player, BlockPos origin) {
   }
}
