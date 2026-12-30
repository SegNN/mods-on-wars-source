package com.flpv.vehicledmg;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class VehicleTeamGuard {
   private VehicleTeamGuard() {
   }

   public static AEntityF_Multipart<?> rootOf(Object var0) {
      if (var0 instanceof APart var2) {
         return (AEntityF_Multipart<?>)(var2.masterEntity != null ? var2.masterEntity : var2);
      } else {
         return var0 instanceof AEntityF_Multipart var1 ? var1 : null;
      }
   }

   private static ServerPlayer playerOf(IWrapperEntity var0) {
      try {
         return var0 instanceof WrapperEntity var2 && InterfaceInterface.toExternal(var2) instanceof ServerPlayer var1 && var1.getVehicle() != null ? var1 : null;
      } catch (Throwable var4) {
         return null;
      }
   }

   private static Entity entityOf(IWrapperEntity var0) {
      try {
         return var0 instanceof WrapperEntity var1 ? InterfaceInterface.toExternal(var1) : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   public static List<ServerPlayer> crewOf(AEntityF_Multipart<?> var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         ServerPlayer var2 = playerOf(var0.rider);
         if (var2 != null) {
            var1.add(var2);
         }

         if (var0.allParts != null) {
            for (APart var4 : new ArrayList<>(var0.allParts)) {
               ServerPlayer var5 = var4 == null ? null : playerOf(var4.rider);
               if (var5 != null && !var1.contains(var5)) {
                  var1.add(var5);
               }
            }
         }

         return var1;
      }
   }

   public static UUID attackerOf(Damage var0) {
      if (var0 == null) {
         return null;
      } else {
         UUID var1 = FLPVVehicleTeamFire.operatorOf(entityOf(var0.entityResponsible));
         if (var1 == null && var0.damgeSource instanceof PartGun var2 && var2.lastController != null) {
            var1 = var2.lastController.getID();
         }

         if (var1 == null) {
            var1 = FLPVVehicleTeamFire.blastShooter();
         }

         return var1;
      }
   }

   public static UUID attackerOf(Entity var0) {
      UUID var1 = FLPVVehicleTeamFire.operatorOf(var0);
      return var1 != null ? var1 : FLPVVehicleTeamFire.blastShooter();
   }

   public static boolean refuses(Object var0, UUID var1) {
      try {
         if (var1 == null) {
            return false;
         } else {
            AEntityF_Multipart var2 = rootOf(var0);
            if (var2 != null && var2.world != null && !var2.world.isClient()) {
               List var3 = crewOf(var2);
               return var3.isEmpty() ? FLPVVehicleTeamFire.refusesEmpty(var2.uniqueUUID, var1) : FLPVVehicleTeamFire.refusesCrew(var3, var1);
            } else {
               return false;
            }
         }
      } catch (Throwable var4) {
         return false;
      }
   }

   public static boolean refuses(Object var0, Damage var1) {
      return var0 instanceof AEntityE_Interactable && var1 != null && !(var1.amount <= 0.0) ? refuses(var0, attackerOf(var1)) : false;
   }

   public static boolean refuses(Object var0, Entity var1) {
      return refuses(var0, attackerOf(var1));
   }

   public static boolean refuses(Object var0, IWrapperEntity var1, Entity var2) {
      Entity var3 = var2 != null ? var2 : entityOf(var1);
      return refuses(var0, var3);
   }
}
