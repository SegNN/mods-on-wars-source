package com.flpv.client.interaction;

import com.flpv.client.FLPVClientData;
import com.flpv.client.couple.CarryClient;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.network.LeaderInfo;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FLPVInteractionContext {
   private static final double MAX_INTERACTION_DISTANCE = 3.0;
   private boolean hasTarget = false;
   private int targetEntityId = -1;
   private UUID targetUuid = null;
   private String targetName = "";
   private FLPVTeam targetTeam = FLPVTeam.NONE;
   private double distance = 0.0;

   public static FLPVInteractionContext createFromCurrentRaycast() {
      FLPVInteractionContext var0 = new FLPVInteractionContext();
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null) {
         LivingEntity var2 = CarryClient.partner();
         if (var2 == null) {
            var2 = findTargetedLivingEntity(var1, 3.0);
         }

         if (var2 != null) {
            var0.hasTarget = true;
            var0.targetEntityId = var2.getId();
            var0.targetUuid = var2.getUUID();
            if (var2 instanceof Player var3) {
               var0.targetName = var3.getGameProfile().getName();
            } else {
               var0.targetName = var2.getName().getString();
            }

            var0.distance = Math.sqrt(var1.player.distanceToSqr((Entity)var2));
            var0.targetTeam = resolvePlayerTeam(var0.targetUuid);
         }

         return var0;
      } else {
         return var0;
      }
   }

   public static LivingEntity findTargetedLivingEntity(Minecraft var0, double var1) {
      if (var0.player != null && var0.level != null) {
         if (var0.crosshairPickEntity instanceof LivingEntity var3
            && var3 != var0.player
            && var3.isAlive()
            && !(var3 instanceof FLPVDummyEntity var17 && var17.isServiceNpc())
            && var0.player.distanceToSqr(var3) <= (var1 + 0.8) * (var1 + 0.8)) {
            return var3;
         } else {
            Vec3 var16 = var0.player.getEyePosition(1.0F);
            Vec3 var18 = var0.player.getViewVector(1.0F);
            Vec3 var5 = var16.add(var18.scale(var1));
            AABB var6 = var0.player.getBoundingBox().inflate(var1 + 0.8);
            double var7 = (var1 + 0.8) * (var1 + 0.8);
            LivingEntity var9 = null;

            for (LivingEntity var11 : var0.level
               .getEntitiesOfClass(LivingEntity.class, var6, var1x -> var1x != var0.player && var1x.isAlive() && !(var1x instanceof Player var2 && var2.isSpectator()))) {
               if (!(var11 instanceof FLPVDummyEntity var12 && var12.isServiceNpc())) {
                  AABB var19 = var11.getBoundingBox().inflate(0.5);
                  Optional var13 = var19.clip(var16, var5);
                  if (var13.isPresent()) {
                     double var14 = var16.distanceToSqr((Vec3)var13.get());
                     if (var14 < var7) {
                        var7 = var14;
                        var9 = var11;
                     }
                  }
               }
            }

            return var9;
         }
      } else {
         return null;
      }
   }

   private static FLPVTeam resolvePlayerTeam(UUID var0) {
      if (var0 == null) {
         return FLPVTeam.NONE;
      } else if (FLPVClientData.isTeammate(var0)) {
         return FLPVClientData.team();
      } else {
         for (LeaderInfo var2 : FLPVClientData.teammates()) {
            if (var0.equals(var2.uuid())) {
               return FLPVClientData.team();
            }
         }

         if (FLPVClientData.team() == FLPVTeam.RED) {
            return FLPVTeam.BLUE;
         } else {
            return FLPVClientData.team() == FLPVTeam.BLUE ? FLPVTeam.RED : FLPVTeam.NONE;
         }
      }
   }

   public boolean hasTarget() {
      return this.hasTarget;
   }

   public int targetEntityId() {
      return this.targetEntityId;
   }

   public UUID targetUuid() {
      return this.targetUuid;
   }

   public String targetName() {
      return this.targetName;
   }

   public FLPVTeam targetTeam() {
      return this.targetTeam;
   }

   public double distance() {
      return this.distance;
   }
}
