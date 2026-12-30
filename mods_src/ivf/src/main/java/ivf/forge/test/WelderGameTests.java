package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.frame.HitboxSpec;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HitMarks;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.forge.vehicle.WelderService;
import ivf.forge.vehicle.Welding;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class WelderGameTests {
   private static final Logger LOG = LoggerFactory.getLogger(WelderGameTests.class);

   private WelderGameTests() {
   }

   private static ServerPlayer welder(ServerLevel level, String name) {
      FakePlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), name));
      p.getAbilities().instabuild = false;
      p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
      return p;
   }

   private static void aim(ServerPlayer p, Vec3 eye, Vec3 target) {
      Vec3 d = target.subtract(eye).normalized();
      p.setPos(eye.x(), eye.y() - p.getEyeHeight(), eye.z());
      p.setYRot((float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))));
      p.setXRot((float)(-Math.toDegrees(Math.asin(d.y()))));
      p.yHeadRot = p.getYRot();
   }

   private static Welding.Target hold(ServerPlayer p, int ticks, BooleanSupplier done) {
      Welding.Target last = null;

      for (int i = 0; i < ticks && !done.getAsBoolean(); i++) {
         WelderService.pulse(p, true);
         last = WelderService.tick(p, (ServerLevel)p.level());
      }

      WelderService.pulse(p, false);
      return last;
   }

   private static int holdAll(ServerPlayer p, int ticks, BooleanSupplier done) {
      int welders = 1;

      for (int i = 0; i < ticks && !done.getAsBoolean(); i++) {
         if (p.getMainHandItem().isEmpty()) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
            welders++;
         }

         WelderService.pulse(p, true);
         WelderService.tick(p, (ServerLevel)p.level());
      }

      WelderService.pulse(p, false);
      return welders;
   }

   private static Welding.Target look(ServerPlayer p) {
      return WelderService.tick(p, (ServerLevel)p.level());
   }

   private static void settle(ServerLevel level, int ticks) {
      VehicleWorld w = VehicleWorld.get(level);

      for (int i = 0; i < ticks; i++) {
         w.tick();
      }
   }

   private static String f(String format, Object... args) {
      return String.format(Locale.ROOT, format, args);
   }

   private static void marks(ServerPlayer player, Entity v, Vec3[] face, Consumer<Vec3> blast, List<String> failures, String id) {
      if (face == null) {
         failures.add(id + ": no face for the hit mark");
      } else {
         blast.accept(face[0].add(face[0].subtract(face[1]).normalized().multiply(0.15)));
         HitMarks marks = ((HitMarks.Carrier)v).hitMarks();
         if (marks.isEmpty()) {
            failures.add(id + ": a burst on the hull left no mark (face " + face[0] + ", centre " + face[1] + ")");
         } else {
            HitMarks saved = new HitMarks();
            saved.load(v.saveWithoutId(new CompoundTag()));
            if (!saved.marks().equals(marks.marks())) {
               failures.add(f("%s: the save keeps %d marks of %d", id, saved.size(), marks.size()));
            }

            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            WeaponNetwork.encodeMarks(new WeaponNetwork.Marks(v.getId(), marks.marks()), buffer);
            WeaponNetwork.Marks sent = WeaponNetwork.decodeMarks(buffer);
            if (sent.entity() != v.getId() || !sent.marks().equals(marks.marks())) {
               failures.add(id + ": the marks do not come through the network message");
            }

            holdAll(player, 800, marks::isEmpty);
            if (!marks.isEmpty()) {
               failures.add(f("%s: the welder left %d marks on the whole hull", id, marks.size()));
            }
         }
      }
   }

   private static Vec3[] trackedFace(Bmp2Entity v) {
      BodyState hull = v.hullPose();
      Bmp2Rig rig = v.rig();

      for (double z : new double[]{-1.5, -0.5, 0.5, 1.5, -2.5, 2.5}) {
         for (double x : new double[]{0.0, 0.6, -0.6}) {
            TrackedBallistics.Hit near = null;

            for (TrackedBallistics.Hit hit : v.assembly().ballistics().cast(hull.worldPoint(new Vec3(x, 6.0, z)), hull.worldPoint(new Vec3(x, -1.0, z)))) {
               if (near == null || hit.fraction() < near.fraction()) {
                  near = hit;
               }
            }

            if (near != null
               && !near.startedInside()
               && !near.layer().contains("kit/")
               && (near.module() == TrackedBallistics.Module.STRUCTURE || near.module() == TrackedBallistics.Module.TURRET)
               && (near.body().equals(rig.hull()) || near.body().equals(rig.turret()))) {
               return new Vec3[]{near.point(), v.assembly().owner().physics().state(rig.hull()).centerOfMass()};
            }
         }
      }

      return null;
   }

   private static Vec3[] wheeledFace(HumveeEntity v) {
      VehicleWorld w = VehicleWorld.get(v.level());
      BodyState root = w.root(v);

      for (double y = 0.5; y <= 1.6; y += 0.1) {
         for (double z : new double[]{0.0, -0.8, 0.8, -1.6, 1.6}) {
            Vec3[] face = wheeledFace(w, v, root, 4.0, y, z);
            if (face != null) {
               return face;
            }
         }
      }

      for (double y = 0.2; y <= 1.6; y += 0.1) {
         for (double zx : new double[]{-0.4, 0.4, 1.2, 2.0, 2.4, 2.8, 3.2}) {
            for (double x : new double[]{4.0, -4.0}) {
               Vec3[] face = wheeledFace(w, v, root, x, y, zx);
               if (face != null) {
                  return face;
               }
            }
         }
      }

      return null;
   }

   private static Vec3[] wheeledFace(VehicleWorld w, HumveeEntity v, BodyState root, double x, double y, double z) {
      Vec3 a = root.worldPoint(new Vec3(x, y, z));
      Vec3 b = root.worldPoint(new Vec3(0.0, y, z));
      HumveePicker.BallisticHit near = null;

      for (HumveePicker.BallisticHit hit : w.ballistic(v, a, b)) {
         if (near == null || hit.fraction() < near.fraction()) {
            near = hit;
         }
      }

      if (!plate(near)) {
         return null;
      } else {
         Vec3 origin = near.point().add(near.point().subtract(root.centerOfMass()).normalized().multiply(0.15));
         HumveePicker.BallisticHit first = null;

         for (HumveePicker.BallisticHit hitx : w.ballistic(v, origin, root.centerOfMass())) {
            if (first == null || hitx.fraction() < first.fraction()) {
               first = hitx;
            }
         }

         return plate(first) && first.point().subtract(origin).length() <= 0.5 ? new Vec3[]{near.point(), root.centerOfMass()} : null;
      }
   }

   private static boolean plate(HumveePicker.BallisticHit hit) {
      return hit != null && (hit.part() == null || hit.part().panel()) && !hit.kit() && !hit.internal() && hit.glassPane() < 0 && !hit.startedInside();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 4000,
      batch = "ivf-welder-wheeled"
   )
   public static void welderPutsWheelsBackAndMendsHullOnEveryWheeledVehicle(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 30, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            ArrayList<String> failures = new ArrayList<>();

            try {
               for (HumveeVariant variant : HumveeVariant.values()) {
                  HumveeEntity v = null;

                  try {
                     v = HumveeEntity.spawn(
                        level,
                        p.getX() + 0.5,
                        p.getY() + Math.max(0.25, variant.rootGround() + 0.1),
                        p.getZ() + 12.5,
                        0.0F,
                        variant,
                        HumveeLivery.GREEN
                     );
                     if (v == null) {
                        failures.add(variant.id() + ": no spawn");
                     } else {
                        settle(level, 60);
                        VehicleWorld w = VehicleWorld.get(level);
                        HumveeDamage.Part wheel = null;

                        for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
                           if (part.wheel() && HumveeInspectionLayout.anchor(variant, part) != null) {
                              wheel = part;
                              break;
                           }
                        }

                        if (wheel == null) {
                           failures.add(variant.id() + ": no wheel");
                        } else {
                           Vec3 hub = HumveeInspectionLayout.anchor(variant, wheel);
                           v.damagePart(wheel, wheel.failureJoules * 1.5, level.damageSources().generic());
                           settle(level, 20);
                           if (!v.damageState().broken(wheel)) {
                              failures.add(variant.id() + ": the wheel did not come off");
                           } else {
                              BodyState root = w.root(v);
                              int side = hub.x() >= 0.0 ? 1 : -1;
                              Vec3 at = root.worldPoint(hub);
                              Vec3 out = root.rotation().rotate(new Vec3(side, 0.0, 0.0));
                              out = new Vec3(out.x(), 0.0, out.z()).normalized();
                              ServerPlayer player = welder(level, "IVFWelder");
                              Vec3 eye = at.add(out.multiply(2.6)).add(new Vec3(0.0, 0.4, 0.0));
                              aim(player, eye, at);
                              Welding.Target first = look(player);
                              if (first != null && "wheel".equals(first.zone()) && first.part() == wheel) {
                                 HumveeDamage.Part part = wheel;
                                 var veh = v;
                                 hold(player, 260, () -> !veh.damageState().broken(part));
                                 if (v.damageState().broken(wheel)) {
                                    failures.add(variant.id() + ": the wheel was not welded back");
                                 } else if (v.rig().car().wheels().stream().noneMatch(x -> x.definition().id().equals(part.id))) {
                                    failures.add(variant.id() + ": no wheel body after the weld");
                                 } else {
                                    int used = player.getMainHandItem().getDamageValue();
                                    if (used < 150 || used > 170) {
                                       failures.add(f("%s: the wheel cost %d ticks of charge", variant.id(), used));
                                    }

                                    settle(level, 10);
                                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
                                    v.applyWeaponDamage(100.0F, level.damageSources().generic());
                                    root = w.root(v);
                                    Welding.Target hull = null;

                                    for (double y = 1.1; y >= 0.2 && hull == null; y -= 0.1) {
                                       aim(player, root.worldPoint(new Vec3(3.2, y + 0.1, 0.0)), root.worldPoint(new Vec3(0.0, y, 0.0)));
                                       hull = look(player);
                                    }

                                    if (hull == null) {
                                       failures.add(variant.id() + ": nothing found aiming at the side");
                                    } else {
                                       if (!"hull".equals(hull.zone()) && hull.damaged()) {
                                          hold(player, 400, () -> {
                                             Welding.Target t = look(player);
                                             return t == null || "hull".equals(t.zone());
                                          });
                                          hull = look(player);
                                       }

                                       if (hull != null && "hull".equals(hull.zone())) {
                                          hold(player, 600, () -> veh.hullHealth() >= 400.0F);
                                          if (v.hullHealth() < 400.0F) {
                                             failures.add(f("%s: hull %.0f after welding", variant.id(), v.hullHealth()));
                                          }

                                          Vec3[] hullFace = wheeledFace(v);
                                          marks(
                                             player,
                                             v,
                                             hullFace,
                                             o -> BallisticDamage.blast(veh, o, 2500.0, level.damageSources().generic(), 0.5),
                                             failures,
                                             variant.id()
                                          );
                                          LOG.info(
                                             f(
                                                "WELDER %s: %s back on, hull %.0f, charge used %d",
                                                variant.id(),
                                                wheel,
                                                v.hullHealth(),
                                                player.getMainHandItem().getDamageValue()
                                             )
                                          );
                                       } else {
                                          failures.add(variant.id() + ": the side is not the hull: " + (hull == null ? "nothing" : hull.zone()));
                                       }
                                    }
                                 }
                              } else {
                                 failures.add(
                                    f(
                                       "%s: aimed at the hub of %s (%.2f m above the ground), found %s",
                                       variant.id(),
                                       wheel,
                                       at.y() - p.getY(),
                                       first == null ? "nothing" : first.zone() + "/" + first.part()
                                    )
                                 );
                              }
                           }
                        }
                     }
                  } catch (Error | RuntimeException var33) {
                     failures.add(variant.id() + ": " + var33);
                     LOG.error("WELDER " + variant.id(), var33);
                  } finally {
                     if (v != null) {
                        v.discard();
                     }

                     settle(level, 2);
                  }
               }

               if (!failures.isEmpty()) {
                  throw new GameTestAssertException(String.join("; ", failures));
               }

               h.succeed();
            } finally {
               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 4000,
      batch = "ivf-welder-tracked"
   )
   public static void welderMendsTracksAndHullOnEveryTrackedVehicle(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 30, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            ArrayList<String> failures = new ArrayList<>();

            try {
               for (TrackedSpec spec : TrackedSpec.all()) {
                  Bmp2Entity v = null;

                  try {
                     v = Bmp2Entity.spawn(level, p.getX() + 0.5, p.getY() + 0.05, p.getZ() + 12.5, 0.0F, spec);
                     if (v == null) {
                        failures.add(spec.entityId() + ": no spawn");
                     } else {
                        settle(level, 60);
                        TrackedBallistics.Module module = TrackedBallistics.Module.LEFT_TRACK;
                        v.damageModule(module, TrackedBallistics.threshold(spec, module) * 1.5);
                        if ((v.damageMask() & TrackedBallistics.bit(module)) == 0) {
                           failures.add(spec.entityId() + ": the track did not fail");
                        } else {
                           BodyState hull = v.hullPose();
                           double half = spec.size()[0] / 2.0;
                           Vec3 eye = null;
                           Vec3 at = null;

                           label364:
                           for (int s = -1; s <= 1; s += 2) {
                              for (double y = 0.2; y <= 1.4; y += 0.1) {
                                 for (double z = -1.0; z <= 1.0; z += 0.5) {
                                    Vec3 a = hull.worldPoint(new Vec3(s * (half + 2.5), y, z));
                                    Vec3 b = hull.worldPoint(new Vec3(0.0, y, z));
                                    List<TrackedBallistics.Hit> hits = v.assembly().ballistics().cast(a, b);
                                    if (!hits.isEmpty() && hits.get(0).module() == module) {
                                       eye = a;
                                       at = b;
                                       break label364;
                                    }
                                 }
                              }
                           }

                           if (eye == null) {
                              failures.add(spec.entityId() + ": no line meets the left track");
                           } else {
                              ServerPlayer player = welder(level, "IVFWelder");
                              aim(player, eye, at);
                              Welding.Target first = look(player);
                              if (first != null && first.part() == module) {
                                 var veh = v;
                                 hold(player, 620, () -> (veh.damageMask() & TrackedBallistics.bit(module)) == 0);
                                 if ((v.damageMask() & TrackedBallistics.bit(module)) == 0 && !(v.moduleDamage(module) > 0.0)) {
                                    v.applyHullDamage(v.maxHull() * 0.3F, level.damageSources().generic());
                                    hull = v.hullPose();
                                    aim(player, hull.worldPoint(new Vec3(0.0, spec.size()[1] + 2.2, -1.5)), hull.worldPoint(new Vec3(0.0, 0.0, -1.5)));
                                    Welding.Target top = look(player);
                                    if (top == null) {
                                       failures.add(spec.entityId() + ": nothing found aiming at the deck");
                                    } else {
                                       player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
                                       int welders = holdAll(player, 4000, () -> veh.hullHealth() >= veh.maxHull());
                                       int expected = (int)Math.ceil(12.0 * v.maxHull() / 400.0 * 20.0 / 600.0 - 1.0E-6);
                                       if (v.hullHealth() < v.maxHull()) {
                                          failures.add(
                                             f("%s: hull %.0f of %.0f after welding (aimed at %s)", spec.entityId(), v.hullHealth(), v.maxHull(), top.zone())
                                          );
                                       }

                                       if (welders != expected) {
                                          failures.add(f("%s: a third of the hull took %d welders, not %d", spec.entityId(), welders, expected));
                                       }

                                       Vec3[] deck = trackedFace(v);
                                       marks(
                                          player, v, deck, o -> TrackedBallistics.blast(veh, o, 2500.0, level.damageSources().generic()), failures, spec.entityId()
                                       );
                                       LOG.info(
                                          f("WELDER %s: track welded, hull %.0f / %.0f with %d welders", spec.entityId(), v.hullHealth(), v.maxHull(), welders)
                                       );
                                    }
                                 } else {
                                    failures.add(spec.entityId() + ": the track was not welded");
                                 }
                              } else {
                                 failures.add(
                                    f("%s: aimed at the left track, found %s", spec.entityId(), first == null ? "nothing" : first.zone() + "/" + first.part())
                                 );
                              }
                           }
                        }
                     }
                  } catch (Error | RuntimeException var29) {
                     failures.add(spec.entityId() + ": " + var29);
                     LOG.error("WELDER " + spec.entityId(), var29);
                  } finally {
                     if (v != null) {
                        v.discard();
                     }

                     settle(level, 2);
                  }
               }

               if (!failures.isEmpty()) {
                  throw new GameTestAssertException(String.join("; ", failures));
               }

               h.succeed();
            } finally {
               VehicleTestTerrain.release();
            }
         }
      );
   }

   private static Vec3 regionPoint(AircraftEntity e, Predicate<String> wanted, boolean side) {
      Map<String, BodyState> poses = VehicleWorld.get(e.level()).physics().snapshot().bodies();
      BodyState root = poses.get(e.assembly().binding().root().id());

      for (double x = side ? 1.4 : 1.6; x <= (side ? 2.9 : 4.5); x += side ? 0.1 : 0.2) {
         for (double z = -3.0; z <= 2.0; z += 0.25) {
            Vec3 a = root.worldPoint(side ? new Vec3(6.0, x, z) : new Vec3(x, 6.0, z));
            Vec3 b = root.worldPoint(side ? new Vec3(0.0, x, z) : new Vec3(x, -1.0, z));
            AircraftHitboxes.Hit hit = AircraftHitboxes.cast(e, poses, 1.0, a, b, r -> r.kind() != HitboxSpec.Kind.SEAT);
            if (hit != null && wanted.test(hit.region().id())) {
               return root.rotation().conjugate().rotate(hit.point().subtract(root.position()));
            }
         }
      }

      return null;
   }

   private static <T extends AircraftEntity> T rebuilt(ServerLevel level, Class<T> type, BlockPos p) {
      List<T> found = level.getEntitiesOfClass(type, new AABB(p).inflate(30.0), x -> !x.isRemoved());
      return found.isEmpty() ? null : found.get(0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-welder-su25"
   )
   public static void welderPutsTheSu25WingBackOn(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25");
               }

               settle(level, 60);
               Vec3 local = regionPoint(e, "wing_left"::equals, false);
               if (local == null) {
                  throw new GameTestAssertException("no point on the left wing");
               }

               e.damage().strike("wing_left", 160.0, level.damageSources().generic());
               settle(level, 40);
               h.assertTrue(e.damage().model().tornOff(Su25Part.WING_LEFT), "the left wing is torn off");
               h.assertTrue(!e.wreckStage().destroyed(), "standing, the aircraft is no wreck: " + e.wreckStage());
               BodyState root = VehicleWorld.get(level).physics().state(e.assembly().binding().root());
               ServerPlayer player = welder(level, "IVFWelder");
               aim(player, root.worldPoint(local.add(new Vec3(0.0, 2.6, 0.3))), root.worldPoint(local));
               Welding.Target first = look(player);
               h.assertTrue(
                  first != null && "wing_left".equals(first.part()) && first.health() == 0.0,
                  "aimed where the wing joined, the welder finds it: " + (first == null ? "nothing" : first.zone() + "/" + first.part() + " " + first.health())
               );
               hold(player, 600, () -> {
                  Su25Entity ax = rebuilt(level, Su25Entity.class, p);
                  return ax != null && !ax.damage().model().tornOff(Su25Part.WING_LEFT);
               });
               e = rebuilt(level, Su25Entity.class, p);
               h.assertTrue(
                  e != null && !e.damage().model().tornOff(Su25Part.WING_LEFT) && e.damage().model().damage("wing_left") == 0.0, "the wing is back and whole"
               );
               settle(level, 40);
               h.assertTrue(!e.assembly().aircraft().airframe().broken(Su25Part.WING_LEFT), "the airframe has its wing");
               BodyState wing = VehicleWorld.get(level)
                  .physics()
                  .state(e.assembly().bodies().stream().filter(b -> b.id().endsWith("/wing_left")).findFirst().orElseThrow());
               BodyState fuselage = VehicleWorld.get(level).physics().state(e.assembly().binding().root());
               h.assertTrue(
                  wing.position().subtract(fuselage.position()).length() < 0.05,
                  "the wing's body sits on the fuselage: " + wing.position().subtract(fuselage.position()).length()
               );
               LOG.info(f("WELDER su25: wing back on, charge used %d", player.getMainHandItem().getDamageValue()));
               h.succeed();
            } finally {
               Su25Entity a = rebuilt(level, Su25Entity.class, p);
               if (a != null) {
                  a.discard();
               }

               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-welder-ah1z"
   )
   public static void welderPutsTheAh1zWingBackOn(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Ah1zEntity e = null;

            try {
               e = Ah1zEntity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no AH-1Z");
               }

               settle(level, 60);
               Vec3 local = regionPoint(e, id -> Ah1zDamageModel.component(id) == Ah1zDamageModel.System.WING_LEFT, true);
               if (local == null) {
                  throw new GameTestAssertException("no point on the left wing");
               }

               Ah1zDamageModel model = e.damage().model();
               model.set(Ah1zDamageModel.System.WING_LEFT, Ah1zDamageModel.System.WING_LEFT.reserve);
               e.damage().apply();
               settle(level, 40);
               h.assertTrue(model.failed(Ah1zDamageModel.System.WING_LEFT) && !e.wrecked(), "the left wing is off, the helicopter no wreck");
               BodyState root = VehicleWorld.get(level).physics().state(e.assembly().binding().root());
               ServerPlayer player = welder(level, "IVFWelder");
               aim(player, root.worldPoint(local.add(new Vec3(2.6, 0.2, 0.0))), root.worldPoint(local));
               Welding.Target first = look(player);
               h.assertTrue(
                  first != null && first.part() == Ah1zDamageModel.System.WING_LEFT,
                  "aimed where the wing joined, the welder finds it: " + (first == null ? "nothing" : first.zone() + "/" + first.part())
               );
               hold(player, 600, () -> {
                  Ah1zEntity ax = rebuilt(level, Ah1zEntity.class, p);
                  return ax != null && !ax.damage().model().failed(Ah1zDamageModel.System.WING_LEFT);
               });
               e = rebuilt(level, Ah1zEntity.class, p);
               h.assertTrue(e != null && e.damage().model().damage(Ah1zDamageModel.System.WING_LEFT) == 0.0, "the wing is back and whole");
               LOG.info(f("WELDER ah1z: wing back on, charge used %d", player.getMainHandItem().getDamageValue()));
               h.succeed();
            } finally {
               Ah1zEntity a = rebuilt(level, Ah1zEntity.class, p);
               if (a != null) {
                  a.discard();
               }

               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-welder-balance"
   )
   public static void oneWelderPutsThreeWheelsBackNotFour(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 30, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            HumveeEntity v = null;

            try {
               v = HumveeEntity.spawn(
                  level,
                  p.getX() + 0.5,
                  p.getY() + 0.036283750000000003 + 0.04,
                  p.getZ() + 12.5,
                  0.0F,
                  HumveeVariant.M1114_M2,
                  HumveeLivery.GREEN
               );
               h.assertTrue(v != null, "spawn");
               settle(level, 60);
               VehicleWorld w = VehicleWorld.get(level);
               List<HumveeDamage.Part> wheels = List.of(
                  HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.LEFT_REAR, HumveeDamage.Part.RIGHT_FRONT, HumveeDamage.Part.RIGHT_REAR
               );

               for (HumveeDamage.Part part : wheels) {
                  v.damagePart(part, part.failureJoules * 1.5, level.damageSources().generic());
               }

               settle(level, 20);
               ServerPlayer player = welder(level, "IVFWelder");
               int back = 0;
               HumveeEntity car = v;

               for (HumveeDamage.Part part : wheels) {
                  if (player.getMainHandItem().isEmpty()) {
                     break;
                  }

                  BodyState root = w.root(v);
                  Vec3 hub = HumveeInspectionLayout.anchor(v.variant(), part);
                  int side = hub.x() >= 0.0 ? 1 : -1;
                  aim(player, root.worldPoint(hub.add(new Vec3(side * 2.6, 0.4, 0.0))), root.worldPoint(hub));
                  hold(player, 400, () -> !car.damageState().broken(part) || player.getMainHandItem().isEmpty());
                  if (!v.damageState().broken(part)) {
                     back++;
                  }
               }

               h.assertTrue(player.getMainHandItem().isEmpty(), "the welder is used up");
               h.assertTrue(back == 3, "one welder puts back three wheels, not " + back);
               player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
               HumveeDamage.Part last = wheels.get(3);
               BodyState root = w.root(v);
               Vec3 hub = HumveeInspectionLayout.anchor(v.variant(), last);
               int side = hub.x() >= 0.0 ? 1 : -1;
               aim(player, root.worldPoint(hub.add(new Vec3(side * 2.6, 0.4, 0.0))), root.worldPoint(hub));
               hold(player, 200, () -> !car.damageState().broken(last));
               int used = player.getMainHandItem().getDamageValue();
               h.assertTrue(
                  !v.damageState().broken(last) && used >= 35 && used <= 45,
                  "the fourth wheel was three quarters done: the second welder finished it with " + used + " ticks"
               );
               v.applyWeaponDamage(399.0F, level.damageSources().generic());
               player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
               root = w.root(v);
               Welding.Target hull = null;

               for (double y = 1.1; y >= 0.2 && hull == null; y -= 0.1) {
                  aim(player, root.worldPoint(new Vec3(3.2, y + 0.1, 0.0)), root.worldPoint(new Vec3(0.0, y, 0.0)));
                  hull = look(player);
               }

               h.assertTrue(hull != null && "hull".equals(hull.zone()), "aimed at the hull");
               int welders = holdAll(player, 1000, () -> car.hullHealth() >= 400.0F);
               h.assertTrue(
                  welders == 1 && player.getMainHandItem().getDamageValue() >= 595,
                  "a hull from nothing takes one whole welder: " + welders + " welders, " + player.getMainHandItem().getDamageValue()
               );
               LOG.info(
                  f(
                     "WELDER balance: one welder put back %d wheels; the fourth took %d ticks of a second; a hull from nothing took %d welder(s)",
                     back,
                     used,
                     welders
                  )
               );
               h.succeed();
            } finally {
               if (v != null) {
                  v.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-welder-zu23"
   )
   public static void welderMendsTheZu23AndIsUsedUp(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 20, 0, false, 8);
      VehicleTestTerrain.whenReady(h, () -> {
         ServerLevel level = h.getLevel();
         Zu23Entity gun = new Zu23Entity((EntityType<? extends Zu23Entity>)LauncherRegistry.ZU23_ENTITY.get(), level);

         try {
            gun.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 8.5);
            level.addFreshEntity(gun);
            gun.hurt(level.damageSources().explosion(null, null), 60.0F);
            float hurt = gun.health();
            h.assertTrue(hurt < 160.0F, "the mount is hurt");
            net.minecraft.world.phys.Vec3 c = gun.getBoundingBox().getCenter();
            ServerPlayer player = welder(level, "IVFWelder");
            aim(player, new Vec3(c.x + 2.5, c.y + 0.5, c.z), new Vec3(c.x, c.y, c.z));
            Welding.Target first = look(player);
            h.assertTrue(first != null && first.vehicle() == gun, "the welder is on the mount");
            player.getMainHandItem().setDamageValue(590);
            hold(player, 40, () -> player.getMainHandItem().isEmpty());
            h.assertTrue(player.getMainHandItem().isEmpty(), "the welder used up is gone");
            float after = gun.health();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WELDER.get()));
            hold(player, 400, () -> gun.health() >= 160.0F);
            h.assertTrue(gun.health() >= 160.0F && after > hurt, "welded whole: " + hurt + " -> " + after + " -> " + gun.health());
            h.succeed();
         } finally {
            gun.discard();
            VehicleTestTerrain.release();
         }
      });
   }
}
