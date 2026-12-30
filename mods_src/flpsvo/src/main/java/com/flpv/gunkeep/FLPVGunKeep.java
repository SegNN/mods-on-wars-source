package com.flpv.gunkeep;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.donate.FLPVDonate;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVResearch;
import com.flpv.kpz.FLPVKpz;
import com.flpv.loadout.FLPVLoadoutManager;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.server.combat.FLPVCarryLimits;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.index.CommonGunIndex;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVGunKeep {
   public static final String APP = "gkeep";
   public static final int C_STATE = 1;
   public static final int C_BUY = 2;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final String TAG = "FlpvKeep";
   public static final String KEPT = "flpv_kept_guns";
   private static FLPVGunKeep.Config config;
   private static FLPVGunKeep.State state;
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

   private FLPVGunKeep() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("gunkeep.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("gunkeep_state.json");
   }

   public static synchronized FLPVGunKeep.Config config() {
      if (config == null) {
         FLPVGunKeep.Config var0 = FLPVJson.read(configFile(), FLPVGunKeep.Config.class);
         if (var0 == null) {
            var0 = new FLPVGunKeep.Config();
            FLPVJson.write(configFile(), var0, true);
         } else if (var0.version < 2) {
            if (var0.minCoins == 150) {
               var0.minCoins = 120;
            }

            if (var0.maxCoins == 1500) {
               var0.maxCoins = 1200;
            }

            var0.version = 2;
            FLPVJson.write(configFile(), var0, true);
         }

         config = var0;
      }

      return config;
   }

   private static synchronized FLPVGunKeep.State state() {
      if (state == null) {
         FLPVGunKeep.State var0 = FLPVJson.read(stateFile(), FLPVGunKeep.State.class);
         if (var0 == null) {
            var0 = new FLPVGunKeep.State();
         }

         if (var0.players == null) {
            var0.players = new HashMap<>();
         }

         state = var0;
      }

      return state;
   }

   private static synchronized void saveState() {
      FLPVJson.write(stateFile(), state(), true);
   }

   public static synchronized void resetForTests() {
      config = null;
      state = new FLPVGunKeep.State();
      LAST.clear();
   }

   private static double clamp01(double var0) {
      return var0 < 0.0 ? 0.0 : Math.min(1.0, var0);
   }

   public static int price(FLPVArsenal.Gun var0) {
      FLPVGunKeep.Config var1 = config();
      double var2 = clamp01((double)(var0.tier() - 1) / Math.max(1, var1.topTier - 1));
      float var4 = Math.max(0.1F, var1.damageHigh - var1.damageLow);
      double var5 = clamp01((Math.min(var0.damage(), var1.damageHigh) - var1.damageLow) / var4);
      double var7 = var1.tierWeight * var2 + (1.0 - var1.tierWeight) * var5;
      long var9 = Math.round((var1.minCoins + (var1.maxCoins - var1.minCoins) * var7) / 10.0) * 10L;
      return (int)Math.max((long)var1.minCoins, Math.min((long)var1.maxCoins, var9));
   }

   public static List<FLPVGunKeep.Cand> candidates(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2 != null && var2.isPlayable()) {
         for (FLPVArsenal.Gun var4 : FLPVArsenal.side(var2.configName())) {
            if (FLPVResearch.weaponUnlocked(var0, var2, "tacz:modern_kinetic_gun", var4.nbt())) {
               var1.add(
                  new FLPVGunKeep.Cand(var4.gunId(), var4.name(), var4.tier(), var4.label(), var4.damage(), price(var4), has(var0.getUUID(), var4.gunId()))
               );
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   public static synchronized boolean has(UUID var0, String var1) {
      List<FLPVGunKeep.Bought> var2 = state().players.get(var0.toString());
      if (var2 != null) {
         for (FLPVGunKeep.Bought var4 : var2) {
            if (var4.gunId.equalsIgnoreCase(var1)) {
               return true;
            }
         }
      }

      return false;
   }

   public static synchronized int countOf(UUID var0) {
      List var1 = state().players.get(var0.toString());
      return var1 == null ? 0 : var1.size();
   }

   public static synchronized List<FLPVGunKeep.Bought> boughtOf(UUID var0) {
      List<FLPVGunKeep.Bought> var1 = state().players.get(var0.toString());
      return var1 == null ? List.of() : new ArrayList<>(var1);
   }

   private static synchronized void record(UUID var0, FLPVGunKeep.Cand var1) {
      FLPVGunKeep.Bought var2 = new FLPVGunKeep.Bought();
      var2.gunId = var1.gunId();
      var2.name = var1.name();
      var2.price = var1.price();
      var2.at = System.currentTimeMillis();
      state().players.computeIfAbsent(var0.toString(), var0x -> new ArrayList<>()).add(var2);
      saveState();
   }

   public static ItemStack makeGun(UUID var0, String var1, String var2) {
      ItemStack var3 = FLPVLoadoutManager.createGunStack(var1, var2);
      if (var3.isEmpty()) {
         return var3;
      } else {
         mark(var3, var0);
         return var3;
      }
   }

   public static void mark(ItemStack var0, UUID var1) {
      var0.getOrCreateTag().putString("FlpvKeep", var1.toString());
   }

   public static boolean isKeptBy(ItemStack var0, UUID var1) {
      return var0 != null && !var0.isEmpty() && var0.hasTag() && var1.toString().equals(var0.getTag().getString("FlpvKeep"));
   }

   private static void give(ServerPlayer var0, ItemStack var1) {
      if (!var0.getInventory().add(var1) && !var1.isEmpty()) {
         var0.drop(var1, false);
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendState(var0);
            break;
         case 2:
            String var3 = var2.readUtf(80);
            long var4 = System.currentTimeMillis();
            Long var6 = LAST.get(var0.getUUID());
            if (var6 != null && var4 - var6 < 600L) {
               return;
            }

            LAST.put(var0.getUUID(), var4);
            String var7 = buy(var0, var3);
            FLPVApps.send(var0, "gkeep", 2, var1x -> {
               var1x.writeBoolean(var7 == null);
               var1x.writeUtf(var7 == null ? "Куплено! Оружие в вашем инвентаре." : var7, 120);
            });
            sendState(var0);
            FLPVDonate.sendInventory(var0);
      }
   }

   public static void sendState(ServerPlayer var0) {
      List var1 = candidates(var0);
      FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var3 = var2 == null ? 0 : var2.coins;
      FLPVApps.send(var0, "gkeep", 1, var2x -> {
         var2x.writeVarInt(Math.min(var1.size(), 60));

         for (int var3x = 0; var3x < var1.size() && var3x < 60; var3x++) {
            FLPVGunKeep.Cand var4 = (FLPVGunKeep.Cand)var1.get(var3x);
            var2x.writeUtf(var4.gunId(), 80);
            var2x.writeUtf(var4.name(), 60);
            var2x.writeVarInt(var4.tier());
            var2x.writeUtf(var4.label() == null ? "" : var4.label(), 12);
            var2x.writeFloat(var4.damage());
            var2x.writeVarInt(var4.price());
            var2x.writeBoolean(var4.owned());
         }

         var2x.writeInt(var3);
         var2x.writeBoolean(config().enabled);
      });
   }

   public static String buy(ServerPlayer var0, String var1) {
      if (!config().enabled) {
         return "Покупка оружия сейчас отключена.";
      } else if (!mayGiveBack(var0)) {
         return "Сейчас купить нельзя: вы в КПЗ, под конвоем или наблюдаете.";
      } else {
         FLPVGunKeep.Cand var2 = null;

         for (FLPVGunKeep.Cand var4 : candidates(var0)) {
            if (var4.gunId().equalsIgnoreCase(var1)) {
               var2 = var4;
            }
         }

         if (var2 == null) {
            return "Это оружие вам недоступно: его не изучила ваша сторона.";
         } else if (var2.owned()) {
            return "Это оружие вы уже купили в этом вайпе.";
         } else {
            FLPVArsenal.Gun var11 = FLPVArsenal.byGunId(var2.gunId(), FLPVTeams.teamOf(var0).configName());
            ItemStack var12 = var11 == null ? ItemStack.EMPTY : makeGun(var0.getUUID(), var11.gunId(), var11.nbt());
            if (var12.isEmpty()) {
               return "Оружие сейчас недоступно (TaCZ не отдал ствол).";
            } else {
               String var5 = var0.getGameProfile().getName();
               synchronized (FLPVUserDataManager.class) {
                  FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var0.getUUID(), var5);
                  if (var7 == null) {
                     return "Данные игрока недоступны.";
                  }

                  if (var7.coins < var2.price()) {
                     return "Не хватает FP коинов: нужно " + var2.price() + ", у вас " + var7.coins + ".";
                  }

                  String var8 = FLPVUserDataManager.coinSpendRefusal(var0, var7);
                  if (var8 != null) {
                     return var8;
                  }

                  var7.coins = var7.coins - var2.price();
                  record(var0.getUUID(), var2);
                  FLPVUserDataManager.saveUserData(var5, var7);
                  FLPVBackendClient.syncUserDataAsync(var5, var7);
               }

               FLPVUserDataManager.triggerSync(var0);
               give(var0, var12);
               FLPVActionLog.log(
                  FLPVLogTypes.Type.DONATE_BUY,
                  var5,
                  "Донат",
                  var5 + " купил невыпадающее оружие «" + var2.name() + "» (" + var2.gunId() + ") за " + var2.price() + " FP (списано с профиля).",
                  -var2.price(),
                  "FP"
               );
               return null;
            }
         }
      }
   }

   private static CompoundTag persisted(Player var0) {
      CompoundTag var1 = var0.getPersistentData();
      if (!var1.contains("PlayerPersisted")) {
         var1.put("PlayerPersisted", new CompoundTag());
      }

      return var1.getCompound("PlayerPersisted");
   }

   public static boolean hasKept(Player var0) {
      return var0 != null && persisted(var0).contains("flpv_kept_guns", 9) && !persisted(var0).getList("flpv_kept_guns", 10).isEmpty();
   }

   public static void putAway(ServerPlayer var0, ItemStack var1) {
      store(var0, var1);
      var0.displayClientMessage(Component.literal("§e[Оружие] Невыпадающее оружие отложено: вернётся, когда при себе станет меньше стволов."), true);
   }

   private static void store(Player var0, ItemStack var1) {
      CompoundTag var2 = persisted(var0);
      ListTag var3 = var2.getList("flpv_kept_guns", 10);
      var3.add(var1.save(new CompoundTag()));
      var2.put("flpv_kept_guns", var3);
   }

   public static int keep(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();
      int var2 = 0;

      for (int var3 = 0; var3 < var1.getContainerSize(); var3++) {
         ItemStack var4 = var1.getItem(var3);
         if (isKeptBy(var4, var0.getUUID())) {
            var1.setItem(var3, ItemStack.EMPTY);
            store(var0, var4);
            var2++;
         }
      }

      if (var2 > 0) {
         FLPV.LOGGER.info("[GunKeep] {}: {} gun(s) kept through the death", var0.getGameProfile().getName(), var2);
      }

      return var2;
   }

   public static void keepAtDeath(ServerPlayer var0) {
      if (var0 != null && !var0.level().isClientSide && !var0.isSpectator()) {
         try {
            keep(var0);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("Gun keep at the death of {} failed", var0.getGameProfile().getName(), var2);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         keepAtDeath(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDrops(LivingDropsEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.level().isClientSide) {
         try {
            Iterator var5 = var0.getDrops().iterator();

            while (var5.hasNext()) {
               ItemStack var3 = ((ItemEntity)var5.next()).getItem();
               if (isKeptBy(var3, var1.getUUID())) {
                  store(var1, var3.copy());
                  var5.remove();
               }
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("Gun keep (drops) of {} failed", var1.getGameProfile().getName(), var4);
         }
      }
   }

   public static int giveBack(ServerPlayer var0) {
      if (!hasKept(var0)) {
         return 0;
      } else {
         CompoundTag var1 = persisted(var0);
         ListTag var2 = var1.getList("flpv_kept_guns", 10);
         var1.remove("flpv_kept_guns");
         int var3 = 0;
         boolean var4 = false;

         for (int var5 = 0; var5 < var2.size(); var5++) {
            ItemStack var6 = ItemStack.of(var2.getCompound(var5));
            if (!var6.isEmpty()) {
               if (FLPVCarryLimits.room(var0, var6) > 0 && (var0.getInventory().add(var6) || var6.isEmpty())) {
                  var3++;
               } else {
                  store(var0, var6);
                  var4 = true;
               }
            }
         }

         if (var4 && var0.tickCount % 200 == 5) {
            var0.displayClientMessage(Component.literal("§e[Оружие] Освободите слот: невыпадающее оружие ждёт места в инвентаре."), true);
         }

         if (var3 > 0) {
            FLPV.LOGGER.info("[GunKeep] {}: {} kept gun(s) given back", var0.getGameProfile().getName(), var3);
            var0.displayClientMessage(Component.literal("§a[Оружие] Невыпадающее оружие вернулось после смерти (" + var3 + " шт.)."), true);
         }

         return var3;
      }
   }

   public static boolean mayGiveBack(ServerPlayer var0) {
      if (var0.isAlive() && !var0.isDeadOrDying() && !(var0.getHealth() <= 0.0F) && !var0.isSpectator()) {
         try {
            if (FLPVKpz.isJailed(var0.getUUID()) || FLPVKpz.isEscorted(var0.getUUID())) {
               return false;
            }
         } catch (Throwable var2) {
         }

         return true;
      } else {
         return false;
      }
   }

   public static void beforeWipe(ServerPlayer var0) {
      if (var0 != null && !var0.level().isClientSide) {
         try {
            keep(var0);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("Gun keep before the wipe of {} failed", var0.getGameProfile().getName(), var2);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onToss(ItemTossEvent var0) {
      if (var0.getPlayer() instanceof ServerPlayer var1) {
         ItemStack var4 = var0.getEntity().getItem();
         if (isKeptBy(var4, var1.getUUID())) {
            var0.setCanceled(true);
            ItemStack var3 = var4.copy();
            if (!var1.getInventory().add(var3)) {
               store(var1, var3);
            }

            var1.inventoryMenu.broadcastChanges();
            var1.displayClientMessage(Component.literal("§c[Оружие] Невыпадающее оружие нельзя выбросить."), true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && var0.getEntity() instanceof ItemEntity var1) {
         ItemStack var8 = var1.getItem();
         if (!var8.isEmpty() && var8.hasTag() && var8.getTag().contains("FlpvKeep")) {
            UUID var3;
            try {
               var3 = UUID.fromString(var8.getTag().getString("FlpvKeep"));
            } catch (IllegalArgumentException var7) {
               return;
            }

            MinecraftServer var4 = var0.getLevel().getServer();
            ServerPlayer var5 = var4 == null ? null : var4.getPlayerList().getPlayer(var3);
            if (var5 != null) {
               var0.setCanceled(true);
               ItemStack var6 = var8.copy();
               if (mayGiveBack(var5) && var5.getInventory().add(var6)) {
                  var5.inventoryMenu.broadcastChanges();
               } else if (!var6.isEmpty()) {
                  store(var5, var6);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && var1.tickCount % 20 == 5) {
         if (hasKept(var1) && mayGiveBack(var1)) {
            try {
               giveBack(var1);
            } catch (Throwable var3) {
               FLPV.LOGGER.warn("Gun give-back to {} failed", var1.getGameProfile().getName(), var3);
            }
         }
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "keepgun"
                           )
                           .requires(var0x -> var0x.hasPermission(2)))
                        .then(
                           Commands.literal("give")
                              .then(
                                 Commands.argument("player", EntityArgument.player())
                                    .then(
                                       Commands.argument("gun", StringArgumentType.greedyString())
                                          .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(gunIds(), var1))
                                          .executes(
                                             var0x -> give(
                                                (CommandSourceStack)var0x.getSource(),
                                                EntityArgument.getPlayer(var0x, "player"),
                                                StringArgumentType.getString(var0x, "gun")
                                             )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("hand")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .executes(var0x -> hand((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                           )
                     ))
                  .then(
                     Commands.literal("list")
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .executes(var0x -> list((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                        )
                  ))
               .then(takeNode("remove", true)))
            .then(takeNode("free", false))
      );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> takeNode(String var0, boolean var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(var0)
         .then(
            Commands.argument("player", EntityArgument.player())
               .then(
                  Commands.argument("gun", StringArgumentType.greedyString())
                     .suggests((var0x, var1x) -> {
                        LinkedHashSet var2 = new LinkedHashSet<>(List.of("all"));

                        for (ItemStack var4 : keptOf(EntityArgument.getPlayer(var0x, "player"))) {
                           var2.add(var4.getTag().getString("GunId"));
                        }

                        return SharedSuggestionProvider.suggest(var2, var1x);
                     })
                     .executes(
                        var1x -> take(
                           (CommandSourceStack)var1x.getSource(), EntityArgument.getPlayer(var1x, "player"), StringArgumentType.getString(var1x, "gun"), var1
                        )
                     )
               )
         );
   }

   private static List<ItemStack> keptOf(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 < var0.getInventory().getContainerSize(); var2++) {
         if (isKeptBy(var0.getInventory().getItem(var2), var0.getUUID())) {
            var1.add(var0.getInventory().getItem(var2));
         }
      }

      for (int var5 = 0; var5 < var0.getEnderChestInventory().getContainerSize(); var5++) {
         if (isKeptBy(var0.getEnderChestInventory().getItem(var5), var0.getUUID())) {
            var1.add(var0.getEnderChestInventory().getItem(var5));
         }
      }

      if (isKeptBy(var0.containerMenu.getCarried(), var0.getUUID())) {
         var1.add(var0.containerMenu.getCarried());
      }

      if (hasKept(var0)) {
         ListTag var6 = persisted(var0).getList("flpv_kept_guns", 10);

         for (int var3 = 0; var3 < var6.size(); var3++) {
            ItemStack var4 = ItemStack.of(var6.getCompound(var3));
            if (!var4.isEmpty() && var4.hasTag()) {
               var1.add(var4);
            }
         }
      }

      return var1;
   }

   private static boolean wanted(ItemStack var0, String var1) {
      String var2 = var0.hasTag() ? var0.getTag().getString("GunId") : "";
      return var1.equals("all") || var2.equalsIgnoreCase(var1) || var2.substring(var2.indexOf(58) + 1).equalsIgnoreCase(var1);
   }

   private static int take(CommandSourceStack var0, ServerPlayer var1, String var2, boolean var3) {
      String var4 = var2.trim().replace("\"", "").replace("'", "").trim().toLowerCase(Locale.ROOT);
      if (var4.equals("все") || var4.equals("всё")) {
         var4 = "all";
      }

      LinkedHashSet var5 = new LinkedHashSet();
      int var6 = 0;
      if (hasKept(var1)) {
         CompoundTag var7 = persisted(var1);
         ListTag var8 = var7.getList("flpv_kept_guns", 10);
         ListTag var9 = new ListTag();

         for (int var10 = 0; var10 < var8.size(); var10++) {
            ItemStack var11 = ItemStack.of(var8.getCompound(var10));
            if (!var11.isEmpty() && wanted(var11, var4)) {
               var5.add(var11.getTag().getString("GunId"));
               var6++;
               if (!var3) {
                  var11.removeTagKey("FlpvKeep");
                  var9.add(var11.save(new CompoundTag()));
               }
            } else {
               var9.add(var8.getCompound(var10));
            }
         }

         var7.put("flpv_kept_guns", var9);
      }

      for (Container var14 : List.of(var1.getInventory(), var1.getEnderChestInventory())) {
         for (int var16 = 0; var16 < var14.getContainerSize(); var16++) {
            ItemStack var18 = var14.getItem(var16);
            if (isKeptBy(var18, var1.getUUID()) && wanted(var18, var4)) {
               var5.add(var18.getTag().getString("GunId"));
               var6++;
               if (var3) {
                  var14.setItem(var16, ItemStack.EMPTY);
               } else {
                  var18.removeTagKey("FlpvKeep");
               }
            }
         }

         var14.setChanged();
      }

      ItemStack var13 = var1.containerMenu.getCarried();
      if (isKeptBy(var13, var1.getUUID()) && wanted(var13, var4)) {
         var5.add(var13.getTag().getString("GunId"));
         var6++;
         if (var3) {
            var1.containerMenu.setCarried(ItemStack.EMPTY);
         } else {
            var13.removeTagKey("FlpvKeep");
         }
      }

      String var15 = var1.getGameProfile().getName();
      if (var6 == 0) {
         var0.sendFailure(
            Component.literal(
               "§c[Оружие] У игрока "
                  + var15
                  + " нет такого невыпадающего ствола (смотрю инвентарь и эндер-сундук; из рюкзака и сундуков пусть сначала достанет)."
            )
         );
         return 0;
      } else {
         if (var3) {
            forget(var1.getUUID(), var5);
         }

         var1.inventoryMenu.broadcastChanges();
         var1.containerMenu.broadcastChanges();
         String var17 = String.join(", ", var5);
         int var19 = var6;
         var0.sendSuccess(() -> Component.literal("§a[Оружие] " + var15 + ": " + (var3 ? "удалено" : "стало обычным") + " (" + var19 + " шт.): " + var17), true);
         var1.sendSystemMessage(
            Component.literal(
               var3
                  ? "§6[Оружие] §fАдминистратор забрал невыпадающее оружие: " + var17
                  : "§6[Оружие] §fЭто оружие теперь обычное, его можно выбросить: " + var17
            )
         );
         FLPVActionLog.log(var15, "Донат", var3 ? "невыпадающее оружие удалено" : "невыпадающее оружие стало обычным", var17 + " (" + var0.getTextName() + ")");
         return var6;
      }
   }

   private static synchronized void forget(UUID var0, Set<String> var1) {
      List<FLPVGunKeep.Bought> var2 = state().players.get(var0.toString());
      if (var2 != null && var2.removeIf(var1x -> var1.stream().anyMatch(var1xx -> var1xx.equalsIgnoreCase(var1x.gunId)))) {
         saveState();
      }
   }

   private static boolean gunExists(String var0) {
      try {
         return TimelessAPI.getCommonGunIndex(new ResourceLocation(var0)).isPresent();
      } catch (Throwable var2) {
         return false;
      }
   }

   private static List<String> gunIds() {
      ArrayList var0 = new ArrayList();

      try {
         for (Entry var2 : TimelessAPI.getAllCommonGunIndex()) {
            var0.add(((ResourceLocation)var2.getKey()).toString());
         }
      } catch (Throwable var3) {
      }

      return var0;
   }

   private static void fixFireMode(ItemStack var0, String var1) {
      try {
         CommonGunIndex var2 = (CommonGunIndex)TimelessAPI.getCommonGunIndex(new ResourceLocation(var1)).orElse(null);
         if (var2 == null || var0.getTag() == null) {
            return;
         }

         List<FireMode> var3 = var2.getGunData().getFireModeSet();
         if (var3 == null || var3.isEmpty()) {
            return;
         }

         String var4 = var0.getTag().getString("GunFireMode");

         for (FireMode var6 : var3) {
            if (var6.name().equals(var4)) {
               return;
            }
         }

         var0.getTag().putString("GunFireMode", ((FireMode)var3.get(0)).name());
      } catch (Throwable var7) {
      }
   }

   private static int give(CommandSourceStack var0, ServerPlayer var1, String var2) {
      String var3 = var2 == null ? "" : var2.trim().replace("\"", "").replace("'", "").trim().toLowerCase(Locale.ROOT);
      if (!gunExists(var3)) {
         var0.sendFailure(Component.literal("§c[Оружие] Такого ствола нет в TaCZ: «" + var3 + "» (пример: tacz:ak47, maxstuff:ak107)."));
         return 0;
      } else {
         FLPVArsenal.Gun var4 = FLPVArsenal.byGunId(var3, null);
         ItemStack var5 = makeGun(var1.getUUID(), var3, var4 == null ? null : var4.nbt());
         if (var5.isEmpty()) {
            var0.sendFailure(Component.literal("§c[Оружие] Не удалось создать ствол «" + var3 + "»."));
            return 0;
         } else {
            fixFireMode(var5, var3);
            give(var1, var5);
            var0.sendSuccess(() -> Component.literal("§a[Оружие] Выдан невыпадающий ствол " + var3 + " игроку " + var1.getGameProfile().getName()), true);
            var1.sendSystemMessage(Component.literal("§6[Оружие] §fВам выдан ствол «" + var3 + "». Он не выпадает при вашей смерти."));
            FLPVActionLog.log(var1.getGameProfile().getName(), "Донат", "невыпадающее оружие выдано", var3 + " (" + var0.getTextName() + ")");
            return 1;
         }
      }
   }

   private static int hand(CommandSourceStack var0, ServerPlayer var1) {
      ItemStack var2 = var1.getMainHandItem();
      if (!var2.isEmpty() && var2.hasTag() && var2.getTag().contains("GunId")) {
         mark(var2, var1.getUUID());
         var0.sendSuccess(() -> Component.literal("§a[Оружие] Ствол в руке игрока " + var1.getGameProfile().getName() + " теперь не выпадает при его смерти."), true);
         FLPVActionLog.log(
            var1.getGameProfile().getName(), "Донат", "ствол в руке стал невыпадающим", var2.getTag().getString("GunId") + " (" + var0.getTextName() + ")"
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("§c[Оружие] В основной руке игрока нет ствола TaCZ."));
         return 0;
      }
   }

   private static int list(CommandSourceStack var0, ServerPlayer var1) {
      List<FLPVGunKeep.Bought> var2 = boughtOf(var1.getUUID());
      if (var2.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§7[Оружие] " + var1.getGameProfile().getName() + ": в этом вайпе невыпадающее оружие не покупал."), false);
         return 0;
      } else {
         for (FLPVGunKeep.Bought var4 : var2) {
            var0.sendSuccess(
               () -> Component.literal("§6[Оружие] §f" + var1.getGameProfile().getName() + ": " + var4.name + " (" + var4.gunId + ") за " + var4.price + " FP"),
               false
            );
         }

         return var2.size();
      }
   }

   public static final class Bought {
      public String gunId;
      public String name;
      public int price;
      public long at;
   }

   public record Cand(String gunId, String name, int tier, String label, float damage, int price, boolean owned) {
   }

   public static final class Config {
      public int version = 2;
      public boolean enabled = true;
      public int minCoins = 120;
      public int maxCoins = 1200;
      public double tierWeight = 0.75;
      public int topTier = 5;
      public float damageLow = 6.0F;
      public float damageHigh = 20.0F;
   }

   private static final class State {
      Map<String, List<FLPVGunKeep.Bought>> players = new HashMap<>();
   }
}
