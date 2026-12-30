package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVDossier;
import com.flpv.faction.FLPVRoster;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVLicenses;
import com.flpv.server.FLPVOnboarding;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVSquads;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVPlayerReset {
   private FLPVPlayerReset() {
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("resetplayer").requires(var0x -> var0x.hasPermission(3)))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player())
                     .executes(
                        var0x -> {
                           ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "§e[Сброс] "
                                       + var1.getGameProfile().getName()
                                       + " станет новичком: сторона, звание, ЧВК/подразделение/отряд, лицензии, деньги, БО, статистика, прокачка, техника ангара, вещи и путь новобранца обнулятся. FP-коины и донат останутся. Подтвердить: §f/fp resetplayer "
                                       + var1.getGameProfile().getName()
                                       + " confirm"
                                 ),
                                 false
                              );
                           return 1;
                        }
                     ))
                  .then(
                     Commands.literal("confirm")
                        .executes(
                           var0x -> {
                              ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                              List var2 = reset(var1, ((CommandSourceStack)var0x.getSource()).getTextName());
                              String var3 = var1.getGameProfile().getName();
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§a[Сброс] " + var3 + " обнулён как новичок." + (var2.isEmpty() ? "" : " §e" + String.join(" ", var2))
                                    ),
                                    true
                                 );
                              return 1;
                           }
                        )
                  )
            )
      );
   }

   static List<String> reset(ServerPlayer var0, String var1) {
      List var2 = resetData(var0.getServer(), var0.getUUID(), var0.getGameProfile().getName(), var0, var1);
      String var3 = var0.getGameProfile().getName();
      var0.getInventory().clearContent();
      var0.getEnderChestInventory().clearContent();
      var0.setExperienceLevels(0);
      var0.setExperiencePoints(0);
      FLPV.LOGGER.info("[FLPV] resetplayer: {} reset {} to a newcomer", var1, var3);
      FLPVActionLog.log(var1, var3, "обнулил игрока как новичка", "");
      var0.connection.disconnect(Component.literal("Ваш профиль обнулён администрацией. Зайдите снова: вы начнёте как новичок."));
      return var2;
   }

   static List<String> resetData(MinecraftServer var0, UUID var1, String var2, ServerPlayer var3, String var4) {
      ArrayList var5 = new ArrayList();
      if (FLPVOrgs.of(var1) != null) {
         String var6 = FLPVOrgs.kickAdmin(var0, var4, var1);
         if (FLPVOrgs.of(var1) != null) {
            var5.add("ЧВК/ССО не снята: " + var6);
         }
      }

      if (var3 != null) {
         try {
            FLPVSquads.leave(var3);
         } catch (Exception var19) {
         }
      }

      dropPosts(var0, var1, var2, var5);
      if (FLPVUnits.getUnit(var1) != FLPVRanks.Subdivision.NONE || FLPVUnits.isCommander(var1)) {
         FLPVUnits.removeUnit(var1);
      }

      FLPVRoster.remove(var1);
      if (FLPVTeams.teamOf(var1) != FLPVTeam.NONE) {
         FLPVTeams.clearTeam(var1);
      }

      if (FLPVLevels.getRankLevel(var1) != FLPVRanks.Rank.RECRUIT.level()) {
         FLPVLevels.setRank(var1, FLPVRanks.Rank.RECRUIT);
      }

      if (FLPVLevels.getPersistentLevelXp(var1) > 0) {
         FLPVLevels.setPersistentLevelXp(var1, 0);
      }

      FLPVSkills.clear(var1);
      FLPVDossier.clear(var1);
      FLPVServiceRecord.clear(var1);
      FLPVLicenses.revokeAll(var1);
      FLPVOnboarding.clearPending(var1);
      FLPVRecruitPath.newcomerAgain(var1);
      int var20 = 0;

      for (FLPVHangarStore.Vehicle var8 : new ArrayList<>(FLPVHangarStore.personal(var1))) {
         if (var8 != null && !var8.donate && FLPVHangarStore.removePersonal(var1, var8.id)) {
            var20++;
         }
      }

      if (var20 > 0) {
         var5.add("Из ангара убрано машин: " + var20 + ".");
      }

      FLPVUserDataManager.UserData var21 = FLPVUserDataManager.getUserData(var1, var2);
      if (var21 != null) {
         long var22 = var21.lastSeenAt;
         String var10 = var21.profileUuid;
         FLPVUserDataManager.UserData var11 = FLPVRewipe.fresh(var21, false);

         for (Field var15 : FLPVUserDataManager.UserData.class.getFields()) {
            int var16 = var15.getModifiers();
            if (!Modifier.isStatic(var16) && !Modifier.isFinal(var16)) {
               try {
                  var15.set(var21, var15.get(var11));
               } catch (IllegalAccessException var18) {
               }
            }
         }

         var21.lastSeenAt = var22;
         var21.profileUuid = var10 == null ? "" : var10;
         FLPVUserDataManager.saveUserData(var2, var21);
      }

      return var5;
   }

   private static void dropPosts(MinecraftServer var0, UUID var1, String var2, List<String> var3) {
      if (var0 != null) {
         try {
            for (FLPVTeam var7 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
               if (var1.equals(FLPVCommandRoles.generalUuid(var7)) || var1.equals(FLPVTeamLeaderManager.getLeaderUuid(var7))) {
                  FLPVCommandRoles.takeGeneral(var0, var7.configName());
                  var3.add("Снят с генерала (" + var7.label() + ").");
               }

               if (var2 != null && FLPVCommandRoles.isDeputy(var1, var7) && !FLPVTeam.parse(var2).isPlayable()) {
                  FLPVCommandRoles.takeDeputy(var0, var2);
                  var3.add("Снят с зам. генерала (" + var7.label() + ").");
               }
            }

            if (var2 != null && FLPVCommandRoles.takeCommander(var0, var2).ok()) {
               var3.add("Снят с командира подразделения.");
            }
         } catch (Exception var8) {
            FLPV.LOGGER.warn("[FLPV] reset of {}: the posts were not all taken", var2, var8);
         }
      }
   }
}
