package com.flpv.faction;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVLicenceGates;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.interaction.FLPVServerInteractionHandler;
import com.flpv.server.network.ServerNetworkHelper;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVUnitInvites {
   public static final int ACTION = 23;
   public static final int MIN_RANK_LEVEL = 0;
   private static final long TTL_MS = 60000L;
   private static final Map<String, long[]> PENDING = new ConcurrentHashMap<>();
   public static final int INVITE_RANK_LEVEL = FLPVUnits.DEPUTY_RANK.level();

   private FLPVUnitInvites() {
   }

   private static String key(UUID var0, UUID var1) {
      return var0 + ">" + var1;
   }

   public static FLPVRanks.Subdivision commandedUnit(ServerPlayer var0) {
      if (var0 == null) {
         return FLPVRanks.Subdivision.NONE;
      } else {
         FLPVRanks.Subdivision var1 = FLPVUnits.commanderUnit(var0.getUUID());
         if (var1 != FLPVRanks.Subdivision.NONE) {
            return var1;
         } else {
            return FLPVLevels.getRankLevel(var0.getUUID()) >= INVITE_RANK_LEVEL ? FLPVUnits.getUnit(var0.getUUID()) : FLPVRanks.Subdivision.NONE;
         }
      }
   }

   public static String check(ServerPlayer var0, ServerPlayer var1) {
      FLPVRanks.Subdivision var2 = commandedUnit(var0);
      if (var2 == FLPVRanks.Subdivision.NONE) {
         return "Приглашать в подразделение может его командир или боец подразделения от лейтенанта.";
      } else if (var1 != null && var1 != var0) {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         if (!var3.isPlayable() || FLPVTeams.teamOf(var1) != var3) {
            return "Приглашать можно только бойцов своей стороны.";
         } else if (FLPVOrgs.of(var1.getUUID()) != null) {
            return "Игрок состоит в ЧВК или ССО: подразделение ему не нужно.";
         } else if (FLPVLevels.getRankLevel(var1.getUUID()) < 0) {
            return "Новобранцев в подразделение не берут: нужно звание не ниже рядового.";
         } else {
            FLPVRanks.Subdivision var4 = FLPVUnits.getUnit(var1.getUUID());
            if (var4 == var2) {
               return "Игрок уже в вашем подразделении.";
            } else if (var4 != FLPVRanks.Subdivision.NONE) {
               return "Игрок уже в подразделении " + var4.getTag() + ": перевести его может только лидер стороны.";
            } else {
               String var5 = FLPVUnitLimits.refusal(var3, var2);
               return var5 != null ? var5 : FLPVLicenceGates.unitJoinRefusal(var1, var1.getUUID(), var2);
            }
         }
      } else {
         return "Себя приглашать не нужно.";
      }
   }

   public static String invite(ServerPlayer var0, ServerPlayer var1) {
      String var2 = check(var0, var1);
      if (var2 != null) {
         return var2;
      } else {
         FLPVRanks.Subdivision var3 = commandedUnit(var0);
         long var4 = System.currentTimeMillis();
         if (PENDING.size() > 256) {
            PENDING.values().removeIf(var2x -> var2x[1] < var4);
         }

         PENDING.put(key(var0.getUUID(), var1.getUUID()), new long[]{var3.getId(), var4 + 60000L});
         FLPVServerInteractionHandler.registerOffer(var0, var1, 23);
         String var6 = var0.getGameProfile().getName();
         FLPVNetwork.CHANNEL
            .send(
               PacketDistributor.PLAYER.with(() -> var1),
               new FLPVIncomingOfferPacket(
                  var0.getId(), var6, 23, "§b" + var6 + " §fзовёт вас в подразделение §e" + var3.getFullName() + " §7[" + var3.getTag() + "]"
               )
            );
         FLPVActionLog.log(var6, var1.getGameProfile().getName(), "пригласил в подразделение", var3.getTag());
         return null;
      }
   }

   public static void accept(ServerPlayer var0, ServerPlayer var1) {
      long[] var2 = PENDING.remove(key(var0.getUUID(), var1.getUUID()));
      FLPVRanks.Subdivision var3 = commandedUnit(var0);
      if (var2 != null && var2[1] >= System.currentTimeMillis() && var3 != FLPVRanks.Subdivision.NONE && var3.getId() == (int)var2[0]) {
         String var4 = check(var0, var1);
         if (var4 != null) {
            var1.sendSystemMessage(Component.literal("§c[Подразделение] " + var4));
            var0.sendSystemMessage(Component.literal("§c[Подразделение] " + var4));
         } else {
            String var5 = var0.getGameProfile().getName();
            FLPVFactionLog.asActor(var5, () -> FLPVUnits.setUnit(var1.getUUID(), var3));
            ServerNetworkHelper.sendUnitsToAll(var0.server);
            var1.refreshTabListName();
            FLPVActionLog.log(var1.getGameProfile().getName(), var5, "вступил в подразделение", var3.getTag());
            var1.sendSystemMessage(
               Component.literal(
                  "§6[Подразделение] §fВы вступили в §e" + var3.getFullName() + " §7[" + var3.getTag() + "]§f. Бонусы подразделения действуют."
               )
            );
            var0.sendSystemMessage(Component.literal("§6[Подразделение] §e" + var1.getGameProfile().getName() + " §fвступил в ваше подразделение."));
         }
      } else {
         var1.sendSystemMessage(Component.literal("§c[Подразделение] Приглашение уже недействительно."));
      }
   }

   public static void forget(UUID var0) {
      String var1 = var0.toString();
      PENDING.keySet().removeIf(var1x -> var1x.contains(var1));
   }
}
