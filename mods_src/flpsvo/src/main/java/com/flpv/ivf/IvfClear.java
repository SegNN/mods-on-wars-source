package com.flpv.ivf;

import com.flpv.FLPV;
import com.flpv.convoy.ConvoyRuntime;
import com.flpv.convoy.ConvoyScheduler;
import com.flpv.hangar.FLPVHangarSessions;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.ugon.FLPVUgonka;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class IvfClear {
   private IvfClear() {
   }

   private static boolean isUgonka(UUID var0) {
      return FLPVUgonka.isUgonkaCar(var0) || FLPVUgonka.isLocked(var0);
   }

   private static Set<String> perebivCars() {
      HashSet var0 = new HashSet();

      for (Entry var2 : FLPVHangarStore.allOut()) {
         FLPVHangarStore.Vehicle var3 = (FLPVHangarStore.Vehicle)var2.getValue();
         if (var3.temporary() && "OUT".equals(var3.status) && var3.outEntity != null && !var3.outEntity.isEmpty()) {
            var0.add(var3.outEntity);
         }
      }

      return var0;
   }

   public static IvfClear.Scan scan(MinecraftServer var0) {
      IvfClear.Scan var1 = new IvfClear.Scan();
      Set var2 = perebivCars();
      var1.convoys = ConvoyRuntime.activeCount();

      for (ServerLevel var4 : var0.getAllLevels()) {
         String var5 = var4.dimension().location().toString();

         for (Entity var7 : var4.getAllEntities()) {
            if (!(var7 instanceof Player) && !var7.isRemoved() && IvfFleet.isIvfVehicle(var7)) {
               UUID var8 = var7.getUUID();
               if (FLPVHangarSessions.isShowroomEntity(var8)) {
                  var1.showroom++;
               } else if (isUgonka(var8)) {
                  var1.ugonka++;
               } else if (var2.contains(var8.toString())) {
                  var1.perebiv++;
               } else {
                  if (!ConvoyRuntime.knows(var8) && !var7.getTags().contains("flpv_convoy")) {
                     var1.plain.add(var7);
                  } else {
                     var1.convoy.add(var7);
                  }

                  var1.models.merge(IvfFleet.modelId(var7), 1, Integer::sum);
                  var1.dims.merge(var5, 1, Integer::sum);
               }
            }
         }
      }

      return var1;
   }

   public static void execute(MinecraftServer var0, IvfClear.Scan var1) {
      var0.tell(new TickTask(var0.getTickCount(), () -> {
         if (ConvoyRuntime.activeCount() > 0) {
            ConvoyScheduler.stop(var0, "all", null);
         }

         for (List<Entity> var3 : List.of(var1.convoy, var1.plain)) {
            for (Entity var5 : var3) {
               if (!var5.isRemoved() && IvfFleet.isIvfVehicle(var5)) {
                  UUID var6 = var5.getUUID();
                  if (!isUgonka(var6) && !FLPVHangarSessions.isShowroomEntity(var6)) {
                     IvfFleet.remove(var5);
                  }
               }
            }
         }
      }));
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("ivfclear").executes(var0x -> preview((CommandSourceStack)var0x.getSource())))
                     .then(Commands.literal("confirm").executes(var0x -> run((CommandSourceStack)var0x.getSource())))
               )
         );
   }

   private static String modelsLine(IvfClear.Scan var0) {
      ArrayList<Entry<String, Integer>> var1 = new ArrayList<>(var0.models.entrySet());
      var1.sort((var0x, var1x) -> {
         int var2x = Integer.compare(var1x.getValue(), var0x.getValue());
         return var2x != 0 ? var2x : var0x.getKey().compareTo(var1x.getKey());
      });
      StringBuilder var2 = new StringBuilder();
      int var3 = 0;

      for (Entry<String, Integer> var5 : var1) {
         if (var3 >= 12) {
            break;
         }

         String var6 = IvfFleet.name(var5.getKey());
         var2.append(var3++ == 0 ? "" : ", ").append(var6 != null && !var6.isEmpty() ? var6 : var5.getKey()).append(" ×").append(var5.getValue());
      }

      if (var1.size() > var3) {
         var2.append(" и ещё ").append(var1.size() - var3).append(" моделей");
      }

      return var2.toString();
   }

   private static String dimsLine(IvfClear.Scan var0) {
      StringBuilder var1 = new StringBuilder();

      for (Entry var3 : var0.dims.entrySet()) {
         var1.append(var1.length() == 0 ? "" : ", ").append((String)var3.getKey()).append(": ").append(var3.getValue());
      }

      return var1.toString();
   }

   private static String keptLine(IvfClear.Scan var0) {
      return "угонок " + var0.ugonka + ", перебитых Перебойщиком " + var0.perebiv + (var0.showroom > 0 ? ", экспонатов ангара " + var0.showroom : "");
   }

   private static int preview(CommandSourceStack var0) {
      if (!IvfFleet.available()) {
         var0.sendFailure(Component.literal("§c[IVF] Мод техники IVF не загружен: чистить нечего."));
         return 0;
      } else {
         IvfClear.Scan var1 = scan(var0.getServer());
         var0.sendSuccess(
            () -> Component.literal(
               "§6[IVF] Очистка техники, ПРЕВЬЮ (ничего не удалено): будет убрано машин §e" + var1.removable() + "§6 (только в загруженных чанках)."
            ),
            false
         );
         if (var1.removable() > 0) {
            var0.sendSuccess(() -> Component.literal("§7По измерениям: §f" + dimsLine(var1)), false);
            var0.sendSuccess(() -> Component.literal("§7По моделям: §f" + modelsLine(var1)), false);
            if (!var1.convoy.isEmpty()) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§7Конвойных машин: §f"
                        + var1.convoy.size()
                        + "§7 (конвоев на дороге: "
                        + var1.convoys
                        + "; уйдут вместе с ботами и ящиком, как /fp convoy stop all)"
                  ),
                  false
               );
            }
         }

         var0.sendSuccess(
            () -> Component.literal(
               "§7Останутся: §f" + keptLine(var1) + "§7. Хранилище ангара и заказы не трогаются; пассажиры выходят живыми, груз пропадает."
            ),
            false
         );
         var0.sendSuccess(() -> Component.literal(var1.removable() > 0 ? "§eУдалить: §f/fp ivfclear confirm" : "§7Удалять нечего."), false);
         return var1.removable();
      }
   }

   private static int run(CommandSourceStack var0) {
      if (!IvfFleet.available()) {
         var0.sendFailure(Component.literal("§c[IVF] Мод техники IVF не загружен: чистить нечего."));
         return 0;
      } else {
         MinecraftServer var1 = var0.getServer();
         IvfClear.Scan var2 = scan(var1);
         int var3 = var2.removable();
         if (var3 > 0) {
            execute(var1, var2);
         }

         var0.sendSuccess(
            () -> Component.literal(
               "§a[IVF] Убрано машин: §e"
                  + var3
                  + "§a (из них конвойных "
                  + var2.convoy.size()
                  + "). Угонок осталось: §e"
                  + var2.ugonka
                  + "§a, перебитых Перебойщиком: §e"
                  + var2.perebiv
                  + (var2.showroom > 0 ? "§a, экспонатов ангара: §e" + var2.showroom : "")
                  + "§a."
            ),
            true
         );
         FLPVActionLog.log(
            var0.getTextName(),
            "Техника IVF",
            "очистка /fp ivfclear confirm",
            "убрано " + var3 + " (конвой " + var2.convoy.size() + "), угонок осталось " + var2.ugonka + ", Перебойщик " + var2.perebiv
         );
         FLPV.LOGGER
            .info(
               "[IVF] {} ran /fp ivfclear confirm: {} vehicles removed ({} of convoys), {} ugonka and {} perebiv cars stay",
               new Object[]{var0.getTextName(), var3, var2.convoy.size(), var2.ugonka, var2.perebiv}
            );
         return var3;
      }
   }

   public static final class Scan {
      public final List<Entity> plain = new ArrayList<>();
      public final List<Entity> convoy = new ArrayList<>();
      public final Map<String, Integer> models = new HashMap<>();
      public final Map<String, Integer> dims = new LinkedHashMap<>();
      public int ugonka;
      public int perebiv;
      public int showroom;
      public int convoys;

      public int removable() {
         return this.plain.size() + this.convoy.size();
      }
   }
}
