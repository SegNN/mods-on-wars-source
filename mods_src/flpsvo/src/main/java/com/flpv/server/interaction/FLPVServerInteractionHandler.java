package com.flpv.server.interaction;

import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.couple.FLPVCarry;
import com.flpv.couple.FLPVCouples;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSignatureData;
import com.flpv.data.FLPVTeam;
import com.flpv.data.PromotionData;
import com.flpv.economy.FLPVEconomyCommands;
import com.flpv.economy.FLPVFines;
import com.flpv.economy.FLPVMaterials;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.faction.FLPVBlanks;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.faction.FLPVUnitInvites;
import com.flpv.group.FLPVGroups;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVExecution;
import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVKpzVehicles;
import com.flpv.kpz.FLPVPrisoners;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVDocumentSyncPacket;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.network.interaction.FLPVPassportSyncPacket;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVLicenses;
import com.flpv.server.FLPVPosts;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVSquads;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.network.ServerNetworkHelper;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

public class FLPVServerInteractionHandler {
   private static final double MAX_INTERACTION_DIST_SQR = 4.0;
   public static final long OFFER_COOLDOWN_MS = 15000L;
   private static final Map<UUID, Long> LAST_OFFER = new ConcurrentHashMap<>();
   private static final long OFFER_TTL_MS = 60000L;
   private static final Map<String, Long> PENDING_OFFERS = new ConcurrentHashMap<>();
   public static final String DONOR_MARK = "\nДОНАТ: ВСЕ ЛИЦЕНЗИИ";

   public static void handleInteraction(ServerPlayer var0, int var1, int var2, String var3) {
      if (var0 != null && var0.isAlive()) {
         if (var0.hasPermissions(2) || !var0.isSpectator() && !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVKpz.isJailed(var0.getUUID())) {
            if (var2 == -1 || var2 == var0.getId()) {
               handleSelfDocumentView(var0, var1);
            } else if (FLPVKpz.isCuffed(var0.getUUID())) {
               var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Вы в наручниках: взаимодействовать нельзя."));
            } else {
               Entity var4 = var0.level().getEntity(var2);
               if (var4 == null || !var4.isAlive()) {
                  var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Цель не найдена или недоступна."));
               } else if (var1 != 24 && var1 != 25) {
                  if (var0.distanceToSqr(var4) > 16.0) {
                     var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Игрок находится слишком далеко (макс. 3 блока)."));
                  } else {
                     ServerPlayer var22 = var4 instanceof ServerPlayer var7 ? var7 : null;
                     FLPVDummyEntity var23;
                     FLPVDummyEntity var57 = var23 = var4 instanceof FLPVDummyEntity var8 ? var8 : null;
                     String var21;
                     if (var22 != null) {
                        var21 = var22.getGameProfile().getName();
                     } else if (var23 != null) {
                        var21 = var23.getSkinName();
                     } else {
                        var21 = var4.getName().getString();
                     }

                     FLPVTeam var24 = FLPVTeams.teamOf(var0.getUUID());
                     if (FLPVCarry.busy(var0.getUUID()) && var1 != 33) {
                        var0.displayClientMessage(Component.literal("§c[Взаимодействие] Руки заняты."), true);
                     } else if (var22 == null || !isOfferAction(var1) || offerCooldownPassed(var0)) {
                        if ((var1 == 12 || var1 == 13 || var1 == 15) && !isOfficer(var0)) {
                           var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Обыск документов доступен только офицерам (от Лейтенанта)!"));
                        } else {
                           String var9 = immediateLabel(var1);
                           if (var9 != null) {
                              FLPVActionLog.log(var0.getGameProfile().getName(), var21, var9);
                           }

                           switch (var1) {
                              case 1:
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпредложил показать вам свой паспорт."
                                          )
                                       );
                                 }

                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы предложили игроку §e" + var21 + " §fпосмотреть ваш паспорт."));
                                 break;
                              case 2:
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы запросили паспорт у игрока §e" + var21 + "§f."));
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпросит вас показать свой паспорт."
                                          )
                                       );
                                 } else if (var23 != null) {
                                    sendDummyPassport(var23, var0);
                                 }
                                 break;
                              case 3:
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпредложил показать вам свою отчётную книгу."
                                          )
                                       );
                                 }

