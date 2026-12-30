package ivf.forge.client;

import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldConfig;
import ivf.physics.world.WorldSnapshot;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

final class SubstepPoseAcceptance {
   private SubstepPoseAcceptance() {
   }

   static void verify(Path output) throws Exception {
      StringBuilder report = new StringBuilder("variant,damaged,bodies,endpoint_bytes,bundle_bytes,max_pose_error_m,max_velocity_error_mps\n");

      for (HumveeVariant variant : HumveeVariant.values()) {
         for (boolean damaged : new boolean[]{false, true}) {
            UUID uuid = UUID.randomUUID();
            HumveeDamage damage = new HumveeDamage();

            try (
               PhysicsWorld world = new PhysicsWorld(WorldConfig.vehicle());
               HumveeRig rig = new HumveeRig(
                  world,
                  "humvee/" + uuid,
                  new Vec3(2.9999999E7, 70.0, -2.9999999E7),
                  Quat.axisAngle(new Vec3(1.0, 2.0, 3.0), 0.7),
                  HumveeRig.InternalContacts.DISABLED,
                  HumveeRig.PanelsMode.FUSED,
                  variant
               );
            ) {
               if (damaged) {
                  damage.masks(
                     HumveeDamage.Part.LEFT_FRONT.bit() | HumveeDamage.Part.HATCH1.bit() | HumveeDamage.Part.GUN.bit() | HumveeDamage.Part.TURRET.bit(), 2
                  );
                  rig.applyDamage(damage, HumveeWeaponSystem.forVariant(variant).snapshot());
               }

               BodyState root = world.state(rig.car().chassis());

               for (BodyHandle handle : rig.physicalBodies()) {
                  BodyState s = world.state(handle);
                  MassProperties mass = world.aggregateMass(handle);
                  Vec3 omega = new Vec3(2.0, -3.0, 4.0);
                  world.addImpulse(
                     handle, new Vec3(4.0, -8.0, 3.0).add(omega.cross(s.centerOfMass().subtract(root.position()))).multiply(mass.mass()), s.centerOfMass()
                  );
                  world.addAngularImpulse(handle, mass.inertia().rotated(s.rotation()).multiply(omega));
               }

               ArrayList<VehicleNetwork.Pose> history = new ArrayList<>();

               for (int i = 0; i < 6; i++) {
                  WorldSnapshot shot = world.capturePoses(rig.bodies());
                  history.add(new VehicleNetwork.Pose(shot.step(), shot.bodies()));
                  rig.beforeStep();
                  world.step();
               }

               WorldSnapshot end = world.capturePoses(rig.bodies());
               VehicleNetwork.State packet = new VehicleNetwork.State(
                  42,
                  uuid,
                  end.step(),
                  end.bodies(),
                  Map.of(),
                  false,
                  750.0F,
                  1,
                  false,
                  false,
                  4.0F,
                  0,
                  false,
                  variant,
                  HumveeLivery.SAND,
                  0.0F,
                  0.0F,
                  damage.brokenMask(),
                  damage.puncturedMask(),
                  history
               );
               VehicleNetwork.State single = new VehicleNetwork.State(
                  42,
                  uuid,
                  end.step(),
                  end.bodies(),
                  Map.of(),
                  false,
                  750.0F,
                  1,
                  false,
                  false,
                  4.0F,
                  0,
                  false,
                  variant,
                  HumveeLivery.SAND,
                  0.0F,
                  0.0F,
                  damage.brokenMask(),
                  damage.puncturedMask()
               );
               FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
               FriendlyByteBuf endpoint = new FriendlyByteBuf(Unpooled.buffer());

               try {
                  VehicleNetwork.encodeState(packet, buffer);
                  int bytes = buffer.readableBytes();
                  VehicleNetwork.encodeState(single, endpoint);
                  int endpointBytes = endpoint.readableBytes();
                  VehicleNetwork.State decoded = VehicleNetwork.decodeState(buffer);
                  if (!buffer.isReadable() && decoded.poses().size() == 6) {
                     double error = 0.0;
                     double velocity = 0.0;

                     for (int i = 0; i < 6; i++) {
                        if (history.get(i).step() != decoded.poses().get(i).step()) {
                           throw new IllegalStateException("Pose codec time");
                        }

                        for (String id : end.bodies().keySet()) {
                           BodyState a = history.get(i).bodies().get(id);
                           BodyState b = decoded.poses().get(i).bodies().get(id);

                           for (Vec3 point : List.of(Vec3.ZERO, Vec3.X, Vec3.Y, Vec3.Z, new Vec3(1.0, 2.0, 3.0))) {
                              error = Math.max(error, a.worldPoint(point).subtract(b.worldPoint(point)).length());
                           }

                           if (id.equals(rig.car().chassis().id())) {
                              velocity = Math.max(velocity, a.linearVelocity().subtract(b.linearVelocity()).length());
                           }

                           if (a.active() != b.active()) {
                              throw new IllegalStateException("Pose codec activation");
                           }
                        }
                     }

                     if (!(error > 5.0E-5) && !(velocity > 1.0E-4)) {
                        int tail = endpointBytes - 1;
                        buffer.setByte(tail, 7);
                        buffer.readerIndex(0);
                        reject(buffer);
                        buffer.setByte(tail, 6);
                        buffer.setByte(tail + 1, 0);
                        buffer.readerIndex(0);
                        reject(buffer);
                        report.append(
                           String.format(
                              Locale.ROOT, "%s,%s,%d,%d,%d,%.9f,%.9f%n", variant, damaged, end.bodies().size(), endpointBytes, bytes, error, velocity
                           )
                        );
                        continue;
                     }

                     throw new IllegalStateException("Pose codec precision " + variant + " " + error + " / " + velocity);
                  }

                  throw new IllegalStateException("Pose codec frame count");
               } finally {
                  buffer.release();
                  endpoint.release();
               }
            }
         }
      }

      Files.createDirectories(output);
      Files.writeString(output.resolve("substep-packets.csv"), report);
      Files.writeString(
         output.resolve("substep-packets.txt"),
         "PASS: all 12 variants, intact/damaged, six physics poses, world-border precision, malformed budgets and times rejected.\n"
      );
   }

   private static void reject(FriendlyByteBuf buffer) {
      try {
         VehicleNetwork.decodeState(buffer);
      } catch (IllegalArgumentException var2) {
         return;
      }

      throw new IllegalStateException("Malformed step history accepted");
   }
}
