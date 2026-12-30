package com.flpv.lumber;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.block.LongMachineBlock;
import com.flpv.block.SawBlock;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVMaterials;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.haul.FLPVHaulVehicles;
import com.flpv.haul.FLPVTrucker;
import com.flpv.item.FLPVAxeItem;
import com.flpv.item.FLPVItems;
import com.flpv.ivf.IvfFleet;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.joml.Vector3f;

public final class FLPVLumber {
   private static FLPVLumber.Config cfg;
   public static final String PMC_SITE = "pmc";
   private static final Map<Long, FLPVLumber.Tree> TREE_BLOCKS = new HashMap<>();
   private static final Map<FLPVLumber.Tree, Integer> TREE_HITS = new HashMap<>();
   private static final Map<UUID, Long> LAST_HIT = new HashMap<>();
   private static final Map<UUID, Integer> CUT = new HashMap<>();
   private static final Map<UUID, Integer> SAW = new HashMap<>();
   private static final Map<UUID, int[]> LOADING = new HashMap<>();
   private static final Map<Integer, Integer> STANDING = new HashMap<>();
   private static final Map<UUID, FLPVLumber.SawGame> GAMES = new HashMap<>();
   static final int BAR = 21;
   static final int GREEN_FROM = 9;
   static final int GREEN_TO = 11;
   public static final String CUTTER = "cutter";
   public static final String SAWYER = "sawyer";
   public static final String DRIVER = "driver";
   private static final Map<UUID, FLPVLumber.Chop> CHOPS = new HashMap<>();
   private static final List<FLPVLumber.Blow> BLOWS = new ArrayList<>();
   static final int STACK = 48;
   private static final Map<UUID, long[]> HOUR = new HashMap<>();
   private static final Map<String, FLPVLumber.SawJob> SAW_JOBS = new HashMap<>();
   private static final Map<UUID, Integer> MY_CHUNKS = new HashMap<>();
   private static int ticks;
   private static final Map<UUID, Integer> TARGETS = new HashMap<>();
   private static final int TREE_LEAVES = 6;
   private static final int TREE_LAYER_LOGS = 9;

