package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.kit.KitBasics;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Close;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSkladChests {
   public static final String MATS_TAG = "FLPVSkladMats";
   private static FLPVSkladChests.FileState state;
   private static final Map<UUID, Integer> OPEN = new HashMap<>();

   private FLPVSkladChests() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("sklad_chests.json");
   }

   private static synchronized FLPVSkladChests.FileState state() {
      if (state == null) {
         FLPVSkladChests.FileState var0 = FLPVJson.read(file(), FLPVSkladChests.FileState.class);
         state = var0 == null ? new FLPVSkladChests.FileState() : var0;
         if (state.config == null) {
            state.config = new FLPVSkladChests.Config();
         }

         if (state.points == null) {
            state.points = new ArrayList<>();
         }

         if (var0 == null) {
            FLPVJson.write(file(), state, true);
         }
      }

      return state;
   }

   private static void save() {
      FLPVJson.write(file(), state(), true);
   }

   public static synchronized FLPVSkladChests.Config config() {
      return state().config;
   }

   public static synchronized List<FLPVSkladChests.Point> points() {
      return new ArrayList<>(state().points);
   }

   public static synchronized void resetForTests() {
      state = new FLPVSkladChests.FileState();
      OPEN.clear();
   }

   public static synchronized FLPVSkladChests.Point at(String var0, BlockPos var1) {
      for (FLPVSkladChests.Point var3 : state().points) {
         if (var3.dim.equals(var0) && var3.x == var1.getX() && var3.y == var1.getY() && var3.z == var1.getZ()) {
            return var3;
         }
      }

      return null;
   }

   private static synchronized FLPVSkladChests.Point byId(int var0) {
      for (FLPVSkladChests.Point var2 : state().points) {
         if (var2.id == var0) {
            return var2;
         }
      }

      return null;
   }

   public static synchronized FLPVSkladChests.Point set(ServerLevel var0, BlockPos var1, String var2) {
      String var3 = var0.dimension().location().toString();
      FLPVSkladChests.Point var4 = at(var3, var1);
      if (var4 == null) {
         var4 = new FLPVSkladChests.Point();
         int var5 = 1;

         for (FLPVSkladChests.Point var7 : state().points) {
            var5 = Math.max(var5, var7.id + 1);
         }

         var4.id = var5;
         var4.dim = var3;
         var4.x = var1.getX();
         var4.y = var1.getY();
         var4.z = var1.getZ();
         state().points.add(var4);
      }

      var4.side = var2;
      save();
      return var4;
   }

   public static synchronized boolean remove(ServerLevel var0, BlockPos var1) {
      String var2 = var0.dimension().location().toString();
      boolean var3 = state()
         .points
         .removeIf(var2x -> var2x.dim.equals(var2) && var2x.x == var1.getX() && var2x.y == var1.getY() && var2x.z == var1.getZ());
      if (var3) {
         save();
      }

      return var3;
   }

   public static ItemStack materialsBox(int var0) {
      ItemStack var1 = new ItemStack(Items.BARREL);
      var1.getOrCreateTag().putInt("FLPVSkladMats", var0);
      var1.setHoverName(Component.literal("§eЯщик находок: +" + var0));
      return var1;
   }

   public static int materialsIn(ItemStack var0) {
      return !var0.isEmpty() && var0.hasTag() ? var0.getTag().getInt("FLPVSkladMats") : 0;
   }

   public static List<ItemStack> roll(RandomSource var0, FLPVTeam var1) {
      FLPVSkladChests.Config var2 = config();
      ArrayList var3 = new ArrayList();
      ArrayList var4 = new ArrayList();
      ArrayList var5 = new ArrayList();
      ArrayList var6 = new ArrayList();

      for (FLPVFactoryCatalog.Entry var8 : FLPVFactoryCatalog.allUnfiltered()) {
         if (var8.enabled) {
            String var9 = var8.side == null ? "any" : var8.side;
            boolean var10 = var1 == null || !var1.isPlayable() || var9.isEmpty() || var9.equalsIgnoreCase("any") || var9.equalsIgnoreCase(var1.configName());
            if (var10) {
               String var11 = var8.category == null ? "" : var8.category;
               switch (var11) {
                  case "AMMO":
                     var4.add(var8);
                     break;
                  case "WEAPON":
                     if (FLPVPriceBook.weaponClass(var8).equals("pistol") && FLPVWeaponCap.allowed(var8.nbt)) {
                        var5.add(var8);
                     }
                     break;
                  case "ARMOR":
                     if (var8.itemId != null && var8.itemId.contains("_plate_level_")) {
                        var6.add(var8);
                     }
               }
            }
         }
      }

      int var13 = between(var0, var2.ammoSlotsMin, var2.ammoSlotsMax);

      for (int var14 = 0; var14 < var13 && !var4.isEmpty(); var14++) {
         ItemStack var16 = FLPVFactoryCatalog.buildStack((FLPVFactoryCatalog.Entry)var4.get(var0.nextInt(var4.size())), 1);
         if (!var16.isEmpty()) {
            var16.setCount(Math.min(var16.getMaxStackSize(), between(var0, var2.ammoMin, var2.ammoMax)));
            var3.add(var16);
         }
      }

      Item[] var15 = new Item[]{Items.BREAD, Items.COOKED_BEEF, Items.COOKED_CHICKEN, Items.COOKED_PORKCHOP, Items.APPLE, Items.BAKED_POTATO, Items.COOKED_MUTTON};
      int var17 = between(var0, var2.foodSlotsMin, var2.foodSlotsMax);

      for (int var18 = 0; var18 < var17; var18++) {
         var3.add(new ItemStack(var15[var0.nextInt(var15.length)], between(var0, 1, Math.max(1, var2.foodMax))));
      }

      if (var0.nextInt(100) < var2.materialsChance) {
         var3.add(materialsBox(between(var0, Math.max(1, var2.materialsMin), var2.materialsMax)));
      }

      if (var0.nextInt(100) < var2.armorChance) {
         ItemStack var19 = !var6.isEmpty() && var0.nextInt(4) == 0
            ? FLPVFactoryCatalog.buildStack((FLPVFactoryCatalog.Entry)var6.get(var0.nextInt(var6.size())), 1)
            : KitBasics.loot(var1, var0);
         if (!var19.isEmpty()) {
            var3.add(var19);
         }
      }

      if (!var5.isEmpty() && var0.nextInt(100) < var2.pistolChance) {
         ItemStack var20 = FLPVFactoryCatalog.buildStack((FLPVFactoryCatalog.Entry)var5.get(var0.nextInt(var5.size())), 1);
         if (!var20.isEmpty()) {
            var3.add(var20);
         }
      }

      return var3;
   }

   private static int between(RandomSource var0, int var1, int var2) {
      var1 = Math.max(0, var1);
      var2 = Math.max(var1, var2);
      return var1 + var0.nextInt(var2 - var1 + 1);
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   private static Container chestAt(ServerLevel var0, BlockPos var1) {
      return var0.getBlockEntity(var1) instanceof BaseContainerBlockEntity var2 ? var2 : null;
   }

   public static boolean refill(ServerLevel var0, FLPVSkladChests.Point var1) {
      BlockPos var2 = var1.pos();
      if (!var0.isLoaded(var2)) {
         return false;
      } else {
         Container var3 = chestAt(var0, var2);
         if (var3 == null) {
            return false;
         } else {
            var3.clearContent();
            List var4 = roll(var0.random, var1.team());
            ArrayList var5 = new ArrayList();

            for (int var6 = 0; var6 < var3.getContainerSize(); var6++) {
               var5.add(var6);
            }

            Collections.shuffle(var5, new Random(var0.random.nextLong()));

            for (int var7 = 0; var7 < var4.size() && var7 < var5.size(); var7++) {
               var3.setItem((Integer)var5.get(var7), (ItemStack)var4.get(var7));
            }

            var3.setChanged();
            return true;
         }
      }
   }

   public static int refillAll(MinecraftServer var0) {
      int var1 = 0;

      for (FLPVSkladChests.Point var3 : points()) {
         ServerLevel var4 = levelOf(var0, var3.dim);

         try {
            if (var4 != null && refill(var4, var3)) {
               var1++;
            }
         } catch (Throwable var6) {
            FLPV.LOGGER.warn("[Склад] chest #{} could not be refilled: {}", var3.id, var6.toString());
         }
      }

      return var1;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void open(RightClickBlock var0) {
      if (!var0.getLevel().isClientSide() && var0.getLevel() instanceof ServerLevel var1 && var0.getEntity() instanceof ServerPlayer var2) {
         ItemStack var11 = var2.getItemInHand(var0.getHand());
         if (materialsIn(var11) > 0) {
            var0.setCanceled(true);
            var0.setCancellationResult(InteractionResult.SUCCESS);
            cash(var2);
         } else {
            FLPVSkladChests.Point var4 = at(var1.dimension().location().toString(), var0.getPos());
            if (var4 != null && var0.getHand() == InteractionHand.MAIN_HAND) {
               boolean var5 = var2.hasPermissions(2);
               if (!var5 && var4.team().isPlayable() && FLPVTeams.teamOf(var2) != var4.team()) {
                  var0.setCanceled(true);
                  var0.setCancellationResult(InteractionResult.FAIL);
                  var2.displayClientMessage(Component.literal("§c[Склад] Это ящик другой стороны."), true);
               } else {
                  Container var6 = chestAt(var1, var0.getPos());
                  if (var6 != null && var6.isEmpty()) {
                     var2.sendSystemMessage(Component.literal("§e[Склад] Ящик пустой, вернитесь в PayDay."));
                     if (!var5) {
                        var0.setCanceled(true);
                        var0.setCancellationResult(InteractionResult.SUCCESS);
                        return;
                     }
                  }

                  synchronized (FLPVSkladChests.class) {
                     OPEN.put(var2.getUUID(), var4.id);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void close(Close var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         synchronized (FLPVSkladChests.class) {
            if (OPEN.remove(var1.getUUID()) == null) {
               return;
            }
         }

         cash(var1);
      }
   }

   @SubscribeEvent
   public static void use(RightClickItem var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && materialsIn(var0.getItemStack()) > 0) {
         var0.setCanceled(true);
         var0.setCancellationResult(InteractionResult.SUCCESS);
         cash(var1);
      }
   }

   public static int cash(ServerPlayer var0) {
      int var1 = 0;
      Inventory var2 = var0.getInventory();

      for (int var3 = 0; var3 < var2.getContainerSize(); var3++) {
         ItemStack var4 = var2.getItem(var3);
         int var5 = materialsIn(var4);
         if (var5 > 0) {
            var1 += var5 * var4.getCount();
            var2.setItem(var3, ItemStack.EMPTY);
         }
      }

      if (var1 <= 0) {
         return 0;
      } else {
         int var6 = FLPVTrophies.cashMaterials(var0, var1, "ящик со склада");
         var0.sendSystemMessage(Component.literal("§a[Склад] Вы получили +" + var6 + " $"));
         FLPVActionLog.log(var0.getGameProfile().getName(), "Склад", "ящик со склада", "+" + var6 + " $");
         return var1;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void breakBlock(BreakEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var1 && var0.getPlayer() instanceof ServerPlayer var2) {
         if (at(var1.dimension().location().toString(), var0.getPos()) != null) {
            if (var2.hasPermissions(2)) {
               remove(var1, var0.getPos());
               var2.displayClientMessage(Component.literal("§e[Склад] Сундук сломан — точка склада убрана."), true);
            } else {
               var0.setCanceled(true);
               var2.displayClientMessage(Component.literal("§c[Склад] Этот сундук ломать нельзя."), true);
            }
         }
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("skladchest")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("set").executes(var0x -> setCmd((CommandSourceStack)var0x.getSource(), "any")))
                           .then(
                              Commands.argument("side", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue", "any"), var1))
                                 .executes(var0x -> setCmd((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                           )
                     ))
                  .then(Commands.literal("remove").executes(var0x -> removeCmd((CommandSourceStack)var0x.getSource()))))
               .then(
                  Commands.literal("list")
                     .executes(
                        var0x -> {
                           List<FLPVSkladChests.Point> var1 = points();
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(() -> Component.literal("§6[Склад] сундуков: " + var1.size() + " (пополняются каждый PAY DAY)"), false);

                           for (FLPVSkladChests.Point var3 : var1) {
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§7№"
                                          + var3.id
                                          + " §f"
                                          + ("any".equals(var3.side) ? "все" : var3.team().label())
                                          + " §7["
                                          + var3.x
                                          + " "
                                          + var3.y
                                          + " "
                                          + var3.z
                                          + "] "
                                          + var3.dim
                                    ),
                                    false
                                 );
                           }

                           return var1.size();
                        }
                     )
               ))
            .then(Commands.literal("now").executes(var0x -> {
               int var1 = refillAll(((CommandSourceStack)var0x.getSource()).getServer());
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Склад] пополнено сундуков: " + var1), true);
               return var1;
            }))
      );
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Склад] " + var1));
      return 0;
   }

   private static BlockPos lookedChest(ServerPlayer var0) {
      ServerLevel var1 = var0.serverLevel();
      Vec3 var2 = var0.getEyePosition(1.0F);
      BlockHitResult var3 = var1.clip(new ClipContext(var2, var2.add(var0.getViewVector(1.0F).scale(8.0)), Block.OUTLINE, Fluid.NONE, var0));
      if (var3.getType() == Type.MISS) {
         return null;
      } else {
         return chestAt(var1, var3.getBlockPos()) != null ? var3.getBlockPos() : null;
      }
   }

   private static int setCmd(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         return fail(var0, "команду вызывает игрок, глядя на сундук");
      } else {
         String var2 = var1.toLowerCase(Locale.ROOT);
         if (!var2.equals("any") && !FLPVTeam.parse(var2).isPlayable()) {
            return fail(var0, "сторона: red, blue или any (без стороны — для всех)");
         } else {
            if (!var2.equals("any")) {
               var2 = FLPVTeam.parse(var2).configName();
            }

            ServerPlayer var3 = var0.getPlayer();
            BlockPos var4 = lookedChest(var3);
            if (var4 == null) {
               return fail(var0, "смотрите на сундук (до 8 блоков)");
            } else {
               FLPVSkladChests.Point var5 = set(var3.serverLevel(), var4, var2);
               refill(var3.serverLevel(), var5);
               String var6 = "any".equals(var2) ? "для всех" : "для стороны «" + var5.team().label() + "§a»";
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[Склад] №"
                        + var5.id
                        + " "
                        + var6
                        + " на ["
                        + var4.getX()
                        + " "
                        + var4.getY()
                        + " "
                        + var4.getZ()
                        + "]: заполнен сейчас и будет пополняться каждый PAY DAY."
                  ),
                  true
               );
               return 1;
            }
         }
      }
   }

   private static int removeCmd(CommandSourceStack var0) {
      if (!var0.isPlayer()) {
         return fail(var0, "команду вызывает игрок, глядя на сундук");
      } else {
         ServerPlayer var1 = var0.getPlayer();
         BlockPos var2 = lookedChest(var1);
         if (var2 != null && remove(var1.serverLevel(), var2)) {
            var0.sendSuccess(() -> Component.literal("§a[Склад] сундук больше не пополняется (сам сундук остался)."), true);
            return 1;
         } else {
            return fail(var0, "смотрите на сундук склада");
         }
      }
   }

   public static boolean isSkladChest(Level var0, BlockPos var1) {
      return var0 != null && at(var0.dimension().location().toString(), var1) != null;
   }

   public static final class Config {
      public int ammoSlotsMin = 2;
      public int ammoSlotsMax = 5;
      public int ammoMin = 1;
      public int ammoMax = 9;
      public int foodSlotsMin = 1;
      public int foodSlotsMax = 3;
      public int foodMax = 10;
      public int materialsChance = 50;
      public int materialsMin = 5;
      public int materialsMax = 20;
      public int armorChance = 20;
      public int pistolChance = 4;
   }

   private static final class FileState {
      FLPVSkladChests.Config config = new FLPVSkladChests.Config();
      List<FLPVSkladChests.Point> points = new ArrayList<>();
   }

   public static final class Point {
      public int id;
      public String side = "any";
      public String dim = "minecraft:overworld";
      public int x;
      public int y;
      public int z;

      public BlockPos pos() {
         return new BlockPos(this.x, this.y, this.z);
      }

      public FLPVTeam team() {
         return "any".equals(this.side) ? FLPVTeam.NONE : FLPVTeam.parse(this.side);
      }
   }
}