                                 var0.sendSystemMessage(
                                    Component.literal("§7[Взаимодействие] §fВы предложили игроку §e" + var21 + " §fпосмотреть вашу отчётную книгу.")
                                 );
                                 break;
                              case 4:
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы запросили отчётную книгу у игрока §e" + var21 + "§f."));
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпросит вас показать отчётную книгу."
                                          )
                                       );
                                 }
                                 break;
                              case 5:
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпредложил показать вам свою трудовую карточку."
                                          )
                                       );
                                 }

                                 var0.sendSystemMessage(
                                    Component.literal("§7[Взаимодействие] §fВы предложили игроку §e" + var21 + " §fпосмотреть вашу трудовую карточку.")
                                 );
                                 break;
                              case 6:
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы запросили трудовую карточку у игрока §e" + var21 + "§f."));
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпросит вас показать трудовую карточку."
                                          )
                                       );
                                 }
                                 break;
                              case 7:
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпредложил показать вам свои лицензии."
                                          )
                                       );
                                 }

                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы показали лицензии игроку §e" + var21 + "§f."));
                                 break;
                              case 8:
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы запросили лицензии у игрока §e" + var21 + "§f."));
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпросит вас показать свои лицензии."
                                          )
                                       );
                                 }
                                 break;
                              case 9:
                                 if (var22 != null) {
                                    registerOffer(var0, var22, var1);
                                    FLPVNetwork.CHANNEL
                                       .send(
                                          PacketDistributor.PLAYER.with(() -> var22),
                                          new FLPVIncomingOfferPacket(
                                             var0.getId(),
                                             var0.getGameProfile().getName(),
                                             var1,
                                             "Игрок §b" + var0.getGameProfile().getName() + " §fпредъявил вам служебное удостоверение."
                                          )
                                       );
                                 }

                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы предъявили служебное удостоверение игроку §e" + var21 + "§f."));
                                 break;
                              case 10:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Наручники надеваются только на игроков."));
                                    return;
                                 }

                                 String var41 = FLPVKpz.cuff(var0, var22);
                                 if (var41 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var41));
                                    return;
                                 }

                                 FLPVActionLog.log(var0.getGameProfile().getName(), var21, "надел наручники");
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы надели наручники на игрока §e" + var21 + "§f."));
                                 break;
                              case 11:
                                 if (var22 == null) {
                                    return;
                                 }

                                 String var40 = FLPVKpz.uncuff(var0, var22);
                                 if (var40 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var40));
                                    return;
                                 }

                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы сняли наручники с игрока §e" + var21 + "§f."));
                                 break;
                              case 12:
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы провели обыск и осмотрели паспорт игрока §e" + var21 + "§f."));
                                 if (var22 != null) {
                                    sendPassport(var22, var0, false);
                                    var22.sendSystemMessage(
                                       Component.literal(
                                          "§7[Взаимодействие] §fОфицер §b" + var0.getGameProfile().getName() + " §fосмотрел ваш паспорт в ходе обыска."
                                       )
                                    );
                                 } else if (var23 != null) {
                                    sendDummyPassport(var23, var0);
                                 }
                                 break;
                              case 13:
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы провели обыск и осмотрели лицензии игрока §e" + var21 + "§f."));
                                 if (var22 != null) {
                                    sendLicenses(var22, var0, false);
                                    var22.sendSystemMessage(
                                       Component.literal("§7[Взаимодействие] §fОфицер §b" + var0.getGameProfile().getName() + " §fосмотрел ваши лицензии.")
                                    );
                                 } else if (var23 != null) {
                                    sendDummyLicenses(var23, var0);
                                 }
                                 break;
                              case 14:
                                 boolean var39 = var22 == null || FLPVKpz.isCuffed(var22.getUUID());
                                 if (var39 ? !isOfficer(var0) : !seniorSearch(var0)) {
                                    var0.sendSystemMessage(
                                       Component.literal(
                                          var39
                                             ? "§c[Взаимодействие] Обыск снаряжения доступен только офицерам (от Лейтенанта)!"
                                             : "§c[Взаимодействие] Без наручников обыскивают только офицеры (от лейтенанта), командиры и генералы."
                                       )
                                    );
                                    return;
                                 }

                                 if (var0.isSpectator() || var22 != null && var22.isSpectator()) {
                                    return;
                                 }

                                 if (!var39 && !var0.hasPermissions(2) && !FLPVFriendlyFire.sameFaction(var0, var22)) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Без наручников можно обыскать только бойца своей стороны."));
                                    return;
                                 }

                                 FLPVActionLog.log(var0.getGameProfile().getName(), var21, "обыск: снаряжение");
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы провели обыск снаряжения игрока §e" + var21));
                                 if (var22 != null) {
                                    var22.sendSystemMessage(
                                       Component.literal("§7[Взаимодействие] §fОфицер §b" + var0.getGameProfile().getName() + " §fпровёл обыск вашего снаряжения.")
                                    );
                                    String var50 = "Обыск: " + var21;
                                    Container var55 = var22.getInventory();
                                    int var14 = -1;
                                    ItemStack var15 = ReforgerInventoryMenu.getEquippedBackpackStack(var22);
                                    if (!var15.isEmpty()) {
                                       var14 = var55.getContainerSize();
                                       var55 = new CompoundContainer(
                                          var55,
                                          new ReforgerInventoryMenu.BackpackContainer(new ReforgerInventoryMenu.NbtBackedBackpackHandler(var15, 27))
                                       );
                                    }

                                    Container var16 = var55;
                                    int var17 = var14;
                                    NetworkHooks.openScreen(
                                       var0,
                                       new SimpleMenuProvider(
                                          (var3x, var4x, var5x) -> new ReforgerInventoryMenu(var3x, var4x, var16, var22).withPageSplit(var17),
                                          Component.literal(var50)
                                       ),
                                       var4x -> {
                                          var4x.writeInt(var22.getId());
                                          var4x.writeInt(var16.getContainerSize());
                                          var4x.writeUtf(var50);
                                          var4x.writeInt(var17);
                                       }
                                    );
                                 } else if (var23 != null && !var23.isServiceNpc()) {
                                    var23.seedTestLoot();
                                    confiscateBotWallet(var0, var23);
                                    SimpleContainer var51 = var23.getSearchContainer();
                                    String var56 = "Обыск: " + var21;
                                    NetworkHooks.openScreen(
                                       var0,
                                       new SimpleMenuProvider(
                                          (var2x, var3x, var4x) -> new ReforgerInventoryMenu(var2x, var3x, var51, var23), Component.literal(var56)
                                       ),
                                       var3x -> {
                                          var3x.writeInt(var23.getId());
                                          var3x.writeInt(var51.getContainerSize());
                                          var3x.writeUtf(var56);
                                       }
                                    );
                                 }
                                 break;
                              case 15:
                                 var0.sendSystemMessage(
                                    Component.literal("§7[Взаимодействие] §fВы провели обыск и проверили служебное удостоверение игрока §e" + var21 + "§f.")
                                 );
                                 if (var22 != null) {
                                    sendUdo(var22, var0, false);
                                    var22.sendSystemMessage(
                                       Component.literal(
                                          "§7[Взаимодействие] §fОфицер §b" + var0.getGameProfile().getName() + " §fпроверил ваше служебное удостоверение."
                                       )
                                    );
                                 } else if (var23 != null) {
                                    sendDummyUdo(var23, var0);
                                 }
                                 break;
                              case 16:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Повысить можно только игрока рядом."));
                                 } else if (FLPVOrgs.pmcLeaderOver(var0, var22.getUUID())) {
                                    String var37 = FLPVOrgs.changePmcRank(var0, var22.getUUID(), 1);
                                    if (var37 != null) {
                                       var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var37));
                                    }
                                 } else {
                                    String var38 = FLPVFactionApp.promoteByRadial(var0, var22.getUUID());
                                    if (var38 != null) {
                                       var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var38));
                                    } else {
                                       String var45 = FLPVLevels.getRank(var22.getUUID()).getDisplayName();
                                       FLPVActionLog.log(var0.getGameProfile().getName(), var21, "повысил", var45);
                                       var22.sendSystemMessage(
                                          Component.literal("§7[Взаимодействие] §6Вам присвоено звание §e" + var45 + " §6(" + var0.getGameProfile().getName() + ")")
                                       );
                                       var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §aИгроку §e" + var21 + " §aприсвоено звание §e" + var45));
                                    }
                                 }
                                 break;
                              case 17:
                                 if (!FLPVFines.isMilitaryPolice(var0)) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Выписывать штрафы может только военная полиция (ВП)!"));
                                    return;
                                 }

                                 String var44 = "Нарушение регламента";

                                 int var36;
                                 try {
                                    String[] var48 = var3 == null ? new String[0] : var3.split(":", 2);
                                    var36 = Integer.parseInt(var48[0].trim());
                                    if (var48.length > 1 && !var48[1].isBlank()) {
                                       var44 = FLPVBlanks.clean(var48[1], 80);
                                       if (var44.isBlank()) {
                                          var44 = "Нарушение регламента";
                                       }
                                    }
                                 } catch (Exception var20) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Введите сумму штрафа числом."));
                                    return;
                                 }

                                 FLPVBlanks.Blank var49 = new FLPVBlanks.Blank();
                                 var49.reason = var44;
                                 String var54 = FLPVFines.issue(var0, var22, var21, var36, var49);
                                 if (var54 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var54));
                                 }
                                 break;
                              case 18:
                                 if (var22 == null) {
                                    return;
                                 }

                                 String var35 = FLPVKpz.escort(var0, var22);
                                 if (var35 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var35));
                                 }
                                 break;
                              case 19:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] В ЧВК и ССО приглашают только игроков."));
                                    return;
                                 }

                                 String var34 = FLPVOrgs.invite(var0, var22);
                                 if (var34 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var34));
                                    return;
                                 }

                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы пригласили игрока §e" + var21 + " §fв организацию."));
                                 break;
                              case 20:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Лицензии выдают только игрокам."));
                                    return;
                                 }

                                 String[] var33 = var3 == null ? new String[]{""} : var3.split(":", 2);
                                 FLPVLicenses.License var43 = FLPVLicenses.License.byId(var33[0]);
                                 boolean var47 = var33.length > 1 && var33[1].trim().equals("exam");
                                 if (var33.length > 1 && var33[1].trim().equals("tear")) {
                                    String var53 = FLPVLicenses.tear(var0, var22, var43);
                                    var0.sendSystemMessage(
                                       Component.literal(
                                          var53 != null
                                             ? "§c[Взаимодействие] " + var53
                                             : "§7[Взаимодействие] §fВы порвали лицензию «§c" + var43.label + "§f» игрока §e" + var21 + "§f."
                                       )
                                    );
                                    return;
                                 }

                                 String var52 = FLPVLicenses.issue(var0, var22, var43, var47);
                                 if (var52 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var52));
                                    return;
                                 }

                                 var0.sendSystemMessage(
                                    Component.literal("§7[Взаимодействие] §fВы выдали игроку §e" + var21 + " §fлицензию «§a" + var43.label + "§f».")
                                 );
                                 break;
                              case 21:
                              case 22:
                                 boolean var32 = var1 == 22;
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Платёж] Передавать " + (var32 ? "трофеи" : "деньги") + " можно только игроку."));
                                    return;
                                 }

                                 int var42;
                                 try {
                                    var42 = Integer.parseInt(var3 == null ? "" : var3.trim());
                                 } catch (NumberFormatException var18) {
                                    var0.sendSystemMessage(Component.literal("§c[Платёж] Введите сумму числом."));
                                    return;
                                 }

                                 String var46 = FLPVEconomyCommands.transfer(var0, var22, var42, var32);
                                 if (var46 != null) {
                                    var0.sendSystemMessage(Component.literal(var46.startsWith("§") ? "§c[Платёж] " + var46.substring(2) : "§c[Платёж] " + var46));
                                 }
                                 break;
                              case 23:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] В подразделение приглашают только игроков."));
                                    return;
                                 }

                                 String var31 = FLPVUnitInvites.invite(var0, var22);
                                 if (var31 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var31));
                                    return;
                                 }

                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы пригласили игрока §e" + var21 + " §fв свое подразделение."));
                              case 24:
                              case 25:
                              default:
                                 break;
                              case 26:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] В подразделение назначают только игроков."));
                                    return;
                                 }

                                 int var30;
                                 try {
                                    var30 = Integer.parseInt(var3 == null ? "" : var3.trim());
                                 } catch (NumberFormatException var19) {
                                    return;
                                 }

                                 if (var30 < 0 || var30 >= FLPVRanks.Subdivision.values().length) {
                                    return;
                                 }

                                 String var11 = FLPVFactionApp.setUnit(var0, var22.getUUID(), var30);
                                 if (var11 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var11));
                                    return;
                                 }

                                 FLPVRanks.Subdivision var12 = FLPVRanks.Subdivision.byId(var30);
                                 ServerNetworkHelper.sendUnitsToAll(var0.server);
                                 var22.refreshTabListName();
                                 FLPVActionLog.log(var0.getGameProfile().getName(), var21, "назначил в подразделение", var12.getTag());
                                 String var13 = var12 == FLPVRanks.Subdivision.NONE
                                    ? "выведен из подразделения"
                                    : "назначен в §e" + var12.getFullName() + " §7[" + var12.getTag() + "]";
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fИгрок §e" + var21 + " §f" + var13 + "§f."));
                                 var22.sendSystemMessage(Component.literal("§6[Подразделение] §fВы " + var13 + "§f (" + var0.getGameProfile().getName() + ")."));
                                 break;
                              case 27:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Проситься в отряд можно только к игроку."));
                                    return;
                                 }

                                 String var29 = FLPVSquads.askCheck(var0, var22);
                                 if (var29 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var29));
                                    return;
                                 }

                                 registerOffer(var0, var22, var1);
                                 FLPVNetwork.CHANNEL
                                    .send(
                                       PacketDistributor.PLAYER.with(() -> var22),
                                       new FLPVIncomingOfferPacket(
                                          var0.getId(),
                                          var0.getGameProfile().getName(),
                                          var1,
                                          "Боец §b" + var0.getGameProfile().getName() + " §fпросится к вам в отряд."
                                       )
                                    );
                                 var0.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы попросились в отряд к §e" + var21 + "§f."));
                                 break;
                              case 28:
                              case 29:
                                 if (var22 == null) {
                                    return;
                                 }

                                 String var28 = var1 == 28 ? FLPVPrisoners.take(var0, var22) : FLPVPrisoners.allowRevive(var0, var22);
                                 if (var28 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var28));
                                 }
                                 break;
                              case 30:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Казнить можно только игрока."));
                                    return;
                                 }

                                 String var27 = FLPVExecution.start(var0, var22);
                                 if (var27 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Казнь] " + var27));
                                 }
                                 break;
                              case 31:
                                 if (var22 == null) {
                                    var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Понизить можно только игрока рядом."));
                                 } else {
                                    String var26 = FLPVOrgs.changePmcRank(var0, var22.getUUID(), -1);
                                    if (var26 != null) {
                                       var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var26));
                                    }
                                 }
                                 break;
                              case 32:
                              case 33:
                              case 34:
                              case 35:
                                 String var25 = var22 == null ? "Это можно только с игроком." : FLPVCouples.act(var0, var22, var1);
                                 if (var25 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Пара] " + var25));
                                 }
                                 break;
                              case 36:
                              case 37:
                                 String var10 = var22 == null
                                    ? "Это можно только с игроком."
                                    : (var1 == 36 ? FLPVGroups.invite(var0, var22) : FLPVGroups.remove(var0, var22.getGameProfile().getName()));
                                 if (var10 != null) {
                                    var0.sendSystemMessage(Component.literal("§c[Группа] " + var10));
                                 }
                           }
                        }
                     }
                  }
               } else if (var4 instanceof ServerPlayer var5) {
                  String var6 = var1 == 24 ? FLPVKpzVehicles.load(var0, var5) : FLPVKpzVehicles.unload(var0, var5);
                  if (var6 != null) {
                     var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var6));
                  }
               } else {
                  var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Сажать в технику и высаживать можно только игроков."));
               }
            }
         }
      }
   }

   private static String immediateLabel(int var0) {
      return switch (var0) {
         case 1 -> "показал паспорт";
         case 2 -> "попросил паспорт";
         case 3 -> "показал отчётную книгу";
         case 4 -> "попросил отчётную книгу";
         case 5 -> "показал трудовую карточку";
         case 6 -> "попросил трудовую карточку";
         case 7 -> "показал лицензии";
         case 8 -> "попросил лицензии";
         case 9 -> "показал удостоверение";
         default -> null;
         case 11 -> "снял наручники";
         case 12 -> "обыск: паспорт";
         case 13 -> "обыск: лицензии";
         case 15 -> "обыск: удостоверение";
      };
   }

   private static String offerName(int var0) {
      return switch (var0) {
         case 1, 2 -> "паспорт";
         case 3, 4 -> "отчётная книга";
         case 5, 6 -> "трудовая карточка";
         case 7, 8 -> "лицензии";
         case 9 -> "удостоверение";
         default -> "";
         case 18 -> "обмен";
         case 19 -> "приглашение в ЧВК/ССО";
         case 20, 21, 22 -> null;
         case 23 -> "приглашение в подразделение";
         case 27 -> "просьба вступить в отряд";
      };
   }

   private static void confiscateBotWallet(ServerPlayer var0, FLPVDummyEntity var1) {
      int var2 = var1.walletDollars();
      int var3 = var1.walletMaterials();
      if (var2 > 0 || var3 > 0) {
         FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var4 != null && var2 > 0) {
            FLPVBank.note(var0.getGameProfile().getName(), "Обыск");
            var4.dollars = (int)Math.min(2147483647L, (long)var4.dollars + var2);
            FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
         }

         int var5 = var3 > 0 ? FLPVMaterials.add(var0, var3) : 0;
         var1.clearWallet();
         FLPVUserDataManager.triggerSync(var0);
         FLPVMaterials.sync(var0);
         var0.sendSystemMessage(
            Component.literal(
               "§a[Обыск] При обыске бота изъято: " + (var2 > 0 ? var2 + " $" : "") + (var2 > 0 && var5 > 0 ? ", " : "") + (var5 > 0 ? var5 + " троф." : "")
            )
         );
      }
   }

   private static boolean isOfferAction(int var0) {
      return switch (var0) {
         case 1, 2, 3, 4, 5, 6, 7, 8, 9, 19, 23, 27 -> true;
         default -> false;
      };
   }

   public static boolean offerCooldownPassed(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_OFFER.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 15000L) {
         long var4 = (15000L - (var1 - var3)) / 1000L + 1L;
         var0.displayClientMessage(Component.literal("§c[Взаимодействие] Предлагать можно раз в 15 секунд. Подождите ещё " + var4 + " с."), true);
         return false;
      } else {
         LAST_OFFER.put(var0.getUUID(), var1);
         return true;
      }
   }

   private static String offerKey(UUID var0, UUID var1, int var2) {
      return var0 + ">" + var1 + ":" + var2;
   }

   public static void registerOffer(ServerPlayer var0, ServerPlayer var1, int var2) {
      long var3 = System.currentTimeMillis();
      if (PENDING_OFFERS.size() > 512) {
         PENDING_OFFERS.values().removeIf(var2x -> var2x < var3);
      }

      PENDING_OFFERS.put(offerKey(var0.getUUID(), var1.getUUID(), var2), var3 + 60000L);
   }

   private static boolean consumeOffer(ServerPlayer var0, ServerPlayer var1, int var2) {
      Long var3 = PENDING_OFFERS.remove(offerKey(var0.getUUID(), var1.getUUID(), var2));
      return var3 != null && var3 >= System.currentTimeMillis();
   }

   public static void onPlayerLeave(UUID var0) {
      String var1 = var0.toString();
      PENDING_OFFERS.keySet().removeIf(var1x -> var1x.contains(var1));
      FLPVFines.forget(var0);
      FLPVLicenses.forget(var0);
      FLPVUnitInvites.forget(var0);
      FLPVCouples.forget(var0);
      FLPVGroups.forget(var0);
      LAST_OFFER.remove(var0);
   }

   private static boolean seniorSearch(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return true;
      } else if (FLPVPmcFaction.isMember(var0.getUUID())) {
         return true;
      } else if (!FLPVTeams.teamOf(var0).isPlayable()) {
         return false;
      } else if (FLPVOrgs.ssoMember(var0.getUUID())) {
         return true;
      } else {
         FLPVRanks.Rank var1 = FLPVLevels.getRank(var0.getUUID());
         return var1 != null && var1.isOfficer()
            || FLPVUnits.isCommander(var0.getUUID())
            || FLPVFactionApp.isLeader(var0)
            || FLPVPosts.highPost(var0.getUUID());
      }
   }

   private static boolean isOfficer(ServerPlayer var0) {
      return FLPVKpz.canArrest(var0);
   }

   private static void handleSelfDocumentView(ServerPlayer var0, int var1) {
      switch (var1) {
         case 0:
         case 1:
            sendPassport(var0, var0, true);
            break;
         case 2:
         case 4:
         case 6:
         case 8:
         default:
            sendPassport(var0, var0, true);
            break;
         case 3:
            sendReportBook(var0, var0, true);
            break;
         case 5:
            sendWorkBook(var0, var0, true);
            break;
         case 7:
            sendLicenses(var0, var0, true);
            break;
         case 9:
            sendUdo(var0, var0, true);
      }
   }

   public static void openPassport(ServerPlayer var0, ServerPlayer var1, FLPVUserDataManager.UserData var2, FLPVTeam var3, FLPVRanks.Rank var4) {
      sendPassport(var0, var1, var0.getUUID().equals(var1.getUUID()));
   }

   public static void sendPassport(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      if (var2) {
         FLPVRecruitPath.onOwnDocument(var1, 1);
      }

      UUID var3 = var0.getUUID();
      String var4 = var0.getGameProfile().getName();
      String[] var5 = splitName(var4);
      FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var3, var4);
      String var7 = var6 != null && var6.firstName != null && !var6.firstName.isBlank() ? var6.firstName : var5[0];
      String var8 = var6 != null && var6.lastName != null && !var6.lastName.isBlank() ? var6.lastName : var5[1];
      String var9 = var6 != null && var6.factionJoinDate != null && !var6.factionJoinDate.isBlank() ? var6.factionJoinDate : "30.09.2026";
      FLPVTeam var10 = FLPVTeams.teamOf(var3);
      int var11 = FLPVLevels.getRankXp(var3);
      int var12 = FLPVLevels.getRankIndex(var11);
      String var13 = var10 != FLPVTeam.NONE ? FLPVLevels.getRankNameForIndex(var12) : "Гражданский";
      String var14 = String.valueOf(FLPVPlayerIds.idOf(var3, var4));
      boolean var15 = var12 >= 1 || var10 != FLPVTeam.NONE;
      String var16 = var10 != FLPVTeam.NONE ? var10.label() : "ТАВРИДСКАЯ ФЕДЕРАЦИЯ";
      FLPVOrgs.Org var17 = FLPVOrgs.of(var3);
      boolean var18 = var17 != null && var17.isPmc();
      if (var18) {
         var16 = "ЛИЦЕНЗИЯ ЧВК «" + var17.name + "»";
         var13 = "Участник ЧВК";
      }

      String var19 = var10 == FLPVTeam.RED ? "Сектор Восток" : (var10 == FLPVTeam.BLUE ? "Сектор Запад" : "г. Таврид (ТАВРИДСКАЯ ФЕДЕРАЦИЯ)");
      boolean var20 = var6 != null && var6.firstName != null && !var6.firstName.isBlank() && var6.lastName != null && !var6.lastName.isBlank();
      FLPVPassportSyncPacket var21 = new FLPVPassportSyncPacket(
         var3,
         var4,
         var7,
         var8,
         var14,
         var18 ? FLPVTeam.NONE.ordinal() : var10.ordinal(),
         var16,
         var12,
         var13,
         var15,
         var19,
         var9,
         var2,
         var20 ? var6.age : 0,
         var20 ? var6.gender : "",
         var20 ? FLPVSignatureData.fromBase64(var6.signature) : new byte[0],
         var20
      );
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var21);
   }

   private static void sendReportBook(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      if (var2) {
         FLPVRecruitPath.onOwnDocument(var1, 2);
      }

      PromotionData.PromotionView var3 = FLPVPromotion.buildView(var0);
      ServerNetworkHelper.openReportBook(var1, var3);
   }

   private static String donorMark(FLPVUserDataManager.UserData var0) {
      return var0 != null && var0.unitFree ? "\nДОНАТ: ВСЕ ЛИЦЕНЗИИ" : "";
   }

   private static void sendWorkBook(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      UUID var3 = var0.getUUID();
      FLPVTeam var4 = FLPVTeams.teamOf(var3);
      int var5 = FLPVLevels.getRankIndex(FLPVLevels.getRankXp(var3));
      String var6 = FLPVLevels.getRankNameForIndex(var5);
      FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var3, var0.getGameProfile().getName());
      String var8 = var7 != null && var7.factionJoinDate != null && !var7.factionJoinDate.isBlank() ? var7.factionJoinDate : "30.09.2026";
      FLPVDocumentSyncPacket var9 = new FLPVDocumentSyncPacket(
         2,
         var3,
         var0.getGameProfile().getName(),
         var4.ordinal(),
         var4.label(),
         var5,
         var6,
         var2,
         var8 + "\n" + FLPVLicenses.documentPayload(var3, var7 != null && var7.unitFree) + donorMark(var7),
         FLPVServiceRecord.card(var3, var0.getGameProfile().getName(), true)
      );
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var9);
   }

   private static void sendLicenses(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      UUID var3 = var0.getUUID();
      FLPVTeam var4 = FLPVTeams.teamOf(var3);
      int var5 = FLPVLevels.getRankIndex(FLPVLevels.getRankXp(var3));
      String var6 = FLPVLevels.getRankNameForIndex(var5);
      FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var3, var0.getGameProfile().getName());
      boolean var8 = var7 != null && var7.unitFree;
      String var9 = FLPVLicenses.documentPayload(var3, var8) + donorMark(var7);
      FLPVDocumentSyncPacket var10 = new FLPVDocumentSyncPacket(
         3,
         var3,
         var0.getGameProfile().getName(),
         var4.ordinal(),
         var4.label(),
         var5,
         var6,
         var2,
         var9,
         FLPVServiceRecord.card(var3, var0.getGameProfile().getName(), true)
      );
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var10);
   }

   private static void sendUdo(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      UUID var3 = var0.getUUID();
      FLPVTeam var4 = FLPVTeams.teamOf(var3);
      int var5 = FLPVLevels.getRankIndex(FLPVLevels.getRankXp(var3));
      String var6 = FLPVLevels.getRankNameForIndex(var5);
      String var7 = "СЛУЖЕБНОЕ УДОСТОВЕРЕНИЕ\nПредъявитель является официальным представителем подразделения " + var4.label() + " в звании " + var6;
      FLPVDocumentSyncPacket var8 = new FLPVDocumentSyncPacket(4, var3, var0.getGameProfile().getName(), var4.ordinal(), var4.label(), var5, var6, var2, var7);
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var8);
   }

   private static void sendDummyPassport(FLPVDummyEntity var0, ServerPlayer var1) {
      UUID var2 = var0.getUUID();
      String var3 = var0.getSkinName();
      String[] var4 = splitName(var3);
      FLPVTeam var5 = FLPVTeam.byId(var0.getFactionId());
      if (var5 == null || var5 == FLPVTeam.NONE) {
         var5 = FLPVTeam.BLUE;
      }

      byte var6 = 1;
      String var7 = FLPVLevels.getRankNameForIndex(var6);
      String var8 = String.format("%08d", Math.abs(var2.hashCode() % 100000000));
      boolean var9 = true;
      FLPVPassportSyncPacket var10 = new FLPVPassportSyncPacket(
         var2,
         var3,
         var4[0],
         var4[1],
         var8,
         var5.ordinal(),
         var5.label(),
         var6,
         var7,
         var9,
         var5 == FLPVTeam.RED ? "Сектор Восток" : "Сектор Запад",
         "01.01.2026",
         false
      );
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var10);
   }

   private static void sendDummyReportBook(FLPVDummyEntity var0, ServerPlayer var1) {
      UUID var2 = var0.getUUID();
      FLPVTeam var3 = FLPVTeam.byId(var0.getFactionId());
      if (var3 == null || var3 == FLPVTeam.NONE) {
         var3 = FLPVTeam.BLUE;
      }

      byte var4 = 1;
      String var5 = FLPVLevels.getRankNameForIndex(var4);
      ArrayList var6 = new ArrayList();
      var6.add(
         new PromotionData.TaskView("dummy_kpp", "Дежурство на КПП (30 мин)", "Отстоять на посту КПП 30 минут.", "TIMER_IN_ZONE", 1800, 900, false, 0, "")
      );
      PromotionData.PromotionView var7 = new PromotionData.PromotionView(
         var0.getSkinName(),
         var3.label(),
         var4,
         var5,
         "PVT",
         "TAC",
         "Тактический взвод",
         "alpha",
         false,
         var4 + 1,
         FLPVLevels.getRankNameForIndex(var4 + 1),
         "PFC",
         false,
         var6
      );
      ServerNetworkHelper.openReportBook(var1, var7);
   }

   private static void sendDummyWorkBook(FLPVDummyEntity var0, ServerPlayer var1) {
      UUID var2 = var0.getUUID();
      FLPVTeam var3 = FLPVTeam.byId(var0.getFactionId());
      if (var3 == null || var3 == FLPVTeam.NONE) {
         var3 = FLPVTeam.BLUE;
      }

      byte var4 = 1;
      String var5 = FLPVLevels.getRankNameForIndex(var4);
      FLPVDocumentSyncPacket var6 = new FLPVDocumentSyncPacket(2, var2, var0.getSkinName(), var3.ordinal(), var3.label(), var4, var5, false, "01.01.2026");
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var6);
   }

   private static void sendDummyLicenses(FLPVDummyEntity var0, ServerPlayer var1) {
      UUID var2 = var0.getUUID();
      FLPVTeam var3 = FLPVTeam.byId(var0.getFactionId());
      if (var3 == null || var3 == FLPVTeam.NONE) {
         var3 = FLPVTeam.BLUE;
      }

      byte var4 = 1;
      String var5 = FLPVLevels.getRankNameForIndex(var4);
      String var6 = "ЛИЦЕНЗИИ\nweapon|1|Штаб|01.01.2026\nground|1|Штаб|01.01.2026\nair|1|Штаб|01.01.2026";
      FLPVDocumentSyncPacket var7 = new FLPVDocumentSyncPacket(3, var2, var0.getSkinName(), var3.ordinal(), var3.label(), var4, var5, false, var6);
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var7);
   }

   private static void sendDummyUdo(FLPVDummyEntity var0, ServerPlayer var1) {
      UUID var2 = var0.getUUID();
      FLPVTeam var3 = FLPVTeam.byId(var0.getFactionId());
      if (var3 == null || var3 == FLPVTeam.NONE) {
         var3 = FLPVTeam.BLUE;
      }

      byte var4 = 1;
      String var5 = FLPVLevels.getRankNameForIndex(var4);
      String var6 = "СЛУЖЕБНОЕ УДОСТОВЕРЕНИЕ\nПредъявитель является официальным представителем подразделения " + var3.label() + " в звании " + var5;
      FLPVDocumentSyncPacket var7 = new FLPVDocumentSyncPacket(4, var2, var0.getSkinName(), var3.ordinal(), var3.label(), var4, var5, false, var6);
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var7);
   }

   public static void handleOfferResponse(ServerPlayer var0, int var1, int var2, boolean var3) {
      if (var0 != null && var0.isAlive()) {
         Entity var4 = var0.level().getEntity(var1);
         if (var4 == null || !var4.isAlive()) {
            var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Игрок/бот больше недоступен."));
         } else if (var4 instanceof FLPVDummyEntity var7) {
            if (!var3) {
               var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Вы отклонили предложение от бота §e" + var7.getSkinName()));
            } else {
               var0.sendSystemMessage(Component.literal("§a[Взаимодействие] Вы приняли предложение от бота §e" + var7.getSkinName()));
               switch (var2) {
                  case 1:
                  case 2:
                     sendDummyPassport(var7, var0);
                     break;
                  case 3:
                  case 4:
                     sendDummyReportBook(var7, var0);
                     break;
                  case 5:
                  case 6:
                     sendDummyWorkBook(var7, var0);
                     break;
                  case 7:
                  case 8:
                     sendDummyLicenses(var7, var0);
                     break;
                  case 9:
                     sendDummyUdo(var7, var0);
                  case 10:
                  case 11:
                  case 12:
                  case 13:
                  case 14:
                  case 15:
                  case 16:
                  case 17:
                  default:
                     break;
                  case 18:
                     var0.sendSystemMessage(Component.literal("§a[FLPV] Бот §e" + var7.getSkinName() + " §aготов к сделке."));
               }
            }
         } else if (!(var4 instanceof ServerPlayer var5 && var5.isAlive())) {
            var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Игрок больше недоступен."));
         } else if (FLPVCouples.offerType(var2)) {
            FLPVCouples.answer(var0, var5, var2, var3);
         } else if (var2 == 36) {
            FLPVGroups.answer(var0, var5, var3);
         } else if (consumeOffer(var5, var0, var2)) {
            if (!var3) {
               FLPVActionLog.log(var0.getGameProfile().getName(), var5.getGameProfile().getName(), "отклонил предложение", offerName(var2));
               var5.sendSystemMessage(Component.literal("§c[Взаимодействие] Игрок §e" + var0.getGameProfile().getName() + " §cотклонил ваше предложение."));
            } else {
               FLPVActionLog.log(var0.getGameProfile().getName(), var5.getGameProfile().getName(), "принял предложение", offerName(var2));
               if (var5.distanceToSqr(var0) > 64.0) {
                  var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Игрок находится слишком далеко."));
               } else {
                  var5.sendSystemMessage(Component.literal("§a[Взаимодействие] Игрок §e" + var0.getGameProfile().getName() + " §aпринял ваше предложение."));
                  switch (var2) {
                     case 1:
                        sendPassport(var5, var0, false);
                        break;
                     case 2:
                        sendPassport(var0, var5, false);
                        break;
                     case 3:
                        sendReportBook(var5, var0, false);
                        break;
                     case 4:
                        sendReportBook(var0, var5, false);
                        break;
                     case 5:
                        sendWorkBook(var5, var0, false);
                        break;
                     case 6:
                        sendWorkBook(var0, var5, false);
                        break;
                     case 7:
                        sendLicenses(var5, var0, false);
                        break;
                     case 8:
                        sendLicenses(var0, var5, false);
                        break;
                     case 9:
                        sendUdo(var5, var0, false);
                     case 10:
                     case 11:
                     case 12:
                     case 13:
                     case 14:
                     case 15:
                     case 16:
                     case 17:
                     case 20:
                     case 21:
                     case 22:
                     case 24:
                     case 25:
                     case 26:
                     default:
                        break;
                     case 18:
                        FLPVServerTradeManager.startSession(var5, var0);
                        break;
                     case 19:
                        FLPVOrgs.acceptInvite(var5, var0);
                        break;
                     case 23:
                        FLPVUnitInvites.accept(var5, var0);
                        break;
                     case 27:
                        String var6 = FLPVSquads.joinSquadOf(var5, var0);
                        if (var6 != null) {
                           var5.sendSystemMessage(Component.literal("§c[Отряд] " + var6));
                           var0.sendSystemMessage(Component.literal("§c[Отряд] " + var6));
                        } else {
                           var5.sendSystemMessage(Component.literal("§a[Отряд] Вы в отряде бойца §e" + var0.getGameProfile().getName() + "§a."));
                           var0.sendSystemMessage(Component.literal("§a[Отряд] §e" + var5.getGameProfile().getName() + " §aтеперь в вашем отряде."));
                           ServerNetworkHelper.sendSquadsToAll(var5.server);
                        }
                  }
               }
            }
         }
      }
   }

   private static String[] splitName(String var0) {
      if (var0 != null && !var0.isBlank()) {
         String[] var1 = var0.split("_");
         return var1.length >= 2 ? new String[]{var1[0], var1[1]} : new String[]{var0, "—"};
      } else {
         return new String[]{"Гражданин", "Штата"};
      }
   }
}
