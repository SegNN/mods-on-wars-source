package com.flpv.pvd;

import com.flpv.apps.FLPVJson;
import com.flpv.economy.FLPVTrophies;
import com.flpv.industry.FLPVIndustry;
import com.flpv.pbr.FLPVPbr;
import com.flpv.server.FLPVBuild;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPvdPosts {
   public static final String AMMO = "ammo";
   public static final String RADIO = "radio";
   private static FLPVPvdPosts.Config cfg;
   private static final Map<Long, Long> LAST_ALERT = new HashMap<>();

   private FLPVPvdPosts() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("pvd_posts.json");
   }

   public static synchronized FLPVPvdPosts.Config config() {
      if (cfg == null) {
         FLPVPvdPosts.Config var0 = FLPVJson.read(file(), FLPVPvdPosts.Config.class);
         cfg = var0 == null ? new FLPVPvdPosts.Config() : var0;
         if (cfg.posts == null) {
            cfg.posts = new ArrayList<>();
         }

         boolean var1 = cfg.version < 2;
         if (var1) {
            if (cfg.range == 30.0) {
               cfg.range = 70.0;
            }

            cfg.version = 2;
         }

         if (var0 == null || var1) {
            save();
         }
      }

      return cfg;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), config(), true);
   }

   static void saveNow() {
      save();
   }

   public static synchronized FLPVPvdPosts.Post postOf(long var0) {
      for (FLPVPvdPosts.Post var3 : config().posts) {
         if (var3.structureId == var0) {
            return var3;
         }
      }

      return null;
   }

   static synchronized void prune() {
      if (config().posts.removeIf(var0 -> FLPVBuild.findPlacedById(var0.structureId) == null)) {
         save();
      }
   }

   static FLPVPbr.Point nearPoint(ServerPlayer var0) {
      String var1 = PvdOwner.of(var0);
      if (var1.isEmpty()) {
         return null;
      } else {
         String var2 = var0.level().dimension().location().toString();
         double var3 = config().range;
         double var5 = var3 * var3;
         FLPVPbr.Point var7 = null;

         for (FLPVPbr.Point var9 : FLPVPbr.pointsOf(var1)) {
            if (var2.equals(var9.dim)) {
               double var10 = var9.x - var0.getX();
               double var12 = var9.z - var0.getZ();
               double var14 = var10 * var10 + var12 * var12;
               if (var14 <= var5) {
                  var5 = var14;
                  var7 = var9;
               }
            }
         }

         return var7;
      }
   }

   public static void menu(ServerPlayer var0) {
      prune();
      FLPVPbr.Point var1 = nearPoint(var0);
      if (var1 == null) {
         var0.sendSystemMessage(Component.literal("§c[ПВД] Базу ставят в " + (int)config().range + " блоках от точки ПВД своей стороны (точки переброски ПБР)."));
      } else {
         PvdBase.open(var0, var1);
      }
   }

   static int build(ServerPlayer var0, String var1) {
      PvdBase.Kind var2 = PvdBase.Kind.of(var1);
      return var2 == null ? fail(var0, "Нет такой постройки.") : PvdBase.placeLooking(var0, var2);
   }

   private static int fail(ServerPlayer var0, String var1) {
      var0.sendSystemMessage(Component.literal("§c[ПВД] " + var1));
      return 0;
   }

   public static boolean load(ServerPlayer var0, FLPVBuild.PlacedStructureState var1) {
      FLPVPvdPosts.Post var2 = var1 == null ? null : postOf(var1.id);
      if (var2 == null || !"ammo".equals(var2.kind)) {
         return false;
      } else if (PvdBase.coreOf(var2) != null) {
         var0.sendSystemMessage(Component.literal("§e[ПВД] Пункт пополняется сам из ядра базы."));
         return true;
      } else if (!PvdOwner.of(var0).equals(var2.side)) {
         var0.sendSystemMessage(Component.literal("§c[ПВД] Это пункт боепитания другой стороны."));
         return true;
      } else {
         FLPVPvdPosts.Config var3 = config();
         int var4 = Math.max(0, var3.ammoCapacity - var2.materials);
         int var5 = Math.max(1, FLPVTrophies.config().dollarsPerMaterial);
         int var6 = Math.min(var3.loadStep, var4);
         if (var6 <= 0) {
            var0.sendSystemMessage(Component.literal("§e[ПВД] Пункт полон: " + var2.materials + " ед."));
            return true;
         } else if (!FLPVIndustry.takeOwn(var0, var6 * var5, "Пункт боепитания")) {
            var0.sendSystemMessage(Component.literal("§c[ПВД] Не хватает долларов: загрузка " + var6 + " ед. стоит " + var6 * var5 + " $."));
            return true;
         } else {
            synchronized (FLPVPvdPosts.class) {
               var2.materials += var6;
               save();
            }

            var0.sendSystemMessage(
               Component.literal(
                  "§a[ПВД] Загружено "
                     + var6
                     + " ед. снабжения за "
                     + var6 * var5
                     + " $, в пункте "
                     + var2.materials
                     + " (одна техника = "
                     + var3.serviceMaterials
                     + ")."
               )
            );
            var0.level().playSound(null, var1.x, var1.y, var1.z, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 0.8F, 0.9F);
            return true;
         }
      }
   }

   public static String canServe(FLPVBuild.PlacedStructureState var0) {
      FLPVPvdPosts.Post var1 = var0 == null ? null : postOf(var0.id);
      if (var1 != null && "ammo".equals(var1.kind)) {
         int var2 = config().serviceMaterials;
         return var1.materials >= var2 ? null : "В пункте мало снабжения: " + var1.materials + " из " + var2 + ". Загрузите: Shift + ПКМ по пункту.";
      } else {
         return null;
      }
   }

   public static void served(FLPVBuild.PlacedStructureState var0) {
      FLPVPvdPosts.Post var1 = var0 == null ? null : postOf(var0.id);
      if (var1 != null && "ammo".equals(var1.kind)) {
         synchronized (FLPVPvdPosts.class) {
            var1.materials = Math.max(0, var1.materials - config().serviceMaterials);
            save();
         }
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 100 == 37) {
         ArrayList var1 = new ArrayList();
         synchronized (FLPVPvdPosts.class) {
            for (FLPVPvdPosts.Post var4 : config().posts) {
               if ("radio".equals(var4.kind)) {
                  var1.add(var4);
               }
            }
         }

         if (!var1.isEmpty()) {
            MinecraftServer var26 = var0.getServer();
            long var27 = System.currentTimeMillis();
            FLPVPvdPosts.Config var5 = config();

            for (FLPVPvdPosts.Post var7 : (List<FLPVPvdPosts.Post>)var1) {
               FLPVBuild.PlacedStructureState var8 = FLPVBuild.findPlacedById(var7.structureId);
               if (var8 != null && var8.complete() && (PvdBase.coreOf(var7) == null || PvdBase.works(var7))) {
                  Long var9 = LAST_ALERT.get(var7.structureId);
                  if ((var9 == null || var27 - var9 >= var5.alertSeconds * 1000L) && PvdOwner.valid(var7.side)) {
                     int var10 = 0;
                     double var11 = Double.MAX_VALUE;
                     double var13 = 0.0;
                     double var15 = 0.0;

                     for (ServerPlayer var18 : var26.getPlayerList().getPlayers()) {
                        if (var18.isAlive() && !var18.isSpectator() && !var18.isCreative() && PvdOwner.enemy(var7.side, var18.getUUID())) {
                           double var19 = var18.getX() - var8.x;
                           double var21 = var18.getZ() - var8.z;
                           double var23 = var19 * var19 + var21 * var21;
                           if (!(var23 > (double)var5.relayRadius * var5.relayRadius)) {
                              var10++;
                              if (var23 < var11) {
                                 var11 = var23;
                                 var13 = var19;
                                 var15 = var21;
                              }
                           }
                        }
                     }

                     if (var10 != 0) {
                        LAST_ALERT.put(var7.structureId, var27);
                        String var28 = direction(var13, var15);
                        MutableComponent var29 = Component.literal(
                           "§c§l[РАДИОРЕЛЕЙКА] §fПротивник у ПВД «"
                              + var7.pointName
                              + "»: §c"
                              + var10
                              + " чел.§f, ближайший ~"
                              + Math.round(Math.sqrt(var11))
                              + " м, "
                              + var28
                              + "."
                        );

                        for (ServerPlayer var20 : var26.getPlayerList().getPlayers()) {
                           if (PvdOwner.of(var20).equals(var7.side)) {
                              var20.sendSystemMessage(var29);
                              var20.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.get(), SoundSource.MASTER, 0.9F, 0.6F);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static String direction(double var0, double var2) {
      double var4 = Math.toDegrees(Math.atan2(var0, -var2));
      if (var4 < 0.0) {
         var4 += 360.0;
      }

      String[] var6 = new String[]{
         "на севере", "на северо-востоке", "на востоке", "на юго-востоке", "на юге", "на юго-западе", "на западе", "на северо-западе"
      };
      return var6[(int)Math.round(var4 / 45.0) % 8];
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("pvd")
                           .executes(var0x -> {
                              menu(((CommandSourceStack)var0x.getSource()).getPlayerOrException());
                              return 1;
                           }))
                        .then(
                           Commands.literal("build")
                              .then(
                                 Commands.argument("kind", StringArgumentType.word())
                                    .suggests(
                                       (var0x, var1) -> SharedSuggestionProvider.suggest(Arrays.stream(PvdBase.Kind.values()).map(var0xx -> var0xx.id), var1)
                                    )
                                    .executes(
                                       var0x -> {
                                          String var1 = StringArgumentType.getString(var0x, "kind").toLowerCase(Locale.ROOT);
                                          return PvdBase.Kind.of(var1) == null
                                             ? fail(
                                                ((CommandSourceStack)var0x.getSource()).getPlayerOrException(), "Постройка: core, tent, ammo, fuel, radio, radar или aa."
                                             )
                                             : build(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), var1);
                                       }
                                    )
                              )
                        ))
                     .then(PvdBase.stockCommand()))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("list").requires(var0x -> var0x.hasPermission(2)))
                        .executes(
                           var0x -> {
                              prune();
                              ArrayList var1;
                              synchronized (FLPVPvdPosts.class) {
                                 var1 = new ArrayList<>(config().posts);
                              }

                              if (var1.isEmpty()) {
                                 ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§7[ПВД] Постов нет."), false);
                              }

                              for (FLPVPvdPosts.Post var3 : (List<FLPVPvdPosts.Post>)var1) {
                                 FLPVBuild.PlacedStructureState var4 = FLPVBuild.findPlacedById(var3.structureId);
                                 String var5 = "§e"
                                    + PvdOwner.label(var3.side)
                                    + " §f«"
                                    + var3.pointName
                                    + "» §7"
                                    + var3.kind
                                    + (
                                       var4 == null
                                          ? ""
                                          : " "
                                             + Math.round(var4.x)
                                             + " "
                                             + Math.round(var4.y)
                                             + " "
                                             + Math.round(var4.z)
                                             + (var4.complete() ? " §aготов" : " §6стройка " + Math.round(var4.constructionProgress * 100.0F) + "%")
                                    )
                                    + (
                                       "ammo".equals(var3.kind)
                                          ? " §7снабжение " + var3.materials
                                          : (PvdBase.Kind.CORE.id.equals(var3.kind) ? " §7снабжение " + var3.supply + ", боеприпасы " + var3.ammo : "")
                                    );
                                 ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var5), false);
                              }

                              return var1.size();
                           }
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("give").requires(var0x -> var0x.hasPermission(2)))
                     .then(Commands.argument("materials", IntegerArgumentType.integer(1, 100000)).executes(var0x -> {
                        ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                        FLPVBuild.PlacedStructureState var2 = FLPVBuild.findNearestAmmoDepot(var1.level(), var1.position(), 8.0);
                        FLPVPvdPosts.Post var3 = var2 == null ? null : postOf(var2.id);
                        if (var3 == null) {
                           return fail(var1, "Рядом (8 блоков) нет пункта боепитания ПВД.");
                        } else {
                           synchronized (FLPVPvdPosts.class) {
                              var3.materials = var3.materials + IntegerArgumentType.getInteger(var0x, "materials");
                              save();
                           }

                           var1.sendSystemMessage(Component.literal("§a[ПВД] В пункте «" + var3.pointName + "» теперь " + var3.materials + " ед."));
                           return 1;
                        }
                     }))
               )
         );
   }

   public static final class Config {
      public int version;
      public double range = 70.0;
      public int relayRadius = 500;
      public int alertSeconds = 90;
      public int serviceMaterials = 20;
      public int loadStep = 50;
      public int ammoCapacity = 2000;
      public List<FLPVPvdPosts.Post> posts = new ArrayList<>();
   }

   public static final class Post {
      public long structureId;
      public String kind = "";
      public String side = "";
      public int point;
      public String pointName = "";
      public int materials;
      public int supply;
      public int ammo;
      public int upkeep;
      public String owner = "";
   }
}
