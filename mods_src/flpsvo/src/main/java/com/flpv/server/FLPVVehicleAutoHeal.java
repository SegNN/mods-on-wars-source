package com.flpv.server;

import com.flpv.data.FLPVStructures;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class FLPVVehicleAutoHeal {
   private static final Map<UUID, Integer> VEHICLE_HEAL_TICKS = new HashMap<>();
   private static final int HEAL_INTERVAL_TICKS = 20;
   private static final double HEAL_RANGE = 20.0;
   private static final double HEAL_AMOUNT = 10.0;

   private FLPVVehicleAutoHeal() {
   }

   public static void tick(MinecraftServer var0) {
      if (var0 != null) {
         if (!anyAmmoDepot()) {
            if (!VEHICLE_HEAL_TICKS.isEmpty()) {
               VEHICLE_HEAL_TICKS.clear();
            }
         } else {
            for (ServerLevel var2 : var0.getAllLevels()) {
               for (EntityVehicleF_Physics var5 : getVehiclesInLevel(var2)) {
                  if (var5 != null && !var5.outOfHealth && var5.definition != null && ((JSONVehicle)var5.definition).general != null) {
                     boolean var6 = false;
                     synchronized (FLPVBuild.PLACED) {
                        for (FLPVBuild.PlacedStructureState var9 : FLPVBuild.PLACED) {
                           if (var9.structure == FLPVStructures.AMMO && var9.complete()) {
                              double var10 = var5.position.x - var9.x;
                              double var12 = var5.position.y - var9.y;
                              double var14 = var5.position.z - var9.z;
                              double var16 = var10 * var10 + var12 * var12 + var14 * var14;
                              if (var16 <= 400.0) {
                                 var6 = true;
                                 break;
                              }
                           }
                        }
                     }

                     if (var6) {
                        int var20 = VEHICLE_HEAL_TICKS.getOrDefault(var5.uniqueUUID, 0);
                        if (++var20 >= 20) {
                           double var22 = var5.damageVar.currentValue;
                           if (var22 > 0.0) {
                              double var23 = Math.max(0.0, var22 - 10.0);
                              var5.damageVar.setTo(var23, false);
                              if (var5.allParts != null) {
                                 for (APart var13 : var5.allParts) {
                                    if (var13 != null
                                       && !var13.outOfHealth
                                       && var13.definition != null
                                       && ((JSONPart)var13.definition).general != null
                                       && ((JSONPart)var13.definition).general.health > 0) {
                                       double var25 = var13.damageVar.currentValue;
                                       if (var25 > 0.0) {
                                          double var26 = Math.max(0.0, var25 - 10.0);
                                          var13.damageVar.setTo(var26, false);
                                       }
                                    }
                                 }
                              }
                           }

                           var20 = 0;
                        }

                        VEHICLE_HEAL_TICKS.put(var5.uniqueUUID, var20);
                     } else {
                        VEHICLE_HEAL_TICKS.remove(var5.uniqueUUID);
                     }
                  } else if (var5 != null) {
                     VEHICLE_HEAL_TICKS.remove(var5.uniqueUUID);
                  }
               }
            }
         }
      }
   }

   private static boolean anyAmmoDepot() {
      synchronized (FLPVBuild.PLACED) {
         for (FLPVBuild.PlacedStructureState var2 : FLPVBuild.PLACED) {
            if (var2.structure == FLPVStructures.AMMO && var2.complete()) {
               return true;
            }
         }

         return false;
      }
   }

   private static Collection<EntityVehicleF_Physics> getVehiclesInLevel(ServerLevel var0) {
      try {
         WrapperWorld var1 = WrapperWorld.getWrapperFor(var0);
         if (var1 != null) {
            return var1.getEntitiesOfType(EntityVehicleF_Physics.class);
         }
      } catch (Throwable var6) {
      }

      ArrayList var7 = new ArrayList();

      for (Entity var3 : var0.getAllEntities()) {
         if (getMtsVehicleFromEntity(var3) instanceof EntityVehicleF_Physics var5) {
            var7.add(var5);
         }
      }

      return var7;
   }

   private static Object getMtsVehicleFromEntity(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Class var1 = Class.forName("mcinterface1201.WrapperEntity");
            Method var2 = var1.getMethod("getWrapperFor", Entity.class);
            Object var3 = var2.invoke(null, var0);
            if (var3 == null) {
               return null;
            } else {
               Method var4 = var3.getClass().getMethod("getEntity");
               return var4.invoke(var3);
            }
         } catch (Throwable var5) {
            return null;
         }
      }
   }

   public static void clear() {
      VEHICLE_HEAL_TICKS.clear();
   }
}
