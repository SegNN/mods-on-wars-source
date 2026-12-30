package com.flpv.inbound.net;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.CustomPacketPayload;
import com.flpv.inbound.compat.mc120.NeoForgeStreamCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.flash.FlashMarks;
import com.flpv.inbound.nuclear.model.GroundShock;
import com.flpv.inbound.nuclear.model.Yield;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Sightings;
import com.flpv.inbound.util.StreamCodecs;
import com.flpv.inbound.warhead.GroundMaterial;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class S2C {
   private S2C() {
   }

   public record Blast(
      int kind,
      Vec3 pos,
      int material,
      float surfaceY,
      long seed,
      Optional<UUID> projectile,
      int weapon,
      Vec3 axis,
      boolean fuelApart,
      Optional<S2C.Blast.Support> support,
      int chargeOverrideKg
   ) implements CustomPacketPayload {
      public static final int DRONE = 0;
      public static final int MISSILE = 1;
      public static final int BUNKER = 2;
      public static final int ROCKET = 3;
      public static final int DUST_ONLY = 4;
      public static final int NO_WEAPON = -1;
      public static final CustomPacketPayload.Type<S2C.Blast> TYPE = new CustomPacketPayload.Type<>(Inbound.id("blast"));
      private static final StreamCodec<ByteBuf, Optional<UUID>> PROJECTILE = ByteBufCodecs.optional(StreamCodecs.UUID);
      private static final StreamCodec<ByteBuf, Integer> WEAPON = StreamCodecs.trailing(ByteBufCodecs.VAR_INT, -1);
      public static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
      private static final StreamCodec<ByteBuf, Vec3> AXIS = StreamCodecs.trailing(StreamCodecs.VEC3, DOWN);
      private static final StreamCodec<ByteBuf, Boolean> FUEL_APART = StreamCodecs.trailing(ByteBufCodecs.BOOL, false);
      private static final StreamCodec<ByteBuf, Optional<S2C.Blast.Support>> SUPPORT = StreamCodecs.trailing(
         ByteBufCodecs.optional(S2C.Blast.Support.CODEC), Optional.empty()
      );
      private static final StreamCodec<ByteBuf, Integer> CHARGE = StreamCodecs.trailing(ByteBufCodecs.VAR_INT, 0);
      public static final StreamCodec<ByteBuf, S2C.Blast> CODEC = StreamCodec.of(
         (var0, var1) -> {
            ByteBufCodecs.VAR_INT.encode(var0, var1.kind);
            StreamCodecs.VEC3.encode(var0, var1.pos);
            ByteBufCodecs.VAR_INT.encode(var0, var1.material);
            ByteBufCodecs.FLOAT.encode(var0, var1.surfaceY);
            ByteBufCodecs.VAR_LONG.encode(var0, var1.seed);
            PROJECTILE.encode(var0, var1.projectile);
            WEAPON.encode(var0, var1.weapon);
            AXIS.encode(var0, var1.axis);
            FUEL_APART.encode(var0, var1.fuelApart);
            SUPPORT.encode(var0, var1.support);
            CHARGE.encode(var0, var1.chargeOverrideKg);
         },
         var0 -> new S2C.Blast(
            ByteBufCodecs.VAR_INT.decode(var0),
            StreamCodecs.VEC3.decode(var0),
            ByteBufCodecs.VAR_INT.decode(var0),
            ByteBufCodecs.FLOAT.decode(var0),
            ByteBufCodecs.VAR_LONG.decode(var0),
            PROJECTILE.decode(var0),
            WEAPON.decode(var0),
            AXIS.decode(var0),
            FUEL_APART.decode(var0),
            SUPPORT.decode(var0),
            CHARGE.decode(var0)
         )
      );

      public Blast(
         int var1, Vec3 var2, int var3, float var4, long var5, Optional<UUID> var7, int var8, Vec3 var9, boolean var10, Optional<S2C.Blast.Support> var11
      ) {
         this(var1, var2, var3, var4, var5, var7, var8, var9, var10, var11, 0);
      }

      public Blast(int var1, Vec3 var2, int var3, float var4, long var5, Optional<UUID> var7, int var8) {
         this(var1, var2, var3, var4, var5, var7, var8, DOWN);
      }

      public Blast(int var1, Vec3 var2, int var3, float var4, long var5, Optional<UUID> var7, int var8, Vec3 var9) {
         this(var1, var2, var3, var4, var5, var7, var8, var9, false);
      }

      public Blast(int var1, Vec3 var2, int var3, float var4, long var5, Optional<UUID> var7, int var8, Vec3 var9, boolean var10) {
         this(var1, var2, var3, var4, var5, var7, var8, var9, var10, Optional.empty());
      }

      public WeaponType weaponType() {
         WeaponType[] var1 = WeaponType.values();
         if (this.weapon >= 0 && this.weapon < var1.length) {
            return var1[this.weapon];
         } else {
            return switch (this.kind) {
               case 1 -> WeaponType.MISSILE;
               case 2 -> WeaponType.BUNKER;
               case 3 -> WeaponType.ROCKET;
               default -> WeaponType.DRONE;
            };
         }
      }

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }

      public record Support(boolean loose, float slab, float breach, Vec3 normal, float lift) {
         private static final StreamCodec<ByteBuf, Vec3> NORMAL = StreamCodec.composite(
            ByteBufCodecs.FLOAT,
            var0 -> (float)var0.x,
            ByteBufCodecs.FLOAT,
            var0 -> (float)var0.y,
            ByteBufCodecs.FLOAT,
            var0 -> (float)var0.z,
            Vec3::new
         );
         public static final StreamCodec<ByteBuf, S2C.Blast.Support> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            S2C.Blast.Support::loose,
            ByteBufCodecs.FLOAT,
            S2C.Blast.Support::slab,
            ByteBufCodecs.FLOAT,
            S2C.Blast.Support::breach,
            NORMAL,
            S2C.Blast.Support::normal,
            ByteBufCodecs.FLOAT,
            S2C.Blast.Support::lift,
            S2C.Blast.Support::new
         );

         public Support(boolean var1, float var2, float var3) {
            this(var1, var2, var3, S2C.Blast.DOWN, 0.0F);
         }
      }
   }

   public record Blip(float dx, float dz, float yaw, int weapon, int flags) {
      public static final int HOSTILE = 1;
      public static final int ENGAGEABLE = 2;
      public static final int ENGAGED = 4;
      public static final StreamCodec<ByteBuf, S2C.Blip> CODEC = StreamCodec.composite(
         ByteBufCodecs.FLOAT,
         S2C.Blip::dx,
         ByteBufCodecs.FLOAT,
         S2C.Blip::dz,
         ByteBufCodecs.FLOAT,
         S2C.Blip::yaw,
         ByteBufCodecs.VAR_INT,
         S2C.Blip::weapon,
         ByteBufCodecs.VAR_INT,
         S2C.Blip::flags,
         S2C.Blip::new
      );

      public boolean is(int var1) {
         return (this.flags & var1) != 0;
      }
   }

   public record BunkerImpact(Vec3 pos, int material, float speed) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.BunkerImpact> TYPE = new CustomPacketPayload.Type<>(Inbound.id("bunker_impact"));
      public static final float OLD_SPEED = 250.0F;
      public static final StreamCodec<ByteBuf, S2C.BunkerImpact> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3,
         S2C.BunkerImpact::pos,
         ByteBufCodecs.VAR_INT,
         S2C.BunkerImpact::material,
         StreamCodecs.trailing(ByteBufCodecs.FLOAT, 250.0F),
         S2C.BunkerImpact::speed,
         S2C.BunkerImpact::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Cleared(Optional<UUID> owner, boolean nuclear, List<UUID> projectiles) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.Cleared> TYPE = new CustomPacketPayload.Type<>(Inbound.id("cleared"));
      public static final StreamCodec<ByteBuf, S2C.Cleared> CODEC = StreamCodec.composite(
         StreamCodecs.UUID.apply(ByteBufCodecs::optional),
         S2C.Cleared::owner,
         ByteBufCodecs.BOOL,
         S2C.Cleared::nuclear,
         StreamCodecs.UUID.apply(ByteBufCodecs.list()),
         S2C.Cleared::projectiles,
         S2C.Cleared::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Collapse(Vec3 pos, int material, float volume) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.Collapse> TYPE = new CustomPacketPayload.Type<>(Inbound.id("collapse"));
      public static final float OLD_VOLUME = 160.0F;
      public static final StreamCodec<ByteBuf, S2C.Collapse> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3,
         S2C.Collapse::pos,
         ByteBufCodecs.VAR_INT,
         S2C.Collapse::material,
         StreamCodecs.trailing(ByteBufCodecs.FLOAT, 160.0F),
         S2C.Collapse::volume,
         S2C.Collapse::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record FarFlight(
      UUID id,
      int weapon,
      boolean bomber,
      boolean drilling,
      boolean audible,
      Vec3 pos,
      Vec3 velocity,
      float yaw,
      float pitch,
      float roll,
      int phase,
      int phaseAge,
      Vec3 aim,
      float ground,
      boolean ended
   ) {
      public static final int INTERCEPTOR = -1;
      private static final int BOMBER = 1;
      private static final int DRILLING = 2;
      private static final int AUDIBLE = 4;
      private static final int GROUND = 8;
      private static final int ENDED = 16;
      public static final StreamCodec<ByteBuf, S2C.FarFlight> CODEC = new StreamCodec<ByteBuf, S2C.FarFlight>() {
         public S2C.FarFlight decode(ByteBuf var1) {
            UUID var2 = StreamCodecs.UUID.decode(var1);
            int var3 = ByteBufCodecs.VAR_INT.decode(var1);
            byte var4 = var1.readByte();
            Vec3 var5 = StreamCodecs.VEC3.decode(var1);
            Vec3 var6 = new Vec3(var1.readFloat(), var1.readFloat(), var1.readFloat());
            float var7 = var1.readFloat();
            float var8 = var1.readFloat();
            float var9 = var1.readFloat();
            int var10 = ByteBufCodecs.VAR_INT.decode(var1);
            int var11 = ByteBufCodecs.VAR_INT.decode(var1);
            Vec3 var12 = StreamCodecs.VEC3.decode(var1);
            float var13 = (var4 & 8) != 0 ? var1.readFloat() : Float.NaN;
            return new S2C.FarFlight(
               var2, var3, (var4 & 1) != 0, (var4 & 2) != 0, (var4 & 4) != 0, var5, var6, var7, var8, var9, var10, var11, var12, var13, (var4 & 16) != 0
            );
         }

         public void encode(ByteBuf var1, S2C.FarFlight var2) {
            StreamCodecs.UUID.encode(var1, var2.id);
            ByteBufCodecs.VAR_INT.encode(var1, var2.weapon);
            boolean var3 = Float.isFinite(var2.ground);
            var1.writeByte((var2.bomber ? 1 : 0) | (var2.drilling ? 2 : 0) | (var2.audible ? 4 : 0) | (var3 ? 8 : 0) | (var2.ended ? 16 : 0));
            StreamCodecs.VEC3.encode(var1, var2.pos);
            var1.writeFloat((float)var2.velocity.x);
            var1.writeFloat((float)var2.velocity.y);
            var1.writeFloat((float)var2.velocity.z);
            var1.writeFloat(var2.yaw);
            var1.writeFloat(var2.pitch);
            var1.writeFloat(var2.roll);
            ByteBufCodecs.VAR_INT.encode(var1, var2.phase);
            ByteBufCodecs.VAR_INT.encode(var1, var2.phaseAge);
            StreamCodecs.VEC3.encode(var1, var2.aim);
            if (var3) {
               var1.writeFloat(var2.ground);
            }
         }
      };

      public FarFlight(
         UUID var1,
         int var2,
         boolean var3,
         boolean var4,
         boolean var5,
         Vec3 var6,
         Vec3 var7,
         float var8,
         float var9,
         float var10,
         int var11,
         int var12,
         Vec3 var13,
         float var14
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, false);
      }

      public FarFlight(
         UUID var1,
         int var2,
         boolean var3,
         boolean var4,
         boolean var5,
         Vec3 var6,
         Vec3 var7,
         float var8,
         float var9,
         float var10,
         int var11,
         int var12,
         Vec3 var13
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, Float.NaN);
      }

      public boolean interceptor() {
         return this.weapon == -1;
      }

      public int period() {
         return this.audible ? 2 : 4;
      }
   }

   public record FarFlights(List<S2C.FarFlight> flights) implements CustomPacketPayload {
      public static final int PERIOD = 2;
      public static final int FAR_PERIOD = 4;
      public static final CustomPacketPayload.Type<S2C.FarFlights> TYPE = new CustomPacketPayload.Type<>(Inbound.id("far_flights"));
      public static final StreamCodec<ByteBuf, S2C.FarFlights> CODEC = S2C.FarFlight.CODEC
         .apply(ByteBufCodecs.list())
         .map(S2C.FarFlights::new, S2C.FarFlights::flights);

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Flight(UUID id, int weapon, int phase, int eta, Vec3 pos, Vec3 target, boolean nuclear, int targetKind, String targetName, boolean targetLost) {
      public static final int TARGET_POINT = 0;
      public static final int TARGET_NAMED = 1;
      public static final int TARGET_TYPE = 2;
      public static final int TARGET_AIRCRAFT = 3;
      public static final int MAX_NAME = 64;
      private static final StreamCodec<ByteBuf, String> NAME = ByteBufCodecs.stringUtf8(64);
      public static final StreamCodec<ByteBuf, S2C.Flight> CODEC = new StreamCodec<ByteBuf, S2C.Flight>() {
         public S2C.Flight decode(ByteBuf var1) {
            return new S2C.Flight(
               StreamCodecs.UUID.decode(var1),
               ByteBufCodecs.VAR_INT.decode(var1),
               ByteBufCodecs.VAR_INT.decode(var1),
               ByteBufCodecs.VAR_INT.decode(var1),
               StreamCodecs.VEC3.decode(var1),
               StreamCodecs.VEC3.decode(var1),
               var1.readBoolean(),
               ByteBufCodecs.VAR_INT.decode(var1),
               S2C.Flight.NAME.decode(var1),
               var1.readBoolean()
            );
         }

         public void encode(ByteBuf var1, S2C.Flight var2) {
            StreamCodecs.UUID.encode(var1, var2.id);
            ByteBufCodecs.VAR_INT.encode(var1, var2.weapon);
            ByteBufCodecs.VAR_INT.encode(var1, var2.phase);
            ByteBufCodecs.VAR_INT.encode(var1, var2.eta);
            StreamCodecs.VEC3.encode(var1, var2.pos);
            StreamCodecs.VEC3.encode(var1, var2.target);
            var1.writeBoolean(var2.nuclear);
            ByteBufCodecs.VAR_INT.encode(var1, var2.targetKind);
            S2C.Flight.NAME.encode(var1, var2.targetName);
            var1.writeBoolean(var2.targetLost);
         }
      };
   }

   public record Flights(List<S2C.Flight> flights, List<Integer> targets) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.Flights> TYPE = new CustomPacketPayload.Type<>(Inbound.id("flights"));
      public static final int NO_ENTITY = -1;
      public static final StreamCodec<ByteBuf, S2C.Flights> CODEC = StreamCodec.composite(
         S2C.Flight.CODEC.apply(ByteBufCodecs.list()),
         S2C.Flights::flights,
         StreamCodecs.trailing(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), List.of()),
         S2C.Flights::targets,
         S2C.Flights::new
      );

      public Flights(List<S2C.Flight> var1) {
         this(var1, List.of());
      }

      public int target(int var1) {
         return var1 < this.targets.size() ? this.targets.get(var1) : -1;
      }

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record FuelFire(int id, List<BlockPos> cells, long smothered, int weapon, long blastTick) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.FuelFire> TYPE = new CustomPacketPayload.Type<>(Inbound.id("fuel_fire"));
      public static final int MAX_CELLS = 64;
      public static final StreamCodec<ByteBuf, S2C.FuelFire> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         S2C.FuelFire::id,
         StreamCodecs.BLOCK_POS.apply(ByteBufCodecs.list(64)),
         S2C.FuelFire::cells,
         ByteBufCodecs.VAR_LONG,
         S2C.FuelFire::smothered,
         ByteBufCodecs.VAR_INT,
         S2C.FuelFire::weapon,
         ByteBufCodecs.VAR_LONG,
         S2C.FuelFire::blastTick,
         S2C.FuelFire::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record GridDistrict(Vec3 pos, boolean on) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.GridDistrict> TYPE = new CustomPacketPayload.Type<>(Inbound.id("grid_district"));
      public static final StreamCodec<ByteBuf, S2C.GridDistrict> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3, S2C.GridDistrict::pos, ByteBufCodecs.BOOL, S2C.GridDistrict::on, S2C.GridDistrict::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record GridFailure(Vec3 pos, long seed) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.GridFailure> TYPE = new CustomPacketPayload.Type<>(Inbound.id("grid_failure"));
      public static final StreamCodec<ByteBuf, S2C.GridFailure> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3, S2C.GridFailure::pos, ByteBufCodecs.VAR_LONG, S2C.GridFailure::seed, S2C.GridFailure::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Intercept(Vec3 pos, boolean kill, Optional<UUID> target, long seed) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.Intercept> TYPE = new CustomPacketPayload.Type<>(Inbound.id("intercept"));
      public static final StreamCodec<ByteBuf, S2C.Intercept> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3,
         S2C.Intercept::pos,
         ByteBufCodecs.BOOL,
         S2C.Intercept::kill,
         ByteBufCodecs.optional(StreamCodecs.UUID),
         S2C.Intercept::target,
         ByteBufCodecs.VAR_LONG,
         S2C.Intercept::seed,
         S2C.Intercept::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record LodBatchFinished(int id, int chunks) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.LodBatchFinished> TYPE = new CustomPacketPayload.Type<>(Inbound.id("lod_batch_finished"));
      public static final StreamCodec<ByteBuf, S2C.LodBatchFinished> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, S2C.LodBatchFinished::id, ByteBufCodecs.VAR_INT, S2C.LodBatchFinished::chunks, S2C.LodBatchFinished::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record LodBatchStart(int id) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.LodBatchStart> TYPE = new CustomPacketPayload.Type<>(Inbound.id("lod_batch_start"));
      public static final StreamCodec<ByteBuf, S2C.LodBatchStart> CODEC = ByteBufCodecs.VAR_INT.map(S2C.LodBatchStart::new, S2C.LodBatchStart::id);

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record MapPlayer(UUID id, String name, double x, double z, Sightings.Kind kind, boolean friendly, int age) {
      public static final int MAX_NAME = 64;
      private static final StreamCodec<ByteBuf, Sightings.Kind> KIND = ByteBufCodecs.idMapper(
         var0 -> Sightings.Kind.values()[Math.floorMod(var0, Sightings.Kind.values().length)], Enum::ordinal
      );
      public static final StreamCodec<ByteBuf, S2C.MapPlayer> CODEC = NeoForgeStreamCodecs.composite(
         StreamCodecs.UUID,
         S2C.MapPlayer::id,
         ByteBufCodecs.stringUtf8(64),
         S2C.MapPlayer::name,
         ByteBufCodecs.DOUBLE,
         S2C.MapPlayer::x,
         ByteBufCodecs.DOUBLE,
         S2C.MapPlayer::z,
         KIND,
         S2C.MapPlayer::kind,
         ByteBufCodecs.BOOL,
         S2C.MapPlayer::friendly,
         ByteBufCodecs.VAR_INT,
         S2C.MapPlayer::age,
         S2C.MapPlayer::new
      );
   }

   public record MapPlayers(List<S2C.MapPlayer> players, boolean shown) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.MapPlayers> TYPE = new CustomPacketPayload.Type<>(Inbound.id("map_players"));
      public static final StreamCodec<ByteBuf, S2C.MapPlayers> CODEC = StreamCodec.composite(
         S2C.MapPlayer.CODEC.apply(ByteBufCodecs.list()), S2C.MapPlayers::players, ByteBufCodecs.BOOL, S2C.MapPlayers::shown, S2C.MapPlayers::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record NukeDebris(int detonation, List<S2C.NukeDebris.Piece> pieces, int removed) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.NukeDebris> TYPE = new CustomPacketPayload.Type<>(Inbound.id("nuke_debris"));
      public static final int OLD_REMOVED = 0;
      public static final StreamCodec<ByteBuf, S2C.NukeDebris> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         S2C.NukeDebris::detonation,
         S2C.NukeDebris.Piece.CODEC.apply(ByteBufCodecs.list(64)),
         S2C.NukeDebris::pieces,
         StreamCodecs.trailing(ByteBufCodecs.VAR_INT, 0),
         S2C.NukeDebris::removed,
         S2C.NukeDebris::new
      );

      public double weight() {
         return this.pieces.isEmpty() ? 0.0 : Math.max(1.0, (double)this.removed / this.pieces.size());
      }

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }

      public record Piece(BlockPos pos, BlockState state) {
         static final StreamCodec<ByteBuf, S2C.NukeDebris.Piece> CODEC = StreamCodec.composite(
            StreamCodecs.BLOCK_POS, S2C.NukeDebris.Piece::pos, ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY), S2C.NukeDebris.Piece::state, S2C.NukeDebris.Piece::new
         );
      }
   }

   public record NukeDetonation(Detonation detonation, float blackout) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.NukeDetonation> TYPE = new CustomPacketPayload.Type<>(Inbound.id("nuke_detonation"));
      public static final StreamCodec<ByteBuf, S2C.NukeDetonation> CODEC = StreamCodec.composite(
         Detonation.STREAM_CODEC,
         S2C.NukeDetonation::detonation,
         StreamCodecs.trailing(ByteBufCodecs.FLOAT, 0.17492712F),
         var0 -> var0.detonation.wave(),
         StreamCodecs.trailing(ByteBufCodecs.FLOAT, 0.0F),
         S2C.NukeDetonation::blackout,
         StreamCodecs.trailing(ByteBufCodecs.VAR_LONG, Long.MIN_VALUE),
         var0 -> var0.detonation.dayTime(),
         StreamCodecs.trailing(ByteBufCodecs.BOOL, true),
         var0 -> var0.detonation.fires(),
         (var0, var1, var2, var3, var4) -> new S2C.NukeDetonation(var0.withWave(var1).withDayTime(var3).withFires(var4), var2)
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record NukeFlashMarks(long chunk, FlashMarks marks) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.NukeFlashMarks> TYPE = new CustomPacketPayload.Type<>(Inbound.id("nuke_flash_marks"));
      public static final StreamCodec<ByteBuf, S2C.NukeFlashMarks> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_LONG, S2C.NukeFlashMarks::chunk, FlashMarks.STREAM_CODEC, S2C.NukeFlashMarks::marks, S2C.NukeFlashMarks::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record NukeSync(List<Detonation> detonations, List<S2C.NukeWarning> warnings) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.NukeSync> TYPE = new CustomPacketPayload.Type<>(Inbound.id("nuke_sync"));
      public static final StreamCodec<ByteBuf, S2C.NukeSync> CODEC = StreamCodec.composite(
         Detonation.STREAM_CODEC.apply(ByteBufCodecs.list()),
         S2C.NukeSync::detonations,
         S2C.NukeWarning.CODEC.apply(ByteBufCodecs.list()),
         S2C.NukeSync::warnings,
         StreamCodecs.trailing(ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list()), List.of()),
         var0 -> var0.detonations.stream().map(Detonation::wave).toList(),
         StreamCodecs.trailing(ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), List.of()),
         var0 -> var0.detonations.stream().map(Detonation::dayTime).toList(),
         StreamCodecs.trailing(ByteBufCodecs.BOOL.apply(ByteBufCodecs.list()), List.of()),
         var0 -> var0.detonations.stream().map(Detonation::fires).toList(),
         (var0, var1, var2, var3, var4) -> new S2C.NukeSync(extended(var0, var2, var3, var4), var1)
      );

      private static List<Detonation> extended(List<Detonation> var0, List<Float> var1, List<Long> var2, List<Boolean> var3) {
         check("waves", var1, var0);
         check("day times", var2, var0);
         check("fires", var3, var0);
         ArrayList var4 = new ArrayList(var0.size());

         for (int var5 = 0; var5 < var0.size(); var5++) {
            Detonation var6 = (Detonation)var0.get(var5);
            if (!var1.isEmpty()) {
               var6 = var6.withWave((Float)var1.get(var5));
            }

            if (!var2.isEmpty()) {
               var6 = var6.withDayTime((Long)var2.get(var5));
            }

            if (!var3.isEmpty()) {
               var6 = var6.withFires((Boolean)var3.get(var5));
            }

            var4.add(var6);
         }

         return var4;
      }

      private static void check(String var0, List<?> var1, List<Detonation> var2) {
         if (!var1.isEmpty() && var1.size() != var2.size()) {
            throw new DecoderException("nuke sync: " + var1.size() + " " + var0 + " for " + var2.size() + " detonations");
         }
      }

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record NukeWarning(
      int strikeId, Vec3 target, Vec3 launchPos, long launchTime, long detonateTime, double yieldKt, boolean airBurst, boolean alarm, boolean mine, float scale
   ) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.NukeWarning> TYPE = new CustomPacketPayload.Type<>(Inbound.id("nuke_warning"));
      public static final StreamCodec<ByteBuf, S2C.NukeWarning> CODEC = new StreamCodec<ByteBuf, S2C.NukeWarning>() {
         public S2C.NukeWarning decode(ByteBuf var1) {
            return new S2C.NukeWarning(
               ByteBufCodecs.VAR_INT.decode(var1),
               StreamCodecs.VEC3.decode(var1),
               StreamCodecs.VEC3.decode(var1),
               var1.readLong(),
               var1.readLong(),
               var1.readDouble(),
               var1.readBoolean(),
               var1.readBoolean(),
               var1.readBoolean(),
               var1.readFloat()
            );
         }

         public void encode(ByteBuf var1, S2C.NukeWarning var2) {
            ByteBufCodecs.VAR_INT.encode(var1, var2.strikeId);
            StreamCodecs.VEC3.encode(var1, var2.target);
            StreamCodecs.VEC3.encode(var1, var2.launchPos);
            var1.writeLong(var2.launchTime);
            var1.writeLong(var2.detonateTime);
            var1.writeDouble(var2.yieldKt);
            var1.writeBoolean(var2.airBurst);
            var1.writeBoolean(var2.alarm);
            var1.writeBoolean(var2.mine);
            var1.writeFloat(var2.scale);
         }
      };

      public double burstHeight() {
         return this.airBurst ? Yield.optimalBurstHeight(this.yieldKt) * this.scale : 0.0;
      }

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record OpenRemote() implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.OpenRemote> TYPE = new CustomPacketPayload.Type<>(Inbound.id("open_remote"));
      public static final StreamCodec<ByteBuf, S2C.OpenRemote> CODEC = StreamCodec.unit(new S2C.OpenRemote());

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Quake(int ticks, boolean rumble, Optional<S2C.Quake.Ground> source) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.Quake> TYPE = new CustomPacketPayload.Type<>(Inbound.id("quake"));
      public static final StreamCodec<ByteBuf, S2C.Quake> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         S2C.Quake::ticks,
         ByteBufCodecs.BOOL,
         S2C.Quake::rumble,
         StreamCodecs.trailing(ByteBufCodecs.optional(S2C.Quake.Ground.CODEC), Optional.empty()),
         S2C.Quake::source,
         S2C.Quake::new
      );

      public Quake(int var1, boolean var2) {
         this(var1, var2, Optional.empty());
      }

      public Quake(Vec3 var1, double var2, double var4, int var6, long var7) {
         this(0, false, Optional.of(new S2C.Quake.Ground(var1, var2, var4, var6, var7)));
      }

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }

      public record Ground(Vec3 pos, double tntKg, double depthM, int material, long gameTime) {
         public static final StreamCodec<ByteBuf, S2C.Quake.Ground> CODEC = StreamCodec.composite(
            StreamCodecs.VEC3,
            S2C.Quake.Ground::pos,
            ByteBufCodecs.DOUBLE,
            S2C.Quake.Ground::tntKg,
            ByteBufCodecs.DOUBLE,
            S2C.Quake.Ground::depthM,
            ByteBufCodecs.VAR_INT,
            S2C.Quake.Ground::material,
            ByteBufCodecs.VAR_LONG,
            S2C.Quake.Ground::gameTime,
            S2C.Quake.Ground::new
         );

         public GroundShock.Source model() {
            return new GroundShock.Source(this.tntKg, this.depthM, GroundMaterial.byId(this.material).shockMedium());
         }
      }
   }

   public record RadarScope(Vec3 radar, int range, int engageRange, int ready, int stock, List<S2C.Blip> blips) implements CustomPacketPayload {
      public static final int MAX_BLIPS = 64;
      public static final CustomPacketPayload.Type<S2C.RadarScope> TYPE = new CustomPacketPayload.Type<>(Inbound.id("radar_scope"));
      public static final StreamCodec<ByteBuf, S2C.RadarScope> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3,
         S2C.RadarScope::radar,
         ByteBufCodecs.VAR_INT,
         S2C.RadarScope::range,
         ByteBufCodecs.VAR_INT,
         S2C.RadarScope::engageRange,
         ByteBufCodecs.VAR_INT,
         S2C.RadarScope::ready,
         ByteBufCodecs.VAR_INT,
         S2C.RadarScope::stock,
         S2C.Blip.CODEC.apply(ByteBufCodecs.list(64)),
         S2C.RadarScope::blips,
         S2C.RadarScope::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Radiation(float doseGy, float rate, float contamination, int stage) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.Radiation> TYPE = new CustomPacketPayload.Type<>(Inbound.id("radiation"));
      public static final StreamCodec<ByteBuf, S2C.Radiation> CODEC = StreamCodec.composite(
         ByteBufCodecs.FLOAT,
         S2C.Radiation::doseGy,
         ByteBufCodecs.FLOAT,
         S2C.Radiation::rate,
         ByteBufCodecs.FLOAT,
         S2C.Radiation::contamination,
         ByteBufCodecs.VAR_INT,
         S2C.Radiation::stage,
         S2C.Radiation::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record ReplayTick(int place, boolean seeking) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.ReplayTick> TYPE = new CustomPacketPayload.Type<>(Inbound.id("replay_tick"));
      public static final StreamCodec<ByteBuf, S2C.ReplayTick> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, S2C.ReplayTick::place, ByteBufCodecs.BOOL, S2C.ReplayTick::seeking, S2C.ReplayTick::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record RetinaScars(com.flpv.inbound.nuclear.radiation.RetinaScars scars) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.RetinaScars> TYPE = new CustomPacketPayload.Type<>(Inbound.id("retina_scars"));
      public static final StreamCodec<ByteBuf, S2C.RetinaScars> CODEC = com.flpv.inbound.nuclear.radiation.RetinaScars.STREAM_CODEC
         .map(S2C.RetinaScars::new, S2C.RetinaScars::scars);

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record SalvoStatus(int weapon, int fired, int total) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.SalvoStatus> TYPE = new CustomPacketPayload.Type<>(Inbound.id("salvo_status"));
      public static final StreamCodec<ByteBuf, S2C.SalvoStatus> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         S2C.SalvoStatus::weapon,
         ByteBufCodecs.VAR_INT,
         S2C.SalvoStatus::fired,
         ByteBufCodecs.VAR_INT,
         S2C.SalvoStatus::total,
         S2C.SalvoStatus::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Siren(Vec3 pos, int kind) implements CustomPacketPayload {
      public static final int AIR_RAID = 0;
      public static final int MISSILE = 1;
      public static final CustomPacketPayload.Type<S2C.Siren> TYPE = new CustomPacketPayload.Type<>(Inbound.id("siren"));
      public static final StreamCodec<ByteBuf, S2C.Siren> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3, S2C.Siren::pos, ByteBufCodecs.VAR_INT, S2C.Siren::kind, S2C.Siren::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Vent(Vec3 pos, int material, float airKg) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<S2C.Vent> TYPE = new CustomPacketPayload.Type<>(Inbound.id("vent"));
      public static final float OLD_AIR_KG = 8.5F;
      public static final StreamCodec<ByteBuf, S2C.Vent> CODEC = StreamCodec.composite(
         StreamCodecs.VEC3,
         S2C.Vent::pos,
         ByteBufCodecs.VAR_INT,
         S2C.Vent::material,
         StreamCodecs.trailing(ByteBufCodecs.FLOAT, 8.5F),
         S2C.Vent::airKg,
         S2C.Vent::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record VoxyChunk(ResourceLocation dimension, int x, int z, byte[] sections) implements CustomPacketPayload {
      static final int MAX_BYTES = 1048576;
      public static final CustomPacketPayload.Type<S2C.VoxyChunk> TYPE = new CustomPacketPayload.Type<>(Inbound.id("voxy_chunk"));
      public static final StreamCodec<ByteBuf, S2C.VoxyChunk> CODEC = StreamCodec.composite(
         StreamCodecs.RESOURCE_LOCATION,
         S2C.VoxyChunk::dimension,
         ByteBufCodecs.VAR_INT,
         S2C.VoxyChunk::x,
         ByteBufCodecs.VAR_INT,
         S2C.VoxyChunk::z,
         ByteBufCodecs.byteArray(1048576),
         S2C.VoxyChunk::sections,
         S2C.VoxyChunk::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }

      @Override
      public boolean equals(Object var1) {
         return var1 instanceof S2C.VoxyChunk var2
            && var2.x == this.x
            && var2.z == this.z
            && var2.dimension.equals(this.dimension)
            && Arrays.equals(var2.sections, this.sections);
      }

      @Override
      public int hashCode() {
         return (this.dimension.hashCode() * 31 + this.x) * 31 + this.z;
      }

      @Override
      public String toString() {
         return "VoxyChunk[" + this.dimension + " " + this.x + " " + this.z + ", " + this.sections.length + " bytes]";
      }
   }
}
