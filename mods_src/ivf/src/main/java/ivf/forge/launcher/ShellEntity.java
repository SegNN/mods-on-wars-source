package ivf.forge.launcher;

import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.MountedWeapons;
import ivf.physics.ballistics.ArmorBallistics;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class ShellEntity extends Entity {
   public static Consumer<ShellEntity> clientShot = shell -> {};
   private static final EntityDataAccessor<Boolean> HE = SynchedEntityData.defineId(ShellEntity.class, EntityDataSerializers.BOOLEAN);
   public static final double SPEED = 48.5;
   public static final double GRAVITY = 0.024525;
   public static final int LIFE = 60;
   public static final float DIRECT = 14.0F;
   public static final ArmorBallistics.Projectile BZT = new ArmorBallistics.Projectile(0.19, 23.0, 970.0, 25.0, ArmorBallistics.Kind.KINETIC);
   public static final ArmorBallistics.Projectile OFZ = new ArmorBallistics.Projectile(0.18, 23.0, 970.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE);
   private UUID shooterId;
   private LivingEntity shooter;
   private int age;
   private double travelled;

   public ShellEntity(EntityType<? extends ShellEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public static ShellEntity fire(Level level, LivingEntity shooter, Vec3 position, Vec3 velocity, boolean he) {
      ShellEntity s = new ShellEntity((EntityType<? extends ShellEntity>)LauncherRegistry.SHELL.get(), level);
      s.setPos(position.x, position.y, position.z);
      s.setDeltaMovement(velocity);
      s.entityData.set(HE, he);
      s.shooter = shooter;
      s.shooterId = shooter == null ? null : shooter.getUUID();
      return s;
   }

   protected void defineSynchedData() {
      this.entityData.define(HE, true);
   }

   public boolean he() {
      return (Boolean)this.entityData.get(HE);
   }

   private LivingEntity shooter() {
      if (this.shooter == null && this.shooterId != null && this.level() instanceof ServerLevel s && s.getEntity(this.shooterId) instanceof LivingEntity l) {
         this.shooter = l;
      }

      return this.shooter;
   }

   public void tick() {
      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      super.tick();
      Vec3 v = this.getDeltaMovement();
      if (this.level().isClientSide) {
         if (this.tickCount == 1) {
            clientShot.accept(this);
         }

         this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
         this.setDeltaMovement(v.add(0.0, -0.024525, 0.0));
      } else if (++this.age > 60) {
         if (this.he()) {
            this.burst(this.position());
         }

         this.discard();
      } else {
         Vec3 start = this.position();
         Vec3 end = start.add(v);
         ivf.physics.math.Vec3 hit = MountedWeapons.handheldWarhead(
            (ServerLevel)this.level(),
            this,
            this.shooter(),
            ForgeGeometry.physics(start),
            ForgeGeometry.physics(end),
            ForgeGeometry.physics(v.scale(20.0)),
            this.he() ? OFZ : BZT,
            14.0F,
            this.travelled
         );
         if (hit != null) {
            Vec3 p = ForgeGeometry.minecraft(hit);
            if (this.he()) {
               this.burst(p);
            } else {
               ((ServerLevel)this.level()).sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 6, 0.1, 0.1, 0.1, 0.2);
            }

            this.discard();
         } else {
            this.travelled = this.travelled + v.length();
            this.setPos(end.x, end.y, end.z);
            this.setDeltaMovement(v.add(0.0, -0.024525, 0.0));
         }
      }
   }

   private void burst(Vec3 p) {
      this.level()
         .explode(
            this, this.level().damageSources().explosion(this, this.shooter()), null, p.x, p.y, p.z, 0.8F, false, ExplosionInteraction.NONE
         );
   }

   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 147456.0;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
