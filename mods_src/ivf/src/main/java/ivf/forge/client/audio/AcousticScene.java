package ivf.forge.client.audio;

import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.mixin.SoundEngineAccess;
import ivf.forge.mixin.SoundManagerAccess;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.Ah1zAudio;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.Su25Audio;
import ivf.humvee.acoustics.Hearing;
import ivf.humvee.acoustics.Propagation;
import ivf.humvee.acoustics.Space;
import ivf.physics.math.Vec3;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FogType;

public final class AcousticScene {
   private static volatile float hearingGain = 1.0F;
   private static volatile float hearingHigh = 1.0F;
   private static final Hearing HEARING = new Hearing();
   private static ClientLevel level;
   private static UUID ridden;
   private static double enclosure;
   private static double enclosureTarget;
   private static double night;
   private static double underwater;
   private static Space.Params space = Space.OPEN;
   private static AcousticScene.Tinnitus tinnitus;
   private static float appliedGain = 1.0F;
   private static float appliedHigh = 1.0F;
   private static final int RAYS = 32;
   private static final int RAYS_PER_FRAME = 3;
   private static final double PROBE_RANGE = 64.0;
   private static final Vec3[] DIRECTIONS = new Vec3[32];
   private static final double[] hit = new double[32];
   private static final boolean[] soft = new boolean[32];
   private static int next;
   private static int probes;
   private static final int PATHS_PER_FRAME = 8;
   private static final double BLOCK_REACH = 192.0;
   private static int budget;
   private static final double[] OVER;

   private AcousticScene() {
   }

   public static float gain() {
      return hearingGain;
   }

   public static float high() {
      return hearingHigh;
   }

   public static UUID ridden() {
      return ridden;
   }

   public static double enclosure() {
      return enclosure;
   }

   public static double night() {
      return night;
   }

   public static double underwater() {
      return underwater;
   }

   public static Space.Params space() {
      return space;
   }

   public static Hearing hearing() {
      return HEARING;
   }

   public static boolean own(UUID voice) {
      UUID r = ridden;
      return voice != null && r != null ? voice.equals(r) || Su25Audio.belongs(voice, r) || Ah1zAudio.belongs(voice, r) : false;
   }

   public static void expose(double severity) {
      HEARING.expose(severity * (1.0 - 0.75 * enclosure));
   }

