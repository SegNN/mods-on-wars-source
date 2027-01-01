package ivf.forge.aircraft.helictl;

import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.frame.AircraftBreakup;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.ImpactFx.Voice;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/** Dedicated rotor fractures plus timed material and debris sounds per aircraft. */
public final class RotorBreak {
   // Direct vanilla sound holders do not add a Forge registry entry or require a channel change.
   private static final String MAIN = "rotor.break_main";
   private static final String TAIL = "rotor.break_tail";
   private final int blades, direction;
   private final double nominal, ratio;
   private final List<Cue> pending = new ArrayList<>(8);

   public RotorBreak(int blades, double nominal, double ratio, int direction) {
      this.blades = blades;
      this.nominal = nominal;
      this.ratio = ratio;
      this.direction = direction;
   }

   record Cue(long time, Vec3 point, Voice voice, float volume, float pitch) {}

   public void tick(ServerLevel level) {
      if (pending.isEmpty()) return;
      long now = level.getGameTime();
      for (int i = pending.size()-1; i >= 0; i--) {
         Cue cue = pending.get(i);
         if (cue.time <= now) {
            pending.remove(i);
            if (now - cue.time <= 2) {
               Vec3 p = cue.point;
               level.playSound(null, p.x(), p.y(), p.z(), VehicleRegistry.IMPACT_SOUNDS.get(cue.voice).get(),
                  SoundSource.BLOCKS, cue.volume * .42f, cue.pitch);
            }
         }
      }
   }

   // A local structural crack reaches the crew even when glass or a wall masks the strike.
   // Outdoors place the emitter just outside the collision, with ordinary spatial attenuation.
   private void fracture(ServerLevel level, Entity helicopter, Vec3 p, double speed, boolean tail) {
      double f = Math.max(.02, Math.min(1, speed));
      float range = (float)((tail ? 50 : 78) * (.55 + .45 * f));
      var event = Holder.direct(SoundEvent.createFixedRangeEvent(new ResourceLocation("ivf", tail ? TAIL : MAIN), range));
      float pitch = (float)(.77 + .22 * f + .06 * (level.random.nextDouble() - .5));
      long seed = level.random.nextLong();
      for (ServerPlayer listener : level.players()) {
         Vec3 ear = new Vec3(listener.getX(), listener.getEyeY(), listener.getZ());
         Vec3 delta = ear.subtract(p);
         boolean crew = listener.getVehicle() == helicopter;
         double distance = delta.length();
         if (!crew && distance > range) continue;
         Vec3 source = ear;
         if (!crew && distance > 1) {
            Vec3 toward = delta.multiply(1 / distance);
            source = p.add(toward.multiply(.25));
            for (double offset = .5; offset <= Math.min(distance, 1.75); offset += .25) {
               if (level.getBlockState(BlockPos.containing(source.x(), source.y(), source.z())).isAir()) break;
               source = p.add(toward.multiply(offset));
            }
         }
         float volume = (float)((.57 + .43 * Math.sqrt(f)) * (tail ? .94 : 1.0));
         if (!crew) volume *= (float)(1.32 * Math.min(1, (range - distance) / 18));
         listener.connection.send(new ClientboundSoundPacket(event, SoundSource.BLOCKS,
            source.x(), source.y(), source.z(), volume, pitch, seed));
      }
   }

   public void breakAtHub(ServerLevel level, Entity heli, Vec3 p, double speed) {
      fracture(level, heli, p, speed, false);
      sequence(level.getGameTime(), p, speed, false, false, false, level.random.nextFloat());
      tick(level);
   }

