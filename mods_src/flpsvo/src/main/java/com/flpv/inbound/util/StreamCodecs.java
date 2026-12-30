package com.flpv.inbound.util;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class StreamCodecs {
   public static final StreamCodec<ByteBuf, Vec3> VEC3 = StreamCodec.composite(
      ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new
   );
   public static final StreamCodec<ByteBuf, UUID> UUID = new StreamCodec<ByteBuf, UUID>() {
      public UUID decode(ByteBuf var1) {
         return new UUID(var1.readLong(), var1.readLong());
      }

      public void encode(ByteBuf var1, UUID var2) {
         var1.writeLong(var2.getMostSignificantBits());
         var1.writeLong(var2.getLeastSignificantBits());
      }
   };
   public static final StreamCodec<ByteBuf, BlockPos> BLOCK_POS = new StreamCodec<ByteBuf, BlockPos>() {
      public BlockPos decode(ByteBuf var1) {
         return BlockPos.of(var1.readLong());
      }

      public void encode(ByteBuf var1, BlockPos var2) {
         var1.writeLong(var2.asLong());
      }
   };
   public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION = ByteBufCodecs.stringUtf8(32767)
      .map(ResourceLocation::new, ResourceLocation::toString);

   public static <T> StreamCodec<ByteBuf, T> trailing(final StreamCodec<? super ByteBuf, T> var0, final T var1) {
      return new StreamCodec<ByteBuf, T>() {
         @Override
         public T decode(ByteBuf var1x) {
            return (T)(var1x.isReadable() ? var0.decode(var1x) : var1);
         }

         @Override
         public void encode(ByteBuf var1x, T var2) {
            var0.encode(var1x, var2);
         }
      };
   }

   private StreamCodecs() {
   }
}
