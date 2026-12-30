package ivf.forge.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.AtgmClient;
import ivf.forge.client.CameraShakeClient;
import ivf.forge.client.TracerClient;
import ivf.forge.client.WeaponAimClient;
import ivf.forge.client.haze.HeatHaze;
import ivf.forge.client.light.GlowLights;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleParticleTypes;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.EngineIntake;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.PitBikeSpec;
import ivf.humvee.RocketTruck;
import ivf.humvee.VehiclePoseBuffer;
import ivf.humvee.VehicleWater;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.Bmp2Spec;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.tracks.TrackedStowage;
import ivf.render.particle.ParticleBudget;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.AbstractGlassBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.lwjgl.opengl.GL11;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class VehicleParticleClient {
   private static final Map<UUID, VehicleParticleClient.Emitter> EMITTERS = new HashMap<>();
   private static final Map<UUID, Vec3> DECKS = new HashMap<>();
   private static final Map<UUID, Boolean> HYDROLOCKED = new HashMap<>();
   private static final Map<UUID, double[]> WATER_SEEN = new HashMap<>();
   private static final Map<String, VehicleParticleClient.Emitter> REFERENCE_EMITTERS = new HashMap<>();
   private static final Map<Long, VehicleParticleClient.Persisted> PROJECTILES = new HashMap<>();
   private static final List<VehicleParticleClient.Persisted> IMPACTS = new ArrayList<>();
   private static final Map<Long, VehicleParticleClient.Persisted> TRAILS = new HashMap<>();
   private static final List<VehicleParticleClient.DelayedFlash> FLASHES = new ArrayList<>();
   private static final Map<UUID, VehicleParticleClient.CooldownSmoke> COOLDOWNS = new HashMap<>();
   private static final List<VehicleParticleClient.Deferred> DEFERRED = new ArrayList<>();
   private static int fastForward;
   private static final Map<String, Long> COUNTS = new HashMap<>();
   private static final ParticleBudget BUDGET = new ParticleBudget();
   private static final String[] WHEELS = new String[]{"left-front", "left-rear", "right-front", "right-rear"};
   private static SpriteSet sprites;
   private static ClientLevel level;
   private static long lastTick = Long.MIN_VALUE;
   private static long shots;
   private static long impacts;
   private static long smoke;
   private static List<Vec3> referencePositions;
   private static final boolean COUNT_RENDER = Boolean.getBoolean("ivf.armamentSmoke") || Boolean.getBoolean("ivf.aircraftDamageSmoke");
   private static final ResourceLocation MISSING_SPRITE = new ResourceLocation("minecraft:missingno");
   private static boolean landmark;
   private static boolean sure;
   static final double PACK_FLARE = 4.0;
   static final boolean PACK_FLARES_OFF = !Boolean.getBoolean("ivf.packFlares");
   static final double CASING_RANGE = 32.0;
   static final int CASING_LIFE = 60;
   private static Vec3 carry;
   private static double carriedFrom;
   public static Vec3 lastMortarBurst;
   static final double TOS_FIREBALL = 14.0;
   static final double TOS_EMBERS = 0.25;
   static final double FAR_FROM = 200.0;
   static final double FAR_MAX = 6.0;
   static final double FAR_POWER = 0.7;
   static final double HIT_MAX = 24.0;
   static final double GRENADE_SPEED = 300.0;
   private static final Map<UUID, Vec3> STOWAGE_TOPS = new HashMap<>();
   private static final double EXHAUST_IDLE_CHANCE = 0.027777777777777776;
   private static final double EXHAUST_LOAD_CHANCE = 0.1;
   private static int exhaustPuffs;
   public static VehicleParticleClient.Wind wind;
   private static boolean weaponLod;
   private static double lodDistance;
   static final double LOD_ANGLE = 0.0033333333333333335;
   static final double LOD_RANGE = 250.0;
   static final double BUSY = 0.35;
   static final double BUSY_LEAST = 0.35;
   private static double lodThin = 1.0;

   private VehicleParticleClient() {
   }

   @SubscribeEvent
   public static void providers(RegisterParticleProvidersEvent event) {
      event.registerSpriteSet((ParticleType)VehicleParticleTypes.SOURCE.get(), set -> {
         sprites = set;
         return (o, l, x, y, z, dx, dy, dz) -> null;
      });
   }

   @SubscribeEvent
   public static void reload(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> {
         SourceParticleDefinitions.reload(manager);
         clear();
      });
   }

   public static VehicleParticleClient.Diagnostics diagnostics() {
      HashMap<String, Long> counts = new HashMap<>(COUNTS);

      for (String key : List.of(
         "flash",
         "muzzle",
         "casing",
         "tracer",
         "dust",
         "skid",
         "splash",
         "exhaust",
         "start",
         "impact",
         "armor",
         "detachment",
         "debris",
         "spark",
         "fastener",
         "blast",
         "screen",
         "model",
         "source",
         "burst",
         "trail",
         "weapon_lod_skipped"
      )) {
         counts.putIfAbsent(key, 0L);
      }

      return new VehicleParticleClient.Diagnostics(
         Map.copyOf(counts), shots, impacts, smoke, BUDGET.live(), EMITTERS.size() + PROJECTILES.size() + IMPACTS.size()
      );
   }

   private static void clear() {
      WreckSmokeDefinitions.clear();
      RotorWashDefinitions.clear();
      ParticleCollisionSpace.clear();
      EMITTERS.clear();
      DECKS.clear();
      STOWAGE_TOPS.clear();
      HYDROLOCKED.clear();
      WATER_SEEN.clear();
      REFERENCE_EMITTERS.clear();
      PROJECTILES.clear();
      TRAILS.clear();
      IMPACTS.clear();
      FLASHES.clear();
      COOLDOWNS.clear();
      DEFERRED.clear();
      COUNTS.clear();
      BUDGET.clear();
      level = null;
      lastTick = Long.MIN_VALUE;
      smoke = 0L;
      impacts = 0L;
      shots = 0L;
   }

   private static Minecraft prepare() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         clear();
         return null;
      } else {
         if (level != mc.level) {
            clear();
            level = mc.level;
         }

         if (SourceParticleDefinitions.profiles.isEmpty()) {
            SourceParticleDefinitions.reload(mc.getResourceManager());
         }

         int wind = WreckSmokeDefinitions.wind(level.getDayTime() / 24000L);
         SourceParticle.STEADY_X = WreckSmokeDefinitions.windX(wind);
         SourceParticle.STEADY_Z = WreckSmokeDefinitions.windZ(wind);
         ParticleStatus setting = (ParticleStatus)mc.options.particles().get();
         BUDGET.begin(
            level.getGameTime(),
            setting == ParticleStatus.MINIMAL
               ? ParticleBudget.Quality.MINIMAL
               : (
                  setting == ParticleStatus.DECREASED
                     ? ParticleBudget.Quality.REDUCED
                     : (SourceParticle.pack(level) ? ParticleBudget.Quality.PACK : ParticleBudget.Quality.ALL)
               )
         );
         return mc;
      }
   }

   static void emitChild(JsonObject d, VehicleParticleClient.Context c, String category) {
      if (fastForward == 0) {
         emit(d, c, category, true);
      }
   }

   public static Particle referenceTowSmoke(Vec3 point) {
      if (Boolean.getBoolean("ivf.towVisualSmoke") && prepare() != null && sprites != null) {
         JsonObject d = SourceParticleDefinitions.profile("usa_bgm71tow_ammo")
            .stream()
            .filter(p -> SourceParticleDefinitions.number(p, "distance", 0.0) == 0.9)
            .findFirst()
            .orElseThrow()
            .deepCopy();
         d.addProperty("texture", d.getAsJsonArray("textureList").get(4).getAsString());
         d.remove("textureList");
         d.addProperty("randomTexture", false);
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(
            point, Quat.IDENTITY, Vec3.ZERO, 1.0, BlockPos.containing(mc(point)), Blocks.AIR.defaultBlockState(), null, k -> 0.0
         );
         var particle = new SourceParticle(level, d, c, point, Quat.IDENTITY, Quat.IDENTITY, 120, sprites) {
            @Override
            public void tick() {
            }

            @Override
            public void render(VertexConsumer output, Camera camera, float partial) {
               if (GL11.glGetBoolean(2930)) {
                  throw new IllegalStateException("Translucent source smoke writes depth");
               } else {
                  super.render(output, camera, 0.0F);
               }
            }
         };
         Minecraft.getInstance().particleEngine.add(particle);
         return particle;
      } else {
         throw new IllegalStateException("TOW visual fixture disabled");
      }
   }

   private static void count(String category) {
      COUNTS.merge(category, 1L, Long::sum);
   }

   static void rendered(boolean model, TextureAtlasSprite sprite) {
      if (COUNT_RENDER) {
         count(model ? "models_rendered" : "sprites_rendered");
         if (sprite != null && MISSING_SPRITE.equals(sprite.contents().name())) {
            count("missing_sprites_rendered");
         }
      }
   }

   static boolean landmark() {
      return landmark;
   }

   public static int landmark(IntSupplier what) {
      boolean was = landmark;
      landmark = true;

      int var2;
      try {
         var2 = what.getAsInt();
      } finally {
         landmark = was;
      }

      return var2;
   }

   static int late() {
      return fastForward;
   }

   private static boolean emit(JsonObject d, VehicleParticleClient.Context c, String category, boolean weapon) {
      if (sprites != null && level != null && (sure || !(BUDGET.density() < 1.0) || !(level.random.nextDouble() > BUDGET.density()))) {
         if (PACK_FLARES_OFF && SourceParticleSettings.get(d).packFlare && SourceParticleSettings.get(d).size * c.scale() >= 4.0 && SourceParticle.pack(level)) {
            count("pack_flares_left_out");
            return false;
         } else {
            Quat spawn = c.rotation();
            Quat renderSpawn = spawn;
            String orientation = SourceParticleDefinitions.string(d, "spawningOrientation", "entity");
            if (orientation.equals("facing")) {
               if (c.normal() == null) {
                  return false;
               }

               spawn = SourceParticleDefinitions.facing(c.normal()).multiply(Quat.axisAngle(Vec3.X, Math.PI / 2));
               renderSpawn = spawn;
            } else if (orientation.equals("world")) {
               renderSpawn = Quat.IDENTITY;
            }

            Vec3 offset = SourceParticleDefinitions.vector(d, "pos", Vec3.ZERO).multiply(c.scale());
            Quat positionRotation = orientation.equals("facing") ? spawn : c.rotation();
            if (d.has("spawningAnimations")) {
               for (JsonElement entry : d.getAsJsonArray("spawningAnimations")) {
                  JsonObject a = entry.getAsJsonObject();
                  Vec3 axis = SourceParticleDefinitions.vector(a, "axis", Vec3.ZERO);
                  double value = SourceParticleDefinitions.variable(SourceParticleDefinitions.string(a, "variable", ""), c.variables())
                     + SourceParticleDefinitions.number(a, "offset", 0.0);
                  if (axis.lengthSquared() != 0.0) {
                     if (SourceParticleDefinitions.string(a, "animationType", "").equals("rotation")) {
                        Quat rotation = Quat.axisAngle(axis, Math.toRadians(value * axis.length()));
                        Vec3 center = SourceParticleDefinitions.vector(a, "centerPoint", Vec3.ZERO).multiply(c.scale());
                        offset = center.add(rotation.rotate(offset.subtract(center)));
                        spawn = spawn.multiply(rotation);
                        renderSpawn = renderSpawn.multiply(rotation);
                     } else if (SourceParticleDefinitions.string(a, "animationType", "").equals("translation")) {
                        offset = offset.add(axis.multiply(value * c.scale()));
                     }
                  }
               }
            }

            Vec3 point = c.origin().add(positionRotation.rotate(offset));
            VehicleParticleClient.Context properties = c;
            if (SourceParticleDefinitions.bool(d, "getBlockPropertiesFromGround") && !category.equals("armor") && !category.equals("debris")) {
               int x = (int)Math.floor(point.x());
               int z = (int)Math.floor(point.z());
               BlockPos block = new BlockPos(x, level.getHeight(Types.MOTION_BLOCKING, x, z) - 1, z);
               properties = new VehicleParticleClient.Context(
                  c.origin(), c.rotation(), c.velocity(), c.scale(), block, level.getBlockState(block), c.normal(), c.variables()
               );
            }

            if (SourceParticleDefinitions.string(d, "type", "generic").equals("break") && properties.state().isAir()) {
               return false;
            } else {
               double scatter = SourceParticleSettings.get(d).scatter * c.scale();
               int wait = SourceParticleSettings.get(d).delay;
               if (scatter > 0.0) {
                  point = point.add(new Vec3((level.random.nextDouble() * 2.0 - 1.0) * scatter, 0.0, (level.random.nextDouble() * 2.0 - 1.0) * scatter));
               }

               int lifetime = SourceParticle.life(d, level.random.nextDouble(), level.random.nextFloat());
               double cameraSq = mc(point).distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
               if (SourceParticleSettings.get(d).casing) {
                  if (cameraSq > 1024.0) {
                     count("casing_far_skipped");
                     return false;
                  }

                  lifetime = Math.min(lifetime, 60);
               }

               if (lifetime + wait <= fastForward) {
                  return false;
               } else if (!BUDGET.reserve(Math.min(4095, lifetime + wait - fastForward), cameraSq, weapon, landmark)) {
                  return false;
               } else {
                  SourceParticle particle = new SourceParticle(level, d, properties, point, spawn, renderSpawn, lifetime, sprites);
                  if (category.equals("burst")
                     && particle.drift == 0.0
                     && lifetime >= 100
                     && !SourceParticleSettings.get(d).bright
                     && !d.has("model")
                     && SourceParticleDefinitions.string(d, "type", "generic").equals("generic")) {
                     particle.drift = 0.8;
                  }

                  if (fastForward > 0) {
                     particle.advance(fastForward);
                     count("late_particles");
                     if (!particle.isAlive()) {
                        return false;
                     }
                  }

                  if (carry != null) {
                     particle.carry(carry, carriedFrom);
                  }

                  particle.windable = category.equals("wreck") || category.equals("wash");
                  Minecraft.getInstance().particleEngine.add(particle);
                  if (referencePositions != null) {
                     referencePositions.add(point);
                  }

                  count(category);
                  count("source");
                  if (d.has("model")) {
                     count("model");
                  }

                  String texture = SourceParticleDefinitions.string(d, "texture", "");
                  if (d.has("textureList") && !d.getAsJsonArray("textureList").isEmpty()) {
                     texture = d.getAsJsonArray("textureList").get(0).getAsString();
                  }

                  if (texture.endsWith("/fire0.png") || texture.endsWith("/fireball3.png")) {
                     net.minecraft.world.phys.Vec3 at = mc(point);
                     GlowLights.particle(texture, at.x, at.y, at.z, c.scale());
                  }

                  if (texture.contains("sparkbullet") || texture.contains("/bang0")) {
                     count("spark");
                  }

                  if (texture.endsWith("/lugnut.png")) {
                     count("fastener");
                  }

                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private static void run(String name, VehicleParticleClient.Context c, VehicleParticleClient.Emitter emitter, String key, String category, boolean weapon) {
      run(name, c, emitter, key, category, weapon, false);
   }

   private static boolean cooldownOnly(JsonObject d) {
      JsonArray animations = d.getAsJsonArray("activeAnimations");
      return animations != null
         && animations.size() == 1
         && SourceParticleDefinitions.string(animations.get(0).getAsJsonObject(), "variable", "").equals("!gun_cooldown");
   }

   private static void run(
      String name,
      VehicleParticleClient.Context c,
      VehicleParticleClient.Emitter emitter,
      String key,
      String category,
      boolean weapon,
      boolean cooldownAlreadyEmitted
   ) {
      List<JsonObject> list = SourceParticleDefinitions.profile(name);

      for (int i = 0; i < list.size(); i++) {
         JsonObject d = list.get(i);
         String id = key + ":" + i;
         if ((!category.equals("armor") || !SourceParticleDefinitions.string(d, "renderingOrientation", "").equals("fixed"))
            && (!cooldownAlreadyEmitted || !cooldownOnly(d))) {
            if (!SourceParticleDefinitions.active(d, c.variables())) {
               emitter.active.remove(id);
               emitter.trail.remove(id);
            } else {
               boolean first = emitter.active.add(id);
               double step = SourceParticleDefinitions.number(d, "distance", 0.0);
               String kind = category;
               if (category.equals("gun")) {
                  kind = i == 0 ? "flash" : "muzzle";
               }

               if (category.equals("wheel")) {
                  kind = SourceParticleDefinitions.string(d, "renderingOrientation", "").equals("fixed")
                     ? "skid"
                     : (c.variables().applyAsDouble("blockmaterial_water") != 1.0 && !(c.variables().applyAsDouble("rain_strength") > 0.0) ? "dust" : "splash");
               }

               if (category.equals("body")) {
                  kind = i >= 10 && i <= 12 ? "exhaust" : (i <= 9 ? "splash" : "blast");
               }

               int quantity = weaponLod ? weaponQuantity(d, c) : SourceParticleDefinitions.integer(d, "quantity", 0);
               if (quantity > 0 || !(step <= 0.0)) {
                  if (step > 0.0 && weaponLod && SourceParticleDefinitions.bool(d, "ivfLod")) {
                     step *= Math.max(1.0, lodDistance / 80.0);
                  }

                  if (step > 0.0) {
                     Vec3 point = c.origin().add(c.rotation().rotate(SourceParticleDefinitions.vector(d, "pos", Vec3.ZERO).multiply(c.scale())));
                     Vec3 previous = emitter.trail.putIfAbsent(id, point);
                     if (previous != null) {
                        Vec3 delta = point.subtract(previous);
                        double distance = delta.length();
                        if (distance > 64.0) {
                           emitter.trail.put(id, point);
                        } else if (!(distance < step)) {
                           Vec3 direction = delta.multiply(1.0 / distance);
                           int amount = (int)(distance / step);
                           JsonObject copy = SourceParticleDefinitions.withoutOffset(d);
                           Quat rotation = SourceParticleDefinitions.string(d, "spawningOrientation", "entity").equals("streak")
                              ? SourceParticleDefinitions.facing(direction)
                              : c.rotation();

                           for (int n = 1; n <= amount; n++) {
                              for (int q = 0; q < quantity; q++) {
                                 if (emit(copy, c.at(previous.add(direction.multiply(step * n)), rotation, c.velocity()), kind, weapon)) {
                                    sourceCount(name, i);
                                 }
                              }
                           }

                           emitter.trail.put(id, previous.add(direction.multiply(step * amount)));
                        }
                     }
                  } else if (first || SourceParticleDefinitions.bool(d, "spawnEveryTick")) {
                     for (int qx = 0; qx < quantity; qx++) {
                        sure = qx == 0 && weaponLod && SourceParticleDefinitions.bool(d, "ivfKeep");
                        if (emit(d, c, kind, weapon)) {
                           sourceCount(name, i);
                        }

                        sure = false;
                     }
                  }
               }
            }
         }
      }
   }

   private static void sourceCount(String name, int index) {
      if (COUNT_RENDER && name.equals("usa_bgm71tow_ammo")) {
         count("tow_definition_" + index);
      }
   }

   static double clock(float partial) {
      VehicleWorld world = VehicleWorld.find(level);
      return world == null ? (float)(level == null ? 0L : level.getGameTime()) + partial : world.clientRenderTick() + partial;
   }

   private static void shot(MountedWeapons.Effect effect, Consumer<MountedWeapons.Effect> play) {
      if (!effect.impact() && !effect.flight() && prepare() != null) {
         Vec3 wasCarry = carry;
         double wasFrom = carriedFrom;
         double now = clock(Minecraft.getInstance().getFrameTime());
         carriedFrom = now;
         carry = effect.velocity().multiply(0.05);
         VehicleWorld world = VehicleWorld.find(level);
         VehicleWorld.PredictedSource source = world != null && effect.step() >= 0L ? world.predictedSource(effect.vehicle()) : null;
         if (source != null) {
            BodyState server = source.server().sample(now, source.root()).snapshot().bodies().get(source.root());
            BodyState drawn = source.drawn().sample(now, source.root()).snapshot().bodies().get(source.root());
            double behind = effect.step() * world.physics().config().fixedStep() - source.server().presentationTime(now);
            if (server != null && drawn != null && Math.abs(behind) < 1.5) {
               Vec3 at = server.position().add(server.linearVelocity().multiply(behind));
               Quat turn = drawn.rotation().multiply(server.rotation().conjugate());
               Vec3 muzzle = drawn.position().add(turn.rotate(effect.muzzle().subtract(at)));
               if (muzzle.subtract(effect.muzzle()).length() < 12.0) {
                  effect = new MountedWeapons.Effect(
                     effect.vehicle(),
                     effect.weapon(),
                     muzzle,
                     turn.rotate(effect.direction()),
                     effect.velocity(),
                     effect.hit(),
                     false,
                     effect.explosive(),
                     effect.projectile(),
                     effect.age(),
                     effect.normal(),
                     effect.blockState(),
                     effect.hitKind(),
                     false,
                     effect.cooldownTicks(),
                     effect.detachedPart(),
                     effect.step()
                  );
               }
            }
         }

         try {
            play.accept(effect);
         } finally {
            carry = wasCarry;
            carriedFrom = wasFrom;
         }
      } else {
         play.accept(effect);
      }
   }

   public static void effect(MountedWeapons.Effect effect) {
      shot(effect, VehicleParticleClient::wheeled);
   }

   private static void wheeled(MountedWeapons.Effect effect) {
      if (HumveeWeaponSystem.Weapon.byId(effect.weapon()).sprut()) {
         if (!effect.impact() && !effect.flight()) {
            tankShot(effect);
         } else {
            effect(effect, "bmp2", "sov_ammo_30mm", 0);
         }
      } else if (RocketTruck.of(HumveeWeaponSystem.Weapon.byId(effect.weapon())) != null && !effect.impact()) {
         if (!effect.flight()) {
            grad(effect);
         }
      } else {
         effect(effect, null, null, 0);
      }
   }

   private static void grad(MountedWeapons.Effect effect) {
      if (prepare() != null) {
         CameraShakeClient.effect(effect);
         shots++;
         count("grad_launches");
         Vec3 dir = effect.direction().normalized();
         Vec3 at = effect.muzzle();
         RocketTruck truck = RocketTruck.of(HumveeWeaponSystem.Weapon.byId(effect.weapon()));
         double tube = truck.middle.z() - truck.breechZ;
         double size = truck.size;
         TracerClient.launch(at.x(), at.y(), at.z(), dir.x(), dir.y(), dir.z(), size, tube);
         Vec3 breech = at.subtract(dir.multiply(tube + 0.2));
         Vec3 back = new Vec3(dir.x(), 0.06, dir.z()).normalized();
         weaponFx(
            "ivf_tos_launch", breech.add(new Vec3(0.0, -0.5, 0.0)), SourceParticleDefinitions.facing(back), Vec3.ZERO, size, null, null, Map.of(), 0, true
         );
         weaponFx("ivf_tos_muzzle", at, SourceParticleDefinitions.facing(dir), Vec3.ZERO, size, null, null, Map.of(), 0, true);
      }
   }

   public static void late(MountedWeapons.Effect effect, int elapsed) {
      if (prepare() != null) {
         count("late_effects");
         effect(effect, null, null, elapsed);
      }
   }

   public static void trackedEffect(MountedWeapons.Effect effect) {
      shot(effect, e -> trackedEffect(e, 0));
   }

   public static void trackedLate(MountedWeapons.Effect effect, int elapsed) {
      if (prepare() != null) {
         count("late_effects");
         trackedEffect(effect, elapsed);
      }
   }

   public static void aircraftEffect(MountedWeapons.Effect effect) {
      shot(effect, VehicleParticleClient::flown);
   }

   private static void flown(MountedWeapons.Effect effect) {
      if (GunClass.of(effect) == GunClass.Kind.ZU23) {
         zu23Shot(effect);
      } else {
         boolean was = landmark;
         landmark = true;

         try {
            switch (HumveeWeaponSystem.Weapon.byId(effect.weapon())) {
               case TOW:
                  effect(effect, null, effect.flight() && GunClass.shooter(effect.vehicle()) instanceof TowedGunEntity ? "sov_ammo_30mm" : null, 0);
                  break;
               case S60_HE:
                  mortar(effect);
                  break;
               default:
                  effect(effect, "bmp2", "sov_ammo_30mm", 0);
            }
         } finally {
            landmark = was;
         }
      }
   }

   private static void mortar(MountedWeapons.Effect effect) {
      if (!effect.flight() && prepare() != null) {
         if (!effect.impact()) {
            if (fastForward == 0) {
               CameraShakeClient.effect(effect);
            }

            shots++;
            count("mortar_shots");
            weaponFx("ivf_mortar_muzzle", effect.muzzle(), SourceParticleDefinitions.facing(effect.direction()), Vec3.ZERO, 1.0, null, null, Map.of(), 0, false);
         } else if (effect.hit() != null) {
            if (fastForward == 0) {
               CameraShakeClient.effect(effect);
            }

            impacts++;
            count("mortar_bursts");
            lastMortarBurst = effect.hit();
            BlastClient.round(effect, effect.heavy() ? 18.5 : 2.9, BlastClient.Kind.HE);
         }
      }
   }

   private static void tos(MountedWeapons.Effect effect, int late) {
      if (!effect.flight() && prepare() != null) {
         if (!effect.impact()) {
            if (late <= 0) {
               CameraShakeClient.effect(effect);
               shots++;
               count("tos_launches");
               Vec3 dir = effect.direction().normalized();
               TracerClient.launch(effect.muzzle().x(), effect.muzzle().y(), effect.muzzle().z(), dir.x(), dir.y(), dir.z());
               Vec3 breech = effect.muzzle().subtract(dir.multiply(4.3));
               Vec3 back = new Vec3(dir.x(), 0.06, dir.z()).normalized();
               weaponFx(
                  "ivf_tos_launch", breech.add(new Vec3(0.0, -0.6, 0.0)), SourceParticleDefinitions.facing(back), Vec3.ZERO, 1.0, null, null, Map.of(), 0, true
               );
               weaponFx("ivf_tos_muzzle", effect.muzzle(), SourceParticleDefinitions.facing(dir), Vec3.ZERO, 1.0, null, null, Map.of(), 0, true);
            }
         } else if (effect.hit() != null) {
            Vec3 at = effect.hit();
            if (late == 0) {
               CameraShakeClient.effect(effect);
               TracerClient.embers(at.x(), at.y(), at.z(), 14.0, 0.25);
               GlowLights.smallBlast(at.x(), at.y(), at.z());
               GlowLights.blast(at.x(), at.y(), at.z(), 1.5);
            }

            impacts++;
            count("tos_bursts");
            BlastClient.at(BlastClient.Kind.FUEL, 370.0, at, effect.normal() == null ? Vec3.Y : effect.normal(), false, late);
            Vec3 off = effect.normal() == null ? at : at.add(effect.normal().multiply(0.5));
            if (late < 600) {
               TracerClient.groundFires(off.x(), off.y(), off.z(), 9.0, 30.0 - late / 20.0);
            }
         }
      }
   }

   static double farScale(double distance) {
      return distance <= 200.0 ? 1.0 : Math.min(6.0, Math.pow(distance / 200.0, 0.7));
   }

   static double hitScale(double distance) {
      return Math.min(24.0, Math.max(1.0, distance / 90.0));
   }

   static double cameraDistance(Vec3 point) {
      return mc(point).distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
   }

   private static void trackedEffect(MountedWeapons.Effect effect, int late) {
      if (HumveeWeaponSystem.Weapon.byId(effect.weapon()) == HumveeWeaponSystem.Weapon.TOS) {
         tos(effect, late);
      } else {
         GunClass.Kind gun = late == 0 ? GunClass.of(effect) : GunClass.Kind.OTHER;
         if (gun == GunClass.Kind.TANK_GUN) {
            tankShot(effect);
         } else {
            switch (HumveeWeaponSystem.Weapon.byId(effect.weapon())) {
               case TOW:
                  effect(effect, "bmp2", effect.flight() ? "sov_ammo_30mm" : null, late);
                  break;
               case S60_HE:
               default:
                  effect(effect, "bmp2", "sov_ammo_30mm", late);
                  break;
               case SMOKE:
                  effect(effect, null, null, late);
                  break;
               case M2:
                  effect(effect, "m2_mrap", null, late);
            }

            if (gun == GunClass.Kind.AUTOCANNON) {
               weaponFx(
                  "ivf_autocannon_smoke",
                  effect.muzzle(),
                  SourceParticleDefinitions.facing(effect.direction()),
                  effect.velocity().multiply(0.05),
                  1.0,
                  null,
                  null,
                  Map.of(),
                  0,
                  false
               );
            }
         }
      }
   }

   private static void zu23Shot(MountedWeapons.Effect effect) {
      if (prepare() != null) {
         if (fastForward == 0) {
            CameraShakeClient.effect(effect);
         }

         shots++;
         count("zu23_shots");
         weaponFx("ivf_zu23_muzzle", effect.muzzle(), SourceParticleDefinitions.facing(effect.direction()), Vec3.ZERO, 1.0, null, null, Map.of(), 0, false);
      }
   }

   private static void tankShot(MountedWeapons.Effect effect) {
      if (prepare() != null) {
         CameraShakeClient.effect(effect);
         shots++;
         count("tank_shots");
         Vec3 muzzle = effect.muzzle();
         Vec3 direction = effect.direction();
         weaponFx("ivf_tank_muzzle", muzzle, SourceParticleDefinitions.facing(direction), effect.velocity().multiply(0.05), 1.0, null, null, Map.of(), 0, false);
         net.minecraft.world.phys.Vec3 ahead = mc(muzzle.add(new Vec3(direction.x(), 0.0, direction.z()).multiply(2.0)));

         for (int i = 0; i < 6; i++) {
            BlockPos pos = BlockPos.containing(ahead.x, ahead.y - i, ahead.z);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && (!state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty())) {
               if (state.getFluidState().isEmpty()) {
                  weaponFx(
                     "ivf_tank_dust",
                     new Vec3(ahead.x, pos.getY() + 1, ahead.z),
                     Quat.IDENTITY,
                     Vec3.ZERO,
                     1.0,
                     Vec3.Y,
                     pos,
                     Map.of("bullet_hit_block", 1.0),
                     0,
                     false
                  );
               }
               break;
            }
         }
      }
   }

   private static void effect(MountedWeapons.Effect effect, String gunOverride, String ammoOverride, int late) {
      if (prepare() != null) {
         if (effect.impact() && effect.lingerTicks() > 0) {
            if (late >= effect.lingerTicks()) {
               return;
            }

            double distance = mc(effect.hit()).distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
            if (!landmark && !BlastClient.far(effect) ? !BUDGET.inRange(distance, true) : !BUDGET.inLandmarkRange(distance)) {
               if (DEFERRED.size() >= 128) {
                  DEFERRED.remove(0);
               }

               DEFERRED.add(new VehicleParticleClient.Deferred(effect, gunOverride, ammoOverride, late, level.getGameTime(), landmark));
               count("deferred_effects");
               return;
            }
         }

         if (late > 0) {
            int previous = fastForward;
            fastForward = late;

            try {
               play(effect, gunOverride, ammoOverride);
            } finally {
               fastForward = previous;
            }
         } else {
            play(effect, gunOverride, ammoOverride);
         }
      }
   }

   private static void play(MountedWeapons.Effect effect, String gunOverride, String ammoOverride) {
      if (fastForward == 0) {
         CameraShakeClient.effect(effect);
      }

      if (fastForward == 0 && effect.impact() && effect.hitKind() == 2) {
         TracerClient.armorHit(effect);
      }

      if (effect.small() && TracerClient.bulletPuff) {
         PROJECTILES.remove(effect.projectile());
         impacts++;
      } else {
         if (effect.cookOff()) {
            if (fastForward == 0) {
               cookOff(effect);
            }

            if (effect.hitKind() != 3) {
               return;
            }
         }

         if (effect.hitKind() == 4) {
            count("detachment");
            VehicleParticleClient.Context c = eventContext(effect, true);
            List<JsonObject> ap = SourceParticleDefinitions.profile("ammo_127x108mm_ap");

            for (int i : new int[]{23, 24, 28, 37}) {
               JsonObject d = ap.get(i);
               if (SourceParticleDefinitions.active(d, c.variables())) {
                  for (int q = 0; q < SourceParticleDefinitions.integer(d, "quantity", 0); q++) {
                     emit(d, c, "debris", true);
                  }
               }
            }

            if (HumveeDamage.Part.values()[effect.detachedPart()].wheel()) {
               run("wheellarge", c, new VehicleParticleClient.Emitter(), "removed", "debris", true);
            }
         } else {
            HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(effect.weapon());
            if (effect.impact() && effect.explosive() && effect.hitKind() < 3 && weapon != HumveeWeaponSystem.Weapon.SMOKE) {
               PROJECTILES.remove(effect.projectile());
               impacts++;
               BlastClient.round(effect);
            } else {
               HumveeEntity vehicle = null;

               for (Entity entity : level.entitiesForRendering()) {
                  if (entity instanceof HumveeEntity h && h.getUUID().equals(effect.vehicle())) {
                     vehicle = h;
                     break;
                  }
               }

               String ammoProfile = ammoOverride == null ? ammunition(weapon) : ammoOverride;
               if (effect.flight()) {
                  VehicleParticleClient.Context context = eventContext(effect, false);
                  Vec3 shift = weapon == HumveeWeaponSystem.Weapon.TOW
                     ? AtgmClient.trailShift(effect.projectile(), effect.age() * 0.05, effect.direction())
                     : null;
                  if (shift != null) {
                     context = context.at(context.origin().add(shift), context.rotation(), context.velocity());
                  }

                  VehicleParticleClient.Persisted existing = PROJECTILES.computeIfAbsent(
                     effect.projectile(), id -> new VehicleParticleClient.Persisted(ammoProfile, "trail", eventContext(effect, false), 8)
                  );
                  existing.context = context;
                  existing.age = 0;
                  run(existing.profile, existing.context, existing.emitter, "bullet", "trail", true);
               } else if (effect.impact()) {
                  PROJECTILES.remove(effect.projectile());
                  impacts++;
                  VehicleParticleClient.Context c = eventContext(effect, true);
                  String name = effect.hitKind() == 3
                     ? (vehicle != null && vehicle.variant().light() ? "light_wreck" : (vehicle != null && vehicle.variant().armored() ? "humvee4" : "humvee"))
                     : ammoProfile;
                  VehicleParticleClient.Persisted impact = new VehicleParticleClient.Persisted(
                     name,
                     effect.hitKind() == 3
                        ? "blast"
                        : (weapon == HumveeWeaponSystem.Weapon.SMOKE ? "screen" : (effect.explosive() ? "blast" : (effect.hitKind() == 2 ? "armor" : "impact"))),
                     c,
                     effect.hitKind() == 3
                        ? 520
                        : (ammoOverride != null ? 20 : (weapon == HumveeWeaponSystem.Weapon.TOW ? 1 : (weapon == HumveeWeaponSystem.Weapon.MK19 ? 40 : 60)))
                  );
                  impact.age = Math.min(fastForward, impact.limit - 1);
                  if (IMPACTS.size() < 64) {
                     IMPACTS.add(impact);
                  }

                  run(impact.profile, c, impact.emitter, "bullet", impact.category, true);
               } else {
                  shots++;
                  if (weapon == HumveeWeaponSystem.Weapon.SMOKE) {
                     smoke++;
                  }

                  String var10000;
                  if (gunOverride != null) {
                     var10000 = gunOverride;
                  } else if (weapon == HumveeWeaponSystem.Weapon.SMOKE) {
                     var10000 = "smoke_hummv";
                  } else if (vehicle != null) {
                     var10000 = gunProfile(vehicle);
                  } else {
                     switch (weapon) {
                        case TOW:
                           var10000 = "towhamve";
                           break;
                        case DSHK:
                           var10000 = "dshk_mrap";
                           break;
                        case MK19:
                           var10000 = "mk19_mrap";
                           break;
                        default:
                           var10000 = "m2_mrap";
                     }
                  }

                  String name = var10000;
                  HashMap<String, Double> vars = new HashMap<>();
                  vars.put("gun_fired", 1.0);
                  vars.put("gun_muzzleflash", 0.0);
                  vars.put("gun_cooldown", 1.0);
                  Quat rotation = SourceParticleDefinitions.facing(effect.direction());
                  Vec3 origin = effect.muzzle();
                  double pitch = 0.0;
                  if (vehicle != null && weapon != HumveeWeaponSystem.Weapon.SMOKE && vehicle.poseBuffer.ready()) {
                     BodyState r = timeline(vehicle)
                        .sample(carriedFrom, vehicle.physicsId() + "/chassis")
                        .snapshot()
                        .bodies()
                        .get(vehicle.physicsId() + "/chassis");
                     HumveeTurretAim.Angles state = WeaponAimClient.sample(vehicle);
                     if (r != null && state != null) {
                        pitch = -state.elevation();
                        rotation = r.rotation().multiply(Quat.axisAngle(Vec3.Y, Math.toRadians(state.yaw())));
                        origin = r.worldPoint(vehicle.variant().weaponMount());
                     }
                  } else if (!SourceParticleDefinitions.profile(name).isEmpty()) {
                     origin = origin.subtract(
                        rotation.rotate(SourceParticleDefinitions.vector(SourceParticleDefinitions.profile(name).get(0), "pos", Vec3.ZERO))
                     );
                  }

                  vars.put("gun_pitch", pitch);
                  VehicleParticleClient.Context c = new VehicleParticleClient.Context(
                     origin,
                     rotation,
                     effect.velocity().multiply(0.05),
                     1.0,
                     BlockPos.containing(mc(origin)),
                     Blocks.AIR.defaultBlockState(),
                     null,
                     variables(vars, 0L)
                  );
                  long now = level.getGameTime();
                  VehicleParticleClient.CooldownSmoke old = COOLDOWNS.get(effect.vehicle());
                  run(name, c, new VehicleParticleClient.Emitter(), "shot", "gun", true, old != null && old.emitted == now);
                  if (effect.cooldownTicks() > 0 && SourceParticleDefinitions.profile(name).stream().anyMatch(VehicleParticleClient::cooldownOnly)) {
                     COOLDOWNS.put(effect.vehicle(), new VehicleParticleClient.CooldownSmoke(name, c, now + effect.cooldownTicks(), now));
                  }

                  for (JsonObject d : SourceParticleDefinitions.profile(name)) {
                     if (d.getAsJsonArray("activeAnimations")
                           .asList()
                           .stream()
                           .anyMatch(a -> SourceParticleDefinitions.string(a.getAsJsonObject(), "variable", "").contains("gun_muzzleflash"))
                        && FLASHES.size() < 256) {
                        FLASHES.add(new VehicleParticleClient.DelayedFlash(d, c, Util.getNanos() + 25000000L, carry, carriedFrom));
                     }
                  }
               }
            }
         }
      }
   }

   public static void knock(
      double x, double y, double z, net.minecraft.world.phys.Vec3 n, BlockState state, int sparks, int chips, int fragments, boolean smoke
   ) {
      if (prepare() != null && sprites != null) {
         List<JsonObject> ap = SourceParticleDefinitions.profile("ammo_127x108mm_ap");
         if (ap.size() > 37) {
            boolean block = state != null && !state.isAir();
            Vec3 normal = new Vec3(n.x, n.y, n.z);
            Map<String, Double> vars = materials(block ? state : Blocks.IRON_BLOCK.defaultBlockState());
            vars.put("bullet_hit", 1.0);
            vars.put("bullet_hit_block", block ? 1.0 : 0.0);
            VehicleParticleClient.Context c = new VehicleParticleClient.Context(
               new Vec3(x, y, z),
               SourceParticleDefinitions.facing(normal),
               Vec3.ZERO,
               1.0,
               BlockPos.containing(x - n.x * 0.1, y - n.y * 0.1, z - n.z * 0.1),
               block ? state : Blocks.AIR.defaultBlockState(),
               normal,
               variables(vars, 0L)
            );
            count("knock");

            for (int i = 0; i < sparks; i++) {
               emit(ap.get(23), c, "debris", true);
            }

            for (int i = 0; i < chips; i++) {
               emit(ap.get(24), c, "debris", true);
            }

            if (block) {
               for (int i = 0; i < fragments; i++) {
                  emit(ap.get(37), c, "debris", true);
               }
            }

            if (smoke && block) {
               emit(ap.get(28), c, "debris", true);
            }
         }
      }
   }

   public static void launcherShot(String model, net.minecraft.world.phys.Vec3 muzzle, net.minecraft.world.phys.Vec3 direction) {
      if (prepare() != null) {
         String name = "launcher_" + model;
         List<JsonObject> list = SourceParticleDefinitions.profile(name);
         if (!list.isEmpty()) {
            HashMap<String, Double> vars = new HashMap<>();
            vars.put("gun_fired", 1.0);
            vars.put("gun_muzzleflash", 0.0);
            vars.put("gun_cooldown", 1.0);
            vars.put("gun_pitch", 0.0);
            Quat rotation = SourceParticleDefinitions.facing(direction.x, direction.y, direction.z);
            Vec3 origin = new Vec3(muzzle.x, muzzle.y, muzzle.z)
               .subtract(rotation.rotate(SourceParticleDefinitions.vector(list.get(0), "pos", Vec3.ZERO)));
            VehicleParticleClient.Context c = new VehicleParticleClient.Context(
               origin, rotation, Vec3.ZERO, 1.0, BlockPos.containing(muzzle), Blocks.AIR.defaultBlockState(), null, variables(vars, 0L)
            );
            shots++;
            run(name, c, new VehicleParticleClient.Emitter(), "shot", "gun", true);
         }
      }
   }

   public static void launcherFlight(long id, String round, net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 velocity, int age) {
      if (prepare() != null) {
         String name = "launcher_ammo_" + round;
         if (!SourceParticleDefinitions.profile(name).isEmpty()) {
            HashMap<String, Double> vars = new HashMap<>();
            vars.put("bullet_hit", 0.0);
            vars.put("bullet_burntime", 1.0);
            VehicleParticleClient.Context c = new VehicleParticleClient.Context(
               new Vec3(at.x, at.y, at.z),
               SourceParticleDefinitions.facing(velocity.x, velocity.y, velocity.z),
               new Vec3(velocity.x, velocity.y, velocity.z),
               1.0,
               BlockPos.containing(at),
               Blocks.AIR.defaultBlockState(),
               null,
               variables(vars, age)
            );
            VehicleParticleClient.Persisted p = PROJECTILES.computeIfAbsent(-1000000L - id, k -> new VehicleParticleClient.Persisted(name, "trail", c, 8));
            p.context = c;
            p.age = 0;
            run(p.profile, c, p.emitter, "bullet", "trail", true);
         }
      }
   }

   public static void launcherBurst(
      String profile,
      net.minecraft.world.phys.Vec3 at,
      net.minecraft.world.phys.Vec3 direction,
      net.minecraft.world.phys.Vec3 normal,
      BlockState state,
      int hit,
      boolean atgm
   ) {
      if (prepare() != null) {
         impacts++;
         BlastClient.launcher(profile, new Vec3(at.x, at.y, at.z), new Vec3(normal.x, normal.y, normal.z), hit, atgm);
      }
   }

   private static String gunProfile(HumveeEntity h) {
      String var1 = h.variant().defaultWeapon();

      return switch (var1) {
         case "dshk" -> "dshk_mrap";
         case "mk19", "ags" -> "mk19_mrap";
         case "crows", "kord" -> "m2humv_turr";
         case "tow" -> "towhamve";
         case "kpvt" -> h.variant().armamentModel();
         case "s60" -> "s60_turr1";
         case "2a72" -> "bmp2";
         default -> "m2_mrap";
      };
   }

   private static String ammunition(HumveeWeaponSystem.Weapon w) {
      return switch (w) {
         case TOW -> "usa_bgm71tow_ammo";
         case S60_HE -> "sov_ammo_57mm_he";
         case SMOKE -> "40mm_smoke";
         default -> "ammo_127x108mm_ap";
         case MK19 -> "sov_ammo_40mm_grenade";
         case S60_AP -> "sov_ammo_57mm_apds";
         case A72_AP, A72_HE -> "sov_ammo_30mm";
      };
   }

   private static VehicleParticleClient.Context eventContext(MountedWeapons.Effect e, boolean hit) {
      Vec3 point = hit && e.hit() != null ? e.hit() : e.muzzle();
      BlockPos block = BlockPos.containing(mc(point.subtract(e.normal() == null ? Vec3.ZERO : e.normal().multiply(0.025))));
      BlockState state = e.blockState() >= 0 ? Block.stateById(e.blockState()) : level.getBlockState(block);
      Map<String, Double> vars = materials(state);
      boolean tow = e.weapon() == HumveeWeaponSystem.Weapon.TOW.ordinal();
      vars.put("bullet_hit", hit ? 1.0 : 0.0);
      vars.put("bullet_hit_block", !hit || e.hitKind() != 0 && (tow || e.hitKind() != 2 && e.hitKind() != 4) ? 0.0 : 1.0);
      vars.put("bullet_hit_entity", hit && e.hitKind() == 1 ? 1.0 : 0.0);
      vars.put("bullet_hit_vehicle", hit && e.hitKind() == 2 ? 1.0 : 0.0);
      vars.put("part_removed_vehicle", e.hitKind() == 4 ? 1.0 : 0.0);
      vars.put("bullet_burntime", tow ? Math.max(0, 108 - e.age()) : (e.age() < 90 ? 1.0 : 0.0));
      vars.put("damage_totaled", e.hitKind() == 3 ? 1.0 : 0.0);
      double far = landmark ? hitScale(cameraDistance(point)) : 1.0;
      return new VehicleParticleClient.Context(
         point,
         SourceParticleDefinitions.facing(e.direction()),
         e.velocity().multiply(0.05),
         (e.hitKind() == 3 ? 1.0 : 1.0) * far,
         block,
         state,
         e.normal(),
         variables(vars, e.age())
      );
   }

   private static ToDoubleFunction<String> variables(Map<String, Double> values, long age) {
      return key -> {
         if (!key.endsWith("_cycle")) {
            return values.getOrDefault(key, 0.0);
         } else {
            String[] fields = key.split("_");
            int off = Integer.parseInt(fields[0]);
            int on = Integer.parseInt(fields[1]);
            int end = Integer.parseInt(fields[2]);
            long t = age % (off + on + end);
            return t > off && t - off < on ? 1.0 : 0.0;
         }
      };
   }

   static Map<String, Double> materials(BlockState s) {
      String material = s.getFluidState().is(FluidTags.WATER)
         ? "water"
         : (
            s.getFluidState().is(FluidTags.LAVA)
               ? "lava"
               : (
                  s.is(BlockTags.SNOW) || s.is(Blocks.POWDER_SNOW)
                     ? "snow"
                     : (
                        s.is(BlockTags.ICE)
                           ? "ice"
                           : (
                              s.is(BlockTags.SAND)
                                 ? "sand"
                                 : (
                                    s.is(Blocks.GRAVEL)
                                       ? "gravel"
                                       : (
                                          s.is(Blocks.CLAY)
                                             ? "clay"
                                             : (
                                                s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK)
                                                   ? "grass"
                                                   : (
                                                      s.is(BlockTags.DIRT)
                                                         ? "dirt"
                                                         : (
                                                            s.is(BlockTags.LEAVES)
                                                               ? "leaves"
                                                               : (
                                                                  s.is(BlockTags.WOOL)
                                                                     ? "wool"
                                                                     : (
                                                                        s.is(BlockTags.PLANKS)
                                                                              || s.is(BlockTags.LOGS)
                                                                              || s.is(BlockTags.WOODEN_SLABS)
                                                                              || s.is(BlockTags.WOODEN_STAIRS)
                                                                           ? "wood"
                                                                           : (
                                                                              !(s.getBlock() instanceof AbstractGlassBlock) && !s.is(Blocks.GLASS_PANE)
                                                                                 ? (
                                                                                    !s.is(BlockTags.ANVIL)
                                                                                          && !s.is(Blocks.IRON_BLOCK)
                                                                                          && !s.is(Blocks.GOLD_BLOCK)
                                                                                          && !s.is(Blocks.COPPER_BLOCK)
                                                                                          && !s.is(Blocks.NETHERITE_BLOCK)
                                                                                          && !s.is(Blocks.IRON_BARS)
                                                                                       ? (s.isAir() ? "normal" : "stone")
                                                                                       : "metal"
                                                                                 )
                                                                                 : "glass"
                                                                           )
                                                                     )
                                                               )
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               )
         );
      HashMap<String, Double> values = new HashMap<>();

      for (String prefix : List.of("blockmaterial_", "ground_blockmaterial_", "terrain_blockmaterial_")) {
         values.put(prefix + material, 1.0);
      }

      values.put("terrain_blockname_minecraft:sand", s.is(Blocks.SAND) ? 1.0 : 0.0);
      return values;
   }

   private static double poseTick() {
      VehicleWorld world = VehicleWorld.find(level);
      return world == null ? level.getGameTime() : world.clientRenderTick();
   }

   private static BodyState root(HumveeEntity h) {
      String id = h.physicsId() + "/chassis";
      return timeline(h).sample(poseTick(), id).snapshot().bodies().get(id);
   }

   private static VehiclePoseBuffer timeline(HumveeEntity h) {
      VehicleWorld world = VehicleWorld.find(level);
      return world == null ? h.poseBuffer : world.drawnTimeline(h);
   }

   private static void vehicle(HumveeEntity h, VehicleParticleClient.Emitter emitter) {
      VehicleNetwork.State t = h.telemetry;
      if (t != null && h.poseBuffer.ready()) {
         if (BUDGET.inRange(h.position().distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()), false)) {
            Map<String, BodyState> bodies = timeline(h).sample(poseTick(), h.physicsId() + "/chassis").snapshot().bodies();
            BodyState r = bodies.get(h.physicsId() + "/chassis");
            if (r != null) {
               if (Boolean.getBoolean("ivf.particleDebug") && h.tickCount % 10 == 0) {
                  BodyState drawn = VehicleWorld.get(level).rendered(h, 0.0).snapshot().bodies().get(h.physicsId() + "/chassis");
                  BodyState server = h.poseBuffer.sample(poseTick(), h.physicsId() + "/chassis").snapshot().bodies().get(h.physicsId() + "/chassis");
                  if (drawn != null && server != null) {
                     Vec3 heading = r.rotation().rotate(Vec3.Z);
                     LoggerFactory.getLogger(VehicleParticleClient.class)
                        .info(
                           "IVF effects offset along heading {} m (server timeline {} m), speed {} m/s",
                           new Object[]{
                              String.format(Locale.ROOT, "%.3f", r.position().subtract(drawn.position()).dot(heading)),
                              String.format(Locale.ROOT, "%.3f", server.position().subtract(drawn.position()).dot(heading)),
                              String.format(Locale.ROOT, "%.1f", r.linearVelocity().length())
                           }
                        );
                  }
               }

               boolean locked = (h.fx() & 16) != 0;
               Boolean wasLocked = HYDROLOCKED.put(h.getUUID(), locked);
               boolean hydrolockedNow = locked && Boolean.FALSE.equals(wasLocked);
               if (h.fx() != 0) {
                  HumveeInspectionLayout.Module engine = HumveeInspectionLayout.modules(h.variant())
                     .stream()
                     .filter(m -> m.part() == HumveeDamage.Part.ENGINE)
                     .findFirst()
                     .orElse(null);
                  if (engine == null) {
                     h.variant().enginePoint();
                  } else {
                     engine.center();
                  }

                  Vec3 spread = engine == null ? new Vec3(0.3, 0.0, 0.3) : engine.half();
                  Vec3 deck = deck(h, r);
                  Vec3 stowage = (h.fx() & 8) != 0 ? stowageTop(h, r) : null;
                  moduleFx(h.fx(), r, deck, spread, stowage, r.linearVelocity(), h.cookOffFireball());
                  if (hydrolockedNow) {
                     hydrolockBurst(h, r, deck);
                  }
               }

               water(h, r, t);
               if (h.variant().bike()) {
                  bikeExhaust(h, r, t);
               }

               double speed = r.rotation().rotate(Vec3.Z).dot(r.linearVelocity());
               BlockPos under = BlockPos.containing(mc(r.position())).below();
               Map<String, Double> vars = materials(level.getBlockState(under));
               vars.put("speed", speed);
               vars.put("velocity", r.linearVelocity().length());
               vars.put("vertical_speed", r.linearVelocity().y());
               vars.put("engine_running_1", t.running() ? 1.0 : 0.0);
               vars.put("part_present_3", 1.0);
               emitter.enginePhase = emitter.enginePhase + t.rpm() / 60.0F * 0.05 * 360.0;
               vars.put("engine_piston_1_1_cam_1", t.running() && emitter.enginePhase % 720.0 < 360.0 ? 1.0 : 0.0);
               vars.put("throttle", (double)t.throttle());
               vars.put("damage", (400.0F - h.hullHealth()) / 400.0 * 200.0);
               vars.put("damage_totaled", 0.0);
               if (!h.variant().custom()) {
                  run(
                     h.variant().armored() ? "humvee4" : "humvee",
                     new VehicleParticleClient.Context(
                        r.position(), r.rotation(), r.linearVelocity().multiply(0.05), 1.0, under, level.getBlockState(under), null, variables(vars, h.tickCount)
                     ),
                     emitter,
                     "body",
                     "body",
                     false
                  );
               }

               for (int i = 0; i < WHEELS.length; i++) {
                  if (h.damageState().broken(HumveeDamage.Part.named(WHEELS[i]))) {
                     emitter.grounded[i] = false;
                  } else {
                     BodyState wheel = bodies.get(h.physicsId() + "/wheel/" + WHEELS[i]);
                     if (wheel != null) {
                        net.minecraft.world.phys.Vec3 center = mc(wheel.centerOfMass());
                        BlockHitResult hit = level.clip(
                           new ClipContext(
                              center.add(0.0, 0.05, 0.0),
                              center.add(0.0, -h.variant().profile().wheelRadius() - 0.18, 0.0),
                              net.minecraft.world.level.ClipContext.Block.COLLIDER,
                              Fluid.ANY,
                              h
                           )
                        );
                        boolean grounded = hit.getType() != Type.MISS
                           && center.y - hit.getLocation().y <= h.variant().profile().wheelRadius() + 0.13;
                        BlockPos block = grounded ? hit.getBlockPos() : BlockPos.containing(center).below();
                        BlockState state = level.getBlockState(block);
                        Map<String, Double> wheelVars = materials(state);
                        wheelVars.put("ground_onground", grounded ? 1.0 : 0.0);
                        wheelVars.put("ground_contacted", grounded && !emitter.grounded[i] ? 1.0 : 0.0);
                        emitter.grounded[i] = grounded;
                        wheelVars.put("speed", speed);
                        wheelVars.put("velocity", r.linearVelocity().length());
                        Vec3 patch = grounded
                           ? physics(hit.getLocation())
                           : wheel.centerOfMass().subtract(new Vec3(0.0, h.variant().profile().wheelRadius(), 0.0));
                        double slip = r.linearVelocity().lengthSquared() < 1.0E-12
                           ? 0.0
                           : 75.0 * r.rotation().rotate(Vec3.X).dot(r.linearVelocity().normalized());
                        wheelVars.put("slip", slip);
                        wheelVars.put("brake", (double)t.brake());
                        wheelVars.put("p_brake", t.parking() ? 1.0 : 0.0);
                        wheelVars.put("rain_strength", level.isRainingAt(block.above()) ? level.getRainLevel(1.0F) : 0.0);
                        Quat yaw = SourceParticleDefinitions.facing(r.rotation().rotate(Vec3.Z));
                        Vec3 origin = patch.add(new Vec3(0.0, 0.34700000000000003, 0.0));
                        run(
                           "maxpro_wheel",
                           new VehicleParticleClient.Context(
                              origin, yaw, wheel.linearVelocity().multiply(0.05), 0.75, block, state, null, variables(wheelVars, h.tickCount)
                           ),
                           emitter,
                           "wheel" + i,
                           "wheel",
                           false
                        );
                     }
                  }
               }

               HumveeWeaponSystem.Snapshot w = h.weaponSnapshot();
               HumveeTurretAim.Angles aim = WeaponAimClient.sample(h);
               if (w != null && h.variant().defaultWeapon().equals("tow") && w.installedReloadTicks() > 0 && emitter.reload == 0) {
                  HashMap<String, Double> v = new HashMap<>();
                  v.put("gun_reload", 1.0);
                  v.put("gun_pitch", (double)(-aim.elevation()));
                  run(
                     "towhamve",
                     new VehicleParticleClient.Context(
                        r.worldPoint(h.variant().weaponMount()),
                        r.rotation().multiply(Quat.axisAngle(Vec3.Y, Math.toRadians(aim.yaw()))),
                        r.linearVelocity().multiply(0.05),
                        1.0,
                        under,
                        Blocks.AIR.defaultBlockState(),
                        null,
                        variables(v, h.tickCount)
                     ),
                     new VehicleParticleClient.Emitter(),
                     "reload",
                     "muzzle",
                     true
                  );
               }

               emitter.reload = w == null ? 0 : w.installedReloadTicks();
               VehicleParticleClient.CooldownSmoke cooldown = COOLDOWNS.get(h.getUUID());
               if (cooldown != null) {
                  VehicleParticleClient.Context previous = cooldown.context;
                  cooldown.context = new VehicleParticleClient.Context(
                     r.worldPoint(h.variant().weaponMount()),
                     r.rotation().multiply(Quat.axisAngle(Vec3.Y, Math.toRadians(aim.yaw()))),
                     r.linearVelocity().multiply(0.05),
                     previous.scale(),
                     previous.block(),
                     previous.state(),
                     null,
                     k -> k.equals("gun_pitch") ? -aim.elevation() : previous.variables().applyAsDouble(k)
                  );
               }
            }
         }
      }
   }

   private static void tracked(Bmp2Entity entity, VehicleParticleClient.Emitter emitter) {
      if (BUDGET.inRange(entity.position().distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()), false)) {
         RenderAssembly.Frame frame = entity.assembly().binding().renderFrame(0.0);
         BodyState root = frame.snapshot().bodies().get(entity.rig().hull().id());
         BlockPos block = BlockPos.containing(mc(root.position())).below();
         Map<String, Double> vars = materials(level.getBlockState(block));
         double speed = Math.abs(root.linearVelocity().dot(root.rotation().rotate(Vec3.Z)));
         vars.put("speed", speed);
         vars.put("velocity", root.linearVelocity().length());
         vars.put("vertical_speed", root.linearVelocity().y());
         vars.put("engine_running_1", entity.running() ? 1.0 : 0.0);
         vars.put("damage_totaled", 0.0);
         vars.put("damage", 0.0);
         vars.put("part_present_3", 1.0);
         emitter.enginePhase = emitter.enginePhase + (entity.running() ? 180.0 : 0.0);

         for (int i = 1; i <= 6; i++) {
            vars.put("engine_piston_1_" + i + "_cam_1", entity.running() && (emitter.enginePhase + i * 120) % 720.0 < 360.0 ? 1.0 : 0.0);
         }

         run(
            "bmp2_hull",
            new VehicleParticleClient.Context(
               root.position(), root.rotation(), root.linearVelocity().multiply(0.05), 1.0, block, level.getBlockState(block), null, variables(vars, entity.tickCount)
            ),
            emitter,
            "tracked-body",
            "body",
            false
         );
         if (entity.fx() != 0) {
            TrackedSpec spec = entity.spec();
            Vec3 stowage = (entity.fx() & 8) != 0 ? stowageTop(entity) : null;
            Vec3 deck = DECKS.computeIfAbsent(
               entity.getUUID(),
               id -> {
                  BodyState pose = entity.hullPose();
                  Vec3 top = pose.worldPoint(spec.engine().add(new Vec3(0.0, 3.0, 0.0)));
                  TrackedBallistics.Hit hitx = entity.assembly()
                     .ballistics()
                     .cast(top, pose.worldPoint(spec.engine()))
                     .stream()
                     .filter(l -> !l.startedInside() && l.module() != TrackedBallistics.Module.TURRET && l.module() != TrackedBallistics.Module.GUN)
                     .findFirst()
                     .orElse(null);
                  return hitx == null
                     ? spec.engine().add(new Vec3(0.0, spec.engineHalf().y(), 0.0))
                     : pose.rotation().conjugate().rotate(hitx.point().subtract(pose.position())).add(new Vec3(0.0, 0.05, 0.0));
               }
            );
            moduleFx(entity.fx(), root, deck, spec.engineHalf(), stowage, root.linearVelocity(), entity.cookOffFireball());
         }

         for (int side = 0; side < 2; side++) {
            int board = side;
            Bmp2Rig.Roller roller = entity.rig()
               .rollers()
               .stream()
               .filter(
                  r -> r.side() == board
                     && r.index() == (root.linearVelocity().dot(root.rotation().rotate(Vec3.Z)) < 0.0 ? 0 : entity.spec().gear().roadWheels() - 1)
               )
               .findFirst()
               .orElseThrow();
            BodyState state = frame.snapshot().bodies().get(roller.body().id());
            Vec3 lane = state.worldPoint(new Vec3((side == 0 ? 1 : -1) * 0.06164000000000014, 0.0, 0.0));
            net.minecraft.world.phys.Vec3 center = mc(lane);
            double radius = Bmp2Spec.contactRadius(roller.index());
            BlockHitResult hit = level.clip(
               new ClipContext(
                  center.add(0.0, 0.05, 0.0),
                  center.add(0.0, -radius - 0.18, 0.0),
                  net.minecraft.world.level.ClipContext.Block.COLLIDER,
                  Fluid.ANY,
                  entity
               )
            );
            boolean grounded = hit.getType() != Type.MISS && center.y - hit.getLocation().y <= radius + 0.13;
            BlockPos ground = grounded ? hit.getBlockPos() : BlockPos.containing(center).below();
            BlockState tile = level.getBlockState(ground);
            Map<String, Double> v = materials(tile);
            v.put("ground_onground", grounded ? 1.0 : 0.0);
            v.put("ground_contacted", grounded && !emitter.grounded[side] ? 1.0 : 0.0);
            emitter.grounded[side] = grounded;
            v.put("speed", Math.abs(root.pointVelocity(state.position()).dot(root.rotation().rotate(Vec3.Z))));
            v.put("velocity", root.linearVelocity().length());
            v.put("slip", Math.abs(root.angularVelocity().y()) * 30.0);
            v.put("brake", entity.parking() ? 1.0 : 0.0);
            v.put("p_brake", entity.parking() ? 1.0 : 0.0);
            v.put("rain_strength", (double)level.getRainLevel(1.0F));
            Vec3 patch = grounded ? physics(hit.getLocation()) : lane.subtract(Vec3.Y.multiply(radius));
            run(
               "bmd4_tracklink",
               new VehicleParticleClient.Context(
                  patch.add(Vec3.Y.multiply(0.192)),
                  SourceParticleDefinitions.facing(root.rotation().rotate(Vec3.Z)),
                  root.linearVelocity().multiply(0.05),
                  1.0,
                  ground,
                  tile,
                  null,
                  variables(v, entity.tickCount)
               ),
               emitter,
               "track" + side,
               "wheel",
               false
            );
         }
      }
   }

   public static Vec3 engineDeck(HumveeEntity h, BodyState r) {
      return level == null ? null : deck(h, r);
   }

   private static Vec3 deck(HumveeEntity h, BodyState r) {
      return DECKS.computeIfAbsent(
         h.getUUID(),
         id -> {
            HumveeInspectionLayout.Module engine = HumveeInspectionLayout.modules(h.variant())
               .stream()
               .filter(m -> m.part() == HumveeDamage.Part.ENGINE)
               .findFirst()
               .orElse(null);
            Vec3 centre = engine == null ? h.variant().enginePoint() : engine.center();
            Vec3 spread = engine == null ? new Vec3(0.3, 0.0, 0.3) : engine.half();
            Vec3 top = r.worldPoint(centre.add(new Vec3(0.0, 3.0, 0.0)));
            HumveePicker.BallisticHit hit = VehicleWorld.get(level)
               .ballistic(h, top, r.worldPoint(centre))
               .stream()
               .filter(l -> !l.startedInside())
               .findFirst()
               .orElse(null);
            return hit == null
               ? centre.add(new Vec3(0.0, spread.y(), 0.0))
               : r.rotation().conjugate().rotate(hit.point().subtract(r.position())).add(new Vec3(0.0, 0.05, 0.0));
         }
      );
   }

   private static double surfaceAt(Vec3 p) {
      BlockPos pos = BlockPos.containing(mc(p)).below(2);
      double surface = Double.NaN;
      boolean in = false;

      for (int i = 0; i < 12; pos = pos.above()) {
         FluidState f = level.getFluidState(pos);
         if (f.is(FluidTags.WATER)) {
            in = true;
            surface = pos.getY() + f.getHeight(level, pos);
         } else if (in) {
            break;
         }

         i++;
      }

      return surface;
   }

   private static void water(HumveeEntity h, BodyState r, VehicleNetwork.State t) {
      UUID id = h.getUUID();
      double[] seen = WATER_SEEN.computeIfAbsent(id, k -> new double[]{h.flooded(), -1.0, 0.0});
      Vec3 lo = h.variant().bodyMin();
      Vec3 hi = h.variant().bodyMax();
      Vec3 com = r.centerOfMass();
      Vec3 bottom = r.worldPoint(new Vec3(0.0, lo.y(), (lo.z() + hi.z()) / 2.0));
      double surface = surfaceAt(new Vec3(com.x(), bottom.y(), com.z()));
      double depth = Double.isFinite(surface) ? surface - bottom.y() : -1.0;
      Vec3 carry = r.linearVelocity().multiply(0.05);
      double speed = r.linearVelocity().length();
      boolean running = t.running();
      if (seen[1] < 0.05 && depth >= 0.05 && Double.isFinite(surface) && speed > 2.0) {
         weaponFx(
            "ivf_water_entry", new Vec3(com.x(), surface, com.z()), Quat.IDENTITY, Vec3.ZERO, Math.min(2.5, 0.5 + speed * 0.15), null, null, Map.of(), 0, false
         );
      }

      seen[1] = depth;
      if (depth > 0.1 && Double.isFinite(surface) && speed > 1.0 && h.tickCount % 2 == 0) {
         Vec3 heading = r.rotation().rotate(Vec3.Z);
         boolean ahead = heading.dot(r.linearVelocity()) >= 0.0;
         Vec3 bow = r.worldPoint(new Vec3(0.0, 0.0, ahead ? hi.z() : lo.z()));
         weaponFx(
            "ivf_wake",
            new Vec3(bow.x(), surface, bow.z()),
            Quat.IDENTITY,
            carry.multiply(0.3),
            Math.min(2.0, 0.5 + speed * 0.12),
            null,
            null,
            Map.of(),
            0,
            false
         );
      }

      Vec3 intake = r.worldPoint(EngineIntake.point(h.variant()));
      double atIntake = surfaceAt(intake);
      double forward = r.rotation().rotate(Vec3.Z).dot(r.linearVelocity());
      double gulp = EngineIntake.submerged(Double.isFinite(atIntake) ? atIntake - intake.y() : Double.NaN, forward);
      if (running && gulp > 0.0 && h.tickCount % 3 == 0) {
         weaponFx("ivf_intake_gulp", new Vec3(intake.x(), atIntake, intake.z()), Quat.IDENTITY, carry, 0.6 + gulp, null, null, Map.of(), 0, false);
      }

      double misfire = h.engineWater();
      if (running && misfire > 0.02 && level.random.nextDouble() < 0.12 + misfire * 0.6) {
         Vec3 puff = r.worldPoint(deck(h, r));
         double over = surfaceAt(puff);
         if (Double.isFinite(over) && over > puff.y()) {
            bubbles(puff, over, 4 + (int)(misfire * 10.0));
         } else {
            weaponFx("ivf_engine_cough", puff, Quat.IDENTITY, carry, 0.7 + misfire, null, null, Map.of(), 0, false);
         }
      }

      double flooded = h.flooded();
      double rise = Math.max(0.0, flooded - seen[0]);
      seen[0] = flooded;
      seen[2] = seen[2] * 0.9 + rise * 0.1;
      double airOut = seen[2] * 20.0 * VehicleWater.air(h.variant());
      if (Double.isFinite(surface) && depth > 0.0 && airOut > 0.004) {
         int count = Math.min(60, (int)Math.ceil(airOut * 60.0));
         ArrayList<Vec3> doors = new ArrayList<>();

         for (HumveeRig.Door d : h.rig().doors()) {
            String mesh = d.spec().mesh();
            if (!mesh.equals("stand") && (h.rig().open(mesh) || h.rig().detached(mesh))) {
               doors.add(d.spec().pivot());
            }
         }

         for (int i = 0; i < Math.min(12, count); i++) {
            Vec3 local = !doors.isEmpty() && level.random.nextDouble() < 0.7
               ? doors.get(level.random.nextInt(doors.size())).add(new Vec3(0.0, level.random.nextDouble() - 0.5, 0.0))
               : new Vec3(
                  lo.x() + level.random.nextDouble() * (hi.x() - lo.x()),
                  lo.y() + level.random.nextDouble() * (hi.y() - lo.y()),
                  lo.z() + level.random.nextDouble() * (hi.z() - lo.z())
               );
            Vec3 p = r.worldPoint(local);
            double over = surfaceAt(p);
            if (Double.isFinite(over) && over > p.y()) {
               bubbles(p, over, Math.max(1, count / 12));
            }
         }
      }
   }

   private static void bubbles(Vec3 at, double surface, int count) {
      net.minecraft.world.phys.Vec3 p = mc(at);
      if (washBudget(p, 20)) {
         for (int i = 0; i < count; i++) {
            double x = p.x + (level.random.nextDouble() - 0.5) * 0.6;
            double z = p.z + (level.random.nextDouble() - 0.5) * 0.6;
            level.addParticle(ParticleTypes.BUBBLE, x, p.y + level.random.nextDouble() * 0.3, z, 0.0, 0.25 + level.random.nextDouble() * 0.2, 0.0);
            if (i % 2 == 0) {
               level.addParticle(ParticleTypes.BUBBLE_POP, x, surface + 0.02, z, 0.0, 0.02, 0.0);
            }
         }
      }
   }

   private static void hydrolockBurst(HumveeEntity h, BodyState r, Vec3 deck) {
      Vec3 intake = r.worldPoint(EngineIntake.point(h.variant()));
      BlockPos pos = BlockPos.containing(mc(intake));
      double surface = intake.y();

      for (int i = 0; i < 8; pos = pos.above()) {
         FluidState f = level.getFluidState(pos);
         if (!f.is(FluidTags.WATER)) {
            break;
         }

         surface = pos.getY() + f.getHeight(level, pos);
         i++;
      }

      Vec3 carry = r.linearVelocity().multiply(0.05);
      weaponFx("ivf_hydrolock", new Vec3(intake.x(), surface, intake.z()), Quat.IDENTITY, carry, 1.0, null, null, Map.of(), 0, false);
      Vec3 top = r.worldPoint(deck);
      double over = surfaceAt(top);
      if (Double.isFinite(over) && over > top.y()) {
         bubbles(top, over, 16);
      } else {
         weaponFx("ivf_hydrolock_steam", top, Quat.IDENTITY, carry, 1.3, null, null, Map.of(), 0, false);
      }
   }

   private static void moduleFx(int fx, BodyState root, Vec3 deck, Vec3 spread, Vec3 stowage, Vec3 velocity, double fireball) {
      ParticleStatus setting = (ParticleStatus)Minecraft.getInstance().options.particles().get();
      RandomSource random = level.random;
      Vec3 carry = velocity.multiply(0.05);
      int smoke = fx & 3;
      boolean fire = (fx & 4) != 0;
      boolean cookOff = (fx & 8) != 0;
      Supplier<Vec3> onDeck = () -> root.worldPoint(
         deck.add(new Vec3((random.nextDouble() - 0.5) * spread.x() * 1.6, 0.0, (random.nextDouble() - 0.5) * spread.z() * 1.6))
      );
      if (smoke == 1 && setting != ParticleStatus.MINIMAL && random.nextFloat() < 0.45F) {
         Vec3 p = onDeck.get();
         level.addParticle(ParticleTypes.SMOKE, p.x(), p.y(), p.z(), carry.x(), carry.y() + 0.04, carry.z());
      }

      if (smoke >= 2 || fire) {
         for (int i = 0; i < (setting == ParticleStatus.MINIMAL ? 1 : 2); i++) {
            Vec3 p = onDeck.get();
            level.addParticle(
               ParticleTypes.LARGE_SMOKE,
               p.x(),
               p.y(),
               p.z(),
               carry.x() + (random.nextDouble() - 0.5) * 0.02,
               carry.y() + 0.06,
               carry.z() + (random.nextDouble() - 0.5) * 0.02
            );
         }
      }

      if (fire) {
         HeatHaze.fire(root.worldPoint(deck), Math.max(0.8, Math.max(spread.x(), spread.z()) * 2.0));

         for (int i = 0; i < 3; i++) {
            Vec3 p = onDeck.get();
            level.addParticle(
               ParticleTypes.FLAME,
               p.x(),
               p.y(),
               p.z(),
               carry.x() + (random.nextDouble() - 0.5) * 0.03,
               carry.y() + 0.03 + random.nextDouble() * 0.03,
               carry.z() + (random.nextDouble() - 0.5) * 0.03
            );
         }

         if (random.nextFloat() < 0.12F) {
            Vec3 p = onDeck.get();
            level.addParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, p.x(), p.y() + 0.2, p.z(), carry.x(), 0.07, carry.z());
         }
      }

      if (cookOff && stowage != null) {
         Vec3 p = root.worldPoint(stowage);
         HeatHaze.fire(p, 1.4);

         for (int i = 0; i < 4; i++) {
            level.addParticle(
               ParticleTypes.FLAME,
               p.x() + (random.nextDouble() - 0.5) * 0.6,
               p.y() + 0.3 + random.nextDouble() * 0.4,
               p.z() + (random.nextDouble() - 0.5) * 0.6,
               carry.x() + (random.nextDouble() - 0.5) * 0.08,
               carry.y() + 0.08 + random.nextDouble() * 0.1,
               carry.z() + (random.nextDouble() - 0.5) * 0.08
            );
         }

         TracerClient.cookOffBurning(p.x(), p.y() + 0.1, p.z(), Math.min(3.5, fireball * 0.4));
         if (random.nextFloat() < 0.3F) {
            level.addParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, p.x(), p.y() + 0.5, p.z(), carry.x(), 0.09, carry.z());
         }
      }
   }

   public static void wreckFx(int fx, BodyState root, Vec3 deck, Vec3 spread) {
      if (fx != 0 && prepare() != null && !Minecraft.getInstance().isPaused()) {
         moduleFx(fx, root, deck, spread, null, Vec3.ZERO, 0.0);
      }
   }

   private static Vec3 stowageTop(Bmp2Entity entity) {
      Vec3 stowage = TrackedStowage.hullCentre(entity.spec());
      return stowage == null
         ? null
         : STOWAGE_TOPS.computeIfAbsent(
            entity.getUUID(),
            id -> {
               BodyState pose = entity.hullPose();
               TrackedBallistics.Hit hit = entity.assembly()
                  .ballistics()
                  .cast(pose.worldPoint(stowage.add(new Vec3(0.0, 4.0, 0.0))), pose.worldPoint(stowage))
                  .stream()
                  .filter(l -> !l.startedInside() && l.module() != TrackedBallistics.Module.GUN)
                  .findFirst()
                  .orElse(null);
               return hit == null
                  ? stowage.add(new Vec3(0.0, 1.0, 0.0))
                  : pose.rotation().conjugate().rotate(hit.point().subtract(pose.position())).add(new Vec3(0.0, 0.05, 0.0));
            }
         );
   }

   private static Vec3 stowageTop(HumveeEntity h, BodyState r) {
      Vec3 stowage = HumveeInspectionLayout.anchor(h.variant(), HumveeDamage.Part.AMMO);
      return stowage == null
         ? null
         : STOWAGE_TOPS.computeIfAbsent(
            h.getUUID(),
            id -> {
               HumveePicker.BallisticHit hit = VehicleWorld.get(level)
                  .ballistic(h, r.worldPoint(stowage.add(new Vec3(0.0, 4.0, 0.0))), r.worldPoint(stowage))
                  .stream()
                  .filter(l -> !l.startedInside())
                  .findFirst()
                  .orElse(null);
               return hit == null
                  ? stowage.add(new Vec3(0.0, 0.6, 0.0))
                  : r.rotation().conjugate().rotate(hit.point().subtract(r.position())).add(new Vec3(0.0, 0.05, 0.0));
            }
         );
   }

   private static void cookOff(MountedWeapons.Effect effect) {
      double radius = effect.cookOffRadius();
      if (effect.hitKind() == 3) {
         Vec3 at = effect.muzzle();
         TracerClient.detonation(at.x(), at.y(), at.z(), radius);
         weaponFx("ivf_cookoff", at, Quat.IDENTITY, Vec3.ZERO, radius / 6.0, Vec3.Y, null, Map.of(), 0, true);
         count("cook_off_detonations");
      } else {
         Vec3 at = effect.hit();

         for (Entity e : level.entitiesForRendering()) {
            if (e.getUUID().equals(effect.vehicle())) {
               if (e instanceof Bmp2Entity b) {
                  Vec3 top = stowageTop(b);
                  if (top != null) {
                     at = b.hullPose().worldPoint(top);
                  }
               } else if (e instanceof HumveeEntity h && h.poseBuffer.ready()) {
                  BodyState r = root(h);
                  Vec3 top = r == null ? null : stowageTop(h, r);
                  if (top != null) {
                     at = r.worldPoint(top);
                  }
               }
               break;
            }
         }

         TracerClient.cookOffBurst(at.x(), at.y(), at.z(), radius);
         weaponFx("ivf_armor_hit", at, Quat.IDENTITY, Vec3.ZERO, radius / 4.5, Vec3.Y, null, Map.of(), 0, false);
         count("cook_off_bursts");
      }
   }

   public static int exhaustPuffs() {
      return exhaustPuffs;
   }

   private static void bikeExhaust(HumveeEntity h, BodyState r, VehicleNetwork.State t) {
      if (t.running() && Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
         double rpm = t.rpm();
         double load = Math.max((double)t.throttle(), Math.max(0.0, Math.min(1.0, (rpm - 1700.0) / 8800.0)));
         RandomSource random = level.random;
         int puffs = random.nextDouble() < 0.027777777777777776 + 0.07222222222222223 * load * load ? 1 : 0;
         if (puffs != 0) {
            exhaustPuffs += puffs;
            Vec3 tip = r.worldPoint(PitBikeSpec.EXHAUST);
            Vec3 out = r.rotation().rotate(PitBikeSpec.EXHAUST_NORMAL);
            Vec3 carry = r.linearVelocity().multiply(0.05);
            if (Boolean.getBoolean("ivf.particleDebug")) {
               BodyState drawn = VehicleWorld.get(level).rendered(h, 0.0).snapshot().bodies().get(h.physicsId() + "/chassis");
               if (drawn != null) {
                  LoggerFactory.getLogger(VehicleParticleClient.class)
                     .info(
                        "exhaust offset along heading {} m, speed {} m/s",
                        String.format("%.3f", tip.subtract(drawn.worldPoint(PitBikeSpec.EXHAUST)).dot(r.rotation().rotate(Vec3.Z))),
                        String.format("%.1f", r.linearVelocity().length())
                     );
               }
            }

            for (int i = 0; i < puffs; i++) {
               double speed = 0.015 + 0.04 * load;
               level.addParticle(
                  ParticleTypes.SMOKE,
                  tip.x() + (random.nextDouble() - 0.5) * 0.02,
                  tip.y() + (random.nextDouble() - 0.5) * 0.02,
                  tip.z() + (random.nextDouble() - 0.5) * 0.02,
                  carry.x() * 0.6 + out.x() * speed + (random.nextDouble() - 0.5) * 0.012,
                  carry.y() * 0.6 + out.y() * speed + 0.006 + (random.nextDouble() - 0.5) * 0.01,
                  carry.z() * 0.6 + out.z() * speed + (random.nextDouble() - 0.5) * 0.012
               );
            }
         }
      }
   }

   static net.minecraft.world.phys.Vec3 mc(Vec3 p) {
      return new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z());
   }

   static Vec3 physics(net.minecraft.world.phys.Vec3 p) {
      return new Vec3(p.x, p.y, p.z);
   }

   public static void referenceWheel(String id, Vec3 patch, BlockState state, int age, boolean ocp, boolean wet) {
      if (!Boolean.getBoolean("ivf.sourceParticleSmoke")) {
         throw new IllegalStateException("Reference fixture disabled");
      } else if (prepare() != null) {
         Map<String, Double> vars = materials(state);
         vars.put("speed", 36.0);
         vars.put("velocity", 0.5);
         vars.put("slip", 10.0);
         vars.put("brake", 1.0);
         vars.put("p_brake", 1.0);
         vars.put("ground_onground", 1.0);
         vars.put("ground_contacted", age == 0 ? 1.0 : 0.0);
         vars.put("rain_strength", wet ? 1.0 : 0.0);
         String name = ocp ? "wheellarge" : "maxpro_wheel";
         double offset = SourceParticleDefinitions.profile(name)
            .stream()
            .filter(
               d -> SourceParticleDefinitions.number(d, "distance", 0.0) > 0.0
                  && SourceParticleDefinitions.string(d, "renderingOrientation", "").equals("fixed")
            )
            .mapToDouble(d -> SourceParticleDefinitions.vector(d, "pos", Vec3.ZERO).y())
            .findFirst()
            .orElse(-0.46);
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(
            patch.add(new Vec3(0.0, -offset * 0.75 + 0.002, 0.0)),
            Quat.IDENTITY,
            new Vec3(0.0, 0.0, 0.5),
            0.75,
            BlockPos.containing(mc(patch)).below(),
            state,
            null,
            variables(vars, age)
         );
         run(name, c, REFERENCE_EMITTERS.computeIfAbsent(id, k -> new VehicleParticleClient.Emitter()), "wheel", "wheel", false);
      }
   }

   public static void referenceMuzzle(String name, Vec3 origin) {
      if (!Boolean.getBoolean("ivf.sourceParticleSmoke")) {
         throw new IllegalStateException("Reference fixture disabled");
      } else if (prepare() != null) {
         HashMap<String, Double> vars = new HashMap<>();
         vars.put("gun_fired", 1.0);
         vars.put("gun_cooldown", 1.0);
         vars.put("gun_muzzleflash", 1.0);
         run(
            name,
            new VehicleParticleClient.Context(
               origin, Quat.IDENTITY, Vec3.ZERO, 1.0, BlockPos.containing(mc(origin)), Blocks.AIR.defaultBlockState(), null, variables(vars, 0L)
            ),
            new VehicleParticleClient.Emitter(),
            "muzzle",
            "gun",
            true
         );
      }
   }

   public static List<Vec3> referenceMountedShot(HumveeEntity h) {
      if (Boolean.getBoolean("ivf.liveryVisualSmoke") && prepare() != null) {
         HumveeTurretAim.Angles state = WeaponAimClient.sample(h);
         BodyState r = root(h);
         HumveeWeaponSystem.Spec spec = h.weaponSystem().spec(h.weaponSystem().installed());
         Vec3 muzzle = r.worldPoint(HumveeWeaponSystem.muzzle(h.variant().weaponMount(), spec, state.yaw(), state.elevation()));
         referencePositions = new ArrayList<>();

         List var5;
         try {
            effect(
               new MountedWeapons.Effect(
                  h.getUUID(),
                  h.weaponSystem().installed().ordinal(),
                  muzzle,
                  r.rotation().rotate(HumveeWeaponSystem.direction(state.yaw(), state.elevation())),
                  Vec3.ZERO,
                  null,
                  false,
                  spec.explosion() > 0.0F
               )
            );
            var5 = List.copyOf(referencePositions);
         } finally {
            referencePositions = null;
         }

         return var5;
      } else {
         throw new IllegalStateException("Mounted effect fixture disabled");
      }
   }

   public static Particle referenceSmoke(Vec3 point, int layer, int age, boolean opaqueControl) {
      if (Boolean.getBoolean("ivf.smokeVisualSmoke") && prepare() != null) {
         JsonObject d = SourceParticleDefinitions.profile("40mm_smoke").get(layer).deepCopy();
         d.addProperty("texture", d.getAsJsonArray("textureList").get(4).getAsString());
         d.remove("textureList");
         d.addProperty("randomTexture", false);
         d.addProperty("randomColor", false);
         if (opaqueControl) {
            d.addProperty("transparency", 1);
            d.addProperty("toTransparency", 0);
         }

         VehicleParticleClient.Context c = new VehicleParticleClient.Context(
            point, Quat.IDENTITY, Vec3.ZERO, 1.0, BlockPos.containing(mc(point)), Blocks.AIR.defaultBlockState(), null, k -> 0.0
         );
         VehicleParticleClient.HeldSmoke particle = new VehicleParticleClient.HeldSmoke(d, c, point, age);
         Minecraft.getInstance().particleEngine.add(particle);
         return particle;
      } else {
         throw new IllegalStateException("Smoke fixture disabled");
      }
   }

   public static VehicleParticleClient.ReferenceVisual referenceSmokeState(Particle particle) {
      return ((VehicleParticleClient.HeldSmoke)particle).visual;
   }

   public static void referenceSmokeScene() {
      if (Boolean.getBoolean("ivf.smokeVisualSmoke") && prepare() != null) {
         IMPACTS.clear();
         PROJECTILES.clear();
         FLASHES.clear();
         COOLDOWNS.clear();
         REFERENCE_EMITTERS.clear();
         Minecraft.getInstance().particleEngine.setLevel(level);
         Vec3 point = physics(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()).add(new Vec3(6.0, 0.0, 12.0));
         JsonObject d = SourceParticleDefinitions.profile("towhamve").get(1).deepCopy();
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(
            point, Quat.IDENTITY, Vec3.ZERO, 1.0, BlockPos.containing(mc(point)), Blocks.AIR.defaultBlockState(), null, k -> 0.0
         );
         Minecraft.getInstance().particleEngine.add(new SourceParticle(level, d, c, point, Quat.IDENTITY, Quat.IDENTITY, 400, sprites) {
            @Override
            public void tick() {
            }
         });
      } else {
         throw new IllegalStateException("Smoke fixture disabled");
      }
   }

   public static VehicleParticleClient.DebrisState referenceDebris(Vec3 point, double radius) {
      if (SourceParticle.OBSERVED == null) {
         throw new IllegalStateException("Impact effects fixture disabled");
      } else {
         int burning = 0;
         int grounded = 0;
         int near = 0;
         double fastest = 0.0;
         double furthest = 0.0;

         for (SourceParticle p : List.copyOf(SourceParticle.OBSERVED)) {
            if (p.isAlive()) {
               Vec3 at = p.position();
               if (at.subtract(point).length() < radius) {
                  near++;
               }

               if (p.burning()) {
                  burning++;
                  if (p.grounded()) {
                     grounded++;
                  }

                  fastest = Math.max(fastest, p.horizontalSpeed());
                  furthest = Math.max(furthest, Math.hypot(at.x() - p.spawned.x(), at.z() - p.spawned.z()));
               }
            }
         }

         return new VehicleParticleClient.DebrisState(burning, grounded, fastest, furthest, near);
      }
   }

   public static void referencePerformanceReset() {
      if (!Boolean.getBoolean("ivf.fpsBenchmark")) {
         throw new IllegalStateException("Performance fixture disabled");
      } else {
         clear();
         Minecraft mc = prepare();
         if (mc != null) {
            mc.particleEngine.setLevel(level);
         }
      }
   }

   public static void wreck(Vec3 point, Vec3 velocity, double scale, VehicleParticleClient.WreckFire what) {
      if (prepare() != null) {
         if (what == VehicleParticleClient.WreckFire.FIRE) {
            HeatHaze.fire(point, 1.6 * scale);
         }

         HashMap<String, Double> vars = new HashMap<>();
         vars.put("damage_totaled", 1.0);
         BlockPos block = BlockPos.containing(mc(point));
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(
            point, Quat.IDENTITY, velocity.multiply(0.05), scale, block, level.getBlockState(block), null, variables(vars, 0L)
         );

         for (JsonObject d : SourceParticleDefinitions.profile("humvee")) {
            JsonArray animations = d.getAsJsonArray("activeAnimations");
            if (animations != null && !animations.isEmpty()) {
               boolean totalled = true;

               for (JsonElement a : animations) {
                  totalled &= SourceParticleDefinitions.string(a.getAsJsonObject(), "variable", "").equals("damage_totaled");
               }

               if (totalled) {
                  boolean every = SourceParticleDefinitions.bool(d, "spawnEveryTick");
                  String texture = d.has("textureList")
                     ? d.getAsJsonArray("textureList").get(0).getAsString()
                     : SourceParticleDefinitions.string(d, "texture", "");
                  if (what == VehicleParticleClient.WreckFire.BLAST
                     ? !every
                     : every && what == VehicleParticleClient.WreckFire.FIRE == texture.contains("/fire")) {
                     JsonObject definition = what == VehicleParticleClient.WreckFire.BLAST ? d : SourceParticleDefinitions.withoutOffset(d);

                     for (int q = 0; q < SourceParticleDefinitions.integer(d, "quantity", 0); q++) {
                        emit(definition, c, what == VehicleParticleClient.WreckFire.BLAST ? "blast" : "body", what == VehicleParticleClient.WreckFire.BLAST);
                     }
                  }
               }
            }
         }
      }
   }

   public static void wreckSmoke(Vec3 point, WreckSmokeDefinitions.Puff what, int count) {
      if (prepare() != null) {
         JsonObject d = WreckSmokeDefinitions.get(what, WreckSmokeDefinitions.wind(level.getDayTime() / 24000L));
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(
            point, Quat.IDENTITY, Vec3.ZERO, 1.0, BlockPos.containing(mc(point)), Blocks.AIR.defaultBlockState(), null, k -> 0.0
         );
         landmark = true;

         try {
            for (int i = 0; i < count; i++) {
               emit(d, c, "wreck", false);
            }
         } finally {
            landmark = false;
         }
      }
   }

   public static boolean rotorWash(RotorWashDefinitions.Kind what, Vec3 point, BlockPos block, BlockState state) {
      return rotorWash(what, point, block, state, 1.0);
   }

   public static boolean rotorWash(RotorWashDefinitions.Kind what, Vec3 point, BlockPos block, BlockState state, double scale) {
      return rotorWash(what, point, block, state, scale, Vec3.ZERO);
   }

   public static boolean rotorWash(RotorWashDefinitions.Kind what, Vec3 point, BlockPos block, BlockState state, double scale, Vec3 push) {
      if (prepare() == null) {
         return false;
      } else {
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(point, Quat.IDENTITY, push, scale, block, state, null, k -> 0.0);
         landmark = true;

         boolean var8;
         try {
            var8 = emit(RotorWashDefinitions.get(what), c, "wash", false);
         } finally {
            landmark = false;
         }

         return var8;
      }
   }

   private static int weaponQuantity(JsonObject d, VehicleParticleClient.Context c) {
      double q = SourceParticleDefinitions.integer(d, "quantity", 0);
      if (q <= 0.0) {
         return 0;
      } else if (d.has("ivfMinScale") && c.scale() < SourceParticleDefinitions.number(d, "ivfMinScale", 0.0)) {
         return 0;
      } else if (SourceParticleDefinitions.bool(d, "ivfKeep")) {
         return Math.max(1, (int)Math.round(q * lodThin * (lodDistance > 250.0 ? Math.max(0.4, 250.0 / lodDistance) : 1.0)));
      } else {
         q *= lodThin;
         if (SourceParticleDefinitions.bool(d, "ivfCountByScale")) {
            q *= Math.max(0.35, Math.min(2.0, c.scale()));
         }

         double size = Math.max(SourceParticleDefinitions.number(d, "scale", 0.0), SourceParticleDefinitions.number(d, "toScale", 0.0)) * c.scale();
         if (d.has("model")) {
            size = Math.max(size, 1.0);
         }

         if (lodDistance > 1.0 && size > 0.0 && size / lodDistance < 0.0033333333333333335) {
            count("weapon_lod_skipped");
            return 0;
         } else {
            if (lodDistance > 250.0) {
               q *= Math.max(0.4, 250.0 / lodDistance);
            }

            if (Minecraft.getInstance().options.graphicsMode().get() == GraphicsStatus.FAST) {
               q *= 0.6;
            }

            int whole = (int)q;
            return whole + (level.random.nextDouble() < q - whole ? 1 : 0);
         }
      }
   }

   public static int weaponFx(
      String profile,
      Vec3 point,
      Quat rotation,
      Vec3 velocity,
      double scale,
      Vec3 normal,
      BlockPos ground,
      Map<String, Double> vars,
      int late,
      boolean landmark
   ) {
      return weaponFx(profile, point, rotation, velocity, scale, normal, ground, vars, late, landmark, null);
   }

   public static int weaponFx(
      String profile,
      Vec3 point,
      Quat rotation,
      Vec3 velocity,
      double scale,
      Vec3 normal,
      BlockPos ground,
      Map<String, Double> vars,
      int late,
      boolean landmark,
      BlockState assumed
   ) {
      boolean far = landmark || VehicleParticleClient.landmark;
      return made(profile, point, rotation, velocity, far ? scale * farScale(cameraDistance(point)) : scale, normal, ground, vars, late, far, assumed, 1.0);
   }

   static int made(
      String profile,
      Vec3 point,
      Quat rotation,
      Vec3 velocity,
      double scale,
      Vec3 normal,
      BlockPos ground,
      Map<String, Double> vars,
      int late,
      boolean far,
      BlockState assumed,
      double thin
   ) {
      if (prepare() != null && !SourceParticleDefinitions.profile(profile).isEmpty()) {
         double distance = cameraDistance(point);
         BlockPos block = ground != null ? ground : BlockPos.containing(mc(point));
         BlockState state = level.getBlockState(block);
         if (assumed != null && state.isAir()) {
            state = assumed;
         }

         Map<String, Double> all = materials(state);
         all.putAll(vars);
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(point, rotation, velocity, scale, block, state, normal, variables(all, 0L));
         long before = COUNTS.getOrDefault("source", 0L);
         boolean wasLod = weaponLod;
         boolean wasLandmark = landmark;
         int wasLate = fastForward;
         double wasDistance = lodDistance;
         double wasThin = lodThin;
         weaponLod = true;
         landmark = far;
         fastForward = late;
         lodDistance = distance;
         lodThin = thin * Math.max(0.35, Math.min(1.0, 1.0 - (BUDGET.load() - 0.35) / 0.65));

         try {
            run(profile, c, new VehicleParticleClient.Emitter(), "fx", "burst", true);
         } finally {
            weaponLod = wasLod;
            landmark = wasLandmark;
            fastForward = wasLate;
            lodDistance = wasDistance;
            lodThin = wasThin;
         }

         return (int)(COUNTS.getOrDefault("source", 0L) - before);
      } else {
         return 0;
      }
   }

   public static void weaponTrail(long key, String profile, Vec3 point, Quat rotation, Vec3 velocity, double scale, Map<String, Double> vars) {
      if (prepare() != null && !SourceParticleDefinitions.profile(profile).isEmpty()) {
         scale *= farScale(cameraDistance(point));
         BlockPos block = BlockPos.containing(mc(point));
         VehicleParticleClient.Context c = new VehicleParticleClient.Context(
            point, rotation, velocity, scale, block, Blocks.AIR.defaultBlockState(), null, variables(vars, 0L)
         );
         VehicleParticleClient.Persisted trail = TRAILS.get(key);
         if (trail == null || !trail.profile.equals(profile)) {
            if (TRAILS.size() >= 256) {
               TRAILS.remove(TRAILS.keySet().iterator().next());
            }

            trail = new VehicleParticleClient.Persisted(profile, "trail", c, 10);
            TRAILS.put(key, trail);
         }

         trail.context = c;
         trail.age = 0;
         boolean wasLod = weaponLod;
         boolean wasLandmark = landmark;
         double wasDistance = lodDistance;
         weaponLod = true;
         landmark = true;
         lodDistance = mc(point).distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());

         try {
            run(profile, c, trail.emitter, "trail", "trail", true);
         } finally {
            weaponLod = wasLod;
            landmark = wasLandmark;
            lodDistance = wasDistance;
         }
      }
   }

   public static int weaponTrails() {
      return TRAILS.size();
   }

   public static boolean ripple(double x, double y, double z, double speed) {
      if (!washBudget(new net.minecraft.world.phys.Vec3(x, y, z), 30)) {
         return false;
      } else {
         Minecraft.getInstance().particleEngine.add(new RotorWashRipple(level, x, y, z, speed));
         return true;
      }
   }

   public static boolean washBudget(net.minecraft.world.phys.Vec3 at, int lifetime) {
      return prepare() != null && (!(BUDGET.density() < 1.0) || !(level.random.nextDouble() > BUDGET.density()))
         ? BUDGET.reserve(lifetime, at.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()), false, true)
         : false;
   }

   record Context(Vec3 origin, Quat rotation, Vec3 velocity, double scale, BlockPos block, BlockState state, Vec3 normal, ToDoubleFunction<String> variables) {
      VehicleParticleClient.Context at(Vec3 p, Quat q, Vec3 v) {
         return new VehicleParticleClient.Context(p, q, v, this.scale, this.block, this.state, this.normal, this.variables);
      }
   }

   private static final class CooldownSmoke {
      final String profile;
      VehicleParticleClient.Context context;
      final long until;
      long emitted;
      final Vec3 carry;
      final double from;

      CooldownSmoke(String name, VehicleParticleClient.Context c, long until, long emitted) {
         this.carry = VehicleParticleClient.carry;
         this.from = VehicleParticleClient.carriedFrom;
         this.profile = name;
         this.context = c;
         this.until = until;
         this.emitted = emitted;
      }
   }

   public record DebrisState(int burning, int grounded, double fastest, double furthest, int near) {
   }

   private record Deferred(MountedWeapons.Effect effect, String gun, String ammo, int late, long received, boolean landmark) {
   }

   private record DelayedFlash(JsonObject definition, VehicleParticleClient.Context context, long due, Vec3 carry, double from) {
   }

   public record Diagnostics(Map<String, Long> emitted, long shots, long impacts, long smoke, int live, int emitters) {
   }

   private static final class Emitter {
      final Map<String, Vec3> trail = new HashMap<>();
      final Set<String> active = new HashSet<>();
      final boolean[] grounded = new boolean[4];
      int reload;
      double enginePhase;
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT}
   )
   public static final class Events {
      @SubscribeEvent
      public static void renderTick(RenderTickEvent event) {
         if (event.phase == Phase.START && !VehicleParticleClient.FLASHES.isEmpty()) {
            Minecraft mc = VehicleParticleClient.prepare();
            if (mc != null && !mc.isPaused()) {
               long now = Util.getNanos();
               VehicleParticleClient.FLASHES.removeIf(f -> {
                  if (now < f.due()) {
                     return false;
                  } else {
                     VehicleParticleClient.carry = f.carry();
                     VehicleParticleClient.carriedFrom = f.from();

                     try {
                        for (int i = 0; i < SourceParticleDefinitions.integer(f.definition(), "quantity", 0); i++) {
                           VehicleParticleClient.emit(f.definition(), f.context(), "flash", true);
                        }
                     } finally {
                        VehicleParticleClient.carry = null;
                     }

                     return true;
                  }
               });
            }
         }
      }

      @SubscribeEvent
      public static void unload(Unload event) {
         if (event.getLevel() == VehicleParticleClient.level) {
            VehicleParticleClient.clear();
         }
      }

      @SubscribeEvent(
         priority = EventPriority.LOWEST
      )
      public static void tick(ClientTickEvent event) {
         if (event.phase == Phase.END) {
            Minecraft mc = VehicleParticleClient.prepare();
            if (mc != null && !mc.isPaused() && VehicleParticleClient.lastTick != VehicleParticleClient.level.getGameTime()) {
               VehicleParticleClient.lastTick = VehicleParticleClient.level.getGameTime();
               VanillaBlastFilter.tick(VehicleParticleClient.level);
               HashSet<UUID> ids = new HashSet<>();

               for (Entity e : VehicleParticleClient.level.entitiesForRendering()) {
                  if (e instanceof HumveeEntity h && !h.isRemoved()) {
                     ids.add(h.getUUID());
                     VehicleParticleClient.vehicle(h, VehicleParticleClient.EMITTERS.computeIfAbsent(h.getUUID(), id -> new VehicleParticleClient.Emitter()));
                  } else if (e instanceof Bmp2Entity b && !b.isRemoved()) {
                     ids.add(b.getUUID());
                     VehicleParticleClient.tracked(b, VehicleParticleClient.EMITTERS.computeIfAbsent(b.getUUID(), id -> new VehicleParticleClient.Emitter()));
                  }
               }

               VehicleParticleClient.EMITTERS.keySet().removeIf(id -> !ids.contains(id));
               if (!VehicleParticleClient.STOWAGE_TOPS.isEmpty()) {
                  VehicleParticleClient.STOWAGE_TOPS.keySet().removeIf(id -> !ids.contains(id));
               }

               VehicleParticleClient.PROJECTILES.values().removeIf(p -> ++p.age > p.limit);
               VehicleParticleClient.TRAILS.values().removeIf(p -> ++p.age > p.limit);
               VehicleParticleClient.COOLDOWNS
                  .values()
                  .removeIf(
                     p -> {
                        long nowx = VehicleParticleClient.level.getGameTime();
                        if (nowx >= p.until) {
                           return true;
                        } else if (p.emitted == nowx) {
                           return false;
                        } else {
                           p.emitted = nowx;
                           VehicleParticleClient.Context at = p.carry == null
                              ? p.context
                              : p.context
                                 .at(
                                    p.context.origin().add(p.carry.multiply(Math.max(0.0, VehicleParticleClient.clock(0.0F) - p.from))),
                                    p.context.rotation(),
                                    p.context.velocity()
                                 );

                           for (JsonObject d : SourceParticleDefinitions.profile(p.profile)) {
                              if (VehicleParticleClient.cooldownOnly(d) && SourceParticleDefinitions.bool(d, "spawnEveryTick")) {
                                 for (int i = 0; i < SourceParticleDefinitions.integer(d, "quantity", 0); i++) {
                                    VehicleParticleClient.emit(d, at, "muzzle", true);
                                 }
                              }
                           }

                           return false;
                        }
                     }
                  );
               VehicleParticleClient.IMPACTS.removeIf(p -> {
                  if (++p.age >= p.limit) {
                     return true;
                  } else {
                     boolean wasx = VehicleParticleClient.landmark;
                     VehicleParticleClient.landmark = p.landmark;

                     try {
                        VehicleParticleClient.run(p.profile, p.context, p.emitter, "bullet", p.category, true);
                     } finally {
                        VehicleParticleClient.landmark = wasx;
                     }

                     return false;
                  }
               });
               if (!VehicleParticleClient.DEFERRED.isEmpty()) {
                  net.minecraft.world.phys.Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                  long now = VehicleParticleClient.level.getGameTime();

                  for (VehicleParticleClient.Deferred deferred : List.copyOf(VehicleParticleClient.DEFERRED)) {
                     long age = deferred.late() + Math.max(0L, now - deferred.received());
                     if (age >= deferred.effect().lingerTicks()) {
                        VehicleParticleClient.DEFERRED.remove(deferred);
                     } else {
                        double distance = VehicleParticleClient.mc(deferred.effect().hit()).distanceToSqr(camera);
                        if (deferred.landmark() ? VehicleParticleClient.BUDGET.inLandmarkRange(distance) : VehicleParticleClient.BUDGET.inRange(distance, true)
                           )
                         {
                           VehicleParticleClient.DEFERRED.remove(deferred);
                           VehicleParticleClient.count("deferred_played");
                           boolean was = VehicleParticleClient.landmark;
                           VehicleParticleClient.landmark = deferred.landmark();

                           try {
                              VehicleParticleClient.effect(deferred.effect(), deferred.gun(), deferred.ammo(), (int)Math.max(1L, age));
                           } finally {
                              VehicleParticleClient.landmark = was;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static final class HeldSmoke extends SourceParticle {
      private VehicleParticleClient.ReferenceVisual visual;

      HeldSmoke(JsonObject d, VehicleParticleClient.Context c, Vec3 point, int atAge) {
         super(
            VehicleParticleClient.level,
            d,
            c,
            point,
            Quat.IDENTITY,
            Quat.IDENTITY,
            SourceParticleDefinitions.integer(d, "duration", 0),
            VehicleParticleClient.sprites
         );
         this.age = atAge;
      }

      @Override
      public void tick() {
      }

      @Override
      public void render(VertexConsumer output, Camera camera, float partial) {
         super.render(output, camera, 0.0F);
      }

      @Override
      protected void observeReference(double scale, float alpha, float r, float g, float b, int light) {
         this.visual = new VehicleParticleClient.ReferenceVisual(scale, alpha, r, g, b, light, RenderSystem.getShaderTexture(2));
      }
   }

   private static final class Persisted {
      final String profile;
      final String category;
      final VehicleParticleClient.Emitter emitter = new VehicleParticleClient.Emitter();
      VehicleParticleClient.Context context;
      int age;
      int limit;
      final boolean landmark;

      Persisted(String name, String category, VehicleParticleClient.Context c, int limit) {
         this.landmark = VehicleParticleClient.landmark;
         this.profile = name;
         this.category = category;
         this.context = c;
         this.limit = limit;
      }
   }

   public record ReferenceVisual(double scale, float alpha, float red, float green, float blue, int light, int lightTexture) {
   }

   public interface Wind {
      boolean sample(double var1, double var3, double var5, double[] var7);
   }

   public static enum WreckFire {
      SMOKE,
      FIRE,
      BLAST;
   }
}