   static void frame(double dt, Vec3 listener) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != level) {
         level = mc.level;
         HEARING.clear();
         space = Space.OPEN;
         EfxReverb.target(space);
         enclosureTarget = 0.0;
         enclosure = 0.0;
         ridden = null;
         probes = 0;

         for (int i = 0; i < 32; i++) {
            hit[i] = 64.0;
            soft[i] = false;
         }
      }

      if (level != null) {
         dt = Math.max(0.0, Math.min(0.25, dt));
         seat(mc);
         enclosure = enclosureTarget + (enclosure - enclosureTarget) * Math.exp(-dt / 0.25);
         night = level.dimensionType().hasSkyLight() ? Propagation.clamp((1.0F - level.getSkyDarken(1.0F)) / 0.75, 0.0, 1.0) : 0.0;
         boolean wet = mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.WATER;
         underwater = wet ? 1.0 : underwater * Math.exp(-dt / 0.15);
         HEARING.advance(dt);
         hearing(mc);
         probe(listener, dt);
         budget = 8;
      }
   }

   private static void seat(Minecraft mc) {
      LocalPlayer player = mc.player;
      ridden = null;
      enclosureTarget = 0.0;
      if (player != null) {
         Entity vehicle = player.getVehicle();
         if (vehicle instanceof HumveeEntity || vehicle instanceof Bmp2Entity || vehicle instanceof AircraftEntity) {
            ridden = vehicle.getUUID();
         }

         if (ridden != null && mc.getCameraEntity() == player && !mc.gameRenderer.getMainCamera().isDetached()) {
            if (vehicle instanceof Mi8Entity) {
               enclosureTarget = 0.55;
            } else if (vehicle instanceof AircraftEntity) {
               enclosureTarget = 0.75;
            } else if (vehicle instanceof Bmp2Entity b) {
               int s = b.seat(player);
               if (s >= 0 && s < b.spec().seats().size()) {
                  int hatch = b.spec().seat(s).hatch();
                  enclosureTarget = hatch >= 0 && hatch < b.spec().hatches().size() && b.crew().open(hatch) ? 0.25 : 0.85;
               }
            } else if (vehicle instanceof HumveeEntity h) {
               HumveeVariant variant = h.variant();
               int s = h.seat(player);
               if (variant.bike() || s < 0) {
                  return;
               }

               if (variant.enclosedSeat(s)) {
                  enclosureTarget = 0.8;
                  return;
               }

               if (s == variant.gunnerSeat() && !variant.seatedGunner()) {
                  enclosureTarget = 0.05;
                  return;
               }

               boolean open = false;

               for (HumveeRig.Door door : h.rig().doors()) {
                  if (h.rig().open(door.spec().mesh())) {
                     open = true;
                     break;
                  }
               }

               enclosureTarget = (variant.armored() ? 0.75 : 0.6) * (open ? 0.8 : 1.0);
            }
         }
      }
   }

   private static void hearing(Minecraft mc) {
      float g = (float)HEARING.gain();
      float h = (float)(HEARING.high() * (1.0 - 0.85 * underwater));
      hearingGain = g;
      hearingHigh = h;
      if (Math.abs(g - appliedGain) > 0.01F || Math.abs(h - appliedHigh) > 0.01F || g == 1.0F && h == 1.0F && (appliedGain != 1.0F || appliedHigh != 1.0F)) {
         appliedGain = g;
         appliedHigh = h;
         SoundEngine engine = ((SoundManagerAccess)mc.getSoundManager()).ivf$soundEngine();
         SoundEngineAccess access = (SoundEngineAccess)engine;
         if (access.ivf$loaded()) {
            access.ivf$channelAccess().executeOnChannels(channels -> channels.forEach(c -> ((AcousticChannel)c).ivf$refresh()));
         }
      }

      double ring = HEARING.ringing();
      if (ring > 0.01 && (tinnitus == null || tinnitus.isStopped() || !mc.getSoundManager().isActive(tinnitus) && tinnitus.age > 10)) {
         tinnitus = new AcousticScene.Tinnitus();
         mc.getSoundManager().play(tinnitus);
      }
   }

   private static void probe(Vec3 listener, double dt) {
      for (int n = 0; n < 3; n++) {
         int i = next;
         next = (next + 1) % 32;
         double[] found = first(listener, DIRECTIONS[i], 64.0);
         hit[i] = found[0];
         soft[i] = found[1] > 0.0;
         probes++;
      }

      if (probes >= 32) {
         int around = 0;
         int hits = 0;
         int up = 0;
         int openUp = 0;
         int softHits = 0;
         double sum = 0.0;

         for (int i = 0; i < 32; i++) {
            if (!(DIRECTIONS[i].y() < -0.05)) {
               boolean met = hit[i] < 64.0;
               around++;
               if (met) {
                  hits++;
                  sum += hit[i];
                  if (soft[i]) {
                     softHits++;
                  }
               }

               if (DIRECTIONS[i].y() > 0.3) {
                  up++;
                  if (!met) {
                     openUp++;
                  }
               }
            }
         }

         Space.Probe probe = new Space.Probe(
            around == 0 ? 0.0 : (double)hits / around,
            hits == 0 ? 64.0 : sum / hits,
            up == 0 ? 1.0 : (double)openUp / up,
            hits == 0 ? 0.0 : (double)softHits / hits,
            underwater > 0.5
         );
         Space.Params target = Space.of(probe);
         Space.Params blended = space.lerp(target, 1.0 - Math.exp(-dt / 0.6));
         if (!blended.differs(space) && probes != 32) {
            space = blended;
         } else {
            space = blended;
            EfxReverb.target(space);
         }
      }
   }

   private static double[] first(Vec3 from, Vec3 dir, double range) {
      double[] out = new double[]{range, 0.0};
      march(
         from,
         dir,
         range,
         (state, enter, inside) -> {
            if (state.isAir()) {
               return true;
            } else {
               boolean leaves = state.is(BlockTags.LEAVES);
               if (!state.canOcclude()
                  && !leaves
                  && !state.is(BlockTags.WOOL)
                  && !state.is(Blocks.SNOW_BLOCK)
                  && !state.getFluidState().is(FluidTags.WATER)) {
                  return true;
               } else {
                  out[0] = enter;
                  out[1] = !leaves && !state.is(BlockTags.WOOL) && !state.is(Blocks.SNOW_BLOCK) && !state.is(Blocks.HAY_BLOCK) ? 0.0 : 1.0;
                  return false;
               }
            }
         }
      );
      return out;
   }

   public static double shadow(Vec3 listener, Vec3 source, double distance) {
      double o = Propagation.occlusion(solid(listener, source, distance));
      if (!(o < 0.1) && !(distance > 96.0)) {
         for (double h : OVER) {
            o = Math.min(o, over(listener, source, distance, h));
            o = Math.min(o, over(source, listener, distance, h));
         }

         return o;
      } else {
         return o;
      }
   }

   private static double over(Vec3 a, Vec3 b, double distance, double h) {
      Vec3 top = b.add(new Vec3(0.0, h, 0.0));
      double along = top.subtract(a).length();
      return along < 0.5 ? 0.0 : 1.0 - (1.0 - Propagation.occlusion(solid(a, top, along) + solid(b, top, h))) * (1.0 - Propagation.bent(along + h - distance));
   }

   static double solid(Vec3 listener, Vec3 source, double distance) {
      Vec3 dir = source.subtract(listener).multiply(1.0 / distance);
      double reach = Math.min(distance, 192.0);
      double[] metres = new double[]{0.0};
      march(
         listener,
         dir,
         reach,
         (state, enter, inside) -> {
            if (state.isAir()) {
               return true;
            } else {
               double weight = state.canOcclude()
                  ? 1.0
                  : (state.is(BlockTags.LEAVES) ? 0.12 : (state.getFluidState().is(FluidTags.WATER) ? 0.4 : (state.blocksMotion() ? 0.35 : 0.04)));
               metres[0] += weight * inside;
               return metres[0] < 8.0;
            }
         }
      );
      if (distance > reach && metres[0] < 8.0) {
         int samples = 8;
         double under = 0.0;

         for (int i = 1; i <= samples; i++) {
            double t = reach + (distance - reach) * i / (samples + 1.0);
            Vec3 p = listener.add(dir.multiply(t));
            int top = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(p.x()), (int)Math.floor(p.z()));
            if (top > level.getMinBuildHeight() && top > p.y()) {
               under += Math.min(6.0, top - p.y());
            }
         }

         metres[0] += under;
      }

      return metres[0];
   }

   private static double[] groundOf(Vec3 listener, Vec3 source, double distance) {
      if (distance < 20.0) {
         return new double[]{1.0, 1.0};
      } else {
         Vec3 mid = listener.lerp(source, 0.5);
         double under = surface(listener);
         double there = surface(source);
         if (Double.isNaN(under)) {
            under = listener.y() - 1.62;
         }

         double hs = source.y() - (Double.isNaN(there) ? under : there);
         double hl = listener.y() - under;
         Propagation.Ground ground = groundAt(mid);
         return new double[]{Propagation.groundGain(hs, hl, distance, ground), Propagation.groundHigh(hs, hl, distance, ground)};
      }
   }

   private static double surface(Vec3 p) {
      int x = (int)Math.floor(p.x());
      int z = (int)Math.floor(p.z());
      if (!level.hasChunk(x >> 4, z >> 4)) {
         return Double.NaN;
      } else {
         int top = level.getHeight(Types.MOTION_BLOCKING, x, z);
         return top <= level.getMinBuildHeight() ? Double.NaN : top;
      }
   }

   private static Propagation.Ground groundAt(Vec3 p) {
      int x = (int)Math.floor(p.x());
      int z = (int)Math.floor(p.z());
      int top = level.getHeight(Types.MOTION_BLOCKING, x, z);
      if (top <= level.getMinBuildHeight()) {
         return Propagation.Ground.SOFT;
      } else {
         BlockState state = level.getBlockState(new BlockPos(x, top - 1, z));
         if (state.getFluidState().is(FluidTags.WATER)
            || state.is(BlockTags.ICE)
            || state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.STONE_BRICKS)
            || state.is(BlockTags.PLANKS)
            || state.is(Blocks.SMOOTH_STONE)
            || state.is(Blocks.COBBLESTONE)
            || state.is(Blocks.GRAY_CONCRETE)
            || state.is(Blocks.LIGHT_GRAY_CONCRETE)
            || state.is(Blocks.BLACK_CONCRETE)) {
            return Propagation.Ground.HARD;
         } else if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW)) {
            return Propagation.Ground.SNOW;
         } else {
            return !state.is(BlockTags.SAND) && !state.is(Blocks.GRAVEL) ? Propagation.Ground.SOFT : Propagation.Ground.MIXED;
         }
      }
   }

   static void march(Vec3 from, Vec3 dir, double range, AcousticScene.Visitor visitor) {
      MutableBlockPos pos = new MutableBlockPos();
      int x = (int)Math.floor(from.x());
      int y = (int)Math.floor(from.y());
      int z = (int)Math.floor(from.z());
      int sx = dir.x() > 0.0 ? 1 : -1;
      int sy = dir.y() > 0.0 ? 1 : -1;
      int sz = dir.z() > 0.0 ? 1 : -1;
      double dx = Math.abs(dir.x()) < 1.0E-9 ? Double.MAX_VALUE : 1.0 / Math.abs(dir.x());
      double dy = Math.abs(dir.y()) < 1.0E-9 ? Double.MAX_VALUE : 1.0 / Math.abs(dir.y());
      double dz = Math.abs(dir.z()) < 1.0E-9 ? Double.MAX_VALUE : 1.0 / Math.abs(dir.z());
      double tx = dx == Double.MAX_VALUE ? Double.MAX_VALUE : (sx > 0 ? x + 1 - from.x() : from.x() - x) * dx;
      double ty = dy == Double.MAX_VALUE ? Double.MAX_VALUE : (sy > 0 ? y + 1 - from.y() : from.y() - y) * dy;
      double tz = dz == Double.MAX_VALUE ? Double.MAX_VALUE : (sz > 0 ? z + 1 - from.z() : from.z() - z) * dz;
      double t = 0.0;
      int min = level.getMinBuildHeight();
      int max = level.getMaxBuildHeight();

      for (int steps = 0; steps < 600 && t < range; steps++) {
         double exit = Math.min(range, Math.min(tx, Math.min(ty, tz)));
         if (y >= min && y < max) {
            pos.set(x, y, z);
            if (!visitor.visit(level.getBlockState(pos), t, exit - t)) {
               return;
            }
         } else if (y >= max && sy > 0 || y < min && sy < 0) {
            return;
         }

         t = exit;
         if (tx <= ty && tx <= tz) {
            x += sx;
            tx += dx;
         } else if (ty <= tz) {
            y += sy;
            ty += dy;
         } else {
            z += sz;
            tz += dz;
         }
      }
   }

   public static String report() {
      Space.Params s = space;
      return String.format(
         Locale.ROOT,
         "enclosure=%.2f night=%.2f water=%.2f hearing=%.2f/%.2f ring=%.2f reverb[%s decay=%.2f refl=%.2f late=%.2f echo=%.2f wet=%.2f updates=%d]",
         enclosure,
         night,
         underwater,
         HEARING.gain(),
         HEARING.high(),
         HEARING.ringing(),
         EfxReverb.state(),
         s.decayTime(),
         s.reflectionsGain(),
         s.lateGain(),
         s.echoDepth(),
         s.wet(),
         EfxReverb.updates()
      );
   }

   static {
      double golden = Math.PI * (3.0 - Math.sqrt(5.0));

      for (int i = 0; i < 32; i++) {
         double y = 1.0 - 2.0 * (i + 0.5) / 32.0;
         double r = Math.sqrt(1.0 - y * y);
         double a = golden * i;
         DIRECTIONS[i] = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
         hit[i] = 64.0;
      }

      budget = 8;
      OVER = new double[]{1.5, 3.0, 5.0};
   }

   public static final class Path {
      double occlusion;
      double target;
      double ground = 1.0;
      double groundHigh = 1.0;
      double due;
      double last;
      boolean known;

      public double occlusion() {
         return this.occlusion;
      }

      public double ground() {
         return this.ground;
      }

      public double groundHigh() {
         return this.groundHigh;
      }

      public void update(Vec3 listener, Vec3 source, double distance, double now) {
         double dt = Math.max(0.0, Math.min(0.5, now - this.last));
         this.last = now;
         if (AcousticScene.level != null) {
            if ((!this.known || now >= this.due) && (AcousticScene.budget > 0 || !this.known)) {
               AcousticScene.budget--;
               this.target = distance < 3.0 ? 0.0 : AcousticScene.shadow(listener, source, distance);
               double[] g = AcousticScene.groundOf(listener, source, distance);
               this.ground = g[0];
               this.groundHigh = g[1];
               this.due = now + (distance < 80.0 ? 0.15 : 0.4) + 0.1 * Math.random();
               if (!this.known) {
                  this.occlusion = this.target;
               }

               this.known = true;
            }

            this.occlusion = this.target + (this.occlusion - this.target) * Math.exp(-dt / 0.25);
         }
      }
   }

   static final class Tinnitus extends AbstractTickableSoundInstance implements AcousticSource {
      int age;

      Tinnitus() {
         super(SoundEvent.createVariableRangeEvent(new ResourceLocation("ivf", "acoustics.tinnitus")), SoundSource.MASTER, RandomSource.create());
         this.looping = true;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.x = this.y = this.z = 0.0;
         this.volume = 0.0F;
         this.pitch = 1.0F;
      }

      public void tick() {
         this.age++;
         double ring = AcousticScene.HEARING.ringing();
         if (Minecraft.getInstance().level == AcousticScene.level && !(ring < 0.005)) {
            this.volume = (float)(0.32 * ring * ring);
            this.pitch = (float)(1.0 + 0.04 * ring);
         } else {
            this.stop();
         }
      }

      @Override
      public float highFrequencyGain() {
         return 1.0F;
      }

      @Override
      public boolean deafened() {
         return false;
      }

      public boolean canStartSilent() {
         return true;
      }
   }

   @FunctionalInterface
   interface Visitor {
      boolean visit(BlockState var1, double var2, double var4);
   }
}
