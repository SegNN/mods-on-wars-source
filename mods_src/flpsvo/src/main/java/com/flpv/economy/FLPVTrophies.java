package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.supplier.FLPVSupplier;
import com.fpsvo.campaign.SvoPhases;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVTrophies {
   private static volatile FLPVTrophies.Config config;
   private static final String CS5_RED = "hare:mccs5@4";
   private static final String BEST_TANKS = "t72:t72av|t64:t64bm2|t84:|leopard:|abrams:|leclerc:";
   private static final Map<String, Long> VICTIMS = new ConcurrentHashMap<>();
   private static final Map<UUID, Double> CARRY = new ConcurrentHashMap<>();

   private FLPVTrophies() {
   }

   private static List<FLPVTrophies.Rule> defaultNodes() {
      ArrayList var0 = new ArrayList();
      var0.add(new FLPVTrophies.Rule("hare:mccs5@4", 4000));
      var0.add(new FLPVTrophies.Rule("tacz:hm50b", 7000));
      var0.add(new FLPVTrophies.Rule("tigr:", 1500));
      var0.add(new FLPVTrophies.Rule("scorpion:", 900));
      var0.add(new FLPVTrophies.Rule("btr80:btr80a", 4000));
      var0.add(new FLPVTrophies.Rule("btr80:", 3000));
      var0.add(new FLPVTrophies.Rule("bmp2:bmp2m|bmd4:", 5000));
      var0.add(new FLPVTrophies.Rule("bmp2:", 4000));
      var0.add(new FLPVTrophies.Rule("brdm2:", 2000));
      var0.add(new FLPVTrophies.Rule("ural4320_s60", 2500));
      var0.add(new FLPVTrophies.Rule("sprutb:", 2500));
      var0.add(new FLPVTrophies.Rule("humvee:.*tow", 1400));
      var0.add(new FLPVTrophies.Rule("humvee:", 900));
      var0.add(new FLPVTrophies.Rule("maxxpro:", 1200));
      var0.add(new FLPVTrophies.Rule("varta:varta2_m2", 2500));
      var0.add(new FLPVTrophies.Rule("varta:", 2000));
      var0.add(new FLPVTrophies.Rule("bradley:", 4500));
      var0.add(new FLPVTrophies.Rule("cv90:", 5000));
      var0.add(new FLPVTrophies.Rule("mi8:mi8amtsh", 6000));
      var0.add(new FLPVTrophies.Rule("mi8:", 4000));
      var0.add(new FLPVTrophies.Rule("t72:tos1a|leopard:|t84:|leclerc:", 12000));
      var0.add(new FLPVTrophies.Rule("bm21:|himars:", 10000));
      var0.add(new FLPVTrophies.Rule("t72:t72av|abrams:|t64:t64bm2", 10000));
      var0.add(new FLPVTrophies.Rule("t72:|t64:", 7000));
      var0.add(new FLPVTrophies.Rule("f16:", 10000));
      var0.add(new FLPVTrophies.Rule("su25:|ah1z:", 8000));
      var0.add(new FLPVTrophies.Rule("ivf:zu23", 1500));
      var0.add(new FLPVTrophies.Rule("ivf:igla|ivf:stinger", 1000));
      var0.add(new FLPVTrophies.Rule("ivf:javelin", 3000));
      var0.add(new FLPVTrophies.Rule("ivf:rpg29", 1000));
      var0.add(new FLPVTrophies.Rule("ivf:mk153", 700));
      var0.add(new FLPVTrophies.Rule("ivf:rpg27|ivf:rpo|tacz:m320|daffas_arsenal:m79", 500));
      var0.add(new FLPVTrophies.Rule("ivf:rpg26|ivf:at4", 300));
      var0.add(new FLPVTrophies.Rule("ivf:rpg18|ivf:m72", 200));
      var0.add(new FLPVTrophies.Rule("ivf:tow_m220", 1200));
      var0.add(new FLPVTrophies.Rule("ivf:mortar_2b11", 1500));
      var0.add(new FLPVTrophies.Rule("ivf:mortar", 800));
      var0.add(new FLPVTrophies.Rule("explosives:tm_62", 500));
      var0.add(new FLPVTrophies.Rule("explosives:", 200));
      var0.add(new FLPVTrophies.Rule("allah:|lrtactical:", 200));
      var0.add(new FLPVTrophies.Rule("fullfud:fpv_drone_strike", 1500));
      var0.add(new FLPVTrophies.Rule("fullfud:fpv_drone_rpg26", 2000));
      var0.add(new FLPVTrophies.Rule("fullfud:fpv_drone", 2500));
      var0.add(new FLPVTrophies.Rule("fullfud:camera_drone_controller", 400));
      var0.add(new FLPVTrophies.Rule("fullfud:camera_drone", 800));
      var0.add(new FLPVTrophies.Rule("fullfud:reb_battery", 500));
      var0.add(new FLPVTrophies.Rule("fullfud:reb_", 1000));
      var0.add(new FLPVTrophies.Rule("fullfud:p1_sun", 1500));
      var0.add(new FLPVTrophies.Rule("fullfud:shahed_launcher|fullfud:shahed_strike_planner", 600));
      var0.add(new FLPVTrophies.Rule("fullfud:shahed_238", 3500));
      var0.add(new FLPVTrophies.Rule("fullfud:shahed", 3000));
      var0.add(new FLPVTrophies.Rule("fullfud:geran", 5000));
      var0.add(new FLPVTrophies.Rule("fullfud:launcherfp5", 3000));
      var0.add(new FLPVTrophies.Rule("fullfud:fp5", 9000));
      return var0;
   }

   private static List<FLPVTrophies.Rule> defaultFactory() {
      ArrayList var0 = new ArrayList();
      var0.add(new FLPVTrophies.Rule("t72:tos1a", 300));
      var0.add(new FLPVTrophies.Rule("bm21:|himars:", 250));
      var0.add(new FLPVTrophies.Rule("t72:t72av|t64:t64bm2|t84:|leopard:|abrams:|leclerc:", 350));
      var0.add(new FLPVTrophies.Rule("t72:|t64:|t84:|leopard:|abrams:|leclerc:", 250));
      var0.add(new FLPVTrophies.Rule("bradley:|cv90:|bmp2:|bmd4:|btr80:|varta:|sprutb:", 120));
      var0.add(new FLPVTrophies.Rule("ural4320_s60|brdm2:", 80));
      var0.add(new FLPVTrophies.Rule("mi8:mi8amtsh", 250));
      var0.add(new FLPVTrophies.Rule("mi8:", 200));
      var0.add(new FLPVTrophies.Rule("fracturepoint:(elite_|killa_|tagilla_).*(chestplate|helmet)|fracturepoint:.*squad_leader_(chestplate|helmet)", 40));
      var0.add(new FLPVTrophies.Rule("ivf:zu23", 150));
      var0.add(new FLPVTrophies.Rule("ivf:tow_m220|ivf:mortar_2b11", 100));
      var0.add(new FLPVTrophies.Rule("ivf:javelin", 80));
      var0.add(new FLPVTrophies.Rule("ivf:mortar_2b14|ivf:igla|ivf:stinger", 60));
      var0.add(new FLPVTrophies.Rule("ivf:rpg29|ivf:mk153", 40));
      var0.add(new FLPVTrophies.Rule("ivf:(rpg|rpo|at4|m72)", 10));
      var0.add(new FLPVTrophies.Rule("fullfud:(fpv_)?.*battery|fullfud:.*(controller|planner|launcher)", 0));
      var0.add(new FLPVTrophies.Rule("fullfud:fpv_drone|fullfud:camera_drone", 40));
      var0.add(new FLPVTrophies.Rule("fullfud:p1_sun|fullfud:reb_", 60));
      var0.add(new FLPVTrophies.Rule("fullfud:shahed_238", 250));
      var0.add(new FLPVTrophies.Rule("fullfud:shahed", 150));
      var0.add(new FLPVTrophies.Rule("fullfud:geran", 300));
      var0.add(new FLPVTrophies.Rule("fullfud:fp5", 500));
      var0.add(new FLPVTrophies.Rule("tacz:(sight_infitac_fmp13|scope_reap_ir|scope_xl50)", 40));
      return var0;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("trophies.json");
   }

   public static FLPVTrophies.Config config() {
      FLPVTrophies.Config var0 = config;
      if (var0 != null) {
         return var0;
      } else {
         synchronized (FLPVTrophies.class) {
            if (config != null) {
               return config;
            } else {
               com.flpv.keys.FLPVTrophies.splitFile();
               var0 = FLPVJson.read(file(), FLPVTrophies.Config.class);
               if (var0 == null) {
                  var0 = new FLPVTrophies.Config();
                  FLPVJson.write(file(), var0, true);
               } else if (var0.version < 3) {
                  if (var0.version < 2) {
                     var0.supply = (int)Math.round(Math.max(0, var0.supply) / 1.5);
                  }

                  var0.hangarFactor = Math.max(0.0, var0.hangarFactor) / 3.0;
                  var0.version = 3;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 4) {
                  if (var0.nodePrices != null) {
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("cv90:", 5000));
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("leclerc:", 12000));
                  }

                  if (var0.factoryPrices != null) {
                     var0.factoryPrices.add(0, new FLPVTrophies.Rule("cv90:", 300));
                  }

                  var0.version = 4;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 5) {
                  if (var0.vehicleLightPrice == 80) {
                     var0.vehicleLightPrice = 40;
                  }

                  if (var0.vehicleHeavyPrice == 600) {
                     var0.vehicleHeavyPrice = 250;
                  }

                  if (var0.vehicleAirPrice == 600) {
                     var0.vehicleAirPrice = 300;
                  }

                  Map var2 = Map.of(
                     "t72:tos1a",
                     new int[]{800, 300},
                     "t72:|t64:|t84:|leopard:|abrams:|leclerc:",
                     new int[]{600, 250},
                     "t72:|t64:|t84:|leopard:|abrams:",
                     new int[]{600, 250},
                     "bradley:|cv90:|bmp2:|bmd4:|btr80:|varta:|sprutb:",
                     new int[]{300, 120},
                     "bradley:|bmp2:|bmd4:|btr80:|varta:|sprutb:",
                     new int[]{300, 120},
                     "cv90:",
                     new int[]{300, 120},
                     "ural4320_s60|brdm2:",
                     new int[]{200, 80},
                     "mi8:",
                     new int[]{400, 200}
                  );
                  if (var0.factoryPrices != null) {
                     for (FLPVTrophies.Rule var4 : var0.factoryPrices) {
                        int[] var5 = var4 != null && var4.match != null ? (int[])var2.get(var4.match) : null;
                        if (var5 != null && var4.price == var5[0]) {
                           var4.price = var5[1];
                        }
                     }
                  }

                  var0.version = 5;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 6) {
                  if (var0.nodePrices != null) {
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("f16:", 10000));
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("mi8:mi8amtsh", 6000));
                  }

                  if (var0.factoryPrices != null) {
                     var0.factoryPrices.add(0, new FLPVTrophies.Rule("mi8:mi8amtsh", 250));
                  }

                  var0.version = 6;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 7) {
                  if (var0.nodePrices != null) {
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("scorpion:", 2000));
                  }

                  var0.version = 7;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 8) {
                  if (var0.factoryPrices != null) {
                     int var9 = var0.vehicleHeavyPrice;

                     for (FLPVTrophies.Rule var14 : var0.factoryPrices) {
                        if (var14 != null && var14.match != null && var14.match.startsWith("t72:|t64:|t84:")) {
                           var9 = var14.price;
                           break;
                        }
                     }

                     var0.factoryPrices.add(0, new FLPVTrophies.Rule("t72:t72av|t64:t64bm2|t84:|leopard:|abrams:|leclerc:", (int)Math.round(var9 * 1.4)));
                  }

                  var0.version = 8;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 9) {
                  if (var0.nodePrices != null) {
                     int var10 = 900;

                     for (FLPVTrophies.Rule var15 : var0.nodePrices) {
                        if (var15 != null && "humvee:".equals(var15.match)) {
                           var10 = var15.price;
                        }
                     }

                     for (FLPVTrophies.Rule var16 : var0.nodePrices) {
                        if (var16 != null && "scorpion:".equals(var16.match) && var16.price == 2000) {
                           var16.price = var10;
                        }
                     }
                  }

                  var0.version = 9;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 10) {
                  var0.researchFactor = Math.max(0.0, var0.researchFactor) * 3.0;
                  var0.version = 10;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 11) {
                  if (var0.gunNode != null && var0.gunNode.length > 6 && var0.gunNode[6] == 1800) {
                     var0.gunNode[6] = 3600;
                  }

                  if (var0.gunNode != null && var0.gunNode.length > 7 && var0.gunNode[7] == 2400) {
                     var0.gunNode[7] = 4800;
                  }

                  if (var0.nodePrices != null) {
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("tacz:hm50b", 7000));
                  }

                  var0.version = 11;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 12) {
                  if (var0.nodePrices != null) {
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("bm21:", 10000));
                  }

                  if (var0.factoryPrices != null) {
                     var0.factoryPrices.add(0, new FLPVTrophies.Rule("bm21:", 250));
                  }

                  var0.version = 12;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 13) {
                  if (var0.nodePrices != null) {
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("himars:", 10000));
                  }

                  if (var0.factoryPrices != null) {
                     var0.factoryPrices.add(0, new FLPVTrophies.Rule("himars:", 250));
                  }

                  var0.version = 13;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 14) {
                  var0.incomeFactor = Math.max(0.0, var0.incomeFactor) / 1.5;
                  var0.version = 14;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 15) {
                  var0.pmcFactor = Math.max(0.0, var0.pmcFactor) * 1.5;
                  var0.version = 15;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 16) {
                  if (var0.nodePrices != null) {
                     var0.nodePrices.add(0, new FLPVTrophies.Rule("hare:mccs5@4", 4000));
                  }

                  var0.version = 16;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 17) {
                  var0.execution = (int)Math.round(Math.max(0, var0.execution) / 1.5);
                  var0.version = 17;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.version < 18) {
                  var0.pmcKillFactor = Math.min(1.5, Math.max(0.0, var0.pmcKillFactor));
                  var0.version = 18;
                  FLPVJson.write(file(), var0, true);
               }

               if (var0.nodePrices == null) {
                  var0.nodePrices = defaultNodes();
               }

               if (var0.factoryPrices == null) {
                  var0.factoryPrices = defaultFactory();
               }

               compile(var0.nodePrices);
               compile(var0.factoryPrices);
               config = var0;
               return var0;
            }
         }
      }
   }

   private static void compile(List<FLPVTrophies.Rule> var0) {
      for (FLPVTrophies.Rule var2 : var0) {
         try {
            var2.pattern = var2.match != null && !var2.match.isBlank() ? Pattern.compile(var2.match) : null;
         } catch (RuntimeException var4) {
            FLPV.LOGGER.warn("trophies.json: bad regex '{}': {}", var2.match, var4.toString());
            var2.pattern = null;
         }
      }
   }

   public static synchronized void reload() {
      config = null;
      FLPVResearch.clearNodeCache();
      FLPVOrgResearch.clearCache();
   }

   private static Integer find(List<FLPVTrophies.Rule> var0, String var1) {
      for (FLPVTrophies.Rule var3 : var0) {
         if (var3.pattern != null && var3.pattern.matcher(var1).find()) {
            return Math.max(0, var3.price);
         }
      }

      return null;
   }

   private static int pick(int[] var0, int var1) {
      return var0 != null && var0.length != 0 ? Math.max(0, var0[Math.max(0, Math.min(var0.length - 1, var1))]) : 0;
   }

   public static int basePrice(FLPVResearch.Node var0) {
      if (var0 != null && !var0.free()) {
         FLPVTrophies.Config var1 = config();
         boolean var2 = var0.branch() == 0;
         String var3 = (var2 ? (var0.sub() == null ? "" : var0.sub()) : var0.key()).toLowerCase(Locale.ROOT);
         Integer var6 = FLPVResearch.treeNode(var0) ? find(var1.nodePrices, var3 + "@" + var0.cls()) : null;
         if (var6 == null) {
            var6 = find(var1.nodePrices, var3);
         }

         double var4;
         if (var6 != null) {
            var4 = var6.intValue();
         } else if (var2) {
            var4 = var0.cls() == FLPVVehicleClass.Kind.AIR.ordinal()
               ? var1.vehicleNodeAir
               : (var0.cls() == FLPVVehicleClass.Kind.HEAVY.ordinal() ? var1.vehicleNodeHeavy : var1.vehicleNodeLight);
         } else if (var0.branch() == 2) {
            var4 = (double)var1.attachmentNodePerPoint * Math.max(1, var0.points());
         } else if (FLPVResearch.treeNode(var0)) {
            var4 = pick(var1.gunNode, var0.cls()) * ("СНАЙПЕР".equals(var0.unit()) ? var1.sniperFactor : 1.0);
         } else if (var3.startsWith("w:fracturepoint:")) {
            var4 = (double)var1.armorNodePerPoint * Math.max(1, var0.points());
         } else {
            var4 = (double)var1.otherNodePerPoint * Math.max(5, var0.points());
         }

         return (int)Math.max(10L, Math.round(var4 * var1.researchFactor / 10.0) * 10L);
      } else {
         return 0;
      }
   }

   public static int nodePrice(FLPVResearch.Node var0) {
      int var1 = basePrice(var0);
      if (var1 <= 0) {
         return 0;
      } else {
         int var2 = SvoPhases.wipeDay(System.currentTimeMillis());
         if (var2 <= 0) {
            return var1;
         } else {
            FLPVTrophies.Config var3 = config();
            double var4 = Math.max(
               Math.max(0.0, Math.min(1.0, var3.discountFloor)), 1.0 - Math.max(0.0, var3.discountPerDay) * Math.max(0, var2 - SvoPhases.dayOf(var0))
            );
            return (int)Math.max(10L, Math.round(var1 * var4 / 10.0) * 10L);
         }
      }
   }

   public static int factoryPrice(FLPVFactoryCatalog.Entry var0) {
      if (var0 != null && !"AMMO".equals(var0.category)) {
         FLPVTrophies.Config var1 = config();
         if ("VEHICLE".equals(var0.category)) {
            FLPVResearch.Node var5 = FLPVResearch.nodeOf(var0);
            if (var5 != null && !var5.free()) {
               Integer var6 = find(var1.factoryPrices, (var0.vehicleSub == null ? "" : var0.vehicleSub).toLowerCase(Locale.ROOT));
               if (var6 != null) {
                  return var6;
               } else {
                  FLPVVehicleClass.Kind var7 = FLPVVehicleClass.of(var0.vehicleRegistry, var0.vehicleSub);
                  return var7 == FLPVVehicleClass.Kind.AIR
                     ? var1.vehicleAirPrice
                     : (var7 == FLPVVehicleClass.Kind.HEAVY ? var1.vehicleHeavyPrice : var1.vehicleLightPrice);
               }
            } else {
               return 0;
            }
         } else {
            FLPVArsenal.Gun var2 = "WEAPON".equals(var0.category) ? FLPVArsenal.of(var0) : null;
            if (var2 != null) {
               return pick(var1.gunPrice, var2.tier());
            } else {
               String var3 = "ATTACHMENT".equals(var0.category) ? FLPVAttachmentTree.idOf(var0.nbt) : null;
               Integer var4 = find(var1.factoryPrices, (var3 != null ? var3 : FLPVResearch.gunKey(var0.itemId, var0.nbt)).toLowerCase(Locale.ROOT));
               return var4 == null ? 0 : var4;
            }
         }
      } else {
         return 0;
      }
   }

   public static int hangarPrice(FLPVFactoryCatalog.Entry var0) {
      return (int)Math.min(10000L, (long)Math.ceil(factoryPrice(var0) * Math.max(0.0, config().hangarFactor) - 1.0E-6));
   }

   public static boolean canResearch(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else if (FLPVBank.treasuryControl(var0)) {
         return true;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         UUID var2 = var0.getUUID();
         return var1.isPlayable() && !FLPVPmcFaction.isMember(var2)
            ? FLPVSupplier.isFactionHead(var2, var1)
               || FLPVTeamLeaderManager.isTeamLeader(var2)
               || FLPVCommandRoles.isDeputy(var2, var1)
               || FLPVUnits.commandedUnit(var2, var1) != FLPVRanks.Subdivision.NONE
            : false;
      }
   }

   public static double groupFactor(FLPVOrgs.Org var0) {
      FLPVTrophies.Config var1 = config();
      return Math.max(0.0, var1.incomeFactor) * (var0 == null ? 1.0 : Math.max(0.0, var0.isPmc() ? var1.pmcFactor : var1.ssoFactor));
   }

   public static int award(ServerPlayer var0, int var1, String var2) {
      if (var0 != null && var1 > 0) {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         FLPVOrgs.Org var4 = FLPVOrgs.of(var0.getUUID());
         if (!var3.isPlayable() && var4 == null) {
            return 0;
         } else {
            double var5 = var1 * groupFactor(var4) + CARRY.getOrDefault(var0.getUUID(), 0.0);
            int var7 = (int)Math.floor(var5 + 1.0E-9);
            CARRY.put(var0.getUUID(), Math.max(0.0, var5 - var7));
            if (var7 <= 0) {
               return 0;
            } else {
               fund(var3, var4, var7);
               FLPVUnitPerks.Config var8 = FLPVUnitPerks.config();
               int var9 = var8.enabled && var8.sbBattleMultiplier > 1.0 && FLPVUnitPerks.isUnit(var0.getUUID(), FLPVRanks.Subdivision.SB)
                  ? (int)Math.round(var7 * var8.sbBattleMultiplier)
                  : var7;
               int var10 = FLPVMaterials.add(var0, var9);
               if (var10 <= 0) {
                  FLPVMaterials.sync(var0);
               }

               var0.displayClientMessage(
                  Component.literal(
                     "§6[Трофеи] §e+"
                        + var10
                        + (var2 != null && !var2.isEmpty() ? " §7(" + var2 + ")" : "")
                        + " §8· §fв фонд §e+"
                        + var7
                        + (var10 < var9 ? " §c(карман полон: 10000)" : "")
                  ),
                  true
               );
               return var7;
            }
         }
      } else {
         return 0;
      }
   }

   public static void fund(FLPVTeam var0, FLPVOrgs.Org var1, int var2) {
      if (var2 > 0) {
         if (var1 != null) {
            FLPVOrgResearch.addPoints(var1, var2);
         } else if (var0 != null && var0.isPlayable()) {
            FLPVMaterials.addFaction(var0, var2);
         }
      }
   }

   public static void onKill(ServerPlayer var0, UUID var1, boolean var2) {
      if (var0 != null && var1 != null && !var0.getUUID().equals(var1)) {
         FLPVTrophies.Config var3 = config();
         long var4 = System.currentTimeMillis();
         long var6 = Math.max(0, var3.victimRepeatMinutes) * 60000L;
         if (VICTIMS.size() > 4000) {
            VICTIMS.values().removeIf(var4x -> var4 - var4x > var6);
         }

         String var8 = var0.getUUID() + ">" + var1;
         Long var9 = VICTIMS.get(var8);
         if (var9 == null || var4 - var9 >= var6) {
            VICTIMS.put(var8, var4);
            FLPVOrgs.Org var10 = FLPVOrgs.of(var0.getUUID());
            double var11 = var10 != null && var10.isPmc() ? Math.max(0.0, var3.pmcKillFactor) : 1.0;
            award(var0, (int)Math.round((var2 ? var3.execution : var3.kill) * var11), var2 ? "казнь" : "убийство");
         }
      }
   }

   public static void onVehicle(ServerPlayer var0, FLPVVehicleClass.Kind var1) {
      boolean var2 = var1 == FLPVVehicleClass.Kind.LIGHT;
      award(
         var0,
         var2 ? config().vehicleLight : config().vehicleHeavy,
         var2 ? "подбита лёгкая техника" : (var1 == FLPVVehicleClass.Kind.AIR ? "сбит борт" : "подбита тяжёлая техника")
      );
   }

   public static int onSupply(ServerPlayer var0, boolean var1) {
      return award(var0, config().supply, var1 ? "ящик конвоя" : "нейтральная поставка");
   }

   public static void onSquare(MinecraftServer var0, FLPVTeam var1, String var2, Map<String, FLPVTrophies.Fighter> var3) {
      if (var0 != null && var3 != null) {
         FLPVTrophies.Config var4 = config();
         int var5 = 0;
         int var6 = 0;

         for (FLPVTrophies.Fighter var8 : var3.values()) {
            if (var8 != null && var8.seconds >= var4.squareMinSeconds) {
               if (var8.red) {
                  var5++;
               } else {
                  var6++;
               }
            }
         }

         if (var5 >= var4.squareMinFighters && var6 >= var4.squareMinFighters) {
            for (Entry var20 : var3.entrySet()) {
               FLPVTrophies.Fighter var9 = (FLPVTrophies.Fighter)var20.getValue();
               if (var9 != null && var9.seconds >= var4.squareMinSeconds) {
                  UUID var10;
                  try {
                     var10 = UUID.fromString((String)var20.getKey());
                  } catch (RuntimeException var17) {
                     continue;
                  }

                  boolean var11 = var1 == (var9.red ? FLPVTeam.RED : FLPVTeam.BLUE);
                  int var12 = var11 ? var4.squareWin : var4.squareLoss;
                  ServerPlayer var13 = var0.getPlayerList().getPlayer(var10);
                  if (var13 != null) {
                     int var14 = award(var13, var12, var11 ? "квадрат " + var2 + " взят" : "бой за квадрат " + var2);
                     if (var14 > 0) {
                        var13.sendSystemMessage(Component.literal("§6[Трофеи] §fЗа бой в квадрате §e" + var2 + "§f: §e+" + var14 + " §fвам и столько же в фонд."));
                     }
                  } else {
                     FLPVOrgs.Org var25 = FLPVOrgs.of(var10);
                     int var15 = (int)Math.round(var12 * groupFactor(var25));
                     FLPVUserDataManager.UserData var16 = FLPVUserDataManager.getUserData(var10, var9.name);
                     if (var16 != null && var15 > 0) {
                        var16.materials = Math.min(10000, Math.max(0, var16.materials) + var15);
                        FLPVUserDataManager.saveUserData(var10, var16);
                     }

                     fund(var9.red ? FLPVTeam.RED : FLPVTeam.BLUE, var25, var15);
                  }
               }
            }

            for (FLPVTeam var23 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
               int var24 = (int)Math.round((var1 == var23 ? var4.squareWinFund : var4.squareLossFund) * Math.max(0.0, var4.incomeFactor));
               FLPVMaterials.addFaction(var23, var24);
               FLPVTreasuryLog.record(var23, 0, FLPVTreasuryLog.Kind.INCOME, "Бой", 0L, var24, "квадрат " + var2);
               say(
                  var0,
                  var23,
                  "§6[Трофеи] §fФонд стороны: §e+" + var24 + "§f за " + (var1 == var23 ? "взятый квадрат" : "бой за квадрат") + " §e" + var2 + "§f."
               );
               FLPVTreasury.syncTeam(var0, var23);
            }
         } else {
            say(
               var0,
               FLPVTeam.NONE,
               "§6[Трофеи] §fЗа квадрат §e"
                  + var2
                  + "§f трофеев нет: нужно хотя бы "
                  + var4.squareMinFighters
                  + " бойцов с каждой стороны (было "
                  + FLPVTeam.RED.label()
                  + " "
                  + var5
                  + ", "
                  + FLPVTeam.BLUE.label()
                  + " "
                  + var6
                  + ")."
            );
         }
      }
   }

   private static void say(MinecraftServer var0, FLPVTeam var1, String var2) {
      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         if (var1 == FLPVTeam.NONE || FLPVTeams.teamOf(var4) == var1) {
            var4.sendSystemMessage(Component.literal(var2));
         }
      }
   }

   public static int cashMaterials(ServerPlayer var0, int var1, String var2) {
      int var3 = (int)Math.min(100000L, (long)Math.max(0, var1) * Math.max(0, config().dollarsPerMaterial));
      if (var0 != null && var3 > 0) {
         FLPVUnitPerks.payNowExact(var0, var3, var2, "§6[Находка]");
         return var3;
      } else {
         return 0;
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      FLPVTrophies.Config var1 = config();
      if (!var1.converted) {
         if (Files.exists(FLPVJson.dir().resolve("trophies_before.json"))) {
            synchronized (FLPVTrophies.class) {
               var1.converted = true;
               FLPVJson.write(file(), var1, true);
            }

            FLPV.LOGGER.warn("[Trophies] trophies.json had lost its mark, trophies_before.json is here: the balances stay as they are");
         } else {
            FLPVTrophies.Before var2 = new FLPVTrophies.Before();

            for (FLPVTeam var6 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
               var2.materials.put(var6.configName(), FLPVMaterials.faction(var6));
               double var7 = FLPVResearch.takeOldPoints(var6);
               var2.points.put(var6.configName(), var7);
               FLPVMaterials.setFaction(var6, (int)Math.min(350000L, Math.round(var7 * var1.trophiesPerPoint)));

               for (FLPVRanks.Subdivision var12 : FLPVRanks.Subdivision.values()) {
                  if (var12 != FLPVRanks.Subdivision.NONE) {
                     int var13 = FLPVUnitTreasury.materials(var6, var12);
                     if (var13 > 0) {
                        var2.materials.put(var6.configName() + "/" + var12.getTag(), var13);
                        FLPVUnitTreasury.take(var6, var12, 0L, var13);
                     }
                  }
               }
            }

            for (FLPVOrgs.Org var20 : FLPVOrgs.all()) {
               var2.materials.put("org:" + var20.id, var20.materials);
               var2.points.put("org:" + var20.id, var20.points);
               var20.materials = (int)Math.min(350000L, Math.round(Math.max(0.0, var20.points) * var1.trophiesPerPoint));
               var20.fromFactionMaterials = 0;
               var20.points = 0.0;
            }

            FLPVOrgs.saveState();
            FLPVFactoryPrices.clearMaterials();
            long[] var19 = FLPVUserDataManager.convertMaterialsAll(Math.max(1, var1.materialsPerTrophy));
            var2.profiles = (int)var19[0];
            var2.profileMaterials = var19[1];
            FLPVJson.write(FLPVJson.dir().resolve("trophies_before.json"), var2, true);
            synchronized (FLPVTrophies.class) {
               var1.converted = true;
               FLPVJson.write(file(), var1, true);
            }

            FLPV.LOGGER
               .info(
                  "[Trophies] converted once: funds red {} / blue {}, {} profiles had {} materials (1:{})",
                  new Object[]{FLPVMaterials.faction(FLPVTeam.RED), FLPVMaterials.faction(FLPVTeam.BLUE), var19[0], var19[1], var1.materialsPerTrophy}
               );
         }
      }
   }

   public static int paid(int var0) {
      return (int)Math.round(var0 * Math.max(0.0, config().incomeFactor));
   }

   public static String text() {
      FLPVTrophies.Config var0 = config();
      return "§6Трофеи§f: убийство §e"
         + paid(var0.kill)
         + "§f, казнь §e"
         + paid(var0.execution)
         + "§f, лёгкая техника §e"
         + paid(var0.vehicleLight)
         + "§f, тяжёлая и авиация §e"
         + paid(var0.vehicleHeavy)
         + "§f, поставка или ящик конвоя §e"
         + paid(var0.supply)
         + "§f, взятый квадрат §e"
         + paid(var0.squareWin)
         + "§f (стороне "
         + paid(var0.squareWinFund)
         + "), проигранный §e"
         + paid(var0.squareLoss)
         + "§f ("
         + paid(var0.squareLossFund)
         + "). ЧВК ×"
         + var0.pmcFactor
         + ", ССО ×"
         + var0.ssoFactor
         + ". Столько же идёт в фонд.";
   }

   private static final class Before {
      public Map<String, Integer> materials = new LinkedHashMap<>();
      public Map<String, Double> points = new LinkedHashMap<>();
      public int profiles;
      public long profileMaterials;
   }

   public static final class Config {
      public int version = 18;
      public boolean converted;
      public int kill = 10;
      public int execution = 13;
      public int vehicleLight = 25;
      public int vehicleHeavy = 60;
      public int supply = 100;
      public int squareWin = 100;
      public int squareWinFund = 1000;
      public int squareLoss = 40;
      public int squareLossFund = 400;
      public int squareMinFighters = 5;
      public int squareMinSeconds = 180;
      public int victimRepeatMinutes = 30;
      public double incomeFactor = 0.6666666666666666;
      public double pmcFactor = 3.0;
      public double ssoFactor = 1.3;
      public double pmcKillFactor = 1.5;
      public double researchFactor = 3.0;
      public double discountPerDay = 0.1;
      public double discountFloor = 0.5;
      public int trophiesPerPoint = 40;
      public int materialsPerTrophy = 10;
      public int dollarsPerMaterial = 3;
      public int[] gunNode = new int[]{0, 0, 0, 800, 1000, 1400, 3600, 4800};
      public double sniperFactor = 1.25;
      public int attachmentNodePerPoint = 100;
      public int armorNodePerPoint = 80;
      public int vehicleNodeLight = 1500;
      public int vehicleNodeHeavy = 7000;
      public int vehicleNodeAir = 6000;
      public int otherNodePerPoint = 20;
      public List<FLPVTrophies.Rule> nodePrices = FLPVTrophies.defaultNodes();
      public int[] gunPrice = new int[]{0, 0, 0, 20, 30, 45, 60, 80};
      public int vehicleLightPrice = 40;
      public int vehicleHeavyPrice = 250;
      public int vehicleAirPrice = 300;
      public List<FLPVTrophies.Rule> factoryPrices = FLPVTrophies.defaultFactory();
      public double hangarFactor = 0.6666666666666666;
   }

   public static final class Fighter {
      public String name = "";
      public boolean red;
      public int seconds;
   }

   public static final class Rule {
      public String match = "";
      public int price;
      transient Pattern pattern;

      Rule() {
      }

      Rule(String var1, int var2) {
         this.match = var1;
         this.price = var2;
      }
   }
}
