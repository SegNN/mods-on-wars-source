package com.flpv.client.gui;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVDownedBodyGuard;
import com.flpv.client.FLPVRadioClient;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.couple.CoupleClient;
import com.flpv.client.group.GroupClient;
import com.flpv.client.gui.menu.AdminApp;
import com.flpv.client.gui.rp.FLPVFineDialog;
import com.flpv.client.gui.rp.FLPVLicenseIssueDialog;
import com.flpv.client.gui.rp.FLPVPayDialog;
import com.flpv.client.gui.work.QuickWheel;
import com.flpv.client.hangar.FLPVHangarClient;
import com.flpv.client.hud.FLPVPlayerCardHud;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.hud.FLPVVehicleFlipHud;
import com.flpv.client.interaction.FLPVInteractionContext;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.OrgState;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.kpz.FLPVKpzDialog;
import com.flpv.compat.voicechat.RadioMode;
import com.flpv.data.FLPVRanks;
import com.flpv.kpz.FLPVExecution;
import com.flpv.kpz.FLPVKpzVehicles;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVPlayerInteractionPacket;
import com.flpv.network.interaction.FLPVTradePacket;
import com.flpv.server.FLPVUnits;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FLPVRadialMenuScreen extends Screen {
   private FLPVRadialMenuScreen.MenuState menuState = FLPVRadialMenuScreen.MenuState.ROOT;
   private final FLPVInteractionContext context;
   private float openProgress = 0.0F;
   private float swapProgress = 1.0F;
   private boolean isClosing = false;
   private long lastNanos = 0L;
   private boolean lastCanStore;
   private boolean lastCanInvite;
   private List<Player> unloadChoices = new ArrayList<>();
   private int hoveredSector = -1;
   private boolean centerHovered = false;
   private final List<FLPVRadialMenuScreen.RadialSector> sectors = new ArrayList<>();
   private final QuickWheel wheel = new QuickWheel();

   public FLPVRadialMenuScreen() {
      super(Component.literal("Быстрое меню"));
      this.context = FLPVInteractionContext.createFromCurrentRaycast();
      FLPVHangarClient.askCanStore();
      AppsClient.send("org", 1);
      if (this.context != null && this.context.hasTarget() && this.context.targetUuid() != null) {
         FLPVPlayerCardHud.prefetch(this.context.targetUuid());
      }

      if (this.inArms()) {
         this.menuState = FLPVRadialMenuScreen.MenuState.PAIR_SUB;
      }

      this.rebuildSectors();
      this.swapProgress = 1.0F;
   }

   private boolean inArms() {
      Minecraft var1 = Minecraft.getInstance();
      if (this.context != null && this.context.hasTarget() && var1.level != null && var1.player != null) {
         Entity var2 = var1.level.getEntity(this.context.targetEntityId());
         return var2 != null && (CarryClient.inMyArms(var2) || var1.player.getVehicle() == var2);
      } else {
         return false;
      }
   }

   private FLPVRadialMenuScreen.RadialSector pairSector(List<FLPVRadialMenuScreen.RadialSector> var1, String var2, String var3, String var4, int var5) {
      return new FLPVRadialMenuScreen.RadialSector(var2, var3, String.valueOf(var1.size() + 1), var4, () -> {
         this.closeMenu();
         FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(var5, this.context.targetEntityId(), ""));
      });
   }

   private List<FLPVRadialMenuScreen.RadialSector> pairSectors() {
      ArrayList var1 = new ArrayList();
      Minecraft var2 = Minecraft.getInstance();
      if (this.context != null && this.context.hasTarget() && var2.level != null && var2.player != null && CoupleClient.enabled()) {
         if (var2.level.getEntity(this.context.targetEntityId()) instanceof Player var3) {
            UUID var7 = var3.getUUID();
            if (this.inArms()) {
               boolean var8 = CarryClient.inMyArms(var3);
               var1.add(this.pairSector(var1, var8 ? "ПОСТАВИТЬ НА ЗЕМЛЮ" : "СЛЕЗТЬ С РУК", "ИЛИ КЛАВИША SHIFT", "pair_down", 33));
               return var1;
            } else {
               boolean var5 = CoupleClient.mine(var7);
               if (CoupleClient.of(var7) != null && (var5 || FLPVClientData.relationOf(var3) >= 0)) {
                  if (var5) {
                     var1.add(this.pairSector(var1, "ОБНЯТЬ", "СВОЮ ПАРУ", "pair_hug", 34));
                     var1.add(this.pairSector(var1, "ПОЦЕЛОВАТЬ", "В ЩЁКУ", "pair_kiss", 35));
                  }

                  if (CoupleClient.woman(var7)) {
                     var1.add(this.pairSector(var1, "ВЗЯТЬ НА РУКИ", var5 ? "SHIFT: ПОСТАВИТЬ" : "ОНА ДОЛЖНА СОГЛАСИТЬСЯ", "pair_carry", 33));
                  }

                  int var6 = CoupleClient.kind(var2.player.getUUID());
                  if (var5 && var6 == 1) {
                     var1.add(
                        this.pairSector(
                           var1, "ПРЕДЛОЖИТЬ БРАК", CoupleClient.hasRing() ? "СВАДЬБА " + CoupleClient.price() : "НУЖНО КОЛЬЦО С ЗАВОДА", "pair_ring", 32
                        )
                     );
                  } else if (var6 == 0 && CoupleClient.kind(var7) == 0) {
                     var1.add(this.pairSector(var1, "ПРЕДЛОЖИТЬ ВСТРЕЧАТЬСЯ", "СТАТЬ ПАРОЙ", "pair", 32));
                  }

                  return var1;
               } else {
                  return var1;
               }
            }
         } else {
            return var1;
         }
      } else {
         return var1;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static boolean sideLeader() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player == null) {
         return false;
      } else {
         UUID var1 = var0.player.getUUID();
         return var0.player.hasPermissions(2) || FLPVClientData.isTeamLeader(var1) || FLPVClientData.isGeneral(var1) || FLPVClientData.isDeputyGeneral(var1);
      }
   }

   private static boolean militaryPolice() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player == null ? false : var0.player.hasPermissions(2) || FLPVClientData.getPlayerUnit(var0.player.getUUID()) == FLPVRanks.Subdivision.VP;
   }

   private boolean canInviteTarget() {
      if (this.context != null && this.context.hasTarget() && OrgState.canInvite()) {
         Minecraft var1 = Minecraft.getInstance();
         return var1.level != null && var1.level.getEntity(this.context.targetEntityId()) instanceof Player;
      } else {
         return false;
      }
   }

   private boolean canInviteToUnit() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && this.context != null && this.context.hasTarget()) {
         boolean var2 = FLPVClientData.getPlayerUnit(var1.player.getUUID()) != FLPVRanks.Subdivision.NONE
            && FLPVClientData.knownPlayerRankLevel(var1.player.getUUID()) >= FLPVUnits.DEPUTY_RANK.level();
         if (!FLPVClientData.isUnitCommander(var1.player.getUUID()) && !var2) {
            return false;
         } else if (var1.level.getEntity(this.context.targetEntityId()) instanceof Player var3) {
            return FLPVClientData.getPlayerUnit(var3.getUUID()) != FLPVRanks.Subdivision.NONE
               ? false
               : FLPVClientData.knownPlayerRankLevel(var3.getUUID()) != 0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean canExecute() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && this.context != null && this.context.hasTarget()) {
         if (var1.level.getEntity(this.context.targetEntityId()) instanceof Player var2) {
            if (!FLPVKpzClient.isCuffed(var2.getUUID()) || FLPVKpzClient.isPrisoner(var2.getUUID())) {
               return false;
            } else if (!var1.player.hasPermissions(2) && FLPVClientData.relationOf(var2) > 0) {
               return false;
            } else {
               double var7 = var2.getX() - var1.player.getX();
               double var5 = var2.getZ() - var1.player.getZ();
               return Math.sqrt(var7 * var7 + var5 * var5) > 3.0 ? false : FLPVExecution.isKnife(var1.player.getMainHandItem());
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void rebuildSectors() {
      this.sectors.clear();
      this.hoveredSector = -1;
      this.centerHovered = false;
      this.swapProgress = 0.0F;
      Minecraft var1 = Minecraft.getInstance();
      boolean var2 = this.context != null && this.context.hasTarget();
      int var3 = var2 ? this.context.targetEntityId() : -1;
      if (this.menuState == FLPVRadialMenuScreen.MenuState.ROOT) {
         if (!var2) {
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПАСПОРТ", "ПОСМОТРЕТЬ ПАСПОРТ", "1", "passport", () -> {
               this.closeMenu();
               FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(1, -1, ""));
            }));
            List var4 = cuffedInAimedVehicle(var1);
            if (!var4.isEmpty()) {
               this.unloadChoices = var4;
               String var5 = var4.size() == 1 ? ((Player)var4.get(0)).getGameProfile().getName() : "ЗАДЕРЖАННЫХ: " + var4.size();
               this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ВЫСАДИТЬ", var5, "2", "vehicle_out", () -> {
                  if (this.unloadChoices.size() == 1) {
                     this.closeMenu();
                     FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(25, this.unloadChoices.get(0).getId(), ""));
                  } else {
                     this.menuState = FLPVRadialMenuScreen.MenuState.UNLOAD_SUB;
                     this.rebuildSectors();
                  }
               }));
            } else {
               this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОБМЕН", "ВЫБРАТЬ ИГРОКА", "2", "exchange", () -> {
                  if (var1.player != null) {
                     var1.player.displayClientMessage(Component.literal("§eНаведите прицел на игрока для совершения обмена."), true);
                  }

                  this.closeMenu();
               }));
            }

            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ТРУДОВАЯ КАРТОЧКА", "ПОСМОТРЕТЬ ТРУДОВУЮ", "3", "workbook", () -> {
               this.closeMenu();
               FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(5, -1, ""));
            }));
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОТЧЁТНАЯ КНИГА", "ПОСМОТРЕТЬ ОТЧЁТНУЮ", "4", "report", () -> {
               this.closeMenu();
               FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(3, -1, ""));
            }));
            this.lastCanStore = FLPVHangarClient.canStore();
            if (this.lastCanStore) {
               this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ЗАВЕЗТИ ТЕХНИКУ", "ПОСТАВИТЬ В АНГАР", "5", "hangar", () -> {
                  this.menuState = FLPVRadialMenuScreen.MenuState.STORE_SUB;
                  this.rebuildSectors();
               }));
            }

            int var18 = FLPVVehicleFlipHud.findNearbyOverturned(var1);
            if (var18 >= 0) {
               this.sectors
                  .add(
                     new FLPVRadialMenuScreen.RadialSector(
                        "ПЕРЕВЕРНУТЬ", "ПОСТАВИТЬ ТЕХНИКУ НА КОЛЁСА", String.valueOf(this.sectors.size() + 1), "flip", () -> {
                           this.closeMenu();
                           if (!FLPVVehicleFlipHud.startAuto(var18) && var1.player != null) {
                              var1.player.displayClientMessage(Component.literal("§c[Техника] Не получилось: подойдите ближе или зажмите ПКМ на технике."), true);
                           }
                        }
                     )
                  );
            }

            if (FLPVRadioClient.canUse(RadioMode.SQUAD)) {
               this.sectors
                  .add(new FLPVRadialMenuScreen.RadialSector("РАЦИЯ", "ВЫБРАТЬ, ВКЛЮЧИТЬ, ВЫКЛЮЧИТЬ", String.valueOf(this.sectors.size() + 1), "radio", () -> {
                     this.menuState = FLPVRadialMenuScreen.MenuState.RADIO_SUB;
                     this.rebuildSectors();
                  }));
            }

            if (GroupClient.size() > 0) {
               this.sectors
                  .add(
                     new FLPVRadialMenuScreen.RadialSector(
                        "ГРУППА ДРУЗЕЙ", GroupClient.size() + " ИЗ 12", String.valueOf(this.sectors.size() + 1), "group", () -> {
                           this.closeMenu();
                           if (var1.player != null) {
                              var1.player.connection.sendCommand("group list");
                           }
                        }
                     )
                  );
            }

            this.sectors
               .add(new FLPVRadialMenuScreen.RadialSector("ОБРАЩЕНИЕ", "ЖАЛОБА / ВОПРОС АДМИНАМ", String.valueOf(this.sectors.size() + 1), "ask", () -> {
                  this.closeMenu();
                  if (var1.player != null) {
                     var1.player.connection.sendCommand("report");
                  }
               }));
         } else {
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПАСПОРТ", "ПОКАЗАТЬ / ПОПРОСИТЬ", "1", "passport", () -> {
               this.menuState = FLPVRadialMenuScreen.MenuState.PASSPORT_SUB;
               this.rebuildSectors();
            }));
            Entity var11 = var1.level == null ? null : var1.level.getEntity(var3);
            if (this.canExecute()) {
               this.sectors.add(new FLPVRadialMenuScreen.RadialSector("КАЗНИТЬ", "НОЖОМ · ВРАГ В НАРУЧНИКАХ", "2", "execute", () -> {
                  this.closeMenu();
                  FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(30, var3, ""));
               }));
            } else if (var11 instanceof Player var19 && FLPVDownedBodyGuard.isDowned(var3) && FLPVClientData.relationOf(var19) != 1) {
               this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОДНЯТЬ ВРАГА", "ПОТОМ ЗАЖМИ ПКМ НА ТЕЛЕ", "2", "lift", () -> {
                  this.closeMenu();
                  FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(29, var3, ""));
               }));
            } else {
               this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОБМЕН / ПЕРЕДАЧА", "ВЕЩИ, ДОЛЛАРЫ", "2", "exchange", () -> {
                  this.menuState = FLPVRadialMenuScreen.MenuState.MONEY_SUB;
                  this.rebuildSectors();
               }));
            }

            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ТРУДОВАЯ КАРТОЧКА", "ПОКАЗАТЬ / ПОПРОСИТЬ", "3", "workbook", () -> {
               this.menuState = FLPVRadialMenuScreen.MenuState.WORKBOOK_SUB;
               this.rebuildSectors();
            }));
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОТЧЁТНАЯ КНИГА", "ПОКАЗАТЬ / ПОПРОСИТЬ", "4", "report", () -> {
               this.menuState = FLPVRadialMenuScreen.MenuState.REPORT_SUB;
               this.rebuildSectors();
            }));
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ФРАКЦИОННЫЕ", "ДЕЙСТВИЯ ОФИЦЕРА", "5", "faction", () -> {
               this.menuState = FLPVRadialMenuScreen.MenuState.FACTION_SUB;
               this.rebuildSectors();
            }));
            if (this.context.targetUuid() != null && (FLPVClientData.squad() == null || !FLPVClientData.squad().hasSquad())) {
               this.sectors
                  .add(
                     new FLPVRadialMenuScreen.RadialSector("В ОТРЯД", "ПОПРОСИТЬСЯ В ЕГО ОТРЯД", String.valueOf(this.sectors.size() + 1), "org_invite", () -> {
                        this.closeMenu();
                        FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(27, var3, ""));
                     })
                  );
            }

            if (var11 instanceof Player var20 && FLPVClientData.relationOf(var20) >= 0) {
               boolean var6 = GroupClient.mine(var20.getUUID());
               if (var6 ? GroupClient.leads() : GroupClient.size() < 12) {
                  this.sectors
                     .add(
                        new FLPVRadialMenuScreen.RadialSector(
                           var6 ? "УБРАТЬ ИЗ ГРУППЫ" : "В ГРУППУ ДРУЗЕЙ",
                           var6 ? "ДРУГ ИЗ ВАШЕЙ ГРУППЫ" : "ОН ДОЛЖЕН СОГЛАСИТЬСЯ",
                           String.valueOf(this.sectors.size() + 1),
                           var6 ? "group_out" : "group_add",
                           () -> {
                              this.closeMenu();
                              FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(var6 ? 37 : 36, var3, ""));
                           }
                        )
                     );
               }
            }

            this.lastCanInvite = this.canInviteTarget();
            if (this.lastCanInvite) {
               String var21 = OrgState.orgTag();
               this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПРИГЛАСИТЬ В " + var21, "ЗВАТЬ В СВОЮ ОРГАНИЗАЦИЮ", "6", "org_invite", () -> {
                  this.closeMenu();
                  FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(19, var3, ""));
               }));
            }

            if (!this.pairSectors().isEmpty()) {
               this.sectors
                  .add(
                     new FLPVRadialMenuScreen.RadialSector(
                        "ПАРА",
                        CoupleClient.mine(this.context.targetUuid()) ? "ОБНЯТЬ / НА РУКИ" : "ПРЕДЛОЖИТЬ / НА РУКИ",
                        String.valueOf(this.sectors.size() + 1),
                        "pair",
                        () -> {
                           this.menuState = FLPVRadialMenuScreen.MenuState.PAIR_SUB;
                           this.rebuildSectors();
                        }
                     )
                  );
            }

            if (var1.player != null && var1.player.hasPermissions(2) && this.context.targetName() != null && !this.context.targetName().isBlank()) {
               String var22 = this.context.targetName();
               this.sectors
                  .add(new FLPVRadialMenuScreen.RadialSector("СТАТИСТИКА", "АДМИН-ПАНЕЛЬ: " + var22, String.valueOf(this.sectors.size() + 1), "stats", () -> {
                     this.closeMenu();
                     AdminApp.focusName = var22;
                     if (var1.player != null) {
                        var1.player.connection.sendCommand("adminpanel");
                     }
                  }));
            }
         }
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.PAIR_SUB) {
         this.sectors.addAll(this.pairSectors());
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", "ВЕРНУТЬСЯ В МЕНЮ", String.valueOf(this.sectors.size() + 1), "back", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.ROOT;
            this.rebuildSectors();
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.MONEY_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОБМЕН ВЕЩАМИ", "ПРЕДЛОЖИТЬ ОБМЕН", "1", "exchange", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVTradePacket(1, var3, this.context.targetUuid(), this.context.targetName(), 0, 0, false, false, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПЕРЕДАТЬ ДОЛЛАРЫ", "ПЕРЕВОД ИГРОКУ", "2", "pay_dollar", () -> {
            this.closeMenu();
            var1.setScreen(new FLPVPayDialog(var3, this.context.targetName(), false));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", "ВЕРНУТЬСЯ В МЕНЮ", "3", "back", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.ROOT;
            this.rebuildSectors();
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.PASSPORT_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОКАЗАТЬ ПАСПОРТ", "ПРЕДЪЯВИТЬ ИГРОКУ", "1", "passport_give", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(1, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОПРОСИТЬ ПАСПОРТ", "ЗАПРОСИТЬ ДОКУМЕНТ", "2", "passport_ask", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(2, var3, ""));
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.WORKBOOK_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОКАЗАТЬ ТРУДОВУЮ", "ПРЕДЪЯВИТЬ ИГРОКУ", "1", "workbook_give", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(5, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОПРОСИТЬ ТРУДОВУЮ", "ЗАПРОСИТЬ ДОКУМЕНТ", "2", "workbook_ask", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(6, var3, ""));
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.REPORT_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОКАЗАТЬ ОТЧЁТНУЮ", "ПРЕДЪЯВИТЬ ИГРОКУ", "1", "report_give", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(3, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОПРОСИТЬ ОТЧЁТНУЮ", "ЗАПРОСИТЬ ДОКУМЕНТ", "2", "report_ask", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(4, var3, ""));
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.FACTION_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОКАЗАТЬ УДО", "СЛУЖЕБНОЕ УДОСТОВЕРЕНИЕ", "1", "udo", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(9, var3, ""));
         }));
         if (this.context.targetUuid() != null && FLPVKpzClient.isCuffed(this.context.targetUuid())) {
            boolean var44 = true;
         } else {
            boolean var10000 = false;
         }

         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАРУЧНИКИ", "НАДЕТЬ / СНЯТЬ / КОНВОЙ", "2", "cuff", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.CUFF_SUB;
            this.rebuildSectors();
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОБЫСК", "ОСМОТР ДОКУМЕНТОВ/ВЕЩЕЙ", "3", "search", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.SEARCH_SUB;
            this.rebuildSectors();
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ВЫДАТЬ ПОВЫШЕНИЕ", "ПРИСВОИТЬ ЗВАНИЕ", "4", "rank", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(16, var3, ""));
         }));
         if (OrgState.isPmcLeader()) {
            this.sectors
               .add(new FLPVRadialMenuScreen.RadialSector("ПОНИЗИТЬ В ЧВК", "СНЯТЬ ЗВАНИЕ БОЙЦА", String.valueOf(this.sectors.size() + 1), "rank_down", () -> {
                  this.closeMenu();
                  FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(31, var3, ""));
               }));
            if (!militaryPolice()) {
               boolean var23 = this.context.targetUuid() != null && FLPVKpzClient.isCuffed(this.context.targetUuid());
               this.sectors
                  .add(
                     new FLPVRadialMenuScreen.RadialSector(
                        "КПЗ ЧВК", var23 ? "БЛАНК ЗАДЕРЖАНИЯ" : "СНАЧАЛА НАРУЧНИКИ", String.valueOf(this.sectors.size() + 1), "kpz", () -> {
                           this.closeMenu();
                           if (!var23) {
                              var1.player.displayClientMessage(Component.literal("§cСначала наденьте на бойца наручники."), true);
                           } else {
                              var1.setScreen(new FLPVKpzDialog(var3, this.context.targetName()));
                           }
                        }
                     )
                  );
            }
         }

         if (this.canExecute()) {
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("КАЗНИТЬ", "НОЖОМ", String.valueOf(this.sectors.size() + 1), "execute", () -> {
               this.closeMenu();
               FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(30, var3, ""));
            }));
         }

         if (this.canInviteToUnit()) {
            FLPVRanks.Subdivision var24 = FLPVClientData.getPlayerUnit(var1.player.getUUID());
            this.sectors
               .add(
                  new FLPVRadialMenuScreen.RadialSector(
                     "ПРИГЛАСИТЬ В " + var24.getTag(), "ПОДРАЗДЕЛЕНИЕ, ОТ РЯДОВОГО", String.valueOf(this.sectors.size() + 1), "org_invite", () -> {
                        this.closeMenu();
                        FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(23, var3, ""));
                     }
                  )
               );
         }

         if (militaryPolice()) {
            this.sectors
               .add(new FLPVRadialMenuScreen.RadialSector("ВОЕННАЯ ПОЛИЦИЯ", "КПЗ / ШТРАФ / ЛИЦЕНЗИИ", String.valueOf(this.sectors.size() + 1), "vp", () -> {
                  this.menuState = FLPVRadialMenuScreen.MenuState.VP_SUB;
                  this.rebuildSectors();
               }));
         } else if (sideLeader()) {
            this.sectors
               .add(new FLPVRadialMenuScreen.RadialSector("ВЫДАТЬ ЛИЦЕНЗИЮ", "ОРУЖИЕ / ТЕХНИКА", String.valueOf(this.sectors.size() + 1), "license", () -> {
                  this.menuState = FLPVRadialMenuScreen.MenuState.LICENSE_SUB;
                  this.rebuildSectors();
               }));
         }

         if (sideLeader() && this.context.targetUuid() != null) {
            this.sectors
               .add(new FLPVRadialMenuScreen.RadialSector("ПОДРАЗДЕЛЕНИЕ", "НАЗНАЧИТЬ / ПЕРЕВЕСТИ", String.valueOf(this.sectors.size() + 1), "unit", () -> {
                  this.menuState = FLPVRadialMenuScreen.MenuState.UNIT_SUB;
                  this.rebuildSectors();
               }));
         }
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.VP_SUB) {
         boolean var12 = this.context.targetUuid() != null && FLPVKpzClient.isCuffed(this.context.targetUuid());
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОСАДИТЬ В КПЗ", var12 ? "БЛАНК ЗАДЕРЖАНИЯ" : "СНАЧАЛА НАРУЧНИКИ", "1", "kpz", () -> {
            this.closeMenu();
            if (!var12) {
               var1.player.displayClientMessage(Component.literal("§cСначала наденьте на игрока наручники."), true);
            } else {
               var1.setScreen(new FLPVKpzDialog(var3, this.context.targetName()));
            }
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ВЫПИСАТЬ ШТРАФ", "БЛАНК ШТРАФА", "2", "fine", () -> {
            this.closeMenu();
            var1.setScreen(new FLPVFineDialog(var3, this.context.targetUuid(), this.context.targetName()));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ВЫДАТЬ ЛИЦЕНЗИЮ", "ОРУЖИЕ / ТЕХНИКА", "3", "license", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.LICENSE_SUB;
            this.rebuildSectors();
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", "ВЕРНУТЬСЯ В МЕНЮ", "4", "back", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.FACTION_SUB;
            this.rebuildSectors();
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.LICENSE_SUB) {
         String[][] var13 = new String[][]{
            {"weapon", "ТАБЕЛЬНОЕ ОРУЖИЕ", "ЭКЗАМЕН: СТРЕЛЬБА"},
            {"ground", "ВОЖДЕНИЕ", "ЭКЗАМЕН: ВОЖДЕНИЕ"},
            {"air", "ВОЗДУШНАЯ ТЕХНИКА", "ВЕРТОЛЁТЫ / АВИАЦИЯ (ВС)"}
         };

         for (int var25 = 0; var25 < var13.length; var25++) {
            String var31 = var13[var25][0];
            String var7 = var13[var25][1];
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector(var13[var25][1], var13[var25][2], String.valueOf(var25 + 1), "license", () -> {
               this.closeMenu();
               var1.setScreen(new FLPVLicenseIssueDialog(var3, this.context.targetName(), var31, "ЛИЦЕНЗИЯ: " + var7));
            }));
         }

         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", militaryPolice() ? "К ВОЕННОЙ ПОЛИЦИИ" : "В МЕНЮ ФРАКЦИИ", "4", "back", () -> {
            this.menuState = militaryPolice() ? FLPVRadialMenuScreen.MenuState.VP_SUB : FLPVRadialMenuScreen.MenuState.FACTION_SUB;
            this.rebuildSectors();
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.UNIT_SUB) {
         for (FLPVRanks.Subdivision var36 : FLPVRanks.Subdivision.values()) {
            int var8 = var36.getId();
            boolean var9 = var36 == FLPVRanks.Subdivision.NONE;
            this.sectors
               .add(
                  new FLPVRadialMenuScreen.RadialSector(
                     var9 ? "БЕЗ ПОДРАЗДЕЛЕНИЯ" : var36.getTag(),
                     var9 ? "ВЫВЕСТИ ИЗ ПОДРАЗДЕЛЕНИЯ" : var36.getFullName(),
                     String.valueOf(this.sectors.size() + 1),
                     var9 ? "rank_down" : "unit",
                     () -> {
                        this.closeMenu();
                        FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(26, var3, String.valueOf(var8)));
                     }
                  )
               );
         }

         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", "В МЕНЮ ФРАКЦИИ", String.valueOf(this.sectors.size() + 1), "back", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.FACTION_SUB;
            this.rebuildSectors();
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.RADIO_SUB) {
         RadioMode[] var15 = new RadioMode[]{RadioMode.SQUAD, RadioMode.OFFICER, RadioMode.COMMANDER};
         String[] var27 = new String[]{"radio_common", "radio_officer", "radio_commander"};

         for (int var33 = 0; var33 < var15.length; var33++) {
            RadioMode var37 = var15[var33];
            if (FLPVRadioClient.canUse(var37)) {
               boolean var40 = FLPVRadioClient.isOn(var37);
               boolean var42 = FLPVRadioClient.transmitMode() == var37;
               String var10 = !var40 ? "ВЫКЛЮЧЕНА" : (var42 ? "Говорите сюда" : "ВКЛЮЧЕНА");
               this.sectors
                  .add(
                     new FLPVRadialMenuScreen.RadialSector(FLPVRadioClient.label(var37), var10, String.valueOf(this.sectors.size() + 1), var27[var33], () -> {
                        FLPVRadioClient.select(var37);
                        this.rebuildSectors();
                     }, () -> {
                        FLPVRadioClient.setOn(var37, !FLPVRadioClient.isOn(var37));
                        this.rebuildSectors();
                     }).tone(!var40 ? 0 : (var42 ? 3 : 2))
                  );
            }
         }

         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", "В ОБЩЕЕ МЕНЮ", String.valueOf(this.sectors.size() + 1), "back", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.ROOT;
            this.rebuildSectors();
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.STORE_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ЛИЧНЫЙ АНГАР", "СВОЯ КУПЛЕННАЯ ТЕХНИКА", "1", "hangar_personal", () -> {
            this.closeMenu();
            FLPVHangarClient.send(8, var0 -> var0.writeByte(0));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ФРАКЦИОННЫЙ АНГАР", "ОБЩАЯ ТЕХНИКА СТОРОНЫ", "2", "hangar_faction", () -> {
            this.closeMenu();
            FLPVHangarClient.send(8, var0 -> var0.writeByte(1));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("АНГАР ПОДРАЗДЕЛЕНИЯ", "ТОЛЬКО ДЛЯ СВОИХ", "3", "hangar_faction", () -> {
            this.closeMenu();
            FLPVHangarClient.send(8, var0 -> var0.writeByte(2));
         }));
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.CUFF_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАДЕТЬ НАРУЧНИКИ", "РУКИ ЗА СПИНУ", "1", "cuff", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(10, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("СНЯТЬ НАРУЧНИКИ", "ОСВОБОДИТЬ ИГРОКА", "2", "uncuff", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(11, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("КОНВОЙ", "ВЕСТИ / ОТПУСТИТЬ", "3", "escort", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(18, var3, ""));
         }));
         Entity var16 = var1.level == null ? null : var1.level.getEntity(var3);
         if (var16 != null && var16.isPassenger()) {
            String var28 = FLPVKpzVehicles.seatLabel(var16);
            this.sectors
               .add(new FLPVRadialMenuScreen.RadialSector("ВЫСАДИТЬ", var28.isEmpty() ? "ИЗ ТЕХНИКИ" : "ИЗ ТЕХНИКИ, " + var28, "4", "vehicle_out", () -> {
                  this.closeMenu();
                  FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(25, var3, ""));
               }));
         } else {
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ПОСАДИТЬ В ТЕХНИКУ", "ТЕХНИКА РЯДОМ (3 БЛОКА)", "4", "vehicle_in", () -> {
               this.closeMenu();
               FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(24, var3, ""));
            }));
         }

         if ((var1.level == null ? null : var1.level.getEntity(var3)) instanceof Player var34
            && FLPVKpzClient.isCuffed(var34.getUUID())
            && FLPVClientData.relationOf(var34) < 0) {
            boolean var38 = FLPVKpzClient.isPrisoner(var34.getUUID());
            this.sectors
               .add(
                  new FLPVRadialMenuScreen.RadialSector(
                     var38 ? "СТАТУС: ПЛЕННЫЙ" : "ВЗЯТЬ В ПЛЕН",
                     var38 ? "НЕ УБИВАЕТСЯ В НАРУЧНИКАХ" : "НЕ УБИВАЕТСЯ, ПОКА В НАРУЧНИКАХ",
                     "5",
                     "prisoner",
                     () -> {
                        this.closeMenu();
                        if (!var38) {
                           FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(28, var3, ""));
                        }
                     }
                  )
               );
         }
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.UNLOAD_SUB) {
         int var17 = Math.min(this.unloadChoices.size(), 6);
         boolean var30 = var17 == 1 || var17 == 3 || var17 == 4 || var17 == 5;

         for (int var35 = 0; var35 < var17; var35++) {
            Player var39 = this.unloadChoices.get(var35);
            String var41 = FLPVKpzVehicles.seatLabel(var39);
            int var43 = var39.getId();
            this.sectors
               .add(
                  new FLPVRadialMenuScreen.RadialSector(
                     var39.getGameProfile().getName(), var41.isEmpty() ? "ВЫСАДИТЬ" : "ВЫСАДИТЬ: " + var41, String.valueOf(var35 + 1), "vehicle_out", () -> {
                        this.closeMenu();
                        FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(25, var43, ""));
                     }
                  )
               );
         }

         if (var30) {
            this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", "ВЕРНУТЬСЯ В МЕНЮ", String.valueOf(var17 + 1), "back", () -> {
               this.menuState = FLPVRadialMenuScreen.MenuState.ROOT;
               this.rebuildSectors();
            }));
         }
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.SEARCH_SUB) {
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОСМОТРЕТЬ ПАСПОРТ", "ПРОВЕРИТЬ ЛИЧНОСТЬ", "1", "passport", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(12, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОСМОТРЕТЬ ЛИЦЕНЗИИ", "ПРОВЕРИТЬ РАЗРЕШЕНИЯ", "2", "license", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(13, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОСМОТРЕТЬ ИНВЕНТАРЬ", "ПРОВЕРИТЬ СНАРЯЖЕНИЕ", "3", "search", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(14, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("ОСМОТРЕТЬ УДО", "ПРОВЕРИТЬ УДОСТОВЕРЕНИЕ", "4", "udo", () -> {
            this.closeMenu();
            FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(15, var3, ""));
         }));
         this.sectors.add(new FLPVRadialMenuScreen.RadialSector("НАЗАД", "ВЕРНУТЬСЯ В МЕНЮ", "5", "back", () -> {
            this.menuState = FLPVRadialMenuScreen.MenuState.FACTION_SUB;
            this.rebuildSectors();
         }));
      }

      this.page();
   }

   private void page() {
      ArrayList var1 = new ArrayList();
      boolean var2 = this.menuState == FLPVRadialMenuScreen.MenuState.RADIO_SUB
         || this.menuState == FLPVRadialMenuScreen.MenuState.UNIT_SUB
         || this.menuState == FLPVRadialMenuScreen.MenuState.UNLOAD_SUB;

      for (FLPVRadialMenuScreen.RadialSector var4 : this.sectors) {
         var1.add(
            new QuickWheel.Item(
               var4.title, var4.subtitle, var4.badge, var4.icon, var2 && !"back".equals(var4.icon), "execute".equals(var4.icon) ? 1 : var4.tone
            )
         );
      }

      boolean var5 = this.menuState == FLPVRadialMenuScreen.MenuState.ROOT;
      ArrayList var6 = new ArrayList();
      if (this.menuState == FLPVRadialMenuScreen.MenuState.RADIO_SUB) {
         var6.add(new QuickWheel.Hint("ЛКМ", "говорить на ней"));
         var6.add(new QuickWheel.Hint("ПКМ", "включить или выключить"));
      } else if (this.sectors.size() > 1) {
         var6.add(new QuickWheel.Hint("1–" + Math.min(9, this.sectors.size()), "выбрать"));
      }

      var6.add(new QuickWheel.Hint("Esc", var5 ? "закрыть" : "назад"));
      this.wheel.page(var1, this.pageName(), this.targetName(), var5 ? "Закрыть" : "Назад", var6);
   }

   private String pageName() {
      return switch (this.menuState) {
         case ROOT -> this.context != null && this.context.hasTarget() ? "Действия с игроком" : "Быстрое меню";
         case PASSPORT_SUB -> "Паспорт";
         case WORKBOOK_SUB -> "Трудовая карточка";
         case REPORT_SUB -> "Отчётная книга";
         case FACTION_SUB -> "Служебные действия";
         case CUFF_SUB -> "Наручники";
         case SEARCH_SUB -> "Обыск";
         case STORE_SUB -> "Куда поставить технику";
         case VP_SUB -> "Военная полиция";
         case LICENSE_SUB -> "Какую лицензию выдать";
         case UNIT_SUB -> "В какое подразделение";
         case MONEY_SUB -> "Обмен и передача";
         case UNLOAD_SUB -> "Кого высадить";
         case RADIO_SUB -> "Рация";
         case PAIR_SUB -> "Пара";
      };
   }

   private String targetName() {
      return this.context != null && this.context.hasTarget()
         ? FLPVPlayerCardHud.rpNameOr(this.context.targetUuid(), this.context.targetName() == null ? "" : this.context.targetName())
         : "";
   }

   public static List<Player> cuffedInAimedVehicle(Minecraft var0) {
      Object var1 = new ArrayList();
      if (var0.player != null && var0.level != null) {
         try {
            Vec3 var2 = var0.player.getEyePosition(1.0F);
            Vec3 var3 = var2.add(var0.player.getViewVector(1.0F).scale(6.0));
            Object var4 = null;
            double var5 = Double.MAX_VALUE;

            for (Player var8 : var0.level.players()) {
               if (var8 != var0.player && var8.isPassenger() && FLPVKpzClient.isCuffed(var8.getUUID()) && !(var8.distanceToSqr(var0.player) > 400.0)) {
                  AABB var9 = FLPVKpzVehicles.vehicleBox(var8);
                  if (var9 != null) {
                     var9 = var9.inflate(0.3);
                     double var10 = var9.contains(var2) ? 0.0 : var9.clip(var2, var3).<Double>map(var2::distanceTo).orElse(Double.MAX_VALUE);
                     if (var10 < var5) {
                        var5 = var10;
                        var4 = FLPVKpzVehicles.vehicleOf(var8);
                     }
                  }
               }
            }

            if (var4 != null) {
               var1 = FLPVKpzVehicles.cuffedAboard(var0.level, var4, var0x -> FLPVKpzClient.isCuffed(var0x.getUUID()));
            }
         } catch (Throwable var12) {
         }

         return (List<Player>)var1;
      } else {
         return (List<Player>)var1;
      }
   }

   private void navigateBack() {
      if (this.menuState == FLPVRadialMenuScreen.MenuState.SEARCH_SUB
         || this.menuState == FLPVRadialMenuScreen.MenuState.CUFF_SUB
         || this.menuState == FLPVRadialMenuScreen.MenuState.VP_SUB
         || this.menuState == FLPVRadialMenuScreen.MenuState.UNIT_SUB) {
         this.menuState = FLPVRadialMenuScreen.MenuState.FACTION_SUB;
         this.rebuildSectors();
         this.playClickSound();
      } else if (this.menuState == FLPVRadialMenuScreen.MenuState.LICENSE_SUB) {
         this.menuState = militaryPolice() ? FLPVRadialMenuScreen.MenuState.VP_SUB : FLPVRadialMenuScreen.MenuState.FACTION_SUB;
         this.rebuildSectors();
         this.playClickSound();
      } else if (this.menuState != FLPVRadialMenuScreen.MenuState.ROOT) {
         this.menuState = FLPVRadialMenuScreen.MenuState.ROOT;
         this.rebuildSectors();
         this.playClickSound();
      } else {
         this.closeMenu();
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.isClosing) {
         return true;
      } else if (var1 != 256 && var1 != 89) {
         int var4 = -1;
         if (var1 >= 49 && var1 <= 57) {
            var4 = var1 - 49;
         } else if (var1 >= 321 && var1 <= 329) {
            var4 = var1 - 321;
         }

         if (var4 >= 0 && var4 < this.sectors.size()) {
            this.playClickSound();
            this.sectors.get(var4).action.run();
            return true;
         } else {
            return super.keyPressed(var1, var2, var3);
         }
      } else {
         this.navigateBack();
         return true;
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.isClosing) {
         return true;
      } else {
         if (var5 == 0) {
            this.updateHover(var1 / Math.max(1, this.width), var3 / Math.max(1, this.height));
            if (this.centerHovered) {
               this.playClickSound();
               this.navigateBack();
               return true;
            }

            if (this.hoveredSector >= 0 && this.hoveredSector < this.sectors.size()) {
               this.playClickSound();
               this.sectors.get(this.hoveredSector).action.run();
               return true;
            }
         } else if (var5 == 1) {
            this.updateHover(var1 / Math.max(1, this.width), var3 / Math.max(1, this.height));
            if (this.hoveredSector >= 0 && this.hoveredSector < this.sectors.size() && this.sectors.get(this.hoveredSector).alt != null) {
               this.playClickSound();
               this.sectors.get(this.hoveredSector).alt.run();
               return true;
            }

            this.navigateBack();
            return true;
         }

         return super.mouseClicked(var1, var3, var5);
      }
   }

   private void playClickSound() {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)FLPVSoundEvents.RADIAL_CLICK.get(), 1.0F, 0.8F));
      }
   }

   private void closeMenu() {
      this.isClosing = true;
   }

   private void updateHover(double var1, double var3) {
      int var5 = !this.isClosing && !(this.openProgress < 0.35F) && !(this.swapProgress < 0.25F) ? this.wheel.at(var1, var3) : -1;
      this.centerHovered = var5 == -2;
      this.hoveredSector = Math.max(-1, var5);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = System.nanoTime();
      float var7 = this.lastNanos == 0L ? 0.0F : Math.min(0.05F, (float)(var5 - this.lastNanos) / 1.0E9F);
      this.lastNanos = var5;
      if (this.isClosing) {
         this.openProgress = Math.max(0.0F, this.openProgress - var7 / 0.12F);
         if (this.openProgress <= 0.001F) {
            super.onClose();
            return;
         }
      } else {
         this.openProgress = Math.min(1.0F, this.openProgress + var7 / 0.16F);
      }

      this.swapProgress = Math.min(1.0F, this.swapProgress + var7 / 0.18F);
      if (this.menuState == FLPVRadialMenuScreen.MenuState.ROOT
         && this.context != null
         && this.context.hasTarget()
         && !this.isClosing
         && this.canInviteTarget() != this.lastCanInvite) {
         this.rebuildSectors();
      }

      if (this.menuState == FLPVRadialMenuScreen.MenuState.ROOT
         && (this.context == null || !this.context.hasTarget())
         && !this.isClosing
         && FLPVHangarClient.canStore() != this.lastCanStore) {
         this.rebuildSectors();
      }

      Minecraft var8 = Minecraft.getInstance();
      Window var9 = var8.getWindow();
      this.updateHover(var8.mouseHandler.xpos() / Math.max(1, var9.getScreenWidth()), var8.mouseHandler.ypos() / Math.max(1, var9.getScreenHeight()));
      this.wheel.over(this.centerHovered ? -2 : this.hoveredSector);
      this.wheel.progress(this.openProgress, this.swapProgress);
      this.wheel.name(this.targetName());
      String var10 = this.menuState == FLPVRadialMenuScreen.MenuState.ROOT && (this.context == null || !this.context.hasTarget())
         ? (FLPVRecruitPathHud.guides("docs1") ? "passport" : (FLPVRecruitPathHud.guides("docs2") ? "report" : ""))
         : "";
      int var11 = -1;

      for (int var12 = 0; var12 < this.sectors.size() && !var10.isEmpty(); var12++) {
         if (var10.equals(this.sectors.get(var12).icon)) {
            var11 = var12;
         }
      }

      this.wheel.guide(var11, var11 < 0 ? 0.0F : FLPVRecruitPathHud.pulse());
      AppHostScreen.draw(this.wheel, var1, var2, var3, var7);
   }

   private static enum MenuState {
      ROOT,
      PASSPORT_SUB,
      WORKBOOK_SUB,
      REPORT_SUB,
      FACTION_SUB,
      CUFF_SUB,
      SEARCH_SUB,
      STORE_SUB,
      VP_SUB,
      LICENSE_SUB,
      UNIT_SUB,
      MONEY_SUB,
      UNLOAD_SUB,
      RADIO_SUB,
      PAIR_SUB;
   }

   private static class RadialSector {
      final String title;
      final String subtitle;
      final String badge;
      final String icon;
      final Runnable action;
      final Runnable alt;
      int tone;

      RadialSector(String var1, String var2, String var3, String var4, Runnable var5) {
         this(var1, var2, var3, var4, var5, null);
      }

      RadialSector(String var1, String var2, String var3, String var4, Runnable var5, Runnable var6) {
         this.title = var1;
         this.subtitle = var2;
         this.badge = var3;
         this.icon = var4;
         this.action = var5;
         this.alt = var6;
      }

      FLPVRadialMenuScreen.RadialSector tone(int var1) {
         this.tone = var1;
         return this;
      }
   }
}
