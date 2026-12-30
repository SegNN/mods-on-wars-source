package ivf.forge.launcher;

import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.MountedWeapons;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.registries.ForgeRegistries;

public final class LockTargets {
   public static final TagKey<EntityType<?>> AIR_TAG = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("ivf", "air_targets"));
   public static Supplier<List<? extends Entity>> distant = List::of;

   private LockTargets() {
   }

   public static boolean fits(LauncherSpec spec, Entity e) {
      if (e == null || !e.isAlive() || e.isRemoved()) {
         return false;
      } else if (e instanceof DistantTarget d) {
         return spec.guidance == (d.aircraft() ? LauncherSpec.Guidance.AIR : LauncherSpec.Guidance.TOP_ATTACK);
      } else {
         return switch (spec.guidance) {
            case AIR -> air(e);
            case TOP_ATTACK -> MountedWeapons.groundVehicle(e);
            default -> false;
         };
      }
   }

   public static boolean air(Entity e) {
      if (e instanceof Player) {
         return false;
      } else if (e.getType().is(AIR_TAG)) {
         return true;
      } else {
         ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
         if (id != null && "fullfud".equals(id.getNamespace())) {
            String p = id.getPath();
            return !p.contains("launcher")
               && (p.contains("drone") || p.contains("fpv") || p.contains("shahed") || p.contains("geran") || p.contains("flamingo"));
         } else {
            String cls = e.getClass().getName().toLowerCase(Locale.ROOT);
            return cls.startsWith("ivf.") && (cls.contains("aircraft") || cls.contains("su25") || cls.contains("helicopter"));
         }
      }
   }

   public static boolean inSeeker(LauncherSpec spec, Entity shooter, Entity target) {
      if (!fits(spec, target)) {
         return false;
      } else {
         Vec3 eye = shooter.getEyePosition();
         Vec3 centre = target.getBoundingBox().getCenter();
         Vec3 to = centre.subtract(eye);
         double distance = to.length();
         if (!(distance < 4.0) && !(distance > spec.lockRange())) {
            double cos = to.normalize().dot(shooter.getViewVector(1.0F));
            return cos < Math.cos(Math.toRadians(spec.seekerDegrees())) ? false : clear(shooter.level(), eye, target, shooter);
         } else {
            return false;
         }
      }
   }

   public static boolean held(LauncherSpec spec, Entity shooter, Entity target) {
      if (!fits(spec, target)) {
         return false;
      } else {
         Vec3 eye = shooter.getEyePosition();
         Vec3 look = shooter.getViewVector(1.0F);
         Vec3 centre = target.getBoundingBox().getCenter();
         double distance = centre.distanceTo(eye);
         if (!(distance < 3.0) && !(distance > spec.lockRange() * 1.1)) {
            Vec3 back = new Vec3(target.getX() - target.xo, target.getY() - target.yo, target.getZ() - target.zo);
            double least = Math.cos(Math.toRadians(spec.seekerDegrees() + 2.0));
            boolean inField = false;

            for (int t = 0; t <= 20 && !inField; t += 2) {
               inField = centre.subtract(back.scale(t)).subtract(eye).normalize().dot(look) >= least;
            }

            return !inField
               ? false
               : clear(shooter.level(), eye, target, shooter)
                  || clear(new LockTargets.Sight(shooter.level()), eye, centre.subtract(back.scale(8.0)), shooter);
         } else {
            return false;
         }
      }
   }

   public static Entity find(LauncherSpec spec, Entity shooter) {
      Level level = shooter.level();
      Vec3 eye = shooter.getEyePosition();
      Vec3 look = shooter.getViewVector(1.0F);
      double range = spec.lockRange();
      AABB box = new AABB(eye, eye.add(look.scale(range))).inflate(range * Math.tan(Math.toRadians(spec.seekerDegrees())) + 4.0);
      Entity best = null;
      double bestCos = Math.cos(Math.toRadians(spec.seekerDegrees()));
      ArrayList<Entity> seen = new ArrayList<>(level.getEntities(shooter, box, x -> fits(spec, x)));
      if (level.isClientSide) {
         for (Entity e : distant.get()) {
            if (fits(spec, e)) {
               seen.add(e);
            }
         }
      }

      for (Entity ex : seen) {
         Vec3 to = ex.getBoundingBox().getCenter().subtract(eye);
         double d = to.length();
         if (!(d < 4.0) && !(d > range)) {
            double cos = to.normalize().dot(look);
            if (!(cos <= bestCos) && clear(level, eye, ex, shooter)) {
               bestCos = cos;
               best = ex;
            }
         }
      }

      return best;
   }

   public static String missing(LauncherSpec spec, Entity shooter) {
      Vec3 eye = shooter.getEyePosition();
      Vec3 look = shooter.getViewVector(1.0F);
      double range = spec.lockRange();
      double far = range * 2.0;
      double best = Math.cos(Math.toRadians(spec.seekerDegrees()));
      String why = "";
      AABB box = new AABB(eye, eye.add(look.scale(far))).inflate(far * Math.tan(Math.toRadians(spec.seekerDegrees())) + 4.0);
      ArrayList<Entity> seen = new ArrayList<>(shooter.level().getEntities(shooter, box, x -> x.isAlive() && (MountedWeapons.groundVehicle(x) || air(x))));
      if (shooter.level().isClientSide) {
         for (Entity e : distant.get()) {
            if (e.isAlive()) {
               seen.add(e);
            }
         }
      }

      for (Entity ex : seen) {
         Vec3 to = ex.getBoundingBox().getCenter().subtract(eye);
         double d = to.length();
         double cos = to.normalize().dot(look);
         if (!(cos <= best)) {
            best = cos;
            why = IvfFleetApi.isWreck(ex)
               ? "УЖЕ УНИЧТОЖЕНА"
               : (
                  !fits(spec, ex)
                     ? (spec.guidance == LauncherSpec.Guidance.AIR ? "ТОЛЬКО ПО ВОЗДУШНЫМ ЦЕЛЯМ" : "ТОЛЬКО ПО НАЗЕМНОЙ ТЕХНИКЕ")
                     : (d < 4.0 ? "СЛИШКОМ БЛИЗКО" : (d > range ? "ДАЛЕКО: " + Math.round(d) + " М ИЗ " + Math.round(range) : "ЦЕЛЬ ЗАКРЫТА ПРЕПЯТСТВИЕМ"))
               );
         }
      }

      return why;
   }

   private static boolean clear(Level level, Vec3 eye, Entity target, Entity shooter) {
      AABB b = target.getBoundingBox();
      Vec3 c = b.getCenter();
      LockTargets.Sight sight = new LockTargets.Sight(level);
      return clear(sight, eye, c, shooter) || clear(sight, eye, new Vec3(c.x, b.maxY - 0.25, c.z), shooter);
   }

   private static boolean clear(LockTargets.Sight sight, Vec3 from, Vec3 to, Entity shooter) {
      return sight.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, shooter)).getType() == Type.MISS;
   }

   private static final class Sight implements BlockGetter {
      private final Level level;
      private LevelChunk chunk;
      private int x = Integer.MIN_VALUE;
      private int z;

      Sight(Level level) {
         this.level = level;
      }

      private LevelChunk chunk(BlockPos p) {
         int cx = p.getX() >> 4;
         int cz = p.getZ() >> 4;
         if (cx != this.x || cz != this.z) {
            this.x = cx;
            this.z = cz;
            this.chunk = this.level.getChunkSource().getChunkNow(cx, cz);
         }

         return this.chunk;
      }

      public BlockEntity getBlockEntity(BlockPos p) {
         LevelChunk c = this.chunk(p);
         return c == null ? null : c.getBlockEntity(p);
      }

      public BlockState getBlockState(BlockPos p) {
         LevelChunk c = this.level.isOutsideBuildHeight(p) ? null : this.chunk(p);
         return c == null ? Blocks.AIR.defaultBlockState() : c.getBlockState(p);
      }

      public FluidState getFluidState(BlockPos p) {
         return this.getBlockState(p).getFluidState();
      }

      public int getHeight() {
         return this.level.getHeight();
      }

      public int getMinBuildHeight() {
         return this.level.getMinBuildHeight();
      }
   }
}
