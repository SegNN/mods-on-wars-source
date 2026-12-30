package com.flpv.inbound.strike;

import com.flpv.inbound.launcher.FixedLauncherBlockEntity;
import com.flpv.inbound.util.Nbt;
import com.flpv.inbound.util.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public sealed interface LaunchOrigin permits LaunchOrigin.Fixed, LaunchOrigin.Place {
   Vec3 at();

   static void save(CompoundTag var0, @Nullable LaunchOrigin var1) {
      if (var1 instanceof LaunchOrigin.Place var2) {
         Nbt.putVec(var0, "from", var2.at());
      } else if (var1 instanceof LaunchOrigin.Fixed var3) {
         var0.putLong("from_launcher", var3.pos().asLong());
      }
   }

   @Nullable
   static LaunchOrigin load(CompoundTag var0) {
      if (var0.contains("from_launcher")) {
         return new LaunchOrigin.Fixed(BlockPos.of(var0.getLong("from_launcher")));
      } else {
         Vec3 var1 = Nbt.getVec(var0, "from");
         return var1 == null ? null : new LaunchOrigin.Place(var1);
      }
   }

   public record Fixed(BlockPos pos) implements LaunchOrigin {
      public Fixed(BlockPos pos) {
         pos = pos.immutable();
         this.pos = pos;
      }

      @Override
      public Vec3 at() {
         return Vec3.atBottomCenterOf(this.pos);
      }

      @Nullable
      public FixedLauncherBlockEntity launcher(ServerLevel var1) {
         if (!Terrain.ready(var1, this.pos)) {
            return null;
         } else {
            FixedLauncherBlockEntity var3;
            if (var1.getBlockEntity(this.pos) instanceof FixedLauncherBlockEntity var4) {
               var3 = var4;
            } else {
               var3 = null;
            }

            return var3;
         }
      }
   }

   public record Place(Vec3 at) implements LaunchOrigin {
   }
}
