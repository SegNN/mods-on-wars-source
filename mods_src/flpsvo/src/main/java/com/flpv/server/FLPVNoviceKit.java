package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVArsenal;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.item.FLPVItems;
import com.flpv.kit.KitBasics;
import com.flpv.kit.KitData;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVCarryLimits;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class FLPVNoviceKit {
   public static final int EVERY_MIN = 30;
   private static final int BANDAGES = 5;
   private static final int SPARE_MAGS = 3;
   private static final int BELOW = FLPVRanks.Rank.SPECIALIST.level();
   private static final String DIED = "FlpvKitDied";
   private static final String TOLD = "FlpvKitTold";
   private static final String AT = "FlpvKitAt";
   private static final String TAG = "§6[Набор] §f";
   public static volatile long testNow;

   private FLPVNoviceKit() {
   }

   private static long now() {
      return testNow > 0L ? testNow : System.currentTimeMillis();
   }

   private static String closed(ServerPlayer var0) {
      if (FLPVOrgs.noRank(var0.getUUID())) {
         return "Наборы выдают бойцам РФ и НАТО. Броня для ЧВК бесплатная, она в шкафчике.";
      } else if (!FLPVTeams.teamOf(var0).isPlayable()) {
         return "Сначала выберите сторону.";
      } else if (FLPVLevels.getRankLevel(var0.getUUID()) >= BELOW) {
         return "Наборы выдают до звания «" + FLPVRanks.Rank.SPECIALIST.getDisplayName() + "».";
      } else if (FLPVNewbies.keepsItems(var0)) {
         long var1 = Math.max(60L, 28800L - FLPVNewbies.played(var0));
         return "Ваши вещи пока не выпадают при смерти. Наборы откроются через " + var1 / 3600L + " ч " + var1 % 3600L / 60L + " мин игры.";
      } else {
         return null;
      }
   }

   private static long waitMs(ServerPlayer var0) {
      long var1 = FLPVNewbies.persisted(var0).getLong("FlpvKitAt");
      return var1 <= 0L ? 0L : Math.max(0L, Math.min(var1 + 1800000L - now(), 1800000L));
   }

   static String refusal(ServerPlayer var0) {
      String var1 = closed(var0);
      if (var1 != null) {
         return var1;
      } else if (!FLPVNewbies.persisted(var0).getBoolean("FlpvKitDied")) {
         return "Набор выдают после смерти, когда вещи выпали.";
      } else {
         long var2 = waitMs(var0);
         if (var2 > 0L) {
            return "Следующий набор через " + (var2 + 59999L) / 60000L + " мин.";
         } else {
            return FLPVGunKeep.mayGiveBack(var0) && !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVKpz.isCuffed(var0.getUUID())
               ? null
               : "Сейчас набор взять нельзя.";
         }
      }
   }

   static void died(ServerPlayer var0) {
      if (closed(var0) == null) {
         CompoundTag var1 = FLPVNewbies.persisted(var0);
         var1.putBoolean("FlpvKitDied", true);
         var1.remove("FlpvKitTold");
      }
   }

   static void tick(ServerPlayer var0) {
      CompoundTag var1 = FLPVNewbies.persisted(var0);
      if (var1.getBoolean("FlpvKitDied") && !var1.getBoolean("FlpvKitTold") && refusal(var0) == null) {
         var1.putBoolean("FlpvKitTold", true);
         var0.sendSystemMessage(
            Component.literal("§6[Набор] §fВещи выпали? Возьмите набор бойца: ")
               .append(Component.literal("§a[ПОЛУЧИТЬ НАБОР]").withStyle(var0x -> var0x.withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/kits"))))
               .append(Component.literal(" §7или команда /kits"))
         );
      }
   }

   static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register((LiteralArgumentBuilder)Commands.literal("kits").executes(var0x -> give((CommandSourceStack)var0x.getSource())));
   }

   private static int give(CommandSourceStack var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
         String var8 = refusal(var1);
         List<ItemStack> var3 = var8 == null ? things(var1) : List.of();
         if (var8 == null) {
            var8 = FLPVCarryLimits.problem(var1, var3, List.of());
         }

         if (var8 != null) {
            var0.sendFailure(Component.literal("§6[Набор] §f§c" + var8));
            return 0;
         } else {
            CompoundTag var4 = FLPVNewbies.persisted(var1);
            var4.putLong("FlpvKitAt", now());
            var4.remove("FlpvKitDied");
            var4.remove("FlpvKitTold");
            int var5 = KitBasics.dress(var1);

            for (ItemStack var7 : var3) {
               if (!var7.isEmpty() && !var1.getInventory().add(var7) && !var7.isEmpty()) {
                  var1.drop(var7, false);
               }
            }

            var1.inventoryMenu.broadcastChanges();
            var1.sendSystemMessage(
               Component.literal(
                  "§6[Набор] §fВыданы оружие с патронами, бинты, аптечка и лопата"
                     + (var5 > 0 ? ", броня надета на вас" : "")
                     + ". Следующий набор после смерти, не раньше чем через 30 мин."
               )
            );
            FLPVActionLog.log(var1.getGameProfile().getName(), "Набор новичка", "взял /kits", var3.size() + " предм., надето " + var5);
            return 1;
         }
      } else {
         return 0;
      }
   }

   private static List<ItemStack> things(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      FLPVArsenal.Gun var3 = null;

      for (String var7 : new String[]{"rifle", "carbine", "smg", "pistol"}) {
         for (FLPVArsenal.Gun var9 : FLPVArsenal.side(var2.configName())) {
            if (var3 == null && var9.tier() == 1 && var7.equals(var9.cls())) {
               var3 = var9;
            }
         }
      }

      try {
         FLPVRecruitPath.addGun(var1, var3, 3);
         if (!var1.isEmpty()) {
            KitData.markLocker((ItemStack)var1.get(0));
         }
      } catch (Throwable var10) {
         FLPV.LOGGER.warn("[FLPV] /kits: the gun for {} failed", var0.getGameProfile().getName(), var10);
      }

      var1.add(new ItemStack((ItemLike)FLPVItems.BANDAGE.get(), 5));
      var1.add(new ItemStack((ItemLike)FLPVItems.MEDKIT.get()));
      if (!var0.getInventory().contains(new ItemStack((ItemLike)FLPVItems.SHOVEL.get()))) {
         var1.add(new ItemStack((ItemLike)FLPVItems.SHOVEL.get()));
      }

      return var1;
   }
}
