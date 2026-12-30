package com.flpv.inbound.net;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.CustomPacketPayload;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.util.StreamCodecs;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.Arrays;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class C2S {
   static final StreamCodec<ByteBuf, InteractionHand> HAND = ByteBufCodecs.BOOL
      .map(var0 -> var0 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, var0 -> var0 == InteractionHand.OFF_HAND);

   private C2S() {
   }

   public record AimHint(int kind, Vec3 point, int entityId, Vec3 plotPos, Optional<Integer> mapSurface) {
      public static final int POINT = 0;
      public static final int ENTITY = 1;
      public static final int AIRCRAFT = 2;
      public static final int GROUND = 3;
      public static final int MAP_POINT = 4;
      public static final StreamCodec<ByteBuf, C2S.AimHint> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         C2S.AimHint::kind,
         StreamCodecs.VEC3,
         C2S.AimHint::point,
         ByteBufCodecs.VAR_INT,
         C2S.AimHint::entityId,
         StreamCodecs.VEC3,
         C2S.AimHint::plotPos,
         ByteBufCodecs.optional(ByteBufCodecs.VAR_INT),
         C2S.AimHint::mapSurface,
         C2S.AimHint::new
      );

      public AimHint(int var1, Vec3 var2, int var3, Vec3 var4) {
         this(var1, var2, var3, var4, Optional.empty());
      }

      public static C2S.AimHint ground(double var0, double var2, OptionalInt var4) {
         return new C2S.AimHint(3, new Vec3(var0, 0.0, var2), 0, Vec3.ZERO, var4.isPresent() ? Optional.of(var4.getAsInt()) : Optional.empty());
      }
   }

   public record CameraView(UUID projectile, float yaw, float pitch) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.CameraView> TYPE = new CustomPacketPayload.Type<>(Inbound.id("camera_view"));
      public static final StreamCodec<ByteBuf, C2S.CameraView> CODEC = StreamCodec.composite(
         StreamCodecs.UUID,
         C2S.CameraView::projectile,
         ByteBufCodecs.FLOAT,
         C2S.CameraView::yaw,
         ByteBufCodecs.FLOAT,
         C2S.CameraView::pitch,
         C2S.CameraView::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Clear() implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.Clear> TYPE = new CustomPacketPayload.Type<>(Inbound.id("clear"));
      public static final StreamCodec<ByteBuf, C2S.Clear> CODEC = StreamCodec.unit(new C2S.Clear());

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Fire(Loadout loadout, Optional<C2S.AimHint> aim, Optional<UUID> aircraft, Waypoints via, Optional<Vec3> from) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.Fire> TYPE = new CustomPacketPayload.Type<>(Inbound.id("fire"));
      public static final StreamCodec<ByteBuf, C2S.Fire> CODEC = StreamCodec.composite(
         Loadout.STREAM_CODEC,
         C2S.Fire::loadout,
         ByteBufCodecs.optional(C2S.AimHint.CODEC),
         C2S.Fire::aim,
         ByteBufCodecs.optional(StreamCodecs.UUID),
         C2S.Fire::aircraft,
         Waypoints.STREAM_CODEC,
         C2S.Fire::via,
         ByteBufCodecs.optional(StreamCodecs.VEC3),
         C2S.Fire::from,
         C2S.Fire::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record LodBatchReceived(int id, float desiredChunksPerTick) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.LodBatchReceived> TYPE = new CustomPacketPayload.Type<>(Inbound.id("lod_batch_received"));
      public static final StreamCodec<ByteBuf, C2S.LodBatchReceived> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, C2S.LodBatchReceived::id, ByteBufCodecs.FLOAT, C2S.LodBatchReceived::desiredChunksPerTick, C2S.LodBatchReceived::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record LodMods(boolean voxy) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.LodMods> TYPE = new CustomPacketPayload.Type<>(Inbound.id("lod_mods"));
      public static final StreamCodec<ByteBuf, C2S.LodMods> CODEC = ByteBufCodecs.BOOL.map(C2S.LodMods::new, C2S.LodMods::voxy);

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record MapPlayers() implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.MapPlayers> TYPE = new CustomPacketPayload.Type<>(Inbound.id("map_players_query"));
      public static final StreamCodec<ByteBuf, C2S.MapPlayers> CODEC = StreamCodec.unit(new C2S.MapPlayers());

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record NuclearKey() implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.NuclearKey> TYPE = new CustomPacketPayload.Type<>(Inbound.id("second_key"));
      public static final StreamCodec<ByteBuf, C2S.NuclearKey> CODEC = StreamCodec.unit(new C2S.NuclearKey());

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Pick(double x, double z) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.Pick> TYPE = new CustomPacketPayload.Type<>(Inbound.id("pick"));
      public static final StreamCodec<ByteBuf, C2S.Pick> CODEC = StreamCodec.composite(
         ByteBufCodecs.DOUBLE, C2S.Pick::x, ByteBufCodecs.DOUBLE, C2S.Pick::z, C2S.Pick::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Retarget(UUID projectile, C2S.AimHint aim) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.Retarget> TYPE = new CustomPacketPayload.Type<>(Inbound.id("retarget"));
      public static final StreamCodec<ByteBuf, C2S.Retarget> CODEC = StreamCodec.composite(
         StreamCodecs.UUID, C2S.Retarget::projectile, C2S.AimHint.CODEC, C2S.Retarget::aim, C2S.Retarget::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record SetLoadout(InteractionHand hand, Loadout loadout) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<C2S.SetLoadout> TYPE = new CustomPacketPayload.Type<>(Inbound.id("set_loadout"));
      public static final StreamCodec<ByteBuf, C2S.SetLoadout> CODEC = StreamCodec.composite(
         C2S.HAND, C2S.SetLoadout::hand, Loadout.STREAM_CODEC, C2S.SetLoadout::loadout, C2S.SetLoadout::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record VoxyStale(long[] chunks) implements CustomPacketPayload {
      public static final int MAX = 1024;
      public static final int PER_TICK = 12;
      public static final CustomPacketPayload.Type<C2S.VoxyStale> TYPE = new CustomPacketPayload.Type<>(Inbound.id("voxy_stale"));
      public static final StreamCodec<ByteBuf, C2S.VoxyStale> CODEC = StreamCodec.of((var0, var1) -> {
         ByteBufCodecs.VAR_INT.encode(var0, var1.chunks.length);

         for (long var5 : var1.chunks) {
            var0.writeLong(var5);
         }
      }, var0 -> {
         int var1 = ByteBufCodecs.VAR_INT.decode(var0);
         if (var1 >= 0 && var1 <= 1024) {
            long[] var2 = new long[var1];

            for (int var3 = 0; var3 < var1; var3++) {
               var2[var3] = var0.readLong();
            }

            return new C2S.VoxyStale(var2);
         } else {
            throw new DecoderException("voxy_stale: " + var1 + " chunks");
         }
      });

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }

      @Override
      public boolean equals(Object var1) {
         return var1 instanceof C2S.VoxyStale var2 && Arrays.equals(var2.chunks, this.chunks);
      }

      @Override
      public int hashCode() {
         return Arrays.hashCode(this.chunks);
      }
   }
}
