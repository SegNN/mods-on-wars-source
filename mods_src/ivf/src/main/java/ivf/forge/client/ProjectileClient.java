package ivf.forge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.particle.GunClass;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.QmpTowFlight;
import ivf.humvee.RocketFlight;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.projectile.ProjectileClock;
import ivf.render.projectile.ProjectilePath;
import ivf.render.projectile.ProjectileTrack;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ProjectileClient {
   static final ProjectileClient.ReferenceView GAMEPLAY_VIEW = ProjectileClient.ReferenceView.MODEL;
   static final double HOLD = 0.15;
   private static final Map<Long, ProjectileClient.Flight> FLIGHTS = new LinkedHashMap<>();
   private static final List<ProjectileClient.Pending> PENDING = new ArrayList<>();
   private static final List<ProjectileClient.Timed> TIMED = new ArrayList<>();
   private static final Map<String, Long> HEARD = new LinkedHashMap<>();
   private static final Map<String, Long> SEEN = new LinkedHashMap<>();
   private static final ProjectileClock CLOCK = new ProjectileClock();
   private static final Map<UUID, ProjectileClient.Source> VEHICLES = new HashMap<>();
   private static final Map<UUID, Long> LOOKUPS = new HashMap<>();
   private static final Map<String, List<ProjectileClient.Layer>> PROFILES = new HashMap<>();
   private static final Map<String, Long> COUNTS = new HashMap<>();
   private static ClientLevel level;
   private static long generation = -1L;
   private static long ticks;
   private static final double TRACER_FAR = 120.0;
   private static final ProjectilePath.Pose ENDED = new ProjectilePath.Pose(Vec3.ZERO, Vec3.Z, false);
   private static final double AHEAD = 96.0;

   private static void paired(Map<String, Long> mine, Map<String, Long> other, String key, long now) {
      Long them = other.remove(key);
      if (them == null) {
         mine.put(key, now);
         if (mine.size() > 256) {
            mine.remove(mine.keySet().iterator().next());
         }
      } else {
         count("shot_sound_pairs");
         COUNTS.merge("max_shot_sound_gap_ms", Math.abs(now - them) / 1000000L, Math::max);
      }
   }

   private ProjectileClient() {
   }

   public static Map<String, Long> diagnostics() {
      HashMap<String, Long> copy = new HashMap<>(COUNTS);
      copy.put("live", (long)FLIGHTS.size());
      copy.put("pending_effects", (long)PENDING.size());
      copy.put("pending_sounds", (long)TIMED.size());
      return Map.copyOf(copy);
   }

   private static void count(String name) {
      COUNTS.merge(name, 1L, Long::sum);
   }

   private static boolean prepare() {
      ClientLevel current = Minecraft.getInstance().level;
      if (level != current) {
         level = current;
         FLIGHTS.clear();
         COUNTS.clear();
         PENDING.clear();
         TIMED.clear();
         VEHICLES.clear();
         LOOKUPS.clear();
         CLOCK.reset();
         ticks = 0L;
      }

      return level != null;
   }

   public static void receive(WeaponNetwork.ProjectileFrame frame) {
      HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(frame.weapon());
      receive(frame, profile(weapon), weapon == HumveeWeaponSystem.Weapon.TOW, 0);
   }

   public static void receiveTracked(WeaponNetwork.ProjectileFrame frame) {
      HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(frame.weapon());

      receive(frame, switch (weapon) {
         case M2 -> "ocp762";
         case SMOKE -> "smoke";
         case TOW -> "tow";
         case TOS -> "tos";
         default -> "bmp2_ap";
      }, weapon == HumveeWeaponSystem.Weapon.TOW, 1);
   }

   public static void receiveAircraft(WeaponNetwork.ProjectileFrame frame) {
      receive(frame, HumveeWeaponSystem.Weapon.byId(frame.weapon()) == HumveeWeaponSystem.Weapon.TOW ? "tow" : "bmp2_ap", false, 2);
   }

   public static void receiveAircraft(WeaponNetwork.ProjectileFrame frame, int visual) {
      HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(frame.weapon());
      receive(
         frame,
         weapon == MountedWeapons.MORTAR_SLOT
            ? "mortar"
            : (
               weapon != HumveeWeaponSystem.Weapon.TOW
                  ? "bmp2_ap"
                  : (visual == 1 ? "hellfire" : (visual == 2 ? "sidewinder" : (visual == 3 ? "fab250" : (visual == 4 ? "fab500" : "tow"))))
            ),
         weapon == HumveeWeaponSystem.Weapon.TOW && GunClass.shooter(frame.vehicle()) instanceof TowedGunEntity,
         2
      );
   }

   private static void receive(WeaponNetwork.ProjectileFrame frame, String profile, boolean guided, int source) {
      if (prepare()) {
         ProjectileClient.Flight flight = FLIGHTS.get(frame.id());
         if (flight == null || flight.reference) {
            if (FLIGHTS.size() >= 512) {
               FLIGHTS.remove(FLIGHTS.keySet().iterator().next());
            }

            HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(frame.weapon());
            flight = new ProjectileClient.Flight(
               frame.id(),
               frame.vehicle(),
               frame.weapon(),
               profile,
               new ProjectileTrack(frame.launch() * fixedStep(), weapon == HumveeWeaponSystem.Weapon.SMOKE || weapon == HumveeWeaponSystem.Weapon.MK19),
               null,
               GAMEPLAY_VIEW
            );
            FLIGHTS.put(frame.id(), flight);
            flight.tracer = TracerClient.kind(source, frame);
            flight.speed = frame.path().nodes().get(0).velocity().length();
            if (flight.tracer >= 0) {
               TracerClient.revived(frame.id());
            }
         }

         if (!flight.track.accept(frame.age(), frame.path())) {
            count("stale_packets");
         } else {
            flight.received = Util.getNanos();
            if (frame.age() > flight.lastAge && frame.path().alive()) {
               ProjectilePath.Node last = frame.path().nodes().get(frame.path().nodes().size() - 1);
               flight.lastAge = frame.age();
               flight.lastPoint = last.point();
               flight.lastVelocity = last.velocity();
            }

            flight.guided = guided;
            if (guided && (frame.age() == 1 || flight.wireStart == null && frame.age() == 2)) {
               flight.wireStart = frame.path().nodes().get(0).point();
            }

            CLOCK.arrival(flight.track.at(frame.age(), 1.0), ticks);
            count("packets");
            count("packets_" + HumveeWeaponSystem.Weapon.byId(frame.weapon()).name());
         }
      }
   }

   public static void schedule(MountedWeapons.Effect effect, Consumer<MountedWeapons.Effect> play) {
      if (prepare() && effect.step() >= 0L) {
         if (PENDING.size() >= 1024) {
            ProjectileClient.Pending oldest = PENDING.remove(0);
            oldest.play().accept(oldest.effect());
            count("effects_overflow");
         }

         PENDING.add(new ProjectileClient.Pending(effect, play, Util.getNanos()));
      } else {
         play.accept(effect);
      }
   }

   public static void at(UUID vehicle, long step, Runnable play) {
      if (prepare() && step >= 0L) {
         if (TIMED.size() >= 1024) {
            TIMED.remove(0).play().run();
            count("sounds_overflow");
         }

         TIMED.add(new ProjectileClient.Timed(vehicle, step, play, Util.getNanos()));
      } else {
         play.run();
      }
   }

   private static double due(MountedWeapons.Effect effect) {
      double base = effect.step() * fixedStep();
      if (effect.impact() && effect.hit() != null && effect.age() > 0) {
         ProjectileClient.Flight flight = FLIGHTS.get(effect.projectile());
         ProjectilePath path = flight != null && !flight.reference ? flight.track.frame(effect.age()) : null;
         if (path != null) {
            ProjectilePath.Node nearest = null;
            double best = Double.POSITIVE_INFINITY;

            for (ProjectilePath.Node node : path.nodes()) {
               double d = node.point().subtract(effect.hit()).lengthSquared();
               if (d < best) {
                  best = d;
                  nearest = node;
               }
            }

            return base + (effect.age() - 1 + nearest.time()) * 0.05;
         }
      }

      return base + effect.age() * 0.05;
   }

   private static void release(float partial) {
      long now = Util.getNanos();
      Iterator<ProjectileClient.Timed> iterator = TIMED.iterator();

      while (iterator.hasNext()) {
         ProjectileClient.Timed timed = iterator.next();
         double time = presentation(timed.vehicle(), partial);
         boolean overdue = now - timed.received() > 1000000000L;
         if (Double.isNaN(time) || !(time < timed.step() * fixedStep()) || overdue) {
            iterator.remove();
            count(overdue ? "sounds_overdue" : "sounds_on_time");
            COUNTS.merge("max_sound_delay_ms", (now - timed.received()) / 1000000L, Math::max);
            paired(HEARD, SEEN, timed.vehicle() + ":" + timed.step(), now);
            timed.play().run();
         }
      }

      if (!PENDING.isEmpty()) {
         Iterator<ProjectileClient.Pending> pendingIt = PENDING.iterator();

         while (pendingIt.hasNext()) {
            ProjectileClient.Pending pending = pendingIt.next();
            boolean clocked = clocked(pending.effect());
            double time = clocked ? presentation(pending.effect().vehicle(), partial) : Double.NaN;
            boolean overdue = now - pending.received() > 1000000000L;
            if (Double.isNaN(time) || !(time < due(pending.effect())) || overdue) {
               pendingIt.remove();
               count(!clocked ? "effects_unclocked" : (overdue ? "effects_overdue" : "effects_on_time"));
               COUNTS.merge("max_effect_delay_ms", (now - pending.received()) / 1000000L, Math::max);
               if (pending.effect().age() == 0 && !pending.effect().impact()) {
                  paired(SEEN, HEARD, pending.effect().vehicle() + ":" + pending.effect().step(), now);
               }

               pending.play().accept(pending.effect());
            }
         }
      }
   }

   private static boolean clocked(MountedWeapons.Effect effect) {
      if (timeline(effect.vehicle()) != null) {
         return true;
      } else {
         ProjectileClient.Flight flight = FLIGHTS.get(effect.projectile());
         return flight != null && !flight.reference;
      }
   }

   private static double fixedStep() {
      VehicleWorld world = VehicleWorld.find(level);
      return world == null ? 0.008333333333333333 : world.physics().config().fixedStep();
   }

   private static double presentation(UUID vehicle, float partial) {
      VehiclePoseBuffer timeline = timeline(vehicle);
      VehicleWorld world = VehicleWorld.find(level);
      return timeline != null && world != null && timeline.ready()
         ? timeline.presentationTime(world.clientRenderTick() + partial)
         : CLOCK.time((float)ticks + partial);
   }

   private static VehiclePoseBuffer timeline(UUID id) {
      ProjectileClient.Source source = VEHICLES.get(id);
      if (source != null && !source.entity().isRemoved() && source.entity().level() == level) {
         VehiclePoseBuffer timeline = timeline(source.entity());
         if (timeline != source.timeline()) {
            VEHICLES.put(id, new ProjectileClient.Source(source.entity(), timeline));
         }

         return timeline;
      } else {
         Long looked = LOOKUPS.put(id, ticks);
         if (looked == null || looked != ticks) {
            for (Entity candidate : level.entitiesForRendering()) {
               if ((candidate instanceof HumveeEntity || candidate instanceof Bmp2Entity || candidate instanceof AircraftEntity)
                  && candidate.getUUID().equals(id)) {
                  VehiclePoseBuffer timeline = timeline(candidate);
                  VEHICLES.put(id, new ProjectileClient.Source(candidate, timeline));
                  return timeline;
               }
            }
         }

         return source == null ? null : source.timeline();
      }
   }

   private static VehiclePoseBuffer timeline(Entity entity) {
      return entity instanceof HumveeEntity h
         ? h.poseBuffer
         : (
            entity instanceof Bmp2Entity b
               ? b.assembly().timeline()
               : (
                  entity instanceof Su25Entity s
                     ? s.assembly().timeline()
                     : (entity instanceof Ah1zEntity a ? a.assembly().timeline() : (entity instanceof Mi8Entity m ? m.assembly().timeline() : null))
               )
         );
   }

   public static void reference(String profile, Vec3 point, Vec3 direction, long id, ProjectileClient.ReferenceView view) {
      if (Boolean.getBoolean("ivf.armamentSmoke") && prepare()) {
         ProjectilePath path = new ProjectilePath(List.of(new ProjectilePath.Node(0.0, point, direction), new ProjectilePath.Node(1.0, point, direction)), true);
         FLIGHTS.put(id, new ProjectileClient.Flight(id, new UUID(0L, 1L), HumveeWeaponSystem.Weapon.M2.ordinal(), profile, null, path, view));
      }
   }

   static void clearReferences() {
      if (Boolean.getBoolean("ivf.armamentSmoke")) {
         FLIGHTS.values().removeIf(f -> f.reference);
      }
   }

   private static String profile(HumveeWeaponSystem.Weapon weapon) {
      return switch (weapon) {
         case SMOKE -> "smoke";
         case TOW -> "tow";
         default -> "ap";
         case MK19 -> "grenade";
         case PKT -> "ocp762";
         case GRAD, TURNTABLE -> "grad";
      };
   }

   private static RocketFlight rocket(String profile) {
      return "tos".equals(profile) ? RocketFlight.TOS : ("grad".equals(profile) ? RocketFlight.GRAD : null);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END && prepare()) {
         ticks++;
         long now = Util.getNanos();
         FLIGHTS.values().removeIf(f -> f.reference ? now - f.received > 150000000L : now - f.received > 5000000000L);
         release(0.0F);

         for (ProjectileClient.Flight flight : FLIGHTS.values()) {
            if (flight.guided && flight.line != null) {
               ahead(flight);
            }
         }

         if (FLIGHTS.isEmpty() && PENDING.isEmpty() && TIMED.isEmpty()) {
            VEHICLES.clear();
            LOOKUPS.clear();
         }
      }
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      boolean solid = event.getStage() == Stage.AFTER_ENTITIES;
      boolean blended = event.getStage() == Stage.AFTER_PARTICLES;
      if ((solid || blended) && prepare()) {
         if (solid) {
            release(event.getPartialTick());
         }

         if (!FLIGHTS.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.world.phys.Vec3 camera = event.getCamera().getPosition();
            PoseStack stack = event.getPoseStack();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            HashSet<RenderType> used = new HashSet<>();
            int skyDarken = skyDarken(event.getPartialTick());
            boolean pack = IrisCompat.shaderPackInUse();

            for (int pass = solid ? 0 : 1; pass < (solid ? 1 : 2); pass++) {
               used.clear();
               Iterator<ProjectileClient.Flight> iterator = FLIGHTS.values().iterator();

               while (iterator.hasNext()) {
                  ProjectileClient.Flight flight = iterator.next();
                  ProjectilePath.Pose pose = solid ? pose(flight, event.getPartialTick()) : flight.renderedPose;
                  if (solid && flight.guided && pose != null && pose != ENDED) {
                     flight.line = pose;
                     pose = AtgmClient.drawn(
                        flight.id, flight.vehicle, flight.wireStart, pose, flight.presented - flight.track.launch(), remaining(flight, pose)
                     );
                  }

                  if (solid) {
                     flight.renderedPose = pose;
                  }

                  if (pose == ENDED) {
                     if (flight.guided) {
                        AtgmClient.ended(flight.id, end(flight));
                     }

                     if (flight.tracer >= 0) {
                        tracerEnded(flight, event.getPartialTick());
                     }

                     iterator.remove();
                  } else if (pose != null) {
                     if (solid && flight.tracer >= 0) {
                        tracer(flight, pose, camera);
                     }

                     RocketFlight burning = solid ? rocket(flight.profile) : null;
                     double motorAge = flight.presented - flight.track.launch();
                     double bore = burning == RocketFlight.GRAD ? 0.62 : 1.0;
                     if (burning != null && motorAge >= burning.boostTicks / 20.0) {
                        burning = null;
                     }

                     if (burning != null) {
                        Vec3 md = pose.direction().normalized();
                        TracerClient.motor(
                           pose.point().x(),
                           pose.point().y(),
                           pose.point().z(),
                           md.x(),
                           md.y(),
                           md.z(),
                           motorAge,
                           motorAge * (burning.launchSpeed + burning.thrustPerTick * motorAge * 10.0),
                           bore
                        );
                     }

                     if (burning != null && flight.motorTick != ticks) {
                        flight.motorTick = ticks;
                        Vec3 d = pose.direction().normalized();
                        double speed = burning.launchSpeed + burning.thrustPerTick * motorAge * 20.0;
                        VehicleParticleClient.weaponTrail(
                           flight.id, "ivf_tos_motor", pose.point(), QmpTowFlight.facing(d), d.multiply(speed * 0.05), bore, Map.of("ivf_burning", 1.0)
                        );
                     }

                     if (!(camera.distanceToSqr(new net.minecraft.world.phys.Vec3(pose.point().x(), pose.point().y(), pose.point().z())) > 25600.0)) {
                        Quat q = facing(pose.direction());
                        Vec3 point = pose.point();
                        BlockPos block = BlockPos.containing(point.x(), point.y(), point.z());
                        int light = LevelRenderer.getLightColor(level, block);
                        float skyBrightness = Math.max(0.0F, (level.getBrightness(LightLayer.SKY, block) - 15 * skyDarken / 11.0F) / 15.0F);
                        float flareAlpha = Math.min(1.0F, 1.0F - skyBrightness);
                        if (Boolean.getBoolean("ivf.armamentSmoke")) {
                           COUNTS.put("sky_darken", (long)skyDarken);
                           COUNTS.put("sky_brightness", (long)level.getBrightness(LightLayer.SKY, block));
                           COUNTS.put("flare_alpha_milli", (long)(1000.0F * flareAlpha));
                        }

                        stack.pushPose();
                        stack.translate(point.x() - camera.x, point.y() - camera.y, point.z() - camera.z);
                        stack.mulPose(new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()));
                        if (Boolean.getBoolean("ivf.armamentSmoke")) {
                           checkAlignment(flight, stack, pass);
                        }

                        for (ProjectileClient.Layer layer : layers(flight.profile)) {
                           if (layer.flare() == (pass == 1)
                              && (!layer.emissive() || flight.tracer == -2)
                              && (flight.view != ProjectileClient.ReferenceView.MODEL || !layer.flare())
                              && (flight.view != ProjectileClient.ReferenceView.FLARES || layer.flare())
                              && (!layer.flare() || !(flareAlpha <= 0.0F) && !pack)) {
                              RenderType type = layer.emissive()
                                 ? (
                                    pack
                                       ? ProjectileRenderTypes.packGlow(layer.texture(), Mode.TRIANGLES)
                                       : ProjectileRenderTypes.light(layer.texture(), layer.flare())
                                 )
                                 : RenderType.entityCutout(layer.texture());
                              VertexConsumer buffer = buffers.getBuffer(type);
                              used.add(type);
                              draw(layer, stack, buffer, layer.emissive() ? 15728880 : light, layer.flare() ? flareAlpha : 1.0F);
                              count("mesh_draws");
                              if (layer.emissive()) {
                                 count(layer.flare() ? "flare_draws" : "glow_draws");
                              }

                              if (layer.flare()) {
                                 count(flight.reference ? "reference_flare_draws" : "server_flare_draws");
                              }
                           }
                        }

                        stack.popPose();
                        if (pass == 1) {
                           if (flight.draws == 0 && !flight.reference && flight.track.frame(1) != null) {
                              COUNTS.merge("first_draw_lag_ms_" + flight.profile, Math.round((flight.presented - flight.track.launch()) * 1000.0), Math::max);
                           }

                           flight.draws++;
                           count("rendered_" + flight.profile);
                           if (!flight.reference) {
                              count("rendered_server_" + HumveeWeaponSystem.Weapon.byId(flight.weapon).name());
                           }
                        }
                     }
                  }
               }

               used.forEach(buffers::endBatch);
            }
         }
      }
   }

   private static void tracer(ProjectileClient.Flight flight, ProjectilePath.Pose pose, net.minecraft.world.phys.Vec3 camera) {
      Vec3 p = pose.point();
      Vec3 d = pose.direction();
      double flown = flight.presented - flight.track.launch();
      if (!flight.reference
         && flight.lastPoint != null
         && !flight.track.terminated()
         && flight.presented > flight.track.newest()
         && camera.distanceToSqr(flight.lastPoint.x(), flight.lastPoint.y(), flight.lastPoint.z()) > 14400.0) {
         double dt = flight.presented - flight.track.newest();
         Vec3 v = flight.lastVelocity;
         p = new Vec3(flight.lastPoint.x() + v.x() * dt, flight.lastPoint.y() + v.y() * dt - 4.905 * dt * dt, flight.lastPoint.z() + v.z() * dt);
      }

      if (!Double.isNaN(flown)) {
         TracerClient.add(flight.tracer, flight.id, p.x(), p.y(), p.z(), d.x(), d.y(), d.z(), flown, flight.speed);
      }
   }

   private static void tracerEnded(ProjectileClient.Flight flight, float partial) {
      if (!flight.reference) {
         if (flight.track.terminated()) {
            Vec3 at = end(flight);
            if (at != null) {
               TracerClient.hit(flight.tracer, HumveeWeaponSystem.Weapon.byId(flight.weapon) == HumveeWeaponSystem.Weapon.MK19, at.x(), at.y(), at.z());
            }
         } else if (flight.lastPoint != null) {
            Vec3 p = flight.lastPoint;
            Vec3 v = flight.lastVelocity;
            TracerClient.ghost(
               flight.tracer,
               flight.id,
               p.x(),
               p.y(),
               p.z(),
               v.x(),
               v.y(),
               v.z(),
               flight.track.newest(),
               flight.presented,
               (float)level.getGameTime() + partial,
               flight.track.launch(),
               flight.speed
            );
         }
      }
   }

   public static void flights(ProjectileClient.FlightView view) {
      if (level != null && level == Minecraft.getInstance().level) {
         for (ProjectileClient.Flight f : FLIGHTS.values()) {
            ProjectilePath.Pose pose = f.renderedPose;
            if (!f.reference && pose != null && pose != ENDED && !Double.isNaN(f.presented)) {
               ProjectileClient.Source source = VEHICLES.get(f.vehicle);
               view.flight(f.id, f.vehicle, source == null ? null : source.entity(), f.weapon, f.profile, pose.point(), f.presented);
            }
         }
      }
   }

   private static ProjectilePath.Pose pose(ProjectileClient.Flight flight, float partial) {
      if (flight.reference) {
         return flight.fixture.sample(0.0);
      } else {
         double time = presentation(flight.vehicle, partial);
         if (Double.isNaN(time)) {
            return null;
         } else {
            flight.presented = time;
            ProjectileTrack.Sample sample = flight.track.sample(time);

            return switch (sample.phase()) {
               case BEFORE -> null;
               case FLYING -> sample.pose();
               case HOLDING -> {
                  if (time - flight.track.newest() > 0.15) {
                     count("starved_ends");
                     yield ENDED;
                  } else {
                     count("holding_frames");
                     count("holding_frames_" + flight.profile);
                     yield sample.pose();
                  }
               }
               case ENDED -> {
                  if (flight.draws == 0 && !flight.glimpsed) {
                     flight.glimpsed = true;
                     yield flight.track.terminalGlimpse();
                  } else {
                     yield ENDED;
                  }
               }
            };
         }
      }
   }

   private static double remaining(ProjectileClient.Flight flight, ProjectilePath.Pose line) {
      double best = Double.POSITIVE_INFINITY;
      Vec3 p = line.point();
      if (flight.ahead != null) {
         best = flight.ahead.subtract(p).length();
      }

      Vec3 end = end(flight);
      if (end != null) {
         best = Math.min(best, end.subtract(p).length());
      }

      return best;
   }

   private static Vec3 end(ProjectileClient.Flight flight) {
      if (flight.end == null && flight.track.terminated()) {
         ProjectileTrack.Sample sample = flight.track.sample(flight.track.newest() + 1.0);
         if (sample.pose() != null) {
            flight.end = sample.pose().point();
         }
      }

      return flight.end;
   }

   private static void ahead(ProjectileClient.Flight flight) {
      Vec3 p = flight.line.point();
      Vec3 d = flight.line.direction();
      double t = GunSight.blocks(level, p.x(), p.y(), p.z(), d.x(), d.y(), d.z(), 96.0);
      ProjectileClient.Source source = VEHICLES.get(flight.vehicle);
      if (source != null) {
         t = Math.min(t, GunSight.entities(level, source.entity(), p.x(), p.y(), p.z(), d.x(), d.y(), d.z(), 0.0, Math.min(t, 96.0)));
      }

      flight.ahead = t <= 96.0 ? p.add(d.multiply(t)) : null;
   }

   private static void checkAlignment(ProjectileClient.Flight flight, PoseStack stack, int pass) {
      if (flight.profile.equals("ap") || flight.profile.equals("ocp762")) {
         List<ProjectileClient.Layer> source = layers(flight.profile);
         if (pass == 0) {
            Vec3 center = source.stream().filter(l -> !l.emissive() && l.mesh().name().equals("#bodyModel")).findFirst().orElseThrow().mesh().bounds().center();
            flight.modelOrigin = stack.last().pose().transformPosition(new Vector3f((float)center.x(), (float)center.y(), (float)center.z()));
         } else {
            List<ProjectileClient.Layer> flares = source.stream().filter(ProjectileClient.Layer::flare).toList();
            Vec3 center = Vec3.ZERO;

            for (ProjectileClient.Layer flare : flares) {
               center = center.add(flare.mesh().bounds().center());
            }

            center = center.multiply(1.0 / flares.size());
            Vector3f effectOrigin = stack.last().pose().transformPosition(new Vector3f((float)center.x(), (float)center.y(), (float)center.z()));
            double error = flight.modelOrigin.distance(effectOrigin);
            COUNTS.merge("max_alignment_um", Math.round(error * 1000000.0), Math::max);
            count(flight.reference ? "alignment_reference_frames" : "alignment_server_frames");
            if (error > 1.0E-5) {
               throw new IllegalStateException("Projectile model/flare centers diverged: " + error);
            }
         }
      }
   }

   private static int skyDarken(float partialTick) {
      double rain = 1.0 - level.getRainLevel(partialTick) * 5.0 / 16.0;
      double thunder = 1.0 - level.getThunderLevel(partialTick) * 5.0 / 16.0;
      double daylight = 0.5 + 2.0 * Mth.clamp(Mth.cos(level.getTimeOfDay(partialTick) * (float) (Math.PI * 2)), -0.25, 0.25);
      return (int)((1.0 - daylight * rain * thunder) * 11.0);
   }

   private static void draw(ProjectileClient.Layer layer, PoseStack stack, VertexConsumer buffer, int light, float alpha) {
      List<ObjModel.Vertex> vertices = layer.mesh().vertices();
      int c = layer.color();
      Pose matrix = stack.last();

      for (int i = 0; i < vertices.size(); i += 3) {
         for (int corner = 0; corner < (layer.emissive() ? 3 : 4); corner++) {
            int index = i + Math.min(corner, 2);
            ObjModel.Vertex v = vertices.get(index);
            Vec3 p = v.position();
            Vec3 n = v.normal();
            buffer.vertex(matrix.pose(), (float)p.x(), (float)p.y(), (float)p.z())
               .color(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, (int)(255.0F * alpha))
               .uv((float)v.u(), (float)v.v())
               .overlayCoords(OverlayTexture.NO_OVERLAY)
               .uv2(light)
               .normal(matrix.normal(), (float)n.x(), (float)n.y(), (float)n.z())
               .endVertex();
         }
      }
   }

   private static List<ProjectileClient.Layer> layers(String name) {
      ForgeModelResources resources = ForgeModelResources.get();
      if (generation != resources.generation()) {
         generation = resources.generation();
         PROFILES.clear();
      }

      return PROFILES.computeIfAbsent(
         name,
         key -> {
            try {
               List var19;
               try (InputStreamReader input = new InputStreamReader(
                     Minecraft.getInstance().getResourceManager().getResourceOrThrow(new ResourceLocation("ivf:effects/source_projectiles.json")).open(),
                     StandardCharsets.UTF_8
                  )) {
                  JsonObject profile = JsonParser.parseReader(input).getAsJsonObject().getAsJsonObject(key);
                  if (profile == null) {
                     throw new IllegalArgumentException("Unknown source projectile " + key);
                  }

                  ObjModel model = resources.model(profile.get("model").getAsString());
                  ResourceLocation texture = new ResourceLocation(profile.get("texture").getAsString());
                  ArrayList<ProjectileClient.Layer> result = new ArrayList<>();

                  for (ObjModel.Mesh mesh : model.meshes()) {
                     if (visible(profile, mesh.name())) {
                        result.add(new ProjectileClient.Layer(mesh, texture, 16777215, false, false));

                        for (JsonElement item : profile.getAsJsonArray("lightObjects")) {
                           JsonObject light = item.getAsJsonObject();
                           if (light.get("objectName").getAsString().equals(mesh.name())) {
                              int color = Integer.parseUnsignedInt(light.has("color") ? light.get("color").getAsString() : "FFFFFF", 16);
                              if (light.has("emissive") && light.get("emissive").getAsBoolean()) {
                                 result.add(
                                    new ProjectileClient.Layer(overlay(mesh), new ResourceLocation("mts:textures/rendering/light.png"), color, true, false)
                                 );
                              }

                              if (light.has("blendableComponents")) {
                                 for (JsonElement component : light.getAsJsonArray("blendableComponents")) {
                                    JsonObject d = component.getAsJsonObject();
                                    if (number(d, "flareHeight", 0.0) > 0.0) {
                                       result.add(
                                          new ProjectileClient.Layer(
                                             flare(d), new ResourceLocation("mts:textures/rendering/lensflare.png"), color, true, true
                                          )
                                       );
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (Boolean.getBoolean("ivf.armamentSmoke")) {
                     COUNTS.put("flare_layers_" + key, result.stream().filter(ProjectileClient.Layer::flare).count());
                  }

                  var19 = List.copyOf(result);
               }

               return var19;
            } catch (IOException var18) {
               throw new IllegalStateException("Original projectile resource", var18);
            }
         }
      );
   }

   private static boolean visible(JsonObject profile, String mesh) {
      for (JsonElement item : profile.getAsJsonArray("animatedObjects")) {
         JsonObject object = item.getAsJsonObject();
         if (mesh.equals(object.get("objectName").getAsString())) {
            for (JsonElement a : object.getAsJsonArray("animations")) {
               JsonObject animation = a.getAsJsonObject();
               if (animation.get("animationType").getAsString().equals("visibility")) {
                  double value = 0.0;
                  if (animation.get("variable").getAsString().startsWith("!")) {
                     value = 1.0;
                  }

                  if (value < number(animation, "clampMin", 0.0) || value > number(animation, "clampMax", 0.0)) {
                     return false;
                  }
               }
            }
         }
      }

      return true;
   }

   private static ObjModel.Mesh overlay(ObjModel.Mesh mesh) {
      ArrayList<ObjModel.Vertex> vertices = new ArrayList<>();

      for (int i = 0; i < mesh.vertices().size(); i++) {
         ObjModel.Vertex v = mesh.vertices().get(i);
         int slot = i % 6;
         double u = slot != 0 && slot != 1 && slot != 3 ? 0.0 : 1.0;
         double texV = slot != 0 && slot != 3 && slot != 5 ? 0.0 : 1.0;
         vertices.add(new ObjModel.Vertex(v.position().add(v.normal().multiply(0.001)), v.normal(), u, texV));
      }

      return new ObjModel.Mesh(0, mesh.name() + "_light", "", vertices, ObjModel.boundsOf(vertices.stream().map(ObjModel.Vertex::position).toList()));
   }

   private static ObjModel.Mesh flare(JsonObject d) {
      Vec3 axis = vector(d, "axis");
      Quat rotation = facing(axis);
      Vec3 center = vector(d, "pos").add(axis.multiply(0.002));
      double w = number(d, "flareWidth", 1.0);
      double h = number(d, "flareHeight", 1.0);
      ArrayList<ObjModel.Vertex> vertices = new ArrayList<>();
      int[] order = new int[]{0, 1, 2, 0, 2, 3};
      double[][] points = new double[][]{{0.5, -0.5, 1.0, 1.0}, {0.5, 0.5, 1.0, 0.0}, {-0.5, 0.5, 0.0, 0.0}, {-0.5, -0.5, 0.0, 1.0}};

      for (int index : order) {
         double[] v = points[index];
         vertices.add(new ObjModel.Vertex(center.add(rotation.rotate(new Vec3(v[0] * w, v[1] * h, 0.0))), axis.normalized(), v[2], v[3]));
      }

      return new ObjModel.Mesh(0, "source_flare", "", vertices, ObjModel.boundsOf(vertices.stream().map(ObjModel.Vertex::position).toList()));
   }

   private static double number(JsonObject d, String name, double fallback) {
      return d.has(name) ? d.get(name).getAsDouble() : fallback;
   }

   private static Vec3 vector(JsonObject d, String name) {
      JsonArray a = d.getAsJsonArray(name);
      return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
   }

   private static Quat facing(Vec3 v) {
      return Quat.axisAngle(Vec3.Y, Math.atan2(v.x(), v.z())).multiply(Quat.axisAngle(Vec3.X, -Math.atan2(v.y(), Math.hypot(v.x(), v.z()))));
   }

   private static final class Flight {
      final long id;
      final UUID vehicle;
      final int weapon;
      final String profile;
      final boolean reference;
      final ProjectileClient.ReferenceView view;
      final ProjectileTrack track;
      final ProjectilePath fixture;
      long received;
      int draws;
      boolean glimpsed;
      Vector3f modelOrigin;
      double presented = Double.NaN;
      long motorTick = -1L;
      ProjectilePath.Pose renderedPose;
      boolean guided;
      Vec3 wireStart;
      Vec3 ahead;
      Vec3 end;
      ProjectilePath.Pose line;
      byte tracer = -2;
      double speed;
      Vec3 lastPoint;
      Vec3 lastVelocity;
      int lastAge;

      Flight(long id, UUID vehicle, int weapon, String profile, ProjectileTrack track, ProjectilePath fixture, ProjectileClient.ReferenceView view) {
         this.id = id;
         this.vehicle = vehicle;
         this.weapon = weapon;
         this.profile = profile;
         this.track = track;
         this.fixture = fixture;
         this.reference = fixture != null;
         this.view = view;
         this.received = Util.getNanos();
      }
   }

   public interface FlightView {
      void flight(long var1, UUID var3, Entity var4, int var5, String var6, Vec3 var7, double var8);
   }

   private record Layer(ObjModel.Mesh mesh, ResourceLocation texture, int color, boolean emissive, boolean flare) {
   }

   private record Pending(MountedWeapons.Effect effect, Consumer<MountedWeapons.Effect> play, long received) {
   }

   static enum ReferenceView {
      COMBINED,
      MODEL,
      FLARES;
   }

   private record Source(Entity entity, VehiclePoseBuffer timeline) {
   }

   private record Timed(UUID vehicle, long step, Runnable play, long received) {
   }
}
