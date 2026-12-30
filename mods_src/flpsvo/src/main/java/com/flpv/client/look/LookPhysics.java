package com.flpv.client.look;

import com.flpv.look.LookData;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class LookPhysics {
   static final double RANGE = 32.0;
   private static final float BOUNCE_MULTIPLIER = 0.34F;
   private static final float FLOPPINESS = 0.75F;
   private static final int FORGET_TICKS = 200;
   private static final Random RANDOM = new Random();
   private static final Map<UUID, LookPhysics.State[]> STATES = new HashMap<>();
   private static int tick;

   private LookPhysics() {
   }

   static LookPhysics.State[] of(UUID var0) {
      return STATES.computeIfAbsent(var0, var0x -> new LookPhysics.State[]{new LookPhysics.State(), new LookPhysics.State()});
   }

   static LookPhysics.State[] peek(UUID var0) {
      return STATES.get(var0);
   }

   static void forget(UUID var0) {
      STATES.remove(var0);
   }

   static void clear() {
      STATES.clear();
   }

   static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null && !var0.isPaused()) {
         tick++;
         Vec3 var1 = var0.gameRenderer.getMainCamera().getPosition();

         for (Player var3 : var0.level.players()) {
            LookData var4 = ClientLook.lookFor(var3.getUUID());
            if (var4 != null && var4.bust > 0 && !(var3.distanceToSqr(var1) > 1024.0)) {
               LookPhysics.State[] var5 = of(var3.getUUID());
               float var6 = var4.bust / 100.0F * 0.8F;
               step(var5[0], var3, var4, var6);
               if (!var4.uniboob) {
                  step(var5[1], var3, var4, var6);
               }
            }
         }

         if (tick % 100 == 0) {
            Iterator var7 = STATES.values().iterator();

            while (var7.hasNext()) {
               if (tick - ((LookPhysics.State[])var7.next())[0].lastTick > 200) {
                  var7.remove();
               }
            }
         }
      }
   }

   private static void step(LookPhysics.State var0, Player var1, LookData var2, float var3) {
      var0.lastTick = tick;
      var0.preBounce = var0.bounce;
      var0.preBounceX = var0.bounceX;
      var0.preRotation = var0.rotation;
      var0.preSize = var0.size;
      if (var0.size < var3) {
         var0.size = var0.size + Math.abs(var0.size - var3) / 2.0F;
      } else {
         var0.size = var0.size - Math.abs(var0.size - var3) / 2.0F;
      }

      if (!var2.physics) {
         var0.bounce = var0.bounceX = var0.rotation = 0.0F;
         var0.prePos = null;
      } else if (var0.prePos == null) {
         var0.prePos = var1.position();
      } else {
         float var4 = var3 * 1.25F;
         Vec3 var5 = var1.position().subtract(var0.prePos);
         var0.prePos = var1.position();
         float var6 = var3 * 3.0F * 0.34F;
         if (!var2.uniboob) {
            var6 *= 0.5F + RANDOM.nextFloat();
         }

         if (var1.fallDistance > 0.0F && !var0.alreadyFalling) {
            var0.randomB = RANDOM.nextBoolean() ? -1 : 1;
            var0.alreadyFalling = true;
         }

         if (var1.fallDistance == 0.0F) {
            var0.alreadyFalling = false;
         }

         var0.targetBounceY = (float)var5.y * var6 + var4;
         var0.targetRotVel = -((var1.yBodyRot - var1.yBodyRotO) / 15.0F) * var6;
         float var7 = (float)var1.getDeltaMovement().lengthSqr() / 0.2F;
         var7 = var7 * var7 * var7;
         if (var7 < 1.0F) {
            var7 = 1.0F;
         }

         var0.targetBounceY = var0.targetBounceY
            + Mth.cos(var1.walkAnimation.position() * 0.6662F + (float) Math.PI) * 0.5F * var1.walkAnimation.speed() * 0.5F / var7;
         var0.targetRotVel = var0.targetRotVel + (float)var5.y * var6 * var0.randomB;
         boolean var8 = var1.getPose() == Pose.CROUCHING;
         if (var8 != var0.justSneaking) {
            var0.justSneaking = var8;
            var0.targetBounceY += var6;
         }

         if (var1.swinging && var1.tickCount % 5 == 0 && var1.getPose() != Pose.SLEEPING) {
            var0.targetBounceY = var0.targetBounceY + (RANDOM.nextBoolean() ? -0.25F : 0.25F) * var6;
         }

         boolean var9 = var1.getPose() == Pose.SLEEPING;
         if (var9 != var0.alreadySleeping) {
            var0.targetBounceY = var6;
            var0.alreadySleeping = var9;
         }

         float var10 = Mth.clamp(0.2625F, 0.15F, 0.6F);
         float var11 = 2.25F - var10;
         if (var0.bounceVel < -0.5F) {
            var0.targetBounceY = var0.targetBounceY + Math.abs(var0.bounceVel + 0.5F) * 0.5F;
         }

         if (var0.bounceVel > 2.5F) {
            var0.targetBounceY = var0.targetBounceY - Math.abs(var0.bounceVel - 2.65F) * 0.5F;
         }

         var0.targetBounceY = Mth.clamp(var0.targetBounceY, -1.5F, 2.5F);
         var0.targetRotVel = Mth.clamp(var0.targetRotVel, -25.0F, 25.0F);
         var0.velocity = Mth.lerp(var10, var0.velocity, (var0.targetBounceY - var0.bounceVel) * var11);
         var0.bounceVel = var0.bounceVel + var0.velocity * 0.75F * 1.1625F;
         var0.velocityX = Mth.lerp(var10, var0.velocityX, (0.0F - var0.bounceVelX) * var11);
         var0.bounceVelX = var0.bounceVelX + var0.velocityX * 0.75F;
         var0.rotVelocity = Mth.lerp(var10, var0.rotVelocity, (var0.targetRotVel - var0.bounceRotVel) * var11);
         var0.bounceRotVel = var0.bounceRotVel + var0.rotVelocity * 0.75F;
         var0.rotation = var0.bounceRotVel;
         var0.bounceX = var0.bounceVelX;
         var0.bounce = var0.bounceVel;
      }
   }

   static final class State {
      float bounceVel;
      float targetBounceY;
      float velocity;
      float bounce;
      float preBounce;
      float bounceRotVel;
      float targetRotVel;
      float rotVelocity;
      float rotation;
      float preRotation;
      float bounceVelX;
      float velocityX;
      float bounceX;
      float preBounceX;
      float size;
      float preSize;
      boolean justSneaking;
      boolean alreadySleeping;
      boolean alreadyFalling;
      int randomB = 1;
      Vec3 prePos;
      int lastTick;

      float size(float var1) {
         return Mth.lerp(var1, this.preSize, this.size);
      }

      float bounceY(float var1) {
         return Mth.lerp(var1, this.preBounce, this.bounce);
      }

      float bounceX(float var1) {
         return Mth.lerp(var1, this.preBounceX, this.bounceX);
      }

      float rotation(float var1) {
         return Mth.lerp(var1, this.preRotation, this.rotation);
      }
   }
}
