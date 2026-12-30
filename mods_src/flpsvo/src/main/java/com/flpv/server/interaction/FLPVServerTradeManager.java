package com.flpv.server.interaction;

import com.flpv.economy.FLPVMaterials;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.leaderboard.FLPVGifts;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.network.interaction.FLPVTradePacket;
import com.flpv.network.interaction.FLPVTradeSerializer;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVCarryLimits;
import com.flpv.server.network.ServerPacketHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

public class FLPVServerTradeManager {
   private static final Map<UUID, FLPVServerTradeManager.TradeSession> activeSessions = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVServerTradeManager.DummyTrade> dummySessions = new ConcurrentHashMap<>();

   public static void startSession(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && var0.isAlive() && var1.isAlive() && !var0.getUUID().equals(var1.getUUID())) {
         FLPVServerTradeManager.TradeSession var2 = activeSessions.get(var0.getUUID());
         if (var2 != null) {
            cancelSession(var2, "§c[ОБМЕН] Предыдущая сделка отменена.");
         }

         FLPVServerTradeManager.TradeSession var3 = activeSessions.get(var1.getUUID());
         if (var3 != null) {
            cancelSession(var3, "§c[ОБМЕН] Предыдущая сделка отменена.");
         }

         dummySessions.remove(var0.getUUID());
         dummySessions.remove(var1.getUUID());
         FLPVServerTradeManager.TradeSession var4 = new FLPVServerTradeManager.TradeSession(var0, var1);
         activeSessions.put(var0.getUUID(), var4);
         activeSessions.put(var1.getUUID(), var4);
         FLPVNetwork.CHANNEL
            .send(
               PacketDistributor.PLAYER.with(() -> var0),
               new FLPVTradePacket(2, var1.getId(), var1.getUUID(), var1.getGameProfile().getName(), 0, 0, false, false, "")
            );
         FLPVNetwork.CHANNEL
            .send(
               PacketDistributor.PLAYER.with(() -> var1),
               new FLPVTradePacket(2, var0.getId(), var0.getUUID(), var0.getGameProfile().getName(), 0, 0, false, false, "")
            );
      }
   }

   public static void handleClientPacket(ServerPlayer var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6, String var7) {
      if (var0 != null && var0.isAlive()) {
         if (FLPVAuthStorage.isAuthenticated(var0.getUUID()) && !FLPVKpz.isCuffed(var0.getUUID()) && !FLPVKnockState.isKnocked(var0.getUUID())) {
            if (var1 == 1) {
               Entity var18 = var0.level().getEntity(var2);
               if (var18 instanceof FLPVDummyEntity var19 && var19.isAlive() && !var19.isServiceNpc()) {
                  if (var0.distanceToSqr(var19) > 36.0) {
                     var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Бот находится слишком далеко для обмена (макс. 6 блоков)."));
                  } else {
                     startDummySession(var0, var19);
                  }
               } else if (!(var18 instanceof ServerPlayer var20 && var20.isAlive())) {
                  var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Цель для обмена не найдена."));
               } else if (var0.distanceToSqr(var20) > 36.0) {
                  var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Игрок находится слишком далеко для обмена (макс. 6 блоков)."));
               } else if (!var20.getUUID().equals(var0.getUUID()) && !var20.isSpectator() && !var0.isSpectator()) {
                  if (FLPVServerInteractionHandler.offerCooldownPassed(var0)) {
                     FLPVActionLog.log(var0.getGameProfile().getName(), var20.getGameProfile().getName(), "предложил обмен");
                     FLPVServerInteractionHandler.registerOffer(var0, var20, 18);
                     var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы предложили игроку §e" + var20.getGameProfile().getName() + " §fсовершить обмен."));
                     FLPVNetwork.CHANNEL
                        .send(
                           PacketDistributor.PLAYER.with(() -> var20),
                           new FLPVIncomingOfferPacket(
                              var0.getId(),
                              var0.getGameProfile().getName(),
                              18,
                              "Игрок §b" + var0.getGameProfile().getName() + " §fпредложил вам совершить обмен предметами."
                           )
                        );
                  }
               }
            } else {
               String var8 = FLPVTradeSerializer.withoutRangeGuns(var7);
               if (var8 != null) {
                  var7 = var8;
                  var0.sendSystemMessage(Component.literal("§c[ОБМЕН] Тестовое оружие тира не передаётся: оно убрано из предложения."));
               }

               FLPVServerTradeManager.DummyTrade var9 = dummySessions.get(var0.getUUID());
               if (var9 != null) {
                  handleDummyTrade(var9, var0, var1, var3, var4, var5, var7);
               } else {
                  FLPVServerTradeManager.TradeSession var10 = activeSessions.get(var0.getUUID());
                  if (var10 != null) {
                     boolean var11 = var10.p1.getUUID().equals(var0.getUUID());
                     ServerPlayer var12 = var11 ? var10.p2 : var10.p1;
                     if (var12.isAlive() && !(var0.distanceToSqr(var12) > 64.0)) {
                        FLPVUserDataManager.UserData var13 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                        int var14 = var13 != null ? Math.max(0, var13.dollars) : 0;
                        int var15 = Math.max(0, Math.min(var14, var3));
                        if (var1 == 3) {
                           byte var16 = 0;
                           if (var11) {
                              var10.dollars1 = var15;
                              var10.coins1 = var16;
                              var10.items1 = var7 != null ? var7 : "";
                              var10.ready1 = false;
                              var10.confirmed1 = false;
                              var10.ready2 = false;
                              var10.confirmed2 = false;
                           } else {
                              var10.dollars2 = var15;
                              var10.coins2 = var16;
                              var10.items2 = var7 != null ? var7 : "";
                              var10.ready1 = false;
                              var10.confirmed1 = false;
                              var10.ready2 = false;
                              var10.confirmed2 = false;
                           }

                           FLPVNetwork.CHANNEL
                              .send(
                                 PacketDistributor.PLAYER.with(() -> var12),
                                 new FLPVTradePacket(
                                    4,
                                    var0.getId(),
                                    var0.getUUID(),
                                    var0.getGameProfile().getName(),
                                    var11 ? var10.dollars1 : var10.dollars2,
                                    var11 ? var10.coins1 : var10.coins2,
                                    false,
                                    false,
                                    var11 ? var10.items1 : var10.items2
                                 )
                              );
                        } else if (var1 == 5) {
                           String var21 = var7 != null ? var7 : (var11 ? var10.items1 : var10.items2);
                           boolean var17 = var11
                              ? var15 != var10.dollars1 || !var21.equals(var10.items1)
                              : var15 != var10.dollars2 || !var21.equals(var10.items2);
                           if (var17) {
                              var10.ready1 = false;
                              var10.ready2 = false;
                           }

                           var10.confirmed1 = false;
                           var10.confirmed2 = false;
                           if (var11) {
                              var10.dollars1 = var15;
                              var10.items1 = var21;
                              var10.ready1 = var5;
                           } else {
                              var10.dollars2 = var15;
                              var10.items2 = var21;
                              var10.ready2 = var5;
                           }

                           FLPVNetwork.CHANNEL
                              .send(
                                 PacketDistributor.PLAYER.with(() -> var12),
                                 new FLPVTradePacket(
                                    5,
                                    var0.getId(),
                                    var0.getUUID(),
                                    var0.getGameProfile().getName(),
                                    var11 ? var10.dollars1 : var10.dollars2,
                                    var11 ? var10.coins1 : var10.coins2,
                                    var5,
                                    false,
                                    var11 ? var10.items1 : var10.items2
                                 )
                              );
                        } else if (var1 == 6) {
                           if (!var10.ready1 || !var10.ready2) {
                              return;
                           }

                           if (var11) {
                              var10.confirmed1 = true;
                           } else {
                              var10.confirmed2 = true;
                           }

                           FLPVNetwork.CHANNEL
                              .send(
                                 PacketDistributor.PLAYER.with(() -> var12),
                                 new FLPVTradePacket(
                                    6,
                                    var0.getId(),
                                    var0.getUUID(),
                                    var0.getGameProfile().getName(),
                                    var11 ? var10.dollars1 : var10.dollars2,
                                    var11 ? var10.coins1 : var10.coins2,
                                    true,
                                    true,
                                    var11 ? var10.items1 : var10.items2
                                 )
                              );
                           if (var10.ready1 && var10.ready2 && var10.confirmed1 && var10.confirmed2) {
                              executeAtomicTrade(var10);
                           }
                        } else if (var1 == 7) {
                           cancelSession(var10, "§c[ОБМЕН] Сделка была отменена.");
                        }
                     } else {
                        cancelSession(var10, "§c[ОБМЕН] Игрок отошел слишком далеко или недоступен.");
                     }
                  }
               }
            }
         }
      }
   }

   private static void startDummySession(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var0.isAlive() && !var0.isSpectator()) {
         FLPVServerTradeManager.TradeSession var2 = activeSessions.get(var0.getUUID());
         if (var2 != null) {
            cancelSession(var2, "§c[ОБМЕН] Предыдущая сделка отменена.");
         }

         dummySessions.put(var0.getUUID(), new FLPVServerTradeManager.DummyTrade(var0, var1));
         var0.sendSystemMessage(
            Component.literal("§7[Взаимодействие] §fБот §e" + var1.getSkinName() + " §fсразу принял обмен: он забирает предложенное, вернуть - обыском.")
         );
         FLPVNetwork.CHANNEL
            .send(
               PacketDistributor.PLAYER.with(() -> var0), new FLPVTradePacket(2, var1.getId(), var1.getUUID(), var1.getSkinName(), 0, 0, false, false, "")
            );
      }
   }

   private static void handleDummyTrade(FLPVServerTradeManager.DummyTrade var0, ServerPlayer var1, int var2, int var3, int var4, boolean var5, String var6) {
      if (var0.dummy.isAlive() && !(var1.distanceToSqr(var0.dummy) > 64.0)) {
         FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
         int var8 = var7 != null ? Math.max(0, var7.dollars) : 0;
         int var9 = Math.max(0, Math.min(var8, var3));
         byte var10 = 0;
         if (var2 == 3) {
            var0.dollars = var9;
            var0.materials = var10;
            var0.items = var6 != null ? var6 : "";
            var0.ready = false;
            FLPVNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> var1),
                  new FLPVTradePacket(4, var0.dummy.getId(), var0.dummy.getUUID(), var0.dummy.getSkinName(), 0, 0, true, false, "")
               );
         } else if (var2 == 5) {
            if (var6 != null) {
               var0.items = var6;
            }

            var0.dollars = var9;
            var0.materials = var10;
            var0.ready = var5;
            FLPVNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> var1),
                  new FLPVTradePacket(5, var0.dummy.getId(), var0.dummy.getUUID(), var0.dummy.getSkinName(), 0, 0, true, false, "")
               );
         } else if (var2 == 6) {
            if (!var0.ready) {
               return;
            }

            List<ItemStack> var11 = FLPVTradeSerializer.deserializeItemStacks(var0.items);
            dummySessions.remove(var1.getUUID());
            if (var0.dollars > 0 && (var7 == null || var7.dollars < var0.dollars) || !hasAllItems(var1, var11)) {
               var1.sendSystemMessage(Component.literal("§c[ОБМЕН] Ошибка: предложенные предметы или деньги изменились."));
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
               return;
            }

            if (var0.materials > 0 && FLPVMaterials.get(var1) < var0.materials) {
               var1.sendSystemMessage(Component.literal("§c[ОБМЕН] Ошибка: трофеев стало меньше предложенного."));
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
               return;
            }

            SimpleContainer var12 = var0.dummy.getSearchContainer();
            SimpleContainer var13 = new SimpleContainer(var12.getContainerSize());

            for (int var14 = 0; var14 < var12.getContainerSize(); var14++) {
               var13.setItem(var14, var12.getItem(var14).copy());
            }

            for (ItemStack var15 : var11) {
               if (!var13.addItem(var15.copy()).isEmpty()) {
                  var1.sendSystemMessage(Component.literal("§c[ОБМЕН] У бота нет места для этих предметов."));
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
                  return;
               }
            }

            for (ItemStack var19 : var11) {
               removeExactItem(var1, var19);
            }

            for (ItemStack var20 : var11) {
               var12.addItem(var20.copy());
            }

            if (var0.dollars > 0 && var7 != null) {
               var7.dollars = Math.max(0, var7.dollars - var0.dollars);
            }

            if (var0.materials > 0) {
               FLPVMaterials.take(var1, var0.materials);
            }

            var0.dummy.addWallet(var0.dollars, var0.materials);
            if (var7 != null) {
               FLPVUserDataManager.saveUserData(var1.getUUID(), var7);
            }

            FLPVUserDataManager.triggerSync(var1);
            FLPVMaterials.sync(var1);
            var1.containerMenu.broadcastChanges();
            FLPVActionLog.log(
               var1.getGameProfile().getName(),
               var0.dummy.getSkinName(),
               "обмен с ботом завершён",
               summarizeTrade(var0.dollars, var0.materials, var11, 0, 0, List.of())
            );
            FLPVNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> var1),
                  new FLPVTradePacket(8, var0.dummy.getId(), var0.dummy.getUUID(), var0.dummy.getSkinName(), 0, 0, true, true, "")
               );
            var1.sendSystemMessage(
               Component.literal(
                  "§a[ОБМЕН] Бот §e"
                     + var0.dummy.getSkinName()
                     + " §aпринял: предметов "
                     + var11.size()
                     + (var0.dollars > 0 ? ", " + var0.dollars + " $" : "")
                     + (var0.materials > 0 ? ", " + var0.materials + " троф." : "")
                     + "§a. Вернуть можно обыском бота (офицер/админ)."
               )
            );
         } else if (var2 == 7) {
            dummySessions.remove(var1.getUUID());
         }
      } else {
         dummySessions.remove(var1.getUUID());
         var1.sendSystemMessage(Component.literal("§c[ОБМЕН] Бот слишком далеко или недоступен."));
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
      }
   }

   private static synchronized void executeAtomicTrade(FLPVServerTradeManager.TradeSession var0) {
      activeSessions.remove(var0.p1.getUUID());
      activeSessions.remove(var0.p2.getUUID());
      ServerPlayer var1 = var0.p1;
      ServerPlayer var2 = var0.p2;
      if (var1.isAlive() && var2.isAlive()) {
         if (ServerPacketHandler.canUseHands(var1)
            && ServerPacketHandler.canUseHands(var2)
            && var1.level() == var2.level()
            && !(var1.distanceToSqr(var2) > 64.0)) {
            List<ItemStack> var3 = FLPVTradeSerializer.deserializeItemStacks(var0.items1);
            List<ItemStack> var4 = FLPVTradeSerializer.deserializeItemStacks(var0.items2);
            FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
            FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var2.getUUID(), var2.getGameProfile().getName());
            int var7 = var0.dollars1;
            int var8 = var0.dollars2;
            if (var7 <= 0 || var5 != null && var5.dollars >= var7) {
               if (var8 <= 0 || var6 != null && var6.dollars >= var8) {
                  if (var5 == null
                     || var6 == null
                     || (long)var5.dollars - Math.max(0, var7) + Math.max(0, var8) <= 2147483647L
                        && (long)var6.dollars - Math.max(0, var8) + Math.max(0, var7) <= 2147483647L) {
                     int var9 = var0.coins1;
                     int var10 = var0.coins2;
                     if (var5 != null && var6 != null && (var9 > 0 || var10 > 0)) {
                        if (var5.materials < var9 || var6.materials < var10) {
                           sendErrorAndCancel(var1, var2, "§c[ОБМЕН] Ошибка: недостаточно трофеев для доплаты!");
                           return;
                        }

                        int var11 = var5.materials - var9 + var10;
                        int var12 = var6.materials - var10 + var9;
                        if (var11 > 10000 || var12 > 10000) {
                           sendErrorAndCancel(var1, var2, "§c[ОБМЕН] Ошибка: у одного из игроков превышен лимит трофеев (10000).");
                           return;
                        }
                     }

                     if (!hasAllItems(var1, var3)) {
                        sendErrorAndCancel(
                           var1, var2, "§c[ОБМЕН] Ошибка: предметы игрока " + var1.getGameProfile().getName() + " изменились или отсутствуют в инвентаре!"
                        );
                     } else if (!hasAllItems(var2, var4)) {
                        sendErrorAndCancel(
                           var1, var2, "§c[ОБМЕН] Ошибка: предметы игрока " + var2.getGameProfile().getName() + " изменились или отсутствуют в инвентаре!"
                        );
                     } else {
                        String var15 = FLPVCarryLimits.problem(var1, var4, var3);
                        String var16 = FLPVCarryLimits.problem(var2, var3, var4);
                        if (var15 == null && var16 == null) {
                           for (ItemStack var14 : var3) {
                              removeExactItem(var1, var14);
                           }

                           for (ItemStack var20 : var4) {
                              removeExactItem(var2, var20);
                           }

                           if (var5 != null && var6 != null) {
                              if (var7 > 0) {
                                 var5.dollars = Math.max(0, var5.dollars - var7);
                                 var6.dollars += var7;
                              }

                              if (var8 > 0) {
                                 var6.dollars = Math.max(0, var6.dollars - var8);
                                 var5.dollars += var8;
                              }

                              FLPVGifts.moved(var1.getUUID(), var2.getUUID(), var7);
                              FLPVGifts.moved(var2.getUUID(), var1.getUUID(), var8);
                              if (var9 > 0 || var10 > 0) {
                                 var5.materials = var5.materials - var9 + var10;
                                 var6.materials = var6.materials - var10 + var9;
                              }

                              FLPVUserDataManager.saveUserData(var1.getUUID(), var5);
                              FLPVUserDataManager.saveUserData(var2.getUUID(), var6);
                              FLPVUserDataManager.triggerSync(var1);
                              FLPVUserDataManager.triggerSync(var2);
                           }

                           for (ItemStack var21 : var3) {
                              giveOrDropItem(var2, var21.copy());
                           }

                           for (ItemStack var22 : var4) {
                              giveOrDropItem(var1, var22.copy());
                           }

                           var1.containerMenu.broadcastChanges();
                           var2.containerMenu.broadcastChanges();
                           FLPVNetwork.CHANNEL
                              .send(
                                 PacketDistributor.PLAYER.with(() -> var1),
                                 new FLPVTradePacket(8, var2.getId(), var2.getUUID(), var2.getGameProfile().getName(), 0, 0, true, true, "")
                              );
                           FLPVNetwork.CHANNEL
                              .send(
                                 PacketDistributor.PLAYER.with(() -> var2),
                                 new FLPVTradePacket(8, var1.getId(), var1.getUUID(), var1.getGameProfile().getName(), 0, 0, true, true, "")
                              );
                           FLPVActionLog.log(
                              var1.getGameProfile().getName(), var2.getGameProfile().getName(), "обмен завершён", summarizeTrade(var7, var9, var3, var8, var10, var4)
                           );
                           var1.sendSystemMessage(Component.literal("§a[ОБМЕН] Сделка с игроком §e" + var2.getGameProfile().getName() + " §aуспешно завершена!"));
                           var2.sendSystemMessage(Component.literal("§a[ОБМЕН] Сделка с игроком §e" + var1.getGameProfile().getName() + " §aуспешно завершена!"));
                        } else {
                           sendErrorAndCancel(
                              var1,
                              var2,
                              "§c[ОБМЕН] Игроку "
                                 + (var15 != null ? var1 : var2).getGameProfile().getName()
                                 + " столько не унести. "
                                 + (var15 != null ? var15 : var16)
                           );
                        }
                     }
                  } else {
                     sendErrorAndCancel(var1, var2, "§c[ОБМЕН] Ошибка: у одного из игроков превышен лимит долларов.");
                  }
               } else {
                  sendErrorAndCancel(var1, var2, "§c[ОБМЕН] Ошибка: у игрока " + var2.getGameProfile().getName() + " недостаточно средств для доплаты!");
               }
            } else {
               sendErrorAndCancel(var1, var2, "§c[ОБМЕН] Ошибка: у игрока " + var1.getGameProfile().getName() + " недостаточно средств для доплаты!");
            }
         } else {
            cancelSession(var0, "§c[ОБМЕН] Сделка отменена: участник в наручниках, ранен, в КПЗ или ушёл.");
         }
      } else {
         cancelSession(var0, "§c[ОБМЕН] Один из участников сделки погиб или недоступен.");
      }
   }

   private static String summarizeTrade(int var0, int var1, List<ItemStack> var2, int var3, int var4, List<ItemStack> var5) {
      return "отдал: " + side(var0, var1, var2) + " | получил: " + side(var3, var4, var5);
   }

   private static String side(int var0, int var1, List<ItemStack> var2) {
      StringBuilder var3 = new StringBuilder();
      if (var0 > 0) {
         var3.append(var0).append("$ ");
      }

      if (var1 > 0) {
         var3.append(var1).append(" троф. ");
      }

      int var4 = 0;

      for (ItemStack var6 : var2) {
         if (!var6.isEmpty() && var4++ < 2) {
            var3.append(var6.getHoverName().getString()).append(" x").append(var6.getCount()).append(' ');
         }
      }

      if (var4 > 2) {
         var3.append("+").append(var4 - 2).append(" ещё");
      }

      String var7 = var3.toString().trim();
      return var7.isEmpty() ? "ничего" : var7;
   }

   private static boolean hasAllItems(ServerPlayer var0, List<ItemStack> var1) {
      if (var1 != null && !var1.isEmpty()) {
         ArrayList<ItemStack> var2 = new ArrayList<>();

         for (int var3 = 0; var3 < var0.getInventory().getContainerSize(); var3++) {
            ItemStack var4 = var0.getInventory().getItem(var3);
            if (!var4.isEmpty()) {
               var2.add(var4.copy());
            }
         }

         for (ItemStack var10 : var1) {
            if (!var10.isEmpty()) {
               int var5 = var10.getCount();

               for (ItemStack var7 : var2) {
                  if (!var7.isEmpty() && ItemStack.isSameItemSameTags(var7, var10)) {
                     int var8 = Math.min(var7.getCount(), var5);
                     var7.shrink(var8);
                     var5 -= var8;
                     if (var5 <= 0) {
                        break;
                     }
                  }
               }

               if (var5 > 0) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return true;
      }
   }

   private static void removeExactItem(ServerPlayer var0, ItemStack var1) {
      if (!var1.isEmpty()) {
         int var2 = var1.getCount();

         for (int var3 = 0; var3 < var0.getInventory().getContainerSize(); var3++) {
            ItemStack var4 = var0.getInventory().getItem(var3);
            if (!var4.isEmpty() && ItemStack.isSameItemSameTags(var4, var1)) {
               int var5 = Math.min(var4.getCount(), var2);
               var4.shrink(var5);
               var2 -= var5;
               if (var2 <= 0) {
                  break;
               }
            }
         }
      }
   }

   private static void giveOrDropItem(ServerPlayer var0, ItemStack var1) {
      if (!var1.isEmpty()) {
         boolean var2 = var0.getInventory().add(var1);
         if (!var2 || !var1.isEmpty()) {
            var0.drop(var1, false);
         }
      }
   }

   public static void onPlayerLeave(UUID var0) {
      dummySessions.remove(var0);
      FLPVServerTradeManager.TradeSession var1 = activeSessions.remove(var0);
      if (var1 != null) {
         activeSessions.remove(var1.p1.getUUID());
         activeSessions.remove(var1.p2.getUUID());
         ServerPlayer var2 = var1.p1.getUUID().equals(var0) ? var1.p2 : var1.p1;
         if (var2.isAlive()) {
            var2.sendSystemMessage(Component.literal("§c[ОБМЕН] Партнёр вышел из игры, сделка отменена."));
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
         }
      }
   }

   private static void cancelSession(FLPVServerTradeManager.TradeSession var0, String var1) {
      activeSessions.remove(var0.p1.getUUID());
      activeSessions.remove(var0.p2.getUUID());
      if (var1 != null && !var1.isBlank()) {
         var0.p1.sendSystemMessage(Component.literal(var1));
         var0.p2.sendSystemMessage(Component.literal(var1));
      }

      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0.p1), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0.p2), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
   }

   private static void sendErrorAndCancel(ServerPlayer var0, ServerPlayer var1, String var2) {
      var0.sendSystemMessage(Component.literal(var2));
      var1.sendSystemMessage(Component.literal(var2));
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVTradePacket(7, 0, new UUID(0L, 0L), "", 0, 0, false, false, ""));
   }

   private static final class DummyTrade {
      final ServerPlayer player;
      final FLPVDummyEntity dummy;
      int dollars = 0;
      int materials = 0;
      String items = "";
      boolean ready = false;

      DummyTrade(ServerPlayer var1, FLPVDummyEntity var2) {
         this.player = var1;
         this.dummy = var2;
      }
   }

   private static class TradeSession {
      final ServerPlayer p1;
      final ServerPlayer p2;
      int dollars1 = 0;
      int coins1 = 0;
      String items1 = "";
      boolean ready1 = false;
      boolean confirmed1 = false;
      int dollars2 = 0;
      int coins2 = 0;
      String items2 = "";
      boolean ready2 = false;
      boolean confirmed2 = false;

      TradeSession(ServerPlayer var1, ServerPlayer var2) {
         this.p1 = var1;
         this.p2 = var2;
      }
   }
}
