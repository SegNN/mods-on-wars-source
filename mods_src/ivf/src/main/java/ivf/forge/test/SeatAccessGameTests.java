package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.ForgeGeometry;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Interaction;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleInteraction;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.SeatApproaches;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.tracks.Bmp2Boarding;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class SeatAccessGameTests {
   private SeatAccessGameTests() {
   }

   private static Player survivor(GameTestHelper h) {
      return new Player(h.getLevel(), BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "ivf-seat-audit")) {
         public boolean isSpectator() {
            return false;
         }

         public boolean isCreative() {
            return false;
         }
      };
   }

   private static void place(Player p, Vec3 eye, Vec3 target) {
      p.stopRiding();
      p.setPos(eye.x, eye.y - p.getEyeHeight(), eye.z);
      p.lookAt(Anchor.EYES, target);
   }

   private static boolean seatedIn(HumveeEntity v, List<Player> riders, int seat) {
      for (Player r : riders) {
         if (v.seat(r) == seat) {
            return true;
         }
      }

      return false;
   }

   private static boolean seatedIn(Bmp2Entity v, List<Player> riders, int seat) {
      for (Player r : riders) {
         if (v.seat(r) == seat) {
            return true;
         }
      }

      return false;
   }

   private static Vec3 mc(ivf.physics.math.Vec3 v) {
      return new Vec3(v.x(), v.y(), v.z());
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-seats"
   )
   public static void everySeatOfEveryModelIsTakenByANaturalClick(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false);
      VehicleTestTerrain.whenReady(h, () -> {
         try {
            ArrayList<String> failures = new ArrayList<>();

            for (HumveeVariant variant : HumveeVariant.values()) {
               wheeled(h, p, variant, failures);
            }

            riderAndStaleLook(h, p, failures);
            sectionBoundary(h, p, failures);

            for (TrackedSpec spec : TrackedSpec.all()) {
               tracked(h, p, spec, failures);
            }

            failures.forEach(f -> System.out.println("SEATAUDIT-FAIL " + f));
            h.assertTrue(failures.isEmpty(), failures.size() + " seats cannot be taken by a natural click: " + String.join("; ", failures));
            h.succeed();
         } finally {
            VehicleTestTerrain.release();
         }
      });
   }

   private static HumveeEntity spawnWheeled(GameTestHelper h, BlockPos p, HumveeVariant variant) {
      Entity e = IvfFleetApi.spawn(h.getLevel(), variant.modelId(), null, null, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F, null);
      h.assertTrue(e instanceof HumveeEntity, variant + " spawns on the road");
      HumveeEntity v = (HumveeEntity)e;
      VehicleWorld manager = VehicleWorld.get(h.getLevel());

      for (int i = 0; i < 60; i++) {
         manager.tick();
      }

      return v;
   }

   private static SeatAccessGameTests.InteractionResultAndHit click(HumveeEntity v, Player player) {
      HumveePicker.Hit hit = VehicleInteraction.target(v, player, true);
      Vec3 claimed = hit == null ? null : mc(hit.point()).subtract(v.getX(), v.getY(), v.getZ());
      if (claimed == null) {
         return new SeatAccessGameTests.InteractionResultAndHit(null, ".");
      } else {
         String what = switch (hit.kind()) {
            case PANEL -> "P:" + hit.part();
            case SEAT -> "S" + hit.seat();
            case BODY -> "B";
            case WHEEL -> "W";
         };
         return new SeatAccessGameTests.InteractionResultAndHit(v.interactAt(player, claimed, InteractionHand.MAIN_HAND), what);
      }
   }

   private static void wheeled(GameTestHelper h, BlockPos p, HumveeVariant variant, List<String> failures) {
      HumveeEntity v = spawnWheeled(h, p, variant);
      VehicleWorld manager = VehicleWorld.get(h.getLevel());
      ArrayList<Player> riders = new ArrayList<>();

      try {
         BodyState root = manager.root(v);
         double groundY = root.rotation().conjugate().rotate(new ivf.physics.math.Vec3(0.0, p.getY() - root.position().y(), 0.0)).y();
         double[] hull = SeatApproaches.hullBounds(manager.ensure(v).picker());

         for (int seat = 0; seat < variant.seats().size(); seat++) {
            String best = null;
            boolean ok = false;
            Iterator var14 = SeatApproaches.of(variant, hull, groundY, seat).iterator();

            while (true) {
               if (var14.hasNext()) {
                  SeatApproaches.Approach a = (SeatApproaches.Approach)var14.next();

                  for (ivf.physics.math.Vec3 eyeLocal : a.eyes()) {
                     riders.forEach(Entity::stopRiding);
                     riders.clear();

                     for (HumveeRig.Door d : v.rig().doors()) {
                        if (v.rig().open(d.spec().mesh())) {
                           v.rig().setDoor(d.spec().mesh(), false);
                        }
                     }

                     for (int i = 0; i < 30; i++) {
                        manager.tick();
                     }

                     root = manager.root(v);
                     Vec3 eye = mc(root.worldPoint(eyeLocal));
                     Vec3 target = mc(root.worldPoint(a.target()));
                     StringBuilder sb = new StringBuilder();
                     int got = -1;

                     for (int n = 0; n < variant.seats().size() + 4; n++) {
                        Player player = survivor(h);
                        place(player, eye, target);
                        SeatAccessGameTests.InteractionResultAndHit r = click(v, player);
                        sb.append(n == 0 ? "" : ">").append(r.what());
                        if (player.getVehicle() == v) {
                           got = v.seat(player);
                           riders.add(player);
                           if (got == seat) {
                              break;
                           }
                        } else {
                           if (!r.what().startsWith("P:") || !v.rig().open(r.what().substring(2))) {
                              break;
                           }

                           for (int i = 0; i < 30; i++) {
                              manager.tick();
                           }
                        }
                     }

                     sb.append("=>").append(got);
                     boolean reached = seatedIn(v, riders, seat);
                     System.out.printf(Locale.ROOT, "SEATAUDIT %-14s seat %2d %-4s %s %s%n", variant, seat, reached ? "ok" : "-", a.way(), sb);
                     if (reached) {
                        ok = true;
                        best = a.way() + " " + sb;
                        break;
                     }

                     if (best == null) {
                        best = a.way() + " " + sb;
                     }
                  }

                  if (!ok) {
                     continue;
                  }
               }

               System.out.printf(Locale.ROOT, "SEATAUDIT-SEAT %-14s seat %2d %s %s%n", variant, seat, ok ? "OK" : "FAIL", best);
               if (!ok) {
                  failures.add(variant + " seat " + seat + ": " + best);
               }
               break;
            }
         }
      } finally {
         riders.forEach(Entity::stopRiding);
         v.getPassengers().forEach(Entity::stopRiding);
         v.discard();
      }
   }

   private static void riderAndStaleLook(GameTestHelper h, BlockPos p, List<String> failures) {
      HumveeVariant variant = HumveeVariant.TIGR_M;
      HumveeEntity v = spawnWheeled(h, p, variant);
      VehicleWorld manager = VehicleWorld.get(h.getLevel());
      ArrayList<Player> riders = new ArrayList<>();

      try {
         v.rig().setDoor("hatch4", true);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         BodyState root = manager.root(v);
         double[] hull = SeatApproaches.hullBounds(manager.ensure(v).picker());
         double groundY = root.rotation().conjugate().rotate(new ivf.physics.math.Vec3(0.0, p.getY() - root.position().y(), 0.0)).y();
         HumveePicker.SeatBox seatBox = HumveePicker.seatBox(variant, 7);
         Vec3 eye = mc(root.worldPoint(new ivf.physics.math.Vec3(seatBox.centre().x(), groundY + 1.62, hull[4] - 0.7)));
         Vec3 target = mc(root.worldPoint(seatBox.centre()));
         Player first = survivor(h);
         place(first, eye, target);
         click(v, first);
         riders.add(first);
         if (v.seat(first) != 7) {
            failures.add("rider test: the first click from behind does not take the bench seat at the door: " + v.seat(first));
         }

         v.positionRider(first);
         Player second = survivor(h);
         place(second, eye, mc(new ivf.physics.math.Vec3(first.getX(), first.getY() + 0.9, first.getZ())));
         second.interactOn(first, InteractionHand.MAIN_HAND);
         riders.add(second);
         System.out.println("SEATAUDIT rider click: past the rider of seat 7 -> seat " + v.seat(second));
         if (v.seat(second) != 8) {
            failures.add("a click on the rider of seat 7 does not go on to seat 8: " + v.seat(second));
         }

         Player armed = survivor(h);
         place(armed, eye, mc(new ivf.physics.math.Vec3(first.getX(), first.getY() + 0.9, first.getZ())));
         armed.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
         armed.interactOn(first, InteractionHand.MAIN_HAND);
         if (armed.getVehicle() != null) {
            failures.add("a click on a rider with an item in the hand seated the player");
         }

         riders.forEach(Entity::stopRiding);
         riders.clear();
         v.rig().setDoor("hatch1", true);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         root = manager.root(v);
         HumveePicker.SeatBox box = HumveePicker.seatBox(variant, 0);
         double[] doorBounds = new double[]{hull[1]};
         Vec3 eye0 = mc(root.worldPoint(new ivf.physics.math.Vec3(doorBounds[0] + 0.75, groundY + 1.62, box.centre().z())));
         Vec3 seat0 = mc(root.worldPoint(box.centre()));
         Player late = survivor(h);
         place(late, eye0, seat0);
         HumveePicker.Hit hit = VehicleInteraction.target(v, late, true);
         if (hit != null && hit.kind() == HumveePicker.Kind.SEAT && hit.seat() == 0) {
            Vec3 claimed = mc(hit.point()).subtract(v.getX(), v.getY(), v.getZ());
            float yaw = late.getYRot();
            HumveePicker.Hit lookOnly = hit;

            for (int turn = 2; turn <= 20 && lookOnly != null && lookOnly.kind() == HumveePicker.Kind.SEAT && lookOnly.seat() == 0; turn += 2) {
               late.setYRot(yaw + turn);
               lookOnly = VehicleInteraction.target(v, late, true);
            }

            v.interactAt(late, claimed, InteractionHand.MAIN_HAND);
            riders.add(late);
            System.out
               .println(
                  "SEATAUDIT stale look ("
                     + (late.getYRot() - yaw)
                     + " degrees late): the look alone meets "
                     + (lookOnly == null ? "nothing" : lookOnly.kind() + " " + lookOnly.part() + " " + lookOnly.seat())
                     + ", with the claimed point -> seat "
                     + v.seat(late)
               );
            if (v.seat(late) != 0) {
               failures.add("a click whose look the server heard late does not take the seat the crosshair was on: " + v.seat(late));
            }

            late.stopRiding();
            Player forger = survivor(h);
            place(forger, eye0, seat0);
            forger.setYRot(forger.getYRot() + 90.0F);
            v.interactAt(forger, claimed, InteractionHand.MAIN_HAND);
            if (forger.getVehicle() != null) {
               failures.add("a claimed point 90 degrees off the look seated the player");
            }
         } else {
            failures.add("stale look: the crosshair is not on the driver's seat: " + hit);
         }
      } finally {
         riders.forEach(Entity::stopRiding);
         v.getPassengers().forEach(Entity::stopRiding);
         v.discard();
      }
   }

   private static void sectionBoundary(GameTestHelper h, BlockPos p, List<String> failures) {
      int boundary = Math.floorDiv(p.getZ() + 20, 16) * 16;
      Entity e = IvfFleetApi.spawn(h.getLevel(), HumveeVariant.BTR80UP.modelId(), null, null, p.getX() + 0.5, p.getY(), boundary + 0.6, 0.0F, null);
      h.assertTrue(e instanceof HumveeEntity, "the BTR spawns");
      HumveeEntity v = (HumveeEntity)e;
      VehicleWorld manager = VehicleWorld.get(h.getLevel());

      try {
         for (int i = 0; i < 40; i++) {
            manager.tick();
         }

         BodyState root = manager.root(v);
         double[] hull = SeatApproaches.hullBounds(manager.ensure(v).picker());
         Vec3 eye = mc(root.worldPoint(new ivf.physics.math.Vec3(0.0, hull[2] + 1.2, hull[4] - 0.8)));
         Vec3 target = mc(root.worldPoint(new ivf.physics.math.Vec3(0.0, hull[2] + 1.0, hull[4] + 0.5)));
         Player player = survivor(h);
         place(player, eye, target);
         Vec3 end = player.getEyePosition().add(player.getLookAngle().scale(player.getEntityReach()));
         AABB ray = new AABB(player.getEyePosition(), end).inflate(1.0);
         boolean plain = h.getLevel().getEntitiesOfClass(HumveeEntity.class, ray, x -> x == v).contains(v);
         boolean found = VehicleInteraction.near(h.getLevel(), HumveeEntity.class, ray, x -> x == v).contains(v);
         HumveePicker.Hit hit = VehicleInteraction.target(v, player, true);
         System.out
            .printf(
               Locale.ROOT,
               "SEATAUDIT section boundary: BTR origin z %.2f (section from %d), stern click eye z %.2f: plain search finds it %s, VehicleInteraction.near %s, its stern hit %s%n",
               v.getZ(),
               boundary,
               eye.z,
               plain,
               found,
               hit == null ? "none" : hit.kind() + " " + hit.part()
            );
         if (!found) {
            failures.add("VehicleInteraction.near does not find a BTR clicked at its stern across a section boundary");
         }

         if (hit == null) {
            failures.add("the BTR's stern cannot be clicked from behind");
         }
      } finally {
         v.discard();
      }
   }

   private static void tracked(GameTestHelper h, BlockPos p, TrackedSpec spec, List<String> failures) {
      Entity e = IvfFleetApi.spawn(h.getLevel(), spec.modelId(), null, null, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F, null);
      h.assertTrue(e instanceof Bmp2Entity, spec.modelId() + " spawns on the road");
      Bmp2Entity v = (Bmp2Entity)e;
      VehicleWorld manager = VehicleWorld.get(h.getLevel());
      ArrayList<Player> riders = new ArrayList<>();
      Runnable tick = () -> {
         v.tick();
         manager.tick();
      };

      try {
         for (int i = 0; i < 60; i++) {
            tick.run();
         }

         BodyState hull = v.hullPose();
         double groundY = hull.rotation().conjugate().rotate(new ivf.physics.math.Vec3(0.0, p.getY() - hull.position().y(), 0.0)).y();
         System.out.printf(Locale.ROOT, "SEATAUDIT %s deck: %s%n", spec.modelId(), deck(v, groundY));
         System.out.printf(Locale.ROOT, "SEATAUDIT %s climb: %s%n", spec.modelId(), climb(h, v, p));
         List<Bmp2Boarding.Portal> portals = Bmp2Boarding.portals(spec);

         for (int seat = 0; seat < spec.seats().size(); seat++) {
            String best = null;
            boolean ok = false;

            for (int entry : spec.seat(seat).entries()) {
               for (int around = 0; around < 8 && !ok; around++) {
                  Bmp2Boarding.Portal portal = portals.stream().filter(x -> x.hatch() == entry).findFirst().orElse(null);
                  if (portal != null && (!portal.rear() || around <= 0)) {
                     boolean turret = spec.hatches().get(entry).turret();
                     riders.forEach(Entity::stopRiding);
                     riders.clear();
                     if (v.crew().mask() != 0) {
                        for (int i = 0; i < spec.hatches().size(); i++) {
                           if (v.crew().open(i)) {
                              v.crew().toggle(i);
                           }
                        }

                        for (int ix = 0; ix < 60; ix++) {
                           tick.run();
                        }
                     }

                     BodyState parent = manager.physics().state(turret ? v.rig().turret() : v.rig().hull());
                     ivf.physics.math.Vec3 targetLocal = portal.center();
                     ivf.physics.math.Vec3 eyeLocal;
                     ivf.physics.math.Vec3 lidLocal;
                     if (portal.rear()) {
                        eyeLocal = new ivf.physics.math.Vec3(portal.center().x(), groundY - (turret ? 0 : 0) + 1.62, portal.center().z() - 1.1);
                        lidLocal = portal.center().add(new ivf.physics.math.Vec3(0.0, 0.0, -0.05));
                     } else {
                        double side = portal.center().x() >= 0.0 ? 1.0 : -1.0;

                        ivf.physics.math.Vec3 offset = switch (around) {
                           case 0 -> new ivf.physics.math.Vec3(side * 0.8, 0.0, 0.0);
                           case 1 -> new ivf.physics.math.Vec3(-side * 0.8, 0.0, 0.0);
                           case 2 -> new ivf.physics.math.Vec3(0.0, 0.0, 0.8);
                           case 3 -> new ivf.physics.math.Vec3(0.0, 0.0, -0.8);
                           case 4 -> new ivf.physics.math.Vec3(0.45, 0.0, 1.4);
                           case 5 -> new ivf.physics.math.Vec3(-0.45, 0.0, 1.4);
                           case 6 -> new ivf.physics.math.Vec3(0.45, 0.0, -1.4);
                           default -> new ivf.physics.math.Vec3(-0.45, 0.0, -1.4);
                        };
                        eyeLocal = portal.center().add(offset).add(new ivf.physics.math.Vec3(0.0, 1.6700000000000002, 0.0));
                        lidLocal = portal.center().add(new ivf.physics.math.Vec3(0.0, 0.06, 0.0));
                     }

                     if (portal.rear() && turret) {
                        failures.add(spec.modelId() + " rear entry on the turret?");
                     } else {
                        Vec3 eye = mc(parent.worldPoint(eyeLocal));
                        Vec3 lid = mc(parent.worldPoint(lidLocal));
                        Vec3 target = mc(
                           parent.worldPoint(
                              targetLocal.add(portal.rear() ? new ivf.physics.math.Vec3(0.0, 0.0, 0.4) : new ivf.physics.math.Vec3(0.0, -0.4, 0.0))
                           )
                        );
                        StringBuilder sb = new StringBuilder();
                        Player opener = survivor(h);
                        place(opener, eye, lid);
                        Bmp2Interaction.Hit first = Bmp2Interaction.target(v, opener);
                        sb.append(first == null ? "." : (first.hatch() >= 0 ? "H" + first.hatch() : (first.seat() >= 0 ? "S" + first.seat() : "B")));
                        if (first != null && first.hatch() < 0) {
                           sb.append("[").append(what(v, opener)).append("]");
                        }

                        if (first != null) {
                           v.interactAt(opener, mc(first.point()).subtract(v.getX(), v.getY(), v.getZ()), InteractionHand.MAIN_HAND);
                        }

                        for (int ix = 0; ix < 60; ix++) {
                           tick.run();
                        }

                        int got = -1;

                        for (int n = 0; n < spec.seats().size() + 1; n++) {
                           parent = manager.physics().state(turret ? v.rig().turret() : v.rig().hull());
                           eye = mc(parent.worldPoint(eyeLocal));
                           target = mc(
                              parent.worldPoint(
                                 targetLocal.add(portal.rear() ? new ivf.physics.math.Vec3(0.0, 0.0, 0.4) : new ivf.physics.math.Vec3(0.0, -0.4, 0.0))
                              )
                           );
                           Player player = survivor(h);
                           place(player, eye, target);
                           Bmp2Interaction.Hit hit = Bmp2Interaction.target(v, player);
                           sb.append(">").append(hit == null ? "." : (hit.hatch() >= 0 ? "H" + hit.hatch() : (hit.seat() >= 0 ? "S" + hit.seat() : "B")));
                           if (hit != null && hit.seat() < 0) {
                              sb.append("[").append(what(v, player)).append("]");
                           }

                           if (hit == null) {
                              break;
                           }

                           v.interactAt(player, mc(hit.point()).subtract(v.getX(), v.getY(), v.getZ()), InteractionHand.MAIN_HAND);
                           if (hit.hatch() >= 0 && v.crew().open(hit.hatch())) {
                              for (int ix = 0; ix < 60; ix++) {
                                 tick.run();
                              }
                           } else {
                              if (player.getVehicle() != v) {
                                 break;
                              }

                              riders.add(player);
                              got = v.seat(player);
                              if (got == seat) {
                                 break;
                              }

                              for (int ix = 0; ix < 3; ix++) {
                                 tick.run();
                              }
                           }
                        }

                        sb.append("=>").append(got);
                        boolean reached = seatedIn(v, riders, seat);
                        String way = (portal.rear() ? "rear door " : "roof hatch ")
                           + entry
                           + String.format(
                              Locale.ROOT,
                              " portal(%.2f,%.2f,%.2f half %.2f,%.2f,%.2f)",
                              portal.center().x(),
                              portal.center().y(),
                              portal.center().z(),
                              portal.half().x(),
                              portal.half().y(),
                              portal.half().z()
                           )
                           + " eye("
                           + String.format(Locale.ROOT, "%.2f,%.2f,%.2f", eyeLocal.x(), eyeLocal.y() - groundY, eyeLocal.z())
                           + " above ground)";
                        System.out.printf(Locale.ROOT, "SEATAUDIT %-10s seat %2d %-4s %s %s%n", spec.modelId(), seat, reached ? "ok" : "-", way, sb);
                        if (reached) {
                           ok = true;
                           best = way + " " + sb;
                        } else if (best == null) {
                           best = way + " " + sb;
                        }
                     }
                  }
               }
            }

            System.out.printf(Locale.ROOT, "SEATAUDIT-SEAT %-10s seat %2d %s %s%n", spec.modelId(), seat, ok ? "OK" : "FAIL", best);
            if (!ok) {
               failures.add(spec.modelId() + " seat " + seat + ": " + best);
            }
         }
      } finally {
         riders.forEach(Entity::stopRiding);
         v.getPassengers().forEach(Entity::stopRiding);
         v.discard();
      }
   }

   private static String what(Bmp2Entity v, Player player) {
      Map<String, BodyState> poses = v.assembly().owner().physics().snapshot().bodies();
      ivf.physics.math.Vec3 start = ForgeGeometry.physics(player.getEyePosition());
      ivf.physics.math.Vec3 end = ForgeGeometry.physics(player.getEyePosition().add(player.getLookAngle().scale(player.getEntityReach())));
      String best = "-";
      double fraction = 2.0;

      for (BodyHandle body : v.rig().bodies()) {
         BodyState pose = poses.get(body.id());
         if (pose != null) {
            CompoundRaycast.Hit hit = new CompoundRaycast(v.assembly().owner().physics().definition(body).shapes())
               .cast(pose.position(), pose.rotation(), start, end);
            if (hit != null && hit.fraction() < fraction) {
               fraction = hit.fraction();
               ivf.physics.math.Vec3 point = start.lerp(end, hit.fraction());
               ivf.physics.math.Vec3 local = pose.rotation().conjugate().rotate(point.subtract(pose.position()));
               best = body.id().substring(body.id().lastIndexOf(47) + 1)
                  + "/"
                  + hit.elementId()
                  + String.format(Locale.ROOT, "@%.2f,%.2f,%.2f", local.x(), local.y(), local.z());
            }
         }
      }

      return best;
   }

   private static String climb(GameTestHelper h, Bmp2Entity v, BlockPos p) {
      StringBuilder sb = new StringBuilder();
      BodyState hull = v.hullPose();

      for (ivf.physics.math.Vec3 from : new ivf.physics.math.Vec3[]{
         new ivf.physics.math.Vec3(0.0, 0.0, 6.0),
         new ivf.physics.math.Vec3(4.0, 0.0, 0.0),
         new ivf.physics.math.Vec3(0.0, 0.0, -6.0),
         new ivf.physics.math.Vec3(3.0, 0.0, 3.0)
      }) {
         FakePlayer fake = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "ivf-climb"));
         ivf.physics.math.Vec3 start = hull.worldPoint(from);
         ivf.physics.math.Vec3 aim = hull.position();
         fake.setPos(start.x(), p.getY(), start.z());
         fake.setDeltaMovement(Vec3.ZERO);
         double top = 0.0;

         for (int tick = 0; tick < 120; tick++) {
            double dx = aim.x() - fake.getX();
            double dz = aim.z() - fake.getZ();
            double len = Math.max(1.0E-6, Math.hypot(dx, dz));
            double vy = fake.getDeltaMovement().y;
            if (fake.onGround()) {
               vy = !fake.horizontalCollision && tick % 8 != 0 ? 0.0 : 0.42;
            }

            vy = (vy - 0.08) * 0.98;
            double speed = len < 0.4 ? 0.0 : 0.28;
            fake.setDeltaMovement(dx / len * speed, vy, dz / len * speed);
            fake.move(MoverType.SELF, fake.getDeltaMovement());
            if (fake.onGround() && fake.getDeltaMovement().y < 0.0) {
               fake.setDeltaMovement(fake.getDeltaMovement().x, 0.0, fake.getDeltaMovement().z);
            }

            top = Math.max(top, fake.getY() - p.getY());
         }

         sb.append(String.format(Locale.ROOT, "from(%.0f,%.0f) top %.2f now %.2f; ", from.x(), from.z(), top, fake.getY() - p.getY()));
         fake.discard();
      }

      return sb.toString();
   }

   private static String deck(Bmp2Entity v, double groundY) {
      BodyState hull = v.hullPose();
      Map<String, BodyState> poses = v.assembly().owner().physics().snapshot().bodies();
      StringBuilder sb = new StringBuilder();
      double outer = v.spec().gear().trackX() + v.spec().gear().shoeHalfWidth();

      for (double x : new double[]{outer - 0.1, outer * 0.7, 0.0}) {
         for (double z : new double[]{1.5, 0.0, -1.5}) {
            ivf.physics.math.Vec3 a = hull.worldPoint(new ivf.physics.math.Vec3(x, 6.0, z));
            ivf.physics.math.Vec3 b = hull.worldPoint(new ivf.physics.math.Vec3(x, groundY - 0.5, z));
            Bmp2Interaction.Hit hit = Bmp2Interaction.pick(v, poses, a, b);
            double height = hit == null ? Double.NaN : hull.rotation().conjugate().rotate(hit.point().subtract(hull.position())).y() - groundY;
            sb.append(String.format(Locale.ROOT, "x%.1f/z%.1f=%.2f ", x, z, height));
         }
      }

      return sb.toString();
   }

   private record InteractionResultAndHit(InteractionResult result, String what) {
   }
}
