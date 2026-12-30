package com.flpv.inbound.target;

import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.util.Terrain;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public sealed interface Target permits Target.Ground, Target.OfEntity, Target.OfSubLevel, Target.Point, Target.Sighted {
   Codec<Target> CODEC = Target.Kind.CODEC.dispatch(Target::kind, Target.Kind::codec);

   Optional<Vec3> resolve(ServerLevel var1);

   Target offset(Vec3 var1);

   Target.Kind kind();

   default Target subject() {
      return this;
   }

   public record Ground(Vec3 pos) implements Target {
      static final MapCodec<Target.Ground> CODEC = RecordCodecBuilder.mapCodec(
         var0 -> var0.group(Vec3.CODEC.fieldOf("pos").forGetter(Target.Ground::pos)).apply(var0, Target.Ground::new)
      );

      public static Target.Ground at(ServerLevel var0, double var1, double var3) {
         return at(var0, var1, var3, Optional.empty());
      }

      public static Target.Ground at(ServerLevel var0, double var1, double var3, Optional<Integer> var5) {
         Terrain.Surface var6 = Terrain.estimate(var0, Types.MOTION_BLOCKING, Mth.floor(var1), Mth.floor(var3), Terrain.Allowed.ORDER.withMap(var5));
         return new Target.Ground(new Vec3(var1, var6.y() - 0.5, var3));
      }

      @Override
      public Optional<Vec3> resolve(ServerLevel var1) {
         return Optional.of(this.surface(var1));
      }

      public Vec3 surface(ServerLevel var1) {
         Terrain.Surface var2 = Terrain.estimate(
            var1, Types.MOTION_BLOCKING, Mth.floor(this.pos.x), Mth.floor(this.pos.z), Terrain.Allowed.CHUNK
         );
         return var2.known() ? new Vec3(this.pos.x, var2.y() - 0.5, this.pos.z) : this.pos;
      }

      @Override
      public Target offset(Vec3 var1) {
         return new Target.Ground(this.pos.add(var1.x, 0.0, var1.z));
      }

      @Override
      public Target.Kind kind() {
         return Target.Kind.GROUND;
      }
   }

   public static enum Kind implements StringRepresentable {
      POINT("point", () -> Target.Point.CODEC),
      GROUND("ground", () -> Target.Ground.CODEC),
      ENTITY("entity", () -> Target.OfEntity.CODEC),
      SUB_LEVEL("sub_level", () -> Target.OfSubLevel.CODEC),
      SIGHTED("sighted", () -> Target.Sighted.CODEC);

      static final Codec<Target.Kind> CODEC = StringRepresentable.fromEnum(Target.Kind::values);
      private final String name;
      private final Supplier<MapCodec<? extends Target>> codec;

      private Kind(String var3, Supplier<MapCodec<? extends Target>> var4) {
         this.name = var3;
         this.codec = var4;
      }

      Codec<? extends Target> codec() {
         return this.codec.get().codec();
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public record OfEntity(UUID uuid, Vec3 offset, Vec3 spread) implements Target {
      static final MapCodec<Target.OfEntity> CODEC = RecordCodecBuilder.mapCodec(
         var0 -> var0.group(
               UUIDUtil.CODEC.fieldOf("uuid").forGetter(Target.OfEntity::uuid),
               Vec3.CODEC.fieldOf("offset").forGetter(Target.OfEntity::offset),
               Vec3.CODEC.optionalFieldOf("spread", Vec3.ZERO).forGetter(Target.OfEntity::spread)
            )
            .apply(var0, Target.OfEntity::new)
      );

      public OfEntity(UUID var1, Vec3 var2) {
         this(var1, var2, Vec3.ZERO);
      }

      public static Target.OfEntity of(Entity var0, Vec3 var1) {
         return new Target.OfEntity(var0.getUUID(), var1.subtract(var0.position()));
      }

      public static Target.OfEntity center(Entity var0) {
         return new Target.OfEntity(var0.getUUID(), new Vec3(0.0, var0.getBbHeight() * 0.5, 0.0));
      }

      @Override
      public Optional<Vec3> resolve(ServerLevel var1) {
         return this.resolve(var1, var1.getEntity(this.uuid));
      }

      public Optional<Vec3> resolve(ServerLevel var1, @Nullable Entity var2) {
         if (var2 != null && var2.isAlive()) {
            Vec3 var3 = var2.position().add(this.offset);
            if (this.spread.equals(Vec3.ZERO)) {
               return Optional.of(var3);
            } else {
               double var4 = var3.x + this.spread.x;
               double var6 = var3.z + this.spread.z;
               if (!var2.onGround()) {
                  return Optional.of(new Vec3(var4, var3.y, var6));
               } else {
                  Terrain.Surface var8 = Terrain.estimate(var1, Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(var4), Mth.floor(var6), Terrain.Allowed.CHUNK);
                  return Optional.of(new Vec3(var4, var8.known() ? var8.y() - 0.5 : var3.y, var6));
               }
            }
         } else {
            return Optional.empty();
         }
      }

      @Override
      public Target offset(Vec3 var1) {
         return new Target.OfEntity(this.uuid, this.offset, this.spread.add(var1));
      }

      @Override
      public Target.Kind kind() {
         return Target.Kind.ENTITY;
      }
   }

   public record OfSubLevel(Vec3 plotPos) implements Target {
      static final MapCodec<Target.OfSubLevel> CODEC = RecordCodecBuilder.mapCodec(
         var0 -> var0.group(Vec3.CODEC.fieldOf("plot_pos").forGetter(Target.OfSubLevel::plotPos)).apply(var0, Target.OfSubLevel::new)
      );

      @Override
      public Optional<Vec3> resolve(ServerLevel var1) {
         return !SubLevels.isInPlot(var1, this.plotPos) ? Optional.empty() : Optional.of(SubLevels.toWorld(var1, this.plotPos));
      }

      @Override
      public Target offset(Vec3 var1) {
         return new Target.OfSubLevel(this.plotPos.add(var1));
      }

      @Override
      public Target.Kind kind() {
         return Target.Kind.SUB_LEVEL;
      }
   }

   public record Point(Vec3 pos, boolean explicitAltitude) implements Target {
      static final MapCodec<Target.Point> CODEC = RecordCodecBuilder.mapCodec(
         var0 -> var0.group(
               Vec3.CODEC.fieldOf("pos").forGetter(Target.Point::pos),
               Codec.BOOL.optionalFieldOf("explicit_altitude", false).forGetter(Target.Point::explicitAltitude)
            )
            .apply(var0, Target.Point::new)
      );

      public Point(Vec3 var1) {
         this(var1, false);
      }

      @Override
      public Optional<Vec3> resolve(ServerLevel var1) {
         return Optional.of(this.pos);
      }

      @Override
      public Target offset(Vec3 var1) {
         return new Target.Point(this.pos.add(var1), this.explicitAltitude);
      }

      @Override
      public Target.Kind kind() {
         return Target.Kind.POINT;
      }
   }

   public record Sighted(Target quarry, Vec3 seen) implements Target {
      static final MapCodec<Target.Sighted> CODEC = RecordCodecBuilder.mapCodec(
         var0 -> var0.group(Target.CODEC.fieldOf("quarry").forGetter(Target.Sighted::quarry), Vec3.CODEC.fieldOf("seen").forGetter(Target.Sighted::seen))
            .apply(var0, Target.Sighted::new)
      );

      @Override
      public Optional<Vec3> resolve(ServerLevel var1) {
         return Optional.of(this.seen);
      }

      @Override
      public Target offset(Vec3 var1) {
         return new Target.Sighted(this.quarry, this.seen.add(var1));
      }

      public Target.Sighted at(Vec3 var1) {
         return new Target.Sighted(this.quarry, var1);
      }

      @Override
      public Target subject() {
         return this.quarry;
      }

      @Override
      public Target.Kind kind() {
         return Target.Kind.SIGHTED;
      }
   }
}