   public void strike(ServerLevel level, Entity heli, Vec3 p, double speed, boolean tail) {
      fracture(level, heli, p, speed, tail);
      BlockPos pos = BlockPos.containing(p.x(), p.y(), p.z());
      BlockState state = level.getBlockState(pos);
      SoundType sound = state.getSoundType();
      boolean soft = sound == SoundType.GRAVEL || sound == SoundType.GRASS || sound == SoundType.SAND
         || sound == SoundType.SNOW || sound == SoundType.MUD || sound == SoundType.ROOTED_DIRT;
      boolean wood = sound == SoundType.WOOD || sound == SoundType.BAMBOO_WOOD || sound == SoundType.CHERRY_WOOD;
      sequence(level.getGameTime(), p, speed, tail, soft, wood, level.random.nextFloat());
      tick(level);

      double force = Math.min(1, speed) * (tail ? .56 : 1);
      if (!state.isAir()) {
         level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), p.x(), p.y(), p.z(),
            3 + (int)(force * 14), .19, .13, .19, .05 + .14 * force);
      }
      if (!soft && !wood && force > .28) {
         level.sendParticles(ParticleTypes.CRIT, p.x(), p.y(), p.z(), (int)(force * 9), .13, .10, .13, .19 * force);
      }
   }

   // Inter-blade interval in game ticks. Rotor and tail generate independent, bounded bursts.
   void sequence(long now, Vec3 p, double speed, boolean tail, boolean soft, boolean wood, float random) {
      double f = Math.max(.02, Math.min(1, speed));
      double rpm = nominal * f * (tail ? ratio : 1);
      double interval = 1200 / (rpm * (tail ? (blades == 5 ? 3 : 4) : blades));
      float volume = (float)((.45 + 1.95 * Math.sqrt(f)) * (tail ? .74 : 1));
      float pitch = (float)((tail ? 1.29 : .90) + .21 * f + .1 * (random - .5));
      pending.add(new Cue(now, p, tail ? Voice.CAR_SIDE : f > .42 ? Voice.ARMOUR_HEAVY : Voice.CAR_LIGHT, volume, pitch));
      Voice crack = soft ? Voice.DIRT : wood ? Voice.WOOD : Voice.ARMOUR_LIGHT;
      pending.add(new Cue(now, p, crack, volume * .48f, pitch * 1.16f));
      int end = 0;
      int beats = tail ? 1 : f > .65 ? 2 : 1;
      for (int i = 1; i <= beats && interval * i <= 6; i++) {
         end = Math.max(end + 1, (int)Math.round(interval * i));
         pending.add(new Cue(now + end, p, i == 1 ? Voice.CAR_SIDE : Voice.CAR_LIGHT,
            volume * (i == 1 ? .65f : .38f), pitch * (1.07f - .085f*i)));
      }
      if (!soft && !wood && f > .2) pending.add(new Cue(now + 1, p, Voice.SCRAPE, volume * .36f, pitch * .94f));
      pending.add(new Cue(now + end + 2, p, tail ? Voice.PARTS : Voice.ARMOUR_PARTS, volume * .47f, pitch * .87f));
   }

   List<Cue> cues() {
      return List.copyOf(pending);
   }

   // Wreck meshes run along local Z. Start the first fragment at the struck azimuth and
   // distribute the remaining sections around the tilted shaft in the actual spin direction.
   public void fragments(List<AircraftBreakup.Loose> out, RotorStrike hit, BodyState body, BodyHandle handle,
                         Su25Debris.Kind kind, double distance, double speed, RandomSource random) {
      RotorStrike.Pose pose = hit.impact();
      Quat inverse = body.rotation().conjugate();
      Vec3 center = inverse.rotate(pose.center().subtract(body.position()));
      Vec3 axis = inverse.rotate(pose.axis());
      Vec3 offset = inverse.rotate(hit.point().subtract(pose.center()));
      Vec3 radial = offset.subtract(axis.multiply(offset.dot(axis)));
      Quat tilt = new Quat(axis.z(), 0, -axis.x(), 1 + axis.y());
      Vec3 base = tilt.conjugate().rotate(radial);
      double angle = Math.atan2(base.x(), base.z());
      for (int i = 0; i < blades; i++) {
         Quat turn = tilt.multiply(Quat.axisAngle(Vec3.Y, angle + direction * i * 2 * Math.PI / blades));
         Vec3 span = turn.rotate(Vec3.Z);
         Vec3 tangent = turn.rotate(Vec3.X).multiply(direction);
         double fraction = Math.min(1, speed);
         double fling = (1 + 16 * fraction) * (.72 + .28 * random.nextDouble());
         // The first piece loses more momentum against the obstacle.
         Vec3 v = tangent.multiply(fling * (i == 0 ? .32 : 1))
            .add(span.multiply(fling * (i == 0 ? -.21 : .08)))
            .add(axis.multiply((random.nextDouble() - .5) * 3 * fraction));
         Vec3 at = center.add(span.multiply(distance)).add(axis.multiply(distance * pose.slope()));
         out.add(new AircraftBreakup.Loose(kind, handle, at, turn, .8, 1, null, v));
      }
   }
}
