package com.flpv.economy;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.kit.KitBasics;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRefillCrates {
   private static FLPVRefillCrates.FileState state;
   private static int tickCounter;

   private FLPVRefillCrates() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("refill.json");
   }

   private static synchronized FLPVRefillCrates.FileState state() {
      if (state == null) {
         FLPVRefillCrates.FileState var0 = FLPVJson.read(file(), FLPVRefillCrates.FileState.class);
         state = var0 == null ? new FLPVRefillCrates.FileState() : var0;
         if (state.config == null) {
            state.config = new FLPVRefillCrates.Config();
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

   public static synchronized FLPVRefillCrates.Config config() {
      return state().config;
   }

   public static synchronized List<FLPVRefillCrates.Point> points() {
      return new ArrayList<>(state().points);
   }

   public static synchronized void resetForTests() {
      state = new FLPVRefillCrates.FileState();
   }

   public static synchronized FLPVRefillCrates.Point at(String var0, BlockPos var1) {
      for (FLPVRefillCrates.Point var3 : state().points) {
         if (var3.dim.equals(var0) && var3.x == var1.getX() && var3.y == var1.getY() && var3.z == var1.getZ()) {
            return var3;
         }
      }

      return null;
   }

   public static synchronized FLPVRefillCrates.Point add(ServerLevel var0, BlockPos var1, FLPVTeam var2) {
      if (at(var0.dimension().location().toString(), var1) != null) {
         return null;
      } else {
         FLPVRefillCrates.Point var3 = new FLPVRefillCrates.Point();
         int var4 = 1;

         for (FLPVRefillCrates.Point var6 : state().points) {
            var4 = Math.max(var4, var6.id + 1);
         }

         var3.id = var4;
         var3.side = var2.configName();
         var3.dim = var0.dimension().location().toString();
         var3.x = var1.getX();
         var3.y = var1.getY();
         var3.z = var1.getZ();
         var3.nextAt = 0L;
         state().points.add(var3);
         save();
         return var3;
      }
   }

   public static synchronized boolean remove(int var0) {
      boolean var1 = state().points.removeIf(var1x -> var1x.id == var0);
      if (var1) {
         save();
      }

      return var1;
   }

   private static ItemStack stack(Item var0, int var1) {
      return new ItemStack(var0, var1);
   }

   public static List<ItemStack> roll(RandomSource var0, FLPVTeam var1) {
      FLPVRefillCrates.Config var2 = config();
      ArrayList var3 = new ArrayList();
      List<FLPVFactoryCatalog.Entry> var4 = FLPVFactoryCatalog.allUnfiltered();
      ArrayList var5 = new ArrayList();
      ArrayList var6 = new ArrayList();
      ArrayList var7 = new ArrayList();

      for (FLPVFactoryCatalog.Entry var9 : var4) {
         if (var9.enabled) {
            String var10 = var9.side == null ? "any" : var9.side;
            boolean var11 = var10.equalsIgnoreCase("any") || var10.isEmpty() || var10.equalsIgnoreCase(var1.configName());
            if (var11) {
               String var12 = var9.category == null ? "" : var9.category;
               switch (var12) {
                  case "AMMO":
                     var5.add(var9);
                     break;
                  case "WEAPON":
                     String var14 = FLPVPriceBook.weaponClass(var9);
                     if ((var14.equals("pistol") || var14.equals("smg")) && FLPVWeaponCap.allowed(var9.nbt)) {
                        var6.add(var9);
                     }
                     break;
                  case "ARMOR":
                     if (var9.itemId != null && var9.itemId.contains("_plate_level_")) {
                        var7.add(var9);
                     }
               }
            }
         }
      }

      int var15 = 1 + var0.nextInt(2);

      for (int var16 = 0; var16 < var15 && !var5.isEmpty(); var16++) {
         ItemStack var20 = FLPVFactoryCatalog.buildStack((FLPVFactoryCatalog.Entry)var5.get(var0.nextInt(var5.size())), 1);
         if (!var20.isEmpty()) {
            var3.add(var20);
         }
      }

      if (!var6.isEmpty() && var0.nextInt(100) < var2.weaponChance) {
         ItemStack var17 = FLPVFactoryCatalog.buildStack((FLPVFactoryCatalog.Entry)var6.get(var0.nextInt(var6.size())), 1);
         if (!var17.isEmpty()) {
            var3.add(var17);
         }
      }

      if (var0.nextInt(100) < var2.armorChance) {
         ItemStack var18 = !var7.isEmpty() && var0.nextInt(4) == 0
            ? FLPVFactoryCatalog.buildStack((FLPVFactoryCatalog.Entry)var7.get(var0.nextInt(var7.size())), 1)
            : KitBasics.loot(var1, var0);
         if (!var18.isEmpty()) {
            var3.add(var18);
         }
      }

      Item[] var19 = new Item[]{Items.BREAD, Items.COOKED_BEEF, Items.COOKED_CHICKEN, Items.COOKED_PORKCHOP, Items.APPLE, Items.GOLDEN_CARROT, Items.BAKED_POTATO};
      int var21 = 1 + var0.nextInt(3);

      for (int var22 = 0; var22 < var21; var22++) {
         Item var23 = var19[var0.nextInt(var19.length)];
         var3.add(stack(var23, 2 + var0.nextInt(var23 == Items.GOLDEN_CARROT ? 2 : 5)));
      }

      return var3;
   }

   public static int rollMaterials(RandomSource var0) {
      FLPVRefillCrates.Config var1 = config();
      if (var0.nextInt(100) >= var1.materialsChance) {
         return 0;
      } else {
         int var2 = Math.max(1, var1.materialsMin);
         int var3 = Math.max(var2, var1.materialsMax);
         return var2 + var0.nextInt(var3 - var2 + 1);
      }
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   public static synchronized boolean refill(ServerLevel var0, FLPVRefillCrates.Point var1) {
      BlockPos var2 = var1.pos();
      if (!var0.isLoaded(var2)) {
         return false;
      } else {
         if (!var0.getBlockState(var2).is(Blocks.CHEST)) {
            var0.setBlock(var2, Blocks.CHEST.defaultBlockState(), 3);
         }

         if (!(var0.getBlockEntity(var2) instanceof ChestBlockEntity var3)) {
            return false;
         } else {
            var3.clearContent();
            List var7 = roll(var0.random, var1.team());
            ArrayList var5 = new ArrayList();

            for (int var6 = 0; var6 < var3.getContainerSize(); var6++) {
               var5.add(var6);
            }

            Collections.shuffle(var5, new Random(var0.random.nextLong()));

            for (int var8 = 0; var8 < var7.size() && var8 < var5.size(); var8++) {
               var3.setItem((Integer)var5.get(var8), (ItemStack)var7.get(var8));
            }

            var3.setChanged();
            var1.hiddenMaterials = rollMaterials(var0.random);
            var1.nextAt = System.currentTimeMillis() + Math.max(1, config().intervalMinutes) * 60000L;
            save();
            return true;
         }
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tickCounter % 40 == 0) {
         MinecraftServer var1 = var0.getServer();
         long var2 = System.currentTimeMillis();

         for (FLPVRefillCrates.Point var5 : points()) {
            if (var2 >= var5.nextAt) {
               ServerLevel var6 = levelOf(var1, var5.dim);
               if (var6 != null) {
                  refill(var6, var5);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void open(RightClickBlock var0) {
      if (!var0.getLevel().isClientSide() && var0.getLevel() instanceof ServerLevel var1 && var0.getEntity() instanceof ServerPlayer var2) {
         FLPVRefillCrates.Point var6 = at(var1.dimension().location().toString(), var0.getPos());
         if (var6 != null) {
            boolean var4 = var0.getHand() == InteractionHand.MAIN_HAND;
            if (!var2.hasPermissions(2) && FLPVTeams.teamOf(var2) != var6.team()) {
               var0.setCanceled(true);
               var0.setCancellationResult(InteractionResult.FAIL);
               if (var4) {
                  var2.displayClientMessage(Component.literal("§c[Ящик пополнения] Это ящик другой стороны."), true);
               }
            } else {
               if (var4) {
                  findMaterials(var2, var6);
               }
            }
         }
      }
   }

   public static int findMaterials(ServerPlayer var0, FLPVRefillCrates.Point var1) {
      int var2;
      synchronized (FLPVRefillCrates.class) {
         var2 = var1.hiddenMaterials;
         if (var2 <= 0) {
            return 0;
         }

         var1.hiddenMaterials = 0;
         save();
      }

      int var6 = FLPVTrophies.cashMaterials(var0, var2, "ящик пополнения");
      var0.sendSystemMessage(Component.literal("§a[Ящик пополнения] Вы нашли +" + var6 + " $"));
      FLPVActionLog.log(var0.getGameProfile().getName(), "Ящик пополнения", "нашёл деньги", "+" + var6 + " $");
      return var6;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void breakBlock(BreakEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var1 && var0.getPlayer() instanceof ServerPlayer var2) {
         if (at(var1.dimension().location().toString(), var0.getPos()) != null && !var2.hasPermissions(2)) {
            var0.setCanceled(true);
            var2.displayClientMessage(Component.literal("§c[Ящик пополнения] Ящик ломать нельзя."), true);
         }
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "refill"
                           )
                           .requires(var0x -> var0x.hasPermission(2)))
                        .then(
                           Commands.literal("add")
                              .then(
                                 Commands.argument("side", StringArgumentType.word())
                                    .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1))
                                    .executes(var0x -> add((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                              )
                        ))
                     .then(
                        Commands.literal("remove")
                           .then(
                              Commands.argument("id", IntegerArgumentType.integer(1))
                                 .executes(
                                    var0x -> {
                                       boolean var1 = remove(IntegerArgumentType.getInteger(var0x, "id"));
                                       if (!var1) {
                                          return fail((CommandSourceStack)var0x.getSource(), "такой точки нет");
                                       } else {
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal("§a[Ящики пополнения] точка убрана (сундук остаётся на месте, его можно сломать)."),
                                                true
                                             );
                                          return 1;
                                       }
                                    }
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("list")
                        .executes(
                           var0x -> {
                              List<FLPVRefillCrates.Point> var1 = points();
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§6[Ящики пополнения] точек: " + var1.size() + ", обновление раз в " + config().intervalMinutes + " мин."
                                    ),
                                    false
                                 );

                              for (FLPVRefillCrates.Point var3 : var1) {
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§7№"
                                             + var3.id
                                             + " §f"
                                             + var3.team().label()
                                             + " §7["
                                             + var3.x
                                             + " "
                                             + var3.y
                                             + " "
                                             + var3.z
                                             + "] "
                                             + var3.dim
                                             + (var3.hiddenMaterials > 0 ? " §e(в нём спрятано " + var3.hiddenMaterials + " троф.)" : "")
                                       ),
                                       false
                                    );
                              }

                              return var1.size();
                           }
                        )
                  ))
               .then(Commands.literal("now").executes(var0x -> {
                  int var1 = 0;

                  for (FLPVRefillCrates.Point var3 : points()) {
                     ServerLevel var4 = levelOf(((CommandSourceStack)var0x.getSource()).getServer(), var3.dim);
                     if (var4 != null && refill(var4, var3)) {
                        var1++;
                     }
                  }

                  int var5 = var1;
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Ящики пополнения] обновлено ящиков: " + var5), true);
                  return var1;
               })))
            .then(
               Commands.literal("interval")
                  .then(
                     Commands.argument("minutes", IntegerArgumentType.integer(1, 1440))
                        .executes(
                           var0x -> {
                              config().intervalMinutes = IntegerArgumentType.getInteger(var0x, "minutes");
                              save();
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(() -> Component.literal("§a[Ящики пополнения] обновление раз в " + config().intervalMinutes + " мин."), true);
                              return 1;
                           }
                        )
                  )
            )
      );
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Ящики пополнения] " + var1));
      return 0;
   }

   private static int add(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         return fail(var0, "команду вызывает игрок: ящик ставится туда, куда он смотрит");
      } else {
         FLPVTeam var2 = FLPVTeam.parse(var1);
         if (!var2.isPlayable()) {
            return fail(var0, "сторона: red или blue");
         } else {
            ServerPlayer var3 = var0.getPlayer();
            ServerLevel var4 = var3.serverLevel();
            Vec3 var5 = var3.getEyePosition(1.0F);
            BlockHitResult var6 = var4.clip(new ClipContext(var5, var5.add(var3.getViewVector(1.0F).scale(12.0)), Block.COLLIDER, Fluid.NONE, var3));
            if (var6.getType() == Type.MISS) {
               return fail(var0, "смотрите на блок, на который поставить ящик (до 12 блоков)");
            } else {
               BlockPos var7 = var6.getBlockPos().relative(var6.getDirection());
               FLPVRefillCrates.Point var8 = add(var4, var7, var2);
               if (var8 == null) {
                  return fail(var0, "здесь уже стоит ящик пополнения");
               } else {
                  var4.setBlock(var7, Blocks.CHEST.defaultBlockState(), 3);
                  refill(var4, var8);
                  var0.sendSuccess(
                     () -> Component.literal(
                        "§a[Ящики пополнения] №"
                           + var8.id
                           + " для стороны «"
                           + var2.label()
                           + "§a» на ["
                           + var7.getX()
                           + " "
                           + var7.getY()
                           + " "
                           + var7.getZ()
                           + "]. Обновляется раз в "
                           + config().intervalMinutes
                           + " мин; открыть может только эта сторона."
                     ),
                     true
                  );
                  return 1;
               }
            }
         }
      }
   }

   public static boolean isRefillCrate(Level var0, BlockPos var1) {
      return var0 != null && at(var0.dimension().location().toString(), var1) != null;
   }

   public static final class Config {
      public int intervalMinutes = 20;
      public int materialsChance = 60;
      public int materialsMin = 5;
      public int materialsMax = 20;
      public int weaponChance = 40;
      public int armorChance = 30;
   }

   private static final class FileState {
      FLPVRefillCrates.Config config = new FLPVRefillCrates.Config();
      List<FLPVRefillCrates.Point> points = new ArrayList<>();
   }

   public static final class Point {
      public int id;
      public String side = "red";
      public String dim = "minecraft:overworld";
      public int x;
      public int y;
      public int z;
      public long nextAt;
      public int hiddenMaterials;

      public BlockPos pos() {
         return new BlockPos(this.x, this.y, this.z);
      }

      public FLPVTeam team() {
         return FLPVTeam.parse(this.side);
      }
   }
}
