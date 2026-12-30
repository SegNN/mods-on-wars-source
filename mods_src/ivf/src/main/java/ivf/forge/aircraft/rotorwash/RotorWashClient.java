package ivf.forge.aircraft.rotorwash;

import ivf.aircraft.rotorwash.RotorWashField;
import ivf.aircraft.rotorwash.WashDrag;
import ivf.forge.client.particle.RotorWashDefinitions;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.physics.math.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RotorWashClient {
   static final double DUST = 24.0;
   static final double RIPPLES = 2.2;
   static final double LEAF_PROBES = 8.0;
   static final double LIFT = 5.0;
   static final double LEAF_FULL = 18.0;
   static final double TURBULENCE = 0.3;
   private static final double[] OUT = new double[3];
   private static final double[] ONE = new double[3];
   private static final double[] DV = new double[3];
   private static final MutableBlockPos POS = new MutableBlockPos();
   private static double pushX;
   private static double pushY;
   private static double pushZ;
   private static double pushDensity = 1.225;
   private static long pushTick = Long.MIN_VALUE;
   private static float cachedWidth;
   private static float cachedHeight;
   private static WashDrag.Body cachedBody;
   static int ripplesMade;
   private static double size = 1.0;
   private static Vec3 push = Vec3.ZERO;

   private RotorWashClient() {
   }

   static void visual(double x, double y, double z, float ax, float ay, float az, float radius, float thrust, float density, float vx, float vy, float vz) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         RotorWash.fromNetwork(level, x, y, z, ax, ay, az, radius, thrust, density, vx, vy, vz);
      }
   }

   static void wind(float x, float y, float z, float density) {
      ClientLevel level = Minecraft.getInstance().level;
      pushX = x;
      pushY = y;
      pushZ = z;
      pushDensity = density;
      pushTick = level == null ? Long.MIN_VALUE : level.getGameTime();
   }

   public static double lod(double distance) {
      if (distance <= 60.0) {
         return 1.0;
      } else {
         double t = Math.max(0.0, 1.0 - (distance - 60.0) / 360.0);
         return t * t;
      }
   }

   private static int count(RandomSource random, double expected) {
      int n = (int)expected;
      return random.nextDouble() < expected - n ? n + 1 : n;
   }

   private static RotorWashClient.Surface classify(BlockState state) {
      if (state.isAir()) {
         return RotorWashClient.Surface.NONE;
      } else if (state.getFluidState().is(FluidTags.WATER)) {
         return RotorWashClient.Surface.WATER;
      } else if (state.is(BlockTags.LEAVES)) {
         return RotorWashClient.Surface.LEAVES;
      } else if (state.is(BlockTags.SNOW) || state.is(BlockTags.ICE) || state.is(Blocks.POWDER_SNOW)) {
         return RotorWashClient.Surface.SNOW;
      } else if (state.is(BlockTags.SAND)) {
         return RotorWashClient.Surface.SAND;
      } else if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MOSS_BLOCK)) {
         return RotorWashClient.Surface.GRASS;
      } else if (state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH)) {
         return RotorWashClient.Surface.DIRT;
      } else {
         return state.is(Blocks.GRAVEL) ? RotorWashClient.Surface.GRAVEL : RotorWashClient.Surface.STONE;
      }
   }

   static void visuals(Level l, RotorWash.Source s) {
      if (l instanceof ClientLevel level) {
         Minecraft mc = Minecraft.getInstance();
         if (level == mc.level) {
            RotorWashField f = s.field;
            if (f.active) {
               long now = level.getGameTime();
               int weight = s.visual == Long.MIN_VALUE ? 1 : (int)Math.max(1L, Math.min(4L, now - s.visual));
               s.visual = now;
               net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
               double dx = camera.x - f.footX;
               double dy = camera.y - f.groundY;
               double dz = camera.z - f.footZ;
               double lod = lod(Math.sqrt(dx * dx + dy * dy + dz * dz));
               if (!(lod <= 0.0)) {
                  RandomSource random = level.random;
                  double intensity = Math.min(1.4, f.intensity());
                  double scale = Math.sqrt(f.radius / 7.32);
                  double share = weight * lod * Math.pow(intensity, 1.3) * scale;
                  int dust = count(random, 24.0 * share);

                  for (int i = 0; i < dust; i++) {
                     double r = random.nextDouble() < 0.6
                        ? f.radius * (0.5 + random.nextDouble() * 1.2)
                        : f.radius * 1.7 + (f.reach * 0.5 - f.radius * 1.7) * random.nextDouble() * random.nextDouble();
                     if (!(f.radial(r) < 5.0)) {
                        double angle = random.nextDouble() * Math.PI * 2.0;
                        double x = f.footX + Math.cos(angle) * r;
                        double z = f.footZ + Math.sin(angle) * r;
                        ground(level, f, x, z, random);
                     }
                  }

                  int ripples = count(random, 2.2 * share);

                  for (int ix = 0; ix < ripples; ix++) {
                     ripple(level, f, random);
                  }

                  int probes = count(random, 8.0 * share);

                  for (int ix = 0; ix < probes; ix++) {
                     leaves(level, f, random);
                  }
               }
            }
         }
      }
   }

   private static void ground(ClientLevel level, RotorWashField f, double x, double z, RandomSource random) {
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      int top = level.getHeight(Types.MOTION_BLOCKING, bx, bz);
      BlockPos below = POS.set(bx, top - 1, bz).immutable();
      BlockState state = level.getBlockState(below);
      RotorWashClient.Surface kind = classify(state);
      Vec3 at = new Vec3(x, top + 0.15, z);
      switch (kind) {
         case DIRT:
            wash(RotorWashDefinitions.Kind.DIRT, at, below, state);
            if (random.nextDouble() < 0.55) {
               wash(RotorWashDefinitions.Kind.CLOD, at, below, state);
            }
            break;
         case GRASS:
            wash(RotorWashDefinitions.Kind.GRASS_DUST, at, below, state);
            if (random.nextDouble() < 0.45) {
               wash(RotorWashDefinitions.Kind.LEAF, at, below, state);
            }

            if (random.nextDouble() < 0.5) {
               wash(RotorWashDefinitions.Kind.CUTTINGS, at, below, state);
            }

            if (random.nextDouble() < 0.12) {
               wash(RotorWashDefinitions.Kind.CLOD, at, below, state);
            }
            break;
         case SAND:
            wash(RotorWashDefinitions.Kind.SAND, at, below, state);
            if (random.nextDouble() < 0.6) {
               wash(RotorWashDefinitions.Kind.GRAINS, at, below, state);
            }
            break;
         case SNOW:
            wash(RotorWashDefinitions.Kind.SNOW, at, below, state);
            if (random.nextDouble() < 0.6) {
               wash(RotorWashDefinitions.Kind.FLAKES, at, below, state);
            }

            if (random.nextDouble() < 0.4) {
               net.minecraft.world.phys.Vec3 flake = new net.minecraft.world.phys.Vec3(x, top + 0.3, z);
               if (VehicleParticleClient.washBudget(flake, 30)) {
                  level.addParticle(ParticleTypes.SNOWFLAKE, x, top + 0.3, z, (random.nextDouble() - 0.5) * 0.1, 0.06, (random.nextDouble() - 0.5) * 0.1);
               }
            }
            break;
         case GRAVEL:
            if (random.nextDouble() < 0.6) {
               wash(RotorWashDefinitions.Kind.GRAVEL, at, below, state);
            }

            if (random.nextDouble() < 0.5) {
               wash(RotorWashDefinitions.Kind.PEBBLES, at, below, state);
            }
            break;
         case STONE:
            if (random.nextDouble() < 0.35) {
               wash(RotorWashDefinitions.Kind.STONE, at, below, state);
            }

            if (random.nextDouble() < 0.12) {
               wash(RotorWashDefinitions.Kind.PEBBLES, at, below, state);
            }
            break;
         case WATER:
            Vec3 spray = new Vec3(x, top - 0.1, z);
            wash(RotorWashDefinitions.Kind.SPRAY, spray, below, state);
            if (random.nextDouble() < 0.8) {
               wash(RotorWashDefinitions.Kind.DROPS, spray, below, state);
            }
            break;
         case LEAVES:
            leafChip(level, state, below, x, top + 0.05, z, random);
         case NONE:
      }
   }

   private static void wash(RotorWashDefinitions.Kind kind, Vec3 at, BlockPos block, BlockState state) {
      VehicleParticleClient.rotorWash(kind, at, block, state, size, push);
   }

   public static void kickUp(ClientLevel level, double x, double z, double scale) {
      kickUp(level, x, z, scale, Vec3.ZERO);
   }

   public static void kickUp(ClientLevel level, double x, double z, double scale, Vec3 push) {
      size = scale;
      RotorWashClient.push = push;

      try {
         ground(level, null, x, z, level.random);
      } finally {
         size = 1.0;
         RotorWashClient.push = Vec3.ZERO;
      }
   }

   private static void ripple(ClientLevel level, RotorWashField f, RandomSource random) {
      double r = f.radius * (0.5 + random.nextDouble() * 2.0);
      double angle = random.nextDouble() * Math.PI * 2.0;
      double x = f.footX + Math.cos(angle) * r;
      double z = f.footZ + Math.sin(angle) * r;
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      int top = level.getHeight(Types.MOTION_BLOCKING, bx, bz);
      if (level.getFluidState(POS.set(bx, top - 1, bz)).is(FluidTags.WATER)) {
         double y = top - 1 + level.getFluidState(POS).getHeight(level, POS);
         if (VehicleParticleClient.ripple(x, y, z, 0.09 + random.nextDouble() * 0.05)) {
            ripplesMade++;
         }
      }
   }

   private static void leaves(ClientLevel level, RotorWashField f, RandomSource random) {
      double r = f.radius * (0.9 + random.nextDouble() * 3.2);
      double angle = random.nextDouble() * Math.PI * 2.0;
      double x = f.footX + Math.cos(angle) * r;
      double z = f.footZ + Math.sin(angle) * r;
      double u = f.radial(r);
      if (!(u < 7.0) && !(random.nextDouble() > (u - 5.0) / 13.0)) {
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);
         int top = level.getHeight(Types.MOTION_BLOCKING, bx, bz);
         BlockPos below = POS.set(bx, top - 1, bz).immutable();
         BlockState state = level.getBlockState(below);
         if (state.is(BlockTags.LEAVES)) {
            leafChip(level, state, below, bx + random.nextDouble(), top + 0.05, bz + random.nextDouble(), random);
         }
      }
   }

   private static void leafChip(ClientLevel level, BlockState state, BlockPos block, double x, double y, double z, RandomSource random) {
      Vec3 at = new Vec3(x, y, z);
      wash(RotorWashDefinitions.Kind.LEAF, at, block, state);
      if (random.nextDouble() < 0.5) {
         wash(RotorWashDefinitions.Kind.LEAF, at, block, state);
      }

      if (random.nextDouble() < 0.2) {
         wash(RotorWashDefinitions.Kind.CUTTINGS, at, block, state);
      }
   }

   private static boolean sampleWind(double x, double y, double z, double[] out) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return false;
      } else {
         long now = level.getGameTime();
         boolean any = false;
         out[0] = out[1] = out[2] = 0.0;

         for (RotorWash.Source s : RotorWash.clientSources()) {
            RotorWashField f = s.field;
            if (s.level == level && f.active && now - s.tick <= 3L) {
               double dx = x - f.footX;
               double dz = z - f.footZ;
               double reach = f.reach;
               if (!(dx * dx + dz * dz >= reach * reach)) {
                  double above = y - f.groundY;
                  f.sample(x, Math.max(0.0, above), z, ONE);
                  if (above < 1.5 && ONE[1] < 0.0) {
                     ONE[1] = 0.0;
                  }

                  ONE[1] = ONE[1] + 0.3 * Math.hypot(ONE[0], ONE[2]);
                  if (ONE[0] != 0.0 || ONE[1] != 0.0 || ONE[2] != 0.0) {
                     out[0] += ONE[0];
                     out[1] += ONE[1];
                     out[2] += ONE[2];
                     any = true;
                  }
               }
            }
         }

         return any;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level == null) {
            VehicleParticleClient.wind = null;
            RotorWashSound.silence();
         } else {
            long now = level.getGameTime();
            boolean blowing = false;
            double best = 0.0;
            double bestWind = 0.0;
            double hard = 0.0;
            double sx = 0.0;
            double sy = 0.0;
            double sz = 0.0;
            net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();

            for (RotorWash.Source s : RotorWash.clientSources()) {
               RotorWashField f = s.field;
               if (s.level == level && f.active && now - s.tick <= 3L) {
                  blowing = true;
                  double dx = camera.x - f.footX;
                  double dz = camera.z - f.footZ;
                  double d = Math.sqrt(dx * dx + dz * dz);
                  double edge = Math.max(0.0, d - 1.3 * f.radius);
                  double fall = Math.max(0.0, 1.0 - edge / (0.8 * f.reach + 80.0));
                  double level0 = Math.min(1.0, f.intensity()) * fall * fall;
                  f.sample(camera.x, Math.max(0.0, camera.y - f.groundY), camera.z, ONE);
                  double wind = Math.sqrt(ONE[0] * ONE[0] + ONE[2] * ONE[2]) / 10.0;
                  if (Math.max(level0, wind) > Math.max(best, bestWind)) {
                     best = level0;
                     bestWind = Math.min(1.0, wind);
                     hard = Math.min(1.0, f.intensity());
                     double k = d > 1.0E-6 ? Math.min(d, 1.3 * f.radius) / d : 0.0;
                     sx = f.footX + dx * k;
                     sz = f.footZ + dz * k;
                     sy = f.groundY + 2.0;
                  }
               }
            }

            VehicleParticleClient.wind = blowing ? RotorWashClient::sampleWind : null;
            if (blowing) {
               RotorWashSound.update(Math.min(1.0, best * 0.9 + bestWind * 0.3), Math.min(1.0, bestWind * 1.2), sx, sy, sz, hard);
            } else {
               RotorWashSound.update(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
            }
         }
      }
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         VehicleParticleClient.wind = null;
         RotorWashSound.silence();
         pushTick = Long.MIN_VALUE;
      }
   }

   @SubscribeEvent
   public static void player(PlayerTickEvent event) {
      if (event.phase == Phase.START && event.player instanceof LocalPlayer p && p == Minecraft.getInstance().player) {
         if (pushTick != Long.MIN_VALUE && p.level().getGameTime() - pushTick <= 3L) {
            if (!p.getAbilities().flying && !p.isSpectator() && !p.isPassenger() && !p.isInWater() && !p.isFallFlying()) {
               if (cachedBody == null || cachedWidth != p.getBbWidth() || cachedHeight != p.getBbHeight()) {
                  cachedWidth = p.getBbWidth();
                  cachedHeight = p.getBbHeight();
                  cachedBody = WashDrag.living(cachedWidth, cachedHeight);
               }

               net.minecraft.world.phys.Vec3 v = p.getDeltaMovement();
               WashDrag.step(cachedBody, pushX, pushY, pushZ, v.x * 20.0, v.y * 20.0, v.z * 20.0, pushDensity, p.onGround(), DV);
               p.setDeltaMovement(v.x + DV[0] * 0.05, v.y + DV[1] * 0.05, v.z + DV[2] * 0.05);
            }
         }
      }
   }

   static String describe(Level level, double x, double z) {
      int top = level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(x), (int)Math.floor(z));
      return classify(level.getBlockState(new BlockPos((int)Math.floor(x), top - 1, (int)Math.floor(z)))).name();
   }

   private static enum Surface {
      NONE,
      DIRT,
      GRASS,
      SAND,
      SNOW,
      STONE,
      GRAVEL,
      WATER,
      LEAVES;
   }
}
