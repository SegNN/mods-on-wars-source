package com.flpv.compat;

import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVSupplySyncPacket;
import com.flpv.network.FLPVVehicleResupplyResultPacket;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVServerPoints;
import com.flpv.server.FLPVSupply;
import com.flpv.server.FLPVTeams;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.items.components.AItemPack;
import minecrafttransportsimulator.items.instances.ItemBullet;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packets.instances.PacketFluidTankChange;
import minecrafttransportsimulator.packets.instances.PacketPartGun;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVVehicleResupplyCompat {
   public static final Map<UUID, FLPVVehicleResupplyCompat.ActiveResupply> ACTIVE_RESUPPLIES = new ConcurrentHashMap<>();

   private FLPVVehicleResupplyCompat() {
   }

   public static EntityVehicleF_Physics getPlayerVehicle(Player var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            AEntityB_Existing var1 = WrapperEntity.getWrapperFor(var0).getEntityRiding();
            if (var1 instanceof APart var4) {
               return var4.vehicleOn;
            }

            if (var1 instanceof EntityVehicleF_Physics var2) {
               return var2;
            }
         } catch (Throwable var3) {
         }

         return null;
      }
   }

   public static VehicleStatus getStatus(EntityVehicleF_Physics var0) {
      if (var0 == null) {
         return null;
      } else {
         int var1 = var0.definition != null && ((JSONVehicle)var0.definition).motorized != null
            ? ((JSONVehicle)var0.definition).motorized.fuelCapacity
            : (var0.fuelTank != null ? var0.fuelTank.getMaxLevel() : 10000);
         int var2 = var0.fuelTank != null ? (int)Math.round(var0.fuelTank.getFluidLevel()) : 0;
         int var3 = var1 > 0 ? Math.max(0, Math.min(100, (int)Math.round((double)var2 / var1 * 100.0))) : 100;
         int var4 = 0;
         int var5 = 0;
         int var6 = 0;
         int var7 = 0;
         boolean var8 = false;
         boolean var9 = false;
         if (var0.allParts != null) {
            for (APart var11 : var0.allParts) {
               if (var11 instanceof PartGun var12 && var12.definition != null && ((JSONPart)var12.definition).gun != null) {
                  int var13 = getEffectiveGunCapacity(var0, var12);
                  if (var13 > 0) {
                     int var14 = Math.min(var13, Math.max(0, getLoadedBulletCount(var12)));
                     if (isSpecialWeapon(var12)) {
                        var9 = true;
                        var7 += var13;
                        var6 += var14;
                     } else {
                        var8 = true;
                        var5 += var13;
                        var4 += var14;
                     }
                  }
               }
            }
         }

         int var15 = var8 && var5 > 0 ? Math.max(0, Math.min(100, (int)Math.round((double)var4 / var5 * 100.0))) : 100;
         int var16 = var9 && var7 > 0 ? Math.max(0, Math.min(100, (int)Math.round((double)var6 / var7 * 100.0))) : 100;
         int var17 = 1 + (var8 ? 1 : 0) + (var9 ? 1 : 0);
         int var18 = (var3 + (var8 ? var15 : 0) + (var9 ? var16 : 0)) / var17;
         String var19 = "Техника";
         if (var0.subDefinition != null && var0.subDefinition.name != null && !var0.subDefinition.name.isBlank()) {
            var19 = var0.subDefinition.name;
         } else if (var0.definition != null && ((JSONVehicle)var0.definition).systemName != null) {
            var19 = ((JSONVehicle)var0.definition).systemName;
         }

         return new VehicleStatus(var0.uniqueUUID, var19, var2, var1, var3, var4, var5, var15, var8, var6, var7, var16, var9, var18);
      }
   }

   public static int getEffectiveGunCapacity(EntityVehicleF_Physics var0, PartGun var1) {
      if (var1 != null && var1.definition != null && ((JSONPart)var1.definition).gun != null) {
         int var2 = ((JSONPart)var1.definition).gun.capacity;
         if (var0 != null) {
            String var3 = "";
            if (var0.subDefinition != null && var0.subDefinition.name != null) {
               var3 = var0.subDefinition.name.toLowerCase(Locale.ROOT);
            } else if (var0.definition != null && ((JSONVehicle)var0.definition).systemName != null) {
               var3 = ((JSONVehicle)var0.definition).systemName.toLowerCase(Locale.ROOT);
            }

            double var4 = ((JSONPart)var1.definition).gun.diameter;
            String var6 = ((JSONPart)var1.definition).systemName != null ? ((JSONPart)var1.definition).systemName.toLowerCase(Locale.ROOT) : "";
            if ((var3.contains("bmd") || var3.contains("бмд"))
               && (Math.abs(var4 - 30.0) < 1.0 || var6.contains("30mm") || var6.contains("2a72") || var6.contains("2a42"))) {
               return 450;
            }
         }

         return var2 > 0 ? var2 : 1;
      } else {
         return 0;
      }
   }

   public static boolean isSpecialWeapon(PartGun var0) {
      if (var0.definition != null && ((JSONPart)var0.definition).gun != null) {
         double var1 = ((JSONPart)var0.definition).gun.diameter;
         String var3 = ((JSONPart)var0.definition).systemName != null ? ((JSONPart)var0.definition).systemName.toLowerCase(Locale.ROOT) : "";
         return var1 >= 35.0
            || var3.contains("rocket")
            || var3.contains("missile")
            || var3.contains("bomb")
            || var3.contains("pylon")
            || var3.contains("hellfire")
            || var3.contains("ataka")
            || var3.contains("s8")
            || var3.contains("s13")
            || var3.contains("fab")
            || var3.contains("turr");
      } else {
         return false;
      }
   }

   private static int getLoadedBulletCount(PartGun var0) {
      try {
         Field var1 = PartGun.class.getDeclaredField("loadedBulletCount");
         var1.setAccessible(true);
         return (Integer)var1.get(var0);
      } catch (Throwable var9) {
         try {
            Field var2 = PartGun.class.getDeclaredField("loadedBulletCounts");
            var2.setAccessible(true);
            List<Integer> var3 = (List<Integer>)var2.get(var0);
            if (var3 != null) {
               int var4 = 0;

               for (int var6 : var3) {
                  var4 += var6;
               }

               return var4;
            }
         } catch (Throwable var8) {
         }

         try {
            return var0.lastLoadedBullet != null ? ((JSONPart)var0.definition).gun.capacity : 0;
         } catch (Throwable var7) {
            return 0;
         }
      }
   }

   public static FLPVVehicleResupplyCompat.CostBreakdown calculateCost(VehicleStatus var0, int var1, int var2, int var3) {
      if (var0 == null) {
         return new FLPVVehicleResupplyCompat.CostBreakdown(0, 0, 0, 0);
      } else {
         int var4 = Math.max(0, (int)Math.round(var1 / 100.0 * var0.fuelMax - var0.fuelCurrent));
         int var5 = var4 > 0 ? Math.max(1, var4 / 150) : 0;
         int var6 = var0.hasMainAmmo ? Math.max(0, (int)Math.round(var2 / 100.0 * var0.mainAmmoMax - var0.mainAmmoCurrent)) : 0;
         int var7 = var6 > 0 ? Math.max(1, (int)Math.ceil(var6 / 45.0)) : 0;
         int var8 = var0.hasSpecialAmmo ? Math.max(0, (int)Math.round(var3 / 100.0 * var0.specialAmmoMax - var0.specialAmmoCurrent)) : 0;
         int var9 = var8 > 0 ? (int)Math.ceil(var8 * 8.0 / 3.0) : 0;
         int var10 = var5 + var7 + var9;
         return new FLPVVehicleResupplyCompat.CostBreakdown(var5, var7, var9, var10);
      }
   }

   public static String getZoneKeyForPos(double var0, double var2) {
      for (MapBase var5 : FLPVBases.all()) {
         if (var0 >= var5.minX() && var0 <= var5.maxX() && var2 >= var5.minZ() && var2 <= var5.maxZ()) {
            return "BASE_" + (var5.team() == MapBase.Team.RED ? "RED" : "BLUE");
         }
      }

      for (CapturePoint var17 : FLPVServerPoints.all()) {
         double var6 = var0 - var17.x();
         double var8 = var2 - var17.z();
         if (var6 * var6 + var8 * var8 <= var17.radius() * var17.radius()) {
            return "P_" + Character.toUpperCase(var17.letter());
         }
      }

      double var16 = Double.POSITIVE_INFINITY;
      String var18 = "BASE_RED";

      for (MapBase var20 : FLPVBases.all()) {
         double var9 = var0 - var20.centerX();
         double var11 = var2 - var20.centerZ();
         double var13 = var9 * var9 + var11 * var11;
         if (var13 < var16) {
            var16 = var13;
            var18 = "BASE_" + (var20.team() == MapBase.Team.RED ? "RED" : "BLUE");
         }
      }

      for (CapturePoint var21 : FLPVServerPoints.all()) {
         double var22 = var0 - var21.x();
         double var23 = var2 - var21.z();
         double var24 = var22 * var22 + var23 * var23;
         if (var24 < var16) {
            var16 = var24;
            var18 = "P_" + Character.toUpperCase(var21.letter());
         }
      }

      return var18;
   }

   public static FLPVVehicleResupplyCompat.ResupplyResult startResupply(ServerPlayer var0, UUID var1, int var2, int var3, int var4) {
      if (var0 == null) {
         return new FLPVVehicleResupplyCompat.ResupplyResult(false, false, 0, "Игрок не найден.", null);
      } else {
         EntityVehicleF_Physics var5 = getPlayerVehicle(var0);
         if (var5 != null && (var1 == null || var1.equals(var5.uniqueUUID))) {
            if (var5.outOfHealth) {
               return new FLPVVehicleResupplyCompat.ResupplyResult(false, false, 0, "Техника уничтожена и не подлежит обслуживанию.", null);
            } else {
               FLPVBuild.PlacedStructureState var6 = null;
               synchronized (FLPVBuild.PLACED) {
                  for (FLPVBuild.PlacedStructureState var9 : FLPVBuild.PLACED) {
                     if (var9.structure == FLPVStructures.AMMO && var9.complete()) {
                        FLPVTeam var10 = FLPVTeams.teamOf(var0);
                        if (var9.team == null || !var9.team.isPlayable() || var9.team == var10) {
                           double var11 = var5.position.x - var9.x;
                           double var13 = var5.position.y - var9.y;
                           double var15 = var5.position.z - var9.z;
                           if (var11 * var11 + var13 * var13 + var15 * var15 <= 400.0) {
                              var6 = var9;
                              break;
                           }
                        }
                     }
                  }
               }

               if (var6 == null) {
                  return new FLPVVehicleResupplyCompat.ResupplyResult(false, false, 0, "Техника должна находиться рядом с пунктом боепитания (до 20м).", null);
               } else {
                  String var22 = getZoneKeyForPos(var6.x, var6.z);
                  VehicleStatus var23 = getStatus(var5);
                  FLPVVehicleResupplyCompat.CostBreakdown var24 = calculateCost(var23, var2, var3, var4);
                  if (var24.totalMS <= 0) {
                     return new FLPVVehicleResupplyCompat.ResupplyResult(true, false, 0, "Техника уже полностью укомплектована по выбранным параметрам.", var23);
                  } else {
                     int var25 = FLPVSupply.get(var22);
                     if (var25 < var24.totalMS && !var0.isCreative()) {
                        return new FLPVVehicleResupplyCompat.ResupplyResult(
                           false, false, 0, "Недостаточно Supplies точки (требуется " + var24.totalMS + " MS, доступно " + var25 + " MS).", var23
                        );
                     } else if (ACTIVE_RESUPPLIES.containsKey(var5.uniqueUUID)) {
                        return new FLPVVehicleResupplyCompat.ResupplyResult(false, false, 0, "Техника уже проходит обслуживание.", var23);
                     } else {
                        double var26 = var23.fuelMax > 0 ? (var2 - var23.fuelPct) / 100.0 : 0.0;
                        double var27 = var23.hasMainAmmo && var23.mainAmmoMax > 0 ? (var3 - var23.mainAmmoPct) / 100.0 : 0.0;
                        double var28 = var23.hasSpecialAmmo && var23.specialAmmoMax > 0 ? (var4 - var23.specialAmmoPct) / 100.0 : 0.0;
                        double var17 = 0.0;
                        int var19 = 1 + (var23.hasMainAmmo ? 1 : 0) + (var23.hasSpecialAmmo ? 1 : 0);
                        var17 = (Math.max(0.0, var26) + Math.max(0.0, var27) + Math.max(0.0, var28)) / var19;
                        int var20 = (int)Math.round(20.0 + 580.0 * Math.max(0.0, Math.min(1.0, var17)));
                        ACTIVE_RESUPPLIES.put(
                           var5.uniqueUUID,
                           new FLPVVehicleResupplyCompat.ActiveResupply(var0.getUUID(), var5.uniqueUUID, var22, var2, var3, var4, var24.totalMS, var20)
                        );
                        return new FLPVVehicleResupplyCompat.ResupplyResult(true, true, var20, "Начало обслуживания...", var23);
                     }
                  }
               }
            }
         } else {
            return new FLPVVehicleResupplyCompat.ResupplyResult(false, false, 0, "Вы не находитесь в указанной технике.", null);
         }
      }
   }

   public static void tickResupplies(MinecraftServer var0) {
      if (var0 != null && !ACTIVE_RESUPPLIES.isEmpty()) {
         for (FLPVVehicleResupplyCompat.ActiveResupply var2 : ACTIVE_RESUPPLIES.values()) {
            ServerPlayer var3 = var0.getPlayerList().getPlayer(var2.playerId);
            EntityVehicleF_Physics var4 = null;
            if (var3 != null) {
               var4 = getPlayerVehicle(var3);
            }

            if (var3 != null && var4 != null && var4.uniqueUUID.equals(var2.vehicleId) && !var4.outOfHealth) {
               boolean var5 = false;
               synchronized (FLPVBuild.PLACED) {
                  for (FLPVBuild.PlacedStructureState var8 : FLPVBuild.PLACED) {
                     if (var8.structure == FLPVStructures.AMMO && var8.complete()) {
                        double var9 = var4.position.x - var8.x;
                        double var11 = var4.position.y - var8.y;
                        double var13 = var4.position.z - var8.z;
                        if (var9 * var9 + var11 * var11 + var13 * var13 <= 400.0) {
                           var5 = true;
                           break;
                        }
                     }
                  }
               }

               if (!var5) {
                  ACTIVE_RESUPPLIES.remove(var2.vehicleId);
                  FLPVNetwork.CHANNEL
                     .send(
                        PacketDistributor.PLAYER.with(() -> var3),
                        new FLPVVehicleResupplyResultPacket(false, false, 0, "Обслуживание прервано (техника отъехала от пункта боепитания).", 0, 0, 0, 100)
                     );
               } else {
                  var2.elapsedTicks++;
                  if (var2.elapsedTicks >= var2.totalTicks) {
                     VehicleStatus var21 = getStatus(var4);
                     int var22 = FLPVSupply.get(var2.zoneKey);
                     if (var22 < var2.costMS && !var3.isCreative()) {
                        ACTIVE_RESUPPLIES.remove(var2.vehicleId);
                        FLPVNetwork.CHANNEL
                           .send(
                              PacketDistributor.PLAYER.with(() -> var3),
                              new FLPVVehicleResupplyResultPacket(
                                 false,
                                 false,
                                 0,
                                 "Обслуживание отменено (недостаточно Supplies точки).",
                                 var21.fuelPct,
                                 var21.mainAmmoPct,
                                 var21.specialAmmoPct,
                                 var21.overallReadinessPct
                              )
                           );
                     } else {
                        if (!var3.isCreative()) {
                           FLPVSupply.spend(var2.zoneKey, var2.costMS);
                           FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplySyncPacket(FLPVSupply.snapshot()));
                        }

                        double var23 = var2.targetFuelPct / 100.0 * var21.fuelMax;
                        double var10 = Math.max(0.0, var23 - (var4.fuelTank != null ? var4.fuelTank.getFluidLevel() : 0.0));
                        if (var10 > 0.0 && var4.fuelTank != null) {
                           String var12 = var4.fuelTank.getFluid();
                           String var26 = var4.fuelTank.getFluidMod();
                           if (var12 == null || var12.isBlank()) {
                              var12 = "lava";
                           }

                           if (var26 == null || var26.isBlank()) {
                              var26 = "mts";
                           }

                           var4.fuelTank.fill(var12, var26, var10, true);
                           InterfaceManager.packetInterface.sendToAllClients(new PacketFluidTankChange(var4.fuelTank, var10));
                        }

                        if (var4.allParts != null) {
                           for (APart var27 : var4.allParts) {
                              if (var27 instanceof PartGun var14 && var14.definition != null && ((JSONPart)var14.definition).gun != null) {
                                 int var15 = getEffectiveGunCapacity(var4, var14);
                                 if (var15 <= 0) {
                                    var15 = 1;
                                 }

                                 boolean var16 = isSpecialWeapon(var14);
                                 int var17 = var16 ? var2.targetSpecPct : var2.targetMainPct;
                                 if (var17 > 0) {
                                    int var18 = (int)Math.round(var17 / 100.0 * var15);
                                    if (((JSONPart)var14.definition).gun.diameter >= 70.0) {
                                       var18 = Math.max(8, var18);
                                    } else if (((JSONPart)var14.definition).gun.diameter >= 35.0) {
                                       var18 = Math.max(8, var18);
                                    } else {
                                       var18 = Math.max(1, var18);
                                    }

                                    var18 = Math.min(var15, var18);
                                    ItemBullet var19 = var14.lastLoadedBullet != null ? var14.lastLoadedBullet : findMatchingBullet(var14);
                                    if (var19 != null && var18 > 0) {
                                       instantlyLoadGun(var14, var19, var18);
                                    }
                                 }
                              }
                           }
                        }

                        ACTIVE_RESUPPLIES.remove(var2.vehicleId);
                        VehicleStatus var25 = getStatus(var4);
                        FLPVNetwork.CHANNEL
                           .send(
                              PacketDistributor.PLAYER.with(() -> var3),
                              new FLPVVehicleResupplyResultPacket(
                                 true,
                                 false,
                                 0,
                                 "Обслуживание техники успешно завершено! Списано: " + var2.costMS + " MS.",
                                 var25.fuelPct,
                                 var25.mainAmmoPct,
                                 var25.specialAmmoPct,
                                 var25.overallReadinessPct
                              )
                           );
                     }
                  }
               }
            } else {
               ACTIVE_RESUPPLIES.remove(var2.vehicleId);
               if (var3 != null) {
                  FLPVNetwork.CHANNEL
                     .send(
                        PacketDistributor.PLAYER.with(() -> var3),
                        new FLPVVehicleResupplyResultPacket(false, false, 0, "Обслуживание прервано (вы покинули технику).", 0, 0, 0, 100)
                     );
               }
            }
         }
      }
   }

   public static void instantlyLoadGun(PartGun var0, ItemBullet var1, int var2) {
      if (var0 != null && var1 != null && var2 > 0) {
         try {
            Field var3 = PartGun.class.getDeclaredField("loadedBullets");
            var3.setAccessible(true);
            List var4 = (List)var3.get(var0);
            Field var5 = PartGun.class.getDeclaredField("loadedBulletCounts");
            var5.setAccessible(true);
            List var6 = (List)var5.get(var0);
            Field var7 = PartGun.class.getDeclaredField("reloadingBullets");
            var7.setAccessible(true);
            List var8 = (List)var7.get(var0);
            Field var9 = PartGun.class.getDeclaredField("reloadingBulletCounts");
            var9.setAccessible(true);
            List var10 = (List)var9.get(var0);
            var0.clearBullets();
            var8.clear();
            var10.clear();
            Field var11 = PartGun.class.getDeclaredField("reloadingBulletCount");
            var11.setAccessible(true);
            var11.set(var0, 0);
            var0.isReloading = false;
            Field var12 = PartGun.class.getDeclaredField("reloadStartTimeRemaining");
            var12.setAccessible(true);
            var12.set(var0, 0);
            Field var13 = PartGun.class.getDeclaredField("reloadMainTimeRemaining");
            var13.setAccessible(true);
            var13.set(var0, 0);
            Field var14 = PartGun.class.getDeclaredField("reloadEndTimeRemaining");
            var14.setAccessible(true);
            var14.set(var0, 0);
            var4.add(var1);
            var6.add(var2);
            Field var15 = PartGun.class.getDeclaredField("loadedBulletCount");
            var15.setAccessible(true);
            var15.set(var0, var2);
            var0.lastLoadedBullet = var1;
            if (!var0.world.isClient()) {
               InterfaceManager.packetInterface.sendToAllClients(new PacketPartGun(var0, var1, var2));
            }
         } catch (Throwable var16) {
            var16.printStackTrace();
         }
      }
   }

   public static void clientSyncVehicleGuns(UUID var0, int var1, int var2) {
      if (FMLEnvironment.dist.isClient()) {
         FLPVVehicleResupplyCompat.ClientImpl.clientSyncVehicleGuns(var0, var1, var2);
      }
   }

   private static ItemBullet findMatchingBullet(PartGun var0) {
      if (var0 != null && var0.definition != null && ((JSONPart)var0.definition).gun != null) {
         try {
            for (AItemPack var2 : PackParser.getAllPackItems()) {
               if (var2 instanceof ItemBullet var3
                  && var3.definition != null
                  && ((JSONBullet)var3.definition).bullet != null
                  && ((JSONBullet)var3.definition).bullet.diameter == ((JSONPart)var0.definition).gun.diameter
                  && ((JSONBullet)var3.definition).bullet.caseLength >= ((JSONPart)var0.definition).gun.minCaseLength
                  && ((JSONBullet)var3.definition).bullet.caseLength <= ((JSONPart)var0.definition).gun.maxCaseLength) {
                  return var3;
               }
            }
         } catch (Throwable var4) {
         }

         return null;
      } else {
         return null;
      }
   }

   public static class ActiveResupply {
      public final UUID playerId;
      public final UUID vehicleId;
      public final String zoneKey;
      public final int targetFuelPct;
      public final int targetMainPct;
      public final int targetSpecPct;
      public final int costMS;
      public final int totalTicks;
      public int elapsedTicks;

      public ActiveResupply(UUID var1, UUID var2, String var3, int var4, int var5, int var6, int var7, int var8) {
         this.playerId = var1;
         this.vehicleId = var2;
         this.zoneKey = var3;
         this.targetFuelPct = var4;
         this.targetMainPct = var5;
         this.targetSpecPct = var6;
         this.costMS = var7;
         this.totalTicks = var8;
         this.elapsedTicks = 0;
      }
   }

   private static class ClientImpl {
      private static void clientSyncVehicleGuns(UUID var0, int var1, int var2) {
         Minecraft var3 = Minecraft.getInstance();
         if (var3.player != null) {
            EntityVehicleF_Physics var4 = FLPVVehicleResupplyCompat.getPlayerVehicle(var3.player);
            if (var4 != null && var4.uniqueUUID.equals(var0)) {
               if (var4.allParts != null) {
                  for (APart var6 : var4.allParts) {
                     if (var6 instanceof PartGun var7 && var7.definition != null && ((JSONPart)var7.definition).gun != null) {
                        int var8 = FLPVVehicleResupplyCompat.getEffectiveGunCapacity(var4, var7);
                        if (var8 <= 0) {
                           var8 = 1;
                        }

                        boolean var9 = FLPVVehicleResupplyCompat.isSpecialWeapon(var7);
                        int var10 = var9 ? var2 : var1;
                        if (var10 > 0) {
                           int var11 = (int)Math.round(var10 / 100.0 * var8);
                           if (((JSONPart)var7.definition).gun.diameter >= 70.0) {
                              var11 = Math.max(8, var11);
                           } else if (((JSONPart)var7.definition).gun.diameter >= 35.0) {
                              var11 = Math.max(8, var11);
                           } else {
                              var11 = Math.max(1, var11);
                           }

                           var11 = Math.min(var8, var11);
                           ItemBullet var12 = var7.lastLoadedBullet != null ? var7.lastLoadedBullet : FLPVVehicleResupplyCompat.findMatchingBullet(var7);
                           if (var12 != null && var11 > 0) {
                              FLPVVehicleResupplyCompat.instantlyLoadGun(var7, var12, var11);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public record CostBreakdown(int fuelMS, int mainAmmoMS, int specialAmmoMS, int totalMS) {
   }

   public record ResupplyResult(boolean success, boolean started, int durationTicks, String message, VehicleStatus updatedStatus) {
   }
}
