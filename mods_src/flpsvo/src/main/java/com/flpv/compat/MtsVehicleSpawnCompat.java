package com.flpv.compat;

import com.flpv.data.FLPVTeam;
import com.flpv.hangar.FLPVHangarLogic;
import com.flpv.ivf.IvfRules;
import com.flpv.ivf.IvfSpawn;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVVehicleTerminalManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperPlayer;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityPlacedPart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartEngine;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.items.components.AItemPack;
import minecrafttransportsimulator.items.components.AItemPart;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.IWrapperNBT;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packets.instances.PacketFluidTankChange;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;

public final class MtsVehicleSpawnCompat {
   private static final Map<String, Long> SPAWN_PAD_LOCKS = new ConcurrentHashMap<>();

   private MtsVehicleSpawnCompat() {
   }

   public static boolean isVehicleFull(ServerPlayer var0) {
      EntityVehicleF_Physics var1 = getRiddenVehicle(var0);
      return var1 != null && findFreeSeat(var1) == null;
   }

   public static MtsVehicleSpawnCompat.MountResult mountInFreeSeat(ServerPlayer var0, ServerPlayer var1) {
      EntityVehicleF_Physics var2 = getRiddenVehicle(var1);
      if (var2 == null) {
         return MtsVehicleSpawnCompat.MountResult.NOT_IN_MTS_VEHICLE;
      } else {
         PartSeat var3 = findFreeSeat(var2);
         if (var3 == null) {
            return MtsVehicleSpawnCompat.MountResult.FULL;
         } else {
            try {
               if (var0.serverLevel() != var1.serverLevel()) {
                  var0.teleportTo(var1.serverLevel(), var1.getX(), var1.getY(), var1.getZ(), var0.getYRot(), var0.getXRot());
               }

               WrapperEntity var4 = WrapperEntity.getWrapperFor(var0);
               AEntityB_Existing var5 = var4.getEntityRiding();
               if (var5 != null) {
                  var5.removeRider();
               }

               return var3.setRider(var4, true) ? MtsVehicleSpawnCompat.MountResult.MOUNTED : MtsVehicleSpawnCompat.MountResult.FULL;
            } catch (Throwable var6) {
               return MtsVehicleSpawnCompat.MountResult.FAILED;
            }
         }
      }
   }

   public static boolean hasEnemyAboard(ServerPlayer var0, FLPVTeam var1) {
      EntityVehicleF_Physics var2 = getRiddenVehicle(var0);
      if (var2 != null && var2.allParts != null) {
         try {
            for (APart var4 : var2.allParts) {
               if (var4 instanceof PartSeat var5 && var5.rider != null && var5.rider.getID() != null) {
                  ServerPlayer var6 = var0.server.getPlayerList().getPlayer(var5.rider.getID());
                  if (var6 != null && FLPVTeams.teamOf(var6) != var1) {
                     return true;
                  }
               }
            }
         } catch (Throwable var7) {
         }

         return false;
      } else {
         return false;
      }
   }

