package ivf.forge.vehicle;

import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeRig;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;

public final class DamagePersistence {
   private DamagePersistence() {
   }

   public static CompoundTag saveDebris(HumveeEntity entity) {
      CompoundTag tag = new CompoundTag();
      VehicleWorld manager = VehicleWorld.find(entity.level());
      return manager == null ? tag : saveDebris(manager.physics(), entity.rig(), entity.physicsId());
   }

   static CompoundTag saveDebris(PhysicsWorld world, HumveeRig rig, String prefix) {
      CompoundTag tag = new CompoundTag();

      for (BodyHandle handle : rig.debrisBodies()) {
         BodyState pose = world.state(handle);
         ListTag values = new ListTag();

         for (double v : new double[]{
            pose.position().x(),
            pose.position().y(),
            pose.position().z(),
            pose.rotation().x(),
            pose.rotation().y(),
            pose.rotation().z(),
            pose.rotation().w(),
            pose.linearVelocity().x(),
            pose.linearVelocity().y(),
            pose.linearVelocity().z(),
            pose.angularVelocity().x(),
            pose.angularVelocity().y(),
            pose.angularVelocity().z(),
            pose.active() ? 1.0 : 0.0
         }) {
            values.add(DoubleTag.valueOf(v));
         }

         tag.put(handle.id().substring(prefix.length()), values);
      }

      return tag;
   }

   public static void restoreDebris(PhysicsWorld world, HumveeRig rig, String prefix, CompoundTag tag) {
      for (BodyHandle handle : rig.debrisBodies()) {
         ListTag values = tag.getList(handle.id().substring(prefix.length()), 6);
         if (values.size() == 13 || values.size() == 14) {
            try {
               Vec3 p = new Vec3(values.getDouble(0), values.getDouble(1), values.getDouble(2));
               Quat q = new Quat(values.getDouble(3), values.getDouble(4), values.getDouble(5), values.getDouble(6));
               Vec3 v = new Vec3(values.getDouble(7), values.getDouble(8), values.getDouble(9));
               Vec3 a = new Vec3(values.getDouble(10), values.getDouble(11), values.getDouble(12));
               if (!(v.length() < 100.0)) {
                  v = Vec3.ZERO;
               }

               if (!(a.length() < 100.0)) {
                  a = Vec3.ZERO;
               }

               world.restoreLoosePose(
                  handle,
                  new BodyState(p, q, p.add(q.rotate(world.definition(handle).mass().center())), v, a, values.size() == 13 || values.getDouble(13) != 0.0)
               );
            } catch (IllegalArgumentException var11) {
            }
         }
      }
   }

   public static CompoundTag save(HumveeDamage damage) {
      HumveeDamage.Snapshot state = damage.snapshot();
      CompoundTag tag = new CompoundTag();
      tag.putInt("Broken", state.broken());
      tag.putInt("Punctured", state.punctured());
      ListTag energies = new ListTag();

      for (double energy : state.energy()) {
         energies.add(DoubleTag.valueOf(energy));
      }

      tag.put("Energy", energies);
      int[] bullets = damage.bulletCounts();
      boolean any = false;

      for (int b : bullets) {
         any |= b != 0;
      }

      if (any) {
         tag.putIntArray("Bullets", bullets);
      }

      if (!damage.glass().whole()) {
         tag.putByteArray("Glass", damage.glass().write());
      }

      return tag;
   }

   public static void load(HumveeDamage damage, CompoundTag tag) {
      ListTag list = tag.getList("Energy", 6);
      double[] energy = new double[HumveeDamage.Part.values().length];
      if (!list.isEmpty() && list.size() <= energy.length) {
         for (int i = 0; i < list.size(); i++) {
            energy[i] = list.getDouble(i);
         }

         damage.restoreBullets(tag.contains("Bullets", 11) ? tag.getIntArray("Bullets") : new int[0]);
         if (tag.contains("Glass", 7)) {
            damage.glass().read(tag.getByteArray("Glass"));
         } else {
            damage.glass().clear();
         }

         try {
            damage.restore(new HumveeDamage.Snapshot(tag.getInt("Broken"), tag.getInt("Punctured"), energy));
         } catch (IllegalArgumentException var5) {
         }
      }
   }
}