   private FLPVLumber() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("lumber.json");
   }

   public static synchronized FLPVLumber.Config config() {
      if (cfg == null) {
         FLPVLumber.Config var0 = FLPVJson.read(file(), FLPVLumber.Config.class);
         boolean var1 = var0 == null;
         cfg = var1 ? new FLPVLumber.Config() : var0;
         if (cfg.sites == null) {
            cfg.sites = new LinkedHashMap<>();
         }

         if (cfg.shifts == null) {
            cfg.shifts = new LinkedHashMap<>();
         }

         for (FLPVLumber.Site var3 : cfg.sites.values()) {
            if (var3.forests == null) {
               var3.forests = new ArrayList<>();
            }

            var3.orphans = Math.max(0, var3.sawQueue - MY_CHUNKS.values().stream().mapToInt(Integer::intValue).sum());
         }

         if (cfg.version < 3) {
            if (var1 || cfg.regrowMinutes == 7 || cfg.regrowMinutes == 20) {
               cfg.regrowMinutes = 5;
            }

            if (var1 || cfg.cutterDollars == 150) {
               cfg.cutterDollars = 400;
            }

            if (var1 || cfg.sawDollars == 150) {
               cfg.sawDollars = 400;
            }

            if (var1 || cfg.packDollars == 70) {
               cfg.packDollars = 180;
            }

            if (var1 || cfg.cutterMaterials == 20) {
               cfg.cutterMaterials = 40;
            }

            if (var1 || cfg.sawMaterials == 20) {
               cfg.sawMaterials = 40;
            }

            if (var1 || cfg.packMaterials == 10) {
               cfg.packMaterials = 20;
            }
         }

         if (cfg.version < 2) {
            if (var1 || cfg.treeHits == 6) {
               cfg.treeHits = 8;
            }

            if (cfg.regrowMinutes == 20) {
               cfg.regrowMinutes = 5;
            }
         }

         if (cfg.version < 4) {
            if (var1 || cfg.cutterDollars == 400) {
               cfg.cutterDollars = 133;
            }

            if (var1 || cfg.sawDollars == 400) {
               cfg.sawDollars = 133;
            }

            if (var1 || cfg.cutterMaterials == 40) {
               cfg.cutterMaterials = 13;
            }

            if (var1 || cfg.sawMaterials == 40) {
               cfg.sawMaterials = 13;
            }

            if (var1 || cfg.packDollars == 180) {
               cfg.packDollars = 131;
            }

            if (var1 || cfg.packMaterials == 20) {
               cfg.packMaterials = 9;
            }
         }

         if (cfg.version < 5) {
            cfg.sawDollars = 40;
            cfg.packDollars = 40;
            cfg.hourCap = 580;
         }

         if (cfg.version < 6) {
            cfg.hourCap = 1400;
            cfg.version = 6;
            FLPVJson.write(file(), cfg, true);
         }

         rebuildIndex();
      }

      return cfg;
   }

   static synchronized void save() {
      FLPVJson.write(file(), config(), true);
   }

   static FLPVLumber.Site site(String var0) {
      return config().sites.computeIfAbsent(var0, var0x -> new FLPVLumber.Site());
   }

   static String keyOf(ServerPlayer var0) {
      if (FLPVOrgs.isMemberOf(var0.getUUID(), "pmc")) {
         return "pmc";
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return var1.isPlayable() ? var1.configName() : null;
      }
   }

   static FLPVLumber.Site siteOf(ServerPlayer var0) {
      String var1 = keyOf(var0);
      return var1 == null ? null : config().sites.get(var1);
   }

   private static void rebuildIndex() {
      TREE_BLOCKS.clear();

      for (FLPVLumber.Site var1 : cfg.sites.values()) {
         if (var1.trees == null) {
            var1.trees = new ArrayList<>();
         }

         for (FLPVLumber.Tree var3 : var1.trees) {
            for (String var5 : var3.blocks) {
               int[] var6 = offset(var5);
               if (var6 != null) {
                  TREE_BLOCKS.put(BlockPos.asLong(var3.x + var6[0], var3.y + var6[1], var3.z + var6[2]), var3);
               }
            }
         }
      }
   }

   private static int[] offset(String var0) {
      try {
         String[] var1 = var0.substring(0, var0.indexOf(124)).trim().split(" ");
         return new int[]{Integer.parseInt(var1[0]), Integer.parseInt(var1[1]), Integer.parseInt(var1[2])};
      } catch (RuntimeException var2) {
         return null;
      }
   }

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var0.getAction() == Action.START && treeHit(var1, var0.getPos(), var0.getFace())) {
         var0.setCanceled(true);
      }
   }

   static String shiftName(String var0) {
      return "cutter".equals(var0) ? "лесоруб" : ("sawyer".equals(var0) ? "рамщик" : ("driver".equals(var0) ? "перевозчик" : "нет"));
   }

   static boolean shiftOk(ServerPlayer var0, String var1) {
      FLPVLumber.Config var2 = config();
      if (var2.requireShift && !var0.hasPermissions(2)) {
         String var3 = var2.shifts.get(var0.getUUID().toString());
         if (var1.equals(var3)) {
            return true;
         } else {
            var0.displayClientMessage(
               Component.literal(
                  "§c[Лесопилка] Это работа смены «" + shiftName(var1) + "». Ваша смена: " + shiftName(var3) + ". Смену выбирают у NPC «Лесоруб»."
               ),
               true
            );
            return false;
         }
      } else {
         return true;
      }
   }

   public static void npcMenu(ServerPlayer var0, Entity var1) {
      String var2;
      FLPVLumber.Config var3;
      synchronized (FLPVLumber.class) {
         var3 = config();
         var2 = var3.shifts.get(var0.getUUID().toString());
      }

      String[][] var10 = new String[][]{
         {
               "cutter",
               "ЛЕСОРУБ",
               "Руби топором дерево в жёлтую метку на стволе, бей бревно на чурбаки, неси их на склад брёвен.",
               var3.cutterChunks + " чурбаков = " + FLPVJobIncome.scale(var3.cutterDollars) + " $"
         },
         {
               "sawyer",
               "РАМЩИК",
               "Неси чурбаки со склада брёвен на пилу, запусти её (ПКМ) и отнеси готовые доски и фанеру на их склад.",
               var3.sawActions + " распилов = " + FLPVJobIncome.scale(var3.sawDollars) + " $"
         },
         {
               "driver",
               "ПЕРЕВОЗЧИК",
               "Грузи стопки досок и фанеры в Урал, КамАЗ или M939 и вези их на точку сдачи.",
               "1 стопка = " + FLPVJobIncome.scale(var3.packDollars) + " $"
         }
      };
      if (var3.hourCap > 0) {
         for (String[] var8 : var10) {
            var8[3] = var8[3] + ", до " + hourLimit() + " $ в час";
         }
      }

      int var11 = var1 == null ? -1 : var1.getId();
      FLPVApps.send(var0, "lumber", 3, var3x -> {
         var3x.writeInt(var11);
         var3x.writeUtf(var2 == null ? "" : var2, 16);
         var3x.writeVarInt(var10.length);

         for (String[] var7 : var10) {
            for (String var11x : var7) {
               var3x.writeUtf(var11x, 200);
            }
         }
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         chooseShift(var0, var2.readUtf(16));
      }
   }

   static int chooseShift(ServerPlayer var0, String var1) {
      String var2 = var1 == null ? "" : var1.toLowerCase(Locale.ROOT);
      if (!"cutter".equals(var2) && !"sawyer".equals(var2) && !"driver".equals(var2)) {
         return 0;
      } else {
         boolean var3 = !var0.serverLevel().getEntitiesOfClass(FLPVDummyEntity.class, var0.getBoundingBox().inflate(8.0), var0x -> var0x.npcRole() == 14).isEmpty();
         if (!var3 && !var0.hasPermissions(2)) {
            var0.displayClientMessage(Component.literal("§c[Лесопилка] Смену выбирают у NPC «Лесоруб»."), true);
            return 0;
         } else {
            synchronized (FLPVLumber.class) {
               config().shifts.put(var0.getUUID().toString(), var2);
               save();
            }

            var0.sendSystemMessage(Component.literal("§a[Лесопилка] Ваша смена: §e" + shiftName(var2) + "§a."));
            if ("cutter".equals(var2)) {
               boolean var7 = false;

               for (int var5 = 0; var5 < var0.getInventory().getContainerSize() && !var7; var5++) {
                  var7 = var0.getInventory().getItem(var5).getItem() instanceof AxeItem;
               }

               if (!var7) {
                  ItemStack var8 = new ItemStack((ItemLike)FLPVItems.LUMBER_AXE.get());
                  if (!var0.getInventory().add(var8)) {
                     var0.drop(var8, false);
                  }

                  var0.sendSystemMessage(Component.literal("§a[Лесопилка] Лесоруб выдал вам топор."));
               }
            }

            syncTo(var0);
            return 1;
         }
      }
   }

   private static Component shiftButton(String var0, String var1, String var2) {
      return Component.literal("  §a[➤] §f" + var1)
         .withStyle(
            Style.EMPTY
               .withClickEvent(new ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/lumber shift " + var0))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal(var2)))
         );
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("lumber")
               .then(
                  Commands.literal("shift")
                     .then(
                        Commands.argument("job", StringArgumentType.word())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("cutter", "sawyer", "driver"), var1))
                           .executes(var0x -> chooseShift(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), StringArgumentType.getString(var0x, "job")))
                     )
               )
         );
   }

   private static void retarget(ServerLevel var0, FLPVLumber.Chop var1) {
      ArrayList var2 = new ArrayList();

      for (String var4 : var1.tree.blocks) {
         int[] var5 = offset(var4);
         if (var5 != null && var5[1] >= 0 && var5[1] <= 2 && Math.abs(var5[0]) <= 1 && Math.abs(var5[2]) <= 1) {
            BlockPos var6 = new BlockPos(var1.tree.x + var5[0], var1.tree.y + var5[1], var1.tree.z + var5[2]);
            if (var0.getBlockState(var6).is(BlockTags.LOGS)) {
               for (Direction var8 : Plane.HORIZONTAL) {
                  if (!var0.getBlockState(var6.relative(var8)).is(BlockTags.LOGS)
                     && !var0.getBlockState(var6.relative(var8)).is(BlockTags.LEAVES)
                     && !var0.getBlockState(var6.relative(var8).above()).is(BlockTags.LEAVES)
                     && (var1.pos == null || !var6.equals(var1.pos) || var8 != var1.face)) {
                     var2.add(new Object[]{var6, var8});
                  }
               }
            }
         }
      }

      var1.age = 0;
      if (var2.isEmpty()) {
         var1.pos = new BlockPos(var1.tree.x, var1.tree.y, var1.tree.z);
         var1.face = null;
      } else {
         Object[] var9 = (Object[])var2.get(var0.random.nextInt(var2.size()));
         var1.pos = (BlockPos)var9[0];
         var1.face = (Direction)var9[1];
      }
   }

   private static String chopBar(FLPVLumber.Chop var0, int var1, int var2) {
      StringBuilder var3 = new StringBuilder("§6[Рубка] ");

      for (int var4 = 0; var4 < var1; var4++) {
         var3.append(var4 < var0.hits ? "§a■" : "§8■");
      }

      var3.append(" §f").append(var0.hits).append("/").append(var1).append("  ");

      for (int var5 = 0; var5 < var2; var5++) {
         var3.append(var5 < var0.misses ? "§c✕" : "§8✕");
      }

      return var3.toString();
   }

   private static void chopTick(MinecraftServer var0) {
      FLPVLumber.Config var1 = config();
      Iterator var2 = CHOPS.entrySet().iterator();

      while (var2.hasNext()) {
         Entry var3 = (Entry)var2.next();
         ServerPlayer var4 = var0.getPlayerList().getPlayer((UUID)var3.getKey());
         FLPVLumber.Chop var5 = (FLPVLumber.Chop)var3.getValue();
         if (var4 != null && var5.tree.fellAt <= 0L && ++var5.life <= 2400 && !(var4.distanceToSqr(var5.tree.x + 0.5, var5.tree.y, var5.tree.z + 0.5) > 100.0)) {
            ServerLevel var6 = var4.serverLevel();
            if (++var5.age >= Math.max(10, var1.chopMoveTicks)) {
               retarget(var6, var5);
            }

            if (var5.life % 3 == 0 && var5.pos != null) {
               double var7 = var5.face == null ? 0.0 : var5.face.getStepX() * 0.53;
               double var9 = var5.face == null ? 0.0 : var5.face.getStepZ() * 0.53;
               double var11 = var5.pos.getX() + 0.5 + var7;
               double var13 = var5.pos.getY() + 0.5;
               double var15 = var5.pos.getZ() + 0.5 + var9;
               if (var5.life % 6 == 0) {
                  FLPVApps.send(var4, "lumber", 5, var6x -> {
                     var6x.writeDouble(var11);
                     var6x.writeDouble(var13);
                     var6x.writeDouble(var15);
                  });
               }

               var6.sendParticles(var4, new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.1F), 1.6F), true, var11, var13, var15, 4, 0.08, 0.08, 0.08, 0.0);
               if (var5.life % 9 == 0) {
                  var6.sendParticles(var4, ParticleTypes.CRIT, true, var11, var13, var15, 2, 0.05, 0.05, 0.05, 0.0);
               }
            }
         } else {
            var2.remove();
         }
      }
   }

   private static FLPVLumber.Tree autoMark(ServerPlayer var0, BlockPos var1) {
      if (!(var0.getMainHandItem().getItem() instanceof AxeItem)) {
         return null;
      } else {
         ServerLevel var2 = var0.serverLevel();
         if (!var2.getBlockState(var1).is(BlockTags.LOGS)) {
            return null;
         } else {
            FLPVLumber.Site var3;
            synchronized (FLPVLumber.class) {
               var3 = siteOf(var0);
            }

            if (var3 != null && var3.forests != null && !var3.forests.isEmpty()) {
               boolean var14 = false;

               for (double[] var6 : var3.forests) {
                  double var7 = var1.getX() + 0.5 - var6[0];
                  double var9 = var1.getZ() + 0.5 - var6[1];
                  if (var7 * var7 + var9 * var9 <= var6[2] * var6[2]) {
                     var14 = true;
                     break;
                  }
               }

               if (!var14) {
                  return null;
               } else {
                  FLPVLumber.Tree var15 = markTree(var2, var1);
                  if (var15 == null || var15.blocks.size() < 4) {
                     return null;
                  } else if (notTree(var2, var15) != null) {
                     var0.displayClientMessage(Component.literal("§c[Лесопилка] Это не дерево: рубить можно только деревья, постройки и декор нельзя."), true);
                     return null;
                  } else {
                     var15.checked = true;
                     synchronized (FLPVLumber.class) {
                        var3.trees.add(var15);
                        rebuildIndex();
                        save();
                        return var15;
                     }
                  }
               }
            } else {
               return null;
            }
         }
      }
   }

   static boolean treeHit(ServerPlayer var0, BlockPos var1, Direction var2) {
      FLPVLumber.Tree var3;
      synchronized (FLPVLumber.class) {
         config();
         var3 = TREE_BLOCKS.get(var1.asLong());
      }

      if (var3 != null && var3.fellAt <= 0L && !var3.manual && !var3.checked) {
         String var13 = notTree(var0.serverLevel(), var3);
         if (var13 != null) {
            synchronized (FLPVLumber.class) {
               for (FLPVLumber.Site var7 : config().sites.values()) {
                  var7.trees.remove(var3);
               }

               rebuildIndex();
               save();
            }

            FLPV.LOGGER.info("[Lumber] {} {} {} is no tree ({}): forgotten", new Object[]{var3.x, var3.y, var3.z, var13});
            var3 = null;
         } else {
            var3.checked = true;
         }
      }

      if (var3 == null) {
         var3 = autoMark(var0, var1);
      }

      if (var3 == null || var3.fellAt > 0L) {
         return false;
      } else if (!(var0.getMainHandItem().getItem() instanceof AxeItem)) {
         var0.displayClientMessage(Component.literal("§e[Лесопилка] Возьмите топор: дерево рубят топором (ПКМ по стволу)."), true);
         return true;
      } else if (!shiftOk(var0, "cutter")) {
         return true;
      } else if (!cooldown(var0)) {
         return true;
      } else {
         ServerLevel var14 = var0.serverLevel();
         FLPVLumber.Config var15 = config();
         int var16 = Math.max(1, var15.treeHits);
         int var17 = Math.max(1, var15.chopMisses);
         FLPVLumber.Chop var8 = CHOPS.get(var0.getUUID());
         if (var8 != null && var8.tree == var3) {
            boolean var9 = var8.pos != null && var1.equals(var8.pos) && (var8.face == null || var2 == null || var2 == var8.face);
            FLPVLumber.Chop var18 = var8;
            blow(var0, () -> {
               if (CHOPS.get(var0.getUUID()) == var18 && var18.tree.fellAt <= 0L && !var0.hasDisconnected()) {
                  strike(var0, var18, var1, var9, var16, var17);
               }
            });
            return true;
         } else {
            var8 = new FLPVLumber.Chop(var3);
            retarget(var14, var8);
            CHOPS.put(var0.getUUID(), var8);
            var0.displayClientMessage(Component.literal("§6[Рубка] Бейте топором (ПКМ) точно в §eжёлтую отметину§6 на стволе, пока она не сменилась."), true);
            return true;
         }
      }
   }

   private static void blow(ServerPlayer var0, Runnable var1) {
      if (var0.getMainHandItem().getItem() instanceof FLPVAxeItem) {
         BLOWS.add(new FLPVLumber.Blow((long)(ticks + 4), var1));
      } else {
         var1.run();
      }
   }

   private static void blowTick() {
      List<FLPVLumber.Blow> var0 = BLOWS.stream().filter(var0x -> var0x.at <= ticks).toList();
      BLOWS.removeAll(var0);

      for (FLPVLumber.Blow var2 : var0) {
         var2.act.run();
      }
   }

   private static void strike(ServerPlayer var0, FLPVLumber.Chop var1, BlockPos var2, boolean var3, int var4, int var5) {
      ServerLevel var6 = var0.serverLevel();
      FLPVLumber.Tree var7 = var1.tree;
      if (var3) {
         var1.hits++;
         var6.playSound(null, var2, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.1F, 0.75F + var6.random.nextFloat() * 0.2F);
         var6.sendParticles(
            new BlockParticleOption(ParticleTypes.BLOCK, var6.getBlockState(var2)),
            var2.getX() + 0.5,
            var2.getY() + 0.5,
            var2.getZ() + 0.5,
            10,
            0.3,
            0.3,
            0.3,
            0.05
         );
         if (var1.hits >= var4) {
            CHOPS.remove(var0.getUUID());
            TREE_HITS.remove(var7);
            fell(var6, var0, var7);
            return;
         }

         retarget(var6, var1);
      } else {
         var1.misses++;
         var6.playSound(null, var2, SoundEvents.SHIELD_BLOCK, SoundSource.BLOCKS, 0.6F, 1.5F);
         if (var1.misses >= var5) {
            var1.hits = 0;
            var1.misses = 0;
            retarget(var6, var1);
            var0.displayClientMessage(Component.literal("§c[Рубка] Топор соскользнул: рубка сначала."), true);
            return;
         }
      }

      var0.displayClientMessage(Component.literal(chopBar(var1, var4, var5)), true);
   }

   private static boolean cooldown(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_HIT.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 300L) {
         return false;
      } else {
         LAST_HIT.put(var0.getUUID(), var1);
         return true;
      }
   }

   static synchronized void fell(ServerLevel var0, ServerPlayer var1, FLPVLumber.Tree var2) {
      for (String var4 : var2.blocks) {
         int[] var5 = offset(var4);
         if (var5 != null) {
            BlockPos var6 = new BlockPos(var2.x + var5[0], var2.y + var5[1], var2.z + var5[2]);
            if (var0.getChunkSource().getChunkNow(var6.getX() >> 4, var6.getZ() >> 4) != null) {
               var0.setBlock(var6, Blocks.AIR.defaultBlockState(), 18);
               if (var0.getBlockState(var6.above()).is(Blocks.SNOW)) {
                  var0.setBlock(var6.above(), Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }

      var2.fellAt = System.currentTimeMillis();
      Vec3 var7 = Vec3.directionFromRotation(0.0F, var1.getYRot());
      LumberPieceEntity var8 = spawn(
         var0, 0, new Vec3(var2.x + 0.5 + var7.x * 2.5, var2.y + 0.2, var2.z + 0.5 + var7.z * 2.5), var1.getYRot(), sideOf(var1)
      );
      var8.setFalling(true);
      var0.playSound(null, var2.x, var2.y, var2.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.6F, 0.6F);

      for (ServerPlayer var10 : var0.getEntitiesOfClass(
         ServerPlayer.class,
         new AABB(var2.x - 1, var2.y - 1, var2.z - 1, var2.x + 2, var2.y + 3, var2.z + 2).expandTowards(var7.x * 6.0, 0.0, var7.z * 6.0)
      )) {
         if (var10 != var1) {
            var10.displayClientMessage(Component.literal("§c§lБЕРЕГИСЬ!"), true);
            var10.hurt(var0.damageSources().fallingBlock(var1), 8.0F);
         }
      }

      var1.displayClientMessage(Component.literal("§a[Лесопилка] Дерево упало. Разрубите бревно топором на чурбаки (ПКМ)."), true);
      save();
   }

   static LumberPieceEntity spawn(ServerLevel var0, int var1, Vec3 var2, float var3, String var4) {
      LumberPieceEntity var5 = new LumberPieceEntity((EntityType<? extends LumberPieceEntity>)FLPVEntities.LUMBER.get(), var0);
      var5.setKind(var1);
      var5.side = var4;
      var5.setPos(var2.x, var2.y, var2.z);
      var5.setYRot(var3);
      var0.addFreshEntity(var5);
      return var5;
   }

   private static String sideOf(ServerPlayer var0) {
      String var1 = keyOf(var0);
      return var1 == null ? "" : var1;
   }

   static void onHit(ServerPlayer var0, LumberPieceEntity var1) {
      if (var1.getKind() == 0 && !var1.isFalling()) {
         if (!(var0.getMainHandItem().getItem() instanceof AxeItem)) {
            var0.displayClientMessage(Component.literal("§e[Лесопилка] Бревно рубят топором."), true);
         } else if (shiftOk(var0, "cutter")) {
            if (cooldown(var0)) {
               blow(var0, () -> {
                  if (var1.isAlive() && !var0.hasDisconnected()) {
                     chop(var0, var1);
                  }
               });
            }
         }
      }
   }

   private static void chop(ServerPlayer var0, LumberPieceEntity var1) {
      ServerLevel var2 = var0.serverLevel();
      var1.chops++;
      var2.playSound(null, var1.getX(), var1.getY(), var1.getZ(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 1.0F);
      int var3 = Math.max(1, config().logChops);
      if (var1.chops < var3) {
         var0.displayClientMessage(Component.literal("§6[Лесопилка] Разделка: " + var1.chops + " / " + var3), true);
      } else {
         Vec3 var4 = Vec3.directionFromRotation(0.0F, var1.getYRot());
         int var5 = Math.max(1, config().chunksPerLog);

         for (int var6 = 0; var6 < var5; var6++) {
            double var7 = (var6 - (var5 - 1) / 2.0) * 1.5;
            spawn(var2, 1, var1.position().add(var4.x * var7, 0.1, var4.z * var7), var1.getYRot(), var1.side);
         }

         var2.playSound(null, var1.getX(), var1.getY(), var1.getZ(), SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
         var1.discard();
         var0.displayClientMessage(Component.literal("§a[Лесопилка] Бревно разделано на " + var5 + " чурбака: несите их на склад брёвен."), true);
      }
   }

   static boolean carrying(ServerPlayer var0) {
      return FLPVCrateEntity.carriedBy(var0)
         ? true
         : !var0.level()
            .getEntitiesOfClass(LumberPieceEntity.class, var0.getBoundingBox().inflate(3.0), var1 -> var1.isAlive() && var1.getCarrierId() == var0.getId())
            .isEmpty();
   }

   static void onUse(ServerPlayer var0, LumberPieceEntity var1) {
      if (keyOf(var0) == null) {
         var0.displayClientMessage(Component.literal("§c[Лесопилка] Работать могут только бойцы сторон и ЧВК."), true);
      } else {
         int var2 = var1.getKind();
         if (var1.getCarrierId() == var0.getId()) {
            if (var0.isShiftKeyDown()) {
               putDown(var0, var1);
            } else {
               if (var2 == 3) {
                  startLoading(var0);
               } else {
                  var0.displayClientMessage(
                     Component.literal(
                        var2 == 2
                           ? "§e[Лесопилка] Несите связку на склад досок. Положить: Shift + ПКМ."
                           : (
                              var1.stored
                                 ? "§e[Лесопилка] Несите чурбак к пиле. Положить: Shift + ПКМ."
                                 : "§e[Лесопилка] Несите чурбак на склад брёвен. Положить: Shift + ПКМ."
                           )
                     ),
                     true
                  );
               }
            }
         } else if (var1.getCarrierId() < 0) {
            if (var2 == 0) {
               if (var0.getMainHandItem().getItem() instanceof AxeItem) {
                  onHit(var0, var1);
               } else {
                  var0.displayClientMessage(Component.literal("§e[Лесопилка] Бревно не поднять: разрубите его топором (ПКМ или ЛКМ)."), true);
               }
            } else if (carrying(var0)) {
               var0.displayClientMessage(Component.literal("§c[Лесопилка] Руки заняты."), true);
            } else {
               String var3 = var2 == 3 ? "driver" : (var2 != 2 && !var1.stored ? "cutter" : "sawyer");
               if (shiftOk(var0, var3)) {
                  if (var2 == 2 && var1.owner != null && !var1.owner.equals(var0.getUUID()) && !var0.hasPermissions(2)) {
                     var0.displayClientMessage(
                        Component.literal("§c[Лесопилка] Это " + var1.title() + " игрока «" + var1.ownerName + "»: забрать её может только он."), true
                     );
                  } else {
                     if (var1.getVehicleId() >= 0) {
                        var1.setVehicleId(-1);
                     }

                     var1.setCarrierId(var0.getId());
                     if (var2 == 1 && var1.stored) {
                        refill(var0.serverLevel(), var1);
                     }

                     var0.displayClientMessage(Component.literal("§e[Лесопилка] Вы несёте: " + var1.title() + ". Положить: Shift + ПКМ."), true);
                  }
               }
            }
         }
      }
   }

   static void putDown(ServerPlayer var0, LumberPieceEntity var1) {
      var1.setCarrierId(-1);
      Vec3 var2 = Vec3.directionFromRotation(0.0F, var0.getYRot());
      var1.setPos(var0.getX() + var2.x * 1.2, var0.getY() + 0.1, var0.getZ() + var2.z * 1.2);
      LOADING.remove(var0.getUUID());
   }

   private static List<LumberPieceEntity> inStore(ServerLevel var0, FLPVLumber.Site var1) {
      double var2 = config().storeRadius + 1.0;
      return new ArrayList<>(
         var0.getEntitiesOfClass(
            LumberPieceEntity.class,
            new AABB(var1.store[0] - var2, var1.store[1] - 3.0, var1.store[2] - var2, var1.store[0] + var2, var1.store[1] + 48.0, var1.store[2] + var2),
            var0x -> var0x.stored && var0x.getKind() == 1 && var0x.getCarrierId() < 0
         )
      );
   }

   private static void layDown(FLPVLumber.Site var0, List<LumberPieceEntity> var1, LumberPieceEntity var2) {
      double var3 = var0.store[0];
      double var5 = var0.store[1];
      double var7 = var0.store[2];

      for (int var9 = 0; var9 < 48; var9++) {
         double var10 = var0.store[0] + var9 % 4 * 0.9 - 1.35;
         double var12 = var0.store[1] + var9 / 12 * 0.8;
         double var14 = var0.store[2] + var9 / 4 % 3 * 0.9 - 0.9;
         boolean var16 = true;

         for (LumberPieceEntity var18 : var1) {
            if (Math.abs(var18.getX() - var10) < 0.45 && Math.abs(var18.getZ() - var14) < 0.45 && Math.abs(var18.getY() - var12) < 0.45) {
               var16 = false;
               break;
            }
         }

         var3 = var10;
         var5 = var12;
         var7 = var14;
         if (var16) {
            break;
         }
      }

      var2.setPos(var3, var5, var7);
      var2.setYRot(0.0F);
      var1.add(var2);
   }

   private static void refill(ServerLevel var0, LumberPieceEntity var1) {
      FLPVLumber.Site var2 = config().sites.get(var1.side);
      if (var2 != null && var2.store != null && var2.storeMore > 0) {
         List var3 = inStore(var0, var2);
         var3.remove(var1);
         if (var3.size() < 48) {
            var2.storeMore--;
            LumberPieceEntity var4 = spawn(var0, 1, new Vec3(var2.store[0], var2.store[1], var2.store[2]), 0.0F, var1.side);
            var4.stored = true;
            layDown(var2, var3, var4);
            save();
         }
      }
   }

   private static void storeTick(MinecraftServer var0) {
      ServerLevel var1 = var0.overworld();
      boolean var2 = false;

      for (Entry<String, FLPVLumber.Site> var4 : config().sites.entrySet()) {
         FLPVLumber.Site var5 = var4.getValue();
         if (var5.store != null && var1.getChunkSource().getChunkNow(Mth.floor(var5.store[0]) >> 4, Mth.floor(var5.store[2]) >> 4) != null) {
            List<LumberPieceEntity> var6 = inStore(var1, var5);
            if (var6.size() > 48) {
               var6.sort(Comparator.comparingDouble(Entity::getY));

               for (int var9 = 48; var9 < var6.size(); var9++) {
                  var6.get(var9).discard();
                  var5.storeMore++;
               }

               var2 = true;
            } else if (var5.storeMore > 0 && var6.size() < 48 && var1.isPositionEntityTicking(BlockPos.containing(var5.store[0], var5.store[1], var5.store[2]))) {
               for (int var7 = Math.min(var5.storeMore, 48 - var6.size()); var7 > 0; var7--) {
                  var5.storeMore--;
                  LumberPieceEntity var8 = spawn(var1, 1, new Vec3(var5.store[0], var5.store[1], var5.store[2]), 0.0F, var4.getKey());
                  var8.stored = true;
                  layDown(var5, var6, var8);
               }

               var2 = true;
            }
         }
      }

      if (var2) {
         save();
      }
   }

   static synchronized void carried(ServerLevel var0, ServerPlayer var1, LumberPieceEntity var2) {
      FLPVLumber.Site var3 = siteOf(var1);
      if (var3 != null) {
         FLPVLumber.Config var4 = config();
         int var5 = var2.getKind();
         sendTarget(var1, var5 == 1 ? (var2.stored ? 1 : 0) : (var5 == 2 ? 2 : -1));
         switch (var2.getKind()) {
            case 1:
               if (!var2.stored && var3.store != null && near(var1, var3.store, var4.storeRadius)) {
                  var2.stored = true;
                  var2.setCarrierId(-1);
                  List var6 = inStore(var0, var3);
                  var6.remove(var2);
                  if (var6.size() < 48) {
                     layDown(var3, var6, var2);
                  } else {
                     var2.discard();
                     var3.storeMore++;
                     save();
                  }

                  action(var1, CUT, var4.cutterChunks, var4.cutterDollars, var4.cutterMaterials, "лесоруб", "чурбаков на склад");
               } else if (var2.stored
                  && var3.saw != null
                  && var1.distanceToSqr(var3.saw[0] + 0.5, var3.saw[1] + 0.5, var3.saw[2] + 0.5) <= var4.sawReach * var4.sawReach) {
                  var2.discard();
                  var3.sawQueue++;
                  MY_CHUNKS.merge(var1.getUUID(), 1, Integer::sum);
                  save();
                  FLPVSaws.show(var0, var3, SAW_JOBS.get(sideOf(var1)));
                  var0.playSound(null, var1.getX(), var1.getY(), var1.getZ(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                  action(var1, SAW, var4.sawActions, var4.sawDollars, var4.sawMaterials, "рамщик", "действий");
                  var1.sendSystemMessage(
                     Component.literal(
                        "§a[Лесопилка] Чурбак на пиле (ваших: "
                           + MY_CHUNKS.getOrDefault(var1.getUUID(), 0)
                           + "). ПКМ по пиле пустыми руками: запустить распил."
                     )
                  );
               }
               break;
            case 2:
               if (var3.sheets != null && near(var1, var3.sheets, var4.sheetsRadius)) {
                  var2.discard();
                  var3.sheetCount++;
                  action(var1, SAW, var4.sawActions, var4.sawDollars, var4.sawMaterials, "рамщик", "действий");
                  if (var3.sheetCount >= Math.max(1, var4.sheetsPerPack)) {
                     var3.sheetCount = var3.sheetCount - Math.max(1, var4.sheetsPerPack);
                     spawnPack(var0, var3, sideOf(var1), var1, var2.getLook());
                  } else {
                     var1.displayClientMessage(Component.literal("§a[Лесопилка] Связок на складе: " + var3.sheetCount + " / " + var4.sheetsPerPack + " до стопки."), true);
                  }

                  save();
               }
               break;
            case 3:
               loadingTick(var0, var1, var2);
         }
      }
   }

   private static boolean near(ServerPlayer var0, double[] var1, double var2) {
      double var4 = var0.getX() - var1[0];
      double var6 = var0.getY() - var1[1];
      double var8 = var0.getZ() - var1[2];
      return var4 * var4 + var8 * var8 <= var2 * var2 && Math.abs(var6) <= 4.0;
   }

   private static void spawnPack(ServerLevel var0, FLPVLumber.Site var1, String var2, ServerPlayer var3, int var4) {
      double[] var5 = var1.sheets;
      float var6 = var5.length > 3 ? (float)var5[3] : 0.0F;
      Vec3 var7 = Vec3.directionFromRotation(0.0F, var6);
      Vec3 var8 = new Vec3(-var7.z, 0.0, var7.x);
      List<LumberPieceEntity> var9 = var0.getEntitiesOfClass(
         LumberPieceEntity.class,
         new AABB(var5[0], var5[1], var5[2], var5[0], var5[1], var5[2]).inflate(16.0, 6.0, 16.0),
         var0x -> var0x.getKind() == 3 && var0x.getCarrierId() < 0 && var0x.getVehicleId() < 0
      );

      for (int var10 = 0; var10 < 32; var10++) {
         int var11 = var10 % 4;
         int var12 = var10 / 4 % 4;
         int var13 = var10 / 16;
         Vec3 var14 = new Vec3(var5[0], var5[1] + var13 * 0.9, var5[2]).add(var8.scale(var11 * 1.1)).add(var7.scale(var12 * 2.2));
         boolean var15 = false;

         for (LumberPieceEntity var17 : var9) {
            if (var17.position().distanceToSqr(var14) < 0.5) {
               var15 = true;
               break;
            }
         }

         if (!var15) {
            LumberPieceEntity var18 = spawn(var0, 3, var14, var6 + 90.0F, var2);
            var18.setLook(var4);
            var3.sendSystemMessage(Component.literal("§a[Лесопилка] Готова " + var18.title() + ": она лежит на складе 10 минут, её можно грузить в фуру."));
            return;
         }
      }

      spawn(var0, 3, new Vec3(var5[0], var5[1] + 2.0, var5[2]), var6 + 90.0F, var2).setLook(var4);
   }

   private static void action(ServerPlayer var0, Map<UUID, Integer> var1, int var2, int var3, int var4, String var5, String var6) {
      int var7 = var1.merge(var0.getUUID(), 1, Integer::sum);
      var2 = Math.max(1, var2);
      if (var7 < var2) {
         var0.displayClientMessage(Component.literal("§6[Лесопилка] Смена (" + var5 + "): " + var7 + " / " + var2 + " " + var6), true);
      } else {
         var1.put(var0.getUUID(), 0);
         FLPVPromotion.addSide(var0, var1 == CUT ? 1000 : 300);
         FLPVJobUnits.task(var0, FLPVJobUnits.Job.LUMBER, 1);
         pay(var0, var3, var4, var5, "смена " + var5 + "а");
      }
   }

   private static void pay(ServerPlayer var0, int var1, int var2, String var3, String var4) {
      UUID var5 = var0.getUUID();
      int var6 = (int)FLPVJobIncome.scale(var5, "lumber$", Math.max(0, var1));
      int var7 = (int)Math.min((long)var6, hourLeft(var5));
      addEarned(var5, var7);
      int var8 = (int)FLPVJobIncome.scale(var5, "lumber-mat", Math.max(0, var2));
      int var9 = FLPVMaterials.add(var0, var8);
      FLPVUserDataManager.UserData var10 = FLPVUserDataManager.getUserData(var5, var0.getGameProfile().getName());
      if (var10 != null && var7 > 0) {
         FLPVBank.note(var0.getGameProfile().getName(), "Лесопилка");
         var10.dollars = (int)Math.min(2147483647L, (long)var10.dollars + var7);
         FLPVUserDataManager.saveUserData(var5, var10);
         FLPVPromotion.addEarnings(var5, var7);
      }

      FLPVUserDataManager.triggerSync(var0);
      FLPVMaterials.sync(var0);
      var0.serverLevel().playSound(null, var0.getX(), var0.getY(), var0.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.8F, 1.1F);
      String var11 = var7 < var6 ? " §7(лимит " + hourLimit() + " $ в час, новый час через " + hourMinutesLeft(var5) + " мин)" : "";
      var0.sendSystemMessage(Component.literal("§a[Лесопилка] " + var4 + ": +" + var7 + " $" + var11));
      FLPVActionLog.log(var0.getGameProfile().getName(), "Лесопилка", var4, var7 + " $" + (var7 < var6 ? " (лимит часа)" : ""));
   }

   static long hourLimit() {
      int var0 = config().hourCap;
      return var0 <= 0 ? Long.MAX_VALUE : var0;
   }

   private static long hourLeft(UUID var0) {
      long var1 = hourLimit();
      if (var1 == Long.MAX_VALUE) {
         return var1;
      } else {
         long[] var3 = HOUR.get(var0);
         return var3 != null && System.currentTimeMillis() - var3[0] < 3600000L ? Math.max(0L, var1 - var3[1]) : var1;
      }
   }

   private static void addEarned(UUID var0, long var1) {
      if (var1 > 0L) {
         long var3 = System.currentTimeMillis();
         long[] var5 = HOUR.get(var0);
         if (var5 == null || var3 - var5[0] >= 3600000L) {
            HOUR.put(var0, var5 = new long[]{var3, 0L});
         }

         var5[1] += var1;
      }
   }

   private static int hourMinutesLeft(UUID var0) {
      long[] var1 = HOUR.get(var0);
      return var1 == null ? 60 : (int)Math.max(1L, (var1[0] + 3600000L - System.currentTimeMillis() + 59999L) / 60000L);
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var0.getHand() == InteractionHand.MAIN_HAND) {
         if (treeHit(var1, var0.getPos(), var0.getFace())) {
            var0.setCanceled(true);
         } else {
            synchronized (FLPVLumber.class) {
               FLPVLumber.Site var3 = siteOf(var1);
               if (var3 != null && var3.saw != null) {
                  BlockPos var4 = FLPVSaws.point(var1.level(), var0.getPos());
                  if (var4.getX() == var3.saw[0] && var4.getY() == var3.saw[1] && var4.getZ() == var3.saw[2]) {
                     var0.setCanceled(true);
                     if (shiftOk(var1, "sawyer")) {
                        FLPVLumber.SawGame var5 = GAMES.get(var1.getUUID());
                        FLPVLumber.Config var6 = config();
                        if (!var6.sawGame) {
                           startSaw(var1, var3);
                        } else if (var5 != null) {
                           boolean var7 = var5.pos >= 9 && var5.pos <= 11;
                           if (var7) {
                              var5.hits++;
                           } else {
                              var5.misses++;
                           }

                           var1.serverLevel()
                              .playSound(
                                 null, var4, var7 ? SoundEvents.WOOD_HIT : SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, var7 ? 1.0F : 0.3F, var7 ? 1.2F : 1.6F
                              );
                           if (var5.misses >= Math.max(1, var6.sawMisses)) {
                              GAMES.remove(var1.getUUID());
                              var1.displayClientMessage(Component.literal("§c[Лесопилка] Пила увела: попробуйте ещё раз (ПКМ по пиле)."), true);
                           } else if (var5.hits >= Math.max(1, var6.sawHits)) {
                              GAMES.remove(var1.getUUID());
                              var3.sawQueue = Math.max(0, var3.sawQueue - 1);
                              LumberPieceEntity var8 = spawn(var1.serverLevel(), 2, var1.position(), var1.getYRot(), var5.side);
                              var8.setCarrierId(var1.getId());
                              var8.setLook(nextLook(var3));
                              save();
                              action(var1, SAW, var6.sawActions, var6.sawDollars, var6.sawMaterials, "рамщик", "действий");
                              var1.sendSystemMessage(Component.literal("§a[Лесопилка] Готова " + var8.title() + ": несите её на склад досок."));
                           }
                        } else if (carrying(var1)) {
                           var1.displayClientMessage(Component.literal("§e[Лесопилка] Чурбак кладут на пилу, подойдя к ней. Пилят пустыми руками."), true);
                        } else if (var3.sawQueue <= 0) {
                           var1.displayClientMessage(Component.literal("§c[Лесопилка] На пиле нет чурбаков: принесите со склада брёвен."), true);
                        } else {
                           GAMES.put(var1.getUUID(), new FLPVLumber.SawGame(sideOf(var1)));
                           var1.sendSystemMessage(
                              Component.literal("§6[Лесопилка] Распил: жмите ПКМ по пиле, когда метка в §aзелёном§6 (" + var6.sawHits + " попадания).")
                           );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void startSaw(ServerPlayer var0, FLPVLumber.Site var1) {
      String var2 = sideOf(var0);
      FLPVLumber.SawJob var3 = SAW_JOBS.get(var2);
      if (var3 != null) {
         var0.displayClientMessage(
            Component.literal("§e[Лесопилка] Пила занята: пилит «" + var3.name + "», ещё " + Math.max(1, (var3.total - var3.ticks) / 20) + " с."), true
         );
      } else if (carrying(var0)) {
         var0.displayClientMessage(Component.literal("§e[Лесопилка] Чурбак кладут на пилу, подойдя к ней с ним. Запускают пустыми руками."), true);
      } else {
         int var4 = MY_CHUNKS.getOrDefault(var0.getUUID(), 0);
         boolean var5 = var4 <= 0 && var1.orphans > 0 && var1.sawQueue > 0;
         if (var4 <= 0 && !var5) {
            var0.displayClientMessage(Component.literal("§c[Лесопилка] На пиле нет вашего чурбака: принесите его со склада брёвен."), true);
         } else {
            if (var5) {
               var1.orphans--;
            } else {
               MY_CHUNKS.put(var0.getUUID(), var4 - 1);
            }

            var1.sawQueue = Math.max(0, var1.sawQueue - 1);
            FLPVLumber.SawJob var6 = new FLPVLumber.SawJob(var0.getUUID(), var0.getGameProfile().getName(), Math.max(1, config().sawSeconds) * 20);
            SAW_JOBS.put(var2, var6);
            save();
            if (FLPVSaws.at(var0.serverLevel(), var1) != null) {
               FLPVSaws.show(var0.serverLevel(), var1, var6);
            } else {
               var0.serverLevel().playSound(null, var1.saw[0] + 0.5, var1.saw[1] + 0.5, var1.saw[2] + 0.5, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 0.7F);
            }

            var0.sendSystemMessage(
               Component.literal("§a[Лесопилка] Пила запущена (" + config().sawSeconds + " с). Связка появится у выхода пилы; забрать её можете только вы.")
            );
         }
      }
   }

   private static void sawJobTick(MinecraftServer var0) {
      ServerLevel var1 = var0.overworld();
      Iterator var2 = SAW_JOBS.entrySet().iterator();

      while (var2.hasNext()) {
         Entry var3 = (Entry)var2.next();
         FLPVLumber.Site var4 = config().sites.get(var3.getKey());
         FLPVLumber.SawJob var5 = (FLPVLumber.SawJob)var3.getValue();
         if (var4 != null && var4.saw != null) {
            var5.ticks++;
            double var6 = var4.saw[0] + 0.5;
            double var8 = var4.saw[1] + 1.0;
            double var10 = var4.saw[2] + 0.5;
            boolean var12 = var1.getChunkSource().getChunkNow(var4.saw[0] >> 4, var4.saw[2] >> 4) != null;
            boolean var13 = var12 && FLPVSaws.at(var1, var4) != null;
            if (var12 && !var13 && var5.ticks % 10 == 0) {
               var1.playSound(null, var6, var8, var10, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 0.6F + var1.random.nextFloat() * 0.3F);
               var1.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BIRCH_PLANKS.defaultBlockState()), var6, var8, var10, 8, 0.35, 0.1, 0.35, 0.05);
            }

            ServerPlayer var14 = var0.getPlayerList().getPlayer(var5.owner);
            if (var14 != null && var5.ticks % 20 == 0 && var5.ticks < var5.total) {
               var14.displayClientMessage(Component.literal("§6[Лесопилка] Распил: " + var5.ticks * 100 / var5.total + " %"), true);
            }

            if (var5.ticks >= var5.total && var12) {
               var2.remove();
               double[] var15 = var13 ? FLPVSaws.out(var1, var4) : null;
               Vec3 var16 = var4.sawOut != null
                  ? new Vec3(var4.sawOut[0], var4.sawOut[1], var4.sawOut[2])
                  : (var15 != null ? new Vec3(var15[0], var15[1], var15[2]) : new Vec3(var6, var8 + 0.1, var10));
               LumberPieceEntity var17 = spawn(var1, 2, var16, var15 == null ? 0.0F : (float)var15[3], (String)var3.getKey());
               var17.setLook(nextLook(var4));
               if (var13) {
                  FLPVSaws.show(var1, var4, null);
               }

               var17.owner = var5.owner;
               var17.ownerName = var5.name;
               var1.playSound(null, var16.x, var16.y, var16.z, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
               if (var14 != null) {
                  FLPVLumber.Config var18 = config();
                  action(var14, SAW, var18.sawActions, var18.sawDollars, var18.sawMaterials, "рамщик", "действий");
                  var14.sendSystemMessage(Component.literal("§a[Лесопилка] У выхода пилы готова " + var17.title() + ": заберите её (ПКМ) и несите на склад досок."));
               }

               save();
            }
         } else {
            var2.remove();
         }
      }
   }

   private static int nextLook(FLPVLumber.Site var0) {
      return var0.sawn++ / Math.max(1, config().sheetsPerPack) % 2;
   }

   public static synchronized void sawBroken(ServerPlayer var0, BlockPos var1) {
      if (var0.serverLevel() == var0.server.overworld()) {
         boolean var2 = false;

         for (Entry var4 : config().sites.entrySet()) {
            FLPVLumber.Site var5 = (FLPVLumber.Site)var4.getValue();
            if (var5.saw != null && FLPVSaws.posOf(var5).equals(var1)) {
               var5.saw = null;
               SAW_JOBS.remove(var4.getKey());
               var2 = true;
               var0.sendSystemMessage(
                  Component.literal("§e[Лесопилка] Пила площадки " + (String)var4.getKey() + " снята. Поставить: /fp lumber saw " + (String)var4.getKey())
               );
            }
         }

         if (var2) {
            save();
            syncAll(var0.server);
         }
      }
   }

   private static void sawTick(MinecraftServer var0) {
      Iterator var1 = GAMES.entrySet().iterator();

      while (var1.hasNext()) {
         Entry var2 = (Entry)var1.next();
         ServerPlayer var3 = var0.getPlayerList().getPlayer((UUID)var2.getKey());
         FLPVLumber.SawGame var4 = (FLPVLumber.SawGame)var2.getValue();
         FLPVLumber.Site var5 = var3 == null ? null : siteOf(var3);
         if (var3 == null
            || var5 == null
            || var5.saw == null
            || ++var4.ticks > 800
            || var3.distanceToSqr(var5.saw[0] + 0.5, var5.saw[1] + 0.5, var5.saw[2] + 0.5) > 36.0) {
            var1.remove();
         } else if (var4.ticks % 2 == 0) {
            var4.pos = var4.pos + var4.dir;
            if (var4.pos <= 0 || var4.pos >= 20) {
               var4.dir = -var4.dir;
            }

            StringBuilder var6 = new StringBuilder("§8[");

            for (int var7 = 0; var7 < 21; var7++) {
               boolean var8 = var7 >= 9 && var7 <= 11;
               var6.append(var7 == var4.pos ? "§f█" : (var8 ? "§a▌" : "§7▌"));
            }

            var6.append("§8] §e").append(var4.hits).append("/").append(config().sawHits).append(" §c").append(var4.misses).append("✕");
            var3.displayClientMessage(Component.literal(var6.toString()), true);
         }
      }
   }

   private static boolean truckOk(FLPVHaulVehicles.Truck var0) {
      return var0 != null && FLPVHaulVehicles.hasBody(var0) && FLPVTrucker.allowedTruck(var0);
   }

   private static void startLoading(ServerPlayer var0) {
      FLPVHaulVehicles.Truck var1 = FLPVHaulVehicles.nearest(var0.serverLevel(), var0.position(), config().truckReach, FLPVLumber::truckOk);
      if (var1 == null) {
         var0.displayClientMessage(Component.literal("§c[Лесопилка] Рядом нет фуры: стопки грузят в Урал, КамАЗ или M939 (подойдите к кузову)."), true);
      } else if (onTruck(var0.serverLevel(), var1.entityId()).size() >= Math.max(1, config().packsPerTruck)) {
         var0.displayClientMessage(Component.literal("§c[Лесопилка] Кузов полон: " + config().packsPerTruck + " стопки."), true);
      } else {
         LOADING.put(var0.getUUID(), new int[]{var1.entityId(), 0});
         var0.displayClientMessage(Component.literal("§6[Лесопилка] Погрузка: стойте у кузова " + config().loadSeconds + " с."), true);
      }
   }

   private static void loadingTick(ServerLevel var0, ServerPlayer var1, LumberPieceEntity var2) {
      int[] var3 = LOADING.get(var1.getUUID());
      if (var3 != null) {
         FLPVHaulVehicles.Truck var4 = FLPVHaulVehicles.find(var0, var3[0]);
         double var5 = config().truckReach + 1.0;
         if (truckOk(var4) && !(var4.builder().distanceToSqr(var1) > (var5 + 4.0) * (var5 + 4.0))) {
            var3[1] += 5;
            int var7 = Math.max(1, config().loadSeconds) * 20;
            if (var3[1] < var7) {
               var1.displayClientMessage(Component.literal("§6[Лесопилка] Погрузка: " + var3[1] * 100 / var7 + " %"), true);
            } else {
               LOADING.remove(var1.getUUID());
               List var8 = onTruck(var0, var4.entityId());
               if (var8.size() >= Math.max(1, config().packsPerTruck)) {
                  var1.displayClientMessage(Component.literal("§c[Лесопилка] Кузов полон."), true);
               } else {
                  var2.setCarrierId(-1);
                  var2.setVehicleId(var4.entityId());
                  var8.add(var2);
                  place(var4, var8);
                  var0.playSound(null, var1.getX(), var1.getY(), var1.getZ(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
                  var1.displayClientMessage(Component.literal("§a[Лесопилка] Стопка в кузове: " + var8.size() + " / " + config().packsPerTruck + "."), true);
               }
            }
         } else {
            LOADING.remove(var1.getUUID());
            var1.displayClientMessage(Component.literal("§c[Лесопилка] Погрузка прервана: отошли от фуры."), true);
         }
      }
   }

   static List<LumberPieceEntity> onTruck(ServerLevel var0, int var1) {
      Entity var2 = var0.getEntity(var1);
      return var2 == null
         ? new ArrayList<>()
         : new ArrayList<>(
            var0.getEntitiesOfClass(
               LumberPieceEntity.class, var2.getBoundingBox().inflate(16.0), var1x -> var1x.isAlive() && var1x.getVehicleId() == var1 && var1x.getKind() != 4
            )
         );
   }

   static boolean atPlywoodStore(LumberPieceEntity var0) {
      FLPVLumber.Config var1 = config();
      if (var1 == null) {
         return false;
      } else {
         for (FLPVLumber.Site var3 : var1.sites.values()) {
            if (var3.sheets != null) {
               double var4 = var0.getX() - var3.sheets[0];
               double var6 = var0.getZ() - var3.sheets[2];
               if (var4 * var4 + var6 * var6 <= 576.0 && Math.abs(var0.getY() - var3.sheets[1]) <= 6.0) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static void place(FLPVHaulVehicles.Truck var0, List<LumberPieceEntity> var1) {
      double[] var2 = FLPVHaulVehicles.bed(var0);
      float var3 = FLPVHaulVehicles.yawOf(var0);

      for (int var4 = 0; var4 < var1.size(); var4++) {
         double var5 = var2[1] - 0.6 - var4 * 1.05;
         if (var5 < var2[2] + 0.4) {
            var5 = var2[2] + 0.4;
         }

         LumberPieceEntity var7 = (LumberPieceEntity)var1.get(var4);
         Vec3 var8 = FLPVHaulVehicles.bedPoint(var0, 0.0, var2[0], var5);
         var7.setPos(var8.x, var8.y, var8.z);
         var7.setYRot(var3);
         var7.setDeltaMovement(Vec3.ZERO);
         var7.setBedSlot(0.0, var2[0], var5);
      }
   }

   static void checkLoaded(ServerLevel var0, LumberPieceEntity var1) {
      FLPVHaulVehicles.State var2 = FLPVHaulVehicles.state(var0, var1.getVehicleId());
      if (var2 == FLPVHaulVehicles.State.WRECKED) {
         var1.discard();
      } else if (var2 != FLPVHaulVehicles.State.ALIVE) {
         var1.setVehicleId(-1);
         var1.setNoGravity(false);
         var1.setOnGround(false);
      } else {
         FLPVHaulVehicles.Truck var3 = FLPVHaulVehicles.find(var0, var1.getVehicleId());
         if (var3 != null) {
            Vector3f var4 = var1.getBedSlot();
            if (Float.isFinite(var4.x)) {
               Vec3 var5 = FLPVHaulVehicles.bedPoint(var3, var4.x, var4.y, var4.z);
               var1.setPos(var5.x, var5.y, var5.z);
               var1.setYRot(FLPVHaulVehicles.yawOf(var3));
            }
         }
      }
   }

   private static void deliveryTick(MinecraftServer var0) {
      FLPVLumber.Config var1 = config();
      HashMap<Integer, List<LumberPieceEntity>> var2 = new HashMap<>();
      ServerLevel var3 = var0.overworld();

      for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
         if (var5.level() == var3 && var5.isPassenger()) {
            Entity var6 = var5.getRootVehicle();
            if (!var2.containsKey(var6.getId())) {
               List<LumberPieceEntity> var7 = onTruck(var3, var6.getId());
               if (!var7.isEmpty()) {
                  var2.put(var6.getId(), var7);
               }
            }
         }
      }

      STANDING.keySet().retainAll(var2.keySet());

      for (Entry<Integer, List<LumberPieceEntity>> var22 : var2.entrySet()) {
         Entity var23 = var3.getEntity(var22.getKey());
         ServerPlayer var24 = var23 == null ? null : driverOf(var23);
         if (var24 != null) {
            FLPVLumber.Site var8 = siteOf(var24);
            if (var8 != null && var8.unload != null) {
               sendTarget(var24, 3);
               String var9 = config().shifts.get(var24.getUUID().toString());
               if (config().requireShift && !var24.hasPermissions(2) && !"driver".equals(var9)) {
                  var24.displayClientMessage(Component.literal("§c[Лесопилка] Доски и фанеру сдаёт смена «перевозчик» (выберите её у NPC «Лесоруб»)."), true);
               } else {
                  double var10 = var23.getX() - var8.unload[0];
                  double var12 = var23.getZ() - var8.unload[2];
                  double var14 = var8.unload.length > 3 ? var8.unload[3] : 12.0;
                  boolean var16 = IvfFleet.isIvfVehicle(var23) ? IvfFleet.speed(var23) < 0.6 : var23.getDeltaMovement().horizontalDistanceSqr() < 0.01;
                  if (!(var10 * var10 + var12 * var12 > var14 * var14) && var16) {
                     int var17 = STANDING.merge(var22.getKey(), 1, Integer::sum);
                     if (var17 < Math.max(1, var1.unloadSeconds)) {
                        var24.displayClientMessage(Component.literal("§6[Лесопилка] Сдача груза: " + var17 + " / " + var1.unloadSeconds + " с"), true);
                     } else {
                        STANDING.remove(var22.getKey());
                        int var18 = var22.getValue().size();

                        for (LumberPieceEntity var20 : var22.getValue()) {
                           var20.discard();
                        }

                        FLPVPromotion.addSide(var24, 200 * var18);
                        pay(var24, var1.packDollars * var18, var1.packMaterials * var18, "водитель", "сдано стопок: " + var18);
                     }
                  } else {
                     STANDING.remove(var22.getKey());
                  }
               }
            }
         }
      }
   }

   private static ServerPlayer driverOf(Entity var0) {
      if (var0.getControllingPassenger() instanceof ServerPlayer var4) {
         return var4;
      } else {
         for (Entity var5 : var0.getIndirectPassengers()) {
            if (var5 instanceof ServerPlayer var3) {
               return var3;
            }
         }

         return null;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null) {
            ticks++;
            synchronized (FLPVLumber.class) {
               if (!BLOWS.isEmpty()) {
                  blowTick();
               }

               if (!GAMES.isEmpty()) {
                  sawTick(var1);
               }

               if (!SAW_JOBS.isEmpty()) {
                  sawJobTick(var1);
               }

               if (ticks % 5 == 3 && cfg != null) {
                  for (Entry var4 : cfg.sites.entrySet()) {
                     FLPVSaws.show(var1.overworld(), (FLPVLumber.Site)var4.getValue(), SAW_JOBS.get(var4.getKey()));
                  }
               }

               if (!CHOPS.isEmpty()) {
                  chopTick(var1);
               }

               if (ticks % 200 == 7 && cfg != null) {
                  syncAll(var1);
               }

               if (ticks % 200 == 107 && cfg != null) {
                  storeTick(var1);
               }

               if (ticks % 20 == 11 && !TARGETS.isEmpty()) {
                  targetsTick(var1);
               }

               if (ticks % 20 == 0 && cfg != null) {
                  deliveryTick(var1);
               }

               if (ticks % 400 == 0 && cfg != null) {
                  regrowTick(var1);
               }
            }
         }
      }
   }

   private static void regrowTick(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();
      long var3 = Math.max(1, config().regrowMinutes) * 60000L;
      boolean var5 = false;
      ServerLevel var6 = var0.overworld();

      for (FLPVLumber.Site var8 : config().sites.values()) {
         for (FLPVLumber.Tree var10 : var8.trees) {
            if (var10.fellAt > 0L && var1 - var10.fellAt >= var3 && var6.getChunkSource().getChunkNow(var10.x >> 4, var10.z >> 4) != null) {
               for (String var12 : var10.blocks) {
                  int[] var13 = offset(var12);
                  BlockState var14 = state(var6, var12);
                  if (var13 != null && var14 != null) {
                     BlockPos var15 = new BlockPos(var10.x + var13[0], var10.y + var13[1], var10.z + var13[2]);
                     if (var6.getChunkSource().getChunkNow(var15.getX() >> 4, var15.getZ() >> 4) != null && var6.getBlockState(var15).isAir()) {
                        var6.setBlock(var15, var14, 18);
                     }
                  }
               }

               var10.fellAt = 0L;
               var5 = true;
            }
         }
      }

      if (var5) {
         save();
      }
   }

   private static BlockState state(ServerLevel var0, String var1) {
      try {
         CompoundTag var2 = TagParser.parseTag(var1.substring(var1.indexOf(124) + 1));
         return NbtUtils.readBlockState(var0.holderLookup(Registries.BLOCK), var2);
      } catch (Exception var3) {
         return null;
      }
   }

   static void sendTarget(ServerPlayer var0, int var1) {
      Integer var2 = TARGETS.get(var0.getUUID());
      if (var2 == null ? var1 >= 0 : var2 != var1) {
         if (var1 < 0) {
            TARGETS.remove(var0.getUUID());
         } else {
            TARGETS.put(var0.getUUID(), var1);
         }

         FLPVApps.send(var0, "lumber", 2, var1x -> var1x.writeByte(var1));
      }
   }

   private static void targetsTick(MinecraftServer var0) {
      for (UUID var2 : new ArrayList<>(TARGETS.keySet())) {
         ServerPlayer var3 = var0.getPlayerList().getPlayer(var2);
         if (var3 == null) {
            TARGETS.remove(var2);
         } else {
            int var4 = TARGETS.get(var2);
            boolean var5 = var4 == 3
               ? var3.isPassenger() && !onTruck(var3.serverLevel(), var3.getRootVehicle().getId()).isEmpty()
               : !var3.serverLevel()
                  .getEntitiesOfClass(LumberPieceEntity.class, var3.getBoundingBox().inflate(3.0), var1 -> var1.isAlive() && var1.getCarrierId() == var3.getId())
                  .isEmpty();
            if (!var5) {
               sendTarget(var3, -1);
            }
         }
      }
   }

   private static void syncAll(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         syncTo(var2);
      }
   }

   static void syncTo(ServerPlayer var0) {
      FLPVLumber.Site var1 = siteOf(var0);
      FLPVLumber.Config var2 = config();
      ArrayList<double[]> var3 = new ArrayList<>();
      if (var1 != null) {
         if (var1.store != null) {
            var3.add(new double[]{0.0, var1.store[0], var1.store[1], var1.store[2], var2.storeRadius});
         }

         if (var1.saw != null) {
            var3.add(new double[]{1.0, var1.saw[0] + 0.5, var1.saw[1], var1.saw[2] + 0.5, var2.sawReach});
         }

         if (var1.sheets != null) {
            var3.add(new double[]{2.0, var1.sheets[0], var1.sheets[1], var1.sheets[2], var2.sheetsRadius});
         }

         if (var1.unload != null) {
            var3.add(new double[]{3.0, var1.unload[0], var1.unload[1], var1.unload[2], var1.unload.length > 3 ? var1.unload[3] : 12.0});
         }

         double[] var4 = var1.sawOut != null ? var1.sawOut : FLPVSaws.out(var0.server.overworld(), var1);
         if (var4 != null) {
            var3.add(new double[]{4.0, var4[0], var4[1], var4[2], 1.0});
         }
      }

      String var8;
      synchronized (FLPVLumber.class) {
         var8 = config().shifts.get(var0.getUUID().toString());
      }

      String var9 = var8 == null ? "" : var8;
      FLPVApps.send(var0, "lumber", 1, var2x -> {
         var2x.writeVarInt(var3.size());

         for (double[] var4x : var3) {
            var2x.writeByte((int)var4x[0]);
            var2x.writeDouble(var4x[1]);
            var2x.writeDouble(var4x[2]);
            var2x.writeDouble(var4x[3]);
            var2x.writeFloat((float)var4x[4]);
         }

         var2x.writeUtf(var9, 16);
      });
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                             "lumber"
                                          )
                                          .requires(var0x -> var0x.hasPermission(2)))
                                       .then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource()))))
                                    .then(Commands.literal("reload").executes(var0x -> {
                                       synchronized (FLPVLumber.class) {
                                          cfg = null;
                                          config();
                                       }

                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(() -> Component.literal("§a[Лесопилка] lumber.json перечитан."), true);
                                       return 1;
                                    })))
                                 .then(
                                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("tree")
                                             .then(
                                                Commands.literal("add")
                                                   .then(
                                                      sideArg()
                                                         .executes(
                                                            var0x -> treeAdd((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"))
                                                         )
                                                   )
                                             ))
                                          .then(Commands.literal("remove").executes(var0x -> treeRemove((CommandSourceStack)var0x.getSource()))))
                                       .then(Commands.literal("list").executes(var0x -> info((CommandSourceStack)var0x.getSource())))
                                 ))
                              .then(
                                 Commands.literal("store")
                                    .then(
                                       sideArg()
                                          .executes(
                                             var0x -> setPoint((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "store", 0)
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("saw")
                                 .then(
                                    ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)sideArg()
                                                .executes(
                                                   var0x -> bench((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "put")
                                                ))
                                             .then(
                                                Commands.literal("block")
                                                   .executes(
                                                      var0x -> setPoint(
                                                         (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "saw", 0
                                                      )
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("turn")
                                                .executes(
                                                   var0x -> bench((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "turn")
                                                )
                                          ))
                                       .then(
                                          Commands.literal("remove")
                                             .executes(
                                                var0x -> bench((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "remove")
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("sawout")
                              .then(
                                 sideArg()
                                    .executes(
                                       var0x -> setPoint((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "sawout", 0)
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("npc")
                              .executes(var0x -> FLPVDummyManager.spawnLumber((CommandSourceStack)var0x.getSource(), null)))
                           .then(
                              Commands.argument("name", StringArgumentType.greedyString())
                                 .executes(
                                    var0x -> FLPVDummyManager.spawnLumber((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"))
                                 )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("forest")
                           .then(
                              Commands.literal("clear")
                                 .then(
                                    sideArg()
                                       .executes(var0x -> forestClear((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                                 )
                           ))
                        .then(
                           sideArg()
                              .then(
                                 Commands.argument("radius", IntegerArgumentType.integer(5, 300))
                                    .executes(
                                       var0x -> forestAdd(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "side"),
                                          IntegerArgumentType.getInteger(var0x, "radius")
                                       )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("sheets")
                     .then(
                        sideArg().executes(var0x -> setPoint((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "sheets", 0))
                     )
               ))
            .then(
               Commands.literal("unload")
                  .then(
                     sideArg()
                        .then(
                           Commands.argument("radius", IntegerArgumentType.integer(3, 64))
                              .executes(
                                 var0x -> setPoint(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "side"),
                                    "unload",
                                    IntegerArgumentType.getInteger(var0x, "radius")
                                 )
                              )
                        )
                  )
            )
      );
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> sideArg() {
      return Commands.argument("side", StringArgumentType.word())
         .suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue", "pmc"), var1));
   }

   private static String side(String var0) {
      if (var0 == null
         || !"pmc".equalsIgnoreCase(var0) && !"svoboda".equalsIgnoreCase(var0) && !"chvk".equalsIgnoreCase(var0) && !"greece".equalsIgnoreCase(var0)) {
         FLPVTeam var1 = FLPVTeam.parse(var0);
         return var1.isPlayable() ? var1.configName() : null;
      } else {
         return "pmc";
      }
   }

   private static int setPoint(CommandSourceStack var0, String var1, String var2, int var3) {
      String var4 = side(var1);
      ServerPlayer var5 = var0.getPlayer();
      if (var4 != null && var5 != null) {
         synchronized (FLPVLumber.class) {
            FLPVLumber.Site var7 = site(var4);
            switch (var2) {
               case "store":
                  var7.store = new double[]{var5.getX(), var5.getY(), var5.getZ()};
                  break;
               case "sheets":
                  var7.sheets = new double[]{var5.getX(), var5.getY(), var5.getZ(), Math.round(var5.getYRot() / 90.0F) * 90.0F};
                  break;
               case "unload":
                  var7.unload = new double[]{var5.getX(), var5.getY(), var5.getZ(), var3};
                  break;
               case "sawout":
                  var7.sawOut = new double[]{var5.getX(), var5.getY() + 0.1, var5.getZ()};
                  break;
               default:
                  BlockHitResult var10 = look(var5);
                  if (var10 == null) {
                     var0.sendFailure(Component.literal("Смотрите на блок пилы (до 6 блоков)."));
                     return 0;
                  }

                  BlockPos var11 = var10.getBlockPos();
                  var7.saw = new int[]{var11.getX(), var11.getY(), var11.getZ()};
            }

            save();
         }

         var0.sendSuccess(() -> Component.literal("§a[Лесопилка] " + var4 + ": " + var2 + " поставлен."), true);
         if (var0.getServer() != null) {
            syncAll(var0.getServer());
         }

         return 1;
      } else {
         var0.sendFailure(Component.literal("Площадка: red, blue или pmc (ЧВК); команду даёт игрок на месте."));
         return 0;
      }
   }

   private static int bench(CommandSourceStack var0, String var1, String var2) {
      String var3 = side(var1);
      ServerPlayer var4 = var0.getPlayer();
      if (var3 != null && var4 != null) {
         ServerLevel var5 = var4.serverLevel();
         if (var5 != var4.server.overworld()) {
            return no(var0, "Лесопилка работает только в обычном мире.");
         } else {
            String var6;
            synchronized (FLPVLumber.class) {
               FLPVLumber.Site var8 = site(var3);
               BlockState var9 = FLPVSaws.at(var5, var8);
               if (var2.equals("turn")) {
                  if (var9 == null) {
                     return no(var0, "У этой площадки нет модели пилы рядом. Поставить: /fp lumber saw " + var3);
                  }

                  Direction var10 = FLPVSaws.block().turn(var5, FLPVSaws.posOf(var8));
                  if (var10 == null) {
                     return no(var0, "Пилу не повернуть: с других сторон нет места.");
                  }

                  var6 = "пила повёрнута, рабочий стоит с её стороны: " + LongMachineBlock.name(var10) + ".";
               } else if (var2.equals("remove")) {
                  if (var8.saw == null) {
                     return no(var0, "У этой площадки нет пилы.");
                  }

                  if (var9 != null) {
                     FLPVSaws.block().clear(var5, FLPVSaws.posOf(var8));
                  }

                  var8.saw = null;
                  SAW_JOBS.remove(var3);
                  var6 = "пила убрана.";
               } else {
                  BlockHitResult var16 = look(var4);
                  if (var16 == null) {
                     return no(var0, "Смотрите на место для пилы (до 6 блоков).");
                  }

                  BlockPos var11 = var16.getBlockPos();
                  BlockState var12 = var5.getBlockState(var11);
                  if (var12.getBlock() instanceof SawBlock) {
                     var11 = FLPVSaws.point(var5, var11);
                     var6 = "пила на месте.";
                  } else {
                     if (!var12.canBeReplaced()) {
                        var11 = var11.relative(var16.getDirection());
                     }

                     Direction var13 = FLPVSaws.block().side(var5, var11, var4.getDirection().getOpposite());
                     if (var13 == null) {
                        return no(var0, "Здесь нет места: пиле нужно 3 свободных блока в ряд и воздух над ними.");
                     }

                     if (var9 != null) {
                        FLPVSaws.block().clear(var5, FLPVSaws.posOf(var8));
                     }

                     FLPVSaws.block().put(var5, var11, var13, "blue".equals(var3));
                     var8.sawOut = null;
                     var6 = "пила поставлена. Доски выходят у её дальнего конца, другое место: /fp lumber sawout " + var3 + ".";
                  }

                  var8.saw = new int[]{var11.getX(), var11.getY(), var11.getZ()};
               }

               save();
            }

            var0.sendSuccess(() -> Component.literal("§a[Лесопилка] " + var3 + ": " + var6), true);
            syncAll(var4.server);
            return 1;
         }
      } else {
         return no(var0, "Площадка: red, blue или pmc (ЧВК); команду даёт игрок на месте.");
      }
   }

   private static int no(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal(var1));
      return 0;
   }

   private static int forestAdd(CommandSourceStack var0, String var1, int var2) {
      String var3 = side(var1);
      ServerPlayer var4 = var0.getPlayer();
      if (var3 != null && var4 != null) {
         synchronized (FLPVLumber.class) {
            site(var3).forests.add(new double[]{var4.getX(), var4.getZ(), var2});
            save();
         }

         var0.sendSuccess(
            () -> Component.literal(
               "§a[Лесопилка] Лесная зона "
                  + var3
                  + " радиусом "
                  + var2
                  + ": любое дерево в ней берётся в работу при первой рубке и отрастает через "
                  + config().regrowMinutes
                  + " мин."
            ),
            true
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("Площадка: red, blue или pmc (ЧВК); команду даёт игрок в центре леса."));
         return 0;
      }
   }

   private static int forestClear(CommandSourceStack var0, String var1) {
      String var2 = side(var1);
      if (var2 == null) {
         return 0;
      } else {
         int var3;
         synchronized (FLPVLumber.class) {
            var3 = site(var2).forests.size();
            site(var2).forests.clear();
            save();
         }

         var0.sendSuccess(() -> Component.literal("§a[Лесопилка] Лесных зон " + var2 + " убрано: " + var3 + " (уже отмеченные деревья остаются)."), true);
         return 1;
      }
   }

   private static BlockHitResult look(ServerPlayer var0) {
      Vec3 var1 = var0.getEyePosition();
      Vec3 var2 = var1.add(var0.getLookAngle().scale(6.0));
      BlockHitResult var3 = var0.level().clip(new ClipContext(var1, var2, Block.OUTLINE, Fluid.NONE, var0));
      return var3.getType() == Type.BLOCK ? var3 : null;
   }

   private static int treeAdd(CommandSourceStack var0, String var1) {
      String var2 = side(var1);
      ServerPlayer var3 = var0.getPlayer();
      BlockHitResult var4 = var3 == null ? null : look(var3);
      if (var2 != null && var4 != null) {
         ServerLevel var5 = var3.serverLevel();
         BlockPos var6 = var4.getBlockPos();
         if (!var5.getBlockState(var6).is(BlockTags.LOGS)) {
            var0.sendFailure(Component.literal("Это не ствол: смотрите на бревно дерева."));
            return 0;
         } else {
            FLPVLumber.Tree var7 = markTree(var5, var6);
            var7.manual = true;
            synchronized (FLPVLumber.class) {
               site(var2).trees.add(var7);
               rebuildIndex();
               save();
            }

            var0.sendSuccess(() -> Component.literal("§a[Лесопилка] Дерево отмечено (" + var7.blocks.size() + " блоков), сторона " + var2 + "."), true);
            return 1;
         }
      } else {
         var0.sendFailure(Component.literal("Площадка red, blue или pmc (ЧВК); смотрите на ствол дерева (до 6 блоков)."));
         return 0;
      }
   }

   private static String notTree(ServerLevel var0, FLPVLumber.Tree var1) {
      BlockPos var2 = new BlockPos(var1.x, var1.y, var1.z);
      if (!ground(var0.getBlockState(var2.below()))) {
         return "no ground under it";
      } else {
         int var3 = 0;
         int[] var4 = new int[3];
         ArrayList<BlockPos> var5 = new ArrayList<>();

         for (String var7 : var1.blocks) {
            int[] var8 = offset(var7);
            if (var8 != null) {
               BlockPos var9 = var2.offset(var8[0], var8[1], var8[2]);
               BlockState var10 = var0.getBlockState(var9);
               if (var10.is(BlockTags.LEAVES)) {
                  var3++;
               } else if (var10.is(BlockTags.LOGS)) {
                  if (ForgeRegistries.BLOCKS.getKey(var10.getBlock()).getPath().startsWith("stripped_")) {
                     return "stripped logs";
                  }

                  if (var8[1] < 3 && ++var4[var8[1]] > 9) {
                     return "walls of logs";
                  }

                  var5.add(var9);
               }
            }
         }

         if (var3 < 6) {
            return "no crown";
         } else {
            for (BlockPos var15 : var5) {
               if (var15.getY() != var1.y) {
                  for (Direction var11 : Direction.values()) {
                     BlockPos var12 = var15.relative(var11);
                     BlockState var13 = var0.getBlockState(var12);
                     if (!var13.isAir()
                        && !var13.is(BlockTags.LOGS)
                        && !var13.is(BlockTags.LEAVES)
                        && !var13.canBeReplaced()
                        && !ground(var13)
                        && !var13.getCollisionShape(var0, var12).isEmpty()
                        && !var13.is(BlockTags.BEEHIVES)
                        && !var13.is(Blocks.COCOA)) {
                        return "touches " + var13.getBlock();
                     }
                  }
               }
            }

            return null;
         }
      }
   }

   private static boolean ground(BlockState var0) {
      return var0.is(BlockTags.DIRT)
         || var0.is(BlockTags.SAND)
         || var0.is(BlockTags.SNOW)
         || var0.is(BlockTags.BASE_STONE_OVERWORLD)
         || var0.is(BlockTags.ICE)
         || var0.is(BlockTags.TERRACOTTA)
         || var0.is(Blocks.GRAVEL)
         || var0.is(Blocks.CLAY);
   }

   static FLPVLumber.Tree markTree(ServerLevel var0, BlockPos var1) {
      BlockPos var2 = var1;

      while (var0.getBlockState(var2.below()).is(BlockTags.LOGS)) {
         var2 = var2.below();
      }

      FLPVLumber.Tree var3 = new FLPVLumber.Tree();
      var3.x = var2.getX();
      var3.y = var2.getY();
      var3.z = var2.getZ();
      HashSet var4 = new HashSet();
      ArrayDeque var5 = new ArrayDeque();
      var5.add(var2);
      var4.add(var2.asLong());

      while (!var5.isEmpty() && var3.blocks.size() < 400) {
         BlockPos var6 = (BlockPos)var5.poll();
         BlockState var7 = var0.getBlockState(var6);
         boolean var8 = var7.is(BlockTags.LOGS);
         boolean var9 = var7.is(BlockTags.LEAVES);
         if (var8 || var9) {
            synchronized (FLPVLumber.class) {
               if (TREE_BLOCKS.containsKey(var6.asLong())) {
                  continue;
               }
            }

            var3.blocks.add(var6.getX() - var3.x + " " + (var6.getY() - var3.y) + " " + (var6.getZ() - var3.z) + "|" + NbtUtils.writeBlockState(var7));

            for (int var15 = -1; var15 <= 1; var15++) {
               for (int var11 = -1; var11 <= 1; var11++) {
                  for (int var12 = -1; var12 <= 1; var12++) {
                     BlockPos var13 = var6.offset(var15, var11, var12);
                     if (Math.abs(var13.getX() - var3.x) <= 7
                        && Math.abs(var13.getZ() - var3.z) <= 7
                        && var13.getY() >= var3.y
                        && var13.getY() <= var3.y + 30
                        && var4.add(var13.asLong())) {
                        var5.add(var13);
                     }
                  }
               }
            }
         }
      }

      return var3;
   }

   private static int treeRemove(CommandSourceStack var0) {
      ServerPlayer var1 = var0.getPlayer();
      BlockHitResult var2 = var1 == null ? null : look(var1);
      synchronized (FLPVLumber.class) {
         config();
         FLPVLumber.Tree var4 = var2 == null ? null : TREE_BLOCKS.get(var2.getBlockPos().asLong());
         if (var4 == null) {
            var0.sendFailure(Component.literal("Смотрите на отмеченное дерево."));
            return 0;
         }

         for (FLPVLumber.Site var6 : cfg.sites.values()) {
            var6.trees.remove(var4);
         }

         rebuildIndex();
         save();
      }

      var0.sendSuccess(() -> Component.literal("§a[Лесопилка] Дерево снято с учёта."), true);
      return 1;
   }

   private static int info(CommandSourceStack var0) {
      StringBuilder var1 = new StringBuilder("§6[Лесопилка]");
      synchronized (FLPVLumber.class) {
         for (Entry var4 : config().sites.entrySet()) {
            FLPVLumber.Site var5 = (FLPVLumber.Site)var4.getValue();
            long var6 = var5.trees.stream().filter(var0x -> var0x.fellAt > 0L).count();
            var1.append("\n§e")
               .append((String)var4.getKey())
               .append("§f: деревьев ")
               .append(var5.trees.size())
               .append(" (срублено ")
               .append(var6)
               .append("), склад брёвен ")
               .append(var5.store == null ? "§cнет§f" : "есть (чурбаков сверх штабеля " + var5.storeMore + ")")
               .append(", пила ")
               .append(var5.saw == null ? "§cнет§f" : "есть (очередь " + var5.sawQueue + ")")
               .append(", склад досок ")
               .append(var5.sheets == null ? "§cнет§f" : "есть (связок " + var5.sheetCount + ")")
               .append(", сдача ")
               .append(var5.unload == null ? "§cнет§f" : "есть");
         }
      }

      var0.sendSuccess(() -> Component.literal(var1.toString()), false);
      return 1;
   }

   private record Blow(long at, Runnable act) {
   }

   static final class Chop {
      final FLPVLumber.Tree tree;
      BlockPos pos;
      Direction face;
      int hits;
      int misses;
      int age;
      int life;

      Chop(FLPVLumber.Tree var1) {
         this.tree = var1;
      }
   }

   public static final class Config {
      public int version = 1;
      public int treeHits = 6;
      public int logChops = 3;
      public int chunksPerLog = 3;
      public int regrowMinutes = 20;
      public int cutterChunks = 18;
      public int cutterDollars = 150;
      public int cutterMaterials = 20;
      public int sawActions = 12;
      public int sawDollars = 150;
      public int sawMaterials = 20;
      public int sheetsPerPack = 4;
      public int packsPerTruck = 4;
      public int packDollars = 70;
      public int packMaterials = 10;
      public int hourCap = 1400;
      public int loadSeconds = 5;
      public int unloadSeconds = 10;
      public double storeRadius = 4.0;
      public double sawReach = 3.0;
      public double sheetsRadius = 4.0;
      public double truckReach = 4.5;
      public int sawHits = 4;
      public int sawMisses = 3;
      public int sawSeconds = 15;
      public boolean sawGame = false;
      public int chopMoveTicks = 50;
      public int chopMisses = 3;
      public boolean requireShift = true;
      public Map<String, String> shifts = new LinkedHashMap<>();
      public Map<String, FLPVLumber.Site> sites = new LinkedHashMap<>();
   }

   static final class SawGame {
      final String side;
      int pos;
      int dir = 1;
      int hits;
      int misses;
      int ticks;

      SawGame(String var1) {
         this.side = var1;
      }
   }

   static final class SawJob {
      final UUID owner;
      final String name;
      final int total;
      int ticks;

      SawJob(UUID var1, String var2, int var3) {
         this.owner = var1;
         this.name = var2;
         this.total = var3;
      }
   }

   public static final class Site {
      public double[] store;
      public int[] saw;
      public double[] sheets;
      public double[] unload;
      public double[] sawOut;
      public List<double[]> forests = new ArrayList<>();
      public int sawQueue;
      public int sheetCount;
      public int sawn;
      public int storeMore;
      public transient int orphans;
      public List<FLPVLumber.Tree> trees = new ArrayList<>();
   }

   public static final class Tree {
      public String dim = "minecraft:overworld";
      public int x;
      public int y;
      public int z;
      public List<String> blocks = new ArrayList<>();
      public long fellAt;
      public boolean manual;
      transient boolean checked;
   }
}
