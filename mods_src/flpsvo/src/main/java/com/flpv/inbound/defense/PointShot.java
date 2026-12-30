package com.flpv.inbound.defense;

import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class PointShot {
   private static final InterceptorSpec SPEC = new InterceptorSpec(600.0, 250.0, 2, 35.0, 1.6, 25, 0.3, 5.0, 60.0, 160, 3.0, 1.0, InterceptorSpec.M96);
   private final Interceptor flight;
   public final Entity target;
   private Vec3 before;

   public PointShot(Entity var1, Vec3 var2) {
      this.target = var1;
      this.before = var1.position();
      this.flight = new Interceptor(SPEC, var1.getUUID(), (UUID)null, "PVD", var2, Interceptor.railDirection(var2, this.before, SPEC));
   }

   public int tick(ServerLevel var1) {
      if (!this.target.isRemoved() && this.flight.age() < SPEC.fuelTicks()) {
         Vec3 var2 = this.target.position().add(0.0, this.target.getBbHeight() * 0.5, 0.0);
         Vec3 var3 = this.flight.steer(var2);
         double var4 = this.flight.fuze(var3, this.before, var2, this.target.getBbWidth() * 0.5);
         this.before = var2;
         if (var4 >= 0.0) {
            return this.end(var1, this.flight.position().lerp(var3, var4), true);
         } else {
            Vec3 var6 = this.flight.age() < 4 ? null : Interceptor.obstacle(var1, this.flight.position(), var3);
            if (var6 != null) {
               return this.end(var1, var6, false);
            } else {
               this.flight.moveTo(var3);
               InterceptorEntity var7 = this.flight.view();
               if (var7 == null && var1.isPositionEntityTicking(BlockPos.containing(var3))) {
                  var7 = InterceptorEntity.of(var1, this.flight);
                  if (var1.addFreshEntity(var7)) {
                     this.flight.setView(var7);
                  }
               } else if (var7 != null) {
                  var7.follow(this.flight);
               }

               return 0;
            }
         }
      } else {
         return this.end(var1, this.flight.position(), false);
      }
   }

   private int end(ServerLevel var1, Vec3 var2, boolean var3) {
      InboundNetwork.sendToPlayersNear(
         var1,
         (ServerPlayer)null,
         var2.x,
         var2.y,
         var2.z,
         512.0,
         new S2C.Intercept(var2, var3, var3 ? Optional.of(this.target.getUUID()) : Optional.empty(), var1.random.nextLong())
      );
      this.flight.finish(var3 ? Interceptor.End.KILL : Interceptor.End.LOST);
      if (this.flight.view() != null) {
         this.flight.view().discard();
      }

      this.flight.setView((InterceptorEntity)null);
      return var3 ? 1 : -1;
   }
}
