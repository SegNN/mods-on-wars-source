package ivf.forge.client;

import ivf.forge.client.sight.IronSights;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeRecoil;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.RocketTruck;
import ivf.humvee.SightClearance;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyHandle;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.List;
import java.util.function.Supplier;

public final class MountedWeaponVisual {
   private MountedWeaponVisual() {
   }

   public static RenderAssembly.LocalPose cradle(HumveeEntity entity) {
      if (GunScope.hidesWeapon(entity)) {
         return null;
      } else {
         HumveeWeaponSystem.Spec gun = entity.weaponSystem().spec(entity.weaponSystem().installed());
         Vec3 mount = entity.variant().weaponMount();
         HumveeTurretAim.Angles aim = WeaponAimClient.sample(entity);
         HumveeRecoil.Pose recoil = WeaponRecoilClient.sample(entity);
         Quat rotation = HumveeWeaponSystem.aimRotation(aim.yaw(), aim.elevation()).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(-recoil.gunPitch())));
         Vec3 pivot = mount.add(Quat.axisAngle(Vec3.Y, Math.toRadians(aim.yaw())).rotate(gun.pivot()));
         return new RenderAssembly.LocalPose(
            pivot.subtract(rotation.rotate(gun.pivot())).add(rotation.rotate(new Vec3(0.0, 0.0, -recoil.gunTravel()))), rotation, true
         );
      }
   }

   public static void append(HumveeEntity entity, List<RenderAssembly.Binding> bindings, Supplier<HumveeWeaponSystem.Snapshot> state) throws IOException {
      HumveeVariant variant = entity.variant();
      if (variant.armed()) {
         String name = variant.armamentModel();
         ObjModel model = ForgeModelResources.get().model("ivf:objmodels/qmp/weapons/" + name + ".obj");
         String texture = variant.weaponTexture(entity.livery());
         RenderAssembly.Material material = new RenderAssembly.Material(texture, RenderAssembly.Pass.CUTOUT, false, false);
         HumveeWeaponSystem.Spec gun = entity.weaponSystem().spec(entity.weaponSystem().installed());
         Vec3 mount = variant.weaponMount();
         BodyHandle body = entity.rig().car().chassis();
         if (IronSights.eye(name) != null) {
            ObjModel sights = ForgeModelResources.get().model("ivf:objmodels/qmp/weapons/iron_sights.obj");
            RenderAssembly.Material steel = new RenderAssembly.Material("ivf:textures/qmp/weapons/iron_sights.png", RenderAssembly.Pass.CUTOUT, false, false);

            for (ObjModel.Mesh mesh : sights.meshes()) {
               if (mesh.name().equals(name)) {
                  BodyHandle loose = entity.rig().detachedWeapon(HumveeDamage.Part.GUN);
                  if (loose != null) {
                     bindings.add(new RenderAssembly.Binding(sights, mesh.id(), loose, Vec3.ZERO, Quat.IDENTITY, 1.0, steel, null));
                  } else {
                     bindings.add(
                        new RenderAssembly.Binding(
                           sights,
                           mesh.id(),
                           body,
                           mount,
                           Quat.IDENTITY,
                           1.0,
                           steel,
                           frame -> {
                              HumveeTurretAim.Angles aim = WeaponAimClient.sample(entity);
                              HumveeRecoil.Pose recoil = WeaponRecoilClient.sample(entity);
                              Quat yaw = Quat.axisAngle(Vec3.Y, Math.toRadians(aim.yaw()));
                              Quat rotation = HumveeWeaponSystem.aimRotation(aim.yaw(), aim.elevation())
                                 .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(-recoil.gunPitch())));
                              return new RenderAssembly.LocalPose(
                                 mount.add(yaw.rotate(gun.pivot()))
                                    .subtract(rotation.rotate(gun.pivot()))
                                    .add(rotation.rotate(new Vec3(0.0, 0.0, -recoil.gunTravel()))),
                                 rotation,
                                 true
                              );
                           }
                        )
                     );
                  }
               }
            }
         }

         for (ObjModel.Mesh meshx : model.meshes()) {
            RocketTruck truck = RocketTruck.of(entity.weaponSystem().installed());
            int tube = truck == null ? 0 : truck.mesh(meshx.name());
            boolean leaves = meshx.name().equals("#foliage_gun");
            if (!meshx.name().startsWith("#") || meshx.name().equals("#ammo") || leaves) {
               boolean pitch = variant.armamentPitched(meshx.name());
               BodyHandle loose = entity.rig().detachedWeapon(pitch ? HumveeDamage.Part.GUN : HumveeDamage.Part.TURRET);
               if (loose != null) {
                  bindings.add(
                     new RenderAssembly.Binding(
                        model,
                        meshx.id(),
                        loose,
                        Vec3.ZERO,
                        Quat.IDENTITY,
                        1.0,
                        material,
                        meshx.name().equals("#ammo") ? frame -> new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY, state.get().installedAmmo() > 0) : null
                     )
                  );
               } else {
                  bindings.add(new RenderAssembly.Binding(model, meshx.id(), body, mount, Quat.IDENTITY, 1.0, material, frame -> {
                     HumveeWeaponSystem.Snapshot snapshot = state.get();
                     HumveeTurretAim.Angles aim = WeaponAimClient.sample(entity);
                     Quat yaw = Quat.axisAngle(Vec3.Y, Math.toRadians(aim.yaw()));
                     Quat rotation = pitch ? HumveeWeaponSystem.aimRotation(aim.yaw(), aim.elevation()) : yaw;
                     HumveeRecoil.Pose recoil = WeaponRecoilClient.sample(entity);
                     if (pitch) {
                        rotation = rotation.multiply(Quat.axisAngle(Vec3.X, Math.toRadians(-recoil.gunPitch())));
                     }

                     Vec3 offset = pitch ? mount.add(yaw.rotate(gun.pivot())).subtract(rotation.rotate(gun.pivot())) : mount;
                     if (pitch) {
                        offset = offset.add(rotation.rotate(new Vec3(0.0, 0.0, -recoil.gunTravel())));
                     }

                     if ((meshx.name().endsWith("mag") || meshx.name().endsWith("_mag")) && snapshot.reloadTicks() > 0) {
                        double progress = 1.0 - (double)snapshot.reloadTicks() / gun.reloadTicks();
                        offset = offset.add(rotation.rotate(new Vec3(-0.1 * Math.sin(progress * Math.PI), -0.15 * Math.sin(progress * Math.PI), 0.0)));
                     }

                     if (meshx.name().equals("dshk_rel") && snapshot.reloadTicks() > 0) {
                        double progress = 1.0 - (double)snapshot.reloadTicks() / gun.reloadTicks();
                        Vec3 pivot = new Vec3(0.00201, 0.59817, 1.2292);
                        Quat open = Quat.axisAngle(Vec3.X, Math.toRadians(70.0) * Math.sin(progress * Math.PI));
                        offset = offset.add(rotation.rotate(pivot.subtract(open.rotate(pivot))));
                        rotation = rotation.multiply(open);
                     }

                     boolean loaded = !meshx.name().equals("#ammo") || snapshot.installedAmmo() > 0 && snapshot.installedReloadTicks() == 0;
                     if (tube > 0) {
                        loaded = snapshot.installedAmmo() >= tube;
                     } else if (leaves) {
                        loaded = (entity.kitMask() & VehicleKit.FOLIAGE.bit()) != 0 && GunScope.clearance(entity) == SightClearance.WHOLE;
                     }

                     return new RenderAssembly.LocalPose(offset, rotation, loaded && !GunScope.hidesWeapon(entity));
                  }));
               }
            }
         }
      }
   }
}
