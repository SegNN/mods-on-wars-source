package com.flpv.donate;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.gunskin.FLPVSkinMarket;
import com.flpv.look.FLPVLook;
import com.flpv.look.FLPVMaskShop;
import com.flpv.look.LookData;
import com.flpv.look.LookFaceMasks;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.google.gson.Gson;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import io.netty.buffer.Unpooled;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.CuriosApi;

public final class FLPVTopDonors {
   public static final int C_TOP = 13;
   public static final int S_TOP = 13;
   private static final int MAX_GEAR = 30000;
   private static final long FRESH_MS = 60000L;
   private static FLPVTopDonors.Store store;
   private static MinecraftServer server;
   private static byte[] answer;
   private static long answerAt;
   private static boolean reading;
   private static final Map<UUID, Long> ASKED = new HashMap<>();
   private static final EquipmentSlot[] ARMOUR = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

   private FLPVTopDonors() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("top_donors.json");
   }

   private static synchronized FLPVTopDonors.Store store() {
      if (store == null) {
         store = FLPVJson.read(file(), FLPVTopDonors.Store.class);
         if (store == null) {
            store = new FLPVTopDonors.Store();
         }

         if (store.players == null) {
            store.players = new HashMap<>();
         }

         if (store.staff == null) {
            store.staff = new HashSet<>();
         }

         store.players.values().removeIf(Objects::isNull);
      }

      return store;
   }

   private static void save() {
      FLPVJson.write(file(), store(), true);
      answerAt = 0L;
   }

   private static FLPVTopDonors.Row row(String var0, UUID var1) {
      FLPVTopDonors.Row var2 = store().players.computeIfAbsent(var0.toLowerCase(Locale.ROOT), var0x -> new FLPVTopDonors.Row());
      var2.name = var0;
      if (var1 != null) {
         var2.uuid = var1.toString();
      }

      return var2;
   }

   public static synchronized void bought(String var0, UUID var1, long var2) {
      if (var2 > 0L && var0 != null && !var0.isEmpty()) {
         FLPVTopDonors.Row var4 = row(var0, var1);
         var4.bought += var2;
         save();
         FLPV.LOGGER.info("[TopDonors] {} got {} FP from the site, {} in all", new Object[]{var0, var2, var4.sum()});
      }
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      server = var0.getServer();
      store = null;
      answer = null;
      answerAt = 0L;
      ASKED.clear();

      for (String var4 : server.getPlayerList().getOpNames()) {
         staff(var4);
      }

      if (store().since == 0L) {
         Map<UUID, String> var5 = FLPVPlayerIds.all();
         CompletableFuture.<Map<UUID, Long>>supplyAsync(() -> guess(var5)).thenAccept(var1 -> var0.getServer().execute(() -> begin(var1)));
      }
   }

   private static synchronized void begin(Map<UUID, Long> var0) {
      if (store().since == 0L) {
         store().since = System.currentTimeMillis();
         var0.forEach((var0x, var1) -> {
            String var2 = FLPVPlayerIds.nameOf(var0x);
            if (var2 != null) {
               row(var2, var0x).start = var1;
            }
         });
         save();
         FLPV.LOGGER.info("[TopDonors] the counting begins, {} players have bought something before", var0.size());
      }
   }

   private static Map<UUID, Long> guess(Map<UUID, String> var0) {
      HashMap<UUID, Long> var1 = new HashMap<>();
      Path var2 = FLPVUserDataManager.dataDir();
      if (var2 == null) {
         return var1;
      } else {
         Gson var3 = new Gson();

         for (Entry<UUID, String> var5 : var0.entrySet()) {
            try {
               Path var6 = var2.resolve(FLPVUserDataManager.safeKey((String)var5.getValue()) + ".json");
               if (Files.isRegularFile(var6)) {
                  FLPVUserDataManager.UserData var7;
                  try (BufferedReader var8 = Files.newBufferedReader(var6)) {
                     var7 = (FLPVUserDataManager.UserData)var3.fromJson(var8, FLPVUserDataManager.UserData.class);
                  }

                  long var14 = var7 == null ? 0L : worth((UUID)var5.getKey(), var7);
                  if (var14 > 0L) {
                     var1.put((UUID)var5.getKey(), var14);
                  }
               }
            } catch (Exception var13) {
               FLPV.LOGGER.debug("[TopDonors] the file of {} was not read: {}", var5.getValue(), var13.toString());
            }
         }

         return var1;
      }
   }

   private static long worth(UUID var0, FLPVUserDataManager.UserData var1) {
      FLPVDonate.Config var2 = FLPVDonate.config();
      long var3 = System.currentTimeMillis();
      long var5 = Math.max(0, var1.coins);
      if (var1.pmc && var1.pmcUntil > var3) {
         var5 += var2.pmcCoins;
      }

      if (var1.elite && var1.eliteUntil > var3) {
         var5 += var2.ssoCoins;
      }

      if (var1.unitFree) {
         var5 += var2.unitFreeCoins;
      }

      for (String var8 : FLPVMaskShop.owned(var0)) {
         LookFaceMasks.Mask var9 = LookFaceMasks.byId(var8);
         if (var9 != null) {
            var5 += var9.coins();
         }
      }

      return var5 + FLPVSkinMarket.owned(var0).size() * 60L;
   }

   private static synchronized FLPVTopDonors.Row top() {
      FLPVTopDonors.Row var0 = null;

      for (FLPVTopDonors.Row var2 : store().players.values()) {
         if (!var2.hidden && var2.name != null && !var2.name.isEmpty() && var2.sum() > 0L && (var0 == null || var2.sum() > var0.sum()) && !operator(var2)) {
            var0 = var2;
         }
      }

      return var0;
   }

   private static UUID id(FLPVTopDonors.Row var0) {
      try {
         return UUID.fromString(var0.uuid);
      } catch (NullPointerException | IllegalArgumentException var2) {
         return null;
      }
   }

   private static boolean operator(FLPVTopDonors.Row var0) {
      if (store().staff.contains(var0.name.toLowerCase(Locale.ROOT))) {
         return true;
      } else if (server == null) {
         return false;
      } else {
         UUID var1 = id(var0);
         if (var1 != null && server.getPlayerList().isOp(new GameProfile(var1, var0.name))) {
            return true;
         } else {
            for (String var5 : server.getPlayerList().getOpNames()) {
               if (var0.name.equalsIgnoreCase(var5)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static synchronized void staff(String var0) {
      if (var0 != null && !var0.isEmpty() && store().staff.add(var0.toLowerCase(Locale.ROOT))) {
         save();
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var1.hasPermissions(2)) {
         staff(var1.getGameProfile().getName());
      }
   }

   public static void handle(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = ASKED.get(var0.getUUID());
      if (var3 == null || var1 - var3 >= 3000L) {
         ASKED.put(var0.getUUID(), var1);
         if (answer == null || var1 - answerAt > 60000L) {
            build(var1);
         }

         send(var0);
      }
   }

   private static void send(ServerPlayer var0) {
      byte[] var1 = answer;
      if (var1 != null) {
         FLPVApps.send(var0, "mask", 13, var1x -> var1x.writeBytes(var1));
      }
   }

   private static void build(long var0) {
      for (ServerPlayer var3 : server.getPlayerList().getPlayers()) {
         if (var3.hasPermissions(2)) {
            staff(var3.getGameProfile().getName());
         }
      }

      FLPVTopDonors.Row var6 = top();
      UUID var7 = var6 == null ? null : id(var6);
      if (var7 == null) {
         answer = new byte[]{0};
         answerAt = var0;
      } else {
         ServerPlayer var4 = server.getPlayerList().getPlayer(var7);
         if (var4 != null) {
            pack(var6, var7, gear(var4), var0);
         } else if (!reading) {
            reading = true;
            if (answer == null) {
               pack(var6, var7, new CompoundTag(), 0L);
            }

            Path var5 = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(var7 + ".dat");
            CompletableFuture.<CompoundTag>supplyAsync(() -> {
               try {
                  return Files.isRegularFile(var5) ? NbtIo.readCompressed(var5.toFile()) : null;
               } catch (Exception var2) {
                  return null;
               }
            }).thenAccept(var2 -> server.execute(() -> {
               reading = false;
               pack(var6, var7, var2 == null ? new CompoundTag() : gear(var2), System.currentTimeMillis());

               for (UUID var4x : ASKED.keySet()) {
                  ServerPlayer var5x = server.getPlayerList().getPlayer(var4x);
                  if (var5x != null && System.currentTimeMillis() - ASKED.get(var4x) < 5000L) {
                     send(var5x);
                  }
               }
            }));
         }
      }
   }

   private static void pack(FLPVTopDonors.Row var0, UUID var1, CompoundTag var2, long var3) {
      FriendlyByteBuf var5 = new FriendlyByteBuf(Unpooled.buffer());

      try {
         var5.writeBoolean(true);
         var5.writeUtf(var0.name, 32);
         var5.writeVarLong(store().showAmount ? var0.sum() + 1L : 0L);
         String var6 = FLPVTeams.uniformOf(var1);
         var5.writeUtf(var6 == null ? "" : var6, 64);
         LookData var7 = FLPVLook.lookOf(var1);
         var5.writeBoolean(var7 != null);
         if (var7 != null) {
            var7.write(var5);
         }

         int var8 = var5.writerIndex();
         var5.writeNbt(var2);
         if (var5.writerIndex() - var8 > 30000) {
            var5.writerIndex(var8);
            var5.writeNbt(new CompoundTag());
         }

         if (var7 != null) {
            var7.writeHair(var5);
         }

         byte[] var9 = new byte[var5.readableBytes()];
         var5.readBytes(var9);
         answer = var9;
         answerAt = var3;
      } finally {
         var5.release();
      }
   }

   private static CompoundTag gear(ServerPlayer var0) {
      CompoundTag var1 = new CompoundTag();
      ListTag var2 = new ListTag();

      for (EquipmentSlot var6 : ARMOUR) {
         var2.add(shown(var0.getItemBySlot(var6)));
      }

      var1.put("armour", var2);
      ArrayList var7 = new ArrayList(var0.getInventory().items.subList(0, 9));
      var7.add(0, var0.getMainHandItem());
      var1.put("gun", shown(gun(var7)));
      CompoundTag var8 = new CompoundTag();
      CuriosApi.getCuriosInventory(var0).resolve().ifPresent(var1x -> var1x.getCurios().forEach((var1xx, var2x) -> {
         ListTag var3 = new ListTag();

         for (int var4 = 0; var4 < var2x.getStacks().getSlots(); var4++) {
            var3.add(shown(var2x.getStacks().getStackInSlot(var4)));
         }

         if (var3.stream().anyMatch(var0xxx -> !((CompoundTag)var0xxx).isEmpty())) {
            var8.put(var1xx, var3);
         }
      }));
      var1.put("curios", var8);
      return var1;
   }

   static CompoundTag gear(CompoundTag var0) {
      CompoundTag var1 = new CompoundTag();
      ItemStack[] var2 = new ItemStack[]{ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
      ArrayList var3 = new ArrayList();

      for (Tag var5 : var0.getList("Inventory", 10)) {
         CompoundTag var6 = (CompoundTag)var5;
         int var7 = var6.getByte("Slot") & 255;
         if (var7 < 9) {
            var3.add(var7 == var0.getInt("SelectedItemSlot") ? 0 : var3.size(), ItemStack.of(var6));
         } else if (var7 >= 100 && var7 < 104) {
            var2[var7 - 100] = ItemStack.of(var6);
         }
      }

      ListTag var17 = new ListTag();

      for (ItemStack var8 : var2) {
         var17.add(shown(var8));
      }

      var1.put("armour", var17);
      var1.put("gun", shown(gun(var3)));
      CompoundTag var19 = new CompoundTag();

      for (Tag var23 : var0.getCompound("ForgeCaps").getCompound("curios:inventory").getList("Curios", 10)) {
         CompoundTag var24 = (CompoundTag)var23;
         CompoundTag var9 = var24.getCompound("StacksHandler").getCompound("Stacks");
         ListTag var10 = new ListTag();

         for (int var11 = 0; var11 < Math.min(16, var9.getInt("Size")); var11++) {
            var10.add(new CompoundTag());
         }

         boolean var25 = false;

         for (Tag var13 : var9.getList("Items", 10)) {
            CompoundTag var14 = (CompoundTag)var13;
            int var15 = var14.getInt("Slot");
            if (var15 >= 0 && var15 < var10.size()) {
               CompoundTag var16 = shown(ItemStack.of(var14));
               var10.set(var15, var16);
               var25 |= !var16.isEmpty();
            }
         }

         if (var25) {
            var19.put(var24.getString("Identifier"), var10);
         }
      }

      var1.put("curios", var19);
      return var1;
   }

   private static CompoundTag shown(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ItemStack var1 = new ItemStack(var0.getItem());
         CompoundTag var2 = var0.getTag();
         if (var2 != null) {
            CompoundTag var3 = new CompoundTag();
            boolean var4 = isGun(var0);

            for (String var6 : var2.getAllKeys()) {
               Tag var7 = var2.get(var6);
               if (var4 || var6.equals("flpv_kit") || var6.equals("goggle") || var6.equals("nvg")) {
                  var3.put(var6, var7.copy());
               }
            }

            if (!var3.isEmpty()) {
               var1.setTag(var3);
            }
         }

         return var1.save(new CompoundTag());
      } else {
         return new CompoundTag();
      }
   }

   private static boolean isGun(ItemStack var0) {
      return IGun.getIGunOrNull(var0) != null;
   }

   private static ItemStack gun(List<ItemStack> var0) {
      ItemStack var1 = ItemStack.EMPTY;

      for (ItemStack var3 : var0) {
         IGun var4 = IGun.getIGunOrNull(var3);
         if (var4 != null) {
            String var5 = TimelessAPI.getCommonGunIndex(var4.getGunId(var3)).map(var0x -> var0x.getType()).orElse("");
            if (!"pistol".equals(var5)) {
               return var3;
            }

            if (var1.isEmpty()) {
               var1 = var3;
            }
         }
      }

      return var1;
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      ASKED.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      ASKED.clear();
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("donor")
                                 .executes(var0x -> list((CommandSourceStack)var0x.getSource(), 1)))
                              .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource(), 10))))
                           .then(
                              Commands.literal("set").then(Commands.argument("ник и сумма", StringArgumentType.greedyString()).executes(FLPVTopDonors::set))
                           ))
                        .then(Commands.literal("hide").then(Commands.argument("ник", StringArgumentType.greedyString()).executes(var0x -> hide(var0x, true)))))
                     .then(Commands.literal("show").then(Commands.argument("ник", StringArgumentType.greedyString()).executes(var0x -> hide(var0x, false))))
               )
         );
   }

   private static int list(CommandSourceStack var0, int var1) {
      ArrayList<FLPVTopDonors.Row> var2;
      synchronized (FLPVTopDonors.class) {
         var2 = new ArrayList<>(store().players.values());
      }

      var2.sort((var0x, var1x) -> Long.compare(var1x.sum(), var0x.sum()));
      FLPVTopDonors.Row var9 = top();
      var0.sendSuccess(
         () -> Component.literal("§6[Маркет] §fТоп донатер: " + (var9 == null ? "никого" : "§e" + var9.name + " §7(" + var9.sum() + " FP)")), false
      );
      int var4 = 0;
      if (var1 > 1) {
         for (FLPVTopDonors.Row var6 : var2) {
            if (var6.sum() <= 0L || ++var4 > var1) {
               break;
            }

            int rank = var4;
            var0.sendSuccess(
               () -> Component.literal(
                  "§7"
                     + rank
                     + ". §f"
                     + var6.name
                     + " §e"
                     + var6.sum()
                     + " FP §7(до счёта "
                     + var6.start
                     + ", куплено после "
                     + var6.bought
                     + ")"
                     + (var6.hidden ? " §cскрыт" : (operator(var6) ? " §7оператор, не показывается" : ""))
               ),
               false
            );
         }
      }

      return var4;
   }

   private static int set(CommandContext<CommandSourceStack> var0) {
      String[] var1 = StringArgumentType.getString(var0, "ник и сумма").trim().split("\\s+");

      long var2;
      try {
         if (var1.length != 2) {
            throw new NumberFormatException();
         }

         var2 = Long.parseLong(var1[1]);
      } catch (NumberFormatException var9) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("§cНапишите ник и сумму: /fp donor set Volk 5000"));
         return 0;
      }

      UUID var4 = idOf(var1[0]);
      if (var4 == null) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("§cИгрок «" + var1[0] + "» на сервер ещё не заходил."));
         return 0;
      } else {
         synchronized (FLPVTopDonors.class) {
            FLPVTopDonors.Row var6 = row(FLPVPlayerIds.nameOf(var4), var4);
            var6.start = Math.max(0L, var2);
            var6.bought = 0L;
            save();
         }

         return list((CommandSourceStack)var0.getSource(), 3);
      }
   }

   private static UUID idOf(String var0) {
      for (Entry var2 : FLPVPlayerIds.all().entrySet()) {
         if (var0.equalsIgnoreCase((String)var2.getValue())) {
            return (UUID)var2.getKey();
         }
      }

      return null;
   }

   private static int hide(CommandContext<CommandSourceStack> var0, boolean var1) {
      String var2 = StringArgumentType.getString(var0, "ник").trim();
      synchronized (FLPVTopDonors.class) {
         FLPVTopDonors.Row var4 = store().players.get(var2.toLowerCase(Locale.ROOT));
         if (var4 == null) {
            ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("§cИгрока «" + var2 + "» в списке нет."));
            return 0;
         }

         var4.hidden = var1;
         if (!var1) {
            store().staff.remove(var2.toLowerCase(Locale.ROOT));
         }

         save();
      }

      return list((CommandSourceStack)var0.getSource(), 3);
   }

   public static final class Row {
      public String name = "";
      public String uuid = "";
      public long start;
      public long bought;
      public boolean hidden;

      long sum() {
         return this.start + this.bought;
      }
   }

   private static final class Store {
      int version = 1;
      boolean showAmount = true;
      long since;
      Map<String, FLPVTopDonors.Row> players = new HashMap<>();
      Set<String> staff = new HashSet<>();
   }
}
