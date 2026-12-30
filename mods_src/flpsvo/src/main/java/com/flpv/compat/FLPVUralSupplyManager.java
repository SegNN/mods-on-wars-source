package com.flpv.compat;

import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.SupplyPoint;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVSupplySyncPacket;
import com.flpv.network.FLPVUralSupplySyncPacket;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVServerPoints;
import com.flpv.server.FLPVServerSupplyPoints;
import com.flpv.server.FLPVSupply;
import com.flpv.server.FLPVTeams;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVUralSupplyManager {
   public static final int MAX_URAL_SUPPLY = 750;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<UUID, Integer> VEHICLE_SUPPLY = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVUralSupplyManager.ActiveSupplyOp> ACTIVE_OPERATIONS = new ConcurrentHashMap<>();
   private static Path storagePath = null;

   private FLPVUralSupplyManager() {
   }

   public static synchronized void init(MinecraftServer var0) {
      try {
         Path var1 = var0.getWorldPath(LevelResource.ROOT).resolve("flpv_data");
         if (!Files.exists(var1)) {
            Files.createDirectories(var1);
         }

         storagePath = var1.resolve("ural_supplies.json");
         if (Files.exists(storagePath)) {
            try (BufferedReader var2 = Files.newBufferedReader(storagePath, StandardCharsets.UTF_8)) {
               Map<String, Integer> var3 = GSON.fromJson(var2, (new TypeToken<Map<String, Integer>>() {}).getType());
               if (var3 != null) {
                  VEHICLE_SUPPLY.clear();
                  var3.forEach((var0x, var1x) -> {
                     try {
                        VEHICLE_SUPPLY.put(UUID.fromString(var0x), var1x);
                     } catch (Exception var3x) {
                     }
                  });
               }
            }
         }
      } catch (Exception var7) {
         var7.printStackTrace();
      }
   }

   public static synchronized void save() {
      if (storagePath != null) {
         try {
            ConcurrentHashMap var0 = new ConcurrentHashMap();
            VEHICLE_SUPPLY.forEach((var1x, var2) -> var0.put(var1x.toString(), var2));

            try (BufferedWriter var1 = Files.newBufferedWriter(storagePath, StandardCharsets.UTF_8)) {
               GSON.toJson(var0, var1);
            }
         } catch (Exception var6) {
            var6.printStackTrace();
         }
      }
   }

   public static int getVehicleSupply(UUID var0) {
      return var0 == null ? 0 : VEHICLE_SUPPLY.getOrDefault(var0, 0);
   }

   public static void setVehicleSupply(UUID var0, int var1) {
      if (var0 != null) {
         int var2 = Math.max(0, Math.min(750, var1));
         VEHICLE_SUPPLY.put(var0, var2);
         save();
      }
   }

   public static boolean isUralPexDriver(Player var0) {
      if (var0 == null) {
         return false;
      } else {
         try {
            EntityVehicleF_Physics var1 = FLPVVehicleResupplyCompat.getPlayerVehicle(var0);
            if (var1 == null || var1.definition == null) {
               return false;
            }

            String var2 = (((JSONVehicle)var1.definition).systemName + " " + (var1.subDefinition != null ? var1.subDefinition.name : ""))
               .toLowerCase(Locale.ROOT);
            if (!var2.contains("ural") && !var2.contains("4320") && !var2.contains("урал")) {
               return false;
            }

            boolean var3 = false;
            if (var1.allParts != null) {
               for (APart var5 : var1.allParts) {
                  if (var5 != null && var5.definition != null) {
                     String var6 = (((JSONPart)var5.definition).systemName + " " + (var5.subDefinition != null ? var5.subDefinition.name : ""))
                        .toLowerCase(Locale.ROOT);
                     if (var6.contains("kuzov_pex") || var6.contains("pex")) {
                        var3 = true;
                        break;
                     }
                  }
               }
            }

            if (!var3) {
               return false;
            }

            if (WrapperEntity.getWrapperFor(var0).getEntityRiding() instanceof APart var9) {
               if (var9.placementDefinition != null && var9.placementDefinition.isController) {
                  return true;
               }

               return var1.allParts.indexOf(var9) == 0;
            }
         } catch (Throwable var7) {
         }

         return false;
      }
   }

   public static String getNearestPointKey(Player var0) {
      if (var0 == null) {
         return null;
      } else {
         double var1 = var0.getX();
         double var3 = var0.getZ();

         for (MapBase var6 : FLPVBases.all()) {
            if (var1 >= var6.minX() - 15.0 && var1 <= var6.maxX() + 15.0 && var3 >= var6.minZ() - 15.0 && var3 <= var6.maxZ() + 15.0) {
               return "BASE_" + (var6.team() == MapBase.Team.RED ? "RED" : "BLUE");
            }
         }

         for (SupplyPoint var15 : FLPVServerSupplyPoints.all()) {
            double var7 = var1 - var15.x();
            double var9 = var3 - var15.z();
            double var11 = var15.radius() + 15.0;
            if (var7 * var7 + var9 * var9 <= var11 * var11) {
               return "SP_" + Character.toUpperCase(var15.letter());
            }
         }

         for (CapturePoint var16 : FLPVServerPoints.all()) {
            double var17 = var1 - var16.x();
            double var18 = var3 - var16.z();
            double var19 = var16.radius() + 15.0;
            if (var17 * var17 + var18 * var18 <= var19 * var19) {
               return "P_" + Character.toUpperCase(var16.letter());
            }
         }

         return null;
      }
   }

   public static void handleSupplyAction(ServerPlayer var0, int var1, boolean var2) {
      if (var0 != null) {
         EntityVehicleF_Physics var3 = FLPVVehicleResupplyCompat.getPlayerVehicle(var0);
         if (var3 != null && isUralPexDriver(var0)) {
            UUID var4 = var3.uniqueUUID;
            if (var1 <= 0) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVUralSupplySyncPacket(getVehicleSupply(var4)));
            } else if (ACTIVE_OPERATIONS.containsKey(var0.getUUID())) {
               var0.sendSystemMessage(Component.literal("§cОперация снабжения уже выполняется!"));
            } else {
               String var5 = getNearestPointKey(var0);
               if (var5 == null) {
                  var0.sendSystemMessage(Component.literal("§cВы находитесь вне зоны действия точки снабжения!"));
               } else {
                  FLPVTeam var6 = FLPVTeams.teamOf(var0);
                  if (var5.equals("BASE_RED") && var6 != FLPVTeam.RED) {
                     var0.sendSystemMessage(Component.literal("§cВы не можете взаимодействовать со снабжением базы противника!"));
                  } else if (var5.equals("BASE_BLUE") && var6 != FLPVTeam.BLUE) {
                     var0.sendSystemMessage(Component.literal("§cВы не можете взаимодействовать со снабжением базы противника!"));
                  } else {
                     int var7 = getPointStock(var5);
                     int var8 = getVehicleSupply(var4);
                     int var9 = 0;
                     if (var2) {
                        if (var7 <= 0) {
                           var0.sendSystemMessage(Component.literal("§cУ данной точки нет доступного саплая для загрузки (0 MS)!"));
                           return;
                        }

                        int var10 = Math.min(var1, Math.min(var7, 750 - var8));
                        if (var10 <= 0) {
                           var0.sendSystemMessage(Component.literal("§cКузов грузовика полон (макс. 750 MS)!"));
                           return;
                        }

                        var9 = var10;
                     } else {
                        if (var8 <= 0) {
                           var0.sendSystemMessage(Component.literal("§cКузов грузовика пуст (0 MS)!"));
                           return;
                        }

                        var9 = Math.min(var1, var8);
                     }

                     int var15 = Math.max(1, Math.min(10, Math.round(var9 / 750.0F * 10.0F)));
                     long var11 = System.currentTimeMillis() + var15 * 1000L;
                     ACTIVE_OPERATIONS.put(var0.getUUID(), new FLPVUralSupplyManager.ActiveSupplyOp(var0.getUUID(), var4, var5, var9, var2, var11));
                     String var13 = var2 ? "Загрузка в кузов" : "Разгрузка из кузова";
                     var0.sendSystemMessage(Component.literal("§6" + var13 + " (" + var9 + " MS)... Время: " + var15 + " сек."));
                  }
               }
            }
         }
      }
   }

   public static int getPointStock(String var0) {
      if (var0 == null) {
         return 0;
      } else {
         return var0.startsWith("SP_") && var0.length() >= 4 ? FLPVServerSupplyPoints.getSupply(var0.charAt(3)) : FLPVSupply.get(var0);
      }
   }

   public static boolean takePointStock(String var0, int var1) {
      if (var0 != null && var1 > 0) {
         return var0.startsWith("SP_") && var0.length() >= 4 ? FLPVServerSupplyPoints.takeSupply(var0.charAt(3), var1) : FLPVSupply.take(var0, var1);
      } else {
         return false;
      }
   }

   public static void addPointStock(String var0, int var1) {
      if (var0 != null && var1 > 0) {
         if (var0.startsWith("SP_") && var0.length() >= 4) {
            FLPVServerSupplyPoints.addSupply(var0.charAt(3), var1);
         } else {
            FLPVSupply.add(var0, var1);
         }
      }
   }

   public static void cancelOperation(UUID var0) {
      if (var0 != null) {
         ACTIVE_OPERATIONS.remove(var0);
      }
   }

   public static void tickServerOps(MinecraftServer var0) {
      if (var0 != null && !ACTIVE_OPERATIONS.isEmpty()) {
         long var1 = System.currentTimeMillis();
         ACTIVE_OPERATIONS.entrySet().removeIf(var3 -> {
            FLPVUralSupplyManager.ActiveSupplyOp var4 = var3.getValue();
            ServerPlayer var5 = var0.getPlayerList().getPlayer(var4.playerUuid());
            if (var5 != null && var5.isAlive()) {
               EntityVehicleF_Physics var6 = FLPVVehicleResupplyCompat.getPlayerVehicle(var5);
               if (var6 != null && var6.isValid && var6.uniqueUUID.equals(var4.vehicleUuid())) {
                  String var7 = getNearestPointKey(var5);
                  if (var7 == null || !var7.equals(var4.pointKey())) {
                     var5.sendSystemMessage(Component.literal("§cОперация снабжения отменена (грузовик покинул зону точки)!"));
                     return true;
                  } else if (var6.velocity > 0.3) {
                     var5.sendSystemMessage(Component.literal("§cОперация снабжения отменена (грузовик в движении, остановитесь)!"));
                     return true;
                  } else if (var1 >= var4.endTimeMs()) {
                     completeOperation(var5, var4);
                     return true;
                  } else {
                     return false;
                  }
               } else {
                  var5.sendSystemMessage(Component.literal("§cОперация снабжения отменена (водитель покинул технику)!"));
                  return true;
               }
            } else {
               return true;
            }
         });
      }
   }

   private static void completeOperation(ServerPlayer var0, FLPVUralSupplyManager.ActiveSupplyOp var1) {
      EntityVehicleF_Physics var2 = FLPVVehicleResupplyCompat.getPlayerVehicle(var0);
      if (var2 != null && var2.isValid && var2.uniqueUUID.equals(var1.vehicleUuid())) {
         int var3 = getVehicleSupply(var1.vehicleUuid());
         int var4 = getPointStock(var1.pointKey());
         if (var1.isLoad()) {
            int var5 = Math.min(var1.amount(), Math.min(var4, 750 - var3));
            if (var5 > 0 && takePointStock(var1.pointKey(), var5)) {
               setVehicleSupply(var1.vehicleUuid(), var3 + var5);
               var0.sendSystemMessage(Component.literal("§aУспешно загружено " + var5 + " MS из точки в Урал! (В кузове: " + (var3 + var5) + " MS)"));
               if (!var1.pointKey().startsWith("SP_")) {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplySyncPacket(FLPVSupply.snapshot()));
               }
            } else {
               var0.sendSystemMessage(Component.literal("§cНе удалось загрузить снабжение: ресурсы на точке недоступны!"));
            }
         } else {
            int var6 = Math.min(var1.amount(), var3);
            if (var6 > 0) {
               setVehicleSupply(var1.vehicleUuid(), var3 - var6);
               addPointStock(var1.pointKey(), var6);
               var0.sendSystemMessage(Component.literal("§aУспешно передано " + var6 + " MS точке! (В кузове осталось: " + (var3 - var6) + " MS)"));
               if (!var1.pointKey().startsWith("SP_")) {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplySyncPacket(FLPVSupply.snapshot()));
               }
            }
         }

         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVUralSupplySyncPacket(getVehicleSupply(var1.vehicleUuid())));
      }
   }

   public record ActiveSupplyOp(UUID playerUuid, UUID vehicleUuid, String pointKey, int amount, boolean isLoad, long endTimeMs) {
   }
}
