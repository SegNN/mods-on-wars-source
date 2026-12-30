package ivf.forge.client.launcher;

import ivf.forge.client.CameraShakeClient;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.launcher.LauncherNetwork;
import ivf.forge.launcher.RocketEntity;
import ivf.forge.launcher.ShellEntity;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent.Unload;

public final class LauncherEffects {
   private static ClientLevel level;
   private static final Set<Integer> SHOT = new HashSet<>();
   private static final Set<Integer> LIT = new HashSet<>();

   private LauncherEffects() {
   }

   public static void install() {
      LauncherNetwork.clientBurst = LauncherEffects::burst;
      RocketEntity.clientFlight = LauncherEffects::flight;
      ShellEntity.clientShot = shell -> CameraShakeClient.nearby(shell.xo, shell.yo, shell.zo, 0.32, 64.0);
      MinecraftForge.EVENT_BUS.addListener(LauncherEffects::unload);
   }

   private static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         SHOT.clear();
         LIT.clear();
         level = null;
      }
   }

   private static void flight(RocketEntity rocket) {
      if (level != rocket.level()) {
         level = (ClientLevel)rocket.level();
         SHOT.clear();
         LIT.clear();
      }

      LauncherClient.rocketSeen(rocket);
      Vec3 v = rocket.getDeltaMovement();
      if (!(v.lengthSqr() < 1.0E-8)) {
         if (SHOT.size() > 256) {
            SHOT.clear();
         }

         Minecraft mc = Minecraft.getInstance();
         Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
         Vec3 muzzle = new Vec3(rocket.xo, rocket.yo, rocket.zo);
         boolean own = mc.options.getCameraType().isFirstPerson() && muzzle.distanceToSqr(eye) < 9.0;
         if (rocket.tickCount <= 3 && SHOT.add(rocket.getId())) {
            CameraShakeClient.nearby(muzzle.x, muzzle.y, muzzle.z, rocket.spec().kick().soft() ? 0.16 : 0.35, 48.0);
            if (!own) {
               VehicleParticleClient.launcherShot(rocket.spec().model(), muzzle, v.normalize());
            }
         }

         if (LIT.size() > 256) {
            LIT.clear();
         }

         if (rocket.spec().kick().soft() && rocket.motor() && rocket.tickCount > 2 && LIT.add(rocket.getId())) {
            ignition(rocket, v);
         }

         if (rocket.motor() && rocket.position().distanceToSqr(eye) > 36.0) {
            VehicleParticleClient.launcherFlight(rocket.getId(), rocket.spec().qmpRound(rocket.ammo()), rocket.position(), v, rocket.tickCount);
         }
      }
   }

   private static void ignition(RocketEntity rocket, Vec3 v) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Vec3 dir = v.normalize();
         Vec3 at = rocket.position().subtract(dir.scale(0.6));
         mc.level.addParticle(ParticleTypes.FLASH, at.x, at.y, at.z, 0.0, 0.0, 0.0);
         RandomSource random = mc.level.random;

         for (int i = 0; i < 10; i++) {
            double sx = (random.nextDouble() - 0.5) * 0.15;
            double sy = (random.nextDouble() - 0.5) * 0.15;
            double sz = (random.nextDouble() - 0.5) * 0.15;
            mc.level
               .addParticle(
                  ParticleTypes.FLAME,
                  at.x,
                  at.y,
                  at.z,
                  -dir.x * 0.25 + sx,
                  -dir.y * 0.25 + sy,
                  -dir.z * 0.25 + sz
               );
            mc.level
               .addParticle(
                  ParticleTypes.CLOUD,
                  at.x,
                  at.y,
                  at.z,
                  -dir.x * 0.08 + sx,
                  -dir.y * 0.08 + sy + 0.02,
                  -dir.z * 0.08 + sz
               );
         }

         mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 2.5F, 0.6F, false);
      }
   }

   private static void burst(LauncherNetwork.Burst b) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Vec3 at = new Vec3(b.x(), b.y(), b.z());
         Vec3 direction = new Vec3(b.dx(), b.dy(), b.dz());
         CameraShakeClient.nearby(b.x(), b.y(), b.z(), b.atgm() ? 1.2 : 0.9, 128.0);
         direction = direction.lengthSqr() < 1.0E-8 ? new Vec3(0.0, -1.0, 0.0) : direction.normalize();
         Vec3 normal = direction.scale(-1.0);
         BlockState state = b.block() > 0 ? Block.stateById(b.block()) : Blocks.AIR.defaultBlockState();
         if (b.hit() == 0) {
            BlockHitResult hit = mc.level
               .clip(
                  new ClipContext(
                     at.subtract(direction.scale(1.5)),
                     at.add(direction.scale(1.5)),
                     net.minecraft.world.level.ClipContext.Block.COLLIDER,
                     Fluid.NONE,
                     (Entity)null
                  )
               );
            if (hit.getType() == Type.BLOCK) {
               normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
               state = mc.level.getBlockState(hit.getBlockPos());
            }
         }

         VehicleParticleClient.launcherBurst(b.profile(), at, direction, normal, state, b.hit(), b.atgm());
      }
   }
}