   public static EntityVehicleF_Physics getRiddenVehicle(ServerPlayer var0) {
      if (ModList.get().isLoaded("mts") && var0 != null) {
         try {
            AEntityB_Existing var1 = WrapperEntity.getWrapperFor(var0).getEntityRiding();
            if (var1 instanceof APart) {
               return ((APart)var1).vehicleOn;
            } else {
               return var1 instanceof EntityVehicleF_Physics ? (EntityVehicleF_Physics)var1 : null;
            }
         } catch (Throwable var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static MtsVehicleSpawnCompat.SpawnResult spawnVehicle(ServerPlayer var0, String var1, String var2, double var3, double var5, double var7, float var9) {
      return spawnVehicle(var0, null, var1, var2, var3, var5, var7, var9);
   }

   public static MtsVehicleSpawnCompat.SpawnResult spawnVehicle(
      ServerPlayer var0, FLPVVehicleTerminalManager.VehicleConfig var1, String var2, String var3, double var4, double var6, double var8, float var10
   ) {
      if (IvfRules.isIvfRegistry(var2)) {
         return IvfSpawn.spawn(var0, var3, var4, var6, var8, var10);
      } else if (var0 == null || !ModList.get().isLoaded("mts")) {
         return MtsVehicleSpawnCompat.SpawnResult.error("Immersive Vehicles не загружен.");
      } else if (var2 != null && var3 != null && var2.length() <= 96 && var3.length() <= 64) {
         String[] var11 = var2.split(":", 2);
         if (var11.length != 2 || var11[0].isBlank() || var11[1].isBlank()) {
            return MtsVehicleSpawnCompat.SpawnResult.error("Некорректный ID техники.");
         } else if (!var2.contains("2b14") && !var11[1].contains("2b14")) {
            try {
               ItemVehicle var12 = (ItemVehicle)(Object)PackParser.getItem(var11[0], var11[1], var3);
               if (var12 == null && var3.equalsIgnoreCase("default")) {
                  var12 = (ItemVehicle)(Object)PackParser.getItem(var11[0], var11[1], "");
               } else if (var12 == null && var3.isEmpty()) {
                  var12 = (ItemVehicle)(Object)PackParser.getItem(var11[0], var11[1], "default");
               }

               if (var12 == null) {
                  return MtsVehicleSpawnCompat.SpawnResult.error("Техника не найдена в MTS-паках.");
               } else {
                  boolean var13 = false;
                  if (!var13 && !var0.hasPermissions(2)) {
                     int var14 = var1 != null
                        ? FLPVVehicleTerminalManager.parseRank(var1.minRank)
                        : FLPVLevels.getRequiredRankForVehicle(((JSONVehicle)var12.definition).systemName);
                     int var15 = FLPVLevels.getRankIndex(FLPVLevels.getLevel(var0.getUUID()));
                     if (var15 < var14) {
                        return MtsVehicleSpawnCompat.SpawnResult.error("Требуется звание: " + FLPVLevels.getRankNameForIndex(var14));
                     }
                  }

                  int var48 = (int)Math.floor(var4);
                  int var49 = (int)Math.floor(var8);
                  int var16 = (int)Math.floor(var6 + 0.5);
                  BlockPos var17 = null;
                  BlockState var18 = null;

                  for (int var19 = var16; var19 >= var16 - 2; var19--) {
                     BlockPos var20 = new BlockPos(var48, var19, var49);
                     BlockState var21 = var0.level().getBlockState(var20);
                     if (!var21.isAir() && !var21.liquid() && !var21.getCollisionShape(var0.level(), var20).isEmpty()) {
                        var17 = var20;
                        var18 = var21;
                        break;
                     }
                  }

                  if (var17 != null && var18 != null) {
                     int var50 = var17.getY();
                     String var51 = var48 + "_" + var49;
                     long var52 = System.currentTimeMillis();
                     Long var23 = SPAWN_PAD_LOCKS.get(var51);
                     if (var23 != null && var52 - var23 < 5000L) {
                        return MtsVehicleSpawnCompat.SpawnResult.blocked("Точка вызова занята другим вызовом, подождите 5 секунд.");
                     } else {
                        double var24 = ((JSONVehicle)var12.definition).general != null ? ((JSONVehicle)var12.definition).general.width : 2.5;
                        double var26 = ((JSONVehicle)var12.definition).general != null ? ((JSONVehicle)var12.definition).general.depth : 2.5;
                        double var28 = ((JSONVehicle)var12.definition).general != null ? ((JSONVehicle)var12.definition).general.height : 3.0;
                        double var30 = Math.max(0.75, var24 / 2.0) + 0.5;
                        double var32 = Math.max(0.75, var26 / 2.0) + 0.5;
                        int var34 = Math.max(1, (int)Math.ceil(var30));
                        int var35 = Math.max(1, (int)Math.ceil(var32));
                        int var36 = Math.max(2, (int)Math.ceil(var28));
                        if (var13 || var2.contains("2b14") || var11[1].contains("2b14")) {
                           AItemPart var37 = null;
                           if ((Object)PackParser.getItem("qmp_s", "2b14") instanceof AItemPart var39) {
                              var37 = var39;
                           }

                           if (var37 == null) {
                              for (AItemPack var40 : PackParser.getAllPackItems()) {
                                 if (var40 instanceof AItemPart var41
                                    && var41.definition != null
                                    && ((JSONPart)var41.definition).systemName != null
                                    && ((JSONPart)var41.definition).systemName.equalsIgnoreCase("2b14")) {
                                    var37 = var41;
                                    break;
                                 }
                              }
                           }

                           if (var37 != null) {
                              WrapperWorld var58 = WrapperWorld.getWrapperFor(var0.level());
                              WrapperPlayer var60 = WrapperPlayer.getWrapperFor(var0);
                              EntityPlacedPart var62 = new EntityPlacedPart(var58, var60, null);
                              var62.addPartFromStack(var37.getNewStack(null), var60, 0, true, false);
                              var62.position.set(var4, Math.max(var6, var50 + 1.0), var8);
                              var62.prevPosition.set(var62.position);
                              var62.orientation.setToAngles(new Point3D(0.0, var10 + 180.0, 0.0));
                              var62.prevOrientation.set(var62.orientation);
                              var58.spawnEntity(var62);
                              FLPVTeam var65 = FLPVTeams.teamOf(var0);
                              if (var65.isPlayable()) {
                                 FLPVServerEvents.VEHICLE_TEAMS.put(var62.uniqueUUID, var65);
                              }

                              return new MtsVehicleSpawnCompat.SpawnResult(true, "Миномёт 2Б14 установлен.");
                           }
                        }

                        if (!var13) {
                           String var53 = FLPVHangarLogic.padProblem(var0.serverLevel(), var0, var4, var6, var8, new double[]{var24, var28, var26}, var10);
                           if (var53 != null) {
                              return MtsVehicleSpawnCompat.SpawnResult.blocked(var53);
                           }
                        }

                        SPAWN_PAD_LOCKS.put(var51, var52);
                        WrapperWorld var54 = WrapperWorld.getWrapperFor(var0.level());
                        WrapperPlayer var55 = WrapperPlayer.getWrapperFor(var0);
                        IWrapperNBT var57 = null;
                        FLPVTeam var59 = FLPVTeams.teamOf(var0);
                        FLPVVehicleTerminalManager.VehicleConfig var61 = var1;
                        if (var1 == null) {
                           String var42 = var59 == FLPVTeam.BLUE ? "blue" : "red";
                           var61 = FLPVVehicleTerminalManager.getConfig(var42, var2, var3);
                        }

                        if (var61 != null && var61.savedNbt != null && !var61.savedNbt.isBlank()) {
                           try {
                              CompoundTag var63 = TagParser.parseTag(var61.savedNbt);
                              var63.remove("uniqueUUID");
                              var63.remove("UUID");
                              var57 = createNBTFromCompoundTag(var63);
                           } catch (Throwable var46) {
                              LogManager.getLogger("flpv").warn("Failed to parse saved vehicle NBT", var46);
                           }
                        }

                        EntityVehicleF_Physics var64 = new EntityVehicleF_Physics(var54, var55, var12, var57);
                        var64.position.set(var4, Math.max(var6, var50 + 1.35), var8);
                        var64.prevPosition.set(var64.position);
                        var64.orientation.setToAngles(new Point3D(0.0, var10, 0.0));
                        var64.prevOrientation.set(var64.orientation);
                        var64.motion.set(0.0, 0.0, 0.0);
                        var64.prevMotion.set(var64.motion);
                        var54.spawnEntity(var64);

                        try {
                           populateAllParts(var64, var55, var57);
                        } catch (Throwable var45) {
                           LogManager.getLogger("flpv").warn("Failed to post-add vehicle parts", var45);
                        }

                        if (var59.isPlayable()) {
                           FLPVServerEvents.VEHICLE_TEAMS.put(var64.uniqueUUID, var59);
                        }

                        try {
                           fillFuel(var64);
                        } catch (Throwable var44) {
                           LogManager.getLogger("flpv").warn("Failed to fill the tank of a spawned vehicle", var44);
                        }

                        return new MtsVehicleSpawnCompat.SpawnResult(true, "Техника вызвана.");
                     }
                  } else {
                     return MtsVehicleSpawnCompat.SpawnResult.blocked("Для вызова нужна твёрдая поверхность.");
                  }
               }
            } catch (Throwable var47) {
               LogManager.getLogger("flpv").error("Failed to spawn MTS vehicle {} / {}", var2, var3, var47);
               return MtsVehicleSpawnCompat.SpawnResult.error("Ошибка создания техники.");
            }
         } else {
            return spawnMortar(var0, var4, var6, var8, var10);
         }
      } else {
         return MtsVehicleSpawnCompat.SpawnResult.error("Некорректный ID техники.");
      }
   }

   public static void fillFuel(EntityVehicleF_Physics var0) {
      if (var0 != null) {
         if (var0.fuelTank != null) {
            String var1 = null;

            for (APart var3 : var0.allParts) {
               if (var3 instanceof PartEngine var4
                  && var4.definition != null
                  && ((JSONPart)var4.definition).engine != null
                  && ((JSONPart)var4.definition).engine.fuelType != null
                  && !((JSONPart)var4.definition).engine.fuelType.isEmpty()) {
                  var1 = ((JSONPart)var4.definition).engine.fuelType;
                  break;
               }
            }

            if (var1 == null || var1.isEmpty()) {
               var1 = "diesel";
            }

            String var11 = var0.fuelTank.getFluid();
            if (var11 != null && !var11.isEmpty() && !var11.equalsIgnoreCase(var1)) {
               try {
                  var0.fuelTank.drain(var0.fuelTank.getFluidLevel(), true);
               } catch (Throwable var10) {
               }
            }

            double var12 = var0.definition != null && ((JSONVehicle)var0.definition).motorized != null
               ? ((JSONVehicle)var0.definition).motorized.fuelCapacity
               : var0.fuelTank.getMaxLevel();
            double var5 = var0.fuelTank.getFluidLevel();
            double var7 = var12 - var5;
            if (var7 > 0.0) {
               String var9 = var0.fuelTank.getFluidMod();
               if (var9 == null || var9.isEmpty()) {
                  var9 = "mts";
               }

               var0.fuelTank.fill(var1, var9, var7, true);
               InterfaceManager.packetInterface.sendToAllClients(new PacketFluidTankChange(var0.fuelTank, var7));
            }
         }
      }
   }

   public static void populateAllParts(EntityVehicleF_Physics var0, WrapperPlayer var1) {
      populateAllParts(var0, var1, null);
   }

   public static void populateAllParts(EntityVehicleF_Physics var0, WrapperPlayer var1, IWrapperNBT var2) {
      if (var0 != null) {
         try {
            var0.addPartsPostAddition(var1, var2);
         } catch (Throwable var4) {
            LogManager.getLogger("flpv").warn("Failed to add parts post addition", var4);
         }
      }
   }

   public static MtsVehicleSpawnCompat.SpawnResult spawnMortar(ServerPlayer var0, double var1, double var3, double var5, float var7) {
      if (var0 != null && ModList.get().isLoaded("mts")) {
         try {
            int var8 = (int)Math.floor(var1);
            int var9 = (int)Math.floor(var5);
            int var10 = (int)Math.floor(var3 + 0.5);
            BlockPos var11 = null;

            for (int var12 = var10; var12 >= var10 - 2; var12--) {
               BlockPos var13 = new BlockPos(var8, var12, var9);
               BlockState var14 = var0.level().getBlockState(var13);
               if (!var14.isAir() && !var14.liquid() && !var14.getCollisionShape(var0.level(), var13).isEmpty()) {
                  var11 = var13;
                  break;
               }
            }

            int var20 = var11 != null ? var11.getY() : (int)Math.floor(var3);

            for (int var21 = 1; var21 <= 2; var21++) {
               BlockPos var23 = new BlockPos(var8, var20 + var21, var9);
               BlockState var15 = var0.level().getBlockState(var23);
               if (!var15.isAir() && !var15.getCollisionShape(var0.level(), var23).isEmpty()) {
                  return MtsVehicleSpawnCompat.SpawnResult.error("Недостаточно свободного места сверху для установки миномёта.");
               }
            }

            AItemPart var22 = null;
            if ((Object)PackParser.getItem("qmp_s", "2b14") instanceof AItemPart var25) {
               var22 = var25;
            }

            if (var22 == null) {
               for (AItemPack var16 : PackParser.getAllPackItems()) {
                  if (var16 instanceof AItemPart var17
                     && var17.definition != null
                     && ((JSONPart)var17.definition).systemName != null
                     && ((JSONPart)var17.definition).systemName.equalsIgnoreCase("2b14")) {
                     var22 = var17;
                     break;
                  }
               }
            }

            if (var22 != null) {
               WrapperWorld var27 = WrapperWorld.getWrapperFor(var0.level());
               WrapperPlayer var28 = WrapperPlayer.getWrapperFor(var0);
               EntityPlacedPart var29 = new EntityPlacedPart(var27, var28, null);
               var29.position.set(var1, var20 + 1.0, var5);
               var29.prevPosition.set(var29.position);
               var29.orientation.setToAngles(new Point3D(0.0, var7 + 180.0, 0.0));
               var29.prevOrientation.set(var29.orientation);
               var29.addPartFromStack(var22.getNewStack(null), var28, 0, true, false);
               var27.spawnEntity(var29);
               FLPVTeam var18 = FLPVTeams.teamOf(var0);
               if (var18.isPlayable()) {
                  FLPVServerEvents.VEHICLE_TEAMS.put(var29.uniqueUUID, var18);
               }

               return new MtsVehicleSpawnCompat.SpawnResult(true, "Миномёт 2Б14 установлен.");
            } else {
               return MtsVehicleSpawnCompat.SpawnResult.error("Деталь миномёта 2Б14 не найдена в MTS-паках.");
            }
         } catch (Throwable var19) {
            return MtsVehicleSpawnCompat.SpawnResult.error("Ошибка установки миномёта: " + var19.getMessage());
         }
      } else {
         return MtsVehicleSpawnCompat.SpawnResult.error("Immersive Vehicles не загружен.");
      }
   }

   private static PartSeat findFreeSeat(EntityVehicleF_Physics var0) {
      if (var0 != null && !var0.outOfHealth && var0.allParts != null) {
         for (APart var2 : var0.allParts) {
            if (var2 instanceof PartSeat var3) {
               boolean var4 = var3.placementDefinition != null && var3.placementDefinition.isController;
               if (var3.isValid && !var3.outOfHealth && var3.isActiveVar.isActive && var3.rider == null && !var4) {
                  return var3;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static CompoundTag getCompoundTagFromNBT(IWrapperNBT var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Field var1 = var0.getClass().getDeclaredField("tag");
            var1.setAccessible(true);
            return (CompoundTag)var1.get(var0);
         } catch (Throwable var2) {
            return null;
         }
      }
   }

   public static IWrapperNBT createNBTFromCompoundTag(CompoundTag var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Constructor var1 = Class.forName("mcinterface1201.WrapperNBT").getDeclaredConstructor(CompoundTag.class);
            var1.setAccessible(true);
            return (IWrapperNBT)var1.newInstance(var0);
         } catch (Throwable var2) {
            return null;
         }
      }
   }

   public static enum MountResult {
      NOT_IN_MTS_VEHICLE,
      MOUNTED,
      FULL,
      FAILED;
   }

   public record SpawnResult(boolean success, String message, boolean blocked) {
      public SpawnResult(boolean var1, String var2) {
         this(var1, var2, false);
      }

      private static MtsVehicleSpawnCompat.SpawnResult error(String var0) {
         return new MtsVehicleSpawnCompat.SpawnResult(false, var0, false);
      }

      private static MtsVehicleSpawnCompat.SpawnResult blocked(String var0) {
         return new MtsVehicleSpawnCompat.SpawnResult(false, var0, true);
      }
   }
}
