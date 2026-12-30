package ivf.forge.aircraft.frame;

import ivf.aircraft.crew.CrashTolerance;
import ivf.aircraft.crew.PilotPhysiology;
import ivf.aircraft.crew.SeatLoads;
import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.frame.Crew;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AircraftCrew {
   static final Logger LOG = LoggerFactory.getLogger("ivf-aircraft");
   private static final double LOGGED_PULSE = 6.0;
   private final AircraftEntity entity;
   private final Crew crew;
   private final boolean[] out;
   private boolean controlsLost;

   AircraftCrew(AircraftEntity entity, double fixedStep) {
      this.entity = entity;
      this.crew = new Crew(entity.definition(), fixedStep);
      this.out = new boolean[this.crew.size()];
   }

   public Crew model() {
      return this.crew;
   }

   public PilotPhysiology physiology(int station) {
      return this.crew.physiology(station);
   }

   public void restart() {
      for (int i = 0; i < this.crew.size(); i++) {
         this.crew.hold(i);
      }
   }

   public void afterTick(List<WorldSnapshot> history, PhysicsWorld world) {
      int n = this.crew.size();
      if (n != 0) {
         Vec3 gravity = world.config().gravity();
         AirframeContacts contacts = this.entity.structuralContacts();
         List<AirframeContacts.Impact> impacts = contacts == null ? List.of() : contacts.drainImpacts();
         boolean compromised = this.entity.crashProtectionLost();

         for (int i = 0; i < n; i++) {
            BodyHandle body = this.entity.crewBody(this.crew.station(i).body());
            if (body != null && !world.frozen(body)) {
               for (WorldSnapshot shot : history) {
                  BodyState s = shot.bodies().get(body.id());
                  if (s != null) {
                     this.crew.observe(i, s, shot.time(), gravity);
                  }
               }
            } else {
               this.crew.hold(i);
            }
         }

         LivingEntity[] men = new LivingEntity[n];
         Object[] who = new Object[n];
         boolean[] alive = new boolean[n];

         for (int ix = 0; ix < n; ix++) {
            LivingEntity man = this.entity.crewMember(ix);
            men[ix] = man;
            who[ix] = man == null ? null : man.getUUID();
            alive[ix] = man != null && man.isAlive();
         }

         Crew.Tick tick = this.crew.tick(0.05, who, alive);
         String type = this.entity.definition().id().toUpperCase(Locale.ROOT);

         for (int ix = 0; ix < n; ix++) {
            PilotPhysiology man = this.crew.physiology(ix);
            this.entity.crewState(ix, (float)man.vision(), (float)man.redout(), man.unconscious());
            if (man.unconscious() != this.out[ix]) {
               this.out[ix] = man.unconscious();
               LOG.info(
                  String.format(
                     Locale.ROOT,
                     "%s %s %s %s at %.1f g (%.1f g after the reflexes)",
                     type,
                     this.entity.physicsId(),
                     this.crew.station(ix).id(),
                     this.out[ix] ? "lost consciousness (G-LOC)" : "conscious again",
                     tick.sample(ix).gz(),
                     man.effectiveG()
                  )
               );
            }
         }

         boolean lost = this.entity.controllerUnconscious();
         if (lost != this.controlsLost) {
            this.controlsLost = lost;
            this.entity.controlsLost(lost);
         }

         for (int ixx = 0; ixx < n; ixx++) {
            SeatLoads.Sample sample = tick.sample(ixx);
            double harm = tick.harm(ixx);
            if (compromised && alive[ixx]) {
               BodyHandle body = this.entity.crewBody(this.crew.station(ixx).body());
               if (body != null && !world.frozen(body)) {
                  for (AirframeContacts.Impact hit : impacts) {
                     if (hit.body().equals(body.id())) {
                        double contactHarm = CrashTolerance.wreckImpactHarm(hit.equivalentSpeed());
                        harm = Math.max(harm, contactHarm);
                        if (contactHarm > 0.0) {
                           LOG.info(
                              "{} {} {} wreck contact: normal {} m/s, equivalent {} m/s, harm {}",
                              new Object[]{type, this.entity.physicsId(), this.crew.station(ixx).id(), hit.normalSpeed(), hit.equivalentSpeed(), contactHarm}
                           );
                        }
                     }
                  }
               }
            }

            if (sample.valid() || !(harm <= 0.0)) {
               if (sample.pulse() >= 6.0 || harm > 0.0) {
                  LOG.info(
                     String.format(
                        Locale.ROOT,
                        "%s %s %s crash pulse (%.1f, %.1f, %.1f) g over 50 ms, dv %.1f m/s in 0.25 s, injury %.2f, harm %.2f, destroys %s, disintegrates %s",
                        type,
                        this.entity.physicsId(),
                        this.crew.station(ixx).id(),
                        sample.pulseX(),
                        sample.pulseY(),
                        sample.pulseZ(),
                        sample.deltaV(),
                        CrashTolerance.injury(sample),
                        harm,
                        CrashTolerance.destroys(sample),
                        CrashTolerance.disintegrates(sample)
                     )
                  );
               }

               if (harm > 0.0 && men[ixx] != null && men[ixx].isAlive()) {
                  this.hurt(type, this.crew.station(ixx).id(), men[ixx], harm);
               }
            }
         }

         if (tick.destroys()) {
            SeatLoads.Sample worst = tick.sample(tick.worst());
            this.entity.crashed(String.format(Locale.ROOT, "crash, %.0f g pulse, %.0f m/s lost", worst.pulse(), worst.deltaV()), tick.disintegrates());
         }
      }
   }

   private void hurt(String type, String station, LivingEntity man, double harm) {
      boolean fatal = harm >= 1.0;
      man.hurt(crash(this.entity.level(), this.entity.definition().crashDamage()), fatal ? Float.MAX_VALUE : (float)(harm * man.getMaxHealth()));
      LOG.info(
         "{} {} {} {} {} in the crash (harm {})",
         new Object[]{
            type,
            this.entity.physicsId(),
            station,
            man.getName().getString(),
            man.isAlive() ? "hurt, health " + man.getHealth() : "killed",
            String.format(Locale.ROOT, "%.2f", harm)
         }
      );
      if (!man.isAlive()) {
         man.stopRiding();
      }
   }

   public static DamageSource crash(Level level, String type) {
      ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(type));
      return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(key).<DamageSource>map(DamageSource::new).orElseGet(() -> level.damageSources().flyIntoWall());
   }
}
