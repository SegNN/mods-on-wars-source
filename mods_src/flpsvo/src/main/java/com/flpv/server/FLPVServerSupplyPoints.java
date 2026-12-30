package com.flpv.server;

import com.flpv.config.FLPVConfig;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVTeam;
import com.flpv.data.SupplyPoint;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVSupplyPointsPacket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVServerSupplyPoints {
   private static final Map<Character, SupplyPoint> points = new LinkedHashMap<>();
   private static final Map<Character, Double> captureTicks = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<Character, Long>> lastLockedSupplyMessageTime = new ConcurrentHashMap<>();

   private FLPVServerSupplyPoints() {
   }

   public static synchronized void loadFromConfig() {
      points.clear();

      for (String var1 : (List<String>)FLPVConfig.SUPPLY_POINTS.get()) {
         SupplyPoint var2 = parse(var1);
         if (var2 != null) {
            points.put(var2.letter(), var2);
         }
      }
   }

   public static synchronized List<SupplyPoint> all() {
      return new ArrayList<>(points.values());
   }

   public static synchronized Optional<SupplyPoint> get(char var0) {
      return Optional.ofNullable(points.get(Character.toUpperCase(var0)));
   }

   public static synchronized int getSupply(char var0) {
      SupplyPoint var1 = points.get(Character.toUpperCase(var0));
      return var1 == null ? 0 : var1.supply();
   }

   public static synchronized void addSupply(char var0, int var1) {
      if (var1 > 0) {
         char var2 = Character.toUpperCase(var0);
         SupplyPoint var3 = points.get(var2);
         if (var3 != null) {
            int var4 = Math.min(var3.maxSupply(), var3.supply() + var1);
            points.put(
               var2,
               new SupplyPoint(
                  var3.letter(),
                  var3.x(),
                  var3.z(),
                  var3.radius(),
                  var3.name(),
                  var4,
                  var3.maxSupply(),
                  var3.owner(),
                  var3.capturing(),
                  var3.progress(),
                  var3.capturingTeam()
               )
            );
            syncAll();
         }
      }
   }

   public static synchronized boolean takeSupply(char var0, int var1) {
      if (var1 <= 0) {
         return false;
      } else {
         char var2 = Character.toUpperCase(var0);
         SupplyPoint var3 = points.get(var2);
         if (var3 != null && var3.supply() >= var1) {
            int var4 = Math.max(0, var3.supply() - var1);
            points.put(
               var2,
               new SupplyPoint(
                  var3.letter(),
                  var3.x(),
                  var3.z(),
                  var3.radius(),
                  var3.name(),
                  var4,
                  var3.maxSupply(),
                  var3.owner(),
                  var3.capturing(),
                  var3.progress(),
                  var3.capturingTeam()
               )
            );
            syncAll();
            return true;
         } else {
            return false;
         }
      }
   }

   public static synchronized boolean set(char var0, double var1, double var3, double var5, String var7) {
      char var8 = Character.toUpperCase(var0);
      SupplyPoint var9 = points.get(var8);
      int var10 = var9 != null ? var9.supply() : 5000;
      points.put(var8, new SupplyPoint(var8, var1, var3, var5, var7, var10, 10000, CapturePoint.Owner.NEUTRAL, false, 0, CapturePoint.Owner.NEUTRAL));
      save();
      syncAll();
      return true;
   }

   public static synchronized boolean remove(char var0) {
      char var1 = Character.toUpperCase(var0);
      if (points.remove(var1) != null) {
         save();
         syncAll();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void clear() {
      if (!points.isEmpty()) {
         points.clear();
         save();
         syncAll();
      }
   }

   public static void syncAll() {
      FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplyPointsPacket(all()));
   }

   public static synchronized boolean tick(MinecraftServer var0) {
      if (var0 != null && !points.isEmpty()) {
         boolean var1 = false;
         boolean var2 = var0.getTickCount() % 200 == 0;
         ArrayList<CapturePoint> var3 = new ArrayList<>(FLPVServerPoints.all());
         var3.sort((var0x, var1x) -> Character.compare(Character.toUpperCase(var0x.letter()), Character.toUpperCase(var1x.letter())));

         for (Entry var5 : points.entrySet()) {
            SupplyPoint var6 = (SupplyPoint)var5.getValue();
            int var7 = var6.supply();
            if (var2 && var7 < var6.maxSupply()) {
               var7 = Math.min(var6.maxSupply(), var7 + 20);
               var1 = true;
            }

            int var8 = 0;
            int var9 = 0;
            double var10 = var6.radius() * var6.radius();
            CapturePoint var12 = var3.isEmpty() ? null : (CapturePoint)var3.get(0);
            CapturePoint var13 = var3.isEmpty() ? null : (CapturePoint)var3.get(var3.size() - 1);
            char var14 = Character.toUpperCase(var6.letter());
            boolean var15;
            boolean var16;
            if (var14 == 'B') {
               var15 = true;
               var16 = var6.owner() == CapturePoint.Owner.BLUE || var3.isEmpty() || var12 != null && var12.owner() == CapturePoint.Owner.BLUE;
            } else if (var14 != 'A') {
               var15 = true;
               var16 = true;
            } else {
               var16 = true;
               var15 = var6.owner() == CapturePoint.Owner.RED || var3.isEmpty() || var13 != null && var13.owner() == CapturePoint.Owner.RED;
            }

            for (ServerPlayer var18 : var0.getPlayerList().getPlayers()) {
               if (var18.isAlive() && !var18.isSpectator() && !FLPVServerEvents.isPlayerKnocked(var18.getUUID())) {
                  double var19 = var18.getX() - var6.x();
                  double var21 = var18.getZ() - var6.z();
                  if (var19 * var19 + var21 * var21 <= var10) {
                     FLPVTeam var23 = FLPVTeams.teamOf(var18);
                     if (var23 == FLPVTeam.RED) {
                        if (var6.owner() != CapturePoint.Owner.RED && !var15) {
                           notifyLockedSupplyPoint(var18, var6);
                        } else {
                           var8++;
                        }
                     } else if (var23 == FLPVTeam.BLUE) {
                        if (var6.owner() != CapturePoint.Owner.BLUE && !var16) {
                           notifyLockedSupplyPoint(var18, var6);
                        } else {
                           var9++;
                        }
                     }
                  }
               }
            }

            CapturePoint.Owner var30 = var6.owner();
            boolean var31 = false;
            int var32 = var6.progress();
            CapturePoint.Owner var20 = var6.capturingTeam();
            double var33 = 2000.0;
            int var34 = var8 - var9;
            if (var34 > 0) {
               if (var30 == CapturePoint.Owner.RED) {
                  double var25 = captureTicks.getOrDefault(var6.letter(), 0.0);
                  if (var25 > 0.0) {
                     double var27 = 1.0 + (var34 - 1) * 0.25;
                     var25 = Math.max(0.0, var25 - var27 * 2.0);
                     captureTicks.put(var6.letter(), var25);
                     var32 = (int)Math.round(var25 / var33 * 100.0);
                     var31 = var32 > 0;
                     if (var32 == 0) {
                        var20 = CapturePoint.Owner.NEUTRAL;
                     }

                     var1 = true;
                  } else {
                     var31 = false;
                     var32 = 0;
                     var20 = CapturePoint.Owner.NEUTRAL;
                     captureTicks.put(var6.letter(), 0.0);
                  }
               } else {
                  var31 = true;
                  if (var20 != CapturePoint.Owner.RED) {
                     var20 = CapturePoint.Owner.RED;
                     captureTicks.put(var6.letter(), 0.0);
                  }

                  double var38 = 1.0 + (var34 - 1) * 0.25;
                  double var42 = captureTicks.getOrDefault(var6.letter(), 0.0) + var38;
                  if (!(var42 >= var33)) {
                     var32 = (int)Math.min(100L, Math.round(var42 / var33 * 100.0));
                     captureTicks.put(var6.letter(), var42);
                  } else {
                     captureTicks.put(var6.letter(), 0.0);
                     var32 = 0;
                     var31 = false;
                     var20 = CapturePoint.Owner.NEUTRAL;
                     String var29 = var6.name() != null && !var6.name().isBlank() ? " (" + var6.name() + ")" : "";
                     if (var6.owner() == CapturePoint.Owner.BLUE) {
                        var30 = CapturePoint.Owner.NEUTRAL;
                        var0.getPlayerList()
                           .broadcastSystemMessage(Component.literal("§e[Снабжение] Красные нейтрализовали Пункт снабжения " + var6.letter() + var29 + "!"), false);
                     } else {
                        var30 = CapturePoint.Owner.RED;
                        var0.getPlayerList().broadcastSystemMessage(Component.literal("§c[Снабжение] Красные захватили Пункт снабжения " + var6.letter() + var29 + "!"), false);
                     }

                     syncAll();
                  }

                  var1 = true;
               }
            } else if (var34 < 0) {
               int var24 = -var34;
               if (var30 == CapturePoint.Owner.BLUE) {
                  double var39 = captureTicks.getOrDefault(var6.letter(), 0.0);
                  if (var39 > 0.0) {
                     double var43 = 1.0 + (var24 - 1) * 0.25;
                     var39 = Math.max(0.0, var39 - var43 * 2.0);
                     captureTicks.put(var6.letter(), var39);
                     var32 = (int)Math.round(var39 / var33 * 100.0);
                     var31 = var32 > 0;
                     if (var32 == 0) {
                        var20 = CapturePoint.Owner.NEUTRAL;
                     }

                     var1 = true;
                  } else {
                     var31 = false;
                     var32 = 0;
                     var20 = CapturePoint.Owner.NEUTRAL;
                     captureTicks.put(var6.letter(), 0.0);
                  }
               } else {
                  var31 = true;
                  if (var20 != CapturePoint.Owner.BLUE) {
                     var20 = CapturePoint.Owner.BLUE;
                     captureTicks.put(var6.letter(), 0.0);
                  }

                  double var41 = 1.0 + (var24 - 1) * 0.25;
                  double var44 = captureTicks.getOrDefault(var6.letter(), 0.0) + var41;
                  if (!(var44 >= var33)) {
                     var32 = (int)Math.min(100L, Math.round(var44 / var33 * 100.0));
                     captureTicks.put(var6.letter(), var44);
                  } else {
                     captureTicks.put(var6.letter(), 0.0);
                     var32 = 0;
                     var31 = false;
                     var20 = CapturePoint.Owner.NEUTRAL;
                     String var45 = var6.name() != null && !var6.name().isBlank() ? " (" + var6.name() + ")" : "";
                     if (var6.owner() == CapturePoint.Owner.RED) {
                        var30 = CapturePoint.Owner.NEUTRAL;
                        var0.getPlayerList()
                           .broadcastSystemMessage(Component.literal("§e[Снабжение] Синие нейтрализовали Пункт снабжения " + var6.letter() + var45 + "!"), false);
                     } else {
                        var30 = CapturePoint.Owner.BLUE;
                        var0.getPlayerList().broadcastSystemMessage(Component.literal("§9[Снабжение] Синие захватили Пункт снабжения " + var6.letter() + var45 + "!"), false);
                     }

                     syncAll();
                  }

                  var1 = true;
               }
            } else if (var8 > 0 && var9 > 0) {
               var31 = true;
               var1 = true;
            } else if (var8 == 0 && var9 == 0) {
               double var35 = captureTicks.getOrDefault(var6.letter(), 0.0);
               if (var35 > 0.0) {
                  var35 = Math.max(0.0, var35 - 2.0);
                  captureTicks.put(var6.letter(), var35);
                  var32 = (int)Math.round(var35 / var33 * 100.0);
                  var31 = var32 > 0;
                  if (var32 == 0) {
                     var20 = CapturePoint.Owner.NEUTRAL;
                  }

                  var1 = true;
               } else {
                  var32 = 0;
                  var31 = false;
                  var20 = CapturePoint.Owner.NEUTRAL;
               }
            }

            var5.setValue(new SupplyPoint(var6.letter(), var6.x(), var6.z(), var6.radius(), var6.name(), var7, var6.maxSupply(), var30, var31, var32, var20));
         }

         if (var1 && var0.getTickCount() % 5 == 0) {
            syncAll();
         }

         return false;
      } else {
         return false;
      }
   }

   private static void save() {
      ArrayList var0 = new ArrayList(points.size());

      for (SupplyPoint var2 : points.values()) {
         var0.add(var2.letter() + ":" + var2.x() + ":" + var2.z() + ":" + var2.radius() + ":" + var2.name());
      }

      FLPVConfig.SUPPLY_POINTS.set(var0);
      FLPVConfig.SPEC.save();
   }

   private static SupplyPoint parse(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String[] var1 = var0.split(":", 5);
         if (var1.length >= 3 && var1[0].length() == 1) {
            char var2 = Character.toUpperCase(var1[0].charAt(0));

            try {
               double var3 = Double.parseDouble(var1[1]);
               double var5 = Double.parseDouble(var1[2]);
               double var7 = 12.0;
               String var9 = "";
               if (var1.length >= 4) {
                  try {
                     var7 = Double.parseDouble(var1[3]);
                  } catch (NumberFormatException var11) {
                  }
               }

               if (var1.length >= 5) {
                  var9 = var1[4];
               }

               return new SupplyPoint(var2, var3, var5, var7, var9);
            } catch (NumberFormatException var12) {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static void notifyLockedSupplyPoint(ServerPlayer var0, SupplyPoint var1) {
      long var2 = System.currentTimeMillis();
      Map var4 = lastLockedSupplyMessageTime.computeIfAbsent(var0.getUUID(), var0x -> new ConcurrentHashMap<>());
      Long var5 = (Long)var4.get(var1.letter());
      if (var5 == null || var2 - var5 > 8000L) {
         var4.put(var1.letter(), var2);
         char var6 = Character.toUpperCase(var1.letter());
         String var7 = var6 == 'A' ? "точку C" : "точку A";
         var0.sendSystemMessage(Component.literal("§c⛔ Пункт снабжения " + var6 + " заблокирован! Сначала захватите " + var7 + "."));
      }
   }

   public static CapturePoint findCorrespondingCapturePoint(double var0, double var2, char var4, List<CapturePoint> var5) {
      if (var5 != null && !var5.isEmpty()) {
         char var6 = Character.toUpperCase(var4);

         for (CapturePoint var8 : var5) {
            if (Character.toUpperCase(var8.letter()) == var6) {
               return var8;
            }
         }

         CapturePoint var18 = null;
         double var19 = Double.MAX_VALUE;

         for (CapturePoint var11 : var5) {
            double var12 = var11.x() - var0;
            double var14 = var11.z() - var2;
            double var16 = var12 * var12 + var14 * var14;
            if (var16 < var19) {
               var19 = var16;
               var18 = var11;
            }
         }

         return var18;
      } else {
         return null;
      }
   }
}
